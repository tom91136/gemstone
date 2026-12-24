#pragma once

#include <charconv>
#include <chrono>
#include <cstdint>
#include <stdexcept>
#include <string>
#include <string_view>

#include <fcntl.h>
#include <poll.h>
#include <signal.h>
#include <unistd.h>

#include <gemstone/test_support.hpp>

#include <sys/wait.h>

namespace gemstone_test {

inline constexpr std::string_view HoldingMarker = "HOLDING ";

class Holder {
  pid_t child = -1;
  int input = -1;
  int output = -1;
  uint64_t used = 0;

public:
  Holder(const std::string &executable, const std::string &testName) {
    int hold[2];
    int report[2];
    if (pipe2(hold, O_CLOEXEC) != 0 || pipe2(report, O_CLOEXEC) != 0) throw std::runtime_error("cannot open pipes");
    child = fork();
    if (child < 0) throw std::runtime_error("cannot fork");
    if (child == 0) {
      dup2(hold[0], STDIN_FILENO);
      dup2(report[1], STDOUT_FILENO);
      execl(executable.c_str(), executable.c_str(), testName.c_str(), static_cast<char *>(nullptr));
      _exit(127);
    }
    close(hold[0]);
    close(report[1]);
    input = hold[1];
    output = report[0];
    std::string printed;
    char buffer[4096];
    const auto deadline = std::chrono::steady_clock::now() + scaled(std::chrono::seconds(60));
    bool holding = false;
    while (!holding) {
      const auto remaining = std::chrono::duration_cast<std::chrono::milliseconds>(deadline - std::chrono::steady_clock::now());
      pollfd watched{.fd = report[0], .events = POLLIN, .revents = 0};
      if (remaining.count() <= 0 || poll(&watched, 1, static_cast<int>(remaining.count())) <= 0) break;
      const auto count = read(output, buffer, sizeof(buffer));
      if (count <= 0) break;
      printed.append(buffer, static_cast<size_t>(count));
      const auto marker = printed.find(HoldingMarker);
      if (marker == std::string::npos || printed.find('\n', marker) == std::string::npos) continue;
      const auto *const first = printed.data() + marker + HoldingMarker.size();
      holding = std::from_chars(first, printed.data() + printed.size(), used).ec == std::errc{};
    }
    if (!holding) {
      kill(child, SIGKILL);
      (void)release();
      throw std::runtime_error("the holder did not report its memory: " + printed);
    }
  }

  Holder(const Holder &) = delete;
  Holder &operator=(const Holder &) = delete;
  ~Holder() { (void)release(); }

  [[nodiscard]] uint32_t pid() const { return static_cast<uint32_t>(child); }
  [[nodiscard]] uint64_t held() const { return used; }

  int release() {
    if (input < 0) return -1;
    close(input);
    input = -1;
    char buffer[4096];
    while (read(output, buffer, sizeof(buffer)) > 0) {
    }
    close(output);
    int status = -1;
    if (waitpid(child, &status, 0) != child) return -1;
    return status;
  }
};

inline void holdUntilReleased(uint64_t used) {
  const std::string report = std::string(HoldingMarker) + std::to_string(used) + "\n";
  if (write(STDOUT_FILENO, report.data(), report.size()) != static_cast<ssize_t>(report.size())) return;
  char byte = 0;
  while (read(STDIN_FILENO, &byte, 1) > 0) {
  }
}

} // namespace gemstone_test
