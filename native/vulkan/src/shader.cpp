#include "shader.hpp"

#include <atomic>
#include <cstdint>
#include <cstdio>
#include <mutex>
#include <optional>
#include <utility>
#include <vector>

#include "gemstone_execution_rpc.hpp"
#include <gemstone/trace.hpp>

#include "client.hpp"
#include "host_allocator.hpp"
#include "physical_device.hpp"
#include "process_identity.hpp"

namespace gemstone::vulkan {
namespace {
void configureDevice() {
  static std::mutex mutex;
  static std::atomic<uint64_t> configured{0};
  const auto incarnation = execution::processIncarnation();
  if (configured.load(std::memory_order_acquire) == incarnation) return;
  std::scoped_lock const lock(mutex);
  if (configured.load(std::memory_order_relaxed) == incarnation) return;
  execution::ClientManager connection;
  if (auto *client = connection.client())
    if (client->call(execution::ConfigureVulkanDevice{.device = deviceFacts()})) configured.store(incarnation, std::memory_order_release);
}
std::optional<std::vector<execution::SpecializationConstant>> specializationConstants(const VkSpecializationInfo *specialization) {
  std::vector<execution::SpecializationConstant> constants;
  if (!specialization) return constants;
  const auto &spec = *specialization;
  if ((spec.mapEntryCount && !spec.pMapEntries) || (spec.dataSize && !spec.pData)) return std::nullopt;
  constants.reserve(spec.mapEntryCount);
  for (uint32_t index = 0; index < spec.mapEntryCount; ++index) {
    const auto &entry = spec.pMapEntries[index];
    if (entry.offset > spec.dataSize || entry.size > spec.dataSize - entry.offset) return std::nullopt;
    std::vector<uint8_t> value;
    if (entry.size) {
      const auto *begin = static_cast<const uint8_t *>(spec.pData) + entry.offset;
      value.assign(begin, begin + entry.size);
    }
    constants.push_back({.specId = execution::Binary32{static_cast<int64_t>(entry.constantID)}, .value = std::move(value)});
  }
  return constants;
}
} // namespace

std::optional<execution::PreparedShader> prepareShader(const std::vector<uint8_t> &image, const char *entry,
                                                       execution::ShaderStageKind kind, const VkSpecializationInfo *specialization,
                                                       const std::vector<execution::ShaderStageInput> &preceding) {
  if (!entry || !*entry) return std::nullopt;
  // Transport buffers must outlive neither this call nor its ordinary host arena.
  host::Scope const rpcScope(nullptr);
  configureDevice();
  execution::ClientManager connection;
  auto *client = connection.client();
  if (!client) return std::nullopt;
  auto constants = specializationConstants(specialization);
  if (!constants) return std::nullopt;
  auto reply = client->call(execution::PrepareShader{
      .image = image, .entry = {entry}, .stage = kind, .constants = std::move(*constants), .preceding = preceding});
  if (!reply) {
    if (gemstone::traceEnabled("vulkan"))
      std::fprintf(stderr, "Gemstone Vulkan: prepare shader %s: %s\n", entry, reply.error().detail.c_str());
    return std::nullopt;
  }
  const auto &prepared = reply.value();
  for (const auto &descriptor : prepared.descriptors)
    if (std::cmp_greater_equal(descriptor.set.value, MaxBoundDescriptorSets)) return std::nullopt;
  // The retained generated value belongs to the pipeline's allocation arena.
  host::Scope const resultScope(rpcScope.previous);
  return prepared;
}

std::optional<execution::ShaderStageInput> shaderStageInput(const std::vector<uint8_t> &image, const char *entry,
                                                            execution::ShaderStageKind kind, const VkSpecializationInfo *specialization) {
  if (!entry || !*entry) return std::nullopt;
  auto constants = specializationConstants(specialization);
  if (!constants) return std::nullopt;
  return execution::ShaderStageInput{.image = image, .entry = {entry}, .kind = kind, .constants = std::move(*constants)};
}

std::optional<std::vector<uint8_t>> specializeShader(const std::vector<uint8_t> &image, const VkSpecializationInfo *specialization) {
  auto constants = specializationConstants(specialization);
  if (!constants) return std::nullopt;
  if (constants->empty()) return image;
  host::Scope const rpcScope(nullptr);
  configureDevice();
  execution::ClientManager connection;
  auto *client = connection.client();
  if (!client) return std::nullopt;
  auto reply = client->call(execution::SpecializeImage{.image = image, .constants = std::move(*constants)});
  if (!reply) return std::nullopt;
  host::Scope const resultScope(rpcScope.previous);
  return std::vector<uint8_t>(reply.value());
}

std::optional<execution::LinkedImage> linkShaders(const std::vector<std::vector<uint8_t>> &images) {
  if (images.empty()) return std::nullopt;
  host::Scope const rpcScope(nullptr);
  configureDevice();
  execution::ClientManager connection;
  auto *client = connection.client();
  if (!client) return std::nullopt;
  std::vector<execution::LinkInput> inputs;
  inputs.reserve(images.size());
  for (const auto &image : images)
    inputs.push_back({.image = image});
  auto reply = client->call(execution::LinkImages{.images = std::move(inputs)});
  if (!reply) return std::nullopt;
  host::Scope const resultScope(rpcScope.previous);
  return execution::LinkedImage(reply.value());
}
} // namespace gemstone::vulkan
