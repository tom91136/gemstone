#pragma once

#include <array>
#include <condition_variable>
#include <cstring>
#include <map>
#include <memory>
#include <mutex>
#include <optional>
#include <span>
#include <string>
#include <type_traits>
#include <unordered_set>
#include <vector>

#include <gemstone/command_queue.hpp>
#include <gemstone/devices.hpp>
#include <gemstone/shared_handle.hpp>

#include "commands.hpp"
#include "handles.hpp"
#include "physical_device.hpp"

namespace gemstone::vulkan {
template <typename T, typename Next> auto *findChained(Next *next, VkStructureType type) {
  using Base = std::conditional_t<std::is_const_v<Next>, const VkBaseInStructure, VkBaseOutStructure>;
  using Result = std::conditional_t<std::is_const_v<Next>, const T, T>;
  for (auto *base = static_cast<Base *>(next); base; base = base->pNext)
    if (base->sType == type) return reinterpret_cast<Result *>(base);
  return static_cast<Result *>(nullptr);
}

struct BoundBuffer {
  VkDeviceMemory memory = VK_NULL_HANDLE;
  VkDeviceSize offset = 0;
  VkDeviceSize size = 0;
  bool sparse = false;
  std::vector<MemoryBinding> bindings;
};

struct Memory {
  struct Deleter {
    void operator()(uint8_t *data) const { ::operator delete(data, std::align_val_t{MemoryMapAlignment}); }
  };
  std::unique_ptr<uint8_t, Deleter> allocation;
  std::span<uint8_t> bytes;
  // the file behind `bytes` of exportable and imported memory
  platform::SharedMemory descriptor = platform::InvalidSharedMemory;
  DeviceLedger::Charge charge;

  static uint8_t *allocateBacking(size_t size) {
    host::Scope const deviceStorage(nullptr);
    return static_cast<uint8_t *>(::operator new(size, std::align_val_t{MemoryMapAlignment}));
  }
  explicit Memory(size_t size) : allocation(allocateBacking(size)), bytes(allocation.get(), size) {
    std::memset(bytes.data(), 0, bytes.size());
  }
  Memory(platform::SharedMemory descriptor, std::span<uint8_t> mapping) : bytes(mapping), descriptor(descriptor) {}
  Memory(const Memory &) = delete;
  Memory &operator=(const Memory &) = delete;
  ~Memory() {
    if (descriptor == platform::InvalidSharedMemory) return;
    shared::unmap(reinterpret_cast<uintptr_t>(bytes.data()), bytes.size());
    platform::closeSharedMemory(descriptor);
  }

  /** Maps the payload of a shareable handle and takes its descriptor, or returns null and leaves it. */
  static std::unique_ptr<Memory> map(platform::SharedMemory descriptor, size_t size) {
    const auto address = shared::map(descriptor, 0, size);
    if (address == 0) return nullptr;
    return std::make_unique<Memory>(descriptor, std::span(reinterpret_cast<uint8_t *>(address), size));
  }
};

struct Command {
  GraphicsCommandState graphics;
  VkPipeline pipeline = VK_NULL_HANDLE;
  VkPipeline executionGraph = VK_NULL_HANDLE;
  std::array<VkDescriptorSet, MaxBoundDescriptorSets> descriptors{};
  std::vector<recorded::Operation> operations;
  std::array<uint8_t, gx::GraphicsPushConstantBytes> pushConstants{};
  std::map<DescriptorSlot, uint32_t> dynamicOffsets;
  bool recording = false;
  bool allocationFailed = false;
};

struct DeviceState;
struct QueueState;
struct FenceState {
  bool signalled = false;
  std::weak_ptr<DeviceState> device;
};
struct SemaphoreState {
  VkSemaphoreType type = VK_SEMAPHORE_TYPE_BINARY;
  uint64_t value = 0;
  // the payload of an exportable or imported semaphore, which other holders change without notifying this process
  std::shared_ptr<shared::Counter> external, temporary;
  std::weak_ptr<DeviceState> device;

  [[nodiscard]] shared::Counter *counter() const { return temporary ? temporary.get() : external.get(); }
  [[nodiscard]] uint64_t current() const { return counter() ? counter()->load() : value; }
  void store(uint64_t next) {
    if (auto *const held = counter()) held->store(next);
    else value = next;
  }
  [[nodiscard]] bool reached(uint64_t target) const { return type == VK_SEMAPHORE_TYPE_TIMELINE ? current() >= target : current() != 0; }
  /** A binary wait takes the signal, and a temporary payload lasts for one wait. */
  void waited() {
    if (type != VK_SEMAPHORE_TYPE_BINARY) return;
    store(0);
    temporary.reset();
  }
};
struct SemaphorePoint {
  std::shared_ptr<SemaphoreState> semaphore;
  uint64_t value;
};
struct Submission {
  std::vector<recorded::Operation> operations;
  std::vector<SemaphorePoint> waits, signals;
  std::shared_ptr<FenceState> fence;
};
struct DeviceState {
  bool stopping = false, lost = false;
  bool hostQueryResetExtension = false;
  bool shaderEnqueueExtension = false;
  bool externalMemoryFdExtension = false;
  bool externalSemaphoreFdExtension = false;
  uint32_t physicalOrdinal = 0;
  [[nodiscard]] bool failed() const { return lost || stopping; }
  std::vector<std::shared_ptr<QueueState>> queues;
};
struct DescriptorPoolState {
  uint32_t maxSets = 0;
  std::unordered_set<VkDescriptorSet> sets;
};

struct CommandPoolState {
  std::unordered_set<VkCommandBuffer> buffers;
};

extern std::mutex stateMutex;
// Address registrations are temporary to one execution. Share the existing compute
// serialisation domain with graphics so overlapping native allocations cannot be
// registered twice by different queues. No execution waits while holding this lock
// may acquire stateMutex.
extern std::mutex rpcExecutionMutex;
struct DescriptorLayout : std::vector<VkDescriptorSetLayoutBinding> {
  std::map<std::pair<uint32_t, uint32_t>, gx::GraphicsSampler> immutableSamplers;
};
extern std::map<VkDescriptorSetLayout, DescriptorLayout> descriptorLayouts;
extern std::map<VkBuffer, BoundBuffer> buffers;
extern DeviceLedger deviceLedger;
extern std::map<VkDeviceMemory, std::unique_ptr<Memory>> memories;
extern DescriptorState descriptorSets;
extern std::map<VkDescriptorPool, DescriptorPoolState> descriptorPools;
extern std::map<VkShaderModule, std::vector<uint8_t>> modules;
extern std::map<VkPipeline, gx::PreparedShader> pipelines;
extern std::map<VkCommandBuffer, Command> commands;
extern std::map<VkCommandPool, CommandPoolState> commandPools;
extern std::map<VkFence, std::shared_ptr<FenceState>> fences;
extern std::map<VkDevice, std::shared_ptr<DeviceState>> devices;
extern std::map<VkQueue, std::shared_ptr<QueueState>> queues;
extern std::map<VkSemaphore, std::shared_ptr<SemaphoreState>> semaphores;
extern std::map<VkEvent, bool> events;
extern std::condition_variable stateChanged;
extern std::map<VkSampler, gx::GraphicsSampler> samplers;
extern std::map<VkInstance, bool> instanceProperties2;
extern std::map<VkInstance, std::vector<VkPhysicalDevice>> instancePhysicalDevices;
std::vector<VkPhysicalDevice> physicalDevicesOf(VkInstance instance);
uint32_t physicalDeviceOrdinal(VkPhysicalDevice physicalDevice);
uint32_t deviceOrdinal(VkDevice device);

extern std::map<VkImage, Image> images;

struct ImageSlice {
  VkImage image{};
  uint32_t baseLayer{}, level = 0, levels = 1;
  VkFormat format = VK_FORMAT_UNDEFINED;
  uint32_t layers = 1;
  VkImageAspectFlags aspects = 0;
  std::array<VkComponentSwizzle, 4> components{};
  bool depthSlices = false;
};

struct BufferView {
  VkBuffer buffer;
  VkFormat format;
  VkDeviceSize offset, range;
};
extern std::map<VkFramebuffer, Framebuffer> framebuffers;
extern std::map<VkRenderPass, RenderPass> renderPasses;
extern std::map<VkPipeline, GraphicsPipeline> graphicsPipelines;

struct ExecutionGraphNode {
  std::string name;
  uint32_t index = 0;
  std::string entry;
  gx::PreparedShader shader;
};
struct ExecutionGraphPipeline {
  std::vector<uint8_t> image;
  std::vector<ExecutionGraphNode> nodes;
};
extern std::map<VkPipeline, ExecutionGraphPipeline> executionGraphs;

struct QueryPool {
  struct Slot {
    uint64_t value = 0;
    bool available = false;
  };
  VkQueryType type{};
  std::vector<Slot> slots;
  std::weak_ptr<DeviceState> device;
};
extern std::map<VkQueryPool, std::shared_ptr<QueryPool>> queryPools;
extern std::map<VkDescriptorUpdateTemplate, std::vector<VkDescriptorUpdateTemplateEntry>> descriptorTemplates;
extern std::map<VkImageView, ImageSlice> imageViews;
extern std::map<VkBufferView, BufferView> bufferViews;

struct RenderScope {
  VkRenderPass pass = VK_NULL_HANDLE;
  VkFramebuffer framebuffer = VK_NULL_HANDLE;
  VkRect2D area{};
  uint32_t subpass = 0;
  std::vector<VkClearValue> clearValues;
  std::vector<std::array<uint32_t, 3>> loaded;
  // Attachments are bound to this execution of a render pass. Imageless
  // framebuffers may be reused with different views, including on other queues.
  std::vector<VkImageView> attachments;
};
struct ActiveOcclusion {
  QueryPool *pool;
  uint32_t query, count;
  uint64_t firstSample;
};
struct Execution {
  DeviceState *device;
  RenderScope renderScope;
  uint64_t occlusionSamples = 0;
  std::optional<ActiveOcclusion> activeOcclusion;
};
bool execute(Execution &execution, const recorded::Operation &operation);

struct QueueState {
  VkQueue handle = VK_NULL_HANDLE;
  std::weak_ptr<DeviceState> device;
  // Submissions to one queue run in order, so their jobs share this state.
  Execution execution{};
};

struct BufferRange {
  VkDeviceMemory memory;
  VkDeviceSize offset;
  std::span<uint8_t> bytes;
};
// Called under stateMutex. VK_WHOLE_SIZE selects the remainder of the buffer.
std::optional<BufferRange> bufferRange(VkBuffer handle, VkDeviceSize offset, VkDeviceSize size);

CommandQueue &commandQueue();
/** Stops every device and joins the queue workers; later submissions run on the submitting thread. */
void shutdownQueues();
VkResult createQueues(uint32_t count, VkDevice *handle);
void stopQueues(const std::shared_ptr<DeviceState> &device);
bool resetQueryPool(VkQueryPool pool, uint32_t first, uint32_t count);
bool deviceFailed(const std::weak_ptr<DeviceState> &reference);
} // namespace gemstone::vulkan
