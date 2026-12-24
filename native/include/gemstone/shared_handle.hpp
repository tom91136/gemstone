#pragma once

#include <cstddef>
#include <cstdint>
#include <cstring>
#include <optional>

#include <gemstone/platform.hpp>

// A shareable handle is a file of the payload rounded to whole pages and one further page that describes it.
namespace gemstone::shared {

enum class Kind : uint32_t { Memory = 1, MemoryPool = 2, Semaphore = 3 };

struct Header {
  uint64_t magic = 0;
  Kind kind = Kind::Memory;
  int32_t device = 0;
  uint64_t size = 0;
  uint64_t identity = 0;
};

inline constexpr uint64_t Magic = 0x31646e6168736d67;

namespace detail {
inline size_t payloadBytes(size_t size) { return (size + platform::pageSize() - 1) / platform::pageSize() * platform::pageSize(); }

template <class Use> bool withPage(platform::SharedMemory memory, size_t offset, platform::Protection protection, Use &&use) {
  const auto page = platform::pageSize();
  const auto address = platform::reserveAny(page);
  if (address == 0) return false;
  const bool mapped = platform::mapSharedMemory(memory, address, page, offset, protection);
  if (mapped) use(reinterpret_cast<void *>(address));
  platform::unmapRange(address, page);
  return mapped;
}
} // namespace detail

inline platform::SharedMemory create(const char *name, Kind kind, int32_t device, size_t size, uint64_t identity = 0) {
  const size_t payload = detail::payloadBytes(size);
  const auto memory = platform::createSharedMemory(name, payload + platform::pageSize());
  if (memory == platform::InvalidSharedMemory) return memory;
  const Header header{.magic = Magic, .kind = kind, .device = device, .size = size, .identity = identity};
  if (detail::withPage(memory, payload, platform::Protection::ReadWrite, [&](void *at) { std::memcpy(at, &header, sizeof(header)); }))
    return memory;
  platform::closeSharedMemory(memory);
  return platform::InvalidSharedMemory;
}

inline std::optional<Header> inspect(platform::SharedMemory memory) {
  const auto page = platform::pageSize();
  const auto total = platform::sharedMemorySize(memory);
  if (!total || *total < page || *total % page != 0) return std::nullopt;
  const size_t payload = *total - page;
  Header header;
  if (!detail::withPage(memory, payload, platform::Protection::Read, [&](const void *at) { std::memcpy(&header, at, sizeof(header)); }))
    return std::nullopt;
  if (header.magic != Magic || header.size > payload || detail::payloadBytes(header.size) != payload) return std::nullopt;
  return header;
}

} // namespace gemstone::shared
