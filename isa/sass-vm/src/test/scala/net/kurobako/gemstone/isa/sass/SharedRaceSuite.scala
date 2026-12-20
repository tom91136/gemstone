package net.kurobako.gemstone.isa.sass

import net.kurobako.gemstone.isa.sass.Harness.*
import net.kurobako.gemstone.isa.sass.fixtures.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.*

class SharedRaceSuite extends Suite {

  private def kernel(body: Vector[String]): Vector[String] =
    Vector("S2R R0, SR_TID.X", "IMAD R1, R0, 0x4, RZ") ++ body ++
      Vector("LDC.64 R2, c[0x0][0x160]", "STG.E [R2.64], R4", "EXIT")

  private val racy = kernel(Vector("STS [R1], R0", "LDS R4, [RZ]"))

  private val ordered = kernel(Vector("STS [R1], R0", "BAR.SYNC 0", "LDS R4, [RZ]"))

  private val atomics = kernel(Vector("MOV R5, 1", "ATOMS.ADD RZ, [RZ], R5", "BAR.SYNC 0", "LDS R4, [RZ]"))

  private val spin = kernel(Vector(
    "MOV R14, RZ",
    "MOV R15, RZ",
    "BAR.SYNC 0",
    "retry: LDS.64 R12, [RZ]",
    "DADD R14, R12, 0.75",
    "ATOMS.CAST.SPIN.64 R14, [RZ], R12, R14",
    "ISETP.EQ.U32.AND P3, PT, R14, 0x1, PT",
    "ISETP.EQ.U32.AND.EX P3, PT, R15, RZ, PT, P3",
    "@!P3 BRA `(retry)"
  ))

  private val spinUsed = kernel(Vector(
    "MOV R14, RZ",
    "MOV R15, RZ",
    "BAR.SYNC 0",
    "retry: LDS.64 R12, [RZ]",
    "STS.64 [0x40], R12",
    "DADD R14, R12, 0.75",
    "ATOMS.CAST.SPIN.64 R14, [RZ], R12, R14",
    "ISETP.EQ.U32.AND P3, PT, R14, 0x1, PT",
    "ISETP.EQ.U32.AND.EX P3, PT, R15, RZ, PT, P3",
    "@!P3 BRA `(retry)"
  ))

  private val maxwellAddSpin = kernel(Vector(
    "MOV R19, 0x1",
    "MOV R20, RZ",
    "BAR.SYNC 0",
    "SSY `(done)",
    "LDS.U.64 R16, [RZ]",
    "IADD R13.CC, R16, R19",
    "IADD.X R6, R17, R20",
    "retry: MOV R10, R13",
    "MOV R11, R6",
    "MOV R8, R16",
    "MOV R9, R17",
    "ATOMS.CAS.U64 R10, [RZ], R8, R10",
    "IADD RZ.CC, -R10, R16",
    "ISETP.EQ.U32.X.AND P2, PT, R17, R11, PT",
    "@!P2 IADD R13.CC, R10, R19",
    "@!P2 MOV R16, R10",
    "@!P2 MOV R17, R11",
    "@!P2 IADD.X R6, R11, R20",
    "@!P2 BRA `(retry)",
    "SYNC",
    "done: MOV R4, R10"
  ))

  private val maxwellMinSpin = kernel(Vector(
    "MOV R10, R0",
    "MOV R11, RZ",
    "MOV R6, 0x100",
    "MOV R7, RZ",
    "ISETP.EQ.U32.AND P0, PT, R0, RZ, PT",
    "@P0 STS.64 [RZ], R6",
    "BAR.SYNC 0",
    "SSY `(done)",
    "LDS.U.64 R18, [RZ]",
    "retry: IADD RZ.CC, -R18, R10",
    "ISETP.GE.U32.X.AND P2, PT, R11, R19, PT",
    "@P2 SYNC",
    "MOV R8, R18",
    "MOV R9, R19",
    "ATOMS.CAS.U64 R6, [RZ], R8, R10",
    "IADD RZ.CC, R6, -R18",
    "MOV R18, R6",
    "ISETP.NE.U32.X.AND P2, PT, R7, R19, PT",
    "MOV R19, R7",
    "@P2 BRA `(retry)",
    "SYNC",
    "done: MOV R4, RZ"
  ))

  private def run(lines: Vector[String], races: Option[RaceMonitor], sm: Int = 86): Unit =
    program(
      sm,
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

  test("Kepler's LDSLK and STSCUL shared atomic reports no race") {
    val checked = monitor()
    val kernel  = load(35, Fixture.listing("keplerSharedAtomicsSm35"), "kepler_shared_atomics", shared = 24)
    val _       = kernel.launch(64, control = TaskControl(races = Some(checked)))(Arg.zeros(24))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("the expected-value load of a compare-and-store spin reports no race with its CAS") {
    val checked = monitor()
    run(spin, Some(checked))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("Maxwell's 64-bit ATOMS.CAS.U64 spin loop reports no race with its preamble load") {
    val checked = monitor()
    run(maxwellAddSpin, Some(checked), sm = 50)
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("Maxwell's 64-bit ATOMS.CAS.U64 min spin with predicated SYNC reports no race") {
    val checked = monitor()
    run(maxwellMinSpin, Some(checked), sm = 50)
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("a load of the CAS address that is used elsewhere still reports a race with the CAS") {
    val checked = monitor()
    run(spinUsed, Some(checked))
    assert(
      checked.reports.exists(race =>
        Set(race.first.instruction, race.second.instruction) == Set(0x50L, 0x80L)
      ),
      s"no report names the load at 0x50 and the CAS at 0x80: ${checked.reports.map(_.describe)}"
    )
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
