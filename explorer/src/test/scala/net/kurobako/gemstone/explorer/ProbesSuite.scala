package net.kurobako.gemstone.explorer

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.profile.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*
import net.kurobako.gemstone.vm.*
import net.kurobako.gemstone.vm.LaunchGeometry.*
import net.kurobako.gemstone.vm.LaunchObserver.*

/** Probe points named in the explorer resolve against the recorded stream and report their regions. */
class ProbesSuite extends Suite {

  private class State(val issued: Long, ordinal: Int >= 0, lanes: Vec[Int >= 0], val text: String)
      extends ArchitecturalState {
    def unit: MachineUnit =
      MachineUnit(Coordinates(0, 0, 0), ordinal, lanes.size.unsafe[Int >= 0], MachineUnit.State.Running)
    def begins: Boolean                          = true
    def subgroupSize: Int > 0                    = 32
    def eachLane(each: (Int >= 0) => Unit): Unit = lanes.foreach(each)
  }

  private val warp: Vec[Int >= 0] = Vec.tabulate(32)(_.unsafe[Int >= 0])

  private def record(recorder: ProfileRecorder, address: Long, ordinal: Long, text: String): Unit =
    assertEquals(
      recorder.instruction(
        Fault.Location(
          "k",
          Some("k"),
          Some(address.unsafe[Long >= 0]),
          Some(Coordinates(0, 0, 0)),
          Some(0.unsafe[Int >= 0])
        ),
        State(ordinal, 0, warp, text)
      ),
      Right(())
    )

  test("named probes resolve by address and a missing one is an error") {
    val recorder = ProfileRecorder()
    record(recorder, 0x10L, 0L, "IADD3 R1, R1, R1, R1")
    record(recorder, 0x18L, 1L, "IADD3 R2, R2, R2, R2")
    assertEquals(
      Probes.resolve(recorder.stream, Vec(Probes.Named("a", 0x18L))).map(_.map(_.instruction).toVector),
      Right(Vector(1))
    )
    assert(Probes.resolve(recorder.stream, Vec(Probes.Named("a", 0x99L))).isLeft)
  }

  test("a replay that reaches its limit reports partial regions") {
    val recorder = ProfileRecorder()
    record(recorder, 0x10L, 0L, "IADD3 R1, R1, R1, R1")
    record(recorder, 0x18L, 1L, "mbarrier.try_wait [bar], 0;")
    recorder.asynchronous(0.unsafe[Int >= 0], AsyncKind.Wait, 0L, 0L)
    record(recorder, 0x20L, 2L, "IADD3 R2, R2, R2, R2")
    val named  = Vec(Probes.Named("a", 0x10L), Probes.Named("b", 0x18L))
    val result = Probes.regions(recorder.stream, Architecture.sm89, named, 10000L).value
    assert(result.counters.truncated, result.counters.toString)
    assert(result.regions.exists(region => region.from.raw == "a"), result.regions.toString)
  }

  test("the regions between named probes cover the stream between them") {
    val recorder = ProfileRecorder()
    record(recorder, 0x10L, 0L, "IADD3 R1, R1, R1, R1")
    record(recorder, 0x18L, 1L, "IADD3 R2, R2, R2, R2")
    record(recorder, 0x20L, 2L, "IADD3 R3, R3, R3, R3")
    val named  = Vec(Probes.Named("a", 0x10L), Probes.Named("b", 0x20L))
    val result = Probes.regions(recorder.stream, Architecture.sm89, named).value
    val region = result.regions.find(region => region.from == "a" && region.to.exists(_.raw == "b")).get
    assertEquals(region.issues, 2L)
    assert(region.cycles > 0L)
  }
}
