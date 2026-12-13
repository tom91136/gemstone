#include "relocations.hpp"

#include <cstdint>
#include <vector>

#include <catch2/catch_test_macros.hpp>

using gemstone::execution::AllocationExtents;

TEST_CASE("Allocation extents classify a pointer inside, at the end of, and outside an allocation", "[relocations]") {
  AllocationExtents const extents({
      {.base = 0x4000, .end = 0x4100, .id = 3},
      {.base = 0x1000, .end = 0x2000, .id = 1},
  });
  uint64_t allocation = 0;
  uint64_t offset = 0;

  CHECK(extents.classify(0x1000, allocation, offset));
  CHECK(allocation == 1);
  CHECK(offset == 0);

  CHECK(extents.classify(0x1234, allocation, offset));
  CHECK(allocation == 1);
  CHECK(offset == 0x234);

  CHECK(extents.classify(0x2000, allocation, offset));
  CHECK(allocation == 1);
  CHECK(offset == 0x1000);

  CHECK(extents.classify(0x4100, allocation, offset));
  CHECK(allocation == 3);
  CHECK(offset == 0x100);

  allocation = 7;
  offset = 7;
  CHECK_FALSE(extents.classify(0x0fff, allocation, offset));
  CHECK_FALSE(extents.classify(0x3000, allocation, offset));
  CHECK_FALSE(extents.classify(0x4101, allocation, offset));
  CHECK(allocation == 7);
  CHECK(offset == 7);
}

TEST_CASE("Allocation extents give a boundary pointer to the allocation that contains it", "[relocations]") {
  AllocationExtents const extents({
      {.base = 0x2000, .end = 0x3000, .id = 2},
      {.base = 0x1000, .end = 0x2000, .id = 1},
  });
  uint64_t allocation = 0;
  uint64_t offset = 0;
  CHECK(extents.classify(0x2000, allocation, offset));
  CHECK(allocation == 2);
  CHECK(offset == 0);
}

TEST_CASE("Allocation extents report their range and reject every pointer when empty", "[relocations]") {
  AllocationExtents const extents({
      {.base = 0x10000, .end = 0x11000, .id = 9},
      {.base = 0x1000, .end = 0x1800, .id = 4},
  });
  CHECK(extents.low() == 0x1000);
  CHECK(extents.high() == 0x11000);

  AllocationExtents const none({});
  uint64_t allocation = 0;
  uint64_t offset = 0;
  CHECK(none.empty());
  CHECK_FALSE(none.classify(0x1000, allocation, offset));
}
