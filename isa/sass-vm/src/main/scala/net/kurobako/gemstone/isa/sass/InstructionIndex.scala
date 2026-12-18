package net.kurobako.gemstone.isa.sass

import net.kurobako.gemstone.collection.*

private object InstructionIndex {
  def of(instructions: Vec[DecodedInstruction]): Map[Int, Int] =
    instructions.zipWithIndex.map((instruction, index) => instruction.address.raw -> index).toMap
}
