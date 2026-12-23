package net.kurobako.gemstone.isa.spirv

import net.kurobako.gemstone.binary.IEEE754
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.semantics.prelude.*
import net.kurobako.gemstone.testing.*
import scala.util.Random

/** Compares the adjacent-value functions the emulator uses with a definition by bits. */
class NextAfterSuite extends Suite {
  private val widths = Seq[Int in (16, 32, 64)](16, 32, 64)

  private def fractionBits(width: Int): Int = width match {
    case 16 => 10
    case 32 => 23
    case _  => 52
  }

  private def exponentBits(width: Int): Int = width - fractionBits(width) - 1

  private def mask(width: Int): Long = if (width == 64) -1L else (1L << width) - 1L

  private def signBit(width: Int): Long = 1L << (width - 1)

  private def infinityBits(width: Int): Long = ((1L << exponentBits(width)) - 1L) << fractionBits(width)

  private def quietNaN(width: Int): Long = infinityBits(width) | (1L << (fractionBits(width) - 1))

  private def isNaN(bits: Long, width: Int): Boolean = (bits & mask(width) & ~signBit(width)) > infinityBits(width)

  private def hex(bits: Long, width: Int): String = {
    val digits = width / 4
    val text   = java.lang.Long.toHexString(bits & mask(width))
    "0x" + ("0" * (digits - text.length)) + text
  }

  /** The exact value of a `width`-bit encoding, decoded here rather than by the code under test. */
  private def decode(bits: Long, width: Int): Double = {
    val fraction      = fractionBits(width)
    val exponent      = exponentBits(width)
    val bias          = (1 << (exponent - 1)) - 1
    val sign          = if ((bits & signBit(width)) != 0L) -1.0 else 1.0
    val rawExponent   = ((bits >>> fraction) & ((1L << exponent) - 1L)).toInt
    val rawFraction   = bits & ((1L << fraction) - 1L)
    val exponentLimit = (1 << exponent) - 1
    if (rawExponent == 0) sign * Math.scalb(rawFraction.toDouble, 1 - bias - fraction)
    else if (rawExponent == exponentLimit)
      if (rawFraction == 0L) sign * Double.PositiveInfinity else Double.NaN
    else sign * Math.scalb(rawFraction.toDouble + (1L << fraction).toDouble, rawExponent - bias - fraction)
  }

  /** C nextafter by bits: NaN if either is NaN, otherwise one step from `from` toward `to`. */
  private def reference(from: Long, to: Long, width: Int): Long = {
    val x = decode(from, width)
    val y = decode(to, width)
    if (x.isNaN || y.isNaN) quietNaN(width)
    else if (x == y) to
    else if (x == 0.0) (if (y < 0.0) signBit(width) else 0L) | 1L
    else from + (if ((y > x) == (x > 0.0)) 1L else -1L)
  }

  private def values(width: Int): Seq[Long] = {
    val sign         = signBit(width)
    val fraction     = fractionBits(width)
    val bias         = (1 << (exponentBits(width) - 1)) - 1
    val one          = bias.toLong << fraction
    val maximum      = infinityBits(width) - 1L
    val minimum      = 1L
    val maxSubnormal = (1L << fraction) - 1L
    val minNormal    = 1L << fraction
    val specific     = Seq(
      0L,
      sign,
      minimum,
      sign | minimum,
      maxSubnormal,
      sign | maxSubnormal,
      minNormal,
      sign | minNormal,
      one,
      sign | one,
      one - 1L,
      sign | (one - 1L),
      one + 1L,
      sign | (one + 1L),
      maximum,
      sign | maximum,
      infinityBits(width),
      sign | infinityBits(width),
      quietNaN(width),
      quietNaN(width) ^ (1L << (fraction - 2)),
      sign | quietNaN(width)
    )
    val random = new Random(739L + width)
    specific ++ Seq.fill(64)(random.nextLong() & mask(width))
  }

  private def sameBits(actual: Long, expected: Long, width: Int): Boolean =
    if (isNaN(expected, width)) isNaN(actual, width) else (actual & mask(width)) == expected

  private def report(name: String, mismatches: Seq[String]): Unit =
    assert(
      mismatches.isEmpty,
      s"$name: ${mismatches.size} mismatch(es), first ${Math.min(40, mismatches.size)}:" +
        mismatches.take(40).map("\n  " + _).mkString
    )

  test("IEEE754.nextAfter, nextUp and nextDown agree with the bit definition at every width") {
    val bad = widths.flatMap { width =>
      val steps = for {
        x <- values(width)
        y <- values(width)
        expected = reference(x, y, width)
        actual   = IEEE754.nextAfter(x, y, width)
        if !sameBits(actual, expected, width)
      } yield s"[$width] nextAfter(${hex(x, width)}, ${hex(y, width)}) = ${hex(actual, width)}, expected ${hex(expected, width)}"
      val edges = values(width).flatMap { x =>
        Seq(
          "nextUp"   -> (IEEE754.nextUp(x, width), reference(x, infinityBits(width), width)),
          "nextDown" -> (IEEE754.nextDown(x, width), reference(x, signBit(width) | infinityBits(width), width))
        ).collect {
          case (name, (actual, expected)) if !sameBits(actual, expected, width) =>
            s"[$width] $name(${hex(x, width)}) = ${hex(actual, width)}, expected ${hex(expected, width)}"
        }
      }
      steps ++ edges
    }
    report("IEEE754 adjacency", bad)
  }

  test("FloatingSemantics.nextAfter agrees with the bit definition at every width") {
    val bad = widths.flatMap { width =>
      for {
        x <- values(width)
        y <- values(width)
        expected = reference(x, y, width)
        actual   = width.raw match {
          case 16 => FloatingSemantics.nextAfter(FloatingPoint[16](x), FloatingPoint[16](y)).bits.raw & 0xffffL
          case 32 =>
            FloatingSemantics.nextAfter(FloatingPoint[32](x), FloatingPoint[32](y)).bits.raw & 0xffffffffL
          case _ => FloatingSemantics.nextAfter(FloatingPoint[64](x), FloatingPoint[64](y)).bits.raw
        }
        if !sameBits(actual, expected, width)
      } yield s"[$width] nextAfter(${hex(x, width)}, ${hex(y, width)}) = ${hex(actual, width)}, expected ${hex(expected, width)}"
    }
    report("FloatingSemantics.nextAfter", bad)
  }

  test("fract stays at or below the largest value under one at every width") {
    val bad = widths.flatMap { width =>
      val below = IEEE754.toDouble(IEEE754.nextDown(IEEE754.one(width), width), width)
      Seq(below, (below + 1.0) / 2.0, Math.nextUp(below), Math.nextDown(1.0)).flatMap { x =>
        val result = Elementary.fract(Float64(x), width).toDouble
        Option.unless(result <= below)(s"[$width] fract($x) = $result, above $below")
      }
    }
    report("fract", bad)
  }
}
