package net.kurobako.gemstone.isa.sass.asm

import cats.syntax.all.*
import net.kurobako.gemstone.collection.Vec.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.sass.*
import net.kurobako.gemstone.isa.sass.asm.*
import scala.util.Try

/** Canonical text for the structured SASS operand model. */
object OperandPrinter {
  def print(operand: Operand): Either[String, String] =
    render(operand).flatMap { text =>
      OperandParser.parse(text).flatMap { parsed =>
        Either.cond(roundTrips(operand, parsed), text, s"operand has no lossless SASS spelling: $operand")
      }
    }

  private def render(operand: Operand): Either[String, String] = operand match {
    case Operand.Register(bank, index) =>
      if (bank == RegisterBank.R && index == 255) Right("RZ")
      else if (bank == RegisterBank.UR && index == 255) Right("URZ")
      else if (RegisterBank.capacity(bank).nonEmpty || identifier(bank.spelling)) Right(s"${bank.spelling}$index")
      else Left(s"unsupported SASS register bank $bank")
    case Operand.Integer(value)     => Right(value.toString)
    case Operand.Bits(value, width) =>
      if (value < 0) Left("bit-pattern immediates must be nonnegative")
      else if (width == 0) Right(hex(value))
      else if (value.bitLength > width) Left(s"bit pattern does not fit $width bits")
      else Right(s"bits<$width>(${hex(value)})")
    case Operand.Symbol(value) =>
      if (identifier(value) || OperandParser.parse(value) == Right(Operand.Symbol(value))) Right(value)
      else Left(s"invalid SASS symbol $value")
    case Operand.Group(values) =>
      values.toVec.traverse(render(_)).map(_.mkString("{", ", ", "}"))
    case Operand.Predicate(index, uniform, negated) =>
      val prefix = if (uniform) "UP" else "P"
      val name   = index.fold(if (uniform) "UPT" else "PT")(value => s"$prefix$value")
      Right((if (negated) "!" else "") + name)
    case Operand.SpecialRegister(name) =>
      if (specialRegister(name.spelling)) Right(name.spelling)
      else Left(s"invalid SASS special register ${name.spelling}")
    case Operand.FloatingBits(format, width, bits) =>
      val expectedWidth = format.width
      if (expectedWidth.exists(_.raw != width.raw))
        Left(s"unsupported floating format and width ${format.spelling}:$width")
      else if (bits < 0 || bits.bitLength > width) Left(s"floating payload does not fit $width bits")
      else Right(s"bits<${format.spelling}>:$width(${hex(bits)})")
    case Operand.Floating(value, spelling, negativeZero) =>
      if (negativeZero && value != 0) Left("negative-zero marker requires a zero value")
      else {
        val magnitude = spelling.stripPrefix("-")
        val valid     = Try(BigDecimal(magnitude)).toOption.contains(value.abs)
        if (!valid) Left(s"floating spelling $spelling does not represent $value")
        else Right((if (negativeZero || value < 0) "-" else "") + magnitude)
      }
    case Operand.FloatingSymbol(name) =>
      name match {
        case FloatingConstant.Unknown(_) => Left(s"unsupported SASS floating symbol ${name.spelling}")
        case _                           => Right(name.spelling)
      }
    case Operand.ConstantBank(bank, offset) =>
      if (bank < 0) Left("constant-bank index must be nonnegative")
      else renderConstantOffset(offset).map(value => s"c[$bank][$value]")
    case address: Operand.Address                      => renderAddress(address)
    case Operand.Unary(value, negative, not, absolute) =>
      if (!negative && !not && !absolute) Left("empty SASS unary decoration has no textual form")
      else render(value).map(text => decorateUnary(text, negative, not, absolute))
    case Operand.Qualified(value, selectors) =>
      if (selectors.isEmpty) Left("SASS operand selectors must be nonempty")
      else if (!selectors.forall(selector => suffix(selector.spelling))) Left("invalid SASS operand selector")
      else render(value).map(text => s"$text.${selectors.map(_.spelling).mkString(".")}")
  }

  private def renderConstantOffset(value: Operand): Either[String, String] = value match {
    case address: Operand.Address                               => renderBareAddress(address)
    case Operand.Qualified(address: Operand.Address, selectors) =>
      renderBareAddress(address).map(text => s"$text.${selectors.map(_.spelling).mkString(".")}")
    case other => render(other)
  }

  private def renderAddress(address: Operand.Address): Either[String, String] =
    renderedAddress(address, Brackets.Square)

  private def renderBareAddress(address: Operand.Address): Either[String, String] =
    renderedAddress(address, Brackets.None)

  private enum Brackets derives CanEqual { case Square, None }

  private def renderedAddress(address: Operand.Address, brackets: Brackets): Either[String, String] = {
    val mode = address.mode match {
      case Some(value) if AddressMode.scale(value).contains(address.scale) => Right(Some(value.spelling))
      case Some(value)                => Left(s"unsupported or inconsistent SASS address mode ${value.spelling}")
      case None if address.scale == 1 => Right(None)
      case None                       => Left(s"SASS address scale ${address.scale} has no textual mode")
    }
    if (address.base.isEmpty && address.index.nonEmpty)
      Left("SASS address index cannot be represented without a base register")
    else mode.flatMap { selectedMode =>
      val base = address.base.map { register =>
        registerSpelling(register) + selectedMode.fold("")(value => s".$value")
      }
      val terms      = base.toVec ++ address.index.map(register => registerSpelling(register)).toVec
      val registers  = terms.mkString("+")
      val expression =
        if (address.displacement == 0 && terms.nonEmpty) registers
        else if (address.displacement < 0) registers + s"-${hex(-address.displacement)}"
        else if (terms.nonEmpty) registers + s"+${hex(address.displacement)}"
        else hex(address.displacement)
      val body = if (expression.isEmpty) "0" else expression
      address.descriptor match {
        case Some(OperandQueries.IndexedBank) => Right(s"cx[$body]")
        case Some(descriptor)                 =>
          render(descriptor).map(printedDescriptor => s"desc[$printedDescriptor][$body]")
        case None => Right(if (brackets == Brackets.Square) s"[$body]" else body)
      }
    }
  }

  private def registerSpelling(register: Operand.Register): String = register match {
    case Operand.Register(RegisterBank.R, 255)  => "RZ"
    case Operand.Register(RegisterBank.UR, 255) => "URZ"
    case Operand.Register(bank, index)          => s"${bank.spelling}$index"
  }

  private def decorateUnary(text: String, negative: Boolean, not: Boolean, absolute: Boolean): String =
    (if (not) "!" else "") + (if (negative) "-" else "") +
      (if (absolute) s"|$text|" else text)

  private def identifier(value: String): Boolean =
    value.split('.').forall(segment =>
      segment.headOption.exists(OperandParser.identifierStart(_)) && segment.forall(OperandParser.identifierPart(_))
    ) && !value.endsWith(".")

  private def suffix(value: String): Boolean = value.nonEmpty && value.forall(OperandParser.identifierPart(_))

  private def specialRegister(value: String): Boolean =
    value.startsWith("SR") || value.startsWith("UR_TID") || value.startsWith("UR_CTAID")

  private def roundTrips(expected: Operand, actual: Operand): Boolean =
    expected == actual ||
      ((expected, actual) match {
        case (Operand.Integer(value), _) if value < 0 =>
          actual == Operand.Unary(Operand.Integer(-value), negative = true, not = false, absolute = false)
        case (Operand.Floating(value, spelling, negativeZero), _) if value < 0 || negativeZero =>
          val magnitude = spelling.stripPrefix("-")
          actual == Operand.Unary(
            Operand.Floating(value.abs, magnitude, negativeZero = false),
            negative = true,
            not = false,
            absolute = false
          )
        case (Operand.Unary(Operand.Predicate(index, uniform, negated), negative, not, false), _) =>
          actual == Operand.Predicate(index, uniform, negated ^ negative ^ not)
        case (Operand.Group(left), Operand.Group(right)) =>
          left.size == right.size && left.zip(right).forall((a, b) => roundTrips(a, b))
        case (Operand.ConstantBank(leftBank, leftOffset), Operand.ConstantBank(rightBank, rightOffset)) =>
          leftBank == rightBank && roundTrips(leftOffset, rightOffset)
        case (Operand.Qualified(left, leftSelectors), Operand.Qualified(right, rightSelectors)) =>
          leftSelectors == rightSelectors && roundTrips(left, right)
        case (Operand.Symbol(value), Operand.Qualified(Operand.Symbol(base), selectors)) =>
          value == (base +: selectors.map(_.spelling)).mkString(".")
        case (
              Operand.Unary(left, leftNegative, leftNot, leftAbsolute),
              Operand.Unary(right, rightNegative, rightNot, rightAbsolute)
            ) =>
          leftNegative == rightNegative && leftNot == rightNot && leftAbsolute == rightAbsolute &&
          roundTrips(left, right)
        case (left: Operand.Address, right: Operand.Address) =>
          left.base == right.base && left.index == right.index && left.displacement == right.displacement &&
          left.scale == right.scale && left.mode == right.mode &&
          ((left.descriptor, right.descriptor) match {
            case (Some(a), Some(b)) => roundTrips(a, b)
            case (None, None)       => true
            case _                  => false
          })
        case _ => false
      })

  private def hex(value: BigInt): String = s"0x${value.toString(16)}"
}
