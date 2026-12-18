package net.kurobako.gemstone.isa.spirv

import cats.data.Chain
import net.kurobako.gemstone.binary.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import scala.annotation.tailrec

private object OperandDecoder {
  case class DecodedOperands(fields: Vec[Vec[Operand]]) {
    def required(index: Int): Operand         = fields(index).head
    def optional(index: Int): Option[Operand] = fields(index).headOption
    def repeated(index: Int): Vec[Operand]    = fields(index)
  }

  /** The operands of an instruction do not match the grammar. Only allocated on failure, so a successful walk costs
    * nothing.
    */
  final class Invalid(val error: InstructionDecodeError) extends RuntimeException(error.message.raw)

  /** Visits every nested kind of the operand of `kind` at `words(offset)`, in decoding order, and returns the offset
    * after it. `position` is the operand's index in the instruction. Decoding and the grammar checks share this walk,
    * so the two cannot drift.
    */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  def walk(
      kind: OperandKind,
      words: Vec[Word],
      offset: Int,
      position: Int,
      selector: Word,
      opcode: NonEmpty[String],
      kinds: Map[OperandKind, OperandKindInfo],
      widths: Map[Word, Int]
  )(visit: (OperandKind, Vec[Word], Int, Int) => Unit): Int = {
    if (offset >= words.size)
      throw Invalid(InstructionDecodeError.InvalidOperandCount(opcode, s"missing $kind at word $offset"))
    visit(kind, words, offset, position)
    if (kind == OperandKind.LiteralString) stringEnd(opcode, words, offset)
    else if (kind == OperandKind.LiteralContextDependentNumber) words.size
    else if (kind == OperandKind.PairLiteralIntegerIdRef) {
      widths.get(selector) match {
        case None        => throw Invalid(InstructionDecodeError.UnknownSelectorWidth(opcode, selector.raw))
        case Some(width) =>
          var index     = offset
          var remaining = (width + 31) / 32
          while (remaining > 0) {
            visit(OperandKind.LiteralInteger, words, index, position)
            index += 1
            remaining -= 1
          }
          if (index >= words.size)
            throw Invalid(InstructionDecodeError.InvalidOperandCount(opcode, s"missing IdRef at word $index"))
          visit(OperandKind.IdRef, words, index, position)
          index + 1
      }
    } else if (kind.category == OperandKind.Category.Composite)
      kind.components.foldLeft(offset)((index, component) =>
        walk(component, words, index, position, selector, opcode, kinds, widths)(visit)
      )
    else
      kinds.get(kind) match {
        case Some(info) if info.kind.category == OperandKind.Category.ValueEnum =>
          val value = words(offset).toUnsigned.toLong
          ExtensionEnumerants.find(info, value) match {
            case None            => throw Invalid(InstructionDecodeError.InvalidEnumerant(info.kind, value))
            case Some(enumerant) =>
              enumerant.parameterKinds.foldLeft(offset + 1)((index, parameter) =>
                walk(parameter, words, index, position, selector, opcode, kinds, widths)(visit)
              )
          }
        case Some(info) if info.kind.category == OperandKind.Category.BitEnum =>
          val value       = words(offset).toUnsigned.toLong
          val allowedMask = ExtensionEnumerants.of(info).foldLeft(0L)(_ | _.value)
          if ((value & ~allowedMask) != 0L) throw Invalid(InstructionDecodeError.InvalidEnumerant(info.kind, value))
          ExtensionEnumerants.selected(info, value).flatMap(_.parameterKinds).foldLeft(offset + 1)((index, parameter) =>
            walk(parameter, words, index, position, selector, opcode, kinds, widths)(visit)
          )
        case _ => offset + 1
      }
  }

  /** Walks every operand of `instruction` as the grammar nests it, swallowing an operand that does not decode: the
    * checks that use this report what they can, and decoding reports the error.
    */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  def walkOperands(
      instruction: Instruction,
      facts: ModuleFacts
  )(visit: (OperandKind, Vec[Word], Int, Int) => Unit): Unit = {
    val operands = instruction.operands
    val selector = if (operands.isEmpty) Word(0) else operands.head.words.head
    var position = 0
    while (position < operands.length) {
      val operand = operands(position)
      try {
        val _ = walk(
          operand.kind,
          operand.words,
          0,
          position,
          selector,
          instruction.opcode,
          Instruction.operandKinds,
          facts.widths
        )(visit)
      } catch {
        case _: Invalid =>
      }
      position += 1
    }
  }

  /** The operands after the opcode of an extended instruction are typed by its set's grammar, not the core one. */
  def extendedInstructionOperand(instruction: Instruction, position: Int): Boolean = {
    val opcode = instruction.opcodeNumber.toInt
    (opcode == Instruction.Definition.ExtInst.opcodeNumber.toInt ||
      opcode == Instruction.Definition.ExtInstWithForwardRefsKHR.opcodeNumber.toInt) && position > 3
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def stringEnd(opcode: NonEmpty[String], words: Vec[Word], offset: Int): Int = {
    var index = offset
    var end   = -1
    while (index < words.size && end < 0) {
      val word = words(index).toUnsigned.toLong
      if ((0 until 4).exists(byte => ((word >>> (byte * 8)) & 0xffL) == 0L)) end = index + 1
      index += 1
    }
    if (end < 0) throw Invalid(InstructionDecodeError.UnterminatedString(opcode)) else end
  }

  def decode(
      opcode: NonEmpty[String],
      words: Vec[Word],
      shapes: Vec[OperandShape],
      kinds: Map[OperandKind, OperandKindInfo],
      widths: Map[Word, Int]
  ): Either[InstructionDecodeError, DecodedOperands] =
    Reader(opcode, words, kinds, widths).decodeShapes(shapes, index = 0, offset = 0, Chain.empty)
      .map(fields => DecodedOperands(Vec.from(fields.toVector.view)))

  /** Decodes the operands of one instruction from its `words`. */
  private class Reader(
      opcode: NonEmpty[String],
      words: Vec[Word],
      kinds: Map[OperandKind, OperandKindInfo],
      widths: Map[Word, Int]
  ) {
    def decodeShapes(
        shapes: Vec[OperandShape],
        index: Int,
        offset: Int,
        fields: Chain[Vec[Operand]]
    ): Either[InstructionDecodeError, Chain[Vec[Operand]]] =
      if (index >= shapes.size) {
        if (offset == words.size) Right(fields)
        else Left(InstructionDecodeError.InvalidOperandCount(
          opcode,
          s"${words.size - offset} trailing words"
        ))
      } else {
        val shape  = shapes(index)
        def single = decodeOne(shape.kind, offset).flatMap { case (operand, next) =>
          decodeShapes(shapes, index + 1, next, fields.append(Vec(operand)))
        }
        shape.quantifier match {
          case OperandQuantifier.One      => single
          case OperandQuantifier.Optional =>
            if (offset == words.size) decodeShapes(shapes, index + 1, offset, fields.append(Vec.empty))
            else single
          case OperandQuantifier.Repeated =>
            decodeRepeated(shape.kind, offset, Chain.empty).flatMap { case (operands, next) =>
              decodeShapes(shapes, index + 1, next, fields.append(Vec.from(operands.toVector.view)))
            }
        }
      }

    @tailrec
    private def decodeRepeated(
        kind: OperandKind,
        offset: Int,
        operands: Chain[Operand]
    ): Either[InstructionDecodeError, (Chain[Operand], Int)] =
      if (offset >= words.size) Right(operands -> offset)
      else
        decodeOne(kind, offset) match {
          case Left(error)            => Left(error)
          case Right((operand, next)) => decodeRepeated(kind, next, operands.append(operand))
        }

    private def decodeOne(kind: OperandKind, offset: Int): Either[InstructionDecodeError, (Operand, Int)] =
      try {
        val end = OperandDecoder.walk(
          kind,
          words,
          offset,
          0,
          if (words.isEmpty) Word(0) else words(0),
          opcode,
          kinds,
          widths
        )((_, _, _, _) => ())
        Right(Operand(kind, words.slice(offset, end).unsafe) -> end)
      } catch {
        case invalid: Invalid => Left(invalid.error)
      }
  }
}
