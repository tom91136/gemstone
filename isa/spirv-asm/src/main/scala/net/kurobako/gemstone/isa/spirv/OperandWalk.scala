package net.kurobako.gemstone.isa.spirv

import net.kurobako.gemstone.collection.*

/** Walks the operand tree of an instruction as the decoder reads it: a top-level operand, then the components of
  * composite kinds and the parameters of the enumerants it selects.
  */
private[spirv] object OperandWalk {

  /** Visits every kind at `words(offset)`, where `position` is the top-level operand index. */
  type Visit = (kind: OperandKind, words: Vec[Word], offset: Int, position: Int) => Unit

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  def instruction(instruction: Instruction)(visit: Visit): Unit = {
    val operands = instruction.operands
    var position = 0
    while (position < operands.length) {
      val operand = operands(position)
      val _       = walkKind(operand.kind, operand.words, 0, position, visit)
      position += 1
    }
  }

  private def walkKind(
      kind: OperandKind,
      words: Vec[Word],
      offset: Int,
      position: Int,
      visit: Visit
  ): Int = {
    visit(kind, words, offset, position)
    if (offset >= words.length) words.length
    else if (kind.category == OperandKind.Category.Id) offset + 1
    else
      kind match {
        case OperandKind.LiteralString                 => stringEnd(words, offset)
        case OperandKind.LiteralContextDependentNumber => words.length
        case OperandKind.PairLiteralIntegerIdRef       =>
          if (words.length > offset) visit(OperandKind.IdRef, words, words.length - 1, position)
          words.length
        case _ if kind.category == OperandKind.Category.Composite =>
          kind.components.foldLeft(offset)((next, component) =>
            walkKind(component, words, next, position, visit)
          )
        case _ =>
          Instruction.operandKinds.get(kind) match {
            case None       => words.length
            case Some(info) =>
              val value    = words(offset).toUnsigned.toLong
              val selected =
                if (kind.category == OperandKind.Category.ValueEnum) info.enumerants.filter(_.value == value)
                else ExtensionEnumerants.selected(info, value)
              selected.flatMap(_.parameterKinds).foldLeft(offset + 1)((next, parameter) =>
                walkKind(parameter, words, next, position, visit)
              )
          }
      }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def stringEnd(words: Vec[Word], offset: Int): Int = {
    var index = offset
    var end   = -1
    while (index < words.length && end < 0) {
      val word = words(index).toUnsigned.toLong
      if ((0 until 4).exists(byte => ((word >>> (byte * 8)) & 0xffL) == 0L)) end = index + 1
      index += 1
    }
    if (end < 0) words.length else end
  }
}
