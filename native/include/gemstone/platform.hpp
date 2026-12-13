#pragma once

#include <cstddef>
#include <cstdint>
#include <string>
#include <vector>

namespace gemstone::platform {

enum class ReserveOutcome { Reserved, Occupied, Unreachable, Limited, Failed };

struct ReserveResult {
  ReserveOutcome outcome = ReserveOutcome::Reserved;
  std::string error;
};

size_t pageSize();
ReserveResult reserveRange(uint64_t base, uint64_t size);
bool mapRange(uint64_t base, uint64_t size, int protection);
void unmapRange(uint64_t base, uint64_t size);
bool rangeMapped(uint64_t base, uint64_t size);
std::string rangeCoverage(uint64_t base, uint64_t size);
uint64_t virtualBytes();
uint64_t processIncarnation();
std::string executablePath();
size_t readableExtent(uintptr_t address, size_t size);
int createStreamSocket(int family);
void configureSocket(int socket);
ptrdiff_t sendNoSignal(int socket, const void *data, size_t size);
size_t threadCount();
std::vector<std::string> loadedImages();

} // namespace gemstone::platform
