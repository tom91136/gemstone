package net.kurobako.gemstone.profile

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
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
  private val hold                 = Some(Schedule.Encoded(1.unsafe[Int in 0 ~ 15], writeBarrier = false))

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
      placement: Option[PipelineSimulator.Placement] = None
  ): TimingReplay.Result = TimingReplay.replay(recorder.stream, Architecture.sm89, None, placement)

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
      var ordinal                                 = 0L
      def step(address: Long, text: String): Unit = {
        issue(recorder, address, ordinal, text)
        ordinal += 1L
      }
      def arrive(barrier: Long): Unit = {
        step(0x10L + barrier * 0x100L, s"mbarrier.arrive.expect_tx [bar$barrier], 256;")
        recorder.asynchronous(0.unsafe, AsyncKind.Arrive, barrier, 256L)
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
      Some(Schedule.Encoded(4.unsafe[Int in 0 ~ 15], writeBarrier = false))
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
}
