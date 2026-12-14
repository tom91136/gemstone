#pragma once

#include <chrono>
#include <string>
#include <string_view>

#include <gemstone/platform.hpp>
#include <gemstone/test_support.hpp>

#ifdef _WIN32
  #include <csignal>

  #include <gemstone/windows.hpp>
#else
  #include <fcntl.h>
  #include <poll.h>
  #include <signal.h>
  #include <unistd.h>

  #include <sys/resource.h>
  #include <sys/wait.h>
#endif

namespace gemstone_test {

struct ChildOutcome {
  int signal = 0;
  int exitCode = -1;
  std::string output;
};

#ifdef _WIN32
inline ChildOutcome runChildTest(std::string_view name) {
  ChildOutcome outcome;
  SECURITY_ATTRIBUTES inheritable{sizeof(SECURITY_ATTRIBUTES), nullptr, TRUE};
  HANDLE readEnd = nullptr;
  HANDLE writeEnd = nullptr;
  if (!CreatePipe(&readEnd, &writeEnd, &inheritable, 0)) return outcome;
  (void)SetHandleInformation(readEnd, HANDLE_FLAG_INHERIT, 0);
  std::string commandLine = "\"" + gemstone::platform::executablePath() + "\" \"" + std::string(name) + "\"";
  std::wstring wide(commandLine.size(), L'\0');
  const int wideLength =
      MultiByteToWideChar(CP_UTF8, 0, commandLine.data(), static_cast<int>(commandLine.size()), wide.data(), static_cast<int>(wide.size()));
  if (wideLength <= 0) {
    CloseHandle(readEnd);
    CloseHandle(writeEnd);
    return outcome;
  }
  wide.resize(static_cast<size_t>(wideLength));
  STARTUPINFOW startup{};
  startup.cb = sizeof(startup);
  startup.dwFlags = STARTF_USESTDHANDLES;
  startup.hStdInput = GetStdHandle(STD_INPUT_HANDLE);
  startup.hStdOutput = writeEnd;
  startup.hStdError = writeEnd;
  PROCESS_INFORMATION process{};
  const BOOL started = CreateProcessW(nullptr, wide.data(), nullptr, nullptr, TRUE, 0, nullptr, nullptr, &startup, &process);
  CloseHandle(writeEnd);
  if (!started) {
    CloseHandle(readEnd);
    return outcome;
  }
  const auto deadline = std::chrono::steady_clock::now() + scaled(std::chrono::seconds(120));
  char buffer[4096];
  for (;;) {
    DWORD available = 0;
    if (!PeekNamedPipe(readEnd, nullptr, 0, nullptr, &available, nullptr)) break;
    if (available == 0) {
      const auto remaining = std::chrono::duration_cast<std::chrono::milliseconds>(deadline - std::chrono::steady_clock::now());
      const DWORD wait = remaining.count() <= 0 ? 0 : static_cast<DWORD>(std::min<long long>(remaining.count(), 50));
      if (wait == 0 || WaitForSingleObject(process.hProcess, wait) == WAIT_OBJECT_0) {
        PeekNamedPipe(readEnd, nullptr, 0, nullptr, &available, nullptr);
        if (available == 0) break;
      }
      continue;
    }
    DWORD count = 0;
    if (!ReadFile(readEnd, buffer, sizeof(buffer), &count, nullptr) || count == 0) break;
    outcome.output.append(buffer, count);
  }
  if (WaitForSingleObject(process.hProcess, 0) == WAIT_TIMEOUT) TerminateProcess(process.hProcess, 1);
  DWORD code = 0;
  (void)GetExitCodeProcess(process.hProcess, &code);
  CloseHandle(process.hThread);
  CloseHandle(process.hProcess);
  CloseHandle(readEnd);
  switch (code) {
    case 3:
    case 0xC0000409: outcome.signal = SIGABRT; break;
    case 0xC0000005: outcome.signal = SIGSEGV; break;
    case 0xC000001D: outcome.signal = SIGILL; break;
    case 0xC0000094: outcome.signal = SIGFPE; break;
    default: outcome.exitCode = static_cast<int>(code); break;
  }
  return outcome;
}
#else
// Runs one hidden test case of this executable in a fresh process, so a test can expect the process to die.
inline ChildOutcome runChildTest(std::string_view name) {
  int pipes[2];
  if (pipe(pipes) != 0) return {};
  fcntl(pipes[0], F_SETFD, FD_CLOEXEC);
  fcntl(pipes[1], F_SETFD, FD_CLOEXEC);
  const std::string testName(name);
  const pid_t child = fork();
  if (child < 0) return {};
  if (child == 0) {
    const rlimit noCore{.rlim_cur = 0, .rlim_max = 0};
    setrlimit(RLIMIT_CORE, &noCore);
    dup2(pipes[1], STDOUT_FILENO);
    dup2(pipes[1], STDERR_FILENO);
    const std::string executable = gemstone::platform::executablePath();
    execl(executable.c_str(), executable.c_str(), testName.c_str(), static_cast<char *>(nullptr));
    _exit(127);
  }
  close(pipes[1]);
  ChildOutcome outcome;
  const auto deadline = std::chrono::steady_clock::now() + scaled(std::chrono::seconds(120));
  char buffer[4096];
  for (;;) {
    const auto remaining = std::chrono::duration_cast<std::chrono::milliseconds>(deadline - std::chrono::steady_clock::now());
    pollfd watched{.fd = pipes[0], .events = POLLIN, .revents = 0};
    if (remaining.count() <= 0 || poll(&watched, 1, static_cast<int>(remaining.count())) <= 0) {
      kill(child, SIGKILL);
      break;
    }
    const auto count = read(pipes[0], buffer, sizeof(buffer));
    if (count <= 0) break;
    outcome.output.append(buffer, static_cast<size_t>(count));
  }
  close(pipes[0]);
  int status = 0;
  if (waitpid(child, &status, 0) != child) return outcome;
  if (WIFSIGNALED(status)) outcome.signal = WTERMSIG(status);
  if (WIFEXITED(status)) outcome.exitCode = WEXITSTATUS(status);
  return outcome;
}
#endif

} // namespace gemstone_test
