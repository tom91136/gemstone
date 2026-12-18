#include <cstdlib>
#include <string_view>

#include <catch2/catch_test_macros.hpp>

#include <boundary_faults.hpp>
#include GEMSTONE_FAULT_CASES_HEADER

#include <gemstone/platform.hpp>

#ifdef _WIN32
  #include <string>
#else
  #include <csignal>

  #include <unistd.h>

  #include <sys/resource.h>
  #include <sys/types.h>
  #include <sys/wait.h>

  #ifdef __linux__
    #include <linux/prctl.h>
    #include <sys/prctl.h>
  #endif
#endif

#ifdef GEMSTONE_CUPTI_CALLBACK_CHECK
  #include <cstdint>
  #include <cstring>
  #include <vector>
#endif

namespace {

using gemstone::fault::Case;
using gemstone::fault::Kind;

#ifdef GEMSTONE_CUPTI_CALLBACK_CHECK
struct DriverCall {
  uint32_t callback;
  uint32_t phase;
  int result;
};

std::vector<DriverCall> driverCalls;
#endif

size_t children = 0;

#ifdef _WIN32
constexpr const char *CaseVariable = "GEMSTONE_BOUNDARY_CASE";
constexpr const char *MemoryVariable = "GEMSTONE_BOUNDARY_MEMORY";
constexpr const char *TestVariable = "GEMSTONE_BOUNDARY_TEST";

struct Selection {
  bool child = false;
  std::string_view test;
  size_t index = 0;
  bool outOfMemory = false;
};

const Selection &selection() {
  static const Selection value = [] {
    const char *index = std::getenv(CaseVariable);
    if (!index) return Selection{};
    const char *memory = std::getenv(MemoryVariable);
    const char *test = std::getenv(TestVariable);
    return Selection{.child = true,
                     .test = test ? std::string_view(test) : std::string_view{},
                     .index = static_cast<size_t>(std::strtoull(index, nullptr, 10)),
                     .outOfMemory = memory && std::string_view(memory) == "1"};
  }();
  return value;
}

int run(std::string_view test, size_t index, const Case &entry, bool outOfMemory) {
  const auto &selected = selection();
  if (selected.child) {
    if (selected.test != test || selected.index != index) return 0;
    gemstone::fault::throwBadAlloc = selected.outOfMemory;
    const bool ok = [&] noexcept { return entry.check(selected.outOfMemory); }();
    std::_Exit(ok ? 0 : 1);
  }
  ++children;
  gemstone::platform::setEnvironment(CaseVariable, std::to_string(index).c_str());
  gemstone::platform::setEnvironment(MemoryVariable, outOfMemory ? "1" : "0");
  gemstone::platform::setEnvironment(TestVariable, std::string(test).c_str());
  const int status = gemstone::platform::runProcess({gemstone::platform::executablePath()}).status;
  gemstone::platform::unsetEnvironment(CaseVariable);
  gemstone::platform::unsetEnvironment(MemoryVariable);
  gemstone::platform::unsetEnvironment(TestVariable);
  return status;
}
#else
// A noexcept frame stands for the C or foreign-runtime caller that cannot unwind a C++ exception
int run(std::string_view, size_t, const Case &entry, bool outOfMemory) {
  ++children;
  const pid_t child = fork();
  if (child < 0) return -1;
  if (child == 0) {
    const rlimit noCore{.rlim_cur = 0, .rlim_max = 0};
    setrlimit(RLIMIT_CORE, &noCore);
  #ifdef __linux__
    prctl(PR_SET_DUMPABLE, 0);
  #endif
    gemstone::fault::throwBadAlloc = outOfMemory;
    const bool ok = [&] noexcept { return entry.check(outOfMemory); }();
    std::_Exit(ok ? 0 : 1);
  }
  int status = 0;
  if (waitpid(child, &status, 0) != child) return -1;
  return WIFSIGNALED(status) ? 128 + WTERMSIG(status) : WEXITSTATUS(status);
}
#endif

size_t terminatingCount() {
  size_t count = 0;
  for (const auto &entry : GEMSTONE_FAULT_CASES)
    if (entry.kind == Kind::Terminating) ++count;
  return count;
}

void expectReported(std::string_view test, bool outOfMemory) {
  const size_t before = children;
  for (size_t index = 0; index < GEMSTONE_FAULT_CASES.size(); ++index) {
    const auto &entry = GEMSTONE_FAULT_CASES[index];
    if (entry.kind == Kind::Terminating) continue;
    INFO(entry.name);
    CHECK(run(test, index, entry, outOfMemory) == 0);
  }
  CHECK(children - before == GEMSTONE_FAULT_CASES.size() - terminatingCount());
}

} // namespace

#ifdef GEMSTONE_CUPTI_CALLBACK_CHECK
extern "C" void gemstone_cupti_driver_phase(uint32_t callback, uint32_t phase, const void *, void *returnValue) {
  int result = 0;
  std::memcpy(&result, returnValue, sizeof(result));
  driverCalls.push_back({.callback = callback, .phase = phase, .result = result});
}
#endif

TEST_CASE("every boundary reports std::bad_alloc as the out of memory code") { expectReported("bad_alloc", true); }

TEST_CASE("every boundary reports another exception as the unknown code") { expectReported("unknown", false); }

TEST_CASE("entry points without an error channel terminate explicitly") {
  const size_t before = children;
  for (size_t index = 0; index < GEMSTONE_FAULT_CASES.size(); ++index) {
    const auto &entry = GEMSTONE_FAULT_CASES[index];
    if (entry.kind != Kind::Terminating) continue;
    for (const bool outOfMemory : {true, false}) {
      INFO(entry.name);
      CHECK(run("terminating", index, entry, outOfMemory) == gemstone::platform::abortStatus());
    }
  }
  CHECK(children - before == 2 * terminatingCount());
}

#ifdef GEMSTONE_CUPTI_CALLBACK_CHECK
TEST_CASE("a throwing boundary reports its failure code on the cupti exit callback") {
  for (const auto &entry : GEMSTONE_FAULT_CASES) {
    if (entry.kind == Kind::Terminating) continue;
    for (const bool outOfMemory : {true, false}) {
      driverCalls.clear();
      gemstone::fault::throwBadAlloc = outOfMemory;
      (void)entry.check(outOfMemory);
      if (driverCalls.empty()) continue;
      INFO(entry.name);
      REQUIRE(driverCalls.size() == 2);
      CHECK(driverCalls[0].phase == 0);
      CHECK(driverCalls[0].result == 0);
      CHECK(driverCalls[1].phase == 1);
      CHECK(driverCalls[1].result != 0);
    }
  }
  gemstone::fault::throwBadAlloc = false;
}
#endif
