package net.kurobako.gemstone.isa.amdgpu

import IntegerSemantics.*
import VMIR.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.constraint.auto.*
import net.kurobako.gemstone.semantics.*

/** CDNA5's packed table permutes (CDNA5 ISA Reference Guide 15, V_PERM_PK16_B4_U4, _B6_U4 and _B8_U4): the 16 entries
  * of a lookup table that two source operands hold, most significant bits first, are selected by the 16 nibbles of a
  * third operand into the destination's dwords.
  */
private object PackedPermuteSemantics {

  /** The dwords of `source`: consecutive dwords of a vector register or of a scalar register span, and a constant's
    * dword followed by zeros.
    */
  private inline def spanned(source: InstructionSource, count: Int): Vec[(InstructionSource, Int)] = source match {
    case InstructionSource.VectorRegister(_)          => Vec((source, count))
    case InstructionSource.Scalar(index) if count > 1 =>
      Vec.tabulate(count)(offset => (InstructionSource.Scalar((index + offset).unsafe[ScalarRegisterIndex]), 1))
    case other => Vec((other, 1)) ++ Vec.fill(count - 1)((InstructionSource.Constant(0L), 1))
  }

  /** Two dwords as the 64-bit value they hold, the first the low one. */
  private inline def joined[V](inline algebra: Algebra[V], low: V, high: V): V =
    algebra.or(
      algebra.and(low, algebra.literal(0xffffffffL)),
      algebra.shiftLeft(algebra.and(high, algebra.literal(0xffffffffL)), algebra.literal(32L))
    )

  /** The `width` bits of the 128-bit table `high:low` from bit `start`, which may cross the halves. */
  private inline def tableBits[V](inline algebra: Algebra[V], low: V, high: V, start: V, width: Int in 1 ~ 64): V = {
    val offset = algebra.and(start, algebra.literal(63L))
    val inLow  = algebra.lessThan(start, algebra.literal(64L), signed = false)
    val within = algebra.lessOrEqual(
      algebra.add(offset, algebra.literal(width.toLong)),
      algebra.literal(64L),
      signed = false
    )
    val crossing = algebra.or(
      algebra.shiftRightLogical(low, offset),
      // offset is above 56 when the field crosses, so the shift stays below 64
      algebra.shiftLeft(high, algebra.subtract(algebra.literal(64L), offset))
    )
    algebra.select(
      inLow,
      algebra.select(
        within,
        algebra.truncate(algebra.shiftRightLogical(low, offset), width),
        algebra.truncate(crossing, width)
      ),
      algebra.truncate(algebra.shiftRightLogical(high, offset), width)
    )
  }

  /** `value`'s `width` bits placed at bit `start` of the 128-bit value `high:low`. Each accumulator appears once in the
    * result, so the rendered term of a whole lookup stays linear in its elements.
    */
  private inline def placed[V](
      inline algebra: Algebra[V],
      low: V,
      high: V,
      value: V,
      start: V,
      width: Int in 1 ~ 64
  ): (V, V) = {
    val inLow = algebra.lessThan(start, algebra.literal(64L), signed = false)
    val cross = algebra.lessThan(
      algebra.subtract(algebra.literal(64L), start),
      algebra.literal(width.toLong),
      signed = false
    )
    (
      algebra.or(low, algebra.select(inLow, algebra.shiftLeft(value, start), algebra.literal(0L))),
      algebra.or(
        high,
        algebra.select(
          inLow,
          algebra.select(
            cross,
            algebra.shiftRightLogical(value, algebra.subtract(algebra.literal(64L), start)),
            algebra.literal(0L)
          ),
          algebra.shiftLeft(value, algebra.subtract(start, algebra.literal(64L)))
        )
      )
    )
  }

  inline def permute[V, R](inline algebra: Algebra[V], instruction: Instruction.VPermutePack)(
      inline sinks: AMDGPUSinks[V, R]
  ): R = {
    val permute = instruction.permute
    val sources = spanned(instruction.high, permute.highDwords) ++
      spanned(instruction.low, permute.lowDwords) ++
      spanned(instruction.indices, 2)
    sinks.block(instruction.dest, permute.dwords, sources) { (inputs, _) =>
      val high    = if (permute.highDwords == 2) joined(algebra, inputs(0), inputs(1)) else inputs(0)
      val lowBase = permute.highDwords
      val low     =
        if (permute.lowDwords == 2) joined(algebra, inputs(lowBase), inputs(lowBase + 1)) else inputs(lowBase)
      // the 64-bit table entries of the 4-bit form split at bit 32, so its high operand fills the low half's top
      val tableLow                = if (permute.width == 4) joined(algebra, low, high) else low
      val tableHigh               = if (permute.width == 4) algebra.literal(0L) else high
      val indexBase               = lowBase + permute.lowDwords
      val indices                 = joined(algebra, inputs(indexBase), inputs(indexBase + 1))
      val (resultLow, resultHigh) = (0 until 16).foldLeft((algebra.literal(0L), algebra.literal(0L))) {
        (result, element) =>
          val index = algebra.field(indices, offset = element * 4, width = 4, signed = false)
          val start = algebra.multiply(index, algebra.literal(permute.width.toLong))
          val at    = algebra.literal((element * permute.width).toLong)
          val value = tableBits(algebra, tableLow, tableHigh, start, permute.width)
          placed(algebra, result._1, result._2, value, at, permute.width)
      }
      IndexedSeq.tabulate(permute.dwords)(offset =>
        algebra.field(
          if (offset < 2) resultLow else resultHigh,
          offset = (offset % 2) * 32,
          width = 32,
          signed = false
        )
      )
    }
  }
}
