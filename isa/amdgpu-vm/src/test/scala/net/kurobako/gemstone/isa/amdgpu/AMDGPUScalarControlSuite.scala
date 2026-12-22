package net.kurobako.gemstone.isa.amdgpu

import VMIR.*
import laneRuns.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.testing.*

/** CDNA5 scalar control instructions (AMD CDNA5 ISA Reference Guide 15: S_GET_SHADER_CYCLES_U64, S_RFE_I64,
  * S_SET_VGPR_MSB, S_WAIT_TENSORCNT and S_MONITOR_SLEEP). Bytes from LLVM 23.1.6
  * `llvm-mc -triple=amdgcn -mcpu=gfx1250 -show-encoding`.
  */
class AMDGPUScalarControlSuite extends Suite {
  private val gfx1250 = Target("gfx1250")

  test("S_GET_SHADER_CYCLES_U64 reads both halves of the shader clock, monotonically") {
    val read = Vec(
      0x00, 0x06, 0x80, 0xbe,
      0x00, 0x06, 0x82, 0xbe,
      0x00, 0x02, 0x0a, 0x7e,
      0x01, 0x02, 0x0c, 0x7e,
      0x02, 0x02, 0x0e, 0x7e,
      0x03, 0x02, 0x10, 0x7e
    )
    val words = laneWords(
      gfx1250,
      Vec(Vec.empty[Long]),
      program(gfx1250, octets(read*)),
      Vec(5, 6, 7, 8).map(_.unsafe[VectorRegisterIndex])
    ).head
    val first  = (words(1) << 32) | words(0)
    val second = (words(3) << 32) | words(2)
    assert(second >= first, s"$second < $first")
  }

  test("S_ADD_PC_I64 jumps from the end of the instruction") {
    val jump = Vec(
      0x84, 0x00, 0x82, 0xbe,
      0x80, 0x00, 0x83, 0xbe,
      0x02, 0x4b, 0x80, 0xbe,
      0x87, 0x02, 0x0c, 0x7e,
      0x83, 0x02, 0x0a, 0x7e
    )
    val words = laneWords(
      gfx1250,
      Vec(Vec.empty[Long]),
      program(gfx1250, octets(jump*)),
      Vec(5, 6).map(_.unsafe[VectorRegisterIndex])
    ).head
    assertEquals(words, Vec(3L, 0L))
  }

  test("S_ADD_PC_I64 decodes its literal forms with the instruction's size") {
    assertEquals(
      program(gfx1250, octets(0xff, 0x4b, 0x80, 0xbe, 0x78, 0x56, 0x34, 0x12)),
      Vec(Instruction.AddPc(InstructionSource.Literal(0x12345678L), 8))
    )
    assertEquals(
      program(gfx1250, octets(0xfe, 0x4b, 0x80, 0xbe, 0x60, 0x79, 0xfe, 0xff, 0xff, 0xff, 0xff, 0xff)),
      Vec(Instruction.AddPc(InstructionSource.Constant(-100000L), 12))
    )
  }

  test("S_RFE_I64 jumps to the address of its scalar pair") {
    assertEquals(
      program(gfx1250, octets(0x02, 0x4a, 0x80, 0xbe)),
      Vec(Instruction.SSetPc(InstructionSource.Scalar(2.unsafe[ScalarRegisterIndex])))
    )
  }

  test("S_SET_VGPR_MSB, S_WAIT_TENSORCNT and S_MONITOR_SLEEP have no effect the VM observes") {
    val forms = Vec(
      Vec(0x00, 0x00, 0x86, 0xbf),
      Vec(0x01, 0x00, 0xcb, 0xbf),
      Vec(0x01, 0x00, 0x84, 0xbf)
    )
    forms.foreach { code =>
      assertEquals(program(gfx1250, octets(code*)), Vec(Instruction.Wait))
      assertEquals(laneResults(gfx1250, Vec(Vec(7L)), program(gfx1250, octets(code*)), 5), Vec(0L))
    }
  }
}
