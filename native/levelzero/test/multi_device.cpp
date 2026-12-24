#include <array>
#include <cstdint>
#include <cstdio>
#include <cstring>
#include <optional>
#include <string>
#include <string_view>
#include <utility>

#include <catch2/catch_test_macros.hpp>
#include <ze_api.h>
#include <zes_api.h>

#include <gemstone/child_test.hpp>
#include <gemstone/devices.hpp>
#include <gemstone/test_support.hpp>
#include <gemstone_device_presets.hpp>

#include "../../rpc/test/rpc_fixture.hpp"
#include <environment_keys.hpp>

namespace {

gemstone_test::RpcFixture fixture;
const std::string Endpoint = fixture.endpoint();
const gemstone_test::Environment RpcEndpoint(gemstone::environment::RpcEndpoint, Endpoint.c_str());
const gemstone_test::Environment RpcClient(gemstone::environment::RpcClientId, "42");
const gemstone_test::Environment DeviceCount(gemstone::environment::DeviceCount, "2");

struct Node {
  ze_driver_handle_t driver;
  std::array<ze_device_handle_t, 2> devices;
};

ze_driver_handle_t firstDriver() {
  REQUIRE(zeInit(ZE_INIT_FLAG_GPU_ONLY) == ZE_RESULT_SUCCESS);
  uint32_t count = 1;
  ze_driver_handle_t driver = nullptr;
  REQUIRE(zeDriverGet(&count, &driver) == ZE_RESULT_SUCCESS);
  return driver;
}

Node enumerate() {
  auto *const driver = firstDriver();
  uint32_t count = 2;
  std::array<ze_device_handle_t, 2> devices{};
  REQUIRE(zeDeviceGet(driver, &count, devices.data()) == ZE_RESULT_SUCCESS);
  REQUIRE(count == 2);
  return {.driver = driver, .devices = devices};
}

ze_context_handle_t createContext(ze_driver_handle_t driver) {
  ze_context_desc_t contextDesc{};
  contextDesc.stype = ZE_STRUCTURE_TYPE_CONTEXT_DESC;
  ze_context_handle_t context = nullptr;
  REQUIRE(zeContextCreate(driver, &contextDesc, &context) == ZE_RESULT_SUCCESS);
  return context;
}

} // namespace

TEST_CASE("Level Zero enumerates the configured number of root devices", "[level-zero][multi-device]") {
  auto *const driver = firstDriver();

  uint32_t count = 0;
  REQUIRE(zeDeviceGet(driver, &count, nullptr) == ZE_RESULT_SUCCESS);
  CHECK(count == 2);

  count = 1;
  ze_device_handle_t single = nullptr;
  REQUIRE(zeDeviceGet(driver, &count, &single) == ZE_RESULT_SUCCESS);
  CHECK(count == 1);

  count = 3;
  std::array<ze_device_handle_t, 3> devices{};
  REQUIRE(zeDeviceGet(driver, &count, devices.data()) == ZE_RESULT_SUCCESS);
  CHECK(count == 2);
  CHECK(devices[0] == single);
  CHECK(devices[1] != nullptr);
  CHECK(devices[0] != devices[1]);
}

TEST_CASE("Level Zero devices report distinct uuid and pci identities", "[level-zero][multi-device]") {
  const auto node = enumerate();

  ze_device_properties_t first{};
  first.stype = ZE_STRUCTURE_TYPE_DEVICE_PROPERTIES;
  ze_device_properties_t second{};
  second.stype = ZE_STRUCTURE_TYPE_DEVICE_PROPERTIES;
  REQUIRE(zeDeviceGetProperties(node.devices[0], &first) == ZE_RESULT_SUCCESS);
  REQUIRE(zeDeviceGetProperties(node.devices[1], &second) == ZE_RESULT_SUCCESS);
  CHECK(std::memcmp(first.uuid.id, second.uuid.id, ZE_MAX_DEVICE_UUID_SIZE) != 0);
  const auto expectedUuid0 = gemstone::deviceUuid(0);
  const auto expectedUuid1 = gemstone::deviceUuid(1);
  CHECK(std::memcmp(first.uuid.id, expectedUuid0.data(), ZE_MAX_DEVICE_UUID_SIZE) == 0);
  CHECK(std::memcmp(second.uuid.id, expectedUuid1.data(), ZE_MAX_DEVICE_UUID_SIZE) == 0);

  ze_pci_ext_properties_t firstPci{};
  firstPci.stype = ZE_STRUCTURE_TYPE_PCI_EXT_PROPERTIES;
  ze_pci_ext_properties_t secondPci{};
  secondPci.stype = ZE_STRUCTURE_TYPE_PCI_EXT_PROPERTIES;
  REQUIRE(zeDevicePciGetPropertiesExt(node.devices[0], &firstPci) == ZE_RESULT_SUCCESS);
  REQUIRE(zeDevicePciGetPropertiesExt(node.devices[1], &secondPci) == ZE_RESULT_SUCCESS);
  CHECK(firstPci.address.bus != secondPci.address.bus);
  const auto expectedPci0 = gemstone::devicePciAddress(0);
  const auto expectedPci1 = gemstone::devicePciAddress(1);
  CHECK(firstPci.address.domain == expectedPci0.domain);
  CHECK(firstPci.address.bus == expectedPci0.bus);
  CHECK(firstPci.address.device == expectedPci0.device);
  CHECK(firstPci.address.function == expectedPci0.function);
  CHECK(secondPci.address.domain == expectedPci1.domain);
  CHECK(secondPci.address.bus == expectedPci1.bus);
  CHECK(secondPci.address.device == expectedPci1.device);
  CHECK(secondPci.address.function == expectedPci1.function);
}

TEST_CASE("Level Zero reports the owning device of a device allocation", "[level-zero][multi-device]") {
  const auto node = enumerate();
  auto *const context = createContext(node.driver);

  ze_device_mem_alloc_desc_t allocationDesc{};
  allocationDesc.stype = ZE_STRUCTURE_TYPE_DEVICE_MEM_ALLOC_DESC;
  void *memory = nullptr;
  REQUIRE(zeMemAllocDevice(context, &allocationDesc, 64, 64, node.devices[1], &memory) == ZE_RESULT_SUCCESS);

  ze_memory_allocation_properties_t properties{};
  properties.stype = ZE_STRUCTURE_TYPE_MEMORY_ALLOCATION_PROPERTIES;
  ze_device_handle_t owner = nullptr;
  REQUIRE(zeMemGetAllocProperties(context, memory, &properties, &owner) == ZE_RESULT_SUCCESS);
  CHECK(properties.type == ZE_MEMORY_TYPE_DEVICE);
  CHECK(owner == node.devices[1]);

  REQUIRE(zeMemFree(context, memory) == ZE_RESULT_SUCCESS);
  REQUIRE(zeContextDestroy(context) == ZE_RESULT_SUCCESS);
}

TEST_CASE("Level Zero refuses a device allocation larger than the memory of the device", "[level-zero][multi-device]") {
  const auto node = enumerate();
  auto *const context = createContext(node.driver);

  ze_device_properties_t properties{};
  properties.stype = ZE_STRUCTURE_TYPE_DEVICE_PROPERTIES;
  REQUIRE(zeDeviceGetProperties(node.devices[0], &properties) == ZE_RESULT_SUCCESS);
  ze_device_mem_alloc_desc_t allocationDesc{};
  allocationDesc.stype = ZE_STRUCTURE_TYPE_DEVICE_MEM_ALLOC_DESC;
  void *memory = nullptr;
  CHECK(zeMemAllocDevice(context, &allocationDesc, properties.maxMemAllocSize + 1, 64, node.devices[0], &memory)
        == ZE_RESULT_ERROR_UNSUPPORTED_SIZE);
  CHECK(zeMemAllocDevice(context, &allocationDesc, SIZE_MAX, 64, node.devices[0], &memory) == ZE_RESULT_ERROR_UNSUPPORTED_SIZE);
  CHECK(memory == nullptr);
  REQUIRE(zeContextDestroy(context) == ZE_RESULT_SUCCESS);
}

namespace {

constexpr uint64_t MiB = uint64_t{1} << 20;

struct Sysman {
  std::array<zes_device_handle_t, 2> devices{};

  Sysman() {
    REQUIRE(zesInit(0) == ZE_RESULT_SUCCESS);
    uint32_t drivers = 1;
    zes_driver_handle_t driver = nullptr;
    REQUIRE(zesDriverGet(&drivers, &driver) == ZE_RESULT_SUCCESS);
    uint32_t count = 2;
    REQUIRE(zesDeviceGet(driver, &count, devices.data()) == ZE_RESULT_SUCCESS);
  }

  [[nodiscard]] zes_mem_state_t memory(uint32_t ordinal) const {
    uint32_t count = 1;
    zes_mem_handle_t module = nullptr;
    REQUIRE(zesDeviceEnumMemoryModules(devices[ordinal], &count, &module) == ZE_RESULT_SUCCESS);
    zes_mem_state_t state{};
    state.stype = ZES_STRUCTURE_TYPE_MEM_STATE;
    REQUIRE(zesMemoryGetState(module, &state) == ZE_RESULT_SUCCESS);
    return state;
  }

  [[nodiscard]] uint64_t held(uint32_t ordinal) const {
    uint32_t count = 0;
    REQUIRE(zesDeviceProcessesGetState(devices[ordinal], &count, nullptr) == ZE_RESULT_SUCCESS);
    if (count == 0) return 0;
    REQUIRE(count == 1);
    zes_process_state_t process{};
    process.stype = ZES_STRUCTURE_TYPE_PROCESS_STATE;
    REQUIRE(zesDeviceProcessesGetState(devices[ordinal], &count, &process) == ZE_RESULT_SUCCESS);
    return process.memSize;
  }

  [[nodiscard]] std::array<uint64_t, 2> used() const {
    std::array<uint64_t, 2> result{};
    for (uint32_t ordinal = 0; ordinal < 2; ++ordinal) {
      result[ordinal] = held(ordinal);
      const auto state = memory(ordinal);
      CHECK(state.size - state.free == result[ordinal]);
    }
    return result;
  }
};

using Used = std::array<uint64_t, 2>;

void *deviceMemory(ze_context_handle_t context, ze_device_handle_t device, size_t size, ze_result_t expected = ZE_RESULT_SUCCESS) {
  ze_device_mem_alloc_desc_t desc{};
  desc.stype = ZE_STRUCTURE_TYPE_DEVICE_MEM_ALLOC_DESC;
  void *memory = nullptr;
  CHECK(zeMemAllocDevice(context, &desc, size, 64, device, &memory) == expected);
  return memory;
}

void *sharedMemory(ze_context_handle_t context, ze_device_handle_t device, size_t size, ze_result_t expected = ZE_RESULT_SUCCESS) {
  ze_device_mem_alloc_desc_t desc{};
  desc.stype = ZE_STRUCTURE_TYPE_DEVICE_MEM_ALLOC_DESC;
  ze_host_mem_alloc_desc_t host{};
  host.stype = ZE_STRUCTURE_TYPE_HOST_MEM_ALLOC_DESC;
  void *memory = nullptr;
  CHECK(zeMemAllocShared(context, &desc, &host, size, 64, device, &memory) == expected);
  return memory;
}

void *hostMemory(ze_context_handle_t context, size_t size) {
  ze_host_mem_alloc_desc_t desc{};
  desc.stype = ZE_STRUCTURE_TYPE_HOST_MEM_ALLOC_DESC;
  void *memory = nullptr;
  CHECK(zeMemAllocHost(context, &desc, size, 64, &memory) == ZE_RESULT_SUCCESS);
  return memory;
}

ze_physical_mem_handle_t physicalMemory(ze_context_handle_t context, ze_device_handle_t device, size_t size, ze_physical_mem_flags_t flags,
                                        ze_result_t expected = ZE_RESULT_SUCCESS) {
  ze_physical_mem_desc_t desc{};
  desc.stype = ZE_STRUCTURE_TYPE_PHYSICAL_MEM_DESC;
  desc.flags = flags;
  desc.size = size;
  ze_physical_mem_handle_t memory = nullptr;
  CHECK(zePhysicalMemCreate(context, device, &desc, &memory) == expected);
  return memory;
}

ze_image_handle_t image(ze_context_handle_t context, ze_device_handle_t device, uint32_t megabytes,
                        ze_result_t expected = ZE_RESULT_SUCCESS) {
  ze_image_desc_t desc{};
  desc.stype = ZE_STRUCTURE_TYPE_IMAGE_DESC;
  desc.type = ZE_IMAGE_TYPE_2D;
  desc.format = {.layout = ZE_IMAGE_FORMAT_LAYOUT_8_8_8_8,
                 .type = ZE_IMAGE_FORMAT_TYPE_UINT,
                 .x = ZE_IMAGE_FORMAT_SWIZZLE_R,
                 .y = ZE_IMAGE_FORMAT_SWIZZLE_G,
                 .z = ZE_IMAGE_FORMAT_SWIZZLE_B,
                 .w = ZE_IMAGE_FORMAT_SWIZZLE_A};
  desc.width = 1024;
  desc.height = 256 * megabytes;
  desc.depth = 1;
  ze_image_handle_t result = nullptr;
  CHECK(zeImageCreate(context, device, &desc, &result) == expected);
  return result;
}

} // namespace

TEST_CASE("Level Zero counts the device memory that the program holds", "[level-zero][multi-device][memory]") {
  const gemstone_test::Environment preset(gemstone::environment::Device, "Radeon RX 9070 XT");
  const gemstone_test::Environment unpublished("XDG_RUNTIME_DIR", nullptr);
  const auto node = enumerate();
  const Sysman sysman;
  auto *const context = createContext(node.driver);
  CHECK(sysman.used() == Used{0, 0});

  auto *const device = deviceMemory(context, node.devices[0], 8 * MiB);
  CHECK(sysman.used() == Used{8 * MiB, 0});
  auto *const shared = sharedMemory(context, node.devices[1], 4 * MiB);
  CHECK(sysman.used() == Used{8 * MiB, 4 * MiB});
  auto *const unassociated = sharedMemory(context, nullptr, 2 * MiB);
  CHECK(sysman.used() == Used{10 * MiB, 4 * MiB});
  auto *const host = hostMemory(context, MiB);
  CHECK(sysman.used() == Used{10 * MiB, 4 * MiB});

  size_t page = 0;
  REQUIRE(zeVirtualMemQueryPageSize(context, node.devices[0], MiB, &page) == ZE_RESULT_SUCCESS);
  const size_t mapped = 4 * MiB / page * page;
  REQUIRE(mapped == 4 * MiB);
  void *reserved = nullptr;
  REQUIRE(zeVirtualMemReserve(context, nullptr, mapped, &reserved) == ZE_RESULT_SUCCESS);
  CHECK(sysman.used() == Used{10 * MiB, 4 * MiB});
  auto *const physical = physicalMemory(context, node.devices[1], mapped, ZE_PHYSICAL_MEM_FLAG_ALLOCATE_ON_DEVICE);
  CHECK(sysman.used() == Used{10 * MiB, 8 * MiB});
  auto *const onHost = physicalMemory(context, node.devices[1], mapped, ZE_PHYSICAL_MEM_FLAG_ALLOCATE_ON_HOST);
  CHECK(sysman.used() == Used{10 * MiB, 8 * MiB});
  REQUIRE(zeVirtualMemMap(context, reserved, mapped, physical, 0, ZE_MEMORY_ACCESS_ATTRIBUTE_READWRITE) == ZE_RESULT_SUCCESS);
  CHECK(sysman.used() == Used{10 * MiB, 8 * MiB});

  auto *const texels = image(context, node.devices[0], 4);
  CHECK(sysman.used() == Used{14 * MiB, 8 * MiB});
  ze_sampler_desc_t samplerDesc{};
  samplerDesc.stype = ZE_STRUCTURE_TYPE_SAMPLER_DESC;
  ze_sampler_handle_t sampler = nullptr;
  REQUIRE(zeSamplerCreate(context, node.devices[0], &samplerDesc, &sampler) == ZE_RESULT_SUCCESS);
  CHECK(sysman.used() == Used{14 * MiB, 8 * MiB});

  REQUIRE(zeImageDestroy(texels) == ZE_RESULT_SUCCESS);
  CHECK(sysman.used() == Used{10 * MiB, 8 * MiB});
  REQUIRE(zeVirtualMemUnmap(context, reserved, mapped) == ZE_RESULT_SUCCESS);
  REQUIRE(zePhysicalMemDestroy(context, physical) == ZE_RESULT_SUCCESS);
  CHECK(sysman.used() == Used{10 * MiB, 4 * MiB});
  REQUIRE(zePhysicalMemDestroy(context, onHost) == ZE_RESULT_SUCCESS);
  REQUIRE(zeVirtualMemFree(context, reserved, mapped) == ZE_RESULT_SUCCESS);
  REQUIRE(zeMemFree(context, device) == ZE_RESULT_SUCCESS);
  CHECK(sysman.used() == Used{2 * MiB, 4 * MiB});
  ze_memory_free_ext_desc_t deferred{};
  deferred.stype = ZE_STRUCTURE_TYPE_MEMORY_FREE_EXT_DESC;
  deferred.freePolicy = ZE_DRIVER_MEMORY_FREE_POLICY_EXT_FLAG_DEFER_FREE;
  REQUIRE(zeMemFreeExt(context, &deferred, shared) == ZE_RESULT_SUCCESS);
  CHECK(sysman.used() == Used{2 * MiB, 0});
  REQUIRE(zeMemFree(context, host) == ZE_RESULT_SUCCESS);
  CHECK(unassociated != nullptr);
  REQUIRE(zeSamplerDestroy(sampler) == ZE_RESULT_SUCCESS);
  REQUIRE(zeContextDestroy(context) == ZE_RESULT_SUCCESS);
  CHECK(sysman.used() == Used{0, 0});
}

TEST_CASE("Level Zero counts allocations past the memory of the device", "[level-zero][multi-device][memory]") {
  const gemstone_test::Environment capacity(gemstone::environment::DeviceMemoryBytes, "16777216");
  const gemstone_test::Environment unpublished("XDG_RUNTIME_DIR", nullptr);
  const auto node = enumerate();
  const Sysman sysman;
  auto *const context = createContext(node.driver);
  CHECK(sysman.memory(0).size == 16 * MiB);
  CHECK(sysman.memory(0).free == 16 * MiB);

  auto *const first = deviceMemory(context, node.devices[0], 12 * MiB);
  CHECK(sysman.memory(0).free == 4 * MiB);
  auto *const second = deviceMemory(context, node.devices[0], 8 * MiB);
  auto *const shared = sharedMemory(context, node.devices[0], 8 * MiB);
  auto *const physical = physicalMemory(context, node.devices[0], 8 * MiB, ZE_PHYSICAL_MEM_FLAG_ALLOCATE_ON_DEVICE);
  auto *const texels = image(context, node.devices[0], 8);
  CHECK(sysman.held(0) == 44 * MiB);
  CHECK(sysman.memory(0).size == 16 * MiB);
  CHECK(sysman.memory(0).free == 0);
  CHECK(sysman.memory(1).free == 16 * MiB);

  CHECK(deviceMemory(context, node.devices[0], 17 * MiB, ZE_RESULT_ERROR_UNSUPPORTED_SIZE) == nullptr);
  CHECK(image(context, node.devices[0], 17, ZE_RESULT_ERROR_OUT_OF_DEVICE_MEMORY) == nullptr);
  CHECK(sysman.held(0) == 44 * MiB);

  REQUIRE(zeImageDestroy(texels) == ZE_RESULT_SUCCESS);
  REQUIRE(zePhysicalMemDestroy(context, physical) == ZE_RESULT_SUCCESS);
  for (auto *const each : {first, second, shared})
    REQUIRE(zeMemFree(context, each) == ZE_RESULT_SUCCESS);
  CHECK(sysman.used() == Used{0, 0});
  REQUIRE(zeContextDestroy(context) == ZE_RESULT_SUCCESS);
}

TEST_CASE("Level Zero exposes peer access between root devices", "[level-zero][multi-device]") {
  const auto node = enumerate();

  ze_bool_t value = 0;
  REQUIRE(zeDeviceCanAccessPeer(node.devices[0], node.devices[1], &value) == ZE_RESULT_SUCCESS);
  CHECK(value != 0);
  REQUIRE(zeDeviceCanAccessPeer(node.devices[1], node.devices[0], &value) == ZE_RESULT_SUCCESS);
  CHECK(value != 0);
  CHECK(zeDeviceCanAccessPeer(nullptr, node.devices[1], &value) == ZE_RESULT_ERROR_INVALID_NULL_HANDLE);
  CHECK(zeDeviceCanAccessPeer(node.devices[0], node.devices[1], nullptr) == ZE_RESULT_ERROR_INVALID_NULL_POINTER);

  ze_device_p2p_properties_t p2p{};
  p2p.stype = ZE_STRUCTURE_TYPE_DEVICE_P2P_PROPERTIES;
  REQUIRE(zeDeviceGetP2PProperties(node.devices[0], node.devices[1], &p2p) == ZE_RESULT_SUCCESS);
  CHECK((p2p.flags & ZE_DEVICE_P2P_PROPERTY_FLAG_ACCESS) != 0);
  CHECK((p2p.flags & ZE_DEVICE_P2P_PROPERTY_FLAG_ATOMICS) != 0);
}

TEST_CASE("Level Zero copies between device allocations owned by different devices", "[level-zero][multi-device]") {
  const auto node = enumerate();
  auto *const context = createContext(node.driver);

  ze_device_mem_alloc_desc_t allocationDesc{};
  allocationDesc.stype = ZE_STRUCTURE_TYPE_DEVICE_MEM_ALLOC_DESC;
  void *source = nullptr;
  void *destination = nullptr;
  REQUIRE(zeMemAllocDevice(context, &allocationDesc, 64, 64, node.devices[1], &source) == ZE_RESULT_SUCCESS);
  REQUIRE(zeMemAllocDevice(context, &allocationDesc, 64, 64, node.devices[0], &destination) == ZE_RESULT_SUCCESS);
  auto *sourceBytes = static_cast<uint8_t *>(source);
  for (uint32_t i = 0; i < 64; ++i)
    sourceBytes[i] = static_cast<uint8_t>(i + 1);
  std::memset(destination, 0, 64);

  ze_command_queue_desc_t queueDesc{};
  queueDesc.stype = ZE_STRUCTURE_TYPE_COMMAND_QUEUE_DESC;
  queueDesc.mode = ZE_COMMAND_QUEUE_MODE_ASYNCHRONOUS;
  ze_command_queue_handle_t queue = nullptr;
  REQUIRE(zeCommandQueueCreate(context, node.devices[0], &queueDesc, &queue) == ZE_RESULT_SUCCESS);
  ze_command_list_desc_t listDesc{};
  listDesc.stype = ZE_STRUCTURE_TYPE_COMMAND_LIST_DESC;
  ze_command_list_handle_t list = nullptr;
  REQUIRE(zeCommandListCreate(context, node.devices[0], &listDesc, &list) == ZE_RESULT_SUCCESS);
  REQUIRE(zeCommandListAppendMemoryCopy(list, destination, source, 64, nullptr, 0, nullptr) == ZE_RESULT_SUCCESS);
  REQUIRE(zeCommandListClose(list) == ZE_RESULT_SUCCESS);

  ze_fence_desc_t fenceDesc{};
  fenceDesc.stype = ZE_STRUCTURE_TYPE_FENCE_DESC;
  ze_fence_handle_t fence = nullptr;
  REQUIRE(zeFenceCreate(queue, &fenceDesc, &fence) == ZE_RESULT_SUCCESS);
  REQUIRE(zeCommandQueueExecuteCommandLists(queue, 1, &list, fence) == ZE_RESULT_SUCCESS);
  REQUIRE(zeFenceHostSynchronize(fence, 5'000'000'000ULL) == ZE_RESULT_SUCCESS);
  CHECK(std::memcmp(source, destination, 64) == 0);

  REQUIRE(zeFenceDestroy(fence) == ZE_RESULT_SUCCESS);
  REQUIRE(zeCommandListDestroy(list) == ZE_RESULT_SUCCESS);
  REQUIRE(zeCommandQueueDestroy(queue) == ZE_RESULT_SUCCESS);
  REQUIRE(zeMemFree(context, source) == ZE_RESULT_SUCCESS);
  REQUIRE(zeMemFree(context, destination) == ZE_RESULT_SUCCESS);
  REQUIRE(zeContextDestroy(context) == ZE_RESULT_SUCCESS);
}

TEST_CASE("Level Zero limits root devices to ZE_AFFINITY_MASK", "[level-zero][multi-device]") {
  const auto node = enumerate();
  std::array<ze_device_handle_t, 2> devices{};

  SECTION("selects a single device by ordinal") {
    const gemstone_test::Environment affinity("ZE_AFFINITY_MASK", "1");
    uint32_t count = 2;
    REQUIRE(zeDeviceGet(node.driver, &count, devices.data()) == ZE_RESULT_SUCCESS);
    CHECK(count == 1);
    CHECK(devices[0] == node.devices[1]);
  }

  SECTION("keeps the order given by the mask") {
    const gemstone_test::Environment affinity("ZE_AFFINITY_MASK", "1,0");
    uint32_t count = 2;
    REQUIRE(zeDeviceGet(node.driver, &count, devices.data()) == ZE_RESULT_SUCCESS);
    CHECK(count == 2);
    CHECK(devices[0] == node.devices[1]);
    CHECK(devices[1] == node.devices[0]);
  }

  SECTION("treats an empty mask as unset") {
    const gemstone_test::Environment affinity("ZE_AFFINITY_MASK", "");
    uint32_t count = 2;
    REQUIRE(zeDeviceGet(node.driver, &count, devices.data()) == ZE_RESULT_SUCCESS);
    CHECK(count == 2);
  }

  SECTION("rejects ordinals beyond the configured count") {
    const gemstone_test::Environment affinity("ZE_AFFINITY_MASK", "2");
    uint32_t count = 0;
    CHECK(zeDeviceGet(node.driver, &count, nullptr) == ZE_RESULT_ERROR_INVALID_ARGUMENT);
  }

  SECTION("rejects a malformed mask") {
    const gemstone_test::Environment affinity("ZE_AFFINITY_MASK", "0,,1");
    uint32_t count = 0;
    CHECK(zeDeviceGet(node.driver, &count, nullptr) == ZE_RESULT_ERROR_INVALID_ARGUMENT);
  }
}

namespace {

ze_module_handle_t loadModule(ze_context_handle_t context, ze_device_handle_t device) {
  ze_module_desc_t moduleDesc{};
  moduleDesc.stype = ZE_STRUCTURE_TYPE_MODULE_DESC;
  moduleDesc.format = ZE_MODULE_FORMAT_IL_SPIRV;
  moduleDesc.inputSize = sizeof(gemstone_test::RpcFixture::Spirv);
  moduleDesc.pInputModule = reinterpret_cast<const uint8_t *>(gemstone_test::RpcFixture::Spirv);
  ze_module_handle_t module = nullptr;
  REQUIRE(zeModuleCreate(context, device, &moduleDesc, &module, nullptr) == ZE_RESULT_SUCCESS);
  return module;
}

ze_result_t launchOn(ze_context_handle_t context, ze_device_handle_t device, ze_kernel_handle_t kernel) {
  const ze_group_count_t groups{.groupCountX = 1, .groupCountY = 1, .groupCountZ = 1};
  ze_command_queue_desc_t queueDesc{};
  queueDesc.stype = ZE_STRUCTURE_TYPE_COMMAND_QUEUE_DESC;
  queueDesc.mode = ZE_COMMAND_QUEUE_MODE_SYNCHRONOUS;
  ze_command_queue_handle_t queue = nullptr;
  REQUIRE(zeCommandQueueCreate(context, device, &queueDesc, &queue) == ZE_RESULT_SUCCESS);
  ze_command_list_desc_t listDesc{};
  listDesc.stype = ZE_STRUCTURE_TYPE_COMMAND_LIST_DESC;
  ze_command_list_handle_t list = nullptr;
  REQUIRE(zeCommandListCreate(context, device, &listDesc, &list) == ZE_RESULT_SUCCESS);
  REQUIRE(zeCommandListAppendLaunchKernel(list, kernel, &groups, nullptr, 0, nullptr) == ZE_RESULT_SUCCESS);
  REQUIRE(zeCommandListClose(list) == ZE_RESULT_SUCCESS);
  const auto result = zeCommandQueueExecuteCommandLists(queue, 1, &list, nullptr);
  if (result == ZE_RESULT_SUCCESS) REQUIRE(zeCommandQueueSynchronize(queue, UINT64_MAX) == ZE_RESULT_SUCCESS);
  REQUIRE(zeCommandListDestroy(list) == ZE_RESULT_SUCCESS);
  REQUIRE(zeCommandQueueDestroy(queue) == ZE_RESULT_SUCCESS);
  return result;
}

} // namespace

TEST_CASE("Level Zero device lost is per device child", "[.]") {
  const auto node = enumerate();
  auto *const context = createContext(node.driver);
  fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = 0});

  ze_kernel_desc_t kernelDesc{};
  kernelDesc.stype = ZE_STRUCTURE_TYPE_KERNEL_DESC;
  kernelDesc.pKernelName = "kernel";
  ze_device_mem_alloc_desc_t allocationDesc{};
  allocationDesc.stype = ZE_STRUCTURE_TYPE_DEVICE_MEM_ALLOC_DESC;
  const uint32_t seed = 0;
  std::array<ze_kernel_handle_t, 2> kernels{};
  for (size_t index = 0; index < kernels.size(); ++index) {
    auto *const module = loadModule(context, node.devices[index]);
    REQUIRE(zeKernelCreate(module, &kernelDesc, &kernels[index]) == ZE_RESULT_SUCCESS);
    void *output = nullptr;
    REQUIRE(zeMemAllocDevice(context, &allocationDesc, 64, 64, node.devices[index], &output) == ZE_RESULT_SUCCESS);
    REQUIRE(zeKernelSetArgumentValue(kernels[index], 0, sizeof(output), &output) == ZE_RESULT_SUCCESS);
    REQUIRE(zeKernelSetArgumentValue(kernels[index], 1, sizeof(seed), &seed) == ZE_RESULT_SUCCESS);
  }

  fixture.failNextCompletion();
  CHECK(launchOn(context, node.devices[0], kernels[0]) == ZE_RESULT_ERROR_DEVICE_LOST);
  CHECK(launchOn(context, node.devices[0], kernels[0]) == ZE_RESULT_ERROR_DEVICE_LOST);
  CHECK(launchOn(context, node.devices[1], kernels[1]) == ZE_RESULT_SUCCESS);
  REQUIRE(zeContextDestroy(context) == ZE_RESULT_SUCCESS);
}

TEST_CASE("Level Zero context memory and launches belong to every device in the context", "[level-zero][multi-device]") {
  const auto node = enumerate();
  auto *const context = createContext(node.driver);
  ze_device_mem_alloc_desc_t allocationDesc{};
  allocationDesc.stype = ZE_STRUCTURE_TYPE_DEVICE_MEM_ALLOC_DESC;
  void *output = nullptr;
  REQUIRE(zeMemAllocDevice(context, &allocationDesc, 64, 64, node.devices[1], &output) == ZE_RESULT_SUCCESS);
  CHECK(fixture.allocationDevicesOf(output) == std::optional<uint32_t>(0b11U));

  fixture.expect({.local = 1, .groups = 1, .global = 1, .offset = 0, .seed = 0});
  auto *const module = loadModule(context, node.devices[1]);
  ze_kernel_desc_t kernelDesc{};
  kernelDesc.stype = ZE_STRUCTURE_TYPE_KERNEL_DESC;
  kernelDesc.pKernelName = "kernel";
  ze_kernel_handle_t kernel = nullptr;
  REQUIRE(zeKernelCreate(module, &kernelDesc, &kernel) == ZE_RESULT_SUCCESS);
  const uint32_t seed = 0;
  REQUIRE(zeKernelSetArgumentValue(kernel, 0, sizeof(output), &output) == ZE_RESULT_SUCCESS);
  REQUIRE(zeKernelSetArgumentValue(kernel, 1, sizeof(seed), &seed) == ZE_RESULT_SUCCESS);
  REQUIRE(launchOn(context, node.devices[1], kernel) == ZE_RESULT_SUCCESS);
  CHECK(fixture.lastLaunch().device.value == 1);

  REQUIRE(zeKernelDestroy(kernel) == ZE_RESULT_SUCCESS);
  REQUIRE(zeModuleDestroy(module) == ZE_RESULT_SUCCESS);
  REQUIRE(zeMemFree(context, output) == ZE_RESULT_SUCCESS);
  REQUIRE(zeContextDestroy(context) == ZE_RESULT_SUCCESS);
}

TEST_CASE("Level Zero device lost is per device", "[level-zero][multi-device]") {
  const auto outcome = gemstone_test::runChildTest("Level Zero device lost is per device child");
  CAPTURE(outcome.output);
  CHECK(outcome.signal == 0);
  CHECK(outcome.exitCode == 0);
}

TEST_CASE("Sysman reports the preset identity, memory, and engines", "[level-zero][sysman]") {
  const gemstone_test::Environment presetEnv(gemstone::environment::Device, "Radeon RX 9070 XT");
  REQUIRE(zesInit(0) == ZE_RESULT_SUCCESS);
  uint32_t driverCount = 1;
  zes_driver_handle_t sysmanDriver = nullptr;
  REQUIRE(zesDriverGet(&driverCount, &sysmanDriver) == ZE_RESULT_SUCCESS);
  REQUIRE(driverCount == 1);
  uint32_t deviceCount = 0;
  REQUIRE(zesDeviceGet(sysmanDriver, &deviceCount, nullptr) == ZE_RESULT_SUCCESS);
  REQUIRE(deviceCount == 2);
  std::array<zes_device_handle_t, 2> sysmanDevices{};
  REQUIRE(zesDeviceGet(sysmanDriver, &deviceCount, sysmanDevices.data()) == ZE_RESULT_SUCCESS);

  auto *const driver = firstDriver();
  uint32_t coreCount = 2;
  std::array<ze_device_handle_t, 2> coreDevices{};
  REQUIRE(zeDeviceGet(driver, &coreCount, coreDevices.data()) == ZE_RESULT_SUCCESS);

  const auto preset = gemstone::devicePreset("Radeon RX 9070 XT");
  REQUIRE(preset.has_value());
  if (!preset.has_value()) return;
  for (uint32_t index = 0; index < 2; ++index) {
    INFO("ordinal " << index);
    zes_device_properties_t properties{};
    properties.stype = ZES_STRUCTURE_TYPE_DEVICE_PROPERTIES;
    zes_device_ext_properties_t extended{};
    extended.stype = ZES_STRUCTURE_TYPE_DEVICE_EXT_PROPERTIES;
    properties.pNext = &extended;
    REQUIRE(zesDeviceGetProperties(sysmanDevices[index], &properties) == ZE_RESULT_SUCCESS);
    CHECK(std::string(properties.modelName) == std::string(preset->name));
    CHECK(std::string(properties.serialNumber) == gemstone::deviceUuidText(index));
    CHECK(std::string(properties.boardNumber) == gemstone::devicePciBusId(index));

    ze_device_properties_t core{};
    core.stype = ZE_STRUCTURE_TYPE_DEVICE_PROPERTIES;
    REQUIRE(zeDeviceGetProperties(coreDevices[index], &core) == ZE_RESULT_SUCCESS);
    CHECK(std::memcmp(extended.uuid.id, core.uuid.id, ZE_MAX_DEVICE_UUID_SIZE) == 0);

    uint32_t memoryCount = 0;
    REQUIRE(zesDeviceEnumMemoryModules(sysmanDevices[index], &memoryCount, nullptr) == ZE_RESULT_SUCCESS);
    REQUIRE(memoryCount == 1);
    zes_mem_handle_t memory = nullptr;
    REQUIRE(zesDeviceEnumMemoryModules(sysmanDevices[index], &memoryCount, &memory) == ZE_RESULT_SUCCESS);
    zes_mem_properties_t memoryProperties{};
    memoryProperties.stype = ZES_STRUCTURE_TYPE_MEM_PROPERTIES;
    REQUIRE(zesMemoryGetProperties(memory, &memoryProperties) == ZE_RESULT_SUCCESS);
    CHECK(std::cmp_equal(memoryProperties.physicalSize, preset->memoryBytes));
    CHECK(memoryProperties.busWidth == preset->busWidthBits);
    zes_mem_state_t memoryState{};
    memoryState.stype = ZES_STRUCTURE_TYPE_MEM_STATE;
    REQUIRE(zesMemoryGetState(memory, &memoryState) == ZE_RESULT_SUCCESS);
    CHECK(std::cmp_equal(memoryState.free, preset->memoryBytes));
    CHECK(std::cmp_equal(memoryState.size, preset->memoryBytes));

    uint32_t engineCount = 0;
    REQUIRE(zesDeviceEnumEngineGroups(sysmanDevices[index], &engineCount, nullptr) == ZE_RESULT_SUCCESS);
    CHECK(engineCount == 2);
    std::array<zes_engine_handle_t, 2> engines{};
    REQUIRE(zesDeviceEnumEngineGroups(sysmanDevices[index], &engineCount, engines.data()) == ZE_RESULT_SUCCESS);
    for (auto *const engine : engines) {
      zes_engine_properties_t engineProperties{};
      engineProperties.stype = ZES_STRUCTURE_TYPE_ENGINE_PROPERTIES;
      REQUIRE(zesEngineGetProperties(engine, &engineProperties) == ZE_RESULT_SUCCESS);
      zes_engine_stats_t stats{};
      REQUIRE(zesEngineGetActivity(engine, &stats) == ZE_RESULT_SUCCESS);
      CHECK(stats.activeTime == 0);
    }

    uint32_t processCount = 1;
    REQUIRE(zesDeviceProcessesGetState(sysmanDevices[index], &processCount, nullptr) == ZE_RESULT_SUCCESS);
    CHECK(processCount == 0);
  }
}
