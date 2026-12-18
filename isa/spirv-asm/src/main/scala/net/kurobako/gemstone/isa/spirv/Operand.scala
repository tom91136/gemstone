package net.kurobako.gemstone.isa.spirv

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*

object Operand {
  // Generated Id and single-word literal operands are non-empty by construction.
  def id(operand: Operand): Int        = operand.words.head.raw
  def unsigned(operand: Operand): Long = operand.words.head.toUnsigned.toLong

  /** The result type id of `instruction`, or 0 when it declares none. */
  def resultType(instruction: Instruction): Int = first(instruction, OperandKind.IdResultType)

  /** The result id of `instruction`, or 0 when it declares none. */
  def result(instruction: Instruction): Int = first(instruction, OperandKind.IdResult)

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def first(instruction: Instruction, kind: OperandKind): Int = {
    val operands = instruction.operands
    var index    = 0
    var found    = 0
    while (index < operands.length && found == 0) {
      val operand = operands(index)
      if (operand.kind == kind) found = id(operand)
      index += 1
    }
    found
  }
}

case class Operand(kind: OperandKind, words: NonEmpty[Vec[Word]]) {
  def singleWord: Either[NonEmpty[String], Word] =
    Either.cond(words.length == 1, words.head, s"$kind contains ${words.length} words")
}
