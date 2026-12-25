#pragma once

#ifndef _WIN32
  #include <cstddef>
  #include <cstring>
  #include <future>
  #include <string>
  #include <string_view>
  #include <utility>
  #include <vector>

  #include <fcntl.h>
  #include <poll.h>
  #include <unistd.h>

  #include <catch2/catch_test_macros.hpp>

  #include <gemstone/child_test.hpp>

  #include <environment_keys.hpp>
  #include <sys/socket.h>
  #include <sys/un.h>

namespace gemstone_test {

inline sockaddr_un peerAddress(const std::string &path) {
  sockaddr_un address{};
  address.sun_family = AF_UNIX;
  REQUIRE(path.size() < sizeof(address.sun_path));
  std::memcpy(address.sun_path, path.data(), path.size());
  return address;
}

inline bool readable(int descriptor, std::chrono::milliseconds limit) {
  pollfd watched{.fd = descriptor, .events = POLLIN, .revents = 0};
  return poll(&watched, 1, static_cast<int>(limit.count())) == 1;
}

inline int closeOnExec(int descriptor) {
  if (descriptor >= 0) (void)fcntl(descriptor, F_SETFD, FD_CLOEXEC);
  return descriptor;
}

/** One end of a Unix socket between two test processes; a message carries bytes and at most one descriptor. */
class Peer {
  int socket = -1;

public:
  explicit Peer(int socket) : socket(socket) {
    if (socket >= 0) gemstone::platform::configureSocket(socket);
  }
  Peer(Peer &&other) noexcept : socket(std::exchange(other.socket, -1)) {}
  Peer &operator=(Peer &&other) noexcept {
    std::swap(socket, other.socket);
    return *this;
  }
  ~Peer() {
    if (socket >= 0) close(socket);
  }

  void sendBytes(const void *bytes, size_t size, int descriptor = -1) const {
    std::vector<char> payload(static_cast<const char *>(bytes), static_cast<const char *>(bytes) + size);
    iovec io{.iov_base = payload.data(), .iov_len = size};
    alignas(cmsghdr) char control[CMSG_SPACE(sizeof(int))] = {};
    msghdr message{};
    message.msg_iov = &io;
    message.msg_iovlen = 1;
    if (descriptor >= 0) {
      message.msg_control = control;
      message.msg_controllen = sizeof(control);
      cmsghdr *const header = CMSG_FIRSTHDR(&message);
      header->cmsg_level = SOL_SOCKET;
      header->cmsg_type = SCM_RIGHTS;
      header->cmsg_len = CMSG_LEN(sizeof(int));
      std::memcpy(CMSG_DATA(header), &descriptor, sizeof(int));
    }
  #ifdef __APPLE__
    constexpr int flags = 0;
  #else
    constexpr int flags = MSG_NOSIGNAL;
  #endif
    REQUIRE(sendmsg(socket, &message, flags) == static_cast<ssize_t>(size));
  }

  /** False when the other process is gone or silent. */
  bool receiveBytes(void *bytes, size_t size, int *descriptor = nullptr) const {
    if (!readable(socket, scaled(std::chrono::seconds(60)))) return false;
    iovec io{.iov_base = bytes, .iov_len = size};
    alignas(cmsghdr) char control[CMSG_SPACE(sizeof(int))] = {};
    msghdr message{};
    message.msg_iov = &io;
    message.msg_iovlen = 1;
    message.msg_control = control;
    message.msg_controllen = sizeof(control);
    if (recvmsg(socket, &message, MSG_WAITALL) != static_cast<ssize_t>(size)) return false;
    const cmsghdr *const header = CMSG_FIRSTHDR(&message);
    if (descriptor) {
      *descriptor = -1;
      if (header && header->cmsg_type == SCM_RIGHTS) std::memcpy(descriptor, CMSG_DATA(header), sizeof(int));
      (void)closeOnExec(*descriptor);
    }
    return true;
  }

  template <class T> void send(const T &value, int descriptor = -1) const { sendBytes(&value, sizeof(value), descriptor); }

  template <class T> T receive(int *descriptor = nullptr) const {
    T value{};
    REQUIRE(receiveBytes(&value, sizeof(value), descriptor));
    return value;
  }
};

inline Peer connectPeer() {
  const auto path = gemstone::environment::text(gemstone::environment::TestPeerSocket);
  REQUIRE(path.has_value());
  const auto address = peerAddress(path.value_or(std::string{}));
  const int socket = closeOnExec(::socket(AF_UNIX, SOCK_STREAM, 0));
  REQUIRE(socket >= 0);
  REQUIRE(connect(socket, reinterpret_cast<const sockaddr *>(&address), sizeof(address)) == 0);
  return Peer(socket);
}

/** Runs a hidden test case in a second process and holds the socket to it. */
class ChildPeer {
  std::string directory;
  std::string path;
  Environment published;
  std::future<ChildOutcome> outcome;
  Peer channel{-1};

public:
  explicit ChildPeer(std::string_view test)
      : directory(gemstone::platform::createTemporaryDirectory("gsp-XXXXXX")), path(directory + "/peer"),
        published(gemstone::environment::TestPeerSocket, path.c_str()) {
    const auto address = peerAddress(path);
    const int listener = closeOnExec(::socket(AF_UNIX, SOCK_STREAM, 0));
    REQUIRE(listener >= 0);
    REQUIRE(bind(listener, reinterpret_cast<const sockaddr *>(&address), sizeof(address)) == 0);
    REQUIRE(listen(listener, 1) == 0);
    outcome = std::async(std::launch::async, [name = std::string(test)] { return runChildTest(name); });
    while (!readable(listener, std::chrono::milliseconds(50)))
      if (outcome.wait_for(std::chrono::seconds(0)) == std::future_status::ready) {
        close(listener);
        FAIL("the peer exited before it connected:\n" << outcome.get().output);
      }
    channel = Peer(closeOnExec(accept(listener, nullptr, nullptr)));
    close(listener);
  }
  ChildPeer(const ChildPeer &) = delete;
  ChildPeer &operator=(const ChildPeer &) = delete;
  ~ChildPeer() {
    (void)unlink(path.c_str());
    (void)rmdir(directory.c_str());
  }

  template <class T> void send(const T &value, int descriptor = -1) const { channel.send(value, descriptor); }

  template <class T> T receive(int *descriptor = nullptr) {
    T value{};
    if (!channel.receiveBytes(&value, sizeof(value), descriptor)) FAIL("the peer stopped answering:\n" << outcome.get().output);
    return value;
  }

  void finish() {
    const auto result = outcome.get();
    INFO(result.output);
    CHECK(result.signal == 0);
    CHECK(result.exitCode == 0);
  }
};

} // namespace gemstone_test
#endif
