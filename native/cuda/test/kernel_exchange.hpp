#pragma once

#include <cstdint>
#include <cstring>
#include <vector>

#include <catch2/catch_test_macros.hpp>
#include <cuda.h>

#include "../../rpc/test/rpc_fixture.hpp"

namespace gemstone_test {

inline constexpr const char *kernelSource =
    ".version 8.0\n"
    ".target sm_90\n"
    ".address_size 64\n"
    ".visible .entry read_word(.param .u64 .ptr .global address, .param .u64 .ptr .global output) {\n"
    "  .reg .u64 %rd<3>;\n"
    "  .reg .u32 %r<2>;\n"
    "  ld.param.u64 %rd0, [address];\n"
    "  ld.param.u64 %rd1, [output];\n"
    "  ld.global.u32 %r0, [%rd0];\n"
    "  st.global.u32 [%rd1], %r0;\n"
    "  ret;\n"
    "}\n";

/** The fixture kernel checks that it reads `expected` through a pointer stored in `shared`, and writes `written` into `shared`. */
inline void kernelExchange(gemstone_test::RpcFixture &fixture, CUdeviceptr shared, uint32_t expected, size_t offset, uint32_t written) {
  fixture.kernelMetadata(
      16, 2, {{.width = 8, .offset = 0, .kind = 2, .containsPointers = 0}, {.width = 8, .offset = 8, .kind = 2, .containsPointers = 0}});
  fixture.expectAllocationArguments({{.alias = 0, .offset = 0}, {.alias = 1, .offset = 0}});
  std::vector<uint8_t> bytes(sizeof(written));
  std::memcpy(bytes.data(), &written, sizeof(written));
  fixture.writeAllocationArgument(0, offset, bytes);
  fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = 0, .geometryOnly = true});
  CUdeviceptr table = 0;
  REQUIRE(cuMemAlloc(&table, sizeof(shared)) == CUDA_SUCCESS);
  REQUIRE(cuMemcpyHtoD(table, &shared, sizeof(shared)) == CUDA_SUCCESS);
  fixture.expectIndirectInput(reinterpret_cast<const void *>(table), expected);
  CUmodule module = nullptr;
  CUfunction function = nullptr;
  REQUIRE(cuModuleLoadData(&module, kernelSource) == CUDA_SUCCESS);
  REQUIRE(cuModuleGetFunction(&function, module, "read_word") == CUDA_SUCCESS);
  CUdeviceptr output = 0;
  REQUIRE(cuMemAlloc(&output, sizeof(uint32_t)) == CUDA_SUCCESS);
  CUdeviceptr address = shared;
  void *arguments[] = {&address, &output};
  REQUIRE(cuLaunchKernel(function, 1, 1, 1, 1, 1, 1, 0, nullptr, arguments, nullptr) == CUDA_SUCCESS);
  REQUIRE(cuCtxSynchronize() == CUDA_SUCCESS);
  REQUIRE(cuMemFree(output) == CUDA_SUCCESS);
  REQUIRE(cuMemFree(table) == CUDA_SUCCESS);
  REQUIRE(cuModuleUnload(module) == CUDA_SUCCESS);
}

} // namespace gemstone_test
