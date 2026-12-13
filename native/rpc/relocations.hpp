#pragma once

#include <algorithm>
#include <cstdint>
#include <cstring>
#include <iterator>
#include <string>
#include <variant>
#include <vector>

#include "gemstone_execution_rpc.hpp"

namespace gemstone::execution {

struct RelocationTarget {
  void *base = nullptr;
  uint64_t size = 0;
};

/** Writes each relocation's target native address into its source allocation.
 * `resolve` maps an allocation id to its native base and size; `onApplied`
 * observes every successful translation so facades can retain typed caches.
 */
template <class Resolve, class OnApplied>
bool applyPointerRelocations(const std::vector<PointerRelocation> &relocations, Resolve resolve, OnApplied onApplied, std::string &error) {
  for (const auto &relocation : relocations) {
    const auto *sourceId = std::get_if<RelocationSourceMemory>(&relocation.source);
    if (!sourceId) {
      error = "execution returned an invalid pointer relocation";
      return false;
    }
    const auto sourceIdValue = static_cast<uint64_t>(sourceId->region.value);
    const auto targetIdValue = static_cast<uint64_t>(relocation.target.value);
    const auto source = resolve(sourceIdValue);
    const auto target = resolve(targetIdValue);
    const auto sourceOffset = static_cast<uint64_t>(relocation.sourceOffset.value);
    const auto targetOffset = static_cast<uint64_t>(relocation.targetOffset.value);
    if (!source.base || !target.base || sourceOffset > source.size || sizeof(uintptr_t) > source.size - sourceOffset
        || targetOffset > target.size) {
      error = "execution returned an invalid pointer relocation";
      return false;
    }
    const auto address = reinterpret_cast<uintptr_t>(target.base) + targetOffset;
    std::memcpy(static_cast<uint8_t *>(source.base) + sourceOffset, &address, sizeof(address));
    onApplied(sourceIdValue, targetIdValue, sourceOffset, targetOffset);
  }
  return true;
}

/** Calls `visit(offset, value)` for every 8-byte pointer candidate in `bytes`, at 4-byte stride. */
template <class Visit> void scanPointers(const void *bytes, size_t size, Visit visit) {
  for (size_t offset = 0; offset + sizeof(uint64_t) <= size; offset += sizeof(uint32_t)) {
    uint64_t value = 0;
    std::memcpy(&value, static_cast<const uint8_t *>(bytes) + offset, sizeof(value));
    visit(offset, value);
  }
}

class AllocationExtents {
public:
  struct Extent {
    uintptr_t base;
    uintptr_t end;
    uint64_t id;
  };

  explicit AllocationExtents(std::vector<Extent> values) : extents(std::move(values)) {
    std::sort(extents.begin(), extents.end(), [](const Extent &lhs, const Extent &rhs) { return lhs.base < rhs.base; });
  }

  [[nodiscard]] bool empty() const { return extents.empty(); }
  [[nodiscard]] uintptr_t low() const { return extents.front().base; }
  [[nodiscard]] uintptr_t high() const { return extents.back().end; }

  bool classify(uintptr_t pointer, uint64_t &allocation, uint64_t &offset) const {
    const auto next = std::upper_bound(extents.begin(), extents.end(), pointer,
                                       [](uintptr_t value, const Extent &extent) { return value < extent.base; });
    if (next == extents.begin()) return false;
    const auto &candidate = *std::prev(next);
    if (pointer < candidate.end) {
      allocation = candidate.id;
      offset = pointer - candidate.base;
      return true;
    }
    if (pointer == candidate.end) {
      allocation = candidate.id;
      offset = candidate.end - candidate.base;
      return true;
    }
    return false;
  }

private:
  std::vector<Extent> extents;
};

} // namespace gemstone::execution
