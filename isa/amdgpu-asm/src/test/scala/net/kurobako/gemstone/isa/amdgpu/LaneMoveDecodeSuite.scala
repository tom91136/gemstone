package net.kurobako.gemstone.isa.amdgpu

import assembly.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.amdgpu.asm.*
import net.kurobako.gemstone.isa.amdgpu.asm.Program.*
import net.kurobako.gemstone.testing.*

class LaneMoveDecodeSuite extends Suite {
  test("GFX6 and GFX7 decode and re-encode the VOP2 lane moves") {
    // llvm-mc -triple=amdgcn -mcpu=<target> -show-encoding gives the same encodings on every GFX6 and GFX7 target;
    // v_writelane_b32 v2, s4, s3 reads two SGPRs and so breaks the constant bus.
    val cases = Vec(
      ("02 07 09 02", "v_readlane_b32 s4, v2, 3"),
      ("02 07 08 02", "v_readlane_b32 s4, v2, s3"),
      ("02 f9 08 02", "v_readlane_b32 s4, v2, m0"),
      ("04 06 05 04", "v_writelane_b32 v2, s4, 3"),
      ("85 06 04 04", "v_writelane_b32 v2, 5, s3"),
      ("04 f8 04 04", "v_writelane_b32 v2, s4, m0"),
      ("7c 06 05 04", "v_writelane_b32 v2, m0, 3")
    )
    val targets = Target.all.filter(target => target.isa == ISA.GFX6 || target.isa == ISA.GFX7)
    assert(targets.nonEmpty)
    for {
      target            <- targets
      (bytes, expected) <- cases
    } {
      val instruction = disassembled(hex(bytes), target, 64)
      assertEquals(Printer.render(Program(Vec(Statement.Instruction(instruction)))), expected, target.name)
      assertEquals(encoded(instruction, target, 64), hex(bytes), target.name)
    }
  }
}
