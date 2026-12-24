#include <algorithm>
#include <chrono>
#include <cstdint>
#include <cstdio>
#include <exception>
#include <memory>
#include <mutex>
#include <utility>
#include <vector>

#include <aspartame/vector.hpp>

#include "gemstone/command_queue.hpp"
#include "gemstone_vulkan_adapter.hpp"
#include <gemstone/platform.hpp>
#include <gemstone/shared_handle.hpp>

#include "resources.hpp"
#include "state.hpp"

using namespace aspartame;

namespace gemstone::vulkan {
// All scheduling and synchronisation state uses stateMutex; jobs release it before running commands or calling RPC.
namespace {
constexpr uint64_t PayloadPollNanoseconds = 100'000;

template <class Ready>
bool waitPoints(std::unique_lock<std::mutex> &lock, const std::vector<SemaphorePoint> &points, uint64_t nanoseconds, const Ready &ready) {
  if (!(points ^ exists([](const auto &point) { return point.semaphore->counter() != nullptr; })))
    return waitWithin(stateChanged, lock, nanoseconds, ready);
  const auto deadline = deadlineAfter(nanoseconds);
  while (!waitWithin(stateChanged, lock, std::min(nanoseconds, PayloadPollNanoseconds), ready))
    if (std::chrono::steady_clock::now() >= deadline) return false;
  return true;
}

void run(QueueState &queue, DeviceState &device, std::vector<Submission> &submissions) {
  auto &execution = queue.execution;
  for (auto &submission : submissions) {
    {
      std::unique_lock lock(stateMutex);
      // Every blocking wait may start a covering worker, so only waits that may block enter one.
      if (!submission.waits.empty())
        commandQueue().blocking([&] {
          (void)waitPoints(lock, submission.waits, UINT64_MAX, [&] {
            return device.failed() || submission.waits ^ forall([](const auto &point) { return point.semaphore->reached(point.value); });
          });
        });
      if (device.failed()) return;
      // A binary wait consumes the signal exactly once.
      for (const auto &point : submission.waits)
        point.semaphore->waited();
    }
    bool okay = true;
    try {
      execution.renderScope = {};
      for (const auto &operation : submission.operations) {
        okay = execute(execution, operation);
        if (!okay) break;
      }
      execution.renderScope = {};
    } catch (const std::exception &error) {
      std::fprintf(stderr, "Gemstone Vulkan queue execution: %s\n", error.what());
      okay = false;
    }
    {
      std::scoped_lock const lock(stateMutex);
      if (!okay) device.lost = true;
      if (!device.failed()) {
        for (const auto &point : submission.signals) {
          if (point.semaphore->type == VK_SEMAPHORE_TYPE_TIMELINE && point.value <= point.semaphore->current()) {
            device.lost = true;
            break;
          }
          point.semaphore->store(point.semaphore->type == VK_SEMAPHORE_TYPE_TIMELINE ? point.value : 1);
        }
        if (submission.fence && !device.lost) submission.fence->signalled = true;
      }
    }
    stateChanged.notify_all();
  }
}

// Callers must not hold stateMutex.
void waitIdle(const std::vector<std::shared_ptr<QueueState>> &targets) {
  std::vector<CommandQueue::Ticket> pending;
  {
    host::Scope const scope(nullptr);
    for (const auto &queue : targets)
      pending.push_back(commandQueue().snapshot(queue->handle));
  }
  for (const auto &ticket : pending)
    commandQueue().wait(ticket);
}
VkResult waitIdleResult(const std::vector<std::shared_ptr<QueueState>> &targets, const std::shared_ptr<DeviceState> &device) {
  waitIdle(targets);
  std::scoped_lock const lock(stateMutex);
  return device->failed() ? VK_ERROR_DEVICE_LOST : VK_SUCCESS;
}
VkResult appendSemaphorePoints(std::vector<SemaphorePoint> &points, uint32_t count, const VkSemaphore *handles, const uint64_t *values) {
  for (uint32_t i = 0; i < count; ++i) {
    const auto semaphore = semaphores.find(handles[i]);
    if (semaphore == semaphores.end()) return VK_ERROR_INITIALIZATION_FAILED;
    uint64_t value = 0;
    if (semaphore->second->type == VK_SEMAPHORE_TYPE_TIMELINE) {
      if (!values) return VK_ERROR_INITIALIZATION_FAILED;
      value = values[i];
    }
    points.push_back({.semaphore = semaphore->second, .value = value});
  }
  return VK_SUCCESS;
}
void bindSparseRange(std::vector<MemoryBinding> &bindings, VkDeviceSize begin, VkDeviceSize size, VkDeviceMemory memory,
                     VkDeviceSize memoryOffset) {
  if (!size) return;
  const auto end = begin + size;
  if (bindings.empty()) {
    if (memory != VK_NULL_HANDLE) bindings.push_back({.offset = begin, .size = size, .memory = memory, .memoryOffset = memoryOffset});
    return;
  }
  if (begin >= bindings.back().offset + bindings.back().size) {
    if (memory == VK_NULL_HANDLE) return;
    auto &last = bindings.back();
    if (last.memory == memory && last.offset + last.size == begin && last.memoryOffset + last.size == memoryOffset) last.size += size;
    else bindings.push_back({.offset = begin, .size = size, .memory = memory, .memoryOffset = memoryOffset});
    return;
  }
  std::vector<MemoryBinding> result;
  for (const auto &existing : bindings) {
    const auto existingEnd = existing.offset + existing.size;
    if (existingEnd <= begin || existing.offset >= end) {
      result.push_back(existing);
      continue;
    }
    if (existing.offset < begin)
      result.push_back(
          {.offset = existing.offset, .size = begin - existing.offset, .memory = existing.memory, .memoryOffset = existing.memoryOffset});
    if (existingEnd > end)
      result.push_back({.offset = end,
                        .size = existingEnd - end,
                        .memory = existing.memory,
                        .memoryOffset = existing.memoryOffset + (end - existing.offset)});
  }
  if (memory != VK_NULL_HANDLE) result.push_back({.offset = begin, .size = size, .memory = memory, .memoryOffset = memoryOffset});
  std::sort(result.begin(), result.end(), [](const MemoryBinding &a, const MemoryBinding &b) { return a.offset < b.offset; });
  std::vector<MemoryBinding> merged;
  for (const auto &binding : result) {
    if (!merged.empty()) {
      auto &previous = merged.back();
      if (previous.memory == binding.memory && previous.offset + previous.size == binding.offset
          && previous.memoryOffset + previous.size == binding.memoryOffset) {
        previous.size += binding.size;
        continue;
      }
    }
    merged.push_back(binding);
  }
  bindings = std::move(merged);
}
} // namespace

// Teardown of layered runtimes may call the driver after the workers stop, so the queue is never destroyed.
CommandQueue &commandQueue() {
  host::Scope const scope(nullptr);
  static auto *const queue = new CommandQueue(VK_ERROR_DEVICE_LOST);
  return *queue;
}
void shutdownQueues() {
  // Abandoned devices must not leave jobs waiting for signals that never arrive.
  {
    std::scoped_lock const lock(stateMutex);
    for (const auto &[_, device] : devices)
      device->stopping = true;
  }
  stateChanged.notify_all();
  host::Scope const scope(nullptr);
  commandQueue().shutdown();
}
void stopQueues(const std::shared_ptr<DeviceState> &device) {
  {
    std::scoped_lock const lock(stateMutex);
    device->stopping = true;
  }
  stateChanged.notify_all();
  waitIdle(device->queues);
  host::Scope const scope(nullptr);
  for (const auto &queue : device->queues)
    commandQueue().forget(queue->handle);
  {
    std::scoped_lock const lock(stateMutex);
    if (!devices.empty()) return;
  }
  commandQueue().park();
}
VkResult createQueues(uint32_t count, VkDevice *handle) {
  auto device = std::make_shared<DeviceState>();
  VkDevice created = VK_NULL_HANDLE;
  try {
    for (uint32_t i = 0; i < count; ++i) {
      const auto queue = std::make_shared<QueueState>();
      device->queues.push_back(queue);
      queue->handle = makeHandle<VkQueue>();
      queue->device = device;
      queue->execution.device = device.get();
      host::Scope const scope(nullptr);
      commandQueue().configure(queue->handle, true);
    }
    created = makeHandle<VkDevice>();
    std::scoped_lock const lock(stateMutex);
    devices.emplace(created, device);
    for (const auto &queue : device->queues)
      queues.emplace(queue->handle, queue);
    *handle = created;
    return VK_SUCCESS;
  } catch (const std::exception &) {
    stopQueues(device);
    std::scoped_lock const lock(stateMutex);
    devices.erase(created);
    for (const auto &queue : device->queues) {
      queues.erase(queue->handle);
      deleteHandle(queue->handle);
    }
    deleteHandle(created);
    return VK_ERROR_OUT_OF_HOST_MEMORY;
  }
}
bool deviceFailed(const std::weak_ptr<DeviceState> &reference) {
  const auto device = reference.lock();
  return device && device->failed();
}
VkResult implVkCreateSemaphore(VkDevice device, const VkSemaphoreCreateInfo *info, const VkAllocationCallbacks *, VkSemaphore *semaphore) {
  if (!info || !semaphore) return VK_ERROR_INITIALIZATION_FAILED;
  auto state = std::make_shared<SemaphoreState>();
  if (const auto *type = findChained<VkSemaphoreTypeCreateInfo>(info->pNext, VK_STRUCTURE_TYPE_SEMAPHORE_TYPE_CREATE_INFO)) {
    if (type->semaphoreType != VK_SEMAPHORE_TYPE_BINARY && type->semaphoreType != VK_SEMAPHORE_TYPE_TIMELINE)
      return VK_ERROR_FEATURE_NOT_PRESENT;
    state->type = type->semaphoreType;
    state->value = state->type == VK_SEMAPHORE_TYPE_TIMELINE ? type->initialValue : 0;
  }
  if (const auto *exported = findChained<VkExportSemaphoreCreateInfo>(info->pNext, VK_STRUCTURE_TYPE_EXPORT_SEMAPHORE_CREATE_INFO);
      exported && exported->handleTypes) {
    if (exported->handleTypes != VK_EXTERNAL_SEMAPHORE_HANDLE_TYPE_OPAQUE_FD_BIT || !platform::shareableSharedMemory())
      return VK_ERROR_FEATURE_NOT_PRESENT;
    state->external = shared::Counter::create("gemstone-vulkan-semaphore", static_cast<int32_t>(deviceOrdinal(device)),
                                              state->type == VK_SEMAPHORE_TYPE_TIMELINE, state->value);
    if (!state->external) return VK_ERROR_OUT_OF_HOST_MEMORY;
  }
  std::scoped_lock const lock(stateMutex);
  if (devices.contains(device)) state->device = devices.at(device);
  *semaphore = makeHandle<VkSemaphore>();
  semaphores.emplace(*semaphore, std::move(state));
  return VK_SUCCESS;
}
void implVkDestroySemaphore(VkDevice, VkSemaphore semaphore, const VkAllocationCallbacks *) {
  std::scoped_lock const lock(stateMutex);
  semaphores.erase(semaphore);
  deleteHandle(semaphore);
}
VkResult implVkCreateFence(VkDevice device, const VkFenceCreateInfo *info, const VkAllocationCallbacks *, VkFence *fence) {
  if (!info || !fence) return VK_ERROR_INITIALIZATION_FAILED;
  auto state = std::make_shared<FenceState>();
  state->signalled = (info->flags & VK_FENCE_CREATE_SIGNALED_BIT) != 0;
  std::scoped_lock const lock(stateMutex);
  if (devices.contains(device)) state->device = devices.at(device);
  *fence = makeHandle<VkFence>();
  fences.emplace(*fence, std::move(state));
  return VK_SUCCESS;
}
void implVkDestroyFence(VkDevice, VkFence fence, const VkAllocationCallbacks *) {
  std::scoped_lock const lock(stateMutex);
  fences.erase(fence);
  deleteHandle(fence);
}
VkResult implVkGetFenceStatus(VkDevice, VkFence fence) {
  std::scoped_lock const lock(stateMutex);
  const auto found = fences.find(fence);
  if (found == fences.end() || deviceFailed(found->second->device)) return VK_ERROR_DEVICE_LOST;
  return found->second->signalled ? VK_SUCCESS : VK_NOT_READY;
}
VkResult implVkResetFences(VkDevice, uint32_t count, const VkFence *values) {
  std::scoped_lock const lock(stateMutex);
  for (uint32_t i = 0; i < count; ++i) {
    const auto found = fences.find(values[i]);
    if (found == fences.end()) return VK_ERROR_INITIALIZATION_FAILED;
    found->second->signalled = false;
  }
  return VK_SUCCESS;
}
VkResult implVkWaitForFences(VkDevice, uint32_t count, const VkFence *values, VkBool32 all, uint64_t timeout) {
  std::unique_lock lock(stateMutex);
  std::vector<std::shared_ptr<FenceState>> waiting;
  for (uint32_t i = 0; i < count; ++i) {
    const auto found = fences.find(values[i]);
    if (found == fences.end()) return VK_ERROR_INITIALIZATION_FAILED;
    waiting.push_back(found->second);
  }
  const auto failed = [&] { return waiting ^ exists([](const auto &fence) { return deviceFailed(fence->device); }); };
  const auto ready = [&] {
    return failed()
           || (all ? waiting ^ forall([](const auto &fence) { return fence->signalled; })
                   : waiting ^ exists([](const auto &fence) { return fence->signalled; }));
  };
  const auto waited = waitWithin(stateChanged, lock, timeout, ready);
  if (!waited) return VK_TIMEOUT;
  return failed() ? VK_ERROR_DEVICE_LOST : VK_SUCCESS;
}
VkResult implVkQueueSubmit(VkQueue handle, uint32_t count, const VkSubmitInfo *infos, VkFence fence) {
  std::scoped_lock const lock(stateMutex);
  const auto found = queues.find(handle);
  if (found == queues.end() || (count && !infos)) return VK_ERROR_INITIALIZATION_FAILED;
  const auto queue = found->second;
  const auto device = queue->device.lock();
  if (!device || device->failed()) return VK_ERROR_DEVICE_LOST;
  std::vector<Submission> submissions(std::max(1U, count));
  for (uint32_t i = 0; i < count; ++i) {
    auto &submission = submissions[i];
    const auto *timeline = findChained<VkTimelineSemaphoreSubmitInfo>(infos[i].pNext, VK_STRUCTURE_TYPE_TIMELINE_SEMAPHORE_SUBMIT_INFO);
    if (const auto status = appendSemaphorePoints(
            submission.waits, infos[i].waitSemaphoreCount, infos[i].pWaitSemaphores,
            timeline && timeline->waitSemaphoreValueCount == infos[i].waitSemaphoreCount ? timeline->pWaitSemaphoreValues : nullptr);
        status != VK_SUCCESS)
      return status;
    if (const auto status = appendSemaphorePoints(
            submission.signals, infos[i].signalSemaphoreCount, infos[i].pSignalSemaphores,
            timeline && timeline->signalSemaphoreValueCount == infos[i].signalSemaphoreCount ? timeline->pSignalSemaphoreValues : nullptr);
        status != VK_SUCCESS)
      return status;
    for (uint32_t j = 0; j < infos[i].commandBufferCount; ++j) {
      const auto command = commands.find(infos[i].pCommandBuffers[j]);
      if (command == commands.end() || command->second.recording) return VK_ERROR_INITIALIZATION_FAILED;
      submission.operations.insert(submission.operations.end(), command->second.operations.begin(), command->second.operations.end());
    }
  }
  if (fence) {
    const auto state = fences.find(fence);
    if (state == fences.end()) return VK_ERROR_INITIALIZATION_FAILED;
    state->second->device = device;
    submissions.back().fence = state->second;
  }
  host::Scope const scope(nullptr);
  commandQueue().submit(handle, [queue, device, submissions = std::move(submissions)] mutable {
    try {
      run(*queue, *device, submissions);
    } catch (...) {
      // Fence and semaphore waits only observe the device, not the ticket status.
      {
        std::scoped_lock const lock(stateMutex);
        device->lost = true;
      }
      stateChanged.notify_all();
      return VK_ERROR_DEVICE_LOST;
    }
    return VK_SUCCESS;
  });
  return VK_SUCCESS;
}
VkResult implVkQueueBindSparse(VkQueue handle, uint32_t count, const VkBindSparseInfo *infos, VkFence fence) {
  std::scoped_lock const lock(stateMutex);
  const auto found = queues.find(handle);
  if (found == queues.end() || (count && !infos)) return VK_ERROR_INITIALIZATION_FAILED;
  const auto queue = found->second;
  const auto device = queue->device.lock();
  if (!device || device->failed()) return VK_ERROR_DEVICE_LOST;
  std::shared_ptr<FenceState> submittedFence;
  if (fence != VK_NULL_HANDLE) {
    const auto target = fences.find(fence);
    if (target == fences.end() || target->second->signalled) return VK_ERROR_INITIALIZATION_FAILED;
    submittedFence = target->second;
  }
  Submission submission;
  for (uint32_t index = 0; index < count; ++index) {
    const auto &info = infos[index];
    const auto *timeline = findChained<VkTimelineSemaphoreSubmitInfo>(info.pNext, VK_STRUCTURE_TYPE_TIMELINE_SEMAPHORE_SUBMIT_INFO);
    if (const auto status = appendSemaphorePoints(
            submission.waits, info.waitSemaphoreCount, info.pWaitSemaphores,
            timeline && timeline->waitSemaphoreValueCount == info.waitSemaphoreCount ? timeline->pWaitSemaphoreValues : nullptr);
        status != VK_SUCCESS)
      return status;
    for (uint32_t bind = 0; bind < info.bufferBindCount; ++bind) {
      const auto &binds = info.pBufferBinds[bind];
      const auto buffer = buffers.find(binds.buffer);
      if (buffer == buffers.end() || (binds.bindCount && !binds.pBinds)) return VK_ERROR_INITIALIZATION_FAILED;
      for (uint32_t b = 0; b < binds.bindCount; ++b) {
        const auto &binding = binds.pBinds[b];
        if (binding.resourceOffset > buffer->second.size || binding.size > buffer->second.size - binding.resourceOffset)
          return VK_ERROR_OUT_OF_DEVICE_MEMORY;
        if (binding.memory != VK_NULL_HANDLE) {
          const auto memory = memories.find(binding.memory);
          if (memory == memories.end() || binding.memoryOffset > memory->second->bytes.size()
              || binding.size > memory->second->bytes.size() - binding.memoryOffset)
            return VK_ERROR_OUT_OF_DEVICE_MEMORY;
          if (buffer->second.sparse && buffer->second.memory == VK_NULL_HANDLE)
            buffer->second.memory = createSparseShadow(buffer->second.size);
        }
        bindSparseRange(buffer->second.bindings, binding.resourceOffset, binding.size, binding.memory, binding.memoryOffset);
      }
    }
    for (uint32_t opaque = 0; opaque < info.imageOpaqueBindCount; ++opaque) {
      const auto &binds = info.pImageOpaqueBinds[opaque];
      const auto image = images.find(binds.image);
      if (image == images.end() || (binds.bindCount && !binds.pBinds)) return VK_ERROR_INITIALIZATION_FAILED;
      for (uint32_t b = 0; b < binds.bindCount; ++b) {
        const auto &binding = binds.pBinds[b];
        if (binding.memory != VK_NULL_HANDLE) {
          const auto memory = memories.find(binding.memory);
          if (memory == memories.end() || binding.memoryOffset > memory->second->bytes.size()
              || binding.size > memory->second->bytes.size() - binding.memoryOffset)
            return VK_ERROR_OUT_OF_DEVICE_MEMORY;
        }
        if (binding.flags & VK_SPARSE_MEMORY_BIND_METADATA_BIT) continue;
        if (!image->second.sparse()) continue;
        const VkDeviceSize imageBytes = imageSize(image->second);
        const VkDeviceSize rawBegin = binding.resourceOffset;
        const VkDeviceSize rawEnd = binding.resourceOffset + binding.size;
        if (rawEnd <= SparseMetadataBytes) continue;
        const VkDeviceSize begin = rawBegin < SparseMetadataBytes ? 0 : std::min(rawBegin - SparseMetadataBytes, imageBytes);
        const VkDeviceSize end = std::min(rawEnd - SparseMetadataBytes, imageBytes);
        if (end <= begin) continue;
        const VkDeviceSize memoryOffset =
            binding.memory == VK_NULL_HANDLE ? 0 : binding.memoryOffset + (begin + SparseMetadataBytes - rawBegin);
        if (binding.memory != VK_NULL_HANDLE && image->second.memory == VK_NULL_HANDLE)
          image->second.memory = createSparseShadow(imageBytes);
        bindSparseRange(image->second.sparseBindings, begin, end - begin, binding.memory, memoryOffset);
      }
    }
    for (uint32_t imageBind = 0; imageBind < info.imageBindCount; ++imageBind) {
      const auto &binds = info.pImageBinds[imageBind];
      const auto image = images.find(binds.image);
      if (image == images.end() || (binds.bindCount && !binds.pBinds)) return VK_ERROR_INITIALIZATION_FAILED;
      if (!(image->second.flags & VK_IMAGE_CREATE_SPARSE_RESIDENCY_BIT)) return VK_ERROR_INITIALIZATION_FAILED;
      const auto layout = imageLayoutOf(image->second);
      const auto texelBytes = texelSize(image->second.format);
      for (uint32_t b = 0; b < binds.bindCount; ++b) {
        const auto &binding = binds.pBinds[b];
        const auto &subresource = binding.subresource;
        if (subresource.mipLevel >= layout.levels.size() || subresource.arrayLayer >= image->second.layers
            || !validAspects(image->second.format, subresource.aspectMask))
          return VK_ERROR_INITIALIZATION_FAILED;
        const auto &level = layout.levels.at(subresource.mipLevel);
        if (binding.extent.width == 0 || binding.extent.height == 0 || binding.extent.depth == 0
            || binding.offset.x + binding.extent.width > static_cast<uint32_t>(level.extent.width.value)
            || binding.offset.y + binding.extent.height > static_cast<uint32_t>(level.extent.height.value)
            || binding.offset.z + binding.extent.depth > static_cast<uint32_t>(level.extent.depth.value))
          return VK_ERROR_INITIALIZATION_FAILED;
        const uint64_t layerBase = level.offset.value + (subresource.arrayLayer * level.layerPitch.value);
        const uint64_t begin = layerBase + (binding.offset.z * level.slicePitch.value) + (binding.offset.y * level.rowPitch.value)
                               + (static_cast<uint64_t>(binding.offset.x) * texelBytes);
        const Memory *memory = nullptr;
        if (binding.memory != VK_NULL_HANDLE) {
          const auto found = memories.find(binding.memory);
          if (found == memories.end()) return VK_ERROR_INITIALIZATION_FAILED;
          memory = found->second.get();
        }
        if (memory && image->second.memory == VK_NULL_HANDLE) image->second.memory = createSparseShadow(imageSize(image->second));
        for (uint32_t z = 0; z < binding.extent.depth; ++z)
          for (uint32_t y = 0; y < binding.extent.height; ++y) {
            const uint64_t imageOffset = begin + (z * level.slicePitch.value) + (y * level.rowPitch.value);
            const uint64_t memoryOffset = binding.memoryOffset + (imageOffset - begin);
            const uint64_t size = static_cast<uint64_t>(binding.extent.width) * texelBytes;
            if (memory && (memoryOffset > memory->bytes.size() || size > memory->bytes.size() - memoryOffset))
              return VK_ERROR_OUT_OF_DEVICE_MEMORY;
            bindSparseRange(image->second.sparseBindings, imageOffset, size, binding.memory, memoryOffset);
          }
      }
    }
    if (const auto status = appendSemaphorePoints(
            submission.signals, info.signalSemaphoreCount, info.pSignalSemaphores,
            timeline && timeline->signalSemaphoreValueCount == info.signalSemaphoreCount ? timeline->pSignalSemaphoreValues : nullptr);
        status != VK_SUCCESS)
      return status;
  }
  if (submittedFence) {
    submittedFence->device = device;
    submission.fence = std::move(submittedFence);
  }
  host::Scope const scope(nullptr);
  commandQueue().submit(handle, [queue, device, submissions = std::vector{std::move(submission)}] mutable {
    run(*queue, *device, submissions);
    return 0;
  });
  return VK_SUCCESS;
}
VkResult implVkQueueWaitIdle(VkQueue handle) {
  std::shared_ptr<QueueState> queue;
  std::shared_ptr<DeviceState> device;
  {
    std::scoped_lock const lock(stateMutex);
    const auto found = queues.find(handle);
    if (found == queues.end()) return VK_ERROR_INITIALIZATION_FAILED;
    queue = found->second;
    device = queue->device.lock();
    if (!device) return VK_ERROR_DEVICE_LOST;
  }
  return waitIdleResult({queue}, device);
}
VkResult implVkDeviceWaitIdle(VkDevice handle) {
  std::shared_ptr<DeviceState> device;
  {
    std::scoped_lock const lock(stateMutex);
    const auto found = devices.find(handle);
    if (found == devices.end()) return VK_ERROR_INITIALIZATION_FAILED;
    device = found->second;
  }
  return waitIdleResult(device->queues, device);
}

VkResult implVkGetSemaphoreCounterValue(VkDevice, VkSemaphore semaphore, uint64_t *value) {
  if (!value) return VK_ERROR_INITIALIZATION_FAILED;
  std::scoped_lock const lock(stateMutex);
  const auto found = semaphores.find(semaphore);
  if (found == semaphores.end() || found->second->type != VK_SEMAPHORE_TYPE_TIMELINE) return VK_ERROR_INITIALIZATION_FAILED;
  if (deviceFailed(found->second->device)) return VK_ERROR_DEVICE_LOST;
  *value = found->second->current();
  return VK_SUCCESS;
}
VkResult implVkSignalSemaphore(VkDevice, const VkSemaphoreSignalInfo *info) {
  if (!info) return VK_ERROR_INITIALIZATION_FAILED;
  std::scoped_lock const lock(stateMutex);
  const auto found = semaphores.find(info->semaphore);
  if (found == semaphores.end() || found->second->type != VK_SEMAPHORE_TYPE_TIMELINE || info->value <= found->second->current())
    return VK_ERROR_INITIALIZATION_FAILED;
  if (deviceFailed(found->second->device)) return VK_ERROR_DEVICE_LOST;
  found->second->store(info->value);
  stateChanged.notify_all();
  return VK_SUCCESS;
}
VkResult implVkWaitSemaphores(VkDevice, const VkSemaphoreWaitInfo *info, uint64_t timeout) {
  if (!info) return VK_ERROR_INITIALIZATION_FAILED;
  std::unique_lock lock(stateMutex);
  std::vector<SemaphorePoint> waiting;
  for (uint32_t i = 0; i < info->semaphoreCount; ++i) {
    const auto found = semaphores.find(info->pSemaphores[i]);
    if (found == semaphores.end() || found->second->type != VK_SEMAPHORE_TYPE_TIMELINE) return VK_ERROR_INITIALIZATION_FAILED;
    waiting.push_back({.semaphore = found->second, .value = info->pValues[i]});
  }
  const auto failed = [&] { return waiting ^ exists([](const auto &point) { return deviceFailed(point.semaphore->device); }); };
  const auto signalled = [](const auto &point) { return point.semaphore->reached(point.value); };
  const auto ready = [&] {
    return failed() || ((info->flags & VK_SEMAPHORE_WAIT_ANY_BIT) ? waiting ^ exists(signalled) : waiting ^ forall(signalled));
  };
  if (!waitPoints(lock, waiting, timeout, ready)) return VK_TIMEOUT;
  return failed() ? VK_ERROR_DEVICE_LOST : VK_SUCCESS;
}

VkResult implVkGetSemaphoreFdKHR(VkDevice, const VkSemaphoreGetFdInfoKHR *info, int *descriptor) {
  if (!info || !descriptor || info->handleType != VK_EXTERNAL_SEMAPHORE_HANDLE_TYPE_OPAQUE_FD_BIT) return VK_ERROR_INITIALIZATION_FAILED;
  std::scoped_lock const lock(stateMutex);
  const auto found = semaphores.find(info->semaphore);
  if (found == semaphores.end() || !found->second->counter()) return VK_ERROR_INITIALIZATION_FAILED;
  const auto duplicate = platform::duplicateSharedMemory(found->second->counter()->descriptor());
  if (duplicate == platform::InvalidSharedMemory) return VK_ERROR_TOO_MANY_OBJECTS;
  *descriptor = static_cast<int>(duplicate);
  return VK_SUCCESS;
}

VkResult implVkImportSemaphoreFdKHR(VkDevice, const VkImportSemaphoreFdInfoKHR *info) {
  if (!info || info->handleType != VK_EXTERNAL_SEMAPHORE_HANDLE_TYPE_OPAQUE_FD_BIT) return VK_ERROR_INVALID_EXTERNAL_HANDLE;
  auto counter = shared::Counter::open(platform::duplicateSharedMemory(info->fd));
  if (!counter) return VK_ERROR_INVALID_EXTERNAL_HANDLE;
  std::scoped_lock const lock(stateMutex);
  const auto found = semaphores.find(info->semaphore);
  if (found == semaphores.end() || counter->timeline() != (found->second->type == VK_SEMAPHORE_TYPE_TIMELINE))
    return VK_ERROR_INVALID_EXTERNAL_HANDLE;
  if (info->flags & VK_SEMAPHORE_IMPORT_TEMPORARY_BIT) {
    found->second->temporary = std::move(counter);
  } else {
    found->second->external = std::move(counter);
    found->second->temporary.reset();
  }
  platform::closeSharedMemory(info->fd);
  stateChanged.notify_all();
  return VK_SUCCESS;
}
} // namespace gemstone::vulkan
