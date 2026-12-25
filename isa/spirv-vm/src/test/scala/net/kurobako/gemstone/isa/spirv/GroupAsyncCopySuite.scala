package net.kurobako.gemstone.isa.spirv

import fixtures.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*

class GroupAsyncCopySuite extends Suite {
  private final val Lanes = 4
  private val sentinel    = 0xffffffffL

  /** Copies `count` elements spaced `stride` apart into workgroup memory, then back out at the same spacing. */
  private def kernel(count: Int, stride: Int): Module = spv"""
    $openCL
    OpEntryPoint Kernel %main "roundtrip"
    %void = OpTypeVoid
    %uint = OpTypeInt 32 0
    %uint_count = OpConstant %uint $count
    %uint_1 = OpConstant %uint 1
    %event_t = OpTypeEvent
    %event_fn_ptr = OpTypePointer Function %event_t
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %shared_ptr = OpTypePointer Workgroup %uint
    %tile_t = OpTypeArray %uint %uint_count
    %tile_ptr = OpTypePointer Workgroup %tile_t
    %fn = OpTypeFunction %void %uint_ptr %uint_ptr
    %workgroup = OpConstant %uint ${Scope.Workgroup}
    %uint_0 = OpConstant %uint 0
    %uint_stride = OpConstant %uint $stride
    %no_event = OpConstantNull %event_t
    %semantics = OpConstant %uint ${MemorySemantics.WorkgroupMemory | MemorySemantics.CrossWorkgroupMemory |
      MemorySemantics.AcquireRelease}
    %tile = OpVariable %tile_ptr Workgroup
    %main = OpFunction %void None %fn
    %source = OpFunctionParameter %uint_ptr
    %target = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    %events = OpVariable %event_fn_ptr Function
    %tile_base = OpInBoundsAccessChain %shared_ptr %tile %uint_0
    %loaded = OpGroupAsyncCopy %event_t %workgroup %tile_base %source %uint_count %uint_stride %no_event
    OpStore %events %loaded
    OpGroupWaitEvents %workgroup %uint_1 %events
    OpControlBarrier %workgroup %workgroup %semantics
    %stored = OpGroupAsyncCopy %event_t %workgroup %target %tile_base %uint_count %uint_stride %loaded
    OpStore %events %stored
    OpGroupWaitEvents %workgroup %uint_1 %events
    OpReturn
    OpFunctionEnd
  """

  // Two tiles take turns as the destination of the next copy, with no barrier besides the waits
  private val pipelined: Module = spv"""
    $openCL
    OpEntryPoint Kernel %main "pipelined" %lid
    OpDecorate %lid BuiltIn LocalInvocationIndex
    %void = OpTypeVoid
    %uint = OpTypeInt 32 0
    %event_t = OpTypeEvent
    %event_fn_ptr = OpTypePointer Function %event_t
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %shared_ptr = OpTypePointer Workgroup %uint
    %uint_0 = OpConstant %uint 0
    %uint_1 = OpConstant %uint 1
    %uint_4 = OpConstant %uint $Lanes
    %uint_8 = OpConstant %uint ${2 * Lanes}
    %tile_t = OpTypeArray %uint %uint_4
    %tile_ptr = OpTypePointer Workgroup %tile_t
    %lid_ptr = OpTypePointer Input %uint
    %lid = OpVariable %lid_ptr Input
    %fn = OpTypeFunction %void %uint_ptr %uint_ptr
    %workgroup = OpConstant %uint ${Scope.Workgroup}
    %no_event = OpConstantNull %event_t
    %front = OpVariable %tile_ptr Workgroup
    %back = OpVariable %tile_ptr Workgroup
    %main = OpFunction %void None %fn
    %source = OpFunctionParameter %uint_ptr
    %target = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    %events = OpVariable %event_fn_ptr Function
    %lane = OpLoad %uint %lid
    %front_base = OpInBoundsAccessChain %shared_ptr %front %uint_0
    %back_base = OpInBoundsAccessChain %shared_ptr %back %uint_0
    %front_own = OpInBoundsAccessChain %shared_ptr %front %lane
    %back_own = OpInBoundsAccessChain %shared_ptr %back %lane
    %source_1 = OpInBoundsPtrAccessChain %uint_ptr %source %uint_4
    %source_2 = OpInBoundsPtrAccessChain %uint_ptr %source %uint_8
    %first = OpGroupAsyncCopy %event_t %workgroup %front_base %source %uint_4 %uint_1 %no_event
    %second = OpGroupAsyncCopy %event_t %workgroup %back_base %source_1 %uint_4 %uint_1 %no_event
    OpStore %events %first
    OpGroupWaitEvents %workgroup %uint_1 %events
    %value_0 = OpLoad %uint %front_own
    %out_0 = OpInBoundsPtrAccessChain %uint_ptr %target %lane
    OpStore %out_0 %value_0
    %third = OpGroupAsyncCopy %event_t %workgroup %front_base %source_2 %uint_4 %uint_1 %no_event
    OpStore %events %second
    OpGroupWaitEvents %workgroup %uint_1 %events
    %value_1 = OpLoad %uint %back_own
    %lane_1 = OpIAdd %uint %lane %uint_4
    %out_1 = OpInBoundsPtrAccessChain %uint_ptr %target %lane_1
    OpStore %out_1 %value_1
    OpStore %events %third
    OpGroupWaitEvents %workgroup %uint_1 %events
    %value_2 = OpLoad %uint %front_own
    %lane_2 = OpIAdd %uint %lane %uint_8
    %out_2 = OpInBoundsPtrAccessChain %uint_ptr %target %lane_2
    OpStore %out_2 %value_2
    OpReturn
    OpFunctionEnd
  """

  private val neighbour: Module = spv"""
    $openCL
    OpEntryPoint Kernel %main "neighbour" %lid
    OpDecorate %lid BuiltIn LocalInvocationIndex
    %void = OpTypeVoid
    %uint = OpTypeInt 32 0
    %event_t = OpTypeEvent
    %event_fn_ptr = OpTypePointer Function %event_t
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %shared_ptr = OpTypePointer Workgroup %uint
    %uint_0 = OpConstant %uint 0
    %uint_1 = OpConstant %uint 1
    %uint_4 = OpConstant %uint $Lanes
    %tile_t = OpTypeArray %uint %uint_4
    %tile_ptr = OpTypePointer Workgroup %tile_t
    %lid_ptr = OpTypePointer Input %uint
    %lid = OpVariable %lid_ptr Input
    %fn = OpTypeFunction %void %uint_ptr %uint_ptr
    %workgroup = OpConstant %uint ${Scope.Workgroup}
    %no_event = OpConstantNull %event_t
    %tile = OpVariable %tile_ptr Workgroup
    %main = OpFunction %void None %fn
    %source = OpFunctionParameter %uint_ptr
    %target = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    %events = OpVariable %event_fn_ptr Function
    %lane = OpLoad %uint %lid
    %tile_base = OpInBoundsAccessChain %shared_ptr %tile %uint_0
    %loaded = OpGroupAsyncCopy %event_t %workgroup %tile_base %source %uint_4 %uint_1 %no_event
    OpStore %events %loaded
    OpGroupWaitEvents %workgroup %uint_1 %events
    %following = OpIAdd %uint %lane %uint_1
    %wrapped = OpUMod %uint %following %uint_4
    %next_own = OpInBoundsAccessChain %shared_ptr %tile %wrapped
    %value = OpLoad %uint %next_own
    %out = OpInBoundsPtrAccessChain %uint_ptr %target %lane
    OpStore %out %value
    OpReturn
    OpFunctionEnd
  """

  private def copied(module: Module, entry: NonEmpty[String], total: Int): Vec[Long] = {
    val memory = RegionMemory()
    val source = memory.allocate((4L * total).refine[Long > 0].value)
    val target = memory.allocate((4L * total).refine[Long > 0].value)
    writeWords(memory, source, 0, Seq.tabulate(total)(index => 0x100L + index)*)
    writeWords(memory, target, 0, Seq.fill(total)(sentinel)*)
    assertEquals(
      run(module, entry, memory, Vec(buffer(source), buffer(target)), local = testDimensions(Lanes)),
      Right(())
    )
    words(memory, target, offset = 0, count = total)
  }

  for {
    count  <- Seq(3, 4, 10)
    stride <- Seq(1, 3)
  } test(s"OpGroupAsyncCopy round-trips $count elements spaced $stride apart through $Lanes invocations") {
    val total = count * stride
    assertEquals(
      copied(kernel(count, stride), "roundtrip", total),
      Vec.tabulate(total)(index => if (index % stride == 0) 0x100L + index else sentinel)
    )
  }

  test("each invocation copies its own elements, so a tile survives the next copy until its reader is done") {
    assertEquals(copied(pipelined, "pipelined", 3 * Lanes), Vec.tabulate(3 * Lanes)(index => 0x100L + index))
  }

  test("OpGroupWaitEvents returns once every invocation's elements are copied") {
    assertEquals(copied(neighbour, "neighbour", Lanes), Vec.tabulate(Lanes)(index => 0x100L + (index + 1) % Lanes))
  }
}
