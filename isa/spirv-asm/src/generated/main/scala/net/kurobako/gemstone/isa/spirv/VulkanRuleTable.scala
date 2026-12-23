// Generated from the pinned Khronos Vulkan registry. Regenerate with: sbt codegen
package net.kurobako.gemstone.isa.spirv

import javax.annotation.processing.Generated

import net.kurobako.gemstone.collection.*

@Generated(Array("sbt codegen"))
object VulkanRuleTable {
  private def chunk0: Vec[VulkanCheck.VulkanRule] = Vec(
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-None-04633",
      VulkanPredicate.EntryPointSignature,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-None-04633: \"Every entry point must have no return value and accept no arguments\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-None-04643",
      VulkanPredicate.StorageClassAllowed(Vec(
        StorageClass.UniformConstant.toLong,
        StorageClass.Input.toLong,
        StorageClass.Uniform.toLong,
        StorageClass.Output.toLong,
        StorageClass.Workgroup.toLong,
        StorageClass.Private.toLong,
        StorageClass.Function.toLong,
        StorageClass.PushConstant.toLong,
        StorageClass.Image.toLong,
        StorageClass.StorageBuffer.toLong,
        StorageClass.RayPayloadKHR.toLong,
        StorageClass.IncomingRayPayloadKHR.toLong,
        StorageClass.HitAttributeKHR.toLong,
        StorageClass.CallableDataKHR.toLong,
        StorageClass.IncomingCallableDataKHR.toLong,
        StorageClass.ShaderRecordBufferKHR.toLong,
        StorageClass.PhysicalStorageBuffer.toLong,
        StorageClass.TileImageEXT.toLong
      )),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-None-04643: \"Storage Class must be limited to UniformConstant, Input, Uniform, Output, Workgroup, Private, Function, PushConstant, Image, StorageBuffer, RayPayloadKHR, IncomingRayPayloadKHR, HitAttributeKHR, CallableDataKHR, IncomingCallableDataKHR, ShaderRecordBufferKHR, PhysicalStorageBuffer, or TileImageEXT\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-None-04644",
      VulkanPredicate.StorageClassForbiddenIn(
        Vec(
          ExecutionModel.GLCompute.toLong,
          ExecutionModel.RayGenerationKHR.toLong,
          ExecutionModel.IntersectionKHR.toLong,
          ExecutionModel.AnyHitKHR.toLong,
          ExecutionModel.ClosestHitKHR.toLong,
          ExecutionModel.MissKHR.toLong,
          ExecutionModel.CallableKHR.toLong
        ),
        Vec(StorageClass.Output.toLong)
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-None-04644: \"If the Storage Class is Output, then it must not be used in the GlCompute, RayGenerationKHR, IntersectionKHR, AnyHitKHR, ClosestHitKHR, MissKHR, or CallableKHR Execution Model\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-None-04645",
      VulkanPredicate.StorageClassOnlyIn(
        Vec(ExecutionModel.TaskEXT.toLong, ExecutionModel.MeshEXT.toLong, ExecutionModel.GLCompute.toLong),
        Vec(StorageClass.Workgroup.toLong)
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-None-04645: \"If the Storage Class is Workgroup, then it must only be used in the task, mesh, or compute Execution Model\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-OriginLowerLeft-04653",
      VulkanPredicate.OriginLowerLeft,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-OriginLowerLeft-04653: \"The OriginLowerLeft Execution Mode must not be used; fragment entry points must declare OriginUpperLeft\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-PixelCenterInteger-04654",
      VulkanPredicate.ExecutionModeForbidden(Vec(ExecutionMode.PixelCenterInteger.toLong)),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-PixelCenterInteger-04654: \"The PixelCenterInteger Execution Mode must not be used (pixels are always centered at half-integer coordinates)\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-OpVariable-04651",
      VulkanPredicate.InitializerStorageClass(Vec(
        StorageClass.Output.toLong,
        StorageClass.Private.toLong,
        StorageClass.Function.toLong,
        StorageClass.Workgroup.toLong
      )),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-OpVariable-04651: \"Any variable with an Initializer operand must have Output, Private, Function, or Workgroup as its Storage Class operand\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-OpVariable-04734",
      VulkanPredicate.WorkgroupInitializerNull,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-OpVariable-04734: \"Any variable with an Initializer operand and Workgroup as its Storage Class operand must use OpConstantNull as the initializer\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-UniformConstant-04655",
      VulkanPredicate.UniformConstantType,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-UniformConstant-04655: \"Any variable in the UniformConstant Storage Class must be typed as either OpTypeImage, OpTypeSampler, OpTypeSampledImage, OpTypeAccelerationStructureKHR, OpTypeTensorARM or an array of one of these types\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Uniform-06807",
      VulkanPredicate.StructVariable(
        Vec(StorageClass.Uniform.toLong, StorageClass.StorageBuffer.toLong),
        arrays = true
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Uniform-06807: \"Any variable in the Uniform or StorageBuffer Storage Class must be typed as OpTypeStruct or an array of this type\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-PushConstant-06808",
      VulkanPredicate.StructVariable(Vec(StorageClass.PushConstant.toLong), arrays = false),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-PushConstant-06808: \"Any variable in the PushConstant Storage Class must be typed as OpTypeStruct\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-OpTypeImage-04657",
      VulkanPredicate.ImageSampled,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-OpTypeImage-04657: \"OpTypeImage must have a \u201cSampled\u201d operand of 1 (sampled image) or 2 (storage image)\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-OpTypeImage-09638",
      VulkanPredicate.ImageDimNot(Vec(Dim.Rect.toLong)),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-OpTypeImage-09638: \"An OpTypeImage must not have a \u201cDim\u201d operand of Rect\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-GLSLShared-04669",
      VulkanPredicate.DecorationForbidden(Vec(Decoration.GLSLShared.toLong, Decoration.GLSLPacked.toLong)),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-GLSLShared-04669: \"The GLSLShared and GLSLPacked decorations must not be used\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Flat-04670",
      VulkanPredicate.DecorationStorageClass(
        Vec(
          Decoration.Flat.toLong,
          Decoration.NoPerspective.toLong,
          Decoration.Sample.toLong,
          Decoration.Centroid.toLong
        ),
        Vec(StorageClass.Input.toLong, StorageClass.Output.toLong)
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Flat-04670: \"The Flat, NoPerspective, Sample, and Centroid decorations must only be used on variables with the Output or Input Storage Class\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Flat-06201",
      VulkanPredicate.DecorationStageForbidden(
        Vec(
          Decoration.Flat.toLong,
          Decoration.NoPerspective.toLong,
          Decoration.Sample.toLong,
          Decoration.Centroid.toLong
        ),
        ExecutionModel.Fragment.toLong,
        StorageClass.Output.toLong
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Flat-06201: \"The Flat, NoPerspective, Sample, and Centroid decorations must not be used on variables with the Output storage class in a fragment shader\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Flat-06202",
      VulkanPredicate.DecorationStageForbidden(
        Vec(
          Decoration.Flat.toLong,
          Decoration.NoPerspective.toLong,
          Decoration.Sample.toLong,
          Decoration.Centroid.toLong
        ),
        ExecutionModel.Vertex.toLong,
        StorageClass.Input.toLong
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Flat-06202: \"The Flat, NoPerspective, Sample, and Centroid decorations must not be used on variables with the Input storage class in a vertex shader\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Flat-04744",
      VulkanPredicate.FragmentIntegerInputFlat,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Flat-04744: \"Any variable with integer or double-precision floating-point type and with Input Storage Class in a fragment shader, must be decorated Flat\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Location-04915",
      VulkanPredicate.LocationNotBuiltIn,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Location-04915: \"The Location or Component decorations must not be used with BuiltIn\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Component-04920",
      VulkanPredicate.ComponentAtMost(3L),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Component-04920: \"The Component decoration value must not be greater than 3\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-OpVariable-06673",
      VulkanPredicate.PushConstantInterfaceUnique,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-OpVariable-06673: \"There must not be more than one variable in the PushConstant Storage Class listed in the Interface for each OpEntryPoint\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-OpEntryPoint-09658",
      VulkanPredicate.BuiltInInterfaceUnique(StorageClass.Input.toLong),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-OpEntryPoint-09658: \"For a given OpEntryPoint, any BuiltIn decoration must not be used more than once by the Input interface\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-OpEntryPoint-09659",
      VulkanPredicate.BuiltInInterfaceUnique(StorageClass.Output.toLong),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-OpEntryPoint-09659: \"For a given OpEntryPoint, any BuiltIn decoration must not be used more than once by the Output interface\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-ShaderEnqueueAMDX-09191",
      VulkanPredicate.CapabilityStageOnly(
        Capability.ShaderEnqueueAMDX.toLong,
        Vec(ExecutionModel.GLCompute.toLong, ExecutionModel.MeshEXT.toLong)
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-ShaderEnqueueAMDX-09191: \"The ShaderEnqueueAMDX capability must only be used in shaders with the GLCompute or MeshEXT execution model\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-GraphARM-09922",
      VulkanPredicate.CapabilityStageOnly(Capability.GraphARM.toLong, Vec()),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-GraphARM-09922: \"The GraphARM capability must not be declared in modules used to create a shader stage\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-OpTypeImage-09644",
      VulkanPredicate.SubpassDataArrayInputAttachmentIndex,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-OpTypeImage-09644: \"Any variable declared as an OpTypeArray where the Element Type is an OpTypeImage with a \u201cDim\u201d operand of SubpassData must be decorated with InputAttachmentIndex\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-subgroupBroadcastDynamicId-06276",
      VulkanPredicate.GroupBroadcastIndexConstant("OpGroupNonUniformQuadBroadcast"),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-subgroupBroadcastDynamicId-06276: \"If subgroupBroadcastDynamicId is VK_TRUE, and the shader module version is 1.5 or higher, the \u201cIndex\u201d for OpGroupNonUniformQuadBroadcast must be dynamically uniform within the derivative group. Otherwise, \u201cIndex\u201d must be a constant\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-subgroupBroadcastDynamicId-06277",
      VulkanPredicate.GroupBroadcastIndexConstant("OpGroupNonUniformBroadcast"),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-subgroupBroadcastDynamicId-06277: \"If subgroupBroadcastDynamicId is VK_TRUE, and the shader module version is 1.5 or higher, the \u201cId\u201d for OpGroupNonUniformBroadcast must be dynamically uniform within the subgroup. Otherwise, \u201cId\u201d must be a constant\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-Size-11165",
      VulkanPredicate.CopyMemorySizeMultiple,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-Size-11165: \"The Size operand of OpCopyMemorySized must be a multiple of 4 If 16-bit storage is enabled for the storage classes of both the Target and Source operands the Size operand may instead be a multiple of 2 If 8-bit storage is enabled for the storage classes of both the Target and Source operands the Size operand may instead be any value\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-OpImage-06376",
      VulkanPredicate.ImageOffsetLimit(gather = true, minimum = true),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-OpImage-06376: \"If an OpImage*Gather operation has an image operand of Offset, ConstOffset, or ConstOffsets the offset value must be greater than or equal to minTexelGatherOffset\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-OpImage-06377",
      VulkanPredicate.ImageOffsetLimit(gather = true, minimum = false),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-OpImage-06377: \"If an OpImage*Gather operation has an image operand of Offset, ConstOffset, or ConstOffsets the offset value must be less than or equal to maxTexelGatherOffset\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-OpImageSample-06435",
      VulkanPredicate.ImageOffsetLimit(gather = false, minimum = true),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-OpImageSample-06435: \"If an OpImageSample* or OpImageFetch* operation has an image operand of Offset or ConstOffset then the offset value must be greater than or equal to minTexelOffset\""
    )
  )

  private def chunk1: Vec[VulkanCheck.VulkanRule] = Vec(
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-OpImageSample-06436",
      VulkanPredicate.ImageOffsetLimit(gather = false, minimum = false),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-OpImageSample-06436: \"If an OpImageSample* or OpImageFetch* operation has an image operand of Offset or ConstOffset then the offset value must be less than or equal to maxTexelOffset\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-Location-06272",
      VulkanPredicate.LocationLimit,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-Location-06272: \"The sum of Location and the number of locations the variable it decorates consumes must be less than or equal to the value for the matching Execution Model defined in Shader Input and Output Locations\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-OpImageWrite-07112",
      VulkanPredicate.ImageWriteTexelComponents,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-OpImageWrite-07112: \"OpImageWrite to any Image whose Image Format is not Unknown must have the Texel operand contain at least as many components as the corresponding VkFormat as given in the SPIR-V Image Format compatibility table\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-Type-12297",
      VulkanPredicate.LongVectorPointerStorage,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-Type-12297: \"Any pointer type whose Type parameter is a vector type with more than four components (or an aggregate containing such a type) must have Storage Class of Function, Private, Uniform, Workgroup, StorageBuffer, PhysicalStorageBuffer, PushConstant, or ShaderRecordBufferKHR.\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-NonWritable-06340",
      VulkanPredicate.StorageNonWritable("fragmentStoresAndAtomics", Vec(ExecutionModel.Fragment.toLong)),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-NonWritable-06340: \"If the fragmentStoresAndAtomics feature is not enabled, then all storage image, storage texel buffer, and storage buffer variables in the fragment stage must be decorated with the NonWritable decoration\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-NonWritable-06341",
      VulkanPredicate.StorageNonWritable(
        "vertexPipelineStoresAndAtomics",
        Vec(
          ExecutionModel.Vertex.toLong,
          ExecutionModel.TessellationControl.toLong,
          ExecutionModel.TessellationEvaluation.toLong,
          ExecutionModel.Geometry.toLong
        )
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-NonWritable-06341: \"If the vertexPipelineStoresAndAtomics feature is not enabled, then all storage image, storage texel buffer, and storage buffer variables in the vertex, tessellation, and geometry stages must be decorated with the NonWritable decoration\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-maintenance4-06817",
      VulkanPredicate.InterfaceVectorWidening,
      Environments.of(Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-maintenance4-06817: \"If the maintenance4 feature is not enabled, any vector type output interface variables must not have a higher Component Count than a matching vector type input interface variable\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-OpEntryPoint-07754",
      VulkanPredicate.InterfaceComponentType,
      Environments.of(Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-OpEntryPoint-07754: \"Any user-defined variables between the OpEntryPoint of two shader stages must have the same type and width for each Component\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-OpEntryPoint-08743",
      VulkanPredicate.InterfaceInputDeclared,
      Environments.of(Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-OpEntryPoint-08743: \"Any user-defined variables shared between the OpEntryPoint of two shader stages, and declared with Input as its Storage Class for the subsequent shader stage, must have all Location slots and Component words declared in the preceding shader stage\u2019s OpEntryPoint with Output as the Storage Class\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-OpVariable-08746",
      VulkanPredicate.InterfaceDecorationMatch,
      Environments.of(Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-OpVariable-08746: \"Any variable, Block-decorated OpTypeStruct, or Block-decorated OpTypeStruct members shared between the OpEntryPoint of two shader stages must have matching decorations as defined in interface matching\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-None-04634",
      VulkanPredicate.EntryPointCallGraphAcyclic,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-None-04634: \"The static function-call graph for an entry point must not contain cycles; that is, static recursion is not allowed\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-None-04635",
      VulkanPredicate.AddressingModelAllowed(Vec(
        AddressingModel.Logical.toLong,
        AddressingModel.PhysicalStorageBuffer64.toLong
      )),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-None-04635: \"The Logical or PhysicalStorageBuffer64 addressing model must be selected\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-None-04636",
      VulkanPredicate.ScopeLimited(VulkanFacts.ScopeRole.Execution, Vec(Scope.Workgroup.toLong, Scope.Subgroup.toLong)),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-None-04636: \"Scope for execution must be limited to Workgroup or Subgroup\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-None-04637",
      VulkanPredicate.ScopeWorkgroupModels(
        VulkanFacts.ScopeRole.Execution,
        Vec(
          ExecutionModel.TaskEXT.toLong,
          ExecutionModel.MeshEXT.toLong,
          ExecutionModel.TessellationControl.toLong,
          ExecutionModel.GLCompute.toLong
        )
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-None-04637: \"If the Scope for execution is Workgroup, then it must only be used in the task, mesh, tessellation control, or compute Execution Model\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-None-04638",
      VulkanPredicate.ScopeLimited(
        VulkanFacts.ScopeRole.Memory,
        Vec(
          Scope.Device.toLong,
          Scope.QueueFamily.toLong,
          Scope.Workgroup.toLong,
          Scope.ShaderCallKHR.toLong,
          Scope.Subgroup.toLong,
          Scope.Invocation.toLong
        )
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-None-04638: \"Scope for memory must be limited to Device, QueueFamily, Workgroup, ShaderCallKHR, Subgroup, or Invocation\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-None-07321",
      VulkanPredicate.ScopeWorkgroupModels(
        VulkanFacts.ScopeRole.Memory,
        Vec(
          ExecutionModel.TaskEXT.toLong,
          ExecutionModel.MeshEXT.toLong,
          ExecutionModel.TessellationControl.toLong,
          ExecutionModel.GLCompute.toLong
        )
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-None-07321: \"If the Scope for memory is Workgroup, then it must only be used in the task, mesh, tessellation control, or compute Execution Model\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-None-04641",
      VulkanPredicate.MemoryScopeInvocationRelaxed,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-None-04641: \"If the Scope for memory is Invocation, then MemorySemantics must use Relaxed memory order\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-None-04642",
      VulkanPredicate.ScopeLimited(VulkanFacts.ScopeRole.Group, Vec(Scope.Subgroup.toLong)),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-None-04642: \"Scope for group operations must be limited to Subgroup\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-SubgroupVoteKHR-07951",
      VulkanPredicate.SubgroupVoteMemoryScope,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-SubgroupVoteKHR-07951: \"If none of the SubgroupVoteKHR, GroupNonUniform, or SubgroupBallotKHR capabilities are declared, Scope for memory must not be Subgroup\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-OpControlBarrier-04682",
      VulkanPredicate.BarrierExecutionScopeSubgroup(Vec(
        ExecutionModel.RayGenerationKHR.toLong,
        ExecutionModel.IntersectionKHR.toLong,
        ExecutionModel.AnyHitKHR.toLong,
        ExecutionModel.ClosestHitKHR.toLong,
        ExecutionModel.MissKHR.toLong,
        ExecutionModel.Fragment.toLong,
        ExecutionModel.Vertex.toLong,
        ExecutionModel.TessellationEvaluation.toLong,
        ExecutionModel.Geometry.toLong
      )),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-OpControlBarrier-04682: \"If OpControlBarrier is used in ray generation, intersection, any-hit, closest hit, miss, fragment, vertex, tessellation evaluation, or geometry shaders, the execution Scope must be Subgroup\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-None-10685",
      VulkanPredicate.ComputeLocalSizeRequired,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-None-10685: \"Either a TileShadingRateQCOM, LocalSize, or LocalSizeId Execution Mode, or an object decorated with the WorkgroupSize decoration must be specified for each entry point with a task, mesh, or compute Execution Model\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-OpEntryPoint-06674",
      VulkanPredicate.StaticPushConstantUnique,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-OpEntryPoint-06674: \"Each OpEntryPoint must not statically use more than one variable in the PushConstant Storage Class\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-MemorySemantics-10865",
      VulkanPredicate.MemoryOrderAtMostOne,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-MemorySemantics-10865: \"MemorySemantics must have at most one non-relaxed memory order bit set (Acquire, Release, or AcquireRelease)\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-MemorySemantics-10866",
      VulkanPredicate.NoSequentiallyConsistent,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-MemorySemantics-10866: \"MemorySemantics with SequentiallyConsistent memory order must not be used in the Vulkan API\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-MemorySemantics-10867",
      VulkanPredicate.AtomicStoreNoAcquire,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-MemorySemantics-10867: \"MemorySemantics must not use Acquire or AcquireRelease memory order with OpAtomicStore\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-MemorySemantics-10868",
      VulkanPredicate.AtomicLoadNoRelease,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-MemorySemantics-10868: \"MemorySemantics must not use Release or AcquireRelease memory order with OpAtomicLoad\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-MemorySemantics-10869",
      VulkanPredicate.MemoryBarrierNotRelaxed,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-MemorySemantics-10869: \"MemorySemantics must not use Relaxed memory order with OpMemoryBarrier\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-MemorySemantics-10870",
      VulkanPredicate.OrderRequiresStorageBits,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-MemorySemantics-10870: \"MemorySemantics with a non-relaxed memory order (Acquire, Release, or AcquireRelease) must have at least one Vulkan-supported storage class semantics bit set (UniformMemory, WorkgroupMemory, ImageMemory, or OutputMemory)\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-MemorySemantics-10871",
      VulkanPredicate.StorageBitsRequireOrder,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-MemorySemantics-10871: \"MemorySemantics with at least one Vulkan-supported storage class semantics bit set (UniformMemory, WorkgroupMemory, ImageMemory, or OutputMemory) must use a non-relaxed memory order (Acquire, Release, or AcquireRelease)\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-MemorySemantics-10872",
      VulkanPredicate.MakeAvailableRelease,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-MemorySemantics-10872: \"MemorySemantics with MakeAvailable bit set must use Release or AcquireRelease memory order\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-MemorySemantics-10873",
      VulkanPredicate.MakeVisibleAcquire,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-MemorySemantics-10873: \"MemorySemantics with MakeVisible bit set must use Acquire or AcquireRelease memory order\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-MemorySemantics-10874",
      VulkanPredicate.BarrierNoVolatile,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-MemorySemantics-10874: \"MemorySemantics with Volatile bit set must not be used with barrier instructions (OpControlBarrier or OpMemoryBarrier)\""
    )
  )

  private def chunk2: Vec[VulkanCheck.VulkanRule] = Vec(
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-UnequalMemorySemantics-10875",
      VulkanPredicate.CompareExchangeUnequalNoRelease,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-UnequalMemorySemantics-10875: \"UnequalMemorySemantics of OpAtomicCompareExchange must not use Release or AcquireRelease memory order\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-UnequalMemorySemantics-10876",
      VulkanPredicate.CompareExchangeUnequalStronger,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-UnequalMemorySemantics-10876: \"UnequalMemorySemantics of OpAtomicCompareExchange must not use a stronger memory order than the corresponding EqualMemorySemantics\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-UnequalMemorySemantics-10877",
      VulkanPredicate.CompareExchangeUnequalStorage,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-UnequalMemorySemantics-10877: \"UnequalMemorySemantics of OpAtomicCompareExchange must not have any Vulkan-supported storage class semantics bit set (UniformMemory, WorkgroupMemory, ImageMemory, or OutputMemory) unless this bit is also set in the corresponding EqualMemorySemantics\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-UnequalMemorySemantics-10878",
      VulkanPredicate.CompareExchangeUnequalMakeVisible,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-UnequalMemorySemantics-10878: \"UnequalMemorySemantics of OpAtomicCompareExchange must not have MakeVisible bit set unless this bit is also set in the corresponding EqualMemorySemantics\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-UnequalMemorySemantics-10879",
      VulkanPredicate.CompareExchangeUnequalVolatile,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-UnequalMemorySemantics-10879: \"UnequalMemorySemantics of OpAtomicCompareExchange must have Volatile bit set if and only if this bit is also set in the corresponding EqualMemorySemantics\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-PushConstant-06675",
      VulkanPredicate.StorageBlockStruct(
        Vec(StorageClass.PushConstant.toLong, StorageClass.StorageBuffer.toLong),
        Vec(Decoration.Block.toLong)
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-PushConstant-06675: \"Any variable in the PushConstant or StorageBuffer storage class must be decorated as Block\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Uniform-06676",
      VulkanPredicate.StorageBlockStruct(
        Vec(StorageClass.Uniform.toLong),
        Vec(Decoration.Block.toLong, Decoration.BufferBlock.toLong)
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Uniform-06676: \"Any variable in the Uniform Storage Class must be decorated as Block or BufferBlock\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-UniformConstant-06677",
      VulkanPredicate.DescriptorDecorated(Vec(
        StorageClass.UniformConstant.toLong,
        StorageClass.StorageBuffer.toLong,
        StorageClass.Uniform.toLong
      )),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-UniformConstant-06677: \"Any variable in the UniformConstant, StorageBuffer, or Uniform Storage Class must be decorated with DescriptorSet, Binding, or BuiltIn with SamplerHeapEXT or ResourceHeapEXT\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-InputAttachmentIndex-06678",
      VulkanPredicate.InputAttachmentStorageClass,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-InputAttachmentIndex-06678: \"Variables decorated with InputAttachmentIndex must be in the UniformConstant Storage Class\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-DescriptorSet-06491",
      VulkanPredicate.DescriptorStorageCorrespondence,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-DescriptorSet-06491: \"If a variable is decorated by DescriptorSet or Binding, the Storage Class must correspond to an entry in Shader Resource and Storage Class Correspondence\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Input-07290",
      VulkanPredicate.BoolInterfaceBuiltIn,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Input-07290: \"Variables with a Storage Class of Input or Output and a type of OpTypeBool must be decorated with the BuiltIn decoration\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-OpUntypedVariableKHR-11167",
      VulkanPredicate.UntypedVariableDataType,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-OpUntypedVariableKHR-11167: \"Any OpUntypedVariableKHR with a Storage Class other than UniformConstant must have a Data Type operand specified\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-OpUntypedVariableKHR-11347",
      VulkanPredicate.UntypedUniformConstantHeap,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-OpUntypedVariableKHR-11347: \"Any OpUntypedVariableKHR in the UniformConstant storage class without a Data Type must be decorated with SamplerHeapEXT or ResourceHeapEXT\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-OpTypeFloat-10370",
      VulkanPredicate.FloatEncodingInterface(Vec(FPEncoding.BFloat16KHR.toLong)),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-OpTypeFloat-10370: \"Variables with a type of OpTypeFloat and an encoding of BFloat16KHR must not be declared with a Storage Class of Input or Output\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-OpTypeFloat-10823",
      VulkanPredicate.FloatEncodingInterface(Vec(FPEncoding.Float8E4M3EXT.toLong, FPEncoding.Float8E5M2EXT.toLong)),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-OpTypeFloat-10823: \"Variables with a type of OpTypeFloat and an encoding of Float8E4M3EXT or Float8E5M2EXT must not be declared with a Storage Class of Input or Output\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Result-11336",
      VulkanPredicate.LoadDescriptorDecorated("Sampler"),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Result-11336: \"If the Result Type operand of OpLoad is OpTypeSampler, Pointer must be derived from a variable decorated with Binding and DescriptorSet, or decorated with BuiltIn and SamplerHeapEXT\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Result-11337",
      VulkanPredicate.LoadDescriptorDecorated("Image"),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Result-11337: \"If the Result Type operand of OpLoad is OpTypeImage, Pointer must be derived from a variable decorated with Binding and DescriptorSet, or decorated with BuiltIn and ResourceHeapEXT\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Result-11339",
      VulkanPredicate.LoadDescriptorDecorated("AccelerationStructure"),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Result-11339: \"If the Result Type operand of OpLoad is OpTypeAccelerationStructureKHR, and Pointer is not in the Private or Function Storage Class, Pointer must be derived from a variable decorated with Binding and DescriptorSet, or decorated with BuiltIn and ResourceHeapEXT\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-OpTypeUntypedPointerKHR-11417",
      VulkanPredicate.UntypedPointerStorage(Vec(
        StorageClass.Image.toLong,
        StorageClass.UniformConstant.toLong,
        StorageClass.Workgroup.toLong,
        StorageClass.StorageBuffer.toLong,
        StorageClass.Uniform.toLong,
        StorageClass.PushConstant.toLong,
        StorageClass.PhysicalStorageBuffer.toLong
      )),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-OpTypeUntypedPointerKHR-11417: \"The Storage Class of OpTypeUntypedPointerKHR must be Image, UniformConstant,Workgroup, StorageBuffer, Uniform, PushConstant, or PhysicalStorageBuffer\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-OpTypeImage-06924",
      VulkanPredicate.StoreOpaqueObject,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-OpTypeImage-06924: \"Objects of types OpTypeImage, OpTypeSampler, OpTypeSampledImage, OpTypeAccelerationStructureKHR, OpTypeTensorARM, and arrays of these types must not be stored to or modified\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Uniform-06925",
      VulkanPredicate.StoreUniformBlock,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Uniform-06925: \"Any variable in the Uniform Storage Class decorated as Block must not be stored to or modified\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-OpTypeRuntimeArray-04680",
      VulkanPredicate.RuntimeArrayInstantiation,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-OpTypeRuntimeArray-04680: \"OpTypeRuntimeArray must only be instantiated by a variable as\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-OpArrayLength-11805",
      VulkanPredicate.ArrayLengthUniformBlock,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-OpArrayLength-11805: \"OpArrayLength and OpUntypedArrayLengthKHR must not be used with an OpTypeRuntimeArray that is the last member of a Block-decorated OpTypeStruct in the Uniform storage Storage Class\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-None-04667",
      VulkanPredicate.StructOpaque,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-None-04667: \"If the DescriptorHeapEXT capability is not declared, structure types must not contain opaque types\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-None-04686",
      VulkanPredicate.AtomicPointerStorage(Vec(
        StorageClass.Uniform.toLong,
        StorageClass.Workgroup.toLong,
        StorageClass.Image.toLong,
        StorageClass.StorageBuffer.toLong,
        StorageClass.PhysicalStorageBuffer.toLong,
        StorageClass.TaskPayloadWorkgroupEXT.toLong
      )),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-None-04686: \"The Pointer operand of all atomic instructions must have a Storage Class limited to Uniform, Workgroup, Image, StorageBuffer, PhysicalStorageBuffer, or TaskPayloadWorkgroupEXT\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Base-07650",
      VulkanPredicate.PtrAccessChainStorage(Vec(
        StorageClass.Workgroup.toLong,
        StorageClass.StorageBuffer.toLong,
        StorageClass.PhysicalStorageBuffer.toLong
      )),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Base-07650: \"The Base operand of OpPtrAccessChain or OpUntypedPtrAccessChainKHR must have a storage class of Workgroup, StorageBuffer, or PhysicalStorageBuffer\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Base-07651",
      VulkanPredicate.PtrAccessChainCapability(StorageClass.Workgroup.toLong, Vec(Capability.VariablePointers.toLong)),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Base-07651: \"If the Base operand of OpPtrAccessChain or OpUntypedPtrAccessChainKHR has a Workgroup Storage Class, then the VariablePointers capability must be declared\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Base-07652",
      VulkanPredicate.PtrAccessChainCapability(
        StorageClass.StorageBuffer.toLong,
        Vec(Capability.VariablePointers.toLong, Capability.VariablePointersStorageBuffer.toLong)
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Base-07652: \"If the Base operand of OpPtrAccessChain or OpUntypedPtrAccessChainKHR has a StorageBuffer Storage Class, then the VariablePointers or VariablePointersStorageBuffer capability must be declared\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-OpTypeImage-04656",
      VulkanPredicate.ImageSampledType,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-OpTypeImage-04656: \"must declare a scalar 32-bit float, 64-bit integer, or 32-bit integer type for the\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-OpTypeSampledImage-06671",
      VulkanPredicate.SampledImageSampled,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-OpTypeSampledImage-06671: \"OpTypeSampledImage must have a OpTypeImage with a \u201cSampled\u201d operand of 1 (sampled image)\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Image-04965",
      VulkanPredicate.ImageFormatMatch,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Image-04965: \"The SPIR-V Type of the Image Format operand of an OpTypeImage must match the Sampled Type, as defined in Image Format and Type Matching\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-OpImageTexelPointer-04658",
      VulkanPredicate.TexelPointerAtomicFormat(untyped = false),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-OpImageTexelPointer-04658: \"If an OpImageTexelPointer is used in an atomic operation, the image type of the image parameter to OpImageTexelPointer must have an image format of R64i, R64ui, R32f, R32i, or R32ui\""
    )
  )

  private def chunk3: Vec[VulkanCheck.VulkanRule] = Vec(
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-OpUntypedImageTexelPointerEXT-11416",
      VulkanPredicate.TexelPointerAtomicFormat(untyped = true),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-OpUntypedImageTexelPointerEXT-11416: \"If an OpUntypedImageTexelPointerEXT instruction is used in an atomic operation, the image type operand must have an image format of R64i, R64ui, R32f, R32i, or R32ui\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-OpImageQuerySizeLod-04659",
      VulkanPredicate.ImageQuerySampled,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-OpImageQuerySizeLod-04659: \"OpImageQuerySizeLod, OpImageQueryLod, and OpImageQueryLevels must only consume an \u201cImage\u201d operand whose type has its \u201cSampled\u201d operand set to 1\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-OpTypeImage-06214",
      VulkanPredicate.SubpassDataShape,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-OpTypeImage-06214: \"An OpTypeImage with a \u201cDim\u201d operand of SubpassData must have an \u201cArrayed\u201d operand of 0 (non-arrayed) and a \u201cSampled\u201d operand of 2 (storage image)\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-SubpassData-04660",
      VulkanPredicate.SubpassDataCoordinates,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-SubpassData-04660: \"coordinates used for a SubpassData must be the\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Offset-04865",
      VulkanPredicate.ImageOffsetSampled,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Offset-04865: \"Any image instruction which uses an Offset, ConstOffset, or ConstOffsets image operand, must only consume a \u201cSampled Image\u201d operand whose type has its \u201cSampled\u201d operand set to 1\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-OpImageGather-04664",
      VulkanPredicate.ImageGatherComponentConstant,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-OpImageGather-04664: \"The \u201cComponent\u201d operand of OpImageGather, and OpImageSparseGather must be the\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-OpImage-04777",
      VulkanPredicate.ImageDrefNot3D,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-OpImage-04777: \"OpImage*Dref* instructions must not consume an image whose Dim is 3D\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Result-04780",
      VulkanPredicate.ImageReadResultVector,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Result-04780: \"The Result Type operand of any OpImageRead or OpImageSparseRead instruction must be a vector of four components\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Location-06672",
      VulkanPredicate.DecorationStorageClass(
        Vec(Decoration.Location.toLong, Decoration.Component.toLong),
        Vec(
          StorageClass.Input.toLong,
          StorageClass.Output.toLong,
          StorageClass.RayPayloadKHR.toLong,
          StorageClass.IncomingRayPayloadKHR.toLong,
          StorageClass.HitAttributeKHR.toLong,
          StorageClass.HitObjectAttributeNV.toLong,
          StorageClass.CallableDataKHR.toLong,
          StorageClass.IncomingCallableDataKHR.toLong,
          StorageClass.ShaderRecordBufferKHR.toLong
        )
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Location-06672: \"The Location or Component decorations must only be used with the Input, Output, RayPayloadKHR, IncomingRayPayloadKHR, HitAttributeKHR, HitObjectAttributeNV, CallableDataKHR, IncomingCallableDataKHR, or ShaderRecordBufferKHR storage classes\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Location-04916",
      VulkanPredicate.LocationRequiredNonStruct,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Location-04916: \"The Location decorations must be used on user-defined variables\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Location-04917",
      VulkanPredicate.LocationRequiredStruct,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Location-04917: \"If a user-defined variable is not a pointer to a Block decorated OpTypeStruct, then the variable must have a Location decoration\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Location-04918",
      VulkanPredicate.MemberLocationForbidden,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Location-04918: \"If a user-defined variable has a Location decoration, and the variable is a pointer to a OpTypeStruct, then the members of that structure must not have Location decorations\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Location-04919",
      VulkanPredicate.MemberLocationRequired,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Location-04919: \"If a user-defined variable does not have a Location decoration, and the variable is a pointer to a Block decorated OpTypeStruct, then each member of the struct must have a Location decoration\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-PerVertexKHR-06777",
      VulkanPredicate.PerVertexInput,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-PerVertexKHR-06777: \"The PerVertexKHR decoration must only be used on variables with the Input Storage Class in a fragment shader\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Input-06778",
      VulkanPredicate.PerVertexFragmentArray,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Input-06778: \"Variables with a Storage Class of Input in a fragment shader stage that are decorated with PerVertexKHR must be declared as arrays\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Component-10583",
      VulkanPredicate.ComponentTypeAllowed,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Component-10583: \"The Component decorations must not be used with any type that is not a scalar, vector, array of scalars or vectors, or an array of arrays of scalars or vectors\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Component-04921",
      VulkanPredicate.ComponentFits(doubled = false),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Component-04921: \"If the Component decoration is used on a variable that has a vector type with a Component Type with a Width that is less than or equal to 32, the sum of its Component Count and the Component decoration value must be less than or equal to 4\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Component-04922",
      VulkanPredicate.ComponentFits(doubled = true),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Component-04922: \"If the Component decoration is used on a variable that has a vector type with a Component Type with a Width that is equal to 64, the sum of two times its Component Count and the Component decoration value must be less than or equal to 4\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Component-04923",
      VulkanPredicate.ComponentValue64,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Component-04923: \"The Component decorations value must not be 1 or 3 for scalar or two-component 64-bit data types\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Component-07703",
      VulkanPredicate.ComponentVector64,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Component-07703: \"The Component decorations must not be used for a 64-bit vector type with more than two components\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Execution-10584",
      VulkanPredicate.ComponentArrayOfArrays(StorageClass.Input.toLong),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Execution-10584: \"If the Execution Model of an entry point is not TessellationControl or Geometry, its interface definition must not include any variables in the Input storage class decorated with Component that are arrays of arrays of scalars or vectors\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Execution-10585",
      VulkanPredicate.ComponentArrayOfArrays(StorageClass.Output.toLong),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Execution-10585: \"If the Execution Model of an entry point is not MeshNV, its interface definition must not include any variables in the Output storage class decorated with Component that are arrays of arrays of scalars or vectors\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Output-10586",
      VulkanPredicate.InterfaceSlotOverlap(
        StorageClass.Output.toLong,
        Vec(
          ExecutionModel.Vertex.toLong,
          ExecutionModel.TessellationControl.toLong,
          ExecutionModel.TessellationEvaluation.toLong,
          ExecutionModel.Geometry.toLong
        ),
        sameIndex = false
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Output-10586: \"Variables in the Output storage class in the Vertex, TessellationControl, TessellationEvaluation, or Geometry execution model must not have overlapping Component and Location decorations as defined by Location and Component Assignment\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Output-10587",
      VulkanPredicate.InterfaceSlotOverlap(
        StorageClass.Output.toLong,
        Vec(ExecutionModel.Fragment.toLong),
        sameIndex = true
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Output-10587: \"Variables in the Output storage class in the Fragment execution model must not have both identical Index decorations and overlapping Component and Location decorations as defined by Location and Component Assignment\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Input-10588",
      VulkanPredicate.InterfaceSlotOverlap(
        StorageClass.Input.toLong,
        Vec(
          ExecutionModel.TessellationControl.toLong,
          ExecutionModel.TessellationEvaluation.toLong,
          ExecutionModel.Geometry.toLong,
          ExecutionModel.Fragment.toLong
        ),
        sameIndex = false
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Input-10588: \"Variables in the Input storage class in the TessellationControl, TessellationEvaluation, Geometry, or Fragment execution model must not have overlapping Component and Location decorations as defined by Location and Component Assignment\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Input-10604",
      VulkanPredicate.InputInterpolationConflict,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Input-10604: \"Any variable in the Input storage class in the Fragment execution model must not have an assigned Location shared with another variable with different decorations for PerVertexKHR, Flat, NoPerspective, Sample, or Centroid\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-OpEntryPoint-08721",
      VulkanPredicate.InterfaceSlotOverlap(StorageClass.Input.toLong, Vec(), sameIndex = false),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-OpEntryPoint-08721: \"Each OpEntryPoint must not have more than one Input variable assigned the same Component word inside a Location slot, either explicitly or implicitly\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-UniformBufferArrayDynamicIndexing-10127",
      VulkanPredicate.DynamicIndexing("UniformBuffer", Capability.UniformBufferArrayDynamicIndexing.toLong),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-UniformBufferArrayDynamicIndexing-10127: \"If the UniformBufferArrayDynamicIndexing capability is not declared, and an instruction accesses memory through a uniform buffer, the uniform buffer through which that memory is accessed must be determined by constant integral expressions\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-SampledImageArrayDynamicIndexing-10128",
      VulkanPredicate.DynamicIndexing("SampledImage", Capability.SampledImageArrayDynamicIndexing.toLong),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-SampledImageArrayDynamicIndexing-10128: \"If the SampledImageArrayDynamicIndexing capability is not declared, and an instruction accesses memory through a sampled image or sampler, the sampled image or sampler through which that memory is accessed must be determined by constant integral expressions\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-StorageBufferArrayDynamicIndexing-10129",
      VulkanPredicate.DynamicIndexing("StorageBuffer", Capability.StorageBufferArrayDynamicIndexing.toLong),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-StorageBufferArrayDynamicIndexing-10129: \"If the StorageBufferArrayDynamicIndexing capability is not declared, and an instruction accesses memory through a storage buffer, the storage buffer through which that memory is accessed must be determined by constant integral expressions\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-StorageImageArrayDynamicIndexing-10130",
      VulkanPredicate.DynamicIndexing("StorageImage", Capability.StorageImageArrayDynamicIndexing.toLong),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-StorageImageArrayDynamicIndexing-10130: \"If the StorageImageArrayDynamicIndexing capability is not declared, and an instruction accesses memory through a storage image, the storage image through which that memory is accessed must be determined by constant integral expressions\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-InputAttachmentArrayDynamicIndexing-10131",
      VulkanPredicate.DynamicIndexing("InputAttachment", Capability.InputAttachmentArrayDynamicIndexing.toLong),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-InputAttachmentArrayDynamicIndexing-10131: \"If the InputAttachmentArrayDynamicIndexing capability is not declared, and an instruction accesses memory through an input attachment, the input attachment through which that memory is accessed must be determined by constant integral expressions\""
    )
  )

  private def chunk4: Vec[VulkanCheck.VulkanRule] = Vec(
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-UniformTexelBufferArrayDynamicIndexing-10132",
      VulkanPredicate.DynamicIndexing("UniformTexelBuffer", Capability.UniformTexelBufferArrayDynamicIndexing.toLong),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-UniformTexelBufferArrayDynamicIndexing-10132: \"If the UniformTexelBufferArrayDynamicIndexing capability is not declared, and an instruction accesses memory through a uniform texel buffer, the uniform texel buffer through which that memory is accessed must be determined by constant integral expressions\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-StorageTexelBufferArrayDynamicIndexing-10133",
      VulkanPredicate.DynamicIndexing("StorageTexelBuffer", Capability.StorageTexelBufferArrayDynamicIndexing.toLong),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-StorageTexelBufferArrayDynamicIndexing-10133: \"If the StorageTexelBufferArrayDynamicIndexing capability is not declared, and an instruction accesses memory through a storage texel buffer, the storage texel buffer through which that memory is accessed must be determined by constant integral expressions\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Offset-04687",
      VulkanPredicate.OffsetAligned(64L),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Offset-04687: \"Output variables or block members decorated with Offset that have a 64-bit type, or a composite type containing a 64-bit type, must specify an Offset value aligned to a 8 byte boundary\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Offset-04689",
      VulkanPredicate.OffsetBlockSize,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Offset-04689: \"The size of any output block containing any member decorated with Offset that is a 64-bit type must be a multiple of 8\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Offset-04690",
      VulkanPredicate.OffsetFirstMember,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Offset-04690: \"The first member of an output block specifying a Offset decoration must specify a Offset value that is aligned to an 8 byte boundary if that block contains any member decorated with Offset and is a 64-bit type\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Offset-04691",
      VulkanPredicate.OffsetAligned(32L),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Offset-04691: \"Output variables or block members decorated with Offset that have a 32-bit type, or a composite type contains a 32-bit type, must specify an Offset value aligned to a 4 byte boundary\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Offset-04692",
      VulkanPredicate.OffsetBaseTypes,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Offset-04692: \"Output variables, blocks or block members decorated with Offset must only contain base types that have components that are either 32-bit or 64-bit in size\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Offset-04716",
      VulkanPredicate.XfbCapture,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Offset-04716: \"Only variables or block members in the output interface decorated with Offset can be captured for transform feedback, and those variables or block members must also be decorated with XfbBuffer and XfbStride, or inherit XfbBuffer and XfbStride decorations from a block containing them\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-XfbBuffer-04693",
      VulkanPredicate.XfbBufferStride,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-XfbBuffer-04693: \"All variables or block members in the output interface of the entry point being compiled decorated with a specific XfbBuffer value must all be decorated with identical XfbStride values\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Stream-04694",
      VulkanPredicate.XfbBufferStream,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Stream-04694: \"If any variables or block members in the output interface of the entry point being compiled are decorated with Stream, then all variables belonging to the same XfbBuffer must specify the same Stream value\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-XfbBuffer-04696",
      VulkanPredicate.XfbBufferOverlap,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-XfbBuffer-04696: \"For any two variables or block members in the output interface of the entry point being compiled with the same XfbBuffer value, the ranges determined by the Offset decoration and the size of the type must not overlap\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-XfbBuffer-04697",
      VulkanPredicate.XfbBufferMemberConsistent,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-XfbBuffer-04697: \"All block members in the output interface of the entry point being compiled that are in the same block and have a declared or inherited XfbBuffer decoration must specify the same XfbBuffer value\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-BuiltIn-04668",
      VulkanPredicate.BuiltInAllowed(Vec(
        BuiltIn.BaryCoordKHR.toLong,
        BuiltIn.BaryCoordNoPerspAMD.toLong,
        BuiltIn.BaryCoordNoPerspCentroidAMD.toLong,
        BuiltIn.BaryCoordNoPerspKHR.toLong,
        BuiltIn.BaryCoordNoPerspSampleAMD.toLong,
        BuiltIn.BaryCoordPullModelAMD.toLong,
        BuiltIn.BaryCoordSmoothAMD.toLong,
        BuiltIn.BaryCoordSmoothCentroidAMD.toLong,
        BuiltIn.BaryCoordSmoothSampleAMD.toLong,
        BuiltIn.BaseInstance.toLong,
        BuiltIn.BaseVertex.toLong,
        BuiltIn.ClipDistance.toLong,
        BuiltIn.ClipDistancePerViewNV.toLong,
        BuiltIn.ClusterIDNV.toLong,
        BuiltIn.CoreCountARM.toLong,
        BuiltIn.CoreIDARM.toLong,
        BuiltIn.CoreMaxIDARM.toLong,
        BuiltIn.CullDistance.toLong,
        BuiltIn.CullDistancePerViewNV.toLong,
        BuiltIn.CullMaskKHR.toLong,
        BuiltIn.CullPrimitiveEXT.toLong,
        BuiltIn.CurrentRayTimeNV.toLong,
        BuiltIn.DeviceIndex.toLong,
        BuiltIn.DrawIndex.toLong,
        BuiltIn.FragCoord.toLong,
        BuiltIn.FragDepth.toLong,
        BuiltIn.FragInvocationCountEXT.toLong,
        BuiltIn.FragSizeEXT.toLong,
        BuiltIn.FragStencilRefEXT.toLong,
        BuiltIn.FrontFacing.toLong,
        BuiltIn.FullyCoveredEXT.toLong,
        BuiltIn.GlobalInvocationId.toLong,
        BuiltIn.HelperInvocation.toLong,
        BuiltIn.HitIsLSSNV.toLong,
        BuiltIn.HitIsSphereNV.toLong,
        BuiltIn.HitKindKHR.toLong,
        BuiltIn.HitLSSPositionsNV.toLong,
        BuiltIn.HitLSSRadiiNV.toLong,
        BuiltIn.HitSpherePositionNV.toLong,
        BuiltIn.HitSphereRadiusNV.toLong,
        BuiltIn.HitTNV.toLong,
        BuiltIn.HitTriangleVertexPositionsKHR.toLong,
        BuiltIn.IncomingRayFlagsKHR.toLong,
        BuiltIn.InstanceCustomIndexKHR.toLong,
        BuiltIn.InstanceId.toLong,
        BuiltIn.InstanceIndex.toLong,
        BuiltIn.InvocationId.toLong,
        BuiltIn.LaunchIdKHR.toLong,
        BuiltIn.LaunchSizeKHR.toLong,
        BuiltIn.Layer.toLong,
        BuiltIn.LayerPerViewNV.toLong,
        BuiltIn.LocalInvocationId.toLong,
        BuiltIn.LocalInvocationIndex.toLong,
        BuiltIn.MeshViewCountNV.toLong,
        BuiltIn.MeshViewIndicesNV.toLong,
        BuiltIn.NumSubgroups.toLong,
        BuiltIn.NumWorkgroups.toLong,
        BuiltIn.ObjectRayDirectionKHR.toLong,
        BuiltIn.ObjectRayOriginKHR.toLong,
        BuiltIn.ObjectToWorldKHR.toLong,
        BuiltIn.PatchVertices.toLong,
        BuiltIn.PointCoord.toLong,
        BuiltIn.PointSize.toLong,
        BuiltIn.Position.toLong,
        BuiltIn.PositionPerViewNV.toLong,
        BuiltIn.PrimitiveCountNV.toLong,
        BuiltIn.PrimitiveId.toLong,
        BuiltIn.PrimitiveIndicesNV.toLong,
        BuiltIn.PrimitiveLineIndicesEXT.toLong,
        BuiltIn.PrimitivePointIndicesEXT.toLong,
        BuiltIn.PrimitiveShadingRateKHR.toLong,
        BuiltIn.PrimitiveTriangleIndicesEXT.toLong,
        BuiltIn.RayGeometryIndexKHR.toLong,
        BuiltIn.RayTmaxKHR.toLong,
        BuiltIn.RayTminKHR.toLong,
        BuiltIn.SampleId.toLong,
        BuiltIn.SampleMask.toLong,
        BuiltIn.SamplePosition.toLong,
        BuiltIn.ShaderIndexAMDX.toLong,
        BuiltIn.ShadingRateKHR.toLong,
        BuiltIn.SMCountNV.toLong,
        BuiltIn.SMIDNV.toLong,
        BuiltIn.SubgroupEqMask.toLong,
        BuiltIn.SubgroupGeMask.toLong,
        BuiltIn.SubgroupGtMask.toLong,
        BuiltIn.SubgroupId.toLong,
        BuiltIn.SubgroupLeMask.toLong,
        BuiltIn.SubgroupLocalInvocationId.toLong,
        BuiltIn.SubgroupLtMask.toLong,
        BuiltIn.SubgroupSize.toLong,
        BuiltIn.TaskCountNV.toLong,
        BuiltIn.TessCoord.toLong,
        BuiltIn.TessLevelInner.toLong,
        BuiltIn.TessLevelOuter.toLong,
        BuiltIn.TileApronSizeQCOM.toLong,
        BuiltIn.TileDimensionQCOM.toLong,
        BuiltIn.TileOffsetQCOM.toLong,
        BuiltIn.VertexIndex.toLong,
        BuiltIn.ViewIndex.toLong,
        BuiltIn.ViewportIndex.toLong,
        BuiltIn.ViewportMaskNV.toLong,
        BuiltIn.ViewportMaskPerViewNV.toLong,
        BuiltIn.WarpIDARM.toLong,
        BuiltIn.WarpIDNV.toLong,
        BuiltIn.WarpMaxIDARM.toLong,
        BuiltIn.WarpsPerSMNV.toLong,
        BuiltIn.WorkgroupId.toLong,
        BuiltIn.WorkgroupSize.toLong,
        BuiltIn.WorldRayDirectionKHR.toLong,
        BuiltIn.WorldRayOriginKHR.toLong,
        BuiltIn.WorldToObjectKHR.toLong
      )),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-BuiltIn-04668: \"Any BuiltIn decoration not listed in Built-In Variables must not be used\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-None-10684",
      VulkanPredicate.ExplicitLayout,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-None-10684: \"All variables must have valid explicit layout decorations as described in Shader Interfaces\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-FPRoundingMode-04675",
      VulkanPredicate.FPRoundingModeAllowed(Vec(FPRoundingMode.RTE.toLong, FPRoundingMode.RTZ.toLong)),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-FPRoundingMode-04675: \"Rounding modes other than round-to-nearest-even and round-towards-zero must not be used for the FPRoundingMode decoration\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Invariant-04677",
      VulkanPredicate.InvariantStorage,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Invariant-04677: \"Variables decorated with Invariant and variables with structure types that have any members decorated with Invariant must be in the Output or Input Storage Class\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-OpGroupNonUniformBallotBitCount-04685",
      VulkanPredicate.GroupBallotBitCountOperation,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-OpGroupNonUniformBallotBitCount-04685: \"If OpGroupNonUniformBallotBitCount is used, the group operation must be limited to Reduce, InclusiveScan, or ExclusiveScan\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Function-04681",
      VulkanPredicate.SpecializationConstantVariable("Array"),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Function-04681: \"A type T that is an array sized with a specialization constant must neither be, nor be contained in, the type T2 of a variable V, unless either\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Function-12294",
      VulkanPredicate.SpecializationConstantVariable("Vector"),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Function-12294: \"A type T that is a vector sized with a specialization constant must neither be, nor be contained in, the type T2 of a variable V, unless either\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-OpEntryPoint-08722",
      VulkanPredicate.InterfaceSlotOverlap(StorageClass.Output.toLong, Vec(), sameIndex = true),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-OpEntryPoint-08722: \"Each OpEntryPoint must not have more than one Output variable assigned the same Component word inside a Location slot, either explicitly or implicitly\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-x-06429",
      VulkanPredicate.ComputeWorkGroupDimensionLimit(0, "maxComputeWorkGroupSize[0]"),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-x-06429: \"In compute shaders using the GLCompute Execution Model the x size in LocalSize or LocalSizeId must be less than or equal to VkPhysicalDeviceLimits::maxComputeWorkGroupSize[0]\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-y-06430",
      VulkanPredicate.ComputeWorkGroupDimensionLimit(1, "maxComputeWorkGroupSize[1]"),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-y-06430: \"In compute shaders using the GLCompute Execution Model the y size in LocalSize or LocalSizeId must be less than or equal to VkPhysicalDeviceLimits::maxComputeWorkGroupSize[1]\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-z-06431",
      VulkanPredicate.ComputeWorkGroupDimensionLimit(2, "maxComputeWorkGroupSize[2]"),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-z-06431: \"In compute shaders using the GLCompute Execution Model the z size in LocalSize or LocalSizeId must be less than or equal to VkPhysicalDeviceLimits::maxComputeWorkGroupSize[2]\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-x-06432",
      VulkanPredicate.ComputeWorkGroupInvocationsLimit,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-x-06432: \"In compute shaders using the GLCompute Execution Model the product of x size, y size, and z size in LocalSize or LocalSizeId must be less than or equal to VkPhysicalDeviceLimits::maxComputeWorkGroupInvocations\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-LocalSizeId-06434",
      VulkanPredicate.LocalSizeIdMaintenance4,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-LocalSizeId-06434: \"If Execution Mode LocalSizeId is used, maintenance4 must be enabled\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-Workgroup-06530",
      VulkanPredicate.ComputeSharedMemoryLimit,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-Workgroup-06530: \"The sum of size in bytes for variables and padding in the Workgroup Storage Class in the GLCompute Execution Model must be less than or equal to maxComputeSharedMemorySize\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-storageBuffer16BitAccess-11161",
      VulkanPredicate.StorageWidth(
        Vec(
          StorageClass.StorageBuffer.toLong,
          StorageClass.ShaderRecordBufferKHR.toLong,
          StorageClass.PhysicalStorageBuffer.toLong
        ),
        16L,
        "storageBuffer16BitAccess",
        "storageBuffer8BitAccess",
        untypedEscape = true,
        block = false
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-storageBuffer16BitAccess-11161: \"If storageBuffer16BitAccess is VK_FALSE, then objects containing 16-bit integer or 16-bit floating-point elements must not have Storage Class of StorageBuffer, ShaderRecordBufferKHR, or PhysicalStorageBuffer\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-uniformAndStorageBuffer16BitAccess-06332",
      VulkanPredicate.StorageWidth(
        Vec(StorageClass.Uniform.toLong),
        16L,
        "uniformAndStorageBuffer16BitAccess",
        "uniformAndStorageBuffer8BitAccess",
        untypedEscape = true,
        block = true
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-uniformAndStorageBuffer16BitAccess-06332: \"If uniformAndStorageBuffer16BitAccess is VK_FALSE, then objects in the Uniform Storage Class with the Block decoration must not have 16-bit integer or 16-bit floating-point members\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-storagePushConstant16-06333",
      VulkanPredicate.StorageWidth(
        Vec(StorageClass.PushConstant.toLong),
        16L,
        "storagePushConstant16",
        "storagePushConstant8",
        untypedEscape = true,
        block = false
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-storagePushConstant16-06333: \"If storagePushConstant16 is VK_FALSE, then objects containing 16-bit integer or 16-bit floating-point elements must not have Storage Class of PushConstant\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-storageInputOutput16-11162",
      VulkanPredicate.StorageWidth(
        Vec(StorageClass.Input.toLong, StorageClass.Output.toLong),
        16L,
        "storageInputOutput16",
        "",
        untypedEscape = false,
        block = false
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-storageInputOutput16-11162: \"If storageInputOutput16 is VK_FALSE, then objects containing 16-bit integer or 16-bit floating-point elements must not have storage class of Input or Output\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-storageBuffer8BitAccess-06328",
      VulkanPredicate.StorageWidth(
        Vec(
          StorageClass.StorageBuffer.toLong,
          StorageClass.ShaderRecordBufferKHR.toLong,
          StorageClass.PhysicalStorageBuffer.toLong
        ),
        8L,
        "storageBuffer8BitAccess",
        "",
        untypedEscape = true,
        block = false
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-storageBuffer8BitAccess-06328: \"If storageBuffer8BitAccess is VK_FALSE, then objects containing an 8-bit integer element must not have Storage Class of StorageBuffer, ShaderRecordBufferKHR, or PhysicalStorageBuffer\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-uniformAndStorageBuffer8BitAccess-06329",
      VulkanPredicate.StorageWidth(
        Vec(StorageClass.Uniform.toLong),
        8L,
        "uniformAndStorageBuffer8BitAccess",
        "",
        untypedEscape = true,
        block = true
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-uniformAndStorageBuffer8BitAccess-06329: \"If uniformAndStorageBuffer8BitAccess is VK_FALSE, then objects in the Uniform Storage Class with the Block decoration must not have an 8-bit integer member\""
    )
  )

  private def chunk5: Vec[VulkanCheck.VulkanRule] = Vec(
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-storagePushConstant8-06330",
      VulkanPredicate.StorageWidth(
        Vec(StorageClass.PushConstant.toLong),
        8L,
        "storagePushConstant8",
        "",
        untypedEscape = true,
        block = false
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-storagePushConstant8-06330: \"If storagePushConstant8 is VK_FALSE, then objects containing an 8-bit integer element must not have Storage Class of PushConstant\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-None-06275",
      VulkanPredicate.GroupSubgroupExtendedTypes,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-None-06275: \"shaderSubgroupExtendedTypes must be enabled for group operations to use 8-bit integer, 16-bit integer, 64-bit integer, 16-bit floating-point, and vectors of these types\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-None-06278",
      VulkanPredicate.AtomicWidth(
        Vec(StorageClass.StorageBuffer.toLong, StorageClass.Uniform.toLong),
        "shaderBufferInt64Atomics"
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-None-06278: \"shaderBufferInt64Atomics must be enabled for 64-bit integer atomic operations to be supported on a Pointer with a Storage Class of StorageBuffer or Uniform\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-None-06279",
      VulkanPredicate.AtomicWidth(Vec(StorageClass.Workgroup.toLong), "shaderSharedInt64Atomics"),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-None-06279: \"shaderSharedInt64Atomics must be enabled for 64-bit integer atomic operations to be supported on a Pointer with a Storage Class of Workgroup\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-vulkanMemoryModel-06265",
      VulkanPredicate.MemoryScopeFeature(Scope.Device.toLong, "vulkanMemoryModel", "vulkanMemoryModelDeviceScope"),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-vulkanMemoryModel-06265: \"If the vulkanMemoryModel feature is enabled and the vulkanMemoryModelDeviceScope feature is not enabled, Device memory scope must not be used\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-vulkanMemoryModel-06266",
      VulkanPredicate.MemoryScopeFeature(Scope.QueueFamily.toLong, "", "vulkanMemoryModel"),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-vulkanMemoryModel-06266: \"If the vulkanMemoryModel feature is not enabled, QueueFamily memory scope must not be used\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-shaderSubgroupClock-06267",
      VulkanPredicate.ReadClockScopeFeature(Scope.Subgroup.toLong, "shaderSubgroupClock"),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-shaderSubgroupClock-06267: \"If the shaderSubgroupClock feature is not enabled, the Subgroup scope must not be used for OpReadClockKHR\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-shaderDeviceClock-06268",
      VulkanPredicate.ReadClockScopeFeature(Scope.Device.toLong, "shaderDeviceClock"),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-shaderDeviceClock-06268: \"If the shaderDeviceClock feature is not enabled, the Device scope must not be used for OpReadClockKHR\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-apiVersion-07954",
      VulkanPredicate.StorageImageFormatDecorated(write = true),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-apiVersion-07954: \"If VkPhysicalDeviceProperties::apiVersion is less than Vulkan 1.3, the VK_KHR_format_feature_flags2 extension is not supported, and the shaderStorageImageWriteWithoutFormat feature is not enabled, any variable created with a \u201cType\u201d of OpTypeImage that has a \u201cSampled\u201d operand of 2 and an \u201cImage Format\u201d operand of Unknown must be decorated with NonWritable\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-apiVersion-07955",
      VulkanPredicate.StorageImageFormatDecorated(write = false),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-apiVersion-07955: \"If VkPhysicalDeviceProperties::apiVersion is less than Vulkan 1.3, the VK_KHR_format_feature_flags2 extension is not supported, and the shaderStorageImageReadWithoutFormat feature is not enabled, any variable created with a \u201cType\u201d of OpTypeImage that has a \u201cSampled\u201d operand of 2 and an \u201cImage Format\u201d operand of Unknown must be decorated with NonReadable\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-None-09558",
      VulkanPredicate.SubpassDataInputAttachmentIndex,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-None-09558: \"If the dynamicRenderingLocalRead feature is not enabled, any variable created with a \u201cType\u201d of OpTypeImage that has a \u201cDim\u201d operand of SubpassData must be decorated with InputAttachmentIndex\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-None-06343",
      VulkanPredicate.SubgroupSupportedStage,
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-None-06343: \"Group operations with subgroup scope must not be used if the shader stage is not in subgroupSupportedStages\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-DerivativeGroupQuadsKHR-10151",
      VulkanPredicate.LocalSizeMultiple(ExecutionMode.DerivativeGroupQuadsKHR.toLong, Vec(0L, 1L), 2L),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-DerivativeGroupQuadsKHR-10151: \"For compute, mesh, or task shaders using the DerivativeGroupQuadsKHR execution mode, the first two dimensions of the local workgroup size must be a multiple of two\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-DerivativeGroupLinearKHR-10152",
      VulkanPredicate.LocalSizeMultiple(ExecutionMode.DerivativeGroupLinearKHR.toLong, Vec(), 4L),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-DerivativeGroupLinearKHR-10152: \"For compute, mesh, or task shaders using the DerivativeGroupLinearKHR execution mode, the product of the dimensions of the local workgroup size must be a multiple of four\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Scope-12243",
      VulkanPredicate.InstructionScopeLimited(
        "OpTypeCooperativeMatrixKHR",
        Vec(Scope.Workgroup.toLong, Scope.Subgroup.toLong)
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Scope-12243: \"The Scope operand of OpTypeCooperativeMatrixKHR must be limited to Workgroup or Subgroup\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-OpReadClockKHR-04652",
      VulkanPredicate.ScopeLimited(VulkanFacts.ScopeRole.Clock, Vec(Scope.Subgroup.toLong, Scope.Device.toLong)),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-OpReadClockKHR-04652: \"Scope for OpReadClockKHR must be limited to Subgroup or Device\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Pointer-08973",
      VulkanPredicate.CooperativeMatrixPointerStorage(Vec(
        StorageClass.Workgroup.toLong,
        StorageClass.StorageBuffer.toLong,
        StorageClass.PhysicalStorageBuffer.toLong
      )),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Pointer-08973: \"The Storage Class of the Pointer operand to OpCooperativeMatrixLoadKHR or OpCooperativeMatrixStoreKHR must be limited to Workgroup, StorageBuffer, or PhysicalStorageBuffer\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06767",
      VulkanPredicate.ExecutionModeRequiresFeature(
        Vec(ExecutionMode.EarlyAndLateFragmentTestsAMD.toLong),
        "shaderEarlyAndLateFragmentTests"
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06767: \"If the shaderEarlyAndLateFragmentTests feature is not enabled, the EarlyAndLateFragmentTestsEXT Execution Mode must not be used\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06768",
      VulkanPredicate.ExecutionModeRequiresFeature(
        Vec(ExecutionMode.StencilRefUnchangedFrontAMD.toLong),
        "shaderEarlyAndLateFragmentTests"
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06768: \"If the shaderEarlyAndLateFragmentTests feature is not enabled, the StencilRefUnchangedFrontEXT Execution Mode must not be used\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06769",
      VulkanPredicate.ExecutionModeRequiresFeature(
        Vec(ExecutionMode.StencilRefUnchangedBackAMD.toLong),
        "shaderEarlyAndLateFragmentTests"
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06769: \"If the shaderEarlyAndLateFragmentTests feature is not enabled, the StencilRefUnchangedBackEXT Execution Mode must not be used\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06770",
      VulkanPredicate.ExecutionModeRequiresFeature(
        Vec(ExecutionMode.StencilRefGreaterFrontAMD.toLong),
        "shaderEarlyAndLateFragmentTests"
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06770: \"If the shaderEarlyAndLateFragmentTests feature is not enabled, the StencilRefGreaterFrontEXT Execution Mode must not be used\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06771",
      VulkanPredicate.ExecutionModeRequiresFeature(
        Vec(ExecutionMode.StencilRefGreaterBackAMD.toLong),
        "shaderEarlyAndLateFragmentTests"
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06771: \"If the shaderEarlyAndLateFragmentTests feature is not enabled, the StencilRefGreaterBackEXT Execution Mode must not be used\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06772",
      VulkanPredicate.ExecutionModeRequiresFeature(
        Vec(ExecutionMode.StencilRefLessFrontAMD.toLong),
        "shaderEarlyAndLateFragmentTests"
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06772: \"If the shaderEarlyAndLateFragmentTests feature is not enabled, the StencilRefLessFrontEXT Execution Mode must not be used\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06773",
      VulkanPredicate.ExecutionModeRequiresFeature(
        Vec(ExecutionMode.StencilRefLessBackAMD.toLong),
        "shaderEarlyAndLateFragmentTests"
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06773: \"If the shaderEarlyAndLateFragmentTests feature is not enabled, the StencilRefLessBackEXT Execution Mode must not be used\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-shaderSubgroupRotateClustered-09566",
      VulkanPredicate.RotateClusterSize("shaderSubgroupRotateClustered"),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-shaderSubgroupRotateClustered-09566: \"If shaderSubgroupRotateClustered is VK_FALSE, then the ClusterSize operand to OpGroupNonUniformRotateKHR must not be used\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-shaderZeroInitializeWorkgroupMemory-06372",
      VulkanPredicate.InitializerRequiresFeature(StorageClass.Workgroup.toLong, "shaderZeroInitializeWorkgroupMemory"),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-shaderZeroInitializeWorkgroupMemory-06372: \"If the shaderZeroInitializeWorkgroupMemory feature is not enabled, any variable with Workgroup as its Storage Class must not have an Initializer operand\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-Offset-10213",
      VulkanPredicate.ImageOffsetOperand("maintenance8"),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-Offset-10213: \"If the maintenance8 feature is not enabled, image operand Offset must only be used with OpImage*Gather instructions\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-None-10980",
      VulkanPredicate.StorageWidthForbidden(Vec(StorageClass.Input.toLong, StorageClass.Output.toLong), Vec(8L)),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-None-10980: \"Objects containing 8-bit integer or 8-bit floating-point elements must not have storage class of Input or Output\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-None-12295",
      VulkanPredicate.VectorComponentCount("longVector", 4L),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-None-12295: \"If the longVector feature is not enabled, the Component Count of any vector type must be less than or equal to 4 and greater than 1\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-shaderUniformBufferUnsizedArray-11806",
      VulkanPredicate.UniformRuntimeArrayLastMember("shaderUniformBufferUnsizedArray"),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-shaderUniformBufferUnsizedArray-11806: \"If the shaderUniformBufferUnsizedArray feature is not enabled, OpTypeRuntimeArray must not be used for the last member of a Block-decorated OpTypeStruct in the Uniform storage Storage Class\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-RuntimeSpirv-None-10824",
      VulkanPredicate.BitOperationBaseWidth("maintenance9"),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-RuntimeSpirv-None-10824: \"If the maintenance9 feature is not enabled, the Base operand of any OpBitCount, OpBitReverse, OpBitFieldInsert, OpBitFieldSExtract, or OpBitFieldUExtract instruction must be a 32-bit integer scalar or a vector of 32-bit integers\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-None-08720",
      VulkanPredicate.StorageClassOnlyIn(Vec(ExecutionModel.Fragment.toLong), Vec(StorageClass.TileImageEXT.toLong)),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-None-08720: \"If the Storage Class is TileImageEXT, then it must only be used in the fragment execution model\""
    )
  )

  private def chunk6: Vec[VulkanCheck.VulkanRule] = Vec(
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-None-08724",
      VulkanPredicate.StorageClassImageDim(StorageClass.TileImageEXT.toLong, Dim.TileImageDataEXT.toLong),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-None-08724: \"The TileImageEXT Storage Class must only be used for declaring tile image variables\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-TileShadingQCOM-10686",
      VulkanPredicate.CapabilityStageOnly(
        Capability.TileShadingQCOM.toLong,
        Vec(ExecutionModel.GLCompute.toLong, ExecutionModel.Fragment.toLong)
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-TileShadingQCOM-10686: \"TileShadingQCOM capability must not be enabled in any stage other than compute or fragment\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Execution-10687",
      VulkanPredicate.ExecutionModeStageOnly(
        ExecutionMode.NonCoherentTileAttachmentReadQCOM.toLong,
        Vec(ExecutionModel.Fragment.toLong)
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Execution-10687: \"Execution Mode NonCoherentTileAttachmentReadQCOM must not be used in any stage other than fragment\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Execution-10688",
      VulkanPredicate.ExecutionModeStageOnly(
        ExecutionMode.TileShadingRateQCOM.toLong,
        Vec(ExecutionModel.GLCompute.toLong)
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Execution-10688: \"Execution Mode TileShadingRateQCOM must not be used in any stage other than compute\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-TileAttachmentQCOM-10689",
      VulkanPredicate.StorageClassRequiresCapability(
        StorageClass.TileAttachmentQCOM.toLong,
        Capability.TileShadingQCOM.toLong
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-TileAttachmentQCOM-10689: \"If the TileAttachmentQCOM Storage Class is used, the TileShadingQCOM capability must be enabled\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-NonCoherentTileAttachmentReadQCOM-10690",
      VulkanPredicate.ExecutionModeRequiresCapability(
        ExecutionMode.NonCoherentTileAttachmentReadQCOM.toLong,
        Capability.TileShadingQCOM.toLong
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-NonCoherentTileAttachmentReadQCOM-10690: \"If the NonCoherentTileAttachmentReadQCOM Execution Mode is used, the TileShadingQCOM capability must be enabled\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-TileShadingRateQCOM-10691",
      VulkanPredicate.ExecutionModeRequiresCapability(
        ExecutionMode.TileShadingRateQCOM.toLong,
        Capability.TileShadingQCOM.toLong
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-TileShadingRateQCOM-10691: \"If the TileShadingRateQCOM Execution Mode is used, the TileShadingQCOM capability must be enabled\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-TileShadingRateQCOM-10692",
      VulkanPredicate.ExecutionModeExcludesModes(
        ExecutionMode.TileShadingRateQCOM.toLong,
        Vec(ExecutionMode.LocalSize.toLong, ExecutionMode.LocalSizeId.toLong)
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-TileShadingRateQCOM-10692: \"If the TileShadingRateQCOM Execution Mode is used, LocalSize and LocalSizeId Execution Mode must not be specified\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-OpTypeImage-10693",
      VulkanPredicate.StorageClassImageDim(StorageClass.TileAttachmentQCOM.toLong, Dim.Value2D.toLong),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-OpTypeImage-10693: \"OpTypeImage variables in the TileAttachmentQCOM Storage Class must have Dim equal to 2D\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-OpTypeImage-10694",
      VulkanPredicate.StorageClassImageSampled(StorageClass.TileAttachmentQCOM.toLong, Vec(1L, 2L)),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-OpTypeImage-10694: \"OpTypeImage variables in the TileAttachmentQCOM Storage Class must Sampled equal to 1 or 2\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-TileAttachmentQCOM-10695",
      VulkanPredicate.StorageClassDecorations(
        StorageClass.TileAttachmentQCOM.toLong,
        Vec(Decoration.DescriptorSet.toLong, Decoration.Binding.toLong),
        Vec()
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-TileAttachmentQCOM-10695: \"Any variable in the TileAttachmentQCOM Storage Class must be decorated with DescriptorSet and Binding\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-TileAttachmentQCOM-10696",
      VulkanPredicate.StorageClassDecorations(
        StorageClass.TileAttachmentQCOM.toLong,
        Vec(),
        Vec(Decoration.Component.toLong)
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-TileAttachmentQCOM-10696: \"Any variable in the TileAttachmentQCOM Storage Class must not be decorated with Component decoration\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-TileAttachmentQCOM-10697",
      VulkanPredicate.ImageQueryNotConsumed(StorageClass.TileAttachmentQCOM.toLong),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-TileAttachmentQCOM-10697: \"An OpTypeImage variables in the TileAttachmentQCOM Storage Class must not be consumed by an OpImageQuery* instruction\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-ViewportRelativeNV-04672",
      VulkanPredicate.ViewportRelativeDecoration(Vec(
        ExecutionModel.Vertex.toLong,
        ExecutionModel.TessellationEvaluation.toLong,
        ExecutionModel.Geometry.toLong
      )),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-ViewportRelativeNV-04672: \"The ViewportRelativeNV decoration must only be used on a variable decorated with Layer in the vertex, tessellation evaluation, or geometry shader stages\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-ViewportRelativeNV-04673",
      VulkanPredicate.ViewportRelativeCompanion(Vec(BuiltIn.ViewportIndex.toLong, BuiltIn.ViewportMaskNV.toLong)),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-ViewportRelativeNV-04673: \"The ViewportRelativeNV decoration must not be used unless a variable decorated with one of ViewportIndex or ViewportMaskNV is also statically used by the same OpEntryPoint\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-Input-09557",
      VulkanPredicate.InterfaceNoPointerStorage(
        Vec(StorageClass.Input.toLong, StorageClass.Output.toLong),
        Vec(StorageClass.PhysicalStorageBuffer.toLong)
      ),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-Input-09557: \"The pointers of any Input or Output Interface user-defined variables must not contain any PhysicalStorageBuffer Storage Class pointers\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-OpTypeForwardPointer-04711",
      VulkanPredicate.ForwardPointerStorage(Vec(StorageClass.PhysicalStorageBuffer.toLong)),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-OpTypeForwardPointer-04711: \"OpTypeForwardPointer must have a Storage Class of PhysicalStorageBuffer\""
    ),
    VulkanCheck.VulkanRule(
      "VUID-StandaloneSpirv-PhysicalStorageBuffer64-04710",
      VulkanPredicate.PointerConversionWidth(64L),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "Vulkan 1.4.341 SPIR-V environment appendix, VUID-StandaloneSpirv-PhysicalStorageBuffer64-04710: \"If the PhysicalStorageBuffer64 addressing model is enabled, OpConvertUToPtr and OpConvertPtrToU must use an integer type whose Width is 64\""
    )
  )

  val rules: Vec[VulkanCheck.VulkanRule] = chunk0 ++ chunk1 ++ chunk2 ++ chunk3 ++ chunk4 ++ chunk5 ++ chunk6
}
