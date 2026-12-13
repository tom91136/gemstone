package net.kurobako.gemstone.isa.amdgpu

import assembly.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.amdgpu.asm.*
import net.kurobako.gemstone.testing.*

class GlobalScratchEncodingSuite extends Suite {
  private val forms = Vec(
    ("gfx906", "global_load_dword v0, v0, s[0:1]", "00 80 50 dc 00 00 00 00"),
    ("gfx906", "global_load_dword v0, v[0:1], off", "00 80 50 dc 00 00 7f 00"),
    ("gfx906", "global_store_dword v0, v0, s[0:1]", "00 80 70 dc 00 00 00 00"),
    ("gfx906", "global_store_dword v[0:1], v0, off", "00 80 70 dc 00 00 7f 00"),
    ("gfx1030", "global_load_ubyte v0, v0, s[0:1]", "00 80 20 dc 00 00 00 00"),
    ("gfx1030", "global_load_ubyte v0, v[0:1], off", "00 80 20 dc 00 00 7d 00"),
    ("gfx1030", "scratch_load_ubyte v0, v0, off", "00 40 20 dc 00 00 7d 00"),
    ("gfx1100", "global_load_b32 v0, v0, s[0:1]", "00 00 52 dc 00 00 00 00"),
    ("gfx1100", "global_load_b32 v0, v[0:1], off", "00 00 52 dc 00 00 7c 00"),
    ("gfx1200", "global_load_b32 v0, v0, s[0:1]", "00 00 05 ee 00 00 00 00 00 00 00 00"),
    ("gfx1200", "global_load_b32 v0, v[0:1], off", "7c 00 05 ee 00 00 00 00 00 00 00 00"),
    ("gfx942", "global_load_lds_dword v0, s[0:1]", "00 80 a8 dc 00 00 00 00"),
    ("gfx942", "global_load_lds_dword v[0:1], off offset:12", "0c 80 a8 dc 00 00 7f 00"),
    ("gfx942", "scratch_load_lds_dword v0, off", "00 60 a8 dc 00 00 7f 00")
  )

  test("every global and scratch address form encodes and decodes like llvm-mc") {
    forms.foreach { case (name, source, expected) =>
      val target      = name.refine[Target].fold(message => fail(message), identity)
      val mode        = TargetMode(target)
      val instruction = parse(source)
      assertEquals(Binary.encode(instruction, mode), Right(hex(expected)), source)
      val decoded = Binary.decode(hex(expected), mode).fold(error => fail(s"$source: $error"), identity)
      assertEquals(decoded.definition, instruction.definition, source)
      assertEquals(Binary.encode(decoded, mode), Right(hex(expected)), source)
    }
  }

  test("the lds modifier is accepted only where llvm-mc accepts it") {
    Vec(
      ("gfx906", true),
      ("gfx1030", false),
      ("gfx1100", false)
    ).foreach { case (name, accepted) =>
      val target = name.refine[Target].fold(message => fail(message), identity)
      val source = "buffer_store_lds_dword s[8:11], 0 offset:4 lds"
      val result =
        parseInstruction(source).left.map(_.toString).flatMap(Binary.encode(_, TargetMode(target)).left.map(_.toString))
      assertEquals(result.isRight, accepted, s"$name: $source")
    }
  }
}
