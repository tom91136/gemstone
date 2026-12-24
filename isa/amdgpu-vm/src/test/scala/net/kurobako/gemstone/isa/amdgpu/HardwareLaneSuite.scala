package net.kurobako.gemstone.isa.amdgpu

import VMIR.*
import hardwareLaneTables.*
import laneRuns.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.testing.*

class HardwareLaneSuite extends Suite {
  private val selects: Vec[Instruction] =
    Vec(
      Instruction.SMove(20, InstructionSource.Constant(0x76543210L)),
      Instruction.SMove(21, InstructionSource.Constant(0xfedcba98L))
    )

  private def inputs(op: LaneOp, lanes: Int): Vec[Vec[Long]] =
    Vec.tabulate(lanes)(lane => Vec((if (op.tied) 2000L else 1000L) + lane, 2000L + lane, (lane ^ 16) * 4L))

  private def shown(op: LaneOp, row: Vec[Long]): String = {
    val initial = inputs(op, row.size).map(_.head)
    row.zip(initial).map { (value, kept) =>
      if (value == kept) '.'
      else if (value == 0L) '-'
      else if (value >= 2000L && value < 2000L + row.size) digits((value - 2000L).toInt)
      else '?'
    }.mkString
  }

  for {
    (target, lanes, execs, ops) <- Vec(
      (Target("gfx1030"), 32, masks, lanesGfx1034),
      (Target("gfx1103"), 32, swizzleMasks, swizzleGfx1103),
      (Target("gfx906"), 64, swizzleMasks, swizzleGfx906)
    )
    op <- ops
  }
    test(s"$target hardware: ${op.op}") {
      val code = Vec.from(op.code.split(' ').flatMap(word => fixtures.words(java.lang.Long.parseLong(word, 16).toInt)))
      val run  = selects ++ program(target, code)
      val rows = Vec.from(op.rows.stripMargin.linesIterator.map(_.trim).filter(_.nonEmpty))
      assertEquals(rows.size, execs.size)
      val wrong = execs.zip(rows).flatMap { (mask, row) =>
        val produced = shown(op, laneResults(target, inputs(op, lanes), run, exec = mask))
        Option.when(produced != row)(f"  exec $mask%x: hardware $row, gemstone $produced")
      }
      if (wrong.nonEmpty)
        fail(s"${wrong.size} of ${execs.size} rows differ from the hardware:\n${wrong.mkString("\n")}")
    }
}
