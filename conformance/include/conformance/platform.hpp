#pragma once

#include <chrono>
#include <cstddef>
#include <cstdint>
#include <filesystem>
#include <map>
#include <memory>
#include <optional>
#include <string>
#include <vector>

#ifndef _WIN32
  #include <unistd.h>

  #ifdef __APPLE__
    #include <crt_externs.h>
  #endif
#endif

namespace conformance {

inline void setEnvironment(char **environment) {
#ifdef _WIN32
  (void)environment;
#else
  #ifdef __APPLE__
  *_NSGetEnviron() = environment;
  #else
  environ = environment;
  #endif
#endif
}

inline std::filesystem::path programFile(const std::filesystem::path &directory, const std::string &name) {
#ifdef _WIN32
  return directory / (name + ".exe");
#else
  return directory / name;
#endif
}

namespace process {

struct ExitStatus {
  int32_t status = -1;
};

class Child {
public:
  enum class Stream : int { Output = 0, Error = 1 };
  struct Ready {
    bool output = false;
    bool error = false;
    bool failed = false;
  };

  Child() = default;
  ~Child();
  Child(const Child &) = delete;
  Child &operator=(const Child &) = delete;
  Child(Child &&other) noexcept;
  Child &operator=(Child &&other) noexcept;

  static Child spawn(const std::vector<std::string> &command, const std::filesystem::path &directory,
                     const std::map<std::string, std::string> &environment, uint64_t memoryLimitBytes, bool traceable, std::string &error);

  [[nodiscard]] bool valid() const;
  [[nodiscard]] int32_t id() const;

  Ready wait(int timeoutMillis);
  ptrdiff_t read(Stream stream, void *data, size_t size);
  void closeStream(Stream stream);

  std::optional<ExitStatus> pollExit();

  void terminate();
  void kill();

private:
  struct State;
  std::unique_ptr<State> state;
};

bool processAlive(int32_t id);

class InterruptionScope {
public:
  explicit InterruptionScope(void (*forward)(int32_t));
  ~InterruptionScope();
  InterruptionScope(const InterruptionScope &) = delete;
  InterruptionScope &operator=(const InterruptionScope &) = delete;

private:
  struct State;
  std::unique_ptr<State> state;
};

} // namespace process
} // namespace conformance
