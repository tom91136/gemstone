#include <algorithm>
#include <array>
#include <cerrno>
#include <charconv>
#include <cstddef>
#include <cstdint>
#include <cstdio>
#include <cstring>
#include <fstream>
#include <memory>
#include <string>
#include <string_view>
#include <system_error>
#include <utility>
#include <vector>

#include <dirent.h>
#include <link.h>
#include <unistd.h>

#include "gemstone/platform.hpp"

#include "process_identity.hpp"
#include <sys/mman.h>
#include <sys/resource.h>
#include <sys/uio.h>

namespace gemstone::platform {
namespace {

constexpr int ReserveFlags = MAP_PRIVATE | MAP_ANONYMOUS | MAP_NORESERVE | MAP_FIXED_NOREPLACE;

struct Mapping {
  uint64_t begin = 0;
  uint64_t end = 0;
  std::string line;
  bool none = false;
  bool writable = false;
};

bool parse(const std::string &line, Mapping &mapping) {
  const std::string_view text = line;
  const auto dash = text.find('-');
  const auto space = text.find(' ');
  if (dash == std::string_view::npos || space == std::string_view::npos || dash > space) return false;
  const char *const start = line.data();
  const auto first = std::from_chars(start, start + dash, mapping.begin, 16);
  const auto second = std::from_chars(start + dash + 1, start + space, mapping.end, 16);
  if (first.ec != std::errc{} || second.ec != std::errc{}) return false;
  mapping.none = text.substr(space + 1, 4) == "---p";
  mapping.writable = text.substr(space + 1, 4).contains('w');
  mapping.line = line;
  return true;
}

// True when a limit on the address space, rather than the task's address limit, is what refuses one more page.
bool limitedByAddressSpace(uint64_t page) {
  rlimit limit{};
  if (getrlimit(RLIMIT_AS, &limit) != 0 || limit.rlim_cur == RLIM_INFINITY) return false;
  return virtualBytes() + page > limit.rlim_cur;
}

} // namespace

ReserveResult reserveRange(uint64_t base, uint64_t size) {
  if (base % allocationGranularity() != 0 || size % allocationGranularity() != 0)
    return {.outcome = ReserveOutcome::Failed, .error = "the range is not at the allocation granularity"};
  void *const found = mmap(reinterpret_cast<void *>(base), size, PROT_NONE, ReserveFlags, -1, 0);
  if (found != MAP_FAILED) {
    if (reinterpret_cast<uint64_t>(found) == base) return {};
    munmap(found, size);
    return {.outcome = ReserveOutcome::Failed, .error = "the kernel ignores MAP_FIXED_NOREPLACE"};
  }
  const int code = errno;
  if (code == EEXIST) return {.outcome = ReserveOutcome::Occupied, .error = {}};
  if (code == ENOMEM) {
    void *const probe = mmap(reinterpret_cast<void *>(base), pageSize(), PROT_NONE, ReserveFlags, -1, 0);
    if (probe != MAP_FAILED) {
      munmap(probe, pageSize());
      return {.outcome = ReserveOutcome::Limited, .error = std::strerror(code)};
    }
    if (errno == ENOMEM && !limitedByAddressSpace(pageSize())) return {.outcome = ReserveOutcome::Unreachable, .error = {}};
    return {.outcome = ReserveOutcome::Failed, .error = std::strerror(errno)};
  }
  return {.outcome = ReserveOutcome::Failed, .error = std::strerror(code)};
}

bool mapRange(uint64_t base, uint64_t size, Protection protection) {
  if (size == 0 || base % allocationGranularity() != 0 || size % allocationGranularity() != 0) return false;
  int native = PROT_NONE;
  switch (protection) {
    case Protection::None: native = PROT_NONE; break;
    case Protection::Read: native = PROT_READ; break;
    case Protection::Write: native = PROT_WRITE; break;
    case Protection::ReadWrite: native = PROT_READ | PROT_WRITE; break;
    case Protection::Execute: native = PROT_EXEC; break;
  }
  void *const found = mmap(reinterpret_cast<void *>(base), size, native, ReserveFlags, -1, 0);
  if (found == MAP_FAILED) return false;
  if (reinterpret_cast<uint64_t>(found) == base) return true;
  munmap(found, size);
  return false;
}

bool commitRange(uint64_t base, uint64_t size, Protection protection) {
  int native = PROT_NONE;
  switch (protection) {
    case Protection::None: native = PROT_NONE; break;
    case Protection::Read: native = PROT_READ; break;
    case Protection::Write: native = PROT_WRITE; break;
    case Protection::ReadWrite: native = PROT_READ | PROT_WRITE; break;
    case Protection::Execute: native = PROT_EXEC; break;
  }
  return mprotect(reinterpret_cast<void *>(base), size, native) == 0;
}

void unmapRange(uint64_t base, uint64_t size) {
  if (size == 0 || base % allocationGranularity() != 0) return;
  const auto rounded = (size + allocationGranularity() - 1) / allocationGranularity() * allocationGranularity();
  munmap(reinterpret_cast<void *>(base), rounded);
}

bool rangeMapped(uint64_t base, uint64_t size) {
  std::ifstream maps("/proc/self/maps");
  const auto end = base + size;
  uint64_t covered = base;
  std::string line;
  while (covered < end && std::getline(maps, line)) {
    Mapping mapping;
    if (!parse(line, mapping) || mapping.end <= covered) continue;
    if (mapping.begin > covered) return false;
    covered = std::max(covered, mapping.end);
  }
  return covered >= end;
}

std::string rangeCoverage(uint64_t base, uint64_t size) {
  std::ifstream maps("/proc/self/maps");
  if (!maps) return "cannot read /proc/self/maps";
  const auto end = base + size;
  uint64_t covered = base;
  std::string line;
  while (std::getline(maps, line)) {
    Mapping mapping;
    if (!parse(line, mapping) || mapping.end <= base) continue;
    if (mapping.begin >= end) break;
    if (!mapping.none) return line;
    if (mapping.begin > covered) return "a gap before " + line;
    covered = std::max(covered, mapping.end);
  }
  char hex[24];
  std::snprintf(hex, sizeof(hex), "0x%llx", static_cast<unsigned long long>(covered));
  return covered >= end ? "" : "a gap at " + std::string(hex);
}

uint64_t virtualBytes() {
  std::ifstream statm("/proc/self/statm");
  uint64_t pages = 0;
  statm >> pages;
  return pages * pageSize();
}

uint64_t processIncarnation() {
  const auto close = [](std::FILE *file) { std::fclose(file); };
  const std::unique_ptr<std::FILE, decltype(close)> stat(std::fopen("/proc/self/stat", "r"), close);
  if (!stat) return 0;
  std::array<char, 4096> text{};
  if (!std::fgets(text.data(), static_cast<int>(text.size()), stat.get())) return 0;
  return gemstone::execution::detail::processStartTime(text.data());
}

std::string executablePath() {
  std::array<char, 4096> path{};
  const auto length = readlink("/proc/self/exe", path.data(), path.size() - 1);
  return length > 0 ? std::string(path.data(), static_cast<size_t>(length)) : std::string();
}

size_t readableExtent(uintptr_t address, size_t size) {
  const auto page = static_cast<uintptr_t>(pageSize());
  constexpr size_t batch = 256;
  size_t extent = 0;
  while (extent < size) {
    const auto at = address + extent;
    const auto first = at - (at % page);
    const auto pages = std::min(batch, (size - extent + (at % page) + page - 1) / page);
    std::array<iovec, batch> remote{};
    std::array<uint8_t, batch> sink{};
    for (size_t index = 0; index < pages; ++index)
      remote[index] = {.iov_base = reinterpret_cast<void *>(index == 0 ? at : first + (index * page)), .iov_len = 1};
    const iovec local{.iov_base = sink.data(), .iov_len = pages};
    const auto copied = process_vm_readv(getpid(), &local, 1, remote.data(), pages, 0);
    if (copied < 0 && errno != EFAULT) return size;
    const auto readable = copied < 0 ? size_t{0} : static_cast<size_t>(copied);
    if (readable < pages) return std::min(size, readable == 0 ? extent : first + (readable * page) - address);
    extent = std::min(size, first + (pages * page) - address);
  }
  return size;
}

std::vector<MemoryRange> writableRanges() {
  std::vector<MemoryRange> ranges;
  std::ifstream maps("/proc/self/maps");
  std::string line;
  while (std::getline(maps, line)) {
    Mapping mapping;
    if (!parse(line, mapping) || !mapping.writable) continue;
    if (!ranges.empty() && ranges.back().end == mapping.begin) ranges.back().end = mapping.end;
    else ranges.push_back({.begin = mapping.begin, .end = mapping.end});
  }
  return ranges;
}

size_t threadCount() {
  struct CloseDirectory {
    void operator()(DIR *directory) const noexcept { closedir(directory); }
  };
  const std::unique_ptr<DIR, CloseDirectory> directory(opendir("/proc/self/task"));
  if (!directory) return 0;
  size_t count = 0;
  while (const auto *entry = readdir(directory.get()))
    if (entry->d_name[0] != '.') ++count;
  return count;
}

std::vector<std::string> loadedImages() {
  std::vector<std::string> images;
  dl_iterate_phdr(
      [](dl_phdr_info *info, size_t, void *data) {
        if (info->dlpi_name && *info->dlpi_name) static_cast<std::vector<std::string> *>(data)->emplace_back(info->dlpi_name);
        return 0;
      },
      &images);
  return images;
}

} // namespace gemstone::platform
