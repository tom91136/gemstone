package net.kurobako.gemstone.isa.amdgpu

import CodeKernels.*
import VMIR.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*
import net.kurobako.gemstone.vm.*
import net.kurobako.gemstone.vm.LaunchGeometry.*

class StrictSuite extends Suite {

  private val setup = Vec[Instruction](
    Instruction.SReadWaveId(0),
    Instruction.VMove(1, InstructionSource.Scalar(0)),
    Instruction.VBinary(
      VectorBinaryOperation.MultiplyLowU32,
      2,
      InstructionSource.VectorRegister(1),
      InstructionSource.Constant(4),
      false
    )
  )

  private val store = Instruction.Store(1, MemoryAddress.Local(2, 0), 4, false)

  private val load = Instruction.Load(5, MemoryAddress.Local(2, 0), 4, false, LoadPlacement.Full)

  private val uninitialised: Vec[Instruction] = setup ++ Vec(load, Instruction.End)

  private val initialised: Vec[Instruction] = setup ++ Vec(store, Instruction.Barrier, load, Instruction.End)

  private def run(
      operations: Vec[Instruction],
      strict: Option[StrictMonitor],
      privateSegmentSize: Int >= 0 = 0
  ): Unit = {
    val memory  = RegionMemory()
    val kernel  = irKernel(operations, codeKernel(groupSegmentSize = 64, privateSegmentSize = privateSegmentSize))
    val task    = KernelTask.validated("strict_kernel", Dimensions(128, 1, 1), Dimensions.One, Vec.empty).value
    val context = TaskContext(memory, TaskControl(strict = strict), _ => Right(()))
    assertEquals(
      VMInterpreter.execute(kernel, KernelLaunch(task, context, Workgroups.Sequential), Vec.empty),
      Right(())
    )
  }

  private def monitor() = StrictMonitor(_ => Right(()))

  test("a load of LDS that nothing stored reports the load") {
    val checked = monitor()
    run(uninitialised, Some(checked))
    assert(checked.detected > 0L, "nothing was reported")
    assert(
      checked.reports.forall(finding =>
        finding.kind == StrictMonitor.Kind.Uninitialised && finding.instruction == setup.size * 4L
      ),
      checked.reports.map(_.describe).toString
    )
  }

  test("a load of LDS that the wave stored first reports nothing") {
    val checked = monitor()
    run(initialised, Some(checked))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("with strict off the uninitialised kernel runs and no initialisation shadow is allocated") {
    val strictBefore = InitShadow.created
    run(uninitialised, Some(monitor()))
    assert(InitShadow.created > strictBefore, "a strict launch built no shadow on the calling thread")
    val before = InitShadow.created
    run(uninitialised, None)
    assertEquals(InitShadow.created, before)
  }

  private def partial(skip: Boolean): Vec[Instruction] = Vec(
    Instruction.SReadWaveId(0),
    Instruction.SCmp(ScalarCompareOperation.EqualU32, InstructionSource.Scalar(0), InstructionSource.Constant(0)),
    Instruction.Branch(if (skip) ScalarBranchCondition.SccZero else ScalarBranchCondition.Always, if (skip) 5 else 3),
    Instruction.Barrier,
    Instruction.End,
    Instruction.End
  )

  test("a barrier that a wave ended before reaching reports nothing") {
    val checked = monitor()
    run(partial(skip = true), Some(checked))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("a barrier that every wave reaches reports nothing") {
    val checked = monitor()
    run(partial(skip = false), Some(checked))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  private val scratchStore = Instruction.Store(1, MemoryAddress.Scratch(None, None, 0), 4, false)

  private val scratchLoad = Instruction.Load(5, MemoryAddress.Scratch(None, None, 0), 4, false, LoadPlacement.Full)

  test("a load of scratch that the lane never stored reports the load") {
    val checked = monitor()
    run(setup ++ Vec(scratchLoad, Instruction.End), Some(checked), privateSegmentSize = 128)
    assert(checked.detected > 0L, "nothing was reported")
    assert(
      checked.reports.forall(finding =>
        finding.kind == StrictMonitor.Kind.Uninitialised && finding.instruction == setup.size * 4L
      ),
      checked.reports.map(_.describe).toString
    )
  }

  test("a load of scratch that the lane stored first reports nothing") {
    val checked = monitor()
    run(setup ++ Vec(scratchStore, scratchLoad, Instruction.End), Some(checked), privateSegmentSize = 128)
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("with strict off a scratch load allocates no initialisation shadow") {
    val strictBefore = InitShadow.created
    run(setup ++ Vec(scratchLoad, Instruction.End), Some(monitor()), privateSegmentSize = 128)
    assert(InitShadow.created > strictBefore, "a strict launch built no shadow on the calling thread")
    val before = InitShadow.created
    run(setup ++ Vec(scratchLoad, Instruction.End), None, privateSegmentSize = 128)
    assertEquals(InitShadow.created, before)
  }

  private class Buffers {
    val memory: RegionMemory = RegionMemory()
    memory.trackWrites()
    val source: AllocationId = memory.allocate(64L)
    val out: AllocationId    = memory.allocate(64L)

    private val address = Vec[Instruction](
      Instruction.SMove64(0, InstructionSource.Constant(memory.address(source, 0L).value.raw)),
      Instruction.VMove(0, InstructionSource.Scalar(0)),
      Instruction.VMove(1, InstructionSource.Scalar(1)),
      Instruction.VMove(4, InstructionSource.Constant(7))
    )

    val readAt: Long = address.size * 4L

    private val read = Instruction.Load(5, MemoryAddress.Global(0, None, 0), 4, false, LoadPlacement.Full)

    val reading: Vec[Instruction] = address ++ Vec(read, Instruction.End)

    val atomic: Vec[Instruction] =
      address ++ Vec(
        Instruction.Atomic(AtomicOperation.Add, 4, MemoryAddress.Global(0, None, 0), 6, 4, true),
        Instruction.End
      )

    val exchange: Vec[Instruction] =
      address ++ Vec(
        Instruction.Atomic(AtomicOperation.Exchange, 4, MemoryAddress.Global(0, None, 0), 6, 4, true),
        Instruction.End
      )

    val writing: Vec[Instruction] =
      address ++ Vec(Instruction.Store(4, MemoryAddress.Global(0, None, 0), 4, false), Instruction.End)

    def launch(operations: Vec[Instruction], strict: Option[StrictMonitor]): Unit =
      assertEquals(
        fixtures.executeKernel(
          irKernel(operations, codeKernel()),
          fixtures.singleTask(),
          memory,
          TaskControl(strict = strict)
        ),
        Right(())
      )
  }

  test("a load of a global allocation that nothing wrote reports the load and the allocation") {
    val buffers = Buffers()
    val checked = monitor()
    buffers.launch(buffers.reading, Some(checked))
    assert(checked.detected > 0L, "nothing was reported")
    assert(
      checked.reports.forall(finding =>
        finding.kind == StrictMonitor.Kind.Uninitialised && finding.instruction == buffers.readAt &&
          finding.detail.contains(s"allocation ${buffers.source.raw}")
      ),
      checked.reports.map(_.describe).toString
    )
  }

  test("an atomic on a global allocation that nothing wrote reports the atomic") {
    val buffers = Buffers()
    val checked = monitor()
    buffers.launch(buffers.atomic, Some(checked))
    assert(checked.detected > 0L, "nothing was reported")
    assert(
      checked.reports.forall(finding =>
        finding.kind == StrictMonitor.Kind.Uninitialised && finding.instruction == buffers.readAt
      ),
      checked.reports.map(_.describe).toString
    )
  }

  test("an exchange on a global allocation that nothing wrote reports nothing and a later load reports nothing") {
    val buffers = Buffers()
    val checked = monitor()
    buffers.launch(buffers.exchange, Some(checked))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
    buffers.launch(buffers.reading, Some(checked))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("a global allocation filled by a host copy-in reports nothing") {
    val buffers = Buffers()
    val checked = monitor()
    assertEquals(buffers.memory.write(buffers.source, 0L, Vec[Byte](1, 2, 3, 4)), Right(()))
    buffers.launch(buffers.reading, Some(checked))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("a global allocation filled by a host scalar write reports nothing") {
    val buffers = Buffers()
    val checked = monitor()
    assertEquals(buffers.memory.writeValue(buffers.source, 0L, 0L, 4), Right(()))
    buffers.launch(buffers.reading, Some(checked))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("a global allocation written by an earlier kernel reports nothing in the next") {
    val buffers = Buffers()
    val checked = monitor()
    buffers.launch(buffers.writing, Some(checked))
    buffers.launch(buffers.reading, Some(checked))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("with strict off a global load builds no global initialisation check") {
    val buffers      = Buffers()
    val strictBefore = GlobalInitCheck.created
    buffers.launch(buffers.reading, Some(monitor()))
    assert(GlobalInitCheck.created > strictBefore, "a strict launch built no check on the calling thread")
    val before = GlobalInitCheck.created
    buffers.launch(buffers.reading, None)
    assertEquals(GlobalInitCheck.created, before)
  }
}
