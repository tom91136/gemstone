#pragma once

#include <utility>

#include <gemstone/platform.hpp>

namespace gemstone {

/** Owns a file descriptor and closes it on destruction. */
class FileDescriptor {
public:
  explicit FileDescriptor(int value = -1) noexcept : descriptor(value) {}
  ~FileDescriptor() {
    if (descriptor >= 0) platform::closeDescriptor(descriptor);
  }

  FileDescriptor(const FileDescriptor &) = delete;
  FileDescriptor &operator=(const FileDescriptor &) = delete;

  FileDescriptor(FileDescriptor &&other) noexcept : descriptor(std::exchange(other.descriptor, -1)) {}
  FileDescriptor &operator=(FileDescriptor &&other) noexcept {
    if (this != &other) {
      if (descriptor >= 0) platform::closeDescriptor(descriptor);
      descriptor = std::exchange(other.descriptor, -1);
    }
    return *this;
  }

  [[nodiscard]] int get() const noexcept { return descriptor; }
  [[nodiscard]] int release() noexcept { return std::exchange(descriptor, -1); }

private:
  int descriptor;
};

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
