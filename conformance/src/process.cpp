#include <algorithm>
#include <array>
#include <atomic>
#include <cctype>
#include <cerrno>
#include <chrono>
#include <csignal>
#include <cstdint>
#include <cstdlib>
#include <cstring>
#include <filesystem>
#include <fstream>
#include <functional>
#include <iostream>
#include <map>
#include <mutex>
#include <optional>
#include <sstream>
#include <stdexcept>
#include <string>
#include <string_view>
#include <system_error>
#include <thread>
#include <utility>
#include <vector>

#include <fcntl.h>
#include <poll.h>
#include <unistd.h>

#ifdef __linux__
  #include <linux/prctl.h>
  #include <sys/prctl.h>
#endif

#include <aspartame/all.hpp>

#include <conformance/platform.hpp>
#include <conformance/sync_stream.hpp>

#include "driver.hpp"
#include <fmt/format.h>
#include <sys/poll.h>
#include <sys/types.h>
#include <sys/wait.h>

namespace conformance::driver {
using namespace aspartame;
namespace {

std::mutex spawnMutex;

class LineSink {
  std::ostream *stream;
  std::string prefix, pending;
  std::string *capture;
  std::ostream *log;
  std::function<void(std::string_view)> observe;

  void emit(std::string_view line) {
    if (stream) conformance::SyncStream(*stream) << prefix << line << '\n' << std::flush;
    if (observe) observe(line);
  }

public:
  bool overflow = false;

  LineSink(std::ostream *stream, std::string prefix, std::string *capture, std::ostream *log, std::function<void(std::string_view)> observe)
      : stream(stream), prefix(std::move(prefix)), capture(capture), log(log), observe(std::move(observe)) {}
  void write(const uint8_t *data, size_t size) {
    if (log) {
      log->write(reinterpret_cast<const char *>(data), static_cast<std::streamsize>(size));
      log->flush();
    }
    if (capture) {
      if (capture->size() + size > size_t{128} * 1024 * 1024) overflow = true;
      else if (!overflow) capture->append(reinterpret_cast<const char *>(data), size);
    }
    if (!stream && !observe) return;
    pending.append(reinterpret_cast<const char *>(data), size);
    size_t begin = 0;
    for (auto end = pending.find('\n'); end != std::string::npos; end = pending.find('\n', begin)) {
      emit(std::string_view(pending).substr(begin, end - begin));
      begin = end + 1;
    }
    pending.erase(0, begin);
    if (pending.size() > 16384) finish();
  }
  void finish() {
    if ((stream || observe) && !pending.empty()) {
      emit(pending);
      pending.clear();
    }
  }
};

// The handler only publishes cancellation; each caller owns and reaps its child group.
static_assert(std::atomic<int32_t>::is_always_lock_free);
std::atomic<int32_t> interrupted{0};
std::chrono::steady_clock::time_point runDeadline = std::chrono::steady_clock::time_point::max();
std::mutex interruptionMutex;
size_t interruptionScopes = 0;
struct sigaction oldTerm = {}, oldInt = {};
void forwardSignal(int32_t signal) { interrupted.store(signal); }
thread_local bool processStopped = false;
class ProcessGroup {
  Interruption interruption;
  int32_t leader = 0;

public:
  void started(int32_t pid) {
    leader = pid;
    ::setpgid(pid, pid);
  }
  ~ProcessGroup() {
    if (leader > 0) {
      ::kill(-leader, SIGKILL);
      while (::waitpid(leader, nullptr, 0) < 0 && errno == EINTR) {
      }
    }
  }
};

std::vector<char *> cStrings(std::vector<std::string> &storage) {
  std::vector<char *> result;
  result.reserve(storage.size() + 1);
  for (auto &entry : storage)
    result.push_back(entry.data());
  result.push_back(nullptr);
  return result;
}

// Returns the exit status, -1 on error, or -2 on timeout or cancellation.
int waitForExit(int32_t pid, std::chrono::steady_clock::time_point deadline, bool cancellable = true) {
  for (;;) {
    int status = 0;
    const auto result = ::waitpid(pid, &status, WNOHANG);
    if (result == pid) {
      if (WIFEXITED(status)) return WEXITSTATUS(status);
      if (WIFSIGNALED(status)) return 128 + WTERMSIG(status);
      return 0;
    }
    if (result < 0) {
      if (errno == EINTR) continue;
      return -1;
    }
    if (std::chrono::steady_clock::now() >= deadline || (cancellable && Interruption::stopRequested())) return -2;
    std::this_thread::sleep_for(std::chrono::milliseconds(5));
  }
}

constexpr std::chrono::milliseconds JuliaBacktraceGrace{5000};

#ifdef __linux__
constexpr std::chrono::milliseconds StackToolTimeout{10000};
constexpr std::chrono::milliseconds StackCaptureBudget{30000};
constexpr size_t StackOutputLimit = size_t{64} * 1024;
constexpr size_t StackProcessLimit = 32;
#endif

#ifdef __linux__
std::optional<std::string> findExecutable(std::string_view name) {
  const char *value = std::getenv("PATH");
  if (!value) return std::nullopt;
  const std::string_view path(value);
  for (size_t begin = 0; begin <= path.size();) {
    const auto end = path.find(':', begin);
    const auto directory = path.substr(begin, end == std::string_view::npos ? path.size() - begin : end - begin);
    auto candidate = (directory.empty() ? std::string(".") : std::string(directory)) + "/" + std::string(name);
    if (::access(candidate.c_str(), X_OK) == 0) return candidate;
    if (end == std::string_view::npos) break;
    begin = end + 1;
  }
  return std::nullopt;
}
#endif

std::string_view stackTool() {
#ifdef __linux__
  if (findExecutable("eu-stack")) return "eu-stack";
  if (findExecutable("gdb")) return "gdb";
#endif
  return {};
}

#ifdef __linux__
struct ProcessEntry {
  int32_t pid = 0;
  uint64_t start = 0;
};

struct ProcessSnapshot {
  std::vector<ProcessEntry> entries;
  bool truncated = false;
};

std::string processName(int32_t pid) {
  std::ifstream comm("/proc/" + std::to_string(pid) + "/comm");
  std::string name;
  std::getline(comm, name);
  return name;
}

std::optional<std::pair<uint64_t, int32_t>> processIdentity(int32_t pid) {
  std::ifstream stat("/proc/" + std::to_string(pid) + "/stat");
  std::string line;
  std::getline(stat, line);
  const auto end = line.rfind(')');
  if (end == std::string::npos) return std::nullopt;
  std::istringstream fields(line.substr(end + 1));
  char state = 0;
  int32_t parent = 0;
  int32_t group = 0;
  if (!(fields >> state >> parent >> group)) return std::nullopt;
  std::string ignored;
  for (int field = 6; field <= 21; ++field)
    if (!(fields >> ignored)) return std::nullopt;
  uint64_t start = 0;
  if (!(fields >> start)) return std::nullopt;
  return std::pair{start, group};
}

ProcessSnapshot processGroup(int32_t leader) {
  std::vector<ProcessEntry> found;
  std::error_code error;
  for (const auto &entry : std::filesystem::directory_iterator("/proc", error)) {
    const auto name = entry.path().filename().string();
    if (name.empty() || !std::all_of(name.begin(), name.end(), [](unsigned char character) { return std::isdigit(character); })) continue;
    const auto pid = std::stoi(name);
    const auto identity = processIdentity(pid);
    if (!identity || identity->second != leader) continue;
    found.push_back({.pid = pid, .start = identity->first});
  }
  std::sort(found.begin(), found.end(), [&](const ProcessEntry &left, const ProcessEntry &right) {
    if ((left.pid == leader) != (right.pid == leader)) return left.pid == leader;
    return left.pid < right.pid;
  });
  ProcessSnapshot snapshot;
  snapshot.truncated = found.size() > StackProcessLimit;
  found.resize(std::min(found.size(), StackProcessLimit));
  snapshot.entries = std::move(found);
  return snapshot;
}

bool processAlive(const ProcessEntry &process) {
  const auto identity = processIdentity(process.pid);
  return identity && identity->first == process.start;
}
#endif

#ifdef __linux__
struct ToolOutput {
  std::string text;
  bool truncated = false;
};

ToolOutput runBounded(const std::vector<std::string> &command, std::chrono::milliseconds timeout) {
  ToolOutput result;
  int pipeDescriptors[2];
  if (::pipe(pipeDescriptors) != 0) return result;
  std::vector<std::string> storage(command);
  auto arguments = cStrings(storage);
  const pid_t child = ::fork();
  if (child < 0) {
    ::close(pipeDescriptors[0]);
    ::close(pipeDescriptors[1]);
    return result;
  }
  if (child == 0) {
    ::setpgid(0, 0);
    const int devnull = ::open("/dev/null", O_RDONLY);
    if (devnull >= 0) {
      ::dup2(devnull, 0);
      if (devnull > 2) ::close(devnull);
    }
    ::dup2(pipeDescriptors[1], 1);
    ::dup2(pipeDescriptors[1], 2);
    ::close(pipeDescriptors[0]);
    ::close(pipeDescriptors[1]);
    ::execvp(arguments.front(), arguments.data());
    std::_Exit(127);
  }
  ::close(pipeDescriptors[1]);
  const auto deadline = std::chrono::steady_clock::now() + timeout;
  std::array<char, 4096> buffer{};
  bool killed = false;
  for (;;) {
    const auto now = std::chrono::steady_clock::now();
    if (now >= deadline || Interruption::stopRequested()) {
      killed = true;
      break;
    }
    struct pollfd descriptor = {.fd = pipeDescriptors[0], .events = POLLIN, .revents = 0};
    const auto remaining = std::chrono::duration_cast<std::chrono::milliseconds>(deadline - now).count();
    const auto ready = ::poll(&descriptor, 1, static_cast<int>(std::min<int64_t>(remaining, 100)));
    if (ready < 0) {
      if (errno == EINTR) continue;
      killed = true;
      break;
    }
    if (ready == 0) continue;
    const auto count = ::read(pipeDescriptors[0], buffer.data(), buffer.size());
    if (count > 0) {
      const auto room = StackOutputLimit - result.text.size();
      if (std::cmp_greater(count, room)) result.truncated = true;
      result.text.append(buffer.data(), std::min(static_cast<size_t>(count), room));
    } else if (count == 0 || (errno != EINTR && errno != EAGAIN)) {
      break;
    }
  }
  ::close(pipeDescriptors[0]);
  const auto reap = [&](pid_t process) {
    const auto until = std::chrono::steady_clock::now() + std::chrono::seconds(1);
    while (::waitpid(process, nullptr, WNOHANG) == 0 && std::chrono::steady_clock::now() < until)
      std::this_thread::sleep_for(std::chrono::milliseconds(5));
  };
  if (!killed) {
    const auto until = std::chrono::steady_clock::now() + std::chrono::seconds(2);
    pid_t outcome = 0;
    while ((outcome = ::waitpid(child, nullptr, WNOHANG)) == 0 && std::chrono::steady_clock::now() < until)
      std::this_thread::sleep_for(std::chrono::milliseconds(5));
    if (outcome != 0) return result;
  }
  ::kill(-child, SIGKILL);
  ::kill(child, SIGKILL);
  reap(child);
  return result;
}
#endif

#ifdef __linux__
size_t captureTimeoutStacks(int32_t leader, std::string_view tool, std::ostream *outputLog, const std::string &prefix) {
  const auto write = [&](const std::string &text) {
    if (outputLog) *outputLog << text << std::flush;
    else std::cerr << prefix << text;
  };
  const auto snapshot = processGroup(leader);
  if (!tool.empty()) {
    write(fmt::format("conformance: stack dump of the timed-out process tree ({} processes, {})\n", snapshot.entries.size(), tool));
    if (snapshot.truncated) write(fmt::format("conformance: stack dump truncated at {} processes\n", StackProcessLimit));
  }
  size_t signalled = 0;
  for (const auto &process : snapshot.entries) {
    if (Interruption::stopRequested()) return signalled;
    if (!processAlive(process) || !processName(process.pid).starts_with("julia")) continue;
    write(fmt::format("conformance: sending SIGQUIT to julia process {} for a task backtrace\n", process.pid));
    if (::kill(process.pid, SIGQUIT) == 0) ++signalled;
  }
  auto budget = StackCaptureBudget;
  for (const auto &process : snapshot.entries) {
    if (tool.empty() || Interruption::stopRequested()) break;
    if (budget <= std::chrono::milliseconds::zero()) {
      write("conformance: stack dump time budget exhausted\n");
      break;
    }
    if (!processAlive(process)) continue;
    write(fmt::format("== process {} ({}) ==\n", process.pid, processName(process.pid)));
    const auto timeout = std::min(StackToolTimeout, budget);
    const auto started = std::chrono::steady_clock::now();
    const auto output = runBounded(
        tool == "eu-stack" ? std::vector<std::string>{"eu-stack", "-n", "64", "--pid", std::to_string(process.pid)}
                           : std::vector<std::string>{"gdb", "-batch", "-nx", "-iex", "set debuginfod enabled off", "-p",
                                                      std::to_string(process.pid), "-ex", "thread apply all bt", "-ex", "detach"},
        timeout);
    budget -= std::chrono::duration_cast<std::chrono::milliseconds>(std::chrono::steady_clock::now() - started);
    if (output.truncated)
      write(fmt::format("conformance: stack output truncated at {} bytes for process {}\n", StackOutputLimit, process.pid));
    if (output.text.empty()) write(fmt::format("conformance: no stack from {} for process {}\n", tool, process.pid));
    else write(output.text.ends_with('\n') ? output.text : output.text + '\n');
  }
  return signalled;
}
#else
size_t captureTimeoutStacks(int32_t, std::string_view, std::ostream *, const std::string &) { return 0; }
#endif

} // namespace

Interruption::Interruption(std::optional<std::chrono::steady_clock::time_point> deadline) {
  const std::scoped_lock lock(interruptionMutex);
  if (interruptionScopes++ == 0) {
    interrupted.store(0);
    runDeadline = deadline.value_or(std::chrono::steady_clock::time_point::max());
    struct sigaction action = {};
    action.sa_handler = forwardSignal;
    sigemptyset(&action.sa_mask);
    sigaction(SIGTERM, &action, &oldTerm);
    sigaction(SIGINT, &action, &oldInt);
  }
}
Interruption::~Interruption() {
  const std::scoped_lock lock(interruptionMutex);
  if (--interruptionScopes == 0) {
    sigaction(SIGTERM, &oldTerm, nullptr);
    sigaction(SIGINT, &oldInt, nullptr);
    interrupted.store(0);
    runDeadline = std::chrono::steady_clock::time_point::max();
  }
}
int32_t Interruption::signal() { return interrupted.load(); }
bool Interruption::stopRequested() { return interrupted.load() != 0 || std::chrono::steady_clock::now() >= runDeadline; }
bool Interruption::takeStoppedProcess() { return std::exchange(processStopped, false); }

ProcessResult runProcess(const std::vector<std::string> &command, const std::filesystem::path &directory,
                         const std::map<std::string, std::string> &environment, std::chrono::milliseconds timeout,
                         const std::string &prefix, bool captureOutput, std::ostream *outputLog, const LineWatcher &watcher) {
  if (command.empty() || timeout.count() <= 0 || timeout.count() > INT32_MAX)
    throw std::invalid_argument("invalid process command or timeout");
  const auto working = directory.string();
  auto deadline = std::chrono::steady_clock::now() + timeout;

  std::vector<std::string> argumentStorage(command);
  auto arguments = cStrings(argumentStorage);

  auto environmentStorage =
      environment | map([](const std::string &key, const std::string &value) { return key + "=" + value; }) | to_vector();
  auto environmentPointers = cStrings(environmentStorage);

  std::string output;
  std::string errorOutput;
  const auto observe = [&](std::string_view line) {
    if (const auto remaining = watcher(line)) {
      timeout = *remaining;
      deadline = std::chrono::steady_clock::now() + timeout;
    }
  };
  const auto observer = watcher ? std::function<void(std::string_view)>(observe) : std::function<void(std::string_view)>();
  LineSink stdoutSink(captureOutput || outputLog ? nullptr : &std::cout, prefix, captureOutput ? &output : nullptr, outputLog, observer);
  LineSink stderrSink(captureOutput || outputLog ? nullptr : &std::cerr, prefix, captureOutput ? &errorOutput : nullptr, outputLog,
                      observer);

  const auto completed = [&](int32_t status, bool timedOut = false) {
    if (stdoutSink.overflow || stderrSink.overflow)
      throw std::runtime_error("process output exceeded the 128 MiB capture limit: " + command.front());
    return ProcessResult{.status = status, .output = std::move(output), .error = std::move(errorOutput), .timedOut = timedOut};
  };

  const auto timedOut = [&] {
    const auto message = fmt::format("conformance: process tree timed out after {:g} s: {}\n",
                                     std::chrono::duration<double>(timeout).count(), command.front());
    if (outputLog) *outputLog << message << std::flush;
    else std::cerr << prefix << message;
    return completed(124, true);
  };

  ProcessGroup group;
  const auto stackToolName = stackTool();
  int outputPipe[2];
  int errorPipe[2];
  const auto closePipes = [&] {
    for (const int fd : {outputPipe[0], outputPipe[1], errorPipe[0], errorPipe[1]})
      ::close(fd);
  };
  pid_t pid = -1;
  {
    // Serialise pipe creation through fork so another child cannot retain our writers.
    const std::scoped_lock spawnLock(spawnMutex);
    if (::pipe(outputPipe) != 0) throw std::runtime_error("cannot create output pipes for " + command.front());
    if (::pipe(errorPipe) != 0) {
      ::close(outputPipe[0]);
      ::close(outputPipe[1]);
      throw std::runtime_error("cannot create error pipes for " + command.front());
    }

    for (int const fd : {outputPipe[0], outputPipe[1], errorPipe[0], errorPipe[1]})
      if (::fcntl(fd, F_SETFD, FD_CLOEXEC) < 0) {
        closePipes();
        throw std::runtime_error("cannot protect process pipes for " + command.front());
      }
    pid = ::fork();
    if (pid < 0) {
      closePipes();
      throw std::runtime_error("cannot start " + command.front());
    }
    if (pid == 0) {
      // Join a fresh process group so timeout cleanup reaches every descendant.
      ::setpgid(0, 0);
#ifdef __linux__
      if (!stackToolName.empty()) ::prctl(PR_SET_PTRACER, PR_SET_PTRACER_ANY, 0, 0, 0);
#endif
      const int devnull = ::open("/dev/null", O_RDONLY);
      if (devnull >= 0) {
        ::dup2(devnull, 0);
        if (devnull > 2) ::close(devnull);
      }
      ::dup2(outputPipe[1], 1);
      ::dup2(errorPipe[1], 2);
      closePipes();
      if (::chdir(working.c_str()) != 0) std::_Exit(127);
      conformance::setEnvironment(environmentPointers.data());
      ::execvp(arguments.front(), arguments.data());
      std::_Exit(127);
    }

    ::close(outputPipe[1]);
    ::close(errorPipe[1]);
    group.started(static_cast<int32_t>(pid));
  }

  struct pollfd descriptors[2]{{.fd = outputPipe[0], .events = POLLIN, .revents = 0}, {.fd = errorPipe[0], .events = POLLIN, .revents = 0}};
  bool open[2]{true, true};
  std::array<uint8_t, 4096> buffer{};
  bool expired = false;
  const auto terminate = [&] {
    ::kill(-pid, SIGTERM);
    ::kill(pid, SIGTERM);
    if (waitForExit(pid, std::chrono::steady_clock::now() + std::chrono::seconds(1), false) == -2) {
      ::kill(-pid, SIGKILL);
      ::kill(pid, SIGKILL);
      (void)waitForExit(pid, std::chrono::steady_clock::now() + std::chrono::seconds(2), false);
    }
  };
  const auto closeStreams = [&] {
    for (int stream = 0; stream < 2; ++stream)
      if (open[stream]) {
        open[stream] = false;
        ::close(descriptors[stream].fd);
      }
  };
  const auto consume = [&](int timeoutMilliseconds) {
    struct pollfd active[2];
    int indices[2];
    int count = 0;
    for (int stream = 0; stream < 2; ++stream) {
      if (!open[stream]) continue;
      active[count] = descriptors[stream];
      indices[count] = stream;
      ++count;
    }
    if (count == 0) return;
    const auto ready = ::poll(active, static_cast<nfds_t>(count), timeoutMilliseconds);
    if (ready < 0) {
      if (errno == EINTR) return;
      closeStreams();
      throw std::runtime_error("cannot read " + command.front() + ": " + std::strerror(errno));
    }
    if (ready == 0) return;
    for (int slot = 0; slot < count; ++slot) {
      if ((active[slot].revents & (POLLIN | POLLHUP | POLLERR)) == 0) continue;
      const int stream = indices[slot];
      const auto read = ::read(descriptors[stream].fd, buffer.data(), buffer.size());
      if (read > 0) {
        (stream == 0 ? stdoutSink : stderrSink).write(buffer.data(), static_cast<size_t>(read));
      } else if (read == 0 || (errno != EINTR && errno != EAGAIN)) {
        open[stream] = false;
        ::close(descriptors[stream].fd);
      }
    }
  };
  while (open[0] || open[1]) {
    const auto now = std::chrono::steady_clock::now();
    if (now >= deadline || Interruption::stopRequested()) {
      expired = true;
      break;
    }
    const auto remaining = std::chrono::duration_cast<std::chrono::milliseconds>(deadline - now).count();
    consume(static_cast<int>(std::min<int64_t>(remaining, 100)));
  }
  if (expired && !Interruption::stopRequested() && captureTimeoutStacks(pid, stackToolName, outputLog, prefix) > 0) {
    const auto until = std::chrono::steady_clock::now() + JuliaBacktraceGrace;
    while ((open[0] || open[1]) && !Interruption::stopRequested() && std::chrono::steady_clock::now() < until) {
      const auto remaining = std::chrono::duration_cast<std::chrono::milliseconds>(until - std::chrono::steady_clock::now()).count();
      consume(static_cast<int>(std::min<int64_t>(remaining, 100)));
    }
  }
  stdoutSink.finish();
  stderrSink.finish();
  const auto status = expired ? -2 : waitForExit(pid, deadline);
  if (status != -2) return completed(static_cast<int32_t>(status));
  terminate();
  closeStreams();
  if (!Interruption::stopRequested()) return timedOut();
  processStopped = true;
  const auto signal = Interruption::signal();
  return completed(signal ? 128 + signal : 124);
}

} // namespace conformance::driver
