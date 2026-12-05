#include <csignal>
#include <cstdlib>

#include <unistd.h>

#include <catch2/catch_test_macros.hpp>

#include <boundary_faults.hpp>
#include <sys/resource.h>
#include <sys/wait.h>

#include GEMSTONE_FAULT_CASES_HEADER

namespace {

using gemstone::fault::Case;
using gemstone::fault::Kind;

// A noexcept frame stands for the C or foreign-runtime caller that cannot unwind a C++ exception
int run(const Case &entry, bool outOfMemory) {
  const pid_t child = fork();
  if (child < 0) return -1;
  if (child == 0) {
    const rlimit noCore{.rlim_cur = 0, .rlim_max = 0};
    setrlimit(RLIMIT_CORE, &noCore);
    gemstone::fault::throwBadAlloc = outOfMemory;
    const bool ok = [&] noexcept { return entry.check(outOfMemory); }();
    std::_Exit(ok ? 0 : 1);
  }
  int status = 0;
  if (waitpid(child, &status, 0) != child) return -1;
  return WIFSIGNALED(status) ? 128 + WTERMSIG(status) : WEXITSTATUS(status);
}

void expectReported(bool outOfMemory) {
  for (const auto &entry : GEMSTONE_FAULT_CASES) {
    if (entry.kind == Kind::Terminating) continue;
    INFO(entry.name);
    CHECK(run(entry, outOfMemory) == 0);
  }
}

} // namespace

TEST_CASE("every boundary reports std::bad_alloc as the out of memory code") { expectReported(true); }

TEST_CASE("every boundary reports another exception as the unknown code") { expectReported(false); }

TEST_CASE("entry points without an error channel terminate explicitly") {
  for (const auto &entry : GEMSTONE_FAULT_CASES) {
    if (entry.kind != Kind::Terminating) continue;
    for (const bool outOfMemory : {true, false}) {
      INFO(entry.name);
      CHECK(run(entry, outOfMemory) == 128 + SIGABRT);
    }
  }
}
