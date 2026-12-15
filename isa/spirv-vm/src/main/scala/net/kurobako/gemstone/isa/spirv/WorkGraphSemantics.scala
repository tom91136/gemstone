package net.kurobako.gemstone.isa.spirv

import net.kurobako.gemstone.semantics.render.*

private object WorkGraphSemantics {

  private val opcodes = Set(
    "OpAllocateNodePayloadsAMDX",
    "OpEnqueueNodePayloadsAMDX",
    "OpNodePayloadArrayLengthAMDX",
    "OpIsNodePayloadValidAMDX",
    "OpFinishWritingNodePayloadAMDX"
  )

  def transfers(instruction: Instruction): Boolean = opcodes(instruction.opcode.raw)

  inline def run[V, D, F[_]](inline machine: SPIRVMachine[V, D, F])(instruction: Instruction): F[Unit] =
    machine.workGraph(instruction)

  def render(instruction: Instruction, machine: SPIRVMachineRender): Option[Term.Steps] =
    Option.when(transfers(instruction))(run(machine)(instruction))
}
