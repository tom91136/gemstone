package net.kurobako.gemstone.isa.spirv

import fixtures.*

object ConcurrencyScheduleKernels {

  def spinModule(localSize: Int = 1): Module = spv"""
    $openCL
    OpEntryPoint Kernel %main "spin" %workgroup
    OpExecutionMode %main LocalSize $localSize 1 1
    OpDecorate %workgroup BuiltIn WorkgroupId
    %void = OpTypeVoid
    %bool = OpTypeBool
    %uint = OpTypeInt 32 0
    %id_vector = OpTypeVector %uint 3
    %id_vector_ptr = OpTypePointer Input %id_vector
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %fn = OpTypeFunction %void %uint_ptr
    %zero = OpConstant %uint 0
    %one = OpConstant %uint 1
    %relaxed = OpConstant %uint 0
    %workgroup = OpVariable %id_vector_ptr Input
    %main = OpFunction %void None %fn
    %out = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    %ids = OpLoad %id_vector %workgroup
    %id = OpCompositeExtract %uint %ids 0
    %is_setter = OpIEqual %bool %id %one
    OpSelectionMerge %merge None
    OpBranchConditional %is_setter %set %wait
    %set = OpLabel
    OpStore %out %one
    OpBranch %merge
    %wait = OpLabel
    OpBranch %loop
    %loop = OpLabel
    OpLoopMerge %merge %continue None
    OpBranch %body
    %body = OpLabel
    %flag = OpLoad %uint %out
    %ready = OpIEqual %bool %flag %one
    OpBranchConditional %ready %merge %continue
    %continue = OpLabel
    OpBranch %loop
    %merge = OpLabel
    %is_waiter = OpIEqual %bool %id %zero
    OpSelectionMerge %done None
    OpBranchConditional %is_waiter %increment %done
    %increment = OpLabel
    %slot = OpPtrAccessChain %uint_ptr %out %one
    %count = OpAtomicIAdd %uint %slot %one %relaxed %one
    OpBranch %done
    %done = OpLabel
    OpReturn
    OpFunctionEnd
  """

  val residentModule: Module = spv"""
    $openCL
    OpEntryPoint Kernel %main "resident"
    OpExecutionMode %main LocalSize 1 1 1
    %void = OpTypeVoid
    %uint = OpTypeInt 32 0
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %fn = OpTypeFunction %void %uint_ptr
    %one = OpConstant %uint 1
    %relaxed = OpConstant %uint 0
    %main = OpFunction %void None %fn
    %out = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    %old = OpAtomicIAdd %uint %out %one %relaxed %one
    %now = OpIAdd %uint %old %one
    %peak = OpPtrAccessChain %uint_ptr %out %one
    %seen = OpAtomicUMax %uint %peak %one %relaxed %now
    %left = OpAtomicISub %uint %out %one %relaxed %one
    OpReturn
    OpFunctionEnd
  """

  val plantedModule: Module = spv"""
    $openCL
    OpEntryPoint Kernel %main "planted"
    OpExecutionMode %main LocalSize 1 1 1
    %void = OpTypeVoid
    %bool = OpTypeBool
    %uint = OpTypeInt 32 0
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %shared_ptr = OpTypePointer Workgroup %uint
    %length = OpConstant %uint 16
    %tile_t = OpTypeArray %uint %length
    %tile_ptr = OpTypePointer Workgroup %tile_t
    %fn = OpTypeFunction %void %uint_ptr
    %zero = OpConstant %uint 0
    %one = OpConstant %uint 1
    %relaxed = OpConstant %uint 0
    %limit = OpConstant %uint 200
    %bias = OpConstant %uint 56
    %eight = OpConstant %uint 8
    %tile = OpVariable %tile_ptr Workgroup
    %main = OpFunction %void None %fn
    %out = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    %old = OpAtomicIAdd %uint %out %one %relaxed %one
    %below = OpULessThan %bool %old %limit
    %k = OpSelect %uint %below %old %limit
    %index = OpIAdd %uint %k %one
    %cell = OpPtrAccessChain %uint_ptr %out %index
    OpStore %cell %old
    %first = OpAccessChain %shared_ptr %tile %zero
    OpStore %first %k
    %sum = OpIAdd %uint %k %bias
    %flag = OpShiftRightLogical %uint %sum %eight
    %at = OpIMul %uint %flag %eight
    %slot = OpAccessChain %shared_ptr %tile %at
    %value = OpLoad %uint %slot
    OpReturn
    OpFunctionEnd
  """

  val chainModule: Module = spv"""
    $openCL
    OpEntryPoint Kernel %main "chain"
    OpExecutionMode %main LocalSize 1 1 1
    %void = OpTypeVoid
    %uint = OpTypeInt 32 0
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %fn = OpTypeFunction %void %uint_ptr
    %one = OpConstant %uint 1
    %acquire_release = OpConstant %uint 8
    %main = OpFunction %void None %fn
    %out = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    %old = OpAtomicIAdd %uint %out %one %acquire_release %one
    OpReturn
    OpFunctionEnd
  """
}
