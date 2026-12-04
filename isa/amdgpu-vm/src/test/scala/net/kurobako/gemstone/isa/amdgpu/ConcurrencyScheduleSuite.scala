package net.kurobako.gemstone.isa.amdgpu

import CodeKernels.*
import VMIR.*
import fixtures.*
import java.util.concurrent.atomic.AtomicInteger
import net.kurobako.gemstone.binary.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*
import net.kurobako.gemstone.vm.*
import net.kurobako.gemstone.vm.LaunchGeometry.*

class ConcurrencyScheduleSuite extends Suite {

  private def run(schedule: ConcurrencySchedule, operations: Vec[Instruction]): Long =
    cells(schedule, operations)._1

  private def cells(schedule: ConcurrencySchedule, operations: Vec[Instruction]): (Long, Long) = {
    val memory = RegionMemory()
    val id     = AllocationId(1)
    memory.allocate(id, 64, GuestAddress(0x1000L))

    val kernel = irKernel(operations, codeKernel(target = Target("gfx900")))
    val task   = KernelTask.validated(
      "race_kernel",
      Dimensions(128, 1, 1),
      Dimensions.One,
      Vec.empty
    ).value
    val context = TaskContext(memory, TaskControl(), _ => Right(()), schedule = schedule)
    assertEquals(
      VMInterpreter.execute(kernel, KernelLaunch(task, context, Workgroups.Sequential), Vec.empty),
      Right(())
    )
    val bytes = memory.read(id, 0L, 8).value
    (LittleEndian.decodeInt32(bytes, 0), LittleEndian.decodeInt32(bytes, 4))
  }

  private val counter = Vec[Instruction](
    Instruction.VMove(3, InstructionSource.Constant(0)),
    Instruction.Load(0, MemoryAddress.Global(3, None, 0x1000), 4, false, LoadPlacement.Full),
    Instruction.VBinary(
      VectorBinaryOperation.AddU32,
      0,
      InstructionSource.VectorRegister(0),
      InstructionSource.Constant(1),
      false
    ),
    Instruction.Store(0, MemoryAddress.Global(3, None, 0x1000), 4, false),
    Instruction.End
  )

  /** Wave 0 stores 1 then 2 to word 0; wave 1 ANDs `polls` loads of it into word 1, which is 1 only when every load
    * fell between the two stores.
    */
  private def depthTwo(polls: Int): Vec[Instruction] = {
    val poll = polls * 2 + 4
    Vec.from(
      Seq[Instruction](
        Instruction.SReadWaveId(0),
        Instruction.SCmp(ScalarCompareOperation.EqualU32, InstructionSource.Scalar(0), InstructionSource.Constant(0)),
        Instruction.Branch(ScalarBranchCondition.SccNonZero, poll + 3),
        Instruction.VMove(3, InstructionSource.Constant(0)),
        Instruction.VMove(1, InstructionSource.Constant(1))
      ) ++ (1 to polls).flatMap(_ =>
        Seq[Instruction](
          Instruction.Load(0, MemoryAddress.Global(3, None, 0x1000), 4, false, LoadPlacement.Full),
          Instruction.VBinary(
            VectorBinaryOperation.And32,
            1,
            InstructionSource.VectorRegister(1),
            InstructionSource.VectorRegister(0),
            false
          )
        )
      ) ++ Seq[Instruction](
        Instruction.Store(1, MemoryAddress.Global(3, None, 0x1004), 4, false),
        Instruction.End,
        Instruction.VMove(3, InstructionSource.Constant(0)),
        Instruction.VMove(2, InstructionSource.Constant(1)),
        Instruction.Store(2, MemoryAddress.Global(3, None, 0x1000), 4, false),
        Instruction.VMove(2, InstructionSource.Constant(2)),
        Instruction.Store(2, MemoryAddress.Global(3, None, 0x1000), 4, false),
        Instruction.End
      )
    )
  }

  test("hostcall, which the host answers by writing device memory, is a switch point like other memory accesses") {
    assert(MemoryPoints.of(Instruction.Hostcall))
    assert(MemoryPoints.of(Instruction.Load(0, MemoryAddress.Global(3, None, 0), 4, false, LoadPlacement.Full)))
    assert(!MemoryPoints.of(Instruction.SMove(0, InstructionSource.Constant(0))))
  }

  test("an unsynchronised counter loses an update under some seeded schedules and repeats under one seed") {
    val counts = (0L until 16L).map(seed => run(ConcurrencySchedule.Random(seed), counter))
    assert(counts.contains(1L), s"no seed lost an update: $counts")
    assertEquals(counts, (0L until 16L).map(seed => run(ConcurrencySchedule.Random(seed), counter)))
    assertEquals(run(ConcurrencySchedule.Fixed, counter), 2L)
  }

  test("PCT finds an ordering bug of depth two that random seeds rarely find") {
    val kernel                                                  = depthTwo(12)
    def found(schedule: Long => ConcurrencySchedule): Seq[Long] = (0L until 400L).filter(seed =>
      cells(schedule(seed), kernel)._2 == 1L
    )
    val random = found(ConcurrencySchedule.Random(_))
    val pct    = found(ConcurrencySchedule.Pct(_, 2))
    assert(pct.nonEmpty, "PCT found no seed in 400")
    assert(pct.size > random.size, s"PCT found ${pct.size} seeds, random ${random.size}")
    assertEquals(pct, found(ConcurrencySchedule.Pct(_, 2)))
    assertEquals(cells(ConcurrencySchedule.Fixed, kernel)._2, 0L)
  }

  private def lastWriter(schedule: ConcurrencySchedule): Long =
    run(
      schedule,
      Vec(
        Instruction.VMove(0, InstructionSource.Constant(0)),
        Instruction.VMove(1, InstructionSource.Constant(0)),
        Instruction.SReadWaveId(0),
        Instruction.VMove(2, InstructionSource.Scalar(0)),
        Instruction.Store(
          src = 2,
          address = MemoryAddress.Global(vector = 0, scalar = None, offset = 0x1000),
          bytes = 4,
          high = false
        ),
        Instruction.End
      )
    )

  private def orderEncoding(schedule: ConcurrencySchedule): Long =
    run(
      schedule,
      Vec(
        Instruction.VMove(3, InstructionSource.Constant(0)),
        Instruction.Load(0, MemoryAddress.Global(3, None, 0x1000), 4, false, LoadPlacement.Full),
        Instruction.SReadWaveId(0),
        Instruction.VMove(1, InstructionSource.Scalar(0)),
        Instruction.VBinary(
          VectorBinaryOperation.MultiplyLowU32,
          0,
          InstructionSource.VectorRegister(0),
          InstructionSource.Constant(4),
          false
        ),
        Instruction.VBinary(
          VectorBinaryOperation.AddU32,
          0,
          InstructionSource.VectorRegister(0),
          InstructionSource.VectorRegister(1),
          false
        ),
        Instruction.Store(
          src = 0,
          address = MemoryAddress.Global(vector = 3, scalar = None, offset = 0x1000),
          bytes = 4,
          high = false
        ),
        Instruction.End
      )
    )

  test("wave order in workgroup changes with seed and reproduces under same seed and fixed default") {
    val fixed          = lastWriter(ConcurrencySchedule.Fixed)
    val resSeed0       = lastWriter(ConcurrencySchedule.Random(0L))
    val repeated       = ConcurrencySchedule.Random(1L)
    val resSeed1       = lastWriter(repeated)
    val resSeed1Repeat = lastWriter(repeated)

    assertEquals(resSeed1, resSeed1Repeat)
    assertNotEquals(resSeed0, resSeed1)
    assert(fixed == resSeed0 || fixed == resSeed1)
  }

  test("one seeded schedule repeats the same launch in one process") {
    val schedule = ConcurrencySchedule.Random(1L)
    val first    = orderEncoding(schedule)
    val repeats  = (1 to 8).map(_ => orderEncoding(schedule))
    assert(repeats.forall(_ == first), s"launch order changed between launches: $first then $repeats")
  }

  private def workgroupOrder(schedule: ConcurrencySchedule): Long = {
    val memory = RegionMemory()
    val id     = AllocationId(1)
    memory.allocate(id, 64, GuestAddress(0x1000L))
    memory.putInt(id, 0, 1)
    val operations = Vec(
      Instruction.VMove(0, InstructionSource.Constant(0)),
      Instruction.VMove(1, InstructionSource.Constant(0)),
      Instruction.Load(2, MemoryAddress.Global(0, None, 0x1000), 4, false, LoadPlacement.Full),
      Instruction.VMove(3, InstructionSource.Scalar(0)),
      Instruction.VBinary(
        VectorBinaryOperation.MultiplyLowU32,
        2,
        InstructionSource.VectorRegister(2),
        InstructionSource.Constant(3),
        false
      ),
      Instruction.VBinary(
        VectorBinaryOperation.AddU32,
        2,
        InstructionSource.VectorRegister(2),
        InstructionSource.VectorRegister(3),
        false
      ),
      Instruction.Store(
        src = 2,
        address = MemoryAddress.Global(vector = 0, scalar = None, offset = 0x1000),
        bytes = 4,
        high = false
      ),
      Instruction.End
    )
    val kernel = irKernel(operations, codeKernel(target = Target("gfx900"), computePgmRsrc2 = 0x380))
    val task   = KernelTask.validated(
      "wg_order",
      Dimensions(1, 1, 1),
      Dimensions(2, 1, 1),
      Vec.empty
    ).value
    assertEquals(executeKernel(kernel, task, memory, schedule = schedule), Right(()))
    LittleEndian.decodeInt32(memory.read(id, 0L, 4).value, 0)
  }

  test("workgroup order changes with seed and reproduces under the same seed") {
    val fixed    = workgroupOrder(ConcurrencySchedule.Fixed)
    val seed0    = workgroupOrder(ConcurrencySchedule.Random(0L))
    val repeated = ConcurrencySchedule.Random(1L)
    val seed1    = workgroupOrder(repeated)
    val again    = workgroupOrder(repeated)

    assertEquals(seed1, again)
    assertNotEquals(seed0, seed1)
    assertEquals(fixed, 10L)
  }

  test("a cooperative launch with a grid barrier completes under several seeds") {
    val text = """s_mov_b32 m0, 0
                  |v_mov_b32 v4, 1
                  |ds_gws_barrier v4 gds
                  |s_waitcnt vmcnt(0) expcnt(0) lgkmcnt(0)
                  |v_mov_b32 v2, 5
                  |global_store_dword v0, v2, s[2:3]
                  |s_endpgm
                  |""".stripMargin
    for {
      seed <- 0L to 3L
      make <- Seq[Long => ConcurrencySchedule](ConcurrencySchedule.Random(_), ConcurrencySchedule.Pct(_, 3))
    } {
      val memory = RegionMemory()
      val out    = AllocationId(1L)
      memory.allocate(out, 64)
      assertEquals(
        CooperativeDispatchSuite.launch(
          text,
          groups = 2,
          cooperative = true,
          memory = memory,
          schedule = make(seed)
        ),
        Right(())
      )
      assertEquals(memory.getInt(out, 0), 5)
    }
  }

  test("a workgroup spinning on a flag another sets completes under several seeds") {
    for {
      seed <- 0L to 3L
      make <- Seq[Long => ConcurrencySchedule](ConcurrencySchedule.Random(_), ConcurrencySchedule.Pct(_, 3))
    } {
      val memory = RegionMemory()
      val out    = AllocationId(1L)
      memory.allocate(out, 64)
      assertEquals(
        CooperativeDispatchSuite.launch(
          CooperativeDispatchSuite.spin,
          groups = 2,
          cooperative = false,
          memory = memory,
          schedule = make(seed)
        ),
        Right(())
      )
      assertEquals(memory.getInt(out, 4), 2)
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
    val memory = RegionMemory()
    val out    = AllocationId(1L)
    memory.allocate(out, 64)
    val schedule = CountingRandom(7L)
    assertEquals(
      CooperativeDispatchSuite.launch(
        CooperativeDispatchSuite.spin,
        groups = 2,
        cooperative = false,
        memory = memory,
        schedule = schedule
      ),
      Right(())
    )
    assertEquals(memory.getInt(out, 4), 2)
    assertEquals(schedule.launchSchedules.get(), 1)
  }

  test("a wave that blocks once then progresses is not reported as stalled") {
    val text = """s_get_waveid_in_workgroup s0
                 |s_barrier
                 |s_cmp_eq_u32 s0, 0
                 |s_cbranch_scc0 setter
                 |ds_gws_sema_p offset:1 gds
                 |s_waitcnt vmcnt(0) expcnt(0) lgkmcnt(0)
                 |s_mov_b32 s4, 100
                 |waiter:
                 |s_sub_u32 s4, s4, 1
                 |s_cmp_eq_u32 s4, 0
                 |s_cbranch_scc0 waiter
                 |s_endpgm
                 |setter:
                 |s_mov_b32 s5, 70
                 |delayer:
                 |s_sub_u32 s5, s5, 1
                 |s_cmp_eq_u32 s5, 0
                 |s_cbranch_scc0 delayer
                 |ds_gws_sema_v offset:1 gds
                 |s_waitcnt vmcnt(0) expcnt(0) lgkmcnt(0)
                 |s_endpgm
                 |""".stripMargin
    val memory = RegionMemory()
    val out    = AllocationId(1L)
    memory.allocate(out, 64)
    assertEquals(
      CooperativeDispatchSuite.launch(
        text,
        groups = 1,
        cooperative = true,
        memory = memory,
        schedule = ConcurrencySchedule.Random(7L),
        groupSize = 64,
        target = Target("gfx1010")
      ),
      Right(())
    )
  }

  test("waves that block on a semaphore until one wave signals never raise a false hang under any seed") {
    val text = """s_get_waveid_in_workgroup s0
                 |s_barrier
                 |s_cmp_eq_u32 s0, 0
                 |s_cbranch_scc0 waiter
                 |ds_gws_sema_v offset:1 gds
                 |s_waitcnt vmcnt(0) expcnt(0) lgkmcnt(0)
                 |ds_gws_sema_v offset:1 gds
                 |s_waitcnt vmcnt(0) expcnt(0) lgkmcnt(0)
                 |ds_gws_sema_v offset:1 gds
                 |s_waitcnt vmcnt(0) expcnt(0) lgkmcnt(0)
                 |s_endpgm
                 |waiter:
                 |ds_gws_sema_p offset:1 gds
                 |s_waitcnt vmcnt(0) expcnt(0) lgkmcnt(0)
                 |s_endpgm
                 |""".stripMargin
    for {
      seed <- 0L until 32L
      make <- Seq[Long => ConcurrencySchedule](ConcurrencySchedule.Random(_), ConcurrencySchedule.Pct(_, 3))
    } {
      val memory = RegionMemory()
      memory.allocate(AllocationId(1L), 64)
      assertEquals(
        CooperativeDispatchSuite.launch(
          text,
          groups = 1,
          cooperative = true,
          memory = memory,
          schedule = make(seed),
          groupSize = 128,
          target = Target("gfx1010")
        ),
        Right(()),
        s"seed $seed"
      )
    }
  }

  test("a cooperative barrier that never completes is a hang") {
    val text = """s_cmp_eq_u32 s0, 0
                 |s_cbranch_scc0 exit
                 |s_mov_b32 m0, 0
                 |v_mov_b32 v4, 1
                 |ds_gws_barrier v4 gds
                 |s_waitcnt vmcnt(0) expcnt(0) lgkmcnt(0)
                 |exit:
                 |s_endpgm
                 |""".stripMargin
    val memory = RegionMemory()
    val out    = AllocationId(1L)
    memory.allocate(out, 64)
    assert(
      CooperativeDispatchSuite
        .launch(
          text,
          groups = 2,
          cooperative = true,
          memory = memory,
          schedule = ConcurrencySchedule.Random(7L)
        )
        .left
        .exists(error =>
          error.message.contains("Hang") || error.message.contains("hangs") || error.message.contains("waits")
        )
    )
  }

  private def sharedExchange(barrier: Boolean): Vec[Instruction] = Vec[Instruction](
    Instruction.SReadWaveId(0),
    Instruction.VMove(1, InstructionSource.Scalar(0)),
    Instruction.VBinary(
      VectorBinaryOperation.MultiplyLowU32,
      2,
      InstructionSource.VectorRegister(1),
      InstructionSource.Constant(4),
      false
    ),
    Instruction.VMove(6, InstructionSource.Constant(0L)),
    Instruction.Store(1, MemoryAddress.Local(2, 0), 4, false)
  ) ++ (if (barrier) Vec[Instruction](Instruction.Barrier) else Vec.empty[Instruction]) ++ Vec[Instruction](
    Instruction.Load(5, MemoryAddress.Local(6, 0), 4, false, LoadPlacement.Full),
    Instruction.End
  )

  private def raceReports(schedule: ConcurrencySchedule, operations: Vec[Instruction]): Vector[String] = {
    val checked = RaceMonitor(_ => Right(()))
    val kernel  = irKernel(operations, codeKernel(groupSegmentSize = 64))
    val task    = KernelTask.validated("race_kernel", Dimensions(128, 1, 1), Dimensions.One, Vec.empty).value
    val context = TaskContext(RegionMemory(), TaskControl(races = Some(checked)), _ => Right(()), schedule = schedule)
    assertEquals(
      VMInterpreter.execute(kernel, KernelLaunch(task, context, Workgroups.Sequential), Vec.empty),
      Right(())
    )
    checked.reports.map(_.describe).toVector
  }

  test("race checking under a pct schedule reports an unordered shared exchange and not one behind a barrier") {
    for (seed <- 0L until 16L) {
      val schedule = () => ConcurrencySchedule.Pct(seed, 2)
      assert(raceReports(schedule(), sharedExchange(false)).nonEmpty, s"seed $seed: no race reported")
      assertEquals(raceReports(schedule(), sharedExchange(true)), Vector.empty[String])
    }
  }
}
