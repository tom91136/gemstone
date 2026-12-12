#pragma once

#include <cstddef>
#include <cstdint>
#include <string>

namespace gemstone::platform {

enum class ReserveOutcome { Reserved, Occupied, Unreachable, Limited, Failed };

struct ReserveResult {
  ReserveOutcome outcome = ReserveOutcome::Reserved;
  std::string error;
};

// Host page size in bytes.
size_t pageSize();

// Reserves [base, base + size) with no access for the rest of the process, never replacing an existing mapping.
ReserveResult reserveRange(uint64_t base, uint64_t size);

// Maps [base, base + size) with the given protection without replacing anything; leaves it mapped on success.
bool mapRange(uint64_t base, uint64_t size, int protection);

// Removes a mapping made by mapRange or reserveRange.
void unmapRange(uint64_t base, uint64_t size);

// True when [base, base + size) is entirely mapped.
bool rangeMapped(uint64_t base, uint64_t size);

// Description of the first mapping in the range that is not a private no-access mapping, or of a gap before one;
// empty when the range is covered end to end by private no-access mappings.
std::string rangeCoverage(uint64_t base, uint64_t size);

// Bytes of address space mapped by this process.
uint64_t virtualBytes();

// Stable within one process and different after pid reuse; 0 when unavailable.
uint64_t processIncarnation();

// Bytes readable from address, at most size.
size_t readableExtent(uintptr_t address, size_t size);

// Stream socket, close-on-exec and non-blocking.
int createStreamSocket(int family);

// Per-socket settings for an accepted connection.
void configureSocket(int socket);

// send that never raises SIGPIPE.
ptrdiff_t sendNoSignal(int socket, const void *data, size_t size);

// Threads in this process.
size_t threadCount();

} // namespace gemstone::platform
