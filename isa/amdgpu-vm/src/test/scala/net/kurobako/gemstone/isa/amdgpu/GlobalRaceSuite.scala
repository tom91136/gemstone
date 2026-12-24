package net.kurobako.gemstone.isa.amdgpu

import CodeKernels.*
import VMIR.*
import laneRuns.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*
import net.kurobako.gemstone.vm.*
import net.kurobako.gemstone.vm.LaunchGeometry.*

class GlobalRaceSuite extends Suite {

  private val data         = 0x8000L
  private val flag         = 0x8100L
  private val globalOrder  = MemoryOrder.strong(MemoryScope.Device)
  private val deviceFence  = MemoryOrder.acquire(MemoryScope.Device)
  private val localFence   = MemoryOrder.acquire(MemoryScope.Workgroup)
  private val deviceCommit = MemoryOrder.fence(acquire = true, release = true, sequential = false, MemoryScope.Device)

  private def waitStores: Vec[Instruction] = Vec(Instruction.WaitCounts(Vec(WaitCount(WaitCounter.Vm, 0, None))))

  private def waitStoresSplit: Vec[Instruction] = Vec(
    Instruction.WaitCounts(Vec(WaitCount(WaitCounter.Vs, 0, Some(InstructionSource.Constant(0L)))))
  )

  private def waitLds: Vec[Instruction] = Vec(Instruction.WaitCounts(Vec(WaitCount(WaitCounter.Lgkm, 0, None))))

  private val invalidate: Vec[Instruction] = Vec(Instruction.CacheInvalidate(deviceFence))

  private def global(register: VectorRegisterIndex, offset: Int = 0) = MemoryAddress.Global(register, None, offset)

  private val lastBlockStore = Instruction.Store(7, global(0), 4, false)

  private val lastBlockLoad = Instruction.Load(12, global(10), 4, false, LoadPlacement.Full)

  private def lastBlock(release: Vec[Instruction], acquire: Vec[Instruction]): Vec[Instruction] =
    Vec[Instruction](
      Instruction.VMove64(0, InstructionSource.Constant(data)),
      Instruction.VMove64(2, InstructionSource.Constant(flag)),
      Instruction.VMove(4, InstructionSource.Constant(1L)),
      Instruction.Atomic(AtomicOperation.Add, 5, global(2), 4, 4, true, order = globalOrder),
      Instruction.VBinary(
        VectorBinaryOperation.MultiplyLowU32,
        6,
        InstructionSource.VectorRegister(5),
        InstructionSource.Constant(4L),
        false
      ),
      Instruction.VBinary(
        VectorBinaryOperation.AddU32,
        0,
        InstructionSource.VectorRegister(0),
        InstructionSource.VectorRegister(6),
        false
      ),
      Instruction.VMove(7, InstructionSource.Constant(7L)),
      lastBlockStore
    ) ++ release ++ Vec[Instruction](
      Instruction.Atomic(AtomicOperation.Add, 9, global(2, 4), 4, 4, true, order = globalOrder)
    ) ++
      acquire ++ Vec[Instruction](
        Instruction.VMove64(10, InstructionSource.Constant(data)),
        lastBlockLoad,
        Instruction.End
      )

  private val dataStore = Instruction.Store(4, global(0), 4, false)

  private val dataLoad = Instruction.Load(6, global(0), 4, false, LoadPlacement.Full)

  private def published(
      release: Vec[Instruction],
      acquire: Vec[Instruction],
      flagOrder: Int = MemoryOrder.None,
      store: Instruction = dataStore
  ): Vec[Instruction] =
    Vec[Instruction](
      Instruction.VMove64(0, InstructionSource.Constant(data)),
      Instruction.VMove64(2, InstructionSource.Constant(flag)),
      Instruction.VMove(4, InstructionSource.Constant(42L)),
      Instruction.Load(5, global(2), 4, false, LoadPlacement.Full, order = globalOrder)
    ) ++ acquire ++ Vec[Instruction](dataLoad, store) ++ release ++ Vec[Instruction](
      Instruction.Store(4, global(2), 4, false, order = flagOrder),
      Instruction.End
    )

  private val counters: Vec[Instruction] = Vec(
    Instruction.VMove64(2, InstructionSource.Constant(flag)),
    Instruction.VMove(4, InstructionSource.Constant(1L)),
    Instruction.Atomic(AtomicOperation.Add, 5, global(2), 4, 4, true, order = globalOrder),
    Instruction.Atomic(AtomicOperation.Add, 5, global(2), 4, 4, false, order = globalOrder),
    Instruction.End
  )

  private def wild(address: Long): Vec[Instruction] = Vec(
    Instruction.VMove64(0, InstructionSource.Constant(address)),
    Instruction.VMove(4, InstructionSource.Constant(1L)),
    Instruction.Store(4, global(0), 4, false),
    Instruction.End
  )

  private def atomicOf(target: Target, code: Int*): Instruction.Atomic =
    program(target, octets(code*)).collectFirst { case atomic: Instruction.Atomic => atomic }.get

  private def publishedAtomic(counter: Instruction.Atomic): Vec[Instruction] = Vec[Instruction](
    Instruction.VMove64(0, InstructionSource.Constant(0L)),
    Instruction.SMove64(2, InstructionSource.Constant(flag)),
    Instruction.VMove64(10, InstructionSource.Constant(data)),
    Instruction.VMove(4, InstructionSource.Constant(1L)),
    Instruction.VMove(12, InstructionSource.Constant(42L)),
    Instruction.Load(5, MemoryAddress.Global(0, Some(2), 0), 4, false, LoadPlacement.Full, order = globalOrder),
    Instruction.CacheInvalidate(deviceFence),
    Instruction.Load(8, global(10), 4, false, LoadPlacement.Full),
    Instruction.Store(12, global(10), 4, false)
  ) ++ waitStores ++ Vec(Instruction.VMove(5, InstructionSource.Constant(0L)), counter, Instruction.End)

  private def run(
      operations: Vec[Instruction],
      groups: Int,
      races: Option[RaceMonitor],
      target: Target = Target("gfx900")
  ): Either[Fault, Unit] = {
    val memory = RegionMemory()
    memory.allocate(AllocationId(1), 512, GuestAddress(data))
    val kernel = irKernel(operations, codeKernel(target = target, groupSegmentSize = 64))
    val task   = KernelTask.validated(
      "race_kernel",
      Dimensions(1, 1, 1),
      Dimensions(groups.unsafe[Int > 0], 1, 1),
      Vec.empty
    ).value
    val context = TaskContext(memory, TaskControl(races = races), _ => Right(()))
    VMInterpreter.execute(kernel, KernelLaunch(task, context, Workgroups.Sequential), Vec.empty)
  }

  private def runCooperative(operations: Vec[Instruction], groups: Int, races: RaceMonitor): Either[Fault, Unit] = {
    val memory = RegionMemory()
    memory.allocate(AllocationId(1), 512, GuestAddress(data))
    val kernel = irKernel(operations, codeKernel(groupSegmentSize = 64))
    val task   = KernelTask.validated(
      "race_kernel",
      Dimensions(1, 1, 1),
      Dimensions(groups.unsafe[Int > 0], 1, 1),
      Vec.empty,
      cooperative = true
    ).value
    val context = TaskContext(memory, TaskControl(races = Some(races)), _ => Right(()))
    VMInterpreter.execute(kernel, KernelLaunch(task, context, Workgroups.Sequential), Vec.empty)
  }

  private def monitor() = RaceMonitor(_ => Right(()))

  private def names(checked: RaceMonitor, first: Long, second: Long): Boolean =
    checked.reports.exists(race => race.first.instruction == first && race.second.instruction == second)

  test("a last-block reduction without a fence reports a race naming the store and the load") {
    val operations = lastBlock(Vec.empty, Vec.empty)
    val checked    = monitor()
    assertEquals(run(operations, 2, Some(checked)), Right(()))
    val store = operations.indexOf(lastBlockStore) * 4L
    val load  = operations.indexOf(lastBlockLoad) * 4L
    assert(checked.detected > 0L, "no race was reported")
    assert(names(checked, store, load), s"no report names $store and $load: ${checked.reports.map(_.describe)}")
  }

  test("a last-block reduction with a store wait before the counter and an invalidate after reports nothing") {
    val checked = monitor()
    assertEquals(run(lastBlock(waitStores, invalidate), 2, Some(checked)), Right(()))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("a flag released with no wait on stores and read from another workgroup reports a race on the data") {
    val operations = published(waitLds, Vec.empty)
    val checked    = monitor()
    assertEquals(run(operations, 2, Some(checked)), Right(()))
    val store = operations.indexOf(dataStore) * 4L
    val load  = operations.indexOf(dataLoad) * 4L
    assert(names(checked, store, load), s"no report names $store and $load: ${checked.reports.map(_.describe)}")
  }

  test("a flag released after a store wait and acquired through an invalidate orders the data") {
    val checked = monitor()
    assertEquals(run(published(waitStores, invalidate), 2, Some(checked)), Right(()))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("a flag acquired through an invalidate of caches the workgroup shares leaves the data racing") {
    val operations = published(waitStores, Vec(Instruction.CacheInvalidate(localFence)))
    val checked    = monitor()
    assertEquals(run(operations, 2, Some(checked)), Right(()))
    val store = operations.indexOf(dataStore) * 4L
    val load  = operations.indexOf(dataLoad) * 4L
    assert(names(checked, store, load), s"no report names $store and $load: ${checked.reports.map(_.describe)}")
  }

  test("a flag released after a split store wait with a zero base orders the data") {
    val checked = monitor()
    assertEquals(run(published(waitStoresSplit, invalidate), 2, Some(checked)), Right(()))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("an async store is ordered by a wait on the async counter and not by a store wait") {
    val gfx1250 = Target("gfx1250")
    val store   = program(gfx1250, octets(0x7c, 0x00, 0x19, 0xee, 0x00, 0x00, 0x00, 0x03, 0x00, 0x00, 0x00, 0x00)).head
    def reported(release: Vec[Instruction]): Vector[String] = {
      val operations = published(release, invalidate, globalOrder, store)
      val checked    = monitor()
      assertEquals(run(operations, 2, Some(checked), gfx1250), Right(()))
      checked.reports.map(_.describe).toVector
    }
    assertEquals(reported(program(gfx1250, octets(0x00, 0x00, 0xca, 0xbf))), Vector.empty)
    assert(reported(waitStores).nonEmpty)
  }

  test("atomics on global memory report nothing") {
    val checked = monitor()
    assertEquals(run(counters, 4, Some(checked)), Right(()))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("an atomic and a plain access of one address from different workgroups report a race") {
    val atomic     = Instruction.Atomic(AtomicOperation.Add, 5, global(0), 4, 4, true, order = globalOrder)
    val plain      = Instruction.Store(4, global(0), 4, false)
    val operations = Vec[Instruction](
      Instruction.VMove64(0, InstructionSource.Constant(data)),
      Instruction.VMove(4, InstructionSource.Constant(1L)),
      atomic,
      plain,
      Instruction.End
    )
    val checked = monitor()
    assertEquals(run(operations, 2, Some(checked)), Right(()))
    val first  = operations.indexOf(atomic) * 4L
    val second = operations.indexOf(plain) * 4L
    assert(
      names(checked, first, second) || names(checked, second, first),
      s"no report names $first and $second: ${checked.reports.map(_.describe)}"
    )
  }

  test("with checks off the racy kernel runs and no global shadow is built") {
    val before = GlobalRaceShadow.created
    assertEquals(run(lastBlock(Vec.empty, Vec.empty), 2, None), Right(()))
    assertEquals(GlobalRaceShadow.created, before)
  }

  test("an address outside every allocation builds no shadow and an access inside builds a page") {
    val checked = monitor()
    run(wild(0x7ff00000L), 1, Some(checked)): Unit
    run(wild(data + 510L), 1, Some(checked)): Unit
    assertEquals(checked.globalPages, 0L)
    val inside = monitor()
    assertEquals(run(wild(data + 508L), 1, Some(inside)), Right(()))
    assertEquals(inside.globalPages, 1L)
  }

  // global_store_dwordx4, s_waitcnt vmcnt(0), then a global_load_dwordx4 glc spin: rocPRIM's look-back on gfx906
  private def lookback(storeOrder: Int, coherent: Boolean): Vec[Instruction] = Vec[Instruction](
    Instruction.VMove64(0, InstructionSource.Constant(data)),
    Instruction.VMove64(2, InstructionSource.Constant(flag)),
    Instruction.VMove(4, InstructionSource.Constant(1L)),
    Instruction.Atomic(AtomicOperation.Add, 5, global(2), 4, 4, true, order = globalOrder),
    Instruction.VBinary(
      VectorBinaryOperation.MultiplyLowU32,
      6,
      InstructionSource.VectorRegister(5),
      InstructionSource.Constant(64L),
      false
    ),
    Instruction.VBinary(
      VectorBinaryOperation.Xor32,
      7,
      InstructionSource.VectorRegister(5),
      InstructionSource.Constant(1L),
      false
    ),
    Instruction.VBinary(
      VectorBinaryOperation.MultiplyLowU32,
      8,
      InstructionSource.VectorRegister(7),
      InstructionSource.Constant(64L),
      false
    ),
    Instruction.VBinary(
      VectorBinaryOperation.AddU32,
      0,
      InstructionSource.VectorRegister(0),
      InstructionSource.VectorRegister(6),
      false
    ),
    Instruction.VMove64(10, InstructionSource.Constant(data)),
    Instruction.VBinary(
      VectorBinaryOperation.AddU32,
      10,
      InstructionSource.VectorRegister(10),
      InstructionSource.VectorRegister(8),
      false
    ),
    Instruction.Store(4, global(0), 4, false, order = storeOrder)
  ) ++ waitStores ++ Vec[Instruction](
    Instruction.Load(
      12,
      global(10),
      4,
      false,
      LoadPlacement.Full,
      order = if (coherent) globalOrder else MemoryOrder.None
    ),
    Instruction.End
  )

  private def exchange(barrier: Vec[Instruction]): Vec[Instruction] = Vec[Instruction](
    Instruction.VMove64(0, InstructionSource.Constant(data)),
    Instruction.VMove64(2, InstructionSource.Constant(flag)),
    Instruction.VMove(4, InstructionSource.Constant(1L)),
    Instruction.Atomic(AtomicOperation.Add, 5, global(2), 4, 4, true, order = globalOrder),
    Instruction.VBinary(
      VectorBinaryOperation.MultiplyLowU32,
      6,
      InstructionSource.VectorRegister(5),
      InstructionSource.Constant(64L),
      false
    ),
    Instruction.VBinary(
      VectorBinaryOperation.Xor32,
      7,
      InstructionSource.VectorRegister(5),
      InstructionSource.Constant(1L),
      false
    ),
    Instruction.VBinary(
      VectorBinaryOperation.MultiplyLowU32,
      8,
      InstructionSource.VectorRegister(7),
      InstructionSource.Constant(64L),
      false
    ),
    Instruction.VBinary(
      VectorBinaryOperation.AddU32,
      0,
      InstructionSource.VectorRegister(0),
      InstructionSource.VectorRegister(6),
      false
    ),
    Instruction.VMove64(10, InstructionSource.Constant(data)),
    Instruction.VBinary(
      VectorBinaryOperation.AddU32,
      10,
      InstructionSource.VectorRegister(10),
      InstructionSource.VectorRegister(8),
      false
    ),
    Instruction.Store(4, global(0), 4, false, order = MemoryOrder.relaxed(MemoryScope.Device))
  ) ++ waitStores ++ barrier ++ Vec[Instruction](
    Instruction.Load(12, global(10), 4, false, LoadPlacement.Full),
    Instruction.End
  )

  private val gridBarrier: Vec[Instruction] =
    Vec(Instruction.GlobalWaveSync("ds_gws_barrier", GlobalWaveSyncOperation.Barrier, 4, 0))

  test("a store read by every other workgroup after a ds_gws_barrier of the whole grid reports nothing") {
    val checked = monitor()
    assertEquals(runCooperative(exchange(gridBarrier), 2, checked), Right(()))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("a store read by another workgroup with no barrier between them reports a race") {
    val checked = monitor()
    assertEquals(runCooperative(exchange(Vec.empty), 2, checked), Right(()))
    assert(checked.detected > 0L, "no race was reported")
  }

  test("a store with no scope bits read by a glc load in another workgroup reports nothing") {
    val checked = monitor()
    assertEquals(run(lookback(MemoryOrder.relaxed(MemoryScope.Device), coherent = true), 2, Some(checked)), Right(()))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("a store with device scope bits read by a coherent load in another workgroup reports nothing") {
    val checked = monitor()
    assertEquals(run(lookback(globalOrder, coherent = true), 2, Some(checked)), Right(()))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("a store with no scope bits read by a plain load in another workgroup reports a race") {
    val checked = monitor()
    assertEquals(run(lookback(MemoryOrder.relaxed(MemoryScope.Device), coherent = false), 2, Some(checked)), Right(()))
    assert(checked.detected > 0L, "no race was reported")
  }

  test("a store with device scope bits read by a plain load in another workgroup reports a race") {
    val checked = monitor()
    assertEquals(run(lookback(globalOrder, coherent = false), 2, Some(checked)), Right(()))
    assert(checked.detected > 0L, "no race was reported")
  }

  test("a plain store read by a glc load in another workgroup reports a race where the target has scope bits") {
    val checked = monitor()
    assertEquals(run(lookback(MemoryOrder.None, coherent = true), 2, Some(checked)), Right(()))
    assert(checked.detected > 0L, "no race was reported")
  }

  test("two workgroups storing one address with no scope bits report a race") {
    val checked = monitor()
    val stores  = Vec[Instruction](
      Instruction.VMove64(0, InstructionSource.Constant(data)),
      Instruction.VMove(4, InstructionSource.Constant(1L)),
      Instruction.Store(4, global(0), 4, false, order = MemoryOrder.relaxed(MemoryScope.Device)),
      Instruction.End
    )
    assertEquals(run(stores, 2, Some(checked)), Right(()))
    assert(checked.detected > 0L, "no race was reported")
  }

  test("a flag stored with no scope bits and read by a glc load does not order the data behind it") {
    val operations = published(waitLds, Vec.empty, MemoryOrder.relaxed(MemoryScope.Device))
    val checked    = monitor()
    assertEquals(run(operations, 2, Some(checked)), Right(()))
    val store = operations.indexOf(dataStore) * 4L
    val load  = operations.indexOf(dataLoad) * 4L
    assert(names(checked, store, load), s"no report names $store and $load: ${checked.reports.map(_.describe)}")
  }

  for (
    (target, workgroup, agent) <- Seq(
      (
        Target("gfx942"),
        Vec(0x00, 0x80, 0x08, 0xdd, 0x05, 0x04, 0x02, 0x00),
        Vec(0x00, 0x80, 0x08, 0xdf, 0x05, 0x04, 0x02, 0x00)
      ),
      (
        Target("gfx1201"),
        Vec(0x02, 0x40, 0x0d, 0xee, 0x00, 0x00, 0x04, 0x02, 0x05, 0x00, 0x00, 0x00),
        Vec(0x02, 0x40, 0x0d, 0xee, 0x00, 0x00, 0x08, 0x02, 0x05, 0x00, 0x00, 0x00)
      )
    )
  ) {
    test(s"$target a workgroup-scope atomic does not order the data of another workgroup") {
      val counter    = atomicOf(target, workgroup*)
      val operations = publishedAtomic(counter)
      val checked    = monitor()
      assertEquals(counter.address, MemoryAddress.Global(5, Some(2), 0))
      assertEquals(MemoryOrder.scope(counter.order), MemoryScope.Workgroup)
      assertEquals(run(operations, 2, Some(checked), target), Right(()))
      assert(checked.detected > 0L, checked.reports.map(_.describe).toString)
    }

    test(s"$target an agent-scope atomic orders the data of another workgroup") {
      val counter    = atomicOf(target, agent*)
      val operations = publishedAtomic(counter)
      val checked    = monitor()
      assertEquals(counter.address, MemoryAddress.Global(5, Some(2), 0))
      assertEquals(MemoryOrder.scope(counter.order), MemoryScope.Device)
      assertEquals(run(operations, 2, Some(checked), target), Right(()))
      assertEquals(checked.reports.map(_.describe), Vector.empty)
    }
  }

  private def add(
      target: VectorRegisterIndex,
      left: VectorRegisterIndex,
      right: VectorRegisterIndex
  ) = Instruction.VBinary(
    VectorBinaryOperation.AddU32,
    target,
    InstructionSource.VectorRegister(left),
    InstructionSource.VectorRegister(right),
    false
  )

  private def scaled(target: VectorRegisterIndex, source: VectorRegisterIndex, factor: Long) = Instruction.VBinary(
    VectorBinaryOperation.MultiplyLowU32,
    target,
    InstructionSource.VectorRegister(source),
    InstructionSource.Constant(factor),
    false
  )

  private val tileLoad   = Instruction.Load(20, global(0), 4, false, LoadPlacement.Full)
  private val ownStore   = Instruction.Store(4, global(18), 4, false)
  private val otherLoad  = Instruction.Load(22, global(24), 4, false, LoadPlacement.Full)
  private val otherStore = Instruction.Store(4, global(24), 4, false)
  private val overwrite  = Instruction.Store(4, global(16), 4, false)

  // each workgroup takes a ticket, reads the tile, publishes with a relaxed store, spins on the other's flag, then
  // stores over the tile at an address that is the tile for the later ticket only
  private def compaction(observe: Option[Boolean], writes: Boolean, other: Option[Boolean]): Vec[Instruction] =
    Vec[Instruction](
      Instruction.VMove64(0, InstructionSource.Constant(data)),
      Instruction.VMove64(2, InstructionSource.Constant(flag)),
      Instruction.VMove(4, InstructionSource.Constant(1L)),
      Instruction.Atomic(AtomicOperation.Add, 5, global(2), 4, 4, true, order = globalOrder),
      scaled(6, 5, 64L),
      Instruction.VBinary(
        VectorBinaryOperation.Xor32,
        7,
        InstructionSource.VectorRegister(5),
        InstructionSource.Constant(1L),
        false
      ),
      scaled(8, 7, 64L),
      Instruction.VMove64(10, InstructionSource.Constant(flag + 64L)),
      add(10, 10, 6),
      Instruction.VMove64(12, InstructionSource.Constant(flag + 64L)),
      add(12, 12, 8),
      Instruction.VMove64(16, InstructionSource.Constant(data)),
      add(16, 16, 8),
      Instruction.VMove64(18, InstructionSource.Constant(data + 128L)),
      add(18, 18, 6),
      Instruction.VMove64(24, InstructionSource.Constant(data + 128L)),
      add(24, 24, 8),
      tileLoad
    ) ++ (if (writes) Vec[Instruction](ownStore) else Vec.empty[Instruction]) ++ Vec[Instruction](
      Instruction.Store(4, global(10), 4, false, order = MemoryOrder.relaxed(MemoryScope.Device))
    ) ++ observe.fold(Vec.empty[Instruction])(coherent =>
      Vec[Instruction](Instruction.Load(
        21,
        global(12),
        4,
        false,
        LoadPlacement.Full,
        order = if (coherent) globalOrder else MemoryOrder.None
      ))
    ) ++ other.fold(Vec.empty[Instruction])(store => Vec[Instruction](if (store) otherStore else otherLoad)) ++
      Vec[Instruction](
        overwrite,
        Instruction.End
      )

  test("a store over a tile the publisher read, after a relaxed observation of its publish, reports nothing") {
    val checked = monitor()
    assertEquals(run(compaction(Some(true), false, None), 2, Some(checked)), Right(()))
    assertEquals(checked.detected, 0L, checked.reports.map(_.describe).toString)
  }

  test("a store over a tile the publisher read, after a plain load of its publish, reports a race") {
    val operations = compaction(Some(false), false, None)
    val checked    = monitor()
    assertEquals(run(operations, 2, Some(checked)), Right(()))
    val load  = operations.indexOf(tileLoad) * 4L
    val store = operations.indexOf(overwrite) * 4L
    assert(names(checked, load, store), s"no report names $load and $store: ${checked.reports.map(_.describe)}")
  }

  test("a store over a tile the publisher read, with no observation of its publish, reports a race") {
    val operations = compaction(None, false, None)
    val checked    = monitor()
    assertEquals(run(operations, 2, Some(checked)), Right(()))
    val load  = operations.indexOf(tileLoad) * 4L
    val store = operations.indexOf(overwrite) * 4L
    assert(names(checked, load, store), s"no report names $load and $store: ${checked.reports.map(_.describe)}")
  }

  test("a read of a store the publisher made, after a relaxed observation of its publish, reports a race") {
    val operations = compaction(Some(true), true, Some(false))
    val checked    = monitor()
    assertEquals(run(operations, 2, Some(checked)), Right(()))
    val store = operations.indexOf(ownStore) * 4L
    val load  = operations.indexOf(otherLoad) * 4L
    assert(names(checked, store, load), s"no report names $store and $load: ${checked.reports.map(_.describe)}")
  }

  test("a store over a store the publisher made, after a relaxed observation of its publish, reports a race") {
    val operations = compaction(Some(true), true, Some(true))
    val checked    = monitor()
    assertEquals(run(operations, 2, Some(checked)), Right(()))
    val first  = operations.indexOf(ownStore) * 4L
    val second = operations.indexOf(otherStore) * 4L
    assert(names(checked, first, second), s"no report names $first and $second: ${checked.reports.map(_.describe)}")
  }
  test("a flag released after a store wait and read by a coherent load with a wait but no invalidate reports a race") {
    val operations = published(waitStores, waitStores)
    val checked    = monitor()
    assertEquals(run(operations, 2, Some(checked)), Right(()))
    val store = operations.indexOf(dataStore) * 4L
    val load  = operations.indexOf(dataLoad) * 4L
    assert(names(checked, store, load), s"no report names $store and $load: ${checked.reports.map(_.describe)}")
  }

  test("a flag released after a store wait and acquired through a writeback invalidate orders the data") {
    val checked = monitor()
    assertEquals(
      run(published(waitStores, Vec(Instruction.CacheWritebackInvalidate(deviceCommit))), 2, Some(checked)),
      Right(())
    )
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("a flag released after a store wait and acquired through an LDS wait reports a race on the data") {
    val operations = published(waitStores, waitLds)
    val checked    = monitor()
    assertEquals(run(operations, 2, Some(checked)), Right(()))
    val store = operations.indexOf(dataStore) * 4L
    val load  = operations.indexOf(dataLoad) * 4L
    assert(names(checked, store, load), s"no report names $store and $load: ${checked.reports.map(_.describe)}")
  }

  test(
    "a relaxed flag released after a store wait and read by a coherent load with a wait but no invalidate reports a race"
  ) {
    val operations = published(waitStores, waitStores, MemoryOrder.relaxed(MemoryScope.Device))
    val checked    = monitor()
    assertEquals(run(operations, 2, Some(checked)), Right(()))
    val store = operations.indexOf(dataStore) * 4L
    val load  = operations.indexOf(dataLoad) * 4L
    assert(names(checked, store, load), s"no report names $store and $load: ${checked.reports.map(_.describe)}")
  }

  test("a flag released after a store wait and read without an acquire reports a race on the data") {
    val operations = published(waitStores, Vec.empty)
    val checked    = monitor()
    assertEquals(run(operations, 2, Some(checked)), Right(()))
    val store = operations.indexOf(dataStore) * 4L
    val load  = operations.indexOf(dataLoad) * 4L
    assert(names(checked, store, load), s"no report names $store and $load: ${checked.reports.map(_.describe)}")
  }
}
