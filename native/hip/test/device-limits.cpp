#include <cstddef>
#include <cstdint>
#include <string>

#include <catch2/catch_test_macros.hpp>
#include <hip/hip_runtime_api.h>

#include <gemstone/test_support.hpp>

#include "../../generated/rpc/gemstone_execution_rpc.hpp"
#include "../../rpc/test/rpc_fixture.hpp"
#include <environment_keys.hpp>

namespace {

constexpr size_t DefaultHeap = size_t{8} << 20;

size_t heapLimit() {
  size_t value = 0;
  REQUIRE((hipDeviceGetLimit(&value, hipLimitMallocHeapSize) == hipSuccess));
  return value;
}

} // namespace

TEST_CASE("HIP malloc heap limit defaults to 8 MiB and follows hipDeviceSetLimit", "[hip][limits]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  CHECK((heapLimit() == DefaultHeap));
  REQUIRE((hipDeviceSetLimit(hipLimitMallocHeapSize, size_t{64} << 20) == hipSuccess));
  CHECK((heapLimit() == (size_t{64} << 20)));
  REQUIRE((hipDeviceSetLimit(hipLimitMallocHeapSize, 0) == hipSuccess));
  CHECK((heapLimit() == 0));
  REQUIRE((hipDeviceSetLimit(hipLimitMallocHeapSize, DefaultHeap) == hipSuccess));
}

TEST_CASE("HIP malloc heap limit rejects sizes the device cannot hold", "[hip][limits]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  CHECK((hipDeviceSetLimit(hipLimitMallocHeapSize, size_t{1} << 40) == hipErrorInvalidValue));
  CHECK((heapLimit() == DefaultHeap));
}

TEST_CASE("HIP malloc heap limit is bounded by the memory of the selected device preset", "[hip][limits]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  const gemstone_test::Environment device(gemstone::environment::Device, "Radeon RX 9070 XT");
  REQUIRE((hipDeviceSetLimit(hipLimitMallocHeapSize, size_t{8} << 30) == hipSuccess));
  CHECK((heapLimit() == (size_t{8} << 30)));
  CHECK((hipDeviceSetLimit(hipLimitMallocHeapSize, size_t{16} << 30) == hipErrorInvalidValue));
  CHECK((heapLimit() == (size_t{8} << 30)));
  REQUIRE((hipDeviceSetLimit(hipLimitMallocHeapSize, DefaultHeap) == hipSuccess));
}

TEST_CASE("HIP malloc reports out of memory past the memory of the device", "[hip][limits]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  size_t available = 0;
  size_t total = 0;
  REQUIRE((hipMemGetInfo(&available, &total) == hipSuccess));
  void *pointer = nullptr;
  CHECK((hipMalloc(&pointer, total + 1) == hipErrorOutOfMemory));
  CHECK((hipMalloc(&pointer, SIZE_MAX) == hipErrorOutOfMemory));
  CHECK((pointer == nullptr));
}

TEST_CASE("HIP allocations and memory info stop at the server's device memory budget", "[hip][limits]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  const gemstone_test::Environment budget(gemstone::environment::DeviceMemoryBytes, "16777216");
  size_t available = 0;
  size_t total = 0;
  REQUIRE((hipMemGetInfo(&available, &total) == hipSuccess));
  CHECK((total == (size_t{16} << 20)));
  CHECK((available <= total));
  hipDeviceProp_t properties{};
  REQUIRE((hipGetDeviceProperties(&properties, 0) == hipSuccess));
  CHECK((properties.totalGlobalMem == (size_t{16} << 20)));
  void *first = nullptr;
  void *second = nullptr;
  REQUIRE((hipMalloc(&first, size_t{10} << 20) == hipSuccess));
  CHECK((hipMalloc(&second, size_t{10} << 20) == hipErrorOutOfMemory));
  CHECK((second == nullptr));
  REQUIRE((hipFree(first) == hipSuccess));
}

TEST_CASE("HIP transfers report the server's exhausted memory with its reason", "[hip][limits]") {
  gemstone_test::RpcFixture fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  void *device = nullptr;
  uint32_t host = 7;
  REQUIRE((hipMalloc(&device, sizeof(host)) == hipSuccess));
  fixture.rejectNext(gemstone::execution::operation::WriteAllocationRectangle, gemstone::execution::FailureKind::OutOfResources);
  gemstone_test::StandardErrorCapture capture;
  const auto status = hipMemcpy(device, &host, sizeof(host), hipMemcpyHostToDevice);
  const auto printed = capture.restore();
  CHECK((status == hipErrorOutOfMemory));
  CHECK((printed.contains(" rejected")));
  REQUIRE((hipFree(device) == hipSuccess));
}

TEST_CASE("HIP memory info reports the free memory of the selected device preset", "[hip][limits]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  const gemstone_test::Environment device(gemstone::environment::Device, "Radeon RX 9070 XT");
  size_t available = 0;
  size_t total = 0;
  REQUIRE((hipMemGetInfo(&available, &total) == hipSuccess));
  CHECK((total == (size_t{16} << 30)));
  CHECK((available > (size_t{15} << 30)));
  const auto used = total - available;
  void *buffer = nullptr;
  constexpr size_t size = size_t{1} << 20;
  REQUIRE((hipMalloc(&buffer, size) == hipSuccess));
  REQUIRE((hipMemGetInfo(&available, &total) == hipSuccess));
  CHECK((total - available == used + size));
  REQUIRE((hipFree(buffer) == hipSuccess));
  REQUIRE((hipMemGetInfo(&available, &total) == hipSuccess));
  CHECK((total - available == used));
}

TEST_CASE("HIP device limits validate their arguments", "[hip][limits]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  size_t value = 0;
  CHECK((hipDeviceGetLimit(nullptr, hipLimitMallocHeapSize) == hipErrorInvalidValue));
  CHECK((hipDeviceGetLimit(&value, hipLimitRange) == hipErrorInvalidValue));
  CHECK((hipDeviceSetLimit(hipLimitRange, 0) == hipErrorInvalidValue));
  CHECK((hipDeviceGetLimit(&value, hipLimitStackSize) == hipErrorUnsupportedLimit));
  CHECK((hipDeviceSetLimit(hipLimitStackSize, 1024) == hipErrorUnsupportedLimit));
}
