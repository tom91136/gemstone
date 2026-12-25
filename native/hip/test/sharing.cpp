#include <cstddef>
#include <cstdint>
#include <cstdio>
#include <cstring>
#include <utility>

#ifdef __linux__
  #include <unistd.h>
#endif

#include <catch2/catch_test_macros.hpp>
#include <hip/hip_runtime_api.h>

#include <gemstone/peer_test.hpp>

#include "../../rpc/test/rpc_fixture.hpp"
#include "kernel_exchange.hpp"

namespace {

constexpr size_t Size = size_t{2} << 20;
constexpr size_t Block = size_t{64} << 10;
constexpr auto FileDescriptor = hipMemHandleTypePosixFileDescriptor;
#ifdef __linux__
constexpr int SharedHandleTypes = FileDescriptor;
#else
constexpr int SharedHandleTypes = hipMemHandleTypeNone;
#endif

hipMemAllocationProp physicalProperties(hipMemAllocationHandleType handles) {
  hipMemAllocationProp prop{};
  prop.type = hipMemAllocationTypePinned;
  prop.location.type = hipMemLocationTypeDevice;
  prop.location.id = 0;
  prop.requestedHandleTypes = handles;
  return prop;
}

hipMemGenericAllocationHandle_t create(hipMemAllocationHandleType handles = FileDescriptor) {
  const auto prop = physicalProperties(handles);
  hipMemGenericAllocationHandle_t handle = nullptr;
  REQUIRE((hipMemCreate(&handle, Size, &prop, 0) == hipSuccess));
  return handle;
}

hipError_t import(hipMemGenericAllocationHandle_t *handle, int descriptor, hipMemAllocationHandleType type = FileDescriptor) {
  return hipMemImportFromShareableHandle(handle, reinterpret_cast<void *>(static_cast<uintptr_t>(descriptor)), type);
}

hipMemPoolProps poolProperties(hipMemAllocationHandleType handles = FileDescriptor) {
  hipMemPoolProps properties{};
  properties.allocType = hipMemAllocationTypePinned;
  properties.handleTypes = handles;
  properties.location.type = hipMemLocationTypeDevice;
  properties.location.id = 0;
  return properties;
}

hipMemPool_t createPool(hipMemAllocationHandleType handles = FileDescriptor) {
  const auto properties = poolProperties(handles);
  hipMemPool_t pool = nullptr;
  REQUIRE((hipMemPoolCreate(&pool, &properties) == hipSuccess));
  return pool;
}

uint32_t *poolBlock(hipMemPool_t pool) {
  void *address = nullptr;
  REQUIRE((hipMallocFromPoolAsync(&address, Block, pool, nullptr) == hipSuccess));
  return static_cast<uint32_t *>(address);
}

hipError_t importPool(hipMemPool_t *pool, int descriptor, hipMemAllocationHandleType type = FileDescriptor, unsigned flags = 0) {
  return hipMemPoolImportFromShareableHandle(pool, reinterpret_cast<void *>(static_cast<uintptr_t>(descriptor)), type, flags);
}

#ifndef _WIN32
uint32_t word(const uint32_t *address) {
  uint32_t value = 0;
  REQUIRE((hipMemcpy(&value, address, sizeof(value), hipMemcpyDeviceToHost) == hipSuccess));
  return value;
}

void setWord(uint32_t *address, uint32_t value) {
  REQUIRE((hipMemcpy(address, &value, sizeof(value), hipMemcpyHostToDevice) == hipSuccess));
}

struct IpcHandles {
  hipIpcMemHandle_t base;
  hipIpcMemHandle_t interior;
};
#endif

hipError_t openIpc(void **address, const hipIpcMemHandle_t &handle) {
  return hipIpcOpenMemHandle(address, handle, hipIpcMemLazyEnablePeerAccess);
}

} // namespace

TEST_CASE("HIP advertises file descriptor handles for memory pools", "[hip][sharing]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  REQUIRE((hipInit(0) == hipSuccess));
  int types = 0;
  REQUIRE((hipDeviceGetAttribute(&types, hipDeviceAttributeMemoryPoolSupportedHandleTypes, 0) == hipSuccess));
  CHECK((types == SharedHandleTypes));
  hipDeviceProp_t properties{};
  REQUIRE((hipGetDeviceProperties(&properties, 0) == hipSuccess));
  CHECK((std::cmp_equal(properties.memoryPoolSupportedHandleTypes, SharedHandleTypes)));
}

TEST_CASE("HIP rejects invalid sharing arguments", "[hip][sharing]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  REQUIRE((hipInit(0) == hipSuccess));
  constexpr int unusedDescriptor = 9999;
  hipMemPool_t pool = nullptr;
  auto untyped = poolProperties();
  untyped.allocType = hipMemAllocationTypeInvalid;
  CHECK((hipMemPoolCreate(&pool, &untyped) == hipErrorInvalidValue));
  const auto foreign = poolProperties(hipMemHandleTypeWin32);
  CHECK((hipMemPoolCreate(&pool, &foreign) == hipErrorInvalidValue));
  CHECK((importPool(nullptr, unusedDescriptor) == hipErrorInvalidValue));
  CHECK((importPool(&pool, unusedDescriptor, FileDescriptor, 1) == hipErrorInvalidValue));
  CHECK((importPool(&pool, unusedDescriptor, hipMemHandleTypeNone) == hipErrorInvalidValue));
  CHECK((importPool(&pool, unusedDescriptor, hipMemHandleTypeWin32) == hipErrorNotSupported));
  CHECK((pool == nullptr));

  hipMemGenericAllocationHandle_t handle = nullptr;
  CHECK((import(nullptr, unusedDescriptor) == hipErrorInvalidValue));
  CHECK((import(&handle, unusedDescriptor, hipMemHandleTypeNone) == hipErrorInvalidValue));
  CHECK((import(&handle, unusedDescriptor, hipMemHandleTypeWin32) == hipErrorNotSupported));
  CHECK((import(&handle, 0) == hipErrorInvalidValue));
  CHECK((handle == nullptr));

  void *view = nullptr;
  hipIpcMemHandle_t exported{};
  CHECK((hipIpcGetMemHandle(nullptr, &view) == hipErrorInvalidValue));
  CHECK((hipIpcGetMemHandle(&exported, nullptr) == hipErrorInvalidValue));
  CHECK((openIpc(nullptr, exported) == hipErrorInvalidValue));
  CHECK((hipIpcOpenMemHandle(&view, exported, 0) == hipErrorInvalidValue));
  CHECK((openIpc(&view, exported) == hipErrorInvalidValue));
  CHECK((view == nullptr));
  CHECK((hipIpcCloseMemHandle(nullptr) == hipErrorInvalidValue));
}

#ifdef __linux__
namespace {

uint32_t *mapped(hipMemGenericAllocationHandle_t handle) {
  void *address = nullptr;
  REQUIRE((hipMemAddressReserve(&address, Size, 0, nullptr, 0) == hipSuccess));
  REQUIRE((hipMemMap(address, Size, 0, handle, 0) == hipSuccess));
  const hipMemAccessDesc access{.location = {.type = hipMemLocationTypeDevice, .id = 0}, .flags = hipMemAccessFlagsProtReadWrite};
  REQUIRE((hipMemSetAccess(address, Size, &access, 1) == hipSuccess));
  return static_cast<uint32_t *>(address);
}

void unmap(uint32_t *address, hipMemGenericAllocationHandle_t handle) {
  REQUIRE((hipMemUnmap(address, Size) == hipSuccess));
  REQUIRE((hipMemAddressFree(address, Size) == hipSuccess));
  REQUIRE((hipMemRelease(handle) == hipSuccess));
}

int exported(hipMemGenericAllocationHandle_t handle) {
  int descriptor = -1;
  REQUIRE((hipMemExportToShareableHandle(&descriptor, handle, FileDescriptor, 0) == hipSuccess));
  REQUIRE(descriptor >= 0);
  return descriptor;
}

int exported(hipMemPool_t pool) {
  int descriptor = -1;
  REQUIRE((hipMemPoolExportToShareableHandle(&descriptor, pool, FileDescriptor, 0) == hipSuccess));
  REQUIRE(descriptor >= 0);
  return descriptor;
}

} // namespace

TEST_CASE("HIP peer imports a shared memory pool", "[.peer]") {
  const auto peer = gemstone_test::connectPeer();
  REQUIRE((hipInit(0) == hipSuccess));
  int descriptor = -1;
  auto data = peer.receive<hipMemPoolPtrExportData>(&descriptor);
  hipMemPool_t pool = nullptr;
  REQUIRE((importPool(&pool, descriptor) == hipSuccess));
  REQUIRE(close(descriptor) == 0);

  uint64_t threshold = 0;
  CHECK((hipMemPoolGetAttribute(pool, hipMemPoolAttrReleaseThreshold, &threshold) == hipErrorInvalidValue));
  CHECK((hipMemPoolSetAttribute(pool, hipMemPoolAttrReleaseThreshold, &threshold) == hipErrorInvalidValue));
  CHECK((hipMemPoolTrimTo(pool, 0) == hipErrorInvalidValue));
  CHECK((hipDeviceSetMemPool(0, pool) == hipErrorInvalidValue));
  void *refused = nullptr;
  CHECK((hipMallocFromPoolAsync(&refused, Block, pool, nullptr) == hipErrorInvalidValue));

  void *address = nullptr;
  void *same = nullptr;
  REQUIRE((hipMemPoolImportPointer(&address, pool, &data) == hipSuccess));
  REQUIRE((hipMemPoolImportPointer(&same, pool, &data) == hipSuccess));
  CHECK((same == address));
  CHECK((word(static_cast<uint32_t *>(address)) == 0xaaaa0001));
  CHECK((hipIpcCloseMemHandle(address) == hipErrorInvalidValue));
  REQUIRE((hipFree(address) == hipSuccess));
  CHECK((word(static_cast<uint32_t *>(address)) == 0xaaaa0001));
  CHECK((hipMemPoolDestroy(pool) == hipErrorInvalidValue));
  REQUIRE((hipFreeAsync(address, nullptr) == hipSuccess));
  REQUIRE((hipDeviceSynchronize() == hipSuccess));
  CHECK((hipFree(address) != hipSuccess));

  REQUIRE((hipMemPoolImportPointer(&address, pool, &data) == hipSuccess));
  CHECK((word(static_cast<uint32_t *>(address)) == 0xaaaa0001));
  REQUIRE((hipFree(address) == hipSuccess));
  REQUIRE((hipMemPoolDestroy(pool) == hipSuccess));
  peer.send('d');
}

TEST_CASE("HIP shares a memory pool with a second process", "[hip][sharing]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  REQUIRE((hipInit(0) == hipSuccess));
  auto *const pool = createPool();
  auto *const address = poolBlock(pool);
  setWord(address, 0xaaaa0001);
  const int descriptor = exported(pool);
  hipMemPoolPtrExportData data{};
  REQUIRE((hipMemPoolExportPointer(&data, address) == hipSuccess));

  gemstone_test::ChildPeer peer("HIP peer imports a shared memory pool");
  peer.send(data, descriptor);
  REQUIRE(close(descriptor) == 0);
  (void)peer.receive<char>();
  peer.finish();
  REQUIRE((hipFreeAsync(address, nullptr) == hipSuccess));
  REQUIRE((hipDeviceSynchronize() == hipSuccess));
  REQUIRE((hipMemPoolDestroy(pool) == hipSuccess));
}

TEST_CASE("HIP refuses memory pools and pointers that cannot be shared", "[hip][sharing]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  REQUIRE((hipInit(0) == hipSuccess));
  auto *const pool = createPool();
  auto *const other = createPool();
  auto *const plain = createPool(hipMemHandleTypeNone);
  hipMemPool_t fallback = nullptr;
  REQUIRE((hipDeviceGetDefaultMemPool(&fallback, 0) == hipSuccess));
  int descriptor = -1;
  CHECK((hipMemPoolExportToShareableHandle(&descriptor, plain, FileDescriptor, 0) == hipErrorInvalidValue));
  CHECK((hipMemPoolExportToShareableHandle(&descriptor, fallback, FileDescriptor, 0) == hipErrorInvalidValue));
  CHECK((hipMemPoolExportToShareableHandle(&descriptor, pool, hipMemHandleTypeNone, 0) == hipErrorInvalidValue));
  CHECK((hipMemPoolExportToShareableHandle(&descriptor, pool, FileDescriptor, 1) == hipErrorInvalidValue));
  CHECK((descriptor == -1));

  auto *const address = poolBlock(pool);
  auto *const unshared = poolBlock(plain);
  void *direct = nullptr;
  REQUIRE((hipMalloc(&direct, Block) == hipSuccess));
  hipMemPoolPtrExportData data{};
  CHECK((hipMemPoolExportPointer(&data, address) == hipErrorInvalidValue));
  const int shared = exported(pool);
  const int otherShared = exported(other);
  CHECK((hipMemPoolExportPointer(&data, unshared) == hipErrorInvalidValue));
  CHECK((hipMemPoolExportPointer(&data, direct) == hipErrorInvalidValue));
  CHECK((hipMemPoolExportPointer(&data, address + 1) == hipErrorInvalidValue));
  CHECK((hipMemPoolExportPointer(nullptr, address) == hipErrorInvalidValue));
  REQUIRE((hipMemPoolExportPointer(&data, address) == hipSuccess));

  hipMemPool_t imported = nullptr;
  hipMemPool_t again = nullptr;
  CHECK((importPool(&imported, 9999) == hipErrorUnknown));
  auto *const physical = create();
  const int memory = exported(physical);
  CHECK((importPool(&imported, memory) == hipErrorNotSupported));
  CHECK((imported == nullptr));
  REQUIRE((importPool(&imported, shared) == hipSuccess));
  REQUIRE((importPool(&again, shared) == hipSuccess));
  CHECK((imported != pool));
  CHECK((again == imported));
  void *view = nullptr;
  CHECK((hipMemPoolImportPointer(&view, pool, &data) == hipErrorInvalidValue));
  hipMemPoolPtrExportData garbage{};
  std::memset(&garbage, 0x5a, sizeof(garbage));
  CHECK((hipMemPoolImportPointer(&view, imported, &garbage) == hipErrorInvalidValue));
  REQUIRE((hipMemPoolImportPointer(&view, imported, &data) == hipSuccess));
  CHECK((view != address));
  REQUIRE((hipFree(view) == hipSuccess));
  REQUIRE((hipMemPoolDestroy(again) == hipSuccess));
  REQUIRE((hipMemPoolDestroy(imported) == hipSuccess));

  REQUIRE(close(shared) == 0);
  REQUIRE(close(otherShared) == 0);
  REQUIRE(close(memory) == 0);
  REQUIRE((hipMemRelease(physical) == hipSuccess));
  REQUIRE((hipFree(direct) == hipSuccess));
  REQUIRE((hipFree(address) == hipSuccess));
  REQUIRE((hipFree(unshared) == hipSuccess));
  for (auto *const created : {pool, other, plain})
    REQUIRE((hipMemPoolDestroy(created) == hipSuccess));
}

TEST_CASE("HIP peer maps a shared physical allocation", "[.peer]") {
  const auto peer = gemstone_test::connectPeer();
  gemstone_test::RpcFixture fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  gemstone_test::describeKernel(fixture);
  REQUIRE((hipInit(0) == hipSuccess));
  int descriptor = -1;
  (void)peer.receive<char>(&descriptor);
  hipMemGenericAllocationHandle_t handle = nullptr;
  REQUIRE((import(&handle, descriptor) == hipSuccess));
  REQUIRE(close(descriptor) == 0);
  hipMemAllocationProp properties{};
  REQUIRE((hipMemGetAllocationPropertiesFromHandle(&properties, handle) == hipSuccess));
  CHECK((properties.type == hipMemAllocationTypePinned));
  CHECK((properties.location.type == hipMemLocationTypeDevice));
  CHECK((properties.location.id == 0));
  auto *const address = mapped(handle);

  CHECK((word(address) == 0xaaaa0001));
  gemstone_test::kernelExchange(fixture, address, 0xaaaa0001, address + 1, 0xbbbb0002);
  setWord(address + 2, 0xbbbb0003);
  peer.send('d');

  (void)peer.receive<char>();
  CHECK((word(address + 3) == 0xaaaa0004));
  CHECK((word(address + 4) == 0xaaaa0005));
  setWord(address, 0xbbbb0006);
  gemstone_test::kernelExchange(fixture, address, 0xbbbb0006, address + 5, 0xbbbb0007);
  CHECK((word(address + 5) == 0xbbbb0007));
  unmap(address, handle);
}

TEST_CASE("HIP shares a physical allocation with a second process", "[hip][sharing]") {
  gemstone_test::RpcFixture fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  gemstone_test::describeKernel(fixture);
  REQUIRE((hipInit(0) == hipSuccess));
  auto *const handle = create();
  auto *const address = mapped(handle);
  setWord(address, 0xaaaa0001);
  const int descriptor = exported(handle);

  gemstone_test::ChildPeer peer("HIP peer maps a shared physical allocation");
  peer.send('m', descriptor);
  REQUIRE(close(descriptor) == 0);
  (void)peer.receive<char>();
  CHECK((word(address + 1) == 0xbbbb0002));
  CHECK((word(address + 2) == 0xbbbb0003));

  setWord(address + 3, 0xaaaa0004);
  gemstone_test::kernelExchange(fixture, address, 0xaaaa0001, address + 4, 0xaaaa0005);
  unmap(address, handle);
  peer.send('r');
  peer.finish();
}

TEST_CASE("HIP refuses shareable handles that cannot be exported or imported", "[hip][sharing]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  REQUIRE((hipInit(0) == hipSuccess));
  auto *const plain = create(hipMemHandleTypeNone);
  auto *const handle = create();
  int descriptor = -1;
  CHECK((hipMemExportToShareableHandle(&descriptor, plain, FileDescriptor, 0) == hipErrorInvalidValue));
  CHECK((hipMemExportToShareableHandle(&descriptor, handle, FileDescriptor, 1) == hipErrorInvalidValue));
  CHECK((hipMemExportToShareableHandle(&descriptor, handle, hipMemHandleTypeNone, 0) == hipErrorInvalidValue));
  CHECK((hipMemExportToShareableHandle(nullptr, handle, FileDescriptor, 0) == hipErrorInvalidValue));
  CHECK((descriptor == -1));

  const int shared = exported(handle);
  hipMemGenericAllocationHandle_t imported = nullptr;
  CHECK((import(&imported, 9999) == hipErrorUnknown));
  CHECK((imported == nullptr));
  REQUIRE((import(&imported, shared) == hipSuccess));
  CHECK((imported != handle));
  CHECK((hipMemExportToShareableHandle(&descriptor, imported, FileDescriptor, 0) == hipErrorInvalidValue));

  REQUIRE(close(shared) == 0);
  REQUIRE((hipMemRelease(imported) == hipSuccess));
  REQUIRE((hipMemRelease(handle) == hipSuccess));
  REQUIRE((hipMemRelease(plain) == hipSuccess));
}

TEST_CASE("HIP counts a physical allocation once until nothing holds it", "[hip][sharing]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  REQUIRE((hipInit(0) == hipSuccess));
  size_t empty = 0;
  size_t total = 0;
  REQUIRE((hipMemGetInfo(&empty, &total) == hipSuccess));
  const auto available = [] {
    size_t bytes = 0;
    size_t capacity = 0;
    REQUIRE((hipMemGetInfo(&bytes, &capacity) == hipSuccess));
    return bytes;
  };

  auto *const handle = create();
  CHECK((available() == empty - Size));
  const int shared = exported(handle);
  hipMemGenericAllocationHandle_t imported = nullptr;
  REQUIRE((import(&imported, shared) == hipSuccess));
  REQUIRE(close(shared) == 0);
  CHECK((available() == empty - Size));
  REQUIRE((hipMemRelease(imported) == hipSuccess));
  CHECK((available() == empty - Size));

  auto *const address = mapped(handle);
  REQUIRE((hipMemRelease(handle) == hipSuccess));
  CHECK((available() == empty - Size));
  REQUIRE((hipMemUnmap(address, Size) == hipSuccess));
  CHECK((available() == empty));
  REQUIRE((hipMemAddressFree(address, Size) == hipSuccess));

  hipMemAllocationProp prop{};
  prop.type = hipMemAllocationTypePinned;
  prop.location.type = hipMemLocationTypeDevice;
  prop.location.id = 0;
  hipMemGenericAllocationHandle_t oversized = nullptr;
  CHECK((hipMemCreate(&oversized, total + Size, &prop, 0) == hipErrorOutOfMemory));
  CHECK((available() == empty));
}
#else
TEST_CASE("HIP shares no memory without shareable memory", "[hip][sharing]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  REQUIRE((hipInit(0) == hipSuccess));
  constexpr int unusedDescriptor = 9999;
  auto *const physical = create(hipMemHandleTypeNone);
  auto *const plain = createPool(hipMemHandleTypeNone);
  auto *const address = poolBlock(plain);
  hipMemPool_t fallback = nullptr;
  REQUIRE((hipDeviceGetDefaultMemPool(&fallback, 0) == hipSuccess));

  const auto shareable = physicalProperties(FileDescriptor);
  hipMemGenericAllocationHandle_t handle = nullptr;
  CHECK((hipMemCreate(&handle, Size, &shareable, 0) == hipErrorNotSupported));
  CHECK((import(&handle, unusedDescriptor) == hipErrorNotSupported));
  CHECK((handle == nullptr));
  int descriptor = -1;
  CHECK((hipMemExportToShareableHandle(&descriptor, physical, FileDescriptor, 0) == hipErrorNotSupported));
  CHECK((hipMemExportToShareableHandle(&descriptor, physical, FileDescriptor, 1) == hipErrorInvalidValue));
  CHECK((hipMemExportToShareableHandle(&descriptor, physical, hipMemHandleTypeNone, 0) == hipErrorInvalidValue));
  CHECK((hipMemExportToShareableHandle(nullptr, physical, FileDescriptor, 0) == hipErrorInvalidValue));
  for (auto *const pool : {plain, fallback})
    CHECK((hipMemPoolExportToShareableHandle(&descriptor, pool, FileDescriptor, 0) == hipErrorNotSupported));
  CHECK((hipMemPoolExportToShareableHandle(&descriptor, plain, FileDescriptor, 1) == hipErrorInvalidValue));
  CHECK((hipMemPoolExportToShareableHandle(&descriptor, plain, hipMemHandleTypeNone, 0) == hipErrorInvalidValue));
  CHECK((hipMemPoolExportToShareableHandle(nullptr, plain, FileDescriptor, 0) == hipErrorInvalidValue));
  CHECK((descriptor == -1));

  hipMemPool_t pool = nullptr;
  const auto properties = poolProperties();
  CHECK((hipMemPoolCreate(&pool, &properties) == hipErrorNotSupported));
  CHECK((importPool(&pool, unusedDescriptor) == hipErrorNotSupported));
  CHECK((pool == nullptr));

  hipMemPoolPtrExportData data{};
  CHECK((hipMemPoolExportPointer(&data, address) == hipErrorInvalidValue));
  CHECK((hipMemPoolExportPointer(nullptr, address) == hipErrorInvalidValue));
  void *view = nullptr;
  CHECK((hipMemPoolImportPointer(&view, plain, &data) == hipErrorInvalidValue));
  CHECK((view == nullptr));

  REQUIRE((hipFree(address) == hipSuccess));
  REQUIRE((hipMemPoolDestroy(plain) == hipSuccess));
  REQUIRE((hipMemRelease(physical) == hipSuccess));
}
#endif

#ifndef _WIN32
TEST_CASE("HIP peer opens IPC memory handles", "[.peer]") {
  const auto peer = gemstone_test::connectPeer();
  REQUIRE((hipInit(0) == hipSuccess));
  const auto handles = peer.receive<IpcHandles>();

  void *view = nullptr;
  void *again = nullptr;
  void *inner = nullptr;
  REQUIRE((openIpc(&view, handles.base) == hipSuccess));
  REQUIRE((openIpc(&again, handles.base) == hipSuccess));
  REQUIRE((openIpc(&inner, handles.interior) == hipSuccess));
  CHECK((again == view));
  CHECK((inner == static_cast<uint32_t *>(view) + 1));
  CHECK((word(static_cast<uint32_t *>(view)) == 0xaaaa0001));
  CHECK((word(static_cast<uint32_t *>(inner)) == 0xaaaa0002));

  hipIpcMemHandle_t foreign{};
  CHECK((hipIpcGetMemHandle(&foreign, view) == hipErrorInvalidValue));
  CHECK((hipFree(view) == hipErrorInvalidValue));
  REQUIRE((hipIpcCloseMemHandle(inner) == hipSuccess));
  REQUIRE((hipIpcCloseMemHandle(again) == hipSuccess));
  CHECK((word(static_cast<uint32_t *>(view)) == 0xaaaa0001));
  REQUIRE((hipIpcCloseMemHandle(view) == hipSuccess));
  CHECK((hipIpcCloseMemHandle(view) == hipErrorInvalidValue));

  REQUIRE((openIpc(&view, handles.base) == hipSuccess));
  peer.send('o');
  (void)peer.receive<char>();
  CHECK((hipIpcCloseMemHandle(view) == hipSuccess));
  CHECK((openIpc(&view, handles.base) == hipErrorInvalidDevicePointer));
}

TEST_CASE("HIP shares an allocation with a second process through IPC handles", "[hip][sharing]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  REQUIRE((hipInit(0) == hipSuccess));
  void *allocation = nullptr;
  REQUIRE((hipMalloc(&allocation, Block) == hipSuccess));
  auto *const address = static_cast<uint32_t *>(allocation);
  setWord(address, 0xaaaa0001);
  setWord(address + 1, 0xaaaa0002);
  IpcHandles handles{};
  REQUIRE((hipIpcGetMemHandle(&handles.base, address) == hipSuccess));
  REQUIRE((hipIpcGetMemHandle(&handles.interior, address + 1) == hipSuccess));
  void *own = nullptr;
  CHECK((openIpc(&own, handles.base) == hipErrorInvalidContext));
  CHECK((hipIpcCloseMemHandle(address) == hipErrorInvalidValue));

  gemstone_test::ChildPeer peer("HIP peer opens IPC memory handles");
  peer.send(handles);
  (void)peer.receive<char>();
  REQUIRE((hipFree(address) == hipSuccess));
  peer.send('f');
  peer.finish();
}
#endif
