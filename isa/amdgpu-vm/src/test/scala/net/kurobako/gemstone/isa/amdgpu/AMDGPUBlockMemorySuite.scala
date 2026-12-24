package net.kurobako.gemstone.isa.amdgpu

import VMIR.*
import laneRuns.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.testing.*

/** The block loads and stores: bit `n` of M0 moves VGPR `n` of the block to or from the dword `4n` bytes on, as the
  * CDNA5 ISA guide's 10.6 and LLVM's `SIFrameLowering` describe. Bytes from LLVM 23
  * `llvm-mc -triple=amdgcn -mcpu=gfx1250 -show-encoding`, the same for gfx1201.
  */
class AMDGPUBlockMemorySuite extends Suite {
  private val targets = Vec(Target("gfx1201"), Target("gfx1250"))

  private val ends       = Vec(0xff, 0x00, 0xfd, 0xbe, 0x05, 0x80, 0x00, 0x80)
  private val low        = Vec(0xff, 0x00, 0xfd, 0xbe, 0x05, 0x40, 0x00, 0x00)
  private val none       = Vec(0x80, 0x00, 0xfd, 0xbe)
  private val zeroBase   = Vec(0x80, 0x00, 0x80, 0xbe)
  private val load       = Vec(0x06, 0xc0, 0x14, 0xee, 0x08, 0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00)
  private val store      = Vec(0x06, 0x00, 0x15, 0xee, 0x00, 0x00, 0x00, 0x04, 0x01, 0x04, 0x00, 0x00)
  private val spill      = Vec(0x00, 0x00, 0x15, 0xed, 0x00, 0x00, 0x00, 0x04, 0x00, 0x10, 0x00, 0x00)
  private val fill       = Vec(0x00, 0xc0, 0x14, 0xed, 0x08, 0x00, 0x00, 0x00, 0x00, 0x10, 0x00, 0x00)
  private val allButLast = 0x7fffffffL

  private def word(lane: Int, index: Int): Long = 1000L * lane + index

  private val inputs = Vec.tabulate(32)(lane => Vec.tabulate(16)(word(lane, _)))

  private def set(register: VectorRegisterIndex, value: Long): Instruction =
    Instruction.VMove(register, InstructionSource.Constant(value))

  private def run(target: Target, operations: Vec[Instruction], results: Vec[VectorRegisterIndex]): Vec[Vec[Long]] =
    laneWords(target, inputs, operations, results, exec = allButLast, privateSegmentSize = 160)

  for (target <- targets) {
    test(s"$target GLOBAL_LOAD_BLOCK loads the VGPRs whose M0 bits are set, each from its own dword") {
      val operations = Vec(set(38, 7), set(39, 9)) ++ program(target, octets((ends ++ load)*))
      val loaded     = run(target, operations, Vec(8, 9, 10, 23, 38, 39))
      assertEquals(
        loaded.init,
        Vec.tabulate(31)(lane =>
          Vec(word(lane, 0), word(lane, 7), word(lane, 2), word(lane, 15), 7L, word(lane + 1, 15))
        )
      )
      assertEquals(loaded.last.take(3), Vec(word(31, 6), word(31, 7), word(31, 8)))
    }

    test(s"$target GLOBAL_LOAD_BLOCK with M0 zero moves nothing") {
      val loaded = run(target, program(target, octets((none ++ load)*)), Vec(8, 10))
      assertEquals(loaded, Vec.tabulate(32)(lane => Vec(word(lane, 6), word(lane, 8))))
    }

    test(s"$target GLOBAL_STORE_BLOCK stores the VGPRs whose M0 bits are set, each to its own dword") {
      val operations = set(22, 0x22) +: program(target, octets((low ++ store)*))
      val readBack   = Vec(4, 8, 12, 60).zipWithIndex.map((offset, index) =>
        Instruction.Load(
          (40 + index).unsafe[VectorRegisterIndex],
          MemoryAddress.Global(1, Some(6), offset),
          4,
          false,
          LoadPlacement.Full
        )
      )
      val stored = run(target, operations ++ readBack, Vec(40, 41, 42, 43))
      assertEquals(
        stored.init,
        Vec.tabulate(31)(lane => Vec(word(lane, 6), word(lane, 2), word(lane, 8), 0x22L))
      )
    }

    test(s"$target SCRATCH_STORE_BLOCK and SCRATCH_LOAD_BLOCK round trip the VGPRs M0 selects") {
      val operations = Vec(set(23, 0x23), set(39, 0x39)) ++ program(target, octets((zeroBase ++ ends ++ spill)*)) ++
        Vec(set(8, 0), set(10, 0), set(23, 0), set(39, 0)) ++ program(target, octets(fill*))
      val restored = run(target, operations, Vec(8, 10, 23, 39))
      assertEquals(restored.init, Vec.tabulate(31)(lane => Vec(word(lane, 6), word(lane, 8), 0x23L, 0x39L)))
    }
  }
}
