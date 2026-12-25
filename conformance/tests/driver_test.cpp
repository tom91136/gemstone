#include "driver.hpp"

#include <algorithm>
#include <array>
#include <atomic>
#include <cerrno>
#include <chrono>
#include <csignal>
#include <cstdint>
#include <cstdlib>
#include <ctime>
#include <filesystem>
#include <fstream>
#include <future>
#include <iostream>
#include <iterator>
#include <list>
#include <map>
#include <mutex>
#include <optional>
#include <set>
#include <span>
#include <sstream>
#include <stdexcept>
#include <string>
#include <string_view>
#include <system_error>
#include <thread>
#include <tuple>
#include <utility>
#include <vector>

#include <aspartame/all.hpp>
#include <catch2/catch_test_case_info.hpp>
#include <catch2/catch_test_macros.hpp>
#include <catch2/interfaces/catch_interfaces_registry_hub.hpp>
#include <catch2/internal/catch_test_registry.hpp>
#include <catch2/internal/catch_test_spec_parser.hpp>
#include <catch2/matchers/catch_matchers.hpp>
#include <glaze/json.hpp>
#include <glaze/toml.hpp>

#include "conformance/device.hpp"
#include "conformance/environment_keys.hpp"
#include "conformance/platform.hpp"

#include "device_selector.hpp"
#include "environment.hpp"
#include "profile.hpp"
#include "scoped_environment.hpp"
#include "suite_policy.hpp"
#include "support.hpp"

namespace {
namespace fs = std::filesystem;
using namespace conformance::driver;
using namespace aspartame;
using namespace std::chrono_literals;
using conformance_test::executableOnPath;
using conformance_test::TemporaryDirectory;
const fs::path Fixture = CONFORMANCE_FIXTURE;
const fs::path Driver = CONFORMANCE_DRIVER;
std::string read(const fs::path &path) {
  std::ifstream file(path);
  return {std::istreambuf_iterator<char>(file), {}};
}
fs::path fixtureArtifact(const fs::path &directory) {
  fs::create_directories(directory);
  fs::copy_file(Fixture, directory / Fixture.filename());
  std::ofstream(directory / "test-programs.txt") << Fixture.stem().string() << "\t10\tcatch2\n";
  return directory;
}
bool exited(int32_t pid) {
  for (size_t attempt = 0; attempt < 50; ++attempt) {
    if (!conformance::process::processAlive(pid)) return true;
    std::this_thread::sleep_for(20ms);
  }
  return false;
}
std::vector<std::string> listFixture() {
  return catchCaseNames(runProcess({Fixture.string(), "--list-tests", "--reporter", "json", "--order", "lex", "[fixture]"},
                                   Fixture.parent_path(), baseEnvironment(), 10s, {}, true)
                            .output,
                        "fixture");
}
std::optional<std::array<int32_t, 3>> hungPids(const fs::path &reports) {
  if (!fs::exists(reports)) return std::nullopt;
  for (const auto &entry : fs::recursive_directory_iterator(reports))
    if (entry.path().filename() == "hang.pids") {
      std::array<int32_t, 3> result{};
      std::ifstream(entry.path()) >> result[0] >> result[1] >> result[2];
      return result;
    }
  return std::nullopt;
}
void writeInterruptedRunInputs(const fs::path &root) {
  const auto artifact = root / "artifacts/opencl";
  fs::create_directories(artifact);
  fs::copy_file(Fixture, artifact / Fixture.filename());
  fs::copy_file(Fixture, artifact / ("conformance-device" + Fixture.extension().string()));
  std::ofstream(artifact / "artifact.toml") << "backend = 'opencl'\n";
  std::ofstream(artifact / "test-programs.txt") << Fixture.stem().string() << "\t600\tcatch2\n";
  fs::create_directories(root / "workloads");
  std::ofstream(root / "workloads/short.toml") << "specs = ['[pass],[hang],[skip]']\n";
}
void checkInterruptedReports(const fs::path &reports, const std::string &message) {
  bool passed = false;
  for (const auto &entry : fs::recursive_directory_iterator(reports))
    if (entry.path().filename() == "result.txt") {
      passed = true;
      CHECK(fs::exists(entry.path().parent_path() / "output.log"));
    }
  CHECK(passed);
  REQUIRE(fs::exists(reports / "direct"));
  for (const auto &report : fs::directory_iterator(reports / "direct")) {
    const auto junit = read(report.path() / "junit.xml");
    CHECK(junit.contains("a comma"));
    CHECK(junit.contains("hung case"));
    CHECK(junit.contains("z skipped"));
    CHECK(junit.contains("message=\"not run: " + message + "\""));
    CHECK(junit.contains("tests=\"3\""));
    CHECK(junit.contains("failures=\"0\""));
    CHECK(junit.contains("skipped=\"2\""));
  }
}
} // namespace

TEST_CASE("Catch JSON inventories preserve names and reject malformed input", "[driver]") {
  const auto names = listFixture();
  REQUIRE(names.size() == 2);
  CHECK(names[0].contains(", bracket[quoted] star* backslash\\ semi; quote\" unicode-π"));
  CHECK_THROWS(catchCaseNames("<Name>not JSON</Name>", "bad"));
  CHECK_THROWS(catchCaseNames(R"({"version":9,"listings":{"tests":[]}})", "bad"));
  CHECK_THROWS(catchCaseNames(R"({"version":1,"listings":{"tests":[{"name":"same"},{"name":"same"}]}})", "duplicate"));
  CHECK(catchCaseNames(R"({"version":1,"listings":{"tests":[]}})", "empty selection").empty());
}

TEST_CASE("workload program globs select discovery without changing native case names", "[driver]") {
  TemporaryDirectory const directory;
  const std::vector<std::string> programs{"alpha_cts_one", "alpha_cts_two", "beta_cts_three", "unrelated"};
  std::ofstream manifest(directory.path / "test-programs.txt");
  for (const auto &program : programs) {
    fs::copy_file(Fixture, directory.path / (program + Fixture.extension().string()));
    manifest << program << "\t10\tcatch2\n";
  }
  manifest.close();
  RunOptions const options;
  Workload workload;
  workload.specs.clear();
  REQUIRE(!glz::read_toml(workload, std::string(R"(specs = ['[fixture]']
include_programs = ['alpha_cts_*']
)")));
  std::vector<std::string> expectedPrograms{"alpha_cts_one", "alpha_cts_two"};
  SECTION("a missing format is rejected before discovery") {
    std::ofstream(directory.path / "test-programs.txt") << "alpha_cts_one\t10\n";
    CHECK_THROWS_WITH(discoverCases(options, workload, directory.path, baseEnvironment(), "fixture", directory.path / "reports"),
                      "missing test program format: " + (directory.path / "test-programs.txt").string());
    return;
  }
  SECTION("empty inclusion preserves existing all-program discovery") {
    workload.includePrograms.clear();
    expectedPrograms = programs;
  }
  SECTION("a glob rejects unrelated programs") {}
  SECTION("multiple patterns and question marks match program names") {
    workload.includePrograms = {"alpha_cts_?ne", "beta_cts_*"};
    expectedPrograms = {"alpha_cts_one", "beta_cts_three"};
  }
  SECTION("exact exclusions take precedence over matching inclusion") {
    workload.excludePrograms = {"alpha_cts_two"};
    expectedPrograms = {"alpha_cts_one"};
  }
  SECTION("exclusions match program globs") {
    workload.excludePrograms = {"alpha_cts_t*"};
    expectedPrograms = {"alpha_cts_one"};
  }
  SECTION("an unmatched inclusion reports an empty selection") {
    workload.includePrograms = {"absent_*"};
    CHECK(discoverCases(options, workload, directory.path, baseEnvironment(), "fixture", directory.path / "reports").empty());
    return;
  }
  const auto tests = discoverCases(options, workload, directory.path, baseEnvironment(), "fixture", directory.path / "reports");
  const auto names = listFixture();
  REQUIRE(tests.size() == expectedPrograms.size() * names.size());
  for (size_t index = 0; index < tests.size(); ++index) {
    CHECK(tests[index].program == expectedPrograms[index / names.size()]);
    CHECK(tests[index].identity == names[index % names.size()]);
    CHECK(tests[index].count == names.size());
    CHECK(tests[index].index == index % names.size());
  }
}

TEST_CASE("workloads omit unrelated targets and reject an entirely empty selection", "[driver]") {
  TemporaryDirectory const directory;
  RunOptions options;
  options.profiles = directory.path / "profiles";
  options.artifacts = directory.path / "artifacts";
  options.output = directory.path / "reports";
  options.machine = "fixture";
  fs::create_directories(options.profiles);
  fs::create_directories(directory.path / "workloads");
  std::ofstream(options.profiles / "fixture.toml") << R"([[targets]]
backend = "opencl"
[[targets]]
backend = "sycl"
)";
  for (const auto &backend : {"opencl", "sycl"}) {
    const auto artifact = options.artifacts / backend;
    fs::create_directories(artifact);
    std::ofstream(artifact / "artifact.toml") << "backend = '" << backend << "'\n";
    std::ofstream(artifact / "test-programs.txt") << backend << "_cts_fixture\t10\tcatch2\n";
    fs::copy_file(Fixture, artifact / (std::string(backend) + "_cts_fixture" + Fixture.extension().string()));
    fs::copy_file(Fixture, artifact / ("conformance-device" + Fixture.extension().string()));
  }
  std::string inclusion;
  bool empty = false;
  SECTION("direct execution needs no profiles or hostname and schedules every explicit route") {
    fs::remove_all(options.profiles);
    options.profiles.clear();
    options.machine.reset();
    options.workloads = directory.path / "workloads";
    options.direct = true;
    options.selectors = {"opencl", "sycl"};
  }
  SECTION("isolated launchers schedule routes without device locks") {
    options.isolatedLauncher = true;
    options.launcher = {"env"};
  }
  SECTION("SYCL-only workload needs no selector or unrelated device probe") {
    inclusion = "include_programs = ['sycl_cts_*']\n";
    fs::remove(options.artifacts / "opencl" / ("conformance-device" + Fixture.extension().string()));
  }
  SECTION("OpenCL-only workload needs no selector") { inclusion = "include_programs = ['opencl_cts_*']\n"; }
  SECTION("explicit target selection still narrows the run") { options.selectors = {"sycl"}; }
  SECTION("no program matches anywhere is an error") {
    inclusion = "include_programs = ['absent_*']\n";
    empty = true;
  }
  SECTION("no cases match anywhere is an error") { empty = true; }
  std::ofstream(directory.path / "workloads/short.toml")
      << inclusion << (empty && inclusion.empty() ? "specs = ['[absent]']\n" : "specs = ['[pass]']\n");
  if (empty) {
    CHECK_THROWS_WITH(run(options), "conformance workload selected no tests: short");
  } else {
    CHECK(run(options) == 0);
    for (const auto &report : fs::directory_iterator(options.output / (options.direct ? "direct" : "fixture"))) {
      const auto junit = read(report.path() / "junit.xml");
      CHECK(junit.contains("opencl_cts_fixture") == ((options.direct || options.selectors.empty()) && !inclusion.contains("sycl_cts")));
      CHECK(junit.contains("sycl_cts_fixture") == (!inclusion.contains("opencl_cts")));
    }
    if (options.workloads.empty()) options.workloads = directory.path / "workloads";
    const auto *const backend = !inclusion.contains("opencl_cts") ? "sycl" : "opencl";
    const auto target = prepareTarget(options, loadWorkload(options),
                                      {.id = backend, .backend = backend, .architecture = std::nullopt, .environment = {}, .skips = {}},
                                      directory.path / "probe");
    if (!target) FAIL("probe target was omitted");
    CHECK(target->config.deviceLock == !(options.direct || options.isolatedLauncher));
    CHECK(target->config.device == "pci-0123456789abcdef0123456789abcdef");
  }
}

TEST_CASE("case results report passes, failures and skips by full name", "[driver]") {
  TemporaryDirectory const directory;
  const auto artifact = fixtureArtifact(directory.path / "artifacts/opencl");
  const auto workloads = directory.path / "workloads";
  const auto reports = directory.path / "reports";
  const auto longProgram = std::string(80, '.') + std::string(100, 'x');
  fs::copy_file(Fixture, artifact / (longProgram + Fixture.extension().string()));
  fs::copy_file(Fixture, artifact / ("conformance-device" + Fixture.extension().string()));
  std::ofstream(artifact / "test-programs.txt", std::ios::app) << longProgram << "\t10\tcatch2\n";
  std::ofstream(artifact / "artifact.toml") << "backend = 'opencl'\n";
  fs::create_directories(workloads);
  std::ofstream(workloads / "short.toml") << "specs = ['[fixture],[failure]']\n";
  auto environment = baseEnvironment();
  environment[conformance::environment::JobCount] = "2";
  const auto result = runProcess({Driver.string(), "run", "--direct", "--artifacts", artifact.parent_path().string(), "--output",
                                  reports.string(), "--workloads", workloads.string(), "opencl"},
                                 directory.path, environment, 20s, {}, true);
  INFO(result.output);
  INFO(result.error);
  REQUIRE(result.status != 0);
  CHECK(result.output.contains("Passed"));
  CHECK(result.output.contains("***Failed"));
  CHECK(result.output.contains("Skipped"));
  CHECK(result.output.contains("full output:"));
  CHECK(result.output.contains("opencl/" + longProgram + "/not selected failure"));
  for (const auto &report : fs::directory_iterator(reports / "direct")) {
    const auto junit = read(report.path() / "junit.xml");
    CHECK(junit.contains("opencl/" + longProgram + "/not selected failure"));
    bool selected = false;
    for (const auto &entry : fs::recursive_directory_iterator(report.path()))
      if (entry.path().filename() == "output.log" && read(entry.path()).contains("wrong shard or spec selected")) selected = true;
    CHECK(selected);
    CHECK(junit.contains("quote&quot; unicode"));
    CHECK(junit.contains("<skipped message=\"native skip fixture\"/>"));
    CHECK(!read(report.path() / "short.toml").contains("extends"));
    RunOptions resolved;
    resolved.workloads = report.path();
    const auto workload = loadWorkload(resolved);
    CHECK(workload.specs == std::vector<std::string>{"[fixture],[failure]"});
    CHECK(workload.excludePrograms.empty());
  }
}

TEST_CASE("parallel discovery reports progress before probes finish and preserves inventory order", "[driver][process]") {
  TemporaryDirectory directory;
  const auto artifacts = directory.path / "artifacts";
  const auto workloads = directory.path / "workloads";
  const auto reports = directory.path / "reports";
  fs::create_directories(workloads);
  std::ofstream(workloads / "short.toml") << "specs = ['[pass]']\n";
  for (const auto *backend : {"opencl", "sycl"}) {
    const auto artifact = fixtureArtifact(artifacts / backend);
    fs::copy_file(Fixture, artifact / ("conformance-device" + Fixture.extension().string()));
    std::ofstream(artifact / "artifact.toml") << "backend = '" << backend << "'\n";
    std::ofstream(artifact / "probe-barrier") << "wait for test release";
  }
  auto environment = baseEnvironment();
  environment[conformance::environment::JobCount] = "2";
  int interruption = 0;
  bool fail = false;
  SECTION("both routes complete") {}
  SECTION("a failed probe prevents case execution") {
    fail = true;
    std::ofstream(artifacts / "sycl/probe-failure") << "fail";
  }
  SECTION("SIGTERM stops every active probe") { interruption = SIGTERM; }
  SECTION("SIGINT stops every active probe") { interruption = SIGINT; }
  const auto output = directory.path / "driver.log";
  std::ofstream log(output);
  auto running = std::async(std::launch::async, [&] {
    return runProcess({Driver.string(), "run", "--direct", "--artifacts", artifacts.string(), "--output", reports.string(), "--workloads",
                       workloads.string(), "opencl", "sycl"},
                      directory.path, environment, 20s, {}, false, &log);
  });
  // The probes block until released, so progress observed here precedes their completion.
  const auto deadline = std::chrono::steady_clock::now() + 5s;
  const auto reported = [&](const std::string &progress) {
    return progress.contains("conformance discovering opencl") && progress.contains("conformance discovering sycl");
  };
  while ((!fs::exists(artifacts / "opencl/probe-ready") || !fs::exists(artifacts / "sycl/probe-ready") || !reported(read(output)))
         && std::chrono::steady_clock::now() < deadline)
    std::this_thread::sleep_for(5ms);
  CHECK(fs::exists(artifacts / "opencl/probe-ready"));
  CHECK(fs::exists(artifacts / "sycl/probe-ready"));
  CHECK(reported(read(output)));
  if (interruption) {
    int32_t parent = 0;
    int32_t first = 0;
    int32_t second = 0;
    std::ifstream(artifacts / "opencl/probe-pids") >> parent >> first;
    std::ifstream(artifacts / "sycl/probe-pids") >> parent >> second;
    REQUIRE(parent > 0);
    REQUIRE(first > 0);
    REQUIRE(second > 0);
    REQUIRE(kill(parent, interruption) == 0);
    CHECK(running.wait_for(5s) == std::future_status::ready);
    CHECK(running.get().status == 128 + interruption);
    CHECK(kill(first, 0) == -1);
    CHECK(kill(second, 0) == -1);
    return;
  }
  for (const auto *backend : {"opencl", "sycl"})
    std::ofstream(artifacts / backend / "probe-release") << "go";
  const auto result = running.get();
  INFO(read(output));
  REQUIRE((result.status == 0) == !fail);
  for (const auto &report : fs::directory_iterator(reports / "direct")) {
    if (fail) {
      CHECK_FALSE(fs::exists(report.path() / "junit.xml"));
      continue;
    }
    const auto junit = read(report.path() / "junit.xml");
    CHECK(junit.find("opencl/") < junit.find("sycl/"));
  }
}

TEST_CASE("bounded workloads exclude CUDA regressions that walk billions of indices", "[driver][workload-budget]") {
  for (const auto &name : {"short", "long", "xlong"}) {
    DYNAMIC_SECTION(name) {
      RunOptions options;
      options.workloads = fs::path(CONFORMANCE_PROFILE_DIRECTORY).parent_path() / "workloads";
      options.workload = name;
      const auto workload = loadWorkload(options);
      Catch::TestSpecParser parser(Catch::getRegistryHub().getTagAliasRegistry());
      for (const auto &spec : workload.specs)
        parser.parse(spec);
      const auto selection = parser.testSpec();
      for (const auto &test :
           {"regressions/cuda-thrust/for-each-with-big-indexes", "regressions/cuda-thrust/adjacent-difference-with-big-indexes"}) {
        CAPTURE(test);
        const Catch::TestCaseInfo info("", {test, "[unified][regression]"}, {__FILE__, __LINE__});
        CHECK_FALSE(selection.matches(info));
      }
      const Catch::TestCaseInfo shortCase("", {"stress/i8/full/dependency_diamond", "[unified]"}, {__FILE__, __LINE__});
      CHECK(selection.matches(shortCase));
    }
  }
}

TEST_CASE("short runs only the image programs inside the case budget", "[driver][workload-budget]") {
  RunOptions options;
  options.workloads = fs::path(CONFORMANCE_PROFILE_DIRECTORY).parent_path() / "workloads";
  options.workload = "short";
  const auto workload = loadWorkload(options);
  const auto selected = [&](const std::string &program) { return conformance::driver::programSelected(workload, program); };
  CHECK(selected("opencl_cts_cl_copy_images"));
  CHECK(selected("opencl_cts_cl_fill_images"));
  CHECK(selected("opencl_cts_cl_read_write_images"));
  CHECK(selected("opencl_cts_image_streams"));
  Catch::TestSpecParser parser(Catch::getRegistryHub().getTagAliasRegistry());
  for (const auto &spec : workload.specs)
    parser.parse(spec);
  const auto selection = parser.testSpec();
  const auto caseSelected = [&](const std::string &name) {
    return selection.matches(Catch::TestCaseInfo("", {name, "[opencl]"}, {__FILE__, __LINE__}));
  };
  CHECK(caseSelected("cts/opencl/image_streams/2D"));
  CHECK_FALSE(caseSelected("cts/opencl/image_streams/2Darray"));
  CHECK_FALSE(caseSelected("cts/opencl/image_streams/3D"));
}

TEST_CASE("xlong includes the same bounded CTS selections as standalone workloads", "[driver][workload-budget]") {
  RunOptions options;
  options.workloads = fs::path(CONFORMANCE_PROFILE_DIRECTORY).parent_path() / "workloads";
  options.workload = "xlong";
  const auto full = loadWorkload(options);
  REQUIRE(full.specs.size() == 1);
  for (const auto *name : {"opencl-cts-bounded", "sycl-cts-bounded", "vulkan-cts-bounded"}) {
    options.workload = name;
    const auto bounded = loadWorkload(options);
    REQUIRE(bounded.specs.size() == 1);
    CHECK(full.specs.front().starts_with(bounded.specs.front()));
    for (const auto &pattern : bounded.excludePrograms)
      CHECK(full.excludePrograms ^ contains(pattern));
    CHECK(full.vulkanCases == bounded.vulkanCases);
  }
  options.workload = "short";
  const auto compact = loadWorkload(options);
  for (const auto &name : compact.vulkanCases)
    CHECK(full.vulkanCases ^ contains(name));
}

TEST_CASE("iteration workloads retain every miniapp", "[driver][workload-budget]") {
  for (const auto *name : {"short", "long", "xlong", "miniapps"}) {
    DYNAMIC_SECTION(name) {
      RunOptions options;
      options.workloads = fs::path(CONFORMANCE_PROFILE_DIRECTORY).parent_path() / "workloads";
      options.workload = name;
      const auto workload = loadWorkload(options);
      Catch::TestSpecParser parser(Catch::getRegistryHub().getTagAliasRegistry());
      for (const auto &spec : workload.specs)
        parser.parse(spec);
      const auto selection = parser.testSpec();
      for (const auto *app : {"babelstream", "minibude", "cloverleaf", "tealeaf"}) {
        CAPTURE(app);
        for (const auto &program :
             {std::string(app), fmt::format("{}_omp_target", app), fmt::format("{}_kokkos", app), fmt::format("{}_sycl_acc", app)}) {
          CAPTURE(program);
          CHECK(workload.excludePrograms ^ none_match([&](const auto &pattern) { return conformance::globMatches(pattern, program); }));
        }
        CHECK((workload.includePrograms.empty()
               || workload.includePrograms ^ exists([&](const auto &pattern) { return conformance::globMatches(pattern, app); })));
        const auto identity = fmt::format("miniapps/{}/omp-target", app);
        const Catch::TestCaseInfo info("", {identity, "[miniapp]"}, {__FILE__, __LINE__});
        CHECK(selection.matches(info));
      }
      if (std::string_view(name) == "miniapps") {
        for (const auto *app : {"ggml", "imgui"}) {
          const auto program = fmt::format("miniapp_{}_vulkan", app);
          CHECK(workload.includePrograms ^ exists([&](const auto &pattern) { return conformance::globMatches(pattern, program); }));
          const auto identity = fmt::format("miniapps/{}/vulkan/example", app);
          const Catch::TestCaseInfo info("", {identity, "[miniapps]"}, {__FILE__, __LINE__});
          CHECK(selection.matches(info));
        }
        const Catch::TestCaseInfo unrelated("", {"core/copy", "[unified]"}, {__FILE__, __LINE__});
        CHECK_FALSE(selection.matches(unrelated));
      }
    }
  }
}

TEST_CASE("long and xlong select exactly the bounded HeCBench programs", "[driver][workload-budget]") {
  RunOptions options;
  options.workloads = fs::path(CONFORMANCE_PROFILE_DIRECTORY).parent_path() / "workloads";
  options.workload = "hecbench-bounded";
  const auto bounded = loadWorkload(options);
  REQUIRE(!bounded.includePrograms.empty());
  for (const auto *name : {"short", "long", "xlong"}) {
    DYNAMIC_SECTION(name) {
      options.workload = name;
      const auto workload = loadWorkload(options);
      const bool runsBounded = std::string_view(name) != "short";
      const auto selected = [&](const std::string &program) { return conformance::driver::programSelected(workload, program); };
      for (const std::string program : {"hecbench_lud", "hecbench_bfs", "hecbench_mdh"}) {
        CAPTURE(program);
        CHECK(!selected(program));
      }
      for (const auto &program : bounded.includePrograms) {
        CAPTURE(program);
        CHECK(selected(program) == runsBounded);
      }
      for (const auto &[program, arguments] : bounded.programArguments) {
        CAPTURE(program);
        CHECK((workload.programArguments.contains(program) && workload.programArguments.at(program) == arguments) == runsBounded);
      }
    }
  }
}

static std::vector<std::string> interpreterPrograms() {
  std::ifstream input(fs::path(CONFORMANCE_PROFILE_DIRECTORY).parent_path() / "interpreters/Packages.cmake");
  REQUIRE(input);
  std::vector<std::string> programs;
  std::string line;
  while (std::getline(input, line)) {
    const auto middle = line.find("_programs ");
    if (!line.starts_with("set(conformance_interpreter_package_") || middle == std::string::npos) continue;
    std::istringstream words(line.substr(middle + std::string("_programs ").size()));
    for (std::string word; words >> word;) {
      if (word.ends_with(')')) word.pop_back();
      if (!word.empty()) programs.push_back(word);
    }
  }
  return programs;
}

TEST_CASE("xlong selects each interpreter program's measured case set", "[driver][workload-budget]") {
  const std::map<std::string, std::string> expected = {
      {"python_numba", ""},
      {"python_nvml", ""},
      {"python_triton", ""},
      {"python_triton_amd", ""},
      {"python_cupy", "interpreters-cupy"},
      {"python_amdsmi", ""},
      {"python_torch", "interpreters-torch"},
      {"python_torch_amd", ""},
      {"julia_babelstream_cuda", ""},
      {"julia_tests_cuda", ""},
      {"julia_babelstream_amdgpu", ""},
      {"julia_tests_amdgpu", ""},
      {"julia_babelstream_oneapi", ""},
      {"julia_tests_oneapi", ""},
      {"julia_babelstream_ka", ""},
  };
  RunOptions options;
  options.workloads = fs::path(CONFORMANCE_PROFILE_DIRECTORY).parent_path() / "workloads";
  options.workload = "xlong";
  const auto xlong = loadWorkload(options);
  const auto load = [&](const std::string &name) {
    options.workload = name;
    return loadWorkload(options);
  };
  std::set<std::string> listing{"unbounded"};
  std::map<std::string, std::set<std::string>> boundedNames;
  for (const auto *name : {"interpreters-cupy", "interpreters-torch", "interpreters-torch-amd"}) {
    const auto bounded = load(name);
    REQUIRE(!bounded.includeCases.empty());
    for (const auto &pattern : bounded.includeCases) {
      std::string instantiated = pattern;
      std::replace(instantiated.begin(), instantiated.end(), '*', 'x');
      listing.insert(instantiated);
      boundedNames[name].insert(instantiated);
    }
  }
  const auto programs = interpreterPrograms();
  REQUIRE(!programs.empty());
  for (const auto *workloadName : {"long", "xlong"}) {
    DYNAMIC_SECTION(workloadName) {
      const auto workload = load(workloadName);
      for (const auto &program : programs) {
        CAPTURE(program);
        INFO("interpreter program is missing from this test");
        REQUIRE(expected.contains(program));
        const auto scoped = conformance::driver::caseFilter(workload, program);
        const auto bounded = std::string_view(workloadName) == "xlong" && program == "python_torch_amd"
                                 ? std::string{"interpreters-torch-amd"}
                                 : expected.at(program);
        if (bounded.empty()) {
          CHECK(scoped.includeCases.empty());
          CHECK(scoped.excludeCases.empty());
        } else {
          const auto source = load(bounded);
          CHECK(scoped.includeCases == source.includeCases);
          CHECK(scoped.excludeCases == source.excludeCases);
        }
        for (const auto &name : listing) {
          CAPTURE(name);
          const auto wanted = bounded.empty() || boundedNames.at(bounded).contains(name);
          CHECK(conformance::driver::caseSelected(workload, scoped, name) == wanted);
        }
      }
    }
  }
  const auto unrelated = conformance::driver::caseFilter(load("xlong"), "unified");
  CHECK(unrelated.includeCases.empty());
  CHECK(unrelated.excludeCases.empty());
  CHECK(load("all").programCases.empty());
  CHECK(!conformance::driver::programSelected(load("long"), "python_torch_amd"));
  CHECK(conformance::driver::programSelected(load("xlong"), "python_torch_amd"));
  {
    const auto bounded = load("interpreters-torch-amd");
    CHECK(conformance::driver::programSelected(bounded, "python_torch_amd"));
    REQUIRE(!bounded.includeCases.empty());
    const auto scoped = conformance::driver::caseFilter(bounded, "python_torch_amd");
    for (const auto &pattern : bounded.includeCases) {
      CAPTURE(pattern);
      std::string instantiated = pattern;
      std::replace(instantiated.begin(), instantiated.end(), '*', 'x');
      CHECK(conformance::driver::caseSelected(bounded, scoped, instantiated));
    }
  }
}

TEST_CASE("xlong adds the f16 full beta-zero gemm case only to hip unified programs", "[driver][workload-budget]") {
  TemporaryDirectory const directory;
  const auto artifact = directory.path / "artifact";
  const auto reports = directory.path / "reports";
  fs::create_directories(artifact);
  std::ofstream(artifact / "test-programs.txt") << "unified\t10\tcatch2\nminibude\t10\tcatch2\n";
  const auto writeProgram = [&](const std::string &name) {
    const auto path = artifact / name;
    std::ofstream(path) << R"(#!/bin/sh
printf '{"version":1,"listings":{"tests":[{"name":"existing/case"}'
case "$*" in *edge/blas/f16/full/beta_zero_gemm*) printf ',{"name":"edge/blas/f16/full/beta_zero_gemm"}' ;; esac
printf ']}}\n'
)";
    fs::permissions(path, fs::perms::owner_exec | fs::perms::owner_read, fs::perm_options::add);
  };
  writeProgram("unified");
  writeProgram("minibude");
  RunOptions options;
  options.workloads = fs::path(CONFORMANCE_PROFILE_DIRECTORY).parent_path() / "workloads";
  options.workload = "xlong";
  const auto has = [](const std::vector<ScheduledCase> &tests, std::string_view program, std::string_view identity) {
    return tests ^ exists([&](const ScheduledCase &test) { return test.program == program && test.identity == identity; });
  };
  const auto count = [](const std::vector<ScheduledCase> &tests, std::string_view program, std::string_view identity) {
    return static_cast<size_t>(std::count_if(
        tests.begin(), tests.end(), [&](const ScheduledCase &test) { return test.program == program && test.identity == identity; }));
  };
  const auto discover = [&](const char *backend) {
    auto env = baseEnvironment();
    env[conformance::environment::TargetBackendName] = backend;
    return discoverCases(options, loadWorkload(options), artifact, env, "target", reports);
  };
  const auto *const identity = "edge/blas/f16/full/beta_zero_gemm";
  const auto hip = discover("hip");
  CHECK(count(hip, "unified", identity) == 1);
  CHECK(has(hip, "unified", "existing/case"));
  CHECK_FALSE(has(hip, "minibude", identity));
  CHECK(has(hip, "minibude", "existing/case"));
  for (const auto *backend : {"cuda", "sycl", "hsa", "opencl", "levelzero", "vulkan"}) {
    CAPTURE(backend);
    const auto tests = discover(backend);
    CHECK_FALSE(has(tests, "unified", identity));
    CHECK(has(tests, "unified", "existing/case"));
  }
  options.workload = "long";
  CHECK_FALSE(has(discover("hip"), "unified", identity));
}

TEST_CASE("interpreters-bounded keeps the numba and cupy modules", "[driver][workload-budget]") {
  RunOptions options;
  options.workloads = fs::path(CONFORMANCE_PROFILE_DIRECTORY).parent_path() / "workloads";
  options.workload = "interpreters-bounded";
  const auto workload = loadWorkload(options);
  const auto selected = [&](const std::string &program, const std::string &name) {
    return conformance::driver::caseSelected(workload, conformance::driver::caseFilter(workload, program), name);
  };
  CHECK(selected("python_numba", "cudadrv/test_events.py::TestCudaEvent::test_event_elapsed"));
  CHECK(selected("python_numba", "cudapy/test_array.py::TestCudaArray::test_gpu_array_zero_length"));
  CHECK_FALSE(selected("python_numba", "cudapy/test_math.py::TestCudaMath::test_math_sin"));
  CHECK(selected("python_cupy", "cupy_tests/core_tests/test_raw.py::TestRawJitify::test_jitify"));
  CHECK_FALSE(selected("python_cupy", "cupy_tests/core_tests/test_carray.py::TestCArray32BitBoundary::test"));
}

TEST_CASE("imported workloads carry their case filters scoped to their programs", "[driver][workload-budget]") {
  const TemporaryDirectory directory;
  std::ofstream(directory.path / "source.toml")
      << "specs = ['*']\ninclude_programs = ['alpha_*']\ninclude_cases = ['kept/*']\nexclude_cases = ['dropped/*']\n";
  std::ofstream(directory.path / "parent.toml") << "specs = ['*']\nadd_workloads = ['source']\n";
  RunOptions options;
  options.workloads = directory.path;
  options.workload = "parent";
  const auto workload = loadWorkload(options);
  const auto scoped = conformance::driver::caseFilter(workload, "alpha_one");
  CHECK(scoped.includeCases == std::vector<std::string>{"kept/*"});
  CHECK(scoped.excludeCases == std::vector<std::string>{"dropped/*"});
  const auto unrelated = conformance::driver::caseFilter(workload, "beta_one");
  CHECK(unrelated.includeCases.empty());
  CHECK(unrelated.excludeCases.empty());
}

TEST_CASE("workload program case filters round trip through TOML", "[driver]") {
  Workload workload;
  workload.programCases.push_back(
      ProgramCases{.program = "alpha_*", .includeCases = {"kept/*"}, .excludeCases = {"dropped/*"}, .specs = {}, .backends = {}});
  std::string buffer;
  REQUIRE(!glz::write_toml(workload, buffer));
  Workload parsed;
  REQUIRE(!glz::read_toml(parsed, buffer));
  REQUIRE(parsed.programCases.size() == 1);
  CHECK(parsed.programCases.front().program == "alpha_*");
  CHECK(parsed.programCases.front().includeCases == std::vector<std::string>{"kept/*"});
  CHECK(parsed.programCases.front().excludeCases == std::vector<std::string>{"dropped/*"});
}

TEST_CASE("a case that skipped every function is not a pass", "[driver]") {
  TemporaryDirectory directory;
  const auto skipped = directory.path / "skipped.log";
  std::ofstream(skipped) << "acos...\nSkipping function #0\nacos passed\nPASSED sub-test.\n";
  CHECK(skippedEveryFunction(skipped) == std::optional<std::string>{"every function was skipped"});
  const auto tested = directory.path / "tested.log";
  std::ofstream(tested) << "acos...\n  1:  acos fp32  rlx....Wimp pass\t0.00 @ 0x0p+0\nacos passed\nPASSED 4 of 4 sub-tests.\n";
  CHECK(!skippedEveryFunction(tested));
  const auto mixed = directory.path / "mixed.log";
  std::ofstream(mixed) << "Skipping function #3\n  1:  acos fp32  rlx....Wimp pass\t0.00 @ 0x0p+0\nPASSED 4 of 4 sub-tests.\n";
  CHECK(!skippedEveryFunction(mixed));
}

TEST_CASE("HeCBench output classification separates verified and unverified runs", "[driver]") {
  using conformance::driver::classifyHecbenchOutput;
  using conformance::driver::HecbenchOutcome;
  CHECK(classifyHecbenchOutput("result: PASS\n", false) == HecbenchOutcome::Pass);
  CHECK(classifyHecbenchOutput("Test Passed\n", false) == HecbenchOutcome::Pass);
  CHECK(classifyHecbenchOutput("Verification: FAIL\n", false) == HecbenchOutcome::Fail);
  CHECK(classifyHecbenchOutput("PASS\nkernel FAILED\n", false) == HecbenchOutcome::Fail);
  CHECK(classifyHecbenchOutput("Failed to open input\n", false) == HecbenchOutcome::Fail);
  CHECK(classifyHecbenchOutput("elapsed 1.2 s\n", false) == HecbenchOutcome::Completion);
  CHECK(classifyHecbenchOutput("", true) == HecbenchOutcome::TimeLimit);
  CHECK(classifyHecbenchOutput("PASS\n", true) == HecbenchOutcome::TimeLimit);
}

TEST_CASE("hecbench workloads include the corpus and the bounded selection", "[driver][workload-budget]") {
  RunOptions options;
  options.workloads = fs::path(CONFORMANCE_PROFILE_DIRECTORY).parent_path() / "workloads";
  options.workload = "hecbench";
  const auto full = loadWorkload(options);
  options.workload = "hecbench-bounded";
  const auto bounded = loadWorkload(options);
  REQUIRE(!bounded.includePrograms.empty());
  CHECK(full.includePrograms ^ exists([](const auto &pattern) { return conformance::globMatches(pattern, "hecbench_lud"); }));
  for (const auto &pattern : bounded.includePrograms) {
    CAPTURE(pattern);
    CHECK(full.includePrograms ^ exists([&](const auto &fullPattern) { return conformance::globMatches(fullPattern, pattern); }));
  }
  CHECK(bounded.includePrograms ^ exists([](const auto &pattern) { return pattern == "hecbench_laplace"; }));
  CHECK(bounded.includePrograms ^ none_match([](const auto &pattern) { return pattern == "hecbench_mdh"; }));
  CHECK(bounded.includePrograms ^ none_match([](const auto &pattern) { return pattern == "hecbench_assert"; }));
  CHECK(conformance::driver::programSelected(full, "hecbench_assert"));
  for (const auto &[program, arguments] : bounded.programArguments) {
    CAPTURE(program);
    CHECK(bounded.includePrograms ^ exists([&](const auto &pattern) { return pattern == program; }));
  }
  CHECK(bounded.programArguments.at("hecbench_minimod").empty());
  CHECK(full.excludePrograms.empty());
  CHECK(bounded.excludePrograms.empty());
}

TEST_CASE("imported workloads admit their programs past excludes and inherit through extends", "[driver][workload-budget]") {
  const TemporaryDirectory directory;
  std::ofstream(directory.path / "source.toml")
      << "specs = ['*']\ninclude_programs = ['hecbench_a']\n[program_arguments]\nhecbench_a = ['1']\nhecbench_z = ['9']\n";
  std::ofstream(directory.path / "bare.toml") << "specs = ['*']\n";
  std::ofstream(directory.path / "parent.toml") << "specs = ['*']\nexclude_programs = ['hecbench_*']\nadd_workloads = ['source']\n";
  std::ofstream(directory.path / "child.toml")
      << "extends = 'parent'\nexclude_programs = ['hecbench_*', 'other']\n[program_arguments]\nhecbench_a = ['2']\n";
  std::ofstream(directory.path / "narrow.toml") << "specs = ['*']\ninclude_programs = ['other']\nadd_workloads = ['source', 'bare']\n";
  std::ofstream(directory.path / "loop.toml") << "specs = ['*']\nadd_workloads = ['loop']\n";
  RunOptions options;
  options.workloads = directory.path;
  const auto load = [&](const char *name) {
    options.workload = name;
    return loadWorkload(options);
  };
  using conformance::driver::programSelected;
  const auto parent = load("parent");
  CHECK(programSelected(parent, "hecbench_a"));
  CHECK(!programSelected(parent, "hecbench_b"));
  CHECK(parent.programArguments.at("hecbench_a") == std::vector<std::string>{"1"});
  const auto child = load("child");
  CHECK(programSelected(child, "hecbench_a"));
  CHECK(!programSelected(child, "hecbench_b"));
  CHECK(!programSelected(child, "other"));
  CHECK(child.programArguments.at("hecbench_a") == std::vector<std::string>{"2"});
  CHECK(child.programArguments.at("hecbench_z") == std::vector<std::string>{"9"});
  const auto narrow = load("narrow");
  CHECK(programSelected(narrow, "other"));
  CHECK(programSelected(narrow, "hecbench_a"));
  CHECK(!programSelected(narrow, "unrelated"));
  CHECK_THROWS_AS(load("loop"), std::invalid_argument);
}

TEST_CASE("workload program arguments override inherited ones", "[driver][workload-budget]") {
  const TemporaryDirectory directory;
  std::ofstream(directory.path / "base.toml") << "specs = ['*']\n[program_arguments]\nhecbench_first = ['1']\nhecbench_second = ['2']\n";
  std::ofstream(directory.path / "child.toml") << "extends = 'base'\nspecs = ['*']\n[program_arguments]\nhecbench_second = ['3', '4']\n";
  RunOptions options;
  options.workloads = directory.path;
  options.workload = "child";
  const auto workload = loadWorkload(options);
  CHECK(workload.programArguments.at("hecbench_first") == std::vector<std::string>{"1"});
  CHECK(workload.programArguments.at("hecbench_second") == std::vector<std::string>{"3", "4"});
}

TEST_CASE("hecbench programs expose one case and classify its run", "[driver]") {
  const TemporaryDirectory directory;
  const auto artifact = directory.path / "artifact";
  const auto reports = directory.path / "reports";
  fs::create_directories(artifact);
  fs::create_directories(reports);
  std::ofstream(artifact / "test-programs.txt") << "hecbench_demo\t2\thecbench\t512\nhecbench_hang\t1\thecbench\n"
                                                   "hecbench_args\t2\thecbench\nhecbench_complete\t2\thecbench\n"
                                                   "hecbench_crash\t2\thecbench\n";
  for (const auto &[name, body] : std::vector<std::pair<std::string, std::string>>{
           {"hecbench_demo", "#!/bin/sh\necho PASS\n"},
           {"hecbench_hang", "#!/bin/sh\nsleep 5\n"},
           {"hecbench_args", "#!/bin/sh\necho \"args: $@\"\necho \"pwd: $(pwd)\"\necho PASS\n"},
           {"hecbench_complete", "#!/bin/sh\necho 'elapsed 1.2 s'\n"},
           {"hecbench_crash", "#!/bin/sh\necho 'starting'\nexit 3\n"}}) {
    const auto path = artifact / name;
    std::ofstream(path) << body;
    fs::permissions(path, fs::perms::owner_exec | fs::perms::owner_read, fs::perm_options::add);
  }
  Workload workload;
  workload.specs = {"*"};
  workload.includePrograms = {"hecbench_*"};
  const RunOptions options;
  const auto tests = discoverCases(options, workload, artifact, {}, "cuda-sass/sm_89", reports);
  REQUIRE(tests.size() == 5);
  CHECK(tests[0].identity == "hecbench_demo");
  CHECK(tests[0].program == "hecbench_demo");
  CHECK(tests[0].timeoutSeconds == 2);
  CHECK(tests[0].memoryMegabytes == 512);
  CHECK(tests[1].memoryMegabytes == 0);
  CHECK(tests[1].identity == "hecbench_hang");
  CHECK(tests[2].identity == "hecbench_args");
  CHECK(tests[3].identity == "hecbench_complete");
  CHECK(tests[4].identity == "hecbench_crash");

  ExecutionConfig configuration;
  configuration.directory = artifact.string();
  configuration.reportDirectory = (reports / "demo").string();
  const auto passed = executeCase(configuration, tests[0]);
  CHECK(passed.status == 0);
  CHECK(passed.classification == "pass");
  configuration.reportDirectory = (reports / "hang").string();
  const auto limited = executeCase(configuration, tests[1]);
  CHECK(limited.classification == "time limit");
  CHECK(limited.status != 0);

  configuration.reportDirectory = (reports / "args").string();
  configuration.programArguments = {{"hecbench_args", {"--flag", "custom_val"}}};
  const auto working = directory.path / "working";
  fs::create_directories(working);
  configuration.programDirectories = {{"hecbench_args", working.string()}};
  const auto withArgs = executeCase(configuration, tests[2]);
  CHECK(withArgs.status == 0);
  CHECK(withArgs.classification == "pass");
  const auto output = read(reports / "args" / "hecbench_args" / "0" / "output.log");
  CHECK(output.contains("args: --flag custom_val"));
  CHECK(output.contains("pwd: " + working.string()));

  configuration.programArguments.clear();
  configuration.programDirectories.clear();
  configuration.reportDirectory = (reports / "complete").string();
  const auto completed = executeCase(configuration, tests[3]);
  CHECK(completed.status == 0);
  CHECK(completed.classification == "completion");
  CHECK(completed.message == "completion only");
  configuration.reportDirectory = (reports / "crash").string();
  const auto crashed = executeCase(configuration, tests[4]);
  CHECK(crashed.status == 3);
  CHECK(crashed.classification == "fail");
}

TEST_CASE("hecbench completion-only cases are reported apart from passes", "[driver][process]") {
  const TemporaryDirectory directory;
  const auto artifact = directory.path / "artifacts/opencl";
  fs::create_directories(artifact);
  fs::copy_file(Fixture, artifact / ("conformance-device" + Fixture.extension().string()));
  std::ofstream(artifact / "artifact.toml") << "backend = 'opencl'\n";
  std::ofstream(artifact / "test-programs.txt")
      << "hecbench_pass\t10\thecbench\nhecbench_complete\t10\thecbench\nhecbench_crash\t10\thecbench\n";
  for (const auto &[name, body] :
       std::vector<std::pair<std::string, std::string>>{{"hecbench_pass", "#!/bin/sh\necho 'result: PASS'\n"},
                                                        {"hecbench_complete", "#!/bin/sh\necho 'elapsed 1.2 s'\n"},
                                                        {"hecbench_crash", "#!/bin/sh\necho 'starting'\nexit 3\n"}}) {
    const auto path = artifact / name;
    std::ofstream(path) << body;
    fs::permissions(path, fs::perms::owner_exec | fs::perms::owner_read, fs::perm_options::add);
  }
  const auto workloads = directory.path / "workloads";
  fs::create_directories(workloads);
  std::ofstream(workloads / "ci.toml") << "specs = ['*']\ninclude_programs = ['hecbench_*']\n";
  const auto reports = directory.path / "reports";
  auto environment = baseEnvironment();
  environment[conformance::environment::JobCount] = "1";
  const auto result = runProcess({Driver.string(), "run", "--direct", "--artifacts", artifact.parent_path().string(), "--output",
                                  reports.string(), "--workloads", workloads.string(), "--workload", "ci", "opencl"},
                                 directory.path, environment, 30s, {}, true);
  INFO(result.output);
  CHECK(result.status == 1);
  CHECK(result.output.contains("1 passed, 1 completion only, 0 skipped, 1 failed (0 time limit)"));
  REQUIRE(fs::exists(reports / "direct"));
  for (const auto &report : fs::directory_iterator(reports / "direct")) {
    const auto junit = read(report.path() / "junit.xml");
    CHECK(junit.contains("tests=\"3\""));
    CHECK(junit.contains("failures=\"1\""));
    CHECK(junit.contains("skipped=\"1\""));
    CHECK(junit.contains("name=\"opencl/hecbench_complete/hecbench_complete\""));
    CHECK(junit.contains("<skipped message=\"completion only\"/>"));
    CHECK(junit.contains("name=\"opencl/hecbench_crash/hecbench_crash\""));
    CHECK(junit.contains("<failure type=\"fail\" message=\"exit status 3\"/>"));
  }
}

TEST_CASE("a hecbench case without its input fails", "[driver][process]") {
  const TemporaryDirectory directory;
  const auto artifact = directory.path / "artifacts/opencl";
  const auto data = artifact / "data/hecbench";
  fs::create_directories(data);
  fs::copy_file(Fixture, artifact / ("conformance-device" + Fixture.extension().string()));
  std::ofstream(artifact / "artifact.toml") << "backend = 'opencl'\n";
  const std::vector<std::pair<std::string, std::string>> programs{
      {"hecbench_argument", "echo PASS"},
      {"hecbench_assigned", "echo PASS"},
      {"hecbench_overridden", "echo PASS"},
      {"hecbench_printed", "echo 'Bad file path data/input.bin: (nil), No such file or directory'"},
      {"hecbench_hung", "echo 'Unable to open data file ./data/points.1 for reading'; exec sleep 5"},
      {"hecbench_silent", "echo 'elapsed 1.2 s'"},
      {"hecbench_similar", "echo 'wrote decompression.txt'"}};
  {
    std::ofstream manifest(artifact / "test-programs.txt");
    for (const auto &[name, body] : programs) {
      manifest << name << (name == "hecbench_hung" ? "\t1" : "\t10") << "\thecbench\n";
      const auto path = artifact / name;
      std::ofstream(path) << "#!/bin/sh\n: > \"$0.ran\"\n" << body << "\n";
      fs::permissions(path, fs::perms::owner_exec | fs::perms::owner_read, fs::perm_options::add);
    }
  }
  std::ofstream(data / "hecbench-arguments.json")
      << R"({"hecbench_argument": ["inputs/100k.txt", "17"], "hecbench_assigned": ["--file=points.dat"],)"
      << R"( "hecbench_overridden": ["inputs/large.txt"]})";
  const auto workloads = directory.path / "workloads";
  fs::create_directories(workloads);
  std::ofstream(workloads / "ci.toml")
      << "specs = ['*']\ninclude_programs = ['hecbench_*']\n[program_arguments]\nhecbench_overridden = ['1000']\n";
  const auto run = [&](const fs::path &reports) {
    for (const auto &[name, body] : programs)
      fs::remove(artifact / (name + ".ran"));
    auto environment = baseEnvironment();
    environment[conformance::environment::JobCount] = "1";
    const auto result = runProcess({Driver.string(), "run", "--direct", "--artifacts", artifact.parent_path().string(), "--output",
                                    reports.string(), "--workloads", workloads.string(), "--workload", "ci", "opencl"},
                                   directory.path, environment, 60s, {}, true);
    INFO(result.output);
    REQUIRE(fs::exists(reports / "direct"));
    std::string junit;
    for (const auto &report : fs::directory_iterator(reports / "direct"))
      junit = read(report.path() / "junit.xml");
    return junit;
  };
  const auto failure = [](const std::string &message) { return R"(<failure type="fail" message=")" + message + R"("/>)"; };

  const auto unlisted = run(directory.path / "unlisted");
  std::ofstream(data / "hecbench-missing-data.txt") << "\n";
  const auto empty = run(directory.path / "empty");
  for (const auto &junit : {unlisted, empty}) {
    CHECK(junit.contains("failures=\"1\""));
    CHECK(!junit.contains("missing input"));
  }

  std::ofstream(data / "hecbench-missing-data.txt") << "hecbench_argument|inputs/100k.txt\n"
                                                       "hecbench_assigned|points.dat\n"
                                                       "hecbench_hung|./data/points.1\n"
                                                       "hecbench_overridden|inputs/large.txt\n"
                                                       "hecbench_printed|data/input.bin\n"
                                                       "hecbench_silent|data/input.bin\n"
                                                       "hecbench_similar|compression.txt\n";
  const auto listed = run(directory.path / "listed");
  CHECK(listed.contains("failures=\"4\""));
  CHECK(listed.contains(failure("missing input inputs/100k.txt")));
  CHECK(listed.contains(failure("missing input points.dat")));
  CHECK(listed.contains(failure("missing input data/input.bin")));
  CHECK(listed.contains(failure("missing input ./data/points.1")));
  CHECK(!fs::exists(artifact / "hecbench_argument.ran"));
  CHECK(!fs::exists(artifact / "hecbench_assigned.ran"));
  CHECK(fs::exists(artifact / "hecbench_printed.ran"));
  CHECK(fs::exists(artifact / "hecbench_overridden.ran"));
  CHECK(fs::exists(artifact / "hecbench_silent.ran"));
  CHECK(fs::exists(artifact / "hecbench_similar.ran"));
}

TEST_CASE("hecbench programs run with the environment their manifest entry sets", "[driver][process]") {
  const TemporaryDirectory directory;
  const auto artifact = directory.path / "artifacts/opencl";
  const auto data = artifact / "data/hecbench";
  fs::create_directories(data);
  fs::copy_file(Fixture, artifact / ("conformance-device" + Fixture.extension().string()));
  std::ofstream(artifact / "artifact.toml") << "backend = 'opencl'\n";
  std::ofstream(artifact / "test-programs.txt") << "hecbench_datapath\t10\thecbench\n";
  const auto program = artifact / "hecbench_datapath";
  std::ofstream(program) << "#!/bin/sh\nprintf '%s' \"$DATAPATH\" > \"$0.datapath\"\necho PASS\n";
  fs::permissions(program, fs::perms::owner_exec | fs::perms::owner_read, fs::perm_options::add);
  std::ofstream(data / "hecbench-environment.txt") << "hecbench_datapath|DATAPATH|../prna-cuda/data_tables\n";
  const auto workloads = directory.path / "workloads";
  fs::create_directories(workloads);
  std::ofstream(workloads / "ci.toml") << "specs = ['*']\ninclude_programs = ['hecbench_*']\n";
  auto environment = baseEnvironment();
  environment[conformance::environment::JobCount] = "1";
  const auto result = runProcess({Driver.string(), "run", "--direct", "--artifacts", artifact.parent_path().string(), "--output",
                                  (directory.path / "reports").string(), "--workloads", workloads.string(), "--workload", "ci", "opencl"},
                                 directory.path, environment, 60s, {}, true);
  INFO(result.output);
  CHECK(read(artifact / "hecbench_datapath.datapath") == "../prna-cuda/data_tables");
}

TEST_CASE("hecbench model artifacts resolve qualified and unqualified program arguments", "[driver][process]") {
  const TemporaryDirectory directory;
  const auto run = [&](const std::string &name, const std::string &suffix, const std::string &program, const std::string &defaults,
                       const std::string &expected, const auto &writeWorkloads) {
    const auto root = directory.path / name;
    const auto artifact = root / "artifacts/opencl";
    const auto data = artifact / "data/hecbench";
    const auto workloads = root / "workloads";
    const auto reports = root / "reports";
    fs::create_directories(data);
    fs::create_directories(workloads);
    fs::copy_file(Fixture, artifact / ("conformance-device" + Fixture.extension().string()));
    std::ofstream(artifact / "artifact.toml") << "backend = 'opencl'\n";
    std::ofstream(artifact / "test-programs.txt") << program << "\t20\thecbench\n";
    const auto script = artifact / program;
    std::ofstream(script) << "#!/bin/sh\nif [ \"$*\" = '" << expected
                          << "' ]; then echo PASS; else echo \"FAIL: wrong arguments: $*\"; fi\n";
    fs::permissions(script, fs::perms::owner_exec | fs::perms::owner_read, fs::perm_options::add);
    std::ofstream(data / "hecbench-program-suffix.txt") << suffix;
    std::ofstream(data / "hecbench-arguments.json") << defaults;
    writeWorkloads(workloads);
    auto environment = baseEnvironment();
    environment[conformance::environment::JobCount] = "1";
    const auto result = runProcess({Driver.string(), "run", "--direct", "--artifacts", (root / "artifacts").string(), "--output",
                                    reports.string(), "--workloads", workloads.string(), "--workload", "ci", "opencl"},
                                   root, environment, 30s, {}, true);
    INFO(name);
    INFO(result.output);
    INFO(result.error);
    CHECK(result.status == 0);
    CHECK(result.output.contains("1 passed"));
  };
  const auto single = [&](const std::string &entries) {
    return [entries](const fs::path &workloads) {
      std::ofstream(workloads / "ci.toml") << "specs = ['*']\ninclude_programs = ['hecbench_*']\n[program_arguments]\n" << entries;
    };
  };
  for (const std::string suffix : {"_hip", "_sycl", "_omp"}) {
    const auto model = suffix.substr(1);
    run("unqualified-" + model, suffix, "hecbench_demo_" + model, R"({"hecbench_demo_)" + model + R"(": ["shipped"]})", "unqualified",
        single("hecbench_demo = ['unqualified']\n"));
  }
  run("qualified", "_hip", "hecbench_gibbs_hip", R"({"hecbench_gibbs_hip": ["shipped"]})", "qualified",
      single("hecbench_gibbs = ['unqualified']\nhecbench_gibbs_hip = ['qualified']\n"));
  run("suffix-benchmark-hip", "_hip", "hecbench_foo_hip_hip", R"({"hecbench_foo_hip_hip": ["shipped"]})", "suffix_name",
      single("hecbench_foo = ['wrong']\nhecbench_foo_hip = ['suffix_name']\n"));
  run("suffix-benchmark-cuda", "", "hecbench_foo_hip", R"({"hecbench_foo_hip": ["shipped"]})", "shipped",
      single("hecbench_foo = ['wrong']\n"));
  run("extends", "_hip", "hecbench_demo_hip", R"({"hecbench_demo_hip": ["shipped"]})", "child", [](const fs::path &workloads) {
    std::ofstream(workloads / "base.toml")
        << "specs = ['*']\ninclude_programs = ['hecbench_*']\n[program_arguments]\nhecbench_demo = ['base']\n";
    std::ofstream(workloads / "ci.toml") << "extends = 'base'\n[program_arguments]\nhecbench_demo = ['child']\n";
  });
}

TEST_CASE("a program whose discovery fails is one failed case and the others still run", "[driver]") {
  const TemporaryDirectory directory;
  const auto artifact = directory.path / "artifact";
  const auto reports = directory.path / "reports";
  fs::create_directories(artifact);
  fs::create_directories(reports);
  std::ofstream(artifact / "test-programs.txt") << "alpha_broken\t2\tcases\nbeta_listed\t2\tcases\ngamma_marked\t2\tcases\n";
  for (const auto &[name, body] : std::vector<std::pair<std::string, std::string>>{
           {"alpha_broken", "#!/bin/sh\necho 'ERROR: LoadError: CUDA driver not found' >&2\nexit 1\n"},
           {"beta_listed", "#!/bin/sh\necho one\necho two\n"},
           {"gamma_marked", "#!/bin/sh\necho 'conformance-classification: missing entry point'\nexit 1\n"}}) {
    const auto path = artifact / name;
    std::ofstream(path) << body;
    fs::permissions(path, fs::perms::owner_exec | fs::perms::owner_read, fs::perm_options::add);
  }
  Workload workload;
  workload.specs = {"*"};
  const RunOptions options;
  const auto tests = discoverCases(options, workload, artifact, {}, "cuda-sass/sm_86", reports);
  REQUIRE(tests.size() == 4);
  CHECK(tests[0].program == "alpha_broken");
  CHECK(tests[1].program == "beta_listed");
  CHECK(tests[1].identity == "one");
  CHECK(tests[2].identity == "two");
  CHECK(tests[3].program == "gamma_marked");

  ExecutionConfig configuration;
  configuration.directory = artifact.string();
  configuration.reportDirectory = (reports / "run").string();
  const auto broken = executeCase(configuration, tests[0]);
  CHECK(broken.status == 1);
  CHECK(broken.classification == "unclassified");
  CHECK(broken.output.contains("test discovery failed for cuda-sass/sm_86/alpha_broken (exit 1)"));
  CHECK(broken.output.contains("CUDA driver not found"));
  CHECK(executeCase(configuration, tests[3]).classification == "missing entry point");
}

TEST_CASE("discovery prints the capability gaps a listing reports", "[driver]") {
  const TemporaryDirectory directory;
  const auto artifact = directory.path / "artifact";
  const auto reports = directory.path / "reports";
  fs::create_directories(artifact);
  fs::create_directories(reports);
  std::ofstream(artifact / "test-programs.txt") << "gap_listed\t2\tcases\n";
  const auto path = artifact / "gap_listed";
  std::ofstream(path) << "#!/bin/sh\necho '# collected by the package suite'\necho '# capability gap: gap_listed: no code for sm_86'\n";
  fs::permissions(path, fs::perms::owner_exec | fs::perms::owner_read, fs::perm_options::add);
  Workload workload;
  workload.specs = {"*"};
  std::ostringstream const console;
  auto *const standard = std::cout.rdbuf(console.rdbuf());
  const auto tests = discoverCases(RunOptions{}, workload, artifact, {}, "cuda-sass/sm_86", reports);
  std::cout.rdbuf(standard);
  CHECK(tests.empty());
  CHECK(console.str() == "[cuda-sass/sm_86/gap_listed discovery] # capability gap: gap_listed: no code for sm_86\n");
}

TEST_CASE("case inventories accept package test identifiers and reject malformed lines", "[driver]") {
  const auto cases = listedCases("# collected by the package suite\n"
                                 "cudadrv/test_driver.py::test_init\n"
                                 "\n"
                                 "cudapy/test_atomics.py::TestAtomics::test_add[1]\n",
                                 "python_numba");
  REQUIRE(cases.size() == 2);
  CHECK(cases[0].name == "cudadrv/test_driver.py::test_init");
  CHECK(cases[1].name == "cudapy/test_atomics.py::TestAtomics::test_add[1]");
  CHECK(cases[0].group.empty());
  CHECK(listedCases("", "empty").empty());
  CHECK_THROWS(listedCases("same\nsame\n", "duplicate"));
  CHECK_THROWS(listedCases("tab\tinside\tmore\n", "tab"));
  CHECK_THROWS(listedCases("tab\t\n", "empty group"));
  CHECK_THROWS(listedCases(std::string_view{"nul\0inside\n", 11}, "nul"));
}

TEST_CASE("case inventories carry the batch group of each case", "[driver]") {
  const auto cases = listedCases("a.py::one\ta.py\na.py::two\ta.py\nb.py::one\tb.py\nsolo\n", "python_numba");
  REQUIRE(cases.size() == 4);
  CHECK(cases[0].name == "a.py::one");
  CHECK(cases[0].group == "a.py");
  CHECK(cases[1].group == "a.py");
  CHECK(cases[2].group == "b.py");
  CHECK(cases[3].group.empty());
}

TEST_CASE("case inventories carry the device count a case requires", "[driver]") {
  const auto cases = listedCases("a.py::one\ta.py\t2\na.py::two\ta.py\nsolo\n", "python_cupy");
  REQUIRE(cases.size() == 3);
  CHECK(cases[0].group == "a.py");
  CHECK(cases[0].requiredDevices == 2);
  CHECK(cases[1].requiredDevices == 0);
  CHECK(cases[2].requiredDevices == 0);
  CHECK_THROWS(listedCases("a\tg\t0\n", "zero"));
  CHECK_THROWS(listedCases("a\tg\ttwo\n", "text"));
  CHECK_THROWS(listedCases("a\tg\t2x\n", "suffix"));
  CHECK_THROWS(listedCases("a\tg\t\n", "empty count"));
  CHECK_THROWS(listedCases("a\t\t2\n", "empty group"));
  CHECK_THROWS(listedCases("a\tg\t2\t2\n", "extra field"));
}

TEST_CASE("case classification markers carry known failure kinds only", "[driver]") {
  CHECK(caseClassification("noise\nconformance-classification: missing entry point\n") == "missing entry point");
  CHECK(caseClassification("conformance-classification: emulator defect\nconformance-classification: race\n") == "race");
  CHECK(caseClassification("conformance-classification: missing code for the target\n") == "missing code for the target");
  CHECK(caseClassification("conformance-classification: package mismatch\n") == "package mismatch");
  CHECK(caseClassification("conformance-classification: unclassified\n") == "unclassified");
  CHECK(caseClassification("nothing\n").empty());
  CHECK_THROWS(caseClassification("conformance-classification: flaky\n"));
}

TEST_CASE("Google Test inventories retain parameterised cases and reject duplicates", "[driver]") {
  const auto names = gtestCaseNames("Driver.\n  Opens\n  DISABLED_Old\nParam/Copy.\n  Case/0  # GetParam() = 8\n  Case/1\n", "levelzero");
  CHECK(names == std::vector<std::string>{"Driver.Opens", "Param/Copy.Case/0", "Param/Copy.Case/1"});
  CHECK_THROWS(gtestCaseNames("  Orphan\n", "levelzero"));
  CHECK_THROWS(gtestCaseNames("Driver.\n  Duplicate\n  Duplicate\n", "levelzero"));
}

TEST_CASE("skip reasons are extracted from Catch2 output and Google Test XML", "[driver]") {
  CHECK(catchSkipReason("noise\n\nunified/src/a.hpp:1: SKIPPED:\nexplicitly with message:\n  device lacks fp64\n\n===\n")
        == "device lacks fp64");
  CHECK(catchSkipReason("x: SKIPPED:\nexplicitly with messages:\n  first\n  second\n\n===\n") == "first; second");
  CHECK(catchSkipReason("x: SKIPPED:\n\n===\n").empty());
  CHECK(catchSkipReason("passed\n").empty());
  const auto xml = [](const std::string &detail) {
    return "<testsuites tests=\"1\"><testsuite name=\"Driver\" tests=\"1\"><testcase name=\"Opens\" status=\"run\" result=\"skipped\">\n"
           "      <skipped message=\"ignored\"><![CDATA["
           + detail + "]]></skipped>\n</testcase></testsuite></testsuites>\n";
  };
  CHECK(gtestSkipReason(xml("a.cpp:7\nSkipped\nno peer access")) == "no peer access");
  CHECK(gtestSkipReason(xml("a.cpp:7\nSkipped\n")).empty());
  CHECK(gtestSkipReason("<testsuites/>").empty());
}

TEST_CASE("Google Test XML results classify skipped cases and reject unknown results", "[driver]") {
  const auto xml = [](const std::string &result) {
    return "<testsuites tests=\"1\"><testsuite name=\"Driver\" tests=\"1\">"
           "<testcase name=\"Opens\" status=\"run\" result=\""
           + result + "\" time=\"0\" classname=\"Driver\"/></testsuite></testsuites>\n";
  };
  CHECK(gtestSkipped(xml("skipped")));
  CHECK_FALSE(gtestSkipped(xml("completed")));
  CHECK_THROWS(gtestSkipped(xml("suppressed")));
  CHECK_THROWS(gtestSkipped("<testsuites tests=\"0\"/>"));
}

TEST_CASE("Google Test typed suites carry TypeParam comments on the suite line", "[driver]") {
  const auto names =
      gtestCaseNames("RocprimTests/0.  # TypeParam = params<unsigned char, common::custom_type<int, int> >\n  Shuffle\n  Scan\n"
                     "RocprimTests/1.  # TypeParam = params<int>\n  Shuffle\nPlain.\n  Case\n",
                     "vendor_hip_rocprim_tests");
  CHECK(names == std::vector<std::string>{"RocprimTests/0.Shuffle", "RocprimTests/0.Scan", "RocprimTests/1.Shuffle", "Plain.Case"});
  CHECK_THROWS(gtestCaseNames("  # TypeParam = int\n  Case\n", "vendor_hip_rocprim_tests"));
  CHECK_THROWS(gtestCaseNames("NoSuffix  # TypeParam = int\n  Case\n", "vendor_hip_rocprim_tests"));
}

TEST_CASE("levelzero case patterns restrict only Level Zero Google Test programs", "[driver]") {
  const std::vector<std::string> patterns{"zeDriver*"};
  CHECK(gtestCaseSelected("levelzero_cts_driver", "zeDriverTests.Get", patterns));
  CHECK_FALSE(gtestCaseSelected("levelzero_cts_driver", "zeDeviceTests.Get", patterns));
  CHECK(gtestCaseSelected("vendor_hip_rocprim_tests", "RocprimIntrinsicsTests/0.ShuffleXor", patterns));
  CHECK(gtestCaseSelected("levelzero_cts_driver", "zeDeviceTests.Get", {}));
}

TEST_CASE("native shards select exact names including Catch metacharacters", "[driver]") {
  const auto names = listFixture();
  REQUIRE(names.size() == 2);
  for (uint32_t index = 0; index < names.size(); ++index) {
    auto arguments = catchShardArguments({"[fixture]"}, index, static_cast<uint32_t>(names.size()));
    arguments.insert(arguments.begin(), Fixture.string());
    const auto result = runProcess(arguments, Fixture.parent_path(), baseEnvironment(), 10s, {}, true);
    CHECK(result.status == (index == 0 ? 0 : 4));
  }
  CHECK_THROWS(catchShardArguments({}, 1, 1));
  CHECK_THROWS(catchShardArguments({}, 0, 0));
}

TEST_CASE("case filters keep each Catch shard on the case it reports", "[driver]") {
  TemporaryDirectory const directory;
  const auto artifact = fixtureArtifact(directory.path / "artifact");
  const auto names = listFixture();
  Workload workload;
  workload.specs = {"[fixture]"};
  SECTION("exclusion") { workload.excludeCases = {"a comma*"}; }
  SECTION("inclusion") { workload.includeCases = {names[1]}; }
  const auto tests = discoverCases(RunOptions{}, workload, artifact, baseEnvironment(), "fixture", directory.path / "reports");
  REQUIRE(tests.size() == 1);
  CHECK(tests[0].identity == names[1]);
  ExecutionConfig const config{.directory = artifact.string(),
                               .reportDirectory = directory.path.string(),
                               .device = {},
                               .environment = baseEnvironment(),
                               .launcher = {},
                               .skips = {},
                               .specs = workload.specs,
                               .deviceLock = false,
                               .jitPrograms = {},
                               .jitFailures = {},
                               .programArguments = {},
                               .programSpecs = {},
                               .programDirectories = {},
                               .programMissingInputs = {},
                               .programEnvironment = {}};
  const auto result = executeCase(config, tests[0]);
  CHECK(result.status == SkipReturnCode);
  CHECK(result.message == "native skip fixture");
}

TEST_CASE("workload case patterns load and append across tiers", "[driver]") {
  WorkloadFields fields;
  REQUIRE(!glz::read_toml(fields, std::string("include_cases = ['python_numba::*']\nadd_include_cases = ['julia/*']\n")));
  if (fields.includeCases && fields.addIncludeCases) {
    CHECK(*fields.includeCases == std::vector<std::string>{"python_numba::*"});
    CHECK(*fields.addIncludeCases == std::vector<std::string>{"julia/*"});
  } else {
    FAIL("expected include_cases and add_include_cases to be present");
  }
}

TEST_CASE("several workload specs select the union of their cases", "[driver]") {
  auto arguments = catchShardArguments({"[pass]", "[skip]"}, 0, 1);
  arguments.insert(arguments.begin(), Fixture.string());
  const auto result = runProcess(arguments, Fixture.parent_path(), baseEnvironment(), 10s, {}, true);
  CHECK(result.status == 0);
}

TEST_CASE("case shards interleave the cases of every target and keep their Catch shards", "[driver]") {
  const auto targets = [] {
    std::vector<TargetExecution> result;
    for (const auto &[id, cases] : std::vector<std::pair<std::string, uint32_t>>{{"first", 5}, {"second", 1}, {"third", 2}}) {
      TargetExecution target{.id = id, .config = {}, .tests = {}};
      for (uint32_t index = 0; index < cases; ++index)
        target.tests.push_back(
            {.identity = fmt::format("{}{}", id, index), .program = "p", .timeoutSeconds = 1, .index = index, .count = cases});
      result.push_back(std::move(target));
    }
    return result;
  };
  std::vector<std::string> selected;
  for (const auto *shard : {"0/3", "1/3", "2/3"}) {
    auto sharded = targets();
    selectCaseShard(sharded, shard);
    for (const auto &target : sharded) {
      CHECK_FALSE(target.tests.empty());
      for (const auto &test : target.tests)
        selected.push_back(test.identity);
    }
  }
  CHECK(selected == std::vector<std::string>{"first0", "first3", "third0", "first1", "first4", "third1", "first2", "second0"});
  auto last = targets();
  selectCaseShard(last, "2/3");
  REQUIRE(last.size() == 2);
  CHECK(last[0].tests[0].index == 2);
  CHECK(last[0].tests[0].count == 5);
  for (const auto *invalid : {"", "1", "3/3", "0/0", "a/2", "1/2/3", "-1/2"}) {
    auto rejected = targets();
    CHECK_THROWS(selectCaseShard(rejected, invalid));
  }
}

TEST_CASE("cases on one physical device run one at a time while other devices run concurrently", "[driver]") {
  const auto target = [](std::string id, std::string device, bool lock) {
    TargetExecution result{.id = std::move(id), .config = {}, .tests = {}};
    result.config.device = std::move(device);
    result.config.deviceLock = lock;
    for (uint32_t index = 0; index < 4; ++index)
      result.tests.push_back(
          {.identity = fmt::format("case{}", index), .program = "fixture", .timeoutSeconds = 10, .index = index, .count = 4});
    return result;
  };
  const std::vector<TargetExecution> targets{target("first", "pci-a", true), target("second", "pci-a", true),
                                             target("other", "pci-b", true), target("cpu", "unknown", true),
                                             target("unlocked", "pci-a", false)};
  std::mutex mutex;
  std::map<std::string, int32_t> active;
  int32_t running = 0;
  int32_t peak = 0;
  bool exclusive = true;
  const auto reports = runCases(targets, 8, [&](const ExecutionConfig &config, const ScheduledCase &test) {
    {
      const std::scoped_lock lock(mutex);
      peak = std::max(peak, ++running);
      if (config.deviceLock) {
        int32_t locked = 0;
        for (const auto &[device, count] : active)
          locked += count;
        exclusive = exclusive && active[config.device] == 0 && active["unknown"] == 0 && (config.device != "unknown" || locked == 0);
        ++active[config.device];
      }
    }
    std::this_thread::sleep_for(20ms);
    {
      const std::scoped_lock lock(mutex);
      --running;
      if (config.deviceLock) --active[config.device];
    }
    if (!config.deviceLock && test.index == 3) throw std::runtime_error("executor failure");
    return CaseResult{.status = config.deviceLock ? 0 : SkipReturnCode, .output = {}, .message = {}, .classification = {}};
  });
  CHECK(exclusive);
  CHECK(peak >= 2);
  REQUIRE(reports.size() == 20);
  CHECK(reports[0].name == "first/fixture/case0");
  CHECK(reports[4].name == "second/fixture/case0");
  CHECK(reports[18].result.status == SkipReturnCode);
  CHECK(reports[19].result.status == 2);
  CHECK(reports[19].result.output.contains("executor failure"));
}

TEST_CASE("cases run together only while their memory needs fit the budget", "[driver]") {
  const auto target = [](std::string id, uint32_t megabytes, uint32_t count) {
    TargetExecution result{.id = std::move(id), .config = {}, .tests = {}};
    for (uint32_t index = 0; index < count; ++index)
      result.tests.push_back({.identity = fmt::format("case{}", index),
                              .program = "fixture",
                              .timeoutSeconds = 10,
                              .index = index,
                              .count = count,
                              .discoveryFailure = std::nullopt,
                              .group = std::nullopt,
                              .memoryMegabytes = megabytes});
    return result;
  };
  const auto peakOf = [](const std::vector<TargetExecution> &targets, uint32_t jobs, uint64_t budget, const MemoryProbe &memory = {}) {
    std::mutex mutex;
    int32_t running = 0;
    int32_t peak = 0;
    const auto reports = runCases(
        targets, jobs,
        [&](const ExecutionConfig &, const ScheduledCase &) {
          {
            const std::scoped_lock lock(mutex);
            peak = std::max(peak, ++running);
          }
          std::this_thread::sleep_for(50ms);
          {
            const std::scoped_lock lock(mutex);
            --running;
          }
          return CaseResult{.status = 0, .output = {}, .message = {}, .classification = {}};
        },
        {}, budget, memory);
    for (const auto &report : reports)
      CHECK(report.result.status == 0);
    return peak;
  };
  const auto machine = [](uint64_t available, uint64_t held) -> MemoryProbe {
    return [=] { return std::optional(MemoryUse{.availableMegabytes = available, .heldMegabytes = held}); };
  };
  constexpr uint64_t budget = 8192;
  CHECK(peakOf({target("julia", 4800, 4)}, 2, budget) == 1);
  CHECK(peakOf({target("small", 2048, 4)}, 2, budget) == 2);
  CHECK(peakOf({target("julia", 4800, 2), target("small", 2048, 2)}, 2, budget) == 2);
  CHECK(peakOf({target("unsized", 0, 4)}, 2, budget) == 2);
  CHECK(peakOf({target("oversized", 20000, 2)}, 2, budget) == 1);
  CHECK(peakOf({target("julia", 4800, 4)}, 2, 0) == 2);

  CHECK(peakOf({target("small", 2048, 4)}, 2, budget, machine(4096, 0)) == 2);
  CHECK(peakOf({target("small", 3000, 4)}, 2, budget, machine(4096, 0)) == 1);
  CHECK(peakOf({target("small", 2048, 4)}, 2, budget, machine(2096, 2000)) == 2);
  CHECK(peakOf({target("small", 2048, 4)}, 2, budget, machine(2000, 6000)) == 1);
  CHECK(peakOf({target("oversized", 3000, 2)}, 2, budget, machine(10, 0)) == 1);
  CHECK(peakOf({target("small", 2048, 4)}, 2, 0, machine(10, 0)) == 2);
  CHECK(peakOf({target("small", 2048, 4)}, 2, budget, [] { return std::optional<MemoryUse>{}; }) == 2);
  CHECK(peakOf({target("unsized", 0, 4)}, 2, budget, machine(6000, 0)) == 2);
  CHECK(peakOf({target("julia", 4800, 2), target("unsized", 0, 1)}, 2, 12000, machine(4000, 0)) == 1);
  CHECK(peakOf({target("julia", 4800, 2), target("unsized", 0, 1)}, 2, 12000, machine(5000, 0)) == 2);
}

TEST_CASE("the memory probe is sampled once per poll period, whatever the routes and workers", "[driver]") {
  std::vector<TargetExecution> targets;
  for (uint32_t route = 0; route < 8; ++route) {
    TargetExecution target{.id = fmt::format("route{}", route), .config = {}, .tests = {}};
    for (uint32_t index = 0; index < 2; ++index)
      target.tests.push_back({.identity = fmt::format("case{}", index),
                              .program = "fixture",
                              .timeoutSeconds = 10,
                              .index = index,
                              .count = 2,
                              .discoveryFailure = std::nullopt,
                              .group = std::nullopt,
                              .memoryMegabytes = 2048});
    targets.push_back(std::move(target));
  }
  std::atomic<int64_t> samples = 0;
  const auto start = std::chrono::steady_clock::now();
  const auto reports = runCases(
      targets, 16,
      [](const ExecutionConfig &, const ScheduledCase &) {
        std::this_thread::sleep_for(30ms);
        return CaseResult{.status = 0, .output = {}, .message = {}, .classification = {}};
      },
      {}, 8192,
      [&] {
        ++samples;
        return std::optional(MemoryUse{.availableMegabytes = 10, .heldMegabytes = 0});
      });
  const int64_t periods = (std::chrono::steady_clock::now() - start) / 100ms;
  for (const auto &report : reports)
    CHECK(report.result.status == 0);
  const int64_t taken = samples;
  CHECK(taken >= 1);
  CHECK(taken <= periods + 1);
}

TEST_CASE("the free memory check charges what a program's finished cases measured, and its declared figure before", "[driver]") {
  using Route = std::vector<std::pair<std::string, uint64_t>>;
  struct Peaks {
    size_t casesBeforeAnyFinished = 0;
    size_t cases = 0;
    std::map<std::string, size_t> copies;
  };
  static constexpr uint64_t freeMegabytes = 7000;
  const auto peaksOf = [](uint32_t declared, const std::vector<Route> &routes, bool batched = false) {
    std::vector<TargetExecution> targets;
    std::map<std::string, uint64_t> footprints;
    for (const auto &route : routes) {
      TargetExecution target{.id = fmt::format("route{}", targets.size()), .config = {}, .tests = {}};
      for (const auto &[identity, megabytes] : route) {
        footprints.emplace(identity, megabytes);
        target.tests.push_back({.identity = identity,
                                .program = "fixture",
                                .timeoutSeconds = 10,
                                .index = static_cast<uint32_t>(target.tests.size()),
                                .count = static_cast<uint32_t>(route.size()),
                                .discoveryFailure = std::nullopt,
                                .group = batched ? std::optional<std::string>("group") : std::nullopt,
                                .memoryMegabytes = declared});
      }
      targets.push_back(std::move(target));
    }
    std::mutex mutex;
    std::map<std::string, size_t> running;
    size_t count = 0;
    uint64_t held = 0;
    bool finished = false;
    Peaks peaks;
    const auto execute = [&](const ExecutionConfig &, const ScheduledCase &test) {
      const auto footprint = footprints.at(test.identity);
      {
        const std::scoped_lock lock(mutex);
        held += footprint;
        peaks.cases = std::max(peaks.cases, ++count);
        peaks.copies[test.identity] = std::max(peaks.copies[test.identity], ++running[test.identity]);
        if (!finished) peaks.casesBeforeAnyFinished = std::max(peaks.casesBeforeAnyFinished, count);
      }
      std::this_thread::sleep_for(test.identity == "small" ? 100ms : 600ms);
      {
        const std::scoped_lock lock(mutex);
        held -= footprint;
        --count;
        --running[test.identity];
        finished = true;
      }
      return CaseResult{.status = 0, .output = {}, .message = {}, .classification = {}, .memoryMegabytes = footprint};
    };
    const auto executeBatch = [&](const ExecutionConfig &config, std::span<const ScheduledCase> batch, const CaseSink &sink) {
      for (size_t position = 0; position < batch.size(); ++position)
        sink(position, execute(config, batch[position]));
    };
    const auto reports = runCases(targets, 2, execute, batched ? BatchExecutor(executeBatch) : BatchExecutor(), 10499, [&] {
      const std::scoped_lock lock(mutex);
      return std::optional(MemoryUse{.availableMegabytes = freeMegabytes - std::min(freeMegabytes, held), .heldMegabytes = held});
    });
    for (const auto &report : reports)
      CHECK(report.result.status == 0);
    return peaks;
  };
  const auto twice = [](uint64_t megabytes) { return std::vector<Route>(2, Route{{"a", megabytes}, {"b", megabytes}, {"c", megabytes}}); };

  const auto fitting = peaksOf(4800, twice(3000));
  CHECK(fitting.casesBeforeAnyFinished == 1);
  CHECK(fitting.cases == 2);
  CHECK(peaksOf(4800, twice(3600)).cases == 1);
  CHECK(peaksOf(4800, twice(0)).cases == 1);

  for (const bool batched : {false, true}) {
    CAPTURE(batched);
    const Route first{{"small", 2000}, {"elementwise", 4600}};
    CHECK(peaksOf(4628, {first, {{"elementwise", 4600}}}, batched).copies.at("elementwise") == 1);
    CHECK(peaksOf(4628, {first, {{"reduction", 4600}}}, batched).cases == 2);
  }
}

TEST_CASE("available memory is the lowest of the machine and every limited cgroup above the process", "[driver]") {
  const TemporaryDirectory directory;
  const auto proc = directory.path / "proc";
  const auto cgroups = directory.path / "cgroup";
  const auto write = [](const fs::path &path, std::string_view text) {
    fs::create_directories(path.parent_path());
    std::ofstream(path) << text;
  };
  CHECK_FALSE(availableMemoryMegabytes(proc, cgroups).has_value());
  write(proc / "meminfo", "MemTotal:       16367616 kB\nMemFree:          262144 kB\nMemAvailable:    8388608 kB\n");
  CHECK(availableMemoryMegabytes(proc, cgroups) == 8192);
  write(proc / "self" / "cgroup", "0::/outer/inner\n");
  write(cgroups / "outer" / "memory.max", "max\n");
  write(cgroups / "outer" / "inner" / "memory.max", "4294967296\n");
  write(cgroups / "outer" / "inner" / "memory.current", "3221225472\n");
  write(cgroups / "outer" / "inner" / "memory.stat", "anon 2147483648\ninactive_file 1073741824\n");
  CHECK(availableMemoryMegabytes(proc, cgroups) == 2048);
  write(cgroups / "outer" / "memory.max", "2147483648\n");
  write(cgroups / "outer" / "memory.current", "1610612736\n");
  write(cgroups / "outer" / "memory.stat", "inactive_file 0\n");
  CHECK(availableMemoryMegabytes(proc, cgroups) == 512);
}

TEST_CASE("exclusive cases run with no other case running", "[driver]") {
  const auto target = [](std::string id, const std::string &program, std::string prefix, std::string device, uint32_t count) {
    TargetExecution result{.id = std::move(id), .config = {}, .tests = {}};
    result.config.device = std::move(device);
    for (uint32_t index = 0; index < count; ++index)
      result.tests.push_back(
          {.identity = fmt::format("{}case{}", prefix, index), .program = program, .timeoutSeconds = 10, .index = index, .count = count});
    return result;
  };
  const std::vector<TargetExecution> targets{target("event", "levelzero_cts_test_event", "SyncTimeoutParams/", "", 3),
                                             target("queue", "levelzero_cts_test_cmdqueue", "SyncTimeoutParams/", "pci-a", 2),
                                             target("plain", "fixture", "", "", 8)};
  std::mutex mutex;
  int32_t running = 0;
  int32_t peak = 0;
  int32_t exclusiveCases = 0;
  bool exclusiveRunning = false;
  bool overlap = false;
  const auto reports = runCases(targets, 8, [&](const ExecutionConfig &, const ScheduledCase &test) {
    const bool exclusive = test.program.starts_with("levelzero_");
    {
      const std::scoped_lock lock(mutex);
      if (exclusive ? running > 0 : exclusiveRunning) overlap = true;
      peak = std::max(peak, ++running);
      exclusiveRunning = exclusiveRunning || exclusive;
      exclusiveCases += exclusive;
    }
    std::this_thread::sleep_for(20ms);
    {
      const std::scoped_lock lock(mutex);
      --running;
      if (exclusive) exclusiveRunning = false;
    }
    return CaseResult{.status = 0, .output = {}, .message = {}, .classification = {}};
  });
  CHECK_FALSE(overlap);
  CHECK(exclusiveCases == 5);
  CHECK(peak >= 2);
  REQUIRE(reports.size() == 13);
  for (const auto &report : reports)
    CHECK(report.result.status == 0);
}

TEST_CASE("only the listed cases of a program are exclusive", "[driver]") {
  CHECK(suiteExclusiveCase("julia_tests_oneapi", "kernelabstractions"));
  CHECK_FALSE(suiteExclusiveCase("julia_tests_oneapi", "array"));
  CHECK_FALSE(suiteExclusiveCase("julia_tests_oneapi", "SyncTimeoutParams/case0"));
  for (const auto *program : {"levelzero_cts_test_cmdqueue", "levelzero_cts_test_cmdlist", "levelzero_cts_test_event"}) {
    CHECK(suiteExclusiveCase(program, "SyncTimeoutParams/case0"));
    CHECK_FALSE(suiteExclusiveCase(program, "kernelabstractions"));
  }
}

TEST_CASE("a hung case is killed with its process tree on timeout or interruption", "[driver][process]") {
  TemporaryDirectory directory;
  const auto artifact = directory.path / "artifacts/opencl";
  fs::create_directories(artifact);
  fs::copy_file(Fixture, artifact / Fixture.filename());
  fs::copy_file(Fixture, artifact / ("conformance-device" + Fixture.extension().string()));
  std::ofstream(artifact / "artifact.toml") << "backend = 'opencl'\n";
  const auto workloads = directory.path / "workloads";
  fs::create_directories(workloads);
  std::ofstream(workloads / "short.toml") << "specs = ['[hang],[pass]']\n";
  const auto reports = directory.path / "reports";
  SECTION("timeout") {
    std::ofstream(artifact / "test-programs.txt") << Fixture.stem().string() << "\t1\tcatch2\n";
    RunOptions options;
    options.direct = true;
    options.artifacts = artifact.parent_path();
    options.output = reports;
    options.workloads = workloads;
    options.selectors = {"opencl"};
    CHECK(run(options) == 1);
    const auto hung = hungPids(reports);
    if (!hung) FAIL("hung process ids were not recorded");
    CHECK(exited((*hung)[1]));
    CHECK(exited((*hung)[2]));
    for (const auto &report : fs::directory_iterator(reports / "direct")) {
      const auto junit = read(report.path() / "junit.xml");
      CHECK(junit.contains("hung case\" classname=\"opencl\""));
      CHECK(junit.contains("<failure message=\"timed out after 1 s (exit status 124)\"/>"));
      CHECK(junit.contains("failures=\"1\""));
      bool recorded = false;
      std::string output;
      for (const auto &entry : fs::recursive_directory_iterator(report.path()))
        if (entry.path().filename() == "output.log") {
          const auto text = read(entry.path());
          if (text.contains("process tree timed out after 1 s")) {
            recorded = true;
            output = text;
          }
        }
      INFO(output);
      CHECK(recorded);
      if (executableOnPath("eu-stack") || executableOnPath("gdb")) CHECK(output.contains("stackProbe"));
      else CHECK_FALSE(output.contains("stack dump"));
    }
  }
  SECTION("SIGTERM") {
    std::ofstream(artifact / "test-programs.txt") << Fixture.stem().string() << "\t600\tcatch2\n";
    auto running = std::async(std::launch::async, [&] {
      return runProcess({Driver.string(), "run", "--direct", "--artifacts", artifact.parent_path().string(), "--output", reports.string(),
                         "--workloads", workloads.string(), "opencl"},
                        directory.path, baseEnvironment(), 30s, {}, true);
    });
    const auto deadline = std::chrono::steady_clock::now() + 10s;
    auto hung = hungPids(reports);
    while (!hung && std::chrono::steady_clock::now() < deadline) {
      std::this_thread::sleep_for(10ms);
      hung = hungPids(reports);
    }
    if (!hung) FAIL("hung process ids were not recorded");
    const auto start = std::chrono::steady_clock::now();
    REQUIRE(kill((*hung)[0], SIGTERM) == 0);
    const auto result = running.get();
    INFO(result.output);
    CHECK(result.status == 128 + SIGTERM);
    CHECK(std::chrono::steady_clock::now() - start < 5s);
    CHECK(exited((*hung)[1]));
    CHECK(exited((*hung)[2]));
  }
}

TEST_CASE("an interrupted run keeps finished cases and marks in-flight and unstarted cases not run", "[driver][process]") {
  TemporaryDirectory directory;
  writeInterruptedRunInputs(directory.path);
  const auto reports = directory.path / "reports";
  auto environment = baseEnvironment();
  environment[conformance::environment::JobCount] = "1";
  auto running = std::async(std::launch::async, [&] {
    return runProcess({Driver.string(), "run", "--direct", "--artifacts", (directory.path / "artifacts").string(), "--output",
                       reports.string(), "--workloads", (directory.path / "workloads").string(), "opencl"},
                      directory.path, environment, 30s, {}, true);
  });
  const auto deadline = std::chrono::steady_clock::now() + 10s;
  auto hung = hungPids(reports);
  while (!hung && std::chrono::steady_clock::now() < deadline) {
    std::this_thread::sleep_for(10ms);
    hung = hungPids(reports);
  }
  if (!hung) FAIL("hung process ids were not recorded");
  const auto start = std::chrono::steady_clock::now();
  REQUIRE(kill((*hung)[0], SIGTERM) == 0);
  const auto result = running.get();
  INFO(result.output);
  CHECK(result.status == 128 + SIGTERM);
  CHECK(std::chrono::steady_clock::now() - start < 5s);
  CHECK(exited((*hung)[1]));
  CHECK(exited((*hung)[2]));
  CHECK(result.output.contains("1 passed, 0 completion only, 0 skipped, 0 failed (0 time limit), 2 not run of 3 cases"));
  checkInterruptedReports(reports, fmt::format("interrupted by signal {}", SIGTERM));
}

TEST_CASE("a run past its deadline keeps finished cases and marks in-flight and unstarted cases not run", "[driver][process]") {
  const TemporaryDirectory directory;
  writeInterruptedRunInputs(directory.path);
  const auto reports = directory.path / "reports";
  auto environment = baseEnvironment();
  environment[conformance::environment::JobCount] = "1";
  const auto deadline = std::chrono::system_clock::now() + 10s;
  environment[conformance::environment::Deadline] =
      fmt::to_string(std::chrono::duration_cast<std::chrono::seconds>(deadline.time_since_epoch()).count());
  const auto result = runProcess({Driver.string(), "run", "--direct", "--artifacts", (directory.path / "artifacts").string(), "--output",
                                  reports.string(), "--workloads", (directory.path / "workloads").string(), "opencl"},
                                 directory.path, environment, 30s, {}, true);
  INFO(result.output);
  CHECK(result.status == 124);
  CHECK(std::chrono::system_clock::now() < deadline + 5s);
  CHECK(result.output.contains("1 passed, 0 completion only, 0 skipped, 0 failed (0 time limit), 2 not run of 3 cases"));
  const auto hung = hungPids(reports);
  if (!hung) FAIL("hung process ids were not recorded");
  CHECK(exited((*hung)[0]));
  CHECK(exited((*hung)[1]));
  CHECK(exited((*hung)[2]));
  checkInterruptedReports(reports, "deadline reached");
}

TEST_CASE("isolated routes deduplicate physical variants by artifact ABI", "[driver]") {
  using conformance::profile::ResolvedTarget;
  ResolvedTarget first{.id = "first",
                       .backend = "hip",
                       .architecture = "gfx1030",
                       .environment = {{conformance::environment::DevicePattern, "a"}, {"VALUE", "1"}},
                       .skips = {}};
  auto duplicate = first;
  duplicate.id = "duplicate";
  auto selector = first;
  selector.id = "device";
  selector.environment[conformance::environment::DevicePattern] = "b";
  auto environment = first;
  environment.id = "environment";
  environment.environment["VALUE"] = "2";
  auto architecture = first;
  architecture.id = "architecture";
  architecture.architecture = "gfx1150";
  ResolvedTarget ptx{.id = "cuda-ptx",
                     .backend = "cuda",
                     .architecture = "sm_89",
                     .environment = {{conformance::environment::CudaCodeMode, "ptx"}},
                     .skips = {}};
  ResolvedTarget sass{.id = "cuda-sass",
                      .backend = "cuda",
                      .architecture = "sm_89",
                      .environment = {{conformance::environment::CudaCodeMode, "sass"}},
                      .skips = {}};
  auto clang = ptx;
  clang.id = "cuda-ptx-clang";
  clang.compiler = "clang";
  const std::vector<ResolvedTarget> targets{first, duplicate, selector, environment, architecture, ptx, sass, clang};
  std::vector<std::string> isolated;
  for (const auto &target : uniqueRoutes(targets, true))
    isolated.push_back(target.id);
  CHECK(isolated == std::vector<std::string>{"first", "architecture", "cuda-ptx", "cuda-sass", "cuda-ptx-clang"});
  CHECK(uniqueRoutes(targets, false).size() == targets.size());
}

TEST_CASE("failed tests retain both streams in full and report only the output path", "[driver]") {
  TemporaryDirectory const directory;
  const auto artifact = fixtureArtifact(directory.path / "artifact");
  ExecutionConfig const config{.directory = artifact.string(),
                               .reportDirectory = directory.path.string(),
                               .device = conformance::physicalDeviceKey(conformance::makePciDevice(1, 0, 0, 0)),
                               .environment = baseEnvironment(),
                               .launcher = {},
                               .skips = {},
                               .specs = {"[noisy]"},
                               .deviceLock = false,
                               .jitPrograms = {},
                               .jitFailures = {},
                               .programArguments = {},
                               .programSpecs = {},
                               .programDirectories = {},
                               .programMissingInputs = {},
                               .programEnvironment = {}};
  const auto result =
      executeCase(config, {.identity = "noisy failure", .program = Fixture.stem().string(), .timeoutSeconds = 10, .index = 0, .count = 1});
  INFO(result.output);
  CHECK(result.status != 0);
  CHECK(result.output.size() < 1000);
  CHECK(!result.output.contains("first diagnostic"));
  CHECK(result.output.contains("full output:"));
  const auto recorded = read(directory.path / Fixture.stem() / "0/output.log");
  CHECK(recorded.size() > 60000);
  CHECK(recorded.contains("first diagnostic"));
  CHECK(recorded.contains("last diagnostic"));
  CHECK(recorded.contains("stderr diagnostic"));
}

TEST_CASE("execution preserves skips environment and distinct report paths", "[driver]") {
  TemporaryDirectory const directory;
  const auto artifact = fixtureArtifact(directory.path / "artifact");
  const auto names = listFixture();
  ExecutionConfig config{.directory = artifact.string(),
                         .reportDirectory = directory.path.string(),
                         .device = conformance::physicalDeviceKey(conformance::makePciDevice(1, 0, 0, 0)),
                         .environment = baseEnvironment(),
                         .launcher = {},
                         .skips = {},
                         .specs = {"[fixture]"},
                         .deviceLock = false,
                         .jitPrograms = {},
                         .jitFailures = {},
                         .programArguments = {},
                         .programSpecs = {},
                         .programDirectories = {},
                         .programMissingInputs = {},
                         .programEnvironment = {}};
  config.environment["EXPECTED_ENVIRONMENT"] = "value with spaces";
  config.environment["PROPAGATED_ENVIRONMENT"] = "value with spaces";
  config.environment[conformance::environment::TargetArch] = "";
  CHECK(executeCase(config, {names[0], Fixture.stem().string(), 10, 0, 2}).status == 0);
  const auto native =
      executeCase(config, {.identity = names[1], .program = Fixture.stem().string(), .timeoutSeconds = 10, .index = 1, .count = 2});
  CHECK(native.status == SkipReturnCode);
  CHECK(native.message == "native skip fixture");
  CHECK(fs::is_regular_file(directory.path / Fixture.stem() / "0/result.txt"));
  CHECK(fs::is_directory(directory.path / Fixture.stem() / "1"));
  config.skips = {names[0]};
  const auto profiled =
      executeCase(config, {.identity = names[0], .program = Fixture.stem().string(), .timeoutSeconds = 10, .index = 0, .count = 2});
  CHECK(profiled.status == SkipReturnCode);
  CHECK(profiled.message == "machine profile");
  config.skips = {"blas/*", "edge/blas/*"};
  CHECK(executeCase(config, {"blas/f32/compact/asum", "unified", 10, 0, 2}).status == SkipReturnCode);
  CHECK(executeCase(config, {"edge/blas/f32/compact/gemm", "unified", 10, 0, 2}).status == SkipReturnCode);
  CHECK_FALSE(fs::exists(directory.path / "skips.log"));
}

TEST_CASE("runtime environment reserves owned keys and excludes inherited SDK paths", "[driver]") {
  TemporaryDirectory const directory;
  auto env = baseEnvironment();
  env["LD_LIBRARY_PATH"] = "/host/sdk/lib";
  env["CUDA_HOME"] = "/host/sdk";
  env["ROCBLAS_TENSILE_LIBPATH"] = "stale";
  env["OMP_TARGET_OFFLOAD"] = "DISABLED";
  prepareRuntimeEnvironment(env, directory.path / "artifact", directory.path / "support", {}, "opencl");
  CHECK(env.at("OMP_TARGET_OFFLOAD") == "MANDATORY");
  env[conformance::environment::VulkanCtsTimeoutSeconds] = "7200";
  prepareRuntimeEnvironment(env, directory.path / "artifact", directory.path / "support", {}, "vulkan");
  applySuiteIsolatedEnvironment(env, "vulkan");
  CHECK(env.at(conformance::environment::VulkanCtsTimeoutSeconds) == "7200");
  CHECK(env.at(conformance::environment::IsolatedLauncher) == "1");
  CHECK_FALSE(env.contains(conformance::environment::DevicePattern));
  CHECK_FALSE(env.contains("CUDA_HOME"));
  CHECK_FALSE(env.contains("ROCBLAS_TENSILE_LIBPATH"));
  CHECK(env.at("LD_LIBRARY_PATH") == (directory.path / "artifact/lib").string() + ":" + (directory.path / "support/lib").string());
  for (const auto *key : {conformance::environment::TargetArch, conformance::environment::ReportDir, conformance::environment::TestName,
                          conformance::environment::PhysicalDeviceName, "CUDA_VISIBLE_DEVICES", "HIP_VISIBLE_DEVICES",
                          "ROCR_VISIBLE_DEVICES", "CL_DEVICE_INDEX", "ONEAPI_DEVICE_SELECTOR"})
    CHECK(conformance::reservedEnvironmentKey(key));
  CHECK_FALSE(conformance::reservedEnvironmentKey(conformance::environment::CudaCodeMode));
  CHECK_FALSE(conformance::validEnvironmentEntry("BAD=KEY", "value"));
  CHECK_FALSE(conformance::validEnvironmentEntry("KEY", std::string("bad\0value", 9)));
  ExecutionConfig config;
  applyDeviceProbe(config, {.device = conformance::physicalDeviceKey(conformance::makePciDevice(2, 0, 0, 0)),
                            .environment = {{"CL_DEVICE_INDEX", "2"}}});
  CHECK(config.environment.at("CL_DEVICE_INDEX") == "2");
  CHECK(config.environment.at(conformance::environment::PhysicalDeviceName) == config.device);
  CHECK_THROWS(applyDeviceProbe(config, {config.device, {{"LD_PRELOAD", "unexpected"}}}));
}

TEST_CASE("device count is a validated suite setting kept for runtime programs", "[driver]") {
  const conformance_test::Environment device(conformance::environment::DeviceCount, "2");
  TemporaryDirectory const directory;
  auto env = baseEnvironment();
  CHECK(env.at(conformance::environment::DeviceCount) == "2");
  prepareRuntimeEnvironment(env, directory.path / "artifact", directory.path / "support", {}, "hip");
  CHECK(env.at(conformance::environment::DeviceCount) == "2");
  CHECK_FALSE(conformance::invalidSuiteSetting(conformance::environment::DeviceCount, "2").has_value());
  CHECK(conformance::invalidSuiteSetting(conformance::environment::DeviceCount, "0").has_value());
  CHECK(conformance::invalidSuiteSetting(conformance::environment::DeviceCount, "abc").has_value());
}

TEST_CASE("interpreter directory is forwarded to cases as a suite setting", "[driver]") {
  const conformance_test::Environment directory(conformance::environment::InterpreterDirectory, "/work/interpreters");
  TemporaryDirectory const scratch;
  auto env = baseEnvironment();
  CHECK(env.at(conformance::environment::InterpreterDirectory) == "/work/interpreters");
  prepareRuntimeEnvironment(env, scratch.path / "artifact", scratch.path / "support", {}, "cuda");
  CHECK(env.at(conformance::environment::InterpreterDirectory) == "/work/interpreters");
  CHECK_FALSE(conformance::invalidSuiteSetting(conformance::environment::InterpreterDirectory, "/work/interpreters").has_value());
  CHECK(conformance::reservedEnvironmentKey(conformance::environment::InterpreterDirectory));
}

TEST_CASE("OpenCL CTS arguments are forwarded to cases as a suite setting", "[driver]") {
  const conformance_test::Environment arguments(conformance::environment::OpenclCtsArguments, "-f -2");
  TemporaryDirectory const scratch;
  auto env = baseEnvironment();
  CHECK(env.at(conformance::environment::OpenclCtsArguments) == "-f -2");
  prepareRuntimeEnvironment(env, scratch.path / "artifact", scratch.path / "support", {}, "opencl");
  CHECK(env.at(conformance::environment::OpenclCtsArguments) == "-f -2");
  CHECK_FALSE(conformance::invalidSuiteSetting(conformance::environment::OpenclCtsArguments, "-f -2").has_value());
}

TEST_CASE("named harness variables reach cases without becoming suite settings", "[driver]") {
  const conformance_test::Environment forwarding(conformance::environment::ForwardedEnvironmentKeys, "TEST_FORWARDED_TRACE");
  const conformance_test::Environment forwarded("TEST_FORWARDED_TRACE", "cuda");
  TemporaryDirectory const scratch;
  auto env = baseEnvironment();
  CHECK(env.contains("TEST_FORWARDED_TRACE"));
  CHECK(env["TEST_FORWARDED_TRACE"] == "cuda");
  CHECK_FALSE(suiteEnvironmentKey("TEST_FORWARDED_TRACE"));
  CHECK_FALSE(conformance::invalidSuiteSetting("TEST_FORWARDED_TRACE", "cuda").has_value());
  prepareRuntimeEnvironment(env, scratch.path / "artifact", scratch.path / "support", {}, "cuda");
  CHECK(env.at("TEST_FORWARDED_TRACE") == "cuda");
}

TEST_CASE("PTX-only artifacts warm every program's JIT cache unless an isolated launcher runs them", "[driver][jit]") {
  const std::vector<ScheduledCase> tests{{.identity = "a", .program = "unified", .timeoutSeconds = 10, .index = 0, .count = 3},
                                         {.identity = "b", .program = "minibude", .timeoutSeconds = 10, .index = 1, .count = 3},
                                         {.identity = "c", .program = "unified", .timeoutSeconds = 10, .index = 2, .count = 3}};
  const auto metadata = [](std::string_view code) {
    return ArtifactMetadata{.backend = "cuda",
                            .architecture = "sm_80",
                            .support = {},
                            .code = std::string(code),
                            .glibc = {},
                            .glibcxx = {},
                            .supplements = {}};
  };
  CHECK(jitWarmupPrograms(metadata("ptx"), false, tests) == std::vector<std::string>{"minibude", "unified"});
  CHECK(jitWarmupPrograms(metadata("ptx"), true, tests).empty());
  CHECK(jitWarmupPrograms(metadata("fatbin"), false, tests).empty());
  CHECK(jitWarmupPrograms(metadata(""), false, tests).empty());
}

TEST_CASE("the JIT cache is pinned to a run-owned directory sized to hold the modules", "[driver][jit]") {
  auto env = baseEnvironment();
  env["CUDA_CACHE_DISABLE"] = "1";
  env["CUDA_CACHE_PATH"] = "/home/user/.nv";
  applyJitCacheEnvironment(env, "/work/jit-cache");
  CHECK(env.at("CUDA_CACHE_PATH") == "/work/jit-cache");
  CHECK(env.at("CUDA_CACHE_MAXSIZE") == fmt::to_string(JitCacheMaximumBytes));
  CHECK_FALSE(env.contains("CUDA_CACHE_DISABLE"));
  for (const auto *key : {"CUDA_CACHE_PATH", "CUDA_CACHE_MAXSIZE", "CUDA_CACHE_DISABLE"})
    CHECK(conformance::reservedEnvironmentKey(key));
}

TEST_CASE("JIT warm-up runs one unskipped case per program eagerly and fails that program's cases when it fails", "[driver][jit]") {
  TemporaryDirectory const directory;
  const auto artifact = fixtureArtifact(directory.path / "artifact");
  const auto program = Fixture.stem().string();
  const auto names = listFixture();
  std::vector<TargetExecution> targets;
  for (const auto *id : {"first", "second"}) {
    TargetExecution target{.id = id, .config = {}, .tests = {}};
    target.config.directory = artifact.string();
    target.config.reportDirectory = (directory.path / "reports" / id).string();
    target.config.specs = {"[fixture]"};
    target.config.skips = {names[0]};
    target.config.environment = baseEnvironment();
    target.config.jitPrograms = {program};
    target.tests = {{.identity = names[0], .program = program, .timeoutSeconds = 10, .index = 0, .count = 2},
                    {.identity = names[1], .program = program, .timeoutSeconds = 10, .index = 1, .count = 2}};
    targets.push_back(std::move(target));
  }
  std::mutex mutex;
  std::vector<std::tuple<std::string, std::string, std::string, uint32_t>> seen;
  warmUpJit(targets, 2, 2.0, [&](const ExecutionConfig &config, const ScheduledCase &test) {
    const std::scoped_lock lock(mutex);
    seen.emplace_back(config.reportDirectory, config.environment.at("CUDA_MODULE_LOADING"), test.identity, test.timeoutSeconds);
    return CaseResult{
        .status = config.reportDirectory.contains("second") ? 1 : 0, .output = "boom\n", .message = "exit status 1", .classification = {}};
  });
  REQUIRE(seen.size() == 2);
  for (const auto &[report, loading, identity, timeout] : seen) {
    CHECK(report.ends_with("/warmup"));
    CHECK(loading == "EAGER");
    CHECK(identity == names[1]);
    CHECK(timeout == JitWarmupSeconds * 2);
  }
  CHECK_FALSE(targets[0].config.environment.contains("CUDA_MODULE_LOADING"));
  CHECK(targets[0].config.jitFailures.empty());
  REQUIRE(targets[1].config.jitFailures.contains(program));
  const auto failed = executeCase(targets[1].config, targets[1].tests[1]);
  CHECK(failed.status == 1);
  CHECK(failed.message.contains("JIT warm-up"));
  CHECK(failed.message.contains("exit status 1"));
  CHECK(executeCase(targets[0].config, targets[0].tests[1]).status == SkipReturnCode);
}

TEST_CASE("JIT warm-up skips programs with every case profile-skipped", "[driver][jit]") {
  TargetExecution target{
      .id = "t", .config = {}, .tests = {{.identity = "a", .program = "unified", .timeoutSeconds = 10, .index = 0, .count = 1}}};
  target.config.jitPrograms = {"unified", "absent"};
  target.config.skips = {"unified"};
  std::vector<TargetExecution> targets{std::move(target)};
  warmUpJit(targets, 1, 1.0, [](const ExecutionConfig &, const ScheduledCase &) -> CaseResult { FAIL("no case should run"); });
  CHECK(targets[0].config.jitFailures.empty());
}

TEST_CASE("Fire CLI validates options and preserves raw launcher arguments", "[driver]") {
  char program[] = "conformance";
  char run[] = "run";
  char flag[] = "--launcher";
  char separator[] = "--";
  char command[] = "launcher";
  char space[] = "two words";
  char dash[] = "--child-option";
  char *raw[]{program, run, flag, separator, command, space, dash};
  CHECK(launcherArguments(std::span<char *const>(raw, 7)) == std::vector<std::string>{"launcher", "two words", "--child-option"});
  const auto env = baseEnvironment();
  CHECK(runProcess({Driver.string(), "run", "--unknown-option"}, Fixture.parent_path(), env, 10s, {}, true).status != 0);
  CHECK(runProcess({Driver.string(), "run", "--launcher"}, Fixture.parent_path(), env, 10s, {}, true).status != 0);
}

TEST_CASE("direct CLI rejects profile options and reports missing artifacts without profile lookup", "[driver]") {
  TemporaryDirectory directory;
  const auto invoke = [&](std::vector<std::string> extra) {
    std::vector<std::string> args{Driver.string(),
                                  "run",
                                  "--direct",
                                  "--artifacts",
                                  (directory.path / "artifacts").string(),
                                  "--output",
                                  (directory.path / "output").string(),
                                  "--workloads",
                                  (directory.path / "workloads").string()};
    args.insert(args.end(), extra.begin(), extra.end());
    return runProcess(args, directory.path, baseEnvironment(), 10s, {}, true);
  };
  for (const auto &flag : {"--machine", "--profiles"}) {
    const auto result = invoke({flag, "nonexistent", "vulkan"});
    CHECK(result.status != 0);
    CHECK(result.error.contains("--direct cannot use"));
  }
  const auto empty = invoke({});
  CHECK(empty.status != 0);
  CHECK(empty.error.contains("requires explicit"));
  const auto missing = invoke({"vulkan"});
  CHECK(missing.status != 0);
  CHECK(missing.error.contains("artifact metadata"));
  CHECK(missing.error.contains("vulkan"));
  CHECK_FALSE(fs::exists(directory.path / "output"));
}

TEST_CASE("physical device keys use canonical encoding", "[driver]") {
  CHECK(conformance::physicalDeviceKey(conformance::makePciDevice(0x12345678, 0x9a, 0xbc, 0xde)) == "pci-123456789abcde000000000000000000");
  CHECK(conformance::physicalDeviceKey({conformance::PhysicalDeviceScheme::Unknown, {}}) == "unknown");
  CHECK(conformance::validPhysicalDeviceKey("unknown"));
  CHECK_FALSE(conformance::validPhysicalDeviceKey("reg-00000000000000000000000000000000"));
  CHECK_FALSE(conformance::validPhysicalDeviceKey("host-00000000000000000000000000000000"));
}

TEST_CASE("device selector supports glob patterns", "[driver]") {
  CHECK(conformance::globMatches("*Arc?A750*", "Intel Arc A750 Graphics"));
  CHECK_FALSE(conformance::globMatches("*AMD*", "Intel Arc A750 Graphics"));
  CHECK(conformance::globMatches("", ""));
  CHECK_FALSE(conformance::globMatches("", "a"));
  CHECK(conformance::globMatches("*", ""));
  CHECK(conformance::globMatches("**a**b**", "xaxbx"));
  CHECK(conformance::globMatches("a*b*c", "abbcbc"));
  CHECK_FALSE(conformance::globMatches("a*b*c", "abcb"));
  CHECK(conformance::globMatches("?*?", "ab"));
  CHECK_FALSE(conformance::globMatches("?*?", "a"));
  CHECK_FALSE(conformance::globMatches("a?", "a"));
  CHECK(conformance::globMatches("a?c", "a*c"));
  CHECK_FALSE(conformance::globMatches("a*c", "A-C"));
}

TEST_CASE("driver job count and physical keys reject invalid values", "[driver]") {
  CHECK(configuredJobs("", 0) == 1);
  CHECK(configuredJobs("7", 12) == 7);
  for (const auto *invalid : {"0", "-1", "1x", "4294967296"})
    CHECK_THROWS(configuredJobs(invalid, 1));
  CHECK_FALSE(conformance::validPhysicalDeviceKey("pci-xyz"));
  CHECK(conformance::validPhysicalDeviceKey("pci-0123456789abcdef0123456789abcdef"));
}

TEST_CASE("emulated timeouts grow on smaller hosts and never drop below the recorded budget", "[driver]") {
  CHECK(scaledTimeout(60, 1, 32) == 60);
  CHECK(scaledTimeout(60, 1, 64) == 60);
  CHECK(scaledTimeout(60, 1, 256) == 60);
  CHECK(scaledTimeout(60, 1, 16) == 120);
  CHECK(scaledTimeout(60, 1, 1) == 240);
  CHECK(scaledTimeout(60, 1, 0) == 240);
  CHECK(scaledTimeout(1, 1, 24) == 1);
  CHECK(scaledTimeout(60, 3, 32) == 180);
  CHECK(scaledTimeout(60, 2, 16) == 240);
  CHECK(scaledTimeout(60, 1.5, 32) == 90);
  CHECK(scaledTimeout(UINT32_MAX, 4294967.295, 1) == UINT32_MAX);
}

TEST_CASE("timeout kills a TERM-resistant process tree within a fixed bound", "[driver][process]") {
  const auto start = std::chrono::steady_clock::now();
  const auto result = runProcess({Fixture.string(), "--process-tree"}, Fixture.parent_path(), baseEnvironment(), 250ms, {}, true);
  CHECK(result.status == 124);
  CHECK(std::chrono::steady_clock::now() - start < 5s);
  CHECK(exited(static_cast<int32_t>(std::stoi(result.output))));
}

#ifdef __linux__
TEST_CASE("a timed-out Julia process is asked for a task backtrace", "[driver][process]") {
  const auto result = runProcess({Fixture.string(), "--julia-like"}, Fixture.parent_path(), baseEnvironment(), 250ms, {}, true);
  CHECK(result.timedOut);
  CHECK(result.error.contains("julia task backtrace marker"));
}

TEST_CASE("a timeout capture stops when the run is interrupted", "[driver][process]") {
  const Interruption interruption(std::chrono::steady_clock::now() + std::chrono::milliseconds(800));
  const auto start = std::chrono::steady_clock::now();
  const auto result = runProcess({Fixture.string(), "--julia-stubborn"}, Fixture.parent_path(), baseEnvironment(), 300ms, {}, true);
  CHECK(result.status == 124);
  CHECK(std::chrono::steady_clock::now() - start < 4s);
}
#endif

TEST_CASE("a concurrent timeout leaves another child's output and exit status intact", "[driver][process]") {
  auto stalled = std::async(std::launch::async, [&] {
    return runProcess({Fixture.string(), "--process-tree"}, Fixture.parent_path(), baseEnvironment(), 100ms, {}, true);
  });
  auto inventory = std::async(std::launch::async, [&] { return listFixture(); });
  CHECK(inventory.get().size() == 2);
  CHECK(stalled.get().status == 124);
  CHECK(listFixture().size() == 2);
}

TEST_CASE("only isolated SYCL handler matrices receive the longer timeout", "[driver]") {
  CHECK(suiteTimeout("sycl_cts_handler", 120, true) == CONFORMANCE_SYCL_HANDLER_TIMEOUT_SECONDS);
  CHECK(suiteTimeout("sycl_cts_handler", 120, false) == 120);
  CHECK(suiteTimeout("sycl_cts_handler", 900, true) == 900);
  CHECK(suiteTimeout("sycl_cts_buffer", 120, true) == 120);
}

TEST_CASE("isolated OpenCL launchers preserve inherited CTS workload settings", "[driver]") {
  const std::map<std::string, std::string> configured{{conformance::environment::OpenclCtsAtomicIterationCount, "37"},
                                                      {conformance::environment::OpenclCtsAtomicThreadCount, "64"},
                                                      {conformance::environment::OpenclCtsElementCount, "16384"},
                                                      {conformance::environment::OpenclCtsWimpyOn, "0"},
                                                      {conformance::environment::OpenclCtsTimeoutSeconds, "30"}};
  auto environment = [&] {
    std::list<conformance_test::Environment> overrides;
    for (const auto &[key, value] : configured)
      overrides.emplace_back(key.c_str(), value.c_str());
    return baseEnvironment();
  }();
  applySuiteIsolatedEnvironment(environment, "opencl");
  for (const auto &[key, value] : configured)
    CHECK(environment.at(key) == value);

  environment[conformance::environment::OpenclCtsElementCount] = "";
  applySuiteIsolatedEnvironment(environment, "opencl");
  CHECK(environment.at(conformance::environment::OpenclCtsElementCount).empty());
}

TEST_CASE("dEQP inventories and QPA results preserve failures and skips", "[driver]") {
  const auto names = [](std::string listing) {
    std::istringstream input(std::move(listing));
    return deqpCaseNames(input);
  };
  CHECK(names("GROUP: dEQP-VK.api\nTEST: dEQP-VK.api.test\n") == std::vector<std::string>{"dEQP-VK.api.test"});
  CHECK_THROWS(names("GROUP: dEQP-VK.api\n"));
  CHECK_THROWS(names("TEST: dEQP-VK.a\nTEST: dEQP-VK.a\n"));
  const auto qpa = [](const std::string &status) {
    return "#beginTestCaseResult dEQP-VK.a\n<TestCaseResult CasePath=\"dEQP-VK.a\" Version=\"0.3.4\">"
           "<Result StatusCode=\""
           + status + "\">details</Result></TestCaseResult>\n#endTestCaseResult\n";
  };
  CHECK(deqpResult(qpa("Pass"), "dEQP-VK.a").status == 0);
  CHECK(deqpResult(qpa("Fail"), "dEQP-VK.a").status == 1);
  CHECK(deqpResult(qpa("NotSupported"), "dEQP-VK.a").status == 4);
  CHECK(deqpResult(qpa("QualityWarning"), "dEQP-VK.a").status == 0);
  CHECK(deqpResult(qpa("QualityWarning"), "dEQP-VK.a").statusCode == "QualityWarning");
  CHECK(deqpResult(qpa("CompatibilityWarning"), "dEQP-VK.a").status == 0);
  CHECK(deqpResult(qpa("Waiver"), "dEQP-VK.a").status == 1);
  CHECK_THROWS(deqpResult(qpa("Pass"), "dEQP-VK.b"));
  CHECK_THROWS(deqpResult(qpa("Pass") + qpa("Pass"), "dEQP-VK.a"));
  CHECK_THROWS(deqpResult("", "dEQP-VK.a"));
  auto truncated = qpa("Pass");
  truncated.erase(truncated.find("#endTestCaseResult"));
  CHECK_THROWS(deqpResult(truncated, "dEQP-VK.a"));
}

TEST_CASE("dEQP statuses go to the case log and failure record instead of the console", "[driver]") {
  TemporaryDirectory const directory;
  const auto artifact = directory.path / "artifact";
  fs::create_directories(artifact);
  fs::copy_file(Fixture, artifact / Fixture.filename());
  std::ofstream(artifact / "test-programs.txt") << Fixture.stem().string() << "\t10\tdeqp\n";
  auto environment = baseEnvironment();
  environment[conformance::environment::SupportDir] = directory.path.string();
  environment[conformance::environment::VulkanDeviceId] = "1";
  const ExecutionConfig config{.directory = artifact.string(),
                               .reportDirectory = directory.path.string(),
                               .device = {},
                               .environment = environment,
                               .launcher = {},
                               .skips = {},
                               .specs = {"*"},
                               .deviceLock = false,
                               .jitPrograms = {},
                               .jitFailures = {},
                               .programArguments = {},
                               .programSpecs = {},
                               .programDirectories = {},
                               .programMissingInputs = {},
                               .programEnvironment = {}};
  std::ostringstream const console;
  auto *const standard = std::cout.rdbuf(console.rdbuf());
  const auto passed =
      executeCase(config, {.identity = "dEQP-VK.pass", .program = Fixture.stem().string(), .timeoutSeconds = 10, .index = 0, .count = 2});
  const auto failed =
      executeCase(config, {.identity = "dEQP-VK.fail", .program = Fixture.stem().string(), .timeoutSeconds = 10, .index = 1, .count = 2});
  std::cout.rdbuf(standard);
  INFO(failed.output);
  CHECK(console.str().empty());
  CHECK(passed.status == 0);
  CHECK(failed.status == 1);
  CHECK(read(directory.path / Fixture.stem() / "0/output.log").contains("dEQP dEQP-VK.pass: Pass"));
  CHECK(read(directory.path / Fixture.stem() / "1/output.log").contains("dEQP dEQP-VK.fail: Fail"));
  CHECK(failed.output.contains("dEQP dEQP-VK.fail: Fail"));
  CHECK(failed.output.contains("full output:"));
}

TEST_CASE("Vulkan exact case files deduplicate literals and reject patterns") {
  CHECK(deqpExactCaseList({"dEQP-VK.b", "dEQP-VK.a", "dEQP-VK.b"}) == "dEQP-VK.a\ndEQP-VK.b\n");
  for (const auto &invalid : {"dEQP-VK.a.*", "dEQP-VK.a?", "dEQP-VK.a\ndEQP-VK.b", "dEQP-VK.a,dEQP-VK.b", ""})
    CHECK_THROWS(deqpExactCaseList({invalid}));
  CHECK_THROWS(deqpExactCaseList({}));
}

TEST_CASE("Vulkan mustpass manifests retain official cases and diagnose invalid selections") {
  TemporaryDirectory const directory;
  const auto root = directory.path / "data";
  fs::create_directories(root / "mustpass/groups");
  std::ofstream(root / "mustpass/default.txt") << "# Pinned inventory\ngroups/a.txt\ngroups/b.txt\n";
  std::ofstream(root / "mustpass/groups/a.txt") << "dEQP-VK.a.one\ndEQP-VK.a.two\n";
  std::ofstream(root / "mustpass/groups/b.txt") << "dEQP-VK.b.one\n";
  const std::vector<std::string> all{"dEQP-VK.a.one", "dEQP-VK.a.two", "dEQP-VK.b.one"};
  CHECK(deqpMustpassCases(root, "mustpass/default.txt", {}) == all);
  CHECK(deqpMustpassCases(root, "mustpass/default.txt", {"dEQP-VK.a.*", "dEQP-VK.b.one"}) == all);
  CHECK(deqpMustpassCases(root, "mustpass/default.txt", {"dEQP-VK.a.one", "dEQP-VK.a.one"}) == std::vector<std::string>{"dEQP-VK.a.one"});
  CHECK_THROWS(deqpMustpassCases(root, "mustpass/default.txt", {"dEQP-VK.missing.*"}));
  CHECK_THROWS(deqpMustpassCases(root, "mustpass/default.txt", {"dEQP-VK.a.one", ""}));
  std::ofstream(root / "mustpass/groups/b.txt") << "dEQP-VK.a.one\n";
  CHECK_THROWS(deqpMustpassCases(root, "mustpass/default.txt", {}));
  std::ofstream(root / "mustpass/groups/b.txt") << "../default.txt\n";
  CHECK_THROWS(deqpMustpassCases(root, "mustpass/default.txt", {}));
  std::ofstream(directory.path / "outside.txt") << "dEQP-VK.outside\n";
  CHECK_THROWS(deqpMustpassCases(root, "../outside.txt", {}));
  CHECK_THROWS(deqpMustpassCases(root, directory.path / "outside.txt", {}));
  std::ofstream(root / "mustpass/groups/b.txt") << "dEQP-VK.invalid.*\n";
  CHECK_THROWS(deqpMustpassCases(root, "mustpass/default.txt", {}));
}

TEST_CASE("workload inheritance replaces explicit fields and rejects invalid ancestry", "[driver]") {
  TemporaryDirectory const directory;
  std::ofstream(directory.path / "base.toml") << "specs = ['[fixture]']\ninclude_programs = ['alpha*']\nvulkan_cases = ['dEQP-VK.a']\n";
  std::ofstream(directory.path / "child.toml") << "extends = 'base'\ninclude_programs = []\n";
  RunOptions options;
  options.workloads = directory.path;
  options.workload = "child";
  const auto child = loadWorkload(options);
  CHECK(child.specs == std::vector<std::string>{"[fixture]"});
  CHECK(child.includePrograms.empty());
  CHECK(child.vulkanCases == std::vector<std::string>{"dEQP-VK.a"});
  std::ofstream(directory.path / "base.toml") << "extends = 'child'\n";
  CHECK_THROWS(loadWorkload(options));
  std::ofstream(directory.path / "base.toml") << "extends = '../outside'\n";
  CHECK_THROWS(loadWorkload(options));
  std::ofstream(directory.path / "base.toml") << "extends = 'absent'\n";
  CHECK_THROWS(loadWorkload(options));
}

TEST_CASE("large discovery logs preserve late cases and capped captures fail explicitly", "[driver]") {
  TemporaryDirectory const directory;
  const auto path = directory.path / "inventory.log";
  std::ofstream log(path);
  const std::vector<std::string> command{Fixture.string(), "--large-inventory"};
  REQUIRE(runProcess(command, directory.path, baseEnvironment(), 30s, {}, false, &log).status == 0);
  log.close();
  INFO("inventory log: " << std::error_code(errno, std::generic_category()).message());
  REQUIRE(log.good());
  std::ifstream input(path);
  CHECK(deqpCaseNames(input) == std::vector<std::string>{"dEQP-VK.last.case"});
  CHECK_THROWS_WITH(runProcess(command, directory.path, baseEnvironment(), 30s, {}, true),
                    "process output exceeded the 128 MiB capture limit: " + Fixture.string());
}

TEST_CASE("vendor BLAS payload policy preserves available operations and unknown packages", "[driver]") {
  const auto hip = [](std::string_view architecture, std::string_view operation, std::string_view library = "librocblas.so.5.1.70101",
                      std::string_view program = "unified") { return suiteBlasSkip("hip", architecture, library, program, operation); };
  CHECK_FALSE(hip("gfx906", "blas/f32/compact/axpy").empty());
  CHECK(hip("gfx906", "blas/f32/compact/gemm").empty());
  CHECK(hip("gfx908", "blas/f32/compact/axpy").empty());
  CHECK(hip("gfx906", "blas/f32/compact/axpy", "librocblas.so.6").empty());
  CHECK(hip("gfx906", "blas/f32/compact/axpy", "librocblas.so.5.1.70101", "another-program").empty());
  CHECK(suiteBlasSkip("cuda", "sm_89", "libcublas.so.13.6.0.2", "unified", "blas/f32/compact/gemm").empty());
}

TEST_CASE("multi-device cases receive two devices only under their own identities", "[driver]") {
  CHECK(suiteCaseDeviceCount("levelzero_cts_test_device",
                             "TestAffinity.GivenSpecificAffinityMaskSetWhenGettingDevicesThenCorrectNumberOfDevicesReturned")
        == "2");
  CHECK(suiteCaseDeviceCount("levelzero_cts_test_copy",
                             "zeP2PContextCopyTests.GivenMultipleDevicesInDifferentContextsWhenAttemptingToUseMemoryThenMemoryIsAccessible")
        == "2");
  CHECK(suiteCaseDeviceCount("levelzero_cts_test_device",
                             "zeDeviceGetTests.GivenValidCountWhenRetrievingDevicesThenNotNullDevicesAreReturned")
            .empty());
  CHECK(suiteCaseDeviceCount("opencl_cts_basic",
                             "TestAffinity.GivenSpecificAffinityMaskSetWhenGettingDevicesThenCorrectNumberOfDevicesReturned")
            .empty());
  CHECK(suiteCaseDeviceCount("vendor_hip_examples", "vendor/hip/rocm-examples/Libraries/rocFFT/multi_gpu") == "2");
  CHECK(suiteCaseDeviceCount("vendor_hip_examples", "vendor/hip/rocm-examples/Libraries/rocFFT/complex_complex").empty());
  CHECK(suiteCaseDeviceCount("unified", "vendor/hip/rocm-examples/Libraries/rocFFT/multi_gpu").empty());
}

TEST_CASE("vendor BLAS skips require the actual staged library and apply with or without a launcher", "[driver]") {
  TemporaryDirectory const directory;
  const auto support = directory.path / "support";
  const auto artifact = directory.path / "artifact";
  fs::create_directories(support / "lib");
  fs::create_directories(artifact / "lib");
  const auto version = support / "lib/librocblas.so.5.1.70101";
  std::ofstream(version) << "fixture";
  fs::create_symlink(version.filename(), support / "lib/librocblas.so");
  ExecutionConfig config;
  config.directory = artifact.string();
  config.device = conformance::physicalDeviceKey(conformance::makePciDevice(1, 0, 0, 0));
  config.environment = {{conformance::environment::TargetBackendName, "hip"},
                        {conformance::environment::TargetArch, "gfx906"},
                        {conformance::environment::SupportDir, support.string()}};
  const ScheduledCase test{.identity = "blas/f32/compact/axpy", .program = "unified", .timeoutSeconds = 10, .index = 0, .count = 1};
  const auto execute = [&] { return executeCase(config, test).status; };
  CHECK(execute() == SkipReturnCode);
  CHECK_FALSE(executeCase(config, test).message.empty());
  config.launcher = {"must-not-be-launched"};
  CHECK(execute() == SkipReturnCode);
  SECTION("a missing library remains an error") { fs::remove(version); }
  SECTION("an unknown package remains an error") {
    fs::remove(support / "lib/librocblas.so");
    const auto unknown = support / "lib/librocblas.so.99";
    std::ofstream(unknown) << "fixture";
    fs::create_symlink(unknown.filename(), support / "lib/librocblas.so");
  }
  SECTION("an artifact-local library takes precedence over shared support") {
    std::ofstream(artifact / "lib/librocblas.so") << "different package";
  }
  SECTION("a supported architecture keeps executing") { config.environment[conformance::environment::TargetArch] = "gfx908"; }
  CHECK_THROWS(execute());
}

TEST_CASE("compiler artifacts require matching metadata and backend support", "[driver]") {
  TemporaryDirectory const directory;
  RunOptions options;
  options.direct = true;
  options.artifacts = directory.path / "artifacts";
  options.output = directory.path / "reports";
  options.workloads = directory.path / "workloads";
  options.selectors = {"cuda-ptx/sm_80/gcc"};
  fs::create_directories(options.workloads);
  std::ofstream(options.workloads / "short.toml") << "specs = ['[skip]']\n";
  const auto root = options.artifacts / "cuda-ptx/gcc";
  const auto artifact = fixtureArtifact(root / "sm_80");
  fs::copy_file(Fixture, artifact / ("conformance-device" + Fixture.extension().string()));
  std::string support = "support";
  std::string compiler = "compiler = 'gcc'\n";
  std::string code = "ptx";
  bool mismatch = false;
  SECTION("matching compiler selects its support directory") {}
  SECTION("fatbin artifact cannot satisfy PTX route") {
    code = "fatbin";
    mismatch = true;
  }
  SECTION("SDK-specific support is shared at the backend root") { support = "support-11.8"; }
  SECTION("absent compiler means vendor and cannot satisfy GCC") {
    compiler.clear();
    mismatch = true;
  }
  SECTION("different compiler cannot satisfy GCC") {
    compiler = "compiler = 'clang'\n";
    mismatch = true;
  }
  SECTION("invalid compiler is rejected") {
    compiler = "compiler = '../gcc'\n";
    mismatch = true;
  }
  fs::create_directories(options.artifacts / "cuda" / support / "lib");
  std::ofstream(artifact / "artifact.toml") << "backend = 'cuda'\narchitecture = 'sm_80'\ncode = '" << code << "'\nsupport = '" << support
                                            << "'\n"
                                            << compiler;
  if (mismatch) {
    CHECK_THROWS_WITH(run(options),
                      "conformance artifact metadata does not match requested cuda: " + (artifact / "artifact.toml").string());
    CHECK_FALSE(fs::exists(options.output));
  } else {
    CHECK(run(options) == 0);
    for (const auto &entry : fs::directory_iterator(options.output / "direct")) {
      const auto config = read(entry.path() / "cuda-ptx-sm_80-gcc/environment.txt");
      CHECK(config.contains((options.artifacts / "cuda" / support / "lib").string()));
      CHECK(config.contains("MANDATORY"));
      CHECK(config.contains("CUDA_CACHE_PATH=" + fs::absolute(options.output / "jit-cache").string() + "\n"));
      CHECK(config.contains("CUDA_CACHE_MAXSIZE=" + fmt::to_string(JitCacheMaximumBytes) + "\n"));
      CHECK(fs::is_directory(entry.path() / "cuda-ptx-sm_80-gcc/warmup" / Fixture.stem()));
    }
  }
}

TEST_CASE("workload extension replaces fields, appends add_ fields and rejects cycles", "[driver][workload-extends]") {
  TemporaryDirectory const directory;
  const auto write = [&](const char *name, std::string_view text) {
    std::ofstream(directory.path / (std::string(name) + ".toml")) << text;
  };
  write("parent", "specs = ['[a]']\nlevelzero_cases = ['x', 'y']\nexclude_programs = ['p_*']\nexclude_cases = ['c']\n");
  write("child", "extends = 'parent'\nlevelzero_cases = ['z']\nadd_exclude_programs = ['q']\nadd_exclude_cases = ['d']\n");
  write("grandchild", "extends = 'child'\nadd_levelzero_cases = ['w']\nexclude_cases = []\n");
  write("left", "extends = 'right'\n");
  write("right", "extends = 'left'\n");
  RunOptions options;
  options.workloads = directory.path;
  const auto load = [&](const char *name) {
    options.workload = name;
    return loadWorkload(options);
  };
  const auto child = load("child");
  CHECK(child.specs == std::vector<std::string>{"[a]"});
  CHECK(child.levelzeroCases == std::vector<std::string>{"z"});
  CHECK(child.excludePrograms == std::vector<std::string>{"p_*", "q"});
  CHECK(child.excludeCases == std::vector<std::string>{"c", "d"});
  const auto grandchild = load("grandchild");
  CHECK(grandchild.levelzeroCases == std::vector<std::string>{"z", "w"});
  CHECK(grandchild.excludePrograms == child.excludePrograms);
  CHECK(grandchild.excludeCases.empty());
  CHECK_THROWS_WITH(load("left"), "cyclic workload inheritance: left");
}

TEST_CASE("case exclusions drop matching identities after discovery", "[driver][workload-extends]") {
  TemporaryDirectory const directory;
  fs::copy_file(Fixture, directory.path / ("alpha" + Fixture.extension().string()));
  std::ofstream(directory.path / "test-programs.txt") << "alpha\t10\tcatch2\n";
  RunOptions const options;
  Workload workload;
  workload.specs.clear();
  REQUIRE(!glz::read_toml(workload, std::string("specs = ['[fixture]']\nexclude_cases = ['z skip*']\n")));
  const auto tests = discoverCases(options, workload, directory.path, baseEnvironment(), "fixture", directory.path / "reports");
  const auto names = listFixture();
  REQUIRE(tests.size() + 1 == names.size());
  for (const auto &test : tests) {
    CHECK(test.identity != "z skipped");
    CHECK(names[test.index] == test.identity);
    CHECK(test.count == names.size());
  }
}

namespace {
bool selected(const Workload &workload, std::string_view program, std::string_view identity, std::string_view tags) {
  if (workload.excludePrograms ^ exists([&](const auto &pattern) { return conformance::globMatches(pattern, program); })) return false;
  if (!workload.includePrograms.empty()
      && workload.includePrograms ^ none_match([&](const auto &pattern) { return conformance::globMatches(pattern, program); }))
    return false;
  if (workload.excludeCases ^ exists([&](const auto &pattern) { return conformance::globMatches(pattern, identity); })) return false;
  Catch::TestSpecParser parser(Catch::getRegistryHub().getTagAliasRegistry());
  parser.parse(catchSpec(workload.specs));
  const Catch::TestCaseInfo info("", {std::string(identity), std::string(tags)}, {__FILE__, __LINE__});
  return parser.testSpec().matches(info);
}
Workload tier(const char *name) {
  RunOptions options;
  options.workloads = fs::path(CONFORMANCE_PROFILE_DIRECTORY).parent_path() / "workloads";
  options.workload = name;
  return loadWorkload(options);
}
} // namespace

TEST_CASE("tiers nest and the release programs are selected only by all", "[driver][workload-tiers]") {
  const auto shortTier = tier("short");
  const auto longTier = tier("long");
  const auto xlong = tier("xlong");
  const auto all = tier("all");
  const auto subset = [](const std::vector<std::string> &small, const std::vector<std::string> &large) {
    return small ^ forall([&](const auto &entry) { return large ^ contains(entry); });
  };

  SECTION("vendor suites need xlong") {
    for (const auto *program : {"vendor_cuda_sample_vectorAdd", "vendor_cuda_cusparse", "vendor_cuda_cccl_thrust_sum",
                                "vendor_hip_rocprim_tests", "vendor_hip_examples"}) {
      CAPTURE(program);
      CHECK_FALSE(selected(shortTier, program, "vendor/x", "[vendor]"));
      CHECK_FALSE(selected(longTier, program, "vendor/x", "[vendor]"));
      CHECK(selected(xlong, program, "vendor/x", "[vendor]"));
      CHECK(selected(all, program, "vendor/x", "[vendor]"));
    }
  }
  SECTION("rocThrust-semantic cases need xlong") {
    const auto *const identity = "algorithms/roc-thrust-semantic/zip-iterator/i32/n11";
    CHECK_FALSE(selected(shortTier, "unified", identity, "[unified][rocthrust]"));
    CHECK_FALSE(selected(longTier, "unified", identity, "[unified][rocthrust]"));
    CHECK(selected(xlong, "unified", identity, "[unified][rocthrust]"));
    CHECK(selected(all, "unified", identity, "[unified][rocthrust]"));
  }
  SECTION("release-tagged cases and the exhaustive OpenCL sweeps need all") {
    for (const auto *tags : {"[cts][opencl][release]", "[vendor][cuda-samples][release]"}) {
      CAPTURE(tags);
      CHECK_FALSE(selected(shortTier, "opencl_cts_allocations", "cts/opencl/allocations/x", tags));
      CHECK_FALSE(selected(longTier, "opencl_cts_allocations", "cts/opencl/allocations/x", tags));
      CHECK_FALSE(selected(xlong, "opencl_cts_allocations", "cts/opencl/allocations/x", tags));
      CHECK(selected(all, "opencl_cts_allocations", "cts/opencl/allocations/x", tags));
    }
    CHECK_FALSE(selected(xlong, "opencl_cts_thread_dimensions", "cts/opencl/thread_dimensions/x", "[cts][opencl]"));
    CHECK(selected(all, "opencl_cts_thread_dimensions", "cts/opencl/thread_dimensions/x", "[cts][opencl]"));
  }
  SECTION("kernelabstractions cases need all") {
    const auto *const identity = "kernelabstractions_tests";
    CHECK_FALSE(selected(shortTier, "julia_tests_amdgpu", identity, "[julia][amdgpu]"));
    CHECK_FALSE(selected(longTier, "julia_tests_amdgpu", identity, "[julia][amdgpu]"));
    CHECK_FALSE(selected(xlong, "julia_tests_amdgpu", identity, "[julia][amdgpu]"));
    CHECK(selected(all, "julia_tests_amdgpu", identity, "[julia][amdgpu]"));
  }
  SECTION("case lists grow with the tier") {
    CHECK(subset(shortTier.levelzeroCases, longTier.levelzeroCases));
    CHECK(subset(longTier.levelzeroCases, xlong.levelzeroCases));
    CHECK(xlong.levelzeroCases.size() > longTier.levelzeroCases.size());
    CHECK(longTier.levelzeroCases.size() > shortTier.levelzeroCases.size());
    CHECK(subset(shortTier.vulkanCases, longTier.vulkanCases));
    CHECK(longTier.vulkanCases == xlong.vulkanCases);
    CHECK(all.levelzeroCases.empty());
    CHECK(all.vulkanCases.empty());
    CHECK(all.vulkanMustpass == "mustpass/vk-default.txt");
    CHECK(all.excludePrograms.empty());
    CHECK(all.excludeCases.empty());
  }
}

TEST_CASE("driver lists selected programs for routes and workload", "[driver][list-programs]") {
  const TemporaryDirectory directory;
  const auto artifacts = directory.path / "artifacts";
  const auto artifact = artifacts / "opencl";
  fs::create_directories(artifact);
  std::ofstream(artifact / "artifact.toml") << "backend = 'opencl'\n";
  std::ofstream(artifact / "test-programs.txt") << "first_prog\t10\tcatch2\nsecond_prog\t10\tcatch2\nthird_prog\t10\tcatch2\n";
  for (const auto *name : {"first_prog", "second_prog", "third_prog"})
    fs::copy_file(Fixture, artifact / (std::string(name) + Fixture.extension().string()));
  const auto workloads = directory.path / "workloads";
  fs::create_directories(workloads);
  std::ofstream(workloads / "custom.toml") << "include_programs = ['first_*', 'third_*']\nexclude_programs = ['third_*']\n";
  const auto output = directory.path / "output";
  const auto result = runProcess({Driver.string(), "run", "--list-programs", "--direct", "--artifacts", artifacts.string(), "--output",
                                  output.string(), "--workloads", workloads.string(), "--workload", "custom", "opencl"},
                                 directory.path, baseEnvironment(), 10s, {}, true);
  INFO(result.output);
  INFO(result.error);
  REQUIRE(result.status == 0);
  CHECK(result.output == "first_prog\n");
  CHECK_FALSE(fs::exists(output));
}

namespace {
struct BatchProgram {
  TemporaryDirectory directory;
  fs::path artifact = directory.path / "artifact";
  fs::path reports = directory.path / "reports";
  ExecutionConfig configuration;

  explicit BatchProgram(std::string_view body) {
    fs::create_directories(artifact);
    fs::create_directories(reports);
    std::ofstream(artifact / "test-programs.txt") << "batchy\t2\tcases\n";
    const auto path = artifact / "batchy";
    std::ofstream(path) << "#!/bin/sh\necho \"$@\" >> \"$(dirname \"$0\")/invocations\"\n" << body;
    fs::permissions(path, fs::perms::owner_exec | fs::perms::owner_read, fs::perm_options::add);
    configuration.directory = artifact.string();
    configuration.reportDirectory = (reports / "run").string();
    configuration.deviceLock = false;
  }
  [[nodiscard]] static std::vector<ScheduledCase> cases(const std::vector<std::string> &names, uint32_t timeoutSeconds = 10) {
    std::vector<ScheduledCase> result;
    result.reserve(names.size());
    for (uint32_t index = 0; index < names.size(); ++index)
      result.push_back({.identity = names[index],
                        .program = "batchy",
                        .timeoutSeconds = timeoutSeconds,
                        .index = index,
                        .count = static_cast<uint32_t>(names.size()),
                        .group = "g"});
    return result;
  }
  [[nodiscard]] std::vector<CaseResult> run(const std::vector<ScheduledCase> &tests) const {
    std::vector<CaseResult> results(tests.size(), CaseResult{.status = -1, .output = {}, .message = {}, .classification = {}});
    executeBatch(configuration, tests, [&](size_t position, CaseResult result) { results.at(position) = std::move(result); });
    return results;
  }
  [[nodiscard]] std::vector<std::string> invocations() const {
    std::vector<std::string> lines;
    std::istringstream input(read(artifact / "invocations"));
    for (std::string line; std::getline(input, line);)
      lines.push_back(line.substr(0, line.find(' ')) + (line.starts_with("--case ") ? line.substr(line.find(' ')) : ""));
    return lines;
  }
  [[nodiscard]] std::string log(uint32_t index) const { return read(reports / "run" / "batchy" / fmt::to_string(index) / "output.log"); }
};
constexpr std::string_view BatchBody = R"(
case "$1" in
  --batch)
    while read -r name; do
      echo "conformance-case-begin: $name"
      case "$name" in
        crash*) echo "about to crash $name"; kill -SEGV $$ ;;
        hang*) echo "hanging $name"; sleep 30 ;;
        slow*) echo "slow $name"; sleep 1; status=0 ;;
        fail*) echo "boom $name"; echo "conformance-classification: emulator defect"; status=1 ;;
        skip*) echo "skipping $name"; status=4 ;;
        *) echo "ran $name"; status=0 ;;
      esac
      echo "conformance-case-end: ${status:-0}"
    done < "$2" ;;
  --case)
    case "$2" in
      hang*) echo "hanging alone $2"; sleep 30 ;;
      crash*) echo "alone $2"; echo "conformance-classification: emulator defect"; exit 1 ;;
      *) echo "alone $2" ;;
    esac ;;
esac
)";
} // namespace

TEST_CASE("a batch runs its cases in one process and records one result and log per case", "[driver][batch]") {
  const BatchProgram program(BatchBody);
  const auto results = program.run(BatchProgram::cases({"pass_one", "fail_one", "skip_one", "pass_two"}));
  REQUIRE(results.size() == 4);
  CHECK(results[0].status == 0);
  CHECK(results[1].status == 1);
  CHECK(results[1].classification == "emulator defect");
  CHECK(results[2].status == SkipReturnCode);
  CHECK(results[2].message == "package skip");
  CHECK(results[3].status == 0);
  CHECK(program.log(0).contains("ran pass_one"));
  CHECK_FALSE(program.log(0).contains("fail_one"));
  CHECK(program.log(1).contains("boom fail_one"));
  CHECK(program.log(1).contains("conformance-classification: emulator defect"));
  CHECK_FALSE(program.log(1).contains("pass_two"));
  CHECK(program.log(3).contains("ran pass_two"));
  CHECK(results[1].output.contains((program.reports / "run" / "batchy" / "1" / "output.log").string()));
  for (const auto &result : results)
    CHECK(result.elapsed.count() >= 0.0);
  CHECK(program.invocations().size() == 1);
  CHECK(program.invocations()[0] == "--batch");
}

TEST_CASE("a batch records the sampled peak memory of each case", "[driver][batch]") {
#ifdef __linux__
  const auto allocator = std::string("\"") + CONFORMANCE_FIXTURE + "\" --allocate-megabytes";
  const BatchProgram program(fmt::format(R"(
case "$1" in
  --batch)
    while read -r name; do
      echo "conformance-case-begin: $name"
      case "$name" in
        big*) {} 128 300 >/dev/null ;;
        small*) {} 24 200 >/dev/null ;;
      esac
      echo "conformance-case-end: 0"
    done < "$2" ;;
esac
)",
                                         allocator, allocator));
  const auto results = program.run(BatchProgram::cases({"small_one", "big_one", "small_two"}));
  REQUIRE(results.size() == 3);
  CHECK(results[0].memoryMegabytes >= 24);
  CHECK(results[1].memoryMegabytes >= 128);
  CHECK(results[2].memoryMegabytes >= 24);
  CHECK(results[0].memoryMegabytes < 100);
#endif
}

TEST_CASE("a case's memory includes a process it detached into its own group", "[driver][batch]") {
#ifdef __linux__
  const BatchProgram program(fmt::format(R"(
case "$1" in
  --batch)
    while read -r name; do
      echo "conformance-case-begin: $name"
      setsid "{}" --allocate-megabytes 128 1000 >/dev/null &
      wait
      echo "conformance-case-end: 0"
    done < "$2" ;;
esac
)",
                                         CONFORMANCE_FIXTURE));
  const auto results = program.run(BatchProgram::cases({"one", "two"}));
  REQUIRE(results.size() == 2);
  CHECK(results[0].memoryMegabytes >= 128);
  CHECK(results[1].memoryMegabytes >= 128);
#endif
}

TEST_CASE("a crashed batch reruns the cases it did not finish one per process", "[driver][batch]") {
  const BatchProgram program(BatchBody);
  const auto results = program.run(BatchProgram::cases({"pass_one", "crash_two", "pass_three"}));
  REQUIRE(results.size() == 3);
  CHECK(results[0].status == 0);
  CHECK(program.log(0).contains("ran pass_one"));
  CHECK(results[1].status == 1);
  CHECK(results[1].classification == "emulator defect");
  CHECK(program.log(1).contains("alone crash_two"));
  CHECK_FALSE(program.log(1).contains("about to crash"));
  CHECK(results[2].status == 0);
  CHECK(program.log(2).contains("alone pass_three"));
  CHECK(program.invocations() == std::vector<std::string>{"--batch", "--case crash_two", "--case pass_three"});
}

constexpr std::string_view EpilogueBody = R"(
case "$1" in
  --batch)
    while read -r name; do
      echo "conformance-case-begin: $name"
      case "$name" in
        fail*) echo "row $name"; status=1 ;;
        *) echo "row $name"; status=0 ;;
      esac
      echo "conformance-case-end: ${status:-0}"
    done < "$2"
    echo "summary of failures"
    echo "conformance-classification: emulator defect"
    exit 1 ;;
esac
)";

TEST_CASE("output after the last case of a batch is added to the log of each failed case", "[driver][batch]") {
  const BatchProgram program(EpilogueBody);
  const auto results = program.run(BatchProgram::cases({"pass_one", "fail_two", "pass_three"}));
  REQUIRE(results.size() == 3);
  CHECK(results[0].status == 0);
  CHECK_FALSE(program.log(0).contains("summary of failures"));
  CHECK(results[1].status == 1);
  CHECK(results[1].classification == "emulator defect");
  CHECK(program.log(1).contains("row fail_two"));
  CHECK(program.log(1).contains("summary of failures"));
  CHECK(results[2].status == 0);
  CHECK_FALSE(program.log(2).contains("summary of failures"));
  CHECK(program.invocations() == std::vector<std::string>{"--batch"});
}

constexpr std::string_view ProvisionalBody = R"(
case "$1" in
  --batch)
    while read -r name; do
      echo "conformance-case-begin: $name"
      echo "row $name"
      echo "conformance-case-end: ?"
    done < "$2"
    echo "summary of failures"
    echo "conformance-case-status: 0 pass_one"
    echo "conformance-case-status: 1 fail_two"
    exit 1 ;;
  --case) echo "alone $2" ;;
esac
)";

TEST_CASE("a provisional case end takes its status from the program's closing status line", "[driver][batch]") {
  const BatchProgram program(ProvisionalBody);
  const auto results = program.run(BatchProgram::cases({"pass_one", "fail_two", "unknown_three"}));
  REQUIRE(results.size() == 3);
  CHECK(results[0].status == 0);
  CHECK(program.log(0).contains("row pass_one"));
  CHECK_FALSE(program.log(0).contains("summary of failures"));
  CHECK(results[1].status == 1);
  CHECK(program.log(1).contains("row fail_two"));
  CHECK(program.log(1).contains("summary of failures"));
  CHECK(results[2].status == 0);
  CHECK(program.log(2).contains("alone unknown_three"));
  CHECK(program.invocations() == std::vector<std::string>{"--batch", "--case unknown_three"});
}

constexpr std::string_view StopBody = R"(
case "$1" in
  --batch)
    while read -r name; do
      echo "conformance-case-begin: $name"
      case "$name" in
        fail*) echo "boom $name"; echo "conformance-case-end: 1"; exit 0 ;;
        *) echo "ran $name"; echo "conformance-case-end: 0" ;;
      esac
    done < "$2" ;;
  --case) echo "alone $2" ;;
esac
)";

TEST_CASE("cases left over when a batch stops early run as a new batch", "[driver][batch]") {
  const BatchProgram program(StopBody);
  const auto results = program.run(BatchProgram::cases({"pass_one", "fail_two", "pass_three", "pass_four"}));
  REQUIRE(results.size() == 4);
  CHECK(results[0].status == 0);
  CHECK(results[1].status == 1);
  CHECK(results[2].status == 0);
  CHECK(program.log(2).contains("ran pass_three"));
  CHECK(results[3].status == 0);
  CHECK(program.log(3).contains("ran pass_four"));
  CHECK(program.invocations() == std::vector<std::string>{"--batch", "--batch"});
}

TEST_CASE("after a crash the case in flight runs alone and the cases that had not started run as a batch", "[driver][batch]") {
  const BatchProgram program(BatchBody);
  const auto results = program.run(BatchProgram::cases({"pass_one", "crash_two", "pass_three", "pass_four"}));
  REQUIRE(results.size() == 4);
  CHECK(results[1].status == 1);
  CHECK(program.log(1).contains("alone crash_two"));
  CHECK(program.log(2).contains("ran pass_three"));
  CHECK(program.log(3).contains("ran pass_four"));
  CHECK(program.invocations() == std::vector<std::string>{"--batch", "--case crash_two", "--batch"});
}

TEST_CASE("a batch timeout concludes the case in flight and reruns only the cases that had not started", "[driver][batch]") {
  const BatchProgram program(BatchBody);
  const auto results = program.run(BatchProgram::cases({"pass_one", "hang_two", "pass_three"}, 1));
  REQUIRE(results.size() == 3);
  CHECK(results[0].status == 0);
  CHECK(results[1].status != 0);
  CHECK(results[1].classification == "time limit");
  CHECK(results[1].message.contains("timed out after 1 s"));
  CHECK_FALSE(program.log(1).contains("alone hang_two"));
  CHECK(results[2].status == 0);
  CHECK(program.log(2).contains("alone pass_three"));
  CHECK(program.invocations() == std::vector<std::string>{"--batch", "--case pass_three"});
}

TEST_CASE("a batch stopped at the deadline keeps finished cases and marks the rest not run", "[driver][batch]") {
  const BatchProgram program(BatchBody);
  const Interruption interruption(std::chrono::steady_clock::now() + 1s);
  const auto start = std::chrono::steady_clock::now();
  const auto results = program.run(BatchProgram::cases({"pass_one", "hang_two", "pass_three", "fail_four"}));
  CHECK(std::chrono::steady_clock::now() - start < 8s);
  REQUIRE(results.size() == 4);
  CHECK(results[0].status == 0);
  CHECK_FALSE(results[0].notRun);
  CHECK(program.log(0).contains("ran pass_one"));
  for (const auto position : {1, 2, 3}) {
    CHECK(results[position].notRun);
    CHECK(results[position].message == "deadline reached");
  }
  CHECK(program.invocations() == std::vector<std::string>{"--batch"});
}

TEST_CASE("a batch that finds the deadline passed starts no process", "[driver][batch]") {
  const BatchProgram program(BatchBody);
  const Interruption interruption(std::chrono::steady_clock::now() - 1s);
  const auto results = program.run(BatchProgram::cases({"pass_one", "pass_two"}));
  REQUIRE(results.size() == 2);
  for (const auto &result : results) {
    CHECK(result.notRun);
    CHECK(result.message == "deadline reached");
  }
  CHECK_FALSE(fs::exists(program.artifact / "invocations"));
}

TEST_CASE("a batch interrupted by a signal marks the cases in flight and unstarted not run", "[driver][batch]") {
  const BatchProgram program(BatchBody);
  const Interruption interruption;
  auto raised = std::async(std::launch::async, [] {
    std::this_thread::sleep_for(1s);
    std::raise(SIGTERM);
  });
  const auto start = std::chrono::steady_clock::now();
  const auto results = program.run(BatchProgram::cases({"pass_one", "hang_two", "pass_three"}));
  raised.get();
  CHECK(std::chrono::steady_clock::now() - start < 8s);
  REQUIRE(results.size() == 3);
  CHECK_FALSE(results[0].notRun);
  CHECK(results[0].status == 0);
  for (const auto position : {1, 2}) {
    CHECK(results[position].notRun);
    CHECK(results[position].message == fmt::format("interrupted by signal {}", SIGTERM));
  }
  CHECK(program.invocations() == std::vector<std::string>{"--batch"});
}

TEST_CASE("a run past its deadline starts no batch and records every case not run", "[driver][batch]") {
  const Interruption interruption(std::chrono::steady_clock::now() - 1s);
  TargetExecution target{.id = "t", .config = {}, .tests = {}};
  target.config.deviceLock = false;
  for (uint32_t index = 0; index < 3; ++index)
    target.tests.push_back(
        {.identity = fmt::format("c{}", index), .program = "p", .timeoutSeconds = 1, .index = index, .count = 3, .group = "g"});
  std::atomic<int> started{0};
  const auto reports = runCases(
      {target}, 2,
      [&](const ExecutionConfig &, const ScheduledCase &) {
        ++started;
        return CaseResult{};
      },
      [&](const ExecutionConfig &, std::span<const ScheduledCase>, const CaseSink &) { ++started; });
  CHECK(started == 0);
  REQUIRE(reports.size() == 3);
  for (const auto &report : reports)
    CHECK(report.result.notRun);
}

TEST_CASE("a batch whose cases each fit their timeout can exceed it in total", "[driver][batch]") {
  const BatchProgram program(BatchBody);
  const auto results = program.run(BatchProgram::cases({"slow_one", "slow_two", "slow_three"}, 2));
  for (const auto &result : results)
    CHECK(result.status == 0);
  CHECK(program.invocations() == std::vector<std::string>{"--batch"});
  CHECK(results[1].elapsed.count() >= 0.9);
  CHECK(results[1].elapsed.count() < 2.0);
}

TEST_CASE("profile skips are resolved before a batch starts", "[driver][batch]") {
  BatchProgram program(BatchBody);
  program.configuration.skips = {"skip_me"};
  const auto results = program.run(BatchProgram::cases({"pass_one", "skip_me", "pass_three"}));
  CHECK(results[1].status == SkipReturnCode);
  CHECK(results[1].message == "machine profile");
  CHECK(read(program.artifact / "invocations").contains("--batch"));
  CHECK_FALSE(read(program.reports / "run" / "batchy" / "0" / "output.log").contains("skip_me"));
}

TEST_CASE("process watchers can extend the deadline of a running process", "[driver][process]") {
  const std::vector<std::string> command{"/bin/sh", "-c", "echo extend; sleep 1.5; echo done"};
  const auto plain = runProcess(command, fs::temp_directory_path(), baseEnvironment(), 1s, {}, true);
  CHECK(plain.timedOut);
  const auto watched = runProcess(command, fs::temp_directory_path(), baseEnvironment(), 1s, {}, true, nullptr,
                                  [](std::string_view line) -> std::optional<std::chrono::milliseconds> {
                                    if (line == "extend") return 5000ms;
                                    return std::nullopt;
                                  });
  CHECK_FALSE(watched.timedOut);
  CHECK(watched.status == 0);
  CHECK(watched.output.contains("done"));
}

TEST_CASE("cases of one group run in one batch and other cases run alone", "[driver][batch]") {
  std::mutex mutex;
  std::vector<std::string> invocations;
  TargetExecution target{.id = "t", .config = {}, .tests = {}};
  target.config.deviceLock = false;
  const std::vector<std::tuple<std::string, std::string>> cases{{"a1", "a"},  {"b1", "b"}, {"a2", "a"},
                                                                {"solo", ""}, {"b2", "b"}, {"a3", "a"}};
  for (uint32_t index = 0; index < cases.size(); ++index)
    target.tests.push_back({.identity = std::get<0>(cases[index]),
                            .program = "p",
                            .timeoutSeconds = 1,
                            .index = index,
                            .count = static_cast<uint32_t>(cases.size()),
                            .group = std::get<1>(cases[index]).empty() ? std::nullopt : std::optional(std::get<1>(cases[index]))});
  const auto reports = runCases(
      {target}, 1,
      [&](const ExecutionConfig &, const ScheduledCase &test) {
        const std::scoped_lock lock(mutex);
        invocations.push_back("case:" + test.identity);
        return CaseResult{.status = 0, .output = {}, .message = {}, .classification = {}};
      },
      [&](const ExecutionConfig &, std::span<const ScheduledCase> tests, const CaseSink &sink) {
        {
          const std::scoped_lock lock(mutex);
          invocations.push_back("batch:" + (tests | map([](const ScheduledCase &test) { return test.identity; }) | mk_string(",")));
        }
        for (size_t position = 0; position < tests.size(); ++position)
          sink(position,
               CaseResult{
                   .status = tests[position].identity == "a2" ? 1 : 0, .output = {}, .message = {}, .classification = {}, .elapsed = 2s});
      });
  invocations = invocations ^ sort();
  CHECK(invocations == std::vector<std::string>{"batch:a1,a2,a3", "batch:b1,b2", "case:solo"});
  REQUIRE(reports.size() == 6);
  CHECK(reports[0].name == "t/p/a1");
  CHECK(reports[2].name == "t/p/a2");
  CHECK(reports[2].result.status == 1);
  CHECK(reports[3].name == "t/p/solo");
  CHECK(reports[5].name == "t/p/a3");
  CHECK(reports[1].result.elapsed == 2s);
}

TEST_CASE("a group larger than its share of the job slots splits into several batches", "[driver][batch]") {
  std::mutex mutex;
  std::vector<std::string> batches;
  TargetExecution target{.id = "t", .config = {}, .tests = {}};
  target.config.deviceLock = false;
  for (uint32_t index = 0; index < 8; ++index)
    target.tests.push_back(
        {.identity = fmt::format("c{}", index), .program = "p", .timeoutSeconds = 1, .index = index, .count = 8, .group = "g"});
  const auto reports = runCases(
      {target}, 2,
      [&](const ExecutionConfig &, const ScheduledCase &) {
        return CaseResult{.status = 0, .output = {}, .message = {}, .classification = {}};
      },
      [&](const ExecutionConfig &, std::span<const ScheduledCase> tests, const CaseSink &sink) {
        {
          const std::scoped_lock lock(mutex);
          batches.push_back(tests | map([](const ScheduledCase &test) { return test.identity; }) | mk_string(","));
        }
        for (size_t position = 0; position < tests.size(); ++position)
          sink(position, CaseResult{.status = 0, .output = {}, .message = {}, .classification = {}});
      });
  batches = batches ^ sort();
  CHECK(batches == std::vector<std::string>{"c0,c1", "c2,c3", "c4,c5", "c6,c7"});
  CHECK(reports.size() == 8);
}

TEST_CASE("cases of a group fall back to one process each when the runner has no batch executor", "[driver][batch]") {
  TargetExecution target{.id = "t", .config = {}, .tests = {}};
  target.config.deviceLock = false;
  for (uint32_t index = 0; index < 3; ++index)
    target.tests.push_back(
        {.identity = fmt::format("c{}", index), .program = "p", .timeoutSeconds = 1, .index = index, .count = 3, .group = "g"});
  std::atomic<int32_t> calls{0};
  const auto reports = runCases({target}, 2, [&](const ExecutionConfig &, const ScheduledCase &) {
    ++calls;
    return CaseResult{.status = 0, .output = {}, .message = {}, .classification = {}};
  });
  CHECK(calls == 3);
  CHECK(reports.size() == 3);
}

TEST_CASE("discovery keeps the batch group of listed cases through workload selection", "[driver][batch]") {
  const TemporaryDirectory directory;
  const auto artifact = directory.path / "artifact";
  const auto reports = directory.path / "reports";
  fs::create_directories(artifact);
  fs::create_directories(reports);
  std::ofstream(artifact / "test-programs.txt") << "grouped\t2\tcases\n";
  const auto path = artifact / "grouped";
  std::ofstream(path) << "#!/bin/sh\nprintf 'a.py::one\\ta.py\\na.py::two\\ta.py\\nb.py::one\\tb.py\\nsolo\\n'\n";
  fs::permissions(path, fs::perms::owner_exec | fs::perms::owner_read, fs::perm_options::add);
  Workload workload;
  workload.specs = {"*"};
  workload.includeCases = {"a.py::*", "solo"};
  const auto tests = discoverCases(RunOptions{}, workload, artifact, {}, "cuda-ptx/sm_89", reports);
  REQUIRE(tests.size() == 3);
  CHECK(tests[0].identity == "a.py::one");
  CHECK(tests[0].group == "a.py");
  CHECK(tests[1].group == "a.py");
  CHECK(tests[2].identity == "solo");
  CHECK_FALSE(tests[2].group.has_value());
}

TEST_CASE("discovery keeps the device count of listed cases", "[driver][batch]") {
  const TemporaryDirectory directory;
  const auto artifact = directory.path / "artifact";
  const auto reports = directory.path / "reports";
  fs::create_directories(artifact);
  fs::create_directories(reports);
  std::ofstream(artifact / "test-programs.txt") << "grouped\t2\tcases\n";
  const auto path = artifact / "grouped";
  std::ofstream(path) << "#!/bin/sh\nprintf 'a.py::one\\ta.py\\t4\\na.py::two\\ta.py\\n'\n";
  fs::permissions(path, fs::perms::owner_exec | fs::perms::owner_read, fs::perm_options::add);
  Workload workload;
  workload.specs = {"*"};
  const auto tests = discoverCases(RunOptions{}, workload, artifact, {}, "cuda-ptx/sm_89", reports);
  REQUIRE(tests.size() == 2);
  CHECK(tests[0].requiredDevices == 4);
  CHECK(tests[1].requiredDevices == 0);
}

TEST_CASE("cases of one group that require different device counts run in different batches", "[driver][batch]") {
  std::mutex mutex;
  std::vector<std::string> invocations;
  TargetExecution target{.id = "t", .config = {}, .tests = {}};
  target.config.deviceLock = false;
  const std::vector<uint32_t> devices{0, 2, 0, 2, 4};
  for (uint32_t index = 0; index < devices.size(); ++index)
    target.tests.push_back({.identity = fmt::format("c{}", index),
                            .program = "p",
                            .timeoutSeconds = 1,
                            .index = index,
                            .count = static_cast<uint32_t>(devices.size()),
                            .group = "g",
                            .requiredDevices = devices[index]});
  const auto reports = runCases(
      {target}, 1,
      [&](const ExecutionConfig &, const ScheduledCase &test) {
        const std::scoped_lock lock(mutex);
        invocations.push_back("case:" + test.identity);
        return CaseResult{.status = 0, .output = {}, .message = {}, .classification = {}};
      },
      [&](const ExecutionConfig &, std::span<const ScheduledCase> tests, const CaseSink &sink) {
        {
          const std::scoped_lock lock(mutex);
          invocations.push_back("batch:" + (tests | map([](const ScheduledCase &test) { return test.identity; }) | mk_string(",")));
        }
        for (size_t position = 0; position < tests.size(); ++position)
          sink(position, CaseResult{.status = 0, .output = {}, .message = {}, .classification = {}});
      });
  invocations = invocations ^ sort();
  CHECK(invocations == std::vector<std::string>{"batch:c0,c2", "batch:c1,c3", "case:c4"});
  CHECK(reports.size() == 5);
}

constexpr std::string_view DeviceBody = R"(
report() { echo "count=${CONFORMANCE_DEVICE_COUNT-unset} visible=${CUDA_VISIBLE_DEVICES-unset}"; }
case "$1" in
  --batch)
    while read -r name; do
      echo "conformance-case-begin: $name"
      report
      echo "conformance-case-end: 0"
    done < "$2" ;;
  --case) report ;;
esac
)";

TEST_CASE("a case that requires devices sees that many emulated devices", "[driver][batch]") {
  BatchProgram program(DeviceBody);
  program.configuration.environment[conformance::environment::IsolatedLauncher] = "1";
  program.configuration.environment["CUDA_VISIBLE_DEVICES"] = "GPU-probed";
  auto tests = BatchProgram::cases({"one", "two"});
  for (auto &test : tests)
    test.requiredDevices = 4;
  const auto batched = program.run(tests);
  CHECK(batched[0].status == 0);
  CHECK(batched[1].status == 0);
  CHECK(program.log(0).contains("count=4 visible=unset"));
  CHECK(program.log(1).contains("count=4 visible=unset"));
  CHECK(executeCase(program.configuration, tests[0]).status == 0);
  CHECK(program.log(0).contains("count=4 visible=unset"));
  CHECK(program.invocations() == std::vector<std::string>{"--batch", "--case one"});
  tests[0].requiredDevices = 0;
  CHECK(executeCase(program.configuration, tests[0]).status == 0);
  CHECK(program.log(0).contains("count=unset visible=GPU-probed"));
}

TEST_CASE("a case that requires more devices than a host run selects is skipped", "[driver][batch]") {
  const BatchProgram program(DeviceBody);
  auto tests = BatchProgram::cases({"one", "two"});
  for (auto &test : tests)
    test.requiredDevices = 2;
  for (const auto &result : program.run(tests)) {
    CHECK(result.status == SkipReturnCode);
    CHECK(result.message == "needs 2 devices");
  }
  CHECK(executeCase(program.configuration, tests[0]).message == "needs 2 devices");
  CHECK_FALSE(fs::exists(program.artifact / "invocations"));
}

TEST_CASE("workload expected failures parse, inherit and reject incomplete patterns and duplicates", "[driver][expected-failure]") {
  TemporaryDirectory const directory;
  const auto write = [&](const char *name, std::string_view text) {
    std::ofstream(directory.path / (std::string(name) + ".toml")) << text;
  };
  write("base", "specs = ['[fixture]']\n[[expected_failures]]\nidentity = 'dEQP-VK.a.one'\ntext = 'known diagnostic'\n"
                "reason = 'no registered driver id'\n");
  write("child", "extends = 'base'\n");
  write("replace", "extends = 'base'\n[[expected_failures]]\nidentity = 'dEQP-VK.a.two'\ntext = 'other diagnostic'\nreason = 'second'\n");
  write("incomplete", "specs = ['[fixture]']\n[[expected_failures]]\nidentity = 'dEQP-VK.a.one'\ntext = 'known diagnostic'\n");
  write("pattern", "specs = ['[fixture]']\n[[expected_failures]]\nidentity = 'dEQP-VK.a.*'\ntext = 'x'\nreason = 'y'\n");
  write("duplicate", "specs = ['[fixture]']\n[[expected_failures]]\nidentity = 'dEQP-VK.a.one'\ntext = 'x'\nreason = 'y'\n"
                     "[[expected_failures]]\nidentity = 'dEQP-VK.a.one'\ntext = 'z'\nreason = 'w'\n");
  RunOptions options;
  options.workloads = directory.path;
  const auto load = [&](const char *name) {
    options.workload = name;
    return loadWorkload(options);
  };
  const auto base = load("base");
  REQUIRE(base.expectedFailures.size() == 1);
  CHECK(base.expectedFailures[0].identity == "dEQP-VK.a.one");
  CHECK(base.expectedFailures[0].text == "known diagnostic");
  CHECK(base.expectedFailures[0].reason == "no registered driver id");
  const auto child = load("child");
  REQUIRE(child.expectedFailures.size() == 1);
  CHECK(child.expectedFailures[0].identity == "dEQP-VK.a.one");
  const auto replaced = load("replace");
  REQUIRE(replaced.expectedFailures.size() == 1);
  CHECK(replaced.expectedFailures[0].identity == "dEQP-VK.a.two");
  CHECK_THROWS_WITH(load("incomplete"), "expected failure needs an identity, a text and a reason");
  CHECK_THROWS_WITH(load("pattern"), "expected failure identity must be exact, not a pattern: dEQP-VK.a.*");
  CHECK_THROWS_WITH(load("duplicate"), "duplicate expected failure identity: dEQP-VK.a.one");
}

TEST_CASE("an expected failure exempts only a matching normal failure", "[driver][expected-failure]") {
  TemporaryDirectory const directory;
  const auto artifact = directory.path / "artifact";
  fs::create_directories(artifact);
  const auto program = artifact / "scripty";
  std::ofstream(program) << R"(
#!/bin/sh
case "$1" in
  --case)
    case "$2" in
      pass) echo "all good" ;;
      text) echo "the recorded diagnostic"; exit 1 ;;
      other) echo "a different diagnostic"; exit 1 ;;
      crash) kill -SEGV $$ ;;
      hang) sleep 30 ;;
      skip) echo "cannot run here"; exit 4 ;;
    esac ;;
esac
)";
  fs::permissions(program, fs::perms::owner_exec | fs::perms::owner_read, fs::perm_options::add);
  std::ofstream(artifact / "test-programs.txt") << "scripty\t2\tcases\n";
  ExecutionConfig config;
  config.directory = artifact.string();
  config.reportDirectory = (directory.path / "reports").string();
  config.deviceLock = false;
  const auto execute = [&](const std::string &identity, uint32_t timeout, std::optional<ExpectedFailure> expected) {
    return executeCase(config, {.identity = identity,
                                .program = "scripty",
                                .timeoutSeconds = timeout,
                                .index = 0,
                                .count = 1,
                                .expectedFailure = std::move(expected)});
  };
  const auto listed = [](const std::string &identity, const std::string &text) {
    return ExpectedFailure{.identity = identity, .text = text, .reason = "known CTS gap"};
  };
  SECTION("a matching failure is an expected failure") {
    const auto result = execute("text", 10, listed("text", "the recorded diagnostic"));
    CHECK(result.status == 1);
    CHECK(result.expectedFailure.value_or("") == "known CTS gap");
    CHECK_FALSE(result.expectedFailureProblem.has_value());
  }
  SECTION("a pass is an unexpected pass") {
    const auto result = execute("pass", 10, listed("pass", "all good"));
    CHECK(result.status == 0);
    CHECK_FALSE(result.expectedFailure.has_value());
    CHECK(result.expectedFailureProblem.value_or("") == "passed, but is listed as an expected failure");
  }
  SECTION("a failure with other text stays red") {
    const auto result = execute("other", 10, listed("other", "the recorded diagnostic"));
    CHECK(result.status == 1);
    CHECK_FALSE(result.expectedFailure.has_value());
    CHECK(result.expectedFailureProblem.value_or("").contains("expected failure text not found"));
  }
  SECTION("a crash stays red") {
    const auto result = execute("crash", 10, listed("crash", "the recorded diagnostic"));
    CHECK(result.status == 128 + SIGSEGV);
    CHECK_FALSE(result.expectedFailure.has_value());
    CHECK(result.expectedFailureProblem.value_or("").contains("crashed"));
  }
  SECTION("a time limit stays red") {
    const auto result = execute("hang", 1, listed("hang", "the recorded diagnostic"));
    CHECK(result.status == 124);
    CHECK_FALSE(result.expectedFailure.has_value());
    CHECK(result.expectedFailureProblem.value_or("").contains("time limit"));
  }
  SECTION("a skip stays red") {
    const auto result = execute("skip", 10, listed("skip", "the recorded diagnostic"));
    CHECK(result.status == SkipReturnCode);
    CHECK_FALSE(result.expectedFailure.has_value());
    CHECK(result.expectedFailureProblem.value_or("").contains("skipped"));
  }
  SECTION("a machine profile skip stays red") {
    auto skippedConfig = config;
    skippedConfig.skips = {"skip"};
    const auto result = executeCase(skippedConfig, {.identity = "skip",
                                                    .program = "scripty",
                                                    .timeoutSeconds = 10,
                                                    .index = 0,
                                                    .count = 1,
                                                    .expectedFailure = listed("skip", "the recorded diagnostic")});
    CHECK(result.status == SkipReturnCode);
    CHECK_FALSE(result.expectedFailure.has_value());
    CHECK(result.expectedFailureProblem.value_or("") == "skipped, but is listed as an expected failure");
  }
}

TEST_CASE("expected failures are counted apart and keep their JUnit case not passed", "[driver][expected-failure]") {
  TemporaryDirectory const directory;
  const auto artifact = directory.path / "artifacts/opencl";
  fs::create_directories(artifact);
  fs::copy_file(Fixture, artifact / ("conformance-device" + Fixture.extension().string()));
  std::ofstream(artifact / "artifact.toml") << "backend = 'opencl'\n";
  const auto program = artifact / "scripty";
  std::ofstream(program) << R"(
#!/bin/sh
case "$1" in
  --list) printf 'pass\ntext\nother\nskip\n' ;;
  --case)
    case "$2" in
      pass) echo "all good" ;;
      text) echo "the recorded diagnostic"; exit 1 ;;
      other) echo "a different diagnostic"; exit 1 ;;
      skip) echo "cannot run here"; exit 4 ;;
    esac ;;
esac
)";
  fs::permissions(program, fs::perms::owner_exec | fs::perms::owner_read, fs::perm_options::add);
  std::ofstream(artifact / "test-programs.txt") << "scripty\t10\tcases\n";
  const auto workloads = directory.path / "workloads";
  fs::create_directories(workloads);
  const auto reports = directory.path / "reports";
  const auto run = [&] {
    auto environment = baseEnvironment();
    environment[conformance::environment::JobCount] = "1";
    return runProcess({Driver.string(), "run", "--direct", "--artifacts", artifact.parent_path().string(), "--output", reports.string(),
                       "--workloads", workloads.string(), "opencl"},
                      directory.path, environment, 30s, {}, true);
  };
  const auto workload = [&](std::string_view selection, std::string_view identity, std::string_view text) {
    std::ofstream(workloads / "short.toml") << fmt::format("include_cases = ['{}']\n[[expected_failures]]\nidentity = '{}'\ntext = '{}'\n"
                                                           "reason = 'known CTS gap'\n",
                                                           selection, identity, text);
  };
  SECTION("a matching failure keeps the run green") {
    workload("text", "text", "the recorded diagnostic");
    const auto result = run();
    INFO(result.output);
    INFO(result.error);
    CHECK(result.status == 0);
    CHECK(result.output.contains("0 failed (0 time limit), 1 expected failure,"));
    CHECK(result.output.contains("expected failure: opencl/scripty/text (known CTS gap)"));
    for (const auto &report : fs::directory_iterator(reports / "direct")) {
      const auto junit = read(report.path() / "junit.xml");
      CHECK(junit.contains("skipped message=\"expected failure: known CTS gap\""));
      CHECK(junit.contains("failures=\"0\""));
      CHECK(junit.contains("skipped=\"1\""));
    }
  }
  SECTION("a passing case listed as an expected failure is red") {
    workload("pass", "pass", "all good");
    const auto result = run();
    INFO(result.output);
    CHECK(result.status == 1);
    CHECK(result.output.contains("passed, but is listed as an expected failure"));
  }
  SECTION("a skipped listed case is one failure") {
    workload("skip", "skip", "the recorded diagnostic");
    const auto result = run();
    INFO(result.output);
    CHECK(result.status == 1);
    CHECK(result.output.contains("0 passed, 0 completion only, 0 skipped, 1 failed (0 time limit), 0 not run of 1 cases"));
    for (const auto &report : fs::directory_iterator(reports / "direct")) {
      const auto junit = read(report.path() / "junit.xml");
      CHECK(junit.contains("failures=\"1\""));
      CHECK(junit.contains("skipped=\"0\""));
    }
  }
  SECTION("a name that matches no scheduled case is an error") {
    workload("text", "absent", "the recorded diagnostic");
    const auto result = run();
    INFO(result.error);
    CHECK(result.status == 2);
    CHECK(result.error.contains("expected failure matches no case: absent"));
  }
}
