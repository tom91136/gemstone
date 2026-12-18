package net.kurobako.gemstone.isa.sass

import net.kurobako.gemstone.collection.*

private object InstructionIndex {
  def of(instructions: Vec[DecodedInstruction]): Map[Int, Int] = indexed(instructions.map(_.address.raw))

  def indexed[A](values: Vec[A]): Map[A, Int] = values.zipWithIndex.toMap
}
