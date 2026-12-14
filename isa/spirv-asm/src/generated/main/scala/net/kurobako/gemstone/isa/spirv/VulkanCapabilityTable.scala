// Generated from the pinned Khronos Vulkan registry. Regenerate with: sbt codegen
package net.kurobako.gemstone.isa.spirv

import javax.annotation.processing.Generated

import net.kurobako.gemstone.collection.*

@Generated(Array("sbt codegen"))
object VulkanCapabilityTable {
  case class Enable(
      requires: Vec[String] = Vec.empty,
      feature: String = "",
      property: String = "",
      propertyValue: Long = 0L
  )

  val versions: Map[String, Int] = Map(
    "VK_VERSION_1_0" -> 4194304,
    "VK_VERSION_1_1" -> 4198400,
    "VK_VERSION_1_2" -> 4202496,
    "VK_VERSION_1_3" -> 4206592,
    "VK_VERSION_1_4" -> 4210688
  )

  def capability(value: Int): Option[Vec[Enable]] = capabilities.get(value)

  def extension(name: String): Option[Vec[Enable]] = extensions.get(name)

  private def capabilityNameValues0: Map[Int, String] =
    Map(
      0 -> "Matrix",
      1 -> "Shader",
      2 -> "Geometry",
      3 -> "Tessellation",
      4 -> "Addresses",
      5 -> "Linkage",
      6 -> "Kernel",
      7 -> "Vector16",
      8 -> "Float16Buffer",
      9 -> "Float16",
      10 -> "Float64",
      11 -> "Int64",
      12 -> "Int64Atomics",
      13 -> "ImageBasic",
      14 -> "ImageReadWrite",
      15 -> "ImageMipmap"
    )

  private def capabilityNameValues1: Map[Int, String] =
    Map(
      17 -> "Pipes",
      18 -> "Groups",
      19 -> "DeviceEnqueue",
      20 -> "LiteralSampler",
      21 -> "AtomicStorage",
      22 -> "Int16",
      23 -> "TessellationPointSize",
      24 -> "GeometryPointSize",
      25 -> "ImageGatherExtended",
      27 -> "StorageImageMultisample",
      28 -> "UniformBufferArrayDynamicIndexing",
      29 -> "SampledImageArrayDynamicIndexing",
      30 -> "StorageBufferArrayDynamicIndexing",
      31 -> "StorageImageArrayDynamicIndexing",
      32 -> "ClipDistance",
      33 -> "CullDistance"
    )

  private def capabilityNameValues2: Map[Int, String] =
    Map(
      34 -> "ImageCubeArray",
      35 -> "SampleRateShading",
      36 -> "ImageRect",
      37 -> "SampledRect",
      38 -> "GenericPointer",
      39 -> "Int8",
      40 -> "InputAttachment",
      41 -> "SparseResidency",
      42 -> "MinLod",
      43 -> "Sampled1D",
      44 -> "Image1D",
      45 -> "SampledCubeArray",
      46 -> "SampledBuffer",
      47 -> "ImageBuffer",
      48 -> "ImageMSArray",
      49 -> "StorageImageExtendedFormats"
    )

  private def capabilityNameValues3: Map[Int, String] =
    Map(
      50 -> "ImageQuery",
      51 -> "DerivativeControl",
      52 -> "InterpolationFunction",
      53 -> "TransformFeedback",
      54 -> "GeometryStreams",
      55 -> "StorageImageReadWithoutFormat",
      56 -> "StorageImageWriteWithoutFormat",
      57 -> "MultiViewport",
      58 -> "SubgroupDispatch",
      59 -> "NamedBarrier",
      60 -> "PipeStorage",
      61 -> "GroupNonUniform",
      62 -> "GroupNonUniformVote",
      63 -> "GroupNonUniformArithmetic",
      64 -> "GroupNonUniformBallot",
      65 -> "GroupNonUniformShuffle"
    )

  private def capabilityNameValues4: Map[Int, String] =
    Map(
      66 -> "GroupNonUniformShuffleRelative",
      67 -> "GroupNonUniformClustered",
      68 -> "GroupNonUniformQuad",
      69 -> "ShaderLayer",
      70 -> "ShaderViewportIndex",
      71 -> "UniformDecoration",
      4165 -> "CoreBuiltinsARM",
      4166 -> "TileImageColorReadAccessEXT",
      4167 -> "TileImageDepthReadAccessEXT",
      4168 -> "TileImageStencilReadAccessEXT",
      4174 -> "TensorsARM",
      4175 -> "StorageTensorArrayDynamicIndexingARM",
      4176 -> "StorageTensorArrayNonUniformIndexingARM",
      4191 -> "GraphARM",
      4201 -> "CooperativeMatrixLayoutsARM",
      4212 -> "Float8EXT"
    )

  private def capabilityNameValues5: Map[Int, String] =
    Map(
      4213 -> "Float8CooperativeMatrixEXT",
      4228 -> "Float6EXT",
      4229 -> "Float4EXT",
      4230 -> "Float8UnsignedE8M0EXT",
      4231 -> "MXInt8EXT",
      4232 -> "BitcastExtractEXT",
      4422 -> "FragmentShadingRateKHR",
      4423 -> "SubgroupBallotKHR",
      4427 -> "DrawParameters",
      4428 -> "WorkgroupMemoryExplicitLayoutKHR",
      4429 -> "WorkgroupMemoryExplicitLayout8BitAccessKHR",
      4430 -> "WorkgroupMemoryExplicitLayout16BitAccessKHR",
      4431 -> "SubgroupVoteKHR",
      4433 -> "StorageBuffer16BitAccess",
      4434 -> "StorageUniform16",
      4435 -> "StoragePushConstant16"
    )

  private def capabilityNameValues6: Map[Int, String] =
    Map(
      4436 -> "StorageInputOutput16",
      4437 -> "DeviceGroup",
      4439 -> "MultiView",
      4441 -> "VariablePointersStorageBuffer",
      4442 -> "VariablePointers",
      4445 -> "AtomicStorageOps",
      4447 -> "SampleMaskPostDepthCoverage",
      4448 -> "StorageBuffer8BitAccess",
      4449 -> "UniformAndStorageBuffer8BitAccess",
      4450 -> "StoragePushConstant8",
      4464 -> "DenormPreserve",
      4465 -> "DenormFlushToZero",
      4466 -> "SignedZeroInfNanPreserve",
      4467 -> "RoundingModeRTE",
      4468 -> "RoundingModeRTZ",
      4471 -> "RayQueryProvisionalKHR"
    )

  private def capabilityNameValues7: Map[Int, String] =
    Map(
      4472 -> "RayQueryKHR",
      4473 -> "UntypedPointersKHR",
      4478 -> "RayTraversalPrimitiveCullingKHR",
      4479 -> "RayTracingKHR",
      4484 -> "TextureSampleWeightedQCOM",
      4485 -> "TextureBoxFilterQCOM",
      4486 -> "TextureBlockMatchQCOM",
      4495 -> "TileShadingQCOM",
      4496 -> "CooperativeMatrixConversionQCOM",
      4498 -> "TextureBlockMatch2QCOM",
      4539 -> "MultipleWaitQueuesQCOM",
      4543 -> "ImageGatherLinearQCOM",
      4544 -> "ImageGatherExtendedModesQCOM",
      5008 -> "Float16ImageAMD",
      5009 -> "ImageGatherBiasLodAMD",
      5010 -> "FragmentMaskAMD"
    )

  private def capabilityNameValues8: Map[Int, String] =
    Map(
      5013 -> "StencilExportEXT",
      5015 -> "ImageReadWriteLodAMD",
      5016 -> "Int64ImageEXT",
      5055 -> "ShaderClockKHR",
      5067 -> "ShaderEnqueueAMDX",
      5087 -> "QuadControlKHR",
      5112 -> "Int4TypeINTEL",
      5114 -> "Int4CooperativeMatrixINTEL",
      5116 -> "BFloat16TypeKHR",
      5117 -> "BFloat16DotProductKHR",
      5118 -> "BFloat16CooperativeMatrixKHR",
      5120 -> "AbortKHR",
      5128 -> "DescriptorHeapEXT",
      5146 -> "ConstantDataKHR",
      5156 -> "PoisonFreezeKHR",
      5181 -> "WeakLinkageAMD"
    )

  private def capabilityNameValues9: Map[Int, String] =
    Map(
      5249 -> "SampleMaskOverrideCoverageNV",
      5251 -> "GeometryShaderPassthroughNV",
      5254 -> "ShaderViewportIndexLayerEXT",
      5255 -> "ShaderViewportMaskNV",
      5259 -> "ShaderStereoViewNV",
      5260 -> "PerViewAttributesNV",
      5265 -> "FragmentFullyCoveredEXT",
      5266 -> "MeshShadingNV",
      5282 -> "ImageFootprintNV",
      5283 -> "MeshShadingEXT",
      5284 -> "FragmentBarycentricKHR",
      5288 -> "ComputeDerivativeGroupQuadsKHR",
      5291 -> "FragmentDensityEXT",
      5297 -> "GroupNonUniformPartitionedEXT",
      5301 -> "ShaderNonUniform",
      5302 -> "RuntimeDescriptorArray"
    )

  private def capabilityNameValues10: Map[Int, String] =
    Map(
      5303 -> "InputAttachmentArrayDynamicIndexing",
      5304 -> "UniformTexelBufferArrayDynamicIndexing",
      5305 -> "StorageTexelBufferArrayDynamicIndexing",
      5306 -> "UniformBufferArrayNonUniformIndexing",
      5307 -> "SampledImageArrayNonUniformIndexing",
      5308 -> "StorageBufferArrayNonUniformIndexing",
      5309 -> "StorageImageArrayNonUniformIndexing",
      5310 -> "InputAttachmentArrayNonUniformIndexing",
      5311 -> "UniformTexelBufferArrayNonUniformIndexing",
      5312 -> "StorageTexelBufferArrayNonUniformIndexing",
      5336 -> "RayTracingPositionFetchKHR",
      5340 -> "RayTracingNV",
      5341 -> "RayTracingMotionBlurNV",
      5345 -> "VulkanMemoryModel",
      5346 -> "VulkanMemoryModelDeviceScope",
      5347 -> "PhysicalStorageBufferAddresses"
    )

  private def capabilityNameValues11: Map[Int, String] =
    Map(
      5350 -> "ComputeDerivativeGroupLinearKHR",
      5353 -> "RayTracingProvisionalKHR",
      5357 -> "CooperativeMatrixNV",
      5363 -> "FragmentShaderSampleInterlockEXT",
      5372 -> "FragmentShaderShadingRateInterlockEXT",
      5373 -> "ShaderSMBuiltinsNV",
      5378 -> "FragmentShaderPixelInterlockEXT",
      5379 -> "DemoteToHelperInvocation",
      5380 -> "DisplacementMicromapNV",
      5381 -> "RayTracingOpacityMicromapEXT",
      5383 -> "ShaderInvocationReorderNV",
      5388 -> "ShaderInvocationReorderEXT",
      5390 -> "BindlessTextureNV",
      5391 -> "RayQueryPositionFetchKHR",
      5394 -> "CooperativeVectorNV",
      5404 -> "AtomicFloat16VectorNV"
    )

  private def capabilityNameValues12: Map[Int, String] =
    Map(
      5409 -> "RayTracingDisplacementMicromapNV",
      5414 -> "RawAccessChainsNV",
      5418 -> "RayTracingSpheresGeometryNV",
      5419 -> "RayTracingLinearSweptSpheresGeometryNV",
      5423 -> "PushConstantBanksNV",
      5425 -> "LongVectorEXT",
      5426 -> "Shader64BitIndexingEXT",
      5430 -> "CooperativeMatrixReductionsNV",
      5431 -> "CooperativeMatrixConversionsNV",
      5432 -> "CooperativeMatrixPerElementOperationsNV",
      5433 -> "CooperativeMatrixTensorAddressingNV",
      5434 -> "CooperativeMatrixBlockLoadsNV",
      5435 -> "CooperativeVectorTrainingNV",
      5437 -> "RayTracingClusterAccelerationStructureNV",
      5439 -> "TensorAddressingNV",
      5447 -> "CooperativeMatrixDecodeVectorNV"
    )

  private def capabilityNameValues13: Map[Int, String] =
    Map(
      5568 -> "SubgroupShuffleINTEL",
      5569 -> "SubgroupBufferBlockIOINTEL",
      5570 -> "SubgroupImageBlockIOINTEL",
      5579 -> "SubgroupImageMediaBlockIOINTEL",
      5582 -> "RoundToInfinityINTEL",
      5583 -> "FloatingPointModeINTEL",
      5584 -> "IntegerFunctions2INTEL",
      5603 -> "FunctionPointersINTEL",
      5604 -> "IndirectReferencesINTEL",
      5606 -> "AsmINTEL",
      5612 -> "AtomicFloat32MinMaxEXT",
      5613 -> "AtomicFloat64MinMaxEXT",
      5616 -> "AtomicFloat16MinMaxEXT",
      5617 -> "VectorComputeINTEL",
      5619 -> "VectorAnyINTEL",
      5629 -> "ExpectAssumeKHR"
    )

  private def capabilityNameValues14: Map[Int, String] =
    Map(
      5696 -> "SubgroupAvcMotionEstimationINTEL",
      5697 -> "SubgroupAvcMotionEstimationIntraINTEL",
      5698 -> "SubgroupAvcMotionEstimationChromaINTEL",
      5817 -> "VariableLengthArrayINTEL",
      5821 -> "FunctionFloatControlINTEL",
      5824 -> "FPGAMemoryAttributesALTERA",
      5837 -> "FPFastMathModeINTEL",
      5844 -> "ArbitraryPrecisionIntegersALTERA",
      5845 -> "ArbitraryPrecisionFloatingPointALTERA",
      5886 -> "UnstructuredLoopControlsINTEL",
      5888 -> "FPGALoopControlsALTERA",
      5892 -> "KernelAttributesINTEL",
      5897 -> "FPGAKernelAttributesINTEL",
      5898 -> "FPGAMemoryAccessesALTERA",
      5904 -> "FPGAClusterAttributesALTERA",
      5906 -> "LoopFuseALTERA"
    )

  private def capabilityNameValues15: Map[Int, String] =
    Map(
      5908 -> "FPGADSPControlALTERA",
      5910 -> "MemoryAccessAliasingINTEL",
      5916 -> "FPGAInvocationPipeliningAttributesALTERA",
      5920 -> "FPGABufferLocationALTERA",
      5922 -> "ArbitraryPrecisionFixedPointALTERA",
      5935 -> "USMStorageClassesALTERA",
      5939 -> "RuntimeAlignedAttributeALTERA",
      5943 -> "IOPipesALTERA",
      5945 -> "BlockingPipesALTERA",
      5948 -> "FPGARegALTERA",
      6016 -> "DotProductInputAll",
      6017 -> "DotProductInput4x8Bit",
      6018 -> "DotProductInput4x8BitPacked",
      6019 -> "DotProduct",
      6020 -> "RayCullMaskKHR",
      6022 -> "CooperativeMatrixKHR"
    )

  private def capabilityNameValues16: Map[Int, String] =
    Map(
      6024 -> "ReplicatedCompositesEXT",
      6025 -> "BitInstructions",
      6026 -> "GroupNonUniformRotateKHR",
      6029 -> "FloatControls2",
      6030 -> "FMAKHR",
      6032 -> "RayTracingOpacityMicromapExecutionModeKHR",
      6033 -> "AtomicFloat32AddEXT",
      6034 -> "AtomicFloat64AddEXT",
      6089 -> "LongCompositesINTEL",
      6094 -> "OptNoneEXT",
      6095 -> "AtomicFloat16AddEXT",
      6114 -> "DebugInfoModuleINTEL",
      6115 -> "BFloat16ConversionINTEL",
      6141 -> "SplitBarrierEXT",
      6144 -> "ArithmeticFenceEXT",
      6150 -> "FPGAClusterAttributesV2ALTERA"
    )

  private def capabilityNameValues17: Map[Int, String] =
    Map(
      6161 -> "FPGAKernelAttributesv2INTEL",
      6162 -> "TaskSequenceALTERA",
      6169 -> "FPMaxErrorINTEL",
      6171 -> "FPGALatencyControlALTERA",
      6174 -> "FPGAArgumentInterfacesALTERA",
      6187 -> "GlobalVariableHostAccessINTEL",
      6189 -> "GlobalVariableFPGADecorationsALTERA",
      6220 -> "SubgroupBufferPrefetchINTEL",
      6228 -> "Subgroup2DBlockIOINTEL",
      6229 -> "Subgroup2DBlockTransformINTEL",
      6230 -> "Subgroup2DBlockTransposeINTEL",
      6236 -> "SubgroupMatrixMultiplyAccumulateINTEL",
      6241 -> "TernaryBitwiseFunctionINTEL",
      6243 -> "UntypedVariableLengthArrayINTEL",
      6245 -> "SpecConditionalINTEL",
      6246 -> "FunctionVariantsINTEL"
    )

  private def capabilityNameValues18: Map[Int, String] =
    Map(
      6257 -> "PredicatedIOINTEL",
      6265 -> "RoundedDivideSqrtINTEL",
      6400 -> "GroupUniformArithmeticKHR",
      6425 -> "TensorFloat32RoundingINTEL",
      6427 -> "MaskedGatherScatterINTEL",
      6441 -> "CacheControlsINTEL",
      6460 -> "RegisterLimitsINTEL",
      6528 -> "BindlessImagesINTEL",
      6912 -> "DotProductFloat16AccFloat32VALVE",
      6913 -> "DotProductFloat16AccFloat16VALVE",
      6914 -> "DotProductBFloat16AccVALVE",
      6915 -> "DotProductFloat8AccFloat32VALVE",
      7041 -> "IntrinsicSAMSUNG"
    )

  private val capabilityNameValues: Map[Int, String] =
    capabilityNameValues0 ++ capabilityNameValues1 ++ capabilityNameValues2 ++ capabilityNameValues3 ++ capabilityNameValues4 ++ capabilityNameValues5 ++ capabilityNameValues6 ++ capabilityNameValues7 ++ capabilityNameValues8 ++ capabilityNameValues9 ++ capabilityNameValues10 ++ capabilityNameValues11 ++ capabilityNameValues12 ++ capabilityNameValues13 ++ capabilityNameValues14 ++ capabilityNameValues15 ++ capabilityNameValues16 ++ capabilityNameValues17 ++ capabilityNameValues18

  val capabilityNames: Map[Int, String] = capabilityNameValues

  private def capabilityValues0: Map[Int, Vec[Enable]] =
    Map(
      6095 -> Vec(
        Enable(requires = Vec("VK_EXT_shader_atomic_float2"), feature = "shaderBufferFloat16AtomicAdd"),
        Enable(requires = Vec("VK_EXT_shader_atomic_float2"), feature = "shaderSharedFloat16AtomicAdd")
      ),
      5616 -> Vec(
        Enable(requires = Vec("VK_EXT_shader_atomic_float2"), feature = "shaderBufferFloat16AtomicMinMax"),
        Enable(requires = Vec("VK_EXT_shader_atomic_float2"), feature = "shaderSharedFloat16AtomicMinMax")
      ),
      5404 -> Vec(Enable(requires = Vec("VK_NV_shader_atomic_float16_vector"), feature = "shaderFloat16VectorAtomics")),
      6033 -> Vec(
        Enable(requires = Vec("VK_EXT_shader_atomic_float"), feature = "shaderBufferFloat32AtomicAdd"),
        Enable(requires = Vec("VK_EXT_shader_atomic_float"), feature = "shaderSharedFloat32AtomicAdd"),
        Enable(requires = Vec("VK_EXT_shader_atomic_float"), feature = "shaderImageFloat32AtomicAdd")
      ),
      5612 -> Vec(
        Enable(requires = Vec("VK_EXT_shader_atomic_float2"), feature = "shaderBufferFloat32AtomicMinMax"),
        Enable(requires = Vec("VK_EXT_shader_atomic_float2"), feature = "shaderSharedFloat32AtomicMinMax"),
        Enable(requires = Vec("VK_EXT_shader_atomic_float2"), feature = "shaderImageFloat32AtomicMinMax")
      ),
      6034 -> Vec(
        Enable(requires = Vec("VK_EXT_shader_atomic_float"), feature = "shaderBufferFloat64AtomicAdd"),
        Enable(requires = Vec("VK_EXT_shader_atomic_float"), feature = "shaderSharedFloat64AtomicAdd")
      ),
      5613 -> Vec(
        Enable(requires = Vec("VK_EXT_shader_atomic_float2"), feature = "shaderBufferFloat64AtomicMinMax"),
        Enable(requires = Vec("VK_EXT_shader_atomic_float2"), feature = "shaderSharedFloat64AtomicMinMax")
      ),
      5118 -> Vec(Enable(requires = Vec("VK_KHR_shader_bfloat16"), feature = "shaderBFloat16CooperativeMatrix")),
      5117 -> Vec(Enable(requires = Vec("VK_KHR_shader_bfloat16"), feature = "shaderBFloat16DotProduct")),
      5116 -> Vec(Enable(requires = Vec("VK_KHR_shader_bfloat16"), feature = "shaderBFloat16Type")),
      32 -> Vec(Enable(requires = Vec("VK_VERSION_1_0"), feature = "shaderClipDistance")),
      5350 -> Vec(
        Enable(requires = Vec("VK_KHR_compute_shader_derivatives"), feature = "computeDerivativeGroupLinear"),
        Enable(requires = Vec("VK_NV_compute_shader_derivatives"), feature = "computeDerivativeGroupLinear")
      ),
      5288 -> Vec(
        Enable(requires = Vec("VK_KHR_compute_shader_derivatives"), feature = "computeDerivativeGroupQuads"),
        Enable(requires = Vec("VK_NV_compute_shader_derivatives"), feature = "computeDerivativeGroupQuads")
      ),
      5434 -> Vec(Enable(requires = Vec("VK_NV_cooperative_matrix2"), feature = "cooperativeMatrixBlockLoads")),
      5431 -> Vec(Enable(requires = Vec("VK_NV_cooperative_matrix2"), feature = "cooperativeMatrixConversions")),
      6022 -> Vec(Enable(requires = Vec("VK_KHR_cooperative_matrix"), feature = "cooperativeMatrix"))
    )

  private def capabilityValues1: Map[Int, Vec[Enable]] =
    Map(
      5357 -> Vec(Enable(requires = Vec("VK_NV_cooperative_matrix"), feature = "cooperativeMatrix")),
      5432 -> Vec(Enable(
        requires = Vec("VK_NV_cooperative_matrix2"),
        feature = "cooperativeMatrixPerElementOperations"
      )),
      5430 -> Vec(Enable(requires = Vec("VK_NV_cooperative_matrix2"), feature = "cooperativeMatrixReductions")),
      5433 -> Vec(Enable(requires = Vec("VK_NV_cooperative_matrix2"), feature = "cooperativeMatrixTensorAddressing")),
      5394 -> Vec(Enable(requires = Vec("VK_NV_cooperative_vector"), feature = "cooperativeVector")),
      5435 -> Vec(Enable(requires = Vec("VK_NV_cooperative_vector"), feature = "cooperativeVectorTraining")),
      4165 -> Vec(Enable(requires = Vec("VK_ARM_shader_core_builtins"), feature = "shaderCoreBuiltins")),
      33 -> Vec(Enable(requires = Vec("VK_VERSION_1_0"), feature = "shaderCullDistance")),
      5379 -> Vec(
        Enable(
          requires = Vec("VK_VERSION_1_3", "VK_EXT_shader_demote_to_helper_invocation"),
          feature = "shaderDemoteToHelperInvocation"
        ),
        Enable(requires = Vec("VK_EXT_shader_demote_to_helper_invocation"), feature = "shaderDemoteToHelperInvocation")
      ),
      4465 -> Vec(
        Enable(
          requires = Vec("VK_VERSION_1_2", "VK_KHR_shader_float_controls"),
          property = "shaderDenormFlushToZeroFloat16",
          propertyValue = 1L
        ),
        Enable(
          requires = Vec("VK_VERSION_1_2", "VK_KHR_shader_float_controls"),
          property = "shaderDenormFlushToZeroFloat32",
          propertyValue = 1L
        ),
        Enable(
          requires = Vec("VK_VERSION_1_2", "VK_KHR_shader_float_controls"),
          property = "shaderDenormFlushToZeroFloat64",
          propertyValue = 1L
        )
      ),
      4464 -> Vec(
        Enable(
          requires = Vec("VK_VERSION_1_2", "VK_KHR_shader_float_controls"),
          property = "shaderDenormPreserveFloat16",
          propertyValue = 1L
        ),
        Enable(
          requires = Vec("VK_VERSION_1_2", "VK_KHR_shader_float_controls"),
          property = "shaderDenormPreserveFloat32",
          propertyValue = 1L
        ),
        Enable(
          requires = Vec("VK_VERSION_1_2", "VK_KHR_shader_float_controls"),
          property = "shaderDenormPreserveFloat64",
          propertyValue = 1L
        )
      ),
      51 -> Vec(Enable(requires = Vec("VK_VERSION_1_0"))),
      5128 -> Vec(Enable(requires = Vec("VK_EXT_descriptor_heap"), feature = "descriptorHeap")),
      4437 -> Vec(Enable(requires = Vec("VK_VERSION_1_1")), Enable(requires = Vec("VK_KHR_device_group"))),
      6019 -> Vec(
        Enable(
          requires = Vec("VK_VERSION_1_3", "VK_KHR_shader_integer_dot_product"),
          feature = "shaderIntegerDotProduct"
        ),
        Enable(requires = Vec("VK_KHR_shader_integer_dot_product"), feature = "shaderIntegerDotProduct")
      ),
      6017 -> Vec(
        Enable(
          requires = Vec("VK_VERSION_1_3", "VK_KHR_shader_integer_dot_product"),
          feature = "shaderIntegerDotProduct"
        ),
        Enable(requires = Vec("VK_KHR_shader_integer_dot_product"), feature = "shaderIntegerDotProduct")
      )
    )

  private def capabilityValues2: Map[Int, Vec[Enable]] =
    Map(
      6018 -> Vec(
        Enable(
          requires = Vec("VK_VERSION_1_3", "VK_KHR_shader_integer_dot_product"),
          feature = "shaderIntegerDotProduct"
        ),
        Enable(requires = Vec("VK_KHR_shader_integer_dot_product"), feature = "shaderIntegerDotProduct")
      ),
      6016 -> Vec(
        Enable(
          requires = Vec("VK_VERSION_1_3", "VK_KHR_shader_integer_dot_product"),
          feature = "shaderIntegerDotProduct"
        ),
        Enable(requires = Vec("VK_KHR_shader_integer_dot_product"), feature = "shaderIntegerDotProduct")
      ),
      4427 -> Vec(
        Enable(requires = Vec("VK_VERSION_1_2"), feature = "shaderDrawParameters"),
        Enable(requires = Vec("VK_VERSION_1_1"), feature = "shaderDrawParameters"),
        Enable(requires = Vec("VK_KHR_shader_draw_parameters"))
      ),
      5629 -> Vec(
        Enable(requires = Vec("VK_VERSION_1_4", "VK_KHR_shader_expect_assume"), feature = "shaderExpectAssume"),
        Enable(requires = Vec("VK_KHR_shader_expect_assume"), feature = "shaderExpectAssume")
      ),
      6030 -> Vec(
        Enable(requires = Vec("VK_KHR_shader_fma"), feature = "shaderFmaFloat16"),
        Enable(requires = Vec("VK_KHR_shader_fma"), feature = "shaderFmaFloat32"),
        Enable(requires = Vec("VK_KHR_shader_fma"), feature = "shaderFmaFloat64")
      ),
      9 -> Vec(
        Enable(requires = Vec("VK_VERSION_1_2", "VK_KHR_shader_float16_int8"), feature = "shaderFloat16"),
        Enable(requires = Vec("VK_AMD_gpu_shader_half_float"))
      ),
      10 -> Vec(Enable(requires = Vec("VK_VERSION_1_0"), feature = "shaderFloat64")),
      4213 -> Vec(Enable(requires = Vec("VK_EXT_shader_float8"), feature = "shaderFloat8CooperativeMatrix")),
      4212 -> Vec(Enable(requires = Vec("VK_EXT_shader_float8"), feature = "shaderFloat8")),
      6029 -> Vec(
        Enable(requires = Vec("VK_VERSION_1_4", "VK_KHR_shader_float_controls2"), feature = "shaderFloatControls2"),
        Enable(requires = Vec("VK_KHR_shader_float_controls2"), feature = "shaderFloatControls2")
      ),
      5284 -> Vec(
        Enable(requires = Vec("VK_KHR_fragment_shader_barycentric"), feature = "fragmentShaderBarycentric"),
        Enable(requires = Vec("VK_NV_fragment_shader_barycentric"), feature = "fragmentShaderBarycentric")
      ),
      5291 -> Vec(
        Enable(requires = Vec("VK_EXT_fragment_density_map"), feature = "fragmentDensityMap"),
        Enable(requires = Vec("VK_NV_shading_rate_image"), feature = "shadingRateImage")
      ),
      5265 -> Vec(Enable(requires = Vec("VK_EXT_conservative_rasterization"))),
      5010 -> Vec(Enable(requires = Vec("VK_AMD_shader_fragment_mask"))),
      5378 -> Vec(Enable(requires = Vec("VK_EXT_fragment_shader_interlock"), feature = "fragmentShaderPixelInterlock")),
      5363 -> Vec(Enable(requires = Vec("VK_EXT_fragment_shader_interlock"), feature = "fragmentShaderSampleInterlock"))
    )

  private def capabilityValues3: Map[Int, Vec[Enable]] =
    Map(
      5372 -> Vec(
        Enable(requires = Vec("VK_EXT_fragment_shader_interlock"), feature = "fragmentShaderShadingRateInterlock"),
        Enable(requires = Vec("VK_NV_shading_rate_image"), feature = "shadingRateImage")
      ),
      4422 -> Vec(
        Enable(requires = Vec("VK_KHR_fragment_shading_rate"), feature = "pipelineFragmentShadingRate"),
        Enable(requires = Vec("VK_KHR_fragment_shading_rate"), feature = "primitiveFragmentShadingRate"),
        Enable(requires = Vec("VK_KHR_fragment_shading_rate"), feature = "attachmentFragmentShadingRate")
      ),
      2 -> Vec(Enable(requires = Vec("VK_VERSION_1_0"), feature = "geometryShader")),
      24 -> Vec(Enable(requires = Vec("VK_VERSION_1_0"), feature = "shaderTessellationAndGeometryPointSize")),
      5251 -> Vec(Enable(requires = Vec("VK_NV_geometry_shader_passthrough"))),
      54 -> Vec(Enable(requires = Vec("VK_EXT_transform_feedback"), feature = "geometryStreams")),
      4191 -> Vec(Enable(requires = Vec("VK_ARM_data_graph"), feature = "dataGraph")),
      61 -> Vec(Enable(requires = Vec("VK_VERSION_1_1"), property = "subgroupSupportedOperations", propertyValue = 1L)),
      63 -> Vec(Enable(requires = Vec("VK_VERSION_1_1"), property = "subgroupSupportedOperations", propertyValue = 4L)),
      64 -> Vec(Enable(requires = Vec("VK_VERSION_1_1"), property = "subgroupSupportedOperations", propertyValue = 8L)),
      67 -> Vec(Enable(
        requires = Vec("VK_VERSION_1_1"),
        property = "subgroupSupportedOperations",
        propertyValue = 64L
      )),
      5297 -> Vec(
        Enable(requires = Vec("VK_EXT_shader_subgroup_partitioned"), feature = "shaderSubgroupPartitioned"),
        Enable(
          requires = Vec("VK_NV_shader_subgroup_partitioned"),
          property = "subgroupSupportedOperations",
          propertyValue = 256L
        )
      ),
      68 -> Vec(Enable(
        requires = Vec("VK_VERSION_1_1"),
        property = "subgroupSupportedOperations",
        propertyValue = 128L
      )),
      6026 -> Vec(
        Enable(requires = Vec("VK_VERSION_1_4", "VK_KHR_shader_subgroup_rotate"), feature = "shaderSubgroupRotate"),
        Enable(requires = Vec("VK_KHR_shader_subgroup_rotate"), feature = "shaderSubgroupRotate")
      ),
      65 -> Vec(Enable(
        requires = Vec("VK_VERSION_1_1"),
        property = "subgroupSupportedOperations",
        propertyValue = 16L
      )),
      66 -> Vec(Enable(requires = Vec("VK_VERSION_1_1"), property = "subgroupSupportedOperations", propertyValue = 32L))
    )

  private def capabilityValues4: Map[Int, Vec[Enable]] =
    Map(
      62 -> Vec(Enable(requires = Vec("VK_VERSION_1_1"), property = "subgroupSupportedOperations", propertyValue = 2L)),
      44 -> Vec(Enable(requires = Vec("VK_VERSION_1_0"))),
      47 -> Vec(Enable(requires = Vec("VK_VERSION_1_0"))),
      34 -> Vec(Enable(requires = Vec("VK_VERSION_1_0"), feature = "imageCubeArray")),
      5282 -> Vec(Enable(requires = Vec("VK_NV_shader_image_footprint"), feature = "imageFootprint")),
      5009 -> Vec(Enable(requires = Vec("VK_AMD_texture_gather_bias_lod"))),
      25 -> Vec(Enable(requires = Vec("VK_VERSION_1_0"), feature = "shaderImageGatherExtended")),
      48 -> Vec(Enable(requires = Vec("VK_VERSION_1_0"), feature = "shaderStorageImageMultisample")),
      50 -> Vec(Enable(requires = Vec("VK_VERSION_1_0"))),
      5015 -> Vec(Enable(requires = Vec("VK_AMD_shader_image_load_store_lod"))),
      40 -> Vec(Enable(requires = Vec("VK_VERSION_1_0"))),
      5303 -> Vec(Enable(
        requires = Vec("VK_VERSION_1_2", "VK_EXT_descriptor_indexing"),
        feature = "shaderInputAttachmentArrayDynamicIndexing"
      )),
      5310 -> Vec(Enable(
        requires = Vec("VK_VERSION_1_2", "VK_EXT_descriptor_indexing"),
        feature = "shaderInputAttachmentArrayNonUniformIndexing"
      )),
      22 -> Vec(Enable(requires = Vec("VK_VERSION_1_0"), feature = "shaderInt16")),
      11 -> Vec(Enable(requires = Vec("VK_VERSION_1_0"), feature = "shaderInt64")),
      12 -> Vec(
        Enable(requires = Vec("VK_VERSION_1_2", "VK_KHR_shader_atomic_int64"), feature = "shaderBufferInt64Atomics"),
        Enable(requires = Vec("VK_VERSION_1_2", "VK_KHR_shader_atomic_int64"), feature = "shaderSharedInt64Atomics"),
        Enable(requires = Vec("VK_EXT_shader_image_atomic_int64"), feature = "shaderImageInt64Atomics")
      )
    )

  private def capabilityValues5: Map[Int, Vec[Enable]] =
    Map(
      5016 -> Vec(Enable(requires = Vec("VK_EXT_shader_image_atomic_int64"), feature = "shaderImageInt64Atomics")),
      39 -> Vec(Enable(requires = Vec("VK_VERSION_1_2", "VK_KHR_shader_float16_int8"), feature = "shaderInt8")),
      5584 -> Vec(Enable(requires = Vec("VK_INTEL_shader_integer_functions2"), feature = "shaderIntegerFunctions2")),
      52 -> Vec(Enable(requires = Vec("VK_VERSION_1_0"), feature = "sampleRateShading")),
      5425 -> Vec(Enable(requires = Vec("VK_EXT_shader_long_vector"), feature = "longVector")),
      0 -> Vec(Enable(requires = Vec("VK_VERSION_1_0"))),
      5283 -> Vec(Enable(requires = Vec("VK_EXT_mesh_shader"))),
      5266 -> Vec(Enable(requires = Vec("VK_NV_mesh_shader"))),
      42 -> Vec(Enable(requires = Vec("VK_VERSION_1_0"), feature = "shaderResourceMinLod")),
      4439 -> Vec(
        Enable(requires = Vec("VK_VERSION_1_2"), feature = "multiview"),
        Enable(requires = Vec("VK_KHR_multiview"), feature = "multiview")
      ),
      57 -> Vec(Enable(requires = Vec("VK_VERSION_1_0"), feature = "multiViewport")),
      5260 -> Vec(Enable(requires = Vec("VK_NVX_multiview_per_view_attributes"))),
      5347 -> Vec(
        Enable(requires = Vec("VK_VERSION_1_2", "VK_KHR_buffer_device_address"), feature = "bufferDeviceAddress"),
        Enable(requires = Vec("VK_EXT_buffer_device_address"), feature = "bufferDeviceAddress")
      ),
      5423 -> Vec(Enable(requires = Vec("VK_NV_push_constant_bank"), feature = "pushConstantBank")),
      5087 -> Vec(Enable(requires = Vec("VK_KHR_shader_quad_control"), feature = "shaderQuadControl")),
      5414 -> Vec(Enable(requires = Vec("VK_NV_raw_access_chains"), feature = "shaderRawAccessChains"))
    )

  private def capabilityValues6: Map[Int, Vec[Enable]] =
    Map(
      6020 -> Vec(Enable(requires = Vec("VK_KHR_ray_tracing_maintenance1"), feature = "rayTracingMaintenance1")),
      4472 -> Vec(Enable(requires = Vec("VK_KHR_ray_query"), feature = "rayQuery")),
      5391 -> Vec(Enable(requires = Vec("VK_KHR_ray_tracing_position_fetch"), feature = "rayTracingPositionFetch")),
      5437 -> Vec(Enable(
        requires = Vec("VK_NV_cluster_acceleration_structure"),
        feature = "clusterAccelerationStructure"
      )),
      4479 -> Vec(Enable(requires = Vec("VK_KHR_ray_tracing_pipeline"), feature = "rayTracingPipeline")),
      5419 -> Vec(Enable(requires = Vec("VK_NV_ray_tracing_linear_swept_spheres"), feature = "linearSweptSpheres")),
      5341 -> Vec(Enable(requires = Vec("VK_NV_ray_tracing_motion_blur"), feature = "rayTracingMotionBlur")),
      5340 -> Vec(Enable(requires = Vec("VK_NV_ray_tracing"))),
      5381 -> Vec(Enable(requires = Vec("VK_EXT_opacity_micromap"))),
      5336 -> Vec(Enable(requires = Vec("VK_KHR_ray_tracing_position_fetch"), feature = "rayTracingPositionFetch")),
      5418 -> Vec(Enable(requires = Vec("VK_NV_ray_tracing_linear_swept_spheres"), feature = "spheres")),
      4478 -> Vec(
        Enable(requires = Vec("VK_KHR_ray_tracing_pipeline"), feature = "rayTraversalPrimitiveCulling"),
        Enable(requires = Vec("VK_KHR_ray_query"), feature = "rayQuery")
      ),
      6024 -> Vec(Enable(
        requires = Vec("VK_EXT_shader_replicated_composites"),
        feature = "shaderReplicatedComposites"
      )),
      4467 -> Vec(
        Enable(
          requires = Vec("VK_VERSION_1_2", "VK_KHR_shader_float_controls"),
          property = "shaderRoundingModeRTEFloat16",
          propertyValue = 1L
        ),
        Enable(
          requires = Vec("VK_VERSION_1_2", "VK_KHR_shader_float_controls"),
          property = "shaderRoundingModeRTEFloat32",
          propertyValue = 1L
        ),
        Enable(
          requires = Vec("VK_VERSION_1_2", "VK_KHR_shader_float_controls"),
          property = "shaderRoundingModeRTEFloat64",
          propertyValue = 1L
        )
      ),
      4468 -> Vec(
        Enable(
          requires = Vec("VK_VERSION_1_2", "VK_KHR_shader_float_controls"),
          property = "shaderRoundingModeRTZFloat16",
          propertyValue = 1L
        ),
        Enable(
          requires = Vec("VK_VERSION_1_2", "VK_KHR_shader_float_controls"),
          property = "shaderRoundingModeRTZFloat32",
          propertyValue = 1L
        ),
        Enable(
          requires = Vec("VK_VERSION_1_2", "VK_KHR_shader_float_controls"),
          property = "shaderRoundingModeRTZFloat64",
          propertyValue = 1L
        )
      ),
      5302 -> Vec(Enable(
        requires = Vec("VK_VERSION_1_2", "VK_EXT_descriptor_indexing"),
        feature = "runtimeDescriptorArray"
      ))
    )

  private def capabilityValues7: Map[Int, Vec[Enable]] =
    Map(
      5249 -> Vec(Enable(requires = Vec("VK_NV_sample_mask_override_coverage"))),
      4447 -> Vec(Enable(requires = Vec("VK_EXT_post_depth_coverage"))),
      35 -> Vec(Enable(requires = Vec("VK_VERSION_1_0"), feature = "sampleRateShading")),
      43 -> Vec(Enable(requires = Vec("VK_VERSION_1_0"))),
      46 -> Vec(Enable(requires = Vec("VK_VERSION_1_0"))),
      45 -> Vec(Enable(requires = Vec("VK_VERSION_1_0"), feature = "imageCubeArray")),
      29 -> Vec(Enable(requires = Vec("VK_VERSION_1_0"), feature = "shaderSampledImageArrayDynamicIndexing")),
      5307 -> Vec(Enable(
        requires = Vec("VK_VERSION_1_2", "VK_EXT_descriptor_indexing"),
        feature = "shaderSampledImageArrayNonUniformIndexing"
      )),
      1 -> Vec(Enable(requires = Vec("VK_VERSION_1_0"))),
      5426 -> Vec(Enable(requires = Vec("VK_EXT_shader_64bit_indexing"), feature = "shader64BitIndexing")),
      5055 -> Vec(Enable(requires = Vec("VK_KHR_shader_clock"))),
      5067 -> Vec(Enable(requires = Vec("VK_AMDX_shader_enqueue"), feature = "shaderEnqueue")),
      5388 -> Vec(Enable(requires = Vec("VK_EXT_ray_tracing_invocation_reorder"))),
      5383 -> Vec(Enable(requires = Vec("VK_NV_ray_tracing_invocation_reorder"))),
      69 -> Vec(Enable(requires = Vec("VK_VERSION_1_2"), feature = "shaderOutputLayer")),
      5301 -> Vec(Enable(requires = Vec("VK_VERSION_1_2")), Enable(requires = Vec("VK_EXT_descriptor_indexing")))
    )

  private def capabilityValues8: Map[Int, Vec[Enable]] =
    Map(
      5373 -> Vec(Enable(requires = Vec("VK_NV_shader_sm_builtins"), feature = "shaderSMBuiltins")),
      70 -> Vec(Enable(requires = Vec("VK_VERSION_1_2"), feature = "shaderOutputViewportIndex")),
      5254 -> Vec(
        Enable(requires = Vec("VK_EXT_shader_viewport_index_layer")),
        Enable(requires = Vec("VK_NV_viewport_array2"))
      ),
      5255 -> Vec(Enable(requires = Vec("VK_NV_viewport_array2"))),
      4466 -> Vec(
        Enable(
          requires = Vec("VK_VERSION_1_2", "VK_KHR_shader_float_controls"),
          property = "shaderSignedZeroInfNanPreserveFloat16",
          propertyValue = 1L
        ),
        Enable(
          requires = Vec("VK_VERSION_1_2", "VK_KHR_shader_float_controls"),
          property = "shaderSignedZeroInfNanPreserveFloat32",
          propertyValue = 1L
        ),
        Enable(
          requires = Vec("VK_VERSION_1_2", "VK_KHR_shader_float_controls"),
          property = "shaderSignedZeroInfNanPreserveFloat64",
          propertyValue = 1L
        )
      ),
      41 -> Vec(Enable(requires = Vec("VK_VERSION_1_0"), feature = "shaderResourceResidency")),
      5013 -> Vec(Enable(requires = Vec("VK_EXT_shader_stencil_export"))),
      4433 -> Vec(
        Enable(requires = Vec("VK_VERSION_1_2"), feature = "storageBuffer16BitAccess"),
        Enable(requires = Vec("VK_KHR_16bit_storage"), feature = "storageBuffer16BitAccess")
      ),
      4448 -> Vec(Enable(requires = Vec("VK_VERSION_1_2", "VK_KHR_8bit_storage"), feature = "storageBuffer8BitAccess")),
      30 -> Vec(Enable(requires = Vec("VK_VERSION_1_0"), feature = "shaderStorageBufferArrayDynamicIndexing")),
      5308 -> Vec(Enable(
        requires = Vec("VK_VERSION_1_2", "VK_EXT_descriptor_indexing"),
        feature = "shaderStorageBufferArrayNonUniformIndexing"
      )),
      31 -> Vec(Enable(requires = Vec("VK_VERSION_1_0"), feature = "shaderStorageImageArrayDynamicIndexing")),
      5309 -> Vec(Enable(
        requires = Vec("VK_VERSION_1_2", "VK_EXT_descriptor_indexing"),
        feature = "shaderStorageImageArrayNonUniformIndexing"
      )),
      49 -> Vec(Enable(requires = Vec("VK_VERSION_1_0"))),
      27 -> Vec(Enable(requires = Vec("VK_VERSION_1_0"), feature = "shaderStorageImageMultisample")),
      55 -> Vec(
        Enable(requires = Vec("VK_VERSION_1_0"), feature = "shaderStorageImageReadWithoutFormat"),
        Enable(requires = Vec("VK_VERSION_1_3")),
        Enable(requires = Vec("VK_KHR_format_feature_flags2"))
      )
    )

  private def capabilityValues9: Map[Int, Vec[Enable]] =
    Map(
      56 -> Vec(
        Enable(requires = Vec("VK_VERSION_1_0"), feature = "shaderStorageImageWriteWithoutFormat"),
        Enable(requires = Vec("VK_VERSION_1_3")),
        Enable(requires = Vec("VK_KHR_format_feature_flags2"))
      ),
      4436 -> Vec(
        Enable(requires = Vec("VK_VERSION_1_2"), feature = "storageInputOutput16"),
        Enable(requires = Vec("VK_KHR_16bit_storage"), feature = "storageInputOutput16")
      ),
      4435 -> Vec(
        Enable(requires = Vec("VK_VERSION_1_2"), feature = "storagePushConstant16"),
        Enable(requires = Vec("VK_KHR_16bit_storage"), feature = "storagePushConstant16")
      ),
      4450 -> Vec(Enable(requires = Vec("VK_VERSION_1_2", "VK_KHR_8bit_storage"), feature = "storagePushConstant8")),
      4175 -> Vec(Enable(requires = Vec("VK_ARM_tensors"), feature = "shaderStorageTensorArrayDynamicIndexing")),
      4176 -> Vec(Enable(requires = Vec("VK_ARM_tensors"), feature = "shaderStorageTensorArrayNonUniformIndexing")),
      5305 -> Vec(Enable(
        requires = Vec("VK_VERSION_1_2", "VK_EXT_descriptor_indexing"),
        feature = "shaderStorageTexelBufferArrayDynamicIndexing"
      )),
      5312 -> Vec(Enable(
        requires = Vec("VK_VERSION_1_2", "VK_EXT_descriptor_indexing"),
        feature = "shaderStorageTexelBufferArrayNonUniformIndexing"
      )),
      4423 -> Vec(Enable(requires = Vec("VK_EXT_shader_subgroup_ballot"))),
      4431 -> Vec(Enable(requires = Vec("VK_EXT_shader_subgroup_vote"))),
      5439 -> Vec(Enable(requires = Vec("VK_NV_cooperative_matrix2"), feature = "cooperativeMatrixTensorAddressing")),
      4174 -> Vec(Enable(requires = Vec("VK_ARM_tensors"), feature = "shaderTensorAccess")),
      3 -> Vec(Enable(requires = Vec("VK_VERSION_1_0"), feature = "tessellationShader")),
      23 -> Vec(Enable(requires = Vec("VK_VERSION_1_0"), feature = "shaderTessellationAndGeometryPointSize")),
      4498 -> Vec(Enable(requires = Vec("VK_QCOM_image_processing2"), feature = "textureBlockMatch2")),
      4486 -> Vec(Enable(requires = Vec("VK_QCOM_image_processing"), feature = "textureBlockMatch"))
    )

  private def capabilityValues10: Map[Int, Vec[Enable]] =
    Map(
      4485 -> Vec(Enable(requires = Vec("VK_QCOM_image_processing"), feature = "textureBoxFilter")),
      4484 -> Vec(Enable(requires = Vec("VK_QCOM_image_processing"), feature = "textureSampleWeighted")),
      4166 -> Vec(Enable(requires = Vec("VK_EXT_shader_tile_image"), feature = "shaderTileImageColorReadAccess")),
      4167 -> Vec(Enable(requires = Vec("VK_EXT_shader_tile_image"), feature = "shaderTileImageDepthReadAccess")),
      4168 -> Vec(Enable(requires = Vec("VK_EXT_shader_tile_image"), feature = "shaderTileImageStencilReadAccess")),
      4495 -> Vec(Enable(requires = Vec("VK_QCOM_tile_shading"), feature = "tileShading")),
      53 -> Vec(Enable(requires = Vec("VK_EXT_transform_feedback"), feature = "transformFeedback")),
      4434 -> Vec(
        Enable(requires = Vec("VK_VERSION_1_2"), feature = "uniformAndStorageBuffer16BitAccess"),
        Enable(requires = Vec("VK_KHR_16bit_storage"), feature = "uniformAndStorageBuffer16BitAccess")
      ),
      4449 -> Vec(Enable(
        requires = Vec("VK_VERSION_1_2", "VK_KHR_8bit_storage"),
        feature = "uniformAndStorageBuffer8BitAccess"
      )),
      28 -> Vec(Enable(requires = Vec("VK_VERSION_1_0"), feature = "shaderUniformBufferArrayDynamicIndexing")),
      5306 -> Vec(Enable(
        requires = Vec("VK_VERSION_1_2", "VK_EXT_descriptor_indexing"),
        feature = "shaderUniformBufferArrayNonUniformIndexing"
      )),
      5304 -> Vec(Enable(
        requires = Vec("VK_VERSION_1_2", "VK_EXT_descriptor_indexing"),
        feature = "shaderUniformTexelBufferArrayDynamicIndexing"
      )),
      5311 -> Vec(Enable(
        requires = Vec("VK_VERSION_1_2", "VK_EXT_descriptor_indexing"),
        feature = "shaderUniformTexelBufferArrayNonUniformIndexing"
      )),
      4473 -> Vec(Enable(requires = Vec("VK_KHR_shader_untyped_pointers"), feature = "shaderUntypedPointers")),
      4442 -> Vec(
        Enable(requires = Vec("VK_VERSION_1_2"), feature = "variablePointers"),
        Enable(requires = Vec("VK_KHR_variable_pointers"), feature = "variablePointers")
      ),
      4441 -> Vec(
        Enable(requires = Vec("VK_VERSION_1_2"), feature = "variablePointersStorageBuffer"),
        Enable(requires = Vec("VK_KHR_variable_pointers"), feature = "variablePointersStorageBuffer")
      )
    )

  private def capabilityValues11: Map[Int, Vec[Enable]] =
    Map(
      5345 -> Vec(Enable(
        requires = Vec("VK_VERSION_1_2", "VK_KHR_vulkan_memory_model"),
        feature = "vulkanMemoryModel"
      )),
      5346 -> Vec(Enable(
        requires = Vec("VK_VERSION_1_2", "VK_KHR_vulkan_memory_model"),
        feature = "vulkanMemoryModelDeviceScope"
      )),
      4430 -> Vec(Enable(
        requires = Vec("VK_KHR_workgroup_memory_explicit_layout"),
        feature = "workgroupMemoryExplicitLayout16BitAccess"
      )),
      4429 -> Vec(Enable(
        requires = Vec("VK_KHR_workgroup_memory_explicit_layout"),
        feature = "workgroupMemoryExplicitLayout8BitAccess"
      )),
      4428 -> Vec(Enable(
        requires = Vec("VK_KHR_workgroup_memory_explicit_layout"),
        feature = "workgroupMemoryExplicitLayout"
      ))
    )

  private val capabilityValues: Map[Int, Vec[Enable]] =
    capabilityValues0 ++ capabilityValues1 ++ capabilityValues2 ++ capabilityValues3 ++ capabilityValues4 ++ capabilityValues5 ++ capabilityValues6 ++ capabilityValues7 ++ capabilityValues8 ++ capabilityValues9 ++ capabilityValues10 ++ capabilityValues11

  private def extensionValues0: Map[String, Vec[Enable]] =
    Map(
      "SPV_AMD_gcn_shader" -> Vec(Enable(requires = Vec("VK_AMD_gcn_shader"))),
      "SPV_AMD_gpu_shader_half_float" -> Vec(Enable(requires = Vec("VK_AMD_gpu_shader_half_float"))),
      "SPV_AMD_gpu_shader_int16" -> Vec(Enable(requires = Vec("VK_AMD_gpu_shader_int16"))),
      "SPV_AMD_shader_ballot" -> Vec(Enable(requires = Vec("VK_AMD_shader_ballot"))),
      "SPV_AMD_shader_early_and_late_fragment_tests" -> Vec(Enable(requires =
        Vec("VK_AMD_shader_early_and_late_fragment_tests")
      )),
      "SPV_AMD_shader_explicit_vertex_parameter" -> Vec(Enable(requires =
        Vec("VK_AMD_shader_explicit_vertex_parameter")
      )),
      "SPV_AMD_shader_fragment_mask" -> Vec(Enable(requires = Vec("VK_AMD_shader_fragment_mask"))),
      "SPV_AMD_shader_image_load_store_lod" -> Vec(Enable(requires = Vec("VK_AMD_shader_image_load_store_lod"))),
      "SPV_AMD_shader_trinary_minmax" -> Vec(Enable(requires = Vec("VK_AMD_shader_trinary_minmax"))),
      "SPV_AMD_texture_gather_bias_lod" -> Vec(Enable(requires = Vec("VK_AMD_texture_gather_bias_lod"))),
      "SPV_ARM_core_builtins" -> Vec(Enable(requires = Vec("VK_ARM_shader_core_builtins"))),
      "SPV_ARM_graph" -> Vec(Enable(requires = Vec("VK_ARM_data_graph"))),
      "SPV_ARM_tensors" -> Vec(Enable(requires = Vec("VK_ARM_tensors"))),
      "SPV_EXT_demote_to_helper_invocation" -> Vec(
        Enable(requires = Vec("VK_VERSION_1_3")),
        Enable(requires = Vec("VK_EXT_shader_demote_to_helper_invocation"))
      ),
      "SPV_EXT_descriptor_heap" -> Vec(Enable(requires = Vec("VK_EXT_descriptor_heap"))),
      "SPV_EXT_descriptor_indexing" -> Vec(
        Enable(requires = Vec("VK_VERSION_1_2")),
        Enable(requires = Vec("VK_EXT_descriptor_indexing"))
      )
    )

  private def extensionValues1: Map[String, Vec[Enable]] =
    Map(
      "SPV_EXT_float8" -> Vec(Enable(requires = Vec("VK_EXT_shader_float8"))),
      "SPV_EXT_fragment_fully_covered" -> Vec(Enable(requires = Vec("VK_EXT_conservative_rasterization"))),
      "SPV_EXT_fragment_invocation_density" -> Vec(Enable(requires = Vec("VK_EXT_fragment_density_map"))),
      "SPV_EXT_fragment_shader_interlock" -> Vec(Enable(requires = Vec("VK_EXT_fragment_shader_interlock"))),
      "SPV_EXT_long_vector" -> Vec(Enable(requires = Vec("VK_EXT_shader_long_vector"))),
      "SPV_EXT_mesh_shader" -> Vec(Enable(requires = Vec("VK_EXT_mesh_shader"))),
      "SPV_EXT_opacity_micromap" -> Vec(Enable(requires = Vec("VK_EXT_opacity_micromap"))),
      "SPV_EXT_physical_storage_buffer" -> Vec(Enable(requires = Vec("VK_EXT_buffer_device_address"))),
      "SPV_EXT_replicated_composites" -> Vec(Enable(requires = Vec("VK_EXT_shader_replicated_composites"))),
      "SPV_EXT_shader_64bit_indexing" -> Vec(Enable(requires = Vec("VK_EXT_shader_64bit_indexing"))),
      "SPV_EXT_shader_atomic_float16_add" -> Vec(Enable(requires = Vec("VK_EXT_shader_atomic_float2"))),
      "SPV_EXT_shader_atomic_float_add" -> Vec(Enable(requires = Vec("VK_EXT_shader_atomic_float"))),
      "SPV_EXT_shader_atomic_float_min_max" -> Vec(Enable(requires = Vec("VK_EXT_shader_atomic_float2"))),
      "SPV_EXT_shader_image_int64" -> Vec(Enable(requires = Vec("VK_EXT_shader_image_atomic_int64"))),
      "SPV_EXT_shader_invocation_reorder" -> Vec(Enable(requires = Vec("VK_EXT_ray_tracing_invocation_reorder"))),
      "SPV_EXT_shader_stencil_export" -> Vec(Enable(requires = Vec("VK_EXT_shader_stencil_export")))
    )

  private def extensionValues2: Map[String, Vec[Enable]] =
    Map(
      "SPV_EXT_shader_subgroup_partitioned" -> Vec(Enable(requires = Vec("VK_EXT_shader_subgroup_partitioned"))),
      "SPV_EXT_shader_tile_image" -> Vec(Enable(requires = Vec("VK_EXT_shader_tile_image"))),
      "SPV_EXT_shader_viewport_index_layer" -> Vec(
        Enable(requires = Vec("VK_VERSION_1_2")),
        Enable(requires = Vec("VK_EXT_shader_viewport_index_layer"))
      ),
      "SPV_GOOGLE_decorate_string" -> Vec(Enable(requires = Vec("VK_GOOGLE_decorate_string"))),
      "SPV_GOOGLE_hlsl_functionality1" -> Vec(Enable(requires = Vec("VK_GOOGLE_hlsl_functionality1"))),
      "SPV_GOOGLE_user_type" -> Vec(Enable(requires = Vec("VK_GOOGLE_user_type"))),
      "SPV_HUAWEI_cluster_culling_shader" -> Vec(Enable(requires = Vec("VK_HUAWEI_cluster_culling_shader"))),
      "SPV_HUAWEI_subpass_shading" -> Vec(Enable(requires = Vec("VK_HUAWEI_subpass_shading"))),
      "SPV_INTEL_shader_integer_functions2" -> Vec(Enable(requires = Vec("VK_INTEL_shader_integer_functions2"))),
      "SPV_KHR_16bit_storage" -> Vec(
        Enable(requires = Vec("VK_VERSION_1_1")),
        Enable(requires = Vec("VK_KHR_16bit_storage"))
      ),
      "SPV_KHR_8bit_storage" -> Vec(
        Enable(requires = Vec("VK_VERSION_1_2")),
        Enable(requires = Vec("VK_KHR_8bit_storage"))
      ),
      "SPV_KHR_bfloat16" -> Vec(Enable(requires = Vec("VK_KHR_shader_bfloat16"))),
      "SPV_KHR_compute_shader_derivatives" -> Vec(Enable(requires = Vec("VK_KHR_compute_shader_derivatives"))),
      "SPV_KHR_cooperative_matrix" -> Vec(Enable(requires = Vec("VK_KHR_cooperative_matrix"))),
      "SPV_KHR_device_group" -> Vec(
        Enable(requires = Vec("VK_VERSION_1_1")),
        Enable(requires = Vec("VK_KHR_device_group"))
      ),
      "SPV_KHR_expect_assume" -> Vec(
        Enable(requires = Vec("VK_VERSION_1_4")),
        Enable(requires = Vec("VK_KHR_shader_expect_assume"))
      )
    )

  private def extensionValues3: Map[String, Vec[Enable]] =
    Map(
      "SPV_KHR_float_controls" -> Vec(
        Enable(requires = Vec("VK_VERSION_1_2")),
        Enable(requires = Vec("VK_KHR_shader_float_controls"))
      ),
      "SPV_KHR_float_controls2" -> Vec(
        Enable(requires = Vec("VK_VERSION_1_4")),
        Enable(requires = Vec("VK_KHR_shader_float_controls2"))
      ),
      "SPV_KHR_fma" -> Vec(Enable(requires = Vec("VK_KHR_shader_fma"))),
      "SPV_KHR_fragment_shader_barycentric" -> Vec(Enable(requires = Vec("VK_KHR_fragment_shader_barycentric"))),
      "SPV_KHR_fragment_shading_rate" -> Vec(Enable(requires = Vec("VK_KHR_fragment_shading_rate"))),
      "SPV_KHR_integer_dot_product" -> Vec(
        Enable(requires = Vec("VK_VERSION_1_3")),
        Enable(requires = Vec("VK_KHR_shader_integer_dot_product"))
      ),
      "SPV_KHR_maximal_reconvergence" -> Vec(Enable(requires = Vec("VK_KHR_shader_maximal_reconvergence"))),
      "SPV_KHR_multiview" -> Vec(Enable(requires = Vec("VK_VERSION_1_1")), Enable(requires = Vec("VK_KHR_multiview"))),
      "SPV_KHR_non_semantic_info" -> Vec(
        Enable(requires = Vec("VK_VERSION_1_3")),
        Enable(requires = Vec("VK_KHR_shader_non_semantic_info"))
      ),
      "SPV_KHR_physical_storage_buffer" -> Vec(
        Enable(requires = Vec("VK_VERSION_1_2")),
        Enable(requires = Vec("VK_KHR_buffer_device_address"))
      ),
      "SPV_KHR_post_depth_coverage" -> Vec(Enable(requires = Vec("VK_EXT_post_depth_coverage"))),
      "SPV_KHR_quad_control" -> Vec(Enable(requires = Vec("VK_KHR_shader_quad_control"))),
      "SPV_KHR_ray_cull_mask" -> Vec(Enable(requires = Vec("VK_KHR_ray_tracing_maintenance1"))),
      "SPV_KHR_ray_query" -> Vec(Enable(requires = Vec("VK_KHR_ray_query"))),
      "SPV_KHR_ray_tracing" -> Vec(Enable(requires = Vec("VK_KHR_ray_tracing_pipeline"))),
      "SPV_KHR_ray_tracing_position_fetch" -> Vec(Enable(requires = Vec("VK_KHR_ray_tracing_position_fetch")))
    )

  private def extensionValues4: Map[String, Vec[Enable]] =
    Map(
      "SPV_KHR_relaxed_extended_instruction" -> Vec(Enable(requires =
        Vec("VK_KHR_shader_relaxed_extended_instruction")
      )),
      "SPV_KHR_shader_ballot" -> Vec(Enable(requires = Vec("VK_EXT_shader_subgroup_ballot"))),
      "SPV_KHR_shader_clock" -> Vec(Enable(requires = Vec("VK_KHR_shader_clock"))),
      "SPV_KHR_shader_draw_parameters" -> Vec(
        Enable(requires = Vec("VK_VERSION_1_1")),
        Enable(requires = Vec("VK_KHR_shader_draw_parameters"))
      ),
      "SPV_KHR_storage_buffer_storage_class" -> Vec(
        Enable(requires = Vec("VK_VERSION_1_1")),
        Enable(requires = Vec("VK_KHR_storage_buffer_storage_class"))
      ),
      "SPV_KHR_subgroup_rotate" -> Vec(
        Enable(requires = Vec("VK_VERSION_1_4")),
        Enable(requires = Vec("VK_KHR_shader_subgroup_rotate"))
      ),
      "SPV_KHR_subgroup_uniform_control_flow" -> Vec(Enable(requires =
        Vec("VK_KHR_shader_subgroup_uniform_control_flow")
      )),
      "SPV_KHR_subgroup_vote" -> Vec(Enable(requires = Vec("VK_EXT_shader_subgroup_vote"))),
      "SPV_KHR_terminate_invocation" -> Vec(
        Enable(requires = Vec("VK_VERSION_1_3")),
        Enable(requires = Vec("VK_KHR_shader_terminate_invocation"))
      ),
      "SPV_KHR_untyped_pointers" -> Vec(Enable(requires = Vec("VK_KHR_shader_untyped_pointers"))),
      "SPV_KHR_variable_pointers" -> Vec(
        Enable(requires = Vec("VK_VERSION_1_1")),
        Enable(requires = Vec("VK_KHR_variable_pointers"))
      ),
      "SPV_KHR_vulkan_memory_model" -> Vec(
        Enable(requires = Vec("VK_VERSION_1_2")),
        Enable(requires = Vec("VK_KHR_vulkan_memory_model"))
      ),
      "SPV_KHR_workgroup_memory_explicit_layout" -> Vec(Enable(requires =
        Vec("VK_KHR_workgroup_memory_explicit_layout")
      )),
      "SPV_NVX_multiview_per_view_attributes" -> Vec(Enable(requires = Vec("VK_NVX_multiview_per_view_attributes"))),
      "SPV_NV_cluster_acceleration_structure" -> Vec(Enable(requires = Vec("VK_NV_cluster_acceleration_structure"))),
      "SPV_NV_compute_shader_derivatives" -> Vec(Enable(requires = Vec("VK_NV_compute_shader_derivatives")))
    )

  private def extensionValues5: Map[String, Vec[Enable]] =
    Map(
      "SPV_NV_cooperative_matrix" -> Vec(Enable(requires = Vec("VK_NV_cooperative_matrix"))),
      "SPV_NV_cooperative_matrix2" -> Vec(Enable(requires = Vec("VK_NV_cooperative_matrix2"))),
      "SPV_NV_cooperative_vector" -> Vec(Enable(requires = Vec("VK_NV_cooperative_vector"))),
      "SPV_NV_fragment_shader_barycentric" -> Vec(Enable(requires = Vec("VK_NV_fragment_shader_barycentric"))),
      "SPV_NV_geometry_shader_passthrough" -> Vec(Enable(requires = Vec("VK_NV_geometry_shader_passthrough"))),
      "SPV_NV_linear_swept_spheres" -> Vec(Enable(requires = Vec("VK_NV_ray_tracing_linear_swept_spheres"))),
      "SPV_NV_mesh_shader" -> Vec(Enable(requires = Vec("VK_NV_mesh_shader"))),
      "SPV_NV_push_constant_bank" -> Vec(Enable(requires = Vec("VK_NV_push_constant_bank"))),
      "SPV_NV_raw_access_chains" -> Vec(Enable(requires = Vec("VK_NV_raw_access_chains"))),
      "SPV_NV_ray_tracing" -> Vec(Enable(requires = Vec("VK_NV_ray_tracing"))),
      "SPV_NV_ray_tracing_motion_blur" -> Vec(Enable(requires = Vec("VK_NV_ray_tracing_motion_blur"))),
      "SPV_NV_sample_mask_override_coverage" -> Vec(Enable(requires = Vec("VK_NV_sample_mask_override_coverage"))),
      "SPV_NV_shader_atomic_fp16_vector" -> Vec(Enable(requires = Vec("VK_NV_shader_atomic_float16_vector"))),
      "SPV_NV_shader_image_footprint" -> Vec(Enable(requires = Vec("VK_NV_shader_image_footprint"))),
      "SPV_NV_shader_invocation_reorder" -> Vec(Enable(requires = Vec("VK_NV_ray_tracing_invocation_reorder"))),
      "SPV_NV_shader_sm_builtins" -> Vec(Enable(requires = Vec("VK_NV_shader_sm_builtins")))
    )

  private def extensionValues6: Map[String, Vec[Enable]] =
    Map(
      "SPV_NV_shader_subgroup_partitioned" -> Vec(
        Enable(requires = Vec("VK_NV_shader_subgroup_partitioned")),
        Enable(requires = Vec("VK_EXT_shader_subgroup_partitioned"))
      ),
      "SPV_NV_shading_rate" -> Vec(Enable(requires = Vec("VK_NV_shading_rate_image"))),
      "SPV_NV_tensor_addressing" -> Vec(Enable(requires = Vec("VK_NV_cooperative_matrix2"))),
      "SPV_NV_viewport_array2" -> Vec(Enable(requires = Vec("VK_NV_viewport_array2"))),
      "SPV_QCOM_image_processing" -> Vec(Enable(requires = Vec("VK_QCOM_image_processing"))),
      "SPV_QCOM_image_processing2" -> Vec(Enable(requires = Vec("VK_QCOM_image_processing2"))),
      "SPV_QCOM_tile_shading" -> Vec(Enable(requires = Vec("VK_QCOM_tile_shading")))
    )

  private val extensionValues: Map[String, Vec[Enable]] =
    extensionValues0 ++ extensionValues1 ++ extensionValues2 ++ extensionValues3 ++ extensionValues4 ++ extensionValues5 ++ extensionValues6

  private val capabilities: Map[Int, Vec[Enable]] = capabilityValues

  private val extensions: Map[String, Vec[Enable]] = extensionValues
}
