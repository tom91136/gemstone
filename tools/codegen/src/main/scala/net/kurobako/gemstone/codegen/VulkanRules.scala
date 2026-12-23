package net.kurobako.gemstone.codegen

import java.nio.file.Files
import java.nio.file.Path

object VulkanRules {
  enum Predicate derives CanEqual {
    case AddressingModelAllowed(values: Vector[String])
    case EntryPointCallGraphAcyclic
    case ScopeLimited(role: String, values: Vector[String])
    case ScopeWorkgroupModels(role: String, models: Vector[String])
    case MemoryScopeInvocationRelaxed
    case SubgroupVoteMemoryScope
    case BarrierExecutionScopeSubgroup(models: Vector[String])
    case ComputeLocalSizeRequired
    case StaticPushConstantUnique
    case MemoryOrderAtMostOne
    case NoSequentiallyConsistent
    case AtomicStoreNoAcquire
    case AtomicLoadNoRelease
    case MemoryBarrierNotRelaxed
    case OrderRequiresStorageBits
    case StorageBitsRequireOrder
    case MakeAvailableRelease
    case MakeVisibleAcquire
    case BarrierNoVolatile
    case CompareExchangeUnequalNoRelease
    case CompareExchangeUnequalStronger
    case CompareExchangeUnequalStorage
    case CompareExchangeUnequalMakeVisible
    case CompareExchangeUnequalVolatile
    case StorageBlockStruct(storageClasses: Vector[String], decorations: Vector[String])
    case DescriptorDecorated(storageClasses: Vector[String])
    case InputAttachmentStorageClass
    case DescriptorStorageCorrespondence
    case BoolInterfaceBuiltIn
    case UntypedVariableDataType
    case UntypedUniformConstantHeap
    case FloatEncodingInterface(encodings: Vector[String])
    case LoadDescriptorDecorated(resultClass: String)
    case UntypedPointerStorage(values: Vector[String])
    case StoreOpaqueObject
    case StoreUniformBlock
    case RuntimeArrayInstantiation
    case ArrayLengthUniformBlock
    case StructOpaque
    case AtomicPointerStorage(values: Vector[String])
    case PtrAccessChainStorage(values: Vector[String])
    case PtrAccessChainCapability(storageClass: String, capabilities: Vector[String])
    case ImageSampledType
    case SampledImageSampled
    case ImageFormatMatch
    case TexelPointerAtomicFormat(untyped: Boolean)
    case ImageQuerySampled
    case SubpassDataShape
    case SubpassDataCoordinates
    case ImageOffsetSampled
    case ImageGatherComponentConstant
    case ImageDrefNot3D
    case ImageReadResultVector
    case LocationRequiredNonStruct
    case LocationRequiredStruct
    case MemberLocationForbidden
    case MemberLocationRequired
    case PerVertexInput
    case PerVertexFragmentArray
    case ComponentTypeAllowed
    case ComponentFits(doubled: Boolean)
    case ComponentValue64
    case ComponentVector64
    case ComponentArrayOfArrays(storageClass: String)
    case InterfaceSlotOverlap(storageClass: String, models: Vector[String], sameIndex: Boolean)
    case InputInterpolationConflict
    case GroupBallotBitCountOperation
    case SpecializationConstantVariable(sized: String)
    case DynamicIndexing(kind: String, capability: String)
    case OffsetAligned(width: Long)
    case OffsetBaseTypes
    case OffsetBlockSize
    case OffsetFirstMember
    case XfbBufferStride
    case XfbBufferStream
    case XfbBufferOverlap
    case XfbBufferMemberConsistent
    case XfbCapture
    case BuiltInAllowed(values: Vector[String])
    case ExplicitLayout
    case FPRoundingModeAllowed(values: Vector[String])
    case InvariantStorage
    case EntryPointSignature
    case StorageClassAllowed(values: Vector[String])
    case StorageClassForbiddenIn(models: Vector[String], values: Vector[String])
    case StorageClassOnlyIn(models: Vector[String], values: Vector[String])
    case OriginLowerLeft
    case ExecutionModeForbidden(values: Vector[String])
    case InitializerStorageClass(values: Vector[String])
    case WorkgroupInitializerNull
    case UniformConstantType
    case StructVariable(storageClasses: Vector[String], arrays: Boolean)
    case ImageSampled
    case ImageDimNot(values: Vector[String])
    case DecorationForbidden(values: Vector[String])
    case DecorationStorageClass(decorations: Vector[String], storageClasses: Vector[String])
    case DecorationStageForbidden(decorations: Vector[String], model: String, storageClass: String)
    case FragmentIntegerInputFlat
    case LocationNotBuiltIn
    case ComponentAtMost(limit: Long)
    case PushConstantInterfaceUnique
    case BuiltInInterfaceUnique(storageClass: String)
    case ComputeWorkGroupDimensionLimit(dimension: Int, limit: String)
    case ComputeWorkGroupInvocationsLimit
    case ComputeSharedMemoryLimit
    case LocalSizeIdMaintenance4
    case StorageWidth(
        storageClasses: Vector[String],
        width: Long,
        feature: String,
        exception: String,
        untypedEscape: Boolean,
        block: Boolean = false
    )
    case GroupSubgroupExtendedTypes
    case AtomicWidth(storageClasses: Vector[String], feature: String)
    case MemoryScopeFeature(scope: String, enabled: String, disabled: String)
    case ReadClockScopeFeature(scope: String, feature: String)
    case StorageImageFormatDecorated(write: Boolean)
    case SubpassDataInputAttachmentIndex
    case SubgroupSupportedStage
    case LocalSizeMultiple(mode: String, axes: Vector[Long], divisor: Long)
    case InstructionScopeLimited(opcode: String, values: Vector[String])
    case CooperativeMatrixPointerStorage(values: Vector[String])
    case ExecutionModeRequiresFeature(modes: Vector[String], feature: String)
    case RotateClusterSize(feature: String)
    case InitializerRequiresFeature(storageClass: String, feature: String)
    case ImageOffsetOperand(feature: String)
    case StorageWidthForbidden(storageClasses: Vector[String], widths: Vector[Long])
    case VectorComponentCount(feature: String, limit: Long)
    case UniformRuntimeArrayLastMember(feature: String)
    case BitOperationBaseWidth(feature: String)
    case CapabilityStageOnly(capability: String, models: Vector[String])
    case ExecutionModeStageOnly(mode: String, models: Vector[String])
    case ExecutionModeRequiresCapability(mode: String, capability: String)
    case ExecutionModeExcludesModes(mode: String, excluded: Vector[String])
    case StorageClassRequiresCapability(storageClass: String, capability: String)
    case StorageClassImageDim(storageClass: String, dim: String)
    case StorageClassImageSampled(storageClass: String, sampled: Vector[Long])
    case StorageClassDecorations(storageClass: String, required: Vector[String], forbidden: Vector[String])
    case ImageQueryNotConsumed(storageClass: String)
    case ViewportRelativeDecoration(models: Vector[String])
    case ViewportRelativeCompanion(companions: Vector[String])
    case InterfaceNoPointerStorage(storageClasses: Vector[String], pointerStorage: Vector[String])
    case ForwardPointerStorage(values: Vector[String])
    case PointerConversionWidth(width: Long)
    case SubpassDataArrayInputAttachmentIndex
    case GroupBroadcastIndexConstant(opcode: String)
    case CopyMemorySizeMultiple
    case ImageOffsetLimit(gather: Boolean, minimum: Boolean)
    case LocationLimit
    case ImageWriteTexelComponents
    case LongVectorPointerStorage
    case StorageNonWritable(feature: String, models: Vector[String])
    case InterfaceInputDeclared
    case InterfaceComponentType
    case InterfaceDecorationMatch
    case InterfaceVectorWidening
  }

  case class Rule(vuid: String, predicate: Predicate, environments: Vector[String], citation: SPIRVRules.Citation)

  private val vulkan = Vector("VulkanCompute", "VulkanGraphics")

  private val vulkanGraphics = Vector("VulkanGraphics")

  private def rule(vuid: String, predicate: Predicate, quote: String): Rule =
    Rule(vuid, predicate, vulkan, SPIRVRules.Citation.quoted(SPIRVRules.Document.Vulkan, "", vuid, quote))

  private def graphicsRule(vuid: String, predicate: Predicate, quote: String): Rule =
    Rule(vuid, predicate, vulkanGraphics, SPIRVRules.Citation.quoted(SPIRVRules.Document.Vulkan, "", vuid, quote))

  def document(path: Path): SPIRVSpecification.DocumentText = {
    val json         = ujson.read(Files.readString(path))
    val builder      = new StringBuilder
    val instructions = Vector.newBuilder[(String, SPIRVSpecification.Span)]
    Vector("StandaloneSpirv", "RuntimeSpirv").foreach { group =>
      json.obj.get("validation").flatMap(_.obj.get(group)).foreach { value =>
        value.obj.values.foreach { entries =>
          entries.arr.foreach { entry =>
            if (builder.nonEmpty) builder.append('\n')
            val start = builder.length
            builder.append(clean(entry("text").str))
            instructions += entry("vuid").str -> SPIRVSpecification.Span(start, builder.length)
          }
        }
      }
    }
    SPIRVSpecification.DocumentText(builder.toString, Vector.empty, instructions.result())
  }

  private def clean(text: String): String = {
    val named     = Map("amp" -> "&", "lt" -> "<", "gt" -> ">", "quot" -> "\"", "apos" -> "'")
    val unescaped = "&(#?[A-Za-z0-9]+);".r.replaceAllIn(
      text,
      matched => {
        val entity = matched.group(1)
        if (entity.startsWith("#x") || entity.startsWith("#X"))
          new String(Character.toChars(Integer.parseInt(entity.drop(2), 16)))
        else if (entity.startsWith("#")) new String(Character.toChars(Integer.parseInt(entity.drop(1))))
        else named.getOrElse(entity, matched.matched)
      }
    )
    unescaped.replaceAll("<[^>]*>", "").replaceAll("\\s+", " ").trim
  }

  private val flatDecorations = Vector("Flat", "NoPerspective", "Sample", "Centroid")

  private val outputForbiddenModels =
    Vector("GLCompute", "RayGenerationKHR", "IntersectionKHR", "AnyHitKHR", "ClosestHitKHR", "MissKHR", "CallableKHR")

  private val workgroupAllowedModels = Vector("TaskEXT", "MeshEXT", "GLCompute")

  val rules: Vector[Rule] = Vector(
    rule(
      "VUID-StandaloneSpirv-None-04633",
      Predicate.EntryPointSignature,
      "Every entry point must have no return value and accept no arguments"
    ),
    rule(
      "VUID-StandaloneSpirv-None-04643",
      Predicate.StorageClassAllowed(
        Vector(
          "UniformConstant",
          "Input",
          "Uniform",
          "Output",
          "Workgroup",
          "Private",
          "Function",
          "PushConstant",
          "Image",
          "StorageBuffer",
          "RayPayloadKHR",
          "IncomingRayPayloadKHR",
          "HitAttributeKHR",
          "CallableDataKHR",
          "IncomingCallableDataKHR",
          "ShaderRecordBufferKHR",
          "PhysicalStorageBuffer",
          "TileImageEXT"
        )
      ),
      "Storage Class must be limited to UniformConstant, Input, Uniform, Output, Workgroup, Private, " +
        "Function, PushConstant, Image, StorageBuffer, RayPayloadKHR, IncomingRayPayloadKHR, HitAttributeKHR, " +
        "CallableDataKHR, IncomingCallableDataKHR, ShaderRecordBufferKHR, PhysicalStorageBuffer, or TileImageEXT"
    ),
    rule(
      "VUID-StandaloneSpirv-None-04644",
      Predicate.StorageClassForbiddenIn(outputForbiddenModels, Vector("Output")),
      "If the Storage Class is Output, then it must not be used in the GlCompute, RayGenerationKHR, " +
        "IntersectionKHR, AnyHitKHR, ClosestHitKHR, MissKHR, or CallableKHR Execution Model"
    ),
    rule(
      "VUID-StandaloneSpirv-None-04645",
      Predicate.StorageClassOnlyIn(workgroupAllowedModels, Vector("Workgroup")),
      "If the Storage Class is Workgroup, then it must only be used in the task, mesh, or compute Execution Model"
    ),
    rule(
      "VUID-StandaloneSpirv-OriginLowerLeft-04653",
      Predicate.OriginLowerLeft,
      "The OriginLowerLeft Execution Mode must not be used; fragment entry points must declare OriginUpperLeft"
    ),
    rule(
      "VUID-StandaloneSpirv-PixelCenterInteger-04654",
      Predicate.ExecutionModeForbidden(Vector("PixelCenterInteger")),
      "The PixelCenterInteger Execution Mode must not be used (pixels are always centered at half-integer coordinates)"
    ),
    rule(
      "VUID-StandaloneSpirv-OpVariable-04651",
      Predicate.InitializerStorageClass(Vector("Output", "Private", "Function", "Workgroup")),
      "Any variable with an Initializer operand must have Output, Private, Function, or Workgroup as its Storage Class operand"
    ),
    rule(
      "VUID-StandaloneSpirv-OpVariable-04734",
      Predicate.WorkgroupInitializerNull,
      "Any variable with an Initializer operand and Workgroup as its Storage Class operand must use OpConstantNull as the initializer"
    ),
    rule(
      "VUID-StandaloneSpirv-UniformConstant-04655",
      Predicate.UniformConstantType,
      "Any variable in the UniformConstant Storage Class must be typed as either OpTypeImage, OpTypeSampler, " +
        "OpTypeSampledImage, OpTypeAccelerationStructureKHR, OpTypeTensorARM or an array of one of these types"
    ),
    rule(
      "VUID-StandaloneSpirv-Uniform-06807",
      Predicate.StructVariable(Vector("Uniform", "StorageBuffer"), arrays = true),
      "Any variable in the Uniform or StorageBuffer Storage Class must be typed as OpTypeStruct or an array of this type"
    ),
    rule(
      "VUID-StandaloneSpirv-PushConstant-06808",
      Predicate.StructVariable(Vector("PushConstant"), arrays = false),
      "Any variable in the PushConstant Storage Class must be typed as OpTypeStruct"
    ),
    rule(
      "VUID-StandaloneSpirv-OpTypeImage-04657",
      Predicate.ImageSampled,
      "OpTypeImage must have a \u201cSampled\u201d operand of 1 (sampled image) or 2 (storage image)"
    ),
    rule(
      "VUID-StandaloneSpirv-OpTypeImage-09638",
      Predicate.ImageDimNot(Vector("Rect")),
      "An OpTypeImage must not have a \u201cDim\u201d operand of Rect"
    ),
    rule(
      "VUID-StandaloneSpirv-GLSLShared-04669",
      Predicate.DecorationForbidden(Vector("GLSLShared", "GLSLPacked")),
      "The GLSLShared and GLSLPacked decorations must not be used"
    ),
    rule(
      "VUID-StandaloneSpirv-Flat-04670",
      Predicate.DecorationStorageClass(flatDecorations, Vector("Input", "Output")),
      "The Flat, NoPerspective, Sample, and Centroid decorations must only be used on variables with the Output or Input Storage Class"
    ),
    rule(
      "VUID-StandaloneSpirv-Flat-06201",
      Predicate.DecorationStageForbidden(flatDecorations, "Fragment", "Output"),
      "The Flat, NoPerspective, Sample, and Centroid decorations must not be used on variables with the Output storage class in a fragment shader"
    ),
    rule(
      "VUID-StandaloneSpirv-Flat-06202",
      Predicate.DecorationStageForbidden(flatDecorations, "Vertex", "Input"),
      "The Flat, NoPerspective, Sample, and Centroid decorations must not be used on variables with the Input storage class in a vertex shader"
    ),
    rule(
      "VUID-StandaloneSpirv-Flat-04744",
      Predicate.FragmentIntegerInputFlat,
      "Any variable with integer or double-precision floating-point type and with Input Storage Class in a fragment shader, must be decorated Flat"
    ),
    rule(
      "VUID-StandaloneSpirv-Location-04915",
      Predicate.LocationNotBuiltIn,
      "The Location or Component decorations must not be used with BuiltIn"
    ),
    rule(
      "VUID-StandaloneSpirv-Component-04920",
      Predicate.ComponentAtMost(3L),
      "The Component decoration value must not be greater than 3"
    ),
    rule(
      "VUID-StandaloneSpirv-OpVariable-06673",
      Predicate.PushConstantInterfaceUnique,
      "There must not be more than one variable in the PushConstant Storage Class listed in the Interface for each OpEntryPoint"
    ),
    rule(
      "VUID-StandaloneSpirv-OpEntryPoint-09658",
      Predicate.BuiltInInterfaceUnique("Input"),
      "For a given OpEntryPoint, any BuiltIn decoration must not be used more than once by the Input interface"
    ),
    rule(
      "VUID-StandaloneSpirv-OpEntryPoint-09659",
      Predicate.BuiltInInterfaceUnique("Output"),
      "For a given OpEntryPoint, any BuiltIn decoration must not be used more than once by the Output interface"
    ),
    rule(
      "VUID-RuntimeSpirv-ShaderEnqueueAMDX-09191",
      Predicate.CapabilityStageOnly("ShaderEnqueueAMDX", Vector("GLCompute", "MeshEXT")),
      "The ShaderEnqueueAMDX capability must only be used in shaders with the GLCompute or MeshEXT execution model"
    ),
    rule(
      "VUID-RuntimeSpirv-GraphARM-09922",
      Predicate.CapabilityStageOnly("GraphARM", Vector.empty),
      "The GraphARM capability must not be declared in modules used to create a shader stage"
    ),
    rule(
      "VUID-RuntimeSpirv-OpTypeImage-09644",
      Predicate.SubpassDataArrayInputAttachmentIndex,
      "Any variable declared as an OpTypeArray where the Element Type is an OpTypeImage with a \u201cDim\u201d " +
        "operand of SubpassData must be decorated with InputAttachmentIndex"
    ),
    rule(
      "VUID-RuntimeSpirv-subgroupBroadcastDynamicId-06276",
      Predicate.GroupBroadcastIndexConstant("OpGroupNonUniformQuadBroadcast"),
      "If subgroupBroadcastDynamicId is VK_TRUE, and the shader module version is 1.5 or higher, the " +
        "\u201cIndex\u201d for OpGroupNonUniformQuadBroadcast must be dynamically uniform within the derivative " +
        "group. Otherwise, \u201cIndex\u201d must be a constant"
    ),
    rule(
      "VUID-RuntimeSpirv-subgroupBroadcastDynamicId-06277",
      Predicate.GroupBroadcastIndexConstant("OpGroupNonUniformBroadcast"),
      "If subgroupBroadcastDynamicId is VK_TRUE, and the shader module version is 1.5 or higher, the " +
        "\u201cId\u201d for OpGroupNonUniformBroadcast must be dynamically uniform within the subgroup. " +
        "Otherwise, \u201cId\u201d must be a constant"
    ),
    rule(
      "VUID-RuntimeSpirv-Size-11165",
      Predicate.CopyMemorySizeMultiple,
      "The Size operand of OpCopyMemorySized must be a multiple of 4 If 16-bit storage is enabled for the " +
        "storage classes of both the Target and Source operands the Size operand may instead be a multiple of 2 " +
        "If 8-bit storage is enabled for the storage classes of both the Target and Source operands the Size " +
        "operand may instead be any value"
    ),
    rule(
      "VUID-RuntimeSpirv-OpImage-06376",
      Predicate.ImageOffsetLimit(gather = true, minimum = true),
      "If an OpImage*Gather operation has an image operand of Offset, ConstOffset, or ConstOffsets the offset " +
        "value must be greater than or equal to minTexelGatherOffset"
    ),
    rule(
      "VUID-RuntimeSpirv-OpImage-06377",
      Predicate.ImageOffsetLimit(gather = true, minimum = false),
      "If an OpImage*Gather operation has an image operand of Offset, ConstOffset, or ConstOffsets the offset " +
        "value must be less than or equal to maxTexelGatherOffset"
    ),
    rule(
      "VUID-RuntimeSpirv-OpImageSample-06435",
      Predicate.ImageOffsetLimit(gather = false, minimum = true),
      "If an OpImageSample* or OpImageFetch* operation has an image operand of Offset or ConstOffset then the " +
        "offset value must be greater than or equal to minTexelOffset"
    ),
    rule(
      "VUID-RuntimeSpirv-OpImageSample-06436",
      Predicate.ImageOffsetLimit(gather = false, minimum = false),
      "If an OpImageSample* or OpImageFetch* operation has an image operand of Offset or ConstOffset then the " +
        "offset value must be less than or equal to maxTexelOffset"
    ),
    rule(
      "VUID-RuntimeSpirv-Location-06272",
      Predicate.LocationLimit,
      "The sum of Location and the number of locations the variable it decorates consumes must be less than or " +
        "equal to the value for the matching Execution Model defined in Shader Input and Output Locations"
    ),
    rule(
      "VUID-RuntimeSpirv-OpImageWrite-07112",
      Predicate.ImageWriteTexelComponents,
      "OpImageWrite to any Image whose Image Format is not Unknown must have the Texel operand contain at least as " +
        "many components as the corresponding VkFormat as given in the SPIR-V Image Format compatibility table"
    ),
    rule(
      "VUID-RuntimeSpirv-Type-12297",
      Predicate.LongVectorPointerStorage,
      "Any pointer type whose Type parameter is a vector type with more than four components (or an aggregate " +
        "containing such a type) must have Storage Class of Function, Private, Uniform, Workgroup, StorageBuffer, " +
        "PhysicalStorageBuffer, PushConstant, or ShaderRecordBufferKHR."
    ),
    rule(
      "VUID-RuntimeSpirv-NonWritable-06340",
      Predicate.StorageNonWritable("fragmentStoresAndAtomics", Vector("Fragment")),
      "If the fragmentStoresAndAtomics feature is not enabled, then all storage image, storage texel buffer, and " +
        "storage buffer variables in the fragment stage must be decorated with the NonWritable decoration"
    ),
    rule(
      "VUID-RuntimeSpirv-NonWritable-06341",
      Predicate.StorageNonWritable(
        "vertexPipelineStoresAndAtomics",
        Vector("Vertex", "TessellationControl", "TessellationEvaluation", "Geometry")
      ),
      "If the vertexPipelineStoresAndAtomics feature is not enabled, then all storage image, storage texel buffer, " +
        "and storage buffer variables in the vertex, tessellation, and geometry stages must be decorated with the " +
        "NonWritable decoration"
    ),
    graphicsRule(
      "VUID-RuntimeSpirv-maintenance4-06817",
      Predicate.InterfaceVectorWidening,
      "If the maintenance4 feature is not enabled, any vector type output interface variables must not have a " +
        "higher Component Count than a matching vector type input interface variable"
    ),
    graphicsRule(
      "VUID-RuntimeSpirv-OpEntryPoint-07754",
      Predicate.InterfaceComponentType,
      "Any user-defined variables between the OpEntryPoint of two shader stages must have the same type and width " +
        "for each Component"
    ),
    graphicsRule(
      "VUID-RuntimeSpirv-OpEntryPoint-08743",
      Predicate.InterfaceInputDeclared,
      "Any user-defined variables shared between the OpEntryPoint of two shader stages, and declared with Input as " +
        "its Storage Class for the subsequent shader stage, must have all Location slots and Component words " +
        "declared in the preceding shader stage\u2019s OpEntryPoint with Output as the Storage Class"
    ),
    graphicsRule(
      "VUID-RuntimeSpirv-OpVariable-08746",
      Predicate.InterfaceDecorationMatch,
      "Any variable, Block-decorated OpTypeStruct, or Block-decorated OpTypeStruct members shared between the " +
        "OpEntryPoint of two shader stages must have matching decorations as defined in interface matching"
    )
  )
}
