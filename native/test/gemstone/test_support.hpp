#pragma once

#include <algorithm>
#include <chrono>
#include <cmath>
#include <cstdio>
#include <cstdlib>
#include <exception>
#include <filesystem>
#include <fstream>
#include <iterator>
#include <limits>
#include <memory>
#include <mutex>
#include <optional>
#include <stdexcept>
#include <string>
#include <thread>
#include <utility>
#include <vector>

#include <fcntl.h>
#ifndef _WIN32
  #include <unistd.h>
#endif

#include <dirent.h>
#include <stddef.h>

#ifdef __linux__
  #include <sched.h>
#elifdef _WIN32
  #include <bit>

  #include <gemstone/windows.hpp>
#endif

#include <gemstone/environment.hpp>
#include <gemstone/platform.hpp>

#include <environment_keys.hpp>

namespace gemstone_test {

// Process-wide overrides belong on the test thread, outside concurrent work.
class Environment {
  std::string name;
  std::optional<std::string> previous;

  static bool assign(const char *name, const char *value) {
    std::scoped_lock const guard(gemstone::environment::detail::environmentLock);
    return value ? gemstone::platform::setEnvironment(name, value) : gemstone::platform::unsetEnvironment(name);
  }

public:
  Environment(const char *name, const char *value) : name(name) {
    previous = gemstone::environment::text(name);
    if (!assign(name, value)) throw std::runtime_error("cannot configure test environment: " + this->name);
  }
  Environment(const Environment &) = delete;
  Environment &operator=(const Environment &) = delete;
  ~Environment() {
    if (!assign(name.c_str(), previous ? previous->c_str() : nullptr)) std::terminate();
  }
};

/** CPUs this process may run on, honouring affinity where the platform has it. */
inline unsigned availableThreadCount() {
#ifdef __linux__
  if (cpu_set_t set; sched_getaffinity(0, sizeof(set), &set) == 0) return static_cast<unsigned>(std::max(1, CPU_COUNT(&set)));
#elifdef _WIN32
  // Both masks are zero once a process spans processor groups.
  if (DWORD_PTR process = 0, system = 0; GetProcessAffinityMask(GetCurrentProcess(), &process, &system) && process != 0)
    return static_cast<unsigned>(std::popcount(process));
#endif
  return std::max(1U, std::thread::hardware_concurrency());
}

inline uint64_t positiveSetting(const char *name, uint64_t fallback) {
  const auto raw = gemstone::environment::value(name);
  if (!raw) return fallback;
  const auto parsed = gemstone::environment::positiveInteger(*raw);
  if (!parsed || *parsed > std::numeric_limits<uint32_t>::max())
    throw std::invalid_argument(gemstone::environment::rejected(name, *raw, "a positive integer"));
  return *parsed;
}

/** Deadlines suit a 32-thread host; fewer threads stretch them up to fourfold, and the scale multiplies the result. */
inline double timeoutFactor() {
  const auto threads = positiveSetting(gemstone::environment::ThreadCount, availableThreadCount());
  const auto raw = gemstone::environment::value(gemstone::environment::TimeoutScale);
  const auto thousandths =
      raw ? gemstone::environment::positiveThousandths(*raw) : std::optional<uint64_t>(gemstone::environment::TimeoutScaleDefault * 1000);
  if (!thousandths)
    throw std::invalid_argument(gemstone::environment::rejected(gemstone::environment::TimeoutScale, raw.value_or(""),
                                                                gemstone::environment::PositiveThousandthsExpected));
  return static_cast<double>(*thousandths) / 1000.0 * std::clamp(32.0 / static_cast<double>(threads), 1.0, 4.0);
}

/** Only for waits expected to succeed; a window that must elapse keeps its length. */
template <typename Rep, typename Period> std::chrono::milliseconds scaled(std::chrono::duration<Rep, Period> timeout) {
  static const auto factor = timeoutFactor();
  return std::chrono::milliseconds(std::llround(std::chrono::duration<double, std::milli>(timeout).count() * factor));
}

template <typename Predicate, typename Rep, typename Period>
[[nodiscard]] bool waitUntil(Predicate predicate, std::chrono::duration<Rep, Period> timeout) {
  const auto deadline = std::chrono::steady_clock::now() + scaled(timeout);
  while (!predicate()) {
    if (std::chrono::steady_clock::now() >= deadline) return false;
    std::this_thread::yield();
  }
  return true;
}

/** Waits until the predicate holds, for a caller whose harness supplies the time limit. */
template <typename Predicate> void waitUntil(Predicate predicate) {
  while (!predicate())
    std::this_thread::sleep_for(std::chrono::milliseconds(1));
}

inline size_t processThreadCount() { return gemstone::platform::threadCount(); }

inline std::filesystem::path dataPath(const std::filesystem::path &built) {
  const auto beside = std::filesystem::path(gemstone::platform::executablePath()).parent_path() / built.filename();
  return std::filesystem::exists(beside) ? beside : built;
}

inline gemstone::platform::ProcessResult runChildProcess(std::vector<std::string> arguments) {
  const std::filesystem::path self(gemstone::platform::executablePath());
  std::vector<std::string> command{(self.parent_path() / ("gemstone_rpc_child" + self.extension().string())).string()};
  command.insert(command.end(), std::make_move_iterator(arguments.begin()), std::make_move_iterator(arguments.end()));
  return gemstone::platform::runProcess(std::move(command));
}

class StandardOutputCapture {
public:
  explicit StandardOutputCapture(int descriptor = 1, FILE *stream = stdout)
      : descriptor(descriptor),
        stream(stream),
        path(std::filesystem::temp_directory_path() /
             ("gemstone-output-" + std::to_string(gemstone::platform::processId()) + "-" + std::to_string(descriptor) + ".txt")),
        saved(duplicate(descriptor)) {
    std::fflush(stream);
    const int capture = openFile(path.string().c_str());
    if (capture < 0) throw std::runtime_error("cannot open a capture file");
    replace(capture, descriptor);
    closeFile(capture);
  }

  StandardOutputCapture(const StandardOutputCapture &) = delete;
  StandardOutputCapture &operator=(const StandardOutputCapture &) = delete;

  ~StandardOutputCapture() {
    try {
      restore();
    } catch (...) {
      std::terminate();
    }
  }

  std::string restore() {
    if (saved < 0) return {};
    std::fflush(stream);
    replace(saved, descriptor);
    closeFile(saved);
    saved = -1;
    std::ifstream file(path, std::ios::binary);
    const std::string text((std::istreambuf_iterator<char>(file)), std::istreambuf_iterator<char>());
    std::error_code error;
    std::filesystem::remove(path, error);
    return text;
  }

private:
  static int duplicate(int descriptor) {
#ifdef _WIN32
    return _dup(descriptor);
#else
    return ::dup(descriptor);
#endif
  }
  static int openFile(const char *name) {
#ifdef _WIN32
    return _open(name, _O_CREAT | _O_TRUNC | _O_WRONLY, _S_IREAD | _S_IWRITE);
#else
    return ::open(name, O_CREAT | O_TRUNC | O_WRONLY, 0600);
#endif
  }
  static void replace(int from, int to) {
#ifdef _WIN32
    if (_dup2(from, to) < 0) throw std::runtime_error("cannot redirect a standard stream");
#else
    if (::dup2(from, to) < 0) throw std::runtime_error("cannot redirect a standard stream");
#endif
  }
  static void closeFile(int descriptor) {
#ifdef _WIN32
    _close(descriptor);
#else
    ::close(descriptor);
#endif
  }

  int descriptor;
  FILE *stream;
  std::filesystem::path path;
  int saved = -1;
};

class StandardErrorCapture : public StandardOutputCapture {
public:
  StandardErrorCapture() : StandardOutputCapture(2, stderr) {}
};

} // namespace gemstone_test
