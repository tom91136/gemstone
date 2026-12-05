package net.kurobako.gemstone.isa.sass

import net.kurobako.gemstone.isa.sass.Harness.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.*

class StrictSuite extends Suite {

  private def kernel(body: Vector[String]): Vector[String] =
    Vector("S2R R0, SR_TID.X", "IMAD R1, R0, 0x4, RZ") ++ body ++
      Vector("LDC.64 R2, c[0x0][0x160]", "STG.E [R2.64], R4", "EXIT")

  private val uninitialised = kernel(Vector("LDS R4, [RZ]"))

  private val initialised = kernel(Vector("STS [R1], R0", "BAR.SYNC 0", "LDS R4, [RZ]"))

  private def run(lines: Vector[String], strict: Option[StrictMonitor]): Unit =
    program(86, lines.mkString("; "), shared = 256).launch(64, control = TaskControl(strict = strict))(
      Arg.zeros(16)
    ): Unit

  private def monitor() = StrictMonitor(_ => Right(()))

  test("a load of shared memory that nothing stored reports the load") {
    val checked = monitor()
    run(uninitialised, Some(checked))
    assert(checked.detected > 0L, "nothing was reported")
    assert(
      checked.reports.forall(finding =>
        finding.kind == StrictMonitor.Kind.Uninitialised && finding.instruction == 2 * 16L
      ),
      checked.reports.map(_.describe).toString
    )
  }

  test("a load of shared memory that the block stored first reports nothing") {
    val checked = monitor()
    run(initialised, Some(checked))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("with strict off the uninitialised kernel runs and no initialisation shadow is allocated") {
    val strictBefore = InitShadow.created
    run(uninitialised, Some(monitor()))
    assert(InitShadow.created > strictBefore, "a strict launch built no shadow on the calling thread")
    val before = InitShadow.created
    run(uninitialised, None)
    assertEquals(InitShadow.created, before)
  }

  private def partial(skip: Boolean): Vector[String] = Vector(
    "S2R R0, SR_TID.X",
    s"ISETP.GE.U32.AND P0, PT, R0, ${if (skip) "0x20" else "0x100"}, PT",
    "@P0 EXIT",
    "BAR.SYNC 0",
    "LDC.64 R2, c[0x0][0x160]",
    "STG.E [R2.64], R4",
    "EXIT"
  )

  test("a workgroup barrier that half the threads exited before reports nothing") {
    val checked = monitor()
    run(partial(skip = true), Some(checked))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("a workgroup barrier that every thread reaches reports nothing") {
    val checked = monitor()
    run(partial(skip = false), Some(checked))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  private val uninitialisedLocal = kernel(Vector("LDL R4, [RZ]"))

  private val initialisedLocal = kernel(Vector("STL [RZ], R0", "LDL R4, [RZ]"))

  test("a load of local memory that the thread never stored reports the load") {
    val checked = monitor()
    run(uninitialisedLocal, Some(checked))
    assert(checked.detected > 0L, "nothing was reported")
    assert(
      checked.reports.forall(finding =>
        finding.kind == StrictMonitor.Kind.Uninitialised && finding.instruction == 2 * 16L
      ),
      checked.reports.map(_.describe).toString
    )
  }

  test("a load of local memory that the thread stored first reports nothing") {
    val checked = monitor()
    run(initialisedLocal, Some(checked))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("with strict off a local load allocates no initialisation shadow") {
    val strictBefore = InitShadow.created
    run(uninitialisedLocal, Some(monitor()))
    assert(InitShadow.created > strictBefore, "a strict launch built no shadow on the calling thread")
    val before = InitShadow.created
    run(uninitialisedLocal, None)
    assertEquals(InitShadow.created, before)
  }
}
