package net.kurobako.gemstone.isa.amdgpu

import VMIR.*
import laneRuns.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.testing.*

class WaveMaskRegisterSuite extends Suite {
  private val target   = Target("gfx1100")
  private val sentinel = 0x12345678L

  private def decoded(code: Vec[Int]): Vec[Instruction] =
    VMCompiler.decodeProgram(octets(code*), TargetMode(target, 32)).fold(error => fail(error.raw), _.operations)

  private def after(code: Vec[Int], inputs: Vec[Vec[Long]] = Vec(Vec(1L, 2L))): Vec[Long] = {
    import InstructionSource.*
    val operations = Vec(Instruction.SMove(7.unsafe[ScalarRegisterIndex], Constant(sentinel))) ++ decoded(code) ++
      Vec(
        Instruction.VMove(20.unsafe[VectorRegisterIndex], Scalar(6)),
        Instruction.VMove(21.unsafe[VectorRegisterIndex], Scalar(7))
      )
    laneWords(
      target,
      inputs,
      operations,
      Vec(20.unsafe[VectorRegisterIndex], 21.unsafe[VectorRegisterIndex]),
      wave32 = true,
      first = 22,
      base = 30
    ).head
  }

  test("a wave32 compare writes one mask register and leaves the next alone") {
    val words = after(Vec(0x06, 0x00, 0x11, 0xd4, 0x16, 0x2f, 0x02, 0x02))
    assertEquals(words(0), 1L)
    assertEquals(words(1), sentinel)
  }

  test("a wave32 add carry writes one mask register and leaves the next alone") {
    val words = after(Vec(0x00, 0x06, 0x20, 0xd5, 0x16, 0x2f, 0x1a, 0x00), Vec(Vec(0xffffffffL, 1L)))
    assertEquals(words(0), 1L)
    assertEquals(words(1), sentinel)
  }
}
