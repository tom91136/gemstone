#include "state.hpp"

#include <algorithm>
#include <condition_variable>
#include <cstdint>
#include <map>
#include <memory>
#include <mutex>
#include <vector>

#include "gemstone_execution_rpc.hpp"
#include <gemstone/devices.hpp>

namespace gemstone::vulkan {
std::mutex stateMutex;
std::mutex rpcExecutionMutex;
std::map<VkDescriptorSetLayout, DescriptorLayout> descriptorLayouts;
std::map<VkBuffer, BoundBuffer> buffers;
DeviceLedger deviceLedger;
std::map<VkDeviceMemory, std::unique_ptr<Memory>> memories;
DescriptorState descriptorSets;
std::map<VkDescriptorPool, DescriptorPoolState> descriptorPools;
std::map<VkShaderModule, std::vector<uint8_t>> modules;
std::map<VkPipeline, gx::PreparedShader> pipelines;
std::map<VkCommandBuffer, Command> commands;
std::map<VkCommandPool, CommandPoolState> commandPools;
std::map<VkFence, std::shared_ptr<FenceState>> fences;
std::map<VkDevice, std::shared_ptr<DeviceState>> devices;
std::map<VkQueue, std::shared_ptr<QueueState>> queues;
std::map<VkSemaphore, std::shared_ptr<SemaphoreState>> semaphores;
std::map<VkEvent, bool> events;
std::condition_variable stateChanged;
std::map<VkSampler, gx::GraphicsSampler> samplers;
std::map<VkInstance, bool> instanceProperties2;
std::map<VkInstance, std::vector<VkPhysicalDevice>> instancePhysicalDevices;
std::map<VkImage, Image> images;
std::map<VkFramebuffer, Framebuffer> framebuffers;
std::map<VkRenderPass, RenderPass> renderPasses;
std::map<VkPipeline, GraphicsPipeline> graphicsPipelines;
std::map<VkPipeline, ExecutionGraphPipeline> executionGraphs;
std::map<VkQueryPool, std::shared_ptr<QueryPool>> queryPools;
std::map<VkDescriptorUpdateTemplate, std::vector<VkDescriptorUpdateTemplateEntry>> descriptorTemplates;
std::map<VkImageView, ImageSlice> imageViews;
std::map<VkBufferView, BufferView> bufferViews;

std::vector<VkPhysicalDevice> physicalDevicesOf(VkInstance instance) {
  std::scoped_lock const lock(stateMutex);
  const auto found = instancePhysicalDevices.find(instance);
  return found == instancePhysicalDevices.end() ? std::vector<VkPhysicalDevice>{} : found->second;
}

uint32_t physicalDeviceOrdinal(VkPhysicalDevice physicalDevice) {
  std::scoped_lock const lock(stateMutex);
  for (const auto &[instance, physical] : instancePhysicalDevices) {
    const auto found = std::find(physical.begin(), physical.end(), physicalDevice);
    if (found != physical.end()) return static_cast<uint32_t>(found - physical.begin());
  }
  return 0;
}

uint32_t deviceOrdinal(VkDevice device) {
  std::scoped_lock const lock(stateMutex);
  const auto found = devices.find(device);
  return found == devices.end() ? 0 : found->second->physicalOrdinal;
}

namespace {
// Defined after the state above and constructed with the library, so it stops the workers after teardown registered
// later and before that state is destroyed.
struct SchedulerShutdown {
  SchedulerShutdown() = default;
  SchedulerShutdown(const SchedulerShutdown &) = delete;
  SchedulerShutdown &operator=(const SchedulerShutdown &) = delete;
  ~SchedulerShutdown() { shutdownQueues(); }
} schedulerShutdown;
} // namespace
} // namespace gemstone::vulkan
