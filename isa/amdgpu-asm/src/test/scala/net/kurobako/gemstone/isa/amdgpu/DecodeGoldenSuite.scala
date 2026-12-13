package net.kurobako.gemstone.isa.amdgpu

import assembly.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.amdgpu.asm.*
import net.kurobako.gemstone.isa.amdgpu.asm.Program.*
import net.kurobako.gemstone.testing.*

/** Forms that compiled vendor code contains and Gemstone's own encoder corpus cannot produce. */
class DecodeGoldenSuite extends Suite {
  test("a scalar fused multiply-add with a literal decodes once") {
    val target      = Target("gfx1150")
    val bytes       = hex("80 00 00 a3 00 00 80 4f")
    val instruction = disassembled(bytes, target, 64)
    assertEquals(
      Printer.render(Program(Vec(Statement.Instruction(instruction)))),
      "s_fmamk_f32 s0, 0, 0x4f800000, s0"
    )
  }
}
