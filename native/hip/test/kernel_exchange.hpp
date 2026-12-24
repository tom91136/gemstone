#pragma once

#include <cstdint>
#include <vector>

#include <catch2/catch_test_macros.hpp>
#include <hip/hip_runtime_api.h>

#include <gemstone/bytes.hpp>

#include "../../hsa/test/code_object_fixture.hpp"
#include "../../rpc/test/rpc_fixture.hpp"

namespace gemstone_test {

inline void describeKernel(gemstone_test::RpcFixture &fixture) {
  fixture.kernelMetadata(88, 2,
                         {{.width = 8, .offset = 0, .kind = 2, .containsPointers = 0},
                          {.width = 4, .offset = 8, .kind = 1, .containsPointers = 1},
                          {.width = 4, .offset = 16, .kind = 1, .containsPointers = 1},
                          {.width = 4, .offset = 20, .kind = 1, .containsPointers = 1},
                          {.width = 4, .offset = 24, .kind = 1, .containsPointers = 1},
                          {.width = 2, .offset = 28, .kind = 1, .containsPointers = 1},
                          {.width = 2, .offset = 30, .kind = 1, .containsPointers = 1},
                          {.width = 2, .offset = 32, .kind = 1, .containsPointers = 1},
                          {.width = 2, .offset = 34, .kind = 1, .containsPointers = 1},
                          {.width = 2, .offset = 36, .kind = 1, .containsPointers = 1},
                          {.width = 2, .offset = 38, .kind = 1, .containsPointers = 1},
                          {.width = 2, .offset = 80, .kind = 1, .containsPointers = 1}});
}

/** The fixture kernel checks that it reads `expected` through a pointer stored in the mapping, and writes `seed` to `output`. */
inline void kernelExchange(gemstone_test::RpcFixture &fixture, uint32_t *shared, uint32_t expected, uint32_t *output, uint32_t seed) {
  uint32_t **table = nullptr;
  REQUIRE((hipMalloc(&table, sizeof(shared)) == hipSuccess));
  REQUIRE((hipMemcpy(table, &shared, sizeof(shared), hipMemcpyHostToDevice) == hipSuccess));
  fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = seed});
  std::vector<uint8_t> implicit(76, 0);
  gemstone::writeNative<uint32_t>(implicit.data(), 4, 1);
  gemstone::writeNative<uint32_t>(implicit.data(), 8, 1);
  gemstone::writeNative<uint32_t>(implicit.data(), 12, 1);
  gemstone::writeNative<uint16_t>(implicit.data(), 16, 1);
  gemstone::writeNative<uint16_t>(implicit.data(), 18, 1);
  gemstone::writeNative<uint16_t>(implicit.data(), 20, 1);
  gemstone::writeNative<uint16_t>(implicit.data(), 68, 1);
  fixture.expectTrailingArguments(implicit);
  fixture.expectIndirectInput(table, expected);
  const auto image = gemstone::hsa::test::codeObjectFixture(1, true, true);
  hipModule_t module = nullptr;
  hipFunction_t function = nullptr;
  REQUIRE((hipModuleLoadData(&module, image.data()) == hipSuccess));
  REQUIRE((hipModuleGetFunction(&function, module, "add") == hipSuccess));
  void *arguments[] = {&output, &seed};
  REQUIRE((hipModuleLaunchKernel(function, 1, 1, 1, 1, 1, 1, 0, nullptr, arguments, nullptr) == hipSuccess));
  REQUIRE((hipDeviceSynchronize() == hipSuccess));
  REQUIRE((hipModuleUnload(module) == hipSuccess));
  REQUIRE((hipFree(table) == hipSuccess));
}

} // namespace gemstone_test
