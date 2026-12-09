package net.kurobako.gemstone.isa.spirv

import net.kurobako.gemstone.constraint.*

/** An operand of the instruction at `instruction` in its module that breaks the rule `rule`. */
case class OperandViolation(
    instruction: Int,
    opcode: String,
    operand: String,
    index: Int,
    detail: String,
    rule: String,
    citation: String
) {
  def message: NonEmpty[String] =
    s"instruction $instruction $opcode $operand must be $detail [$rule, $citation]"
}
