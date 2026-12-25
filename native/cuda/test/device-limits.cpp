#include <algorithm>
#include <array>
#include <bit>
#include <chrono>
#include <cstddef>
#include <cstdint>
#include <cstring>
#include <initializer_list>
#include <iterator>
#include <limits>
#include <string>
#include <utility>
#include <vector>

#ifdef __linux__
  #include <dlfcn.h>
#endif

#include <catch2/catch_test_macros.hpp>
#include <catch2/generators/catch_generators.hpp>
#include <cuda.h>
#include <cuda_runtime_api.h>

#include <gemstone/test_support.hpp>
#include <gemstone_target_limits.hpp>

#include "../../rpc/test/rpc_fixture.hpp"
#include <environment_keys.hpp>

#ifdef interface
  #undef interface
#endif

extern "C" CUresult cuCtxCreate_v2(CUcontext *context, unsigned flags, CUdevice device);

namespace {

gemstone_test::RpcFixture fixture;
const std::string Endpoint = fixture.endpoint();
const gemstone_test::Environment RpcEndpoint(gemstone::environment::RpcEndpoint, Endpoint.c_str());
const gemstone_test::Environment RpcClient(gemstone::environment::RpcClientId, "42");

constexpr size_t DefaultHeap = size_t{8} << 20;

constexpr char LocalLoad[] = R"PTX(.version 7.8
.target sm_89
.address_size 64

.visible .entry local_load(.param .u64 out, .param .u64 offset)
{
  .local .align 16 .b8 depot[64];
  .reg .u64 %rd<4>;
  .reg .u16 %rs<2>;

  ld.param.u64 %rd0, [out];
  ld.param.u64 %rd1, [offset];
  mov.u64 %rd2, depot;
  st.local.u8 [%rd2], 1;
  add.u64 %rd3, %rd2, %rd1;
  ld.local.u8 %rs1, [%rd3];
  st.global.u8 [%rd0], %rs1;
  ret;
}
)PTX";

CUcontext createContext() {
  REQUIRE(cuInit(0) == CUDA_SUCCESS);
  CUcontext context = nullptr;
  REQUIRE(cuCtxCreate_v2(&context, 0, 0) == CUDA_SUCCESS);
  return context;
}

size_t limit(CUlimit id) {
  size_t value = 0;
  REQUIRE(cuCtxGetLimit(&value, id) == CUDA_SUCCESS);
  return value;
}

size_t heapLimit() { return limit(CU_LIMIT_MALLOC_HEAP_SIZE); }

constexpr size_t MiB = size_t{1} << 20;
constexpr size_t MaxPersistingL2Bytes = 23068672;
constexpr size_t MaxPendingLaunchCount = 599186;
constexpr size_t SizeMax = std::numeric_limits<size_t>::max();

struct LimitRow {
  size_t requested;
  CUresult status;
  size_t readBack;
};

template <size_t N> void checkLimitSweep(CUlimit id, const LimitRow (&rows)[N]) {
  for (const auto &row : rows) {
    CHECK(cuCtxSetLimit(id, row.requested) == row.status);
    CHECK(limit(id) == row.readBack);
  }
}

constexpr LimitRow PersistingL2Probe[] = {
    {.requested = 0, .status = CUDA_SUCCESS, .readBack = 0},
    {.requested = 1, .status = CUDA_SUCCESS, .readBack = 2 * MiB},
    {.requested = 4096, .status = CUDA_SUCCESS, .readBack = 2 * MiB},
    {.requested = 1 * MiB, .status = CUDA_SUCCESS, .readBack = 2 * MiB},
    {.requested = MaxPersistingL2Bytes, .status = CUDA_SUCCESS, .readBack = MaxPersistingL2Bytes},
    {.requested = MaxPersistingL2Bytes + 1, .status = CUDA_ERROR_INVALID_VALUE, .readBack = MaxPersistingL2Bytes},
    {.requested = 2 * MaxPersistingL2Bytes, .status = CUDA_ERROR_INVALID_VALUE, .readBack = MaxPersistingL2Bytes},
    {.requested = 32 * MiB, .status = CUDA_ERROR_INVALID_VALUE, .readBack = MaxPersistingL2Bytes},
    {.requested = SizeMax, .status = CUDA_ERROR_INVALID_VALUE, .readBack = MaxPersistingL2Bytes},
};

constexpr LimitRow PersistingL2Steps[] = {
    {.requested = 2 * MiB, .status = CUDA_SUCCESS, .readBack = 2 * MiB},
    {.requested = (2 * MiB) + 1, .status = CUDA_SUCCESS, .readBack = 4 * MiB},
    {.requested = (2 * MiB) + 4096, .status = CUDA_SUCCESS, .readBack = 4 * MiB},
    {.requested = 3 * MiB, .status = CUDA_SUCCESS, .readBack = 4 * MiB},
    {.requested = (3 * MiB) + 1, .status = CUDA_SUCCESS, .readBack = 4 * MiB},
    {.requested = 4 * MiB, .status = CUDA_SUCCESS, .readBack = 4 * MiB},
    {.requested = (4 * MiB) - 1, .status = CUDA_SUCCESS, .readBack = 4 * MiB},
    {.requested = 5 * MiB, .status = CUDA_SUCCESS, .readBack = 6 * MiB},
    {.requested = 6 * MiB, .status = CUDA_SUCCESS, .readBack = 6 * MiB},
    {.requested = 7 * MiB, .status = CUDA_SUCCESS, .readBack = 8 * MiB},
    {.requested = 8 * MiB, .status = CUDA_SUCCESS, .readBack = 8 * MiB},
    {.requested = 9 * MiB, .status = CUDA_SUCCESS, .readBack = 10 * MiB},
    {.requested = 10 * MiB, .status = CUDA_SUCCESS, .readBack = 10 * MiB},
    {.requested = 16 * MiB, .status = CUDA_SUCCESS, .readBack = 16 * MiB},
    {.requested = 21 * MiB, .status = CUDA_SUCCESS, .readBack = 22 * MiB},
    {.requested = (22 * MiB) - 1, .status = CUDA_SUCCESS, .readBack = 22 * MiB},
    {.requested = 22 * MiB, .status = CUDA_SUCCESS, .readBack = 22 * MiB},
};

constexpr LimitRow PendingLaunchProbe[] = {
    {.requested = 0, .status = CUDA_SUCCESS, .readBack = 32},
    {.requested = 1, .status = CUDA_SUCCESS, .readBack = 32},
    {.requested = 31, .status = CUDA_SUCCESS, .readBack = 32},
    {.requested = 32, .status = CUDA_SUCCESS, .readBack = 32},
    {.requested = 33, .status = CUDA_SUCCESS, .readBack = 33},
    {.requested = 2048, .status = CUDA_SUCCESS, .readBack = 2048},
    {.requested = 2049, .status = CUDA_SUCCESS, .readBack = 2049},
    {.requested = 1 << 16, .status = CUDA_SUCCESS, .readBack = 1 << 16},
    {.requested = MaxPendingLaunchCount - 1, .status = CUDA_SUCCESS, .readBack = MaxPendingLaunchCount - 1},
    {.requested = MaxPendingLaunchCount, .status = CUDA_SUCCESS, .readBack = MaxPendingLaunchCount},
    {.requested = MaxPendingLaunchCount + 1, .status = CUDA_SUCCESS, .readBack = MaxPendingLaunchCount},
    {.requested = 1 << 20, .status = CUDA_SUCCESS, .readBack = MaxPendingLaunchCount},
    {.requested = 1 << 24, .status = CUDA_SUCCESS, .readBack = MaxPendingLaunchCount},
    {.requested = 1 << 30, .status = CUDA_SUCCESS, .readBack = MaxPendingLaunchCount},
    {.requested = size_t{1} << 31, .status = CUDA_SUCCESS, .readBack = MaxPendingLaunchCount},
    {.requested = SizeMax, .status = CUDA_SUCCESS, .readBack = MaxPendingLaunchCount},
};

CUfunc_cache cacheConfig() {
  auto config = static_cast<CUfunc_cache>(-1);
  REQUIRE(cuCtxGetCacheConfig(&config) == CUDA_SUCCESS);
  return config;
}

#ifdef __linux__
constexpr size_t Cuda11PropertiesBytes = 728;
constexpr size_t Cuda11WarpSize = 308;
constexpr size_t Cuda11MultiProcessorCount = 388;
constexpr size_t Cuda11MaxThreadsPerMultiProcessor = 624;
constexpr size_t Cuda11SharedMemPerBlockOptin = 696;
constexpr size_t Cuda12PropertiesBytes = 1032;
#endif

using GetDeviceProperties = cudaError_t (*)(void *, int);

#ifdef __linux__
template <class Function> Function versionedSymbol(const char *name, const char *version) {
  return reinterpret_cast<Function>(dlvsym(RTLD_DEFAULT, name, version));
}
#endif

template <size_t Offset, class T, size_t N> T legacyField(const std::array<std::byte, N> &properties) {
  T value{};
  std::memcpy(&value, properties.data() + Offset, sizeof value);
  return value;
}

} // namespace

TEST_CASE("CUDA reports the bus width and L2 size of its target's reference card", "[cuda][limits]") {
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "sm_89");
  int bus = 0;
  int l2 = 0;
  REQUIRE(cudaDeviceGetAttribute(&bus, cudaDevAttrGlobalMemoryBusWidth, 0) == cudaSuccess);
  REQUIRE(cudaDeviceGetAttribute(&l2, cudaDevAttrL2CacheSize, 0) == cudaSuccess);
  CHECK(bus == 128);
  CHECK(l2 == 32 * 1024 * 1024);
}

TEST_CASE("CUDA keeps its fixed bus width and L2 size for a target with no reference card", "[cuda][limits]") {
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "sm_37");
  int bus = 0;
  int l2 = 0;
  REQUIRE(cudaDeviceGetAttribute(&bus, cudaDevAttrGlobalMemoryBusWidth, 0) == cudaSuccess);
  REQUIRE(cudaDeviceGetAttribute(&l2, cudaDevAttrL2CacheSize, 0) == cudaSuccess);
  CHECK(bus == 128);
  CHECK(l2 == 4 * 1024 * 1024);
}

TEST_CASE("CUDA malloc heap limit defaults to 8 MiB and follows cuCtxSetLimit", "[cuda][limits]") {
  auto *const context = createContext();
  CHECK(heapLimit() == DefaultHeap);
  REQUIRE(cuCtxSetLimit(CU_LIMIT_MALLOC_HEAP_SIZE, size_t{64} << 20) == CUDA_SUCCESS);
  CHECK(heapLimit() == (size_t{64} << 20));
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("CUDA malloc heap limit is per context", "[cuda][limits]") {
  auto *const first = createContext();
  REQUIRE(cuCtxSetLimit(CU_LIMIT_MALLOC_HEAP_SIZE, size_t{1} << 20) == CUDA_SUCCESS);
  auto *const second = createContext();
  CHECK(heapLimit() == DefaultHeap);
  REQUIRE(cuCtxSetCurrent(first) == CUDA_SUCCESS);
  CHECK(heapLimit() == (size_t{1} << 20));
  CHECK(cuCtxDestroy_v2(second) == CUDA_SUCCESS);
  CHECK(cuCtxDestroy_v2(first) == CUDA_SUCCESS);
}

TEST_CASE("CUDA malloc heap limit beyond the session allocation size is out of memory", "[cuda][limits]") {
  auto *const context = createContext();
  CHECK(cuCtxSetLimit(CU_LIMIT_MALLOC_HEAP_SIZE, size_t{4} << 30) == CUDA_ERROR_OUT_OF_MEMORY);
  CHECK(heapLimit() == DefaultHeap);
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("CUDA cache config defaults to prefer none and reads back each accepted value", "[cuda][limits]") {
  auto *const context = createContext();
  CHECK(cacheConfig() == CU_FUNC_CACHE_PREFER_NONE);
  for (const auto config : {CU_FUNC_CACHE_PREFER_NONE, CU_FUNC_CACHE_PREFER_SHARED, CU_FUNC_CACHE_PREFER_L1, CU_FUNC_CACHE_PREFER_EQUAL}) {
    REQUIRE(cuCtxSetCacheConfig(config) == CUDA_SUCCESS);
    CHECK(cacheConfig() == config);
  }
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("CUDA cache config rejects values outside its enum and keeps the stored value", "[cuda][limits]") {
  auto *const context = createContext();
  REQUIRE(cuCtxSetCacheConfig(CU_FUNC_CACHE_PREFER_L1) == CUDA_SUCCESS);
  CHECK(cuCtxSetCacheConfig(static_cast<CUfunc_cache>(4)) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuCtxSetCacheConfig(static_cast<CUfunc_cache>(-1)) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cacheConfig() == CU_FUNC_CACHE_PREFER_L1);
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("CUDA cache config is per context", "[cuda][limits]") {
  auto *const first = createContext();
  REQUIRE(cuCtxSetCacheConfig(CU_FUNC_CACHE_PREFER_L1) == CUDA_SUCCESS);
  auto *const second = createContext();
  CHECK(cacheConfig() == CU_FUNC_CACHE_PREFER_NONE);
  REQUIRE(cuCtxSetCacheConfig(CU_FUNC_CACHE_PREFER_EQUAL) == CUDA_SUCCESS);
  REQUIRE(cuCtxSetCurrent(first) == CUDA_SUCCESS);
  CHECK(cacheConfig() == CU_FUNC_CACHE_PREFER_L1);
  CHECK(cuCtxDestroy_v2(second) == CUDA_SUCCESS);
  CHECK(cuCtxDestroy_v2(first) == CUDA_SUCCESS);
}

TEST_CASE("CUDA shared memory config reads four byte banks and accepts the first three values", "[cuda][limits]") {
  auto *const context = createContext();
  CUsharedconfig config = CU_SHARED_MEM_CONFIG_DEFAULT_BANK_SIZE;
  REQUIRE(cuCtxGetSharedMemConfig(&config) == CUDA_SUCCESS);
  CHECK(config == CU_SHARED_MEM_CONFIG_FOUR_BYTE_BANK_SIZE);
  for (const auto accepted : {0, 1, 2}) {
    REQUIRE(cuCtxSetSharedMemConfig(static_cast<CUsharedconfig>(accepted)) == CUDA_SUCCESS);
    REQUIRE(cuCtxGetSharedMemConfig(&config) == CUDA_SUCCESS);
    CHECK(config == CU_SHARED_MEM_CONFIG_FOUR_BYTE_BANK_SIZE);
  }
  for (const auto rejected : {3, -1, 4}) {
    CHECK(cuCtxSetSharedMemConfig(static_cast<CUsharedconfig>(rejected)) == CUDA_ERROR_INVALID_VALUE);
  }
  REQUIRE(cuCtxGetSharedMemConfig(&config) == CUDA_SUCCESS);
  CHECK(config == CU_SHARED_MEM_CONFIG_FOUR_BYTE_BANK_SIZE);
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("CUDA context limits default to the values the driver reports", "[cuda][limits]") {
  auto *const context = createContext();
  CHECK(limit(CU_LIMIT_STACK_SIZE) == 1024);
  CHECK(limit(CU_LIMIT_PRINTF_FIFO_SIZE) == 1671168);
  CHECK(limit(CU_LIMIT_DEV_RUNTIME_SYNC_DEPTH) == 2);
  CHECK(limit(CU_LIMIT_DEV_RUNTIME_PENDING_LAUNCH_COUNT) == 2048);
  CHECK(limit(CU_LIMIT_MAX_L2_FETCH_GRANULARITY) == 64);
  CHECK(limit(CU_LIMIT_PERSISTING_L2_CACHE_SIZE) == 6291456);
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("CUDA context limits read back the value set", "[cuda][limits]") {
  auto *const context = createContext();
  REQUIRE(cuCtxSetLimit(CU_LIMIT_STACK_SIZE, 2048) == CUDA_SUCCESS);
  REQUIRE(cuCtxSetLimit(CU_LIMIT_PRINTF_FIFO_SIZE, size_t{2} << 20) == CUDA_SUCCESS);
  REQUIRE(cuCtxSetLimit(CU_LIMIT_DEV_RUNTIME_PENDING_LAUNCH_COUNT, 4096) == CUDA_SUCCESS);
  CHECK(limit(CU_LIMIT_STACK_SIZE) == 2048);
  CHECK(limit(CU_LIMIT_PRINTF_FIFO_SIZE) == (size_t{2} << 20));
  CHECK(limit(CU_LIMIT_DEV_RUNTIME_PENDING_LAUNCH_COUNT) == 4096);
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("CUDA query-only context limits report the driver's values and reject sets", "[cuda][limits]") {
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "sm_89");
  auto *const context = createContext();
  CHECK(limit(CU_LIMIT_SHMEM_SIZE) == 101376);
  CHECK(limit(CU_LIMIT_CIG_ENABLED) == 0);
  CHECK(cuCtxSetLimit(CU_LIMIT_SHMEM_SIZE, 1) == CUDA_ERROR_NOT_PERMITTED);
  CHECK(cuCtxSetLimit(CU_LIMIT_CIG_ENABLED, 1) == CUDA_ERROR_NOT_PERMITTED);
  CHECK(limit(CU_LIMIT_SHMEM_SIZE) == 101376);
  CHECK(limit(CU_LIMIT_CIG_ENABLED) == 0);
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("CUDA context limits replay the probe sweep of the RTX 4060 Ti driver", "[cuda][limits]") {
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "sm_89");
  auto *const context = createContext();
  constexpr size_t defaults[] = {1024, 1671168, 8388608, 2, 2048, 64, 6291456, 101376, 0};
  for (size_t id = 0; id < std::size(defaults); ++id) {
    CHECK(limit(static_cast<CUlimit>(id)) == defaults[id]);
  }
  size_t value = 0;
  CHECK(cuCtxGetLimit(&value, static_cast<CUlimit>(9)) == CUDA_ERROR_UNSUPPORTED_LIMIT);
  REQUIRE(cuCtxSetLimit(CU_LIMIT_STACK_SIZE, 4096) == CUDA_SUCCESS);
  CHECK(limit(CU_LIMIT_STACK_SIZE) == 4096);
  REQUIRE(cuCtxSetLimit(CU_LIMIT_MALLOC_HEAP_SIZE, DefaultHeap) == CUDA_SUCCESS);
  CHECK(limit(CU_LIMIT_MALLOC_HEAP_SIZE) == DefaultHeap);
  CHECK(cuCtxSetLimit(static_cast<CUlimit>(99), 1) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(cuCtxSetLimit(CU_LIMIT_DEV_RUNTIME_SYNC_DEPTH, 1) == CUDA_SUCCESS);
  CHECK(limit(CU_LIMIT_DEV_RUNTIME_SYNC_DEPTH) == 1);
  REQUIRE(cuCtxSetLimit(CU_LIMIT_DEV_RUNTIME_SYNC_DEPTH, 3) == CUDA_SUCCESS);
  CHECK(limit(CU_LIMIT_DEV_RUNTIME_SYNC_DEPTH) == 3);
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("CUDA context limits replay the probe's shared memory and pending launch sequence", "[cuda][limits]") {
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "sm_89");
  auto *const context = createContext();
  CHECK(limit(CU_LIMIT_SHMEM_SIZE) == 101376);
  CHECK(cuCtxSetLimit(CU_LIMIT_SHMEM_SIZE, 1) == CUDA_ERROR_NOT_PERMITTED);
  CHECK(cuCtxSetLimit(CU_LIMIT_CIG_ENABLED, 1) == CUDA_ERROR_NOT_PERMITTED);
  CHECK(limit(CU_LIMIT_CIG_ENABLED) == 0);
  REQUIRE(cuCtxSetLimit(CU_LIMIT_STACK_SIZE, 0) == CUDA_SUCCESS);
  CHECK(limit(CU_LIMIT_STACK_SIZE) == 0);
  REQUIRE(cuCtxSetLimit(CU_LIMIT_STACK_SIZE, 1024) == CUDA_SUCCESS);
  REQUIRE(cuCtxSetLimit(CU_LIMIT_DEV_RUNTIME_PENDING_LAUNCH_COUNT, 1) == CUDA_SUCCESS);
  CHECK(limit(CU_LIMIT_DEV_RUNTIME_PENDING_LAUNCH_COUNT) == 32);
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("CUDA persisting L2 limit rounds to 2 MiB and rejects sizes above the card's maximum", "[cuda][limits]") {
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "sm_89");
  int maximum = 0;
  REQUIRE(cudaDeviceGetAttribute(&maximum, cudaDevAttrMaxPersistingL2CacheSize, 0) == cudaSuccess);
  CHECK(std::cmp_equal(maximum, MaxPersistingL2Bytes));
  auto *const context = createContext();
  CHECK(limit(CU_LIMIT_PERSISTING_L2_CACHE_SIZE) == 6291456);
  checkLimitSweep(CU_LIMIT_PERSISTING_L2_CACHE_SIZE, PersistingL2Probe);
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("CUDA persisting L2 limit rounds each request up to the next 2 MiB step", "[cuda][limits]") {
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "sm_89");
  auto *const context = createContext();
  checkLimitSweep(CU_LIMIT_PERSISTING_L2_CACHE_SIZE, PersistingL2Steps);
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("CUDA pending launch count clamps to the driver's maximum without an error", "[cuda][limits]") {
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "sm_89");
  auto *const context = createContext();
  CHECK(limit(CU_LIMIT_DEV_RUNTIME_PENDING_LAUNCH_COUNT) == 2048);
  checkLimitSweep(CU_LIMIT_DEV_RUNTIME_PENDING_LAUNCH_COUNT, PendingLaunchProbe);
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("CUDA shared memory attributes come from the selected target's description", "[cuda][limits]") {
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "sm_89");
  auto *const context = createContext();
  int optin = 0;
  int perSm = 0;
  REQUIRE(cudaDeviceGetAttribute(&optin, cudaDevAttrMaxSharedMemoryPerBlockOptin, 0) == cudaSuccess);
  REQUIRE(cudaDeviceGetAttribute(&perSm, cudaDevAttrMaxSharedMemoryPerMultiprocessor, 0) == cudaSuccess);
  CHECK(optin == 101376);
  CHECK(perSm == 102400);
  CHECK(limit(CU_LIMIT_SHMEM_SIZE) == static_cast<size_t>(optin));
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("CUDA shared memory attributes follow a smaller target's description", "[cuda][limits]") {
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "sm_75");
  auto *const context = createContext();
  int optin = 0;
  int perSm = 0;
  REQUIRE(cudaDeviceGetAttribute(&optin, cudaDevAttrMaxSharedMemoryPerBlockOptin, 0) == cudaSuccess);
  REQUIRE(cudaDeviceGetAttribute(&perSm, cudaDevAttrMaxSharedMemoryPerMultiprocessor, 0) == cudaSuccess);
  CHECK(optin == 65536);
  CHECK(perSm == 65536);
  CHECK(limit(CU_LIMIT_SHMEM_SIZE) == static_cast<size_t>(optin));
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("CUDA stack and device sync depth limits are per context", "[cuda][limits]") {
  auto *const first = createContext();
  REQUIRE(cuCtxSetLimit(CU_LIMIT_STACK_SIZE, 2048) == CUDA_SUCCESS);
  REQUIRE(cuCtxSetLimit(CU_LIMIT_DEV_RUNTIME_SYNC_DEPTH, 5) == CUDA_SUCCESS);
  auto *const second = createContext();
  CHECK(limit(CU_LIMIT_STACK_SIZE) == 1024);
  CHECK(limit(CU_LIMIT_DEV_RUNTIME_SYNC_DEPTH) == 2);
  REQUIRE(cuCtxSetLimit(CU_LIMIT_DEV_RUNTIME_SYNC_DEPTH, 7) == CUDA_SUCCESS);
  CHECK(limit(CU_LIMIT_DEV_RUNTIME_SYNC_DEPTH) == 7);
  REQUIRE(cuCtxSetCurrent(first) == CUDA_SUCCESS);
  CHECK(limit(CU_LIMIT_STACK_SIZE) == 2048);
  CHECK(limit(CU_LIMIT_DEV_RUNTIME_SYNC_DEPTH) == 5);
  CHECK(cuCtxDestroy_v2(second) == CUDA_SUCCESS);
  CHECK(cuCtxDestroy_v2(first) == CUDA_SUCCESS);
}

TEST_CASE("CUDA local loads reach as far below the stack top as the stack limit, as on the RTX 4060 Ti", "[cuda][limits]") {
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "sm_89");
  const auto [stack, offset, expected] = GENERATE(table<size_t, int, CUresult>({{1024, -960, CUDA_SUCCESS},
                                                                                {1024, -961, CUDA_ERROR_ILLEGAL_ADDRESS},
                                                                                {4096, -4032, CUDA_SUCCESS},
                                                                                {4096, -4033, CUDA_ERROR_ILLEGAL_ADDRESS},
                                                                                {1024, 639, CUDA_SUCCESS},
                                                                                {1024, 640, CUDA_ERROR_ILLEGAL_ADDRESS}}));
  CAPTURE(stack, offset);
  auto *const context = createContext();
  REQUIRE(cuCtxSetLimit(CU_LIMIT_STACK_SIZE, stack) == CUDA_SUCCESS);
  CUmodule module = nullptr;
  CUfunction function = nullptr;
  REQUIRE(cuModuleLoadData(&module, LocalLoad) == CUDA_SUCCESS);
  REQUIRE(cuModuleGetFunction(&function, module, "local_load") == CUDA_SUCCESS);
  CUdeviceptr out = 0;
  REQUIRE(cuMemAlloc(&out, 1) == CUDA_SUCCESS);
  int64_t address = offset;
  void *arguments[] = {&out, &address};
  REQUIRE(cuLaunchKernel(function, 1, 1, 1, 1, 1, 1, 0, nullptr, arguments, nullptr) == CUDA_SUCCESS);
  CHECK(cuCtxSynchronize() == expected);
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("CUDA context limit CIG shared memory fallback is unsupported", "[cuda][limits]") {
  auto *const context = createContext();
  size_t value = 0;
  CHECK(cuCtxGetLimit(&value, CU_LIMIT_CIG_SHMEM_FALLBACK_ENABLED) == CUDA_ERROR_UNSUPPORTED_LIMIT);
  CHECK(cuCtxSetLimit(CU_LIMIT_CIG_SHMEM_FALLBACK_ENABLED, 1) == CUDA_ERROR_UNSUPPORTED_LIMIT);
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("CUDA context limit ids beyond the driver's enum are invalid values", "[cuda][limits]") {
  auto *const context = createContext();
  const auto unknown = static_cast<CUlimit>(99);
  size_t value = 0;
  CHECK(cuCtxGetLimit(&value, unknown) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuCtxSetLimit(unknown, 1) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("CUDA runtime device limits reach the context limit", "[cuda][limits]") {
  size_t value = 0;
  REQUIRE(cudaDeviceGetLimit(&value, cudaLimitMallocHeapSize) == cudaSuccess);
  CHECK(value == DefaultHeap);
  REQUIRE(cudaDeviceSetLimit(cudaLimitMallocHeapSize, size_t{32} << 20) == cudaSuccess);
  REQUIRE(cudaDeviceGetLimit(&value, cudaLimitMallocHeapSize) == cudaSuccess);
  CHECK(value == (size_t{32} << 20));
  CHECK(cudaDeviceGetLimit(nullptr, cudaLimitMallocHeapSize) == cudaErrorInvalidValue);
}

TEST_CASE("CUDA reports the multiprocessors, clocks, memory, bus and L2 of the selected device preset", "[cuda][limits]") {
  const gemstone_test::Environment device(gemstone::environment::Device, "GeForce RTX 5080");
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "sm_120");
  REQUIRE(cuInit(0) == CUDA_SUCCESS);
  int multiprocessors = 0;
  int clockRate = 0;
  int memoryClockRate = 0;
  int bus = 0;
  int l2 = 0;
  REQUIRE(cudaDeviceGetAttribute(&multiprocessors, cudaDevAttrMultiProcessorCount, 0) == cudaSuccess);
  REQUIRE(cudaDeviceGetAttribute(&clockRate, cudaDevAttrClockRate, 0) == cudaSuccess);
  REQUIRE(cudaDeviceGetAttribute(&memoryClockRate, cudaDevAttrMemoryClockRate, 0) == cudaSuccess);
  REQUIRE(cudaDeviceGetAttribute(&bus, cudaDevAttrGlobalMemoryBusWidth, 0) == cudaSuccess);
  REQUIRE(cudaDeviceGetAttribute(&l2, cudaDevAttrL2CacheSize, 0) == cudaSuccess);
  CHECK(multiprocessors == 84);
  CHECK(clockRate == 2617000);
  CHECK(memoryClockRate == 15000000);
  CHECK(bus == 256);
  CHECK(l2 == 64 * 1024 * 1024);

  size_t bytes = 0;
  REQUIRE(cuDeviceTotalMem_v2(&bytes, 0) == CUDA_SUCCESS);
  CHECK(bytes == size_t{16} << 30);

  char name[64]{};
  REQUIRE(cuDeviceGetName(name, sizeof(name), 0) == CUDA_SUCCESS);
  CHECK(std::string(name) == "GeForce RTX 5080");

  cudaDeviceProp properties{};
  REQUIRE(cudaGetDeviceProperties(&properties, 0) == cudaSuccess);
  CHECK(std::string(properties.name) == "GeForce RTX 5080");
  CHECK(properties.multiProcessorCount == 84);
  CHECK(properties.totalGlobalMem == size_t{16} << 30);
}

TEST_CASE("CUDA device properties report the sm_89 card's limits past the legacy prefix", "[cuda][limits]") {
  const gemstone_test::Environment device(gemstone::environment::Device, "GeForce RTX 4060 Ti");
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "sm_89");
  cudaDeviceProp properties{};
  std::memset(&properties, 0xff, sizeof properties);
  REQUIRE(cudaGetDeviceProperties(&properties, 0) == cudaSuccess);
  CHECK(std::string(properties.name) == "GeForce RTX 4060 Ti");
  CHECK(properties.multiProcessorCount == 34);
  CHECK(properties.totalGlobalMem == size_t{16} << 30);
  CHECK(properties.sharedMemPerBlock == 49152);
  CHECK(properties.sharedMemPerBlockOptin == 101376);
  CHECK(properties.sharedMemPerMultiprocessor == 102400);
  CHECK(properties.reservedSharedMemPerBlock == 1024);
  CHECK(properties.maxBlocksPerMultiProcessor == 24);
  CHECK(properties.maxThreadsPerMultiProcessor == 1536);
  CHECK(properties.regsPerMultiprocessor == 65536);
  CHECK(properties.managedMemory == 1);
  CHECK(properties.concurrentManagedAccess == 1);
  CHECK(properties.memoryPoolsSupported == 1);
  CHECK(properties.cooperativeLaunch == 1);
  CHECK(properties.warpSize == 32);
  CHECK(properties.maxThreadsPerBlock == 1024);
  CHECK(properties.major == 8);
  CHECK(properties.minor == 9);
  CHECK(properties.l2CacheSize == 32 << 20);
  CHECK(properties.memoryBusWidth == 128);
  CHECK(properties.persistingL2CacheMaxSize == 23068672);
  CHECK(cudaGetDeviceProperties(nullptr, 0) == cudaErrorInvalidValue);
}

TEST_CASE("CUDA device properties mirror every device attribute they carry", "[cuda][limits]") {
  const gemstone_test::Environment device(gemstone::environment::Device, "GeForce RTX 4060 Ti");
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "sm_89");
  cudaDeviceProp properties{};
  std::memset(&properties, 0xff, sizeof properties);
  REQUIRE(cudaGetDeviceProperties(&properties, 0) == cudaSuccess);
  const auto mirrors = [](auto field, cudaDeviceAttr attribute) {
    int expected = -1;
    REQUIRE(cudaDeviceGetAttribute(&expected, attribute, 0) == cudaSuccess);
    CHECK(std::cmp_equal(field, expected));
  };
  mirrors(properties.sharedMemPerBlock, cudaDevAttrMaxSharedMemoryPerBlock);
  mirrors(properties.regsPerBlock, cudaDevAttrMaxRegistersPerBlock);
  mirrors(properties.warpSize, cudaDevAttrWarpSize);
  mirrors(properties.memPitch, cudaDevAttrMaxPitch);
  mirrors(properties.maxThreadsPerBlock, cudaDevAttrMaxThreadsPerBlock);
  mirrors(properties.maxThreadsDim[0], cudaDevAttrMaxBlockDimX);
  mirrors(properties.maxThreadsDim[1], cudaDevAttrMaxBlockDimY);
  mirrors(properties.maxThreadsDim[2], cudaDevAttrMaxBlockDimZ);
  mirrors(properties.maxGridSize[0], cudaDevAttrMaxGridDimX);
  mirrors(properties.maxGridSize[1], cudaDevAttrMaxGridDimY);
  mirrors(properties.maxGridSize[2], cudaDevAttrMaxGridDimZ);
  mirrors(properties.totalConstMem, cudaDevAttrTotalConstantMemory);
  mirrors(properties.major, cudaDevAttrComputeCapabilityMajor);
  mirrors(properties.minor, cudaDevAttrComputeCapabilityMinor);
  mirrors(properties.textureAlignment, cudaDevAttrTextureAlignment);
  mirrors(properties.texturePitchAlignment, cudaDevAttrTexturePitchAlignment);
  mirrors(properties.multiProcessorCount, cudaDevAttrMultiProcessorCount);
  mirrors(properties.integrated, cudaDevAttrIntegrated);
  mirrors(properties.canMapHostMemory, cudaDevAttrCanMapHostMemory);
  mirrors(properties.maxTexture1D, cudaDevAttrMaxTexture1DWidth);
  mirrors(properties.maxTexture1DMipmap, cudaDevAttrMaxTexture1DMipmappedWidth);
  mirrors(properties.maxTexture2D[0], cudaDevAttrMaxTexture2DWidth);
  mirrors(properties.maxTexture2D[1], cudaDevAttrMaxTexture2DHeight);
  mirrors(properties.maxTexture2DMipmap[0], cudaDevAttrMaxTexture2DMipmappedWidth);
  mirrors(properties.maxTexture2DMipmap[1], cudaDevAttrMaxTexture2DMipmappedHeight);
  mirrors(properties.maxTexture2DLinear[0], cudaDevAttrMaxTexture2DLinearWidth);
  mirrors(properties.maxTexture2DLinear[1], cudaDevAttrMaxTexture2DLinearHeight);
  mirrors(properties.maxTexture2DLinear[2], cudaDevAttrMaxTexture2DLinearPitch);
  mirrors(properties.maxTexture2DGather[0], cudaDevAttrMaxTexture2DGatherWidth);
  mirrors(properties.maxTexture2DGather[1], cudaDevAttrMaxTexture2DGatherHeight);
  mirrors(properties.maxTexture3D[0], cudaDevAttrMaxTexture3DWidth);
  mirrors(properties.maxTexture3D[1], cudaDevAttrMaxTexture3DHeight);
  mirrors(properties.maxTexture3D[2], cudaDevAttrMaxTexture3DDepth);
  mirrors(properties.maxTexture3DAlt[0], cudaDevAttrMaxTexture3DWidthAlt);
  mirrors(properties.maxTexture3DAlt[1], cudaDevAttrMaxTexture3DHeightAlt);
  mirrors(properties.maxTexture3DAlt[2], cudaDevAttrMaxTexture3DDepthAlt);
  mirrors(properties.maxTextureCubemap, cudaDevAttrMaxTextureCubemapWidth);
  mirrors(properties.maxTexture1DLayered[0], cudaDevAttrMaxTexture1DLayeredWidth);
  mirrors(properties.maxTexture1DLayered[1], cudaDevAttrMaxTexture1DLayeredLayers);
  mirrors(properties.maxTexture2DLayered[0], cudaDevAttrMaxTexture2DLayeredWidth);
  mirrors(properties.maxTexture2DLayered[1], cudaDevAttrMaxTexture2DLayeredHeight);
  mirrors(properties.maxTexture2DLayered[2], cudaDevAttrMaxTexture2DLayeredLayers);
  mirrors(properties.maxTextureCubemapLayered[0], cudaDevAttrMaxTextureCubemapLayeredWidth);
  mirrors(properties.maxTextureCubemapLayered[1], cudaDevAttrMaxTextureCubemapLayeredLayers);
  mirrors(properties.maxSurface1D, cudaDevAttrMaxSurface1DWidth);
  mirrors(properties.maxSurface2D[0], cudaDevAttrMaxSurface2DWidth);
  mirrors(properties.maxSurface2D[1], cudaDevAttrMaxSurface2DHeight);
  mirrors(properties.maxSurface3D[0], cudaDevAttrMaxSurface3DWidth);
  mirrors(properties.maxSurface3D[1], cudaDevAttrMaxSurface3DHeight);
  mirrors(properties.maxSurface3D[2], cudaDevAttrMaxSurface3DDepth);
  mirrors(properties.maxSurface1DLayered[0], cudaDevAttrMaxSurface1DLayeredWidth);
  mirrors(properties.maxSurface1DLayered[1], cudaDevAttrMaxSurface1DLayeredLayers);
  mirrors(properties.maxSurface2DLayered[0], cudaDevAttrMaxSurface2DLayeredWidth);
  mirrors(properties.maxSurface2DLayered[1], cudaDevAttrMaxSurface2DLayeredHeight);
  mirrors(properties.maxSurface2DLayered[2], cudaDevAttrMaxSurface2DLayeredLayers);
  mirrors(properties.maxSurfaceCubemap, cudaDevAttrMaxSurfaceCubemapWidth);
  mirrors(properties.maxSurfaceCubemapLayered[0], cudaDevAttrMaxSurfaceCubemapLayeredWidth);
  mirrors(properties.maxSurfaceCubemapLayered[1], cudaDevAttrMaxSurfaceCubemapLayeredLayers);
  mirrors(properties.surfaceAlignment, cudaDevAttrSurfaceAlignment);
  mirrors(properties.concurrentKernels, cudaDevAttrConcurrentKernels);
  mirrors(properties.ECCEnabled, cudaDevAttrEccEnabled);
  mirrors(properties.pciBusID, cudaDevAttrPciBusId);
  mirrors(properties.pciDeviceID, cudaDevAttrPciDeviceId);
  mirrors(properties.pciDomainID, cudaDevAttrPciDomainId);
  mirrors(properties.tccDriver, cudaDevAttrTccDriver);
  mirrors(properties.asyncEngineCount, cudaDevAttrAsyncEngineCount);
  mirrors(properties.unifiedAddressing, cudaDevAttrUnifiedAddressing);
  mirrors(properties.memoryBusWidth, cudaDevAttrGlobalMemoryBusWidth);
  mirrors(properties.l2CacheSize, cudaDevAttrL2CacheSize);
  mirrors(properties.persistingL2CacheMaxSize, cudaDevAttrMaxPersistingL2CacheSize);
  mirrors(properties.maxThreadsPerMultiProcessor, cudaDevAttrMaxThreadsPerMultiProcessor);
  mirrors(properties.streamPrioritiesSupported, cudaDevAttrStreamPrioritiesSupported);
  mirrors(properties.globalL1CacheSupported, cudaDevAttrGlobalL1CacheSupported);
  mirrors(properties.localL1CacheSupported, cudaDevAttrLocalL1CacheSupported);
  mirrors(properties.sharedMemPerMultiprocessor, cudaDevAttrMaxSharedMemoryPerMultiprocessor);
  mirrors(properties.regsPerMultiprocessor, cudaDevAttrMaxRegistersPerMultiprocessor);
  mirrors(properties.managedMemory, cudaDevAttrManagedMemory);
  mirrors(properties.isMultiGpuBoard, cudaDevAttrIsMultiGpuBoard);
  mirrors(properties.multiGpuBoardGroupID, cudaDevAttrMultiGpuBoardGroupID);
  mirrors(properties.hostNativeAtomicSupported, cudaDevAttrHostNativeAtomicSupported);
  mirrors(properties.pageableMemoryAccess, cudaDevAttrPageableMemoryAccess);
  mirrors(properties.concurrentManagedAccess, cudaDevAttrConcurrentManagedAccess);
  mirrors(properties.computePreemptionSupported, cudaDevAttrComputePreemptionSupported);
  mirrors(properties.canUseHostPointerForRegisteredMem, cudaDevAttrCanUseHostPointerForRegisteredMem);
  mirrors(properties.cooperativeLaunch, cudaDevAttrCooperativeLaunch);
  mirrors(properties.sharedMemPerBlockOptin, cudaDevAttrMaxSharedMemoryPerBlockOptin);
  mirrors(properties.pageableMemoryAccessUsesHostPageTables, cudaDevAttrPageableMemoryAccessUsesHostPageTables);
  mirrors(properties.directManagedMemAccessFromHost, cudaDevAttrDirectManagedMemAccessFromHost);
  mirrors(properties.maxBlocksPerMultiProcessor, cudaDevAttrMaxBlocksPerMultiprocessor);
  mirrors(properties.accessPolicyMaxWindowSize, cudaDevAttrMaxAccessPolicyWindowSize);
  mirrors(properties.reservedSharedMemPerBlock, cudaDevAttrReservedSharedMemoryPerBlock);
  mirrors(properties.hostRegisterSupported, cudaDevAttrHostRegisterSupported);
  mirrors(properties.sparseCudaArraySupported, cudaDevAttrSparseCudaArraySupported);
  mirrors(properties.hostRegisterReadOnlySupported, cudaDevAttrHostRegisterReadOnlySupported);
  mirrors(properties.timelineSemaphoreInteropSupported, cudaDevAttrTimelineSemaphoreInteropSupported);
  mirrors(properties.memoryPoolsSupported, cudaDevAttrMemoryPoolsSupported);
  mirrors(properties.memoryPoolSupportedHandleTypes, cudaDevAttrMemoryPoolSupportedHandleTypes);
  mirrors(properties.deferredMappingCudaArraySupported, cudaDevAttrDeferredMappingCudaArraySupported);
  mirrors(properties.ipcEventSupported, cudaDevAttrIpcEventSupport);
  mirrors(properties.clusterLaunch, cudaDevAttrClusterLaunch);
  mirrors(properties.mpsEnabled, cudaDevAttrMpsEnabled);
  mirrors(properties.hostNumaId, cudaDevAttrHostNumaId);
  mirrors(properties.hostNumaMultinodeIpcSupported, cudaDevAttrHostNumaMultinodeIpcSupported);
}

TEST_CASE("CUDA device properties fill only the older caller's layout", "[cuda][limits]") {
#ifdef __linux__
  const gemstone_test::Environment device(gemstone::environment::Device, "GeForce RTX 4060 Ti");
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "sm_89");
  struct Guarded11 {
    std::array<std::byte, Cuda11PropertiesBytes> properties;
    std::array<uint8_t, 64> guard;
  };
  struct Guarded12 {
    std::array<std::byte, Cuda12PropertiesBytes> properties;
    std::array<uint8_t, 64> guard;
  };
  const auto legacy = versionedSymbol<GetDeviceProperties>("cudaGetDeviceProperties", "libcudart.so.11.0");
  REQUIRE(legacy != nullptr);
  Guarded11 caller{};
  std::memset(&caller, 0x5a, sizeof caller);
  REQUIRE(legacy(caller.properties.data(), 0) == cudaSuccess);
  CHECK(std::string(reinterpret_cast<const char *>(caller.properties.data())) == "GeForce RTX 4060 Ti");
  CHECK(legacyField<Cuda11WarpSize, int>(caller.properties) == 32);
  CHECK(legacyField<Cuda11MultiProcessorCount, int>(caller.properties) == 34);
  CHECK(legacyField<Cuda11MaxThreadsPerMultiProcessor, int>(caller.properties) == 1536);
  CHECK(legacyField<Cuda11SharedMemPerBlockOptin, size_t>(caller.properties) == 101376);
  CHECK(std::all_of(caller.guard.begin(), caller.guard.end(), [](uint8_t byte) { return byte == 0x5a; }));

  const auto oldName = versionedSymbol<GetDeviceProperties>("cudaGetDeviceProperties", "libcudart.so.12");
  REQUIRE(oldName != nullptr);
  Guarded12 renamed{};
  std::memset(&renamed, 0x5a, sizeof renamed);
  REQUIRE(oldName(renamed.properties.data(), 0) == cudaSuccess);
  CHECK(legacyField<Cuda11MultiProcessorCount, int>(renamed.properties) == 34);
  CHECK(std::all_of(renamed.guard.begin(), renamed.guard.end(), [](uint8_t byte) { return byte == 0x5a; }));

  const auto versioned = versionedSymbol<GetDeviceProperties>("cudaGetDeviceProperties_v2", "libcudart.so.12");
  REQUIRE(versioned != nullptr);
  Guarded12 v2Caller{};
  std::memset(&v2Caller, 0x5a, sizeof v2Caller);
  REQUIRE(versioned(v2Caller.properties.data(), 0) == cudaSuccess);
  CHECK(std::string(reinterpret_cast<const char *>(v2Caller.properties.data())) == "GeForce RTX 4060 Ti");
  CHECK(legacyField<Cuda11MultiProcessorCount, int>(v2Caller.properties) == 34);
  CHECK(legacyField<Cuda11MaxThreadsPerMultiProcessor, int>(v2Caller.properties) == 1536);
  CHECK(legacyField<Cuda11SharedMemPerBlockOptin, size_t>(v2Caller.properties) == 101376);
  CHECK(std::all_of(v2Caller.guard.begin(), v2Caller.guard.end(), [](uint8_t byte) { return byte == 0x5a; }));

  const auto current = versionedSymbol<GetDeviceProperties>("cudaGetDeviceProperties", "libcudart.so.13");
  REQUIRE(current != nullptr);
  cudaDeviceProp properties{};
  REQUIRE(current(&properties, 0) == cudaSuccess);
  CHECK(properties.maxThreadsPerMultiProcessor == 1536);
#else
  SKIP("this host has no symbol versioning, so the versioned CUDA compatibility entry points cannot be reached");
#endif
}

TEST_CASE("CUDA device preset selects its target when GEMSTONE_TARGET_ARCH is unset", "[cuda][limits]") {
  const gemstone_test::Environment device(gemstone::environment::Device, "GeForce RTX 5080");
  REQUIRE(cuInit(0) == CUDA_SUCCESS);
  int major = 0;
  int minor = 0;
  int multiprocessors = 0;
  REQUIRE(cudaDeviceGetAttribute(&major, cudaDevAttrComputeCapabilityMajor, 0) == cudaSuccess);
  REQUIRE(cudaDeviceGetAttribute(&minor, cudaDevAttrComputeCapabilityMinor, 0) == cudaSuccess);
  REQUIRE(cudaDeviceGetAttribute(&multiprocessors, cudaDevAttrMultiProcessorCount, 0) == cudaSuccess);
  CHECK(major == 12);
  CHECK(minor == 0);
  CHECK(multiprocessors == 84);
}

TEST_CASE("CUDA reports the newest target of the limits table when no device was chosen", "[cuda][limits]") {
  const gemstone_test::Environment device(gemstone::environment::Device, nullptr);
  const gemstone_test::Environment target(gemstone::environment::TargetArch, nullptr);
  REQUIRE(cuInit(0) == CUDA_SUCCESS);
  int major = 0;
  int minor = 0;
  REQUIRE(cuDeviceGetAttribute(&major, CU_DEVICE_ATTRIBUTE_COMPUTE_CAPABILITY_MAJOR, 0) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGetAttribute(&minor, CU_DEVICE_ATTRIBUTE_COMPUTE_CAPABILITY_MINOR, 0) == CUDA_SUCCESS);
  const auto version = (major * 10) + minor;
  const auto limits = gemstone::targetLimits("sm_" + std::to_string(version)).value_or(gemstone::TargetLimits{});
  REQUIRE(limits.maxThreadsPerBlock > 0);
  for (int newer = version + 1; newer < 1000; ++newer)
    if (gemstone::targetLimits("sm_" + std::to_string(newer))) FAIL("the limits table has sm_" << newer);

  int attributeMajor = 0;
  int attributeMinor = 0;
  REQUIRE(cudaDeviceGetAttribute(&attributeMajor, cudaDevAttrComputeCapabilityMajor, 0) == cudaSuccess);
  REQUIRE(cudaDeviceGetAttribute(&attributeMinor, cudaDevAttrComputeCapabilityMinor, 0) == cudaSuccess);
  CHECK(attributeMajor == major);
  CHECK(attributeMinor == minor);
  cudaDeviceProp properties{};
  REQUIRE(cudaGetDeviceProperties(&properties, 0) == cudaSuccess);
  CHECK(properties.major == major);
  CHECK(properties.minor == minor);
  CHECK(std::cmp_equal(properties.sharedMemPerBlockOptin, limits.maxSharedMemoryPerBlock));
  CHECK(std::cmp_equal(properties.sharedMemPerMultiprocessor, limits.maxSharedMemoryPerMultiprocessor));
  CHECK(properties.maxBlocksPerMultiProcessor == limits.maxBlocksPerMultiprocessor);
}

TEST_CASE("CUDA rejects an unknown device preset at initialisation", "[cuda][limits]") {
  const gemstone_test::Environment device(gemstone::environment::Device, "GeForce RTX 9999");
  CHECK(cuInit(0) == CUDA_ERROR_NOT_INITIALIZED);
}

TEST_CASE("CUDA rejects a target that conflicts with the selected device preset", "[cuda][limits]") {
  const gemstone_test::Environment device(gemstone::environment::Device, "GeForce RTX 5080");
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "sm_89");
  CHECK(cuInit(0) == CUDA_ERROR_NOT_INITIALIZED);
}

TEST_CASE("CUDA occupancy calculator scales grid size with selected device preset multiprocessors", "[cuda][limits]") {
  const gemstone_test::Environment device(gemstone::environment::Device, "GeForce RTX 5080");
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "sm_120");
  auto *const context = createContext();
  CUmodule module = nullptr;
  const std::string ptx = ".version 9.3\n.target sm_120\n.address_size 64\n.visible .entry kern() { ret; }\n";
  REQUIRE(cuModuleLoadData(&module, ptx.c_str()) == CUDA_SUCCESS);
  CUfunction function = nullptr;
  REQUIRE(cuModuleGetFunction(&function, module, "kern") == CUDA_SUCCESS);
  int minGridSize = 0;
  int blockSize = 0;
  REQUIRE(cuOccupancyMaxPotentialBlockSize(&minGridSize, &blockSize, function, nullptr, 0, 0) == CUDA_SUCCESS);
  CHECK(blockSize > 0);
  CHECK(minGridSize > 0);
  CHECK(minGridSize % 84 == 0);
  REQUIRE(cuModuleUnload(module) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

namespace {

constexpr std::array<unsigned char, 16> ToolsInterfaceId{0x41, 0xae, 0x71, 0x7d, 0xa9, 0xeb, 0xa6, 0x4f,
                                                         0x99, 0x9b, 0xe3, 0xc2, 0x7f, 0x3c, 0x14, 0x0f};

using ToolsRequest = CUresult (*)(void *);

struct ToolsDeviceInfo {
  uint32_t size = 0;
  uint32_t architecture = 0;
  uint32_t implementation = 0;
  uint32_t revision = 0;
  uint32_t major = 0;
  uint32_t minor = 0;
  uint32_t reserved = 0;
  uint32_t token = 0;
};

struct ToolsDeviceInfoRequest {
  uint32_t size = 0;
  uint32_t token = 0;
  uint64_t reserved = 0;
  ToolsDeviceInfo *info = nullptr;
};

struct ToolsHandleRequest {
  uint32_t size = 0;
  uint32_t device = 0;
  uint64_t reserved[2] = {};
  uint64_t handle = 0;
};

struct ToolsClockRequest {
  uint32_t size = 0;
  uint32_t kind = 0;
  uint64_t *times = nullptr;
  uint64_t count = 0;
  uint64_t handle = 0;
};

struct ToolsDeviceListRequest {
  uint32_t size = 0;
  uint32_t kind = 0;
  uint32_t capacity = 0;
  uint32_t count = 0;
  uint32_t *tokens = nullptr;
};

struct ToolsDeviceNameRequest {
  uint32_t token = 0;
  uint32_t capacity = 0;
  std::array<char, 128> name{};
};

struct ToolsDeviceUuidRequest {
  uint32_t size = 0;
  uint32_t token = 0;
  std::array<unsigned char, 16> uuid{};
};

struct ToolsTopologyEntry {
  uint32_t query = 0;
  uint32_t status = 1;
  uint32_t unit = 0;
  uint32_t value = 0;
  std::array<uint32_t, 4> reserved{};
};

struct ToolsTopologyRequest {
  uint32_t size = 0x20;
  uint32_t reserved = 0;
  uint64_t handle = 0;
  uint64_t count = 0;
  ToolsTopologyEntry *entries = nullptr;
};

struct ToolsPlacement {
  uint32_t cluster = 0;
  uint32_t textureCluster = 0;
  bool operator==(const ToolsPlacement &) const = default;
};

struct ToolsPlacementRequest {
  uint32_t size = 0x20;
  uint32_t reserved = 0;
  uint64_t handle = 0;
  uint32_t count = 0;
  uint32_t stride = 0;
  void *entries = nullptr;
};

const void *const *toolsDeviceInterface() {
  const void *table = nullptr;
  REQUIRE(cuGetExportTable(&table, reinterpret_cast<const CUuuid *>(ToolsInterfaceId.data())) == CUDA_SUCCESS);
  const auto *const slots = static_cast<const void *const *>(table);
  CHECK(reinterpret_cast<uintptr_t>(slots[0]) == 16);
  const auto lookup = reinterpret_cast<void *(*)(int)>(reinterpret_cast<uintptr_t>(slots[1]));
  for (int kind = 0; kind <= 8; ++kind)
    if (kind != 4) CHECK(lookup(kind) == nullptr);
  return static_cast<const void *const *>(lookup(4));
}

template <class Request> CUresult toolsCall(const void *const *interface, size_t slot, Request &request) {
  return reinterpret_cast<ToolsRequest>(reinterpret_cast<uintptr_t>(interface[slot]))(&request);
}

uint64_t toolsHandle(const void *const *interface, uint32_t device = 0) {
  ToolsHandleRequest request{.size = 0x20, .device = device};
  REQUIRE(toolsCall(interface, 4, request) == CUDA_SUCCESS);
  return request.handle;
}

ToolsTopologyEntry toolsTopology(const void *const *interface, uint32_t query, uint32_t unit = 0, size_t slot = 46) {
  ToolsTopologyEntry entry{.query = query, .unit = unit};
  ToolsTopologyRequest request{.handle = toolsHandle(interface), .count = 1, .entries = &entry};
  REQUIRE(toolsCall(interface, slot, request) == CUDA_SUCCESS);
  return entry;
}

std::vector<ToolsPlacement> toolsPlacements(const void *const *interface, uint32_t device = 0) {
  ToolsPlacementRequest request{.handle = toolsHandle(interface, device)};
  REQUIRE(toolsCall(interface, 55, request) == CUDA_SUCCESS);
  std::vector<ToolsPlacement> placements(request.count);
  request.stride = sizeof(ToolsPlacement);
  request.entries = placements.data();
  REQUIRE(toolsCall(interface, 55, request) == CUDA_SUCCESS);
  return placements;
}

std::vector<ToolsPlacement> pairedPlacements(std::initializer_list<ToolsPlacement> textureClusters) {
  std::vector<ToolsPlacement> placements;
  for (const auto &placement : textureClusters)
    placements.insert(placements.end(), 2, placement);
  return placements;
}

} // namespace

TEST_CASE("CUDA tools device interface is a 768-byte version 4 table that refuses what it does not implement", "[cuda][limits]") {
  const auto *const interface = toolsDeviceInterface();
  REQUIRE(interface != nullptr);
  CHECK(reinterpret_cast<uintptr_t>(interface[0]) == 0x0000000400000300);
  for (size_t slot = 1; slot < 96; ++slot)
    CHECK(interface[slot] != nullptr);
  const auto refused = reinterpret_cast<CUresult (*)()>(reinterpret_cast<uintptr_t>(interface[1]));
  CHECK(refused() == CUDA_ERROR_NOT_SUPPORTED);
}

TEST_CASE("CUDA tools device info reports the silicon identity of the target", "[cuda][limits]") {
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "sm_89");
  createContext();
  const auto *const interface = toolsDeviceInterface();
  REQUIRE(interface != nullptr);
  ToolsDeviceInfo info{.size = 0x20};
  ToolsDeviceInfoRequest request{.size = 0x20, .token = 0x100, .info = &info};
  CHECK(toolsCall(interface, 9, request) == CUDA_SUCCESS);
  CHECK(info.size == 0x20);
  CHECK(info.architecture == 0x190);
  CHECK(info.implementation == 6);
  CHECK(info.revision == 0xa1);
  CHECK(info.major == 8);
  CHECK(info.minor == 9);
  CHECK(info.reserved == 0);
  CHECK(info.token == 0x100);

  ToolsDeviceInfo untouched{.size = 0x20};
  ToolsDeviceInfoRequest shortRequest{.size = 0x10, .token = 0x100, .info = &untouched};
  CHECK(toolsCall(interface, 9, shortRequest) == 5);
  ToolsDeviceInfoRequest wrongToken{.size = 0x20, .token = 0x101, .info = &untouched};
  CHECK(toolsCall(interface, 9, wrongToken) == 2);
  ToolsDeviceInfo shortInfo{.size = 0x10};
  ToolsDeviceInfoRequest shortOutput{.size = 0x20, .token = 0x100, .info = &shortInfo};
  CHECK(toolsCall(interface, 9, shortOutput) == 5);
  CHECK(untouched.architecture == 0);
}

TEST_CASE("CUDA tools device info refuses a target without a chip identity", "[cuda][limits]") {
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "sm_88");
  createContext();
  const auto *const interface = toolsDeviceInterface();
  REQUIRE(interface != nullptr);
  ToolsDeviceInfo info{.size = 0x20};
  ToolsDeviceInfoRequest request{.size = 0x20, .token = 0x100, .info = &info};
  CHECK(toolsCall(interface, 9, request) == CUDA_ERROR_NOT_SUPPORTED);
  CHECK(info.architecture == 0);
}

TEST_CASE("CUDA tools device list counts the devices and fills as many tokens as fit", "[cuda][limits]") {
  const gemstone_test::Environment devices(gemstone::environment::DeviceCount, "2");
  REQUIRE(cuInit(0) == CUDA_SUCCESS);
  const auto *const interface = toolsDeviceInterface();
  ToolsDeviceListRequest query{.size = 0x18, .kind = 1};
  CHECK(toolsCall(interface, 8, query) == CUDA_SUCCESS);
  CHECK(query.count == 2);

  std::array<uint32_t, 3> tokens{};
  ToolsDeviceListRequest all{.kind = 1, .capacity = 3, .tokens = tokens.data()};
  CHECK(toolsCall(interface, 8, all) == CUDA_SUCCESS);
  CHECK(all.count == 2);
  CHECK(tokens == std::array<uint32_t, 3>{0x100, 0x101, 0});

  for (const uint32_t capacity : {0U, 1U}) {
    tokens = {};
    ToolsDeviceListRequest some{.size = 0x18, .kind = 1, .capacity = capacity, .tokens = tokens.data()};
    CHECK(toolsCall(interface, 8, some) == CUDA_SUCCESS);
    CHECK(some.count == 2);
    CHECK(tokens == std::array<uint32_t, 3>{capacity == 0 ? 0U : 0x100U, 0, 0});
  }

  tokens = {};
  ToolsDeviceListRequest otherKind{.size = 0x18, .kind = 2, .capacity = 3, .tokens = tokens.data()};
  CHECK(toolsCall(interface, 8, otherKind) == static_cast<CUresult>(5));
  CHECK(tokens == std::array<uint32_t, 3>{});
}

TEST_CASE("CUDA tools device name copies as much of the device name as fits", "[cuda][limits]") {
  const gemstone_test::Environment device(gemstone::environment::Device, "GeForce RTX 4060 Ti");
  REQUIRE(cuInit(0) == CUDA_SUCCESS);
  const auto *const interface = toolsDeviceInterface();
  const auto request = [](uint32_t token, uint32_t capacity) {
    ToolsDeviceNameRequest result{.token = token, .capacity = capacity};
    result.name.fill('x');
    return result;
  };
  const auto text = [](const ToolsDeviceNameRequest &r) { return std::string(r.name.begin(), r.name.end()); };
  const std::string name = "GeForce RTX 4060 Ti";

  auto whole = request(0x100, 128);
  CHECK(toolsCall(interface, 10, whole) == CUDA_SUCCESS);
  CHECK(text(whole) == name + std::string(128 - name.size(), '\0'));

  auto cut = request(0x100, 8);
  CHECK(toolsCall(interface, 10, cut) == CUDA_SUCCESS);
  CHECK(text(cut) == name.substr(0, 7) + std::string(1, '\0') + std::string(120, 'x'));

  auto empty = request(0x100, 0);
  CHECK(toolsCall(interface, 10, empty) == static_cast<CUresult>(5));
  CHECK(text(empty) == std::string(128, 'x'));

  auto unknown = request(0x101, 128);
  CHECK(toolsCall(interface, 10, unknown) == static_cast<CUresult>(2));
  CHECK(text(unknown) == std::string(128, 'x'));
}

TEST_CASE("CUDA tools device UUID matches the one the driver reports for each device", "[cuda][limits]") {
  const gemstone_test::Environment devices(gemstone::environment::DeviceCount, "2");
  REQUIRE(cuInit(0) == CUDA_SUCCESS);
  const auto *const interface = toolsDeviceInterface();
  for (const int device : {0, 1}) {
    CUuuid expected{};
    REQUIRE(cuDeviceGetUuid_v2(&expected, device) == CUDA_SUCCESS);
    ToolsDeviceUuidRequest request{.token = 0x100U + static_cast<uint32_t>(device)};
    CHECK(toolsCall(interface, 33, request) == CUDA_SUCCESS);
    CHECK(std::memcmp(request.uuid.data(), expected.bytes, sizeof(expected.bytes)) == 0);
  }
  ToolsDeviceUuidRequest unknown{.size = 0x18, .token = 0x102};
  CHECK(toolsCall(interface, 33, unknown) == static_cast<CUresult>(7));
  CHECK(unknown.uuid == std::array<unsigned char, 16>{});
}

TEST_CASE("CUDA tools device info needs sizes that reach the info pointer and the token", "[cuda][limits]") {
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "sm_89");
  createContext();
  const auto *const interface = toolsDeviceInterface();
  for (const uint32_t size : {0x11U, 0x18U}) {
    ToolsDeviceInfo info{.size = 0x1d};
    ToolsDeviceInfoRequest request{.size = size, .token = 0x100, .info = &info};
    CHECK(toolsCall(interface, 9, request) == CUDA_SUCCESS);
    CHECK(info.architecture == 0x190);
    CHECK(info.token == 0x100);
  }

  ToolsDeviceInfo untouched{.size = 0x20};
  ToolsDeviceInfoRequest shortRequest{.size = 0x10, .token = 0x100, .info = &untouched};
  CHECK(toolsCall(interface, 9, shortRequest) == static_cast<CUresult>(5));
  ToolsDeviceInfo shortInfo{.size = 0x1c};
  ToolsDeviceInfoRequest shortOutput{.size = 0x18, .token = 0x100, .info = &shortInfo};
  CHECK(toolsCall(interface, 9, shortOutput) == static_cast<CUresult>(5));
  CHECK(untouched.architecture + shortInfo.architecture == 0);
}

TEST_CASE("CUDA tools device handles are distinct per request and reject unknown devices", "[cuda][limits]") {
  createContext();
  const auto *const interface = toolsDeviceInterface();
  REQUIRE(interface != nullptr);
  ToolsHandleRequest first{.size = 0x20};
  ToolsHandleRequest second{.size = 0x20};
  CHECK(toolsCall(interface, 4, first) == CUDA_SUCCESS);
  CHECK(toolsCall(interface, 4, second) == CUDA_SUCCESS);
  CHECK(first.handle != 0);
  CHECK(first.handle != second.handle);
  ToolsHandleRequest missing{.size = 0x20, .device = 77};
  CHECK(toolsCall(interface, 4, missing) == 7);
  CHECK(missing.handle == 0);
}

TEST_CASE("CUDA tools clock reports a device time and the host time", "[cuda][limits]") {
  createContext();
  const auto *const interface = toolsDeviceInterface();
  REQUIRE(interface != nullptr);
  ToolsHandleRequest handle{.size = 0x20};
  REQUIRE(toolsCall(interface, 4, handle) == CUDA_SUCCESS);
  using ClockSlot = CUresult (*)(ToolsClockRequest *, uint64_t, uint64_t, uint64_t);
  const auto clock = reinterpret_cast<ClockSlot>(reinterpret_cast<uintptr_t>(interface[29]));
  const auto before = std::chrono::duration_cast<std::chrono::nanoseconds>(std::chrono::system_clock::now().time_since_epoch()).count();
  uint64_t times[2] = {0, 0};
  ToolsClockRequest request{.size = 0x20, .kind = 2, .times = times, .count = 1, .handle = handle.handle};
  const uint64_t gpuTimestamp = 0x1234;
  CHECK(clock(&request, 1, 0x81, gpuTimestamp) == CUDA_SUCCESS);
  const auto after = std::chrono::duration_cast<std::chrono::nanoseconds>(std::chrono::system_clock::now().time_since_epoch()).count();
  CHECK(times[0] == gpuTimestamp);
  CHECK(static_cast<int64_t>(times[1]) >= before);
  CHECK(static_cast<int64_t>(times[1]) <= after);
  uint64_t later[2] = {0, 0};
  request.times = later;
  const uint64_t laterTimestamp = gpuTimestamp + 1;
  CHECK(clock(&request, 1, 0x81, laterTimestamp) == CUDA_SUCCESS);
  CHECK(later[0] == laterTimestamp);
  CHECK(later[0] >= times[0]);
  request.kind = 3;
  CHECK(clock(&request, 1, 0x81, laterTimestamp) == CUDA_ERROR_NOT_SUPPORTED);
  request.times = nullptr;
  CHECK(clock(&request, 1, 0x81, laterTimestamp) == CUDA_ERROR_INVALID_VALUE);
}

TEST_CASE("CUDA tools device interface accepts its bookkeeping requests and reports the unsupported one", "[cuda][limits]") {
  createContext();
  const auto *const interface = toolsDeviceInterface();
  REQUIRE(interface != nullptr);
  ToolsHandleRequest handle{.size = 0x20};
  REQUIRE(toolsCall(interface, 4, handle) == CUDA_SUCCESS);
  for (const size_t slot : {size_t{62}, size_t{65}, size_t{72}})
    CHECK(toolsCall(interface, slot, handle) == CUDA_SUCCESS);
  CHECK(toolsCall(interface, 12, handle) == 12);
}

namespace {

constexpr std::array<unsigned char, 16> ToolsAttributeId{0xb1, 0x05, 0x41, 0xe1, 0xf7, 0xc7, 0xc7, 0x4a,
                                                         0x9f, 0x64, 0xf2, 0x23, 0xbe, 0x99, 0xf1, 0xe2};
constexpr std::array<unsigned char, 16> ToolsFeatureId{0x35, 0x77, 0x0f, 0x1b, 0x09, 0x2e, 0x03, 0x48,
                                                       0xa4, 0x8e, 0x05, 0x6f, 0xc4, 0x23, 0x96, 0x8d};

struct ToolsAttribute {
  uint32_t type;
  uint32_t reserved;
  uint64_t value;
};

using ToolsDeviceQuery = CUresult (*)(uint32_t *, int);
using ToolsAttributeQuery = CUresult (*)(int, uint32_t, int, ToolsAttribute *);

const void *const *toolsTable(const std::array<unsigned char, 16> &id) {
  const void *table = nullptr;
  REQUIRE(cuGetExportTable(&table, reinterpret_cast<const CUuuid *>(id.data())) == CUDA_SUCCESS);
  return static_cast<const void *const *>(table);
}

template <class Function> Function toolsSlot(const void *const *table, size_t slot) {
  return reinterpret_cast<Function>(reinterpret_cast<uintptr_t>(table[slot]));
}

} // namespace

TEST_CASE("CUDA tools attribute table reports the device count, token, and presence", "[cuda][limits]") {
  createContext();
  const auto *const table = toolsTable(ToolsAttributeId);
  CHECK(reinterpret_cast<uintptr_t>(table[0]) == 272);
  uint32_t count = 0;
  CHECK(toolsSlot<CUresult (*)(uint32_t *)>(table, 2)(&count) == CUDA_SUCCESS);
  CHECK(count == 1);
  CHECK(toolsSlot<CUresult (*)(uint32_t *)>(table, 2)(nullptr) == CUDA_ERROR_INVALID_VALUE);
  for (const size_t slot : {size_t{7}, size_t{8}}) {
    uint32_t value = 0;
    CHECK(toolsSlot<ToolsDeviceQuery>(table, slot)(&value, 0) == CUDA_SUCCESS);
    CHECK(value == (slot == 7 ? 0x100U : 1U));
    CHECK(toolsSlot<ToolsDeviceQuery>(table, slot)(&value, 1) == CUDA_ERROR_INVALID_DEVICE);
    CHECK(toolsSlot<ToolsDeviceQuery>(table, slot)(nullptr, 0) == CUDA_ERROR_INVALID_VALUE);
  }
  uint32_t flag = 1;
  CHECK(toolsSlot<CUresult (*)(uint32_t *)>(table, 21)(&flag) == CUDA_SUCCESS);
  CHECK(flag == 0);
  CHECK(toolsSlot<CUresult (*)(uint32_t *)>(table, 21)(nullptr) == CUDA_ERROR_UNKNOWN);
}

TEST_CASE("CUDA tools attribute table reports device attributes and the silicon identity", "[cuda][limits]") {
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "sm_89");
  createContext();
  const auto *const table = toolsTable(ToolsAttributeId);
  const auto query = toolsSlot<ToolsAttributeQuery>(table, 5);
  const auto word = [&](uint32_t key) {
    ToolsAttribute out{};
    REQUIRE(query(0, key, 0, &out) == CUDA_SUCCESS);
    CHECK(out.type == 2);
    return out.value;
  };
  CHECK(word(0x10000001) == 8);
  CHECK(word(0x10000002) == 9);
  CHECK(word(0x10000003) > 0);
  CHECK(word(0x20000001) == 0x190);
  CHECK(word(0x20000002) == 0x196);
  CHECK(word(0x2000000d) == 0);
  CHECK(word(0x2000000e) == 0);
  ToolsAttribute out{};
  CHECK(query(0, 0x2000000c, 0, &out) == CUDA_SUCCESS);
  CHECK(out.type == 4);
  CHECK(out.value == 0);
  int multiprocessors = 0;
  REQUIRE(cuDeviceGetAttribute(&multiprocessors, CU_DEVICE_ATTRIBUTE_MULTIPROCESSOR_COUNT, 0) == CUDA_SUCCESS);
  CHECK(query(0, 0x10, 0, &out) == CUDA_SUCCESS);
  CHECK(out.type == 1);
  CHECK(out.value == static_cast<uint32_t>(multiprocessors));
  CHECK(query(0, 0, 0, &out) == CUDA_ERROR_INVALID_VALUE);
  CHECK(query(0, 0x1000, 0, &out) == CUDA_ERROR_INVALID_VALUE);
  CHECK(query(1, 0x10, 0, &out) == CUDA_ERROR_INVALID_DEVICE);
  CHECK(query(0, 0x10, 0, nullptr) == CUDA_ERROR_INVALID_VALUE);
}

TEST_CASE("CUDA tools attribute table reports the device number of each device", "[cuda][limits]") {
  const gemstone_test::Environment devices(gemstone::environment::DeviceCount, "2");
  createContext();
  const auto *const table = toolsTable(ToolsAttributeId);
  const auto query = toolsSlot<ToolsDeviceQuery>(table, 1);
  for (uint32_t device = 0; device < 2U; ++device) {
    uint32_t number = 0x55;
    CHECK(query(&number, static_cast<int>(device)) == CUDA_SUCCESS);
    CHECK(number == device);
  }
  uint32_t untouched = 0x55;
  CHECK(query(&untouched, 2) == CUDA_ERROR_INVALID_DEVICE);
  CHECK(untouched == 0x55);
  CHECK(query(nullptr, 0) == CUDA_ERROR_INVALID_VALUE);
}

TEST_CASE("CUDA tools device info reports a chip for every target CUDA 13 compiles PTX for", "[cuda][limits]") {
  const auto [name, architecture, implementation] = GENERATE(table<const char *, uint32_t, uint32_t>({{"sm_75", 0x160, 0x4},
                                                                                                      {"sm_80", 0x170, 0x0},
                                                                                                      {"sm_86", 0x170, 0x2},
                                                                                                      {"sm_87", 0x170, 0xb},
                                                                                                      {"sm_89", 0x190, 0x6},
                                                                                                      {"sm_90", 0x180, 0x0},
                                                                                                      {"sm_100", 0x1a0, 0x0},
                                                                                                      {"sm_103", 0x1a0, 0x3},
                                                                                                      {"sm_120", 0x1b0, 0x3}}));
  CAPTURE(name);
  const gemstone_test::Environment target(gemstone::environment::TargetArch, name);
  createContext();
  const auto *const interface = toolsDeviceInterface();
  REQUIRE(interface != nullptr);
  ToolsDeviceInfo info{.size = 0x20};
  ToolsDeviceInfoRequest request{.size = 0x20, .token = 0x100, .info = &info};
  CHECK(toolsCall(interface, 9, request) == CUDA_SUCCESS);
  CHECK(info.architecture == architecture);
  CHECK(info.implementation == implementation);
  CHECK(info.revision == 0xa1);
  const auto query = toolsSlot<ToolsAttributeQuery>(toolsTable(ToolsAttributeId), 5);
  ToolsAttribute chip{};
  CHECK(query(0, 0x20000002, 0, &chip) == CUDA_SUCCESS);
  CHECK(chip.value == (architecture | implementation));
}

TEST_CASE("CUDA tools attribute table refuses the chip identity of a target without one", "[cuda][limits]") {
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "sm_88");
  createContext();
  const auto query = toolsSlot<ToolsAttributeQuery>(toolsTable(ToolsAttributeId), 5);
  ToolsAttribute out{};
  CHECK(query(0, 0x20000001, 0, &out) == CUDA_ERROR_NOT_SUPPORTED);
  CHECK(query(0, 0x20000002, 0, &out) == CUDA_ERROR_NOT_SUPPORTED);
}

TEST_CASE("CUDA tools feature table accepts the enable request", "[cuda][limits]") {
  const auto *const table = toolsTable(ToolsFeatureId);
  CHECK(reinterpret_cast<uintptr_t>(table[0]) == 80);
  CHECK(toolsSlot<CUresult (*)(int)>(table, 9)(1) == CUDA_SUCCESS);
}

namespace {

constexpr std::array<unsigned char, 16> ToolsContextQueryId{0x21, 0x31, 0x8c, 0x60, 0x97, 0x14, 0x32, 0x48,
                                                            0x8c, 0xa6, 0x41, 0xff, 0x73, 0x24, 0xc8, 0xf2};
constexpr std::array<unsigned char, 16> ToolsContextNotifyId{0xc9, 0x8d, 0x1a, 0xfa, 0xf2, 0x27, 0x5b, 0x42,
                                                             0xb1, 0x2d, 0xcd, 0x81, 0xb5, 0xf2, 0x1e, 0xc1};

} // namespace

TEST_CASE("CUDA tools context queries report the context, its device, and fixed levels", "[cuda][limits]") {
  auto *const context = createContext();
  const auto *const table = toolsTable(ToolsContextQueryId);
  CHECK(reinterpret_cast<uintptr_t>(table[0]) == 0x300);
  const auto self = toolsSlot<CUresult (*)(CUcontext, CUcontext *)>(table, 82);
  CUcontext reported = nullptr;
  CHECK(self(context, &reported) == CUDA_SUCCESS);
  CHECK(reported == context);
  CHECK(self(context, nullptr) == CUDA_ERROR_INVALID_VALUE);
  CHECK(self(nullptr, &reported) == CUDA_ERROR_INVALID_CONTEXT);
  CHECK(self(reinterpret_cast<CUcontext>(0x1234), &reported) == CUDA_ERROR_INVALID_CONTEXT);

  const auto device = toolsSlot<CUresult (*)(CUcontext, uint32_t *)>(table, 3);
  uint32_t ordinal = 77;
  CHECK(device(context, &ordinal) == CUDA_SUCCESS);
  CHECK(ordinal == 0);
  CHECK(device(nullptr, &ordinal) == CUDA_ERROR_INVALID_CONTEXT);

  const auto level = toolsSlot<uint32_t (*)(CUcontext, uint32_t *)>(table, 8);
  uint32_t value = 0;
  CHECK(level(context, &value) == 1);
  CHECK(value == 1);

  const auto reserved = toolsSlot<CUresult (*)(CUcontext, uint64_t *)>(table, 40);
  uint64_t word = 77;
  CHECK(reserved(context, &word) == CUDA_SUCCESS);
  CHECK(word == 0);
  CHECK(reserved(context, nullptr) == CUDA_ERROR_INVALID_VALUE);
  CHECK(reserved(nullptr, &word) == CUDA_ERROR_INVALID_VALUE);
}

TEST_CASE("CUDA tools context notify table validates its context", "[cuda][limits]") {
  auto *const context = createContext();
  const auto *const notify = toolsTable(ToolsContextNotifyId);
  CHECK(reinterpret_cast<uintptr_t>(notify[0]) == 40);
  const auto call = toolsSlot<CUresult (*)(CUcontext, void *)>(notify, 1);
  uint64_t target = 0;
  CHECK(call(context, &target) == CUDA_SUCCESS);
  CHECK(call(nullptr, &target) == CUDA_ERROR_INVALID_VALUE);
  CHECK(call(context, nullptr) == CUDA_ERROR_INVALID_VALUE);
  CHECK(call(reinterpret_cast<CUcontext>(0x1234), &target) == CUDA_ERROR_INVALID_CONTEXT);
}

TEST_CASE("CUDA tools context profiling object is stable per context and clears when destroyed", "[cuda][limits]") {
  auto *const context = createContext();
  const auto *const table = toolsTable(ToolsContextQueryId);
  const auto acquire = toolsSlot<CUresult (*)(CUcontext, uint64_t *)>(table, 30);
  uint64_t first[2] = {0x55, 0x55};
  CHECK(acquire(context, first) == CUDA_SUCCESS);
  CHECK(first[0] != 0);
  CHECK(first[1] == 0x55);
  uint64_t second[2] = {0, 0};
  CHECK(acquire(context, second) == CUDA_SUCCESS);
  CHECK(second[0] == first[0]);
  CHECK(acquire(context, nullptr) == CUDA_ERROR_INVALID_VALUE);
  CHECK(acquire(nullptr, second) == CUDA_ERROR_INVALID_CONTEXT);
  CHECK(acquire(reinterpret_cast<CUcontext>(0x1234), second) == CUDA_ERROR_INVALID_CONTEXT);
  auto *const retired = createContext();
  uint64_t handle = 0;
  CHECK(acquire(retired, &handle) == CUDA_SUCCESS);
  CHECK(handle != 0);
  CHECK(cuCtxDestroy_v2(retired) == CUDA_SUCCESS);
  uint64_t gone[2] = {0x55, 0x55};
  CHECK(acquire(retired, gone) == CUDA_SUCCESS);
  CHECK(gone[0] == 0);
  CHECK(gone[1] == 0x55);
}

namespace {

struct ToolsCallbackObservation {
  uint32_t calls = 0;
  void *argument = nullptr;
};

void toolsCallback(void *argument) {
  auto *const observation = static_cast<ToolsCallbackObservation *>(argument);
  ++observation->calls;
  observation->argument = argument;
}

uint32_t toolsCountingCallbackCalls;

void toolsCountingCallback(void *) { ++toolsCountingCallbackCalls; }

} // namespace

TEST_CASE("CUDA tools context table runs a callback with its argument", "[cuda][limits]") {
  auto *const context = createContext();
  const auto *const table = toolsTable(ToolsContextQueryId);
  const auto run = toolsSlot<CUresult (*)(CUcontext, void (*)(void *), void *)>(table, 47);
  ToolsCallbackObservation observation;
  CHECK(run(context, toolsCallback, &observation) == CUDA_SUCCESS);
  CHECK(observation.calls == 1);
  CHECK(observation.argument == &observation);
  ToolsCallbackObservation none;
  CHECK(run(context, nullptr, &none) == CUDA_ERROR_INVALID_VALUE);
  CHECK(none.calls == 0);
  toolsCountingCallbackCalls = 0;
  CHECK(run(context, toolsCountingCallback, nullptr) == CUDA_SUCCESS);
  CHECK(toolsCountingCallbackCalls == 1);
  CHECK(run(nullptr, toolsCallback, &observation) == CUDA_ERROR_INVALID_VALUE);
  CHECK(observation.calls == 1);
}

TEST_CASE("CUDA tools device modes report none on the emulated device", "[cuda][limits]") {
  constexpr std::array<unsigned char, 16> id{0xf6, 0xd3, 0xf4, 0xd9, 0x2d, 0xe3, 0x80, 0x40,
                                             0x9f, 0x0c, 0x05, 0x8c, 0xf1, 0xb2, 0x90, 0x6b};
  createContext();
  const auto *const table = toolsTable(id);
  CHECK(reinterpret_cast<uintptr_t>(table[0]) == 24);
  const auto query = toolsSlot<CUresult (*)(int, uint32_t *, uint32_t *)>(table, 2);
  uint32_t first = 7;
  uint32_t second = 7;
  CHECK(query(0, &first, &second) == CUDA_SUCCESS);
  CHECK(first == 0);
  CHECK(second == 0);
  CHECK(query(1, &first, &second) == CUDA_ERROR_INVALID_DEVICE);
  CHECK(query(0, nullptr, &second) == CUDA_ERROR_INVALID_VALUE);
  CHECK(query(0, &first, nullptr) == CUDA_ERROR_INVALID_VALUE);
}

TEST_CASE("CUDA tools topology replays the cluster queries of the probed RTX 4060 Ti", "[cuda][limits]") {
  const gemstone_test::Environment device(gemstone::environment::Device, "GeForce RTX 4060 Ti");
  createContext();
  const auto *const interface = toolsDeviceInterface();
  REQUIRE(interface != nullptr);
  std::vector<ToolsTopologyEntry> entries{{.query = 1, .value = 0x55}};
  for (uint32_t cluster = 0; cluster < 3; ++cluster)
    for (const uint32_t query : {2U, 3U, 4U, 8U})
      entries.push_back({.query = query, .unit = cluster});
  ToolsTopologyRequest request{.handle = toolsHandle(interface), .count = entries.size(), .entries = entries.data()};
  REQUIRE(toolsCall(interface, 46, request) == CUDA_SUCCESS);
  CHECK(entries[0].status == 0);
  CHECK(entries[0].unit == 3);
  CHECK(entries[0].value == 0x55);
  constexpr std::array<uint32_t, 12> values{0, 0x3e, 7, 3, 1, 0x3f, 7, 3, 2, 0x3f, 7, 3};
  for (size_t i = 0; i < values.size(); ++i) {
    CHECK(entries[i + 1].status == 0);
    CHECK(entries[i + 1].value == values[i]);
  }
}

TEST_CASE("CUDA tools topology marks absent clusters and unknown queries per entry", "[cuda][limits]") {
  const gemstone_test::Environment device(gemstone::environment::Device, "GeForce RTX 4060 Ti");
  createContext();
  const auto *const interface = toolsDeviceInterface();
  REQUIRE(interface != nullptr);
  std::array<ToolsTopologyEntry, 5> entries{
      {{.query = 2, .unit = 3, .value = 0x55}, {.query = 8, .unit = 0x40}, {.query = 0}, {.query = 9, .unit = 1}, {.query = 3}}};
  ToolsTopologyRequest request{.handle = toolsHandle(interface), .count = entries.size(), .entries = entries.data()};
  REQUIRE(toolsCall(interface, 46, request) == CUDA_SUCCESS);
  for (size_t i = 0; i < 4; ++i)
    CHECK(entries[i].status == 7);
  CHECK(entries[0].unit == 3);
  CHECK(entries[0].value == 0x55);
  CHECK(entries[4].status == 0);
  CHECK(entries[4].value == 0x3e);

  ToolsTopologyRequest empty{.handle = request.handle};
  CHECK(toolsCall(interface, 46, empty) == CUDA_SUCCESS);
  ToolsTopologyRequest missing{.handle = request.handle, .count = 1};
  CHECK(toolsCall(interface, 46, missing) == CUDA_ERROR_INVALID_VALUE);
  for (const uint32_t query : {6U, 7U}) {
    ToolsTopologyEntry entry{.query = query};
    ToolsTopologyRequest unserved{.handle = request.handle, .count = 1, .entries = &entry};
    CHECK(toolsCall(interface, 46, unserved) == CUDA_ERROR_NOT_SUPPORTED);
  }
}

TEST_CASE("CUDA tools topology requests need a handle from the device interface", "[cuda][limits]") {
  createContext();
  const auto *const interface = toolsDeviceInterface();
  REQUIRE(interface != nullptr);
  uint64_t forged = 0;
  ToolsTopologyEntry entry{.query = 1};
  for (const size_t slot : {size_t{46}, size_t{55}, size_t{58}}) {
    const auto call = reinterpret_cast<ToolsRequest>(reinterpret_cast<uintptr_t>(interface[slot]));
    CHECK(call(nullptr) == CUDA_ERROR_INVALID_VALUE);
    ToolsTopologyRequest null{.count = 1, .entries = &entry};
    CHECK(toolsCall(interface, slot, null) == 5);
    ToolsTopologyRequest unknown{.handle = reinterpret_cast<uintptr_t>(&forged), .count = 1, .entries = &entry};
    CHECK(toolsCall(interface, slot, unknown) == 7);
  }
  CHECK(entry.status == 1);
}

TEST_CASE("CUDA tools placement lists the probed multiprocessor order of the RTX 4060 Ti", "[cuda][limits]") {
  const gemstone_test::Environment device(gemstone::environment::Device, "GeForce RTX 4060 Ti");
  createContext();
  const auto *const interface = toolsDeviceInterface();
  REQUIRE(interface != nullptr);
  const auto expected = pairedPlacements({{.cluster = 1, .textureCluster = 0},
                                          {.cluster = 2, .textureCluster = 0},
                                          {.cluster = 0, .textureCluster = 1},
                                          {.cluster = 1, .textureCluster = 2},
                                          {.cluster = 2, .textureCluster = 2},
                                          {.cluster = 0, .textureCluster = 3},
                                          {.cluster = 1, .textureCluster = 4},
                                          {.cluster = 2, .textureCluster = 4},
                                          {.cluster = 0, .textureCluster = 0},
                                          {.cluster = 1, .textureCluster = 1},
                                          {.cluster = 2, .textureCluster = 1},
                                          {.cluster = 0, .textureCluster = 2},
                                          {.cluster = 1, .textureCluster = 3},
                                          {.cluster = 2, .textureCluster = 3},
                                          {.cluster = 0, .textureCluster = 4},
                                          {.cluster = 1, .textureCluster = 5},
                                          {.cluster = 2, .textureCluster = 5}});
  CHECK(toolsPlacements(interface) == expected);

  std::vector<std::array<uint32_t, 4>> spaced(expected.size(), {0x55, 0x55, 0x55, 0x55});
  ToolsPlacementRequest request{.handle = toolsHandle(interface), .count = 3, .stride = 16, .entries = spaced.data()};
  REQUIRE(toolsCall(interface, 55, request) == CUDA_SUCCESS);
  CHECK(request.count == expected.size());
  CHECK(request.stride == 16);
  for (size_t i = 0; i < expected.size(); ++i)
    CHECK(spaced[i] == std::array<uint32_t, 4>{expected[i].cluster, expected[i].textureCluster, 0x55, 0x55});
}

TEST_CASE("CUDA tools topology derives the clusters of an unprobed card from its multiprocessor count", "[cuda][limits]") {
  const gemstone_test::Environment device(gemstone::environment::Device, "Quadro GV100");
  const gemstone_test::Environment devices(gemstone::environment::DeviceCount, "2");
  createContext();
  const auto *const interface = toolsDeviceInterface();
  REQUIRE(interface != nullptr);
  CHECK(toolsTopology(interface, 1).unit == 7);
  std::array<uint32_t, 7> multiprocessors{};
  const auto placements = toolsPlacements(interface);
  REQUIRE(placements.size() == 80);
  for (const auto &placement : placements) {
    REQUIRE(placement.cluster < multiprocessors.size());
    ++multiprocessors[placement.cluster];
  }
  CHECK(multiprocessors == std::array<uint32_t, 7>{12, 12, 12, 12, 12, 10, 10});
  CHECK(std::vector<ToolsPlacement>(placements.begin(), placements.begin() + 4) == pairedPlacements({{0, 0}, {1, 0}}));
  CHECK(std::vector<ToolsPlacement>(placements.begin() + 14, placements.begin() + 18) == pairedPlacements({{0, 2}, {1, 2}}));
  CHECK(placements.back() == ToolsPlacement{4, 5});
  for (uint32_t cluster = 0; cluster < multiprocessors.size(); ++cluster) {
    CHECK(toolsTopology(interface, 2, cluster).value == cluster);
    CHECK(toolsTopology(interface, 3, cluster).value == (cluster < 5 ? 0x3fU : 0x1fU));
    CHECK(toolsTopology(interface, 4, cluster).value == 7);
    CHECK(toolsTopology(interface, 8, cluster).value == 3);
  }
  CHECK(toolsPlacements(interface, 1) == placements);
}

TEST_CASE("CUDA tools topology groups multiprocessors by the target's compute capability", "[cuda][limits]") {
  const auto paired = GENERATE(false, true);
  const gemstone_test::Environment target(gemstone::environment::TargetArch, paired ? "sm_89" : "sm_61");
  createContext();
  const auto *const interface = toolsDeviceInterface();
  REQUIRE(interface != nullptr);
  CHECK(toolsTopology(interface, 1).unit == 1);
  CHECK(toolsTopology(interface, 3).value == (paired ? 0x3U : 0xfU));
  CHECK(toolsPlacements(interface)
        == (paired ? pairedPlacements({{0, 0}, {0, 1}}) : std::vector<ToolsPlacement>{{0, 0}, {0, 2}, {0, 1}, {0, 3}}));
}

TEST_CASE("CUDA tools topology answers query 5 on every unit", "[cuda][limits]") {
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "sm_90");
  createContext();
  const auto *const interface = toolsDeviceInterface();
  REQUIRE(interface != nullptr);
  for (const uint32_t unit : {0U, 1U, 3U, 0x40U}) {
    CAPTURE(unit);
    ToolsTopologyEntry entry{.query = 5, .unit = unit, .value = 0x55};
    ToolsTopologyRequest request{.handle = toolsHandle(interface), .count = 1, .entries = &entry};
    CHECK(toolsCall(interface, 46, request) == CUDA_SUCCESS);
    CHECK(entry.status == 0);
    CHECK(entry.unit == 1);
    CHECK(entry.value == 0x55);
  }
}

TEST_CASE("CUDA tools memory partitions replay the queries of the probed RTX 4060 Ti", "[cuda][limits]") {
  const gemstone_test::Environment device(gemstone::environment::Device, "GeForce RTX 4060 Ti");
  createContext();
  const auto *const interface = toolsDeviceInterface();
  REQUIRE(interface != nullptr);
  std::vector<ToolsTopologyEntry> entries{{.query = 1, .value = 0x55}};
  for (uint32_t partition = 0; partition < 3; ++partition)
    for (const uint32_t query : {2U, 3U, 4U, 6U, 13U})
      entries.push_back({.query = query, .unit = partition, .value = 0x55});
  ToolsTopologyRequest request{.handle = toolsHandle(interface), .count = entries.size(), .entries = entries.data()};
  REQUIRE(toolsCall(interface, 58, request) == CUDA_SUCCESS);
  CHECK(entries[0].status == 0);
  CHECK(entries[0].unit == 3);
  CHECK(entries[0].value == 0);
  constexpr std::array<uint32_t, 15> values{3, 0xff, 1, 3, 0, 3, 0xff, 1, 3, 1, 0, 0, 0, 0, 0};
  for (size_t i = 0; i < values.size(); ++i) {
    CAPTURE(i);
    CHECK(entries[i + 1].status == 0);
    CHECK(entries[i + 1].value == values[i]);
  }
}

TEST_CASE("CUDA tools memory partitions follow the bus width of the device", "[cuda][limits]") {
  const auto [preset, partitions] =
      GENERATE(std::pair{"GeForce RTX 5080", 4U}, std::pair{"GeForce RTX 2080", 4U}, std::pair{"Quadro GV100", 8U});
  const gemstone_test::Environment device(gemstone::environment::Device, preset);
  createContext();
  const auto *const interface = toolsDeviceInterface();
  REQUIRE(interface != nullptr);
  CHECK(toolsTopology(interface, 1, 0, 58).unit == (1U << partitions) - 1);
  CHECK(toolsTopology(interface, 13, partitions - 1, 58).value == partitions - 1);
  CHECK(toolsTopology(interface, 3, partitions - 1, 58).value == 0xff);
  CHECK(toolsTopology(interface, 3, partitions, 58).value == 0);
}

TEST_CASE("CUDA tools memory partitions mark unsupported queries per entry", "[cuda][limits]") {
  createContext();
  const auto *const interface = toolsDeviceInterface();
  REQUIRE(interface != nullptr);
  for (const uint32_t query : {0U, 5U, 7U, 11U, 16U, 0x30U}) {
    CAPTURE(query);
    CHECK(toolsTopology(interface, query, 0, 58).status == 6);
  }
  for (const uint32_t query : {12U}) {
    ToolsTopologyEntry entry{.query = query};
    ToolsTopologyRequest unserved{.handle = toolsHandle(interface), .count = 1, .entries = &entry};
    CHECK(toolsCall(interface, 58, unserved) == CUDA_ERROR_NOT_SUPPORTED);
  }
  ToolsTopologyRequest missing{.handle = toolsHandle(interface), .count = 1};
  CHECK(toolsCall(interface, 58, missing) == CUDA_ERROR_INVALID_VALUE);
}

TEST_CASE("CUDA tools memory partitions answer the queries Blackwell asks", "[cuda][limits]") {
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "sm_120");
  createContext();
  const auto *const interface = toolsDeviceInterface();
  REQUIRE(interface != nullptr);
  std::array<ToolsTopologyEntry, 3> entries{};
  entries[0].query = 14;
  entries[0].value = 0x55;
  entries[1].query = 15;
  entries[1].value = 0x55;
  entries[2].query = 16;
  entries[2].value = 0x55;
  for (auto &entry : entries)
    for (auto &word : entry.reserved)
      word = 0x66;
  ToolsTopologyRequest request{.handle = toolsHandle(interface), .count = entries.size(), .entries = entries.data()};
  REQUIRE(toolsCall(interface, 58, request) == CUDA_SUCCESS);
  CHECK(entries[0].status == 0);
  CHECK(entries[0].unit == 0);
  CHECK(entries[0].value == 0x55);
  CHECK(entries[0].reserved[0] == 0x56);
  CHECK(entries[0].reserved[1] == 0);
  CHECK(entries[0].reserved[2] == 0x66);
  CHECK(entries[0].reserved[3] == 0x66);
  CHECK(entries[1].status == 0);
  CHECK(entries[1].unit == 0);
  CHECK(entries[1].value == 0);
  for (const auto word : entries[1].reserved)
    CHECK(word == 0x66);
  CHECK(entries[2].status == 6);
  CHECK(entries[2].unit == 0);
  CHECK(entries[2].value == 0x55);
  CHECK(entries[2].reserved[0] == 0);
  CHECK(entries[2].reserved[1] == 0);
  CHECK(entries[2].reserved[2] == 0x66);
  CHECK(entries[2].reserved[3] == 0x66);
}

TEST_CASE("CUDA tools device handle release validates its handle", "[cuda][limits]") {
  createContext();
  const auto *const interface = toolsDeviceInterface();
  REQUIRE(interface != nullptr);
  struct ToolsReleaseRequest {
    uint64_t size = 0x10;
    uint64_t object = 0;
  };
  const auto release = toolsSlot<CUresult (*)(void *)>(interface, 5);
  CHECK(release(nullptr) == CUDA_ERROR_INVALID_VALUE);
  ToolsReleaseRequest small{.size = 8, .object = toolsHandle(interface)};
  CHECK(release(&small) == 5);
  ToolsReleaseRequest missing{.object = 0};
  CHECK(release(&missing) == 5);
  uint64_t forged = 0;
  ToolsReleaseRequest unknown{.object = reinterpret_cast<uintptr_t>(&forged)};
  CHECK(release(&unknown) == 7);
  ToolsReleaseRequest valid{.object = toolsHandle(interface)};
  CHECK(release(&valid) == CUDA_SUCCESS);
}

TEST_CASE("CUDA tools register ops report Ampere floorsweep masks matching topology and memory partitions", "[cuda][limits]") {
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "sm_87");
  createContext();
  const auto *const interface = toolsDeviceInterface();
  REQUIRE(interface != nullptr);
  struct ToolsRegisterOp {
    uint8_t operation = 0;
    uint8_t space = 0;
    uint8_t status = 0x55;
    uint8_t flags = 0;
    uint32_t groupMask = 0;
    uint32_t subGroupMask = 0;
    uint32_t offset = 0;
    uint32_t valueHi = 0x55555555;
    uint32_t valueLo = 0x55555555;
    uint32_t andNMaskHi = 0;
    uint32_t andNMaskLo = 0;
  };
  static_assert(sizeof(ToolsRegisterOp) == 32);
  struct ToolsRegisterOpsRequest {
    uint64_t size = 0x20;
    uint64_t object = 0;
    ToolsRegisterOp *ops = nullptr;
    uint64_t count = 0;
  };
  const auto regOps = toolsSlot<CUresult (*)(void *)>(interface, 6);
  const uint64_t handle = toolsHandle(interface);

  const auto read = [&](uint32_t offset) {
    ToolsRegisterOp op{.offset = offset};
    ToolsRegisterOpsRequest request{.object = handle, .ops = &op, .count = 1};
    REQUIRE(regOps(&request) == CUDA_SUCCESS);
    CHECK(op.status == 0);
    CHECK(op.valueHi == 0);
    return op.valueLo;
  };

  const uint32_t gpcCount = toolsTopology(interface, 1).unit;
  REQUIRE(gpcCount == 1);
  CHECK(read(0x820c1c) == ~uint32_t{1});
  CHECK(read(0x820c38) == ~toolsTopology(interface, 3, 0).value);
  CHECK(read(0x820c3c) == ~uint32_t{0});
  CHECK(read(0x820dbc) == ~toolsTopology(interface, 4, 0).value);
  CHECK(read(0x820dc0) == ~uint32_t{0});

  const uint32_t fbpMask = toolsTopology(interface, 1, 0, 58).unit;
  CHECK(read(0x820c14) == ~fbpMask);
  CHECK(read(0x820d38) == ~fbpMask);
  CHECK(read(0x820d70) == ~toolsTopology(interface, 2, 0, 58).value);
  CHECK(read(0x820d74) == ~toolsTopology(interface, 2, 1, 58).value);
  CHECK(read(0x820d78) == ~uint32_t{0});

  ToolsRegisterOpsRequest empty{.object = handle};
  CHECK(regOps(&empty) == CUDA_SUCCESS);
  CHECK(regOps(nullptr) == CUDA_ERROR_INVALID_VALUE);
  ToolsRegisterOpsRequest small{.size = 16, .object = handle};
  CHECK(regOps(&small) == 5);
  ToolsRegisterOpsRequest noHandle{.count = 1};
  CHECK(regOps(&noHandle) == 5);
  uint64_t forged = 0;
  ToolsRegisterOp validOp{.offset = 0x820c1c};
  ToolsRegisterOpsRequest badHandle{.object = reinterpret_cast<uintptr_t>(&forged), .ops = &validOp, .count = 1};
  CHECK(regOps(&badHandle) == 7);
  ToolsRegisterOpsRequest missingOps{.object = handle, .count = 1};
  CHECK(regOps(&missingOps) == CUDA_ERROR_INVALID_VALUE);

  for (const uint32_t unknownOffset : {0x22430U, 0x22480U, 0x22704U, 0x820db8U, 0x820c3aU}) {
    CAPTURE(unknownOffset);
    ToolsRegisterOp op{.offset = unknownOffset};
    ToolsRegisterOpsRequest request{.object = handle, .ops = &op, .count = 1};
    CHECK(regOps(&request) == CUDA_ERROR_NOT_SUPPORTED);
  }
  ToolsRegisterOp writeOp{.operation = 1, .offset = 0x820c1c};
  ToolsRegisterOpsRequest writeRequest{.object = handle, .ops = &writeOp, .count = 1};
  CHECK(regOps(&writeRequest) == CUDA_ERROR_NOT_SUPPORTED);
  ToolsRegisterOp contextOp{.space = 1, .offset = 0x820c1c};
  ToolsRegisterOpsRequest contextRequest{.object = handle, .ops = &contextOp, .count = 1};
  CHECK(regOps(&contextRequest) == CUDA_ERROR_NOT_SUPPORTED);
}

TEST_CASE("CUDA tools register ops report Turing scalability and floorsweep registers matching topology and memory partitions",
          "[cuda][limits]") {
  const gemstone_test::Environment device(gemstone::environment::Device, "GeForce RTX 2080");
  createContext();
  const auto *const interface = toolsDeviceInterface();
  REQUIRE(interface != nullptr);
  struct ToolsRegisterOp {
    uint8_t operation = 0;
    uint8_t space = 0;
    uint8_t status = 0x55;
    uint8_t flags = 0;
    uint32_t groupMask = 0;
    uint32_t subGroupMask = 0;
    uint32_t offset = 0;
    uint32_t valueHi = 0x55555555;
    uint32_t valueLo = 0x55555555;
    uint32_t andNMaskHi = 0;
    uint32_t andNMaskLo = 0;
  };
  static_assert(sizeof(ToolsRegisterOp) == 32);
  struct ToolsRegisterOpsRequest {
    uint64_t size = 0x20;
    uint64_t object = 0;
    ToolsRegisterOp *ops = nullptr;
    uint64_t count = 0;
  };
  const auto regOps = toolsSlot<CUresult (*)(void *)>(interface, 6);
  const uint64_t handle = toolsHandle(interface);

  const auto read = [&](uint32_t offset) {
    ToolsRegisterOp op{.offset = offset};
    ToolsRegisterOpsRequest request{.object = handle, .ops = &op, .count = 1};
    REQUIRE(regOps(&request) == CUDA_SUCCESS);
    CHECK(op.status == 0);
    CHECK(op.valueHi == 0);
    return op.valueLo;
  };

  const uint32_t gpcCount = toolsTopology(interface, 1).unit;
  REQUIRE(gpcCount == 4);
  uint32_t tpcWidth = 0;
  uint32_t pesWidth = 0;
  for (uint32_t gpc = 0; gpc < gpcCount; ++gpc) {
    tpcWidth = std::max(tpcWidth, static_cast<uint32_t>(std::bit_width(toolsTopology(interface, 3, gpc).value)));
    pesWidth = std::max(pesWidth, static_cast<uint32_t>(std::bit_width(toolsTopology(interface, 4, gpc).value)));
  }
  const uint32_t fbpMask = toolsTopology(interface, 1, 0, 58).unit;
  const uint32_t fbpCount = static_cast<uint32_t>(std::popcount(fbpMask));
  REQUIRE(fbpCount == 4);

  CHECK(read(0x22430) == gpcCount);
  CHECK(read(0x22434) == tpcWidth);
  CHECK(read(0x22438) == fbpCount);
  CHECK(read(0x2243c) == fbpCount);
  CHECK(read(0x22460) == pesWidth);

  CHECK(read(0x21c1c) == ~((uint32_t{1} << gpcCount) - 1));
  for (uint32_t gpc = 0; gpc < gpcCount; ++gpc) {
    CAPTURE(gpc);
    CHECK(read(0x21c38 + (4 * gpc)) == ~toolsTopology(interface, 3, gpc).value);
    CHECK(read(0x21dbc + (4 * gpc)) == ~toolsTopology(interface, 4, gpc).value);
  }
  CHECK(read(0x21c38 + (4 * gpcCount)) == ~uint32_t{0});
  CHECK(read(0x21dbc + (4 * gpcCount)) == ~uint32_t{0});

  CHECK(read(0x21c14) == ~fbpMask);
  CHECK(read(0x21d38) == ~fbpMask);
  for (uint32_t fbp = 0; fbp < fbpCount; ++fbp) {
    CAPTURE(fbp);
    CHECK(read(0x21d70 + (4 * fbp)) == ~toolsTopology(interface, 2, fbp, 58).value);
  }
  CHECK(read(0x21d70 + (4 * fbpCount)) == ~uint32_t{0});

  ToolsRegisterOpsRequest empty{.object = handle};
  CHECK(regOps(&empty) == CUDA_SUCCESS);
  CHECK(regOps(nullptr) == CUDA_ERROR_INVALID_VALUE);
  ToolsRegisterOp validOp{.offset = 0x22430};
  ToolsRegisterOpsRequest small{.size = 16, .object = handle, .ops = &validOp, .count = 1};
  CHECK(regOps(&small) == 5);
  uint64_t forged = 0;
  ToolsRegisterOpsRequest badHandle{.object = reinterpret_cast<uintptr_t>(&forged), .ops = &validOp, .count = 1};
  CHECK(regOps(&badHandle) == 7);

  for (const uint32_t unknownOffset : {0x22450U, 0x21db8U, 0x14002cU, 0x21c3aU, 0x820c1cU}) {
    CAPTURE(unknownOffset);
    ToolsRegisterOp op{.offset = unknownOffset};
    ToolsRegisterOpsRequest request{.object = handle, .ops = &op, .count = 1};
    CHECK(regOps(&request) == CUDA_ERROR_NOT_SUPPORTED);
  }
  ToolsRegisterOp writeOp{.operation = 1, .offset = 0x22430};
  ToolsRegisterOpsRequest writeRequest{.object = handle, .ops = &writeOp, .count = 1};
  CHECK(regOps(&writeRequest) == CUDA_ERROR_NOT_SUPPORTED);
}

TEST_CASE("CUDA tools register ops refuse targets without a register layout", "[cuda][limits]") {
  const auto *const arch = GENERATE("sm_89", "sm_90");
  CAPTURE(arch);
  const gemstone_test::Environment target(gemstone::environment::TargetArch, arch);
  createContext();
  const auto *const interface = toolsDeviceInterface();
  REQUIRE(interface != nullptr);
  struct ToolsRegisterOp {
    uint8_t operation = 0;
    uint8_t space = 0;
    uint8_t status = 0;
    uint8_t flags = 0;
    uint32_t groupMask = 0;
    uint32_t subGroupMask = 0;
    uint32_t offset = 0x820c1c;
    uint32_t valueHi = 0;
    uint32_t valueLo = 0;
    uint32_t andNMaskHi = 0;
    uint32_t andNMaskLo = 0;
  };
  struct ToolsRegisterOpsRequest {
    uint64_t size = 0x20;
    uint64_t object = 0;
    ToolsRegisterOp *ops = nullptr;
    uint64_t count = 1;
  };
  const auto regOps = toolsSlot<CUresult (*)(void *)>(interface, 6);
  ToolsRegisterOp op{};
  ToolsRegisterOpsRequest request{.object = toolsHandle(interface), .ops = &op, .count = 1};
  CHECK(regOps(&request) == CUDA_ERROR_NOT_SUPPORTED);
}

TEST_CASE("CUDA tools device profiling setup classifies the driver object once", "[cuda][limits]") {
  createContext();
  const auto *const interface = toolsDeviceInterface();
  REQUIRE(interface != nullptr);
  const auto setup = toolsSlot<CUresult (*)(void *)>(interface, 37);
  const auto state = toolsSlot<CUresult (*)(void *)>(interface, 39);
  struct ToolsProfilingRequest {
    uint32_t size;
    uint32_t flag;
    uint64_t object;
  };
  ToolsHandleRequest first{.size = 0x20};
  REQUIRE(toolsCall(interface, 4, first) == CUDA_SUCCESS);
  auto *const object = reinterpret_cast<uint32_t *>(static_cast<uintptr_t>(first.handle));
  CHECK(object[9] == 0);
  CHECK(object[14] == 0);
  ToolsProfilingRequest request{.size = 0x10, .flag = 0, .object = first.handle};
  CHECK(state(&request) == 7);
  CHECK(setup(&request) == CUDA_SUCCESS);
  CHECK(object[9] == 0xc0000006);
  CHECK(object[14] == 0xb2cc);
  CHECK(state(&request) == 12);
  CHECK(setup(&request) == 5);
  object[9] = 0;
  object[14] = 0;
  CHECK(setup(&request) == 7);
  object[9] = 0xc0000006;
  object[14] = 0xb2cc;
  CHECK(state(&request) == 12);

  ToolsHandleRequest second{.size = 0x20};
  REQUIRE(toolsCall(interface, 4, second) == CUDA_SUCCESS);
  request.object = second.handle;
  CHECK(state(&request) == 7);
  CHECK(setup(&request) == CUDA_SUCCESS);
  CHECK(setup(&request) == 5);

  request.object = 0;
  CHECK(setup(&request) == 5);
  CHECK(state(&request) == 5);
  CHECK(setup(nullptr) == CUDA_ERROR_INVALID_VALUE);
  CHECK(state(nullptr) == CUDA_ERROR_INVALID_VALUE);
}

TEST_CASE("CUDA tools device capability queries answer what the probed driver answers", "[cuda][limits]") {
  createContext();
  const auto *const interface = toolsDeviceInterface();
  REQUIRE(interface != nullptr);
  struct ToolsDeviceQuery {
    uint32_t size = 0x18;
    uint32_t reserved = 0;
    uint64_t object = 0;
    uint64_t answer = 0x5555555555555555;
    uint64_t detail = 0x5555555555555555;
  };
  for (const size_t slot : {48, 56}) {
    CAPTURE(slot);
    ToolsDeviceQuery missing;
    CHECK(toolsCall(interface, slot, missing) == 5);
    CHECK(missing.answer == 0x5555555555555555);
    CHECK(missing.detail == 0x5555555555555555);
    ToolsDeviceQuery request{.object = toolsHandle(interface)};
    CHECK(toolsCall(interface, slot, request) == CUDA_SUCCESS);
    CHECK((request.answer & 0xff) == 0);
    CHECK(request.detail == 0x5555555555555555);
  }
}

TEST_CASE("CUDA tools attribute table fills the versioned device record up to the requested size", "[cuda][limits]") {
  createContext();
  const auto *const table = toolsTable(ToolsAttributeId);
  const auto describe = toolsSlot<CUresult (*)(void *, int)>(table, 16);
  const auto filled = [] {
    std::array<unsigned char, 48> bytes{};
    bytes.fill(0x55);
    return bytes;
  };
  std::array<unsigned char, 40> record{};
  record[0] = 40;
  std::fill_n(record.begin() + 8, 8, 0xff);
  for (const uint32_t requested : {1U, 7U, 12U, 39U, 40U, 41U, 0xffffffffU}) {
    CAPTURE(requested);
    auto out = filled();
    std::memcpy(out.data(), &requested, sizeof(requested));
    auto expected = out;
    const uint32_t written = std::min<uint32_t>(requested, record.size());
    auto reply = record;
    reply[0] = static_cast<unsigned char>(written);
    std::copy_n(reply.begin(), written, expected.begin());
    CHECK(describe(out.data(), 0) == CUDA_SUCCESS);
    CHECK(out == expected);
  }
  auto untouched = filled();
  CHECK(describe(untouched.data(), 1) == CUDA_ERROR_INVALID_DEVICE);
  CHECK(describe(untouched.data(), -1) == CUDA_ERROR_INVALID_DEVICE);
  CHECK(untouched == filled());
  uint32_t empty = 0;
  CHECK(describe(&empty, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(describe(&empty, 1) == CUDA_ERROR_INVALID_VALUE);
  CHECK(describe(nullptr, 0) == CUDA_ERROR_INVALID_VALUE);
}

TEST_CASE("CUDA tools architecture query flags the architectures the probed driver flags", "[cuda][limits]") {
  constexpr std::array<unsigned char, 16> id{0xd7, 0xbd, 0x8a, 0xf8, 0xe7, 0xac, 0xca, 0x4a,
                                             0xbd, 0xbc, 0xfb, 0x1f, 0x1b, 0x3f, 0xcf, 0x33};
  createContext();
  const auto query = toolsSlot<CUresult (*)(uint32_t, uint32_t, uint32_t *)>(toolsTable(id), 7);
  for (const uint32_t architecture : {0x160U, 0x170U, 0x180U, 0x110U, 0x140U, 0x190U, 0x1a0U, 0x1b0U, 0x19U, 0x1900U, 0U})
    for (const uint32_t implementation : {0U, 6U, 0x100U}) {
      CAPTURE(architecture, implementation);
      uint32_t flag = 0x55;
      CHECK(query(architecture, implementation, &flag) == CUDA_SUCCESS);
      CHECK(flag == (architecture == 0x160 || architecture == 0x170 || architecture == 0x180 ? 1U : 0U));
    }
  CHECK(query(0x190, 6, nullptr) == CUDA_ERROR_INVALID_VALUE);
}
