#include "../guest_window.hpp"

#include <cstdint>
#include <cstdlib>
#include <vector>

#include <catch2/catch_test_macros.hpp>

#include <gemstone/platform.hpp>

#include <address_layout.hpp>

#ifdef _WIN32
  #include <gemstone/test_support.hpp>
#else
  #include <unistd.h>

  #include <sys/resource.h>
  #include <sys/types.h>
  #include <sys/wait.h>
#endif

using gemstone::guest_window::Outcome;
using gemstone::guest_window::reserve;
using gemstone::platform::mapRange;
using gemstone::platform::Protection;
using gemstone::platform::unmapRange;

namespace {

constexpr uint64_t Size = uint64_t{1} << 30;

uint64_t page() { return gemstone::platform::pageSize(); }

uint64_t freeRange(uint64_t size) {
  const auto found = gemstone::platform::reserveAny(size);
  REQUIRE((found != 0));
  unmapRange(found, size);
  return found;
}

bool mapped(uint64_t address) { return gemstone::platform::rangeMapped(address, page()); }

} // namespace

TEST_CASE("a free range is reserved so the host cannot map it, and reserving again is idempotent", "[rpc][guest_window]") {
  const auto base = freeRange(Size);
  const auto first = reserve(base, Size);
  REQUIRE(first);
  CHECK((first.outcome == Outcome::Reserved));
  CHECK(mapped(base));
  CHECK(mapped(base + Size - page()));
  CHECK(!mapRange(base + gemstone::platform::allocationGranularity(), gemstone::platform::allocationGranularity(), Protection::Read));
  const auto second = reserve(base, Size);
  REQUIRE(second);
  CHECK((second.outcome == Outcome::AlreadyReserved));
  unmapRange(base, Size);
}

TEST_CASE("a reservation rounded up to the granularity is released by the size that was asked for", "[rpc][guest_window]") {
  const auto size = gemstone::platform::allocationGranularity() + 1;
  const auto base = gemstone::platform::reserveAny(size);
  REQUIRE((base != 0));
  CHECK(mapped(base));
  unmapRange(base, size);
  CHECK(!mapped(base));
}

TEST_CASE("a reservation below the allocation granularity is refused at its base", "[rpc][guest_window]") {
  const auto base = freeRange(Size);
  const auto result = reserve(base + 1, Size);
  CHECK(!result);
  CHECK(result.error.contains("granularity"));
  CHECK(!mapped(base + 1));
  unmapRange(base, Size);
}

TEST_CASE("mappings and unmappings are whole allocations at the platform granularity", "[rpc][guest_window]") {
  const auto granularity = gemstone::platform::allocationGranularity();
  const auto base = freeRange(4 * granularity);
  CHECK(!mapRange(base + (granularity / 2), granularity, Protection::Read));
  REQUIRE(mapRange(base, 2 * granularity, Protection::ReadWrite));
  unmapRange(base + 1, granularity);
  CHECK(mapped(base));
  unmapRange(base, 2 * granularity);
  CHECK(!mapped(base));
}

TEST_CASE("a range with a foreign mapping inside is refused and the message names the conflict", "[rpc][guest_window]") {
  const auto base = freeRange(Size);
  const auto granularity = gemstone::platform::allocationGranularity();
  REQUIRE(mapRange(base + (Size / 2), granularity, Protection::ReadWrite));
  const auto result = reserve(base, Size);
  CHECK(!result);
  CHECK(result.error.contains("already mapped"));
  CHECK(!mapped(base));
  unmapRange(base + (Size / 2), granularity);
}

TEST_CASE("a readable mapping covering the range is not mistaken for a reservation", "[rpc][guest_window]") {
  const auto base = freeRange(Size);
  REQUIRE(mapRange(base, Size, Protection::Read));
  CHECK(!reserve(base, Size));
  unmapRange(base, Size);
}

#ifndef _WIN32
TEST_CASE("an address-space limit that blocks the reservation is a failure, not an unreachable range", "[rpc][guest_window]") {
  const auto base = freeRange(uint64_t{1} << 34);
  const pid_t child = fork();
  REQUIRE((child >= 0));
  if (child == 0) {
    const rlimit limit{.rlim_cur = gemstone::platform::virtualBytes() + (uint64_t{64} << 20), .rlim_max = RLIM_INFINITY};
    if (setrlimit(RLIMIT_AS, &limit) != 0) _exit(10);
    const auto result = reserve(base, uint64_t{1} << 34);
    if (result || result.outcome == Outcome::Unreachable) _exit(11);
    if (!result.error.contains("RLIMIT_AS")) _exit(12);
    _exit(0);
  }
  int status = 0;
  REQUIRE((waitpid(child, &status, 0) == child));
  CHECK((WIFEXITED(status) && WEXITSTATUS(status) == 0));
}
#endif

TEST_CASE("a range beyond the task's address limit is unreachable", "[rpc][guest_window]") {
  const auto result = reserve(uint64_t{1} << 63, Size);
  REQUIRE(result);
  CHECK((result.outcome == Outcome::Unreachable));
}

#if defined(__APPLE__) && defined(__arm64__)
TEST_CASE("the Darwin layout range is reserved, not merely unreachable", "[rpc][guest_window]") {
  const auto &layout = gemstone::guest_window::reserveLayout();
  REQUIRE(layout);
  CHECK((layout.outcome == Outcome::Reserved || layout.outcome == Outcome::AlreadyReserved));
}
#endif

TEST_CASE("the layout range is reserved and another process reserves it too", "[rpc][guest_window]") {
  const auto &layout = gemstone::guest_window::reserveLayout();
  REQUIRE(layout);
  const auto base = gemstone::address::ReservedBase;
  const auto limit = gemstone::address::ReservedLimit;
  CHECK(!mapRange(base + gemstone::platform::allocationGranularity(), gemstone::platform::allocationGranularity(), Protection::Read));
  CHECK(!mapRange(limit - gemstone::platform::allocationGranularity(), gemstone::platform::allocationGranularity(), Protection::Read));
#ifdef _WIN32
  CHECK((gemstone_test::runChildProcess({"guest-window"}).status == 0));
#else
  const pid_t child = fork();
  REQUIRE((child >= 0));
  if (child == 0) {
    const auto &inherited = gemstone::guest_window::reserveLayout();
    const auto again = reserve(base, limit - base);
    _exit(inherited && again
                  && !mapRange(base + gemstone::platform::allocationGranularity(), gemstone::platform::allocationGranularity(),
                               Protection::Read)
              ? 0
              : 1);
  }
  int status = 0;
  REQUIRE((waitpid(child, &status, 0) == child));
  CHECK((WIFEXITED(status) && WEXITSTATUS(status) == 0));
#endif
}

TEST_CASE("neither malloc nor an unhinted mapping hands out the layout range", "[rpc][guest_window]") {
  REQUIRE(gemstone::guest_window::reserveLayout());
  const auto inside = [](const void *pointer) {
    const auto address = reinterpret_cast<uint64_t>(pointer);
    return address >= gemstone::address::ReservedBase && address < gemstone::address::ReservedLimit;
  };
  std::vector<void *> blocks;
  for (int index = 0; index < 256; ++index) {
    void *block = malloc(uint64_t{1} << 22);
    REQUIRE((block != nullptr));
    CHECK(!inside(block));
    blocks.push_back(block);
    const auto mapping = gemstone::platform::reserveAny(uint64_t{1} << 24);
    REQUIRE((mapping != 0));
    CHECK(!inside(reinterpret_cast<void *>(mapping)));
    unmapRange(mapping, uint64_t{1} << 24);
  }
  for (void *block : blocks)
    free(block);
}
