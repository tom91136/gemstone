#pragma once

#include <utility>

#include <gemstone/platform.hpp>

namespace gemstone {

class SocketDescriptor {
public:
  explicit SocketDescriptor(platform::Socket value = platform::InvalidSocket) noexcept : socket(value) {}
  ~SocketDescriptor() {
    if (socket != platform::InvalidSocket) platform::closeSocket(socket);
  }

  SocketDescriptor(const SocketDescriptor &) = delete;
  SocketDescriptor &operator=(const SocketDescriptor &) = delete;

  SocketDescriptor(SocketDescriptor &&other) noexcept : socket(std::exchange(other.socket, platform::InvalidSocket)) {}
  SocketDescriptor &operator=(SocketDescriptor &&other) noexcept {
    if (this != &other) {
      if (socket != platform::InvalidSocket) platform::closeSocket(socket);
      socket = std::exchange(other.socket, platform::InvalidSocket);
    }
    return *this;
  }

  [[nodiscard]] platform::Socket get() const noexcept { return socket; }
  [[nodiscard]] platform::Socket release() noexcept { return std::exchange(socket, platform::InvalidSocket); }

private:
  platform::Socket socket;
};

} // namespace gemstone
