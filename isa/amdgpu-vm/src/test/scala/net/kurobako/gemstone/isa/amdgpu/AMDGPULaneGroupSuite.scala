package net.kurobako.gemstone.isa.amdgpu

import VMIR.*
import laneRuns.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.testing.*

/** CDNA5's lane-group permutes (AMD CDNA5 ISA Reference Guide 7.9 and 15: V_PERMLANE_BCAST_B32, _UP_B32, _DOWN_B32,
  * _XOR_B32 and _IDX_GEN_B32): each works within a group of lanes whose width an operand gives, reading every lane
  * regardless of EXEC and writing only the active ones. Bytes from LLVM 23.1.6 `llvm-mc -triple=amdgcn -mcpu=gfx1250
  * -show-encoding`; expected values from the guide's pseudocode.
  */
class AMDGPULaneGroupSuite extends Suite {
  private val gfx1250 = Target("gfx1250")

  private def inputs: Vec[Vec[Long]] = Vec.tabulate(32)(lane => Vec(100L + lane))

  private def run(code: Vec[Int], exec: Long = -1L, setup: Vec[Instruction] = Vec.empty): Vec[Long] =
    laneResults(gfx1250, inputs, setup ++ program(gfx1250, octets(code*)), 5, exec = exec)

  private def grouped(lane: Int, width: Int): Int = lane & ~(width - 1)

  test("V_PERMLANE_BCAST_B32 reads the selected lane of each group") {
    val code = Vec(0x05, 0x00, 0x70, 0xd6, 0x02, 0x07, 0x21, 0x02)
    assertEquals(run(code), Vec.tabulate(32)(lane => 100L + grouped(lane, 8) + 3))
  }

  test("V_PERMLANE_UP_B32 shifts sources into higher lanes of each group, keeping the first lanes") {
    val code = Vec(0x05, 0x00, 0x71, 0xd6, 0x02, 0x07, 0x21, 0x02)
    assertEquals(
      run(code),
      Vec.tabulate(32) { lane =>
        val offset = lane - grouped(lane, 8)
        100L + (if (offset < 3) lane else lane - 3)
      }
    )
  }

  test("V_PERMLANE_DOWN_B32 shifts sources into lower lanes of each group, keeping the last lanes") {
    val code = Vec(0x05, 0x00, 0x72, 0xd6, 0x02, 0x07, 0x21, 0x02)
    assertEquals(
      run(code),
      Vec.tabulate(32) { lane =>
        val offset = lane - grouped(lane, 8)
        100L + (if (offset + 3 < 8) lane + 3 else lane)
      }
    )
  }

  test("V_PERMLANE_XOR_B32 swaps lanes by a mask, staying within the group") {
    val within = Vec(0x05, 0x00, 0x73, 0xd6, 0x02, 0x09, 0x21, 0x02)
    assertEquals(run(within), Vec.tabulate(32)(lane => 100L + (lane ^ 4)))
    val crossing = Vec(0x05, 0x00, 0x73, 0xd6, 0x02, 0x13, 0x21, 0x02)
    assertEquals(
      run(crossing),
      Vec.tabulate(32) { lane =>
        val swapped = lane ^ 9
        100L + (if (swapped >= grouped(lane, 8) + 8) lane else swapped)
      }
    )
  }

  test("V_PERMLANE_XOR_B32 keeps every lane when the mask reaches the wave") {
    val wide = Vec(0x05, 0x00, 0x73, 0xd6, 0x02, 0x41, 0x21, 0x02)
    assertEquals(run(wide), Vec.tabulate(32)(lane => 100L + lane))
  }

  test("V_PERMLANE_UP_B32 reads lanes EXEC masks off but writes only the active ones") {
    val code   = Vec(0x05, 0x00, 0x71, 0xd6, 0x02, 0x07, 0x21, 0x02)
    val result = run(code, exec = 0x20L)
    assertEquals(result(5), 102L)
    assertEquals(result.zipWithIndex.collect { case (value, lane) if lane != 5 => value }, Vec.fill(31)(0L))
  }

  test("V_PERMLANE_UP_B32 takes its shift and group width from scalar registers") {
    import InstructionSource.{Constant as Inline, Scalar}
    val code  = Vec(0x05, 0x00, 0x71, 0xd6, 0x02, 0x01, 0x04, 0x00)
    val setup = Vec(
      Instruction.SMove(0.unsafe[ScalarRegisterIndex], Inline(3L)),
      Instruction.SMove(1.unsafe[ScalarRegisterIndex], Inline(8L))
    )
    assertEquals(
      run(code, setup = setup),
      Vec.tabulate(32) { lane =>
        val offset = lane - grouped(lane, 8)
        100L + (if (offset < 3) lane else lane - 3)
      }
    )
  }

  test("V_PERMLANE_IDX_GEN_B32 packs the selected lane into the group's base and scales by four") {
    val immediate = Vec(0x05, 0x00, 0x14, 0xd7, 0x02, 0x11, 0x01, 0x02)
    assertEquals(
      run(immediate),
      Vec.tabulate(32)(lane => ((((100 + lane) & 7) | (lane & ~7)) << 2).toLong)
    )
    import InstructionSource.{Constant as Inline, Scalar}
    val scalar = Vec(0x05, 0x00, 0x14, 0xd7, 0x02, 0x03, 0x00, 0x02)
    assertEquals(
      run(scalar, setup = Vec(Instruction.SMove(1.unsafe[ScalarRegisterIndex], Inline(16L)))),
      Vec.tabulate(32)(lane => ((((100 + lane) & 15) | (lane & ~15)) << 2).toLong)
    )
  }
}
