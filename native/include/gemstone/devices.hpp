#pragma once

#include <algorithm>
#include <array>
#include <cstdint>
#include <cstdio>
#include <mutex>
#include <string>
#include <string_view>
#include <utility>

#include <gemstone/environment.hpp>
#include <gemstone/session_memory.hpp>

namespace gemstone {

inline constexpr uint32_t MaximumDeviceCount = environment::DeviceCountMaximum;

/** The canonical 8-4-4-4-12 text of a device's UUID, with an optional prefix such as `GPU-`. */
inline std::string deviceUuidText(uint32_t ordinal, std::string_view prefix = {}) {
  const auto bytes = deviceUuid(ordinal);
  char buffer[40];
  std::snprintf(buffer, sizeof(buffer), "%02x%02x%02x%02x-%02x%02x-%02x%02x-%02x%02x-%02x%02x%02x%02x%02x%02x", bytes[0], bytes[1],
                bytes[2], bytes[3], bytes[4], bytes[5], bytes[6], bytes[7], bytes[8], bytes[9], bytes[10], bytes[11], bytes[12], bytes[13],
                bytes[14], bytes[15]);
  return std::string(prefix) + buffer;
}

inline uint32_t deviceCount() {
  return static_cast<uint32_t>(environment::unsignedValue(environment::DeviceCount, environment::DeviceCountDefault, MaximumDeviceCount));
}

/** Bytes of device memory charged to each emulated device. */
class DeviceLedger {
public:
  void charge(uint32_t device, uint64_t bytes) {
    std::scoped_lock const lock(mutex);
    change(device, usedBytes[device] + bytes);
  }
  void refund(uint32_t device, uint64_t bytes) {
    std::scoped_lock const lock(mutex);
    change(device, usedBytes[device] - std::min(bytes, usedBytes[device]));
  }
  bool fits(uint32_t device, uint64_t bytes, uint64_t capacity) const {
    std::scoped_lock const lock(mutex);
    return bytes <= capacity && usedBytes[device] <= capacity - bytes;
  }
  /** Charges `bytes` unless that would exceed `capacity`. */
  bool tryCharge(uint32_t device, uint64_t bytes, uint64_t capacity) {
    std::scoped_lock const lock(mutex);
    if (bytes > capacity || usedBytes[device] > capacity - bytes) return false;
    change(device, usedBytes[device] + bytes);
    return true;
  }
  uint64_t used(uint32_t device) const {
    std::scoped_lock const lock(mutex);
    return usedBytes[device];
  }

private:
  mutable std::mutex mutex;
  std::array<uint64_t, MaximumDeviceCount> usedBytes{};
  session_memory::Publication publication;

  void change(uint32_t device, uint64_t bytes) {
    if (usedBytes[device] == bytes) return;
    usedBytes[device] = bytes;
    publication.publish(usedBytes);
  }
};

template <typename Handles, typename Ordinal> uint32_t deviceMask(const Handles &devices, Ordinal ordinal) {
  uint32_t mask = 0;
  for (const auto &device : devices)
    mask |= uint32_t{1} << ordinal(device);
  return mask;
}

/** Directed peer access: `from` may access memory of `to`. */
class PeerAccess {
public:
  bool enabled(uint32_t from, uint32_t to) const {
    std::scoped_lock const lock(mutex);
    return granted[from][to];
  }
  /** False when the grant already exists. */
  bool enable(uint32_t from, uint32_t to) {
    std::scoped_lock const lock(mutex);
    return !std::exchange(granted[from][to], true);
  }
  /** False when there was no grant. */
  bool disable(uint32_t from, uint32_t to) {
    std::scoped_lock const lock(mutex);
    return std::exchange(granted[from][to], false);
  }
  void clear(uint32_t device) {
    std::scoped_lock const lock(mutex);
    for (uint32_t other = 0; other < MaximumDeviceCount; ++other)
      granted[device][other] = granted[other][device] = false;
  }
  uint32_t mask(uint32_t device) const {
    std::scoped_lock const lock(mutex);
    uint32_t result = uint32_t{1} << device;
    for (uint32_t from = 0; from < MaximumDeviceCount; ++from)
      if (granted[from][device]) result |= uint32_t{1} << from;
    return result;
  }

private:
  mutable std::mutex mutex;
  bool granted[MaximumDeviceCount][MaximumDeviceCount]{};
};

} // namespace gemstone
