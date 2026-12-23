package net.kurobako.gemstone.profile

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.flow.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*
import net.kurobako.gemstone.vm.*
import net.kurobako.gemstone.vm.LaunchGeometry.*

class ProbeSuite extends Suite {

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

  test("a marker is the name after gemstone_probe_ in an instruction's text") {
    assertEquals(Probe.marker("gemstone_probe_a nop;").map(name => name: String), Some("a"))
    assertEquals(Probe.marker("@P0 BRA `(gemstone_probe_stage.2);").map(name => name: String), Some("stage.2"))
    assertEquals(Probe.marker("IADD3 R1, R1, R1, R1"), None)
    assertEquals(Probe.marker("gemstone_probe_ nop;"), None)
  }

  test("a stream's markers become named probe points") {
    val recorder = ProfileRecorder()
    record(recorder, 0x10L, 0L, "gemstone_probe_a nop;")
    record(recorder, 0x18L, 1L, "IADD3 R1, R1, R1, R1")
    record(recorder, 0x20L, 2L, "gemstone_probe_b nop;")
    assertEquals(
      Probe.marked(recorder.stream),
      Vec(Probe.Point("a", "k", 0, Probe.Origin.Marker), Probe.Point("b", "k", 2, Probe.Origin.Marker))
    )
  }

  test("a loop names its header and each latch") {
    val recorder = ProfileRecorder()
    val graph    = ControlFlowGraph(Vec(Some(Vec(1)), Some(Vec(2)), Some(Vec(1, 3)), Some(Vec(4)), None), 0)
    recorder.controlFlow("k", graph, Vec(0x10L, 0x18L, 0x20L, 0x28L, 0x30L))
    assertEquals(
      Probe.loops(recorder.stream),
      Vec(
        Probe.Point("loop0.header", "k", 1, Probe.Origin.Loop),
        Probe.Point("loop0.latch", "k", 2, Probe.Origin.Loop)
      )
    )
  }

  test("loops of several graphs have distinct names") {
    val recorder = ProfileRecorder()
    val graph    = ControlFlowGraph(Vec(Some(Vec(1)), Some(Vec(2)), Some(Vec(1, 3)), Some(Vec(4)), None), 0)
    recorder.controlFlow("k", graph, Vec(0x10L, 0x18L, 0x20L, 0x28L, 0x30L))
    recorder.controlFlow("called", graph, Vec(0x50L, 0x58L, 0x60L, 0x68L, 0x70L))
    assertEquals(
      Probe.loops(recorder.stream).map(_.name.raw).toVector,
      Vector("k#0.loop0.header", "k#0.loop0.latch", "called#1.loop0.header", "called#1.loop0.latch")
    )
  }

  test("a user probe wins over a marker, and a marker over a loop") {
    val loop     = Probe.Point("loop0.header", "k", 1, Probe.Origin.Loop)
    val marker   = Probe.Point("stage", "k", 1, Probe.Origin.Marker)
    val user     = Probe.Point("mine", "k", 1)
    val resolved = Probe.resolve(Vec(loop, marker, user)).value
    assertEquals(resolved.points.map(_.name.raw).toVector, Vector("mine"))
    assertEquals(
      resolved.shadowed.map((dropped, winner) => dropped.name.raw -> winner.name.raw).toVector,
      Vector("loop0.header" -> "mine", "stage" -> "mine")
    )
  }

  test("the same user name at two addresses is an error") {
    assert(Probe.resolve(Vec(Probe.Point("a", "k", 1), Probe.Point("a", "k", 2))).isLeft)
    assert(Probe.resolve(Vec(Probe.Point("a", "k", 1), Probe.Point("a", "k", 1))).isRight)
  }

  test("an address names the instruction it locates, and a missing one is an error") {
    val recorder = ProfileRecorder()
    record(recorder, 0x10L, 0L, "nop;")
    record(recorder, 0x18L, 1L, "nop;")
    record(recorder, 0x18L, 2L, "nop;")
    assertEquals(Probe.at(recorder.stream, "a", "k", 0x18L), Right(Vec(Probe.Point("a", "k", 1))))
    assertEquals(Probe.at(recorder.stream, "a", 0x18L), Right(Vec(Probe.Point("a", "k", 1))))
    assert(Probe.at(recorder.stream, "a", "k", 0x99L).isLeft)
    assert(Probe.at(recorder.stream, "a", "other", 0x18L).isLeft)
  }

  test("a probe spec is a name and a decimal or hexadecimal address") {
    def shown(spec: String): Either[String, (String, Long)] =
      Probe.parse(spec).map((name, address) => (name: String) -> address)
    assertEquals(shown("region_a@0x18"), Right(("region_a", 0x18L)))
    assertEquals(shown("b@24"), Right(("b", 24L)))
    assert(shown("@24").isLeft)
    assert(shown("a@").isLeft)
    assert(shown("a@zz").isLeft)
  }
}
