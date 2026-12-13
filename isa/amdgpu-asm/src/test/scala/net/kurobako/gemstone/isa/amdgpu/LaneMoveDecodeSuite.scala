package net.kurobako.gemstone.isa.amdgpu

import assembly.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.amdgpu.asm.*
import net.kurobako.gemstone.isa.amdgpu.asm.Program.*
import net.kurobako.gemstone.testing.*

class LaneMoveDecodeSuite extends Suite {
  test("GFX6 and GFX7 decode the VOP2 lane moves") {
    val cases = Vec(
      (Target("tahiti"), "02 07 09 02", "v_readlane_b32 s4, v2, 3"),
      (Target("tahiti"), "04 06 05 04", "v_writelane_b32 v2, s4, 3"),
      (Target("gfx700"), "02 07 09 02", "v_readlane_b32 s4, v2, 3"),
      (Target("gfx700"), "04 06 05 04", "v_writelane_b32 v2, s4, 3")
    )
    cases.foreach { case (target, bytes, expected) =>
      val instruction = disassembled(hex(bytes), target, 64)
      assertEquals(Printer.render(Program(Vec(Statement.Instruction(instruction)))), expected, target.name)
    }
  }
}
