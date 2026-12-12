package net.kurobako.gemstone.isa.spirv

import fixtures.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*

class RecursionSuite extends Suite {
  private def check(name: String, module: Module, entry: NonEmpty[String], cases: (Long, Long)*) = test(name) {
    cases.foreach { case (input, expected) =>
      val memory = RegionMemory()
      val out    = memory.allocate(4L)
      assertEquals(run(module, entry, memory, Vec(buffer(out), scalar(input, 4))), Right(()))
      assertEquals(word(memory, out, 0), expected)
    }
  }

  check(
    "a recursive function keeps each activation's values",
    spv"""
      $openCL
      OpEntryPoint Kernel %main "recursive"
      %void = OpTypeVoid
      %uint = OpTypeInt 32 0
      %bool = OpTypeBool
      %uint_ptr = OpTypePointer CrossWorkgroup %uint
      %fn = OpTypeFunction %void %uint_ptr %uint
      %uint_fn = OpTypeFunction %uint %uint
      %zero = OpConstant %uint 0
      %one = OpConstant %uint 1
      %main = OpFunction %void None %fn
      %out = OpFunctionParameter %uint_ptr
      %n = OpFunctionParameter %uint
      %entry = OpLabel
      %top = OpFunctionCall %uint %f %n
      OpStore %out %top
      OpReturn
      OpFunctionEnd
      %f = OpFunction %uint None %uint_fn
      %x = OpFunctionParameter %uint
      %f_entry = OpLabel
      %square = OpIMul %uint %x %x
      %positive = OpUGreaterThan %bool %x %zero
      OpSelectionMerge %merge None
      OpBranchConditional %positive %then %merge
      %then = OpLabel
      %minus = OpISub %uint %x %one
      %called = OpFunctionCall %uint %f %minus
      OpBranch %merge
      %merge = OpLabel
      %rest = OpPhi %uint %zero %f_entry %called %then
      %sum = OpIAdd %uint %square %rest
      OpReturnValue %sum
      OpFunctionEnd
    """,
    "recursive",
    0L -> 0L,
    1L -> 1L,
    2L -> 5L,
    3L -> 14L
  )

  check(
    "mutually recursive functions keep each activation's values",
    spv"""
      $openCL
      OpEntryPoint Kernel %main "mutual"
      %void = OpTypeVoid
      %uint = OpTypeInt 32 0
      %bool = OpTypeBool
      %uint_ptr = OpTypePointer CrossWorkgroup %uint
      %fn = OpTypeFunction %void %uint_ptr %uint
      %uint_fn = OpTypeFunction %uint %uint
      %zero = OpConstant %uint 0
      %one = OpConstant %uint 1
      %main = OpFunction %void None %fn
      %out = OpFunctionParameter %uint_ptr
      %n = OpFunctionParameter %uint
      %entry = OpLabel
      %top = OpFunctionCall %uint %is_even %n
      OpStore %out %top
      OpReturn
      OpFunctionEnd
      %is_even = OpFunction %uint None %uint_fn
      %e_x = OpFunctionParameter %uint
      %e_entry = OpLabel
      %e_zero = OpIEqual %bool %e_x %zero
      OpSelectionMerge %e_merge None
      OpBranchConditional %e_zero %e_true %e_false
      %e_true = OpLabel
      OpBranch %e_merge
      %e_false = OpLabel
      %e_minus = OpISub %uint %e_x %one
      %e_odd = OpFunctionCall %uint %is_odd %e_minus
      %e_sum = OpIAdd %uint %e_x %e_odd
      OpBranch %e_merge
      %e_merge = OpLabel
      %e_result = OpPhi %uint %zero %e_true %e_sum %e_false
      OpReturnValue %e_result
      OpFunctionEnd
      %is_odd = OpFunction %uint None %uint_fn
      %o_x = OpFunctionParameter %uint
      %o_entry = OpLabel
      %o_zero = OpIEqual %bool %o_x %zero
      OpSelectionMerge %o_merge None
      OpBranchConditional %o_zero %o_true %o_false
      %o_true = OpLabel
      OpBranch %o_merge
      %o_false = OpLabel
      %o_minus = OpISub %uint %o_x %one
      %o_even = OpFunctionCall %uint %is_even %o_minus
      %o_sum = OpIAdd %uint %o_x %o_even
      OpBranch %o_merge
      %o_merge = OpLabel
      %o_result = OpPhi %uint %zero %o_true %o_sum %o_false
      OpReturnValue %o_result
      OpFunctionEnd
    """,
    "mutual",
    0L -> 0L,
    1L -> 1L,
    2L -> 3L,
    3L -> 6L,
    4L -> 10L
  )

  check(
    "a scalar defined before a recursive call survives it",
    spv"""
      $openCL
      OpEntryPoint Kernel %main "scalar"
      %void = OpTypeVoid
      %uint = OpTypeInt 32 0
      %bool = OpTypeBool
      %uint_ptr = OpTypePointer CrossWorkgroup %uint
      %fn = OpTypeFunction %void %uint_ptr %uint
      %uint_fn = OpTypeFunction %uint %uint
      %zero = OpConstant %uint 0
      %one = OpConstant %uint 1
      %ten = OpConstant %uint 10
      %main = OpFunction %void None %fn
      %out = OpFunctionParameter %uint_ptr
      %n = OpFunctionParameter %uint
      %entry = OpLabel
      %top = OpFunctionCall %uint %f %n
      OpStore %out %top
      OpReturn
      OpFunctionEnd
      %f = OpFunction %uint None %uint_fn
      %x = OpFunctionParameter %uint
      %f_entry = OpLabel
      %base = OpIAdd %uint %x %ten
      %positive = OpUGreaterThan %bool %x %zero
      OpSelectionMerge %merge None
      OpBranchConditional %positive %then %merge
      %then = OpLabel
      %minus = OpISub %uint %x %one
      %called = OpFunctionCall %uint %f %minus
      OpBranch %merge
      %merge = OpLabel
      %rest = OpPhi %uint %zero %f_entry %called %then
      %sum = OpIAdd %uint %base %rest
      OpReturnValue %sum
      OpFunctionEnd
    """,
    "scalar",
    0L -> 10L,
    1L -> 21L,
    2L -> 33L
  )

  check(
    "a vector defined before a recursive call survives it",
    spv"""
      $openCL
      OpEntryPoint Kernel %main "vector"
      %void = OpTypeVoid
      %uint = OpTypeInt 32 0
      %bool = OpTypeBool
      %uint_ptr = OpTypePointer CrossWorkgroup %uint
      %pair_type = OpTypeVector %uint 2
      %fn = OpTypeFunction %void %uint_ptr %uint
      %uint_fn = OpTypeFunction %uint %uint
      %zero = OpConstant %uint 0
      %one = OpConstant %uint 1
      %main = OpFunction %void None %fn
      %out = OpFunctionParameter %uint_ptr
      %n = OpFunctionParameter %uint
      %entry = OpLabel
      %top = OpFunctionCall %uint %f %n
      OpStore %out %top
      OpReturn
      OpFunctionEnd
      %f = OpFunction %uint None %uint_fn
      %x = OpFunctionParameter %uint
      %f_entry = OpLabel
      %pair = OpCompositeConstruct %pair_type %x %x
      %positive = OpUGreaterThan %bool %x %zero
      OpSelectionMerge %merge None
      OpBranchConditional %positive %then %merge
      %then = OpLabel
      %minus = OpISub %uint %x %one
      %called = OpFunctionCall %uint %f %minus
      OpBranch %merge
      %merge = OpLabel
      %rest = OpPhi %uint %zero %f_entry %called %then
      %lane = OpCompositeExtract %uint %pair 0
      %sum = OpIAdd %uint %lane %rest
      OpReturnValue %sum
      OpFunctionEnd
    """,
    "vector",
    0L -> 0L,
    1L -> 1L,
    2L -> 3L
  )

  test("a pointer defined before a recursive call survives it") {
    val module = spv"""
      $openCL
      OpEntryPoint Kernel %main "pointer"
      %void = OpTypeVoid
      %uint = OpTypeInt 32 0
      %bool = OpTypeBool
      %uint_ptr = OpTypePointer CrossWorkgroup %uint
      %fn = OpTypeFunction %void %uint_ptr %uint
      %uint_fn = OpTypeFunction %uint %uint_ptr %uint
      %zero = OpConstant %uint 0
      %one = OpConstant %uint 1
      %main = OpFunction %void None %fn
      %out = OpFunctionParameter %uint_ptr
      %n = OpFunctionParameter %uint
      %entry = OpLabel
      %top = OpFunctionCall %uint %f %out %n
      OpReturn
      OpFunctionEnd
      %f = OpFunction %uint None %uint_fn
      %out_ptr = OpFunctionParameter %uint_ptr
      %x = OpFunctionParameter %uint
      %f_entry = OpLabel
      %slot = OpPtrAccessChain %uint_ptr %out_ptr %x
      %positive = OpUGreaterThan %bool %x %zero
      OpSelectionMerge %merge None
      OpBranchConditional %positive %then %merge
      %then = OpLabel
      %minus = OpISub %uint %x %one
      %called = OpFunctionCall %uint %f %out_ptr %minus
      OpBranch %merge
      %merge = OpLabel
      %rest = OpPhi %uint %zero %f_entry %called %then
      %sum = OpIAdd %uint %x %rest
      OpStore %slot %sum
      OpReturnValue %sum
      OpFunctionEnd
    """
    val memory = RegionMemory()
    val out    = memory.allocate(16L)
    assertEquals(run(module, "pointer", memory, Vec(buffer(out), scalar(3L, 4))), Right(()))
    assertEquals(words(memory, out, offset = 0, count = 4), Vec(0L, 1L, 3L, 6L))
  }

  check(
    "a phi read after a recursive call keeps its activation's value",
    spv"""
      $openCL
      OpEntryPoint Kernel %main "phi"
      %void = OpTypeVoid
      %uint = OpTypeInt 32 0
      %bool = OpTypeBool
      %uint_ptr = OpTypePointer CrossWorkgroup %uint
      %fn = OpTypeFunction %void %uint_ptr %uint
      %uint_fn = OpTypeFunction %uint %uint
      %zero = OpConstant %uint 0
      %one = OpConstant %uint 1
      %ten = OpConstant %uint 10
      %main = OpFunction %void None %fn
      %out = OpFunctionParameter %uint_ptr
      %n = OpFunctionParameter %uint
      %entry = OpLabel
      %top = OpFunctionCall %uint %f %n
      OpStore %out %top
      OpReturn
      OpFunctionEnd
      %f = OpFunction %uint None %uint_fn
      %x = OpFunctionParameter %uint
      %f_entry = OpLabel
      %base = OpIAdd %uint %x %ten
      OpBranch %mid
      %mid = OpLabel
      %staged = OpPhi %uint %base %f_entry
      %positive = OpUGreaterThan %bool %x %zero
      OpSelectionMerge %merge None
      OpBranchConditional %positive %then %merge
      %then = OpLabel
      %minus = OpISub %uint %x %one
      %called = OpFunctionCall %uint %f %minus
      OpBranch %merge
      %merge = OpLabel
      %rest = OpPhi %uint %zero %mid %called %then
      %sum = OpIAdd %uint %staged %rest
      OpReturnValue %sum
      OpFunctionEnd
    """,
    "phi",
    0L -> 10L,
    1L -> 21L,
    2L -> 33L
  )

  check(
    "a recursive call inside a loop keeps each activation's values",
    spv"""
      $openCL
      OpEntryPoint Kernel %main "loop"
      %void = OpTypeVoid
      %uint = OpTypeInt 32 0
      %bool = OpTypeBool
      %uint_ptr = OpTypePointer CrossWorkgroup %uint
      %fn = OpTypeFunction %void %uint_ptr %uint
      %uint_fn = OpTypeFunction %uint %uint
      %zero = OpConstant %uint 0
      %one = OpConstant %uint 1
      %main = OpFunction %void None %fn
      %out = OpFunctionParameter %uint_ptr
      %n = OpFunctionParameter %uint
      %entry = OpLabel
      %top = OpFunctionCall %uint %f %n
      OpStore %out %top
      OpReturn
      OpFunctionEnd
      %f = OpFunction %uint None %uint_fn
      %x = OpFunctionParameter %uint
      %f_entry = OpLabel
      OpBranch %header
      %header = OpLabel
      %i = OpPhi %uint %zero %f_entry %i_next %body
      %acc = OpPhi %uint %one %f_entry %acc_next %body
      %more = OpULessThan %bool %i %x
      OpLoopMerge %merge %body None
      OpBranchConditional %more %body %merge
      %body = OpLabel
      %called = OpFunctionCall %uint %f %i
      %acc_next = OpIAdd %uint %acc %called
      %i_next = OpIAdd %uint %i %one
      OpBranch %header
      %merge = OpLabel
      OpReturnValue %acc
      OpFunctionEnd
    """,
    "loop",
    0L -> 1L,
    1L -> 2L,
    2L -> 4L,
    3L -> 8L
  )

  check(
    "a parameter read after a recursive call keeps its activation's value",
    spv"""
      $openCL
      OpEntryPoint Kernel %main "parameter"
      %void = OpTypeVoid
      %uint = OpTypeInt 32 0
      %bool = OpTypeBool
      %uint_ptr = OpTypePointer CrossWorkgroup %uint
      %fn = OpTypeFunction %void %uint_ptr %uint
      %uint_fn = OpTypeFunction %uint %uint
      %zero = OpConstant %uint 0
      %one = OpConstant %uint 1
      %main = OpFunction %void None %fn
      %out = OpFunctionParameter %uint_ptr
      %n = OpFunctionParameter %uint
      %entry = OpLabel
      %top = OpFunctionCall %uint %f %n
      OpStore %out %top
      OpReturn
      OpFunctionEnd
      %f = OpFunction %uint None %uint_fn
      %x = OpFunctionParameter %uint
      %f_entry = OpLabel
      %positive = OpUGreaterThan %bool %x %zero
      OpSelectionMerge %merge None
      OpBranchConditional %positive %then %merge
      %then = OpLabel
      %minus = OpISub %uint %x %one
      %called = OpFunctionCall %uint %f %minus
      OpBranch %merge
      %merge = OpLabel
      %rest = OpPhi %uint %zero %f_entry %called %then
      %product = OpIMul %uint %x %rest
      %sum = OpIAdd %uint %product %x
      OpReturnValue %sum
      OpFunctionEnd
    """,
    "parameter",
    0L -> 0L,
    1L -> 1L,
    2L -> 4L,
    3L -> 15L
  )

  check(
    "a recursive call chain of depth 100 computes its values",
    spv"""
      $openCL
      OpEntryPoint Kernel %main "deep"
      %void = OpTypeVoid
      %uint = OpTypeInt 32 0
      %bool = OpTypeBool
      %uint_ptr = OpTypePointer CrossWorkgroup %uint
      %fn = OpTypeFunction %void %uint_ptr %uint
      %uint_fn = OpTypeFunction %uint %uint
      %zero = OpConstant %uint 0
      %one = OpConstant %uint 1
      %main = OpFunction %void None %fn
      %out = OpFunctionParameter %uint_ptr
      %n = OpFunctionParameter %uint
      %entry = OpLabel
      %top = OpFunctionCall %uint %f %n
      OpStore %out %top
      OpReturn
      OpFunctionEnd
      %f = OpFunction %uint None %uint_fn
      %x = OpFunctionParameter %uint
      %f_entry = OpLabel
      %positive = OpUGreaterThan %bool %x %zero
      OpSelectionMerge %merge None
      OpBranchConditional %positive %then %merge
      %then = OpLabel
      %minus = OpISub %uint %x %one
      %called = OpFunctionCall %uint %f %minus
      OpBranch %merge
      %merge = OpLabel
      %rest = OpPhi %uint %zero %f_entry %called %then
      %sum = OpIAdd %uint %rest %x
      OpReturnValue %sum
      OpFunctionEnd
    """,
    "deep",
    100L -> 5050L
  )

  test("a subgroup collective after recursive selections converges") {
    val module = spv"""
      ${openCLWith("OpCapability Groups")}
      OpEntryPoint Kernel %main "reconverge" %lid
      OpDecorate %lid BuiltIn LocalInvocationIndex
      %void = OpTypeVoid
      %uint = OpTypeInt 32 0
      %bool = OpTypeBool
      %uint_ptr = OpTypePointer CrossWorkgroup %uint
      %lid_ptr = OpTypePointer Input %uint
      %lid = OpVariable %lid_ptr Input
      %fn = OpTypeFunction %void %uint_ptr
      %walk_fn = OpTypeFunction %void %uint_ptr %uint %uint
      %zero = OpConstant %uint 0
      %one = OpConstant %uint 1
      %subgroup = OpConstant %uint 3
      %four = OpConstant %uint 4
      %ten = OpConstant %uint 10
      %sixteen = OpConstant %uint 16
      %main = OpFunction %void None %fn
      %out = OpFunctionParameter %uint_ptr
      %entry = OpLabel
      %lane = OpLoad %uint %lid
      %called = OpFunctionCall %void %walk %out %lane %lane
      %sum = OpGroupNonUniformIAdd %uint %subgroup Reduce %lane
      %total_ptr = OpPtrAccessChain %uint_ptr %out %sixteen
      OpStore %total_ptr %sum
      OpReturn
      OpFunctionEnd
      %walk = OpFunction %void None %walk_fn
      %w_out = OpFunctionParameter %uint_ptr
      %depth = OpFunctionParameter %uint
      %w_lane = OpFunctionParameter %uint
      %w_entry = OpLabel
      %more = OpUGreaterThan %bool %depth %zero
      OpSelectionMerge %merge None
      OpBranchConditional %more %arm %merge
      %arm = OpLabel
      %next = OpISub %uint %depth %one
      %inner = OpFunctionCall %void %walk %w_out %next %w_lane
      OpBranch %merge
      %merge = OpLabel
      %tens = OpIMul %uint %depth %ten
      %value = OpIAdd %uint %tens %w_lane
      %slots = OpIMul %uint %depth %four
      %slot = OpIAdd %uint %slots %w_lane
      %ptr = OpPtrAccessChain %uint_ptr %w_out %slot
      OpStore %ptr %value
      OpReturn
      OpFunctionEnd
    """
    val memory = RegionMemory()
    val out    = memory.allocate(68L)
    val kernel = task("reconverge", Vec(buffer(out)), local = testDimensions(4))
    assertEquals(execute(load(module).value, kernel, memory), Right(()))
    assertEquals(
      words(memory, out, offset = 0, count = 17),
      Vec(0L, 1L, 2L, 3L, 0L, 11L, 12L, 13L, 0L, 0L, 22L, 23L, 0L, 0L, 0L, 33L, 6L)
    )
  }

  test("a self-recursive call swaps its parameters safely") {
    val module = spv"""
      $openCL
      OpEntryPoint Kernel %main "swap"
      %void = OpTypeVoid
      %uint = OpTypeInt 32 0
      %bool = OpTypeBool
      %uint_ptr = OpTypePointer CrossWorkgroup %uint
      %fn = OpTypeFunction %void %uint_ptr %uint %uint %uint
      %uint_fn = OpTypeFunction %uint %uint %uint %uint
      %zero = OpConstant %uint 0
      %one = OpConstant %uint 1
      %main = OpFunction %void None %fn
      %out = OpFunctionParameter %uint_ptr
      %a = OpFunctionParameter %uint
      %b = OpFunctionParameter %uint
      %n = OpFunctionParameter %uint
      %entry = OpLabel
      %top = OpFunctionCall %uint %sub %a %b %n
      OpStore %out %top
      OpReturn
      OpFunctionEnd
      %sub = OpFunction %uint None %uint_fn
      %x = OpFunctionParameter %uint
      %y = OpFunctionParameter %uint
      %count = OpFunctionParameter %uint
      %s_entry = OpLabel
      %done = OpIEqual %bool %count %zero
      OpSelectionMerge %merge None
      OpBranchConditional %done %base %step
      %base = OpLabel
      %difference = OpISub %uint %x %y
      OpBranch %merge
      %step = OpLabel
      %minus = OpISub %uint %count %one
      %swapped = OpFunctionCall %uint %sub %y %x %minus
      OpBranch %merge
      %merge = OpLabel
      %result = OpPhi %uint %difference %base %swapped %step
      OpReturnValue %result
      OpFunctionEnd
    """
    for ((n, expected) <- Seq(0L -> 4L, 1L -> 0xfffffffcL, 2L -> 4L, 3L -> 0xfffffffcL)) {
      val memory = RegionMemory()
      val out    = memory.allocate(4L)
      assertEquals(run(module, "swap", memory, Vec(buffer(out), scalar(7L, 4), scalar(3L, 4), scalar(n, 4))), Right(()))
      assertEquals(word(memory, out, 0), expected)
    }
  }

  test("a self-recursive call swaps its vector parameters safely") {
    val module = spv"""
      $openCL
      OpEntryPoint Kernel %main "swap_vector"
      %void = OpTypeVoid
      %uint = OpTypeInt 32 0
      %bool = OpTypeBool
      %uint_ptr = OpTypePointer CrossWorkgroup %uint
      %pair = OpTypeVector %uint 2
      %fn = OpTypeFunction %void %uint_ptr %uint %uint %uint %uint %uint
      %pair_fn = OpTypeFunction %pair %pair %pair %uint
      %zero = OpConstant %uint 0
      %one = OpConstant %uint 1
      %main = OpFunction %void None %fn
      %out = OpFunctionParameter %uint_ptr
      %a = OpFunctionParameter %uint
      %b = OpFunctionParameter %uint
      %c = OpFunctionParameter %uint
      %d = OpFunctionParameter %uint
      %n = OpFunctionParameter %uint
      %entry = OpLabel
      %left = OpCompositeConstruct %pair %a %b
      %right = OpCompositeConstruct %pair %c %d
      %top = OpFunctionCall %pair %sub %left %right %n
      %first = OpCompositeExtract %uint %top 0
      %second = OpCompositeExtract %uint %top 1
      OpStore %out %first
      %out_next = OpPtrAccessChain %uint_ptr %out %one
      OpStore %out_next %second
      OpReturn
      OpFunctionEnd
      %sub = OpFunction %pair None %pair_fn
      %x = OpFunctionParameter %pair
      %y = OpFunctionParameter %pair
      %count = OpFunctionParameter %uint
      %s_entry = OpLabel
      %done = OpIEqual %bool %count %zero
      OpSelectionMerge %merge None
      OpBranchConditional %done %base %step
      %base = OpLabel
      %difference = OpISub %pair %x %y
      OpBranch %merge
      %step = OpLabel
      %minus = OpISub %uint %count %one
      %swapped = OpFunctionCall %pair %sub %y %x %minus
      OpBranch %merge
      %merge = OpLabel
      %result = OpPhi %pair %difference %base %swapped %step
      OpReturnValue %result
      OpFunctionEnd
    """
    for ((n, expected) <- Seq(0L -> Vec(4L, 6L), 1L -> Vec(0xfffffffcL, 0xfffffffaL), 2L -> Vec(4L, 6L))) {
      val memory = RegionMemory()
      val out    = memory.allocate(8L)
      assertEquals(
        run(
          module,
          "swap_vector",
          memory,
          Vec(buffer(out), scalar(7L, 4), scalar(11L, 4), scalar(3L, 4), scalar(5L, 4), scalar(n, 4))
        ),
        Right(())
      )
      assertEquals(words(memory, out, offset = 0, count = 2), expected)
    }
  }

  test("writes to Private and Function storage survive a recursive return") {
    val module = spv"""
      $openCL
      OpEntryPoint Kernel %main "storage"
      %void = OpTypeVoid
      %uint = OpTypeInt 32 0
      %bool = OpTypeBool
      %uint_ptr = OpTypePointer CrossWorkgroup %uint
      %function_ptr = OpTypePointer Function %uint
      %private_ptr = OpTypePointer Private %uint
      %private = OpVariable %private_ptr Private
      %fn = OpTypeFunction %void %uint_ptr %uint
      %walk_fn = OpTypeFunction %uint %function_ptr %private_ptr %uint
      %zero = OpConstant %uint 0
      %one = OpConstant %uint 1
      %seven = OpConstant %uint 7
      %nine = OpConstant %uint 9
      %main = OpFunction %void None %fn
      %out = OpFunctionParameter %uint_ptr
      %n = OpFunctionParameter %uint
      %entry = OpLabel
      %local = OpVariable %function_ptr Function
      %top = OpFunctionCall %uint %walk %local %private %n
      %local_value = OpLoad %uint %local
      %private_value = OpLoad %uint %private
      %pair = OpIAdd %uint %local_value %private_value
      OpStore %out %top
      %second = OpPtrAccessChain %uint_ptr %out %one
      OpStore %second %pair
      OpReturn
      OpFunctionEnd
      %walk = OpFunction %uint None %walk_fn
      %local_arg = OpFunctionParameter %function_ptr
      %private_arg = OpFunctionParameter %private_ptr
      %depth = OpFunctionParameter %uint
      %w_entry = OpLabel
      %positive = OpUGreaterThan %bool %depth %zero
      OpSelectionMerge %merge None
      OpBranchConditional %positive %arm %base
      %arm = OpLabel
      %minus = OpISub %uint %depth %one
      %inner = OpFunctionCall %uint %walk %local_arg %private_arg %minus
      OpBranch %merge
      %base = OpLabel
      OpStore %local_arg %seven
      OpStore %private_arg %nine
      OpBranch %merge
      %merge = OpLabel
      %local_read = OpLoad %uint %local_arg
      %private_read = OpLoad %uint %private_arg
      %sum = OpIAdd %uint %local_read %private_read
      OpReturnValue %sum
      OpFunctionEnd
    """
    for (n <- Seq(0L, 1L, 2L)) {
      val memory = RegionMemory()
      val out    = memory.allocate(8L)
      assertEquals(run(module, "storage", memory, Vec(buffer(out), scalar(n, 4))), Right(()))
      assertEquals(words(memory, out, offset = 0, count = 2), Vec(16L, 16L))
    }
  }
}
