// Generated from the pinned Khronos Vulkan registry. Regenerate with: sbt codegen
package net.kurobako.gemstone.isa.spirv

import javax.annotation.processing.Generated

import net.kurobako.gemstone.collection.*

@Generated(Array("sbt codegen"))
object VulkanRuleTable {
  val rules: Vec[VulkanCheck.VulkanRule] = Vec(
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
    )
  )
}
