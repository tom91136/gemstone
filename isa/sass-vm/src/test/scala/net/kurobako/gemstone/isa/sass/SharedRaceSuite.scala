package net.kurobako.gemstone.isa.sass

import net.kurobako.gemstone.isa.sass.Harness.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.*

class SharedRaceSuite extends Suite {

  private def kernel(body: Vector[String]): Vector[String] =
    Vector("S2R R0, SR_TID.X", "IMAD R1, R0, 0x4, RZ") ++ body ++
      Vector("LDC.64 R2, c[0x0][0x160]", "STG.E [R2.64], R4", "EXIT")

  private val racy = kernel(Vector("STS [R1], R0", "LDS R4, [RZ]"))

  private val ordered = kernel(Vector("STS [R1], R0", "BAR.SYNC 0", "LDS R4, [RZ]"))

  private val atomics = kernel(Vector("MOV R5, 1", "ATOMS.ADD RZ, [RZ], R5", "BAR.SYNC 0", "LDS R4, [RZ]"))

  private def run(lines: Vector[String], races: Option[RaceMonitor]): Unit =
    program(
      86,
      lines.mkString("; "),
      shared = 256
    ).launch(64, control = TaskControl(races = races))(Arg.zeros(16)): Unit

  private def monitor() = RaceMonitor(_ => Right(()))

  test("a read of another warp's store with no barrier reports a race naming both instructions") {
    val checked = monitor()
    run(racy, Some(checked))
    assert(checked.detected > 0L, "no race was reported")
    assert(
      checked.reports.exists(race => race.first.instruction == 2 * 16L && race.second.instruction == 3 * 16L),
      s"no report names the store at 0x20 and the load at 0x30: ${checked.reports.map(_.describe)}"
    )
  }

  test("the same exchange behind a barrier reports nothing") {
    val checked = monitor()
    run(ordered, Some(checked))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("atomics on shared memory report nothing") {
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
