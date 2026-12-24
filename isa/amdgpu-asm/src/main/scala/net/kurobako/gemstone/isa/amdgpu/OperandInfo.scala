package net.kurobako.gemstone.isa.amdgpu

import net.kurobako.gemstone.constraint.*

/** The element of an operand the ISA documents read as floating point. */
enum OperandFloat derives CanEqual {
  case F16, BF16, F32, F64
}

case class OperandInfo(
    field: Option[EncodingField],
    kind: OperandKind,
    implicitOperand: Boolean,
    bits: Int >= 0,
    output: Boolean = false,
    float: Option[OperandFloat] = None
)
