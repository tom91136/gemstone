#pragma once

#include <mutex>
#include <ostream>

#if __has_include(<syncstream>)
  #include <syncstream>
#endif

namespace conformance {
#ifdef __cpp_lib_syncstream
using SyncStream = std::osyncstream;
#else
class SyncStream {
  std::ostream &target;
  std::unique_lock<std::mutex> lock;

  static std::mutex &mutex() {
    static std::mutex value;
    return value;
  }

public:
  explicit SyncStream(std::ostream &target) : target(target), lock(mutex()) {}
  ~SyncStream() = default;
  SyncStream(const SyncStream &) = delete;
  SyncStream(SyncStream &&) = delete;
  SyncStream &operator=(SyncStream &&) = delete;
  SyncStream &operator=(const SyncStream &) = delete;
  template <typename T> SyncStream &operator<<(const T &value) {
    target << value;
    return *this;
  }
  SyncStream &operator<<(std::ostream &(*value)(std::ostream &)) {
    target << value;
    return *this;
  }
  SyncStream &operator<<(std::ios_base &(*value)(std::ios_base &)) {
    target << value;
    return *this;
  }
};
#endif
} // namespace conformance
