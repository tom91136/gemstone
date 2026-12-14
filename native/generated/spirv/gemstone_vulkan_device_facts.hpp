/* Generated from the pinned Khronos Vulkan registry. Regenerate with: sbt codegen */
#pragma once

#include <cstdint>
#include <string>
#include <utility>
#include <vector>

#include <vulkan/vulkan.h>

namespace gemstone::vulkan::device_facts {

struct FeatureChain {
  VkPhysicalDeviceFeatures core{};
  VkPhysicalDeviceVulkan12Features s0{};
  VkPhysicalDeviceShaderImageAtomicInt64FeaturesEXT s1{};
  VkPhysicalDeviceShaderAtomicFloat2FeaturesEXT s2{};
  VkPhysicalDeviceShaderAtomicFloatFeaturesEXT s3{};
  VkPhysicalDeviceShaderAtomicFloat16VectorFeaturesNV s4{};
  VkPhysicalDeviceVulkan11Features s5{};
  VkPhysicalDeviceShaderSubgroupPartitionedFeaturesEXT s6{};
  VkPhysicalDeviceComputeShaderDerivativesFeaturesKHR s7{};
  VkPhysicalDeviceShaderImageFootprintFeaturesNV s8{};
  VkPhysicalDeviceRayTracingPipelineFeaturesKHR s9{};
  VkPhysicalDeviceRayQueryFeaturesKHR s10{};
  VkPhysicalDeviceRayTracingMaintenance1FeaturesKHR s11{};
  VkPhysicalDeviceRayTracingMotionBlurFeaturesNV s12{};
  VkPhysicalDeviceTransformFeedbackFeaturesEXT s13{};
  VkPhysicalDeviceFragmentDensityMapFeaturesEXT s14{};
  VkPhysicalDeviceShadingRateImageFeaturesNV s15{};
  VkPhysicalDeviceCooperativeMatrixFeaturesNV s16{};
  VkPhysicalDeviceShaderIntegerFunctions2FeaturesINTEL s17{};
  VkPhysicalDeviceShaderSMBuiltinsFeaturesNV s18{};
  VkPhysicalDeviceFragmentShaderInterlockFeaturesEXT s19{};
  VkPhysicalDeviceVulkan13Features s20{};
  VkPhysicalDeviceFragmentShadingRateFeaturesKHR s21{};
  VkPhysicalDeviceWorkgroupMemoryExplicitLayoutFeaturesKHR s22{};
  VkPhysicalDeviceFragmentShaderBarycentricFeaturesKHR s23{};
  VkPhysicalDeviceImageProcessingFeaturesQCOM s24{};
  VkPhysicalDeviceImageProcessing2FeaturesQCOM s25{};
  VkPhysicalDeviceShaderCoreBuiltinsFeaturesARM s26{};
  VkPhysicalDeviceClusterCullingShaderFeaturesHUAWEI s27{};
  VkPhysicalDeviceRayTracingPositionFetchFeaturesKHR s28{};
  VkPhysicalDeviceShaderTileImageFeaturesEXT s29{};
  VkPhysicalDeviceVulkan14Features s30{};
  VkPhysicalDeviceShaderQuadControlFeaturesKHR s31{};
  VkPhysicalDeviceShaderBfloat16FeaturesKHR s32{};
  VkPhysicalDeviceRawAccessChainsFeaturesNV s33{};
  VkPhysicalDeviceShaderReplicatedCompositesFeaturesEXT s34{};
  VkPhysicalDeviceCooperativeMatrix2FeaturesNV s35{};
  VkPhysicalDeviceRayTracingLinearSweptSpheresFeaturesNV s36{};
  VkPhysicalDeviceClusterAccelerationStructureFeaturesNV s37{};
  VkPhysicalDeviceCooperativeVectorFeaturesNV s38{};
  VkPhysicalDevicePushConstantBankFeaturesNV s39{};
  VkPhysicalDeviceTileShadingFeaturesQCOM s40{};
  VkPhysicalDeviceTensorFeaturesARM s41{};
  VkPhysicalDeviceShaderFloat8FeaturesEXT s42{};
  VkPhysicalDeviceDataGraphFeaturesARM s43{};
  VkPhysicalDeviceShaderUntypedPointersFeaturesKHR s44{};
  VkPhysicalDeviceShaderFmaFeaturesKHR s45{};
  VkPhysicalDeviceShader64BitIndexingFeaturesEXT s46{};
  VkPhysicalDeviceShaderLongVectorFeaturesEXT s47{};
  VkPhysicalDeviceDescriptorHeapFeaturesEXT s48{};
  FeatureChain() {
    s0.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_1_2_FEATURES;
    s0.pNext = &s1;
    s1.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_IMAGE_ATOMIC_INT64_FEATURES_EXT;
    s1.pNext = &s2;
    s2.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_ATOMIC_FLOAT_2_FEATURES_EXT;
    s2.pNext = &s3;
    s3.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_ATOMIC_FLOAT_FEATURES_EXT;
    s3.pNext = &s4;
    s4.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_ATOMIC_FLOAT16_VECTOR_FEATURES_NV;
    s4.pNext = &s5;
    s5.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_1_1_FEATURES;
    s5.pNext = &s6;
    s6.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_SUBGROUP_PARTITIONED_FEATURES_EXT;
    s6.pNext = &s7;
    s7.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_COMPUTE_SHADER_DERIVATIVES_FEATURES_KHR;
    s7.pNext = &s8;
    s8.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_IMAGE_FOOTPRINT_FEATURES_NV;
    s8.pNext = &s9;
    s9.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_RAY_TRACING_PIPELINE_FEATURES_KHR;
    s9.pNext = &s10;
    s10.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_RAY_QUERY_FEATURES_KHR;
    s10.pNext = &s11;
    s11.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_RAY_TRACING_MAINTENANCE_1_FEATURES_KHR;
    s11.pNext = &s12;
    s12.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_RAY_TRACING_MOTION_BLUR_FEATURES_NV;
    s12.pNext = &s13;
    s13.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_TRANSFORM_FEEDBACK_FEATURES_EXT;
    s13.pNext = &s14;
    s14.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_FRAGMENT_DENSITY_MAP_FEATURES_EXT;
    s14.pNext = &s15;
    s15.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADING_RATE_IMAGE_FEATURES_NV;
    s15.pNext = &s16;
    s16.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_COOPERATIVE_MATRIX_FEATURES_NV;
    s16.pNext = &s17;
    s17.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_INTEGER_FUNCTIONS_2_FEATURES_INTEL;
    s17.pNext = &s18;
    s18.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_SM_BUILTINS_FEATURES_NV;
    s18.pNext = &s19;
    s19.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_FRAGMENT_SHADER_INTERLOCK_FEATURES_EXT;
    s19.pNext = &s20;
    s20.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_1_3_FEATURES;
    s20.pNext = &s21;
    s21.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_FRAGMENT_SHADING_RATE_FEATURES_KHR;
    s21.pNext = &s22;
    s22.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_WORKGROUP_MEMORY_EXPLICIT_LAYOUT_FEATURES_KHR;
    s22.pNext = &s23;
    s23.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_FRAGMENT_SHADER_BARYCENTRIC_FEATURES_KHR;
    s23.pNext = &s24;
    s24.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_IMAGE_PROCESSING_FEATURES_QCOM;
    s24.pNext = &s25;
    s25.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_IMAGE_PROCESSING_2_FEATURES_QCOM;
    s25.pNext = &s26;
    s26.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_CORE_BUILTINS_FEATURES_ARM;
    s26.pNext = &s27;
    s27.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_CLUSTER_CULLING_SHADER_FEATURES_HUAWEI;
    s27.pNext = &s28;
    s28.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_RAY_TRACING_POSITION_FETCH_FEATURES_KHR;
    s28.pNext = &s29;
    s29.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_TILE_IMAGE_FEATURES_EXT;
    s29.pNext = &s30;
    s30.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_1_4_FEATURES;
    s30.pNext = &s31;
    s31.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_QUAD_CONTROL_FEATURES_KHR;
    s31.pNext = &s32;
    s32.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_BFLOAT16_FEATURES_KHR;
    s32.pNext = &s33;
    s33.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_RAW_ACCESS_CHAINS_FEATURES_NV;
    s33.pNext = &s34;
    s34.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_REPLICATED_COMPOSITES_FEATURES_EXT;
    s34.pNext = &s35;
    s35.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_COOPERATIVE_MATRIX_2_FEATURES_NV;
    s35.pNext = &s36;
    s36.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_RAY_TRACING_LINEAR_SWEPT_SPHERES_FEATURES_NV;
    s36.pNext = &s37;
    s37.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_CLUSTER_ACCELERATION_STRUCTURE_FEATURES_NV;
    s37.pNext = &s38;
    s38.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_COOPERATIVE_VECTOR_FEATURES_NV;
    s38.pNext = &s39;
    s39.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_PUSH_CONSTANT_BANK_FEATURES_NV;
    s39.pNext = &s40;
    s40.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_TILE_SHADING_FEATURES_QCOM;
    s40.pNext = &s41;
    s41.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_TENSOR_FEATURES_ARM;
    s41.pNext = &s42;
    s42.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_FLOAT8_FEATURES_EXT;
    s42.pNext = &s43;
    s43.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_DATA_GRAPH_FEATURES_ARM;
    s43.pNext = &s44;
    s44.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_UNTYPED_POINTERS_FEATURES_KHR;
    s44.pNext = &s45;
    s45.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_FMA_FEATURES_KHR;
    s45.pNext = &s46;
    s46.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_64_BIT_INDEXING_FEATURES_EXT;
    s46.pNext = &s47;
    s47.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_LONG_VECTOR_FEATURES_EXT;
    s47.pNext = &s48;
    s48.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_DESCRIPTOR_HEAP_FEATURES_EXT;
    s48.pNext = nullptr;
  }
  VkBaseOutStructure *head() { return reinterpret_cast<VkBaseOutStructure *>(&s0); }
};

inline std::vector<std::string> featureFacts(const FeatureChain &chain) {
  std::vector<std::string> facts;
  if (chain.core.robustBufferAccess) facts.emplace_back("robustBufferAccess");
  if (chain.core.fullDrawIndexUint32) facts.emplace_back("fullDrawIndexUint32");
  if (chain.core.imageCubeArray) facts.emplace_back("imageCubeArray");
  if (chain.core.independentBlend) facts.emplace_back("independentBlend");
  if (chain.core.geometryShader) facts.emplace_back("geometryShader");
  if (chain.core.tessellationShader) facts.emplace_back("tessellationShader");
  if (chain.core.sampleRateShading) facts.emplace_back("sampleRateShading");
  if (chain.core.dualSrcBlend) facts.emplace_back("dualSrcBlend");
  if (chain.core.logicOp) facts.emplace_back("logicOp");
  if (chain.core.multiDrawIndirect) facts.emplace_back("multiDrawIndirect");
  if (chain.core.drawIndirectFirstInstance) facts.emplace_back("drawIndirectFirstInstance");
  if (chain.core.depthClamp) facts.emplace_back("depthClamp");
  if (chain.core.depthBiasClamp) facts.emplace_back("depthBiasClamp");
  if (chain.core.fillModeNonSolid) facts.emplace_back("fillModeNonSolid");
  if (chain.core.depthBounds) facts.emplace_back("depthBounds");
  if (chain.core.wideLines) facts.emplace_back("wideLines");
  if (chain.core.largePoints) facts.emplace_back("largePoints");
  if (chain.core.alphaToOne) facts.emplace_back("alphaToOne");
  if (chain.core.multiViewport) facts.emplace_back("multiViewport");
  if (chain.core.samplerAnisotropy) facts.emplace_back("samplerAnisotropy");
  if (chain.core.textureCompressionETC2) facts.emplace_back("textureCompressionETC2");
  if (chain.core.textureCompressionASTC_LDR) facts.emplace_back("textureCompressionASTC_LDR");
  if (chain.core.textureCompressionBC) facts.emplace_back("textureCompressionBC");
  if (chain.core.occlusionQueryPrecise) facts.emplace_back("occlusionQueryPrecise");
  if (chain.core.pipelineStatisticsQuery) facts.emplace_back("pipelineStatisticsQuery");
  if (chain.core.vertexPipelineStoresAndAtomics) facts.emplace_back("vertexPipelineStoresAndAtomics");
  if (chain.core.fragmentStoresAndAtomics) facts.emplace_back("fragmentStoresAndAtomics");
  if (chain.core.shaderTessellationAndGeometryPointSize) facts.emplace_back("shaderTessellationAndGeometryPointSize");
  if (chain.core.shaderImageGatherExtended) facts.emplace_back("shaderImageGatherExtended");
  if (chain.core.shaderStorageImageExtendedFormats) facts.emplace_back("shaderStorageImageExtendedFormats");
  if (chain.core.shaderStorageImageMultisample) facts.emplace_back("shaderStorageImageMultisample");
  if (chain.core.shaderStorageImageReadWithoutFormat) facts.emplace_back("shaderStorageImageReadWithoutFormat");
  if (chain.core.shaderStorageImageWriteWithoutFormat) facts.emplace_back("shaderStorageImageWriteWithoutFormat");
  if (chain.core.shaderUniformBufferArrayDynamicIndexing) facts.emplace_back("shaderUniformBufferArrayDynamicIndexing");
  if (chain.core.shaderSampledImageArrayDynamicIndexing) facts.emplace_back("shaderSampledImageArrayDynamicIndexing");
  if (chain.core.shaderStorageBufferArrayDynamicIndexing) facts.emplace_back("shaderStorageBufferArrayDynamicIndexing");
  if (chain.core.shaderStorageImageArrayDynamicIndexing) facts.emplace_back("shaderStorageImageArrayDynamicIndexing");
  if (chain.core.shaderClipDistance) facts.emplace_back("shaderClipDistance");
  if (chain.core.shaderCullDistance) facts.emplace_back("shaderCullDistance");
  if (chain.core.shaderFloat64) facts.emplace_back("shaderFloat64");
  if (chain.core.shaderInt64) facts.emplace_back("shaderInt64");
  if (chain.core.shaderInt16) facts.emplace_back("shaderInt16");
  if (chain.core.shaderResourceResidency) facts.emplace_back("shaderResourceResidency");
  if (chain.core.shaderResourceMinLod) facts.emplace_back("shaderResourceMinLod");
  if (chain.core.sparseBinding) facts.emplace_back("sparseBinding");
  if (chain.core.sparseResidencyBuffer) facts.emplace_back("sparseResidencyBuffer");
  if (chain.core.sparseResidencyImage2D) facts.emplace_back("sparseResidencyImage2D");
  if (chain.core.sparseResidencyImage3D) facts.emplace_back("sparseResidencyImage3D");
  if (chain.core.sparseResidency2Samples) facts.emplace_back("sparseResidency2Samples");
  if (chain.core.sparseResidency4Samples) facts.emplace_back("sparseResidency4Samples");
  if (chain.core.sparseResidency8Samples) facts.emplace_back("sparseResidency8Samples");
  if (chain.core.sparseResidency16Samples) facts.emplace_back("sparseResidency16Samples");
  if (chain.core.sparseResidencyAliased) facts.emplace_back("sparseResidencyAliased");
  if (chain.core.variableMultisampleRate) facts.emplace_back("variableMultisampleRate");
  if (chain.core.inheritedQueries) facts.emplace_back("inheritedQueries");
  if (chain.s0.samplerMirrorClampToEdge) facts.emplace_back("samplerMirrorClampToEdge");
  if (chain.s0.drawIndirectCount) facts.emplace_back("drawIndirectCount");
  if (chain.s0.storageBuffer8BitAccess) facts.emplace_back("storageBuffer8BitAccess");
  if (chain.s0.uniformAndStorageBuffer8BitAccess) facts.emplace_back("uniformAndStorageBuffer8BitAccess");
  if (chain.s0.storagePushConstant8) facts.emplace_back("storagePushConstant8");
  if (chain.s0.shaderBufferInt64Atomics) facts.emplace_back("shaderBufferInt64Atomics");
  if (chain.s0.shaderSharedInt64Atomics) facts.emplace_back("shaderSharedInt64Atomics");
  if (chain.s0.shaderFloat16) facts.emplace_back("shaderFloat16");
  if (chain.s0.shaderInt8) facts.emplace_back("shaderInt8");
  if (chain.s0.descriptorIndexing) facts.emplace_back("descriptorIndexing");
  if (chain.s0.shaderInputAttachmentArrayDynamicIndexing) facts.emplace_back("shaderInputAttachmentArrayDynamicIndexing");
  if (chain.s0.shaderUniformTexelBufferArrayDynamicIndexing) facts.emplace_back("shaderUniformTexelBufferArrayDynamicIndexing");
  if (chain.s0.shaderStorageTexelBufferArrayDynamicIndexing) facts.emplace_back("shaderStorageTexelBufferArrayDynamicIndexing");
  if (chain.s0.shaderUniformBufferArrayNonUniformIndexing) facts.emplace_back("shaderUniformBufferArrayNonUniformIndexing");
  if (chain.s0.shaderSampledImageArrayNonUniformIndexing) facts.emplace_back("shaderSampledImageArrayNonUniformIndexing");
  if (chain.s0.shaderStorageBufferArrayNonUniformIndexing) facts.emplace_back("shaderStorageBufferArrayNonUniformIndexing");
  if (chain.s0.shaderStorageImageArrayNonUniformIndexing) facts.emplace_back("shaderStorageImageArrayNonUniformIndexing");
  if (chain.s0.shaderInputAttachmentArrayNonUniformIndexing) facts.emplace_back("shaderInputAttachmentArrayNonUniformIndexing");
  if (chain.s0.shaderUniformTexelBufferArrayNonUniformIndexing) facts.emplace_back("shaderUniformTexelBufferArrayNonUniformIndexing");
  if (chain.s0.shaderStorageTexelBufferArrayNonUniformIndexing) facts.emplace_back("shaderStorageTexelBufferArrayNonUniformIndexing");
  if (chain.s0.descriptorBindingUniformBufferUpdateAfterBind) facts.emplace_back("descriptorBindingUniformBufferUpdateAfterBind");
  if (chain.s0.descriptorBindingSampledImageUpdateAfterBind) facts.emplace_back("descriptorBindingSampledImageUpdateAfterBind");
  if (chain.s0.descriptorBindingStorageImageUpdateAfterBind) facts.emplace_back("descriptorBindingStorageImageUpdateAfterBind");
  if (chain.s0.descriptorBindingStorageBufferUpdateAfterBind) facts.emplace_back("descriptorBindingStorageBufferUpdateAfterBind");
  if (chain.s0.descriptorBindingUniformTexelBufferUpdateAfterBind) facts.emplace_back("descriptorBindingUniformTexelBufferUpdateAfterBind");
  if (chain.s0.descriptorBindingStorageTexelBufferUpdateAfterBind) facts.emplace_back("descriptorBindingStorageTexelBufferUpdateAfterBind");
  if (chain.s0.descriptorBindingUpdateUnusedWhilePending) facts.emplace_back("descriptorBindingUpdateUnusedWhilePending");
  if (chain.s0.descriptorBindingPartiallyBound) facts.emplace_back("descriptorBindingPartiallyBound");
  if (chain.s0.descriptorBindingVariableDescriptorCount) facts.emplace_back("descriptorBindingVariableDescriptorCount");
  if (chain.s0.runtimeDescriptorArray) facts.emplace_back("runtimeDescriptorArray");
  if (chain.s0.samplerFilterMinmax) facts.emplace_back("samplerFilterMinmax");
  if (chain.s0.scalarBlockLayout) facts.emplace_back("scalarBlockLayout");
  if (chain.s0.imagelessFramebuffer) facts.emplace_back("imagelessFramebuffer");
  if (chain.s0.uniformBufferStandardLayout) facts.emplace_back("uniformBufferStandardLayout");
  if (chain.s0.shaderSubgroupExtendedTypes) facts.emplace_back("shaderSubgroupExtendedTypes");
  if (chain.s0.separateDepthStencilLayouts) facts.emplace_back("separateDepthStencilLayouts");
  if (chain.s0.hostQueryReset) facts.emplace_back("hostQueryReset");
  if (chain.s0.timelineSemaphore) facts.emplace_back("timelineSemaphore");
  if (chain.s0.bufferDeviceAddress) facts.emplace_back("bufferDeviceAddress");
  if (chain.s0.bufferDeviceAddressCaptureReplay) facts.emplace_back("bufferDeviceAddressCaptureReplay");
  if (chain.s0.bufferDeviceAddressMultiDevice) facts.emplace_back("bufferDeviceAddressMultiDevice");
  if (chain.s0.vulkanMemoryModel) facts.emplace_back("vulkanMemoryModel");
  if (chain.s0.vulkanMemoryModelDeviceScope) facts.emplace_back("vulkanMemoryModelDeviceScope");
  if (chain.s0.vulkanMemoryModelAvailabilityVisibilityChains) facts.emplace_back("vulkanMemoryModelAvailabilityVisibilityChains");
  if (chain.s0.shaderOutputViewportIndex) facts.emplace_back("shaderOutputViewportIndex");
  if (chain.s0.shaderOutputLayer) facts.emplace_back("shaderOutputLayer");
  if (chain.s0.subgroupBroadcastDynamicId) facts.emplace_back("subgroupBroadcastDynamicId");
  if (chain.s1.shaderImageInt64Atomics) facts.emplace_back("shaderImageInt64Atomics");
  if (chain.s1.sparseImageInt64Atomics) facts.emplace_back("sparseImageInt64Atomics");
  if (chain.s2.shaderBufferFloat16Atomics) facts.emplace_back("shaderBufferFloat16Atomics");
  if (chain.s2.shaderBufferFloat16AtomicAdd) facts.emplace_back("shaderBufferFloat16AtomicAdd");
  if (chain.s2.shaderBufferFloat16AtomicMinMax) facts.emplace_back("shaderBufferFloat16AtomicMinMax");
  if (chain.s2.shaderBufferFloat32AtomicMinMax) facts.emplace_back("shaderBufferFloat32AtomicMinMax");
  if (chain.s2.shaderBufferFloat64AtomicMinMax) facts.emplace_back("shaderBufferFloat64AtomicMinMax");
  if (chain.s2.shaderSharedFloat16Atomics) facts.emplace_back("shaderSharedFloat16Atomics");
  if (chain.s2.shaderSharedFloat16AtomicAdd) facts.emplace_back("shaderSharedFloat16AtomicAdd");
  if (chain.s2.shaderSharedFloat16AtomicMinMax) facts.emplace_back("shaderSharedFloat16AtomicMinMax");
  if (chain.s2.shaderSharedFloat32AtomicMinMax) facts.emplace_back("shaderSharedFloat32AtomicMinMax");
  if (chain.s2.shaderSharedFloat64AtomicMinMax) facts.emplace_back("shaderSharedFloat64AtomicMinMax");
  if (chain.s2.shaderImageFloat32AtomicMinMax) facts.emplace_back("shaderImageFloat32AtomicMinMax");
  if (chain.s2.sparseImageFloat32AtomicMinMax) facts.emplace_back("sparseImageFloat32AtomicMinMax");
  if (chain.s3.shaderBufferFloat32Atomics) facts.emplace_back("shaderBufferFloat32Atomics");
  if (chain.s3.shaderBufferFloat32AtomicAdd) facts.emplace_back("shaderBufferFloat32AtomicAdd");
  if (chain.s3.shaderBufferFloat64Atomics) facts.emplace_back("shaderBufferFloat64Atomics");
  if (chain.s3.shaderBufferFloat64AtomicAdd) facts.emplace_back("shaderBufferFloat64AtomicAdd");
  if (chain.s3.shaderSharedFloat32Atomics) facts.emplace_back("shaderSharedFloat32Atomics");
  if (chain.s3.shaderSharedFloat32AtomicAdd) facts.emplace_back("shaderSharedFloat32AtomicAdd");
  if (chain.s3.shaderSharedFloat64Atomics) facts.emplace_back("shaderSharedFloat64Atomics");
  if (chain.s3.shaderSharedFloat64AtomicAdd) facts.emplace_back("shaderSharedFloat64AtomicAdd");
  if (chain.s3.shaderImageFloat32Atomics) facts.emplace_back("shaderImageFloat32Atomics");
  if (chain.s3.shaderImageFloat32AtomicAdd) facts.emplace_back("shaderImageFloat32AtomicAdd");
  if (chain.s3.sparseImageFloat32Atomics) facts.emplace_back("sparseImageFloat32Atomics");
  if (chain.s3.sparseImageFloat32AtomicAdd) facts.emplace_back("sparseImageFloat32AtomicAdd");
  if (chain.s4.shaderFloat16VectorAtomics) facts.emplace_back("shaderFloat16VectorAtomics");
  if (chain.s5.storageBuffer16BitAccess) facts.emplace_back("storageBuffer16BitAccess");
  if (chain.s5.uniformAndStorageBuffer16BitAccess) facts.emplace_back("uniformAndStorageBuffer16BitAccess");
  if (chain.s5.storagePushConstant16) facts.emplace_back("storagePushConstant16");
  if (chain.s5.storageInputOutput16) facts.emplace_back("storageInputOutput16");
  if (chain.s5.multiview) facts.emplace_back("multiview");
  if (chain.s5.multiviewGeometryShader) facts.emplace_back("multiviewGeometryShader");
  if (chain.s5.multiviewTessellationShader) facts.emplace_back("multiviewTessellationShader");
  if (chain.s5.variablePointersStorageBuffer) facts.emplace_back("variablePointersStorageBuffer");
  if (chain.s5.variablePointers) facts.emplace_back("variablePointers");
  if (chain.s5.protectedMemory) facts.emplace_back("protectedMemory");
  if (chain.s5.samplerYcbcrConversion) facts.emplace_back("samplerYcbcrConversion");
  if (chain.s5.shaderDrawParameters) facts.emplace_back("shaderDrawParameters");
  if (chain.s6.shaderSubgroupPartitioned) facts.emplace_back("shaderSubgroupPartitioned");
  if (chain.s7.computeDerivativeGroupQuads) facts.emplace_back("computeDerivativeGroupQuads");
  if (chain.s7.computeDerivativeGroupLinear) facts.emplace_back("computeDerivativeGroupLinear");
  if (chain.s8.imageFootprint) facts.emplace_back("imageFootprint");
  if (chain.s9.rayTracingPipeline) facts.emplace_back("rayTracingPipeline");
  if (chain.s9.rayTracingPipelineShaderGroupHandleCaptureReplay) facts.emplace_back("rayTracingPipelineShaderGroupHandleCaptureReplay");
  if (chain.s9.rayTracingPipelineShaderGroupHandleCaptureReplayMixed) facts.emplace_back("rayTracingPipelineShaderGroupHandleCaptureReplayMixed");
  if (chain.s9.rayTracingPipelineTraceRaysIndirect) facts.emplace_back("rayTracingPipelineTraceRaysIndirect");
  if (chain.s9.rayTraversalPrimitiveCulling) facts.emplace_back("rayTraversalPrimitiveCulling");
  if (chain.s10.rayQuery) facts.emplace_back("rayQuery");
  if (chain.s11.rayTracingMaintenance1) facts.emplace_back("rayTracingMaintenance1");
  if (chain.s11.rayTracingPipelineTraceRaysIndirect2) facts.emplace_back("rayTracingPipelineTraceRaysIndirect2");
  if (chain.s12.rayTracingMotionBlur) facts.emplace_back("rayTracingMotionBlur");
  if (chain.s12.rayTracingMotionBlurPipelineTraceRaysIndirect) facts.emplace_back("rayTracingMotionBlurPipelineTraceRaysIndirect");
  if (chain.s13.transformFeedback) facts.emplace_back("transformFeedback");
  if (chain.s13.geometryStreams) facts.emplace_back("geometryStreams");
  if (chain.s14.fragmentDensityMap) facts.emplace_back("fragmentDensityMap");
  if (chain.s14.fragmentDensityMapDynamic) facts.emplace_back("fragmentDensityMapDynamic");
  if (chain.s14.fragmentDensityMapNonSubsampledImages) facts.emplace_back("fragmentDensityMapNonSubsampledImages");
  if (chain.s15.shadingRateImage) facts.emplace_back("shadingRateImage");
  if (chain.s15.shadingRateCoarseSampleOrder) facts.emplace_back("shadingRateCoarseSampleOrder");
  if (chain.s16.cooperativeMatrix) facts.emplace_back("cooperativeMatrix");
  if (chain.s16.cooperativeMatrixRobustBufferAccess) facts.emplace_back("cooperativeMatrixRobustBufferAccess");
  if (chain.s17.shaderIntegerFunctions2) facts.emplace_back("shaderIntegerFunctions2");
  if (chain.s18.shaderSMBuiltins) facts.emplace_back("shaderSMBuiltins");
  if (chain.s19.fragmentShaderSampleInterlock) facts.emplace_back("fragmentShaderSampleInterlock");
  if (chain.s19.fragmentShaderPixelInterlock) facts.emplace_back("fragmentShaderPixelInterlock");
  if (chain.s19.fragmentShaderShadingRateInterlock) facts.emplace_back("fragmentShaderShadingRateInterlock");
  if (chain.s20.robustImageAccess) facts.emplace_back("robustImageAccess");
  if (chain.s20.inlineUniformBlock) facts.emplace_back("inlineUniformBlock");
  if (chain.s20.descriptorBindingInlineUniformBlockUpdateAfterBind) facts.emplace_back("descriptorBindingInlineUniformBlockUpdateAfterBind");
  if (chain.s20.pipelineCreationCacheControl) facts.emplace_back("pipelineCreationCacheControl");
  if (chain.s20.privateData) facts.emplace_back("privateData");
  if (chain.s20.shaderDemoteToHelperInvocation) facts.emplace_back("shaderDemoteToHelperInvocation");
  if (chain.s20.shaderTerminateInvocation) facts.emplace_back("shaderTerminateInvocation");
  if (chain.s20.subgroupSizeControl) facts.emplace_back("subgroupSizeControl");
  if (chain.s20.computeFullSubgroups) facts.emplace_back("computeFullSubgroups");
  if (chain.s20.synchronization2) facts.emplace_back("synchronization2");
  if (chain.s20.textureCompressionASTC_HDR) facts.emplace_back("textureCompressionASTC_HDR");
  if (chain.s20.shaderZeroInitializeWorkgroupMemory) facts.emplace_back("shaderZeroInitializeWorkgroupMemory");
  if (chain.s20.dynamicRendering) facts.emplace_back("dynamicRendering");
  if (chain.s20.shaderIntegerDotProduct) facts.emplace_back("shaderIntegerDotProduct");
  if (chain.s20.maintenance4) facts.emplace_back("maintenance4");
  if (chain.s21.pipelineFragmentShadingRate) facts.emplace_back("pipelineFragmentShadingRate");
  if (chain.s21.primitiveFragmentShadingRate) facts.emplace_back("primitiveFragmentShadingRate");
  if (chain.s21.attachmentFragmentShadingRate) facts.emplace_back("attachmentFragmentShadingRate");
  if (chain.s22.workgroupMemoryExplicitLayout) facts.emplace_back("workgroupMemoryExplicitLayout");
  if (chain.s22.workgroupMemoryExplicitLayoutScalarBlockLayout) facts.emplace_back("workgroupMemoryExplicitLayoutScalarBlockLayout");
  if (chain.s22.workgroupMemoryExplicitLayout8BitAccess) facts.emplace_back("workgroupMemoryExplicitLayout8BitAccess");
  if (chain.s22.workgroupMemoryExplicitLayout16BitAccess) facts.emplace_back("workgroupMemoryExplicitLayout16BitAccess");
  if (chain.s23.fragmentShaderBarycentric) facts.emplace_back("fragmentShaderBarycentric");
  if (chain.s24.textureSampleWeighted) facts.emplace_back("textureSampleWeighted");
  if (chain.s24.textureBoxFilter) facts.emplace_back("textureBoxFilter");
  if (chain.s24.textureBlockMatch) facts.emplace_back("textureBlockMatch");
  if (chain.s25.textureBlockMatch2) facts.emplace_back("textureBlockMatch2");
  if (chain.s26.shaderCoreBuiltins) facts.emplace_back("shaderCoreBuiltins");
  if (chain.s27.clustercullingShader) facts.emplace_back("clustercullingShader");
  if (chain.s27.multiviewClusterCullingShader) facts.emplace_back("multiviewClusterCullingShader");
  if (chain.s28.rayTracingPositionFetch) facts.emplace_back("rayTracingPositionFetch");
  if (chain.s29.shaderTileImageColorReadAccess) facts.emplace_back("shaderTileImageColorReadAccess");
  if (chain.s29.shaderTileImageDepthReadAccess) facts.emplace_back("shaderTileImageDepthReadAccess");
  if (chain.s29.shaderTileImageStencilReadAccess) facts.emplace_back("shaderTileImageStencilReadAccess");
  if (chain.s30.globalPriorityQuery) facts.emplace_back("globalPriorityQuery");
  if (chain.s30.shaderSubgroupRotate) facts.emplace_back("shaderSubgroupRotate");
  if (chain.s30.shaderSubgroupRotateClustered) facts.emplace_back("shaderSubgroupRotateClustered");
  if (chain.s30.shaderFloatControls2) facts.emplace_back("shaderFloatControls2");
  if (chain.s30.shaderExpectAssume) facts.emplace_back("shaderExpectAssume");
  if (chain.s30.rectangularLines) facts.emplace_back("rectangularLines");
  if (chain.s30.bresenhamLines) facts.emplace_back("bresenhamLines");
  if (chain.s30.smoothLines) facts.emplace_back("smoothLines");
  if (chain.s30.stippledRectangularLines) facts.emplace_back("stippledRectangularLines");
  if (chain.s30.stippledBresenhamLines) facts.emplace_back("stippledBresenhamLines");
  if (chain.s30.stippledSmoothLines) facts.emplace_back("stippledSmoothLines");
  if (chain.s30.vertexAttributeInstanceRateDivisor) facts.emplace_back("vertexAttributeInstanceRateDivisor");
  if (chain.s30.vertexAttributeInstanceRateZeroDivisor) facts.emplace_back("vertexAttributeInstanceRateZeroDivisor");
  if (chain.s30.indexTypeUint8) facts.emplace_back("indexTypeUint8");
  if (chain.s30.dynamicRenderingLocalRead) facts.emplace_back("dynamicRenderingLocalRead");
  if (chain.s30.maintenance5) facts.emplace_back("maintenance5");
  if (chain.s30.maintenance6) facts.emplace_back("maintenance6");
  if (chain.s30.pipelineProtectedAccess) facts.emplace_back("pipelineProtectedAccess");
  if (chain.s30.pipelineRobustness) facts.emplace_back("pipelineRobustness");
  if (chain.s30.hostImageCopy) facts.emplace_back("hostImageCopy");
  if (chain.s30.pushDescriptor) facts.emplace_back("pushDescriptor");
  if (chain.s31.shaderQuadControl) facts.emplace_back("shaderQuadControl");
  if (chain.s32.shaderBFloat16Type) facts.emplace_back("shaderBFloat16Type");
  if (chain.s32.shaderBFloat16DotProduct) facts.emplace_back("shaderBFloat16DotProduct");
  if (chain.s32.shaderBFloat16CooperativeMatrix) facts.emplace_back("shaderBFloat16CooperativeMatrix");
  if (chain.s33.shaderRawAccessChains) facts.emplace_back("shaderRawAccessChains");
  if (chain.s34.shaderReplicatedComposites) facts.emplace_back("shaderReplicatedComposites");
  if (chain.s35.cooperativeMatrixWorkgroupScope) facts.emplace_back("cooperativeMatrixWorkgroupScope");
  if (chain.s35.cooperativeMatrixFlexibleDimensions) facts.emplace_back("cooperativeMatrixFlexibleDimensions");
  if (chain.s35.cooperativeMatrixReductions) facts.emplace_back("cooperativeMatrixReductions");
  if (chain.s35.cooperativeMatrixConversions) facts.emplace_back("cooperativeMatrixConversions");
  if (chain.s35.cooperativeMatrixPerElementOperations) facts.emplace_back("cooperativeMatrixPerElementOperations");
  if (chain.s35.cooperativeMatrixTensorAddressing) facts.emplace_back("cooperativeMatrixTensorAddressing");
  if (chain.s35.cooperativeMatrixBlockLoads) facts.emplace_back("cooperativeMatrixBlockLoads");
  if (chain.s36.spheres) facts.emplace_back("spheres");
  if (chain.s36.linearSweptSpheres) facts.emplace_back("linearSweptSpheres");
  if (chain.s37.clusterAccelerationStructure) facts.emplace_back("clusterAccelerationStructure");
  if (chain.s38.cooperativeVector) facts.emplace_back("cooperativeVector");
  if (chain.s38.cooperativeVectorTraining) facts.emplace_back("cooperativeVectorTraining");
  if (chain.s39.pushConstantBank) facts.emplace_back("pushConstantBank");
  if (chain.s40.tileShading) facts.emplace_back("tileShading");
  if (chain.s40.tileShadingFragmentStage) facts.emplace_back("tileShadingFragmentStage");
  if (chain.s40.tileShadingColorAttachments) facts.emplace_back("tileShadingColorAttachments");
  if (chain.s40.tileShadingDepthAttachments) facts.emplace_back("tileShadingDepthAttachments");
  if (chain.s40.tileShadingStencilAttachments) facts.emplace_back("tileShadingStencilAttachments");
  if (chain.s40.tileShadingInputAttachments) facts.emplace_back("tileShadingInputAttachments");
  if (chain.s40.tileShadingSampledAttachments) facts.emplace_back("tileShadingSampledAttachments");
  if (chain.s40.tileShadingPerTileDraw) facts.emplace_back("tileShadingPerTileDraw");
  if (chain.s40.tileShadingPerTileDispatch) facts.emplace_back("tileShadingPerTileDispatch");
  if (chain.s40.tileShadingDispatchTile) facts.emplace_back("tileShadingDispatchTile");
  if (chain.s40.tileShadingApron) facts.emplace_back("tileShadingApron");
  if (chain.s40.tileShadingAnisotropicApron) facts.emplace_back("tileShadingAnisotropicApron");
  if (chain.s40.tileShadingAtomicOps) facts.emplace_back("tileShadingAtomicOps");
  if (chain.s40.tileShadingImageProcessing) facts.emplace_back("tileShadingImageProcessing");
  if (chain.s41.tensorNonPacked) facts.emplace_back("tensorNonPacked");
  if (chain.s41.shaderTensorAccess) facts.emplace_back("shaderTensorAccess");
  if (chain.s41.shaderStorageTensorArrayDynamicIndexing) facts.emplace_back("shaderStorageTensorArrayDynamicIndexing");
  if (chain.s41.shaderStorageTensorArrayNonUniformIndexing) facts.emplace_back("shaderStorageTensorArrayNonUniformIndexing");
  if (chain.s41.descriptorBindingStorageTensorUpdateAfterBind) facts.emplace_back("descriptorBindingStorageTensorUpdateAfterBind");
  if (chain.s41.tensors) facts.emplace_back("tensors");
  if (chain.s42.shaderFloat8) facts.emplace_back("shaderFloat8");
  if (chain.s42.shaderFloat8CooperativeMatrix) facts.emplace_back("shaderFloat8CooperativeMatrix");
  if (chain.s43.dataGraph) facts.emplace_back("dataGraph");
  if (chain.s43.dataGraphUpdateAfterBind) facts.emplace_back("dataGraphUpdateAfterBind");
  if (chain.s43.dataGraphSpecializationConstants) facts.emplace_back("dataGraphSpecializationConstants");
  if (chain.s43.dataGraphDescriptorBuffer) facts.emplace_back("dataGraphDescriptorBuffer");
  if (chain.s43.dataGraphShaderModule) facts.emplace_back("dataGraphShaderModule");
  if (chain.s44.shaderUntypedPointers) facts.emplace_back("shaderUntypedPointers");
  if (chain.s45.shaderFmaFloat16) facts.emplace_back("shaderFmaFloat16");
  if (chain.s45.shaderFmaFloat32) facts.emplace_back("shaderFmaFloat32");
  if (chain.s45.shaderFmaFloat64) facts.emplace_back("shaderFmaFloat64");
  if (chain.s46.shader64BitIndexing) facts.emplace_back("shader64BitIndexing");
  if (chain.s47.longVector) facts.emplace_back("longVector");
  if (chain.s48.descriptorHeap) facts.emplace_back("descriptorHeap");
  if (chain.s48.descriptorHeapCaptureReplay) facts.emplace_back("descriptorHeapCaptureReplay");
  return facts;
}

struct PropertyChain {
  VkPhysicalDeviceVulkan11Properties s0{};
  VkPhysicalDeviceVulkan12Properties s1{};
  PropertyChain() {
    s0.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_1_1_PROPERTIES;
    s0.pNext = &s1;
    s1.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_1_2_PROPERTIES;
    s1.pNext = nullptr;
  }
  VkBaseOutStructure *head() { return reinterpret_cast<VkBaseOutStructure *>(&s0); }
};

inline std::vector<std::pair<const char *, uint64_t>> propertyFacts(const PropertyChain &chain) {
  return {
    {"deviceUUID[0]", static_cast<uint64_t>(chain.s0.deviceUUID[0])},
    {"deviceUUID[1]", static_cast<uint64_t>(chain.s0.deviceUUID[1])},
    {"deviceUUID[2]", static_cast<uint64_t>(chain.s0.deviceUUID[2])},
    {"deviceUUID[3]", static_cast<uint64_t>(chain.s0.deviceUUID[3])},
    {"deviceUUID[4]", static_cast<uint64_t>(chain.s0.deviceUUID[4])},
    {"deviceUUID[5]", static_cast<uint64_t>(chain.s0.deviceUUID[5])},
    {"deviceUUID[6]", static_cast<uint64_t>(chain.s0.deviceUUID[6])},
    {"deviceUUID[7]", static_cast<uint64_t>(chain.s0.deviceUUID[7])},
    {"deviceUUID[8]", static_cast<uint64_t>(chain.s0.deviceUUID[8])},
    {"deviceUUID[9]", static_cast<uint64_t>(chain.s0.deviceUUID[9])},
    {"deviceUUID[10]", static_cast<uint64_t>(chain.s0.deviceUUID[10])},
    {"deviceUUID[11]", static_cast<uint64_t>(chain.s0.deviceUUID[11])},
    {"deviceUUID[12]", static_cast<uint64_t>(chain.s0.deviceUUID[12])},
    {"deviceUUID[13]", static_cast<uint64_t>(chain.s0.deviceUUID[13])},
    {"deviceUUID[14]", static_cast<uint64_t>(chain.s0.deviceUUID[14])},
    {"deviceUUID[15]", static_cast<uint64_t>(chain.s0.deviceUUID[15])},
    {"driverUUID[0]", static_cast<uint64_t>(chain.s0.driverUUID[0])},
    {"driverUUID[1]", static_cast<uint64_t>(chain.s0.driverUUID[1])},
    {"driverUUID[2]", static_cast<uint64_t>(chain.s0.driverUUID[2])},
    {"driverUUID[3]", static_cast<uint64_t>(chain.s0.driverUUID[3])},
    {"driverUUID[4]", static_cast<uint64_t>(chain.s0.driverUUID[4])},
    {"driverUUID[5]", static_cast<uint64_t>(chain.s0.driverUUID[5])},
    {"driverUUID[6]", static_cast<uint64_t>(chain.s0.driverUUID[6])},
    {"driverUUID[7]", static_cast<uint64_t>(chain.s0.driverUUID[7])},
    {"driverUUID[8]", static_cast<uint64_t>(chain.s0.driverUUID[8])},
    {"driverUUID[9]", static_cast<uint64_t>(chain.s0.driverUUID[9])},
    {"driverUUID[10]", static_cast<uint64_t>(chain.s0.driverUUID[10])},
    {"driverUUID[11]", static_cast<uint64_t>(chain.s0.driverUUID[11])},
    {"driverUUID[12]", static_cast<uint64_t>(chain.s0.driverUUID[12])},
    {"driverUUID[13]", static_cast<uint64_t>(chain.s0.driverUUID[13])},
    {"driverUUID[14]", static_cast<uint64_t>(chain.s0.driverUUID[14])},
    {"driverUUID[15]", static_cast<uint64_t>(chain.s0.driverUUID[15])},
    {"deviceLUID[0]", static_cast<uint64_t>(chain.s0.deviceLUID[0])},
    {"deviceLUID[1]", static_cast<uint64_t>(chain.s0.deviceLUID[1])},
    {"deviceLUID[2]", static_cast<uint64_t>(chain.s0.deviceLUID[2])},
    {"deviceLUID[3]", static_cast<uint64_t>(chain.s0.deviceLUID[3])},
    {"deviceLUID[4]", static_cast<uint64_t>(chain.s0.deviceLUID[4])},
    {"deviceLUID[5]", static_cast<uint64_t>(chain.s0.deviceLUID[5])},
    {"deviceLUID[6]", static_cast<uint64_t>(chain.s0.deviceLUID[6])},
    {"deviceLUID[7]", static_cast<uint64_t>(chain.s0.deviceLUID[7])},
    {"deviceNodeMask", static_cast<uint64_t>(chain.s0.deviceNodeMask)},
    {"deviceLUIDValid", static_cast<uint64_t>(chain.s0.deviceLUIDValid)},
    {"subgroupSize", static_cast<uint64_t>(chain.s0.subgroupSize)},
    {"subgroupSupportedStages", static_cast<uint64_t>(chain.s0.subgroupSupportedStages)},
    {"subgroupSupportedOperations", static_cast<uint64_t>(chain.s0.subgroupSupportedOperations)},
    {"subgroupQuadOperationsInAllStages", static_cast<uint64_t>(chain.s0.subgroupQuadOperationsInAllStages)},
    {"maxMultiviewViewCount", static_cast<uint64_t>(chain.s0.maxMultiviewViewCount)},
    {"maxMultiviewInstanceIndex", static_cast<uint64_t>(chain.s0.maxMultiviewInstanceIndex)},
    {"protectedNoFault", static_cast<uint64_t>(chain.s0.protectedNoFault)},
    {"maxPerSetDescriptors", static_cast<uint64_t>(chain.s0.maxPerSetDescriptors)},
    {"maxMemoryAllocationSize", static_cast<uint64_t>(chain.s0.maxMemoryAllocationSize)},
    {"shaderSignedZeroInfNanPreserveFloat16", static_cast<uint64_t>(chain.s1.shaderSignedZeroInfNanPreserveFloat16)},
    {"shaderSignedZeroInfNanPreserveFloat32", static_cast<uint64_t>(chain.s1.shaderSignedZeroInfNanPreserveFloat32)},
    {"shaderSignedZeroInfNanPreserveFloat64", static_cast<uint64_t>(chain.s1.shaderSignedZeroInfNanPreserveFloat64)},
    {"shaderDenormPreserveFloat16", static_cast<uint64_t>(chain.s1.shaderDenormPreserveFloat16)},
    {"shaderDenormPreserveFloat32", static_cast<uint64_t>(chain.s1.shaderDenormPreserveFloat32)},
    {"shaderDenormPreserveFloat64", static_cast<uint64_t>(chain.s1.shaderDenormPreserveFloat64)},
    {"shaderDenormFlushToZeroFloat16", static_cast<uint64_t>(chain.s1.shaderDenormFlushToZeroFloat16)},
    {"shaderDenormFlushToZeroFloat32", static_cast<uint64_t>(chain.s1.shaderDenormFlushToZeroFloat32)},
    {"shaderDenormFlushToZeroFloat64", static_cast<uint64_t>(chain.s1.shaderDenormFlushToZeroFloat64)},
    {"shaderRoundingModeRTEFloat16", static_cast<uint64_t>(chain.s1.shaderRoundingModeRTEFloat16)},
    {"shaderRoundingModeRTEFloat32", static_cast<uint64_t>(chain.s1.shaderRoundingModeRTEFloat32)},
    {"shaderRoundingModeRTEFloat64", static_cast<uint64_t>(chain.s1.shaderRoundingModeRTEFloat64)},
    {"shaderRoundingModeRTZFloat16", static_cast<uint64_t>(chain.s1.shaderRoundingModeRTZFloat16)},
    {"shaderRoundingModeRTZFloat32", static_cast<uint64_t>(chain.s1.shaderRoundingModeRTZFloat32)},
    {"shaderRoundingModeRTZFloat64", static_cast<uint64_t>(chain.s1.shaderRoundingModeRTZFloat64)},
    {"maxUpdateAfterBindDescriptorsInAllPools", static_cast<uint64_t>(chain.s1.maxUpdateAfterBindDescriptorsInAllPools)},
    {"shaderUniformBufferArrayNonUniformIndexingNative", static_cast<uint64_t>(chain.s1.shaderUniformBufferArrayNonUniformIndexingNative)},
    {"shaderSampledImageArrayNonUniformIndexingNative", static_cast<uint64_t>(chain.s1.shaderSampledImageArrayNonUniformIndexingNative)},
    {"shaderStorageBufferArrayNonUniformIndexingNative", static_cast<uint64_t>(chain.s1.shaderStorageBufferArrayNonUniformIndexingNative)},
    {"shaderStorageImageArrayNonUniformIndexingNative", static_cast<uint64_t>(chain.s1.shaderStorageImageArrayNonUniformIndexingNative)},
    {"shaderInputAttachmentArrayNonUniformIndexingNative", static_cast<uint64_t>(chain.s1.shaderInputAttachmentArrayNonUniformIndexingNative)},
    {"robustBufferAccessUpdateAfterBind", static_cast<uint64_t>(chain.s1.robustBufferAccessUpdateAfterBind)},
    {"quadDivergentImplicitLod", static_cast<uint64_t>(chain.s1.quadDivergentImplicitLod)},
    {"maxPerStageDescriptorUpdateAfterBindSamplers", static_cast<uint64_t>(chain.s1.maxPerStageDescriptorUpdateAfterBindSamplers)},
    {"maxPerStageDescriptorUpdateAfterBindUniformBuffers", static_cast<uint64_t>(chain.s1.maxPerStageDescriptorUpdateAfterBindUniformBuffers)},
    {"maxPerStageDescriptorUpdateAfterBindStorageBuffers", static_cast<uint64_t>(chain.s1.maxPerStageDescriptorUpdateAfterBindStorageBuffers)},
    {"maxPerStageDescriptorUpdateAfterBindSampledImages", static_cast<uint64_t>(chain.s1.maxPerStageDescriptorUpdateAfterBindSampledImages)},
    {"maxPerStageDescriptorUpdateAfterBindStorageImages", static_cast<uint64_t>(chain.s1.maxPerStageDescriptorUpdateAfterBindStorageImages)},
    {"maxPerStageDescriptorUpdateAfterBindInputAttachments", static_cast<uint64_t>(chain.s1.maxPerStageDescriptorUpdateAfterBindInputAttachments)},
    {"maxPerStageUpdateAfterBindResources", static_cast<uint64_t>(chain.s1.maxPerStageUpdateAfterBindResources)},
    {"maxDescriptorSetUpdateAfterBindSamplers", static_cast<uint64_t>(chain.s1.maxDescriptorSetUpdateAfterBindSamplers)},
    {"maxDescriptorSetUpdateAfterBindUniformBuffers", static_cast<uint64_t>(chain.s1.maxDescriptorSetUpdateAfterBindUniformBuffers)},
    {"maxDescriptorSetUpdateAfterBindUniformBuffersDynamic", static_cast<uint64_t>(chain.s1.maxDescriptorSetUpdateAfterBindUniformBuffersDynamic)},
    {"maxDescriptorSetUpdateAfterBindStorageBuffers", static_cast<uint64_t>(chain.s1.maxDescriptorSetUpdateAfterBindStorageBuffers)},
    {"maxDescriptorSetUpdateAfterBindStorageBuffersDynamic", static_cast<uint64_t>(chain.s1.maxDescriptorSetUpdateAfterBindStorageBuffersDynamic)},
    {"maxDescriptorSetUpdateAfterBindSampledImages", static_cast<uint64_t>(chain.s1.maxDescriptorSetUpdateAfterBindSampledImages)},
    {"maxDescriptorSetUpdateAfterBindStorageImages", static_cast<uint64_t>(chain.s1.maxDescriptorSetUpdateAfterBindStorageImages)},
    {"maxDescriptorSetUpdateAfterBindInputAttachments", static_cast<uint64_t>(chain.s1.maxDescriptorSetUpdateAfterBindInputAttachments)},
    {"supportedDepthResolveModes", static_cast<uint64_t>(chain.s1.supportedDepthResolveModes)},
    {"supportedStencilResolveModes", static_cast<uint64_t>(chain.s1.supportedStencilResolveModes)},
    {"independentResolveNone", static_cast<uint64_t>(chain.s1.independentResolveNone)},
    {"independentResolve", static_cast<uint64_t>(chain.s1.independentResolve)},
    {"filterMinmaxSingleComponentFormats", static_cast<uint64_t>(chain.s1.filterMinmaxSingleComponentFormats)},
    {"filterMinmaxImageComponentMapping", static_cast<uint64_t>(chain.s1.filterMinmaxImageComponentMapping)},
    {"maxTimelineSemaphoreValueDifference", static_cast<uint64_t>(chain.s1.maxTimelineSemaphoreValueDifference)},
    {"framebufferIntegerColorSampleCounts", static_cast<uint64_t>(chain.s1.framebufferIntegerColorSampleCounts)},
  };
}

inline std::vector<std::pair<const char *, uint64_t>> limitFacts(const VkPhysicalDeviceLimits &limits) {
  return {
    {"maxImageDimension1D", static_cast<uint64_t>(limits.maxImageDimension1D)},
    {"maxImageDimension2D", static_cast<uint64_t>(limits.maxImageDimension2D)},
    {"maxImageDimension3D", static_cast<uint64_t>(limits.maxImageDimension3D)},
    {"maxImageDimensionCube", static_cast<uint64_t>(limits.maxImageDimensionCube)},
    {"maxImageArrayLayers", static_cast<uint64_t>(limits.maxImageArrayLayers)},
    {"maxTexelBufferElements", static_cast<uint64_t>(limits.maxTexelBufferElements)},
    {"maxUniformBufferRange", static_cast<uint64_t>(limits.maxUniformBufferRange)},
    {"maxStorageBufferRange", static_cast<uint64_t>(limits.maxStorageBufferRange)},
    {"maxPushConstantsSize", static_cast<uint64_t>(limits.maxPushConstantsSize)},
    {"maxMemoryAllocationCount", static_cast<uint64_t>(limits.maxMemoryAllocationCount)},
    {"maxSamplerAllocationCount", static_cast<uint64_t>(limits.maxSamplerAllocationCount)},
    {"bufferImageGranularity", static_cast<uint64_t>(limits.bufferImageGranularity)},
    {"sparseAddressSpaceSize", static_cast<uint64_t>(limits.sparseAddressSpaceSize)},
    {"maxBoundDescriptorSets", static_cast<uint64_t>(limits.maxBoundDescriptorSets)},
    {"maxPerStageDescriptorSamplers", static_cast<uint64_t>(limits.maxPerStageDescriptorSamplers)},
    {"maxPerStageDescriptorUniformBuffers", static_cast<uint64_t>(limits.maxPerStageDescriptorUniformBuffers)},
    {"maxPerStageDescriptorStorageBuffers", static_cast<uint64_t>(limits.maxPerStageDescriptorStorageBuffers)},
    {"maxPerStageDescriptorSampledImages", static_cast<uint64_t>(limits.maxPerStageDescriptorSampledImages)},
    {"maxPerStageDescriptorStorageImages", static_cast<uint64_t>(limits.maxPerStageDescriptorStorageImages)},
    {"maxPerStageDescriptorInputAttachments", static_cast<uint64_t>(limits.maxPerStageDescriptorInputAttachments)},
    {"maxPerStageResources", static_cast<uint64_t>(limits.maxPerStageResources)},
    {"maxDescriptorSetSamplers", static_cast<uint64_t>(limits.maxDescriptorSetSamplers)},
    {"maxDescriptorSetUniformBuffers", static_cast<uint64_t>(limits.maxDescriptorSetUniformBuffers)},
    {"maxDescriptorSetUniformBuffersDynamic", static_cast<uint64_t>(limits.maxDescriptorSetUniformBuffersDynamic)},
    {"maxDescriptorSetStorageBuffers", static_cast<uint64_t>(limits.maxDescriptorSetStorageBuffers)},
    {"maxDescriptorSetStorageBuffersDynamic", static_cast<uint64_t>(limits.maxDescriptorSetStorageBuffersDynamic)},
    {"maxDescriptorSetSampledImages", static_cast<uint64_t>(limits.maxDescriptorSetSampledImages)},
    {"maxDescriptorSetStorageImages", static_cast<uint64_t>(limits.maxDescriptorSetStorageImages)},
    {"maxDescriptorSetInputAttachments", static_cast<uint64_t>(limits.maxDescriptorSetInputAttachments)},
    {"maxVertexInputAttributes", static_cast<uint64_t>(limits.maxVertexInputAttributes)},
    {"maxVertexInputBindings", static_cast<uint64_t>(limits.maxVertexInputBindings)},
    {"maxVertexInputAttributeOffset", static_cast<uint64_t>(limits.maxVertexInputAttributeOffset)},
    {"maxVertexInputBindingStride", static_cast<uint64_t>(limits.maxVertexInputBindingStride)},
    {"maxVertexOutputComponents", static_cast<uint64_t>(limits.maxVertexOutputComponents)},
    {"maxTessellationGenerationLevel", static_cast<uint64_t>(limits.maxTessellationGenerationLevel)},
    {"maxTessellationPatchSize", static_cast<uint64_t>(limits.maxTessellationPatchSize)},
    {"maxTessellationControlPerVertexInputComponents", static_cast<uint64_t>(limits.maxTessellationControlPerVertexInputComponents)},
    {"maxTessellationControlPerVertexOutputComponents", static_cast<uint64_t>(limits.maxTessellationControlPerVertexOutputComponents)},
    {"maxTessellationControlPerPatchOutputComponents", static_cast<uint64_t>(limits.maxTessellationControlPerPatchOutputComponents)},
    {"maxTessellationControlTotalOutputComponents", static_cast<uint64_t>(limits.maxTessellationControlTotalOutputComponents)},
    {"maxTessellationEvaluationInputComponents", static_cast<uint64_t>(limits.maxTessellationEvaluationInputComponents)},
    {"maxTessellationEvaluationOutputComponents", static_cast<uint64_t>(limits.maxTessellationEvaluationOutputComponents)},
    {"maxGeometryShaderInvocations", static_cast<uint64_t>(limits.maxGeometryShaderInvocations)},
    {"maxGeometryInputComponents", static_cast<uint64_t>(limits.maxGeometryInputComponents)},
    {"maxGeometryOutputComponents", static_cast<uint64_t>(limits.maxGeometryOutputComponents)},
    {"maxGeometryOutputVertices", static_cast<uint64_t>(limits.maxGeometryOutputVertices)},
    {"maxGeometryTotalOutputComponents", static_cast<uint64_t>(limits.maxGeometryTotalOutputComponents)},
    {"maxFragmentInputComponents", static_cast<uint64_t>(limits.maxFragmentInputComponents)},
    {"maxFragmentOutputAttachments", static_cast<uint64_t>(limits.maxFragmentOutputAttachments)},
    {"maxFragmentDualSrcAttachments", static_cast<uint64_t>(limits.maxFragmentDualSrcAttachments)},
    {"maxFragmentCombinedOutputResources", static_cast<uint64_t>(limits.maxFragmentCombinedOutputResources)},
    {"maxComputeSharedMemorySize", static_cast<uint64_t>(limits.maxComputeSharedMemorySize)},
    {"maxComputeWorkGroupCount[0]", static_cast<uint64_t>(limits.maxComputeWorkGroupCount[0])},
    {"maxComputeWorkGroupCount[1]", static_cast<uint64_t>(limits.maxComputeWorkGroupCount[1])},
    {"maxComputeWorkGroupCount[2]", static_cast<uint64_t>(limits.maxComputeWorkGroupCount[2])},
    {"maxComputeWorkGroupInvocations", static_cast<uint64_t>(limits.maxComputeWorkGroupInvocations)},
    {"maxComputeWorkGroupSize[0]", static_cast<uint64_t>(limits.maxComputeWorkGroupSize[0])},
    {"maxComputeWorkGroupSize[1]", static_cast<uint64_t>(limits.maxComputeWorkGroupSize[1])},
    {"maxComputeWorkGroupSize[2]", static_cast<uint64_t>(limits.maxComputeWorkGroupSize[2])},
    {"subPixelPrecisionBits", static_cast<uint64_t>(limits.subPixelPrecisionBits)},
    {"subTexelPrecisionBits", static_cast<uint64_t>(limits.subTexelPrecisionBits)},
    {"mipmapPrecisionBits", static_cast<uint64_t>(limits.mipmapPrecisionBits)},
    {"maxDrawIndexedIndexValue", static_cast<uint64_t>(limits.maxDrawIndexedIndexValue)},
    {"maxDrawIndirectCount", static_cast<uint64_t>(limits.maxDrawIndirectCount)},
    {"maxViewports", static_cast<uint64_t>(limits.maxViewports)},
    {"maxViewportDimensions[0]", static_cast<uint64_t>(limits.maxViewportDimensions[0])},
    {"maxViewportDimensions[1]", static_cast<uint64_t>(limits.maxViewportDimensions[1])},
    {"viewportSubPixelBits", static_cast<uint64_t>(limits.viewportSubPixelBits)},
    {"minMemoryMapAlignment", static_cast<uint64_t>(limits.minMemoryMapAlignment)},
    {"minTexelBufferOffsetAlignment", static_cast<uint64_t>(limits.minTexelBufferOffsetAlignment)},
    {"minUniformBufferOffsetAlignment", static_cast<uint64_t>(limits.minUniformBufferOffsetAlignment)},
    {"minStorageBufferOffsetAlignment", static_cast<uint64_t>(limits.minStorageBufferOffsetAlignment)},
    {"minTexelOffset", static_cast<uint64_t>(limits.minTexelOffset)},
    {"maxTexelOffset", static_cast<uint64_t>(limits.maxTexelOffset)},
    {"minTexelGatherOffset", static_cast<uint64_t>(limits.minTexelGatherOffset)},
    {"maxTexelGatherOffset", static_cast<uint64_t>(limits.maxTexelGatherOffset)},
    {"subPixelInterpolationOffsetBits", static_cast<uint64_t>(limits.subPixelInterpolationOffsetBits)},
    {"maxFramebufferWidth", static_cast<uint64_t>(limits.maxFramebufferWidth)},
    {"maxFramebufferHeight", static_cast<uint64_t>(limits.maxFramebufferHeight)},
    {"maxFramebufferLayers", static_cast<uint64_t>(limits.maxFramebufferLayers)},
    {"framebufferColorSampleCounts", static_cast<uint64_t>(limits.framebufferColorSampleCounts)},
    {"framebufferDepthSampleCounts", static_cast<uint64_t>(limits.framebufferDepthSampleCounts)},
    {"framebufferStencilSampleCounts", static_cast<uint64_t>(limits.framebufferStencilSampleCounts)},
    {"framebufferNoAttachmentsSampleCounts", static_cast<uint64_t>(limits.framebufferNoAttachmentsSampleCounts)},
    {"maxColorAttachments", static_cast<uint64_t>(limits.maxColorAttachments)},
    {"sampledImageColorSampleCounts", static_cast<uint64_t>(limits.sampledImageColorSampleCounts)},
    {"sampledImageIntegerSampleCounts", static_cast<uint64_t>(limits.sampledImageIntegerSampleCounts)},
    {"sampledImageDepthSampleCounts", static_cast<uint64_t>(limits.sampledImageDepthSampleCounts)},
    {"sampledImageStencilSampleCounts", static_cast<uint64_t>(limits.sampledImageStencilSampleCounts)},
    {"storageImageSampleCounts", static_cast<uint64_t>(limits.storageImageSampleCounts)},
    {"maxSampleMaskWords", static_cast<uint64_t>(limits.maxSampleMaskWords)},
    {"timestampComputeAndGraphics", static_cast<uint64_t>(limits.timestampComputeAndGraphics)},
    {"maxClipDistances", static_cast<uint64_t>(limits.maxClipDistances)},
    {"maxCullDistances", static_cast<uint64_t>(limits.maxCullDistances)},
    {"maxCombinedClipAndCullDistances", static_cast<uint64_t>(limits.maxCombinedClipAndCullDistances)},
    {"discreteQueuePriorities", static_cast<uint64_t>(limits.discreteQueuePriorities)},
    {"strictLines", static_cast<uint64_t>(limits.strictLines)},
    {"standardSampleLocations", static_cast<uint64_t>(limits.standardSampleLocations)},
    {"optimalBufferCopyOffsetAlignment", static_cast<uint64_t>(limits.optimalBufferCopyOffsetAlignment)},
    {"optimalBufferCopyRowPitchAlignment", static_cast<uint64_t>(limits.optimalBufferCopyRowPitchAlignment)},
    {"nonCoherentAtomSize", static_cast<uint64_t>(limits.nonCoherentAtomSize)},
  };
}

} // namespace gemstone::vulkan::device_facts
