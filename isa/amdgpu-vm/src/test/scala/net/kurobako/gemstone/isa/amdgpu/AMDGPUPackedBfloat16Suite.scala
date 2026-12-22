package net.kurobako.gemstone.isa.amdgpu

import VMIR.*
import laneRuns.*
import net.kurobako.gemstone.binary.IEEE754
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.testing.*

/** CDNA5's packed bfloat16 VOP3P forms (AMD CDNA5 ISA Reference Guide 15: V_PK_ADD_BF16, V_PK_MUL_BF16,
  * V_PK_MAX_NUM_BF16, V_PK_MIN_NUM_BF16 and V_PK_FMA_BF16), each operating on both halves of the sources. Bytes from
  * LLVM 23.1.6 `llvm-mc -triple=amdgcn -mcpu=gfx1250 -show-encoding`; expected values from the guide's expressions with
  * bfloat16 arithmetic rounded to nearest even.
  */
class AMDGPUPackedBfloat16Suite extends Suite {
  private val gfx1250 = Target("gfx1250")

  private def widened(half: Long): Double =
    java.lang.Float.intBitsToFloat(((half & 0xffffL) << 16).toInt).toDouble

  private def bfloat16(value: Double): Long = IEEE754.doubleToBfloat16(value).toLong & 0xffffL

  private def packed(low: Long, high: Long): Long = (low & 0xffffL) | ((high & 0xffffL) << 16)

  private def run(code: Vec[Int], inputs: Vec[Long], result: Int = 5): Long =
    laneResults(gfx1250, Vec(inputs), program(gfx1250, octets(code*)), result.unsafe[VectorRegisterIndex]).head

  private val add      = Vec(0x05, 0x40, 0x23, 0xcc, 0x02, 0x07, 0x02, 0x1a)
  private val multiply = Vec(0x05, 0x40, 0x2a, 0xcc, 0x02, 0x07, 0x02, 0x1a)
  private val maximum  = Vec(0x05, 0x40, 0x2c, 0xcc, 0x02, 0x07, 0x02, 0x1a)
  private val minimum  = Vec(0x05, 0x40, 0x2b, 0xcc, 0x02, 0x07, 0x02, 0x1a)
  private val fma      = Vec(0x05, 0x40, 0x11, 0xcc, 0x02, 0x07, 0x12, 0x1c)

  test("V_PK_ADD_BF16 adds both halves") {
    val (a, b) = (packed(0x3fc0L, 0xc000L), packed(0x4000L, 0x3f80L))
    assertEquals(
      run(add, Vec(a, b)),
      packed(bfloat16(widened(0x3fc0L) + widened(0x4000L)), bfloat16(widened(0xc000L) + widened(0x3f80L)))
    )
    assertEquals(run(add, Vec(packed(0x3fc0L, 0x0000L), packed(0x4000L, 0x0000L))), packed(0x4060L, 0x0000L))
  }

  test("V_PK_MUL_BF16 multiplies both halves") {
    val (a, b) = (packed(0x3fc0L, 0xc000L), packed(0x4000L, 0xc000L))
    assertEquals(
      run(multiply, Vec(a, b)),
      packed(bfloat16(widened(0x3fc0L) * widened(0x4000L)), bfloat16(widened(0xc000L) * widened(0xc000L)))
    )
    assertEquals(run(multiply, Vec(packed(0x3fc0L, 0x4000L), packed(0x4000L, 0x4000L))), packed(0x4040L, 0x4080L))
  }

  test("V_PK_MAX_NUM_BF16 and V_PK_MIN_NUM_BF16 select per half, a NaN yielding the other operand") {
    val (a, b) = (packed(0x3fc0L, 0x7fc0L), packed(0x4000L, 0xc000L))
    assertEquals(run(maximum, Vec(a, b)), packed(0x4000L, 0xc000L))
    assertEquals(run(minimum, Vec(a, b)), packed(0x3fc0L, 0xc000L))
  }

  test("V_PK_FMA_BF16 multiplies both halves and adds the third") {
    val (a, b, c) = (packed(0x3fc0L, 0xc000L), packed(0x4000L, 0x4000L), packed(0x3f80L, 0x4000L))
    assertEquals(
      run(fma, Vec(a, b, c)),
      packed(
        bfloat16(widened(0x3fc0L) * widened(0x4000L) + widened(0x3f80L)),
        bfloat16(widened(0xc000L) * widened(0x4000L) + widened(0x4000L))
      )
    )
  }
}
