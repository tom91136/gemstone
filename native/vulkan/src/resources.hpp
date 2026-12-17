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

struct ImageStorage {
  VkDeviceMemory memory;
  VkDeviceSize offset;
};
std::optional<ImageStorage> imageStorage(const Image &image);

inline constexpr VkDeviceSize SparseMetadataBytes = 4096;
VkDeviceMemory createSparseShadow(VkDeviceSize size);
void gatherSparse(const Image &image);
void gatherSparse(const BoundBuffer &buffer);
class SparseOperation {
public:
  SparseOperation();
  ~SparseOperation();
  SparseOperation(const SparseOperation &) = delete;
  SparseOperation &operator=(const SparseOperation &) = delete;
};

std::vector<int32_t> imageResidency(const Image &image);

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
bool apply(const Execution &execution, const recorded::GraphDispatch &dispatch);
bool resolveGraphNodes(const recorded::GraphDispatch &dispatch, std::vector<recorded::GraphNodeDispatch> &nodes);
} // namespace gemstone::vulkan
