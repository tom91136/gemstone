package net.kurobako.gemstone.isa.nvidia

import VMIR.*
import net.kurobako.gemstone.testing.*

class SchedulePointsSuite extends Suite {
  private val zero = Value.Immediate(0L)

  test("memory, mbarrier, async and tensor memory operations switch the schedule and arithmetic does not") {
    val points = Seq[Instruction](
      Instruction.Fence,
      Instruction.MBarrierInit(zero, zero),
      Instruction.MBarrierArrive(None, zero, zero, zero),
      Instruction.MBarrierTransaction(zero, zero, complete = false),
      Instruction.MBarrierInvalidate(zero),
      Instruction.AsyncBulkFill(zero, zero),
      Instruction.TensorMemoryShift(zero, pair = false),
      Instruction.TensorMemoryCommit(zero, None)
    )
    points.foreach(instruction => assert(Pipes.switchesSchedule(instruction), instruction.toString))
    assert(!Pipes.switchesSchedule(Instruction.NoOp))
    assert(!Pipes.switchesSchedule(Instruction.Return))
  }

  test("the static timing flag still counts only instructions that reach memory") {
    assert(!Pipes.reachesMemory(Instruction.Fence))
    assert(!Pipes.reachesMemory(Instruction.MBarrierInit(zero, zero)))
    assert(!Pipes.reachesMemory(Instruction.AsyncBulkFill(zero, zero)))
  }
}
