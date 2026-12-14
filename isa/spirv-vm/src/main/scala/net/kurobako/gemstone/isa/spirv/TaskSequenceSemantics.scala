package net.kurobako.gemstone.isa.spirv

import net.kurobako.gemstone.semantics.render.*

private object TaskSequenceSemantics {

  inline def taskSequence[V, D, F[_]](inline machine: SPIRVMachine[V, D, F])(instruction: Instruction): F[Unit] =
    machine.taskSequence(instruction)

  def render(instruction: Instruction, machine: SPIRVMachineRender): Option[Term.Steps] =
    Option.when(TaskSequenceOps.executes(instruction))(taskSequence(machine)(instruction))
}
