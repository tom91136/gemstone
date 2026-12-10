package net.kurobako.gemstone.isa.nvidia

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*
import net.kurobako.gemstone.vm.*
import programs.*
import scala.collection.mutable

class VMStateSuite extends Suite {
  import ConditionCodeReads.*

  test("lane registers and predicates grow on demand and distinguish undefined predicates") {
    val lane = VMLane(0, 0)
    assertEquals(lane.register(r(6143)), 0L)
    lane.setRegister(r(6143), 42L)
    lane.setRegister(r(0), 7L)
    assertEquals(lane.register(r(6143)), 42L)
    assertEquals(lane.register(r(0)), 7L)
    assertEquals(lane.register(r(6142)), 0L)
    for (index <- Vec(0, 63, 64, 127, 1023)) {
      assertEquals(lane.predicate(p(index)), None)
      lane.setPredicate(p(index), index % 2 == 0)
      assertEquals(lane.predicate(p(index)), Some(index % 2 == 0))
    }
    lane.setPredicate(p(64), value = true)
    assertEquals(lane.predicate(p(64)), Some(true))
    assertEquals(lane.predicate(p(65)), None)
    lane.clear()
    assertEquals(lane.register(r(6143)), 0L)
    assertEquals(lane.predicate(p(64)), None)
  }

  test("a reused lane holds no register written above a smaller routine's count") {
    val pool   = VMFramePool(1)
    val larger = VMIR.Routine("larger", VMIR.ExecutableProgram(Vec.empty), 16, 0)
    val first  = pool.acquire(larger)
    first(0).setRegister(r(12), 7L)
    pool.release(first)
    val smaller = pool.acquire(VMIR.Routine("smaller", VMIR.ExecutableProgram(Vec.empty), 4, 0))
    smaller(0).setRegister(r(10), 5L)
    pool.release(smaller)
    val again = pool.acquire(larger)
    assertEquals(again(0).register(r(10)), 0L)
    assertEquals(again(0).register(r(12)), 0L)
  }

  test("a program counter outside the routine faults") {
    for ((instruction, pc) <- Vec(VMIR.Instruction.Branch(VMIR.Pc(2)) -> 2, VMIR.Instruction.Fence -> 1))
      assertEquals(
        execute(Vec(instruction), RegionMemory()),
        Left(Fault.Backend(s"program counter $pc is outside a 1-instruction program")),
        clues(instruction)
      )
  }

  test("parameter byte storage preserves overlap, growth, zero fill and clearing") {
    val lane      = VMLane(0, 0)
    val parameter = VMIR.Parameter(0)
    lane.writeParameter(parameter, 4, 32, 0x44332211L)
    assertEquals(lane.readParameter(parameter, 0, 8), 0x4433221100000000L)
    lane.writeParameter(parameter, 6, 32, 0x88776655L)
    assertEquals(lane.readParameter(parameter, 4, 8), 0x887766552211L)
    lane.writeParameter(parameter, 5, 16, 0xbbaaL)
    assertEquals(lane.readParameter(parameter, 4, 8), 0x887766bbaa11L)
    assertEquals(lane.readParameter(parameter, 16, 8), 0L)
    assertEquals(lane.readParameter(VMIR.Parameter(1), 0, 8), 0L)
    val _ = intercept[ArithmeticException](lane.writeParameter(parameter, Int.MaxValue, 64, 1L))
    lane.clear()
    assertEquals(lane.readParameter(parameter, 4, 8), 0L)
  }

  test("workgroup reset clears shared, local, convergence and lane state") {
    val workgroup = VMWorkgroup(1024)
    val pool      = VMFramePool(1024)
    val used      = pool.acquire(emptyRoutine)
    val last      = WorkgroupLane.fromIndex(1023)
    used(last).setRegister(r(0), 42L)
    used(last).setPredicate(p(0), value = true)
    used(last).writeParameter(VMIR.Parameter(0), 0, 32, 7L)
    used(last).conditionCodes.write(VMConditionCodes.Flag.Zero, Some(true))
    used(last).carry = true
    used(last).returnStack.push(19L)
    workgroup.writeLocal(last, 0L, 32, 11L)
    workgroup.writeShared(VMAddressSpace.SharedBase, 32, 13L)
    val token = workgroup.createConvergence(992, 1L)
    workgroup.reset()
    pool.reset()
    val lanes = pool.acquire(emptyRoutine)
    for (lane <- Vec[WorkgroupLane](0, 1023)) {
      assertEquals(lanes(lane).register(r(0)), 0L)
      assertEquals(lanes(lane).predicate(p(0)), None)
      assertEquals(lanes(lane).readParameter(VMIR.Parameter(0), 0, 4), 0L)
      assertEquals(lanes(lane).conditionCodes.read(VMConditionCodes.Flag.Zero), None)
      assert(!lanes(lane).carry)
      assert(!lanes(lane).returnStack.nonEmpty)
      assertEquals(workgroup.readLocal(lane, 0L, 32), 0L)
    }
    assertEquals(workgroup.readShared(VMAddressSpace.SharedBase, 32), 0L)
    assertEquals(workgroup.convergenceMask(992, token), 0L)
  }

  test("a yield clears its lane from the live convergence masks of its warp only") {
    val workgroup = VMWorkgroup(1024)
    val token     = workgroup.createConvergence(992, 0b11L)
    val other     = workgroup.createConvergence(0, 0b11L)
    workgroup.yieldLanes(VMLaneMask.ofWarp(992, 0b01L))
    assertEquals(workgroup.convergenceMask(992, token), 0b10L)
    assertEquals(workgroup.convergenceMask(0, other), 0b11L)
  }

  test("sparse shared and per-lane local addresses retain all address bits") {
    val workgroup = VMWorkgroup(2)
    val addresses = Vec(0L, 1L << 32, Long.MinValue)
    addresses.zipWithIndex.foreach { (address, index) =>
      workgroup.writeShared(address, 64, 11L + index)
      workgroup.writeLocal(0, address, 64, 21L + index)
      workgroup.writeLocal(1, address, 64, 31L + index)
    }
    addresses.zipWithIndex.foreach { (address, index) =>
      assertEquals(workgroup.readShared(address, 64), 11L + index)
      assertEquals(workgroup.readLocal(0, address, 64), 21L + index)
      assertEquals(workgroup.readLocal(1, address, 64), 31L + index)
    }
  }

  test("a bulk shared write forgets the mbarriers it covers and keeps the others") {
    val workgroup = VMWorkgroup(1)
    val base      = VMAddressSpace.SharedBase
    for (offset <- Vec(0L, 8L, 16L, 24L, 32L, 40L)) workgroup.mbarriers(base + offset) = MBarrier.create(1L).value
    workgroup.writeSharedBytes(base + 12L, Array.fill[Byte](24)(1), 0, 21)
    assert(workgroup.mbarriers.contains(base))
    assert(!workgroup.mbarriers.contains(base + 8L))
    assert(!workgroup.mbarriers.contains(base + 16L))
    assert(!workgroup.mbarriers.contains(base + 24L))
    assert(!workgroup.mbarriers.contains(base + 32L))
    assert(workgroup.mbarriers.contains(base + 40L))
    assertEquals(workgroup.readShared(base + 12L, 32), 0x01010101L)
    assertEquals(workgroup.readShared(base + 33L, 8), 0L)
  }

  test("an empty bulk shared write forgets no mbarrier") {
    val workgroup = VMWorkgroup(1)
    val base      = VMAddressSpace.SharedBase
    workgroup.mbarriers(base) = MBarrier.create(1L).value
    workgroup.writeSharedBytes(base + 3L, Array.emptyByteArray, 0, 0)
    assert(workgroup.mbarriers.contains(base))
  }

  test("a copy completes an mbarrier whose stored initial state is not yet materialised") {
    val workgroup = VMWorkgroup(1)
    val barrier   = VMAddressSpace.SharedBase + 16L
    workgroup.writeShared(barrier, 64, MBarrier.create(1L).value.state)
    assertEquals(VMAsync.complete(workgroup, barrier, 112L), Right(()))
    assert(workgroup.mbarriers(barrier).arrive(count = 1L, expectedBytes = 112L).isRight)
    assert(workgroup.mbarriers(barrier).complete(0L))
  }

  test("shared reads and writes reach the cluster rank an address names") {
    val first  = VMWorkgroup(1)
    val second = VMWorkgroup(1)
    val shared = Array[VMWorkgroup | Null](first, second)
    first.cluster = shared
    second.cluster = shared
    second.clusterRank = 1
    val remote = VMAddressSpace.clusterAddress(VMAddressSpace.SharedBase + 0x20L, 1)
    first.writeShared(remote, 32, 0x55L)
    assertEquals(second.readShared(VMAddressSpace.SharedBase + 0x20L, 32), 0x55L)
    assertEquals(first.readShared(remote, 32), 0x55L)
    assertEquals(first.readShared(VMAddressSpace.SharedBase + 0x20L, 32), 0L)
    val outside = VMAddressSpace.clusterAddress(VMAddressSpace.SharedBase, 5)
    first.writeShared(outside, 32, 1L)
    assertEquals(first.readShared(outside, 32), 0L)
    assertEquals(Option(first.sharedOwner(outside)), None)
  }

  test("an invalid memory write prevents staged register writes from committing") {
    val workgroup = VMWorkgroup(1)
    val lanes     = frame(1)
    val effects   = VMWriteBuffer()
    val memory    = RegionMemory(AllocationId(1) -> 4)
    effects.stageRegister(0, r(0), 42L)
    effects.stageMemory(0, GuestAddress(RegionMemory.Base + 4L), 32, 7L)
    assert(effects.commit(lanes, workgroup, DeviceHeap(memory), VMIR.Pc.Entry).isLeft)
    assertEquals(lanes(0).register(r(0)), 0L)
    assertEquals(effects.commit(lanes, workgroup, DeviceHeap(memory), VMIR.Pc.Entry), Right(()))
  }

  test("the reusable effect buffer grows and preserves write order for the highest lane") {
    val workgroup = VMWorkgroup(1024)
    val lanes     = frame(1024)
    val effects   = VMWriteBuffer()
    val memory    = RegionMemory()
    (0 until 129).foreach(value => effects.stageRegister(1023, r(0), value.toLong))
    assertEquals(effects.commit(lanes, workgroup, DeviceHeap(memory), VMIR.Pc.Entry), Right(()))
    assertEquals(lanes(1023).register(r(0)), 128L)
    assertEquals(lanes(0).register(r(0)), 0L)
    effects.stageRegister(1023, r(0), 200L)
    effects.clear()
    assertEquals(effects.commit(lanes, workgroup, DeviceHeap(memory), VMIR.Pc.Entry), Right(()))
    assertEquals(lanes(1023).register(r(0)), 128L)
  }

  test("condition state is per lane and staged writes distinguish carry kinds") {
    val workgroup = VMWorkgroup(2)
    val lanes     = frame(2)
    val effects   = VMWriteBuffer()
    effects.stage(VMWrite.ConditionFlag(0, VMConditionCodes.Flag.Carry, Some(true)))
    effects.stage(VMWrite.AddThreeCarry(0, Some(2)))
    effects.stage(VMWrite.ConditionFlag(1, VMConditionCodes.Flag.Carry, Some(false)))
    assertEquals(effects.commit(lanes, workgroup, DeviceHeap(RegionMemory()), VMIR.Pc.Entry), Right(()))
    assertEquals(lanes(1).conditionCodes.read(VMConditionCodes.Flag.Carry), Some(false))
    assertEquals(lanes(0).conditionCodes.readThreeInputCarry, Some(2))
    assertEquals(lanes(0).conditionCodes.read(VMConditionCodes.Flag.Carry), None)
    assertEquals(lanes(1).conditionCodes.readThreeInputCarry, None)
  }

  test("workgroups that check nothing strictly share one empty local shadow array") {
    assert(VMWorkgroup(4).localInit eq VMWorkgroup(8).localInit)
  }

  test("a frame tracks defined registers only when it checks strictly") {
    val pool                      = VMFramePool(1)
    val plain                     = pool.acquire(emptyRoutine)
    val before                    = VMStrictLane.created
    val checker: VMLane.Undefined = (_, _) => ()
    plain(0).setRegister(r(0), 1L)
    assertEquals(plain(0).register(r(0)), 1L)
    assertEquals(VMStrictLane.created, before, "a lane of a frame that checks nothing kept defined bits")
    val checked = pool.acquire(emptyRoutine, checking = checker)
    checked(0).setRegister(r(0), 2L)
    assertEquals(checked(0).register(r(0)), 2L)
    assert(VMStrictLane.created > before, "a strict frame kept no defined bits")
    pool.release(plain)
    pool.release(checked)
  }

  test("a strict lane reports the lane and register of an unwritten read and forgets it when released") {
    val seen                      = mutable.ArrayBuffer.empty[(WorkgroupLane, VMIR.Register)]
    val checker: VMLane.Undefined = (lane, register) => seen += ((lane, register))
    val pool                      = VMFramePool(4)
    val lane                      = WorkgroupLane.fromIndex(2)
    val lanes                     = pool.acquire(emptyRoutine, checking = checker)
    val _                         = lanes(lane).register(r(7))
    assertEquals(seen.toVector, Vector((lane, r(7))))
    lanes(lane).setRegister(r(7), 9L)
    val _ = lanes(lane).register(r(7))
    assertEquals(seen.size, 1)
    pool.release(lanes)
    val again = pool.acquire(emptyRoutine, checking = checker)
    val _     = again(lane).register(r(7))
    assertEquals(seen.size, 2, "a reused lane kept a defined bit from its last frame")
    pool.release(again)
  }
}
