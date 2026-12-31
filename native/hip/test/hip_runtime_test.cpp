#include <algorithm>
#include <array>
#include <atomic>
#include <bit>
#include <chrono>
#include <csignal>
#include <cstdint>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <filesystem>
#include <fstream>
#include <ios>
#include <limits>
#include <memory>
#include <string>
#include <thread>
#include <utility>
#include <vector>

#include <elf.h>

#include <catch2/catch_test_macros.hpp>
#include <hip/hip_ext.h>
#include <hip/hip_runtime_api.h>

#include <gemstone/amd_device.hpp>
#include <gemstone/bytes.hpp>
#include <gemstone/child_test.hpp>
#include <gemstone/hsa/device_model.hpp>
#include <gemstone/hsa/target.hpp>
#include <gemstone/platform.hpp>
#include <gemstone/test_support.hpp>

#include "../../generated/rpc/gemstone_execution_rpc.hpp"
#include "../../hsa/test/code_object_fixture.hpp"
#include "../../rpc/test/queued_lifetime.hpp"
#include "../../rpc/test/rpc_fixture.hpp"
#include "offload_bundle.hpp"
#include <environment_keys.hpp>

namespace {

// hip_runtime_api.h spells these sentinels as C-style casts
void *const LaunchParamBufferPointer = std::bit_cast<void *>(uintptr_t{0x01});
void *const LaunchParamBufferSize = std::bit_cast<void *>(uintptr_t{0x02});
void *const LaunchParamEnd = std::bit_cast<void *>(uintptr_t{0x03});

TEST_CASE("HIP legacy device properties symbol", "[hip]") {
  using LegacyProperties = hipError_t (*)(void *, int);
  const auto images = gemstone::platform::loadedImages();
  const auto shim = std::find_if(images.begin(), images.end(), [](const std::string &image) {
    return std::filesystem::path(image).filename().string().contains("amdhip64");
  });
  REQUIRE((shim != images.end()));
  auto *const library = gemstone::platform::openLibrary(*shim);
  REQUIRE((library != gemstone::platform::InvalidLibrary));
  const auto query = reinterpret_cast<LegacyProperties>(gemstone::platform::librarySymbol(library, "hipGetDeviceProperties"));
  REQUIRE((query != nullptr));
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "gfx1036");
  std::array<unsigned char, 792> properties{};
  REQUIRE((query(properties.data(), 0) == hipSuccess));
  const auto word = [&](size_t offset) {
    int value = 0;
    std::memcpy(&value, properties.data() + offset, sizeof(value));
    return value;
  };
  REQUIRE((std::strcmp(reinterpret_cast<const char *>(properties.data()), "Gemstone gfx1036") == 0));
  REQUIRE((word(276) == 32));                                              // warpSize in the unversioned HIP ABI
  REQUIRE((std::cmp_equal(word(336), gemstone::hsa::EmulatedProcessors))); // multiProcessorCount
  REQUIRE((word(392) == 1036));                                            // gcnArch
  {
    const gemstone_test::Environment gfx90a(gemstone::environment::TargetArch, "gfx90a");
    REQUIRE((query(properties.data(), 0) == hipSuccess));
    REQUIRE((word(392) == 910)); // gcnArch: 9.0.10
    REQUIRE((std::strcmp(reinterpret_cast<const char *>(properties.data() + 396), "gfx90a:sramecc+:xnack-") == 0));
  }
  REQUIRE((word(656) == 1));       // cooperativeLaunch
  REQUIRE((word(356) & (1 << 7))); // arch.hasDoubles
  REQUIRE((word(356) & (1 << 5))); // arch.hasGlobalInt64Atomics
  const gemstone_test::Environment paging(gemstone::environment::SystemPagingOn, "1");
  REQUIRE((query(properties.data(), 0) == hipSuccess));
  REQUIRE((word(784) == 1)); // pageableMemoryAccess in Polyregion's 792-byte ABI
  hipDeviceProp_tR0600 current{};
  REQUIRE((hipGetDevicePropertiesR0600(&current, 0) == hipSuccess));
  REQUIRE((current.warpSize == 32));
  int warpSize = 0;
  REQUIRE((hipDeviceGetAttribute(&warpSize, hipDeviceAttributeWarpSize, 0) == hipSuccess));
  REQUIRE((warpSize == 32));
  REQUIRE((current.pageableMemoryAccess == 1));
  REQUIRE((current.managedMemory == 1));
  REQUIRE((current.concurrentManagedAccess == 1));
  REQUIRE((current.hostNativeAtomicSupported == 1));
  REQUIRE((word(772) == current.managedMemory));
  REQUIRE((word(780) == current.concurrentManagedAccess));
}

TEST_CASE("HIP reports the memory of a target's reference card and none without one", "[hip]") {
  const auto memory = [](const char *name) {
    const gemstone_test::Environment target(gemstone::environment::TargetArch, name);
    int bus = -1;
    int l2 = -1;
    REQUIRE((hipDeviceGetAttribute(&bus, hipDeviceAttributeMemoryBusWidth, 0) == hipSuccess));
    REQUIRE((hipDeviceGetAttribute(&l2, hipDeviceAttributeL2CacheSize, 0) == hipSuccess));
    hipDeviceProp_tR0600 properties{};
    REQUIRE((hipGetDevicePropertiesR0600(&properties, 0) == hipSuccess));
    CHECK((properties.memoryBusWidth == bus));
    CHECK((properties.l2CacheSize == l2));
    return std::pair{bus, l2};
  };
  CHECK((memory("gfx1201") == std::pair{256, 8 * 1024 * 1024}));
  CHECK((memory("gfx1036") == std::pair{128, 256 * 1024}));
  CHECK((memory("gfx900") == std::pair{0, 0}));
}

TEST_CASE("HIP wave size follows the selected processor", "[hip]") {
  for (const auto &[target, expected] : std::array<std::pair<const char *, int>, 6>{
           {{"gfx900", 64}, {"gfx90a", 64}, {"gfx1036", 32}, {"gfx1200", 32}, {"gfx1250", 32}, {"gfx1251", 32}}}) {
    const gemstone_test::Environment selected(gemstone::environment::TargetArch, target);
    INFO(target);
    int width = 0;
    REQUIRE((hipDeviceGetAttribute(&width, hipDeviceAttributeWarpSize, 0) == hipSuccess));
    CHECK((width == expected));
    hipDeviceProp_tR0600 properties{};
    REQUIRE((hipGetDevicePropertiesR0600(&properties, 0) == hipSuccess));
    CHECK((properties.warpSize == expected));
  }
}

TEST_CASE("HIP device reports the shared memory opt-in limit", "[hip]") {
  hipDeviceProp_tR0600 properties{};
  REQUIRE((hipGetDevicePropertiesR0600(&properties, 0) == hipSuccess));
  CHECK((properties.sharedMemPerBlockOptin == gemstone::hsa::GroupMemoryBytes));
  int optin = 0;
  REQUIRE((hipDeviceGetAttribute(&optin, hipDeviceAttributeSharedMemPerBlockOptin, 0) == hipSuccess));
  CHECK((std::cmp_equal(optin, gemstone::hsa::GroupMemoryBytes)));
}

TEST_CASE("HIP refuses a device attribute it does not model", "[hip]") {
  const auto unmodelled = {hipDeviceAttributeTccDriver, hipDeviceAttributeCudaCompatibleEnd};
  for (const auto attribute : unmodelled) {
    int value = -1;
    INFO(static_cast<int>(attribute));
    CHECK((hipDeviceGetAttribute(&value, attribute, 0) == hipErrorInvalidValue));
    CHECK((value == -1));
    CHECK((hipGetLastError() == hipErrorInvalidValue));
  }
}

TEST_CASE("HIP answers the attributes that follow from the device model", "[hip]") {
  for (const auto *name : {"gfx1030", "gfx1036", "gfx906"}) {
    const gemstone_test::Environment target(gemstone::environment::TargetArch, name);
    INFO(name);
    const auto attribute = [](hipDeviceAttribute_t which) {
      int value = -1;
      CHECK((hipDeviceGetAttribute(&value, which, 0) == hipSuccess));
      return value;
    };
    hipDeviceProp_tR0600 properties{};
    REQUIRE((hipGetDevicePropertiesR0600(&properties, 0) == hipSuccess));
    const auto model = gemstone::hsa::deviceModel();
    const auto preset = gemstone::amd_device::preset();
    const int chip = preset && preset->pci ? static_cast<int>(preset->pci->deviceId) : 0;

    CHECK((properties.memoryPoolsSupported == 1));
    CHECK((attribute(hipDeviceAttributeMemoryPoolsSupported) == properties.memoryPoolsSupported));
    CHECK((std::cmp_equal(attribute(hipDeviceAttributeMemoryPoolSupportedHandleTypes), properties.memoryPoolSupportedHandleTypes)));
    CHECK((properties.maxBlocksPerMultiProcessor == properties.maxThreadsPerMultiProcessor / properties.warpSize));
    CHECK((attribute(hipDeviceAttributeMaxBlocksPerMultiProcessor) == properties.maxBlocksPerMultiProcessor));
    CHECK((properties.persistingL2CacheMaxSize == properties.l2CacheSize));
    CHECK((attribute(hipDeviceAttributePersistingL2CacheMaxSize) == properties.persistingL2CacheMaxSize));
    CHECK((std::cmp_equal(properties.sharedMemPerMultiprocessor, properties.maxSharedMemoryPerMultiProcessor)));
    CHECK((std::cmp_equal(attribute(hipDeviceAttributeSharedMemPerMultiprocessor), properties.sharedMemPerMultiprocessor)));
    CHECK((std::cmp_equal(attribute(hipDeviceAttributePhysicalMultiProcessorCount), model.computeUnits)));
    CHECK((attribute(hipDeviceAttributeNumberOfXccs) == 1));
    CHECK((attribute(hipDeviceAttributePciChipId) == chip));
    CHECK((attribute(hipDeviceAttributeDirectManagedMemAccessFromHost) == properties.directManagedMemAccessFromHost));
    CHECK((attribute(hipDeviceAttributeCooperativeMultiDeviceLaunch) == properties.cooperativeMultiDeviceLaunch));
  }
}

TEST_CASE("HIP lists its unimplemented entry points beside the library", "[hip]") {
  const auto images = gemstone::platform::loadedImages();
  const auto shim = std::find_if(images.begin(), images.end(), [](const std::string &image) {
    return std::filesystem::path(image).filename().string().contains("amdhip64");
  });
  REQUIRE((shim != images.end()));
  std::ifstream list(*shim + ".stubs");
  REQUIRE((list.is_open()));
  std::vector<std::string> stubs;
  for (std::string name; std::getline(list, name);)
    stubs.push_back(name);
  const auto listed = [&](const char *name) { return std::find(stubs.begin(), stubs.end(), name) != stubs.end(); };
  CHECK((listed("hipGetFuncBySymbol")));
  CHECK((listed("hipApiName")));
  CHECK_FALSE(listed("hipMalloc"));
  CHECK_FALSE(listed("hipDeviceGetAttribute"));
  auto *const library = gemstone::platform::openLibrary(*shim);
  REQUIRE((library != gemstone::platform::InvalidLibrary));
  for (const auto &name : stubs) {
    INFO(name);
    CHECK((gemstone::platform::librarySymbol(library, name) != nullptr));
  }
}

TEST_CASE("HIP module function lookups of a missing symbol report it not found", "[hip]") {
  // gfx1036 (ROCm 7.1.1): hipModuleGetFunction of a name the loaded code object lacks returns hipErrorNotFound, which
  // hipGetLastError then reports too.
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  const auto image = gemstone::hsa::test::codeObjectFixture(1, true, true);
  hipModule_t module = nullptr;
  REQUIRE((hipModuleLoadData(&module, image.data()) == hipSuccess));
  hipFunction_t function = nullptr;
  CHECK((hipModuleGetFunction(&function, module, "absent") == hipErrorNotFound));
  CHECK((function == nullptr));
  CHECK((hipGetLastError() == hipErrorNotFound));
  REQUIRE((hipModuleGetFunction(&function, module, "add") == hipSuccess));
  REQUIRE((hipModuleUnload(module) == hipSuccess));
}

TEST_CASE("HIP primary context can be pushed", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  REQUIRE((hipInit(0) == hipSuccess));
  hipCtx_t context = nullptr;
  REQUIRE((hipDevicePrimaryCtxRetain(&context, 0) == hipSuccess));
  REQUIRE((context != nullptr));
  REQUIRE((hipCtxPushCurrent(context) == hipSuccess));
  hipCtx_t popped = nullptr;
  REQUIRE((hipCtxPopCurrent(&popped) == hipSuccess));
  REQUIRE((popped == context));
  REQUIRE((hipDevicePrimaryCtxRelease(0) == hipSuccess));
}

TEST_CASE("HIP stream priority range is reported", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  REQUIRE((hipInit(0) == hipSuccess));
  int least = 0;
  int greatest = 0;
  REQUIRE((hipDeviceGetStreamPriorityRange(&least, &greatest) == hipSuccess));
  CHECK((least == 1));
  CHECK((greatest == -1));
  CHECK((hipDeviceGetStreamPriorityRange(nullptr, nullptr) == hipSuccess));
  hipStream_t stream = nullptr;
  REQUIRE((hipStreamCreateWithPriority(&stream, 0, greatest) == hipSuccess));
  int reported = 0;
  REQUIRE((hipStreamGetPriority(stream, &reported) == hipSuccess));
  CHECK((reported == greatest));
  REQUIRE((hipStreamDestroy(stream) == hipSuccess));
}

TEST_CASE("HIP stream callback reports completed work", "[hip]") {
  hipStream_t stream = nullptr;
  REQUIRE((hipStreamCreate(&stream) == hipSuccess));
  int calls = 0;
  REQUIRE(
      (hipStreamAddCallback(
           stream, [](hipStream_t, hipError_t status, void *data) { *static_cast<int *>(data) = status == hipSuccess ? 1 : -1; }, &calls, 0)
       == hipSuccess));
  REQUIRE((hipStreamSynchronize(stream) == hipSuccess));
  REQUIRE((calls == 1));
  REQUIRE((hipStreamDestroy(stream) == hipSuccess));
}

TEST_CASE("HIP stream destroy returns before its queued work finishes", "[hip][stream]") {
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "gfx1036");
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  hipStream_t stream = nullptr;
  REQUIRE((hipStreamCreate(&stream) == hipSuccess));
  struct Gate {
    std::atomic_bool open{false};
    std::atomic_bool finished{false};
  } gate;
  REQUIRE((hipStreamAddCallback(
               stream,
               [](hipStream_t, hipError_t, void *data) {
                 auto &state = *static_cast<Gate *>(data);
                 const auto deadline = std::chrono::steady_clock::now() + gemstone_test::scaled(std::chrono::seconds(5));
                 while (!state.open && std::chrono::steady_clock::now() < deadline)
                   std::this_thread::sleep_for(std::chrono::milliseconds(1));
                 state.finished = true;
               },
               &gate, 0)
           == hipSuccess));
  CHECK((hipStreamDestroy(stream) == hipSuccess));
  CHECK_FALSE(gate.finished);
  gate.open = true;
  CHECK((hipDeviceSynchronize() == hipSuccess));
  CHECK(gate.finished);
}

TEST_CASE("HIP event elapsed time covers the work between the records", "[hip]") {
  hipStream_t stream = nullptr;
  hipEvent_t start = nullptr;
  hipEvent_t stop = nullptr;
  hipEvent_t untimed = nullptr;
  REQUIRE((hipStreamCreate(&stream) == hipSuccess));
  REQUIRE((hipEventCreate(&start) == hipSuccess));
  REQUIRE((hipEventCreate(&stop) == hipSuccess));
  REQUIRE((hipEventCreateWithFlags(&untimed, hipEventDisableTiming) == hipSuccess));
  float elapsed = -1;
  CHECK((hipEventElapsedTime(&elapsed, start, stop) == hipErrorInvalidHandle));

  REQUIRE((hipEventRecord(start, stream) == hipSuccess));
  REQUIRE((hipStreamAddCallback(
               stream, [](hipStream_t, hipError_t, void *) { std::this_thread::sleep_for(std::chrono::milliseconds(150)); }, nullptr, 0)
           == hipSuccess));
  REQUIRE((hipEventRecord(stop, stream) == hipSuccess));
  REQUIRE((hipEventRecord(untimed, stream) == hipSuccess));
  CHECK((hipEventElapsedTime(&elapsed, start, stop) == hipErrorNotReady));
  REQUIRE((hipEventSynchronize(untimed) == hipSuccess));

  REQUIRE((hipEventElapsedTime(&elapsed, start, stop) == hipSuccess));
  CHECK((elapsed >= 140.0F));
  CHECK((elapsed < 5000.0F));
  CHECK((hipEventElapsedTime(&elapsed, start, untimed) == hipErrorInvalidHandle));
  CHECK((hipEventElapsedTime(&elapsed, untimed, stop) == hipErrorInvalidHandle));
  CHECK((hipEventElapsedTime(nullptr, start, stop) == hipErrorInvalidValue));

  REQUIRE((hipEventDestroy(start) == hipSuccess));
  REQUIRE((hipEventDestroy(stop) == hipSuccess));
  REQUIRE((hipEventDestroy(untimed) == hipSuccess));
  REQUIRE((hipStreamDestroy(stream) == hipSuccess));
}

TEST_CASE("HIP extended module launch records the events it is given", "[hip]") {
  gemstone_test::RpcFixture fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  const auto image = gemstone::hsa::test::codeObjectFixture(1, true, true);
  hipModule_t module{};
  hipFunction_t function{};
  REQUIRE((hipModuleLoadData(&module, image.data()) == hipSuccess));
  REQUIRE((hipModuleGetFunction(&function, module, "add") == hipSuccess));
  void *output = nullptr;
  REQUIRE((hipMalloc(&output, sizeof(uint32_t)) == hipSuccess));
  uint32_t seed = 1;
  void *arguments[] = {&output, &seed};
  hipEvent_t start{};
  hipEvent_t stop{};
  REQUIRE((hipEventCreate(&start) == hipSuccess));
  REQUIRE((hipEventCreate(&stop) == hipSuccess));
  fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = seed});
  REQUIRE((hipExtModuleLaunchKernel(function, 1, 1, 1, 1, 1, 1, 0, nullptr, arguments, nullptr, start, stop, 0) == hipSuccess));
  REQUIRE((hipEventSynchronize(stop) == hipSuccess));
  float elapsed = 0;
  REQUIRE((hipEventElapsedTime(&elapsed, start, stop) == hipSuccess));
  CHECK((elapsed > 0.0F));
  fixture.check();
  REQUIRE((hipEventDestroy(start) == hipSuccess));
  REQUIRE((hipEventDestroy(stop) == hipSuccess));
  REQUIRE((hipFree(output) == hipSuccess));
  REQUIRE((hipModuleUnload(module) == hipSuccess));
}

TEST_CASE("HIP pitched copies outside an allocation are invalid values", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  void *device = nullptr;
  REQUIRE((hipMalloc(&device, 64) == hipSuccess));
  std::vector<uint8_t> host(256, 0xaa);
  CHECK((hipMemcpy2D(device, 16384, host.data(), 8, 4, 2, hipMemcpyHostToDevice) == hipErrorInvalidValue));
  CHECK((hipMemcpy2D(host.data(), 8, device, 16384, 4, 2, hipMemcpyDeviceToHost) == hipErrorInvalidValue));
  std::vector<uint8_t> other(256);
  CHECK((hipMemcpy2D(other.data(), 8, host.data(), 8, 4, 3, hipMemcpyDeviceToDevice) == hipErrorInvalidValue));
  CHECK((hipGetLastError() == hipErrorInvalidValue));
  REQUIRE((hipFree(device) == hipSuccess));
}

TEST_CASE("HIP device writes report out of memory when the server is out of resources", "[hip]") {
  gemstone_test::RpcFixture fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  void *device = nullptr;
  REQUIRE((hipMalloc(&device, 64) == hipSuccess));
  std::vector<uint8_t> host(64, 0xaa);
  fixture.rejectNext(gemstone::execution::operation::WriteAllocationRectangle, gemstone::execution::FailureKind::OutOfResources);
  CHECK((hipMemcpy(device, host.data(), host.size(), hipMemcpyHostToDevice) == hipErrorOutOfMemory));
  CHECK((hipGetLastError() == hipErrorOutOfMemory));
  REQUIRE((hipFree(device) == hipSuccess));
}

TEST_CASE("HIP driver-style asynchronous copies use the stream", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  void *first = nullptr;
  void *second = nullptr;
  REQUIRE((hipMalloc(&first, sizeof(uint32_t)) == hipSuccess));
  REQUIRE((hipMalloc(&second, sizeof(uint32_t)) == hipSuccess));
  hipStream_t stream = nullptr;
  REQUIRE((hipStreamCreate(&stream) == hipSuccess));
  uint32_t input = 42;
  uint32_t output = 0;
  REQUIRE((hipMemcpyHtoDAsync(reinterpret_cast<hipDeviceptr_t>(first), &input, sizeof(input), stream) == hipSuccess));
  REQUIRE((hipMemcpyDtoDAsync(reinterpret_cast<hipDeviceptr_t>(second), reinterpret_cast<hipDeviceptr_t>(first), sizeof(input), stream)
           == hipSuccess));
  REQUIRE((hipMemcpyDtoHAsync(&output, reinterpret_cast<hipDeviceptr_t>(second), sizeof(output), stream) == hipSuccess));
  REQUIRE((output == input));
  REQUIRE((hipStreamDestroy(stream) == hipSuccess));
  REQUIRE((hipFree(second) == hipSuccess));
  REQUIRE((hipFree(first) == hipSuccess));
}

TEST_CASE("HIP device-to-host asynchronous copies into pageable memory complete before returning", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  void *device = nullptr;
  REQUIRE((hipMalloc(&device, sizeof(uint32_t)) == hipSuccess));
  hipStream_t stream = nullptr;
  REQUIRE((hipStreamCreate(&stream) == hipSuccess));
  const uint32_t input = 42;
  REQUIRE((hipMemcpy(device, &input, sizeof(input), hipMemcpyHostToDevice) == hipSuccess));
  uint32_t pageable = 0;
  REQUIRE((hipMemcpyAsync(&pageable, device, sizeof(pageable), hipMemcpyDeviceToHost, stream) == hipSuccess));
  REQUIRE((pageable == input));
  uint32_t *pinned = nullptr;
  REQUIRE((hipHostMalloc(reinterpret_cast<void **>(&pinned), sizeof(uint32_t), 0) == hipSuccess));
  *pinned = 0;
  REQUIRE((hipMemcpyAsync(pinned, device, sizeof(uint32_t), hipMemcpyDeviceToHost, stream) == hipSuccess));
  REQUIRE((hipStreamSynchronize(stream) == hipSuccess));
  REQUIRE((*pinned == input));
  REQUIRE((hipHostFree(pinned) == hipSuccess));
  REQUIRE((hipStreamDestroy(stream) == hipSuccess));
  REQUIRE((hipFree(device) == hipSuccess));
}

TEST_CASE("HIP default-kind asynchronous copies from device into pageable memory complete before returning", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  void *device = nullptr;
  REQUIRE((hipMalloc(&device, sizeof(uint32_t)) == hipSuccess));
  hipStream_t stream = nullptr;
  REQUIRE((hipStreamCreate(&stream) == hipSuccess));
  const uint32_t input = 42;
  REQUIRE((hipMemcpy(device, &input, sizeof(input), hipMemcpyHostToDevice) == hipSuccess));
  uint32_t pageable = 0;
  REQUIRE((hipMemcpyAsync(&pageable, device, sizeof(pageable), hipMemcpyDefault, stream) == hipSuccess));
  REQUIRE((pageable == input));
  REQUIRE((hipStreamDestroy(stream) == hipSuccess));
  REQUIRE((hipFree(device) == hipSuccess));
}

TEST_CASE("HIP 2D device-to-host asynchronous copies into pageable memory complete before returning", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  void *device = nullptr;
  REQUIRE((hipMalloc(&device, 4 * sizeof(uint32_t)) == hipSuccess));
  hipStream_t stream = nullptr;
  REQUIRE((hipStreamCreate(&stream) == hipSuccess));
  const std::array<uint32_t, 4> input{1, 2, 3, 4};
  REQUIRE((hipMemcpy(device, input.data(), sizeof(input), hipMemcpyHostToDevice) == hipSuccess));
  std::array<uint32_t, 6> pageable{};
  REQUIRE((hipMemcpy2DAsync(pageable.data(), 4 * sizeof(uint32_t), device, 2 * sizeof(uint32_t), 2 * sizeof(uint32_t), 2,
                            hipMemcpyDeviceToHost, stream)
           == hipSuccess));
  REQUIRE((pageable == std::array<uint32_t, 6>{1, 2, 0, 0, 3, 4}));
  REQUIRE((hipStreamDestroy(stream) == hipSuccess));
  REQUIRE((hipFree(device) == hipSuccess));
}

namespace {

void hipDelayCallback(hipStream_t, hipError_t, void *flag) {
  std::this_thread::sleep_for(std::chrono::milliseconds(150));
  static_cast<std::atomic<bool> *>(flag)->store(true);
}

} // namespace

namespace {

struct HeldHipStream {
  hipStream_t stream = nullptr;
  std::atomic<bool> open{false};

  static void hold(hipStream_t, hipError_t, void *state) {
    const auto deadline = std::chrono::steady_clock::now() + gemstone_test::scaled(std::chrono::seconds(5));
    while (!static_cast<std::atomic<bool> *>(state)->load() && std::chrono::steady_clock::now() < deadline)
      std::this_thread::sleep_for(std::chrono::milliseconds(1));
  }

  HeldHipStream() {
    REQUIRE((hipStreamCreate(&stream) == hipSuccess));
    REQUIRE((hipStreamAddCallback(stream, hold, &open, 0) == hipSuccess));
  }
  HeldHipStream(const HeldHipStream &) = delete;
  HeldHipStream &operator=(const HeldHipStream &) = delete;
  ~HeldHipStream() {
    open = true;
    CHECK((hipStreamDestroy(stream) == hipSuccess));
  }

  void release() {
    open = true;
    REQUIRE((hipStreamSynchronize(stream) == hipSuccess));
  }
};

std::array<uint8_t, 64> readBack(const void *device) {
  std::array<uint8_t, 64> bytes{};
  REQUIRE((hipMemcpy(bytes.data(), device, bytes.size(), hipMemcpyDeviceToHost) == hipSuccess));
  return bytes;
}

template <class Copy> void overwriteWhileHeld(uint8_t *source, Copy copy) {
  std::fill_n(source, 64, uint8_t{0x11});
  HeldHipStream held;
  REQUIRE((copy(held.stream) == hipSuccess));
  CHECK((hipStreamQuery(held.stream) == hipErrorNotReady));
  std::fill_n(source, 64, uint8_t{0xFF});
  held.release();
}

std::array<uint8_t, 64> filled(uint8_t value) {
  std::array<uint8_t, 64> bytes{};
  bytes.fill(value);
  return bytes;
}

} // namespace

TEST_CASE("HIP 1D asynchronous copies consume pageable memory before returning, as on an RX 6550M", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  void *device = nullptr;
  REQUIRE((hipMalloc(&device, 64) == hipSuccess));
  std::array<uint8_t, 64> source{};
  const auto consumed = [&](auto copy) {
    overwriteWhileHeld(source.data(), copy);
    CHECK((readBack(device) == filled(0x11)));
  };

  consumed([&](hipStream_t stream) { return hipMemcpyAsync(device, source.data(), source.size(), hipMemcpyHostToDevice, stream); });
  consumed([&](hipStream_t stream) { return hipMemcpyAsync(device, source.data(), source.size(), hipMemcpyDefault, stream); });
  consumed([&](hipStream_t stream) {
    return hipMemcpyHtoDAsync(reinterpret_cast<hipDeviceptr_t>(device), source.data(), source.size(), stream);
  });
  CHECK((hipMemcpyHtoDAsync(reinterpret_cast<hipDeviceptr_t>(device), nullptr, 64, nullptr) == hipErrorInvalidValue));
  REQUIRE((hipFree(device) == hipSuccess));
}

TEST_CASE("HIP 1D asynchronous copies read page-locked and managed memory late, as on an RX 6550M", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  void *device = nullptr;
  REQUIRE((hipMalloc(&device, 64) == hipSuccess));
  uint8_t *allocated = nullptr;
  REQUIRE((hipHostMalloc(reinterpret_cast<void **>(&allocated), 64, 0) == hipSuccess));
  std::vector<uint8_t> registered(64);
  REQUIRE((hipHostRegister(registered.data(), registered.size(), 0) == hipSuccess));
  uint8_t *managed = nullptr;
  REQUIRE((hipMallocManaged(reinterpret_cast<void **>(&managed), 64, hipMemAttachGlobal) == hipSuccess));

  for (uint8_t *source : {allocated, registered.data(), managed}) {
    overwriteWhileHeld(source, [&](hipStream_t stream) { return hipMemcpyAsync(device, source, 64, hipMemcpyHostToDevice, stream); });
    CHECK((readBack(device) == filled(0xFF)));
    overwriteWhileHeld(
        source, [&](hipStream_t stream) { return hipMemcpyHtoDAsync(reinterpret_cast<hipDeviceptr_t>(device), source, 64, stream); });
    CHECK((readBack(device) == filled(0xFF)));
  }

  REQUIRE((hipFree(managed) == hipSuccess));
  REQUIRE((hipHostUnregister(registered.data()) == hipSuccess));
  REQUIRE((hipHostFree(allocated) == hipSuccess));
  REQUIRE((hipFree(device) == hipSuccess));
}

TEST_CASE("HIP device-to-host and device-to-device asynchronous copies queue behind the stream", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  void *device = nullptr;
  void *managed = nullptr;
  REQUIRE((hipMalloc(&device, 64) == hipSuccess));
  REQUIRE((hipMallocManaged(&managed, 64) == hipSuccess));
  const auto ones = filled(0x11);
  REQUIRE((hipMemcpy(device, ones.data(), ones.size(), hipMemcpyHostToDevice) == hipSuccess));
  std::fill_n(static_cast<uint8_t *>(managed), 64, uint8_t{0});
  const auto snapshot = [](const void *pointer) {
    std::array<uint8_t, 64> bytes{};
    std::copy_n(static_cast<const uint8_t *>(pointer), bytes.size(), bytes.data());
    return bytes;
  };
  std::array<uint8_t, 64> host{};
  REQUIRE((hipHostRegister(host.data(), host.size(), 0) == hipSuccess));
  {
    HeldHipStream held;
    REQUIRE((hipMemcpyDtoHAsync(host.data(), reinterpret_cast<hipDeviceptr_t>(device), host.size(), held.stream) == hipSuccess));
    REQUIRE((hipMemcpyDtoDAsync(reinterpret_cast<hipDeviceptr_t>(managed), reinterpret_cast<hipDeviceptr_t>(device), 64, held.stream)
             == hipSuccess));
    CHECK((host == filled(0)));
    CHECK((snapshot(managed) == filled(0)));
    held.release();
    CHECK((host == ones));
    CHECK((snapshot(managed) == ones));
  }
  REQUIRE((hipHostUnregister(host.data()) == hipSuccess));
  REQUIRE((hipFree(managed) == hipSuccess));
  REQUIRE((hipFree(device) == hipSuccess));
}

TEST_CASE("HIP 2D and 3D asynchronous copies read pageable memory late, as on an RX 6550M", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  void *device = nullptr;
  REQUIRE((hipMalloc(&device, 64) == hipSuccess));
  const hipChannelFormatDesc format = hipCreateChannelDesc(8, 0, 0, 0, hipChannelFormatKindUnsigned);
  hipArray_t array = nullptr;
  REQUIRE((hipMallocArray(&array, &format, 16, 4, 0) == hipSuccess));
  std::array<uint8_t, 64> source{};
  hipMemcpy3DParms copy{};
  copy.srcPtr = hipPitchedPtr{.ptr = source.data(), .pitch = 16, .xsize = 16, .ysize = 2};
  copy.dstPtr = hipPitchedPtr{.ptr = device, .pitch = 16, .xsize = 16, .ysize = 2};
  copy.extent = hipExtent{.width = 16, .height = 2, .depth = 2};
  copy.kind = hipMemcpyHostToDevice;

  overwriteWhileHeld(source.data(), [&](hipStream_t stream) {
    return hipMemcpy2DAsync(device, 16, source.data(), 16, 16, 4, hipMemcpyHostToDevice, stream);
  });
  CHECK((readBack(device) == filled(0xFF)));
  overwriteWhileHeld(source.data(), [&](hipStream_t stream) { return hipMemcpy3DAsync(&copy, stream); });
  CHECK((readBack(device) == filled(0xFF)));
  overwriteWhileHeld(source.data(), [&](hipStream_t stream) {
    return hipMemcpy2DToArrayAsync(array, 0, 0, source.data(), 16, 16, 4, hipMemcpyHostToDevice, stream);
  });
  std::array<uint8_t, 64> image{};
  REQUIRE((hipMemcpy2DFromArray(image.data(), 16, array, 0, 0, 16, 4, hipMemcpyDeviceToHost) == hipSuccess));
  CHECK((image == filled(0xFF)));

  REQUIRE((hipFreeArray(array) == hipSuccess));
  REQUIRE((hipFree(device) == hipSuccess));
}

TEST_CASE("HIP 3D device-to-host asynchronous copies into pageable memory complete before returning", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  void *device = nullptr;
  REQUIRE((hipMalloc(&device, 8 * sizeof(uint32_t)) == hipSuccess));
  hipStream_t stream = nullptr;
  REQUIRE((hipStreamCreate(&stream) == hipSuccess));
  const std::array<uint32_t, 8> input{1, 2, 3, 4, 5, 6, 7, 8};
  REQUIRE((hipMemcpy(device, input.data(), sizeof(input), hipMemcpyHostToDevice) == hipSuccess));
  std::atomic<bool> delayed{false};
  REQUIRE((hipStreamAddCallback(stream, hipDelayCallback, &delayed, 0) == hipSuccess));
  std::array<uint32_t, 8> pageable{};
  hipMemcpy3DParms copy{};
  copy.srcPtr = hipPitchedPtr{.ptr = device, .pitch = 2 * sizeof(uint32_t), .xsize = 2 * sizeof(uint32_t), .ysize = 2};
  copy.dstPtr = hipPitchedPtr{.ptr = pageable.data(), .pitch = 2 * sizeof(uint32_t), .xsize = 2 * sizeof(uint32_t), .ysize = 2};
  copy.extent = hipExtent{.width = 2 * sizeof(uint32_t), .height = 2, .depth = 2};
  copy.kind = hipMemcpyDeviceToHost;
  REQUIRE((hipMemcpy3DAsync(&copy, stream) == hipSuccess));
  CHECK(delayed.load());
  CHECK(pageable == input);
  REQUIRE((hipStreamSynchronize(stream) == hipSuccess));
  REQUIRE((hipStreamDestroy(stream) == hipSuccess));
  REQUIRE((hipFree(device) == hipSuccess));
}

TEST_CASE("HIP array-to-host 2D asynchronous copies into pageable memory complete before returning", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  const hipChannelFormatDesc channels = hipCreateChannelDesc(32, 0, 0, 0, hipChannelFormatKindUnsigned);
  hipArray_t array = nullptr;
  REQUIRE((hipMallocArray(&array, &channels, 2, 2, 0) == hipSuccess));
  const std::array<uint32_t, 4> input{1, 2, 3, 4};
  REQUIRE(
      (hipMemcpy2DToArray(array, 0, 0, input.data(), 2 * sizeof(uint32_t), 2 * sizeof(uint32_t), 2, hipMemcpyHostToDevice) == hipSuccess));
  hipStream_t stream = nullptr;
  REQUIRE((hipStreamCreate(&stream) == hipSuccess));
  std::atomic<bool> delayed{false};
  REQUIRE((hipStreamAddCallback(stream, hipDelayCallback, &delayed, 0) == hipSuccess));
  std::array<uint32_t, 6> pageable{};
  REQUIRE(
      (hipMemcpy2DFromArrayAsync(pageable.data(), 4 * sizeof(uint32_t), array, 0, 0, 2 * sizeof(uint32_t), 2, hipMemcpyDeviceToHost, stream)
       == hipSuccess));
  CHECK(delayed.load());
  CHECK(pageable == std::array<uint32_t, 6>{1, 2, 0, 0, 3, 4});
  REQUIRE((hipStreamSynchronize(stream) == hipSuccess));
  REQUIRE((hipStreamDestroy(stream) == hipSuccess));
  REQUIRE((hipFreeArray(array) == hipSuccess));
}

TEST_CASE("HIP host-to-host asynchronous copies complete before returning", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  hipStream_t stream = nullptr;
  REQUIRE((hipStreamCreate(&stream) == hipSuccess));
  std::atomic<bool> delayed{false};
  REQUIRE((hipStreamAddCallback(stream, hipDelayCallback, &delayed, 0) == hipSuccess));
  const uint32_t input = 42;
  uint32_t pageable = 0;
  REQUIRE((hipMemcpyAsync(&pageable, &input, sizeof(input), hipMemcpyHostToHost, stream) == hipSuccess));
  CHECK(delayed.load());
  CHECK(pageable == input);
  REQUIRE((hipStreamSynchronize(stream) == hipSuccess));
  REQUIRE((hipStreamDestroy(stream) == hipSuccess));
}

TEST_CASE("HIP texture objects hold the image descriptor, its format words, and a sampler from the texture description", "[hip]") {
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "gfx1030");
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  const hipChannelFormatDesc channels = hipCreateChannelDesc(32, 0, 0, 0, hipChannelFormatKindFloat);
  hipArray_t array = nullptr;
  REQUIRE((hipMallocArray(&array, &channels, 8, 4, 0) == hipSuccess));
  hipResourceDesc resource{};
  resource.resType = hipResourceTypeArray;
  resource.res.array.array = array;
  const auto object = [&](const hipTextureDesc &description) {
    hipTextureObject_t texture{};
    REQUIRE((hipCreateTextureObject(&texture, &resource, &description, nullptr) == hipSuccess));
    std::array<uint32_t, HIP_TEXTURE_OBJECT_SIZE_DWORD> words{};
    REQUIRE((hipMemcpy(words.data(), texture, sizeof(words), hipMemcpyDeviceToHost) == hipSuccess));
    REQUIRE((hipDestroyTextureObject(texture) == hipSuccess));
    return words;
  };
  hipTextureDesc description{};
  description.addressMode[0] = hipAddressModeWrap;
  description.addressMode[1] = hipAddressModeMirror;
  description.addressMode[2] = hipAddressModeBorder;
  description.filterMode = hipFilterModeLinear;
  description.readMode = hipReadModeElementType;
  description.normalizedCoords = 1;
  const auto words = object(description);
  // the image descriptor is the eight dwords the VM decodes, then channel type, order and width
  REQUIRE(((words[3] >> 28) == 9U));
  REQUIRE((words[9] != 0U && words[10] == 8U));
  const std::array<uint32_t, 4> sampler{words[12], words[13], words[14], words[15]};
  // clamps wrap, mirror and border; no forced unnormalised coordinates; bilinear in both directions and for Z
  REQUIRE((sampler[0] == (0U | (1U << 3) | (6U << 6))));
  REQUIRE((sampler[2] == ((1U << 20) | (1U << 22) | (2U << 24))));
  REQUIRE((words[16] == 0U && words[19] == 0U));

  hipTextureDesc unnormalised{};
  unnormalised.addressMode[0] = hipAddressModeClamp;
  unnormalised.addressMode[1] = hipAddressModeClamp;
  unnormalised.filterMode = hipFilterModePoint;
  unnormalised.readMode = hipReadModeElementType;
  unnormalised.normalizedCoords = 0;
  unnormalised.maxMipmapLevelClamp = 2.5F;
  unnormalised.mipmapLevelBias = -0.5F;
  const auto forced = object(unnormalised);
  REQUIRE((forced[12] == (2U | (2U << 3) | (0U << 6) | (1U << 15))));
  REQUIRE((forced[13] == (640U << 12)));
  REQUIRE(((forced[14] & 0x3fffU) == ((-128 & 0x3fff))));
  REQUIRE(((forced[14] >> 20) == (0U | (1U << 4))));
  REQUIRE((hipFreeArray(array) == hipSuccess));
}

struct LaunchShape {
  dim3 global, requested, local, groups;
  bool extended{};
};

uint16_t dimensions(const dim3 &global) {
  if (global.z > 1) return 3;
  if (global.y > 1) return 2;
  return 1;
}

std::vector<uint8_t> implicitArguments(const dim3 &global, const dim3 &local) {
  std::vector<uint8_t> bytes(76, 0);
  gemstone::writeNative(bytes.data(), 4, global.x / local.x);
  gemstone::writeNative(bytes.data(), 8, global.y / local.y);
  gemstone::writeNative(bytes.data(), 12, global.z / local.z);
  gemstone::writeNative(bytes.data(), 16, static_cast<uint16_t>(local.x));
  gemstone::writeNative(bytes.data(), 18, static_cast<uint16_t>(local.y));
  gemstone::writeNative(bytes.data(), 20, static_cast<uint16_t>(local.z));
  gemstone::writeNative(bytes.data(), 22, static_cast<uint16_t>(global.x % local.x));
  gemstone::writeNative(bytes.data(), 24, static_cast<uint16_t>(global.y % local.y));
  gemstone::writeNative(bytes.data(), 26, static_cast<uint16_t>(global.z % local.z));
  gemstone::writeNative(bytes.data(), 68, dimensions(global));
  return bytes;
}

gemstone_test::RpcFixture::Expected expectedShape(const LaunchShape &shape, uint32_t seed, bool geometryOnly = false) {
  gemstone_test::RpcFixture::Expected expected{
      .local = shape.local.x, .groups = shape.groups.x, .global = shape.global.x, .offset = 0, .seed = seed};
  expected.localYz = {shape.local.y, shape.local.z};
  expected.groupsYz = {shape.groups.y, shape.groups.z};
  expected.globalYz = {shape.global.y, shape.global.z};
  expected.geometryOnly = geometryOnly;
  return expected;
}

hipError_t launchShape(hipFunction_t function, const LaunchShape &shape, void **arguments) {
  if (shape.extended)
    return hipExtModuleLaunchKernel(function, shape.global.x, shape.global.y, shape.global.z, shape.requested.x, shape.requested.y,
                                    shape.requested.z, 0, nullptr, arguments, nullptr, nullptr, nullptr, 0);
  return hipModuleLaunchKernel(function, shape.groups.x, shape.groups.y, shape.groups.z, shape.requested.x, shape.requested.y,
                               shape.requested.z, 0, nullptr, arguments, nullptr);
}

void asymmetricAndBoundaryLaunches(gemstone_test::RpcFixture &fixture, hipFunction_t function) {
  // Block-only y/z extents still select a two- or three-dimensional dispatch.
  const std::array<LaunchShape, 11> shapes{
      {{.global = {8, 15, 1}, .requested = {4, 5, 1}, .local = {4, 5, 1}, .groups = {2, 3, 1}, .extended = false},
       {.global = {56, 4, 1}, .requested = {8, 4, 1}, .local = {8, 4, 1}, .groups = {7, 1, 1}, .extended = false},
       {.global = {56, 4, 2}, .requested = {8, 4, 2}, .local = {8, 4, 2}, .groups = {7, 1, 1}, .extended = false},
       {.global = {8, 9, 10}, .requested = {4, 3, 2}, .local = {4, 3, 2}, .groups = {2, 3, 5}, .extended = false},
       {.global = {32, 32, 1}, .requested = {32, 32, 1}, .local = {32, 32, 1}, .groups = {1, 1, 1}, .extended = false},
       {.global = {16, 8, 8}, .requested = {16, 8, 8}, .local = {16, 8, 8}, .groups = {1, 1, 1}, .extended = false},
       {.global = {9, 13, 1}, .requested = {4, 5, 1}, .local = {4, 5, 1}, .groups = {3, 3, 1}, .extended = true},
       {.global = {10, 11, 1}, .requested = {3, 4, 1}, .local = {3, 4, 1}, .groups = {4, 3, 1}, .extended = true},
       {.global = {9, 7, 5}, .requested = {4, 3, 2}, .local = {4, 3, 2}, .groups = {3, 3, 3}, .extended = true},
       {.global = {2, 8, 3}, .requested = {4, 3, 5}, .local = {2, 3, 3}, .groups = {1, 3, 1}, .extended = true},
       {.global = {7, 2, 9}, .requested = {3, 5, 4}, .local = {3, 2, 4}, .groups = {3, 1, 3}, .extended = true}}};
  for (const auto &shape : shapes)
    for (uint32_t seed : {11U, 37U}) {
      const size_t count = static_cast<size_t>(shape.global.x) * shape.global.y * shape.global.z;
      void *allocation = nullptr;
      REQUIRE((hipMalloc(&allocation, (count + 2) * 4) == hipSuccess));
      auto *output = static_cast<uint32_t *>(allocation) + 1;
      std::vector<uint32_t> data(count + 2, 0xa5a5a5a5U);
      REQUIRE((hipMemcpy(allocation, data.data(), data.size() * 4, hipMemcpyHostToDevice) == hipSuccess));
      void *arguments[] = {&output, &seed};
      fixture.expect(expectedShape(shape, seed));
      fixture.expectTrailingArguments(implicitArguments(shape.global, shape.local));
      REQUIRE((launchShape(function, shape, arguments) == hipSuccess));
      REQUIRE((hipMemcpy(data.data(), allocation, data.size() * 4, hipMemcpyDeviceToHost) == hipSuccess));
      REQUIRE((data.front() == 0xa5a5a5a5U && data.back() == 0xa5a5a5a5U));
      for (size_t i = 0; i < count; ++i)
        REQUIRE((data[i + 1] == seed + i));
      fixture.check();
      REQUIRE((hipFree(allocation) == hipSuccess));
    }

  // Only wire geometry is inspected for these limits: allocate sixteen bytes, not a giant guest grid.
  void *output = nullptr;
  REQUIRE((hipMalloc(&output, 16) == hipSuccess));
  uint32_t seed = 19;
  void *arguments[] = {&output, &seed};
  constexpr uint32_t maximum = std::numeric_limits<uint32_t>::max();
  constexpr uint32_t signedMax = std::numeric_limits<int32_t>::max();
  for (const auto &shape : std::array<LaunchShape, 4>{
           {{.global = {signedMax, 1, 1}, .requested = {4, 1, 1}, .local = {4, 1, 1}, .groups = {536870912U, 1, 1}, .extended = true},
            {.global = {1, signedMax, 1}, .requested = {1, 4, 1}, .local = {1, 4, 1}, .groups = {1, 536870912U, 1}, .extended = true},
            {.global = {1, 1, signedMax}, .requested = {1, 1, 4}, .local = {1, 1, 4}, .groups = {1, 1, 536870912U}, .extended = true},
            {.global = {signedMax, 1, 1}, .requested = {1, 1, 1}, .local = {1, 1, 1}, .groups = {signedMax, 1, 1}, .extended = false}}}) {
    fixture.expect(expectedShape(shape, seed, true));
    fixture.expectTrailingArguments(implicitArguments(shape.global, shape.local));
    REQUIRE((launchShape(function, shape, arguments) == hipSuccess));
    REQUIRE((hipDeviceSynchronize() == hipSuccess));
    fixture.check();
  }

  // Advertised maxThreadsPerBlock/maxThreadsDim are 1024. Invalid requests must stop before RPC launch.
  hipDeviceProp_tR0600 caps{};
  REQUIRE((hipGetDevicePropertiesR0600(&caps, 0) == hipSuccess));
  REQUIRE(
      (caps.maxThreadsPerBlock == 1024 && caps.maxThreadsDim[0] == 1024 && caps.maxThreadsDim[1] == 1024 && caps.maxThreadsDim[2] == 1024));
  const auto before = fixture.launches.load();
  for (bool const extended : {false, true}) {
    const auto expected = extended ? hipErrorInvalidConfiguration : hipErrorInvalidValue;
    for (const dim3 local :
         {dim3{1025, 1, 1}, dim3{1, 1025, 1}, dim3{1, 1, 1025}, dim3{33, 33, 1}, dim3{65536, 65536, 1}, dim3{maximum, 1, 1}}) {
      LaunchShape const invalid{.global = local, .requested = local, .local = local, .groups = {1, 1, 1}, .extended = extended};
      fixture.expect(expectedShape(invalid, seed, true));
      const auto status = launchShape(function, invalid, arguments);
      if (status != expected)
        std::fprintf(stderr, "invalid block %ux%ux%u extended=%d returned=%d\n", local.x, local.y, local.z, extended, status);
      REQUIRE((status == expected));
      REQUIRE((fixture.launches.load() == before));
    }
  }
  for (unsigned axis = 0; axis < 3; ++axis) {
    const auto axisValue = [axis](uint32_t value) {
      dim3 result{1, 1, 1};
      if (axis == 0) result.x = value;
      else if (axis == 1) result.y = value;
      else result.z = value;
      return result;
    };
    dim3 const zero = axisValue(0);
    LaunchShape localZero{.global = {1, 1, 1}, .requested = zero, .local = zero, .groups = {1, 1, 1}, .extended = false};
    LaunchShape gridZero{.global = zero, .requested = {1, 1, 1}, .local = {1, 1, 1}, .groups = zero, .extended = false};
    REQUIRE((launchShape(function, localZero, arguments) == hipErrorInvalidConfiguration));
    REQUIRE((launchShape(function, gridZero, arguments) == hipErrorInvalidConfiguration));
    localZero.extended = true;
    gridZero.extended = true;
    REQUIRE((launchShape(function, localZero, arguments) == hipErrorInvalidConfiguration));
    REQUIRE((launchShape(function, gridZero, arguments) == hipErrorInvalidConfiguration));
    dim3 const grid = axisValue(signedMax);
    dim3 const block = axisValue(4);
    LaunchShape const overflow{.global = {1, 1, 1}, .requested = block, .local = block, .groups = grid, .extended = false};
    REQUIRE((launchShape(function, overflow, arguments) == hipErrorInvalidConfiguration));
    LaunchShape excessiveGrid{
        .global = axisValue(maximum), .requested = {1, 1, 1}, .local = {1, 1, 1}, .groups = axisValue(maximum), .extended = false};
    fixture.expect(expectedShape(excessiveGrid, seed, true));
    REQUIRE((launchShape(function, excessiveGrid, arguments) == hipErrorInvalidConfiguration));
    excessiveGrid.extended = true;
    REQUIRE((launchShape(function, excessiveGrid, arguments) == hipErrorInvalidConfiguration));
  }
  for (uint32_t width : {1025U, 2048U}) {
    LaunchShape const oversizedNominal{
        .global = {1, 1, 1}, .requested = {width, 1, 1}, .local = {1, 1, 1}, .groups = {1, 1, 1}, .extended = true};
    fixture.expect(expectedShape(oversizedNominal, seed, true));
    REQUIRE((launchShape(function, oversizedNominal, arguments) == hipErrorInvalidConfiguration));
  }
  REQUIRE((fixture.launches.load() == before));
  REQUIRE((hipFree(output) == hipSuccess));
}

// Exercise the real HIP -> embedded HSA -> framed RPC path; only device computation is mocked.
void crossWorkgroupLaunchAndCopyback() {
  gemstone_test::RpcFixture fixture;
  fixture.kernelMetadata(88, 2,
                         {{.width = 8, .offset = 0, .kind = 2, .containsPointers = 0},
                          {.width = 4, .offset = 8, .kind = 1, .containsPointers = 1},
                          {.width = 4, .offset = 16, .kind = 1, .containsPointers = 1},
                          {.width = 4, .offset = 20, .kind = 1, .containsPointers = 1},
                          {.width = 4, .offset = 24, .kind = 1, .containsPointers = 1},
                          {.width = 2, .offset = 28, .kind = 1, .containsPointers = 1},
                          {.width = 2, .offset = 30, .kind = 1, .containsPointers = 1},
                          {.width = 2, .offset = 32, .kind = 1, .containsPointers = 1},
                          {.width = 2, .offset = 34, .kind = 1, .containsPointers = 1},
                          {.width = 2, .offset = 36, .kind = 1, .containsPointers = 1},
                          {.width = 2, .offset = 38, .kind = 1, .containsPointers = 1},
                          {.width = 2, .offset = 80, .kind = 1, .containsPointers = 1}});
  const gemstone_test::RpcEnvironment environment(fixture);
  void *managed = nullptr;
  REQUIRE((hipMallocManaged(&managed, 256) == hipSuccess));
  hipPointerAttribute_t attributes{};
  for (size_t const offset : {size_t{0}, size_t{128}, size_t{255}}) {
    REQUIRE((hipPointerGetAttributes(&attributes, static_cast<uint8_t *>(managed) + offset) == hipSuccess));
    REQUIRE((attributes.isManaged == 1 && attributes.type == hipMemoryTypeManaged));
  }
  REQUIRE((hipFree(managed) == hipSuccess));
  void *device = nullptr;
  REQUIRE((hipMalloc(&device, 256) == hipSuccess));
  REQUIRE((hipPointerGetAttributes(&attributes, device) == hipSuccess));
  REQUIRE((attributes.isManaged == 0 && attributes.type == hipMemoryTypeDevice));
  REQUIRE((hipFree(device) == hipSuccess));
  const auto image = gemstone::hsa::test::codeObjectFixture(1, true, true);
  hipModule_t module{};
  hipFunction_t function{};
  REQUIRE((hipModuleLoadData(&module, image.data()) == hipSuccess));
  unsigned int functionCount = 0;
  REQUIRE((hipModuleGetFunctionCount(&functionCount, module) == hipSuccess));
  REQUIRE((functionCount == 1));
  REQUIRE((hipModuleGetFunction(&function, module, "add") == hipSuccess));
  for (bool const packed : {false, true})
    for (uint32_t const groups : {1U, 2U, 3U, 5U, 9U})
      for (uint32_t const width : {31U, 32U, 33U})
        for (uint32_t const tail : {0U, 1U}) {
          if (tail && !packed) continue;
          const uint32_t count = (width * groups) - tail;
          const uint32_t effectiveWidth = std::min(width, count);
          void *allocation = nullptr;
          REQUIRE((hipMalloc(&allocation, (count + 2) * sizeof(uint32_t)) == hipSuccess));
          auto *output = static_cast<uint32_t *>(allocation) + 1;
          for (uint32_t seed : {7U, 29U}) {
            std::vector<uint32_t> observed(count + 2, 0xa5a5a5a5U);
            REQUIRE((hipMemcpy(allocation, observed.data(), observed.size() * sizeof(uint32_t), hipMemcpyHostToDevice) == hipSuccess));
            fixture.expect({.local = effectiveWidth, .groups = groups, .global = count, .offset = 0, .seed = seed});
            // Bytes after output+seed include alignment, V5 implicit fields, and untouched reserved bytes.
            std::vector<uint8_t> implicit(76, 0);
            gemstone::writeNative(implicit.data(), 4, count / effectiveWidth);
            gemstone::writeNative<uint32_t>(implicit.data(), 8, 1);
            gemstone::writeNative<uint32_t>(implicit.data(), 12, 1);
            gemstone::writeNative(implicit.data(), 16, static_cast<uint16_t>(effectiveWidth));
            gemstone::writeNative<uint16_t>(implicit.data(), 18, 1);
            gemstone::writeNative<uint16_t>(implicit.data(), 20, 1);
            gemstone::writeNative(implicit.data(), 22, static_cast<uint16_t>(count % effectiveWidth));
            gemstone::writeNative<uint16_t>(implicit.data(), 68, 1);
            fixture.expectTrailingArguments(implicit);
            if (packed) {
              // The packed extra-buffer path also carries harmless trailing host padding.
              std::array<uint8_t, 16> arguments{};
              std::memcpy(arguments.data(), &output, 8);
              std::memcpy(arguments.data() + 8, &seed, 4);
              size_t size = arguments.size();
              void *extra[] = {LaunchParamBufferPointer, arguments.data(), LaunchParamBufferSize, &size, LaunchParamEnd};
              REQUIRE((hipExtModuleLaunchKernel(function, count, 1, 1, width, 1, 1, 0, nullptr, nullptr, extra, nullptr, nullptr, 0)
                       == hipSuccess));
            } else {
              void *arguments[] = {&output, &seed};
              REQUIRE((hipModuleLaunchKernel(function, groups, 1, 1, width, 1, 1, 0, nullptr, arguments, nullptr) == hipSuccess));
            }
            REQUIRE((hipDeviceSynchronize() == hipSuccess));
            REQUIRE((hipMemcpy(observed.data(), allocation, observed.size() * sizeof(uint32_t), hipMemcpyDeviceToHost) == hipSuccess));
            REQUIRE((observed.front() == 0xa5a5a5a5U && observed.back() == 0xa5a5a5a5U));
            for (uint32_t index = 0; index < count; ++index)
              REQUIRE((observed[index + 1] == seed + index));
            fixture.check();
          }
          REQUIRE((hipFree(allocation) == hipSuccess));
        }
  REQUIRE((fixture.launches.load() == 90));
  {
    // Packed buffers must name both pointer and size, and cover the declared explicit arguments.
    std::array<uint8_t, 12> arguments{};
    size_t size = arguments.size() - 1;
    void *truncated[] = {LaunchParamBufferPointer, arguments.data(), LaunchParamBufferSize, &size, LaunchParamEnd};
    void *malformed[] = {LaunchParamBufferPointer, arguments.data(), LaunchParamEnd};
    size_t complete = arguments.size();
    void *absent[] = {LaunchParamBufferPointer, nullptr, LaunchParamBufferSize, &complete, LaunchParamEnd};
    for (void **extra : {truncated, malformed, absent})
      REQUIRE((hipModuleLaunchKernel(function, 1, 1, 1, 1, 1, 1, 0, nullptr, nullptr, extra) == hipErrorInvalidValue));
  }
  REQUIRE((fixture.launches.load() == 90));
  asymmetricAndBoundaryLaunches(fixture, function);
  REQUIRE((fixture.launches.load() == 116));
  // HIP advertises pageable host access to Polyregion. A stream wait must
  // expose writes to an ordinary host allocation before it returns.
  {
    const gemstone_test::Environment paging(gemstone::environment::SystemPagingOn, "1");
    for (uint32_t seed = 1; seed <= 32; ++seed) {
      std::array<uint32_t, 4> host{0, 0, 0, 0};
      auto *output = host.data();
      void *arguments[] = {&output, &seed};
      fixture.expect({.local = 4, .groups = 1, .global = 4, .offset = 0, .seed = seed});
      fixture.expectTrailingArguments(implicitArguments(dim3{4, 1, 1}, dim3{4, 1, 1}));
      REQUIRE((hipModuleLaunchKernel(function, 1, 1, 1, 4, 1, 1, 0, nullptr, arguments, nullptr) == hipSuccess));
      REQUIRE((hipStreamSynchronize(nullptr) == hipSuccess));
      for (uint32_t index = 0; index < host.size(); ++index)
        REQUIRE((host[index] == seed + index));
      fixture.check();
    }
  }
  REQUIRE((fixture.launches.load() == 148));
  {
    // Packed records may omit hidden arguments, or extend past the kernarg segment like Tensile's four-byte trailer.
    // Only the explicit arguments are consumed either way.
    void *allocation = nullptr;
    REQUIRE((hipMalloc(&allocation, 4 * sizeof(uint32_t)) == hipSuccess));
    for (size_t size : {size_t{12}, size_t{92}}) {
      std::vector<uint8_t> arguments(size, 0xa5);
      const auto seed = static_cast<uint32_t>(size);
      std::memcpy(arguments.data(), &allocation, 8);
      std::memcpy(arguments.data() + 8, &seed, 4);
      void *extra[] = {LaunchParamBufferPointer, arguments.data(), LaunchParamBufferSize, &size, LaunchParamEnd};
      fixture.expect({.local = 4, .groups = 1, .global = 4, .offset = 0, .seed = seed});
      fixture.expectTrailingArguments(implicitArguments(dim3{4, 1, 1}, dim3{4, 1, 1}));
      REQUIRE((hipModuleLaunchKernel(function, 1, 1, 1, 4, 1, 1, 0, nullptr, nullptr, extra) == hipSuccess));
      REQUIRE((hipStreamSynchronize(nullptr) == hipSuccess));
      fixture.check();
    }
    REQUIRE((hipFree(allocation) == hipSuccess));
  }
  REQUIRE((fixture.launches.load() == 150));
  REQUIRE((hipModuleUnload(module) == hipSuccess));
  fixture.check();
}

void registeredHostCopy() {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  for (bool const pinned : {false, true}) {
    std::array<uint32_t, 4> ordinary{};
    uint32_t *host = ordinary.data();
    if (pinned) REQUIRE((hipHostMalloc(reinterpret_cast<void **>(&host), sizeof(ordinary), 0) == hipSuccess));
    else REQUIRE((hipHostRegister(host, sizeof(ordinary), 0) == hipSuccess));
    void *device = nullptr;
    void *copy = nullptr;
    REQUIRE((hipMalloc(&device, sizeof(ordinary)) == hipSuccess));
    REQUIRE((hipMalloc(&copy, sizeof(ordinary)) == hipSuccess));
    for (uint32_t const seed : {0x11223344U, 0x8899aabbU}) {
      for (unsigned i = 0; i < 4; ++i)
        host[i] = seed + i;
      REQUIRE((hipMemcpy(device, host, sizeof(ordinary), hipMemcpyHostToDevice) == hipSuccess));
      for (unsigned i = 0; i < 4; ++i)
        REQUIRE((host[i] == seed + i));
      std::array<uint32_t, 4> output{};
      REQUIRE((hipMemcpy(copy, device, sizeof(ordinary), hipMemcpyDeviceToDevice) == hipSuccess));
      REQUIRE((hipMemcpy(output.data(), copy, sizeof(output), hipMemcpyDeviceToHost) == hipSuccess));
      for (unsigned i = 0; i < 4; ++i)
        REQUIRE((output[i] == seed + i));
    }
    REQUIRE((hipFree(copy) == hipSuccess));
    REQUIRE((hipFree(device) == hipSuccess));
    if (pinned) REQUIRE((hipHostFree(host) == hipSuccess));
    else REQUIRE((hipHostUnregister(host) == hipSuccess));
  }
  REQUIRE((fixture.launches.load() == 0));
}

void pointerAttributes() {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  uint8_t ordinary[32]{};
  hipPointerAttribute_t info{};
  REQUIRE((hipPointerGetAttributes(&info, ordinary) == hipSuccess));
  CHECK((info.type == hipMemoryTypeUnregistered && info.device == -2 && info.hostPointer == nullptr && info.devicePointer == nullptr));
  REQUIRE((hipHostRegister(ordinary, sizeof(ordinary), 0) == hipSuccess));
  for (size_t const offset : {size_t{0}, size_t{7}, sizeof(ordinary) - 1}) {
    REQUIRE((hipPointerGetAttributes(&info, ordinary + offset) == hipSuccess));
    REQUIRE((info.type == hipMemoryTypeHost && info.isManaged == 0 && info.hostPointer == ordinary + offset));
  }
  REQUIRE((hipHostUnregister(ordinary) == hipSuccess));
  REQUIRE((hipPointerGetAttributes(&info, ordinary) == hipSuccess));
  CHECK((info.type == hipMemoryTypeUnregistered && info.device == -2 && info.hostPointer == nullptr));
  for (const auto kind : {hipMemoryTypeHost, hipMemoryTypeDevice, hipMemoryTypeManaged}) {
    void *pointer = nullptr;
    if (kind == hipMemoryTypeHost) REQUIRE((hipHostMalloc(&pointer, 32, 0) == hipSuccess));
    else if (kind == hipMemoryTypeManaged) REQUIRE((hipMallocManaged(&pointer, 32) == hipSuccess));
    else REQUIRE((hipMalloc(&pointer, 32) == hipSuccess));
    for (size_t const offset : {size_t{0}, size_t{7}, size_t{31}}) {
      REQUIRE((hipPointerGetAttributes(&info, static_cast<uint8_t *>(pointer) + offset) == hipSuccess));
      REQUIRE((info.type == kind && info.isManaged == (kind == hipMemoryTypeManaged)));
    }
    auto *inside = static_cast<uint8_t *>(pointer) + 7;
    void *device = nullptr;
    CHECK((hipPointerGetAttribute(&device, HIP_POINTER_ATTRIBUTE_DEVICE_POINTER, inside) == hipSuccess && device == inside));
    void *host = nullptr;
    const auto hostStatus = hipPointerGetAttribute(&host, HIP_POINTER_ATTRIBUTE_HOST_POINTER, inside);
    if (kind == hipMemoryTypeDevice) CHECK((hostStatus == hipErrorInvalidValue && host == nullptr));
    else CHECK((hostStatus == hipSuccess && host == inside));
    uint32_t type = 0;
    CHECK((hipPointerGetAttribute(&type, HIP_POINTER_ATTRIBUTE_MEMORY_TYPE, inside) == hipSuccess));
    CHECK((type == (kind == hipMemoryTypeDevice ? hipMemoryTypeDevice : hipMemoryTypeHost)));
    bool managed = kind != hipMemoryTypeManaged;
    CHECK((hipPointerGetAttribute(&managed, HIP_POINTER_ATTRIBUTE_IS_MANAGED, inside) == hipSuccess));
    CHECK((managed == (kind == hipMemoryTypeManaged)));
    bool mapped = false;
    CHECK((hipPointerGetAttribute(&mapped, HIP_POINTER_ATTRIBUTE_MAPPED, inside) == hipSuccess && mapped));
    int ordinal = -1;
    CHECK((hipPointerGetAttribute(&ordinal, HIP_POINTER_ATTRIBUTE_DEVICE_ORDINAL, inside) == hipSuccess && ordinal == 0));
    CHECK((hipPointerGetAttribute(&type, HIP_POINTER_ATTRIBUTE_BUFFER_ID, inside) == hipErrorNotSupported));
    if (kind == hipMemoryTypeHost) REQUIRE((hipHostFree(pointer) == hipSuccess));
    else REQUIRE((hipFree(pointer) == hipSuccess));
    REQUIRE((hipPointerGetAttributes(&info, pointer) == hipSuccess));
    CHECK((info.type == hipMemoryTypeUnregistered && info.device == -2 && info.hostPointer == nullptr));
  }
  void *device = ordinary;
  CHECK((hipPointerGetAttribute(&device, HIP_POINTER_ATTRIBUTE_DEVICE_POINTER, ordinary) == hipErrorInvalidValue && device == nullptr));
  int ordinal = 0;
  CHECK((hipPointerGetAttribute(&ordinal, HIP_POINTER_ATTRIBUTE_DEVICE_ORDINAL, ordinary) == hipErrorInvalidValue && ordinal == -2));
  CHECK((hipPointerGetAttribute(nullptr, HIP_POINTER_ATTRIBUTE_DEVICE_POINTER, ordinary) == hipErrorInvalidValue));
  REQUIRE((fixture.launches.load() == 0));
}

} // namespace

TEST_CASE("HIP launch-buffer and runtime behaviour", "[hip]") {
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "gfx1010");
  int major = 0;
  int minor = 0;
  REQUIRE((hipDeviceComputeCapability(&major, &minor, 0) == hipSuccess));
  REQUIRE((major == 10 && minor == 1));
  char name[64]{};
  REQUIRE((hipDeviceGetName(name, sizeof(name), 0) == hipSuccess));
  REQUIRE((std::strcmp(name, "Gemstone gfx1010") == 0));
  hipDeviceProp_tR0600 properties{};
  REQUIRE((hipGetDevicePropertiesR0600(&properties, 0) == hipSuccess));
  REQUIRE((std::strcmp(properties.gcnArchName, "gfx1010:xnack-") == 0));
  REQUIRE((properties.major == 10 && properties.minor == 1));
  REQUIRE((properties.unifiedAddressing == 1));
  REQUIRE((properties.canMapHostMemory == 1));
  int unified{};
  int mapped{};
  REQUIRE((hipDeviceGetAttribute(&unified, hipDeviceAttributeUnifiedAddressing, 0) == hipSuccess));
  REQUIRE((hipDeviceGetAttribute(&mapped, hipDeviceAttributeCanMapHostMemory, 0) == hipSuccess));
  REQUIRE((unified == properties.unifiedAddressing));
  REQUIRE((mapped == properties.canMapHostMemory));
  const auto model = gemstone::hsa::deviceModel("gfx1010");
  REQUIRE((std::cmp_equal(properties.maxThreadsPerMultiProcessor, model.threadsPerProcessor())));
  REQUIRE((properties.maxSharedMemoryPerMultiProcessor == model.groupMemoryPerProcessor()));

  int count = -1;
  REQUIRE((hipGetDeviceCount(&count) == hipErrorNoDevice));
  REQUIRE((count == 0));
  REQUIRE((hipGetLastError() == hipErrorNoDevice));
  REQUIRE((hipMemAdvise(nullptr, 0, hipMemAdviseSetReadMostly, 0) == hipErrorNoDevice));
  REQUIRE((hipMemAdvise(nullptr, 0, hipMemAdviseSetAccessedBy, 0) == hipErrorNoDevice));
  REQUIRE((hipMemAdvise(nullptr, 0, hipMemAdviseUnsetAccessedBy, 0) == hipErrorNoDevice));
  crossWorkgroupLaunchAndCopyback();
}

TEST_CASE("HIP registered host copies", "[hip]") { registeredHostCopy(); }

TEST_CASE("HIP cooperative launches fit every block on the device at once", "[hip]") {
  gemstone_test::RpcFixture fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "gfx1030");
  int cooperative = 0;
  int units = 0;
  REQUIRE((hipDeviceGetAttribute(&cooperative, hipDeviceAttributeCooperativeLaunch, 0) == hipSuccess));
  REQUIRE((hipDeviceGetAttribute(&units, hipDeviceAttributeMultiprocessorCount, 0) == hipSuccess));
  hipDeviceProp_tR0600 properties{};
  REQUIRE((hipGetDevicePropertiesR0600(&properties, 0) == hipSuccess));
  REQUIRE((cooperative == 1 && properties.cooperativeLaunch == 1));
  const auto model = gemstone::hsa::deviceModel("gfx1030");
  REQUIRE((std::cmp_equal(units, model.processors()) && properties.multiProcessorCount == units));
  const auto image = gemstone::hsa::test::codeObjectFixture(1, true, true);
  hipModule_t module{};
  hipFunction_t function{};
  REQUIRE((hipModuleLoadData(&module, image.data()) == hipSuccess));
  REQUIRE((hipModuleGetFunction(&function, module, "add") == hipSuccess));
  // the wave slots of a multiprocessor's SIMDs in whole waves, and its LDS
  const int slots = static_cast<int>(model.computeUnitsPerProcessor * model.wavesPerComputeUnit());
  const int lds = static_cast<int>(model.groupMemoryPerProcessor());
  const int wave = static_cast<int>(model.waveSize);
  int blocks = 0;
  REQUIRE((hipModuleOccupancyMaxActiveBlocksPerMultiprocessor(&blocks, function, 256, 0) == hipSuccess));
  REQUIRE((blocks == slots / (256 / wave)));
  REQUIRE((hipModuleOccupancyMaxActiveBlocksPerMultiprocessor(&blocks, function, wave + 1, 0) == hipSuccess));
  REQUIRE((blocks == slots / 2));
  REQUIRE((hipModuleOccupancyMaxActiveBlocksPerMultiprocessor(&blocks, function, wave, static_cast<size_t>(32 * 1024)) == hipSuccess));
  REQUIRE((blocks == std::min(slots, lds / (32 * 1024))));
  REQUIRE((hipModuleOccupancyMaxActiveBlocksPerMultiprocessor(&blocks, function, 2048, 0) == hipSuccess));
  REQUIRE((blocks == 0));
  void *output = nullptr;
  REQUIRE((hipMalloc(&output, 1024 * sizeof(uint32_t)) == hipSuccess));
  uint32_t seed = 3;
  void *arguments[] = {&output, &seed};
  REQUIRE((hipModuleLaunchCooperativeKernel(function, (units * (slots / (256 / wave))) + 1, 1, 1, 256, 1, 1, 0, nullptr, arguments)
           == hipErrorCooperativeLaunchTooLarge));
  REQUIRE((std::strcmp(hipGetErrorName(hipGetLastError()), "hipErrorCooperativeLaunchTooLarge") == 0));
  fixture.opaqueLaunches();
  for (const bool resident : {true, false}) {
    REQUIRE(((resident ? hipModuleLaunchCooperativeKernel(function, 2, 2, 1, 256, 1, 1, 0, nullptr, arguments)
                       : hipModuleLaunchKernel(function, 2, 2, 1, 256, 1, 1, 0, nullptr, arguments, nullptr))
             == hipSuccess));
    REQUIRE((hipDeviceSynchronize() == hipSuccess));
    const auto launch = fixture.lastLaunch();
    REQUIRE((launch.cooperative == resident));
    REQUIRE((launch.groupCount.x.value == 2 && launch.groupCount.y.value == 2 && launch.groupSize.x.value == 256));
  }
  REQUIRE((hipFree(output) == hipSuccess));
  REQUIRE((hipModuleUnload(module) == hipSuccess));
}

namespace {

void faultingLaunch(gemstone::execution::FailureKind kind, bool synchronise) {
  gemstone_test::RpcFixture fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  const auto image = gemstone::hsa::test::codeObjectFixture(1, true, true);
  hipModule_t module{};
  hipFunction_t function{};
  REQUIRE((hipModuleLoadData(&module, image.data()) == hipSuccess));
  REQUIRE((hipModuleGetFunction(&function, module, "add") == hipSuccess));
  void *output = nullptr;
  REQUIRE((hipMalloc(&output, sizeof(uint32_t)) == hipSuccess));
  uint32_t seed = 1;
  fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = seed});
  fixture.failNextCompletion(kind);
  void *arguments[] = {&output, &seed};
  REQUIRE((hipModuleLaunchKernel(function, 1, 1, 1, 1, 1, 1, 0, nullptr, arguments, nullptr) == hipSuccess));
  if (synchronise) (void)hipDeviceSynchronize();
  std::this_thread::sleep_for(gemstone_test::scaled(std::chrono::seconds(30)));
}

} // namespace

TEST_CASE("HIP fault child OutOfResources", "[.]") { faultingLaunch(gemstone::execution::FailureKind::OutOfResources, true); }

TEST_CASE("HIP fault child InvalidProgram", "[.]") { faultingLaunch(gemstone::execution::FailureKind::InvalidProgram, true); }

TEST_CASE("HIP fault child InvalidConfiguration", "[.]") { faultingLaunch(gemstone::execution::FailureKind::InvalidConfiguration, true); }

TEST_CASE("HIP fault child IllegalInstruction", "[.]") { faultingLaunch(gemstone::execution::FailureKind::IllegalInstruction, true); }

TEST_CASE("HIP fault child Unsupported", "[.]") { faultingLaunch(gemstone::execution::FailureKind::Unsupported, true); }

TEST_CASE("HIP fault child Failed", "[.]") { faultingLaunch(gemstone::execution::FailureKind::Failed, true); }

TEST_CASE("HIP fault child unobserved", "[.]") { faultingLaunch(gemstone::execution::FailureKind::IllegalInstruction, false); }

TEST_CASE("HIP queue execution faults abort the process", "[hip]") {
  for (const auto *kind : {"OutOfResources", "InvalidProgram", "InvalidConfiguration", "IllegalInstruction", "Unsupported", "Failed"}) {
    CAPTURE(kind);
    const auto outcome = gemstone_test::runChildTest(std::string("HIP fault child ") + kind);
    CHECK((outcome.signal == SIGABRT));
    CHECK(outcome.output.contains("inactivated due to async error"));
  }
}

TEST_CASE("HIP queue fault aborts without any call observing it", "[hip]") {
  const auto outcome = gemstone_test::runChildTest("HIP fault child unobserved");
  CHECK((outcome.signal == SIGABRT));
  CHECK(outcome.output.contains("inactivated due to async error"));
}

namespace {

void stickyLaunch(gemstone::execution::FailureKind kind, hipError_t fault) {
  gemstone_test::RpcFixture fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  const auto image = gemstone::hsa::test::codeObjectFixture(1, true, true);
  hipModule_t module{};
  hipFunction_t function{};
  REQUIRE((hipModuleLoadData(&module, image.data()) == hipSuccess));
  REQUIRE((hipModuleGetFunction(&function, module, "add") == hipSuccess));
  void *output = nullptr;
  REQUIRE((hipMalloc(&output, sizeof(uint32_t)) == hipSuccess));
  uint32_t seed = 1;
  fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = seed});
  fixture.failNextCompletion(kind);
  void *arguments[] = {&output, &seed};
  REQUIRE((hipModuleLaunchKernel(function, 1, 1, 1, 1, 1, 1, 0, nullptr, arguments, nullptr) == hipSuccess));
  CHECK((hipDeviceSynchronize() == fault));
  CHECK((hipStreamQuery(nullptr) == fault));
  CHECK((hipPeekAtLastError() == fault));
  CHECK((hipGetLastError() == fault));
  CHECK((hipGetLastError() == fault));
  CHECK((std::strcmp(hipGetErrorName(fault), fault == hipErrorLaunchFailure ? "hipErrorLaunchFailure" : "hipErrorIllegalAddress") == 0));
  CHECK((hipDeviceReset() == fault));
  hipCtx_t context{};
  CHECK((hipDevicePrimaryCtxRetain(&context, 0) == fault));
  CHECK((hipDevicePrimaryCtxRelease(0) == fault));
  CHECK((hipCtxCreate(&context, 0, 0) == fault));
  CHECK((hipDeviceSynchronize() == fault));
  int count = 0;
  CHECK((hipInit(0) == fault));
  CHECK((hipGetDeviceCount(&count) == fault));
  CHECK((hipSetDevice(0) == fault));
  void *allocation = nullptr;
  CHECK((hipMalloc(&allocation, 16) == fault));
  CHECK((hipHostMalloc(&allocation, 16, 0) == fault));
  const uint32_t source = 7;
  uint32_t destination = 3;
  CHECK((hipMemcpy(&destination, &source, sizeof(source), hipMemcpyHostToHost) == fault));
  CHECK((destination == 3));
  CHECK((hipMemsetAsync(output, 0, 4, nullptr) == fault));
  hipStream_t stream = nullptr;
  CHECK((hipStreamCreate(&stream) == fault));
  hipEvent_t event = nullptr;
  CHECK((hipEventCreate(&event) == fault));
  CHECK((hipModuleLaunchKernel(function, 1, 1, 1, 1, 1, 1, 0, nullptr, arguments, nullptr) == fault));
  CHECK((hipFree(output) == fault));
}

} // namespace

TEST_CASE("HIP sticky child Trapped", "[.]") { stickyLaunch(gemstone::execution::FailureKind::Trapped, hipErrorLaunchFailure); }

TEST_CASE("HIP sticky child AssertionFailed", "[.]") {
  stickyLaunch(gemstone::execution::FailureKind::AssertionFailed, hipErrorLaunchFailure);
}

TEST_CASE("HIP sticky child IllegalAddress", "[.]") {
  stickyLaunch(gemstone::execution::FailureKind::IllegalAddress, hipErrorIllegalAddress);
}

TEST_CASE("HIP sticky child MisalignedAddress", "[.]") {
  stickyLaunch(gemstone::execution::FailureKind::MisalignedAddress, hipErrorIllegalAddress);
}

TEST_CASE("HIP traps, assertions, and bad accesses fail every later call for the life of the process, as on the RX 6550M", "[hip]") {
  for (const auto *kind : {"Trapped", "AssertionFailed", "IllegalAddress", "MisalignedAddress"}) {
    CAPTURE(kind);
    const auto outcome = gemstone_test::runChildTest(std::string("HIP sticky child ") + kind);
    CAPTURE(outcome.output);
    CHECK((outcome.signal == 0));
    CHECK((outcome.exitCode == 0));
  }
}

TEST_CASE("HIP host-to-host copies reach device memory, as on the RX 6550M", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  void *device = nullptr;
  void *other = nullptr;
  REQUIRE((hipMalloc(&device, 16) == hipSuccess));
  REQUIRE((hipMalloc(&other, 16) == hipSuccess));
  const std::array<uint32_t, 4> first{1, 2, 3, 4};
  const std::array<uint32_t, 4> second{5, 6, 7, 8};
  std::array<uint32_t, 4> seen{};
  CHECK((hipMemcpy(device, first.data(), sizeof(first), hipMemcpyHostToHost) == hipSuccess));
  CHECK((hipMemcpy(seen.data(), device, sizeof(seen), hipMemcpyDeviceToHost) == hipSuccess));
  CHECK((seen == first));
  CHECK((hipMemcpyAsync(device, second.data(), sizeof(second), hipMemcpyHostToHost, nullptr) == hipSuccess));
  CHECK((hipMemcpy(other, device, sizeof(second), hipMemcpyHostToHost) == hipSuccess));
  CHECK((hipMemcpy(seen.data(), other, sizeof(seen), hipMemcpyDeviceToHost) == hipSuccess));
  CHECK((seen == second));
  REQUIRE((hipFree(other) == hipSuccess));
  REQUIRE((hipFree(device) == hipSuccess));
}

TEST_CASE("HIP device directions need an allocation on one side, as on the RX 6550M", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  void *pinned = nullptr;
  void *device = nullptr;
  REQUIRE((hipHostMalloc(&pinned, 16, 0) == hipSuccess));
  REQUIRE((hipMalloc(&device, 16) == hipSuccess));
  const std::array<uint32_t, 4> source{1, 2, 3, 4};
  std::array<uint32_t, 4> plain{};
  for (const auto kind : {hipMemcpyHostToDevice, hipMemcpyDeviceToHost, hipMemcpyDeviceToDevice}) {
    CAPTURE(static_cast<int>(kind));
    CHECK((hipMemcpy(plain.data(), source.data(), sizeof(source), kind) == hipErrorInvalidValue));
    CHECK((hipMemcpyAsync(plain.data(), source.data(), sizeof(source), kind, nullptr) == hipErrorInvalidValue));
    CHECK((plain == std::array<uint32_t, 4>{}));
    CHECK((hipMemcpy(pinned, source.data(), sizeof(source), kind) == hipSuccess));
    CHECK((hipMemcpy(device, source.data(), sizeof(source), kind) == hipSuccess));
    CHECK((hipMemcpy(plain.data(), device, sizeof(plain), kind) == hipSuccess));
    CHECK((plain == source));
    plain = {};
  }
  for (const auto kind : {hipMemcpyHostToHost, hipMemcpyDefault}) {
    CAPTURE(static_cast<int>(kind));
    CHECK((hipMemcpy(plain.data(), source.data(), sizeof(source), kind) == hipSuccess));
    CHECK((plain == source));
    plain = {};
  }
  REQUIRE((hipFree(device) == hipSuccess));
  REQUIRE((hipHostFree(pinned) == hipSuccess));
}

namespace {

void assertionLaunch() {
  gemstone_test::RpcFixture fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  const auto image = gemstone::hsa::test::codeObjectFixture(1, true, true);
  hipModule_t module{};
  hipFunction_t function{};
  REQUIRE((hipModuleLoadData(&module, image.data()) == hipSuccess));
  REQUIRE((hipModuleGetFunction(&function, module, "add") == hipSuccess));
  void *output = nullptr;
  REQUIRE((hipMalloc(&output, sizeof(uint32_t)) == hipSuccess));
  uint32_t seed = 1;
  fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = seed});
  fixture.failNextCompletion(gemstone::execution::FailureKind::AssertionFailed);
  fixture.printOnCompletion("device assertion text\n");
  void *arguments[] = {&output, &seed};
  REQUIRE((hipModuleLaunchKernel(function, 1, 1, 1, 1, 1, 1, 0, nullptr, arguments, nullptr) == hipSuccess));
  std::fprintf(stderr, "synchronise=%d\n", static_cast<int>(hipDeviceSynchronize()));
  std::fflush(stderr);
}

} // namespace

TEST_CASE("HIP assertion child", "[.]") { assertionLaunch(); }

TEST_CASE("HIP device assertions print the execution failure", "[hip]") {
  const auto outcome = gemstone_test::runChildTest("HIP assertion child");
  CHECK(outcome.signal == 0);
  CHECK(outcome.exitCode == 0);
  CHECK(outcome.output.contains("completion failed"));
  CHECK(outcome.output.contains("device assertion text"));
  CHECK(outcome.output.contains("synchronise=719"));
}

TEST_CASE("HIP queue fault aborts silently when the queue fault message is disabled", "[hip]") {
  const gemstone_test::Environment quiet("HSA_ENABLE_QUEUE_FAULT_MESSAGE", "0");
  const auto outcome = gemstone_test::runChildTest("HIP fault child IllegalInstruction");
  CHECK((outcome.signal == SIGABRT));
  CHECK(!outcome.output.contains("inactivated due to async error"));
}

namespace {

struct BuildSession {
  gemstone_test::RpcFixture fixture;
  const gemstone_test::RpcEnvironment environment{fixture};
  hipModule_t module{};
  hipFunction_t function{};
  void *output = nullptr;
  uint32_t seed = 1;

  BuildSession() {
    const auto image = gemstone::hsa::test::codeObjectFixture(1, true, true);
    REQUIRE((hipModuleLoadData(&module, image.data()) == hipSuccess));
    REQUIRE((hipModuleGetFunction(&function, module, "add") == hipSuccess));
    REQUIRE((hipMalloc(&output, sizeof(uint32_t)) == hipSuccess));
  }
  ~BuildSession() {
    (void)hipFree(output);
    (void)hipModuleUnload(module);
  }
  hipError_t launch() {
    fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = seed});
    void *arguments[] = {&output, &seed};
    return hipModuleLaunchKernel(function, 1, 1, 1, 1, 1, 1, 0, nullptr, arguments, nullptr);
  }
};

} // namespace

TEST_CASE("HIP kernels that fail to build fail their launch, leaving the following synchronisation clean", "[hip]") {
  using gemstone::execution::FailureKind;
  const struct {
    FailureKind kind;
    hipError_t expected;
  } cases[]{
      {.kind = FailureKind::InvalidProgram, .expected = hipErrorInvalidImage},
      {.kind = FailureKind::Unsupported, .expected = hipErrorNotSupported},
      {.kind = FailureKind::InvalidRequest, .expected = hipErrorInvalidValue},
      {.kind = FailureKind::NotFound, .expected = hipErrorNotFound},
      {.kind = FailureKind::OutOfResources, .expected = hipErrorLaunchOutOfResources},
      {.kind = FailureKind::Failed, .expected = hipErrorLaunchFailure},
  };
  BuildSession session;
  for (const auto &[kind, expected] : cases) {
    CAPTURE(static_cast<int>(kind));
    session.fixture.rejectNext(gemstone::execution::operation::BuildKernel, kind);
    CHECK((session.launch() == expected));
    CHECK((hipGetLastError() == expected));
    CHECK((hipDeviceSynchronize() == hipSuccess));
    CHECK((hipGetLastError() == hipSuccess));
    CHECK((session.fixture.kernelBuilds == 0));
  }
}

TEST_CASE("HIP kernels build again after a rejected build, then stop", "[hip]") {
  BuildSession session;
  CHECK((session.fixture.kernelBuilds == 0));
  session.fixture.rejectNext(gemstone::execution::operation::BuildKernel, gemstone::execution::FailureKind::InvalidProgram);
  CHECK((session.launch() == hipErrorInvalidImage));
  CHECK((session.fixture.kernelBuilds == 0));
  for (uint32_t launch = 0; launch < 3; ++launch) {
    REQUIRE((session.launch() == hipSuccess));
    CHECK((hipDeviceSynchronize() == hipSuccess));
    CHECK((session.fixture.kernelBuilds == 1));
    ++session.seed;
  }
}

TEST_CASE("HIP module loads report a rejected code object synchronously", "[hip]") {
  using gemstone::execution::FailureKind;
  gemstone_test::RpcFixture fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  const auto image = gemstone::hsa::test::codeObjectFixture(1, true, true);
  for (const auto operation : {gemstone::execution::operation::LoadProgram, gemstone::execution::operation::DescribeProgram,
                               gemstone::execution::operation::DescribeKernel}) {
    CAPTURE(std::string(operation));
    hipModule_t module{};
    fixture.rejectNext(operation, FailureKind::InvalidProgram);
    CHECK((hipModuleLoadData(&module, image.data()) == hipErrorInvalidImage));
    CHECK((module == nullptr));
    CHECK((hipGetLastError() == hipErrorInvalidImage));
    CHECK((hipDeviceSynchronize() == hipSuccess));
    CHECK((hipGetLastError() == hipSuccess));
  }
}

TEST_CASE("HIP pointer attributes", "[hip]") { pointerAttributes(); }

TEST_CASE("HIP registered host memory exposes its device pointer", "[hip][unified-memory]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  const gemstone_test::Environment paging(gemstone::environment::SystemPagingOn, nullptr);
  std::array<uint32_t, 8> host{11, 22, 33, 44, 55, 66, 77, 88};
  REQUIRE((hipHostRegister(host.data(), sizeof(host), hipHostRegisterMapped) == hipSuccess));
  void *device = nullptr;
  const auto status = hipHostGetDevicePointer(&device, host.data(), 0);
  CHECK((status == hipSuccess));
  if (status == hipSuccess) {
    uint32_t observed = 0;
    REQUIRE((hipMemcpy(&observed, static_cast<uint32_t *>(device) + 2, sizeof(observed), hipMemcpyDeviceToHost) == hipSuccess));
    CHECK((observed == host[2]));
  }
  REQUIRE((hipHostUnregister(host.data()) == hipSuccess));
}

TEST_CASE("HIP allocated mapped host memory exposes its device pointer", "[hip][unified-memory]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  void *host = nullptr;
  REQUIRE((hipHostMalloc(&host, 64, hipHostMallocMapped) == hipSuccess));
  void *device = nullptr;
  CHECK((hipHostGetDevicePointer(&device, host, 0) == hipSuccess));
  CHECK((device != nullptr));
  REQUIRE((hipHostFree(host) == hipSuccess));
}

TEST_CASE("HIP registered host flags round trip", "[hip][unified-memory]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  std::array<uint32_t, 8> host{};
  const unsigned requested = hipHostRegisterMapped | hipHostRegisterPortable;
  REQUIRE((hipHostRegister(host.data(), sizeof(host), requested) == hipSuccess));
  unsigned flags = 0;
  CHECK((hipHostGetFlags(&flags, host.data()) == hipSuccess));
  CHECK((flags == requested));
  REQUIRE((hipHostUnregister(host.data()) == hipSuccess));
}

TEST_CASE("HIP registered subranges retain ownership and permit address reuse", "[hip][unified-memory]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  const gemstone_test::Environment paging(gemstone::environment::SystemPagingOn, nullptr);
  std::array<uint32_t, 16> host{};
  for (unsigned iteration = 0; iteration < 3; ++iteration) {
    REQUIRE((hipHostRegister(host.data() + 1, 4 * sizeof(uint32_t), 0) == hipSuccess));
    REQUIRE((hipHostRegister(host.data() + 9, 4 * sizeof(uint32_t), 0) == hipSuccess));
    REQUIRE((hipHostUnregister(host.data() + 1) == hipSuccess));
    hipPointerAttribute_t info{};
    REQUIRE((hipPointerGetAttributes(&info, host.data() + 10) == hipSuccess));
    CHECK((info.type == hipMemoryTypeHost));
    REQUIRE((hipHostUnregister(host.data() + 9) == hipSuccess));
    host[1] = iteration;
    REQUIRE((hipPointerGetAttributes(&info, host.data() + 1) == hipSuccess));
    CHECK((info.type == hipMemoryTypeUnregistered && info.device == hipInvalidDeviceId));
  }
}

namespace {
void unifiedMemoryRoundTrip(unsigned kind) {
  gemstone_test::RpcFixture fixture;
  fixture.kernelMetadata(
      12, 2, {{.width = 8, .offset = 0, .kind = 2, .containsPointers = 0}, {.width = 4, .offset = 8, .kind = 1, .containsPointers = 0}});
  const gemstone_test::RpcEnvironment environment(fixture);
  const gemstone_test::Environment paging(gemstone::environment::SystemPagingOn, nullptr);
  std::array<uint32_t, 16> storage{};
  void *memory = storage.data();
  if (kind == 0) REQUIRE((hipMallocManaged(&memory, sizeof(storage)) == hipSuccess));
  else if (kind == 1) REQUIRE((hipHostMalloc(&memory, sizeof(storage), 0) == hipSuccess));
  else REQUIRE((hipHostRegister(memory, sizeof(storage), 0) == hipSuccess));
  fixture.checkHostBacked(memory);
  const auto image = gemstone::hsa::test::codeObjectFixture(1, true, true);
  hipModule_t module = nullptr;
  hipFunction_t kernel = nullptr;
  REQUIRE((hipModuleLoadData(&module, image.data()) == hipSuccess));
  REQUIRE((hipModuleGetFunction(&kernel, module, "add") == hipSuccess));
  auto *host = static_cast<uint32_t *>(memory);
  for (uint32_t seed : {11U, 71U, 93U}) {
    std::fill_n(host, 16, 0xa5a5a5a5U);
    const uint64_t input = static_cast<uint64_t>(seed) * 0x100000001ULL;
    std::memcpy(host + 8, &input, sizeof(input));
    auto *interior = host + 1;
    void *arguments[] = {&interior, &seed};
    fixture.expect({.local = 4, .groups = 1, .global = 4, .offset = 0, .seed = seed});
    REQUIRE((hipModuleLaunchKernel(kernel, 1, 1, 1, 4, 1, 1, 0, nullptr, arguments, nullptr) == hipSuccess));
    REQUIRE((hipDeviceSynchronize() == hipSuccess));
    for (unsigned index = 0; index < 4; ++index)
      CHECK((host[index + 1] == seed + index));
    CHECK((host[0] == 0xa5a5a5a5U && host[5] == 0xa5a5a5a5U));
    fixture.checkAllocationWord(memory, 8 * sizeof(uint32_t), input);
    fixture.check();
  }
  REQUIRE((hipModuleUnload(module) == hipSuccess));
  if (kind == 0) REQUIRE((hipFree(memory) == hipSuccess));
  else if (kind == 1) REQUIRE((hipHostFree(memory) == hipSuccess));
  else REQUIRE((hipHostUnregister(memory) == hipSuccess));
}
} // namespace

TEST_CASE("HIP managed interior kernel writes and host edits round trip", "[hip][unified-memory]") { unifiedMemoryRoundTrip(0); }

TEST_CASE("HIP pinned interior kernel writes and host edits round trip", "[hip][unified-memory]") { unifiedMemoryRoundTrip(1); }

TEST_CASE("HIP registered interior kernel writes and host edits round trip", "[hip][unified-memory]") { unifiedMemoryRoundTrip(2); }

TEST_CASE("HIP free waits for queued memory uses", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  gemstone_test::queuedLifetime(
      [](size_t size) {
        void *p{};
        REQUIRE(hipMalloc(&p, size) == hipSuccess);
        return p;
      },
      [](size_t size) {
        void *p{};
        REQUIRE(hipHostMalloc(&p, size, 0) == hipSuccess);
        return std::shared_ptr<void>(p, [](void *q) { CHECK(hipHostFree(q) == hipSuccess); });
      },
      [](void *dst, const void *src, size_t size, bool upload) {
        REQUIRE(hipMemcpyAsync(dst, src, size, upload ? hipMemcpyHostToDevice : hipMemcpyDeviceToHost, nullptr) == hipSuccess);
      },
      [](void (*callback)(void *), void *data) {
        struct Callback {
          void (*function)(void *);
          void *data;
        };
        auto *owned = new Callback{.function = callback, .data = data};
        REQUIRE(hipStreamAddCallback(
                    nullptr,
                    [](hipStream_t, hipError_t, void *p) {
                      std::unique_ptr<Callback> callback(static_cast<Callback *>(p));
                      callback->function(callback->data);
                    },
                    owned, 0)
                == hipSuccess);
      },
      [](void *p) { return hipFree(p); });
}

extern "C" void **__hipRegisterFatBinary(const void *);
extern "C" void __hipRegisterVar(void **, void *, char *, char *, int, size_t, int, int);
extern "C" void __hipRegisterManagedVar(void *, void **, void *, const char *, size_t, unsigned);
extern "C" void __hipRegisterFunction(void **, const void *, char *, const char *, unsigned int, void *, void *, void *, void *, int *);
extern "C" void __hipUnregisterFatBinary(void **);

namespace {

using gemstone::hip::test::offloadBundle;

void occupancyStub() {}

int primaryActive() {
  unsigned int flags = 1;
  int active = -1;
  REQUIRE((hipDevicePrimaryCtxGetState(0, &flags, &active) == hipSuccess));
  REQUIRE((flags == 0));
  return active;
}

struct Held {
  void *device = nullptr;
  void *pinned = nullptr;
  void *managed = nullptr;
  std::array<uint32_t, 16> registered{};
  hipStream_t stream = nullptr;
  hipEvent_t event = nullptr;
  hipModule_t module = nullptr;
  hipFunction_t function = nullptr;
};

void hold(Held &held, const std::vector<uint8_t> &image) {
  REQUIRE((hipMalloc(&held.device, 64) == hipSuccess));
  REQUIRE((hipHostMalloc(&held.pinned, 64, 0) == hipSuccess));
  REQUIRE((hipMallocManaged(&held.managed, 64, hipMemAttachGlobal) == hipSuccess));
  REQUIRE((hipHostRegister(held.registered.data(), sizeof(held.registered), 0) == hipSuccess));
  REQUIRE((hipStreamCreate(&held.stream) == hipSuccess));
  REQUIRE((hipEventCreate(&held.event) == hipSuccess));
  REQUIRE((hipEventRecord(held.event, held.stream) == hipSuccess));
  REQUIRE((hipModuleLoadData(&held.module, image.data()) == hipSuccess));
  REQUIRE((hipModuleGetFunction(&held.function, held.module, "add") == hipSuccess));
}

void launchAdd(gemstone_test::RpcFixture &fixture, hipFunction_t function) {
  void *output = nullptr;
  REQUIRE((hipMalloc(&output, sizeof(uint32_t)) == hipSuccess));
  uint32_t seed = 1;
  fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = seed});
  void *arguments[] = {&output, &seed};
  REQUIRE((hipModuleLaunchKernel(function, 1, 1, 1, 1, 1, 1, 0, nullptr, arguments, nullptr) == hipSuccess));
  REQUIRE((hipDeviceSynchronize() == hipSuccess));
  fixture.check();
  REQUIRE((hipFree(output) == hipSuccess));
}

struct Gate {
  std::atomic_bool open{false};
  std::atomic_bool passed{false};
};

void waitAtGate(void *data) {
  auto &gate = *static_cast<Gate *>(data);
  const auto deadline = std::chrono::steady_clock::now() + gemstone_test::scaled(std::chrono::seconds(5));
  while (!gate.open && std::chrono::steady_clock::now() < deadline)
    std::this_thread::sleep_for(std::chrono::milliseconds(1));
  gate.passed = true;
}

void finishLate(void *data) {
  std::this_thread::sleep_for(std::chrono::milliseconds(100));
  *static_cast<std::atomic_bool *>(data) = true;
}

} // namespace

TEST_CASE("HIP primary context state turns active with the first use of the device, as on the RX 6550M", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  REQUIRE((hipInit(0) == hipSuccess));
  CHECK((primaryActive() == 0));
  hipCtx_t primary = nullptr;
  hipCtx_t created = nullptr;
  REQUIRE((hipDevicePrimaryCtxRetain(&primary, 0) == hipSuccess));
  REQUIRE((hipCtxCreate(&created, 0, 0) == hipSuccess));
  CHECK((created == primary));
  hipStream_t stream = nullptr;
  hipEvent_t event = nullptr;
  REQUIRE((hipStreamCreate(&stream) == hipSuccess));
  REQUIRE((hipEventCreate(&event) == hipSuccess));
  REQUIRE((hipStreamSynchronize(stream) == hipSuccess));
  void *managed = nullptr;
  REQUIRE((hipMallocManaged(&managed, 64, hipMemAttachGlobal) == hipSuccess));
  std::array<uint32_t, 16> host{};
  REQUIRE((hipHostRegister(host.data(), sizeof(host), 0) == hipSuccess));
  const auto image = gemstone::hsa::test::codeObjectFixture(1, true, true);
  hipModule_t module = nullptr;
  REQUIRE((hipModuleLoadData(&module, image.data()) == hipSuccess));
  CHECK((primaryActive() == 0));
  void *memory = nullptr;
  REQUIRE((hipMalloc(&memory, 64) == hipSuccess));
  CHECK((primaryActive() == 1));
  REQUIRE((hipFree(memory) == hipSuccess));
  REQUIRE((hipDevicePrimaryCtxRelease(0) == hipSuccess));
  REQUIRE((hipDeviceReset() == hipSuccess));
  CHECK((primaryActive() == 1));
}

TEST_CASE("HIP pinned host memory activates the primary context, as on the RX 6550M", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  REQUIRE((hipInit(0) == hipSuccess));
  CHECK((primaryActive() == 0));
  void *pinned = nullptr;
  REQUIRE((hipHostMalloc(&pinned, 64, 0) == hipSuccess));
  CHECK((primaryActive() == 1));
  REQUIRE((hipHostFree(pinned) == hipSuccess));
}

TEST_CASE("HIP queued work activates the primary context, as on the RX 6550M", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  REQUIRE((hipInit(0) == hipSuccess));
  hipEvent_t event = nullptr;
  REQUIRE((hipEventCreate(&event) == hipSuccess));
  CHECK((primaryActive() == 0));
  REQUIRE((hipEventRecord(event, nullptr) == hipSuccess));
  CHECK((primaryActive() == 1));
  REQUIRE((hipEventDestroy(event) == hipSuccess));
}

TEST_CASE("HIP primary context calls answer for their arguments alone, as on the RX 6550M", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  REQUIRE((hipInit(0) == hipSuccess));
  CHECK((hipDevicePrimaryCtxRelease(0) == hipSuccess));
  CHECK((hipDevicePrimaryCtxRelease(0) == hipSuccess));
  CHECK((hipDevicePrimaryCtxReset(0) == hipSuccess));
  hipCtx_t first = nullptr;
  hipCtx_t second = nullptr;
  CHECK((hipDevicePrimaryCtxRetain(nullptr, 0) == hipErrorInvalidValue));
  CHECK((hipDevicePrimaryCtxRetain(nullptr, 7) == hipErrorInvalidDevice));
  CHECK((hipDevicePrimaryCtxRetain(&first, -1) == hipErrorInvalidDevice));
  REQUIRE((hipDevicePrimaryCtxRetain(&first, 0) == hipSuccess));
  REQUIRE((hipDevicePrimaryCtxRetain(&second, 0) == hipSuccess));
  CHECK((first == second));
  CHECK((hipDevicePrimaryCtxRelease(-1) == hipErrorInvalidDevice));
  CHECK((hipDevicePrimaryCtxRelease(7) == hipErrorInvalidDevice));
  CHECK((hipDevicePrimaryCtxReset(7) == hipSuccess));
  CHECK((hipDevicePrimaryCtxGetState(7, nullptr, nullptr) == hipErrorInvalidDevice));
  CHECK((hipDevicePrimaryCtxGetState(0, nullptr, nullptr) == hipSuccess));
  CHECK((hipDevicePrimaryCtxSetFlags(0, hipDeviceScheduleBlockingSync) == hipErrorContextAlreadyInUse));
  CHECK((hipDevicePrimaryCtxSetFlags(0, 0) == hipErrorContextAlreadyInUse));
  CHECK((hipDevicePrimaryCtxSetFlags(7, 0) == hipErrorInvalidDevice));
  CHECK((primaryActive() == 0));
  hipDevice_t device = -5;
  CHECK((hipCtxGetDevice(nullptr) == hipErrorInvalidValue));
  CHECK((hipCtxGetDevice(&device) == hipSuccess));
  CHECK((device == 0));
  CHECK((hipCtxSynchronize() == hipErrorNotSupported));
  CHECK((hipCtxDestroy(nullptr) == hipErrorInvalidValue));
}

TEST_CASE("HIP context destroy pops the calling thread's stack, as on the RX 6550M", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  REQUIRE((hipInit(0) == hipSuccess));
  hipCtx_t popped = nullptr;
  CHECK((hipCtxPopCurrent(&popped) == hipErrorInvalidContext));
  hipCtx_t first = nullptr;
  hipCtx_t second = nullptr;
  REQUIRE((hipCtxCreate(&first, 0, 0) == hipSuccess));
  CHECK((hipCtxDestroy(first) == hipSuccess));
  CHECK((hipCtxDestroy(first) == hipSuccess));
  CHECK((hipCtxPopCurrent(&popped) == hipErrorInvalidContext));
  REQUIRE((hipCtxCreate(&first, 0, 0) == hipSuccess));
  REQUIRE((hipCtxCreate(&second, 0, 0) == hipSuccess));
  CHECK((hipCtxDestroy(second) == hipSuccess));
  CHECK((hipCtxPopCurrent(&popped) == hipSuccess));
  CHECK((popped == first));
  CHECK((hipCtxPopCurrent(&popped) == hipErrorInvalidContext));
  REQUIRE((hipCtxPushCurrent(first) == hipSuccess));
  CHECK((hipCtxDestroy(first) == hipSuccess));
  CHECK((hipCtxPopCurrent(&popped) == hipErrorInvalidContext));
}

TEST_CASE("HIP primary release, primary reset, and context destroy keep what a context holds, as on the RX 6550M", "[hip]") {
  gemstone_test::RpcFixture fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  hipCtx_t primary = nullptr;
  hipCtx_t created = nullptr;
  REQUIRE((hipDevicePrimaryCtxRetain(&primary, 0) == hipSuccess));
  REQUIRE((hipCtxCreate(&created, 0, 0) == hipSuccess));
  const auto image = gemstone::hsa::test::codeObjectFixture(1, true, true);
  Held held;
  hold(held, image);
  Gate gate;
  REQUIRE((hipLaunchHostFunc(held.stream, waitAtGate, &gate) == hipSuccess));
  CHECK((hipDevicePrimaryCtxRelease(0) == hipSuccess));
  CHECK((hipDevicePrimaryCtxRelease(0) == hipSuccess));
  CHECK((hipDevicePrimaryCtxReset(0) == hipSuccess));
  CHECK((hipCtxDestroy(created) == hipSuccess));
  CHECK((hipCtxDestroy(primary) == hipSuccess));
  CHECK_FALSE(gate.passed.load());
  gate.open = true;
  CHECK((hipStreamSynchronize(held.stream) == hipSuccess));
  CHECK((hipEventQuery(held.event) == hipSuccess));
  hipFunction_t again = nullptr;
  CHECK((hipModuleGetFunction(&again, held.module, "add") == hipSuccess));
  launchAdd(fixture, held.function);
  CHECK((primaryActive() == 1));
  CHECK((hipMemsetD8(held.device, 2, 16) == hipSuccess));
  CHECK((hipFree(held.device) == hipSuccess));
  CHECK((hipFree(held.managed) == hipSuccess));
  CHECK((hipHostFree(held.pinned) == hipSuccess));
  CHECK((hipHostUnregister(held.registered.data()) == hipSuccess));
  CHECK((hipStreamDestroy(held.stream) == hipSuccess));
  CHECK((hipEventDestroy(held.event) == hipSuccess));
  CHECK((hipModuleUnload(held.module) == hipSuccess));
}

TEST_CASE("HIP device reset frees every allocation and keeps events and modules, as on the RX 6550M", "[hip]") {
  gemstone_test::RpcFixture fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  const auto image = gemstone::hsa::test::codeObjectFixture(1, true, true);
  const auto bundle = offloadBundle(image);
  const std::array<const void *, 3> wrapper{nullptr, bundle.data(), nullptr};
  void **const token = __hipRegisterFatBinary(wrapper.data());
  __hipRegisterFunction(token, reinterpret_cast<const void *>(&occupancyStub), nullptr, "add", 0, nullptr, nullptr, nullptr, nullptr,
                        nullptr);
  Held held;
  hold(held, image);
  void *pooled = nullptr;
  REQUIRE((hipMallocAsync(&pooled, 4096, nullptr) == hipSuccess));
  REQUIRE((hipStreamSynchronize(nullptr) == hipSuccess));
  hipMemPool_t pool = nullptr;
  REQUIRE((hipDeviceGetDefaultMemPool(&pool, 0) == hipSuccess));
  const auto usage = [&](hipMemPoolAttr attribute) {
    uint64_t value = 1;
    REQUIRE((hipMemPoolGetAttribute(pool, attribute, &value) == hipSuccess));
    return value;
  };
  CHECK((usage(hipMemPoolAttrUsedMemCurrent) >= 4096));
  const hipChannelFormatDesc format{.x = 32, .y = 0, .z = 0, .w = 0, .f = hipChannelFormatKindSigned};
  hipArray_t array = nullptr;
  REQUIRE((hipMallocArray(&array, &format, 16, 16, 0) == hipSuccess));
  hipMipmappedArray_t mipmapped = nullptr;
  REQUIRE((hipMallocMipmappedArray(&mipmapped, &format, hipExtent{16, 16, 0}, 3, 0) == hipSuccess));
  std::atomic_bool finished{false};
  REQUIRE((hipLaunchHostFunc(held.stream, finishLate, &finished) == hipSuccess));

  REQUIRE((hipDeviceReset() == hipSuccess));
  CHECK(finished.load());
  for (void *pointer : {held.device, held.pinned, held.managed, static_cast<void *>(held.registered.data()), pooled}) {
    hipPointerAttribute_t attributes{};
    CHECK((hipPointerGetAttributes(&attributes, pointer) == hipSuccess));
    CHECK((attributes.type == hipMemoryTypeUnregistered && attributes.device == hipInvalidDeviceId));
    hipDeviceptr_t base = nullptr;
    size_t size = 0;
    CHECK((hipMemGetAddressRange(&base, &size, pointer) == hipErrorNotFound));
  }
  unsigned int flags = 0;
  void *alias = nullptr;
  CHECK((hipHostGetFlags(&flags, held.pinned) == hipErrorInvalidValue));
  CHECK((hipHostGetDevicePointer(&alias, held.pinned, 0) == hipErrorInvalidValue));
  CHECK((hipHostGetDevicePointer(&alias, held.registered.data(), 0) == hipErrorInvalidValue));
  CHECK((hipMemsetD8(held.device, 2, 16) == hipErrorInvalidValue));
  CHECK((hipMemsetD32(held.device, 2, 4) == hipErrorInvalidValue));
  CHECK((hipFree(held.device) == hipErrorInvalidValue));
  CHECK((hipFree(held.managed) == hipErrorInvalidValue));
  CHECK((hipHostFree(held.pinned) == hipErrorInvalidValue));
  CHECK((hipHostUnregister(held.registered.data()) == hipErrorHostMemoryNotRegistered));
  CHECK((hipHostRegister(held.registered.data(), sizeof(held.registered), 0) == hipSuccess));
  CHECK((hipHostUnregister(held.registered.data()) == hipSuccess));
  CHECK((usage(hipMemPoolAttrUsedMemCurrent) == 0));
  CHECK((usage(hipMemPoolAttrUsedMemHigh) == 0));
  void *replacement = nullptr;
  REQUIRE((hipMalloc(&replacement, 1024) == hipSuccess));
  CHECK((hipFreeArray(array) == hipSuccess));
  CHECK((hipFreeMipmappedArray(mipmapped) == hipSuccess));
  CHECK((hipMemsetD8(replacement, 1, 1024) == hipSuccess));
  CHECK((hipFree(replacement) == hipSuccess));
  CHECK((hipStreamQuery(held.stream) == hipErrorInvalidResourceHandle));
  CHECK((hipEventQuery(held.event) == hipSuccess));
  CHECK((hipEventSynchronize(held.event) == hipSuccess));
  CHECK((hipEventRecord(held.event, nullptr) == hipSuccess));
  CHECK((hipEventSynchronize(held.event) == hipSuccess));
  CHECK((hipEventDestroy(held.event) == hipSuccess));
  hipFunction_t again = nullptr;
  CHECK((hipModuleGetFunction(&again, held.module, "add") == hipSuccess));
  launchAdd(fixture, held.function);
  void *output = nullptr;
  REQUIRE((hipMalloc(&output, sizeof(uint32_t)) == hipSuccess));
  uint32_t seed = 1;
  fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = seed});
  void *arguments[] = {&output, &seed};
  CHECK((hipLaunchKernel(reinterpret_cast<const void *>(&occupancyStub), dim3(1), dim3(1), arguments, 0, nullptr) == hipSuccess));
  CHECK((hipDeviceSynchronize() == hipSuccess));
  fixture.check();
  CHECK((hipFree(output) == hipSuccess));
  CHECK((hipModuleUnload(held.module) == hipSuccess));
  __hipUnregisterFatBinary(token);
}

TEST_CASE("HIP frees take any allocation once, as on the RX 6550M", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  void *memory = nullptr;
  REQUIRE((hipMalloc(&memory, 64) == hipSuccess));
  CHECK((hipFree(memory) == hipSuccess));
  CHECK((hipFree(memory) == hipErrorInvalidValue));
  int local = 0;
  CHECK((hipFree(&local) == hipErrorInvalidValue));
  void *pinned = nullptr;
  REQUIRE((hipHostMalloc(&pinned, 64, 0) == hipSuccess));
  CHECK((hipFree(pinned) == hipSuccess));
  CHECK((hipHostFree(pinned) == hipErrorInvalidValue));
  void *managed = nullptr;
  REQUIRE((hipMallocManaged(&managed, 64, hipMemAttachGlobal) == hipSuccess));
  CHECK((hipFree(managed) == hipSuccess));
  CHECK((hipFree(managed) == hipErrorInvalidValue));
}

TEST_CASE("HIP module loads a code object from a file", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  const auto image = gemstone::hsa::test::codeObjectFixture(1, true, true);
  const auto path =
      (std::filesystem::temp_directory_path() / ("gemstone_hip_module_" + std::to_string(gemstone::platform::processId()) + ".co"))
          .string();
  {
    std::ofstream file(path, std::ios::binary);
    file.write(reinterpret_cast<const char *>(image.data()), static_cast<std::streamsize>(image.size()));
  }
  const auto truncated = path + ".short";
  {
    std::ofstream file(truncated, std::ios::binary);
    file << "ELF";
  }
  hipModule_t module = nullptr;
  const auto loaded = hipModuleLoad(&module, path.c_str());
  hipModule_t missing = nullptr;
  const auto notFound = hipModuleLoad(&missing, (path + ".missing").c_str());
  hipModule_t invalid = nullptr;
  const auto shortImage = hipModuleLoad(&invalid, truncated.c_str());
  std::filesystem::remove(path);
  std::filesystem::remove(truncated);
  REQUIRE((loaded == hipSuccess));
  CHECK((notFound == hipErrorFileNotFound));
  CHECK((missing == nullptr));
  CHECK((shortImage == hipErrorInvalidImage));
  CHECK((invalid == nullptr));
  hipFunction_t function = nullptr;
  REQUIRE((hipModuleGetFunction(&function, module, "add") == hipSuccess));
  REQUIRE((hipModuleUnload(module) == hipSuccess));
}

TEST_CASE("HIP bundle selection accepts only the canonical image of an ISA family", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  gemstone_test::RpcEnvironment const environment(fixture);
  const auto image = gemstone::hsa::test::codeObjectFixture(1, true, true);
  {
    const gemstone_test::Environment target(gemstone::environment::TargetArch, "gfx1036");
    const auto bundle = offloadBundle(image, "gfx1030");
    hipModule_t module = nullptr;
    REQUIRE((hipModuleLoadData(&module, bundle.data()) == hipSuccess));
    REQUIRE((hipModuleUnload(module) == hipSuccess));
  }
  for (const auto &[target, bundled] : {std::pair{"gfx1011", "gfx1010"}, std::pair{"gfx1102", "gfx1101"}}) {
    const gemstone_test::Environment arch(gemstone::environment::TargetArch, target);
    const auto bundle = offloadBundle(image, bundled);
    hipModule_t module = nullptr;
    CHECK((hipModuleLoadData(&module, bundle.data()) == hipErrorInvalidImage));
    CHECK((module == nullptr));
  }
}

TEST_CASE("HIP bundle selection prefers a specific image and falls back to the family generic", "[hip]") {
  gemstone_test::RpcFixture fixture;
  gemstone_test::RpcEnvironment const environment(fixture);
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "gfx1036");
  const auto specific = gemstone::hsa::test::codeObjectFixture(1, true, true);
  auto generic = specific;
  generic.push_back(0);
  {
    const auto bundle = offloadBundle({{"gfx10-3-generic", generic}, {"gfx1036", specific}});
    hipModule_t module = nullptr;
    REQUIRE((hipModuleLoadData(&module, bundle.data()) == hipSuccess));
    CHECK((fixture.lastProgramImage() == specific));
    REQUIRE((hipModuleUnload(module) == hipSuccess));
  }
  {
    const auto bundle = offloadBundle({{"gfx10-3-generic", generic}});
    hipModule_t module = nullptr;
    REQUIRE((hipModuleLoadData(&module, bundle.data()) == hipSuccess));
    CHECK((fixture.lastProgramImage() == generic));
    REQUIRE((hipModuleUnload(module) == hipSuccess));
  }
  {
    const auto bundle = offloadBundle({{"gfx11-generic", generic}});
    hipModule_t module = nullptr;
    CHECK((hipModuleLoadData(&module, bundle.data()) == hipErrorInvalidImage));
    CHECK((module == nullptr));
  }
}

static hipError_t loadStatus(const std::vector<uint8_t> &image) {
  hipModule_t module = nullptr;
  const auto status = hipModuleLoadData(&module, image.data());
  CHECK((hipGetLastError() == status));
  if (module) REQUIRE((hipModuleUnload(module) == hipSuccess));
  return status;
}

TEST_CASE("HIP module loads refuse code with the codes a card gives", "[hip]") {
  gemstone_test::RpcFixture fixture;
  gemstone_test::RpcEnvironment const environment(fixture);
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "gfx1034");
  const auto image = gemstone::hsa::test::codeObjectFixture(1, true, true, "gfx1034");
  CHECK((loadStatus(offloadBundle(image, "gfx1034")) == hipSuccess));
  CHECK((loadStatus(image) == hipSuccess));
  for (const auto *const other : {"gfx900", "gfx1010", "gfx10-1-generic"}) {
    CAPTURE(other);
    CHECK((loadStatus(offloadBundle(image, other)) == hipErrorInvalidImage));
    CHECK((loadStatus(gemstone::hsa::test::codeObjectFixture(1, true, true, other)) == hipErrorNoBinaryForGpu));
  }
  fixture.rejectNext(gemstone::execution::operation::LoadProgram, gemstone::execution::FailureKind::InvalidProgram);
  CHECK((loadStatus(offloadBundle(image, "gfx1034")) == hipErrorInvalidKernelFile));
}

TEST_CASE("HIP loads the gfx1030 code of a bundle or a plain code object on the whole gfx103x family", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  gemstone_test::RpcEnvironment const environment(fixture);
  const auto image = gemstone::hsa::test::codeObjectFixture(1, true, true, "gfx1030");
  for (const auto *const member : {"gfx1031", "gfx1032", "gfx1033", "gfx1034", "gfx1035", "gfx1036"}) {
    CAPTURE(member);
    const gemstone_test::Environment target(gemstone::environment::TargetArch, member);
    CHECK((loadStatus(offloadBundle(image, "gfx1030")) == hipSuccess));
    CHECK((loadStatus(image) == hipSuccess));
    for (const auto *const outside : {"gfx900", "gfx1010", "gfx1100"}) {
      CAPTURE(outside);
      CHECK((loadStatus(gemstone::hsa::test::codeObjectFixture(1, true, true, outside)) == hipErrorNoBinaryForGpu));
    }
  }
}

TEST_CASE("HIP presents a card as the processor HSA_OVERRIDE_GFX_VERSION names", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  gemstone_test::RpcEnvironment const environment(fixture);
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "gfx1033");
  const gemstone_test::Environment overridden("HSA_OVERRIDE_GFX_VERSION", "10.3.0");
  hipDeviceProp_tR0600 properties{};
  REQUIRE((hipGetDevicePropertiesR0600(&properties, 0) == hipSuccess));
  CHECK((std::string(properties.gcnArchName) == "gfx1030"));
  CHECK((std::string(properties.name) == "Gemstone gfx1033"));
  CHECK((properties.major == 10));
  CHECK((properties.minor == 3));
  CHECK((loadStatus(gemstone::hsa::test::codeObjectFixture(1, true, true, "gfx1030")) == hipSuccess));
  CHECK((loadStatus(gemstone::hsa::test::codeObjectFixture(1, true, true, "gfx1033")) == hipErrorNoBinaryForGpu));
}

TEST_CASE("HIP loads family generic code on every member as a card does", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  gemstone_test::RpcEnvironment const environment(fixture);
  for (const auto &[member, generic] :
       {std::pair{"gfx90c", "gfx9-generic"}, std::pair{"gfx1010", "gfx10-1-generic"}, std::pair{"gfx1011", "gfx10-1-generic"},
        std::pair{"gfx1012", "gfx10-1-generic"}, std::pair{"gfx1013", "gfx10-1-generic"}, std::pair{"gfx1034", "gfx10-3-generic"}}) {
    CAPTURE(member);
    const gemstone_test::Environment target(gemstone::environment::TargetArch, member);
    const auto image = gemstone::hsa::test::codeObjectFixture(1, true, true, generic);
    CHECK((loadStatus(offloadBundle(image, generic)) == hipSuccess));
    CHECK((loadStatus(image) == hipSuccess));
  }
}

TEST_CASE("HIP refuses a truncated plain code object file with hipErrorInvalidImage", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  gemstone_test::RpcEnvironment const environment(fixture);
  const auto image = gemstone::hsa::test::codeObjectFixture(1, true, true);
  const auto path =
      (std::filesystem::temp_directory_path() / ("gemstone_hip_truncated_" + std::to_string(gemstone::platform::processId()) + ".co"))
          .string();
  for (const auto size : {image.size() - 1, image.size() / 2, sizeof(Elf64_Ehdr)}) {
    CAPTURE(size);
    {
      std::ofstream file(path, std::ios::binary | std::ios::trunc);
      file.write(reinterpret_cast<const char *>(image.data()), static_cast<std::streamsize>(size));
    }
    hipModule_t module = nullptr;
    CHECK((hipModuleLoad(&module, path.c_str()) == hipErrorInvalidImage));
    CHECK((module == nullptr));
  }
  std::filesystem::remove(path);
}

TEST_CASE("HIP symbol address and size resolve a registered device variable", "[hip]") {
  gemstone_test::RpcFixture fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  fixture.programCatalogue({}, {{.name = "arbitrary_data", .virtualAddress = 0x1004, .size = 8, .pointerOffsets = {}},
                                {.name = "arbitrary_bss", .virtualAddress = 0x2000, .size = 32, .pointerOffsets = {}}});
  fixture.expectGlobalBinding("arbitrary_data", 0, {5, 6, 7, 8, 9, 10, 11, 12});
  fixture.expectGlobalBinding("arbitrary_bss", 0, std::vector<uint8_t>(32));
  const auto bundle = offloadBundle(gemstone::hsa::test::variableObjectFixture());
  const std::array<const void *, 3> wrapper{nullptr, bundle.data(), nullptr};
  void **const token = __hipRegisterFatBinary(wrapper.data());
  std::array<uint8_t, 8> dataHost{};
  std::array<uint8_t, 32> bssHost{};
  std::array<char, 16> dataName{"arbitrary_data"};
  std::array<char, 16> bssName{"arbitrary_bss"};
  __hipRegisterVar(token, dataHost.data(), nullptr, dataName.data(), 0, dataHost.size(), 0, 0);
  __hipRegisterVar(token, bssHost.data(), nullptr, bssName.data(), 0, bssHost.size(), 0, 0);
  const void *const dataSymbol = dataHost.data();
  const void *const bssSymbol = bssHost.data();
  int unregistered = 0;
  const void *const unregisteredSymbol = &unregistered;
  void *address = nullptr;
  REQUIRE((hipGetSymbolAddress(&address, dataSymbol) == hipSuccess));
  CHECK((address != nullptr));
  size_t size = 0;
  REQUIRE((hipGetSymbolSize(&size, dataSymbol) == hipSuccess));
  CHECK((size == 8));
  REQUIRE((hipGetSymbolSize(&size, bssSymbol) == hipSuccess));
  CHECK((size == 32));
  fixture.checkGlobalBindings();
  CHECK((hipGetSymbolSize(&size, unregisteredSymbol) == hipErrorInvalidSymbol));
  CHECK((hipGetSymbolAddress(&address, unregisteredSymbol) == hipErrorInvalidSymbol));

  std::array<uint8_t, 8> source{};
  source.fill(0x11);
  {
    HeldHipStream held;
    REQUIRE((hipMemcpyToSymbolAsync(dataSymbol, source.data(), source.size(), 0, hipMemcpyHostToDevice, held.stream) == hipSuccess));
    source.fill(0xFF);
    held.release();
  }
  CHECK((std::all_of(dataHost.begin(), dataHost.end(), [](uint8_t byte) { return byte == 0x11; })));
  __hipUnregisterFatBinary(token);
}

TEST_CASE("HIP managed variable registration shares one address between host and device", "[hip]") {
  gemstone_test::RpcFixture fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  const auto allocationsBefore = fixture.allocationCount();
  fixture.programCatalogue({}, {{.name = "arbitrary_data", .virtualAddress = 0x1004, .size = 8, .pointerOffsets = {}}});
  fixture.expectGlobalBinding("arbitrary_data", 0, {});
  const auto bundle = offloadBundle(gemstone::hsa::test::variableObjectFixture());
  const std::array<const void *, 3> wrapper{nullptr, bundle.data(), nullptr};
  void **const token = __hipRegisterFatBinary(wrapper.data());
  std::array<uint8_t, 32> initial{};
  for (size_t index = 0; index < initial.size(); ++index)
    initial[index] = static_cast<uint8_t>(index + 1);
  std::array<char, 16> name{"arbitrary_data"};
  void *managed = nullptr;
  __hipRegisterManagedVar(token, &managed, initial.data(), name.data(), initial.size(), 32);
  REQUIRE((managed != nullptr));
  CHECK((fixture.allocationSizeOf(managed) >= initial.size()));
  for (size_t index = 0; index < initial.size(); ++index)
    CHECK(static_cast<uint8_t *>(managed)[index] == initial[index]);

  const void *const managedSymbol = managed;
  void *address = nullptr;
  CHECK((hipGetSymbolAddress(&address, managedSymbol) == hipErrorInvalidSymbol));
  size_t size = 0;
  CHECK((hipGetSymbolSize(&size, managedSymbol) == hipErrorInvalidSymbol));
  uint8_t copied = 0;
  CHECK((hipMemcpyFromSymbol(&copied, managedSymbol, sizeof(copied), 0, hipMemcpyDeviceToHost) == hipErrorInvalidSymbol));
  const uint8_t source = 9;
  CHECK((hipMemcpyToSymbol(managedSymbol, &source, sizeof(source), 1, hipMemcpyHostToDevice) == hipErrorInvalidSymbol));
  CHECK((static_cast<uint8_t *>(managed)[0] == initial[0]));
  __hipUnregisterFatBinary(token);
  CHECK((fixture.allocationCount() == allocationsBefore));
}

TEST_CASE("HIP managed variables fill every loaded device slot with one load", "[hip]") {
  gemstone_test::RpcFixture fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  fixture.programCatalogue({}, {{.name = "arbitrary_data", .virtualAddress = 0x1004, .size = 8, .pointerOffsets = {}},
                                {.name = "arbitrary_bss", .virtualAddress = 0x2000, .size = 32, .pointerOffsets = {}}});
  fixture.expectGlobalBinding("arbitrary_data", 0, {});
  fixture.expectGlobalBinding("arbitrary_bss", 0, {});
  const auto bundle = offloadBundle(gemstone::hsa::test::variableObjectFixture());
  const std::array<const void *, 3> wrapper{nullptr, bundle.data(), nullptr};
  void **const token = __hipRegisterFatBinary(wrapper.data());
  std::array<uint8_t, 16> data{};
  std::array<uint8_t, 32> bss{};
  for (size_t index = 0; index < data.size(); ++index)
    data[index] = static_cast<uint8_t>(index + 1);
  for (size_t index = 0; index < bss.size(); ++index)
    bss[index] = static_cast<uint8_t>(0x80 + index);
  std::array<char, 16> dataName{"arbitrary_data"};
  std::array<char, 16> bssName{"arbitrary_bss"};
  void *managedData = nullptr;
  void *managedBss = nullptr;
  __hipRegisterManagedVar(token, &managedData, data.data(), dataName.data(), data.size(), 16);
  __hipRegisterManagedVar(token, &managedBss, bss.data(), bssName.data(), bss.size(), 32);
  REQUIRE((managedData != nullptr));
  REQUIRE((managedBss != nullptr));
  CHECK((fixture.programLoads.load() == 0));

  std::array<uint8_t, 8> shadow{};
  std::array<char, 16> shadowName{"arbitrary_data"};
  __hipRegisterVar(token, shadow.data(), nullptr, shadowName.data(), 0, shadow.size(), 0, 0);
  void *address = nullptr;
  REQUIRE((hipGetSymbolAddress(&address, static_cast<const void *>(shadow.data())) == hipSuccess));
  CHECK((fixture.programLoads.load() == 1));
  CHECK((fixture.boundGlobalWord("arbitrary_data") == reinterpret_cast<uint64_t>(managedData)));
  CHECK((fixture.boundGlobalWord("arbitrary_bss") == reinterpret_cast<uint64_t>(managedBss)));
  fixture.checkGlobalBindings();
  __hipUnregisterFatBinary(token);
}

TEST_CASE("HIP device properties and attributes follow the device model", "[hip]") {
  for (const char *name : {"gfx900", "gfx908", "gfx90a", "gfx942", "gfx1010", "gfx1030", "gfx1150", "gfx1201"}) {
    const gemstone_test::Environment target(gemstone::environment::TargetArch, name);
    INFO(name);
    const auto model = gemstone::hsa::deviceModel(name);
    hipDeviceProp_tR0600 properties{};
    REQUIRE((hipGetDevicePropertiesR0600(&properties, 0) == hipSuccess));
    const auto attribute = [](hipDeviceAttribute_t id) {
      int value = -1;
      REQUIRE((hipDeviceGetAttribute(&value, id, 0) == hipSuccess));
      return value;
    };
    const auto count = static_cast<int>(model.processors());
    CHECK((count >= 1 && std::cmp_equal(model.computeUnits, count * model.computeUnitsPerProcessor)));
    CHECK((properties.multiProcessorCount == count));
    CHECK((attribute(hipDeviceAttributeMultiprocessorCount) == count));
    CHECK((std::cmp_equal(properties.maxThreadsPerMultiProcessor, model.threadsPerProcessor())));
    CHECK((attribute(hipDeviceAttributeMaxThreadsPerMultiProcessor) == properties.maxThreadsPerMultiProcessor));
    CHECK((properties.maxThreadsPerMultiProcessor >= properties.maxThreadsPerBlock));
    CHECK((std::cmp_equal(properties.regsPerBlock, model.registersPerProcessor())));
    CHECK((properties.regsPerMultiprocessor == properties.regsPerBlock));
    CHECK((attribute(hipDeviceAttributeMaxRegistersPerBlock) == properties.regsPerBlock));
    CHECK((attribute(hipDeviceAttributeMaxRegistersPerMultiprocessor) == properties.regsPerMultiprocessor));
    CHECK((std::cmp_equal(properties.clockRate, model.clockMHz * 1000U)));
    CHECK((attribute(hipDeviceAttributeClockRate) == properties.clockRate));
    CHECK((attribute(hipDeviceAttributeWallClockRate) == static_cast<int>(gemstone::hsa::TimestampHz / 1000U)));
    CHECK((std::cmp_equal(properties.warpSize, model.waveSize)));
    CHECK((std::cmp_equal(properties.maxSharedMemoryPerMultiProcessor, model.groupMemoryPerProcessor())));
    CHECK((attribute(hipDeviceAttributeMaxSharedMemoryPerMultiprocessor) == static_cast<int>(model.groupMemoryPerProcessor())));
    CHECK((std::cmp_equal(properties.sharedMemPerBlock, gemstone::hsa::GroupMemoryBytes)));
    CHECK((std::cmp_equal(properties.totalGlobalMem, gemstone::hsa::GlobalMemoryBytes)));
    CHECK((properties.maxGridSize[0] == 2147483647 && properties.maxGridSize[1] == 65536 && properties.maxGridSize[2] == 65536));
    CHECK((attribute(hipDeviceAttributeMaxGridDimX) == 2147483647));
    CHECK((attribute(hipDeviceAttributeMaxGridDimY) == 65536));
    CHECK((attribute(hipDeviceAttributeMaxGridDimZ) == 65536));
    CHECK((attribute(hipDeviceAttributeImageSupport) == (model.imageInstructions ? 1 : 0)));
    CHECK(((attribute(hipDeviceAttributeMaxTexture2DGather) > 0) == model.imageGatherLod));
  }
}

TEST_CASE("HIP device attributes answer the device properties", "[hip]") {
  for (const char *name : {"gfx906", "gfx1100", "gfx1201"}) {
    const gemstone_test::Environment target(gemstone::environment::TargetArch, name);
    INFO(name);
    hipDeviceProp_tR0600 properties{};
    REQUIRE((hipGetDevicePropertiesR0600(&properties, 0) == hipSuccess));
    const auto answers = [](hipDeviceAttribute_t id, auto property) {
      INFO(id);
      int value = -1;
      REQUIRE((hipDeviceGetAttribute(&value, id, 0) == hipSuccess));
      CHECK((std::cmp_equal(value, property)));
    };
    answers(hipDeviceAttributeMaxThreadsPerBlock, properties.maxThreadsPerBlock);
    answers(hipDeviceAttributeAsyncEngineCount, properties.asyncEngineCount);
    answers(hipDeviceAttributeMaxBlockDimX, properties.maxThreadsDim[0]);
    answers(hipDeviceAttributeMaxBlockDimY, properties.maxThreadsDim[1]);
    answers(hipDeviceAttributeMaxBlockDimZ, properties.maxThreadsDim[2]);
    answers(hipDeviceAttributeMaxGridDimX, properties.maxGridSize[0]);
    answers(hipDeviceAttributeMaxGridDimY, properties.maxGridSize[1]);
    answers(hipDeviceAttributeMaxGridDimZ, properties.maxGridSize[2]);
    answers(hipDeviceAttributeMaxSurface1D, properties.maxSurface1D);
    answers(hipDeviceAttributeMaxSharedMemoryPerBlock, properties.sharedMemPerBlock);
    answers(hipDeviceAttributeSharedMemPerBlockOptin, properties.sharedMemPerBlockOptin);
    answers(hipDeviceAttributeSharedMemPerMultiprocessor, properties.sharedMemPerMultiprocessor);
    answers(hipDeviceAttributeStreamPrioritiesSupported, properties.streamPrioritiesSupported);
    answers(hipDeviceAttributeSurfaceAlignment, properties.surfaceAlignment);
    answers(hipDeviceAttributeTotalConstantMemory, properties.totalConstMem);
    answers(hipDeviceAttributeWarpSize, properties.warpSize);
    answers(hipDeviceAttributeMaxRegistersPerBlock, properties.regsPerBlock);
    answers(hipDeviceAttributeClockRate, properties.clockRate);
    answers(hipDeviceAttributeMemoryClockRate, properties.memoryClockRate);
    answers(hipDeviceAttributeMemoryBusWidth, properties.memoryBusWidth);
    answers(hipDeviceAttributeMultiprocessorCount, properties.multiProcessorCount);
    answers(hipDeviceAttributeComputeMode, properties.computeMode);
    answers(hipDeviceAttributeComputePreemptionSupported, properties.computePreemptionSupported);
    answers(hipDeviceAttributeL2CacheSize, properties.l2CacheSize);
    answers(hipDeviceAttributeLocalL1CacheSupported, properties.localL1CacheSupported);
    answers(hipDeviceAttributeLuidDeviceNodeMask, properties.luidDeviceNodeMask);
    answers(hipDeviceAttributeMaxThreadsPerMultiProcessor, properties.maxThreadsPerMultiProcessor);
    answers(hipDeviceAttributeComputeCapabilityMajor, properties.major);
    answers(hipDeviceAttributeComputeCapabilityMinor, properties.minor);
    answers(hipDeviceAttributeMultiGpuBoardGroupID, properties.multiGpuBoardGroupID);
    answers(hipDeviceAttributePciBusId, properties.pciBusID);
    answers(hipDeviceAttributeConcurrentKernels, properties.concurrentKernels);
    answers(hipDeviceAttributePciDeviceId, properties.pciDeviceID);
    answers(hipDeviceAttributePciDomainId, properties.pciDomainID);
    answers(hipDeviceAttributePersistingL2CacheMaxSize, properties.persistingL2CacheMaxSize);
    answers(hipDeviceAttributeMaxRegistersPerMultiprocessor, properties.regsPerMultiprocessor);
    answers(hipDeviceAttributeReservedSharedMemPerBlock, properties.reservedSharedMemPerBlock);
    answers(hipDeviceAttributeMaxSharedMemoryPerMultiprocessor, properties.maxSharedMemoryPerMultiProcessor);
    answers(hipDeviceAttributeIsMultiGpuBoard, properties.isMultiGpuBoard);
    answers(hipDeviceAttributeCooperativeLaunch, properties.cooperativeLaunch);
    answers(hipDeviceAttributeDeviceOverlap, properties.asyncEngineCount);
    answers(hipDeviceAttributeCooperativeMultiDeviceLaunch, properties.cooperativeMultiDeviceLaunch);
    answers(hipDeviceAttributeIntegrated, properties.integrated);
    answers(hipDeviceAttributeMaxTexture1DWidth, properties.maxTexture1D);
    answers(hipDeviceAttributeMaxTexture1DLinear, properties.maxTexture1DLinear);
    answers(hipDeviceAttributeMaxTexture1DMipmap, properties.maxTexture1DMipmap);
    answers(hipDeviceAttributeMaxTextureCubemap, properties.maxTextureCubemap);
    answers(hipDeviceAttributeMaxTexture2DWidth, properties.maxTexture2D[0]);
    answers(hipDeviceAttributeMaxTexture2DHeight, properties.maxTexture2D[1]);
    answers(hipDeviceAttributeMaxTexture3DWidth, properties.maxTexture3D[0]);
    answers(hipDeviceAttributeMaxTexture3DHeight, properties.maxTexture3D[1]);
    answers(hipDeviceAttributeMaxTexture3DDepth, properties.maxTexture3D[2]);
    answers(hipDeviceAttributeMaxPitch, properties.memPitch);
    answers(hipDeviceAttributeTextureAlignment, properties.textureAlignment);
    answers(hipDeviceAttributeTexturePitchAlignment, properties.texturePitchAlignment);
    answers(hipDeviceAttributeKernelExecTimeout, properties.kernelExecTimeoutEnabled);
    answers(hipDeviceAttributeCanMapHostMemory, properties.canMapHostMemory);
    answers(hipDeviceAttributeCanUseHostPointerForRegisteredMem, properties.canUseHostPointerForRegisteredMem);
    answers(hipDeviceAttributeEccEnabled, properties.ECCEnabled);
    answers(hipDeviceAttributeCooperativeMultiDeviceUnmatchedFunc, properties.cooperativeMultiDeviceUnmatchedFunc);
    answers(hipDeviceAttributeCooperativeMultiDeviceUnmatchedGridDim, properties.cooperativeMultiDeviceUnmatchedGridDim);
    answers(hipDeviceAttributeCooperativeMultiDeviceUnmatchedBlockDim, properties.cooperativeMultiDeviceUnmatchedBlockDim);
    answers(hipDeviceAttributeCooperativeMultiDeviceUnmatchedSharedMem, properties.cooperativeMultiDeviceUnmatchedSharedMem);
    answers(hipDeviceAttributeAsicRevision, properties.asicRevision);
    answers(hipDeviceAttributeManagedMemory, properties.managedMemory);
    answers(hipDeviceAttributeMaxBlocksPerMultiProcessor, properties.maxBlocksPerMultiProcessor);
    answers(hipDeviceAttributeDirectManagedMemAccessFromHost, properties.directManagedMemAccessFromHost);
    answers(hipDeviceAttributeGlobalL1CacheSupported, properties.globalL1CacheSupported);
    answers(hipDeviceAttributeHostNativeAtomicSupported, properties.hostNativeAtomicSupported);
    answers(hipDeviceAttributeConcurrentManagedAccess, properties.concurrentManagedAccess);
    answers(hipDeviceAttributePageableMemoryAccess, properties.pageableMemoryAccess);
    answers(hipDeviceAttributePageableMemoryAccessUsesHostPageTables, properties.pageableMemoryAccessUsesHostPageTables);
    answers(hipDeviceAttributeIsLargeBar, properties.isLargeBar);
    answers(hipDeviceAttributeMemoryPoolSupportedHandleTypes, properties.memoryPoolSupportedHandleTypes);
    answers(hipDeviceAttributeAccessPolicyMaxWindowSize, properties.accessPolicyMaxWindowSize);
  }
}

TEST_CASE("HIP device model matches the architecture families", "[hip]") {
  const auto wave64 = gemstone::hsa::deviceModel("gfx906");
  CHECK((wave64.waveSize == 64 && wave64.simdsPerComputeUnit == 4 && wave64.wavesPerSimd == 10));
  CHECK((wave64.registersPerProcessor() == 65536 && wave64.threadsPerProcessor() == 2560));
  const auto cdna2 = gemstone::hsa::deviceModel("gfx90a");
  CHECK((cdna2.wavesPerSimd == 8 && cdna2.registersPerProcessor() == 131072 && cdna2.imageInstructions));
  CHECK((!gemstone::hsa::deviceModel("gfx942").imageInstructions));
  CHECK((!cdna2.imageGatherLod && !gemstone::hsa::deviceModel("gfx942").imageGatherLod));
  CHECK((!gemstone::hsa::deviceModel("gfx950").imageGatherLod));
  CHECK((gemstone::hsa::deviceModel("gfx906").imageGatherLod && gemstone::hsa::deviceModel("gfx1030").imageGatherLod));
  const auto rdna3 = gemstone::hsa::deviceModel("gfx1150");
  CHECK((rdna3.waveSize == 32 && rdna3.computeUnitsPerProcessor == 2 && rdna3.wavesPerSimd == 16));
  CHECK((rdna3.registersPerProcessor() == 131072 && rdna3.threadsPerProcessor() == 2048));
  CHECK((rdna3.computeUnits == 2 * rdna3.processors()));
  CHECK((gemstone::hsa::deviceModel("gfx1010").wavesPerSimd == 20));
}

TEST_CASE("HIP function attribute setters validate and accept their values", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "gfx1150");
  const auto bundle = offloadBundle(gemstone::hsa::test::codeObjectFixture(1, true, true));
  const std::array<const void *, 3> wrapper{nullptr, bundle.data(), nullptr};
  void **const token = __hipRegisterFatBinary(wrapper.data());
  __hipRegisterFunction(token, reinterpret_cast<const void *>(&occupancyStub), nullptr, "add", 0, nullptr, nullptr, nullptr, nullptr,
                        nullptr);
  const void *const function = reinterpret_cast<const void *>(&occupancyStub);
  CHECK((hipFuncSetAttribute(function, hipFuncAttributeMaxDynamicSharedMemorySize, 1024) == hipSuccess));
  hipFuncAttributes attributes{};
  REQUIRE((hipFuncGetAttributes(&attributes, function) == hipSuccess));
  CHECK((attributes.maxDynamicSharedSizeBytes == 1024));
  CHECK((hipFuncSetAttribute(function, hipFuncAttributeMaxDynamicSharedMemorySize, -1) == hipErrorInvalidValue));
  CHECK((hipFuncSetAttribute(function, hipFuncAttributeMaxDynamicSharedMemorySize, 1 << 20) == hipErrorInvalidValue));
  CHECK((hipFuncSetAttribute(function, hipFuncAttributePreferredSharedMemoryCarveout, 50) == hipSuccess));
  CHECK((hipFuncSetAttribute(function, hipFuncAttributePreferredSharedMemoryCarveout, 101) == hipErrorInvalidValue));
  CHECK((hipFuncSetAttribute(nullptr, hipFuncAttributeMaxDynamicSharedMemorySize, 1024) == hipErrorInvalidDeviceFunction));
  int unregistered = 0;
  CHECK((hipFuncSetAttribute(&unregistered, hipFuncAttributeMaxDynamicSharedMemorySize, 1024) == hipErrorInvalidDeviceFunction));
  CHECK((hipFuncSetCacheConfig(function, hipFuncCachePreferL1) == hipSuccess));
  CHECK((hipFuncSetCacheConfig(function, static_cast<hipFuncCache_t>(99)) == hipErrorInvalidValue));
  CHECK((hipFuncSetSharedMemConfig(function, hipSharedMemBankSizeFourByte) == hipSuccess));
  CHECK((hipFuncSetSharedMemConfig(function, static_cast<hipSharedMemConfig>(99)) == hipErrorInvalidValue));
  __hipUnregisterFatBinary(token);
}

TEST_CASE("HIP occupancy reports a block size for a registered kernel", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "gfx1150");
  const auto bundle = offloadBundle(gemstone::hsa::test::codeObjectFixture(1, true, true));
  const std::array<const void *, 3> wrapper{nullptr, bundle.data(), nullptr};
  void **const token = __hipRegisterFatBinary(wrapper.data());
  __hipRegisterFunction(token, reinterpret_cast<const void *>(&occupancyStub), nullptr, "add", 0, nullptr, nullptr, nullptr, nullptr,
                        nullptr);
  int minGridSize = 0;
  int blockSize = 0;
  REQUIRE(
      (hipOccupancyMaxPotentialBlockSize(&minGridSize, &blockSize, reinterpret_cast<const void *>(&occupancyStub), 0, 0) == hipSuccess));
  const auto model = gemstone::hsa::deviceModel("gfx1150");
  int blocksPerProcessor = 0;
  REQUIRE((hipOccupancyMaxActiveBlocksPerMultiprocessor(&blocksPerProcessor, reinterpret_cast<const void *>(&occupancyStub), blockSize, 0)
           == hipSuccess));
  CHECK((blockSize == 1024));
  CHECK((blocksPerProcessor == static_cast<int>(model.threadsPerProcessor()) / blockSize));
  CHECK((minGridSize == blocksPerProcessor * static_cast<int>(model.processors())));
  int unregistered = 0;
  const void *unregisteredFunction = &unregistered;
  CHECK((hipOccupancyMaxPotentialBlockSize(&minGridSize, &blockSize, unregisteredFunction, 0, 0) == hipErrorInvalidDeviceFunction));
  __hipUnregisterFatBinary(token);
}

TEST_CASE("HIP unconstrained occupancy reports the device limit on gfx1011", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "gfx1011");
  const auto image = gemstone::hsa::test::codeObjectFixture(1, true, true);
  hipModule_t module = nullptr;
  hipFunction_t function = nullptr;
  REQUIRE((hipModuleLoadData(&module, image.data()) == hipSuccess));
  REQUIRE((hipModuleGetFunction(&function, module, "add") == hipSuccess));
  int maxThreads = 0;
  REQUIRE((hipDeviceGetAttribute(&maxThreads, hipDeviceAttributeMaxThreadsPerBlock, 0) == hipSuccess));
  int grid = 0;
  int block = 0;
  REQUIRE((hipModuleOccupancyMaxPotentialBlockSize(&grid, &block, function, 0, 0) == hipSuccess));
  CHECK((block == maxThreads));
  REQUIRE((hipModuleUnload(module) == hipSuccess));
}

TEST_CASE("HIP kernel launch bounds limit the reported block size and the launch", "[hip]") {
  gemstone_test::RpcFixture fixture;
  fixture.kernelMetadata(88, 2,
                         {{.width = 8, .offset = 0, .kind = 2, .containsPointers = 0},
                          {.width = 4, .offset = 8, .kind = 1, .containsPointers = 1},
                          {.width = 4, .offset = 16, .kind = 1, .containsPointers = 1},
                          {.width = 4, .offset = 20, .kind = 1, .containsPointers = 1},
                          {.width = 4, .offset = 24, .kind = 1, .containsPointers = 1},
                          {.width = 2, .offset = 28, .kind = 1, .containsPointers = 1},
                          {.width = 2, .offset = 30, .kind = 1, .containsPointers = 1},
                          {.width = 2, .offset = 32, .kind = 1, .containsPointers = 1},
                          {.width = 2, .offset = 34, .kind = 1, .containsPointers = 1},
                          {.width = 2, .offset = 36, .kind = 1, .containsPointers = 1},
                          {.width = 2, .offset = 38, .kind = 1, .containsPointers = 1},
                          {.width = 2, .offset = 80, .kind = 1, .containsPointers = 1}});
  fixture.kernelLaunchBound(256);
  const gemstone_test::RpcEnvironment environment(fixture);
  const auto image = gemstone::hsa::test::codeObjectFixture(1, true, true);
  hipModule_t module = nullptr;
  hipFunction_t function = nullptr;
  REQUIRE((hipModuleLoadData(&module, image.data()) == hipSuccess));
  REQUIRE((hipModuleGetFunction(&function, module, "add") == hipSuccess));
  int bound = 0;
  REQUIRE((hipFuncGetAttribute(&bound, HIP_FUNC_ATTRIBUTE_MAX_THREADS_PER_BLOCK, function) == hipSuccess));
  CHECK((bound == 256));
  void *allocation = nullptr;
  REQUIRE((hipMalloc(&allocation, (1024 + 2) * sizeof(uint32_t)) == hipSuccess));
  auto *output = static_cast<uint32_t *>(allocation) + 1;
  uint32_t seed = 5;
  void *arguments[] = {&output, &seed};
  const auto before = fixture.launches.load();
  for (const dim3 block : {dim3{512, 1, 1}, dim3{16, 32, 1}, dim3{257, 1, 1}, dim3{1, 1, 1024}}) {
    for (bool const extended : {false, true}) {
      const LaunchShape shape{.global = block, .requested = block, .local = block, .groups = {1, 1, 1}, .extended = extended};
      CHECK((launchShape(function, shape, arguments) == hipErrorLaunchFailure));
    }
  }
  CHECK((fixture.launches.load() == before));
  const LaunchShape allowed{.global = {256, 1, 1}, .requested = {256, 1, 1}, .local = {256, 1, 1}, .groups = {1, 1, 1}, .extended = false};
  fixture.expect(expectedShape(allowed, seed));
  fixture.expectTrailingArguments(implicitArguments(allowed.global, allowed.local));
  CHECK((launchShape(function, allowed, arguments) == hipSuccess));
  CHECK((hipDeviceSynchronize() == hipSuccess));
  fixture.check();
  REQUIRE((hipFree(allocation) == hipSuccess));
  REQUIRE((hipModuleUnload(module) == hipSuccess));
}

TEST_CASE("HIP kernels without a launch bound report the device limit", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  const auto image = gemstone::hsa::test::codeObjectFixture(1, true, true);
  hipModule_t module = nullptr;
  hipFunction_t function = nullptr;
  REQUIRE((hipModuleLoadData(&module, image.data()) == hipSuccess));
  REQUIRE((hipModuleGetFunction(&function, module, "add") == hipSuccess));
  int bound = 0;
  REQUIRE((hipFuncGetAttribute(&bound, HIP_FUNC_ATTRIBUTE_MAX_THREADS_PER_BLOCK, function) == hipSuccess));
  CHECK((bound == 1024));
  REQUIRE((hipModuleUnload(module) == hipSuccess));
}

TEST_CASE("HIP function attributes and occupancy of a registered kernel follow its launch bound", "[hip]") {
  gemstone_test::RpcFixture fixture;
  fixture.kernelLaunchBound(128);
  const gemstone_test::RpcEnvironment environment(fixture);
  const auto bundle = offloadBundle(gemstone::hsa::test::codeObjectFixture(1, true, true));
  const std::array<const void *, 3> wrapper{nullptr, bundle.data(), nullptr};
  void **const token = __hipRegisterFatBinary(wrapper.data());
  __hipRegisterFunction(token, reinterpret_cast<const void *>(&occupancyStub), nullptr, "add", 0, nullptr, nullptr, nullptr, nullptr,
                        nullptr);
  hipFuncAttributes attributes{};
  REQUIRE((hipFuncGetAttributes(&attributes, reinterpret_cast<const void *>(&occupancyStub)) == hipSuccess));
  CHECK((attributes.maxThreadsPerBlock == 128));
  int minGridSize = 0;
  int blockSize = 0;
  REQUIRE(
      (hipOccupancyMaxPotentialBlockSize(&minGridSize, &blockSize, reinterpret_cast<const void *>(&occupancyStub), 0, 0) == hipSuccess));
  CHECK((blockSize <= 128));
  int *output = nullptr;
  void *arguments[] = {&output};
  CHECK((hipLaunchKernel(reinterpret_cast<const void *>(&occupancyStub), dim3(1), dim3(256), arguments, 0, nullptr)
         == hipErrorLaunchFailure));
  CHECK((hipLaunchKernel(reinterpret_cast<const void *>(&occupancyStub), dim3(1), dim3(1025), arguments, 0, nullptr)
         == hipErrorInvalidConfiguration));
  __hipUnregisterFatBinary(token);
}

TEST_CASE("HIP direct launches still enforce the kernel's 192-thread code-object bound", "[hip]") {
  gemstone_test::RpcFixture fixture;
  fixture.kernelLaunchBound(192);
  const gemstone_test::RpcEnvironment environment(fixture);
  const auto bundle = offloadBundle(gemstone::hsa::test::codeObjectFixture(1, true, true));
  const std::array<const void *, 3> wrapper{nullptr, bundle.data(), nullptr};
  void **const token = __hipRegisterFatBinary(wrapper.data());
  __hipRegisterFunction(token, reinterpret_cast<const void *>(&occupancyStub), nullptr, "add", 0, nullptr, nullptr, nullptr, nullptr,
                        nullptr);
  hipFuncAttributes attributes{};
  REQUIRE((hipFuncGetAttributes(&attributes, reinterpret_cast<const void *>(&occupancyStub)) == hipSuccess));
  CHECK((attributes.maxThreadsPerBlock == 192));
  int *output = nullptr;
  void *arguments[] = {&output};
  CHECK((hipLaunchKernel(reinterpret_cast<const void *>(&occupancyStub), dim3(1), dim3(256), arguments, 0, nullptr)
         == hipErrorLaunchFailure));
  CHECK((fixture.launches.load() == 0));
  __hipUnregisterFatBinary(token);
}

TEST_CASE("HIP reports the multiprocessors, clock and memory of the selected device preset", "[hip]") {
  const gemstone_test::Environment device(gemstone::environment::Device, "Radeon RX 9070 XT");
  char name[64]{};
  REQUIRE((hipDeviceGetName(name, sizeof(name), 0) == hipSuccess));
  CHECK((std::string(name) == "Radeon RX 9070 XT"));
  hipDeviceProp_tR0600 properties{};
  REQUIRE((hipGetDevicePropertiesR0600(&properties, 0) == hipSuccess));
  CHECK((std::string(properties.name) == "Radeon RX 9070 XT"));
  CHECK((properties.multiProcessorCount == 64));
  CHECK((properties.clockRate == 2970000));
  CHECK((properties.memoryClockRate == 10000000));
  CHECK((properties.totalGlobalMem == size_t{16} << 30));
  CHECK((properties.memoryBusWidth == 256));
  CHECK((properties.l2CacheSize == 8 * 1024 * 1024));
  int count = 0;
  REQUIRE((hipDeviceGetAttribute(&count, hipDeviceAttributeMultiprocessorCount, 0) == hipSuccess));
  CHECK((count == 64));
  REQUIRE((hipDeviceGetAttribute(&count, hipDeviceAttributeClockRate, 0) == hipSuccess));
  CHECK((count == 2970000));
  REQUIRE((hipDeviceGetAttribute(&count, hipDeviceAttributeMemoryClockRate, 0) == hipSuccess));
  CHECK((count == 10000000));
  REQUIRE((hipDeviceGetAttribute(&count, hipDeviceAttributeMemoryBusWidth, 0) == hipSuccess));
  CHECK((count == 256));
  REQUIRE((hipDeviceGetAttribute(&count, hipDeviceAttributeL2CacheSize, 0) == hipSuccess));
  CHECK((count == 8 * 1024 * 1024));
  REQUIRE((hipDeviceGetAttribute(&count, hipDeviceAttributeTotalGlobalMem, 0) == hipSuccess));
  CHECK((count == std::numeric_limits<int>::max()));
  size_t bytes = 0;
  REQUIRE((hipDeviceTotalMem(&bytes, 0) == hipSuccess));
  CHECK((bytes == size_t{16} << 30));
}

TEST_CASE("HIP device preset selects its target when GEMSTONE_TARGET_ARCH is unset", "[hip]") {
  const gemstone_test::Environment device(gemstone::environment::Device, "Radeon RX 9070 XT");
  hipDeviceProp_tR0600 properties{};
  REQUIRE((hipGetDevicePropertiesR0600(&properties, 0) == hipSuccess));
  CHECK((std::strcmp(properties.gcnArchName, "gfx1201") == 0));
  CHECK((properties.warpSize == 32));
}

TEST_CASE("HIP gcnArchName carries the target id features ROCm reports", "[hip]") {
  const auto archName = [](const char *target, bool paging) {
    const gemstone_test::Environment arch(gemstone::environment::TargetArch, target);
    const gemstone_test::Environment xnack(gemstone::environment::SystemPagingOn, paging ? "1" : "0");
    hipDeviceProp_tR0600 properties{};
    REQUIRE((hipGetDevicePropertiesR0600(&properties, 0) == hipSuccess));
    return std::string(properties.gcnArchName);
  };
  CHECK((archName("gfx906", false) == "gfx906:sramecc+:xnack-"));
  CHECK((archName("gfx906", true) == "gfx906:sramecc+:xnack+"));
  CHECK((archName("gfx90a", false) == "gfx90a:sramecc+:xnack-"));
  CHECK((archName("gfx942", false) == "gfx942:sramecc+:xnack-"));
  CHECK((archName("gfx900", false) == "gfx900:xnack-"));
  CHECK((archName("gfx90c", false) == "gfx90c:xnack-"));
  CHECK((archName("gfx1150", false) == "gfx1150"));
  CHECK((archName("gfx1036", false) == "gfx1036"));
}

TEST_CASE("HIP occupancy follows the multiprocessors of the selected device preset", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  const gemstone_test::Environment device(gemstone::environment::Device, "Radeon RX 9070 XT");
  const auto bundle = offloadBundle(gemstone::hsa::test::codeObjectFixture(1, true, true));
  const std::array<const void *, 3> wrapper{nullptr, bundle.data(), nullptr};
  void **const token = __hipRegisterFatBinary(wrapper.data());
  __hipRegisterFunction(token, reinterpret_cast<const void *>(&occupancyStub), nullptr, "add", 0, nullptr, nullptr, nullptr, nullptr,
                        nullptr);
  int minGridSize = 0;
  int blockSize = 0;
  REQUIRE(
      (hipOccupancyMaxPotentialBlockSize(&minGridSize, &blockSize, reinterpret_cast<const void *>(&occupancyStub), 0, 0) == hipSuccess));
  int blocksPerProcessor = 0;
  REQUIRE((hipOccupancyMaxActiveBlocksPerMultiprocessor(&blocksPerProcessor, reinterpret_cast<const void *>(&occupancyStub), blockSize, 0)
           == hipSuccess));
  CHECK((minGridSize == blocksPerProcessor * 64));
  __hipUnregisterFatBinary(token);
}

TEST_CASE("HIP rejects a device preset that has no AMD target", "[hip]") {
  const gemstone_test::Environment device(gemstone::environment::Device, "GeForce RTX 5080");
  hipDeviceProp_tR0600 properties{};
  CHECK((hipGetDevicePropertiesR0600(&properties, 0) == hipErrorNotInitialized));
  int count = 0;
  CHECK((hipDeviceGetAttribute(&count, hipDeviceAttributeMultiprocessorCount, 0) == hipErrorNotInitialized));
}

TEST_CASE("HIP rejects a target that conflicts with the selected device preset", "[hip]") {
  const gemstone_test::Environment device(gemstone::environment::Device, "Radeon RX 9070 XT");
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "gfx1030");
  hipDeviceProp_tR0600 properties{};
  CHECK((hipGetDevicePropertiesR0600(&properties, 0) == hipErrorNotInitialized));
}

TEST_CASE("HIP first-call launch child", "[.]") {
  gemstone_test::RpcFixture fixture;
  fixture.opaqueLaunches();
  const gemstone_test::RpcEnvironment environment(fixture);
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "gfx1150");
  const auto bundle = offloadBundle(gemstone::hsa::test::codeObjectFixture(1, true, true));
  const std::array<const void *, 3> wrapper{nullptr, bundle.data(), nullptr};
  void **const token = __hipRegisterFatBinary(wrapper.data());
  __hipRegisterFunction(token, reinterpret_cast<const void *>(&occupancyStub), nullptr, "add", 0, nullptr, nullptr, nullptr, nullptr,
                        nullptr);
  uint32_t hostWord = 0;
  uint32_t *output = &hostWord;
  uint32_t seed = 7;
  void *arguments[] = {&output, &seed};
  REQUIRE(
      (hipLaunchKernel(reinterpret_cast<const void *>(&occupancyStub), dim3{1, 1, 1}, dim3{1, 1, 1}, arguments, 0, nullptr) == hipSuccess));
  CHECK((hipDeviceSynchronize() == hipSuccess));
  CHECK((fixture.launches.load() == 1));
  __hipUnregisterFatBinary(token);
}

TEST_CASE("HIP registered kernel launch as the first call loads the module", "[hip]") {
  const auto outcome = gemstone_test::runChildTest("HIP first-call launch child");
  CHECK((outcome.signal == 0));
  CHECK((outcome.exitCode == 0));
  CHECK((!outcome.output.contains("inactivated")));
}

TEST_CASE("HIP context creation selects the device and tracks the current context", "[hip]") {
  const gemstone_test::Environment count(gemstone::environment::DeviceCount, "2");
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  REQUIRE((hipInit(0) == hipSuccess));
  hipCtx_t current = nullptr;
  REQUIRE((hipCtxGetCurrent(&current) == hipSuccess));
  CHECK((current != nullptr));
  hipCtx_t first = nullptr;
  REQUIRE((hipCtxCreate(&first, 0, 0) == hipSuccess));
  REQUIRE((first != nullptr));
  REQUIRE((hipCtxGetCurrent(&current) == hipSuccess));
  CHECK((current == first));
  hipCtx_t second = nullptr;
  REQUIRE((hipCtxCreate(&second, 0, 1) == hipSuccess));
  REQUIRE((second != nullptr));
  CHECK((second != first));
  int device = -1;
  REQUIRE((hipGetDevice(&device) == hipSuccess));
  CHECK((device == 1));
  REQUIRE((hipCtxSetCurrent(first) == hipSuccess));
  REQUIRE((hipGetDevice(&device) == hipSuccess));
  CHECK((device == 0));
  REQUIRE((hipCtxGetCurrent(&current) == hipSuccess));
  CHECK((current == first));
  hipCtx_t invalid = nullptr;
  CHECK((hipCtxCreate(&invalid, 0, 2) == hipErrorInvalidValue));
  REQUIRE((hipCtxPopCurrent(&current) == hipSuccess));
  CHECK((current == first));
}

TEST_CASE("HIP memory pools account for stream-ordered allocations", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  hipMemPoolProps props{};
  props.allocType = hipMemAllocationTypePinned;
  props.handleTypes = gemstone::platform::shareableSharedMemory() ? hipMemHandleTypePosixFileDescriptor : hipMemHandleTypeNone;
  props.location.type = hipMemLocationTypeDevice;
  props.location.id = 0;
  hipMemPool_t pool = nullptr;
  REQUIRE((hipMemPoolCreate(&pool, &props) == hipSuccess));
  REQUIRE((pool != nullptr));
  hipMemPool_t defaultPool = nullptr;
  REQUIRE((hipDeviceGetDefaultMemPool(&defaultPool, 0) == hipSuccess));
  hipMemPool_t current = nullptr;
  REQUIRE((hipDeviceGetMemPool(&current, 0) == hipSuccess));
  CHECK((current == defaultPool));
  REQUIRE((hipDeviceSetMemPool(0, pool) == hipSuccess));
  REQUIRE((hipDeviceGetMemPool(&current, 0) == hipSuccess));
  CHECK((current == pool));

  uint64_t threshold = 1 << 20;
  REQUIRE((hipMemPoolSetAttribute(pool, hipMemPoolAttrReleaseThreshold, &threshold) == hipSuccess));
  uint64_t observed = 0;
  REQUIRE((hipMemPoolGetAttribute(pool, hipMemPoolAttrReleaseThreshold, &observed) == hipSuccess));
  CHECK((observed == threshold));
  int reuse = 0;
  REQUIRE((hipMemPoolGetAttribute(pool, hipMemPoolReuseAllowOpportunistic, &reuse) == hipSuccess));
  CHECK((reuse == 1));
  int disabled = 0;
  REQUIRE((hipMemPoolSetAttribute(pool, hipMemPoolReuseAllowOpportunistic, &disabled) == hipSuccess));
  REQUIRE((hipMemPoolGetAttribute(pool, hipMemPoolReuseAllowOpportunistic, &reuse) == hipSuccess));
  CHECK((reuse == 0));

  hipStream_t stream = nullptr;
  REQUIRE((hipStreamCreate(&stream) == hipSuccess));
  void *pointer = nullptr;
  REQUIRE((hipMallocFromPoolAsync(&pointer, 4096, pool, stream) == hipSuccess));
  REQUIRE((pointer != nullptr));
  REQUIRE((hipMemPoolGetAttribute(pool, hipMemPoolAttrUsedMemCurrent, &observed) == hipSuccess));
  CHECK((observed == 4096));
  REQUIRE((hipMemPoolGetAttribute(pool, hipMemPoolAttrReservedMemCurrent, &observed) == hipSuccess));
  CHECK((observed == 4096));
  REQUIRE((hipMemsetAsync(pointer, 0x5a, 4096, stream) == hipSuccess));
  REQUIRE((hipFreeAsync(pointer, stream) == hipSuccess));
  REQUIRE((hipStreamSynchronize(stream) == hipSuccess));
  REQUIRE((hipMemPoolGetAttribute(pool, hipMemPoolAttrUsedMemCurrent, &observed) == hipSuccess));
  CHECK((observed == 0));
  REQUIRE((hipMemPoolGetAttribute(pool, hipMemPoolAttrReservedMemCurrent, &observed) == hipSuccess));
  CHECK((observed == 4096));
  REQUIRE((hipMemPoolGetAttribute(pool, hipMemPoolAttrUsedMemHigh, &observed) == hipSuccess));
  CHECK((observed == 4096));
  REQUIRE((hipMemPoolTrimTo(pool, 0) == hipSuccess));
  REQUIRE((hipMemPoolGetAttribute(pool, hipMemPoolAttrReservedMemCurrent, &observed) == hipSuccess));
  CHECK((observed == 0));
  REQUIRE((hipDeviceSetMemPool(0, defaultPool) == hipSuccess));
  REQUIRE((hipStreamDestroy(stream) == hipSuccess));

  hipMemPoolProps invalidProps = props;
  invalidProps.allocType = hipMemAllocationTypeInvalid;
  hipMemPool_t invalid = nullptr;
  CHECK((hipMemPoolCreate(&invalid, &invalidProps) == hipErrorInvalidValue));
  invalidProps = props;
  invalidProps.location.id = 7;
  CHECK((hipMemPoolCreate(&invalid, &invalidProps) == hipErrorInvalidValue));
  CHECK((hipMemPoolGetAttribute(nullptr, hipMemPoolAttrReleaseThreshold, &observed) == hipErrorInvalidValue));
  uint64_t reset = 1;
  CHECK((hipMemPoolSetAttribute(pool, hipMemPoolAttrUsedMemHigh, &reset) == hipErrorInvalidValue));
  CHECK((hipDeviceSetMemPool(0, reinterpret_cast<hipMemPool_t>(uintptr_t{0x77})) == hipErrorInvalidValue));
}

TEST_CASE("HIP pool bytes in use fall when hipFreeAsync is called, as on the RX 6550M", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  hipMemPool_t pool = nullptr;
  REQUIRE((hipDeviceGetDefaultMemPool(&pool, 0) == hipSuccess));
  hipStream_t stream = nullptr;
  REQUIRE((hipStreamCreate(&stream) == hipSuccess));
  void *pointer = nullptr;
  REQUIRE((hipMallocAsync(&pointer, 4096, stream) == hipSuccess));
  Gate gate;
  REQUIRE((hipLaunchHostFunc(stream, waitAtGate, &gate) == hipSuccess));
  REQUIRE((hipFreeAsync(pointer, stream) == hipSuccess));
  uint64_t used = 1;
  REQUIRE((hipMemPoolGetAttribute(pool, hipMemPoolAttrUsedMemCurrent, &used) == hipSuccess));
  CHECK((used == 0));
  CHECK_FALSE(gate.passed.load());
  gate.open = true;
  REQUIRE((hipStreamSynchronize(stream) == hipSuccess));
  REQUIRE((hipMemPoolGetAttribute(pool, hipMemPoolAttrUsedMemCurrent, &used) == hipSuccess));
  CHECK((used == 0));
  REQUIRE((hipStreamDestroy(stream) == hipSuccess));
}

TEST_CASE("HIP memory pool destruction follows the runtime", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  hipMemPoolProps props{};
  props.allocType = hipMemAllocationTypePinned;
  props.location.type = hipMemLocationTypeDevice;
  props.location.id = 0;
  hipMemPool_t defaultPool = nullptr;
  REQUIRE((hipDeviceGetDefaultMemPool(&defaultPool, 0) == hipSuccess));

  hipMemPool_t pool = nullptr;
  REQUIRE((hipMemPoolCreate(&pool, &props) == hipSuccess));
  CHECK((hipMemPoolDestroy(pool) == hipSuccess));

  REQUIRE((hipMemPoolCreate(&pool, &props) == hipSuccess));
  REQUIRE((hipDeviceSetMemPool(0, pool) == hipSuccess));
  REQUIRE((hipMemPoolDestroy(pool) == hipSuccess));
  hipMemPool_t current = nullptr;
  REQUIRE((hipDeviceGetMemPool(&current, 0) == hipSuccess));
  CHECK((current == defaultPool));

  REQUIRE((hipMemPoolCreate(&pool, &props) == hipSuccess));
  hipStream_t stream = nullptr;
  REQUIRE((hipStreamCreate(&stream) == hipSuccess));
  void *pointer = nullptr;
  REQUIRE((hipMallocFromPoolAsync(&pointer, 1024, pool, stream) == hipSuccess));
  REQUIRE((hipMemPoolDestroy(pool) == hipSuccess));
  CHECK((hipFreeAsync(pointer, stream) == hipSuccess));
  CHECK((hipStreamSynchronize(stream) == hipSuccess));
  REQUIRE((hipStreamDestroy(stream) == hipSuccess));

  CHECK((hipMemPoolDestroy(defaultPool) == hipErrorInvalidValue));
  CHECK((hipMemPoolDestroy(nullptr) == hipErrorInvalidValue));
}

TEST_CASE("HIP typed asynchronous fills write their element widths", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  void *memory = nullptr;
  REQUIRE((hipMalloc(&memory, 32) == hipSuccess));
  std::array<uint8_t, 32> values{};
  values.fill(0xee);
  REQUIRE((hipMemcpy(memory, values.data(), values.size(), hipMemcpyHostToDevice) == hipSuccess));
  hipStream_t stream = nullptr;
  REQUIRE((hipStreamCreate(&stream) == hipSuccess));
  const auto read = [&] { REQUIRE((hipMemcpy(values.data(), memory, values.size(), hipMemcpyDeviceToHost) == hipSuccess)); };
  REQUIRE((hipMemsetD8Async(reinterpret_cast<hipDeviceptr_t>(memory), 0x7f, 5, stream) == hipSuccess));
  REQUIRE((hipStreamSynchronize(stream) == hipSuccess));
  read();
  for (size_t index = 0; index < values.size(); ++index)
    CHECK((values[index] == (index < 5 ? 0x7f : 0xee)));
  REQUIRE((hipMemsetD16Async(reinterpret_cast<hipDeviceptr_t>(memory), 0xbeef, 3, stream) == hipSuccess));
  REQUIRE((hipStreamSynchronize(stream) == hipSuccess));
  read();
  for (size_t index = 0; index < 3; ++index)
    CHECK((values[(index * 2)] == 0xef && values[(index * 2) + 1] == 0xbe));
  CHECK((values[6] == 0xee));
  REQUIRE((hipMemsetD32Async(reinterpret_cast<hipDeviceptr_t>(memory), 0x01234567, 2, stream) == hipSuccess));
  REQUIRE((hipStreamSynchronize(stream) == hipSuccess));
  read();
  for (size_t index = 0; index < 2; ++index)
    CHECK((values[(index * 4)] == 0x67 && values[(index * 4) + 1] == 0x45 && values[(index * 4) + 2] == 0x23
           && values[(index * 4) + 3] == 0x01));
  CHECK((values[8] == 0xee));
  hipStream_t destroyed = nullptr;
  REQUIRE((hipStreamCreate(&destroyed) == hipSuccess));
  REQUIRE((hipStreamDestroy(destroyed) == hipSuccess));
  CHECK((hipMemsetD8Async(reinterpret_cast<hipDeviceptr_t>(memory), 1, 1, destroyed) == hipErrorInvalidResourceHandle));
  CHECK((hipMemsetD16Async(reinterpret_cast<hipDeviceptr_t>(memory), 1, 1, destroyed) == hipErrorInvalidResourceHandle));
  CHECK((hipMemsetD32Async(reinterpret_cast<hipDeviceptr_t>(memory), 1, 1, destroyed) == hipErrorInvalidResourceHandle));
  REQUIRE((hipStreamDestroy(stream) == hipSuccess));
  REQUIRE((hipFree(memory) == hipSuccess));
}

TEST_CASE("HIP module globals resolve by name", "[hip]") {
  gemstone_test::RpcFixture fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  fixture.programCatalogue({{.name = "add", .linkageName = "add.kd"}},
                           {{.name = "arbitrary_data", .virtualAddress = 0x1004, .size = 8, .pointerOffsets = {}}});
  const std::vector<uint8_t> initial{5, 6, 7, 8, 9, 10, 11, 12};
  fixture.expectGlobalBinding("arbitrary_data", 0, initial);
  const auto image = gemstone::hsa::test::variableKernelObjectFixture();
  hipModule_t module = nullptr;
  REQUIRE((hipModuleLoadData(&module, image.data()) == hipSuccess));
  hipDeviceptr_t pointer = nullptr;
  size_t bytes = 0;
  REQUIRE((hipModuleGetGlobal(&pointer, &bytes, module, "arbitrary_data") == hipSuccess));
  REQUIRE((pointer != nullptr));
  CHECK((bytes == initial.size()));
  std::array<uint8_t, 8> observed{};
  REQUIRE((hipMemcpy(observed.data(), pointer, observed.size(), hipMemcpyDeviceToHost) == hipSuccess));
  CHECK((observed == std::array<uint8_t, 8>{5, 6, 7, 8, 9, 10, 11, 12}));
  REQUIRE((hipModuleGetGlobal(nullptr, &bytes, module, "arbitrary_data") == hipSuccess));
  CHECK((bytes == initial.size()));
  REQUIRE((hipModuleGetGlobal(&pointer, nullptr, module, "arbitrary_data") == hipSuccess));
  hipDeviceptr_t absent = nullptr;
  CHECK((hipModuleGetGlobal(&absent, &bytes, module, "absent") == hipErrorNotFound));
  CHECK((hipModuleGetGlobal(nullptr, nullptr, module, "absent") == hipErrorNotFound));
  CHECK((hipModuleGetGlobal(&pointer, &bytes, module, nullptr) == hipErrorInvalidValue));
  fixture.checkGlobalBindings();
  REQUIRE((hipModuleUnload(module) == hipSuccess));
}

TEST_CASE("HIP function attributes and module occupancy follow the device model", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  const gemstone_test::Environment target(gemstone::environment::TargetArch, "gfx1150");
  const auto image = gemstone::hsa::test::codeObjectFixture(1, true, true);
  hipModule_t module = nullptr;
  hipFunction_t function = nullptr;
  REQUIRE((hipModuleLoadData(&module, image.data()) == hipSuccess));
  REQUIRE((hipModuleGetFunction(&function, module, "add") == hipSuccess));
  int value = -1;
  REQUIRE((hipFuncGetAttribute(&value, HIP_FUNC_ATTRIBUTE_MAX_THREADS_PER_BLOCK, function) == hipSuccess));
  CHECK((value == 1024));
  REQUIRE((hipFuncGetAttribute(&value, HIP_FUNC_ATTRIBUTE_BINARY_VERSION, function) == hipSuccess));
  CHECK((value == 900));
  REQUIRE((hipFuncGetAttribute(&value, HIP_FUNC_ATTRIBUTE_SHARED_SIZE_BYTES, function) == hipSuccess));
  CHECK((value == 0));
  CHECK((hipFuncGetAttribute(&value, HIP_FUNC_ATTRIBUTE_MAX, function) == hipErrorInvalidValue));
  CHECK((hipFuncGetAttribute(nullptr, HIP_FUNC_ATTRIBUTE_MAX_THREADS_PER_BLOCK, function) == hipErrorInvalidValue));
  int grid = 0;
  int block = 0;
  REQUIRE((hipModuleOccupancyMaxPotentialBlockSize(&grid, &block, function, 0, 0) == hipSuccess));
  const auto model = gemstone::hsa::deviceModel("gfx1150");
  int blocksPerProcessor = 0;
  REQUIRE((hipModuleOccupancyMaxActiveBlocksPerMultiprocessor(&blocksPerProcessor, function, block, 0) == hipSuccess));
  CHECK((block == 1024));
  CHECK((blocksPerProcessor == static_cast<int>(model.threadsPerProcessor()) / block));
  CHECK((grid == blocksPerProcessor * static_cast<int>(model.processors())));
  REQUIRE((hipModuleUnload(module) == hipSuccess));
}

TEST_CASE("HIP streams report the flags they were created with", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  hipStream_t blocking = nullptr;
  hipStream_t nonBlocking = nullptr;
  REQUIRE((hipStreamCreate(&blocking) == hipSuccess));
  REQUIRE((hipStreamCreateWithFlags(&nonBlocking, hipStreamNonBlocking) == hipSuccess));
  unsigned int flags = 99;
  REQUIRE((hipStreamGetFlags(blocking, &flags) == hipSuccess));
  CHECK((flags == hipStreamDefault));
  REQUIRE((hipStreamGetFlags(nonBlocking, &flags) == hipSuccess));
  CHECK((flags == hipStreamNonBlocking));
  REQUIRE((hipStreamGetFlags(nullptr, &flags) == hipSuccess));
  CHECK((flags == hipStreamDefault));
  CHECK((hipStreamGetFlags(blocking, nullptr) == hipErrorInvalidValue));
  REQUIRE((hipStreamDestroy(blocking) == hipSuccess));
  CHECK((hipStreamGetFlags(blocking, &flags) == hipErrorInvalidResourceHandle));
  REQUIRE((hipStreamDestroy(nonBlocking) == hipSuccess));
}

TEST_CASE("HIP streams report their priority and capture mode exchanges", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  hipStream_t normal = nullptr;
  hipStream_t high = nullptr;
  hipStream_t low = nullptr;
  hipStream_t clamped = nullptr;
  REQUIRE((hipStreamCreate(&normal) == hipSuccess));
  REQUIRE((hipStreamCreateWithPriority(&high, 0, -1) == hipSuccess));
  REQUIRE((hipStreamCreateWithPriority(&low, 0, 1) == hipSuccess));
  REQUIRE((hipStreamCreateWithPriority(&clamped, 0, 7) == hipSuccess));
  int priority = -2;
  REQUIRE((hipStreamGetPriority(normal, &priority) == hipSuccess));
  CHECK((priority == 0));
  REQUIRE((hipStreamGetPriority(high, &priority) == hipSuccess));
  CHECK((priority == -1));
  REQUIRE((hipStreamGetPriority(low, &priority) == hipSuccess));
  CHECK((priority == 1));
  REQUIRE((hipStreamGetPriority(clamped, &priority) == hipSuccess));
  CHECK((priority == 1));
  REQUIRE((hipStreamGetPriority(nullptr, &priority) == hipSuccess));
  CHECK((priority == 0));
  CHECK((hipStreamGetPriority(normal, nullptr) == hipErrorInvalidValue));
  REQUIRE((hipStreamDestroy(normal) == hipSuccess));
  CHECK((hipStreamGetPriority(normal, &priority) == hipErrorInvalidResourceHandle));
  REQUIRE((hipStreamDestroy(high) == hipSuccess));
  REQUIRE((hipStreamDestroy(low) == hipSuccess));
  REQUIRE((hipStreamDestroy(clamped) == hipSuccess));

  hipStreamCaptureMode mode = hipStreamCaptureModeRelaxed;
  REQUIRE((hipThreadExchangeStreamCaptureMode(&mode) == hipSuccess));
  CHECK((mode == hipStreamCaptureModeGlobal));
  mode = hipStreamCaptureModeThreadLocal;
  REQUIRE((hipThreadExchangeStreamCaptureMode(&mode) == hipSuccess));
  CHECK((mode == hipStreamCaptureModeRelaxed));
  CHECK((hipThreadExchangeStreamCaptureMode(nullptr) == hipErrorInvalidValue));
}

TEST_CASE("HIP IPC handles identify device allocations", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  void *first = nullptr;
  void *second = nullptr;
  REQUIRE((hipMalloc(&first, 64) == hipSuccess));
  REQUIRE((hipMalloc(&second, 64) == hipSuccess));
  hipIpcMemHandle_t firstHandle{};
  hipIpcMemHandle_t secondHandle{};
  hipIpcMemHandle_t repeated{};
  REQUIRE((hipIpcGetMemHandle(&firstHandle, first) == hipSuccess));
  REQUIRE((hipIpcGetMemHandle(&secondHandle, second) == hipSuccess));
  REQUIRE((hipIpcGetMemHandle(&repeated, first) == hipSuccess));
  CHECK((std::memcmp(&firstHandle, &secondHandle, sizeof(firstHandle)) != 0));
  CHECK((std::memcmp(&firstHandle, &repeated, sizeof(firstHandle)) == 0));
  std::array<uint8_t, 4> ordinary{};
  CHECK((hipIpcGetMemHandle(&repeated, ordinary.data()) == hipErrorInvalidValue));
  CHECK((hipIpcGetMemHandle(nullptr, first) == hipErrorInvalidValue));
  CHECK((hipIpcGetMemHandle(&repeated, nullptr) == hipErrorInvalidValue));
  REQUIRE((hipFree(second) == hipSuccess));
  REQUIRE((hipFree(first) == hipSuccess));
}

TEST_CASE("HIP entry points resolve through hipGetProcAddress", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  void *address = nullptr;
  hipDriverProcAddressQueryResult status = HIP_GET_PROC_ADDRESS_VERSION_NOT_SUFFICIENT;
  REQUIRE((hipGetProcAddress("hipGetLastError", &address, 0, 0, &status) == hipSuccess));
  CHECK(address != nullptr);
  CHECK(status == HIP_GET_PROC_ADDRESS_SUCCESS);
  REQUIRE((hipGetProcAddress("hipMalloc", &address, 0, 0, &status) == hipSuccess));
  CHECK(address != nullptr);
  CHECK(status == HIP_GET_PROC_ADDRESS_SUCCESS);
  address = reinterpret_cast<void *>(1);
  CHECK((hipGetProcAddress("gemstoneNoSuchEntryPoint", &address, 0, 0, &status) == hipErrorNotFound));
  CHECK(address == nullptr);
  CHECK(status == HIP_GET_PROC_ADDRESS_SYMBOL_NOT_FOUND);
  CHECK((hipGetProcAddress(nullptr, &address, 0, 0, &status) == hipErrorInvalidValue));
}

TEST_CASE("HIP entry points resolve to the revision the version asks for", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  void *address = nullptr;
  hipDriverProcAddressQueryResult status = HIP_GET_PROC_ADDRESS_SYMBOL_NOT_FOUND;
  REQUIRE((hipGetProcAddress("hipGetDeviceProperties", &address, 70152802, 0, &status) == hipSuccess));
  CHECK(status == HIP_GET_PROC_ADDRESS_SUCCESS);
  auto current = reinterpret_cast<hipError_t (*)(hipDeviceProp_tR0600 *, int)>(address);
  hipDeviceProp_tR0600 properties{};
  REQUIRE((current(&properties, 0) == hipSuccess));
  CHECK((std::string(properties.gcnArchName).starts_with("gfx")));
}

TEST_CASE("HIP sets 16-bit elements synchronously", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  void *memory = nullptr;
  REQUIRE((hipMalloc(&memory, 16) == hipSuccess));
  auto *const destination = reinterpret_cast<hipDeviceptr_t>(memory);
  std::array<unsigned char, 16> values{};
  for (const size_t count : {size_t{1}, size_t{3}, size_t{4}}) {
    CAPTURE(count);
    values.fill(0xee);
    REQUIRE((hipMemcpy(memory, values.data(), values.size(), hipMemcpyHostToDevice) == hipSuccess));
    REQUIRE((hipMemsetD16(destination, 0xbeef, count) == hipSuccess));
    REQUIRE((hipMemcpy(values.data(), memory, values.size(), hipMemcpyDeviceToHost) == hipSuccess));
    for (size_t index = 0; index < values.size(); ++index)
      CHECK((values[index] == (index >= count * 2 ? 0xee : index % 2 == 0 ? 0xef : 0xbe)));
  }
  hipStream_t stream = nullptr;
  REQUIRE((hipStreamCreate(&stream) == hipSuccess));
  REQUIRE((hipMemsetD8Async(destination, 0x11, 16, stream) == hipSuccess));
  REQUIRE((hipMemsetD16(destination, 0x2222, 1) == hipSuccess));
  REQUIRE((hipMemcpy(values.data(), memory, values.size(), hipMemcpyDeviceToHost) == hipSuccess));
  CHECK((values[0] == 0x22 && values[1] == 0x22 && values[2] == 0x11));
  CHECK((hipMemsetD16(nullptr, 1, 0) == hipSuccess));
  CHECK((hipMemsetD16(nullptr, 1, 1) == hipErrorInvalidValue));
  REQUIRE((hipStreamDestroy(stream) == hipSuccess));
  REQUIRE((hipFree(memory) == hipSuccess));
}

TEST_CASE("HIP sets 32-bit elements synchronously", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  void *memory = nullptr;
  REQUIRE((hipMalloc(&memory, 16) == hipSuccess));
  auto *const destination = reinterpret_cast<hipDeviceptr_t>(memory);
  hipStream_t stream = nullptr;
  REQUIRE((hipStreamCreate(&stream) == hipSuccess));
  Gate gate;
  REQUIRE((hipLaunchHostFunc(stream, waitAtGate, &gate) == hipSuccess));
  REQUIRE((hipMemsetD8Async(destination, 0x11, 16, stream) == hipSuccess));
  std::thread opener([&gate] {
    std::this_thread::sleep_for(std::chrono::milliseconds(100));
    gate.open = true;
  });
  const auto status = hipMemsetD32(destination, 0x22222222, 4);
  opener.join();
  REQUIRE((status == hipSuccess));
  std::array<unsigned char, 16> values{};
  REQUIRE((hipMemcpy(values.data(), memory, values.size(), hipMemcpyDeviceToHost) == hipSuccess));
  CHECK(std::all_of(values.begin(), values.end(), [](unsigned char value) { return value == 0x22; }));
  REQUIRE((hipStreamDestroy(stream) == hipSuccess));
  REQUIRE((hipFree(memory) == hipSuccess));
}

TEST_CASE("HIP zero-length memsets succeed without a destination", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  hipStream_t stream = nullptr;
  REQUIRE((hipStreamCreate(&stream) == hipSuccess));
  CHECK((hipMemset(nullptr, 0, 0) == hipSuccess));
  CHECK((hipMemsetD8(nullptr, 0, 0) == hipSuccess));
  CHECK((hipMemsetD32(nullptr, 0, 0) == hipSuccess));
  CHECK((hipMemset(nullptr, 0, 4) == hipErrorInvalidValue));

  void *info = nullptr;
  REQUIRE((hipMalloc(&info, sizeof(int32_t)) == hipSuccess));
  REQUIRE((hipMemsetAsync(nullptr, 0, 0, stream) == hipSuccess));
  int32_t host = -1;
  CHECK((hipMemcpyWithStream(&host, info, sizeof(host), hipMemcpyDeviceToHost, stream) == hipSuccess));
  REQUIRE((hipFree(info) == hipSuccess));
  REQUIRE((hipStreamDestroy(stream) == hipSuccess));
}

TEST_CASE("HIP pitched allocations copy rows", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  void *pointer = nullptr;
  size_t pitch = 0;
  REQUIRE((hipMallocPitch(&pointer, &pitch, 100, 4) == hipSuccess));
  REQUIRE(pointer != nullptr);
  REQUIRE(pitch >= 100);
  std::vector<uint8_t> rows(pitch * 4);
  for (size_t i = 0; i < rows.size(); ++i)
    rows[i] = static_cast<uint8_t>((i * 3) + 1);
  REQUIRE((hipMemcpy2D(pointer, pitch, rows.data(), pitch, 100, 4, hipMemcpyHostToDevice) == hipSuccess));
  std::vector<uint8_t> read(pitch * 4, 0);
  REQUIRE((hipMemcpy2D(read.data(), pitch, pointer, pitch, 100, 4, hipMemcpyDeviceToHost) == hipSuccess));
  for (size_t y = 0; y < 4; ++y)
    for (size_t x = 0; x < 100; ++x)
      REQUIRE(read[(y * pitch) + x] == rows[(y * pitch) + x]);
  REQUIRE((hipFree(pointer) == hipSuccess));
}

TEST_CASE("HIP 3D allocation reports a pitched pointer", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  hipPitchedPtr pitched{};
  REQUIRE((hipMalloc3D(&pitched, hipExtent{.width = 64, .height = 4, .depth = 2}) == hipSuccess));
  REQUIRE(pitched.ptr != nullptr);
  REQUIRE(pitched.pitch >= 64);
  REQUIRE(pitched.xsize == 64);
  REQUIRE(pitched.ysize == 4);
  std::vector<uint8_t> rows(pitched.pitch * 8);
  for (size_t i = 0; i < rows.size(); ++i)
    rows[i] = static_cast<uint8_t>((i * 5) + 2);
  REQUIRE((hipMemcpy2D(pitched.ptr, pitched.pitch, rows.data(), pitched.pitch, 64, 8, hipMemcpyHostToDevice) == hipSuccess));
  std::vector<uint8_t> read(pitched.pitch * 8, 0);
  REQUIRE((hipMemcpy2D(read.data(), pitched.pitch, pitched.ptr, pitched.pitch, 64, 8, hipMemcpyDeviceToHost) == hipSuccess));
  for (size_t y = 0; y < 8; ++y)
    for (size_t x = 0; x < 64; ++x)
      REQUIRE(read[(y * pitched.pitch) + x] == rows[(y * pitched.pitch) + x]);
  REQUIRE((hipFree(pitched.ptr) == hipSuccess));
}

TEST_CASE("HIP legacy host allocation is mapped", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  void *pointer = nullptr;
  REQUIRE((hipHostAlloc(&pointer, 4096, hipHostAllocMapped) == hipSuccess));
  REQUIRE(pointer != nullptr);
  std::memset(pointer, 0x3c, 4096);
  void *device = nullptr;
  REQUIRE((hipHostGetDevicePointer(&device, pointer, 0) == hipSuccess));
  REQUIRE(device == pointer);
  REQUIRE((hipHostFree(pointer) == hipSuccess));
}

TEST_CASE("HIP extended allocations serve every supported flag", "[hip]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  for (const unsigned int flags : std::array<unsigned int, 3>{hipDeviceMallocDefault, hipDeviceMallocFinegrained, hipMallocSignalMemory}) {
    void *pointer = nullptr;
    REQUIRE((hipExtMallocWithFlags(&pointer, 256, flags) == hipSuccess));
    REQUIRE(pointer != nullptr);
    const uint32_t input = flags + 7;
    uint32_t output = 0;
    REQUIRE((hipMemcpy(pointer, &input, sizeof(input), hipMemcpyHostToDevice) == hipSuccess));
    REQUIRE((hipMemcpy(&output, pointer, sizeof(output), hipMemcpyDeviceToHost) == hipSuccess));
    REQUIRE(output == input);
    REQUIRE((hipFree(pointer) == hipSuccess));
  }
  void *invalid = nullptr;
  CHECK((hipExtMallocWithFlags(&invalid, 256, 0xdead) == hipErrorInvalidValue));
}

TEST_CASE("HIP virtual memory round-trips a mapped allocation", "[hip][memory][virtual]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  REQUIRE((hipInit(0) == hipSuccess));
  hipMemAllocationProp prop{};
  prop.type = hipMemAllocationTypePinned;
  prop.location.type = hipMemLocationTypeDevice;
  prop.location.id = 0;
  size_t granularity = 0;
  REQUIRE((hipMemGetAllocationGranularity(&granularity, &prop, hipMemAllocationGranularityMinimum) == hipSuccess));
  CHECK(granularity % gemstone::platform::pageSize() == 0);

  void *address = nullptr;
  REQUIRE((hipMemAddressReserve(&address, 2 * granularity, 0, nullptr, 0) == hipSuccess));
  REQUIRE(address != nullptr);
  hipMemGenericAllocationHandle_t handle = nullptr;
  REQUIRE((hipMemCreate(&handle, 2 * granularity, &prop, 0) == hipSuccess));
  REQUIRE((hipMemMap(address, 2 * granularity, 0, handle, 0) == hipSuccess));

  unsigned long long flags = 99;
  const hipMemLocation location{.type = hipMemLocationTypeDevice, .id = 0};
  REQUIRE((hipMemGetAccess(&flags, &location, address) == hipSuccess));
  CHECK(flags == hipMemAccessFlagsProtNone);
  hipPointerAttribute_t attributes{};
  REQUIRE((hipPointerGetAttributes(&attributes, address) == hipSuccess));
  CHECK(attributes.type == hipMemoryTypeDevice);
  CHECK(attributes.device == 0);
  CHECK(attributes.hostPointer == nullptr);
  CHECK(attributes.devicePointer == address);

  const hipMemAccessDesc descriptor{.location = location, .flags = hipMemAccessFlagsProtReadWrite};
  REQUIRE((hipMemSetAccess(address, 2 * granularity, &descriptor, 1) == hipSuccess));
  REQUIRE((hipMemGetAccess(&flags, &location, address) == hipSuccess));
  CHECK(flags == hipMemAccessFlagsProtReadWrite);
  attributes = {};
  REQUIRE((hipPointerGetAttributes(&attributes, address) == hipSuccess));
  CHECK(attributes.type == hipMemoryTypeDevice);
  CHECK(attributes.device == 0);
  CHECK(attributes.hostPointer == nullptr);
  CHECK(attributes.devicePointer == address);

  const uint32_t pattern = 0x13579bdf;
  std::memcpy(address, &pattern, sizeof(pattern));
  uint32_t read = 0;
  REQUIRE((hipMemcpy(&read, address, sizeof(read), hipMemcpyDeviceToHost) == hipSuccess));
  CHECK(read == pattern);

  const hipMemAccessDesc noneDescriptor{.location = location, .flags = hipMemAccessFlagsProtNone};
  REQUIRE((hipMemSetAccess(address, 2 * granularity, &noneDescriptor, 1) == hipSuccess));
  REQUIRE((hipMemGetAccess(&flags, &location, address) == hipSuccess));
  CHECK(flags == hipMemAccessFlagsProtNone);

  REQUIRE((hipMemUnmap(address, 2 * granularity) == hipSuccess));
  attributes = {};
  REQUIRE((hipPointerGetAttributes(&attributes, address) == hipSuccess));
  CHECK(attributes.type == hipMemoryTypeUnregistered);
  REQUIRE((hipMemAddressFree(address, 2 * granularity) == hipSuccess));
  REQUIRE((hipMemRelease(handle) == hipSuccess));
}

TEST_CASE("HIP copies across the boundary of two adjacent mappings", "[hip][memory][virtual]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  REQUIRE((hipInit(0) == hipSuccess));
  hipMemAllocationProp prop{};
  prop.type = hipMemAllocationTypePinned;
  prop.location.type = hipMemLocationTypeDevice;
  prop.location.id = 0;
  size_t granularity = 0;
  REQUIRE((hipMemGetAllocationGranularity(&granularity, &prop, hipMemAllocationGranularityMinimum) == hipSuccess));
  void *range = nullptr;
  REQUIRE((hipMemAddressReserve(&range, 2 * granularity, 0, nullptr, 0) == hipSuccess));
  hipMemGenericAllocationHandle_t first = nullptr;
  hipMemGenericAllocationHandle_t second = nullptr;
  REQUIRE((hipMemCreate(&first, granularity, &prop, 0) == hipSuccess));
  REQUIRE((hipMemCreate(&second, granularity, &prop, 0) == hipSuccess));
  auto *const split = static_cast<unsigned char *>(range) + granularity;
  REQUIRE((hipMemMap(range, granularity, 0, first, 0) == hipSuccess));
  REQUIRE((hipMemMap(split, granularity, 0, second, 0) == hipSuccess));
  const hipMemLocation location{.type = hipMemLocationTypeDevice, .id = 0};
  const hipMemAccessDesc descriptor{.location = location, .flags = hipMemAccessFlagsProtReadWrite};
  REQUIRE((hipMemSetAccess(range, granularity, &descriptor, 1) == hipSuccess));
  REQUIRE((hipMemSetAccess(split, granularity, &descriptor, 1) == hipSuccess));

  std::vector<unsigned char> bytes(2 * granularity);
  for (size_t index = 0; index < bytes.size(); ++index)
    bytes[index] = static_cast<unsigned char>(index * 3);
  REQUIRE((hipMemcpy(range, bytes.data(), bytes.size(), hipMemcpyHostToDevice) == hipSuccess));
  std::vector<unsigned char> read(bytes.size());
  REQUIRE((hipMemcpy(read.data(), range, read.size(), hipMemcpyDeviceToHost) == hipSuccess));
  CHECK(read == bytes);

  REQUIRE((hipMemUnmap(range, granularity) == hipSuccess));
  REQUIRE((hipMemUnmap(split, granularity) == hipSuccess));
  REQUIRE((hipMemAddressFree(range, 2 * granularity) == hipSuccess));
  REQUIRE((hipMemRelease(first) == hipSuccess));
  REQUIRE((hipMemRelease(second) == hipSuccess));
}

TEST_CASE("HIP one virtual handle mapped twice shows the same bytes", "[hip][memory][virtual]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  REQUIRE((hipInit(0) == hipSuccess));
  hipMemAllocationProp prop{};
  prop.type = hipMemAllocationTypePinned;
  prop.location.type = hipMemLocationTypeDevice;
  prop.location.id = 0;
  size_t granularity = 0;
  REQUIRE((hipMemGetAllocationGranularity(&granularity, &prop, hipMemAllocationGranularityMinimum) == hipSuccess));
  void *first = nullptr;
  void *second = nullptr;
  REQUIRE((hipMemAddressReserve(&first, granularity, 0, nullptr, 0) == hipSuccess));
  REQUIRE((hipMemAddressReserve(&second, granularity, 0, nullptr, 0) == hipSuccess));
  hipMemGenericAllocationHandle_t handle = nullptr;
  REQUIRE((hipMemCreate(&handle, granularity, &prop, 0) == hipSuccess));
  REQUIRE((hipMemMap(first, granularity, 0, handle, 0) == hipSuccess));
  REQUIRE((hipMemMap(second, granularity, 0, handle, 0) == hipSuccess));
  const hipMemLocation location{.type = hipMemLocationTypeDevice, .id = 0};
  const hipMemAccessDesc descriptor{.location = location, .flags = hipMemAccessFlagsProtReadWrite};
  REQUIRE((hipMemSetAccess(first, granularity, &descriptor, 1) == hipSuccess));
  REQUIRE((hipMemSetAccess(second, granularity, &descriptor, 1) == hipSuccess));

  const uint32_t pattern = 0x0badcafe;
  std::memcpy(first, &pattern, sizeof(pattern));
  uint32_t read = 0;
  REQUIRE((hipMemcpy(&read, second, sizeof(read), hipMemcpyDeviceToHost) == hipSuccess));
  CHECK(read == pattern);
  const uint32_t other = 0xfeedface;
  std::memcpy(second, &other, sizeof(other));
  REQUIRE((hipMemcpy(&read, first, sizeof(read), hipMemcpyDeviceToHost) == hipSuccess));
  CHECK(read == other);

  REQUIRE((hipMemUnmap(first, granularity) == hipSuccess));
  REQUIRE((hipMemUnmap(second, granularity) == hipSuccess));
  REQUIRE((hipMemAddressFree(first, granularity) == hipSuccess));
  REQUIRE((hipMemAddressFree(second, granularity) == hipSuccess));
  REQUIRE((hipMemRelease(handle) == hipSuccess));
}

TEST_CASE("HIP refuses partial unmaps and frees of mapped virtual ranges", "[hip][memory][virtual]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  REQUIRE((hipInit(0) == hipSuccess));
  hipMemAllocationProp prop{};
  prop.type = hipMemAllocationTypePinned;
  prop.location.type = hipMemLocationTypeDevice;
  prop.location.id = 0;
  size_t granularity = 0;
  REQUIRE((hipMemGetAllocationGranularity(&granularity, &prop, hipMemAllocationGranularityMinimum) == hipSuccess));
  void *address = nullptr;
  REQUIRE((hipMemAddressReserve(&address, 2 * granularity, 0, nullptr, 0) == hipSuccess));
  hipMemGenericAllocationHandle_t handle = nullptr;
  REQUIRE((hipMemCreate(&handle, 2 * granularity, &prop, 0) == hipSuccess));
  REQUIRE((hipMemMap(address, 2 * granularity, 0, handle, 0) == hipSuccess));
  CHECK((hipMemUnmap(address, granularity) == hipErrorInvalidValue));
  CHECK((hipMemAddressFree(address, 2 * granularity) == hipErrorInvalidValue));
  REQUIRE((hipMemUnmap(address, 2 * granularity) == hipSuccess));
  REQUIRE((hipMemAddressFree(address, 2 * granularity) == hipSuccess));
  REQUIRE((hipMemRelease(handle) == hipSuccess));
}

TEST_CASE("HIP virtual memory maps another handle after an unmap and release", "[hip][memory][virtual]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  REQUIRE((hipInit(0) == hipSuccess));
  hipMemAllocationProp prop{};
  prop.type = hipMemAllocationTypePinned;
  prop.location.type = hipMemLocationTypeDevice;
  prop.location.id = 0;
  size_t granularity = 0;
  REQUIRE((hipMemGetAllocationGranularity(&granularity, &prop, hipMemAllocationGranularityMinimum) == hipSuccess));
  void *address = nullptr;
  REQUIRE((hipMemAddressReserve(&address, granularity, 0, nullptr, 0) == hipSuccess));
  hipMemGenericAllocationHandle_t first = nullptr;
  hipMemGenericAllocationHandle_t second = nullptr;
  REQUIRE((hipMemCreate(&first, granularity, &prop, 0) == hipSuccess));
  REQUIRE((hipMemCreate(&second, granularity, &prop, 0) == hipSuccess));
  REQUIRE((hipMemMap(address, granularity, 0, first, 0) == hipSuccess));
  REQUIRE((hipMemUnmap(address, granularity) == hipSuccess));
  REQUIRE((hipMemRelease(first) == hipSuccess));
  REQUIRE((hipMemMap(address, granularity, 0, second, 0) == hipSuccess));
  const uint32_t other = 0xfeedface;
  std::memcpy(address, &other, sizeof(other));
  uint32_t read = 0;
  std::memcpy(&read, address, sizeof(read));
  CHECK(read == other);
  REQUIRE((hipMemUnmap(address, granularity) == hipSuccess));
  REQUIRE((hipMemAddressFree(address, granularity) == hipSuccess));
  REQUIRE((hipMemRelease(second) == hipSuccess));
}

TEST_CASE("HIP reports virtual memory management support", "[hip][memory][virtual]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  int supported = 0;
  REQUIRE((hipDeviceGetAttribute(&supported, hipDeviceAttributeVirtualMemoryManagementSupported, 0) == hipSuccess));
  CHECK(supported == 1);
}

TEST_CASE("HIP memory pool access reports read-write on the owning device", "[hip][memory-pool]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  hipMemPool_t pool = nullptr;
  hipMemPoolProps props{};
  props.allocType = hipMemAllocationTypePinned;
  props.location.type = hipMemLocationTypeDevice;
  props.location.id = 0;
  REQUIRE((hipMemPoolCreate(&pool, &props) == hipSuccess));
  hipMemLocation location{};
  location.type = hipMemLocationTypeDevice;
  location.id = 0;
  hipMemAccessFlags flags = static_cast<hipMemAccessFlags>(42);
  REQUIRE((hipMemPoolGetAccess(&flags, pool, &location) == hipSuccess));
  CHECK((flags == hipMemAccessFlagsProtReadWrite));
  CHECK((hipMemPoolGetAccess(nullptr, pool, &location) == hipErrorInvalidValue));
  CHECK((hipMemPoolGetAccess(&flags, nullptr, &location) == hipErrorInvalidValue));
  CHECK((hipMemPoolGetAccess(&flags, pool, nullptr) == hipErrorInvalidValue));
  hipMemLocation badLocation = location;
  badLocation.id = 42;
  CHECK((hipMemPoolGetAccess(&flags, pool, &badLocation) == hipErrorInvalidValue));
  hipMemAccessDesc descriptor{};
  descriptor.location = location;
  descriptor.flags = hipMemAccessFlagsProtRead;
  REQUIRE((hipMemPoolSetAccess(pool, &descriptor, 1) == hipSuccess));
  REQUIRE((hipMemPoolGetAccess(&flags, pool, &location) == hipSuccess));
  CHECK((flags == hipMemAccessFlagsProtReadWrite));
  descriptor.flags = hipMemAccessFlagsProtNone;
  CHECK((hipMemPoolSetAccess(pool, &descriptor, 1) == hipErrorInvalidDevice));
  descriptor.flags = hipMemAccessFlagsProtReadWrite;
  REQUIRE((hipMemPoolSetAccess(pool, &descriptor, 1) == hipSuccess));
  CHECK((hipMemPoolSetAccess(pool, nullptr, 0) == hipErrorInvalidValue));
  CHECK((hipMemPoolSetAccess(nullptr, &descriptor, 1) == hipErrorInvalidValue));
  descriptor.flags = static_cast<hipMemAccessFlags>(42);
  CHECK((hipMemPoolSetAccess(pool, &descriptor, 1) == hipErrorInvalidValue));
  REQUIRE((hipMemPoolDestroy(pool) == hipSuccess));
}

TEST_CASE("HIP stream attributes store the synchronisation policy", "[hip][stream]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  hipStream_t stream = nullptr;
  REQUIRE((hipStreamCreate(&stream) == hipSuccess));
  hipStreamAttrValue value{};
  value.syncPolicy = hipSyncPolicySpin;
  REQUIRE((hipStreamSetAttribute(stream, hipLaunchAttributeSynchronizationPolicy, &value) == hipSuccess));
  hipStreamAttrValue read{};
  REQUIRE((hipStreamGetAttribute(stream, hipLaunchAttributeSynchronizationPolicy, &read) == hipSuccess));
  CHECK((read.syncPolicy == hipSyncPolicySpin));
  value.syncPolicy = hipSyncPolicyBlockingSync;
  REQUIRE((hipStreamSetAttribute(stream, hipLaunchAttributeSynchronizationPolicy, &value) == hipSuccess));
  REQUIRE((hipStreamGetAttribute(stream, hipLaunchAttributeSynchronizationPolicy, &read) == hipSuccess));
  CHECK((read.syncPolicy == hipSyncPolicyBlockingSync));
  value.syncPolicy = static_cast<hipSynchronizationPolicy>(99);
  CHECK((hipStreamSetAttribute(stream, hipLaunchAttributeSynchronizationPolicy, &value) == hipErrorInvalidValue));
  CHECK((hipStreamSetAttribute(stream, hipLaunchAttributeSynchronizationPolicy, nullptr) == hipErrorInvalidValue));
  CHECK((hipStreamGetAttribute(stream, hipLaunchAttributeSynchronizationPolicy, nullptr) == hipErrorInvalidValue));
  CHECK((hipStreamGetAttribute(stream, static_cast<hipStreamAttrID>(99), &read) == hipErrorInvalidValue));
  REQUIRE((hipStreamDestroy(stream) == hipSuccess));
}

TEST_CASE("HIP graph memory high watermarks are per device", "[hip][graph][memory]") {
  gemstone_test::RpcFixture const fixture;
  const gemstone_test::RpcEnvironment environment(fixture);
  const gemstone_test::Environment deviceCount(gemstone::environment::DeviceCount, "2");
  int count = 0;
  REQUIRE((hipGetDeviceCount(&count) == hipSuccess));
  REQUIRE((count == 2));
  uint64_t zero = 0;
  for (int device = 0; device < count; ++device) {
    REQUIRE((hipDeviceSetGraphMemAttribute(device, hipGraphMemAttrUsedMemHigh, &zero) == hipSuccess));
    REQUIRE((hipDeviceSetGraphMemAttribute(device, hipGraphMemAttrReservedMemHigh, &zero) == hipSuccess));
  }
  constexpr size_t bytes = 1 << 20;
  std::array<void *, 2> pointers{};
  for (int device = 0; device < count; ++device) {
    REQUIRE((hipSetDevice(device) == hipSuccess));
    hipGraph_t graph = nullptr;
    REQUIRE((hipGraphCreate(&graph, 0) == hipSuccess));
    hipMemAllocNodeParams params{};
    params.poolProps.allocType = hipMemAllocationTypePinned;
    params.poolProps.location.type = hipMemLocationTypeDevice;
    params.poolProps.location.id = device;
    params.bytesize = bytes;
    hipGraphNode_t allocNode = nullptr;
    REQUIRE((hipGraphAddMemAllocNode(&allocNode, graph, nullptr, 0, &params) == hipSuccess));
    pointers[static_cast<size_t>(device)] = params.dptr;
    hipGraphExec_t exec = nullptr;
    REQUIRE((hipGraphInstantiate(&exec, graph, nullptr, nullptr, 0) == hipSuccess));
    hipStream_t stream = nullptr;
    REQUIRE((hipStreamCreate(&stream) == hipSuccess));
    REQUIRE((hipGraphLaunch(exec, stream) == hipSuccess));
    REQUIRE((hipStreamSynchronize(stream) == hipSuccess));
    REQUIRE((hipGraphExecDestroy(exec) == hipSuccess));
    REQUIRE((hipGraphDestroy(graph) == hipSuccess));
    REQUIRE((hipStreamDestroy(stream) == hipSuccess));
  }
  for (int device = 0; device < count; ++device) {
    uint64_t high = 0;
    REQUIRE((hipDeviceGetGraphMemAttribute(device, hipGraphMemAttrUsedMemHigh, &high) == hipSuccess));
    CHECK((high == bytes));
  }
  for (int device = 0; device < count; ++device) {
    REQUIRE((hipSetDevice(device) == hipSuccess));
    REQUIRE((hipFree(pointers[static_cast<size_t>(device)]) == hipSuccess));
  }
  REQUIRE((hipSetDevice(0) == hipSuccess));
}
