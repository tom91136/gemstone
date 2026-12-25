#include <cstddef>
#include <cstdint>
#include <string>

#ifdef __linux__
  #include <fcntl.h>
  #include <unistd.h>

  #include <sys/mman.h>
#endif

#include <catch2/catch_test_macros.hpp>
#include <cuda.h>
#include <cuda_runtime.h>

#include <gemstone/test_support.hpp>
#include <gemstone/vulkan_producer.hpp>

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

CUresult importMemory(CUexternalMemory *memory, int descriptor, size_t size,
                      CUexternalMemoryHandleType type = CU_EXTERNAL_MEMORY_HANDLE_TYPE_OPAQUE_FD) {
  CUDA_EXTERNAL_MEMORY_HANDLE_DESC desc{};
  desc.type = type;
  desc.handle.fd = descriptor;
  desc.size = size;
  return cuImportExternalMemory(memory, &desc);
}

CUresult mapBuffer(CUdeviceptr *address, CUexternalMemory memory, size_t offset, size_t size, unsigned flags = 0) {
  CUDA_EXTERNAL_MEMORY_BUFFER_DESC desc{};
  desc.offset = offset;
  desc.size = size;
  desc.flags = flags;
  return cuExternalMemoryGetMappedBuffer(address, memory, &desc);
}

CUresult importSemaphore(CUexternalSemaphore *semaphore, int descriptor, int type, unsigned flags = 0) {
  CUDA_EXTERNAL_SEMAPHORE_HANDLE_DESC desc{};
  desc.type = static_cast<CUexternalSemaphoreHandleType>(type);
  desc.handle.fd = descriptor;
  desc.flags = flags;
  return cuImportExternalSemaphore(semaphore, &desc);
}

CUresult signal(CUexternalSemaphore semaphore, CUstream stream, uint64_t value = 0, unsigned flags = 0) {
  CUDA_EXTERNAL_SEMAPHORE_SIGNAL_PARAMS params{};
  params.params.fence.value = value;
  params.flags = flags;
  return cuSignalExternalSemaphoresAsync(&semaphore, &params, 1, stream);
}

CUresult wait(CUexternalSemaphore semaphore, CUstream stream, uint64_t value = 0) {
  CUDA_EXTERNAL_SEMAPHORE_WAIT_PARAMS params{};
  params.params.fence.value = value;
  return cuWaitExternalSemaphoresAsync(&semaphore, &params, 1, stream);
}

} // namespace

TEST_CASE("CUDA rejects invalid external handle arguments", "[cuda][external]") {
  Context const context;
  constexpr int absentDescriptor = 9999;
  CUexternalMemory memory = nullptr;
  CHECK(importMemory(nullptr, absentDescriptor, Size) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuImportExternalMemory(&memory, nullptr) == CUDA_ERROR_INVALID_VALUE);
  CHECK(importMemory(&memory, absentDescriptor, Size, static_cast<CUexternalMemoryHandleType>(0)) == CUDA_ERROR_INVALID_VALUE);
  CHECK(importMemory(&memory, absentDescriptor, Size, CU_EXTERNAL_MEMORY_HANDLE_TYPE_D3D12_HEAP) == CUDA_ERROR_NOT_SUPPORTED);
  CHECK(importMemory(&memory, absentDescriptor, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(memory == nullptr);

  CUdeviceptr address = 0;
  CHECK(mapBuffer(&address, memory, 0, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(mapBuffer(&address, memory, 0, 16, 1) == CUDA_ERROR_INVALID_VALUE);
  CHECK(mapBuffer(nullptr, memory, 0, 16) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuExternalMemoryGetMappedBuffer(&address, memory, nullptr) == CUDA_ERROR_INVALID_VALUE);
  CHECK(mapBuffer(&address, memory, 0, 16) == CUDA_ERROR_INVALID_HANDLE);
  CHECK(address == 0);
  CUmipmappedArray mipmap = nullptr;
  const CUDA_EXTERNAL_MEMORY_MIPMAPPED_ARRAY_DESC levels{};
  CHECK(cuExternalMemoryGetMappedMipmappedArray(nullptr, memory, &levels) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuExternalMemoryGetMappedMipmappedArray(&mipmap, memory, nullptr) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuExternalMemoryGetMappedMipmappedArray(&mipmap, memory, &levels) == CUDA_ERROR_INVALID_HANDLE);
  CHECK(mipmap == nullptr);
  CHECK(cuDestroyExternalMemory(memory) == CUDA_ERROR_INVALID_HANDLE);

  CUexternalSemaphore semaphore = nullptr;
  constexpr int opaque = CU_EXTERNAL_SEMAPHORE_HANDLE_TYPE_OPAQUE_FD;
  CHECK(importSemaphore(nullptr, absentDescriptor, opaque) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuImportExternalSemaphore(&semaphore, nullptr) == CUDA_ERROR_INVALID_VALUE);
  CHECK(importSemaphore(&semaphore, absentDescriptor, 0) == CUDA_ERROR_INVALID_VALUE);
  CHECK(importSemaphore(&semaphore, absentDescriptor, CU_EXTERNAL_SEMAPHORE_HANDLE_TYPE_D3D12_FENCE) == CUDA_ERROR_NOT_SUPPORTED);
  CHECK(importSemaphore(&semaphore, absentDescriptor, opaque, 1) == CUDA_ERROR_INVALID_VALUE);
  CHECK(semaphore == nullptr);

  const CUDA_EXTERNAL_SEMAPHORE_SIGNAL_PARAMS signals{};
  CHECK(cuSignalExternalSemaphoresAsync(&semaphore, &signals, 0, nullptr) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuSignalExternalSemaphoresAsync(nullptr, &signals, 1, nullptr) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuSignalExternalSemaphoresAsync(&semaphore, nullptr, 1, nullptr) == CUDA_ERROR_INVALID_VALUE);
  CHECK(signal(semaphore, nullptr, 1, 0x80) == CUDA_ERROR_INVALID_VALUE);
  CHECK(signal(semaphore, nullptr, 1) == CUDA_ERROR_INVALID_HANDLE);
  const CUDA_EXTERNAL_SEMAPHORE_WAIT_PARAMS waits{};
  CHECK(cuWaitExternalSemaphoresAsync(&semaphore, &waits, 0, nullptr) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuWaitExternalSemaphoresAsync(nullptr, &waits, 1, nullptr) == CUDA_ERROR_INVALID_VALUE);
  CHECK(cuWaitExternalSemaphoresAsync(&semaphore, nullptr, 1, nullptr) == CUDA_ERROR_INVALID_VALUE);
  CHECK(wait(semaphore, nullptr, 1) == CUDA_ERROR_INVALID_HANDLE);
  CHECK(cuDestroyExternalSemaphore(semaphore) == CUDA_ERROR_INVALID_HANDLE);
}

#ifdef __linux__
namespace {

constexpr uint64_t Short = 20'000'000;

bool isOpen(int descriptor) { return fcntl(descriptor, F_GETFD) != -1; }

uint32_t word(CUdeviceptr address) {
  uint32_t value = 0;
  REQUIRE(cuMemcpyDtoH(&value, address, sizeof(value)) == CUDA_SUCCESS);
  return value;
}

void setWord(CUdeviceptr address, uint32_t value) { REQUIRE(cuMemcpyHtoD(address, &value, sizeof(value)) == CUDA_SUCCESS); }

} // namespace

TEST_CASE("CUDA maps memory exported by Vulkan", "[cuda][external]") {
  Context const context;
  gemstone_test::VulkanProducer producer;
  auto *const exported = producer.allocate(Size);
  auto *const words = producer.words(exported);
  words[0] = 7;
  constexpr size_t offset = 4100;
  words[offset / sizeof(uint32_t)] = 8;

  const int descriptor = producer.descriptor(exported);
  CUexternalMemory memory = nullptr;
  REQUIRE(importMemory(&memory, descriptor, Size) == CUDA_SUCCESS);
  REQUIRE_FALSE(isOpen(descriptor));

  CUdeviceptr whole = 0;
  CUdeviceptr part = 0;
  REQUIRE(mapBuffer(&whole, memory, 0, Size) == CUDA_SUCCESS);
  REQUIRE(mapBuffer(&part, memory, offset, 64) == CUDA_SUCCESS);
  REQUIRE(whole != part);
  REQUIRE(word(whole) == 7);
  REQUIRE(word(part) == 8);
  setWord(whole, 9);
  REQUIRE(words[0] == 9);
  words[0] = 10;
  REQUIRE(word(whole) == 10);
  setWord(part, 12);
  REQUIRE(word(whole + offset) == 12);
  REQUIRE(words[offset / sizeof(uint32_t)] == 12);

  CUdeviceptr base = 0;
  size_t extent = 0;
  REQUIRE(cuMemGetAddressRange(&base, &extent, part) == CUDA_SUCCESS);
  REQUIRE(base == part);
  REQUIRE(extent == 64);
  CUmemorytype type{};
  REQUIRE(cuPointerGetAttribute(&type, CU_POINTER_ATTRIBUTE_MEMORY_TYPE, whole) == CUDA_SUCCESS);
  REQUIRE(type == CU_MEMORYTYPE_DEVICE);

  words[0] = 11;
  gemstone_test::kernelExchange(fixture, whole, 11, 4, 13);
  REQUIRE(words[1] == 13);

  REQUIRE(cuMemFree(part) == CUDA_SUCCESS);
  REQUIRE(cuMemFree(part) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(cuDestroyExternalMemory(memory) == CUDA_SUCCESS);
  REQUIRE(word(whole) == 11);
  REQUIRE(cuMemFree(whole) == CUDA_SUCCESS);
}

TEST_CASE("CUDA and Vulkan signal each other through timeline semaphores", "[cuda][external]") {
  Context const context;
  gemstone_test::VulkanProducer producer;
  auto *const timeline = producer.semaphore(VK_SEMAPHORE_TYPE_TIMELINE);

  for (const int type : {CU_EXTERNAL_SEMAPHORE_HANDLE_TYPE_TIMELINE_SEMAPHORE_FD, CU_EXTERNAL_SEMAPHORE_HANDLE_TYPE_OPAQUE_FD}) {
    const uint64_t first = producer.counter(timeline) + 1;
    const int descriptor = producer.descriptor(timeline);
    CUexternalSemaphore semaphore = nullptr;
    REQUIRE(importSemaphore(&semaphore, descriptor, type) == CUDA_SUCCESS);
    REQUIRE_FALSE(isOpen(descriptor));
    CUstream stream = nullptr;
    REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);
    REQUIRE(wait(semaphore, stream, first) == CUDA_SUCCESS);
    REQUIRE(signal(semaphore, stream, first + 1) == CUDA_SUCCESS);
    REQUIRE(producer.wait(timeline, first + 1, Short) == VK_TIMEOUT);
    REQUIRE(cuStreamQuery(stream) == CUDA_ERROR_NOT_READY);
    producer.signal(timeline, first);
    REQUIRE(producer.wait(timeline, first + 1, gemstone_test::VulkanProducer::Limit) == VK_SUCCESS);
    REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
    REQUIRE(cuStreamDestroy(stream) == CUDA_SUCCESS);
    REQUIRE(cuDestroyExternalSemaphore(semaphore) == CUDA_SUCCESS);
  }
}

TEST_CASE("CUDA and Vulkan signal each other through binary semaphores", "[cuda][external]") {
  Context const context;
  gemstone_test::VulkanProducer producer;
  auto *const toCuda = producer.semaphore(VK_SEMAPHORE_TYPE_BINARY);
  auto *const toVulkan = producer.semaphore(VK_SEMAPHORE_TYPE_BINARY);
  CUexternalSemaphore waited = nullptr;
  CUexternalSemaphore signalled = nullptr;
  REQUIRE(importSemaphore(&waited, producer.descriptor(toCuda), CU_EXTERNAL_SEMAPHORE_HANDLE_TYPE_OPAQUE_FD) == CUDA_SUCCESS);
  REQUIRE(importSemaphore(&signalled, producer.descriptor(toVulkan), CU_EXTERNAL_SEMAPHORE_HANDLE_TYPE_OPAQUE_FD) == CUDA_SUCCESS);
  CUstream stream = nullptr;
  REQUIRE(cuStreamCreate(&stream, 0) == CUDA_SUCCESS);

  for (int round = 0; round < 2; ++round) {
    REQUIRE(wait(waited, stream) == CUDA_SUCCESS);
    REQUIRE(signal(signalled, stream) == CUDA_SUCCESS);
    REQUIRE(cuStreamQuery(stream) == CUDA_ERROR_NOT_READY);
    producer.signal(toCuda);
    auto *const fence = producer.wait(toVulkan);
    REQUIRE(producer.completed(fence, gemstone_test::VulkanProducer::Limit) == VK_SUCCESS);
    REQUIRE(cuStreamSynchronize(stream) == CUDA_SUCCESS);
  }

  REQUIRE(cuStreamDestroy(stream) == CUDA_SUCCESS);
  REQUIRE(cuDestroyExternalSemaphore(waited) == CUDA_SUCCESS);
  REQUIRE(cuDestroyExternalSemaphore(signalled) == CUDA_SUCCESS);
}

TEST_CASE("CUDA refuses external handles that cannot be imported", "[cuda][external]") {
  Context const context;
  gemstone_test::VulkanProducer producer;
  auto *const exported = producer.allocate(Size);
  const int descriptor = producer.descriptor(exported);
  const int counter = producer.descriptor(producer.semaphore(VK_SEMAPHORE_TYPE_TIMELINE));
  const int foreign = memfd_create("foreign", 0);
  REQUIRE(foreign >= 0);

  CUexternalMemory memory = nullptr;
  REQUIRE(importMemory(&memory, 9999, Size) == CUDA_ERROR_UNKNOWN);
  REQUIRE(importMemory(&memory, foreign, Size) == CUDA_ERROR_UNKNOWN);
  REQUIRE(importMemory(&memory, counter, Size) == CUDA_ERROR_UNKNOWN);
  REQUIRE(isOpen(descriptor));
  REQUIRE(isOpen(foreign));

  REQUIRE(importMemory(&memory, descriptor, Size * 2) == CUDA_SUCCESS);
  CUdeviceptr address = 0;
  REQUIRE(mapBuffer(&address, memory, 0, Size * 2) == CUDA_ERROR_INVALID_VALUE);
  REQUIRE(mapBuffer(&address, memory, Size, 4096) == CUDA_ERROR_INVALID_VALUE);
  CUmipmappedArray mipmap = nullptr;
  const CUDA_EXTERNAL_MEMORY_MIPMAPPED_ARRAY_DESC levels{};
  REQUIRE(cuExternalMemoryGetMappedMipmappedArray(&mipmap, memory, &levels) == CUDA_ERROR_NOT_SUPPORTED);
  REQUIRE(cuDestroyExternalMemory(memory) == CUDA_SUCCESS);
  REQUIRE(cuDestroyExternalMemory(memory) == CUDA_ERROR_INVALID_HANDLE);
  REQUIRE(mapBuffer(&address, memory, 0, 16) == CUDA_ERROR_INVALID_HANDLE);

  CUexternalSemaphore semaphore = nullptr;
  constexpr int opaque = CU_EXTERNAL_SEMAPHORE_HANDLE_TYPE_OPAQUE_FD;
  REQUIRE(importSemaphore(&semaphore, 9999, opaque) == CUDA_ERROR_UNKNOWN);
  REQUIRE(importSemaphore(&semaphore, foreign, opaque) == CUDA_ERROR_UNKNOWN);
  REQUIRE(isOpen(counter));

  REQUIRE(importSemaphore(&semaphore, counter, CU_EXTERNAL_SEMAPHORE_HANDLE_TYPE_TIMELINE_SEMAPHORE_FD) == CUDA_SUCCESS);
  REQUIRE(cuDestroyExternalSemaphore(semaphore) == CUDA_SUCCESS);
  REQUIRE(cuDestroyExternalSemaphore(semaphore) == CUDA_ERROR_INVALID_HANDLE);
  REQUIRE(signal(semaphore, nullptr, 1) == CUDA_ERROR_INVALID_HANDLE);
  REQUIRE(close(foreign) == 0);
}

TEST_CASE("CUDA runtime imports external memory and semaphores", "[cuda][external]") {
  gemstone_test::VulkanProducer producer;
  auto *const exported = producer.allocate(Size);
  auto *const words = producer.words(exported);
  words[0] = 7;
  auto *const timeline = producer.semaphore(VK_SEMAPHORE_TYPE_TIMELINE);

  cudaExternalMemoryHandleDesc memoryDesc{};
  memoryDesc.type = cudaExternalMemoryHandleTypeOpaqueFd;
  memoryDesc.handle.fd = producer.descriptor(exported);
  memoryDesc.size = Size;
  cudaExternalMemory_t memory = nullptr;
  REQUIRE(cudaImportExternalMemory(&memory, &memoryDesc) == cudaSuccess);
  cudaExternalMemoryBufferDesc bufferDesc{};
  bufferDesc.size = Size;
  void *address = nullptr;
  REQUIRE(cudaExternalMemoryGetMappedBuffer(&address, memory, &bufferDesc) == cudaSuccess);
  uint32_t value = 0;
  REQUIRE(cudaMemcpy(&value, address, sizeof(value), cudaMemcpyDeviceToHost) == cudaSuccess);
  REQUIRE(value == 7);

  cudaExternalSemaphoreHandleDesc semaphoreDesc{};
  semaphoreDesc.type = cudaExternalSemaphoreHandleTypeTimelineSemaphoreFd;
  semaphoreDesc.handle.fd = producer.descriptor(timeline);
  cudaExternalSemaphore_t semaphore = nullptr;
  REQUIRE(cudaImportExternalSemaphore(&semaphore, &semaphoreDesc) == cudaSuccess);
  cudaExternalSemaphoreWaitParams waitParams{};
  waitParams.params.fence.value = 1;
  cudaExternalSemaphoreSignalParams signalParams{};
  signalParams.params.fence.value = 2;
  REQUIRE(cudaWaitExternalSemaphoresAsync(&semaphore, &waitParams, 1, nullptr) == cudaSuccess);
  REQUIRE(cudaSignalExternalSemaphoresAsync(&semaphore, &signalParams, 1, nullptr) == cudaSuccess);
  producer.signal(timeline, 1);
  REQUIRE(producer.wait(timeline, 2, gemstone_test::VulkanProducer::Limit) == VK_SUCCESS);
  REQUIRE(cudaDeviceSynchronize() == cudaSuccess);

  REQUIRE(cudaDestroyExternalSemaphore(semaphore) == cudaSuccess);
  REQUIRE(cudaFree(address) == cudaSuccess);
  REQUIRE(cudaDestroyExternalMemory(memory) == cudaSuccess);
}
#else
TEST_CASE("CUDA imports no external handle without shareable memory", "[cuda][external]") {
  Context const context;
  constexpr int absentDescriptor = 9999;
  CUexternalMemory memory = nullptr;
  CHECK(importMemory(&memory, absentDescriptor, Size) == CUDA_ERROR_NOT_SUPPORTED);
  CHECK(memory == nullptr);
  CUexternalSemaphore semaphore = nullptr;
  for (const int type : {CU_EXTERNAL_SEMAPHORE_HANDLE_TYPE_TIMELINE_SEMAPHORE_FD, CU_EXTERNAL_SEMAPHORE_HANDLE_TYPE_OPAQUE_FD})
    CHECK(importSemaphore(&semaphore, absentDescriptor, type) == CUDA_ERROR_NOT_SUPPORTED);
  CHECK(semaphore == nullptr);
}

TEST_CASE("CUDA runtime imports no external handle without shareable memory", "[cuda][external]") {
  constexpr int absentDescriptor = 9999;
  cudaExternalMemoryHandleDesc memoryDesc{};
  memoryDesc.type = cudaExternalMemoryHandleTypeOpaqueFd;
  memoryDesc.handle.fd = absentDescriptor;
  memoryDesc.size = Size;
  cudaExternalMemory_t memory = nullptr;
  CHECK(cudaImportExternalMemory(&memory, &memoryDesc) == cudaErrorNotSupported);
  CHECK(memory == nullptr);
  cudaExternalSemaphoreHandleDesc semaphoreDesc{};
  semaphoreDesc.type = cudaExternalSemaphoreHandleTypeTimelineSemaphoreFd;
  semaphoreDesc.handle.fd = absentDescriptor;
  cudaExternalSemaphore_t semaphore = nullptr;
  CHECK(cudaImportExternalSemaphore(&semaphore, &semaphoreDesc) == cudaErrorNotSupported);
  CHECK(semaphore == nullptr);
}
#endif
