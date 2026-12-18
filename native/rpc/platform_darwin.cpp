#include <algorithm>
#include <array>
#include <cstdint>
#include <string>
#include <vector>

#include <fcntl.h>
#include <libproc.h>
#include <unistd.h>

#include "gemstone/platform.hpp"
#include <gemstone/text.hpp>

#include <mach-o/dyld.h>
#include <mach/mach.h>
#include <mach/mach_vm.h>
#include <mach/vm_region.h>
#include <sys/proc_info.h>
#include <sys/resource.h>
#include <sys/socket.h>

namespace gemstone::platform {
namespace {

vm_prot_t nativeProtection(Protection protection) {
  switch (protection) {
    case Protection::None: return VM_PROT_NONE;
    case Protection::Read: return VM_PROT_READ;
    case Protection::Write: return VM_PROT_WRITE;
    case Protection::ReadWrite: return VM_PROT_READ | VM_PROT_WRITE;
    case Protection::Execute: return VM_PROT_EXECUTE;
  }
  return VM_PROT_NONE;
}

template <class Visit> void forEachRegion(uint64_t from, Visit visit) {
  mach_vm_address_t address = from;
  for (;;) {
    mach_vm_size_t size = 0;
    mach_vm_address_t region = address;
    natural_t depth = 0;
    vm_region_submap_info_data_64_t info;
    mach_msg_type_number_t count = VM_REGION_SUBMAP_INFO_COUNT_64;
    const kern_return_t result = mach_vm_region_recurse(mach_task_self(), &region, &size, &depth, (vm_region_recurse_info_t)&info, &count);
    if (result != KERN_SUCCESS) return;
    if (region + size <= address) return;
    if (!visit(region, region + size, info.protection, info.share_mode)) return;
    address = region + size;
  }
}

} // namespace

ReserveResult reserveRange(uint64_t base, uint64_t size) {
  if (base % allocationGranularity() != 0 || size % allocationGranularity() != 0)
    return {.outcome = ReserveOutcome::Failed, .error = "the range is not at the allocation granularity"};
  rlimit limit{};
  if (getrlimit(RLIMIT_AS, &limit) == 0 && limit.rlim_cur != RLIM_INFINITY) {
    const auto used = virtualBytes();
    if (used >= limit.rlim_cur || size > limit.rlim_cur - used)
      return {.outcome = ReserveOutcome::Limited, .error = "the address space limit is reached"};
  }
  mach_vm_address_t at = base;
  const kern_return_t result = mach_vm_map(mach_task_self(), &at, size, 0, VM_FLAGS_FIXED, MEMORY_OBJECT_NULL, 0, FALSE, VM_PROT_NONE,
                                           VM_PROT_NONE, VM_INHERIT_NONE);
  switch (result) {
    case KERN_SUCCESS: return {};
    case KERN_NO_SPACE: return {.outcome = ReserveOutcome::Occupied, .error = {}};
    case KERN_INVALID_ADDRESS: return {.outcome = ReserveOutcome::Unreachable, .error = {}};
    default: return {.outcome = ReserveOutcome::Failed, .error = mach_error_string(result)};
  }
}

bool mapRange(uint64_t base, uint64_t size, Protection protection) {
  if (size == 0 || base % allocationGranularity() != 0 || size % allocationGranularity() != 0) return false;
  const vm_prot_t native = nativeProtection(protection);
  mach_vm_address_t at = base;
  const kern_return_t result =
      mach_vm_map(mach_task_self(), &at, size, 0, VM_FLAGS_FIXED, MEMORY_OBJECT_NULL, 0, FALSE, native, native, VM_INHERIT_NONE);
  return result == KERN_SUCCESS && at == base;
}

bool commitRange(uint64_t base, uint64_t size, Protection protection) {
  return mach_vm_protect(mach_task_self(), base, size, FALSE, nativeProtection(protection)) == KERN_SUCCESS;
}

bool replaceRange(uint64_t base, uint64_t size, Protection protection) {
  if (size == 0 || base % allocationGranularity() != 0 || size % allocationGranularity() != 0) return false;
  mach_vm_address_t at = base;
  const vm_prot_t native = nativeProtection(protection);
  const kern_return_t result = mach_vm_map(mach_task_self(), &at, size, 0, VM_FLAGS_FIXED | VM_FLAGS_OVERWRITE, MEMORY_OBJECT_NULL, 0,
                                           FALSE, native, native, VM_INHERIT_NONE);
  return result == KERN_SUCCESS && at == base;
}

void unmapRange(uint64_t base, uint64_t size) {
  if (size == 0 || base % allocationGranularity() != 0) return;
  const auto rounded = (size + allocationGranularity() - 1) / allocationGranularity() * allocationGranularity();
  mach_vm_deallocate(mach_task_self(), base, rounded);
}

bool rangeMapped(uint64_t base, uint64_t size) {
  const auto end = base + size;
  uint64_t covered = base;
  forEachRegion(base, [&](uint64_t begin, uint64_t regionEnd, vm_prot_t, auto) {
    if (regionEnd <= covered) return true;
    if (begin > covered) return false;
    covered = std::max(covered, regionEnd);
    return covered < end;
  });
  return covered >= end;
}

std::string rangeCoverage(uint64_t base, uint64_t size) {
  const auto end = base + size;
  uint64_t covered = base;
  std::string fault;
  forEachRegion(base, [&](uint64_t begin, uint64_t regionEnd, vm_prot_t protection, auto share) {
    if (regionEnd <= base) return true;
    if (begin >= end) return false;
    if (protection != VM_PROT_NONE || (share != SM_PRIVATE && share != SM_EMPTY)) {
      fault = gemstone::hexAddress(begin) + "-" + gemstone::hexAddress(regionEnd) + " prot=" + std::to_string(protection)
              + " share=" + std::to_string(share);
      return false;
    }
    if (begin > covered) {
      fault = "a gap before " + gemstone::hexAddress(begin);
      return false;
    }
    covered = std::max(covered, regionEnd);
    return covered < end;
  });
  if (!fault.empty()) return fault;
  return covered >= end ? "" : "a gap at " + gemstone::hexAddress(covered);
}

uint64_t virtualBytes() {
  task_vm_info_data_t info;
  mach_msg_type_number_t count = TASK_VM_INFO_COUNT;
  if (task_info(mach_task_self(), TASK_VM_INFO, (task_info_t)&info, &count) != KERN_SUCCESS) return 0;
  return info.virtual_size;
}

uint64_t processIncarnation() {
  proc_bsdinfo info;
  if (proc_pidinfo(getpid(), PROC_PIDTBSDINFO, 0, &info, PROC_PIDTBSDINFO_SIZE) != PROC_PIDTBSDINFO_SIZE) return 0;
  return static_cast<uint64_t>(info.pbi_start_tvsec) * 1000000 + info.pbi_start_tvusec;
}

std::string executablePath() {
  std::array<char, 4096> path{};
  auto size = static_cast<uint32_t>(path.size());
  if (_NSGetExecutablePath(path.data(), &size) != 0) return {};
  return path.data();
}

size_t readableExtent(uintptr_t address, size_t size) {
  const auto page = static_cast<uintptr_t>(pageSize());
  constexpr size_t batch = 256;
  size_t extent = 0;
  while (extent < size) {
    const auto at = address + extent;
    const auto first = at - (at % page);
    const auto pages = std::min(batch, (size - extent + (at % page) + page - 1) / page);
    std::array<uint8_t, batch> sink{};
    for (size_t index = 0; index < pages; ++index) {
      const auto from = index == 0 ? at : first + (index * page);
      mach_vm_size_t copied = 0;
      const kern_return_t result =
          mach_vm_read_overwrite(mach_task_self(), from, 1, reinterpret_cast<mach_vm_address_t>(sink.data() + index), &copied);
      if (result != KERN_SUCCESS) return std::min(size, index == 0 ? extent : first + (index * page) - address);
    }
    extent = std::min(size, first + (pages * page) - address);
  }
  return size;
}

std::vector<MemoryRange> writableRanges() {
  std::vector<MemoryRange> ranges;
  forEachRegion(0, [&](uint64_t begin, uint64_t end, vm_prot_t protection, auto) {
    if ((protection & VM_PROT_WRITE) != 0) {
      if (!ranges.empty() && ranges.back().end == begin) ranges.back().end = end;
      else ranges.push_back({.begin = static_cast<uintptr_t>(begin), .end = static_cast<uintptr_t>(end)});
    }
    return true;
  });
  return ranges;
}

size_t threadCount() {
  thread_act_array_t threads = nullptr;
  mach_msg_type_number_t count = 0;
  if (task_threads(mach_task_self(), &threads, &count) != KERN_SUCCESS) return 0;
  vm_deallocate(mach_task_self(), reinterpret_cast<vm_address_t>(threads), count * sizeof(thread_t));
  return count;
}

std::vector<std::string> loadedImages() {
  std::vector<std::string> images;
  const uint32_t count = _dyld_image_count();
  for (uint32_t index = 0; index < count; ++index)
    if (const char *name = _dyld_get_image_name(index)) images.emplace_back(name);
  return images;
}

} // namespace gemstone::platform
