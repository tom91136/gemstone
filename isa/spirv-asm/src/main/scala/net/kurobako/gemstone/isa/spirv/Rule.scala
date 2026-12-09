package net.kurobako.gemstone.isa.spirv

import net.kurobako.gemstone.collection.*

/** What a rule checks about one operand, as data the engine interprets against the module facts. */
enum Predicate derives CanEqual {
  case IsType
  case Declares(opcodes: Vec[String])
  case ValueOf(classes: Vec[TypeClass])
  case TypeOf(classes: Vec[TypeClass])
  case Scope
  case MemorySemantics
  case ScalarComponent
  case WholeBytes
  case OneOf(values: Vec[Long])

  def describe: String = this match {
    case IsType            => "a type"
    case Declares(opcodes) => if (opcodes.size == 1) s"an ${opcodes.head}" else s"one of ${opcodes.mkString(", ")}"
    case ValueOf(classes)  => s"a ${classes.map(_.valueDescription).mkString(" or ")} value"
    case TypeOf(classes)   => s"a ${classes.map(_.typeDescription).mkString(" or ")} type"
    case Scope             => "a 32-bit integer naming a Scope"
    case MemorySemantics   => "a 32-bit integer naming MemorySemantics"
    case ScalarComponent   => "a scalar type"
    case WholeBytes        => "a whole number of bytes"
    case OneOf(values)     => s"one of ${values.mkString(", ")}"
  }
}

/** The environments a rule holds in, as one bit per [[Validation.Environment]]. */
final case class Environments(mask: Int) derives CanEqual {
  def contains(environment: Validation.Environment): Boolean = (mask & (1 << environment.ordinal)) != 0
}

object Environments {
  val All: Environments = Environments((1 << Validation.Environment.values.length) - 1)
  def of(environments: Validation.Environment*): Environments =
    Environments(environments.foldLeft(0)((mask, environment) => mask | (1 << environment.ordinal)))
}

/** One row of the rule table: what it applies to, the predicate over the module facts, where it holds, where it comes
  * from, and how a violation reads.
  */
case class Rule(
    id: String,
    target: Rule.Target,
    predicate: Predicate,
    environments: Environments,
    citation: String
) {
  def describe: String = predicate.describe
}

object Rule {
  enum Target derives CanEqual {
    case Operand(opcode: String, index: Int, name: String, quantifier: OperandQuantifier)
    case Kind(kind: OperandKind)
  }
}
