package net.kurobako.gemstone.codegen

/** Which id operands may be referenced before they are defined, from SPIR-V specification 2.4 and the
  * `spvOperandCanBeForwardDeclaredFunction` table of the SPIRV-Tools validator (`source/operand.cpp`). Type-generating
  * instructions may forward reference only an id a previous `OpTypeForwardPointer` declared, which the checker applies;
  * the rows here cover the rest. `GenerateSPIRVISA` checks each opcode against the grammar and each index against its
  * operand count.
  */
object SPIRVForwardReferences {
  enum Allowance derives CanEqual {
    case AllIds
    case IdsAfter(index: Int)
    case IdAt(index: Int)
  }

  import Allowance.*

  val byOpcode: Vector[(String, Allowance)] = Vector(
    "OpTypeForwardPointer"                      -> IdAt(0),
    "OpExecutionMode"                           -> AllIds,
    "OpExecutionModeId"                         -> AllIds,
    "OpEntryPoint"                              -> AllIds,
    "OpName"                                    -> AllIds,
    "OpMemberName"                              -> AllIds,
    "OpSelectionMerge"                          -> AllIds,
    "OpDecorate"                                -> AllIds,
    "OpMemberDecorate"                          -> AllIds,
    "OpMemberDecorateIdEXT"                     -> AllIds,
    "OpDecorateId"                              -> AllIds,
    "OpDecorateString"                          -> AllIds,
    "OpMemberDecorateString"                    -> AllIds,
    "OpBranch"                                  -> AllIds,
    "OpLoopMerge"                               -> AllIds,
    "OpConditionalEntryPointINTEL"              -> AllIds,
    "OpConditionalCapabilityINTEL"              -> AllIds,
    "OpConditionalExtensionINTEL"               -> AllIds,
    "OpGroupDecorate"                           -> IdsAfter(0),
    "OpGroupMemberDecorate"                     -> IdsAfter(0),
    "OpBranchConditional"                       -> IdsAfter(0),
    "OpSwitch"                                  -> IdsAfter(0),
    "OpFunctionCall"                            -> IdAt(2),
    "OpConstantFunctionPointerINTEL"            -> IdAt(2),
    "OpPhi"                                     -> IdsAfter(1),
    "OpEnqueueKernel"                           -> IdAt(8),
    "OpGetKernelNDrangeSubGroupCount"           -> IdAt(3),
    "OpGetKernelNDrangeMaxSubGroupSize"         -> IdAt(3),
    "OpGetKernelWorkGroupSize"                  -> IdAt(2),
    "OpGetKernelPreferredWorkGroupSizeMultiple" -> IdAt(2),
    "OpCooperativeMatrixPerElementOpNV"         -> IdAt(3),
    "OpCooperativeMatrixReduceNV"               -> IdAt(4),
    "OpCooperativeMatrixLoadTensorNV"           -> IdsAfter(6),
    "OpGraphEntryPointARM"                      -> IdAt(0)
  )
}
