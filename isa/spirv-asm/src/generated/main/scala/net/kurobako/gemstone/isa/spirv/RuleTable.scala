// Generated from the pinned Khronos SPIR-V core grammar. Regenerate with: sbt codegen
package net.kurobako.gemstone.isa.spirv

import javax.annotation.processing.Generated

import net.kurobako.gemstone.collection.*

@Generated(Array("sbt codegen"))
object RuleTable {
  val rules: Vec[Rule] = kinds ++ typeDeclarations ++ controlFlow ++ memory ++ atomics ++ composites

  private def kinds: Vec[Rule] = Vec(
    Rule(
      "IdResultType",
      Rule.Target.Kind(OperandKind.IdResultType),
      Predicate.IsType,
      Environments.All,
      "SPIRV-Tools validate_id.cpp IdPass"
    ),
    Rule(
      "IdScope",
      Rule.Target.Kind(OperandKind.IdScope),
      Predicate.Scope,
      Environments.All,
      "SPIRV-Tools validate_scopes.cpp ValidateScope"
    ),
    Rule(
      "IdMemorySemantics",
      Rule.Target.Kind(OperandKind.IdMemorySemantics),
      Predicate.MemorySemantics,
      Environments.All,
      "SPIRV-Tools validate_memory_semantics.cpp"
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
      Predicate.OneOf(Vec(2L, 3L, 4L, 8L, 16L)),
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
      Predicate.WholeBytes,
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
}
