#include <algorithm>
#include <array>
#include <cstdint>
#include <cstring>
#include <optional>
#include <span>
#include <string>
#include <thread>
#include <utility>
#include <vector>

#include <catch2/catch_test_macros.hpp>
#include <cuda.h>
#include <cuda_runtime_api.h>

#include <gemstone/cudart_handshake.hpp>
#include <gemstone/platform.hpp>
#include <gemstone/test_support.hpp>
#include <gemstone_device_presets.hpp>

#include "../../rpc/test/rpc_fixture.hpp"
#include <environment_keys.hpp>

extern "C" CUresult cuCtxCreate_v2(CUcontext *context, unsigned flags, CUdevice device);

namespace {

gemstone_test::RpcFixture fixture;
const std::string Endpoint = fixture.endpoint();
const gemstone_test::Environment RpcEndpoint(gemstone::environment::RpcEndpoint, Endpoint.c_str());
const gemstone_test::Environment RpcClient(gemstone::environment::RpcClientId, "42");
const gemstone_test::Environment DeviceCount(gemstone::environment::DeviceCount, "2");

CUcontext createContext(CUdevice device) {
  REQUIRE(cuInit(0) == CUDA_SUCCESS);
  CUcontext context = nullptr;
  REQUIRE(cuCtxCreate_v2(&context, 0, device) == CUDA_SUCCESS);
  return context;
}

size_t freeBytes() {
  size_t available = 0;
  size_t total = 0;
  REQUIRE(cuMemGetInfo_v2(&available, &total) == CUDA_SUCCESS);
  return available;
}

gemstone::cuda::CudartHandshakeDevice handshakeIdentity(CUdevice device) {
  gemstone::cuda::CudartHandshakeDevice identity{};
  CUuuid uuid{};
  REQUIRE(cuDeviceGetUuid_v2(&uuid, device) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGetAttribute(&identity.pciDomain, CU_DEVICE_ATTRIBUTE_PCI_DOMAIN_ID, device) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGetAttribute(&identity.pciBus, CU_DEVICE_ATTRIBUTE_PCI_BUS_ID, device) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGetAttribute(&identity.pciDevice, CU_DEVICE_ATTRIBUTE_PCI_DEVICE_ID, device) == CUDA_SUCCESS);
  std::memcpy(identity.uuid, uuid.bytes, sizeof(identity.uuid));
  return identity;
}

std::vector<gemstone::cuda::CudartHandshakeDevice> visibleIdentities() {
  int count = 0;
  REQUIRE(cuDeviceGetCount(&count) == CUDA_SUCCESS);
  std::vector<gemstone::cuda::CudartHandshakeDevice> identities;
  for (int ordinal = 0; ordinal < count; ++ordinal) {
    CUdevice device = 0;
    REQUIRE(cuDeviceGet(&device, ordinal) == CUDA_SUCCESS);
    identities.push_back(handshakeIdentity(device));
  }
  return identities;
}

} // namespace

TEST_CASE("CUDA enumerates the configured number of distinct devices", "[cuda][multi-device]") {
  REQUIRE(cuInit(0) == CUDA_SUCCESS);
  int count = 0;
  REQUIRE(cuDeviceGetCount(&count) == CUDA_SUCCESS);
  CHECK(count == 2);
  CUdevice first = -1;
  CUdevice second = -1;
  REQUIRE(cuDeviceGet(&first, 0) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGet(&second, 1) == CUDA_SUCCESS);
  CHECK(second == 1);
  CHECK(cuDeviceGet(&second, 2) == CUDA_ERROR_INVALID_DEVICE);

  CUuuid firstUuid{};
  CUuuid secondUuid{};
  REQUIRE(cuDeviceGetUuid_v2(&firstUuid, first) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGetUuid_v2(&secondUuid, second) == CUDA_SUCCESS);
  CHECK(std::memcmp(firstUuid.bytes, secondUuid.bytes, sizeof(firstUuid.bytes)) != 0);
  const auto expectedFirstUuid = gemstone::deviceUuid(0);
  const auto expectedSecondUuid = gemstone::deviceUuid(1);
  CHECK(std::memcmp(firstUuid.bytes, expectedFirstUuid.data(), expectedFirstUuid.size()) == 0);
  CHECK(std::memcmp(secondUuid.bytes, expectedSecondUuid.data(), expectedSecondUuid.size()) == 0);

  char busIds[2][32]{};
  REQUIRE(cuDeviceGetPCIBusId(busIds[0], sizeof(busIds[0]), first) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGetPCIBusId(busIds[1], sizeof(busIds[1]), second) == CUDA_SUCCESS);
  CHECK(std::string(busIds[0]) != std::string(busIds[1]));
  CHECK(std::string(busIds[0]) == gemstone::devicePciBusId(0));
  CHECK(std::string(busIds[1]) == gemstone::devicePciBusId(1));
  for (int ordinal = 0; ordinal < 2; ++ordinal) {
    const auto address = gemstone::devicePciAddress(static_cast<uint32_t>(ordinal));
    int domain = -1;
    int bus = -1;
    int deviceId = -1;
    REQUIRE(cudaDeviceGetAttribute(&domain, cudaDevAttrPciDomainId, ordinal) == cudaSuccess);
    REQUIRE(cudaDeviceGetAttribute(&bus, cudaDevAttrPciBusId, ordinal) == cudaSuccess);
    REQUIRE(cudaDeviceGetAttribute(&deviceId, cudaDevAttrPciDeviceId, ordinal) == cudaSuccess);
    CHECK(std::cmp_equal(domain, address.domain));
    CHECK(std::cmp_equal(bus, address.bus));
    CHECK(std::cmp_equal(deviceId, address.device));
  }
  CUdevice found = -1;
  REQUIRE(cuDeviceGetByPCIBusId(&found, busIds[1]) == CUDA_SUCCESS);
  CHECK(found == 1);
}

TEST_CASE("cuCtxGetDevice reports the current context", "[cuda][multi-device]") {
  CUcontext previous = nullptr;
  REQUIRE(cuCtxGetCurrent(&previous) == CUDA_SUCCESS);
  REQUIRE(cuCtxSetCurrent(nullptr) == CUDA_SUCCESS);

  CUdevice device = -1;
  CHECK(cuCtxGetDevice(&device) == CUDA_ERROR_INVALID_CONTEXT);
  CHECK(cuCtxGetDevice_v2(&device, nullptr) == CUDA_ERROR_INVALID_CONTEXT);

  auto *const context = createContext(0);
  REQUIRE(cuCtxGetDevice(&device) == CUDA_SUCCESS);
  CHECK(device == 0);
  CHECK(cuCtxGetDevice_v2(&device, nullptr) == CUDA_SUCCESS);
  CHECK(device == 0);

  REQUIRE(cuCtxSetCurrent(nullptr) == CUDA_SUCCESS);
  CHECK(cuCtxGetDevice(&device) == CUDA_ERROR_INVALID_CONTEXT);
  CHECK(cuCtxGetDevice_v2(&device, context) == CUDA_SUCCESS);
  CHECK(device == 0);

  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
  CHECK(cuCtxSetCurrent(previous) == CUDA_SUCCESS);
}

TEST_CASE("CUDA contexts and allocations belong to their device", "[cuda][multi-device]") {
  REQUIRE(cuDevicePrimaryCtxReset_v2(1) == CUDA_SUCCESS);
  REQUIRE(cuDevicePrimaryCtxReset_v2(0) == CUDA_SUCCESS);
  auto *const first = createContext(0);
  auto *const second = createContext(1);
  CUdevice device = -1;
  REQUIRE(cuCtxGetDevice(&device) == CUDA_SUCCESS);
  CHECK(device == 1);
  REQUIRE(cuCtxSetCurrent(first) == CUDA_SUCCESS);
  REQUIRE(cuCtxGetDevice(&device) == CUDA_SUCCESS);
  CHECK(device == 0);

  const auto untouched = freeBytes();
  REQUIRE(cuCtxSetCurrent(second) == CUDA_SUCCESS);
  CUdeviceptr buffer = 0;
  REQUIRE(cuMemAlloc_v2(&buffer, size_t{1} << 20) == CUDA_SUCCESS);
  CHECK(freeBytes() == untouched - (size_t{1} << 20));
  int ordinal = -1;
  REQUIRE(cuPointerGetAttribute(&ordinal, CU_POINTER_ATTRIBUTE_DEVICE_ORDINAL, buffer) == CUDA_SUCCESS);
  CHECK(ordinal == 1);
  REQUIRE(cuCtxSetCurrent(first) == CUDA_SUCCESS);
  CHECK(freeBytes() == untouched);
  REQUIRE(cuCtxSetCurrent(second) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(buffer) == CUDA_SUCCESS);
  CHECK(freeBytes() == untouched);
  CHECK(cuCtxDestroy_v2(second) == CUDA_SUCCESS);
  CHECK(cuCtxDestroy_v2(first) == CUDA_SUCCESS);
}

TEST_CASE("a live CUDA context takes a charge of device memory until it is retired", "[cuda][multi-device][context-memory]") {
  CUcontext previous = nullptr;
  REQUIRE(cuCtxGetCurrent(&previous) == CUDA_SUCCESS);
  REQUIRE(cudaSetDevice(0) == cudaSuccess);
  REQUIRE(cudaDeviceReset() == cudaSuccess);
  REQUIRE(cuCtxSetCurrent(nullptr) == CUDA_SUCCESS);

  size_t available = 0;
  size_t total = 0;
  REQUIRE(cuMemGetInfo_v2(&available, &total) == CUDA_SUCCESS);
  const auto untouched = available;
  const auto charge = std::min<size_t>(size_t{120} << 20, total / 8);

  auto *const first = createContext(0);
  CHECK(freeBytes() == untouched - charge);
  auto *const second = createContext(0);
  CHECK(freeBytes() == untouched - (2 * charge));
  CHECK(cuCtxDestroy_v2(second) == CUDA_SUCCESS);
  CHECK(freeBytes() == untouched - charge);
  CHECK(cuCtxDestroy_v2(first) == CUDA_SUCCESS);
  REQUIRE(cuCtxSetCurrent(nullptr) == CUDA_SUCCESS);
  CHECK(freeBytes() == untouched);

  CUcontext primary = nullptr;
  REQUIRE(cuDevicePrimaryCtxRetain(&primary, 0) == CUDA_SUCCESS);
  REQUIRE(cuCtxSetCurrent(primary) == CUDA_SUCCESS);
  CHECK(freeBytes() == untouched - charge);
  REQUIRE(cuDevicePrimaryCtxRetain(&primary, 0) == CUDA_SUCCESS);
  CHECK(freeBytes() == untouched - charge);
  REQUIRE(cuDevicePrimaryCtxRelease_v2(0) == CUDA_SUCCESS);
  CHECK(freeBytes() == untouched - charge);
  REQUIRE(cuDevicePrimaryCtxRelease_v2(0) == CUDA_SUCCESS);
  REQUIRE(cuCtxSetCurrent(nullptr) == CUDA_SUCCESS);
  CHECK(freeBytes() == untouched);

  REQUIRE(cuDevicePrimaryCtxRetain(&primary, 0) == CUDA_SUCCESS);
  REQUIRE(cuCtxSetCurrent(primary) == CUDA_SUCCESS);
  CHECK(freeBytes() == untouched - charge);
  REQUIRE(cuDevicePrimaryCtxReset_v2(0) == CUDA_SUCCESS);
  REQUIRE(cuCtxSetCurrent(nullptr) == CUDA_SUCCESS);
  CHECK(freeBytes() == untouched);
  REQUIRE(cuDevicePrimaryCtxRelease_v2(0) == CUDA_SUCCESS);
  REQUIRE(cuCtxSetCurrent(previous) == CUDA_SUCCESS);
}

TEST_CASE("a CUDA context cannot allocate the whole device memory", "[cuda][multi-device][context-memory]") {
  auto *const context = createContext(0);
  size_t available = 0;
  size_t total = 0;
  REQUIRE(cuMemGetInfo_v2(&available, &total) == CUDA_SUCCESS);
  CUdeviceptr buffer = 0;
  const auto status = cuMemAlloc_v2(&buffer, total);
  if (status == CUDA_SUCCESS) REQUIRE(cuMemFree_v2(buffer) == CUDA_SUCCESS);
  CHECK(status == CUDA_ERROR_OUT_OF_MEMORY);
  CHECK(cuCtxDestroy_v2(context) == CUDA_SUCCESS);
}

TEST_CASE("CUDA peer access is directed and reports the driver's errors", "[cuda][multi-device]") {
  auto *const first = createContext(0);
  auto *const second = createContext(1);
  int can = -1;
  REQUIRE(cuDeviceCanAccessPeer(&can, 0, 1) == CUDA_SUCCESS);
  CHECK(can == 1);
  REQUIRE(cuDeviceCanAccessPeer(&can, 1, 1) == CUDA_SUCCESS);
  CHECK(can == 0);

  REQUIRE(cuCtxSetCurrent(first) == CUDA_SUCCESS);
  CHECK(cuCtxDisablePeerAccess(second) == CUDA_ERROR_PEER_ACCESS_NOT_ENABLED);
  CHECK(cuCtxEnablePeerAccess(first, 0) == CUDA_ERROR_INVALID_DEVICE);
  CHECK(cuCtxEnablePeerAccess(second, 1) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(cuCtxEnablePeerAccess(second, 0) == CUDA_SUCCESS);
  CHECK(cuCtxEnablePeerAccess(second, 0) == CUDA_ERROR_PEER_ACCESS_ALREADY_ENABLED);
  REQUIRE(cuCtxSetCurrent(second) == CUDA_SUCCESS);
  CHECK(cuCtxDisablePeerAccess(first) == CUDA_ERROR_PEER_ACCESS_NOT_ENABLED);
  REQUIRE(cuCtxSetCurrent(first) == CUDA_SUCCESS);
  CHECK(cuCtxDisablePeerAccess(second) == CUDA_SUCCESS);
  CHECK(cuCtxDisablePeerAccess(second) == CUDA_ERROR_PEER_ACCESS_NOT_ENABLED);
  CHECK(cuCtxDestroy_v2(second) == CUDA_SUCCESS);
  CHECK(cuCtxDestroy_v2(first) == CUDA_SUCCESS);
}

TEST_CASE("CUDA allocations carry their device and peer grants", "[cuda][multi-device]") {
  auto *const first = createContext(0);
  auto *const second = createContext(1);

  REQUIRE(cuCtxSetCurrent(second) == CUDA_SUCCESS);
  CUdeviceptr device = 0;
  REQUIRE(cuMemAlloc_v2(&device, 4096) == CUDA_SUCCESS);
  CHECK(fixture.allocationDevicesOf(reinterpret_cast<const void *>(device)) == std::optional<uint32_t>(1U << 1));
  CUdeviceptr managed = 0;
  REQUIRE(cuMemAllocManaged(&managed, 4096, CU_MEM_ATTACH_GLOBAL) == CUDA_SUCCESS);
  CHECK(fixture.allocationDevicesOf(reinterpret_cast<const void *>(managed)) == std::optional<uint32_t>(UINT32_MAX));
  void *host = nullptr;
  REQUIRE(cuMemHostAlloc(&host, 4096, CU_MEMHOSTALLOC_PORTABLE) == CUDA_SUCCESS);
  CHECK(fixture.allocationDevicesOf(host) == std::optional<uint32_t>(UINT32_MAX));

  REQUIRE(cuCtxSetCurrent(first) == CUDA_SUCCESS);
  REQUIRE(cuCtxEnablePeerAccess(second, 0) == CUDA_SUCCESS);
  CHECK(fixture.allocationDevicesOf(reinterpret_cast<const void *>(device)) == std::optional<uint32_t>((1U << 0) | (1U << 1)));
  REQUIRE(cuCtxSetCurrent(second) == CUDA_SUCCESS);
  CUdeviceptr later = 0;
  REQUIRE(cuMemAlloc_v2(&later, 4096) == CUDA_SUCCESS);
  CHECK(fixture.allocationDevicesOf(reinterpret_cast<const void *>(later)) == std::optional<uint32_t>((1U << 0) | (1U << 1)));
  REQUIRE(cuCtxSetCurrent(first) == CUDA_SUCCESS);
  REQUIRE(cuCtxDisablePeerAccess(second) == CUDA_SUCCESS);
  CHECK(fixture.allocationDevicesOf(reinterpret_cast<const void *>(device)) == std::optional<uint32_t>(1U << 1));
  CHECK(fixture.allocationDevicesOf(reinterpret_cast<const void *>(later)) == std::optional<uint32_t>(1U << 1));

  REQUIRE(cuCtxSetCurrent(second) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(later) == CUDA_SUCCESS);
  REQUIRE(cuMemFreeHost(host) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(managed) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(device) == CUDA_SUCCESS);
  CHECK(cuCtxDestroy_v2(second) == CUDA_SUCCESS);
  CHECK(cuCtxDestroy_v2(first) == CUDA_SUCCESS);
}

TEST_CASE("CUDA driver peer grants are per context pair", "[cuda][multi-device]") {
  auto *const first = createContext(0);
  auto *const sibling = createContext(0);
  auto *const peer = createContext(1);

  REQUIRE(cuCtxSetCurrent(peer) == CUDA_SUCCESS);
  CUdeviceptr buffer = 0;
  REQUIRE(cuMemAlloc_v2(&buffer, 4096) == CUDA_SUCCESS);
  CHECK(fixture.allocationDevicesOf(reinterpret_cast<const void *>(buffer)) == std::optional<uint32_t>(1U << 1));

  REQUIRE(cuCtxSetCurrent(first) == CUDA_SUCCESS);
  REQUIRE(cuCtxEnablePeerAccess(peer, 0) == CUDA_SUCCESS);
  CHECK(fixture.allocationDevicesOf(reinterpret_cast<const void *>(buffer)) == std::optional<uint32_t>((1U << 0) | (1U << 1)));

  REQUIRE(cuCtxSetCurrent(sibling) == CUDA_SUCCESS);
  CHECK(cuCtxEnablePeerAccess(peer, 0) == CUDA_SUCCESS);
  REQUIRE(cuCtxSetCurrent(first) == CUDA_SUCCESS);
  REQUIRE(cuCtxDisablePeerAccess(peer) == CUDA_SUCCESS);
  CHECK(fixture.allocationDevicesOf(reinterpret_cast<const void *>(buffer)) == std::optional<uint32_t>((1U << 0) | (1U << 1)));

  REQUIRE(cuCtxDestroy_v2(sibling) == CUDA_SUCCESS);
  CHECK(fixture.allocationDevicesOf(reinterpret_cast<const void *>(buffer)) == std::optional<uint32_t>(1U << 1));

  REQUIRE(cuCtxSetCurrent(peer) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(buffer) == CUDA_SUCCESS);
  CHECK(cuCtxDestroy_v2(peer) == CUDA_SUCCESS);
  CHECK(cuCtxDestroy_v2(first) == CUDA_SUCCESS);
}

TEST_CASE("CUDA pool reuse rebinds a block to the allocating device", "[cuda][multi-device]") {
  auto *const first = createContext(0);
  auto *const second = createContext(1);
  constexpr size_t size = 0x4321;

  CUmemLocation location{};
  location.type = CU_MEM_LOCATION_TYPE_DEVICE;
  location.id = 0;
  CUmemoryPool pool = nullptr;
  REQUIRE(cuMemGetDefaultMemPool(&pool, &location, CU_MEM_ALLOCATION_TYPE_PINNED) == CUDA_SUCCESS);
  uint64_t threshold = 1 << 20;
  REQUIRE(cuMemPoolSetAttribute(pool, CU_MEMPOOL_ATTR_RELEASE_THRESHOLD, &threshold) == CUDA_SUCCESS);

  REQUIRE(cuCtxSetCurrent(first) == CUDA_SUCCESS);
  CUdeviceptr block = 0;
  REQUIRE(cuMemAllocAsync(&block, size, nullptr) == CUDA_SUCCESS);
  CHECK(fixture.allocationDevicesOf(reinterpret_cast<const void *>(block)) == std::optional<uint32_t>(1U << 0));
  REQUIRE(cuMemFreeAsync(block, nullptr) == CUDA_SUCCESS);
  REQUIRE(cuCtxSynchronize() == CUDA_SUCCESS);

  REQUIRE(cuCtxSetCurrent(second) == CUDA_SUCCESS);
  CUdeviceptr reused = 0;
  REQUIRE(cuMemAllocAsync(&reused, size, nullptr) == CUDA_SUCCESS);
  CHECK(reused == block);
  CHECK(fixture.allocationDevicesOf(reinterpret_cast<const void *>(reused)) == std::optional<uint32_t>(1U << 1));
  REQUIRE(cuMemFreeAsync(reused, nullptr) == CUDA_SUCCESS);
  REQUIRE(cuCtxSynchronize() == CUDA_SUCCESS);

  threshold = 0;
  REQUIRE(cuMemPoolSetAttribute(pool, CU_MEMPOOL_ATTR_RELEASE_THRESHOLD, &threshold) == CUDA_SUCCESS);
  REQUIRE(cuMemPoolTrimTo(pool, 0) == CUDA_SUCCESS);
  CHECK(cuCtxDestroy_v2(second) == CUDA_SUCCESS);
  CHECK(cuCtxDestroy_v2(first) == CUDA_SUCCESS);
}

TEST_CASE("CUDA pool reuse keeps the block past its first context", "[cuda][multi-device]") {
  auto *const first = createContext(0);
  auto *const second = createContext(1);
  constexpr size_t size = 0x2345;

  CUmemLocation location{};
  location.type = CU_MEM_LOCATION_TYPE_DEVICE;
  CUmemoryPool pool = nullptr;
  REQUIRE(cuMemGetDefaultMemPool(&pool, &location, CU_MEM_ALLOCATION_TYPE_PINNED) == CUDA_SUCCESS);
  uint64_t threshold = 1 << 20;
  REQUIRE(cuMemPoolSetAttribute(pool, CU_MEMPOOL_ATTR_RELEASE_THRESHOLD, &threshold) == CUDA_SUCCESS);

  REQUIRE(cuCtxSetCurrent(first) == CUDA_SUCCESS);
  CUdeviceptr block = 0;
  REQUIRE(cuMemAllocAsync(&block, size, nullptr) == CUDA_SUCCESS);
  REQUIRE(cuMemFreeAsync(block, nullptr) == CUDA_SUCCESS);
  REQUIRE(cuCtxSynchronize() == CUDA_SUCCESS);

  REQUIRE(cuCtxSetCurrent(second) == CUDA_SUCCESS);
  CUdeviceptr reused = 0;
  REQUIRE(cuMemAllocAsync(&reused, size, nullptr) == CUDA_SUCCESS);
  REQUIRE(reused == block);
  REQUIRE(cuCtxDestroy_v2(first) == CUDA_SUCCESS);
  CUcontext owner = second;
  CHECK(cuPointerGetAttribute(&owner, CU_POINTER_ATTRIBUTE_CONTEXT, reused) == CUDA_SUCCESS);
  CHECK(owner == nullptr);

  REQUIRE(cuMemFreeAsync(reused, nullptr) == CUDA_SUCCESS);
  REQUIRE(cuCtxSynchronize() == CUDA_SUCCESS);
  threshold = 0;
  REQUIRE(cuMemPoolSetAttribute(pool, CU_MEMPOOL_ATTR_RELEASE_THRESHOLD, &threshold) == CUDA_SUCCESS);
  REQUIRE(cuMemPoolTrimTo(pool, 0) == CUDA_SUCCESS);
  CHECK(cuCtxDestroy_v2(second) == CUDA_SUCCESS);
}

TEST_CASE("CUDA copies bytes between devices", "[cuda][multi-device]") {
  auto *const first = createContext(0);
  auto *const second = createContext(1);
  std::vector<uint8_t> input(4096);
  for (size_t index = 0; index < input.size(); ++index)
    input[index] = static_cast<uint8_t>((index * 7) + 3);

  REQUIRE(cuCtxSetCurrent(first) == CUDA_SUCCESS);
  CUdeviceptr source = 0;
  REQUIRE(cuMemAlloc_v2(&source, input.size()) == CUDA_SUCCESS);
  REQUIRE(cuMemcpyHtoD_v2(source, input.data(), input.size()) == CUDA_SUCCESS);
  REQUIRE(cuCtxSetCurrent(second) == CUDA_SUCCESS);
  CUdeviceptr destination = 0;
  REQUIRE(cuMemAlloc_v2(&destination, input.size()) == CUDA_SUCCESS);
  REQUIRE(cuMemcpyPeer(destination, second, source, first, input.size()) == CUDA_SUCCESS);

  std::vector<uint8_t> output(input.size());
  REQUIRE(cuMemcpyDtoH_v2(output.data(), destination, output.size()) == CUDA_SUCCESS);
  CHECK(output == input);
  CHECK(cuMemcpyPeer(destination, nullptr, source, first, input.size()) == CUDA_ERROR_INVALID_CONTEXT);

  REQUIRE(cuMemFree_v2(destination) == CUDA_SUCCESS);
  REQUIRE(cuCtxSetCurrent(first) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(source) == CUDA_SUCCESS);
  CHECK(cuCtxDestroy_v2(second) == CUDA_SUCCESS);
  CHECK(cuCtxDestroy_v2(first) == CUDA_SUCCESS);
}

TEST_CASE("CUDA runtime routes calls to the selected device", "[cuda][multi-device]") {
  int count = 0;
  REQUIRE(cudaGetDeviceCount(&count) == cudaSuccess);
  CHECK(count == 2);
  CHECK(cudaSetDevice(2) == cudaErrorInvalidDevice);
  CHECK(cudaSetDevice(-1) == cudaErrorInvalidDevice);

  REQUIRE(cudaSetDevice(1) == cudaSuccess);
  int device = -1;
  REQUIRE(cudaGetDevice(&device) == cudaSuccess);
  CHECK(device == 1);
  void *remote = nullptr;
  REQUIRE(cudaMalloc(&remote, 256) == cudaSuccess);
  cudaPointerAttributes attributes{};
  REQUIRE(cudaPointerGetAttributes(&attributes, remote) == cudaSuccess);
  CHECK(attributes.device == 1);

  REQUIRE(cudaSetDevice(0) == cudaSuccess);
  REQUIRE(cudaGetDevice(&device) == cudaSuccess);
  CHECK(device == 0);
  void *local = nullptr;
  REQUIRE(cudaMalloc(&local, 256) == cudaSuccess);
  REQUIRE(cudaPointerGetAttributes(&attributes, local) == cudaSuccess);
  CHECK(attributes.device == 0);

  CHECK(cudaDeviceDisablePeerAccess(1) == cudaErrorPeerAccessNotEnabled);
  REQUIRE(cudaDeviceEnablePeerAccess(1, 0) == cudaSuccess);
  CHECK(cudaDeviceEnablePeerAccess(1, 0) == cudaErrorPeerAccessAlreadyEnabled);
  CHECK(cudaDeviceEnablePeerAccess(0, 0) == cudaErrorInvalidDevice);
  int can = 0;
  REQUIRE(cudaDeviceCanAccessPeer(&can, 0, 1) == cudaSuccess);
  CHECK(can == 1);

  const std::vector<uint8_t> input(256, 0x5a);
  REQUIRE(cudaMemcpy(local, input.data(), input.size(), cudaMemcpyHostToDevice) == cudaSuccess);
  REQUIRE(cudaMemcpyPeer(remote, 1, local, 0, input.size()) == cudaSuccess);
  std::vector<uint8_t> output(input.size());
  REQUIRE(cudaMemcpy(output.data(), remote, output.size(), cudaMemcpyDeviceToHost) == cudaSuccess);
  CHECK(output == input);
  REQUIRE(cudaDeviceDisablePeerAccess(1) == cudaSuccess);
  CHECK(cudaFree(local) == cudaSuccess);
  CHECK(cudaFree(remote) == cudaSuccess);
}

TEST_CASE("CUDA runtime keeps a device for each thread", "[cuda][multi-device]") {
  const auto device = [] {
    int ordinal = -1;
    CHECK(cudaGetDevice(&ordinal) == cudaSuccess);
    return ordinal;
  };
  const auto elsewhere = [&] {
    int ordinal = -1;
    std::thread([&] { ordinal = device(); }).join();
    return ordinal;
  };
  REQUIRE(cudaSetDevice(1) == cudaSuccess);
  CHECK(device() == 1);
  CHECK(elsewhere() == 0);

  int order[2] = {1, 0};
  REQUIRE(cudaSetValidDevices(order, 2) == cudaSuccess);
  CHECK(device() == 1);
  CHECK(elsewhere() == 1);
  std::thread([&] {
    void *pointer = nullptr;
    REQUIRE(cudaMalloc(&pointer, 64) == cudaSuccess);
    CHECK(device() == 1);
    CHECK(cudaFree(pointer) == cudaSuccess);
  }).join();

  REQUIRE(cudaSetValidDevices(nullptr, 0) == cudaSuccess);
  CHECK(device() == 0);
  CHECK(elsewhere() == 0);
}

TEST_CASE("CUDA limits visible devices to CUDA_VISIBLE_DEVICES", "[cuda][multi-device]") {
  SECTION("selects a single device by ordinal") {
    const gemstone_test::Environment env("CUDA_VISIBLE_DEVICES", "1");
    int count = 0;
    REQUIRE(cuDeviceGetCount(&count) == CUDA_SUCCESS);
    CHECK(count == 1);
    CUdevice device = -1;
    REQUIRE(cuDeviceGet(&device, 0) == CUDA_SUCCESS);
    CHECK(device == 0);
    CHECK(cuDeviceGet(&device, 1) == CUDA_ERROR_INVALID_DEVICE);
    CUuuid uuid{};
    REQUIRE(cuDeviceGetUuid_v2(&uuid, 0) == CUDA_SUCCESS);
    const auto expected = gemstone::deviceUuid(1);
    CHECK(std::memcmp(uuid.bytes, expected.data(), expected.size()) == 0);
  }

  SECTION("keeps the order given by the environment") {
    const gemstone_test::Environment env("CUDA_VISIBLE_DEVICES", "1,0");
    int count = 0;
    REQUIRE(cuDeviceGetCount(&count) == CUDA_SUCCESS);
    CHECK(count == 2);
    CUuuid firstUuid{};
    CUuuid secondUuid{};
    REQUIRE(cuDeviceGetUuid_v2(&firstUuid, 0) == CUDA_SUCCESS);
    REQUIRE(cuDeviceGetUuid_v2(&secondUuid, 1) == CUDA_SUCCESS);
    const auto expectedFirst = gemstone::deviceUuid(1);
    const auto expectedSecond = gemstone::deviceUuid(0);
    CHECK(std::memcmp(firstUuid.bytes, expectedFirst.data(), expectedFirst.size()) == 0);
    CHECK(std::memcmp(secondUuid.bytes, expectedSecond.data(), expectedSecond.size()) == 0);
  }

  SECTION("hides all devices with -1") {
    const gemstone_test::Environment env("CUDA_VISIBLE_DEVICES", "-1");
    CHECK(cuInit(0) == CUDA_ERROR_NO_DEVICE);
    int count = -1;
    REQUIRE(cuDeviceGetCount(&count) == CUDA_SUCCESS);
    CHECK(count == 0);
    int runtimeCount = -1;
    CHECK(cudaGetDeviceCount(&runtimeCount) == cudaErrorNoDevice);
    CHECK(runtimeCount == 0);
    CUdevice device = -1;
    CHECK(cuDeviceGet(&device, 0) == CUDA_ERROR_INVALID_DEVICE);
  }

#ifndef _WIN32
  SECTION("hides all devices with empty string") {
    const gemstone_test::Environment env("CUDA_VISIBLE_DEVICES", "");
    CHECK(cuInit(0) == CUDA_ERROR_NO_DEVICE);
    int count = -1;
    REQUIRE(cuDeviceGetCount(&count) == CUDA_SUCCESS);
    CHECK(count == 0);
  }
#endif

  SECTION("stops at first invalid entry") {
    const gemstone_test::Environment env("CUDA_VISIBLE_DEVICES", "0,invalid,1");
    int count = 0;
    REQUIRE(cuDeviceGetCount(&count) == CUDA_SUCCESS);
    CHECK(count == 1);
    CUuuid uuid{};
    REQUIRE(cuDeviceGetUuid_v2(&uuid, 0) == CUDA_SUCCESS);
    const auto expected = gemstone::deviceUuid(0);
    CHECK(std::memcmp(uuid.bytes, expected.data(), expected.size()) == 0);
  }

  SECTION("stops at out of range ordinal") {
    const gemstone_test::Environment env("CUDA_VISIBLE_DEVICES", "1,99,0");
    int count = 0;
    REQUIRE(cuDeviceGetCount(&count) == CUDA_SUCCESS);
    CHECK(count == 1);
    CUuuid uuid{};
    REQUIRE(cuDeviceGetUuid_v2(&uuid, 0) == CUDA_SUCCESS);
    const auto expected = gemstone::deviceUuid(1);
    CHECK(std::memcmp(uuid.bytes, expected.data(), expected.size()) == 0);
  }

  SECTION("selects device by UUID") {
    const auto uuidStr = gemstone::deviceHsaUuid(1);
    const gemstone_test::Environment env("CUDA_VISIBLE_DEVICES", uuidStr.c_str());
    int count = 0;
    REQUIRE(cuDeviceGetCount(&count) == CUDA_SUCCESS);
    CHECK(count == 1);
    CUuuid uuid{};
    REQUIRE(cuDeviceGetUuid_v2(&uuid, 0) == CUDA_SUCCESS);
    const auto expected = gemstone::deviceUuid(1);
    CHECK(std::memcmp(uuid.bytes, expected.data(), expected.size()) == 0);
  }
}

TEST_CASE("CUDA pool reuse that cannot charge the device leaves the block in the pool", "[cuda][multi-device]") {
  const gemstone_test::Environment preset(gemstone::environment::Device, "GeForce GTX 980");
  auto *const first = createContext(0);
  auto *const second = createContext(1);

  CUmemLocation location{};
  location.type = CU_MEM_LOCATION_TYPE_DEVICE;
  CUmemoryPool pool = nullptr;
  REQUIRE(cuMemGetDefaultMemPool(&pool, &location, CU_MEM_ALLOCATION_TYPE_PINNED) == CUDA_SUCCESS);
  uint64_t threshold = UINT64_MAX;
  REQUIRE(cuMemPoolSetAttribute(pool, CU_MEMPOOL_ATTR_RELEASE_THRESHOLD, &threshold) == CUDA_SUCCESS);

  REQUIRE(cuCtxSetCurrent(first) == CUDA_SUCCESS);
  size_t available = 0;
  size_t total = 0;
  REQUIRE(cuMemGetInfo_v2(&available, &total) == CUDA_SUCCESS);
  const size_t size = available;
  REQUIRE(size > 4096);
  CUdeviceptr block = 0;
  REQUIRE(cuMemAllocAsync(&block, size, nullptr) == CUDA_SUCCESS);
  REQUIRE(cuMemFreeAsync(block, nullptr) == CUDA_SUCCESS);
  REQUIRE(cuCtxSynchronize() == CUDA_SUCCESS);

  REQUIRE(cuCtxSetCurrent(second) == CUDA_SUCCESS);
  CUdeviceptr filler = 0;
  REQUIRE(cuMemAlloc_v2(&filler, 4096) == CUDA_SUCCESS);
  CUdeviceptr reused = 0;
  CHECK(cuMemAllocAsync(&reused, size, nullptr) == CUDA_ERROR_OUT_OF_MEMORY);
  int ordinal = -1;
  REQUIRE(cuPointerGetAttribute(&ordinal, CU_POINTER_ATTRIBUTE_DEVICE_ORDINAL, block) == CUDA_SUCCESS);
  CHECK(ordinal == 0);

  REQUIRE(cuCtxSetCurrent(first) == CUDA_SUCCESS);
  CUdeviceptr again = 0;
  const auto status = cuMemAllocAsync(&again, size, nullptr);
  CHECK(status == CUDA_SUCCESS);
  CHECK(again == block);
  if (status == CUDA_SUCCESS) {
    REQUIRE(cuMemFreeAsync(again, nullptr) == CUDA_SUCCESS);
    REQUIRE(cuCtxSynchronize() == CUDA_SUCCESS);
  }
  REQUIRE(cuCtxSetCurrent(second) == CUDA_SUCCESS);
  REQUIRE(cuMemFree_v2(filler) == CUDA_SUCCESS);
  threshold = 0;
  REQUIRE(cuMemPoolSetAttribute(pool, CU_MEMPOOL_ATTR_RELEASE_THRESHOLD, &threshold) == CUDA_SUCCESS);
  REQUIRE(cuMemPoolTrimTo(pool, 0) == CUDA_SUCCESS);
  CHECK(cuCtxDestroy_v2(second) == CUDA_SUCCESS);
  CHECK(cuCtxDestroy_v2(first) == CUDA_SUCCESS);
}

TEST_CASE("runtime integrity handshake digests every visible device in ordinal order", "[cuda][multi-device]") {
  constexpr std::array<unsigned char, 16> handshakeId{0xd4, 0x08, 0x20, 0x55, 0xbd, 0xe6, 0x70, 0x4b,
                                                      0x8d, 0x34, 0xba, 0x12, 0x3c, 0x66, 0xe1, 0xf2};
  constexpr std::array<unsigned char, 16> runtimeId{0x6b, 0xd5, 0xfb, 0x6c, 0x5b, 0xf4, 0xe7, 0x4a,
                                                    0x89, 0x87, 0xd9, 0x39, 0x12, 0xfd, 0x9d, 0xf9};
  constexpr uint32_t computedRevision = 12092;
  constexpr uint64_t seconds = 1798000000;
  REQUIRE(cuInit(0) == CUDA_SUCCESS);
  const void *handshake = nullptr;
  const void *runtime = nullptr;
  REQUIRE(cuGetExportTable(&handshake, reinterpret_cast<const CUuuid *>(handshakeId.data())) == CUDA_SUCCESS);
  REQUIRE(cuGetExportTable(&runtime, reinterpret_cast<const CUuuid *>(runtimeId.data())) == CUDA_SUCCESS);
  using Check = CUresult (*)(uint32_t, uint64_t, uint64_t *);
  const Check check = static_cast<const Check *>(handshake)[1];
  int version = 0;
  REQUIRE(cuDriverGetVersion(&version) == CUDA_SUCCESS);

  const auto digest = [&](std::span<const gemstone::cuda::CudartHandshakeDevice> devices) {
    std::array<uint64_t, 2> expected{};
    gemstone::cuda::cudartHandshakeTransform({.driverVersion = static_cast<uint32_t>(version),
                                              .version = computedRevision,
                                              .currentProcess = gemstone::platform::processId(),
                                              .currentThread = gemstone::platform::currentThreadId(),
                                              .cudartTable = runtime,
                                              .handshakeTable = handshake,
                                              .handshakeFunction = reinterpret_cast<const void *>(check),
                                              .unixSeconds = seconds},
                                             devices, reinterpret_cast<uint8_t *>(expected.data()));
    return expected;
  };
  const auto answer = [&] {
    std::array<uint64_t, 2> answered{};
    REQUIRE(check(computedRevision, seconds, answered.data()) == CUDA_SUCCESS);
    return answered;
  };

  SECTION("digests both devices of the default configuration") {
    const auto identities = visibleIdentities();
    REQUIRE(identities.size() == 2);
    CHECK(answer() == digest(identities));
  }
  SECTION("digests both devices after the thread switches device") {
    const auto identities = visibleIdentities();
    REQUIRE(identities.size() == 2);
    REQUIRE(cudaSetDevice(1) == cudaSuccess);
    CHECK(answer() == digest(identities));
    CHECK(cudaSetDevice(0) == cudaSuccess);
  }
  SECTION("digests only the visible device") {
    const gemstone_test::Environment visible("CUDA_VISIBLE_DEVICES", "1");
    const auto identities = visibleIdentities();
    REQUIRE(identities.size() == 1);
    CHECK(answer() == digest(identities));
  }
  SECTION("digests the visible devices in the order the environment gives") {
    const gemstone_test::Environment order("CUDA_VISIBLE_DEVICES", "1,0");
    const auto identities = visibleIdentities();
    REQUIRE(identities.size() == 2);
    CHECK(answer() == digest(identities));
  }
}
