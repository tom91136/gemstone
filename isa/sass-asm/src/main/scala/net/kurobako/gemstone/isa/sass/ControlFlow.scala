package net.kurobako.gemstone.isa.sass

import net.kurobako.gemstone.collection.*

/** Instruction classes shared by the control-flow analyses, the assembler and lowering. */
private object ControlFlow {

  /** Instructions whose form leaves straight-line execution. */
  def leaves(instruction: Instruction): Boolean = instruction.form match {
    case _: Form.Bra | _: Form.Brx | _: Form.Brxu | _: Form.Call | _: Form.Cal |
        _: Form.Jmp | _: Form.Jmx | _: Form.Ret | _: Form.Exit | _: Form.Bssy |
        _: Form.Bsync | _: Form.Ssy | _: Form.Pbk | _: Form.Pcnt | _: Form.Sync |
        _: Form.Pret | _: Form.Brk | _: Form.Cont | _: Form.Bpt | _: Form.Kill |
        _: Form.Yield => true
    case _ => false
  }

  /** Instructions that leave straight-line execution, including the legacy `.S` synchronisation suffix. */
  def transfers(instruction: Instruction): Boolean =
    leaves(instruction) || instruction.modifiers.contains(Instruction.Modifier.S)

  /** Instructions whose final operand is a code address. */
  def directTarget(instruction: Instruction): Boolean = instruction.form match {
    case _: Form.Bra | _: Form.Cal | _: Form.Call | _: Form.Jcal | _: Form.Jmp |
        _: Form.Bssy | _: Form.Ssy | _: Form.Pbk | _: Form.Pcnt | _: Form.Pret =>
      true
    case _ => false
  }

  def never(instruction: Instruction): Boolean =
    instruction.guard.exists(guard => OperandQueries.isNeverPredicate(guard.predicate))

  /** Branches, returns, exits, kills and traps that never continue at the following instruction. A condition code makes
    * a branch conditional and a breakpoint without `TRAP` resumes; control-stack transfers are classified separately.
    */
  def terminates(instruction: Instruction): Boolean = instruction.guard.isEmpty &&
    (instruction.form match {
      case _: Form.Bra =>
        !instruction.modifiers.contains(Instruction.Modifier.`CC`) && instruction.operands.size == 1
      case _: Form.Jmp | _: Form.Exit | _: Form.Ret | _: Form.Kill | _: Form.Brx |
          _: Form.Brxu | _: Form.Jmx => true
      case _: Form.Bpt => instruction.modifiers == Vec(Instruction.Modifier.TRAP)
      case _           => false
    })

  /** The instructions that may follow the one at `index` of a Volta or later function, or `None` for a transfer whose
    * destinations the instruction does not give. `target` is where its final operand points.
    */
  def successors(instruction: Instruction, index: Int, target: => Option[Int]): Option[Vec[Int]] = {
    val next              = Vec(index + 1)
    def resumes: Vec[Int] = if (terminates(instruction)) Vec.empty[Int] else next
    if (never(instruction)) Some(next)
    else instruction.form match {
      case _: Form.Bra | _: Form.Jmp                    => target.map(t => Vec(t) ++ resumes)
      case _: Form.Exit | _: Form.Kill                  => Some(resumes)
      case _: Form.Bssy | _: Form.Bsync | _: Form.Yield => Some(next)
      case _ if leaves(instruction)                     => None
      case _                                            => Some(next)
    }
  }
}
