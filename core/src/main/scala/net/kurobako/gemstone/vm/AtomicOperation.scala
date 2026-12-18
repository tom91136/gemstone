package net.kurobako.gemstone.vm

import net.kurobako.gemstone.binary.Widths.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.semantics.*
import net.kurobako.gemstone.semantics.prelude.*

object AtomicOperation {

  extension [V](inline algebra: Algebra[V]) {

    /** `function` of the low `bits` of the old value and the operand. */
    private inline def combine[A, R](bits: Int in 1 ~ 64, old: V, operand: V)(inline function: (A, A) => R): V =
      algebra.primitive(algebra.truncate(old, bits), algebra.truncate(operand, bits))(function)

    inline def incrementWrap(bits: Int in 1 ~ 64, old: V, operand: V): V =
      algebra.let("a", algebra.truncate(old, bits))(a =>
        algebra.select(
          algebra.lessOrEqual(algebra.truncate(operand, bits), a, signed = false),
          algebra.literal(0L),
          algebra.add(a, algebra.literal(1L))
        )
      )

    inline def decrementWrap(bits: Int in 1 ~ 64, old: V, operand: V): V =
      algebra.let("a", algebra.truncate(old, bits))(a =>
        algebra.let("b", algebra.truncate(operand, bits))(b =>
          algebra.select(
            algebra.or(algebra.equal(a, algebra.literal(0L)), algebra.lessThan(b, a, signed = false)),
            b,
            algebra.subtract(a, algebra.literal(1L))
          )
        )
      )

    inline def barrierArrive(old: V): V =
      algebra.let("low", algebra.truncate(old, 32))(low =>
        algebra.let(
          "high",
          algebra.truncate(algebra.add(algebra.shiftRightLogical(old, algebra.literal(32L)), algebra.literal(1L)), 32)
        )(high =>
          algebra.or(
            algebra.shiftLeft(
              algebra.truncate(
                algebra.select(
                  algebra.equal(algebra.and(high, algebra.literal(0x7fffffffL)), algebra.literal(0L)),
                  algebra.add(algebra.add(high, low), algebra.literal(0x40000000L)),
                  high
                ),
                32
              ),
              algebra.literal(32L)
            ),
            low
          )
        )
      )

    /** The value a compare-exchange stores over `old`: `value` where the low `bits` of `old` and `comparator` are
      * equal, and `old` otherwise.
      */
    inline def exchanged(bits: Int in 1 ~ 64, old: V, comparator: V, value: V): V =
      algebra.select(algebra.equal(algebra.truncate(old, bits), algebra.truncate(comparator, bits)), value, old)
  }

  private def floating(operation: AtomicOperation, width: ScalarBitWidth): Int in (16, 32, 64) = width.raw match {
    case 16    => 16
    case 32    => 32
    case 64    => 64
    case other => throw IllegalArgumentException(s"$operation has no $other-bit floating-point format")
  }
}

/** Read-modify-write operations shared by the ISA atomics. */
enum AtomicOperation derives CanEqual {
  case Add, Subtract, Exchange
  case MinimumSigned, MaximumSigned, MinimumUnsigned, MaximumUnsigned
  case And, Or, Xor

  /** Wrapping increment and decrement by one; the operand is ignored. */
  case Increment, Decrement

  /** `old >= operand ? 0 : old + 1`, comparing unsigned. */
  case IncrementWrap

  /** `old == 0 || old > operand ? operand : old - 1`, comparing unsigned. */
  case DecrementWrap

  /** Binary16, binary32 or binary64 addition; minimum and maximum ignore a NaN operand and order signed zeros. */
  case FloatAdd, FloatMinimum, FloatMaximum

  /** Bfloat16 addition, rounding to nearest even without flushing subnormals. */
  case BFloat16Add

  /** Addition of each 16-bit half of a 32-bit word as binary16 or as bfloat16. */
  case PackedHalfAdd, PackedBFloat16Add

  /** Bfloat16 minimum and maximum, and those of each 16-bit half as binary16 or bfloat16, as [[FloatMinimum]] orders.
    */
  case BFloat16Minimum, BFloat16Maximum
  case PackedHalfMinimum, PackedHalfMaximum, PackedBFloat16Minimum, PackedBFloat16Maximum

  /** One arrival on an NVIDIA sm_80 to sm_89 mbarrier: the high word counts arrivals up to its phase bit 31 and, once
    * its low 31 bits wrap to zero, re-arms by adding the low word, `2^30` less the expected arrivals, plus `2^30`.
    */
  case BarrierArrive

  /** This operation's kernel, shaped by `sink`. */
  inline def staged[V, R](inline algebra: Algebra[V], width: ScalarBitWidth)(
      inline sink: Sink.Binary[V, R]
  ): R = sink((old, operand) => kernel(algebra, width)(old, operand))

  /** The value this operation stores over the old value for an operand, as the low `width` bits, from a kernel over the
    * old value and the operand. The operation is matched once, so each case expands into its own kernel.
    */
  private inline def kernel[V](inline algebra: Algebra[V], width: ScalarBitWidth)(
      inline old: V,
      inline operand: V
  ): V = {
    import AtomicOperation.*
    val bits = width.widen[Int in 1 ~ 64]
    this match {
      case Add           => algebra.truncate(algebra.add(old, operand), bits)
      case Subtract      => algebra.truncate(algebra.subtract(old, operand), bits)
      case Exchange      => algebra.truncate(operand, bits)
      case MinimumSigned => algebra.truncate(
          algebra.minimum(algebra.signExtend(old, bits), algebra.signExtend(operand, bits), signed = true),
          bits
        )
      case MaximumSigned => algebra.truncate(
          algebra.maximum(algebra.signExtend(old, bits), algebra.signExtend(operand, bits), signed = true),
          bits
        )
      case MinimumUnsigned =>
        algebra.minimum(algebra.truncate(old, bits), algebra.truncate(operand, bits), signed = false)
      case MaximumUnsigned =>
        algebra.maximum(algebra.truncate(old, bits), algebra.truncate(operand, bits), signed = false)
      case And           => algebra.truncate(algebra.and(old, operand), bits)
      case Or            => algebra.truncate(algebra.or(old, operand), bits)
      case Xor           => algebra.truncate(algebra.xor(old, operand), bits)
      case Increment     => algebra.truncate(algebra.add(old, algebra.literal(1L)), bits)
      case Decrement     => algebra.truncate(algebra.subtract(old, algebra.literal(1L)), bits)
      case IncrementWrap => algebra.incrementWrap(bits, old, operand)
      case DecrementWrap => algebra.decrementWrap(bits, old, operand)
      case FloatAdd      =>
        floating(this, width).raw match {
          case 16 => algebra.combine(bits, old, operand)(Float16.add(_, _))
          case 32 => algebra.combine(bits, old, operand)(Float32.add(_, _))
          case _  => algebra.combine(bits, old, operand)(Float64.add(_, _))
        }
      case FloatMinimum =>
        floating(this, width).raw match {
          case 16 => algebra.combine(bits, old, operand)(Float16.minNum(_, _))
          case 32 => algebra.combine(bits, old, operand)(Float32.minNum(_, _))
          case _  => algebra.combine(bits, old, operand)(Float64.minNum(_, _))
        }
      case FloatMaximum =>
        floating(this, width).raw match {
          case 16 => algebra.combine(bits, old, operand)(Float16.maxNum(_, _))
          case 32 => algebra.combine(bits, old, operand)(Float32.maxNum(_, _))
          case _  => algebra.combine(bits, old, operand)(Float64.maxNum(_, _))
        }
      case BFloat16Add           => algebra.combine(16, old, operand)(AtomicFloats.addBFloat16(_, _))
      case PackedHalfAdd         => algebra.combine(32, old, operand)(AtomicFloats.addPackedHalf(_, _))
      case PackedBFloat16Add     => algebra.combine(32, old, operand)(AtomicFloats.addPackedBFloat16(_, _))
      case BFloat16Minimum       => algebra.combine(16, old, operand)(AtomicFloats.minBFloat16(_, _))
      case BFloat16Maximum       => algebra.combine(16, old, operand)(AtomicFloats.maxBFloat16(_, _))
      case PackedHalfMinimum     => algebra.combine(32, old, operand)(AtomicFloats.minPackedHalf(_, _))
      case PackedHalfMaximum     => algebra.combine(32, old, operand)(AtomicFloats.maxPackedHalf(_, _))
      case PackedBFloat16Minimum => algebra.combine(32, old, operand)(AtomicFloats.minPackedBFloat16(_, _))
      case PackedBFloat16Maximum => algebra.combine(32, old, operand)(AtomicFloats.maxPackedBFloat16(_, _))
      case BarrierArrive         => algebra.barrierArrive(old)
    }
  }

  /** The value stored back for `old` and `operand`, as the low `width` bits. */
  def apply(old: Long, operand: Long, width: ScalarBitWidth): Long = kernel(Execute, width)(old, operand)
}
