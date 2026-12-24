package net.kurobako.gemstone.profile

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.flow.*
import net.kurobako.gemstone.semantics.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.*
import net.kurobako.gemstone.vm.LaunchGeometry.*
import net.kurobako.gemstone.vm.LaunchObserver.*

class TimingReplaySuite extends Suite {

  private class State(
      val issued: Long,
      ordinal: Int >= 0,
      lanes: Vec[Int >= 0],
      val text: String,
      override val schedule: Option[Schedule] = None,
      override val pipe: Option[Pipe] = None
  ) extends ArchitecturalState {
    def unit: MachineUnit =
      MachineUnit(Coordinates(0, 0, 0), ordinal, lanes.size.unsafe[Int >= 0], MachineUnit.State.Running)
    def begins: Boolean                          = true
    def subgroupSize: Int > 0                    = 32
    def eachLane(each: (Int >= 0) => Unit): Unit = lanes.foreach(each)
  }

  private val warp: Vec[Int >= 0]  = Vec.tabulate(32)(_.unsafe[Int >= 0])
  private val warp1: Vec[Int >= 0] = Vec.tabulate(32)(index => (index + 32).unsafe[Int >= 0])
  private val hold                 = Some(Schedule.Encoded(1.unsafe[Int in 0 ~ 15]))

  private def at(address: Long): Fault.Location =
    Fault.Location(
      "k",
      Some("k"),
      Some(address.unsafe[Long >= 0]),
      Some(Coordinates(0, 0, 0)),
      Some(0.unsafe[Int >= 0])
    )

  private def issue(
      recorder: ProfileRecorder,
      address: Long,
      ordinal: Long,
      text: String,
      use: RegisterUse = RegisterUse.empty,
      schedule: Option[Schedule] = hold,
      pipe: Option[Pipe] = None,
      lanes: Vec[Int >= 0] = warp
  ): Unit = {
    assertEquals(recorder.instruction(at(address), State(ordinal, 0, lanes, text, schedule, pipe)), Right(()))
    if (!use.isEmpty) recorder.registers(ordinal, use)
  }

  private def access(recorder: ProfileRecorder, lane: Int, address: Long, bytes: Int = 4): Unit =
    recorder.access(lane.unsafe[Int >= 0], Space.Global, AccessKind.Read, address, bytes.unsafe[Int >= 0])

  private def replay(
      recorder: ProfileRecorder,
      placement: Option[PipelineSimulator.Placement] = None,
      limit: Long = TimingReplay.Limit,
      architecture: Architecture = Architecture.sm89,
      probes: Vec[Probe.Point] = Vec.empty
  ): TimingReplay.Result = TimingReplay.replay(recorder.stream, architecture, None, placement, limit, probes)

  private def chain(offsets: Vec[Long]): ControlFlowGraph =
    ControlFlowGraph(
      Vec.tabulate(offsets.size)(index => Option.when(index + 1 < offsets.size)(Vec(index + 1))),
      0
    )

  private def begins(
      architecture: Architecture,
      offsets: Vec[Long],
      script: Vec[(Long, Option[Long])]
  ): Vec[Long] = {
    val recorder = ProfileRecorder()
    recorder.controlFlow("k", chain(offsets), offsets)
    script.zipWithIndex.foreach { case ((address, target), index) =>
      issue(recorder, address, index.toLong, if (target.nonEmpty) "BRA" else "IADD3 R1, R1, R1, R1")
      target.foreach(target => recorder.branch(taken = true, target))
    }
    TimingReplay.replay(recorder.stream, architecture, None, None, 10000L).entries.map(_.begin)
  }

  private def loopStream(rows: Vec[HardwareLoops.Row]): ProfileStream = {
    val addresses = rows.map(_.address.getOrElse(fail("a row without an address")))
    val offsets   = (addresses.head - 4L) +: addresses :+ (addresses.last + 4L)
    val recorder  = ProfileRecorder()
    recorder.controlFlow("k", chain(offsets), offsets)
    (0 until 4).foreach { trip =>
      rows.zipWithIndex.foreach { case (row, index) =>
        issue(
          recorder,
          addresses(index),
          (trip * rows.size + index).toLong,
          row.text,
          RegisterUse(row.reads, row.writes),
          Some(row.schedule),
          row.pipe
        )
      }
      recorder.branch(taken = true, addresses.head)
    }
    recorder.stream
  }

  private def loopOps(rows: Vec[HardwareLoops.Row]): Vec[PipelineSimulator.Op] = {
    val addresses = rows.map(_.address.getOrElse(fail("a row without an address")))
    rows.zipWithIndex.map { case (row, index) =>
      val end     = if (index + 1 < rows.size) addresses(index + 1) else addresses(index) + 4L
      val planned = Architecture.Sourced(row.schedule.plannedCycles, Architecture.Source.Estimate("the test's row"))
      PipelineSimulator.Op(
        row.pipe,
        32,
        row.reads,
        row.writes,
        planned,
        1,
        Some(planned),
        backEdge = index == rows.size - 1,
        span = Some(PipelineSimulator.Extent(addresses(index), end))
      )
    }
  }

  test("a dependent chain issues after its producer's latency, and the scoreboard is the stall") {
    val recorder = ProfileRecorder()
    issue(recorder, 0x10L, 0L, "FFMA R1, R1, R1, R1", RegisterUse(Vec.empty[String], Vec("%r1")))
    issue(recorder, 0x18L, 1L, "FFMA R2, R1, R1, R1", RegisterUse(Vec("%r1"), Vec("%r2")))
    issue(recorder, 0x20L, 2L, "FFMA R3, R2, R2, R2", RegisterUse(Vec("%r2"), Vec("%r3")))
    val result = replay(recorder)
    assertEquals(result.entries.map(_.begin), Vec(0L, 4L, 8L))
    assertEquals(result.entries.map(_.end), Vec(4L, 8L, 12L))
    assertEquals(result.counters.stalls.get(TimingReplay.Stall.Dependency), Some(6L))
    assertEquals(
      result.entries.map(_.stall),
      Vec(None, Some(TimingReplay.Stall.Dependency), Some(TimingReplay.Stall.Dependency))
    )
  }

  test("two units on one partition alternate issue slots") {
    val recorder = ProfileRecorder()
    val first    = MachineUnit(Coordinates(0, 0, 0), 0, 32.unsafe[Int >= 0], MachineUnit.State.Running)
    val second   = first.copy(ordinal = 1.unsafe[Int >= 0])
    def record(unit: MachineUnit, lanes: Vec[Int >= 0], address: Long, ordinal: Long): Unit = {
      val owner = unit
      val state = new State(ordinal, owner.ordinal, lanes, "IADD3 R1, R1, R1, R1") {
        override def unit: MachineUnit = owner
      }
      assertEquals(recorder.instruction(at(address), state), Right(()))
    }
    record(first, warp, 0x10L, 0L)
    record(second, warp1, 0x18L, 1L)
    record(first, warp, 0x20L, 2L)
    record(second, warp1, 0x28L, 3L)
    val result = replay(recorder, Some(PipelineSimulator.Placement(Vec(2, 0, 0, 0))))
    assertEquals(result.entries.map(entry => entry.warp -> entry.begin), Vec(0 -> 0L, 1 -> 1L, 0 -> 2L, 1 -> 3L))
    assertEquals(result.counters.stalls.get(TimingReplay.Stall.IssueSlot), Some(3L))
  }

  test("memory requests queue on the load-store pipe, so the next load waits for the sectors") {
    val recorder = ProfileRecorder()
    issue(recorder, 0x10L, 0L, "LDG.E R1, [R2]", RegisterUse(Vec("%r2"), Vec("%r1")))
    (0 until 32).foreach(lane => access(recorder, lane, lane * 32L))
    issue(recorder, 0x18L, 1L, "LDG.E R3, [R4]", RegisterUse(Vec("%r4"), Vec("%r3")))
    (0 until 32).foreach(lane => access(recorder, lane, lane * 32L))
    val result = replay(recorder)
    assertEquals(result.entries.map(_.begin), Vec(0L, 8L))
    assert(result.counters.stalls.getOrElse(TimingReplay.Stall.PipeBusy, 0L) >= 7L)
  }

  test("a group wait blocks until the transfer's service time has elapsed") {
    val recorder = ProfileRecorder()
    issue(recorder, 0x10L, 0L, "cp.async.ca.shared.global [%r4], [%rd2], 16;")
    (0 until 32).foreach(lane => recorder.asynchronous(lane.unsafe, AsyncKind.Transfer, DefaultTarget, 16L))
    recorder.asynchronous(0.unsafe, AsyncKind.Commit, 0L, 0L)
    issue(recorder, 0x18L, 1L, "cp.async.wait_group 0;")
    recorder.asynchronous(0.unsafe, AsyncKind.WaitGroups, 0L, 0L)
    issue(recorder, 0x20L, 2L, "IADD3 R1, R1, R1, R1")
    val result = replay(recorder)
    assertEquals(result.counters.transfers, 1L)
    assertEquals(result.counters.transferBytes, 512L)
    assertEquals(result.counters.waits, 1L)
    assert(result.counters.overlap < 0.25, s"a serialised wait has little overlap: ${result.counters.overlap}")
    assert(result.counters.stalls.getOrElse(TimingReplay.Stall.AsyncWait, 0L) > 30L)
  }

  test("a double buffer overlaps compute with the other buffer's transfer, a serial pipeline does not") {
    def pipeline(double: Boolean): TimingReplay.Result = {
      val recorder                                = ProfileRecorder()
      val ordinals                                = Iterator.from(0).map(_.toLong)
      def step(address: Long, text: String): Unit = issue(recorder, address, ordinals.next(), text)
      def arrive(barrier: Long): Unit             = {
        step(0x10L + barrier * 0x100L, s"mbarrier.arrive.expect_tx [bar$barrier], 256;")
        recorder.asynchronous(0.unsafe, AsyncKind.Arrive, barrier, 256L)
        recorder.asynchronous(0.unsafe, AsyncKind.Arrival, barrier, 1L)
      }
      def copy(barrier: Long, offset: Long): Unit = {
        step(0x20L + barrier * 0x100L, s"cp.async.bulk [buf$barrier], [src], 256, [bar$barrier];")
        recorder.asynchronous(0.unsafe, AsyncKind.Transfer, barrier, 256L)
        recorder.access(0.unsafe, Space.Shared, AccessKind.Write, offset, 256.unsafe[Int >= 0])
      }
      def wait(barrier: Long): Unit = {
        step(0x30L + barrier * 0x100L, s"mbarrier.try_wait.parity [bar$barrier], 0;")
        recorder.asynchronous(0.unsafe, AsyncKind.Wait, barrier, 0L)
      }
      def compute(): Unit = (0 until 8).foreach(i => step(0x40L + i * 8L, s"FFMA R$i, R$i, R$i, R$i"))
      if (double) {
        arrive(0L); copy(0L, 0L)
        arrive(1L); copy(1L, 256L)
        wait(0L); compute()
        wait(1L)
      } else {
        arrive(0L); copy(0L, 0L)
        wait(0L); compute()
      }
      replay(recorder)
    }
    val overlapped = pipeline(double = true)
    val serial     = pipeline(double = false)
    assert(
      overlapped.counters.overlap > serial.counters.overlap,
      s"double ${overlapped.counters.overlap} vs serial ${serial.counters.overlap}"
    )
    assertEquals(overlapped.counters.buffers, 2)
    assertEquals(serial.counters.buffers, 1)
  }

  test("the report names the stalls and the async overlap") {
    val recorder = ProfileRecorder()
    issue(recorder, 0x10L, 0L, "FFMA R1, R1, R1, R1", RegisterUse(Vec.empty[String], Vec("%r1")))
    issue(recorder, 0x18L, 1L, "FFMA R2, R1, R1, R1", RegisterUse(Vec("%r1"), Vec("%r2")))
    val result = replay(recorder)
    val text   = TimingReport.summary(result, 5)
    assert(text.contains("stall dependency"), text)
    val json = TimingReport.jsonLines(result)
    assert(json.head.contains("\"record\":\"timing\""), json.head)
    assert(json.exists(_.contains("\"record\":\"instruction\"")))
  }

  test("a barrier releases when every live unit of its workgroup has arrived") {
    val recorder = ProfileRecorder()
    val first    = MachineUnit(Coordinates(0, 0, 0), 0, 32.unsafe[Int >= 0], MachineUnit.State.Running)
    val second   = first.copy(ordinal = 1.unsafe[Int >= 0])
    def record(
        unit: MachineUnit,
        lanes: Vec[Int >= 0],
        address: Long,
        ordinal: Long,
        text: String,
        schedule: Option[Schedule]
    ): Unit = {
      val owner = unit
      val state = new State(ordinal, owner.ordinal, lanes, text, schedule) {
        override def unit: MachineUnit = owner
      }
      assertEquals(recorder.instruction(at(address), state), Right(()))
    }
    record(first, warp, 0x10L, 0L, "bar.sync 0;", hold)
    recorder.transition(MachineEvent(
      first,
      MachineEvent.Kind.Blocked(MachineUnit.Reason.Barrier("0")),
      0L,
      Some(at(0x10L))
    ))
    record(
      second,
      warp1,
      0x18L,
      1L,
      "IADD3 R1, R1, R1, R1",
      Some(Schedule.Encoded(4.unsafe[Int in 0 ~ 15]))
    )
    record(second, warp1, 0x20L, 2L, "bar.sync 0;", hold)
    recorder.transition(MachineEvent(
      second,
      MachineEvent.Kind.Blocked(MachineUnit.Reason.Barrier("0")),
      2L,
      Some(at(0x20L))
    ))
    record(first, warp, 0x28L, 3L, "IADD3 R1, R1, R1, R1", hold)
    record(second, warp1, 0x30L, 4L, "IADD3 R1, R1, R1, R1", hold)
    val result = replay(recorder, Some(PipelineSimulator.Placement(Vec(1, 1, 0, 0))))
    assertEquals(result.entries.map(_.begin), Vec(0L, 0L, 4L, 5L, 5L))
    assertEquals(result.counters.stalls.get(TimingReplay.Stall.Barrier), Some(4L))
  }

  test("a workgroup barrier releases after every warp arrived, even one that then exits") {
    val recorder = ProfileRecorder()
    (0 until 4).foreach { index =>
      val owner =
        MachineUnit(Coordinates(0, 0, 0), index.unsafe[Int >= 0], 32.unsafe[Int >= 0], MachineUnit.State.Running)
      val lanes = Vec.tabulate(32)(offset => (index * 32 + offset).unsafe[Int >= 0])
      def record(address: Long, ordinal: Long, text: String): Unit = {
        val state = new State(ordinal, owner.ordinal, lanes, text) {
          override def unit: MachineUnit = owner
        }
        assertEquals(recorder.instruction(at(address), state), Right(()))
      }
      record(0x10L + index * 8L, index.toLong, "bar.sync 0;")
      recorder.transition(MachineEvent(
        owner,
        MachineEvent.Kind.Blocked(MachineUnit.Reason.Barrier("0")),
        index.toLong,
        Some(at(0x10L + index * 8L))
      ))
      if (index > 0) record(0x100L + index * 8L, 100L + index, "IADD3 R1, R1, R1, R1")
    }
    val result = replay(recorder, Some(PipelineSimulator.Placement(Vec(1, 1, 1, 1))), limit = 200L)
    assert(!result.counters.truncated, s"truncated after ${result.counters.cycles} cycles")
    assertEquals(result.entries.size, 7)
  }

  test("a stale mbarrier completion does not satisfy a later phase") {
    val recorder = ProfileRecorder()
    issue(recorder, 0x10L, 0L, "mbarrier.arrive.expect_tx [bar], 256;")
    recorder.asynchronous(0.unsafe, AsyncKind.Arrive, 0L, 256L)
    recorder.asynchronous(0.unsafe, AsyncKind.Arrival, 0L, 1L)
    issue(recorder, 0x18L, 1L, "cp.async.bulk [buf], [src], 256, [bar];")
    recorder.asynchronous(0.unsafe, AsyncKind.Transfer, 0L, 256L)
    issue(recorder, 0x20L, 2L, "cp.async.bulk [buf], [src], 256, [bar];")
    recorder.asynchronous(0.unsafe, AsyncKind.Transfer, 0L, 256L)
    issue(recorder, 0x28L, 3L, "mbarrier.try_wait [bar], 0;")
    recorder.asynchronous(0.unsafe, AsyncKind.Wait, 0L, 0L)
    (0 until 60).foreach(index => issue(recorder, 0x300L + index * 8L, 4L + index, "IADD3 R1, R1, R1, R1"))
    issue(recorder, 0x40L, 70L, "mbarrier.arrive.expect_tx [bar], 256;")
    recorder.asynchronous(0.unsafe, AsyncKind.Arrive, 0L, 256L)
    recorder.asynchronous(0.unsafe, AsyncKind.Arrival, 0L, 1L)
    issue(recorder, 0x48L, 71L, "cp.async.bulk [buf], [src], 256, [bar];")
    recorder.asynchronous(0.unsafe, AsyncKind.Transfer, 0L, 256L)
    issue(recorder, 0x50L, 72L, "mbarrier.try_wait [bar], 1;")
    recorder.asynchronous(0.unsafe, AsyncKind.Wait, 0L, 1L)
    issue(recorder, 0x58L, 73L, "IADD3 R1, R1, R1, R1")
    val result = replay(recorder)
    assert(result.entries.last.held > 30L, s"held ${result.entries.last.held}")
  }

  test("the multiprocessor's issue budget is shared across partitions") {
    val recorder = ProfileRecorder()
    (0 until 4).foreach { index =>
      val owner =
        MachineUnit(Coordinates(0, 0, 0), index.unsafe[Int >= 0], 32.unsafe[Int >= 0], MachineUnit.State.Running)
      val lanes = Vec.tabulate(32)(offset => (index * 32 + offset).unsafe[Int >= 0])
      val state = new State(index.toLong, owner.ordinal, lanes, "s_nop 0;") {
        override def unit: MachineUnit = owner
      }
      assertEquals(recorder.instruction(at(0x10L + index * 8L), state), Right(()))
    }
    val result = TimingReplay.replay(
      recorder.stream,
      Architecture.gfx906,
      placement = Some(PipelineSimulator.Placement(Vec(1, 1, 1, 1)))
    )
    assertEquals(result.entries.map(_.begin), Vec(0L, 1L, 2L, 3L))
  }

  test("a partition with two issue slots examines its warps in round-robin order") {
    val recorder = ProfileRecorder()
    (0 until 4).foreach { index =>
      val owner =
        MachineUnit(Coordinates(0, 0, 0), index.unsafe[Int >= 0], 32.unsafe[Int >= 0], MachineUnit.State.Running)
      val lanes = Vec.tabulate(32)(offset => (index * 32 + offset).unsafe[Int >= 0])
      val state = new State(index.toLong, owner.ordinal, lanes, "s_nop 0;") {
        override def unit: MachineUnit = owner
      }
      assertEquals(recorder.instruction(at(0x10L + index * 8L), state), Right(()))
    }
    val wide = Architecture.sm89.copy(throughput =
      Architecture.sm89.throughput.copy(
        issues = Architecture.Sourced(8.0, Architecture.Source.Documented("two issues per partition in the test"))
      )
    )
    val result = TimingReplay.replay(
      recorder.stream,
      wide,
      placement = Some(PipelineSimulator.Placement(Vec(4, 0, 0, 0)))
    )
    assertEquals(result.entries.take(2).map(_.warp), Vec(0, 1))
  }

  test("a parity wait passes when the current phase parity differs from its token") {
    val recorder = ProfileRecorder()
    val first    = MachineUnit(Coordinates(0, 0, 0), 0, 32.unsafe[Int >= 0], MachineUnit.State.Running)
    val second   = first.copy(ordinal = 1.unsafe[Int >= 0])
    def record(owner: MachineUnit, lanes: Vec[Int >= 0], address: Long, ordinal: Long, text: String): Unit = {
      val state = new State(ordinal, owner.ordinal, lanes, text) {
        override def unit: MachineUnit = owner
      }
      assertEquals(recorder.instruction(at(address), state), Right(()))
    }
    record(first, warp, 0x10L, 0L, "mbarrier.try_wait [bar], 1;")
    recorder.asynchronous(0.unsafe, AsyncKind.Wait, 0L, 1L)
    record(first, warp, 0x18L, 1L, "IADD3 R1, R1, R1, R1")
    record(second, warp1, 0x20L, 2L, "mbarrier.arrive [bar];")
    recorder.asynchronous(32.unsafe, AsyncKind.Arrival, 0L, 1L)
    val result = replay(recorder, Some(PipelineSimulator.Placement(Vec(2, 0, 0, 0))), limit = 100L)
    assert(!result.counters.truncated, s"truncated after ${result.counters.cycles} cycles")
  }

  test("an s_waitcnt blocks on the counter's outstanding memory operations") {
    val recorder = ProfileRecorder()
    issue(recorder, 0x10L, 0L, "global_load_dword v0, v1, s[0:1]")
    (0 until 32).foreach(lane => access(recorder, lane, lane * 4L))
    issue(recorder, 0x18L, 1L, "s_waitcnt vmcnt(0)")
    recorder.asynchronous(0.unsafe, AsyncKind.WaitCounter, 0L, 0L)
    issue(recorder, 0x20L, 2L, "s_nop 0")
    val result = replay(recorder, architecture = Architecture.gfx1036)
    assert(result.entries.last.held >= 30L, s"held ${result.entries.last.held}")
  }

  test("an LDS read and a scalar instruction of two waves issue in the same cycle on gfx1036") {
    val recorder = ProfileRecorder()
    val texts    = Vec.fill(4)("ds_read_b32 v0, v1") ++ Vec.fill(4)("s_nop 0")
    (0 until 2).foreach { index =>
      val owner =
        MachineUnit(Coordinates(0, 0, 0), index.unsafe[Int >= 0], 32.unsafe[Int >= 0], MachineUnit.State.Running)
      val lanes = Vec.tabulate(32)(offset => (index * 32 + offset).unsafe[Int >= 0])
      texts.zipWithIndex.foreach { (text, step) =>
        val state = new State(index * 10L + step, owner.ordinal, lanes, text) {
          override def unit: MachineUnit = owner
        }
        assertEquals(recorder.instruction(at(0x10L + step * 8L), state), Right(()))
      }
    }
    val result = TimingReplay.replay(
      recorder.stream,
      Architecture.gfx1036,
      placement = Some(PipelineSimulator.Placement(Vec(2, 0, 0, 0)))
    )
    assertEquals(result.counters.issueCycles, 12L)
  }

  test("issue order follows the architecture's table") {
    val recorder = ProfileRecorder()
    (0 until 2).foreach { index =>
      val owner =
        MachineUnit(Coordinates(0, 0, 0), index.unsafe[Int >= 0], 32.unsafe[Int >= 0], MachineUnit.State.Running)
      val lanes = Vec.tabulate(32)(offset => (index * 32 + offset).unsafe[Int >= 0])
      (0 until 3).foreach { step =>
        val state = new State(index * 10L + step, owner.ordinal, lanes, "s_nop 0;") {
          override def unit: MachineUnit = owner
        }
        assertEquals(recorder.instruction(at(0x10L + index * 0x40L + step * 8L), state), Right(()))
      }
    }
    val result = TimingReplay.replay(
      recorder.stream,
      Architecture.gfx1036,
      placement = Some(PipelineSimulator.Placement(Vec(2, 0, 0, 0)))
    )
    assertEquals(result.entries.take(3).map(_.warp), Vec(0, 0, 0))
  }

  test("a stream with launch resources times its resident wave") {
    val recorder = ProfileRecorder()
    recorder.launched(KernelResources(32, 32, None, 1024L))
    (0 until 4).foreach { index =>
      val owner = MachineUnit(
        Coordinates((index % 2).unsafe[Int >= 0], 0, 0),
        (index / 2).unsafe[Int >= 0],
        32.unsafe[Int >= 0],
        MachineUnit.State.Running
      )
      val lanes = Vec.tabulate(32)(offset => (index * 32 + offset).unsafe[Int >= 0])
      val state = new State(index.toLong, owner.ordinal, lanes, "IADD3 R1, R1, R1, R1") {
        override def unit: MachineUnit = owner
      }
      assertEquals(recorder.instruction(at(0x10L + index * 8L), state), Right(()))
    }
    val result = TimingReplay.replay(recorder.stream, Architecture.sm89)
    assertEquals(result.entries.map(_.warp).distinct.size, 4)
  }

  test("a shared memory access names the shared tier's source") {
    val shared = Architecture.Source.Estimate("shared tier in the test")
    val global = Architecture.Source.Probed("global tier in the test", "card", "driver", "toolkit")
    val base   = Architecture.sm89
    val narrow = base.copy(latency =
      base.latency.copy(
        shared = Architecture.Sourced(100.0, shared),
        l1 = Some(Architecture.Sourced(40.0, global))
      )
    )
    val recorder = ProfileRecorder()
    issue(recorder, 0x10L, 0L, "LDS R1, [R2]")
    (0 until 32).foreach(lane =>
      recorder.access(lane.unsafe, Space.Shared, AccessKind.Read, (lane * 4L).unsafe[Long >= 0], 4.unsafe[Int >= 0])
    )
    assertEquals(replay(recorder, architecture = narrow).source, shared)
  }

  test("a replay that finishes at the limit is not truncated") {
    val recorder = ProfileRecorder()
    issue(recorder, 0x10L, 0L, "IADD3 R1, R1, R1, R1")
    val result = replay(recorder, limit = 0L)
    assert(!result.counters.truncated)
  }

  test("instruction addresses keep their exact value in JSON") {
    val recorder = ProfileRecorder()
    val address  = (1L << 53) + 1L
    issue(recorder, address, 0L, "IADD3 R1, R1, R1, R1")
    val json = TimingReport.jsonLines(replay(recorder))
    assert(json.exists(_.contains(address.toString)), json.mkString("\n"))
  }

  test("a phase waits for the arrival count mbarrier.init recorded") {
    val recorder = ProfileRecorder()
    val first    = MachineUnit(Coordinates(0, 0, 0), 0, 32.unsafe[Int >= 0], MachineUnit.State.Running)
    val second   = first.copy(ordinal = 1.unsafe[Int >= 0])
    def record(owner: MachineUnit, lanes: Vec[Int >= 0], address: Long, ordinal: Long, text: String): Unit = {
      val state = new State(ordinal, owner.ordinal, lanes, text) {
        override def unit: MachineUnit = owner
      }
      assertEquals(recorder.instruction(at(address), state), Right(()))
    }
    record(first, warp, 0x10L, 0L, "mbarrier.init [bar], 4;")
    recorder.asynchronous(0.unsafe, AsyncKind.Init, 0L, 4L)
    record(first, warp, 0x18L, 1L, "mbarrier.try_wait [bar], 0;")
    recorder.asynchronous(0.unsafe, AsyncKind.Wait, 0L, 0L)
    (0 until 4).foreach { index =>
      record(second, warp1, 0x100L + index * 8L, 10L + index, "mbarrier.arrive [bar];")
      recorder.asynchronous(32.unsafe, AsyncKind.Arrival, 0L, 1L)
    }
    record(first, warp, 0x20L, 20L, "IADD3 R1, R1, R1, R1")
    val result = replay(recorder, Some(PipelineSimulator.Placement(Vec(2, 0, 0, 0))), limit = 1000L)
    assert(
      !result.counters.truncated,
      s"cycles=${result.entries.map(entry => (entry.warp, entry.begin)).mkString(", ")}"
    )
    assert(result.entries.filter(_.warp == 0).last.held >= 3L, s"held ${result.entries.filter(_.warp == 0).last.held}")
  }

  test("mbarrier.arrive counts the arrivals the VM recorded") {
    val recorder = ProfileRecorder()
    issue(recorder, 0x10L, 0L, "mbarrier.init [bar], 2;")
    recorder.asynchronous(0.unsafe, AsyncKind.Init, 0L, 2L)
    issue(recorder, 0x18L, 1L, "mbarrier.arrive [bar], 2;")
    recorder.asynchronous(0.unsafe, AsyncKind.Arrival, 0L, 2L)
    issue(recorder, 0x20L, 2L, "mbarrier.try_wait [bar], 0;")
    recorder.asynchronous(0.unsafe, AsyncKind.Wait, 0L, 0L)
    issue(recorder, 0x28L, 3L, "IADD3 R1, R1, R1, R1")
    val result = replay(recorder, limit = 100L)
    assert(!result.counters.truncated)
    assertEquals(result.entries.size, 4)
  }

  test("a try_wait timeout bounds the wait") {
    val recorder = ProfileRecorder()
    issue(recorder, 0x10L, 0L, "mbarrier.try_wait [bar], 0, 100;")
    recorder.asynchronous(0.unsafe, AsyncKind.Wait, 0L, 0L)
    recorder.asynchronous(0.unsafe, AsyncKind.Timeout, 0L, 100L)
    issue(recorder, 0x18L, 1L, "IADD3 R1, R1, R1, R1")
    val result = replay(recorder, limit = 1000L)
    assert(!result.counters.truncated)
    assert(result.entries.last.begin <= 101L, s"began at ${result.entries.last.begin}")
    assertEquals(result.counters.timeouts, 1L)
    assert(TimingReport.summary(result, 5).contains("1 timed out"))
    assertEquals(ujson.read(TimingReport.jsonLines(result).head)("waits")("timeouts").num, 1.0)
  }

  test("a later transfer that finishes first releases its barrier on time") {
    val recorder = ProfileRecorder()
    issue(recorder, 0x10L, 0L, "cp.async.bulk [buf], [src], 1024, [bar0];")
    recorder.asynchronous(0.unsafe, AsyncKind.Transfer, 0L, 1024L)
    recorder.access(0.unsafe, Space.Global, AccessKind.Read, 0L, 1024.unsafe[Int >= 0])
    issue(recorder, 0x18L, 1L, "mbarrier.arrive.expect_tx [bar1], 16;")
    recorder.asynchronous(0.unsafe, AsyncKind.Arrive, 1L, 16L)
    recorder.asynchronous(0.unsafe, AsyncKind.Arrival, 1L, 1L)
    issue(recorder, 0x20L, 2L, "cp.async.bulk [buf], [src], 16, [bar1];")
    recorder.asynchronous(0.unsafe, AsyncKind.Transfer, 1L, 16L)
    recorder.access(0.unsafe, Space.Shared, AccessKind.Write, 0L, 16.unsafe[Int >= 0])
    issue(recorder, 0x28L, 3L, "mbarrier.try_wait [bar1], 0;")
    recorder.asynchronous(0.unsafe, AsyncKind.Wait, 1L, 0L)
    issue(recorder, 0x30L, 4L, "IADD3 R1, R1, R1, R1")
    val result = replay(recorder)
    assertEquals(
      result.entries.last.begin,
      33L,
      result.entries.map(entry => (entry.instruction, entry.begin, entry.held, entry.stall)).mkString(", ")
    )
  }

  test("a re-initialised mbarrier starts a fresh phase") {
    val recorder = ProfileRecorder()
    val first    = MachineUnit(Coordinates(0, 0, 0), 0, 32.unsafe[Int >= 0], MachineUnit.State.Running)
    val second   = first.copy(ordinal = 1.unsafe[Int >= 0])
    def record(
        owner: MachineUnit,
        lanes: Vec[Int >= 0],
        address: Long,
        ordinal: Long,
        text: String,
        schedule: Option[Schedule] = None
    ): Unit = {
      val state = new State(ordinal, owner.ordinal, lanes, text, schedule) {
        override def unit: MachineUnit = owner
      }
      assertEquals(recorder.instruction(at(address), state), Right(()))
    }
    record(first, warp, 0x10L, 0L, "mbarrier.arrive [bar];")
    recorder.asynchronous(0.unsafe, AsyncKind.Arrival, 0L, 1L)
    record(first, warp, 0x18L, 1L, "mbarrier.inval [bar];")
    record(first, warp, 0x20L, 2L, "mbarrier.init [bar], 4;")
    recorder.asynchronous(0.unsafe, AsyncKind.Init, 0L, 4L)
    record(first, warp, 0x28L, 3L, "mbarrier.try_wait [bar], 0;")
    recorder.asynchronous(0.unsafe, AsyncKind.Wait, 0L, 0L)
    record(
      second,
      warp1,
      0xf8L,
      9L,
      "IADD3 R1, R1, R1, R1",
      Some(Schedule.Encoded(8.unsafe[Int in 0 ~ 15]))
    )
    (0 until 4).foreach { index =>
      record(second, warp1, 0x100L + index * 8L, 10L + index, "mbarrier.arrive [bar];")
      recorder.asynchronous(32.unsafe, AsyncKind.Arrival, 0L, 1L)
    }
    record(first, warp, 0x30L, 20L, "IADD3 R1, R1, R1, R1")
    val result = replay(recorder, Some(PipelineSimulator.Placement(Vec(2, 0, 0, 0))), limit = 1000L)
    assert(
      !result.counters.truncated,
      s"cycles=${result.entries.map(entry => (entry.warp, entry.begin)).mkString(", ")}"
    )
    assert(result.entries.filter(_.warp == 0).last.held >= 3L, s"held ${result.entries.filter(_.warp == 0).last.held}")
  }

  test("two back-to-back barrier phases release every warp") {
    val recorder = ProfileRecorder()
    (0 until 4).foreach { index =>
      val owner =
        MachineUnit(Coordinates(0, 0, 0), index.unsafe[Int >= 0], 32.unsafe[Int >= 0], MachineUnit.State.Running)
      val lanes = Vec.tabulate(32)(offset => (index * 32 + offset).unsafe[Int >= 0])
      def record(address: Long, ordinal: Long, text: String): Unit = {
        val state = new State(ordinal, owner.ordinal, lanes, text) {
          override def unit: MachineUnit = owner
        }
        assertEquals(recorder.instruction(at(address), state), Right(()))
        if (text.startsWith("bar")) recorder.transition(MachineEvent(
          owner,
          MachineEvent.Kind.Blocked(MachineUnit.Reason.Barrier("0")),
          ordinal,
          Some(at(address))
        ))
      }
      record(0x10L + index * 8L, index.toLong, "bar.sync 0;")
      record(0x100L + index * 8L, 10L + index, "bar.sync 0;")
      record(0x200L + index * 8L, 20L + index, "IADD3 R1, R1, R1, R1")
    }
    val result = replay(recorder, Some(PipelineSimulator.Placement(Vec(1, 1, 1, 1))), limit = 500L)
    assert(!result.counters.truncated, s"truncated after ${result.counters.cycles} cycles")
    assertEquals(result.entries.size, 12)
  }

  test("a taken branch pays the redirect before the unit's next issue") {
    def timed(taken: Boolean, cycles: Option[Int]): TimingReplay.Result = {
      val recorder = ProfileRecorder()
      issue(recorder, 0x10L, 0L, "IADD3 R1, R1, R1, R1")
      issue(recorder, 0x18L, 1L, "BRA 0x10")
      recorder.branch(taken, 0x10L)
      issue(recorder, 0x10L, 2L, "IADD3 R1, R1, R1, R1")
      val base = Architecture.sm89
      replay(
        recorder,
        architecture = base.copy(branchRedirect =
          cycles.map(value => Architecture.Sourced(value, Architecture.Source.Estimate("a redirect in the test")))
        )
      )
    }
    val plain      = timed(taken = true, None)
    val redirected = timed(taken = true, Some(10))
    assertEquals(plain.entries.map(_.begin), Vec(0L, 1L, 2L))
    assertEquals(redirected.entries.map(_.begin), Vec(0L, 1L, 11L))
    assertEquals(timed(taken = false, Some(10)).entries.map(_.begin), Vec(0L, 1L, 2L))
  }

  test("a taken back-edge within one fetch line pays the line redirect and across a line the branch redirect") {
    val offsets = Vec(0x40L, 0x60L, 0x64L, 0x84L, 0x88L)
    val seen    = begins(
      Architecture.gfx1036,
      offsets,
      Vec(0x40L -> None, 0x60L -> Some(0x40L), 0x40L -> None, 0x84L -> Some(0x40L), 0x40L -> None)
    )
    assertEquals(seen(2) - seen(1), 11L)
    assertEquals(seen(4) - seen(3), 23L)
  }

  test("a gfx906 back-edge pays for the 32-byte windows its loop runs past") {
    val offsets = Vec(0x40L, 0x48L, 0x58L, 0x60L, 0x64L, 0x68L, 0x6cL, 0x70L, 0x74L)
    val seen    = begins(
      Architecture.gfx906,
      offsets,
      Vec(
        0x40L -> None,
        0x60L -> Some(0x40L),
        0x48L -> None,
        0x68L -> Some(0x48L),
        0x58L -> None,
        0x70L -> Some(0x58L),
        0x40L -> None
      )
    )
    assertEquals(seen(2) - seen(1), 24L)
    assertEquals(seen(4) - seen(3), 28L)
    assertEquals(seen(6) - seen(5), 32L)
  }

  test("a taken forward branch pays the branch redirect, not the loop rule") {
    val offsets = Vec(0x10L, 0x14L, 0x20L)
    val seen    = begins(Architecture.gfx1036, offsets, Vec(0x10L -> Some(0x20L), 0x20L -> None))
    assertEquals(seen(1) - seen(0), 23L)
  }

  test("a stream without instruction addresses pays the branch redirect") {
    val recorder  = ProfileRecorder()
    val owner     = MachineUnit(Coordinates(0, 0, 0), 0, 32.unsafe[Int >= 0], MachineUnit.State.Running)
    val workgroup = Coordinates(0, 0, 0)
    def at(lane: Int): Fault.Location =
      Fault.Location("k", Some("k"), None, Some(workgroup), Some(lane.unsafe[Int >= 0]))
    val branch = new State(0L, 0, warp, "BRA") { override def unit: MachineUnit = owner }
    val next   = new State(1L, 0, warp, "IADD3 R1, R1, R1, R1") { override def unit: MachineUnit = owner }
    assertEquals(recorder.instruction(at(0), branch), Right(()))
    recorder.branch(taken = true, 0x10L)
    assertEquals(recorder.instruction(at(1), next), Right(()))
    val result = TimingReplay.replay(recorder.stream, Architecture.gfx1036)
    assertEquals(result.entries.map(_.begin), Vec(0L, 23L))
  }

  test("a gfx1036 wave64 vector load or LDS read takes a second address pass in the replay") {
    def gaps(load: String, wave: Int): Vec[Long] = {
      val stream = HardwareLoops
        .stream(HardwareLoops.gfx1036Loads(load), 1, 65536L, 4L, wave)
        .fold(fail(_), identity)
      val begins = TimingReplay.replay(stream, Architecture.gfx1036).entries.map(_.begin).slice(1, 17)
      begins.zip(begins.tail).map((first, second) => second - first).distinct
    }
    Vec("global_load_dword", "ds_read_b32").foreach { load =>
      assertEquals(gaps(load, 32), Vec(1L), load)
      assertEquals(gaps(load, 64), Vec(2L), load)
    }
  }

  test("a real gfx1036 loop pays the same redirect in the replay and the static model") {
    def compared(name: String, expected: Long): Unit = {
      val rows     = HardwareLoops.gfx1036(name)
      val replayed = TimingReplay
        .replay(loopStream(rows), Architecture.gfx1036)
        .entries
      val replayedRedirects =
        Vec.tabulate(3)(trip => (trip + 1) * rows.size).map(top => replayed(top).begin - replayed(top - 1).begin)
      def cost(architecture: Architecture): Double =
        PipelineSimulator
          .simulate(
            architecture,
            Some(Occupancy(1, 1, Architecture.gfx1036.limits.subgroups.value, Map.empty)),
            PipelineSimulator.Stream.repeat(loopOps(rows))
          )
          .cyclesPerIteration
      val redirected     = cost(Architecture.gfx1036)
      val plain          = cost(Architecture.gfx1036.copy(branchRedirect = None))
      val staticRedirect = math.round(redirected - plain) + 1L
      assert(staticRedirect == expected, s"$name static redirect $staticRedirect")
      assertEquals(replayedRedirects, Vec.fill(3)(expected), s"$name replay redirects")
    }
    compared("stream_ffma_1", 11L)
    compared("stream_ffma_8", 23L)
  }

  test("a back-edge redirect is no more trusted than the fetch line that chose it") {
    val guessed      = Architecture.Source.Estimate("the test's line")
    val architecture = Architecture.gfx1036.copy(fetchLine = Some(Architecture.Sourced(64, guessed)))
    assertEquals(architecture.backEdgeRedirect(0x40L, Some(0x64L)).map(_.source), Some(guessed))
    assertEquals(architecture.backEdgeRedirect(0x40L, Some(0x88L)).map(_.source), Some(guessed))
  }

  test("a loop trip restarts the fp64 pipe after its first result") {
    def timed(restart: Boolean): TimingReplay.Result = {
      val recorder = ProfileRecorder()
      issue(recorder, 0x10L, 0L, "DFMA R1, R1, R1, R1", pipe = Some(Pipe.Fp64))
      issue(recorder, 0x18L, 1L, "BRA 0x10")
      recorder.branch(taken = true, 0x10L)
      issue(recorder, 0x10L, 2L, "DFMA R1, R1, R1, R1", pipe = Some(Pipe.Fp64))
      val base = Architecture.sm89.copy(branchRedirect = None)
      replay(recorder, architecture = if (restart) base else base.copy(pipeRestart = Map.empty), limit = 1000L)
    }
    val plain     = timed(restart = false)
    val restarted = timed(restart = true)
    val first     = restarted.entries.head
    assert(plain.entries.last.begin < first.end + 21L, s"began at ${plain.entries.last.begin}")
    assert(restarted.entries.last.begin >= first.end + 21L, s"began at ${restarted.entries.last.begin}")
  }

  test("a wave issues its next instruction no sooner than the architecture's wave issue interval") {
    val recorder = ProfileRecorder()
    issue(recorder, 0x10L, 0L, "s_nop 0")
    issue(recorder, 0x18L, 1L, "s_nop 0")
    val result = replay(recorder, architecture = Architecture.gfx906)
    assertEquals(result.entries.map(_.begin), Vec(0L, 4L))
  }

  test("the profile stream version covers the asynchronous kinds it encodes") {
    assertEquals(ProfileStream.Version, 11)
  }

  test("the timing JSON schema version covers its field types") {
    assertEquals(TimingReport.Schema, 3)
  }

  test("a zero-rate pipe drops its demand instead of overflowing") {
    val recorder = ProfileRecorder()
    issue(recorder, 0x10L, 0L, "FFMA R1, R1, R1, R1", pipe = Some(Pipe.Fma))
    issue(recorder, 0x18L, 1L, "FFMA R2, R2, R2, R2", pipe = Some(Pipe.Fma))
    val slow = Architecture.sm89.copy(throughput =
      Architecture.sm89.throughput.copy(
        fma = Architecture.Sourced(0.0, Architecture.Source.Documented("a pipe with no rate in the test"))
      )
    )
    val result = replay(recorder, architecture = slow, limit = 100L)
    assert(!result.counters.truncated)
    assertEquals(result.entries.size, 2)
  }

  test("workgroups are timed in the order they first issue") {
    val recorder = ProfileRecorder()
    val order    = Vector(Coordinates(3, 0, 0), Coordinates(1, 0, 0), Coordinates(2, 0, 0), Coordinates(0, 0, 0))
    order.zipWithIndex.foreach { (coordinates, index) =>
      val owner = MachineUnit(coordinates, 0, 32.unsafe[Int >= 0], MachineUnit.State.Running)
      val lanes = Vec.tabulate(32)(_.unsafe[Int >= 0])
      val state = new State(index.toLong, owner.ordinal, lanes, s"MOV R$index, $index;") {
        override def unit: MachineUnit = owner
      }
      assertEquals(recorder.instruction(at(0x10L + index * 8L), state), Right(()))
    }
    val result = TimingReplay.replay(
      recorder.stream,
      Architecture.sm89,
      placement = Some(PipelineSimulator.Placement(Vec(1, 0, 0, 0)))
    )
    assertEquals(result.entries.map(_.instruction), Vec(0))
  }

  test("a shared transfer takes the shared tier's latency, not the global one") {
    val recorder = ProfileRecorder()
    issue(recorder, 0x10L, 0L, "cp.async.bulk [buf], [src], 16, [bar];")
    recorder.asynchronous(0.unsafe, AsyncKind.Transfer, 0L, 16L)
    recorder.access(0.unsafe, Space.Shared, AccessKind.Write, 0L, 16.unsafe[Int >= 0])
    issue(recorder, 0x14L, 1L, "mbarrier.arrive [bar];")
    recorder.asynchronous(0.unsafe, AsyncKind.Arrive, 0L, 16L)
    recorder.asynchronous(0.unsafe, AsyncKind.Arrival, 0L, 1L)
    issue(recorder, 0x18L, 2L, "mbarrier.try_wait [bar], 0;")
    recorder.asynchronous(0.unsafe, AsyncKind.Wait, 0L, 0L)
    issue(recorder, 0x20L, 3L, "IADD3 R1, R1, R1, R1")
    val base = Architecture.sm89
    val slow = base.copy(latency =
      base.latency.copy(
        shared =
          Architecture.Sourced(200.0, Architecture.Source.Probed("shared in the test", "card", "driver", "toolkit")),
        l1 = Some(Architecture.Sourced(10.0, Architecture.Source.Estimate("global in the test")))
      )
    )
    val result = replay(recorder, architecture = slow, limit = 1000L)
    assert(!result.counters.truncated)
    assert(result.entries.last.begin >= 200L, s"began at ${result.entries.last.begin}")
  }

  test("a warp-wide arrive counts every lane's arrival") {
    val recorder = ProfileRecorder()
    issue(recorder, 0x10L, 0L, "mbarrier.init [bar], 32;")
    recorder.asynchronous(0.unsafe, AsyncKind.Init, 0L, 32L)
    issue(recorder, 0x18L, 1L, "mbarrier.arrive [bar];")
    (0 until 32).foreach(lane => recorder.asynchronous(lane.unsafe, AsyncKind.Arrival, 0L, 1L))
    issue(recorder, 0x20L, 2L, "mbarrier.try_wait.parity [bar], 0;")
    recorder.asynchronous(0.unsafe, AsyncKind.Wait, 0L, 0L)
    issue(recorder, 0x28L, 3L, "IADD3 R1, R1, R1, R1")
    val result = replay(recorder, limit = 100L)
    assert(!result.counters.truncated, s"truncated after ${result.counters.cycles} cycles")
    assertEquals(result.entries.size, 4)
  }

  test("a warp-wide arrive.expect_tx expects every lane's bytes") {
    val recorder = ProfileRecorder()
    issue(recorder, 0x10L, 0L, "mbarrier.init [bar], 32;")
    recorder.asynchronous(0.unsafe, AsyncKind.Init, 0L, 32L)
    issue(recorder, 0x18L, 1L, "mbarrier.arrive.expect_tx [bar], 32;")
    (0 until 32).foreach { lane =>
      recorder.asynchronous(lane.unsafe, AsyncKind.Arrive, 0L, 32L)
      recorder.asynchronous(lane.unsafe, AsyncKind.Arrival, 0L, 1L)
    }
    issue(recorder, 0x20L, 2L, "mbarrier.complete_tx [bar], 1024;")
    recorder.asynchronous(0.unsafe, AsyncKind.Complete, 0L, 1024L)
    issue(recorder, 0x28L, 3L, "mbarrier.try_wait.parity [bar], 0;")
    recorder.asynchronous(0.unsafe, AsyncKind.Wait, 0L, 0L)
    issue(recorder, 0x30L, 4L, "IADD3 R1, R1, R1, R1")
    val result = replay(recorder, limit = 100L)
    assert(!result.counters.truncated, s"truncated after ${result.counters.cycles} cycles")
    assertEquals(result.entries.size, 5)
  }

  test("the region between two probes reports its cycles, issues and stalls") {
    val recorder = ProfileRecorder()
    issue(recorder, 0x10L, 0L, "gemstone_probe_a nop;")
    issue(recorder, 0x18L, 1L, "FFMA R1, R1, R1, R1", RegisterUse(Vec.empty[String], Vec("%r1")))
    issue(recorder, 0x20L, 2L, "FFMA R2, R1, R1, R1", RegisterUse(Vec("%r1"), Vec("%r2")))
    issue(recorder, 0x28L, 3L, "gemstone_probe_b nop;")
    issue(recorder, 0x30L, 4L, "FFMA R3, R3, R3, R3")
    val result = replay(recorder, probes = Probe.marked(recorder.stream))
    val region = result.regions.find(_.from == "a").get
    assertEquals(region.to, Some("b": net.kurobako.gemstone.constraint.NonEmpty[String]))
    assertEquals(region.occurrences, 1L)
    assertEquals(region.cycles, 6L)
    assertEquals(region.issues, 3L)
    assertEquals(region.stalls.get(TimingReplay.Stall.Dependency), Some(3L))
    val tail = result.regions.find(_.from == "b").get
    assertEquals(tail.to, None)
    assertEquals(tail.cycles, 5L)
    assertEquals(tail.issues, 1L)
  }

  test("loop probes report one iteration per pass") {
    val recorder = ProfileRecorder()
    (0 until 5).foreach(index =>
      issue(recorder, 0x10L + index * 8L, index.toLong, s"IADD3 R$index, R$index, R$index, R$index")
    )
    val graph = ControlFlowGraph(
      Vec(Some(Vec(1)), Some(Vec(2)), Some(Vec(1, 3)), Some(Vec(4)), None),
      0
    )
    recorder.controlFlow("k", graph, Vec(0x10L, 0x18L, 0x20L, 0x28L, 0x30L))
    issue(recorder, 0x18L, 10L, "IADD3 R1, R1, R1, R1")
    issue(recorder, 0x20L, 11L, "IADD3 R2, R2, R2, R2")
    issue(recorder, 0x18L, 12L, "IADD3 R1, R1, R1, R1")
    issue(recorder, 0x20L, 13L, "IADD3 R2, R2, R2, R2")
    val result = replay(recorder, probes = Probe.loops(recorder.stream))
    val body   = result.regions.find(_.from == "loop0.header").get
    assertEquals(body.to, Some("loop0.latch": net.kurobako.gemstone.constraint.NonEmpty[String]))
    assertEquals(body.occurrences, 3L)
    assertEquals(body.issues, 3L)
    assertEquals(
      result.regions.find(region => region.from == "loop0.latch" && region.to.exists(_.raw == "loop0.header")).map(
        _.occurrences
      ),
      Some(2L)
    )
  }

  test("a probe crossed twice in a row continues its region") {
    val recorder = ProfileRecorder()
    issue(recorder, 0x10L, 0L, "gemstone_probe_a nop;")
    issue(recorder, 0x18L, 1L, "gemstone_probe_a nop;")
    issue(recorder, 0x20L, 2L, "gemstone_probe_b nop;")
    val result = replay(recorder, probes = Probe.marked(recorder.stream))
    assertEquals(
      result.regions.map(region => (region.from.raw, region.to.map(_.raw), region.occurrences)).toVector,
      Vector(("a", Some("b"), 1L), ("b", None, 1L))
    )
  }

  test("a boundary keeps the strongest probe name and reports the shadowed") {
    val recorder = ProfileRecorder()
    issue(recorder, 0x10L, 0L, "IADD3 R1, R1, R1, R1")
    issue(recorder, 0x18L, 1L, "IADD3 R2, R2, R2, R2")
    issue(recorder, 0x20L, 2L, "IADD3 R3, R3, R3, R3")
    val probes = Vec(Probe.Point("auto", "k", 1, Probe.Origin.Loop), Probe.Point("mine", "k", 1))
    val result = replay(recorder, probes = probes)
    assertEquals(result.regions.map(region => (region.from.raw, region.to.map(_.raw))).toVector, Vector(("mine", None)))
    assertEquals(
      result.shadowed.map((dropped, winner) => dropped.name.raw -> winner.name.raw).toVector,
      Vector(
        "auto" -> "mine"
      )
    )
    assert(TimingReport.jsonLines(result).exists(_.contains("\"record\":\"probe\"")))
  }

  test("an ambiguous probe set reports an error instead of regions") {
    val recorder = ProfileRecorder()
    issue(recorder, 0x10L, 0L, "IADD3 R1, R1, R1, R1")
    issue(recorder, 0x18L, 1L, "IADD3 R2, R2, R2, R2")
    val result = replay(recorder, probes = Vec(Probe.Point("a", "k", 0), Probe.Point("a", "k", 1)))
    assert(result.probeError.exists(_.contains("a")), result.probeError.toString)
    assert(result.regions.isEmpty)
    assert(TimingReport.jsonLines(result).exists(_.contains("\"error\"")))
  }

  test("the timing JSON is the pinned schema") {
    val recorder = ProfileRecorder()
    issue(recorder, 0x10L, 0L, "FFMA R1, R1, R1, R1", RegisterUse(Vec.empty[String], Vec("%r1")))
    issue(recorder, 0x18L, 1L, "FFMA R2, R1, R1, R1", RegisterUse(Vec("%r1"), Vec("%r2")))
    assertEquals(
      TimingReport.jsonLines(replay(recorder)),
      Vec(
        """{"record":"timing","schema":3,"cycles":5,"issueCycles":2,"issueDensity":0.4,"stalls":{"dependency":3},"source":{"kind":"inherited","detail":"from compiler encoding, the compiler's encoded issue stalls"}}""",
        """{"record":"instruction","index":0,"issues":1,"held":0,"stalls":{},"kernel":"k","text":"FFMA R1, R1, R1, R1","function":"k","address":"16"}""",
        """{"record":"instruction","index":1,"issues":1,"held":3,"stalls":{"dependency":3},"kernel":"k","text":"FFMA R2, R1, R1, R1","function":"k","address":"24"}"""
      )
    )
  }
}
