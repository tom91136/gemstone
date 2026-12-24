package net.kurobako.gemstone.isa.spirv

import fixtures.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*
import net.kurobako.gemstone.vm.*

class PartialSubgroupSuite extends Suite {

  test("OpSubgroupShuffleINTEL resolves among the invocations that did not return") {
    val module = spv"""
      OpCapability Addresses
      OpCapability Kernel
      OpCapability SubgroupShuffleINTEL
      OpExtension "SPV_INTEL_subgroups"
      OpMemoryModel Physical64 OpenCL
      OpEntryPoint Kernel %main "partial" %lid
      OpDecorate %lid BuiltIn LocalInvocationIndex
      %void = OpTypeVoid
      %bool = OpTypeBool
      %uint = OpTypeInt 32 0
      %uint_ptr = OpTypePointer CrossWorkgroup %uint
      %lid_ptr = OpTypePointer Input %uint
      %lid = OpVariable %lid_ptr Input
      %fn = OpTypeFunction %void %uint_ptr
      %one = OpConstant %uint 1
      %four = OpConstant %uint 4
      %sixteen = OpConstant %uint 16
      %main = OpFunction %void None %fn
      %out = OpFunctionParameter %uint_ptr
      %entry = OpLabel
      %lane = OpLoad %uint %lid
      %early = OpULessThan %bool %lane %sixteen
      OpBranchConditional %early %active %done
      %active = OpLabel
      %peer = OpBitwiseXor %uint %lane %one
      %value = OpIAdd %uint %lane %four
      %shuffled = OpSubgroupShuffleINTEL %uint %value %peer
      %slot = OpPtrAccessChain %uint_ptr %out %lane
      OpStore %slot %shuffled
      OpReturn
      %done = OpLabel
      OpReturn
      OpFunctionEnd
    """
    val memory = RegionMemory()
    val out    = memory.allocate(128L)
    assertEquals(run(module, "partial", memory, Vec(buffer(out)), local = testDimensions(32)), Right(()))
    val expected = (0 until 32).map(lane => if (lane < 16) ((lane ^ 1) + 4).toLong else 0L)
    assertEquals((0 until 32).map(lane => word(memory, out, lane * 4)), expected)
  }

  private def segment(entry: String, width: Int, body: String): Module = spv"""
    $openCL
    OpEntryPoint Kernel %main "$entry" %lid
    OpDecorate %lid BuiltIn LocalInvocationIndex
    %void = OpTypeVoid
    %bool = OpTypeBool
    %uint = OpTypeInt 32 0
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %shared_ptr = OpTypePointer Workgroup %uint
    %lid_ptr = OpTypePointer Input %uint
    %length = OpConstant %uint 32
    %tile_t = OpTypeArray %uint %length
    %tile_ptr = OpTypePointer Workgroup %tile_t
    %tile = OpVariable %tile_ptr Workgroup
    %lid = OpVariable %lid_ptr Input
    %fn = OpTypeFunction %void %uint_ptr
    %one = OpConstant %uint 1
    %width = OpConstant %uint $width
    %workgroup = OpConstant %uint 2
    %subgroup = OpConstant %uint 3
    %semantics = OpConstant %uint 0x310
    %main = OpFunction %void None %fn
    %out = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    %lane = OpLoad %uint %lid
    %own = OpAccessChain %shared_ptr %tile %lane
    OpStore %own %lane
    $body
    %next = OpIAdd %uint %lane %one
    %next_mod = OpUMod %uint %next %width
    %other = OpAccessChain %shared_ptr %tile %next_mod
    %value = OpLoad %uint %other
    %slot = OpPtrAccessChain %uint_ptr %out %lane
    OpStore %slot %value
    OpReturn
    OpFunctionEnd
  """

  private def strictRun(module: Module, memory: RegionMemory, out: AllocationId): StrictMonitor = {
    val checked = StrictMonitor(_ => Right(()))
    assertEquals(
      execute(
        load(module).value,
        task("segment", Vec(buffer(out)), local = testDimensions(32)),
        memory,
        TaskControl(strict = Some(checked))
      ),
      Right(())
    )
    checked
  }

  for (width <- Seq(2, 4, 8, 16))
    test(s"a Subgroup control barrier reached by $width of 32 invocations reports the divergence in strict mode") {
      val module = segment(
        "segment",
        width,
        """
          %inside = OpULessThan %bool %lane %width
          OpSelectionMerge %merge None
          OpBranchConditional %inside %taken %merge
          %taken = OpLabel
          OpControlBarrier %subgroup %subgroup %semantics
          OpBranch %merge
          %merge = OpLabel
        """
      )
      val memory   = RegionMemory()
      val out      = memory.allocate(128L)
      val checked  = strictRun(module, memory, out)
      val findings = checked.reports.filter(_.kind == StrictMonitor.Kind.BarrierDivergence)
      assertEquals(findings.size, 1, checked.reports.map(_.describe).toString)
      assert(findings.head.detail.contains("OpControlBarrier"), findings.head.describe)
      assert(findings.head.detail.contains("Subgroup scope"), findings.head.describe)
    }

  for (width <- Seq(2, 8, 16))
    test(s"a Subgroup control barrier after $width invocations returned reports the divergence in strict mode") {
      val module = segment(
        "segment",
        width,
        """
          %early = OpUGreaterThanEqual %bool %lane %width
          OpSelectionMerge %merge None
          OpBranchConditional %early %merge %joined
          %merge = OpLabel
          OpReturn
          %joined = OpLabel
          OpControlBarrier %subgroup %subgroup %semantics
        """
      )
      val memory   = RegionMemory()
      val out      = memory.allocate(128L)
      val checked  = strictRun(module, memory, out)
      val findings = checked.reports.filter(_.kind == StrictMonitor.Kind.BarrierDivergence)
      assertEquals(findings.size, 1, checked.reports.map(_.describe).toString)
      assert(findings.head.detail.contains("OpControlBarrier"), findings.head.describe)
    }

  test("a Workgroup control barrier ignores the invocations beyond 16 that returned") {
    val module = segment(
      "segment",
      16,
      """
        %early = OpUGreaterThanEqual %bool %lane %width
        OpSelectionMerge %merge None
        OpBranchConditional %early %merge %joined
        %merge = OpLabel
        OpReturn
        %joined = OpLabel
        OpControlBarrier %workgroup %workgroup %semantics
      """
    )
    val memory = RegionMemory()
    val out    = memory.allocate(128L)
    assertEquals(run(module, "segment", memory, Vec(buffer(out)), local = testDimensions(32)), Right(()))
    for (lane <- 0 until 16)
      assertEquals(word(memory, out, lane * 4), ((lane + 1) % 16).toLong, s"lane $lane")
  }

  test("a Workgroup control barrier reached after 16 invocations returned reports the divergence in strict mode") {
    val module = segment(
      "segment",
      16,
      """
        %early = OpUGreaterThanEqual %bool %lane %width
        OpSelectionMerge %merge None
        OpBranchConditional %early %merge %joined
        %merge = OpLabel
        OpReturn
        %joined = OpLabel
        OpControlBarrier %workgroup %workgroup %semantics
      """
    )
    val memory   = RegionMemory()
    val out      = memory.allocate(128L)
    val checked  = strictRun(module, memory, out)
    val findings = checked.reports.filter(_.kind == StrictMonitor.Kind.BarrierDivergence)
    assertEquals(findings.size, 1, checked.reports.map(_.describe).toString)
    assert(findings.head.detail.contains("OpControlBarrier"), findings.head.describe)
    assert(findings.head.detail.contains("Workgroup scope"), findings.head.describe)
  }

  test("a Workgroup control barrier that every invocation reaches reports nothing in strict mode") {
    val module = segment(
      "segment",
      32,
      """
        OpControlBarrier %workgroup %workgroup %semantics
      """
    )
    val memory  = RegionMemory()
    val out     = memory.allocate(128L)
    val checked = strictRun(module, memory, out)
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("subgroup operations resolve among the invocations of a partitioned sub-group") {
    val module = spv"""
      ${openCLWith(
        "OpCapability Groups\nOpCapability GroupNonUniformPartitionedEXT\nOpCapability SubgroupShuffleINTEL",
        "OpExtension \"SPV_INTEL_subgroups\"\nOpExtension \"SPV_EXT_shader_subgroup_partitioned\""
      )}
      OpEntryPoint Kernel %main "partitioned" %lid
      OpDecorate %lid BuiltIn LocalInvocationIndex
      %void = OpTypeVoid
      %bool = OpTypeBool
      %uint = OpTypeInt 32 0
      %uint4 = OpTypeVector %uint 4
      %uint_ptr = OpTypePointer CrossWorkgroup %uint
      %lid_ptr = OpTypePointer Input %uint
      %lid = OpVariable %lid_ptr Input
      %fn = OpTypeFunction %void %uint_ptr
      %one = OpConstant %uint 1
      %two = OpConstant %uint 2
      %three = OpConstant %uint 3
      %eight = OpConstant %uint 8
      %twenty_four = OpConstant %uint 24
      %subgroup = OpConstant %uint 3
      %main = OpFunction %void None %fn
      %out = OpFunctionParameter %uint_ptr
      %entry = OpLabel
      %lane = OpLoad %uint %lid
      %early = OpUGreaterThanEqual %bool %lane %twenty_four
      OpSelectionMerge %merge None
      OpBranchConditional %early %merge %joined
      %joined = OpLabel
      %total = OpGroupIAdd %uint %subgroup Reduce %lane
      %segment = OpUDiv %uint %lane %eight
      %masks = OpGroupNonUniformPartitionEXT %uint4 %segment
      %word = OpCompositeExtract %uint %masks 0
      %peer = OpBitwiseXor %uint %lane %one
      %other = OpSubgroupShuffleINTEL %uint %lane %peer
      %slot = OpIMul %uint %lane %three
      %total_slot = OpPtrAccessChain %uint_ptr %out %slot
      OpStore %total_slot %total
      %mask_index = OpIAdd %uint %slot %one
      %mask_slot = OpPtrAccessChain %uint_ptr %out %mask_index
      OpStore %mask_slot %word
      %other_index = OpIAdd %uint %slot %two
      %other_slot = OpPtrAccessChain %uint_ptr %out %other_index
      OpStore %other_slot %other
      OpBranch %merge
      %merge = OpLabel
      OpReturn
      OpFunctionEnd
    """
    val memory = RegionMemory()
    val out    = memory.allocate(384L)
    assertEquals(run(module, "partitioned", memory, Vec(buffer(out)), local = testDimensions(32)), Right(()))
    for (lane <- 0 until 24) {
      val slot = lane * 3
      assertEquals(word(memory, out, slot * 4), 276L, s"lane $lane total")
      assertEquals(word(memory, out, (slot + 1) * 4), 0xffL << (8 * (lane / 8)), s"lane $lane mask")
      assertEquals(word(memory, out, (slot + 2) * 4), (lane ^ 1).toLong, s"lane $lane shuffle")
    }
  }

  test("a collective of one loop iteration is not combined with another iteration's") {
    val module = spv"""
      ${openCLWith("OpCapability Groups")}
      OpEntryPoint Kernel %main "iterations" %lid
      OpDecorate %lid BuiltIn LocalInvocationIndex
      %void = OpTypeVoid
      %bool = OpTypeBool
      %uint = OpTypeInt 32 0
      %uint_ptr = OpTypePointer CrossWorkgroup %uint
      %lid_ptr = OpTypePointer Input %uint
      %lid = OpVariable %lid_ptr Input
      %fn = OpTypeFunction %void %uint_ptr
      %zero = OpConstant %uint 0
      %one = OpConstant %uint 1
      %two = OpConstant %uint 2
      %subgroup = OpConstant %uint 3
      %main = OpFunction %void None %fn
      %out = OpFunctionParameter %uint_ptr
      %entry = OpLabel
      %lane = OpLoad %uint %lid
      %high = OpUGreaterThanEqual %bool %lane %two
      OpBranchConditional %high %exit %header
      %header = OpLabel
      %i = OpPhi %uint %zero %entry %next %continue
      OpLoopMerge %exit %continue None
      OpSelectionMerge %merge None
      %first = OpIEqual %bool %i %zero
      %not_zero = OpINotEqual %bool %lane %zero
      %skip = OpLogicalAnd %bool %first %not_zero
      OpBranchConditional %skip %continue %body
      %body = OpLabel
      %sum = OpGroupIAdd %uint %subgroup Reduce %lane
      %doubled = OpIAdd %uint %i %i
      %slot_index = OpIAdd %uint %doubled %lane
      %slot = OpPtrAccessChain %uint_ptr %out %slot_index
      OpStore %slot %sum
      OpBranch %merge
      %merge = OpLabel
      OpBranch %continue
      %continue = OpLabel
      %next = OpIAdd %uint %i %one
      %again = OpULessThan %bool %next %two
      OpBranchConditional %again %header %exit
      %exit = OpLabel
      OpReturn
      OpFunctionEnd
    """
    val memory = RegionMemory()
    val out    = memory.allocate(128L)
    assertEquals(run(module, "iterations", memory, Vec(buffer(out)), local = testDimensions(32)), Right(()))
    assertEquals(word(memory, out, 0), 0L, "iteration 0, lane 0")
    assertEquals(word(memory, out, 8), 1L, "iteration 1, lane 0")
    assertEquals(word(memory, out, 12), 1L, "iteration 1, lane 1")
  }

  test("a parked lane of one loop iteration does not join another iteration's tangle") {
    val module = spv"""
      ${openCLWith("OpCapability Groups\nOpCapability GroupNonUniformBallot")}
      OpEntryPoint Kernel %main "parked" %lid
      OpDecorate %lid BuiltIn LocalInvocationIndex
      %void = OpTypeVoid
      %bool = OpTypeBool
      %uint = OpTypeInt 32 0
      %uint_ptr = OpTypePointer CrossWorkgroup %uint
      %lid_ptr = OpTypePointer Input %uint
      %lid = OpVariable %lid_ptr Input
      %fn = OpTypeFunction %void %uint_ptr
      %zero = OpConstant %uint 0
      %one = OpConstant %uint 1
      %two = OpConstant %uint 2
      %three = OpConstant %uint 3
      %subgroup = OpConstant %uint 3
      %main = OpFunction %void None %fn
      %out = OpFunctionParameter %uint_ptr
      %entry = OpLabel
      %lane = OpLoad %uint %lid
      %high = OpUGreaterThanEqual %bool %lane %three
      OpBranchConditional %high %exit %header
      %header = OpLabel
      %i = OpPhi %uint %zero %entry %next %continue
      OpLoopMerge %exit %continue None
      OpSelectionMerge %merge None
      %first = OpIEqual %bool %i %zero
      %not_zero = OpINotEqual %bool %lane %zero
      %skip = OpLogicalAnd %bool %first %not_zero
      %is_two = OpIEqual %bool %lane %two
      %park = OpLogicalAnd %bool %skip %is_two
      OpBranchConditional %park %inner %dispatch
      %inner = OpLabel
      %show = OpIEqual %bool %i %three
      OpSelectionMerge %inner_merge None
      OpBranchConditional %show %dead %inner_merge
      %dead = OpLabel
      %unused = OpGroupNonUniformBroadcast %uint %subgroup %lane %zero
      OpBranch %inner_merge
      %inner_merge = OpLabel
      OpBranch %merge
      %dispatch = OpLabel
      OpBranchConditional %skip %continue %body
      %body = OpLabel
      %sum = OpGroupIAdd %uint %subgroup Reduce %lane
      %doubled = OpIAdd %uint %i %i
      %slot_index = OpIAdd %uint %doubled %lane
      %slot = OpPtrAccessChain %uint_ptr %out %slot_index
      OpStore %slot %sum
      OpBranch %merge
      %merge = OpLabel
      OpBranch %continue
      %continue = OpLabel
      %next = OpIAdd %uint %i %one
      %again = OpULessThan %bool %next %two
      OpBranchConditional %again %header %exit
      %exit = OpLabel
      OpReturn
      OpFunctionEnd
    """
    val memory = RegionMemory()
    val out    = memory.allocate(128L)
    assertEquals(run(module, "parked", memory, Vec(buffer(out)), local = testDimensions(32)), Right(()))
    assertEquals(word(memory, out, 0), 0L, "iteration 0, lane 0")
    assertEquals(word(memory, out, 8), 3L, "iteration 1, lane 0")
    assertEquals(word(memory, out, 12), 3L, "iteration 1, lane 1")
    assertEquals(word(memory, out, 16), 3L, "iteration 1, lane 2")
  }

  test("a shuffle waits for the invocations that have not returned instead of stalling") {
    val module = spv"""
      OpCapability Addresses
      OpCapability Kernel
      OpCapability SubgroupShuffleINTEL
      OpExtension "SPV_INTEL_subgroups"
      OpMemoryModel Physical64 OpenCL
      OpEntryPoint Kernel %main "converge" %lid
      OpDecorate %lid BuiltIn LocalInvocationIndex
      %void = OpTypeVoid
      %bool = OpTypeBool
      %uint = OpTypeInt 32 0
      %uint_ptr = OpTypePointer CrossWorkgroup %uint
      %lid_ptr = OpTypePointer Input %uint
      %lid = OpVariable %lid_ptr Input
      %fn = OpTypeFunction %void %uint_ptr
      %one = OpConstant %uint 1
      %three = OpConstant %uint 3
      %sixteen = OpConstant %uint 16
      %main = OpFunction %void None %fn
      %out = OpFunctionParameter %uint_ptr
      %entry = OpLabel
      %lane = OpLoad %uint %lid
      %early = OpUGreaterThanEqual %bool %lane %sixteen
      OpBranchConditional %early %done %joined
      %joined = OpLabel
      %peer = OpBitwiseXor %uint %lane %one
      OpBranch %header
      %header = OpLabel
      %count = OpPhi %uint %three %joined %next_count %body
      %data = OpPhi %uint %lane %joined %next_data %body
      %next_data = OpSubgroupShuffleINTEL %uint %data %peer
      %next_count = OpISub %uint %count %one
      %again = OpUGreaterThan %bool %count %one
      OpLoopMerge %exit %body None
      OpBranchConditional %again %body %exit
      %body = OpLabel
      OpBranch %header
      %exit = OpLabel
      %slot = OpPtrAccessChain %uint_ptr %out %lane
      OpStore %slot %next_data
      OpReturn
      %done = OpLabel
      OpReturn
      OpFunctionEnd
    """
    val memory  = RegionMemory()
    val out     = memory.allocate(128L)
    val program = load(module).value
    val launch  = task("converge", Vec(buffer(out)), local = testDimensions(32))
    assertEquals(execute(program, launch, memory, TaskControl(TaskControl.Limits(100000L))), Right(()))
    for (lane <- 0 until 16) assertEquals(word(memory, out, lane * 4), (lane ^ 1).toLong, s"lane $lane")
  }
  private def launch(
      module: Module,
      entry: String,
      lanes: Int,
      slots: Int = -1,
      schedule: ConcurrencySchedule = ConcurrencySchedule.Fixed
  )(using munit.Location): (RegionMemory, AllocationId) = {
    val memory  = RegionMemory()
    val bytes   = ((if (slots < 0) lanes else slots).toLong * 4L).refine[Long > 0].value
    val out     = memory.allocate(bytes)
    val name    = entry.refine[NonEmpty[String]].value
    val local   = testDimensions(lanes.refine[Int > 0].value)
    val program = load(module).value
    assertEquals(execute(program, task(name, Vec(buffer(out)), local = local), memory, schedule = schedule), Right(()))
    schedule match {
      case ConcurrencySchedule.Fixed =>
        val count = if (slots < 0) lanes else slots
        for (seed <- Seq(5L, 7L, 11L)) {
          val seededMemory = RegionMemory()
          val seededOut    = seededMemory.allocate(bytes)
          assertEquals(
            execute(
              program,
              task(name, Vec(buffer(seededOut)), local = local),
              seededMemory,
              schedule = ConcurrencySchedule.Random(seed)
            ),
            Right(()),
            s"seeded schedule $seed"
          )
          assertEquals(
            (0 until count).map(slot => word(seededMemory, seededOut, slot * 4)),
            (0 until count).map(slot => word(memory, out, slot * 4)),
            s"seeded schedule $seed"
          )
        }
      case _ => ()
    }
    (memory, out)
  }

  private def words(memory: RegionMemory, out: AllocationId, count: Int): Seq[Long] = (0 until count).map(slot =>
    word(memory, out, slot * 4)
  )

  private val declarations: String =
    """%void = OpTypeVoid
      |%bool = OpTypeBool
      |%uint = OpTypeInt 32 0
      |%uint_ptr = OpTypePointer CrossWorkgroup %uint
      |%lid_ptr = OpTypePointer Input %uint
      |%lid = OpVariable %lid_ptr Input
      |%main_fn = OpTypeFunction %void %uint_ptr
      |%zero = OpConstant %uint 0
      |%one = OpConstant %uint 1
      |%two = OpConstant %uint 2
      |%four = OpConstant %uint 4
      |%ten = OpConstant %uint 10
      |%subgroup = OpConstant %uint 3
      |""".stripMargin

  test("nested loops: identity keeps the outer iteration") {
    val module = spv"""
      ${openCLWith("OpCapability Groups")}
      OpEntryPoint Kernel %main "nested" %lid
      OpDecorate %lid BuiltIn LocalInvocationIndex
      $declarations
      %main = OpFunction %void None %main_fn
      %out = OpFunctionParameter %uint_ptr
      %entry = OpLabel
      %lane = OpLoad %uint %lid
      OpBranch %outer_header
      %outer_header = OpLabel
      %i = OpPhi %uint %zero %entry %next_i %outer_continue
      OpLoopMerge %outer_exit %outer_continue None
      OpBranch %inner_header
      %inner_header = OpLabel
      %j = OpPhi %uint %zero %outer_header %next_j %inner_continue
      OpLoopMerge %inner_exit %inner_continue None
      OpBranch %inner_test
      %inner_test = OpLabel
      %is_first = OpIEqual %bool %i %zero
      %is_lane0 = OpIEqual %bool %lane %zero
      %skip = OpLogicalAnd %bool %is_first %is_lane0
      OpSelectionMerge %inner_merge None
      OpBranchConditional %skip %inner_merge %inner_body
      %inner_body = OpLabel
      %tens = OpIMul %uint %i %ten
      %base = OpIAdd %uint %tens %j
      %value = OpIAdd %uint %base %lane
      %sum = OpGroupIAdd %uint %subgroup Reduce %value
      %slot_i = OpIMul %uint %i %four
      %slot_index = OpIAdd %uint %slot_i %lane
      %slot = OpPtrAccessChain %uint_ptr %out %slot_index
      OpStore %slot %sum
      OpBranch %inner_merge
      %inner_merge = OpLabel
      OpBranch %inner_continue
      %inner_continue = OpLabel
      %next_j = OpIAdd %uint %j %one
      %j_again = OpULessThan %bool %next_j %one
      OpBranchConditional %j_again %inner_header %inner_exit
      %inner_exit = OpLabel
      OpBranch %outer_continue
      %outer_continue = OpLabel
      %next_i = OpIAdd %uint %i %one
      %i_again = OpULessThan %bool %next_i %two
      OpBranchConditional %i_again %outer_header %outer_exit
      %outer_exit = OpLabel
      OpReturn
      OpFunctionEnd
    """
    val (memory, out) = launch(module, "nested", 4, slots = 8)
    assertEquals(words(memory, out, 8), Seq(0L, 6L, 6L, 6L, 46L, 46L, 46L, 46L))
  }

  test("call inside a loop: identity keeps the outer iteration") {
    val module = spv"""
      ${openCLWith("OpCapability Groups")}
      OpEntryPoint Kernel %main "callinloop" %lid
      OpDecorate %lid BuiltIn LocalInvocationIndex
      $declarations
      %body_fn = OpTypeFunction %void %uint_ptr %uint %uint
      %body = OpFunction %void None %body_fn
      %body_out = OpFunctionParameter %uint_ptr
      %body_value = OpFunctionParameter %uint
      %body_slot = OpFunctionParameter %uint
      %body_entry = OpLabel
      %body_sum = OpGroupIAdd %uint %subgroup Reduce %body_value
      %body_ptr = OpPtrAccessChain %uint_ptr %body_out %body_slot
      OpStore %body_ptr %body_sum
      OpReturn
      OpFunctionEnd
      %main = OpFunction %void None %main_fn
      %out = OpFunctionParameter %uint_ptr
      %entry = OpLabel
      %lane = OpLoad %uint %lid
      OpBranch %header
      %header = OpLabel
      %i = OpPhi %uint %zero %entry %next_i %continue
      OpLoopMerge %exit %continue None
      OpBranch %test
      %test = OpLabel
      %is_first = OpIEqual %bool %i %zero
      %is_lane0 = OpIEqual %bool %lane %zero
      %skip = OpLogicalAnd %bool %is_first %is_lane0
      OpSelectionMerge %merge None
      OpBranchConditional %skip %merge %call
      %call = OpLabel
      %tens = OpIMul %uint %i %ten
      %value = OpIAdd %uint %tens %lane
      %slot_i = OpIMul %uint %i %four
      %slot = OpIAdd %uint %slot_i %lane
      %called = OpFunctionCall %void %body %out %value %slot
      OpBranch %merge
      %merge = OpLabel
      OpBranch %continue
      %continue = OpLabel
      %next_i = OpIAdd %uint %i %one
      %again = OpULessThan %bool %next_i %two
      OpBranchConditional %again %header %exit
      %exit = OpLabel
      OpReturn
      OpFunctionEnd
    """
    val (memory, out) = launch(module, "callinloop", 4, slots = 8)
    assertEquals(words(memory, out, 8), Seq(0L, 6L, 6L, 6L, 46L, 46L, 46L, 46L))
  }

  test("a function called from two places keeps the call sites apart") {
    val module = spv"""
      ${openCLWith("OpCapability Groups")}
      OpEntryPoint Kernel %main "twocalls" %lid
      OpDecorate %lid BuiltIn LocalInvocationIndex
      $declarations
      %body_fn = OpTypeFunction %void %uint_ptr %uint %uint
      %body = OpFunction %void None %body_fn
      %body_out = OpFunctionParameter %uint_ptr
      %body_value = OpFunctionParameter %uint
      %body_slot = OpFunctionParameter %uint
      %body_entry = OpLabel
      %body_sum = OpGroupIAdd %uint %subgroup Reduce %body_value
      %body_ptr = OpPtrAccessChain %uint_ptr %body_out %body_slot
      OpStore %body_ptr %body_sum
      OpReturn
      OpFunctionEnd
      %main = OpFunction %void None %main_fn
      %out = OpFunctionParameter %uint_ptr
      %entry = OpLabel
      %lane = OpLoad %uint %lid
      %low = OpULessThan %bool %lane %two
      OpSelectionMerge %merge None
      OpBranchConditional %low %first %second
      %first = OpLabel
      %first_call = OpFunctionCall %void %body %out %lane %lane
      OpBranch %merge
      %second = OpLabel
      %second_call = OpFunctionCall %void %body %out %lane %lane
      OpBranch %merge
      %merge = OpLabel
      OpReturn
      OpFunctionEnd
    """
    val (memory, out) = launch(module, "twocalls", 4)
    assertEquals(words(memory, out, 4), Seq(1L, 1L, 5L, 5L))
  }

  test("recursion keeps each activation apart") {
    val module = spv"""
      ${openCLWith("OpCapability Groups")}
      OpEntryPoint Kernel %main "recursion" %lid
      OpDecorate %lid BuiltIn LocalInvocationIndex
      $declarations
      %rec_fn = OpTypeFunction %void %uint_ptr %uint %uint
      %rec = OpFunction %void None %rec_fn
      %r_out = OpFunctionParameter %uint_ptr
      %r_depth = OpFunctionParameter %uint
      %r_lane = OpFunctionParameter %uint
      %r_entry = OpLabel
      %d10 = OpIMul %uint %r_depth %ten
      %r_value = OpIAdd %uint %d10 %r_lane
      %r_sum = OpGroupIAdd %uint %subgroup Reduce %r_value
      %r_slot_i = OpIMul %uint %r_depth %four
      %r_slot = OpIAdd %uint %r_slot_i %r_lane
      %r_ptr = OpPtrAccessChain %uint_ptr %r_out %r_slot
      OpStore %r_ptr %r_sum
      %r_more = OpUGreaterThan %bool %r_depth %zero
      %r_first = OpIEqual %bool %r_lane %zero
      %r_recurse = OpLogicalAnd %bool %r_more %r_first
      OpSelectionMerge %r_merge None
      OpBranchConditional %r_recurse %r_call %r_merge
      %r_call = OpLabel
      %r_next = OpISub %uint %r_depth %one
      %r_called = OpFunctionCall %void %rec %r_out %r_next %r_lane
      OpBranch %r_merge
      %r_merge = OpLabel
      OpReturn
      OpFunctionEnd
      %main = OpFunction %void None %main_fn
      %out = OpFunctionParameter %uint_ptr
      %entry = OpLabel
      %lane = OpLoad %uint %lid
      %called = OpFunctionCall %void %rec %out %one %lane
      OpReturn
      OpFunctionEnd
    """
    val (memory, out) = launch(module, "recursion", 4, slots = 8)
    assertEquals(words(memory, out, 8), Seq(0L, 0L, 0L, 0L, 46L, 46L, 46L, 46L))
  }

  test("a loop with a different trip count per lane does not cross iterations") {
    val module = spv"""
      ${openCLWith("OpCapability Groups")}
      OpEntryPoint Kernel %main "trips" %lid
      OpDecorate %lid BuiltIn LocalInvocationIndex
      $declarations
      %main = OpFunction %void None %main_fn
      %out = OpFunctionParameter %uint_ptr
      %entry = OpLabel
      %lane = OpLoad %uint %lid
      %odd = OpUMod %uint %lane %two
      %trips = OpIAdd %uint %odd %one
      OpBranch %header
      %header = OpLabel
      %j = OpPhi %uint %zero %entry %next_j %continue
      OpLoopMerge %exit %continue None
      OpBranch %body
      %body = OpLabel
      %value = OpIMul %uint %lane %ten
      %value_j = OpIAdd %uint %value %j
      %sum = OpGroupIAdd %uint %subgroup Reduce %value_j
      %slot_j = OpIMul %uint %j %four
      %slot_index = OpIAdd %uint %slot_j %lane
      %slot = OpPtrAccessChain %uint_ptr %out %slot_index
      OpStore %slot %sum
      OpBranch %continue
      %continue = OpLabel
      %next_j = OpIAdd %uint %j %one
      %again = OpULessThan %bool %next_j %trips
      OpBranchConditional %again %header %exit
      %exit = OpLabel
      OpReturn
      OpFunctionEnd
    """
    val (memory, out) = launch(module, "trips", 4, slots = 8)
    assertEquals(words(memory, out, 8), Seq(60L, 60L, 60L, 60L, 0L, 42L, 0L, 42L))
  }

  test("continue and break keep the loop identity") {
    val module = spv"""
      ${openCLWith("OpCapability Groups")}
      OpEntryPoint Kernel %main "controls" %lid
      OpDecorate %lid BuiltIn LocalInvocationIndex
      $declarations
      %three = OpConstant %uint 3
      %main = OpFunction %void None %main_fn
      %out = OpFunctionParameter %uint_ptr
      %entry = OpLabel
      %lane = OpLoad %uint %lid
      OpBranch %header
      %header = OpLabel
      %i = OpPhi %uint %zero %entry %next_i %continue
      OpLoopMerge %exit %continue None
      OpBranch %test
      %test = OpLabel
      %skip_it = OpIEqual %bool %i %one
      %skip_lane = OpIEqual %bool %lane %zero
      %skip = OpLogicalAnd %bool %skip_it %skip_lane
      %break_it = OpIEqual %bool %i %two
      %break_lane = OpIEqual %bool %lane %one
      %stop = OpLogicalAnd %bool %break_it %break_lane
      OpSelectionMerge %merge1 None
      OpBranchConditional %skip %continue %check
      %check = OpLabel
      OpSelectionMerge %merge2 None
      OpBranchConditional %stop %exit %body
      %body = OpLabel
      %tens = OpIMul %uint %i %ten
      %value = OpIAdd %uint %tens %lane
      %sum = OpGroupIAdd %uint %subgroup Reduce %value
      %slot_i = OpIMul %uint %i %four
      %slot_index = OpIAdd %uint %slot_i %lane
      %slot = OpPtrAccessChain %uint_ptr %out %slot_index
      OpStore %slot %sum
      OpBranch %merge2
      %merge2 = OpLabel
      OpBranch %merge1
      %merge1 = OpLabel
      OpBranch %continue
      %continue = OpLabel
      %next_i = OpIAdd %uint %i %one
      %again = OpULessThan %bool %next_i %three
      OpBranchConditional %again %header %exit
      %exit = OpLabel
      OpReturn
      OpFunctionEnd
    """
    val (memory, out) = launch(module, "controls", 4, slots = 12)
    assertEquals(
      words(memory, out, 12),
      Seq(6L, 6L, 6L, 6L, 0L, 36L, 36L, 36L, 65L, 0L, 65L, 65L)
    )
  }

  test("switch arms that share a block form one tangle") {
    val module = spv"""
      ${openCLWith("OpCapability Groups")}
      OpEntryPoint Kernel %main "switch" %lid
      OpDecorate %lid BuiltIn LocalInvocationIndex
      $declarations
      %three = OpConstant %uint 3
      %six = OpConstant %uint 6
      %hundred = OpConstant %uint 100
      %main = OpFunction %void None %main_fn
      %out = OpFunctionParameter %uint_ptr
      %entry = OpLabel
      %lane = OpLoad %uint %lid
      %small = OpULessThan %bool %lane %six
      OpSelectionMerge %merge None
      OpBranchConditional %small %check %merge
      %check = OpLabel
      %arm = OpUMod %uint %lane %three
      OpSelectionMerge %switch_merge None
      OpSwitch %arm %default 0 %case0 1 %case1
      %case0 = OpLabel
      OpBranch %shared
      %case1 = OpLabel
      OpBranch %shared
      %default = OpLabel
      %value_d = OpIAdd %uint %hundred %lane
      %sum_d = OpGroupIAdd %uint %subgroup Reduce %value_d
      %slot_d = OpPtrAccessChain %uint_ptr %out %lane
      OpStore %slot_d %sum_d
      OpBranch %switch_merge
      %shared = OpLabel
      %value_s = OpIAdd %uint %hundred %lane
      %sum_s = OpGroupIAdd %uint %subgroup Reduce %value_s
      %slot_s = OpPtrAccessChain %uint_ptr %out %lane
      OpStore %slot_s %sum_s
      OpBranch %switch_merge
      %switch_merge = OpLabel
      OpBranch %merge
      %merge = OpLabel
      %final = OpGroupIAdd %uint %subgroup Reduce %lane
      %final_slot_index = OpIAdd %uint %lane %six
      %final_slot = OpPtrAccessChain %uint_ptr %out %final_slot_index
      OpStore %final_slot %final
      OpReturn
      OpFunctionEnd
    """
    val (memory, out) = launch(module, "switch", 6, slots = 12)
    assertEquals(
      words(memory, out, 12),
      Seq(408L, 408L, 207L, 408L, 408L, 207L, 15L, 15L, 15L, 15L, 15L, 15L)
    )
  }

  test("a collective after reconvergence sees every lane") {
    val module = spv"""
      ${openCLWith("OpCapability Groups\nOpCapability GroupNonUniformBallot")}
      OpEntryPoint Kernel %main "reconverge" %lid
      OpDecorate %lid BuiltIn LocalInvocationIndex
      $declarations
      %main = OpFunction %void None %main_fn
      %out = OpFunctionParameter %uint_ptr
      %entry = OpLabel
      %lane = OpLoad %uint %lid
      %low = OpULessThan %bool %lane %two
      OpSelectionMerge %merge None
      OpBranchConditional %low %taken %other
      %taken = OpLabel
      %dead = OpGroupNonUniformBroadcast %uint %subgroup %lane %zero
      OpBranch %merge
      %other = OpLabel
      OpBranch %merge
      %merge = OpLabel
      %sum = OpGroupIAdd %uint %subgroup Reduce %lane
      %slot = OpPtrAccessChain %uint_ptr %out %lane
      OpStore %slot %sum
      OpReturn
      OpFunctionEnd
    """
    val (memory, out) = launch(module, "reconverge", 4)
    assertEquals(words(memory, out, 4), Seq(6L, 6L, 6L, 6L))
  }

  test("a lane parked at a loop merge does not block the next iteration's collective") {
    val module = spv"""
      ${openCLWith("OpCapability Groups\nOpCapability GroupNonUniformBallot")}
      OpEntryPoint Kernel %main "parkloop" %lid
      OpDecorate %lid BuiltIn LocalInvocationIndex
      $declarations
      %main = OpFunction %void None %main_fn
      %out = OpFunctionParameter %uint_ptr
      %entry = OpLabel
      %lane = OpLoad %uint %lid
      OpBranch %outer_header
      %outer_header = OpLabel
      %i = OpPhi %uint %zero %entry %next_i %outer_continue
      OpLoopMerge %outer_exit %outer_continue None
      OpBranch %inner_header
      %inner_header = OpLabel
      %j = OpPhi %uint %zero %outer_header %next_j %inner_continue
      OpLoopMerge %inner_exit %inner_continue None
      OpBranch %inner_body
      %inner_body = OpLabel
      %value = OpGroupNonUniformBroadcast %uint %subgroup %lane %zero
      %slot = OpPtrAccessChain %uint_ptr %out %lane
      OpStore %slot %value
      OpBranch %inner_continue
      %inner_continue = OpLabel
      %next_j = OpIAdd %uint %j %one
      %is_lane0 = OpIEqual %bool %lane %zero
      %trips = OpSelect %uint %is_lane0 %two %one
      %again = OpULessThan %bool %next_j %trips
      OpBranchConditional %again %inner_header %inner_exit
      %inner_exit = OpLabel
      OpBranch %outer_continue
      %outer_continue = OpLabel
      %next_i = OpIAdd %uint %i %one
      %i_again = OpULessThan %bool %next_i %two
      OpBranchConditional %i_again %outer_header %outer_exit
      %outer_exit = OpLabel
      OpReturn
      OpFunctionEnd
    """
    val (memory, out) = launch(module, "parkloop", 4)
    assertEquals(words(memory, out, 4), Seq(0L, 0L, 0L, 0L))
  }

  test("a workgroup barrier after invocations returned reports in a seeded schedule") {
    val module = spv"""
      ${openCLWith()}
      OpEntryPoint Kernel %main "barrier" %lid
      OpDecorate %lid BuiltIn LocalInvocationIndex
      %void = OpTypeVoid
      %bool = OpTypeBool
      %uint = OpTypeInt 32 0
      %uint_ptr = OpTypePointer CrossWorkgroup %uint
      %lid_ptr = OpTypePointer Input %uint
      %lid = OpVariable %lid_ptr Input
      %fn = OpTypeFunction %void %uint_ptr
      %sixteen = OpConstant %uint 16
      %workgroup = OpConstant %uint 2
      %semantics = OpConstant %uint 0x310
      %main = OpFunction %void None %fn
      %out = OpFunctionParameter %uint_ptr
      %entry = OpLabel
      %lane = OpLoad %uint %lid
      %early = OpUGreaterThanEqual %bool %lane %sixteen
      OpSelectionMerge %merge None
      OpBranchConditional %early %merge %joined
      %merge = OpLabel
      OpReturn
      %joined = OpLabel
      OpControlBarrier %workgroup %workgroup %semantics
      OpReturn
      OpFunctionEnd
    """
    val memory  = RegionMemory()
    val out     = memory.allocate(128L)
    val checked = StrictMonitor(_ => Right(()))
    assertEquals(
      execute(
        load(module).value,
        task("barrier", Vec(buffer(out)), local = testDimensions(32)),
        memory,
        TaskControl(strict = Some(checked)),
        schedule = ConcurrencySchedule.Random(7L)
      ),
      Right(())
    )
    val findings = checked.reports.filter(_.kind == StrictMonitor.Kind.BarrierDivergence)
    assertEquals(findings.size, 1, checked.reports.map(_.describe).toString)
    assert(findings.head.detail.contains("OpControlBarrier"), findings.head.describe)
  }

  test("two barriers no lane can reconcile still fault") {
    val module = spv"""
      ${openCLWith()}
      OpEntryPoint Kernel %main "split" %lid
      OpDecorate %lid BuiltIn LocalInvocationIndex
      %void = OpTypeVoid
      %bool = OpTypeBool
      %uint = OpTypeInt 32 0
      %uint_ptr = OpTypePointer CrossWorkgroup %uint
      %lid_ptr = OpTypePointer Input %uint
      %lid = OpVariable %lid_ptr Input
      %fn = OpTypeFunction %void %uint_ptr
      %sixteen = OpConstant %uint 16
      %workgroup = OpConstant %uint 2
      %semantics = OpConstant %uint 0x310
      %main = OpFunction %void None %fn
      %out = OpFunctionParameter %uint_ptr
      %entry = OpLabel
      %lane = OpLoad %uint %lid
      %early = OpUGreaterThanEqual %bool %lane %sixteen
      OpSelectionMerge %merge None
      OpBranchConditional %early %left %right
      %left = OpLabel
      OpControlBarrier %workgroup %workgroup %semantics
      OpBranch %merge
      %right = OpLabel
      OpControlBarrier %workgroup %workgroup %semantics
      OpBranch %merge
      %merge = OpLabel
      OpReturn
      OpFunctionEnd
    """
    val memory = RegionMemory()
    val out    = memory.allocate(128L)
    val result = execute(load(module).value, task("split", Vec(buffer(out)), local = testDimensions(32)), memory)
    assert(result.isLeft, result.toString)
    assert(result.left.toOption.exists(_.description.contains("collective participation diverged")), result.toString)
    val sites = result.left.toOption.toSet.flatMap(fault =>
      "OpControlBarrier@%[0-9]+:[0-9]+".r.findAllIn(fault.description).toSet
    )
    assertEquals(sites.size, 2, result.toString)
  }

  test("subgroup sizes 1, 8, 16, 32 and 64 resolve a partial tangle") {
    for (size <- Seq(1, 8, 16, 32, 64)) {
      val module = spv"""
        ${openCLWith("OpCapability Groups\nOpCapability SubgroupDispatch")}
        OpEntryPoint Kernel %main "sizes" %lid
        OpExecutionMode %main SubgroupSize $size
        OpDecorate %lid BuiltIn LocalInvocationIndex
        %void = OpTypeVoid
        %bool = OpTypeBool
        %uint = OpTypeInt 32 0
        %uint_ptr = OpTypePointer CrossWorkgroup %uint
        %lid_ptr = OpTypePointer Input %uint
        %lid = OpVariable %lid_ptr Input
        %fn = OpTypeFunction %void %uint_ptr
        %twenty = OpConstant %uint 20
        %subgroup = OpConstant %uint 3
        %main = OpFunction %void None %fn
        %out = OpFunctionParameter %uint_ptr
        %entry = OpLabel
        %lane = OpLoad %uint %lid
        %early = OpUGreaterThanEqual %bool %lane %twenty
        OpSelectionMerge %merge None
        OpBranchConditional %early %merge %joined
        %joined = OpLabel
        %sum = OpGroupIAdd %uint %subgroup Reduce %lane
        %slot = OpPtrAccessChain %uint_ptr %out %lane
        OpStore %slot %sum
        OpBranch %merge
        %merge = OpLabel
        OpReturn
        OpFunctionEnd
      """
      val lanes         = 40
      val (memory, out) = launch(module, "sizes", lanes)
      for (lane <- 0 until 20) {
        val index    = lane / size
        val low      = index * size
        val high     = math.min((index + 1) * size, lanes)
        val expected = (low until high).filter(_ < 20).sum.toLong
        assertEquals(word(memory, out, lane * 4), expected, s"size $size lane $lane")
      }
    }
  }

  test("a later loop laid out first still waits for lanes from an earlier loop") {
    val module = spv"""
      ${openCLWith("OpCapability Groups")}
      OpEntryPoint Kernel %main "layout" %lid
      OpDecorate %lid BuiltIn LocalInvocationIndex
      $declarations
      %nine = OpConstant %uint 9
      %main = OpFunction %void None %main_fn
      %out = OpFunctionParameter %uint_ptr
      %entry = OpLabel
      %lane = OpLoad %uint %lid
      OpSelectionMerge %merge None
      OpSwitch %lane %case1 0 %case0
      %case1 = OpLabel
      OpBranch %b_header
      %b_header = OpLabel
      %bj = OpPhi %uint %zero %case1 %zero %a_exit %next_bj %b_continue
      OpLoopMerge %b_exit %b_continue None
      OpBranch %b_body
      %b_body = OpLabel
      %b_value = OpIAdd %uint %ten %lane
      %b_sum = OpGroupIAdd %uint %subgroup Reduce %b_value
      %b_slot = OpPtrAccessChain %uint_ptr %out %lane
      OpStore %b_slot %b_sum
      OpBranch %b_continue
      %b_continue = OpLabel
      %next_bj = OpIAdd %uint %bj %one
      %b_again = OpULessThan %bool %next_bj %one
      OpBranchConditional %b_again %b_header %b_exit
      %b_exit = OpLabel
      OpBranch %merge
      %merge = OpLabel
      OpReturn
      %case0 = OpLabel
      OpBranch %a_header
      %a_header = OpLabel
      %ai = OpPhi %uint %zero %case0 %next_ai %a_continue
      OpLoopMerge %a_exit %a_continue None
      OpBranch %a_body
      %a_body = OpLabel
      %a_value = OpIAdd %uint %ai %lane
      %a_sum = OpGroupIAdd %uint %subgroup Reduce %a_value
      OpBranch %a_continue
      %a_continue = OpLabel
      %next_ai = OpIAdd %uint %ai %one
      %is_lane0 = OpIEqual %bool %lane %zero
      %trips = OpSelect %uint %is_lane0 %nine %one
      %a_again = OpULessThan %bool %next_ai %trips
      OpBranchConditional %a_again %a_header %a_exit
      %a_exit = OpLabel
      OpBranch %b_header
      OpFunctionEnd
    """
    val (memory, out) = launch(module, "layout", 4)
    assertEquals(words(memory, out, 4), Seq(46L, 46L, 46L, 46L))
  }

  test("nested calls inside two loops keep each loop iteration") {
    val module = spv"""
      ${openCLWith("OpCapability Groups")}
      OpEntryPoint Kernel %main "nestedcalls" %lid
      OpDecorate %lid BuiltIn LocalInvocationIndex
      $declarations
      %hundred = OpConstant %uint 100
      %eight = OpConstant %uint 8
      %body_fn = OpTypeFunction %void %uint_ptr %uint %uint
      %body = OpFunction %void None %body_fn
      %body_out = OpFunctionParameter %uint_ptr
      %body_value = OpFunctionParameter %uint
      %body_slot = OpFunctionParameter %uint
      %body_entry = OpLabel
      %body_sum = OpGroupIAdd %uint %subgroup Reduce %body_value
      %body_ptr = OpPtrAccessChain %uint_ptr %body_out %body_slot
      OpStore %body_ptr %body_sum
      OpReturn
      OpFunctionEnd
      %main = OpFunction %void None %main_fn
      %out = OpFunctionParameter %uint_ptr
      %entry = OpLabel
      %lane = OpLoad %uint %lid
      OpBranch %outer_header
      %outer_header = OpLabel
      %o = OpPhi %uint %zero %entry %next_o %outer_continue
      OpLoopMerge %outer_exit %outer_continue None
      OpBranch %inner_header
      %inner_header = OpLabel
      %j = OpPhi %uint %zero %outer_header %next_j %inner_continue
      OpLoopMerge %inner_exit %inner_continue None
      %hundred_o = OpIMul %uint %o %hundred
      %ten_j = OpIMul %uint %j %ten
      %base = OpIAdd %uint %hundred_o %ten_j
      %value = OpIAdd %uint %base %lane
      %eight_o = OpIMul %uint %o %eight
      %four_j = OpIMul %uint %j %four
      %slot_base = OpIAdd %uint %eight_o %four_j
      %slot_index = OpIAdd %uint %slot_base %lane
      %called = OpFunctionCall %void %body %out %value %slot_index
      OpBranch %inner_continue
      %inner_continue = OpLabel
      %next_j = OpIAdd %uint %j %one
      %j_again = OpULessThan %bool %next_j %two
      OpBranchConditional %j_again %inner_header %inner_exit
      %inner_exit = OpLabel
      OpBranch %outer_continue
      %outer_continue = OpLabel
      %next_o = OpIAdd %uint %o %one
      %o_again = OpULessThan %bool %next_o %two
      OpBranchConditional %o_again %outer_header %outer_exit
      %outer_exit = OpLabel
      OpReturn
      OpFunctionEnd
    """
    val (memory, out) = launch(module, "nestedcalls", 4, slots = 16)
    assertEquals(
      words(memory, out, 16),
      Seq(6L, 6L, 6L, 6L, 46L, 46L, 46L, 46L, 406L, 406L, 406L, 406L, 446L, 446L, 446L, 446L)
    )
  }

  test("a loop without OpLoopMerge keeps its iterations apart") {
    val module = spv"""
      ${openCLWith("OpCapability Groups")}
      OpEntryPoint Kernel %main "unstructured" %lid
      OpDecorate %lid BuiltIn LocalInvocationIndex
      $declarations
      %main = OpFunction %void None %main_fn
      %out = OpFunctionParameter %uint_ptr
      %entry = OpLabel
      %lane = OpLoad %uint %lid
      OpBranch %header
      %header = OpLabel
      %j = OpPhi %uint %zero %entry %next_j %continue
      %is_first = OpIEqual %bool %j %zero
      %is_lane0 = OpIEqual %bool %lane %zero
      %skip = OpLogicalAnd %bool %is_first %is_lane0
      OpSelectionMerge %merge None
      OpBranchConditional %skip %merge %body
      %body = OpLabel
      %tens = OpIMul %uint %j %ten
      %value = OpIAdd %uint %tens %lane
      %sum = OpGroupIAdd %uint %subgroup Reduce %value
      %slot_j = OpIMul %uint %j %four
      %slot_index = OpIAdd %uint %slot_j %lane
      %slot = OpPtrAccessChain %uint_ptr %out %slot_index
      OpStore %slot %sum
      OpBranch %merge
      %merge = OpLabel
      OpBranch %continue
      %continue = OpLabel
      %next_j = OpIAdd %uint %j %one
      %again = OpULessThan %bool %next_j %two
      OpBranchConditional %again %header %exit
      %exit = OpLabel
      OpReturn
      OpFunctionEnd
    """
    val (memory, out) = launch(module, "unstructured", 4, slots = 8)
    assertEquals(words(memory, out, 8), Seq(0L, 6L, 6L, 6L, 46L, 46L, 46L, 46L))
  }

  private def sameBlockCollective(kind: String, name: String): String =
    if (kind == "group") s"%$name = OpGroupIAdd %uint %subgroup Reduce %lane"
    else s"%$name = OpGroupNonUniformIAdd %uint %subgroup Reduce %lane"

  private def sameBlockCapabilities(kind: String): String =
    if (kind == "group") "OpCapability Groups" else "OpCapability GroupNonUniformArithmetic"

  private def sameBlockCaller(kind: String, entry: String, loop: Boolean): Module = {
    val second     = sameBlockCollective(kind, "second")
    val loopHeader =
      if (!loop) ""
      else """
        OpBranch %header
        %header = OpLabel
        %i = OpPhi %uint %zero %entry %next_i %continue
        OpLoopMerge %exit %continue None
      """
    val loopTail =
      if (!loop) ""
      else """
        OpBranch %continue
        %continue = OpLabel
        %next_i = OpIAdd %uint %i %one
        %i_again = OpULessThan %bool %next_i %two
        OpBranchConditional %i_again %header %exit
        %exit = OpLabel
      """
    spv"""
      ${openCLWith(sameBlockCapabilities(kind))}
      OpEntryPoint Kernel %main "$entry" %lid
      OpDecorate %lid BuiltIn LocalInvocationIndex
      %void = OpTypeVoid
      %bool = OpTypeBool
      %uint = OpTypeInt 32 0
      %uint_ptr = OpTypePointer CrossWorkgroup %uint
      %lid_ptr = OpTypePointer Input %uint
      %lid = OpVariable %lid_ptr Input
      %fn = OpTypeFunction %void %uint_ptr
      %f_fn = OpTypeFunction %void %bool
      %zero = OpConstant %uint 0
      %one = OpConstant %uint 1
      %two = OpConstant %uint 2
      %four = OpConstant %uint 4
      %subgroup = OpConstant %uint 3
      %main = OpFunction %void None %fn
      %out = OpFunctionParameter %uint_ptr
      %entry = OpLabel
      %lane = OpLoad %uint %lid
      $loopHeader
      %is0 = OpIEqual %bool %lane %zero
      %called = OpFunctionCall %void %f %is0
      $second
      ${
        if (loop)
          "%slot_i = OpIMul %uint %i %four\n%slot_base = OpIAdd %uint %slot_i %lane\n%slot = OpPtrAccessChain %uint_ptr %out %slot_base"
        else "%slot = OpPtrAccessChain %uint_ptr %out %lane"
      }
      OpStore %slot %second
      $loopTail
      OpReturn
      OpFunctionEnd
      %f = OpFunction %void None %f_fn
      %flag = OpFunctionParameter %bool
      %f_entry = OpLabel
      OpSelectionMerge %f_merge None
      OpBranchConditional %flag %f_taken %f_merge
      %f_taken = OpLabel
      ${sameBlockCollective(kind, "first")}
      OpBranch %f_merge
      %f_merge = OpLabel
      OpReturn
      OpFunctionEnd
    """
  }

  for (kind <- Seq("group", "nonuniform"))
    test(s"a $kind collective in a callee does not wait for lanes past it in the same block") {
      val (memory, out) = launch(sameBlockCaller(kind, "samedirect", loop = false), "samedirect", 4)
      assertEquals(words(memory, out, 4), Seq(6L, 6L, 6L, 6L))
    }

  for (kind <- Seq("group", "nonuniform"))
    test(s"a $kind collective of an earlier call is not combined with a later call in the same block") {
      val first  = sameBlockCollective(kind, "first")
      val second = sameBlockCollective(kind, "second")
      val module = spv"""
        ${openCLWith(sameBlockCapabilities(kind))}
        OpEntryPoint Kernel %main "twocallsoneblock" %lid
        OpDecorate %lid BuiltIn LocalInvocationIndex
        %void = OpTypeVoid
        %bool = OpTypeBool
        %uint = OpTypeInt 32 0
        %uint_ptr = OpTypePointer CrossWorkgroup %uint
        %lid_ptr = OpTypePointer Input %uint
        %lid = OpVariable %lid_ptr Input
        %fn = OpTypeFunction %void %uint_ptr
        %f_fn = OpTypeFunction %void %bool
        %zero = OpConstant %uint 0
        %subgroup = OpConstant %uint 3
        %true = OpConstantTrue %bool
        %main = OpFunction %void None %fn
        %out = OpFunctionParameter %uint_ptr
        %entry = OpLabel
        %lane = OpLoad %uint %lid
        %is0 = OpIEqual %bool %lane %zero
        %called1 = OpFunctionCall %void %f %is0
        %called2 = OpFunctionCall %void %f %true
        $second
        %slot = OpPtrAccessChain %uint_ptr %out %lane
        OpStore %slot %second
        OpReturn
        OpFunctionEnd
        %f = OpFunction %void None %f_fn
        %flag = OpFunctionParameter %bool
        %f_entry = OpLabel
        OpSelectionMerge %f_merge None
        OpBranchConditional %flag %f_taken %f_merge
        %f_taken = OpLabel
        $first
        OpBranch %f_merge
        %f_merge = OpLabel
        OpReturn
        OpFunctionEnd
      """
      val (memory, out) = launch(module, "twocallsoneblock", 4)
      assertEquals(words(memory, out, 4), Seq(6L, 6L, 6L, 6L))
    }

  for (kind <- Seq("group", "nonuniform"))
    test(s"a $kind collective in a callee resolves inside a loop in the same block") {
      val (memory, out) = launch(sameBlockCaller(kind, "samedirectloop", loop = true), "samedirectloop", 4, slots = 8)
      assertEquals(words(memory, out, 8), Seq(6L, 6L, 6L, 6L, 6L, 6L, 6L, 6L))
    }

  private def mergeChain(entry: String, nested: Boolean): Module = {
    val outerHeader =
      if (!nested) ""
      else """
        OpBranch %o_header
        %o_header = OpLabel
        %oi = OpPhi %uint %zero %entry %next_oi %o_continue
        OpLoopMerge %o_exit %o_continue None
      """
    val outerTail =
      if (!nested) ""
      else """
        %o_continue = OpLabel
        %next_oi = OpIAdd %uint %oi %one
        %o_again = OpULessThan %bool %next_oi %two
        OpBranchConditional %o_again %o_header %o_exit
        %o_exit = OpLabel
      """
    val value = if (!nested) "%value = OpIAdd %uint %ten %lane"
    else "%hundred_oi = OpIMul %uint %oi %hundred\n%value = OpIAdd %uint %hundred_oi %ten_lane"
    val slot = if (!nested) "%slot = OpPtrAccessChain %uint_ptr %out %lane"
    else
      "%slot_oi = OpIMul %uint %oi %four\n%slot_index = OpIAdd %uint %slot_oi %lane\n%slot = OpPtrAccessChain %uint_ptr %out %slot_index"
    spv"""
      ${openCLWith("OpCapability Groups")}
      OpEntryPoint Kernel %main "$entry" %lid
      OpDecorate %lid BuiltIn LocalInvocationIndex
      $declarations
      %hundred = OpConstant %uint 100
      %main = OpFunction %void None %main_fn
      %out = OpFunctionParameter %uint_ptr
      %entry = OpLabel
      %lane = OpLoad %uint %lid
      $outerHeader
      %trips = OpIAdd %uint %lane %one
      OpBranch %a_header
      %a_header = OpLabel
      %ai = OpPhi %uint %zero %${if (nested) "o_header" else "entry"} %next_ai %a_continue
      OpLoopMerge %b_header %a_continue None
      OpBranch %a_body
      %a_body = OpLabel
      OpBranch %a_continue
      %a_continue = OpLabel
      %next_ai = OpIAdd %uint %ai %one
      %a_again = OpULessThan %bool %next_ai %trips
      OpBranchConditional %a_again %a_header %b_header
      %b_header = OpLabel
      %bi = OpPhi %uint %zero %a_continue %next_bi %b_continue
      OpLoopMerge %b_exit %b_continue None
      OpBranch %b_body
      %b_body = OpLabel
      %ten_lane = OpIAdd %uint %ten %lane
      $value
      %sum = OpGroupIAdd %uint %subgroup Reduce %value
      $slot
      OpStore %slot %sum
      OpBranch %b_continue
      %b_continue = OpLabel
      %next_bi = OpIAdd %uint %bi %one
      %b_again = OpULessThan %bool %next_bi %two
      OpBranchConditional %b_again %b_header %b_exit
      %b_exit = OpLabel
      $outerTail
      OpReturn
      OpFunctionEnd
    """
  }

  test("a loop whose merge is the next loop's header keeps the next loop's tangle together") {
    val (memory, out) = launch(mergeChain("mergechain", nested = false), "mergechain", 4)
    assertEquals(words(memory, out, 4), Seq(46L, 46L, 46L, 46L))
  }

  test("two merge-chained loops inside an outer loop keep the outer iteration") {
    val (memory, out) = launch(mergeChain("mergechainnested", nested = true), "mergechainnested", 4, slots = 8)
    assertEquals(words(memory, out, 8), Seq(46L, 46L, 46L, 46L, 446L, 446L, 446L, 446L))
  }

}
