#include <algorithm>
#include <array>
#include <atomic>
#include <cstdint>
#include <cstdio>
#include <cstring>
#include <memory>
#include <mutex>
#include <new>
#include <utility>
#include <vector>

#include "gemstone/environment.hpp"
#include "gemstone_execution_rpc.hpp"
#include "gemstone_vulkan_adapter.hpp"
#include <gemstone/devices.hpp>
#include <gemstone/platform.hpp>
#include <gemstone/shared_handle.hpp>
#include <gemstone/trace.hpp>

#include "environment_keys.hpp"
#include "resources.hpp"

namespace gemstone::vulkan {
namespace {
VkResult importMemory(const VkImportMemoryFdInfoKHR &imported, size_t size, std::unique_ptr<Memory> &object) {
  if (imported.handleType != VK_EXTERNAL_MEMORY_HANDLE_TYPE_OPAQUE_FD_BIT) return VK_ERROR_INVALID_EXTERNAL_HANDLE;
  const auto header = shared::inspect(imported.fd);
  if (!header || header->kind != shared::Kind::Memory || header->size != size) return VK_ERROR_INVALID_EXTERNAL_HANDLE;
  object = Memory::map(imported.fd, size);
  return object ? VK_SUCCESS : VK_ERROR_OUT_OF_HOST_MEMORY;
}

VkResult exportableMemory(VkDevice device, VkExternalMemoryHandleTypeFlags types, size_t size, std::unique_ptr<Memory> &object) {
  if (types != VK_EXTERNAL_MEMORY_HANDLE_TYPE_OPAQUE_FD_BIT || !platform::shareableSharedMemory()) return VK_ERROR_INVALID_EXTERNAL_HANDLE;
  const auto descriptor = shared::create("gemstone-vulkan-memory", shared::Kind::Memory, static_cast<int32_t>(deviceOrdinal(device)), size);
  object = Memory::map(descriptor, size);
  if (object) return VK_SUCCESS;
  platform::closeSharedMemory(descriptor);
  return VK_ERROR_OUT_OF_DEVICE_MEMORY;
}
} // namespace

VkResult implVkAllocateMemory(VkDevice device, const VkMemoryAllocateInfo *info, const VkAllocationCallbacks *, VkDeviceMemory *memory) {
  if (!info || !memory || info->memoryTypeIndex != 0 || info->allocationSize > MaxAllocationSize) return VK_ERROR_OUT_OF_DEVICE_MEMORY;
  const auto size = static_cast<size_t>(std::max<VkDeviceSize>(1, info->allocationSize));
  const auto *imported = findChained<VkImportMemoryFdInfoKHR>(info->pNext, VK_STRUCTURE_TYPE_IMPORT_MEMORY_FD_INFO_KHR);
  const auto *exported = findChained<VkExportMemoryAllocateInfo>(info->pNext, VK_STRUCTURE_TYPE_EXPORT_MEMORY_ALLOCATE_INFO);
  DeviceLedger::Charge charge;
  if (!imported || imported->handleType == 0) {
    auto held = deviceLedger.tryHold(deviceOrdinal(device), info->allocationSize, deviceMemoryBytes());
    if (!held) return VK_ERROR_OUT_OF_DEVICE_MEMORY;
    charge = std::move(*held);
  }
  std::unique_ptr<Memory> object;
  try {
    VkResult result = VK_SUCCESS;
    if (imported && imported->handleType != 0) result = importMemory(*imported, size, object);
    else if (exported && exported->handleTypes) result = exportableMemory(device, exported->handleTypes, size, object);
    else object = std::make_unique<Memory>(size);
    if (result != VK_SUCCESS) return result;
  } catch (const std::bad_alloc &) {
    return VK_ERROR_OUT_OF_HOST_MEMORY;
  }
  object->charge = std::move(charge);
  *memory = makeHandle<VkDeviceMemory>();
  std::scoped_lock const lock(stateMutex);
  memories[*memory] = std::move(object);
  return VK_SUCCESS;
}

void implVkFreeMemory(VkDevice, VkDeviceMemory memory, const VkAllocationCallbacks *) {
  {
    std::scoped_lock const lock(stateMutex);
    memories.erase(memory);
  }
  deleteHandle(memory);
}

VkResult implVkGetMemoryFdKHR(VkDevice, const VkMemoryGetFdInfoKHR *info, int *descriptor) {
  if (!info || !descriptor || info->handleType != VK_EXTERNAL_MEMORY_HANDLE_TYPE_OPAQUE_FD_BIT) return VK_ERROR_INITIALIZATION_FAILED;
  std::scoped_lock const lock(stateMutex);
  const auto found = memories.find(info->memory);
  if (found == memories.end() || found->second->descriptor == platform::InvalidSharedMemory) return VK_ERROR_INITIALIZATION_FAILED;
  const auto duplicate = platform::duplicateSharedMemory(found->second->descriptor);
  if (duplicate == platform::InvalidSharedMemory) return VK_ERROR_TOO_MANY_OBJECTS;
  *descriptor = static_cast<int>(duplicate);
  return VK_SUCCESS;
}

VkResult implVkGetMemoryFdPropertiesKHR(VkDevice, VkExternalMemoryHandleTypeFlagBits, int, VkMemoryFdPropertiesKHR *) {
  // the specification excludes opaque descriptors from this query, and there is no other kind
  return VK_ERROR_INVALID_EXTERNAL_HANDLE;
}

void implVkGetDeviceMemoryCommitment(VkDevice, VkDeviceMemory memory, VkDeviceSize *committed) {
  if (!committed) return;
  std::scoped_lock const lock(stateMutex);
  const auto found = memories.find(memory);
  *committed = found == memories.end() ? 0 : found->second->bytes.size();
}

VkResult implVkMapMemory(VkDevice, VkDeviceMemory memory, VkDeviceSize offset, VkDeviceSize size, VkMemoryMapFlags, void **data) {
  if (!data) return VK_ERROR_MEMORY_MAP_FAILED;
  std::scoped_lock const lock(stateMutex);
  const auto it = memories.find(memory);
  if (it == memories.end() || offset > it->second->bytes.size()) return VK_ERROR_MEMORY_MAP_FAILED;
  const VkDeviceSize length = size == VK_WHOLE_SIZE ? it->second->bytes.size() - offset : size;
  if (length > it->second->bytes.size() - offset) return VK_ERROR_MEMORY_MAP_FAILED;
  *data = it->second->bytes.data() + offset;
  return VK_SUCCESS;
}

void implVkUnmapMemory(VkDevice, VkDeviceMemory) {}

VkResult implVkFlushMappedMemoryRanges(VkDevice, uint32_t, const VkMappedMemoryRange *) { return VK_SUCCESS; }
VkResult implVkInvalidateMappedMemoryRanges(VkDevice, uint32_t, const VkMappedMemoryRange *) { return VK_SUCCESS; }

VkResult implVkCreateBuffer(VkDevice, const VkBufferCreateInfo *info, const VkAllocationCallbacks *, VkBuffer *buffer) {
  if (!info || !buffer || info->size == 0) return VK_ERROR_INITIALIZATION_FAILED;
  *buffer = makeHandle<VkBuffer>();
  std::scoped_lock const lock(stateMutex);
  buffers.emplace(*buffer, BoundBuffer{.memory = VK_NULL_HANDLE,
                                       .offset = 0,
                                       .size = info->size,
                                       .sparse = (info->flags & VK_BUFFER_CREATE_SPARSE_BINDING_BIT) != 0,
                                       .bindings = {}});
  return VK_SUCCESS;
}

VkResult implVkCreateBufferView(VkDevice, const VkBufferViewCreateInfo *info, const VkAllocationCallbacks *, VkBufferView *view) {
  if (!info || !view) return VK_ERROR_INITIALIZATION_FAILED;
  const auto size = texelSize(info->format);
  if (!size || (!storageColourFormat(info->format) && info->format != VK_FORMAT_B8G8R8A8_UNORM)) return VK_ERROR_FORMAT_NOT_SUPPORTED;
  std::scoped_lock const lock(stateMutex);
  const auto buffer = buffers.find(info->buffer);
  if (buffer == buffers.end() || info->offset >= buffer->second.size) return VK_ERROR_INITIALIZATION_FAILED;
  const auto remaining = buffer->second.size - info->offset;
  const auto range = info->range == VK_WHOLE_SIZE ? remaining / size * size : info->range;
  if (!range || range > remaining || range % size || range / size > UINT32_MAX) return VK_ERROR_INITIALIZATION_FAILED;
  *view = makeHandle<VkBufferView>();
  bufferViews.emplace(*view, BufferView{.buffer = info->buffer, .format = info->format, .offset = info->offset, .range = range});
  return VK_SUCCESS;
}
void implVkDestroyBufferView(VkDevice, VkBufferView view, const VkAllocationCallbacks *) {
  std::scoped_lock const lock(stateMutex);
  bufferViews.erase(view);
  deleteHandle(view);
}
void implVkDestroyBuffer(VkDevice, VkBuffer buffer, const VkAllocationCallbacks *) {
  VkDeviceMemory shadow = VK_NULL_HANDLE;
  {
    std::scoped_lock const lock(stateMutex);
    const auto found = buffers.find(buffer);
    if (found != buffers.end()) {
      if (found->second.sparse) shadow = found->second.memory;
      buffers.erase(found);
    }
    if (shadow != VK_NULL_HANDLE) memories.erase(shadow);
  }
  if (shadow != VK_NULL_HANDLE) deleteHandle(shadow);
  deleteHandle(buffer);
}

void implVkGetBufferMemoryRequirements(VkDevice, VkBuffer buffer, VkMemoryRequirements *requirements) {
  if (!requirements) return;
  std::scoped_lock const lock(stateMutex);
  const auto it = buffers.find(buffer);
  *requirements = {};
  if (it != buffers.end()) requirements->size = it->second.size;
  requirements->alignment = 64;
  requirements->memoryTypeBits = 1;
}

void implVkGetBufferMemoryRequirements2(VkDevice device, const VkBufferMemoryRequirementsInfo2 *info, VkMemoryRequirements2 *requirements) {
  if (info && requirements) {
    vkGetBufferMemoryRequirements(device, info->buffer, &requirements->memoryRequirements);
    if (auto *dedicated = findChained<VkMemoryDedicatedRequirements>(requirements->pNext, VK_STRUCTURE_TYPE_MEMORY_DEDICATED_REQUIREMENTS))
      dedicated->prefersDedicatedAllocation = dedicated->requiresDedicatedAllocation = VK_FALSE;
  }
}

VkResult implVkBindBufferMemory(VkDevice, VkBuffer buffer, VkDeviceMemory memory, VkDeviceSize offset) {
  std::scoped_lock const lock(stateMutex);
  const auto size = buffers.find(buffer);
  const auto allocation = memories.find(memory);
  if (size == buffers.end() || allocation == memories.end() || offset > allocation->second->bytes.size()
      || size->second.size > allocation->second->bytes.size() - offset)
    return VK_ERROR_OUT_OF_DEVICE_MEMORY;
  if (size->second.sparse) return VK_ERROR_INITIALIZATION_FAILED;
  buffers[buffer] = {.memory = memory, .offset = offset, .size = size->second.size, .sparse = false, .bindings = {}};
  return VK_SUCCESS;
}

VkResult implVkBindBufferMemory2(VkDevice device, uint32_t count, const VkBindBufferMemoryInfo *infos) {
  if (count && !infos) return VK_ERROR_INITIALIZATION_FAILED;
  for (uint32_t i = 0; i < count; ++i) {
    const auto result = vkBindBufferMemory(device, infos[i].buffer, infos[i].memory, infos[i].memoryOffset);
    if (result != VK_SUCCESS) return result;
  }
  return VK_SUCCESS;
}

VkResult implVkCreateDescriptorSetLayout(VkDevice, const VkDescriptorSetLayoutCreateInfo *info, const VkAllocationCallbacks *,
                                         VkDescriptorSetLayout *layout) {
  if (!info || !layout || (info->bindingCount && !info->pBindings)) return VK_ERROR_INITIALIZATION_FAILED;
  DescriptorLayout bindings;
  if (info->bindingCount) bindings.assign(info->pBindings, info->pBindings + info->bindingCount);
  std::scoped_lock const lock(stateMutex);
  for (auto &binding : bindings) {
    if (binding.pImmutableSamplers)
      for (uint32_t i = 0; i < binding.descriptorCount; ++i) {
        const auto sampler = samplers.find(binding.pImmutableSamplers[i]);
        if (sampler == samplers.end()) return VK_ERROR_INITIALIZATION_FAILED;
        bindings.immutableSamplers[{binding.binding, i}] = sampler->second;
      }
    binding.pImmutableSamplers = nullptr;
  }
  *layout = makeHandle<VkDescriptorSetLayout>();
  descriptorLayouts.emplace(*layout, std::move(bindings));
  return VK_SUCCESS;
}
void implVkDestroyDescriptorSetLayout(VkDevice, VkDescriptorSetLayout layout, const VkAllocationCallbacks *) {
  std::scoped_lock const lock(stateMutex);
  descriptorLayouts.erase(layout);
  deleteHandle(layout);
}

namespace {
void releaseDescriptorSet(VkDescriptorSet set) {
  descriptorSets.sets.erase(set);
  deleteHandle(set);
}
void releaseDescriptorSets(DescriptorPoolState &pool) {
  for (auto *const set : pool.sets)
    releaseDescriptorSet(set);
  pool.sets.clear();
}
} // namespace

VkResult implVkCreateDescriptorPool(VkDevice, const VkDescriptorPoolCreateInfo *info, const VkAllocationCallbacks *,
                                    VkDescriptorPool *pool) {
  if (!info || !pool || info->maxSets == 0) return VK_ERROR_INITIALIZATION_FAILED;
  *pool = makeHandle<VkDescriptorPool>();
  std::scoped_lock const lock(stateMutex);
  descriptorPools.emplace(*pool, DescriptorPoolState{.maxSets = info->maxSets, .sets = {}});
  return VK_SUCCESS;
}
void implVkDestroyDescriptorPool(VkDevice, VkDescriptorPool pool, const VkAllocationCallbacks *) {
  {
    std::scoped_lock const lock(stateMutex);
    const auto found = descriptorPools.find(pool);
    if (found != descriptorPools.end()) {
      releaseDescriptorSets(found->second);
      descriptorPools.erase(found);
    }
  }
  deleteHandle(pool);
}
VkResult implVkResetDescriptorPool(VkDevice, VkDescriptorPool pool, VkDescriptorPoolResetFlags) {
  std::scoped_lock const lock(stateMutex);
  const auto found = descriptorPools.find(pool);
  if (found == descriptorPools.end()) return VK_ERROR_INITIALIZATION_FAILED;
  releaseDescriptorSets(found->second);
  return VK_SUCCESS;
}

VkResult implVkAllocateDescriptorSets(VkDevice, const VkDescriptorSetAllocateInfo *info, VkDescriptorSet *sets) {
  if (!info || (info->descriptorSetCount && !sets)) return VK_ERROR_INITIALIZATION_FAILED;
  std::scoped_lock const lock(stateMutex);
  const auto pool = descriptorPools.find(info->descriptorPool);
  if (pool == descriptorPools.end()) return VK_ERROR_INITIALIZATION_FAILED;
  if (info->descriptorSetCount > pool->second.maxSets - pool->second.sets.size()) return VK_ERROR_OUT_OF_POOL_MEMORY;
  for (uint32_t i = 0; i < info->descriptorSetCount; ++i) {
    sets[i] = makeHandle<VkDescriptorSet>();
    pool->second.sets.insert(sets[i]);
    if (info->pSetLayouts && descriptorLayouts.contains(info->pSetLayouts[i])) {
      const auto &layout = descriptorLayouts.at(info->pSetLayouts[i]);
      auto &record = descriptorSets.sets.try_emplace(sets[i], layout).first->second;
      record.immutableSamplers = layout.immutableSamplers;
    }
  }
  return VK_SUCCESS;
}
VkResult implVkFreeDescriptorSets(VkDevice, VkDescriptorPool pool, uint32_t count, const VkDescriptorSet *sets) {
  if (count && !sets) return VK_ERROR_INITIALIZATION_FAILED;
  std::scoped_lock const lock(stateMutex);
  const auto owner = descriptorPools.find(pool);
  if (owner == descriptorPools.end()) return VK_ERROR_INITIALIZATION_FAILED;
  for (uint32_t i = 0; i < count; ++i) {
    if (!sets[i]) continue;
    owner->second.sets.erase(sets[i]);
    releaseDescriptorSet(sets[i]);
  }
  return VK_SUCCESS;
}
void implVkUpdateDescriptorSets(VkDevice, uint32_t writeCount, const VkWriteDescriptorSet *writes, uint32_t copyCount,
                                const VkCopyDescriptorSet *copies) {
  std::scoped_lock const lock(stateMutex);
  descriptorSets.update(writeCount, writes, copyCount, copies);
}

VkResult implVkCreatePipelineLayout(VkDevice, const VkPipelineLayoutCreateInfo *, const VkAllocationCallbacks *, VkPipelineLayout *layout) {
  if (!layout) return VK_ERROR_INITIALIZATION_FAILED;
  *layout = makeHandle<VkPipelineLayout>();
  return VK_SUCCESS;
}
void implVkDestroyPipelineLayout(VkDevice, VkPipelineLayout layout, const VkAllocationCallbacks *) { deleteHandle(layout); }

VkResult implVkCreatePipelineCache(VkDevice, const VkPipelineCacheCreateInfo *, const VkAllocationCallbacks *, VkPipelineCache *cache) {
  if (!cache) return VK_ERROR_INITIALIZATION_FAILED;
  *cache = makeHandle<VkPipelineCache>();
  return VK_SUCCESS;
}
void implVkDestroyPipelineCache(VkDevice, VkPipelineCache cache, const VkAllocationCallbacks *) { deleteHandle(cache); }
VkResult implVkGetPipelineCacheData(VkDevice device, VkPipelineCache, size_t *size, void *data) {
  if (!size) return VK_ERROR_INITIALIZATION_FAILED;
  // There is no serialised compiled payload yet. Even an empty cache carries
  // the standard little-endian header so applications can validate compatibility.
  std::array<uint8_t, 16 + VK_UUID_SIZE> header{};
  VkPhysicalDeviceProperties properties{};
  fillProperties(&properties, deviceOrdinal(device));
  const std::array<uint32_t, 4> words{static_cast<uint32_t>(header.size()), VK_PIPELINE_CACHE_HEADER_VERSION_ONE, properties.vendorID,
                                      properties.deviceID};
  for (size_t word = 0; word < words.size(); ++word)
    for (size_t byte = 0; byte < 4; ++byte)
      header[(word * 4) + byte] = static_cast<uint8_t>(words[word] >> (byte * 8));
  std::memcpy(header.data() + 16, properties.pipelineCacheUUID, VK_UUID_SIZE);
  if (!data) {
    *size = header.size();
    return VK_SUCCESS;
  }
  if (*size < header.size()) {
    *size = 0;
    return VK_INCOMPLETE;
  }
  std::memcpy(data, header.data(), header.size());
  *size = header.size();
  return VK_SUCCESS;
}
VkResult implVkMergePipelineCaches(VkDevice, VkPipelineCache, uint32_t, const VkPipelineCache *) {
  // Empty caches have no compiled entries to merge.
  return VK_SUCCESS;
}

VkResult implVkCreateShaderModule(VkDevice, const VkShaderModuleCreateInfo *info, const VkAllocationCallbacks *, VkShaderModule *module) {
  if (!info || !module || !info->pCode || info->codeSize < 20 || info->codeSize % sizeof(uint32_t) != 0) return VK_ERROR_INVALID_SHADER_NV;
  *module = makeHandle<VkShaderModule>();
  const auto *bytes = reinterpret_cast<const uint8_t *>(info->pCode);
  std::scoped_lock const lock(stateMutex);
  modules[*module] = {bytes, bytes + info->codeSize};
  return VK_SUCCESS;
}
void implVkDestroyShaderModule(VkDevice, VkShaderModule module, const VkAllocationCallbacks *) {
  {
    std::scoped_lock const lock(stateMutex);
    modules.erase(module);
  }
  deleteHandle(module);
}

VkResult implVkCreateComputePipelines(VkDevice, VkPipelineCache, uint32_t count, const VkComputePipelineCreateInfo *infos,
                                      const VkAllocationCallbacks *, VkPipeline *output) {
  if ((count && (!infos || !output))) return VK_ERROR_INITIALIZATION_FAILED;
  std::scoped_lock const lock(stateMutex);
  for (uint32_t i = 0; i < count; ++i) {
    const auto module = modules.find(infos[i].stage.module);
    if (module == modules.end() || !infos[i].stage.pName) {
      if (gemstone::traceEnabled("vulkan")) std::fprintf(stderr, "Gemstone Vulkan: compute pipeline has no shader module or entry\n");
      return VK_ERROR_INVALID_SHADER_NV;
    }
    auto prepared = prepareShader(module->second, infos[i].stage.pName, gx::ShaderStageKind::Compute, infos[i].stage.pSpecializationInfo);
    if (!prepared) return VK_ERROR_INVALID_SHADER_NV;
    if (const auto directory = gemstone::environment::value(gemstone::environment::VulkanDumpDir)) {
      static std::atomic<unsigned> serial{0};
      char filename[1024];
      std::snprintf(filename, sizeof(filename), "%s/gemstone-%ld-%u.spv", directory->c_str(),
                    static_cast<long>(gemstone::platform::processId()), serial++);
      if (auto *file = std::fopen(filename, "wb")) {
        (void)std::fwrite(prepared->image.data(), 1, prepared->image.size(), file);
        std::fclose(file);
      }
    }
    output[i] = makeHandle<VkPipeline>();
    pipelines[output[i]] = std::move(*prepared);
  }
  return VK_SUCCESS;
}

void implVkDestroyPipeline(VkDevice, VkPipeline pipeline, const VkAllocationCallbacks *) {
  {
    std::scoped_lock const lock(stateMutex);
    pipelines.erase(pipeline);
    graphicsPipelines.erase(pipeline);
    executionGraphs.erase(pipeline);
  }
  deleteHandle(pipeline);
}

VkDeviceAddress implVkGetBufferDeviceAddress(VkDevice, const VkBufferDeviceAddressInfo *info) {
  if (!info) return 0;
  std::scoped_lock const lock(stateMutex);
  const auto buffer = buffers.find(info->buffer);
  if (buffer == buffers.end() || buffer->second.memory == VK_NULL_HANDLE) return 0;
  const auto memory = memories.find(buffer->second.memory);
  if (memory == memories.end()) return 0;
  return reinterpret_cast<VkDeviceAddress>(memory->second->bytes.data() + buffer->second.offset);
}

VkResult implVkCreateDescriptorUpdateTemplate(VkDevice, const VkDescriptorUpdateTemplateCreateInfo *info, const VkAllocationCallbacks *,
                                              VkDescriptorUpdateTemplate *handle) {
  if (!info || !handle || (info->descriptorUpdateEntryCount && !info->pDescriptorUpdateEntries)) return VK_ERROR_INITIALIZATION_FAILED;
  if (info->templateType != VK_DESCRIPTOR_UPDATE_TEMPLATE_TYPE_DESCRIPTOR_SET) return VK_ERROR_FEATURE_NOT_PRESENT;
  std::vector<VkDescriptorUpdateTemplateEntry> entries;
  if (info->descriptorUpdateEntryCount)
    entries.assign(info->pDescriptorUpdateEntries, info->pDescriptorUpdateEntries + info->descriptorUpdateEntryCount);
  for (const auto &entry : entries)
    if (!imageDescriptorType(entry.descriptorType) && entry.descriptorType != VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER
        && entry.descriptorType != VK_DESCRIPTOR_TYPE_STORAGE_BUFFER && entry.descriptorType != VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER_DYNAMIC
        && entry.descriptorType != VK_DESCRIPTOR_TYPE_STORAGE_BUFFER_DYNAMIC
        && entry.descriptorType != VK_DESCRIPTOR_TYPE_UNIFORM_TEXEL_BUFFER
        && entry.descriptorType != VK_DESCRIPTOR_TYPE_STORAGE_TEXEL_BUFFER)
      return VK_ERROR_FEATURE_NOT_PRESENT;
  std::scoped_lock const lock(stateMutex);
  *handle = makeHandle<VkDescriptorUpdateTemplate>();
  descriptorTemplates.emplace(*handle, std::move(entries));
  return VK_SUCCESS;
}
void implVkDestroyDescriptorUpdateTemplate(VkDevice, VkDescriptorUpdateTemplate handle, const VkAllocationCallbacks *) {
  std::scoped_lock const lock(stateMutex);
  descriptorTemplates.erase(handle);
  deleteHandle(handle);
}
void implVkUpdateDescriptorSetWithTemplate(VkDevice, VkDescriptorSet set, VkDescriptorUpdateTemplate handle, const void *data) {
  std::scoped_lock const lock(stateMutex);
  descriptorSets.updateTemplate(set, descriptorTemplates.at(handle), data);
}
} // namespace gemstone::vulkan
