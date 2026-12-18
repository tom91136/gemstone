package net.kurobako.gemstone.isa.ptx

import cats.syntax.either.*
import net.kurobako.gemstone.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.string.*
import scala.annotation.targetName

type Target = Target.Type
object Target extends Newtype[Int >= 10] {
  def parse(value: String): Either[String, Target] = {
    val normalised = value.toLowerCaseRoot.stripPrefix("sm_").stripSuffix("a").stripSuffix("f")
    normalised.toIntOption.toRight(s"invalid SM target '$value'")
      .flatMap(_.refine[Target].leftMap(_ => s"invalid SM target '$value'"))
  }

  /** The target the operands of a `.target` directive name: the first `sm_` name that parses. */
  def declared(arguments: Vec[Operand]): Option[Target] = arguments.view.collect {
    case Operand.Symbol(name) if name.raw.startsWith("sm_") => name.raw
  }.flatMap(parse(_).toOption).headOption

  extension (target: Target) {
    def compare(other: Target): Int = java.lang.Integer.compare(target.raw, other.raw)
    @targetName("lessTarget")
    def <(other: Target): Boolean = compare(other) < 0
    @targetName("lessEqualTarget")
    def <=(other: Target): Boolean = compare(other) <= 0
    @targetName("greaterTarget")
    def >(other: Target): Boolean = compare(other) > 0
    @targetName("greaterEqualTarget")
    def >=(other: Target): Boolean = compare(other) >= 0
    def render: String             = s"sm_$target"
  }
}
