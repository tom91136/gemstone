#include <climits>
#include <cstddef>
#include <cstdint>
#include <string>
#include <vector>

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
const gemstone_test::Environment Target(gemstone::environment::TargetArch, "sm_89");

constexpr char InvalidPtx[] = ".version 3.1\n.target sm_999\n.address_size 64";
constexpr char SupportedPtx[] = ".version 8.0\n.target sm_89\n.address_size 64\n.visible .entry probe() { ret; }\n";
constexpr char HigherPtx[] = ".version 8.0\n.target sm_90\n.address_size 64";
constexpr char NewestPtx[] = ".version 8.0\n.target sm_121\n.address_size 64";
constexpr char HigherTargetLog[] = "ptxas fatal   : SM version specified by .target is higher than default SM version assumed\n";

void initialise() {
  REQUIRE(cuInit(0) == CUDA_SUCCESS);
  CUcontext context = nullptr;
  REQUIRE(cuCtxCreate_v2(&context, 0, 0) == CUDA_SUCCESS);
}

} // namespace

TEST_CASE("cuda core: an invalid device query appears in the driver log", "[cuda][core-cudadrv]") {
  initialise();
  CUdevice device = -1;
  CHECK(cuDeviceGet(&device, INT_MAX) == CUDA_ERROR_INVALID_DEVICE);
  std::vector<char> buffer(25600);
  size_t size = buffer.size();
  REQUIRE(cuLogsDumpToMemory(nullptr, buffer.data(), &size, 0) == CUDA_SUCCESS);
  const std::string log(buffer.data(), size);
  CHECK(log.contains("cuDeviceGet"));
  CHECK(log.contains("Returning 101 (CUDA_ERROR_INVALID_DEVICE) from cuDeviceGet"));
}

TEST_CASE("cuda core: a primary context keeps its flags", "[cuda][core-cudadrv]") {
  initialise();
  unsigned flags = 99;
  int active = -1;
  REQUIRE(cuDevicePrimaryCtxGetState(0, &flags, &active) == CUDA_SUCCESS);
  CHECK(flags == 0);
  REQUIRE(cuDevicePrimaryCtxSetFlags_v2(0, CU_CTX_SCHED_BLOCKING_SYNC) == CUDA_SUCCESS);
  REQUIRE(cuDevicePrimaryCtxGetState(0, &flags, &active) == CUDA_SUCCESS);
  CHECK(flags == CU_CTX_SCHED_BLOCKING_SYNC);
}

TEST_CASE("cuda core: resetting a primary context invalidates its contexts", "[cuda][core-cudadrv]") {
  initialise();
  CUcontext context = nullptr;
  REQUIRE(cuDevicePrimaryCtxRetain(&context, 0) == CUDA_SUCCESS);
  unsigned flags = 0;
  int active = 0;
  REQUIRE(cuDevicePrimaryCtxGetState(0, &flags, &active) == CUDA_SUCCESS);
  CHECK(active == 1);
  REQUIRE(cuDevicePrimaryCtxReset_v2(0) == CUDA_SUCCESS);
  REQUIRE(cuDevicePrimaryCtxGetState(0, &flags, &active) == CUDA_SUCCESS);
  CHECK(active == 0);
  unsigned long long id = 0;
  CHECK(cuCtxGetId(context, &id) == CUDA_ERROR_CONTEXT_IS_DESTROYED);
}

TEST_CASE("cuda core: a context gets a new ID each time it is made", "[cuda][core-cudadrv]") {
  initialise();
  const auto idOf = [](CUcontext context) {
    unsigned long long id = 0;
    REQUIRE(cuCtxGetId(context, &id) == CUDA_SUCCESS);
    return id;
  };
  CUcontext primary = nullptr;
  REQUIRE(cuDevicePrimaryCtxRetain(&primary, 0) == CUDA_SUCCESS);
  REQUIRE(cuCtxSetCurrent(primary) == CUDA_SUCCESS);
  const auto first = idOf(primary);
  CHECK(idOf(nullptr) == first);

  REQUIRE(cuDevicePrimaryCtxReset_v2(0) == CUDA_SUCCESS);
  unsigned long long id = 0;
  CHECK(cuCtxGetId(primary, &id) == CUDA_ERROR_CONTEXT_IS_DESTROYED);
  CHECK(cuCtxGetId(nullptr, &id) == CUDA_ERROR_CONTEXT_IS_DESTROYED);
  CUcontext again = nullptr;
  REQUIRE(cuDevicePrimaryCtxRetain(&again, 0) == CUDA_SUCCESS);
  CHECK(again == primary);
  CHECK(idOf(again) == first + 1);

  CUcontext created = nullptr;
  REQUIRE(cuCtxCreate_v2(&created, 0, 0) == CUDA_SUCCESS);
  CHECK(idOf(created) == first + 2);
  REQUIRE(cuCtxDestroy_v2(created) == CUDA_SUCCESS);
  CHECK(cuCtxGetId(created, &id) == CUDA_ERROR_CONTEXT_IS_DESTROYED);
}

TEST_CASE("cuda core: clearing the current context uncovers the one below", "[cuda][core-cudadrv]") {
  REQUIRE(cuInit(0) == CUDA_SUCCESS);
  const auto current = [] {
    CUcontext context = nullptr;
    REQUIRE(cuCtxGetCurrent(&context) == CUDA_SUCCESS);
    return context;
  };
  CUcontext popped = nullptr;
  while (current())
    REQUIRE(cuCtxPopCurrent_v2(&popped) == CUDA_SUCCESS);
  int marker = 0;
  auto *const untouched = reinterpret_cast<CUcontext>(&marker);
  popped = untouched;
  CHECK(cuCtxPopCurrent_v2(&popped) == CUDA_ERROR_INVALID_CONTEXT);
  CHECK(popped == untouched);
  CHECK(cuCtxPopCurrent_v2(nullptr) == CUDA_ERROR_INVALID_CONTEXT);
  CHECK(cuCtxSetCurrent(nullptr) == CUDA_SUCCESS);

  CUcontext lower = nullptr;
  CUcontext upper = nullptr;
  REQUIRE(cuCtxCreate_v2(&lower, 0, 0) == CUDA_SUCCESS);
  REQUIRE(cuCtxCreate_v2(&upper, 0, 0) == CUDA_SUCCESS);
  REQUIRE(cuCtxSetCurrent(nullptr) == CUDA_SUCCESS);
  CHECK(current() == lower);
  REQUIRE(cuCtxSetCurrent(nullptr) == CUDA_SUCCESS);
  CHECK(current() == nullptr);

  REQUIRE(cuCtxPushCurrent_v2(lower) == CUDA_SUCCESS);
  REQUIRE(cuCtxPushCurrent_v2(upper) == CUDA_SUCCESS);
  CHECK(cuCtxPopCurrent_v2(nullptr) == CUDA_SUCCESS);
  CHECK(current() == lower);
  REQUIRE(cuCtxSetCurrent(upper) == CUDA_SUCCESS);
  CHECK(cuCtxPopCurrent_v2(&popped) == CUDA_SUCCESS);
  CHECK(popped == upper);
  CHECK(current() == nullptr);
  CHECK(cuCtxDestroy_v2(lower) == CUDA_SUCCESS);
  CHECK(cuCtxDestroy_v2(upper) == CUDA_SUCCESS);
}

TEST_CASE("cuda core: a device reports the pool it was set to", "[cuda][core-cudadrv]") {
  initialise();
  CUmemoryPool current = nullptr;
  CUmemPoolProps props{};
  props.allocType = CU_MEM_ALLOCATION_TYPE_PINNED;
  props.location.type = CU_MEM_LOCATION_TYPE_DEVICE;
  props.location.id = 0;
  CUmemoryPool created = nullptr;
  REQUIRE(cuMemPoolCreate(&created, &props) == CUDA_SUCCESS);
  REQUIRE(cuDeviceSetMemPool(0, created) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGetMemPool(&current, 0) == CUDA_SUCCESS);
  CHECK(current == created);
}

TEST_CASE("cuda core: a target at the device capability loads", "[cuda][core-cudadrv]") {
  initialise();
  CUmodule module = nullptr;
  REQUIRE(cuModuleLoadData(&module, SupportedPtx) == CUDA_SUCCESS);
  CHECK(cuModuleUnload(module) == CUDA_SUCCESS);
}

TEST_CASE("cuda core: known targets above the device are refused", "[cuda][core-cudadrv]") {
  initialise();
  for (const char *source : {HigherPtx, NewestPtx}) {
    std::vector<char> buffer(4096);
    buffer[0] = 0;
    CUjit_option options[] = {CU_JIT_ERROR_LOG_BUFFER, CU_JIT_ERROR_LOG_BUFFER_SIZE_BYTES};
    void *values[] = {buffer.data(), reinterpret_cast<void *>(buffer.size())};
    CUmodule module = nullptr;
    CHECK(cuModuleLoadDataEx(&module, source, 2, options, values) == CUDA_ERROR_INVALID_PTX);
    const std::string log(buffer.data());
    CHECK(log == HigherTargetLog);
  }
}

TEST_CASE("cuda core: the ptxas log names the line of the target directive", "[cuda][core-cudadrv]") {
  initialise();
  const std::string ptx = "\n.version 3.1\n.target sm_999\n.address_size 64";
  std::vector<char> buffer(4096);
  buffer[0] = 0;
  CUjit_option options[] = {CU_JIT_ERROR_LOG_BUFFER, CU_JIT_ERROR_LOG_BUFFER_SIZE_BYTES};
  void *values[] = {buffer.data(), reinterpret_cast<void *>(buffer.size())};
  CUmodule module = nullptr;
  REQUIRE(cuModuleLoadDataEx(&module, ptx.c_str(), 2, options, values) == CUDA_ERROR_INVALID_PTX);
  CHECK(std::string(buffer.data()).contains("line 3"));
}

TEST_CASE("cuda core: an invalid PTX target is rejected with a ptxas log", "[cuda][core-cudadrv]") {
  initialise();
  std::vector<char> buffer(4096);
  buffer[0] = 0;
  CUjit_option options[] = {CU_JIT_ERROR_LOG_BUFFER, CU_JIT_ERROR_LOG_BUFFER_SIZE_BYTES};
  void *values[] = {buffer.data(), reinterpret_cast<void *>(buffer.size())};
  CUmodule module = nullptr;
  CHECK(cuModuleLoadDataEx(&module, InvalidPtx, 2, options, values) == CUDA_ERROR_INVALID_PTX);
  const std::string log(buffer.data());
  CHECK(log.contains("Unsupported .target 'sm_999'"));
  CHECK(log.contains("ptxas fatal"));
}

TEST_CASE("cuda core: the linker rejects an invalid PTX target with a ptxas log", "[cuda][core-cudadrv]") {
  initialise();
  std::vector<char> buffer(4096);
  CUjit_option options[] = {CU_JIT_ERROR_LOG_BUFFER, CU_JIT_ERROR_LOG_BUFFER_SIZE_BYTES};
  void *values[] = {buffer.data(), reinterpret_cast<void *>(buffer.size())};
  buffer[0] = 0;
  std::string ptx(InvalidPtx);
  CUlinkState link = nullptr;
  REQUIRE(cuLinkCreate_v2(2, options, values, &link) == CUDA_SUCCESS);
  CHECK(cuLinkAddData_v2(link, CU_JIT_INPUT_PTX, ptx.data(), ptx.size(), "dummy", 0, nullptr, nullptr) == CUDA_ERROR_INVALID_PTX);
  CHECK(std::string(buffer.data()).contains("ptxas fatal"));
}

TEST_CASE("cuda core: the linker refuses a target above the device", "[cuda][core-cudadrv]") {
  initialise();
  std::vector<char> buffer(4096);
  CUjit_option options[] = {CU_JIT_ERROR_LOG_BUFFER, CU_JIT_ERROR_LOG_BUFFER_SIZE_BYTES};
  void *values[] = {buffer.data(), reinterpret_cast<void *>(buffer.size())};
  buffer[0] = 0;
  std::string ptx(NewestPtx);
  CUlinkState link = nullptr;
  REQUIRE(cuLinkCreate_v2(2, options, values, &link) == CUDA_SUCCESS);
  CHECK(cuLinkAddData_v2(link, CU_JIT_INPUT_PTX, ptx.data(), ptx.size(), "dummy", 0, nullptr, nullptr) == CUDA_ERROR_INVALID_PTX);
  CHECK(std::string(buffer.data()) == HigherTargetLog);
}

TEST_CASE("cuda core: a repeated host registration is reported as such", "[cuda][core-cudadrv]") {
  initialise();
  std::vector<unsigned> memory(1024);
  void *pointer = memory.data();
  const size_t size = memory.size() * sizeof(unsigned);
  REQUIRE(cuMemHostRegister_v2(pointer, size, CU_MEMHOSTREGISTER_DEVICEMAP) == CUDA_SUCCESS);
  CHECK(cuMemHostRegister_v2(pointer, size, CU_MEMHOSTREGISTER_DEVICEMAP) == CUDA_ERROR_HOST_MEMORY_ALREADY_REGISTERED);
  REQUIRE(cuMemHostUnregister(pointer) == CUDA_SUCCESS);
  REQUIRE(cuMemHostRegister_v2(pointer, size, CU_MEMHOSTREGISTER_DEVICEMAP) == CUDA_SUCCESS);
  CHECK(cuMemHostUnregister(pointer) == CUDA_SUCCESS);
}

TEST_CASE("cuda core: a module's globals share one allocation", "[cuda][core-cudadrv]") {
  initialise();
  CUmodule module = nullptr;
  REQUIRE(cuModuleLoadData(&module, SupportedPtx) == CUDA_SUCCESS);
  const auto allocations = fixture.allocationCount();
  fixture.describeGlobal("probe_first", 4);
  fixture.describeGlobal("probe_second", 8);
  fixture.expectGlobalBinding("probe_first", 0, {});
  fixture.expectGlobalBinding("probe_second", 256, {});
  CUdeviceptr first = 0;
  CUdeviceptr second = 0;
  size_t firstBytes = 0;
  size_t secondBytes = 0;
  REQUIRE(cuModuleGetGlobal_v2(&first, &firstBytes, module, "probe_first") == CUDA_SUCCESS);
  REQUIRE(cuModuleGetGlobal_v2(&second, &secondBytes, module, "probe_second") == CUDA_SUCCESS);
  CHECK(firstBytes == 4);
  CHECK(secondBytes == 8);
  CHECK(second - first == 256);
  CHECK(fixture.allocationCount() == allocations + 1);
  CUdeviceptr base = 0;
  size_t extent = 0;
  REQUIRE(cuMemGetAddressRange_v2(&base, &extent, first) == CUDA_SUCCESS);
  CHECK(base == first);
  CHECK(extent == 4);
  REQUIRE(cuMemGetAddressRange_v2(&base, &extent, second) == CUDA_SUCCESS);
  CHECK(base == second);
  CHECK(extent == 8);
  uint64_t start = 0;
  REQUIRE(cuPointerGetAttribute(&start, CU_POINTER_ATTRIBUTE_RANGE_START_ADDR, second) == CUDA_SUCCESS);
  CHECK(start == second);
  uint64_t size = 0;
  REQUIRE(cuPointerGetAttribute(&size, CU_POINTER_ATTRIBUTE_RANGE_SIZE, second) == CUDA_SUCCESS);
  CHECK(size == 8);
  REQUIRE(cuModuleUnload(module) == CUDA_SUCCESS);
  CHECK(fixture.allocationCount() == allocations);
}
