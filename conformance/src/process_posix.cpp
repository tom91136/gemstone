#include <array>
#include <cerrno>
#include <csignal>
#include <cstddef>
#include <cstdint>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <filesystem>
#include <map>
#include <memory>
#include <mutex>
#include <optional>
#include <string>
#include <string_view>
#include <vector>

#include <fcntl.h>
#include <poll.h>
#include <unistd.h>

#include <aspartame/all.hpp>

#include "conformance/platform.hpp"

#include <sys/poll.h>
#include <sys/resource.h>
#include <sys/wait.h>

#ifdef __linux__
  #include <linux/prctl.h>
  #include <sys/prctl.h>
#endif

namespace conformance::process {
namespace {
std::mutex spawnMutex;

struct Pipe {
  std::array<int, 2> descriptors{-1, -1};
};

bool createPipe(Pipe &pipe) {
  if (::pipe(pipe.descriptors.data()) != 0) return false;
  if (!aspartame::forall(pipe.descriptors, [](int descriptor) { return ::fcntl(descriptor, F_SETFD, FD_CLOEXEC) >= 0; })) {
    ::close(pipe.descriptors[0]);
    ::close(pipe.descriptors[1]);
    return false;
  }
  return true;
}

void closePipe(Pipe &pipe) {
  for (int &descriptor : pipe.descriptors)
    if (descriptor >= 0) {
      ::close(descriptor);
      descriptor = -1;
    }
}

std::vector<char *> cStrings(std::vector<std::string> &storage) {
  std::vector<char *> result;
  result.reserve(storage.size() + 1);
  for (auto &entry : storage)
    result.push_back(entry.data());
  result.push_back(nullptr);
  return result;
}

std::optional<ExitStatus> decode(int status) {
  if (WIFEXITED(status)) return ExitStatus{.status = WEXITSTATUS(status)};
  if (WIFSIGNALED(status)) return ExitStatus{.status = 128 + WTERMSIG(status)};
  return std::nullopt;
}
} // namespace

struct Child::State {
  int32_t leader = 0;
  int streams[2] = {-1, -1};
  std::optional<ExitStatus> exit;
};

Child::~Child() {
  if (!state) return;
  if (state->leader > 0) {
    ::kill(-state->leader, SIGKILL);
    ::kill(state->leader, SIGKILL);
    while (::waitpid(state->leader, nullptr, 0) < 0 && errno == EINTR) {
    }
    state->leader = 0;
  }
  for (int &descriptor : state->streams)
    if (descriptor >= 0) {
      ::close(descriptor);
      descriptor = -1;
    }
}

Child::Child(Child &&other) noexcept = default;
Child &Child::operator=(Child &&other) noexcept = default;

Child Child::spawn(const std::vector<std::string> &command, const std::filesystem::path &directory,
                   const std::map<std::string, std::string> &environment, uint64_t memoryLimitBytes, [[maybe_unused]] bool traceable,
                   std::string &error) {
  Child child;
  if (command.empty()) {
    error = "empty command";
    return child;
  }
  child.state = std::make_unique<State>();
  auto &state = *child.state;

  std::vector<std::string> argumentStorage(command);
  auto arguments = cStrings(argumentStorage);
  std::vector<std::string> environmentStorage;
  environmentStorage.reserve(environment.size());
  for (const auto &[key, value] : environment) {
    environmentStorage.push_back(key);
    environmentStorage.back() += '=';
    environmentStorage.back() += value;
  }
  auto environmentPointers = cStrings(environmentStorage);
  const auto working = directory.string();

  Pipe output;
  Pipe outputError;
  {
    // Serialise pipe creation through fork so another child cannot retain our writers.
    const std::scoped_lock lock(spawnMutex);
    if (!createPipe(output)) {
      error = std::strerror(errno);
      return Child{};
    }
    if (!createPipe(outputError)) {
      error = std::strerror(errno);
      closePipe(output);
      return Child{};
    }
    const pid_t pid = ::fork();
    if (pid < 0) {
      error = std::strerror(errno);
      closePipe(output);
      closePipe(outputError);
      return Child{};
    }
    if (pid == 0) {
      // Join a fresh process group so timeout cleanup reaches every descendant.
      ::setpgid(0, 0);
#ifdef __linux__
      if (traceable) ::prctl(PR_SET_PTRACER, PR_SET_PTRACER_ANY, 0, 0, 0);
#endif
      if (memoryLimitBytes != 0) {
        const rlimit limit{.rlim_cur = static_cast<rlim_t>(memoryLimitBytes), .rlim_max = static_cast<rlim_t>(memoryLimitBytes)};
        (void)::setrlimit(RLIMIT_AS, &limit);
      }
      const int devnull = ::open("/dev/null", O_RDONLY);
      if (devnull >= 0) {
        ::dup2(devnull, 0);
        if (devnull > 2) ::close(devnull);
      }
      ::dup2(output.descriptors[1], 1);
      ::dup2(outputError.descriptors[1], 2);
      closePipe(output);
      closePipe(outputError);
      if (::chdir(working.c_str()) != 0) std::_Exit(127);
      conformance::setEnvironment(environmentPointers.data());
      ::execvp(arguments.front(), arguments.data());
      std::_Exit(127);
    }
    ::close(output.descriptors[1]);
    output.descriptors[1] = -1;
    ::close(outputError.descriptors[1]);
    outputError.descriptors[1] = -1;
    state.leader = static_cast<int32_t>(pid);
    state.streams[0] = output.descriptors[0];
    state.streams[1] = outputError.descriptors[0];
    output.descriptors[0] = -1;
    outputError.descriptors[0] = -1;
  }
  return child;
}

bool Child::valid() const { return state != nullptr; }

int32_t Child::id() const { return state ? state->leader : 0; }

Child::Ready Child::wait(int timeoutMillis) {
  Ready ready;
  if (!state) return ready;
  struct pollfd descriptors[2] = {};
  int count = 0;
  int indices[2] = {};
  for (int stream = 0; stream < 2; ++stream)
    if (state->streams[stream] >= 0) {
      descriptors[count] = {.fd = state->streams[stream], .events = POLLIN, .revents = 0};
      indices[count] = stream;
      ++count;
    }
  if (count == 0) return ready;
  const auto result = ::poll(descriptors, static_cast<nfds_t>(count), timeoutMillis);
  if (result < 0) {
    if (errno != EINTR) ready.failed = true;
    return ready;
  }
  for (int slot = 0; slot < count; ++slot) {
    if ((descriptors[slot].revents & (POLLIN | POLLHUP | POLLERR)) == 0) continue;
    (indices[slot] == 0 ? ready.output : ready.error) = true;
  }
  return ready;
}

ptrdiff_t Child::read(Stream stream, void *data, size_t size) {
  if (!state) return 0;
  const int descriptor = state->streams[static_cast<int>(stream)];
  if (descriptor < 0) return 0;
  const auto count = ::read(descriptor, data, size);
  if (count >= 0) return count;
  if (errno == EINTR || errno == EAGAIN) return -1;
  return 0;
}

void Child::closeStream(Stream stream) {
  if (!state) return;
  int &descriptor = state->streams[static_cast<int>(stream)];
  if (descriptor >= 0) {
    ::close(descriptor);
    descriptor = -1;
  }
}

std::optional<ExitStatus> Child::pollExit() {
  if (!state) return std::nullopt;
  if (state->exit) return state->exit;
  if (state->leader <= 0) return std::nullopt;
  int status = 0;
  const auto result = ::waitpid(state->leader, &status, WNOHANG);
  if (result != state->leader) return std::nullopt;
  state->exit = decode(status);
  return state->exit;
}

void Child::terminate() {
  if (!state || state->leader <= 0) return;
  ::kill(-state->leader, SIGTERM);
  ::kill(state->leader, SIGTERM);
}

void Child::kill() {
  if (!state || state->leader <= 0) return;
  ::kill(-state->leader, SIGKILL);
  ::kill(state->leader, SIGKILL);
}

bool processAlive(int32_t id) {
  if (id <= 0) return false;
  if (::kill(id, 0) != 0) return false;
#ifdef __linux__
  std::FILE *stat = std::fopen(("/proc/" + std::to_string(id) + "/stat").c_str(), "r");
  if (!stat) return true;
  char buffer[512] = {};
  const auto count = std::fread(buffer, 1, sizeof(buffer) - 1, stat);
  std::fclose(stat);
  const std::string_view text(buffer, count);
  const auto end = text.rfind(')');
  if (end == std::string_view::npos || end + 2 >= text.size()) return true;
  return text[end + 2] != 'Z';
#else
  return true;
#endif
}

struct InterruptionScope::State {
  struct sigaction term = {}, interrupt = {};
  void (*previous)(int32_t) = nullptr;
};

namespace {
void (*forwardHandler)(int32_t) = nullptr;

void forwardSignal(int signal) {
  if (forwardHandler) forwardHandler(signal);
}
} // namespace

InterruptionScope::InterruptionScope(void (*forward)(int32_t)) : state(std::make_unique<State>()) {
  state->previous = forwardHandler;
  forwardHandler = forward;
  struct sigaction action = {};
  action.sa_handler = forwardSignal;
  sigemptyset(&action.sa_mask);
  sigaction(SIGTERM, &action, &state->term);
  sigaction(SIGINT, &action, &state->interrupt);
}

InterruptionScope::~InterruptionScope() {
  if (!state) return;
  sigaction(SIGTERM, &state->term, nullptr);
  sigaction(SIGINT, &state->interrupt, nullptr);
  forwardHandler = state->previous;
}

} // namespace conformance::process
