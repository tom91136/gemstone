package net.kurobako.gemstone.isa.sass

import net.kurobako.gemstone.isa.sass.Harness.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.*

class GlobalRaceSuite extends Suite {

  private def lastBlock(release: Vector[String], acquire: Vector[String]): Vector[String] =
    Vector(
      "S2R R0, SR_CTAID.X",
      "LDC.64 R2, c[0x0][0x160]",
      "IMAD.WIDE.U32 R4, R0, 0x4, R2",
      "IADD3 R6, R0, 0x1, RZ",
      "STG.E [R4.64], R6"
    ) ++ release ++ Vector(
      "MOV R7, 0x1",
      "ATOMG.E.ADD.STRONG.GPU PT, R8, [R2.64+0x100], R7",
      "ISETP.NE.AND P0, PT, R8, 0x1, PT",
      "@P0 EXIT"
    ) ++ acquire ++ Vector(
      "LDG.E R9, [R2.64]",
      "LDG.E R10, [R2.64+0x4]",
      "IADD3 R9, R9, R10, RZ",
      "STG.E [R2.64+0x200], R9",
      "EXIT"
    )

  private def flag(publish: Vector[String], consume: Vector[String]): Vector[String] =
    Vector(
      "S2R R0, SR_CTAID.X",
      "LDC.64 R2, c[0x0][0x160]",
      "ISETP.NE.AND P0, PT, R0, RZ, PT",
      s"@P0 BRA 0x${((6 + publish.size + 1) * 16).toHexString}",
      "MOV R6, 0x2a",
      "STG.E [R2.64], R6"
    ) ++ publish ++ Vector("EXIT") ++ consume ++ Vector(
      "LDG.E R9, [R2.64]",
      "STG.E [R2.64+0x200], R9",
      "EXIT"
    )

  private val counters = Vector(
    "LDC.64 R2, c[0x0][0x160]",
    "MOV R7, 0x1",
    "ATOMG.E.ADD.STRONG.GPU PT, R8, [R2.64+0x100], R7",
    "RED.E.ADD.STRONG.GPU [R2.64+0x100], R7",
    "EXIT"
  )

  private def wild(offset: Long): Vector[String] = Vector(
    "LDC.64 R2, c[0x0][0x160]",
    "MOV R7, 0x1",
    s"IADD3 R2, R2, 0x${offset.toHexString}, RZ",
    "STG.E [R2.64], R7",
    "EXIT"
  )

  private def run(lines: Vector[String], blocks: Int, races: Option[RaceMonitor]): Boolean =
    program(86, lines.mkString("; ")).run(1, grid = blocks, control = TaskControl(races = races))(
      Arg.zeros(1024)
    ).isRight

  private def monitor() = RaceMonitor(_ => Right(()))

  private val release = Vector("MEMBAR.SC.GPU")
  private val acquire = Vector("MEMBAR.SC.GPU")

  private def names(checked: RaceMonitor, first: Long, second: Long): Boolean =
    checked.reports.exists(race => race.first.instruction == first && race.second.instruction == second)

  test("a last-block reduction without a fence reports a race naming the store and the load") {
    val lines   = lastBlock(Vector.empty, Vector.empty)
    val checked = monitor()
    assert(run(lines, 2, Some(checked)))
    val store = 4 * 16L
    val load  = lines.indexOf("LDG.E R9, [R2.64]") * 16L
    assert(checked.detected > 0L, "no race was reported")
    assert(names(checked, store, load), s"no report names $store and $load: ${checked.reports.map(_.describe)}")
  }

  test("a last-block reduction with a fence on both sides reports nothing") {
    val checked = monitor()
    assert(run(lastBlock(release, acquire), 2, Some(checked)))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("a last-block reduction with fences at workgroup scope reports a race") {
    val checked = monitor()
    assert(run(lastBlock(Vector("MEMBAR.ALL.CTA"), Vector("MEMBAR.ALL.CTA")), 2, Some(checked)))
    assert(checked.detected > 0L, "no race was reported")
  }

  test("a flag released at workgroup scope and read from another workgroup reports a race on the data") {
    val checked = monitor()
    val lines   = flag(
      Vector("MEMBAR.ALL.CTA", "STG.E.STRONG.SM [R2.64+0x100], R6"),
      Vector("LDG.E.STRONG.SM R11, [R2.64+0x100]", "MEMBAR.ALL.CTA")
    )
    assert(run(lines, 2, Some(checked)))
    assert(
      names(checked, 5 * 16L, lines.indexOf("LDG.E R9, [R2.64]") * 16L),
      s"no report names the data store and load: ${checked.reports.map(_.describe)}"
    )
  }

  test("a flag released and acquired at device scope orders the data") {
    val checked = monitor()
    assert(run(
      flag(
        Vector("MEMBAR.SC.GPU", "STG.E.STRONG.GPU [R2.64+0x100], R6"),
        Vector("LDG.E.STRONG.GPU R11, [R2.64+0x100]", "CCTL.IVALL")
      ),
      2,
      Some(checked)
    ))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("a flag stored and loaded with no fence does not order the data") {
    val checked = monitor()
    assert(run(
      flag(Vector("STG.E.STRONG.GPU [R2.64+0x100], R6"), Vector("LDG.E.STRONG.GPU R11, [R2.64+0x100]")),
      2,
      Some(checked)
    ))
    assert(checked.detected > 0L, "no race was reported")
  }

  test("atomics on global memory report nothing") {
    val checked = monitor()
    assert(run(counters, 4, Some(checked)))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("with checks off the racy kernel runs and no global shadow is built") {
    val before = GlobalRaceShadow.created
    assert(run(lastBlock(Vector.empty, Vector.empty), 2, None))
    assertEquals(GlobalRaceShadow.created, before)
  }

  test("an address outside every allocation builds no shadow") {
    val checked = monitor()
    assert(!run(wild(0x1000000L), 1, Some(checked)))
    assertEquals(checked.globalPages, 0L)
  }
}
