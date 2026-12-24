package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVPredicates.all

object SPIRVRules {
  enum TypeClass derives CanEqual {
    case Void, Bool, Integer, Floating, FloatingWithoutEncoding, Scalar, Vector, Matrix, Pointer, TypedPointer,
      UntypedPointer, Composite, NonPointer, Function, Image, SampledImage, Sampler
    case Opaque(opcode: String)
    case OneOf(classes: Vector[TypeClass])
    case VectorOf(component: TypeClass)
    case MatrixOf(column: TypeClass)
    case StructOf(count: Long, member: TypeClass)
  }

  enum TypeRef derives CanEqual {
    case Result
    case ResultComponent
    case ResultScalar
    case ResultStructMember(index: Int)
    case ResultPointee
    case Target
    case TargetComponent
    case TargetScalar
    case TargetPointee
    case Operand(name: String)
    case OperandComponent(name: String)
    case OperandScalar(name: String)
    case OperandPointee(name: String)
  }

  enum TypeAspect derives CanEqual {
    case Type, ComponentCount, ComponentWidth, TotalBits, Logical
  }

  enum ConstituentAspect derives CanEqual {
    case Type(vectorException: Boolean)
    case Count(vectorException: Boolean)
    case ComponentTotal
    case Minimum
  }

  enum IdClass derives CanEqual {
    case Constant, SpecConstant, Undef, GlobalVariable
  }

  enum DecorationSubject derives CanEqual {
    case StructType, ArrayType, PointerType, Member, MatrixMember
  }

  enum TypeRelation derives CanEqual {
    case SameAs(position: Int)
    case PointeeOf(position: Int)
    case PointsToSame(position: Int)
    case ComponentOf(position: Int)
    case SameAsPointeeOf(position: Int)
    case StorageClassIs(position: Int)
    case StorageClassIn(names: Vector[String])
    case OneTyped(position: Int)
    case SamePointerType(position: Int)
  }

  enum TypeWalk derives CanEqual {
    case Member(base: Int, pointee: Boolean, indexesFrom: Int, strict: Boolean)
    case PointerMember(base: Int, pointee: Boolean, indexesFrom: Int)
    case Index(base: Int, pointee: Boolean, indexesFrom: Int, strict: Boolean)
    case StructureIndex(base: Int, pointee: Boolean, indexesFrom: Int)
    case LastMember(base: Int)
  }

  enum TypeCheck derives CanEqual {
    case TypeOf(classes: Vector[TypeClass])
    case Shape(classes: Vector[TypeClass], components: Vector[Long], widths: Vector[Long])
    case Constant
    case Scope
    case ArrayOf(classes: Vector[TypeClass], components: Long, count: Long, widths: Vector[Long])
    case Declares(opcodes: Vector[String])
    case AnyOf(checks: Vector[TypeCheck])
  }

  enum Predicate derives CanEqual {
    case IsType
    case Declares(opcodes: Vector[String])
    case ValueOf(classes: Vector[TypeClass])
    case TypeOf(classes: Vector[TypeClass])
    case Scope
    case MemorySemantics
    case SizeT
    case ScalarComponent
    case WholeBytes
    case OneOf(values: Vector[Long])
    case All(predicates: Vector[Predicate])
    case AnyOf(predicates: Vector[Predicate])
    case HasCapability(name: String)
    case HasExtension(name: String)
    case Relates(left: TypeRef, right: TypeRef, aspect: TypeAspect, equal: Boolean)
    case AtLeast(left: TypeRef, right: TypeRef, aspect: TypeAspect)
    case AtLeastValue(left: TypeRef, aspect: TypeAspect, value: Long)
    case PointerStorageClassMatches(operand: String)
    case IntegerSignedness(values: Vector[Long])
    case ComponentWidth(values: Vector[Long])
    case PointerStorageClass(values: Vector[String])
    case StorageClassIs(values: Vector[String])
    case NotOneOf(values: Vector[Long])
    case EnumerantNot(kind: String, names: Vector[String])
    case EnumerantParameters(ids: Boolean)
    case EnumerantParameterKinds(kinds: Vector[String], nonEmpty: Boolean)
    case Relation(relation: TypeRelation)
    case Walk(walk: TypeWalk)
    case FixedSize
    case PointeeFixedSize
    case ComponentRange(first: Int, second: Int)
    case ComponentCount(resultType: Int, componentsFrom: Int)
    case ComponentCountEquals(literal: String, reference: TypeRef)
    case CopySize
    case IntegerType(width: Long, signedness: Long)
    case SameAsResult
    case SameShapeAsResult
    case Shape(classes: Vector[TypeClass], components: Vector[Long], widths: Vector[Long], signedness: Long)
    case ArrayOf(classes: Vector[TypeClass], widths: Vector[Long])
    case CooperativeMatrixArrayLength(matrix: TypeRef, extracting: Boolean)
    case TypeShape(
        reference: TypeRef,
        classes: Vector[TypeClass],
        components: Vector[Long],
        widths: Vector[Long],
        signedness: Long
    )
    case Image(
        sampledImage: Boolean,
        dims: Vector[String],
        sampled: Vector[Long],
        ms: Vector[Long],
        arrayed: Vector[Long],
        pointer: Boolean
    )
    case ImageCoordinate(imageIndex: Int, integer: Boolean, extra: Int)
    case ImageCoordinateAtLeast(imageIndex: Int, extra: Int)
    case ImageFormat(values: Vector[Long])
    case ResultComponentsOfImage(imageIndex: Int)
    case MaskParameter(bit: String, parameter: Int, checks: Vector[TypeCheck])
    case ResultMember(index: Int, checks: Vector[TypeCheck])
    case ComponentOfImage(valueIndex: Int, imageIndex: Int)
    case ImageOfResult(imageIndex: Int)
    case ImageTypeMatches(imageIndex: Int, depthMayDiffer: Boolean)
    case Pointer(storageClasses: Vector[String], pointeeClasses: Vector[TypeClass])
    case IsConstant
    case Concrete
    case IsEntryPoint
    case MemoryModelIs(values: Vector[String])
    case ScopeIs(values: Vector[String])
    case MemorySemanticsAtMostOne(values: Vector[String])
    case MemorySemanticsExcludes(values: Vector[String])
    case MemorySemanticsHasAny(values: Vector[String])
    case MaskImplies(bit: String, required: String)
    case MaskImpliesNot(bit: Long, excluded: Long)
    case MaskExcludes(bit: String)
    case MaskRequires(bit: Long, reference: TypeRef, checks: Vector[TypeCheck])
    case MaskedPointerStorageClass(pointer: String, bit: String, classes: Vector[String])
    case DecorationIs(values: Vector[String])
    case Not(predicate: Predicate)
    case Implies(condition: Predicate, consequence: Predicate)
    case VersionAtLeast(major: Int, minor: Int)
    case AcyclicCallGraph
    case DecorationTarget(decoration: String, subjects: Vector[DecorationSubject])
    case DecorationExclusive(group: Vector[String])
    case PositiveStride(decoration: String)
    case ExplicitMemberDecoration(decoration: String)
    case ExplicitArrayStride
    case ExplicitMatrixStride
    case ExplicitMatrixMajor
    case ExplicitLayoutNoOverlap
    case ExplicitDistinctOffsets
    case BlockPointerArrayStride
    case BlockNotNested
    case Constituents(aspect: ConstituentAspect)
    case ContinuedConstituents
    case IdClassOf(classes: Vector[IdClass])
    case ConstantInteger
    case ConstantValueIn(values: Vector[Long])
    case Present(operand: Int)
    case OperandOneOf(operand: Int, values: Vector[Long])
    case MaskAtMostOne(kind: String, bits: Vector[String])
    case PairDeclares(opcodes: Vector[String])
    case PairTypeMatchesResult(pairsFrom: Int)
    case SparseResidentCode
    case ArgumentMatchesFunction(function: Int, argumentsFrom: Int, parametersFrom: Int)
  }

  enum Document derives CanEqual {
    case SPIRV, UntypedPointers, GlslStd450, OpenCLStd, VulkanMemoryModel, SubgroupRotate, OpenCLEnvironment, Vulkan,
      HalfFloatFetch, ShaderEnqueue, BindlessTexture, DescriptorHeap, ShaderBallot, SubgroupVote, ExpectAssume,
      BFloat16Conversion, AtomicFloatAdd,
      AtomicFloatMinMax, IntelSubgroups, MaskedGatherScatter, UniformGroupInstructions, NVAtomicFloat16Vector,
      CooperativeMatrix, CooperativeMatrixNV, CooperativeMatrix2, CooperativeVector, TensorARM, IntelMediaBlockIO,
      Fma, PoisonFreeze, TensorFloat32, ArithmeticFence, Abort, ReplicatedComposites, OcpMicroscalingTypes,
      SubgroupPartitioned, IntelTernaryBitwise, IntelShaderIntegerFunctions2, TaskSequence, BlockingPipes,
      IntelSubgroupMMA, IntelMemoryAccessAliasing, IntelLongComposites, IntelVariableLengthArray,
      Intel2DBlockIO, IntelPredicatedIO, IntelSubgroupBufferPrefetch, IntelFunctionPointers,
      IntelBindlessImages, IntelFunctionVariants, RawAccessChainsNV, QcomCooperativeMatrixConversion,
      TensorAddressingNV

    def title: String = this match {
      case SPIRV                           => "SPIR-V 1.6 rev 8"
      case UntypedPointers                 => "SPV_KHR_untyped_pointers rev 4"
      case GlslStd450                      => "GLSL.std.450"
      case OpenCLStd                       => "OpenCL.std"
      case VulkanMemoryModel               => "SPV_KHR_vulkan_memory_model rev 4"
      case SubgroupRotate                  => "SPV_KHR_subgroup_rotate"
      case OpenCLEnvironment               => "OpenCL SPIR-V Environment Specification v3.1.2"
      case Vulkan                          => "Vulkan 1.4.341 SPIR-V environment appendix"
      case HalfFloatFetch                  => "SPV_AMD_gpu_shader_half_float_fetch"
      case ShaderEnqueue                   => "SPV_AMDX_shader_enqueue rev 2"
      case BindlessTexture                 => "SPV_NV_bindless_texture rev 1"
      case DescriptorHeap                  => "SPV_EXT_descriptor_heap rev 3"
      case ShaderBallot                    => "SPV_KHR_shader_ballot rev 11"
      case SubgroupVote                    => "SPV_KHR_subgroup_vote rev 6"
      case ExpectAssume                    => "SPV_KHR_expect_assume rev 1"
      case BFloat16Conversion              => "SPV_INTEL_bfloat16_conversion rev 1"
      case AtomicFloatAdd                  => "SPV_EXT_shader_atomic_float_add rev 2"
      case AtomicFloatMinMax               => "SPV_EXT_shader_atomic_float_min_max rev 2"
      case IntelSubgroups                  => "SPV_INTEL_subgroups rev 2"
      case MaskedGatherScatter             => "SPV_INTEL_masked_gather_scatter rev 1"
      case UniformGroupInstructions        => "SPV_KHR_uniform_group_instructions rev 1"
      case NVAtomicFloat16Vector           => "SPV_NV_shader_atomic_fp16_vector rev 3"
      case CooperativeMatrix               => "SPV_KHR_cooperative_matrix rev 12"
      case CooperativeMatrixNV             => "SPV_NV_cooperative_matrix rev 5"
      case CooperativeMatrix2              => "SPV_NV_cooperative_matrix2 rev 2"
      case CooperativeVector               => "SPV_NV_cooperative_vector rev 2"
      case TensorARM                       => "SPV_ARM_tensors rev 2"
      case IntelMediaBlockIO               => "SPV_INTEL_media_block_io rev 1"
      case Fma                             => "SPV_KHR_fma rev 2"
      case PoisonFreeze                    => "SPV_KHR_poison_freeze rev 2"
      case TensorFloat32                   => "SPV_INTEL_tensor_float32_conversion rev 3"
      case ArithmeticFence                 => "SPV_EXT_arithmetic_fence rev 2"
      case Abort                           => "SPV_KHR_abort rev 1"
      case ReplicatedComposites            => "SPV_EXT_replicated_composites rev 1"
      case OcpMicroscalingTypes            => "SPV_EXT_ocp_microscaling_types rev 1"
      case SubgroupPartitioned             => "SPV_EXT_shader_subgroup_partitioned rev 1"
      case IntelTernaryBitwise             => "SPV_INTEL_ternary_bitwise_function rev 1"
      case IntelShaderIntegerFunctions2    => "SPV_INTEL_shader_integer_functions2 rev 2"
      case TaskSequence                    => "SPV_ALTERA_task_sequence"
      case BlockingPipes                   => "SPV_ALTERA_blocking_pipes"
      case IntelSubgroupMMA                => "SPV_INTEL_subgroup_matrix_multiply_accumulate rev 1"
      case IntelMemoryAccessAliasing       => "SPV_INTEL_memory_access_aliasing rev 3"
      case IntelLongComposites             => "SPV_INTEL_long_composites rev 1"
      case IntelVariableLengthArray        => "SPV_INTEL_variable_length_array rev 3"
      case Intel2DBlockIO                  => "SPV_INTEL_2d_block_io rev 2"
      case IntelPredicatedIO               => "SPV_INTEL_predicated_io rev 1"
      case IntelSubgroupBufferPrefetch     => "SPV_INTEL_subgroup_buffer_prefetch rev 1"
      case IntelFunctionPointers           => "SPV_INTEL_function_pointers rev 12"
      case IntelBindlessImages             => "SPV_INTEL_bindless_images rev 7"
      case IntelFunctionVariants           => "SPV_INTEL_function_variants"
      case RawAccessChainsNV               => "SPV_NV_raw_access_chains rev 7"
      case QcomCooperativeMatrixConversion => "SPV_QCOM_cooperative_matrix_conversion rev 1"
      case TensorAddressingNV              => "SPV_NV_tensor_addressing rev 1"
    }

    def path: String = this match {
      case SPIRV             => "khronos/spirv-docs/latest/SPIRV.html"
      case UntypedPointers   => "khronos/spirv-registry/extensions/KHR/SPV_KHR_untyped_pointers.asciidoc"
      case GlslStd450        => "khronos/spirv-docs/latest/GLSL.std.450.html"
      case OpenCLStd         => "khronos/spirv-docs/latest/OpenCL.std.html"
      case VulkanMemoryModel =>
        "khronos/spirv-registry/extensions/KHR/SPV_KHR_vulkan_memory_model.asciidoc"
      case SubgroupRotate =>
        "khronos/spirv-registry/extensions/KHR/SPV_KHR_subgroup_rotate.asciidoc"
      case OpenCLEnvironment =>
        "khronos/opencl-registry/specs/unified/html/OpenCL_Env.html"
      case Vulkan         => "khronos/vulkan/registry/validusage.json"
      case HalfFloatFetch =>
        "khronos/spirv-registry/extensions/AMD/SPV_AMD_gpu_shader_half_float_fetch.asciidoc"
      case ShaderEnqueue =>
        "khronos/spirv-registry/extensions/AMD/SPV_AMDX_shader_enqueue.asciidoc"
      case BindlessTexture =>
        "khronos/spirv-registry/extensions/NV/SPV_NV_bindless_texture.asciidoc"
      case DescriptorHeap =>
        "khronos/spirv-registry/extensions/EXT/SPV_EXT_descriptor_heap.asciidoc"
      case ShaderBallot =>
        "khronos/spirv-registry/extensions/KHR/SPV_KHR_shader_ballot.asciidoc"
      case SubgroupVote =>
        "khronos/spirv-registry/extensions/KHR/SPV_KHR_subgroup_vote.asciidoc"
      case ExpectAssume =>
        "khronos/spirv-registry/extensions/KHR/SPV_KHR_expect_assume.asciidoc"
      case BFloat16Conversion =>
        "khronos/spirv-registry/extensions/INTEL/SPV_INTEL_bfloat16_conversion.asciidoc"
      case AtomicFloatAdd =>
        "khronos/spirv-registry/extensions/EXT/SPV_EXT_shader_atomic_float_add.asciidoc"
      case AtomicFloatMinMax =>
        "khronos/spirv-registry/extensions/EXT/SPV_EXT_shader_atomic_float_min_max.asciidoc"
      case IntelSubgroups =>
        "khronos/spirv-registry/extensions/INTEL/SPV_INTEL_subgroups.asciidoc"
      case MaskedGatherScatter =>
        "khronos/spirv-registry/extensions/INTEL/SPV_INTEL_masked_gather_scatter.asciidoc"
      case UniformGroupInstructions =>
        "khronos/spirv-registry/extensions/KHR/SPV_KHR_uniform_group_instructions.asciidoc"
      case NVAtomicFloat16Vector =>
        "khronos/spirv-registry/extensions/NV/SPV_NV_shader_atomic_fp16_vector.asciidoc"
      case CooperativeMatrix =>
        "khronos/spirv-registry/extensions/KHR/SPV_KHR_cooperative_matrix.asciidoc"
      case CooperativeMatrixNV =>
        "khronos/spirv-registry/extensions/NV/SPV_NV_cooperative_matrix.asciidoc"
      case CooperativeMatrix2 =>
        "khronos/spirv-registry/extensions/NV/SPV_NV_cooperative_matrix2.asciidoc"
      case CooperativeVector =>
        "khronos/spirv-registry/extensions/NV/SPV_NV_cooperative_vector.asciidoc"
      case TensorARM =>
        "khronos/spirv-registry/extensions/ARM/SPV_ARM_tensors.asciidoc"
      case IntelMediaBlockIO =>
        "khronos/spirv-registry/extensions/INTEL/SPV_INTEL_media_block_io.asciidoc"
      case Fma =>
        "khronos/spirv-registry/extensions/KHR/SPV_KHR_fma.asciidoc"
      case PoisonFreeze =>
        "khronos/spirv-registry/extensions/KHR/SPV_KHR_poison_freeze.asciidoc"
      case TensorFloat32 =>
        "khronos/spirv-registry/extensions/INTEL/SPV_INTEL_tensor_float32_conversion.asciidoc"
      case ArithmeticFence =>
        "khronos/spirv-registry/extensions/EXT/SPV_EXT_arithmetic_fence.asciidoc"
      case Abort =>
        "khronos/spirv-registry/extensions/KHR/SPV_KHR_abort.asciidoc"
      case ReplicatedComposites =>
        "khronos/spirv-registry/extensions/EXT/SPV_EXT_replicated_composites.asciidoc"
      case OcpMicroscalingTypes =>
        "khronos/spirv-registry/extensions/EXT/SPV_EXT_ocp_microscaling_types.asciidoc"
      case SubgroupPartitioned =>
        "khronos/spirv-registry/extensions/EXT/SPV_EXT_shader_subgroup_partitioned.asciidoc"
      case IntelTernaryBitwise =>
        "khronos/spirv-registry/extensions/INTEL/SPV_INTEL_ternary_bitwise_function.asciidoc"
      case IntelShaderIntegerFunctions2 =>
        "khronos/spirv-registry/extensions/INTEL/SPV_INTEL_shader_integer_functions2.asciidoc"
      case TaskSequence =>
        "khronos/spirv-registry/extensions/ALTERA/SPV_ALTERA_task_sequence.asciidoc"
      case BlockingPipes =>
        "khronos/spirv-registry/extensions/ALTERA/SPV_ALTERA_blocking_pipes.asciidoc"
      case IntelSubgroupMMA =>
        "khronos/spirv-registry/extensions/INTEL/SPV_INTEL_subgroup_matrix_multiply_accumulate.asciidoc"
      case IntelMemoryAccessAliasing =>
        "khronos/spirv-registry/extensions/INTEL/SPV_INTEL_memory_access_aliasing.asciidoc"
      case IntelLongComposites =>
        "khronos/spirv-registry/extensions/INTEL/SPV_INTEL_long_composites.asciidoc"
      case IntelVariableLengthArray =>
        "khronos/spirv-registry/extensions/INTEL/SPV_INTEL_variable_length_array.asciidoc"
      case Intel2DBlockIO =>
        "khronos/spirv-registry/extensions/INTEL/SPV_INTEL_2d_block_io.asciidoc"
      case IntelPredicatedIO =>
        "khronos/spirv-registry/extensions/INTEL/SPV_INTEL_predicated_io.asciidoc"
      case IntelSubgroupBufferPrefetch =>
        "khronos/spirv-registry/extensions/INTEL/SPV_INTEL_subgroup_buffer_prefetch.asciidoc"
      case IntelFunctionPointers => "intel-llvm/SPV_INTEL_function_pointers.asciidoc"
      case IntelBindlessImages   => "intel-llvm/SPV_INTEL_bindless_images.asciidoc"
      case IntelFunctionVariants => "intel-llvm/SPV_INTEL_function_variants.asciidoc"
      case RawAccessChainsNV     =>
        "khronos/spirv-registry/extensions/NV/SPV_NV_raw_access_chains.asciidoc"
      case QcomCooperativeMatrixConversion =>
        "khronos/spirv-registry/extensions/QCOM/SPV_QCOM_cooperative_matrix_conversion.asciidoc"
      case TensorAddressingNV =>
        "khronos/spirv-registry/extensions/NV/SPV_NV_tensor_addressing.asciidoc"
    }
  }

  enum Citation derives CanEqual {
    case Quoted(document: Document, section: String, instruction: String, quote: String)
    case Reference(reference: String)
    case WithException(base: Citation, exception: Citation)

    def text: String = this match {
      case Quoted(document, section, instruction, quote) =>
        val where = Vector(document.title, if (section.isEmpty) "" else s"section $section", instruction)
          .filter(_.nonEmpty)
          .mkString(", ")
        s"""$where: "$quote""""
      case Reference(reference)           => reference
      case WithException(base, exception) => s"${base.text} Exception: ${exception.text}"
    }
  }

  object Citation {
    def quoted(document: Document, section: String, instruction: String, quote: String): Citation =
      Quoted(document, section, instruction, quote)

    def core(section: String, instruction: String, quote: String): Citation =
      Quoted(Document.SPIRV, section, instruction, quote)

    def untyped(section: String, instruction: String, quote: String): Citation =
      Quoted(Document.UntypedPointers, section, instruction, quote)

    def glsl(instruction: String, quote: String): Citation =
      Quoted(Document.GlslStd450, "", instruction, quote)

    def opencl(instruction: String, quote: String): Citation =
      Quoted(Document.OpenCLStd, "", instruction, quote)

    def halfFloatFetch(quote: String): Citation =
      Quoted(Document.HalfFloatFetch, "", "", quote)
  }

  case class Rule(
      opcode: String,
      operand: String,
      predicate: Predicate,
      citation: Citation,
      detail: String = "",
      environments: Vector[String] = Vector.empty,
      name: String = ""
  )

  object Rule {
    def apply(opcode: String, operand: String, predicate: Predicate, reference: String): Rule =
      new Rule(opcode, operand, predicate, Citation.Reference(reference))

    def apply(opcode: String, operand: String, predicate: Predicate, reference: String, detail: String): Rule =
      new Rule(opcode, operand, predicate, Citation.Reference(reference), detail)
  }

  case class ExtInstRule(
      set: String,
      instruction: String,
      index: Int,
      operand: String,
      quantifier: String,
      predicate: Predicate,
      citation: Citation,
      detail: String = ""
  )

  def image(
      throughSampledImage: Boolean,
      dims: Vector[String] = Vector.empty,
      sampled: Vector[Long] = Vector.empty,
      ms: Vector[Long] = Vector.empty,
      arrayed: Vector[Long] = Vector.empty,
      pointer: Boolean = false
  ): Predicate = Predicate.Image(throughSampledImage, dims, sampled, ms, arrayed, pointer)

  private val shaderCapability = Predicate.HasCapability("Shader")

  private val scopeRule: Predicate = all(
    Predicate.Scope,
    Predicate.Implies(shaderCapability, Predicate.IsConstant),
    Predicate.Implies(
      all(Predicate.ScopeIs(Vector("Device")), Predicate.MemoryModelIs(Vector("Vulkan"))),
      Predicate.HasCapability("VulkanMemoryModelDeviceScope")
    ),
    Predicate.Implies(Predicate.ScopeIs(Vector("QueueFamily")), Predicate.HasCapability("VulkanMemoryModel"))
  )

  private val memorySemanticsRule: Predicate = all(
    Predicate.MemorySemantics,
    Predicate.Implies(shaderCapability, Predicate.IsConstant),
    Predicate.MemorySemanticsAtMostOne(Vector("Acquire", "Release", "AcquireRelease", "SequentiallyConsistent")),
    Predicate.Implies(
      Predicate.MemoryModelIs(Vector("Vulkan")),
      Predicate.MemorySemanticsExcludes(Vector("SequentiallyConsistent"))
    ),
    Predicate.Implies(
      Predicate.MemorySemanticsHasAny(Vector("OutputMemory", "MakeAvailable", "MakeVisible", "Volatile")),
      Predicate.HasCapability("VulkanMemoryModel")
    ),
    Predicate.Implies(Predicate.MemorySemanticsHasAny(Vector("UniformMemory")), shaderCapability)
  )

  private val memoryAccessRule: Predicate = all(
    Predicate.MaskImplies("MakePointerAvailable", "NonPrivatePointer"),
    Predicate.MaskImplies("MakePointerVisible", "NonPrivatePointer")
  )

  val kinds: Vector[(String, String, Predicate, Citation)] = Vector(
    (
      "IdResultType",
      "IdResultType",
      Predicate.IsType,
      Citation.core(
        "2.8 Types",
        "",
        "The Result <id> of an OpTypeXXX instruction becomes a type <id> for future use where type <id>s are needed"
      )
    ),
    (
      "IdScope",
      "IdScope",
      scopeRule,
      Citation.core(
        "3.2.26 Scope <id>",
        "",
        "Must be an <id> of a 32-bit integer scalar. Its value is expected to be one of the values in the table below. If validation rules or the client API require a constant <id>, it is invalid for it to not be one of these values."
      )
    ),
    (
      "IdMemorySemantics",
      "IdMemorySemantics",
      memorySemanticsRule,
      Citation.core(
        "3.2.24 Memory Semantics <id>",
        "",
        "The value\u2019s type must be a 32-bit integer scalar. This value is expected to be formed only from the bits in the table below, where at most one of these four bits can be set: Acquire, Release, AcquireRelease, or SequentiallyConsistent."
      )
    ),
    (
      "MemoryAccess",
      "MemoryAccess",
      memoryAccessRule,
      Citation.core(
        "3.2.25 Memory Operands",
        "",
        "Requires NonPrivatePointer to also be set."
      )
    )
  ) ++ SPIRVRulesL4Layout.kinds ++ SPIRVRulesL2Image.kinds ++ SPIRVRulesExtTensorARM.kinds ++
    SPIRVRulesExtMemoryAliasing.kinds

  private val typeSource      = "SPIRV-Tools validate_type.cpp"
  private val imageSource     = "SPIRV-Tools validate_image.cpp ValidateTypeImage"
  private val cfgSource       = "SPIRV-Tools validate_cfg.cpp"
  private val functionSource  = "SPIRV-Tools validate_function.cpp"
  private val memorySource    = "SPIRV-Tools validate_memory.cpp"
  private val atomicSource    = "SPIRV-Tools validate_atomics.cpp AtomicsPass"
  private val compositeSource = "SPIRV-Tools validate_composites.cpp"
  private val groupSource     = "SPIRV-Tools validate_group.cpp ValidateGroupAnyAll"
  private val selectionSource = "SPIR-V unified spec, OpSelectionMerge"

  private val label    = Predicate.Declares(Vector("OpLabel"))
  private val pointer  = Predicate.ValueOf(Vector(TypeClass.Pointer))
  private val intValue = Predicate.ValueOf(Vector(TypeClass.Integer))

  val families: Vector[(String, Vector[Rule])] = Vector(
    "typeDeclarations" -> Vector(
      Rule("OpTypeVector", "Component Type", Predicate.ScalarComponent, s"$typeSource ValidateTypeVector"),
      Rule(
        "OpTypeVector",
        "Component Count",
        Predicate.AnyOf(
          Vector(
            Predicate.OneOf(Vector(2L, 3L, 4L, 8L, 16L)),
            Predicate.All(Vector(Predicate.HasCapability("LongVectorEXT"), Predicate.NotOneOf(Vector(0L))))
          )
        ),
        s"$typeSource ValidateTypeVector"
      ),
      Rule(
        "OpTypeMatrix",
        "Column Type",
        Predicate.TypeOf(Vector(TypeClass.Vector)),
        s"$typeSource ValidateTypeMatrix"
      ),
      Rule("OpTypeMatrix", "Column Count", Predicate.OneOf(Vector(2L, 3L, 4L)), s"$typeSource ValidateTypeMatrix"),
      Rule(
        "OpTypeInt",
        "Width",
        Predicate.AnyOf(
          Vector(
            Predicate.WholeBytes,
            Predicate.All(
              Vector(
                Predicate.HasCapability("ArbitraryPrecisionIntegersALTERA"),
                Predicate.NotOneOf(Vector(0L))
              )
            ),
            Predicate.All(
              Vector(Predicate.HasCapability("Int4TypeINTEL"), Predicate.OneOf(Vector(4L)))
            )
          )
        ),
        s"$typeSource ValidateTypeInt"
      ),
      Rule("OpTypeInt", "Signedness", Predicate.OneOf(Vector(0L, 1L)), s"$typeSource ValidateTypeInt"),
      Rule(
        "OpTypeFloat",
        "Width",
        Predicate.OneOf(Vector(6L, 8L, 16L, 32L, 64L)),
        s"$typeSource ValidateTypeFloat"
      ),
      Rule("OpTypePointer", "Type", Predicate.IsType, s"$typeSource ValidateTypePointer"),
      Rule("OpTypeArray", "Element Type", Predicate.IsType, s"$typeSource ValidateTypeArray"),
      Rule("OpTypeFunction", "Return Type", Predicate.IsType, s"$typeSource ValidateTypeFunction"),
      Rule(
        "OpTypeImage",
        "Sampled Type",
        Predicate.TypeOf(Vector(TypeClass.Void, TypeClass.Integer, TypeClass.Floating)),
        imageSource
      ),
      Rule("OpTypeImage", "Depth", Predicate.OneOf(Vector(0L, 1L, 2L)), imageSource),
      Rule("OpTypeImage", "Arrayed", Predicate.OneOf(Vector(0L, 1L)), imageSource),
      Rule("OpTypeImage", "MS", Predicate.OneOf(Vector(0L, 1L)), imageSource),
      Rule("OpTypeImage", "Sampled", Predicate.OneOf(Vector(0L, 1L, 2L)), imageSource)
    ),
    "controlFlow" -> Vector(
      Rule(
        "OpFunction",
        "Function Type",
        Predicate.TypeOf(Vector(TypeClass.Function)),
        s"$functionSource ValidateFunction"
      ),
      Rule(
        "OpFunctionCall",
        "Function",
        Predicate.Declares(Vector("OpFunction")),
        s"$functionSource ValidateFunctionCall"
      ),
      Rule("OpBranch", "Target Label", label, s"$cfgSource ValidateBranch"),
      Rule(
        "OpBranchConditional",
        "Condition",
        Predicate.ValueOf(Vector(TypeClass.Bool)),
        s"$cfgSource ValidateBranchConditional"
      ),
      Rule("OpBranchConditional", "True Label", label, s"$cfgSource ValidateBranchConditional"),
      Rule("OpBranchConditional", "False Label", label, s"$cfgSource ValidateBranchConditional"),
      Rule("OpSwitch", "Selector", intValue, s"$cfgSource ValidateSwitch"),
      Rule("OpSwitch", "Default", label, s"$cfgSource ValidateSwitch"),
      Rule("OpSelectionMerge", "Merge Block", label, selectionSource),
      Rule("OpLoopMerge", "Merge Block", label, s"$cfgSource ValidateLoopMerge"),
      Rule("OpLoopMerge", "Continue Target", label, s"$cfgSource ValidateLoopMerge")
    ),
    "memory" -> Vector(
      Rule("OpLoad", "Pointer", pointer, s"$memorySource ValidateLoad"),
      Rule("OpStore", "Pointer", pointer, s"$memorySource ValidateStore"),
      Rule("OpCopyMemory", "Target", pointer, s"$memorySource ValidateCopyMemory"),
      Rule("OpCopyMemory", "Source", pointer, s"$memorySource ValidateCopyMemory"),
      Rule(
        "OpVariable",
        "IdResultType",
        Predicate.TypeOf(Vector(TypeClass.Pointer)),
        s"$memorySource ValidateVariable"
      ),
      Rule("OpAccessChain", "Base", pointer, s"$memorySource ValidateAccessChain"),
      Rule("OpAccessChain", "Indexes", intValue, s"$memorySource ValidateAccessChain"),
      Rule("OpInBoundsAccessChain", "Base", pointer, s"$memorySource ValidateAccessChain"),
      Rule("OpInBoundsAccessChain", "Indexes", intValue, s"$memorySource ValidateAccessChain"),
      Rule("OpPtrAccessChain", "Base", pointer, s"$memorySource ValidatePtrAccessChain"),
      Rule("OpPtrAccessChain", "Element", intValue, s"$memorySource ValidatePtrAccessChain"),
      Rule("OpPtrAccessChain", "Indexes", intValue, s"$memorySource ValidatePtrAccessChain")
    ),
    "atomics" -> Vector(
      Rule("OpAtomicLoad", "Pointer", pointer, atomicSource),
      Rule("OpAtomicStore", "Pointer", pointer, atomicSource),
      Rule("OpAtomicExchange", "Pointer", pointer, atomicSource),
      Rule("OpAtomicIAdd", "Pointer", pointer, atomicSource),
      Rule("OpAtomicCompareExchange", "Pointer", pointer, atomicSource)
    ),
    "composites" -> Vector(
      Rule(
        "OpVectorExtractDynamic",
        "Vector",
        Predicate.ValueOf(Vector(TypeClass.Vector)),
        s"$compositeSource ValidateVectorExtractDynamic"
      ),
      Rule(
        "OpVectorExtractDynamic",
        "Index",
        intValue,
        s"$compositeSource ValidateVectorExtractDynamic"
      ),
      Rule("OpGroupAll", "Predicate", Predicate.ValueOf(Vector(TypeClass.Bool)), groupSource)
    )
  ) ++ SPIRVRulesL2Arithmetic.families ++ SPIRVRulesL2GroupsImages.families ++
    SPIRVRulesL2GroupNonUniform.families ++ SPIRVRulesL6Memory.families ++
    SPIRVRulesL2Relational.families ++ SPIRVRulesL2Bit.families ++ SPIRVRulesL2Atomic.families ++
    SPIRVRulesL2Composite.families ++ SPIRVRulesL2MemoryOperands.families ++ SPIRVRulesL2Constant.families ++
    SPIRVRulesL2ControlFlow.families ++ SPIRVRulesL2Function.families ++ SPIRVRulesL2Image.families ++
    SPIRVRulesCoreTypes.families ++ SPIRVRulesCoreAnnotations.families ++ SPIRVRulesCoreModeSetting.families ++
    SPIRVRulesCoreSmall.families ++ SPIRVRulesCoreCapabilities.families ++ SPIRVRulesCoreAddresses.families ++
    SPIRVRulesCorePipes.families ++ SPIRVRulesCoreDeviceEnqueue.families ++
    SPIRVRulesCoreSubgroupDispatch.families ++ SPIRVRulesCoreShader.families ++
    SPIRVRulesCoreDebug.families ++ SPIRVRulesCoreExtension.families ++
    Vector("amdxShaderEnqueue" -> SPIRVRulesAMDXShaderEnqueue.rules) ++
    SPIRVRulesTaskSequence.families ++
    SPIRVRulesL4Layout.families ++ SPIRVRulesBindless.families ++ SPIRVRulesExtShaderBallot.families ++
    SPIRVRulesExtSubgroupVote.families ++ SPIRVRulesExtExpectAssume.families ++
    SPIRVRulesExtBFloat16Conversion.families ++ SPIRVRulesExtAtomicFloat.families ++
    SPIRVRulesExtMaskedGatherScatter.families ++ SPIRVRulesExtUniformGroupInstructions.families ++
    SPIRVRulesExtIntelSubgroups.families ++ SPIRVRulesExtCooperativeMatrix.families ++
    SPIRVRulesExtCooperativeMatrixNV.families ++ SPIRVRulesExtCooperativeMatrix2.families ++
    SPIRVRulesExtCooperativeVector.families ++ SPIRVRulesExtTensorARM.families ++ SPIRVRulesExtMediaBlockIO.families ++
    SPIRVRulesExtFma.families ++ SPIRVRulesExtArithmeticFence.families ++ SPIRVRulesExtPoisonFreeze.families ++
    SPIRVRulesExtTensorFloat32.families ++ SPIRVRulesExtUnique.families ++ SPIRVRulesExtSubgroupMMA.families ++
    SPIRVRulesExtMemoryAliasing.families ++ SPIRVRulesExtLongComposites.families ++
    SPIRVRulesExtVariableLengthArray.families ++ SPIRVRulesExt2DBlockIO.families ++
    SPIRVRulesExtPredicatedIO.families ++ SPIRVRulesExtBindlessImages.families ++
    SPIRVRulesExtFunctionPointers.families ++ SPIRVRulesExtFunctionVariants.families ++
    SPIRVRulesExtRawAccessChains.families ++ SPIRVRulesExtQcomCooperativeMatrix.families ++
    SPIRVRulesExtTensorAddressing.families

  val extended: Vector[(String, Vector[ExtInstRule])] =
    SPIRVRulesL2GroupsImages.extended ++ SPIRVRulesExtInstGlsl.extended ++ SPIRVRulesExtInstOpenCL.extended
}
