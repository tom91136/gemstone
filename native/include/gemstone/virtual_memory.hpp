#pragma once

#include <algorithm>
#include <cstddef>
#include <cstdint>
#include <limits>
#include <map>
#include <memory>
#include <sys/mman.h>
#include <sys/syscall.h>
#include <unistd.h>
#include <utility>

namespace gemstone::vm {

enum class Status { Success, InvalidValue, InvalidHandle, OutOfMemory, Busy, NotMapped };

struct Mapping {
  size_t size = 0;
  size_t offset = 0;
  uint64_t physical = 0;
};

struct Access {
  size_t size = 0;
  uint32_t value = 0;
};

struct Reservation {
  uintptr_t owner = 0;
  uintptr_t base = 0;
  size_t size = 0;
  std::map<uintptr_t, Mapping> mappings;
  std::map<uintptr_t, Access> accesses;
  uint64_t registration = 0;
};

struct Physical {
  int descriptor = -1;
  size_t size = 0;
  uintptr_t owner = 0;
  uint32_t references = 0;
  uint32_t mappings = 0;
  uint64_t registration = 0;

  Physical() = default;
  Physical(const Physical &) = delete;
  Physical &operator=(const Physical &) = delete;
  ~Physical() {
    if (descriptor >= 0) ::close(descriptor);
  }
};

inline size_t pageSize() { return static_cast<size_t>(::sysconf(_SC_PAGESIZE)); }

inline bool aligned(uintptr_t value, size_t alignment) { return alignment != 0 && value % alignment == 0; }

inline bool spans(size_t size, size_t offset, size_t bytes, size_t limit) {
  return size <= limit && offset <= limit - size && bytes <= size - offset;
}

struct Registry {
  std::map<uintptr_t, Reservation> reservations;
  std::map<uint64_t, std::unique_ptr<Physical>> physicals;
  uint64_t nextPhysical = 1;

  static int createDescriptor(const char *name, size_t size) {
    const int descriptor = static_cast<int>(::syscall(SYS_memfd_create, name, 0x0001U));
    if (descriptor < 0) return -1;
    if (::ftruncate(descriptor, static_cast<int64_t>(size)) != 0) {
      ::close(descriptor);
      return -1;
    }
    return descriptor;
  }

  static bool mapDescriptor(uintptr_t address, size_t size, int descriptor, size_t offset, int protection) {
    void *const mapped = ::mmap(reinterpret_cast<void *>(address), size, protection, MAP_SHARED | MAP_FIXED, descriptor,
                                static_cast<int64_t>(offset));
    return mapped != MAP_FAILED && reinterpret_cast<uintptr_t>(mapped) == address;
  }

  static bool mapAnonymous(uintptr_t address, size_t size, int protection) {
    void *const mapped = ::mmap(reinterpret_cast<void *>(address), size, protection,
                               MAP_PRIVATE | MAP_ANONYMOUS | MAP_NORESERVE | MAP_FIXED, -1, 0);
    return mapped != MAP_FAILED && reinterpret_cast<uintptr_t>(mapped) == address;
  }

  [[nodiscard]] std::pair<uintptr_t, Reservation *> reservationEntry(uintptr_t address) {
    const auto next = reservations.upper_bound(address);
    if (next == reservations.begin()) return {0, nullptr};
    const auto previous = std::prev(next);
    if (address - previous->first >= previous->second.size) return {0, nullptr};
    return {previous->first, &previous->second};
  }

  [[nodiscard]] std::pair<uintptr_t, const Reservation *> reservationEntry(uintptr_t address) const {
    const auto next = reservations.upper_bound(address);
    if (next == reservations.begin()) return {0, nullptr};
    const auto previous = std::prev(next);
    if (address - previous->first >= previous->second.size) return {0, nullptr};
    return {previous->first, &previous->second};
  }

  [[nodiscard]] Reservation *reservationAt(uintptr_t address) { return reservationEntry(address).second; }

  [[nodiscard]] const Reservation *reservationAt(uintptr_t address) const { return reservationEntry(address).second; }

  [[nodiscard]] std::pair<uintptr_t, Mapping *> mappingEntry(uintptr_t address) {
    auto [base, reservation] = reservationEntry(address);
    if (!reservation) return {0, nullptr};
    const auto next = reservation->mappings.upper_bound(address);
    if (next == reservation->mappings.begin()) return {0, nullptr};
    const auto previous = std::prev(next);
    if (address - previous->first >= previous->second.size) return {0, nullptr};
    return {previous->first, &previous->second};
  }

  [[nodiscard]] std::pair<uintptr_t, const Mapping *> mappingEntry(uintptr_t address) const {
    auto [base, reservation] = reservationEntry(address);
    if (!reservation) return {0, nullptr};
    const auto next = reservation->mappings.upper_bound(address);
    if (next == reservation->mappings.begin()) return {0, nullptr};
    const auto previous = std::prev(next);
    if (address - previous->first >= previous->second.size) return {0, nullptr};
    return {previous->first, &previous->second};
  }

  [[nodiscard]] Mapping *mappingAt(uintptr_t address) { return mappingEntry(address).second; }

  [[nodiscard]] const Mapping *mappingAt(uintptr_t address) const { return mappingEntry(address).second; }

  Physical *physical(uint64_t handle) {
    const auto found = physicals.find(handle);
    return found == physicals.end() ? nullptr : found->second.get();
  }

  [[nodiscard]] const Physical *physical(uint64_t handle) const {
    const auto found = physicals.find(handle);
    return found == physicals.end() ? nullptr : found->second.get();
  }

  Status reserve(uintptr_t *address, size_t size, size_t alignment, uintptr_t requested, uintptr_t owner, uintptr_t searchBase) {
    if (!address || size == 0 || alignment == 0 || (alignment & (alignment - 1)) != 0) return Status::InvalidValue;
    if (requested != 0 && !aligned(requested, alignment)) return Status::InvalidValue;
    if (requested != 0 && size > std::numeric_limits<uintptr_t>::max() - requested) return Status::InvalidValue;
    uintptr_t chosen = 0;
    if (requested == 0 && searchBase != 0) {
      chosen = (searchBase + alignment - 1) & ~static_cast<uintptr_t>(alignment - 1);
      for (;;) {
        if (size > std::numeric_limits<uintptr_t>::max() - chosen) return Status::InvalidValue;
        void *const mapped = ::mmap(reinterpret_cast<void *>(chosen), size, PROT_NONE,
                                    MAP_PRIVATE | MAP_ANONYMOUS | MAP_NORESERVE | MAP_FIXED_NOREPLACE, -1, 0);
        if (mapped == reinterpret_cast<void *>(chosen)) break;
        if (mapped != MAP_FAILED) ::munmap(mapped, size);
        chosen += alignment;
        if (chosen == 0) return Status::OutOfMemory;
      }
    } else {
      void *const hint = requested == 0 ? nullptr : reinterpret_cast<void *>(requested);
      const int flags = MAP_PRIVATE | MAP_ANONYMOUS | MAP_NORESERVE | (requested == 0 ? 0 : MAP_FIXED_NOREPLACE);
      void *const mapped = ::mmap(hint, size, PROT_NONE, flags, -1, 0);
      if (mapped == MAP_FAILED) return requested == 0 ? Status::OutOfMemory : Status::InvalidValue;
      if (requested != 0 && reinterpret_cast<uintptr_t>(mapped) != requested) {
        ::munmap(mapped, size);
        return Status::InvalidValue;
      }
      chosen = reinterpret_cast<uintptr_t>(mapped);
    }
    reservations.emplace(chosen, Reservation{.owner = owner, .base = chosen, .size = size, .mappings = {}, .accesses = {}, .registration = {}});
    *address = chosen;
    return Status::Success;
  }

  Status addressFree(uintptr_t owner, uintptr_t address, size_t size) {
    const auto found = reservations.find(address);
    if (found == reservations.end() || found->second.owner != owner || found->second.size != size) return Status::InvalidValue;
    if (!found->second.mappings.empty()) return Status::Busy;
    if (::munmap(reinterpret_cast<void *>(address), size) != 0) return Status::InvalidValue;
    reservations.erase(found);
    return Status::Success;
  }

  Status create(const char *name, size_t size, uintptr_t owner, uint64_t *handle) {
    if (!handle || size == 0) return Status::InvalidValue;
    const int descriptor = createDescriptor(name, size);
    if (descriptor < 0) return Status::OutOfMemory;
    auto record = std::make_unique<Physical>();
    record->descriptor = descriptor;
    record->size = size;
    record->owner = owner;
    record->references = 1;
    const uint64_t id = nextPhysical++;
    physicals.emplace(id, std::move(record));
    *handle = id;
    return Status::Success;
  }

  Status retain(uint64_t handle) {
    auto *record = physical(handle);
    if (!record) return Status::InvalidHandle;
    ++record->references;
    return Status::Success;
  }

  Status release(uint64_t handle, bool *freed) {
    const auto found = physicals.find(handle);
    if (found == physicals.end() || found->second->references == 0) return Status::InvalidHandle;
    --found->second->references;
    const bool gone = found->second->references == 0 && found->second->mappings == 0;
    if (gone) physicals.erase(found);
    if (freed) *freed = gone;
    return Status::Success;
  }

  Status map(uintptr_t owner, uintptr_t address, size_t size, uint64_t handle, size_t offset, size_t alignment) {
    const auto [base, reservation] = reservationEntry(address);
    if (!reservation || reservation->owner != owner) return Status::InvalidValue;
    if (address - base > reservation->size || size > reservation->size - (address - base)) return Status::InvalidValue;
    if (size == 0 || !aligned(address, alignment) || !aligned(size, alignment) || !aligned(offset, alignment)) return Status::InvalidValue;
    auto *record = physical(handle);
    if (!record || record->owner != owner) return Status::InvalidHandle;
    if (!spans(size, offset, 0, record->size)) return Status::InvalidValue;
    const auto next = reservation->mappings.lower_bound(address);
    if ((next != reservation->mappings.end() && next->first < address + size)
        || (next != reservation->mappings.begin() && std::prev(next)->first + std::prev(next)->second.size > address))
      return Status::InvalidValue;
    if (!mapDescriptor(address, size, record->descriptor, offset, PROT_READ | PROT_WRITE)) {
      mapAnonymous(address, size, PROT_NONE);
      return Status::OutOfMemory;
    }
    reservation->mappings.emplace(address, Mapping{.size = size, .offset = offset, .physical = handle});
    ++record->mappings;
    return Status::Success;
  }

  Status unmap(uintptr_t owner, uintptr_t address, size_t size, uint64_t *handle, bool *freed = nullptr) {
    auto *reservation = reservationAt(address);
    if (!reservation || reservation->owner != owner) return Status::InvalidValue;
    const auto found = reservation->mappings.find(address);
    if (found == reservation->mappings.end() || found->second.size != size) return Status::NotMapped;
    const auto record = physicals.find(found->second.physical);
    if (!mapAnonymous(address, size, PROT_NONE)) return Status::InvalidValue;
    if (handle) *handle = found->second.physical;
    bool gone = false;
    if (record != physicals.end()) {
      --record->second->mappings;
      gone = record->second->references == 0 && record->second->mappings == 0;
      if (gone) physicals.erase(record);
    }
    if (freed) *freed = gone;
    reservation->mappings.erase(found);
    pruneAccesses(*reservation, address, size);
    return Status::Success;
  }

  static void pruneAccesses(Reservation &reservation, uintptr_t address, size_t size) {
    const uintptr_t end = address + size;
    for (auto entry = reservation.accesses.begin(); entry != reservation.accesses.end();) {
      const uintptr_t entryEnd = entry->first + entry->second.size;
      if (entryEnd <= address || entry->first >= end) {
        ++entry;
      } else if (entry->first >= address && entryEnd <= end) {
        entry = reservation.accesses.erase(entry);
      } else if (entry->first < address && entryEnd > end) {
        Access tail{.size = entryEnd - end, .value = entry->second.value};
        entry->second.size = address - entry->first;
        reservation.accesses.emplace(end, tail);
        break;
      } else if (entry->first < address) {
        entry->second.size = address - entry->first;
        ++entry;
      } else {
        Access tail{.size = entryEnd - end, .value = entry->second.value};
        reservation.accesses.erase(entry);
        entry = reservation.accesses.emplace(end, tail).first;
        ++entry;
      }
    }
  }

  [[nodiscard]] static uint32_t accessAt(const Reservation &reservation, uintptr_t address) {
    const auto next = reservation.accesses.upper_bound(address);
    if (next == reservation.accesses.begin()) return 0;
    const auto previous = std::prev(next);
    if (address - previous->first >= previous->second.size) return 0;
    return previous->second.value;
  }

  Status setAccess(uintptr_t owner, uintptr_t address, size_t size, uint32_t access, size_t alignment) {
    const auto [base, reservation] = reservationEntry(address);
    if (!reservation || reservation->owner != owner || size == 0 || !aligned(address, alignment) || !aligned(size, alignment))
      return Status::InvalidValue;
    if (address - base > reservation->size || size > reservation->size - (address - base)) return Status::InvalidValue;
    const uintptr_t end = address + size;
    for (uintptr_t cursor = address; cursor < end;) {
      const auto mapping = reservation->mappings.upper_bound(cursor);
      if (mapping == reservation->mappings.begin()) return Status::NotMapped;
      const auto previous = std::prev(mapping);
      if (cursor != previous->first || cursor - previous->first >= previous->second.size) return Status::NotMapped;
      cursor = previous->first + previous->second.size;
      if (cursor > end) return Status::NotMapped;
    }
    pruneAccesses(*reservation, address, size);
    reservation->accesses.emplace(address, Access{.size = size, .value = access});
    return Status::Success;
  }

  Status getAccess(uintptr_t owner, uintptr_t address, uint32_t *access, size_t *size) {
    const auto [base, reservation] = reservationEntry(address);
    if (!reservation || reservation->owner != owner || !access) return Status::InvalidValue;
    *access = accessAt(*reservation, address);
    if (size) {
      const auto nextAccess = reservation->accesses.upper_bound(address);
      const auto nextMapping = reservation->mappings.upper_bound(address);
      uintptr_t limit = base + reservation->size;
      if (nextAccess != reservation->accesses.end()) limit = std::min(limit, nextAccess->first);
      if (nextAccess != reservation->accesses.begin()) {
        const auto current = std::prev(nextAccess);
        if (address - current->first < current->second.size) limit = std::min(limit, current->first + current->second.size);
      }
      if (nextMapping != reservation->mappings.end()) limit = std::min(limit, nextMapping->first);
      if (nextMapping != reservation->mappings.begin()) {
        const auto current = std::prev(nextMapping);
        if (address - current->first < current->second.size) limit = std::min(limit, current->first + current->second.size);
      }
      *size = limit - address;
    }
    return Status::Success;
  }
};

} // namespace gemstone::vm
