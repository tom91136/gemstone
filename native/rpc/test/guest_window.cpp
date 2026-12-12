#include "../guest_window.hpp"

#include <cstdint>
#include <cstdlib>
#include <vector>

#include <unistd.h>

#include <catch2/catch_test_macros.hpp>

#include <gemstone/platform.hpp>

#include <address_layout.hpp>
#include <sys/mman.h>
#include <sys/resource.h>
#include <sys/types.h>
#include <sys/wait.h>

using gemstone::guest_window::Outcome;
using gemstone::guest_window::reserve;
using gemstone::platform::mapRange;
using gemstone::platform::unmapRange;

namespace {

constexpr uint64_t Size = uint64_t{1} << 30;

uint64_t page() { return gemstone::platform::pageSize(); }

uint64_t freeRange(uint64_t size) {
  void *found = mmap(nullptr, size, PROT_NONE, MAP_PRIVATE | MAP_ANONYMOUS, -1, 0);
  REQUIRE((found != MAP_FAILED));
  REQUIRE((munmap(found, size) == 0));
  return reinterpret_cast<uint64_t>(found);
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
  CHECK(!mapRange(base + page(), page(), PROT_READ));
  const auto second = reserve(base, Size);
  REQUIRE(second);
  CHECK((second.outcome == Outcome::AlreadyReserved));
  unmapRange(base, Size);
}

TEST_CASE("a range with a foreign mapping inside is refused and the message names the conflict", "[rpc][guest_window]") {
  const auto base = freeRange(Size);
  REQUIRE(mapRange(base + (Size / 2), page(), PROT_READ | PROT_WRITE));
  const auto result = reserve(base, Size);
  CHECK(!result);
  CHECK(result.error.contains("already mapped"));
  CHECK(!mapped(base));
  unmapRange(base + (Size / 2), page());
}

TEST_CASE("a readable mapping covering the range is not mistaken for a reservation", "[rpc][guest_window]") {
  const auto base = freeRange(Size);
  REQUIRE(mapRange(base, Size, PROT_READ));
  CHECK(!reserve(base, Size));
  unmapRange(base, Size);
}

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

TEST_CASE("the layout range is reserved or unreachable and forked children keep that", "[rpc][guest_window]") {
  const auto &layout = gemstone::guest_window::reserveLayout();
  REQUIRE(layout);
  const auto base = gemstone::address::ReservedBase;
  const auto limit = gemstone::address::ReservedLimit;
  CHECK(!mapRange(base + page(), page(), PROT_READ));
  CHECK(!mapRange(limit - page(), page(), PROT_READ));
  const pid_t child = fork();
  REQUIRE((child >= 0));
  if (child == 0) {
    const auto &inherited = gemstone::guest_window::reserveLayout();
    const auto again = reserve(base, limit - base);
    _exit(inherited && again && !mapRange(base + page(), page(), PROT_READ) ? 0 : 1);
  }
  int status = 0;
  REQUIRE((waitpid(child, &status, 0) == child));
  CHECK((WIFEXITED(status) && WEXITSTATUS(status) == 0));
}

TEST_CASE("neither malloc nor an unhinted mmap hands out the layout range", "[rpc][guest_window]") {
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
    void *mapping = mmap(nullptr, uint64_t{1} << 24, PROT_READ, MAP_PRIVATE | MAP_ANONYMOUS, -1, 0);
    REQUIRE((mapping != MAP_FAILED));
    CHECK(!inside(mapping));
    munmap(mapping, uint64_t{1} << 24);
  }
  for (void *block : blocks)
    free(block);
}
