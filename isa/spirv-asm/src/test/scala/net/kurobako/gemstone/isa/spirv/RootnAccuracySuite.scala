package net.kurobako.gemstone.isa.spirv

import java.math.BigDecimal
import java.math.MathContext
import net.kurobako.gemstone.testing.*
import scala.util.Random

class RootnAccuracySuite extends Suite {
  private val Precision = new MathContext(50)

  private val Degrees: Seq[Int] = {
    val small = 1 to 64
    val large = Seq(1000, 1001, 46341, 1000000, 1000001, Int.MaxValue - 1, Int.MaxValue)
    val twos  = (7 to 30).map(1 << _)
    (small ++ large ++ twos).flatMap(n => Seq(n, -n)) :+ Int.MinValue
  }

  private val Doubles: Seq[Double] = {
    val random = new Random(732)
    Seq(
      java.lang.Double.MIN_VALUE,
      Math.nextDown(java.lang.Double.MIN_NORMAL),
      java.lang.Double.MIN_NORMAL,
      0.5,
      Math.nextDown(1.0),
      1.0,
      Math.nextUp(1.0),
      2.0,
      Math.nextDown(java.lang.Double.MAX_VALUE),
      java.lang.Double.MAX_VALUE
    ) ++ Seq.fill(64)(java.lang.Double.longBitsToDouble(random.nextLong(0x7ff0000000000000L)))
  }

  private val Floats: Seq[Double] = {
    val random = new Random(732)
    (Seq(
      java.lang.Float.MIN_VALUE,
      Math.nextDown(java.lang.Float.MIN_NORMAL),
      java.lang.Float.MIN_NORMAL,
      0.5f,
      Math.nextDown(1.0f),
      1.0f,
      Math.nextUp(1.0f),
      2.0f,
      java.lang.Float.intBitsToFloat(0x7f7ffffe),
      java.lang.Float.MAX_VALUE
    ) ++ Seq.fill(64)(java.lang.Float.intBitsToFloat(random.nextInt(0x7f800000)))).map(_.toDouble)
  }

  private def power(base: BigDecimal, exponent: Long): BigDecimal =
    if (exponent == 1L) base
    else {
      val half   = power(base, exponent >>> 1)
      val square = half.multiply(half, Precision)
      if ((exponent & 1L) == 0L) square else square.multiply(base, Precision)
    }

  private def reference(x: Double, n: Int): BigDecimal = {
    val degree = Math.abs(n.toLong)
    val value  = new BigDecimal(x)
    val count  = BigDecimal.valueOf(degree)
    val root   = Iterator
      .iterate(new BigDecimal(Math.pow(x, 1.0 / degree.toDouble))) { y =>
        val error = BigDecimal.ONE.subtract(value.divide(power(y, degree), Precision))
        y.subtract(y.multiply(error.divide(count, Precision), Precision), Precision)
      }
      .drop(3)
      .next()
    if (n < 0) BigDecimal.ONE.divide(root, Precision) else root
  }

  private def ulps(result: Double, exact: BigDecimal, fraction: Int, minimumExponent: Int): Double = {
    val approximate = exact.doubleValue
    val binade      = Math.getExponent(approximate)
    val exponent    = if (new BigDecimal(Math.scalb(1.0, binade)).compareTo(exact) > 0) binade - 1 else binade
    val ulp         = new BigDecimal(Math.scalb(1.0, Math.max(exponent, minimumExponent) - fraction))
    new BigDecimal(result).subtract(exact).abs.divide(ulp, Precision).doubleValue
  }

  private def check(format: String, values: Seq[Double], tolerance: Double)(error: (Double, Int) => Double): Unit = {
    val worst = Degrees.map(n => n -> values.map(x => error(x, n) -> x).maxBy(_._1))
    worst.foreach { case (n, (ulp, x)) =>
      println(f"rootn $format n=$n%d max=$ulp%.3f ulp at ${java.lang.Double.toHexString(x)}")
    }
    val beyond = worst.collect { case (n, (ulp, x)) if !(ulp <= tolerance) => f"n=$n%d $ulp%.1f ulp at $x%s" }
    assert(beyond.isEmpty, s"$format beyond $tolerance ulp: ${beyond.mkString(", ")}")
  }

  test("rootn of binary64 is within 16 ulp for every degree") {
    check("f64", Doubles, 16.0) { (x, n) =>
      val result = DoubleMath.rootn(x, n)
      val exact  = reference(x, n)
      if (exact.doubleValue.isInfinite) { if (result == exact.doubleValue) 0.0 else Double.PositiveInfinity }
      else ulps(result, exact, 52, -1022)
    }
  }

  test("rootn of binary32 is within 16 ulp for every degree") {
    check("f32", Floats, 16.0) { (x, n) =>
      val result = DoubleMath.rootn(x, n).toFloat
      val exact  = reference(x, n)
      if (exact.floatValue.isInfinite) { if (result == exact.floatValue) 0.0 else Double.PositiveInfinity }
      else ulps(result.toDouble, exact, 23, -126)
    }
  }

  test("rootn keeps the special values of OpenCL C for every degree") {
    def bits(value: Double): Long = java.lang.Double.doubleToLongBits(value)
    val inf                       = Double.PositiveInfinity
    Degrees.foreach { n =>
      val odd                       = (n & 1) != 0
      val (atZero, atInfinity)      = if (n > 0) (0.0, inf) else (inf, 0.0)
      def signed(magnitude: Double) = if (odd) -magnitude else magnitude
      assertEquals(bits(DoubleMath.rootn(0.0, n)), bits(atZero), s"+0, $n")
      assertEquals(bits(DoubleMath.rootn(-0.0, n)), bits(signed(atZero)), s"-0, $n")
      assertEquals(bits(DoubleMath.rootn(inf, n)), bits(atInfinity), s"+inf, $n")
      assertEquals(bits(DoubleMath.rootn(-inf, n)), bits(if (odd) -atInfinity else Double.NaN), s"-inf, $n")
      assertEquals(bits(DoubleMath.rootn(Double.NaN, n)), bits(Double.NaN), s"nan, $n")
      assertEquals(
        bits(DoubleMath.rootn(-8.0, n)),
        bits(if (odd) -DoubleMath.rootn(8.0, n) else Double.NaN),
        s"-8, $n"
      )
    }
    Seq(0.0, -0.0, 8.0, -8.0, inf, -inf, Double.NaN).foreach(x => assert(DoubleMath.rootn(x, 0).isNaN, s"$x, 0"))
  }
}
