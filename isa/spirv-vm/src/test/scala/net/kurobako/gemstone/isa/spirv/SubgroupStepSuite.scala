package net.kurobako.gemstone.isa.spirv

import fixtures.*
import net.kurobako.gemstone.binary.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*
import net.kurobako.gemstone.vm.*

class SubgroupStepSuite extends Suite {

  private val four = 4

  private def exchange(size: Option[Int], lanes: Int): Module = spv"""
    ${openCLWith("OpCapability SubgroupDispatch")}
    OpEntryPoint Kernel %main "exchange" %lid
    OpExecutionMode %main LocalSize $lanes 1 1
    ${size.fold("")(value => s"OpExecutionMode %main SubgroupSize $value")}
    OpDecorate %lid BuiltIn LocalInvocationIndex
    %void = OpTypeVoid
    %uint = OpTypeInt 32 0
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %shared_ptr = OpTypePointer Workgroup %uint
    %lid_ptr = OpTypePointer Input %uint
    %length = OpConstant %uint $lanes
    %width = OpConstant %uint $four
    %tile_t = OpTypeArray %uint %length
    %tile_ptr = OpTypePointer Workgroup %tile_t
    %fn = OpTypeFunction %void %uint_ptr
    %ten = OpConstant %uint 10
    %one = OpConstant %uint 1
    %tile = OpVariable %tile_ptr Workgroup
    %lid = OpVariable %lid_ptr Input
    %main = OpFunction %void None %fn
    %out = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    %lane = OpLoad %uint %lid
    %value = OpIAdd %uint %lane %ten
    %own = OpAccessChain %shared_ptr %tile %lane
    OpStore %own %value
    %rem = OpUMod %uint %lane %width
    %base = OpISub %uint %lane %rem
    %next = OpIAdd %uint %lane %one
    %next_rem = OpUMod %uint %next %width
    %target = OpIAdd %uint %base %next_rem
    %slot = OpAccessChain %shared_ptr %tile %target
    %seen = OpLoad %uint %slot
    %out_slot = OpPtrAccessChain %uint_ptr %out %lane
    OpStore %out_slot %seen
    OpReturn
    OpFunctionEnd
  """

  private def exchangeResults(
      size: Option[Int],
      lanes: Int,
      schedule: ConcurrencySchedule = ConcurrencySchedule.Fixed
  ): Vec[Long] = {
    val memory  = RegionMemory()
    val region  = memory.allocate((lanes * 4).toLong.refine[Long > 0].value)
    val program = load(exchange(size, lanes)).value
    assertEquals(
      execute(
        program,
        task("exchange", Vec(buffer(region)), local = testDimensions(lanes.refine[Int > 0].value)),
        memory,
        schedule = schedule
      ),
      Right(())
    )
    words(memory, region, 0, lanes)
  }

  test("an exchange through workgroup memory runs the lanes of a fixed subgroup in step") {
    assertEquals(exchangeResults(Some(four), four), Vec(11L, 12L, 13L, 10L))
    assertEquals(exchangeResults(None, four), Vec(0L, 0L, 0L, 10L))
  }

  test("a fixed subgroup size keeps every subgroup of a workgroup in step") {
    assertEquals(exchangeResults(Some(four), 8), Vec(11L, 12L, 13L, 10L, 15L, 16L, 17L, 14L))
    assertEquals(exchangeResults(None, 8), Vec(0L, 0L, 0L, 10L, 0L, 0L, 0L, 14L))
  }

  test("a requested schedule keeps its own order for a module that fixes a subgroup size") {
    for (schedule <- Seq(ConcurrencySchedule.Random(7L), ConcurrencySchedule.Pct(7L, 2)))
      assertEquals(exchangeResults(Some(four), four, schedule), exchangeResults(None, four, schedule))
  }

  private def store(readBack: Boolean): Module = spv"""
    ${openCLWith("OpCapability SubgroupDispatch")}
    OpEntryPoint Kernel %main "store" %lid
    OpExecutionMode %main LocalSize $four 1 1
    OpExecutionMode %main SubgroupSize $four
    OpDecorate %lid BuiltIn LocalInvocationIndex
    %void = OpTypeVoid
    %uint = OpTypeInt 32 0
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %lid_ptr = OpTypePointer Input %uint
    %fn = OpTypeFunction %void %uint_ptr
    %ten = OpConstant %uint 10
    %lid = OpVariable %lid_ptr Input
    %main = OpFunction %void None %fn
    %out = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    %lane = OpLoad %uint %lid
    %value = OpIAdd %uint %lane %ten
    %slot = OpPtrAccessChain %uint_ptr %out %lane
    OpStore %slot %value
    ${if (readBack) "%seen = OpLoad %uint %slot" else ""}
    OpReturn
    OpFunctionEnd
  """

  private def issueOrder(module: Module): Vector[Int] = {
    val order                    = Vector.newBuilder[Int]
    val observer: LaunchObserver = (at, _) => { order ++= at.lane.map(_.raw); Right(()) }
    val memory                   = RegionMemory()
    val region                   = memory.allocate((four * 4).toLong.refine[Long > 0].value)
    assertEquals(
      execute(
        load(module).value,
        task("store", Vec(buffer(region)), local = testDimensions(four.refine[Int > 0].value)),
        memory,
        TaskControl(observer = Some(observer))
      ),
      Right(())
    )
    assertEquals(words(memory, region, 0, four), Vec(10L, 11L, 12L, 13L))
    order.result()
  }

  test("lanes that never read memory another lane wrote run one after another") {
    val order = issueOrder(store(readBack = false))
    assertEquals(order, order.sorted)
  }

  test("lanes that read global memory stay in step") {
    val order = issueOrder(store(readBack = true))
    assertNotEquals(order, order.sorted)
  }

  private def branches(fixed: Boolean): Module = spv"""
    ${openCLWith("OpCapability SubgroupDispatch")}
    OpEntryPoint Kernel %main "branches" %lid
    OpExecutionMode %main LocalSize 4 1 1
    ${if (fixed) "OpExecutionMode %main SubgroupSize 4" else ""}
    OpDecorate %lid BuiltIn LocalInvocationIndex
    %void = OpTypeVoid
    %bool = OpTypeBool
    %uint = OpTypeInt 32 0
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %shared_ptr = OpTypePointer Workgroup %uint
    %lid_ptr = OpTypePointer Input %uint
    %length = OpConstant %uint 4
    %tile_t = OpTypeArray %uint %length
    %tile_ptr = OpTypePointer Workgroup %tile_t
    %fn = OpTypeFunction %void %uint_ptr
    %zero = OpConstant %uint 0
    %one = OpConstant %uint 1
    %two = OpConstant %uint 2
    %tile = OpVariable %tile_ptr Workgroup
    %lid = OpVariable %lid_ptr Input
    %main = OpFunction %void None %fn
    %out = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    %lane = OpLoad %uint %lid
    %parity = OpUMod %uint %lane %two
    %even = OpIEqual %bool %parity %zero
    %own = OpAccessChain %shared_ptr %tile %lane
    OpSelectionMerge %merge None
    OpBranchConditional %even %left %right
    %left = OpLabel
    OpStore %own %one
    OpBranch %merge
    %right = OpLabel
    OpStore %own %two
    OpBranch %merge
    %merge = OpLabel
    %next = OpIAdd %uint %lane %one
    %next_rem = OpUMod %uint %next %length
    %slot = OpAccessChain %shared_ptr %tile %next_rem
    %seen = OpLoad %uint %slot
    %out_slot = OpPtrAccessChain %uint_ptr %out %lane
    OpStore %out_slot %seen
    OpReturn
    OpFunctionEnd
  """

  test("lanes that diverge in a branch stay in step until they reconverge") {
    val memory = RegionMemory()
    val region = memory.allocate(16L)
    for ((fixed, expected) <- Seq(false -> Vec(0L, 0L, 0L, 1L), true -> Vec(2L, 1L, 2L, 1L))) {
      val program = load(branches(fixed)).value
      assertEquals(
        execute(program, task("branches", Vec(buffer(region)), local = testDimensions(4)), memory),
        Right(())
      )
      assertEquals(words(memory, region, 0, 4), expected)
    }
  }

  private def loop(fixed: Boolean): Module = spv"""
    ${openCLWith("OpCapability SubgroupDispatch")}
    OpEntryPoint Kernel %main "loop" %lid
    OpExecutionMode %main LocalSize 4 1 1
    ${if (fixed) "OpExecutionMode %main SubgroupSize 4" else ""}
    OpDecorate %lid BuiltIn LocalInvocationIndex
    %void = OpTypeVoid
    %bool = OpTypeBool
    %uint = OpTypeInt 32 0
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %shared_ptr = OpTypePointer Workgroup %uint
    %lid_ptr = OpTypePointer Input %uint
    %length = OpConstant %uint 4
    %three = OpConstant %uint 3
    %tile_t = OpTypeArray %uint %length
    %tile_ptr = OpTypePointer Workgroup %tile_t
    %fn = OpTypeFunction %void %uint_ptr
    %zero = OpConstant %uint 0
    %one = OpConstant %uint 1
    %ten = OpConstant %uint 10
    %tile = OpVariable %tile_ptr Workgroup
    %lid = OpVariable %lid_ptr Input
    %main = OpFunction %void None %fn
    %out = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    %lane = OpLoad %uint %lid
    %is_last = OpIEqual %bool %lane %three
    %trip = OpSelect %uint %is_last %three %one
    %own = OpAccessChain %shared_ptr %tile %lane
    OpBranch %header
    %header = OpLabel
    %iteration = OpPhi %uint %zero %entry %following %continue
    OpLoopMerge %merge %continue None
    OpBranch %body
    %body = OpLabel
    %scaled = OpIMul %uint %lane %ten
    %offset = OpIAdd %uint %scaled %one
    %value = OpIAdd %uint %offset %iteration
    OpStore %own %value
    OpBranch %continue
    %continue = OpLabel
    %following = OpIAdd %uint %iteration %one
    %again = OpULessThan %bool %following %trip
    OpBranchConditional %again %header %merge
    %merge = OpLabel
    %next = OpIAdd %uint %lane %one
    %next_rem = OpUMod %uint %next %length
    %slot = OpAccessChain %shared_ptr %tile %next_rem
    %seen = OpLoad %uint %slot
    %out_slot = OpPtrAccessChain %uint_ptr %out %lane
    OpStore %out_slot %seen
    OpReturn
    OpFunctionEnd
  """

  test("a loop with different trip counts keeps lanes in step and lets finished lanes leave") {
    val memory = RegionMemory()
    val region = memory.allocate(16L)
    for ((fixed, expected) <- Seq(false -> Vec(0L, 0L, 0L, 1L), true -> Vec(11L, 21L, 33L, 1L))) {
      val program = load(loop(fixed)).value
      assertEquals(
        execute(program, task("loop", Vec(buffer(region)), local = testDimensions(4)), memory),
        Right(())
      )
      assertEquals(words(memory, region, 0, 4), expected)
    }
  }

  private def collectives: Module = spv"""
    ${openCLWith("OpCapability SubgroupDispatch\nOpCapability GroupNonUniformArithmetic")}
    OpEntryPoint Kernel %main "collectives" %lid
    OpExecutionMode %main LocalSize 4 1 1
    OpExecutionMode %main SubgroupSize 4
    OpDecorate %lid BuiltIn LocalInvocationIndex
    %void = OpTypeVoid
    %uint = OpTypeInt 32 0
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %shared_ptr = OpTypePointer Workgroup %uint
    %lid_ptr = OpTypePointer Input %uint
    %length = OpConstant %uint 6
    %tile_t = OpTypeArray %uint %length
    %tile_ptr = OpTypePointer Workgroup %tile_t
    %fn = OpTypeFunction %void %uint_ptr
    %zero = OpConstant %uint 0
    %one = OpConstant %uint 1
    %four = OpConstant %uint 4
    %five = OpConstant %uint 5
    %eight = OpConstant %uint 8
    %workgroup = OpConstant %uint ${Scope.Workgroup}
    %subgroup = OpConstant %uint ${Scope.Subgroup}
    %relaxed = OpConstant %uint 0
    %semantics = OpConstant %uint 264
    %tile = OpVariable %tile_ptr Workgroup
    %lid = OpVariable %lid_ptr Input
    %main = OpFunction %void None %fn
    %out = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    %lane = OpLoad %uint %lid
    %value = OpIAdd %uint %lane %one
    %own = OpAccessChain %shared_ptr %tile %lane
    OpStore %own %value
    OpControlBarrier %workgroup %workgroup %semantics
    %next = OpIAdd %uint %lane %one
    %next_rem = OpUMod %uint %next %four
    %slot = OpAccessChain %shared_ptr %tile %next_rem
    %neighbour = OpLoad %uint %slot
    %sum = OpGroupNonUniformIAdd %uint %subgroup Reduce %lane
    %counter = OpAccessChain %shared_ptr %tile %five
    %old = OpAtomicIAdd %uint %counter %workgroup %relaxed %one
    %first_out = OpPtrAccessChain %uint_ptr %out %lane
    OpStore %first_out %neighbour
    %sum_index = OpIAdd %uint %lane %four
    %sum_out = OpPtrAccessChain %uint_ptr %out %sum_index
    OpStore %sum_out %sum
    %old_index = OpIAdd %uint %lane %eight
    %old_out = OpPtrAccessChain %uint_ptr %out %old_index
    OpStore %old_out %old
    OpReturn
    OpFunctionEnd
  """

  test("a barrier, a subgroup operation and an atomic run inside a fixed-size subgroup kernel") {
    val memory  = RegionMemory()
    val region  = memory.allocate(48L)
    val program = load(collectives).value
    assertEquals(
      execute(program, task("collectives", Vec(buffer(region)), local = testDimensions(4)), memory),
      Right(())
    )
    val result = words(memory, region, 0, 12)
    assertEquals(result.take(4), Vec(2L, 3L, 4L, 1L))
    assertEquals(result.slice(4, 8), Vec.fill(4)(6L))
    assertEquals(result.drop(8).sorted, Vec(0L, 1L, 2L, 3L))
  }

  private def racy: Module = spv"""
    ${openCLWith("OpCapability SubgroupDispatch")}
    OpEntryPoint Kernel %main "racy" %lid
    OpExecutionMode %main LocalSize 4 1 1
    OpExecutionMode %main SubgroupSize 4
    OpDecorate %lid BuiltIn LocalInvocationIndex
    %void = OpTypeVoid
    %bool = OpTypeBool
    %uint = OpTypeInt 32 0
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %shared_ptr = OpTypePointer Workgroup %uint
    %lid_ptr = OpTypePointer Input %uint
    %length = OpConstant %uint 4
    %tile_t = OpTypeArray %uint %length
    %tile_ptr = OpTypePointer Workgroup %tile_t
    %fn = OpTypeFunction %void %uint_ptr
    %zero = OpConstant %uint 0
    %one = OpConstant %uint 1
    %tile = OpVariable %tile_ptr Workgroup
    %lid = OpVariable %lid_ptr Input
    %main = OpFunction %void None %fn
    %out = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    %lane = OpLoad %uint %lid
    %is_writer = OpIEqual %bool %lane %zero
    OpSelectionMerge %merge None
    OpBranchConditional %is_writer %write %reader
    %write = OpLabel
    %own = OpAccessChain %shared_ptr %tile %zero
    OpStore %own %one
    OpBranch %merge
    %reader = OpLabel
    %is_reader = OpIEqual %bool %lane %one
    OpSelectionMerge %after_read None
    OpBranchConditional %is_reader %read %after_read
    %read = OpLabel
    %slot = OpAccessChain %shared_ptr %tile %zero
    %seen = OpLoad %uint %slot
    %out_slot = OpPtrAccessChain %uint_ptr %out %lane
    OpStore %out_slot %seen
    OpBranch %after_read
    %after_read = OpLabel
    OpBranch %merge
    %merge = OpLabel
    OpReturn
    OpFunctionEnd
  """

  private def raceAccesses(schedule: ConcurrencySchedule): Set[String] = {
    val checked = RaceMonitor(_ => Right(()))
    val memory  = RegionMemory()
    val region  = memory.allocate(16L)
    val program = load(racy).value
    assertEquals(
      execute(
        program,
        task("racy", Vec(buffer(region)), local = testDimensions(4)),
        memory,
        control = TaskControl(races = Some(checked)),
        schedule = schedule
      ),
      Right(())
    )
    checked.reports.flatMap(report => Set(report.first.describe, report.second.describe)).toSet
  }

  test("the race check reports the same race under the default and a seeded schedule") {
    val stepped = raceAccesses(ConcurrencySchedule.Fixed)
    val seeded  = raceAccesses(ConcurrencySchedule.Random(3L))
    assert(stepped.nonEmpty, "no race reported for the in-step schedule")
    assertEquals(stepped, seeded)
  }

  private def chain(fixed: Boolean): Module = spv"""
    ${openCLWith("OpCapability SubgroupDispatch")}
    OpEntryPoint Kernel %main "chain" %lid
    OpExecutionMode %main LocalSize 4 1 1
    ${if (fixed) "OpExecutionMode %main SubgroupSize 4" else ""}
    OpDecorate %lid BuiltIn LocalInvocationIndex
    %void = OpTypeVoid
    %bool = OpTypeBool
    %uint = OpTypeInt 32 0
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %shared_ptr = OpTypePointer Workgroup %uint
    %lid_ptr = OpTypePointer Input %uint
    %length = OpConstant %uint 4
    %tile_t = OpTypeArray %uint %length
    %tile_ptr = OpTypePointer Workgroup %tile_t
    %fn = OpTypeFunction %void %uint_ptr
    %zero = OpConstant %uint 0
    %one = OpConstant %uint 1
    %two = OpConstant %uint 2
    %three = OpConstant %uint 3
    %tile = OpVariable %tile_ptr Workgroup
    %lid = OpVariable %lid_ptr Input
    %main = OpFunction %void None %fn
    %out = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    %lane = OpLoad %uint %lid
    %initial = OpIAdd %uint %lane %one
    %own = OpAccessChain %shared_ptr %tile %lane
    OpStore %own %initial
    OpBranch %header
    %header = OpLabel
    %round = OpPhi %uint %zero %entry %following %continue
    OpLoopMerge %merge %continue None
    OpBranch %body
    %body = OpLabel
    %mine = OpLoad %uint %own
    %previous = OpIAdd %uint %lane %three
    %previous_rem = OpUMod %uint %previous %length
    %before_slot = OpAccessChain %shared_ptr %tile %previous_rem
    %before = OpLoad %uint %before_slot
    %combined = OpIAdd %uint %mine %before
    OpStore %own %combined
    OpBranch %continue
    %continue = OpLabel
    %following = OpIAdd %uint %round %one
    %again = OpULessThan %bool %following %two
    OpBranchConditional %again %header %merge
    %merge = OpLabel
    %final = OpLoad %uint %own
    %out_slot = OpPtrAccessChain %uint_ptr %out %lane
    OpStore %out_slot %final
    OpReturn
    OpFunctionEnd
  """

  test("an iterative neighbour exchange without a barrier keeps the in-step snapshot") {
    val memory = RegionMemory()
    val region = memory.allocate(16L)
    for ((fixed, expected) <- Seq(false -> Vec(1L, 4L, 11L, 26L), true -> Vec(12L, 8L, 8L, 12L))) {
      val program = load(chain(fixed)).value
      assertEquals(
        execute(program, task("chain", Vec(buffer(region)), local = testDimensions(4)), memory),
        Right(())
      )
      assertEquals(words(memory, region, 0, 4), expected)
    }
  }

  private def rotate: Module = spv"""
    ${openCLWith("OpCapability SubgroupDispatch")}
    OpEntryPoint Kernel %main "rotate" %lid
    OpExecutionMode %main LocalSize $four 1 1
    OpExecutionMode %main SubgroupSize $four
    OpDecorate %lid BuiltIn LocalInvocationIndex
    %void = OpTypeVoid
    %uint = OpTypeInt 32 0
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %lid_ptr = OpTypePointer Input %uint
    %one = OpConstant %uint 1
    %width = OpConstant %uint $four
    %fn = OpTypeFunction %void %uint_ptr
    %lid = OpVariable %lid_ptr Input
    %main = OpFunction %void None %fn
    %out = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    %lane = OpLoad %uint %lid
    %next = OpIAdd %uint %lane %one
    %next_rem = OpUMod %uint %next %width
    %from = OpPtrAccessChain %uint_ptr %out %next_rem
    %seen = OpLoad %uint %from
    %to = OpPtrAccessChain %uint_ptr %out %lane
    OpStore %to %seen
    OpReturn
    OpFunctionEnd
  """

  test("a stepped subgroup waits for a host read instead of retrying it") {
    val backing = RegionMemory()
    val region  = backing.allocate(16L)
    writeWords(backing, region, 0, 0L, 1L, 2L, 3L)
    // every other word is available immediately, the rest only after the host flushes reads
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    class MixedMemory extends ForwardingMemory(backing) {
      var reads                                          = 0
      private var flushed                                = false
      override def defersHostReads: Boolean              = true
      override def flushHostReads(): Either[Fault, Unit] = {
        flushed = true
        Right(())
      }
      override def readValueDeferred(
          region: AllocationId,
          offset: Long >= 0,
          size: Int in 1 ~ 8,
          since: Long
      ): AddressSpace.ReadResult[Long] = {
        reads += 1
        if (offset.raw % 8L == 0L || flushed)
          backing
            .read(region, offset, size.widen[Int >= 0])
            .map(bytes => LittleEndian.decode(bytes, 0, size.widen[Int in 0 ~ 8]))
        else Left(AddressSpace.Pending)
      }
    }
    val memory = MixedMemory()
    assertEquals(
      execute(load(rotate).value, task("rotate", Vec(buffer(region)), local = testDimensions(4)), memory),
      Right(())
    )
    assertEquals(words(backing, region, 0, 4), Vec(1L, 2L, 3L, 0L))
    assertEquals(memory.reads, 6)
  }

  private def parameterExchange: Module = spv"""
    ${openCLWith("OpCapability SubgroupDispatch")}
    OpEntryPoint Kernel %main "parameterExchange" %lid
    OpExecutionMode %main LocalSize 4 1 1
    OpExecutionMode %main SubgroupSize 4
    OpDecorate %lid BuiltIn LocalInvocationIndex
    %void = OpTypeVoid
    %uint = OpTypeInt 32 0
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %shared_ptr = OpTypePointer Workgroup %uint
    %lid_ptr = OpTypePointer Input %uint
    %length = OpConstant %uint 4
    %tile_t = OpTypeArray %uint %length
    %shared_array = OpTypePointer Workgroup %tile_t
    %fn = OpTypeFunction %void %uint_ptr %shared_array
    %ten = OpConstant %uint 10
    %one = OpConstant %uint 1
    %two = OpConstant %uint 2
    %subgroup = OpConstant %uint ${Scope.Subgroup}
    %semantics = OpConstant %uint 776
    %lid = OpVariable %lid_ptr Input
    %main = OpFunction %void None %fn
    %out = OpFunctionParameter %uint_ptr
    %tile = OpFunctionParameter %shared_array
    %entry = OpLabel
    %lane = OpLoad %uint %lid
    %value = OpIAdd %uint %lane %ten
    %own = OpAccessChain %shared_ptr %tile %lane
    OpStore %own %value
    OpMemoryBarrier %subgroup %semantics
    %rem = OpUMod %uint %lane %two
    %base = OpISub %uint %lane %rem
    %next = OpIAdd %uint %lane %one
    %next_rem = OpUMod %uint %next %two
    %target = OpIAdd %uint %base %next_rem
    %slot = OpAccessChain %shared_ptr %tile %target
    %seen = OpLoad %uint %slot
    %out_slot = OpPtrAccessChain %uint_ptr %out %lane
    OpStore %out_slot %seen
    OpReturn
    OpFunctionEnd
  """

  private def globalExchange: Module = spv"""
    ${openCLWith("OpCapability SubgroupDispatch")}
    OpEntryPoint Kernel %main "globalExchange" %lid
    OpExecutionMode %main LocalSize 4 1 1
    OpExecutionMode %main SubgroupSize 4
    OpDecorate %lid BuiltIn LocalInvocationIndex
    %void = OpTypeVoid
    %uint = OpTypeInt 32 0
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %lid_ptr = OpTypePointer Input %uint
    %length = OpConstant %uint 4
    %tile_t = OpTypeArray %uint %length
    %global_array = OpTypePointer CrossWorkgroup %tile_t
    %fn = OpTypeFunction %void %global_array %uint_ptr
    %ten = OpConstant %uint 10
    %one = OpConstant %uint 1
    %two = OpConstant %uint 2
    %subgroup = OpConstant %uint ${Scope.Subgroup}
    %semantics = OpConstant %uint 776
    %lid = OpVariable %lid_ptr Input
    %main = OpFunction %void None %fn
    %tile = OpFunctionParameter %global_array
    %out = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    %lane = OpLoad %uint %lid
    %value = OpIAdd %uint %lane %ten
    %own = OpAccessChain %uint_ptr %tile %lane
    OpStore %own %value
    OpMemoryBarrier %subgroup %semantics
    %rem = OpUMod %uint %lane %two
    %base = OpISub %uint %lane %rem
    %next = OpIAdd %uint %lane %one
    %next_rem = OpUMod %uint %next %two
    %target = OpIAdd %uint %base %next_rem
    %slot = OpAccessChain %uint_ptr %tile %target
    %seen = OpLoad %uint %slot
    %out_slot = OpPtrAccessChain %uint_ptr %out %lane
    OpStore %out_slot %seen
    OpReturn
    OpFunctionEnd
  """

  test("a fenced exchange through a Workgroup pointer parameter runs the lanes in step") {
    val memory  = RegionMemory()
    val out     = memory.allocate(16L)
    val program = load(parameterExchange).value
    assertEquals(
      execute(
        program,
        task("parameterExchange", Vec(buffer(out), KernelTask.Argument.Local(16L)), local = testDimensions(4)),
        memory
      ),
      Right(())
    )
    assertEquals(words(memory, out, 0, 4), Vec(11L, 10L, 13L, 12L))
  }

  test("a fenced exchange through CrossWorkgroup memory runs the lanes in step") {
    val memory  = RegionMemory()
    val tile    = memory.allocate(16L)
    val out     = memory.allocate(16L)
    val program = load(globalExchange).value
    assertEquals(
      execute(program, task("globalExchange", Vec(buffer(tile), buffer(out)), local = testDimensions(4)), memory),
      Right(())
    )
    assertEquals(words(memory, out, 0, 4), Vec(11L, 10L, 13L, 12L))
  }
}
