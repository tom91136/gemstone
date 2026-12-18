#include <cstddef>
#include <cstdint>

#include <catch2/catch_test_macros.hpp>

#include <gemstone/platform.hpp>

TEST_CASE("a shared section maps into two reserved ranges and shares its bytes") {
  const size_t size = 2 * gemstone::platform::allocationGranularity();
  const auto first = gemstone::platform::reserveAny(size);
  REQUIRE(first != 0);
  const auto second = gemstone::platform::reserveAny(size);
  REQUIRE(second != 0);
  REQUIRE(first != second);
  const auto section = gemstone::platform::createSharedMemory("platform-memory", size);
  REQUIRE(section != gemstone::platform::InvalidSharedMemory);
  REQUIRE(gemstone::platform::mapSharedMemory(section, first, size, 0, gemstone::platform::Protection::ReadWrite));
  REQUIRE(gemstone::platform::mapSharedMemory(section, second, size, 0, gemstone::platform::Protection::ReadWrite));
  *reinterpret_cast<uint32_t *>(first) = 0x1234abcdU; // NOLINT(clang-analyzer-core.NullDereference)
  CHECK(*reinterpret_cast<uint32_t *>(second) == 0x1234abcdU);
  gemstone::platform::unmapRange(first, size);
  gemstone::platform::unmapRange(second, size);
  gemstone::platform::closeSharedMemory(section);
}
