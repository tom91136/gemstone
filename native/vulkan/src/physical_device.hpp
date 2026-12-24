#pragma once

#include <limits>
#include <optional>
#include <vector>

#include <vulkan/vulkan.h>

namespace gemstone::execution {
struct VulkanDevice;
} // namespace gemstone::execution

namespace gemstone::vulkan {
constexpr VkDeviceSize MaxAllocationSize = static_cast<VkDeviceSize>(std::numeric_limits<int32_t>::max());
constexpr size_t MemoryMapAlignment = 64;
// Image resource address-space bounds are distinct from the RPC allocation limit.
constexpr VkDeviceSize MaxImageResourceSize = VkDeviceSize{1} << 31;

bool environmentAccepted();
std::optional<uint32_t> configuredApiVersion();
constexpr uint32_t AmdVendorId = 0x1002;
constexpr uint32_t NvidiaVendorId = 0x10de;
constexpr uint32_t IntelVendorId = 0x8086;
constexpr uint32_t MesaVendorId = 0x10005;
uint32_t deviceVendorId();
void fillProperties(VkPhysicalDeviceProperties *properties, uint32_t physicalOrdinal);
void fillFeatures(VkPhysicalDeviceFeatures *features);
VkDeviceSize deviceMemoryBytes();
void fillMemoryProperties(VkPhysicalDeviceMemoryProperties *properties);
void fillMemoryPropertyChain(void *next, uint64_t used);
void fillPropertyChain(void *next, uint32_t physicalOrdinal);
void fillFeatureChain(void *next);
bool featureChainSupported(const void *next);
std::vector<VkExtensionProperties> supportedDeviceExtensions();

execution::VulkanDevice deviceFacts();
} // namespace gemstone::vulkan
