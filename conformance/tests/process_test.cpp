#include <algorithm>
#include <array>
#include <atomic>
#include <chrono>
#include <csignal>
#include <cstdint>
#include <cstdlib>
#include <filesystem>
#include <future>
#include <map>
#include <optional>
#include <sstream>
#include <string>
#include <string_view>
#include <system_error>
#include <thread>
#include <utility>
#include <vector>

#include <catch2/catch_test_macros.hpp>

#ifndef _WIN32
  #include <unistd.h>
#endif

#include "conformance/platform.hpp"

#include "driver.hpp"
#include "scoped_environment.hpp"

namespace {
namespace fs = std::filesystem;
using namespace std::chrono_literals;
namespace process = conformance::process;
const fs::path Fixture = CONFORMANCE_FIXTURE;

struct TemporaryDirectory {
  fs::path path =
      fs::temp_directory_path() / ("conformance-process-" + std::to_string(std::chrono::steady_clock::now().time_since_epoch().count()));
  TemporaryDirectory() {
    fs::create_directories(path);
    path = fs::canonical(path);
  }
  TemporaryDirectory(const TemporaryDirectory &) = delete;
  TemporaryDirectory &operator=(const TemporaryDirectory &) = delete;
  ~TemporaryDirectory() {
    std::error_code error;
    fs::remove_all(path, error);
  }
};

std::map<std::string, std::string> environment(std::map<std::string, std::string> extra = {}) {
  std::map<std::string, std::string> result;
  for (const auto *name : {"PATH", "HOME", "TMPDIR", "TEMP", "TMP", "SystemRoot"})
    if (const auto *value = std::getenv(name)) result[name] = value;
  for (auto &[key, value] : extra)
    result[key] = value;
  return result;
}

std::string normalise(std::string text) {
  text.erase(std::remove(text.begin(), text.end(), '\r'), text.end());
  return text;
}

process::Child::Stream streamOf(int index) { return static_cast<process::Child::Stream>(index); }

std::optional<process::ExitStatus> waitFor(process::Child &child, std::chrono::steady_clock::time_point deadline) {
  for (;;) {
    if (const auto status = child.pollExit()) return status;
    if (std::chrono::steady_clock::now() >= deadline) return std::nullopt;
    std::this_thread::sleep_for(5ms);
  }
}

struct Outcome {
  int32_t status = -1;
  bool timedOut = false;
  std::string output, error;
};

Outcome run(const std::vector<std::string> &command, std::chrono::milliseconds limit, std::map<std::string, std::string> extra = {},
            const fs::path &directory = {}, uint64_t memoryLimit = 0) {
  Outcome outcome;
  std::string error;
  auto child = process::Child::spawn(command, directory.empty() ? Fixture.parent_path() : directory, environment(std::move(extra)),
                                     memoryLimit, false, error);
  INFO(error);
  REQUIRE(child.valid());
  const auto deadline = std::chrono::steady_clock::now() + limit;
  bool open[2]{true, true};
  std::array<char, 4096> buffer{};
  while (open[0] || open[1]) {
    const auto now = std::chrono::steady_clock::now();
    if (now >= deadline) {
      break;
    }
    const auto remaining = std::chrono::duration_cast<std::chrono::milliseconds>(deadline - now).count();
    const auto ready = child.wait(static_cast<int>(std::min<int64_t>(remaining, 100)));
    REQUIRE_FALSE(ready.failed);
    for (int stream = 0; stream < 2; ++stream) {
      if (!open[stream] || !(stream == 0 ? ready.output : ready.error)) {
        continue;
      }
      const auto read = child.read(streamOf(stream), buffer.data(), buffer.size());
      if (read > 0) {
        (stream == 0 ? outcome.output : outcome.error).append(buffer.data(), static_cast<size_t>(read));
      } else if (read == 0) {
        open[stream] = false;
        child.closeStream(streamOf(stream));
      }
    }
  }
  if (const auto status = waitFor(child, deadline)) {
    outcome.status = status->status;
    return outcome;
  }
  outcome.timedOut = true;
  child.terminate();
  if (!waitFor(child, std::chrono::steady_clock::now() + 1s)) {
    child.kill();
    (void)waitFor(child, std::chrono::steady_clock::now() + 2s);
  }
  if (const auto status = child.pollExit()) outcome.status = status->status;
  return outcome;
}

bool gone(int32_t id) {
  for (int attempt = 0; attempt < 400; ++attempt) {
    if (!process::processAlive(id)) return true;
    std::this_thread::sleep_for(5ms);
  }
  return false;
}

bool executableOnPath(const char *name) {
#ifdef _WIN32
  (void)name;
  return false;
#else
  const char *value = std::getenv("PATH");
  if (!value) return false;
  const std::string_view path(value);
  for (size_t begin = 0; begin <= path.size();) {
    const auto end = path.find(':', begin);
    const auto directory = std::string(path.substr(begin, end == std::string_view::npos ? path.size() - begin : end - begin));
    if (::access((directory + "/" + name).c_str(), X_OK) == 0) return true;
    if (end == std::string_view::npos) break;
    begin = end + 1;
  }
  return false;
#endif
}
} // namespace

TEST_CASE("the process layer reports exit codes", "[process]") {
  CHECK(run({Fixture.string(), "--exit-with", "0"}, 30s).status == 0);
  CHECK(run({Fixture.string(), "--exit-with", "7"}, 30s).status == 7);
  CHECK(run({Fixture.string(), "--exit-with", "139"}, 30s).status == 139);
}

TEST_CASE("the process layer captures output and error separately", "[process]") {
  const auto result = run({Fixture.string(), "--streams"}, 30s);
  CHECK(result.status == 0);
  CHECK(normalise(result.output) == "standard output\n");
  CHECK(normalise(result.error) == "standard error\n");
}

TEST_CASE("the process layer replaces the environment", "[process]") {
  const conformance_test::Environment parentOnly("GEMSTONE_PROCESS_PARENT", "present");
  CHECK(normalise(
            run({Fixture.string(), "--print-environment", "GEMSTONE_PROCESS_VALUE"}, 30s, {{"GEMSTONE_PROCESS_VALUE", "present"}}).output)
        == "present\n");
  CHECK(normalise(run({Fixture.string(), "--print-environment", "GEMSTONE_PROCESS_PARENT"}, 30s).output) == "<unset>\n");
  CHECK(normalise(run({Fixture.string(), "--print-environment", "GEMSTONE_PROCESS_VALUE"}, 30s).output) == "<unset>\n");
}

TEST_CASE("the process layer starts the child in its directory", "[process]") {
  const TemporaryDirectory directory;
  const auto result = run({Fixture.string(), "--print-directory"}, 30s, {}, directory.path);
  REQUIRE(result.status == 0);
  auto reported = result.output;
  while (!reported.empty() && (reported.back() == '\n' || reported.back() == '\r'))
    reported.pop_back();
  CHECK(fs::equivalent(fs::path(reported), directory.path));
}

TEST_CASE("the process layer reports a crash as a crash", "[process]") {
  const auto result = run({Fixture.string(), "--crash"}, 30s);
  CHECK(result.status == 139);
}

TEST_CASE("the process layer reports a program that cannot be started", "[process]") {
  const auto result = run({(fs::temp_directory_path() / "gemstone-no-such-program").string()}, 30s);
  CHECK(result.status == 127);
}

TEST_CASE("the process layer kills the whole tree on timeout", "[process]") {
  const auto result = run({Fixture.string(), "--process-tree"}, 500ms);
  CHECK(result.timedOut);
  REQUIRE_FALSE(result.output.empty());
  const auto child = std::stoi(result.output);
  CHECK(gone(child));
}

TEST_CASE("concurrent spawns keep their output pipes separate", "[process]") {
  bool leaked = false;
  for (int iteration = 0; iteration < 20 && !leaked; ++iteration) {
    std::string error;
    const auto holder =
        process::Child::spawn({Fixture.string(), "--ignore-termination"}, Fixture.parent_path(), environment(), 0, false, error);
    REQUIRE(holder.valid());
    auto quick = std::async(std::launch::async, [&] {
      std::string inner;
      return process::Child::spawn({Fixture.string(), "--streams"}, Fixture.parent_path(), environment(), 0, false, inner);
    });
    std::string other;
    const auto second =
        process::Child::spawn({Fixture.string(), "--ignore-termination"}, Fixture.parent_path(), environment(), 0, false, other);
    auto child = quick.get();
    REQUIRE(child.valid());
    const auto deadline = std::chrono::steady_clock::now() + 5s;
    bool open[2]{true, true};
    std::array<char, 4096> buffer{};
    std::string output;
    std::string errorOutput;
    while ((open[0] || open[1]) && std::chrono::steady_clock::now() < deadline) {
      const auto ready = child.wait(50);
      for (int stream = 0; stream < 2; ++stream) {
        if (!open[stream] || !(stream == 0 ? ready.output : ready.error)) {
          continue;
        }
        const auto read = child.read(streamOf(stream), buffer.data(), buffer.size());
        if (read > 0) {
          (stream == 0 ? output : errorOutput).append(buffer.data(), static_cast<size_t>(read));
        } else if (read == 0) {
          open[stream] = false;
          child.closeStream(streamOf(stream));
        }
      }
    }
    leaked = open[0] || open[1];
    CHECK_FALSE(leaked);
    CHECK(normalise(output) == "standard output\n");
    CHECK(normalise(errorOutput) == "standard error\n");
  }
}

TEST_CASE("the process layer limits the memory of the tree", "[process]") {
  const auto unlimited = run({Fixture.string(), "--allocate-megabytes", "64"}, 60s);
  CHECK(unlimited.status == 0);
#ifndef __APPLE__
  const auto limited = run({Fixture.string(), "--allocate-megabytes", "512"}, 60s, {}, {}, uint64_t{128} * 1024 * 1024);
  CHECK_FALSE(limited.timedOut);
  CHECK(limited.status != 0);
  CHECK_FALSE(limited.output.contains("allocated"));
#endif
}

TEST_CASE("the process layer samples the peak memory of the tree", "[process]") {
#ifdef __linux__
  conformance::driver::CaseMemory memory;
  const auto result = conformance::driver::runProcess({Fixture.string(), "--allocate-megabytes", "128", "200"}, Fixture.parent_path(),
                                                      environment(), 60s, {}, true, nullptr, {}, &memory);
  CHECK(result.status == 0);
  CHECK(result.peakMemoryKilobytes >= 128 * 1024);
  CHECK(memory.overallMegabytes() >= 128);
#endif
}

TEST_CASE("an interruption scope forwards signals while it lives", "[process]") {
  static std::atomic<int32_t> received{0};
  {
    const process::InterruptionScope scope([](int32_t signal) { received.store(signal); });
    std::raise(SIGTERM);
    CHECK(received.load() == SIGTERM);
  }
  received.store(0);
}

TEST_CASE("runProcess forwards an interruption to the child tree", "[process]") {
  auto raising = std::async(std::launch::async, [] {
    std::this_thread::sleep_for(500ms);
    std::raise(SIGTERM);
  });
  const auto result =
      conformance::driver::runProcess({Fixture.string(), "--process-tree"}, Fixture.parent_path(), environment(), 30s, {}, true);
  raising.get();
  CHECK(result.status == 128 + SIGTERM);
  CHECK_FALSE(result.timedOut);
  REQUIRE_FALSE(result.output.empty());
  CHECK(gone(std::stoi(result.output)));
}

TEST_CASE("a timed-out child leaves a stack capture when a stack tool exists", "[process]") {
  std::ostringstream log;
  const auto result =
      conformance::driver::runProcess({Fixture.string(), "--process-tree"}, Fixture.parent_path(), environment(), 500ms, {}, true, &log);
  CHECK(result.timedOut);
  if (executableOnPath("eu-stack") || executableOnPath("gdb")) {
    INFO(log.str());
    CHECK(log.str().contains("== process"));
    CHECK_FALSE(log.str().contains("no stack from"));
  }
}

TEST_CASE("the process layer passes non-ASCII arguments and directories", "[process]") {
  const TemporaryDirectory root;
#ifdef _WIN32
  const fs::path named = fs::path(L"conformance-\u00fc");
#else
  const fs::path named = "conformance-\u00fc";
#endif
  const auto directory = root.path / named;
  fs::create_directory(directory);
  const auto argument = named.string();
  const auto echoed = run({Fixture.string(), "--print-argument", argument}, 30s, {}, directory);
  REQUIRE(echoed.status == 0);
  CHECK(normalise(echoed.output) == argument + "\n");
  const auto listed = run({Fixture.string(), "--print-directory"}, 30s, {}, directory);
  REQUIRE(listed.status == 0);
  auto reported = listed.output;
  while (!reported.empty() && (reported.back() == '\n' || reported.back() == '\r'))
    reported.pop_back();
  CHECK(fs::equivalent(fs::path(reported), directory));
}

TEST_CASE("the process layer preserves arguments with spaces, quotes and backslashes", "[process]") {
  const std::vector<std::string> arguments = {
      "plain", "with space", "with \"quote\"", "trailing backslash\\", "\\\\two leading", "tab\there", ""};
  auto command = std::vector<std::string>{Fixture.string(), "--echo-arguments"};
  command.insert(command.end(), arguments.begin(), arguments.end());
  const auto result = run(command, 30s);
  REQUIRE(result.status == 0);
  const auto text = normalise(result.output);
  std::vector<std::string> lines;
  for (size_t begin = 0; begin < text.size();) {
    const auto end = text.find('\n', begin);
    lines.push_back(text.substr(begin, end == std::string::npos ? std::string::npos : end - begin));
    if (end == std::string::npos) break;
    begin = end + 1;
  }
  CHECK(lines == arguments);
}
