package net.kurobako.gemstone.isa.spirv

import fixtures.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*
import net.kurobako.gemstone.vm.*

class SharedRaceSuite extends Suite {

  private def reduction(body: String): Module = spv"""
    $openCL
    OpEntryPoint Kernel %main "reduce" %builtin
    OpExecutionMode %main LocalSize 64 1 1
    OpDecorate %builtin BuiltIn LocalInvocationId
    %void = OpTypeVoid
    %uint = OpTypeInt 32 0
    %ulong = OpTypeInt 64 0
    %id_vector = OpTypeVector %ulong 3
    %id_vector_ptr = OpTypePointer Input %id_vector
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %shared_ptr = OpTypePointer Workgroup %uint
    %length = OpConstant %uint 64
    %tile_t = OpTypeArray %uint %length
    %tile_ptr = OpTypePointer Workgroup %tile_t
    %fn = OpTypeFunction %void %uint_ptr
    %zero = OpConstant %uint 0
    %workgroup = OpConstant %uint 2
    %semantics = OpConstant %uint 264
    %tile = OpVariable %tile_ptr Workgroup
    %builtin = OpVariable %id_vector_ptr Input
    %main = OpFunction %void None %fn
    %out = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    %ids = OpLoad %id_vector %builtin
    %wide = OpCompositeExtract %ulong %ids 0
    %lane = OpUConvert %uint %wide
    %own = OpAccessChain %shared_ptr %tile %lane
    $body
    OpReturn
    OpFunctionEnd
  """

  private val racy = reduction("""
    OpStore %own %lane
    %first = OpAccessChain %shared_ptr %tile %zero
    %value = OpLoad %uint %first
    OpStore %out %value
  """)

  private val ordered = reduction("""
    OpStore %own %lane
    OpControlBarrier %workgroup %workgroup %semantics
    %first = OpAccessChain %shared_ptr %tile %zero
    %value = OpLoad %uint %first
    OpStore %out %value
  """)

  private val atomics = reduction("""
    %first = OpAccessChain %shared_ptr %tile %zero
    %old = OpAtomicIAdd %uint %first %workgroup %zero %lane
    OpControlBarrier %workgroup %workgroup %semantics
    %value = OpLoad %uint %first
    OpStore %out %value
  """)

  private def run(module: Module, races: Option[RaceMonitor]): Unit = {
    val memory = RegionMemory()
    val region = memory.allocate(4L)
    assertEquals(
      execute(
        load(module).value,
        task("reduce", Vec(buffer(region, 0L, Some(4L))), local = testDimensions(64)),
        memory,
        TaskControl(races = races)
      ),
      Right(())
    )
  }

  private def monitor() = RaceMonitor(_ => Right(()))

  test("a read of another invocation's store with no barrier reports a race naming both instructions") {
    val checked = monitor()
    run(racy, Some(checked))
    assert(checked.detected > 0L, "no race was reported")
    val race = checked.reports.head
    assert(race.first.write && !race.second.write, race.describe)
    assertNotEquals(race.first.instruction, race.second.instruction)
    assert(race.first.instruction < race.second.instruction, race.describe)
  }

  test("the same exchange behind a barrier reports nothing") {
    val checked = monitor()
    run(ordered, Some(checked))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("atomics on workgroup memory report nothing") {
    val checked = monitor()
    run(atomics, Some(checked))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("with checks off the racy kernel runs and no shadow is allocated") {
    val before = SharedRaceShadow.created
    run(racy, Some(monitor()))
    assert(SharedRaceShadow.created > before, "a checked launch built no shadow on the calling thread")
    val unchecked = SharedRaceShadow.created
    run(racy, None)
    assertEquals(SharedRaceShadow.created, unchecked)
  }
}
