#pragma once

#include <cstdint>
#include <vector>

#include <catch2/catch_test_macros.hpp>

#include <vulkan/vulkan.h>

namespace gemstone_test {

/** A Vulkan device that exports memory and semaphores as file descriptors. */
class VulkanProducer {
  VkInstance instance = VK_NULL_HANDLE;
  VkDevice device = VK_NULL_HANDLE;
  VkQueue queue = VK_NULL_HANDLE;
  std::vector<VkDeviceMemory> memories;
  std::vector<VkSemaphore> semaphores;
  std::vector<VkFence> fences;

  template <class Function> Function command(const char *name) const {
    const auto found = reinterpret_cast<Function>(vkGetDeviceProcAddr(device, name));
    REQUIRE((found != nullptr));
    return found;
  }

  VkFence submit(uint32_t waits, const VkSemaphore *wait, uint32_t signals, const VkSemaphore *signal) {
    VkFenceCreateInfo fenceInfo{};
    fenceInfo.sType = VK_STRUCTURE_TYPE_FENCE_CREATE_INFO;
    VkFence fence = VK_NULL_HANDLE;
    REQUIRE((vkCreateFence(device, &fenceInfo, nullptr, &fence) == VK_SUCCESS));
    fences.push_back(fence);
    const VkPipelineStageFlags stage = VK_PIPELINE_STAGE_ALL_COMMANDS_BIT;
    VkSubmitInfo info{};
    info.sType = VK_STRUCTURE_TYPE_SUBMIT_INFO;
    info.waitSemaphoreCount = waits;
    info.pWaitSemaphores = wait;
    info.pWaitDstStageMask = &stage;
    info.signalSemaphoreCount = signals;
    info.pSignalSemaphores = signal;
    REQUIRE((vkQueueSubmit(queue, 1, &info, fence) == VK_SUCCESS));
    return fence;
  }

public:
  static constexpr uint64_t Limit = 10'000'000'000;

  VulkanProducer() {
    VkApplicationInfo application{};
    application.sType = VK_STRUCTURE_TYPE_APPLICATION_INFO;
    application.apiVersion = VK_API_VERSION_1_2;
    VkInstanceCreateInfo instanceInfo{};
    instanceInfo.sType = VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO;
    instanceInfo.pApplicationInfo = &application;
    REQUIRE((vkCreateInstance(&instanceInfo, nullptr, &instance) == VK_SUCCESS));
    uint32_t count = 1;
    VkPhysicalDevice physical = VK_NULL_HANDLE;
    REQUIRE((vkEnumeratePhysicalDevices(instance, &count, &physical) >= VK_SUCCESS));
    const float priority = 1;
    VkDeviceQueueCreateInfo queueInfo{};
    queueInfo.sType = VK_STRUCTURE_TYPE_DEVICE_QUEUE_CREATE_INFO;
    queueInfo.queueCount = 1;
    queueInfo.pQueuePriorities = &priority;
    const char *extensions[]{VK_KHR_EXTERNAL_MEMORY_EXTENSION_NAME, VK_KHR_EXTERNAL_MEMORY_FD_EXTENSION_NAME,
                             VK_KHR_EXTERNAL_SEMAPHORE_EXTENSION_NAME, VK_KHR_EXTERNAL_SEMAPHORE_FD_EXTENSION_NAME};
    VkDeviceCreateInfo info{};
    info.sType = VK_STRUCTURE_TYPE_DEVICE_CREATE_INFO;
    info.queueCreateInfoCount = 1;
    info.pQueueCreateInfos = &queueInfo;
    info.enabledExtensionCount = 4;
    info.ppEnabledExtensionNames = extensions;
    REQUIRE((vkCreateDevice(physical, &info, nullptr, &device) == VK_SUCCESS));
    vkGetDeviceQueue(device, 0, 0, &queue);
  }
  VulkanProducer(const VulkanProducer &) = delete;
  VulkanProducer &operator=(const VulkanProducer &) = delete;
  ~VulkanProducer() {
    if (device) {
      (void)vkDeviceWaitIdle(device);
      for (auto *const fence : fences)
        vkDestroyFence(device, fence, nullptr);
      for (auto *const semaphore : semaphores)
        vkDestroySemaphore(device, semaphore, nullptr);
      for (auto *const memory : memories)
        vkFreeMemory(device, memory, nullptr);
      vkDestroyDevice(device, nullptr);
    }
    if (instance) vkDestroyInstance(instance, nullptr);
  }

  VkDeviceMemory allocate(VkDeviceSize size) {
    VkExportMemoryAllocateInfo exported{};
    exported.sType = VK_STRUCTURE_TYPE_EXPORT_MEMORY_ALLOCATE_INFO;
    exported.handleTypes = VK_EXTERNAL_MEMORY_HANDLE_TYPE_OPAQUE_FD_BIT;
    VkMemoryAllocateInfo info{};
    info.sType = VK_STRUCTURE_TYPE_MEMORY_ALLOCATE_INFO;
    info.pNext = &exported;
    info.allocationSize = size;
    VkDeviceMemory memory = VK_NULL_HANDLE;
    REQUIRE((vkAllocateMemory(device, &info, nullptr, &memory) == VK_SUCCESS));
    memories.push_back(memory);
    return memory;
  }

  uint32_t *words(VkDeviceMemory memory) {
    void *mapped = nullptr;
    REQUIRE((vkMapMemory(device, memory, 0, VK_WHOLE_SIZE, 0, &mapped) == VK_SUCCESS));
    return static_cast<uint32_t *>(mapped);
  }

  int descriptor(VkDeviceMemory memory) const {
    VkMemoryGetFdInfoKHR info{};
    info.sType = VK_STRUCTURE_TYPE_MEMORY_GET_FD_INFO_KHR;
    info.memory = memory;
    info.handleType = VK_EXTERNAL_MEMORY_HANDLE_TYPE_OPAQUE_FD_BIT;
    int result = -1;
    REQUIRE((command<PFN_vkGetMemoryFdKHR>("vkGetMemoryFdKHR")(device, &info, &result) == VK_SUCCESS));
    REQUIRE((result >= 0));
    return result;
  }

  VkSemaphore semaphore(VkSemaphoreType type) {
    VkExportSemaphoreCreateInfo exported{};
    exported.sType = VK_STRUCTURE_TYPE_EXPORT_SEMAPHORE_CREATE_INFO;
    exported.handleTypes = VK_EXTERNAL_SEMAPHORE_HANDLE_TYPE_OPAQUE_FD_BIT;
    VkSemaphoreTypeCreateInfo typed{};
    typed.sType = VK_STRUCTURE_TYPE_SEMAPHORE_TYPE_CREATE_INFO;
    typed.pNext = &exported;
    typed.semaphoreType = type;
    VkSemaphoreCreateInfo info{};
    info.sType = VK_STRUCTURE_TYPE_SEMAPHORE_CREATE_INFO;
    info.pNext = &typed;
    VkSemaphore result = VK_NULL_HANDLE;
    REQUIRE((vkCreateSemaphore(device, &info, nullptr, &result) == VK_SUCCESS));
    semaphores.push_back(result);
    return result;
  }

  int descriptor(VkSemaphore semaphore) const {
    VkSemaphoreGetFdInfoKHR info{};
    info.sType = VK_STRUCTURE_TYPE_SEMAPHORE_GET_FD_INFO_KHR;
    info.semaphore = semaphore;
    info.handleType = VK_EXTERNAL_SEMAPHORE_HANDLE_TYPE_OPAQUE_FD_BIT;
    int result = -1;
    REQUIRE((command<PFN_vkGetSemaphoreFdKHR>("vkGetSemaphoreFdKHR")(device, &info, &result) == VK_SUCCESS));
    REQUIRE((result >= 0));
    return result;
  }

  void signal(VkSemaphore binary) { (void)submit(0, nullptr, 1, &binary); }
  VkFence wait(VkSemaphore binary) { return submit(1, &binary, 0, nullptr); }
  VkResult completed(VkFence fence, uint64_t nanoseconds) const { return vkWaitForFences(device, 1, &fence, VK_TRUE, nanoseconds); }

  void signal(VkSemaphore timeline, uint64_t value) {
    VkSemaphoreSignalInfo info{};
    info.sType = VK_STRUCTURE_TYPE_SEMAPHORE_SIGNAL_INFO;
    info.semaphore = timeline;
    info.value = value;
    REQUIRE((vkSignalSemaphore(device, &info) == VK_SUCCESS));
  }

  VkResult wait(VkSemaphore timeline, uint64_t value, uint64_t nanoseconds) const {
    VkSemaphoreWaitInfo info{};
    info.sType = VK_STRUCTURE_TYPE_SEMAPHORE_WAIT_INFO;
    info.semaphoreCount = 1;
    info.pSemaphores = &timeline;
    info.pValues = &value;
    return vkWaitSemaphores(device, &info, nanoseconds);
  }

  uint64_t counter(VkSemaphore timeline) const {
    uint64_t value = 0;
    REQUIRE((vkGetSemaphoreCounterValue(device, timeline, &value) == VK_SUCCESS));
    return value;
  }
};

} // namespace gemstone_test
