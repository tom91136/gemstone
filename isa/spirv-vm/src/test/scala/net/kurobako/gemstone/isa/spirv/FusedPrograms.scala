package net.kurobako.gemstone.isa.spirv

import fixtures.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*

/** Programs whose adjacent instructions are the pairs the VM fuses, and the helpers that read their lowering. */
private object FusedPrograms {
  val pairs: Module = spv"""
    $openCL
    OpEntryPoint Kernel %main "pairs" %lid
    OpDecorate %lid BuiltIn LocalInvocationIndex
    %void = OpTypeVoid
    %bool = OpTypeBool
    %uint = OpTypeInt 32 0
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %lid_ptr = OpTypePointer Input %uint
    %uint_0 = OpConstant %uint 0
    %lid = OpVariable %lid_ptr Input
    %fn = OpTypeFunction %void %uint_ptr
    %main = OpFunction %void None %fn
    %out = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    %lane = OpLoad %uint %lid
    %slot = OpPtrAccessChain %uint_ptr %out %lane
    %value = OpLoad %uint %slot
    OpSelectionMerge %done None
    %is_zero = OpIEqual %bool %value %uint_0
    OpBranchConditional %is_zero %zero %done
    %zero = OpLabel
    OpStore %slot %value
    OpBranch %done
    %done = OpLabel
    OpReturn
    OpFunctionEnd
  """

  val overrun: Module = spv"""
    $openCL
    OpEntryPoint Kernel %main "overrun" %lid
    OpDecorate %lid BuiltIn LocalInvocationIndex
    %void = OpTypeVoid
    %uint = OpTypeInt 32 0
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %lid_ptr = OpTypePointer Input %uint
    %lid = OpVariable %lid_ptr Input
    %fn = OpTypeFunction %void %uint_ptr
    %main = OpFunction %void None %fn
    %out = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    %lane = OpLoad %uint %lid
    %slot = OpPtrAccessChain %uint_ptr %out %lane
    %value = OpLoad %uint %slot
    OpStore %out %value
    OpReturn
    OpFunctionEnd
  """

  // Lane 0 publishes a flag, lane 1 spins on it through an access chain and a load. A seeded schedule may switch only
  // at memory instructions, so the spinner must give way at each of its loads.
  val spin: Module = spv"""
    $openCL
    OpEntryPoint Kernel %main "spin" %lid
    OpDecorate %lid BuiltIn LocalInvocationIndex
    %void = OpTypeVoid
    %bool = OpTypeBool
    %uint = OpTypeInt 32 0
    %flag_ptr = OpTypePointer Workgroup %uint
    %lid_ptr = OpTypePointer Input %uint
    %uint_0 = OpConstant %uint 0
    %uint_1 = OpConstant %uint 1
    %lid = OpVariable %lid_ptr Input
    %flag = OpVariable %flag_ptr Workgroup
    %fn = OpTypeFunction %void
    %main = OpFunction %void None %fn
    %entry = OpLabel
    %lane = OpLoad %uint %lid
    %is_zero = OpIEqual %bool %lane %uint_0
    OpSelectionMerge %done None
    OpBranchConditional %is_zero %setter %spinner
    %setter = OpLabel
    OpStore %flag %uint_1
    OpBranch %done
    %spinner = OpLabel
    OpBranch %loop
    %loop = OpLabel
    OpLoopMerge %done %continue None
    OpBranch %body
    %body = OpLabel
    %slot = OpPtrAccessChain %flag_ptr %flag %uint_0
    %seen = OpLoad %uint %slot
    %ready = OpIEqual %bool %seen %uint_1
    OpBranchConditional %ready %done %continue
    %continue = OpLabel
    OpBranch %loop
    %done = OpLabel
    OpReturn
    OpFunctionEnd
  """

  def pcs(module: Module, what: Instruction => Boolean): Vector[Int] = {
    val instructions = module.instructions
    (0 until instructions.size).filter(pc => what(instructions(pc))).toVector
  }

  def loaded(module: Module): LoadedProgram = load(module).value match {
    case program: LoadedProgram => program
    case other                  => fail(s"expected a loaded program, got $other")
  }

  def className(op: Op): String = op.getClass.getSimpleName
}
