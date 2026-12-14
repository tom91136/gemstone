#include "guest_window.hpp"

#include <cstdint>
#include <cstdio>
#include <string>
#include <utility>

#include <gemstone/platform.hpp>

#include <address_layout.hpp>

namespace gemstone::guest_window {
namespace {

std::string hex(uint64_t value) {
  char buffer[24];
  std::snprintf(buffer, sizeof(buffer), "0x%llx", static_cast<unsigned long long>(value));
  return buffer;
}

std::string describe(uint64_t base, uint64_t size) { return "guest address range [" + hex(base) + ", " + hex(base + size) + ")"; }

Reservation failure(std::string message) { return {.outcome = Outcome::Reserved, .error = std::move(message)}; }

} // namespace

Reservation reserve(uint64_t base, uint64_t size) {
  const auto result = platform::reserveRange(base, size);
  switch (result.outcome) {
    case platform::ReserveOutcome::Reserved: return {.outcome = Outcome::Reserved, .error = {}};
    case platform::ReserveOutcome::Occupied: {
      const auto fault = platform::rangeCoverage(base, size);
      if (fault.empty()) return {.outcome = Outcome::AlreadyReserved, .error = {}};
      return failure(describe(base, size) + " is already mapped in this process: " + fault);
    }
    case platform::ReserveOutcome::Unreachable: return {.outcome = Outcome::Unreachable, .error = {}};
    case platform::ReserveOutcome::Limited:
    case platform::ReserveOutcome::Failed:
      return failure(describe(base, size) + " cannot be reserved: " + result.error + " (" + platform::addressSpaceLimit() + ")");
  }
  return failure(describe(base, size) + " cannot be reserved");
}

const Reservation &reserveLayout() {
  static const Reservation result = reserve(address::ReservedBase, address::ReservedLimit - address::ReservedBase);
  return result;
}

} // namespace gemstone::guest_window
