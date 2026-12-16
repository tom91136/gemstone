#include <algorithm>
#include <array>
#include <cstdint>
#include <cstring>
#include <mutex>
#include <optional>
#include <string>
#include <utility>
#include <vector>

#include "gemstone_execution_rpc.hpp"
#include "gemstone_vulkan_adapter.hpp"

#include "resources.hpp"
#include "shader.hpp"
#include "state.hpp"

namespace gemstone::vulkan {
namespace {
constexpr VkDeviceSize ScratchMinimum = 4096;
constexpr VkDeviceSize ScratchMaximum = 1 << 20;
constexpr VkDeviceSize ScratchGranularity = 4096;

bool appendGraphNode(std::vector<recorded::GraphNodeDispatch> &nodes, const VkDispatchGraphInfoAMDX &info, const uint8_t *payloads) {
  if (!info.payloadCount) return true;
  if (!payloads || !info.payloadStride || info.payloadCount > SIZE_MAX / info.payloadStride) return false;
  const auto bytes = static_cast<size_t>(info.payloadCount * info.payloadStride);
  nodes.push_back({.node = info.nodeIndex, .payloads = std::vector<uint8_t>(payloads, payloads + bytes)});
  return true;
}

bool readGraphNodes(uint32_t count, uint64_t stride, const uint8_t *infos, std::vector<recorded::GraphNodeDispatch> &nodes) {
  if (count && (!infos || stride < sizeof(VkDispatchGraphInfoAMDX))) return false;
  nodes.clear();
  for (uint32_t i = 0; i < count; ++i) {
    VkDispatchGraphInfoAMDX info{};
    std::memcpy(&info, infos + static_cast<size_t>(i) * stride, sizeof(info));
    if (!appendGraphNode(nodes, info, reinterpret_cast<const uint8_t *>(info.payloads.deviceAddress))) return false;
  }
  return true;
}
} // namespace

VkResult implVkCreateExecutionGraphPipelinesAMDX(VkDevice, VkPipelineCache, uint32_t count,
                                                 const VkExecutionGraphPipelineCreateInfoAMDX *infos, const VkAllocationCallbacks *,
                                                 VkPipeline *output) {
  if (count && (!infos || !output)) return VK_ERROR_INITIALIZATION_FAILED;
  std::scoped_lock const lock(stateMutex);
  for (uint32_t i = 0; i < count; ++i) {
    const auto &info = infos[i];
    if (!info.stageCount || !info.pStages) return VK_ERROR_INITIALIZATION_FAILED;
    std::vector<std::vector<uint8_t>> images;
    images.reserve(info.stageCount);
    for (uint32_t stage = 0; stage < info.stageCount; ++stage) {
      const auto &shaderStage = info.pStages[stage];
      const auto module = modules.find(shaderStage.module);
      if (module == modules.end() || !shaderStage.pName) return VK_ERROR_INVALID_SHADER_NV;
      auto specialized = specializeShader(module->second, shaderStage.pSpecializationInfo);
      if (!specialized) return VK_ERROR_INVALID_SHADER_NV;
      images.push_back(std::move(*specialized));
    }
    const auto linked = linkShaders(images);
    if (!linked) return VK_ERROR_INVALID_SHADER_NV;
    ExecutionGraphPipeline pipeline;
    for (uint32_t stage = 0; stage < info.stageCount; ++stage) {
      const auto &shaderStage = info.pStages[stage];
      const auto kernel = std::find_if(linked->kernels.begin(), linked->kernels.end(), [&](const auto &candidate) {
        return candidate.module == static_cast<int32_t>(stage) && candidate.name == shaderStage.pName;
      });
      if (kernel == linked->kernels.end()) return VK_ERROR_INVALID_SHADER_NV;
      const auto nodeInfo = findChained<VkPipelineShaderStageNodeCreateInfoAMDX>(
          shaderStage.pNext, VK_STRUCTURE_TYPE_PIPELINE_SHADER_STAGE_NODE_CREATE_INFO_AMDX);
      const char *name = nodeInfo && nodeInfo->pName ? nodeInfo->pName : shaderStage.pName;
      const uint32_t index = nodeInfo && nodeInfo->index != VK_SHADER_INDEX_UNUSED_AMDX ? nodeInfo->index : 0;
      if (std::any_of(pipeline.nodes.begin(), pipeline.nodes.end(),
                      [&](const auto &node) { return node.name == name && node.index == index; }))
        return VK_ERROR_INVALID_SHADER_NV;
      auto prepared = prepareShader(linked->image, kernel->linkageName.c_str(), gx::ShaderStageKind::Compute, nullptr);
      if (!prepared) return VK_ERROR_INVALID_SHADER_NV;
      pipeline.nodes.push_back({.name = name, .index = index, .entry = kernel->linkageName, .shader = std::move(*prepared)});
    }
    pipeline.image = pipeline.nodes.front().shader.image;
    output[i] = makeHandle<VkPipeline>();
    executionGraphs.emplace(output[i], std::move(pipeline));
  }
  return VK_SUCCESS;
}

VkResult implVkGetExecutionGraphPipelineScratchSizeAMDX(VkDevice, VkPipeline pipeline, VkExecutionGraphPipelineScratchSizeAMDX *size) {
  if (!size) return VK_ERROR_INITIALIZATION_FAILED;
  std::scoped_lock const lock(stateMutex);
  if (!executionGraphs.contains(pipeline)) return VK_ERROR_UNKNOWN;
  size->minSize = ScratchMinimum;
  size->maxSize = ScratchMaximum;
  size->sizeGranularity = ScratchGranularity;
  return VK_SUCCESS;
}

VkResult implVkGetExecutionGraphPipelineNodeIndexAMDX(VkDevice, VkPipeline pipeline, const VkPipelineShaderStageNodeCreateInfoAMDX *info,
                                                      uint32_t *index) {
  if (!info || !info->pName || !index || info->index == VK_SHADER_INDEX_UNUSED_AMDX) return VK_ERROR_INITIALIZATION_FAILED;
  std::scoped_lock const lock(stateMutex);
  const auto graph = executionGraphs.find(pipeline);
  if (graph == executionGraphs.end()) return VK_ERROR_UNKNOWN;
  for (uint32_t i = 0; i < graph->second.nodes.size(); ++i)
    if (graph->second.nodes[i].name == info->pName && graph->second.nodes[i].index == info->index) {
      *index = i;
      return VK_SUCCESS;
    }
  return VK_ERROR_UNKNOWN;
}

void implVkCmdInitializeGraphScratchMemoryAMDX(VkCommandBuffer, VkPipeline, VkDeviceAddress, VkDeviceSize) {}

void implVkCmdDispatchGraphAMDX(VkCommandBuffer command, VkDeviceAddress, VkDeviceSize, const VkDispatchGraphCountInfoAMDX *countInfo) {
  std::scoped_lock const lock(stateMutex);
  auto &state = commands.at(command);
  if (!countInfo) {
    state.operations.emplace_back(recorded::Invalid{});
    return;
  }
  recorded::GraphDispatch dispatch{.pipeline = state.executionGraph,
                                   .descriptors = state.descriptors,
                                   .pushConstants = state.pushConstants,
                                   .dynamicOffsets = state.dynamicOffsets,
                                   .nodes = {},
                                   .indirect = std::nullopt};
  const auto *infos = static_cast<const uint8_t *>(countInfo->infos.hostAddress);
  if (countInfo->count && (!infos || countInfo->stride < sizeof(VkDispatchGraphInfoAMDX))) {
    state.operations.emplace_back(recorded::Invalid{});
    return;
  }
  for (uint32_t i = 0; i < countInfo->count; ++i) {
    VkDispatchGraphInfoAMDX info{};
    std::memcpy(&info, infos + static_cast<size_t>(i) * countInfo->stride, sizeof(info));
    if (!appendGraphNode(dispatch.nodes, info, static_cast<const uint8_t *>(info.payloads.hostAddress))) {
      state.operations.emplace_back(recorded::Invalid{});
      return;
    }
  }
  state.operations.emplace_back(std::move(dispatch));
}

void implVkCmdDispatchGraphIndirectAMDX(VkCommandBuffer command, VkDeviceAddress, VkDeviceSize,
                                        const VkDispatchGraphCountInfoAMDX *countInfo) {
  std::scoped_lock const lock(stateMutex);
  auto &state = commands.at(command);
  if (!countInfo) {
    state.operations.emplace_back(recorded::Invalid{});
    return;
  }
  recorded::GraphDispatch dispatch{.pipeline = state.executionGraph,
                                   .descriptors = state.descriptors,
                                   .pushConstants = state.pushConstants,
                                   .dynamicOffsets = state.dynamicOffsets,
                                   .nodes = {},
                                   .indirect = recorded::GraphDispatchIndirect{
                                       .count = countInfo->count, .stride = countInfo->stride, .infos = countInfo->infos.deviceAddress}};
  state.operations.emplace_back(std::move(dispatch));
}

void implVkCmdDispatchGraphIndirectCountAMDX(VkCommandBuffer command, VkDeviceAddress, VkDeviceSize, VkDeviceAddress countInfo) {
  std::scoped_lock const lock(stateMutex);
  auto &state = commands.at(command);
  if (!countInfo) {
    state.operations.emplace_back(recorded::Invalid{});
    return;
  }
  recorded::GraphDispatch dispatch{.pipeline = state.executionGraph,
                                   .descriptors = state.descriptors,
                                   .pushConstants = state.pushConstants,
                                   .dynamicOffsets = state.dynamicOffsets,
                                   .nodes = {},
                                   .indirect = recorded::GraphDispatchIndirect{.countInfo = countInfo}};
  state.operations.emplace_back(std::move(dispatch));
}

bool resolveGraphNodes(const recorded::GraphDispatch &dispatch, std::vector<recorded::GraphNodeDispatch> &nodes) {
  if (!dispatch.indirect) {
    nodes = dispatch.nodes;
    return true;
  }
  const auto &source = *dispatch.indirect;
  std::scoped_lock const lock(stateMutex);
  if (!source.countInfo) return readGraphNodes(source.count, source.stride, reinterpret_cast<const uint8_t *>(source.infos), nodes);
  VkDispatchGraphCountInfoAMDX countInfo{};
  std::memcpy(&countInfo, reinterpret_cast<const void *>(source.countInfo), sizeof(countInfo));
  return readGraphNodes(countInfo.count, countInfo.stride, reinterpret_cast<const uint8_t *>(countInfo.infos.deviceAddress), nodes);
}
} // namespace gemstone::vulkan
