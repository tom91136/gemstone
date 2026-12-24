package net.kurobako.gemstone.isa.amdgpu

import CodeKernels.*
import VMIR.*
import fixtures.*
import laneRuns.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*
import net.kurobako.gemstone.vm.*

/** The gfx1250 async copies, cluster loads and monitor loads of the CDNA5 ISA guide's 10.7, 10.8 and 10.10. Bytes from
  * LLVM 23 `llvm-mc -triple=amdgcn -mcpu=gfx1250 -show-encoding`. A copy's immediate offset applies to both its global
  * and its LDS address, so the LDS accesses around it carry the same one.
  */
class AMDGPUAsyncCopySuite extends Suite {
  private val gfx1250 = Target("gfx1250")

  private val wait     = Vec(0x00, 0x00, 0xca, 0xbf)
  private val clearLds = Vec(0x08, 0x00, 0x7c, 0xdb, 0x02, 0x0c, 0x00, 0x00)
  private val readLds  = Vec(0x08, 0x00, 0xfc, 0xdb, 0x02, 0x00, 0x00, 0x08)
  private val writeLds = Vec(0x20, 0x00, 0x7c, 0xdb, 0x02, 0x04, 0x00, 0x00)

  private def toLds(first: Int, second: Int): Vec[Int] =
    Vec(0x06, first, second, 0xee, 0x02, 0x00, 0x00, 0x00, 0x01, 0x08, 0x00, 0x00)

  private def fromLds(first: Int, second: Int): Vec[Int] =
    Vec(0x06, first, second, 0xee, 0x00, 0x00, 0x00, 0x01, 0x01, 0x20, 0x00, 0x00)

  private def data(lane: Int, index: Int): Long = 0x11223344L + 0x01010101L * index + lane

  /** The first `bytes` of each lane's four dwords, the rest zero. */
  private def prefix(bytes: Int): Vec[Vec[Long]] =
    Vec.tabulate(32)(lane =>
      Vec.tabulate(4) { index =>
        val kept = math.max(0, math.min(4, bytes - 4 * index))
        data(lane, index) & ((1L << (8 * kept)) - 1L)
      }
    )

  /** The four dwords each lane's 16 bytes of LDS hold after `copy` moves them there from its global memory. */
  private def copied(copy: Vec[Int]): Vec[Vec[Long]] = {
    val inputs = Vec.tabulate(32)(lane => Vec(16L * lane, 16L * lane) ++ Vec.tabulate(4)(data(lane, _)))
    laneWords(
      gfx1250,
      inputs,
      program(gfx1250, octets((clearLds ++ copy ++ wait ++ readLds)*)),
      Vec(8, 9, 10, 11),
      groupSegmentSize = 1024
    )
  }

  private val loads = Vec(
    (1, toLds(0xc0, 0x17), toLds(0x80, 0x1a)),
    (4, toLds(0x00, 0x18), toLds(0xc0, 0x1a)),
    (8, toLds(0x40, 0x18), toLds(0x00, 0x1b)),
    (16, toLds(0x80, 0x18), toLds(0x40, 0x1b))
  )

  for ((bytes, global, cluster) <- loads)
    test(s"the global and cluster async loads of $bytes bytes copy them into each lane's LDS address") {
      assertEquals(copied(global), prefix(bytes))
      assertEquals(copied(cluster), prefix(bytes))
    }

  test("an async load with SCALE_OFFSET multiplies the VGPR offset by the bytes it copies") {
    val scaled = Vec(0x06, 0x00, 0x18, 0xee, 0x02, 0x00, 0x01, 0x00, 0x03, 0x08, 0x00, 0x00)
    assertEquals(copied(scaled), prefix(4))
  }

  private val stores = Vec(
    (1, fromLds(0xc0, 0x18)),
    (4, fromLds(0x00, 0x19)),
    (8, fromLds(0x40, 0x19)),
    (16, fromLds(0x80, 0x19))
  )

  for ((bytes, store) <- stores)
    test(s"the async store of $bytes bytes copies them from each lane's LDS address to global memory") {
      val inputs   = Vec.tabulate(32)(lane => Vec(16L * lane, 0L) ++ Vec.tabulate(4)(data(lane, _)))
      val readBack = Instruction.Load(8, MemoryAddress.Global(1, Some(6), 32), 16, false, LoadPlacement.Full)
      val stored   = laneWords(
        gfx1250,
        inputs,
        program(gfx1250, octets((writeLds ++ store ++ wait)*)) :+ readBack,
        Vec(8, 9, 10, 11),
        groupSegmentSize = 1024
      )
      assertEquals(stored, prefix(bytes))
    }

  test("a cluster load outside a cluster is a global load") {
    val inputs = Vec.tabulate(32)(lane => Vec(0L, 0L) ++ Vec.tabulate(4)(data(lane, _)))
    List(4 -> (0xc0, 0x19), 8 -> (0x00, 0x1a), 16 -> (0x40, 0x1a)).foreach { case (bytes, (first, second)) =>
      val code   = Vec(0x06, first, second, 0xee, 0x08, 0x00, 0x00, 0x00, 0x01, 0x08, 0x00, 0x00)
      val dwords = bytes / 4
      assertEquals(
        laneWords(
          gfx1250,
          inputs,
          program(gfx1250, octets(code*)),
          Vec.tabulate(dwords)(index => (8 + index).unsafe[VectorRegisterIndex])
        ),
        Vec.tabulate(32)(lane => Vec.tabulate(dwords)(data(lane, _)))
      )
    }
  }

  private val monitors = Vec((4, 0x00), (8, 0x40), (16, 0x80))

  private def monitorLoad(opcode: Int, offset: Int): Vec[Int] =
    Vec(0x06, opcode, 0x1c, 0xee, 0x08, 0x00, 0x00, 0x00, 0x01, offset, 0x00, 0x00)

  for ((bytes, opcode) <- monitors)
    test(s"the global and flat monitor loads of $bytes bytes load them") {
      val inputs  = Vec.tabulate(32)(lane => Vec(0L, 0L, 0L, 0L) ++ Vec.tabulate(4)(data(lane, _)))
      val flat    = Vec(0x7c, opcode, 0x1c, 0xec, 0x08, 0x00, 0x00, 0x00, 0x04, 0x10, 0x00, 0x00)
      val dwords  = bytes / 4
      val results = Vec.tabulate(dwords)(index => (8 + index).unsafe[VectorRegisterIndex])
      val pointer = Vec(
        Instruction.VMove(4, InstructionSource.Scalar(6)),
        Instruction.VMove(5, InstructionSource.Scalar(7))
      )
      assertEquals(
        laneWords(gfx1250, inputs, program(gfx1250, octets(monitorLoad(opcode, 16)*)), results),
        Vec.tabulate(32)(lane => Vec.tabulate(dwords)(data(lane, _)))
      )
      assertEquals(
        laneWords(gfx1250, inputs, pointer ++ program(gfx1250, octets(flat*)), results),
        Vec.fill(32)(Vec.tabulate(dwords)(data(0, _)))
      )
    }

  private def outcome(operations: Vec[Instruction]): Either[Fault, Unit] = {
    val memory = RegionMemory()
    val buffer = memory.allocate(Vec.fill(64)(0.toByte))
    val setup  = Vec(
      Instruction.SMove64(6, InstructionSource.Constant(memory.address(buffer, 0L).value.raw)),
      Instruction.VMove(1, InstructionSource.Constant(0L)),
      Instruction.VMove64(4, InstructionSource.Constant(VMAddressSpace.PrivateBase))
    )
    runIR(
      setup ++ operations :+ Instruction.End,
      memory,
      codeKernel(target = gfx1250, privateSegmentSize = 64)
    )
  }

  test("a monitor load faults at an address that is not aligned to its size, as an atomic does") {
    List((0x00, 2), (0x40, 4), (0x80, 8)).foreach { case (opcode, offset) =>
      val result = outcome(program(gfx1250, octets(monitorLoad(opcode, offset)*)))
      assert(result.left.exists { case Fault.Misaligned(_) => true; case _ => false }, s"$result")
    }
  }

  test("a flat monitor load of more than a dword faults in the scratch aperture") {
    List(0x40, 0x80).foreach { opcode =>
      val flat = Vec(0x7c, opcode, 0x1c, 0xec, 0x08, 0x00, 0x00, 0x00, 0x04, 0x10, 0x00, 0x00)
      assert(outcome(program(gfx1250, octets(flat*))).isLeft)
    }
    val dword = Vec(0x7c, 0x00, 0x1c, 0xec, 0x08, 0x00, 0x00, 0x00, 0x04, 0x10, 0x00, 0x00)
    assertEquals(outcome(program(gfx1250, octets(dword*))), Right(()))
  }
}
