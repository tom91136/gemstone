#include <cstddef>
#include <cstdint>

#ifdef __linux__
  #include <fcntl.h>
  #include <unistd.h>

  #include <sys/mman.h>
#endif

#include <catch2/catch_test_macros.hpp>
#include <hip/hip_runtime_api.h>

#include <gemstone/vulkan_producer.hpp>

#include "../../rpc/test/rpc_fixture.hpp"
#include "kernel_exchange.hpp"

namespace {

constexpr size_t Size = size_t{2} << 20;

hipError_t importMemory(hipExternalMemory_t *memory, int descriptor, size_t size,
                        hipExternalMemoryHandleType type = hipExternalMemoryHandleTypeOpaqueFd) {
  hipExternalMemoryHandleDesc desc{};
  desc.type = type;
  desc.handle.fd = descriptor;
  desc.size = size;
  return hipImportExternalMemory(memory, &desc);
}

hipError_t mapBuffer(void **address, hipExternalMemory_t memory, size_t offset, size_t size, unsigned flags = 0) {
  hipExternalMemoryBufferDesc desc{};
  desc.offset = offset;
  desc.size = size;
  desc.flags = flags;
  return hipExternalMemoryGetMappedBuffer(address, memory, &desc);
}

hipError_t importSemaphore(hipExternalSemaphore_t *semaphore, int descriptor, int type, unsigned flags = 0) {
  hipExternalSemaphoreHandleDesc desc{};
  desc.type = static_cast<hipExternalSemaphoreHandleType>(type);
  desc.handle.fd = descriptor;
  desc.flags = flags;
  return hipImportExternalSemaphore(semaphore, &desc);
}

hipError_t signal(hipExternalSemaphore_t semaphore, hipStream_t stream, uint64_t value = 0, unsigned flags = 0) {
  hipExternalSemaphoreSignalParams params{};
  params.params.fence.value = value;
  params.flags = flags;
  return hipSignalExternalSemaphoresAsync(&semaphore, &params, 1, stream);
}

hipError_t wait(hipExternalSemaphore_t semaphore, hipStream_t stream, uint64_t value = 0) {
  hipExternalSemaphoreWaitParams params{};
  params.params.fence.value = value;
  return hipWaitExternalSemaphoresAsync(&semaphore, &params, 1, stream);
}

} // namespace

TEST_CASE("HIP rejects invalid external handle arguments", "[hip][external]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  REQUIRE((hipInit(0) == hipSuccess));
  constexpr int unused = 9999;
  hipExternalMemory_t memory = nullptr;
  CHECK((importMemory(nullptr, unused, Size) == hipErrorInvalidValue));
  CHECK((hipImportExternalMemory(&memory, nullptr) == hipErrorInvalidValue));
  CHECK((importMemory(&memory, unused, Size, static_cast<hipExternalMemoryHandleType>(0)) == hipErrorInvalidValue));
  CHECK((importMemory(&memory, unused, Size, hipExternalMemoryHandleTypeD3D12Heap) == hipErrorNotSupported));
  CHECK((importMemory(&memory, unused, 0) == hipErrorInvalidValue));
  CHECK((memory == nullptr));

  void *address = nullptr;
  CHECK((mapBuffer(&address, memory, 0, 0) == hipErrorInvalidValue));
  CHECK((mapBuffer(&address, memory, 0, 16, 1) == hipErrorInvalidValue));
  CHECK((mapBuffer(nullptr, memory, 0, 16) == hipErrorInvalidValue));
  CHECK((hipExternalMemoryGetMappedBuffer(&address, memory, nullptr) == hipErrorInvalidValue));
  CHECK((mapBuffer(&address, memory, 0, 16) == hipErrorInvalidHandle));
  CHECK((address == nullptr));
  hipMipmappedArray_t mipmap = nullptr;
  const hipExternalMemoryMipmappedArrayDesc levels{};
  CHECK((hipExternalMemoryGetMappedMipmappedArray(nullptr, memory, &levels) == hipErrorInvalidValue));
  CHECK((hipExternalMemoryGetMappedMipmappedArray(&mipmap, memory, nullptr) == hipErrorInvalidValue));
  CHECK((hipExternalMemoryGetMappedMipmappedArray(&mipmap, memory, &levels) == hipErrorInvalidHandle));
  CHECK((mipmap == nullptr));
  CHECK((hipDestroyExternalMemory(memory) == hipErrorInvalidHandle));

  hipExternalSemaphore_t semaphore = nullptr;
  constexpr int opaque = hipExternalSemaphoreHandleTypeOpaqueFd;
  CHECK((importSemaphore(nullptr, unused, opaque) == hipErrorInvalidValue));
  CHECK((hipImportExternalSemaphore(&semaphore, nullptr) == hipErrorInvalidValue));
  CHECK((importSemaphore(&semaphore, unused, 0) == hipErrorInvalidValue));
  CHECK((importSemaphore(&semaphore, unused, hipExternalSemaphoreHandleTypeD3D12Fence) == hipErrorNotSupported));
  CHECK((importSemaphore(&semaphore, unused, opaque, 1) == hipErrorInvalidValue));
  CHECK((semaphore == nullptr));

  const hipExternalSemaphoreSignalParams signals{};
  CHECK((hipSignalExternalSemaphoresAsync(&semaphore, &signals, 0, nullptr) == hipErrorInvalidValue));
  CHECK((hipSignalExternalSemaphoresAsync(nullptr, &signals, 1, nullptr) == hipErrorInvalidValue));
  CHECK((hipSignalExternalSemaphoresAsync(&semaphore, nullptr, 1, nullptr) == hipErrorInvalidValue));
  CHECK((signal(semaphore, nullptr, 1, 0x80) == hipErrorInvalidValue));
  CHECK((signal(semaphore, nullptr, 1) == hipErrorInvalidHandle));
  const hipExternalSemaphoreWaitParams waits{};
  CHECK((hipWaitExternalSemaphoresAsync(&semaphore, &waits, 0, nullptr) == hipErrorInvalidValue));
  CHECK((hipWaitExternalSemaphoresAsync(nullptr, &waits, 1, nullptr) == hipErrorInvalidValue));
  CHECK((hipWaitExternalSemaphoresAsync(&semaphore, nullptr, 1, nullptr) == hipErrorInvalidValue));
  CHECK((wait(semaphore, nullptr, 1) == hipErrorInvalidHandle));
  CHECK((hipDestroyExternalSemaphore(semaphore) == hipErrorInvalidHandle));
}

#ifdef __linux__
namespace {

constexpr uint64_t Short = 20'000'000;

bool isOpen(int descriptor) { return fcntl(descriptor, F_GETFD) != -1; }

uint32_t word(const void *address) {
  uint32_t value = 0;
  REQUIRE((hipMemcpy(&value, address, sizeof(value), hipMemcpyDeviceToHost) == hipSuccess));
  return value;
}

void setWord(void *address, uint32_t value) { REQUIRE((hipMemcpy(address, &value, sizeof(value), hipMemcpyHostToDevice) == hipSuccess)); }

} // namespace

TEST_CASE("HIP maps memory exported by Vulkan", "[hip][external]") {
  gemstone_test::RpcFixture fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  gemstone_test::describeKernel(fixture);
  REQUIRE((hipInit(0) == hipSuccess));
  gemstone_test::VulkanProducer producer;
  auto *const exported = producer.allocate(Size);
  auto *const words = producer.words(exported);
  words[0] = 7;
  constexpr size_t offset = 4100;
  words[offset / sizeof(uint32_t)] = 8;

  const int descriptor = producer.descriptor(exported);
  hipExternalMemory_t memory = nullptr;
  REQUIRE((importMemory(&memory, descriptor, Size) == hipSuccess));
  REQUIRE_FALSE(isOpen(descriptor));

  void *whole = nullptr;
  void *part = nullptr;
  REQUIRE((mapBuffer(&whole, memory, 0, Size) == hipSuccess));
  REQUIRE((mapBuffer(&part, memory, offset, 64) == hipSuccess));
  REQUIRE((whole != part));
  REQUIRE((word(whole) == 7));
  REQUIRE((word(part) == 8));
  setWord(whole, 9);
  REQUIRE(words[0] == 9);
  words[0] = 10;
  REQUIRE((word(whole) == 10));
  setWord(part, 12);
  REQUIRE(words[offset / sizeof(uint32_t)] == 12);

  words[0] = 11;
  auto *const shared = static_cast<uint32_t *>(whole);
  gemstone_test::kernelExchange(fixture, shared, 11, shared + 1, 13);
  REQUIRE(words[1] == 13);

  REQUIRE((hipFree(part) == hipSuccess));
  REQUIRE((hipFree(part) == hipErrorInvalidDevicePointer));
  REQUIRE((hipDestroyExternalMemory(memory) == hipSuccess));
  REQUIRE((word(whole) == 11));
  REQUIRE((hipFree(whole) == hipSuccess));
}

TEST_CASE("HIP and Vulkan signal each other through exported semaphores", "[hip][external]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  REQUIRE((hipInit(0) == hipSuccess));
  gemstone_test::VulkanProducer producer;
  auto *const timeline = producer.semaphore(VK_SEMAPHORE_TYPE_TIMELINE);
  auto *const toHip = producer.semaphore(VK_SEMAPHORE_TYPE_BINARY);
  auto *const toVulkan = producer.semaphore(VK_SEMAPHORE_TYPE_BINARY);
  hipExternalSemaphore_t counter = nullptr;
  hipExternalSemaphore_t waited = nullptr;
  hipExternalSemaphore_t signalled = nullptr;
  REQUIRE((importSemaphore(&counter, producer.descriptor(timeline), hipExternalSemaphoreHandleTypeTimelineSemaphoreFd) == hipSuccess));
  REQUIRE((importSemaphore(&waited, producer.descriptor(toHip), hipExternalSemaphoreHandleTypeOpaqueFd) == hipSuccess));
  REQUIRE((importSemaphore(&signalled, producer.descriptor(toVulkan), hipExternalSemaphoreHandleTypeOpaqueFd) == hipSuccess));
  hipStream_t stream = nullptr;
  REQUIRE((hipStreamCreate(&stream) == hipSuccess));

  REQUIRE((wait(counter, stream, 1) == hipSuccess));
  REQUIRE((signal(counter, stream, 2) == hipSuccess));
  REQUIRE(producer.wait(timeline, 2, Short) == VK_TIMEOUT);
  REQUIRE((hipStreamQuery(stream) == hipErrorNotReady));
  producer.signal(timeline, 1);
  REQUIRE(producer.wait(timeline, 2, gemstone_test::VulkanProducer::Limit) == VK_SUCCESS);
  REQUIRE((hipStreamSynchronize(stream) == hipSuccess));

  REQUIRE((wait(waited, stream) == hipSuccess));
  REQUIRE((signal(signalled, stream) == hipSuccess));
  REQUIRE((hipStreamQuery(stream) == hipErrorNotReady));
  producer.signal(toHip);
  auto *const fence = producer.wait(toVulkan);
  REQUIRE(producer.completed(fence, gemstone_test::VulkanProducer::Limit) == VK_SUCCESS);
  REQUIRE((hipStreamSynchronize(stream) == hipSuccess));

  REQUIRE((hipStreamDestroy(stream) == hipSuccess));
  REQUIRE((hipDestroyExternalSemaphore(counter) == hipSuccess));
  REQUIRE((hipDestroyExternalSemaphore(waited) == hipSuccess));
  REQUIRE((hipDestroyExternalSemaphore(signalled) == hipSuccess));
}

TEST_CASE("HIP refuses external handles that cannot be imported", "[hip][external]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  REQUIRE((hipInit(0) == hipSuccess));
  gemstone_test::VulkanProducer producer;
  auto *const exported = producer.allocate(Size);
  const int descriptor = producer.descriptor(exported);
  const int counter = producer.descriptor(producer.semaphore(VK_SEMAPHORE_TYPE_TIMELINE));
  const int foreign = memfd_create("foreign", 0);
  REQUIRE((foreign >= 0));

  hipExternalMemory_t memory = nullptr;
  REQUIRE((importMemory(&memory, 9999, Size) == hipErrorUnknown));
  REQUIRE((importMemory(&memory, foreign, Size) == hipErrorUnknown));
  REQUIRE((importMemory(&memory, counter, Size) == hipErrorUnknown));
  REQUIRE(isOpen(descriptor));

  REQUIRE((importMemory(&memory, descriptor, Size * 2) == hipSuccess));
  void *address = nullptr;
  REQUIRE((mapBuffer(&address, memory, Size, 4096) == hipErrorInvalidValue));
  hipMipmappedArray_t mipmap = nullptr;
  const hipExternalMemoryMipmappedArrayDesc levels{};
  REQUIRE((hipExternalMemoryGetMappedMipmappedArray(&mipmap, memory, &levels) == hipErrorNotSupported));
  REQUIRE((hipDestroyExternalMemory(memory) == hipSuccess));
  REQUIRE((hipDestroyExternalMemory(memory) == hipErrorInvalidHandle));
  REQUIRE((mapBuffer(&address, memory, 0, 16) == hipErrorInvalidHandle));

  hipExternalSemaphore_t semaphore = nullptr;
  constexpr int opaque = hipExternalSemaphoreHandleTypeOpaqueFd;
  REQUIRE((importSemaphore(&semaphore, 9999, opaque) == hipErrorUnknown));
  REQUIRE((importSemaphore(&semaphore, foreign, opaque) == hipErrorUnknown));
  REQUIRE((importSemaphore(&semaphore, counter, opaque) == hipSuccess));
  REQUIRE((hipDestroyExternalSemaphore(semaphore) == hipSuccess));
  REQUIRE((hipDestroyExternalSemaphore(semaphore) == hipErrorInvalidHandle));
  REQUIRE((close(foreign) == 0));
}
#else
TEST_CASE("HIP imports no external handle without shareable memory", "[hip][external]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  REQUIRE((hipInit(0) == hipSuccess));
  constexpr int unused = 9999;
  hipExternalMemory_t memory = nullptr;
  CHECK((importMemory(&memory, unused, Size) == hipErrorNotSupported));
  CHECK((memory == nullptr));
  hipExternalSemaphore_t semaphore = nullptr;
  for (const int type : {hipExternalSemaphoreHandleTypeTimelineSemaphoreFd, hipExternalSemaphoreHandleTypeOpaqueFd})
    CHECK((importSemaphore(&semaphore, unused, type) == hipErrorNotSupported));
  CHECK((semaphore == nullptr));
}
#endif
