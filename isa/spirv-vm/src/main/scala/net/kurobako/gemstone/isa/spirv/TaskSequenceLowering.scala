package net.kurobako.gemstone.isa.spirv

import VMInvocation.*
import VMMemory.*
import net.kurobako.gemstone.vm.*

private object TaskSequenceLowering {

  def lower: PartialFunction[Instruction, Op] = {
    case instruction if TaskSequenceOps.executes(instruction) => TaskSequenceOp(instruction)
  }

  private class TaskSequenceOp(instruction: Instruction) extends Op {
    def run(execution: InvocationState, memory: MemoryState): AddressSpace.ReadResult[Unit] =
      TaskSequenceOps.execute(execution, instruction)
  }
}
