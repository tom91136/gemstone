#pragma once
#include <cstdio>

#include "gemstone_image_formats.hpp"

#include "resources.hpp"
#include "submission.hpp"

namespace gemstone::vulkan {
inline gx::GraphicsRect graphicsRect(VkRect2D area) {
  return {.x = area.offset.x,
          .y = area.offset.y,
          .width = {static_cast<int32_t>(area.extent.width)},
          .height = {static_cast<int32_t>(area.extent.height)}};
}
inline gx::GraphicsExtent graphicsExtent(VkExtent3D extent) {
  return {.width = {static_cast<int32_t>(extent.width)},
          .height = {static_cast<int32_t>(extent.height)},
          .depth = {static_cast<int32_t>(extent.depth)}};
}
inline gx::GraphicsOffset graphicsOffset(VkOffset3D offset) { return {.x = offset.x, .y = offset.y, .z = offset.z}; }
inline gx::GraphicsLayers graphicsLayers(VkImageSubresourceLayers layers) {
  return {.level = {static_cast<int32_t>(layers.mipLevel)},
          .baseLayer = {static_cast<int32_t>(layers.baseArrayLayer)},
          .layers = {static_cast<int32_t>(layers.layerCount)},
          .colour = static_cast<bool>(layers.aspectMask & VK_IMAGE_ASPECT_COLOR_BIT),
          .depth = static_cast<bool>(layers.aspectMask & VK_IMAGE_ASPECT_DEPTH_BIT),
          .stencil = static_cast<bool>(layers.aspectMask & VK_IMAGE_ASPECT_STENCIL_BIT)};
}
template <typename Region> gx::GraphicsImageCopy graphicsCopy(const Region &copy) {
  return {graphicsLayers(copy.srcSubresource), graphicsOffset(copy.srcOffset), graphicsLayers(copy.dstSubresource),
          graphicsOffset(copy.dstOffset), graphicsExtent(copy.extent)};
}
class GraphicsTransfer {
  SubmissionResources resources;

public:
  explicit GraphicsTransfer(uint32_t device) : resources(rpcExecutionMutex, device) {}
  gx::GraphicsRange range(VkDeviceMemory handle, VkDeviceSize offset, size_t size) {
    const auto &bytes = memories.at(handle)->bytes;
    if (!size || offset > bytes.size() || size > bytes.size() - offset) {
      resources.fail();
      return {};
    }
    auto result = resources.memory(bytes.data(), bytes.size(), false);
    result.offset.value = static_cast<int64_t>(offset);
    result.size.value = static_cast<int64_t>(size);
    return result;
  }

  gx::GraphicsRange buffer(VkBuffer handle, VkDeviceSize offset = 0) {
    const auto bound = bufferRange(handle, offset, VK_WHOLE_SIZE);
    if (!bound) {
      resources.fail();
      return {};
    }
    return range(bound->memory, bound->offset, bound->bytes.size());
  }
  gx::GraphicsImage image(const Image &value) {
    const auto format = graphicsFormat(value.format);
    const auto storage = imageStorage(value);
    if (!format || !storage) {
      resources.fail();
      return {};
    }
    gatherSparse(value);
    auto layout = imageLayoutOf(value);
    return {.memory = range(storage->memory, storage->offset, layout.size),
            .levels = {std::move(layout.levels)},
            .layers = {static_cast<int32_t>(value.layers)},
            .samples = {static_cast<int32_t>(value.samples)},
            .format = *format,
            .volume = value.type == VK_IMAGE_TYPE_3D};
  }
  // Stage resources must outlive this transfer and its synchronous submit.
  gx::GraphicsShader shader(const gx::PreparedShader &stage, const StageResources &resources,
                            const std::array<uint8_t, gx::GraphicsPushConstantBytes> &push) {
    gx::GraphicsShader result{.image = stage.image,
                              .entry = {stage.entry.value},
                              .interfaces = stage.interfaces,
                              .arguments = {},
                              .pushConstants = {},
                              .earlyFragmentTests = stage.earlyFragmentTests,
                              .fragmentQuads = stage.fragmentQuads};
    auto bound = bindStageResources(resources, [&](const StageResources::Allocation &allocation) {
      return allocation.memory ? range(allocation.memory, allocation.offset, allocation.size)
                               : this->resources.memory(allocation.data, allocation.size, false);
    });
    if (!bound) {
      this->resources.fail();
      return result;
    }
    result.arguments = std::move(bound->arguments);
    result.descriptorBindings = std::move(bound->descriptorBindings);
    if (stage.pushConstants) result.pushConstants.assign(push.begin(), push.end());
    return result;
  }
  bool submit(std::vector<gx::GraphicsCommand> commands, uint64_t *samples = nullptr) {
    auto *client = resources.get();
    if (!client) return false;
    auto submitted = client->call(gx::SubmitGraphics{.submission = gx::GraphicsSubmission{std::move(commands)},
                                                     .device = gx::IntInterval0To15{static_cast<int32_t>(resources.device())}});
    if (!submitted) {
      std::fprintf(stderr, "Vulkan graphics submission: %s\n", submitted.error().detail.c_str());
      return false;
    }
    return resources.complete(submitted.value(), samples);
  }
  bool submit(gx::GraphicsCommand command, uint64_t *samples = nullptr) {
    std::vector<gx::GraphicsCommand> commands;
    commands.push_back(std::move(command));
    return submit(std::move(commands), samples);
  }
};

} // namespace gemstone::vulkan
