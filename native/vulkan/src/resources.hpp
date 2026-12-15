#pragma once

#include "gemstone_image_formats.hpp"

#include "state.hpp"

namespace gemstone::vulkan {
bool depthStencilFormat(VkFormat format);
VkImageAspectFlags imageAspect(VkFormat format);
bool validAspects(VkFormat format, VkImageAspectFlags aspects);
VkExtent3D mipExtent(const Image &image, uint32_t level);
struct ImageLayout {
  std::vector<gx::GraphicsImageLevel> levels;
  uint64_t size = 0;
};
ImageLayout imageLayoutOf(const Image &image);
uint64_t imageSize(const Image &image);

/** The single memory range the bindings of `image` resolve to, or none if it is unbound or its bindings are not one
 * linear range of one memory object. */
struct ImageStorage {
  VkDeviceMemory memory;
  VkDeviceSize offset;
};
std::optional<ImageStorage> imageStorage(const Image &image);

/** The residency map of each mip level of a sparse image, one bit per page of 32 equal parts of its texels in
 * row-major order; empty for an image that is not sparse or whose format is compressed. */
std::vector<int32_t> imageResidency(const Image &image);

/** One sparse memory requirement of an image: the aspect it belongs to, its offset in the sparse address space and
 * its size in bytes. A metadata requirement is reported in the mip tail of the metadata aspect. */
struct SparseRequirement {
  VkImageAspectFlags aspect;
  uint64_t offset;
  uint64_t size;
  bool metadata;
};
std::vector<SparseRequirement> imageSparseRequirements(const Image &image);
Image imageSlice(ImageSlice slice);
uint8_t *imageData(const Image &image);
std::optional<StageResources> descriptorResources(const std::vector<gx::ShaderDescriptor> &bindings,
                                                  const std::array<VkDescriptorSet, MaxBoundDescriptorSets> &sets,
                                                  const std::map<DescriptorSlot, uint32_t> &dynamicOffsets, uint32_t inputView = 0);
bool apply(const Execution &execution, const recorded::Dispatch &dispatch);
} // namespace gemstone::vulkan
