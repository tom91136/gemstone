package net.kurobako.gemstone.isa.amdgpu

import VMIR.*
import laneRuns.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.testing.*

/** CDNA5's packed table permutes (AMD CDNA5 ISA Reference Guide 15: V_PERM_PK16_B4_U4, _B6_U4 and _B8_U4): the 16
  * entries of a table spread over two sources, most significant bits first, selected by the 16 nibbles of a third.
  * Bytes from LLVM 23.1.6 `llvm-mc -triple=amdgcn -mcpu=gfx1250 -show-encoding`; expected values from the guide's
  * pseudocode.
  */
class AMDGPUPackedPermuteSuite extends Suite {
  private val gfx1250 = Target("gfx1250")
  private val lanes   = 32

  private def dwords(value: BigInt, count: Int): Vec[Long] =
    Vec.tabulate(count)(index => ((value >> (32 * index)) & 0xffffffffL).toLong)

  private def table(width: Int, lane: Int): BigInt = {
    val mask = (BigInt(1) << width) - 1
    (0 until 16).foldLeft(BigInt(0))((entries, element) =>
      entries | (BigInt((element * 3 + lane) & mask.toInt) << (width * element))
    )
  }

  private def indices(lane: Int): BigInt = (0 until 16).foldLeft(BigInt(0))((value, element) =>
    value | (BigInt((element + lane) & 15) << (4 * element))
  )

  private def expected(table: BigInt, indices: BigInt, width: Int): Vec[Long] = {
    val mask   = (BigInt(1) << width) - 1
    val result = (0 until 16).foldLeft(BigInt(0)) { (value, element) =>
      val index = ((indices >> (4 * element)) & 15).toInt
      value | (((table >> (width * index)) & mask) << (width * element))
    }
    dwords(result, width / 2)
  }

  private def run(code: Vec[Int], inputs: Vec[Vec[Long]], results: Vec[Int]): Vec[Vec[Long]] = laneWords(
    gfx1250,
    inputs,
    program(gfx1250, octets(code*)),
    Vec.from(results.map(_.unsafe[VectorRegisterIndex]))
  )

  test("V_PERM_PK16_B4_U4 looks each nibble index up in the 64-bit table") {
    val code   = Vec(0x08, 0x00, 0x3f, 0xd6, 0x02, 0x07, 0x12, 0x04)
    val inputs = Vec.tabulate(lanes) { lane =>
      val entries = table(4, lane)
      dwords(entries >> 32, 1) ++ dwords(entries, 1) ++ dwords(indices(lane), 2)
    }
    assertEquals(run(code, inputs, Vec(8, 9)), Vec.tabulate(lanes)(lane => expected(table(4, lane), indices(lane), 4)))
  }

  test("V_PERM_PK16_B6_U4 looks each nibble index up in the 96-bit table") {
    val code   = Vec(0x08, 0x00, 0x42, 0xd6, 0x02, 0x09, 0x1a, 0x04)
    val inputs = Vec.tabulate(lanes) { lane =>
      val entries = table(6, lane)
      dwords(entries >> 64, 1) ++ Vec(0L) ++ dwords(entries, 2) ++ dwords(indices(lane), 2)
    }
    assertEquals(
      run(code, inputs, Vec(8, 9, 10)),
      Vec.tabulate(lanes)(lane => expected(table(6, lane), indices(lane), 6))
    )
  }

  test("V_PERM_PK16_B8_U4 looks each nibble index up in the 128-bit table") {
    val code   = Vec(0x08, 0x00, 0x43, 0xd6, 0x02, 0x09, 0x1a, 0x04)
    val inputs = Vec.tabulate(lanes) { lane =>
      val entries = table(8, lane)
      dwords(entries >> 64, 2) ++ dwords(entries, 2) ++ dwords(indices(lane), 2)
    }
    assertEquals(
      run(code, inputs, Vec(8, 9, 10, 11)),
      Vec.tabulate(lanes)(lane => expected(table(8, lane), indices(lane), 8))
    )
  }
}
