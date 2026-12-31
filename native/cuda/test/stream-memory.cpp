#include <algorithm>
#include <array>
#include <atomic>
#include <chrono>
#include <cstddef>
#include <cstdint>
#include <cstring>
#include <fstream>
#include <ios>
#include <sstream>
#include <string>
#include <thread>
#include <vector>

#include <unistd.h>

#ifdef __SANITIZE_ADDRESS__
  #include <sanitizer/allocator_interface.h>
#endif

#ifdef __APPLE__
  #include <malloc/malloc.h>
#endif

#include <catch2/catch_test_macros.hpp>
#include <cuda.h>
#include <cuda_runtime_api.h>

#include <gemstone/platform.hpp>
#include <gemstone/test_support.hpp>

#include "../../rpc/test/rpc_fixture.hpp"
#include <environment_keys.hpp>
#ifndef _WIN32
  #include <sys/wait.h>
#endif

extern "C" CUresult cuCtxCreate_v2(CUcontext *context, unsigned flags, CUdevice device);
extern "C" CUresult cuProfilerStart();
extern "C" CUresult cuProfilerStop();

// cuda.h maps these names to their _v2 entry points; declare the unversioned exports.
#undef cuMemAdvise
#undef cuMemPrefetchAsync
extern "C" CUresult cuMemPrefetchAsync(CUdeviceptr devPtr, size_t count, CUdevice device, CUstream stream);
extern "C" CUresult cuMemAdvise(CUdeviceptr devPtr, size_t count, CUmem_advise advice, CUdevice device);

namespace {

// The facade connects to the execution service once per process, so every case shares this fixture.
gemstone_test::RpcFixture fixture;
const std::string Endpoint = fixture.endpoint();
const gemstone_test::Environment RpcEndpoint(gemstone::environment::RpcEndpoint, Endpoint.c_str());
const gemstone_test::Environment RpcClient(gemstone::environment::RpcClientId, "42");

CUcontext createContext() {
  REQUIRE(cuInit(0) == CUDA_SUCCESS);
  CUcontext context = nullptr;
  REQUIRE(cuCtxCreate_v2(&context, 0, 0) == CUDA_SUCCESS);
  return context;
}

bool inProgramBreakHeap(const void *pointer) {
#ifdef __APPLE__
  return malloc_zone_from_ptr(pointer) != nullptr;
#else
  std::ifstream maps("/proc/self/maps");
  for (std::string line; std::getline(maps, line);) {
    if (!line.ends_with("[heap]")) continue;
    uintptr_t begin = 0;
    uintptr_t end = 0;
    char dash = 0;
    std::istringstream range(line);
    range >> std::hex >> begin >> dash >> end;
    const auto address = reinterpret_cast<uintptr_t>(pointer);
    return address >= begin && address < end;
  }
  return false;
#endif
}

std::vector<uint8_t> readDevice(CUdeviceptr device, size_t size) {
  std::vector<uint8_t> bytes(size);
  REQUIRE(cuMemcpyDtoH_v2(bytes.data(), device, size) == CUDA_SUCCESS);
  return bytes;
}

// Writes `value` in `width` elements of each row, `pitch` bytes apart, leaving the padding untouched.
template <class T> void setRows(std::vector<uint8_t> &image, size_t pitch, T value, size_t width, size_t height) {
  for (size_t row = 0; row < height; ++row)
    for (size_t column = 0; column < width; ++column)
      std::memcpy(image.data() + (row * pitch) + (column * sizeof(T)), &value, sizeof(T));
}

uint64_t poolUsage(CUmemoryPool pool, CUmemPool_attribute attribute) {
  uint64_t bytes = 0;
  REQUIRE(cuMemPoolGetAttribute(pool, attribute, &bytes) == CUDA_SUCCESS);
  return bytes;
}

#ifdef __linux__
uint64_t residentBytes() {
  #ifdef __SANITIZE_ADDRESS__
  __sanitizer_purge_allocator();
  #endif
  std::ifstream statm("/proc/self/statm");
  uint64_t pages = 0;
  uint64_t resident = 0;
  statm >> pages >> resident;
  REQUIRE(statm.good());
  return resident * static_cast<uint64_t>(sysconf(_SC_PAGESIZE));
}
#endif

void CUDA_CB delayStream(void *flag) {
  std::this_thread::sleep_for(std::chrono::milliseconds(150));
  static_cast<std::atomic<bool> *>(flag)->store(true);
}

} // namespace

TEST_CASE("pitched memset writes each row and leaves padding", "[cuda][memset]") {
  auto *const context = createContext();
  constexpr size_t pitch = 16;
  constexpr size_t width = 6;
  constexpr size_t height = 4;
  constexpr size_t size = pitch * height;
  CUdeviceptr device = 0;
  REQUIRE(cuMemAlloc_v2(&device, size) == CUDA_SUCCESS);
  REQUIRE(cuMemsetD8_v2(device, 0xEE, size) == CUDA_SUCCESS);

  std::vector<uint8_t> expected(size, 0xEE);
  REQUIRE(cuMemsetD2D8_v2(device, pitch, 0x5A, width, height) == CUDA_SUCCESS);
  setRows<uint8_t>(expected, pitch, 0x5A, width, height);
  CHECK(readDevice(device, size) == expected);

  REQUIRE(cuMemsetD2D32_v2(device, pitch, 0xA1B2C3D4U, 2, 2) == CUDA_SUCCESS);
  setRows<uint32_t>(expected, pitch, 0xA1B2C3D4U, 2, 2);
  CHECK(readDevice(device, size) == expected);

  REQUIRE(cuMemsetD2D16_v2(device, pitch, 0x1234, 3, 1) == CUDA_SUCCESS);
  setRows<uint16_t>(expected, pitch, 0x1234, 3, 1);
  CHECK(readDevice(device, size) == expected);

  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  REQUIRE(cuMemsetD2D8Async(device, pitch, 0x7F, width, height, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  setRows<uint8_t>(expected, pitch, 0x7F, width, height);
  CHECK(readDevice(device, size) == expected);

  CHECK(cuMemsetD2D8_v2(device, width - 1, 0, width, height) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemsetD2D8_v2(device, pitch, 0, 0, height) == CUDA_SUCCESS);

  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(device) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("runtime memset fills linear and pitched allocations", "[cuda][memset]") {
  constexpr size_t size = 64;
  void *device = nullptr;
  REQUIRE(cudaMalloc(&device, size) == cudaSuccess);
  const auto base = reinterpret_cast<CUdeviceptr>(device);
  std::vector<uint8_t> host(size, 0x11);
  REQUIRE(cudaMemcpy(device, host.data(), size, cudaMemcpyHostToDevice) == cudaSuccess);

  REQUIRE(cudaMemset(device, 0, size) == cudaSuccess);
  CHECK(readDevice(base, size) == std::vector<uint8_t>(size, 0));

  cudaStream_t stream = nullptr;
  REQUIRE(cudaStreamCreate(&stream) == cudaSuccess);
  REQUIRE(cudaMemsetAsync(device, 0x7B, size / 2, stream) == cudaSuccess);
  REQUIRE(cudaStreamSynchronize(stream) == cudaSuccess);
  std::vector<uint8_t> expected(size, 0);
  std::fill_n(expected.begin(), size / 2, 0x7B);
  CHECK(readDevice(base, size) == expected);

  constexpr size_t pitch = 16;
  REQUIRE(cudaMemset2D(device, pitch, 0x5A, 6, 4) == cudaSuccess);
  setRows<uint8_t>(expected, pitch, 0x5A, 6, 4);
  CHECK(readDevice(base, size) == expected);

  REQUIRE(cudaMemset2DAsync(device, pitch, 0x3C, 2, 2, stream) == cudaSuccess);
  REQUIRE(cudaStreamSynchronize(stream) == cudaSuccess);
  setRows<uint8_t>(expected, pitch, 0x3C, 2, 2);
  CHECK(readDevice(base, size) == expected);

  CHECK(cudaMemset(device, 0, 0) == cudaSuccess);
  CHECK(cudaMemset2D(device, 4, 0, 8, 2) == cudaErrorInvalidValue);

  REQUIRE(cudaStreamDestroy(stream) == cudaSuccess);
  REQUIRE(cudaFree(device) == cudaSuccess);
}

TEST_CASE("runtime memset fills an allocation past the 32-bit element count", "[cuda][memset][capacity]") {
  auto *const context = createContext();
  constexpr size_t size = (size_t{1} << 32) + 4096;
  void *device = nullptr;
  REQUIRE(cudaMalloc(&device, size) == cudaSuccess);
  REQUIRE(cudaMemset(device, 0xA5, size) == cudaSuccess);
  auto *const tail = static_cast<uint8_t *>(device) + size - 16;
  std::array<uint8_t, 16> expected{};
  expected.fill(0xA5);
  std::array<uint8_t, 16> readBack{};
  REQUIRE(cudaMemcpy(readBack.data(), tail, readBack.size(), cudaMemcpyDeviceToHost) == cudaSuccess);
  CHECK(readBack == expected);
  REQUIRE(cudaFree(device) == cudaSuccess);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("runtime memset past its allocation fails without writing", "[cuda][memset]") {
  constexpr size_t size = size_t{8} << 20;
  void *device = nullptr;
  REQUIRE(cudaMalloc(&device, size) == cudaSuccess);
  const std::vector<uint8_t> image(size, 0x11);
  REQUIRE(cudaMemcpy(device, image.data(), size, cudaMemcpyHostToDevice) == cudaSuccess);
  const auto unchanged = [&] {
    std::vector<uint8_t> readBack(size);
    REQUIRE(cudaMemcpy(readBack.data(), device, size, cudaMemcpyDeviceToHost) == cudaSuccess);
    return std::all_of(readBack.begin(), readBack.end(), [](uint8_t byte) { return byte == 0x11; });
  };
  CHECK(cudaMemset(device, 0x22, size + 1) == cudaErrorInvalidValue);
  CHECK(unchanged());
  CHECK(cuMemsetD32_v2(reinterpret_cast<CUdeviceptr>(device), 0, (SIZE_MAX / 4) + 1) == CUDA_ERROR_INVALID_VALUE);
  CHECK(unchanged());
  REQUIRE(cudaFree(device) == cudaSuccess);
}

TEST_CASE("device allocations past the memory of the selected device report out of memory", "[cuda][memory][capacity]") {
  const gemstone_test::Environment device(gemstone::environment::Device, "GeForce GTX 980");
  auto *const context = createContext();
  CUmemoryPool defaultPool = nullptr;
  REQUIRE(cuDeviceGetDefaultMemPool(&defaultPool, 0) == CUDA_SUCCESS);
  REQUIRE(cuMemPoolTrimTo(defaultPool, 0) == CUDA_SUCCESS);
  size_t available = 0;
  size_t total = 0;
  REQUIRE(cuMemGetInfo_v2(&available, &total) == CUDA_SUCCESS);
  REQUIRE(total == (size_t{4} << 30));

  void *pointer = nullptr;
  CUdeviceptr driverPointer = 0;
  CHECK(cudaMalloc(&pointer, total + 1) == cudaErrorMemoryAllocation);
  CHECK(cudaMalloc(&pointer, SIZE_MAX) == cudaErrorMemoryAllocation);
  CHECK(cuMemAlloc_v2(&driverPointer, total + 1) == CUDA_ERROR_OUT_OF_MEMORY);
  CHECK(cuMemAlloc_v2(&driverPointer, SIZE_MAX) == CUDA_ERROR_OUT_OF_MEMORY);

  void *first = nullptr;
  void *second = nullptr;
  REQUIRE(cudaMalloc(&first, (available / 2) + 4096) == cudaSuccess);
  CHECK(cudaMalloc(&second, available / 2) == cudaErrorMemoryAllocation);
  REQUIRE(cudaFree(first) == cudaSuccess);
  REQUIRE(cudaMalloc(&second, available / 2) == cudaSuccess);
  REQUIRE(cudaFree(second) == cudaSuccess);

  size_t remaining = 0;
  REQUIRE(cuMemGetInfo_v2(&remaining, &total) == CUDA_SUCCESS);
  CHECK(remaining == available);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("zero byte device allocations return a null runtime pointer and fail in the driver", "[cuda][memory]") {
  auto *const context = createContext();
  void *pointer = nullptr;
  CHECK(cudaMalloc(&pointer, 0) == cudaSuccess);
  CHECK(pointer == nullptr);
  CUdeviceptr driverPointer = 0;
  CHECK(cuMemAlloc_v2(&driverPointer, 0) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("freeing a null device pointer on a stream is a no-op", "[cuda][stream][memory]") {
  auto *const context = createContext();
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  CHECK(cuMemFree_v2(0) == CUDA_SUCCESS);
  CHECK(cuMemFreeAsync(0, stream) == CUDA_SUCCESS);
  CHECK(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("the runtime reports the stream priority range", "[cuda][stream]") {
  auto *const context = createContext();
  int least = -1;
  int greatest = -1;
  REQUIRE(cudaDeviceGetStreamPriorityRange(&least, &greatest) == cudaSuccess);
  CHECK(least == 0);
  CHECK(greatest == -5);
  CHECK(cudaDeviceGetStreamPriorityRange(nullptr, &greatest) == cudaErrorInvalidValue);
  CHECK(cudaDeviceGetStreamPriorityRange(&least, nullptr) == cudaErrorInvalidValue);
  least = -1;
  greatest = -1;
  REQUIRE(cuCtxGetStreamPriorityRange(&least, &greatest) == CUDA_SUCCESS);
  CHECK(least == 0);
  CHECK(greatest == -5);
  greatest = -1;
  REQUIRE(cuCtxGetStreamPriorityRange(nullptr, &greatest) == CUDA_SUCCESS);
  CHECK(greatest == -5);
  least = -1;
  REQUIRE(cuCtxGetStreamPriorityRange(&least, nullptr) == CUDA_SUCCESS);
  CHECK(least == 0);
  REQUIRE(cuCtxGetStreamPriorityRange(nullptr, nullptr) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("the runtime resolves driver entry points by name", "[cuda][driver-entry]") {
  auto *const context = createContext();
  void *function = nullptr;
  cudaDriverEntryPointQueryResult status = cudaDriverEntryPointSymbolNotFound;
  REQUIRE(cudaGetDriverEntryPointByVersion("cuMemAlloc", &function, CUDA_VERSION, cudaEnableDefault, &status) == cudaSuccess);
  CHECK(status == cudaDriverEntryPointSuccess);
  CHECK(function != nullptr);

  function = nullptr;
  REQUIRE(cudaGetDriverEntryPointByVersion("cuMemAlloc", &function, 12000, cudaEnableDefault, &status) == cudaSuccess);
  CHECK(status == cudaDriverEntryPointSuccess);
  CHECK(function != nullptr);

  function = reinterpret_cast<void *>(1);
  REQUIRE(cudaGetDriverEntryPointByVersion("cuNoSuchEntryPoint", &function, CUDA_VERSION, cudaEnableDefault, &status) == cudaSuccess);
  CHECK(status == cudaDriverEntryPointSymbolNotFound);
  CHECK(function == nullptr);

  CHECK(cudaGetDriverEntryPointByVersion(nullptr, &function, CUDA_VERSION, cudaEnableDefault, &status) == cudaErrorInvalidValue);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("stream context reports the context that created the stream", "[cuda][stream]") {
  auto *const first = createContext();
  CUcontext owner = nullptr;
  REQUIRE(cuStreamGetCtx(nullptr, &owner) == CUDA_SUCCESS);
  CHECK(owner == first);
  REQUIRE(cuStreamGetCtx(CU_STREAM_LEGACY, &owner) == CUDA_SUCCESS);
  CHECK(owner == first);
  REQUIRE(cuStreamGetCtx(CU_STREAM_PER_THREAD, &owner) == CUDA_SUCCESS);
  CHECK(owner == first);
  CHECK(cuStreamGetCtx(nullptr, nullptr) == CUDA_ERROR_INVALID_VALUE);

  CUstream firstStream = nullptr;
  REQUIRE(cuStreamCreate(&firstStream, 0) == CUDA_SUCCESS);

  CUcontext second = nullptr;
  REQUIRE(cuCtxCreate_v2(&second, 0, 0) == CUDA_SUCCESS);
  CUstream secondStream = nullptr;
  REQUIRE(cuStreamCreate(&secondStream, 0) == CUDA_SUCCESS);

  owner = nullptr;
  REQUIRE(cuStreamGetCtx(firstStream, &owner) == CUDA_SUCCESS);
  CHECK(owner == first);
  REQUIRE(cuStreamGetCtx(secondStream, &owner) == CUDA_SUCCESS);
  CHECK(owner == second);

  REQUIRE(cuStreamDestroy_v2(firstStream) == CUDA_SUCCESS);
  CHECK(cuStreamGetCtx(firstStream, &owner) == CUDA_ERROR_INVALID_HANDLE);

  REQUIRE(cuStreamDestroy_v2(secondStream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(second) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(first) == CUDA_SUCCESS);
}

TEST_CASE("stream flags report whether the stream is non-blocking", "[cuda][stream]") {
  auto *const context = createContext();
  unsigned flags = ~0U;
  REQUIRE(cuStreamGetFlags(nullptr, &flags) == CUDA_SUCCESS);
  CHECK(flags == 0);

  CUstream blocking = nullptr;
  REQUIRE(cuStreamCreate(&blocking, 0) == CUDA_SUCCESS);
  CUstream nonBlocking = nullptr;
  REQUIRE(cuStreamCreate(&nonBlocking, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);

  REQUIRE(cuStreamGetFlags(blocking, &flags) == CUDA_SUCCESS);
  CHECK(flags == 0);
  REQUIRE(cuStreamGetFlags(nonBlocking, &flags) == CUDA_SUCCESS);
  CHECK(flags == CU_STREAM_NON_BLOCKING);
  CHECK(cuStreamGetFlags(blocking, nullptr) == CUDA_ERROR_INVALID_VALUE);

  REQUIRE(cuStreamDestroy_v2(blocking) == CUDA_SUCCESS);
  CHECK(cuStreamGetFlags(blocking, &flags) == CUDA_ERROR_INVALID_HANDLE);

  REQUIRE(cuStreamDestroy_v2(nonBlocking) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("memory pool accounting follows allocation, free and trim", "[cuda][memory-pool]") {
  auto *const context = createContext();
  constexpr size_t bytes = static_cast<size_t>(256 * 1024);

  CUmemPoolProps props{};
  props.allocType = CU_MEM_ALLOCATION_TYPE_PINNED;
  props.handleTypes = CU_MEM_HANDLE_TYPE_NONE;
  props.location.type = CU_MEM_LOCATION_TYPE_DEVICE;
  props.location.id = 0;
  CUmemoryPool pool = nullptr;
  REQUIRE(cuMemPoolCreate(&pool, &props) == CUDA_SUCCESS);
  CUmemoryPool defaultPool = nullptr;
  REQUIRE(cuDeviceGetDefaultMemPool(&defaultPool, 0) == CUDA_SUCCESS);
  CHECK(defaultPool != pool);

  uint64_t threshold = ~uint64_t{0};
  REQUIRE(cuMemPoolSetAttribute(pool, CU_MEMPOOL_ATTR_RELEASE_THRESHOLD, &threshold) == CUDA_SUCCESS);
  CHECK(poolUsage(pool, CU_MEMPOOL_ATTR_RELEASE_THRESHOLD) == threshold);

  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  CUdeviceptr pointer = 0;
  REQUIRE(cuMemAllocFromPoolAsync(&pointer, bytes, pool, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(poolUsage(pool, CU_MEMPOOL_ATTR_USED_MEM_CURRENT) >= bytes);
  CHECK(poolUsage(pool, CU_MEMPOOL_ATTR_USED_MEM_HIGH) >= bytes);
  CHECK(poolUsage(pool, CU_MEMPOOL_ATTR_RESERVED_MEM_CURRENT) >= bytes);

  REQUIRE(cuMemFreeAsync(pointer, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(poolUsage(pool, CU_MEMPOOL_ATTR_USED_MEM_CURRENT) == 0);
  CHECK(poolUsage(pool, CU_MEMPOOL_ATTR_USED_MEM_HIGH) >= bytes);
  CHECK(poolUsage(pool, CU_MEMPOOL_ATTR_RESERVED_MEM_CURRENT) >= bytes);
  CHECK(poolUsage(pool, CU_MEMPOOL_ATTR_RESERVED_MEM_HIGH) >= bytes);

  REQUIRE(cuMemPoolTrimTo(pool, 0) == CUDA_SUCCESS);
  CHECK(poolUsage(pool, CU_MEMPOOL_ATTR_RESERVED_MEM_CURRENT) == 0);
  CHECK(poolUsage(pool, CU_MEMPOOL_ATTR_RESERVED_MEM_HIGH) >= bytes);

  const auto defaultUsed = poolUsage(defaultPool, CU_MEMPOOL_ATTR_USED_MEM_CURRENT);
  REQUIRE(cuMemAllocAsync(&pointer, bytes, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(poolUsage(defaultPool, CU_MEMPOOL_ATTR_USED_MEM_CURRENT) == defaultUsed + bytes);
  REQUIRE(cuMemFreeAsync(pointer, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(poolUsage(defaultPool, CU_MEMPOOL_ATTR_USED_MEM_CURRENT) == defaultUsed);

  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemPoolDestroy(pool) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

namespace {

constexpr const char *SmallDeviceBytes = "268435456";

CUmemoryPool createDevicePool() {
  CUmemPoolProps properties{};
  properties.allocType = CU_MEM_ALLOCATION_TYPE_PINNED;
  properties.location.type = CU_MEM_LOCATION_TYPE_DEVICE;
  CUmemoryPool pool = nullptr;
  REQUIRE(cuMemPoolCreate(&pool, &properties) == CUDA_SUCCESS);
  return pool;
}

size_t freeDeviceBytes() {
  size_t available = 0;
  size_t total = 0;
  REQUIRE(cuMemGetInfo_v2(&available, &total) == CUDA_SUCCESS);
  return available;
}

void CUDA_CB holdStream(void *open) {
  const auto deadline = std::chrono::steady_clock::now() + gemstone_test::scaled(std::chrono::seconds(5));
  while (!*static_cast<std::atomic_bool *>(open) && std::chrono::steady_clock::now() < deadline)
    std::this_thread::sleep_for(std::chrono::milliseconds(1));
}

} // namespace

TEST_CASE("CUDA pool memory freed asynchronously returns at a synchronisation, as on an RTX 4060 Ti", "[cuda][memory-pool]") {
  auto *const context = createContext();
  constexpr size_t bytes = size_t{32} << 20;
  for (int release = 0; release < 5; ++release) {
    CAPTURE(release);
    auto *const pool = createDevicePool();
    CUstream stream = nullptr;
    CUstream other = nullptr;
    CUevent event = nullptr;
    REQUIRE(cuStreamCreate(&stream, CU_STREAM_DEFAULT) == CUDA_SUCCESS);
    REQUIRE(cuStreamCreate(&other, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
    REQUIRE(cuEventCreate(&event, CU_EVENT_DEFAULT) == CUDA_SUCCESS);
    const auto before = freeDeviceBytes();
    CUdeviceptr pointer = 0;
    REQUIRE(cuMemAllocFromPoolAsync(&pointer, bytes, pool, stream) == CUDA_SUCCESS);
    REQUIRE(cuMemFreeAsync(pointer, stream) == CUDA_SUCCESS);
    REQUIRE(cuEventRecord(event, stream) == CUDA_SUCCESS);

    REQUIRE(cuStreamSynchronize(other) == CUDA_SUCCESS);
    CHECK(cuStreamQuery(other) == CUDA_SUCCESS);
    REQUIRE(cuMemPoolTrimTo(pool, 0) == CUDA_SUCCESS);
    CUdeviceptr small = 0;
    REQUIRE(cuMemAlloc_v2(&small, 4096) == CUDA_SUCCESS);
    REQUIRE(cuMemFree_v2(small) == CUDA_SUCCESS);
    CHECK(freeDeviceBytes() == before - bytes);
    CHECK(poolUsage(pool, CU_MEMPOOL_ATTR_RESERVED_MEM_CURRENT) == bytes);

    switch (release) {
      case 0: REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS); break;
      case 1: REQUIRE(cuStreamSynchronize(nullptr) == CUDA_SUCCESS); break;
      case 2: REQUIRE(cuCtxSynchronize() == CUDA_SUCCESS); break;
      case 3: REQUIRE(cuEventSynchronize(event) == CUDA_SUCCESS); break;
      default: REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS); break;
    }
    CHECK(poolUsage(pool, CU_MEMPOOL_ATTR_RESERVED_MEM_CURRENT) == 0);
    CHECK(freeDeviceBytes() == before);

    if (release != 4) REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
    REQUIRE(cuStreamDestroy_v2(other) == CUDA_SUCCESS);
    REQUIRE(cuEventDestroy_v2(event) == CUDA_SUCCESS);
    REQUIRE(cuMemPoolDestroy(pool) == CUDA_SUCCESS);
  }
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("CUDA allocations reclaim pool memory only after a synchronisation, as on an RTX 4060 Ti", "[cuda][memory-pool]") {
  const gemstone_test::Environment budget(gemstone::environment::DeviceMemoryBytes, SmallDeviceBytes);
  auto *const context = createContext();
  REQUIRE(cuDevicePrimaryCtxReset_v2(0) == CUDA_SUCCESS);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, CU_STREAM_DEFAULT) == CUDA_SUCCESS);
  constexpr size_t bytes = size_t{160} << 20;
  for (const auto threshold : {uint64_t{0}, ~uint64_t{0}}) {
    CAPTURE(threshold);
    auto *const pool = createDevicePool();
    auto kept = threshold;
    REQUIRE(cuMemPoolSetAttribute(pool, CU_MEMPOOL_ATTR_RELEASE_THRESHOLD, &kept) == CUDA_SUCCESS);
    CUdeviceptr pooled = 0;
    REQUIRE(cuMemAllocFromPoolAsync(&pooled, bytes, pool, stream) == CUDA_SUCCESS);
    REQUIRE(cuMemFreeAsync(pooled, stream) == CUDA_SUCCESS);
    CUdeviceptr direct = 0;
    CHECK(cuMemAlloc_v2(&direct, bytes) == CUDA_ERROR_OUT_OF_MEMORY);
    REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
    CHECK(poolUsage(pool, CU_MEMPOOL_ATTR_RESERVED_MEM_CURRENT) == (threshold == 0 ? 0 : bytes));
    REQUIRE(cuMemAlloc_v2(&direct, bytes) == CUDA_SUCCESS);
    CHECK(poolUsage(pool, CU_MEMPOOL_ATTR_RESERVED_MEM_CURRENT) == 0);
    REQUIRE(cuMemFree_v2(direct) == CUDA_SUCCESS);
    REQUIRE(cuMemPoolDestroy(pool) == CUDA_SUCCESS);
  }
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("CUDA pool memory is reusable as soon as cuMemFreeAsync returns, as on an RTX 4060 Ti", "[cuda][memory-pool]") {
  auto *const context = createContext();
  auto *const pool = createDevicePool();
  CUstream stream = nullptr;
  CUstream other = nullptr;
  REQUIRE(cuStreamCreate(&stream, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  REQUIRE(cuStreamCreate(&other, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  constexpr size_t unit = size_t{4} << 20;
  CUdeviceptr first = 0;
  REQUIRE(cuMemAllocFromPoolAsync(&first, 2 * unit, pool, stream) == CUDA_SUCCESS);
  std::atomic_bool open{false};
  REQUIRE(cuLaunchHostFunc(stream, holdStream, &open) == CUDA_SUCCESS);

  REQUIRE(cuMemFreeAsync(first, stream) == CUDA_SUCCESS);
  CHECK(poolUsage(pool, CU_MEMPOOL_ATTR_USED_MEM_CURRENT) == 0);
  CHECK(cuMemFreeAsync(first, stream) == CUDA_ERROR_INVALID_VALUE);
  CUdeviceptr elsewhere = 0;
  REQUIRE(cuMemAllocFromPoolAsync(&elsewhere, unit, pool, other) == CUDA_SUCCESS);
  CHECK(poolUsage(pool, CU_MEMPOOL_ATTR_USED_MEM_CURRENT) == unit);
  CUdeviceptr again = 0;
  REQUIRE(cuMemAllocFromPoolAsync(&again, 2 * unit, pool, stream) == CUDA_SUCCESS);
  CHECK(again == first);
  CHECK(poolUsage(pool, CU_MEMPOOL_ATTR_USED_MEM_CURRENT) == 3 * unit);
  open = true;
  REQUIRE(cuCtxSynchronize() == CUDA_SUCCESS);
  CHECK(poolUsage(pool, CU_MEMPOOL_ATTR_USED_MEM_CURRENT) == 3 * unit);

  REQUIRE(cuMemFreeAsync(again, stream) == CUDA_SUCCESS);
  CHECK(cuMemFree_v2(again) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(cuMemFreeAsync(elsewhere, other) == CUDA_SUCCESS);
  REQUIRE(cuCtxSynchronize() == CUDA_SUCCESS);
  CHECK(poolUsage(pool, CU_MEMPOOL_ATTR_USED_MEM_CURRENT) == 0);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(other) == CUDA_SUCCESS);
  REQUIRE(cuMemPoolDestroy(pool) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("CUDA pools make room for a smaller block from memory freed on the same stream", "[cuda][memory-pool]") {
  const gemstone_test::Environment budget(gemstone::environment::DeviceMemoryBytes, SmallDeviceBytes);
  auto *const context = createContext();
  REQUIRE(cuDevicePrimaryCtxReset_v2(0) == CUDA_SUCCESS);
  auto *const pool = createDevicePool();
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, CU_STREAM_DEFAULT) == CUDA_SUCCESS);
  CUdeviceptr larger = 0;
  REQUIRE(cuMemAllocFromPoolAsync(&larger, size_t{160} << 20, pool, stream) == CUDA_SUCCESS);
  std::atomic_bool started{false};
  REQUIRE(cuLaunchHostFunc(stream, delayStream, &started) == CUDA_SUCCESS);
  REQUIRE(cuMemFreeAsync(larger, stream) == CUDA_SUCCESS);
  CUdeviceptr smaller = 0;
  REQUIRE(cuMemAllocFromPoolAsync(&smaller, size_t{120} << 20, pool, stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFreeAsync(smaller, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemPoolDestroy(pool) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("memory pool creation validates the allocation type", "[cuda][memory-pool]") {
  auto *const context = createContext();
  CUmemPoolProps props{};
  props.handleTypes = CU_MEM_HANDLE_TYPE_NONE;
  props.location.type = CU_MEM_LOCATION_TYPE_NONE;
  props.location.id = 0;
  CUmemoryPool pool = nullptr;

  props.allocType = CU_MEM_ALLOCATION_TYPE_MANAGED;
  REQUIRE(cuMemPoolCreate(&pool, &props) == CUDA_SUCCESS);
  CHECK(pool != nullptr);
  REQUIRE(cuMemPoolDestroy(pool) == CUDA_SUCCESS);
  pool = nullptr;

  props.location.type = CU_MEM_LOCATION_TYPE_DEVICE;
  props.location.id = 0;
  REQUIRE(cuMemPoolCreate(&pool, &props) == CUDA_SUCCESS);
  CHECK(pool != nullptr);
  REQUIRE(cuMemPoolDestroy(pool) == CUDA_SUCCESS);
  pool = nullptr;

  props.allocType = CU_MEM_ALLOCATION_TYPE_INVALID;
  props.location.type = CU_MEM_LOCATION_TYPE_NONE;
  CHECK(cuMemPoolCreate(&pool, &props) == CUDA_ERROR_INVALID_VALUE);
  CHECK(pool == nullptr);

  props.allocType = CU_MEM_ALLOCATION_TYPE_PINNED;
  props.location.type = CU_MEM_LOCATION_TYPE_DEVICE;
  REQUIRE(cuMemPoolCreate(&pool, &props) == CUDA_SUCCESS);
  CHECK(pool != nullptr);
  REQUIRE(cuMemPoolDestroy(pool) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("managed memory pool blocks are host accessible and prefetchable", "[cuda][memory-pool][managed]") {
  auto *const context = createContext();
  CUmemPoolProps props{};
  props.allocType = CU_MEM_ALLOCATION_TYPE_MANAGED;
  props.handleTypes = CU_MEM_HANDLE_TYPE_NONE;
  props.location.type = CU_MEM_LOCATION_TYPE_NONE;
  props.location.id = 0;
  CUmemoryPool pool = nullptr;
  REQUIRE(cuMemPoolCreate(&pool, &props) == CUDA_SUCCESS);
  REQUIRE(pool != nullptr);

  int value = -1;
  REQUIRE(cuMemPoolGetAttribute(pool, CU_MEMPOOL_ATTR_ALLOCATION_TYPE, &value) == CUDA_SUCCESS);
  CHECK(value == CU_MEM_ALLOCATION_TYPE_MANAGED);
  REQUIRE(cuMemPoolGetAttribute(pool, CU_MEMPOOL_ATTR_LOCATION_TYPE, &value) == CUDA_SUCCESS);
  CHECK(value == CU_MEM_LOCATION_TYPE_NONE);
  REQUIRE(cuMemPoolGetAttribute(pool, CU_MEMPOOL_ATTR_LOCATION_ID, &value) == CUDA_SUCCESS);
  CHECK(value == 0);

  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  constexpr size_t bytes = 4096;
  CUdeviceptr pointer = 0;
  REQUIRE(cuMemAllocFromPoolAsync(&pointer, bytes, pool, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  REQUIRE(pointer != 0);
  CHECK(poolUsage(pool, CU_MEMPOOL_ATTR_USED_MEM_CURRENT) >= bytes);

  const uint32_t written = 0x12345678;
  std::memcpy(reinterpret_cast<void *>(pointer), &written, sizeof(written)); // NOLINT(clang-analyzer-core.NonNullParamChecker)
  uint32_t readBack = 0;
  std::memcpy(&readBack, reinterpret_cast<const void *>(pointer), sizeof(readBack));
  CHECK(readBack == written);

  unsigned managed = 0;
  REQUIRE(cuPointerGetAttribute(&managed, CU_POINTER_ATTRIBUTE_IS_MANAGED, pointer) == CUDA_SUCCESS);
  CHECK(managed == 1);
  CUmemoryPool owner = nullptr;
  REQUIRE(cuPointerGetAttribute(&owner, CU_POINTER_ATTRIBUTE_MEMPOOL_HANDLE, pointer) == CUDA_SUCCESS);
  CHECK(owner == pool);

  CHECK(cuMemPrefetchAsync(pointer, bytes, 0, stream) == CUDA_SUCCESS);
  CHECK(cuMemPrefetchAsync(pointer, bytes, CU_DEVICE_CPU, stream) == CUDA_SUCCESS);
  const CUmemLocation deviceLocation{CU_MEM_LOCATION_TYPE_DEVICE, {0}};
  const CUmemLocation hostLocation{CU_MEM_LOCATION_TYPE_HOST, {0}};
  CHECK(cuMemPrefetchAsync_v2(pointer, bytes, deviceLocation, 0, stream) == CUDA_SUCCESS);
  CHECK(cuMemPrefetchAsync_v2(pointer, bytes, hostLocation, 0, stream) == CUDA_SUCCESS);

  CUmemAccessDesc access{};
  access.location = deviceLocation;
  access.flags = CU_MEM_ACCESS_FLAGS_PROT_READWRITE;
  CHECK(cuMemPoolSetAccess(pool, &access, 1) == CUDA_SUCCESS);
  CUmemAccess_flags flags = static_cast<CUmemAccess_flags>(42);
  CHECK(cuMemPoolGetAccess(&flags, pool, &access.location) == CUDA_SUCCESS);
  CHECK(flags == CU_MEM_ACCESS_FLAGS_PROT_READWRITE);

  REQUIRE(cuMemFreeAsync(pointer, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(poolUsage(pool, CU_MEMPOOL_ATTR_USED_MEM_CURRENT) == 0);
  REQUIRE(cuMemPoolTrimTo(pool, 0) == CUDA_SUCCESS);
  CHECK(poolUsage(pool, CU_MEMPOOL_ATTR_RESERVED_MEM_CURRENT) == 0);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemPoolDestroy(pool) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("graph capture allocates from a managed pool on another stream", "[cuda][memory-pool][managed][graph]") {
  auto *const context = createContext();
  CUmemPoolProps props{};
  props.allocType = CU_MEM_ALLOCATION_TYPE_MANAGED;
  props.handleTypes = CU_MEM_HANDLE_TYPE_NONE;
  props.location.type = CU_MEM_LOCATION_TYPE_NONE;
  props.location.id = 0;
  CUmemoryPool pool = nullptr;
  REQUIRE(cuMemPoolCreate(&pool, &props) == CUDA_SUCCESS);
  CUstream captured = nullptr;
  CUstream allocations = nullptr;
  REQUIRE(cuStreamCreate(&captured, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  REQUIRE(cuStreamCreate(&allocations, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  REQUIRE(cuStreamBeginCapture(captured, CU_STREAM_CAPTURE_MODE_THREAD_LOCAL) == CUDA_SUCCESS);

  CUstreamCaptureMode mode = CU_STREAM_CAPTURE_MODE_RELAXED;
  REQUIRE(cuThreadExchangeStreamCaptureMode(&mode) == CUDA_SUCCESS);
  constexpr size_t bytes = 4096;
  CUdeviceptr pointer = 0;
  REQUIRE(cuMemAllocFromPoolAsync(&pointer, bytes, pool, allocations) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(allocations) == CUDA_SUCCESS);
  const uint32_t written = 0xCAFEF00D;
  std::memcpy(reinterpret_cast<void *>(pointer), &written, sizeof(written));
  REQUIRE(cuThreadExchangeStreamCaptureMode(&mode) == CUDA_SUCCESS);

  REQUIRE(cuMemsetD8Async(pointer, 0x5A, bytes, captured) == CUDA_SUCCESS);
  CUgraph graph = nullptr;
  REQUIRE(cuStreamEndCapture(captured, &graph) == CUDA_SUCCESS);
  REQUIRE(graph != nullptr);
  CUgraphExec executable = nullptr;
  REQUIRE(cuGraphInstantiateWithFlags(&executable, graph, 0) == CUDA_SUCCESS);
  REQUIRE(cuGraphLaunch(executable, captured) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(captured) == CUDA_SUCCESS);
  uint8_t readBack = 0;
  std::memcpy(&readBack, reinterpret_cast<const void *>(pointer), sizeof(readBack));
  CHECK(readBack == 0x5A);

  REQUIRE(cuGraphExecDestroy(executable) == CUDA_SUCCESS);
  REQUIRE(cuGraphDestroy(graph) == CUDA_SUCCESS);
  REQUIRE(cuMemFreeAsync(pointer, allocations) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(allocations) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(allocations) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(captured) == CUDA_SUCCESS);
  REQUIRE(cuMemPoolTrimTo(pool, 0) == CUDA_SUCCESS);
  REQUIRE(cuMemPoolDestroy(pool) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("runtime memory pool calls forward to the driver's default pool", "[cuda][memory-pool]") {
  auto *const context = createContext();
  cudaMemPool_t runtimePool = nullptr;
  REQUIRE(cudaDeviceGetDefaultMemPool(&runtimePool, 0) == cudaSuccess);
  CUmemoryPool driverPool = nullptr;
  REQUIRE(cuDeviceGetDefaultMemPool(&driverPool, 0) == CUDA_SUCCESS);
  CHECK(reinterpret_cast<uintptr_t>(runtimePool) == reinterpret_cast<uintptr_t>(driverPool));

  uint64_t threshold = uint64_t{1} << 20;
  REQUIRE(cudaMemPoolSetAttribute(runtimePool, cudaMemPoolAttrReleaseThreshold, &threshold) == cudaSuccess);
  uint64_t readBack = 0;
  REQUIRE(cudaMemPoolGetAttribute(runtimePool, cudaMemPoolAttrReleaseThreshold, &readBack) == cudaSuccess);
  CHECK(readBack == threshold);
  REQUIRE(cuMemPoolGetAttribute(driverPool, CU_MEMPOOL_ATTR_RELEASE_THRESHOLD, &readBack) == CUDA_SUCCESS);
  CHECK(readBack == threshold);
  CHECK(cudaMemPoolSetAttribute(runtimePool, cudaMemPoolAttrReleaseThreshold, nullptr) == cudaErrorInvalidValue);
  CHECK(cudaMemPoolSetAttribute(nullptr, cudaMemPoolAttrReleaseThreshold, &threshold) == cudaErrorInvalidValue);
  CHECK(cudaMemPoolGetAttribute(nullptr, cudaMemPoolAttrReleaseThreshold, &readBack) == cudaErrorInvalidValue);
  CHECK(cudaMemPoolTrimTo(nullptr, 0) == cudaErrorInvalidValue);
  CHECK(cudaDeviceSetMemPool(0, nullptr) == cudaErrorInvalidValue);
  CHECK(cudaMemPoolGetAttribute(runtimePool, static_cast<cudaMemPoolAttr>(99), &readBack) == cudaErrorInvalidValue);
  CHECK(cudaMemPoolSetAttribute(runtimePool, static_cast<cudaMemPoolAttr>(99), &threshold) == cudaErrorInvalidValue);
  REQUIRE(cudaMemPoolTrimTo(runtimePool, 0) == cudaSuccess);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("async allocation honours the device's current memory pool", "[cuda][memory-pool]") {
  auto *const context = createContext();
  CUmemPoolProps props{};
  props.allocType = CU_MEM_ALLOCATION_TYPE_PINNED;
  props.handleTypes = CU_MEM_HANDLE_TYPE_NONE;
  props.location.type = CU_MEM_LOCATION_TYPE_DEVICE;
  props.location.id = 0;
  CUmemoryPool pool = nullptr;
  REQUIRE(cuMemPoolCreate(&pool, &props) == CUDA_SUCCESS);
  CUmemoryPool previous = nullptr;
  REQUIRE(cuDeviceGetMemPool(&previous, 0) == CUDA_SUCCESS);
  REQUIRE(cudaDeviceSetMemPool(0, pool) == cudaSuccess);
  cudaStream_t stream = nullptr;
  REQUIRE(cudaStreamCreate(&stream) == cudaSuccess);
  constexpr size_t bytes = 4096;
  void *pointer = nullptr;
  REQUIRE(cudaMallocAsync(&pointer, bytes, stream) == cudaSuccess);
  REQUIRE(cudaStreamSynchronize(stream) == cudaSuccess);
  uint64_t used = 0;
  REQUIRE(cudaMemPoolGetAttribute(pool, cudaMemPoolAttrUsedMemCurrent, &used) == cudaSuccess);
  CHECK(used >= bytes);
  REQUIRE(cudaMemPoolTrimTo(pool, 0) == cudaSuccess);
  uint64_t reserved = 0;
  REQUIRE(cudaMemPoolGetAttribute(pool, cudaMemPoolAttrReservedMemCurrent, &reserved) == cudaSuccess);
  CHECK(reserved >= bytes);
  REQUIRE(cudaFreeAsync(pointer, stream) == cudaSuccess);
  REQUIRE(cudaStreamSynchronize(stream) == cudaSuccess);
  REQUIRE(cudaMemPoolGetAttribute(pool, cudaMemPoolAttrUsedMemCurrent, &used) == cudaSuccess);
  CHECK(used == 0);
  REQUIRE(cudaMemPoolTrimTo(pool, 0) == cudaSuccess);
  REQUIRE(cudaMemPoolGetAttribute(pool, cudaMemPoolAttrReservedMemCurrent, &reserved) == cudaSuccess);
  CHECK(reserved == 0);
  REQUIRE(cudaDeviceSetMemPool(0, previous) == cudaSuccess);
  REQUIRE(cudaStreamDestroy(stream) == cudaSuccess);
  REQUIRE(cuMemPoolDestroy(pool) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("runtime async allocation comes from and returns to the default pool", "[cuda][memory-pool]") {
  auto *const context = createContext();
  cudaStream_t stream = nullptr;
  REQUIRE(cudaStreamCreateWithFlags(&stream, cudaStreamNonBlocking) == cudaSuccess);
  constexpr size_t bytes = size_t{64} * 1024;
  void *pointer = nullptr;
  REQUIRE(cudaMallocAsync(&pointer, bytes, stream) == cudaSuccess);
  CHECK(pointer != nullptr);
  REQUIRE(cudaMemsetAsync(pointer, 0x5A, bytes, stream) == cudaSuccess);
  REQUIRE(cudaStreamSynchronize(stream) == cudaSuccess);
  std::vector<uint8_t> readBack(bytes, 0);
  REQUIRE(cudaMemcpy(readBack.data(), pointer, bytes, cudaMemcpyDeviceToHost) == cudaSuccess);
  CHECK(std::all_of(readBack.begin(), readBack.end(), [](uint8_t byte) { return byte == 0x5A; }));
  REQUIRE(cudaFreeAsync(pointer, stream) == cudaSuccess);
  REQUIRE(cudaStreamSynchronize(stream) == cudaSuccess);
  REQUIRE(cudaStreamDestroy(stream) == cudaSuccess);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("graph memory trim succeeds on device 0 and rejects ordinals past the device count", "[cuda][memory-pool]") {
  auto *const context = createContext();
  int count = 0;
  REQUIRE(cuDeviceGetCount(&count) == CUDA_SUCCESS);
  CHECK(cuDeviceGraphMemTrim(0) == CUDA_SUCCESS);
  CHECK(cuDeviceGraphMemTrim(count) == CUDA_ERROR_INVALID_DEVICE);
  CHECK(cuDeviceGraphMemTrim(-1) == CUDA_ERROR_INVALID_DEVICE);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("host-visible allocations are zero filled when recycled", "[cuda][host]") {
  auto *const context = createContext();
  constexpr size_t byteCount = 1 << 18;
  enum class Kind { Pinned, HostAlloc, Managed };
  for (const auto kind : {Kind::Pinned, Kind::HostAlloc, Kind::Managed}) {
    for (int round = 0; round < 3; ++round) {
      void *memory = nullptr;
      CUdeviceptr managed = 0;
      switch (kind) {
        case Kind::Pinned: REQUIRE(cuMemAllocHost_v2(&memory, byteCount) == CUDA_SUCCESS); break;
        case Kind::HostAlloc: REQUIRE(cuMemHostAlloc(&memory, byteCount, CU_MEMHOSTALLOC_DEVICEMAP) == CUDA_SUCCESS); break;
        case Kind::Managed:
          REQUIRE(cuMemAllocManaged(&managed, byteCount, CU_MEM_ATTACH_GLOBAL) == CUDA_SUCCESS);
          memory = reinterpret_cast<void *>(managed);
          break;
      }
      const auto *bytes = static_cast<const uint8_t *>(memory);
      CHECK(std::all_of(bytes, bytes + byteCount, [](uint8_t byte) { return byte == 0; }));
      std::memset(memory, 0xA5, byteCount);
      if (kind == Kind::Managed) REQUIRE(cuMemFree_v2(managed) == CUDA_SUCCESS);
      else REQUIRE(cuMemFreeHost(memory) == CUDA_SUCCESS);
    }
  }
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("host-visible allocations sit above the 4 GiB generic window and outside the program break heap", "[cuda][host]") {
  auto *const context = createContext();
  constexpr uintptr_t genericLocalLimit = uintptr_t{1} << 32;
  enum class Kind { Pinned, HostAlloc, Managed };
  for (const auto kind : {Kind::Pinned, Kind::HostAlloc, Kind::Managed}) {
    for (const size_t byteCount : {size_t{1}, size_t{800}, size_t{4096}, size_t{5000}}) {
      void *memory = nullptr;
      CUdeviceptr managed = 0;
      switch (kind) {
        case Kind::Pinned: REQUIRE(cuMemAllocHost_v2(&memory, byteCount) == CUDA_SUCCESS); break;
        case Kind::HostAlloc: REQUIRE(cuMemHostAlloc(&memory, byteCount, CU_MEMHOSTALLOC_DEVICEMAP) == CUDA_SUCCESS); break;
        case Kind::Managed:
          REQUIRE(cuMemAllocManaged(&managed, byteCount, CU_MEM_ATTACH_GLOBAL) == CUDA_SUCCESS);
          memory = reinterpret_cast<void *>(managed);
          break;
      }
      const auto address = reinterpret_cast<uintptr_t>(memory);
      CHECK(address >= genericLocalLimit);
      CHECK_FALSE(inProgramBreakHeap(memory));
      if (kind == Kind::Managed) REQUIRE(cuMemFree_v2(managed) == CUDA_SUCCESS);
      else REQUIRE(cuMemFreeHost(memory) == CUDA_SUCCESS);
    }
  }
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("freeing a null host pointer succeeds", "[cuda][host]") {
  auto *const context = createContext();
  CHECK(cuMemFreeHost(nullptr) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("profiler start and stop succeed without an attached profiler", "[cuda][profiler]") {
  auto *const context = createContext();
  CHECK(cuProfilerStart() == CUDA_SUCCESS);
  CHECK(cuProfilerStop() == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("managed attach validates the attach flag and orders on the stream", "[cuda][stream][managed]") {
  auto *const context = createContext();
  constexpr size_t size = 64;
  CUdeviceptr managed = 0;
  REQUIRE(cuMemAllocManaged(&managed, size, CU_MEM_ATTACH_GLOBAL) == CUDA_SUCCESS);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);

  CHECK(cuStreamAttachMemAsync(stream, managed, size, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuStreamAttachMemAsync(stream, managed, size, CU_MEM_ATTACH_GLOBAL | CU_MEM_ATTACH_HOST) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuStreamAttachMemAsync(stream, managed, size, 8) == CUDA_ERROR_INVALID_VALUE);

  REQUIRE(cuMemsetD8Async(managed, 0x66, size, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamAttachMemAsync(stream, managed, size, CU_MEM_ATTACH_GLOBAL) == CUDA_SUCCESS);
  REQUIRE(cuStreamAttachMemAsync(stream, managed, size, CU_MEM_ATTACH_HOST) == CUDA_SUCCESS);
  REQUIRE(cuStreamAttachMemAsync(stream, managed, size, CU_MEM_ATTACH_SINGLE) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(readDevice(managed, size) == std::vector<uint8_t>(size, 0x66));

  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(managed) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("stream id is 7 for the null and legacy streams", "[cuda][stream]") {
  auto *const context = createContext();
  unsigned long long id = 0;
  CHECK(cuStreamGetId(nullptr, &id) == CUDA_SUCCESS);
  CHECK(id == 7);
  CHECK(cuStreamGetId(CU_STREAM_LEGACY, &id) == CUDA_SUCCESS);
  CHECK(id == 7);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("created and per-thread stream ids are distinct and stable", "[cuda][stream]") {
  auto *const context = createContext();
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  unsigned long long createdId = 0;
  unsigned long long repeatedId = 0;
  unsigned long long perThreadId = 0;
  REQUIRE(cuStreamGetId(stream, &createdId) == CUDA_SUCCESS);
  CHECK(createdId >= 13);
  REQUIRE(cuStreamGetId(stream, &repeatedId) == CUDA_SUCCESS);
  CHECK(repeatedId == createdId);
  REQUIRE(cuStreamGetId(CU_STREAM_PER_THREAD, &perThreadId) == CUDA_SUCCESS);
  CHECK(perThreadId >= 13);
  CHECK(perThreadId != createdId);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("SYNC_MEMOPS pointer attribute is accepted on device and managed pointers", "[cuda][memory]") {
  auto *const context = createContext();
  constexpr size_t size = 64;
  CUdeviceptr device = 0;
  CUdeviceptr managed = 0;
  REQUIRE(cuMemAlloc_v2(&device, size) == CUDA_SUCCESS);
  REQUIRE(cuMemAllocManaged(&managed, size, CU_MEM_ATTACH_GLOBAL) == CUDA_SUCCESS);
  int enabled = 1;
  CHECK(cuPointerSetAttribute(&enabled, CU_POINTER_ATTRIBUTE_SYNC_MEMOPS, device) == CUDA_SUCCESS);
  enabled = 0;
  CHECK(cuPointerSetAttribute(&enabled, CU_POINTER_ATTRIBUTE_SYNC_MEMOPS, managed) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(managed) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(device) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("cuMemPrefetchAsync v1 checks the device and then the memory kind", "[cuda][memory][managed]") {
  auto *const context = createContext();
  constexpr size_t size = 4096;
  CUdeviceptr managed = 0;
  CUdeviceptr device = 0;
  REQUIRE(cuMemAllocManaged(&managed, size, CU_MEM_ATTACH_GLOBAL) == CUDA_SUCCESS);
  REQUIRE(cuMemAlloc_v2(&device, size) == CUDA_SUCCESS);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  CHECK(cuMemPrefetchAsync(managed, size, 0, stream) == CUDA_SUCCESS);
  CHECK(cuMemPrefetchAsync(managed, size, CU_DEVICE_CPU, stream) == CUDA_SUCCESS);
  CHECK(cuMemPrefetchAsync(managed, size, 1, stream) == CUDA_ERROR_INVALID_DEVICE);
  CHECK(cuMemPrefetchAsync(managed, size, 99, stream) == CUDA_ERROR_INVALID_DEVICE);
  CHECK(cuMemPrefetchAsync(device, size, 0, stream) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemPrefetchAsync(device, size, 1, stream) == CUDA_ERROR_INVALID_DEVICE);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(device) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(managed) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("cuMemAdvise v1 checks the advice, the device for location advices and the memory kind", "[cuda][memory][managed]") {
  auto *const context = createContext();
  constexpr size_t size = 4096;
  CUdeviceptr managed = 0;
  CUdeviceptr device = 0;
  REQUIRE(cuMemAllocManaged(&managed, size, CU_MEM_ATTACH_GLOBAL) == CUDA_SUCCESS);
  REQUIRE(cuMemAlloc_v2(&device, size) == CUDA_SUCCESS);
  for (const auto advice : {CU_MEM_ADVISE_SET_READ_MOSTLY, CU_MEM_ADVISE_UNSET_READ_MOSTLY, CU_MEM_ADVISE_UNSET_PREFERRED_LOCATION}) {
    CHECK(cuMemAdvise(managed, size, advice, 0) == CUDA_SUCCESS);
    CHECK(cuMemAdvise(managed, size, advice, CU_DEVICE_CPU) == CUDA_SUCCESS);
    CHECK(cuMemAdvise(managed, size, advice, 1) == CUDA_SUCCESS);
    CHECK(cuMemAdvise(managed, size, advice, 99) == CUDA_SUCCESS);
  }
  for (const auto advice : {CU_MEM_ADVISE_SET_PREFERRED_LOCATION, CU_MEM_ADVISE_SET_ACCESSED_BY, CU_MEM_ADVISE_UNSET_ACCESSED_BY}) {
    CHECK(cuMemAdvise(managed, size, advice, 0) == CUDA_SUCCESS);
    CHECK(cuMemAdvise(managed, size, advice, CU_DEVICE_CPU) == CUDA_SUCCESS);
    CHECK(cuMemAdvise(managed, size, advice, 1) == CUDA_ERROR_INVALID_DEVICE);
    CHECK(cuMemAdvise(managed, size, advice, 99) == CUDA_ERROR_INVALID_DEVICE);
  }
  CHECK(cuMemAdvise(managed, size, static_cast<CUmem_advise>(0), 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemAdvise(managed, size, static_cast<CUmem_advise>(7), 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemAdvise(managed, size, static_cast<CUmem_advise>(99), 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemAdvise(device, size, CU_MEM_ADVISE_SET_READ_MOSTLY, 1) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemAdvise(device, size, CU_MEM_ADVISE_SET_PREFERRED_LOCATION, 1) == CUDA_ERROR_INVALID_DEVICE);
  CHECK(cuMemAdvise(device, size, CU_MEM_ADVISE_SET_ACCESSED_BY, 99) == CUDA_ERROR_INVALID_DEVICE);
  REQUIRE(cuMemFree_v2(device) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(managed) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("cuMemAdvise v2 maps the location and accepts the advice", "[cuda][memory][managed]") {
  auto *const context = createContext();
  constexpr size_t size = 4096;
  CUdeviceptr managed = 0;
  CUdeviceptr device = 0;
  void *host = nullptr;
  REQUIRE(cuMemAllocManaged(&managed, size, CU_MEM_ATTACH_GLOBAL) == CUDA_SUCCESS);
  REQUIRE(cuMemAlloc_v2(&device, size) == CUDA_SUCCESS);
  REQUIRE(cuMemHostAlloc(&host, size, 0) == CUDA_SUCCESS);
  const CUmemLocation first{CU_MEM_LOCATION_TYPE_DEVICE, {0}};
  const CUmemLocation absent{CU_MEM_LOCATION_TYPE_DEVICE, {99}};
  const CUmemLocation hostLocation{CU_MEM_LOCATION_TYPE_HOST, {0}};
  const CUmemLocation invalid{CU_MEM_LOCATION_TYPE_INVALID, {0}};
  for (const auto advice : {CU_MEM_ADVISE_SET_READ_MOSTLY, CU_MEM_ADVISE_UNSET_READ_MOSTLY, CU_MEM_ADVISE_UNSET_PREFERRED_LOCATION}) {
    CHECK(cuMemAdvise_v2(managed, size, advice, first) == CUDA_SUCCESS);
    CHECK(cuMemAdvise_v2(managed, size, advice, absent) == CUDA_SUCCESS);
    CHECK(cuMemAdvise_v2(managed, size, advice, hostLocation) == CUDA_SUCCESS);
    CHECK(cuMemAdvise_v2(device, size, advice, first) == CUDA_ERROR_INVALID_VALUE);
    CHECK(cuMemAdvise_v2(reinterpret_cast<CUdeviceptr>(host), size, advice, first) == CUDA_ERROR_INVALID_VALUE);
  }
  for (const auto advice : {CU_MEM_ADVISE_SET_PREFERRED_LOCATION, CU_MEM_ADVISE_SET_ACCESSED_BY, CU_MEM_ADVISE_UNSET_ACCESSED_BY}) {
    CHECK(cuMemAdvise_v2(managed, size, advice, first) == CUDA_SUCCESS);
    CHECK(cuMemAdvise_v2(managed, size, advice, absent) == CUDA_ERROR_INVALID_VALUE);
    CHECK(cuMemAdvise_v2(managed, size, advice, hostLocation) == CUDA_SUCCESS);
    CHECK(cuMemAdvise_v2(device, size, advice, first) == CUDA_ERROR_INVALID_VALUE);
  }
  const CUmemLocation numa{CU_MEM_LOCATION_TYPE_HOST_NUMA, {0}};
  CHECK(cuMemAdvise_v2(managed, size, CU_MEM_ADVISE_SET_READ_MOSTLY, numa) == CUDA_SUCCESS);
  CHECK(cuMemAdvise_v2(device, size, CU_MEM_ADVISE_SET_READ_MOSTLY, numa) == CUDA_SUCCESS);
  CHECK(cuMemAdvise_v2(managed, size, CU_MEM_ADVISE_SET_ACCESSED_BY, numa) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemAdvise_v2(managed, size, static_cast<CUmem_advise>(99), first) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemAdvise_v2(managed, size, CU_MEM_ADVISE_SET_READ_MOSTLY, invalid) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(cuMemFreeHost(host) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(device) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(managed) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("async copy into pageable memory completes before returning", "[cuda][stream]") {
  auto *const context = createContext();
  constexpr size_t bytes = 64;
  CUdeviceptr device = 0;
  REQUIRE(cuMemAlloc_v2(&device, bytes) == CUDA_SUCCESS);
  REQUIRE(cuMemsetD8_v2(device, 0x3C, bytes) == CUDA_SUCCESS);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);

  std::atomic<bool> delayed{false};
  REQUIRE(cuLaunchHostFunc(stream, delayStream, &delayed) == CUDA_SUCCESS);
  std::vector<uint8_t> pageable(bytes, 0);
  REQUIRE(cuMemcpyDtoHAsync_v2(pageable.data(), device, bytes, stream) == CUDA_SUCCESS);
  CHECK(delayed.load());
  CHECK(pageable == std::vector<uint8_t>(bytes, 0x3C));

  delayed.store(false);
  REQUIRE(cuLaunchHostFunc(stream, delayStream, &delayed) == CUDA_SUCCESS);
  void *pinned = nullptr;
  REQUIRE(cuMemAllocHost_v2(&pinned, bytes) == CUDA_SUCCESS);
  REQUIRE(cuMemcpyDtoHAsync_v2(pinned, device, bytes, stream) == CUDA_SUCCESS);
  CHECK_FALSE(delayed.load());
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(static_cast<const uint8_t *>(pinned)[bytes - 1] == 0x3C);

  REQUIRE(cuMemFreeHost(pinned) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(device) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("async copy from pageable memory is staged before returning", "[cuda][stream]") {
  auto *const context = createContext();
  constexpr size_t bytes = 64;
  CUdeviceptr device = 0;
  REQUIRE(cuMemAlloc_v2(&device, bytes) == CUDA_SUCCESS);
  REQUIRE(cuMemsetD8_v2(device, 0, bytes) == CUDA_SUCCESS);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);

  std::atomic<bool> delayed{false};
  REQUIRE(cuLaunchHostFunc(stream, delayStream, &delayed) == CUDA_SUCCESS);
  std::vector<uint8_t> pageable(bytes, 0x11);
  REQUIRE(cuMemcpyHtoDAsync_v2(device, pageable.data(), bytes, stream) == CUDA_SUCCESS);
  std::fill(pageable.begin(), pageable.end(), 0xFF);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(readDevice(device, bytes) == std::vector<uint8_t>(bytes, 0x11));

  REQUIRE(cuMemsetD8_v2(device, 0, bytes) == CUDA_SUCCESS);
  REQUIRE(cuLaunchHostFunc(stream, delayStream, &delayed) == CUDA_SUCCESS);
  REQUIRE(cuMemcpyAsync(device, reinterpret_cast<CUdeviceptr>(pageable.data()), bytes, stream) == CUDA_SUCCESS);
  std::fill(pageable.begin(), pageable.end(), 0x22);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(readDevice(device, bytes) == std::vector<uint8_t>(bytes, 0xFF));

  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(device) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

namespace {

constexpr size_t SliceRowBytes = 16;
constexpr size_t SliceRowPitch = 24;
constexpr size_t SliceRows = 4;
constexpr size_t SliceHeight = 5;
constexpr size_t SliceColumn = 2;
constexpr size_t VolumeDepth = 3;
constexpr size_t HostVolumeBytes = SliceRowPitch * SliceHeight * (VolumeDepth + 1);

enum class HostKind { Pageable, Allocated, Registered, Managed };

struct HostBytes {
  HostKind kind;
  std::vector<uint8_t> storage;
  uint8_t *data;

  explicit HostBytes(HostKind kind) : kind(kind), storage(HostVolumeBytes), data(storage.data()) {
    void *allocated = nullptr;
    CUdeviceptr managed = 0;
    switch (kind) {
      case HostKind::Pageable: break;
      case HostKind::Allocated:
        REQUIRE(cuMemAllocHost_v2(&allocated, HostVolumeBytes) == CUDA_SUCCESS);
        data = static_cast<uint8_t *>(allocated);
        break;
      case HostKind::Registered: REQUIRE(cuMemHostRegister_v2(data, HostVolumeBytes, 0) == CUDA_SUCCESS); break;
      case HostKind::Managed:
        REQUIRE(cuMemAllocManaged(&managed, HostVolumeBytes, CU_MEM_ATTACH_GLOBAL) == CUDA_SUCCESS);
        data = reinterpret_cast<uint8_t *>(managed);
        break;
    }
    for (size_t index = 0; index < HostVolumeBytes; ++index)
      data[index] = static_cast<uint8_t>(index % 251);
  }
  HostBytes(const HostBytes &) = delete;
  HostBytes &operator=(const HostBytes &) = delete;
  ~HostBytes() {
    if (kind == HostKind::Allocated) CHECK(cuMemFreeHost(data) == CUDA_SUCCESS);
    if (kind == HostKind::Registered) CHECK(cuMemHostUnregister(data) == CUDA_SUCCESS);
    if (kind == HostKind::Managed) CHECK(cuMemFree_v2(reinterpret_cast<CUdeviceptr>(data)) == CUDA_SUCCESS);
  }
};

std::vector<uint8_t> copiedRows(const uint8_t *host, size_t depth) {
  std::vector<uint8_t> rows;
  const size_t firstSlice = depth > 1 ? 1 : 0;
  for (size_t z = firstSlice; z < firstSlice + depth; ++z)
    for (size_t y = 1; y < 1 + SliceRows; ++y) {
      const uint8_t *row = host + (((z * SliceHeight) + y) * SliceRowPitch) + SliceColumn;
      rows.insert(rows.end(), row, row + SliceRowBytes);
    }
  return rows;
}

struct CopyTarget {
  CUdeviceptr device = 0;
  CUarray array = nullptr;
  size_t depth;

  CopyTarget(size_t depth, bool toArray) : depth(depth) {
    if (!toArray) {
      REQUIRE(cuMemAlloc_v2(&device, SliceRowBytes * SliceRows * depth) == CUDA_SUCCESS);
      return;
    }
    CUDA_ARRAY3D_DESCRIPTOR descriptor{};
    descriptor.Width = SliceRowBytes;
    descriptor.Height = SliceRows;
    descriptor.Depth = depth > 1 ? depth : 0;
    descriptor.Format = CU_AD_FORMAT_UNSIGNED_INT8;
    descriptor.NumChannels = 1;
    REQUIRE(cuArray3DCreate_v2(&array, &descriptor) == CUDA_SUCCESS);
  }
  CopyTarget(const CopyTarget &) = delete;
  CopyTarget &operator=(const CopyTarget &) = delete;
  ~CopyTarget() {
    if (array) CHECK(cuArrayDestroy(array) == CUDA_SUCCESS);
    else CHECK(cuMemFree_v2(device) == CUDA_SUCCESS);
  }

  CUresult copyFrom(const uint8_t *host, CUmemorytype hostType, CUstream stream) const {
    CUDA_MEMCPY3D copy{};
    copy.srcMemoryType = hostType;
    copy.srcHost = host;
    copy.srcDevice = reinterpret_cast<CUdeviceptr>(host);
    copy.srcXInBytes = SliceColumn;
    copy.srcY = 1;
    copy.srcZ = depth > 1 ? 1 : 0;
    copy.srcPitch = SliceRowPitch;
    copy.srcHeight = SliceHeight;
    copy.dstMemoryType = array ? CU_MEMORYTYPE_ARRAY : CU_MEMORYTYPE_DEVICE;
    copy.dstDevice = device;
    copy.dstArray = array;
    copy.dstPitch = SliceRowBytes;
    copy.dstHeight = SliceRows;
    copy.WidthInBytes = SliceRowBytes;
    copy.Height = SliceRows;
    copy.Depth = depth;
    if (depth > 1) return cuMemcpy3DAsync_v2(&copy, stream);
    CUDA_MEMCPY2D flat{};
    flat.srcMemoryType = copy.srcMemoryType;
    flat.srcHost = copy.srcHost;
    flat.srcDevice = copy.srcDevice;
    flat.srcXInBytes = copy.srcXInBytes;
    flat.srcY = copy.srcY;
    flat.srcPitch = copy.srcPitch;
    flat.dstMemoryType = copy.dstMemoryType;
    flat.dstDevice = copy.dstDevice;
    flat.dstArray = copy.dstArray;
    flat.dstPitch = copy.dstPitch;
    flat.WidthInBytes = copy.WidthInBytes;
    flat.Height = copy.Height;
    return cuMemcpy2DAsync_v2(&flat, stream);
  }

  [[nodiscard]] std::vector<uint8_t> bytes() const {
    std::vector<uint8_t> result(SliceRowBytes * SliceRows * depth);
    if (!array) return readDevice(device, result.size());
    CUDA_MEMCPY3D copy{};
    copy.srcMemoryType = CU_MEMORYTYPE_ARRAY;
    copy.srcArray = array;
    copy.dstMemoryType = CU_MEMORYTYPE_HOST;
    copy.dstHost = result.data();
    copy.dstPitch = SliceRowBytes;
    copy.dstHeight = SliceRows;
    copy.WidthInBytes = SliceRowBytes;
    copy.Height = SliceRows;
    copy.Depth = depth;
    REQUIRE(cuMemcpy3D_v2(&copy) == CUDA_SUCCESS);
    return result;
  }
};

struct HeldStream {
  CUstream stream = nullptr;
  std::atomic_bool open{false};

  HeldStream() {
    REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
    REQUIRE(cuLaunchHostFunc(stream, holdStream, &open) == CUDA_SUCCESS);
  }
  HeldStream(const HeldStream &) = delete;
  HeldStream &operator=(const HeldStream &) = delete;
  ~HeldStream() {
    open = true;
    CHECK(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  }

  void release() {
    open = true;
    REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  }
};

} // namespace

TEST_CASE("2D and 3D async copies consume pageable memory before returning, as on an RTX 4060 Ti", "[cuda][stream]") {
  auto *const context = createContext();
  for (const bool unified : {false, true})
    for (const size_t depth : {size_t{1}, VolumeDepth})
      for (const bool toArray : {false, true}) {
        CAPTURE(unified, depth, toArray);
        const HostBytes source(HostKind::Pageable);
        const auto expected = copiedRows(source.data, depth);
        const CopyTarget target(depth, toArray);
        HeldStream held;
        REQUIRE(target.copyFrom(source.data, unified ? CU_MEMORYTYPE_UNIFIED : CU_MEMORYTYPE_HOST, held.stream) == CUDA_SUCCESS);
        CHECK(cuStreamQuery(held.stream) == CUDA_ERROR_NOT_READY);
        std::fill_n(source.data, HostVolumeBytes, uint8_t{0xFF});
        held.release();
        CHECK(target.bytes() == expected);
      }
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("async copies read page-locked memory when the stream reaches them, as on an RTX 4060 Ti", "[cuda][stream]") {
  auto *const context = createContext();
  for (const auto kind : {HostKind::Allocated, HostKind::Registered})
    for (const size_t depth : {size_t{1}, VolumeDepth})
      for (const bool toArray : {false, true}) {
        CAPTURE(static_cast<int>(kind), depth, toArray);
        const HostBytes source(kind);
        const CopyTarget target(depth, toArray);
        HeldStream held;
        REQUIRE(target.copyFrom(source.data, CU_MEMORYTYPE_HOST, held.stream) == CUDA_SUCCESS);
        CHECK(cuStreamQuery(held.stream) == CUDA_ERROR_NOT_READY);
        std::fill_n(source.data, HostVolumeBytes, uint8_t{0xFF});
        held.release();
        CHECK(target.bytes() == std::vector<uint8_t>(SliceRowBytes * SliceRows * depth, 0xFF));
      }
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("an explicit host copy from managed memory completes before returning, as on an RTX 4060 Ti", "[cuda][stream][managed]") {
  auto *const context = createContext();
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  {
    HostBytes source(HostKind::Managed);
    const std::vector<uint8_t> original(source.data, source.data + HostVolumeBytes);
    std::atomic<bool> delayed{false};
    const auto completed = [&](CUresult status) {
      REQUIRE(status == CUDA_SUCCESS);
      CHECK(delayed.load());
      std::fill_n(source.data, HostVolumeBytes, uint8_t{0xFF});
      REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
    };
    const auto block = [&] {
      std::copy(original.begin(), original.end(), source.data);
      delayed = false;
      REQUIRE(cuLaunchHostFunc(stream, delayStream, &delayed) == CUDA_SUCCESS);
    };

    for (const size_t depth : {size_t{1}, VolumeDepth})
      for (const bool toArray : {false, true}) {
        CAPTURE(depth, toArray);
        const CopyTarget target(depth, toArray);
        block();
        const auto expected = copiedRows(source.data, depth);
        completed(target.copyFrom(source.data, CU_MEMORYTYPE_HOST, stream));
        CHECK(target.bytes() == expected);
      }

    constexpr size_t bytes = 64;
    const std::vector<uint8_t> prefix(original.begin(), original.begin() + bytes);
    const CopyTarget linear(1, false);
    block();
    completed(cuMemcpyHtoDAsync_v2(linear.device, source.data, bytes, stream));
    CHECK(linear.bytes() == prefix);
    block();
    completed(static_cast<CUresult>(cudaMemcpyAsync(reinterpret_cast<void *>(linear.device), source.data, bytes, cudaMemcpyHostToDevice,
                                                    reinterpret_cast<cudaStream_t>(stream))));
    CHECK(linear.bytes() == prefix);
    CUarray array = nullptr;
    const CUDA_ARRAY_DESCRIPTOR descriptor{.Width = bytes, .Height = 0, .Format = CU_AD_FORMAT_UNSIGNED_INT8, .NumChannels = 1};
    REQUIRE(cuArrayCreate_v2(&array, &descriptor) == CUDA_SUCCESS);
    block();
    completed(cuMemcpyHtoAAsync_v2(array, 0, source.data, bytes, stream));
    std::vector<uint8_t> image(bytes);
    REQUIRE(cuMemcpyAtoH_v2(image.data(), array, 0, bytes) == CUDA_SUCCESS);
    CHECK(image == prefix);
    REQUIRE(cuArrayDestroy(array) == CUDA_SUCCESS);
  }

  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("unified copies from managed memory read it when the stream reaches them, as on an RTX 4060 Ti", "[cuda][stream][managed]") {
  auto *const context = createContext();
  constexpr size_t bytes = 64;
  const std::vector<uint8_t> overwritten(bytes, 0xFF);
  {
    HostBytes source(HostKind::Managed);
    CopyTarget target(1, false);
    const auto late = [&](auto copy) {
      std::fill_n(source.data, HostVolumeBytes, uint8_t{0x11});
      HeldStream held;
      REQUIRE(copy(held.stream) == CUDA_SUCCESS);
      CHECK(cuStreamQuery(held.stream) == CUDA_ERROR_NOT_READY);
      std::fill_n(source.data, HostVolumeBytes, uint8_t{0xFF});
      held.release();
      CHECK(target.bytes() == overwritten);
    };

    late([&](CUstream stream) { return cuMemcpyAsync(target.device, reinterpret_cast<CUdeviceptr>(source.data), bytes, stream); });
    late([&](CUstream stream) { return target.copyFrom(source.data, CU_MEMORYTYPE_DEVICE, stream); });
    late([&](CUstream stream) { return target.copyFrom(source.data, CU_MEMORYTYPE_UNIFIED, stream); });
    late([&](CUstream stream) {
      return static_cast<CUresult>(cudaMemcpy2DAsync(reinterpret_cast<void *>(target.device), SliceRowBytes, source.data, SliceRowPitch,
                                                     SliceRowBytes, SliceRows, cudaMemcpyDefault, reinterpret_cast<cudaStream_t>(stream)));
    });
  }
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("unified 2D and 3D copies take a device-field address from any host memory, as on an RTX 4060 Ti", "[cuda][unified]") {
  auto *const context = createContext();
  for (const HostKind kind : {HostKind::Pageable, HostKind::Allocated, HostKind::Registered, HostKind::Managed})
    for (const size_t depth : {size_t{1}, VolumeDepth})
      for (const bool toArray : {false, true}) {
        CAPTURE(static_cast<int>(kind), depth, toArray);
        const HostBytes source(kind);
        const CopyTarget target(depth, toArray);
        REQUIRE(target.copyFrom(source.data, CU_MEMORYTYPE_UNIFIED, nullptr) == CUDA_SUCCESS);
        REQUIRE(cuStreamSynchronize(nullptr) == CUDA_SUCCESS);
        CHECK(target.bytes() == copiedRows(source.data, depth));
      }
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("unified 2D and 3D copies with a zero device field fail, as on an RTX 4060 Ti", "[cuda][unified]") {
  auto *const context = createContext();
  const HostBytes source(HostKind::Pageable);
  for (const size_t depth : {size_t{1}, VolumeDepth}) {
    CAPTURE(depth);
    const CopyTarget target(depth, false);
    CUDA_MEMCPY3D copy{};
    copy.srcMemoryType = CU_MEMORYTYPE_UNIFIED;
    copy.srcHost = source.data;
    copy.srcPitch = SliceRowPitch;
    copy.srcHeight = SliceHeight;
    copy.dstMemoryType = CU_MEMORYTYPE_DEVICE;
    copy.dstDevice = target.device;
    copy.dstPitch = SliceRowBytes;
    copy.dstHeight = SliceRows;
    copy.WidthInBytes = SliceRowBytes;
    copy.Height = SliceRows;
    copy.Depth = depth;
    CHECK(cuMemcpy3D_v2(&copy) == CUDA_ERROR_INVALID_VALUE);
  }
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("2D and 3D copies from a null source address fail at call time, sync and async, as on an RTX 4060 Ti", "[cuda][stream]") {
  for (const CUmemorytype kind : {CU_MEMORYTYPE_DEVICE, CU_MEMORYTYPE_HOST, CU_MEMORYTYPE_UNIFIED})
    for (const bool asynchronous : {false, true})
      for (const bool volume : {false, true}) {
        CAPTURE(static_cast<int>(kind), asynchronous, volume);
        auto *const context = createContext();
        const HostBytes host(HostKind::Pageable);
        CUdeviceptr device = 0;
        REQUIRE(cuMemAlloc_v2(&device, SliceRowBytes * SliceRows) == CUDA_SUCCESS);
        const void *const unifiedHost = kind == CU_MEMORYTYPE_UNIFIED ? host.data : nullptr;
        CUresult status = CUDA_SUCCESS;
        if (volume) {
          CUDA_MEMCPY3D copy{};
          copy.srcMemoryType = kind;
          copy.srcHost = unifiedHost;
          copy.srcPitch = SliceRowPitch;
          copy.srcHeight = SliceHeight;
          copy.dstMemoryType = CU_MEMORYTYPE_DEVICE;
          copy.dstDevice = device;
          copy.dstPitch = SliceRowBytes;
          copy.dstHeight = SliceRows;
          copy.WidthInBytes = SliceRowBytes;
          copy.Height = SliceRows;
          copy.Depth = VolumeDepth;
          status = asynchronous ? cuMemcpy3DAsync_v2(&copy, nullptr) : cuMemcpy3D_v2(&copy);
        } else {
          CUDA_MEMCPY2D copy{};
          copy.srcMemoryType = kind;
          copy.srcHost = unifiedHost;
          copy.srcPitch = SliceRowPitch;
          copy.dstMemoryType = CU_MEMORYTYPE_DEVICE;
          copy.dstDevice = device;
          copy.dstPitch = SliceRowBytes;
          copy.WidthInBytes = SliceRowBytes;
          copy.Height = SliceRows;
          status = asynchronous ? cuMemcpy2DAsync_v2(&copy, nullptr) : cuMemcpy2D_v2(&copy);
        }
        CHECK(status == CUDA_ERROR_INVALID_VALUE);
        if (asynchronous) CHECK(cuStreamSynchronize(nullptr) == CUDA_SUCCESS);
        REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
      }
}

TEST_CASE("1D async copies with a null address fail at call time, as on an RTX 4060 Ti", "[cuda][stream]") {
  auto *const context = createContext();
  CUdeviceptr device = 0;
  CUdeviceptr other = 0;
  REQUIRE(cuMemAlloc_v2(&device, 16) == CUDA_SUCCESS);
  REQUIRE(cuMemAlloc_v2(&other, 16) == CUDA_SUCCESS);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, CU_STREAM_DEFAULT) == CUDA_SUCCESS);
  {
    const HostBytes pinned(HostKind::Allocated);
    CHECK(cuMemcpyHtoDAsync_v2(device, nullptr, 16, stream) == CUDA_ERROR_INVALID_VALUE);
    CHECK(cuMemcpyHtoDAsync_v2(0, pinned.data, 16, stream) == CUDA_ERROR_INVALID_VALUE);
    CHECK(cuMemcpyDtoHAsync_v2(nullptr, device, 16, stream) == CUDA_ERROR_INVALID_VALUE);
    CHECK(cuMemcpyDtoHAsync_v2(pinned.data, 0, 16, stream) == CUDA_ERROR_INVALID_VALUE);
    CHECK(cuMemcpyDtoDAsync_v2(0, other, 16, stream) == CUDA_ERROR_INVALID_VALUE);
    CHECK(cuMemcpyDtoDAsync_v2(device, 0, 16, stream) == CUDA_ERROR_INVALID_VALUE);
  }

  CHECK(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  CHECK(cuMemFree_v2(device) == CUDA_SUCCESS);
  CHECK(cuMemFree_v2(other) == CUDA_SUCCESS);
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("1D copies with a null address fail at call time, as on an RTX 4060 Ti", "[cuda][stream]") {
  auto *const context = createContext();
  CUdeviceptr device = 0;
  CUdeviceptr other = 0;
  REQUIRE(cuMemAlloc_v2(&device, 16) == CUDA_SUCCESS);
  REQUIRE(cuMemAlloc_v2(&other, 16) == CUDA_SUCCESS);
  {
    const HostBytes pinned(HostKind::Allocated);
    CHECK(cuMemcpyHtoD_v2(device, nullptr, 16) == CUDA_ERROR_INVALID_VALUE);
    CHECK(cuMemcpyHtoD_v2(0, pinned.data, 16) == CUDA_ERROR_INVALID_VALUE);
    CHECK(cuMemcpyDtoH_v2(nullptr, device, 16) == CUDA_ERROR_INVALID_VALUE);
    CHECK(cuMemcpyDtoH_v2(pinned.data, 0, 16) == CUDA_ERROR_INVALID_VALUE);
    CHECK(cuMemcpyDtoD_v2(0, other, 16) == CUDA_ERROR_INVALID_VALUE);
    CHECK(cuMemcpyDtoD_v2(device, 0, 16) == CUDA_ERROR_INVALID_VALUE);
  }

  CHECK(cuMemFree_v2(device) == CUDA_SUCCESS);
  CHECK(cuMemFree_v2(other) == CUDA_SUCCESS);
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("1D async zero byte copies succeed whatever the addresses, and valid copies complete, as on an RTX 4060 Ti", "[cuda][stream]") {
  auto *const context = createContext();
  CUdeviceptr device = 0;
  CUdeviceptr other = 0;
  REQUIRE(cuMemAlloc_v2(&device, 16) == CUDA_SUCCESS);
  REQUIRE(cuMemAlloc_v2(&other, 16) == CUDA_SUCCESS);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, CU_STREAM_DEFAULT) == CUDA_SUCCESS);
  {
    const HostBytes pinned(HostKind::Allocated);
    CHECK(cuMemcpyHtoDAsync_v2(device, nullptr, 0, stream) == CUDA_SUCCESS);
    CHECK(cuStreamSynchronize(stream) == CUDA_SUCCESS);
    CHECK(cuMemcpyHtoDAsync_v2(0, pinned.data, 0, stream) == CUDA_SUCCESS);
    CHECK(cuStreamSynchronize(stream) == CUDA_SUCCESS);
    CHECK(cuMemcpyHtoDAsync_v2(device, pinned.data, 0, stream) == CUDA_SUCCESS);
    CHECK(cuStreamSynchronize(stream) == CUDA_SUCCESS);
    CHECK(cuMemcpyHtoDAsync_v2(0, nullptr, 0, stream) == CUDA_SUCCESS);
    CHECK(cuStreamSynchronize(stream) == CUDA_SUCCESS);

    CHECK(cuMemcpyDtoHAsync_v2(pinned.data, 0, 0, stream) == CUDA_SUCCESS);
    CHECK(cuStreamSynchronize(stream) == CUDA_SUCCESS);
    CHECK(cuMemcpyDtoHAsync_v2(nullptr, device, 0, stream) == CUDA_SUCCESS);
    CHECK(cuStreamSynchronize(stream) == CUDA_SUCCESS);
    CHECK(cuMemcpyDtoHAsync_v2(pinned.data, device, 0, stream) == CUDA_SUCCESS);
    CHECK(cuStreamSynchronize(stream) == CUDA_SUCCESS);
    CHECK(cuMemcpyDtoHAsync_v2(nullptr, 0, 0, stream) == CUDA_SUCCESS);
    CHECK(cuStreamSynchronize(stream) == CUDA_SUCCESS);

    CHECK(cuMemcpyDtoDAsync_v2(device, 0, 0, stream) == CUDA_SUCCESS);
    CHECK(cuStreamSynchronize(stream) == CUDA_SUCCESS);
    CHECK(cuMemcpyDtoDAsync_v2(0, other, 0, stream) == CUDA_SUCCESS);
    CHECK(cuStreamSynchronize(stream) == CUDA_SUCCESS);
    CHECK(cuMemcpyDtoDAsync_v2(device, other, 0, stream) == CUDA_SUCCESS);
    CHECK(cuStreamSynchronize(stream) == CUDA_SUCCESS);
    CHECK(cuMemcpyDtoDAsync_v2(0, 0, 0, stream) == CUDA_SUCCESS);
    CHECK(cuStreamSynchronize(stream) == CUDA_SUCCESS);

    CHECK(cuMemcpyHtoDAsync_v2(device, pinned.data, 16, stream) == CUDA_SUCCESS);
    CHECK(cuStreamSynchronize(stream) == CUDA_SUCCESS);
    CHECK(cuMemcpyDtoHAsync_v2(pinned.data, device, 16, stream) == CUDA_SUCCESS);
    CHECK(cuStreamSynchronize(stream) == CUDA_SUCCESS);
    CHECK(cuMemcpyDtoDAsync_v2(device, other, 16, stream) == CUDA_SUCCESS);
    CHECK(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  }

  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(device) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(other) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("cuMemcpyAsync null addresses fail at call time for device pairs, as on an RTX 4060 Ti", "[cuda][stream]") {
  auto *const context = createContext();
  CUdeviceptr device = 0;
  CUdeviceptr other = 0;
  REQUIRE(cuMemAlloc_v2(&device, 64) == CUDA_SUCCESS);
  REQUIRE(cuMemAlloc_v2(&other, 64) == CUDA_SUCCESS);
  REQUIRE(cuMemsetD8_v2(other, 0x5A, 64) == CUDA_SUCCESS);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  CHECK(cuMemcpyAsync(device, other, 16, stream) == CUDA_SUCCESS);
  CHECK(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(readDevice(device, 16) == std::vector<uint8_t>(16, 0x5A));
  CHECK(cuMemcpyAsync(device, 0, 16, stream) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(cuMemcpyAsync(0, other, 16, stream) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(cuMemcpyAsync(0, 0, 16, stream) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(cuMemcpyAsync(device, other, 0, stream) == CUDA_SUCCESS);
  CHECK(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(cuMemcpyAsync(device, 0, 0, stream) == CUDA_SUCCESS);
  CHECK(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(cuMemcpyAsync(0, other, 0, stream) == CUDA_SUCCESS);
  CHECK(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(cuMemcpyAsync(0, 0, 0, stream) == CUDA_SUCCESS);
  CHECK(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  CHECK(cuMemFree_v2(device) == CUDA_SUCCESS);
  CHECK(cuMemFree_v2(other) == CUDA_SUCCESS);
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("cuMemcpyAsync null addresses fail at call time for host pairs, as on an RTX 4060 Ti", "[cuda][stream]") {
  auto *const context = createContext();
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  {
    HostBytes pinned(HostKind::Allocated);
    HostBytes pageable(HostKind::Pageable);
    for (HostBytes *host : {&pinned, &pageable}) {
      const auto source = reinterpret_cast<CUdeviceptr>(host->data);
      const auto destination = source + 64;
      host->data[0] = 0x6B;
      host->data[64] = 0;
      CHECK(cuMemcpyAsync(destination, source, 16, stream) == CUDA_SUCCESS);
      CHECK(cuStreamSynchronize(stream) == CUDA_SUCCESS);
      CHECK(host->data[64] == 0x6B);
      CHECK(cuMemcpyAsync(destination, 0, 16, stream) == CUDA_ERROR_INVALID_VALUE);
      CHECK(cuStreamSynchronize(stream) == CUDA_SUCCESS);
      CHECK(cuMemcpyAsync(0, source, 16, stream) == CUDA_ERROR_INVALID_VALUE);
      CHECK(cuStreamSynchronize(stream) == CUDA_SUCCESS);
      CHECK(cuMemcpyAsync(0, 0, 16, stream) == CUDA_ERROR_INVALID_VALUE);
      CHECK(cuStreamSynchronize(stream) == CUDA_SUCCESS);
      CHECK(cuMemcpyAsync(destination, source, 0, stream) == CUDA_SUCCESS);
      CHECK(cuStreamSynchronize(stream) == CUDA_SUCCESS);
      CHECK(cuMemcpyAsync(destination, 0, 0, stream) == CUDA_SUCCESS);
      CHECK(cuStreamSynchronize(stream) == CUDA_SUCCESS);
      CHECK(cuMemcpyAsync(0, source, 0, stream) == CUDA_SUCCESS);
      CHECK(cuStreamSynchronize(stream) == CUDA_SUCCESS);
      CHECK(cuMemcpyAsync(0, 0, 0, stream) == CUDA_SUCCESS);
      CHECK(cuStreamSynchronize(stream) == CUDA_SUCCESS);
    }
  }
  CHECK(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("runtime async copies with null addresses fail at call time for every kind, as on an RTX 4060 Ti", "[cuda][stream]") {
  auto *const context = createContext();
  CUdeviceptr device = 0;
  CUdeviceptr other = 0;
  REQUIRE(cuMemAlloc_v2(&device, 64) == CUDA_SUCCESS);
  REQUIRE(cuMemAlloc_v2(&other, 64) == CUDA_SUCCESS);
  REQUIRE(cuMemsetD8_v2(other, 0x5A, 64) == CUDA_SUCCESS);
  cudaStream_t stream = nullptr;
  REQUIRE(cudaStreamCreate(&stream) == cudaSuccess);
  {
    const HostBytes pinned(HostKind::Allocated);
    const auto check = [&](cudaMemcpyKind kind, void *destination, const void *source) {
      CAPTURE(static_cast<int>(kind));
      CHECK(cudaMemcpyAsync(destination, source, 16, kind, stream) == cudaSuccess);
      CHECK(cudaStreamSynchronize(stream) == cudaSuccess);
      CHECK(cudaMemcpyAsync(destination, nullptr, 16, kind, stream) == cudaErrorInvalidValue);
      CHECK(cudaStreamSynchronize(stream) == cudaSuccess);
      CHECK(cudaMemcpyAsync(nullptr, source, 16, kind, stream) == cudaErrorInvalidValue);
      CHECK(cudaStreamSynchronize(stream) == cudaSuccess);
      CHECK(cudaMemcpyAsync(destination, nullptr, 0, kind, stream) == cudaSuccess);
      CHECK(cudaStreamSynchronize(stream) == cudaSuccess);
      CHECK(cudaMemcpyAsync(nullptr, source, 0, kind, stream) == cudaSuccess);
      CHECK(cudaStreamSynchronize(stream) == cudaSuccess);
      CHECK(cudaMemcpyAsync(nullptr, nullptr, 0, kind, stream) == cudaSuccess);
      CHECK(cudaStreamSynchronize(stream) == cudaSuccess);
    };
    void *const devicePointer = reinterpret_cast<void *>(device);
    void *const otherPointer = reinterpret_cast<void *>(other);
    const void *const hostSource = pinned.data;
    void *const hostDestination = pinned.data + 64;
    check(cudaMemcpyHostToDevice, devicePointer, hostSource);
    check(cudaMemcpyDeviceToHost, hostDestination, devicePointer);
    check(cudaMemcpyDeviceToDevice, devicePointer, otherPointer);
    check(cudaMemcpyHostToHost, hostDestination, hostSource);
    check(cudaMemcpyDefault, devicePointer, hostSource);
    check(cudaMemcpyDefault, devicePointer, otherPointer);
    check(cudaMemcpyDefault, hostDestination, hostSource);
  }
  CHECK(cudaStreamDestroy(stream) == cudaSuccess);
  CHECK(cuMemFree_v2(device) == CUDA_SUCCESS);
  CHECK(cuMemFree_v2(other) == CUDA_SUCCESS);
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("2D and 3D copies into a null destination fail at call time, as on an RTX 4060 Ti", "[cuda][stream]") {
  for (const CUmemorytype kind : {CU_MEMORYTYPE_DEVICE, CU_MEMORYTYPE_HOST, CU_MEMORYTYPE_UNIFIED})
    for (const bool asynchronous : {false, true})
      for (const bool volume : {false, true}) {
        CAPTURE(static_cast<int>(kind), asynchronous, volume);
        auto *const context = createContext();
        const HostBytes host(HostKind::Pageable);
        CUdeviceptr device = 0;
        REQUIRE(cuMemAlloc_v2(&device, HostVolumeBytes) == CUDA_SUCCESS);
        CUresult status = CUDA_SUCCESS;
        if (volume) {
          CUDA_MEMCPY3D copy{};
          copy.srcMemoryType = kind;
          copy.srcHost = kind == CU_MEMORYTYPE_HOST ? host.data : nullptr;
          copy.srcDevice = kind == CU_MEMORYTYPE_HOST ? 0 : device;
          copy.srcPitch = SliceRowPitch;
          copy.srcHeight = SliceHeight;
          copy.dstMemoryType = kind;
          copy.dstHost = nullptr;
          copy.dstDevice = 0;
          copy.dstPitch = SliceRowBytes;
          copy.dstHeight = SliceRows;
          copy.WidthInBytes = SliceRowBytes;
          copy.Height = SliceRows;
          copy.Depth = VolumeDepth;
          status = asynchronous ? cuMemcpy3DAsync_v2(&copy, nullptr) : cuMemcpy3D_v2(&copy);
        } else {
          CUDA_MEMCPY2D copy{};
          copy.srcMemoryType = kind;
          copy.srcHost = kind == CU_MEMORYTYPE_HOST ? host.data : nullptr;
          copy.srcDevice = kind == CU_MEMORYTYPE_HOST ? 0 : device;
          copy.srcPitch = SliceRowPitch;
          copy.dstMemoryType = kind;
          copy.dstHost = nullptr;
          copy.dstDevice = 0;
          copy.dstPitch = SliceRowBytes;
          copy.WidthInBytes = SliceRowBytes;
          copy.Height = SliceRows;
          status = asynchronous ? cuMemcpy2DAsync_v2(&copy, nullptr) : cuMemcpy2D_v2(&copy);
        }
        CHECK(status == CUDA_ERROR_INVALID_VALUE);
        if (asynchronous) CHECK(cuStreamSynchronize(nullptr) == CUDA_SUCCESS);
        REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
      }
}

TEST_CASE("2D and 3D copies with an unknown memory type fail at call time, as on an RTX 4060 Ti", "[cuda][stream]") {
  for (const bool asynchronous : {false, true})
    for (const bool volume : {false, true})
      for (const bool source : {false, true})
        for (const unsigned raw : {0U, 5U}) {
          CAPTURE(asynchronous);
          CAPTURE(volume);
          CAPTURE(source);
          CAPTURE(raw);
          auto *const context = createContext();
          CUdeviceptr device = 0;
          REQUIRE(cuMemAlloc_v2(&device, SliceRowBytes * SliceRows * VolumeDepth) == CUDA_SUCCESS);
          CUresult status = CUDA_SUCCESS;
          if (volume) {
            CUDA_MEMCPY3D copy{};
            copy.srcMemoryType = CU_MEMORYTYPE_DEVICE;
            copy.srcDevice = device;
            copy.srcPitch = SliceRowBytes;
            copy.srcHeight = SliceRows;
            copy.dstMemoryType = CU_MEMORYTYPE_DEVICE;
            copy.dstDevice = device;
            copy.dstPitch = SliceRowBytes;
            copy.dstHeight = SliceRows;
            copy.WidthInBytes = SliceRowBytes;
            copy.Height = SliceRows;
            copy.Depth = VolumeDepth;
            if (source) copy.srcMemoryType = static_cast<CUmemorytype>(raw);
            else copy.dstMemoryType = static_cast<CUmemorytype>(raw);
            status = asynchronous ? cuMemcpy3DAsync_v2(&copy, nullptr) : cuMemcpy3D_v2(&copy);
          } else {
            CUDA_MEMCPY2D copy{};
            copy.srcMemoryType = CU_MEMORYTYPE_DEVICE;
            copy.srcDevice = device;
            copy.srcPitch = SliceRowBytes;
            copy.dstMemoryType = CU_MEMORYTYPE_DEVICE;
            copy.dstDevice = device;
            copy.dstPitch = SliceRowBytes;
            copy.WidthInBytes = SliceRowBytes;
            copy.Height = SliceRows;
            if (source) copy.srcMemoryType = static_cast<CUmemorytype>(raw);
            else copy.dstMemoryType = static_cast<CUmemorytype>(raw);
            status = asynchronous ? cuMemcpy2DAsync_v2(&copy, nullptr) : cuMemcpy2D_v2(&copy);
          }
          CHECK(status == CUDA_ERROR_INVALID_VALUE);
          if (asynchronous) CHECK(cuStreamSynchronize(nullptr) == CUDA_SUCCESS);
          REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
        }
}

TEST_CASE("2D and 3D copies with a zero extent succeed at call time, as on an RTX 4060 Ti", "[cuda][stream]") {
  auto *const context = createContext();
  CUdeviceptr device = 0;
  REQUIRE(cuMemAlloc_v2(&device, HostVolumeBytes) == CUDA_SUCCESS);
  constexpr auto unknownMemory = static_cast<CUmemorytype>(0);
  const auto flat = [device](const auto &edit) {
    CUDA_MEMCPY2D copy{};
    copy.srcMemoryType = CU_MEMORYTYPE_DEVICE;
    copy.srcDevice = device;
    copy.srcPitch = SliceRowPitch;
    copy.dstMemoryType = CU_MEMORYTYPE_DEVICE;
    copy.dstDevice = device;
    copy.dstPitch = SliceRowBytes;
    copy.WidthInBytes = SliceRowBytes;
    copy.Height = SliceRows;
    edit(copy);
    return cuMemcpy2DAsync_v2(&copy, nullptr);
  };
  const auto volume = [device](const auto &edit) {
    CUDA_MEMCPY3D copy{};
    copy.srcMemoryType = CU_MEMORYTYPE_DEVICE;
    copy.srcDevice = device;
    copy.srcPitch = SliceRowPitch;
    copy.srcHeight = SliceHeight;
    copy.dstMemoryType = CU_MEMORYTYPE_DEVICE;
    copy.dstDevice = device;
    copy.dstPitch = SliceRowBytes;
    copy.dstHeight = SliceRows;
    copy.WidthInBytes = SliceRowBytes;
    copy.Height = SliceRows;
    copy.Depth = VolumeDepth;
    edit(copy);
    return cuMemcpy3DAsync_v2(&copy, nullptr);
  };
  CHECK(flat([](CUDA_MEMCPY2D &copy) { copy.WidthInBytes = 0; }) == CUDA_SUCCESS);
  CHECK(flat([](CUDA_MEMCPY2D &copy) { copy.Height = 0; }) == CUDA_SUCCESS);
  CHECK(flat([](CUDA_MEMCPY2D &copy) {
          copy.WidthInBytes = 0;
          copy.dstDevice = 0;
        })
        == CUDA_SUCCESS);
  CHECK(flat([](CUDA_MEMCPY2D &copy) {
          copy.WidthInBytes = 0;
          copy.srcMemoryType = unknownMemory;
        })
        == CUDA_SUCCESS);
  CHECK(flat([](CUDA_MEMCPY2D &copy) {
          copy.WidthInBytes = 0;
          copy.dstMemoryType = unknownMemory;
        })
        == CUDA_SUCCESS);
  CHECK(volume([](CUDA_MEMCPY3D &copy) { copy.WidthInBytes = 0; }) == CUDA_SUCCESS);
  CHECK(volume([](CUDA_MEMCPY3D &copy) { copy.Height = 0; }) == CUDA_SUCCESS);
  CHECK(volume([](CUDA_MEMCPY3D &copy) { copy.Depth = 0; }) == CUDA_SUCCESS);
  CHECK(volume([](CUDA_MEMCPY3D &copy) {
          copy.WidthInBytes = 0;
          copy.dstDevice = 0;
        })
        == CUDA_SUCCESS);
  CHECK(volume([](CUDA_MEMCPY3D &copy) {
          copy.WidthInBytes = 0;
          copy.srcMemoryType = unknownMemory;
        })
        == CUDA_SUCCESS);
  CHECK(volume([](CUDA_MEMCPY3D &copy) {
          copy.WidthInBytes = 0;
          copy.dstMemoryType = unknownMemory;
        })
        == CUDA_SUCCESS);
  CHECK(volume([](CUDA_MEMCPY3D &copy) {
          copy.WidthInBytes = 0;
          copy.reserved0 = reinterpret_cast<void *>(uintptr_t{1});
        })
        == CUDA_SUCCESS);
  CHECK(volume([](CUDA_MEMCPY3D &copy) {
          copy.WidthInBytes = 0;
          copy.reserved1 = reinterpret_cast<void *>(uintptr_t{1});
        })
        == CUDA_SUCCESS);

  CHECK(cuStreamSynchronize(nullptr) == CUDA_SUCCESS);
  CHECK(cuMemFree_v2(device) == CUDA_SUCCESS);
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("3D copies accept nonzero reserved fields, as on an RTX 4060 Ti", "[cuda][stream]") {
  for (const bool asynchronous : {false, true})
    for (const bool first : {false, true}) {
      CAPTURE(asynchronous, first);
      auto *const context = createContext();
      const size_t bytes = SliceRowBytes * SliceRows * VolumeDepth;
      CUdeviceptr source = 0;
      CUdeviceptr destination = 0;
      REQUIRE(cuMemAlloc_v2(&source, bytes) == CUDA_SUCCESS);
      REQUIRE(cuMemAlloc_v2(&destination, bytes) == CUDA_SUCCESS);
      REQUIRE(cuMemsetD8_v2(source, 0x5A, bytes) == CUDA_SUCCESS);
      REQUIRE(cuMemsetD8_v2(destination, 0, bytes) == CUDA_SUCCESS);
      CUDA_MEMCPY3D copy{};
      copy.srcMemoryType = CU_MEMORYTYPE_DEVICE;
      copy.srcDevice = source;
      copy.srcPitch = SliceRowBytes;
      copy.srcHeight = SliceRows;
      copy.dstMemoryType = CU_MEMORYTYPE_DEVICE;
      copy.dstDevice = destination;
      copy.dstPitch = SliceRowBytes;
      copy.dstHeight = SliceRows;
      copy.WidthInBytes = SliceRowBytes;
      copy.Height = SliceRows;
      copy.Depth = VolumeDepth;
      if (first) copy.reserved0 = reinterpret_cast<void *>(uintptr_t{1});
      else copy.reserved1 = reinterpret_cast<void *>(uintptr_t{1});
      CHECK((asynchronous ? cuMemcpy3DAsync_v2(&copy, nullptr) : cuMemcpy3D_v2(&copy)) == CUDA_SUCCESS);
      if (asynchronous) CHECK(cuStreamSynchronize(nullptr) == CUDA_SUCCESS);
      CHECK(readDevice(destination, bytes) == std::vector<uint8_t>(bytes, 0x5A));
      REQUIRE(cuMemFree_v2(source) == CUDA_SUCCESS);
      REQUIRE(cuMemFree_v2(destination) == CUDA_SUCCESS);
      REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
    }
}

TEST_CASE("an explicit host copy into managed memory completes before returning, as on an RTX 4060 Ti", "[cuda][stream][managed]") {
  auto *const context = createContext();
  constexpr size_t bytes = 64;
  CUdeviceptr device = 0;
  REQUIRE(cuMemAlloc_v2(&device, bytes) == CUDA_SUCCESS);
  REQUIRE(cuMemsetD8_v2(device, 0x3C, bytes) == CUDA_SUCCESS);
  CUarray array = nullptr;
  const CUDA_ARRAY_DESCRIPTOR descriptor{.Width = bytes, .Height = 0, .Format = CU_AD_FORMAT_UNSIGNED_INT8, .NumChannels = 1};
  REQUIRE(cuArrayCreate_v2(&array, &descriptor) == CUDA_SUCCESS);
  REQUIRE(cuMemcpyHtoA_v2(array, 0, std::vector<uint8_t>(bytes, 0x3C).data(), bytes) == CUDA_SUCCESS);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  CUdeviceptr managed = 0;
  REQUIRE(cuMemAllocManaged(&managed, bytes, CU_MEM_ATTACH_GLOBAL) == CUDA_SUCCESS);
  auto *const host = reinterpret_cast<uint8_t *>(managed);

  CUDA_MEMCPY2D flat{};
  flat.srcMemoryType = CU_MEMORYTYPE_DEVICE;
  flat.srcDevice = device;
  flat.srcPitch = 16;
  flat.dstMemoryType = CU_MEMORYTYPE_HOST;
  flat.dstHost = host;
  flat.dstPitch = 16;
  flat.WidthInBytes = 16;
  flat.Height = 4;
  CUDA_MEMCPY3D volume{};
  volume.srcMemoryType = CU_MEMORYTYPE_DEVICE;
  volume.srcDevice = device;
  volume.srcPitch = 16;
  volume.srcHeight = 2;
  volume.dstMemoryType = CU_MEMORYTYPE_HOST;
  volume.dstHost = host;
  volume.dstPitch = 16;
  volume.dstHeight = 2;
  volume.WidthInBytes = 16;
  volume.Height = 2;
  volume.Depth = 2;

  std::atomic<bool> delayed{false};
  const auto completed = [&](auto copy) {
    std::fill_n(host, bytes, uint8_t{0});
    delayed = false;
    REQUIRE(cuLaunchHostFunc(stream, delayStream, &delayed) == CUDA_SUCCESS);
    REQUIRE(copy() == CUDA_SUCCESS);
    CHECK(delayed.load());
    CHECK(std::vector<uint8_t>(host, host + bytes) == std::vector<uint8_t>(bytes, 0x3C));
    REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  };
  completed([&] { return cuMemcpyDtoHAsync_v2(host, device, bytes, stream); });
  completed([&] { return cuMemcpy2DAsync_v2(&flat, stream); });
  completed([&] { return cuMemcpy3DAsync_v2(&volume, stream); });
  completed([&] { return cuMemcpyAtoHAsync_v2(host, array, 0, bytes, stream); });
  completed([&] {
    return static_cast<CUresult>(cudaMemcpyAsync(host, reinterpret_cast<const void *>(device), bytes, cudaMemcpyDeviceToHost,
                                                 reinterpret_cast<cudaStream_t>(stream)));
  });

  {
    HeldStream held;
    REQUIRE(cuMemcpyAsync(managed, device, bytes, held.stream) == CUDA_SUCCESS);
    CHECK(cuStreamQuery(held.stream) == CUDA_ERROR_NOT_READY);
    held.release();
  }

  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(managed) == CUDA_SUCCESS);
  REQUIRE(cuArrayDestroy(array) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(device) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("2D async copy into pageable memory completes before returning", "[cuda][stream]") {
  auto *const context = createContext();
  CUdeviceptr device = 0;
  REQUIRE(cuMemAlloc_v2(&device, 64) == CUDA_SUCCESS);
  REQUIRE(cuMemsetD8_v2(device, 0x3C, 64) == CUDA_SUCCESS);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);

  std::atomic<bool> delayed{false};
  REQUIRE(cuLaunchHostFunc(stream, delayStream, &delayed) == CUDA_SUCCESS);
  std::vector<uint8_t> pageable(64, 0);
  CUDA_MEMCPY2D copy{};
  copy.srcMemoryType = CU_MEMORYTYPE_DEVICE;
  copy.srcDevice = device;
  copy.srcPitch = 16;
  copy.dstMemoryType = CU_MEMORYTYPE_HOST;
  copy.dstHost = pageable.data();
  copy.dstPitch = 32;
  copy.WidthInBytes = 16;
  copy.Height = 2;
  REQUIRE(cuMemcpy2DAsync_v2(&copy, stream) == CUDA_SUCCESS);
  CHECK(delayed.load());
  std::vector<uint8_t> expected(64, 0);
  std::fill_n(expected.data(), 16, uint8_t{0x3C});
  std::fill_n(expected.data() + 32, 16, uint8_t{0x3C});
  CHECK(pageable == expected);

  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(device) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("3D async copy into pageable memory completes before returning", "[cuda][stream]") {
  auto *const context = createContext();
  CUdeviceptr device = 0;
  REQUIRE(cuMemAlloc_v2(&device, 16) == CUDA_SUCCESS);
  REQUIRE(cuMemsetD8_v2(device, 0x3C, 16) == CUDA_SUCCESS);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);

  std::atomic<bool> delayed{false};
  REQUIRE(cuLaunchHostFunc(stream, delayStream, &delayed) == CUDA_SUCCESS);
  std::vector<uint8_t> pageable(32, 0);
  CUDA_MEMCPY3D copy{};
  copy.srcMemoryType = CU_MEMORYTYPE_DEVICE;
  copy.srcDevice = device;
  copy.srcPitch = 4;
  copy.srcHeight = 2;
  copy.dstMemoryType = CU_MEMORYTYPE_HOST;
  copy.dstHost = pageable.data();
  copy.dstPitch = 8;
  copy.dstHeight = 2;
  copy.WidthInBytes = 4;
  copy.Height = 2;
  copy.Depth = 2;
  REQUIRE(cuMemcpy3DAsync_v2(&copy, stream) == CUDA_SUCCESS);
  CHECK(delayed.load());
  std::vector<uint8_t> expected(32, 0);
  for (const size_t offset : std::array<size_t, 4>{0, 8, 16, 24})
    std::fill_n(expected.data() + offset, 4, uint8_t{0x3C});
  CHECK(pageable == expected);

  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(device) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("host-to-host async copy completes before returning", "[cuda][stream]") {
  auto *const context = createContext();
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);

  std::atomic<bool> delayed{false};
  REQUIRE(cuLaunchHostFunc(stream, delayStream, &delayed) == CUDA_SUCCESS);
  const std::vector<uint8_t> source(64, 0x5A);
  std::vector<uint8_t> pageable(64, 0);
  REQUIRE(cudaMemcpyAsync(pageable.data(), source.data(), source.size(), cudaMemcpyHostToHost, stream) == cudaSuccess);
  CHECK(delayed.load());
  CHECK(pageable == source);

  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("device-to-device async copy returns before the stream completes", "[cuda][stream]") {
  auto *const context = createContext();
  CUdeviceptr source = 0;
  CUdeviceptr destination = 0;
  REQUIRE(cuMemAlloc_v2(&source, 64) == CUDA_SUCCESS);
  REQUIRE(cuMemAlloc_v2(&destination, 64) == CUDA_SUCCESS);
  REQUIRE(cuMemsetD8_v2(source, 0x3C, 64) == CUDA_SUCCESS);
  REQUIRE(cuMemsetD8_v2(destination, 0, 64) == CUDA_SUCCESS);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);

  std::atomic<bool> delayed{false};
  REQUIRE(cuLaunchHostFunc(stream, delayStream, &delayed) == CUDA_SUCCESS);
  REQUIRE(cuMemcpyAsync(destination, source, 64, stream) == CUDA_SUCCESS);
  CHECK(!delayed.load());

  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(readDevice(destination, 64) == std::vector<uint8_t>(64, 0x3C));

  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(source) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(destination) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("synchronous host-to-host copy succeeds", "[cuda][memory]") {
  auto *const context = createContext();
  const std::vector<uint8_t> source(64, 0x5A);
  std::vector<uint8_t> destination(64, 0);
  REQUIRE(cudaMemcpy(destination.data(), source.data(), source.size(), cudaMemcpyHostToHost) == cudaSuccess);
  CHECK(destination == source);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

namespace {

struct Observation {
  const std::atomic<bool> *produced;
  std::atomic<bool> seen{false};
};

void CUDA_CB observe(void *state) {
  auto *observation = static_cast<Observation *>(state);
  observation->seen.store(observation->produced->load());
}

struct Drain {
  Drain() = default;
  Drain(const Drain &) = delete;
  Drain &operator=(const Drain &) = delete;
  ~Drain() { cuCtxSynchronize(); }
};

} // namespace

TEST_CASE("context event captures the work submitted before it is recorded", "[cuda][context][event]") {
  auto *const context = createContext();
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  CUevent event = nullptr;
  REQUIRE(cuEventCreate(&event, 0) == CUDA_SUCCESS);

  std::atomic<bool> beforeOnStream{false};
  std::atomic<bool> beforeOnDefault{false};
  std::atomic<bool> afterOnStream{false};
  const Drain drain{};
  REQUIRE(cuLaunchHostFunc(stream, delayStream, &beforeOnStream) == CUDA_SUCCESS);
  REQUIRE(cuLaunchHostFunc(nullptr, delayStream, &beforeOnDefault) == CUDA_SUCCESS);
  REQUIRE(cuCtxRecordEvent(context, event) == CUDA_SUCCESS);
  REQUIRE(cuLaunchHostFunc(stream, delayStream, &afterOnStream) == CUDA_SUCCESS);

  CHECK(cuEventQuery(event) == CUDA_ERROR_NOT_READY);
  REQUIRE(cuEventSynchronize(event) == CUDA_SUCCESS);
  CHECK(beforeOnStream.load());
  CHECK(beforeOnDefault.load());
  CHECK_FALSE(afterOnStream.load());

  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(afterOnStream.load());
  REQUIRE(cuEventDestroy_v2(event) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("context event ignores work submitted to other contexts", "[cuda][context][event]") {
  auto *const first = createContext();
  CUevent event = nullptr;
  REQUIRE(cuEventCreate(&event, 0) == CUDA_SUCCESS);
  CUcontext second = nullptr;
  REQUIRE(cuCtxCreate_v2(&second, 0, 0) == CUDA_SUCCESS);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);

  std::atomic<bool> delayed{false};
  const Drain drain{};
  REQUIRE(cuLaunchHostFunc(stream, delayStream, &delayed) == CUDA_SUCCESS);
  REQUIRE(cuCtxRecordEvent(first, event) == CUDA_SUCCESS);
  CHECK(cuEventQuery(event) == CUDA_SUCCESS);
  CHECK_FALSE(delayed.load());

  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(delayed.load());
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuEventDestroy_v2(event) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(second) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(first) == CUDA_SUCCESS);
}

TEST_CASE("context event rejects events of other contexts and destroyed contexts", "[cuda][context][event]") {
  auto *const first = createContext();
  CUevent recorded = nullptr;
  REQUIRE(cuEventCreate(&recorded, 0) == CUDA_SUCCESS);
  CUcontext second = nullptr;
  REQUIRE(cuCtxCreate_v2(&second, 0, 0) == CUDA_SUCCESS);
  CHECK(cuCtxRecordEvent(second, recorded) == CUDA_ERROR_INVALID_HANDLE);

  REQUIRE(cuEventDestroy_v2(recorded) == CUDA_SUCCESS);
  CHECK(cuCtxRecordEvent(first, recorded) == CUDA_ERROR_INVALID_HANDLE);
  CHECK(cuCtxWaitEvent(first, recorded) == CUDA_ERROR_INVALID_HANDLE);

  CUevent event = nullptr;
  REQUIRE(cuEventCreate(&event, 0) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(first) == CUDA_SUCCESS);
  CHECK(cuCtxRecordEvent(first, event) == CUDA_ERROR_INVALID_CONTEXT);
  CHECK(cuCtxWaitEvent(first, event) == CUDA_ERROR_INVALID_CONTEXT);
  REQUIRE(cuEventDestroy_v2(event) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(second) == CUDA_SUCCESS);
}

TEST_CASE("context record is unsupported while a stream of the context captures", "[cuda][context][event]") {
  auto *const context = createContext();
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  CUevent event = nullptr;
  REQUIRE(cuEventCreate(&event, 0) == CUDA_SUCCESS);

  REQUIRE(cuStreamBeginCapture_v2(stream, CU_STREAM_CAPTURE_MODE_RELAXED) == CUDA_SUCCESS);
  CHECK(cuCtxRecordEvent(context, event) == CUDA_ERROR_STREAM_CAPTURE_UNSUPPORTED);
  CUgraph graph = nullptr;
  CHECK(cuStreamEndCapture(stream, &graph) == CUDA_ERROR_STREAM_CAPTURE_INVALIDATED);

  REQUIRE(cuEventDestroy_v2(event) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("context wait is unsupported while a stream of the context captures", "[cuda][context][event]") {
  auto *const context = createContext();
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  CUevent event = nullptr;
  REQUIRE(cuEventCreate(&event, 0) == CUDA_SUCCESS);

  REQUIRE(cuStreamBeginCapture_v2(stream, CU_STREAM_CAPTURE_MODE_RELAXED) == CUDA_SUCCESS);
  CHECK(cuCtxWaitEvent(context, event) == CUDA_ERROR_STREAM_CAPTURE_UNSUPPORTED);
  CUgraph graph = nullptr;
  CHECK(cuStreamEndCapture(stream, &graph) == CUDA_ERROR_STREAM_CAPTURE_INVALIDATED);

  REQUIRE(cuEventDestroy_v2(event) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("context wait is unsupported for an event captured by another context", "[cuda][context][event]") {
  auto *const capturing = createContext();
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  CUevent event = nullptr;
  REQUIRE(cuEventCreate(&event, 0) == CUDA_SUCCESS);

  REQUIRE(cuStreamBeginCapture_v2(stream, CU_STREAM_CAPTURE_MODE_RELAXED) == CUDA_SUCCESS);
  REQUIRE(cuEventRecord(event, stream) == CUDA_SUCCESS);
  CUcontext other = nullptr;
  REQUIRE(cuCtxCreate_v2(&other, 0, 0) == CUDA_SUCCESS);
  CHECK(cuCtxWaitEvent(other, event) == CUDA_ERROR_STREAM_CAPTURE_UNSUPPORTED);
  CUgraph graph = nullptr;
  CHECK(cuStreamEndCapture(stream, &graph) == CUDA_ERROR_STREAM_CAPTURE_INVALIDATED);

  REQUIRE(cuEventDestroy_v2(event) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(other) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(capturing) == CUDA_SUCCESS);
}

TEST_CASE("context wait orders existing and later streams after the recorded work", "[cuda][context][event]") {
  auto *const producer = createContext();
  CUstream produce = nullptr;
  REQUIRE(cuStreamCreate(&produce, 0) == CUDA_SUCCESS);
  std::atomic<bool> produced{false};
  Observation existingSeen{.produced = &produced};
  Observation laterSeen{.produced = &produced};
  const Drain drain{};
  REQUIRE(cuLaunchHostFunc(produce, delayStream, &produced) == CUDA_SUCCESS);
  CUevent event = nullptr;
  REQUIRE(cuEventCreate(&event, 0) == CUDA_SUCCESS);
  REQUIRE(cuCtxRecordEvent(producer, event) == CUDA_SUCCESS);

  auto *const consumer = createContext();
  CUstream existing = nullptr;
  REQUIRE(cuStreamCreate(&existing, 0) == CUDA_SUCCESS);
  REQUIRE(cuCtxWaitEvent(consumer, event) == CUDA_SUCCESS);
  CHECK_FALSE(produced.load());

  CUstream later = nullptr;
  REQUIRE(cuStreamCreate(&later, 0) == CUDA_SUCCESS);
  REQUIRE(cuLaunchHostFunc(existing, observe, &existingSeen) == CUDA_SUCCESS);
  REQUIRE(cuLaunchHostFunc(later, observe, &laterSeen) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(existing) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(later) == CUDA_SUCCESS);
  CHECK(existingSeen.seen.load());
  CHECK(laterSeen.seen.load());

  REQUIRE(cuStreamDestroy_v2(later) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(existing) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(consumer) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(produce) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(produce) == CUDA_SUCCESS);
  REQUIRE(cuEventDestroy_v2(event) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(producer) == CUDA_SUCCESS);
}

TEST_CASE("event elapsed time covers the work between the records", "[cuda][event]") {
  auto *const context = createContext();
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  CUevent start = nullptr;
  CUevent stop = nullptr;
  REQUIRE(cuEventCreate(&start, 0) == CUDA_SUCCESS);
  REQUIRE(cuEventCreate(&stop, 0) == CUDA_SUCCESS);

  std::atomic<bool> delayed{false};
  REQUIRE(cuEventRecord(start, stream) == CUDA_SUCCESS);
  REQUIRE(cuLaunchHostFunc(stream, delayStream, &delayed) == CUDA_SUCCESS);
  REQUIRE(cuEventRecord(stop, stream) == CUDA_SUCCESS);
  REQUIRE(cuEventSynchronize(stop) == CUDA_SUCCESS);

  float forward = -1;
  float backward = -1;
  float same = -1;
  REQUIRE(cuEventElapsedTime(&forward, start, stop) == CUDA_SUCCESS);
  REQUIRE(cuEventElapsedTime(&backward, stop, start) == CUDA_SUCCESS);
  REQUIRE(cuEventElapsedTime(&same, stop, stop) == CUDA_SUCCESS);
  CHECK(forward >= 140.0F);
  CHECK(forward < 5000.0F);
  CHECK(backward == -forward);
  CHECK(same == 0.0F);

  REQUIRE(cuEventDestroy_v2(start) == CUDA_SUCCESS);
  REQUIRE(cuEventDestroy_v2(stop) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("event elapsed time of back-to-back records is small and not negative", "[cuda][event]") {
  auto *const context = createContext();
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  CUevent start = nullptr;
  CUevent stop = nullptr;
  REQUIRE(cuEventCreate(&start, 0) == CUDA_SUCCESS);
  REQUIRE(cuEventCreate(&stop, 0) == CUDA_SUCCESS);
  REQUIRE(cuEventRecord(start, stream) == CUDA_SUCCESS);
  REQUIRE(cuEventRecord(stop, stream) == CUDA_SUCCESS);
  REQUIRE(cuEventSynchronize(stop) == CUDA_SUCCESS);
  float elapsed = -1;
  REQUIRE(cuEventElapsedTime(&elapsed, start, stop) == CUDA_SUCCESS);
  CHECK(elapsed >= 0.0F);
  CHECK(elapsed < 100.0F);
  REQUIRE(cuEventDestroy_v2(start) == CUDA_SUCCESS);
  REQUIRE(cuEventDestroy_v2(stop) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("event elapsed time rejects unrecorded, untimed and pending events", "[cuda][event]") {
  auto *const context = createContext();
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  CUevent timed = nullptr;
  CUevent other = nullptr;
  CUevent untimed = nullptr;
  REQUIRE(cuEventCreate(&timed, 0) == CUDA_SUCCESS);
  REQUIRE(cuEventCreate(&other, 0) == CUDA_SUCCESS);
  REQUIRE(cuEventCreate(&untimed, CU_EVENT_DISABLE_TIMING) == CUDA_SUCCESS);
  float elapsed = -1;

  CHECK(cuEventElapsedTime(&elapsed, timed, other) == CUDA_ERROR_INVALID_HANDLE);
  CHECK(cuEventElapsedTime(nullptr, timed, other) == CUDA_ERROR_INVALID_VALUE);

  std::atomic<bool> delayed{false};
  REQUIRE(cuEventRecord(timed, stream) == CUDA_SUCCESS);
  CHECK(cuEventElapsedTime(&elapsed, timed, other) == CUDA_ERROR_INVALID_HANDLE);
  REQUIRE(cuLaunchHostFunc(stream, delayStream, &delayed) == CUDA_SUCCESS);
  REQUIRE(cuEventRecord(other, stream) == CUDA_SUCCESS);
  CHECK(cuEventElapsedTime(&elapsed, timed, other) == CUDA_ERROR_NOT_READY);
  REQUIRE(cuEventRecord(untimed, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);

  CHECK(cuEventElapsedTime(&elapsed, timed, other) == CUDA_SUCCESS);
  CHECK(cuEventElapsedTime(&elapsed, timed, untimed) == CUDA_ERROR_INVALID_HANDLE);
  CHECK(cuEventElapsedTime(&elapsed, untimed, timed) == CUDA_ERROR_INVALID_HANDLE);
  CHECK(cuEventElapsedTime(&elapsed, untimed, untimed) == CUDA_ERROR_INVALID_HANDLE);

  delayed.store(false);
  REQUIRE(cuLaunchHostFunc(stream, delayStream, &delayed) == CUDA_SUCCESS);
  REQUIRE(cuEventRecord(other, stream) == CUDA_SUCCESS);
  CHECK(cuEventElapsedTime(&elapsed, timed, other) == CUDA_ERROR_NOT_READY);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(cuEventElapsedTime(&elapsed, timed, other) == CUDA_SUCCESS);

  REQUIRE(cuEventDestroy_v2(timed) == CUDA_SUCCESS);
  REQUIRE(cuEventDestroy_v2(other) == CUDA_SUCCESS);
  REQUIRE(cuEventDestroy_v2(untimed) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("event elapsed time of context events spans the recorded work", "[cuda][event][context]") {
  auto *const context = createContext();
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  CUevent start = nullptr;
  CUevent stop = nullptr;
  REQUIRE(cuEventCreate(&start, 0) == CUDA_SUCCESS);
  REQUIRE(cuEventCreate(&stop, 0) == CUDA_SUCCESS);
  std::atomic<bool> delayed{false};
  REQUIRE(cuCtxRecordEvent(context, start) == CUDA_SUCCESS);
  REQUIRE(cuLaunchHostFunc(stream, delayStream, &delayed) == CUDA_SUCCESS);
  REQUIRE(cuCtxRecordEvent(context, stop) == CUDA_SUCCESS);
  REQUIRE(cuEventSynchronize(stop) == CUDA_SUCCESS);
  float elapsed = -1;
  REQUIRE(cuEventElapsedTime(&elapsed, start, stop) == CUDA_SUCCESS);
  CHECK(elapsed >= 140.0F);
  REQUIRE(cuEventDestroy_v2(start) == CUDA_SUCCESS);
  REQUIRE(cuEventDestroy_v2(stop) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("a forked child of an initialised process cannot reach the execution service", "[cuda][fork]") {
#ifdef _WIN32
  SKIP("Windows has no fork, so a child cannot inherit the parent's address space");
#else
  auto *const context = createContext();
  CUdeviceptr parent = 0;
  REQUIRE(cuMemAlloc_v2(&parent, 16) == CUDA_SUCCESS);
  const auto child = fork();
  REQUIRE(child >= 0);
  if (child == 0) {
    CUdeviceptr inherited = 0;
    _exit(cuMemAlloc_v2(&inherited, 16) == CUDA_ERROR_NOT_INITIALIZED ? 0 : 1);
  }
  int status = 0;
  REQUIRE(waitpid(child, &status, 0) == child);
  CHECK((WIFEXITED(status) && WEXITSTATUS(status) == 0));
  CUdeviceptr next = 0;
  CHECK(cuMemAlloc_v2(&next, 16) == CUDA_SUCCESS);
  CHECK(cuMemFree_v2(next) == CUDA_SUCCESS);
  CHECK(cuMemFree_v2(parent) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
#endif
}

TEST_CASE("a device allocation owns the rest of its 256 byte granule", "[cuda][memory]") {
  auto *const context = createContext();
  CUdeviceptr pointer = 0;
  REQUIRE(cuMemAlloc_v2(&pointer, 40) == CUDA_SUCCESS);
  fixture.checkAllocationContainingAddress(reinterpret_cast<const void *>(pointer + 255));
  fixture.checkAllocationContainingAddress(reinterpret_cast<const void *>(pointer + 256), false);
  size_t size = 0;
  REQUIRE(cuMemGetAddressRange_v2(nullptr, &size, pointer) == CUDA_SUCCESS);
  CHECK(size == 40);
  REQUIRE(cuMemFree_v2(pointer) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("a zero byte copy succeeds whatever the device pointer", "[cuda][memory]") {
  auto *const context = createContext();
  uint8_t host = 0;
  CHECK(cuMemcpyDtoH_v2(&host, 0, 0) == CUDA_SUCCESS);
  CHECK(cuMemcpyHtoD_v2(0, &host, 0) == CUDA_SUCCESS);
  CHECK(cuMemcpyDtoD_v2(0, 0, 0) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("cuIpcGetMemHandle names an allocation's base and refuses anything else", "[cuda][ipc]") {
  auto *const context = createContext();
  CUdeviceptr pointer = 0;
  REQUIRE(cuMemAlloc_v2(&pointer, 64) == CUDA_SUCCESS);
  CUipcMemHandle first{};
  CUipcMemHandle second{};
  REQUIRE(cuIpcGetMemHandle(&first, pointer) == CUDA_SUCCESS);
  REQUIRE(cuIpcGetMemHandle(&second, pointer) == CUDA_SUCCESS);
  CHECK(std::memcmp(first.reserved, second.reserved, sizeof(first.reserved)) == 0);
  CHECK(cuIpcGetMemHandle(&first, pointer + 8) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuIpcGetMemHandle(nullptr, pointer) == CUDA_ERROR_INVALID_VALUE);
  CUdeviceptr managed = 0;
  REQUIRE(cuMemAllocManaged(&managed, 64, CU_MEM_ATTACH_GLOBAL) == CUDA_SUCCESS);
  CHECK(cuIpcGetMemHandle(&first, managed) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(cuMemFree_v2(managed) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(pointer) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("cuIpcOpenMemHandle_v2 maps the allocation at a new pointer and refuses bad flags or handles", "[cuda][ipc]") {
  auto *const context = createContext();
  CUdeviceptr pointer = 0;
  REQUIRE(cuMemAlloc_v2(&pointer, 64) == CUDA_SUCCESS);
  CUipcMemHandle handle{};
  REQUIRE(cuIpcGetMemHandle(&handle, pointer) == CUDA_SUCCESS);
  CUdeviceptr opened = 0;
  REQUIRE(cuIpcOpenMemHandle_v2(&opened, handle, CU_IPC_MEM_LAZY_ENABLE_PEER_ACCESS) == CUDA_SUCCESS);
  CHECK(opened != pointer);
  size_t size = 0;
  CHECK(cuMemGetAddressRange_v2(nullptr, &size, opened) == CUDA_SUCCESS);
  CHECK(size >= 64);
  CUdeviceptr refused = 0;
  CHECK(cuIpcOpenMemHandle_v2(&refused, handle, 0) == CUDA_ERROR_INVALID_VALUE);
  const CUipcMemHandle forged{};
  CHECK(cuIpcOpenMemHandle_v2(&refused, forged, CU_IPC_MEM_LAZY_ENABLE_PEER_ACCESS) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(cuIpcCloseMemHandle(opened) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(pointer) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("cuIpcCloseMemHandle unmaps an import once and leaves the owner's allocation alone", "[cuda][ipc]") {
  auto *const context = createContext();
  CUdeviceptr pointer = 0;
  REQUIRE(cuMemAlloc_v2(&pointer, 64) == CUDA_SUCCESS);
  CUipcMemHandle handle{};
  REQUIRE(cuIpcGetMemHandle(&handle, pointer) == CUDA_SUCCESS);
  CUdeviceptr opened = 0;
  REQUIRE(cuIpcOpenMemHandle_v2(&opened, handle, CU_IPC_MEM_LAZY_ENABLE_PEER_ACCESS) == CUDA_SUCCESS);
  CHECK(cuIpcCloseMemHandle(pointer) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuIpcCloseMemHandle(opened) == CUDA_SUCCESS);
  CHECK(cuIpcCloseMemHandle(opened) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemFree_v2(opened) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemFree_v2(pointer) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("destroying a busy stream returns before its work finishes", "[cuda][stream]") {
  auto *const context = createContext();
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  struct Gate {
    std::atomic_bool open{false};
    std::atomic_bool opened{false};
    std::atomic_bool finished{false};
  } gate;
  REQUIRE(cuLaunchHostFunc(
              stream,
              [](void *data) {
                auto &state = *static_cast<Gate *>(data);
                const auto deadline = std::chrono::steady_clock::now() + gemstone_test::scaled(std::chrono::seconds(5));
                while (!state.open && std::chrono::steady_clock::now() < deadline)
                  std::this_thread::sleep_for(std::chrono::milliseconds(1));
                state.opened = state.open.load();
                state.finished = true;
              },
              &gate)
          == CUDA_SUCCESS);
  CHECK(cuStreamDestroy(stream) == CUDA_SUCCESS);
  CHECK_FALSE(gate.finished);
  gate.open = true;
  CHECK(cuCtxSynchronize() == CUDA_SUCCESS);
  CHECK(gate.finished);
  CHECK(gate.opened);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("destroying a memory pool returns before its pending frees finish", "[cuda][memory-pool]") {
  auto *const context = createContext();
  CUmemPoolProps props{};
  props.allocType = CU_MEM_ALLOCATION_TYPE_PINNED;
  props.handleTypes = CU_MEM_HANDLE_TYPE_NONE;
  props.location.type = CU_MEM_LOCATION_TYPE_DEVICE;
  props.location.id = 0;
  CUmemoryPool pool = nullptr;
  REQUIRE(cuMemPoolCreate(&pool, &props) == CUDA_SUCCESS);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
  CUdeviceptr pointer = 0;
  REQUIRE(cuMemAllocFromPoolAsync(&pointer, 256, pool, stream) == CUDA_SUCCESS);
  struct Gate {
    std::atomic_bool open{false};
    std::atomic_bool finished{false};
  } gate;
  REQUIRE(cuLaunchHostFunc(
              stream,
              [](void *data) {
                auto &state = *static_cast<Gate *>(data);
                const auto deadline = std::chrono::steady_clock::now() + gemstone_test::scaled(std::chrono::seconds(5));
                while (!state.open && std::chrono::steady_clock::now() < deadline)
                  std::this_thread::sleep_for(std::chrono::milliseconds(1));
                state.finished = true;
              },
              &gate)
          == CUDA_SUCCESS);
  REQUIRE(cuMemFreeAsync(pointer, stream) == CUDA_SUCCESS);

  CHECK(cuMemPoolDestroy(pool) == CUDA_SUCCESS);
  CHECK_FALSE(gate.finished);
  uint64_t usage = 0;
  CHECK(cuMemPoolGetAttribute(pool, CU_MEMPOOL_ATTR_USED_MEM_CURRENT, &usage) == CUDA_ERROR_INVALID_HANDLE);
  gate.open = true;
  CHECK(cuCtxSynchronize() == CUDA_SUCCESS);
  CHECK(gate.finished);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("memory pool access reports read-write on the owning device and validates descriptors", "[cuda][memory-pool]") {
  auto *const context = createContext();
  CUmemPoolProps props{};
  props.allocType = CU_MEM_ALLOCATION_TYPE_PINNED;
  props.handleTypes = CU_MEM_HANDLE_TYPE_NONE;
  props.location.type = CU_MEM_LOCATION_TYPE_DEVICE;
  props.location.id = 0;
  CUmemoryPool pool = nullptr;
  REQUIRE(cuMemPoolCreate(&pool, &props) == CUDA_SUCCESS);
  CUmemLocation location{};
  location.type = CU_MEM_LOCATION_TYPE_DEVICE;
  location.id = 0;
  CUmemAccess_flags flags = static_cast<CUmemAccess_flags>(42);
  REQUIRE(cuMemPoolGetAccess(&flags, pool, &location) == CUDA_SUCCESS);
  CHECK(flags == CU_MEM_ACCESS_FLAGS_PROT_READWRITE);
  CHECK(cuMemPoolGetAccess(nullptr, pool, &location) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemPoolGetAccess(&flags, nullptr, &location) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemPoolGetAccess(&flags, pool, nullptr) == CUDA_ERROR_INVALID_VALUE);
  auto badLocation = location;
  badLocation.id = 42;
  CHECK(cuMemPoolGetAccess(&flags, pool, &badLocation) == CUDA_ERROR_INVALID_VALUE);
  auto badType = location;
  badType.type = static_cast<CUmemLocationType>(42);
  CHECK(cuMemPoolGetAccess(&flags, pool, &badType) == CUDA_ERROR_INVALID_VALUE);

  CUmemAccessDesc descriptor{};
  descriptor.location = location;
  descriptor.flags = CU_MEM_ACCESS_FLAGS_PROT_READ;
  CHECK(cuMemPoolSetAccess(pool, &descriptor, 1) == CUDA_ERROR_NOT_SUPPORTED);
  descriptor.flags = CU_MEM_ACCESS_FLAGS_PROT_NONE;
  CHECK(cuMemPoolSetAccess(pool, &descriptor, 1) == CUDA_ERROR_INVALID_DEVICE);
  descriptor.flags = CU_MEM_ACCESS_FLAGS_PROT_READWRITE;
  CHECK(cuMemPoolSetAccess(pool, &descriptor, 1) == CUDA_SUCCESS);
  CHECK(cuMemPoolSetAccess(pool, nullptr, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemPoolSetAccess(pool, nullptr, 1) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemPoolSetAccess(nullptr, &descriptor, 1) == CUDA_ERROR_INVALID_VALUE);
  descriptor.flags = static_cast<CUmemAccess_flags>(42);
  CHECK(cuMemPoolSetAccess(pool, &descriptor, 1) == CUDA_ERROR_INVALID_VALUE);
  descriptor.flags = CU_MEM_ACCESS_FLAGS_PROT_READWRITE;
  const CUmemAccessDesc two[] = {descriptor, descriptor};
  CHECK(cuMemPoolSetAccess(pool, two, 2) == CUDA_ERROR_NOT_SUPPORTED);

  CUmemoryPool defaultPool = nullptr;
  REQUIRE(cuDeviceGetDefaultMemPool(&defaultPool, 0) == CUDA_SUCCESS);
  REQUIRE(cuMemPoolGetAccess(&flags, defaultPool, &location) == CUDA_SUCCESS);
  CHECK(flags == CU_MEM_ACCESS_FLAGS_PROT_READWRITE);

  cudaMemPool_t runtimePool = nullptr;
  REQUIRE(cudaDeviceGetDefaultMemPool(&runtimePool, 0) == cudaSuccess);
  cudaMemAccessFlags runtimeFlags = static_cast<cudaMemAccessFlags>(42);
  cudaMemLocation runtimeLocation{};
  runtimeLocation.type = cudaMemLocationTypeDevice;
  runtimeLocation.id = 0;
  REQUIRE(cudaMemPoolGetAccess(&runtimeFlags, runtimePool, &runtimeLocation) == cudaSuccess);
  CHECK(runtimeFlags == cudaMemAccessFlagsProtReadWrite);
  cudaMemAccessDesc runtimeDescriptor{};
  runtimeDescriptor.location = runtimeLocation;
  runtimeDescriptor.flags = cudaMemAccessFlagsProtRead;
  CHECK(cudaMemPoolSetAccess(runtimePool, &runtimeDescriptor, 1) == cudaErrorNotSupported);
  CHECK(cudaMemPoolSetAccess(runtimePool, nullptr, 0) == cudaSuccess);
  CHECK(cudaMemPoolGetAccess(nullptr, runtimePool, &runtimeLocation) == cudaErrorInvalidValue);
  CHECK(cudaMemPoolGetAccess(&runtimeFlags, runtimePool, nullptr) == cudaErrorInvalidValue);

  REQUIRE(cuMemPoolDestroy(pool) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("stream attributes store the synchronisation policy and copy between streams", "[cuda][stream]") {
  auto *const context = createContext();
  CUstream stream = nullptr;
  CUstream second = nullptr;
  REQUIRE(cuStreamCreate(&stream, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  REQUIRE(cuStreamCreate(&second, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  CUstreamAttrValue value{};
  for (const auto policy : {CU_SYNC_POLICY_AUTO, CU_SYNC_POLICY_SPIN, CU_SYNC_POLICY_YIELD, CU_SYNC_POLICY_BLOCKING_SYNC}) {
    value.syncPolicy = policy;
    REQUIRE(cuStreamSetAttribute(stream, CU_STREAM_ATTRIBUTE_SYNCHRONIZATION_POLICY, &value) == CUDA_SUCCESS);
    CUstreamAttrValue read{};
    REQUIRE(cuStreamGetAttribute(stream, CU_STREAM_ATTRIBUTE_SYNCHRONIZATION_POLICY, &read) == CUDA_SUCCESS);
    CHECK(read.syncPolicy == policy);
  }
  value.syncPolicy = static_cast<CUsynchronizationPolicy>(99);
  CHECK(cuStreamSetAttribute(stream, CU_STREAM_ATTRIBUTE_SYNCHRONIZATION_POLICY, &value) == CUDA_ERROR_INVALID_VALUE);
  CUstreamAttrValue read{};
  REQUIRE(cuStreamGetAttribute(stream, CU_STREAM_ATTRIBUTE_SYNCHRONIZATION_POLICY, &read) == CUDA_SUCCESS);
  CHECK(read.syncPolicy == CU_SYNC_POLICY_BLOCKING_SYNC);
  CHECK(cuStreamGetAttribute(stream, static_cast<CUstreamAttrID>(99), &read) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuStreamSetAttribute(stream, static_cast<CUstreamAttrID>(99), &value) == CUDA_ERROR_INVALID_VALUE);

  value.syncPolicy = CU_SYNC_POLICY_YIELD;
  REQUIRE(cuStreamSetAttribute(stream, CU_STREAM_ATTRIBUTE_SYNCHRONIZATION_POLICY, &value) == CUDA_SUCCESS);
  REQUIRE(cuStreamCopyAttributes(second, stream) == CUDA_SUCCESS);
  CUstreamAttrValue copied{};
  REQUIRE(cuStreamGetAttribute(second, CU_STREAM_ATTRIBUTE_SYNCHRONIZATION_POLICY, &copied) == CUDA_SUCCESS);
  CHECK(copied.syncPolicy == CU_SYNC_POLICY_YIELD);
  CHECK(cuStreamCopyAttributes(second, nullptr) == CUDA_SUCCESS);
  CHECK(cuStreamCopyAttributes(nullptr, stream) == CUDA_SUCCESS);
  CHECK(cuStreamCopyAttributes(second, second) == CUDA_SUCCESS);

  CUstreamAttrValue window{};
  window.accessPolicyWindow.base_ptr = reinterpret_cast<void *>(0x1000);
  window.accessPolicyWindow.num_bytes = 4096;
  window.accessPolicyWindow.hitRatio = 0.5F;
  window.accessPolicyWindow.hitProp = CU_ACCESS_PROPERTY_PERSISTING;
  window.accessPolicyWindow.missProp = CU_ACCESS_PROPERTY_STREAMING;
  REQUIRE(cuStreamSetAttribute(stream, CU_STREAM_ATTRIBUTE_ACCESS_POLICY_WINDOW, &window) == CUDA_SUCCESS);
  CUstreamAttrValue windowRead{};
  REQUIRE(cuStreamGetAttribute(stream, CU_STREAM_ATTRIBUTE_ACCESS_POLICY_WINDOW, &windowRead) == CUDA_SUCCESS);
  CHECK(windowRead.accessPolicyWindow.base_ptr == window.accessPolicyWindow.base_ptr);
  CHECK(windowRead.accessPolicyWindow.num_bytes == 4096);
  CHECK(windowRead.accessPolicyWindow.hitRatio == 0.5F);
  CHECK(windowRead.accessPolicyWindow.hitProp == CU_ACCESS_PROPERTY_PERSISTING);
  CHECK(windowRead.accessPolicyWindow.missProp == CU_ACCESS_PROPERTY_STREAMING);
  window.accessPolicyWindow.hitRatio = 2.0F;
  CHECK(cuStreamSetAttribute(stream, CU_STREAM_ATTRIBUTE_ACCESS_POLICY_WINDOW, &window) == CUDA_ERROR_INVALID_VALUE);

  CUstreamAttrValue priority{};
  priority.priority = 5;
  REQUIRE(cuStreamSetAttribute(stream, CU_STREAM_ATTRIBUTE_PRIORITY, &priority) == CUDA_SUCCESS);
  CUstreamAttrValue priorityRead{};
  REQUIRE(cuStreamGetAttribute(stream, CU_STREAM_ATTRIBUTE_PRIORITY, &priorityRead) == CUDA_SUCCESS);
  CHECK(priorityRead.priority == 0);

  cudaStreamAttrValue runtimeValue{};
  runtimeValue.syncPolicy = cudaSyncPolicySpin;
  REQUIRE(cudaStreamSetAttribute(stream, cudaStreamAttributeSynchronizationPolicy, &runtimeValue) == cudaSuccess);
  cudaStreamAttrValue runtimeRead{};
  REQUIRE(cudaStreamGetAttribute(stream, cudaStreamAttributeSynchronizationPolicy, &runtimeRead) == cudaSuccess);
  CHECK(runtimeRead.syncPolicy == cudaSyncPolicySpin);
  cudaStream_t runtimeSecond = nullptr;
  REQUIRE(cudaStreamCreateWithFlags(&runtimeSecond, cudaStreamNonBlocking) == cudaSuccess);
  REQUIRE(cudaStreamCopyAttributes(runtimeSecond, stream) == cudaSuccess);
  cudaStreamAttrValue runtimeCopied{};
  REQUIRE(cudaStreamGetAttribute(runtimeSecond, cudaStreamAttributeSynchronizationPolicy, &runtimeCopied) == cudaSuccess);
  CHECK(runtimeCopied.syncPolicy == cudaSyncPolicySpin);
  REQUIRE(cudaStreamDestroy(runtimeSecond) == cudaSuccess);
  REQUIRE(cuStreamDestroy_v2(second) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("cuMemFreeAsync frees a mirrored allocation", "[cuda][stream]") {
  auto *const context = createContext();
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  CUdeviceptr managed = 0;
  REQUIRE(cuMemAllocManaged(&managed, 64, CU_MEM_ATTACH_GLOBAL) == CUDA_SUCCESS);
  const uint32_t written = 0x1234;
  std::memcpy(reinterpret_cast<void *>(managed), &written, sizeof(written));
  REQUIRE(cuMemFreeAsync(managed, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CUdeviceptr base = 0;
  size_t size = 0;
  CHECK(cuMemGetAddressRange_v2(&base, &size, managed) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("memory pool blocks outlive the context they were allocated in", "[cuda][memory-pool]") {
  auto *const context = createContext();
  constexpr size_t bytes = 4096;
  for (int kind = 0; kind < 3; ++kind) {
    CAPTURE(kind);
    CUmemoryPool pool = nullptr;
    if (kind < 2) {
      CUmemPoolProps props{};
      props.allocType = kind == 0 ? CU_MEM_ALLOCATION_TYPE_MANAGED : CU_MEM_ALLOCATION_TYPE_PINNED;
      props.handleTypes = CU_MEM_HANDLE_TYPE_NONE;
      props.location.type = kind == 0 ? CU_MEM_LOCATION_TYPE_NONE : CU_MEM_LOCATION_TYPE_DEVICE;
      props.location.id = 0;
      REQUIRE(cuMemPoolCreate(&pool, &props) == CUDA_SUCCESS);
    } else {
      REQUIRE(cuDeviceGetDefaultMemPool(&pool, 0) == CUDA_SUCCESS);
    }
    uint64_t threshold = UINT64_MAX;
    REQUIRE(cuMemPoolSetAttribute(pool, CU_MEMPOOL_ATTR_RELEASE_THRESHOLD, &threshold) == CUDA_SUCCESS);
    const auto usedBefore = poolUsage(pool, CU_MEMPOOL_ATTR_USED_MEM_CURRENT);

    auto *const idleOwner = createContext();
    CUdeviceptr idle = 0;
    REQUIRE(cuMemAllocFromPoolAsync(&idle, bytes, pool, nullptr) == CUDA_SUCCESS);
    REQUIRE(cuMemFreeAsync(idle, nullptr) == CUDA_SUCCESS);
    REQUIRE(cuCtxDestroy_v2(idleOwner) == CUDA_SUCCESS);
    REQUIRE(cuCtxSetCurrent(context) == CUDA_SUCCESS);
    REQUIRE(cuMemPoolTrimTo(pool, 0) == CUDA_SUCCESS);
    CUdeviceptr again = 0;
    REQUIRE(cuMemAllocFromPoolAsync(&again, bytes, pool, nullptr) == CUDA_SUCCESS);
    CHECK(again == idle);
    REQUIRE(cuMemFreeAsync(again, nullptr) == CUDA_SUCCESS);
    REQUIRE(cuCtxSynchronize() == CUDA_SUCCESS);

    auto *const liveOwner = createContext();
    CUdeviceptr live = 0;
    REQUIRE(cuMemAllocFromPoolAsync(&live, bytes, pool, nullptr) == CUDA_SUCCESS);
    REQUIRE(cuCtxSynchronize() == CUDA_SUCCESS);
    const std::vector<uint8_t> image(bytes, 0x5A);
    REQUIRE(cuMemcpyHtoD_v2(live, image.data(), bytes) == CUDA_SUCCESS);
    REQUIRE(cuCtxDestroy_v2(liveOwner) == CUDA_SUCCESS);
    REQUIRE(cuCtxSetCurrent(context) == CUDA_SUCCESS);
    CHECK(readDevice(live, bytes) == image);
    CUcontext owner = liveOwner;
    CHECK(cuPointerGetAttribute(&owner, CU_POINTER_ATTRIBUTE_CONTEXT, live) == CUDA_SUCCESS);
    CHECK(owner == nullptr);
    CHECK(poolUsage(pool, CU_MEMPOOL_ATTR_USED_MEM_CURRENT) == usedBefore + bytes);
    REQUIRE(cuMemFreeAsync(live, nullptr) == CUDA_SUCCESS);
    REQUIRE(cuCtxSynchronize() == CUDA_SUCCESS);
    CHECK(poolUsage(pool, CU_MEMPOOL_ATTR_USED_MEM_CURRENT) == usedBefore);
    REQUIRE(cuMemPoolTrimTo(pool, 0) == CUDA_SUCCESS);
    if (kind < 2) REQUIRE(cuMemPoolDestroy(pool) == CUDA_SUCCESS);
  }
  CUcontext primary = nullptr;
  REQUIRE(cuDevicePrimaryCtxRetain(&primary, 0) == CUDA_SUCCESS);
  REQUIRE(cuCtxSetCurrent(primary) == CUDA_SUCCESS);
  CUdeviceptr kept = 0;
  REQUIRE(cuMemAllocAsync(&kept, bytes, nullptr) == CUDA_SUCCESS);
  REQUIRE(cuCtxSynchronize() == CUDA_SUCCESS);
  REQUIRE(cuDevicePrimaryCtxReset(0) == CUDA_SUCCESS);
  REQUIRE(cuCtxSetCurrent(context) == CUDA_SUCCESS);
  CHECK(cuMemFreeAsync(kept, nullptr) == CUDA_SUCCESS);
  CHECK(cuCtxSynchronize() == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("destroying a context releases the memory it owns", "[cuda][memory]") {
  while (cuDevicePrimaryCtxRelease_v2(0) == CUDA_SUCCESS) {
  }
  auto *const context = createContext();
  CUdeviceptr source = 0;
  REQUIRE(cuMemAlloc_v2(&source, 64) == CUDA_SUCCESS);
  CUipcMemHandle handle{};
  REQUIRE(cuIpcGetMemHandle(&handle, source) == CUDA_SUCCESS);
  void *landing = nullptr;
  REQUIRE(cuMemHostAlloc(&landing, 64, CU_MEMHOSTALLOC_PORTABLE) == CUDA_SUCCESS);
  static std::array<uint8_t, 4096> registered{};
  const auto allocations = fixture.allocationCount();
  size_t available = 0;
  size_t total = 0;
  REQUIRE(cuMemGetInfo_v2(&available, &total) == CUDA_SUCCESS);

  enum class Ending { Destroy, PrimaryReset, PrimaryRelease };
  for (const auto ending : {Ending::Destroy, Ending::PrimaryReset, Ending::PrimaryRelease}) {
    for (int round = 0; round < 3; ++round) {
      CAPTURE(static_cast<int>(ending), round);
      CUcontext owner = nullptr;
      if (ending == Ending::Destroy) {
        owner = createContext();
      } else {
        REQUIRE(cuDevicePrimaryCtxRetain(&owner, 0) == CUDA_SUCCESS);
        REQUIRE(cuCtxSetCurrent(owner) == CUDA_SUCCESS);
      }
      CUdeviceptr plain = 0;
      CUdeviceptr pitched = 0;
      CUdeviceptr managed = 0;
      CUdeviceptr opened = 0;
      size_t pitch = 0;
      void *host = nullptr;
      void *portable = nullptr;
      REQUIRE(cuMemAlloc_v2(&plain, 4096) == CUDA_SUCCESS);
      REQUIRE(cuMemAllocPitch_v2(&pitched, &pitch, 100, 4, 4) == CUDA_SUCCESS);
      REQUIRE(cuMemAllocManaged(&managed, 4096, CU_MEM_ATTACH_GLOBAL) == CUDA_SUCCESS);
      REQUIRE(cuMemAllocHost_v2(&host, 4096) == CUDA_SUCCESS);
      REQUIRE(cuMemHostAlloc(&portable, 4096, CU_MEMHOSTALLOC_PORTABLE) == CUDA_SUCCESS);
      REQUIRE(cuMemHostRegister_v2(registered.data(), registered.size(), 0) == CUDA_SUCCESS);
      REQUIRE(cuIpcOpenMemHandle_v2(&opened, handle, CU_IPC_MEM_LAZY_ENABLE_PEER_ACCESS) == CUDA_SUCCESS);
      CUDA_ARRAY_DESCRIPTOR flat{};
      flat.Width = 64;
      flat.Height = 64;
      flat.Format = CU_AD_FORMAT_UNSIGNED_INT8;
      flat.NumChannels = 1;
      CUarray array = nullptr;
      REQUIRE(cuArrayCreate_v2(&array, &flat) == CUDA_SUCCESS);
      CUDA_ARRAY3D_DESCRIPTOR chain{};
      chain.Width = 64;
      chain.Height = 64;
      chain.Format = CU_AD_FORMAT_UNSIGNED_INT8;
      chain.NumChannels = 1;
      CUmipmappedArray mipmapped = nullptr;
      REQUIRE(cuMipmappedArrayCreate(&mipmapped, &chain, 3) == CUDA_SUCCESS);

      std::atomic<bool> delayed{false};
      std::memset(landing, 0, 64);
      REQUIRE(cuLaunchHostFunc(nullptr, delayStream, &delayed) == CUDA_SUCCESS);
      REQUIRE(cuMemsetD8Async(plain, 0x5A, 64, nullptr) == CUDA_SUCCESS);
      REQUIRE(cuMemcpyDtoHAsync_v2(landing, plain, 64, nullptr) == CUDA_SUCCESS);

      if (ending == Ending::Destroy) REQUIRE(cuCtxDestroy_v2(owner) == CUDA_SUCCESS);
      if (ending == Ending::PrimaryReset) {
        REQUIRE(cuDevicePrimaryCtxReset_v2(0) == CUDA_SUCCESS);
        REQUIRE(cuDevicePrimaryCtxRelease_v2(0) == CUDA_SUCCESS);
      }
      if (ending == Ending::PrimaryRelease) REQUIRE(cuDevicePrimaryCtxRelease_v2(0) == CUDA_SUCCESS);
      REQUIRE(cuCtxSetCurrent(context) == CUDA_SUCCESS);

      CHECK(delayed.load());
      CHECK(static_cast<const uint8_t *>(landing)[63] == 0x5A);
      CHECK(fixture.allocationCount() == allocations);
      size_t remaining = 0;
      CHECK(cuMemGetInfo_v2(&remaining, &total) == CUDA_SUCCESS);
      CHECK(remaining == available);
      CHECK(cuMemFree_v2(plain) == CUDA_ERROR_INVALID_VALUE);
      CHECK(cuMemFree_v2(pitched) == CUDA_ERROR_INVALID_VALUE);
      CHECK(cuMemFree_v2(managed) == CUDA_ERROR_INVALID_VALUE);
      CHECK(cuMemFreeHost(host) == CUDA_ERROR_INVALID_VALUE);
      CHECK(cuMemFreeHost(portable) == CUDA_ERROR_INVALID_VALUE);
      CHECK(cuIpcCloseMemHandle(opened) == CUDA_ERROR_INVALID_VALUE);
    }
  }
  REQUIRE(cuMemHostRegister_v2(registered.data(), registered.size(), 0) == CUDA_SUCCESS);
  REQUIRE(cuMemHostUnregister(registered.data()) == CUDA_SUCCESS);
  REQUIRE(cuMemFreeHost(landing) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(source) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("cuMemAdvise rejects memory pool blocks", "[cuda][memory][managed][memory-pool]") {
  auto *const context = createContext();
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  CUmemPoolProps managedProps{};
  managedProps.allocType = CU_MEM_ALLOCATION_TYPE_MANAGED;
  managedProps.handleTypes = CU_MEM_HANDLE_TYPE_NONE;
  managedProps.location.type = CU_MEM_LOCATION_TYPE_NONE;
  managedProps.location.id = 0;
  CUmemPoolProps pinnedProps{};
  pinnedProps.allocType = CU_MEM_ALLOCATION_TYPE_PINNED;
  pinnedProps.handleTypes = CU_MEM_HANDLE_TYPE_NONE;
  pinnedProps.location.type = CU_MEM_LOCATION_TYPE_DEVICE;
  pinnedProps.location.id = 0;
  CUmemoryPool managedPool = nullptr;
  CUmemoryPool pinnedPool = nullptr;
  REQUIRE(cuMemPoolCreate(&managedPool, &managedProps) == CUDA_SUCCESS);
  REQUIRE(cuMemPoolCreate(&pinnedPool, &pinnedProps) == CUDA_SUCCESS);
  constexpr size_t bytes = 4096;
  CUdeviceptr managedBlock = 0;
  CUdeviceptr pinnedBlock = 0;
  REQUIRE(cuMemAllocFromPoolAsync(&managedBlock, bytes, managedPool, stream) == CUDA_SUCCESS);
  REQUIRE(cuMemAllocFromPoolAsync(&pinnedBlock, bytes, pinnedPool, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CUdeviceptr managed = 0;
  REQUIRE(cuMemAllocManaged(&managed, bytes, CU_MEM_ATTACH_GLOBAL) == CUDA_SUCCESS);

  for (int raw = 1; raw <= 6; ++raw) {
    const auto advice = static_cast<CUmem_advise>(raw);
    for (const CUdevice target : {CUdevice{0}, CU_DEVICE_CPU}) {
      CHECK(cuMemAdvise(managedBlock, bytes, advice, target) == CUDA_ERROR_NOT_SUPPORTED);
      CHECK(cuMemAdvise(pinnedBlock, bytes, advice, target) == CUDA_ERROR_INVALID_VALUE);
      CHECK(cuMemAdvise(managed, bytes, advice, target) == CUDA_SUCCESS);
    }
  }

  REQUIRE(cuMemFreeAsync(managedBlock, stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFreeAsync(pinnedBlock, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(managed) == CUDA_SUCCESS);
  REQUIRE(cuMemPoolDestroy(managedPool) == CUDA_SUCCESS);
  REQUIRE(cuMemPoolDestroy(pinnedPool) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("cuMemFree_v2 frees a pool block outside the pool accounting", "[cuda][memory-pool]") {
  auto *const context = createContext();
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  constexpr size_t bytes = 4096;
  constexpr uint64_t reservedQuantum = uint64_t{32} * 1024 * 1024;
  for (int kind = 0; kind < 3; ++kind) {
    CUmemoryPool pool = nullptr;
    if (kind == 0) {
      CUmemPoolProps props{};
      props.allocType = CU_MEM_ALLOCATION_TYPE_MANAGED;
      props.handleTypes = CU_MEM_HANDLE_TYPE_NONE;
      props.location.type = CU_MEM_LOCATION_TYPE_NONE;
      props.location.id = 0;
      REQUIRE(cuMemPoolCreate(&pool, &props) == CUDA_SUCCESS);
    } else if (kind == 1) {
      CUmemPoolProps props{};
      props.allocType = CU_MEM_ALLOCATION_TYPE_PINNED;
      props.handleTypes = CU_MEM_HANDLE_TYPE_NONE;
      props.location.type = CU_MEM_LOCATION_TYPE_DEVICE;
      props.location.id = 0;
      REQUIRE(cuMemPoolCreate(&pool, &props) == CUDA_SUCCESS);
    } else {
      REQUIRE(cuDeviceGetDefaultMemPool(&pool, 0) == CUDA_SUCCESS);
    }
    REQUIRE(pool != nullptr);
    REQUIRE(cuMemPoolTrimTo(pool, 0) == CUDA_SUCCESS);
    CHECK(poolUsage(pool, CU_MEMPOOL_ATTR_USED_MEM_CURRENT) == 0);
    CHECK(poolUsage(pool, CU_MEMPOOL_ATTR_RESERVED_MEM_CURRENT) == 0);

    CUdeviceptr pointer = 0;
    REQUIRE(cuMemAllocFromPoolAsync(&pointer, bytes, pool, stream) == CUDA_SUCCESS);
    REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
    CHECK(poolUsage(pool, CU_MEMPOOL_ATTR_USED_MEM_CURRENT) == bytes);
    CHECK(poolUsage(pool, CU_MEMPOOL_ATTR_RESERVED_MEM_CURRENT) == reservedQuantum);

    REQUIRE(cuMemFree_v2(pointer) == CUDA_SUCCESS);
    CHECK(poolUsage(pool, CU_MEMPOOL_ATTR_USED_MEM_CURRENT) == bytes);
    CHECK(poolUsage(pool, CU_MEMPOOL_ATTR_RESERVED_MEM_CURRENT) == 0);
    CHECK(cuMemFree_v2(pointer) == CUDA_ERROR_INVALID_VALUE);
    CHECK(cuMemFreeAsync(pointer, stream) == CUDA_ERROR_INVALID_VALUE);
    CHECK(cuStreamSynchronize(stream) == CUDA_SUCCESS);

    CUdeviceptr next = 0;
    REQUIRE(cuMemAllocFromPoolAsync(&next, bytes, pool, stream) == CUDA_SUCCESS);
    REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
    CHECK(next == pointer);
    CHECK(poolUsage(pool, CU_MEMPOOL_ATTR_USED_MEM_CURRENT) == 2 * bytes);
    CHECK(poolUsage(pool, CU_MEMPOOL_ATTR_RESERVED_MEM_CURRENT) == reservedQuantum);

    REQUIRE(cuMemFreeAsync(next, stream) == CUDA_SUCCESS);
    REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
    if (kind < 2) REQUIRE(cuMemPoolDestroy(pool) == CUDA_SUCCESS);
  }
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("a managed pool block whose pages cannot be committed again reports out of memory", "[cuda][memory-pool][managed]") {
  auto *const context = createContext();
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  CUmemPoolProps props{};
  props.allocType = CU_MEM_ALLOCATION_TYPE_MANAGED;
  props.handleTypes = CU_MEM_HANDLE_TYPE_NONE;
  props.location.type = CU_MEM_LOCATION_TYPE_NONE;
  props.location.id = 0;
  CUmemoryPool pool = nullptr;
  REQUIRE(cuMemPoolCreate(&pool, &props) == CUDA_SUCCESS);
  constexpr size_t bytes = 4096;
  CUdeviceptr pointer = 0;
  REQUIRE(cuMemAllocFromPoolAsync(&pointer, bytes, pool, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(pointer) == CUDA_SUCCESS);
  const auto length = gemstone::platform::allocationGranularity();
  gemstone::platform::unmapRange(pointer, length);

  CUdeviceptr next = 0;
  CHECK(cuMemAllocFromPoolAsync(&next, bytes, pool, stream) == CUDA_ERROR_OUT_OF_MEMORY);

  REQUIRE(gemstone::platform::mapRange(pointer, length, gemstone::platform::Protection::None));
  REQUIRE(cuMemAllocFromPoolAsync(&next, bytes, pool, stream) == CUDA_SUCCESS);
  CHECK(next == pointer);
  std::memset(reinterpret_cast<void *>(next), 0x5A, bytes); // NOLINT(clang-analyzer-core.NonNullParamChecker)
  REQUIRE(cuMemFreeAsync(next, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemPoolDestroy(pool) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

#ifdef __linux__
TEST_CASE("managed memory pool frees bound ghosts and release host pages", "[cuda][memory-pool][managed]") {
  auto *const context = createContext();
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, CU_STREAM_NON_BLOCKING) == CUDA_SUCCESS);
  CUmemPoolProps props{};
  props.allocType = CU_MEM_ALLOCATION_TYPE_MANAGED;
  props.handleTypes = CU_MEM_HANDLE_TYPE_NONE;
  props.location.type = CU_MEM_LOCATION_TYPE_NONE;
  props.location.id = 0;
  CUmemoryPool pool = nullptr;
  REQUIRE(cuMemPoolCreate(&pool, &props) == CUDA_SUCCESS);
  constexpr size_t blockCount = 1000;
  constexpr size_t baseSize = size_t{64} * 1024;
  constexpr size_t sizeStep = size_t{4} * 1024;
  const auto before = residentBytes();
  CUdeviceptr last = 0;
  size_t lastSize = 0;
  for (size_t index = 0; index < blockCount; ++index) {
    const size_t size = baseSize + (index * sizeStep);
    CUdeviceptr pointer = 0;
    REQUIRE(cuMemAllocFromPoolAsync(&pointer, size, pool, stream) == CUDA_SUCCESS);
    REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
    std::memset(reinterpret_cast<void *>(pointer), 0x5A, baseSize); // NOLINT(clang-analyzer-core.NonNullParamChecker)
    REQUIRE(cuMemFreeAsync(pointer, stream) == CUDA_SUCCESS);
    REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
    if (index + 1 == blockCount) {
      last = pointer;
      lastSize = size;
    }
  }
  const auto after = residentBytes();
  CHECK(after <= before + (uint64_t{8} * lastSize));
  CUdeviceptr reused = 0;
  REQUIRE(cuMemAllocFromPoolAsync(&reused, lastSize, pool, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  CHECK(reused == last);
  REQUIRE(cuMemFreeAsync(reused, stream) == CUDA_SUCCESS);
  REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  REQUIRE(cuMemPoolDestroy(pool) == CUDA_SUCCESS);
  REQUIRE(cuStreamDestroy_v2(stream) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}
#endif
