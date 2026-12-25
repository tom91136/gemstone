package net.kurobako.gemstone.isa.sass

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.isa.sass.Harness.*
import net.kurobako.gemstone.memory.*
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

  private val uninitialisedLocal = kernel(Vector("MOV R5, 0xfffdb0", "LDL R4, [R5]"))

  private val initialisedLocal = kernel(Vector("MOV R5, 0xfffdb0", "STL [R5], R0", "LDL R4, [R5]"))

  test("a load of local memory that the thread never stored reports the load") {
    val checked = monitor()
    run(uninitialisedLocal, Some(checked))
    assert(checked.detected > 0L, "nothing was reported")
    assert(
      checked.reports.forall(finding =>
        finding.kind == StrictMonitor.Kind.Uninitialised && finding.instruction == 3 * 16L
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

  private val globalRead =
    "LDC.64 R2, c[0x0][0x160]; LDC.64 R4, c[0x0][0x168]; LDG.E R6, [R2.64]; STG.E [R4.64], R6; EXIT"
  private val globalWrite = "LDC.64 R2, c[0x0][0x160]; MOV R6, 0x7; STG.E [R2.64], R6; EXIT"

  private def atomicOn(operation: String) =
    s"LDC.64 R2, c[0x0][0x160]; MOV R7, 0x7; ATOMG.E.$operation.STRONG.GPU PT, R6, [R2.64], R7; EXIT"

  private val globalStrongStore = "LDC.64 R2, c[0x0][0x160]; MOV R7, 0x7; STG.E.STRONG.GPU [R2.64], R7; EXIT"

  private class Buffers {
    val memory: Memory = Memory()
    memory.trackWrites()
    val source: AllocationId = memory.allocate(64L)
    val out: AllocationId    = memory.allocate(64L)

    def launch(text: String, strict: Option[StrictMonitor]): Unit =
      program(86, text).launch(1, memory = memory, control = TaskControl(strict = strict))(
        Arg.Region(source),
        Arg.Region(out)
      ): Unit
  }

  test("a load of a global allocation that nothing wrote reports the load and the allocation") {
    val buffers = Buffers()
    val checked = monitor()
    buffers.launch(globalRead, Some(checked))
    assertEquals(
      checked.reports.map(finding => (finding.kind, finding.instruction)),
      Vector((StrictMonitor.Kind.Uninitialised, 2 * 16L))
    )
    assert(checked.reports.head.detail.contains(s"allocation ${buffers.source.raw}"), checked.reports.head.detail)
  }

  test("an atomic add on a global allocation that nothing wrote reports the atomic") {
    val buffers = Buffers()
    val checked = monitor()
    buffers.launch(atomicOn("ADD"), Some(checked))
    assertEquals(
      checked.reports.map(finding => (finding.kind, finding.instruction)),
      Vector((StrictMonitor.Kind.Uninitialised, 2 * 16L))
    )
  }

  for ((label, store) <- Seq("an exchange" -> atomicOn("EXCH"), "a strong store" -> globalStrongStore))
    test(s"$label on a global allocation that nothing wrote reports nothing and a later load reports nothing") {
      val buffers = Buffers()
      val checked = monitor()
      buffers.launch(store, Some(checked))
      assertEquals(checked.reports.map(_.describe), Vector.empty)
      buffers.launch(globalRead, Some(checked))
      assertEquals(checked.reports.map(_.describe), Vector.empty)
    }

  test("a global allocation filled by a host copy-in reports nothing") {
    val buffers = Buffers()
    val checked = monitor()
    assertEquals(buffers.memory.write(buffers.source, 0L, Vec[Byte](1, 2, 3, 4)), Right(()))
    buffers.launch(globalRead, Some(checked))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("a global allocation filled by a host scalar write reports nothing") {
    val buffers = Buffers()
    val checked = monitor()
    assertEquals(buffers.memory.writeValue(buffers.source, 0L, 0L, 4), Right(()))
    buffers.launch(globalRead, Some(checked))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("a global allocation written by an earlier kernel reports nothing in the next") {
    val buffers = Buffers()
    val checked = monitor()
    buffers.launch(globalWrite, Some(checked))
    buffers.launch(globalRead, Some(checked))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("with strict off a global load builds no global initialisation check") {
    val buffers      = Buffers()
    val strictBefore = GlobalInitCheck.created
    buffers.launch(globalRead, Some(monitor()))
    assert(GlobalInitCheck.created > strictBefore, "a strict launch built no check on the calling thread")
    val before = GlobalInitCheck.created
    buffers.launch(globalRead, None)
    assertEquals(GlobalInitCheck.created, before)
  }
}
