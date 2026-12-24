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
  case Type, ComponentCount, ComponentWidth, TotalBits, Logical

  def description: String = this match {
    case Type           => "type"
    case ComponentCount => "component count"
    case ComponentWidth => "component width"
    case TotalBits      => "total bit width"
    case Logical        => "logical type"
  }
}

enum ConstituentAspect derives CanEqual {
  case Type(vectorException: Boolean)
  case Count(vectorException: Boolean)
  case ComponentTotal
  case Minimum

  def description: String = this match {
    case Type(vectorException) =>
      if (vectorException) "constituent type of the matching result member or vector component type"
      else "constituent type of the matching result member"
    case Count(vectorException) =>
      if (vectorException) "one constituent for each result member, or the vector's components"
      else "one constituent for each result member"
    case ComponentTotal => "constituent components totalling the result vector's"
    case Minimum        => "at least two constituents for a vector result"
  }
}

enum IdClass derives CanEqual {
  case Constant, SpecConstant, Undef, GlobalVariable

  def description: String = this match {
    case Constant       => "constant instruction"
    case SpecConstant   => "specialization constant instruction"
    case Undef          => "OpUndef"
    case GlobalVariable => "global variable"
  }
}

enum DecorationSubject derives CanEqual {
  case StructType
  case ArrayType
  case PointerType
  case Member
  case MatrixMember

  def describe: String = this match {
    case StructType   => "a structure type"
    case ArrayType    => "an array type"
    case PointerType  => "a pointer type"
    case Member       => "a structure-type member"
    case MatrixMember => "a structure-type member whose type is a matrix or an array of matrices"
  }
}

enum TypeCheck derives CanEqual {
  case TypeOf(classes: Vec[TypeClass])
  case Shape(classes: Vec[TypeClass], components: Vec[Long], widths: Vec[Long])
  case Constant
  case Scope
  case ArrayOf(classes: Vec[TypeClass], components: Long, count: Long, widths: Vec[Long])
  case Declares(opcodes: Vec[String])
  case AnyOf(checks: Vec[TypeCheck])

  def describe: String = this match {
    case TypeOf(classes)                    => s"a ${classes.map(_.valueDescription).mkString(" or ")} value"
    case Shape(classes, components, widths) =>
      Descriptions.shape(classes, components, widths, signedness = -1L)
    case Constant                                    => "a constant instruction"
    case Scope                                       => "a 32-bit integer naming a Scope"
    case ArrayOf(classes, components, count, widths) =>
      s"an array of $count vectors of $components ${classes.map(_.valueDescription).mkString(" or ")} components" +
        (if (widths.isEmpty) "" else s" of ${widths.mkString(" or ")} bits")
    case Declares(opcodes) => s"an id declared by ${opcodes.mkString(" or ")}"
    case AnyOf(checks)     => checks.map(_.describe).mkString(" or ")
  }
}

enum Predicate derives CanEqual {
  case IsType
  case Declares(opcodes: Vec[String])
  case ValueOf(classes: Vec[TypeClass])
  case TypeOf(classes: Vec[TypeClass])
  case Scope
  case MemorySemantics
  case SizeT
  case ScalarComponent
  case WholeBytes
  case OneOf(values: Vec[Long])
  case EnumerantParameters(ids: Boolean)
  case EnumerantParameterKinds(kinds: Vec[String], nonEmpty: Boolean)
  case All(predicates: Vec[Predicate])
  case AnyOf(predicates: Vec[Predicate])
  case HasCapability(capability: Long)
  case HasExtension(name: String)
  case Relates(left: TypeRef, right: TypeRef, aspect: TypeAspect, equal: Boolean)
  case AtLeast(left: TypeRef, right: TypeRef, aspect: TypeAspect)
  case AtLeastValue(left: TypeRef, aspect: TypeAspect, value: Long)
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
  case ComponentCountEquals(literal: Int, reference: TypeRef)
  case CopySize
  case IntegerType(width: Long, signedness: Long)
  case SameAsResult
  case SameShapeAsResult
  case Shape(classes: Vec[TypeClass], components: Vec[Long], widths: Vec[Long], signedness: Long)
  case ArrayOf(classes: Vec[TypeClass], widths: Vec[Long])
  case CooperativeMatrixArrayLength(matrix: TypeRef, extracting: Boolean)
  case TypeShape(
      reference: TypeRef,
      classes: Vec[TypeClass],
      components: Vec[Long],
      widths: Vec[Long],
      signedness: Long
  )
  case Image(
      sampledImage: Boolean,
      dims: Vec[Long],
      sampled: Vec[Long],
      ms: Vec[Long],
      arrayed: Vec[Long],
      pointer: Boolean
  )
  case ImageCoordinate(imageIndex: Int, integer: Boolean, extra: Int)
  case ImageCoordinateAtLeast(imageIndex: Int, extra: Int)
  case ImageFormat(values: Vec[Long])
  case ResultComponentsOfImage(imageIndex: Int)
  case MaskParameter(bit: Long, parameter: Int, checks: Vec[TypeCheck])
  case ResultMember(index: Int, checks: Vec[TypeCheck])
  case ComponentOfImage(valueIndex: Int, imageIndex: Int)
  case ImageOfResult(imageIndex: Int)
  case ImageTypeMatches(imageIndex: Int, depthMayDiffer: Boolean)
  case Pointer(storageClasses: Vec[Long], pointeeClasses: Vec[TypeClass])
  case IsConstant
  case Concrete
  case IsEntryPoint
  case MemoryModelIs(values: Vec[Long])
  case ScopeIs(values: Vec[Long])
  case MemorySemanticsAtMostOne(bits: Long)
  case MemorySemanticsExcludes(bits: Long)
  case MemorySemanticsHasAny(bits: Long)
  case MaskImplies(bit: Long, required: Long)
  case MaskImpliesNot(bit: Long, excluded: Long)
  case MaskExcludes(bit: Long)
  case MaskRequires(bit: Long, reference: TypeRef, checks: Vec[TypeCheck])
  case MaskedPointerStorageClass(pointer: Int, bit: Long, classes: Vec[Long])
  case DecorationIs(values: Vec[Long])
  case Not(predicate: Predicate)
  case Implies(condition: Predicate, consequence: Predicate)
  case VersionAtLeast(major: Int, minor: Int)
  case AcyclicCallGraph
  case DecorationTarget(decoration: Long, subjects: Vec[DecorationSubject])
  case DecorationExclusive(group: Vec[Long])
  case PositiveStride(decoration: Long)
  case ExplicitMemberDecoration(decoration: Long)
  case ExplicitArrayStride
  case ExplicitMatrixStride
  case ExplicitMatrixMajor
  case ExplicitLayoutNoOverlap
  case ExplicitDistinctOffsets
  case BlockPointerArrayStride
  case BlockNotNested
  case Constituents(aspect: ConstituentAspect)
  case ContinuedConstituents
  case IdClassOf(classes: Vec[IdClass])
  case ConstantInteger
  case ConstantValueIn(values: Vec[Long])
  case Present(operand: Int)
  case OperandOneOf(operand: Int, values: Vec[Long])
  case MaskAtMostOne(bits: Vec[Long])
  case PairDeclares(opcodes: Vec[String])
  case PairTypeMatchesResult(pairsFrom: Int)
  case SparseResidentCode
  case ArgumentMatchesFunction(function: Int, argumentsFrom: Int, parametersFrom: Int)

  def describe: String = this match {
    case IsType            => "a type"
    case Declares(opcodes) => if (opcodes.size == 1) s"an ${opcodes.head}" else s"one of ${opcodes.mkString(", ")}"
    case ValueOf(classes)  => s"a ${classes.map(_.valueDescription).mkString(" or ")} value"
    case TypeOf(classes)   => s"a ${classes.map(_.typeDescription).mkString(" or ")} type"
    case Scope             => "a 32-bit integer naming a Scope"
    case MemorySemantics   => "a 32-bit integer naming MemorySemantics"
    case SizeT             => "size_t (i32 under Physical32, i64 under Physical64)"
    case ScalarComponent   => "a scalar type"
    case WholeBytes        => "a whole number of bytes"
    case OneOf(values)     => s"one of ${values.mkString(", ")}"
    case EnumerantParameters(ids) =>
      if (ids) "an enumerant whose extra operands are <id> operands"
      else "an enumerant whose extra operands are not <id> operands"
    case EnumerantParameterKinds(kinds, nonEmpty) =>
      val count = if (nonEmpty) "at least one" else "only"
      s"an enumerant whose extra operands are $count ${kinds.mkString(" or ")}"
    case All(predicates)                  => predicates.map(_.describe).mkString(" and ")
    case AnyOf(predicates)                => predicates.map(_.describe).mkString(" or ")
    case HasCapability(value)             => s"capability ${RequirementCheck.capabilityName(value.toInt)}"
    case HasExtension(name)               => s"extension $name"
    case Relates(_, right, aspect, equal) =>
      s"${if (equal) "the same" else "a different"} ${aspect.description} as ${right.description}"
    case AtLeast(_, right, aspect)           => s"at least the ${aspect.description} of ${right.description}"
    case AtLeastValue(_, aspect, value)      => s"at least $value of the ${aspect.description}"
    case PointerStorageClassMatches(operand) =>
      s"a pointer to the storage class of operand $operand"
    case IntegerSignedness(values)   => s"an integer with signedness ${values.mkString(" or ")}"
    case ComponentWidth(values)      => s"a component width of ${values.mkString(" or ")}"
    case PointerStorageClass(values) =>
      s"a pointer to storage class ${values.mkString(" or ")}"
    case StorageClassIs(values) => s"storage class ${values.mkString(" or ")}"
    case NotOneOf(values)       => s"${if (values.size == 1) "not" else "none of"} ${values.mkString(", ")}"
    case Relation(relation)     => relation.describe
    case Walk(walk)             => walk.describe
    case FixedSize              => "a type with fixed size"
    case PointeeFixedSize       => "a pointer to a type with fixed size"
    case ComponentRange(_, _)   => "a component of the logical vector"
    case ComponentCount(_, _)   => "a vector whose component count matches the Component operands"
    case ComponentCountEquals(literal, reference) =>
      s"a component count of ${reference.description} equal to operand $literal"
    case CopySize                                       => "a non-zero size, unsigned unless its sign bit is clear"
    case IntegerType(width, signedness)                 => s"a $width-bit integer type with signedness $signedness"
    case SameAsResult                                   => "the same type as Result Type"
    case SameShapeAsResult                              => "the same shape as Result Type"
    case Shape(classes, components, widths, signedness) =>
      Descriptions.shape(classes, components, widths, signedness)
    case TypeShape(reference, classes, components, widths, signedness) =>
      s"${Descriptions.shape(classes, components, widths, signedness)} for ${reference.description}"
    case ArrayOf(classes, widths) =>
      val element = classes.map(_.valueDescription).mkString(" or ")
      val width   = if (widths.isEmpty) "" else s" ${widths.mkString(" or ")}-bit"
      s"a one-dimensional array of$width $element"
    case CooperativeMatrixArrayLength(matrix, extracting) =>
      s"a length matching the ${if (extracting) "source" else "result"} cooperative matrix dimensions of ${matrix.description}"
    case Image(sampledImage, dims, sampled, ms, arrayed, pointer) =>
      val base        = if (sampledImage) "an OpTypeSampledImage of an OpTypeImage" else "an OpTypeImage"
      val dimText     = if (dims.isEmpty) "" else s" with Dim ${dims.mkString(" or ")}"
      val sampledText = if (sampled.isEmpty) "" else s" and Sampled ${sampled.mkString(" or ")}"
      val msText      = if (ms.isEmpty) "" else s" and MS ${ms.mkString(" or ")}"
      val arrayedText = if (arrayed.isEmpty) "" else s" and Arrayed ${arrayed.mkString(" or ")}"
      val pointerText = if (pointer) " behind a pointer" else ""
      s"$base$dimText$sampledText$msText$arrayedText$pointerText"
    case ImageCoordinate(imageIndex, integer, extra) =>
      val component = if (integer) "integer" else "floating-point"
      val more      = if (extra > 0) s" plus $extra" else ""
      s"a scalar or vector of $component type covering the dimensions of operand $imageIndex$more"
    case ImageCoordinateAtLeast(imageIndex, extra) =>
      val more = if (extra > 0) s" plus $extra" else ""
      s"a scalar or vector covering at least the dimensions of operand $imageIndex$more"
    case ImageFormat(values)                 => s"an image with Image Format ${values.mkString(" or ")}"
    case ResultComponentsOfImage(imageIndex) =>
      s"a result whose component count matches the dimensions of operand $imageIndex"
    case MaskParameter(bit, parameter, checks) =>
      s"parameter $parameter of mask bit $bit to be ${checks.map(_.describe).mkString(" and ")}"
    case ResultMember(index, checks) =>
      s"member $index of Result Type to be ${checks.map(_.describe).mkString(" and ")}"
    case ImageOfResult(imageIndex) =>
      s"an OpTypeSampledImage whose Image Type is the Result Type of operand $imageIndex"
    case ImageTypeMatches(imageIndex, depthMayDiffer) =>
      val depth = if (depthMayDiffer) " except Depth" else ""
      s"an Image Type matching operand $imageIndex$depth"
    case Pointer(storageClasses, pointeeClasses) =>
      val storage =
        if (storageClasses.isEmpty) "pointer" else s"pointer of storage class ${storageClasses.mkString(" or ")}"
      val target = if (pointeeClasses.isEmpty) "" else s" to ${pointeeClasses.map(_.typeDescription).mkString(" or ")}"
      s"a $storage$target type"
    case ComponentOfImage(valueIndex, imageIndex) =>
      val value = if (valueIndex < 0) "Result Type" else s"operand $valueIndex"
      s"a type whose component type is the Sampled Type of operand $imageIndex, for $value"
    case IsConstant                           => "a constant"
    case Concrete                             => "a concrete type"
    case IsEntryPoint                         => "an entry point of an OpEntryPoint"
    case MemoryModelIs(values)                => s"memory model ${values.mkString(" or ")}"
    case ScopeIs(values)                      => s"scope ${values.mkString(" or ")}"
    case MemorySemanticsAtMostOne(_)          => "at most one memory order bit"
    case MemorySemanticsExcludes(_)           => "no excluded memory semantics bit"
    case MemorySemanticsHasAny(_)             => "one of the memory semantics bits"
    case MaskImplies(bit, required)           => s"bit $required when bit $bit is set"
    case MaskImpliesNot(bit, excluded)        => s"no bit $excluded when bit $bit is set"
    case MaskExcludes(bit)                    => s"without bit $bit"
    case MaskRequires(bit, reference, checks) =>
      s"${reference.description} to be ${checks.map(_.describe).mkString(" and ")} when mask bit $bit is set"
    case MaskedPointerStorageClass(_, _, classes) =>
      s"a pointer to storage class ${classes.mkString(" or ")}"
    case DecorationIs(values)                   => s"decoration ${values.mkString(" or ")}"
    case Not(predicate)                         => s"not ${predicate.describe}"
    case Implies(condition, consequence)        => s"${consequence.describe} when ${condition.describe}"
    case VersionAtLeast(major, minor)           => s"SPIR-V $major.$minor or later"
    case AcyclicCallGraph                       => "a call graph without cycles"
    case DecorationTarget(decoration, subjects) =>
      s"applied to ${subjects.map(_.describe).mkString(" or ")} when it is decoration $decoration"
    case DecorationExclusive(group) =>
      s"the only decoration of ${group.mkString(", ")} on its target"
    case PositiveStride(decoration)           => s"a positive stride when it is decoration $decoration"
    case ExplicitMemberDecoration(decoration) => s"decorated with $decoration in an explicitly laid out type"
    case ExplicitArrayStride                  => "an array type with the stride its explicit layout requires"
    case ExplicitMatrixStride                 => "a matrix member with a MatrixStride in an explicitly laid out type"
    case ExplicitMatrixMajor           => "a matrix member with RowMajor or ColMajor in an explicitly laid out type"
    case ExplicitLayoutNoOverlap       => "a member that does not overlap another member"
    case ExplicitDistinctOffsets       => "a member whose Offset differs from every other member's"
    case BlockPointerArrayStride       => "a pointer to a block without an ArrayStride decoration"
    case BlockNotNested                => "a block structure type that is not nested in another block structure type"
    case Constituents(aspect)          => aspect.description
    case ContinuedConstituents         => "constituents following the previous composite's rules"
    case IdClassOf(classes)            => s"an id of ${classes.map(_.description).mkString(" or ")}"
    case ConstantInteger               => "a constant instruction of integer scalar type"
    case ConstantValueIn(values)       => s"a constant value of ${values.mkString(" or ")}"
    case Present(operand)              => s"operand $operand to be present"
    case OperandOneOf(operand, values) =>
      s"operand $operand to be ${values.mkString(" or ")}"
    case MaskAtMostOne(_)      => "at most one of the mask bits"
    case PairDeclares(opcodes) =>
      if (opcodes.size == 1) s"a pair whose id is an ${opcodes.head}"
      else s"a pair whose id is one of ${opcodes.mkString(", ")}"
    case PairTypeMatchesResult(_)         => "the second id of each pair to match Result Type"
    case SparseResidentCode               => "the first member of an OpImageSparse instruction's result"
    case ArgumentMatchesFunction(_, _, _) => "a type matching the function's parameter"
  }
}

private[spirv] object Descriptions {

  /** A scalar or vector of `classes`, `components` lanes and `widths` bits, with a signedness when `signedness` is not
    * negative.
    */
  def shape(classes: Vec[TypeClass], components: Vec[Long], widths: Vec[Long], signedness: Long): String = {
    val component = classes.map(_.valueDescription).mkString(" or ")
    val shape     =
      if (components.isEmpty) s"a scalar or vector of $component"
      else if (components == Vec(1L)) s"a scalar of $component"
      else s"a vector of ${components.mkString(" or ")} components of $component"
    val sized = if (widths.isEmpty) "" else s" ${widths.mkString(" or ")}-bit"
    val sign  = if (signedness >= 0) if (signedness == 0) " unsigned" else " signed" else ""
    s"$shape type$sized$sign"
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
  case SamePointerType(position: Int)

  def describe: String = this match {
    case SameAs(_)          => "the same type as the referenced operand"
    case PointeeOf(_)       => "a pointer whose pointee is the referenced operand's type"
    case PointsToSame(_)    => "a pointer to the same type as the referenced pointer"
    case ComponentOf(_)     => "a vector with the referenced vector's component type"
    case SameAsPointeeOf(_) => "the type the referenced pointer points to"
    case StorageClassIs(_)  => "a pointer in the referenced operand's storage class"
    case StorageClassIn(_)  => "a pointer in an allowed storage class"
    case OneTyped(_)        => "a pair of pointers of which at least one is typed"
    case SamePointerType(_) => "the same pointer type as the referenced operand when both are typed"
  }
}

enum TypeWalk derives CanEqual {
  case Member(base: Int, pointee: Boolean, indexesFrom: Int, strict: Boolean)
  case PointerMember(base: Int, pointee: Boolean, indexesFrom: Int)
  case Index(base: Int, pointee: Boolean, indexesFrom: Int, strict: Boolean)
  case StructureIndex(base: Int, pointee: Boolean, indexesFrom: Int)
  case LastMember(base: Int)

  def describe: String = this match {
    case Member(_, _, _, _)      => "the type selected by the indexes"
    case PointerMember(_, _, _)  => "a pointer to the type selected by the indexes"
    case Index(_, _, _, _)       => "an index in bounds of the type it walks"
    case StructureIndex(_, _, _) => "an OpConstant index in bounds of the structure it walks"
    case LastMember(_)           => "the index of the last member of the type"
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
    case ExtInst(set: String, instruction: String, index: Int, name: String, quantifier: OperandQuantifier)
  }
}
