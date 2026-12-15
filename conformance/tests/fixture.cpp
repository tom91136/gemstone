#include <chrono>
#include <csignal>
#include <cstdint>
#include <cstdlib>
#include <filesystem>
#include <fstream>
#include <iostream>
#include <new>
#include <string>
#include <string_view>
#include <thread>
#include <vector>

#ifndef _WIN32
  #include <unistd.h>
#endif

#ifdef __linux__
  #include <linux/prctl.h>
  #include <sys/prctl.h>
#endif

#ifdef _WIN32
  #ifndef NOMINMAX
    #define NOMINMAX
  #endif
  #include <windows.h>
#endif

#include <catch2/catch_session.hpp>
#include <catch2/catch_test_macros.hpp>

#include <conformance/environment_keys.hpp>

namespace {
std::string executableName;

int32_t processId() {
#ifdef _WIN32
  return static_cast<int32_t>(GetCurrentProcessId());
#else
  return static_cast<int32_t>(::getpid());
#endif
}

int32_t parentId() {
#ifdef _WIN32
  return 0;
#else
  return static_cast<int32_t>(::getppid());
#endif
}

[[noreturn]] void pauseForever() {
#ifdef _WIN32
  for (;;)
    Sleep(1000);
#else
  for (;;)
    pause();
#endif
}

void ignoreTermination() {
  std::signal(SIGTERM, SIG_IGN);
#ifdef _WIN32
  SetConsoleCtrlHandler([](DWORD) -> BOOL { return TRUE; }, TRUE);
#endif
}

int32_t spawnIgnoringChild() {
#ifdef _WIN32
  char buffer[MAX_PATH] = {};
  GetModuleFileNameA(nullptr, buffer, MAX_PATH);
  std::string line = "\"" + std::string(buffer) + "\" --ignore-termination";
  STARTUPINFOA startup{};
  startup.cb = sizeof(startup);
  PROCESS_INFORMATION process{};
  if (!CreateProcessA(nullptr, line.data(), nullptr, nullptr, FALSE, 0, nullptr, nullptr, &startup, &process)) return -1;
  CloseHandle(process.hThread);
  CloseHandle(process.hProcess);
  return static_cast<int32_t>(process.dwProcessId);
#else
  const auto child = fork();
  if (child == 0) {
    ignoreTermination();
    pauseForever();
  }
  return static_cast<int32_t>(child);
#endif
}
} // namespace

extern "C" [[gnu::noinline]] void stackProbe() { pauseForever(); }

TEST_CASE("a comma, bracket[quoted] star* backslash\\ semi; quote\" unicode-π", "[fixture][pass]") {
  if (const auto *report = std::getenv(conformance::environment::ReportDir)) {
    std::ofstream(std::filesystem::path(report) / "result.txt") << "pass\n";
    const auto *program = std::getenv(conformance::environment::Program);
    REQUIRE(program);
    REQUIRE(std::string_view(program) == executableName);
  }
  const auto *expected = std::getenv("EXPECTED_ENVIRONMENT");
  if (expected) {
    const auto *value = std::getenv("PROPAGATED_ENVIRONMENT");
    REQUIRE(value);
    REQUIRE(std::string(value) == expected);
  }
  const auto *architecture = std::getenv(conformance::environment::TargetArch);
  REQUIRE((architecture == nullptr || std::string_view(architecture).empty()));
}

TEST_CASE("z skipped", "[fixture][skip]") { SKIP("native skip fixture"); }

TEST_CASE("not selected failure", "[failure]") { FAIL("wrong shard or spec selected"); }

TEST_CASE("noisy failure", "[noisy]") {
  std::cout << "first diagnostic\n";
  for (int i = 0; i < 5000; ++i)
    std::cout << "progress line\n";
  std::cout << "last diagnostic\n";
  std::cerr << "stderr diagnostic\n";
  FAIL("expected noisy failure");
}

TEST_CASE("hung case", "[hang]") {
  const auto child = spawnIgnoringChild();
  REQUIRE(child > 0);
  ignoreTermination();
  const auto *report = std::getenv(conformance::environment::ReportDir);
  REQUIRE(report);
  const auto pids = std::filesystem::path(report) / "hang.pids";
  std::ofstream(pids.string() + ".partial") << parentId() << ' ' << processId() << ' ' << child;
  std::filesystem::rename(pids.string() + ".partial", pids);
  stackProbe();
}

int main(int argc, char **argv) {
  executableName = std::filesystem::path(argv[0]).stem().string();
  if (argc > 2 && std::string_view(argv[1]).starts_with("--deqp-case=")) {
    const auto identity = std::string(argv[1]).substr(std::string_view("--deqp-case=").size());
    const auto log = std::string(argv[2]).substr(std::string_view("--deqp-log-filename=").size());
    std::ofstream(log) << "#beginTestCaseResult " << identity << "\n<TestCaseResult CasePath=\"" << identity
                       << R"(" Version="0.3.4"><Result StatusCode=")" << (identity.ends_with(".fail") ? "Fail" : "Pass")
                       << "\">fixture</Result></TestCaseResult>\n#endTestCaseResult\n";
    std::cout << "fixture dEQP output\n";
    return 0;
  }
  if (argc > 1 && std::string_view(argv[1]) == "--large-inventory") {
    const std::string group = "GROUP: " + std::string(1024 - 8, 'x') + "\n";
    for (size_t i = 0; i < size_t{129} * 1024; ++i)
      std::cout << group;
    std::cout << "TEST: dEQP-VK.last.case\n";
    return 0;
  }
  if (argc > 1 && std::string_view(argv[1]) == "--ignore-termination") {
    ignoreTermination();
    pauseForever();
  }
  if (argc > 1 && std::string_view(argv[1]) == "--julia-like") {
#ifndef _WIN32
  #ifdef __linux__
    ::prctl(PR_SET_NAME, "julia", 0, 0, 0);
  #endif
    std::signal(SIGQUIT, [](int) {
      constexpr std::string_view message = "julia task backtrace marker\n";
      (void)!::write(2, message.data(), message.size());
      ::_exit(0);
    });
    pauseForever();
#else
    return 2;
#endif
  }
  if (argc > 1 && std::string_view(argv[1]) == "--julia-stubborn") {
#ifndef _WIN32
  #ifdef __linux__
    ::prctl(PR_SET_NAME, "julia", 0, 0, 0);
  #endif
    std::signal(SIGQUIT, SIG_IGN);
    pauseForever();
#else
    return 2;
#endif
  }
  if (argc > 1 && std::string_view(argv[1]) == "--process-tree") {
    ignoreTermination();
    const auto child = spawnIgnoringChild();
    if (child < 0) return 2;
    std::cout << child << '\n' << std::flush;
    pauseForever();
  }
  if (argc > 2 && std::string_view(argv[1]) == "--exit-with") return static_cast<int>(std::strtol(argv[2], nullptr, 10));
  if (argc > 1 && std::string_view(argv[1]) == "--crash") {
    volatile int *address = nullptr;
    *address = 1;
    return 0;
  }
  if (argc > 1 && std::string_view(argv[1]) == "--streams") {
    std::cout << "standard output\n" << std::flush;
    std::cerr << "standard error\n" << std::flush;
    return 0;
  }
  if (argc > 2 && std::string_view(argv[1]) == "--print-environment") {
    const auto *value = std::getenv(argv[2]);
    std::cout << (value ? value : "<unset>") << '\n';
    return 0;
  }
  if (argc > 1 && std::string_view(argv[1]) == "--print-directory") {
    std::cout << std::filesystem::current_path().string() << '\n';
    return 0;
  }
  if (argc > 2 && std::string_view(argv[1]) == "--print-argument") {
    std::cout << argv[2] << '\n';
    return 0;
  }
  if (argc > 1 && std::string_view(argv[1]) == "--echo-arguments") {
    for (int index = 2; index < argc; ++index)
      std::cout << argv[index] << '\n';
    return 0;
  }
  if (argc > 2 && std::string_view(argv[1]) == "--allocate-megabytes") {
    const auto megabytes = std::strtoull(argv[2], nullptr, 10);
    try {
      std::vector<char> memory(static_cast<size_t>(megabytes) * 1024 * 1024);
      for (size_t offset = 0; offset < memory.size(); offset += 4096)
        memory[offset] = static_cast<char>(offset);
      std::cout << "allocated " << megabytes << '\n' << std::flush;
      if (argc > 3) std::this_thread::sleep_for(std::chrono::milliseconds(std::strtoull(argv[3], nullptr, 10)));
    } catch (const std::bad_alloc &) {
      return 3;
    }
    return 0;
  }
  if (std::filesystem::path(argv[0]).stem() == "conformance-device") {
    if (std::filesystem::exists("probe-barrier")) {
      std::ofstream("probe-pids") << parentId() << ' ' << processId();
      std::ofstream("probe-ready") << "ready";
      const auto deadline = std::chrono::steady_clock::now() + std::chrono::seconds(10);
      while (!std::filesystem::exists("probe-release")) {
        if (std::chrono::steady_clock::now() >= deadline) return 3;
        std::this_thread::sleep_for(std::chrono::milliseconds(5));
      }
    }
    if (std::filesystem::exists("probe-failure")) return 7;
    std::cout << R"({"device":"pci-0123456789abcdef0123456789abcdef","environment":{"CL_DEVICE_INDEX":"0"}})";
    return 0;
  }
  return Catch::Session().run(argc, argv);
}
