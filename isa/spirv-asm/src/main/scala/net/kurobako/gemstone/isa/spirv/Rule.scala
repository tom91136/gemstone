package net.kurobako.gemstone.isa.spirv

import net.kurobako.gemstone.collection.*

enum TypeRef derives CanEqual {
  case Result
  case ResultComponent
  case ResultScalar
  case ResultStructMember(index: Int)
  case ResultPointee
  case Operand(index: Int)
  case OperandComponent(index: Int)
  case OperandScalar(index: Int)
  case OperandPointee(index: Int)

  def description: String = this match {
    case Result                    => "Result Type"
    case ResultComponent           => "the Component Type of Result Type"
    case ResultScalar              => "the scalar component type of Result Type"
    case ResultStructMember(index) => s"member $index of Result Type"
    case ResultPointee             => "the Type pointed to by Result Type"
    case Operand(index)            => s"operand $index"
    case OperandComponent(index)   => s"the Component Type of operand $index"
    case OperandScalar(index)      => s"the scalar component type of operand $index"
    case OperandPointee(index)     => s"the Type pointed to by operand $index"
  }
}

enum TypeAspect derives CanEqual {
  case Type, ComponentCount, ComponentWidth, TotalBits

  def description: String = this match {
    case Type           => "type"
    case ComponentCount => "component count"
    case ComponentWidth => "component width"
    case TotalBits      => "total bit width"
  }
}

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
  case All(predicates: Vec[Predicate])
  case AnyOf(predicates: Vec[Predicate])
  case HasCapability(capability: Long)
  case Relates(left: TypeRef, right: TypeRef, aspect: TypeAspect, equal: Boolean)
  case AtLeast(left: TypeRef, right: TypeRef, aspect: TypeAspect)
  case PointerStorageClassMatches(operand: Int)
  case IntegerSignedness(values: Vec[Long])
  case ComponentWidth(values: Vec[Long])
  case PointerStorageClass(values: Vec[Long])
  case StorageClassIs(values: Vec[Long])
  case NotOneOf(values: Vec[Long])
  case Relation(relation: TypeRelation)
  case Walk(walk: TypeWalk)
  case FixedSize
  case PointeeFixedSize
  case ComponentRange(first: Int, second: Int)
  case ComponentCount(resultType: Int, componentsFrom: Int)
  case CopySize
  case IntegerType(width: Long, signedness: Long)

  def describe: String = this match {
    case IsType               => "a type"
    case Declares(opcodes)    => if (opcodes.size == 1) s"an ${opcodes.head}" else s"one of ${opcodes.mkString(", ")}"
    case ValueOf(classes)     => s"a ${classes.map(_.valueDescription).mkString(" or ")} value"
    case TypeOf(classes)      => s"a ${classes.map(_.typeDescription).mkString(" or ")} type"
    case Scope                => "a 32-bit integer naming a Scope"
    case MemorySemantics      => "a 32-bit integer naming MemorySemantics"
    case ScalarComponent      => "a scalar type"
    case WholeBytes           => "a whole number of bytes"
    case OneOf(values)        => s"one of ${values.mkString(", ")}"
    case All(predicates)      => predicates.map(_.describe).mkString(" and ")
    case AnyOf(predicates)    => predicates.map(_.describe).mkString(" or ")
    case HasCapability(value) => s"capability $value"
    case Relates(_, right, aspect, equal) =>
      s"${if (equal) "the same" else "a different"} ${aspect.description} as ${right.description}"
    case AtLeast(_, right, aspect)           => s"at least the ${aspect.description} of ${right.description}"
    case PointerStorageClassMatches(operand) =>
      s"a pointer to the storage class of operand $operand"
    case IntegerSignedness(values)   => s"an integer with signedness ${values.mkString(" or ")}"
    case ComponentWidth(values)      => s"a component width of ${values.mkString(" or ")}"
    case PointerStorageClass(values) =>
      s"a pointer to storage class ${values.mkString(" or ")}"
    case StorageClassIs(values)         => s"storage class ${values.mkString(" or ")}"
    case NotOneOf(values)               => s"none of ${values.mkString(", ")}"
    case Relation(relation)             => relation.describe
    case Walk(walk)                     => walk.describe
    case FixedSize                      => "a type with fixed size"
    case PointeeFixedSize               => "a pointer to a type with fixed size"
    case ComponentRange(_, _)           => "a component of the logical vector"
    case ComponentCount(_, _)           => "a vector whose component count matches the Component operands"
    case CopySize                       => "a non-zero size, unsigned unless its sign bit is clear"
    case IntegerType(width, signedness) => s"a $width-bit integer type with signedness $signedness"
  }
}

enum TypeRelation derives CanEqual {
  case SameAs(position: Int)
  case PointeeOf(position: Int)
  case PointsToSame(position: Int)
  case ComponentOf(position: Int)
  case SameAsPointeeOf(position: Int)
  case StorageClassIs(position: Int)
  case StorageClassIn(values: Vec[Long])
  case OneTyped(position: Int)

  def describe: String = this match {
    case SameAs(_)          => "the same type as the referenced operand"
    case PointeeOf(_)       => "a pointer whose pointee is the referenced operand's type"
    case PointsToSame(_)    => "a pointer to the same type as the referenced pointer"
    case ComponentOf(_)     => "a vector with the referenced vector's component type"
    case SameAsPointeeOf(_) => "the type the referenced pointer points to"
    case StorageClassIs(_)  => "a pointer in the referenced operand's storage class"
    case StorageClassIn(_)  => "a pointer in an allowed storage class"
    case OneTyped(_)        => "a pair of pointers of which at least one is typed"
  }
}

enum TypeWalk derives CanEqual {
  case Member(base: Int, pointee: Boolean, indexesFrom: Int, strict: Boolean)
  case PointerMember(base: Int, pointee: Boolean, indexesFrom: Int)
  case Index(base: Int, pointee: Boolean, indexesFrom: Int, strict: Boolean)
  case LastMember(base: Int)

  def describe: String = this match {
    case Member(_, _, _, _)     => "the type selected by the indexes"
    case PointerMember(_, _, _) => "a pointer to the type selected by the indexes"
    case Index(_, _, _, _)      => "an index in bounds of the type it walks"
    case LastMember(_)          => "the index of the last member of the type"
  }
}

final case class Environments(mask: Int) derives CanEqual {
  def contains(environment: Validation.Environment): Boolean = (mask & (1 << environment.ordinal)) != 0
}

object Environments {
  val All: Environments = Environments((1 << Validation.Environment.values.length) - 1)
  def of(environments: Validation.Environment*): Environments =
    Environments(environments.foldLeft(0)((mask, environment) => mask | (1 << environment.ordinal)))
}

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
