package net.kurobako.gemstone.isa.spirv

import VMInvocation.*
import VMMemory.*
import net.kurobako.gemstone.vm.*

private object WorkGraphLowering {

  def lower: PartialFunction[Instruction, Op] = {
    case instruction if WorkGraphSemantics.transfers(instruction) => WorkGraphOp(instruction)
  }

  private class WorkGraphOp(instruction: Instruction) extends Op {
    def run(execution: InvocationState, memory: MemoryState): AddressSpace.ReadResult[Unit] =
      WorkGraphSemantics.run(InvocationMachine(execution))(instruction)
  }
}
