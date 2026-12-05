package net.kurobako.gemstone.isa.spirv

import fixtures.*
import java.util.concurrent.atomic.AtomicInteger
import net.kurobako.gemstone.binary.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*
import net.kurobako.gemstone.vm.*

class ConcurrencyScheduleSuite extends Suite {
  import ConcurrencyScheduleKernels.*

  private val orderModule = spv"""
    $openCL
    OpEntryPoint Kernel %main "order" %builtin
    OpExecutionMode %main LocalSize 4 1 1
    OpDecorate %builtin BuiltIn GlobalInvocationId
    %void = OpTypeVoid
    %uint = OpTypeInt 32 0
    %ulong = OpTypeInt 64 0
    %id_vector = OpTypeVector %ulong 3
    %id_vector_ptr = OpTypePointer Input %id_vector
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %fn = OpTypeFunction %void %uint_ptr
    %workgroup = OpConstant %uint 2
    %semantics = OpConstant %uint 256
    %builtin = OpVariable %id_vector_ptr Input
    %main = OpFunction %void None %fn
    %out = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    %ids = OpLoad %id_vector %builtin
    %lane = OpCompositeExtract %ulong %ids 0
    %value = OpUConvert %uint %lane
    OpControlBarrier %workgroup %workgroup %semantics
    OpStore %out %value
    OpReturn
    OpFunctionEnd
  """

  private def runWithSchedule(schedule: ConcurrencySchedule): Int = {
    val memory  = RegionMemory()
    val region  = memory.allocate(4L)
    val program = load(orderModule).value
    assertEquals(
      execute(
        program,
        task(
          "order",
          Vec(KernelTask.Argument.Memory(region, 0L, Some(4L))),
          local = testDimensions(4)
        ),
        memory,
        schedule = schedule
      ),
      Right(())
    )
    LittleEndian.decodeInt32(memory.read(region, 0L, 4).value, 0)
  }

  test("invocation order in workgroup changes with seed and reproduces under same seed and fixed default") {
    val fixed    = runWithSchedule(ConcurrencySchedule.Fixed)
    val resSeed2 = runWithSchedule(ConcurrencySchedule.Random(2L))
    val repeated = ConcurrencySchedule.Random(3L)
    val resSeed3 = runWithSchedule(repeated)
    val repeat   = runWithSchedule(repeated)

    assertEquals(resSeed3, repeat)
    assertNotEquals(resSeed2, resSeed3)
    assertEquals(fixed, 3)
  }

  test("a workgroup barrier completes under many seeds") {
    for {
      seed <- 0L until 32L
      make <- Seq[Long => ConcurrencySchedule](ConcurrencySchedule.Random(_), ConcurrencySchedule.Pct(_, 3))
    } {
      val result = runWithSchedule(make(seed))
      assert(result >= 0 && result < 4, s"seed $seed gave $result")
    }
  }

  private val counterModule = spv"""
    $openCL
    OpEntryPoint Kernel %main "counter" %builtin
    OpExecutionMode %main LocalSize 4 1 1
    OpDecorate %builtin BuiltIn GlobalInvocationId
    %void = OpTypeVoid
    %uint = OpTypeInt 32 0
    %ulong = OpTypeInt 64 0
    %id_vector = OpTypeVector %ulong 3
    %id_vector_ptr = OpTypePointer Input %id_vector
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %fn = OpTypeFunction %void %uint_ptr
    %one = OpConstant %uint 1
    %builtin = OpVariable %id_vector_ptr Input
    %main = OpFunction %void None %fn
    %out = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    %count = OpLoad %uint %out
    %next = OpIAdd %uint %count %one
    OpStore %out %next
    OpReturn
    OpFunctionEnd
  """

  /** Invocation 0 stores 1 then 2 to word 0; invocation 1 ANDs `polls` loads of it into word 1, which is 1 only when
    * every load fell between the two stores.
    */
  private def depthTwoModule(polls: Int) = {
    val body = (1 to polls).map(i =>
      s"%v$i = OpLoad %uint %out\n    %a$i = OpBitwiseAnd %uint %a${i - 1} %v$i"
    ).mkString("\n    ")
    spv"""
    $openCL
    OpEntryPoint Kernel %main "depth_two" %builtin
    OpExecutionMode %main LocalSize 2 1 1
    OpDecorate %builtin BuiltIn GlobalInvocationId
    %void = OpTypeVoid
    %bool = OpTypeBool
    %uint = OpTypeInt 32 0
    %ulong = OpTypeInt 64 0
    %id_vector = OpTypeVector %ulong 3
    %id_vector_ptr = OpTypePointer Input %id_vector
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %fn = OpTypeFunction %void %uint_ptr
    %zero = OpConstant %uint 0
    %one = OpConstant %uint 1
    %two = OpConstant %uint 2
    %builtin = OpVariable %id_vector_ptr Input
    %main = OpFunction %void None %fn
    %out = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    %ids = OpLoad %id_vector %builtin
    %lane = OpCompositeExtract %ulong %ids 0
    %id = OpUConvert %uint %lane
    %is_writer = OpIEqual %bool %id %zero
    OpSelectionMerge %done None
    OpBranchConditional %is_writer %write %poll
    %write = OpLabel
    OpStore %out %one
    OpStore %out %two
    OpBranch %done
    %poll = OpLabel
    %slot = OpPtrAccessChain %uint_ptr %out %one
    %a0 = OpIAdd %uint %zero %one
    $body
    OpStore %slot %a$polls
    OpBranch %done
    %done = OpLabel
    OpReturn
    OpFunctionEnd
  """
  }

  private def cells(module: Module, name: NonEmpty[String], schedule: ConcurrencySchedule): (Int, Int) = {
    val memory  = RegionMemory()
    val region  = memory.allocate(8L)
    val program = load(module).value
    assertEquals(
      execute(
        program,
        task(
          name,
          Vec(KernelTask.Argument.Memory(region, 0L, Some(8L))),
          local = testDimensions(if (name == "counter") 4 else 2)
        ),
        memory,
        schedule = schedule
      ),
      Right(())
    )
    val bytes = memory.read(region, 0L, 8).value
    (LittleEndian.decodeInt32(bytes, 0), LittleEndian.decodeInt32(bytes, 4))
  }

  test("every opcode that reads, writes, or orders memory is a switch point and others are not") {
    val points = Seq(
      "OpLoad",
      "OpStore",
      "OpCopyMemory",
      "OpCopyMemorySized",
      "OpMemoryBarrier",
      "OpAtomicIAdd",
      "OpAtomicCompareExchange",
      "OpAtomicFlagClear",
      "OpImageRead",
      "OpImageWrite",
      "OpImageFetch",
      "OpImageSampleImplicitLod",
      "OpImageSampleExplicitLod",
      "OpImageSampleDrefImplicitLod",
      "OpImageGather",
      "OpImageDrefGather",
      "OpImageSparseRead",
      "OpImageSparseSampleImplicitLod",
      "OpCooperativeMatrixLoadKHR",
      "OpCooperativeMatrixStoreKHR",
      "OpCooperativeMatrixLoadNV",
      "OpCooperativeMatrixStoreNV",
      "OpCooperativeVectorLoadNV",
      "OpCooperativeVectorStoreNV",
      "OpGroupAsyncCopy",
      "OpReadPipe",
      "OpWritePipe",
      "OpReservedReadPipe",
      "OpReservedWritePipe",
      "OpPredicatedLoadINTEL",
      "OpPredicatedStoreINTEL",
      "OpSubgroupBlockReadINTEL",
      "OpSubgroupBlockWriteINTEL",
      "OpSubgroupImageBlockReadINTEL",
      "OpTensorReadARM",
      "OpTensorWriteARM"
    )
    val others = Seq("OpIAdd", "OpImageQuerySize", "OpImageSparseTexelsResident", "OpAccessChain", "OpGroupWaitEvents")
    points.foreach(opcode => assert(VMLowering.isMemoryPoint(opcode), opcode))
    others.foreach(opcode => assert(!VMLowering.isMemoryPoint(opcode), opcode))
  }

  test("an unsynchronised counter loses an update under some seeded schedules and repeats under one seed") {
    val counts = (0L until 16L).map(seed => cells(counterModule, "counter", ConcurrencySchedule.Random(seed))._1)
    assert(counts.exists(_ < 4), s"no seed lost an update: $counts")
    assertEquals(
      counts,
      (0L until 16L).map(seed => cells(counterModule, "counter", ConcurrencySchedule.Random(seed))._1)
    )
    assertEquals(cells(counterModule, "counter", ConcurrencySchedule.Fixed)._1, 4)
  }

  test("PCT finds an ordering bug of depth two that random seeds rarely find") {
    val module                                                  = depthTwoModule(12)
    def found(schedule: Long => ConcurrencySchedule): Seq[Long] = (0L until 400L).filter(seed =>
      cells(module, "depth_two", schedule(seed))._2 == 1
    )
    val random = found(ConcurrencySchedule.Random(_))
    val pct    = found(ConcurrencySchedule.Pct(_, 2))
    assert(pct.nonEmpty, "PCT found no seed in 400")
    assert(pct.size > random.size, s"PCT found ${pct.size} seeds, random ${random.size}")
    assertEquals(pct, found(ConcurrencySchedule.Pct(_, 2)))
    assertEquals(cells(module, "depth_two", ConcurrencySchedule.Fixed)._2, 0)
  }

  private val workgroupOrderModule = spv"""
    $openCL
    OpEntryPoint Kernel %main "order" %workgroup
    OpExecutionMode %main LocalSize 1 1 1
    OpDecorate %workgroup BuiltIn WorkgroupId
    %void = OpTypeVoid
    %bool = OpTypeBool
    %uint = OpTypeInt 32 0
    %ulong = OpTypeInt 64 0
    %id_vector = OpTypeVector %uint 3
    %id_vector_ptr = OpTypePointer Input %id_vector
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %fn = OpTypeFunction %void %uint_ptr
    %three = OpConstant %uint 3
    %workgroup = OpVariable %id_vector_ptr Input
    %main = OpFunction %void None %fn
    %out = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    %ids = OpLoad %id_vector %workgroup
    %id = OpCompositeExtract %uint %ids 0
    %value = OpLoad %uint %out
    %scaled = OpIMul %uint %value %three
    %next = OpIAdd %uint %scaled %id
    OpStore %out %next
    OpReturn
    OpFunctionEnd
  """

  private def workgroupOrder(schedule: ConcurrencySchedule): Int = {
    val memory  = RegionMemory()
    val region  = memory.allocate(4L)
    val program = load(workgroupOrderModule).value
    assertEquals(
      execute(
        program,
        task(
          "order",
          Vec(buffer(region, 0L, Some(4L))),
          local = testDimensions(1),
          groups = testDimensions(2)
        ),
        memory,
        schedule = schedule
      ),
      Right(())
    )
    word(memory, region, 0).toInt
  }

  test("workgroup order changes with seed and reproduces under the same seed") {
    val fixed    = workgroupOrder(ConcurrencySchedule.Fixed)
    val outcomes = (0L until 8L).map(seed => workgroupOrder(ConcurrencySchedule.Random(seed)))

    assertEquals(outcomes, (0L until 8L).map(seed => workgroupOrder(ConcurrencySchedule.Random(seed))))
    assert(outcomes.distinct.size > 1, s"every seed gave the same result: $outcomes")
    assert(outcomes.contains(fixed), s"fixed gave $fixed, seeds gave $outcomes")
  }

  test("a workgroup spinning on a flag another sets completes under several seeds") {
    for {
      seed <- 0L to 3L
      make <- Seq[Long => ConcurrencySchedule](ConcurrencySchedule.Random(_), ConcurrencySchedule.Pct(_, 3))
    } {
      val memory  = RegionMemory()
      val region  = memory.allocate(8L)
      val program = load(spinModule()).value
      assertEquals(
        execute(
          program,
          task(
            "spin",
            Vec(buffer(region, 0L, Some(8L))),
            local = testDimensions(1),
            groups = testDimensions(2)
          ),
          memory,
          schedule = make(seed)
        ),
        Right(())
      )
      assertEquals(word(memory, region, 4), 1L)
    }
  }

  test("a seeded launch keeps no more workgroups resident than a processor holds") {
    for (make <- Seq[Long => ConcurrencySchedule](ConcurrencySchedule.Random(_), ConcurrencySchedule.Pct(_, 3))) {
      val memory  = RegionMemory()
      val region  = memory.allocate(8L)
      val program = load(residentModule).value
      assertEquals(
        execute(
          program,
          task(
            "resident",
            Vec(buffer(region, 0L, Some(8L))),
            local = testDimensions(1),
            groups = testDimensions(512)
          ),
          memory,
          schedule = make(5L)
        ),
        Right(())
      )
      val peak = word(memory, region, 4)
      assertEquals(word(memory, region, 0), 0L)
      assert(peak > 1L && peak <= Residents.Window, s"$peak of 512 workgroups were resident at once")
    }
  }

  test("a seeded launch of more workgroups than are resident still checks races and strict reads in late groups") {
    val races   = RaceMonitor(_ => Right(()))
    val strict  = StrictMonitor(_ => Right(()))
    val memory  = RegionMemory()
    val region  = memory.allocate(1024L)
    val program = load(plantedModule).value
    assertEquals(
      execute(
        program,
        task(
          "planted",
          Vec(buffer(region, 0L, Some(1024L))),
          local = testDimensions(1),
          groups = testDimensions(256)
        ),
        memory,
        control = TaskControl(races = Some(races), strict = Some(strict)),
        schedule = ConcurrencySchedule.Random(3L)
      ),
      Right(())
    )
    val late = (group: Option[LaunchGeometry.Coordinates]) => group.exists(_.x.raw > Residents.Window)
    assert(
      races.reports.exists(race => late(race.first.group) && late(race.second.group)),
      races.reports.map(_.describe).toString
    )
    assert(
      strict.reports.exists(finding =>
        finding.kind == StrictMonitor.Kind.Uninitialised && finding.group.x.raw > Residents.Window
      ),
      strict.reports.map(_.describe).toString
    )
  }

  test("a seeded chain of release and acquire atomics frees each retired workgroup's clocks") {
    val races   = RaceMonitor(_ => Right(()))
    val memory  = RegionMemory()
    val region  = memory.allocate(8L)
    val program = load(chainModule).value
    assertEquals(
      execute(
        program,
        task("chain", Vec(buffer(region, 0L, Some(8L))), local = testDimensions(1), groups = testDimensions(2048)),
        memory,
        control = TaskControl(races = Some(races)),
        schedule = ConcurrencySchedule.Random(3L)
      ),
      Right(())
    )
    assertEquals(races.reports.map(_.describe), Vector.empty)
    assert(races.globalBytes > 32L * 2048L, s"${races.globalBytes}")
    assert(races.globalBytes < 16L * 1024L * 1024L, s"${races.globalBytes}")
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private class FirstSetter extends LaunchObserver {
    private var setterSeen       = false
    var waiterBeforeSetter: Long = 0L

    override def instruction(at: Fault.Location, state: ArchitecturalState): Either[Fault, Unit] = {
      if (!setterSeen) {
        if (at.workgroup.exists(_.x.raw == 1)) setterSeen = true
        else waiterBeforeSetter += 1
      }
      Right(())
    }
  }

  test("a seeded sweep bounds a workgroup to the same slice whatever its lane count") {
    val slice = 64 * 1024
    for {
      localSize <- Vector(64, 1024)
      seed      <- 0L to 7L
    } {
      val memory   = RegionMemory()
      val region   = memory.allocate(8L)
      val program  = load(spinModule(localSize)).value
      val observer = FirstSetter()
      val result   = execute(
        program,
        task(
          "spin",
          Vec(buffer(region, 0L, Some(8L))),
          local = testDimensions(localSize.refine[Int > 0].value),
          groups = testDimensions(2)
        ),
        memory,
        control = TaskControl(TaskControl.Limits(2000000L), Some(observer)),
        schedule = ConcurrencySchedule.Random(seed)
      )
      assertEquals(result, Right(()))
      assert(
        observer.waiterBeforeSetter <= slice,
        s"local size $localSize, seed $seed: waiter ran ${observer.waiterBeforeSetter} instructions " +
          s"before the setter, over the $slice instruction workgroup slice"
      )
      assertEquals(word(memory, region, 4), localSize.toLong)
    }
  }

  private class CountingRandom(seed: Long) extends ConcurrencySchedule.Random(seed) {
    val launchSchedules: AtomicInteger          = AtomicInteger()
    override def forLaunch: ConcurrencySchedule = {
      launchSchedules.incrementAndGet()
      super.forLaunch
    }
  }

  test("the launch order schedule is made once per launch, not once per sweep") {
    val memory   = RegionMemory()
    val region   = memory.allocate(8L)
    val program  = load(spinModule()).value
    val schedule = CountingRandom(7L)
    assertEquals(
      execute(
        program,
        task(
          "spin",
          Vec(buffer(region, 0L, Some(8L))),
          local = testDimensions(1),
          groups = testDimensions(2)
        ),
        memory,
        schedule = schedule
      ),
      Right(())
    )
    assertEquals(word(memory, region, 4), 1L)
    assertEquals(schedule.launchSchedules.get(), 1)
  }

  private def sharedExchange(body: String): Module = spv"""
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
    OpStore %own %lane
    $body
    %first = OpAccessChain %shared_ptr %tile %zero
    %value = OpLoad %uint %first
    OpStore %out %value
    OpReturn
    OpFunctionEnd
  """

  private def raceReports(schedule: ConcurrencySchedule, module: Module): Vector[String] = {
    val checked = RaceMonitor(_ => Right(()))
    val memory  = RegionMemory()
    val region  = memory.allocate(4L)
    assertEquals(
      execute(
        load(module).value,
        task("reduce", Vec(buffer(region, 0L, Some(4L))), local = testDimensions(64)),
        memory,
        TaskControl(races = Some(checked)),
        schedule = schedule
      ),
      Right(())
    )
    checked.reports.map(_.describe).toVector
  }

  test("race checking under a pct schedule reports an unordered shared exchange and not one behind a barrier") {
    val racy    = sharedExchange("")
    val ordered = sharedExchange("OpControlBarrier %workgroup %workgroup %semantics")
    for (seed <- 0L until 16L) {
      assert(raceReports(ConcurrencySchedule.Pct(seed, 2), racy).nonEmpty, s"seed $seed: no race reported")
      assertEquals(raceReports(ConcurrencySchedule.Pct(seed, 2), ordered), Vector.empty[String])
    }
  }
}
