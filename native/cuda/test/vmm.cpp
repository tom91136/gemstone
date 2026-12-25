#include <cstddef>
#include <cstdint>
#include <cstring>
#include <string>
#include <vector>

#ifdef __linux__
  #include <unistd.h>
#endif

#include <catch2/catch_test_macros.hpp>
#include <cuda.h>

#include <gemstone/test_support.hpp>

#include "../../rpc/test/rpc_fixture.hpp"
#include <environment_keys.hpp>

extern "C" CUresult cuCtxCreate_v2(CUcontext *context, unsigned flags, CUdevice device);

namespace {

gemstone_test::RpcFixture fixture;
const std::string Endpoint = fixture.endpoint();
const gemstone_test::Environment RpcEndpoint(gemstone::environment::RpcEndpoint, Endpoint.c_str());
const gemstone_test::Environment RpcClient(gemstone::environment::RpcClientId, "42");

constexpr size_t AllocationGranularity = size_t{2} << 20;

CUmemAllocationProp deviceAllocation() {
  CUmemAllocationProp prop{};
  prop.type = CU_MEM_ALLOCATION_TYPE_PINNED;
  prop.location.type = CU_MEM_LOCATION_TYPE_DEVICE;
  prop.location.id = 0;
  return prop;
}

CUmemAccessDesc deviceAccess(CUmemAccess_flags flags) {
  return CUmemAccessDesc{.location = CUmemLocation{.type = CU_MEM_LOCATION_TYPE_DEVICE, .id = 0}, .flags = flags};
}

struct Context {
  CUcontext context = nullptr;
  Context() {
    REQUIRE(cuInit(0) == CUDA_SUCCESS);
    REQUIRE(cuCtxCreate_v2(&context, 0, 0) == CUDA_SUCCESS);
  }
  ~Context() {
    if (context) (void)cuCtxDestroy_v2(context);
  }
  Context(const Context &) = delete;
  Context &operator=(const Context &) = delete;
};

CUdeviceptr reserve(size_t size, size_t alignment = 0, CUdeviceptr requested = 0) {
  CUdeviceptr address = 0;
  REQUIRE(cuMemAddressReserve(&address, size, alignment, requested, 0) == CUDA_SUCCESS);
  REQUIRE(address != 0);
  return address;
}

CUmemGenericAllocationHandle create(size_t size) {
  CUmemGenericAllocationHandle handle = 0;
  const auto prop = deviceAllocation();
  REQUIRE(cuMemCreate(&handle, size, &prop, 0) == CUDA_SUCCESS);
  REQUIRE(handle != 0);
  return handle;
}

const char *kernelSource = ".version 8.0\n"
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

CUmodule loadKernel(CUfunction *function) {
  CUmodule module = nullptr;
  REQUIRE(cuModuleLoadData(&module, kernelSource) == CUDA_SUCCESS);
  REQUIRE(cuModuleGetFunction(function, module, "read_word") == CUDA_SUCCESS);
  return module;
}

CUresult launchRead(CUfunction function, CUdeviceptr address, CUdeviceptr output) {
  void *arguments[] = {&address, &output};
  const auto queued = cuLaunchKernel(function, 1, 1, 1, 1, 1, 1, 0, nullptr, arguments, nullptr);
  return queued == CUDA_SUCCESS ? cuCtxSynchronize() : queued;
}

} // namespace

TEST_CASE("CUDA reports allocation granularity for device memory", "[cuda][memory][virtual]") {
  REQUIRE(cuInit(0) == CUDA_SUCCESS);
  CUcontext context = nullptr;
  REQUIRE(cuCtxCreate_v2(&context, 0, 0) == CUDA_SUCCESS);

  const auto prop = deviceAllocation();
  size_t minimum = 0;
  size_t recommended = 0;
  REQUIRE(cuMemGetAllocationGranularity(&minimum, &prop, CU_MEM_ALLOC_GRANULARITY_MINIMUM) == CUDA_SUCCESS);
  REQUIRE(cuMemGetAllocationGranularity(&recommended, &prop, CU_MEM_ALLOC_GRANULARITY_RECOMMENDED) == CUDA_SUCCESS);
  CHECK(minimum == AllocationGranularity);
  CHECK(recommended == AllocationGranularity);

  CHECK(cuMemGetAllocationGranularity(nullptr, &prop, CU_MEM_ALLOC_GRANULARITY_MINIMUM) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemGetAllocationGranularity(&minimum, nullptr, CU_MEM_ALLOC_GRANULARITY_MINIMUM) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemGetAllocationGranularity(&minimum, &prop, static_cast<CUmemAllocationGranularity_flags>(2)) == CUDA_ERROR_INVALID_VALUE);

  auto invalid = prop;
  invalid.type = CU_MEM_ALLOCATION_TYPE_INVALID;
  CHECK(cuMemGetAllocationGranularity(&minimum, &invalid, CU_MEM_ALLOC_GRANULARITY_MINIMUM) == CUDA_ERROR_INVALID_VALUE);
  invalid = prop;
  invalid.location.type = CU_MEM_LOCATION_TYPE_INVALID;
  CHECK(cuMemGetAllocationGranularity(&minimum, &invalid, CU_MEM_ALLOC_GRANULARITY_MINIMUM) == CUDA_ERROR_INVALID_VALUE);
  invalid = prop;
  invalid.location.id = 1;
  CHECK(cuMemGetAllocationGranularity(&minimum, &invalid, CU_MEM_ALLOC_GRANULARITY_MINIMUM) == CUDA_ERROR_INVALID_VALUE);

  int supported = 0;
  REQUIRE(cuDeviceGetAttribute(&supported, CU_DEVICE_ATTRIBUTE_VIRTUAL_MEMORY_MANAGEMENT_SUPPORTED, 0) == CUDA_SUCCESS);
  CHECK(supported == 1);
  REQUIRE(cuDeviceGetAttribute(&supported, CU_DEVICE_ATTRIBUTE_HANDLE_TYPE_POSIX_FILE_DESCRIPTOR_SUPPORTED, 0) == CUDA_SUCCESS);
#ifdef __linux__
  CHECK(supported == 1);
#else
  CHECK(supported == 0);
#endif

  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("CUDA virtual memory round-trips a mapped allocation", "[cuda][memory][virtual]") {
  const Context context;
  const size_t size = 2 * AllocationGranularity;
  const auto address = reserve(size);
  const auto handle = create(size);

  CHECK(cuMemMap(address, size, 0, handle, 0) == CUDA_SUCCESS);

  unsigned long long flags = 99;
  const CUmemLocation location{.type = CU_MEM_LOCATION_TYPE_DEVICE, .id = 0};
  REQUIRE(cuMemGetAccess(&flags, &location, address) == CUDA_SUCCESS);
  CHECK(flags == CU_MEM_ACCESS_FLAGS_PROT_NONE);

  uint32_t pattern = 0x13572468;
  CHECK(cuMemcpyHtoD(address, &pattern, sizeof(pattern)) == CUDA_ERROR_INVALID_VALUE);

  const auto descriptor = deviceAccess(CU_MEM_ACCESS_FLAGS_PROT_READWRITE);
  REQUIRE(cuMemSetAccess(address, size, &descriptor, 1) == CUDA_SUCCESS);
  REQUIRE(cuMemGetAccess(&flags, &location, address) == CUDA_SUCCESS);
  CHECK(flags == CU_MEM_ACCESS_FLAGS_PROT_READWRITE);

  REQUIRE(cuMemcpyHtoD(address, &pattern, sizeof(pattern)) == CUDA_SUCCESS);
  uint32_t read = 0;
  REQUIRE(cuMemcpyDtoH(&read, address, sizeof(read)) == CUDA_SUCCESS);
  CHECK(read == pattern);

  CUdeviceptr base = 0;
  size_t range = 0;
  REQUIRE(cuMemGetAddressRange(&base, &range, address + 16) == CUDA_SUCCESS);
  CHECK(base == address);
  CHECK(range == size);

  uint64_t attribute = 0;
  REQUIRE(cuPointerGetAttribute(&attribute, CU_POINTER_ATTRIBUTE_RANGE_START_ADDR, address + 16) == CUDA_SUCCESS);
  CHECK(attribute == address);
  REQUIRE(cuPointerGetAttribute(&attribute, CU_POINTER_ATTRIBUTE_RANGE_SIZE, address + 16) == CUDA_SUCCESS);
  CHECK(attribute == size);
  unsigned mapped = 0;
  REQUIRE(cuPointerGetAttribute(&mapped, CU_POINTER_ATTRIBUTE_MAPPED, address + 16) == CUDA_SUCCESS);
  CHECK(mapped == 1);
  unsigned memoryType = 0;
  REQUIRE(cuPointerGetAttribute(&memoryType, CU_POINTER_ATTRIBUTE_MEMORY_TYPE, address + 16) == CUDA_SUCCESS);
  CHECK(memoryType == CU_MEMORYTYPE_DEVICE);
  REQUIRE(cuPointerGetAttribute(&mapped, CU_POINTER_ATTRIBUTE_ACCESS_FLAGS, address + 16) == CUDA_SUCCESS);
  CHECK(mapped == CU_MEM_ACCESS_FLAGS_PROT_READWRITE);
  void *host = nullptr;
  CHECK(cuPointerGetAttribute(&host, CU_POINTER_ATTRIBUTE_HOST_POINTER, address + 16) == CUDA_ERROR_INVALID_VALUE);
  CUcontext queriedContext = context.context;
  REQUIRE(cuPointerGetAttribute(&queriedContext, CU_POINTER_ATTRIBUTE_CONTEXT, address + 16) == CUDA_SUCCESS);
  CHECK(queriedContext == nullptr);
  int ordinal = -1;
  REQUIRE(cuPointerGetAttribute(&ordinal, CU_POINTER_ATTRIBUTE_DEVICE_ORDINAL, address + 16) == CUDA_SUCCESS);
  CHECK(ordinal == 0);

  REQUIRE(cuMemUnmap(address, size) == CUDA_SUCCESS);
  CHECK(cuMemGetAddressRange(&base, &range, address) == CUDA_ERROR_NOT_FOUND);
  CHECK(cuPointerGetAttribute(&attribute, CU_POINTER_ATTRIBUTE_RANGE_START_ADDR, address) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(cuMemAddressFree(address, size) == CUDA_SUCCESS);
  REQUIRE(cuMemRelease(handle) == CUDA_SUCCESS);
}

TEST_CASE("CUDA one virtual handle mapped twice shows the same bytes", "[cuda][memory][virtual]") {
  const Context context;
  const size_t size = AllocationGranularity;
  const auto first = reserve(size);
  const auto second = reserve(size);
  const auto handle = create(size);

  REQUIRE(cuMemMap(first, size, 0, handle, 0) == CUDA_SUCCESS);
  REQUIRE(cuMemMap(second, size, 0, handle, 0) == CUDA_SUCCESS);
  const auto descriptor = deviceAccess(CU_MEM_ACCESS_FLAGS_PROT_READWRITE);
  REQUIRE(cuMemSetAccess(first, size, &descriptor, 1) == CUDA_SUCCESS);
  REQUIRE(cuMemSetAccess(second, size, &descriptor, 1) == CUDA_SUCCESS);

  const uint32_t pattern = 0x0badcafe;
  REQUIRE(cuMemcpyHtoD(first, &pattern, sizeof(pattern)) == CUDA_SUCCESS);
  uint32_t read = 0;
  REQUIRE(cuMemcpyDtoH(&read, second, sizeof(read)) == CUDA_SUCCESS);
  CHECK(read == pattern);

  const uint32_t other = 0xfeedface;
  REQUIRE(cuMemcpyHtoD(second, &other, sizeof(other)) == CUDA_SUCCESS);
  REQUIRE(cuMemcpyDtoH(&read, first, sizeof(read)) == CUDA_SUCCESS);
  CHECK(read == other);

  REQUIRE(cuMemUnmap(first, size) == CUDA_SUCCESS);
  REQUIRE(cuMemUnmap(second, size) == CUDA_SUCCESS);
  REQUIRE(cuMemAddressFree(first, size) == CUDA_SUCCESS);
  REQUIRE(cuMemAddressFree(second, size) == CUDA_SUCCESS);
  REQUIRE(cuMemRelease(handle) == CUDA_SUCCESS);
}

TEST_CASE("CUDA one virtual range holds several handles", "[cuda][memory][virtual]") {
  const Context context;
  const size_t size = AllocationGranularity;
  const auto address = reserve(2 * size);
  const auto first = create(size);
  const auto second = create(size);

  REQUIRE(cuMemMap(address, size, 0, first, 0) == CUDA_SUCCESS);
  REQUIRE(cuMemMap(address + size, size, 0, second, 0) == CUDA_SUCCESS);
  const auto descriptor = deviceAccess(CU_MEM_ACCESS_FLAGS_PROT_READWRITE);
  REQUIRE(cuMemSetAccess(address, 2 * size, &descriptor, 1) == CUDA_SUCCESS);

  const uint32_t firstPattern = 0x11111111;
  const uint32_t secondPattern = 0x22222222;
  REQUIRE(cuMemcpyHtoD(address, &firstPattern, sizeof(firstPattern)) == CUDA_SUCCESS);
  REQUIRE(cuMemcpyHtoD(address + size, &secondPattern, sizeof(secondPattern)) == CUDA_SUCCESS);
  uint32_t read = 0;
  REQUIRE(cuMemcpyDtoH(&read, address, sizeof(read)) == CUDA_SUCCESS);
  CHECK(read == firstPattern);
  REQUIRE(cuMemcpyDtoH(&read, address + size, sizeof(read)) == CUDA_SUCCESS);
  CHECK(read == secondPattern);

  uint64_t rangeStart = 0;
  uint64_t rangeSize = 0;
  REQUIRE(cuPointerGetAttribute(&rangeStart, CU_POINTER_ATTRIBUTE_RANGE_START_ADDR, address + size) == CUDA_SUCCESS);
  REQUIRE(cuPointerGetAttribute(&rangeSize, CU_POINTER_ATTRIBUTE_RANGE_SIZE, address + size) == CUDA_SUCCESS);
  CHECK(rangeStart == address);
  CHECK(rangeSize == 2 * size);

  REQUIRE(cuMemUnmap(address, size) == CUDA_SUCCESS);
  REQUIRE(cuMemUnmap(address + size, size) == CUDA_SUCCESS);
  REQUIRE(cuMemAddressFree(address, 2 * size) == CUDA_SUCCESS);
  REQUIRE(cuMemRelease(first) == CUDA_SUCCESS);
  REQUIRE(cuMemRelease(second) == CUDA_SUCCESS);
}

TEST_CASE("CUDA refuses partial unmaps and frees of mapped virtual ranges", "[cuda][memory][virtual]") {
  const Context context;
  const size_t size = 2 * AllocationGranularity;
  const auto address = reserve(size);
  const auto handle = create(size);
  REQUIRE(cuMemMap(address, size, 0, handle, 0) == CUDA_SUCCESS);

  CHECK(cuMemUnmap(address, AllocationGranularity) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemUnmap(address + AllocationGranularity, AllocationGranularity) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemAddressFree(address, size) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemAddressFree(address, size / 2) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemAddressFree(address + size, size) == CUDA_ERROR_INVALID_VALUE);

  REQUIRE(cuMemUnmap(address, size) == CUDA_SUCCESS);
  CHECK(cuMemUnmap(address, size) == CUDA_SUCCESS);
  REQUIRE(cuMemAddressFree(address, size) == CUDA_SUCCESS);
  CHECK(cuMemAddressFree(address, size) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(cuMemRelease(handle) == CUDA_SUCCESS);
  CHECK(cuMemRelease(handle) == CUDA_ERROR_INVALID_VALUE);
}

TEST_CASE("CUDA release keeps a mapped virtual allocation until unmap", "[cuda][memory][virtual]") {
  const Context context;
  const size_t size = AllocationGranularity;
  const auto address = reserve(size);
  const auto handle = create(size);
  REQUIRE(cuMemMap(address, size, 0, handle, 0) == CUDA_SUCCESS);
  const auto descriptor = deviceAccess(CU_MEM_ACCESS_FLAGS_PROT_READWRITE);
  REQUIRE(cuMemSetAccess(address, size, &descriptor, 1) == CUDA_SUCCESS);

  const uint32_t pattern = 0x5a5a5a5a;
  REQUIRE(cuMemcpyHtoD(address, &pattern, sizeof(pattern)) == CUDA_SUCCESS);
  REQUIRE(cuMemRelease(handle) == CUDA_SUCCESS);
  CHECK(cuMemRelease(handle) == CUDA_ERROR_INVALID_VALUE);
  uint32_t read = 0;
  REQUIRE(cuMemcpyDtoH(&read, address, sizeof(read)) == CUDA_SUCCESS);
  CHECK(read == pattern);

  CUmemGenericAllocationHandle retained = 0;
  REQUIRE(cuMemRetainAllocationHandle(&retained, reinterpret_cast<void *>(address + 16)) == CUDA_SUCCESS);
  CHECK(retained == handle);
  REQUIRE(cuMemRelease(retained) == CUDA_SUCCESS);

  REQUIRE(cuMemUnmap(address, size) == CUDA_SUCCESS);
  CHECK(cuMemRetainAllocationHandle(&retained, reinterpret_cast<void *>(address)) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(cuMemAddressFree(address, size) == CUDA_SUCCESS);
}

TEST_CASE("CUDA virtual memory records a requested file descriptor handle type", "[cuda][memory][virtual]") {
  const Context context;
  auto prop = deviceAllocation();
  prop.requestedHandleTypes = CU_MEM_HANDLE_TYPE_POSIX_FILE_DESCRIPTOR;
  CUmemGenericAllocationHandle handle = 0;
#ifdef __linux__
  REQUIRE(cuMemCreate(&handle, AllocationGranularity, &prop, 0) == CUDA_SUCCESS);
  CUmemAllocationProp properties{};
  REQUIRE(cuMemGetAllocationPropertiesFromHandle(&properties, handle) == CUDA_SUCCESS);
  CHECK(properties.requestedHandleTypes == CU_MEM_HANDLE_TYPE_POSIX_FILE_DESCRIPTOR);
  REQUIRE(cuMemRelease(handle) == CUDA_SUCCESS);
#else
  CHECK(cuMemCreate(&handle, AllocationGranularity, &prop, 0) == CUDA_ERROR_NOT_SUPPORTED);
  CHECK(handle == 0);
#endif
}

TEST_CASE("CUDA virtual address reservations honour a free fixed address", "[cuda][memory][virtual]") {
  const Context context;
  const size_t size = AllocationGranularity;
  const auto first = reserve(size);
  const auto fixed = first + (16 * size);
  const auto second = reserve(size, AllocationGranularity, fixed);
  CHECK(second == fixed);

  CUdeviceptr occupied = 0;
  REQUIRE(cuMemAddressReserve(&occupied, size, AllocationGranularity, fixed, 0) == CUDA_SUCCESS);
  CHECK(occupied != fixed);

  REQUIRE(cuMemAddressFree(occupied, size) == CUDA_SUCCESS);
  REQUIRE(cuMemAddressFree(second, size) == CUDA_SUCCESS);
  REQUIRE(cuMemAddressFree(first, size) == CUDA_SUCCESS);
}

TEST_CASE("CUDA virtual memory rejects invalid arguments", "[cuda][memory][virtual]") {
  const Context context;
  CUdeviceptr address = 0;
  CHECK(cuMemAddressReserve(nullptr, AllocationGranularity, 0, 0, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemAddressReserve(&address, 0, 0, 0, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemAddressReserve(&address, AllocationGranularity / 2, 0, 0, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemAddressReserve(&address, AllocationGranularity, 3, 0, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemAddressReserve(&address, AllocationGranularity, 0, 0, 1) == CUDA_ERROR_INVALID_VALUE);

  CUmemGenericAllocationHandle handle = 0;
  const auto prop = deviceAllocation();
  CHECK(cuMemCreate(nullptr, AllocationGranularity, &prop, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemCreate(&handle, 0, &prop, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemCreate(&handle, AllocationGranularity / 2, &prop, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemCreate(&handle, AllocationGranularity, nullptr, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemCreate(&handle, AllocationGranularity, &prop, 1) == CUDA_ERROR_INVALID_VALUE);
  auto invalid = prop;
  invalid.location.id = 16;
  CHECK(cuMemCreate(&handle, AllocationGranularity, &invalid, 0) == CUDA_ERROR_INVALID_DEVICE);
  invalid = prop;
  invalid.location.type = CU_MEM_LOCATION_TYPE_INVALID;
  CHECK(cuMemCreate(&handle, AllocationGranularity, &invalid, 0) == CUDA_ERROR_INVALID_VALUE);
  invalid = prop;
  invalid.type = CU_MEM_ALLOCATION_TYPE_INVALID;
  CHECK(cuMemCreate(&handle, AllocationGranularity, &invalid, 0) == CUDA_ERROR_INVALID_VALUE);

  const auto reserved = reserve(2 * AllocationGranularity);
  const auto real = create(2 * AllocationGranularity);
  CHECK(cuMemMap(reserved, AllocationGranularity, 0, real, 0) == CUDA_ERROR_NOT_SUPPORTED);
  CHECK(cuMemMap(reserved, 2 * AllocationGranularity, AllocationGranularity, real, 0) == CUDA_ERROR_NOT_SUPPORTED);
  CHECK(cuMemMap(reserved + 4096, 2 * AllocationGranularity, 0, real, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemMap(reserved, 2 * AllocationGranularity, 0, 0, 0) == CUDA_ERROR_INVALID_VALUE);
  const auto outside = reserved + (8 * AllocationGranularity);
  CHECK(cuMemMap(outside, 2 * AllocationGranularity, 0, real, 0) == CUDA_ERROR_INVALID_VALUE);

  REQUIRE(cuMemMap(reserved, 2 * AllocationGranularity, 0, real, 0) == CUDA_SUCCESS);
  const auto descriptor = deviceAccess(CU_MEM_ACCESS_FLAGS_PROT_READWRITE);
  CHECK(cuMemSetAccess(reserved, 2 * AllocationGranularity, nullptr, 1) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemSetAccess(reserved, 2 * AllocationGranularity, &descriptor, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemSetAccess(reserved, 4096, &descriptor, 1) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemSetAccess(reserved, AllocationGranularity, &descriptor, 1) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemSetAccess(reserved + AllocationGranularity, AllocationGranularity, &descriptor, 1) == CUDA_ERROR_INVALID_VALUE);
  const auto writeOnly = deviceAccess(static_cast<CUmemAccess_flags>(2));
  CHECK(cuMemSetAccess(reserved, 2 * AllocationGranularity, &writeOnly, 1) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemSetAccess(outside, 2 * AllocationGranularity, &descriptor, 1) == CUDA_ERROR_INVALID_VALUE);

  REQUIRE(cuMemUnmap(reserved, 2 * AllocationGranularity) == CUDA_SUCCESS);
  REQUIRE(cuMemAddressFree(reserved, 2 * AllocationGranularity) == CUDA_SUCCESS);
  REQUIRE(cuMemRelease(real) == CUDA_SUCCESS);
}

TEST_CASE("CUDA virtual memory needs device access before a kernel reads it", "[cuda][memory][virtual]") {
  const Context context;
  fixture.kernelMetadata(
      16, 2, {{.width = 8, .offset = 0, .kind = 2, .containsPointers = 0}, {.width = 8, .offset = 8, .kind = 2, .containsPointers = 0}});
  fixture.expectAllocationArguments({{.alias = 0, .offset = 0}, {.alias = 1, .offset = 0}});
  fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = 0, .geometryOnly = true});
  CUfunction read = nullptr;
  loadKernel(&read);
  CUdeviceptr output = 0;
  REQUIRE(cuMemAlloc(&output, sizeof(uint32_t)) == CUDA_SUCCESS);
  const size_t size = AllocationGranularity;
  const auto address = reserve(size);
  const auto handle = create(size);
  REQUIRE(cuMemMap(address, size, 0, handle, 0) == CUDA_SUCCESS);

  CHECK(launchRead(read, address, output) == CUDA_ERROR_ILLEGAL_ADDRESS);
}

TEST_CASE("CUDA virtual memory stops a kernel read once device access is removed", "[cuda][memory][virtual]") {
  const Context context;
  fixture.kernelMetadata(
      16, 2, {{.width = 8, .offset = 0, .kind = 2, .containsPointers = 0}, {.width = 8, .offset = 8, .kind = 2, .containsPointers = 0}});
  fixture.expectAllocationArguments({{.alias = 0, .offset = 0}, {.alias = 1, .offset = 0}});
  fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = 0, .geometryOnly = true});
  CUfunction read = nullptr;
  loadKernel(&read);
  CUdeviceptr output = 0;
  REQUIRE(cuMemAlloc(&output, sizeof(uint32_t)) == CUDA_SUCCESS);
  const size_t size = AllocationGranularity;
  const auto address = reserve(size);
  const auto handle = create(size);
  REQUIRE(cuMemMap(address, size, 0, handle, 0) == CUDA_SUCCESS);

  const auto descriptor = deviceAccess(CU_MEM_ACCESS_FLAGS_PROT_READWRITE);
  REQUIRE(cuMemSetAccess(address, size, &descriptor, 1) == CUDA_SUCCESS);
  const uint32_t pattern = 0x600df00d;
  REQUIRE(cuMemcpyHtoD(address, &pattern, sizeof(pattern)) == CUDA_SUCCESS);
  REQUIRE(launchRead(read, address, output) == CUDA_SUCCESS);

  const auto none = deviceAccess(CU_MEM_ACCESS_FLAGS_PROT_NONE);
  REQUIRE(cuMemSetAccess(address, size, &none, 1) == CUDA_SUCCESS);
  CHECK(launchRead(read, address, output) == CUDA_ERROR_ILLEGAL_ADDRESS);
}

TEST_CASE("CUDA access is granted per mapped range", "[cuda][memory][virtual]") {
  const Context context;
  fixture.kernelMetadata(
      16, 2, {{.width = 8, .offset = 0, .kind = 2, .containsPointers = 0}, {.width = 8, .offset = 8, .kind = 2, .containsPointers = 0}});
  fixture.expectAllocationArguments({{.alias = 0, .offset = 0}, {.alias = 1, .offset = 0}});
  fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = 0, .geometryOnly = true});
  CUfunction read = nullptr;
  loadKernel(&read);
  CUdeviceptr output = 0;
  REQUIRE(cuMemAlloc(&output, sizeof(uint32_t)) == CUDA_SUCCESS);
  const auto address = reserve(2 * AllocationGranularity);
  const auto first = create(AllocationGranularity);
  const auto second = create(AllocationGranularity);
  REQUIRE(cuMemMap(address, AllocationGranularity, 0, first, 0) == CUDA_SUCCESS);
  REQUIRE(cuMemMap(address + AllocationGranularity, AllocationGranularity, 0, second, 0) == CUDA_SUCCESS);
  const auto descriptor = deviceAccess(CU_MEM_ACCESS_FLAGS_PROT_READWRITE);
  REQUIRE(cuMemSetAccess(address, AllocationGranularity, &descriptor, 1) == CUDA_SUCCESS);

  REQUIRE(launchRead(read, address, output) == CUDA_SUCCESS);
  CHECK(launchRead(read, address + AllocationGranularity, output) == CUDA_ERROR_ILLEGAL_ADDRESS);
}

TEST_CASE("CUDA a kernel touching a reserved but unmapped address fails", "[cuda][memory][virtual]") {
  const Context context;
  CUfunction read = nullptr;
  loadKernel(&read);
  CUdeviceptr output = 0;
  REQUIRE(cuMemAlloc(&output, sizeof(uint32_t)) == CUDA_SUCCESS);
  const auto address = reserve(AllocationGranularity);

  CHECK(launchRead(read, address, output) == CUDA_ERROR_ILLEGAL_ADDRESS);
}

TEST_CASE("CUDA revoking access on one mapping keeps the other mapping usable", "[cuda][memory][virtual]") {
  const Context context;
  fixture.kernelMetadata(
      16, 2, {{.width = 8, .offset = 0, .kind = 2, .containsPointers = 0}, {.width = 8, .offset = 8, .kind = 2, .containsPointers = 0}});
  fixture.expectAllocationArguments({{.alias = 0, .offset = 0}, {.alias = 1, .offset = 0}});
  fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = 0, .geometryOnly = true});
  CUfunction read = nullptr;
  loadKernel(&read);
  CUdeviceptr output = 0;
  REQUIRE(cuMemAlloc(&output, sizeof(uint32_t)) == CUDA_SUCCESS);
  const auto address = reserve(2 * AllocationGranularity);
  const auto first = create(AllocationGranularity);
  const auto second = create(AllocationGranularity);
  REQUIRE(cuMemMap(address, AllocationGranularity, 0, first, 0) == CUDA_SUCCESS);
  REQUIRE(cuMemMap(address + AllocationGranularity, AllocationGranularity, 0, second, 0) == CUDA_SUCCESS);
  const auto descriptor = deviceAccess(CU_MEM_ACCESS_FLAGS_PROT_READWRITE);
  REQUIRE(cuMemSetAccess(address, 2 * AllocationGranularity, &descriptor, 1) == CUDA_SUCCESS);
  const auto none = deviceAccess(CU_MEM_ACCESS_FLAGS_PROT_NONE);

  REQUIRE(cuMemSetAccess(address + AllocationGranularity, AllocationGranularity, &none, 1) == CUDA_SUCCESS);
  REQUIRE(launchRead(read, address, output) == CUDA_SUCCESS);
  CHECK(launchRead(read, address + AllocationGranularity, output) == CUDA_ERROR_ILLEGAL_ADDRESS);
}

TEST_CASE("CUDA an unmapped range stops a kernel beside a usable mapping", "[cuda][memory][virtual]") {
  const Context context;
  fixture.kernelMetadata(
      16, 2, {{.width = 8, .offset = 0, .kind = 2, .containsPointers = 0}, {.width = 8, .offset = 8, .kind = 2, .containsPointers = 0}});
  fixture.expectAllocationArguments({{.alias = 0, .offset = 0}, {.alias = 1, .offset = 0}});
  fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = 0, .geometryOnly = true});
  CUfunction read = nullptr;
  loadKernel(&read);
  CUdeviceptr output = 0;
  REQUIRE(cuMemAlloc(&output, sizeof(uint32_t)) == CUDA_SUCCESS);
  const auto address = reserve(2 * AllocationGranularity);
  const auto first = create(AllocationGranularity);
  const auto second = create(AllocationGranularity);
  REQUIRE(cuMemMap(address, AllocationGranularity, 0, first, 0) == CUDA_SUCCESS);
  REQUIRE(cuMemMap(address + AllocationGranularity, AllocationGranularity, 0, second, 0) == CUDA_SUCCESS);
  const auto descriptor = deviceAccess(CU_MEM_ACCESS_FLAGS_PROT_READWRITE);
  REQUIRE(cuMemSetAccess(address, 2 * AllocationGranularity, &descriptor, 1) == CUDA_SUCCESS);
  const auto none = deviceAccess(CU_MEM_ACCESS_FLAGS_PROT_NONE);

  REQUIRE(cuMemSetAccess(address + AllocationGranularity, AllocationGranularity, &none, 1) == CUDA_SUCCESS);
  REQUIRE(cuMemUnmap(address + AllocationGranularity, AllocationGranularity) == CUDA_SUCCESS);
  REQUIRE(launchRead(read, address, output) == CUDA_SUCCESS);
  CHECK(launchRead(read, address + AllocationGranularity, output) == CUDA_ERROR_ILLEGAL_ADDRESS);
}

TEST_CASE("CUDA revoking access on the first mapping keeps the next one registered", "[cuda][memory][virtual]") {
  const Context context;
  fixture.kernelMetadata(
      16, 2, {{.width = 8, .offset = 0, .kind = 2, .containsPointers = 0}, {.width = 8, .offset = 8, .kind = 2, .containsPointers = 0}});
  fixture.expectAllocationArguments({{.alias = 0, .offset = 0}, {.alias = 1, .offset = 0}});
  fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = 0, .geometryOnly = true});
  CUfunction read = nullptr;
  auto *const module = loadKernel(&read);
  CUdeviceptr output = 0;
  REQUIRE(cuMemAlloc(&output, sizeof(uint32_t)) == CUDA_SUCCESS);
  const auto address = reserve(2 * AllocationGranularity);
  const auto first = create(AllocationGranularity);
  const auto second = create(AllocationGranularity);
  REQUIRE(cuMemMap(address, AllocationGranularity, 0, first, 0) == CUDA_SUCCESS);
  REQUIRE(cuMemMap(address + AllocationGranularity, AllocationGranularity, 0, second, 0) == CUDA_SUCCESS);
  const auto descriptor = deviceAccess(CU_MEM_ACCESS_FLAGS_PROT_READWRITE);
  REQUIRE(cuMemSetAccess(address, 2 * AllocationGranularity, &descriptor, 1) == CUDA_SUCCESS);
  const auto none = deviceAccess(CU_MEM_ACCESS_FLAGS_PROT_NONE);

  REQUIRE(cuMemSetAccess(address, AllocationGranularity, &none, 1) == CUDA_SUCCESS);
  CHECK(launchRead(read, address + AllocationGranularity, output) == CUDA_SUCCESS);

  REQUIRE(cuMemSetAccess(address, AllocationGranularity, &descriptor, 1) == CUDA_SUCCESS);
  REQUIRE(cuMemUnmap(address, AllocationGranularity) == CUDA_SUCCESS);
  CHECK(launchRead(read, address + AllocationGranularity, output) == CUDA_SUCCESS);

  REQUIRE(cuMemUnmap(address + AllocationGranularity, AllocationGranularity) == CUDA_SUCCESS);
  REQUIRE(cuMemAddressFree(address, 2 * AllocationGranularity) == CUDA_SUCCESS);
  REQUIRE(cuMemRelease(first) == CUDA_SUCCESS);
  REQUIRE(cuMemRelease(second) == CUDA_SUCCESS);
  REQUIRE(cuMemFree(output) == CUDA_SUCCESS);
  REQUIRE(cuModuleUnload(module) == CUDA_SUCCESS);
}

TEST_CASE("CUDA copies across the boundary of two adjacent mappings", "[cuda][memory][virtual]") {
  const Context context;
  const auto address = reserve(2 * AllocationGranularity);
  const auto first = create(AllocationGranularity);
  const auto second = create(AllocationGranularity);
  REQUIRE(cuMemMap(address, AllocationGranularity, 0, first, 0) == CUDA_SUCCESS);
  REQUIRE(cuMemMap(address + AllocationGranularity, AllocationGranularity, 0, second, 0) == CUDA_SUCCESS);
  const auto descriptor = deviceAccess(CU_MEM_ACCESS_FLAGS_PROT_READWRITE);
  REQUIRE(cuMemSetAccess(address, AllocationGranularity, &descriptor, 1) == CUDA_SUCCESS);
  REQUIRE(cuMemSetAccess(address + AllocationGranularity, AllocationGranularity, &descriptor, 1) == CUDA_SUCCESS);

  const std::vector<uint8_t> bytes(2 * AllocationGranularity, 0x5a);
  CHECK(cuMemcpyHtoD(address, bytes.data(), bytes.size()) == CUDA_SUCCESS);
  std::vector<uint8_t> read(bytes.size(), 0);
  CHECK(cuMemcpyDtoH(read.data(), address, read.size()) == CUDA_SUCCESS);
  CHECK(read == bytes);

  REQUIRE(cuMemUnmap(address, AllocationGranularity) == CUDA_SUCCESS);
  REQUIRE(cuMemUnmap(address + AllocationGranularity, AllocationGranularity) == CUDA_SUCCESS);
  REQUIRE(cuMemAddressFree(address, 2 * AllocationGranularity) == CUDA_SUCCESS);
  REQUIRE(cuMemRelease(first) == CUDA_SUCCESS);
  REQUIRE(cuMemRelease(second) == CUDA_SUCCESS);
}

TEST_CASE("CUDA virtual memory outlives the context it was made in", "[cuda][memory][virtual]") {
  REQUIRE(cuInit(0) == CUDA_SUCCESS);
  CUcontext first = nullptr;
  REQUIRE(cuCtxCreate_v2(&first, 0, 0) == CUDA_SUCCESS);
  const auto address = reserve(AllocationGranularity);
  const auto handle = create(AllocationGranularity);
  REQUIRE(cuMemMap(address, AllocationGranularity, 0, handle, 0) == CUDA_SUCCESS);
  const auto descriptor = deviceAccess(CU_MEM_ACCESS_FLAGS_PROT_READWRITE);
  REQUIRE(cuMemSetAccess(address, AllocationGranularity, &descriptor, 1) == CUDA_SUCCESS);
  const uint32_t written = 0x1234;
  REQUIRE(cuMemcpyHtoD(address, &written, sizeof(written)) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(first) == CUDA_SUCCESS);

  unsigned long long access = 0;
  CHECK(cuMemGetAccess(&access, &descriptor.location, address) == CUDA_SUCCESS);
  CHECK(access == CU_MEM_ACCESS_FLAGS_PROT_READWRITE);
  CUcontext second = nullptr;
  REQUIRE(cuCtxCreate_v2(&second, 0, 0) == CUDA_SUCCESS);
  uint32_t read = 0;
  CHECK(cuMemcpyDtoH(&read, address, sizeof(read)) == CUDA_SUCCESS);
  CHECK(read == written);
  REQUIRE(cuCtxDestroy_v2(second) == CUDA_SUCCESS);

  CHECK(cuMemUnmap(address, AllocationGranularity) == CUDA_SUCCESS);
  CHECK(cuMemAddressFree(address, AllocationGranularity) == CUDA_SUCCESS);
  CHECK(cuMemRelease(handle) == CUDA_SUCCESS);
}

TEST_CASE("CUDA virtual memory needs no current context", "[cuda][memory][virtual]") {
  REQUIRE(cuInit(0) == CUDA_SUCCESS);
  CUcontext current = nullptr;
  REQUIRE(cuCtxGetCurrent(&current) == CUDA_SUCCESS);
  REQUIRE(current == nullptr);
  auto prop = deviceAllocation();
#ifdef __linux__
  prop.requestedHandleTypes = CU_MEM_HANDLE_TYPE_POSIX_FILE_DESCRIPTOR;
#endif
  CUmemGenericAllocationHandle handle = 0;
  REQUIRE(cuMemCreate(&handle, AllocationGranularity, &prop, 0) == CUDA_SUCCESS);
#ifdef __linux__
  int descriptorHandle = -1;
  REQUIRE(cuMemExportToShareableHandle(&descriptorHandle, handle, CU_MEM_HANDLE_TYPE_POSIX_FILE_DESCRIPTOR, 0) == CUDA_SUCCESS);
  CUmemGenericAllocationHandle imported = 0;
  CHECK(cuMemImportFromShareableHandle(&imported, reinterpret_cast<void *>(static_cast<uintptr_t>(descriptorHandle)),
                                       CU_MEM_HANDLE_TYPE_POSIX_FILE_DESCRIPTOR)
        == CUDA_SUCCESS);
  CHECK(cuMemRelease(imported) == CUDA_SUCCESS);
  CHECK(close(descriptorHandle) == 0);
#endif
  const auto address = reserve(AllocationGranularity);
  CHECK(cuMemMap(address, AllocationGranularity, 0, handle, 0) == CUDA_SUCCESS);
  const auto descriptor = deviceAccess(CU_MEM_ACCESS_FLAGS_PROT_READWRITE);
  CHECK(cuMemSetAccess(address, AllocationGranularity, &descriptor, 1) == CUDA_SUCCESS);
  CUmemGenericAllocationHandle retained = 0;
  CHECK(cuMemRetainAllocationHandle(&retained, reinterpret_cast<void *>(address)) == CUDA_SUCCESS);
  CHECK(cuMemRelease(retained) == CUDA_SUCCESS);
  CHECK(cuMemUnmap(address, AllocationGranularity) == CUDA_SUCCESS);
  CHECK(cuMemAddressFree(address, AllocationGranularity) == CUDA_SUCCESS);
  CHECK(cuMemRelease(handle) == CUDA_SUCCESS);
}
