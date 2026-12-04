package net.kurobako.gemstone.isa.spirv

import fixtures.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*
import net.kurobako.gemstone.vm.*

class GlobalRaceSuite extends Suite {

  private def kernel(body: String): Module = spv"""
    $openCL
    OpEntryPoint Kernel %main "race" %builtin
    OpExecutionMode %main LocalSize 1 1 1
    OpDecorate %builtin BuiltIn WorkgroupId
    %void = OpTypeVoid
    %bool = OpTypeBool
    %uint = OpTypeInt 32 0
    %id_vector = OpTypeVector %uint 3
    %id_vector_ptr = OpTypePointer Input %id_vector
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %fn = OpTypeFunction %void %uint_ptr
    %zero = OpConstant %uint 0
    %one = OpConstant %uint 1
    %two = OpConstant %uint 2
    %three = OpConstant %uint 3
    %eight = OpConstant %uint 8
    %nine = OpConstant %uint 9
    %far = OpConstant %uint 1000000
    %device = OpConstant %uint 1
    %workgroup = OpConstant %uint 2
    %relaxed = OpConstant %uint 0
    %release = OpConstant %uint 516
    %acquire = OpConstant %uint 514
    %fence_semantics = OpConstant %uint 520
    %builtin = OpVariable %id_vector_ptr Input
    %main = OpFunction %void None %fn
    %out = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    %ids = OpLoad %id_vector %builtin
    %id = OpCompositeExtract %uint %ids 0
    $body
    OpReturn
    OpFunctionEnd
  """

  private def lastBlock(fence: String) = kernel(s"""
    %slot = OpPtrAccessChain %uint_ptr %out %id
    %value = OpIAdd %uint %id %one
    OpStore %slot %value
    $fence
    %counter = OpPtrAccessChain %uint_ptr %out %eight
    %ticket = OpAtomicIAdd %uint %counter %device %relaxed %one
    $fence
    %last = OpIEqual %bool %ticket %three
    OpSelectionMerge %done None
    OpBranchConditional %last %sum %done
    %sum = OpLabel
    %first = OpLoad %uint %out
    %next = OpPtrAccessChain %uint_ptr %out %one
    %second = OpLoad %uint %next
    %after = OpPtrAccessChain %uint_ptr %out %two
    %third = OpLoad %uint %after
    %partial = OpIAdd %uint %first %second
    %total = OpIAdd %uint %partial %third
    %result = OpPtrAccessChain %uint_ptr %out %nine
    OpStore %result %total
    OpBranch %done
    %done = OpLabel
  """)

  private val fenced = "OpMemoryBarrier %device %fence_semantics"

  private def flag(scope: String) = kernel(s"""
    %is_writer = OpIEqual %bool %id %zero
    %mark = OpPtrAccessChain %uint_ptr %out %eight
    OpSelectionMerge %done None
    OpBranchConditional %is_writer %write %read
    %write = OpLabel
    OpStore %out %three
    OpAtomicStore %mark %$scope %release %one
    OpBranch %done
    %read = OpLabel
    %seen = OpAtomicLoad %uint %mark %$scope %acquire
    %ready = OpIEqual %bool %seen %one
    OpSelectionMerge %skip None
    OpBranchConditional %ready %take %skip
    %take = OpLabel
    %data = OpLoad %uint %out
    %result = OpPtrAccessChain %uint_ptr %out %nine
    OpStore %result %data
    OpBranch %skip
    %skip = OpLabel
    OpBranch %done
    %done = OpLabel
  """)

  private val flagClear = kernel("""
    %is_writer = OpIEqual %bool %id %zero
    %mark = OpPtrAccessChain %uint_ptr %out %eight
    OpSelectionMerge %done None
    OpBranchConditional %is_writer %write %read
    %write = OpLabel
    OpStore %out %three
    OpAtomicFlagClear %mark %device %release
    OpBranch %done
    %read = OpLabel
    %was = OpAtomicFlagTestAndSet %bool %mark %device %acquire
    %data = OpLoad %uint %out
    %result = OpPtrAccessChain %uint_ptr %out %nine
    OpStore %result %data
    OpBranch %done
    %done = OpLabel
  """)

  private val atomics = kernel("""
    %counter = OpPtrAccessChain %uint_ptr %out %eight
    %old = OpAtomicIAdd %uint %counter %device %relaxed %one
    %again = OpAtomicIAdd %uint %counter %device %relaxed %id
  """)

  private val wild = kernel("""
    %slot = OpPtrAccessChain %uint_ptr %out %far
    OpStore %slot %one
  """)

  private def run(
      module: Module,
      groups: LaunchGeometry.Dimensions,
      races: Option[RaceMonitor]
  ): Either[Fault, Unit] = {
    val memory = RegionMemory()
    val region = memory.allocate(64L)
    execute(
      load(module).value,
      task("race", Vec(buffer(region, 0L, Some(64L))), groups = groups),
      memory,
      TaskControl(races = races)
    )
  }

  private def monitor() = RaceMonitor(_ => Right(()))

  test("a last-block reduction with no fence reports a race naming both accesses") {
    val checked = monitor()
    assertEquals(run(lastBlock(""), testDimensions(4), Some(checked)), Right(()))
    assert(checked.detected > 0L, "no race was reported")
    val race = checked.reports.head
    assertNotEquals(race.first.instruction, race.second.instruction)
    assert(race.describe.contains("global memory"), race.describe)
  }

  test("the same reduction behind device fences reports nothing") {
    val checked = monitor()
    assertEquals(run(lastBlock(fenced), testDimensions(4), Some(checked)), Right(()))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("a flag published and read at workgroup scope reports a race") {
    val checked = monitor()
    assertEquals(run(flag("workgroup"), testDimensions(2), Some(checked)), Right(()))
    assert(checked.detected > 0L, "no race was reported")
  }

  test("a flag released and acquired at device scope reports nothing") {
    val checked = monitor()
    assertEquals(run(flag("device"), testDimensions(2), Some(checked)), Right(()))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("a flag cleared with release and tested and set with acquire at device scope orders the data") {
    val checked = monitor()
    assertEquals(run(flagClear, testDimensions(2), Some(checked)), Right(()))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("a kernel of device atomics only reports nothing") {
    val checked = monitor()
    assertEquals(run(atomics, testDimensions(4), Some(checked)), Right(()))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("with checks off the racy kernel runs and no global shadow is built") {
    val before = GlobalRaceShadow.created
    assertEquals(run(lastBlock(""), testDimensions(4), None), Right(()))
    assertEquals(GlobalRaceShadow.created, before)
  }

  test("an address outside the allocation builds no shadow") {
    val checked = monitor()
    assert(run(wild, testDimensions(1), Some(checked)).isLeft)
    assertEquals(checked.globalPages, 0L)
  }
}
