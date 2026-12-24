package net.kurobako.gemstone.isa.sass

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.collection.Vec.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.flow.*

object SASSControlFlowGraph {
  def of(sm: Int >= 35, function: DecodedFunction): ControlFlowGraph = {
    val instructions                      = function.instructions
    val successors: Vec[Option[Vec[Int]]] = Generation.of(sm) match {
      case Generation.Modern                      => modern(instructions)
      case Generation.Kepler | Generation.Maxwell =>
        val legacy = LegacyFlowGraph(instructions)
        instructions.indices.toVec.map(legacy.successors(_))
    }
    ControlFlowGraph(successors, 0)
  }

  private def modern(instructions: Vec[DecodedInstruction]): Vec[Option[Vec[Int]]] = {
    val indices = InstructionIndex.of(instructions)
    instructions.indices.toVec.map { index =>
      val instruction = instructions(index)
      ControlFlow.successors(
        instruction.operation,
        index,
        instruction.operands.lastOption.flatMap(OperandQueries.integer)
          .filter(_.isValidInt).flatMap(value => indices.get(value.toInt))
      )
    }
  }
}
