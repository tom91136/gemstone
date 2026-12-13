package net.kurobako.gemstone.isa.sass

import net.kurobako.gemstone.isa.sass.Harness.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.*

class WarpRaceSuite extends Suite {

  private def exchange(sync: String): String =
    Vector(
      "S2R R0, SR_TID.X",
      "IMAD R1, R0, 0x4, RZ",
      "IADD3 R6, R0, 0x1, RZ",
      "IADD3 R5, R1, -0x40, RZ",
      "ISETP.GE.U32.AND P0, PT, R0, 16, PT",
      "MOV R4, RZ",
      "MOV R9, -1",
      "@P0 BRA 0x90",
      "STS [R1], R6",
      sync,
      "ISETP.LT.U32.AND P1, PT, R0, 16, PT",
      s"@P1 BRA 0x${(0xd0 + 0x10 * (sync.split("; ").length - 1)).toHexString}",
      "LDS R4, [R5]",
      "LDC.64 R2, c[0x0][0x160]",
      "IMAD.WIDE.U32 R2, R0, 0x4, R2",
      "STG.E [R2.64], R4",
      "EXIT"
    ).mkString("; ")

  private def predicatedExchange(sync: String): String =
    Vector(
      "S2R R0, SR_TID.X",
      "IMAD R1, R0, 0x4, RZ",
      "IADD3 R6, R0, 0x1, RZ",
      "IADD3 R5, R1, -0x40, RZ",
      "ISETP.GE.U32.AND P0, PT, R0, 16, PT",
      "MOV R4, RZ",
      "@!P0 STS [R1], R6",
      sync,
      "@P0 LDS R4, [R5]",
      "LDC.64 R2, c[0x0][0x160]",
      "IMAD.WIDE.U32 R2, R0, 0x4, R2",
      "STG.E [R2.64], R4",
      "EXIT"
    ).mkString("; ")

  private val unsynchronised = "NOP"
  private val syncwarp       = "WARPSYNC R9"
  private val shuffle        = "SHFL.IDX PT, R7, R6, 0x0, 0x1f"

  private def reportsOf(sm: Int, text: String): Vector[String] = {
    val checked = RaceMonitor(_ => Right(()))
    program(sm, text, shared = 256).launch(32, control = TaskControl(races = Some(checked)))(Arg.zeros(128)): Unit
    checked.reports.map(_.describe).toVector
  }

  private def reports(sm: Int, sync: String): Vector[String] = reportsOf(sm, exchange(sync))

  test("diverged lanes of a warp that exchange shared memory without a warp sync race on sm_70 and newer") {
    for (sm <- Seq(70, 80, 86, 90))
      assert(reports(sm, unsynchronised).nonEmpty, s"sm_$sm: no race was reported")
  }

  test("the same exchange behind WARPSYNC reports nothing") {
    assertEquals(reports(86, syncwarp), Vector.empty[String])
  }

  test("the same exchange behind a WARPSYNC and a shuffle reports nothing") {
    assertEquals(reports(86, s"$syncwarp; $shuffle"), Vector.empty[String])
  }

  test("a shuffle alone names no member lanes, so it does not order the exchange") {
    assert(reports(86, shuffle).nonEmpty, "no race was reported")
  }

  test("the same exchange on sm_60 reports nothing") {
    assertEquals(reports(60, unsynchronised), Vector.empty[String])
  }

  test("halves of one warp that never diverge are ordered without a warp sync") {
    for (sm <- Seq(70, 80, 86, 90))
      assertEquals(reportsOf(sm, predicatedExchange(unsynchronised)), Vector.empty[String], s"sm_$sm")
  }

  test("a collective between predicated halves keeps them ordered") {
    assertEquals(reportsOf(86, predicatedExchange(shuffle)), Vector.empty[String])
  }

  test("with checks off the racy kernel runs and gives the result it gives with checks on") {
    val kernel  = program(86, exchange(unsynchronised), shared = 256)
    val checked = TaskControl(races = Some(RaceMonitor(_ => Right(()))))
    assertEquals(
      kernel.launch(32)(Arg.zeros(128)).words(0),
      kernel.launch(32, control = checked)(Arg.zeros(128)).words(0)
    )
  }

  private def exitLate(before: String): String =
    Vector(
      "S2R R0, SR_TID.X",
      "ISETP.LT.U32.AND P0, PT, R0, 8, PT",
      "MOV R9, -1",
      "@P0 BRA 0xb0",
      before,
      "WARPSYNC R9",
      "LDC.64 R2, c[0x0][0x160]",
      "IMAD.WIDE.U32 R2, R0, 0x4, R2",
      "MOV R5, 1",
      "STG.E [R2.64], R5",
      "EXIT",
      "MOV R7, RZ",
      "IADD3 R7, R7, 0x1, RZ",
      "ISETP.LT.U32.AND P1, PT, R7, 50, PT",
      "@P1 BRA 0xc0",
      "EXIT"
    ).mkString("; ")

  private val schedules: Vector[(String, ConcurrencySchedule)] = (0L until 200L).map(seed =>
    s"random:$seed" -> ConcurrencySchedule.Random(seed)
  ).toVector ++
    (0L until 50L).map(seed => s"pct:$seed:2" -> ConcurrencySchedule.Pct(seed, 2)).toVector

  private def failing(before: String): Vector[String] =
    schedules.flatMap { (name, schedule) =>
      val outcome = program(86, exitLate(before)).run(32, schedule = schedule)(Arg.zeros(128))
      val words   = outcome.map(_.words(0).take(32).toVector)
      Option.when(words != Right(Vector.tabulate(32)(lane => if (lane < 8) 0L else 1L)))(s"$name: $words")
    }

  test("lanes that exit late complete under seeded schedules while the rest wait at a WARPSYNC") {
    val found = failing("NOP")
    assertEquals(found.size, 0, s"${found.size} of ${schedules.size} schedules failed, first: ${found.take(3)}")
  }

  test("lanes that exit late complete under seeded schedules when the waiting path ran ahead of the WARPSYNC") {
    val found = failing("MOV R6, 1")
    assertEquals(found.size, 0, s"${found.size} of ${schedules.size} schedules failed, first: ${found.take(3)}")
  }

  private val twoSites: String = Vector(
    "S2R R0, SR_TID.X",
    "IMAD R1, R0, 0x4, RZ",
    "IADD3 R6, R0, 0x1, RZ",
    "IADD3 R5, R1, -0x40, RZ",
    "ISETP.GE.U32.AND P0, PT, R0, 16, PT",
    "MOV R4, RZ",
    "MOV R9, -1",
    "@P0 BRA 0xb0",
    "STS [R1], R6",
    "WARPSYNC R9",
    "BRA 0xd0",
    "WARPSYNC R9",
    "LDS R4, [R5]",
    "LDC.64 R2, c[0x0][0x160]",
    "IMAD.WIDE.U32 R2, R0, 0x4, R2",
    "STG.E [R2.64], R4",
    "EXIT"
  ).mkString("; ")

  private val twoSitesResult = Vector.tabulate(32)(lane => if (lane < 16) 0L else lane - 15L)

  test("two WARPSYNC sites with one mask meet on sm_70 and newer, and the high half reads what the low half stored") {
    for (sm <- Seq(70, 80, 86, 90))
      assertEquals(
        program(sm, twoSites, shared = 256).launch(32)(Arg.zeros(128)).words(0).take(32).toVector,
        twoSitesResult,
        s"sm_$sm"
      )
  }

  test("two WARPSYNC sites with one mask meet under 200 random and 50 pct schedules") {
    val failed = schedules.flatMap { (name, schedule) =>
      val words = program(86, twoSites, shared = 256).run(32, schedule = schedule)(Arg.zeros(128))
        .map(_.words(0).take(32).toVector)
      Option.when(words != Right(twoSitesResult))(s"$name: $words")
    }
    assertEquals(failed.size, 0, s"${failed.size} of ${schedules.size} schedules failed, first: ${failed.take(3)}")
  }

  test("two WARPSYNC sites with one mask report no race on the exchange") {
    val checked = RaceMonitor(_ => Right(()))
    val result  = program(86, twoSites, shared = 256).launch(32, control = TaskControl(races = Some(checked)))(
      Arg.zeros(128)
    )
    assertEquals(result.words(0).take(32).toVector, twoSitesResult)
    assertEquals(checked.reports.map(_.describe).toVector, Vector.empty[String])
  }

  test("two WARPSYNC sites do not meet on sm_60, where all threads must execute the same instruction") {
    val outcome = program(60, twoSites, shared = 256).run(32)(Arg.zeros(128))
    assert(outcome.isLeft, "the two sites met")
  }
}
