// Generated from the pinned Khronos SPIR-V core grammar. Regenerate with: sbt codegen
package net.kurobako.gemstone.isa.spirv

import javax.annotation.processing.Generated

import net.kurobako.gemstone.collection.*

@Generated(Array("sbt codegen"))
object RuleTable {
  val rules: Vec[Rule] = kinds ++ typeDeclarations ++ controlFlow ++ memory ++ atomics ++ composites ++
    l2ArithmeticInteger_0 ++ l2ArithmeticInteger_1 ++ l2ArithmeticFloating_0 ++ l2ArithmeticFloating_1 ++
    l2ConversionNumeric ++ l2ConversionWidth ++ l2ArithmeticLinearAlgebra_0 ++ l2ArithmeticLinearAlgebra_1 ++
    l2ArithmeticExtended ++ l2ArithmeticDotProduct_0 ++ l2ArithmeticDotProduct_1 ++ l2ConversionPointer ++ groups_0 ++
    groups_1 ++ images_0 ++ images_1 ++ images_2 ++ groupNonUniform_0 ++ groupNonUniform_1 ++ groupNonUniform_2 ++
    groupNonUniform_3 ++ groupNonUniform_4 ++ groupNonUniform_5 ++ groupNonUniform_6 ++ groupNonUniform_7 ++
    l6MemoryModel ++ l6MemoryOperands ++ l6AtomicStorageLoadStore ++ l6AtomicStorageExchange ++
    l6AtomicStorageBitwise ++ l6AtomicStorageFlags ++ l6AtomicStorageFloat ++ l6Decorations ++ l6ExecutionScope_0 ++
    l6ExecutionScope_1 ++ l6QuadExecutionScope ++ l6RotateExecutionScope ++ l2RelationalInteger_0 ++
    l2RelationalInteger_1 ++ l2RelationalFloating_0 ++ l2RelationalFloating_1 ++ l2RelationalFloating_2 ++
    l2RelationalLogical_0 ++ l2RelationalLogical_1 ++ l2RelationalLogical_2 ++ l2Bit_0 ++ l2Bit_1 ++ l2Atomic ++
    l2CompositeOperands ++ l2MemoryOperands_0 ++ l2MemoryOperands_1 ++ l2ConstantComposite ++ l2ControlFlow ++
    l2Function ++ imageQueries ++ imageSampling_0 ++ imageSampling_1 ++ imageSampling_2 ++ imageFetchGather_0 ++
    imageFetchGather_1 ++ imageSparse_0 ++ imageSparse_1 ++ imageSparse_2 ++ imageSparse_3 ++ imageSampledType ++
    coreTypeDeclarations ++ coreAnnotation ++ coreModeSetting ++ coreDerivative ++ coreGeometryStreams ++
    coreNamedBarrier ++ coreLiteralSampler ++ coreMatrix ++ coreKernel ++ coreKernelLifetime ++ coreAddresses ++
    blockingPipes ++ corePipes_0 ++ corePipes_1 ++ corePipes_2 ++ corePipes_3 ++ corePipes_4 ++ corePipeStorage ++
    coreDeviceEnqueue_0 ++ coreDeviceEnqueue_1 ++ coreDeviceEnqueue_2 ++ coreDeviceEnqueue_3 ++ coreSubgroupDispatch ++
    coreArrayLength ++ coreShaderDerivative ++ coreDebug ++ coreExtension ++ amdxShaderEnqueue ++ taskSequences ++
    explicitLayout ++ bindlessTexture ++ descriptorHeap ++ extShaderBallot ++ extSubgroupVote ++ extExpectAssume ++
    extBFloat16Conversion ++ extAtomicFloatAdd ++ extAtomicFloatMinMax ++ extAtomicFloatExchange ++
    extMaskedGatherScatter ++ extUniformGroupInstructions_0 ++ extUniformGroupInstructions_1 ++ extIntelSubgroups_0 ++
    extIntelSubgroups_1 ++ extIntelSubgroupBufferPrefetch ++ extCooperativeMatrix_0 ++ extCooperativeMatrix_1 ++
    extCooperativeMatrixNV_0 ++ extCooperativeMatrixNV_1 ++ extCooperativeMatrix2_0 ++ extCooperativeMatrix2_1 ++
    extCooperativeVector_0 ++ extCooperativeVector_1 ++ extCooperativeVector_2 ++ extTensorARM ++ extMediaBlockIO ++
    extFma ++ extArithmeticFence ++ extPoisonFreeze ++ extTensorFloat32 ++ extensionUnique_0 ++ extensionUnique_1 ++
    extensionUnique_2 ++ extensionUnique_3 ++ extSubgroupMMA ++ extMemoryAccessAliasing ++ extLongComposites ++
    extVariableLengthArray ++ ext2DBlockIO_0 ++ ext2DBlockIO_1 ++ ext2DBlockIO_2 ++ ext2DBlockIO_3 ++ extPredicatedIO ++
    extBindlessImages ++ extFunctionPointers ++ extFunctionVariants ++ extRawAccessChains ++ extQcomCooperativeMatrix ++
    extTensorAddressing_0 ++ extTensorAddressing_1 ++ l2Composite ++ l2Memory ++ l2AccessChain_0 ++ l2AccessChain_1 ++
    l2UntypedPointers_0 ++ l2UntypedPointers_1 ++ l5OpenCLTypes ++ l5OpenCLAtomicPointers_0 ++
    l5OpenCLAtomicPointers_1 ++ l5OpenCLAtomicResults_0 ++ l5OpenCLAtomicResults_1 ++ l5OpenCLAtomicValues_0 ++
    l5OpenCLAtomicValues_1 ++ extendedGlsl ++ extendedGlslOperands_0 ++ extendedGlslOperands_1 ++
    extendedGlslOperands_2 ++ extendedGlslOperands_3 ++ extendedGlslOperands_4 ++ extendedGlslOperands_5 ++
    extendedGlslOperands_6 ++ extendedGlslOperands_7 ++ extendedGlslOperands_8 ++ extendedGlslOperands_9 ++
    extendedOpenCL_0 ++ extendedOpenCL_1 ++ extendedOpenCL_2 ++ extendedOpenCL_3 ++ extendedOpenCL_4 ++
    extendedOpenCL_5 ++ extendedOpenCL_6 ++ extendedOpenCL_7 ++ extendedOpenCL_8 ++ extendedOpenCL_9 ++
    extendedOpenCL_10 ++ extendedOpenCL_11 ++ extendedOpenCL_12 ++ extendedOpenCL_13 ++ extendedOpenCL_14 ++
    extendedOpenCL_15 ++ extendedOpenCL_16 ++ extendedOpenCL_17 ++ extendedOpenCL_18 ++ extendedOpenCL_19 ++
    extendedOpenCL_20

  private def kinds: Vec[Rule] = Vec(
    Rule(
      "IdResultType",
      Rule.Target.Kind(OperandKind.IdResultType),
      Predicate.IsType,
      Environments.All,
      "SPIR-V 1.6 rev 8, section 2.8 Types: \"The Result <id> of an OpTypeXXX instruction becomes a type <id> for future use where type <id>s are needed\""
    ),
    Rule(
      "IdScope",
      Rule.Target.Kind(OperandKind.IdScope),
      Predicate.All(Vec(
        Predicate.Scope,
        Predicate.Implies(Predicate.HasCapability(Capability.Shader.toLong), Predicate.IsConstant),
        Predicate.Implies(
          Predicate.All(Vec(Predicate.ScopeIs(Vec(Scope.Device)), Predicate.MemoryModelIs(Vec(MemoryModel.Vulkan)))),
          Predicate.HasCapability(Capability.VulkanMemoryModelDeviceScope.toLong)
        ),
        Predicate.Implies(
          Predicate.ScopeIs(Vec(Scope.QueueFamily)),
          Predicate.HasCapability(Capability.VulkanMemoryModel.toLong)
        )
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.2.26 Scope <id>: \"Must be an <id> of a 32-bit integer scalar. Its value is expected to be one of the values in the table below. If validation rules or the client API require a constant <id>, it is invalid for it to not be one of these values.\""
    ),
    Rule(
      "IdMemorySemantics",
      Rule.Target.Kind(OperandKind.IdMemorySemantics),
      Predicate.All(Vec(
        Predicate.MemorySemantics,
        Predicate.Implies(Predicate.HasCapability(Capability.Shader.toLong), Predicate.IsConstant),
        Predicate.MemorySemanticsAtMostOne(MemorySemantics.Acquire | MemorySemantics.Release |
          MemorySemantics.AcquireRelease | MemorySemantics.SequentiallyConsistent),
        Predicate.Implies(
          Predicate.MemoryModelIs(Vec(MemoryModel.Vulkan)),
          Predicate.MemorySemanticsExcludes(MemorySemantics.SequentiallyConsistent)
        ),
        Predicate.Implies(
          Predicate.MemorySemanticsHasAny(MemorySemantics.OutputMemory | MemorySemantics.MakeAvailable |
            MemorySemantics.MakeVisible | MemorySemantics.Volatile),
          Predicate.HasCapability(Capability.VulkanMemoryModel.toLong)
        ),
        Predicate.Implies(
          Predicate.MemorySemanticsHasAny(MemorySemantics.UniformMemory),
          Predicate.HasCapability(Capability.Shader.toLong)
        )
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.2.24 Memory Semantics <id>: \"The value\u2019s type must be a 32-bit integer scalar. This value is expected to be formed only from the bits in the table below, where at most one of these four bits can be set: Acquire, Release, AcquireRelease, or SequentiallyConsistent.\""
    ),
    Rule(
      "MemoryAccess",
      Rule.Target.Kind(OperandKind.MemoryAccess),
      Predicate.All(Vec(
        Predicate.MaskImplies(MemoryAccess.MakePointerAvailable, MemoryAccess.NonPrivatePointer),
        Predicate.MaskImplies(MemoryAccess.MakePointerVisible, MemoryAccess.NonPrivatePointer)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.2.25 Memory Operands: \"Requires NonPrivatePointer to also be set.\""
    ),
    Rule(
      "Decoration.Block.Target",
      Rule.Target.Kind(OperandKind.Decoration),
      Predicate.DecorationTarget(Decoration.Block.toLong, Vec(DecorationSubject.StructType)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.2.19 Decoration: \"Apply only to a structure type to establish it is a memory interface block.\""
    ),
    Rule(
      "Decoration.BufferBlock.Target",
      Rule.Target.Kind(OperandKind.Decoration),
      Predicate.DecorationTarget(Decoration.BufferBlock.toLong, Vec(DecorationSubject.StructType)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.2.19 Decoration: \"Apply only to a structure type to establish it is a memory interface block.\""
    ),
    Rule(
      "Decoration.Offset.Target",
      Rule.Target.Kind(OperandKind.Decoration),
      Predicate.DecorationTarget(Decoration.Offset.toLong, Vec(DecorationSubject.Member)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.2.19 Decoration: \"Apply only to a structure-type member.\""
    ),
    Rule(
      "Decoration.ArrayStride.Target",
      Rule.Target.Kind(OperandKind.Decoration),
      Predicate.DecorationTarget(
        Decoration.ArrayStride.toLong,
        Vec(DecorationSubject.ArrayType, DecorationSubject.PointerType)
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.2.19 Decoration: \"Apply to an array type to specify the stride, in bytes, of the array\u2019s elements. Can also apply to a pointer type to an array element.\""
    ),
    Rule(
      "Decoration.MatrixStride.Target",
      Rule.Target.Kind(OperandKind.Decoration),
      Predicate.DecorationTarget(Decoration.MatrixStride.toLong, Vec(DecorationSubject.MatrixMember)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.2.19 Decoration: \"Applies only to a member of a structure type. Only valid on a matrix or array whose most basic element is a matrix.\""
    ),
    Rule(
      "Decoration.RowMajor.Target",
      Rule.Target.Kind(OperandKind.Decoration),
      Predicate.DecorationTarget(Decoration.RowMajor.toLong, Vec(DecorationSubject.MatrixMember)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.2.19 Decoration: \"Applies only to a member of a structure type. Only valid on a matrix or array whose most basic element is a matrix.\""
    ),
    Rule(
      "Decoration.ColMajor.Target",
      Rule.Target.Kind(OperandKind.Decoration),
      Predicate.DecorationTarget(Decoration.ColMajor.toLong, Vec(DecorationSubject.MatrixMember)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.2.19 Decoration: \"Applies only to a member of a structure type. Only valid on a matrix or array whose most basic element is a matrix.\""
    ),
    Rule(
      "Decoration.Block.BufferBlock.Exclusive",
      Rule.Target.Kind(OperandKind.Decoration),
      Predicate.DecorationExclusive(Vec(Decoration.Block.toLong, Decoration.BufferBlock.toLong)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 2.16.2 Validation Rules for Shader Capabilities: \"It is invalid to apply more than one of Block and BufferBlock decorations to a structure type.\""
    ),
    Rule(
      "Decoration.RowMajor.ColMajor.Exclusive",
      Rule.Target.Kind(OperandKind.Decoration),
      Predicate.DecorationExclusive(Vec(Decoration.RowMajor.toLong, Decoration.ColMajor.toLong)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.2.19 Decoration: \"Must not be used with ColMajor on the same matrix or matrix aggregate.\""
    ),
    Rule(
      "Decoration.Block.Nested",
      Rule.Target.Kind(OperandKind.Decoration),
      Predicate.BlockNotNested,
      Environments.All,
      "SPIR-V 1.6 rev 8, section 2.16.2 Validation Rules for Shader Capabilities: \"Block and BufferBlock decorations must not decorate a structure type that is nested at any level inside another structure type decorated with Block or BufferBlock.\""
    ),
    Rule(
      "Decoration.ArrayStride.Positive",
      Rule.Target.Kind(OperandKind.Decoration),
      Predicate.PositiveStride(Decoration.ArrayStride.toLong),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 2.2.2 Types: \"Each ArrayStride and MatrixStride must be greater than zero.\""
    ),
    Rule(
      "Decoration.MatrixStride.Positive",
      Rule.Target.Kind(OperandKind.Decoration),
      Predicate.PositiveStride(Decoration.MatrixStride.toLong),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 2.2.2 Types: \"Each ArrayStride and MatrixStride must be greater than zero.\""
    ),
    Rule(
      "ImageOperands.NonZero",
      Rule.Target.Kind(OperandKind.ImageOperands),
      Predicate.NotOneOf(Vec(0L)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.2.13 Image Operands: \"At least one bit must be set\""
    ),
    Rule(
      "ImageOperands.Bias",
      Rule.Target.Kind(OperandKind.ImageOperands),
      Predicate.AnyOf(Vec(
        Predicate.MaskParameter(
          ImageOperands.Bias,
          0,
          Vec(TypeCheck.Shape(Vec(TypeClass.Floating), Vec(1L), Vec(32L)))
        ),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.Float16ImageAMD.toLong),
          Predicate.MaskParameter(
            ImageOperands.Bias,
            0,
            Vec(TypeCheck.Shape(Vec(TypeClass.Floating), Vec(1L), Vec(16L)))
          )
        ))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.2.13 Image Operands: \"It must be a 32-bit floating-point type scalar using the IEEE 754 encoding.\" Exception: SPV_AMD_gpu_shader_half_float_fetch: \"floating-point type (incl. 16-bit OpTypeFloat) scalar\""
    ),
    Rule(
      "ImageOperands.Lod",
      Rule.Target.Kind(OperandKind.ImageOperands),
      Predicate.AnyOf(Vec(
        Predicate.MaskParameter(
          ImageOperands.Lod,
          0,
          Vec(TypeCheck.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec(1L), Vec(32L)))
        ),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.Float16ImageAMD.toLong),
          Predicate.MaskParameter(
            ImageOperands.Lod,
            0,
            Vec(TypeCheck.Shape(Vec(TypeClass.Floating), Vec(1L), Vec(16L)))
          )
        ))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.2.13 Image Operands: \"For sampling operations, it must be a 32-bit floating-point type scalar using the IEEE 754 encoding. For fetch operations, it must be a 32-bit integer type scalar.\" Exception: SPV_AMD_gpu_shader_half_float_fetch: \"For sampling operations, it must be a floating-point type (incl. 16-bit OpTypeFloat) scalar.\""
    ),
    Rule(
      "ImageOperands.Grad.Dx",
      Rule.Target.Kind(OperandKind.ImageOperands),
      Predicate.AnyOf(Vec(
        Predicate.MaskParameter(
          ImageOperands.Grad,
          0,
          Vec(TypeCheck.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(32L)))
        ),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.Float16ImageAMD.toLong),
          Predicate.MaskParameter(
            ImageOperands.Grad,
            0,
            Vec(TypeCheck.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L)))
          )
        ))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.2.13 Image Operands: \"They must be a scalar or vector of 32-bits floating-point type using the IEEE 754 encoding.\" Exception: SPV_AMD_gpu_shader_half_float_fetch: \"incl. 16-bit OpTypeFloat\""
    ),
    Rule(
      "ImageOperands.Grad.Dy",
      Rule.Target.Kind(OperandKind.ImageOperands),
      Predicate.AnyOf(Vec(
        Predicate.MaskParameter(
          ImageOperands.Grad,
          1,
          Vec(TypeCheck.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(32L)))
        ),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.Float16ImageAMD.toLong),
          Predicate.MaskParameter(
            ImageOperands.Grad,
            1,
            Vec(TypeCheck.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L)))
          )
        ))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.2.13 Image Operands: \"They must be a scalar or vector of 32-bits floating-point type using the IEEE 754 encoding.\" Exception: SPV_AMD_gpu_shader_half_float_fetch: \"incl. 16-bit OpTypeFloat\""
    ),
    Rule(
      "ImageOperands.ConstOffset",
      Rule.Target.Kind(OperandKind.ImageOperands),
      Predicate.MaskParameter(
        ImageOperands.ConstOffset,
        0,
        Vec(TypeCheck.Shape(Vec(TypeClass.Integer), Vec.empty, Vec(32L)), TypeCheck.Constant)
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.2.13 Image Operands: \"It must be an <id> of a constant instruction with a 32-bit scalar or vector integer type.\""
    ),
    Rule(
      "ImageOperands.Offset",
      Rule.Target.Kind(OperandKind.ImageOperands),
      Predicate.MaskParameter(
        ImageOperands.Offset,
        0,
        Vec(TypeCheck.Shape(Vec(TypeClass.Integer), Vec.empty, Vec(32L)))
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.2.13 Image Operands: \"It must be a 32-bit scalar or vector of integer type.\""
    ),
    Rule(
      "ImageOperands.ConstOffsets",
      Rule.Target.Kind(OperandKind.ImageOperands),
      Predicate.MaskParameter(
        ImageOperands.ConstOffsets,
        0,
        Vec(TypeCheck.ArrayOf(Vec(TypeClass.Integer), 2L, 4L, Vec(32L)), TypeCheck.Constant)
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.2.13 Image Operands: \"Offsets must be an <id> of a constant instruction making an array of size four of vectors of two 32-bits integer components.\""
    ),
    Rule(
      "ImageOperands.Sample",
      Rule.Target.Kind(OperandKind.ImageOperands),
      Predicate.MaskParameter(ImageOperands.Sample, 0, Vec(TypeCheck.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L)))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.2.13 Image Operands: \"It must be a 32-bit integer type scalar.\""
    ),
    Rule(
      "ImageOperands.MinLod",
      Rule.Target.Kind(OperandKind.ImageOperands),
      Predicate.AnyOf(Vec(
        Predicate.MaskParameter(
          ImageOperands.MinLod,
          0,
          Vec(TypeCheck.Shape(Vec(TypeClass.Floating), Vec(1L), Vec(32L)))
        ),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.Float16ImageAMD.toLong),
          Predicate.MaskParameter(
            ImageOperands.MinLod,
            0,
            Vec(TypeCheck.Shape(Vec(TypeClass.Floating), Vec(1L), Vec(16L)))
          )
        ))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.2.13 Image Operands: \"It must be a 32-bit floating-point type scalar using the IEEE 754 encoding.\" Exception: SPV_AMD_gpu_shader_half_float_fetch: \"floating-point type (incl. 16-bit OpTypeFloat) scalar\""
    ),
    Rule(
      "ImageOperands.MakeTexelAvailable",
      Rule.Target.Kind(OperandKind.ImageOperands),
      Predicate.MaskParameter(ImageOperands.MakeTexelAvailable, 0, Vec(TypeCheck.Scope)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.2.13 Image Operands: \"A following operand is the memory scope that controls the availability operation.\""
    ),
    Rule(
      "ImageOperands.MakeTexelVisible",
      Rule.Target.Kind(OperandKind.ImageOperands),
      Predicate.MaskParameter(ImageOperands.MakeTexelVisible, 0, Vec(TypeCheck.Scope)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.2.13 Image Operands: \"A following operand is the memory scope that controls the visibility operation.\""
    ),
    Rule(
      "TensorOperands.NonPrivateElement",
      Rule.Target.Kind(OperandKind.TensorOperands),
      Predicate.All(Vec(
        Predicate.MaskImplies(TensorOperands.MakeElementAvailableARM, TensorOperands.NonPrivateElementARM),
        Predicate.MaskImplies(TensorOperands.MakeElementVisibleARM, TensorOperands.NonPrivateElementARM)
      )),
      Environments.All,
      "SPV_ARM_tensors rev 2, section Tensor Operands: \"Requires NonPrivateElementARM to also be set.\""
    ),
    Rule(
      "MemoryAccess.AliasScope",
      Rule.Target.Kind(OperandKind.MemoryAccess),
      Predicate.All(Vec(
        Predicate.MaskParameter(
          MemoryAccess.AliasScopeINTELMask,
          0,
          Vec(TypeCheck.Declares(Vec("OpAliasScopeListDeclINTEL")))
        ),
        Predicate.MaskParameter(
          MemoryAccess.NoAliasINTELMask,
          0,
          Vec(TypeCheck.Declares(Vec("OpAliasScopeListDeclINTEL")))
        )
      )),
      Environments.All,
      "SPV_INTEL_memory_access_aliasing rev 3: \"The Result is used by AliasScopeINTEL and NoAliasINTEL decorations and AliasScopeINTEL and NoAliasINTEL memory operands.\""
    )
  )

  private def typeDeclarations: Vec[Rule] = Vec(
    Rule(
      "OpTypeVector.ComponentType",
      Rule.Target.Operand("OpTypeVector", 1, "Component Type", OperandQuantifier.One),
      Predicate.ScalarComponent,
      Environments.All,
      "SPIRV-Tools validate_type.cpp ValidateTypeVector"
    ),
    Rule(
      "OpTypeVector.ComponentCount",
      Rule.Target.Operand("OpTypeVector", 2, "Component Count", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.OneOf(Vec(2L, 3L, 4L, 8L, 16L)),
        Predicate.All(Vec(Predicate.HasCapability(Capability.LongVectorEXT.toLong), Predicate.NotOneOf(Vec(0L))))
      )),
      Environments.All,
      "SPIRV-Tools validate_type.cpp ValidateTypeVector"
    ),
    Rule(
      "OpTypeMatrix.ColumnType",
      Rule.Target.Operand("OpTypeMatrix", 1, "Column Type", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Vector)),
      Environments.All,
      "SPIRV-Tools validate_type.cpp ValidateTypeMatrix"
    ),
    Rule(
      "OpTypeMatrix.ColumnCount",
      Rule.Target.Operand("OpTypeMatrix", 2, "Column Count", OperandQuantifier.One),
      Predicate.OneOf(Vec(2L, 3L, 4L)),
      Environments.All,
      "SPIRV-Tools validate_type.cpp ValidateTypeMatrix"
    ),
    Rule(
      "OpTypeInt.Width",
      Rule.Target.Operand("OpTypeInt", 1, "Width", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.WholeBytes,
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.ArbitraryPrecisionIntegersALTERA.toLong),
          Predicate.NotOneOf(Vec(0L))
        )),
        Predicate.All(Vec(Predicate.HasCapability(Capability.Int4TypeINTEL.toLong), Predicate.OneOf(Vec(4L))))
      )),
      Environments.All,
      "SPIRV-Tools validate_type.cpp ValidateTypeInt"
    ),
    Rule(
      "OpTypeInt.Signedness",
      Rule.Target.Operand("OpTypeInt", 2, "Signedness", OperandQuantifier.One),
      Predicate.OneOf(Vec(0L, 1L)),
      Environments.All,
      "SPIRV-Tools validate_type.cpp ValidateTypeInt"
    ),
    Rule(
      "OpTypeFloat.Width",
      Rule.Target.Operand("OpTypeFloat", 1, "Width", OperandQuantifier.One),
      Predicate.OneOf(Vec(6L, 8L, 16L, 32L, 64L)),
      Environments.All,
      "SPIRV-Tools validate_type.cpp ValidateTypeFloat"
    ),
    Rule(
      "OpTypePointer.Type",
      Rule.Target.Operand("OpTypePointer", 2, "Type", OperandQuantifier.One),
      Predicate.IsType,
      Environments.All,
      "SPIRV-Tools validate_type.cpp ValidateTypePointer"
    ),
    Rule(
      "OpTypeArray.ElementType",
      Rule.Target.Operand("OpTypeArray", 1, "Element Type", OperandQuantifier.One),
      Predicate.IsType,
      Environments.All,
      "SPIRV-Tools validate_type.cpp ValidateTypeArray"
    ),
    Rule(
      "OpTypeFunction.ReturnType",
      Rule.Target.Operand("OpTypeFunction", 1, "Return Type", OperandQuantifier.One),
      Predicate.IsType,
      Environments.All,
      "SPIRV-Tools validate_type.cpp ValidateTypeFunction"
    ),
    Rule(
      "OpTypeImage.SampledType",
      Rule.Target.Operand("OpTypeImage", 1, "Sampled Type", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Void, TypeClass.Integer, TypeClass.Floating)),
      Environments.All,
      "SPIRV-Tools validate_image.cpp ValidateTypeImage"
    ),
    Rule(
      "OpTypeImage.Depth",
      Rule.Target.Operand("OpTypeImage", 3, "Depth", OperandQuantifier.One),
      Predicate.OneOf(Vec(0L, 1L, 2L)),
      Environments.All,
      "SPIRV-Tools validate_image.cpp ValidateTypeImage"
    ),
    Rule(
      "OpTypeImage.Arrayed",
      Rule.Target.Operand("OpTypeImage", 4, "Arrayed", OperandQuantifier.One),
      Predicate.OneOf(Vec(0L, 1L)),
      Environments.All,
      "SPIRV-Tools validate_image.cpp ValidateTypeImage"
    ),
    Rule(
      "OpTypeImage.MS",
      Rule.Target.Operand("OpTypeImage", 5, "MS", OperandQuantifier.One),
      Predicate.OneOf(Vec(0L, 1L)),
      Environments.All,
      "SPIRV-Tools validate_image.cpp ValidateTypeImage"
    ),
    Rule(
      "OpTypeImage.Sampled",
      Rule.Target.Operand("OpTypeImage", 6, "Sampled", OperandQuantifier.One),
      Predicate.OneOf(Vec(0L, 1L, 2L)),
      Environments.All,
      "SPIRV-Tools validate_image.cpp ValidateTypeImage"
    )
  )

  private def controlFlow: Vec[Rule] = Vec(
    Rule(
      "OpFunction.FunctionType",
      Rule.Target.Operand("OpFunction", 3, "Function Type", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Function)),
      Environments.All,
      "SPIRV-Tools validate_function.cpp ValidateFunction"
    ),
    Rule(
      "OpFunctionCall.Function",
      Rule.Target.Operand("OpFunctionCall", 2, "Function", OperandQuantifier.One),
      Predicate.Declares(Vec("OpFunction")),
      Environments.All,
      "SPIRV-Tools validate_function.cpp ValidateFunctionCall"
    ),
    Rule(
      "OpBranch.TargetLabel",
      Rule.Target.Operand("OpBranch", 0, "Target Label", OperandQuantifier.One),
      Predicate.Declares(Vec("OpLabel")),
      Environments.All,
      "SPIRV-Tools validate_cfg.cpp ValidateBranch"
    ),
    Rule(
      "OpBranchConditional.Condition",
      Rule.Target.Operand("OpBranchConditional", 0, "Condition", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Bool)),
      Environments.All,
      "SPIRV-Tools validate_cfg.cpp ValidateBranchConditional"
    ),
    Rule(
      "OpBranchConditional.TrueLabel",
      Rule.Target.Operand("OpBranchConditional", 1, "True Label", OperandQuantifier.One),
      Predicate.Declares(Vec("OpLabel")),
      Environments.All,
      "SPIRV-Tools validate_cfg.cpp ValidateBranchConditional"
    ),
    Rule(
      "OpBranchConditional.FalseLabel",
      Rule.Target.Operand("OpBranchConditional", 2, "False Label", OperandQuantifier.One),
      Predicate.Declares(Vec("OpLabel")),
      Environments.All,
      "SPIRV-Tools validate_cfg.cpp ValidateBranchConditional"
    ),
    Rule(
      "OpSwitch.Selector",
      Rule.Target.Operand("OpSwitch", 0, "Selector", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Integer)),
      Environments.All,
      "SPIRV-Tools validate_cfg.cpp ValidateSwitch"
    ),
    Rule(
      "OpSwitch.Default",
      Rule.Target.Operand("OpSwitch", 1, "Default", OperandQuantifier.One),
      Predicate.Declares(Vec("OpLabel")),
      Environments.All,
      "SPIRV-Tools validate_cfg.cpp ValidateSwitch"
    ),
    Rule(
      "OpSelectionMerge.MergeBlock",
      Rule.Target.Operand("OpSelectionMerge", 0, "Merge Block", OperandQuantifier.One),
      Predicate.Declares(Vec("OpLabel")),
      Environments.All,
      "SPIR-V unified spec, OpSelectionMerge"
    ),
    Rule(
      "OpLoopMerge.MergeBlock",
      Rule.Target.Operand("OpLoopMerge", 0, "Merge Block", OperandQuantifier.One),
      Predicate.Declares(Vec("OpLabel")),
      Environments.All,
      "SPIRV-Tools validate_cfg.cpp ValidateLoopMerge"
    ),
    Rule(
      "OpLoopMerge.ContinueTarget",
      Rule.Target.Operand("OpLoopMerge", 1, "Continue Target", OperandQuantifier.One),
      Predicate.Declares(Vec("OpLabel")),
      Environments.All,
      "SPIRV-Tools validate_cfg.cpp ValidateLoopMerge"
    )
  )

  private def memory: Vec[Rule] = Vec(
    Rule(
      "OpLoad.Pointer",
      Rule.Target.Operand("OpLoad", 2, "Pointer", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Pointer)),
      Environments.All,
      "SPIRV-Tools validate_memory.cpp ValidateLoad"
    ),
    Rule(
      "OpStore.Pointer",
      Rule.Target.Operand("OpStore", 0, "Pointer", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Pointer)),
      Environments.All,
      "SPIRV-Tools validate_memory.cpp ValidateStore"
    ),
    Rule(
      "OpCopyMemory.Target",
      Rule.Target.Operand("OpCopyMemory", 0, "Target", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Pointer)),
      Environments.All,
      "SPIRV-Tools validate_memory.cpp ValidateCopyMemory"
    ),
    Rule(
      "OpCopyMemory.Source",
      Rule.Target.Operand("OpCopyMemory", 1, "Source", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Pointer)),
      Environments.All,
      "SPIRV-Tools validate_memory.cpp ValidateCopyMemory"
    ),
    Rule(
      "OpVariable.IdResultType",
      Rule.Target.Operand("OpVariable", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Pointer)),
      Environments.All,
      "SPIRV-Tools validate_memory.cpp ValidateVariable"
    ),
    Rule(
      "OpAccessChain.Base",
      Rule.Target.Operand("OpAccessChain", 2, "Base", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Pointer)),
      Environments.All,
      "SPIRV-Tools validate_memory.cpp ValidateAccessChain"
    ),
    Rule(
      "OpAccessChain.Indexes",
      Rule.Target.Operand("OpAccessChain", 3, "Indexes", OperandQuantifier.Repeated),
      Predicate.ValueOf(Vec(TypeClass.Integer)),
      Environments.All,
      "SPIRV-Tools validate_memory.cpp ValidateAccessChain"
    ),
    Rule(
      "OpInBoundsAccessChain.Base",
      Rule.Target.Operand("OpInBoundsAccessChain", 2, "Base", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Pointer)),
      Environments.All,
      "SPIRV-Tools validate_memory.cpp ValidateAccessChain"
    ),
    Rule(
      "OpInBoundsAccessChain.Indexes",
      Rule.Target.Operand("OpInBoundsAccessChain", 3, "Indexes", OperandQuantifier.Repeated),
      Predicate.ValueOf(Vec(TypeClass.Integer)),
      Environments.All,
      "SPIRV-Tools validate_memory.cpp ValidateAccessChain"
    ),
    Rule(
      "OpPtrAccessChain.Base",
      Rule.Target.Operand("OpPtrAccessChain", 2, "Base", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Pointer)),
      Environments.All,
      "SPIRV-Tools validate_memory.cpp ValidatePtrAccessChain"
    ),
    Rule(
      "OpPtrAccessChain.Element",
      Rule.Target.Operand("OpPtrAccessChain", 3, "Element", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Integer)),
      Environments.All,
      "SPIRV-Tools validate_memory.cpp ValidatePtrAccessChain"
    ),
    Rule(
      "OpPtrAccessChain.Indexes",
      Rule.Target.Operand("OpPtrAccessChain", 4, "Indexes", OperandQuantifier.Repeated),
      Predicate.ValueOf(Vec(TypeClass.Integer)),
      Environments.All,
      "SPIRV-Tools validate_memory.cpp ValidatePtrAccessChain"
    )
  )

  private def atomics: Vec[Rule] = Vec(
    Rule(
      "OpAtomicLoad.Pointer",
      Rule.Target.Operand("OpAtomicLoad", 2, "Pointer", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Pointer)),
      Environments.All,
      "SPIRV-Tools validate_atomics.cpp AtomicsPass"
    ),
    Rule(
      "OpAtomicStore.Pointer",
      Rule.Target.Operand("OpAtomicStore", 0, "Pointer", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Pointer)),
      Environments.All,
      "SPIRV-Tools validate_atomics.cpp AtomicsPass"
    ),
    Rule(
      "OpAtomicExchange.Pointer",
      Rule.Target.Operand("OpAtomicExchange", 2, "Pointer", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Pointer)),
      Environments.All,
      "SPIRV-Tools validate_atomics.cpp AtomicsPass"
    ),
    Rule(
      "OpAtomicIAdd.Pointer",
      Rule.Target.Operand("OpAtomicIAdd", 2, "Pointer", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Pointer)),
      Environments.All,
      "SPIRV-Tools validate_atomics.cpp AtomicsPass"
    ),
    Rule(
      "OpAtomicCompareExchange.Pointer",
      Rule.Target.Operand("OpAtomicCompareExchange", 2, "Pointer", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Pointer)),
      Environments.All,
      "SPIRV-Tools validate_atomics.cpp AtomicsPass"
    )
  )

  private def composites: Vec[Rule] = Vec(
    Rule(
      "OpVectorExtractDynamic.Vector",
      Rule.Target.Operand("OpVectorExtractDynamic", 2, "Vector", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Vector)),
      Environments.All,
      "SPIRV-Tools validate_composites.cpp ValidateVectorExtractDynamic"
    ),
    Rule(
      "OpVectorExtractDynamic.Index",
      Rule.Target.Operand("OpVectorExtractDynamic", 3, "Index", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Integer)),
      Environments.All,
      "SPIRV-Tools validate_composites.cpp ValidateVectorExtractDynamic"
    ),
    Rule(
      "OpGroupAll.Predicate",
      Rule.Target.Operand("OpGroupAll", 3, "Predicate", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Bool)),
      Environments.All,
      "SPIRV-Tools validate_group.cpp ValidateGroupAnyAll"
    )
  )

  private def l2ArithmeticInteger_0: Vec[Rule] = Vec(
    Rule(
      "OpSNegate.IdResultType",
      Rule.Target.Operand("OpSNegate", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpSNegate: \"Result Type must be a scalar or vector of integer type.\""
    ),
    Rule(
      "OpSNegate.Operand",
      Rule.Target.Operand("OpSNegate", 2, "Operand", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpSNegate: \"Operand\u2019s type must be a scalar or vector of integer type. It must have the same number of components as Result Type. The component width must equal the component width in Result Type.\""
    ),
    Rule(
      "OpIAdd.IdResultType",
      Rule.Target.Operand("OpIAdd", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpIAdd: \"Result Type must be a scalar or vector of integer type.\""
    ),
    Rule(
      "OpIAdd.Operand1",
      Rule.Target.Operand("OpIAdd", 2, "Operand 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpIAdd: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same number of components as Result Type. They must have the same component width as Result Type.\""
    ),
    Rule(
      "OpIAdd.Operand2",
      Rule.Target.Operand("OpIAdd", 3, "Operand 2", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpIAdd: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same number of components as Result Type. They must have the same component width as Result Type.\""
    ),
    Rule(
      "OpISub.IdResultType",
      Rule.Target.Operand("OpISub", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpISub: \"Result Type must be a scalar or vector of integer type.\""
    ),
    Rule(
      "OpISub.Operand1",
      Rule.Target.Operand("OpISub", 2, "Operand 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpISub: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same number of components as Result Type. They must have the same component width as Result Type.\""
    ),
    Rule(
      "OpISub.Operand2",
      Rule.Target.Operand("OpISub", 3, "Operand 2", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpISub: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same number of components as Result Type. They must have the same component width as Result Type.\""
    ),
    Rule(
      "OpIMul.IdResultType",
      Rule.Target.Operand("OpIMul", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpIMul: \"Result Type must be a scalar or vector of integer type.\""
    ),
    Rule(
      "OpIMul.Operand1",
      Rule.Target.Operand("OpIMul", 2, "Operand 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpIMul: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same number of components as Result Type. They must have the same component width as Result Type.\""
    ),
    Rule(
      "OpIMul.Operand2",
      Rule.Target.Operand("OpIMul", 3, "Operand 2", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpIMul: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same number of components as Result Type. They must have the same component width as Result Type.\""
    ),
    Rule(
      "OpSDiv.IdResultType",
      Rule.Target.Operand("OpSDiv", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpSDiv: \"Result Type must be a scalar or vector of integer type.\""
    ),
    Rule(
      "OpSDiv.Operand1",
      Rule.Target.Operand("OpSDiv", 2, "Operand 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpSDiv: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same number of components as Result Type. They must have the same component width as Result Type.\""
    ),
    Rule(
      "OpSDiv.Operand2",
      Rule.Target.Operand("OpSDiv", 3, "Operand 2", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpSDiv: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same number of components as Result Type. They must have the same component width as Result Type.\""
    ),
    Rule(
      "OpSRem.IdResultType",
      Rule.Target.Operand("OpSRem", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpSRem: \"Result Type must be a scalar or vector of integer type.\""
    ),
    Rule(
      "OpSRem.Operand1",
      Rule.Target.Operand("OpSRem", 2, "Operand 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpSRem: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same number of components as Result Type. They must have the same component width as Result Type.\""
    )
  )

  private def l2ArithmeticInteger_1: Vec[Rule] = Vec(
    Rule(
      "OpSRem.Operand2",
      Rule.Target.Operand("OpSRem", 3, "Operand 2", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpSRem: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same number of components as Result Type. They must have the same component width as Result Type.\""
    ),
    Rule(
      "OpSMod.IdResultType",
      Rule.Target.Operand("OpSMod", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpSMod: \"Result Type must be a scalar or vector of integer type.\""
    ),
    Rule(
      "OpSMod.Operand1",
      Rule.Target.Operand("OpSMod", 2, "Operand 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpSMod: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same number of components as Result Type. They must have the same component width as Result Type.\""
    ),
    Rule(
      "OpSMod.Operand2",
      Rule.Target.Operand("OpSMod", 3, "Operand 2", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpSMod: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same number of components as Result Type. They must have the same component width as Result Type.\""
    ),
    Rule(
      "OpUDiv.IdResultType",
      Rule.Target.Operand("OpUDiv", 0, "IdResultType", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.TypeOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.IntegerSignedness(Vec(0L))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpUDiv: \"Result Type must be a scalar or vector of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpUDiv.Operand1",
      Rule.Target.Operand("OpUDiv", 2, "Operand 1", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpUDiv: \"The types of Operand 1 and Operand 2 both must be the same as Result Type.\""
    ),
    Rule(
      "OpUDiv.Operand2",
      Rule.Target.Operand("OpUDiv", 3, "Operand 2", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpUDiv: \"The types of Operand 1 and Operand 2 both must be the same as Result Type.\""
    ),
    Rule(
      "OpUMod.IdResultType",
      Rule.Target.Operand("OpUMod", 0, "IdResultType", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.TypeOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.IntegerSignedness(Vec(0L))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpUMod: \"Result Type must be a scalar or vector of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpUMod.Operand1",
      Rule.Target.Operand("OpUMod", 2, "Operand 1", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpUMod: \"The types of Operand 1 and Operand 2 both must be the same as Result Type.\""
    ),
    Rule(
      "OpUMod.Operand2",
      Rule.Target.Operand("OpUMod", 3, "Operand 2", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpUMod: \"The types of Operand 1 and Operand 2 both must be the same as Result Type.\""
    )
  )

  private def l2ArithmeticFloating_0: Vec[Rule] = Vec(
    Rule(
      "OpFNegate.IdResultType",
      Rule.Target.Operand("OpFNegate", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpFNegate: \"Result Type must be a scalar or vector of floating-point type.\""
    ),
    Rule(
      "OpFNegate.Operand",
      Rule.Target.Operand("OpFNegate", 2, "Operand", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpFNegate: \"The type of Operand must be the same as Result Type.\""
    ),
    Rule(
      "OpFAdd.IdResultType",
      Rule.Target.Operand("OpFAdd", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpFAdd: \"Result Type must be a scalar or vector of floating-point type.\""
    ),
    Rule(
      "OpFAdd.Operand1",
      Rule.Target.Operand("OpFAdd", 2, "Operand 1", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpFAdd: \"The types of Operand 1 and Operand 2 both must be the same as Result Type.\""
    ),
    Rule(
      "OpFAdd.Operand2",
      Rule.Target.Operand("OpFAdd", 3, "Operand 2", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpFAdd: \"The types of Operand 1 and Operand 2 both must be the same as Result Type.\""
    ),
    Rule(
      "OpFSub.IdResultType",
      Rule.Target.Operand("OpFSub", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpFSub: \"Result Type must be a scalar or vector of floating-point type.\""
    ),
    Rule(
      "OpFSub.Operand1",
      Rule.Target.Operand("OpFSub", 2, "Operand 1", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpFSub: \"The types of Operand 1 and Operand 2 both must be the same as Result Type.\""
    ),
    Rule(
      "OpFSub.Operand2",
      Rule.Target.Operand("OpFSub", 3, "Operand 2", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpFSub: \"The types of Operand 1 and Operand 2 both must be the same as Result Type.\""
    ),
    Rule(
      "OpFMul.IdResultType",
      Rule.Target.Operand("OpFMul", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpFMul: \"Result Type must be a scalar or vector of floating-point type.\""
    ),
    Rule(
      "OpFMul.Operand1",
      Rule.Target.Operand("OpFMul", 2, "Operand 1", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpFMul: \"The types of Operand 1 and Operand 2 both must be the same as Result Type.\""
    ),
    Rule(
      "OpFMul.Operand2",
      Rule.Target.Operand("OpFMul", 3, "Operand 2", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpFMul: \"The types of Operand 1 and Operand 2 both must be the same as Result Type.\""
    ),
    Rule(
      "OpFDiv.IdResultType",
      Rule.Target.Operand("OpFDiv", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpFDiv: \"Result Type must be a scalar or vector of floating-point type.\""
    ),
    Rule(
      "OpFDiv.Operand1",
      Rule.Target.Operand("OpFDiv", 2, "Operand 1", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpFDiv: \"The types of Operand 1 and Operand 2 both must be the same as Result Type.\""
    ),
    Rule(
      "OpFDiv.Operand2",
      Rule.Target.Operand("OpFDiv", 3, "Operand 2", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpFDiv: \"The types of Operand 1 and Operand 2 both must be the same as Result Type.\""
    ),
    Rule(
      "OpFRem.IdResultType",
      Rule.Target.Operand("OpFRem", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpFRem: \"Result Type must be a scalar or vector of floating-point type.\""
    ),
    Rule(
      "OpFRem.Operand1",
      Rule.Target.Operand("OpFRem", 2, "Operand 1", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpFRem: \"The types of Operand 1 and Operand 2 both must be the same as Result Type.\""
    )
  )

  private def l2ArithmeticFloating_1: Vec[Rule] = Vec(
    Rule(
      "OpFRem.Operand2",
      Rule.Target.Operand("OpFRem", 3, "Operand 2", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpFRem: \"The types of Operand 1 and Operand 2 both must be the same as Result Type.\""
    ),
    Rule(
      "OpFMod.IdResultType",
      Rule.Target.Operand("OpFMod", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpFMod: \"Result Type must be a scalar or vector of floating-point type.\""
    ),
    Rule(
      "OpFMod.Operand1",
      Rule.Target.Operand("OpFMod", 2, "Operand 1", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpFMod: \"The types of Operand 1 and Operand 2 both must be the same as Result Type.\""
    ),
    Rule(
      "OpFMod.Operand2",
      Rule.Target.Operand("OpFMod", 3, "Operand 2", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpFMod: \"The types of Operand 1 and Operand 2 both must be the same as Result Type.\""
    )
  )

  private def l2ConversionNumeric: Vec[Rule] = Vec(
    Rule(
      "OpConvertFToU.IdResultType",
      Rule.Target.Operand("OpConvertFToU", 0, "IdResultType", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.TypeOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.IntegerSignedness(Vec(0L))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.11 Conversion Instructions, OpConvertFToU: \"Result Type must be a scalar or vector of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpConvertFToU.FloatValue",
      Rule.Target.Operand("OpConvertFToU", 2, "Float Value", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.11 Conversion Instructions, OpConvertFToU: \"Float Value must be a scalar or vector of floating-point type. It must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpConvertFToS.IdResultType",
      Rule.Target.Operand("OpConvertFToS", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.11 Conversion Instructions, OpConvertFToS: \"Result Type must be a scalar or vector of integer type.\""
    ),
    Rule(
      "OpConvertFToS.FloatValue",
      Rule.Target.Operand("OpConvertFToS", 2, "Float Value", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.11 Conversion Instructions, OpConvertFToS: \"Float Value must be a scalar or vector of floating-point type. It must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpConvertSToF.IdResultType",
      Rule.Target.Operand("OpConvertSToF", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.11 Conversion Instructions, OpConvertSToF: \"Result Type must be a scalar or vector of floating-point type.\""
    ),
    Rule(
      "OpConvertSToF.SignedValue",
      Rule.Target.Operand("OpConvertSToF", 2, "Signed Value", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.11 Conversion Instructions, OpConvertSToF: \"Signed Value must be a scalar or vector of integer type. It must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpConvertUToF.IdResultType",
      Rule.Target.Operand("OpConvertUToF", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.11 Conversion Instructions, OpConvertUToF: \"Result Type must be a scalar or vector of floating-point type.\""
    ),
    Rule(
      "OpConvertUToF.UnsignedValue",
      Rule.Target.Operand("OpConvertUToF", 2, "Unsigned Value", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.11 Conversion Instructions, OpConvertUToF: \"Unsigned Value must be a scalar or vector of integer type. It must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpSatConvertSToU.IdResultType",
      Rule.Target.Operand("OpSatConvertSToU", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.11 Conversion Instructions, OpSatConvertSToU: \"Result Type must be a scalar or vector of integer type.\""
    ),
    Rule(
      "OpSatConvertSToU.SignedValue",
      Rule.Target.Operand("OpSatConvertSToU", 2, "Signed Value", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.11 Conversion Instructions, OpSatConvertSToU: \"Signed Value must be a scalar or vector of integer type. It must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpSatConvertUToS.IdResultType",
      Rule.Target.Operand("OpSatConvertUToS", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.11 Conversion Instructions, OpSatConvertUToS: \"Result Type must be a scalar or vector of integer type.\""
    ),
    Rule(
      "OpSatConvertUToS.UnsignedValue",
      Rule.Target.Operand("OpSatConvertUToS", 2, "Unsigned Value", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.11 Conversion Instructions, OpSatConvertUToS: \"Unsigned Value must be a scalar or vector of integer type. It must have the same number of components as Result Type.\""
    )
  )

  private def l2ConversionWidth: Vec[Rule] = Vec(
    Rule(
      "OpUConvert.IdResultType",
      Rule.Target.Operand("OpUConvert", 0, "IdResultType", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.TypeOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.IntegerSignedness(Vec(0L))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.11 Conversion Instructions, OpUConvert: \"Result Type must be a scalar or vector of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpUConvert.UnsignedValue",
      Rule.Target.Operand("OpUConvert", 2, "Unsigned Value", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.All(Vec(
          Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
          Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
        )),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentWidth, false)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.11 Conversion Instructions, OpUConvert: \"Unsigned Value must be a scalar or vector of integer type. It must have the same number of components as Result Type. The component width must not equal the component width in Result Type.\""
    ),
    Rule(
      "OpSConvert.IdResultType",
      Rule.Target.Operand("OpSConvert", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.11 Conversion Instructions, OpSConvert: \"Result Type must be a scalar or vector of integer type.\""
    ),
    Rule(
      "OpSConvert.SignedValue",
      Rule.Target.Operand("OpSConvert", 2, "Signed Value", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.All(Vec(
          Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
          Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
        )),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentWidth, false)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.11 Conversion Instructions, OpSConvert: \"Signed Value must be a scalar or vector of integer type. It must have the same number of components as Result Type. The component width must not equal the component width in Result Type.\""
    ),
    Rule(
      "OpFConvert.IdResultType",
      Rule.Target.Operand("OpFConvert", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.11 Conversion Instructions, OpFConvert: \"Result Type must be a scalar or vector of floating-point type.\""
    ),
    Rule(
      "OpFConvert.FloatValue",
      Rule.Target.Operand("OpFConvert", 2, "Float Value", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, false)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.11 Conversion Instructions, OpFConvert: \"Float Value must be a scalar or vector of floating-point type. It must have the same number of components as Result Type. The component type must not equal the component type in Result Type.\""
    ),
    Rule(
      "OpQuantizeToF16.IdResultType",
      Rule.Target.Operand("OpQuantizeToF16", 0, "IdResultType", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.TypeOf(Vec(TypeClass.FloatingWithoutEncoding, TypeClass.VectorOf(TypeClass.FloatingWithoutEncoding))),
        Predicate.ComponentWidth(Vec(32L))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.11 Conversion Instructions, OpQuantizeToF16: \"Result Type must be a scalar or vector of floating-point type. The component width must be 32 bits and must not have a Floating Point Encoding operand.\""
    ),
    Rule(
      "OpQuantizeToF16.Value",
      Rule.Target.Operand("OpQuantizeToF16", 2, "Value", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.11 Conversion Instructions, OpQuantizeToF16: \"The type of Value must be the same as Result Type.\""
    )
  )

  private def l2ArithmeticLinearAlgebra_0: Vec[Rule] = Vec(
    Rule(
      "OpVectorTimesScalar.IdResultType",
      Rule.Target.Operand("OpVectorTimesScalar", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.VectorOf(TypeClass.Floating))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpVectorTimesScalar: \"Result Type must be a vector of floating-point type.\""
    ),
    Rule(
      "OpVectorTimesScalar.Vector",
      Rule.Target.Operand("OpVectorTimesScalar", 2, "Vector", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpVectorTimesScalar: \"The type of Vector must be the same as Result Type.\""
    ),
    Rule(
      "OpVectorTimesScalar.Scalar",
      Rule.Target.Operand("OpVectorTimesScalar", 3, "Scalar", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(3), TypeRef.ResultComponent, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpVectorTimesScalar: \"Scalar must have the same type as the Component Type in Result Type.\""
    ),
    Rule(
      "OpMatrixTimesScalar.IdResultType",
      Rule.Target.Operand("OpMatrixTimesScalar", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.MatrixOf(TypeClass.VectorOf(TypeClass.Floating)))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpMatrixTimesScalar: \"Result Type must be an OpTypeMatrix whose Column Type is a vector of floating-point type.\""
    ),
    Rule(
      "OpMatrixTimesScalar.Matrix",
      Rule.Target.Operand("OpMatrixTimesScalar", 2, "Matrix", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpMatrixTimesScalar: \"The type of Matrix must be the same as Result Type.\""
    ),
    Rule(
      "OpMatrixTimesScalar.Scalar",
      Rule.Target.Operand("OpMatrixTimesScalar", 3, "Scalar", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(3), TypeRef.ResultScalar, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpMatrixTimesScalar: \"Scalar must have the same type as the Component Type in Result Type.\""
    ),
    Rule(
      "OpVectorTimesMatrix.IdResultType",
      Rule.Target.Operand("OpVectorTimesMatrix", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.VectorOf(TypeClass.Floating))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpVectorTimesMatrix: \"Result Type must be a vector of floating-point type.\""
    ),
    Rule(
      "OpVectorTimesMatrix.Vector",
      Rule.Target.Operand("OpVectorTimesMatrix", 2, "Vector", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.OperandComponent(2), TypeRef.ResultComponent, TypeAspect.Type, true),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.OperandComponent(3), TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpVectorTimesMatrix: \"Vector must be a vector with the same Component Type as the Component Type in Result Type. Its number of components must equal the number of components in each column in Matrix.\""
    ),
    Rule(
      "OpVectorTimesMatrix.Matrix",
      Rule.Target.Operand("OpVectorTimesMatrix", 3, "Matrix", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.MatrixOf(TypeClass.VectorOf(TypeClass.Floating)))),
        Predicate.Relates(TypeRef.OperandScalar(3), TypeRef.ResultComponent, TypeAspect.Type, true),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpVectorTimesMatrix: \"Matrix must be a matrix with the same Component Type as the Component Type in Result Type. Its number of columns must equal the number of components in Result Type.\""
    ),
    Rule(
      "OpMatrixTimesVector.IdResultType",
      Rule.Target.Operand("OpMatrixTimesVector", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.VectorOf(TypeClass.Floating))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpMatrixTimesVector: \"Result Type must be a vector of floating-point type.\""
    ),
    Rule(
      "OpMatrixTimesVector.Matrix",
      Rule.Target.Operand("OpMatrixTimesVector", 2, "Matrix", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.MatrixOf(TypeClass.VectorOf(TypeClass.Floating)))),
        Predicate.Relates(TypeRef.OperandComponent(2), TypeRef.Result, TypeAspect.Type, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpMatrixTimesVector: \"Matrix must be an OpTypeMatrix whose Column Type is Result Type.\""
    ),
    Rule(
      "OpMatrixTimesVector.Vector",
      Rule.Target.Operand("OpMatrixTimesVector", 3, "Vector", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.OperandComponent(3), TypeRef.ResultComponent, TypeAspect.Type, true),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpMatrixTimesVector: \"Vector must be a vector with the same Component Type as the Component Type in Result Type. Its number of components must equal the number of columns in Matrix.\""
    ),
    Rule(
      "OpMatrixTimesMatrix.IdResultType",
      Rule.Target.Operand("OpMatrixTimesMatrix", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.MatrixOf(TypeClass.VectorOf(TypeClass.Floating)))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpMatrixTimesMatrix: \"Result Type must be an OpTypeMatrix whose Column Type is a vector of floating-point type.\""
    ),
    Rule(
      "OpMatrixTimesMatrix.LeftMatrix",
      Rule.Target.Operand("OpMatrixTimesMatrix", 2, "LeftMatrix", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.MatrixOf(TypeClass.VectorOf(TypeClass.Floating)))),
        Predicate.Relates(TypeRef.OperandComponent(2), TypeRef.ResultComponent, TypeAspect.Type, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpMatrixTimesMatrix: \"LeftMatrix must be a matrix whose Column Type is the same as the Column Type in Result Type.\""
    ),
    Rule(
      "OpMatrixTimesMatrix.RightMatrix",
      Rule.Target.Operand("OpMatrixTimesMatrix", 3, "RightMatrix", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.MatrixOf(TypeClass.VectorOf(TypeClass.Floating)))),
        Predicate.Relates(TypeRef.OperandScalar(3), TypeRef.ResultScalar, TypeAspect.Type, true),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.OperandComponent(3), TypeRef.Operand(2), TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpMatrixTimesMatrix: \"RightMatrix must be a matrix with the same Component Type as the Component Type in Result Type. Its number of columns must equal the number of columns in Result Type. Its columns must have the same number of components as the number of columns in LeftMatrix.\""
    ),
    Rule(
      "OpOuterProduct.IdResultType",
      Rule.Target.Operand("OpOuterProduct", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.MatrixOf(TypeClass.VectorOf(TypeClass.Floating)))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpOuterProduct: \"Result Type must be an OpTypeMatrix whose Column Type is a vector of floating-point type.\""
    )
  )

  private def l2ArithmeticLinearAlgebra_1: Vec[Rule] = Vec(
    Rule(
      "OpOuterProduct.Vector1",
      Rule.Target.Operand("OpOuterProduct", 2, "Vector 1", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.ResultComponent, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpOuterProduct: \"Vector 1 must have the same type as the Column Type in Result Type.\""
    ),
    Rule(
      "OpOuterProduct.Vector2",
      Rule.Target.Operand("OpOuterProduct", 3, "Vector 2", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.OperandComponent(3), TypeRef.ResultScalar, TypeAspect.Type, true),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpOuterProduct: \"Vector 2 must be a vector with the same Component Type as the Component Type in Result Type. Its number of components must equal the number of columns in Result Type.\""
    ),
    Rule(
      "OpDot.IdResultType",
      Rule.Target.Operand("OpDot", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Floating)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpDot: \"Result Type must be a floating-point type scalar.\""
    ),
    Rule(
      "OpDot.Vector1",
      Rule.Target.Operand("OpDot", 2, "Vector 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Operand(3), TypeAspect.Type, true),
        Predicate.Relates(TypeRef.OperandComponent(2), TypeRef.Result, TypeAspect.Type, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpDot: \"Vector 1 and Vector 2 must be vectors of the same type, and their component type must be Result Type.\""
    ),
    Rule(
      "OpDot.Vector2",
      Rule.Target.Operand("OpDot", 3, "Vector 2", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.VectorOf(TypeClass.Floating))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpDot: \"Vector 1 and Vector 2 must be vectors of the same type, and their component type must be Result Type.\""
    )
  )

  private def l2ArithmeticExtended: Vec[Rule] = Vec(
    Rule(
      "OpIAddCarry.IdResultType",
      Rule.Target.Operand("OpIAddCarry", 0, "IdResultType", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.TypeOf(Vec(TypeClass.StructOf(
          2L,
          TypeClass.OneOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer)))
        ))),
        Predicate.IntegerSignedness(Vec(0L)),
        Predicate.Relates(TypeRef.ResultStructMember(0), TypeRef.ResultStructMember(1), TypeAspect.Type, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpIAddCarry: \"Result Type must be from OpTypeStruct. The struct must have two members, and the two members must be the same type. The member type must be a scalar or vector of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpIAddCarry.Operand1",
      Rule.Target.Operand("OpIAddCarry", 2, "Operand 1", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.ResultStructMember(0), TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpIAddCarry: \"Operand 1 and Operand 2 must have the same type as the members of Result Type.\""
    ),
    Rule(
      "OpIAddCarry.Operand2",
      Rule.Target.Operand("OpIAddCarry", 3, "Operand 2", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(3), TypeRef.ResultStructMember(0), TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpIAddCarry: \"Operand 1 and Operand 2 must have the same type as the members of Result Type.\""
    ),
    Rule(
      "OpISubBorrow.IdResultType",
      Rule.Target.Operand("OpISubBorrow", 0, "IdResultType", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.TypeOf(Vec(TypeClass.StructOf(
          2L,
          TypeClass.OneOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer)))
        ))),
        Predicate.IntegerSignedness(Vec(0L)),
        Predicate.Relates(TypeRef.ResultStructMember(0), TypeRef.ResultStructMember(1), TypeAspect.Type, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpISubBorrow: \"Result Type must be from OpTypeStruct. The struct must have two members, and the two members must be the same type. The member type must be a scalar or vector of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpISubBorrow.Operand1",
      Rule.Target.Operand("OpISubBorrow", 2, "Operand 1", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.ResultStructMember(0), TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpISubBorrow: \"Operand 1 and Operand 2 must have the same type as the members of Result Type.\""
    ),
    Rule(
      "OpISubBorrow.Operand2",
      Rule.Target.Operand("OpISubBorrow", 3, "Operand 2", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(3), TypeRef.ResultStructMember(0), TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpISubBorrow: \"Operand 1 and Operand 2 must have the same type as the members of Result Type.\""
    ),
    Rule(
      "OpUMulExtended.IdResultType",
      Rule.Target.Operand("OpUMulExtended", 0, "IdResultType", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.TypeOf(Vec(TypeClass.StructOf(
          2L,
          TypeClass.OneOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer)))
        ))),
        Predicate.IntegerSignedness(Vec(0L)),
        Predicate.Relates(TypeRef.ResultStructMember(0), TypeRef.ResultStructMember(1), TypeAspect.Type, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpUMulExtended: \"Result Type must be from OpTypeStruct. The struct must have two members, and the two members must be the same type. The member type must be a scalar or vector of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpUMulExtended.Operand1",
      Rule.Target.Operand("OpUMulExtended", 2, "Operand 1", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.ResultStructMember(0), TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpUMulExtended: \"Operand 1 and Operand 2 must have the same type as the members of Result Type.\""
    ),
    Rule(
      "OpUMulExtended.Operand2",
      Rule.Target.Operand("OpUMulExtended", 3, "Operand 2", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(3), TypeRef.ResultStructMember(0), TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpUMulExtended: \"Operand 1 and Operand 2 must have the same type as the members of Result Type.\""
    ),
    Rule(
      "OpSMulExtended.IdResultType",
      Rule.Target.Operand("OpSMulExtended", 0, "IdResultType", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.TypeOf(Vec(TypeClass.StructOf(
          2L,
          TypeClass.OneOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer)))
        ))),
        Predicate.Relates(TypeRef.ResultStructMember(0), TypeRef.ResultStructMember(1), TypeAspect.Type, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpSMulExtended: \"Result Type must be from OpTypeStruct. The struct must have two members, and the two members must be the same type. The member type must be a scalar or vector of integer type.\""
    ),
    Rule(
      "OpSMulExtended.Operand1",
      Rule.Target.Operand("OpSMulExtended", 2, "Operand 1", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.ResultStructMember(0), TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpSMulExtended: \"Operand 1 and Operand 2 must have the same type as the members of Result Type.\""
    ),
    Rule(
      "OpSMulExtended.Operand2",
      Rule.Target.Operand("OpSMulExtended", 3, "Operand 2", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(3), TypeRef.ResultStructMember(0), TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpSMulExtended: \"Operand 1 and Operand 2 must have the same type as the members of Result Type.\""
    )
  )

  private def l2ArithmeticDotProduct_0: Vec[Rule] = Vec(
    Rule(
      "OpSDot.IdResultType",
      Rule.Target.Operand("OpSDot", 0, "IdResultType", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.TypeOf(Vec(TypeClass.Integer)),
        Predicate.AnyOf(Vec(
          Predicate.All(Vec(
            Predicate.Present(4),
            Predicate.AtLeastValue(TypeRef.Result, TypeAspect.ComponentWidth, 8L)
          )),
          Predicate.All(Vec(
            Predicate.Not(Predicate.Present(4)),
            Predicate.AtLeast(TypeRef.Result, TypeRef.Operand(2), TypeAspect.ComponentWidth),
            Predicate.AtLeast(TypeRef.Result, TypeRef.Operand(3), TypeAspect.ComponentWidth)
          ))
        ))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpSDot: \"Result Type must be an scalar integer type whose Width must be greater than or equal to that of the components of Vector 1 and Vector 2.\""
    ),
    Rule(
      "OpSDot.Vector1",
      Rule.Target.Operand("OpSDot", 2, "Vector 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Operand(3), TypeAspect.Type, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpSDot: \"Vector 1 and Vector 2 must have the same type.\""
    ),
    Rule(
      "OpSDot.Vector2",
      Rule.Target.Operand("OpSDot", 3, "Vector 2", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpSDot: \"Vector 1 and Vector 2 must have the same type.\""
    ),
    Rule(
      "OpUDot.IdResultType",
      Rule.Target.Operand("OpUDot", 0, "IdResultType", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.All(Vec(
          Predicate.TypeOf(Vec(TypeClass.Integer)),
          Predicate.AnyOf(Vec(
            Predicate.All(Vec(
              Predicate.Present(4),
              Predicate.AtLeastValue(TypeRef.Result, TypeAspect.ComponentWidth, 8L)
            )),
            Predicate.All(Vec(
              Predicate.Not(Predicate.Present(4)),
              Predicate.AtLeast(TypeRef.Result, TypeRef.Operand(2), TypeAspect.ComponentWidth),
              Predicate.AtLeast(TypeRef.Result, TypeRef.Operand(3), TypeAspect.ComponentWidth)
            ))
          ))
        )),
        Predicate.IntegerSignedness(Vec(0L))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpUDot: \"Result Type must be an scalar integer type with Signedness of 0 whose Width must be greater than or equal to that of the components of Vector 1 and Vector 2.\""
    ),
    Rule(
      "OpUDot.Vector1",
      Rule.Target.Operand("OpUDot", 2, "Vector 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Operand(3), TypeAspect.Type, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpUDot: \"Vector 1 and Vector 2 must have the same type.\""
    ),
    Rule(
      "OpUDot.Vector2",
      Rule.Target.Operand("OpUDot", 3, "Vector 2", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpUDot: \"Vector 1 and Vector 2 must have the same type.\""
    ),
    Rule(
      "OpSDotAccSat.IdResultType",
      Rule.Target.Operand("OpSDotAccSat", 0, "IdResultType", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.TypeOf(Vec(TypeClass.Integer)),
        Predicate.AnyOf(Vec(
          Predicate.All(Vec(
            Predicate.Present(5),
            Predicate.AtLeastValue(TypeRef.Result, TypeAspect.ComponentWidth, 8L)
          )),
          Predicate.All(Vec(
            Predicate.Not(Predicate.Present(5)),
            Predicate.AtLeast(TypeRef.Result, TypeRef.Operand(2), TypeAspect.ComponentWidth),
            Predicate.AtLeast(TypeRef.Result, TypeRef.Operand(3), TypeAspect.ComponentWidth)
          ))
        ))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpSDotAccSat: \"Result Type must be an scalar integer type whose Width must be greater than or equal to that of the components of Vector 1 and Vector 2.\""
    ),
    Rule(
      "OpSDotAccSat.Vector1",
      Rule.Target.Operand("OpSDotAccSat", 2, "Vector 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Operand(3), TypeAspect.Type, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpSDotAccSat: \"Vector 1 and Vector 2 must have the same type.\""
    ),
    Rule(
      "OpSDotAccSat.Vector2",
      Rule.Target.Operand("OpSDotAccSat", 3, "Vector 2", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpSDotAccSat: \"Vector 1 and Vector 2 must have the same type.\""
    ),
    Rule(
      "OpSDotAccSat.Accumulator",
      Rule.Target.Operand("OpSDotAccSat", 4, "Accumulator", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(4), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpSDotAccSat: \"The type of Accumulator must be the same as Result Type.\""
    ),
    Rule(
      "OpUDotAccSat.IdResultType",
      Rule.Target.Operand("OpUDotAccSat", 0, "IdResultType", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.All(Vec(
          Predicate.TypeOf(Vec(TypeClass.Integer)),
          Predicate.AnyOf(Vec(
            Predicate.All(Vec(
              Predicate.Present(5),
              Predicate.AtLeastValue(TypeRef.Result, TypeAspect.ComponentWidth, 8L)
            )),
            Predicate.All(Vec(
              Predicate.Not(Predicate.Present(5)),
              Predicate.AtLeast(TypeRef.Result, TypeRef.Operand(2), TypeAspect.ComponentWidth),
              Predicate.AtLeast(TypeRef.Result, TypeRef.Operand(3), TypeAspect.ComponentWidth)
            ))
          ))
        )),
        Predicate.IntegerSignedness(Vec(0L))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpUDotAccSat: \"Result Type must be an scalar integer type with Signedness of 0 whose Width must be greater than or equal to that of the components of Vector 1 and Vector 2.\""
    ),
    Rule(
      "OpUDotAccSat.Vector1",
      Rule.Target.Operand("OpUDotAccSat", 2, "Vector 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Operand(3), TypeAspect.Type, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpUDotAccSat: \"Vector 1 and Vector 2 must have the same type.\""
    ),
    Rule(
      "OpUDotAccSat.Vector2",
      Rule.Target.Operand("OpUDotAccSat", 3, "Vector 2", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpUDotAccSat: \"Vector 1 and Vector 2 must have the same type.\""
    ),
    Rule(
      "OpUDotAccSat.Accumulator",
      Rule.Target.Operand("OpUDotAccSat", 4, "Accumulator", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(4), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpUDotAccSat: \"The type of Accumulator must be the same as Result Type.\""
    ),
    Rule(
      "OpSUDot.IdResultType",
      Rule.Target.Operand("OpSUDot", 0, "IdResultType", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.TypeOf(Vec(TypeClass.Integer)),
        Predicate.AnyOf(Vec(
          Predicate.All(Vec(
            Predicate.Present(4),
            Predicate.AtLeastValue(TypeRef.Result, TypeAspect.ComponentWidth, 8L)
          )),
          Predicate.All(Vec(
            Predicate.Not(Predicate.Present(4)),
            Predicate.AtLeast(TypeRef.Result, TypeRef.Operand(2), TypeAspect.ComponentWidth),
            Predicate.AtLeast(TypeRef.Result, TypeRef.Operand(3), TypeAspect.ComponentWidth)
          ))
        ))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpSUDot: \"Result Type must be an scalar integer type whose Width must be greater than or equal to that of the components of Vector 1 and Vector 2.\""
    ),
    Rule(
      "OpSUDot.Vector1",
      Rule.Target.Operand("OpSUDot", 2, "Vector 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Operand(3), TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Operand(3), TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpSUDot: \"Vector 1 and Vector 2 must be either 32-bit integers (enabled by the DotProductInput4x8BitPacked capability) or vectors of integer type with the same number of components and same component Width (enabled by the DotProductInput4x8Bit or DotProductInputAll capability).\""
    )
  )

  private def l2ArithmeticDotProduct_1: Vec[Rule] = Vec(
    Rule(
      "OpSUDot.Vector2",
      Rule.Target.Operand("OpSUDot", 3, "Vector 2", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpSUDot: \"Vector 1 and Vector 2 must be either 32-bit integers (enabled by the DotProductInput4x8BitPacked capability) or vectors of integer type with the same number of components and same component Width (enabled by the DotProductInput4x8Bit or DotProductInputAll capability).\""
    ),
    Rule(
      "OpSUDotAccSat.IdResultType",
      Rule.Target.Operand("OpSUDotAccSat", 0, "IdResultType", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.TypeOf(Vec(TypeClass.Integer)),
        Predicate.AnyOf(Vec(
          Predicate.All(Vec(
            Predicate.Present(5),
            Predicate.AtLeastValue(TypeRef.Result, TypeAspect.ComponentWidth, 8L)
          )),
          Predicate.All(Vec(
            Predicate.Not(Predicate.Present(5)),
            Predicate.AtLeast(TypeRef.Result, TypeRef.Operand(2), TypeAspect.ComponentWidth),
            Predicate.AtLeast(TypeRef.Result, TypeRef.Operand(3), TypeAspect.ComponentWidth)
          ))
        ))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpSUDotAccSat: \"Result Type must be an scalar integer type whose Width must be greater than or equal to that of the components of Vector 1 and Vector 2.\""
    ),
    Rule(
      "OpSUDotAccSat.Vector1",
      Rule.Target.Operand("OpSUDotAccSat", 2, "Vector 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Operand(3), TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Operand(3), TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpSUDotAccSat: \"Vector 1 and Vector 2 must be either 32-bit integers (enabled by the DotProductInput4x8BitPacked capability) or vectors of integer type with the same number of components and same component Width (enabled by the DotProductInput4x8Bit or DotProductInputAll capability).\""
    ),
    Rule(
      "OpSUDotAccSat.Vector2",
      Rule.Target.Operand("OpSUDotAccSat", 3, "Vector 2", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpSUDotAccSat: \"Vector 1 and Vector 2 must be either 32-bit integers (enabled by the DotProductInput4x8BitPacked capability) or vectors of integer type with the same number of components and same component Width (enabled by the DotProductInput4x8Bit or DotProductInputAll capability).\""
    ),
    Rule(
      "OpSUDotAccSat.Accumulator",
      Rule.Target.Operand("OpSUDotAccSat", 4, "Accumulator", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(4), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.13 Arithmetic Instructions, OpSUDotAccSat: \"The type of Accumulator must be the same as Result Type.\""
    )
  )

  private def l2ConversionPointer: Vec[Rule] = Vec(
    Rule(
      "OpConvertPtrToU.IdResultType",
      Rule.Target.Operand("OpConvertPtrToU", 0, "IdResultType", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.AnyOf(Vec(
          Predicate.TypeOf(Vec(TypeClass.Integer)),
          Predicate.All(Vec(
            Predicate.HasCapability(Capability.MaskedGatherScatterINTEL.toLong),
            Predicate.TypeOf(Vec(TypeClass.VectorOf(TypeClass.Integer)))
          ))
        )),
        Predicate.IntegerSignedness(Vec(0L))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.11 Conversion Instructions, OpConvertPtrToU: \"Result Type must be a scalar of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpConvertPtrToU.Pointer",
      Rule.Target.Operand("OpConvertPtrToU", 2, "Pointer", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.ValueOf(Vec(TypeClass.Pointer)),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.MaskedGatherScatterINTEL.toLong),
          Predicate.ValueOf(Vec(TypeClass.VectorOf(TypeClass.Pointer)))
        ))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.11 Conversion Instructions, OpConvertPtrToU: \"Pointer must be a physical pointer type.\""
    ),
    Rule(
      "OpConvertUToPtr.IdResultType",
      Rule.Target.Operand("OpConvertUToPtr", 0, "IdResultType", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.TypeOf(Vec(TypeClass.Pointer)),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.MaskedGatherScatterINTEL.toLong),
          Predicate.TypeOf(Vec(TypeClass.VectorOf(TypeClass.Pointer)))
        ))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.11 Conversion Instructions, OpConvertUToPtr: \"Result Type must be a physical pointer type.\""
    ),
    Rule(
      "OpConvertUToPtr.IntegerValue",
      Rule.Target.Operand("OpConvertUToPtr", 2, "Integer Value", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.AnyOf(Vec(
          Predicate.ValueOf(Vec(TypeClass.Integer)),
          Predicate.All(Vec(
            Predicate.HasCapability(Capability.MaskedGatherScatterINTEL.toLong),
            Predicate.ValueOf(Vec(TypeClass.VectorOf(TypeClass.Integer)))
          ))
        )),
        Predicate.IntegerSignedness(Vec(0L))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.11 Conversion Instructions, OpConvertUToPtr: \"Integer Value must be a scalar of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpPtrCastToGeneric.IdResultType",
      Rule.Target.Operand("OpPtrCastToGeneric", 0, "IdResultType", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.TypeOf(Vec(TypeClass.Pointer)),
        Predicate.PointerStorageClass(Vec(StorageClass.Generic))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.11 Conversion Instructions, OpPtrCastToGeneric: \"Result Type must be an OpTypePointer. Its Storage Class must be Generic.\""
    ),
    Rule(
      "OpPtrCastToGeneric.Pointer",
      Rule.Target.Operand("OpPtrCastToGeneric", 2, "Pointer", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Pointer)),
        Predicate.PointerStorageClass(Vec(StorageClass.Workgroup, StorageClass.CrossWorkgroup, StorageClass.Function)),
        Predicate.Relates(TypeRef.OperandPointee(2), TypeRef.ResultPointee, TypeAspect.Type, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.11 Conversion Instructions, OpPtrCastToGeneric: \"Pointer must point to the Workgroup, CrossWorkgroup, or Function Storage Class. Result Type and Pointer must point to the same type.\""
    ),
    Rule(
      "OpGenericCastToPtr.IdResultType",
      Rule.Target.Operand("OpGenericCastToPtr", 0, "IdResultType", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.TypeOf(Vec(TypeClass.Pointer)),
        Predicate.PointerStorageClass(Vec(StorageClass.Workgroup, StorageClass.CrossWorkgroup, StorageClass.Function))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.11 Conversion Instructions, OpGenericCastToPtr: \"Result Type must be an OpTypePointer. Its Storage Class must be Workgroup, CrossWorkgroup, or Function.\""
    ),
    Rule(
      "OpGenericCastToPtr.Pointer",
      Rule.Target.Operand("OpGenericCastToPtr", 2, "Pointer", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Pointer)),
        Predicate.PointerStorageClass(Vec(StorageClass.Generic)),
        Predicate.Relates(TypeRef.OperandPointee(2), TypeRef.ResultPointee, TypeAspect.Type, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.11 Conversion Instructions, OpGenericCastToPtr: \"Pointer must point to the Generic Storage Class. Result Type and Pointer must point to the same type.\""
    ),
    Rule(
      "OpGenericCastToPtrExplicit.IdResultType",
      Rule.Target.Operand("OpGenericCastToPtrExplicit", 0, "IdResultType", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.TypeOf(Vec(TypeClass.Pointer)), Predicate.PointerStorageClassMatches(3))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.11 Conversion Instructions, OpGenericCastToPtrExplicit: \"Result Type must be an OpTypePointer. Its Storage Class must be Storage.\""
    ),
    Rule(
      "OpGenericCastToPtrExplicit.Pointer",
      Rule.Target.Operand("OpGenericCastToPtrExplicit", 2, "Pointer", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Pointer)),
        Predicate.PointerStorageClass(Vec(StorageClass.Generic)),
        Predicate.Relates(TypeRef.OperandPointee(2), TypeRef.ResultPointee, TypeAspect.Type, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.11 Conversion Instructions, OpGenericCastToPtrExplicit: \"Pointer must have a type of OpTypePointer whose Type is the same as the Type of Result Type. Pointer must point to the Generic Storage Class.\""
    ),
    Rule(
      "OpGenericCastToPtrExplicit.Storage",
      Rule.Target.Operand("OpGenericCastToPtrExplicit", 3, "Storage", OperandQuantifier.One),
      Predicate.StorageClassIs(Vec(StorageClass.Workgroup, StorageClass.CrossWorkgroup, StorageClass.Function)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.11 Conversion Instructions, OpGenericCastToPtrExplicit: \"Storage must be one of the following literal values from Storage Class: Workgroup, CrossWorkgroup, or Function.\""
    ),
    Rule(
      "OpBitcast.IdResultType",
      Rule.Target.Operand("OpBitcast", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(
        TypeClass.Pointer,
        TypeClass.Integer,
        TypeClass.Floating,
        TypeClass.VectorOf(TypeClass.Integer),
        TypeClass.VectorOf(TypeClass.Floating)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.11 Conversion Instructions, OpBitcast: \"Result Type must be an OpTypePointer, or a scalar or vector of numerical-type.\""
    ),
    Rule(
      "OpBitcast.Operand",
      Rule.Target.Operand("OpBitcast", 2, "Operand", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(
          TypeClass.Pointer,
          TypeClass.Integer,
          TypeClass.Floating,
          TypeClass.VectorOf(TypeClass.Integer),
          TypeClass.VectorOf(TypeClass.Floating)
        )),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.TotalBits, true),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, false)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.11 Conversion Instructions, OpBitcast: \"Operand must have a type of OpTypePointer, or a scalar or vector of numerical-type. It must be a different type than Result Type.\""
    )
  )

  private def groups_0: Vec[Rule] = Vec(
    Rule(
      "OpGroupAll.IdResultType",
      Rule.Target.Operand("OpGroupAll", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupAll: \"Result Type must be a Boolean type.\""
    ),
    Rule(
      "OpGroupBroadcast.IdResultType",
      Rule.Target.Operand("OpGroupBroadcast", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Scalar, TypeClass.Vector), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupBroadcast: \"Result Type must be a scalar or vector of floating-point type, integer type, or Boolean type.\""
    ),
    Rule(
      "OpGroupBroadcast.Value",
      Rule.Target.Operand("OpGroupBroadcast", 3, "Value", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupBroadcast: \"The type of Value must be the same as Result Type.\""
    ),
    Rule(
      "OpGroupBroadcast.LocalId",
      Rule.Target.Operand("OpGroupBroadcast", 4, "LocalId", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L), Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupBroadcast: \"LocalId must be an integer datatype. It must be a scalar, a vector with 2 components, or a vector with 3 components.\""
    ),
    Rule(
      "OpGroupNonUniformBroadcast.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformBroadcast", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Scalar, TypeClass.Vector), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBroadcast: \"Result Type must be a scalar or vector of floating-point type, integer type, or Boolean type.\""
    ),
    Rule(
      "OpGroupNonUniformBroadcast.Value",
      Rule.Target.Operand("OpGroupNonUniformBroadcast", 3, "Value", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBroadcast: \"The type of Value must be the same as Result Type.\""
    ),
    Rule(
      "OpGroupNonUniformBroadcast.InvocationId",
      Rule.Target.Operand("OpGroupNonUniformBroadcast", 4, "Invocation Id", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, 0L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBroadcast: \"Invocation Id must be a scalar of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupNonUniformBallot.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformBallot", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(4L), Vec(32L), 0L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBallot: \"Result Type must be a vector of four components of integer type scalar, whose Width operand is 32 and whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupNonUniformBallot.Predicate",
      Rule.Target.Operand("OpGroupNonUniformBallot", 3, "Predicate", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Bool)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBallot: \"Predicate must be a Boolean type.\""
    ),
    Rule(
      "OpGroupNonUniformShuffle.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformShuffle", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Scalar, TypeClass.Vector), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformShuffle: \"Result Type must be a scalar or vector of floating-point type, integer type, or Boolean type.\""
    ),
    Rule(
      "OpGroupNonUniformShuffle.Value",
      Rule.Target.Operand("OpGroupNonUniformShuffle", 3, "Value", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformShuffle: \"The type of Value must be the same as Result Type.\""
    ),
    Rule(
      "OpGroupNonUniformShuffle.InvocationId",
      Rule.Target.Operand("OpGroupNonUniformShuffle", 4, "Invocation Id", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, 0L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformShuffle: \"Invocation Id must be a scalar of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupNonUniformQuadSwap.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformQuadSwap", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Scalar, TypeClass.Vector), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformQuadSwap: \"Result Type must be a scalar or vector of floating-point type, integer type, or Boolean type.\""
    ),
    Rule(
      "OpGroupNonUniformQuadSwap.Value",
      Rule.Target.Operand("OpGroupNonUniformQuadSwap", 3, "Value", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformQuadSwap: \"The type of Value must be the same as Result Type.\""
    ),
    Rule(
      "OpGroupNonUniformQuadSwap.Direction",
      Rule.Target.Operand("OpGroupNonUniformQuadSwap", 4, "Direction", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, 0L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformQuadSwap: \"Direction must be a scalar of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupIAdd.IdResultType",
      Rule.Target.Operand("OpGroupIAdd", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupIAdd: \"Result Type must be a scalar or vector of integer type.\""
    )
  )

  private def groups_1: Vec[Rule] = Vec(
    Rule(
      "OpGroupIAdd.X",
      Rule.Target.Operand("OpGroupIAdd", 4, "X", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupIAdd: \"The type of X must be the same as Result Type.\""
    ),
    Rule(
      "OpGroupFMin.IdResultType",
      Rule.Target.Operand("OpGroupFMin", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupFMin: \"Result Type must be a scalar or vector of floating-point type.\""
    ),
    Rule(
      "OpGroupFMin.X",
      Rule.Target.Operand("OpGroupFMin", 4, "X", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupFMin: \"The type of X must be the same as Result Type.\""
    )
  )

  private def images_0: Vec[Rule] = Vec(
    Rule(
      "OpTypeSampledImage.ImageType",
      Rule.Target.Operand("OpTypeSampledImage", 1, "Image Type", OperandQuantifier.One),
      Predicate.Image(false, Vec(0L, 1L, 2L, 3L, 4L, 5L), Vec.empty, Vec.empty, Vec.empty, false),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpTypeSampledImage: \"Image Type must be an OpTypeImage. It is the type of the image in the combined sampler and image type. It must not have a Dim of SubpassData.\""
    ),
    Rule(
      "OpSampledImage.IdResultType",
      Rule.Target.Operand("OpSampledImage", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.SampledImage)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpSampledImage: \"Result Type must be OpTypeSampledImage.\""
    ),
    Rule(
      "OpSampledImage.Image",
      Rule.Target.Operand("OpSampledImage", 2, "Image", OperandQuantifier.One),
      Predicate.Image(false, Vec(0L, 1L, 2L, 3L, 4L, 5L), Vec(0L, 1L), Vec.empty, Vec.empty, false),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpSampledImage: \"Image is an object whose type is an OpTypeImage, whose Sampled operand is 0 or 1, and whose Dim operand is not SubpassData.\""
    ),
    Rule(
      "OpSampledImage.Sampler",
      Rule.Target.Operand("OpSampledImage", 3, "Sampler", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Sampler)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpSampledImage: \"Sampler must be an object whose type is OpTypeSampler.\""
    ),
    Rule(
      "OpSampledImage.ImageType.Vulkan",
      Rule.Target.Operand("OpSampledImage", 2, "Image", OperandQuantifier.One),
      Predicate.ImageTypeMatches(imageIndex = 2, depthMayDiffer = true),
      Environments.of(Validation.Environment.VulkanCompute, Validation.Environment.VulkanGraphics),
      "SPIR-V 1.6 rev 8, OpSampledImage: \"If the client API does not ignore Depth, the Image Type operand of the Result Type must be the same as the type of Image. Otherwise, the type of Image and the Image Type operand of the Result Type must be two OpTypeImage with all operands matching each other except for Depth which can be different.\""
    ),
    Rule(
      "OpSampledImage.ImageType.OpenCL",
      Rule.Target.Operand("OpSampledImage", 2, "Image", OperandQuantifier.One),
      Predicate.ImageTypeMatches(imageIndex = 2, depthMayDiffer = false),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "SPIR-V 1.6 rev 8, OpSampledImage: \"If the client API does not ignore Depth, the Image Type operand of the Result Type must be the same as the type of Image. Otherwise, the type of Image and the Image Type operand of the Result Type must be two OpTypeImage with all operands matching each other except for Depth which can be different.\""
    ),
    Rule(
      "OpImage.IdResultType",
      Rule.Target.Operand("OpImage", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Image)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImage: \"Result Type must be OpTypeImage.\""
    ),
    Rule(
      "OpImage.SampledImage.Class",
      Rule.Target.Operand("OpImage", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.SampledImage)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImage: \"Sampled Image must have type OpTypeSampledImage whose Image Type is the same as Result Type.\""
    ),
    Rule(
      "OpImage.SampledImage.ImageType",
      Rule.Target.Operand("OpImage", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.ImageOfResult(2),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImage: \"Sampled Image must have type OpTypeSampledImage whose Image Type is the same as Result Type.\""
    ),
    Rule(
      "OpImageTexelPointer.IdResultType",
      Rule.Target.Operand("OpImageTexelPointer", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Pointer(Vec(11L), Vec(TypeClass.Integer, TypeClass.Floating, TypeClass.Void)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageTexelPointer: \"Result Type must be an OpTypePointer whose Storage Class operand is Image. Its Type operand must be a scalar numerical type or OpTypeVoid.\""
    ),
    Rule(
      "OpImageTexelPointer.Image",
      Rule.Target.Operand("OpImageTexelPointer", 2, "Image", OperandQuantifier.One),
      Predicate.Image(false, Vec(0L, 1L, 2L, 3L, 4L, 5L), Vec.empty, Vec.empty, Vec.empty, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageTexelPointer: \"Image must have a type of OpTypePointer with Type OpTypeImage. The Sampled Type of the type of Image must be the same as the Type pointed to by Result Type. The Dim operand of Type must not be SubpassData.\""
    ),
    Rule(
      "OpImageTexelPointer.Image.SampledType",
      Rule.Target.Operand("OpImageTexelPointer", 2, "Image", OperandQuantifier.One),
      Predicate.ComponentOfImage(valueIndex = -1, imageIndex = 2),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageTexelPointer: \"The Sampled Type of the type of Image must be the same as the Type pointed to by Result Type.\""
    ),
    Rule(
      "OpImageTexelPointer.Coordinate.Dimensions",
      Rule.Target.Operand("OpImageTexelPointer", 3, "Coordinate", OperandQuantifier.One),
      Predicate.ImageCoordinate(imageIndex = 2, integer = true, extra = 0),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageTexelPointer: \"It must have the number of components specified below, given the following Arrayed and Dim operands of the type of the OpTypeImage.\""
    ),
    Rule(
      "OpImageTexelPointer.Sample",
      Rule.Target.Operand("OpImageTexelPointer", 4, "Sample", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageTexelPointer: \"Sample must be an integer type scalar.\""
    ),
    Rule(
      "OpImageSampleImplicitLod.IdResultType.Components",
      Rule.Target.Operand("OpImageSampleImplicitLod", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec(4L), Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleImplicitLod: \"Result Type must be a vector of four components of floating-point type or integer type.\""
    ),
    Rule(
      "OpImageSampleImplicitLod.SampledImage.Class",
      Rule.Target.Operand("OpImageSampleImplicitLod", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.SampledImage)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleImplicitLod: \"Sampled Image must be an object whose type is OpTypeSampledImage.\""
    )
  )

  private def images_1: Vec[Rule] = Vec(
    Rule(
      "OpImageSampleImplicitLod.SampledImage.Constraints",
      Rule.Target.Operand("OpImageSampleImplicitLod", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.Image(true, Vec(0L, 1L, 2L, 3L, 4L, 6L), Vec.empty, Vec(0L), Vec.empty, false),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleImplicitLod: \"Its OpTypeImage must not have a Dim of Buffer. The MS operand of the underlying OpTypeImage must be 0.\""
    ),
    Rule(
      "OpImageSampleImplicitLod.Coordinate",
      Rule.Target.Operand("OpImageSampleImplicitLod", 3, "Coordinate", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(32L), -1L),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.Float16ImageAMD.toLong),
          Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L), -1L)
        ))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleImplicitLod: \"Coordinate must be a scalar or vector of 32-bit floating-point type.\" Exception: SPV_AMD_gpu_shader_half_float_fetch: \"scalar or vector of floating-point (incl. 16-bit OpTypeFloat) type\""
    ),
    Rule(
      "OpImageSampleImplicitLod.IdResultType.SampledType",
      Rule.Target.Operand("OpImageSampleImplicitLod", 0, "IdResultType", OperandQuantifier.One),
      Predicate.ComponentOfImage(valueIndex = -1, imageIndex = 2),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleImplicitLod: \"Its components must be the same as Sampled Type of the underlying OpTypeImage (unless that underlying Sampled Type is OpTypeVoid).\""
    ),
    Rule(
      "OpImageFetch.IdResultType.Components",
      Rule.Target.Operand("OpImageFetch", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec(4L), Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageFetch: \"Result Type must be a vector of four components of floating-point type or integer type.\""
    ),
    Rule(
      "OpImageFetch.IdResultType.SampledType",
      Rule.Target.Operand("OpImageFetch", 0, "IdResultType", OperandQuantifier.One),
      Predicate.ComponentOfImage(valueIndex = -1, imageIndex = 2),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageFetch: \"Its components must be the same as Sampled Type of the underlying OpTypeImage (unless that underlying Sampled Type is OpTypeVoid).\""
    ),
    Rule(
      "OpImageFetch.Image",
      Rule.Target.Operand("OpImageFetch", 2, "Image", OperandQuantifier.One),
      Predicate.Image(false, Vec(0L, 1L, 2L, 4L, 5L, 6L), Vec(1L), Vec.empty, Vec.empty, false),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageFetch: \"Image must be an object whose type is OpTypeImage. Its Dim operand must not be Cube, and its Sampled operand must be 1.\""
    ),
    Rule(
      "OpImageFetch.Coordinate",
      Rule.Target.Operand("OpImageFetch", 3, "Coordinate", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageFetch: \"Coordinate must be a 32-bit scalar or vector of integer type.\""
    ),
    Rule(
      "OpImageRead.IdResultType.Shape",
      Rule.Target.Operand("OpImageRead", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageRead: \"Result Type must be a scalar or vector of floating-point type or integer type.\""
    ),
    Rule(
      "OpImageRead.IdResultType.SampledType",
      Rule.Target.Operand("OpImageRead", 0, "IdResultType", OperandQuantifier.One),
      Predicate.ComponentOfImage(valueIndex = -1, imageIndex = 2),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageRead: \"It must be a scalar or vector with component type the same as Sampled Type of the OpTypeImage (unless that Sampled Type is OpTypeVoid).\""
    ),
    Rule(
      "OpImageRead.Image",
      Rule.Target.Operand("OpImageRead", 2, "Image", OperandQuantifier.One),
      Predicate.Image(false, Vec.empty, Vec(0L, 2L), Vec.empty, Vec.empty, false),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageRead: \"Image must be an object whose type is OpTypeImage with a Sampled operand of 0 or 2.\""
    ),
    Rule(
      "OpImageRead.Coordinate",
      Rule.Target.Operand("OpImageRead", 3, "Coordinate", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec.empty, Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageRead: \"Coordinate must be a scalar or vector of 32-bit floating-point type or 32-bit integer type.\""
    ),
    Rule(
      "OpImageWrite.Image",
      Rule.Target.Operand("OpImageWrite", 0, "Image", OperandQuantifier.One),
      Predicate.Image(false, Vec(0L, 1L, 2L, 3L, 4L, 5L), Vec(0L, 2L), Vec.empty, Vec.empty, false),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageWrite: \"Image must be an object whose type is OpTypeImage with a Sampled operand of 0 or 2. If the Arrayed operand is 1, then additional capabilities may be required; e.g., ImageCubeArray, or ImageMSArray. Its Dim operand must not be SubpassData.\""
    ),
    Rule(
      "OpImageWrite.Coordinate",
      Rule.Target.Operand("OpImageWrite", 1, "Coordinate", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec.empty, Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageWrite: \"Coordinate must be a scalar or vector of 32-bit floating-point type or 32-bit integer type.\""
    ),
    Rule(
      "OpImageWrite.Texel.Shape",
      Rule.Target.Operand("OpImageWrite", 2, "Texel", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageWrite: \"Texel is the data to write. It must be a scalar or vector with component type the same as Sampled Type of the OpTypeImage (unless that Sampled Type is OpTypeVoid).\""
    ),
    Rule(
      "OpImageWrite.Texel.SampledType",
      Rule.Target.Operand("OpImageWrite", 2, "Texel", OperandQuantifier.One),
      Predicate.ComponentOfImage(valueIndex = 2, imageIndex = 0),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageWrite: \"Texel is the data to write. It must be a scalar or vector with component type the same as Sampled Type of the OpTypeImage (unless that Sampled Type is OpTypeVoid).\""
    ),
    Rule(
      "OpImageQuerySizeLod.IdResultType",
      Rule.Target.Operand("OpImageQuerySizeLod", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageQuerySizeLod: \"Result Type must be an integer type scalar or vector.\""
    )
  )

  private def images_2: Vec[Rule] = Vec(
    Rule(
      "OpImageQuerySizeLod.Image",
      Rule.Target.Operand("OpImageQuerySizeLod", 2, "Image", OperandQuantifier.One),
      Predicate.Image(false, Vec(0L, 1L, 2L, 3L), Vec.empty, Vec(0L), Vec.empty, false),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageQuerySizeLod: \"Image must be an object whose type is OpTypeImage. Its Dim operand must be one of 1D, 2D, 3D, or Cube, and its MS must be 0.\""
    ),
    Rule(
      "OpImageQuerySizeLod.LevelofDetail",
      Rule.Target.Operand("OpImageQuerySizeLod", 3, "Level of Detail", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageQuerySizeLod: \"Level of Detail is used to compute which mipmap level to query and must be a 32-bit integer type scalar.\""
    ),
    Rule(
      "OpImageQuerySizeLod.IdResultType.Components",
      Rule.Target.Operand("OpImageQuerySizeLod", 0, "IdResultType", OperandQuantifier.One),
      Predicate.ResultComponentsOfImage(2),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageQuerySizeLod: \"1 for the 1D dimensionality, 2 for the 2D and Cube dimensionalities, 3 for the 3D dimensionality, plus 1 more if the image type is arrayed.\""
    )
  )

  private def groupNonUniform_0: Vec[Rule] = Vec(
    Rule(
      "OpGroupNonUniformElect.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformElect", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformElect: \"Result Type must be a Boolean type.\""
    ),
    Rule(
      "OpGroupNonUniformAll.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformAll", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformAll: \"Result Type must be a Boolean type.\""
    ),
    Rule(
      "OpGroupNonUniformAll.Predicate",
      Rule.Target.Operand("OpGroupNonUniformAll", 3, "Predicate", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Bool)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformAll: \"Predicate must be a Boolean type.\""
    ),
    Rule(
      "OpGroupNonUniformAny.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformAny", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformAny: \"Result Type must be a Boolean type.\""
    ),
    Rule(
      "OpGroupNonUniformAny.Predicate",
      Rule.Target.Operand("OpGroupNonUniformAny", 3, "Predicate", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Bool)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformAny: \"Predicate must be a Boolean type.\""
    ),
    Rule(
      "OpGroupNonUniformAllEqual.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformAllEqual", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformAllEqual: \"Result Type must be a Boolean type.\""
    ),
    Rule(
      "OpGroupNonUniformAllEqual.Value",
      Rule.Target.Operand("OpGroupNonUniformAllEqual", 3, "Value", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating, TypeClass.Integer, TypeClass.Bool), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformAllEqual: \"Value must be a scalar or vector of floating-point type, integer type, or Boolean type.\""
    ),
    Rule(
      "OpGroupNonUniformBroadcast.InvocationId.Version",
      Rule.Target.Operand("OpGroupNonUniformBroadcast", 4, "Invocation Id", OperandQuantifier.One),
      Predicate.Implies(Predicate.Not(Predicate.VersionAtLeast(1, 5)), Predicate.IdClassOf(Vec(IdClass.Constant))),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBroadcast: \"Before version 1.5, Invocation Id must come from a constant instruction.\""
    ),
    Rule(
      "OpGroupNonUniformBroadcastFirst.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformBroadcastFirst", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating, TypeClass.Integer, TypeClass.Bool), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBroadcastFirst: \"Result Type must be a scalar or vector of floating-point type, integer type, or Boolean type.\""
    ),
    Rule(
      "OpGroupNonUniformBroadcastFirst.Value",
      Rule.Target.Operand("OpGroupNonUniformBroadcastFirst", 3, "Value", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBroadcastFirst: \"The type of Value must be the same as Result Type.\""
    ),
    Rule(
      "OpGroupNonUniformInverseBallot.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformInverseBallot", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformInverseBallot: \"Result Type must be a Boolean type.\""
    ),
    Rule(
      "OpGroupNonUniformInverseBallot.Value",
      Rule.Target.Operand("OpGroupNonUniformInverseBallot", 3, "Value", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(4L), Vec(32L), 0L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformInverseBallot: \"Value must be a vector of four components of integer type scalar, whose Width operand is 32 and whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupNonUniformBallotBitExtract.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformBallotBitExtract", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBallotBitExtract: \"Result Type must be a Boolean type.\""
    ),
    Rule(
      "OpGroupNonUniformBallotBitExtract.Value",
      Rule.Target.Operand("OpGroupNonUniformBallotBitExtract", 3, "Value", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(4L), Vec(32L), 0L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBallotBitExtract: \"Value must be a vector of four components of integer type scalar, whose Width operand is 32 and whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupNonUniformBallotBitExtract.Index",
      Rule.Target.Operand("OpGroupNonUniformBallotBitExtract", 4, "Index", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, 0L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBallotBitExtract: \"Index must be a scalar of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupNonUniformBallotBitCount.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformBallotBitCount", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, 0L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBallotBitCount: \"Result Type must be a scalar of integer type, whose Signedness operand is 0.\""
    )
  )

  private def groupNonUniform_1: Vec[Rule] = Vec(
    Rule(
      "OpGroupNonUniformBallotBitCount.Value",
      Rule.Target.Operand("OpGroupNonUniformBallotBitCount", 4, "Value", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(4L), Vec(32L), 0L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBallotBitCount: \"Value must be a vector of four components of integer type scalar, whose Width operand is 32 and whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupNonUniformBallotFindLSB.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformBallotFindLSB", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, 0L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBallotFindLSB: \"Result Type must be a scalar of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupNonUniformBallotFindLSB.Value",
      Rule.Target.Operand("OpGroupNonUniformBallotFindLSB", 3, "Value", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(4L), Vec(32L), 0L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBallotFindLSB: \"Value must be a vector of four components of integer type scalar, whose Width operand is 32 and whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupNonUniformBallotFindMSB.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformBallotFindMSB", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, 0L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBallotFindMSB: \"Result Type must be a scalar of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupNonUniformBallotFindMSB.Value",
      Rule.Target.Operand("OpGroupNonUniformBallotFindMSB", 3, "Value", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(4L), Vec(32L), 0L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBallotFindMSB: \"Value must be a vector of four components of integer type scalar, whose Width operand is 32 and whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupNonUniformShuffleXor.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformShuffleXor", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating, TypeClass.Integer, TypeClass.Bool), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformShuffleXor: \"Result Type must be a scalar or vector of floating-point type, integer type, or Boolean type.\""
    ),
    Rule(
      "OpGroupNonUniformShuffleXor.Value",
      Rule.Target.Operand("OpGroupNonUniformShuffleXor", 3, "Value", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformShuffleXor: \"The type of Value must be the same as Result Type.\""
    ),
    Rule(
      "OpGroupNonUniformShuffleXor.Mask",
      Rule.Target.Operand("OpGroupNonUniformShuffleXor", 4, "Mask", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, 0L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformShuffleXor: \"Mask must be a scalar of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupNonUniformShuffleUp.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformShuffleUp", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating, TypeClass.Integer, TypeClass.Bool), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformShuffleUp: \"Result Type must be a scalar or vector of floating-point type, integer type, or Boolean type.\""
    ),
    Rule(
      "OpGroupNonUniformShuffleUp.Value",
      Rule.Target.Operand("OpGroupNonUniformShuffleUp", 3, "Value", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformShuffleUp: \"The type of Value must be the same as Result Type.\""
    ),
    Rule(
      "OpGroupNonUniformShuffleUp.Delta",
      Rule.Target.Operand("OpGroupNonUniformShuffleUp", 4, "Delta", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, 0L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformShuffleUp: \"Delta must be a scalar of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupNonUniformShuffleDown.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformShuffleDown", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating, TypeClass.Integer, TypeClass.Bool), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformShuffleDown: \"Result Type must be a scalar or vector of floating-point type, integer type, or Boolean type.\""
    ),
    Rule(
      "OpGroupNonUniformShuffleDown.Value",
      Rule.Target.Operand("OpGroupNonUniformShuffleDown", 3, "Value", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformShuffleDown: \"The type of Value must be the same as Result Type.\""
    ),
    Rule(
      "OpGroupNonUniformShuffleDown.Delta",
      Rule.Target.Operand("OpGroupNonUniformShuffleDown", 4, "Delta", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, 0L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformShuffleDown: \"Delta must be a scalar of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupNonUniformQuadBroadcast.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformQuadBroadcast", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating, TypeClass.Integer, TypeClass.Bool), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformQuadBroadcast: \"Result Type must be a scalar or vector of floating-point type, integer type, or Boolean type.\""
    ),
    Rule(
      "OpGroupNonUniformQuadBroadcast.Value",
      Rule.Target.Operand("OpGroupNonUniformQuadBroadcast", 3, "Value", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformQuadBroadcast: \"The type of Value must be the same as Result Type.\""
    )
  )

  private def groupNonUniform_2: Vec[Rule] = Vec(
    Rule(
      "OpGroupNonUniformQuadBroadcast.Index",
      Rule.Target.Operand("OpGroupNonUniformQuadBroadcast", 4, "Index", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, 0L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformQuadBroadcast: \"Index must be a scalar of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupNonUniformQuadBroadcast.Index.Version",
      Rule.Target.Operand("OpGroupNonUniformQuadBroadcast", 4, "Index", OperandQuantifier.One),
      Predicate.Implies(Predicate.Not(Predicate.VersionAtLeast(1, 5)), Predicate.IdClassOf(Vec(IdClass.Constant))),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformQuadBroadcast: \"Before version 1.5, Index must come from a constant instruction.\""
    ),
    Rule(
      "OpGroupNonUniformQuadSwap.Direction.Constant",
      Rule.Target.Operand("OpGroupNonUniformQuadSwap", 4, "Direction", OperandQuantifier.One),
      Predicate.IsConstant,
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformQuadSwap: \"Direction must come from a constant instruction.\""
    ),
    Rule(
      "OpGroupNonUniformQuadSwap.Direction.Value",
      Rule.Target.Operand("OpGroupNonUniformQuadSwap", 4, "Direction", OperandQuantifier.One),
      Predicate.Implies(Predicate.IsConstant, Predicate.ConstantValueIn(Vec(0L, 1L, 2L))),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformQuadSwap: \"Direction must be one of the above values.\""
    ),
    Rule(
      "OpGroupNonUniformRotateKHR.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformRotateKHR", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating, TypeClass.Integer, TypeClass.Bool), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPV_KHR_subgroup_rotate: \"Result Type must be a scalar or vector of floating-point type, integer type, or Boolean type.\""
    ),
    Rule(
      "OpGroupNonUniformRotateKHR.Value",
      Rule.Target.Operand("OpGroupNonUniformRotateKHR", 3, "Value", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_KHR_subgroup_rotate: \"The type of Value must be the same as Result Type.\""
    ),
    Rule(
      "OpGroupNonUniformRotateKHR.Delta",
      Rule.Target.Operand("OpGroupNonUniformRotateKHR", 4, "Delta", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, 0L),
      Environments.All,
      "SPV_KHR_subgroup_rotate: \"Delta must be a scalar of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupNonUniformRotateKHR.ClusterSize.Type",
      Rule.Target.Operand("OpGroupNonUniformRotateKHR", 5, "ClusterSize", OperandQuantifier.Optional),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, 0L),
      Environments.All,
      "SPV_KHR_subgroup_rotate: \"ClusterSize must be a scalar of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupNonUniformRotateKHR.ClusterSize.Constant",
      Rule.Target.Operand("OpGroupNonUniformRotateKHR", 5, "ClusterSize", OperandQuantifier.Optional),
      Predicate.IsConstant,
      Environments.All,
      "SPV_KHR_subgroup_rotate: \"ClusterSize must come from a constant instruction.\""
    ),
    Rule(
      "OpGroupNonUniformIAdd.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformIAdd", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformIAdd: \"Result Type must be a scalar or vector of integer type.\""
    ),
    Rule(
      "OpGroupNonUniformIAdd.Value",
      Rule.Target.Operand("OpGroupNonUniformIAdd", 4, "Value", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformIAdd: \"The type of Value must be the same as Result Type.\""
    ),
    Rule(
      "OpGroupNonUniformIAdd.ClusterSize.Type",
      Rule.Target.Operand("OpGroupNonUniformIAdd", 5, "ClusterSize", OperandQuantifier.Optional),
      Predicate.Implies(
        Predicate.Not(Predicate.OperandOneOf(3, Vec(6L, 7L, 8L))),
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, 0L)
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformIAdd: \"ClusterSize must be a scalar of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupNonUniformIAdd.ClusterSize.Constant",
      Rule.Target.Operand("OpGroupNonUniformIAdd", 5, "ClusterSize", OperandQuantifier.Optional),
      Predicate.Implies(Predicate.Not(Predicate.OperandOneOf(3, Vec(6L, 7L, 8L))), Predicate.IsConstant),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformIAdd: \"ClusterSize must come from a constant instruction.\""
    ),
    Rule(
      "OpGroupNonUniformIAdd.Operation.ClusterSize",
      Rule.Target.Operand("OpGroupNonUniformIAdd", 3, "Operation", OperandQuantifier.One),
      Predicate.Implies(Predicate.OneOf(Vec(3L)), Predicate.Present(5)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformIAdd: \"If Operation is ClusteredReduce, ClusterSize must be present.\""
    ),
    Rule(
      "OpGroupNonUniformIMul.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformIMul", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformIMul: \"Result Type must be a scalar or vector of integer type.\""
    ),
    Rule(
      "OpGroupNonUniformIMul.Value",
      Rule.Target.Operand("OpGroupNonUniformIMul", 4, "Value", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformIMul: \"The type of Value must be the same as Result Type.\""
    )
  )

  private def groupNonUniform_3: Vec[Rule] = Vec(
    Rule(
      "OpGroupNonUniformIMul.ClusterSize.Type",
      Rule.Target.Operand("OpGroupNonUniformIMul", 5, "ClusterSize", OperandQuantifier.Optional),
      Predicate.Implies(
        Predicate.Not(Predicate.OperandOneOf(3, Vec(6L, 7L, 8L))),
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, 0L)
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformIMul: \"ClusterSize must be a scalar of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupNonUniformIMul.ClusterSize.Constant",
      Rule.Target.Operand("OpGroupNonUniformIMul", 5, "ClusterSize", OperandQuantifier.Optional),
      Predicate.Implies(Predicate.Not(Predicate.OperandOneOf(3, Vec(6L, 7L, 8L))), Predicate.IsConstant),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformIMul: \"ClusterSize must come from a constant instruction.\""
    ),
    Rule(
      "OpGroupNonUniformIMul.Operation.ClusterSize",
      Rule.Target.Operand("OpGroupNonUniformIMul", 3, "Operation", OperandQuantifier.One),
      Predicate.Implies(Predicate.OneOf(Vec(3L)), Predicate.Present(5)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformIMul: \"If Operation is ClusteredReduce, ClusterSize must be present.\""
    ),
    Rule(
      "OpGroupNonUniformSMin.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformSMin", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformSMin: \"Result Type must be a scalar or vector of integer type.\""
    ),
    Rule(
      "OpGroupNonUniformSMin.Value",
      Rule.Target.Operand("OpGroupNonUniformSMin", 4, "Value", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformSMin: \"The type of Value must be the same as Result Type.\""
    ),
    Rule(
      "OpGroupNonUniformSMin.ClusterSize.Type",
      Rule.Target.Operand("OpGroupNonUniformSMin", 5, "ClusterSize", OperandQuantifier.Optional),
      Predicate.Implies(
        Predicate.Not(Predicate.OperandOneOf(3, Vec(6L, 7L, 8L))),
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, 0L)
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformSMin: \"ClusterSize must be a scalar of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupNonUniformSMin.ClusterSize.Constant",
      Rule.Target.Operand("OpGroupNonUniformSMin", 5, "ClusterSize", OperandQuantifier.Optional),
      Predicate.Implies(Predicate.Not(Predicate.OperandOneOf(3, Vec(6L, 7L, 8L))), Predicate.IsConstant),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformSMin: \"ClusterSize must come from a constant instruction.\""
    ),
    Rule(
      "OpGroupNonUniformSMin.Operation.ClusterSize",
      Rule.Target.Operand("OpGroupNonUniformSMin", 3, "Operation", OperandQuantifier.One),
      Predicate.Implies(Predicate.OneOf(Vec(3L)), Predicate.Present(5)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformSMin: \"If Operation is ClusteredReduce, ClusterSize must be present.\""
    ),
    Rule(
      "OpGroupNonUniformSMax.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformSMax", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformSMax: \"Result Type must be a scalar or vector of integer type.\""
    ),
    Rule(
      "OpGroupNonUniformSMax.Value",
      Rule.Target.Operand("OpGroupNonUniformSMax", 4, "Value", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformSMax: \"The type of Value must be the same as Result Type.\""
    ),
    Rule(
      "OpGroupNonUniformSMax.ClusterSize.Type",
      Rule.Target.Operand("OpGroupNonUniformSMax", 5, "ClusterSize", OperandQuantifier.Optional),
      Predicate.Implies(
        Predicate.Not(Predicate.OperandOneOf(3, Vec(6L, 7L, 8L))),
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, 0L)
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformSMax: \"ClusterSize must be a scalar of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupNonUniformSMax.ClusterSize.Constant",
      Rule.Target.Operand("OpGroupNonUniformSMax", 5, "ClusterSize", OperandQuantifier.Optional),
      Predicate.Implies(Predicate.Not(Predicate.OperandOneOf(3, Vec(6L, 7L, 8L))), Predicate.IsConstant),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformSMax: \"ClusterSize must come from a constant instruction.\""
    ),
    Rule(
      "OpGroupNonUniformSMax.Operation.ClusterSize",
      Rule.Target.Operand("OpGroupNonUniformSMax", 3, "Operation", OperandQuantifier.One),
      Predicate.Implies(Predicate.OneOf(Vec(3L)), Predicate.Present(5)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformSMax: \"If Operation is ClusteredReduce, ClusterSize must be present.\""
    ),
    Rule(
      "OpGroupNonUniformBitwiseAnd.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformBitwiseAnd", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBitwiseAnd: \"Result Type must be a scalar or vector of integer type.\""
    ),
    Rule(
      "OpGroupNonUniformBitwiseAnd.Value",
      Rule.Target.Operand("OpGroupNonUniformBitwiseAnd", 4, "Value", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBitwiseAnd: \"The type of Value must be the same as Result Type.\""
    ),
    Rule(
      "OpGroupNonUniformBitwiseAnd.ClusterSize.Type",
      Rule.Target.Operand("OpGroupNonUniformBitwiseAnd", 5, "ClusterSize", OperandQuantifier.Optional),
      Predicate.Implies(
        Predicate.Not(Predicate.OperandOneOf(3, Vec(6L, 7L, 8L))),
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, 0L)
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBitwiseAnd: \"ClusterSize must be a scalar of integer type, whose Signedness operand is 0.\""
    )
  )

  private def groupNonUniform_4: Vec[Rule] = Vec(
    Rule(
      "OpGroupNonUniformBitwiseAnd.ClusterSize.Constant",
      Rule.Target.Operand("OpGroupNonUniformBitwiseAnd", 5, "ClusterSize", OperandQuantifier.Optional),
      Predicate.Implies(Predicate.Not(Predicate.OperandOneOf(3, Vec(6L, 7L, 8L))), Predicate.IsConstant),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBitwiseAnd: \"ClusterSize must come from a constant instruction.\""
    ),
    Rule(
      "OpGroupNonUniformBitwiseAnd.Operation.ClusterSize",
      Rule.Target.Operand("OpGroupNonUniformBitwiseAnd", 3, "Operation", OperandQuantifier.One),
      Predicate.Implies(Predicate.OneOf(Vec(3L)), Predicate.Present(5)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBitwiseAnd: \"If Operation is ClusteredReduce, ClusterSize must be present.\""
    ),
    Rule(
      "OpGroupNonUniformBitwiseOr.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformBitwiseOr", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBitwiseOr: \"Result Type must be a scalar or vector of integer type.\""
    ),
    Rule(
      "OpGroupNonUniformBitwiseOr.Value",
      Rule.Target.Operand("OpGroupNonUniformBitwiseOr", 4, "Value", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBitwiseOr: \"The type of Value must be the same as Result Type.\""
    ),
    Rule(
      "OpGroupNonUniformBitwiseOr.ClusterSize.Type",
      Rule.Target.Operand("OpGroupNonUniformBitwiseOr", 5, "ClusterSize", OperandQuantifier.Optional),
      Predicate.Implies(
        Predicate.Not(Predicate.OperandOneOf(3, Vec(6L, 7L, 8L))),
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, 0L)
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBitwiseOr: \"ClusterSize must be a scalar of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupNonUniformBitwiseOr.ClusterSize.Constant",
      Rule.Target.Operand("OpGroupNonUniformBitwiseOr", 5, "ClusterSize", OperandQuantifier.Optional),
      Predicate.Implies(Predicate.Not(Predicate.OperandOneOf(3, Vec(6L, 7L, 8L))), Predicate.IsConstant),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBitwiseOr: \"ClusterSize must come from a constant instruction.\""
    ),
    Rule(
      "OpGroupNonUniformBitwiseOr.Operation.ClusterSize",
      Rule.Target.Operand("OpGroupNonUniformBitwiseOr", 3, "Operation", OperandQuantifier.One),
      Predicate.Implies(Predicate.OneOf(Vec(3L)), Predicate.Present(5)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBitwiseOr: \"If Operation is ClusteredReduce, ClusterSize must be present.\""
    ),
    Rule(
      "OpGroupNonUniformBitwiseXor.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformBitwiseXor", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBitwiseXor: \"Result Type must be a scalar or vector of integer type.\""
    ),
    Rule(
      "OpGroupNonUniformBitwiseXor.Value",
      Rule.Target.Operand("OpGroupNonUniformBitwiseXor", 4, "Value", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBitwiseXor: \"The type of Value must be the same as Result Type.\""
    ),
    Rule(
      "OpGroupNonUniformBitwiseXor.ClusterSize.Type",
      Rule.Target.Operand("OpGroupNonUniformBitwiseXor", 5, "ClusterSize", OperandQuantifier.Optional),
      Predicate.Implies(
        Predicate.Not(Predicate.OperandOneOf(3, Vec(6L, 7L, 8L))),
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, 0L)
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBitwiseXor: \"ClusterSize must be a scalar of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupNonUniformBitwiseXor.ClusterSize.Constant",
      Rule.Target.Operand("OpGroupNonUniformBitwiseXor", 5, "ClusterSize", OperandQuantifier.Optional),
      Predicate.Implies(Predicate.Not(Predicate.OperandOneOf(3, Vec(6L, 7L, 8L))), Predicate.IsConstant),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBitwiseXor: \"ClusterSize must come from a constant instruction.\""
    ),
    Rule(
      "OpGroupNonUniformBitwiseXor.Operation.ClusterSize",
      Rule.Target.Operand("OpGroupNonUniformBitwiseXor", 3, "Operation", OperandQuantifier.One),
      Predicate.Implies(Predicate.OneOf(Vec(3L)), Predicate.Present(5)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBitwiseXor: \"If Operation is ClusteredReduce, ClusterSize must be present.\""
    ),
    Rule(
      "OpGroupNonUniformUMin.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformUMin", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, 0L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformUMin: \"Result Type must be a scalar or vector of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupNonUniformUMin.Value",
      Rule.Target.Operand("OpGroupNonUniformUMin", 4, "Value", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformUMin: \"The type of Value must be the same as Result Type.\""
    ),
    Rule(
      "OpGroupNonUniformUMin.ClusterSize.Type",
      Rule.Target.Operand("OpGroupNonUniformUMin", 5, "ClusterSize", OperandQuantifier.Optional),
      Predicate.Implies(
        Predicate.Not(Predicate.OperandOneOf(3, Vec(6L, 7L, 8L))),
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, 0L)
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformUMin: \"ClusterSize must be a scalar of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupNonUniformUMin.ClusterSize.Constant",
      Rule.Target.Operand("OpGroupNonUniformUMin", 5, "ClusterSize", OperandQuantifier.Optional),
      Predicate.Implies(Predicate.Not(Predicate.OperandOneOf(3, Vec(6L, 7L, 8L))), Predicate.IsConstant),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformUMin: \"ClusterSize must come from a constant instruction.\""
    )
  )

  private def groupNonUniform_5: Vec[Rule] = Vec(
    Rule(
      "OpGroupNonUniformUMin.Operation.ClusterSize",
      Rule.Target.Operand("OpGroupNonUniformUMin", 3, "Operation", OperandQuantifier.One),
      Predicate.Implies(Predicate.OneOf(Vec(3L)), Predicate.Present(5)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformUMin: \"If Operation is ClusteredReduce, ClusterSize must be present.\""
    ),
    Rule(
      "OpGroupNonUniformUMax.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformUMax", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, 0L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformUMax: \"Result Type must be a scalar or vector of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupNonUniformUMax.Value",
      Rule.Target.Operand("OpGroupNonUniformUMax", 4, "Value", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformUMax: \"The type of Value must be the same as Result Type.\""
    ),
    Rule(
      "OpGroupNonUniformUMax.ClusterSize.Type",
      Rule.Target.Operand("OpGroupNonUniformUMax", 5, "ClusterSize", OperandQuantifier.Optional),
      Predicate.Implies(
        Predicate.Not(Predicate.OperandOneOf(3, Vec(6L, 7L, 8L))),
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, 0L)
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformUMax: \"ClusterSize must be a scalar of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupNonUniformUMax.ClusterSize.Constant",
      Rule.Target.Operand("OpGroupNonUniformUMax", 5, "ClusterSize", OperandQuantifier.Optional),
      Predicate.Implies(Predicate.Not(Predicate.OperandOneOf(3, Vec(6L, 7L, 8L))), Predicate.IsConstant),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformUMax: \"ClusterSize must come from a constant instruction.\""
    ),
    Rule(
      "OpGroupNonUniformUMax.Operation.ClusterSize",
      Rule.Target.Operand("OpGroupNonUniformUMax", 3, "Operation", OperandQuantifier.One),
      Predicate.Implies(Predicate.OneOf(Vec(3L)), Predicate.Present(5)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformUMax: \"If Operation is ClusteredReduce, ClusterSize must be present.\""
    ),
    Rule(
      "OpGroupNonUniformFAdd.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformFAdd", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformFAdd: \"Result Type must be a scalar or vector of floating-point type.\""
    ),
    Rule(
      "OpGroupNonUniformFAdd.Value",
      Rule.Target.Operand("OpGroupNonUniformFAdd", 4, "Value", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformFAdd: \"The type of Value must be the same as Result Type.\""
    ),
    Rule(
      "OpGroupNonUniformFAdd.ClusterSize.Type",
      Rule.Target.Operand("OpGroupNonUniformFAdd", 5, "ClusterSize", OperandQuantifier.Optional),
      Predicate.Implies(
        Predicate.Not(Predicate.OperandOneOf(3, Vec(6L, 7L, 8L))),
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, 0L)
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformFAdd: \"ClusterSize must be a scalar of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupNonUniformFAdd.ClusterSize.Constant",
      Rule.Target.Operand("OpGroupNonUniformFAdd", 5, "ClusterSize", OperandQuantifier.Optional),
      Predicate.Implies(Predicate.Not(Predicate.OperandOneOf(3, Vec(6L, 7L, 8L))), Predicate.IsConstant),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformFAdd: \"ClusterSize must come from a constant instruction.\""
    ),
    Rule(
      "OpGroupNonUniformFAdd.Operation.ClusterSize",
      Rule.Target.Operand("OpGroupNonUniformFAdd", 3, "Operation", OperandQuantifier.One),
      Predicate.Implies(Predicate.OneOf(Vec(3L)), Predicate.Present(5)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformFAdd: \"If Operation is ClusteredReduce, ClusterSize must be present.\""
    ),
    Rule(
      "OpGroupNonUniformFMul.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformFMul", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformFMul: \"Result Type must be a scalar or vector of floating-point type.\""
    ),
    Rule(
      "OpGroupNonUniformFMul.Value",
      Rule.Target.Operand("OpGroupNonUniformFMul", 4, "Value", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformFMul: \"The type of Value must be the same as Result Type.\""
    ),
    Rule(
      "OpGroupNonUniformFMul.ClusterSize.Type",
      Rule.Target.Operand("OpGroupNonUniformFMul", 5, "ClusterSize", OperandQuantifier.Optional),
      Predicate.Implies(
        Predicate.Not(Predicate.OperandOneOf(3, Vec(6L, 7L, 8L))),
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, 0L)
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformFMul: \"ClusterSize must be a scalar of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupNonUniformFMul.ClusterSize.Constant",
      Rule.Target.Operand("OpGroupNonUniformFMul", 5, "ClusterSize", OperandQuantifier.Optional),
      Predicate.Implies(Predicate.Not(Predicate.OperandOneOf(3, Vec(6L, 7L, 8L))), Predicate.IsConstant),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformFMul: \"ClusterSize must come from a constant instruction.\""
    ),
    Rule(
      "OpGroupNonUniformFMul.Operation.ClusterSize",
      Rule.Target.Operand("OpGroupNonUniformFMul", 3, "Operation", OperandQuantifier.One),
      Predicate.Implies(Predicate.OneOf(Vec(3L)), Predicate.Present(5)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformFMul: \"If Operation is ClusteredReduce, ClusterSize must be present.\""
    )
  )

  private def groupNonUniform_6: Vec[Rule] = Vec(
    Rule(
      "OpGroupNonUniformFMin.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformFMin", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformFMin: \"Result Type must be a scalar or vector of floating-point type.\""
    ),
    Rule(
      "OpGroupNonUniformFMin.Value",
      Rule.Target.Operand("OpGroupNonUniformFMin", 4, "Value", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformFMin: \"The type of Value must be the same as Result Type.\""
    ),
    Rule(
      "OpGroupNonUniformFMin.ClusterSize.Type",
      Rule.Target.Operand("OpGroupNonUniformFMin", 5, "ClusterSize", OperandQuantifier.Optional),
      Predicate.Implies(
        Predicate.Not(Predicate.OperandOneOf(3, Vec(6L, 7L, 8L))),
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, 0L)
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformFMin: \"ClusterSize must be a scalar of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupNonUniformFMin.ClusterSize.Constant",
      Rule.Target.Operand("OpGroupNonUniformFMin", 5, "ClusterSize", OperandQuantifier.Optional),
      Predicate.Implies(Predicate.Not(Predicate.OperandOneOf(3, Vec(6L, 7L, 8L))), Predicate.IsConstant),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformFMin: \"ClusterSize must come from a constant instruction.\""
    ),
    Rule(
      "OpGroupNonUniformFMin.Operation.ClusterSize",
      Rule.Target.Operand("OpGroupNonUniformFMin", 3, "Operation", OperandQuantifier.One),
      Predicate.Implies(Predicate.OneOf(Vec(3L)), Predicate.Present(5)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformFMin: \"If Operation is ClusteredReduce, ClusterSize must be present.\""
    ),
    Rule(
      "OpGroupNonUniformFMax.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformFMax", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformFMax: \"Result Type must be a scalar or vector of floating-point type.\""
    ),
    Rule(
      "OpGroupNonUniformFMax.Value",
      Rule.Target.Operand("OpGroupNonUniformFMax", 4, "Value", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformFMax: \"The type of Value must be the same as Result Type.\""
    ),
    Rule(
      "OpGroupNonUniformFMax.ClusterSize.Type",
      Rule.Target.Operand("OpGroupNonUniformFMax", 5, "ClusterSize", OperandQuantifier.Optional),
      Predicate.Implies(
        Predicate.Not(Predicate.OperandOneOf(3, Vec(6L, 7L, 8L))),
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, 0L)
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformFMax: \"ClusterSize must be a scalar of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupNonUniformFMax.ClusterSize.Constant",
      Rule.Target.Operand("OpGroupNonUniformFMax", 5, "ClusterSize", OperandQuantifier.Optional),
      Predicate.Implies(Predicate.Not(Predicate.OperandOneOf(3, Vec(6L, 7L, 8L))), Predicate.IsConstant),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformFMax: \"ClusterSize must come from a constant instruction.\""
    ),
    Rule(
      "OpGroupNonUniformFMax.Operation.ClusterSize",
      Rule.Target.Operand("OpGroupNonUniformFMax", 3, "Operation", OperandQuantifier.One),
      Predicate.Implies(Predicate.OneOf(Vec(3L)), Predicate.Present(5)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformFMax: \"If Operation is ClusteredReduce, ClusterSize must be present.\""
    ),
    Rule(
      "OpGroupNonUniformLogicalAnd.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformLogicalAnd", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Bool), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformLogicalAnd: \"Result Type must be a scalar or vector of Boolean type.\""
    ),
    Rule(
      "OpGroupNonUniformLogicalAnd.Value",
      Rule.Target.Operand("OpGroupNonUniformLogicalAnd", 4, "Value", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformLogicalAnd: \"The type of Value must be the same as Result Type.\""
    ),
    Rule(
      "OpGroupNonUniformLogicalAnd.ClusterSize.Type",
      Rule.Target.Operand("OpGroupNonUniformLogicalAnd", 5, "ClusterSize", OperandQuantifier.Optional),
      Predicate.Implies(
        Predicate.Not(Predicate.OperandOneOf(3, Vec(6L, 7L, 8L))),
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, 0L)
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformLogicalAnd: \"ClusterSize must be a scalar of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupNonUniformLogicalAnd.ClusterSize.Constant",
      Rule.Target.Operand("OpGroupNonUniformLogicalAnd", 5, "ClusterSize", OperandQuantifier.Optional),
      Predicate.Implies(Predicate.Not(Predicate.OperandOneOf(3, Vec(6L, 7L, 8L))), Predicate.IsConstant),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformLogicalAnd: \"ClusterSize must come from a constant instruction.\""
    ),
    Rule(
      "OpGroupNonUniformLogicalAnd.Operation.ClusterSize",
      Rule.Target.Operand("OpGroupNonUniformLogicalAnd", 3, "Operation", OperandQuantifier.One),
      Predicate.Implies(Predicate.OneOf(Vec(3L)), Predicate.Present(5)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformLogicalAnd: \"If Operation is ClusteredReduce, ClusterSize must be present.\""
    ),
    Rule(
      "OpGroupNonUniformLogicalOr.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformLogicalOr", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Bool), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformLogicalOr: \"Result Type must be a scalar or vector of Boolean type.\""
    )
  )

  private def groupNonUniform_7: Vec[Rule] = Vec(
    Rule(
      "OpGroupNonUniformLogicalOr.Value",
      Rule.Target.Operand("OpGroupNonUniformLogicalOr", 4, "Value", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformLogicalOr: \"The type of Value must be the same as Result Type.\""
    ),
    Rule(
      "OpGroupNonUniformLogicalOr.ClusterSize.Type",
      Rule.Target.Operand("OpGroupNonUniformLogicalOr", 5, "ClusterSize", OperandQuantifier.Optional),
      Predicate.Implies(
        Predicate.Not(Predicate.OperandOneOf(3, Vec(6L, 7L, 8L))),
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, 0L)
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformLogicalOr: \"ClusterSize must be a scalar of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupNonUniformLogicalOr.ClusterSize.Constant",
      Rule.Target.Operand("OpGroupNonUniformLogicalOr", 5, "ClusterSize", OperandQuantifier.Optional),
      Predicate.Implies(Predicate.Not(Predicate.OperandOneOf(3, Vec(6L, 7L, 8L))), Predicate.IsConstant),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformLogicalOr: \"ClusterSize must come from a constant instruction.\""
    ),
    Rule(
      "OpGroupNonUniformLogicalOr.Operation.ClusterSize",
      Rule.Target.Operand("OpGroupNonUniformLogicalOr", 3, "Operation", OperandQuantifier.One),
      Predicate.Implies(Predicate.OneOf(Vec(3L)), Predicate.Present(5)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformLogicalOr: \"If Operation is ClusteredReduce, ClusterSize must be present.\""
    ),
    Rule(
      "OpGroupNonUniformLogicalXor.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformLogicalXor", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Bool), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformLogicalXor: \"Result Type must be a scalar or vector of Boolean type.\""
    ),
    Rule(
      "OpGroupNonUniformLogicalXor.Value",
      Rule.Target.Operand("OpGroupNonUniformLogicalXor", 4, "Value", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformLogicalXor: \"The type of Value must be the same as Result Type.\""
    ),
    Rule(
      "OpGroupNonUniformLogicalXor.ClusterSize.Type",
      Rule.Target.Operand("OpGroupNonUniformLogicalXor", 5, "ClusterSize", OperandQuantifier.Optional),
      Predicate.Implies(
        Predicate.Not(Predicate.OperandOneOf(3, Vec(6L, 7L, 8L))),
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, 0L)
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformLogicalXor: \"ClusterSize must be a scalar of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpGroupNonUniformLogicalXor.ClusterSize.Constant",
      Rule.Target.Operand("OpGroupNonUniformLogicalXor", 5, "ClusterSize", OperandQuantifier.Optional),
      Predicate.Implies(Predicate.Not(Predicate.OperandOneOf(3, Vec(6L, 7L, 8L))), Predicate.IsConstant),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformLogicalXor: \"ClusterSize must come from a constant instruction.\""
    ),
    Rule(
      "OpGroupNonUniformLogicalXor.Operation.ClusterSize",
      Rule.Target.Operand("OpGroupNonUniformLogicalXor", 3, "Operation", OperandQuantifier.One),
      Predicate.Implies(Predicate.OneOf(Vec(3L)), Predicate.Present(5)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformLogicalXor: \"If Operation is ClusteredReduce, ClusterSize must be present.\""
    )
  )

  private def l6MemoryModel: Vec[Rule] = Vec(
    Rule(
      "OpMemoryModel.MemoryModel",
      Rule.Target.Operand("OpMemoryModel", 1, "MemoryModel", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Implies(
          Predicate.MemoryModelIs(Vec(MemoryModel.Vulkan)),
          Predicate.HasCapability(Capability.VulkanMemoryModel.toLong)
        ),
        Predicate.Implies(
          Predicate.HasCapability(Capability.VulkanMemoryModel.toLong),
          Predicate.MemoryModelIs(Vec(MemoryModel.Vulkan))
        )
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.2.4 Memory Model: \"This memory model must be declared if and only if the VulkanMemoryModel capability is declared.\""
    ),
    Rule(
      "OpMemoryModel.MemoryModel.version",
      Rule.Target.Operand("OpMemoryModel", 1, "MemoryModel", OperandQuantifier.One),
      Predicate.Implies(Predicate.MemoryModelIs(Vec(MemoryModel.Vulkan)), Predicate.VersionAtLeast(1, 3)),
      Environments.All,
      "SPV_KHR_vulkan_memory_model rev 4: \"This extension requires SPIR-V 1.3.\""
    )
  )

  private def l6MemoryOperands: Vec[Rule] = Vec(
    Rule(
      "OpLoad.MemoryAccess",
      Rule.Target.Operand("OpLoad", 3, "MemoryAccess", OperandQuantifier.Optional),
      Predicate.All(Vec(
        Predicate.MaskExcludes(MemoryAccess.MakePointerAvailable),
        Predicate.MaskedPointerStorageClass(
          2,
          MemoryAccess.NonPrivatePointer,
          Vec(
            StorageClass.Uniform,
            StorageClass.Workgroup,
            StorageClass.CrossWorkgroup,
            StorageClass.Generic,
            StorageClass.Image,
            StorageClass.StorageBuffer
          )
        )
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.2.25 Memory Operands: \"Requires NonPrivatePointer to also be set. Only valid with instructions writing memory.\""
    ),
    Rule(
      "OpStore.MemoryAccess",
      Rule.Target.Operand("OpStore", 2, "MemoryAccess", OperandQuantifier.Optional),
      Predicate.All(Vec(
        Predicate.MaskExcludes(MemoryAccess.MakePointerVisible),
        Predicate.MaskedPointerStorageClass(
          0,
          MemoryAccess.NonPrivatePointer,
          Vec(
            StorageClass.Uniform,
            StorageClass.Workgroup,
            StorageClass.CrossWorkgroup,
            StorageClass.Generic,
            StorageClass.Image,
            StorageClass.StorageBuffer
          )
        )
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.2.25 Memory Operands: \"Requires NonPrivatePointer to also be set. Only valid with instructions reading memory.\""
    )
  )

  private def l6AtomicStorageLoadStore: Vec[Rule] = Vec(
    Rule(
      "OpAtomicLoad.Pointer.storage",
      Rule.Target.Operand("OpAtomicLoad", 2, "Pointer", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.PointerStorageClass(Vec(
          StorageClass.Uniform,
          StorageClass.StorageBuffer,
          StorageClass.PhysicalStorageBuffer,
          StorageClass.Workgroup,
          StorageClass.CrossWorkgroup,
          StorageClass.Generic,
          StorageClass.AtomicCounter,
          StorageClass.Image,
          StorageClass.Function
        )),
        Predicate.Implies(
          Predicate.HasCapability(Capability.Shader.toLong),
          Predicate.PointerStorageClass(Vec(
            StorageClass.Uniform,
            StorageClass.StorageBuffer,
            StorageClass.PhysicalStorageBuffer,
            StorageClass.Workgroup,
            StorageClass.CrossWorkgroup,
            StorageClass.Generic,
            StorageClass.AtomicCounter,
            StorageClass.Image
          ))
        )
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 2.16.1 Universal Validation Rules: \"The pointers taken by atomic operation instructions must be a pointer into one of the following Storage Classes: Uniform when used with the BufferBlock Decoration StorageBuffer PhysicalStorageBuffer Workgroup CrossWorkgroup Generic AtomicCounter Image Function\""
    ),
    Rule(
      "OpAtomicStore.Pointer.storage",
      Rule.Target.Operand("OpAtomicStore", 0, "Pointer", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.PointerStorageClass(Vec(
          StorageClass.Uniform,
          StorageClass.StorageBuffer,
          StorageClass.PhysicalStorageBuffer,
          StorageClass.Workgroup,
          StorageClass.CrossWorkgroup,
          StorageClass.Generic,
          StorageClass.AtomicCounter,
          StorageClass.Image,
          StorageClass.Function
        )),
        Predicate.Implies(
          Predicate.HasCapability(Capability.Shader.toLong),
          Predicate.PointerStorageClass(Vec(
            StorageClass.Uniform,
            StorageClass.StorageBuffer,
            StorageClass.PhysicalStorageBuffer,
            StorageClass.Workgroup,
            StorageClass.CrossWorkgroup,
            StorageClass.Generic,
            StorageClass.AtomicCounter,
            StorageClass.Image
          ))
        )
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 2.16.1 Universal Validation Rules: \"The pointers taken by atomic operation instructions must be a pointer into one of the following Storage Classes: Uniform when used with the BufferBlock Decoration StorageBuffer PhysicalStorageBuffer Workgroup CrossWorkgroup Generic AtomicCounter Image Function\""
    )
  )

  private def l6AtomicStorageExchange: Vec[Rule] = Vec(
    Rule(
      "OpAtomicExchange.Pointer.storage",
      Rule.Target.Operand("OpAtomicExchange", 2, "Pointer", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.PointerStorageClass(Vec(
          StorageClass.Uniform,
          StorageClass.StorageBuffer,
          StorageClass.PhysicalStorageBuffer,
          StorageClass.Workgroup,
          StorageClass.CrossWorkgroup,
          StorageClass.Generic,
          StorageClass.AtomicCounter,
          StorageClass.Image,
          StorageClass.Function
        )),
        Predicate.Implies(
          Predicate.HasCapability(Capability.Shader.toLong),
          Predicate.PointerStorageClass(Vec(
            StorageClass.Uniform,
            StorageClass.StorageBuffer,
            StorageClass.PhysicalStorageBuffer,
            StorageClass.Workgroup,
            StorageClass.CrossWorkgroup,
            StorageClass.Generic,
            StorageClass.AtomicCounter,
            StorageClass.Image
          ))
        )
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 2.16.1 Universal Validation Rules: \"The pointers taken by atomic operation instructions must be a pointer into one of the following Storage Classes: Uniform when used with the BufferBlock Decoration StorageBuffer PhysicalStorageBuffer Workgroup CrossWorkgroup Generic AtomicCounter Image Function\""
    ),
    Rule(
      "OpAtomicCompareExchange.Pointer.storage",
      Rule.Target.Operand("OpAtomicCompareExchange", 2, "Pointer", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.PointerStorageClass(Vec(
          StorageClass.Uniform,
          StorageClass.StorageBuffer,
          StorageClass.PhysicalStorageBuffer,
          StorageClass.Workgroup,
          StorageClass.CrossWorkgroup,
          StorageClass.Generic,
          StorageClass.AtomicCounter,
          StorageClass.Image,
          StorageClass.Function
        )),
        Predicate.Implies(
          Predicate.HasCapability(Capability.Shader.toLong),
          Predicate.PointerStorageClass(Vec(
            StorageClass.Uniform,
            StorageClass.StorageBuffer,
            StorageClass.PhysicalStorageBuffer,
            StorageClass.Workgroup,
            StorageClass.CrossWorkgroup,
            StorageClass.Generic,
            StorageClass.AtomicCounter,
            StorageClass.Image
          ))
        )
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 2.16.1 Universal Validation Rules: \"The pointers taken by atomic operation instructions must be a pointer into one of the following Storage Classes: Uniform when used with the BufferBlock Decoration StorageBuffer PhysicalStorageBuffer Workgroup CrossWorkgroup Generic AtomicCounter Image Function\""
    ),
    Rule(
      "OpAtomicCompareExchangeWeak.Pointer.storage",
      Rule.Target.Operand("OpAtomicCompareExchangeWeak", 2, "Pointer", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.PointerStorageClass(Vec(
          StorageClass.Uniform,
          StorageClass.StorageBuffer,
          StorageClass.PhysicalStorageBuffer,
          StorageClass.Workgroup,
          StorageClass.CrossWorkgroup,
          StorageClass.Generic,
          StorageClass.AtomicCounter,
          StorageClass.Image,
          StorageClass.Function
        )),
        Predicate.Implies(
          Predicate.HasCapability(Capability.Shader.toLong),
          Predicate.PointerStorageClass(Vec(
            StorageClass.Uniform,
            StorageClass.StorageBuffer,
            StorageClass.PhysicalStorageBuffer,
            StorageClass.Workgroup,
            StorageClass.CrossWorkgroup,
            StorageClass.Generic,
            StorageClass.AtomicCounter,
            StorageClass.Image
          ))
        )
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 2.16.1 Universal Validation Rules: \"The pointers taken by atomic operation instructions must be a pointer into one of the following Storage Classes: Uniform when used with the BufferBlock Decoration StorageBuffer PhysicalStorageBuffer Workgroup CrossWorkgroup Generic AtomicCounter Image Function\""
    ),
    Rule(
      "OpAtomicIIncrement.Pointer.storage",
      Rule.Target.Operand("OpAtomicIIncrement", 2, "Pointer", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.PointerStorageClass(Vec(
          StorageClass.Uniform,
          StorageClass.StorageBuffer,
          StorageClass.PhysicalStorageBuffer,
          StorageClass.Workgroup,
          StorageClass.CrossWorkgroup,
          StorageClass.Generic,
          StorageClass.AtomicCounter,
          StorageClass.Image,
          StorageClass.Function
        )),
        Predicate.Implies(
          Predicate.HasCapability(Capability.Shader.toLong),
          Predicate.PointerStorageClass(Vec(
            StorageClass.Uniform,
            StorageClass.StorageBuffer,
            StorageClass.PhysicalStorageBuffer,
            StorageClass.Workgroup,
            StorageClass.CrossWorkgroup,
            StorageClass.Generic,
            StorageClass.AtomicCounter,
            StorageClass.Image
          ))
        )
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 2.16.1 Universal Validation Rules: \"The pointers taken by atomic operation instructions must be a pointer into one of the following Storage Classes: Uniform when used with the BufferBlock Decoration StorageBuffer PhysicalStorageBuffer Workgroup CrossWorkgroup Generic AtomicCounter Image Function\""
    ),
    Rule(
      "OpAtomicIDecrement.Pointer.storage",
      Rule.Target.Operand("OpAtomicIDecrement", 2, "Pointer", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.PointerStorageClass(Vec(
          StorageClass.Uniform,
          StorageClass.StorageBuffer,
          StorageClass.PhysicalStorageBuffer,
          StorageClass.Workgroup,
          StorageClass.CrossWorkgroup,
          StorageClass.Generic,
          StorageClass.AtomicCounter,
          StorageClass.Image,
          StorageClass.Function
        )),
        Predicate.Implies(
          Predicate.HasCapability(Capability.Shader.toLong),
          Predicate.PointerStorageClass(Vec(
            StorageClass.Uniform,
            StorageClass.StorageBuffer,
            StorageClass.PhysicalStorageBuffer,
            StorageClass.Workgroup,
            StorageClass.CrossWorkgroup,
            StorageClass.Generic,
            StorageClass.AtomicCounter,
            StorageClass.Image
          ))
        )
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 2.16.1 Universal Validation Rules: \"The pointers taken by atomic operation instructions must be a pointer into one of the following Storage Classes: Uniform when used with the BufferBlock Decoration StorageBuffer PhysicalStorageBuffer Workgroup CrossWorkgroup Generic AtomicCounter Image Function\""
    ),
    Rule(
      "OpAtomicIAdd.Pointer.storage",
      Rule.Target.Operand("OpAtomicIAdd", 2, "Pointer", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.PointerStorageClass(Vec(
          StorageClass.Uniform,
          StorageClass.StorageBuffer,
          StorageClass.PhysicalStorageBuffer,
          StorageClass.Workgroup,
          StorageClass.CrossWorkgroup,
          StorageClass.Generic,
          StorageClass.AtomicCounter,
          StorageClass.Image,
          StorageClass.Function
        )),
        Predicate.Implies(
          Predicate.HasCapability(Capability.Shader.toLong),
          Predicate.PointerStorageClass(Vec(
            StorageClass.Uniform,
            StorageClass.StorageBuffer,
            StorageClass.PhysicalStorageBuffer,
            StorageClass.Workgroup,
            StorageClass.CrossWorkgroup,
            StorageClass.Generic,
            StorageClass.AtomicCounter,
            StorageClass.Image
          ))
        )
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 2.16.1 Universal Validation Rules: \"The pointers taken by atomic operation instructions must be a pointer into one of the following Storage Classes: Uniform when used with the BufferBlock Decoration StorageBuffer PhysicalStorageBuffer Workgroup CrossWorkgroup Generic AtomicCounter Image Function\""
    ),
    Rule(
      "OpAtomicISub.Pointer.storage",
      Rule.Target.Operand("OpAtomicISub", 2, "Pointer", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.PointerStorageClass(Vec(
          StorageClass.Uniform,
          StorageClass.StorageBuffer,
          StorageClass.PhysicalStorageBuffer,
          StorageClass.Workgroup,
          StorageClass.CrossWorkgroup,
          StorageClass.Generic,
          StorageClass.AtomicCounter,
          StorageClass.Image,
          StorageClass.Function
        )),
        Predicate.Implies(
          Predicate.HasCapability(Capability.Shader.toLong),
          Predicate.PointerStorageClass(Vec(
            StorageClass.Uniform,
            StorageClass.StorageBuffer,
            StorageClass.PhysicalStorageBuffer,
            StorageClass.Workgroup,
            StorageClass.CrossWorkgroup,
            StorageClass.Generic,
            StorageClass.AtomicCounter,
            StorageClass.Image
          ))
        )
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 2.16.1 Universal Validation Rules: \"The pointers taken by atomic operation instructions must be a pointer into one of the following Storage Classes: Uniform when used with the BufferBlock Decoration StorageBuffer PhysicalStorageBuffer Workgroup CrossWorkgroup Generic AtomicCounter Image Function\""
    )
  )

  private def l6AtomicStorageBitwise: Vec[Rule] = Vec(
    Rule(
      "OpAtomicSMin.Pointer.storage",
      Rule.Target.Operand("OpAtomicSMin", 2, "Pointer", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.PointerStorageClass(Vec(
          StorageClass.Uniform,
          StorageClass.StorageBuffer,
          StorageClass.PhysicalStorageBuffer,
          StorageClass.Workgroup,
          StorageClass.CrossWorkgroup,
          StorageClass.Generic,
          StorageClass.AtomicCounter,
          StorageClass.Image,
          StorageClass.Function
        )),
        Predicate.Implies(
          Predicate.HasCapability(Capability.Shader.toLong),
          Predicate.PointerStorageClass(Vec(
            StorageClass.Uniform,
            StorageClass.StorageBuffer,
            StorageClass.PhysicalStorageBuffer,
            StorageClass.Workgroup,
            StorageClass.CrossWorkgroup,
            StorageClass.Generic,
            StorageClass.AtomicCounter,
            StorageClass.Image
          ))
        )
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 2.16.1 Universal Validation Rules: \"The pointers taken by atomic operation instructions must be a pointer into one of the following Storage Classes: Uniform when used with the BufferBlock Decoration StorageBuffer PhysicalStorageBuffer Workgroup CrossWorkgroup Generic AtomicCounter Image Function\""
    ),
    Rule(
      "OpAtomicUMin.Pointer.storage",
      Rule.Target.Operand("OpAtomicUMin", 2, "Pointer", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.PointerStorageClass(Vec(
          StorageClass.Uniform,
          StorageClass.StorageBuffer,
          StorageClass.PhysicalStorageBuffer,
          StorageClass.Workgroup,
          StorageClass.CrossWorkgroup,
          StorageClass.Generic,
          StorageClass.AtomicCounter,
          StorageClass.Image,
          StorageClass.Function
        )),
        Predicate.Implies(
          Predicate.HasCapability(Capability.Shader.toLong),
          Predicate.PointerStorageClass(Vec(
            StorageClass.Uniform,
            StorageClass.StorageBuffer,
            StorageClass.PhysicalStorageBuffer,
            StorageClass.Workgroup,
            StorageClass.CrossWorkgroup,
            StorageClass.Generic,
            StorageClass.AtomicCounter,
            StorageClass.Image
          ))
        )
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 2.16.1 Universal Validation Rules: \"The pointers taken by atomic operation instructions must be a pointer into one of the following Storage Classes: Uniform when used with the BufferBlock Decoration StorageBuffer PhysicalStorageBuffer Workgroup CrossWorkgroup Generic AtomicCounter Image Function\""
    ),
    Rule(
      "OpAtomicSMax.Pointer.storage",
      Rule.Target.Operand("OpAtomicSMax", 2, "Pointer", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.PointerStorageClass(Vec(
          StorageClass.Uniform,
          StorageClass.StorageBuffer,
          StorageClass.PhysicalStorageBuffer,
          StorageClass.Workgroup,
          StorageClass.CrossWorkgroup,
          StorageClass.Generic,
          StorageClass.AtomicCounter,
          StorageClass.Image,
          StorageClass.Function
        )),
        Predicate.Implies(
          Predicate.HasCapability(Capability.Shader.toLong),
          Predicate.PointerStorageClass(Vec(
            StorageClass.Uniform,
            StorageClass.StorageBuffer,
            StorageClass.PhysicalStorageBuffer,
            StorageClass.Workgroup,
            StorageClass.CrossWorkgroup,
            StorageClass.Generic,
            StorageClass.AtomicCounter,
            StorageClass.Image
          ))
        )
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 2.16.1 Universal Validation Rules: \"The pointers taken by atomic operation instructions must be a pointer into one of the following Storage Classes: Uniform when used with the BufferBlock Decoration StorageBuffer PhysicalStorageBuffer Workgroup CrossWorkgroup Generic AtomicCounter Image Function\""
    ),
    Rule(
      "OpAtomicUMax.Pointer.storage",
      Rule.Target.Operand("OpAtomicUMax", 2, "Pointer", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.PointerStorageClass(Vec(
          StorageClass.Uniform,
          StorageClass.StorageBuffer,
          StorageClass.PhysicalStorageBuffer,
          StorageClass.Workgroup,
          StorageClass.CrossWorkgroup,
          StorageClass.Generic,
          StorageClass.AtomicCounter,
          StorageClass.Image,
          StorageClass.Function
        )),
        Predicate.Implies(
          Predicate.HasCapability(Capability.Shader.toLong),
          Predicate.PointerStorageClass(Vec(
            StorageClass.Uniform,
            StorageClass.StorageBuffer,
            StorageClass.PhysicalStorageBuffer,
            StorageClass.Workgroup,
            StorageClass.CrossWorkgroup,
            StorageClass.Generic,
            StorageClass.AtomicCounter,
            StorageClass.Image
          ))
        )
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 2.16.1 Universal Validation Rules: \"The pointers taken by atomic operation instructions must be a pointer into one of the following Storage Classes: Uniform when used with the BufferBlock Decoration StorageBuffer PhysicalStorageBuffer Workgroup CrossWorkgroup Generic AtomicCounter Image Function\""
    ),
    Rule(
      "OpAtomicAnd.Pointer.storage",
      Rule.Target.Operand("OpAtomicAnd", 2, "Pointer", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.PointerStorageClass(Vec(
          StorageClass.Uniform,
          StorageClass.StorageBuffer,
          StorageClass.PhysicalStorageBuffer,
          StorageClass.Workgroup,
          StorageClass.CrossWorkgroup,
          StorageClass.Generic,
          StorageClass.AtomicCounter,
          StorageClass.Image,
          StorageClass.Function
        )),
        Predicate.Implies(
          Predicate.HasCapability(Capability.Shader.toLong),
          Predicate.PointerStorageClass(Vec(
            StorageClass.Uniform,
            StorageClass.StorageBuffer,
            StorageClass.PhysicalStorageBuffer,
            StorageClass.Workgroup,
            StorageClass.CrossWorkgroup,
            StorageClass.Generic,
            StorageClass.AtomicCounter,
            StorageClass.Image
          ))
        )
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 2.16.1 Universal Validation Rules: \"The pointers taken by atomic operation instructions must be a pointer into one of the following Storage Classes: Uniform when used with the BufferBlock Decoration StorageBuffer PhysicalStorageBuffer Workgroup CrossWorkgroup Generic AtomicCounter Image Function\""
    ),
    Rule(
      "OpAtomicOr.Pointer.storage",
      Rule.Target.Operand("OpAtomicOr", 2, "Pointer", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.PointerStorageClass(Vec(
          StorageClass.Uniform,
          StorageClass.StorageBuffer,
          StorageClass.PhysicalStorageBuffer,
          StorageClass.Workgroup,
          StorageClass.CrossWorkgroup,
          StorageClass.Generic,
          StorageClass.AtomicCounter,
          StorageClass.Image,
          StorageClass.Function
        )),
        Predicate.Implies(
          Predicate.HasCapability(Capability.Shader.toLong),
          Predicate.PointerStorageClass(Vec(
            StorageClass.Uniform,
            StorageClass.StorageBuffer,
            StorageClass.PhysicalStorageBuffer,
            StorageClass.Workgroup,
            StorageClass.CrossWorkgroup,
            StorageClass.Generic,
            StorageClass.AtomicCounter,
            StorageClass.Image
          ))
        )
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 2.16.1 Universal Validation Rules: \"The pointers taken by atomic operation instructions must be a pointer into one of the following Storage Classes: Uniform when used with the BufferBlock Decoration StorageBuffer PhysicalStorageBuffer Workgroup CrossWorkgroup Generic AtomicCounter Image Function\""
    ),
    Rule(
      "OpAtomicXor.Pointer.storage",
      Rule.Target.Operand("OpAtomicXor", 2, "Pointer", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.PointerStorageClass(Vec(
          StorageClass.Uniform,
          StorageClass.StorageBuffer,
          StorageClass.PhysicalStorageBuffer,
          StorageClass.Workgroup,
          StorageClass.CrossWorkgroup,
          StorageClass.Generic,
          StorageClass.AtomicCounter,
          StorageClass.Image,
          StorageClass.Function
        )),
        Predicate.Implies(
          Predicate.HasCapability(Capability.Shader.toLong),
          Predicate.PointerStorageClass(Vec(
            StorageClass.Uniform,
            StorageClass.StorageBuffer,
            StorageClass.PhysicalStorageBuffer,
            StorageClass.Workgroup,
            StorageClass.CrossWorkgroup,
            StorageClass.Generic,
            StorageClass.AtomicCounter,
            StorageClass.Image
          ))
        )
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 2.16.1 Universal Validation Rules: \"The pointers taken by atomic operation instructions must be a pointer into one of the following Storage Classes: Uniform when used with the BufferBlock Decoration StorageBuffer PhysicalStorageBuffer Workgroup CrossWorkgroup Generic AtomicCounter Image Function\""
    )
  )

  private def l6AtomicStorageFlags: Vec[Rule] = Vec(
    Rule(
      "OpAtomicFlagTestAndSet.Pointer.storage",
      Rule.Target.Operand("OpAtomicFlagTestAndSet", 2, "Pointer", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.PointerStorageClass(Vec(
          StorageClass.Uniform,
          StorageClass.StorageBuffer,
          StorageClass.PhysicalStorageBuffer,
          StorageClass.Workgroup,
          StorageClass.CrossWorkgroup,
          StorageClass.Generic,
          StorageClass.AtomicCounter,
          StorageClass.Image,
          StorageClass.Function
        )),
        Predicate.Implies(
          Predicate.HasCapability(Capability.Shader.toLong),
          Predicate.PointerStorageClass(Vec(
            StorageClass.Uniform,
            StorageClass.StorageBuffer,
            StorageClass.PhysicalStorageBuffer,
            StorageClass.Workgroup,
            StorageClass.CrossWorkgroup,
            StorageClass.Generic,
            StorageClass.AtomicCounter,
            StorageClass.Image
          ))
        )
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 2.16.1 Universal Validation Rules: \"The pointers taken by atomic operation instructions must be a pointer into one of the following Storage Classes: Uniform when used with the BufferBlock Decoration StorageBuffer PhysicalStorageBuffer Workgroup CrossWorkgroup Generic AtomicCounter Image Function\""
    ),
    Rule(
      "OpAtomicFlagClear.Pointer.storage",
      Rule.Target.Operand("OpAtomicFlagClear", 0, "Pointer", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.PointerStorageClass(Vec(
          StorageClass.Uniform,
          StorageClass.StorageBuffer,
          StorageClass.PhysicalStorageBuffer,
          StorageClass.Workgroup,
          StorageClass.CrossWorkgroup,
          StorageClass.Generic,
          StorageClass.AtomicCounter,
          StorageClass.Image,
          StorageClass.Function
        )),
        Predicate.Implies(
          Predicate.HasCapability(Capability.Shader.toLong),
          Predicate.PointerStorageClass(Vec(
            StorageClass.Uniform,
            StorageClass.StorageBuffer,
            StorageClass.PhysicalStorageBuffer,
            StorageClass.Workgroup,
            StorageClass.CrossWorkgroup,
            StorageClass.Generic,
            StorageClass.AtomicCounter,
            StorageClass.Image
          ))
        )
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 2.16.1 Universal Validation Rules: \"The pointers taken by atomic operation instructions must be a pointer into one of the following Storage Classes: Uniform when used with the BufferBlock Decoration StorageBuffer PhysicalStorageBuffer Workgroup CrossWorkgroup Generic AtomicCounter Image Function\""
    )
  )

  private def l6AtomicStorageFloat: Vec[Rule] = Vec(
    Rule(
      "OpAtomicFMinEXT.Pointer.storage",
      Rule.Target.Operand("OpAtomicFMinEXT", 2, "Pointer", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.PointerStorageClass(Vec(
          StorageClass.Uniform,
          StorageClass.StorageBuffer,
          StorageClass.PhysicalStorageBuffer,
          StorageClass.Workgroup,
          StorageClass.CrossWorkgroup,
          StorageClass.Generic,
          StorageClass.AtomicCounter,
          StorageClass.Image,
          StorageClass.Function
        )),
        Predicate.Implies(
          Predicate.HasCapability(Capability.Shader.toLong),
          Predicate.PointerStorageClass(Vec(
            StorageClass.Uniform,
            StorageClass.StorageBuffer,
            StorageClass.PhysicalStorageBuffer,
            StorageClass.Workgroup,
            StorageClass.CrossWorkgroup,
            StorageClass.Generic,
            StorageClass.AtomicCounter,
            StorageClass.Image
          ))
        )
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 2.16.1 Universal Validation Rules: \"The pointers taken by atomic operation instructions must be a pointer into one of the following Storage Classes: Uniform when used with the BufferBlock Decoration StorageBuffer PhysicalStorageBuffer Workgroup CrossWorkgroup Generic AtomicCounter Image Function\""
    ),
    Rule(
      "OpAtomicFMaxEXT.Pointer.storage",
      Rule.Target.Operand("OpAtomicFMaxEXT", 2, "Pointer", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.PointerStorageClass(Vec(
          StorageClass.Uniform,
          StorageClass.StorageBuffer,
          StorageClass.PhysicalStorageBuffer,
          StorageClass.Workgroup,
          StorageClass.CrossWorkgroup,
          StorageClass.Generic,
          StorageClass.AtomicCounter,
          StorageClass.Image,
          StorageClass.Function
        )),
        Predicate.Implies(
          Predicate.HasCapability(Capability.Shader.toLong),
          Predicate.PointerStorageClass(Vec(
            StorageClass.Uniform,
            StorageClass.StorageBuffer,
            StorageClass.PhysicalStorageBuffer,
            StorageClass.Workgroup,
            StorageClass.CrossWorkgroup,
            StorageClass.Generic,
            StorageClass.AtomicCounter,
            StorageClass.Image
          ))
        )
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 2.16.1 Universal Validation Rules: \"The pointers taken by atomic operation instructions must be a pointer into one of the following Storage Classes: Uniform when used with the BufferBlock Decoration StorageBuffer PhysicalStorageBuffer Workgroup CrossWorkgroup Generic AtomicCounter Image Function\""
    ),
    Rule(
      "OpAtomicFAddEXT.Pointer.storage",
      Rule.Target.Operand("OpAtomicFAddEXT", 2, "Pointer", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.PointerStorageClass(Vec(
          StorageClass.Uniform,
          StorageClass.StorageBuffer,
          StorageClass.PhysicalStorageBuffer,
          StorageClass.Workgroup,
          StorageClass.CrossWorkgroup,
          StorageClass.Generic,
          StorageClass.AtomicCounter,
          StorageClass.Image,
          StorageClass.Function
        )),
        Predicate.Implies(
          Predicate.HasCapability(Capability.Shader.toLong),
          Predicate.PointerStorageClass(Vec(
            StorageClass.Uniform,
            StorageClass.StorageBuffer,
            StorageClass.PhysicalStorageBuffer,
            StorageClass.Workgroup,
            StorageClass.CrossWorkgroup,
            StorageClass.Generic,
            StorageClass.AtomicCounter,
            StorageClass.Image
          ))
        )
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 2.16.1 Universal Validation Rules: \"The pointers taken by atomic operation instructions must be a pointer into one of the following Storage Classes: Uniform when used with the BufferBlock Decoration StorageBuffer PhysicalStorageBuffer Workgroup CrossWorkgroup Generic AtomicCounter Image Function\""
    )
  )

  private def l6Decorations: Vec[Rule] = Vec(
    Rule(
      "OpDecorate.Decoration",
      Rule.Target.Operand("OpDecorate", 1, "Decoration", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.DecorationIs(Vec(Decoration.Coherent, Decoration.Volatile)),
        Predicate.Not(Predicate.MemoryModelIs(Vec(MemoryModel.Vulkan)))
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.2.19 Decoration: \"Coherent is not allowed if the declared memory model is Vulkan.\""
    ),
    Rule(
      "OpMemberDecorate.Decoration",
      Rule.Target.Operand("OpMemberDecorate", 2, "Decoration", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.DecorationIs(Vec(Decoration.Coherent, Decoration.Volatile)),
        Predicate.Not(Predicate.MemoryModelIs(Vec(MemoryModel.Vulkan)))
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.2.19 Decoration: \"Coherent is not allowed if the declared memory model is Vulkan.\""
    )
  )

  private def l6ExecutionScope_0: Vec[Rule] = Vec(
    Rule(
      "OpGroupNonUniformElect.Execution",
      Rule.Target.Operand("OpGroupNonUniformElect", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformElect: \"Execution is the scope defining the scope restricted tangle affected by this command. It must be Subgroup.\""
    ),
    Rule(
      "OpGroupNonUniformAll.Execution",
      Rule.Target.Operand("OpGroupNonUniformAll", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformAll: \"Execution is the scope defining the scope restricted tangle affected by this command. It must be Subgroup.\""
    ),
    Rule(
      "OpGroupNonUniformAny.Execution",
      Rule.Target.Operand("OpGroupNonUniformAny", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformAny: \"Execution is the scope defining the scope restricted tangle affected by this command. It must be Subgroup.\""
    ),
    Rule(
      "OpGroupNonUniformAllEqual.Execution",
      Rule.Target.Operand("OpGroupNonUniformAllEqual", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformAllEqual: \"Execution is the scope defining the scope restricted tangle affected by this command. It must be Subgroup.\""
    ),
    Rule(
      "OpGroupNonUniformBroadcast.Execution",
      Rule.Target.Operand("OpGroupNonUniformBroadcast", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBroadcast: \"Execution is the scope defining the scope restricted tangle affected by this command. It must be Subgroup.\""
    ),
    Rule(
      "OpGroupNonUniformBroadcastFirst.Execution",
      Rule.Target.Operand("OpGroupNonUniformBroadcastFirst", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBroadcastFirst: \"Execution is the scope defining the scope restricted tangle affected by this command. It must be Subgroup.\""
    ),
    Rule(
      "OpGroupNonUniformBallot.Execution",
      Rule.Target.Operand("OpGroupNonUniformBallot", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBallot: \"Execution is the scope defining the scope restricted tangle affected by this command. It must be Subgroup.\""
    ),
    Rule(
      "OpGroupNonUniformInverseBallot.Execution",
      Rule.Target.Operand("OpGroupNonUniformInverseBallot", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformInverseBallot: \"Execution is the scope defining the scope restricted tangle affected by this command. It must be Subgroup.\""
    ),
    Rule(
      "OpGroupNonUniformBallotBitExtract.Execution",
      Rule.Target.Operand("OpGroupNonUniformBallotBitExtract", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBallotBitExtract: \"Execution is the scope defining the scope restricted tangle affected by this command. It must be Subgroup.\""
    ),
    Rule(
      "OpGroupNonUniformBallotBitCount.Execution",
      Rule.Target.Operand("OpGroupNonUniformBallotBitCount", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBallotBitCount: \"Execution is the scope defining the scope restricted tangle affected by this command. It must be Subgroup.\""
    ),
    Rule(
      "OpGroupNonUniformBallotFindLSB.Execution",
      Rule.Target.Operand("OpGroupNonUniformBallotFindLSB", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBallotFindLSB: \"Execution is the scope defining the scope restricted tangle affected by this command. It must be Subgroup.\""
    ),
    Rule(
      "OpGroupNonUniformBallotFindMSB.Execution",
      Rule.Target.Operand("OpGroupNonUniformBallotFindMSB", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBallotFindMSB: \"Execution is the scope defining the scope restricted tangle affected by this command. It must be Subgroup.\""
    ),
    Rule(
      "OpGroupNonUniformShuffle.Execution",
      Rule.Target.Operand("OpGroupNonUniformShuffle", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformShuffle: \"Execution is the scope defining the scope restricted tangle affected by this command. It must be Subgroup.\""
    ),
    Rule(
      "OpGroupNonUniformShuffleXor.Execution",
      Rule.Target.Operand("OpGroupNonUniformShuffleXor", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformShuffleXor: \"Execution is the scope defining the scope restricted tangle affected by this command. It must be Subgroup.\""
    ),
    Rule(
      "OpGroupNonUniformShuffleUp.Execution",
      Rule.Target.Operand("OpGroupNonUniformShuffleUp", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformShuffleUp: \"Execution is the scope defining the scope restricted tangle affected by this command. It must be Subgroup.\""
    ),
    Rule(
      "OpGroupNonUniformShuffleDown.Execution",
      Rule.Target.Operand("OpGroupNonUniformShuffleDown", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformShuffleDown: \"Execution is the scope defining the scope restricted tangle affected by this command. It must be Subgroup.\""
    )
  )

  private def l6ExecutionScope_1: Vec[Rule] = Vec(
    Rule(
      "OpGroupNonUniformIAdd.Execution",
      Rule.Target.Operand("OpGroupNonUniformIAdd", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformIAdd: \"Execution is the scope defining the scope restricted tangle affected by this command. It must be Subgroup.\""
    ),
    Rule(
      "OpGroupNonUniformFAdd.Execution",
      Rule.Target.Operand("OpGroupNonUniformFAdd", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformFAdd: \"Execution is the scope defining the scope restricted tangle affected by this command. It must be Subgroup.\""
    ),
    Rule(
      "OpGroupNonUniformIMul.Execution",
      Rule.Target.Operand("OpGroupNonUniformIMul", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformIMul: \"Execution is the scope defining the scope restricted tangle affected by this command. It must be Subgroup.\""
    ),
    Rule(
      "OpGroupNonUniformFMul.Execution",
      Rule.Target.Operand("OpGroupNonUniformFMul", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformFMul: \"Execution is the scope defining the scope restricted tangle affected by this command. It must be Subgroup.\""
    ),
    Rule(
      "OpGroupNonUniformSMin.Execution",
      Rule.Target.Operand("OpGroupNonUniformSMin", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformSMin: \"Execution is the scope defining the scope restricted tangle affected by this command. It must be Subgroup.\""
    ),
    Rule(
      "OpGroupNonUniformUMin.Execution",
      Rule.Target.Operand("OpGroupNonUniformUMin", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformUMin: \"Execution is the scope defining the scope restricted tangle affected by this command. It must be Subgroup.\""
    ),
    Rule(
      "OpGroupNonUniformFMin.Execution",
      Rule.Target.Operand("OpGroupNonUniformFMin", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformFMin: \"Execution is the scope defining the scope restricted tangle affected by this command. It must be Subgroup.\""
    ),
    Rule(
      "OpGroupNonUniformSMax.Execution",
      Rule.Target.Operand("OpGroupNonUniformSMax", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformSMax: \"Execution is the scope defining the scope restricted tangle affected by this command. It must be Subgroup.\""
    ),
    Rule(
      "OpGroupNonUniformUMax.Execution",
      Rule.Target.Operand("OpGroupNonUniformUMax", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformUMax: \"Execution is the scope defining the scope restricted tangle affected by this command. It must be Subgroup.\""
    ),
    Rule(
      "OpGroupNonUniformFMax.Execution",
      Rule.Target.Operand("OpGroupNonUniformFMax", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformFMax: \"Execution is the scope defining the scope restricted tangle affected by this command. It must be Subgroup.\""
    ),
    Rule(
      "OpGroupNonUniformBitwiseAnd.Execution",
      Rule.Target.Operand("OpGroupNonUniformBitwiseAnd", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBitwiseAnd: \"Execution is the scope defining the scope restricted tangle affected by this command. It must be Subgroup.\""
    ),
    Rule(
      "OpGroupNonUniformBitwiseOr.Execution",
      Rule.Target.Operand("OpGroupNonUniformBitwiseOr", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBitwiseOr: \"Execution is the scope defining the scope restricted tangle affected by this command. It must be Subgroup.\""
    ),
    Rule(
      "OpGroupNonUniformBitwiseXor.Execution",
      Rule.Target.Operand("OpGroupNonUniformBitwiseXor", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformBitwiseXor: \"Execution is the scope defining the scope restricted tangle affected by this command. It must be Subgroup.\""
    ),
    Rule(
      "OpGroupNonUniformLogicalAnd.Execution",
      Rule.Target.Operand("OpGroupNonUniformLogicalAnd", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformLogicalAnd: \"Execution is the scope defining the scope restricted tangle affected by this command. It must be Subgroup.\""
    ),
    Rule(
      "OpGroupNonUniformLogicalOr.Execution",
      Rule.Target.Operand("OpGroupNonUniformLogicalOr", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformLogicalOr: \"Execution is the scope defining the scope restricted tangle affected by this command. It must be Subgroup.\""
    ),
    Rule(
      "OpGroupNonUniformLogicalXor.Execution",
      Rule.Target.Operand("OpGroupNonUniformLogicalXor", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformLogicalXor: \"Execution is the scope defining the scope restricted tangle affected by this command. It must be Subgroup.\""
    )
  )

  private def l6QuadExecutionScope: Vec[Rule] = Vec(
    Rule(
      "OpGroupNonUniformQuadBroadcast.Execution",
      Rule.Target.Operand("OpGroupNonUniformQuadBroadcast", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformQuadBroadcast: \"Execution is a Scope, but has no effect on the behavior of this instruction. It must be Subgroup.\""
    ),
    Rule(
      "OpGroupNonUniformQuadSwap.Execution",
      Rule.Target.Operand("OpGroupNonUniformQuadSwap", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpGroupNonUniformQuadSwap: \"Execution is a Scope, but has no effect on the behavior of this instruction. It must be Subgroup.\""
    )
  )

  private def l6RotateExecutionScope: Vec[Rule] = Vec(
    Rule(
      "OpGroupNonUniformRotateKHR.Execution",
      Rule.Target.Operand("OpGroupNonUniformRotateKHR", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Subgroup, Scope.Workgroup)),
      Environments.All,
      "SPV_KHR_subgroup_rotate: \"Execution is a Scope. It must be either Workgroup or Subgroup.\""
    )
  )

  private def l2RelationalInteger_0: Vec[Rule] = Vec(
    Rule(
      "OpIEqual.IdResultType",
      Rule.Target.Operand("OpIEqual", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool, TypeClass.VectorOf(TypeClass.Bool))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpIEqual: \"Result Type must be a scalar or vector of Boolean type.\""
    ),
    Rule(
      "OpIEqual.Operand1",
      Rule.Target.Operand("OpIEqual", 2, "Operand 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpIEqual: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same component width, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpIEqual.Operand2",
      Rule.Target.Operand("OpIEqual", 3, "Operand 2", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpIEqual: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same component width, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpINotEqual.IdResultType",
      Rule.Target.Operand("OpINotEqual", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool, TypeClass.VectorOf(TypeClass.Bool))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpINotEqual: \"Result Type must be a scalar or vector of Boolean type.\""
    ),
    Rule(
      "OpINotEqual.Operand1",
      Rule.Target.Operand("OpINotEqual", 2, "Operand 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpINotEqual: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same component width, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpINotEqual.Operand2",
      Rule.Target.Operand("OpINotEqual", 3, "Operand 2", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpINotEqual: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same component width, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpUGreaterThan.IdResultType",
      Rule.Target.Operand("OpUGreaterThan", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool, TypeClass.VectorOf(TypeClass.Bool))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpUGreaterThan: \"Result Type must be a scalar or vector of Boolean type.\""
    ),
    Rule(
      "OpUGreaterThan.Operand1",
      Rule.Target.Operand("OpUGreaterThan", 2, "Operand 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpUGreaterThan: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same component width, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpUGreaterThan.Operand2",
      Rule.Target.Operand("OpUGreaterThan", 3, "Operand 2", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpUGreaterThan: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same component width, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpUGreaterThanEqual.IdResultType",
      Rule.Target.Operand("OpUGreaterThanEqual", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool, TypeClass.VectorOf(TypeClass.Bool))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpUGreaterThanEqual: \"Result Type must be a scalar or vector of Boolean type.\""
    ),
    Rule(
      "OpUGreaterThanEqual.Operand1",
      Rule.Target.Operand("OpUGreaterThanEqual", 2, "Operand 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpUGreaterThanEqual: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same component width, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpUGreaterThanEqual.Operand2",
      Rule.Target.Operand("OpUGreaterThanEqual", 3, "Operand 2", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpUGreaterThanEqual: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same component width, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpULessThan.IdResultType",
      Rule.Target.Operand("OpULessThan", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool, TypeClass.VectorOf(TypeClass.Bool))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpULessThan: \"Result Type must be a scalar or vector of Boolean type.\""
    ),
    Rule(
      "OpULessThan.Operand1",
      Rule.Target.Operand("OpULessThan", 2, "Operand 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpULessThan: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same component width, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpULessThan.Operand2",
      Rule.Target.Operand("OpULessThan", 3, "Operand 2", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpULessThan: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same component width, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpULessThanEqual.IdResultType",
      Rule.Target.Operand("OpULessThanEqual", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool, TypeClass.VectorOf(TypeClass.Bool))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpULessThanEqual: \"Result Type must be a scalar or vector of Boolean type.\""
    )
  )

  private def l2RelationalInteger_1: Vec[Rule] = Vec(
    Rule(
      "OpULessThanEqual.Operand1",
      Rule.Target.Operand("OpULessThanEqual", 2, "Operand 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpULessThanEqual: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same component width, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpULessThanEqual.Operand2",
      Rule.Target.Operand("OpULessThanEqual", 3, "Operand 2", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpULessThanEqual: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same component width, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpSGreaterThan.IdResultType",
      Rule.Target.Operand("OpSGreaterThan", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool, TypeClass.VectorOf(TypeClass.Bool))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpSGreaterThan: \"Result Type must be a scalar or vector of Boolean type.\""
    ),
    Rule(
      "OpSGreaterThan.Operand1",
      Rule.Target.Operand("OpSGreaterThan", 2, "Operand 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpSGreaterThan: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same component width, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpSGreaterThan.Operand2",
      Rule.Target.Operand("OpSGreaterThan", 3, "Operand 2", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpSGreaterThan: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same component width, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpSGreaterThanEqual.IdResultType",
      Rule.Target.Operand("OpSGreaterThanEqual", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool, TypeClass.VectorOf(TypeClass.Bool))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpSGreaterThanEqual: \"Result Type must be a scalar or vector of Boolean type.\""
    ),
    Rule(
      "OpSGreaterThanEqual.Operand1",
      Rule.Target.Operand("OpSGreaterThanEqual", 2, "Operand 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpSGreaterThanEqual: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same component width, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpSGreaterThanEqual.Operand2",
      Rule.Target.Operand("OpSGreaterThanEqual", 3, "Operand 2", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpSGreaterThanEqual: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same component width, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpSLessThan.IdResultType",
      Rule.Target.Operand("OpSLessThan", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool, TypeClass.VectorOf(TypeClass.Bool))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpSLessThan: \"Result Type must be a scalar or vector of Boolean type.\""
    ),
    Rule(
      "OpSLessThan.Operand1",
      Rule.Target.Operand("OpSLessThan", 2, "Operand 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpSLessThan: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same component width, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpSLessThan.Operand2",
      Rule.Target.Operand("OpSLessThan", 3, "Operand 2", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpSLessThan: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same component width, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpSLessThanEqual.IdResultType",
      Rule.Target.Operand("OpSLessThanEqual", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool, TypeClass.VectorOf(TypeClass.Bool))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpSLessThanEqual: \"Result Type must be a scalar or vector of Boolean type.\""
    ),
    Rule(
      "OpSLessThanEqual.Operand1",
      Rule.Target.Operand("OpSLessThanEqual", 2, "Operand 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpSLessThanEqual: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same component width, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpSLessThanEqual.Operand2",
      Rule.Target.Operand("OpSLessThanEqual", 3, "Operand 2", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpSLessThanEqual: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same component width, and they must have the same number of components as Result Type.\""
    )
  )

  private def l2RelationalFloating_0: Vec[Rule] = Vec(
    Rule(
      "OpFOrdEqual.IdResultType",
      Rule.Target.Operand("OpFOrdEqual", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool, TypeClass.VectorOf(TypeClass.Bool))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFOrdEqual: \"Result Type must be a scalar or vector of Boolean type.\""
    ),
    Rule(
      "OpFOrdEqual.Operand1",
      Rule.Target.Operand("OpFOrdEqual", 2, "Operand 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFOrdEqual: \"The type of Operand 1 and Operand 2 must be a scalar or vector of floating-point type. They must have the same type, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpFOrdEqual.Operand2",
      Rule.Target.Operand("OpFOrdEqual", 3, "Operand 2", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.Type, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFOrdEqual: \"The type of Operand 1 and Operand 2 must be a scalar or vector of floating-point type. They must have the same type, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpFUnordEqual.IdResultType",
      Rule.Target.Operand("OpFUnordEqual", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool, TypeClass.VectorOf(TypeClass.Bool))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFUnordEqual: \"Result Type must be a scalar or vector of Boolean type.\""
    ),
    Rule(
      "OpFUnordEqual.Operand1",
      Rule.Target.Operand("OpFUnordEqual", 2, "Operand 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFUnordEqual: \"The type of Operand 1 and Operand 2 must be a scalar or vector of floating-point type. They must have the same type, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpFUnordEqual.Operand2",
      Rule.Target.Operand("OpFUnordEqual", 3, "Operand 2", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.Type, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFUnordEqual: \"The type of Operand 1 and Operand 2 must be a scalar or vector of floating-point type. They must have the same type, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpFOrdNotEqual.IdResultType",
      Rule.Target.Operand("OpFOrdNotEqual", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool, TypeClass.VectorOf(TypeClass.Bool))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFOrdNotEqual: \"Result Type must be a scalar or vector of Boolean type.\""
    ),
    Rule(
      "OpFOrdNotEqual.Operand1",
      Rule.Target.Operand("OpFOrdNotEqual", 2, "Operand 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFOrdNotEqual: \"The type of Operand 1 and Operand 2 must be a scalar or vector of floating-point type. They must have the same type, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpFOrdNotEqual.Operand2",
      Rule.Target.Operand("OpFOrdNotEqual", 3, "Operand 2", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.Type, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFOrdNotEqual: \"The type of Operand 1 and Operand 2 must be a scalar or vector of floating-point type. They must have the same type, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpFUnordNotEqual.IdResultType",
      Rule.Target.Operand("OpFUnordNotEqual", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool, TypeClass.VectorOf(TypeClass.Bool))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFUnordNotEqual: \"Result Type must be a scalar or vector of Boolean type.\""
    ),
    Rule(
      "OpFUnordNotEqual.Operand1",
      Rule.Target.Operand("OpFUnordNotEqual", 2, "Operand 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFUnordNotEqual: \"The type of Operand 1 and Operand 2 must be a scalar or vector of floating-point type. They must have the same type, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpFUnordNotEqual.Operand2",
      Rule.Target.Operand("OpFUnordNotEqual", 3, "Operand 2", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.Type, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFUnordNotEqual: \"The type of Operand 1 and Operand 2 must be a scalar or vector of floating-point type. They must have the same type, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpFOrdLessThan.IdResultType",
      Rule.Target.Operand("OpFOrdLessThan", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool, TypeClass.VectorOf(TypeClass.Bool))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFOrdLessThan: \"Result Type must be a scalar or vector of Boolean type.\""
    ),
    Rule(
      "OpFOrdLessThan.Operand1",
      Rule.Target.Operand("OpFOrdLessThan", 2, "Operand 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFOrdLessThan: \"The type of Operand 1 and Operand 2 must be a scalar or vector of floating-point type. They must have the same type, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpFOrdLessThan.Operand2",
      Rule.Target.Operand("OpFOrdLessThan", 3, "Operand 2", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.Type, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFOrdLessThan: \"The type of Operand 1 and Operand 2 must be a scalar or vector of floating-point type. They must have the same type, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpFUnordLessThan.IdResultType",
      Rule.Target.Operand("OpFUnordLessThan", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool, TypeClass.VectorOf(TypeClass.Bool))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFUnordLessThan: \"Result Type must be a scalar or vector of Boolean type.\""
    )
  )

  private def l2RelationalFloating_1: Vec[Rule] = Vec(
    Rule(
      "OpFUnordLessThan.Operand1",
      Rule.Target.Operand("OpFUnordLessThan", 2, "Operand 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFUnordLessThan: \"The type of Operand 1 and Operand 2 must be a scalar or vector of floating-point type. They must have the same type, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpFUnordLessThan.Operand2",
      Rule.Target.Operand("OpFUnordLessThan", 3, "Operand 2", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.Type, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFUnordLessThan: \"The type of Operand 1 and Operand 2 must be a scalar or vector of floating-point type. They must have the same type, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpFOrdGreaterThan.IdResultType",
      Rule.Target.Operand("OpFOrdGreaterThan", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool, TypeClass.VectorOf(TypeClass.Bool))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFOrdGreaterThan: \"Result Type must be a scalar or vector of Boolean type.\""
    ),
    Rule(
      "OpFOrdGreaterThan.Operand1",
      Rule.Target.Operand("OpFOrdGreaterThan", 2, "Operand 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFOrdGreaterThan: \"The type of Operand 1 and Operand 2 must be a scalar or vector of floating-point type. They must have the same type, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpFOrdGreaterThan.Operand2",
      Rule.Target.Operand("OpFOrdGreaterThan", 3, "Operand 2", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.Type, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFOrdGreaterThan: \"The type of Operand 1 and Operand 2 must be a scalar or vector of floating-point type. They must have the same type, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpFUnordGreaterThan.IdResultType",
      Rule.Target.Operand("OpFUnordGreaterThan", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool, TypeClass.VectorOf(TypeClass.Bool))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFUnordGreaterThan: \"Result Type must be a scalar or vector of Boolean type.\""
    ),
    Rule(
      "OpFUnordGreaterThan.Operand1",
      Rule.Target.Operand("OpFUnordGreaterThan", 2, "Operand 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFUnordGreaterThan: \"The type of Operand 1 and Operand 2 must be a scalar or vector of floating-point type. They must have the same type, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpFUnordGreaterThan.Operand2",
      Rule.Target.Operand("OpFUnordGreaterThan", 3, "Operand 2", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.Type, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFUnordGreaterThan: \"The type of Operand 1 and Operand 2 must be a scalar or vector of floating-point type. They must have the same type, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpFOrdLessThanEqual.IdResultType",
      Rule.Target.Operand("OpFOrdLessThanEqual", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool, TypeClass.VectorOf(TypeClass.Bool))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFOrdLessThanEqual: \"Result Type must be a scalar or vector of Boolean type.\""
    ),
    Rule(
      "OpFOrdLessThanEqual.Operand1",
      Rule.Target.Operand("OpFOrdLessThanEqual", 2, "Operand 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFOrdLessThanEqual: \"The type of Operand 1 and Operand 2 must be a scalar or vector of floating-point type. They must have the same type, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpFOrdLessThanEqual.Operand2",
      Rule.Target.Operand("OpFOrdLessThanEqual", 3, "Operand 2", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.Type, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFOrdLessThanEqual: \"The type of Operand 1 and Operand 2 must be a scalar or vector of floating-point type. They must have the same type, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpFUnordLessThanEqual.IdResultType",
      Rule.Target.Operand("OpFUnordLessThanEqual", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool, TypeClass.VectorOf(TypeClass.Bool))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFUnordLessThanEqual: \"Result Type must be a scalar or vector of Boolean type.\""
    ),
    Rule(
      "OpFUnordLessThanEqual.Operand1",
      Rule.Target.Operand("OpFUnordLessThanEqual", 2, "Operand 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFUnordLessThanEqual: \"The type of Operand 1 and Operand 2 must be a scalar or vector of floating-point type. They must have the same type, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpFUnordLessThanEqual.Operand2",
      Rule.Target.Operand("OpFUnordLessThanEqual", 3, "Operand 2", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.Type, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFUnordLessThanEqual: \"The type of Operand 1 and Operand 2 must be a scalar or vector of floating-point type. They must have the same type, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpFOrdGreaterThanEqual.IdResultType",
      Rule.Target.Operand("OpFOrdGreaterThanEqual", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool, TypeClass.VectorOf(TypeClass.Bool))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFOrdGreaterThanEqual: \"Result Type must be a scalar or vector of Boolean type.\""
    ),
    Rule(
      "OpFOrdGreaterThanEqual.Operand1",
      Rule.Target.Operand("OpFOrdGreaterThanEqual", 2, "Operand 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFOrdGreaterThanEqual: \"The type of Operand 1 and Operand 2 must be a scalar or vector of floating-point type. They must have the same type, and they must have the same number of components as Result Type.\""
    )
  )

  private def l2RelationalFloating_2: Vec[Rule] = Vec(
    Rule(
      "OpFOrdGreaterThanEqual.Operand2",
      Rule.Target.Operand("OpFOrdGreaterThanEqual", 3, "Operand 2", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.Type, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFOrdGreaterThanEqual: \"The type of Operand 1 and Operand 2 must be a scalar or vector of floating-point type. They must have the same type, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpFUnordGreaterThanEqual.IdResultType",
      Rule.Target.Operand("OpFUnordGreaterThanEqual", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool, TypeClass.VectorOf(TypeClass.Bool))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFUnordGreaterThanEqual: \"Result Type must be a scalar or vector of Boolean type.\""
    ),
    Rule(
      "OpFUnordGreaterThanEqual.Operand1",
      Rule.Target.Operand("OpFUnordGreaterThanEqual", 2, "Operand 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFUnordGreaterThanEqual: \"The type of Operand 1 and Operand 2 must be a scalar or vector of floating-point type. They must have the same type, and they must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpFUnordGreaterThanEqual.Operand2",
      Rule.Target.Operand("OpFUnordGreaterThanEqual", 3, "Operand 2", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.Type, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpFUnordGreaterThanEqual: \"The type of Operand 1 and Operand 2 must be a scalar or vector of floating-point type. They must have the same type, and they must have the same number of components as Result Type.\""
    )
  )

  private def l2RelationalLogical_0: Vec[Rule] = Vec(
    Rule(
      "OpLogicalEqual.IdResultType",
      Rule.Target.Operand("OpLogicalEqual", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool, TypeClass.VectorOf(TypeClass.Bool))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpLogicalEqual: \"Result Type must be a scalar or vector of Boolean type.\""
    ),
    Rule(
      "OpLogicalEqual.Operand1",
      Rule.Target.Operand("OpLogicalEqual", 2, "Operand 1", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpLogicalEqual: \"The type of Operand 1 must be the same as Result Type.\""
    ),
    Rule(
      "OpLogicalEqual.Operand2",
      Rule.Target.Operand("OpLogicalEqual", 3, "Operand 2", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpLogicalEqual: \"The type of Operand 2 must be the same as Result Type.\""
    ),
    Rule(
      "OpLogicalNotEqual.IdResultType",
      Rule.Target.Operand("OpLogicalNotEqual", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool, TypeClass.VectorOf(TypeClass.Bool))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpLogicalNotEqual: \"Result Type must be a scalar or vector of Boolean type.\""
    ),
    Rule(
      "OpLogicalNotEqual.Operand1",
      Rule.Target.Operand("OpLogicalNotEqual", 2, "Operand 1", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpLogicalNotEqual: \"The type of Operand 1 must be the same as Result Type.\""
    ),
    Rule(
      "OpLogicalNotEqual.Operand2",
      Rule.Target.Operand("OpLogicalNotEqual", 3, "Operand 2", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpLogicalNotEqual: \"The type of Operand 2 must be the same as Result Type.\""
    ),
    Rule(
      "OpLogicalOr.IdResultType",
      Rule.Target.Operand("OpLogicalOr", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool, TypeClass.VectorOf(TypeClass.Bool))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpLogicalOr: \"Result Type must be a scalar or vector of Boolean type.\""
    ),
    Rule(
      "OpLogicalOr.Operand1",
      Rule.Target.Operand("OpLogicalOr", 2, "Operand 1", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpLogicalOr: \"The type of Operand 1 must be the same as Result Type.\""
    ),
    Rule(
      "OpLogicalOr.Operand2",
      Rule.Target.Operand("OpLogicalOr", 3, "Operand 2", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpLogicalOr: \"The type of Operand 2 must be the same as Result Type.\""
    ),
    Rule(
      "OpLogicalAnd.IdResultType",
      Rule.Target.Operand("OpLogicalAnd", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool, TypeClass.VectorOf(TypeClass.Bool))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpLogicalAnd: \"Result Type must be a scalar or vector of Boolean type.\""
    ),
    Rule(
      "OpLogicalAnd.Operand1",
      Rule.Target.Operand("OpLogicalAnd", 2, "Operand 1", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpLogicalAnd: \"The type of Operand 1 must be the same as Result Type.\""
    ),
    Rule(
      "OpLogicalAnd.Operand2",
      Rule.Target.Operand("OpLogicalAnd", 3, "Operand 2", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpLogicalAnd: \"The type of Operand 2 must be the same as Result Type.\""
    ),
    Rule(
      "OpLogicalNot.IdResultType",
      Rule.Target.Operand("OpLogicalNot", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool, TypeClass.VectorOf(TypeClass.Bool))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpLogicalNot: \"Result Type must be a scalar or vector of Boolean type.\""
    ),
    Rule(
      "OpLogicalNot.Operand",
      Rule.Target.Operand("OpLogicalNot", 2, "Operand", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpLogicalNot: \"The type of Operand must be the same as Result Type.\""
    ),
    Rule(
      "OpAny.IdResultType",
      Rule.Target.Operand("OpAny", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpAny: \"Result Type must be a Boolean type scalar.\""
    ),
    Rule(
      "OpAny.Vector",
      Rule.Target.Operand("OpAny", 2, "Vector", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.VectorOf(TypeClass.Bool))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpAny: \"Vector must be a vector of Boolean type.\""
    )
  )

  private def l2RelationalLogical_1: Vec[Rule] = Vec(
    Rule(
      "OpAll.IdResultType",
      Rule.Target.Operand("OpAll", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpAll: \"Result Type must be a Boolean type scalar.\""
    ),
    Rule(
      "OpAll.Vector",
      Rule.Target.Operand("OpAll", 2, "Vector", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.VectorOf(TypeClass.Bool))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpAll: \"Vector must be a vector of Boolean type.\""
    ),
    Rule(
      "OpIsNan.IdResultType",
      Rule.Target.Operand("OpIsNan", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool, TypeClass.VectorOf(TypeClass.Bool))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpIsNan: \"Result Type must be a scalar or vector of Boolean type.\""
    ),
    Rule(
      "OpIsNan.x",
      Rule.Target.Operand("OpIsNan", 2, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpIsNan: \"x must be a scalar or vector of floating-point type. It must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpIsInf.IdResultType",
      Rule.Target.Operand("OpIsInf", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool, TypeClass.VectorOf(TypeClass.Bool))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpIsInf: \"Result Type must be a scalar or vector of Boolean type.\""
    ),
    Rule(
      "OpIsInf.x",
      Rule.Target.Operand("OpIsInf", 2, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpIsInf: \"x must be a scalar or vector of floating-point type. It must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpIsFinite.x",
      Rule.Target.Operand("OpIsFinite", 2, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpIsFinite: \"x must be a scalar or vector of floating-point type. It must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpIsNormal.x",
      Rule.Target.Operand("OpIsNormal", 2, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpIsNormal: \"x must be a scalar or vector of floating-point type. It must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpSignBitSet.x",
      Rule.Target.Operand("OpSignBitSet", 2, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpSignBitSet: \"x must be a scalar or vector of floating-point type. It must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpSelect.Object1",
      Rule.Target.Operand("OpSelect", 3, "Object 1", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpSelect: \"The types of Object 1 and Object 2 must be the same as Result Type.\""
    ),
    Rule(
      "OpSelect.Object2",
      Rule.Target.Operand("OpSelect", 4, "Object 2", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(4), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpSelect: \"The types of Object 1 and Object 2 must be the same as Result Type.\""
    ),
    Rule(
      "OpSelect.Condition",
      Rule.Target.Operand("OpSelect", 2, "Condition", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Bool, TypeClass.VectorOf(TypeClass.Bool))),
        Predicate.Implies(
          Predicate.ValueOf(Vec(TypeClass.VectorOf(TypeClass.Bool))),
          Predicate.Relates(TypeRef.Result, TypeRef.Operand(2), TypeAspect.ComponentCount, true)
        )
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpSelect: \"Condition must be a scalar or vector of Boolean type.\""
    ),
    Rule(
      "OpLessOrGreater.x",
      Rule.Target.Operand("OpLessOrGreater", 2, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpLessOrGreater: \"x must be a scalar or vector of floating-point type. It must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpLessOrGreater.y",
      Rule.Target.Operand("OpLessOrGreater", 3, "y", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpLessOrGreater: \"y must have the same type as x.\""
    ),
    Rule(
      "OpOrdered.x",
      Rule.Target.Operand("OpOrdered", 2, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpOrdered: \"x must be a scalar or vector of floating-point type. It must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpOrdered.y",
      Rule.Target.Operand("OpOrdered", 3, "y", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpOrdered: \"y must have the same type as x.\""
    )
  )

  private def l2RelationalLogical_2: Vec[Rule] = Vec(
    Rule(
      "OpUnordered.x",
      Rule.Target.Operand("OpUnordered", 2, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpUnordered: \"x must be a scalar or vector of floating-point type. It must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpUnordered.y",
      Rule.Target.Operand("OpUnordered", 3, "y", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.15 Relational and Logical Instructions, OpUnordered: \"y must have the same type as x.\""
    )
  )

  private def l2Bit_0: Vec[Rule] = Vec(
    Rule(
      "OpBitwiseAnd.Operand1",
      Rule.Target.Operand("OpBitwiseAnd", 2, "Operand 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.14 Bit Instructions, OpBitwiseAnd: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same number of components as Result Type. They must have the same component width as Result Type.\""
    ),
    Rule(
      "OpBitwiseAnd.Operand2",
      Rule.Target.Operand("OpBitwiseAnd", 3, "Operand 2", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.14 Bit Instructions, OpBitwiseAnd: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same number of components as Result Type. They must have the same component width as Result Type.\""
    ),
    Rule(
      "OpBitwiseOr.Operand1",
      Rule.Target.Operand("OpBitwiseOr", 2, "Operand 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.14 Bit Instructions, OpBitwiseOr: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same number of components as Result Type. They must have the same component width as Result Type.\""
    ),
    Rule(
      "OpBitwiseOr.Operand2",
      Rule.Target.Operand("OpBitwiseOr", 3, "Operand 2", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.14 Bit Instructions, OpBitwiseOr: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same number of components as Result Type. They must have the same component width as Result Type.\""
    ),
    Rule(
      "OpBitwiseXor.Operand1",
      Rule.Target.Operand("OpBitwiseXor", 2, "Operand 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.14 Bit Instructions, OpBitwiseXor: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same number of components as Result Type. They must have the same component width as Result Type.\""
    ),
    Rule(
      "OpBitwiseXor.Operand2",
      Rule.Target.Operand("OpBitwiseXor", 3, "Operand 2", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.14 Bit Instructions, OpBitwiseXor: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same number of components as Result Type. They must have the same component width as Result Type.\""
    ),
    Rule(
      "OpShiftLeftLogical.Base",
      Rule.Target.Operand("OpShiftLeftLogical", 2, "Base", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.14 Bit Instructions, OpShiftLeftLogical: \"The type of each Base and Shift must be a scalar or vector of integer type. Base and Shift must have the same number of components. The number of components and bit width of the type of Base must be the same as in Result Type.\""
    ),
    Rule(
      "OpShiftLeftLogical.Shift",
      Rule.Target.Operand("OpShiftLeftLogical", 3, "Shift", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.14 Bit Instructions, OpShiftLeftLogical: \"The type of each Base and Shift must be a scalar or vector of integer type. Base and Shift must have the same number of components. The number of components and bit width of the type of Base must be the same as in Result Type.\""
    ),
    Rule(
      "OpShiftRightLogical.Base",
      Rule.Target.Operand("OpShiftRightLogical", 2, "Base", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.14 Bit Instructions, OpShiftRightLogical: \"The type of each Base and Shift must be a scalar or vector of integer type. Base and Shift must have the same number of components. The number of components and bit width of the type of Base must be the same as in Result Type.\""
    ),
    Rule(
      "OpShiftRightLogical.Shift",
      Rule.Target.Operand("OpShiftRightLogical", 3, "Shift", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.14 Bit Instructions, OpShiftRightLogical: \"The type of each Base and Shift must be a scalar or vector of integer type. Base and Shift must have the same number of components. The number of components and bit width of the type of Base must be the same as in Result Type.\""
    ),
    Rule(
      "OpShiftRightArithmetic.Base",
      Rule.Target.Operand("OpShiftRightArithmetic", 2, "Base", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.14 Bit Instructions, OpShiftRightArithmetic: \"The type of each Base and Shift must be a scalar or vector of integer type. Base and Shift must have the same number of components. The number of components and bit width of the type of Base must be the same as in Result Type.\""
    ),
    Rule(
      "OpShiftRightArithmetic.Shift",
      Rule.Target.Operand("OpShiftRightArithmetic", 3, "Shift", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.14 Bit Instructions, OpShiftRightArithmetic: \"The type of each Base and Shift must be a scalar or vector of integer type. Base and Shift must have the same number of components. The number of components and bit width of the type of Base must be the same as in Result Type.\""
    ),
    Rule(
      "OpNot.Operand",
      Rule.Target.Operand("OpNot", 2, "Operand", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.14 Bit Instructions, OpNot: \"It must have the same number of components as Result Type. The component width must equal the component width in Result Type.\""
    ),
    Rule(
      "OpBitCount.Base",
      Rule.Target.Operand("OpBitCount", 2, "Base", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.14 Bit Instructions, OpBitCount: \"Base must be a scalar or vector of integer type. It must have the same number of components as Result Type.\""
    ),
    Rule(
      "OpBitReverse.Base",
      Rule.Target.Operand("OpBitReverse", 2, "Base", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.14 Bit Instructions, OpBitReverse: \"The type of Base must be the same as Result Type.\""
    ),
    Rule(
      "OpBitFieldInsert.Base",
      Rule.Target.Operand("OpBitFieldInsert", 2, "Base", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.14 Bit Instructions, OpBitFieldInsert: \"The type of Base and Insert must be the same as Result Type.\""
    )
  )

  private def l2Bit_1: Vec[Rule] = Vec(
    Rule(
      "OpBitFieldInsert.Insert",
      Rule.Target.Operand("OpBitFieldInsert", 3, "Insert", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.14 Bit Instructions, OpBitFieldInsert: \"The type of Base and Insert must be the same as Result Type.\""
    ),
    Rule(
      "OpBitFieldInsert.Offset",
      Rule.Target.Operand("OpBitFieldInsert", 4, "Offset", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Integer)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.14 Bit Instructions, OpBitFieldInsert: \"Offset must be an integer type scalar.\""
    ),
    Rule(
      "OpBitFieldInsert.Count",
      Rule.Target.Operand("OpBitFieldInsert", 5, "Count", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Integer)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.14 Bit Instructions, OpBitFieldInsert: \"Count must be an integer type scalar.\""
    ),
    Rule(
      "OpBitFieldSExtract.Base",
      Rule.Target.Operand("OpBitFieldSExtract", 2, "Base", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.14 Bit Instructions, OpBitFieldSExtract: \"The type of Base must be the same as Result Type.\""
    ),
    Rule(
      "OpBitFieldSExtract.Offset",
      Rule.Target.Operand("OpBitFieldSExtract", 3, "Offset", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Integer)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.14 Bit Instructions, OpBitFieldSExtract: \"Offset must be an integer type scalar.\""
    ),
    Rule(
      "OpBitFieldSExtract.Count",
      Rule.Target.Operand("OpBitFieldSExtract", 4, "Count", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Integer)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.14 Bit Instructions, OpBitFieldSExtract: \"Count must be an integer type scalar.\""
    ),
    Rule(
      "OpBitFieldUExtract.Base",
      Rule.Target.Operand("OpBitFieldUExtract", 2, "Base", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.14 Bit Instructions, OpBitFieldUExtract: \"The semantics are the same as with OpBitFieldSExtract with the exception that there is no sign extension.\""
    ),
    Rule(
      "OpBitFieldUExtract.Offset",
      Rule.Target.Operand("OpBitFieldUExtract", 3, "Offset", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Integer)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.14 Bit Instructions, OpBitFieldUExtract: \"The semantics are the same as with OpBitFieldSExtract with the exception that there is no sign extension.\""
    ),
    Rule(
      "OpBitFieldUExtract.Count",
      Rule.Target.Operand("OpBitFieldUExtract", 4, "Count", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Integer)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.14 Bit Instructions, OpBitFieldUExtract: \"The semantics are the same as with OpBitFieldSExtract with the exception that there is no sign extension.\""
    )
  )

  private def l2Atomic: Vec[Rule] = Vec(
    Rule(
      "OpAtomicCompareExchange.Comparator",
      Rule.Target.Operand("OpAtomicCompareExchange", 7, "Comparator", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(7), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.18 Atomic Instructions, OpAtomicCompareExchange: \"This type must also match the type of Comparator.\""
    ),
    Rule(
      "OpAtomicCompareExchangeWeak.Comparator",
      Rule.Target.Operand("OpAtomicCompareExchangeWeak", 7, "Comparator", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(7), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.18 Atomic Instructions, OpAtomicCompareExchangeWeak: \"Has the same semantics as OpAtomicCompareExchange.\""
    )
  )

  private def l2CompositeOperands: Vec[Rule] = Vec(
    Rule(
      "OpCompositeConstruct.Constituents.Type",
      Rule.Target.Operand("OpCompositeConstruct", 2, "Constituents", OperandQuantifier.Repeated),
      Predicate.Constituents(ConstituentAspect.Type(vectorException = true)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.12, OpCompositeConstruct: \"Result Type must be a composite type, whose top-level members/elements/components/columns have the same type as the types of the operands, with one exception. The exception is that for constructing a vector, the operands may also be vectors with the same component type as the Result Type component type.\""
    ),
    Rule(
      "OpCompositeConstruct.Constituents.Components",
      Rule.Target.Operand("OpCompositeConstruct", 2, "Constituents", OperandQuantifier.Repeated),
      Predicate.Constituents(ConstituentAspect.ComponentTotal),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.12, OpCompositeConstruct: \"If constructing a vector, the total number of components in all the operands must equal the number of components in Result Type.\""
    ),
    Rule(
      "OpCompositeConstruct.Constituents.Count",
      Rule.Target.Operand("OpCompositeConstruct", 2, "Constituents", OperandQuantifier.Repeated),
      Predicate.Constituents(ConstituentAspect.Count(vectorException = true)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.12, OpCompositeConstruct: \"There must be exactly one Constituent for each top-level member/element/component/column of the result, with one exception.\""
    ),
    Rule(
      "OpCompositeConstruct.Constituents.Minimum",
      Rule.Target.Operand("OpCompositeConstruct", 2, "Constituents", OperandQuantifier.Repeated),
      Predicate.Constituents(ConstituentAspect.Minimum),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.12, OpCompositeConstruct: \"If constructing a vector, there must be at least two Constituent operands.\""
    ),
    Rule(
      "OpCompositeExtract.Composite.Type",
      Rule.Target.Operand("OpCompositeExtract", 2, "Composite", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Composite)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.12, OpCompositeExtract: \"Extract a part of a composite object.\""
    ),
    Rule(
      "OpCompositeInsert.Composite.Type",
      Rule.Target.Operand("OpCompositeInsert", 3, "Composite", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Composite)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.12, OpCompositeInsert: \"Make a copy of a composite object, while modifying one part of it.\""
    ),
    Rule(
      "OpCopyObject.IdResultType.NotVoid",
      Rule.Target.Operand("OpCopyObject", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Not(Predicate.TypeOf(Vec(TypeClass.Void))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.12, OpCopyObject: \"Result Type must equal Operand type. Result Type can be any type except OpTypeVoid.\""
    ),
    Rule(
      "OpCopyObject.Operand.Same",
      Rule.Target.Operand("OpCopyObject", 2, "Operand", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.12, OpCopyObject: \"Result Type must equal Operand type. Result Type can be any type except OpTypeVoid.\""
    ),
    Rule(
      "OpCopyLogical.IdResultType.NotSame",
      Rule.Target.Operand("OpCopyLogical", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Result, TypeRef.Operand(2), TypeAspect.Type, false),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.12, OpCopyLogical: \"Result Type must not equal the type of Operand (see OpCopyObject), but Result Type must logically match the Operand type.\""
    ),
    Rule(
      "OpCopyLogical.Operand.Logical",
      Rule.Target.Operand("OpCopyLogical", 2, "Operand", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Logical, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.12, OpCopyLogical: \"Result Type must not equal the type of Operand (see OpCopyObject), but Result Type must logically match the Operand type.\""
    ),
    Rule(
      "OpVectorExtractDynamic.IdResultType.Type",
      Rule.Target.Operand("OpVectorExtractDynamic", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Scalar)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.12, OpVectorExtractDynamic: \"Result Type must be a scalar type.\""
    ),
    Rule(
      "OpVectorInsertDynamic.IdResultType.Type",
      Rule.Target.Operand("OpVectorInsertDynamic", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Vector)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.12, OpVectorInsertDynamic: \"Result Type must be an OpTypeVector.\""
    ),
    Rule(
      "OpVectorInsertDynamic.Vector.Same",
      Rule.Target.Operand("OpVectorInsertDynamic", 2, "Vector", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.12, OpVectorInsertDynamic: \"Vector must have the same type as Result Type and is the vector that the non-written components are copied from.\""
    ),
    Rule(
      "OpVectorInsertDynamic.Component.Component",
      Rule.Target.Operand("OpVectorInsertDynamic", 3, "Component", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(3), TypeRef.ResultComponent, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.12, OpVectorInsertDynamic: \"Component is the value supplied for the component selected by Index. It must have the same type as the type of components in Result Type.\""
    ),
    Rule(
      "OpVectorInsertDynamic.Index.Type",
      Rule.Target.Operand("OpVectorInsertDynamic", 4, "Index", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Integer)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.12, OpVectorInsertDynamic: \"Index must be a scalar integer.\""
    )
  )

  private def l2MemoryOperands_0: Vec[Rule] = Vec(
    Rule(
      "OpStore.Object.Pointee",
      Rule.Target.Operand("OpStore", 1, "Object", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.SameAsPointeeOf(0)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpStore: \"Its type must be an OpTypePointer whose Type operand is the same as the type of Object.\""
    ),
    Rule(
      "OpVariable.Initializer.Class",
      Rule.Target.Operand("OpVariable", 3, "Initializer", OperandQuantifier.Optional),
      Predicate.IdClassOf(Vec(IdClass.Constant, IdClass.SpecConstant, IdClass.GlobalVariable)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpVariable: \"Initializer must be an <id> from a constant instruction or a global (module scope) OpVariable instruction.\""
    ),
    Rule(
      "OpCopyMemorySized.Target.Pointer",
      Rule.Target.Operand("OpCopyMemorySized", 0, "Target", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Pointer)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpCopyMemorySized: \"Copy from the memory pointed to by Source to the memory pointed to by Target.\""
    ),
    Rule(
      "OpCopyMemorySized.Source.Pointer",
      Rule.Target.Operand("OpCopyMemorySized", 1, "Source", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Pointer)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpCopyMemorySized: \"Copy from the memory pointed to by Source to the memory pointed to by Target.\""
    ),
    Rule(
      "OpUntypedVariableKHR.DataType.Type",
      Rule.Target.Operand("OpUntypedVariableKHR", 3, "Data Type", OperandQuantifier.Optional),
      Predicate.IsType,
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, section Modifications to the SPIR-V Specification, Version 1.6, OpUntypedVariableKHR: \"It is the type of the object in memory.\""
    ),
    Rule(
      "OpUntypedVariableKHR.StorageClass.DataType",
      Rule.Target.Operand("OpUntypedVariableKHR", 2, "StorageClass", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.StorageClassIs(Vec(StorageClass.Function, StorageClass.Private, StorageClass.Workgroup)),
        Predicate.Present(3)
      ),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, section Modifications to the SPIR-V Specification, Version 1.6, OpUntypedVariableKHR: \"Data Type must be specified if Storage Class is Function, Private, or Workgroup.\""
    ),
    Rule(
      "OpUntypedVariableKHR.Initializer.Type",
      Rule.Target.Operand("OpUntypedVariableKHR", 4, "Initializer", OperandQuantifier.Optional),
      Predicate.Relates(TypeRef.Operand(4), TypeRef.Operand(3), TypeAspect.Type, true),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, section Modifications to the SPIR-V Specification, Version 1.6, OpUntypedVariableKHR: \"Initializer must have the same type as Data Type.\""
    ),
    Rule(
      "OpUntypedVariableKHR.Initializer.Class",
      Rule.Target.Operand("OpUntypedVariableKHR", 4, "Initializer", OperandQuantifier.Optional),
      Predicate.IdClassOf(Vec(IdClass.Constant, IdClass.SpecConstant, IdClass.GlobalVariable)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, section Modifications to the SPIR-V Specification, Version 1.6, OpUntypedVariableKHR: \"Initializer must be an <id> from a constant instruction or a global (module scope) variable.\""
    ),
    Rule(
      "OpUntypedPrefetchKHR.RW.Value",
      Rule.Target.Operand("OpUntypedPrefetchKHR", 2, "RW", OperandQuantifier.Optional),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer)),
        Predicate.ConstantInteger,
        Predicate.ConstantValueIn(Vec(0L, 1L))
      )),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, section Modifications to the SPIR-V Specification, Version 1.6, OpUntypedPrefetchKHR: \"The value must be either 0 (for read) or 1 (for write).\""
    ),
    Rule(
      "OpUntypedPrefetchKHR.Locality.Value",
      Rule.Target.Operand("OpUntypedPrefetchKHR", 3, "Locality", OperandQuantifier.Optional),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer)),
        Predicate.ConstantInteger,
        Predicate.ConstantValueIn(Vec(0L, 1L, 2L, 3L))
      )),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, section Modifications to the SPIR-V Specification, Version 1.6, OpUntypedPrefetchKHR: \"The value must be between 0 (for no locality) and 3 (for extreme locality) inclusive.\""
    ),
    Rule(
      "OpUntypedPrefetchKHR.CacheType.Value",
      Rule.Target.Operand("OpUntypedPrefetchKHR", 4, "Cache Type", OperandQuantifier.Optional),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Integer)),
        Predicate.ConstantInteger,
        Predicate.ConstantValueIn(Vec(0L, 1L))
      )),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, section Modifications to the SPIR-V Specification, Version 1.6, OpUntypedPrefetchKHR: \"The value must be either 0 (for instruction cache) or 1 (for data cache).\""
    ),
    Rule(
      "OpUntypedPrefetchKHR.RW.All",
      Rule.Target.Operand("OpUntypedPrefetchKHR", 2, "RW", OperandQuantifier.Optional),
      Predicate.Present(4),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, section Modifications to the SPIR-V Specification, Version 1.6, OpUntypedPrefetchKHR: \"Either all optional operands must be specified or none must be specified.\""
    ),
    Rule(
      "OpCopyMemory.MemoryOperands.TargetMask",
      Rule.Target.Operand("OpCopyMemory", 2, "MemoryAccess", OperandQuantifier.Optional),
      Predicate.Implies(Predicate.Present(3), Predicate.MaskExcludes(MemoryAccess.MakePointerVisible)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpCopyMemory: \"If two masks are present, the first applies to Target and must not include MakePointerVisible, and the second applies to Source and must not include MakePointerAvailable.\""
    ),
    Rule(
      "OpCopyMemory.MemoryOperands.SourceMask",
      Rule.Target.Operand("OpCopyMemory", 3, "MemoryAccess", OperandQuantifier.Optional),
      Predicate.MaskExcludes(MemoryAccess.MakePointerAvailable),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpCopyMemory: \"If two masks are present, the first applies to Target and must not include MakePointerVisible, and the second applies to Source and must not include MakePointerAvailable.\""
    ),
    Rule(
      "OpCopyMemory.MemoryOperands.Version",
      Rule.Target.Operand("OpCopyMemory", 2, "MemoryAccess", OperandQuantifier.Optional),
      Predicate.Implies(Predicate.Not(Predicate.VersionAtLeast(1, 4)), Predicate.Not(Predicate.Present(3))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpCopyMemory: \"Before version 1.4, at most one memory operands mask can be provided.\""
    ),
    Rule(
      "OpCopyMemorySized.MemoryOperands.TargetMask",
      Rule.Target.Operand("OpCopyMemorySized", 3, "MemoryAccess", OperandQuantifier.Optional),
      Predicate.Implies(Predicate.Present(4), Predicate.MaskExcludes(MemoryAccess.MakePointerVisible)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpCopyMemorySized: \"If two masks are present, the first applies to Target and must not include MakePointerVisible, and the second applies to Source and must not include MakePointerAvailable.\""
    )
  )

  private def l2MemoryOperands_1: Vec[Rule] = Vec(
    Rule(
      "OpCopyMemorySized.MemoryOperands.SourceMask",
      Rule.Target.Operand("OpCopyMemorySized", 4, "MemoryAccess", OperandQuantifier.Optional),
      Predicate.MaskExcludes(MemoryAccess.MakePointerAvailable),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpCopyMemorySized: \"If two masks are present, the first applies to Target and must not include MakePointerVisible, and the second applies to Source and must not include MakePointerAvailable.\""
    ),
    Rule(
      "OpCopyMemorySized.MemoryOperands.Version",
      Rule.Target.Operand("OpCopyMemorySized", 3, "MemoryAccess", OperandQuantifier.Optional),
      Predicate.Implies(Predicate.Not(Predicate.VersionAtLeast(1, 4)), Predicate.Not(Predicate.Present(4))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpCopyMemorySized: \"Before version 1.4, at most one memory operands mask can be provided.\""
    ),
    Rule(
      "OpPtrEqual.IdResultType.Type",
      Rule.Target.Operand("OpPtrEqual", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpPtrEqual: \"Result Type must be a Boolean type scalar.\""
    ),
    Rule(
      "OpPtrEqual.Operand1.Storage",
      Rule.Target.Operand("OpPtrEqual", 2, "Operand 1", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.StorageClassIs(3)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, section Modifications to the SPIR-V Specification, Version 1.6: \"The Storage Class operand of the type of both Operand 1 and Operand 2 must match.\""
    ),
    Rule(
      "OpPtrEqual.Operand1.Type",
      Rule.Target.Operand("OpPtrEqual", 2, "Operand 1", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.SamePointerType(3)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, section Modifications to the SPIR-V Specification, Version 1.6: \"If the types of Operand 1 and Operand 2 are OpTypePointer, they must be the same type.\""
    ),
    Rule(
      "OpPtrEqual.Operand2.Storage",
      Rule.Target.Operand("OpPtrEqual", 3, "Operand 2", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.StorageClassIs(2)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, section Modifications to the SPIR-V Specification, Version 1.6: \"The Storage Class operand of the type of both Operand 1 and Operand 2 must match.\""
    ),
    Rule(
      "OpPtrEqual.Operand2.Type",
      Rule.Target.Operand("OpPtrEqual", 3, "Operand 2", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.SamePointerType(2)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, section Modifications to the SPIR-V Specification, Version 1.6: \"If the types of Operand 1 and Operand 2 are OpTypePointer, they must be the same type.\""
    ),
    Rule(
      "OpPtrNotEqual.IdResultType.Type",
      Rule.Target.Operand("OpPtrNotEqual", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpPtrNotEqual: \"Result Type must be a Boolean type scalar.\""
    ),
    Rule(
      "OpPtrNotEqual.Operand1.Storage",
      Rule.Target.Operand("OpPtrNotEqual", 2, "Operand 1", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.StorageClassIs(3)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, section Modifications to the SPIR-V Specification, Version 1.6: \"The Storage Class operand of the type of both Operand 1 and Operand 2 must match.\""
    ),
    Rule(
      "OpPtrNotEqual.Operand1.Type",
      Rule.Target.Operand("OpPtrNotEqual", 2, "Operand 1", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.SamePointerType(3)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, section Modifications to the SPIR-V Specification, Version 1.6: \"If the types of Operand 1 and Operand 2 are OpTypePointer, they must be the same type.\""
    ),
    Rule(
      "OpPtrNotEqual.Operand2.Storage",
      Rule.Target.Operand("OpPtrNotEqual", 3, "Operand 2", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.StorageClassIs(2)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, section Modifications to the SPIR-V Specification, Version 1.6: \"The Storage Class operand of the type of both Operand 1 and Operand 2 must match.\""
    ),
    Rule(
      "OpPtrNotEqual.Operand2.Type",
      Rule.Target.Operand("OpPtrNotEqual", 3, "Operand 2", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.SamePointerType(2)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, section Modifications to the SPIR-V Specification, Version 1.6: \"If the types of Operand 1 and Operand 2 are OpTypePointer, they must be the same type.\""
    )
  )

  private def l2ConstantComposite: Vec[Rule] = Vec(
    Rule(
      "OpConstantComposite.Constituents.Type",
      Rule.Target.Operand("OpConstantComposite", 2, "Constituents", OperandQuantifier.Repeated),
      Predicate.Constituents(ConstituentAspect.Type(vectorException = false)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.7, OpConstantComposite: \"Result Type must be a composite type, whose top-level members/elements/components/columns have the same type as the types of the Constituents.\""
    ),
    Rule(
      "OpConstantComposite.Constituents.Count",
      Rule.Target.Operand("OpConstantComposite", 2, "Constituents", OperandQuantifier.Repeated),
      Predicate.Constituents(ConstituentAspect.Count(vectorException = false)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.7, OpConstantComposite: \"There must be exactly one Constituent for each top-level member/element/component/column of the result.\""
    ),
    Rule(
      "OpConstantComposite.Constituents.Class",
      Rule.Target.Operand("OpConstantComposite", 2, "Constituents", OperandQuantifier.Repeated),
      Predicate.IdClassOf(Vec(IdClass.Constant, IdClass.Undef)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.7, OpConstantComposite: \"The Constituents must all be <id>s of non-specialization constant-instruction declarations or an OpUndef.\""
    ),
    Rule(
      "OpSpecConstantComposite.Constituents.Type",
      Rule.Target.Operand("OpSpecConstantComposite", 2, "Constituents", OperandQuantifier.Repeated),
      Predicate.Constituents(ConstituentAspect.Type(vectorException = false)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.7, OpSpecConstantComposite: \"Result Type must be a composite type, whose top-level members/elements/components/columns have the same type as the types of the Constituents.\""
    ),
    Rule(
      "OpSpecConstantComposite.Constituents.Count",
      Rule.Target.Operand("OpSpecConstantComposite", 2, "Constituents", OperandQuantifier.Repeated),
      Predicate.Constituents(ConstituentAspect.Count(vectorException = false)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.7, OpSpecConstantComposite: \"There must be exactly one Constituent for each top-level member/element/component/column of the result.\""
    ),
    Rule(
      "OpSpecConstantComposite.Constituents.Class",
      Rule.Target.Operand("OpSpecConstantComposite", 2, "Constituents", OperandQuantifier.Repeated),
      Predicate.IdClassOf(Vec(IdClass.SpecConstant, IdClass.Constant, IdClass.Undef)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.7, OpSpecConstantComposite: \"The Constituents must be the <id> of other specialization constants, constant declarations, or an OpUndef.\""
    )
  )

  private def l2ControlFlow: Vec[Rule] = Vec(
    Rule(
      "OpLoopMerge.LoopControl.Unroll",
      Rule.Target.Operand("OpLoopMerge", 2, "LoopControl", OperandQuantifier.One),
      Predicate.MaskAtMostOne(Vec(1L, 2L)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.2.22 Loop Control: \"This must not be used with the DontUnroll bit.\""
    ),
    Rule(
      "OpLoopMerge.LoopControl.Peel",
      Rule.Target.Operand("OpLoopMerge", 2, "LoopControl", OperandQuantifier.One),
      Predicate.MaskAtMostOne(Vec(2L, 128L)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.2.22 Loop Control: \"This must not be used with the Unroll, PeelCount, or PartialCount bits.\""
    ),
    Rule(
      "OpLoopMerge.LoopControl.Partial",
      Rule.Target.Operand("OpLoopMerge", 2, "LoopControl", OperandQuantifier.One),
      Predicate.MaskAtMostOne(Vec(2L, 256L)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.2.22 Loop Control: \"This must not be used with the Unroll, PeelCount, or PartialCount bits.\""
    ),
    Rule(
      "OpPhi.Variable.Type",
      Rule.Target.Operand("OpPhi", 2, "Variable, Parent, ...", OperandQuantifier.Repeated),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.17, OpPhi: \"All Variables must have a type matching Result Type.\""
    ),
    Rule(
      "OpReturnValue.Value.NotVoid",
      Rule.Target.Operand("OpReturnValue", 0, "Value", OperandQuantifier.One),
      Predicate.Not(Predicate.ValueOf(Vec(TypeClass.Void))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.17, OpReturnValue: \"Value must not have type OpTypeVoid.\""
    ),
    Rule(
      "OpSwitch.Target.Label",
      Rule.Target.Operand("OpSwitch", 2, "Target", OperandQuantifier.Repeated),
      Predicate.PairDeclares(Vec("OpLabel")),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.17, OpSwitch: \"Target must be alternating scalar integer literals and the <id> of a label.\""
    )
  )

  private def l2Function: Vec[Rule] = Vec(
    Rule(
      "OpFunctionCall.Argument.Type",
      Rule.Target.Operand("OpFunctionCall", 3, "Argument 0, Argument 1, ...", OperandQuantifier.Repeated),
      Predicate.ArgumentMatchesFunction(function = 2, argumentsFrom = 3, parametersFrom = 0),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.9, OpFunctionCall: \"Argument N is the object to copy to parameter N of Function.\""
    )
  )

  private def imageQueries: Vec[Rule] = Vec(
    Rule(
      "OpImageQueryFormat.IdResultType",
      Rule.Target.Operand("OpImageQueryFormat", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageQueryFormat: \"Result Type must be a scalar integer type.\""
    ),
    Rule(
      "OpImageQueryFormat.Image",
      Rule.Target.Operand("OpImageQueryFormat", 2, "Image", OperandQuantifier.One),
      Predicate.Image(false, Vec.empty, Vec.empty, Vec.empty, Vec.empty, false),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageQueryFormat: \"Image must be an object whose type is OpTypeImage.\""
    ),
    Rule(
      "OpImageQueryOrder.IdResultType",
      Rule.Target.Operand("OpImageQueryOrder", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageQueryOrder: \"Result Type must be a scalar integer type.\""
    ),
    Rule(
      "OpImageQueryOrder.Image",
      Rule.Target.Operand("OpImageQueryOrder", 2, "Image", OperandQuantifier.One),
      Predicate.Image(false, Vec.empty, Vec.empty, Vec.empty, Vec.empty, false),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageQueryOrder: \"Image must be an object whose type is OpTypeImage.\""
    ),
    Rule(
      "OpImageQuerySize.IdResultType",
      Rule.Target.Operand("OpImageQuerySize", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageQuerySize: \"Result Type must be an integer type scalar or vector.\""
    ),
    Rule(
      "OpImageQuerySize.Image",
      Rule.Target.Operand("OpImageQuerySize", 2, "Image", OperandQuantifier.One),
      Predicate.Image(false, Vec(0L, 1L, 2L, 3L, 4L, 5L), Vec.empty, Vec.empty, Vec.empty, false),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageQuerySize: \"Image must be an object whose type is OpTypeImage. Its Dim operand must be one of those listed under Result Type, above.\""
    ),
    Rule(
      "OpImageQuerySize.Image.MSOrSampled",
      Rule.Target.Operand("OpImageQuerySize", 2, "Image", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.Image(false, Vec(0L, 1L, 2L, 3L), Vec.empty, Vec.empty, Vec.empty, false),
        Predicate.AnyOf(Vec(
          Predicate.Image(false, Vec.empty, Vec.empty, Vec(1L), Vec.empty, false),
          Predicate.Image(false, Vec.empty, Vec(0L, 2L), Vec.empty, Vec.empty, false)
        ))
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageQuerySize: \"Additionally, if its Dim is 1D, 2D, 3D, or Cube, it must also have either an MS of 1 or a Sampled of 0 or 2.\""
    ),
    Rule(
      "OpImageQuerySize.IdResultType.Components",
      Rule.Target.Operand("OpImageQuerySize", 0, "IdResultType", OperandQuantifier.One),
      Predicate.ResultComponentsOfImage(2),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageQuerySize: \"1 for the 1D and Buffer dimensionalities, 2 for the 2D, Cube, and Rect dimensionalities, 3 for the 3D dimensionality, plus 1 more if the image type is arrayed.\""
    ),
    Rule(
      "OpImageQueryLod.IdResultType",
      Rule.Target.Operand("OpImageQueryLod", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(2L), Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageQueryLod: \"Result Type must be a two-component floating-point type vector.\""
    ),
    Rule(
      "OpImageQueryLod.SampledImage",
      Rule.Target.Operand("OpImageQueryLod", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.Image(true, Vec(0L, 1L, 2L, 3L), Vec.empty, Vec(0L), Vec.empty, false),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageQueryLod: \"Sampled Image must be an object whose type is OpTypeSampledImage. Its OpTypeImage Dim operand must be one of 1D, 2D, 3D, or Cube, and its MS must be 0.\""
    ),
    Rule(
      "OpImageQueryLod.Coordinate",
      Rule.Target.Operand("OpImageQueryLod", 3, "Coordinate", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, 32L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageQueryLod: \"Coordinate must be a scalar or vector of 32-bit floating-point type.\""
    ),
    Rule(
      "OpImageQueryLevels.IdResultType",
      Rule.Target.Operand("OpImageQueryLevels", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageQueryLevels: \"Result Type must be a scalar integer type.\""
    ),
    Rule(
      "OpImageQueryLevels.Image",
      Rule.Target.Operand("OpImageQueryLevels", 2, "Image", OperandQuantifier.One),
      Predicate.Image(false, Vec(0L, 1L, 2L, 3L), Vec.empty, Vec(0L), Vec.empty, false),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageQueryLevels: \"Image must be an object whose type is OpTypeImage. Its Dim operand must be one of 1D, 2D, 3D, or Cube, and its MS must be 0.\""
    ),
    Rule(
      "OpImageQuerySamples.IdResultType",
      Rule.Target.Operand("OpImageQuerySamples", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageQuerySamples: \"Result Type must be a scalar integer type.\""
    ),
    Rule(
      "OpImageQuerySamples.Image",
      Rule.Target.Operand("OpImageQuerySamples", 2, "Image", OperandQuantifier.One),
      Predicate.Image(false, Vec(1L), Vec.empty, Vec(1L), Vec.empty, false),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageQuerySamples: \"Image must be an object whose type is OpTypeImage. Its Dim operand must be one of 2D and MS of 1.\""
    )
  )

  private def imageSampling_0: Vec[Rule] = Vec(
    Rule(
      "OpImageSampleImplicitLod.Coordinate.Dimensions",
      Rule.Target.Operand("OpImageSampleImplicitLod", 3, "Coordinate", OperandQuantifier.One),
      Predicate.ImageCoordinateAtLeast(imageIndex = 2, extra = 0),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleImplicitLod: \"as needed by the definition of Sampled Image\""
    ),
    Rule(
      "OpImageSampleExplicitLod.IdResultType.Components",
      Rule.Target.Operand("OpImageSampleExplicitLod", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec(4L), Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleExplicitLod: \"Result Type must be a vector of four components of floating-point type or integer type.\""
    ),
    Rule(
      "OpImageSampleExplicitLod.IdResultType.SampledType",
      Rule.Target.Operand("OpImageSampleExplicitLod", 0, "IdResultType", OperandQuantifier.One),
      Predicate.ComponentOfImage(valueIndex = -1, imageIndex = 2),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleExplicitLod: \"Its components must be the same as Sampled Type of the underlying OpTypeImage (unless that underlying Sampled Type is OpTypeVoid).\""
    ),
    Rule(
      "OpImageSampleExplicitLod.SampledImage.Class",
      Rule.Target.Operand("OpImageSampleExplicitLod", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.SampledImage)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleExplicitLod: \"Sampled Image must be an object whose type is OpTypeSampledImage.\""
    ),
    Rule(
      "OpImageSampleExplicitLod.SampledImage.Constraints",
      Rule.Target.Operand("OpImageSampleExplicitLod", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.Image(true, Vec(0L, 1L, 2L, 3L, 4L, 6L), Vec.empty, Vec(0L), Vec.empty, false),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleExplicitLod: \"Its OpTypeImage must not have a Dim of Buffer. The MS operand of the underlying OpTypeImage must be 0.\""
    ),
    Rule(
      "OpImageSampleExplicitLod.Coordinate.Type",
      Rule.Target.Operand("OpImageSampleExplicitLod", 3, "Coordinate", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec.empty, Vec(32L), -1L),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.Float16ImageAMD.toLong),
          Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L), -1L)
        ))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleExplicitLod: \"Coordinate must be a scalar or vector of 32-bit floating-point type or 32-bit integer type.\" Exception: SPV_AMD_gpu_shader_half_float_fetch: \"scalar or vector of floating-point (incl. 16-bit OpTypeFloat) type\""
    ),
    Rule(
      "OpImageSampleExplicitLod.Coordinate.Dimensions",
      Rule.Target.Operand("OpImageSampleExplicitLod", 3, "Coordinate", OperandQuantifier.One),
      Predicate.ImageCoordinateAtLeast(imageIndex = 2, extra = 0),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleExplicitLod: \"as needed by the definition of Sampled Image\""
    ),
    Rule(
      "OpImageSampleExplicitLod.Coordinate.Kernel",
      Rule.Target.Operand("OpImageSampleExplicitLod", 3, "Coordinate", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec(32L), -1L),
        Predicate.HasCapability(Capability.Kernel.toLong)
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleExplicitLod: \"Unless the Kernel capability is declared, it must be floating point.\""
    ),
    Rule(
      "OpImageSampleDrefImplicitLod.IdResultType.Class",
      Rule.Target.Operand("OpImageSampleDrefImplicitLod", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleDrefImplicitLod: \"Result Type must be a scalar of integer type or floating-point type.\""
    ),
    Rule(
      "OpImageSampleDrefImplicitLod.IdResultType.SampledType",
      Rule.Target.Operand("OpImageSampleDrefImplicitLod", 0, "IdResultType", OperandQuantifier.One),
      Predicate.ComponentOfImage(valueIndex = -1, imageIndex = 2),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleDrefImplicitLod: \"It must be the same as Sampled Type of the underlying OpTypeImage.\""
    ),
    Rule(
      "OpImageSampleDrefImplicitLod.SampledImage.Class",
      Rule.Target.Operand("OpImageSampleDrefImplicitLod", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.SampledImage)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleDrefImplicitLod: \"Sampled Image must be an object whose type is OpTypeSampledImage.\""
    ),
    Rule(
      "OpImageSampleDrefImplicitLod.SampledImage.Constraints",
      Rule.Target.Operand("OpImageSampleDrefImplicitLod", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.Image(true, Vec(0L, 1L, 2L, 3L, 4L, 6L), Vec.empty, Vec(0L), Vec.empty, false),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleDrefImplicitLod: \"Its OpTypeImage must not have a Dim of Buffer. The MS operand of the underlying OpTypeImage must be 0.\""
    ),
    Rule(
      "OpImageSampleDrefImplicitLod.Coordinate.Type",
      Rule.Target.Operand("OpImageSampleDrefImplicitLod", 3, "Coordinate", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, 32L),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.Float16ImageAMD.toLong),
          Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L), -1L)
        ))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleDrefImplicitLod: \"Coordinate must be a scalar or vector of 32-bit floating-point type.\" Exception: SPV_AMD_gpu_shader_half_float_fetch: \"scalar or vector of floating-point (incl. 16-bit OpTypeFloat) type\""
    ),
    Rule(
      "OpImageSampleDrefImplicitLod.Coordinate.Dimensions",
      Rule.Target.Operand("OpImageSampleDrefImplicitLod", 3, "Coordinate", OperandQuantifier.One),
      Predicate.ImageCoordinateAtLeast(imageIndex = 2, extra = 0),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleDrefImplicitLod: \"as needed by the definition of Sampled Image\""
    ),
    Rule(
      "OpImageSampleDrefImplicitLod.Dref.Value",
      Rule.Target.Operand("OpImageSampleDrefImplicitLod", 4, "Dref", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(1L), Vec.empty, 32L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleDrefImplicitLod: \"It must be a 32-bit floating-point type scalar.\""
    ),
    Rule(
      "OpImageSampleDrefExplicitLod.IdResultType.Class",
      Rule.Target.Operand("OpImageSampleDrefExplicitLod", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleDrefExplicitLod: \"Result Type must be a scalar of integer type or floating-point type.\""
    )
  )

  private def imageSampling_1: Vec[Rule] = Vec(
    Rule(
      "OpImageSampleDrefExplicitLod.IdResultType.SampledType",
      Rule.Target.Operand("OpImageSampleDrefExplicitLod", 0, "IdResultType", OperandQuantifier.One),
      Predicate.ComponentOfImage(valueIndex = -1, imageIndex = 2),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleDrefExplicitLod: \"It must be the same as Sampled Type of the underlying OpTypeImage.\""
    ),
    Rule(
      "OpImageSampleDrefExplicitLod.SampledImage.Class",
      Rule.Target.Operand("OpImageSampleDrefExplicitLod", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.SampledImage)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleDrefExplicitLod: \"Sampled Image must be an object whose type is OpTypeSampledImage.\""
    ),
    Rule(
      "OpImageSampleDrefExplicitLod.SampledImage.Constraints",
      Rule.Target.Operand("OpImageSampleDrefExplicitLod", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.Image(true, Vec(0L, 1L, 2L, 3L, 4L, 6L), Vec.empty, Vec(0L), Vec.empty, false),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleDrefExplicitLod: \"Its OpTypeImage must not have a Dim of Buffer. The MS operand of the underlying OpTypeImage must be 0.\""
    ),
    Rule(
      "OpImageSampleDrefExplicitLod.Coordinate.Type",
      Rule.Target.Operand("OpImageSampleDrefExplicitLod", 3, "Coordinate", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, 32L),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.Float16ImageAMD.toLong),
          Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L), -1L)
        ))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleDrefExplicitLod: \"Coordinate must be a scalar or vector of 32-bit floating-point type.\" Exception: SPV_AMD_gpu_shader_half_float_fetch: \"scalar or vector of floating-point (incl. 16-bit OpTypeFloat) type\""
    ),
    Rule(
      "OpImageSampleDrefExplicitLod.Coordinate.Dimensions",
      Rule.Target.Operand("OpImageSampleDrefExplicitLod", 3, "Coordinate", OperandQuantifier.One),
      Predicate.ImageCoordinateAtLeast(imageIndex = 2, extra = 0),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleDrefExplicitLod: \"as needed by the definition of Sampled Image\""
    ),
    Rule(
      "OpImageSampleDrefExplicitLod.Dref.Value",
      Rule.Target.Operand("OpImageSampleDrefExplicitLod", 4, "Dref", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(1L), Vec.empty, 32L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleDrefExplicitLod: \"It must be a 32-bit floating-point type scalar.\""
    ),
    Rule(
      "OpImageSampleProjImplicitLod.IdResultType.Components",
      Rule.Target.Operand("OpImageSampleProjImplicitLod", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec(4L), Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleProjImplicitLod: \"Result Type must be a vector of four components of floating-point type or integer type.\""
    ),
    Rule(
      "OpImageSampleProjImplicitLod.IdResultType.SampledType",
      Rule.Target.Operand("OpImageSampleProjImplicitLod", 0, "IdResultType", OperandQuantifier.One),
      Predicate.ComponentOfImage(valueIndex = -1, imageIndex = 2),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleProjImplicitLod: \"Its components must be the same as Sampled Type of the underlying OpTypeImage (unless that underlying Sampled Type is OpTypeVoid).\""
    ),
    Rule(
      "OpImageSampleProjImplicitLod.SampledImage.Class",
      Rule.Target.Operand("OpImageSampleProjImplicitLod", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.SampledImage)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleProjImplicitLod: \"Sampled Image must be an object whose type is OpTypeSampledImage.\""
    ),
    Rule(
      "OpImageSampleProjImplicitLod.SampledImage.Constraints",
      Rule.Target.Operand("OpImageSampleProjImplicitLod", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.Image(true, Vec(0L, 1L, 2L, 4L), Vec.empty, Vec(0L), Vec(0L), false),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleProjImplicitLod: \"The Dim operand of the underlying OpTypeImage must be 1D, 2D, 3D, or Rect, and the Arrayed and MS operands must be 0.\""
    ),
    Rule(
      "OpImageSampleProjImplicitLod.Coordinate.Type",
      Rule.Target.Operand("OpImageSampleProjImplicitLod", 3, "Coordinate", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, 32L),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.Float16ImageAMD.toLong),
          Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L), -1L)
        ))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleProjImplicitLod: \"Coordinate must be a vector of 32-bit floating-point type.\" Exception: SPV_AMD_gpu_shader_half_float_fetch: \"scalar or vector of floating-point (incl. 16-bit OpTypeFloat) type\""
    ),
    Rule(
      "OpImageSampleProjImplicitLod.Coordinate.ProjDimensions",
      Rule.Target.Operand("OpImageSampleProjImplicitLod", 3, "Coordinate", OperandQuantifier.One),
      Predicate.ImageCoordinateAtLeast(imageIndex = 2, extra = 1),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleProjImplicitLod: \"as needed by the definition of Sampled Image\""
    ),
    Rule(
      "OpImageSampleProjExplicitLod.IdResultType.Components",
      Rule.Target.Operand("OpImageSampleProjExplicitLod", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec(4L), Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleProjExplicitLod: \"Result Type must be a vector of four components of floating-point type or integer type.\""
    ),
    Rule(
      "OpImageSampleProjExplicitLod.IdResultType.SampledType",
      Rule.Target.Operand("OpImageSampleProjExplicitLod", 0, "IdResultType", OperandQuantifier.One),
      Predicate.ComponentOfImage(valueIndex = -1, imageIndex = 2),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleProjExplicitLod: \"Its components must be the same as Sampled Type of the underlying OpTypeImage (unless that underlying Sampled Type is OpTypeVoid).\""
    ),
    Rule(
      "OpImageSampleProjExplicitLod.SampledImage.Class",
      Rule.Target.Operand("OpImageSampleProjExplicitLod", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.SampledImage)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleProjExplicitLod: \"Sampled Image must be an object whose type is OpTypeSampledImage.\""
    ),
    Rule(
      "OpImageSampleProjExplicitLod.SampledImage.Constraints",
      Rule.Target.Operand("OpImageSampleProjExplicitLod", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.Image(true, Vec(0L, 1L, 2L, 4L), Vec.empty, Vec(0L), Vec(0L), false),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleProjExplicitLod: \"The Dim operand of the underlying OpTypeImage must be 1D, 2D, 3D, or Rect, and the Arrayed and MS operands must be 0.\""
    )
  )

  private def imageSampling_2: Vec[Rule] = Vec(
    Rule(
      "OpImageSampleProjExplicitLod.Coordinate.Type",
      Rule.Target.Operand("OpImageSampleProjExplicitLod", 3, "Coordinate", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, 32L),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.Float16ImageAMD.toLong),
          Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L), -1L)
        ))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleProjExplicitLod: \"Coordinate must be a vector of 32-bit floating-point type.\" Exception: SPV_AMD_gpu_shader_half_float_fetch: \"scalar or vector of floating-point (incl. 16-bit OpTypeFloat) type\""
    ),
    Rule(
      "OpImageSampleProjExplicitLod.Coordinate.ProjDimensions",
      Rule.Target.Operand("OpImageSampleProjExplicitLod", 3, "Coordinate", OperandQuantifier.One),
      Predicate.ImageCoordinateAtLeast(imageIndex = 2, extra = 1),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleProjExplicitLod: \"as needed by the definition of Sampled Image\""
    ),
    Rule(
      "OpImageSampleProjDrefImplicitLod.IdResultType.Class",
      Rule.Target.Operand("OpImageSampleProjDrefImplicitLod", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleProjDrefImplicitLod: \"Result Type must be a scalar of integer type or floating-point type.\""
    ),
    Rule(
      "OpImageSampleProjDrefImplicitLod.IdResultType.SampledType",
      Rule.Target.Operand("OpImageSampleProjDrefImplicitLod", 0, "IdResultType", OperandQuantifier.One),
      Predicate.ComponentOfImage(valueIndex = -1, imageIndex = 2),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleProjDrefImplicitLod: \"It must be the same as Sampled Type of the underlying OpTypeImage.\""
    ),
    Rule(
      "OpImageSampleProjDrefImplicitLod.SampledImage.Class",
      Rule.Target.Operand("OpImageSampleProjDrefImplicitLod", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.SampledImage)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleProjDrefImplicitLod: \"Sampled Image must be an object whose type is OpTypeSampledImage.\""
    ),
    Rule(
      "OpImageSampleProjDrefImplicitLod.SampledImage.Constraints",
      Rule.Target.Operand("OpImageSampleProjDrefImplicitLod", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.Image(true, Vec(0L, 1L, 2L, 4L), Vec.empty, Vec(0L), Vec(0L), false),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleProjDrefImplicitLod: \"The Dim operand of the underlying OpTypeImage must be 1D, 2D, 3D, or Rect, and the Arrayed and MS operands must be 0.\""
    ),
    Rule(
      "OpImageSampleProjDrefImplicitLod.Coordinate.Type",
      Rule.Target.Operand("OpImageSampleProjDrefImplicitLod", 3, "Coordinate", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, 32L),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.Float16ImageAMD.toLong),
          Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L), -1L)
        ))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleProjDrefImplicitLod: \"Coordinate must be a vector of 32-bit floating-point type.\" Exception: SPV_AMD_gpu_shader_half_float_fetch: \"scalar or vector of floating-point (incl. 16-bit OpTypeFloat) type\""
    ),
    Rule(
      "OpImageSampleProjDrefImplicitLod.Coordinate.ProjDimensions",
      Rule.Target.Operand("OpImageSampleProjDrefImplicitLod", 3, "Coordinate", OperandQuantifier.One),
      Predicate.ImageCoordinateAtLeast(imageIndex = 2, extra = 1),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleProjDrefImplicitLod: \"as needed by the definition of Sampled Image\""
    ),
    Rule(
      "OpImageSampleProjDrefImplicitLod.Dref.Value",
      Rule.Target.Operand("OpImageSampleProjDrefImplicitLod", 4, "Dref", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(1L), Vec.empty, 32L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleProjDrefImplicitLod: \"must be a 32-bit floating-point type scalar\""
    ),
    Rule(
      "OpImageSampleProjDrefExplicitLod.IdResultType.Class",
      Rule.Target.Operand("OpImageSampleProjDrefExplicitLod", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleProjDrefExplicitLod: \"Result Type must be a scalar of integer type or floating-point type.\""
    ),
    Rule(
      "OpImageSampleProjDrefExplicitLod.IdResultType.SampledType",
      Rule.Target.Operand("OpImageSampleProjDrefExplicitLod", 0, "IdResultType", OperandQuantifier.One),
      Predicate.ComponentOfImage(valueIndex = -1, imageIndex = 2),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleProjDrefExplicitLod: \"It must be the same as Sampled Type of the underlying OpTypeImage.\""
    ),
    Rule(
      "OpImageSampleProjDrefExplicitLod.SampledImage.Class",
      Rule.Target.Operand("OpImageSampleProjDrefExplicitLod", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.SampledImage)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleProjDrefExplicitLod: \"Sampled Image must be an object whose type is OpTypeSampledImage.\""
    ),
    Rule(
      "OpImageSampleProjDrefExplicitLod.SampledImage.Constraints",
      Rule.Target.Operand("OpImageSampleProjDrefExplicitLod", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.Image(true, Vec(0L, 1L, 2L, 4L), Vec.empty, Vec(0L), Vec(0L), false),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleProjDrefExplicitLod: \"The Dim operand of the underlying OpTypeImage must be 1D, 2D, 3D, or Rect, and the Arrayed and MS operands must be 0.\""
    ),
    Rule(
      "OpImageSampleProjDrefExplicitLod.Coordinate.Type",
      Rule.Target.Operand("OpImageSampleProjDrefExplicitLod", 3, "Coordinate", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, 32L),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.Float16ImageAMD.toLong),
          Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L), -1L)
        ))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleProjDrefExplicitLod: \"Coordinate must be a vector of 32-bit floating-point type.\" Exception: SPV_AMD_gpu_shader_half_float_fetch: \"scalar or vector of floating-point (incl. 16-bit OpTypeFloat) type\""
    ),
    Rule(
      "OpImageSampleProjDrefExplicitLod.Coordinate.ProjDimensions",
      Rule.Target.Operand("OpImageSampleProjDrefExplicitLod", 3, "Coordinate", OperandQuantifier.One),
      Predicate.ImageCoordinateAtLeast(imageIndex = 2, extra = 1),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleProjDrefExplicitLod: \"as needed by the definition of Sampled Image\""
    ),
    Rule(
      "OpImageSampleProjDrefExplicitLod.Dref.Value",
      Rule.Target.Operand("OpImageSampleProjDrefExplicitLod", 4, "Dref", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(1L), Vec.empty, 32L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSampleProjDrefExplicitLod: \"must be a 32-bit floating-point type scalar\""
    )
  )

  private def imageFetchGather_0: Vec[Rule] = Vec(
    Rule(
      "OpImageFetch.Coordinate.Dimensions",
      Rule.Target.Operand("OpImageFetch", 3, "Coordinate", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec(32L), -1L),
        Predicate.ImageCoordinateAtLeast(imageIndex = 2, extra = 0)
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageFetch: \"as needed by the definition of Sampled Image\""
    ),
    Rule(
      "OpImageGather.IdResultType.Components",
      Rule.Target.Operand("OpImageGather", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec(4L), Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageGather: \"Result Type must be a vector of four components of floating-point type or integer type.\""
    ),
    Rule(
      "OpImageGather.IdResultType.SampledType",
      Rule.Target.Operand("OpImageGather", 0, "IdResultType", OperandQuantifier.One),
      Predicate.ComponentOfImage(valueIndex = -1, imageIndex = 2),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageGather: \"Its components must be the same as Sampled Type of the underlying OpTypeImage (unless that underlying Sampled Type is OpTypeVoid).\""
    ),
    Rule(
      "OpImageGather.SampledImage.Class",
      Rule.Target.Operand("OpImageGather", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.SampledImage)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageGather: \"Sampled Image must be an object whose type is OpTypeSampledImage.\""
    ),
    Rule(
      "OpImageGather.SampledImage.Constraints",
      Rule.Target.Operand("OpImageGather", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.Image(true, Vec(1L, 3L, 4L), Vec.empty, Vec(0L), Vec.empty, false),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageGather: \"Its OpTypeImage must have a Dim of 2D, Cube, or Rect. The MS operand of the underlying OpTypeImage must be 0.\""
    ),
    Rule(
      "OpImageGather.Coordinate",
      Rule.Target.Operand("OpImageGather", 3, "Coordinate", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, 32L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageGather: \"Coordinate must be a scalar or vector of 32-bit floating-point type.\" Exception: SPV_AMD_gpu_shader_half_float_fetch: \"scalar or vector of floating-point (incl. 16-bit OpTypeFloat) type\""
    ),
    Rule(
      "OpImageGather.Coordinate.Dimensions",
      Rule.Target.Operand("OpImageGather", 3, "Coordinate", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, 32L),
        Predicate.ImageCoordinateAtLeast(imageIndex = 2, extra = 0)
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageGather: \"as needed by the definition of Sampled Image\""
    ),
    Rule(
      "OpImageGather.Component",
      Rule.Target.Operand("OpImageGather", 4, "Component", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageGather: \"It must be a 32-bit integer type scalar.\""
    ),
    Rule(
      "OpImageDrefGather.IdResultType.Components",
      Rule.Target.Operand("OpImageDrefGather", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec(4L), Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageDrefGather: \"Result Type must be a vector of four components of floating-point type or integer type.\""
    ),
    Rule(
      "OpImageDrefGather.IdResultType.SampledType",
      Rule.Target.Operand("OpImageDrefGather", 0, "IdResultType", OperandQuantifier.One),
      Predicate.ComponentOfImage(valueIndex = -1, imageIndex = 2),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageDrefGather: \"Its components must be the same as Sampled Type of the underlying OpTypeImage (unless that underlying Sampled Type is OpTypeVoid).\""
    ),
    Rule(
      "OpImageDrefGather.SampledImage.Class",
      Rule.Target.Operand("OpImageDrefGather", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.SampledImage)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageDrefGather: \"Sampled Image must be an object whose type is OpTypeSampledImage.\""
    ),
    Rule(
      "OpImageDrefGather.SampledImage.Constraints",
      Rule.Target.Operand("OpImageDrefGather", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.Image(true, Vec(1L, 3L, 4L), Vec.empty, Vec(0L), Vec.empty, false),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageDrefGather: \"Its OpTypeImage must have a Dim of 2D, Cube, or Rect. The MS operand of the underlying OpTypeImage must be 0.\""
    ),
    Rule(
      "OpImageDrefGather.Coordinate",
      Rule.Target.Operand("OpImageDrefGather", 3, "Coordinate", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, 32L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageDrefGather: \"Coordinate must be a scalar or vector of 32-bit floating-point type.\" Exception: SPV_AMD_gpu_shader_half_float_fetch: \"scalar or vector of floating-point (incl. 16-bit OpTypeFloat) type\""
    ),
    Rule(
      "OpImageDrefGather.Coordinate.Dimensions",
      Rule.Target.Operand("OpImageDrefGather", 3, "Coordinate", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, 32L),
        Predicate.ImageCoordinateAtLeast(imageIndex = 2, extra = 0)
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageDrefGather: \"as needed by the definition of Sampled Image\""
    ),
    Rule(
      "OpImageDrefGather.Dref",
      Rule.Target.Operand("OpImageDrefGather", 4, "Dref", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(1L), Vec.empty, 32L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageDrefGather: \"It must be a 32-bit floating-point type scalar.\""
    ),
    Rule(
      "OpImageRead.Coordinate.Dimensions",
      Rule.Target.Operand("OpImageRead", 3, "Coordinate", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec.empty, Vec(32L), -1L),
        Predicate.ImageCoordinateAtLeast(imageIndex = 2, extra = 0)
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageRead: \"as needed by the definition of Image\""
    )
  )

  private def imageFetchGather_1: Vec[Rule] = Vec(
    Rule(
      "OpImageRead.Image.Format",
      Rule.Target.Operand("OpImageRead", 2, "Image", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.Image(false, Vec(0L, 1L, 2L, 3L, 4L, 5L), Vec.empty, Vec.empty, Vec.empty, false),
        Predicate.AnyOf(Vec(
          Predicate.Not(Predicate.ImageFormat(Vec(0L))),
          Predicate.HasCapability(Capability.StorageImageReadWithoutFormat.toLong),
          Predicate.HasCapability(Capability.Kernel.toLong)
        ))
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageRead: \"If the Image Dim operand is not SubpassData, the Image Format must not be Unknown, unless the StorageImageReadWithoutFormat or Kernel Capabilities were declared.\""
    ),
    Rule(
      "OpImageWrite.Image.Format",
      Rule.Target.Operand("OpImageWrite", 0, "Image", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.Not(Predicate.ImageFormat(Vec(0L))),
        Predicate.HasCapability(Capability.StorageImageWriteWithoutFormat.toLong),
        Predicate.HasCapability(Capability.Kernel.toLong)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageWrite: \"The Image Format must not be Unknown, unless the StorageImageWriteWithoutFormat or Kernel Capabilities were declared.\""
    ),
    Rule(
      "OpImageWrite.Coordinate.Dimensions",
      Rule.Target.Operand("OpImageWrite", 1, "Coordinate", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec.empty, Vec(32L), -1L),
        Predicate.ImageCoordinateAtLeast(imageIndex = 0, extra = 0)
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageWrite: \"as needed by the definition of Image\""
    )
  )

  private def imageSparse_0: Vec[Rule] = Vec(
    Rule(
      "OpImageSparseSampleImplicitLod.IdResultType.Struct",
      Rule.Target.Operand("OpImageSparseSampleImplicitLod", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.StructOf(2L, TypeClass.NonPointer))),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseSampleImplicitLod: \"Result Type must be an OpTypeStruct with two members.\""
    ),
    Rule(
      "OpImageSparseSampleImplicitLod.IdResultType.ResidencyCode",
      Rule.Target.Operand("OpImageSparseSampleImplicitLod", 0, "IdResultType", OperandQuantifier.One),
      Predicate.ResultMember(0, Vec(TypeCheck.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty))),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseSampleImplicitLod: \"type must be an integer type scalar\""
    ),
    Rule(
      "OpImageSparseSampleImplicitLod.IdResultType.Texel",
      Rule.Target.Operand("OpImageSparseSampleImplicitLod", 0, "IdResultType", OperandQuantifier.One),
      Predicate.ResultMember(1, Vec(TypeCheck.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec(4L), Vec.empty))),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseSampleImplicitLod: \"The second member must be a vector of four components of floating-point type or integer type.\""
    ),
    Rule(
      "OpImageSparseSampleImplicitLod.SampledImage.Class",
      Rule.Target.Operand("OpImageSparseSampleImplicitLod", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.SampledImage)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseSampleImplicitLod: \"Sampled Image must be an object whose type is OpTypeSampledImage.\""
    ),
    Rule(
      "OpImageSparseSampleImplicitLod.SampledImage.Constraints",
      Rule.Target.Operand("OpImageSparseSampleImplicitLod", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.Image(true, Vec(0L, 1L, 2L, 3L, 4L, 6L), Vec.empty, Vec(0L), Vec.empty, false),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseSampleImplicitLod: \"Its OpTypeImage must not have a Dim of Buffer. The MS operand of the underlying OpTypeImage must be 0.\""
    ),
    Rule(
      "OpImageSparseSampleImplicitLod.Coordinate.Type",
      Rule.Target.Operand("OpImageSparseSampleImplicitLod", 3, "Coordinate", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, 32L),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.Float16ImageAMD.toLong),
          Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L), -1L)
        ))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseSampleImplicitLod: \"Coordinate must be a scalar or vector of 32-bit floating-point type.\" Exception: SPV_AMD_gpu_shader_half_float_fetch: \"scalar or vector of floating-point (incl. 16-bit OpTypeFloat) type\""
    ),
    Rule(
      "OpImageSparseSampleImplicitLod.Coordinate.Dimensions",
      Rule.Target.Operand("OpImageSparseSampleImplicitLod", 3, "Coordinate", OperandQuantifier.One),
      Predicate.ImageCoordinateAtLeast(imageIndex = 2, extra = 0),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseSampleImplicitLod: \"as needed by the definition of Sampled Image\""
    ),
    Rule(
      "OpImageSparseSampleExplicitLod.IdResultType.Struct",
      Rule.Target.Operand("OpImageSparseSampleExplicitLod", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.StructOf(2L, TypeClass.NonPointer))),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseSampleExplicitLod: \"Result Type must be an OpTypeStruct with two members.\""
    ),
    Rule(
      "OpImageSparseSampleExplicitLod.IdResultType.ResidencyCode",
      Rule.Target.Operand("OpImageSparseSampleExplicitLod", 0, "IdResultType", OperandQuantifier.One),
      Predicate.ResultMember(0, Vec(TypeCheck.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty))),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseSampleExplicitLod: \"type must be an integer type scalar\""
    ),
    Rule(
      "OpImageSparseSampleExplicitLod.IdResultType.Texel",
      Rule.Target.Operand("OpImageSparseSampleExplicitLod", 0, "IdResultType", OperandQuantifier.One),
      Predicate.ResultMember(1, Vec(TypeCheck.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec(4L), Vec.empty))),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseSampleExplicitLod: \"The second member must be a vector of four components of floating-point type or integer type.\""
    ),
    Rule(
      "OpImageSparseSampleExplicitLod.SampledImage.Class",
      Rule.Target.Operand("OpImageSparseSampleExplicitLod", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.SampledImage)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseSampleExplicitLod: \"Sampled Image must be an object whose type is OpTypeSampledImage.\""
    ),
    Rule(
      "OpImageSparseSampleExplicitLod.SampledImage.Constraints",
      Rule.Target.Operand("OpImageSparseSampleExplicitLod", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.Image(true, Vec(0L, 1L, 2L, 3L, 4L, 6L), Vec.empty, Vec(0L), Vec.empty, false),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseSampleExplicitLod: \"Its OpTypeImage must not have a Dim of Buffer. The MS operand of the underlying OpTypeImage must be 0.\""
    ),
    Rule(
      "OpImageSparseSampleExplicitLod.Coordinate.Type",
      Rule.Target.Operand("OpImageSparseSampleExplicitLod", 3, "Coordinate", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec.empty, Vec(32L), -1L),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.Float16ImageAMD.toLong),
          Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L), -1L)
        ))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseSampleExplicitLod: \"Coordinate must be a scalar or vector of 32-bit floating-point type or 32-bit integer type.\" Exception: SPV_AMD_gpu_shader_half_float_fetch: \"scalar or vector of floating-point (incl. 16-bit OpTypeFloat) type\""
    ),
    Rule(
      "OpImageSparseSampleExplicitLod.Coordinate.Dimensions",
      Rule.Target.Operand("OpImageSparseSampleExplicitLod", 3, "Coordinate", OperandQuantifier.One),
      Predicate.ImageCoordinateAtLeast(imageIndex = 2, extra = 0),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseSampleExplicitLod: \"as needed by the definition of Sampled Image\""
    ),
    Rule(
      "OpImageSparseSampleExplicitLod.Coordinate.Kernel",
      Rule.Target.Operand("OpImageSparseSampleExplicitLod", 3, "Coordinate", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec(32L), -1L),
        Predicate.HasCapability(Capability.Kernel.toLong)
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseSampleExplicitLod: \"Unless the Kernel capability is declared, it must be floating point.\""
    ),
    Rule(
      "OpImageSparseSampleDrefImplicitLod.IdResultType.Struct",
      Rule.Target.Operand("OpImageSparseSampleDrefImplicitLod", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.StructOf(2L, TypeClass.NonPointer))),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseSampleDrefImplicitLod: \"Result Type must be an OpTypeStruct with two members.\""
    )
  )

  private def imageSparse_1: Vec[Rule] = Vec(
    Rule(
      "OpImageSparseSampleDrefImplicitLod.IdResultType.ResidencyCode",
      Rule.Target.Operand("OpImageSparseSampleDrefImplicitLod", 0, "IdResultType", OperandQuantifier.One),
      Predicate.ResultMember(0, Vec(TypeCheck.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty))),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseSampleDrefImplicitLod: \"type must be an integer type scalar\""
    ),
    Rule(
      "OpImageSparseSampleDrefImplicitLod.IdResultType.Texel",
      Rule.Target.Operand("OpImageSparseSampleDrefImplicitLod", 0, "IdResultType", OperandQuantifier.One),
      Predicate.ResultMember(1, Vec(TypeCheck.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec(1L), Vec.empty))),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseSampleDrefImplicitLod: \"The second member must be a scalar of integer type or floating-point type.\""
    ),
    Rule(
      "OpImageSparseSampleDrefImplicitLod.SampledImage.Class",
      Rule.Target.Operand("OpImageSparseSampleDrefImplicitLod", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.SampledImage)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseSampleDrefImplicitLod: \"Sampled Image must be an object whose type is OpTypeSampledImage.\""
    ),
    Rule(
      "OpImageSparseSampleDrefImplicitLod.SampledImage.Constraints",
      Rule.Target.Operand("OpImageSparseSampleDrefImplicitLod", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.Image(true, Vec(0L, 1L, 2L, 3L, 4L, 6L), Vec.empty, Vec(0L), Vec.empty, false),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseSampleDrefImplicitLod: \"Its OpTypeImage must not have a Dim of Buffer. The MS operand of the underlying OpTypeImage must be 0.\""
    ),
    Rule(
      "OpImageSparseSampleDrefImplicitLod.Coordinate.Type",
      Rule.Target.Operand("OpImageSparseSampleDrefImplicitLod", 3, "Coordinate", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, 32L),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.Float16ImageAMD.toLong),
          Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L), -1L)
        ))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseSampleDrefImplicitLod: \"Coordinate must be a scalar or vector of 32-bit floating-point type.\" Exception: SPV_AMD_gpu_shader_half_float_fetch: \"scalar or vector of floating-point (incl. 16-bit OpTypeFloat) type\""
    ),
    Rule(
      "OpImageSparseSampleDrefImplicitLod.Coordinate.Dimensions",
      Rule.Target.Operand("OpImageSparseSampleDrefImplicitLod", 3, "Coordinate", OperandQuantifier.One),
      Predicate.ImageCoordinateAtLeast(imageIndex = 2, extra = 0),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseSampleDrefImplicitLod: \"as needed by the definition of Sampled Image\""
    ),
    Rule(
      "OpImageSparseSampleDrefImplicitLod.Dref.Value",
      Rule.Target.Operand("OpImageSparseSampleDrefImplicitLod", 4, "Dref", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(1L), Vec.empty, 32L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseSampleDrefImplicitLod: \"It must be a 32-bit floating-point type scalar.\""
    ),
    Rule(
      "OpImageSparseSampleDrefExplicitLod.IdResultType.Struct",
      Rule.Target.Operand("OpImageSparseSampleDrefExplicitLod", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.StructOf(2L, TypeClass.NonPointer))),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseSampleDrefExplicitLod: \"Result Type must be an OpTypeStruct with two members.\""
    ),
    Rule(
      "OpImageSparseSampleDrefExplicitLod.IdResultType.ResidencyCode",
      Rule.Target.Operand("OpImageSparseSampleDrefExplicitLod", 0, "IdResultType", OperandQuantifier.One),
      Predicate.ResultMember(0, Vec(TypeCheck.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty))),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseSampleDrefExplicitLod: \"type must be an integer type scalar\""
    ),
    Rule(
      "OpImageSparseSampleDrefExplicitLod.IdResultType.Texel",
      Rule.Target.Operand("OpImageSparseSampleDrefExplicitLod", 0, "IdResultType", OperandQuantifier.One),
      Predicate.ResultMember(1, Vec(TypeCheck.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec(1L), Vec.empty))),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseSampleDrefExplicitLod: \"The second member must be a scalar of integer type or floating-point type.\""
    ),
    Rule(
      "OpImageSparseSampleDrefExplicitLod.SampledImage.Class",
      Rule.Target.Operand("OpImageSparseSampleDrefExplicitLod", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.SampledImage)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseSampleDrefExplicitLod: \"Sampled Image must be an object whose type is OpTypeSampledImage.\""
    ),
    Rule(
      "OpImageSparseSampleDrefExplicitLod.SampledImage.Constraints",
      Rule.Target.Operand("OpImageSparseSampleDrefExplicitLod", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.Image(true, Vec(0L, 1L, 2L, 3L, 4L, 6L), Vec.empty, Vec(0L), Vec.empty, false),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseSampleDrefExplicitLod: \"Its OpTypeImage must not have a Dim of Buffer. The MS operand of the underlying OpTypeImage must be 0.\""
    ),
    Rule(
      "OpImageSparseSampleDrefExplicitLod.Coordinate.Type",
      Rule.Target.Operand("OpImageSparseSampleDrefExplicitLod", 3, "Coordinate", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, 32L),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.Float16ImageAMD.toLong),
          Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L), -1L)
        ))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseSampleDrefExplicitLod: \"Coordinate must be a scalar or vector of 32-bit floating-point type.\" Exception: SPV_AMD_gpu_shader_half_float_fetch: \"scalar or vector of floating-point (incl. 16-bit OpTypeFloat) type\""
    ),
    Rule(
      "OpImageSparseSampleDrefExplicitLod.Coordinate.Dimensions",
      Rule.Target.Operand("OpImageSparseSampleDrefExplicitLod", 3, "Coordinate", OperandQuantifier.One),
      Predicate.ImageCoordinateAtLeast(imageIndex = 2, extra = 0),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseSampleDrefExplicitLod: \"as needed by the definition of Sampled Image\""
    ),
    Rule(
      "OpImageSparseSampleDrefExplicitLod.Dref.Value",
      Rule.Target.Operand("OpImageSparseSampleDrefExplicitLod", 4, "Dref", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(1L), Vec.empty, 32L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseSampleDrefExplicitLod: \"It must be a 32-bit floating-point type scalar.\""
    ),
    Rule(
      "OpImageSparseFetch.IdResultType.Struct",
      Rule.Target.Operand("OpImageSparseFetch", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.StructOf(2L, TypeClass.NonPointer))),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseFetch: \"Result Type must be an OpTypeStruct with two members.\""
    )
  )

  private def imageSparse_2: Vec[Rule] = Vec(
    Rule(
      "OpImageSparseFetch.IdResultType.ResidencyCode",
      Rule.Target.Operand("OpImageSparseFetch", 0, "IdResultType", OperandQuantifier.One),
      Predicate.ResultMember(0, Vec(TypeCheck.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty))),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseFetch: \"type must be an integer type scalar\""
    ),
    Rule(
      "OpImageSparseFetch.IdResultType.Texel",
      Rule.Target.Operand("OpImageSparseFetch", 0, "IdResultType", OperandQuantifier.One),
      Predicate.ResultMember(1, Vec(TypeCheck.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec(4L), Vec.empty))),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseFetch: \"The second member must be a vector of four components of floating-point type or integer type.\""
    ),
    Rule(
      "OpImageSparseFetch.Image.NotCube",
      Rule.Target.Operand("OpImageSparseFetch", 2, "Image", OperandQuantifier.One),
      Predicate.Image(false, Vec(0L, 1L, 2L, 4L, 5L, 6L), Vec.empty, Vec.empty, Vec.empty, false),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseFetch: \"Image must be an object whose type is OpTypeImage. Its Dim operand must not be Cube.\""
    ),
    Rule(
      "OpImageSparseFetch.Coordinate",
      Rule.Target.Operand("OpImageSparseFetch", 3, "Coordinate", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseFetch: \"Coordinate must be a 32-bit scalar or vector of integer type.\""
    ),
    Rule(
      "OpImageSparseFetch.Coordinate.Dimensions",
      Rule.Target.Operand("OpImageSparseFetch", 3, "Coordinate", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec(32L), -1L),
        Predicate.ImageCoordinateAtLeast(imageIndex = 2, extra = 0)
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseFetch: \"as needed by the definition of Sampled Image\""
    ),
    Rule(
      "OpImageSparseGather.IdResultType.Struct",
      Rule.Target.Operand("OpImageSparseGather", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.StructOf(2L, TypeClass.NonPointer))),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseGather: \"Result Type must be an OpTypeStruct with two members.\""
    ),
    Rule(
      "OpImageSparseGather.IdResultType.ResidencyCode",
      Rule.Target.Operand("OpImageSparseGather", 0, "IdResultType", OperandQuantifier.One),
      Predicate.ResultMember(0, Vec(TypeCheck.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty))),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseGather: \"type must be an integer type scalar\""
    ),
    Rule(
      "OpImageSparseGather.IdResultType.Texel",
      Rule.Target.Operand("OpImageSparseGather", 0, "IdResultType", OperandQuantifier.One),
      Predicate.ResultMember(1, Vec(TypeCheck.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec(4L), Vec.empty))),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseGather: \"The second member must be a vector of four components of floating-point type or integer type.\""
    ),
    Rule(
      "OpImageSparseGather.SampledImage.Class",
      Rule.Target.Operand("OpImageSparseGather", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.SampledImage)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseGather: \"Sampled Image must be an object whose type is OpTypeSampledImage.\""
    ),
    Rule(
      "OpImageSparseGather.SampledImage.Constraints",
      Rule.Target.Operand("OpImageSparseGather", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.Image(true, Vec(1L, 3L, 4L), Vec.empty, Vec.empty, Vec.empty, false),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseGather: \"Its OpTypeImage must have a Dim of 2D, Cube, or Rect.\""
    ),
    Rule(
      "OpImageSparseGather.Coordinate",
      Rule.Target.Operand("OpImageSparseGather", 3, "Coordinate", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, 32L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseGather: \"Coordinate must be a scalar or vector of 32-bit floating-point type.\""
    ),
    Rule(
      "OpImageSparseGather.Coordinate.Dimensions",
      Rule.Target.Operand("OpImageSparseGather", 3, "Coordinate", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, 32L),
        Predicate.ImageCoordinateAtLeast(imageIndex = 2, extra = 0)
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseGather: \"as needed by the definition of Sampled Image\""
    ),
    Rule(
      "OpImageSparseGather.Component",
      Rule.Target.Operand("OpImageSparseGather", 4, "Component", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseGather: \"It must be a 32-bit integer type scalar.\""
    ),
    Rule(
      "OpImageSparseDrefGather.IdResultType.Struct",
      Rule.Target.Operand("OpImageSparseDrefGather", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.StructOf(2L, TypeClass.NonPointer))),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseDrefGather: \"Result Type must be an OpTypeStruct with two members.\""
    ),
    Rule(
      "OpImageSparseDrefGather.IdResultType.ResidencyCode",
      Rule.Target.Operand("OpImageSparseDrefGather", 0, "IdResultType", OperandQuantifier.One),
      Predicate.ResultMember(0, Vec(TypeCheck.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty))),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseDrefGather: \"type must be an integer type scalar\""
    ),
    Rule(
      "OpImageSparseDrefGather.IdResultType.Texel",
      Rule.Target.Operand("OpImageSparseDrefGather", 0, "IdResultType", OperandQuantifier.One),
      Predicate.ResultMember(1, Vec(TypeCheck.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec(4L), Vec.empty))),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseDrefGather: \"The second member must be a vector of four components of floating-point type or integer type.\""
    )
  )

  private def imageSparse_3: Vec[Rule] = Vec(
    Rule(
      "OpImageSparseDrefGather.SampledImage.Class",
      Rule.Target.Operand("OpImageSparseDrefGather", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.SampledImage)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseDrefGather: \"Sampled Image must be an object whose type is OpTypeSampledImage.\""
    ),
    Rule(
      "OpImageSparseDrefGather.SampledImage.Constraints",
      Rule.Target.Operand("OpImageSparseDrefGather", 2, "Sampled Image", OperandQuantifier.One),
      Predicate.Image(true, Vec(1L, 3L, 4L), Vec.empty, Vec.empty, Vec.empty, false),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseDrefGather: \"Its OpTypeImage must have a Dim of 2D, Cube, or Rect.\""
    ),
    Rule(
      "OpImageSparseDrefGather.Coordinate",
      Rule.Target.Operand("OpImageSparseDrefGather", 3, "Coordinate", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, 32L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseDrefGather: \"Coordinate must be a scalar or vector of 32-bit floating-point type.\""
    ),
    Rule(
      "OpImageSparseDrefGather.Coordinate.Dimensions",
      Rule.Target.Operand("OpImageSparseDrefGather", 3, "Coordinate", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, 32L),
        Predicate.ImageCoordinateAtLeast(imageIndex = 2, extra = 0)
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseDrefGather: \"as needed by the definition of Sampled Image\""
    ),
    Rule(
      "OpImageSparseDrefGather.Dref",
      Rule.Target.Operand("OpImageSparseDrefGather", 4, "Dref", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(1L), Vec.empty, 32L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseDrefGather: \"It must be a 32-bit floating-point type scalar.\""
    ),
    Rule(
      "OpImageSparseTexelsResident.IdResultType",
      Rule.Target.Operand("OpImageSparseTexelsResident", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool)),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseTexelsResident: \"Result Type must be a Boolean type scalar.\""
    ),
    Rule(
      "OpImageSparseTexelsResident.ResidentCode",
      Rule.Target.Operand("OpImageSparseTexelsResident", 2, "Resident Code", OperandQuantifier.One),
      Predicate.SparseResidentCode,
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseTexelsResident: \"Resident Code is a value from an OpImageSparse\""
    ),
    Rule(
      "OpImageSparseRead.IdResultType.Struct",
      Rule.Target.Operand("OpImageSparseRead", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.StructOf(2L, TypeClass.NonPointer))),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseRead: \"Result Type must be an OpTypeStruct with two members.\""
    ),
    Rule(
      "OpImageSparseRead.IdResultType.ResidencyCode",
      Rule.Target.Operand("OpImageSparseRead", 0, "IdResultType", OperandQuantifier.One),
      Predicate.ResultMember(0, Vec(TypeCheck.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty))),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseRead: \"type must be an integer type scalar\""
    ),
    Rule(
      "OpImageSparseRead.IdResultType.Texel",
      Rule.Target.Operand("OpImageSparseRead", 0, "IdResultType", OperandQuantifier.One),
      Predicate.ResultMember(1, Vec(TypeCheck.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec.empty, Vec.empty))),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseRead: \"The second member must be a scalar or vector of floating-point type or integer type.\""
    ),
    Rule(
      "OpImageSparseRead.Image",
      Rule.Target.Operand("OpImageSparseRead", 2, "Image", OperandQuantifier.One),
      Predicate.Image(false, Vec.empty, Vec(2L), Vec.empty, Vec.empty, false),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseRead: \"Image must be an object whose type is OpTypeImage with a Sampled operand of 2.\""
    ),
    Rule(
      "OpImageSparseRead.Image.NotSubpass",
      Rule.Target.Operand("OpImageSparseRead", 2, "Image", OperandQuantifier.One),
      Predicate.Image(false, Vec(0L, 1L, 2L, 3L, 4L, 5L), Vec.empty, Vec.empty, Vec.empty, false),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseRead: \"The Image Dim operand must not be SubpassData.\""
    ),
    Rule(
      "OpImageSparseRead.Coordinate",
      Rule.Target.Operand("OpImageSparseRead", 3, "Coordinate", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec.empty, Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseRead: \"Coordinate must be a scalar or vector of 32-bit floating-point type or 32-bit integer type.\""
    ),
    Rule(
      "OpImageSparseRead.Coordinate.Dimensions",
      Rule.Target.Operand("OpImageSparseRead", 3, "Coordinate", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec.empty, Vec(32L), -1L),
        Predicate.ImageCoordinateAtLeast(imageIndex = 2, extra = 0)
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseRead: \"as needed by the definition of Image\""
    ),
    Rule(
      "OpImageSparseRead.Image.Format",
      Rule.Target.Operand("OpImageSparseRead", 2, "Image", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.Not(Predicate.ImageFormat(Vec(0L))),
        Predicate.HasCapability(Capability.StorageImageReadWithoutFormat.toLong),
        Predicate.HasCapability(Capability.Kernel.toLong)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpImageSparseRead: \"The Image Format must not be Unknown unless the StorageImageReadWithoutFormat or Kernel Capabilities were declared.\""
    )
  )

  private def imageSampledType: Vec[Rule] = Vec(
    Rule(
      "OpTypeSampledImage.ImageType.NotBuffer",
      Rule.Target.Operand("OpTypeSampledImage", 1, "Image Type", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.VersionAtLeast(1, 6),
        Predicate.Not(Predicate.Image(false, Vec(5L), Vec.empty, Vec.empty, Vec.empty, false))
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpTypeSampledImage: \"Additionally, starting with version 1.6, it must not have a Dim of Buffer.\""
    ),
    Rule(
      "OpSampledImage.Image.NotBuffer",
      Rule.Target.Operand("OpSampledImage", 2, "Image", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.VersionAtLeast(1, 6),
        Predicate.Not(Predicate.Image(false, Vec(5L), Vec.empty, Vec.empty, Vec.empty, false))
      ),
      Environments.All,
      "SPIR-V 1.6 rev 8, OpSampledImage: \"Additionally, starting with version 1.6, the Dim operand must not be Buffer.\""
    )
  )

  private def coreTypeDeclarations: Vec[Rule] = Vec(
    Rule(
      "OpTypeArray.Length",
      Rule.Target.Operand("OpTypeArray", 2, "Length", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Declares(Vec("OpConstant", "OpSpecConstant", "OpSpecConstantOp")),
        Predicate.ValueOf(Vec(TypeClass.Integer))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.6 Type-Declaration Instructions, OpTypeArray: \"Length must come from a constant instruction of an integer-type scalar whose value is at least 1.\""
    ),
    Rule(
      "OpTypeFunction.ParameterType",
      Rule.Target.Operand("OpTypeFunction", 2, "Parameter 0 Type, Parameter 1 Type, ...", OperandQuantifier.Repeated),
      Predicate.All(Vec(Predicate.IsType, Predicate.Not(Predicate.TypeOf(Vec(TypeClass.Void))))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.6 Type-Declaration Instructions, OpTypeFunction: \"It must not be OpTypeVoid\""
    ),
    Rule(
      "OpTypeForwardPointer.PointerType",
      Rule.Target.Operand("OpTypeForwardPointer", 0, "Pointer Type", OperandQuantifier.One),
      Predicate.Pointer(Vec.empty, Vec(TypeClass.Composite)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.6 Type-Declaration Instructions, OpTypeForwardPointer: \"Pointer Type is a forward reference to the result of an OpTypePointer.\""
    ),
    Rule(
      "OpTypeForwardPointer.PointerType.StorageClass",
      Rule.Target.Operand("OpTypeForwardPointer", 0, "Pointer Type", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.StorageClassIs(1)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.6 Type-Declaration Instructions, OpTypePointer: \"If there was a forward reference to this type from an OpTypeForwardPointer, the Storage Class of that instruction must equal the Storage Class of this instruction.\""
    )
  )

  private def coreAnnotation: Vec[Rule] = Vec(
    Rule(
      "OpGroupDecorate.DecorationGroup",
      Rule.Target.Operand("OpGroupDecorate", 0, "Decoration Group", OperandQuantifier.One),
      Predicate.Declares(Vec("OpDecorationGroup")),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.3 Annotation Instructions, OpGroupDecorate: \"Decoration Group is the <id> of an OpDecorationGroup instruction.\""
    ),
    Rule(
      "OpGroupDecorate.Targets",
      Rule.Target.Operand("OpGroupDecorate", 1, "Targets", OperandQuantifier.Repeated),
      Predicate.Not(Predicate.Declares(Vec("OpDecorationGroup"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.3 Annotation Instructions, OpGroupDecorate: \"The Targets list must not include the <id> of any OpDecorationGroup instruction.\""
    ),
    Rule(
      "OpGroupMemberDecorate.DecorationGroup",
      Rule.Target.Operand("OpGroupMemberDecorate", 0, "Decoration Group", OperandQuantifier.One),
      Predicate.Declares(Vec("OpDecorationGroup")),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.3 Annotation Instructions, OpGroupMemberDecorate: \"Decoration Group is the <id> of an OpDecorationGroup instruction.\""
    ),
    Rule(
      "OpGroupMemberDecorate.Targets",
      Rule.Target.Operand("OpGroupMemberDecorate", 1, "Targets", OperandQuantifier.Repeated),
      Predicate.Declares(Vec("OpTypeStruct")),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.3 Annotation Instructions, OpGroupMemberDecorate: \"Each <id> in the pair must be a target structure type\""
    ),
    Rule(
      "OpMemberDecorate.StructureType",
      Rule.Target.Operand("OpMemberDecorate", 0, "Structure Type", OperandQuantifier.One),
      Predicate.Declares(Vec("OpTypeStruct")),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.3 Annotation Instructions, OpMemberDecorate: \"Structure type is the <id> of a type from OpTypeStruct.\""
    ),
    Rule(
      "OpMemberDecorateString.StructType",
      Rule.Target.Operand("OpMemberDecorateString", 0, "Struct Type", OperandQuantifier.One),
      Predicate.Declares(Vec("OpTypeStruct")),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.3 Annotation Instructions, OpMemberDecorateString: \"Structure Type is the <id> of an OpTypeStruct.\""
    ),
    Rule(
      "OpDecorateId.Target",
      Rule.Target.Operand("OpDecorateId", 0, "Target", OperandQuantifier.One),
      Predicate.Not(Predicate.Declares(Vec("OpDecorationGroup"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.3 Annotation Instructions, OpDecorateId: \"Target must not be an OpDecorationGroup instruction.\""
    ),
    Rule(
      "OpDecorateString.Target",
      Rule.Target.Operand("OpDecorateString", 0, "Target", OperandQuantifier.One),
      Predicate.Not(Predicate.Declares(Vec("OpDecorationGroup"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.3 Annotation Instructions, OpDecorateString: \"It can potentially be any <id> that is a forward reference, except it must not be the <id> of an OpDecorationGroup.\""
    ),
    Rule(
      "OpDecorate.Decoration.ExtraOperands",
      Rule.Target.Operand("OpDecorate", 1, "Decoration", OperandQuantifier.One),
      Predicate.EnumerantParameters(ids = false),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.3 Annotation Instructions, OpDecorate: \"This instruction is only valid if the Decoration operand is a decoration that takes no Extra Operands, or takes Extra Operands that are not <id> operands.\""
    ),
    Rule(
      "OpDecorateId.Decoration.ExtraOperands",
      Rule.Target.Operand("OpDecorateId", 1, "Decoration", OperandQuantifier.One),
      Predicate.EnumerantParameters(ids = true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.3 Annotation Instructions, OpDecorateId: \"This instruction is only valid if the Decoration operand is a decoration that takes Extra Operands that are <id> operands.\""
    ),
    Rule(
      "OpDecorateString.Decoration.Parameters",
      Rule.Target.Operand("OpDecorateString", 1, "Decoration", OperandQuantifier.One),
      Predicate.EnumerantParameterKinds(Vec("LiteralString"), nonEmpty = true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.3 Annotation Instructions, OpDecorateString: \"Decoration is a decoration that takes at least one Literal operand, and has only Literal string operands.\""
    ),
    Rule(
      "OpMemberDecorateString.Decoration.Parameters",
      Rule.Target.Operand("OpMemberDecorateString", 2, "Decoration", OperandQuantifier.One),
      Predicate.EnumerantParameterKinds(Vec("LiteralString"), nonEmpty = true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.3 Annotation Instructions, OpMemberDecorateString: \"Decoration is a decoration that takes at least one Literal operand, and has only Literal string operands.\""
    )
  )

  private def coreModeSetting: Vec[Rule] = Vec(
    Rule(
      "OpEntryPoint.EntryPointFunction",
      Rule.Target.Operand("OpEntryPoint", 1, "Entry Point", OperandQuantifier.One),
      Predicate.Declares(Vec("OpFunction")),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.5 Mode-Setting Instructions, OpEntryPoint: \"Entry Point must be the Result <id> of an OpFunction instruction.\""
    ),
    Rule(
      "OpEntryPoint.InterfaceVariable",
      Rule.Target.Operand("OpEntryPoint", 3, "Interface", OperandQuantifier.Repeated),
      Predicate.All(Vec(
        Predicate.Declares(Vec("OpVariable", "OpUntypedVariableKHR")),
        Predicate.Not(Predicate.PointerStorageClass(Vec(StorageClass.Function)))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.5 Mode-Setting Instructions, OpEntryPoint: \"Interface is a list of <id> of global OpVariable instructions.\""
    ),
    Rule(
      "OpExecutionMode.EntryPoint",
      Rule.Target.Operand("OpExecutionMode", 0, "Entry Point", OperandQuantifier.One),
      Predicate.IsEntryPoint,
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.5 Mode-Setting Instructions, OpExecutionMode: \"Entry Point must be the Entry Point <id> operand of an OpEntryPoint instruction.\""
    ),
    Rule(
      "OpExecutionModeId.EntryPoint",
      Rule.Target.Operand("OpExecutionModeId", 0, "Entry Point", OperandQuantifier.One),
      Predicate.IsEntryPoint,
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.5 Mode-Setting Instructions, OpExecutionModeId: \"Entry Point must be the Entry Point <id> operand of an OpEntryPoint instruction.\""
    ),
    Rule(
      "OpExecutionMode.Mode",
      Rule.Target.Operand("OpExecutionMode", 1, "Mode", OperandQuantifier.One),
      Predicate.EnumerantParameters(ids = false),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.5 Mode-Setting Instructions, OpExecutionMode: \"This instruction is only valid if the Mode operand is an execution mode that takes no Extra Operands, or takes Extra Operands that are not <id> operands.\""
    ),
    Rule(
      "OpExecutionModeId.Mode",
      Rule.Target.Operand("OpExecutionModeId", 1, "Mode", OperandQuantifier.One),
      Predicate.EnumerantParameters(ids = true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.5 Mode-Setting Instructions, OpExecutionModeId: \"This instruction is only valid if the Mode operand is an execution mode that takes Extra Operands that are <id> operands. Otherwise, use OpExecutionMode.\""
    )
  )

  private def coreDerivative: Vec[Rule] = Vec(
    Rule(
      "OpDPdxFine.P",
      Rule.Target.Operand("OpDPdxFine", 2, "P", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.16 Derivative Instructions, OpDPdxFine: \"The type of P must be the same as Result Type.\""
    ),
    Rule(
      "OpDPdyFine.P",
      Rule.Target.Operand("OpDPdyFine", 2, "P", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.16 Derivative Instructions, OpDPdyFine: \"The type of P must be the same as Result Type.\""
    ),
    Rule(
      "OpDPdxCoarse.P",
      Rule.Target.Operand("OpDPdxCoarse", 2, "P", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.16 Derivative Instructions, OpDPdxCoarse: \"The type of P must be the same as Result Type.\""
    ),
    Rule(
      "OpDPdyCoarse.P",
      Rule.Target.Operand("OpDPdyCoarse", 2, "P", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.16 Derivative Instructions, OpDPdyCoarse: \"The type of P must be the same as Result Type.\""
    ),
    Rule(
      "OpFwidthFine.P",
      Rule.Target.Operand("OpFwidthFine", 2, "P", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.16 Derivative Instructions, OpFwidthFine: \"The type of P must be the same as Result Type.\""
    ),
    Rule(
      "OpFwidthCoarse.P",
      Rule.Target.Operand("OpFwidthCoarse", 2, "P", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.16 Derivative Instructions, OpFwidthCoarse: \"The type of P must be the same as Result Type.\""
    )
  )

  private def coreGeometryStreams: Vec[Rule] = Vec(
    Rule(
      "OpEmitStreamVertex.Stream",
      Rule.Target.Operand("OpEmitStreamVertex", 0, "Stream", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Declares(Vec("OpConstant", "OpSpecConstant", "OpSpecConstantOp", "OpConstantNull")),
        Predicate.ValueOf(Vec(TypeClass.Integer))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.19 Primitive Instructions, OpEmitStreamVertex: \"Stream must be an <id> of a constant instruction with a scalar integer type.\""
    ),
    Rule(
      "OpEndStreamPrimitive.Stream",
      Rule.Target.Operand("OpEndStreamPrimitive", 0, "Stream", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Declares(Vec("OpConstant", "OpSpecConstant", "OpSpecConstantOp", "OpConstantNull")),
        Predicate.ValueOf(Vec(TypeClass.Integer))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.19 Primitive Instructions, OpEndStreamPrimitive: \"Stream must be an <id> of a constant instruction with a scalar integer type.\""
    )
  )

  private def coreNamedBarrier: Vec[Rule] = Vec(
    Rule(
      "OpNamedBarrierInitialize.SubgroupCount",
      Rule.Target.Operand("OpNamedBarrierInitialize", 2, "Subgroup Count", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.20 Barrier Instructions, OpNamedBarrierInitialize: \"Subgroup Count must be a 32-bit integer type scalar representing the number of subgroups that must reach the current point of execution.\""
    ),
    Rule(
      "OpMemoryNamedBarrier.NamedBarrier",
      Rule.Target.Operand("OpMemoryNamedBarrier", 0, "Named Barrier", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeNamedBarrier"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.20 Barrier Instructions, OpMemoryNamedBarrier: \"Named Barrier must be the type OpTypeNamedBarrier.\""
    ),
    Rule(
      "OpNamedBarrierInitialize.IdResultType",
      Rule.Target.Operand("OpNamedBarrierInitialize", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Opaque("OpTypeNamedBarrier"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.20 Barrier Instructions, OpNamedBarrierInitialize: \"Result Type must be the type OpTypeNamedBarrier.\""
    )
  )

  private def coreLiteralSampler: Vec[Rule] = Vec(
    Rule(
      "OpConstantSampler.Param",
      Rule.Target.Operand("OpConstantSampler", 3, "Param", OperandQuantifier.One),
      Predicate.OneOf(Vec(0L, 1L)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.7 Constant-Creation Instructions, OpConstantSampler: \"Param is a 32-bit integer and is one of: 0: Non Normalized 1: Normalized\""
    ),
    Rule(
      "OpConstantSampler.IdResultType",
      Rule.Target.Operand("OpConstantSampler", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Sampler)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.7 Constant-Creation Instructions, OpConstantSampler: \"Result Type must be OpTypeSampler.\""
    )
  )

  private def coreMatrix: Vec[Rule] = Vec(
    Rule(
      "OpTranspose.Matrix.Type",
      Rule.Target.Operand("OpTranspose", 2, "Matrix", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Matrix)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.12 Composite Instructions, OpTranspose: \"Matrix must be an object of type OpTypeMatrix.\""
    ),
    Rule(
      "OpTranspose.Matrix.Component",
      Rule.Target.Operand("OpTranspose", 2, "Matrix", OperandQuantifier.One),
      Predicate.Relates(TypeRef.OperandScalar(2), TypeRef.ResultScalar, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.12 Composite Instructions, OpTranspose: \"The types of the scalar components in Matrix and Result Type must be the same.\""
    )
  )

  private def coreKernel: Vec[Rule] = Vec(
    Rule(
      "OpGenericPtrMemSemantics.Pointer",
      Rule.Target.Operand("OpGenericPtrMemSemantics", 2, "Pointer", OperandQuantifier.One),
      Predicate.Pointer(Vec(8L), Vec.empty),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8 Memory Instructions, OpGenericPtrMemSemantics: \"Pointer must point to Generic Storage Class.\""
    ),
    Rule(
      "OpGroupAsyncCopy.Destination",
      Rule.Target.Operand("OpGroupAsyncCopy", 3, "Destination", OperandQuantifier.One),
      Predicate.Pointer(Vec(4L, 5L), Vec.empty),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.21 Group and Subgroup Instructions, OpGroupAsyncCopy: \"Destination pointer Storage Class must be Workgroup or CrossWorkgroup.\""
    ),
    Rule(
      "OpGroupAsyncCopy.NumElements.Width",
      Rule.Target.Operand("OpGroupAsyncCopy", 5, "Num Elements", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.21 Group and Subgroup Instructions, OpGroupAsyncCopy: \"Stride and NumElements must be a 32-bit integer type scalar if the addressing model is Physical32 and 64 bit integer type scalar if the Addressing Model is Physical64.\""
    ),
    Rule(
      "OpGroupAsyncCopy.Stride.Width",
      Rule.Target.Operand("OpGroupAsyncCopy", 6, "Stride", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.21 Group and Subgroup Instructions, OpGroupAsyncCopy: \"Stride and NumElements must be a 32-bit integer type scalar if the addressing model is Physical32 and 64 bit integer type scalar if the Addressing Model is Physical64.\""
    ),
    Rule(
      "OpGroupAsyncCopy.Source",
      Rule.Target.Operand("OpGroupAsyncCopy", 4, "Source", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.PointsToSame(3)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.21 Group and Subgroup Instructions, OpGroupAsyncCopy: \"The type of Source must be the same as Destination.\""
    ),
    Rule(
      "OpGroupAsyncCopy.Event",
      Rule.Target.Operand("OpGroupAsyncCopy", 7, "Event", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeEvent"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.21 Group and Subgroup Instructions, OpGroupAsyncCopy: \"Event must have a type of OpTypeEvent.\""
    ),
    Rule(
      "OpGroupWaitEvents.EventsList",
      Rule.Target.Operand("OpGroupWaitEvents", 2, "Events List", OperandQuantifier.One),
      Predicate.Pointer(Vec.empty, Vec(TypeClass.Opaque("OpTypeEvent"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.21 Group and Subgroup Instructions, OpGroupWaitEvents: \"Events List must be a pointer to OpTypeEvent.\""
    ),
    Rule(
      "OpGroupWaitEvents.NumEvents",
      Rule.Target.Operand("OpGroupWaitEvents", 1, "Num Events", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.21 Group and Subgroup Instructions, OpGroupWaitEvents: \"Num Events must be a 32-bit integer type scalar.\""
    )
  )

  private def coreKernelLifetime: Vec[Rule] = Vec(
    Rule(
      "OpLifetimeStart.Pointer",
      Rule.Target.Operand("OpLifetimeStart", 0, "Pointer", OperandQuantifier.One),
      Predicate.Pointer(Vec(7L), Vec.empty),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.17 Control-Flow Instructions, OpLifetimeStart: \"Its type must be an OpTypePointer with Storage Class Function.\""
    ),
    Rule(
      "OpLifetimeStop.Pointer",
      Rule.Target.Operand("OpLifetimeStop", 0, "Pointer", OperandQuantifier.One),
      Predicate.Pointer(Vec(7L), Vec.empty),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.17 Control-Flow Instructions, OpLifetimeStop: \"Its type must be an OpTypePointer with Storage Class Function.\""
    )
  )

  private def coreAddresses: Vec[Rule] = Vec(
    Rule(
      "OpPtrDiff.Operand1",
      Rule.Target.Operand("OpPtrDiff", 2, "Operand 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Pointer)),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Operand(3), TypeAspect.Type, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8 Memory Instructions, OpPtrDiff: \"The types of Operand 1 and Operand 2 must be OpTypePointer of exactly the same type\""
    ),
    Rule(
      "OpPtrDiff.Operand2",
      Rule.Target.Operand("OpPtrDiff", 3, "Operand 2", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Pointer)),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(2), TypeAspect.Type, true)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8 Memory Instructions, OpPtrDiff: \"The types of Operand 1 and Operand 2 must be OpTypePointer of exactly the same type\""
    ),
    Rule(
      "OpSizeOf.Pointer",
      Rule.Target.Operand("OpSizeOf", 2, "Pointer", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Pointer)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.1 Miscellaneous Instructions, OpSizeOf: \"Pointer must point to a concrete type.\""
    ),
    Rule(
      "OpInBoundsPtrAccessChain.Element",
      Rule.Target.Operand("OpInBoundsPtrAccessChain", 3, "Element", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Integer)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8 Memory Instructions, OpPtrAccessChain: \"Element is treated as a signed count of elements E, relative to the original Base element B\""
    ),
    Rule(
      "OpPtrDiff.IdResultType",
      Rule.Target.Operand("OpPtrDiff", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8 Memory Instructions, OpPtrDiff: \"Result Type must be an integer type scalar.\""
    ),
    Rule(
      "OpInBoundsPtrAccessChain.Base",
      Rule.Target.Operand("OpInBoundsPtrAccessChain", 2, "Base", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.ValueOf(Vec(TypeClass.Pointer)),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.MaskedGatherScatterINTEL.toLong),
          Predicate.ValueOf(Vec(TypeClass.VectorOf(TypeClass.Pointer)))
        ))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8 Memory Instructions, OpAccessChain: \"Base must be a pointer.\" Exception: SPV_INTEL_masked_gather_scatter rev 1: \"Allow vector of physical pointer type to be used by OpVariable, OpAccessChain, OpInBoundsAccessChain, OpPtrAccessChain, OpInBoundsPtrAccessChain, OpPtrEqual, OpPtrNotEqual and OpPtrDiff instructions.\""
    ),
    Rule(
      "OpInBoundsPtrAccessChain.Indexes",
      Rule.Target.Operand("OpInBoundsPtrAccessChain", 4, "Indexes", OperandQuantifier.Repeated),
      Predicate.ValueOf(Vec(TypeClass.Integer)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8 Memory Instructions, OpAccessChain: \"Each index in Indexes must have a scalar integer type\""
    )
  )

  private def blockingPipes: Vec[Rule] = Vec(
    Rule(
      "OpReadPipeBlockingALTERA.Pipe",
      Rule.Target.Operand("OpReadPipeBlockingALTERA", 0, "Pipe", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypePipe"))),
      Environments.All,
      "SPV_ALTERA_blocking_pipes: \"Pipe must have a type of OpTypePipe with ReadOnly access qualifier.\""
    ),
    Rule(
      "OpWritePipeBlockingALTERA.Pipe",
      Rule.Target.Operand("OpWritePipeBlockingALTERA", 0, "Pipe", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypePipe"))),
      Environments.All,
      "SPV_ALTERA_blocking_pipes: \"Pipe must have a type of OpTypePipe with WriteOnly access qualifier.\""
    ),
    Rule(
      "OpReadPipeBlockingALTERA.Pointer",
      Rule.Target.Operand("OpReadPipeBlockingALTERA", 1, "Pointer", OperandQuantifier.One),
      Predicate.Pointer(Vec(8L), Vec.empty),
      Environments.All,
      "SPV_ALTERA_blocking_pipes: \"Pointer must have a type of OpTypePointer with the same data type as Pipe and a Generic Storage Class.\""
    ),
    Rule(
      "OpWritePipeBlockingALTERA.Pointer",
      Rule.Target.Operand("OpWritePipeBlockingALTERA", 1, "Pointer", OperandQuantifier.One),
      Predicate.Pointer(Vec(8L), Vec.empty),
      Environments.All,
      "SPV_ALTERA_blocking_pipes: \"Pointer must have a type of OpTypePointer with the same data type as Pipe and a Generic Storage Class.\""
    ),
    Rule(
      "OpReadPipeBlockingALTERA.PacketSize",
      Rule.Target.Operand("OpReadPipeBlockingALTERA", 2, "Packet Size", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_ALTERA_blocking_pipes: \"Packet Size must be a 32-bit integer type scalar that represents the size in bytes of each packet in the pipe.\""
    ),
    Rule(
      "OpWritePipeBlockingALTERA.PacketSize",
      Rule.Target.Operand("OpWritePipeBlockingALTERA", 2, "Packet Size", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_ALTERA_blocking_pipes: \"Packet Size must be a 32-bit integer type scalar that represents the size in bytes of each packet in the pipe.\""
    ),
    Rule(
      "OpReadPipeBlockingALTERA.PacketAlignment",
      Rule.Target.Operand("OpReadPipeBlockingALTERA", 3, "Packet Alignment", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_ALTERA_blocking_pipes: \"Packet Alignment must be a 32-bit integer type scalar that presents the alignment in bytes of each packet in the pipe.\""
    ),
    Rule(
      "OpWritePipeBlockingALTERA.PacketAlignment",
      Rule.Target.Operand("OpWritePipeBlockingALTERA", 3, "Packet Alignment", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_ALTERA_blocking_pipes: \"Packet Alignment must be a 32-bit integer type scalar that presents the alignment in bytes of each packet in the pipe.\""
    )
  )

  private def corePipes_0: Vec[Rule] = Vec(
    Rule(
      "OpReadPipe.IdResultType",
      Rule.Target.Operand("OpReadPipe", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpReadPipe: \"Result Type must be a 32-bit integer type scalar.\""
    ),
    Rule(
      "OpWritePipe.IdResultType",
      Rule.Target.Operand("OpWritePipe", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpWritePipe: \"Result Type must be a 32-bit integer type scalar.\""
    ),
    Rule(
      "OpReservedReadPipe.IdResultType",
      Rule.Target.Operand("OpReservedReadPipe", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpReservedReadPipe: \"Result Type must be a 32-bit integer type scalar.\""
    ),
    Rule(
      "OpReservedWritePipe.IdResultType",
      Rule.Target.Operand("OpReservedWritePipe", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpReservedWritePipe: \"Result Type must be a 32-bit integer type scalar.\""
    ),
    Rule(
      "OpGetNumPipePackets.IdResultType",
      Rule.Target.Operand("OpGetNumPipePackets", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpGetNumPipePackets: \"Result Type must be a 32-bit integer type scalar, which should be treated as an unsigned value.\""
    ),
    Rule(
      "OpGetMaxPipePackets.IdResultType",
      Rule.Target.Operand("OpGetMaxPipePackets", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpGetMaxPipePackets: \"Result Type must be a 32-bit integer type scalar, which should be treated as an unsigned value.\""
    ),
    Rule(
      "OpIsValidReserveId.IdResultType",
      Rule.Target.Operand("OpIsValidReserveId", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpIsValidReserveId: \"Result Type must be a Boolean type.\""
    ),
    Rule(
      "OpReserveReadPipePackets.IdResultType",
      Rule.Target.Operand("OpReserveReadPipePackets", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Opaque("OpTypeReserveId"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpReserveReadPipePackets: \"Result Type must be an OpTypeReserveId.\""
    ),
    Rule(
      "OpReserveWritePipePackets.IdResultType",
      Rule.Target.Operand("OpReserveWritePipePackets", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Opaque("OpTypeReserveId"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpReserveWritePipePackets: \"Result Type must be an OpTypeReserveId.\""
    ),
    Rule(
      "OpGroupReserveReadPipePackets.IdResultType",
      Rule.Target.Operand("OpGroupReserveReadPipePackets", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Opaque("OpTypeReserveId"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpGroupReserveReadPipePackets: \"Result Type must be an OpTypeReserveId.\""
    ),
    Rule(
      "OpGroupReserveWritePipePackets.IdResultType",
      Rule.Target.Operand("OpGroupReserveWritePipePackets", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Opaque("OpTypeReserveId"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpGroupReserveWritePipePackets: \"Result Type must be an OpTypeReserveId.\""
    ),
    Rule(
      "OpConstantPipeStorage.IdResultType",
      Rule.Target.Operand("OpConstantPipeStorage", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Opaque("OpTypePipeStorage"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpConstantPipeStorage: \"Result Type must be OpTypePipeStorage.\""
    ),
    Rule(
      "OpCreatePipeFromPipeStorage.IdResultType",
      Rule.Target.Operand("OpCreatePipeFromPipeStorage", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Opaque("OpTypePipe"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpCreatePipeFromPipeStorage: \"Result Type must be OpTypePipe.\""
    ),
    Rule(
      "OpReadPipe.Pointer",
      Rule.Target.Operand("OpReadPipe", 3, "Pointer", OperandQuantifier.One),
      Predicate.Pointer(Vec(8L), Vec.empty),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpReadPipe: \"Pointer must have a type of OpTypePointer with Storage Class Generic.\""
    ),
    Rule(
      "OpWritePipe.Pointer",
      Rule.Target.Operand("OpWritePipe", 3, "Pointer", OperandQuantifier.One),
      Predicate.Pointer(Vec(8L), Vec.empty),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpWritePipe: \"Pointer must have a type of OpTypePointer with Storage Class Generic.\""
    ),
    Rule(
      "OpReservedReadPipe.Pointer",
      Rule.Target.Operand("OpReservedReadPipe", 5, "Pointer", OperandQuantifier.One),
      Predicate.Pointer(Vec(8L), Vec.empty),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpReservedReadPipe: \"Pointer must have a type of OpTypePointer with Storage Class Generic.\""
    )
  )

  private def corePipes_1: Vec[Rule] = Vec(
    Rule(
      "OpReservedWritePipe.Pointer",
      Rule.Target.Operand("OpReservedWritePipe", 5, "Pointer", OperandQuantifier.One),
      Predicate.Pointer(Vec(8L), Vec.empty),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpReservedWritePipe: \"Pointer must have a type of OpTypePointer with Storage Class Generic.\""
    ),
    Rule(
      "OpReadPipe.Pipe",
      Rule.Target.Operand("OpReadPipe", 2, "Pipe", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypePipe"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpReadPipe: \"Pipe must have a type of OpTypePipe with ReadOnly access qualifier.\""
    ),
    Rule(
      "OpReservedReadPipe.Pipe",
      Rule.Target.Operand("OpReservedReadPipe", 2, "Pipe", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypePipe"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpReservedReadPipe: \"Pipe must have a type of OpTypePipe with ReadOnly access qualifier.\""
    ),
    Rule(
      "OpReserveReadPipePackets.Pipe",
      Rule.Target.Operand("OpReserveReadPipePackets", 2, "Pipe", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypePipe"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpReserveReadPipePackets: \"Pipe must have a type of OpTypePipe with ReadOnly access qualifier.\""
    ),
    Rule(
      "OpCommitReadPipe.Pipe",
      Rule.Target.Operand("OpCommitReadPipe", 0, "Pipe", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypePipe"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpCommitReadPipe: \"Pipe must have a type of OpTypePipe with ReadOnly access qualifier.\""
    ),
    Rule(
      "OpGroupReserveReadPipePackets.Pipe",
      Rule.Target.Operand("OpGroupReserveReadPipePackets", 3, "Pipe", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypePipe"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpGroupReserveReadPipePackets: \"Pipe must have a type of OpTypePipe with ReadOnly access qualifier.\""
    ),
    Rule(
      "OpGroupCommitReadPipe.Pipe",
      Rule.Target.Operand("OpGroupCommitReadPipe", 1, "Pipe", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypePipe"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpGroupCommitReadPipe: \"Pipe must have a type of OpTypePipe with ReadOnly access qualifier.\""
    ),
    Rule(
      "OpWritePipe.Pipe",
      Rule.Target.Operand("OpWritePipe", 2, "Pipe", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypePipe"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpWritePipe: \"Pipe must have a type of OpTypePipe with WriteOnly access qualifier.\""
    ),
    Rule(
      "OpReservedWritePipe.Pipe",
      Rule.Target.Operand("OpReservedWritePipe", 2, "Pipe", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypePipe"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpReservedWritePipe: \"Pipe must have a type of OpTypePipe with WriteOnly access qualifier.\""
    ),
    Rule(
      "OpReserveWritePipePackets.Pipe",
      Rule.Target.Operand("OpReserveWritePipePackets", 2, "Pipe", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypePipe"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpReserveWritePipePackets: \"Pipe must have a type of OpTypePipe with WriteOnly access qualifier.\""
    ),
    Rule(
      "OpCommitWritePipe.Pipe",
      Rule.Target.Operand("OpCommitWritePipe", 0, "Pipe", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypePipe"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpCommitWritePipe: \"Pipe must have a type of OpTypePipe with WriteOnly access qualifier.\""
    ),
    Rule(
      "OpGroupReserveWritePipePackets.Pipe",
      Rule.Target.Operand("OpGroupReserveWritePipePackets", 3, "Pipe", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypePipe"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpGroupReserveWritePipePackets: \"Pipe must have a type of OpTypePipe with WriteOnly access qualifier.\""
    ),
    Rule(
      "OpGroupCommitWritePipe.Pipe",
      Rule.Target.Operand("OpGroupCommitWritePipe", 1, "Pipe", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypePipe"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpGroupCommitWritePipe: \"Pipe must have a type of OpTypePipe with WriteOnly access qualifier.\""
    ),
    Rule(
      "OpGetNumPipePackets.Pipe",
      Rule.Target.Operand("OpGetNumPipePackets", 2, "Pipe", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypePipe"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpGetNumPipePackets: \"Pipe must have a type of OpTypePipe with ReadOnly or WriteOnly access qualifier.\""
    ),
    Rule(
      "OpGetMaxPipePackets.Pipe",
      Rule.Target.Operand("OpGetMaxPipePackets", 2, "Pipe", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypePipe"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpGetMaxPipePackets: \"Pipe must have a type of OpTypePipe with ReadOnly or WriteOnly access qualifier.\""
    ),
    Rule(
      "OpReservedReadPipe.ReserveId",
      Rule.Target.Operand("OpReservedReadPipe", 3, "Reserve Id", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeReserveId"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpReservedReadPipe: \"Reserve Id must have a type of OpTypeReserveId.\""
    )
  )

  private def corePipes_2: Vec[Rule] = Vec(
    Rule(
      "OpReservedWritePipe.ReserveId",
      Rule.Target.Operand("OpReservedWritePipe", 3, "Reserve Id", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeReserveId"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpReservedWritePipe: \"Reserve Id must have a type of OpTypeReserveId.\""
    ),
    Rule(
      "OpCommitReadPipe.ReserveId",
      Rule.Target.Operand("OpCommitReadPipe", 1, "Reserve Id", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeReserveId"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpCommitReadPipe: \"Reserve Id must have a type of OpTypeReserveId.\""
    ),
    Rule(
      "OpCommitWritePipe.ReserveId",
      Rule.Target.Operand("OpCommitWritePipe", 1, "Reserve Id", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeReserveId"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpCommitWritePipe: \"Reserve Id must have a type of OpTypeReserveId.\""
    ),
    Rule(
      "OpGroupCommitReadPipe.ReserveId",
      Rule.Target.Operand("OpGroupCommitReadPipe", 2, "Reserve Id", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeReserveId"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpGroupCommitReadPipe: \"Reserve Id must have a type of OpTypeReserveId.\""
    ),
    Rule(
      "OpGroupCommitWritePipe.ReserveId",
      Rule.Target.Operand("OpGroupCommitWritePipe", 2, "Reserve Id", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeReserveId"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpGroupCommitWritePipe: \"Reserve Id must have a type of OpTypeReserveId.\""
    ),
    Rule(
      "OpIsValidReserveId.ReserveId",
      Rule.Target.Operand("OpIsValidReserveId", 2, "Reserve Id", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeReserveId"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpIsValidReserveId: \"Reserve Id must have a type of OpTypeReserveId.\""
    ),
    Rule(
      "OpReadPipe.PacketSize",
      Rule.Target.Operand("OpReadPipe", 4, "Packet Size", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpReadPipe: \"Packet Size must be a 32-bit integer type scalar that represents the size in bytes of each packet in the pipe.\""
    ),
    Rule(
      "OpReadPipe.PacketAlignment",
      Rule.Target.Operand("OpReadPipe", 5, "Packet Alignment", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpReadPipe: \"Packet Alignment must be a 32-bit integer type scalar that represents the alignment in bytes of each packet in the pipe.\""
    ),
    Rule(
      "OpWritePipe.PacketSize",
      Rule.Target.Operand("OpWritePipe", 4, "Packet Size", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpWritePipe: \"Packet Size must be a 32-bit integer type scalar that represents the size in bytes of each packet in the pipe.\""
    ),
    Rule(
      "OpWritePipe.PacketAlignment",
      Rule.Target.Operand("OpWritePipe", 5, "Packet Alignment", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpWritePipe: \"Packet Alignment must be a 32-bit integer type scalar that represents the alignment in bytes of each packet in the pipe.\""
    ),
    Rule(
      "OpReservedReadPipe.PacketSize",
      Rule.Target.Operand("OpReservedReadPipe", 6, "Packet Size", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpReservedReadPipe: \"Packet Size must be a 32-bit integer type scalar that represents the size in bytes of each packet in the pipe.\""
    ),
    Rule(
      "OpReservedReadPipe.PacketAlignment",
      Rule.Target.Operand("OpReservedReadPipe", 7, "Packet Alignment", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpReservedReadPipe: \"Packet Alignment must be a 32-bit integer type scalar that represents the alignment in bytes of each packet in the pipe.\""
    ),
    Rule(
      "OpReservedWritePipe.PacketSize",
      Rule.Target.Operand("OpReservedWritePipe", 6, "Packet Size", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpReservedWritePipe: \"Packet Size must be a 32-bit integer type scalar that represents the size in bytes of each packet in the pipe.\""
    ),
    Rule(
      "OpReservedWritePipe.PacketAlignment",
      Rule.Target.Operand("OpReservedWritePipe", 7, "Packet Alignment", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpReservedWritePipe: \"Packet Alignment must be a 32-bit integer type scalar that represents the alignment in bytes of each packet in the pipe.\""
    ),
    Rule(
      "OpReserveReadPipePackets.PacketSize",
      Rule.Target.Operand("OpReserveReadPipePackets", 4, "Packet Size", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpReserveReadPipePackets: \"Packet Size must be a 32-bit integer type scalar that represents the size in bytes of each packet in the pipe.\""
    ),
    Rule(
      "OpReserveReadPipePackets.PacketAlignment",
      Rule.Target.Operand("OpReserveReadPipePackets", 5, "Packet Alignment", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpReserveReadPipePackets: \"Packet Alignment must be a 32-bit integer type scalar that represents the alignment in bytes of each packet in the pipe.\""
    )
  )

  private def corePipes_3: Vec[Rule] = Vec(
    Rule(
      "OpReserveWritePipePackets.PacketSize",
      Rule.Target.Operand("OpReserveWritePipePackets", 4, "Packet Size", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpReserveWritePipePackets: \"Packet Size must be a 32-bit integer type scalar that represents the size in bytes of each packet in the pipe.\""
    ),
    Rule(
      "OpReserveWritePipePackets.PacketAlignment",
      Rule.Target.Operand("OpReserveWritePipePackets", 5, "Packet Alignment", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpReserveWritePipePackets: \"Packet Alignment must be a 32-bit integer type scalar that represents the alignment in bytes of each packet in the pipe.\""
    ),
    Rule(
      "OpCommitReadPipe.PacketSize",
      Rule.Target.Operand("OpCommitReadPipe", 2, "Packet Size", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpCommitReadPipe: \"Packet Size must be a 32-bit integer type scalar that represents the size in bytes of each packet in the pipe.\""
    ),
    Rule(
      "OpCommitReadPipe.PacketAlignment",
      Rule.Target.Operand("OpCommitReadPipe", 3, "Packet Alignment", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpCommitReadPipe: \"Packet Alignment must be a 32-bit integer type scalar that represents the alignment in bytes of each packet in the pipe.\""
    ),
    Rule(
      "OpCommitWritePipe.PacketSize",
      Rule.Target.Operand("OpCommitWritePipe", 2, "Packet Size", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpCommitWritePipe: \"Packet Size must be a 32-bit integer type scalar that represents the size in bytes of each packet in the pipe.\""
    ),
    Rule(
      "OpCommitWritePipe.PacketAlignment",
      Rule.Target.Operand("OpCommitWritePipe", 3, "Packet Alignment", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpCommitWritePipe: \"Packet Alignment must be a 32-bit integer type scalar that represents the alignment in bytes of each packet in the pipe.\""
    ),
    Rule(
      "OpGetNumPipePackets.PacketSize",
      Rule.Target.Operand("OpGetNumPipePackets", 3, "Packet Size", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpGetNumPipePackets: \"Packet Size must be a 32-bit integer type scalar that represents the size in bytes of each packet in the pipe.\""
    ),
    Rule(
      "OpGetNumPipePackets.PacketAlignment",
      Rule.Target.Operand("OpGetNumPipePackets", 4, "Packet Alignment", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpGetNumPipePackets: \"Packet Alignment must be a 32-bit integer type scalar that represents the alignment in bytes of each packet in the pipe.\""
    ),
    Rule(
      "OpGetMaxPipePackets.PacketSize",
      Rule.Target.Operand("OpGetMaxPipePackets", 3, "Packet Size", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpGetMaxPipePackets: \"Packet Size must be a 32-bit integer type scalar that represents the size in bytes of each packet in the pipe.\""
    ),
    Rule(
      "OpGetMaxPipePackets.PacketAlignment",
      Rule.Target.Operand("OpGetMaxPipePackets", 4, "Packet Alignment", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpGetMaxPipePackets: \"Packet Alignment must be a 32-bit integer type scalar that represents the alignment in bytes of each packet in the pipe.\""
    ),
    Rule(
      "OpGroupReserveReadPipePackets.PacketSize",
      Rule.Target.Operand("OpGroupReserveReadPipePackets", 5, "Packet Size", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpGroupReserveReadPipePackets: \"Packet Size must be a 32-bit integer type scalar that represents the size in bytes of each packet in the pipe.\""
    ),
    Rule(
      "OpGroupReserveReadPipePackets.PacketAlignment",
      Rule.Target.Operand("OpGroupReserveReadPipePackets", 6, "Packet Alignment", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpGroupReserveReadPipePackets: \"Packet Alignment must be a 32-bit integer type scalar that represents the alignment in bytes of each packet in the pipe.\""
    ),
    Rule(
      "OpGroupReserveWritePipePackets.PacketSize",
      Rule.Target.Operand("OpGroupReserveWritePipePackets", 5, "Packet Size", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpGroupReserveWritePipePackets: \"Packet Size must be a 32-bit integer type scalar that represents the size in bytes of each packet in the pipe.\""
    ),
    Rule(
      "OpGroupReserveWritePipePackets.PacketAlignment",
      Rule.Target.Operand("OpGroupReserveWritePipePackets", 6, "Packet Alignment", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpGroupReserveWritePipePackets: \"Packet Alignment must be a 32-bit integer type scalar that represents the alignment in bytes of each packet in the pipe.\""
    ),
    Rule(
      "OpGroupCommitReadPipe.PacketSize",
      Rule.Target.Operand("OpGroupCommitReadPipe", 3, "Packet Size", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpGroupCommitReadPipe: \"Packet Size must be a 32-bit integer type scalar that represents the size in bytes of each packet in the pipe.\""
    ),
    Rule(
      "OpGroupCommitReadPipe.PacketAlignment",
      Rule.Target.Operand("OpGroupCommitReadPipe", 4, "Packet Alignment", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpGroupCommitReadPipe: \"Packet Alignment must be a 32-bit integer type scalar that represents the alignment in bytes of each packet in the pipe.\""
    )
  )

  private def corePipes_4: Vec[Rule] = Vec(
    Rule(
      "OpGroupCommitWritePipe.PacketSize",
      Rule.Target.Operand("OpGroupCommitWritePipe", 3, "Packet Size", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpGroupCommitWritePipe: \"Packet Size must be a 32-bit integer type scalar that represents the size in bytes of each packet in the pipe.\""
    ),
    Rule(
      "OpGroupCommitWritePipe.PacketAlignment",
      Rule.Target.Operand("OpGroupCommitWritePipe", 4, "Packet Alignment", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpGroupCommitWritePipe: \"Packet Alignment must be a 32-bit integer type scalar that represents the alignment in bytes of each packet in the pipe.\""
    ),
    Rule(
      "OpReservedReadPipe.Index",
      Rule.Target.Operand("OpReservedReadPipe", 4, "Index", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpReservedReadPipe: \"Index must be a 32-bit integer type scalar, which is treated as an unsigned value.\""
    ),
    Rule(
      "OpReservedWritePipe.Index",
      Rule.Target.Operand("OpReservedWritePipe", 4, "Index", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpReservedWritePipe: \"Index must be a 32-bit integer type scalar, which is treated as an unsigned value.\""
    ),
    Rule(
      "OpReserveReadPipePackets.NumPackets",
      Rule.Target.Operand("OpReserveReadPipePackets", 3, "Num Packets", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpReserveReadPipePackets: \"Num Packets must be a 32-bit integer type scalar, which is treated as an unsigned value.\""
    ),
    Rule(
      "OpReserveWritePipePackets.NumPackets",
      Rule.Target.Operand("OpReserveWritePipePackets", 3, "Num Packets", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpReserveWritePipePackets: \"Num Packets must be a 32-bit OpTypeInt which is treated as an unsigned value.\""
    ),
    Rule(
      "OpGroupReserveReadPipePackets.NumPackets",
      Rule.Target.Operand("OpGroupReserveReadPipePackets", 4, "Num Packets", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpGroupReserveReadPipePackets: \"Num Packets must be a 32-bit integer type scalar, which is treated as an unsigned value.\""
    ),
    Rule(
      "OpGroupReserveWritePipePackets.NumPackets",
      Rule.Target.Operand("OpGroupReserveWritePipePackets", 4, "Num Packets", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpGroupReserveWritePipePackets: \"Num Packets must be a 32-bit integer type scalar, which is treated as an unsigned value.\""
    )
  )

  private def corePipeStorage: Vec[Rule] = Vec(
    Rule(
      "OpCreatePipeFromPipeStorage.PipeStorage",
      Rule.Target.Operand("OpCreatePipeFromPipeStorage", 2, "Pipe Storage", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypePipeStorage"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.23 Pipe Instructions, OpCreatePipeFromPipeStorage: \"Pipe Storage must be a pipe-storage object created from OpConstantPipeStorage.\""
    )
  )

  private def coreDeviceEnqueue_0: Vec[Rule] = Vec(
    Rule(
      "OpEnqueueMarker.NumEvents",
      Rule.Target.Operand("OpEnqueueMarker", 3, "Num Events", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpEnqueueMarker: \"Num Events specifies the number of event objects in the wait list pointed to by Wait Events and must be a 32-bit integer type scalar, which is treated as an unsigned integer.\""
    ),
    Rule(
      "OpEnqueueMarker.WaitEvents",
      Rule.Target.Operand("OpEnqueueMarker", 4, "Wait Events", OperandQuantifier.One),
      Predicate.Pointer(Vec.empty, Vec(TypeClass.Opaque("OpTypeDeviceEvent"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpEnqueueMarker: \"Wait Events specifies the list of wait event objects and must be a pointer to OpTypeDeviceEvent.\""
    ),
    Rule(
      "OpEnqueueMarker.RetEvent",
      Rule.Target.Operand("OpEnqueueMarker", 5, "Ret Event", OperandQuantifier.One),
      Predicate.Pointer(Vec.empty, Vec(TypeClass.Opaque("OpTypeDeviceEvent"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpEnqueueMarker: \"It must have a type of OpTypePointer to OpTypeDeviceEvent.\""
    ),
    Rule(
      "OpEnqueueKernel.NumEvents",
      Rule.Target.Operand("OpEnqueueKernel", 5, "Num Events", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpEnqueueKernel: \"Num Events specifies the number of event objects in the wait list pointed to by Wait Events and must be 32-bit integer type scalar, which is treated as an unsigned integer.\""
    ),
    Rule(
      "OpEnqueueKernel.Flags",
      Rule.Target.Operand("OpEnqueueKernel", 3, "Flags", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpEnqueueKernel: \"Flags must be an integer type scalar.\""
    ),
    Rule(
      "OpEnqueueKernel.WaitEvents",
      Rule.Target.Operand("OpEnqueueKernel", 6, "Wait Events", OperandQuantifier.One),
      Predicate.Pointer(Vec.empty, Vec(TypeClass.Opaque("OpTypeDeviceEvent"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpEnqueueKernel: \"Wait Events specifies the list of wait event objects and must be a pointer to OpTypeDeviceEvent.\""
    ),
    Rule(
      "OpEnqueueKernel.RetEvent",
      Rule.Target.Operand("OpEnqueueKernel", 7, "Ret Event", OperandQuantifier.One),
      Predicate.Pointer(Vec.empty, Vec(TypeClass.Opaque("OpTypeDeviceEvent"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpEnqueueKernel: \"Ret Event must be a pointer to OpTypeDeviceEvent which gets implicitly retained by this instruction.\""
    ),
    Rule(
      "OpSetUserEventStatus.Status",
      Rule.Target.Operand("OpSetUserEventStatus", 1, "Status", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpSetUserEventStatus: \"Status must have a type of 32-bit OpTypeInt treated as a signed integer.\""
    ),
    Rule(
      "OpSetUserEventStatus.Event",
      Rule.Target.Operand("OpSetUserEventStatus", 0, "Event", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeDeviceEvent"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpSetUserEventStatus: \"Event must have a type of OpTypeDeviceEvent that was produced by OpCreateUserEvent.\""
    ),
    Rule(
      "OpIsValidEvent.Event",
      Rule.Target.Operand("OpIsValidEvent", 2, "Event", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeDeviceEvent"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpIsValidEvent: \"Event must have a type of OpTypeDeviceEvent\""
    ),
    Rule(
      "OpCaptureEventProfilingInfo.Event",
      Rule.Target.Operand("OpCaptureEventProfilingInfo", 0, "Event", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeDeviceEvent"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpCaptureEventProfilingInfo: \"Event must have a type of OpTypeDeviceEvent that was produced by OpEnqueueKernel or OpEnqueueMarker.\""
    ),
    Rule(
      "OpCaptureEventProfilingInfo.ProfilingInfo",
      Rule.Target.Operand("OpCaptureEventProfilingInfo", 1, "Profiling Info", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpCaptureEventProfilingInfo: \"Profiling Info must be an integer type scalar.\""
    ),
    Rule(
      "OpCaptureEventProfilingInfo.Value",
      Rule.Target.Operand("OpCaptureEventProfilingInfo", 2, "Value", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Pointer(Vec(5L), Vec.empty),
        Predicate.TypeShape(TypeRef.OperandPointee(2), Vec(TypeClass.Integer), Vec(1L), Vec(8L), -1L)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpCaptureEventProfilingInfo: \"Value must be a pointer to a scalar 8-bit integer type in the CrossWorkgroup Storage Class.\""
    ),
    Rule(
      "OpBuildNDRange.LocalWorkSize",
      Rule.Target.Operand("OpBuildNDRange", 3, "LocalWorkSize", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.SameAs(2)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpBuildNDRange: \"The type of LocalWorkSize must be the same as GlobalWorkSize.\""
    ),
    Rule(
      "OpBuildNDRange.GlobalWorkOffset",
      Rule.Target.Operand("OpBuildNDRange", 4, "GlobalWorkOffset", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.SameAs(2)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpBuildNDRange: \"The type of GlobalWorkOffset must be the same as GlobalWorkSize.\""
    ),
    Rule(
      "OpEnqueueKernel.Invoke",
      Rule.Target.Operand("OpEnqueueKernel", 8, "Invoke", OperandQuantifier.One),
      Predicate.Declares(Vec("OpFunction")),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpEnqueueKernel: \"Invoke must be an OpFunction whose OpTypeFunction operand has:\""
    )
  )

  private def coreDeviceEnqueue_1: Vec[Rule] = Vec(
    Rule(
      "OpGetKernelNDrangeSubGroupCount.Invoke",
      Rule.Target.Operand("OpGetKernelNDrangeSubGroupCount", 3, "Invoke", OperandQuantifier.One),
      Predicate.Declares(Vec("OpFunction")),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpGetKernelNDrangeSubGroupCount: \"Invoke must be an OpFunction whose OpTypeFunction operand has:\""
    ),
    Rule(
      "OpGetKernelNDrangeMaxSubGroupSize.Invoke",
      Rule.Target.Operand("OpGetKernelNDrangeMaxSubGroupSize", 3, "Invoke", OperandQuantifier.One),
      Predicate.Declares(Vec("OpFunction")),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpGetKernelNDrangeMaxSubGroupSize: \"Invoke must be an OpFunction whose OpTypeFunction operand has:\""
    ),
    Rule(
      "OpGetKernelWorkGroupSize.Invoke",
      Rule.Target.Operand("OpGetKernelWorkGroupSize", 2, "Invoke", OperandQuantifier.One),
      Predicate.Declares(Vec("OpFunction")),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpGetKernelWorkGroupSize: \"Invoke must be an OpFunction whose OpTypeFunction operand has:\""
    ),
    Rule(
      "OpGetKernelPreferredWorkGroupSizeMultiple.Invoke",
      Rule.Target.Operand("OpGetKernelPreferredWorkGroupSizeMultiple", 2, "Invoke", OperandQuantifier.One),
      Predicate.Declares(Vec("OpFunction")),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpGetKernelPreferredWorkGroupSizeMultiple: \"Invoke must be an OpFunction whose OpTypeFunction operand has:\""
    ),
    Rule(
      "OpEnqueueKernel.ParamSize",
      Rule.Target.Operand("OpEnqueueKernel", 10, "Param Size", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpEnqueueKernel: \"Param Size is the size in bytes of the memory pointed to by Param and must be a 32-bit integer type scalar, which is treated as an unsigned integer.\""
    ),
    Rule(
      "OpEnqueueKernel.ParamAlign",
      Rule.Target.Operand("OpEnqueueKernel", 11, "Param Align", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpEnqueueKernel: \"Param Align is the alignment of Param and must be a 32-bit integer type scalar, which is treated as an unsigned integer.\""
    ),
    Rule(
      "OpGetKernelNDrangeSubGroupCount.ParamSize",
      Rule.Target.Operand("OpGetKernelNDrangeSubGroupCount", 5, "Param Size", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpGetKernelNDrangeSubGroupCount: \"Param Size is the size in bytes of the memory pointed to by Param and must be a 32-bit integer type scalar, which is treated as an unsigned integer.\""
    ),
    Rule(
      "OpGetKernelNDrangeSubGroupCount.ParamAlign",
      Rule.Target.Operand("OpGetKernelNDrangeSubGroupCount", 6, "Param Align", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpGetKernelNDrangeSubGroupCount: \"Param Align is the alignment of Param and must be a 32-bit integer type scalar, which is treated as an unsigned integer.\""
    ),
    Rule(
      "OpGetKernelNDrangeMaxSubGroupSize.ParamSize",
      Rule.Target.Operand("OpGetKernelNDrangeMaxSubGroupSize", 5, "Param Size", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpGetKernelNDrangeMaxSubGroupSize: \"Param Size is the size in bytes of the memory pointed to by Param and must be a 32-bit integer type scalar, which is treated as an unsigned integer.\""
    ),
    Rule(
      "OpGetKernelNDrangeMaxSubGroupSize.ParamAlign",
      Rule.Target.Operand("OpGetKernelNDrangeMaxSubGroupSize", 6, "Param Align", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpGetKernelNDrangeMaxSubGroupSize: \"Param Align is the alignment of Param and must be a 32-bit integer type scalar, which is treated as an unsigned integer.\""
    ),
    Rule(
      "OpGetKernelWorkGroupSize.ParamSize",
      Rule.Target.Operand("OpGetKernelWorkGroupSize", 4, "Param Size", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpGetKernelWorkGroupSize: \"Param Size is the size in bytes of the memory pointed to by Param and must be a 32-bit integer type scalar, which is treated as an unsigned integer.\""
    ),
    Rule(
      "OpGetKernelWorkGroupSize.ParamAlign",
      Rule.Target.Operand("OpGetKernelWorkGroupSize", 5, "Param Align", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpGetKernelWorkGroupSize: \"Param Align is the alignment of Param and must be a 32-bit integer type scalar, which is treated as an unsigned integer.\""
    ),
    Rule(
      "OpGetKernelPreferredWorkGroupSizeMultiple.ParamSize",
      Rule.Target.Operand("OpGetKernelPreferredWorkGroupSizeMultiple", 4, "Param Size", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpGetKernelPreferredWorkGroupSizeMultiple: \"Param Size is the size in bytes of the memory pointed to by Param and must be a 32-bit integer type scalar, which is treated as an unsigned integer.\""
    ),
    Rule(
      "OpGetKernelPreferredWorkGroupSizeMultiple.ParamAlign",
      Rule.Target.Operand("OpGetKernelPreferredWorkGroupSizeMultiple", 5, "Param Align", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpGetKernelPreferredWorkGroupSizeMultiple: \"Param Align is the alignment of Param and must be a 32-bit integer type scalar, which is treated as an unsigned integer.\""
    ),
    Rule(
      "OpEnqueueMarker.IdResultType",
      Rule.Target.Operand("OpEnqueueMarker", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpEnqueueMarker: \"Result Type must be a 32-bit integer type scalar.\""
    ),
    Rule(
      "OpEnqueueKernel.IdResultType",
      Rule.Target.Operand("OpEnqueueKernel", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpEnqueueKernel: \"Result Type must be a 32-bit integer type scalar.\""
    )
  )

  private def coreDeviceEnqueue_2: Vec[Rule] = Vec(
    Rule(
      "OpGetKernelNDrangeSubGroupCount.IdResultType",
      Rule.Target.Operand("OpGetKernelNDrangeSubGroupCount", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpGetKernelNDrangeSubGroupCount: \"Result Type must be a 32-bit integer type scalar.\""
    ),
    Rule(
      "OpGetKernelNDrangeMaxSubGroupSize.IdResultType",
      Rule.Target.Operand("OpGetKernelNDrangeMaxSubGroupSize", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpGetKernelNDrangeMaxSubGroupSize: \"Result Type must be a 32-bit integer type scalar.\""
    ),
    Rule(
      "OpGetKernelWorkGroupSize.IdResultType",
      Rule.Target.Operand("OpGetKernelWorkGroupSize", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpGetKernelWorkGroupSize: \"Result Type must be a 32-bit integer type scalar.\""
    ),
    Rule(
      "OpGetKernelPreferredWorkGroupSizeMultiple.IdResultType",
      Rule.Target.Operand("OpGetKernelPreferredWorkGroupSizeMultiple", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpGetKernelPreferredWorkGroupSizeMultiple: \"Result Type must be a 32-bit integer type scalar.\""
    ),
    Rule(
      "OpEnqueueMarker.Queue",
      Rule.Target.Operand("OpEnqueueMarker", 2, "Queue", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeQueue"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpEnqueueMarker: \"Queue must be of the type OpTypeQueue.\""
    ),
    Rule(
      "OpEnqueueKernel.Queue",
      Rule.Target.Operand("OpEnqueueKernel", 2, "Queue", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeQueue"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpEnqueueKernel: \"Queue must be of the type OpTypeQueue.\""
    ),
    Rule(
      "OpEnqueueKernel.NDRange",
      Rule.Target.Operand("OpEnqueueKernel", 4, "ND Range", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.StructOf(4L, TypeClass.NonPointer))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpEnqueueKernel: \"The type of ND Range must be an OpTypeStruct whose members are as described by the Result Type of OpBuildNDRange.\""
    ),
    Rule(
      "OpGetKernelNDrangeSubGroupCount.NDRange",
      Rule.Target.Operand("OpGetKernelNDrangeSubGroupCount", 2, "ND Range", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.StructOf(4L, TypeClass.NonPointer))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpGetKernelNDrangeSubGroupCount: \"The type of ND Range must be an OpTypeStruct whose members are as described by the Result Type of OpBuildNDRange.\""
    ),
    Rule(
      "OpGetKernelNDrangeMaxSubGroupSize.NDRange",
      Rule.Target.Operand("OpGetKernelNDrangeMaxSubGroupSize", 2, "ND Range", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.StructOf(4L, TypeClass.NonPointer))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpGetKernelNDrangeMaxSubGroupSize: \"The type of ND Range must be an OpTypeStruct whose members are as described by the Result Type of OpBuildNDRange.\""
    ),
    Rule(
      "OpEnqueueKernel.Param",
      Rule.Target.Operand("OpEnqueueKernel", 9, "Param", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.All(Vec(
          Predicate.Pointer(Vec.empty, Vec(TypeClass.Integer)),
          Predicate.TypeShape(TypeRef.OperandPointee(9), Vec(TypeClass.Integer), Vec(1L), Vec(8L), -1L)
        )),
        Predicate.ArgumentMatchesFunction(function = 8, argumentsFrom = 9, parametersFrom = 0)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpEnqueueKernel: \"Param is the first parameter of the function specified by Invoke and must be a pointer to an 8-bit integer type scalar.\""
    ),
    Rule(
      "OpGetKernelNDrangeSubGroupCount.Param",
      Rule.Target.Operand("OpGetKernelNDrangeSubGroupCount", 4, "Param", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.All(Vec(
          Predicate.Pointer(Vec.empty, Vec(TypeClass.Integer)),
          Predicate.TypeShape(TypeRef.OperandPointee(4), Vec(TypeClass.Integer), Vec(1L), Vec(8L), -1L)
        )),
        Predicate.ArgumentMatchesFunction(function = 3, argumentsFrom = 4, parametersFrom = 0)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpGetKernelNDrangeSubGroupCount: \"Param is the first parameter of the function specified by Invoke and must be a pointer to an 8-bit integer type scalar.\""
    ),
    Rule(
      "OpGetKernelNDrangeMaxSubGroupSize.Param",
      Rule.Target.Operand("OpGetKernelNDrangeMaxSubGroupSize", 4, "Param", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.All(Vec(
          Predicate.Pointer(Vec.empty, Vec(TypeClass.Integer)),
          Predicate.TypeShape(TypeRef.OperandPointee(4), Vec(TypeClass.Integer), Vec(1L), Vec(8L), -1L)
        )),
        Predicate.ArgumentMatchesFunction(function = 3, argumentsFrom = 4, parametersFrom = 0)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpGetKernelNDrangeMaxSubGroupSize: \"Param is the first parameter of the function specified by Invoke and must be a pointer to an 8-bit integer type scalar.\""
    ),
    Rule(
      "OpGetKernelWorkGroupSize.Param",
      Rule.Target.Operand("OpGetKernelWorkGroupSize", 3, "Param", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.All(Vec(
          Predicate.Pointer(Vec.empty, Vec(TypeClass.Integer)),
          Predicate.TypeShape(TypeRef.OperandPointee(3), Vec(TypeClass.Integer), Vec(1L), Vec(8L), -1L)
        )),
        Predicate.ArgumentMatchesFunction(function = 2, argumentsFrom = 3, parametersFrom = 0)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpGetKernelWorkGroupSize: \"Param is the first parameter of the function specified by Invoke and must be a pointer to an 8-bit integer type scalar.\""
    ),
    Rule(
      "OpGetKernelPreferredWorkGroupSizeMultiple.Param",
      Rule.Target.Operand("OpGetKernelPreferredWorkGroupSizeMultiple", 3, "Param", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.All(Vec(
          Predicate.Pointer(Vec.empty, Vec(TypeClass.Integer)),
          Predicate.TypeShape(TypeRef.OperandPointee(3), Vec(TypeClass.Integer), Vec(1L), Vec(8L), -1L)
        )),
        Predicate.ArgumentMatchesFunction(function = 2, argumentsFrom = 3, parametersFrom = 0)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpGetKernelPreferredWorkGroupSizeMultiple: \"Param is the first parameter of the function specified by Invoke and must be a pointer to an 8-bit integer type scalar.\""
    ),
    Rule(
      "OpCreateUserEvent.IdResultType",
      Rule.Target.Operand("OpCreateUserEvent", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Opaque("OpTypeDeviceEvent"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpCreateUserEvent: \"Result Type must be OpTypeDeviceEvent.\""
    ),
    Rule(
      "OpIsValidEvent.IdResultType",
      Rule.Target.Operand("OpIsValidEvent", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpIsValidEvent: \"Result Type must be a Boolean type.\""
    )
  )

  private def coreDeviceEnqueue_3: Vec[Rule] = Vec(
    Rule(
      "OpGetDefaultQueue.IdResultType",
      Rule.Target.Operand("OpGetDefaultQueue", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Opaque("OpTypeQueue"))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpGetDefaultQueue: \"Result Type must be an OpTypeQueue.\""
    ),
    Rule(
      "OpBuildNDRange.IdResultType.Struct",
      Rule.Target.Operand("OpBuildNDRange", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.StructOf(4L, TypeClass.NonPointer))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpBuildNDRange: \"Result Type must be an OpTypeStruct with the following ordered list of members, starting from the first to last:\""
    ),
    Rule(
      "OpBuildNDRange.IdResultType.Dimensions",
      Rule.Target.Operand("OpBuildNDRange", 0, "IdResultType", OperandQuantifier.One),
      Predicate.ResultMember(0, Vec(TypeCheck.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L)))),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpBuildNDRange: \"A 32-bit integer type scalar that specifies the number of dimensions in the global size and the workgroup size.\""
    ),
    Rule(
      "OpBuildNDRange.IdResultType.WorkSizes",
      Rule.Target.Operand("OpBuildNDRange", 0, "IdResultType", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ResultMember(1, Vec(TypeCheck.ArrayOf(Vec(TypeClass.Integer), 1L, 3L, Vec(32L, 64L)))),
        Predicate.ResultMember(2, Vec(TypeCheck.ArrayOf(Vec(TypeClass.Integer), 1L, 3L, Vec(32L, 64L)))),
        Predicate.ResultMember(3, Vec(TypeCheck.ArrayOf(Vec(TypeClass.Integer), 1L, 3L, Vec(32L, 64L))))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpBuildNDRange: \"An OpTypeArray with 3 elements, where each element is a 32-bit integer type scalar if the addressing model is Physical32 or a 64-bit integer type scalar if the addressing model is Physical64.\""
    )
  )

  private def coreSubgroupDispatch: Vec[Rule] = Vec(
    Rule(
      "OpGetKernelLocalSizeForSubgroupCount.IdResultType",
      Rule.Target.Operand("OpGetKernelLocalSizeForSubgroupCount", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpGetKernelLocalSizeForSubgroupCount: \"Result Type must be a 32-bit integer type scalar.\""
    ),
    Rule(
      "OpGetKernelMaxNumSubgroups.IdResultType",
      Rule.Target.Operand("OpGetKernelMaxNumSubgroups", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpGetKernelMaxNumSubgroups: \"Result Type must be a 32-bit integer type scalar.\""
    ),
    Rule(
      "OpGetKernelLocalSizeForSubgroupCount.SubgroupCount",
      Rule.Target.Operand("OpGetKernelLocalSizeForSubgroupCount", 2, "Subgroup Count", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpGetKernelLocalSizeForSubgroupCount: \"Subgroup Count must be a 32-bit integer type scalar.\""
    ),
    Rule(
      "OpGetKernelLocalSizeForSubgroupCount.Invoke",
      Rule.Target.Operand("OpGetKernelLocalSizeForSubgroupCount", 3, "Invoke", OperandQuantifier.One),
      Predicate.Declares(Vec("OpFunction")),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpGetKernelLocalSizeForSubgroupCount: \"Invoke must be an OpFunction whose OpTypeFunction operand has:\""
    ),
    Rule(
      "OpGetKernelMaxNumSubgroups.Invoke",
      Rule.Target.Operand("OpGetKernelMaxNumSubgroups", 2, "Invoke", OperandQuantifier.One),
      Predicate.Declares(Vec("OpFunction")),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpGetKernelMaxNumSubgroups: \"Invoke must be an OpFunction whose OpTypeFunction operand has:\""
    ),
    Rule(
      "OpGetKernelLocalSizeForSubgroupCount.Param",
      Rule.Target.Operand("OpGetKernelLocalSizeForSubgroupCount", 4, "Param", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.All(Vec(
          Predicate.Pointer(Vec.empty, Vec(TypeClass.Integer)),
          Predicate.TypeShape(TypeRef.OperandPointee(4), Vec(TypeClass.Integer), Vec(1L), Vec(8L), -1L)
        )),
        Predicate.ArgumentMatchesFunction(function = 3, argumentsFrom = 4, parametersFrom = 0)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpGetKernelLocalSizeForSubgroupCount: \"Param is the first parameter of the function specified by Invoke and must be a pointer to an 8-bit integer type scalar.\""
    ),
    Rule(
      "OpGetKernelMaxNumSubgroups.Param",
      Rule.Target.Operand("OpGetKernelMaxNumSubgroups", 3, "Param", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.All(Vec(
          Predicate.Pointer(Vec.empty, Vec(TypeClass.Integer)),
          Predicate.TypeShape(TypeRef.OperandPointee(3), Vec(TypeClass.Integer), Vec(1L), Vec(8L), -1L)
        )),
        Predicate.ArgumentMatchesFunction(function = 2, argumentsFrom = 3, parametersFrom = 0)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpGetKernelMaxNumSubgroups: \"Param is the first parameter of the function specified by Invoke and must be a pointer to an 8-bit integer type scalar.\""
    ),
    Rule(
      "OpGetKernelLocalSizeForSubgroupCount.ParamSize",
      Rule.Target.Operand("OpGetKernelLocalSizeForSubgroupCount", 5, "Param Size", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpGetKernelLocalSizeForSubgroupCount: \"Param Size is the size in bytes of the memory pointed to by Param and must be a 32-bit integer type scalar, which is treated as an unsigned integer.\""
    ),
    Rule(
      "OpGetKernelLocalSizeForSubgroupCount.ParamAlign",
      Rule.Target.Operand("OpGetKernelLocalSizeForSubgroupCount", 6, "Param Align", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpGetKernelLocalSizeForSubgroupCount: \"Param Align is the alignment of Param and must be a 32-bit integer type scalar, which is treated as an unsigned integer.\""
    ),
    Rule(
      "OpGetKernelMaxNumSubgroups.ParamSize",
      Rule.Target.Operand("OpGetKernelMaxNumSubgroups", 4, "Param Size", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpGetKernelMaxNumSubgroups: \"Param Size is the size in bytes of the memory pointed to by Param and must be a 32-bit integer type scalar, which is treated as an unsigned integer.\""
    ),
    Rule(
      "OpGetKernelMaxNumSubgroups.ParamAlign",
      Rule.Target.Operand("OpGetKernelMaxNumSubgroups", 5, "Param Align", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.22 Device-Side Enqueue Instructions, OpGetKernelMaxNumSubgroups: \"Param Align is the alignment of Param and must be a 32-bit integer type scalar, which is treated as an unsigned integer.\""
    )
  )

  private def coreArrayLength: Vec[Rule] = Vec(
    Rule(
      "OpArrayLength.IdResultType",
      Rule.Target.Operand("OpArrayLength", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L, 64L), 0L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8 Memory Instructions, OpArrayLength: \"Result Type must be an OpTypeInt with 32- or 64-bit Width and 0 Signedness.\""
    ),
    Rule(
      "OpArrayLength.Structure",
      Rule.Target.Operand("OpArrayLength", 2, "Structure", OperandQuantifier.One),
      Predicate.Pointer(Vec.empty, Vec(TypeClass.Composite)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8 Memory Instructions, OpArrayLength: \"Structure must be a logical pointer to an OpTypeStruct whose last member is a run-time array.\""
    )
  )

  private def coreShaderDerivative: Vec[Rule] = Vec(
    Rule(
      "OpDPdx.IdResultType",
      Rule.Target.Operand("OpDPdx", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.16 Derivative Instructions, OpDPdx: \"Result Type must be a scalar or vector of floating-point type using the IEEE 754 encoding. The component width must be 32 bits.\""
    ),
    Rule(
      "OpDPdx.P",
      Rule.Target.Operand("OpDPdx", 2, "P", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.16 Derivative Instructions, OpDPdx: \"The type of P must be the same as Result Type. P is the value to take the derivative of.\""
    ),
    Rule(
      "OpDPdy.IdResultType",
      Rule.Target.Operand("OpDPdy", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.16 Derivative Instructions, OpDPdy: \"Result Type must be a scalar or vector of floating-point type using the IEEE 754 encoding. The component width must be 32 bits.\""
    ),
    Rule(
      "OpDPdy.P",
      Rule.Target.Operand("OpDPdy", 2, "P", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.16 Derivative Instructions, OpDPdy: \"The type of P must be the same as Result Type. P is the value to take the derivative of.\""
    ),
    Rule(
      "OpFwidth.IdResultType",
      Rule.Target.Operand("OpFwidth", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(32L), -1L),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.16 Derivative Instructions, OpFwidth: \"Result Type must be a scalar or vector of floating-point type using the IEEE 754 encoding. The component width must be 32 bits.\""
    ),
    Rule(
      "OpFwidth.P",
      Rule.Target.Operand("OpFwidth", 2, "P", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.16 Derivative Instructions, OpFwidth: \"The type of P must be the same as Result Type. P is the value to take the derivative of.\""
    )
  )

  private def coreDebug: Vec[Rule] = Vec(
    Rule(
      "OpSource.File",
      Rule.Target.Operand("OpSource", 2, "File", OperandQuantifier.Optional),
      Predicate.Declares(Vec("OpString")),
      Environments.All,
      "SPIR-V 1.6 rev 8, section Debug Instructions, OpSource: \"File is an OpString instruction and is the source-level file name.\""
    ),
    Rule(
      "OpLine.File",
      Rule.Target.Operand("OpLine", 0, "File", OperandQuantifier.One),
      Predicate.Declares(Vec("OpString")),
      Environments.All,
      "SPIR-V 1.6 rev 8, section Debug Instructions, OpLine: \"File must be an OpString instruction and is the source-level file name.\""
    ),
    Rule(
      "OpMemberName.Type",
      Rule.Target.Operand("OpMemberName", 0, "Type", OperandQuantifier.One),
      Predicate.Declares(Vec("OpTypeStruct")),
      Environments.All,
      "SPIR-V 1.6 rev 8, section Debug Instructions, OpMemberName: \"Type is the <id> from an OpTypeStruct instruction.\""
    )
  )

  private def coreExtension: Vec[Rule] = Vec(
    Rule(
      "OpExtInst.Set",
      Rule.Target.Operand("OpExtInst", 2, "Set", OperandQuantifier.One),
      Predicate.Declares(Vec("OpExtInstImport")),
      Environments.All,
      "SPIR-V 1.6 rev 8, section Extension Instructions, OpExtInst: \"Set is the result of an OpExtInstImport instruction.\""
    )
  )

  private def amdxShaderEnqueue: Vec[Rule] = Vec(
    Rule(
      "OpTypeNodePayloadArrayAMDX.PayloadType",
      Rule.Target.Operand("OpTypeNodePayloadArrayAMDX", 1, "Payload Type", OperandQuantifier.One),
      Predicate.IsType,
      Environments.All,
      "SPV_AMDX_shader_enqueue rev 2, OpTypeNodePayloadArrayAMDX: \"Payload Type is the type of each payload in the array.\""
    ),
    Rule(
      "OpAllocateNodePayloadsAMDX.IdResultType",
      Rule.Target.Operand("OpAllocateNodePayloadsAMDX", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Pointer(Vec(5068L), Vec(TypeClass.Opaque("OpTypeNodePayloadArrayAMDX"))),
      Environments.All,
      "SPV_AMDX_shader_enqueue rev 2, OpAllocateNodePayloadsAMDX: \"Result Type must be an OpTypePointer to an OpTypeNodePayloadArrayAMDX in the NodePayloadAMDX storage class.\""
    ),
    Rule(
      "OpAllocateNodePayloadsAMDX.Visibility",
      Rule.Target.Operand("OpAllocateNodePayloadsAMDX", 2, "Visibility", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.ConstantInteger, Predicate.ConstantValueIn(Vec(2L, 4L)))),
      Environments.All,
      "SPV_AMDX_shader_enqueue rev 2, OpAllocateNodePayloadsAMDX: \"Visibility must only be either Invocation or Workgroup.\""
    ),
    Rule(
      "OpEnqueueNodePayloadsAMDX.PayloadArray",
      Rule.Target.Operand("OpEnqueueNodePayloadsAMDX", 0, "Payload Array", OperandQuantifier.One),
      Predicate.Pointer(Vec(5068L), Vec.empty),
      Environments.All,
      "SPV_AMDX_shader_enqueue rev 2, OpEnqueueNodePayloadsAMDX: \"Payload Array is a pointer to a payload array that was previously allocated by OpAllocateNodePayloadsAMDX.\""
    ),
    Rule(
      "OpNodePayloadArrayLengthAMDX.IdResultType",
      Rule.Target.Operand("OpNodePayloadArrayLengthAMDX", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_AMDX_shader_enqueue rev 2, OpNodePayloadArrayLengthAMDX: \"Result Type must be an OpTypeInt with 32-bit Width and 0 Signedness.\""
    ),
    Rule(
      "OpNodePayloadArrayLengthAMDX.PayloadArray",
      Rule.Target.Operand("OpNodePayloadArrayLengthAMDX", 2, "Payload Array", OperandQuantifier.One),
      Predicate.Pointer(Vec(5068L), Vec.empty),
      Environments.All,
      "SPV_AMDX_shader_enqueue rev 2, OpNodePayloadArrayLengthAMDX: \"Payload Array is a pointer to a payload array previously allocated by OpAllocateNodePayloadsAMDX, or declared via OpVariable in the NodePayloadAMDX storage class as an input.\""
    ),
    Rule(
      "OpIsNodePayloadValidAMDX.IdResultType",
      Rule.Target.Operand("OpIsNodePayloadValidAMDX", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool)),
      Environments.All,
      "SPV_AMDX_shader_enqueue rev 2, OpIsNodePayloadValidAMDX: \"Result Type must be OpTypeBool.\""
    ),
    Rule(
      "OpIsNodePayloadValidAMDX.PayloadType",
      Rule.Target.Operand("OpIsNodePayloadValidAMDX", 2, "Payload Type", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Opaque("OpTypeNodePayloadArrayAMDX"))),
      Environments.All,
      "SPV_AMDX_shader_enqueue rev 2, OpIsNodePayloadValidAMDX: \"Payload Type must be an OpTypeNodePayloadArrayAMDX declaration.\""
    ),
    Rule(
      "OpFinishWritingNodePayloadAMDX.IdResultType",
      Rule.Target.Operand("OpFinishWritingNodePayloadAMDX", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool)),
      Environments.All,
      "SPV_AMDX_shader_enqueue rev 2, OpFinishWritingNodePayloadAMDX: \"Result Type must be OpTypeBool.\""
    ),
    Rule(
      "OpFinishWritingNodePayloadAMDX.Payload",
      Rule.Target.Operand("OpFinishWritingNodePayloadAMDX", 2, "Payload", OperandQuantifier.One),
      Predicate.Pointer(Vec(5068L), Vec.empty),
      Environments.All,
      "SPV_AMDX_shader_enqueue rev 2, OpFinishWritingNodePayloadAMDX: \"Payload must be the result of an OpVariable in the NodePayloadAMDX storage class.\""
    )
  )

  private def taskSequences: Vec[Rule] = Vec(
    Rule(
      "OpTaskSequenceCreateALTERA.IdResultType",
      Rule.Target.Operand("OpTaskSequenceCreateALTERA", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Opaque("OpTypeTaskSequenceALTERA"))),
      Environments.All,
      "SPV_ALTERA_task_sequence: \"Result Type must be OpTypeTaskSequenceALTERA.\""
    ),
    Rule(
      "OpTaskSequenceCreateALTERA.Function",
      Rule.Target.Operand("OpTaskSequenceCreateALTERA", 2, "Function", OperandQuantifier.One),
      Predicate.PairDeclares(Vec("OpFunction")),
      Environments.All,
      "SPV_ALTERA_task_sequence: \"Function is an OpFunction.\""
    ),
    Rule(
      "OpTaskSequenceAsyncALTERA.Sequence",
      Rule.Target.Operand("OpTaskSequenceAsyncALTERA", 0, "Sequence", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeTaskSequenceALTERA"))),
      Environments.All,
      "SPV_ALTERA_task_sequence: \"Sequence must have type OpTypeTaskSequenceALTERA.\""
    ),
    Rule(
      "OpTaskSequenceGetALTERA.Sequence",
      Rule.Target.Operand("OpTaskSequenceGetALTERA", 2, "Sequence", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeTaskSequenceALTERA"))),
      Environments.All,
      "SPV_ALTERA_task_sequence: \"Sequence must have type OpTypeTaskSequenceALTERA.\""
    ),
    Rule(
      "OpTaskSequenceReleaseALTERA.Sequence",
      Rule.Target.Operand("OpTaskSequenceReleaseALTERA", 0, "Sequence", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeTaskSequenceALTERA"))),
      Environments.All,
      "SPV_ALTERA_task_sequence: \"Sequence must have type OpTypeTaskSequenceALTERA.\""
    )
  )

  private def explicitLayout: Vec[Rule] = Vec(
    Rule(
      "OpTypeStruct.MemberOffset",
      Rule.Target.Operand("OpTypeStruct", 1, "Member 0 type, member 1 type, ...", OperandQuantifier.Repeated),
      Predicate.AnyOf(Vec(
        Predicate.ExplicitMemberDecoration(Decoration.Offset.toLong),
        Predicate.ExplicitMemberDecoration(Decoration.OffsetIdEXT.toLong)
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 2.2.2 Types: \"Each structure-type member must have an Offset decoration.\""
    ),
    Rule(
      "OpTypeArray.ArrayStride",
      Rule.Target.Operand("OpTypeArray", 1, "Element Type", OperandQuantifier.One),
      Predicate.ExplicitArrayStride,
      Environments.All,
      "SPIR-V 1.6 rev 8, section 2.2.2 Types: \"Each array type must have an ArrayStride decoration, unless it is an array that contains a structure decorated with Block or BufferBlock, in which case it must not have an ArrayStride decoration.\""
    ),
    Rule(
      "OpTypeRuntimeArray.ArrayStride",
      Rule.Target.Operand("OpTypeRuntimeArray", 1, "Element Type", OperandQuantifier.One),
      Predicate.ExplicitArrayStride,
      Environments.All,
      "SPIR-V 1.6 rev 8, section 2.2.2 Types: \"Each array type must have an ArrayStride decoration, unless it is an array that contains a structure decorated with Block or BufferBlock, in which case it must not have an ArrayStride decoration.\""
    ),
    Rule(
      "OpTypeStruct.MemberMatrixStride",
      Rule.Target.Operand("OpTypeStruct", 1, "Member 0 type, member 1 type, ...", OperandQuantifier.Repeated),
      Predicate.ExplicitMatrixStride,
      Environments.All,
      "SPIR-V 1.6 rev 8, section 2.2.2 Types: \"Each structure-type member that is a matrix or array-of-matrices must be decorated with a MatrixStride decoration\""
    ),
    Rule(
      "OpTypeStruct.MemberMatrixMajor",
      Rule.Target.Operand("OpTypeStruct", 1, "Member 0 type, member 1 type, ...", OperandQuantifier.Repeated),
      Predicate.ExplicitMatrixMajor,
      Environments.All,
      "SPIR-V 1.6 rev 8, section 2.2.2 Types: \"and one of the RowMajor or ColMajor decorations.\""
    ),
    Rule(
      "OpTypeStruct.MemberOverlap",
      Rule.Target.Operand("OpTypeStruct", 1, "Member 0 type, member 1 type, ...", OperandQuantifier.Repeated),
      Predicate.ExplicitLayoutNoOverlap,
      Environments.All,
      "SPIR-V 1.6 rev 8, section 2.2.2 Types: \"ArrayStride, MatrixStride, and Offset decorations must not cause overlap between elements or with other members.\""
    ),
    Rule(
      "OpTypeStruct.MemberDistinctOffset",
      Rule.Target.Operand("OpTypeStruct", 1, "Member 0 type, member 1 type, ...", OperandQuantifier.Repeated),
      Predicate.ExplicitDistinctOffsets,
      Environments.All,
      "SPIR-V 1.6 rev 8, section 2.2.2 Types: \"All members of a given structure must have distinct Offset decorations.\""
    ),
    Rule(
      "OpTypePointer.BlockArrayStride",
      Rule.Target.Operand("OpTypePointer", 2, "Type", OperandQuantifier.One),
      Predicate.BlockPointerArrayStride,
      Environments.All,
      "SPIR-V 1.6 rev 8, section 2.2.2 Types: \"A pointer to a structure decorated with Block or BufferBlock must not have an ArrayStride decoration\""
    )
  )

  private def bindlessTexture: Vec[Rule] = Vec(
    Rule(
      "OpConvertUToImageNV.IdResultType",
      Rule.Target.Operand("OpConvertUToImageNV", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Image)),
      Environments.All,
      "SPV_NV_bindless_texture rev 1, section Modifications to the SPIR-V Specification, Version 1.3, OpConvertUToImageNV: \"Result Type must be of type OpTypeImage\""
    ),
    Rule(
      "OpConvertUToSamplerNV.IdResultType",
      Rule.Target.Operand("OpConvertUToSamplerNV", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Sampler)),
      Environments.All,
      "SPV_NV_bindless_texture rev 1, section Modifications to the SPIR-V Specification, Version 1.3, OpConvertUToSamplerNV: \"Result Type is of type OpTypeSampler\""
    ),
    Rule(
      "OpConvertUToSampledImageNV.IdResultType",
      Rule.Target.Operand("OpConvertUToSampledImageNV", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.SampledImage)),
      Environments.All,
      "SPV_NV_bindless_texture rev 1, section Modifications to the SPIR-V Specification, Version 1.3, OpConvertUToSampledImageNV: \"Result Type is of type OpTypeSampledImage\""
    ),
    Rule(
      "OpConvertImageToUNV.Operand",
      Rule.Target.Operand("OpConvertImageToUNV", 2, "Operand", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Image)),
      Environments.All,
      "SPV_NV_bindless_texture rev 1, section Modifications to the SPIR-V Specification, Version 1.3, OpConvertImageToUNV: \"Operand is of type OpTypeImage.\""
    ),
    Rule(
      "OpConvertSamplerToUNV.Operand",
      Rule.Target.Operand("OpConvertSamplerToUNV", 2, "Operand", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Sampler)),
      Environments.All,
      "SPV_NV_bindless_texture rev 1, section Modifications to the SPIR-V Specification, Version 1.3, OpConvertSamplerToUNV: \"Operand is of type OpTypeSampler\""
    ),
    Rule(
      "OpConvertSampledImageToUNV.Operand",
      Rule.Target.Operand("OpConvertSampledImageToUNV", 2, "Operand", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.SampledImage)),
      Environments.All,
      "SPV_NV_bindless_texture rev 1, section Modifications to the SPIR-V Specification, Version 1.3, OpConvertSampledImageToUNV: \"Operand is of type OpTypeSampledImage\""
    ),
    Rule(
      "OpSamplerImageAddressingModeNV.BitWidth",
      Rule.Target.Operand("OpSamplerImageAddressingModeNV", 0, "Bit Width", OperandQuantifier.One),
      Predicate.OneOf(Vec(32L, 64L)),
      Environments.All,
      "SPV_NV_bindless_texture rev 1, section Modifications to the SPIR-V Specification, Version 1.3, OpSamplerImageAddressingModeNV: \"Bit Width takes either a value of 32 or 64, any other value is invalid.\""
    )
  )

  private def descriptorHeap: Vec[Rule] = Vec(
    Rule(
      "OpTypeBufferEXT.StorageClass",
      Rule.Target.Operand("OpTypeBufferEXT", 1, "StorageClass", OperandQuantifier.One),
      Predicate.StorageClassIs(Vec(StorageClass.Uniform, StorageClass.StorageBuffer)),
      Environments.All,
      "SPV_EXT_descriptor_heap rev 3, section Modifications to the SPIR-V Specification, Version 1.6, Revision 5, OpTypeBufferEXT: \"Storage Class must be Uniform or StorageBuffer.\""
    ),
    Rule(
      "OpConstantSizeOfEXT.IdResultType",
      Rule.Target.Operand("OpConstantSizeOfEXT", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L, 64L), -1L),
      Environments.All,
      "SPV_EXT_descriptor_heap rev 3, section Modifications to the SPIR-V Specification, Version 1.6, Revision 5, OpConstantSizeOfEXT: \"Result Type must be a 32-bit or 64-bit integer type scalar.\""
    ),
    Rule(
      "OpConstantSizeOfEXT.Type",
      Rule.Target.Operand("OpConstantSizeOfEXT", 2, "Type", OperandQuantifier.One),
      Predicate.Declares(Vec(
        "OpTypeBufferEXT",
        "OpTypeImage",
        "OpTypeAccelerationStructureKHR",
        "OpTypeTensorARM",
        "OpTypeSampler"
      )),
      Environments.All,
      "SPV_EXT_descriptor_heap rev 3, section Modifications to the SPIR-V Specification, Version 1.6, Revision 5, OpConstantSizeOfEXT: \"Type must be a descriptor type instruction.\""
    ),
    Rule(
      "OpBufferPointerEXT.IdResultType",
      Rule.Target.Operand("OpBufferPointerEXT", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Pointer(Vec(2L, 12L), Vec.empty),
      Environments.All,
      "SPV_EXT_descriptor_heap rev 3, section Modifications to the SPIR-V Specification, Version 1.6, Revision 5, OpBufferPointerEXT: \"Result Type must be a pointer type with a Storage Class of Uniform or StorageBuffer.\""
    ),
    Rule(
      "OpUntypedImageTexelPointerEXT.IdResultType",
      Rule.Target.Operand("OpUntypedImageTexelPointerEXT", 0, "IdResultType", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.TypeOf(Vec(TypeClass.UntypedPointer)),
        Predicate.PointerStorageClass(Vec(StorageClass.Image))
      )),
      Environments.All,
      "SPV_EXT_descriptor_heap rev 3, section Modifications to the SPIR-V Specification, Version 1.6, Revision 5, OpUntypedImageTexelPointerEXT: \"Result Type must be OpTypeUntypedPointerKHR whose Storage Class operand is Image.\""
    ),
    Rule(
      "OpUntypedImageTexelPointerEXT.ImageType",
      Rule.Target.Operand("OpUntypedImageTexelPointerEXT", 2, "ImageType", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.TypeOf(Vec(TypeClass.Image)),
        Predicate.Not(Predicate.Image(false, Vec(6L), Vec.empty, Vec.empty, Vec.empty, false))
      )),
      Environments.All,
      "SPV_EXT_descriptor_heap rev 3, section Modifications to the SPIR-V Specification, Version 1.6, Revision 5, OpUntypedImageTexelPointerEXT: \"Image Type must be an OpTypeImage. The Dim operand of Image Type must not be SubpassData.\""
    ),
    Rule(
      "OpUntypedImageTexelPointerEXT.Image",
      Rule.Target.Operand("OpUntypedImageTexelPointerEXT", 3, "Image", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.UntypedPointer)),
      Environments.All,
      "SPV_EXT_descriptor_heap rev 3, section Modifications to the SPIR-V Specification, Version 1.6, Revision 5, OpUntypedImageTexelPointerEXT: \"Image must have a type of OpTypeUntypedPointerKHR\""
    ),
    Rule(
      "OpUntypedImageTexelPointerEXT.Coordinate",
      Rule.Target.Operand("OpUntypedImageTexelPointerEXT", 4, "Coordinate", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPV_EXT_descriptor_heap rev 3, section Modifications to the SPIR-V Specification, Version 1.6, Revision 5, OpUntypedImageTexelPointerEXT: \"Coordinate must be a scalar or vector of integer type.\""
    ),
    Rule(
      "OpUntypedImageTexelPointerEXT.Sample",
      Rule.Target.Operand("OpUntypedImageTexelPointerEXT", 5, "Sample", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPV_EXT_descriptor_heap rev 3, section Modifications to the SPIR-V Specification, Version 1.6, Revision 5, OpUntypedImageTexelPointerEXT: \"Sample must be an integer type scalar.\""
    ),
    Rule(
      "OpMemberDecorateIdEXT.StructureType",
      Rule.Target.Operand("OpMemberDecorateIdEXT", 0, "Structure Type", OperandQuantifier.One),
      Predicate.Declares(Vec("OpTypeStruct")),
      Environments.All,
      "SPV_EXT_descriptor_heap rev 3, section Modifications to the SPIR-V Specification, Version 1.6, Revision 5, OpMemberDecorateIdEXT: \"Structure Type is the <id> of a type from OpTypeStruct.\""
    )
  )

  private def extShaderBallot: Vec[Rule] = Vec(
    Rule(
      "OpSubgroupBallotKHR.IdResultType",
      Rule.Target.Operand("OpSubgroupBallotKHR", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(4L), Vec(32L), -1L),
      Environments.All,
      "SPV_KHR_shader_ballot rev 11, section Modifications to the SPIR-V Specification, Version 1.1, OpSubgroupBallotKHR: \"Result Type must be a 4 component vector of 32 bit integer types.\""
    ),
    Rule(
      "OpSubgroupBallotKHR.Predicate",
      Rule.Target.Operand("OpSubgroupBallotKHR", 2, "Predicate", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Bool)),
      Environments.All,
      "SPV_KHR_shader_ballot rev 11, section Modifications to the SPIR-V Specification, Version 1.1, OpSubgroupBallotKHR: \"Predicate must be a Boolean type.\""
    ),
    Rule(
      "OpSubgroupFirstInvocationKHR.IdResultType",
      Rule.Target.Operand("OpSubgroupFirstInvocationKHR", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.OneOf(Vec(TypeClass.Integer, TypeClass.Floating))), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_KHR_shader_ballot rev 11, section Modifications to the SPIR-V Specification, Version 1.1, OpSubgroupFirstInvocationKHR: \"Result Type must be a 32-bit integer type or a 32-bit float type scalar.\""
    ),
    Rule(
      "OpSubgroupFirstInvocationKHR.Value",
      Rule.Target.Operand("OpSubgroupFirstInvocationKHR", 2, "Value", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_KHR_shader_ballot rev 11, section Modifications to the SPIR-V Specification, Version 1.1, OpSubgroupFirstInvocationKHR: \"The type of Value must be the same as Result Type.\""
    ),
    Rule(
      "OpSubgroupReadInvocationKHR.IdResultType",
      Rule.Target.Operand("OpSubgroupReadInvocationKHR", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.OneOf(Vec(TypeClass.Integer, TypeClass.Floating))), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_KHR_shader_ballot rev 11, section Modifications to the SPIR-V Specification, Version 1.1, OpSubgroupReadInvocationKHR: \"Result Type must be a 32-bit integer type or a 32-bit float type scalar.\""
    ),
    Rule(
      "OpSubgroupReadInvocationKHR.Value",
      Rule.Target.Operand("OpSubgroupReadInvocationKHR", 2, "Value", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_KHR_shader_ballot rev 11, section Modifications to the SPIR-V Specification, Version 1.1, OpSubgroupReadInvocationKHR: \"The type of Value must be the same as Result Type.\""
    )
  )

  private def extSubgroupVote: Vec[Rule] = Vec(
    Rule(
      "OpSubgroupAllKHR.IdResultType",
      Rule.Target.Operand("OpSubgroupAllKHR", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool)),
      Environments.All,
      "SPV_KHR_subgroup_vote rev 6, section Modifications to the SPIR-V Specification, Version 1.1, OpSubgroupAllKHR: \"Result Type must be a Boolean type.\""
    ),
    Rule(
      "OpSubgroupAllKHR.Predicate",
      Rule.Target.Operand("OpSubgroupAllKHR", 2, "Predicate", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Bool)),
      Environments.All,
      "SPV_KHR_subgroup_vote rev 6, section Modifications to the SPIR-V Specification, Version 1.1, OpSubgroupAllKHR: \"Predicate must be a Boolean type.\""
    ),
    Rule(
      "OpSubgroupAnyKHR.IdResultType",
      Rule.Target.Operand("OpSubgroupAnyKHR", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool)),
      Environments.All,
      "SPV_KHR_subgroup_vote rev 6, section Modifications to the SPIR-V Specification, Version 1.1, OpSubgroupAnyKHR: \"Result Type must be a Boolean type.\""
    ),
    Rule(
      "OpSubgroupAnyKHR.Predicate",
      Rule.Target.Operand("OpSubgroupAnyKHR", 2, "Predicate", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Bool)),
      Environments.All,
      "SPV_KHR_subgroup_vote rev 6, section Modifications to the SPIR-V Specification, Version 1.1, OpSubgroupAnyKHR: \"Predicate must be a Boolean type.\""
    ),
    Rule(
      "OpSubgroupAllEqualKHR.IdResultType",
      Rule.Target.Operand("OpSubgroupAllEqualKHR", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Bool)),
      Environments.All,
      "SPV_KHR_subgroup_vote rev 6, section Modifications to the SPIR-V Specification, Version 1.1, OpSubgroupAllEqualKHR: \"Result Type must be a Boolean type.\""
    ),
    Rule(
      "OpSubgroupAllEqualKHR.Predicate",
      Rule.Target.Operand("OpSubgroupAllEqualKHR", 2, "Predicate", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Bool)),
      Environments.All,
      "SPV_KHR_subgroup_vote rev 6, section Modifications to the SPIR-V Specification, Version 1.1, OpSubgroupAllEqualKHR: \"Predicate must be a Boolean type.\""
    )
  )

  private def extExpectAssume: Vec[Rule] = Vec(
    Rule(
      "OpAssumeTrueKHR.Condition",
      Rule.Target.Operand("OpAssumeTrueKHR", 0, "Condition", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Bool)),
      Environments.All,
      "SPV_KHR_expect_assume rev 1, OpAssumeTrueKHR: \"Condition must be a scalar of Boolean type.\""
    ),
    Rule(
      "OpExpectKHR.IdResultType",
      Rule.Target.Operand("OpExpectKHR", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.OneOf(Vec(TypeClass.Integer, TypeClass.Bool))), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPV_KHR_expect_assume rev 1, OpExpectKHR: \"Result Type must be a scalar or vector of integer type or Boolean type.\""
    ),
    Rule(
      "OpExpectKHR.Value",
      Rule.Target.Operand("OpExpectKHR", 2, "Value", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_KHR_expect_assume rev 1, OpExpectKHR: \"The type of Value and ExpectedValue must be the same as Result Type.\""
    ),
    Rule(
      "OpExpectKHR.ExpectedValue",
      Rule.Target.Operand("OpExpectKHR", 3, "ExpectedValue", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_KHR_expect_assume rev 1, OpExpectKHR: \"The type of Value and ExpectedValue must be the same as Result Type.\""
    )
  )

  private def extBFloat16Conversion: Vec[Rule] = Vec(
    Rule(
      "OpConvertFToBF16INTEL.IdResultType",
      Rule.Target.Operand("OpConvertFToBF16INTEL", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec(16L), -1L),
      Environments.All,
      "SPV_INTEL_bfloat16_conversion rev 1, OpConvertFToBF16: \"Result Type must be a scalar or vector of integer type. The component width must be 16 bits.\""
    ),
    Rule(
      "OpConvertFToBF16INTEL.FloatValue",
      Rule.Target.Operand("OpConvertFToBF16INTEL", 2, "Float Value", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(32L), -1L),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPV_INTEL_bfloat16_conversion rev 1, OpConvertFToBF16: \"Float Value must be a scalar or vector of floating-point type. It must have the same number of components as Result Type. The component width must be 32 bits.\""
    ),
    Rule(
      "OpConvertBF16ToFINTEL.IdResultType",
      Rule.Target.Operand("OpConvertBF16ToFINTEL", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(32L), -1L),
      Environments.All,
      "SPV_INTEL_bfloat16_conversion rev 1, OpConvertBF16ToF: \"Result Type must be a scalar or vector of floating-point type. The component width must be 32 bits.\""
    ),
    Rule(
      "OpConvertBF16ToFINTEL.BFloat16Value",
      Rule.Target.Operand("OpConvertBF16ToFINTEL", 2, "BFloat16 Value", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec(16L), -1L),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPV_INTEL_bfloat16_conversion rev 1, OpConvertBF16ToF: \"BFloat16 Value must be a scalar or vector of integer type, which is interpreted as a bfloat16. The type must have the same number of components as Result Type. The component width must be 16 bits.\""
    )
  )

  private def extAtomicFloatAdd: Vec[Rule] = Vec(
    Rule(
      "OpAtomicFAddEXT.IdResultType",
      Rule.Target.Operand("OpAtomicFAddEXT", 0, "IdResultType", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L), Vec.empty, -1L),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.AtomicFloat16VectorNV.toLong),
          Predicate.Shape(Vec(TypeClass.Floating), Vec(2L, 4L), Vec(16L), -1L)
        ))
      )),
      Environments.All,
      "SPV_EXT_shader_atomic_float_add rev 2, section Modifications to the SPIR-V Specification, Version 1.5, OpAtomicFAddEXT: \"Result Type must be a floating-point type scalar.\" Exception: SPV_NV_shader_atomic_fp16_vector rev 3, section Modifications to the SPIR-V Specification, Version 1.5: \"Modify each of the instructions OpAtomicFAddEXT, OpAtomicFMinEXT, OpAtomicFMaxEXT, and OpAtomicExchange to allow the Result Type to be a vector of float16 with two or four components.\""
    ),
    Rule(
      "OpAtomicFAddEXT.Value",
      Rule.Target.Operand("OpAtomicFAddEXT", 5, "Value", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_EXT_shader_atomic_float_add rev 2, section Modifications to the SPIR-V Specification, Version 1.5, OpAtomicFAddEXT: \"The type of Value must be the same as Result Type.\""
    ),
    Rule(
      "OpAtomicFAddEXT.Pointer",
      Rule.Target.Operand("OpAtomicFAddEXT", 2, "Pointer", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Result, TypeRef.OperandPointee(2), TypeAspect.Type, true),
      Environments.All,
      "SPV_EXT_shader_atomic_float_add rev 2, section Modifications to the SPIR-V Specification, Version 1.5, OpAtomicFAddEXT: \"The type of the value pointed to by Pointer must be the same as Result Type.\""
    )
  )

  private def extAtomicFloatMinMax: Vec[Rule] = Vec(
    Rule(
      "OpAtomicFMinEXT.IdResultType",
      Rule.Target.Operand("OpAtomicFMinEXT", 0, "IdResultType", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L), Vec.empty, -1L),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.AtomicFloat16VectorNV.toLong),
          Predicate.Shape(Vec(TypeClass.Floating), Vec(2L, 4L), Vec(16L), -1L)
        ))
      )),
      Environments.All,
      "SPV_EXT_shader_atomic_float_min_max rev 2, section Modifications to the SPIR-V Specification, Version 1.5, OpAtomicFMinEXT: \"Result Type must be a floating-point type.\" Exception: SPV_NV_shader_atomic_fp16_vector rev 3, section Modifications to the SPIR-V Specification, Version 1.5: \"Modify each of the instructions OpAtomicFAddEXT, OpAtomicFMinEXT, OpAtomicFMaxEXT, and OpAtomicExchange to allow the Result Type to be a vector of float16 with two or four components.\""
    ),
    Rule(
      "OpAtomicFMinEXT.Value",
      Rule.Target.Operand("OpAtomicFMinEXT", 5, "Value", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_EXT_shader_atomic_float_min_max rev 2, section Modifications to the SPIR-V Specification, Version 1.5, OpAtomicFMinEXT: \"The type of Value must be the same as Result Type.\""
    ),
    Rule(
      "OpAtomicFMinEXT.Pointer",
      Rule.Target.Operand("OpAtomicFMinEXT", 2, "Pointer", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Result, TypeRef.OperandPointee(2), TypeAspect.Type, true),
      Environments.All,
      "SPV_EXT_shader_atomic_float_min_max rev 2, section Modifications to the SPIR-V Specification, Version 1.5, OpAtomicFMinEXT: \"The type of the value pointed to by Pointer must be the same as Result Type.\""
    ),
    Rule(
      "OpAtomicFMaxEXT.IdResultType",
      Rule.Target.Operand("OpAtomicFMaxEXT", 0, "IdResultType", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L), Vec.empty, -1L),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.AtomicFloat16VectorNV.toLong),
          Predicate.Shape(Vec(TypeClass.Floating), Vec(2L, 4L), Vec(16L), -1L)
        ))
      )),
      Environments.All,
      "SPV_EXT_shader_atomic_float_min_max rev 2, section Modifications to the SPIR-V Specification, Version 1.5, OpAtomicFMaxEXT: \"Result Type must be a floating-point type.\" Exception: SPV_NV_shader_atomic_fp16_vector rev 3, section Modifications to the SPIR-V Specification, Version 1.5: \"Modify each of the instructions OpAtomicFAddEXT, OpAtomicFMinEXT, OpAtomicFMaxEXT, and OpAtomicExchange to allow the Result Type to be a vector of float16 with two or four components.\""
    ),
    Rule(
      "OpAtomicFMaxEXT.Value",
      Rule.Target.Operand("OpAtomicFMaxEXT", 5, "Value", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_EXT_shader_atomic_float_min_max rev 2, section Modifications to the SPIR-V Specification, Version 1.5, OpAtomicFMaxEXT: \"The type of Value must be the same as Result Type.\""
    ),
    Rule(
      "OpAtomicFMaxEXT.Pointer",
      Rule.Target.Operand("OpAtomicFMaxEXT", 2, "Pointer", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Result, TypeRef.OperandPointee(2), TypeAspect.Type, true),
      Environments.All,
      "SPV_EXT_shader_atomic_float_min_max rev 2, section Modifications to the SPIR-V Specification, Version 1.5, OpAtomicFMaxEXT: \"The type of the value pointed to by Pointer must be the same as Result Type.\""
    )
  )

  private def extAtomicFloatExchange: Vec[Rule] = Vec(
    Rule(
      "OpAtomicExchange.IdResultType",
      Rule.Target.Operand("OpAtomicExchange", 0, "IdResultType", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.Shape(Vec(TypeClass.OneOf(Vec(TypeClass.Integer, TypeClass.Floating))), Vec(1L), Vec.empty, -1L),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.AtomicFloat16VectorNV.toLong),
          Predicate.Shape(Vec(TypeClass.Floating), Vec(2L, 4L), Vec(16L), -1L)
        ))
      )),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.18 Atomic Instructions, OpAtomicExchange: \"Result Type must be a scalar of integer type or floating-point type.\" Exception: SPV_NV_shader_atomic_fp16_vector rev 3, section Modifications to the SPIR-V Specification, Version 1.5: \"Modify each of the instructions OpAtomicFAddEXT, OpAtomicFMinEXT, OpAtomicFMaxEXT, and OpAtomicExchange to allow the Result Type to be a vector of float16 with two or four components.\""
    )
  )

  private def extMaskedGatherScatter: Vec[Rule] = Vec(
    Rule(
      "OpMaskedGatherINTEL.PtrVector",
      Rule.Target.Operand("OpMaskedGatherINTEL", 2, "PtrVector", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.VectorOf(TypeClass.Pointer))),
      Environments.All,
      "SPV_INTEL_masked_gather_scatter rev 1, OpMaskedGatherINTEL: \"PtrVector is a vector with physical pointer type Component Type, containing addresses from where the instruction reads.\""
    ),
    Rule(
      "OpMaskedGatherINTEL.Mask",
      Rule.Target.Operand("OpMaskedGatherINTEL", 4, "Mask", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.VectorOf(TypeClass.Bool))),
        Predicate.Relates(TypeRef.Operand(4), TypeRef.Result, TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPV_INTEL_masked_gather_scatter rev 1, OpMaskedGatherINTEL: \"Mask is a vector of boolean values with the same number of elements as the Result Type.\""
    ),
    Rule(
      "OpMaskedGatherINTEL.FillEmpty",
      Rule.Target.Operand("OpMaskedGatherINTEL", 5, "FillEmpty", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(5), TypeRef.ResultComponent, TypeAspect.Type, true),
      Environments.All,
      "SPV_INTEL_masked_gather_scatter rev 1, OpMaskedGatherINTEL: \"FillEmpty is used to fill the masked-off lanes of the result. It must be of the same type as the Component Type of Result Type.\""
    ),
    Rule(
      "OpMaskedScatterINTEL.PtrVector",
      Rule.Target.Operand("OpMaskedScatterINTEL", 1, "PtrVector", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.VectorOf(TypeClass.Pointer))),
      Environments.All,
      "SPV_INTEL_masked_gather_scatter rev 1, OpMaskedScatterINTEL: \"PtrVector is a vector with physical pointer type Component Type, containing addresses where the instruction stores the scattered values.\""
    ),
    Rule(
      "OpMaskedScatterINTEL.InputVector",
      Rule.Target.Operand("OpMaskedScatterINTEL", 0, "InputVector", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Vector)),
      Environments.All,
      "SPV_INTEL_masked_gather_scatter rev 1, OpMaskedScatterINTEL: \"InputVector is a vector of values to scatter.\""
    ),
    Rule(
      "OpMaskedScatterINTEL.Mask",
      Rule.Target.Operand("OpMaskedScatterINTEL", 3, "Mask", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.VectorOf(TypeClass.Bool))),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Operand(0), TypeAspect.ComponentCount, true)
      )),
      Environments.All,
      "SPV_INTEL_masked_gather_scatter rev 1, OpMaskedScatterINTEL: \"Mask is a vector of boolean values with the same number of elements as the InputVector.\""
    )
  )

  private def extUniformGroupInstructions_0: Vec[Rule] = Vec(
    Rule(
      "OpGroupIMulKHR.IdResultType",
      Rule.Target.Operand("OpGroupIMulKHR", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPV_KHR_uniform_group_instructions rev 1, OpGroupIMulKHR: \"Result Type must be a scalar or vector of integer type.\""
    ),
    Rule(
      "OpGroupIMulKHR.Execution",
      Rule.Target.Operand("OpGroupIMulKHR", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Workgroup, Scope.Subgroup)),
      Environments.All,
      "SPV_KHR_uniform_group_instructions rev 1, OpGroupIMulKHR: \"Execution is a Scope. It must be either Workgroup or Subgroup.\""
    ),
    Rule(
      "OpGroupIMulKHR.X",
      Rule.Target.Operand("OpGroupIMulKHR", 4, "X", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_KHR_uniform_group_instructions rev 1, OpGroupIMulKHR: \"The type of X must be the same as Result Type.\""
    ),
    Rule(
      "OpGroupBitwiseAndKHR.IdResultType",
      Rule.Target.Operand("OpGroupBitwiseAndKHR", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPV_KHR_uniform_group_instructions rev 1, OpGroupBitwiseAndKHR: \"Result Type must be a scalar or vector of integer type.\""
    ),
    Rule(
      "OpGroupBitwiseAndKHR.Execution",
      Rule.Target.Operand("OpGroupBitwiseAndKHR", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Workgroup, Scope.Subgroup)),
      Environments.All,
      "SPV_KHR_uniform_group_instructions rev 1, OpGroupBitwiseAndKHR: \"Execution is a Scope. It must be either Workgroup or Subgroup.\""
    ),
    Rule(
      "OpGroupBitwiseAndKHR.X",
      Rule.Target.Operand("OpGroupBitwiseAndKHR", 4, "X", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_KHR_uniform_group_instructions rev 1, OpGroupBitwiseAndKHR: \"The type of X must be the same as Result Type.\""
    ),
    Rule(
      "OpGroupBitwiseOrKHR.IdResultType",
      Rule.Target.Operand("OpGroupBitwiseOrKHR", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPV_KHR_uniform_group_instructions rev 1, OpGroupBitwiseOrKHR: \"Result Type must be a scalar or vector of integer type.\""
    ),
    Rule(
      "OpGroupBitwiseOrKHR.Execution",
      Rule.Target.Operand("OpGroupBitwiseOrKHR", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Workgroup, Scope.Subgroup)),
      Environments.All,
      "SPV_KHR_uniform_group_instructions rev 1, OpGroupBitwiseOrKHR: \"Execution is a Scope. It must be either Workgroup or Subgroup.\""
    ),
    Rule(
      "OpGroupBitwiseOrKHR.X",
      Rule.Target.Operand("OpGroupBitwiseOrKHR", 4, "X", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_KHR_uniform_group_instructions rev 1, OpGroupBitwiseOrKHR: \"The type of X must be the same as Result Type.\""
    ),
    Rule(
      "OpGroupBitwiseXorKHR.IdResultType",
      Rule.Target.Operand("OpGroupBitwiseXorKHR", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPV_KHR_uniform_group_instructions rev 1, OpGroupBitwiseXorKHR: \"Result Type must be a scalar or vector of integer type.\""
    ),
    Rule(
      "OpGroupBitwiseXorKHR.Execution",
      Rule.Target.Operand("OpGroupBitwiseXorKHR", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Workgroup, Scope.Subgroup)),
      Environments.All,
      "SPV_KHR_uniform_group_instructions rev 1, OpGroupBitwiseXorKHR: \"Execution is a Scope. It must be either Workgroup or Subgroup.\""
    ),
    Rule(
      "OpGroupBitwiseXorKHR.X",
      Rule.Target.Operand("OpGroupBitwiseXorKHR", 4, "X", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_KHR_uniform_group_instructions rev 1, OpGroupBitwiseXorKHR: \"The type of X must be the same as Result Type.\""
    ),
    Rule(
      "OpGroupFMulKHR.IdResultType",
      Rule.Target.Operand("OpGroupFMulKHR", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPV_KHR_uniform_group_instructions rev 1, OpGroupFMulKHR: \"Result Type must be a scalar or vector of floating-point type.\""
    ),
    Rule(
      "OpGroupFMulKHR.Execution",
      Rule.Target.Operand("OpGroupFMulKHR", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Workgroup, Scope.Subgroup)),
      Environments.All,
      "SPV_KHR_uniform_group_instructions rev 1, OpGroupFMulKHR: \"Execution is a Scope. It must be either Workgroup or Subgroup.\""
    ),
    Rule(
      "OpGroupFMulKHR.X",
      Rule.Target.Operand("OpGroupFMulKHR", 4, "X", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_KHR_uniform_group_instructions rev 1, OpGroupFMulKHR: \"The type of X must be the same as Result Type.\""
    ),
    Rule(
      "OpGroupLogicalAndKHR.IdResultType",
      Rule.Target.Operand("OpGroupLogicalAndKHR", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Bool), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPV_KHR_uniform_group_instructions rev 1, OpGroupBitwiseLogicalAndKHR: \"Result Type must be a scalar or vector of Boolean type.\""
    )
  )

  private def extUniformGroupInstructions_1: Vec[Rule] = Vec(
    Rule(
      "OpGroupLogicalAndKHR.Execution",
      Rule.Target.Operand("OpGroupLogicalAndKHR", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Workgroup, Scope.Subgroup)),
      Environments.All,
      "SPV_KHR_uniform_group_instructions rev 1, OpGroupBitwiseLogicalAndKHR: \"Execution is a Scope. It must be either Workgroup or Subgroup.\""
    ),
    Rule(
      "OpGroupLogicalAndKHR.X",
      Rule.Target.Operand("OpGroupLogicalAndKHR", 4, "X", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_KHR_uniform_group_instructions rev 1, OpGroupBitwiseLogicalAndKHR: \"The type of X must be the same as Result Type.\""
    ),
    Rule(
      "OpGroupLogicalOrKHR.IdResultType",
      Rule.Target.Operand("OpGroupLogicalOrKHR", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Bool), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPV_KHR_uniform_group_instructions rev 1, OpGroupLogicalOrKHR: \"Result Type must be a scalar or vector of Boolean type.\""
    ),
    Rule(
      "OpGroupLogicalOrKHR.Execution",
      Rule.Target.Operand("OpGroupLogicalOrKHR", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Workgroup, Scope.Subgroup)),
      Environments.All,
      "SPV_KHR_uniform_group_instructions rev 1, OpGroupLogicalOrKHR: \"Execution is a Scope. It must be either Workgroup or Subgroup.\""
    ),
    Rule(
      "OpGroupLogicalOrKHR.X",
      Rule.Target.Operand("OpGroupLogicalOrKHR", 4, "X", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_KHR_uniform_group_instructions rev 1, OpGroupLogicalOrKHR: \"The type of X must be the same as Result Type.\""
    ),
    Rule(
      "OpGroupLogicalXorKHR.IdResultType",
      Rule.Target.Operand("OpGroupLogicalXorKHR", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Bool), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPV_KHR_uniform_group_instructions rev 1, OpGroupLogicalXorKHR: \"Result Type must be a scalar or vector of Boolean type.\""
    ),
    Rule(
      "OpGroupLogicalXorKHR.Execution",
      Rule.Target.Operand("OpGroupLogicalXorKHR", 2, "Execution", OperandQuantifier.One),
      Predicate.ScopeIs(Vec(Scope.Workgroup, Scope.Subgroup)),
      Environments.All,
      "SPV_KHR_uniform_group_instructions rev 1, OpGroupLogicalXorKHR: \"Execution is a Scope. It must be either Workgroup or Subgroup.\""
    ),
    Rule(
      "OpGroupLogicalXorKHR.X",
      Rule.Target.Operand("OpGroupLogicalXorKHR", 4, "X", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_KHR_uniform_group_instructions rev 1, OpGroupLogicalXorKHR: \"The type of X must be the same as Result Type.\""
    )
  )

  private def extIntelSubgroups_0: Vec[Rule] = Vec(
    Rule(
      "OpSubgroupShuffleINTEL.IdResultType",
      Rule.Target.Operand("OpSubgroupShuffleINTEL", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Scalar, TypeClass.Vector)),
      Environments.All,
      "SPV_INTEL_subgroups rev 2, OpSubgroupShuffleINTEL: \"Result Type may be a scalar or vector type.\""
    ),
    Rule(
      "OpSubgroupShuffleINTEL.Data",
      Rule.Target.Operand("OpSubgroupShuffleINTEL", 2, "Data", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_INTEL_subgroups rev 2, OpSubgroupShuffleINTEL: \"The type of Data must be the same as Result Type.\""
    ),
    Rule(
      "OpSubgroupShuffleINTEL.InvocationId",
      Rule.Target.Operand("OpSubgroupShuffleINTEL", 3, "InvocationId", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_INTEL_subgroups rev 2, OpSubgroupShuffleINTEL: \"InvocationId must be a 32-bit integer type scalar.\""
    ),
    Rule(
      "OpSubgroupShuffleDownINTEL.IdResultType",
      Rule.Target.Operand("OpSubgroupShuffleDownINTEL", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Scalar, TypeClass.Vector)),
      Environments.All,
      "SPV_INTEL_subgroups rev 2, OpSubgroupShuffleDownINTEL: \"Result Type may be a scalar or vector type.\""
    ),
    Rule(
      "OpSubgroupShuffleDownINTEL.Current",
      Rule.Target.Operand("OpSubgroupShuffleDownINTEL", 2, "Current", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_INTEL_subgroups rev 2, OpSubgroupShuffleDownINTEL: \"The type of Current and Next must be the same as Result Type.\""
    ),
    Rule(
      "OpSubgroupShuffleDownINTEL.Next",
      Rule.Target.Operand("OpSubgroupShuffleDownINTEL", 3, "Next", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_INTEL_subgroups rev 2, OpSubgroupShuffleDownINTEL: \"The type of Current and Next must be the same as Result Type.\""
    ),
    Rule(
      "OpSubgroupShuffleDownINTEL.Delta",
      Rule.Target.Operand("OpSubgroupShuffleDownINTEL", 4, "Delta", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_INTEL_subgroups rev 2, OpSubgroupShuffleDownINTEL: \"Delta must be a 32-bit integer type scalar.\""
    ),
    Rule(
      "OpSubgroupShuffleUpINTEL.IdResultType",
      Rule.Target.Operand("OpSubgroupShuffleUpINTEL", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Scalar, TypeClass.Vector)),
      Environments.All,
      "SPV_INTEL_subgroups rev 2, OpSubgroupShuffleUpINTEL: \"Result Type may be a scalar or vector type.\""
    ),
    Rule(
      "OpSubgroupShuffleUpINTEL.Previous",
      Rule.Target.Operand("OpSubgroupShuffleUpINTEL", 2, "Previous", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_INTEL_subgroups rev 2, OpSubgroupShuffleUpINTEL: \"The type of Previous and Current must be the same as Result Type.\""
    ),
    Rule(
      "OpSubgroupShuffleUpINTEL.Current",
      Rule.Target.Operand("OpSubgroupShuffleUpINTEL", 3, "Current", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_INTEL_subgroups rev 2, OpSubgroupShuffleUpINTEL: \"The type of Previous and Current must be the same as Result Type.\""
    ),
    Rule(
      "OpSubgroupShuffleUpINTEL.Delta",
      Rule.Target.Operand("OpSubgroupShuffleUpINTEL", 4, "Delta", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_INTEL_subgroups rev 2, OpSubgroupShuffleUpINTEL: \"Delta must be a 32-bit integer type scalar.\""
    ),
    Rule(
      "OpSubgroupShuffleXorINTEL.IdResultType",
      Rule.Target.Operand("OpSubgroupShuffleXorINTEL", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Scalar, TypeClass.Vector)),
      Environments.All,
      "SPV_INTEL_subgroups rev 2, OpSubgroupShuffleXorINTEL: \"Result Type may be a scalar or vector type.\""
    ),
    Rule(
      "OpSubgroupShuffleXorINTEL.Data",
      Rule.Target.Operand("OpSubgroupShuffleXorINTEL", 2, "Data", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_INTEL_subgroups rev 2, OpSubgroupShuffleXorINTEL: \"The type of Data must be the same as Result Type.\""
    ),
    Rule(
      "OpSubgroupShuffleXorINTEL.Value",
      Rule.Target.Operand("OpSubgroupShuffleXorINTEL", 3, "Value", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_INTEL_subgroups rev 2, OpSubgroupShuffleXorINTEL: \"Value must be a 32-bit integer type scalar.\""
    ),
    Rule(
      "OpSubgroupBlockReadINTEL.IdResultType",
      Rule.Target.Operand("OpSubgroupBlockReadINTEL", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Scalar, TypeClass.Vector)),
      Environments.All,
      "SPV_INTEL_subgroups rev 2, OpSubgroupBlockReadINTEL: \"Result Type may be a scalar or vector type, and its component type must be equal to the type pointed to by Ptr.\""
    ),
    Rule(
      "OpSubgroupBlockReadINTEL.IdResultType.Component",
      Rule.Target.Operand("OpSubgroupBlockReadINTEL", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Relates(TypeRef.ResultScalar, TypeRef.OperandPointee(2), TypeAspect.Type, true),
      Environments.All,
      "SPV_INTEL_subgroups rev 2, OpSubgroupBlockReadINTEL: \"Result Type may be a scalar or vector type, and its component type must be equal to the type pointed to by Ptr.\""
    )
  )

  private def extIntelSubgroups_1: Vec[Rule] = Vec(
    Rule(
      "OpSubgroupBlockReadINTEL.Ptr",
      Rule.Target.Operand("OpSubgroupBlockReadINTEL", 2, "Ptr", OperandQuantifier.One),
      Predicate.Pointer(Vec.empty, Vec(TypeClass.Scalar)),
      Environments.All,
      "SPV_INTEL_subgroups rev 2, OpSubgroupBlockReadINTEL: \"The type of Ptr must be a pointer type, and must point to a scalar type.\""
    ),
    Rule(
      "OpSubgroupBlockWriteINTEL.Ptr",
      Rule.Target.Operand("OpSubgroupBlockWriteINTEL", 0, "Ptr", OperandQuantifier.One),
      Predicate.Pointer(Vec.empty, Vec(TypeClass.Scalar)),
      Environments.All,
      "SPV_INTEL_subgroups rev 2, OpSubgroupBlockWriteINTEL: \"The type of Ptr must be a pointer type, and must point to a scalar type.\""
    ),
    Rule(
      "OpSubgroupBlockWriteINTEL.Data",
      Rule.Target.Operand("OpSubgroupBlockWriteINTEL", 1, "Data", OperandQuantifier.One),
      Predicate.Relates(TypeRef.OperandScalar(1), TypeRef.OperandPointee(0), TypeAspect.Type, true),
      Environments.All,
      "SPV_INTEL_subgroups rev 2, OpSubgroupBlockWriteINTEL: \"The component type of Data must be equal to the type pointed to by Ptr.\""
    ),
    Rule(
      "OpSubgroupImageBlockReadINTEL.IdResultType",
      Rule.Target.Operand("OpSubgroupImageBlockReadINTEL", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Scalar, TypeClass.Vector)),
      Environments.All,
      "SPV_INTEL_subgroups rev 2, OpSubgroupImageBlockReadINTEL: \"Result Type may be a scalar or vector type.\""
    ),
    Rule(
      "OpSubgroupImageBlockReadINTEL.Image",
      Rule.Target.Operand("OpSubgroupImageBlockReadINTEL", 2, "Image", OperandQuantifier.One),
      Predicate.Image(false, Vec.empty, Vec(0L, 2L), Vec.empty, Vec.empty, false),
      Environments.All,
      "SPV_INTEL_subgroups rev 2, OpSubgroupImageBlockReadINTEL: \"Image must be an object whose type is OpTypeImage with a Sampled operand of 0 or 2.\""
    ),
    Rule(
      "OpSubgroupImageBlockReadINTEL.Coordinate",
      Rule.Target.Operand("OpSubgroupImageBlockReadINTEL", 3, "Coordinate", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_subgroups rev 2, OpSubgroupImageBlockReadINTEL: \"Coordinate is an integer scalar or vector.\""
    ),
    Rule(
      "OpSubgroupImageBlockWriteINTEL.Image",
      Rule.Target.Operand("OpSubgroupImageBlockWriteINTEL", 0, "Image", OperandQuantifier.One),
      Predicate.Image(false, Vec.empty, Vec(0L, 2L), Vec.empty, Vec.empty, false),
      Environments.All,
      "SPV_INTEL_subgroups rev 2, OpSubgroupImageBlockWriteINTEL: \"Image must be an object whose type is OpTypeImage with a Sampled operand of 0 or 2.\""
    ),
    Rule(
      "OpSubgroupImageBlockWriteINTEL.Coordinate",
      Rule.Target.Operand("OpSubgroupImageBlockWriteINTEL", 1, "Coordinate", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_subgroups rev 2, OpSubgroupImageBlockWriteINTEL: \"Coordinate is an integer scalar or vector.\""
    )
  )

  private def extIntelSubgroupBufferPrefetch: Vec[Rule] = Vec(
    Rule(
      "OpSubgroupBlockPrefetchINTEL.Ptr",
      Rule.Target.Operand("OpSubgroupBlockPrefetchINTEL", 0, "Ptr", OperandQuantifier.One),
      Predicate.Pointer(Vec(5L), Vec(TypeClass.Integer)),
      Environments.All,
      "SPV_INTEL_subgroup_buffer_prefetch rev 1, OpSubgroupBlockPrefetchINTEL: \"Ptr must be a pointer into the CrossWorkgroup Storage Class. If it is an OpTypePointer pointer, it must point to an integer type scalar type.\""
    ),
    Rule(
      "OpSubgroupBlockPrefetchINTEL.NumBytes",
      Rule.Target.Operand("OpSubgroupBlockPrefetchINTEL", 1, "NumBytes", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), 0L))),
      Environments.All,
      "SPV_INTEL_subgroup_buffer_prefetch rev 1, OpSubgroupBlockPrefetchINTEL: \"NumBytes must be a 32-bit integer type scalar whose Signedness operand is 0, and must come from a constant instruction.\""
    )
  )

  private def extCooperativeMatrix_0: Vec[Rule] = Vec(
    Rule(
      "OpCooperativeMatrixLengthKHR.IdResultType",
      Rule.Target.Operand("OpCooperativeMatrixLengthKHR", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), 0L),
      Environments.All,
      "SPV_KHR_cooperative_matrix rev 12, section 3.42.1 Miscellaneous Instructions, OpCooperativeMatrixLengthKHR: \"Result Type must be an OpTypeInt with 32-bit Width and 0 Signedness.\""
    ),
    Rule(
      "OpCooperativeMatrixLengthKHR.Type",
      Rule.Target.Operand("OpCooperativeMatrixLengthKHR", 2, "Type", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Opaque("OpTypeCooperativeMatrixKHR"))),
      Environments.All,
      "SPV_KHR_cooperative_matrix rev 12, section 3.42.1 Miscellaneous Instructions, OpCooperativeMatrixLengthKHR: \"Type is a cooperative matrix type.\""
    ),
    Rule(
      "OpTypeCooperativeMatrixKHR.ComponentType",
      Rule.Target.Operand("OpTypeCooperativeMatrixKHR", 1, "Component Type", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Integer, TypeClass.Floating)),
      Environments.All,
      "SPV_KHR_cooperative_matrix rev 12, section 3.42.6 Type-Declaration Instructions, OpTypeCooperativeMatrixKHR: \"Component Type must be a scalar numerical type.\""
    ),
    Rule(
      "OpTypeCooperativeMatrixKHR.Scope",
      Rule.Target.Operand("OpTypeCooperativeMatrixKHR", 2, "Scope", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.IdClassOf(Vec(IdClass.Constant, IdClass.SpecConstant)),
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L)
      )),
      Environments.All,
      "SPV_KHR_cooperative_matrix rev 12, section 3.42.6 Type-Declaration Instructions, OpTypeCooperativeMatrixKHR: \"Scope must be a constant instruction with scalar 32-bit integer type.\""
    ),
    Rule(
      "OpTypeCooperativeMatrixKHR.Rows",
      Rule.Target.Operand("OpTypeCooperativeMatrixKHR", 3, "Rows", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.IdClassOf(Vec(IdClass.Constant, IdClass.SpecConstant)),
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L)
      )),
      Environments.All,
      "SPV_KHR_cooperative_matrix rev 12, section 3.42.6 Type-Declaration Instructions, OpTypeCooperativeMatrixKHR: \"Rows must be a constant instruction with scalar 32-bit integer type.\""
    ),
    Rule(
      "OpTypeCooperativeMatrixKHR.Columns",
      Rule.Target.Operand("OpTypeCooperativeMatrixKHR", 4, "Columns", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.IdClassOf(Vec(IdClass.Constant, IdClass.SpecConstant)),
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L)
      )),
      Environments.All,
      "SPV_KHR_cooperative_matrix rev 12, section 3.42.6 Type-Declaration Instructions, OpTypeCooperativeMatrixKHR: \"Columns must be a constant instruction with scalar 32-bit integer type.\""
    ),
    Rule(
      "OpTypeCooperativeMatrixKHR.Use",
      Rule.Target.Operand("OpTypeCooperativeMatrixKHR", 5, "Use", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
        Predicate.IdClassOf(Vec(IdClass.Constant, IdClass.SpecConstant)),
        Predicate.ConstantValueIn(Vec(0L, 1L, 2L))
      )),
      Environments.All,
      "SPV_KHR_cooperative_matrix rev 12, section 3.42.6 Type-Declaration Instructions, OpTypeCooperativeMatrixKHR: \"Use must be a constant instruction scalar 32-bit integer type whose value corresponds to a Cooperative Matrix Use.\""
    ),
    Rule(
      "OpCooperativeMatrixLoadKHR.IdResultType",
      Rule.Target.Operand("OpCooperativeMatrixLoadKHR", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Opaque("OpTypeCooperativeMatrixKHR"))),
      Environments.All,
      "SPV_KHR_cooperative_matrix rev 12, section 3.42.8 Memory Instructions, OpCooperativeMatrixLoadKHR: \"Result Type is the type of the loaded object. It must be a cooperative matrix type.\""
    ),
    Rule(
      "OpCooperativeMatrixLoadKHR.Pointer",
      Rule.Target.Operand("OpCooperativeMatrixLoadKHR", 2, "Pointer", OperandQuantifier.One),
      Predicate.Pointer(Vec.empty, Vec(TypeClass.Scalar, TypeClass.Vector)),
      Environments.All,
      "SPV_KHR_cooperative_matrix rev 12, section 3.42.8 Memory Instructions, OpCooperativeMatrixLoadKHR: \"Pointer is a pointer. Its type must be an OpTypePointer whose Type operand is a scalar or vector type.\""
    ),
    Rule(
      "OpCooperativeMatrixLoadKHR.MemoryLayout",
      Rule.Target.Operand("OpCooperativeMatrixLoadKHR", 3, "MemoryLayout", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.IdClassOf(Vec(IdClass.Constant, IdClass.SpecConstant)),
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L)
      )),
      Environments.All,
      "SPV_KHR_cooperative_matrix rev 12, section 3.42.8 Memory Instructions, OpCooperativeMatrixLoadKHR: \"It must come from a 32-bit integer constant instruction whose value corresponds to a Cooperative Matrix Layout.\""
    ),
    Rule(
      "OpCooperativeMatrixLoadKHR.Stride",
      Rule.Target.Operand("OpCooperativeMatrixLoadKHR", 4, "Stride", OperandQuantifier.Optional),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_KHR_cooperative_matrix rev 12, section 3.42.8 Memory Instructions, OpCooperativeMatrixLoadKHR: \"It must be a 32-bit scalar integer type and its exact semantics depend on MemoryLayout.\""
    ),
    Rule(
      "OpCooperativeMatrixStoreKHR.Pointer",
      Rule.Target.Operand("OpCooperativeMatrixStoreKHR", 0, "Pointer", OperandQuantifier.One),
      Predicate.Pointer(Vec.empty, Vec(TypeClass.Scalar, TypeClass.Vector)),
      Environments.All,
      "SPV_KHR_cooperative_matrix rev 12, section 3.42.8 Memory Instructions, OpCooperativeMatrixStoreKHR: \"Pointer is a pointer. Its type must be an OpTypePointer whose Type operand is a scalar or vector type.\""
    ),
    Rule(
      "OpCooperativeMatrixStoreKHR.Object",
      Rule.Target.Operand("OpCooperativeMatrixStoreKHR", 1, "Object", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeCooperativeMatrixKHR"))),
      Environments.All,
      "SPV_KHR_cooperative_matrix rev 12, section 3.42.8 Memory Instructions, OpCooperativeMatrixStoreKHR: \"Its type must be an OpTypeCooperativeMatrixKHR.\""
    ),
    Rule(
      "OpCooperativeMatrixStoreKHR.MemoryLayout",
      Rule.Target.Operand("OpCooperativeMatrixStoreKHR", 2, "MemoryLayout", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.IdClassOf(Vec(IdClass.Constant, IdClass.SpecConstant)),
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L)
      )),
      Environments.All,
      "SPV_KHR_cooperative_matrix rev 12, section 3.42.8 Memory Instructions, OpCooperativeMatrixStoreKHR: \"It must come from a 32-bit integer constant instruction whose value corresponds to a Cooperative Matrix Layout.\""
    ),
    Rule(
      "OpCooperativeMatrixStoreKHR.Stride",
      Rule.Target.Operand("OpCooperativeMatrixStoreKHR", 3, "Stride", OperandQuantifier.Optional),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_KHR_cooperative_matrix rev 12, section 3.42.8 Memory Instructions, OpCooperativeMatrixStoreKHR: \"It must be a 32-bit scalar integer type and its exact semantics depend on MemoryLayout.\""
    ),
    Rule(
      "OpCooperativeMatrixMulAddKHR.IdResultType",
      Rule.Target.Operand("OpCooperativeMatrixMulAddKHR", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Opaque("OpTypeCooperativeMatrixKHR"))),
      Environments.All,
      "SPV_KHR_cooperative_matrix rev 12, section 3.42.13 Arithmetic Instructions, OpCooperativeMatrixMulAddKHR: \"Result Type must be a cooperative matrix type with M rows and N columns whose Use must be MatrixAccumulatorKHR.\""
    )
  )

  private def extCooperativeMatrix_1: Vec[Rule] = Vec(
    Rule(
      "OpCooperativeMatrixMulAddKHR.A",
      Rule.Target.Operand("OpCooperativeMatrixMulAddKHR", 2, "A", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeCooperativeMatrixKHR"))),
      Environments.All,
      "SPV_KHR_cooperative_matrix rev 12, section 3.42.13 Arithmetic Instructions, OpCooperativeMatrixMulAddKHR: \"A is a cooperative matrix with M rows and K columns whose Use must be MatrixAKHR.\""
    ),
    Rule(
      "OpCooperativeMatrixMulAddKHR.B",
      Rule.Target.Operand("OpCooperativeMatrixMulAddKHR", 3, "B", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeCooperativeMatrixKHR"))),
      Environments.All,
      "SPV_KHR_cooperative_matrix rev 12, section 3.42.13 Arithmetic Instructions, OpCooperativeMatrixMulAddKHR: \"B is a cooperative matrix with K rows and N columns whose Use must be MatrixBKHR.\""
    ),
    Rule(
      "OpCooperativeMatrixMulAddKHR.C",
      Rule.Target.Operand("OpCooperativeMatrixMulAddKHR", 4, "C", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeCooperativeMatrixKHR"))),
      Environments.All,
      "SPV_KHR_cooperative_matrix rev 12, section 3.42.13 Arithmetic Instructions, OpCooperativeMatrixMulAddKHR: \"C is a cooperative matrix with M rows and N columns whose Use must be MatrixAccumulatorKHR.\""
    )
  )

  private def extCooperativeMatrixNV_0: Vec[Rule] = Vec(
    Rule(
      "OpTypeCooperativeMatrixNV.ComponentType",
      Rule.Target.Operand("OpTypeCooperativeMatrixNV", 1, "Component Type", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Integer, TypeClass.Floating)),
      Environments.All,
      "SPV_NV_cooperative_matrix rev 5, section 3.32.6 Type-Declaration Instructions, OpTypeCooperativeMatrixNV: \"Component Type must be a scalar numerical type.\""
    ),
    Rule(
      "OpTypeCooperativeMatrixNV.Rows",
      Rule.Target.Operand("OpTypeCooperativeMatrixNV", 3, "Rows", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.IdClassOf(Vec(IdClass.Constant, IdClass.SpecConstant)),
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L)
      )),
      Environments.All,
      "SPV_NV_cooperative_matrix rev 5, section 3.32.6 Type-Declaration Instructions, OpTypeCooperativeMatrixNV: \"Rows must be a constant instruction with scalar integer type.\""
    ),
    Rule(
      "OpTypeCooperativeMatrixNV.Columns",
      Rule.Target.Operand("OpTypeCooperativeMatrixNV", 4, "Columns", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.IdClassOf(Vec(IdClass.Constant, IdClass.SpecConstant)),
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L)
      )),
      Environments.All,
      "SPV_NV_cooperative_matrix rev 5, section 3.32.6 Type-Declaration Instructions, OpTypeCooperativeMatrixNV: \"Columns must be a constant instruction with scalar integer type.\""
    ),
    Rule(
      "OpCooperativeMatrixLoadNV.IdResultType",
      Rule.Target.Operand("OpCooperativeMatrixLoadNV", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Opaque("OpTypeCooperativeMatrixNV"))),
      Environments.All,
      "SPV_NV_cooperative_matrix rev 5, section 3.32.8 Memory Instructions, OpCooperativeMatrixLoadNV: \"Result Type is the type of the loaded object. It must be a cooperative matrix type.\""
    ),
    Rule(
      "OpCooperativeMatrixLoadNV.Pointer",
      Rule.Target.Operand("OpCooperativeMatrixLoadNV", 2, "Pointer", OperandQuantifier.One),
      Predicate.Pointer(Vec(4L, 12L, 5349L), Vec(TypeClass.Scalar, TypeClass.Vector)),
      Environments.All,
      "SPV_NV_cooperative_matrix rev 5, section 3.32.8 Memory Instructions, OpCooperativeMatrixLoadNV: \"Its type must be an OpTypePointer whose Type operand is a scalar or vector type.\""
    ),
    Rule(
      "OpCooperativeMatrixLoadNV.Stride",
      Rule.Target.Operand("OpCooperativeMatrixLoadNV", 3, "Stride", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_NV_cooperative_matrix rev 5, section 3.32.8 Memory Instructions, OpCooperativeMatrixLoadNV: \"It must be a 32-bit scalar integer type.\""
    ),
    Rule(
      "OpCooperativeMatrixLoadNV.ColumnMajor",
      Rule.Target.Operand("OpCooperativeMatrixLoadNV", 4, "Column Major", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Bool)),
        Predicate.Declares(Vec(
          "OpConstantTrue",
          "OpConstantFalse",
          "OpConstant",
          "OpSpecConstantTrue",
          "OpSpecConstantFalse"
        ))
      )),
      Environments.All,
      "SPV_NV_cooperative_matrix rev 5, section 3.32.8 Memory Instructions, OpCooperativeMatrixLoadNV: \"It must be a boolean constant instruction, with false indicating row major and true indicating column major.\""
    ),
    Rule(
      "OpCooperativeMatrixStoreNV.Pointer",
      Rule.Target.Operand("OpCooperativeMatrixStoreNV", 0, "Pointer", OperandQuantifier.One),
      Predicate.Pointer(Vec(4L, 12L, 5349L), Vec(TypeClass.Scalar, TypeClass.Vector)),
      Environments.All,
      "SPV_NV_cooperative_matrix rev 5, section 3.32.8 Memory Instructions, OpCooperativeMatrixStoreNV: \"Its type must be an OpTypePointer whose Type operand is a scalar or vector type.\""
    ),
    Rule(
      "OpCooperativeMatrixStoreNV.Object",
      Rule.Target.Operand("OpCooperativeMatrixStoreNV", 1, "Object", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeCooperativeMatrixNV"))),
      Environments.All,
      "SPV_NV_cooperative_matrix rev 5, section 3.32.8 Memory Instructions, OpCooperativeMatrixStoreNV: \"Its type must be an OpTypeCooperativeMatrixNV.\""
    ),
    Rule(
      "OpCooperativeMatrixStoreNV.Stride",
      Rule.Target.Operand("OpCooperativeMatrixStoreNV", 2, "Stride", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_NV_cooperative_matrix rev 5, section 3.32.8 Memory Instructions, OpCooperativeMatrixStoreNV: \"It must be a 32-bit scalar integer type.\""
    ),
    Rule(
      "OpCooperativeMatrixStoreNV.ColumnMajor",
      Rule.Target.Operand("OpCooperativeMatrixStoreNV", 3, "Column Major", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.ValueOf(Vec(TypeClass.Bool)),
        Predicate.Declares(Vec(
          "OpConstantTrue",
          "OpConstantFalse",
          "OpConstant",
          "OpSpecConstantTrue",
          "OpSpecConstantFalse"
        ))
      )),
      Environments.All,
      "SPV_NV_cooperative_matrix rev 5, section 3.32.8 Memory Instructions, OpCooperativeMatrixStoreNV: \"It must be a boolean constant instruction, with false indicating row major and true indicating column major.\""
    ),
    Rule(
      "OpCooperativeMatrixLoadNV.MemoryAccess",
      Rule.Target.Operand("OpCooperativeMatrixLoadNV", 5, "MemoryAccess", OperandQuantifier.Optional),
      Predicate.MaskExcludes(MemoryAccess.MakePointerAvailable),
      Environments.All,
      "SPV_NV_cooperative_matrix rev 5, section 3.26 Memory Access: \"Not valid with OpLoad or OpCooperativeMatrixLoadNV\""
    ),
    Rule(
      "OpCooperativeMatrixStoreNV.MemoryAccess",
      Rule.Target.Operand("OpCooperativeMatrixStoreNV", 4, "MemoryAccess", OperandQuantifier.Optional),
      Predicate.MaskExcludes(MemoryAccess.MakePointerVisible),
      Environments.All,
      "SPV_NV_cooperative_matrix rev 5, section 3.26 Memory Access: \"Not valid with OpStore or OpCooperativeMatrixStoreNV\""
    ),
    Rule(
      "OpCooperativeMatrixLengthNV.IdResultType",
      Rule.Target.Operand("OpCooperativeMatrixLengthNV", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), 0L),
      Environments.All,
      "SPV_NV_cooperative_matrix rev 5, section 3.32.8 Memory Instructions, OpCooperativeMatrixLengthNV: \"Result Type must be an OpTypeInt with 32-bit Width and 0 Signedness.\""
    ),
    Rule(
      "OpCooperativeMatrixLengthNV.Type",
      Rule.Target.Operand("OpCooperativeMatrixLengthNV", 2, "Type", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Opaque("OpTypeCooperativeMatrixNV"))),
      Environments.All,
      "SPV_NV_cooperative_matrix rev 5, section 3.32.8 Memory Instructions, OpCooperativeMatrixLengthNV: \"Type is a cooperative matrix type.\""
    ),
    Rule(
      "OpCooperativeMatrixMulAddNV.IdResultType",
      Rule.Target.Operand("OpCooperativeMatrixMulAddNV", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Opaque("OpTypeCooperativeMatrixNV"))),
      Environments.All,
      "SPV_NV_cooperative_matrix rev 5, section 3.32.13 Arithmetic Instructions, OpCooperativeMatrixMulAddNV: \"Result Type must be a cooperative matrix type with M rows and N columns.\""
    )
  )

  private def extCooperativeMatrixNV_1: Vec[Rule] = Vec(
    Rule(
      "OpCooperativeMatrixMulAddNV.A",
      Rule.Target.Operand("OpCooperativeMatrixMulAddNV", 2, "A", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeCooperativeMatrixNV"))),
      Environments.All,
      "SPV_NV_cooperative_matrix rev 5, section 3.32.13 Arithmetic Instructions, OpCooperativeMatrixMulAddNV: \"A is a cooperative matrix with M rows and K columns.\""
    ),
    Rule(
      "OpCooperativeMatrixMulAddNV.B",
      Rule.Target.Operand("OpCooperativeMatrixMulAddNV", 3, "B", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeCooperativeMatrixNV"))),
      Environments.All,
      "SPV_NV_cooperative_matrix rev 5, section 3.32.13 Arithmetic Instructions, OpCooperativeMatrixMulAddNV: \"B is a cooperative matrix with K rows and N columns.\""
    ),
    Rule(
      "OpCooperativeMatrixMulAddNV.C",
      Rule.Target.Operand("OpCooperativeMatrixMulAddNV", 4, "C", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeCooperativeMatrixNV"))),
      Environments.All,
      "SPV_NV_cooperative_matrix rev 5, section 3.32.13 Arithmetic Instructions, OpCooperativeMatrixMulAddNV: \"C is a cooperative matrix with M rows and N columns.\""
    )
  )

  private def extCooperativeMatrix2_0: Vec[Rule] = Vec(
    Rule(
      "OpCooperativeMatrixConvertNV.IdResultType",
      Rule.Target.Operand("OpCooperativeMatrixConvertNV", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Opaque("OpTypeCooperativeMatrixKHR"))),
      Environments.All,
      "SPV_NV_cooperative_matrix2 rev 2, section 3.49.11 Conversion Instructions, OpCooperativeMatrixConvertNV: \"Result Type must be an OpTypeCooperativeMatrixKHR.\""
    ),
    Rule(
      "OpCooperativeMatrixConvertNV.Matrix",
      Rule.Target.Operand("OpCooperativeMatrixConvertNV", 2, "Matrix", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeCooperativeMatrixKHR"))),
      Environments.All,
      "SPV_NV_cooperative_matrix2 rev 2, section 3.49.11 Conversion Instructions, OpCooperativeMatrixConvertNV: \"The type of Matrix must be an OpTypeCooperativeMatrixKHR with the same Component Type, Scope, Rows, and Columns as Result Type.\""
    ),
    Rule(
      "OpCooperativeMatrixReduceNV.IdResultType",
      Rule.Target.Operand("OpCooperativeMatrixReduceNV", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Opaque("OpTypeCooperativeMatrixKHR"))),
      Environments.All,
      "SPV_NV_cooperative_matrix2 rev 2, section 3.49.13 Arithmetic Instructions, OpCooperativeMatrixReduceNV: \"Result Type must be an OpTypeCooperativeMatrixKHR\""
    ),
    Rule(
      "OpCooperativeMatrixReduceNV.Matrix",
      Rule.Target.Operand("OpCooperativeMatrixReduceNV", 2, "Matrix", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeCooperativeMatrixKHR"))),
      Environments.All,
      "SPV_NV_cooperative_matrix2 rev 2, section 3.49.13 Arithmetic Instructions, OpCooperativeMatrixReduceNV: \"The type of Matrix must be an OpTypeCooperativeMatrixKHR with the same Component Type as Result Type.\""
    ),
    Rule(
      "OpCooperativeMatrixReduceNV.CombineFunc",
      Rule.Target.Operand("OpCooperativeMatrixReduceNV", 4, "CombineFunc", OperandQuantifier.One),
      Predicate.Declares(Vec("OpFunction")),
      Environments.All,
      "SPV_NV_cooperative_matrix2 rev 2, section 3.49.13 Arithmetic Instructions, OpCooperativeMatrixReduceNV: \"CombineFunc must be an OpFunction with two parameters whose types and result type all match the component type of Matrix.\""
    ),
    Rule(
      "OpCooperativeMatrixReduceNV.Reduce",
      Rule.Target.Operand("OpCooperativeMatrixReduceNV", 3, "Reduce", OperandQuantifier.One),
      Predicate.MaskImpliesNot(4L, 3L),
      Environments.All,
      "SPV_NV_cooperative_matrix2 rev 2: \"It is invalid to combine 2x2 with Row or Column.\""
    ),
    Rule(
      "OpCooperativeMatrixLoadTensorNV.IdResultType",
      Rule.Target.Operand("OpCooperativeMatrixLoadTensorNV", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Opaque("OpTypeCooperativeMatrixKHR"))),
      Environments.All,
      "SPV_NV_cooperative_matrix2 rev 2, section 3.49.8 Memory Instructions, OpCooperativeMatrixLoadTensorNV: \"Result Type is the type of the loaded object. It must be a cooperative matrix type.\""
    ),
    Rule(
      "OpCooperativeMatrixLoadTensorNV.Pointer",
      Rule.Target.Operand("OpCooperativeMatrixLoadTensorNV", 2, "Pointer", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Pointer)),
      Environments.All,
      "SPV_NV_cooperative_matrix2 rev 2, section 3.49.8 Memory Instructions, OpCooperativeMatrixLoadTensorNV: \"Pointer is a pointer from which the matrix will be loaded.\""
    ),
    Rule(
      "OpCooperativeMatrixLoadTensorNV.Object",
      Rule.Target.Operand("OpCooperativeMatrixLoadTensorNV", 3, "Object", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPV_NV_cooperative_matrix2 rev 2, section 3.49.8 Memory Instructions, OpCooperativeMatrixLoadTensorNV: \"It must have the same type as Result Type.\""
    ),
    Rule(
      "OpCooperativeMatrixLoadTensorNV.TensorLayout",
      Rule.Target.Operand("OpCooperativeMatrixLoadTensorNV", 4, "TensorLayout", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeTensorLayoutNV"))),
      Environments.All,
      "SPV_NV_cooperative_matrix2 rev 2, section 3.49.8 Memory Instructions, OpCooperativeMatrixLoadTensorNV: \"TensorLayout is a tensor layout that affects addressing calculations.\""
    ),
    Rule(
      "OpCooperativeMatrixLoadTensorNV.MemoryOperand",
      Rule.Target.Operand("OpCooperativeMatrixLoadTensorNV", 5, "Memory Operand", OperandQuantifier.One),
      Predicate.MaskExcludes(MemoryAccess.MakePointerAvailable),
      Environments.All,
      "SPV_NV_cooperative_matrix2 rev 2, section 3.26 Memory Operands: \"Not valid with OpLoad or OpCooperativeMatrixLoadKHR or OpCooperativeMatrixLoadTensorNV\""
    ),
    Rule(
      "OpCooperativeMatrixLoadTensorNV.TensorAddressingOperands",
      Rule.Target.Operand("OpCooperativeMatrixLoadTensorNV", 6, "Tensor Addressing Operands", OperandQuantifier.One),
      Predicate.MaskedPointerStorageClass(
        2,
        TensorAddressingOperands.DecodeFunc,
        Vec(StorageClass.PhysicalStorageBuffer, StorageClass.StorageBuffer)
      ),
      Environments.All,
      "SPV_NV_cooperative_matrix2 rev 2, section 3.49.8 Memory Instructions, OpCooperativeMatrixLoadTensorNV: \"If the operands include DecodeFunc, then Pointer must point to PhysicalStorageBuffer or StorageBuffer storage class.\""
    ),
    Rule(
      "OpCooperativeMatrixLoadTensorNV.TensorAddressingOperands.TensorView",
      Rule.Target.Operand("OpCooperativeMatrixLoadTensorNV", 6, "Tensor Addressing Operands", OperandQuantifier.One),
      Predicate.MaskParameter(
        TensorAddressingOperands.TensorView,
        0,
        Vec(TypeCheck.AnyOf(Vec(
          TypeCheck.Declares(Vec("OpTypeTensorViewNV")),
          TypeCheck.TypeOf(Vec(TypeClass.Opaque("OpTypeTensorViewNV")))
        )))
      ),
      Environments.All,
      "SPV_NV_cooperative_matrix2 rev 2: \"The <id> of a tensor view is specified in a subsequent operand.\""
    ),
    Rule(
      "OpCooperativeMatrixLoadTensorNV.TensorAddressingOperands.DecodeFunc",
      Rule.Target.Operand("OpCooperativeMatrixLoadTensorNV", 6, "Tensor Addressing Operands", OperandQuantifier.One),
      Predicate.MaskParameter(TensorAddressingOperands.DecodeFunc, 0, Vec(TypeCheck.Declares(Vec("OpFunction")))),
      Environments.All,
      "SPV_NV_cooperative_matrix2 rev 2: \"The <id> of a function is specified in a subsequent operand.\""
    ),
    Rule(
      "OpCooperativeMatrixStoreTensorNV.Pointer",
      Rule.Target.Operand("OpCooperativeMatrixStoreTensorNV", 0, "Pointer", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Pointer)),
      Environments.All,
      "SPV_NV_cooperative_matrix2 rev 2, section 3.49.8 Memory Instructions, OpCooperativeMatrixStoreTensorNV: \"Pointer is a pointer to which the matrix will be stored.\""
    ),
    Rule(
      "OpCooperativeMatrixStoreTensorNV.Object",
      Rule.Target.Operand("OpCooperativeMatrixStoreTensorNV", 1, "Object", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeCooperativeMatrixKHR"))),
      Environments.All,
      "SPV_NV_cooperative_matrix2 rev 2, section 3.49.8 Memory Instructions, OpCooperativeMatrixStoreTensorNV: \"Its type must be an OpTypeCooperativeMatrixKHR.\""
    )
  )

  private def extCooperativeMatrix2_1: Vec[Rule] = Vec(
    Rule(
      "OpCooperativeMatrixStoreTensorNV.TensorLayout",
      Rule.Target.Operand("OpCooperativeMatrixStoreTensorNV", 2, "TensorLayout", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeTensorLayoutNV"))),
      Environments.All,
      "SPV_NV_cooperative_matrix2 rev 2, section 3.49.8 Memory Instructions, OpCooperativeMatrixStoreTensorNV: \"TensorLayout is a tensor layout that affects addressing calculations.\""
    ),
    Rule(
      "OpCooperativeMatrixStoreTensorNV.MemoryOperand",
      Rule.Target.Operand("OpCooperativeMatrixStoreTensorNV", 3, "Memory Operand", OperandQuantifier.One),
      Predicate.MaskExcludes(MemoryAccess.MakePointerVisible),
      Environments.All,
      "SPV_NV_cooperative_matrix2 rev 2, section 3.26 Memory Operands: \"Not valid with OpStore or OpCooperativeMatrixStoreKHR or OpCooperativeMatrixStoreTensorNV\""
    ),
    Rule(
      "OpCooperativeMatrixStoreTensorNV.TensorAddressingOperands",
      Rule.Target.Operand("OpCooperativeMatrixStoreTensorNV", 4, "Tensor Addressing Operands", OperandQuantifier.One),
      Predicate.MaskExcludes(TensorAddressingOperands.DecodeFunc),
      Environments.All,
      "SPV_NV_cooperative_matrix2 rev 2: \"DecodeFunc is not allowed with OpCooperativeMatrixStoreTensorNV.\""
    ),
    Rule(
      "OpCooperativeMatrixStoreTensorNV.TensorAddressingOperands.TensorView",
      Rule.Target.Operand("OpCooperativeMatrixStoreTensorNV", 4, "Tensor Addressing Operands", OperandQuantifier.One),
      Predicate.MaskParameter(
        TensorAddressingOperands.TensorView,
        0,
        Vec(TypeCheck.AnyOf(Vec(
          TypeCheck.Declares(Vec("OpTypeTensorViewNV")),
          TypeCheck.TypeOf(Vec(TypeClass.Opaque("OpTypeTensorViewNV")))
        )))
      ),
      Environments.All,
      "SPV_NV_cooperative_matrix2 rev 2: \"The <id> of a tensor view is specified in a subsequent operand.\""
    ),
    Rule(
      "OpCooperativeMatrixPerElementOpNV.IdResultType",
      Rule.Target.Operand("OpCooperativeMatrixPerElementOpNV", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Result, TypeRef.Operand(2), TypeAspect.Type, true),
      Environments.All,
      "SPV_NV_cooperative_matrix2 rev 2, section 3.49.9 Function Instructions, OpCooperativeMatrixPerElementOpNV: \"Result Type must match the type of Matrix.\""
    ),
    Rule(
      "OpCooperativeMatrixPerElementOpNV.Matrix",
      Rule.Target.Operand("OpCooperativeMatrixPerElementOpNV", 2, "Matrix", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeCooperativeMatrixKHR"))),
      Environments.All,
      "SPV_NV_cooperative_matrix2 rev 2, section 3.49.9 Function Instructions, OpCooperativeMatrixPerElementOpNV: \"The type of Matrix must be an OpTypeCooperativeMatrixKHR.\""
    ),
    Rule(
      "OpCooperativeMatrixPerElementOpNV.Operands",
      Rule.Target.Operand("OpCooperativeMatrixPerElementOpNV", 4, "Operands", OperandQuantifier.Repeated),
      Predicate.ArgumentMatchesFunction(function = 3, argumentsFrom = 4, parametersFrom = 3),
      Environments.All,
      "SPV_NV_cooperative_matrix2 rev 2, section 3.49.9 Function Instructions, OpCooperativeMatrixPerElementOpNV: \"any optional operands are passed in order as the remaining parameters.\""
    ),
    Rule(
      "OpCooperativeMatrixPerElementOpNV.Func",
      Rule.Target.Operand("OpCooperativeMatrixPerElementOpNV", 3, "Func", OperandQuantifier.One),
      Predicate.Declares(Vec("OpFunction")),
      Environments.All,
      "SPV_NV_cooperative_matrix2 rev 2, section 3.49.9 Function Instructions, OpCooperativeMatrixPerElementOpNV: \"Func must be an OpFunction whose return type matches the component type of Matrix\""
    ),
    Rule(
      "OpCooperativeMatrixTransposeNV.IdResultType",
      Rule.Target.Operand("OpCooperativeMatrixTransposeNV", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Opaque("OpTypeCooperativeMatrixKHR"))),
      Environments.All,
      "SPV_NV_cooperative_matrix2 rev 2, section 3.49.11 Conversion Instructions, OpCooperativeMatrixTransposeNV: \"Result Type must be an OpTypeCooperativeMatrixKHR.\""
    ),
    Rule(
      "OpCooperativeMatrixTransposeNV.Matrix",
      Rule.Target.Operand("OpCooperativeMatrixTransposeNV", 2, "Matrix", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeCooperativeMatrixKHR"))),
      Environments.All,
      "SPV_NV_cooperative_matrix2 rev 2, section 3.49.11 Conversion Instructions, OpCooperativeMatrixTransposeNV: \"The type of Matrix must be an OpTypeCooperativeMatrixKHR with the same Scope as Result Type, and with Rows, and Columns swapped relative to Result Type.\""
    )
  )

  private def extCooperativeVector_0: Vec[Rule] = Vec(
    Rule(
      "OpTypeVectorIdEXT.ComponentType",
      Rule.Target.Operand("OpTypeVectorIdEXT", 1, "Component Type", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Integer, TypeClass.Floating)),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section 3.42.6 Type-Declaration Instructions, OpTypeCooperativeVectorNV: \"Component Type must be a scalar numerical type.\""
    ),
    Rule(
      "OpTypeVectorIdEXT.ComponentCount",
      Rule.Target.Operand("OpTypeVectorIdEXT", 2, "Component Count", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.IdClassOf(Vec(IdClass.Constant, IdClass.SpecConstant)),
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L)
      )),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section 3.42.6 Type-Declaration Instructions, OpTypeCooperativeVectorNV: \"Component Count must be a constant instruction with scalar 32-bit integer type.\""
    ),
    Rule(
      "OpCooperativeVectorLoadNV.IdResultType",
      Rule.Target.Operand("OpCooperativeVectorLoadNV", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Opaque("OpTypeVectorIdEXT"))),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section 3.42.8 Memory Instructions, OpCooperativeVectorLoadNV: \"Result Type is the type of the loaded object. It must be a cooperative vector type.\""
    ),
    Rule(
      "OpCooperativeVectorLoadNV.Pointer",
      Rule.Target.Operand("OpCooperativeVectorLoadNV", 2, "Pointer", OperandQuantifier.One),
      Predicate.Pointer(Vec(5L, 4L, 12L, 5349L), Vec(TypeClass.Composite)),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section 3.42.8 Memory Instructions, OpCooperativeVectorLoadNV: \"Its type must be an OpTypePointer whose whose Type operand is an array type with a scalar or vector Element Type.\""
    ),
    Rule(
      "OpCooperativeVectorStoreNV.Pointer",
      Rule.Target.Operand("OpCooperativeVectorStoreNV", 0, "Pointer", OperandQuantifier.One),
      Predicate.Pointer(Vec(5L, 4L, 12L, 5349L), Vec(TypeClass.Composite)),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section 3.42.8 Memory Instructions, OpCooperativeVectorStoreNV: \"Its type must be an OpTypePointer whose whose Type operand is an array type with a scalar or vector Element Type.\""
    ),
    Rule(
      "OpCooperativeVectorStoreNV.Object",
      Rule.Target.Operand("OpCooperativeVectorStoreNV", 2, "Object", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeVectorIdEXT"))),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section 3.42.8 Memory Instructions, OpCooperativeVectorStoreNV: \"Its type must be an OpTypeCooperativeVectorNV.\""
    ),
    Rule(
      "OpCooperativeVectorMatrixMulAddNV.IdResultType",
      Rule.Target.Operand("OpCooperativeVectorMatrixMulAddNV", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Opaque("OpTypeVectorIdEXT"))),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section Modifications to the SPIR-V Specification, Version 1.6, OpCooperativeVectorMatrixMulAddNV: \"Result Type must be a cooperative vector type.\""
    ),
    Rule(
      "OpCooperativeVectorMatrixMulAddNV.Input",
      Rule.Target.Operand("OpCooperativeVectorMatrixMulAddNV", 2, "Input", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeVectorIdEXT"))),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section Modifications to the SPIR-V Specification, Version 1.6, OpCooperativeVectorMatrixMulAddNV: \"Input must be a cooperative vector.\""
    ),
    Rule(
      "OpCooperativeVectorMatrixMulAddNV.Matrix",
      Rule.Target.Operand("OpCooperativeVectorMatrixMulAddNV", 4, "Matrix", OperandQuantifier.One),
      Predicate.Pointer(Vec(5L, 12L, 5349L), Vec(TypeClass.Composite)),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section Modifications to the SPIR-V Specification, Version 1.6, OpCooperativeVectorMatrixMulAddNV: \"Its type must be an OpTypePointer whose Type operand is an array type with a scalar Element Type.\""
    ),
    Rule(
      "OpCooperativeVectorMatrixMulNV.IdResultType",
      Rule.Target.Operand("OpCooperativeVectorMatrixMulNV", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Opaque("OpTypeVectorIdEXT"))),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section Modifications to the SPIR-V Specification, Version 1.6, OpCooperativeVectorMatrixMulAddNV: \"Result Type must be a cooperative vector type.\""
    ),
    Rule(
      "OpCooperativeVectorMatrixMulNV.Input",
      Rule.Target.Operand("OpCooperativeVectorMatrixMulNV", 2, "Input", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeVectorIdEXT"))),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section Modifications to the SPIR-V Specification, Version 1.6, OpCooperativeVectorMatrixMulAddNV: \"Input must be a cooperative vector.\""
    ),
    Rule(
      "OpCooperativeVectorOuterProductAccumulateNV.A",
      Rule.Target.Operand("OpCooperativeVectorOuterProductAccumulateNV", 2, "A", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeVectorIdEXT"))),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section Modifications to the SPIR-V Specification, Version 1.6, OpCooperativeVectorOuterProductAccumulateNV: \"A and B must have cooperative vector types with the same Component Type.\""
    ),
    Rule(
      "OpCooperativeVectorOuterProductAccumulateNV.B",
      Rule.Target.Operand("OpCooperativeVectorOuterProductAccumulateNV", 3, "B", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeVectorIdEXT"))),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section Modifications to the SPIR-V Specification, Version 1.6, OpCooperativeVectorOuterProductAccumulateNV: \"A and B must have cooperative vector types with the same Component Type.\""
    ),
    Rule(
      "OpCooperativeVectorReduceSumAccumulateNV.V",
      Rule.Target.Operand("OpCooperativeVectorReduceSumAccumulateNV", 2, "V", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeVectorIdEXT"))),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section Modifications to the SPIR-V Specification, Version 1.6, OpCooperativeVectorReduceSumAccumulateNV: \"V must have a cooperative vector type.\""
    ),
    Rule(
      "OpCooperativeVectorLoadNV.Offset",
      Rule.Target.Operand("OpCooperativeVectorLoadNV", 3, "Offset", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section 3.42.8 Memory Instructions, OpCooperativeVectorLoadNV: \"Offset must be a 32-bit integer.\""
    ),
    Rule(
      "OpCooperativeVectorLoadNV.MemoryAccess",
      Rule.Target.Operand("OpCooperativeVectorLoadNV", 4, "MemoryAccess", OperandQuantifier.Optional),
      Predicate.MaskExcludes(MemoryAccess.MakePointerAvailable),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section 3.26 Memory Operands: \"Not valid with OpLoad or OpCooperativeVectorLoadNV\""
    )
  )

  private def extCooperativeVector_1: Vec[Rule] = Vec(
    Rule(
      "OpCooperativeVectorStoreNV.Offset",
      Rule.Target.Operand("OpCooperativeVectorStoreNV", 1, "Offset", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section 3.42.8 Memory Instructions, OpCooperativeVectorStoreNV: \"Offset must be a 32-bit integer.\""
    ),
    Rule(
      "OpCooperativeVectorStoreNV.MemoryAccess",
      Rule.Target.Operand("OpCooperativeVectorStoreNV", 3, "MemoryAccess", OperandQuantifier.Optional),
      Predicate.MaskExcludes(MemoryAccess.MakePointerVisible),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section 3.26 Memory Operands: \"Not valid with OpStore or OpCooperativeVectorStoreNV\""
    ),
    Rule(
      "OpCooperativeVectorMatrixMulAddNV.InputInterpretation",
      Rule.Target.Operand("OpCooperativeVectorMatrixMulAddNV", 3, "InputInterpretation", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L))),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section Modifications to the SPIR-V Specification, Version 1.6, OpCooperativeVectorMatrixMulAddNV: \"InputInterpretation, MatrixInterpretation, BiasInterpretation, M, and K must be 32-bit integers.\""
    ),
    Rule(
      "OpCooperativeVectorMatrixMulAddNV.MatrixInterpretation",
      Rule.Target.Operand("OpCooperativeVectorMatrixMulAddNV", 6, "MatrixInterpretation", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L))),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section Modifications to the SPIR-V Specification, Version 1.6, OpCooperativeVectorMatrixMulAddNV: \"InputInterpretation, MatrixInterpretation, BiasInterpretation, M, and K must be 32-bit integers.\""
    ),
    Rule(
      "OpCooperativeVectorMatrixMulAddNV.M",
      Rule.Target.Operand("OpCooperativeVectorMatrixMulAddNV", 10, "M", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L))),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section Modifications to the SPIR-V Specification, Version 1.6, OpCooperativeVectorMatrixMulAddNV: \"InputInterpretation, MatrixInterpretation, BiasInterpretation, M, and K must be 32-bit integers.\""
    ),
    Rule(
      "OpCooperativeVectorMatrixMulAddNV.K",
      Rule.Target.Operand("OpCooperativeVectorMatrixMulAddNV", 11, "K", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L))),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section Modifications to the SPIR-V Specification, Version 1.6, OpCooperativeVectorMatrixMulAddNV: \"InputInterpretation, MatrixInterpretation, BiasInterpretation, M, and K must be 32-bit integers.\""
    ),
    Rule(
      "OpCooperativeVectorMatrixMulAddNV.MemoryLayout",
      Rule.Target.Operand("OpCooperativeVectorMatrixMulAddNV", 12, "MemoryLayout", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L))),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section Modifications to the SPIR-V Specification, Version 1.6, OpCooperativeVectorMatrixMulAddNV: \"It must come from a 32-bit integer constant instruction\""
    ),
    Rule(
      "OpCooperativeVectorMatrixMulAddNV.Transpose",
      Rule.Target.Operand("OpCooperativeVectorMatrixMulAddNV", 13, "Transpose", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Bool), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section Modifications to the SPIR-V Specification, Version 1.6, OpCooperativeVectorMatrixMulAddNV: \"Transpose must have a scalar boolean type.\""
    ),
    Rule(
      "OpCooperativeVectorMatrixMulNV.InputInterpretation",
      Rule.Target.Operand("OpCooperativeVectorMatrixMulNV", 3, "InputInterpretation", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L))),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section Modifications to the SPIR-V Specification, Version 1.6, OpCooperativeVectorMatrixMulAddNV: \"InputInterpretation, MatrixInterpretation, BiasInterpretation, M, and K must be 32-bit integers.\""
    ),
    Rule(
      "OpCooperativeVectorMatrixMulNV.MatrixInterpretation",
      Rule.Target.Operand("OpCooperativeVectorMatrixMulNV", 6, "MatrixInterpretation", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L))),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section Modifications to the SPIR-V Specification, Version 1.6, OpCooperativeVectorMatrixMulAddNV: \"InputInterpretation, MatrixInterpretation, BiasInterpretation, M, and K must be 32-bit integers.\""
    ),
    Rule(
      "OpCooperativeVectorMatrixMulNV.M",
      Rule.Target.Operand("OpCooperativeVectorMatrixMulNV", 7, "M", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L))),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section Modifications to the SPIR-V Specification, Version 1.6, OpCooperativeVectorMatrixMulAddNV: \"InputInterpretation, MatrixInterpretation, BiasInterpretation, M, and K must be 32-bit integers.\""
    ),
    Rule(
      "OpCooperativeVectorMatrixMulNV.K",
      Rule.Target.Operand("OpCooperativeVectorMatrixMulNV", 8, "K", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L))),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section Modifications to the SPIR-V Specification, Version 1.6, OpCooperativeVectorMatrixMulAddNV: \"InputInterpretation, MatrixInterpretation, BiasInterpretation, M, and K must be 32-bit integers.\""
    ),
    Rule(
      "OpCooperativeVectorMatrixMulNV.MemoryLayout",
      Rule.Target.Operand("OpCooperativeVectorMatrixMulNV", 9, "MemoryLayout", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L))),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section Modifications to the SPIR-V Specification, Version 1.6, OpCooperativeVectorMatrixMulAddNV: \"It must come from a 32-bit integer constant instruction\""
    ),
    Rule(
      "OpCooperativeVectorMatrixMulNV.Transpose",
      Rule.Target.Operand("OpCooperativeVectorMatrixMulNV", 10, "Transpose", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Bool), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section Modifications to the SPIR-V Specification, Version 1.6, OpCooperativeVectorMatrixMulAddNV: \"Transpose must have a scalar boolean type.\""
    ),
    Rule(
      "OpCooperativeVectorMatrixMulAddNV.MatrixOffset",
      Rule.Target.Operand("OpCooperativeVectorMatrixMulAddNV", 5, "MatrixOffset", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section Modifications to the SPIR-V Specification, Version 1.6, OpCooperativeVectorMatrixMulAddNV: \"MatrixOffset must be a 32 bit integer.\""
    ),
    Rule(
      "OpCooperativeVectorMatrixMulAddNV.Bias",
      Rule.Target.Operand("OpCooperativeVectorMatrixMulAddNV", 7, "Bias", OperandQuantifier.One),
      Predicate.Pointer(Vec(5L, 12L, 5349L), Vec(TypeClass.Composite)),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section Modifications to the SPIR-V Specification, Version 1.6, OpCooperativeVectorMatrixMulAddNV: \"Its type must be an OpTypePointer whose Type operand is an array type with a scalar Element Type.\""
    )
  )

  private def extCooperativeVector_2: Vec[Rule] = Vec(
    Rule(
      "OpCooperativeVectorMatrixMulAddNV.BiasOffset",
      Rule.Target.Operand("OpCooperativeVectorMatrixMulAddNV", 8, "BiasOffset", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section Modifications to the SPIR-V Specification, Version 1.6, OpCooperativeVectorMatrixMulAddNV: \"BiasOffset must be a 32 bit integer.\""
    ),
    Rule(
      "OpCooperativeVectorMatrixMulAddNV.BiasInterpretation",
      Rule.Target.Operand("OpCooperativeVectorMatrixMulAddNV", 9, "BiasInterpretation", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L))),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section Modifications to the SPIR-V Specification, Version 1.6, OpCooperativeVectorMatrixMulAddNV: \"InputInterpretation, MatrixInterpretation, BiasInterpretation, M, and K must be 32-bit integers.\""
    ),
    Rule(
      "OpCooperativeVectorMatrixMulNV.Matrix",
      Rule.Target.Operand("OpCooperativeVectorMatrixMulNV", 4, "Matrix", OperandQuantifier.One),
      Predicate.Pointer(Vec(5L, 12L, 5349L), Vec(TypeClass.Composite)),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section Modifications to the SPIR-V Specification, Version 1.6, OpCooperativeVectorMatrixMulAddNV: \"Its type must be an OpTypePointer whose Type operand is an array type with a scalar Element Type.\""
    ),
    Rule(
      "OpCooperativeVectorMatrixMulNV.MatrixOffset",
      Rule.Target.Operand("OpCooperativeVectorMatrixMulNV", 5, "MatrixOffset", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section Modifications to the SPIR-V Specification, Version 1.6, OpCooperativeVectorMatrixMulAddNV: \"MatrixOffset must be a 32 bit integer.\""
    ),
    Rule(
      "OpCooperativeVectorOuterProductAccumulateNV.Pointer",
      Rule.Target.Operand("OpCooperativeVectorOuterProductAccumulateNV", 0, "Pointer", OperandQuantifier.One),
      Predicate.Pointer(Vec(5L, 4L, 12L, 5349L), Vec(TypeClass.Composite)),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section Modifications to the SPIR-V Specification, Version 1.6, OpCooperativeVectorOuterProductAccumulateNV: \"Its type must be an OpTypePointer whose Type is an array type with a scalar of vector Element Type. The storage class of Pointer must be Workgroup, CrossWorkgroup, StorageBuffer or PhysicalStorageBuffer.\""
    ),
    Rule(
      "OpCooperativeVectorOuterProductAccumulateNV.Offset",
      Rule.Target.Operand("OpCooperativeVectorOuterProductAccumulateNV", 1, "Offset", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section Modifications to the SPIR-V Specification, Version 1.6, OpCooperativeVectorOuterProductAccumulateNV: \"must be a 32 bit integer.\""
    ),
    Rule(
      "OpCooperativeVectorOuterProductAccumulateNV.MemoryLayout",
      Rule.Target.Operand("OpCooperativeVectorOuterProductAccumulateNV", 4, "MemoryLayout", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L))),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section Modifications to the SPIR-V Specification, Version 1.6, OpCooperativeVectorOuterProductAccumulateNV: \"It must come from a 32-bit integer constant instruction\""
    ),
    Rule(
      "OpCooperativeVectorOuterProductAccumulateNV.MatrixInterpretation",
      Rule.Target.Operand(
        "OpCooperativeVectorOuterProductAccumulateNV",
        5,
        "MatrixInterpretation",
        OperandQuantifier.One
      ),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section Modifications to the SPIR-V Specification, Version 1.6, OpCooperativeVectorOuterProductAccumulateNV: \"MatrixInterpretation controls the type used for accumulation and must be a 32 bit integer.\""
    ),
    Rule(
      "OpCooperativeVectorOuterProductAccumulateNV.MatrixStride",
      Rule.Target.Operand("OpCooperativeVectorOuterProductAccumulateNV", 6, "MatrixStride", OperandQuantifier.Optional),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section Modifications to the SPIR-V Specification, Version 1.6, OpCooperativeVectorOuterProductAccumulateNV: \"It must be a scalar 32 bit integer and its exact semantics depend on MemoryLayout.\""
    ),
    Rule(
      "OpCooperativeVectorReduceSumAccumulateNV.Pointer",
      Rule.Target.Operand("OpCooperativeVectorReduceSumAccumulateNV", 0, "Pointer", OperandQuantifier.One),
      Predicate.Pointer(Vec(5L, 4L, 12L, 5349L), Vec(TypeClass.Composite)),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section Modifications to the SPIR-V Specification, Version 1.6, OpCooperativeVectorReduceSumAccumulateNV: \"Its type must be an OpTypePointer whose Type operand is an array type whose Element Type is a scalar or vector type. The storage class of Pointer must be Workgroup, CrossWorkgroup, StorageBuffer or PhysicalStorageBuffer.\""
    ),
    Rule(
      "OpCooperativeVectorReduceSumAccumulateNV.Offset",
      Rule.Target.Operand("OpCooperativeVectorReduceSumAccumulateNV", 1, "Offset", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_NV_cooperative_vector rev 2, section Modifications to the SPIR-V Specification, Version 1.6, OpCooperativeVectorReduceSumAccumulateNV: \"must be a 32 bit integer.\""
    )
  )

  private def extTensorARM: Vec[Rule] = Vec(
    Rule(
      "OpTypeTensorARM.ElementType",
      Rule.Target.Operand("OpTypeTensorARM", 1, "Element Type", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Scalar)),
      Environments.All,
      "SPV_ARM_tensors rev 2, section Instructions, OpTypeTensorARM: \"Element Type is the type of the individual elements of the tensor. It must be a scalar type.\""
    ),
    Rule(
      "OpTypeTensorARM.Rank",
      Rule.Target.Operand("OpTypeTensorARM", 2, "Rank", OperandQuantifier.Optional),
      Predicate.All(Vec(
        Predicate.IdClassOf(Vec(IdClass.Constant, IdClass.SpecConstant)),
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L)
      )),
      Environments.All,
      "SPV_ARM_tensors rev 2, section Instructions, OpTypeTensorARM: \"Rank must come from a constant instruction of scalar integer type and is interpreted as unsigned.\""
    ),
    Rule(
      "OpTypeTensorARM.Shape",
      Rule.Target.Operand("OpTypeTensorARM", 3, "Shape", OperandQuantifier.Optional),
      Predicate.All(Vec(
        Predicate.Declares(Vec("OpConstantComposite", "OpSpecConstantComposite", "OpConstantNull")),
        Predicate.ValueOf(Vec(TypeClass.Composite))
      )),
      Environments.All,
      "SPV_ARM_tensors rev 2, section Instructions, OpTypeTensorARM: \"Shape must be a constant instruction of type OpTypeArray whose Element Type is an integer, interpreted as unsigned, and whose Length is equal to Rank.\""
    ),
    Rule(
      "OpTensorReadARM.IdResultType",
      Rule.Target.Operand("OpTensorReadARM", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Scalar, TypeClass.Composite)),
      Environments.All,
      "SPV_ARM_tensors rev 2, section Instructions, OpTensorReadARM: \"Result Type must be a scalar type or array of scalar type.\""
    ),
    Rule(
      "OpTensorReadARM.Tensor",
      Rule.Target.Operand("OpTensorReadARM", 2, "Tensor", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeTensorARM"))),
      Environments.All,
      "SPV_ARM_tensors rev 2, section Instructions, OpTensorReadARM: \"Tensor must be a Ranked Tensor.\""
    ),
    Rule(
      "OpTensorReadARM.Coordinates",
      Rule.Target.Operand("OpTensorReadARM", 3, "Coordinates", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Composite)),
      Environments.All,
      "SPV_ARM_tensors rev 2, section Instructions, OpTensorReadARM: \"Coordinates is an array whose Element Type must be an integer type and whose Length must be equal to the Rank of Tensor.\""
    ),
    Rule(
      "OpTensorWriteARM.Tensor",
      Rule.Target.Operand("OpTensorWriteARM", 0, "Tensor", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeTensorARM"))),
      Environments.All,
      "SPV_ARM_tensors rev 2, section Instructions, OpTensorWriteARM: \"Tensor must be a Ranked Tensor.\""
    ),
    Rule(
      "OpTensorWriteARM.Coordinates",
      Rule.Target.Operand("OpTensorWriteARM", 1, "Coordinates", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Composite)),
      Environments.All,
      "SPV_ARM_tensors rev 2, section Instructions, OpTensorWriteARM: \"Coordinates is an array whose Element Type must be an integer type and whose Length must be equal to the Rank of Tensor.\""
    ),
    Rule(
      "OpTensorWriteARM.Object",
      Rule.Target.Operand("OpTensorWriteARM", 2, "Object", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Scalar, TypeClass.Composite)),
      Environments.All,
      "SPV_ARM_tensors rev 2, section Instructions, OpTensorWriteARM: \"Object must be an object of scalar type or array of scalar type.\""
    ),
    Rule(
      "OpTensorQuerySizeARM.IdResultType",
      Rule.Target.Operand("OpTensorQuerySizeARM", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPV_ARM_tensors rev 2, section Instructions, OpTensorQuerySizeARM: \"Result Type must be an integer type scalar.\""
    ),
    Rule(
      "OpTensorQuerySizeARM.Dimension",
      Rule.Target.Operand("OpTensorQuerySizeARM", 3, "Dimension", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.IdClassOf(Vec(IdClass.Constant, IdClass.SpecConstant)),
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L)
      )),
      Environments.All,
      "SPV_ARM_tensors rev 2, section Instructions, OpTensorQuerySizeARM: \"Dimension is a constant instruction of scalar integer type that is used to specify the dimension being queried.\""
    ),
    Rule(
      "OpTensorQuerySizeARM.Tensor",
      Rule.Target.Operand("OpTensorQuerySizeARM", 2, "Tensor", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeTensorARM"))),
      Environments.All,
      "SPV_ARM_tensors rev 2, section Instructions, OpTensorQuerySizeARM: \"Tensor must be a Ranked Tensor.\""
    ),
    Rule(
      "OpTensorReadARM.TensorOperands",
      Rule.Target.Operand("OpTensorReadARM", 4, "TensorOperands", OperandQuantifier.Optional),
      Predicate.MaskExcludes(TensorOperands.MakeElementAvailableARM),
      Environments.All,
      "SPV_ARM_tensors rev 2, section Tensor Operands: \"Only valid with OpTensorWriteARM.\""
    ),
    Rule(
      "OpTensorWriteARM.TensorOperands.OutOfBoundsValueARM",
      Rule.Target.Operand("OpTensorWriteARM", 3, "TensorOperands", OperandQuantifier.Optional),
      Predicate.MaskExcludes(TensorOperands.OutOfBoundsValueARM),
      Environments.All,
      "SPV_ARM_tensors rev 2, section Tensor Operands: \"Only valid with OpTensorReadARM.\""
    ),
    Rule(
      "OpTensorWriteARM.TensorOperands.MakeElementVisibleARM",
      Rule.Target.Operand("OpTensorWriteARM", 3, "TensorOperands", OperandQuantifier.Optional),
      Predicate.MaskExcludes(TensorOperands.MakeElementVisibleARM),
      Environments.All,
      "SPV_ARM_tensors rev 2, section Tensor Operands: \"Only valid with OpTensorReadARM.\""
    )
  )

  private def extMediaBlockIO: Vec[Rule] = Vec(
    Rule(
      "OpSubgroupImageMediaBlockReadINTEL.Image",
      Rule.Target.Operand("OpSubgroupImageMediaBlockReadINTEL", 2, "Image", OperandQuantifier.One),
      Predicate.Image(false, Vec.empty, Vec(0L, 2L), Vec.empty, Vec.empty, false),
      Environments.All,
      "SPV_INTEL_media_block_io rev 1, OpSubgroupImageMediaBlockReadINTEL: \"Image must be an object whose type is OpTypeImage with a Sampled operand of 0 or 2.\""
    ),
    Rule(
      "OpSubgroupImageMediaBlockReadINTEL.Coordinate",
      Rule.Target.Operand("OpSubgroupImageMediaBlockReadINTEL", 3, "Coordinate", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.VectorOf(TypeClass.Integer))),
      Environments.All,
      "SPV_INTEL_media_block_io rev 1, OpSubgroupImageMediaBlockReadINTEL: \"must be a vector of integer type.\""
    ),
    Rule(
      "OpSubgroupImageMediaBlockReadINTEL.IdResultType",
      Rule.Target.Operand("OpSubgroupImageMediaBlockReadINTEL", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Scalar, TypeClass.Vector)),
      Environments.All,
      "SPV_INTEL_media_block_io rev 1, OpSubgroupImageMediaBlockReadINTEL: \"may be a scalar or a vector type.\""
    ),
    Rule(
      "OpSubgroupImageMediaBlockWriteINTEL.Image",
      Rule.Target.Operand("OpSubgroupImageMediaBlockWriteINTEL", 0, "Image", OperandQuantifier.One),
      Predicate.Image(false, Vec.empty, Vec(0L, 2L), Vec.empty, Vec.empty, false),
      Environments.All,
      "SPV_INTEL_media_block_io rev 1, OpSubgroupImageMediaBlockWriteINTEL: \"Image must be an object whose type is OpTypeImage with a Sampled operand of 0 or 2.\""
    ),
    Rule(
      "OpSubgroupImageMediaBlockWriteINTEL.Coordinate",
      Rule.Target.Operand("OpSubgroupImageMediaBlockWriteINTEL", 1, "Coordinate", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.VectorOf(TypeClass.Integer))),
      Environments.All,
      "SPV_INTEL_media_block_io rev 1, OpSubgroupImageMediaBlockWriteINTEL: \"must be a vector of integer type.\""
    ),
    Rule(
      "OpSubgroupImageMediaBlockWriteINTEL.Data",
      Rule.Target.Operand("OpSubgroupImageMediaBlockWriteINTEL", 4, "Data", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Scalar, TypeClass.Vector)),
      Environments.All,
      "SPV_INTEL_media_block_io rev 1, OpSubgroupImageMediaBlockWriteINTEL: \"The type of Data is used to compute the maximum size of the 2D region that may be written, and may be a scalar or a vector type.\""
    )
  )

  private def extFma: Vec[Rule] = Vec(
    Rule(
      "OpFmaKHR.IdResultType",
      Rule.Target.Operand("OpFmaKHR", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPV_KHR_fma rev 2, OpFmaKHR: \"Result Type must be a scalar or vector of floating-point type.\""
    ),
    Rule(
      "OpFmaKHR.Operand1",
      Rule.Target.Operand("OpFmaKHR", 2, "Operand 1", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_KHR_fma rev 2, OpFmaKHR: \"The types of Operand 1, Operand 2, and Operand 3 must be the same as Result Type.\""
    ),
    Rule(
      "OpFmaKHR.Operand2",
      Rule.Target.Operand("OpFmaKHR", 3, "Operand 2", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_KHR_fma rev 2, OpFmaKHR: \"The types of Operand 1, Operand 2, and Operand 3 must be the same as Result Type.\""
    ),
    Rule(
      "OpFmaKHR.Operand3",
      Rule.Target.Operand("OpFmaKHR", 4, "Operand 3", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_KHR_fma rev 2, OpFmaKHR: \"The types of Operand 1, Operand 2, and Operand 3 must be the same as Result Type.\""
    )
  )

  private def extArithmeticFence: Vec[Rule] = Vec(
    Rule(
      "OpArithmeticFenceEXT.Target",
      Rule.Target.Operand("OpArithmeticFenceEXT", 2, "Target", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPV_EXT_arithmetic_fence rev 2: \"Target must be scalar or vector of floating-point type.\""
    ),
    Rule(
      "OpArithmeticFenceEXT.IdResultType",
      Rule.Target.Operand("OpArithmeticFenceEXT", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Result, TypeRef.Operand(2), TypeAspect.Type, true),
      Environments.All,
      "SPV_EXT_arithmetic_fence rev 2: \"Result Type must be the same as the return type of the Target instruction.\""
    )
  )

  private def extPoisonFreeze: Vec[Rule] = Vec(
    Rule(
      "OpFreezeKHR.Value",
      Rule.Target.Operand("OpFreezeKHR", 2, "Value", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_KHR_poison_freeze rev 2, OpFreezeKHR: \"The Type of Value must be the same as Result Type.\""
    )
  )

  private def extTensorFloat32: Vec[Rule] = Vec(
    Rule(
      "OpRoundFToTF32INTEL.IdResultType",
      Rule.Target.Operand("OpRoundFToTF32INTEL", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(32L), -1L),
      Environments.All,
      "SPV_INTEL_tensor_float32_conversion rev 3, OpRoundFToTF32: \"Result Type must be a scalar or vector of 32-bit floating-point type.\""
    ),
    Rule(
      "OpRoundFToTF32INTEL.FloatValue",
      Rule.Target.Operand("OpRoundFToTF32INTEL", 2, "Float Value", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_INTEL_tensor_float32_conversion rev 3, OpRoundFToTF32: \"Float Value must have the same type as Result Type.\""
    )
  )

  private def extensionUnique_0: Vec[Rule] = Vec(
    Rule(
      "OpGroupNonUniformPartitionEXT.IdResultType",
      Rule.Target.Operand("OpGroupNonUniformPartitionEXT", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(4L), Vec(32L), -1L),
      Environments.All,
      "SPV_EXT_shader_subgroup_partitioned rev 1, OpGroupNonUniformPartitionEXT: \"Result Type must be a 4 component vector of 32 bit integer types.\""
    ),
    Rule(
      "OpGroupNonUniformPartitionEXT.Value",
      Rule.Target.Operand("OpGroupNonUniformPartitionEXT", 2, "Value", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Scalar, TypeClass.Vector)),
      Environments.All,
      "SPV_EXT_shader_subgroup_partitioned rev 1, OpGroupNonUniformPartitionEXT: \"Value must be a scalar or vector type.\""
    ),
    Rule(
      "OpConstantCompositeReplicateEXT.IdResultType",
      Rule.Target.Operand("OpConstantCompositeReplicateEXT", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Composite)),
      Environments.All,
      "SPV_EXT_replicated_composites rev 1, OpConstantCompositeReplicateEXT: \"Result Type must be a homegeneous composite type.\""
    ),
    Rule(
      "OpConstantCompositeReplicateEXT.Value",
      Rule.Target.Operand("OpConstantCompositeReplicateEXT", 2, "Value", OperandQuantifier.One),
      Predicate.Constituents(ConstituentAspect.Type(vectorException = false)),
      Environments.All,
      "SPV_EXT_replicated_composites rev 1, OpConstantCompositeReplicateEXT: \"Value must have the same type as the constituents of the result.\""
    ),
    Rule(
      "OpConstantCompositeReplicateEXT.Value.IdClass",
      Rule.Target.Operand("OpConstantCompositeReplicateEXT", 2, "Value", OperandQuantifier.One),
      Predicate.IdClassOf(Vec(IdClass.Constant, IdClass.Undef)),
      Environments.All,
      "SPV_EXT_replicated_composites rev 1, OpConstantCompositeReplicateEXT: \"Value must be the <id> of a non-specialization constant-instruction declarations or an *OpUndef*.\""
    ),
    Rule(
      "OpSpecConstantCompositeReplicateEXT.IdResultType",
      Rule.Target.Operand("OpSpecConstantCompositeReplicateEXT", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Composite)),
      Environments.All,
      "SPV_EXT_replicated_composites rev 1, OpSpecConstantCompositeReplicateEXT: \"Result Type must be a homogeneous composite type.\""
    ),
    Rule(
      "OpSpecConstantCompositeReplicateEXT.Value",
      Rule.Target.Operand("OpSpecConstantCompositeReplicateEXT", 2, "Value", OperandQuantifier.One),
      Predicate.Constituents(ConstituentAspect.Type(vectorException = false)),
      Environments.All,
      "SPV_EXT_replicated_composites rev 1, OpSpecConstantCompositeReplicateEXT: \"Value must have the same type as the constituents of the result.\""
    ),
    Rule(
      "OpSpecConstantCompositeReplicateEXT.Value.IdClass",
      Rule.Target.Operand("OpSpecConstantCompositeReplicateEXT", 2, "Value", OperandQuantifier.One),
      Predicate.IdClassOf(Vec(IdClass.SpecConstant, IdClass.Constant, IdClass.Undef)),
      Environments.All,
      "SPV_EXT_replicated_composites rev 1, OpSpecConstantCompositeReplicateEXT: \"Value must be the <id> of a specialization constant, constant declaration, or an *OpUndef*.\""
    ),
    Rule(
      "OpCompositeConstructReplicateEXT.IdResultType",
      Rule.Target.Operand("OpCompositeConstructReplicateEXT", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Composite)),
      Environments.All,
      "SPV_EXT_replicated_composites rev 1, OpCompositeConstructReplicateEXT: \"Result Type must be a homogeneous composite type.\""
    ),
    Rule(
      "OpCompositeConstructReplicateEXT.Value",
      Rule.Target.Operand("OpCompositeConstructReplicateEXT", 2, "Value", OperandQuantifier.One),
      Predicate.Constituents(ConstituentAspect.Type(vectorException = false)),
      Environments.All,
      "SPV_EXT_replicated_composites rev 1, OpCompositeConstructReplicateEXT: \"Value must have the same type as the constituents of the result.\""
    ),
    Rule(
      "OpBitcastExtractEXT.IdResultType",
      Rule.Target.Operand("OpBitcastExtractEXT", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer, TypeClass.Floating), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPV_EXT_ocp_microscaling_types rev 1, OpBitcastExtractEXT: \"Result Type must be a scalar or vector of numerical type with the same number of components as Base.\""
    ),
    Rule(
      "OpBitcastExtractEXT.Base",
      Rule.Target.Operand("OpBitcastExtractEXT", 2, "Base", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer, TypeClass.Floating), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPV_EXT_ocp_microscaling_types rev 1, OpBitcastExtractEXT: \"Base must be a scalar or vector of numerical type whose components must have a bit width greater than that of Result Type.\""
    ),
    Rule(
      "OpBitcastExtractEXT.Base.Width",
      Rule.Target.Operand("OpBitcastExtractEXT", 2, "Base", OperandQuantifier.One),
      Predicate.AtLeast(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentWidth),
      Environments.All,
      "SPV_EXT_ocp_microscaling_types rev 1, OpBitcastExtractEXT: \"Base must be a scalar or vector of numerical type whose components must have a bit width greater than that of Result Type.\""
    ),
    Rule(
      "OpBitcastExtractEXT.Offset",
      Rule.Target.Operand("OpBitcastExtractEXT", 3, "Offset", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPV_EXT_ocp_microscaling_types rev 1, OpBitcastExtractEXT: \"Offset must be a scalar integer type.\""
    ),
    Rule(
      "OpBitwiseFunctionINTEL.IdResultType",
      Rule.Target.Operand("OpBitwiseFunctionINTEL", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_ternary_bitwise_function rev 1: \"Result Type must be a scalar or vector of integer type.\""
    ),
    Rule(
      "OpBitwiseFunctionINTEL.A",
      Rule.Target.Operand("OpBitwiseFunctionINTEL", 2, "A", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_INTEL_ternary_bitwise_function rev 1: \"The types of A, B, and C must be the same as Result Type.\""
    )
  )

  private def extensionUnique_1: Vec[Rule] = Vec(
    Rule(
      "OpBitwiseFunctionINTEL.B",
      Rule.Target.Operand("OpBitwiseFunctionINTEL", 3, "B", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_INTEL_ternary_bitwise_function rev 1: \"The types of A, B, and C must be the same as Result Type.\""
    ),
    Rule(
      "OpBitwiseFunctionINTEL.C",
      Rule.Target.Operand("OpBitwiseFunctionINTEL", 4, "C", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_INTEL_ternary_bitwise_function rev 1: \"The types of A, B, and C must be the same as Result Type.\""
    ),
    Rule(
      "OpBitwiseFunctionINTEL.LUTIndex",
      Rule.Target.Operand("OpBitwiseFunctionINTEL", 5, "LUTIndex", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L))),
      Environments.All,
      "SPV_INTEL_ternary_bitwise_function rev 1: \"It must be a constant instruction with scalar 32-bit integer type.\""
    ),
    Rule(
      "OpUCountLeadingZerosINTEL.IdResultType",
      Rule.Target.Operand("OpUCountLeadingZerosINTEL", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec(32L), 0L),
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"Result Type must be a scalar or vector of integer type, whose Width operand is 32 and whose Signedness operand is 0.\""
    ),
    Rule(
      "OpUCountLeadingZerosINTEL.Operand",
      Rule.Target.Operand("OpUCountLeadingZerosINTEL", 2, "Operand", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"The type of Operand must be the same as Result Type.\""
    ),
    Rule(
      "OpUCountTrailingZerosINTEL.IdResultType",
      Rule.Target.Operand("OpUCountTrailingZerosINTEL", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec(32L), 0L),
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"Result Type must be a scalar or vector of integer type, whose Width operand is 32 and whose Signedness operand is 0.\""
    ),
    Rule(
      "OpUCountTrailingZerosINTEL.Operand",
      Rule.Target.Operand("OpUCountTrailingZerosINTEL", 2, "Operand", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"The type of Operand must be the same as Result Type.\""
    ),
    Rule(
      "OpAbsISubINTEL.IdResultType",
      Rule.Target.Operand("OpAbsISubINTEL", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, 0L),
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"Result Type must be a scalar or vector of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpAbsISubINTEL.Operand1",
      Rule.Target.Operand("OpAbsISubINTEL", 2, "Operand 1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same number of components as Result Type. They must have the same component width as Result Type.\""
    ),
    Rule(
      "OpAbsISubINTEL.Operand2",
      Rule.Target.Operand("OpAbsISubINTEL", 3, "Operand 2", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.ComponentCount, true),
        Predicate.Relates(TypeRef.Operand(3), TypeRef.Result, TypeAspect.ComponentWidth, true)
      )),
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same number of components as Result Type. They must have the same component width as Result Type.\""
    ),
    Rule(
      "OpAbsUSubINTEL.IdResultType",
      Rule.Target.Operand("OpAbsUSubINTEL", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, 0L),
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"Result Type must be a scalar or vector of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpAbsUSubINTEL.Operand1",
      Rule.Target.Operand("OpAbsUSubINTEL", 2, "Operand 1", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"The type of Operand 1 and Operand 2 must be the same as Result Type.\""
    ),
    Rule(
      "OpAbsUSubINTEL.Operand2",
      Rule.Target.Operand("OpAbsUSubINTEL", 3, "Operand 2", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"The type of Operand 1 and Operand 2 must be the same as Result Type.\""
    ),
    Rule(
      "OpIAddSatINTEL.IdResultType",
      Rule.Target.Operand("OpIAddSatINTEL", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"Result Type must be a scalar or vector of integer type.\""
    ),
    Rule(
      "OpIAddSatINTEL.Operand1",
      Rule.Target.Operand("OpIAddSatINTEL", 2, "Operand 1", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"The type of Operand 1 and Operand 2 must be the same as Result Type.\""
    ),
    Rule(
      "OpIAddSatINTEL.Operand2",
      Rule.Target.Operand("OpIAddSatINTEL", 3, "Operand 2", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"The type of Operand 1 and Operand 2 must be the same as Result Type.\""
    )
  )

  private def extensionUnique_2: Vec[Rule] = Vec(
    Rule(
      "OpIAverageINTEL.IdResultType",
      Rule.Target.Operand("OpIAverageINTEL", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"Result Type must be a scalar or vector of integer type.\""
    ),
    Rule(
      "OpIAverageINTEL.Operand1",
      Rule.Target.Operand("OpIAverageINTEL", 2, "Operand 1", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"The type of Operand 1 and Operand 2 must be the same as Result Type.\""
    ),
    Rule(
      "OpIAverageINTEL.Operand2",
      Rule.Target.Operand("OpIAverageINTEL", 3, "Operand 2", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"The type of Operand 1 and Operand 2 must be the same as Result Type.\""
    ),
    Rule(
      "OpIAverageRoundedINTEL.IdResultType",
      Rule.Target.Operand("OpIAverageRoundedINTEL", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"Result Type must be a scalar or vector of integer type.\""
    ),
    Rule(
      "OpIAverageRoundedINTEL.Operand1",
      Rule.Target.Operand("OpIAverageRoundedINTEL", 2, "Operand 1", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"The type of Operand 1 and Operand 2 must be the same as Result Type.\""
    ),
    Rule(
      "OpIAverageRoundedINTEL.Operand2",
      Rule.Target.Operand("OpIAverageRoundedINTEL", 3, "Operand 2", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"The type of Operand 1 and Operand 2 must be the same as Result Type.\""
    ),
    Rule(
      "OpISubSatINTEL.IdResultType",
      Rule.Target.Operand("OpISubSatINTEL", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"Result Type must be a scalar or vector of integer type.\""
    ),
    Rule(
      "OpISubSatINTEL.Operand1",
      Rule.Target.Operand("OpISubSatINTEL", 2, "Operand 1", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"The type of Operand 1 and Operand 2 must be the same as Result Type.\""
    ),
    Rule(
      "OpISubSatINTEL.Operand2",
      Rule.Target.Operand("OpISubSatINTEL", 3, "Operand 2", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"The type of Operand 1 and Operand 2 must be the same as Result Type.\""
    ),
    Rule(
      "OpUAddSatINTEL.IdResultType",
      Rule.Target.Operand("OpUAddSatINTEL", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, 0L),
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"Result Type must be a scalar or vector of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpUAddSatINTEL.Operand1",
      Rule.Target.Operand("OpUAddSatINTEL", 2, "Operand 1", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"The type of Operand 1 and Operand 2 must be the same as Result Type.\""
    ),
    Rule(
      "OpUAddSatINTEL.Operand2",
      Rule.Target.Operand("OpUAddSatINTEL", 3, "Operand 2", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"The type of Operand 1 and Operand 2 must be the same as Result Type.\""
    ),
    Rule(
      "OpUAverageINTEL.IdResultType",
      Rule.Target.Operand("OpUAverageINTEL", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, 0L),
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"Result Type must be a scalar or vector of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpUAverageINTEL.Operand1",
      Rule.Target.Operand("OpUAverageINTEL", 2, "Operand 1", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"The type of Operand 1 and Operand 2 must be the same as Result Type.\""
    ),
    Rule(
      "OpUAverageINTEL.Operand2",
      Rule.Target.Operand("OpUAverageINTEL", 3, "Operand 2", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"The type of Operand 1 and Operand 2 must be the same as Result Type.\""
    ),
    Rule(
      "OpUAverageRoundedINTEL.IdResultType",
      Rule.Target.Operand("OpUAverageRoundedINTEL", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, 0L),
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"Result Type must be a scalar or vector of integer type, whose Signedness operand is 0.\""
    )
  )

  private def extensionUnique_3: Vec[Rule] = Vec(
    Rule(
      "OpUAverageRoundedINTEL.Operand1",
      Rule.Target.Operand("OpUAverageRoundedINTEL", 2, "Operand 1", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"The type of Operand 1 and Operand 2 must be the same as Result Type.\""
    ),
    Rule(
      "OpUAverageRoundedINTEL.Operand2",
      Rule.Target.Operand("OpUAverageRoundedINTEL", 3, "Operand 2", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"The type of Operand 1 and Operand 2 must be the same as Result Type.\""
    ),
    Rule(
      "OpUSubSatINTEL.IdResultType",
      Rule.Target.Operand("OpUSubSatINTEL", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, 0L),
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"Result Type must be a scalar or vector of integer type, whose Signedness operand is 0.\""
    ),
    Rule(
      "OpUSubSatINTEL.Operand1",
      Rule.Target.Operand("OpUSubSatINTEL", 2, "Operand 1", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"The type of Operand 1 and Operand 2 must be the same as Result Type.\""
    ),
    Rule(
      "OpUSubSatINTEL.Operand2",
      Rule.Target.Operand("OpUSubSatINTEL", 3, "Operand 2", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"The type of Operand 1 and Operand 2 must be the same as Result Type.\""
    ),
    Rule(
      "OpIMul32x16INTEL.IdResultType",
      Rule.Target.Operand("OpIMul32x16INTEL", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec(32L), -1L),
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"Result Type must be a scalar or vector of integer type, whose Width operand is 32.\""
    ),
    Rule(
      "OpIMul32x16INTEL.Operand1",
      Rule.Target.Operand("OpIMul32x16INTEL", 2, "Operand 1", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"The type of Operand 1 and Operand 2 must be the same type as Result Type.\""
    ),
    Rule(
      "OpIMul32x16INTEL.Operand2",
      Rule.Target.Operand("OpIMul32x16INTEL", 3, "Operand 2", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"The type of Operand 1 and Operand 2 must be the same type as Result Type.\""
    ),
    Rule(
      "OpUMul32x16INTEL.IdResultType",
      Rule.Target.Operand("OpUMul32x16INTEL", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec(32L), 0L),
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"Result Type must be a scalar or vector of integer type, whose Width operand is 32 and whose Signedness operand is 0.\""
    ),
    Rule(
      "OpUMul32x16INTEL.Operand1",
      Rule.Target.Operand("OpUMul32x16INTEL", 2, "Operand 1", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"The type of Operand 1 and Operand 2 must be the same type as Result Type.\""
    ),
    Rule(
      "OpUMul32x16INTEL.Operand2",
      Rule.Target.Operand("OpUMul32x16INTEL", 3, "Operand 2", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "SPV_INTEL_shader_integer_functions2 rev 2: \"The type of Operand 1 and Operand 2 must be the same type as Result Type.\""
    )
  )

  private def extSubgroupMMA: Vec[Rule] = Vec(
    Rule(
      "OpSubgroupMatrixMultiplyAccumulateINTEL.KDim",
      Rule.Target.Operand("OpSubgroupMatrixMultiplyAccumulateINTEL", 2, "K Dim", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L))),
      Environments.All,
      "SPV_INTEL_subgroup_matrix_multiply_accumulate rev 1: \"It must come from a constant instruction with scalar 32-bit integer type.\""
    ),
    Rule(
      "OpSubgroupMatrixMultiplyAccumulateINTEL.MatrixA",
      Rule.Target.Operand("OpSubgroupMatrixMultiplyAccumulateINTEL", 3, "Matrix A", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer, TypeClass.Floating), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_subgroup_matrix_multiply_accumulate rev 1: \"The type of Matrix A must be a scalar or vector of floating-point or integer type.\""
    ),
    Rule(
      "OpSubgroupMatrixMultiplyAccumulateINTEL.MatrixB",
      Rule.Target.Operand("OpSubgroupMatrixMultiplyAccumulateINTEL", 4, "Matrix B", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer, TypeClass.Floating), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_subgroup_matrix_multiply_accumulate rev 1: \"It must be a scalar or vector of floating-point or integer type.\""
    ),
    Rule(
      "OpSubgroupMatrixMultiplyAccumulateINTEL.MatrixC",
      Rule.Target.Operand("OpSubgroupMatrixMultiplyAccumulateINTEL", 5, "Matrix C", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer, TypeClass.Floating), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_subgroup_matrix_multiply_accumulate rev 1: \"It must be a scalar or vector of floating-point or integer type.\""
    ),
    Rule(
      "OpSubgroupMatrixMultiplyAccumulateINTEL.MatrixMultiplyAccumulateOperands",
      Rule.Target.Operand(
        "OpSubgroupMatrixMultiplyAccumulateINTEL",
        6,
        "MatrixMultiplyAccumulateOperands",
        OperandQuantifier.Optional
      ),
      Predicate.All(Vec(
        Predicate.MaskRequires(
          1L,
          TypeRef.Operand(3),
          Vec(TypeCheck.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty))
        ),
        Predicate.MaskRequires(
          2L,
          TypeRef.Operand(4),
          Vec(TypeCheck.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty))
        ),
        Predicate.MaskRequires(
          16L,
          TypeRef.Operand(3),
          Vec(TypeCheck.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty))
        ),
        Predicate.MaskRequires(
          32L,
          TypeRef.Operand(4),
          Vec(TypeCheck.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty))
        ),
        Predicate.MaskRequires(
          64L,
          TypeRef.Operand(3),
          Vec(TypeCheck.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty))
        ),
        Predicate.MaskRequires(
          128L,
          TypeRef.Operand(4),
          Vec(TypeCheck.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty))
        ),
        Predicate.MaskRequires(
          256L,
          TypeRef.Operand(3),
          Vec(TypeCheck.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(32L)))
        ),
        Predicate.MaskRequires(
          512L,
          TypeRef.Operand(4),
          Vec(TypeCheck.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(32L)))
        ),
        Predicate.MaskRequires(
          1024L,
          TypeRef.Operand(3),
          Vec(TypeCheck.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty))
        ),
        Predicate.MaskRequires(
          2048L,
          TypeRef.Operand(4),
          Vec(TypeCheck.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty))
        ),
        Predicate.MaskRequires(
          4096L,
          TypeRef.Operand(3),
          Vec(TypeCheck.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty))
        ),
        Predicate.MaskRequires(
          8192L,
          TypeRef.Operand(4),
          Vec(TypeCheck.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty))
        )
      )),
      Environments.All,
      "SPV_INTEL_subgroup_matrix_multiply_accumulate rev 1: \"Matrix Multiply Accumulate Operands is an optional literal that specifies additional information about the matrix operands, such as ways to reinterpret the bits passed as the matrix operands.\""
    )
  )

  private def extMemoryAccessAliasing: Vec[Rule] = Vec(
    Rule(
      "OpAliasScopeDeclINTEL.AliasDomain",
      Rule.Target.Operand("OpAliasScopeDeclINTEL", 1, "Alias Domain", OperandQuantifier.One),
      Predicate.Declares(Vec("OpAliasDomainDeclINTEL")),
      Environments.All,
      "SPV_INTEL_memory_access_aliasing rev 3: \"it must be the result id of OpAliasDomainDeclINTEL instruction.\""
    ),
    Rule(
      "OpAliasScopeListDeclINTEL.AliasScope",
      Rule.Target.Operand(
        "OpAliasScopeListDeclINTEL",
        1,
        "AliasScope 1, AliasScope 2, ...",
        OperandQuantifier.Repeated
      ),
      Predicate.Declares(Vec("OpAliasScopeDeclINTEL")),
      Environments.All,
      "SPV_INTEL_memory_access_aliasing rev 3: \"it must be the result id of OpAliasScopeDeclINTEL\""
    )
  )

  private def extLongComposites: Vec[Rule] = Vec(
    Rule(
      "OpTypeStructContinuedINTEL.MemberTypes",
      Rule.Target.Operand(
        "OpTypeStructContinuedINTEL",
        0,
        "Member 0 type, member 1 type, ...",
        OperandQuantifier.Repeated
      ),
      Predicate.IsType,
      Environments.All,
      "SPV_INTEL_long_composites rev 1: \"Member types follow the same rules as defined for Member types of OpTypeStruct.\""
    ),
    Rule(
      "OpConstantCompositeContinuedINTEL.Constituents",
      Rule.Target.Operand("OpConstantCompositeContinuedINTEL", 0, "Constituents", OperandQuantifier.Repeated),
      Predicate.IdClassOf(Vec(IdClass.Constant, IdClass.Undef)),
      Environments.All,
      "SPV_INTEL_long_composites rev 1: \"Constituents follow the same rules as defined for Constituents of OpConstantComposite instruction and specify members of a structure, or elements of an array, or components of a vector, or columns of a matrix.\""
    ),
    Rule(
      "OpSpecConstantCompositeContinuedINTEL.Constituents",
      Rule.Target.Operand("OpSpecConstantCompositeContinuedINTEL", 0, "Constituents", OperandQuantifier.Repeated),
      Predicate.IdClassOf(Vec(IdClass.SpecConstant, IdClass.Constant, IdClass.Undef)),
      Environments.All,
      "SPV_INTEL_long_composites rev 1: \"Constituents follow the same rules as defined for Constituents of OpSpecConstantComposite instruction and specify members of a structure, or elements of an array, or components of a vector, or columns of a matrix.\""
    ),
    Rule(
      "OpCompositeConstructContinuedINTEL.Constituents",
      Rule.Target.Operand("OpCompositeConstructContinuedINTEL", 0, "Constituents", OperandQuantifier.Repeated),
      Predicate.ContinuedConstituents,
      Environments.All,
      "SPV_INTEL_long_composites rev 1: \"Constituents follow the same rules as defined for Constituents of OpCompositeConstruct instruction and specify members of a structure, or elements of an array, or components of a vector, or columns of a matrix.\""
    )
  )

  private def extVariableLengthArray: Vec[Rule] = Vec(
    Rule(
      "OpVariableLengthArrayINTEL.Length",
      Rule.Target.Operand("OpVariableLengthArrayINTEL", 2, "Length", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_variable_length_array rev 3: \"It must have a scalar integer type.\""
    ),
    Rule(
      "OpUntypedVariableLengthArrayINTEL.Length",
      Rule.Target.Operand("OpUntypedVariableLengthArrayINTEL", 3, "Length", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_variable_length_array rev 3: \"It must have a scalar integer type.\""
    ),
    Rule(
      "OpUntypedVariableLengthArrayINTEL.ElementType",
      Rule.Target.Operand("OpUntypedVariableLengthArrayINTEL", 2, "Element Type", OperandQuantifier.One),
      Predicate.Concrete,
      Environments.All,
      "SPV_INTEL_variable_length_array rev 3: \"ElementType must be a Concrete Type.\""
    ),
    Rule(
      "OpRestoreMemoryINTEL.Ptr",
      Rule.Target.Operand("OpRestoreMemoryINTEL", 0, "Ptr", OperandQuantifier.One),
      Predicate.Pointer(Vec(7L), Vec.empty),
      Environments.All,
      "SPV_INTEL_variable_length_array rev 3: \"It must be a pointer type with Function storage class.\""
    )
  )

  private def ext2DBlockIO_0: Vec[Rule] = Vec(
    Rule(
      "OpSubgroup2DBlockLoadINTEL.ElementSize",
      Rule.Target.Operand("OpSubgroup2DBlockLoadINTEL", 0, "Element Size", OperandQuantifier.One),
      Predicate.ConstantValueIn(Vec(1L, 2L, 4L, 8L)),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"The Element Size must be 1, 2, 4, or 8 bytes.\""
    ),
    Rule(
      "OpSubgroup2DBlockLoadINTEL.BlockWidth",
      Rule.Target.Operand("OpSubgroup2DBlockLoadINTEL", 1, "Block Width", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L))),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"These operands must be constant instructions with scalar 32-bit integer type.\""
    ),
    Rule(
      "OpSubgroup2DBlockLoadINTEL.BlockHeight",
      Rule.Target.Operand("OpSubgroup2DBlockLoadINTEL", 2, "Block Height", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L))),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"These operands must be constant instructions with scalar 32-bit integer type.\""
    ),
    Rule(
      "OpSubgroup2DBlockLoadINTEL.BlockCount",
      Rule.Target.Operand("OpSubgroup2DBlockLoadINTEL", 3, "Block Count", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L))),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"These operands must be constant instructions with scalar 32-bit integer type.\""
    ),
    Rule(
      "OpSubgroup2DBlockLoadINTEL.MemoryWidth",
      Rule.Target.Operand("OpSubgroup2DBlockLoadINTEL", 5, "Memory Width", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"These operands must be integer type scalars.\""
    ),
    Rule(
      "OpSubgroup2DBlockLoadINTEL.MemoryHeight",
      Rule.Target.Operand("OpSubgroup2DBlockLoadINTEL", 6, "Memory Height", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"These operands must be integer type scalars.\""
    ),
    Rule(
      "OpSubgroup2DBlockLoadINTEL.MemoryPitch",
      Rule.Target.Operand("OpSubgroup2DBlockLoadINTEL", 7, "Memory Pitch", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"These operands must be integer type scalars.\""
    ),
    Rule(
      "OpSubgroup2DBlockLoadINTEL.Coordinate",
      Rule.Target.Operand("OpSubgroup2DBlockLoadINTEL", 8, "Coordinate", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(2L), Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"It must be a vector of two integer type components.\""
    ),
    Rule(
      "OpSubgroup2DBlockLoadINTEL.SrcBasePointer",
      Rule.Target.Operand("OpSubgroup2DBlockLoadINTEL", 4, "Src Base Pointer", OperandQuantifier.One),
      Predicate.Pointer(Vec(5L), Vec.empty),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"It must be a pointer to the CrossWorkgroup storage class.\""
    ),
    Rule(
      "OpSubgroup2DBlockLoadINTEL.DstPointer",
      Rule.Target.Operand("OpSubgroup2DBlockLoadINTEL", 9, "Dst Pointer", OperandQuantifier.One),
      Predicate.Pointer(Vec(7L), Vec.empty),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"It must be a pointer to the Function storage class.\""
    ),
    Rule(
      "OpSubgroup2DBlockLoadTransposeINTEL.ElementSize",
      Rule.Target.Operand("OpSubgroup2DBlockLoadTransposeINTEL", 0, "Element Size", OperandQuantifier.One),
      Predicate.ConstantValueIn(Vec(1L, 2L, 4L, 8L)),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"The Element Size must be 1, 2, 4, or 8 bytes.\""
    ),
    Rule(
      "OpSubgroup2DBlockLoadTransposeINTEL.BlockWidth",
      Rule.Target.Operand("OpSubgroup2DBlockLoadTransposeINTEL", 1, "Block Width", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L))),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"These operands must be constant instructions with scalar 32-bit integer type.\""
    ),
    Rule(
      "OpSubgroup2DBlockLoadTransposeINTEL.BlockHeight",
      Rule.Target.Operand("OpSubgroup2DBlockLoadTransposeINTEL", 2, "Block Height", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L))),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"These operands must be constant instructions with scalar 32-bit integer type.\""
    ),
    Rule(
      "OpSubgroup2DBlockLoadTransposeINTEL.BlockCount",
      Rule.Target.Operand("OpSubgroup2DBlockLoadTransposeINTEL", 3, "Block Count", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L))),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"These operands must be constant instructions with scalar 32-bit integer type.\""
    ),
    Rule(
      "OpSubgroup2DBlockLoadTransposeINTEL.MemoryWidth",
      Rule.Target.Operand("OpSubgroup2DBlockLoadTransposeINTEL", 5, "Memory Width", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"These operands must be integer type scalars.\""
    ),
    Rule(
      "OpSubgroup2DBlockLoadTransposeINTEL.MemoryHeight",
      Rule.Target.Operand("OpSubgroup2DBlockLoadTransposeINTEL", 6, "Memory Height", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"These operands must be integer type scalars.\""
    )
  )

  private def ext2DBlockIO_1: Vec[Rule] = Vec(
    Rule(
      "OpSubgroup2DBlockLoadTransposeINTEL.MemoryPitch",
      Rule.Target.Operand("OpSubgroup2DBlockLoadTransposeINTEL", 7, "Memory Pitch", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"These operands must be integer type scalars.\""
    ),
    Rule(
      "OpSubgroup2DBlockLoadTransposeINTEL.Coordinate",
      Rule.Target.Operand("OpSubgroup2DBlockLoadTransposeINTEL", 8, "Coordinate", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(2L), Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"It must be a vector of two integer type components.\""
    ),
    Rule(
      "OpSubgroup2DBlockLoadTransposeINTEL.SrcBasePointer",
      Rule.Target.Operand("OpSubgroup2DBlockLoadTransposeINTEL", 4, "Src Base Pointer", OperandQuantifier.One),
      Predicate.Pointer(Vec(5L), Vec.empty),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"It must be a pointer to the CrossWorkgroup storage class.\""
    ),
    Rule(
      "OpSubgroup2DBlockLoadTransposeINTEL.DstPointer",
      Rule.Target.Operand("OpSubgroup2DBlockLoadTransposeINTEL", 9, "Dst Pointer", OperandQuantifier.One),
      Predicate.Pointer(Vec(7L), Vec.empty),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"It must be a pointer to the Function storage class.\""
    ),
    Rule(
      "OpSubgroup2DBlockLoadTransformINTEL.ElementSize",
      Rule.Target.Operand("OpSubgroup2DBlockLoadTransformINTEL", 0, "Element Size", OperandQuantifier.One),
      Predicate.ConstantValueIn(Vec(1L, 2L, 4L, 8L)),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"The Element Size must be 1, 2, 4, or 8 bytes.\""
    ),
    Rule(
      "OpSubgroup2DBlockLoadTransformINTEL.BlockWidth",
      Rule.Target.Operand("OpSubgroup2DBlockLoadTransformINTEL", 1, "Block Width", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L))),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"These operands must be constant instructions with scalar 32-bit integer type.\""
    ),
    Rule(
      "OpSubgroup2DBlockLoadTransformINTEL.BlockHeight",
      Rule.Target.Operand("OpSubgroup2DBlockLoadTransformINTEL", 2, "Block Height", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L))),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"These operands must be constant instructions with scalar 32-bit integer type.\""
    ),
    Rule(
      "OpSubgroup2DBlockLoadTransformINTEL.BlockCount",
      Rule.Target.Operand("OpSubgroup2DBlockLoadTransformINTEL", 3, "Block Count", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L))),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"These operands must be constant instructions with scalar 32-bit integer type.\""
    ),
    Rule(
      "OpSubgroup2DBlockLoadTransformINTEL.MemoryWidth",
      Rule.Target.Operand("OpSubgroup2DBlockLoadTransformINTEL", 5, "Memory Width", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"These operands must be integer type scalars.\""
    ),
    Rule(
      "OpSubgroup2DBlockLoadTransformINTEL.MemoryHeight",
      Rule.Target.Operand("OpSubgroup2DBlockLoadTransformINTEL", 6, "Memory Height", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"These operands must be integer type scalars.\""
    ),
    Rule(
      "OpSubgroup2DBlockLoadTransformINTEL.MemoryPitch",
      Rule.Target.Operand("OpSubgroup2DBlockLoadTransformINTEL", 7, "Memory Pitch", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"These operands must be integer type scalars.\""
    ),
    Rule(
      "OpSubgroup2DBlockLoadTransformINTEL.Coordinate",
      Rule.Target.Operand("OpSubgroup2DBlockLoadTransformINTEL", 8, "Coordinate", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(2L), Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"It must be a vector of two integer type components.\""
    ),
    Rule(
      "OpSubgroup2DBlockLoadTransformINTEL.SrcBasePointer",
      Rule.Target.Operand("OpSubgroup2DBlockLoadTransformINTEL", 4, "Src Base Pointer", OperandQuantifier.One),
      Predicate.Pointer(Vec(5L), Vec.empty),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"It must be a pointer to the CrossWorkgroup storage class.\""
    ),
    Rule(
      "OpSubgroup2DBlockLoadTransformINTEL.DstPointer",
      Rule.Target.Operand("OpSubgroup2DBlockLoadTransformINTEL", 9, "Dst Pointer", OperandQuantifier.One),
      Predicate.Pointer(Vec(7L), Vec.empty),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"It must be a pointer to the Function storage class.\""
    ),
    Rule(
      "OpSubgroup2DBlockLoadTransformINTEL.DstPointer.Pointee",
      Rule.Target.Operand("OpSubgroup2DBlockLoadTransformINTEL", 9, "Dst Pointer", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.ValueOf(Vec(TypeClass.TypedPointer)),
        Predicate.TypeShape(TypeRef.OperandPointee(9), Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L)
      ),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"If it is an OpTypePointer pointer, it must point to a scalar 32-bit integer type.\""
    ),
    Rule(
      "OpSubgroup2DBlockPrefetchINTEL.SrcBasePointer",
      Rule.Target.Operand("OpSubgroup2DBlockPrefetchINTEL", 4, "Src Base Pointer", OperandQuantifier.One),
      Predicate.Pointer(Vec(5L), Vec.empty),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"It must be a pointer to the CrossWorkgroup storage class.\""
    )
  )

  private def ext2DBlockIO_2: Vec[Rule] = Vec(
    Rule(
      "OpSubgroup2DBlockPrefetchINTEL.ElementSize",
      Rule.Target.Operand("OpSubgroup2DBlockPrefetchINTEL", 0, "Element Size", OperandQuantifier.One),
      Predicate.ConstantValueIn(Vec(1L, 2L, 4L, 8L)),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"The Element Size must be 1, 2, 4, or 8 bytes.\""
    ),
    Rule(
      "OpSubgroup2DBlockPrefetchINTEL.BlockWidth",
      Rule.Target.Operand("OpSubgroup2DBlockPrefetchINTEL", 1, "Block Width", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L))),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"These operands must be constant instructions with scalar 32-bit integer type.\""
    ),
    Rule(
      "OpSubgroup2DBlockPrefetchINTEL.BlockHeight",
      Rule.Target.Operand("OpSubgroup2DBlockPrefetchINTEL", 2, "Block Height", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L))),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"These operands must be constant instructions with scalar 32-bit integer type.\""
    ),
    Rule(
      "OpSubgroup2DBlockPrefetchINTEL.BlockCount",
      Rule.Target.Operand("OpSubgroup2DBlockPrefetchINTEL", 3, "Block Count", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L))),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"These operands must be constant instructions with scalar 32-bit integer type.\""
    ),
    Rule(
      "OpSubgroup2DBlockPrefetchINTEL.MemoryWidth",
      Rule.Target.Operand("OpSubgroup2DBlockPrefetchINTEL", 5, "Memory Width", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"These operands must be integer type scalars.\""
    ),
    Rule(
      "OpSubgroup2DBlockPrefetchINTEL.MemoryHeight",
      Rule.Target.Operand("OpSubgroup2DBlockPrefetchINTEL", 6, "Memory Height", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"These operands must be integer type scalars.\""
    ),
    Rule(
      "OpSubgroup2DBlockPrefetchINTEL.MemoryPitch",
      Rule.Target.Operand("OpSubgroup2DBlockPrefetchINTEL", 7, "Memory Pitch", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"These operands must be integer type scalars.\""
    ),
    Rule(
      "OpSubgroup2DBlockPrefetchINTEL.Coordinate",
      Rule.Target.Operand("OpSubgroup2DBlockPrefetchINTEL", 8, "Coordinate", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(2L), Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"It must be a vector of two integer type components.\""
    ),
    Rule(
      "OpSubgroup2DBlockStoreINTEL.SrcPointer",
      Rule.Target.Operand("OpSubgroup2DBlockStoreINTEL", 4, "Src Pointer", OperandQuantifier.One),
      Predicate.Pointer(Vec(7L), Vec.empty),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"It must be a pointer to the Function storage class.\""
    ),
    Rule(
      "OpSubgroup2DBlockStoreINTEL.DstBasePointer",
      Rule.Target.Operand("OpSubgroup2DBlockStoreINTEL", 5, "Dst Base Pointer", OperandQuantifier.One),
      Predicate.Pointer(Vec(5L), Vec.empty),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"It must be a pointer to the CrossWorkgroup storage class.\""
    ),
    Rule(
      "OpSubgroup2DBlockStoreINTEL.ElementSize",
      Rule.Target.Operand("OpSubgroup2DBlockStoreINTEL", 0, "Element Size", OperandQuantifier.One),
      Predicate.ConstantValueIn(Vec(1L, 2L, 4L, 8L)),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"The Element Size must be 1, 2, 4, or 8 bytes.\""
    ),
    Rule(
      "OpSubgroup2DBlockStoreINTEL.BlockWidth",
      Rule.Target.Operand("OpSubgroup2DBlockStoreINTEL", 1, "Block Width", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L))),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"These operands must be constant instructions with scalar 32-bit integer type.\""
    ),
    Rule(
      "OpSubgroup2DBlockStoreINTEL.BlockHeight",
      Rule.Target.Operand("OpSubgroup2DBlockStoreINTEL", 2, "Block Height", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L))),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"These operands must be constant instructions with scalar 32-bit integer type.\""
    ),
    Rule(
      "OpSubgroup2DBlockStoreINTEL.BlockCount",
      Rule.Target.Operand("OpSubgroup2DBlockStoreINTEL", 3, "Block Count", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L))),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"These operands must be constant instructions with scalar 32-bit integer type.\""
    ),
    Rule(
      "OpSubgroup2DBlockStoreINTEL.MemoryWidth",
      Rule.Target.Operand("OpSubgroup2DBlockStoreINTEL", 6, "Memory Width", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"These operands must be integer type scalars.\""
    ),
    Rule(
      "OpSubgroup2DBlockStoreINTEL.MemoryHeight",
      Rule.Target.Operand("OpSubgroup2DBlockStoreINTEL", 7, "Memory Height", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"These operands must be integer type scalars.\""
    )
  )

  private def ext2DBlockIO_3: Vec[Rule] = Vec(
    Rule(
      "OpSubgroup2DBlockStoreINTEL.MemoryPitch",
      Rule.Target.Operand("OpSubgroup2DBlockStoreINTEL", 8, "Memory Pitch", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"These operands must be integer type scalars.\""
    ),
    Rule(
      "OpSubgroup2DBlockStoreINTEL.Coordinate",
      Rule.Target.Operand("OpSubgroup2DBlockStoreINTEL", 9, "Coordinate", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(2L), Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_2d_block_io rev 2: \"It must be a vector of two integer type components.\""
    )
  )

  private def extPredicatedIO: Vec[Rule] = Vec(
    Rule(
      "OpPredicatedLoadINTEL.Pointer",
      Rule.Target.Operand("OpPredicatedLoadINTEL", 2, "Pointer", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Pointer)),
      Environments.All,
      "SPV_INTEL_predicated_io rev 1: \"Its type must be a pointer.\""
    ),
    Rule(
      "OpPredicatedLoadINTEL.Predicate",
      Rule.Target.Operand("OpPredicatedLoadINTEL", 3, "Predicate", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Bool), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_predicated_io rev 1: \"must be a Scalar Boolean type.\""
    ),
    Rule(
      "OpPredicatedLoadINTEL.DefaultValue",
      Rule.Target.Operand("OpPredicatedLoadINTEL", 4, "Default Value", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(4), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPV_INTEL_predicated_io rev 1: \"The type of Default Value must be the same as Result Type.\""
    ),
    Rule(
      "OpPredicatedLoadINTEL.MemoryAccess",
      Rule.Target.Operand("OpPredicatedLoadINTEL", 5, "MemoryAccess", OperandQuantifier.Optional),
      Predicate.MaskExcludes(MemoryAccess.Volatile),
      Environments.All,
      "SPV_INTEL_predicated_io rev 1: \"Volatile is not allowed.\""
    ),
    Rule(
      "OpPredicatedStoreINTEL.Pointer",
      Rule.Target.Operand("OpPredicatedStoreINTEL", 0, "Pointer", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Pointer)),
      Environments.All,
      "SPV_INTEL_predicated_io rev 1: \"Its type must be a pointer.\""
    ),
    Rule(
      "OpPredicatedStoreINTEL.Object",
      Rule.Target.Operand("OpPredicatedStoreINTEL", 1, "Object", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer, TypeClass.Floating), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_predicated_io rev 1: \"It's type must be a scalar or vector of numerical-type.\""
    ),
    Rule(
      "OpPredicatedStoreINTEL.Predicate",
      Rule.Target.Operand("OpPredicatedStoreINTEL", 2, "Predicate", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Bool), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "SPV_INTEL_predicated_io rev 1: \"must be a Scalar Boolean type.\""
    ),
    Rule(
      "OpPredicatedStoreINTEL.MemoryAccess",
      Rule.Target.Operand("OpPredicatedStoreINTEL", 3, "MemoryAccess", OperandQuantifier.Optional),
      Predicate.MaskExcludes(MemoryAccess.Volatile),
      Environments.All,
      "SPV_INTEL_predicated_io rev 1: \"Volatile is not allowed.\""
    )
  )

  private def extBindlessImages: Vec[Rule] = Vec(
    Rule(
      "OpConvertHandleToImageINTEL.Operand.Pointer",
      Rule.Target.Operand("OpConvertHandleToImageINTEL", 2, "Operand", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Pointer)),
      Environments.All,
      "SPV_INTEL_bindless_images rev 7: \"Converts an unsigned integer pointed by Operand to image type.\""
    ),
    Rule(
      "OpConvertHandleToImageINTEL.Operand.Pointee",
      Rule.Target.Operand("OpConvertHandleToImageINTEL", 2, "Operand", OperandQuantifier.One),
      Predicate.TypeShape(TypeRef.OperandPointee(2), Vec(TypeClass.Integer), Vec(1L), Vec(32L, 64L), 0L),
      Environments.All,
      "SPV_INTEL_bindless_images rev 7: \"Unsigned integer is either a 32 or 64 bit unsigned integer.\""
    ),
    Rule(
      "OpConvertHandleToSamplerINTEL.Operand.Pointer",
      Rule.Target.Operand("OpConvertHandleToSamplerINTEL", 2, "Operand", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Pointer)),
      Environments.All,
      "SPV_INTEL_bindless_images rev 7: \"Converts an unsigned integer pointed by Operand to image type.\""
    ),
    Rule(
      "OpConvertHandleToSamplerINTEL.Operand.Pointee",
      Rule.Target.Operand("OpConvertHandleToSamplerINTEL", 2, "Operand", OperandQuantifier.One),
      Predicate.TypeShape(TypeRef.OperandPointee(2), Vec(TypeClass.Integer), Vec(1L), Vec(32L, 64L), 0L),
      Environments.All,
      "SPV_INTEL_bindless_images rev 7: \"Unsigned integer is either a 32 or 64 bit unsigned integer.\""
    ),
    Rule(
      "OpConvertHandleToSampledImageINTEL.Operand.Pointer",
      Rule.Target.Operand("OpConvertHandleToSampledImageINTEL", 2, "Operand", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Pointer)),
      Environments.All,
      "SPV_INTEL_bindless_images rev 7: \"Converts an unsigned integer pointed by Operand to image type.\""
    ),
    Rule(
      "OpConvertHandleToSampledImageINTEL.Operand.Pointee",
      Rule.Target.Operand("OpConvertHandleToSampledImageINTEL", 2, "Operand", OperandQuantifier.One),
      Predicate.TypeShape(TypeRef.OperandPointee(2), Vec(TypeClass.Integer), Vec(1L), Vec(32L, 64L), 0L),
      Environments.All,
      "SPV_INTEL_bindless_images rev 7: \"Unsigned integer is either a 32 or 64 bit unsigned integer.\""
    )
  )

  private def extFunctionPointers: Vec[Rule] = Vec(
    Rule(
      "OpConstantFunctionPointerINTEL.Function",
      Rule.Target.Operand("OpConstantFunctionPointerINTEL", 2, "Function", OperandQuantifier.One),
      Predicate.Declares(Vec("OpFunction")),
      Environments.All,
      "SPV_INTEL_function_pointers rev 12: \"the OpFunction to call\""
    ),
    Rule(
      "OpFunctionPointerCallINTEL.Operand1",
      Rule.Target.Operand("OpFunctionPointerCallINTEL", 2, "Operand 1", OperandQuantifier.Repeated),
      Predicate.ArgumentMatchesFunction(function = 2, argumentsFrom = 3, parametersFrom = 0),
      Environments.All,
      "SPV_INTEL_function_pointers rev 12: \"Argument N is the object to copy to parameter N.\""
    )
  )

  private def extFunctionVariants: Vec[Rule] = Vec(
    Rule(
      "OpConditionalExtensionINTEL.Condition",
      Rule.Target.Operand("OpConditionalExtensionINTEL", 0, "Condition", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.IdClassOf(Vec(IdClass.SpecConstant)),
        Predicate.Shape(Vec(TypeClass.Bool), Vec(1L), Vec.empty, -1L)
      )),
      Environments.All,
      "SPV_INTEL_function_variants: \"must be the result of a specialization constant of scalar Boolean type.\""
    ),
    Rule(
      "OpConditionalEntryPointINTEL.Condition",
      Rule.Target.Operand("OpConditionalEntryPointINTEL", 0, "Condition", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.IdClassOf(Vec(IdClass.SpecConstant)),
        Predicate.Shape(Vec(TypeClass.Bool), Vec(1L), Vec.empty, -1L)
      )),
      Environments.All,
      "SPV_INTEL_function_variants: \"must be the result of a specialization constant of scalar Boolean type.\""
    ),
    Rule(
      "OpConditionalCapabilityINTEL.Condition",
      Rule.Target.Operand("OpConditionalCapabilityINTEL", 0, "Condition", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.IdClassOf(Vec(IdClass.SpecConstant)),
        Predicate.Shape(Vec(TypeClass.Bool), Vec(1L), Vec.empty, -1L)
      )),
      Environments.All,
      "SPV_INTEL_function_variants: \"must be the result of a specialization constant of scalar Boolean type.\""
    ),
    Rule(
      "OpConditionalEntryPointINTEL.EntryPoint",
      Rule.Target.Operand("OpConditionalEntryPointINTEL", 2, "Entry Point", OperandQuantifier.One),
      Predicate.Declares(Vec("OpFunction")),
      Environments.All,
      "SPV_INTEL_function_variants: \"The rest of the operands matches OpEntryPoint.\""
    ),
    Rule(
      "OpConditionalEntryPointINTEL.Interface",
      Rule.Target.Operand("OpConditionalEntryPointINTEL", 4, "Interface", OperandQuantifier.Repeated),
      Predicate.All(Vec(
        Predicate.Declares(Vec("OpVariable", "OpUntypedVariableKHR")),
        Predicate.Not(Predicate.PointerStorageClass(Vec(StorageClass.Function)))
      )),
      Environments.All,
      "SPV_INTEL_function_variants: \"The rest of the operands matches OpEntryPoint.\""
    ),
    Rule(
      "OpConditionalCopyObjectINTEL.Condition0,Operand0,+Condition1,Operand1,+...",
      Rule.Target.Operand(
        "OpConditionalCopyObjectINTEL",
        2,
        "Condition 0, Operand 0, +\nCondition 1, Operand 1, +\n...",
        OperandQuantifier.Repeated
      ),
      Predicate.PairTypeMatchesResult(2),
      Environments.All,
      "SPV_INTEL_function_variants: \"The types of all Operand X operands must match the Result Type.\""
    )
  )

  private def extRawAccessChains: Vec[Rule] = Vec(
    Rule(
      "OpRawAccessChainNV.Base",
      Rule.Target.Operand("OpRawAccessChainNV", 2, "Base", OperandQuantifier.One),
      Predicate.Pointer(Vec(12L, 5349L, 2L), Vec.empty),
      Environments.All,
      "SPV_NV_raw_access_chains rev 7, section Instructions, OpRawAccessChainNV: \"The storage class must be StorageBuffer, PhysicalStorageBuffer, or Uniform.\""
    ),
    Rule(
      "OpRawAccessChainNV.Bytestride",
      Rule.Target.Operand("OpRawAccessChainNV", 3, "Byte stride", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec.empty, -1L))),
      Environments.All,
      "SPV_NV_raw_access_chains rev 7, section Instructions, OpRawAccessChainNV: \"Stride must be a scalar OpConstant of integer type.\""
    ),
    Rule(
      "OpRawAccessChainNV.Elementindex",
      Rule.Target.Operand("OpRawAccessChainNV", 4, "Element index", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_NV_raw_access_chains rev 7, section Instructions, OpRawAccessChainNV: \"Index and Offset must be a scalar integer type with a 32-bit width.\""
    ),
    Rule(
      "OpRawAccessChainNV.Byteoffset",
      Rule.Target.Operand("OpRawAccessChainNV", 5, "Byte offset", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_NV_raw_access_chains rev 7, section Instructions, OpRawAccessChainNV: \"Index and Offset must be a scalar integer type with a 32-bit width.\""
    ),
    Rule(
      "OpRawAccessChainNV.RawAccessChainOperands",
      Rule.Target.Operand("OpRawAccessChainNV", 6, "RawAccessChainOperands", OperandQuantifier.Optional),
      Predicate.MaskImpliesNot(2L, 1L),
      Environments.All,
      "SPV_NV_raw_access_chains rev 7: \"Must not be used with RobustnessPerComponentNV.\""
    )
  )

  private def extQcomCooperativeMatrix: Vec[Rule] = Vec(
    Rule(
      "OpExtractSubArrayQCOM.index",
      Rule.Target.Operand("OpExtractSubArrayQCOM", 3, "index", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), 1L),
      Environments.All,
      "SPV_QCOM_cooperative_matrix_conversion rev 1: \"Start Index is a signed 32-bit OpTypeInt value.\""
    ),
    Rule(
      "OpExtractSubArrayQCOM.SourceArray",
      Rule.Target.Operand("OpExtractSubArrayQCOM", 2, "Source Array", OperandQuantifier.One),
      Predicate.ArrayOf(Vec(TypeClass.Integer, TypeClass.FloatingWithoutEncoding), Vec(16L, 32L)),
      Environments.All,
      "SPV_QCOM_cooperative_matrix_conversion rev 1: \"Source Array must be a one-dimensional array whose element type is either a 32-bit OpTypeInt (unsigned/signed) or an OpTypeFloat with the default IEEE 754 encoding (32-bit or 16-bit).\""
    ),
    Rule(
      "OpBitCastArrayQCOM.SourceArray",
      Rule.Target.Operand("OpBitCastArrayQCOM", 2, "Source Array", OperandQuantifier.One),
      Predicate.ArrayOf(Vec(TypeClass.Integer, TypeClass.FloatingWithoutEncoding), Vec(16L, 32L)),
      Environments.All,
      "SPV_QCOM_cooperative_matrix_conversion rev 1: \"Source Array must be a one-dimensional array whose element type is either a 32-bit OpTypeInt (unsigned/signed) or an OpTypeFloat with the default IEEE 754 encoding (32-bit or 16-bit).\""
    ),
    Rule(
      "OpCompositeConstructCoopMatQCOM.SourceArray",
      Rule.Target.Operand("OpCompositeConstructCoopMatQCOM", 2, "Source Array", OperandQuantifier.One),
      Predicate.CooperativeMatrixArrayLength(TypeRef.Result, false),
      Environments.All,
      "SPV_QCOM_cooperative_matrix_conversion rev 1: \"The Source Array's Length must be 8 if its Element Type is unsigned 32-bit OpTypeInt and must match the Result Type's Columns otherwise.\""
    ),
    Rule(
      "OpCompositeExtractCoopMatQCOM.SourceCooperativeMatrix",
      Rule.Target.Operand("OpCompositeExtractCoopMatQCOM", 2, "Source Cooperative Matrix", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Opaque("OpTypeCooperativeMatrixKHR"))),
      Environments.All,
      "SPV_QCOM_cooperative_matrix_conversion rev 1: \"Source CoopMat is a cooperative matrix from which arrays for invocations in a subgroup are extracted.\""
    ),
    Rule(
      "OpCompositeExtractCoopMatQCOM.IdResultType",
      Rule.Target.Operand("OpCompositeExtractCoopMatQCOM", 0, "IdResultType", OperandQuantifier.One),
      Predicate.CooperativeMatrixArrayLength(TypeRef.Operand(2), true),
      Environments.All,
      "SPV_QCOM_cooperative_matrix_conversion rev 1: \"Either Result Type's Element Type must be the same as _Source CoopMat_s Component Type and its Length must be _Source CoopMat_s Columns, or the Element Type must be unsigned 32-bit OpTypeInt and the Length must be 8.\""
    )
  )

  private def extTensorAddressing_0: Vec[Rule] = Vec(
    Rule(
      "OpTypeTensorLayoutNV.Dim",
      Rule.Target.Operand("OpTypeTensorLayoutNV", 1, "Dim", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L))),
        Predicate.ConstantValueIn(Vec(1L, 2L, 3L, 4L, 5L))
      )),
      Environments.All,
      "SPV_NV_tensor_addressing rev 1: \"Dim is the number of dimensions in the tensor layout, and must be a constant instruction with scalar 32-bit integer type. The value must be greater than zero and less than or equal to 5.\""
    ),
    Rule(
      "OpTypeTensorLayoutNV.ClampMode",
      Rule.Target.Operand("OpTypeTensorLayoutNV", 2, "ClampMode", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L))),
      Environments.All,
      "SPV_NV_tensor_addressing rev 1: \"ClampMode is a Tensor Clamp Mode which controls how out of bounds coordinates are treated, and must be a constant instruction with scalar 32-bit integer type.\""
    ),
    Rule(
      "OpTypeTensorViewNV.Dim",
      Rule.Target.Operand("OpTypeTensorViewNV", 1, "Dim", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L))),
        Predicate.ConstantValueIn(Vec(1L, 2L, 3L, 4L, 5L))
      )),
      Environments.All,
      "SPV_NV_tensor_addressing rev 1: \"Dim is the number of dimensions in the tensor view, and must be a constant instruction with scalar 32-bit integer type. The value must be greater than zero and less than or equal to 5.\""
    ),
    Rule(
      "OpTypeTensorViewNV.HasDimensions",
      Rule.Target.Operand("OpTypeTensorViewNV", 2, "HasDimensions", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Declares(Vec(
          "OpConstantTrue",
          "OpConstantFalse",
          "OpConstant",
          "OpSpecConstantTrue",
          "OpSpecConstantFalse"
        )),
        Predicate.Shape(Vec(TypeClass.Bool), Vec(1L), Vec.empty, -1L)
      )),
      Environments.All,
      "SPV_NV_tensor_addressing rev 1: \"It must be a constant instruction with scalar boolean type.\""
    ),
    Rule(
      "OpTypeTensorViewNV.p",
      Rule.Target.Operand("OpTypeTensorViewNV", 3, "p", OperandQuantifier.Repeated),
      Predicate.All(Vec(Predicate.IsConstant, Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L))),
      Environments.All,
      "SPV_NV_tensor_addressing rev 1: \"They each must be a constant instruction with scalar 32-bit integer type\""
    ),
    Rule(
      "OpTensorLayoutSetBlockSizeNV.TensorLayout",
      Rule.Target.Operand("OpTensorLayoutSetBlockSizeNV", 2, "TensorLayout", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPV_NV_tensor_addressing rev 1: \"The type of TensorLayout must be Result Type.\""
    ),
    Rule(
      "OpTensorLayoutSetBlockSizeNV.BlockSize",
      Rule.Target.Operand("OpTensorLayoutSetBlockSizeNV", 3, "BlockSize", OperandQuantifier.Repeated),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_NV_tensor_addressing rev 1: \"The BlockSize operands must each be a scalar 32-bit integer type.\""
    ),
    Rule(
      "OpTensorLayoutSetDimensionNV.TensorLayout",
      Rule.Target.Operand("OpTensorLayoutSetDimensionNV", 2, "TensorLayout", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPV_NV_tensor_addressing rev 1: \"The type of TensorLayout must be Result Type.\""
    ),
    Rule(
      "OpTensorLayoutSetDimensionNV.Dim",
      Rule.Target.Operand("OpTensorLayoutSetDimensionNV", 3, "Dim", OperandQuantifier.Repeated),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_NV_tensor_addressing rev 1: \"The Dim operands must each be a scalar 32-bit integer type.\""
    ),
    Rule(
      "OpTensorLayoutSetStrideNV.TensorLayout",
      Rule.Target.Operand("OpTensorLayoutSetStrideNV", 2, "TensorLayout", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPV_NV_tensor_addressing rev 1: \"The type of TensorLayout must be Result Type.\""
    ),
    Rule(
      "OpTensorLayoutSetStrideNV.Stride",
      Rule.Target.Operand("OpTensorLayoutSetStrideNV", 3, "Stride", OperandQuantifier.Repeated),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_NV_tensor_addressing rev 1: \"The Stride operands must each be a scalar 32-bit integer type.\""
    ),
    Rule(
      "OpTensorLayoutSliceNV.TensorLayout",
      Rule.Target.Operand("OpTensorLayoutSliceNV", 2, "TensorLayout", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPV_NV_tensor_addressing rev 1: \"The type of TensorLayout must be Result Type.\""
    ),
    Rule(
      "OpTensorLayoutSliceNV.Operands",
      Rule.Target.Operand("OpTensorLayoutSliceNV", 3, "Operands", OperandQuantifier.Repeated),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_NV_tensor_addressing rev 1: \"The Offset and Span operands must each be a scalar 32-bit integer type.\""
    ),
    Rule(
      "OpTensorLayoutSetClampValueNV.TensorLayout",
      Rule.Target.Operand("OpTensorLayoutSetClampValueNV", 2, "TensorLayout", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPV_NV_tensor_addressing rev 1: \"The type of TensorLayout must be Result Type.\""
    ),
    Rule(
      "OpTensorLayoutSetClampValueNV.Value",
      Rule.Target.Operand("OpTensorLayoutSetClampValueNV", 3, "Value", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_NV_tensor_addressing rev 1: \"Value must be a scalar 32-bit integer type.\""
    ),
    Rule(
      "OpTensorViewSetDimensionNV.TensorView",
      Rule.Target.Operand("OpTensorViewSetDimensionNV", 2, "TensorView", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPV_NV_tensor_addressing rev 1: \"The type of TensorView must be Result Type.\""
    )
  )

  private def extTensorAddressing_1: Vec[Rule] = Vec(
    Rule(
      "OpTensorViewSetDimensionNV.Dim",
      Rule.Target.Operand("OpTensorViewSetDimensionNV", 3, "Dim", OperandQuantifier.Repeated),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_NV_tensor_addressing rev 1: \"The Dim operands must each be a scalar 32-bit integer type.\""
    ),
    Rule(
      "OpTensorViewSetStrideNV.TensorView",
      Rule.Target.Operand("OpTensorViewSetStrideNV", 2, "TensorView", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPV_NV_tensor_addressing rev 1: \"The type of TensorView must be Result Type.\""
    ),
    Rule(
      "OpTensorViewSetStrideNV.Stride",
      Rule.Target.Operand("OpTensorViewSetStrideNV", 3, "Stride", OperandQuantifier.Repeated),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_NV_tensor_addressing rev 1: \"The Stride operands must each be a scalar 32-bit integer type.\""
    ),
    Rule(
      "OpTensorViewSetClipNV.TensorView",
      Rule.Target.Operand("OpTensorViewSetClipNV", 2, "TensorView", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(2), TypeRef.Result, TypeAspect.Type, true),
      Environments.All,
      "SPV_NV_tensor_addressing rev 1: \"The type of TensorView must be Result Type.\""
    ),
    Rule(
      "OpTensorViewSetClipNV.ClipRowOffset",
      Rule.Target.Operand("OpTensorViewSetClipNV", 3, "ClipRowOffset", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_NV_tensor_addressing rev 1: \"The Clip operands must each be a scalar 32-bit integer type.\""
    ),
    Rule(
      "OpTensorViewSetClipNV.ClipRowSpan",
      Rule.Target.Operand("OpTensorViewSetClipNV", 4, "ClipRowSpan", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_NV_tensor_addressing rev 1: \"The Clip operands must each be a scalar 32-bit integer type.\""
    ),
    Rule(
      "OpTensorViewSetClipNV.ClipColOffset",
      Rule.Target.Operand("OpTensorViewSetClipNV", 5, "ClipColOffset", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_NV_tensor_addressing rev 1: \"The Clip operands must each be a scalar 32-bit integer type.\""
    ),
    Rule(
      "OpTensorViewSetClipNV.ClipColSpan",
      Rule.Target.Operand("OpTensorViewSetClipNV", 6, "ClipColSpan", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "SPV_NV_tensor_addressing rev 1: \"The Clip operands must each be a scalar 32-bit integer type.\""
    )
  )

  private def l2Composite: Vec[Rule] = Vec(
    Rule(
      "OpCompositeConstruct.IdResultType.Type",
      Rule.Target.Operand("OpCompositeConstruct", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Composite)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.12, OpCompositeConstruct: \"Result Type must be a composite type\""
    ),
    Rule(
      "OpCompositeExtract.IdResultType.Walk",
      Rule.Target.Operand("OpCompositeExtract", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Walk(TypeWalk.Member(2, false, 3, true)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.12, OpCompositeExtract: \"Result Type must be the type of object selected by the last provided index\""
    ),
    Rule(
      "OpCompositeExtract.Indexes.Bounds",
      Rule.Target.Operand("OpCompositeExtract", 3, "Indexes", OperandQuantifier.Repeated),
      Predicate.Walk(TypeWalk.Index(2, false, 3, true)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.12, OpCompositeExtract: \"All indexes must be in bounds\""
    ),
    Rule(
      "OpCompositeInsert.IdResultType.Same",
      Rule.Target.Operand("OpCompositeInsert", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.SameAs(3)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.12, OpCompositeInsert: \"Result Type must be the same type as Composite\""
    ),
    Rule(
      "OpCompositeInsert.Object.Selected",
      Rule.Target.Operand("OpCompositeInsert", 2, "Object", OperandQuantifier.One),
      Predicate.Walk(TypeWalk.Member(3, false, 4, true)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.12, OpCompositeInsert: \"The type of the part selected to modify must match the type of Object\""
    ),
    Rule(
      "OpCompositeInsert.Indexes.Bounds",
      Rule.Target.Operand("OpCompositeInsert", 4, "Indexes", OperandQuantifier.Repeated),
      Predicate.Walk(TypeWalk.Index(3, false, 4, true)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.12, OpCompositeInsert: \"All indexes must be in bounds\""
    ),
    Rule(
      "OpVectorShuffle.IdResultType.Type",
      Rule.Target.Operand("OpVectorShuffle", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Vector)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.12, OpVectorShuffle: \"Result Type must be an OpTypeVector\""
    ),
    Rule(
      "OpVectorShuffle.Vector1.Component",
      Rule.Target.Operand("OpVectorShuffle", 2, "Vector 1", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.ComponentOf(0)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.12, OpVectorShuffle: \"Vector 1 and Vector 2 must both have vector types, with the same Component Type as Result Type\""
    ),
    Rule(
      "OpVectorShuffle.Vector2.Component",
      Rule.Target.Operand("OpVectorShuffle", 3, "Vector 2", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.ComponentOf(0)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.12, OpVectorShuffle: \"Vector 1 and Vector 2 must both have vector types, with the same Component Type as Result Type\""
    ),
    Rule(
      "OpVectorShuffle.Components.Range",
      Rule.Target.Operand("OpVectorShuffle", 4, "Components", OperandQuantifier.Repeated),
      Predicate.ComponentRange(2, 3),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.12, OpVectorShuffle: \"All Component literals must either be FFFFFFFF or in [0, N - 1]\""
    ),
    Rule(
      "OpVectorShuffle.IdResultType.Count",
      Rule.Target.Operand("OpVectorShuffle", 0, "IdResultType", OperandQuantifier.One),
      Predicate.ComponentCount(0, 4),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.12, OpVectorShuffle: \"The number of components in Result Type must be the same as the number of Component operands\""
    )
  )

  private def l2Memory: Vec[Rule] = Vec(
    Rule(
      "OpLoad.IdResultType.Fixed",
      Rule.Target.Operand("OpLoad", 0, "IdResultType", OperandQuantifier.One),
      Predicate.FixedSize,
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpLoad: \"It must be a type with fixed size; i.e., it must not be, nor include, any OpTypeRuntimeArray types\""
    ),
    Rule(
      "OpLoad.Pointer.Pointee",
      Rule.Target.Operand("OpLoad", 2, "Pointer", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.PointeeOf(0)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpLoad: \"Its type must be an OpTypePointer whose Type operand is the same as Result Type\""
    ),
    Rule(
      "OpStore.Pointer.Pointee",
      Rule.Target.Operand("OpStore", 0, "Pointer", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.PointeeOf(1)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpStore: \"Its type must be an OpTypePointer whose Type operand is the same as the type of Object\""
    ),
    Rule(
      "OpCopyMemory.Target.Pointee",
      Rule.Target.Operand("OpCopyMemory", 0, "Target", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.PointsToSame(1)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpCopyMemory: \"Both operands must be non-void pointers and having the same <id> Type operand in their OpTypePointer type declaration\""
    ),
    Rule(
      "OpCopyMemory.Target.Typed",
      Rule.Target.Operand("OpCopyMemory", 0, "Target", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.OneTyped(1)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, section Modifications to the SPIR-V Specification, Version 1.6: \"Both operands must be pointers and at least one must be an OpTypePointer type\""
    ),
    Rule(
      "OpCopyMemory.Target.Fixed",
      Rule.Target.Operand("OpCopyMemory", 0, "Target", OperandQuantifier.One),
      Predicate.PointeeFixedSize,
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpCopyMemory: \"The copied type must have a fixed size; i.e., it must not be, nor include, any OpTypeRuntimeArray types\""
    ),
    Rule(
      "OpCopyMemorySized.Size.Type",
      Rule.Target.Operand("OpCopyMemorySized", 2, "Size", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Integer)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpCopyMemorySized: \"It must have a scalar integer type\""
    ),
    Rule(
      "OpCopyMemorySized.Size.Constant",
      Rule.Target.Operand("OpCopyMemorySized", 2, "Size", OperandQuantifier.One),
      Predicate.CopySize,
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpCopyMemorySized: \"the constant value must not be 0. It is invalid for both the constant\u2019s type to have Signedness of 1 and to have the sign bit set\""
    ),
    Rule(
      "OpVariable.StorageClass.Storage",
      Rule.Target.Operand("OpVariable", 2, "StorageClass", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.StorageClassIs(0)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpVariable: \"It must be the same as the Storage Class operand of the Result Type\""
    ),
    Rule(
      "OpVariable.StorageClass.Generic",
      Rule.Target.Operand("OpVariable", 2, "StorageClass", OperandQuantifier.One),
      Predicate.NotOneOf(Vec(StorageClass.Generic.toLong)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpVariable: \"It must not be Generic\""
    ),
    Rule(
      "OpVariable.Initializer.Type",
      Rule.Target.Operand("OpVariable", 3, "Initializer", OperandQuantifier.Optional),
      Predicate.Relation(TypeRelation.SameAsPointeeOf(0)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpVariable: \"Initializer must have the same type as the type pointed to by Result Type\""
    )
  )

  private def l2AccessChain_0: Vec[Rule] = Vec(
    Rule(
      "OpAccessChain.IdResultType.Type",
      Rule.Target.Operand("OpAccessChain", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.TypedPointer)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpAccessChain: \"Result Type must be an OpTypePointer\""
    ),
    Rule(
      "OpAccessChain.IdResultType.Storage",
      Rule.Target.Operand("OpAccessChain", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.StorageClassIs(2)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpAccessChain: \"Its Storage Class operand must be the same as the Storage Class of Base\""
    ),
    Rule(
      "OpAccessChain.IdResultType.Walk",
      Rule.Target.Operand("OpAccessChain", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Walk(TypeWalk.PointerMember(2, true, 3)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpAccessChain: \"Its Type operand must be the type reached by walking the Base\u2019s type hierarchy down to the last provided index in Indexes if Indexes is not empty\""
    ),
    Rule(
      "OpAccessChain.Indexes.Structure",
      Rule.Target.Operand("OpAccessChain", 3, "Indexes", OperandQuantifier.Repeated),
      Predicate.Walk(TypeWalk.StructureIndex(2, true, 3)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpAccessChain: \"if indexing into a structure, must be an OpConstant whose value is in bounds for selecting a member\""
    ),
    Rule(
      "OpAccessChain.Indexes.Bounds",
      Rule.Target.Operand("OpAccessChain", 3, "Indexes", OperandQuantifier.Repeated),
      Predicate.Walk(TypeWalk.Index(2, true, 3, false)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpAccessChain: \"Once any non-composite type is reached, there must be no remaining (unused) indexes\""
    ),
    Rule(
      "OpInBoundsAccessChain.IdResultType.Type",
      Rule.Target.Operand("OpInBoundsAccessChain", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.TypedPointer)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpAccessChain: \"Result Type must be an OpTypePointer\""
    ),
    Rule(
      "OpInBoundsAccessChain.IdResultType.Storage",
      Rule.Target.Operand("OpInBoundsAccessChain", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.StorageClassIs(2)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpAccessChain: \"Its Storage Class operand must be the same as the Storage Class of Base\""
    ),
    Rule(
      "OpInBoundsAccessChain.IdResultType.Walk",
      Rule.Target.Operand("OpInBoundsAccessChain", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Walk(TypeWalk.PointerMember(2, true, 3)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpAccessChain: \"Its Type operand must be the type reached by walking the Base\u2019s type hierarchy down to the last provided index in Indexes if Indexes is not empty\""
    ),
    Rule(
      "OpInBoundsAccessChain.Indexes.Structure",
      Rule.Target.Operand("OpInBoundsAccessChain", 3, "Indexes", OperandQuantifier.Repeated),
      Predicate.Walk(TypeWalk.StructureIndex(2, true, 3)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpAccessChain: \"if indexing into a structure, must be an OpConstant whose value is in bounds for selecting a member\""
    ),
    Rule(
      "OpInBoundsAccessChain.Indexes.Bounds",
      Rule.Target.Operand("OpInBoundsAccessChain", 3, "Indexes", OperandQuantifier.Repeated),
      Predicate.Walk(TypeWalk.Index(2, true, 3, false)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpAccessChain: \"Once any non-composite type is reached, there must be no remaining (unused) indexes\""
    ),
    Rule(
      "OpPtrAccessChain.IdResultType.Type",
      Rule.Target.Operand("OpPtrAccessChain", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.TypedPointer)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpAccessChain: \"Result Type must be an OpTypePointer\""
    ),
    Rule(
      "OpPtrAccessChain.IdResultType.Storage",
      Rule.Target.Operand("OpPtrAccessChain", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.StorageClassIs(2)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpAccessChain: \"Its Storage Class operand must be the same as the Storage Class of Base\""
    ),
    Rule(
      "OpPtrAccessChain.IdResultType.Walk",
      Rule.Target.Operand("OpPtrAccessChain", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Walk(TypeWalk.PointerMember(2, true, 4)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpAccessChain: \"Its Type operand must be the type reached by walking the Base\u2019s type hierarchy down to the last provided index in Indexes if Indexes is not empty\""
    ),
    Rule(
      "OpPtrAccessChain.Indexes.Structure",
      Rule.Target.Operand("OpPtrAccessChain", 4, "Indexes", OperandQuantifier.Repeated),
      Predicate.Walk(TypeWalk.StructureIndex(2, true, 4)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpAccessChain: \"if indexing into a structure, must be an OpConstant whose value is in bounds for selecting a member\""
    ),
    Rule(
      "OpPtrAccessChain.Indexes.Bounds",
      Rule.Target.Operand("OpPtrAccessChain", 4, "Indexes", OperandQuantifier.Repeated),
      Predicate.Walk(TypeWalk.Index(2, true, 4, false)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpAccessChain: \"Once any non-composite type is reached, there must be no remaining (unused) indexes\""
    ),
    Rule(
      "OpInBoundsPtrAccessChain.IdResultType.Type",
      Rule.Target.Operand("OpInBoundsPtrAccessChain", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.TypedPointer)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpAccessChain: \"Result Type must be an OpTypePointer\""
    )
  )

  private def l2AccessChain_1: Vec[Rule] = Vec(
    Rule(
      "OpInBoundsPtrAccessChain.IdResultType.Storage",
      Rule.Target.Operand("OpInBoundsPtrAccessChain", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.StorageClassIs(2)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpAccessChain: \"Its Storage Class operand must be the same as the Storage Class of Base\""
    ),
    Rule(
      "OpInBoundsPtrAccessChain.IdResultType.Walk",
      Rule.Target.Operand("OpInBoundsPtrAccessChain", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Walk(TypeWalk.PointerMember(2, true, 4)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpAccessChain: \"Its Type operand must be the type reached by walking the Base\u2019s type hierarchy down to the last provided index in Indexes if Indexes is not empty\""
    ),
    Rule(
      "OpInBoundsPtrAccessChain.Indexes.Structure",
      Rule.Target.Operand("OpInBoundsPtrAccessChain", 4, "Indexes", OperandQuantifier.Repeated),
      Predicate.Walk(TypeWalk.StructureIndex(2, true, 4)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpAccessChain: \"if indexing into a structure, must be an OpConstant whose value is in bounds for selecting a member\""
    ),
    Rule(
      "OpInBoundsPtrAccessChain.Indexes.Bounds",
      Rule.Target.Operand("OpInBoundsPtrAccessChain", 4, "Indexes", OperandQuantifier.Repeated),
      Predicate.Walk(TypeWalk.Index(2, true, 4, false)),
      Environments.All,
      "SPIR-V 1.6 rev 8, section 3.3.8, OpAccessChain: \"Once any non-composite type is reached, there must be no remaining (unused) indexes\""
    )
  )

  private def l2UntypedPointers_0: Vec[Rule] = Vec(
    Rule(
      "OpUntypedVariableKHR.IdResultType.Type",
      Rule.Target.Operand("OpUntypedVariableKHR", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.UntypedPointer)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, OpUntypedVariableKHR: \"Result Type must be an OpTypeUntypedPointerKHR\""
    ),
    Rule(
      "OpUntypedVariableKHR.StorageClass.Storage",
      Rule.Target.Operand("OpUntypedVariableKHR", 2, "StorageClass", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.StorageClassIs(0)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, OpUntypedVariableKHR: \"It must be the same storage class as the Storage Class operand of the Result Type\""
    ),
    Rule(
      "OpUntypedVariableKHR.StorageClass.Generic",
      Rule.Target.Operand("OpUntypedVariableKHR", 2, "StorageClass", OperandQuantifier.One),
      Predicate.NotOneOf(Vec(StorageClass.Generic.toLong)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, OpUntypedVariableKHR: \"It must not be Generic\""
    ),
    Rule(
      "OpUntypedAccessChainKHR.IdResultType.Type",
      Rule.Target.Operand("OpUntypedAccessChainKHR", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.UntypedPointer)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, OpUntypedAccessChainKHR: \"Result Type must be an OpTypeUntypedPointerKHR\""
    ),
    Rule(
      "OpUntypedAccessChainKHR.BaseType.Type",
      Rule.Target.Operand("OpUntypedAccessChainKHR", 2, "Base Type", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.NonPointer)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, OpUntypedAccessChainKHR: \"It must be a non-pointer type-declaration instruction\""
    ),
    Rule(
      "OpUntypedAccessChainKHR.Base.Type",
      Rule.Target.Operand("OpUntypedAccessChainKHR", 3, "Base", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Pointer)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, OpUntypedAccessChainKHR: \"the type of Base must be a pointer type\""
    ),
    Rule(
      "OpUntypedAccessChainKHR.IdResultType.Storage",
      Rule.Target.Operand("OpUntypedAccessChainKHR", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.StorageClassIs(3)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, OpUntypedAccessChainKHR: \"Its Storage Class operand must be the same Storage Class as Base\""
    ),
    Rule(
      "OpUntypedAccessChainKHR.Indexes.Structure",
      Rule.Target.Operand("OpUntypedAccessChainKHR", 4, "Indexes", OperandQuantifier.Repeated),
      Predicate.Walk(TypeWalk.StructureIndex(2, false, 4)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, OpUntypedAccessChainKHR: \"Has the same semantics as OpAccessChain\""
    ),
    Rule(
      "OpUntypedAccessChainKHR.Indexes.Walk",
      Rule.Target.Operand("OpUntypedAccessChainKHR", 4, "Indexes", OperandQuantifier.Repeated),
      Predicate.Walk(TypeWalk.Index(2, false, 4, false)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, OpUntypedAccessChainKHR: \"Indexes walk the type hierarchy of Base Type instead of Base\""
    ),
    Rule(
      "OpUntypedInBoundsAccessChainKHR.IdResultType.Type",
      Rule.Target.Operand("OpUntypedInBoundsAccessChainKHR", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.UntypedPointer)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, OpUntypedAccessChainKHR: \"Result Type must be an OpTypeUntypedPointerKHR\""
    ),
    Rule(
      "OpUntypedInBoundsAccessChainKHR.BaseType.Type",
      Rule.Target.Operand("OpUntypedInBoundsAccessChainKHR", 2, "Base Type", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.NonPointer)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, OpUntypedAccessChainKHR: \"It must be a non-pointer type-declaration instruction\""
    ),
    Rule(
      "OpUntypedInBoundsAccessChainKHR.Base.Type",
      Rule.Target.Operand("OpUntypedInBoundsAccessChainKHR", 3, "Base", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Pointer)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, OpUntypedAccessChainKHR: \"the type of Base must be a pointer type\""
    ),
    Rule(
      "OpUntypedInBoundsAccessChainKHR.IdResultType.Storage",
      Rule.Target.Operand("OpUntypedInBoundsAccessChainKHR", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.StorageClassIs(3)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, OpUntypedAccessChainKHR: \"Its Storage Class operand must be the same Storage Class as Base\""
    ),
    Rule(
      "OpUntypedInBoundsAccessChainKHR.Indexes.Structure",
      Rule.Target.Operand("OpUntypedInBoundsAccessChainKHR", 4, "Indexes", OperandQuantifier.Repeated),
      Predicate.Walk(TypeWalk.StructureIndex(2, false, 4)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, OpUntypedAccessChainKHR: \"Has the same semantics as OpAccessChain\""
    ),
    Rule(
      "OpUntypedInBoundsAccessChainKHR.Indexes.Walk",
      Rule.Target.Operand("OpUntypedInBoundsAccessChainKHR", 4, "Indexes", OperandQuantifier.Repeated),
      Predicate.Walk(TypeWalk.Index(2, false, 4, false)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, OpUntypedAccessChainKHR: \"Indexes walk the type hierarchy of Base Type instead of Base\""
    ),
    Rule(
      "OpUntypedPtrAccessChainKHR.IdResultType.Type",
      Rule.Target.Operand("OpUntypedPtrAccessChainKHR", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.UntypedPointer)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, OpUntypedPtrAccessChainKHR: \"Result Type must be an OpTypeUntypedPointerKHR\""
    )
  )

  private def l2UntypedPointers_1: Vec[Rule] = Vec(
    Rule(
      "OpUntypedPtrAccessChainKHR.BaseType.Type",
      Rule.Target.Operand("OpUntypedPtrAccessChainKHR", 2, "Base Type", OperandQuantifier.One),
      Predicate.IsType,
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, OpUntypedPtrAccessChainKHR: \"It must be a type-declaration instruction\""
    ),
    Rule(
      "OpUntypedPtrAccessChainKHR.Base.Type",
      Rule.Target.Operand("OpUntypedPtrAccessChainKHR", 3, "Base", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Pointer)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, OpUntypedPtrAccessChainKHR: \"the type of Base must be a pointer type\""
    ),
    Rule(
      "OpUntypedPtrAccessChainKHR.IdResultType.Storage",
      Rule.Target.Operand("OpUntypedPtrAccessChainKHR", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.StorageClassIs(3)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, OpUntypedPtrAccessChainKHR: \"Its Storage Class operand must be the same Storage Class as Base\""
    ),
    Rule(
      "OpUntypedPtrAccessChainKHR.Indexes.Structure",
      Rule.Target.Operand("OpUntypedPtrAccessChainKHR", 5, "Indexes", OperandQuantifier.Repeated),
      Predicate.Walk(TypeWalk.StructureIndex(2, false, 5)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, OpUntypedPtrAccessChainKHR: \"Has the same semantics as OpPtrAccessChain\""
    ),
    Rule(
      "OpUntypedPtrAccessChainKHR.Indexes.Walk",
      Rule.Target.Operand("OpUntypedPtrAccessChainKHR", 5, "Indexes", OperandQuantifier.Repeated),
      Predicate.Walk(TypeWalk.Index(2, false, 5, false)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, OpUntypedPtrAccessChainKHR: \"Indexes walk the type hierarchy of Base Type instead of Base\""
    ),
    Rule(
      "OpUntypedInBoundsPtrAccessChainKHR.IdResultType.Type",
      Rule.Target.Operand("OpUntypedInBoundsPtrAccessChainKHR", 0, "IdResultType", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.UntypedPointer)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, OpUntypedPtrAccessChainKHR: \"Result Type must be an OpTypeUntypedPointerKHR\""
    ),
    Rule(
      "OpUntypedInBoundsPtrAccessChainKHR.BaseType.Type",
      Rule.Target.Operand("OpUntypedInBoundsPtrAccessChainKHR", 2, "Base Type", OperandQuantifier.One),
      Predicate.IsType,
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, OpUntypedPtrAccessChainKHR: \"It must be a type-declaration instruction\""
    ),
    Rule(
      "OpUntypedInBoundsPtrAccessChainKHR.Base.Type",
      Rule.Target.Operand("OpUntypedInBoundsPtrAccessChainKHR", 3, "Base", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Pointer)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, OpUntypedPtrAccessChainKHR: \"the type of Base must be a pointer type\""
    ),
    Rule(
      "OpUntypedInBoundsPtrAccessChainKHR.IdResultType.Storage",
      Rule.Target.Operand("OpUntypedInBoundsPtrAccessChainKHR", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.StorageClassIs(3)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, OpUntypedPtrAccessChainKHR: \"Its Storage Class operand must be the same Storage Class as Base\""
    ),
    Rule(
      "OpUntypedInBoundsPtrAccessChainKHR.Indexes.Structure",
      Rule.Target.Operand("OpUntypedInBoundsPtrAccessChainKHR", 5, "Indexes", OperandQuantifier.Repeated),
      Predicate.Walk(TypeWalk.StructureIndex(2, false, 5)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, OpUntypedPtrAccessChainKHR: \"Has the same semantics as OpPtrAccessChain\""
    ),
    Rule(
      "OpUntypedInBoundsPtrAccessChainKHR.Indexes.Walk",
      Rule.Target.Operand("OpUntypedInBoundsPtrAccessChainKHR", 5, "Indexes", OperandQuantifier.Repeated),
      Predicate.Walk(TypeWalk.Index(2, false, 5, false)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, OpUntypedPtrAccessChainKHR: \"Indexes walk the type hierarchy of Base Type instead of Base\""
    ),
    Rule(
      "OpUntypedPrefetchKHR.PointerType.Storage",
      Rule.Target.Operand("OpUntypedPrefetchKHR", 0, "Pointer Type", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.StorageClassIn(Vec(StorageClass.CrossWorkgroup.toLong))),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, OpUntypedPrefetchKHR: \"The type of Pointer must be a pointer whose Storage Class is CrossWorkgroup\""
    ),
    Rule(
      "OpUntypedPrefetchKHR.NumBytes.Type",
      Rule.Target.Operand("OpUntypedPrefetchKHR", 1, "Num Bytes", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Integer)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, OpUntypedPrefetchKHR: \"Its type must be an integer scalar\""
    ),
    Rule(
      "OpUntypedArrayLengthKHR.IdResultType.Type",
      Rule.Target.Operand("OpUntypedArrayLengthKHR", 0, "IdResultType", OperandQuantifier.One),
      Predicate.IntegerType(32L, 0L),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, OpUntypedArrayLengthKHR: \"Result Type must be an OpTypeInt with 32-bit Width and 0 Signedness\""
    ),
    Rule(
      "OpUntypedArrayLengthKHR.Pointer.Type",
      Rule.Target.Operand("OpUntypedArrayLengthKHR", 3, "Pointer", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Pointer)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, OpUntypedArrayLengthKHR: \"The type of Pointer must be a pointer type\""
    ),
    Rule(
      "OpUntypedArrayLengthKHR.Arraymember.Bounds",
      Rule.Target.Operand("OpUntypedArrayLengthKHR", 4, "Array member", OperandQuantifier.One),
      Predicate.Walk(TypeWalk.LastMember(2)),
      Environments.All,
      "SPV_KHR_untyped_pointers rev 4, OpUntypedArrayLengthKHR: \"Array member is an unsigned 32-bit integer index of the last member of Structure\""
    )
  )

  private def l5OpenCLTypes: Vec[Rule] = Vec(
    Rule(
      "OpEntryPoint.ExecutionModel.OpenCL",
      Rule.Target.Operand("OpEntryPoint", 0, "ExecutionModel", OperandQuantifier.One),
      Predicate.OneOf(Vec(6L)),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"The Execution Model declared in OpEntryPoint must be Kernel.\""
    ),
    Rule(
      "OpEntryPoint.EntryPoint.OpenCL",
      Rule.Target.Operand("OpEntryPoint", 1, "Entry Point", OperandQuantifier.One),
      Predicate.AcyclicCallGraph,
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"Recursion is not supported. The static function call graph for an entry point must not contain cycles.\""
    ),
    Rule(
      "OpTypeInt.Width.OpenCL",
      Rule.Target.Operand("OpTypeInt", 1, "Width", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.OneOf(Vec(8L, 16L, 32L, 64L)),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.ArbitraryPrecisionIntegersALTERA.toLong),
          Predicate.NotOneOf(Vec(0L))
        )),
        Predicate.All(Vec(Predicate.HasCapability(Capability.Int4TypeINTEL.toLong), Predicate.OneOf(Vec(4L))))
      )),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Basic Scalar and Vector Types: \"OpTypeInt, with Width equal to 8, 16, 32, or 64, and with Signedness equal to zero, indicating no signedness semantics.\""
    ),
    Rule(
      "OpTypeInt.Signedness.OpenCL",
      Rule.Target.Operand("OpTypeInt", 2, "Signedness", OperandQuantifier.One),
      Predicate.OneOf(Vec(0L)),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"Signedness must be 0, indicating no signedness semantics.\""
    ),
    Rule(
      "OpTypeFloat.Width.OpenCL",
      Rule.Target.Operand("OpTypeFloat", 1, "Width", OperandQuantifier.One),
      Predicate.OneOf(Vec(16L, 32L, 64L)),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Basic Scalar and Vector Types: \"OpTypeFloat, with Width equal to 16, 32, or 64.\""
    ),
    Rule(
      "OpTypeImage.SampledType.OpenCL",
      Rule.Target.Operand("OpTypeImage", 1, "Sampled Type", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Void)),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"Sampled Type must be OpTypeVoid.\""
    ),
    Rule(
      "OpTypeImage.MS.OpenCL",
      Rule.Target.Operand("OpTypeImage", 5, "MS", OperandQuantifier.One),
      Predicate.OneOf(Vec(0L)),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"MS must be 0, indicating single-sampled content.\""
    ),
    Rule(
      "OpTypeImage.Sampled.OpenCL",
      Rule.Target.Operand("OpTypeImage", 6, "Sampled", OperandQuantifier.One),
      Predicate.OneOf(Vec(0L)),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"Sampled must be 0, indicating that the image usage will be known at run time, not at compile time.\""
    ),
    Rule(
      "OpTypeImage.ImageFormat.OpenCL",
      Rule.Target.Operand("OpTypeImage", 7, "ImageFormat", OperandQuantifier.One),
      Predicate.OneOf(Vec(0L)),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"Image Format must be Unknown, indicating that the image does not have a specified format.\""
    )
  )

  private def l5OpenCLAtomicPointers_0: Vec[Rule] = Vec(
    Rule(
      "OpAtomicLoad.Pointer.OpenCL",
      Rule.Target.Operand("OpAtomicLoad", 2, "Pointer", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.PointerStorageClass(Vec(StorageClass.Function, StorageClass.Workgroup, StorageClass.CrossWorkgroup)),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.GenericPointer.toLong),
          Predicate.PointerStorageClass(Vec(StorageClass.Generic))
        ))
      )),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"The Pointer operand must be a pointer to the Function, Workgroup, or CrossWorkgroup Storage Classes. Note that an Atomic Instruction on a pointer to the Function Storage Class is valid, but does not have defined behavior. For OpenCL environments that support and declare the GenericPointer capability, the Pointer operand may be a pointer to the Generic Storage Class, however behavior is still undefined if the Generic pointer represents a pointer to the Function Storage Class.\""
    ),
    Rule(
      "OpAtomicStore.Pointer.OpenCL",
      Rule.Target.Operand("OpAtomicStore", 0, "Pointer", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.PointerStorageClass(Vec(StorageClass.Function, StorageClass.Workgroup, StorageClass.CrossWorkgroup)),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.GenericPointer.toLong),
          Predicate.PointerStorageClass(Vec(StorageClass.Generic))
        ))
      )),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"The Pointer operand must be a pointer to the Function, Workgroup, or CrossWorkgroup Storage Classes. Note that an Atomic Instruction on a pointer to the Function Storage Class is valid, but does not have defined behavior. For OpenCL environments that support and declare the GenericPointer capability, the Pointer operand may be a pointer to the Generic Storage Class, however behavior is still undefined if the Generic pointer represents a pointer to the Function Storage Class.\""
    ),
    Rule(
      "OpAtomicExchange.Pointer.OpenCL",
      Rule.Target.Operand("OpAtomicExchange", 2, "Pointer", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.PointerStorageClass(Vec(StorageClass.Function, StorageClass.Workgroup, StorageClass.CrossWorkgroup)),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.GenericPointer.toLong),
          Predicate.PointerStorageClass(Vec(StorageClass.Generic))
        ))
      )),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"The Pointer operand must be a pointer to the Function, Workgroup, or CrossWorkgroup Storage Classes. Note that an Atomic Instruction on a pointer to the Function Storage Class is valid, but does not have defined behavior. For OpenCL environments that support and declare the GenericPointer capability, the Pointer operand may be a pointer to the Generic Storage Class, however behavior is still undefined if the Generic pointer represents a pointer to the Function Storage Class.\""
    ),
    Rule(
      "OpAtomicCompareExchange.Pointer.OpenCL",
      Rule.Target.Operand("OpAtomicCompareExchange", 2, "Pointer", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.PointerStorageClass(Vec(StorageClass.Function, StorageClass.Workgroup, StorageClass.CrossWorkgroup)),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.GenericPointer.toLong),
          Predicate.PointerStorageClass(Vec(StorageClass.Generic))
        ))
      )),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"The Pointer operand must be a pointer to the Function, Workgroup, or CrossWorkgroup Storage Classes. Note that an Atomic Instruction on a pointer to the Function Storage Class is valid, but does not have defined behavior. For OpenCL environments that support and declare the GenericPointer capability, the Pointer operand may be a pointer to the Generic Storage Class, however behavior is still undefined if the Generic pointer represents a pointer to the Function Storage Class.\""
    ),
    Rule(
      "OpAtomicCompareExchangeWeak.Pointer.OpenCL",
      Rule.Target.Operand("OpAtomicCompareExchangeWeak", 2, "Pointer", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.PointerStorageClass(Vec(StorageClass.Function, StorageClass.Workgroup, StorageClass.CrossWorkgroup)),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.GenericPointer.toLong),
          Predicate.PointerStorageClass(Vec(StorageClass.Generic))
        ))
      )),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"The Pointer operand must be a pointer to the Function, Workgroup, or CrossWorkgroup Storage Classes. Note that an Atomic Instruction on a pointer to the Function Storage Class is valid, but does not have defined behavior. For OpenCL environments that support and declare the GenericPointer capability, the Pointer operand may be a pointer to the Generic Storage Class, however behavior is still undefined if the Generic pointer represents a pointer to the Function Storage Class.\""
    ),
    Rule(
      "OpAtomicIIncrement.Pointer.OpenCL",
      Rule.Target.Operand("OpAtomicIIncrement", 2, "Pointer", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.PointerStorageClass(Vec(StorageClass.Function, StorageClass.Workgroup, StorageClass.CrossWorkgroup)),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.GenericPointer.toLong),
          Predicate.PointerStorageClass(Vec(StorageClass.Generic))
        ))
      )),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"The Pointer operand must be a pointer to the Function, Workgroup, or CrossWorkgroup Storage Classes. Note that an Atomic Instruction on a pointer to the Function Storage Class is valid, but does not have defined behavior. For OpenCL environments that support and declare the GenericPointer capability, the Pointer operand may be a pointer to the Generic Storage Class, however behavior is still undefined if the Generic pointer represents a pointer to the Function Storage Class.\""
    ),
    Rule(
      "OpAtomicIDecrement.Pointer.OpenCL",
      Rule.Target.Operand("OpAtomicIDecrement", 2, "Pointer", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.PointerStorageClass(Vec(StorageClass.Function, StorageClass.Workgroup, StorageClass.CrossWorkgroup)),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.GenericPointer.toLong),
          Predicate.PointerStorageClass(Vec(StorageClass.Generic))
        ))
      )),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"The Pointer operand must be a pointer to the Function, Workgroup, or CrossWorkgroup Storage Classes. Note that an Atomic Instruction on a pointer to the Function Storage Class is valid, but does not have defined behavior. For OpenCL environments that support and declare the GenericPointer capability, the Pointer operand may be a pointer to the Generic Storage Class, however behavior is still undefined if the Generic pointer represents a pointer to the Function Storage Class.\""
    ),
    Rule(
      "OpAtomicIAdd.Pointer.OpenCL",
      Rule.Target.Operand("OpAtomicIAdd", 2, "Pointer", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.PointerStorageClass(Vec(StorageClass.Function, StorageClass.Workgroup, StorageClass.CrossWorkgroup)),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.GenericPointer.toLong),
          Predicate.PointerStorageClass(Vec(StorageClass.Generic))
        ))
      )),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"The Pointer operand must be a pointer to the Function, Workgroup, or CrossWorkgroup Storage Classes. Note that an Atomic Instruction on a pointer to the Function Storage Class is valid, but does not have defined behavior. For OpenCL environments that support and declare the GenericPointer capability, the Pointer operand may be a pointer to the Generic Storage Class, however behavior is still undefined if the Generic pointer represents a pointer to the Function Storage Class.\""
    ),
    Rule(
      "OpAtomicISub.Pointer.OpenCL",
      Rule.Target.Operand("OpAtomicISub", 2, "Pointer", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.PointerStorageClass(Vec(StorageClass.Function, StorageClass.Workgroup, StorageClass.CrossWorkgroup)),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.GenericPointer.toLong),
          Predicate.PointerStorageClass(Vec(StorageClass.Generic))
        ))
      )),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"The Pointer operand must be a pointer to the Function, Workgroup, or CrossWorkgroup Storage Classes. Note that an Atomic Instruction on a pointer to the Function Storage Class is valid, but does not have defined behavior. For OpenCL environments that support and declare the GenericPointer capability, the Pointer operand may be a pointer to the Generic Storage Class, however behavior is still undefined if the Generic pointer represents a pointer to the Function Storage Class.\""
    ),
    Rule(
      "OpAtomicSMin.Pointer.OpenCL",
      Rule.Target.Operand("OpAtomicSMin", 2, "Pointer", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.PointerStorageClass(Vec(StorageClass.Function, StorageClass.Workgroup, StorageClass.CrossWorkgroup)),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.GenericPointer.toLong),
          Predicate.PointerStorageClass(Vec(StorageClass.Generic))
        ))
      )),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"The Pointer operand must be a pointer to the Function, Workgroup, or CrossWorkgroup Storage Classes. Note that an Atomic Instruction on a pointer to the Function Storage Class is valid, but does not have defined behavior. For OpenCL environments that support and declare the GenericPointer capability, the Pointer operand may be a pointer to the Generic Storage Class, however behavior is still undefined if the Generic pointer represents a pointer to the Function Storage Class.\""
    ),
    Rule(
      "OpAtomicUMin.Pointer.OpenCL",
      Rule.Target.Operand("OpAtomicUMin", 2, "Pointer", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.PointerStorageClass(Vec(StorageClass.Function, StorageClass.Workgroup, StorageClass.CrossWorkgroup)),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.GenericPointer.toLong),
          Predicate.PointerStorageClass(Vec(StorageClass.Generic))
        ))
      )),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"The Pointer operand must be a pointer to the Function, Workgroup, or CrossWorkgroup Storage Classes. Note that an Atomic Instruction on a pointer to the Function Storage Class is valid, but does not have defined behavior. For OpenCL environments that support and declare the GenericPointer capability, the Pointer operand may be a pointer to the Generic Storage Class, however behavior is still undefined if the Generic pointer represents a pointer to the Function Storage Class.\""
    ),
    Rule(
      "OpAtomicSMax.Pointer.OpenCL",
      Rule.Target.Operand("OpAtomicSMax", 2, "Pointer", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.PointerStorageClass(Vec(StorageClass.Function, StorageClass.Workgroup, StorageClass.CrossWorkgroup)),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.GenericPointer.toLong),
          Predicate.PointerStorageClass(Vec(StorageClass.Generic))
        ))
      )),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"The Pointer operand must be a pointer to the Function, Workgroup, or CrossWorkgroup Storage Classes. Note that an Atomic Instruction on a pointer to the Function Storage Class is valid, but does not have defined behavior. For OpenCL environments that support and declare the GenericPointer capability, the Pointer operand may be a pointer to the Generic Storage Class, however behavior is still undefined if the Generic pointer represents a pointer to the Function Storage Class.\""
    ),
    Rule(
      "OpAtomicUMax.Pointer.OpenCL",
      Rule.Target.Operand("OpAtomicUMax", 2, "Pointer", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.PointerStorageClass(Vec(StorageClass.Function, StorageClass.Workgroup, StorageClass.CrossWorkgroup)),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.GenericPointer.toLong),
          Predicate.PointerStorageClass(Vec(StorageClass.Generic))
        ))
      )),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"The Pointer operand must be a pointer to the Function, Workgroup, or CrossWorkgroup Storage Classes. Note that an Atomic Instruction on a pointer to the Function Storage Class is valid, but does not have defined behavior. For OpenCL environments that support and declare the GenericPointer capability, the Pointer operand may be a pointer to the Generic Storage Class, however behavior is still undefined if the Generic pointer represents a pointer to the Function Storage Class.\""
    ),
    Rule(
      "OpAtomicAnd.Pointer.OpenCL",
      Rule.Target.Operand("OpAtomicAnd", 2, "Pointer", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.PointerStorageClass(Vec(StorageClass.Function, StorageClass.Workgroup, StorageClass.CrossWorkgroup)),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.GenericPointer.toLong),
          Predicate.PointerStorageClass(Vec(StorageClass.Generic))
        ))
      )),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"The Pointer operand must be a pointer to the Function, Workgroup, or CrossWorkgroup Storage Classes. Note that an Atomic Instruction on a pointer to the Function Storage Class is valid, but does not have defined behavior. For OpenCL environments that support and declare the GenericPointer capability, the Pointer operand may be a pointer to the Generic Storage Class, however behavior is still undefined if the Generic pointer represents a pointer to the Function Storage Class.\""
    ),
    Rule(
      "OpAtomicOr.Pointer.OpenCL",
      Rule.Target.Operand("OpAtomicOr", 2, "Pointer", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.PointerStorageClass(Vec(StorageClass.Function, StorageClass.Workgroup, StorageClass.CrossWorkgroup)),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.GenericPointer.toLong),
          Predicate.PointerStorageClass(Vec(StorageClass.Generic))
        ))
      )),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"The Pointer operand must be a pointer to the Function, Workgroup, or CrossWorkgroup Storage Classes. Note that an Atomic Instruction on a pointer to the Function Storage Class is valid, but does not have defined behavior. For OpenCL environments that support and declare the GenericPointer capability, the Pointer operand may be a pointer to the Generic Storage Class, however behavior is still undefined if the Generic pointer represents a pointer to the Function Storage Class.\""
    ),
    Rule(
      "OpAtomicXor.Pointer.OpenCL",
      Rule.Target.Operand("OpAtomicXor", 2, "Pointer", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.PointerStorageClass(Vec(StorageClass.Function, StorageClass.Workgroup, StorageClass.CrossWorkgroup)),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.GenericPointer.toLong),
          Predicate.PointerStorageClass(Vec(StorageClass.Generic))
        ))
      )),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"The Pointer operand must be a pointer to the Function, Workgroup, or CrossWorkgroup Storage Classes. Note that an Atomic Instruction on a pointer to the Function Storage Class is valid, but does not have defined behavior. For OpenCL environments that support and declare the GenericPointer capability, the Pointer operand may be a pointer to the Generic Storage Class, however behavior is still undefined if the Generic pointer represents a pointer to the Function Storage Class.\""
    )
  )

  private def l5OpenCLAtomicPointers_1: Vec[Rule] = Vec(
    Rule(
      "OpAtomicFlagTestAndSet.Pointer.OpenCL",
      Rule.Target.Operand("OpAtomicFlagTestAndSet", 2, "Pointer", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.PointerStorageClass(Vec(StorageClass.Function, StorageClass.Workgroup, StorageClass.CrossWorkgroup)),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.GenericPointer.toLong),
          Predicate.PointerStorageClass(Vec(StorageClass.Generic))
        ))
      )),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"The Pointer operand must be a pointer to the Function, Workgroup, or CrossWorkgroup Storage Classes. Note that an Atomic Instruction on a pointer to the Function Storage Class is valid, but does not have defined behavior. For OpenCL environments that support and declare the GenericPointer capability, the Pointer operand may be a pointer to the Generic Storage Class, however behavior is still undefined if the Generic pointer represents a pointer to the Function Storage Class.\""
    ),
    Rule(
      "OpAtomicFlagClear.Pointer.OpenCL",
      Rule.Target.Operand("OpAtomicFlagClear", 0, "Pointer", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.PointerStorageClass(Vec(StorageClass.Function, StorageClass.Workgroup, StorageClass.CrossWorkgroup)),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.GenericPointer.toLong),
          Predicate.PointerStorageClass(Vec(StorageClass.Generic))
        ))
      )),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"The Pointer operand must be a pointer to the Function, Workgroup, or CrossWorkgroup Storage Classes. Note that an Atomic Instruction on a pointer to the Function Storage Class is valid, but does not have defined behavior. For OpenCL environments that support and declare the GenericPointer capability, the Pointer operand may be a pointer to the Generic Storage Class, however behavior is still undefined if the Generic pointer represents a pointer to the Function Storage Class.\""
    ),
    Rule(
      "OpAtomicFMinEXT.Pointer.OpenCL",
      Rule.Target.Operand("OpAtomicFMinEXT", 2, "Pointer", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.PointerStorageClass(Vec(StorageClass.Function, StorageClass.Workgroup, StorageClass.CrossWorkgroup)),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.GenericPointer.toLong),
          Predicate.PointerStorageClass(Vec(StorageClass.Generic))
        ))
      )),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"The Pointer operand must be a pointer to the Function, Workgroup, or CrossWorkgroup Storage Classes. Note that an Atomic Instruction on a pointer to the Function Storage Class is valid, but does not have defined behavior. For OpenCL environments that support and declare the GenericPointer capability, the Pointer operand may be a pointer to the Generic Storage Class, however behavior is still undefined if the Generic pointer represents a pointer to the Function Storage Class.\""
    ),
    Rule(
      "OpAtomicFMaxEXT.Pointer.OpenCL",
      Rule.Target.Operand("OpAtomicFMaxEXT", 2, "Pointer", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.PointerStorageClass(Vec(StorageClass.Function, StorageClass.Workgroup, StorageClass.CrossWorkgroup)),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.GenericPointer.toLong),
          Predicate.PointerStorageClass(Vec(StorageClass.Generic))
        ))
      )),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"The Pointer operand must be a pointer to the Function, Workgroup, or CrossWorkgroup Storage Classes. Note that an Atomic Instruction on a pointer to the Function Storage Class is valid, but does not have defined behavior. For OpenCL environments that support and declare the GenericPointer capability, the Pointer operand may be a pointer to the Generic Storage Class, however behavior is still undefined if the Generic pointer represents a pointer to the Function Storage Class.\""
    ),
    Rule(
      "OpAtomicFAddEXT.Pointer.OpenCL",
      Rule.Target.Operand("OpAtomicFAddEXT", 2, "Pointer", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.PointerStorageClass(Vec(StorageClass.Function, StorageClass.Workgroup, StorageClass.CrossWorkgroup)),
        Predicate.All(Vec(
          Predicate.HasCapability(Capability.GenericPointer.toLong),
          Predicate.PointerStorageClass(Vec(StorageClass.Generic))
        ))
      )),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"The Pointer operand must be a pointer to the Function, Workgroup, or CrossWorkgroup Storage Classes. Note that an Atomic Instruction on a pointer to the Function Storage Class is valid, but does not have defined behavior. For OpenCL environments that support and declare the GenericPointer capability, the Pointer operand may be a pointer to the Generic Storage Class, however behavior is still undefined if the Generic pointer represents a pointer to the Function Storage Class.\""
    )
  )

  private def l5OpenCLAtomicResults_0: Vec[Rule] = Vec(
    Rule(
      "OpAtomicLoad.IdResultType.OpenCL",
      Rule.Target.Operand("OpAtomicLoad", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.TypeOf(Vec(TypeClass.Integer)),
        Predicate.AnyOf(Vec(
          Predicate.ComponentWidth(Vec(32L)),
          Predicate.HasCapability(Capability.Int64Atomics.toLong)
        ))
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"Only 32-bit integer types are supported for the Result Type and/or type of Value.\""
    ),
    Rule(
      "OpAtomicLoad.IdResultType.OpenCL.Int64",
      Rule.Target.Operand("OpAtomicLoad", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.HasCapability(Capability.Int64Atomics.toLong),
        Predicate.Implies(
          Predicate.TypeOf(Vec(TypeClass.Integer)),
          Predicate.AnyOf(Vec(Predicate.ComponentWidth(Vec(32L)), Predicate.ComponentWidth(Vec(64L))))
        )
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section cl_khr_int64_base_atomics and cl_khr_int64_extended_atomics: \"When the Int64Atomics capability is declared, 64-bit integer types are valid for the Result Type and type of Value for all Atomic Instructions.\""
    ),
    Rule(
      "OpAtomicExchange.IdResultType.OpenCL",
      Rule.Target.Operand("OpAtomicExchange", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.TypeOf(Vec(TypeClass.Integer)),
        Predicate.AnyOf(Vec(
          Predicate.ComponentWidth(Vec(32L)),
          Predicate.HasCapability(Capability.Int64Atomics.toLong)
        ))
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"Only 32-bit integer types are supported for the Result Type and/or type of Value.\""
    ),
    Rule(
      "OpAtomicExchange.IdResultType.OpenCL.Int64",
      Rule.Target.Operand("OpAtomicExchange", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.HasCapability(Capability.Int64Atomics.toLong),
        Predicate.Implies(
          Predicate.TypeOf(Vec(TypeClass.Integer)),
          Predicate.AnyOf(Vec(Predicate.ComponentWidth(Vec(32L)), Predicate.ComponentWidth(Vec(64L))))
        )
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section cl_khr_int64_base_atomics and cl_khr_int64_extended_atomics: \"When the Int64Atomics capability is declared, 64-bit integer types are valid for the Result Type and type of Value for all Atomic Instructions.\""
    ),
    Rule(
      "OpAtomicCompareExchange.IdResultType.OpenCL",
      Rule.Target.Operand("OpAtomicCompareExchange", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.TypeOf(Vec(TypeClass.Integer)),
        Predicate.AnyOf(Vec(
          Predicate.ComponentWidth(Vec(32L)),
          Predicate.HasCapability(Capability.Int64Atomics.toLong)
        ))
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"Only 32-bit integer types are supported for the Result Type and/or type of Value.\""
    ),
    Rule(
      "OpAtomicCompareExchange.IdResultType.OpenCL.Int64",
      Rule.Target.Operand("OpAtomicCompareExchange", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.HasCapability(Capability.Int64Atomics.toLong),
        Predicate.Implies(
          Predicate.TypeOf(Vec(TypeClass.Integer)),
          Predicate.AnyOf(Vec(Predicate.ComponentWidth(Vec(32L)), Predicate.ComponentWidth(Vec(64L))))
        )
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section cl_khr_int64_base_atomics and cl_khr_int64_extended_atomics: \"When the Int64Atomics capability is declared, 64-bit integer types are valid for the Result Type and type of Value for all Atomic Instructions.\""
    ),
    Rule(
      "OpAtomicCompareExchangeWeak.IdResultType.OpenCL",
      Rule.Target.Operand("OpAtomicCompareExchangeWeak", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.TypeOf(Vec(TypeClass.Integer)),
        Predicate.AnyOf(Vec(
          Predicate.ComponentWidth(Vec(32L)),
          Predicate.HasCapability(Capability.Int64Atomics.toLong)
        ))
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"Only 32-bit integer types are supported for the Result Type and/or type of Value.\""
    ),
    Rule(
      "OpAtomicCompareExchangeWeak.IdResultType.OpenCL.Int64",
      Rule.Target.Operand("OpAtomicCompareExchangeWeak", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.HasCapability(Capability.Int64Atomics.toLong),
        Predicate.Implies(
          Predicate.TypeOf(Vec(TypeClass.Integer)),
          Predicate.AnyOf(Vec(Predicate.ComponentWidth(Vec(32L)), Predicate.ComponentWidth(Vec(64L))))
        )
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section cl_khr_int64_base_atomics and cl_khr_int64_extended_atomics: \"When the Int64Atomics capability is declared, 64-bit integer types are valid for the Result Type and type of Value for all Atomic Instructions.\""
    ),
    Rule(
      "OpAtomicIIncrement.IdResultType.OpenCL",
      Rule.Target.Operand("OpAtomicIIncrement", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.TypeOf(Vec(TypeClass.Integer)),
        Predicate.AnyOf(Vec(
          Predicate.ComponentWidth(Vec(32L)),
          Predicate.HasCapability(Capability.Int64Atomics.toLong)
        ))
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"Only 32-bit integer types are supported for the Result Type and/or type of Value.\""
    ),
    Rule(
      "OpAtomicIIncrement.IdResultType.OpenCL.Int64",
      Rule.Target.Operand("OpAtomicIIncrement", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.HasCapability(Capability.Int64Atomics.toLong),
        Predicate.Implies(
          Predicate.TypeOf(Vec(TypeClass.Integer)),
          Predicate.AnyOf(Vec(Predicate.ComponentWidth(Vec(32L)), Predicate.ComponentWidth(Vec(64L))))
        )
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section cl_khr_int64_base_atomics and cl_khr_int64_extended_atomics: \"When the Int64Atomics capability is declared, 64-bit integer types are valid for the Result Type and type of Value for all Atomic Instructions.\""
    ),
    Rule(
      "OpAtomicIDecrement.IdResultType.OpenCL",
      Rule.Target.Operand("OpAtomicIDecrement", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.TypeOf(Vec(TypeClass.Integer)),
        Predicate.AnyOf(Vec(
          Predicate.ComponentWidth(Vec(32L)),
          Predicate.HasCapability(Capability.Int64Atomics.toLong)
        ))
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"Only 32-bit integer types are supported for the Result Type and/or type of Value.\""
    ),
    Rule(
      "OpAtomicIDecrement.IdResultType.OpenCL.Int64",
      Rule.Target.Operand("OpAtomicIDecrement", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.HasCapability(Capability.Int64Atomics.toLong),
        Predicate.Implies(
          Predicate.TypeOf(Vec(TypeClass.Integer)),
          Predicate.AnyOf(Vec(Predicate.ComponentWidth(Vec(32L)), Predicate.ComponentWidth(Vec(64L))))
        )
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section cl_khr_int64_base_atomics and cl_khr_int64_extended_atomics: \"When the Int64Atomics capability is declared, 64-bit integer types are valid for the Result Type and type of Value for all Atomic Instructions.\""
    ),
    Rule(
      "OpAtomicIAdd.IdResultType.OpenCL",
      Rule.Target.Operand("OpAtomicIAdd", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.TypeOf(Vec(TypeClass.Integer)),
        Predicate.AnyOf(Vec(
          Predicate.ComponentWidth(Vec(32L)),
          Predicate.HasCapability(Capability.Int64Atomics.toLong)
        ))
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"Only 32-bit integer types are supported for the Result Type and/or type of Value.\""
    ),
    Rule(
      "OpAtomicIAdd.IdResultType.OpenCL.Int64",
      Rule.Target.Operand("OpAtomicIAdd", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.HasCapability(Capability.Int64Atomics.toLong),
        Predicate.Implies(
          Predicate.TypeOf(Vec(TypeClass.Integer)),
          Predicate.AnyOf(Vec(Predicate.ComponentWidth(Vec(32L)), Predicate.ComponentWidth(Vec(64L))))
        )
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section cl_khr_int64_base_atomics and cl_khr_int64_extended_atomics: \"When the Int64Atomics capability is declared, 64-bit integer types are valid for the Result Type and type of Value for all Atomic Instructions.\""
    ),
    Rule(
      "OpAtomicISub.IdResultType.OpenCL",
      Rule.Target.Operand("OpAtomicISub", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.TypeOf(Vec(TypeClass.Integer)),
        Predicate.AnyOf(Vec(
          Predicate.ComponentWidth(Vec(32L)),
          Predicate.HasCapability(Capability.Int64Atomics.toLong)
        ))
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"Only 32-bit integer types are supported for the Result Type and/or type of Value.\""
    ),
    Rule(
      "OpAtomicISub.IdResultType.OpenCL.Int64",
      Rule.Target.Operand("OpAtomicISub", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.HasCapability(Capability.Int64Atomics.toLong),
        Predicate.Implies(
          Predicate.TypeOf(Vec(TypeClass.Integer)),
          Predicate.AnyOf(Vec(Predicate.ComponentWidth(Vec(32L)), Predicate.ComponentWidth(Vec(64L))))
        )
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section cl_khr_int64_base_atomics and cl_khr_int64_extended_atomics: \"When the Int64Atomics capability is declared, 64-bit integer types are valid for the Result Type and type of Value for all Atomic Instructions.\""
    )
  )

  private def l5OpenCLAtomicResults_1: Vec[Rule] = Vec(
    Rule(
      "OpAtomicSMin.IdResultType.OpenCL",
      Rule.Target.Operand("OpAtomicSMin", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.TypeOf(Vec(TypeClass.Integer)),
        Predicate.AnyOf(Vec(
          Predicate.ComponentWidth(Vec(32L)),
          Predicate.HasCapability(Capability.Int64Atomics.toLong)
        ))
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"Only 32-bit integer types are supported for the Result Type and/or type of Value.\""
    ),
    Rule(
      "OpAtomicSMin.IdResultType.OpenCL.Int64",
      Rule.Target.Operand("OpAtomicSMin", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.HasCapability(Capability.Int64Atomics.toLong),
        Predicate.Implies(
          Predicate.TypeOf(Vec(TypeClass.Integer)),
          Predicate.AnyOf(Vec(Predicate.ComponentWidth(Vec(32L)), Predicate.ComponentWidth(Vec(64L))))
        )
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section cl_khr_int64_base_atomics and cl_khr_int64_extended_atomics: \"When the Int64Atomics capability is declared, 64-bit integer types are valid for the Result Type and type of Value for all Atomic Instructions.\""
    ),
    Rule(
      "OpAtomicUMin.IdResultType.OpenCL",
      Rule.Target.Operand("OpAtomicUMin", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.TypeOf(Vec(TypeClass.Integer)),
        Predicate.AnyOf(Vec(
          Predicate.ComponentWidth(Vec(32L)),
          Predicate.HasCapability(Capability.Int64Atomics.toLong)
        ))
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"Only 32-bit integer types are supported for the Result Type and/or type of Value.\""
    ),
    Rule(
      "OpAtomicUMin.IdResultType.OpenCL.Int64",
      Rule.Target.Operand("OpAtomicUMin", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.HasCapability(Capability.Int64Atomics.toLong),
        Predicate.Implies(
          Predicate.TypeOf(Vec(TypeClass.Integer)),
          Predicate.AnyOf(Vec(Predicate.ComponentWidth(Vec(32L)), Predicate.ComponentWidth(Vec(64L))))
        )
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section cl_khr_int64_base_atomics and cl_khr_int64_extended_atomics: \"When the Int64Atomics capability is declared, 64-bit integer types are valid for the Result Type and type of Value for all Atomic Instructions.\""
    ),
    Rule(
      "OpAtomicSMax.IdResultType.OpenCL",
      Rule.Target.Operand("OpAtomicSMax", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.TypeOf(Vec(TypeClass.Integer)),
        Predicate.AnyOf(Vec(
          Predicate.ComponentWidth(Vec(32L)),
          Predicate.HasCapability(Capability.Int64Atomics.toLong)
        ))
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"Only 32-bit integer types are supported for the Result Type and/or type of Value.\""
    ),
    Rule(
      "OpAtomicSMax.IdResultType.OpenCL.Int64",
      Rule.Target.Operand("OpAtomicSMax", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.HasCapability(Capability.Int64Atomics.toLong),
        Predicate.Implies(
          Predicate.TypeOf(Vec(TypeClass.Integer)),
          Predicate.AnyOf(Vec(Predicate.ComponentWidth(Vec(32L)), Predicate.ComponentWidth(Vec(64L))))
        )
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section cl_khr_int64_base_atomics and cl_khr_int64_extended_atomics: \"When the Int64Atomics capability is declared, 64-bit integer types are valid for the Result Type and type of Value for all Atomic Instructions.\""
    ),
    Rule(
      "OpAtomicUMax.IdResultType.OpenCL",
      Rule.Target.Operand("OpAtomicUMax", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.TypeOf(Vec(TypeClass.Integer)),
        Predicate.AnyOf(Vec(
          Predicate.ComponentWidth(Vec(32L)),
          Predicate.HasCapability(Capability.Int64Atomics.toLong)
        ))
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"Only 32-bit integer types are supported for the Result Type and/or type of Value.\""
    ),
    Rule(
      "OpAtomicUMax.IdResultType.OpenCL.Int64",
      Rule.Target.Operand("OpAtomicUMax", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.HasCapability(Capability.Int64Atomics.toLong),
        Predicate.Implies(
          Predicate.TypeOf(Vec(TypeClass.Integer)),
          Predicate.AnyOf(Vec(Predicate.ComponentWidth(Vec(32L)), Predicate.ComponentWidth(Vec(64L))))
        )
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section cl_khr_int64_base_atomics and cl_khr_int64_extended_atomics: \"When the Int64Atomics capability is declared, 64-bit integer types are valid for the Result Type and type of Value for all Atomic Instructions.\""
    ),
    Rule(
      "OpAtomicAnd.IdResultType.OpenCL",
      Rule.Target.Operand("OpAtomicAnd", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.TypeOf(Vec(TypeClass.Integer)),
        Predicate.AnyOf(Vec(
          Predicate.ComponentWidth(Vec(32L)),
          Predicate.HasCapability(Capability.Int64Atomics.toLong)
        ))
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"Only 32-bit integer types are supported for the Result Type and/or type of Value.\""
    ),
    Rule(
      "OpAtomicAnd.IdResultType.OpenCL.Int64",
      Rule.Target.Operand("OpAtomicAnd", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.HasCapability(Capability.Int64Atomics.toLong),
        Predicate.Implies(
          Predicate.TypeOf(Vec(TypeClass.Integer)),
          Predicate.AnyOf(Vec(Predicate.ComponentWidth(Vec(32L)), Predicate.ComponentWidth(Vec(64L))))
        )
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section cl_khr_int64_base_atomics and cl_khr_int64_extended_atomics: \"When the Int64Atomics capability is declared, 64-bit integer types are valid for the Result Type and type of Value for all Atomic Instructions.\""
    ),
    Rule(
      "OpAtomicOr.IdResultType.OpenCL",
      Rule.Target.Operand("OpAtomicOr", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.TypeOf(Vec(TypeClass.Integer)),
        Predicate.AnyOf(Vec(
          Predicate.ComponentWidth(Vec(32L)),
          Predicate.HasCapability(Capability.Int64Atomics.toLong)
        ))
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"Only 32-bit integer types are supported for the Result Type and/or type of Value.\""
    ),
    Rule(
      "OpAtomicOr.IdResultType.OpenCL.Int64",
      Rule.Target.Operand("OpAtomicOr", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.HasCapability(Capability.Int64Atomics.toLong),
        Predicate.Implies(
          Predicate.TypeOf(Vec(TypeClass.Integer)),
          Predicate.AnyOf(Vec(Predicate.ComponentWidth(Vec(32L)), Predicate.ComponentWidth(Vec(64L))))
        )
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section cl_khr_int64_base_atomics and cl_khr_int64_extended_atomics: \"When the Int64Atomics capability is declared, 64-bit integer types are valid for the Result Type and type of Value for all Atomic Instructions.\""
    ),
    Rule(
      "OpAtomicXor.IdResultType.OpenCL",
      Rule.Target.Operand("OpAtomicXor", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.TypeOf(Vec(TypeClass.Integer)),
        Predicate.AnyOf(Vec(
          Predicate.ComponentWidth(Vec(32L)),
          Predicate.HasCapability(Capability.Int64Atomics.toLong)
        ))
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"Only 32-bit integer types are supported for the Result Type and/or type of Value.\""
    ),
    Rule(
      "OpAtomicXor.IdResultType.OpenCL.Int64",
      Rule.Target.Operand("OpAtomicXor", 0, "IdResultType", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.HasCapability(Capability.Int64Atomics.toLong),
        Predicate.Implies(
          Predicate.TypeOf(Vec(TypeClass.Integer)),
          Predicate.AnyOf(Vec(Predicate.ComponentWidth(Vec(32L)), Predicate.ComponentWidth(Vec(64L))))
        )
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section cl_khr_int64_base_atomics and cl_khr_int64_extended_atomics: \"When the Int64Atomics capability is declared, 64-bit integer types are valid for the Result Type and type of Value for all Atomic Instructions.\""
    )
  )

  private def l5OpenCLAtomicValues_0: Vec[Rule] = Vec(
    Rule(
      "OpAtomicStore.Value.OpenCL",
      Rule.Target.Operand("OpAtomicStore", 3, "Value", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.ValueOf(Vec(TypeClass.Integer)),
        Predicate.AnyOf(Vec(
          Predicate.ComponentWidth(Vec(32L)),
          Predicate.HasCapability(Capability.Int64Atomics.toLong)
        ))
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"Only 32-bit integer types are supported for the Result Type and/or type of Value.\""
    ),
    Rule(
      "OpAtomicStore.Value.OpenCL.Int64",
      Rule.Target.Operand("OpAtomicStore", 3, "Value", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.HasCapability(Capability.Int64Atomics.toLong),
        Predicate.Implies(
          Predicate.ValueOf(Vec(TypeClass.Integer)),
          Predicate.AnyOf(Vec(Predicate.ComponentWidth(Vec(32L)), Predicate.ComponentWidth(Vec(64L))))
        )
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section cl_khr_int64_base_atomics and cl_khr_int64_extended_atomics: \"When the Int64Atomics capability is declared, 64-bit integer types are valid for the Result Type and type of Value for all Atomic Instructions.\""
    ),
    Rule(
      "OpAtomicExchange.Value.OpenCL",
      Rule.Target.Operand("OpAtomicExchange", 5, "Value", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.ValueOf(Vec(TypeClass.Integer)),
        Predicate.AnyOf(Vec(
          Predicate.ComponentWidth(Vec(32L)),
          Predicate.HasCapability(Capability.Int64Atomics.toLong)
        ))
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"Only 32-bit integer types are supported for the Result Type and/or type of Value.\""
    ),
    Rule(
      "OpAtomicExchange.Value.OpenCL.Int64",
      Rule.Target.Operand("OpAtomicExchange", 5, "Value", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.HasCapability(Capability.Int64Atomics.toLong),
        Predicate.Implies(
          Predicate.ValueOf(Vec(TypeClass.Integer)),
          Predicate.AnyOf(Vec(Predicate.ComponentWidth(Vec(32L)), Predicate.ComponentWidth(Vec(64L))))
        )
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section cl_khr_int64_base_atomics and cl_khr_int64_extended_atomics: \"When the Int64Atomics capability is declared, 64-bit integer types are valid for the Result Type and type of Value for all Atomic Instructions.\""
    ),
    Rule(
      "OpAtomicCompareExchange.Value.OpenCL",
      Rule.Target.Operand("OpAtomicCompareExchange", 6, "Value", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.ValueOf(Vec(TypeClass.Integer)),
        Predicate.AnyOf(Vec(
          Predicate.ComponentWidth(Vec(32L)),
          Predicate.HasCapability(Capability.Int64Atomics.toLong)
        ))
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"Only 32-bit integer types are supported for the Result Type and/or type of Value.\""
    ),
    Rule(
      "OpAtomicCompareExchange.Value.OpenCL.Int64",
      Rule.Target.Operand("OpAtomicCompareExchange", 6, "Value", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.HasCapability(Capability.Int64Atomics.toLong),
        Predicate.Implies(
          Predicate.ValueOf(Vec(TypeClass.Integer)),
          Predicate.AnyOf(Vec(Predicate.ComponentWidth(Vec(32L)), Predicate.ComponentWidth(Vec(64L))))
        )
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section cl_khr_int64_base_atomics and cl_khr_int64_extended_atomics: \"When the Int64Atomics capability is declared, 64-bit integer types are valid for the Result Type and type of Value for all Atomic Instructions.\""
    ),
    Rule(
      "OpAtomicCompareExchangeWeak.Value.OpenCL",
      Rule.Target.Operand("OpAtomicCompareExchangeWeak", 6, "Value", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.ValueOf(Vec(TypeClass.Integer)),
        Predicate.AnyOf(Vec(
          Predicate.ComponentWidth(Vec(32L)),
          Predicate.HasCapability(Capability.Int64Atomics.toLong)
        ))
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"Only 32-bit integer types are supported for the Result Type and/or type of Value.\""
    ),
    Rule(
      "OpAtomicCompareExchangeWeak.Value.OpenCL.Int64",
      Rule.Target.Operand("OpAtomicCompareExchangeWeak", 6, "Value", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.HasCapability(Capability.Int64Atomics.toLong),
        Predicate.Implies(
          Predicate.ValueOf(Vec(TypeClass.Integer)),
          Predicate.AnyOf(Vec(Predicate.ComponentWidth(Vec(32L)), Predicate.ComponentWidth(Vec(64L))))
        )
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section cl_khr_int64_base_atomics and cl_khr_int64_extended_atomics: \"When the Int64Atomics capability is declared, 64-bit integer types are valid for the Result Type and type of Value for all Atomic Instructions.\""
    ),
    Rule(
      "OpAtomicIAdd.Value.OpenCL",
      Rule.Target.Operand("OpAtomicIAdd", 5, "Value", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.ValueOf(Vec(TypeClass.Integer)),
        Predicate.AnyOf(Vec(
          Predicate.ComponentWidth(Vec(32L)),
          Predicate.HasCapability(Capability.Int64Atomics.toLong)
        ))
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"Only 32-bit integer types are supported for the Result Type and/or type of Value.\""
    ),
    Rule(
      "OpAtomicIAdd.Value.OpenCL.Int64",
      Rule.Target.Operand("OpAtomicIAdd", 5, "Value", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.HasCapability(Capability.Int64Atomics.toLong),
        Predicate.Implies(
          Predicate.ValueOf(Vec(TypeClass.Integer)),
          Predicate.AnyOf(Vec(Predicate.ComponentWidth(Vec(32L)), Predicate.ComponentWidth(Vec(64L))))
        )
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section cl_khr_int64_base_atomics and cl_khr_int64_extended_atomics: \"When the Int64Atomics capability is declared, 64-bit integer types are valid for the Result Type and type of Value for all Atomic Instructions.\""
    ),
    Rule(
      "OpAtomicISub.Value.OpenCL",
      Rule.Target.Operand("OpAtomicISub", 5, "Value", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.ValueOf(Vec(TypeClass.Integer)),
        Predicate.AnyOf(Vec(
          Predicate.ComponentWidth(Vec(32L)),
          Predicate.HasCapability(Capability.Int64Atomics.toLong)
        ))
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"Only 32-bit integer types are supported for the Result Type and/or type of Value.\""
    ),
    Rule(
      "OpAtomicISub.Value.OpenCL.Int64",
      Rule.Target.Operand("OpAtomicISub", 5, "Value", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.HasCapability(Capability.Int64Atomics.toLong),
        Predicate.Implies(
          Predicate.ValueOf(Vec(TypeClass.Integer)),
          Predicate.AnyOf(Vec(Predicate.ComponentWidth(Vec(32L)), Predicate.ComponentWidth(Vec(64L))))
        )
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section cl_khr_int64_base_atomics and cl_khr_int64_extended_atomics: \"When the Int64Atomics capability is declared, 64-bit integer types are valid for the Result Type and type of Value for all Atomic Instructions.\""
    ),
    Rule(
      "OpAtomicSMin.Value.OpenCL",
      Rule.Target.Operand("OpAtomicSMin", 5, "Value", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.ValueOf(Vec(TypeClass.Integer)),
        Predicate.AnyOf(Vec(
          Predicate.ComponentWidth(Vec(32L)),
          Predicate.HasCapability(Capability.Int64Atomics.toLong)
        ))
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"Only 32-bit integer types are supported for the Result Type and/or type of Value.\""
    ),
    Rule(
      "OpAtomicSMin.Value.OpenCL.Int64",
      Rule.Target.Operand("OpAtomicSMin", 5, "Value", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.HasCapability(Capability.Int64Atomics.toLong),
        Predicate.Implies(
          Predicate.ValueOf(Vec(TypeClass.Integer)),
          Predicate.AnyOf(Vec(Predicate.ComponentWidth(Vec(32L)), Predicate.ComponentWidth(Vec(64L))))
        )
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section cl_khr_int64_base_atomics and cl_khr_int64_extended_atomics: \"When the Int64Atomics capability is declared, 64-bit integer types are valid for the Result Type and type of Value for all Atomic Instructions.\""
    ),
    Rule(
      "OpAtomicUMin.Value.OpenCL",
      Rule.Target.Operand("OpAtomicUMin", 5, "Value", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.ValueOf(Vec(TypeClass.Integer)),
        Predicate.AnyOf(Vec(
          Predicate.ComponentWidth(Vec(32L)),
          Predicate.HasCapability(Capability.Int64Atomics.toLong)
        ))
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"Only 32-bit integer types are supported for the Result Type and/or type of Value.\""
    ),
    Rule(
      "OpAtomicUMin.Value.OpenCL.Int64",
      Rule.Target.Operand("OpAtomicUMin", 5, "Value", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.HasCapability(Capability.Int64Atomics.toLong),
        Predicate.Implies(
          Predicate.ValueOf(Vec(TypeClass.Integer)),
          Predicate.AnyOf(Vec(Predicate.ComponentWidth(Vec(32L)), Predicate.ComponentWidth(Vec(64L))))
        )
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section cl_khr_int64_base_atomics and cl_khr_int64_extended_atomics: \"When the Int64Atomics capability is declared, 64-bit integer types are valid for the Result Type and type of Value for all Atomic Instructions.\""
    )
  )

  private def l5OpenCLAtomicValues_1: Vec[Rule] = Vec(
    Rule(
      "OpAtomicSMax.Value.OpenCL",
      Rule.Target.Operand("OpAtomicSMax", 5, "Value", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.ValueOf(Vec(TypeClass.Integer)),
        Predicate.AnyOf(Vec(
          Predicate.ComponentWidth(Vec(32L)),
          Predicate.HasCapability(Capability.Int64Atomics.toLong)
        ))
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"Only 32-bit integer types are supported for the Result Type and/or type of Value.\""
    ),
    Rule(
      "OpAtomicSMax.Value.OpenCL.Int64",
      Rule.Target.Operand("OpAtomicSMax", 5, "Value", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.HasCapability(Capability.Int64Atomics.toLong),
        Predicate.Implies(
          Predicate.ValueOf(Vec(TypeClass.Integer)),
          Predicate.AnyOf(Vec(Predicate.ComponentWidth(Vec(32L)), Predicate.ComponentWidth(Vec(64L))))
        )
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section cl_khr_int64_base_atomics and cl_khr_int64_extended_atomics: \"When the Int64Atomics capability is declared, 64-bit integer types are valid for the Result Type and type of Value for all Atomic Instructions.\""
    ),
    Rule(
      "OpAtomicUMax.Value.OpenCL",
      Rule.Target.Operand("OpAtomicUMax", 5, "Value", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.ValueOf(Vec(TypeClass.Integer)),
        Predicate.AnyOf(Vec(
          Predicate.ComponentWidth(Vec(32L)),
          Predicate.HasCapability(Capability.Int64Atomics.toLong)
        ))
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"Only 32-bit integer types are supported for the Result Type and/or type of Value.\""
    ),
    Rule(
      "OpAtomicUMax.Value.OpenCL.Int64",
      Rule.Target.Operand("OpAtomicUMax", 5, "Value", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.HasCapability(Capability.Int64Atomics.toLong),
        Predicate.Implies(
          Predicate.ValueOf(Vec(TypeClass.Integer)),
          Predicate.AnyOf(Vec(Predicate.ComponentWidth(Vec(32L)), Predicate.ComponentWidth(Vec(64L))))
        )
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section cl_khr_int64_base_atomics and cl_khr_int64_extended_atomics: \"When the Int64Atomics capability is declared, 64-bit integer types are valid for the Result Type and type of Value for all Atomic Instructions.\""
    ),
    Rule(
      "OpAtomicAnd.Value.OpenCL",
      Rule.Target.Operand("OpAtomicAnd", 5, "Value", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.ValueOf(Vec(TypeClass.Integer)),
        Predicate.AnyOf(Vec(
          Predicate.ComponentWidth(Vec(32L)),
          Predicate.HasCapability(Capability.Int64Atomics.toLong)
        ))
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"Only 32-bit integer types are supported for the Result Type and/or type of Value.\""
    ),
    Rule(
      "OpAtomicAnd.Value.OpenCL.Int64",
      Rule.Target.Operand("OpAtomicAnd", 5, "Value", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.HasCapability(Capability.Int64Atomics.toLong),
        Predicate.Implies(
          Predicate.ValueOf(Vec(TypeClass.Integer)),
          Predicate.AnyOf(Vec(Predicate.ComponentWidth(Vec(32L)), Predicate.ComponentWidth(Vec(64L))))
        )
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section cl_khr_int64_base_atomics and cl_khr_int64_extended_atomics: \"When the Int64Atomics capability is declared, 64-bit integer types are valid for the Result Type and type of Value for all Atomic Instructions.\""
    ),
    Rule(
      "OpAtomicOr.Value.OpenCL",
      Rule.Target.Operand("OpAtomicOr", 5, "Value", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.ValueOf(Vec(TypeClass.Integer)),
        Predicate.AnyOf(Vec(
          Predicate.ComponentWidth(Vec(32L)),
          Predicate.HasCapability(Capability.Int64Atomics.toLong)
        ))
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"Only 32-bit integer types are supported for the Result Type and/or type of Value.\""
    ),
    Rule(
      "OpAtomicOr.Value.OpenCL.Int64",
      Rule.Target.Operand("OpAtomicOr", 5, "Value", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.HasCapability(Capability.Int64Atomics.toLong),
        Predicate.Implies(
          Predicate.ValueOf(Vec(TypeClass.Integer)),
          Predicate.AnyOf(Vec(Predicate.ComponentWidth(Vec(32L)), Predicate.ComponentWidth(Vec(64L))))
        )
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section cl_khr_int64_base_atomics and cl_khr_int64_extended_atomics: \"When the Int64Atomics capability is declared, 64-bit integer types are valid for the Result Type and type of Value for all Atomic Instructions.\""
    ),
    Rule(
      "OpAtomicXor.Value.OpenCL",
      Rule.Target.Operand("OpAtomicXor", 5, "Value", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.ValueOf(Vec(TypeClass.Integer)),
        Predicate.AnyOf(Vec(
          Predicate.ComponentWidth(Vec(32L)),
          Predicate.HasCapability(Capability.Int64Atomics.toLong)
        ))
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section Validation Rules: \"Only 32-bit integer types are supported for the Result Type and/or type of Value.\""
    ),
    Rule(
      "OpAtomicXor.Value.OpenCL.Int64",
      Rule.Target.Operand("OpAtomicXor", 5, "Value", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.HasCapability(Capability.Int64Atomics.toLong),
        Predicate.Implies(
          Predicate.ValueOf(Vec(TypeClass.Integer)),
          Predicate.AnyOf(Vec(Predicate.ComponentWidth(Vec(32L)), Predicate.ComponentWidth(Vec(64L))))
        )
      ),
      Environments.of(Validation.Environment.OpenCLCompute, Validation.Environment.OpenCLLibrary),
      "OpenCL SPIR-V Environment Specification v3.1.2, section cl_khr_int64_base_atomics and cl_khr_int64_extended_atomics: \"When the Int64Atomics capability is declared, 64-bit integer types are valid for the Result Type and type of Value for all Atomic Instructions.\""
    )
  )

  private def extendedGlsl: Vec[Rule] = Vec(
    Rule(
      "GLSL.std.450.FAbs.x.Component",
      Rule.Target.ExtInst("GLSL.std.450", "FAbs", 0, "x", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "GLSL.std.450, FAbs: \"The operand x must be a scalar or vector whose component type is floating-point.\""
    ),
    Rule(
      "GLSL.std.450.FAbs.x.SameType",
      Rule.Target.ExtInst("GLSL.std.450", "FAbs", 0, "x", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "GLSL.std.450, FAbs: \"Result Type and the type of x must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.SAbs.ResultType.Integer",
      Rule.Target.ExtInst("GLSL.std.450", "SAbs", -1, "Result Type", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "GLSL.std.450, SAbs: \"Result Type and the type of x must both be integer scalar or integer vector types.\""
    ),
    Rule(
      "GLSL.std.450.SAbs.x.Integer",
      Rule.Target.ExtInst("GLSL.std.450", "SAbs", 0, "x", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "GLSL.std.450, SAbs: \"Result Type and the type of x must both be integer scalar or integer vector types.\""
    ),
    Rule(
      "GLSL.std.450.SAbs.x.SameShape",
      Rule.Target.ExtInst("GLSL.std.450", "SAbs", 0, "x", OperandQuantifier.One),
      Predicate.SameShapeAsResult,
      Environments.All,
      "GLSL.std.450, SAbs: \"Result Type and operand types must have the same number of components with the same component width.\""
    ),
    Rule(
      "GLSL.std.450.Sqrt.x.Component",
      Rule.Target.ExtInst("GLSL.std.450", "Sqrt", 0, "x", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "GLSL.std.450, Sqrt: \"The operand x must be a scalar or vector whose component type is floating-point.\""
    ),
    Rule(
      "GLSL.std.450.Sqrt.x.SameType",
      Rule.Target.ExtInst("GLSL.std.450", "Sqrt", 0, "x", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "GLSL.std.450, Sqrt: \"Result Type and the type of x must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.PackSnorm4x8.v.Components",
      Rule.Target.ExtInst("GLSL.std.450", "PackSnorm4x8", 0, "v", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(4L), Vec(32L), -1L),
      Environments.All,
      "GLSL.std.450, PackSnorm4x8: \"The v operand must be a vector of 4 components whose type is a 32-bit floating-point.\""
    ),
    Rule(
      "GLSL.std.450.PackSnorm4x8.ResultType.ResultType",
      Rule.Target.ExtInst("GLSL.std.450", "PackSnorm4x8", -1, "Result Type", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "GLSL.std.450, PackSnorm4x8: \"Result Type must be a 32-bit integer type.\""
    ),
    Rule(
      "GLSL.std.450.UnpackDouble2x32.ResultType.ResultType",
      Rule.Target.ExtInst("GLSL.std.450", "UnpackDouble2x32", -1, "Result Type", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(2L), Vec(32L), -1L),
      Environments.All,
      "GLSL.std.450, UnpackDouble2x32: \"Result Type must be a vector of 2 components whose type is a 32-bit integer.\""
    ),
    Rule(
      "GLSL.std.450.FClamp.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "FClamp", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, FClamp: \"The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.FClamp.minVal.Type",
      Rule.Target.ExtInst("GLSL.std.450", "FClamp", 1, "minVal", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, FClamp: \"The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.FClamp.maxVal.Type",
      Rule.Target.ExtInst("GLSL.std.450", "FClamp", 2, "maxVal", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, FClamp: \"The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Step.edge.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Step", 0, "edge", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, Step: \"The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Step.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Step", 1, "x", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, Step: \"The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.\""
    )
  )

  private def extendedGlslOperands_0: Vec[Rule] = Vec(
    Rule(
      "GLSL.std.450.Round.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Round", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, Round: \"The operand x must be a scalar or vector whose component type is floating-point. Result Type and the type of x must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.RoundEven.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "RoundEven", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, RoundEven: \"The operand x must be a scalar or vector whose component type is floating-point. Result Type and the type of x must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Trunc.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Trunc", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, Trunc: \"The operand x must be a scalar or vector whose component type is floating-point. Result Type and the type of x must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.FSign.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "FSign", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, FSign: \"The operand x must be a scalar or vector whose component type is floating-point. Result Type and the type of x must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Floor.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Floor", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, Floor: \"The operand x must be a scalar or vector whose component type is floating-point. Result Type and the type of x must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Ceil.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Ceil", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, Ceil: \"The operand x must be a scalar or vector whose component type is floating-point. Result Type and the type of x must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Fract.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Fract", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, Fract: \"The operand x must be a scalar or vector whose component type is floating-point. Result Type and the type of x must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.InverseSqrt.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "InverseSqrt", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, InverseSqrt: \"The operand x must be a scalar or vector whose component type is floating-point. Result Type and the type of x must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Normalize.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Normalize", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, Normalize: \"The operand x must be a scalar or vector whose component type is floating-point. Result Type and the type of x must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Radians.degrees.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Radians", 0, "degrees", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L, 32L), -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "GLSL.std.450, Radians: \"The operand degrees must be a scalar or vector whose component type is 16-bit or 32-bit floating-point. Result Type and the type of degrees must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Degrees.radians.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Degrees", 0, "radians", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L, 32L), -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "GLSL.std.450, Degrees: \"The operand radians must be a scalar or vector whose component type is 16-bit or 32-bit floating-point. Result Type and the type of radians must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Sin.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Sin", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L, 32L), -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "GLSL.std.450, Sin: \"The operand x must be a scalar or vector whose component type is 16-bit or 32-bit floating-point. Result Type and the type of x must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Cos.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Cos", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L, 32L), -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "GLSL.std.450, Cos: \"The operand x must be a scalar or vector whose component type is 16-bit or 32-bit floating-point. Result Type and the type of x must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Tan.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Tan", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L, 32L), -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "GLSL.std.450, Tan: \"The operand x must be a scalar or vector whose component type is 16-bit or 32-bit floating-point. Result Type and the type of x must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Asin.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Asin", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L, 32L), -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "GLSL.std.450, Asin: \"The operand x must be a scalar or vector whose component type is 16-bit or 32-bit floating-point. Result Type and the type of x must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Acos.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Acos", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L, 32L), -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "GLSL.std.450, Acos: \"The operand x must be a scalar or vector whose component type is 16-bit or 32-bit floating-point. Result Type and the type of x must be the same type.\""
    )
  )

  private def extendedGlslOperands_1: Vec[Rule] = Vec(
    Rule(
      "GLSL.std.450.Atan.y_over_x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Atan", 0, "y_over_x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L, 32L), -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "GLSL.std.450, Atan: \"The operand y_over_x must be a scalar or vector whose component type is 16-bit or 32-bit floating-point. Result Type and the type of y_over_x must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Sinh.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Sinh", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L, 32L), -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "GLSL.std.450, Sinh: \"The operand x must be a scalar or vector whose component type is 16-bit or 32-bit floating-point. Result Type and the type of x must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Cosh.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Cosh", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L, 32L), -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "GLSL.std.450, Cosh: \"The operand x must be a scalar or vector whose component type is 16-bit or 32-bit floating-point. Result Type and the type of x must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Tanh.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Tanh", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L, 32L), -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "GLSL.std.450, Tanh: \"The operand x must be a scalar or vector whose component type is 16-bit or 32-bit floating-point. Result Type and the type of x must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Asinh.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Asinh", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L, 32L), -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "GLSL.std.450, Asinh: \"The operand x must be a scalar or vector whose component type is 16-bit or 32-bit floating-point. Result Type and the type of x must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Acosh.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Acosh", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L, 32L), -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "GLSL.std.450, Acosh: \"The operand x must be a scalar or vector whose component type is 16-bit or 32-bit floating-point. Result Type and the type of x must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Atanh.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Atanh", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L, 32L), -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "GLSL.std.450, Atanh: \"The operand x must be a scalar or vector whose component type is 16-bit or 32-bit floating-point. Result Type and the type of x must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Exp.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Exp", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L, 32L), -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "GLSL.std.450, Exp: \"The operand x must be a scalar or vector whose component type is 16-bit or 32-bit floating-point. Result Type and the type of x must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Log.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Log", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L, 32L), -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "GLSL.std.450, Log: \"The operand x must be a scalar or vector whose component type is 16-bit or 32-bit floating-point. Result Type and the type of x must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Exp2.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Exp2", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L, 32L), -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "GLSL.std.450, Exp2: \"The operand x must be a scalar or vector whose component type is 16-bit or 32-bit floating-point. Result Type and the type of x must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Log2.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Log2", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L, 32L), -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "GLSL.std.450, Log2: \"The operand x must be a scalar or vector whose component type is 16-bit or 32-bit floating-point. Result Type and the type of x must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Atan2.y.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Atan2", 0, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L, 32L), -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "GLSL.std.450, Atan2: \"The operand x and y must be a scalar or vector whose component type is 16-bit or 32-bit floating-point. Result Type and the type of all operands must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Atan2.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Atan2", 1, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L, 32L), -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "GLSL.std.450, Atan2: \"The operand x and y must be a scalar or vector whose component type is 16-bit or 32-bit floating-point. Result Type and the type of all operands must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Pow.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Pow", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L, 32L), -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "GLSL.std.450, Pow: \"The operand x and y must be a scalar or vector whose component type is 16-bit or 32-bit floating-point. Result Type and the type of all operands must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Pow.y.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Pow", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec(16L, 32L), -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "GLSL.std.450, Pow: \"The operand x and y must be a scalar or vector whose component type is 16-bit or 32-bit floating-point. Result Type and the type of all operands must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.FMin.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "FMin", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, FMin: \"The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.\""
    )
  )

  private def extendedGlslOperands_2: Vec[Rule] = Vec(
    Rule(
      "GLSL.std.450.FMin.y.Type",
      Rule.Target.ExtInst("GLSL.std.450", "FMin", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, FMin: \"The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.FMax.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "FMax", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, FMax: \"The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.FMax.y.Type",
      Rule.Target.ExtInst("GLSL.std.450", "FMax", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, FMax: \"The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.NMin.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "NMin", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, NMin: \"The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.NMin.y.Type",
      Rule.Target.ExtInst("GLSL.std.450", "NMin", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, NMin: \"The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.NMax.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "NMax", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, NMax: \"The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.NMax.y.Type",
      Rule.Target.ExtInst("GLSL.std.450", "NMax", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, NMax: \"The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.FMix.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "FMix", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, FMix: \"The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.FMix.y.Type",
      Rule.Target.ExtInst("GLSL.std.450", "FMix", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, FMix: \"The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.FMix.a.Type",
      Rule.Target.ExtInst("GLSL.std.450", "FMix", 2, "a", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, FMix: \"The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.SmoothStep.edge0.Type",
      Rule.Target.ExtInst("GLSL.std.450", "SmoothStep", 0, "edge0", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, SmoothStep: \"The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.SmoothStep.edge1.Type",
      Rule.Target.ExtInst("GLSL.std.450", "SmoothStep", 1, "edge1", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, SmoothStep: \"The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.SmoothStep.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "SmoothStep", 2, "x", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, SmoothStep: \"The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Fma.a.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Fma", 0, "a", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, Fma: \"The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Fma.b.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Fma", 1, "b", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, Fma: \"The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Fma.c.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Fma", 2, "c", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, Fma: \"The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.\""
    )
  )

  private def extendedGlslOperands_3: Vec[Rule] = Vec(
    Rule(
      "GLSL.std.450.NClamp.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "NClamp", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, NClamp: \"The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.NClamp.minVal.Type",
      Rule.Target.ExtInst("GLSL.std.450", "NClamp", 1, "minVal", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, NClamp: \"The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.NClamp.maxVal.Type",
      Rule.Target.ExtInst("GLSL.std.450", "NClamp", 2, "maxVal", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, NClamp: \"The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Reflect.I.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Reflect", 0, "I", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, Reflect: \"The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Reflect.N.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Reflect", 1, "N", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, Reflect: \"The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.FaceForward.N.Type",
      Rule.Target.ExtInst("GLSL.std.450", "FaceForward", 0, "N", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, FaceForward: \"The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.FaceForward.I.Type",
      Rule.Target.ExtInst("GLSL.std.450", "FaceForward", 1, "I", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, FaceForward: \"The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.FaceForward.Nref.Type",
      Rule.Target.ExtInst("GLSL.std.450", "FaceForward", 2, "Nref", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, FaceForward: \"The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Cross.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Cross", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec(3L), Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, Cross: \"All the operands must be vectors of 3 components of a floating-point type. Result Type and the type of all operands must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Cross.y.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Cross", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec(3L), Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "GLSL.std.450, Cross: \"All the operands must be vectors of 3 components of a floating-point type. Result Type and the type of all operands must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Refract.I.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Refract", 0, "I", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "GLSL.std.450, Refract: \"The type of I and N must be a scalar or vector with a floating-point component type.\""
    ),
    Rule(
      "GLSL.std.450.Refract.N.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Refract", 1, "N", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "GLSL.std.450, Refract: \"The type of I and N must be a scalar or vector with a floating-point component type.\""
    ),
    Rule(
      "GLSL.std.450.Refract.eta.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Refract", 2, "eta", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "GLSL.std.450, Refract: \"The type of eta must be a floating-point scalar.\""
    ),
    Rule(
      "GLSL.std.450.Refract.ResultType.ComponentI",
      Rule.Target.ExtInst("GLSL.std.450", "Refract", -1, "Result Type", OperandQuantifier.One),
      Predicate.Relates(TypeRef.ResultScalar, TypeRef.OperandScalar(4), TypeAspect.Type, true),
      Environments.All,
      "GLSL.std.450, Refract: \"Result Type, the type of I, the type of N, and the type of eta must all have the same component type.\""
    ),
    Rule(
      "GLSL.std.450.Refract.ResultType.ComponentN",
      Rule.Target.ExtInst("GLSL.std.450", "Refract", -1, "Result Type", OperandQuantifier.One),
      Predicate.Relates(TypeRef.ResultScalar, TypeRef.OperandScalar(5), TypeAspect.Type, true),
      Environments.All,
      "GLSL.std.450, Refract: \"Result Type, the type of I, the type of N, and the type of eta must all have the same component type.\""
    ),
    Rule(
      "GLSL.std.450.Refract.ResultType.Componenteta",
      Rule.Target.ExtInst("GLSL.std.450", "Refract", -1, "Result Type", OperandQuantifier.One),
      Predicate.Relates(TypeRef.ResultScalar, TypeRef.OperandScalar(6), TypeAspect.Type, true),
      Environments.All,
      "GLSL.std.450, Refract: \"Result Type, the type of I, the type of N, and the type of eta must all have the same component type.\""
    )
  )

  private def extendedGlslOperands_4: Vec[Rule] = Vec(
    Rule(
      "GLSL.std.450.Length.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Length", 0, "x", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "GLSL.std.450, Length: \"The operand x must be a scalar or vector whose component type is floating-point.\""
    ),
    Rule(
      "GLSL.std.450.Length.ResultType.Scalar",
      Rule.Target.ExtInst("GLSL.std.450", "Length", -1, "Result Type", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Result, TypeRef.OperandScalar(4), TypeAspect.Type, true),
      Environments.All,
      "GLSL.std.450, Length: \"Result Type must be a scalar of the same type as the component type of x.\""
    ),
    Rule(
      "GLSL.std.450.Distance.p0.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Distance", 0, "p0", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "GLSL.std.450, Distance: \"The operands must all be a scalar or vector whose component type is floating-point.\""
    ),
    Rule(
      "GLSL.std.450.Distance.p1.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Distance", 1, "p1", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "GLSL.std.450, Distance: \"The operands must all be a scalar or vector whose component type is floating-point.\""
    ),
    Rule(
      "GLSL.std.450.Distance.ResultType.Scalarp0",
      Rule.Target.ExtInst("GLSL.std.450", "Distance", -1, "Result Type", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Result, TypeRef.OperandScalar(4), TypeAspect.Type, true),
      Environments.All,
      "GLSL.std.450, Distance: \"Result Type must be a scalar of the same type as the component type of the operands.\""
    ),
    Rule(
      "GLSL.std.450.Distance.ResultType.Scalarp1",
      Rule.Target.ExtInst("GLSL.std.450", "Distance", -1, "Result Type", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Result, TypeRef.OperandScalar(5), TypeAspect.Type, true),
      Environments.All,
      "GLSL.std.450, Distance: \"Result Type must be a scalar of the same type as the component type of the operands.\""
    ),
    Rule(
      "GLSL.std.450.Determinant.x.Matrix",
      Rule.Target.ExtInst("GLSL.std.450", "Determinant", 0, "x", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Matrix)),
      Environments.All,
      "GLSL.std.450, Determinant: \"The operand x must be a square matrix.\""
    ),
    Rule(
      "GLSL.std.450.Determinant.x.Square",
      Rule.Target.ExtInst("GLSL.std.450", "Determinant", 0, "x", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.ValueOf(Vec(TypeClass.Matrix)),
        Predicate.Relates(TypeRef.Operand(4), TypeRef.OperandComponent(4), TypeAspect.ComponentCount, true)
      ),
      Environments.All,
      "GLSL.std.450, Determinant: \"The operand x must be a square matrix.\""
    ),
    Rule(
      "GLSL.std.450.Determinant.ResultType.Component",
      Rule.Target.ExtInst("GLSL.std.450", "Determinant", -1, "Result Type", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Result, TypeRef.OperandScalar(4), TypeAspect.Type, true),
      Environments.All,
      "GLSL.std.450, Determinant: \"Result Type must be the same type as the component type in the columns of x.\""
    ),
    Rule(
      "GLSL.std.450.MatrixInverse.x.Matrix",
      Rule.Target.ExtInst("GLSL.std.450", "MatrixInverse", 0, "x", OperandQuantifier.One),
      Predicate.ValueOf(Vec(TypeClass.Matrix)),
      Environments.All,
      "GLSL.std.450, MatrixInverse: \"The operand x must be a square matrix.\""
    ),
    Rule(
      "GLSL.std.450.MatrixInverse.x.Square",
      Rule.Target.ExtInst("GLSL.std.450", "MatrixInverse", 0, "x", OperandQuantifier.One),
      Predicate.Implies(
        Predicate.ValueOf(Vec(TypeClass.Matrix)),
        Predicate.Relates(TypeRef.Operand(4), TypeRef.OperandComponent(4), TypeAspect.ComponentCount, true)
      ),
      Environments.All,
      "GLSL.std.450, MatrixInverse: \"The operand x must be a square matrix.\""
    ),
    Rule(
      "GLSL.std.450.MatrixInverse.x.SameType",
      Rule.Target.ExtInst("GLSL.std.450", "MatrixInverse", 0, "x", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "GLSL.std.450, MatrixInverse: \"Result Type and the type of x must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Modf.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Modf", 0, "x", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "GLSL.std.450, Modf: \"The operand x must be a scalar or vector whose component type is floating-point.\""
    ),
    Rule(
      "GLSL.std.450.Modf.i.Pointer",
      Rule.Target.ExtInst("GLSL.std.450", "Modf", 1, "i", OperandQuantifier.One),
      Predicate.Pointer(Vec.empty, Vec.empty),
      Environments.All,
      "GLSL.std.450, Modf: \"The operand i must have a pointer type.\""
    ),
    Rule(
      "GLSL.std.450.Modf.ResultType.SameX",
      Rule.Target.ExtInst("GLSL.std.450", "Modf", -1, "Result Type", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Result, TypeRef.Operand(4), TypeAspect.Type, true),
      Environments.All,
      "GLSL.std.450, Modf: \"Result Type, the type of x, and the type i points to must all be the same type and have a floating-point component type.\""
    ),
    Rule(
      "GLSL.std.450.Modf.ResultType.SamePointee",
      Rule.Target.ExtInst("GLSL.std.450", "Modf", -1, "Result Type", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Result, TypeRef.OperandPointee(5), TypeAspect.Type, true),
      Environments.All,
      "GLSL.std.450, Modf: \"Result Type, the type of x, and the type i points to must all be the same type and have a floating-point component type.\""
    )
  )

  private def extendedGlslOperands_5: Vec[Rule] = Vec(
    Rule(
      "GLSL.std.450.Modf.ResultType.Component",
      Rule.Target.ExtInst("GLSL.std.450", "Modf", -1, "Result Type", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "GLSL.std.450, Modf: \"Result Type, the type of x, and the type i points to must all be the same type and have a floating-point component type.\""
    ),
    Rule(
      "GLSL.std.450.ModfStruct.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "ModfStruct", 0, "x", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "GLSL.std.450, ModfStruct: \"The operand x must be a scalar or vector whose component type is floating-point.\""
    ),
    Rule(
      "GLSL.std.450.ModfStruct.ResultType.Struct",
      Rule.Target.ExtInst("GLSL.std.450", "ModfStruct", -1, "Result Type", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.StructOf(2L, TypeClass.OneOf(Vec(TypeClass.Scalar, TypeClass.Vector))))),
      Environments.All,
      "GLSL.std.450, ModfStruct: \"Result Type must be an OpTypeStruct with two members.\""
    ),
    Rule(
      "GLSL.std.450.ModfStruct.ResultType.Member0",
      Rule.Target.ExtInst("GLSL.std.450", "ModfStruct", -1, "Result Type", OperandQuantifier.One),
      Predicate.Relates(TypeRef.ResultStructMember(0), TypeRef.Operand(4), TypeAspect.Type, true),
      Environments.All,
      "GLSL.std.450, ModfStruct: \"The two members of the returned struct and x must all be the same type.\""
    ),
    Rule(
      "GLSL.std.450.ModfStruct.ResultType.Member1",
      Rule.Target.ExtInst("GLSL.std.450", "ModfStruct", -1, "Result Type", OperandQuantifier.One),
      Predicate.Relates(TypeRef.ResultStructMember(1), TypeRef.Operand(4), TypeAspect.Type, true),
      Environments.All,
      "GLSL.std.450, ModfStruct: \"The two members of the returned struct and x must all be the same type.\""
    ),
    Rule(
      "GLSL.std.450.Frexp.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Frexp", 0, "x", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "GLSL.std.450, Frexp: \"The operand x must be a scalar or vector whose component type is floating-point.\""
    ),
    Rule(
      "GLSL.std.450.Frexp.exp.Pointer",
      Rule.Target.ExtInst("GLSL.std.450", "Frexp", 1, "exp", OperandQuantifier.One),
      Predicate.Pointer(Vec.empty, Vec.empty),
      Environments.All,
      "GLSL.std.450, Frexp: \"The exp operand must be a pointer to a scalar or vector with integer component type, with 32-bit component width.\""
    ),
    Rule(
      "GLSL.std.450.Frexp.exp.Integer",
      Rule.Target.ExtInst("GLSL.std.450", "Frexp", 1, "exp", OperandQuantifier.One),
      Predicate.TypeShape(TypeRef.OperandPointee(5), Vec(TypeClass.Integer), Vec.empty, Vec(32L), -1L),
      Environments.All,
      "GLSL.std.450, Frexp: \"The exp operand must be a pointer to a scalar or vector with integer component type, with 32-bit component width.\""
    ),
    Rule(
      "GLSL.std.450.Frexp.exp.Components",
      Rule.Target.ExtInst("GLSL.std.450", "Frexp", 1, "exp", OperandQuantifier.One),
      Predicate.Relates(TypeRef.OperandPointee(5), TypeRef.Operand(4), TypeAspect.ComponentCount, true),
      Environments.All,
      "GLSL.std.450, Frexp: \"The number of components in x and what exp points to must be the same.\""
    ),
    Rule(
      "GLSL.std.450.Frexp.ResultType.SameType",
      Rule.Target.ExtInst("GLSL.std.450", "Frexp", -1, "Result Type", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Result, TypeRef.Operand(4), TypeAspect.Type, true),
      Environments.All,
      "GLSL.std.450, Frexp: \"Result Type must be the same type as the type of x.\""
    ),
    Rule(
      "GLSL.std.450.FrexpStruct.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "FrexpStruct", 0, "x", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "GLSL.std.450, FrexpStruct: \"The operand x must be a scalar or vector whose component type is floating-point.\""
    ),
    Rule(
      "GLSL.std.450.FrexpStruct.ResultType.Struct",
      Rule.Target.ExtInst("GLSL.std.450", "FrexpStruct", -1, "Result Type", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.StructOf(2L, TypeClass.OneOf(Vec(TypeClass.Scalar, TypeClass.Vector))))),
      Environments.All,
      "GLSL.std.450, FrexpStruct: \"Result Type must be an OpTypeStruct with two members.\""
    ),
    Rule(
      "GLSL.std.450.FrexpStruct.ResultType.Member0",
      Rule.Target.ExtInst("GLSL.std.450", "FrexpStruct", -1, "Result Type", OperandQuantifier.One),
      Predicate.Relates(TypeRef.ResultStructMember(0), TypeRef.Operand(4), TypeAspect.Type, true),
      Environments.All,
      "GLSL.std.450, FrexpStruct: \"Member 0 must have the same type as the type of x.\""
    ),
    Rule(
      "GLSL.std.450.FrexpStruct.ResultType.Member1",
      Rule.Target.ExtInst("GLSL.std.450", "FrexpStruct", -1, "Result Type", OperandQuantifier.One),
      Predicate.TypeShape(TypeRef.ResultStructMember(1), Vec(TypeClass.Integer), Vec.empty, Vec(32L), -1L),
      Environments.All,
      "GLSL.std.450, FrexpStruct: \"Member 1 must be a scalar or vector with integer component type, with 32-bit component width.\""
    ),
    Rule(
      "GLSL.std.450.FrexpStruct.ResultType.Components",
      Rule.Target.ExtInst("GLSL.std.450", "FrexpStruct", -1, "Result Type", OperandQuantifier.One),
      Predicate.Relates(TypeRef.ResultStructMember(1), TypeRef.Operand(4), TypeAspect.ComponentCount, true),
      Environments.All,
      "GLSL.std.450, FrexpStruct: \"These two members and x must have the same number of components.\""
    ),
    Rule(
      "GLSL.std.450.Ldexp.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Ldexp", 0, "x", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "GLSL.std.450, Ldexp: \"The operand x must be a scalar or vector whose component type is floating-point.\""
    )
  )

  private def extendedGlslOperands_6: Vec[Rule] = Vec(
    Rule(
      "GLSL.std.450.Ldexp.exp.Type",
      Rule.Target.ExtInst("GLSL.std.450", "Ldexp", 1, "exp", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "GLSL.std.450, Ldexp: \"The exp operand must be a scalar or vector with integer component type.\""
    ),
    Rule(
      "GLSL.std.450.Ldexp.exp.Components",
      Rule.Target.ExtInst("GLSL.std.450", "Ldexp", 1, "exp", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(5), TypeRef.Operand(4), TypeAspect.ComponentCount, true),
      Environments.All,
      "GLSL.std.450, Ldexp: \"The number of components in x and exp must be the same.\""
    ),
    Rule(
      "GLSL.std.450.Ldexp.ResultType.SameType",
      Rule.Target.ExtInst("GLSL.std.450", "Ldexp", -1, "Result Type", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Result, TypeRef.Operand(4), TypeAspect.Type, true),
      Environments.All,
      "GLSL.std.450, Ldexp: \"Result Type must be the same type as the type of x.\""
    ),
    Rule(
      "GLSL.std.450.PackUnorm4x8.v.Type",
      Rule.Target.ExtInst("GLSL.std.450", "PackUnorm4x8", 0, "v", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(4L), Vec(32L), -1L),
      Environments.All,
      "GLSL.std.450, PackUnorm4x8: \"The v operand must be a vector of 4 components whose type is a 32-bit floating-point.\""
    ),
    Rule(
      "GLSL.std.450.PackUnorm4x8.ResultType.ResultType",
      Rule.Target.ExtInst("GLSL.std.450", "PackUnorm4x8", -1, "Result Type", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "GLSL.std.450, PackUnorm4x8: \"Result Type must be a 32-bit integer type.\""
    ),
    Rule(
      "GLSL.std.450.PackSnorm2x16.v.Type",
      Rule.Target.ExtInst("GLSL.std.450", "PackSnorm2x16", 0, "v", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(2L), Vec(32L), -1L),
      Environments.All,
      "GLSL.std.450, PackSnorm2x16: \"The v operand must be a vector of 2 components whose type is a 32-bit floating-point.\""
    ),
    Rule(
      "GLSL.std.450.PackSnorm2x16.ResultType.ResultType",
      Rule.Target.ExtInst("GLSL.std.450", "PackSnorm2x16", -1, "Result Type", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "GLSL.std.450, PackSnorm2x16: \"Result Type must be a 32-bit integer type.\""
    ),
    Rule(
      "GLSL.std.450.PackUnorm2x16.v.Type",
      Rule.Target.ExtInst("GLSL.std.450", "PackUnorm2x16", 0, "v", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(2L), Vec(32L), -1L),
      Environments.All,
      "GLSL.std.450, PackUnorm2x16: \"The v operand must be a vector of 2 components whose type is a 32-bit floating-point.\""
    ),
    Rule(
      "GLSL.std.450.PackUnorm2x16.ResultType.ResultType",
      Rule.Target.ExtInst("GLSL.std.450", "PackUnorm2x16", -1, "Result Type", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "GLSL.std.450, PackUnorm2x16: \"Result Type must be a 32-bit integer type.\""
    ),
    Rule(
      "GLSL.std.450.PackHalf2x16.v.Type",
      Rule.Target.ExtInst("GLSL.std.450", "PackHalf2x16", 0, "v", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(2L), Vec(32L), -1L),
      Environments.All,
      "GLSL.std.450, PackHalf2x16: \"The v operand must be a vector of 2 components whose type is a 32-bit floating-point.\""
    ),
    Rule(
      "GLSL.std.450.PackHalf2x16.ResultType.ResultType",
      Rule.Target.ExtInst("GLSL.std.450", "PackHalf2x16", -1, "Result Type", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "GLSL.std.450, PackHalf2x16: \"Result Type must be a 32-bit integer type.\""
    ),
    Rule(
      "GLSL.std.450.PackDouble2x32.v.Type",
      Rule.Target.ExtInst("GLSL.std.450", "PackDouble2x32", 0, "v", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(2L), Vec(32L), -1L),
      Environments.All,
      "GLSL.std.450, PackDouble2x32: \"The v operand must be a vector of 2 components whose type is a 32-bit integer.\""
    ),
    Rule(
      "GLSL.std.450.PackDouble2x32.ResultType.ResultType",
      Rule.Target.ExtInst("GLSL.std.450", "PackDouble2x32", -1, "Result Type", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(1L), Vec(64L), -1L),
      Environments.All,
      "GLSL.std.450, PackDouble2x32: \"Result Type must be a 64-bit floating-point scalar.\""
    ),
    Rule(
      "GLSL.std.450.UnpackSnorm2x16.p.Type",
      Rule.Target.ExtInst("GLSL.std.450", "UnpackSnorm2x16", 0, "p", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "GLSL.std.450, UnpackSnorm2x16: \"The p operand must be a scalar with 32-bit integer type.\""
    ),
    Rule(
      "GLSL.std.450.UnpackSnorm2x16.ResultType.ResultType",
      Rule.Target.ExtInst("GLSL.std.450", "UnpackSnorm2x16", -1, "Result Type", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(2L), Vec(32L), -1L),
      Environments.All,
      "GLSL.std.450, UnpackSnorm2x16: \"Result Type must be a vector of 2 components whose type is 32-bit floating point.\""
    ),
    Rule(
      "GLSL.std.450.UnpackUnorm2x16.p.Type",
      Rule.Target.ExtInst("GLSL.std.450", "UnpackUnorm2x16", 0, "p", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "GLSL.std.450, UnpackUnorm2x16: \"The p operand must be a scalar with 32-bit integer type.\""
    )
  )

  private def extendedGlslOperands_7: Vec[Rule] = Vec(
    Rule(
      "GLSL.std.450.UnpackUnorm2x16.ResultType.ResultType",
      Rule.Target.ExtInst("GLSL.std.450", "UnpackUnorm2x16", -1, "Result Type", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(2L), Vec(32L), -1L),
      Environments.All,
      "GLSL.std.450, UnpackUnorm2x16: \"Result Type must be a vector of 2 components whose type is 32-bit floating point.\""
    ),
    Rule(
      "GLSL.std.450.UnpackHalf2x16.v.Type",
      Rule.Target.ExtInst("GLSL.std.450", "UnpackHalf2x16", 0, "v", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "GLSL.std.450, UnpackHalf2x16: \"The v operand must be a scalar with 32-bit integer type.\""
    ),
    Rule(
      "GLSL.std.450.UnpackHalf2x16.ResultType.ResultType",
      Rule.Target.ExtInst("GLSL.std.450", "UnpackHalf2x16", -1, "Result Type", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(2L), Vec(32L), -1L),
      Environments.All,
      "GLSL.std.450, UnpackHalf2x16: \"Result Type must be a vector of 2 components whose type is 32-bit floating point.\""
    ),
    Rule(
      "GLSL.std.450.UnpackSnorm4x8.p.Type",
      Rule.Target.ExtInst("GLSL.std.450", "UnpackSnorm4x8", 0, "p", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "GLSL.std.450, UnpackSnorm4x8: \"The p operand must be a scalar with 32-bit integer type.\""
    ),
    Rule(
      "GLSL.std.450.UnpackSnorm4x8.ResultType.ResultType",
      Rule.Target.ExtInst("GLSL.std.450", "UnpackSnorm4x8", -1, "Result Type", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(4L), Vec(32L), -1L),
      Environments.All,
      "GLSL.std.450, UnpackSnorm4x8: \"Result Type must be a vector of 4 components whose type is 32-bit floating point.\""
    ),
    Rule(
      "GLSL.std.450.UnpackUnorm4x8.p.Type",
      Rule.Target.ExtInst("GLSL.std.450", "UnpackUnorm4x8", 0, "p", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "GLSL.std.450, UnpackUnorm4x8: \"The p operand must be a scalar with 32-bit integer type.\""
    ),
    Rule(
      "GLSL.std.450.UnpackUnorm4x8.ResultType.ResultType",
      Rule.Target.ExtInst("GLSL.std.450", "UnpackUnorm4x8", -1, "Result Type", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(4L), Vec(32L), -1L),
      Environments.All,
      "GLSL.std.450, UnpackUnorm4x8: \"Result Type must be a vector of 4 components whose type is 32-bit floating point.\""
    ),
    Rule(
      "GLSL.std.450.UnpackDouble2x32.v.Type",
      Rule.Target.ExtInst("GLSL.std.450", "UnpackDouble2x32", 0, "v", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(1L), Vec(64L), -1L),
      Environments.All,
      "GLSL.std.450, UnpackDouble2x32: \"The v operand must be a scalar whose type is 64-bit floating point.\""
    ),
    Rule(
      "GLSL.std.450.SSign.ResultType.Integer",
      Rule.Target.ExtInst("GLSL.std.450", "SSign", -1, "Result Type", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "GLSL.std.450, SSign: \"Result Type and the type of x must both be integer scalar or integer vector types. Result Type and operand types must have the same number of components with the same component width.\""
    ),
    Rule(
      "GLSL.std.450.SSign.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "SSign", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
        Predicate.SameShapeAsResult
      )),
      Environments.All,
      "GLSL.std.450, SSign: \"Result Type and the type of x must both be integer scalar or integer vector types. Result Type and operand types must have the same number of components with the same component width.\""
    ),
    Rule(
      "GLSL.std.450.FindILsb.ResultType.Integer",
      Rule.Target.ExtInst("GLSL.std.450", "FindILsb", -1, "Result Type", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "GLSL.std.450, FindILsb: \"Result Type and the type of Value must both be integer scalar or integer vector types. Result Type and operand types must have the same number of components with the same component width.\""
    ),
    Rule(
      "GLSL.std.450.FindILsb.Value.Type",
      Rule.Target.ExtInst("GLSL.std.450", "FindILsb", 0, "Value", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
        Predicate.SameShapeAsResult
      )),
      Environments.All,
      "GLSL.std.450, FindILsb: \"Result Type and the type of Value must both be integer scalar or integer vector types. Result Type and operand types must have the same number of components with the same component width.\""
    ),
    Rule(
      "GLSL.std.450.FindSMsb.ResultType.Integer",
      Rule.Target.ExtInst("GLSL.std.450", "FindSMsb", -1, "Result Type", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "GLSL.std.450, FindSMsb: \"Result Type and the type of Value must both be integer scalar or integer vector types. Result Type and operand types must have the same number of components with the same component width.\""
    ),
    Rule(
      "GLSL.std.450.FindSMsb.Value.Type",
      Rule.Target.ExtInst("GLSL.std.450", "FindSMsb", 0, "Value", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
        Predicate.SameShapeAsResult
      )),
      Environments.All,
      "GLSL.std.450, FindSMsb: \"Result Type and the type of Value must both be integer scalar or integer vector types. Result Type and operand types must have the same number of components with the same component width.\""
    ),
    Rule(
      "GLSL.std.450.FindUMsb.ResultType.Integer",
      Rule.Target.ExtInst("GLSL.std.450", "FindUMsb", -1, "Result Type", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "GLSL.std.450, FindUMsb: \"Result Type and the type of Value must both be integer scalar or integer vector types. Result Type and operand types must have the same number of components with the same component width.\""
    ),
    Rule(
      "GLSL.std.450.FindUMsb.Value.Type",
      Rule.Target.ExtInst("GLSL.std.450", "FindUMsb", 0, "Value", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
        Predicate.SameShapeAsResult
      )),
      Environments.All,
      "GLSL.std.450, FindUMsb: \"Result Type and the type of Value must both be integer scalar or integer vector types. Result Type and operand types must have the same number of components with the same component width.\""
    )
  )

  private def extendedGlslOperands_8: Vec[Rule] = Vec(
    Rule(
      "GLSL.std.450.UMin.ResultType.Integer",
      Rule.Target.ExtInst("GLSL.std.450", "UMin", -1, "Result Type", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "GLSL.std.450, UMin: \"Result Type and the type of x and y must both be integer scalar or integer vector types. Result Type and operand types must have the same number of components with the same component width.\""
    ),
    Rule(
      "GLSL.std.450.UMin.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "UMin", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
        Predicate.SameShapeAsResult
      )),
      Environments.All,
      "GLSL.std.450, UMin: \"Result Type and the type of x and y must both be integer scalar or integer vector types. Result Type and operand types must have the same number of components with the same component width.\""
    ),
    Rule(
      "GLSL.std.450.UMin.y.Type",
      Rule.Target.ExtInst("GLSL.std.450", "UMin", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
        Predicate.SameShapeAsResult
      )),
      Environments.All,
      "GLSL.std.450, UMin: \"Result Type and the type of x and y must both be integer scalar or integer vector types. Result Type and operand types must have the same number of components with the same component width.\""
    ),
    Rule(
      "GLSL.std.450.SMin.ResultType.Integer",
      Rule.Target.ExtInst("GLSL.std.450", "SMin", -1, "Result Type", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "GLSL.std.450, SMin: \"Result Type and the type of x and y must both be integer scalar or integer vector types. Result Type and operand types must have the same number of components with the same component width.\""
    ),
    Rule(
      "GLSL.std.450.SMin.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "SMin", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
        Predicate.SameShapeAsResult
      )),
      Environments.All,
      "GLSL.std.450, SMin: \"Result Type and the type of x and y must both be integer scalar or integer vector types. Result Type and operand types must have the same number of components with the same component width.\""
    ),
    Rule(
      "GLSL.std.450.SMin.y.Type",
      Rule.Target.ExtInst("GLSL.std.450", "SMin", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
        Predicate.SameShapeAsResult
      )),
      Environments.All,
      "GLSL.std.450, SMin: \"Result Type and the type of x and y must both be integer scalar or integer vector types. Result Type and operand types must have the same number of components with the same component width.\""
    ),
    Rule(
      "GLSL.std.450.UMax.ResultType.Integer",
      Rule.Target.ExtInst("GLSL.std.450", "UMax", -1, "Result Type", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "GLSL.std.450, UMax: \"Result Type and the type of x and y must both be integer scalar or integer vector types. Result Type and operand types must have the same number of components with the same component width.\""
    ),
    Rule(
      "GLSL.std.450.UMax.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "UMax", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
        Predicate.SameShapeAsResult
      )),
      Environments.All,
      "GLSL.std.450, UMax: \"Result Type and the type of x and y must both be integer scalar or integer vector types. Result Type and operand types must have the same number of components with the same component width.\""
    ),
    Rule(
      "GLSL.std.450.UMax.y.Type",
      Rule.Target.ExtInst("GLSL.std.450", "UMax", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
        Predicate.SameShapeAsResult
      )),
      Environments.All,
      "GLSL.std.450, UMax: \"Result Type and the type of x and y must both be integer scalar or integer vector types. Result Type and operand types must have the same number of components with the same component width.\""
    ),
    Rule(
      "GLSL.std.450.SMax.ResultType.Integer",
      Rule.Target.ExtInst("GLSL.std.450", "SMax", -1, "Result Type", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "GLSL.std.450, SMax: \"Result Type and the type of x and y must both be integer scalar or integer vector types. Result Type and operand types must have the same number of components with the same component width.\""
    ),
    Rule(
      "GLSL.std.450.SMax.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "SMax", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
        Predicate.SameShapeAsResult
      )),
      Environments.All,
      "GLSL.std.450, SMax: \"Result Type and the type of x and y must both be integer scalar or integer vector types. Result Type and operand types must have the same number of components with the same component width.\""
    ),
    Rule(
      "GLSL.std.450.SMax.y.Type",
      Rule.Target.ExtInst("GLSL.std.450", "SMax", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
        Predicate.SameShapeAsResult
      )),
      Environments.All,
      "GLSL.std.450, SMax: \"Result Type and the type of x and y must both be integer scalar or integer vector types. Result Type and operand types must have the same number of components with the same component width.\""
    ),
    Rule(
      "GLSL.std.450.UClamp.ResultType.Integer",
      Rule.Target.ExtInst("GLSL.std.450", "UClamp", -1, "Result Type", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "GLSL.std.450, UClamp: \"Result Type and the type of the operands must both be integer scalar or integer vector types. Result Type and operand types must have the same number of components with the same component width.\""
    ),
    Rule(
      "GLSL.std.450.UClamp.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "UClamp", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
        Predicate.SameShapeAsResult
      )),
      Environments.All,
      "GLSL.std.450, UClamp: \"Result Type and the type of the operands must both be integer scalar or integer vector types. Result Type and operand types must have the same number of components with the same component width.\""
    ),
    Rule(
      "GLSL.std.450.UClamp.minVal.Type",
      Rule.Target.ExtInst("GLSL.std.450", "UClamp", 1, "minVal", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
        Predicate.SameShapeAsResult
      )),
      Environments.All,
      "GLSL.std.450, UClamp: \"Result Type and the type of the operands must both be integer scalar or integer vector types. Result Type and operand types must have the same number of components with the same component width.\""
    ),
    Rule(
      "GLSL.std.450.UClamp.maxVal.Type",
      Rule.Target.ExtInst("GLSL.std.450", "UClamp", 2, "maxVal", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
        Predicate.SameShapeAsResult
      )),
      Environments.All,
      "GLSL.std.450, UClamp: \"Result Type and the type of the operands must both be integer scalar or integer vector types. Result Type and operand types must have the same number of components with the same component width.\""
    )
  )

  private def extendedGlslOperands_9: Vec[Rule] = Vec(
    Rule(
      "GLSL.std.450.SClamp.ResultType.Integer",
      Rule.Target.ExtInst("GLSL.std.450", "SClamp", -1, "Result Type", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
      Environments.All,
      "GLSL.std.450, SClamp: \"Result Type and the type of the operands must both be integer scalar or integer vector types. Result Type and operand types must have the same number of components with the same component width.\""
    ),
    Rule(
      "GLSL.std.450.SClamp.x.Type",
      Rule.Target.ExtInst("GLSL.std.450", "SClamp", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
        Predicate.SameShapeAsResult
      )),
      Environments.All,
      "GLSL.std.450, SClamp: \"Result Type and the type of the operands must both be integer scalar or integer vector types. Result Type and operand types must have the same number of components with the same component width.\""
    ),
    Rule(
      "GLSL.std.450.SClamp.minVal.Type",
      Rule.Target.ExtInst("GLSL.std.450", "SClamp", 1, "minVal", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
        Predicate.SameShapeAsResult
      )),
      Environments.All,
      "GLSL.std.450, SClamp: \"Result Type and the type of the operands must both be integer scalar or integer vector types. Result Type and operand types must have the same number of components with the same component width.\""
    ),
    Rule(
      "GLSL.std.450.SClamp.maxVal.Type",
      Rule.Target.ExtInst("GLSL.std.450", "SClamp", 2, "maxVal", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec.empty, Vec.empty, -1L),
        Predicate.SameShapeAsResult
      )),
      Environments.All,
      "GLSL.std.450, SClamp: \"Result Type and the type of the operands must both be integer scalar or integer vector types. Result Type and operand types must have the same number of components with the same component width.\""
    ),
    Rule(
      "GLSL.std.450.InterpolateAtCentroid.interpolant.Storage",
      Rule.Target.ExtInst("GLSL.std.450", "InterpolateAtCentroid", 0, "interpolant", OperandQuantifier.One),
      Predicate.Pointer(Vec(1L), Vec.empty),
      Environments.All,
      "GLSL.std.450, InterpolateAtCentroid: \"The operand interpolant must be a pointer to the Input Storage Class.\""
    ),
    Rule(
      "GLSL.std.450.InterpolateAtCentroid.interpolant.Pointee",
      Rule.Target.ExtInst("GLSL.std.450", "InterpolateAtCentroid", 0, "interpolant", OperandQuantifier.One),
      Predicate.TypeShape(TypeRef.OperandPointee(4), Vec(TypeClass.Floating), Vec.empty, Vec(32L), -1L),
      Environments.All,
      "GLSL.std.450, InterpolateAtCentroid: \"The operand interpolant must be a pointer to a scalar or vector whose component type is 32-bit floating-point.\""
    ),
    Rule(
      "GLSL.std.450.InterpolateAtCentroid.ResultType.SameType",
      Rule.Target.ExtInst("GLSL.std.450", "InterpolateAtCentroid", -1, "Result Type", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.SameAsPointeeOf(4)),
      Environments.All,
      "GLSL.std.450, InterpolateAtCentroid: \"Result Type and the type that interpolant points to must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.InterpolateAtSample.interpolant.Storage",
      Rule.Target.ExtInst("GLSL.std.450", "InterpolateAtSample", 0, "interpolant", OperandQuantifier.One),
      Predicate.Pointer(Vec(1L), Vec.empty),
      Environments.All,
      "GLSL.std.450, InterpolateAtSample: \"The operand interpolant must be a pointer to the Input Storage Class.\""
    ),
    Rule(
      "GLSL.std.450.InterpolateAtSample.interpolant.Pointee",
      Rule.Target.ExtInst("GLSL.std.450", "InterpolateAtSample", 0, "interpolant", OperandQuantifier.One),
      Predicate.TypeShape(TypeRef.OperandPointee(4), Vec(TypeClass.Floating), Vec.empty, Vec(32L), -1L),
      Environments.All,
      "GLSL.std.450, InterpolateAtSample: \"The operand interpolant must be a pointer to a scalar or vector whose component type is 32-bit floating-point.\""
    ),
    Rule(
      "GLSL.std.450.InterpolateAtSample.ResultType.SameType",
      Rule.Target.ExtInst("GLSL.std.450", "InterpolateAtSample", -1, "Result Type", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.SameAsPointeeOf(4)),
      Environments.All,
      "GLSL.std.450, InterpolateAtSample: \"Result Type and the type that interpolant points to must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.InterpolateAtSample.sample.Type",
      Rule.Target.ExtInst("GLSL.std.450", "InterpolateAtSample", 1, "sample", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "GLSL.std.450, InterpolateAtSample: \"The sample operand must be a scalar 32-bit integer.\""
    ),
    Rule(
      "GLSL.std.450.InterpolateAtOffset.interpolant.Storage",
      Rule.Target.ExtInst("GLSL.std.450", "InterpolateAtOffset", 0, "interpolant", OperandQuantifier.One),
      Predicate.Pointer(Vec(1L), Vec.empty),
      Environments.All,
      "GLSL.std.450, InterpolateAtOffset: \"The operand interpolant must be a pointer to the Input Storage Class.\""
    ),
    Rule(
      "GLSL.std.450.InterpolateAtOffset.interpolant.Pointee",
      Rule.Target.ExtInst("GLSL.std.450", "InterpolateAtOffset", 0, "interpolant", OperandQuantifier.One),
      Predicate.TypeShape(TypeRef.OperandPointee(4), Vec(TypeClass.Floating), Vec.empty, Vec(32L), -1L),
      Environments.All,
      "GLSL.std.450, InterpolateAtOffset: \"The operand interpolant must be a pointer to a scalar or vector whose component type is 32-bit floating-point.\""
    ),
    Rule(
      "GLSL.std.450.InterpolateAtOffset.ResultType.SameType",
      Rule.Target.ExtInst("GLSL.std.450", "InterpolateAtOffset", -1, "Result Type", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.SameAsPointeeOf(4)),
      Environments.All,
      "GLSL.std.450, InterpolateAtOffset: \"Result Type and the type that interpolant points to must be the same type.\""
    ),
    Rule(
      "GLSL.std.450.InterpolateAtOffset.offset.Type",
      Rule.Target.ExtInst("GLSL.std.450", "InterpolateAtOffset", 1, "offset", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(2L), Vec(32L), -1L),
      Environments.All,
      "GLSL.std.450, InterpolateAtOffset: \"The offset operand must be a vector of 2 components of 32-bit floating-point type.\""
    )
  )

  private def extendedOpenCL_0: Vec[Rule] = Vec(
    Rule(
      "OpenCL.std.acos.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "acos", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, acos: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.acosh.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "acosh", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, acosh: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.acospi.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "acospi", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, acospi: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.asin.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "asin", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, asin: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.asinh.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "asinh", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, asinh: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.asinpi.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "asinpi", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, asinpi: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.atan.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "atan", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, atan: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.atanh.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "atanh", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, atanh: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.atanpi.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "atanpi", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, atanpi: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.cbrt.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "cbrt", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, cbrt: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.ceil.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "ceil", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, ceil: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.cos.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "cos", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, cos: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.cosh.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "cosh", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, cosh: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.cospi.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "cospi", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, cospi: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.erfc.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "erfc", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, erfc: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.erf.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "erf", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, erf: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    )
  )

  private def extendedOpenCL_1: Vec[Rule] = Vec(
    Rule(
      "OpenCL.std.exp.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "exp", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, exp: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.exp2.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "exp2", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, exp2: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.exp10.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "exp10", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, exp10: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.expm1.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "expm1", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, expm1: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.fabs.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "fabs", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, fabs: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.floor.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "floor", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, floor: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.lgamma.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "lgamma", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, lgamma: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.log.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "log", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, log: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.log2.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "log2", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, log2: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.log10.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "log10", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, log10: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.log1p.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "log1p", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, log1p: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.logb.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "logb", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, logb: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.rint.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "rint", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, rint: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.round.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "round", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, round: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.rsqrt.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "rsqrt", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, rsqrt: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.sin.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "sin", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, sin: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    )
  )

  private def extendedOpenCL_2: Vec[Rule] = Vec(
    Rule(
      "OpenCL.std.sinh.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "sinh", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, sinh: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.sinpi.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "sinpi", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, sinpi: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.sqrt.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "sqrt", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, sqrt: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.tan.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "tan", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, tan: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.tanh.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "tanh", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, tanh: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.tanpi.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "tanpi", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, tanpi: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.tgamma.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "tgamma", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, tgamma: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.trunc.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "trunc", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, trunc: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.sign.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "sign", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, sign: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.atan2.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "atan2", 0, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, atan2: \"Result Type, y and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.atan2.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "atan2", 1, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, atan2: \"Result Type, y and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.atan2pi.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "atan2pi", 0, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, atan2pi: \"Result Type, y and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.atan2pi.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "atan2pi", 1, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, atan2pi: \"Result Type, y and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.copysign.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "copysign", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, copysign: \"Result Type, x and y must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.copysign.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "copysign", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, copysign: \"Result Type, x and y must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.fdim.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "fdim", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, fdim: \"Result Type, x and y must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    )
  )

  private def extendedOpenCL_3: Vec[Rule] = Vec(
    Rule(
      "OpenCL.std.fdim.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "fdim", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, fdim: \"Result Type, x and y must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.fmax.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "fmax", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, fmax: \"Result Type, x and y must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.fmax.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "fmax", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, fmax: \"Result Type, x and y must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.fmin.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "fmin", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, fmin: \"Result Type, x and y must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.fmin.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "fmin", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, fmin: \"Result Type, x and y must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.fmod.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "fmod", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, fmod: \"Result Type, x and y must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.fmod.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "fmod", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, fmod: \"Result Type, x and y must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.hypot.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "hypot", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, hypot: \"Result Type, x and y must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.hypot.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "hypot", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, hypot: \"Result Type, x and y must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.maxmag.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "maxmag", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, maxmag: \"Result Type, x and y must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.maxmag.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "maxmag", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, maxmag: \"Result Type, x and y must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.minmag.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "minmag", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, minmag: \"Result Type, x and y must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.minmag.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "minmag", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, minmag: \"Result Type, x and y must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.nextafter.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "nextafter", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, nextafter: \"Result Type, x and y must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.nextafter.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "nextafter", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, nextafter: \"Result Type, x and y must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.pow.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "pow", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, pow: \"Result Type, x and y must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    )
  )

  private def extendedOpenCL_4: Vec[Rule] = Vec(
    Rule(
      "OpenCL.std.pow.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "pow", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, pow: \"Result Type, x and y must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.powr.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "powr", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, powr: \"Result Type, x and y must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.powr.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "powr", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, powr: \"Result Type, x and y must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.remainder.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "remainder", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, remainder: \"Result Type, x and y must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.remainder.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "remainder", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, remainder: \"Result Type, x and y must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.fmax_common.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "fmax_common", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, fmax_common: \"Result Type, x and y must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.fmax_common.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "fmax_common", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, fmax_common: \"Result Type, x and y must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.fmin_common.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "fmin_common", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, fmin_common: \"Result Type, x and y must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.fmin_common.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "fmin_common", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, fmin_common: \"Result Type, x and y must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.fma.a.Type",
      Rule.Target.ExtInst("OpenCL.std", "fma", 0, "a", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, fma: \"Result Type, a, b and c must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.fma.b.Type",
      Rule.Target.ExtInst("OpenCL.std", "fma", 1, "b", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, fma: \"Result Type, a, b and c must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.fma.c.Type",
      Rule.Target.ExtInst("OpenCL.std", "fma", 2, "c", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, fma: \"Result Type, a, b and c must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.mad.a.Type",
      Rule.Target.ExtInst("OpenCL.std", "mad", 0, "a", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, mad: \"Result Type, a, b and c must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.mad.b.Type",
      Rule.Target.ExtInst("OpenCL.std", "mad", 1, "b", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, mad: \"Result Type, a, b and c must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.mad.c.Type",
      Rule.Target.ExtInst("OpenCL.std", "mad", 2, "c", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, mad: \"Result Type, a, b and c must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.mix.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "mix", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, mix: \"Result Type, x, y and a must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    )
  )

  private def extendedOpenCL_5: Vec[Rule] = Vec(
    Rule(
      "OpenCL.std.mix.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "mix", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, mix: \"Result Type, x, y and a must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.mix.a.Type",
      Rule.Target.ExtInst("OpenCL.std", "mix", 2, "a", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, mix: \"Result Type, x, y and a must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.fclamp.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "fclamp", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, fclamp: \"Result Type, x, minval and maxval must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.fclamp.minval.Type",
      Rule.Target.ExtInst("OpenCL.std", "fclamp", 1, "minval", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, fclamp: \"Result Type, x, minval and maxval must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.fclamp.maxval.Type",
      Rule.Target.ExtInst("OpenCL.std", "fclamp", 2, "maxval", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, fclamp: \"Result Type, x, minval and maxval must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.half_cos.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "half_cos", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, half_cos: \"Result Type and x must be float or vector(2,3,4,8,16) of float values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.half_exp.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "half_exp", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, half_exp: \"Result Type and x must be float or vector(2,3,4,8,16) of float values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.half_exp2.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "half_exp2", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, half_exp2: \"Result Type and x must be float or vector(2,3,4,8,16) of float values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.half_exp10.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "half_exp10", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, half_exp10: \"Result Type and x must be float or vector(2,3,4,8,16) of float values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.half_log.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "half_log", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, half_log: \"Result Type and x must be float or vector(2,3,4,8,16) of float values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.half_log2.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "half_log2", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, half_log2: \"Result Type and x must be float or vector(2,3,4,8,16) of float values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.half_log10.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "half_log10", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, half_log10: \"Result Type and x must be float or vector(2,3,4,8,16) of float values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.half_recip.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "half_recip", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, half_recip: \"Result Type and x must be float or vector(2,3,4,8,16) of float values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.half_rsqrt.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "half_rsqrt", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, half_rsqrt: \"Result Type and x must be float or vector(2,3,4,8,16) of float values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.half_sin.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "half_sin", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, half_sin: \"Result Type and x must be float or vector(2,3,4,8,16) of float values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.half_sqrt.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "half_sqrt", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, half_sqrt: \"Result Type and x must be float or vector(2,3,4,8,16) of float values. All of the operands, including the Result Type operand, must be of the same type.\""
    )
  )

  private def extendedOpenCL_6: Vec[Rule] = Vec(
    Rule(
      "OpenCL.std.half_tan.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "half_tan", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, half_tan: \"Result Type and x must be float or vector(2,3,4,8,16) of float values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.native_cos.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "native_cos", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, native_cos: \"Result Type and x must be float or vector(2,3,4,8,16) of float values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.native_exp.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "native_exp", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, native_exp: \"Result Type and x must be float or vector(2,3,4,8,16) of float values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.native_exp2.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "native_exp2", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, native_exp2: \"Result Type and x must be float or vector(2,3,4,8,16) of float values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.native_exp10.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "native_exp10", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, native_exp10: \"Result Type and x must be float or vector(2,3,4,8,16) of float values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.native_log.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "native_log", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, native_log: \"Result Type and x must be float or vector(2,3,4,8,16) of float values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.native_log2.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "native_log2", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, native_log2: \"Result Type and x must be float or vector(2,3,4,8,16) of float values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.native_log10.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "native_log10", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, native_log10: \"Result Type and x must be float or vector(2,3,4,8,16) of float values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.native_recip.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "native_recip", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, native_recip: \"Result Type and x must be float or vector(2,3,4,8,16) of float values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.native_rsqrt.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "native_rsqrt", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, native_rsqrt: \"Result Type and x must be float or vector(2,3,4,8,16) of float values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.native_sin.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "native_sin", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, native_sin: \"Result Type and x must be float or vector(2,3,4,8,16) of float values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.native_sqrt.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "native_sqrt", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, native_sqrt: \"Result Type and x must be float or vector(2,3,4,8,16) of float values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.native_tan.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "native_tan", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, native_tan: \"Result Type and x must be float or vector(2,3,4,8,16) of float values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.half_divide.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "half_divide", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, half_divide: \"Result Type, x and y must be float or vector(2,3,4,8,16) of float values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.half_divide.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "half_divide", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, half_divide: \"Result Type, x and y must be float or vector(2,3,4,8,16) of float values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.half_powr.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "half_powr", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, half_powr: \"Result Type, x and y must be float or vector(2,3,4,8,16) of float values. All of the operands, including the Result Type operand, must be of the same type.\""
    )
  )

  private def extendedOpenCL_7: Vec[Rule] = Vec(
    Rule(
      "OpenCL.std.half_powr.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "half_powr", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, half_powr: \"Result Type, x and y must be float or vector(2,3,4,8,16) of float values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.native_divide.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "native_divide", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, native_divide: \"Result Type, x and y must be float or vector(2,3,4,8,16) of float values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.native_divide.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "native_divide", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, native_divide: \"Result Type, x and y must be float or vector(2,3,4,8,16) of float values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.native_powr.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "native_powr", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, native_powr: \"Result Type, x and y must be float or vector(2,3,4,8,16) of float values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.native_powr.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "native_powr", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, native_powr: \"Result Type, x and y must be float or vector(2,3,4,8,16) of float values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.s_abs.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "s_abs", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, s_abs: \"Result Type and x must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.clz.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "clz", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, clz: \"Result Type and x must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.ctz.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "ctz", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, ctz: \"Result Type and x must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.popcount.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "popcount", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, popcount: \"Result Type and x must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.u_abs.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "u_abs", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, u_abs: \"Result Type and x must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.s_abs_diff.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "s_abs_diff", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, s_abs_diff: \"Result Type, x and y must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.s_abs_diff.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "s_abs_diff", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, s_abs_diff: \"Result Type, x and y must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.s_add_sat.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "s_add_sat", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, s_add_sat: \"Result Type, x and y must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.s_add_sat.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "s_add_sat", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, s_add_sat: \"Result Type, x and y must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.u_add_sat.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "u_add_sat", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, u_add_sat: \"Result Type, x and y must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.u_add_sat.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "u_add_sat", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, u_add_sat: \"Result Type, x and y must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    )
  )

  private def extendedOpenCL_8: Vec[Rule] = Vec(
    Rule(
      "OpenCL.std.s_hadd.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "s_hadd", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, s_hadd: \"Result Type, x and y must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.s_hadd.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "s_hadd", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, s_hadd: \"Result Type, x and y must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.u_hadd.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "u_hadd", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, u_hadd: \"Result Type, x and y must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.u_hadd.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "u_hadd", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, u_hadd: \"Result Type, x and y must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.s_rhadd.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "s_rhadd", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, s_rhadd: \"Result Type, x and y must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.s_rhadd.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "s_rhadd", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, s_rhadd: \"Result Type, x and y must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.u_rhadd.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "u_rhadd", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, u_rhadd: \"Result Type, x and y must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.u_rhadd.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "u_rhadd", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, u_rhadd: \"Result Type, x and y must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.s_max.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "s_max", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, s_max: \"Result Type, x and y must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.s_max.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "s_max", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, s_max: \"Result Type, x and y must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.u_max.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "u_max", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, u_max: \"Result Type, x and y must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.u_max.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "u_max", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, u_max: \"Result Type, x and y must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.s_min.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "s_min", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, s_min: \"Result Type, x and y must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.s_min.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "s_min", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, s_min: \"Result Type, x and y must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.u_min.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "u_min", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, u_min: \"Result Type, x and y must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.u_min.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "u_min", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, u_min: \"Result Type, x and y must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    )
  )

  private def extendedOpenCL_9: Vec[Rule] = Vec(
    Rule(
      "OpenCL.std.s_mul_hi.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "s_mul_hi", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, s_mul_hi: \"Result Type, x and y must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.s_mul_hi.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "s_mul_hi", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, s_mul_hi: \"Result Type, x and y must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.u_mul_hi.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "u_mul_hi", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, u_mul_hi: \"Result Type, x and y must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.u_mul_hi.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "u_mul_hi", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, u_mul_hi: \"Result Type, x and y must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.s_sub_sat.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "s_sub_sat", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, s_sub_sat: \"Result Type, x and y must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.s_sub_sat.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "s_sub_sat", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, s_sub_sat: \"Result Type, x and y must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.u_sub_sat.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "u_sub_sat", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, u_sub_sat: \"Result Type, x and y must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.u_sub_sat.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "u_sub_sat", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, u_sub_sat: \"Result Type, x and y must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.u_abs_diff.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "u_abs_diff", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, u_abs_diff: \"Result Type, x and y must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.u_abs_diff.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "u_abs_diff", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, u_abs_diff: \"Result Type, x and y must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.s_mad_hi.a.Type",
      Rule.Target.ExtInst("OpenCL.std", "s_mad_hi", 0, "a", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, s_mad_hi: \"Result Type, a, b and c must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.s_mad_hi.b.Type",
      Rule.Target.ExtInst("OpenCL.std", "s_mad_hi", 1, "b", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, s_mad_hi: \"Result Type, a, b and c must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.s_mad_hi.c.Type",
      Rule.Target.ExtInst("OpenCL.std", "s_mad_hi", 2, "c", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, s_mad_hi: \"Result Type, a, b and c must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.u_mad_hi.a.Type",
      Rule.Target.ExtInst("OpenCL.std", "u_mad_hi", 0, "a", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, u_mad_hi: \"Result Type, a, b and c must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.u_mad_hi.b.Type",
      Rule.Target.ExtInst("OpenCL.std", "u_mad_hi", 1, "b", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, u_mad_hi: \"Result Type, a, b and c must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.u_mad_hi.c.Type",
      Rule.Target.ExtInst("OpenCL.std", "u_mad_hi", 2, "c", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, u_mad_hi: \"Result Type, a, b and c must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    )
  )

  private def extendedOpenCL_10: Vec[Rule] = Vec(
    Rule(
      "OpenCL.std.u_mad_sat.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "u_mad_sat", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, u_mad_sat: \"Result Type, x, y and z must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.u_mad_sat.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "u_mad_sat", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, u_mad_sat: \"Result Type, x, y and z must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.u_mad_sat.z.Type",
      Rule.Target.ExtInst("OpenCL.std", "u_mad_sat", 2, "z", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, u_mad_sat: \"Result Type, x, y and z must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.s_mad_sat.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "s_mad_sat", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, s_mad_sat: \"Result Type, x, y and z must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.s_mad_sat.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "s_mad_sat", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, s_mad_sat: \"Result Type, x, y and z must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.s_mad_sat.z.Type",
      Rule.Target.ExtInst("OpenCL.std", "s_mad_sat", 2, "z", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, s_mad_sat: \"Result Type, x, y and z must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.s_clamp.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "s_clamp", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, s_clamp: \"Result Type, x, minval and maxval must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.s_clamp.minval.Type",
      Rule.Target.ExtInst("OpenCL.std", "s_clamp", 1, "minval", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, s_clamp: \"Result Type, x, minval and maxval must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.s_clamp.maxval.Type",
      Rule.Target.ExtInst("OpenCL.std", "s_clamp", 2, "maxval", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, s_clamp: \"Result Type, x, minval and maxval must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.u_clamp.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "u_clamp", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, u_clamp: \"Result Type, x, minval and maxval must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.u_clamp.minval.Type",
      Rule.Target.ExtInst("OpenCL.std", "u_clamp", 1, "minval", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, u_clamp: \"Result Type, x, minval and maxval must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.u_clamp.maxval.Type",
      Rule.Target.ExtInst("OpenCL.std", "u_clamp", 2, "maxval", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, u_clamp: \"Result Type, x, minval and maxval must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.rotate.v.Type",
      Rule.Target.ExtInst("OpenCL.std", "rotate", 0, "v", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, rotate: \"Result Type, v and i must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.rotate.i.Type",
      Rule.Target.ExtInst("OpenCL.std", "rotate", 1, "i", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, rotate: \"Result Type, v and i must be integer or vector(2,3,4,8,16) of integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.s_mul24.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "s_mul24", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec(32L), -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, s_mul24: \"Result Type, x and y must be i32 or vector(2,3,4,8,16) of i32 values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.s_mul24.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "s_mul24", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec(32L), -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, s_mul24: \"Result Type, x and y must be i32 or vector(2,3,4,8,16) of i32 values. All of the operands, including the Result Type operand, must be of the same type.\""
    )
  )

  private def extendedOpenCL_11: Vec[Rule] = Vec(
    Rule(
      "OpenCL.std.u_mul24.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "u_mul24", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec(32L), -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, u_mul24: \"Result Type, x and y must be i32 or vector(2,3,4,8,16) of i32 values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.u_mul24.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "u_mul24", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec(32L), -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, u_mul24: \"Result Type, x and y must be i32 or vector(2,3,4,8,16) of i32 values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.s_mad24.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "s_mad24", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec(32L), -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, s_mad24: \"Result Type, x, y and z must be i32 or vector(2,3,4,8,16) of i32 values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.s_mad24.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "s_mad24", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec(32L), -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, s_mad24: \"Result Type, x, y and z must be i32 or vector(2,3,4,8,16) of i32 values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.s_mad24.z.Type",
      Rule.Target.ExtInst("OpenCL.std", "s_mad24", 2, "z", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec(32L), -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, s_mad24: \"Result Type, x, y and z must be i32 or vector(2,3,4,8,16) of i32 values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.u_mad24.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "u_mad24", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec(32L), -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, u_mad24: \"Result Type, x, y and z must be i32 or vector(2,3,4,8,16) of i32 values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.u_mad24.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "u_mad24", 1, "y", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec(32L), -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, u_mad24: \"Result Type, x, y and z must be i32 or vector(2,3,4,8,16) of i32 values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.u_mad24.z.Type",
      Rule.Target.ExtInst("OpenCL.std", "u_mad24", 2, "z", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec(32L), -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, u_mad24: \"Result Type, x, y and z must be i32 or vector(2,3,4,8,16) of i32 values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.degrees.radians.Type",
      Rule.Target.ExtInst("OpenCL.std", "degrees", 0, "radians", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, degrees: \"Result Type and radians must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.radians.degrees.Type",
      Rule.Target.ExtInst("OpenCL.std", "radians", 0, "degrees", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, radians: \"Result Type and degrees must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.normalize.p.Type",
      Rule.Target.ExtInst("OpenCL.std", "normalize", 0, "p", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, normalize: \"Result Type and p must be floating-point or vector(2,3,4) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.fast_normalize.p.Type",
      Rule.Target.ExtInst("OpenCL.std", "fast_normalize", 0, "p", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, fast_normalize: \"Result Type and p must be floating-point or vector(2,3,4) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.step.edge.Type",
      Rule.Target.ExtInst("OpenCL.std", "step", 0, "edge", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, step: \"Result Type, edge and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.step.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "step", 1, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, step: \"Result Type, edge and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.smoothstep.edge0.Type",
      Rule.Target.ExtInst("OpenCL.std", "smoothstep", 0, "edge0", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, smoothstep: \"Result Type, edge 0, edge 1 and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.smoothstep.edge1.Type",
      Rule.Target.ExtInst("OpenCL.std", "smoothstep", 1, "edge1", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, smoothstep: \"Result Type, edge 0, edge 1 and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    )
  )

  private def extendedOpenCL_12: Vec[Rule] = Vec(
    Rule(
      "OpenCL.std.smoothstep.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "smoothstep", 2, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, smoothstep: \"Result Type, edge 0, edge 1 and x must be floating-point or vector(2,3,4,8,16) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.pown.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "pown", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, pown: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. Result Type and x operands must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.pown.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "pown", 1, "y", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec(32L), -1L),
      Environments.All,
      "OpenCL.std, pown: \"y must be i32 or vector(2,3,4,8,16) of i32 values.\""
    ),
    Rule(
      "OpenCL.std.pown.y.Components",
      Rule.Target.ExtInst("OpenCL.std", "pown", 1, "y", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(5), TypeRef.Operand(4), TypeAspect.ComponentCount, true),
      Environments.All,
      "OpenCL.std, pown: \"y operand must have the same component count as Result Type and x operands.\""
    ),
    Rule(
      "OpenCL.std.rootn.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "rootn", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, rootn: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. Result Type and x operands must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.rootn.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "rootn", 1, "y", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec(32L), -1L),
      Environments.All,
      "OpenCL.std, rootn: \"y must be i32 or vector(2,3,4,8,16) of i32 values.\""
    ),
    Rule(
      "OpenCL.std.rootn.y.Components",
      Rule.Target.ExtInst("OpenCL.std", "rootn", 1, "y", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(5), TypeRef.Operand(4), TypeAspect.ComponentCount, true),
      Environments.All,
      "OpenCL.std, rootn: \"y operand must have the same component count as Result Type and x operands.\""
    ),
    Rule(
      "OpenCL.std.ldexp.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "ldexp", 0, "x", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, ldexp: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. Result Type and x operands must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.ldexp.k.Type",
      Rule.Target.ExtInst("OpenCL.std", "ldexp", 1, "k", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec(32L), -1L),
      Environments.All,
      "OpenCL.std, ldexp: \"k must be i32 or vector(2,3,4,8,16) of i32 values.\""
    ),
    Rule(
      "OpenCL.std.ldexp.k.Components",
      Rule.Target.ExtInst("OpenCL.std", "ldexp", 1, "k", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(5), TypeRef.Operand(4), TypeAspect.ComponentCount, true),
      Environments.All,
      "OpenCL.std, ldexp: \"k operand must have the same component count as Result Type and x operands.\""
    ),
    Rule(
      "OpenCL.std.ilogb.ResultType.Integer",
      Rule.Target.ExtInst("OpenCL.std", "ilogb", -1, "Result Type", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec(32L), -1L),
      Environments.All,
      "OpenCL.std, ilogb: \"Result Type must be i32 or vector(2,3,4,8,16) of i32 values.\""
    ),
    Rule(
      "OpenCL.std.ilogb.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "ilogb", 0, "x", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
      Environments.All,
      "OpenCL.std, ilogb: \"x must be floating-point or vector(2,3,4,8,16) of floating-point values.\""
    ),
    Rule(
      "OpenCL.std.ilogb.x.Components",
      Rule.Target.ExtInst("OpenCL.std", "ilogb", 0, "x", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Result, TypeRef.Operand(4), TypeAspect.ComponentCount, true),
      Environments.All,
      "OpenCL.std, ilogb: \"Result Type and x operands must have the same component count.\""
    ),
    Rule(
      "OpenCL.std.nan.ResultType.Type",
      Rule.Target.ExtInst("OpenCL.std", "nan", -1, "Result Type", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
      Environments.All,
      "OpenCL.std, nan: \"Result Type must be floating-point or vector(2,3,4,8,16) of floating-point values.\""
    ),
    Rule(
      "OpenCL.std.nan.nancode.Type",
      Rule.Target.ExtInst("OpenCL.std", "nan", 0, "nancode", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
      Environments.All,
      "OpenCL.std, nan: \"nancode must be integer or vector(2,3,4,8,16) of integer values.\""
    ),
    Rule(
      "OpenCL.std.nan.nancode.Components",
      Rule.Target.ExtInst("OpenCL.std", "nan", 0, "nancode", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Result, TypeRef.Operand(4), TypeAspect.ComponentCount, true),
      Environments.All,
      "OpenCL.std, nan: \"Result Type and nancode operands must have the same component count.\""
    )
  )

  private def extendedOpenCL_13: Vec[Rule] = Vec(
    Rule(
      "OpenCL.std.nan.nancode.Width",
      Rule.Target.ExtInst("OpenCL.std", "nan", 0, "nancode", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Result, TypeRef.Operand(4), TypeAspect.ComponentWidth, true),
      Environments.All,
      "OpenCL.std, nan: \"The primitive data type size of nancode and Result Type must be equal.\""
    ),
    Rule(
      "OpenCL.std.cross.p0.Type",
      Rule.Target.ExtInst("OpenCL.std", "cross", 0, "p0", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec(3L, 4L), Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "OpenCL.std, cross: \"Result Type, p 0 and p 1 must be  vector(3,4) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.cross.p1.Type",
      Rule.Target.ExtInst("OpenCL.std", "cross", 1, "p1", OperandQuantifier.One),
      Predicate.All(Vec(Predicate.Shape(Vec(TypeClass.Floating), Vec(3L, 4L), Vec.empty, -1L), Predicate.SameAsResult)),
      Environments.All,
      "OpenCL.std, cross: \"Result Type, p 0 and p 1 must be  vector(3,4) of floating-point values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.length.p.Type",
      Rule.Target.ExtInst("OpenCL.std", "length", 0, "p", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L), Vec.empty, -1L),
      Environments.All,
      "OpenCL.std, length: \"p must be floating-point or vector(2,3,4) of floating-point values.\""
    ),
    Rule(
      "OpenCL.std.length.ResultType.Component",
      Rule.Target.ExtInst("OpenCL.std", "length", -1, "Result Type", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Result, TypeRef.OperandScalar(4), TypeAspect.Type, true),
      Environments.All,
      "OpenCL.std, length: \"Result Type and p operands must have the same component type\""
    ),
    Rule(
      "OpenCL.std.fast_length.p.Type",
      Rule.Target.ExtInst("OpenCL.std", "fast_length", 0, "p", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(2L, 3L, 4L), Vec.empty, -1L),
      Environments.All,
      "OpenCL.std, fast_length: \"p must be vector(2,3,4) of floating-point values.\""
    ),
    Rule(
      "OpenCL.std.fast_length.ResultType.Component",
      Rule.Target.ExtInst("OpenCL.std", "fast_length", -1, "Result Type", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Result, TypeRef.OperandScalar(4), TypeAspect.Type, true),
      Environments.All,
      "OpenCL.std, fast_length: \"Result Type and p operands must have the same component type\""
    ),
    Rule(
      "OpenCL.std.distance.p0.Type",
      Rule.Target.ExtInst("OpenCL.std", "distance", 0, "p0", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L), Vec.empty, -1L),
      Environments.All,
      "OpenCL.std, distance: \"p 0 and p 1 must be floating-point or vector(2,3,4) of floating-point values.\""
    ),
    Rule(
      "OpenCL.std.distance.p1.Type",
      Rule.Target.ExtInst("OpenCL.std", "distance", 1, "p1", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L), Vec.empty, -1L),
      Environments.All,
      "OpenCL.std, distance: \"p 0 and p 1 must be floating-point or vector(2,3,4) of floating-point values.\""
    ),
    Rule(
      "OpenCL.std.distance.ResultType.Component",
      Rule.Target.ExtInst("OpenCL.std", "distance", -1, "Result Type", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Result, TypeRef.OperandScalar(4), TypeAspect.Type, true),
      Environments.All,
      "OpenCL.std, distance: \"Result Type, p 0 and p 1 operands must have the same component type\""
    ),
    Rule(
      "OpenCL.std.fast_distance.p0.Type",
      Rule.Target.ExtInst("OpenCL.std", "fast_distance", 0, "p0", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L), Vec.empty, -1L),
      Environments.All,
      "OpenCL.std, fast_distance: \"p 0 and p 1 must be floating-point or vector(2,3,4) of floating-point values.\""
    ),
    Rule(
      "OpenCL.std.fast_distance.p1.Type",
      Rule.Target.ExtInst("OpenCL.std", "fast_distance", 1, "p1", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L), Vec.empty, -1L),
      Environments.All,
      "OpenCL.std, fast_distance: \"p 0 and p 1 must be floating-point or vector(2,3,4) of floating-point values.\""
    ),
    Rule(
      "OpenCL.std.fast_distance.ResultType.Component",
      Rule.Target.ExtInst("OpenCL.std", "fast_distance", -1, "Result Type", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Result, TypeRef.OperandScalar(4), TypeAspect.Type, true),
      Environments.All,
      "OpenCL.std, fast_distance: \"Result Type, p 0 and p 1 operands must have the same component type\""
    ),
    Rule(
      "OpenCL.std.fract.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "fract", 0, "x", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
      Environments.All,
      "OpenCL.std, fract: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values.\""
    ),
    Rule(
      "OpenCL.std.fract.ptr.Pointer",
      Rule.Target.ExtInst("OpenCL.std", "fract", 1, "ptr", OperandQuantifier.One),
      Predicate.Pointer(Vec.empty, Vec.empty),
      Environments.All,
      "OpenCL.std, fract: \"ptr must be a pointer ( global, local, private, generic) to floating-point or vector(2,3,4,8,16) of floating-point values.\""
    ),
    Rule(
      "OpenCL.std.fract.ptr.SamePointer",
      Rule.Target.ExtInst("OpenCL.std", "fract", 1, "ptr", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.PointeeOf(4)),
      Environments.All,
      "OpenCL.std, fract: \"All of the operands, including the Result Type operand, must be of the same type, or must be a pointer to the same type.\""
    )
  )

  private def extendedOpenCL_14: Vec[Rule] = Vec(
    Rule(
      "OpenCL.std.modf.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "modf", 0, "x", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
      Environments.All,
      "OpenCL.std, modf: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values.\""
    ),
    Rule(
      "OpenCL.std.modf.iptr.Pointer",
      Rule.Target.ExtInst("OpenCL.std", "modf", 1, "iptr", OperandQuantifier.One),
      Predicate.Pointer(Vec.empty, Vec.empty),
      Environments.All,
      "OpenCL.std, modf: \"iptr must be a pointer ( global, local, private, generic) to floating-point or vector(2,3,4,8,16) of floating-point values.\""
    ),
    Rule(
      "OpenCL.std.modf.iptr.SamePointer",
      Rule.Target.ExtInst("OpenCL.std", "modf", 1, "iptr", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.PointeeOf(4)),
      Environments.All,
      "OpenCL.std, modf: \"All of the operands, including the Result Type operand, must be of the same type, or must be a pointer to the same type.\""
    ),
    Rule(
      "OpenCL.std.sincos.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "sincos", 0, "x", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
      Environments.All,
      "OpenCL.std, sincos: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values.\""
    ),
    Rule(
      "OpenCL.std.sincos.cosval.Pointer",
      Rule.Target.ExtInst("OpenCL.std", "sincos", 1, "cosval", OperandQuantifier.One),
      Predicate.Pointer(Vec.empty, Vec.empty),
      Environments.All,
      "OpenCL.std, sincos: \"cosval must be a pointer ( global, local, private, generic) to floating-point or vector(2,3,4,8,16) of floating-point values.\""
    ),
    Rule(
      "OpenCL.std.sincos.cosval.SamePointer",
      Rule.Target.ExtInst("OpenCL.std", "sincos", 1, "cosval", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.PointeeOf(4)),
      Environments.All,
      "OpenCL.std, sincos: \"All of the operands, including the Result Type operand, must be of the same type, or must be a pointer to the same type.\""
    ),
    Rule(
      "OpenCL.std.frexp.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "frexp", 0, "x", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
      Environments.All,
      "OpenCL.std, frexp: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values.\""
    ),
    Rule(
      "OpenCL.std.frexp.exp.Pointer",
      Rule.Target.ExtInst("OpenCL.std", "frexp", 1, "exp", OperandQuantifier.One),
      Predicate.Pointer(Vec.empty, Vec.empty),
      Environments.All,
      "OpenCL.std, frexp: \"exp must be a pointer ( global, local, private, generic) to i32 or vector(2,3,4,8,16) of i32 values.\""
    ),
    Rule(
      "OpenCL.std.frexp.exp.Integer",
      Rule.Target.ExtInst("OpenCL.std", "frexp", 1, "exp", OperandQuantifier.One),
      Predicate.TypeShape(
        TypeRef.OperandPointee(5),
        Vec(TypeClass.Integer),
        Vec(1L, 2L, 3L, 4L, 8L, 16L),
        Vec(32L),
        -1L
      ),
      Environments.All,
      "OpenCL.std, frexp: \"exp must be a pointer ( global, local, private, generic) to i32 or vector(2,3,4,8,16) of i32 values.\""
    ),
    Rule(
      "OpenCL.std.frexp.exp.Components",
      Rule.Target.ExtInst("OpenCL.std", "frexp", 1, "exp", OperandQuantifier.One),
      Predicate.Relates(TypeRef.OperandPointee(5), TypeRef.Operand(4), TypeAspect.ComponentCount, true),
      Environments.All,
      "OpenCL.std, frexp: \"exp operand must point to an i32 with the same component count as Result Type and x operands.\""
    ),
    Rule(
      "OpenCL.std.lgamma_r.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "lgamma_r", 0, "x", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
      Environments.All,
      "OpenCL.std, lgamma_r: \"Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values.\""
    ),
    Rule(
      "OpenCL.std.lgamma_r.signp.Pointer",
      Rule.Target.ExtInst("OpenCL.std", "lgamma_r", 1, "signp", OperandQuantifier.One),
      Predicate.Pointer(Vec.empty, Vec.empty),
      Environments.All,
      "OpenCL.std, lgamma_r: \"signp must be a pointer ( global, local, private, generic) to i32 or vector(2,3,4,8,16) of i32 values.\""
    ),
    Rule(
      "OpenCL.std.lgamma_r.signp.Integer",
      Rule.Target.ExtInst("OpenCL.std", "lgamma_r", 1, "signp", OperandQuantifier.One),
      Predicate.TypeShape(
        TypeRef.OperandPointee(5),
        Vec(TypeClass.Integer),
        Vec(1L, 2L, 3L, 4L, 8L, 16L),
        Vec(32L),
        -1L
      ),
      Environments.All,
      "OpenCL.std, lgamma_r: \"signp must be a pointer ( global, local, private, generic) to i32 or vector(2,3,4,8,16) of i32 values.\""
    ),
    Rule(
      "OpenCL.std.lgamma_r.signp.Components",
      Rule.Target.ExtInst("OpenCL.std", "lgamma_r", 1, "signp", OperandQuantifier.One),
      Predicate.Relates(TypeRef.OperandPointee(5), TypeRef.Operand(4), TypeAspect.ComponentCount, true),
      Environments.All,
      "OpenCL.std, lgamma_r: \"signp operand must point to an i32 with the same component count as Result Type and x operands.\""
    ),
    Rule(
      "OpenCL.std.remquo.x.Type",
      Rule.Target.ExtInst("OpenCL.std", "remquo", 0, "x", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
      Environments.All,
      "OpenCL.std, remquo: \"Result Type, x and y must be floating-point or vector(2,3,4,8,16) of floating-point values.\""
    ),
    Rule(
      "OpenCL.std.remquo.x.SameType",
      Rule.Target.ExtInst("OpenCL.std", "remquo", 0, "x", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "OpenCL.std, remquo: \"Result Type, x and y operands must be of the same type.\""
    )
  )

  private def extendedOpenCL_15: Vec[Rule] = Vec(
    Rule(
      "OpenCL.std.remquo.y.Type",
      Rule.Target.ExtInst("OpenCL.std", "remquo", 1, "y", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
      Environments.All,
      "OpenCL.std, remquo: \"Result Type, x and y must be floating-point or vector(2,3,4,8,16) of floating-point values.\""
    ),
    Rule(
      "OpenCL.std.remquo.y.SameType",
      Rule.Target.ExtInst("OpenCL.std", "remquo", 1, "y", OperandQuantifier.One),
      Predicate.SameAsResult,
      Environments.All,
      "OpenCL.std, remquo: \"Result Type, x and y operands must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.remquo.quo.Pointer",
      Rule.Target.ExtInst("OpenCL.std", "remquo", 2, "quo", OperandQuantifier.One),
      Predicate.Pointer(Vec.empty, Vec.empty),
      Environments.All,
      "OpenCL.std, remquo: \"quo must be a pointer ( global, local, private, generic) to i32 or vector(2,3,4,8,16) of i32 values.\""
    ),
    Rule(
      "OpenCL.std.remquo.quo.Integer",
      Rule.Target.ExtInst("OpenCL.std", "remquo", 2, "quo", OperandQuantifier.One),
      Predicate.TypeShape(
        TypeRef.OperandPointee(6),
        Vec(TypeClass.Integer),
        Vec(1L, 2L, 3L, 4L, 8L, 16L),
        Vec(32L),
        -1L
      ),
      Environments.All,
      "OpenCL.std, remquo: \"quo must be a pointer ( global, local, private, generic) to i32 or vector(2,3,4,8,16) of i32 values.\""
    ),
    Rule(
      "OpenCL.std.remquo.quo.Components",
      Rule.Target.ExtInst("OpenCL.std", "remquo", 2, "quo", OperandQuantifier.One),
      Predicate.Relates(TypeRef.OperandPointee(6), TypeRef.Operand(4), TypeAspect.ComponentCount, true),
      Environments.All,
      "OpenCL.std, remquo: \"quo operand must point to an i32 with the same component count as Result Type, x and y operands.\""
    ),
    Rule(
      "OpenCL.std.select.a.Type",
      Rule.Target.ExtInst("OpenCL.std", "select", 0, "a", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(
          Vec(TypeClass.OneOf(Vec(TypeClass.Floating, TypeClass.Integer))),
          Vec(1L, 2L, 3L, 4L, 8L, 16L),
          Vec.empty,
          -1L
        ),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, select: \"Result Type, a and b must be floating-point or integer or vector(2,3,4,8,16) of floating-point or integer values. Result Type, a and b must have the same type.\""
    ),
    Rule(
      "OpenCL.std.select.b.Type",
      Rule.Target.ExtInst("OpenCL.std", "select", 1, "b", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(
          Vec(TypeClass.OneOf(Vec(TypeClass.Floating, TypeClass.Integer))),
          Vec(1L, 2L, 3L, 4L, 8L, 16L),
          Vec.empty,
          -1L
        ),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, select: \"Result Type, a and b must be floating-point or integer or vector(2,3,4,8,16) of floating-point or integer values. Result Type, a and b must have the same type.\""
    ),
    Rule(
      "OpenCL.std.select.c.Type",
      Rule.Target.ExtInst("OpenCL.std", "select", 2, "c", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
      Environments.All,
      "OpenCL.std, select: \"c must be integer or vector(2,3,4,8,16) of integer values.\""
    ),
    Rule(
      "OpenCL.std.select.c.Components",
      Rule.Target.ExtInst("OpenCL.std", "select", 2, "c", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(6), TypeRef.Result, TypeAspect.ComponentCount, true),
      Environments.All,
      "OpenCL.std, select: \"c operand must have the same component count and component bit width as the rest of the operands.\""
    ),
    Rule(
      "OpenCL.std.select.c.Width",
      Rule.Target.ExtInst("OpenCL.std", "select", 2, "c", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(6), TypeRef.Result, TypeAspect.ComponentWidth, true),
      Environments.All,
      "OpenCL.std, select: \"c operand must have the same component count and component bit width as the rest of the operands.\""
    ),
    Rule(
      "OpenCL.std.bitselect.a.Type",
      Rule.Target.ExtInst("OpenCL.std", "bitselect", 0, "a", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(
          Vec(TypeClass.OneOf(Vec(TypeClass.Floating, TypeClass.Integer))),
          Vec(1L, 2L, 3L, 4L, 8L, 16L),
          Vec.empty,
          -1L
        ),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, bitselect: \"Result Type, a, b and c must be floating-point or integer or vector(2,3,4,8,16) of floating-point or integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.bitselect.b.Type",
      Rule.Target.ExtInst("OpenCL.std", "bitselect", 1, "b", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(
          Vec(TypeClass.OneOf(Vec(TypeClass.Floating, TypeClass.Integer))),
          Vec(1L, 2L, 3L, 4L, 8L, 16L),
          Vec.empty,
          -1L
        ),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, bitselect: \"Result Type, a, b and c must be floating-point or integer or vector(2,3,4,8,16) of floating-point or integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.bitselect.c.Type",
      Rule.Target.ExtInst("OpenCL.std", "bitselect", 2, "c", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Shape(
          Vec(TypeClass.OneOf(Vec(TypeClass.Floating, TypeClass.Integer))),
          Vec(1L, 2L, 3L, 4L, 8L, 16L),
          Vec.empty,
          -1L
        ),
        Predicate.SameAsResult
      )),
      Environments.All,
      "OpenCL.std, bitselect: \"Result Type, a, b and c must be floating-point or integer or vector(2,3,4,8,16) of floating-point or integer values. All of the operands, including the Result Type operand, must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.printf.ResultType.ResultType",
      Rule.Target.ExtInst("OpenCL.std", "printf", -1, "Result Type", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L), Vec(32L), -1L),
      Environments.All,
      "OpenCL.std, printf: \"Result Type must be i32.\""
    ),
    Rule(
      "OpenCL.std.printf.format.Pointer",
      Rule.Target.ExtInst("OpenCL.std", "printf", 0, "format", OperandQuantifier.One),
      Predicate.AnyOf(Vec(
        Predicate.Pointer(Vec(0L), Vec.empty),
        Predicate.All(Vec(
          Predicate.HasExtension("SPV_EXT_relaxed_printf_string_address_space"),
          Predicate.Pointer(Vec(5L, 4L, 7L, 8L), Vec.empty)
        ))
      )),
      Environments.All,
      "OpenCL.std, printf: \"format must be a pointer ( constant) to i8.\""
    ),
    Rule(
      "OpenCL.std.printf.format.Pointee",
      Rule.Target.ExtInst("OpenCL.std", "printf", 0, "format", OperandQuantifier.One),
      Predicate.TypeShape(TypeRef.OperandPointee(4), Vec(TypeClass.Integer), Vec(1L), Vec(8L), -1L),
      Environments.All,
      "OpenCL.std, printf: \"format must be a pointer ( constant) to i8.\""
    )
  )

  private def extendedOpenCL_16: Vec[Rule] = Vec(
    Rule(
      "OpenCL.std.prefetch.ResultType.ResultType",
      Rule.Target.ExtInst("OpenCL.std", "prefetch", -1, "Result Type", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Void)),
      Environments.All,
      "OpenCL.std, prefetch: \"Result Type must be void.\""
    ),
    Rule(
      "OpenCL.std.prefetch.ptr.Storage",
      Rule.Target.ExtInst("OpenCL.std", "prefetch", 0, "ptr", OperandQuantifier.One),
      Predicate.Pointer(Vec(5L), Vec.empty),
      Environments.All,
      "OpenCL.std, prefetch: \"ptr must be a pointer ( global) to floating-point, integer or vector(2,3,4,8,16) of floating-point, integer values.\""
    ),
    Rule(
      "OpenCL.std.prefetch.ptr.Pointee",
      Rule.Target.ExtInst("OpenCL.std", "prefetch", 0, "ptr", OperandQuantifier.One),
      Predicate.TypeShape(
        TypeRef.OperandPointee(4),
        Vec(TypeClass.OneOf(Vec(TypeClass.Floating, TypeClass.Integer))),
        Vec(1L, 2L, 3L, 4L, 8L, 16L),
        Vec.empty,
        -1L
      ),
      Environments.All,
      "OpenCL.std, prefetch: \"ptr must be a pointer ( global) to floating-point, integer or vector(2,3,4,8,16) of floating-point, integer values.\""
    ),
    Rule(
      "OpenCL.std.prefetch.numelements.SizeT",
      Rule.Target.ExtInst("OpenCL.std", "prefetch", 1, "num elements", OperandQuantifier.One),
      Predicate.SizeT,
      Environments.All,
      "OpenCL.std, prefetch: \"num_elements must be size_t.\""
    ),
    Rule(
      "OpenCL.std.vloadn.offset.SizeT",
      Rule.Target.ExtInst("OpenCL.std", "vloadn", 0, "offset", OperandQuantifier.One),
      Predicate.SizeT,
      Environments.All,
      "OpenCL.std, vloadn: \"offset must be size_t.\""
    ),
    Rule(
      "OpenCL.std.vloadn.p.Pointer",
      Rule.Target.ExtInst("OpenCL.std", "vloadn", 1, "p", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Pointer(Vec(5L, 4L, 6L, 7L, 0L, 8L), Vec.empty),
        Predicate.TypeShape(
          TypeRef.OperandPointee(5),
          Vec(TypeClass.Floating, TypeClass.Integer),
          Vec(1L),
          Vec.empty,
          -1L
        )
      )),
      Environments.All,
      "OpenCL.std, vloadn: \"p must be a pointer ( global , local , private , constant , generic ) to floating-point , integer .\""
    ),
    Rule(
      "OpenCL.std.vloadn.ResultType.Type",
      Rule.Target.ExtInst("OpenCL.std", "vloadn", -1, "Result Type", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec(2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
      Environments.All,
      "OpenCL.std, vloadn: \"Result Type must be vector(2,3,4,8,16) of floating-point or integer values.\""
    ),
    Rule(
      "OpenCL.std.vloadn.n.Value",
      Rule.Target.ExtInst("OpenCL.std", "vloadn", 2, "n", OperandQuantifier.One),
      Predicate.OneOf(Vec(2L, 3L, 4L, 8L, 16L)),
      Environments.All,
      "OpenCL.std, vloadn: \"n must be 2, 3, 4, 8 or 16.\""
    ),
    Rule(
      "OpenCL.std.vloadn.ResultType.Count",
      Rule.Target.ExtInst("OpenCL.std", "vloadn", -1, "Result Type", OperandQuantifier.One),
      Predicate.ComponentCountEquals(6, TypeRef.Result),
      Environments.All,
      "OpenCL.std, vloadn: \"Result Type component count must be equal to n and its component type must be equal to the type pointed by p.\""
    ),
    Rule(
      "OpenCL.std.vloadn.ResultType.ComponentType",
      Rule.Target.ExtInst("OpenCL.std", "vloadn", -1, "Result Type", OperandQuantifier.One),
      Predicate.Relates(TypeRef.ResultComponent, TypeRef.OperandPointee(5), TypeAspect.Type, true),
      Environments.All,
      "OpenCL.std, vloadn: \"Result Type component count must be equal to n and its component type must be equal to the type pointed by p.\""
    ),
    Rule(
      "OpenCL.std.vload_half.offset.SizeT",
      Rule.Target.ExtInst("OpenCL.std", "vload_half", 0, "offset", OperandQuantifier.One),
      Predicate.SizeT,
      Environments.All,
      "OpenCL.std, vload_half: \"offset must be size_t.\""
    ),
    Rule(
      "OpenCL.std.vload_half.p.Pointer",
      Rule.Target.ExtInst("OpenCL.std", "vload_half", 1, "p", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Pointer(Vec(5L, 4L, 6L, 7L, 0L, 8L), Vec.empty),
        Predicate.TypeShape(TypeRef.OperandPointee(5), Vec(TypeClass.Floating), Vec(1L), Vec(16L), -1L)
      )),
      Environments.All,
      "OpenCL.std, vload_half: \"p must be a pointer ( global , local , private , constant , generic ) to half .\""
    ),
    Rule(
      "OpenCL.std.vload_half.ResultType.Type",
      Rule.Target.ExtInst("OpenCL.std", "vload_half", -1, "Result Type", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(1L), Vec.empty, -1L),
      Environments.All,
      "OpenCL.std, vload_half: \"Result Type must be float.\""
    ),
    Rule(
      "OpenCL.std.vload_halfn.offset.SizeT",
      Rule.Target.ExtInst("OpenCL.std", "vload_halfn", 0, "offset", OperandQuantifier.One),
      Predicate.SizeT,
      Environments.All,
      "OpenCL.std, vload_halfn: \"offset must be size_t.\""
    ),
    Rule(
      "OpenCL.std.vload_halfn.p.Pointer",
      Rule.Target.ExtInst("OpenCL.std", "vload_halfn", 1, "p", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Pointer(Vec(5L, 4L, 6L, 7L, 0L, 8L), Vec.empty),
        Predicate.TypeShape(TypeRef.OperandPointee(5), Vec(TypeClass.Floating), Vec(1L), Vec(16L), -1L)
      )),
      Environments.All,
      "OpenCL.std, vload_halfn: \"p must be a pointer ( global , local , private , constant , generic ) to half .\""
    ),
    Rule(
      "OpenCL.std.vload_halfn.ResultType.Type",
      Rule.Target.ExtInst("OpenCL.std", "vload_halfn", -1, "Result Type", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
      Environments.All,
      "OpenCL.std, vload_halfn: \"Result Type must be vector(2,3,4,8,16) of float values.\""
    )
  )

  private def extendedOpenCL_17: Vec[Rule] = Vec(
    Rule(
      "OpenCL.std.vload_halfn.n.Value",
      Rule.Target.ExtInst("OpenCL.std", "vload_halfn", 2, "n", OperandQuantifier.One),
      Predicate.OneOf(Vec(2L, 3L, 4L, 8L, 16L)),
      Environments.All,
      "OpenCL.std, vload_halfn: \"n must be 2, 3, 4, 8 or 16.\""
    ),
    Rule(
      "OpenCL.std.vload_halfn.ResultType.Count",
      Rule.Target.ExtInst("OpenCL.std", "vload_halfn", -1, "Result Type", OperandQuantifier.One),
      Predicate.ComponentCountEquals(6, TypeRef.Result),
      Environments.All,
      "OpenCL.std, vload_halfn: \"Result Type component count must be equal to n.\""
    ),
    Rule(
      "OpenCL.std.vloada_halfn.offset.SizeT",
      Rule.Target.ExtInst("OpenCL.std", "vloada_halfn", 0, "offset", OperandQuantifier.One),
      Predicate.SizeT,
      Environments.All,
      "OpenCL.std, vloada_halfn: \"offset must be size_t.\""
    ),
    Rule(
      "OpenCL.std.vloada_halfn.p.Pointer",
      Rule.Target.ExtInst("OpenCL.std", "vloada_halfn", 1, "p", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Pointer(Vec(5L, 4L, 6L, 7L, 0L, 8L), Vec.empty),
        Predicate.TypeShape(TypeRef.OperandPointee(5), Vec(TypeClass.Floating), Vec(1L), Vec(16L), -1L)
      )),
      Environments.All,
      "OpenCL.std, vloada_halfn: \"p must be a pointer ( global , local , private , constant , generic ) to half .\""
    ),
    Rule(
      "OpenCL.std.vloada_halfn.ResultType.Type",
      Rule.Target.ExtInst("OpenCL.std", "vloada_halfn", -1, "Result Type", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
      Environments.All,
      "OpenCL.std, vloada_halfn: \"Result Type must be vector(2,3,4,8,16) of float values.\""
    ),
    Rule(
      "OpenCL.std.vloada_halfn.n.Value",
      Rule.Target.ExtInst("OpenCL.std", "vloada_halfn", 2, "n", OperandQuantifier.One),
      Predicate.OneOf(Vec(2L, 3L, 4L, 8L, 16L)),
      Environments.All,
      "OpenCL.std, vloada_halfn: \"n must be 2, 3, 4, 8 or 16.\""
    ),
    Rule(
      "OpenCL.std.vloada_halfn.ResultType.Count",
      Rule.Target.ExtInst("OpenCL.std", "vloada_halfn", -1, "Result Type", OperandQuantifier.One),
      Predicate.ComponentCountEquals(6, TypeRef.Result),
      Environments.All,
      "OpenCL.std, vloada_halfn: \"Result Type component count must be equal to n.\""
    ),
    Rule(
      "OpenCL.std.vstoren.data.Type",
      Rule.Target.ExtInst("OpenCL.std", "vstoren", 0, "data", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec(2L, 3L, 4L, 8L, 16L), Vec.empty, -1L),
      Environments.All,
      "OpenCL.std, vstoren: \"data must be vector(2,3,4,8,16) of floating-point or integer values.\""
    ),
    Rule(
      "OpenCL.std.vstoren.data.ComponentType",
      Rule.Target.ExtInst("OpenCL.std", "vstoren", 0, "data", OperandQuantifier.One),
      Predicate.Relates(TypeRef.OperandComponent(4), TypeRef.OperandPointee(6), TypeAspect.Type, true),
      Environments.All,
      "OpenCL.std, vstoren: \"data component type must be equal to the type pointed by p.\""
    ),
    Rule(
      "OpenCL.std.vstoren.offset.SizeT",
      Rule.Target.ExtInst("OpenCL.std", "vstoren", 1, "offset", OperandQuantifier.One),
      Predicate.SizeT,
      Environments.All,
      "OpenCL.std, vstoren: \"offset must be size_t.\""
    ),
    Rule(
      "OpenCL.std.vstoren.p.Pointer",
      Rule.Target.ExtInst("OpenCL.std", "vstoren", 2, "p", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Pointer(Vec(5L, 4L, 6L, 7L, 8L), Vec.empty),
        Predicate.TypeShape(
          TypeRef.OperandPointee(6),
          Vec(TypeClass.Floating, TypeClass.Integer),
          Vec(1L),
          Vec.empty,
          -1L
        )
      )),
      Environments.All,
      "OpenCL.std, vstoren: \"p must be a pointer ( global , local , private , generic ) to floating-point , integer .\""
    ),
    Rule(
      "OpenCL.std.vstoren.ResultType.ResultType",
      Rule.Target.ExtInst("OpenCL.std", "vstoren", -1, "Result Type", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Void)),
      Environments.All,
      "OpenCL.std, vstoren: \"Result Type must be void.\""
    ),
    Rule(
      "OpenCL.std.vstore_half.data.Type",
      Rule.Target.ExtInst("OpenCL.std", "vstore_half", 0, "data", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(1L), Vec(32L, 64L), -1L),
      Environments.All,
      "OpenCL.std, vstore_half: \"data must be float or double .\""
    ),
    Rule(
      "OpenCL.std.vstore_half.offset.SizeT",
      Rule.Target.ExtInst("OpenCL.std", "vstore_half", 1, "offset", OperandQuantifier.One),
      Predicate.SizeT,
      Environments.All,
      "OpenCL.std, vstore_half: \"offset must be size_t.\""
    ),
    Rule(
      "OpenCL.std.vstore_half.p.Pointer",
      Rule.Target.ExtInst("OpenCL.std", "vstore_half", 2, "p", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Pointer(Vec(5L, 4L, 6L, 7L, 8L), Vec.empty),
        Predicate.TypeShape(TypeRef.OperandPointee(6), Vec(TypeClass.Floating), Vec(1L), Vec(16L), -1L)
      )),
      Environments.All,
      "OpenCL.std, vstore_half: \"p must be a pointer ( global , local , private , generic ) to half .\""
    ),
    Rule(
      "OpenCL.std.vstore_half.ResultType.ResultType",
      Rule.Target.ExtInst("OpenCL.std", "vstore_half", -1, "Result Type", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Void)),
      Environments.All,
      "OpenCL.std, vstore_half: \"Result Type must be void.\""
    )
  )

  private def extendedOpenCL_18: Vec[Rule] = Vec(
    Rule(
      "OpenCL.std.vstore_half_r.data.Type",
      Rule.Target.ExtInst("OpenCL.std", "vstore_half_r", 0, "data", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(1L), Vec(32L, 64L), -1L),
      Environments.All,
      "OpenCL.std, vstore_half_r: \"data must be float or double .\""
    ),
    Rule(
      "OpenCL.std.vstore_half_r.offset.SizeT",
      Rule.Target.ExtInst("OpenCL.std", "vstore_half_r", 1, "offset", OperandQuantifier.One),
      Predicate.SizeT,
      Environments.All,
      "OpenCL.std, vstore_half_r: \"offset must be size_t.\""
    ),
    Rule(
      "OpenCL.std.vstore_half_r.p.Pointer",
      Rule.Target.ExtInst("OpenCL.std", "vstore_half_r", 2, "p", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Pointer(Vec(5L, 4L, 6L, 7L, 8L), Vec.empty),
        Predicate.TypeShape(TypeRef.OperandPointee(6), Vec(TypeClass.Floating), Vec(1L), Vec(16L), -1L)
      )),
      Environments.All,
      "OpenCL.std, vstore_half_r: \"p must be a pointer ( global , local , private , generic ) to half .\""
    ),
    Rule(
      "OpenCL.std.vstore_half_r.ResultType.ResultType",
      Rule.Target.ExtInst("OpenCL.std", "vstore_half_r", -1, "Result Type", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Void)),
      Environments.All,
      "OpenCL.std, vstore_half_r: \"Result Type must be void.\""
    ),
    Rule(
      "OpenCL.std.vstore_halfn.data.Type",
      Rule.Target.ExtInst("OpenCL.std", "vstore_halfn", 0, "data", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(2L, 3L, 4L, 8L, 16L), Vec(32L, 64L), -1L),
      Environments.All,
      "OpenCL.std, vstore_halfn: \"data must be vector(2,3,4,8,16) of float or double values.\""
    ),
    Rule(
      "OpenCL.std.vstore_halfn.offset.SizeT",
      Rule.Target.ExtInst("OpenCL.std", "vstore_halfn", 1, "offset", OperandQuantifier.One),
      Predicate.SizeT,
      Environments.All,
      "OpenCL.std, vstore_halfn: \"offset must be size_t.\""
    ),
    Rule(
      "OpenCL.std.vstore_halfn.p.Pointer",
      Rule.Target.ExtInst("OpenCL.std", "vstore_halfn", 2, "p", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Pointer(Vec(5L, 4L, 6L, 7L, 8L), Vec.empty),
        Predicate.TypeShape(TypeRef.OperandPointee(6), Vec(TypeClass.Floating), Vec(1L), Vec(16L), -1L)
      )),
      Environments.All,
      "OpenCL.std, vstore_halfn: \"p must be a pointer ( global , local , private , generic ) to half .\""
    ),
    Rule(
      "OpenCL.std.vstore_halfn.ResultType.ResultType",
      Rule.Target.ExtInst("OpenCL.std", "vstore_halfn", -1, "Result Type", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Void)),
      Environments.All,
      "OpenCL.std, vstore_halfn: \"Result Type must be void.\""
    ),
    Rule(
      "OpenCL.std.vstore_halfn_r.data.Type",
      Rule.Target.ExtInst("OpenCL.std", "vstore_halfn_r", 0, "data", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(2L, 3L, 4L, 8L, 16L), Vec(32L, 64L), -1L),
      Environments.All,
      "OpenCL.std, vstore_halfn_r: \"data must be vector(2,3,4,8,16) of float or double values.\""
    ),
    Rule(
      "OpenCL.std.vstore_halfn_r.offset.SizeT",
      Rule.Target.ExtInst("OpenCL.std", "vstore_halfn_r", 1, "offset", OperandQuantifier.One),
      Predicate.SizeT,
      Environments.All,
      "OpenCL.std, vstore_halfn_r: \"offset must be size_t.\""
    ),
    Rule(
      "OpenCL.std.vstore_halfn_r.p.Pointer",
      Rule.Target.ExtInst("OpenCL.std", "vstore_halfn_r", 2, "p", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Pointer(Vec(5L, 4L, 6L, 7L, 8L), Vec.empty),
        Predicate.TypeShape(TypeRef.OperandPointee(6), Vec(TypeClass.Floating), Vec(1L), Vec(16L), -1L)
      )),
      Environments.All,
      "OpenCL.std, vstore_halfn_r: \"p must be a pointer ( global , local , private , generic ) to half .\""
    ),
    Rule(
      "OpenCL.std.vstore_halfn_r.ResultType.ResultType",
      Rule.Target.ExtInst("OpenCL.std", "vstore_halfn_r", -1, "Result Type", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Void)),
      Environments.All,
      "OpenCL.std, vstore_halfn_r: \"Result Type must be void.\""
    ),
    Rule(
      "OpenCL.std.vstorea_halfn.data.Type",
      Rule.Target.ExtInst("OpenCL.std", "vstorea_halfn", 0, "data", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(2L, 3L, 4L, 8L, 16L), Vec(32L, 64L), -1L),
      Environments.All,
      "OpenCL.std, vstorea_halfn: \"data must be vector(2,3,4,8,16) of float or double values.\""
    ),
    Rule(
      "OpenCL.std.vstorea_halfn.offset.SizeT",
      Rule.Target.ExtInst("OpenCL.std", "vstorea_halfn", 1, "offset", OperandQuantifier.One),
      Predicate.SizeT,
      Environments.All,
      "OpenCL.std, vstorea_halfn: \"offset must be size_t.\""
    ),
    Rule(
      "OpenCL.std.vstorea_halfn.p.Pointer",
      Rule.Target.ExtInst("OpenCL.std", "vstorea_halfn", 2, "p", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Pointer(Vec(5L, 4L, 6L, 7L, 8L), Vec.empty),
        Predicate.TypeShape(TypeRef.OperandPointee(6), Vec(TypeClass.Floating), Vec(1L), Vec(16L), -1L)
      )),
      Environments.All,
      "OpenCL.std, vstorea_halfn: \"p must be a pointer ( global , local , private , generic ) to half .\""
    ),
    Rule(
      "OpenCL.std.vstorea_halfn.ResultType.ResultType",
      Rule.Target.ExtInst("OpenCL.std", "vstorea_halfn", -1, "Result Type", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Void)),
      Environments.All,
      "OpenCL.std, vstorea_halfn: \"Result Type must be void.\""
    )
  )

  private def extendedOpenCL_19: Vec[Rule] = Vec(
    Rule(
      "OpenCL.std.vstorea_halfn_r.data.Type",
      Rule.Target.ExtInst("OpenCL.std", "vstorea_halfn_r", 0, "data", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating), Vec(2L, 3L, 4L, 8L, 16L), Vec(32L, 64L), -1L),
      Environments.All,
      "OpenCL.std, vstorea_halfn_r: \"data must be vector(2,3,4,8,16) of float or double values.\""
    ),
    Rule(
      "OpenCL.std.vstorea_halfn_r.offset.SizeT",
      Rule.Target.ExtInst("OpenCL.std", "vstorea_halfn_r", 1, "offset", OperandQuantifier.One),
      Predicate.SizeT,
      Environments.All,
      "OpenCL.std, vstorea_halfn_r: \"offset must be size_t.\""
    ),
    Rule(
      "OpenCL.std.vstorea_halfn_r.p.Pointer",
      Rule.Target.ExtInst("OpenCL.std", "vstorea_halfn_r", 2, "p", OperandQuantifier.One),
      Predicate.All(Vec(
        Predicate.Pointer(Vec(5L, 4L, 6L, 7L, 8L), Vec.empty),
        Predicate.TypeShape(TypeRef.OperandPointee(6), Vec(TypeClass.Floating), Vec(1L), Vec(16L), -1L)
      )),
      Environments.All,
      "OpenCL.std, vstorea_halfn_r: \"p must be a pointer ( global , local , private , generic ) to half .\""
    ),
    Rule(
      "OpenCL.std.vstorea_halfn_r.ResultType.ResultType",
      Rule.Target.ExtInst("OpenCL.std", "vstorea_halfn_r", -1, "Result Type", OperandQuantifier.One),
      Predicate.TypeOf(Vec(TypeClass.Void)),
      Environments.All,
      "OpenCL.std, vstorea_halfn_r: \"Result Type must be void.\""
    ),
    Rule(
      "OpenCL.std.shuffle.x.Shape",
      Rule.Target.ExtInst("OpenCL.std", "shuffle", 0, "x", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec(2L, 4L, 8L, 16L), Vec.empty, -1L),
      Environments.All,
      "OpenCL.std, shuffle: \"Result Type and x must be vector(2,4,8,16) of floating-point or integer values.\""
    ),
    Rule(
      "OpenCL.std.shuffle.shufflemask.Shape",
      Rule.Target.ExtInst("OpenCL.std", "shuffle", 1, "shuffle mask", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(2L, 4L, 8L, 16L), Vec.empty, -1L),
      Environments.All,
      "OpenCL.std, shuffle: \"shuffle mask must be vector(2,4,8,16) of integer values.\""
    ),
    Rule(
      "OpenCL.std.shuffle.shufflemask.Width",
      Rule.Target.ExtInst("OpenCL.std", "shuffle", 1, "shuffle mask", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(5), TypeRef.Result, TypeAspect.ComponentWidth, true),
      Environments.All,
      "OpenCL.std, shuffle: \"The size of each component in shuffle mask must match the size of each component in Result Type.\""
    ),
    Rule(
      "OpenCL.std.shuffle.shufflemask.Count",
      Rule.Target.ExtInst("OpenCL.std", "shuffle", 1, "shuffle mask", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Result, TypeRef.Operand(5), TypeAspect.ComponentCount, true),
      Environments.All,
      "OpenCL.std, shuffle: \"Result Type must have the same component type as x and component count as shuffle mask.\""
    ),
    Rule(
      "OpenCL.std.shuffle.x.Component",
      Rule.Target.ExtInst("OpenCL.std", "shuffle", 0, "x", OperandQuantifier.One),
      Predicate.Relates(TypeRef.ResultComponent, TypeRef.OperandComponent(4), TypeAspect.Type, true),
      Environments.All,
      "OpenCL.std, shuffle: \"Result Type must have the same component type as x and component count as shuffle mask.\""
    ),
    Rule(
      "OpenCL.std.shuffle2.x.Shape",
      Rule.Target.ExtInst("OpenCL.std", "shuffle2", 0, "x", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec(2L, 4L, 8L, 16L), Vec.empty, -1L),
      Environments.All,
      "OpenCL.std, shuffle2: \"Result Type, x and y must be vector(2,4,8,16) of floating-point or integer values.\""
    ),
    Rule(
      "OpenCL.std.shuffle2.y.Shape",
      Rule.Target.ExtInst("OpenCL.std", "shuffle2", 1, "y", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Floating, TypeClass.Integer), Vec(2L, 4L, 8L, 16L), Vec.empty, -1L),
      Environments.All,
      "OpenCL.std, shuffle2: \"Result Type, x and y must be vector(2,4,8,16) of floating-point or integer values.\""
    ),
    Rule(
      "OpenCL.std.shuffle2.shufflemask.Shape",
      Rule.Target.ExtInst("OpenCL.std", "shuffle2", 2, "shuffle mask", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(2L, 4L, 8L, 16L), Vec.empty, -1L),
      Environments.All,
      "OpenCL.std, shuffle2: \"shuffle mask must be vector(2,4,8,16) of integer values.\""
    ),
    Rule(
      "OpenCL.std.shuffle2.shufflemask.Width",
      Rule.Target.ExtInst("OpenCL.std", "shuffle2", 2, "shuffle mask", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Operand(6), TypeRef.Result, TypeAspect.ComponentWidth, true),
      Environments.All,
      "OpenCL.std, shuffle2: \"The size of each component in shuffle mask must match the size of each component in Result Type.\""
    ),
    Rule(
      "OpenCL.std.shuffle2.shufflemask.Count",
      Rule.Target.ExtInst("OpenCL.std", "shuffle2", 2, "shuffle mask", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Result, TypeRef.Operand(6), TypeAspect.ComponentCount, true),
      Environments.All,
      "OpenCL.std, shuffle2: \"Result Type must have the same component type as x and component count as shuffle mask.\""
    ),
    Rule(
      "OpenCL.std.shuffle2.x.Component",
      Rule.Target.ExtInst("OpenCL.std", "shuffle2", 0, "x", OperandQuantifier.One),
      Predicate.Relates(TypeRef.ResultComponent, TypeRef.OperandComponent(4), TypeAspect.Type, true),
      Environments.All,
      "OpenCL.std, shuffle2: \"Result Type must have the same component type as x and component count as shuffle mask.\""
    ),
    Rule(
      "OpenCL.std.shuffle2.x.SameType",
      Rule.Target.ExtInst("OpenCL.std", "shuffle2", 0, "x", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.SameAs(5)),
      Environments.All,
      "OpenCL.std, shuffle2: \"x and y must be of the same type.\""
    )
  )

  private def extendedOpenCL_20: Vec[Rule] = Vec(
    Rule(
      "OpenCL.std.u_upsample.hi.Shape",
      Rule.Target.ExtInst("OpenCL.std", "u_upsample", 0, "hi", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec(8L, 16L, 32L), -1L),
      Environments.All,
      "OpenCL.std, u_upsample: \"hi and lo must be i8 , i16 or i32 or vector(2,3,4,8,16) of i8 , i16 or i32 values.\""
    ),
    Rule(
      "OpenCL.std.u_upsample.lo.Shape",
      Rule.Target.ExtInst("OpenCL.std", "u_upsample", 1, "lo", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec(8L, 16L, 32L), -1L),
      Environments.All,
      "OpenCL.std, u_upsample: \"hi and lo must be i8 , i16 or i32 or vector(2,3,4,8,16) of i8 , i16 or i32 values.\""
    ),
    Rule(
      "OpenCL.std.u_upsample.lo.SameType",
      Rule.Target.ExtInst("OpenCL.std", "u_upsample", 1, "lo", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.SameAs(4)),
      Environments.All,
      "OpenCL.std, u_upsample: \"hi and lo operands must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.u_upsample.hi.Count",
      Rule.Target.ExtInst("OpenCL.std", "u_upsample", 0, "hi", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Result, TypeRef.Operand(4), TypeAspect.ComponentCount, true),
      Environments.All,
      "OpenCL.std, u_upsample: \"Result Type must have the same component count as hi and lo operands.\""
    ),
    Rule(
      "OpenCL.std.s_upsample.hi.Shape",
      Rule.Target.ExtInst("OpenCL.std", "s_upsample", 0, "hi", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec(8L, 16L, 32L), -1L),
      Environments.All,
      "OpenCL.std, s_upsample: \"hi and lo must be i8 , i16 or i32 or vector(2,3,4,8,16) of i8 , i16 or i32 values.\""
    ),
    Rule(
      "OpenCL.std.s_upsample.lo.Shape",
      Rule.Target.ExtInst("OpenCL.std", "s_upsample", 1, "lo", OperandQuantifier.One),
      Predicate.Shape(Vec(TypeClass.Integer), Vec(1L, 2L, 3L, 4L, 8L, 16L), Vec(8L, 16L, 32L), -1L),
      Environments.All,
      "OpenCL.std, s_upsample: \"hi and lo must be i8 , i16 or i32 or vector(2,3,4,8,16) of i8 , i16 or i32 values.\""
    ),
    Rule(
      "OpenCL.std.s_upsample.lo.SameType",
      Rule.Target.ExtInst("OpenCL.std", "s_upsample", 1, "lo", OperandQuantifier.One),
      Predicate.Relation(TypeRelation.SameAs(4)),
      Environments.All,
      "OpenCL.std, s_upsample: \"hi and lo operands must be of the same type.\""
    ),
    Rule(
      "OpenCL.std.s_upsample.hi.Count",
      Rule.Target.ExtInst("OpenCL.std", "s_upsample", 0, "hi", OperandQuantifier.One),
      Predicate.Relates(TypeRef.Result, TypeRef.Operand(4), TypeAspect.ComponentCount, true),
      Environments.All,
      "OpenCL.std, s_upsample: \"Result Type must have the same component count as hi and lo operands.\""
    )
  )
}
