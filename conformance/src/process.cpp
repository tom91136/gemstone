#include <algorithm>
#include <array>
#include <atomic>
#include <cctype>
#include <cerrno>
#include <chrono>
#include <cstdint>
#include <cstdlib>
#include <cstring>
#include <filesystem>
#include <fstream>
#include <functional>
#include <iostream>
#include <map>
#include <memory>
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

#ifndef _WIN32
  #include <fcntl.h>
  #include <poll.h>
  #include <unistd.h>
#endif

#include <aspartame/all.hpp>

#include <conformance/platform.hpp>
#include <conformance/sync_stream.hpp>

#include "driver.hpp"
#include "process_support.hpp"
#include <fmt/format.h>
#ifndef _WIN32
  #include <sys/poll.h>
  #include <sys/types.h>
  #include <sys/wait.h>
#endif

namespace conformance::driver {
using namespace aspartame;
namespace {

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
std::unique_ptr<process::InterruptionScope> interruptionScope;
void forwardSignal(int32_t signal) { interrupted.store(signal); }
thread_local bool processStopped = false;

#ifdef __linux__
using conformance::process::cStrings;
#endif

std::optional<process::ExitStatus> waitForExit(process::Child &child, std::chrono::steady_clock::time_point deadline,
                                               bool cancellable = true) {
  for (;;) {
    if (const auto status = child.pollExit()) return status;
    if (std::chrono::steady_clock::now() >= deadline || (cancellable && Interruption::stopRequested())) return std::nullopt;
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

struct ProcessStat {
  uint64_t start = 0;
  int32_t parent = 0, group = 0;
};

std::optional<ProcessStat> processStat(int32_t pid) {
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
  return ProcessStat{.start = start, .parent = parent, .group = group};
}

std::vector<int32_t> processes() {
  std::vector<int32_t> found;
  std::error_code error;
  for (const auto &entry : std::filesystem::directory_iterator("/proc", error)) {
    const auto name = entry.path().filename().string();
    if (name.empty() || !std::all_of(name.begin(), name.end(), [](unsigned char character) { return std::isdigit(character); })) continue;
    found.push_back(std::stoi(name));
  }
  return found;
}

ProcessSnapshot processGroup(int32_t leader) {
  std::vector<ProcessEntry> found;
  for (const auto pid : processes())
    if (const auto stat = processStat(pid); stat && stat->group == leader) found.push_back({.pid = pid, .start = stat->start});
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
  const auto stat = processStat(process.pid);
  return stat && stat->start == process.start;
}

struct MemoryKilobytes {
  uint64_t resident = 0, swapped = 0;
};

MemoryKilobytes processMemory(int32_t pid) {
  std::ifstream status("/proc/" + std::to_string(pid) + "/status");
  MemoryKilobytes result;
  for (std::string line; std::getline(status, line);) {
    std::istringstream fields(line);
    std::string key;
    uint64_t kilobytes = 0;
    if (!(fields >> key >> kilobytes)) continue;
    if (key == "RssAnon:" || key == "RssShmem:") result.resident += kilobytes;
    else if (key == "VmSwap:") result.swapped += kilobytes;
  }
  return result;
}

MemoryKilobytes processTreeMemory(int32_t root) {
  std::map<int32_t, ProcessStat> stats;
  for (const auto pid : processes())
    if (const auto stat = processStat(pid)) stats.emplace(pid, *stat);
  MemoryKilobytes total;
  for (const auto &[pid, stat] : stats) {
    auto current = stats.find(pid);
    for (size_t depth = 0; depth < stats.size() && current != stats.end(); ++depth) {
      if (current->first == root || current->second.group == root) {
        const auto memory = processMemory(pid);
        total.resident += memory.resident;
        total.swapped += memory.swapped;
        break;
      }
      current = stats.find(current->second.parent);
    }
  }
  return total;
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

std::optional<MemoryUse> memoryUse() {
#ifdef __linux__
  if (const auto available = availableMemoryMegabytes("/proc", "/sys/fs/cgroup"))
    return MemoryUse{.availableMegabytes = *available, .heldMegabytes = processTreeMemory(::getpid()).resident >> 10};
#endif
  return std::nullopt;
}

static std::optional<uint64_t> readNumber(const std::filesystem::path &file) {
  std::ifstream input(file);
  uint64_t value = 0;
  if (!(input >> value)) return std::nullopt;
  return value;
}

static std::optional<uint64_t> field(const std::filesystem::path &file, std::string_view name) {
  std::ifstream input(file);
  std::string key;
  uint64_t value = 0;
  for (std::string line; std::getline(input, line);) {
    std::istringstream fields(line);
    if (fields >> key >> value && key == name) return value;
  }
  return std::nullopt;
}

std::optional<uint64_t> availableMemoryMegabytes(const std::filesystem::path &proc, const std::filesystem::path &cgroups) {
  const auto machine = field(proc / "meminfo", "MemAvailable:");
  if (!machine) return std::nullopt;
  uint64_t available = *machine >> 10;
  std::ifstream membership(proc / "self" / "cgroup");
  for (std::string line; std::getline(membership, line);) {
    if (!line.starts_with("0::")) continue;
    for (auto group = std::filesystem::path(line.substr(3)).relative_path();; group = group.parent_path()) {
      const auto directory = cgroups / group;
      const auto limit = readNumber(directory / "memory.max");
      const auto current = readNumber(directory / "memory.current");
      if (limit && current) {
        const auto used = *current - std::min(*current, field(directory / "memory.stat", "inactive_file").value_or(0));
        available = std::min(available, (*limit - std::min(*limit, used)) >> 20);
      }
      if (group.empty()) break;
    }
  }
  return available;
}

Interruption::Interruption(std::optional<std::chrono::steady_clock::time_point> deadline) {
  const std::scoped_lock lock(interruptionMutex);
  if (interruptionScopes++ == 0) {
    interrupted.store(0);
    runDeadline = deadline.value_or(std::chrono::steady_clock::time_point::max());
    interruptionScope = std::make_unique<process::InterruptionScope>(forwardSignal);
  }
}
Interruption::~Interruption() {
  const std::scoped_lock lock(interruptionMutex);
  if (--interruptionScopes == 0) {
    interruptionScope.reset();
    interrupted.store(0);
    runDeadline = std::chrono::steady_clock::time_point::max();
  }
}
int32_t Interruption::signal() { return interrupted.load(); }
bool Interruption::stopRequested() { return interrupted.load() != 0 || std::chrono::steady_clock::now() >= runDeadline; }
bool Interruption::takeStoppedProcess() { return std::exchange(processStopped, false); }

ProcessResult runProcess(const std::vector<std::string> &command, const std::filesystem::path &directory,
                         const std::map<std::string, std::string> &environment, std::chrono::milliseconds timeout,
                         const std::string &prefix, bool captureOutput, std::ostream *outputLog, const LineWatcher &watcher,
                         CaseMemory *memory) {
  if (command.empty() || timeout.count() <= 0 || timeout.count() > INT32_MAX)
    throw std::invalid_argument("invalid process command or timeout");
  const Interruption interruption;
  auto deadline = std::chrono::steady_clock::now() + timeout;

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
    return ProcessResult{.status = status,
                         .output = std::move(output),
                         .error = std::move(errorOutput),
                         .timedOut = timedOut,
                         .peakMemoryKilobytes = memory ? memory->overallMegabytes() << 10 : 0};
  };

  const auto timedOut = [&] {
    const auto message = fmt::format("conformance: process tree timed out after {:g} s: {}\n",
                                     std::chrono::duration<double>(timeout).count(), command.front());
    if (outputLog) *outputLog << message << std::flush;
    else std::cerr << prefix << message;
    return completed(124, true);
  };

  const auto stackToolName = stackTool();
  std::string startError;
  auto child = process::Child::spawn(command, directory, environment, 0, !stackToolName.empty(), startError);
  if (!child.valid()) throw std::runtime_error("cannot start " + command.front() + (startError.empty() ? "" : ": " + startError));

  bool open[2]{true, true};
  std::array<uint8_t, 4096> buffer{};
  bool expired = false;
  const auto streamOf = [](int stream) { return stream == 0 ? process::Child::Stream::Output : process::Child::Stream::Error; };
  const auto closeStreams = [&] {
    for (int stream = 0; stream < 2; ++stream)
      if (open[stream]) {
        open[stream] = false;
        child.closeStream(streamOf(stream));
      }
  };
  const auto consume = [&](int timeoutMilliseconds) {
    const auto ready = child.wait(timeoutMilliseconds);
    if (ready.failed) {
      closeStreams();
      throw std::runtime_error("cannot read " + command.front());
    }
    for (int stream = 0; stream < 2; ++stream) {
      if (!open[stream] || !(stream == 0 ? ready.output : ready.error)) continue;
      const auto read = child.read(streamOf(stream), buffer.data(), buffer.size());
      if (read > 0) {
        (stream == 0 ? stdoutSink : stderrSink).write(buffer.data(), static_cast<size_t>(read));
      } else if (read == 0) {
        open[stream] = false;
        child.closeStream(streamOf(stream));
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
#ifdef __linux__
    if (memory) {
      const auto used = processTreeMemory(child.id());
      memory->sample((used.resident + used.swapped) << 10);
    }
#endif
  }
  if (expired && !Interruption::stopRequested() && captureTimeoutStacks(child.id(), stackToolName, outputLog, prefix) > 0) {
    const auto until = std::chrono::steady_clock::now() + JuliaBacktraceGrace;
    while ((open[0] || open[1]) && !Interruption::stopRequested() && std::chrono::steady_clock::now() < until) {
      const auto remaining = std::chrono::duration_cast<std::chrono::milliseconds>(until - std::chrono::steady_clock::now()).count();
      consume(static_cast<int>(std::min<int64_t>(remaining, 100)));
#ifdef __linux__
      if (memory) {
        const auto used = processTreeMemory(child.id());
        memory->sample((used.resident + used.swapped) << 10);
      }
#endif
    }
  }
  stdoutSink.finish();
  stderrSink.finish();
  const auto status = expired ? std::nullopt : waitForExit(child, deadline);
  if (status) return completed(status->status);
  child.terminate();
  if (!waitForExit(child, std::chrono::steady_clock::now() + std::chrono::seconds(1), false)) {
    child.kill();
    (void)waitForExit(child, std::chrono::steady_clock::now() + std::chrono::seconds(2), false);
  }
  closeStreams();
  if (!Interruption::stopRequested()) return timedOut();
  processStopped = true;
  const auto signal = Interruption::signal();
  return completed(signal ? 128 + signal : 124);
}

} // namespace conformance::driver
