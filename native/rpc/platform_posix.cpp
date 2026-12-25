#include <algorithm>
#include <array>
#include <bit>
#include <cctype>
#include <cerrno>
#include <chrono>
#include <csignal>
#include <cstddef>
#include <cstdint>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <optional>
#include <string>
#include <string_view>
#include <vector>

#include <dlfcn.h>
#include <fcntl.h>
#include <netdb.h>
#include <poll.h>
#include <pthread.h>
#include <unistd.h>

#include "gemstone/platform.hpp"

#include "protection.hpp"
#include <netinet/in.h>
#include <netinet/tcp.h>
#include <sys/mman.h>
#include <sys/poll.h>
#include <sys/resource.h>
#include <sys/socket.h>
#include <sys/stat.h>
#include <sys/un.h>
#include <sys/wait.h>

#ifdef __linux__
  #include <asm-generic/socket.h>
#endif

namespace gemstone::platform {
namespace {

int nativeDescriptor(Socket socket) { return static_cast<int>(socket); }

constexpr size_t SocketPathLimit = 100;

std::string socketDirectory() {
  const char *user = std::getenv("USER");
  if (!user) user = std::getenv("USERNAME");
  std::string owner = user ? user : "user";
  for (char &character : owner) {
    const auto byte = static_cast<unsigned char>(character);
    if (std::isalnum(byte) == 0 && byte != '-' && byte != '.' && byte != '_') character = '_';
  }
  if (owner.size() > 32) owner.resize(32);
  std::string root = "/tmp/gemstone-" + owner;
  if (::mkdir(root.c_str(), 0700) != 0 && errno != EEXIST) return {};
  struct stat info{};
  if (::lstat(root.c_str(), &info) != 0 || !S_ISDIR(info.st_mode) || info.st_uid != ::getuid()) return {};
  if ((info.st_mode & 077) != 0) (void)::chmod(root.c_str(), 0700);
  return root;
}

int nativeFamily(SocketFamily family) {
  switch (family) {
    case SocketFamily::Unix: return AF_UNIX;
    case SocketFamily::Internet6: return AF_INET6;
    case SocketFamily::Internet: return AF_INET;
  }
  return AF_INET;
}

SocketFamily familyOf(const sockaddr *address) {
  switch (address->sa_family) {
    case AF_INET6: return SocketFamily::Internet6;
    case AF_INET: return SocketFamily::Internet;
    default: return SocketFamily::Unix;
  }
}

void copyAddress(SocketAddress &out, const sockaddr *address, socklen_t size) {
  out.family = familyOf(address);
  out.size = std::min<size_t>(size, out.bytes.size());
  std::memcpy(out.bytes.data(), address, out.size);
  if (out.family != SocketFamily::Unix && out.size >= 4) {
    uint16_t network = 0;
    std::memcpy(&network, out.bytes.data() + 2, sizeof(network));
    out.port = ntohs(network);
  }
}

} // namespace

size_t pageSize() {
  static const auto page = static_cast<size_t>(sysconf(_SC_PAGESIZE));
  return page;
}

size_t allocationGranularity() { return pageSize(); }

uintptr_t reserveAny(size_t size) {
  void *const found = mmap(nullptr, size, PROT_NONE, MAP_PRIVATE | MAP_ANONYMOUS, -1, 0);
  return found == MAP_FAILED ? 0 : reinterpret_cast<uintptr_t>(found);
}

bool addressInLoadedImage(uintptr_t address) {
  Dl_info info{};
  return address != 0 && dladdr(reinterpret_cast<const void *>(address), &info) != 0;
}

SharedMemory createSharedMemory(std::string_view name, size_t size) {
#ifdef __linux__
  const int descriptor = memfd_create(std::string(name).c_str(), MFD_CLOEXEC);
#else
  (void)name;
  static unsigned counter = 0;
  char unique[32];
  std::snprintf(unique, sizeof(unique), "/gs-%d-%u", static_cast<int>(getpid()), counter++);
  const int descriptor = shm_open(unique, O_CREAT | O_EXCL | O_RDWR, 0600);
  if (descriptor >= 0) (void)shm_unlink(unique);
#endif
  if (descriptor < 0) return InvalidSharedMemory;
  if (ftruncate(descriptor, static_cast<int64_t>(size)) != 0) {
    (void)::close(descriptor);
    return InvalidSharedMemory;
  }
  return descriptor;
}

SharedMemory createNamedSharedMemory(std::string_view name, size_t size) {
  const auto path = "/" + std::string(name);
  const int descriptor = shm_open(path.c_str(), O_CREAT | O_EXCL | O_RDWR, 0600);
  if (descriptor < 0) return InvalidSharedMemory;
  if (ftruncate(descriptor, static_cast<int64_t>(size)) != 0) {
    (void)::close(descriptor);
    (void)shm_unlink(path.c_str());
    return InvalidSharedMemory;
  }
  return descriptor;
}

SharedMemory openNamedSharedMemory(std::string_view name) {
  const int descriptor = shm_open(("/" + std::string(name)).c_str(), O_RDWR, 0);
  return descriptor < 0 ? InvalidSharedMemory : descriptor;
}

void removeNamedSharedMemory(std::string_view name) { (void)shm_unlink(("/" + std::string(name)).c_str()); }

bool mapSharedMemory(SharedMemory memory, uintptr_t address, size_t size, size_t offset, Protection protection) {
  if (memory == InvalidSharedMemory) return false;
  void *const mapped = mmap(reinterpret_cast<void *>(address), size, nativeProtection(protection), MAP_SHARED | MAP_FIXED,
                            static_cast<int>(memory), static_cast<int64_t>(offset));
  return mapped != MAP_FAILED && reinterpret_cast<uintptr_t>(mapped) == address;
}

void closeSharedMemory(SharedMemory memory) {
  if (memory != InvalidSharedMemory) (void)::close(static_cast<int>(memory));
}

bool shareableSharedMemory() {
#ifdef __linux__
  return true;
#else
  return false;
#endif
}

SharedMemory duplicateSharedMemory(SharedMemory memory) {
  const int duplicate = fcntl(static_cast<int>(memory), F_DUPFD_CLOEXEC, 0);
  return duplicate < 0 ? InvalidSharedMemory : duplicate;
}

std::optional<size_t> sharedMemorySize(SharedMemory memory) {
  struct stat status{};
  if (fstat(static_cast<int>(memory), &status) != 0 || !S_ISREG(status.st_mode)) return std::nullopt;
  return static_cast<size_t>(status.st_size);
}

std::string addressSpaceLimit() {
  rlimit limit{};
  if (getrlimit(RLIMIT_AS, &limit) != 0 || limit.rlim_cur == RLIM_INFINITY) return "RLIMIT_AS is unlimited";
  return "RLIMIT_AS is " + std::to_string(limit.rlim_cur) + " bytes";
}

uint32_t processId() { return static_cast<uint32_t>(getpid()); }
uint32_t currentThreadId() { return static_cast<uint32_t>(std::bit_cast<uintptr_t>(pthread_self())); }

void initialiseSockets() {}

Socket createStreamSocket(SocketFamily family) {
  const int native = nativeFamily(family);
#ifdef __APPLE__
  const Socket created = ::socket(native, SOCK_STREAM, 0);
  if (created < 0) return InvalidSocket;
  (void)fcntl(nativeDescriptor(created), F_SETFD, FD_CLOEXEC);
  const int flags = fcntl(nativeDescriptor(created), F_GETFL, 0);
  if (flags >= 0) (void)fcntl(nativeDescriptor(created), F_SETFL, flags | O_NONBLOCK);
#else
  const Socket created = ::socket(native, SOCK_STREAM | SOCK_CLOEXEC | SOCK_NONBLOCK, 0);
  if (created < 0) return InvalidSocket;
#endif
  configureSocket(created);
  return created;
}

void configureSocket(Socket socket) {
#ifdef __APPLE__
  const int enabled = 1;
  (void)setsockopt(nativeDescriptor(socket), SOL_SOCKET, SO_NOSIGPIPE, &enabled, sizeof(enabled));
#else
  (void)socket;
#endif
}

void closeSocket(Socket socket) { (void)::close(nativeDescriptor(socket)); }

bool setSocketNoDelay(Socket socket) {
  const int enabled = 1;
  return setsockopt(nativeDescriptor(socket), IPPROTO_TCP, TCP_NODELAY, &enabled, sizeof(enabled)) == 0;
}

bool setSocketBlocking(Socket socket, bool blocking) {
  const int flags = fcntl(nativeDescriptor(socket), F_GETFL, 0);
  if (flags < 0) return false;
  return fcntl(nativeDescriptor(socket), F_SETFL, blocking ? (flags & ~O_NONBLOCK) : (flags | O_NONBLOCK)) == 0;
}

std::vector<SocketAddress> internetAddresses(std::string_view host, std::string_view service) {
  addrinfo hints{};
  hints.ai_family = AF_UNSPEC;
  hints.ai_socktype = SOCK_STREAM;
  hints.ai_flags = AI_NUMERICSERV;
  addrinfo *addresses = nullptr;
  if (::getaddrinfo(std::string(host).c_str(), std::string(service).c_str(), &hints, &addresses) != 0) return {};
  std::vector<SocketAddress> resolved;
  for (const auto *address = addresses; address; address = address->ai_next) {
    if (address->ai_family != AF_INET && address->ai_family != AF_INET6) continue;
    SocketAddress entry;
    copyAddress(entry, address->ai_addr, static_cast<socklen_t>(address->ai_addrlen));
    resolved.push_back(entry);
  }
  ::freeaddrinfo(addresses);
  return resolved;
}

std::string unixSocketPath(std::string_view endpointPath) {
  std::string path(endpointPath);
  if (path.size() <= SocketPathLimit) return path;
  const std::string directory = socketDirectory();
  if (directory.empty()) return path;
  uint64_t hash = 0xcbf29ce484222325ULL;
  for (const char character : path) {
    hash ^= static_cast<unsigned char>(character);
    hash *= 0x100000001b3ULL;
  }
  char name[24];
  std::snprintf(name, sizeof(name), "/%016llx.sock", static_cast<unsigned long long>(hash));
  return directory + name;
}

SocketAddress unixAddress(std::string_view path) {
  SocketAddress address;
  address.family = SocketFamily::Unix;
  sockaddr_un native{};
  native.sun_family = AF_UNIX;
  if (path.size() >= sizeof(native.sun_path)) return address;
  std::memcpy(native.sun_path, path.data(), path.size());
  native.sun_path[path.size()] = '\0';
  copyAddress(address, reinterpret_cast<const sockaddr *>(&native), sizeof(native));
  return address;
}

bool connectSocket(Socket socket, const SocketAddress &address, int timeoutMillis) {
  if (::connect(nativeDescriptor(socket), reinterpret_cast<const sockaddr *>(address.bytes.data()), static_cast<socklen_t>(address.size))
      == 0)
    return true;
  if (!socketInProgress(errno) || !waitSocket(socket, SocketEvent::Write, timeoutMillis)) return false;
  int error = 0;
  socklen_t length = sizeof(error);
  if (::getsockopt(nativeDescriptor(socket), SOL_SOCKET, SO_ERROR, &error, &length) < 0) return false;
  return error == 0;
}

bool bindSocket(Socket socket, const SocketAddress &address) {
  return ::bind(nativeDescriptor(socket), reinterpret_cast<const sockaddr *>(address.bytes.data()), static_cast<socklen_t>(address.size))
         == 0;
}

bool listenSocket(Socket socket, int backlog) { return ::listen(nativeDescriptor(socket), backlog) == 0; }

Socket acceptSocket(Socket socket) {
  const Socket accepted = ::accept(nativeDescriptor(socket), nullptr, nullptr);
  if (accepted == InvalidSocket) return InvalidSocket;
  (void)setSocketBlocking(accepted, true);
  return accepted;
}

bool shutdownSocket(Socket socket) { return ::shutdown(nativeDescriptor(socket), SHUT_RDWR) == 0; }

std::optional<SocketAddress> localAddress(Socket socket) {
  SocketAddress address;
  sockaddr_storage native{};
  socklen_t length = sizeof(native);
  if (::getsockname(nativeDescriptor(socket), reinterpret_cast<sockaddr *>(&native), &length) != 0) return std::nullopt;
  copyAddress(address, reinterpret_cast<const sockaddr *>(&native), length);
  return address;
}

bool waitSocket(Socket socket, SocketEvent event, int timeoutMillis) {
  const auto deadline = std::chrono::steady_clock::now() + std::chrono::milliseconds(timeoutMillis);
  for (;;) {
    const auto remaining = std::chrono::duration_cast<std::chrono::milliseconds>(deadline - std::chrono::steady_clock::now()).count();
    if (remaining <= 0) return false;
    pollfd item{.fd = nativeDescriptor(socket), .events = static_cast<short>(event == SocketEvent::Write ? POLLOUT : POLLIN), .revents = 0};
    const int result = ::poll(&item, 1, static_cast<int>(remaining));
    if (result < 0 && errno == EINTR) continue;
    return result > 0 && (item.revents & POLLNVAL) == 0;
  }
}

int lastSocketError() { return errno; }
bool socketWouldBlock(int error) { return error == EAGAIN || error == EWOULDBLOCK; }
bool socketInterrupted(int error) { return error == EINTR; }
bool socketInProgress(int error) { return error == EINPROGRESS; }

ptrdiff_t sendNoSignal(Socket socket, const void *data, size_t size) {
#ifdef __APPLE__
  return ::send(nativeDescriptor(socket), data, size, 0);
#else
  return ::send(nativeDescriptor(socket), data, size, MSG_NOSIGNAL);
#endif
}

ptrdiff_t receiveSocket(Socket socket, void *data, size_t size) { return ::recv(nativeDescriptor(socket), data, size, 0); }

void closeDescriptor(int descriptor) { (void)::close(descriptor); }

int abortStatus() { return 128 + SIGABRT; }

bool executableFile(std::string_view path) { return access(std::string(path).c_str(), X_OK) == 0; }

bool copyFile(std::string_view from, std::string_view to) {
  const int source = open(std::string(from).c_str(), O_RDONLY);
  if (source < 0) return false;
  const int destination = open(std::string(to).c_str(), O_WRONLY | O_CREAT | O_TRUNC, 0644);
  if (destination < 0) {
    (void)::close(source);
    return false;
  }
  std::array<char, 65536> buffer{};
  bool copied = true;
  for (;;) {
    const auto count = ::read(source, buffer.data(), buffer.size());
    if (count == 0) break;
    if (count < 0) {
      copied = false;
      break;
    }
    for (int64_t written = 0; written < count;) {
      const auto step = ::write(destination, buffer.data() + written, static_cast<size_t>(count - written));
      if (step <= 0) {
        copied = false;
        break;
      }
      written += step;
    }
    if (!copied) break;
  }
  (void)::close(source);
  if (::close(destination) != 0) copied = false;
  return copied;
}

char pathListSeparator() { return ':'; }

void *alignedAllocate(size_t alignment, size_t size) {
  void *memory = nullptr;
  return posix_memalign(&memory, alignment, size) == 0 ? memory : nullptr;
}

void alignedFree(void *memory) { std::free(memory); }

Library openLibrary(std::string_view name) { return dlopen(std::string(name).c_str(), RTLD_NOW | RTLD_LOCAL); }

Library ownLibrary() {
  Dl_info info{};
  if (!dladdr(reinterpret_cast<const void *>(&ownLibrary), &info) || !info.dli_fname) return InvalidLibrary;
  void *library = dlopen(info.dli_fname, RTLD_NOW | RTLD_NOLOAD);
  return library ? library : dlopen(nullptr, RTLD_NOW);
}

void *librarySymbol(Library library, std::string_view name) { return library ? dlsym(library, std::string(name).c_str()) : nullptr; }

std::string libraryPath(const void *symbol) {
  Dl_info info{};
  return symbol && dladdr(symbol, &info) && info.dli_fname ? std::string(info.dli_fname) : std::string();
}

std::string libraryError() {
  const char *error = dlerror();
  return error ? std::string(error) : std::string();
}

void closeLibrary(Library library) {
  if (library) (void)dlclose(library);
}

bool setEnvironment(const char *name, const char *value) {
  // NOLINTNEXTLINE(concurrency-mt-unsafe)
  return setenv(name, value, 1) == 0;
}
bool unsetEnvironment(const char *name) {
  // NOLINTNEXTLINE(concurrency-mt-unsafe)
  return unsetenv(name) == 0;
}

bool writeFile(const std::string &path, const void *bytes, size_t size) {
  const int descriptor = open(path.c_str(), O_WRONLY | O_CREAT | O_TRUNC, 0600);
  if (descriptor < 0) return false;
  const auto *source = static_cast<const uint8_t *>(bytes);
  for (size_t written = 0; written < size;) {
    const auto count = ::write(descriptor, source + written, size - written);
    if (count <= 0) {
      (void)::close(descriptor);
      return false;
    }
    written += static_cast<size_t>(count);
  }
  return ::close(descriptor) == 0;
}

std::string createTemporaryDirectory(std::string_view name) {
  const char *configured = std::getenv("TMPDIR");
  std::string base = configured && *configured ? configured : "/tmp";
  while (base.size() > 1 && base.back() == '/')
    base.pop_back();
  const std::string pattern = base + "/" + std::string(name);
  std::vector<char> buffer(pattern.begin(), pattern.end());
  buffer.push_back('\0');
  return mkdtemp(buffer.data()) ? std::string(buffer.data()) : std::string();
}

ProcessResult runProcess(std::vector<std::string> arguments) {
  ProcessResult result;
  if (arguments.empty()) return result;
  int pipeDescriptors[2];
  if (pipe(pipeDescriptors) != 0) return result;
  const int readPipe = pipeDescriptors[0];
  const int writePipe = pipeDescriptors[1];
  std::vector<char *> argv;
  argv.reserve(arguments.size() + 1);
  for (auto &argument : arguments)
    argv.push_back(argument.data());
  argv.push_back(nullptr);
  const auto child = fork();
  if (child == -1) {
    (void)::close(readPipe);
    (void)::close(writePipe);
    return result;
  }
  if (child == 0) {
    (void)::close(readPipe);
    if (dup2(writePipe, STDOUT_FILENO) == -1 || dup2(writePipe, STDERR_FILENO) == -1) _exit(126);
    (void)::close(writePipe);
    execvp(argv[0], argv.data());
    _exit(127);
  }
  (void)::close(writePipe);
  char buffer[4096];
  for (;;) {
    const auto count = read(readPipe, buffer, sizeof(buffer));
    if (count > 0) result.output.append(buffer, static_cast<size_t>(count));
    else break;
  }
  (void)::close(readPipe);
  int status = 0;
  if (waitpid(child, &status, 0) == child) {
    if (WIFEXITED(status)) result.status = WEXITSTATUS(status);
    else if (WIFSIGNALED(status)) result.status = 128 + WTERMSIG(status);
  }
  return result;
}

} // namespace gemstone::platform
