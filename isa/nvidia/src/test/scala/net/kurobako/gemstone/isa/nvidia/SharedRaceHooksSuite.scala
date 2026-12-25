package net.kurobako.gemstone.isa.nvidia

import VMExecution.*
import VMIR.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.semantics.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.*
import net.kurobako.gemstone.vm.LaunchGeometry.*
import programs.*

class SharedRaceHooksSuite extends Suite {
  private inline val lanes = 64

  private class Fixture {
    val monitor: RaceMonitor     = RaceMonitor(_ => Right(()))
    val shadow: SharedRaceShadow = SharedRaceShadow(monitor, "k", Coordinates(0, 0, 0), 4096, 32, 64)
    val workgroup: VMWorkgroup   = VMWorkgroup(lanes)
    val context: VMContext       = VMContext(
      kernel(Vec(Instruction.NoOp)),
      LaunchGeometry.forLaunch(Dimensions(lanes, 1, 1), Dimensions.One).toOption.get,
      Coordinates(0, 0, 0),
      workgroup,
      VMDevice(
        DeviceHeap(RegionMemory(AllocationId(1) -> 64)),
        TaskControl(),
        Workgroups.Sequential,
        handler = _ => Right(())
      ),
      0,
      VMWriteBuffer(16),
      VMFrame(emptyRoutine, programs.frame(lanes), 0L, 0L, None, VMLaneMask.all(lanes)),
      (_, _, _, _, _) => Right(()),
      races = shadow
    )
    context.active = VMLaneMask.all(lanes)
    val ops: VMMachineOps = VMMachineOps(context)

    def store(thread: Int, offset: Long): Unit =
      assertEquals(
        ops.storeBytes(lane(thread), Space.Shared, VMAddressSpace.SharedBase + offset, Array.ofDim[Byte](4), "write")(
          Right(())
        ),
        Right(())
      )

    def chunk(thread: Int, offset: Long): Unit =
      assertEquals(ops.loadChunk(lane(thread), workgroup, offset, Matrix.Packing.Bytes)(_ => Right(())), Right(()))
  }

  private def lane(index: Int): WorkgroupLane = WorkgroupLane.fromIndex(index)

  test("a tensor memory chunk load reports a race with another warp's store to the chunk") {
    val f = Fixture()
    f.store(40, 0x44L)
    f.chunk(0, 0x40L)
    assertEquals(f.monitor.detected, 1L)
    assertEquals(f.monitor.reports.head.offset, 0x44L)
  }

  test("a tensor memory chunk load after a barrier reports nothing") {
    val f = Fixture()
    f.store(40, 0x44L)
    f.shadow.barrier()
    f.chunk(0, 0x40L)
    assertEquals(f.monitor.detected, 0L)
  }
}
