#include <algorithm>
#include <array>
#include <cstdint>
#include <cstring>
#include <set>
#include <stdexcept>
#include <string>
#include <string_view>
#include <utility>
#include <vector>

#include <catch2/catch_test_macros.hpp>

#include <gemstone/test_support.hpp>
#include <gemstone_device_presets.hpp>
#include <gemstone_target_limits.hpp>

#include "../../rpc/test/rpc_fixture.hpp"
#include <environment_keys.hpp>
#include <vulkan/vulkan.h>

namespace {

gemstone_test::RpcFixture fixture;
const std::string Endpoint = fixture.endpoint();
const gemstone_test::Environment RpcEndpoint(gemstone::environment::RpcEndpoint, Endpoint.c_str());
const gemstone_test::Environment RpcClient(gemstone::environment::RpcClientId, "42");
const gemstone_test::Environment DeviceCount(gemstone::environment::DeviceCount, "2");

struct Instance {
  VkInstance instance = VK_NULL_HANDLE;
  Instance() {
    const char *extensions[] = {VK_KHR_GET_PHYSICAL_DEVICE_PROPERTIES_2_EXTENSION_NAME};
    VkInstanceCreateInfo info{};
    info.sType = VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO;
    info.enabledExtensionCount = 1;
    info.ppEnabledExtensionNames = extensions;
    REQUIRE(vkCreateInstance(&info, nullptr, &instance) == VK_SUCCESS);
  }
  ~Instance() { vkDestroyInstance(instance, nullptr); }
  Instance(const Instance &) = delete;
  Instance &operator=(const Instance &) = delete;
};

std::array<VkPhysicalDevice, 2> enumerate(VkInstance instance) {
  uint32_t count = 0;
  REQUIRE(vkEnumeratePhysicalDevices(instance, &count, nullptr) == VK_SUCCESS);
  REQUIRE(count == 2);
  std::array<VkPhysicalDevice, 2> devices{};
  REQUIRE(vkEnumeratePhysicalDevices(instance, &count, devices.data()) == VK_SUCCESS);
  REQUIRE(count == 2);
  return devices;
}

struct Identity {
  uint32_t deviceID = 0;
  VkPhysicalDeviceIDProperties id{};
  VkPhysicalDevicePCIBusInfoPropertiesEXT pci{};
};

Identity identity(VkPhysicalDevice physical) {
  Identity result;
  result.pci.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_PCI_BUS_INFO_PROPERTIES_EXT;
  result.id.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_ID_PROPERTIES;
  result.id.pNext = &result.pci;
  VkPhysicalDeviceProperties2 properties{};
  properties.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_PROPERTIES_2;
  properties.pNext = &result.id;
  vkGetPhysicalDeviceProperties2(physical, &properties);
  result.deviceID = properties.properties.deviceID;
  return result;
}

gemstone::DevicePreset preset(std::string_view name) {
  const auto found = gemstone::devicePreset(name);
  if (!found) throw std::runtime_error("unknown preset");
  return *found;
}

std::vector<std::string> deviceExtensions(VkPhysicalDevice physical) {
  uint32_t count = 0;
  REQUIRE(vkEnumerateDeviceExtensionProperties(physical, nullptr, &count, nullptr) == VK_SUCCESS);
  std::vector<VkExtensionProperties> properties(count);
  REQUIRE(vkEnumerateDeviceExtensionProperties(physical, nullptr, &count, properties.data()) == VK_SUCCESS);
  std::vector<std::string> names;
  names.reserve(properties.size());
  for (const auto &property : properties)
    names.emplace_back(property.extensionName);
  return names;
}

bool listed(const std::vector<std::string> &extensions, const char *name) {
  return std::find(extensions.begin(), extensions.end(), name) != extensions.end();
}

} // namespace

TEST_CASE("Vulkan enumerates the configured number of physical devices", "[vulkan][multi-device]") {
  const Instance context;

  uint32_t count = 0;
  REQUIRE(vkEnumeratePhysicalDevices(context.instance, &count, nullptr) == VK_SUCCESS);
  CHECK(count == 2);

  std::array<VkPhysicalDevice, 3> devices{};
  count = 3;
  REQUIRE(vkEnumeratePhysicalDevices(context.instance, &count, devices.data()) == VK_SUCCESS);
  CHECK(count == 2);
  CHECK(devices[0] != VK_NULL_HANDLE);
  CHECK(devices[1] != VK_NULL_HANDLE);
  CHECK(devices[0] != devices[1]);
  CHECK(devices[2] == VK_NULL_HANDLE);

  count = 1;
  std::array<VkPhysicalDevice, 1> first{};
  CHECK(vkEnumeratePhysicalDevices(context.instance, &count, first.data()) == VK_INCOMPLETE);
  CHECK(first[0] == devices[0]);
}

TEST_CASE("Vulkan physical devices expose distinct identities", "[vulkan][multi-device]") {
  const Instance context;
  const auto physical = enumerate(context.instance);

  const auto first = identity(physical[0]);
  const auto second = identity(physical[1]);
  CHECK(first.deviceID == 1);
  CHECK(second.deviceID == 2);
  CHECK(std::memcmp(first.id.deviceUUID, second.id.deviceUUID, VK_UUID_SIZE) != 0);
  CHECK(first.id.deviceUUID[VK_UUID_SIZE - 1] != second.id.deviceUUID[VK_UUID_SIZE - 1]);
  CHECK(std::memcmp(first.id.driverUUID, second.id.driverUUID, VK_UUID_SIZE) == 0);
  const auto expectedUuid0 = gemstone::deviceUuid(0);
  const auto expectedUuid1 = gemstone::deviceUuid(1);
  CHECK(std::memcmp(first.id.deviceUUID, expectedUuid0.data(), VK_UUID_SIZE) == 0);
  CHECK(std::memcmp(second.id.deviceUUID, expectedUuid1.data(), VK_UUID_SIZE) == 0);
  const auto expectedPci0 = gemstone::devicePciAddress(0);
  const auto expectedPci1 = gemstone::devicePciAddress(1);
  CHECK(first.pci.pciDomain == expectedPci0.domain);
  CHECK(first.pci.pciBus == expectedPci0.bus);
  CHECK(first.pci.pciDevice == expectedPci0.device);
  CHECK(first.pci.pciFunction == expectedPci0.function);
  CHECK(second.pci.pciDomain == expectedPci1.domain);
  CHECK(second.pci.pciBus == expectedPci1.bus);
  CHECK(second.pci.pciDevice == expectedPci1.device);
  CHECK(second.pci.pciFunction == expectedPci1.function);
}

TEST_CASE("Vulkan device groups cover each physical device", "[vulkan][multi-device]") {
  const Instance context;
  const auto physical = enumerate(context.instance);

  uint32_t count = 0;
  REQUIRE(vkEnumeratePhysicalDeviceGroups(context.instance, &count, nullptr) == VK_SUCCESS);
  CHECK(count == 2);

  std::array<VkPhysicalDeviceGroupProperties, 2> groups{};
  for (auto &group : groups)
    group.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_GROUP_PROPERTIES;
  REQUIRE(vkEnumeratePhysicalDeviceGroups(context.instance, &count, groups.data()) == VK_SUCCESS);
  REQUIRE(count == 2);
  CHECK(groups[0].physicalDeviceCount == 1);
  CHECK(groups[1].physicalDeviceCount == 1);
  CHECK(groups[0].physicalDevices[0] == physical[0]);
  CHECK(groups[1].physicalDevices[0] == physical[1]);
}

TEST_CASE("Vulkan creates a logical device on each physical device", "[vulkan][multi-device]") {
  const Instance context;
  const auto physical = enumerate(context.instance);

  const float priority = 1.0F;
  VkDeviceQueueCreateInfo queue{};
  queue.sType = VK_STRUCTURE_TYPE_DEVICE_QUEUE_CREATE_INFO;
  queue.queueCount = 1;
  queue.pQueuePriorities = &priority;
  VkDeviceCreateInfo info{};
  info.sType = VK_STRUCTURE_TYPE_DEVICE_CREATE_INFO;
  info.queueCreateInfoCount = 1;
  info.pQueueCreateInfos = &queue;

  std::set<VkDevice> created;
  for (auto *const candidate : physical) {
    VkDevice device = VK_NULL_HANDLE;
    REQUIRE(vkCreateDevice(candidate, &info, nullptr, &device) == VK_SUCCESS);
    REQUIRE(device != VK_NULL_HANDLE);
    created.insert(device);
  }
  CHECK(created.size() == 2);
  for (auto *const device : created)
    vkDestroyDevice(device, nullptr);
}

TEST_CASE("Vulkan reports the name and memory of the selected device preset", "[vulkan][multi-device]") {
  const gemstone_test::Environment preset(gemstone::environment::Device, "GeForce RTX 5080");
  const Instance context;
  const auto physical = enumerate(context.instance);
  VkPhysicalDeviceProperties properties{};
  vkGetPhysicalDeviceProperties(physical[0], &properties);
  CHECK(std::string(properties.deviceName) == "GeForce RTX 5080");

  VkPhysicalDeviceMemoryProperties memory{};
  vkGetPhysicalDeviceMemoryProperties(physical[0], &memory);
  REQUIRE(memory.memoryHeapCount >= 1);
  CHECK(memory.memoryHeaps[0].size == (VkDeviceSize{16} << 30));
}

TEST_CASE("Vulkan shader core properties report the preset's compute units", "[vulkan][multi-device]") {
  const auto radeon = preset("Radeon RX 9070 XT");
  const gemstone_test::Environment device(gemstone::environment::Device, "Radeon RX 9070 XT");
  const Instance context;
  const auto physical = enumerate(context.instance);

  VkPhysicalDeviceShaderCoreProperties2AMD core2{};
  core2.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_CORE_PROPERTIES_2_AMD;
  VkPhysicalDeviceShaderCorePropertiesAMD core{};
  core.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_CORE_PROPERTIES_AMD;
  core.pNext = &core2;
  VkPhysicalDeviceProperties2 properties{};
  properties.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_PROPERTIES_2;
  properties.pNext = &core;
  vkGetPhysicalDeviceProperties2(physical[0], &properties);
  if (radeon.pci) CHECK(properties.properties.vendorID == radeon.pci->vendorId);
  CHECK(core.shaderEngineCount * core.shaderArraysPerEngineCount * core.computeUnitsPerShaderArray
        == static_cast<uint32_t>(radeon.multiprocessors));
  CHECK(std::cmp_equal(core2.activeComputeUnitCount, radeon.multiprocessors));
}

TEST_CASE("Vulkan SM builtins report the preset's multiprocessors", "[vulkan][multi-device]") {
  const auto geforce = preset("GeForce RTX 5080");
  const gemstone_test::Environment device(gemstone::environment::Device, "GeForce RTX 5080");
  const Instance context;
  const auto physical = enumerate(context.instance);

  VkPhysicalDeviceShaderSMBuiltinsPropertiesNV builtins{};
  builtins.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_SM_BUILTINS_PROPERTIES_NV;
  VkPhysicalDeviceProperties2 properties{};
  properties.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_PROPERTIES_2;
  properties.pNext = &builtins;
  vkGetPhysicalDeviceProperties2(physical[0], &properties);
  CHECK(std::cmp_equal(builtins.shaderSMCount, geforce.multiprocessors));
  const auto limits = gemstone::targetLimits(geforce.target);
  if (limits) CHECK(std::cmp_equal(builtins.shaderWarpsPerSM, limits->maxWarpsPerMultiprocessor));
}

TEST_CASE("Vulkan memory budget reports the selected preset", "[vulkan][multi-device]") {
  const gemstone_test::Environment device(gemstone::environment::Device, "Radeon RX 6800");
  const Instance context;
  const auto physical = enumerate(context.instance);

  VkPhysicalDeviceMemoryBudgetPropertiesEXT budget{};
  budget.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_MEMORY_BUDGET_PROPERTIES_EXT;
  VkPhysicalDeviceMemoryProperties2 memory{};
  memory.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_MEMORY_PROPERTIES_2;
  memory.pNext = &budget;
  vkGetPhysicalDeviceMemoryProperties2(physical[0], &memory);
  REQUIRE(memory.memoryProperties.memoryHeapCount == 1);
  CHECK(budget.heapBudget[0] == memory.memoryProperties.memoryHeaps[0].size);
  CHECK(budget.heapBudget[0] == (VkDeviceSize{16} << 30));
  CHECK(budget.heapUsage[0] == 0);
}

TEST_CASE("Vulkan lists vendor device properties only for the preset's vendor", "[vulkan][multi-device]") {
  const Instance context;
  const auto physical = enumerate(context.instance);
  {
    const gemstone_test::Environment device(gemstone::environment::Device, "Radeon RX 9070 XT");
    const auto extensions = deviceExtensions(physical[0]);
    CHECK(listed(extensions, VK_AMD_SHADER_CORE_PROPERTIES_EXTENSION_NAME));
    CHECK(listed(extensions, VK_AMD_SHADER_CORE_PROPERTIES_2_EXTENSION_NAME));
    CHECK_FALSE(listed(extensions, VK_NV_SHADER_SM_BUILTINS_EXTENSION_NAME));
  }
  {
    const gemstone_test::Environment device(gemstone::environment::Device, "GeForce RTX 5080");
    const auto extensions = deviceExtensions(physical[0]);
    CHECK(listed(extensions, VK_NV_SHADER_SM_BUILTINS_EXTENSION_NAME));
    CHECK_FALSE(listed(extensions, VK_AMD_SHADER_CORE_PROPERTIES_EXTENSION_NAME));
  }
  {
    const auto extensions = deviceExtensions(physical[0]);
    CHECK_FALSE(listed(extensions, VK_AMD_SHADER_CORE_PROPERTIES_EXTENSION_NAME));
    CHECK_FALSE(listed(extensions, VK_NV_SHADER_SM_BUILTINS_EXTENSION_NAME));
  }
}
