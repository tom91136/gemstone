// Generated from SPIR-V specification 2.4 and SPIRV-Tools source/operand.cpp. Regenerate with: sbt codegen
package net.kurobako.gemstone.isa.spirv

import javax.annotation.processing.Generated

@Generated(Array("sbt codegen"))
object ForwardReferences {
  enum Allowance derives CanEqual {
    case AllIds
    case IdsAfter(index: Int)
    case IdAt(index: Int)
  }

  /** Every id operand of a type-generating instruction may forward reference. */
  val types: Allowance = Allowance.AllIds

  /** By opcode number. An operand position is the grammar's operand index. */
  val byOpcode: Map[Int, Allowance] = Map(
    16 -> Allowance.AllIds,
    331 -> Allowance.AllIds,
    15 -> Allowance.AllIds,
    5 -> Allowance.AllIds,
    6 -> Allowance.AllIds,
    247 -> Allowance.AllIds,
    71 -> Allowance.AllIds,
    72 -> Allowance.AllIds,
    5127 -> Allowance.AllIds,
    332 -> Allowance.AllIds,
    5632 -> Allowance.AllIds,
    5633 -> Allowance.AllIds,
    249 -> Allowance.AllIds,
    246 -> Allowance.AllIds,
    6249 -> Allowance.AllIds,
    6250 -> Allowance.AllIds,
    6248 -> Allowance.AllIds,
    74 -> Allowance.IdsAfter(0),
    75 -> Allowance.IdsAfter(0),
    250 -> Allowance.IdsAfter(0),
    251 -> Allowance.IdsAfter(0),
    57 -> Allowance.IdAt(2),
    5600 -> Allowance.IdAt(2),
    245 -> Allowance.IdsAfter(1),
    292 -> Allowance.IdAt(8),
    293 -> Allowance.IdAt(3),
    294 -> Allowance.IdAt(3),
    295 -> Allowance.IdAt(2),
    296 -> Allowance.IdAt(2),
    5369 -> Allowance.IdAt(3),
    5366 -> Allowance.IdAt(4),
    5367 -> Allowance.IdsAfter(6),
    4182 -> Allowance.IdAt(0)
  )
}
