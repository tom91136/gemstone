#pragma once

#include <atomic>
#include <cstddef>
#include <cstdint>
#include <cstring>
#include <memory>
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

inline size_t wholePages(size_t size) { return (size + platform::pageSize() - 1) / platform::pageSize() * platform::pageSize(); }

/** A readable and writable mapping of `size` bytes from the page aligned `offset`, or 0. */
inline uintptr_t map(platform::SharedMemory memory, size_t offset, size_t size) {
  const auto address = platform::reserveAny(wholePages(size));
  if (address == 0 || platform::mapSharedMemory(memory, address, wholePages(size), offset, platform::Protection::ReadWrite)) return address;
  platform::unmapRange(address, wholePages(size));
  return 0;
}

inline void unmap(uintptr_t address, size_t size) { platform::unmapRange(address, wholePages(size)); }

namespace detail {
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
  const size_t payload = wholePages(size);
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
  if (header.magic != Magic || header.size > payload || wholePages(header.size) != payload) return std::nullopt;
  return header;
}

/** The counter of a semaphore, which lives behind its header and stays mapped for the life of this object. A binary
 * semaphore holds 1 while signalled.
 */
class Counter {
  platform::SharedMemory memory;
  uintptr_t page;
  bool counting;

  Counter(platform::SharedMemory memory, uintptr_t page, bool counting) : memory(memory), page(page), counting(counting) {}
  [[nodiscard]] std::atomic_ref<uint64_t> value() const { return std::atomic_ref(*reinterpret_cast<uint64_t *>(page + sizeof(Header))); }

public:
  Counter(const Counter &) = delete;
  Counter &operator=(const Counter &) = delete;
  ~Counter() {
    unmap(page, sizeof(uint64_t));
    platform::closeSharedMemory(memory);
  }

  /** Takes ownership of `memory`, also on failure, which is a descriptor that holds no semaphore. */
  static std::shared_ptr<Counter> open(platform::SharedMemory memory) {
    const auto header = inspect(memory);
    const auto address = header && header->kind == Kind::Semaphore ? map(memory, 0, sizeof(Header) + sizeof(uint64_t)) : uintptr_t{0};
    if (address != 0) return std::shared_ptr<Counter>(new Counter(memory, address, header->identity != 0));
    platform::closeSharedMemory(memory);
    return nullptr;
  }

  static std::shared_ptr<Counter> create(const char *name, int32_t device, bool timeline, uint64_t initial) {
    auto result = open(shared::create(name, Kind::Semaphore, device, 0, timeline ? 1 : 0));
    if (result) result->store(initial);
    return result;
  }

  [[nodiscard]] bool timeline() const { return counting; }
  [[nodiscard]] platform::SharedMemory descriptor() const { return memory; }
  [[nodiscard]] uint64_t load() const { return value().load(std::memory_order_acquire); }
  void store(uint64_t next) { value().store(next, std::memory_order_release); }
  void signal(uint64_t next) { store(counting ? next : 1); }
  [[nodiscard]] bool reached(uint64_t target) const { return counting ? load() >= target : load() != 0; }
  /** True once the wait is satisfied; a binary wait consumes the signal. */
  bool consume(uint64_t target) {
    if (counting) return load() >= target;
    uint64_t signalled = 1;
    return value().compare_exchange_strong(signalled, 0, std::memory_order_acq_rel);
  }
};

} // namespace gemstone::shared
