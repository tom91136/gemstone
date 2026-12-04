package net.kurobako.gemstone.isa.sass

import net.kurobako.gemstone.isa.sass.Harness.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.*

class SeededAtomicSuite extends Suite {

  private val Threads = 128

  private val expected = (Threads * (Threads + 1) / 2).toLong

  private val aggregated =
    """S2R R0, SR_TID.X
      |LDC.64 R6, c[0x0][0x168]
      |LDG.E R4, [R6.64]
      |BSSY B0, `(after)
      |loop: IADD3 R8, R4, 0x2, RZ
      |YIELD
      |ATOMG.E.CAS.STRONG.GPU PT, R8, [R6.64], R4, R8
      |ISETP.NE.AND P0, PT, R8, R4, PT
      |IMAD.MOV.U32 R4, RZ, RZ, R8
      |@P0 BRA `(loop)
      |BSYNC B0
      |after: IADD3 R2, R0, 0x1, RZ
      |S2R R16, SR_LANEID
      |VOTEU.ANY UR4, UPT, PT
      |UFLO.U32 UR6, UR4
      |RED.E.ADD.STRONG.GPU [R6.64+0x10], R2
      |RED.E.ADD.STRONG.GPU [R6.64+0x14], R2
      |RED.E.ADD.STRONG.GPU [R6.64+0x18], R2
      |REDUX.SUM UR5, R2
      |ISETP.EQ.U32.AND P0, PT, R16, UR6, PT
      |IMAD.U32 R3, RZ, RZ, UR5
      |@P0 ATOMS.ADD RZ, [RZ], R3
      |BAR.SYNC 0
      |LDS R4, [RZ]
      |LDC.64 R10, c[0x0][0x160]
      |STG.E [R10.64], R4
      |EXIT""".stripMargin

  private val diverged =
    """S2R R0, SR_TID.X
      |LDC.64 R6, c[0x0][0x168]
      |LDC.64 R10, c[0x0][0x160]
      |YIELD
      |LOP3.LUT R1, R0, 0x1, RZ, 0xc0, !PT
      |ISETP.NE.AND P0, PT, R1, RZ, PT
      |IADD3 R12, RZ, 0x1, RZ
      |BSSY B0, `(after)
      |@P0 BRA `(odd)
      |ATOMG.E.ADD.STRONG.GPU PT, R2, [R6.64], R12
      |ATOMG.E.ADD.STRONG.GPU PT, R3, [R6.64], R12
      |BSYNC B0
      |odd: ATOMG.E.ADD.STRONG.GPU PT, R2, [R6.64], R12
      |ATOMG.E.ADD.STRONG.GPU PT, R3, [R6.64], R12
      |BSYNC B0
      |after: IMAD R14, R2, 0x100, R3
      |IMAD.WIDE.U32 R10, R0, 0x4, R10
      |STG.E [R10.64], R14
      |EXIT""".stripMargin

  private val schedules: Seq[(String, ConcurrencySchedule)] = (1L to 40L).map(seed =>
    s"random:$seed" -> ConcurrencySchedule.Random(seed)
  ) ++
    (1L to 10L).map(seed => s"pct:$seed:2" -> ConcurrencySchedule.Pct(seed, 2))

  test("a warp-aggregated shared add sums every lane once under every seeded schedule") {
    val kernel = program(89, aggregated, shared = 256)
    val wrong  = schedules.flatMap { (name, schedule) =>
      val total = kernel.launch(Threads, schedule = schedule)(Arg.zeros(4), Arg.zeros(32)).words(0).head
      Option.when(total != expected)(name -> total)
    }
    assertEquals(wrong, Seq.empty)
  }

  test("diverged paths of a warp interleave at memory points under seeded schedules") {
    val kernel   = program(89, diverged)
    val outcomes = schedules.map((_, schedule) =>
      kernel.launch(32, schedule = schedule)(Arg.zeros(128), Arg.zeros(4)).words(0)
    ).distinct
    assert(outcomes.size > 2, outcomes.size)
  }
}
