package net.kurobako.gemstone.isa.amdgpu

import CodeKernels.*
import VMIR.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*
import net.kurobako.gemstone.vm.*
import net.kurobako.gemstone.vm.LaunchGeometry.*

class SharedRaceSuite extends Suite {

  private def setupAt(address: Long) = Vec[Instruction](
    Instruction.SReadWaveId(0),
    Instruction.VMove(1, InstructionSource.Scalar(0)),
    Instruction.VBinary(
      VectorBinaryOperation.MultiplyLowU32,
      2,
      InstructionSource.VectorRegister(1),
      InstructionSource.Constant(4),
      false
    ),
    Instruction.VMove(6, InstructionSource.Constant(address))
  )

  private val setup = setupAt(0L)

  private val storeAt = setup.size

  private val store = Instruction.Store(1, MemoryAddress.Local(2, 0), 4, false)

  private val load = Instruction.Load(5, MemoryAddress.Local(6, 0), 4, false, LoadPlacement.Full)

  private val racy: Vec[Instruction] = setup ++ Vec(store, load, Instruction.End)

  private val ordered: Vec[Instruction] = setup ++ Vec(store, Instruction.Barrier, load, Instruction.End)

  private val atomics: Vec[Instruction] = setup ++ Vec(
    Instruction.Atomic(AtomicOperation.Add, 5, MemoryAddress.Local(6, 0), 1, 4, true),
    Instruction.Barrier,
    load,
    Instruction.End
  )

  private def run(operations: Vec[Instruction], races: Option[RaceMonitor], privateSegmentSize: Int >= 0 = 0): Unit = {
    val memory  = RegionMemory()
    val kernel  = irKernel(operations, codeKernel(groupSegmentSize = 64, privateSegmentSize = privateSegmentSize))
    val task    = KernelTask.validated("race_kernel", Dimensions(128, 1, 1), Dimensions.One, Vec.empty).value
    val context = TaskContext(memory, TaskControl(races = races), _ => Right(()))
    assertEquals(
      VMInterpreter.execute(kernel, KernelLaunch(task, context, Workgroups.Sequential), Vec.empty),
      Right(())
    )
  }

  private def monitor() = RaceMonitor(_ => Right(()))

  test("a read of another wave's store with no barrier reports a race naming both instructions") {
    val checked = monitor()
    run(racy, Some(checked))
    assert(checked.detected > 0L, "no race was reported")
    assert(
      checked.reports.exists(race =>
        race.first.instruction == storeAt * 4L && race.second.instruction == (storeAt + 1) * 4L
      ),
      s"no report names the store and the load: ${checked.reports.map(_.describe)}"
    )
  }

  test("the same exchange behind a barrier reports nothing") {
    val checked = monitor()
    run(ordered, Some(checked))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("atomics on LDS report nothing") {
    val checked = monitor()
    run(atomics, Some(checked))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("with checks off the racy kernel runs and no shadow is allocated") {
    val before = SharedRaceShadow.created
    run(racy, Some(monitor()))
    assert(SharedRaceShadow.created > before, "a checked launch built no shadow on the calling thread")
    val unchecked = SharedRaceShadow.created
    run(racy, None)
    assertEquals(SharedRaceShadow.created, unchecked)
  }

  for (address <- Seq(0x10000000L, 0x80000000L, 0xfffffffcL))
    test(s"an LDS access at 0x${address.toHexString} outside the allocation runs as with checks off") {
      val outside = setupAt(address) ++
        Vec(Instruction.Store(1, MemoryAddress.Local(6, 0), 4, false), load, Instruction.End)
      val checked = monitor()
      run(outside, Some(checked))
      run(outside, None)
      assertEquals(checked.reports.map(_.describe), Vector.empty)
    }

  test("a named barrier orders the accesses of the waves that joined it and no others") {
    val checked  = monitor()
    val shadow   = SharedRaceShadow(checked, "k", Coordinates(0, 0, 0), 64, 64, 256)
    val barriers = VMState.WorkgroupBarriers(4, named = true)
    barriers.races = shadow
    assertEquals(barriers.initialise(1, 2), Right(()))
    assertEquals(barriers.join(1, 0), Right(()))
    assertEquals(barriers.join(1, 1), Right(()))
    shadow.access(0, 1L, write = true, atomic = false, offset = 8L, bytes = 4)
    shadow.access(128, 2L, write = true, atomic = false, offset = 0L, bytes = 4)
    assertEquals(barriers.signal(1, 0), Right(true))
    assertEquals(barriers.signal(1, 1), Right(false))
    shadow.access(64, 3L, write = false, atomic = false, offset = 8L, bytes = 4)
    assertEquals(checked.detected, 0L)
    shadow.access(192, 4L, write = false, atomic = false, offset = 0L, bytes = 4)
    assertEquals(checked.detected, 1L)
    assertEquals(checked.reports.head.offset, 0L)
  }

  test("stores and loads of the private scratch segment are not shadowed as shared memory") {
    val scratch = setup ++ Vec(
      Instruction.Store(1, MemoryAddress.Scratch(None, None, 0), 4, false),
      Instruction.Load(5, MemoryAddress.Scratch(None, None, 0), 4, false, LoadPlacement.Full),
      Instruction.End
    )
    val checked = monitor()
    run(scratch, Some(checked), privateSegmentSize = 128)
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }
}
