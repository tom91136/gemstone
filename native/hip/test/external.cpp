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

#ifdef __linux__
namespace {

constexpr size_t Size = size_t{2} << 20;
constexpr uint64_t Short = 20'000'000;

bool isOpen(int descriptor) { return fcntl(descriptor, F_GETFD) != -1; }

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
  REQUIRE((importMemory(nullptr, descriptor, Size) == hipErrorInvalidValue));
  REQUIRE((hipImportExternalMemory(&memory, nullptr) == hipErrorInvalidValue));
  REQUIRE((importMemory(&memory, descriptor, Size, static_cast<hipExternalMemoryHandleType>(0)) == hipErrorInvalidValue));
  REQUIRE((importMemory(&memory, descriptor, Size, hipExternalMemoryHandleTypeD3D12Heap) == hipErrorNotSupported));
  REQUIRE((importMemory(&memory, descriptor, 0) == hipErrorInvalidValue));
  REQUIRE((importMemory(&memory, 9999, Size) == hipErrorUnknown));
  REQUIRE((importMemory(&memory, foreign, Size) == hipErrorUnknown));
  REQUIRE((importMemory(&memory, counter, Size) == hipErrorUnknown));
  REQUIRE(isOpen(descriptor));

  REQUIRE((importMemory(&memory, descriptor, Size * 2) == hipSuccess));
  void *address = nullptr;
  REQUIRE((mapBuffer(&address, memory, Size, 4096) == hipErrorInvalidValue));
  REQUIRE((mapBuffer(&address, memory, 0, 0) == hipErrorInvalidValue));
  REQUIRE((mapBuffer(&address, memory, 0, 16, 1) == hipErrorInvalidValue));
  REQUIRE((mapBuffer(nullptr, memory, 0, 16) == hipErrorInvalidValue));
  hipMipmappedArray_t mipmap = nullptr;
  const hipExternalMemoryMipmappedArrayDesc levels{};
  REQUIRE((hipExternalMemoryGetMappedMipmappedArray(&mipmap, memory, &levels) == hipErrorNotSupported));
  REQUIRE((hipDestroyExternalMemory(memory) == hipSuccess));
  REQUIRE((hipDestroyExternalMemory(memory) == hipErrorInvalidHandle));
  REQUIRE((mapBuffer(&address, memory, 0, 16) == hipErrorInvalidHandle));

  hipExternalSemaphore_t semaphore = nullptr;
  constexpr int opaque = hipExternalSemaphoreHandleTypeOpaqueFd;
  REQUIRE((importSemaphore(nullptr, counter, opaque) == hipErrorInvalidValue));
  REQUIRE((importSemaphore(&semaphore, counter, 0) == hipErrorInvalidValue));
  REQUIRE((importSemaphore(&semaphore, counter, hipExternalSemaphoreHandleTypeD3D12Fence) == hipErrorNotSupported));
  REQUIRE((importSemaphore(&semaphore, counter, opaque, 1) == hipErrorInvalidValue));
  REQUIRE((importSemaphore(&semaphore, 9999, opaque) == hipErrorUnknown));
  REQUIRE((importSemaphore(&semaphore, foreign, opaque) == hipErrorUnknown));
  REQUIRE((importSemaphore(&semaphore, counter, opaque) == hipSuccess));
  const hipExternalSemaphoreSignalParams params{};
  REQUIRE((hipSignalExternalSemaphoresAsync(&semaphore, &params, 0, nullptr) == hipErrorInvalidValue));
  REQUIRE((hipSignalExternalSemaphoresAsync(nullptr, &params, 1, nullptr) == hipErrorInvalidValue));
  REQUIRE((signal(semaphore, nullptr, 1, 0x80) == hipErrorInvalidValue));
  REQUIRE((hipDestroyExternalSemaphore(semaphore) == hipSuccess));
  REQUIRE((hipDestroyExternalSemaphore(semaphore) == hipErrorInvalidHandle));
  REQUIRE((close(foreign) == 0));
}
#endif
