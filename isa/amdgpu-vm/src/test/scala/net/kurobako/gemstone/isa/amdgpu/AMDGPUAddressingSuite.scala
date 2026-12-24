package net.kurobako.gemstone.isa.amdgpu

import VMIR.*
import laneRuns.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.testing.*

/** The CDNA5 ISA guide's address forms: a 32-bit VGPR offset beside an SGPR base is signed, and `SCALE_OFFSET`
  * multiplies it, or a scalar load's SGPR offset, by the access size. Bytes from LLVM 23
  * `llvm-mc -triple=amdgcn -mcpu=gfx1250 -show-encoding`.
  */
class AMDGPUAddressingSuite extends Suite {
  private val gfx1250 = Target("gfx1250")

  private def words(inputs: Vec[Vec[Long]], code: Vec[Int], results: Int*): Vec[Vec[Long]] =
    laneWords(
      gfx1250,
      inputs,
      program(gfx1250, octets(code*)),
      Vec.from(results.map(_.unsafe[VectorRegisterIndex]))
    )

  test("SCALE_OFFSET multiplies a global load's VGPR offset by the bytes it loads") {
    val inputs = Vec.tabulate(8)(lane => Vec(16L * lane + 2, 0L, 1000L + lane))
    assertEquals(
      words(inputs, Vec(0x06, 0x00, 0x05, 0xee, 0x05, 0x00, 0x01, 0x00, 0x02, 0x00, 0x00, 0x00), 5),
      Vec.tabulate(8)(lane => Vec(1000L + lane))
    )
    val pairs = Vec.tabulate(8)(lane => Vec(8L * lane + 1, 0L, 2000L + lane, 3000L + lane))
    assertEquals(
      words(pairs, Vec(0x06, 0x40, 0x05, 0xee, 0x08, 0x00, 0x01, 0x00, 0x02, 0x00, 0x00, 0x00), 8, 9),
      Vec.tabulate(8)(lane => Vec(2000L + lane, 3000L + lane))
    )
  }

  test("SCALE_OFFSET multiplies a global store's VGPR offset by the bytes it stores") {
    val inputs     = Vec.tabulate(8)(lane => Vec(16L * lane + 2, 4000L + lane))
    val operations = program(
      gfx1250,
      octets(0x06, 0x80, 0x06, 0xee, 0x00, 0x00, 0x81, 0x01, 0x02, 0x00, 0x00, 0x00)
    ) :+ Instruction.Load(5, MemoryAddress.Global(1, Some(6), 8), 4, false, LoadPlacement.Full)
    assertEquals(
      laneResults(gfx1250, inputs, operations, 5),
      Vec.tabulate(8)(lane => 4000L + lane)
    )
  }

  test("a negative VGPR offset beside an SGPR base reaches below the base") {
    val inputs = Vec.tabulate(8)(lane => Vec(0xfffffffcL, 500L + lane))
    assertEquals(
      words(inputs, Vec(0x06, 0x00, 0x05, 0xee, 0x05, 0x00, 0x00, 0x00, 0x02, 0x08, 0x00, 0x00), 5),
      Vec.fill(8)(Vec(500L))
    )
  }

  test("a VGPR offset beside an SGPR base takes its sign from bit 31") {
    val inputs = Vec.tabulate(8)(lane => Vec(0x40000000L, 600L + lane))
    val code   = Vec(
      0x06, 0xff, 0x08, 0xaa, 0x00, 0x00, 0x00, 0x40, 0x00, 0x00, 0x88, 0xbf, 0x08, 0x00, 0x05, 0xee, 0x05, 0x00, 0x00,
      0x00, 0x02, 0x04, 0x00, 0x00
    )
    assertEquals(words(inputs, code, 5), Vec.fill(8)(Vec(600L)))
  }

  test("SCALE_OFFSET multiplies a scalar load's SGPR offset by the bytes it loads") {
    val code = Vec(
      0x82, 0x00, 0x81, 0xbe, 0x03, 0x00, 0x00, 0xf4, 0x00, 0x00, 0x00, 0x03, 0x00, 0x00, 0xc7, 0xbf, 0x00, 0x02, 0x0a,
      0x7e
    )
    assertEquals(words(Vec(Vec(11L, 22L, 33L)), code, 5), Vec(Vec(33L)))
  }
}
