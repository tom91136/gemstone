#include <array>
#include <cstddef>
#include <cstdint>
#include <cstring>
#include <string>

#ifdef __linux__
  #include <fcntl.h>
  #include <unistd.h>

  #include <sys/mman.h>
#endif

#include <catch2/catch_test_macros.hpp>
#include <cuda.h>
#include <cuda_runtime.h>

#include <gemstone/peer_test.hpp>
#include <gemstone/test_support.hpp>

#include "../../rpc/test/rpc_fixture.hpp"
#include "kernel_exchange.hpp"
#include <environment_keys.hpp>

extern "C" CUresult cuCtxCreate_v2(CUcontext *context, unsigned flags, CUdevice device);

namespace {

gemstone_test::RpcFixture fixture;
const std::string Endpoint = fixture.endpoint();
const gemstone_test::Environment RpcEndpoint(gemstone::environment::RpcEndpoint, Endpoint.c_str());
const gemstone_test::Environment RpcClient(gemstone::environment::RpcClientId, "42");

constexpr size_t Size = size_t{2} << 20;
constexpr size_t Block = size_t{64} << 10;
constexpr auto FileDescriptor = CU_MEM_HANDLE_TYPE_POSIX_FILE_DESCRIPTOR;
#ifdef __linux__
constexpr int SharedHandleTypes = FileDescriptor;
constexpr int FileDescriptorSupported = 1;
#else
constexpr int SharedHandleTypes = CU_MEM_HANDLE_TYPE_NONE;
constexpr int FileDescriptorSupported = 0;
#endif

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

CUmemAllocationProp deviceAllocation(CUmemAllocationHandleType handles = FileDescriptor) {
  CUmemAllocationProp prop{};
  prop.type = CU_MEM_ALLOCATION_TYPE_PINNED;
  prop.location.type = CU_MEM_LOCATION_TYPE_DEVICE;
  prop.location.id = 0;
  prop.requestedHandleTypes = handles;
  return prop;
}

CUmemGenericAllocationHandle create(CUmemAllocationHandleType handles = FileDescriptor) {
  CUmemGenericAllocationHandle handle = 0;
  const auto prop = deviceAllocation(handles);
  REQUIRE(cuMemCreate(&handle, Size, &prop, 0) == CUDA_SUCCESS);
  return handle;
}

CUresult import(CUmemGenericAllocationHandle *handle, int descriptor, CUmemAllocationHandleType type = FileDescriptor) {
  return cuMemImportFromShareableHandle(handle, reinterpret_cast<void *>(static_cast<uintptr_t>(descriptor)), type);
}

CUmemPoolProps poolProperties(CUmemAllocationHandleType handles = FileDescriptor,
                              CUmemAllocationType type = CU_MEM_ALLOCATION_TYPE_PINNED) {
  CUmemPoolProps properties{};
  properties.allocType = type;
  properties.handleTypes = handles;
  properties.location = {.type = CU_MEM_LOCATION_TYPE_DEVICE, .id = 0};
  return properties;
}

CUmemoryPool createPool(CUmemAllocationHandleType handles = FileDescriptor) {
  CUmemoryPool pool = nullptr;
  const auto properties = poolProperties(handles);
  REQUIRE(cuMemPoolCreate(&pool, &properties) == CUDA_SUCCESS);
  return pool;
}

CUdeviceptr poolBlock(CUmemoryPool pool, size_t size = Block) {
  CUdeviceptr address = 0;
  REQUIRE(cuMemAllocFromPoolAsync(&address, size, pool, nullptr) == CUDA_SUCCESS);
  return address;
}

CUresult importPool(CUmemoryPool *pool, int descriptor, CUmemAllocationHandleType type = FileDescriptor, unsigned long long flags = 0) {
  return cuMemPoolImportFromShareableHandle(pool, reinterpret_cast<void *>(static_cast<uintptr_t>(descriptor)), type, flags);
}

} // namespace

TEST_CASE("CUDA advertises file descriptor handles for memory pools", "[cuda][sharing]") {
  const Context context;
  int types = 0;
  REQUIRE(cuDeviceGetAttribute(&types, CU_DEVICE_ATTRIBUTE_MEMPOOL_SUPPORTED_HANDLE_TYPES, 0) == CUDA_SUCCESS);
  CHECK(types == SharedHandleTypes);
  types = 0;
  REQUIRE(cudaDeviceGetAttribute(&types, cudaDevAttrMemoryPoolSupportedHandleTypes, 0) == cudaSuccess);
  CHECK(types == SharedHandleTypes);
}

TEST_CASE("CUDA advertises file descriptor handles", "[cuda][sharing]") {
  const Context context;
  int supported = 0;
  REQUIRE(cuDeviceGetAttribute(&supported, CU_DEVICE_ATTRIBUTE_HANDLE_TYPE_POSIX_FILE_DESCRIPTOR_SUPPORTED, 0) == CUDA_SUCCESS);
  CHECK(supported == FileDescriptorSupported);
}

TEST_CASE("CUDA rejects invalid sharing arguments", "[cuda][sharing]") {
  const Context context;
  constexpr int absentDescriptor = 9999;
  CUmemoryPool pool = nullptr;
  const auto managed = poolProperties(FileDescriptor, CU_MEM_ALLOCATION_TYPE_MANAGED);
  CHECK(cuMemPoolCreate(&pool, &managed) == CUDA_ERROR_INVALID_VALUE);
  const auto foreign = poolProperties(CU_MEM_HANDLE_TYPE_WIN32);
  CHECK(cuMemPoolCreate(&pool, &foreign) == CUDA_ERROR_INVALID_VALUE);
  CHECK(importPool(nullptr, absentDescriptor) == CUDA_ERROR_INVALID_VALUE);
  CHECK(importPool(&pool, absentDescriptor, FileDescriptor, 1) == CUDA_ERROR_INVALID_VALUE);
  CHECK(importPool(&pool, absentDescriptor, CU_MEM_HANDLE_TYPE_NONE) == CUDA_ERROR_INVALID_VALUE);
  CHECK(importPool(&pool, absentDescriptor, CU_MEM_HANDLE_TYPE_WIN32) == CUDA_ERROR_NOT_SUPPORTED);
  CHECK(pool == nullptr);

  CUmemGenericAllocationHandle handle = 0;
  CHECK(import(nullptr, absentDescriptor) == CUDA_ERROR_INVALID_VALUE);
  CHECK(import(&handle, absentDescriptor, CU_MEM_HANDLE_TYPE_NONE) == CUDA_ERROR_INVALID_VALUE);
  CHECK(import(&handle, absentDescriptor, CU_MEM_HANDLE_TYPE_WIN32) == CUDA_ERROR_NOT_SUPPORTED);
  CHECK(import(&handle, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(handle == 0);
}

#ifdef __linux__
namespace {

CUdeviceptr mapped(CUmemGenericAllocationHandle handle) {
  CUdeviceptr address = 0;
  REQUIRE(cuMemAddressReserve(&address, Size, 0, 0, 0) == CUDA_SUCCESS);
  REQUIRE(cuMemMap(address, Size, 0, handle, 0) == CUDA_SUCCESS);
  const CUmemAccessDesc access{.location = {.type = CU_MEM_LOCATION_TYPE_DEVICE, .id = 0}, .flags = CU_MEM_ACCESS_FLAGS_PROT_READWRITE};
  REQUIRE(cuMemSetAccess(address, Size, &access, 1) == CUDA_SUCCESS);
  return address;
}

void unmap(CUdeviceptr address, CUmemGenericAllocationHandle handle) {
  REQUIRE(cuMemUnmap(address, Size) == CUDA_SUCCESS);
  REQUIRE(cuMemAddressFree(address, Size) == CUDA_SUCCESS);
  REQUIRE(cuMemRelease(handle) == CUDA_SUCCESS);
}

uint32_t word(CUdeviceptr address) {
  uint32_t value = 0;
  REQUIRE(cuMemcpyDtoH(&value, address, sizeof(value)) == CUDA_SUCCESS);
  return value;
}

void setWord(CUdeviceptr address, uint32_t value) { REQUIRE(cuMemcpyHtoD(address, &value, sizeof(value)) == CUDA_SUCCESS); }

int exported(CUmemGenericAllocationHandle handle) {
  int descriptor = -1;
  REQUIRE(cuMemExportToShareableHandle(&descriptor, handle, FileDescriptor, 0) == CUDA_SUCCESS);
  REQUIRE(descriptor >= 0);
  return descriptor;
}

struct SharedPool {
  std::array<char, 256> endpoint{};
  CUmemPoolPtrExportData data{};
};

int exported(CUmemoryPool pool) {
  int descriptor = -1;
  REQUIRE(cuMemPoolExportToShareableHandle(&descriptor, pool, FileDescriptor, 0) == CUDA_SUCCESS);
  REQUIRE(descriptor >= 0);
  return descriptor;
}

int poolAttribute(CUmemoryPool pool, CUmemPool_attribute attribute) {
  int value = -1;
  REQUIRE(cuMemPoolGetAttribute(pool, attribute, &value) == CUDA_SUCCESS);
  return value;
}

} // namespace

TEST_CASE("CUDA peer imports a shared memory pool", "[.peer]") {
  const auto peer = gemstone_test::connectPeer();
  int descriptor = -1;
  const auto shared = peer.receive<SharedPool>(&descriptor);
  const gemstone_test::Environment server(gemstone::environment::RpcEndpoint, shared.endpoint.data());
  const Context context;
  CUmemoryPool pool = nullptr;
  REQUIRE(importPool(&pool, descriptor) == CUDA_SUCCESS);
  REQUIRE(close(descriptor) == 0);

  CUmemAccess_flags access{};
  CUmemLocation device{.type = CU_MEM_LOCATION_TYPE_DEVICE, .id = 0};
  REQUIRE(cuMemPoolGetAccess(&access, pool, &device) == CUDA_SUCCESS);
  CHECK(access == CU_MEM_ACCESS_FLAGS_PROT_READWRITE);
  int value = 0;
  cuuint64_t threshold = 0;
  CHECK(cuMemPoolGetAttribute(pool, CU_MEMPOOL_ATTR_ALLOCATION_TYPE, &value) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemPoolSetAttribute(pool, CU_MEMPOOL_ATTR_RELEASE_THRESHOLD, &threshold) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemPoolTrimTo(pool, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuDeviceSetMemPool(0, pool) == CUDA_ERROR_INVALID_VALUE);
  CUdeviceptr refused = 0;
  CHECK(cuMemAllocFromPoolAsync(&refused, Block, pool, nullptr) == CUDA_ERROR_INVALID_VALUE);
  int again = -1;
  CHECK(cuMemPoolExportToShareableHandle(&again, pool, FileDescriptor, 0) == CUDA_ERROR_INVALID_VALUE);

  auto data = shared.data;
  CUdeviceptr address = 0;
  CUdeviceptr same = 0;
  REQUIRE(cuMemPoolImportPointer(&address, pool, &data) == CUDA_SUCCESS);
  REQUIRE(cuMemPoolImportPointer(&same, pool, &data) == CUDA_SUCCESS);
  CHECK(same == address);
  CHECK(word(address) == 0xaaaa0001);

  CUmemoryPool owner = nullptr;
  REQUIRE(cuPointerGetAttribute(&owner, CU_POINTER_ATTRIBUTE_MEMPOOL_HANDLE, address) == CUDA_SUCCESS);
  CHECK(owner == pool);
  CUdeviceptr base = 0;
  size_t extent = 0;
  REQUIRE(cuMemGetAddressRange(&base, &extent, address) == CUDA_SUCCESS);
  CHECK(base == address);
  CHECK(extent == Block);
  unsigned handles = 1;
  REQUIRE(cuPointerGetAttribute(&handles, CU_POINTER_ATTRIBUTE_ALLOWED_HANDLE_TYPES, address) == CUDA_SUCCESS);
  CHECK(handles == 0);
  CUmemPoolPtrExportData reexported{};
  CHECK(cuMemPoolExportPointer(&reexported, address) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuIpcCloseMemHandle(address) == CUDA_ERROR_INVALID_VALUE);

  REQUIRE(cuMemFree(address) == CUDA_SUCCESS);
  CHECK(word(address) == 0xaaaa0001);
  CHECK(cuMemPoolDestroy(pool) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(cuMemFreeAsync(address, nullptr) == CUDA_SUCCESS);
  REQUIRE(cuCtxSynchronize() == CUDA_SUCCESS);
  CHECK(cuMemFree(address) == CUDA_ERROR_INVALID_VALUE);

  REQUIRE(cuMemPoolImportPointer(&address, pool, &data) == CUDA_SUCCESS);
  CHECK(word(address) == 0xaaaa0001);
  REQUIRE(cuMemFree(address) == CUDA_SUCCESS);
  REQUIRE(cuMemPoolDestroy(pool) == CUDA_SUCCESS);
  peer.send('d');
}

TEST_CASE("CUDA shares a memory pool with a second process", "[cuda][sharing]") {
  const Context context;
  auto *const pool = createPool();
  CHECK(poolAttribute(pool, CU_MEMPOOL_ATTR_EXPORT_HANDLE_TYPES) == FileDescriptor);
  const auto address = poolBlock(pool);
  setWord(address, 0xaaaa0001);
  unsigned handles = 0;
  REQUIRE(cuPointerGetAttribute(&handles, CU_POINTER_ATTRIBUTE_ALLOWED_HANDLE_TYPES, address) == CUDA_SUCCESS);
  CHECK(handles == FileDescriptor);
  const int descriptor = exported(pool);
  SharedPool shared;
  REQUIRE(Endpoint.size() < shared.endpoint.size());
  std::memcpy(shared.endpoint.data(), Endpoint.c_str(), Endpoint.size());
  REQUIRE(cuMemPoolExportPointer(&shared.data, address) == CUDA_SUCCESS);

  gemstone_test::ChildPeer peer("CUDA peer imports a shared memory pool");
  peer.send(shared, descriptor);
  REQUIRE(close(descriptor) == 0);
  (void)peer.receive<char>();
  peer.finish();
  REQUIRE(cuMemFreeAsync(address, nullptr) == CUDA_SUCCESS);
  REQUIRE(cuCtxSynchronize() == CUDA_SUCCESS);
  REQUIRE(cuMemPoolDestroy(pool) == CUDA_SUCCESS);
}

TEST_CASE("CUDA imports its own memory pool as an imported pool", "[cuda][sharing]") {
  const Context context;
  auto *const pool = createPool();
  const auto address = poolBlock(pool);
  setWord(address, 0x12345678);
  const int descriptor = exported(pool);
  CUmemPoolPtrExportData data{};
  REQUIRE(cuMemPoolExportPointer(&data, address) == CUDA_SUCCESS);

  CUmemoryPool imported = nullptr;
  CUmemoryPool again = nullptr;
  REQUIRE(importPool(&imported, descriptor) == CUDA_SUCCESS);
  REQUIRE(importPool(&again, descriptor) == CUDA_SUCCESS);
  CHECK(imported != pool);
  CHECK(again == imported);
  CUdeviceptr view = 0;
  CHECK(cuMemPoolImportPointer(&view, pool, &data) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(cuMemPoolImportPointer(&view, imported, &data) == CUDA_SUCCESS);
  CHECK(view != address);
  CHECK(word(view) == 0x12345678);
  REQUIRE(cuMemFree(view) == CUDA_SUCCESS);
  REQUIRE(cuMemPoolDestroy(again) == CUDA_SUCCESS);
  REQUIRE(cuMemPoolDestroy(imported) == CUDA_SUCCESS);
  CHECK(cuMemPoolDestroy(imported) == CUDA_ERROR_INVALID_HANDLE);

  REQUIRE(close(descriptor) == 0);
  REQUIRE(cuMemFreeAsync(address, nullptr) == CUDA_SUCCESS);
  REQUIRE(cuCtxSynchronize() == CUDA_SUCCESS);
  REQUIRE(cuMemPoolDestroy(pool) == CUDA_SUCCESS);
}

TEST_CASE("CUDA imported pool blocks outlive the context that imported them", "[cuda][sharing]") {
  const Context context;
  auto *const pool = createPool();
  const auto address = poolBlock(pool);
  setWord(address, 0x12345678);
  const int descriptor = exported(pool);
  CUmemPoolPtrExportData data{};
  REQUIRE(cuMemPoolExportPointer(&data, address) == CUDA_SUCCESS);
  CUmemoryPool imported = nullptr;
  REQUIRE(importPool(&imported, descriptor) == CUDA_SUCCESS);

  CUcontext importer = nullptr;
  REQUIRE(cuCtxCreate_v2(&importer, 0, 0) == CUDA_SUCCESS);
  CUdeviceptr view = 0;
  REQUIRE(cuMemPoolImportPointer(&view, imported, &data) == CUDA_SUCCESS);
  REQUIRE(cuCtxDestroy(importer) == CUDA_SUCCESS);

  CHECK(word(view) == 0x12345678);
  CHECK(cuMemFree(view) == CUDA_SUCCESS);
  REQUIRE(cuMemPoolDestroy(imported) == CUDA_SUCCESS);
  REQUIRE(close(descriptor) == 0);
  REQUIRE(cuMemFreeAsync(address, nullptr) == CUDA_SUCCESS);
  REQUIRE(cuCtxSynchronize() == CUDA_SUCCESS);
  REQUIRE(cuMemPoolDestroy(pool) == CUDA_SUCCESS);
}

TEST_CASE("CUDA refuses memory pools and pointers that cannot be shared", "[cuda][sharing]") {
  const Context context;
  auto *const pool = createPool();
  auto *const other = createPool();
  auto *const plain = createPool(CU_MEM_HANDLE_TYPE_NONE);
  CHECK(poolAttribute(plain, CU_MEMPOOL_ATTR_EXPORT_HANDLE_TYPES) == CU_MEM_HANDLE_TYPE_NONE);
  CUmemoryPool fallback = nullptr;
  REQUIRE(cuDeviceGetDefaultMemPool(&fallback, 0) == CUDA_SUCCESS);
  int descriptor = -1;
  CHECK(cuMemPoolExportToShareableHandle(&descriptor, plain, FileDescriptor, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemPoolExportToShareableHandle(&descriptor, fallback, FileDescriptor, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemPoolExportToShareableHandle(&descriptor, pool, CU_MEM_HANDLE_TYPE_NONE, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemPoolExportToShareableHandle(&descriptor, pool, CU_MEM_HANDLE_TYPE_WIN32, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemPoolExportToShareableHandle(&descriptor, pool, FileDescriptor, 1) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemPoolExportToShareableHandle(nullptr, pool, FileDescriptor, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(descriptor == -1);

  const auto address = poolBlock(pool);
  const auto unshared = poolBlock(plain);
  CUdeviceptr direct = 0;
  REQUIRE(cuMemAlloc(&direct, Block) == CUDA_SUCCESS);
  CUmemPoolPtrExportData data{};
  CHECK(cuMemPoolExportPointer(&data, address) == CUDA_ERROR_INVALID_VALUE);
  const int poolDescriptor = exported(pool);
  const int otherDescriptor = exported(other);
  CHECK(cuMemPoolExportPointer(&data, unshared) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemPoolExportPointer(&data, direct) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemPoolExportPointer(&data, address + 4) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemPoolExportPointer(&data, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemPoolExportPointer(nullptr, address) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(cuMemPoolExportPointer(&data, address) == CUDA_SUCCESS);

  CUmemoryPool imported = nullptr;
  CHECK(importPool(&imported, 9999) == CUDA_ERROR_UNKNOWN);
  const auto physical = create();
  const int memory = exported(physical);
  CHECK(importPool(&imported, memory) == CUDA_ERROR_NOT_SUPPORTED);
  CUmemGenericAllocationHandle wrong = 0;
  CHECK(import(&wrong, poolDescriptor) == CUDA_ERROR_NOT_SUPPORTED);
  CHECK(imported == nullptr);

  REQUIRE(importPool(&imported, otherDescriptor) == CUDA_SUCCESS);
  CUdeviceptr view = 0;
  CHECK(cuMemPoolImportPointer(&view, imported, &data) == CUDA_ERROR_INVALID_VALUE);
  CUmemPoolPtrExportData garbage{};
  std::memset(&garbage, 0x5a, sizeof(garbage));
  CHECK(cuMemPoolImportPointer(&view, imported, &garbage) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemPoolImportPointer(nullptr, imported, &data) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemPoolImportPointer(&view, imported, nullptr) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(cuMemPoolDestroy(imported) == CUDA_SUCCESS);

  REQUIRE(close(poolDescriptor) == 0);
  REQUIRE(close(otherDescriptor) == 0);
  REQUIRE(close(memory) == 0);
  REQUIRE(cuMemRelease(physical) == CUDA_SUCCESS);
  REQUIRE(cuMemFree(direct) == CUDA_SUCCESS);
  REQUIRE(cuMemFreeAsync(address, nullptr) == CUDA_SUCCESS);
  REQUIRE(cuMemFreeAsync(unshared, nullptr) == CUDA_SUCCESS);
  REQUIRE(cuCtxSynchronize() == CUDA_SUCCESS);
  for (auto *const created : {pool, other, plain})
    REQUIRE(cuMemPoolDestroy(created) == CUDA_SUCCESS);
}

TEST_CASE("CUDA runtime shares a memory pool", "[cuda][sharing]") {
  constexpr auto handle = cudaMemHandleTypePosixFileDescriptor;
  cudaMemPoolProps properties{};
  properties.allocType = cudaMemAllocationTypePinned;
  properties.handleTypes = handle;
  properties.location = {.type = cudaMemLocationTypeDevice, .id = 0};
  cudaMemPool_t pool = nullptr;
  REQUIRE(cudaMemPoolCreate(&pool, &properties) == cudaSuccess);
  void *address = nullptr;
  REQUIRE(cudaMallocFromPoolAsync(&address, Block, pool, nullptr) == cudaSuccess);
  const uint32_t written = 0x0badf00d;
  REQUIRE(cudaMemcpy(address, &written, sizeof(written), cudaMemcpyHostToDevice) == cudaSuccess);
  int descriptor = -1;
  REQUIRE(cudaMemPoolExportToShareableHandle(&descriptor, pool, handle, 0) == cudaSuccess);
  cudaMemPoolPtrExportData data{};
  REQUIRE(cudaMemPoolExportPointer(&data, address) == cudaSuccess);
  cudaMemPool_t imported = nullptr;
  REQUIRE(cudaMemPoolImportFromShareableHandle(&imported, reinterpret_cast<void *>(static_cast<uintptr_t>(descriptor)), handle, 0)
          == cudaSuccess);
  void *view = nullptr;
  REQUIRE(cudaMemPoolImportPointer(&view, imported, &data) == cudaSuccess);
  uint32_t read = 0;
  REQUIRE(cudaMemcpy(&read, view, sizeof(read), cudaMemcpyDeviceToHost) == cudaSuccess);
  CHECK(read == written);
  REQUIRE(cudaFree(view) == cudaSuccess);
  REQUIRE(cudaMemPoolDestroy(imported) == cudaSuccess);
  REQUIRE(close(descriptor) == 0);
  REQUIRE(cudaFreeAsync(address, nullptr) == cudaSuccess);
  REQUIRE(cudaDeviceSynchronize() == cudaSuccess);
  REQUIRE(cudaMemPoolDestroy(pool) == cudaSuccess);
}

TEST_CASE("CUDA peer maps a shared physical allocation", "[.peer]") {
  const auto peer = gemstone_test::connectPeer();
  const Context context;
  int descriptor = -1;
  (void)peer.receive<char>(&descriptor);
  CUmemGenericAllocationHandle handle = 0;
  REQUIRE(import(&handle, descriptor) == CUDA_SUCCESS);
  REQUIRE(close(descriptor) == 0);
  CUmemAllocationProp properties{};
  REQUIRE(cuMemGetAllocationPropertiesFromHandle(&properties, handle) == CUDA_SUCCESS);
  CHECK(properties.type == CU_MEM_ALLOCATION_TYPE_PINNED);
  CHECK(properties.location.type == CU_MEM_LOCATION_TYPE_DEVICE);
  CHECK(properties.location.id == 0);
  const auto address = mapped(handle);

  CHECK(word(address) == 0xaaaa0001);
  gemstone_test::kernelExchange(fixture, address, 0xaaaa0001, 4, 0xbbbb0002);
  setWord(address + 8, 0xbbbb0003);
  peer.send('d');

  (void)peer.receive<char>();
  CHECK(word(address + 12) == 0xaaaa0004);
  CHECK(word(address + 16) == 0xaaaa0005);
  setWord(address, 0xbbbb0006);
  gemstone_test::kernelExchange(fixture, address, 0xbbbb0006, 20, 0xbbbb0007);
  CHECK(word(address + 20) == 0xbbbb0007);
  unmap(address, handle);
}

TEST_CASE("CUDA shares a physical allocation with a second process", "[cuda][sharing]") {
  const Context context;
  const auto handle = create();
  const auto address = mapped(handle);
  setWord(address, 0xaaaa0001);
  const int descriptor = exported(handle);

  gemstone_test::ChildPeer peer("CUDA peer maps a shared physical allocation");
  peer.send('m', descriptor);
  REQUIRE(close(descriptor) == 0);
  (void)peer.receive<char>();
  CHECK(word(address + 4) == 0xbbbb0002);
  CHECK(word(address + 8) == 0xbbbb0003);

  setWord(address + 12, 0xaaaa0004);
  gemstone_test::kernelExchange(fixture, address, 0xaaaa0001, 16, 0xaaaa0005);
  unmap(address, handle);
  peer.send('r');
  peer.finish();
}

TEST_CASE("CUDA imports its own shareable handle as a new handle", "[cuda][sharing]") {
  const Context context;
  const auto handle = create();
  const int first = exported(handle);
  const int second = exported(handle);
  CHECK(first != second);
  CHECK((fcntl(first, F_GETFD) & FD_CLOEXEC) != 0);

  CUmemGenericAllocationHandle imported = 0;
  CUmemGenericAllocationHandle again = 0;
  REQUIRE(import(&imported, first) == CUDA_SUCCESS);
  REQUIRE(import(&again, first) == CUDA_SUCCESS);
  CHECK(imported != handle);
  CHECK(again != imported);
  CHECK(fcntl(first, F_GETFD) >= 0);
  REQUIRE(close(first) == 0);
  REQUIRE(close(second) == 0);
  REQUIRE(cuMemRelease(again) == CUDA_SUCCESS);

  CUmemAllocationProp properties{};
  REQUIRE(cuMemGetAllocationPropertiesFromHandle(&properties, imported) == CUDA_SUCCESS);
  CHECK(properties.requestedHandleTypes == CU_MEM_HANDLE_TYPE_NONE);
  int refused = -1;
  CHECK(cuMemExportToShareableHandle(&refused, imported, FileDescriptor, 0) == CUDA_ERROR_INVALID_VALUE);

  const auto own = mapped(handle);
  REQUIRE(cuMemRelease(handle) == CUDA_SUCCESS);
  setWord(own, 0x12345678);
  REQUIRE(cuMemUnmap(own, Size) == CUDA_SUCCESS);
  REQUIRE(cuMemAddressFree(own, Size) == CUDA_SUCCESS);
  const auto view = mapped(imported);
  CHECK(word(view) == 0x12345678);
  unmap(view, imported);
  CHECK(cuMemRelease(imported) == CUDA_ERROR_INVALID_VALUE);
}

TEST_CASE("CUDA refuses shareable handles that cannot be exported or imported", "[cuda][sharing]") {
  const Context context;
  const auto plain = create(CU_MEM_HANDLE_TYPE_NONE);
  const auto handle = create();
  int descriptor = -1;
  CHECK(cuMemExportToShareableHandle(&descriptor, plain, FileDescriptor, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemExportToShareableHandle(&descriptor, handle, FileDescriptor, 1) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemExportToShareableHandle(&descriptor, handle, CU_MEM_HANDLE_TYPE_NONE, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemExportToShareableHandle(&descriptor, handle, CU_MEM_HANDLE_TYPE_WIN32, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemExportToShareableHandle(nullptr, handle, FileDescriptor, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemExportToShareableHandle(&descriptor, 0x12345, FileDescriptor, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(descriptor == -1);

  const int shared = exported(handle);
  CUmemGenericAllocationHandle imported = 0;
  CHECK(import(&imported, 9999) == CUDA_ERROR_UNKNOWN);
  const int foreign = memfd_create("foreign", 0);
  REQUIRE(foreign >= 0);
  REQUIRE(ftruncate(foreign, long{Size}) == 0);
  CHECK(import(&imported, foreign) == CUDA_ERROR_UNKNOWN);
  REQUIRE(close(foreign) == 0);
  CHECK(imported == 0);

  REQUIRE(close(shared) == 0);
  REQUIRE(cuMemRelease(handle) == CUDA_SUCCESS);
  REQUIRE(cuMemRelease(plain) == CUDA_SUCCESS);
}
#else
TEST_CASE("CUDA shares no memory without shareable memory", "[cuda][sharing]") {
  const Context context;
  constexpr int absentDescriptor = 9999;
  const auto physical = create(CU_MEM_HANDLE_TYPE_NONE);
  auto *const plain = createPool(CU_MEM_HANDLE_TYPE_NONE);
  const auto address = poolBlock(plain);
  CUmemoryPool fallback = nullptr;
  REQUIRE(cuDeviceGetDefaultMemPool(&fallback, 0) == CUDA_SUCCESS);

  int descriptor = -1;
  CHECK(cuMemExportToShareableHandle(&descriptor, physical, FileDescriptor, 0) == CUDA_ERROR_NOT_SUPPORTED);
  CHECK(cuMemExportToShareableHandle(&descriptor, physical, FileDescriptor, 1) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemExportToShareableHandle(&descriptor, physical, CU_MEM_HANDLE_TYPE_NONE, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemExportToShareableHandle(nullptr, physical, FileDescriptor, 0) == CUDA_ERROR_INVALID_VALUE);
  for (auto *const pool : {plain, fallback})
    CHECK(cuMemPoolExportToShareableHandle(&descriptor, pool, FileDescriptor, 0) == CUDA_ERROR_NOT_SUPPORTED);
  CHECK(cuMemPoolExportToShareableHandle(&descriptor, plain, FileDescriptor, 1) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemPoolExportToShareableHandle(&descriptor, plain, CU_MEM_HANDLE_TYPE_NONE, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemPoolExportToShareableHandle(nullptr, plain, FileDescriptor, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(descriptor == -1);

  CUmemGenericAllocationHandle handle = 0;
  CHECK(import(&handle, absentDescriptor) == CUDA_ERROR_NOT_SUPPORTED);
  CHECK(handle == 0);
  CUmemoryPool pool = nullptr;
  const auto shareable = poolProperties();
  CHECK(cuMemPoolCreate(&pool, &shareable) == CUDA_ERROR_NOT_SUPPORTED);
  CHECK(importPool(&pool, absentDescriptor) == CUDA_ERROR_NOT_SUPPORTED);
  CHECK(pool == nullptr);

  CUmemPoolPtrExportData data{};
  CHECK(cuMemPoolExportPointer(&data, address) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuMemPoolExportPointer(nullptr, address) == CUDA_ERROR_INVALID_VALUE);
  CUdeviceptr view = 0;
  CHECK(cuMemPoolImportPointer(&view, plain, &data) == CUDA_ERROR_INVALID_VALUE);
  CHECK(view == 0);

  REQUIRE(cuMemFreeAsync(address, nullptr) == CUDA_SUCCESS);
  REQUIRE(cuCtxSynchronize() == CUDA_SUCCESS);
  REQUIRE(cuMemPoolDestroy(plain) == CUDA_SUCCESS);
  REQUIRE(cuMemRelease(physical) == CUDA_SUCCESS);
}

TEST_CASE("CUDA runtime shares no memory pool without shareable memory", "[cuda][sharing]") {
  constexpr auto handle = cudaMemHandleTypePosixFileDescriptor;
  constexpr int absentDescriptor = 9999;
  cudaMemPoolProps properties{};
  properties.allocType = cudaMemAllocationTypePinned;
  properties.handleTypes = handle;
  properties.location = {.type = cudaMemLocationTypeDevice, .id = 0};
  cudaMemPool_t pool = nullptr;
  CHECK(cudaMemPoolCreate(&pool, &properties) == cudaErrorNotSupported);
  CHECK(cudaMemPoolImportFromShareableHandle(&pool, reinterpret_cast<void *>(uintptr_t{absentDescriptor}), handle, 0)
        == cudaErrorNotSupported);
  CHECK(pool == nullptr);
  REQUIRE(cudaDeviceGetDefaultMemPool(&pool, 0) == cudaSuccess);
  int descriptor = -1;
  CHECK(cudaMemPoolExportToShareableHandle(&descriptor, pool, handle, 0) == cudaErrorNotSupported);
  CHECK(descriptor == -1);
}
#endif
