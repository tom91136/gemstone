package net.kurobako.gemstone.isa.spirv

import net.kurobako.gemstone.collection.*

object RuleCheck {

  private val operandRules: java.util.HashMap[String, Array[Rule]] = {
    val rules = new java.util.HashMap[String, Array[Rule]]
    RuleTable.rules.flatMap(rule =>
      rule.target match {
        case Rule.Target.Operand(opcode, _, _, _) => Some(opcode -> rule)
        case Rule.Target.Kind(_)                  => None
        case Rule.Target.ExtInst(_, _, _, _, _)   => None
      }
    ).groupBy(_._1).foreach { case (opcode, rows) => rules.put(opcode, rows.map(_._2).toArray) }
    rules
  }

  private val extendedRules: java.util.HashMap[(String, String), Array[Rule]] = {
    val rules = new java.util.HashMap[(String, String), Array[Rule]]
    RuleTable.rules.flatMap(rule =>
      rule.target match {
        case Rule.Target.ExtInst(set, instruction, _, _, _) => Some((set, instruction) -> rule)
        case _                                              => None
      }
    ).groupBy(_._1).foreach { case (key, rows) => rules.put(key, rows.map(_._2).toArray) }
    rules
  }

  private val kindRules: Array[Vec[Rule]] = {
    val rules = Array.fill(OperandKind.values.length)(Vec.empty[Rule])
    RuleTable.rules.foreach(rule =>
      rule.target match {
        case Rule.Target.Kind(kind) => rules(kind.ordinal) = rules(kind.ordinal) :+ rule
        case _                      =>
      }
    )
    rules
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  def of(opcode: String, index: Int, kind: OperandKind): Option[Rule] = {
    val rules      = operandRules.get(opcode)
    val byPosition =
      if (rules == null) None
      else
        rules.find(rule =>
          rule.target match {
            case Rule.Target.Operand(_, at, _, _) => at == index
            case _                                => false
          }
        )
    byPosition.orElse(kindRules(kind.ordinal).headOption)
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  def rulesFor(opcode: String): Vec[Rule] = {
    val rules = operandRules.get(opcode)
    if (rules == null) Vec.empty[Rule] else Vec.from(rules)
  }

  def rulesFor(kind: OperandKind): Vec[Rule] = kindRules(kind.ordinal)

  def violations(module: Module, environment: Validation.Environment): Vec[OperandViolation] =
    violations(ModuleFacts.of(module), environment)

  @SuppressWarnings(Array("scalafix:DisableSyntax.var", "scalafix:DisableSyntax.null"))
  def violations(facts: ModuleFacts, environment: Validation.Environment): Vec[OperandViolation] = {
    val instructions = facts.instructions
    val result       = Vec.newBuilder[OperandViolation]
    var instIndex    = 0
    while (instIndex < instructions.length) {
      val instruction = instructions(instIndex)
      val opcode      = instruction.definition.opcode.raw
      val rules       = operandRules.get(opcode)
      val operands    = instruction.operands
      val fields      = fieldIndexes(instruction)
      var position    = 0
      while (position < operands.length) {
        val operand = operands(position)
        if (rules != null) {
          var r = 0
          while (r < rules.length) {
            val rule = rules(r)
            if (
              rule.environments.contains(environment) && covers(rule, fields(position)) &&
              holds(rule.predicate, instruction, instIndex, position, facts, fields) == Truth.False
            ) result += violation(instIndex, opcode, rule, position)
            r += 1
          }
        }
        val ofKind = kindRules(operand.kind.ordinal)
        var k      = 0
        while (k < ofKind.length) {
          val rule = ofKind(k)
          if (
            rule.environments.contains(environment) &&
            holds(rule.predicate, instruction, instIndex, position, facts, fields) == Truth.False
          ) {
            result += violation(instIndex, opcode, rule, position)
          }
          k += 1
        }
        position += 1
      }
      instruction match {
        case Instruction.ExtInst(_, _, set, inst, srcs) =>
          extendedRulesFor(facts, set, inst).foreach { rules =>
            var r = 0
            while (r < rules.length) {
              val rule = rules(r)
              if (rule.environments.contains(environment)) {
                rule.target match {
                  case Rule.Target.ExtInst(_, _, index, _, _) if index < 0 =>
                    if (holds(rule.predicate, instruction, instIndex, 0, facts, fields) == Truth.False)
                      result += violation(instIndex, opcode, rule, 0)
                  case Rule.Target.ExtInst(_, _, index, _, _) =>
                    var source = index
                    while (source < srcs.length) {
                      if (
                        coversExtInst(rule, source) &&
                        holds(rule.predicate, instruction, instIndex, 4 + source, facts, fields) == Truth.False
                      ) result += violation(instIndex, opcode, rule, 4 + source)
                      source += 1
                    }
                  case _ =>
                }
              }
              r += 1
            }
          }
        case _ =>
      }
      instIndex += 1
    }
    result.result()
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  private def extendedRulesFor(facts: ModuleFacts, set: Operand, inst: Operand): Option[Array[Rule]] = {
    val imported = facts.definition(Operand.id(set))
    if (imported == null) None
    else
      imported match {
        case Instruction.ExtInstImport(_, name) =>
          val setName = LiteralString.decode(name.words)
          val number  = Operand.unsigned(inst).toInt
          ExtendedInstruction.names.get(setName).flatMap(_.find(_._2 == number)).map(_._1).flatMap { name =>
            Option(extendedRules.get((setName, name)))
          }
        case _ => None
      }
  }

  private def violation(instruction: Int, opcode: String, rule: Rule, index: Int): OperandViolation = {
    val operand = rule.target match {
      case Rule.Target.Operand(_, _, name, _)    => name
      case Rule.Target.Kind(kind)                => kind.toString
      case Rule.Target.ExtInst(_, _, _, name, _) => name
    }
    OperandViolation(instruction, opcode, operand, index, rule.describe, rule.id, rule.citation)
  }

  private def covers(rule: Rule, field: Int): Boolean = rule.target match {
    case Rule.Target.Operand(_, index, _, _) => field == index
    case Rule.Target.Kind(_)                 => false
    case Rule.Target.ExtInst(_, _, _, _, _)  => false
  }

  private def coversExtInst(rule: Rule, position: Int): Boolean = rule.target match {
    case Rule.Target.ExtInst(_, _, index, _, OperandQuantifier.Repeated) => position >= index
    case Rule.Target.ExtInst(_, _, index, _, _)                          => position == index
    case _                                                               => false
  }

  private enum Truth derives CanEqual {
    case True, False, Unknown

    def not: Truth = this match {
      case True    => False
      case False   => True
      case Unknown => Unknown
    }

    def and(other: Truth): Truth = (this, other) match {
      case (False, _) | (_, False) => False
      case (True, True)            => True
      case _                       => Unknown
    }

    def or(other: Truth): Truth = (this, other) match {
      case (True, _) | (_, True) => True
      case (False, False)        => False
      case _                     => Unknown
    }

    def implies(other: Truth): Truth = not.or(other)
  }

  private def truth(condition: Boolean): Truth = if (condition) Truth.True else Truth.False

  private def holds(
      predicate: Predicate,
      instruction: Instruction,
      index: Int,
      position: Int,
      facts: ModuleFacts,
      fields: Array[Int]
  ): Truth =
    predicate match {
      case Predicate.IsType          => holdsType(Predicate.IsType, instruction, position, facts)
      case p: Predicate.Declares     => holdsType(p, instruction, position, facts)
      case p: Predicate.ValueOf      => holdsType(p, instruction, position, facts)
      case p: Predicate.TypeOf       => holdsType(p, instruction, position, facts)
      case Predicate.Scope           => holdsMemory(Predicate.Scope, instruction, position, facts)
      case Predicate.MemorySemantics => holdsMemory(Predicate.MemorySemantics, instruction, position, facts)
      case Predicate.SizeT           => holdsType(Predicate.SizeT, instruction, position, facts)
      case Predicate.ScalarComponent => holdsType(Predicate.ScalarComponent, instruction, position, facts)
      case Predicate.WholeBytes      =>
        val width = Operand.unsigned(instruction.operands(position))
        truth(width > 0L && width % 8L == 0L)
      case p: Predicate.OneOf                      => holdsMisc(p, instruction, index, position, facts)
      case p: Predicate.EnumerantParameters        => holdsMisc(p, instruction, index, position, facts)
      case p: Predicate.EnumerantParameterKinds    => holdsMisc(p, instruction, index, position, facts)
      case p: Predicate.All                        => holdsComposite(p, instruction, index, position, facts, fields)
      case p: Predicate.AnyOf                      => holdsComposite(p, instruction, index, position, facts, fields)
      case p: Predicate.HasCapability              => holdsMemory(p, instruction, position, facts)
      case p: Predicate.HasExtension               => holdsMemory(p, instruction, position, facts)
      case p: Predicate.Relates                    => holdsRelation(p, instruction, position, facts)
      case p: Predicate.AtLeast                    => holdsRelation(p, instruction, position, facts)
      case p: Predicate.AtLeastValue               => holdsRelation(p, instruction, position, facts)
      case p: Predicate.PointerStorageClassMatches => holdsType(p, instruction, position, facts)
      case p: Predicate.IntegerSignedness          => holdsType(p, instruction, position, facts)
      case p: Predicate.ComponentWidth             => holdsType(p, instruction, position, facts)
      case p: Predicate.PointerStorageClass        => holdsType(p, instruction, position, facts)
      case p: Predicate.StorageClassIs             => holdsMisc(p, instruction, index, position, facts)
      case p: Predicate.NotOneOf                   => holdsMisc(p, instruction, index, position, facts)
      case p: Predicate.Relation                   => holdsRelation(p, instruction, position, facts)
      case p: Predicate.Walk                       => holdsRelation(p, instruction, position, facts)
      case Predicate.FixedSize                     => holdsType(Predicate.FixedSize, instruction, position, facts)
      case Predicate.PointeeFixedSize        => holdsType(Predicate.PointeeFixedSize, instruction, position, facts)
      case p: Predicate.ComponentRange       => holdsType(p, instruction, position, facts)
      case p: Predicate.ComponentCount       => holdsType(p, instruction, position, facts)
      case p: Predicate.ComponentCountEquals => holdsType(p, instruction, position, facts)
      case Predicate.CopySize                => holdsType(Predicate.CopySize, instruction, position, facts)
      case p: Predicate.IntegerType          => holdsType(p, instruction, position, facts)
      case Predicate.SameAsResult            => holdsType(Predicate.SameAsResult, instruction, position, facts)
      case Predicate.SameShapeAsResult       => holdsType(Predicate.SameShapeAsResult, instruction, position, facts)
      case p: Predicate.Shape                => holdsType(p, instruction, position, facts)
      case p: Predicate.ArrayOf              => holdsType(p, instruction, position, facts)
      case p: Predicate.CooperativeMatrixArrayLength => holdsType(p, instruction, position, facts)
      case p: Predicate.TypeShape                    => holdsType(p, instruction, position, facts)
      case image: Predicate.Image => imageHolds(image, denotedType(facts, instruction.operands(position)), facts)
      case predicate @ (Predicate.ImageCoordinate(_, _, _) | Predicate.ImageFormat(_) |
          Predicate.ResultComponentsOfImage(_) | Predicate.ComponentOfImage(_, _) |
          Predicate.ImageOfResult(_) | Predicate.ImageTypeMatches(_, _)) =>
        holdsImageOperand(predicate, instruction, position, facts)
      case Predicate.Pointer(storageClasses, pointeeClasses) =>
        pointerHolds(storageClasses, pointeeClasses, instruction, position, facts)
      case Predicate.IsConstant                   => holdsType(Predicate.IsConstant, instruction, position, facts)
      case p: Predicate.MemoryModelIs             => holdsMemory(p, instruction, position, facts)
      case p: Predicate.ScopeIs                   => holdsMemory(p, instruction, position, facts)
      case p: Predicate.MemorySemanticsAtMostOne  => holdsMemory(p, instruction, position, facts)
      case p: Predicate.MemorySemanticsExcludes   => holdsMemory(p, instruction, position, facts)
      case p: Predicate.MemorySemanticsHasAny     => holdsMemory(p, instruction, position, facts)
      case p: Predicate.MaskImplies               => holdsMemory(p, instruction, position, facts)
      case p: Predicate.MaskImpliesNot            => holdsMemory(p, instruction, position, facts)
      case p: Predicate.MaskExcludes              => holdsMemory(p, instruction, position, facts)
      case p: Predicate.MaskRequires              => holdsMemory(p, instruction, position, facts)
      case p: Predicate.MaskedPointerStorageClass => holdsMemory(p, instruction, position, facts)
      case p: Predicate.DecorationIs              => holdsDecoration(p, instruction, position, facts)
      case p: Predicate.Not                       => holdsComposite(p, instruction, index, position, facts, fields)
      case p: Predicate.Implies                   => holdsComposite(p, instruction, index, position, facts, fields)
      case p: Predicate.VersionAtLeast            => holdsMemory(p, instruction, position, facts)
      case Predicate.AcyclicCallGraph    => holdsMisc(Predicate.AcyclicCallGraph, instruction, index, position, facts)
      case p: Predicate.DecorationTarget => holdsDecoration(p, instruction, position, facts)
      case p: Predicate.DecorationExclusive      => holdsDecoration(p, instruction, position, facts)
      case p: Predicate.PositiveStride           => holdsDecoration(p, instruction, position, facts)
      case p: Predicate.ExplicitMemberDecoration => holdsDecoration(p, instruction, position, facts)
      case Predicate.ExplicitMatrixStride        =>
        holdsDecoration(Predicate.ExplicitMatrixStride, instruction, position, facts)
      case Predicate.ExplicitMatrixMajor => holdsDecoration(Predicate.ExplicitMatrixMajor, instruction, position, facts)
      case Predicate.ExplicitArrayStride => holdsDecoration(Predicate.ExplicitArrayStride, instruction, position, facts)
      case Predicate.ExplicitLayoutNoOverlap =>
        holdsDecoration(Predicate.ExplicitLayoutNoOverlap, instruction, position, facts)
      case Predicate.ExplicitDistinctOffsets =>
        holdsDecoration(Predicate.ExplicitDistinctOffsets, instruction, position, facts)
      case Predicate.BlockPointerArrayStride =>
        holdsDecoration(Predicate.BlockPointerArrayStride, instruction, position, facts)
      case Predicate.BlockNotNested        => holdsDecoration(Predicate.BlockNotNested, instruction, position, facts)
      case Predicate.ContinuedConstituents =>
        holdsMisc(Predicate.ContinuedConstituents, instruction, index, position, facts)
      case p: Predicate.PairTypeMatchesResult => holdsMisc(p, instruction, index, position, facts)
      case Predicate.SparseResidentCode => holdsMisc(Predicate.SparseResidentCode, instruction, index, position, facts)
      case predicate @ (Predicate.Constituents(_) | Predicate.IdClassOf(_) | Predicate.ConstantInteger |
          Predicate.ConstantValueIn(_) | Predicate.Present(_) | Predicate.OperandOneOf(_, _) |
          Predicate.MaskAtMostOne(_) |
          Predicate.PairDeclares(_) | Predicate.ArgumentMatchesFunction(_, _, _) | Predicate.ImageCoordinateAtLeast(
            _,
            _
          ) |
          Predicate.MaskParameter(_, _, _) | Predicate.ResultMember(_, _) | Predicate.IsEntryPoint |
          Predicate.Concrete) =>
        holdsOperandFact(predicate, instruction, position, facts, fields)
    }

  private type TypeFact = Predicate.IsType.type | Predicate.Declares | Predicate.ValueOf | Predicate.TypeOf |
    Predicate.SizeT.type | Predicate.ScalarComponent.type | Predicate.PointerStorageClassMatches |
    Predicate.IntegerSignedness | Predicate.ComponentWidth | Predicate.PointerStorageClass | Predicate.FixedSize.type |
    Predicate.PointeeFixedSize.type | Predicate.ComponentRange | Predicate.ComponentCount |
    Predicate.ComponentCountEquals | Predicate.CopySize.type | Predicate.IntegerType | Predicate.SameAsResult.type |
    Predicate.SameShapeAsResult.type | Predicate.Shape | Predicate.ArrayOf | Predicate.CooperativeMatrixArrayLength |
    Predicate.TypeShape | Predicate.IsConstant.type

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  private def holdsType(
      predicate: TypeFact,
      instruction: Instruction,
      position: Int,
      facts: ModuleFacts
  ): Truth = predicate match {
    case Predicate.IsType =>
      val id = Operand.id(instruction.operands(position))
      if (facts.definition(id) == null) Truth.Unknown else truth(facts.isType(id))
    case Predicate.Declares(opcodes) =>
      val declaration = facts.definition(Operand.id(instruction.operands(position)))
      if (declaration == null) Truth.Unknown
      else truth(opcodes.contains(declaration.definition.opcode.raw))
    case Predicate.ValueOf(classes) =>
      val operand = instruction.operands(position)
      val id      = Operand.id(operand)
      if (facts.definition(id) == null) Truth.Unknown
      else
        denotedType(facts, operand) match {
          case SPIRVType.Unknown => Truth.Unknown
          case tpe               => truth(anyMatches(classes, tpe, facts))
        }
    case Predicate.TypeOf(classes) =>
      val id = Operand.id(instruction.operands(position))
      if (facts.definition(id) == null) Truth.Unknown
      else truth(anyMatches(classes, facts.typeOf(id), facts))
    case Predicate.SizeT =>
      facts.typeOf(operandTypeId(instruction.operands(position), facts)) match {
        case SPIRVType.Integer(width, _) =>
          facts.addressingModel match {
            case AddressingModel.Physical32 => truth(width == 32L)
            case AddressingModel.Physical64 => truth(width == 64L)
            case _                          => Truth.Unknown
          }
        case SPIRVType.Unknown => Truth.Unknown
        case _                 => Truth.False
      }
    case Predicate.ScalarComponent =>
      val id = Operand.id(instruction.operands(position))
      if (facts.definition(id) == null) Truth.Unknown
      else {
        val tpe = facts.typeOf(id)
        truth(tpe.isScalar ||
          (facts.hasCapability(Capability.MaskedGatherScatterINTEL.toLong) && isTypedPointer(tpe)))
      }
    case Predicate.PointerStorageClassMatches(operand) =>
      val storage =
        if (operand >= 0 && operand < instruction.operands.length)
          Operand.unsigned(instruction.operands(operand))
        else -1L
      facts.typeOf(operandTypeId(instruction.operands(position), facts)) match {
        case SPIRVType.Pointer(storageClass, _) =>
          if (storage < 0L) Truth.Unknown else truth(storageClass == storage)
        case SPIRVType.UntypedPointer(storageClass) =>
          if (storage < 0L) Truth.Unknown else truth(storageClass == storage)
        case _ => Truth.Unknown
      }
    case Predicate.IntegerSignedness(values) =>
      scalarOf(facts.typeOf(operandTypeId(instruction.operands(position), facts)), facts) match {
        case SPIRVType.Integer(_, signedness) => truth(values.contains(signedness))
        case _                                => Truth.Unknown
      }
    case Predicate.ComponentWidth(values) =>
      componentWidth(facts.typeOf(operandTypeId(instruction.operands(position), facts)), facts) match {
        case -1L   => Truth.Unknown
        case width => truth(values.contains(width))
      }
    case Predicate.PointerStorageClass(values) =>
      facts.typeOf(operandTypeId(instruction.operands(position), facts)) match {
        case SPIRVType.Pointer(storage, _)     => truth(values.contains(storage))
        case SPIRVType.UntypedPointer(storage) => truth(values.contains(storage))
        case _                                 => Truth.Unknown
      }
    case Predicate.FixedSize =>
      val id = Operand.id(instruction.operands(position))
      if (facts.definition(id) == null) Truth.Unknown else truth(fixedSize(facts, id))
    case Predicate.PointeeFixedSize =>
      val typeId = typeIdOf(facts, Operand.id(instruction.operands(position)))
      if (typeId < 0) Truth.Unknown
      else
        facts.typeOf(typeId) match {
          case SPIRVType.Pointer(_, pointee) => truth(fixedSize(facts, pointee))
          case _                             => Truth.Unknown
        }
    case Predicate.ComponentRange(first, second) =>
      val total = componentCount(facts, instruction.operands, first) +
        componentCount(facts, instruction.operands, second)
      val value = Operand.unsigned(instruction.operands(position))
      if (total < 0) Truth.Unknown else truth(value == 0xffffffffL || value < total.toLong)
    case Predicate.ComponentCount(resultType, componentsFrom) =>
      val typeId = typeIdOf(facts, idAt(instruction.operands, resultType))
      facts.typeOf(typeId) match {
        case SPIRVType.Vector(_, count) => truth(instruction.operands.length - componentsFrom == count.toInt)
        case _                          => Truth.Unknown
      }
    case Predicate.ComponentCountEquals(literal, reference) =>
      val typeId = resolve(reference, instruction, facts)
      facts.typeOf(typeId) match {
        case SPIRVType.Vector(_, count) =>
          if (literal < 0 || literal >= instruction.operands.length) Truth.Unknown
          else truth(Operand.unsigned(instruction.operands(literal)) == count)
        case _ => Truth.Unknown
      }
    case Predicate.CopySize =>
      val id = Operand.id(instruction.operands(position))
      if (facts.definition(id) == null) Truth.Unknown else truth(copySizeHolds(facts, id))
    case Predicate.IntegerType(width, signedness) =>
      val id = Operand.id(instruction.operands(position))
      if (facts.definition(id) == null) Truth.Unknown
      else
        facts.typeOf(id) match {
          case SPIRVType.Integer(actualWidth, actualSignedness) =>
            truth(actualWidth == width && actualSignedness == signedness)
          case _ => Truth.False
        }
    case Predicate.SameAsResult =>
      val value  = denotedType(facts, instruction.operands(position))
      val result = resultType(facts, instruction)
      if (value == SPIRVType.Unknown || result == SPIRVType.Unknown) Truth.Unknown else truth(value == result)
    case Predicate.SameShapeAsResult =>
      val value  = denotedType(facts, instruction.operands(position))
      val result = resultType(facts, instruction)
      if (value == SPIRVType.Unknown || result == SPIRVType.Unknown) Truth.Unknown
      else
        truth(
          shapeCount(value) == shapeCount(result) &&
            componentWidth(shapeComponent(facts, value), facts) ==
            componentWidth(shapeComponent(facts, result), facts)
        )
    case Predicate.Shape(classes, components, widths, signedness) =>
      val tpe = denotedType(facts, instruction.operands(position))
      if (tpe == SPIRVType.Unknown) Truth.Unknown
      else shapeMatches(facts, tpe, classes, components, widths, signedness)
    case Predicate.ArrayOf(classes, widths) =>
      arrayOfHolds(classes, widths, instruction, position, facts)
    case Predicate.CooperativeMatrixArrayLength(matrix, extracting) =>
      cooperativeMatrixArrayLengthHolds(facts, instruction, position, matrix, extracting)
    case Predicate.TypeShape(reference, classes, components, widths, signedness) =>
      val typeId = resolve(reference, instruction, facts)
      if (typeId <= 0) Truth.Unknown
      else shapeMatches(facts, facts.typeOf(typeId), classes, components, widths, signedness)
    case Predicate.IsConstant =>
      val id = Operand.id(instruction.operands(position))
      if (facts.definition(id) == null) Truth.Unknown
      else
        facts.definition(id) match {
          case Instruction.Constant(_, _, _) => Truth.True
          case _                             => Truth.False
        }
  }

  private type MemoryFact = Predicate.Scope.type | Predicate.MemorySemantics.type | Predicate.HasCapability |
    Predicate.HasExtension | Predicate.MemoryModelIs | Predicate.ScopeIs | Predicate.MemorySemanticsAtMostOne |
    Predicate.MemorySemanticsExcludes | Predicate.MemorySemanticsHasAny | Predicate.MaskImplies |
    Predicate.MaskImpliesNot | Predicate.MaskExcludes | Predicate.MaskRequires | Predicate.MaskedPointerStorageClass |
    Predicate.VersionAtLeast

  private def holdsMemory(
      predicate: MemoryFact,
      instruction: Instruction,
      position: Int,
      facts: ModuleFacts
  ): Truth = predicate match {
    case Predicate.Scope =>
      integer32Constant(facts, Operand.id(instruction.operands(position))) { value =>
        value >= 0 && value < 64 && (facts.scopes & (1L << value)) != 0
      }
    case Predicate.MemorySemantics =>
      integer32Constant(facts, Operand.id(instruction.operands(position)))(value =>
        (value & ~facts.memorySemanticsBits) == 0L
      )
    case Predicate.HasCapability(capability) => truth(facts.hasCapability(capability))
    case Predicate.HasExtension(name)        => truth(facts.hasExtension(name))
    case Predicate.MemoryModelIs(values)     => truth(values.contains(facts.memoryModel.toLong))
    case Predicate.ScopeIs(values)           =>
      val value = facts.constant(Operand.id(instruction.operands(position)))
      if (value == ModuleFacts.NoConstant) Truth.Unknown else truth(values.contains(value))
    case Predicate.MemorySemanticsAtMostOne(bits) =>
      val value = facts.constant(Operand.id(instruction.operands(position)))
      if (value == ModuleFacts.NoConstant) Truth.Unknown else truth(java.lang.Long.bitCount(value & bits) <= 1)
    case Predicate.MemorySemanticsExcludes(bits) =>
      val value = facts.constant(Operand.id(instruction.operands(position)))
      if (value == ModuleFacts.NoConstant) Truth.Unknown else truth((value & bits) == 0L)
    case Predicate.MemorySemanticsHasAny(bits) =>
      val value = facts.constant(Operand.id(instruction.operands(position)))
      if (value == ModuleFacts.NoConstant) Truth.Unknown else truth((value & bits) != 0L)
    case Predicate.MaskImplies(bit, required) =>
      val mask = Operand.unsigned(instruction.operands(position))
      truth((mask & bit) == 0L || (mask & required) == required)
    case Predicate.MaskImpliesNot(bit, excluded) =>
      val mask = Operand.unsigned(instruction.operands(position))
      truth((mask & bit) == 0L || (mask & excluded) == 0L)
    case Predicate.MaskExcludes(bit) => truth((Operand.unsigned(instruction.operands(position)) & bit) == 0L)
    case Predicate.MaskRequires(bit, reference, checks) =>
      val mask = Operand.unsigned(instruction.operands(position))
      if ((mask & bit) == 0L) Truth.True
      else {
        val typeId = resolve(reference, instruction, facts)
        if (typeId <= 0) Truth.Unknown
        else {
          val checked = componentTypeId(facts, typeId)
          checks.foldLeft(Truth.True: Truth)((held, check) =>
            held.and(typeHolds(check, facts.typeOf(checked), facts))
          )
        }
      }
    case Predicate.MaskedPointerStorageClass(pointer, bit, classes) =>
      val mask = Operand.unsigned(instruction.operands(position))
      if ((mask & bit) == 0L) Truth.True
      else if (pointer < 0 || pointer >= instruction.operands.length) Truth.Unknown
      else
        facts.typeOf(operandTypeId(instruction.operands(pointer), facts)) match {
          case SPIRVType.Pointer(storage, _)     => truth(classes.contains(storage))
          case SPIRVType.UntypedPointer(storage) => truth(classes.contains(storage))
          case _                                 => Truth.Unknown
        }
    case Predicate.VersionAtLeast(major, minor) => truth(facts.version >= major * 256 + minor)
  }

  private type MiscFact = Predicate.OneOf | Predicate.EnumerantParameters | Predicate.EnumerantParameterKinds |
    Predicate.StorageClassIs | Predicate.NotOneOf | Predicate.AcyclicCallGraph.type |
    Predicate.ContinuedConstituents.type | Predicate.PairTypeMatchesResult | Predicate.SparseResidentCode.type

  private def holdsMisc(
      predicate: MiscFact,
      instruction: Instruction,
      index: Int,
      position: Int,
      facts: ModuleFacts
  ): Truth = predicate match {
    case Predicate.OneOf(values)            => truth(values.contains(Operand.unsigned(instruction.operands(position))))
    case Predicate.EnumerantParameters(ids) => enumerantParameters(ids, instruction.operands(position))
    case Predicate.EnumerantParameterKinds(kinds, nonEmpty) =>
      enumerantParameterKinds(kinds, nonEmpty, instruction.operands(position))
    case Predicate.StorageClassIs(values) =>
      truth(values.contains(Operand.unsigned(instruction.operands(position))))
    case Predicate.NotOneOf(values) => truth(!values.contains(Operand.unsigned(instruction.operands(position))))
    case Predicate.AcyclicCallGraph =>
      val entry = Operand.id(instruction.operands(position))
      if (!facts.isDefined(entry)) Truth.Unknown
      else facts.recursion(entry) match {
        case None    => Truth.True
        case Some(_) => Truth.False
      }
    case Predicate.ContinuedConstituents =>
      continuedConstituentsHolds(facts, instruction, index, position)
    case Predicate.PairTypeMatchesResult(pairsFrom) =>
      if (position < pairsFrom || (position - pairsFrom) % 2 == 0) Truth.True
      else {
        val value  = denotedType(facts, instruction.operands(position))
        val result = resultType(facts, instruction)
        if (value == SPIRVType.Unknown || result == SPIRVType.Unknown) Truth.Unknown else truth(value == result)
      }
    case Predicate.SparseResidentCode =>
      sparseResidentCode(facts, Operand.id(instruction.operands(position)))
  }

  private type CompositeFact = Predicate.All | Predicate.AnyOf | Predicate.Not | Predicate.Implies

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def holdsComposite(
      predicate: CompositeFact,
      instruction: Instruction,
      index: Int,
      position: Int,
      facts: ModuleFacts,
      fields: Array[Int]
  ): Truth = predicate match {
    case Predicate.All(predicates) =>
      var at   = 0
      var held = Truth.True
      while (at < predicates.length && held != Truth.False) {
        held = held.and(holds(predicates(at), instruction, index, position, facts, fields))
        at += 1
      }
      held
    case Predicate.AnyOf(predicates) =>
      var at   = 0
      var held = Truth.False
      while (at < predicates.length && held != Truth.True) {
        held = held.or(holds(predicates(at), instruction, index, position, facts, fields))
        at += 1
      }
      held
    case Predicate.Not(predicate) =>
      holds(predicate, instruction, index, position, facts, fields).not
    case Predicate.Implies(condition, consequence) =>
      holds(
        condition,
        instruction,
        index,
        position,
        facts,
        fields
      ).implies(holds(consequence, instruction, index, position, facts, fields))
  }

  private type RelationFact = Predicate.Relates | Predicate.AtLeast | Predicate.AtLeastValue | Predicate.Relation |
    Predicate.Walk

  private def holdsRelation(
      predicate: RelationFact,
      instruction: Instruction,
      position: Int,
      facts: ModuleFacts
  ): Truth = predicate match {
    case Predicate.Relates(left, right, aspect, equal) =>
      aspect match {
        case TypeAspect.Logical =>
          val l = resolve(left, instruction, facts)
          val r = resolve(right, instruction, facts)
          if (l <= 0 || r <= 0) Truth.Unknown
          else truth(logicallyMatches(facts, l, r) == equal)
        case _ =>
          val l = aspectValue(aspect, resolve(left, instruction, facts), facts)
          val r = aspectValue(aspect, resolve(right, instruction, facts), facts)
          if (l < 0L || r < 0L) Truth.Unknown else truth(if (equal) l == r else l != r)
      }
    case Predicate.AtLeast(left, right, aspect) =>
      val l = aspectValue(aspect, resolve(left, instruction, facts), facts)
      val r = aspectValue(aspect, resolve(right, instruction, facts), facts)
      if (l < 0L || r < 0L) Truth.Unknown else truth(l >= r)
    case Predicate.AtLeastValue(left, aspect, value) =>
      val l = aspectValue(aspect, resolve(left, instruction, facts), facts)
      if (l < 0L) Truth.Unknown else truth(l >= value)
    case Predicate.Relation(relation) => relationHolds(relation, instruction.operands, position, facts)
    case Predicate.Walk(walk)         => walkHolds(walk, instruction.operands, position, facts)
  }

  private type DecorationFact = Predicate.DecorationIs | Predicate.DecorationTarget | Predicate.DecorationExclusive |
    Predicate.PositiveStride | Predicate.ExplicitMemberDecoration | Predicate.ExplicitMatrixStride.type |
    Predicate.ExplicitMatrixMajor.type | Predicate.ExplicitArrayStride.type | Predicate.ExplicitLayoutNoOverlap.type |
    Predicate.ExplicitDistinctOffsets.type | Predicate.BlockPointerArrayStride.type | Predicate.BlockNotNested.type

  private def holdsDecoration(
      predicate: DecorationFact,
      instruction: Instruction,
      position: Int,
      facts: ModuleFacts
  ): Truth = predicate match {
    case Predicate.DecorationIs(values) =>
      truth(values.contains(Operand.unsigned(instruction.operands(position))))
    case Predicate.DecorationTarget(decoration, subjects) =>
      decorationTarget(instruction, Operand.unsigned(instruction.operands(position)), decoration, subjects, facts)
    case Predicate.DecorationExclusive(group) =>
      decorationExclusive(instruction, Operand.unsigned(instruction.operands(position)), group, facts)
    case Predicate.PositiveStride(decoration)           => positiveStride(instruction.operands(position), decoration)
    case Predicate.ExplicitMemberDecoration(decoration) =>
      structMember(instruction, position, facts)((struct, member, _) =>
        truth(facts.decorations.hasMember(struct, member, decoration))
      )
    case Predicate.ExplicitMatrixStride =>
      structMember(instruction, position, facts)((struct, member, memberType) =>
        if (memberType <= 0) Truth.Unknown
        else if (!facts.isMatrixMember(memberType)) Truth.True
        else truth(facts.decorations.hasMember(struct, member, Decoration.MatrixStride))
      )
    case Predicate.ExplicitMatrixMajor =>
      structMember(instruction, position, facts)((struct, member, memberType) =>
        if (memberType <= 0) Truth.Unknown
        else if (!facts.isMatrixMember(memberType)) Truth.True
        else
          truth(
            facts.decorations.hasMember(struct, member, Decoration.RowMajor) ||
              facts.decorations.hasMember(struct, member, Decoration.ColMajor)
          )
      )
    case Predicate.ExplicitArrayStride     => explicitArrayStride(instruction, facts)
    case Predicate.ExplicitLayoutNoOverlap => noOverlap(instruction, position, facts)
    case Predicate.ExplicitDistinctOffsets => distinctOffsets(instruction, position, facts)
    case Predicate.BlockPointerArrayStride => blockPointerArrayStride(instruction, facts)
    case Predicate.BlockNotNested          =>
      blockNotNested(instruction, Operand.unsigned(instruction.operands(position)), facts)
  }

  private def enumerantParameters(ids: Boolean, operand: Operand): Truth =
    Instruction.operandKinds.get(operand.kind)
      .flatMap(_.enumerants.find(_.value == Operand.unsigned(operand)))
      .fold(Truth.Unknown) { enumerant =>
        val parameters = enumerant.parameterKinds
        truth(
          if (ids) parameters.nonEmpty && parameters.forall(_.category == OperandKind.Category.Id)
          else parameters.forall(_.category != OperandKind.Category.Id)
        )
      }

  private def enumerantParameterKinds(kinds: Vec[String], nonEmpty: Boolean, operand: Operand): Truth =
    Instruction.operandKinds.get(operand.kind)
      .flatMap(_.enumerants.find(_.value == Operand.unsigned(operand)))
      .fold(Truth.Unknown) { enumerant =>
        val parameters = enumerant.parameterKinds
        truth(
          (parameters.nonEmpty || !nonEmpty) &&
            parameters.forall(parameter => kinds.contains(parameter.toString))
        )
      }

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  private def imageHolds(predicate: Predicate.Image, tpe: SPIRVType, facts: ModuleFacts): Truth = {
    val Predicate.Image(throughSampledImage, dims, sampled, ms, arrayed, pointer) = predicate
    if (tpe == SPIRVType.Unknown) Truth.Unknown
    else if (pointer && !isTypedPointer(tpe)) Truth.False
    else {
      val base =
        if (!pointer) tpe
        else
          tpe match {
            case SPIRVType.Pointer(_, target) => facts.typeOf(target)
            case _                            => SPIRVType.Unknown
          }
      if (base == SPIRVType.Unknown) Truth.Unknown
      else {
        val image = imageType(facts, base, throughSampledImage)
        truth(
          image != null &&
            (dims.isEmpty || dims.contains(image.dim)) &&
            (sampled.isEmpty || sampled.contains(image.sampled)) &&
            (ms.isEmpty || ms.contains(image.ms)) &&
            (arrayed.isEmpty || arrayed.contains(image.arrayed))
        )
      }
    }
  }

  private def pointerHolds(
      storageClasses: Vec[Long],
      pointeeClasses: Vec[TypeClass],
      instruction: Instruction,
      position: Int,
      facts: ModuleFacts
  ): Truth =
    denotedType(facts, instruction.operands(position)) match {
      case SPIRVType.Pointer(storageClass, target) =>
        (if (storageClasses.isEmpty || storageClasses.contains(storageClass)) Truth.True else Truth.False)
          .and(truth(pointeeClasses.isEmpty || anyMatches(pointeeClasses, facts.typeOf(target), facts)))
      case SPIRVType.UntypedPointer(storageClass) =>
        (if (storageClasses.isEmpty || storageClasses.contains(storageClass)) Truth.True else Truth.False)
          .and(if (pointeeClasses.isEmpty) Truth.True else Truth.Unknown)
      case SPIRVType.Unknown => Truth.Unknown
      case _                 => Truth.False
    }

  private type OperandFact = Predicate.Constituents | Predicate.IdClassOf | Predicate.ConstantInteger.type |
    Predicate.ConstantValueIn | Predicate.Present | Predicate.OperandOneOf | Predicate.MaskAtMostOne |
    Predicate.PairDeclares |
    Predicate.ArgumentMatchesFunction | Predicate.ImageCoordinateAtLeast | Predicate.MaskParameter |
    Predicate.ResultMember | Predicate.IsEntryPoint.type | Predicate.Concrete.type

  private def holdsOperandFact(
      predicate: OperandFact,
      instruction: Instruction,
      position: Int,
      facts: ModuleFacts,
      fields: Array[Int]
  ): Truth = predicate match {
    case Predicate.Constituents(aspect) =>
      constituentsHolds(aspect, instruction, position, facts, fields, resultType(facts, instruction))
    case Predicate.IdClassOf(classes) =>
      val id = Operand.id(instruction.operands(position))
      if (!facts.isDefined(id)) Truth.Unknown
      else idClassOf(facts, id).fold(Truth.False)(cls => truth(classes.contains(cls)))
    case Predicate.ConstantInteger =>
      constantInteger(facts, Operand.id(instruction.operands(position))).fold(Truth.False)(_ => Truth.True)
    case Predicate.ConstantValueIn(values) =>
      constantInteger(facts, Operand.id(instruction.operands(position))) match {
        case None          => Truth.False
        case Some(None)    => Truth.Unknown
        case Some(Some(v)) => truth(values.contains(v))
      }
    case Predicate.Present(operand) =>
      truth(fieldPresent(fields, operand))
    case Predicate.OperandOneOf(operand, values) =>
      if (operand >= 0 && operand < instruction.operands.length)
        truth(values.contains(Operand.unsigned(instruction.operands(operand))))
      else Truth.Unknown
    case Predicate.IsEntryPoint =>
      val id = Operand.id(instruction.operands(position))
      if (!facts.isDefined(id)) Truth.Unknown else truth(facts.isEntryPoint(id))
    case Predicate.Concrete            => concrete(facts, Operand.id(instruction.operands(position)))
    case Predicate.MaskAtMostOne(bits) =>
      val mask = Operand.unsigned(instruction.operands(position))
      truth(java.lang.Long.bitCount(mask & bits.foldLeft(0L)((all, bit) => all | bit)) <= 1)
    case Predicate.PairDeclares(opcodes) =>
      val words = instruction.operands(position).words
      val id    = words(words.length - 1).raw
      if (!facts.isDefined(id)) Truth.Unknown
      else truth(opcodes.contains(facts.definition(id).definition.opcode.raw))
    case Predicate.ImageCoordinateAtLeast(imageIndex, extra) =>
      val coordinate = denotedType(facts, instruction.operands(position))
      Option(operandImage(facts, instruction, imageIndex)) match {
        case None        => Truth.Unknown
        case Some(image) =>
          shapeComponent(facts, coordinate) match {
            case SPIRVType.Integer(_, _) | SPIRVType.Floating(_, _) =>
              truth(shapeCount(coordinate) >= dimensionComponents(image) + extra)
            case _ => Truth.Unknown
          }
      }
    case Predicate.MaskParameter(bit, parameter, checks) =>
      maskParameterId(instruction.operands(position), bit, parameter) match {
        case None     => Truth.True
        case Some(id) =>
          checks.foldLeft(Truth.True: Truth)((held, check) => held.and(maskParameterHolds(check, id, facts)))
      }
    case Predicate.ResultMember(index, checks) =>
      val member = resolve(TypeRef.ResultStructMember(index), instruction, facts)
      if (member < 0) Truth.Unknown
      else
        checks.foldLeft(Truth.True: Truth)((held, check) => held.and(typeHolds(check, facts.typeOf(member), facts)))
    case Predicate.ArgumentMatchesFunction(function, argumentsFrom, parametersFrom) =>
      argumentMatches(facts, instruction.operands, position, function, argumentsFrom, parametersFrom)
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  private def holdsImageOperand(
      predicate: Predicate,
      instruction: Instruction,
      position: Int,
      facts: ModuleFacts
  ): Truth =
    predicate match {
      case Predicate.ImageCoordinate(imageIndex, integer, extra) =>
        val coordinate = denotedType(facts, instruction.operands(position))
        val image      = operandImage(facts, instruction, imageIndex)
        if (coordinate == SPIRVType.Unknown || image == null) Truth.Unknown
        else {
          val component = shapeComponent(facts, coordinate)
          val classOk   = component match {
            case SPIRVType.Integer(_, _)  => true
            case SPIRVType.Floating(_, _) => !integer
            case _                        => false
          }
          truth(classOk && shapeCount(coordinate) == dimensionComponents(image) + extra)
        }
      case Predicate.ComponentOfImage(valueIndex, imageIndex) =>
        val value =
          if (valueIndex < 0) resultType(facts, instruction)
          else if (valueIndex < instruction.operands.length) denotedType(facts, instruction.operands(valueIndex))
          else SPIRVType.Unknown
        val image = operandImage(facts, instruction, imageIndex)
        if (value == SPIRVType.Unknown || image == null) Truth.Unknown
        else {
          val sampled = facts.typeOf(image.sampledType)
          if (sampled == SPIRVType.Unknown || sampled == SPIRVType.Void) Truth.Unknown
          else truth(componentType(facts, value) == sampled)
        }
      case Predicate.ImageFormat(values) =>
        val image = operandImage(facts, instruction, position)
        if (image == null) Truth.Unknown else truth(values.contains(image.format))
      case Predicate.ResultComponentsOfImage(imageIndex) =>
        val image  = operandImage(facts, instruction, imageIndex)
        val result = resultType(facts, instruction)
        if (image == null || result == SPIRVType.Unknown) Truth.Unknown
        else {
          val expected = queryComponents(image)
          shapeComponent(facts, result) match {
            case SPIRVType.Integer(_, _) if expected >= 0L => truth(shapeCount(result) == expected)
            case _                                         => Truth.Unknown
          }
        }
      case Predicate.ImageOfResult(imageIndex) =>
        val result = Operand.resultType(instruction)
        if (result == 0 || imageIndex < 0 || imageIndex >= instruction.operands.length) Truth.Unknown
        else if (!isImageType(facts.typeOf(result))) Truth.Unknown
        else
          denotedType(facts, instruction.operands(imageIndex)) match {
            case SPIRVType.SampledImage(image) => truth(image == result)
            case _                             => Truth.Unknown
          }
      case Predicate.ImageTypeMatches(imageIndex, depthMayDiffer) =>
        val result = Operand.resultType(instruction)
        val image  = Option(operandImage(facts, instruction, imageIndex))
        facts.typeOf(result) match {
          case SPIRVType.SampledImage(expected) =>
            (facts.typeOf(expected), image) match {
              case (sampled: SPIRVType.Image, Some(actual)) =>
                truth(imageOperandsMatch(facts, sampled, actual, compareDepth = !depthMayDiffer))
              case _ => Truth.Unknown
            }
          case _ => Truth.Unknown
        }
      case _ => Truth.Unknown
    }

  private final val UnknownType = -1
  private final val InvalidWalk = -2

  private def idAt(operands: Vec[Operand], position: Int): Int =
    if (position >= 0 && position < operands.length) Operand.id(operands(position)) else 0

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  private def typeIdOf(facts: ModuleFacts, id: Int): Int =
    if (id <= 0) UnknownType
    else if (facts.isType(id)) id
    else {
      val definition = facts.definition(id)
      if (definition == null) UnknownType else Operand.resultType(definition)
    }

  private def sameType(facts: ModuleFacts, left: Int, right: Int): Boolean =
    left < 0 || right < 0 || left == right || facts.typeOf(left) == facts.typeOf(right)

  private def imageOperandsMatch(
      facts: ModuleFacts,
      expected: SPIRVType.Image,
      actual: SPIRVType.Image,
      compareDepth: Boolean
  ): Boolean =
    sameType(facts, expected.sampledType, actual.sampledType) &&
      expected.dim == actual.dim &&
      expected.arrayed == actual.arrayed &&
      expected.ms == actual.ms &&
      expected.sampled == actual.sampled &&
      expected.format == actual.format &&
      (!compareDepth || expected.depth == actual.depth)

  private def relationHolds(
      relation: TypeRelation,
      operands: Vec[Operand],
      position: Int,
      facts: ModuleFacts
  ): Truth = {
    val mine = typeIdOf(facts, idAt(operands, position))
    relation match {
      case TypeRelation.SameAs(other) =>
        val theirs = typeIdOf(facts, idAt(operands, other))
        if (mine < 0 || theirs < 0) Truth.Unknown else truth(sameType(facts, mine, theirs))
      case TypeRelation.PointeeOf(other) =>
        facts.typeOf(mine) match {
          case SPIRVType.Pointer(_, pointee) =>
            val theirs = typeIdOf(facts, idAt(operands, other))
            if (theirs < 0) Truth.Unknown else truth(sameType(facts, pointee, theirs))
          case _ => Truth.Unknown
        }
      case TypeRelation.PointsToSame(other) =>
        val theirs = facts.typeOf(typeIdOf(facts, idAt(operands, other)))
        facts.typeOf(mine) match {
          case SPIRVType.Pointer(_, left) =>
            theirs match {
              case SPIRVType.Pointer(_, right) => truth(left == right && facts.typeOf(left) != SPIRVType.Void)
              case _                           => truth(facts.typeOf(left) != SPIRVType.Void)
            }
          case SPIRVType.UntypedPointer(_) =>
            theirs match {
              case SPIRVType.Pointer(_, right) => truth(facts.typeOf(right) != SPIRVType.Void)
              case _                           => Truth.Unknown
            }
          case _ => Truth.Unknown
        }
      case TypeRelation.ComponentOf(other) =>
        val theirs = facts.typeOf(typeIdOf(facts, idAt(operands, other)))
        facts.typeOf(mine) match {
          case SPIRVType.Vector(left, _) =>
            theirs match {
              case SPIRVType.Vector(right, _) => truth(left == right)
              case _                          => Truth.Unknown
            }
          case SPIRVType.Unknown => Truth.Unknown
          case _                 => Truth.False
        }
      case TypeRelation.SameAsPointeeOf(other) =>
        facts.typeOf(typeIdOf(facts, idAt(operands, other))) match {
          case SPIRVType.Pointer(_, pointee) =>
            if (mine < 0) Truth.Unknown else truth(sameType(facts, mine, pointee))
          case _ => Truth.Unknown
        }
      case TypeRelation.StorageClassIs(other) =>
        val theirs = storageClassAt(facts, operands, other)
        val here   = storageClassAt(facts, operands, position)
        if (here < 0 || theirs < 0) Truth.Unknown else truth(here == theirs)
      case TypeRelation.StorageClassIn(values) =>
        val here = storageClassAt(facts, operands, position)
        if (here < 0) Truth.Unknown else truth(values.contains(here.toLong))
      case TypeRelation.OneTyped(other) =>
        val theirs = facts.typeOf(typeIdOf(facts, idAt(operands, other)))
        facts.typeOf(mine) match {
          case SPIRVType.Pointer(_, _)     => Truth.True
          case SPIRVType.UntypedPointer(_) =>
            theirs match {
              case SPIRVType.Pointer(_, _)     => Truth.True
              case SPIRVType.UntypedPointer(_) => Truth.False
              case _                           => Truth.Unknown
            }
          case _ => Truth.Unknown
        }
      case TypeRelation.SamePointerType(other) =>
        val otherId = typeIdOf(facts, idAt(operands, other))
        facts.typeOf(mine) match {
          case SPIRVType.Pointer(_, _) =>
            facts.typeOf(otherId) match {
              case SPIRVType.Pointer(_, _)     => truth(sameType(facts, mine, otherId))
              case SPIRVType.UntypedPointer(_) => Truth.True
              case _                           => Truth.Unknown
            }
          case SPIRVType.UntypedPointer(_) =>
            facts.typeOf(otherId) match {
              case SPIRVType.Pointer(_, _) | SPIRVType.UntypedPointer(_) => Truth.True
              case _                                                     => Truth.Unknown
            }
          case SPIRVType.Unknown => Truth.Unknown
          case _                 => Truth.False
        }
    }
  }

  private def storageClassAt(facts: ModuleFacts, operands: Vec[Operand], position: Int): Int =
    if (position < 0 || position >= operands.length) -1
    else {
      val operand = operands(position)
      if (operand.kind == OperandKind.StorageClass) Operand.unsigned(operand).toInt
      else
        facts.typeOf(typeIdOf(facts, Operand.id(operand))) match {
          case SPIRVType.Pointer(storageClass, _)     => storageClass.toInt
          case SPIRVType.UntypedPointer(storageClass) => storageClass.toInt
          case _                                      => -1
        }
    }

  private def walkHolds(walk: TypeWalk, operands: Vec[Operand], position: Int, facts: ModuleFacts): Truth =
    walk match {
      case TypeWalk.Member(base, pointee, indexesFrom, strict) =>
        val start = startType(facts, operands, base, pointee)
        if (start < 0) Truth.Unknown
        else {
          val reached = walkType(facts, operands, start, indexesFrom, operands.length, strict)
          if (reached < 0) Truth.Unknown
          else {
            val mine = typeIdOf(facts, idAt(operands, position))
            if (mine < 0) Truth.Unknown else truth(sameType(facts, mine, reached))
          }
        }
      case TypeWalk.PointerMember(base, pointee, indexesFrom) =>
        val start = startType(facts, operands, base, pointee)
        if (start < 0) Truth.Unknown
        else {
          val reached = walkType(facts, operands, start, indexesFrom, operands.length, strict = false)
          if (reached < 0) Truth.Unknown
          else
            facts.typeOf(typeIdOf(facts, idAt(operands, position))) match {
              case SPIRVType.Pointer(_, resultPointee) => truth(sameType(facts, resultPointee, reached))
              case _                                   => Truth.Unknown
            }
        }
      case TypeWalk.Index(base, pointee, indexesFrom, strict) =>
        val start = startType(facts, operands, base, pointee)
        if (start < 0) Truth.Unknown
        else {
          val reached = walkType(facts, operands, start, indexesFrom, position, strict)
          if (reached < 0) Truth.Unknown
          else truth(indexHolds(facts, operands(position), reached, strict))
        }
      case TypeWalk.StructureIndex(base, pointee, indexesFrom) =>
        val start = startType(facts, operands, base, pointee)
        if (start < 0) Truth.Unknown
        else {
          val reached = walkType(facts, operands, start, indexesFrom, position, strict = false)
          if (reached < 0) Truth.Unknown
          else
            facts.typeOf(reached) match {
              case SPIRVType.Struct(members) => truth(structureIndexHolds(facts, operands(position), members.length))
              case SPIRVType.Unknown         => Truth.Unknown
              case _                         => Truth.True
            }
        }
      case TypeWalk.LastMember(base) =>
        facts.typeOf(typeIdOf(facts, idAt(operands, base))) match {
          case SPIRVType.Struct(members) => truth(Operand.unsigned(operands(position)) == members.length - 1)
          case SPIRVType.Unknown         => Truth.Unknown
          case SPIRVType.Opaque(_)       => Truth.Unknown
          case _                         => Truth.False
        }
    }

  private def startType(facts: ModuleFacts, operands: Vec[Operand], base: Int, pointee: Boolean): Int = {
    val baseType = typeIdOf(facts, idAt(operands, base))
    if (baseType < 0 || !pointee) baseType
    else
      facts.typeOf(baseType) match {
        case SPIRVType.Pointer(_, pointeeId) => pointeeId
        case _                               => UnknownType
      }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def walkType(
      facts: ModuleFacts,
      operands: Vec[Operand],
      start: Int,
      indexesFrom: Int,
      end: Int,
      strict: Boolean
  ): Int = {
    var current = start
    var index   = indexesFrom
    var outcome = 0
    while (index < end && outcome == 0) {
      val operand = operands(index)
      if (!indexIsInteger(facts, operand)) outcome = UnknownType
      else
        facts.typeOf(current) match {
          case SPIRVType.Vector(component, count) =>
            if (strict && !indexInRange(facts, operand, count)) outcome = InvalidWalk else current = component
          case SPIRVType.Matrix(column, count) =>
            if (strict && !indexInRange(facts, operand, count)) outcome = InvalidWalk else current = column
          case SPIRVType.Array(element, length) =>
            if (strict && !indexInArray(facts, operand, length)) outcome = InvalidWalk
            else current = element
          case SPIRVType.RuntimeArray(element) => current = element
          case SPIRVType.Opaque(_)             => outcome = UnknownType
          case SPIRVType.Struct(members)       =>
            if (!indexIsConstant(facts, operand)) outcome = UnknownType
            else {
              val value = indexValue(facts, operand)
              if (value >= 0 && value < members.length) current = members(value.toInt) else outcome = InvalidWalk
            }
          case _ => outcome = InvalidWalk
        }
      index += 1
    }
    if (outcome == 0) current else outcome
  }

  private def indexHolds(facts: ModuleFacts, operand: Operand, currentType: Int, strict: Boolean): Boolean =
    if (!indexIsInteger(facts, operand)) true
    else
      facts.typeOf(currentType) match {
        case SPIRVType.Struct(members)  => !strict || structureIndexHolds(facts, operand, members.length)
        case SPIRVType.Vector(_, count) => !strict || indexInRange(facts, operand, count)
        case SPIRVType.Matrix(_, count) => !strict || indexInRange(facts, operand, count)
        case SPIRVType.Array(_, length) => !strict || indexInArray(facts, operand, length)
        case SPIRVType.RuntimeArray(_)  => true
        case SPIRVType.Opaque(_)        => true
        case SPIRVType.Unknown          => true
        case _                          => false
      }

  private def indexIsInteger(facts: ModuleFacts, operand: Operand): Boolean =
    if (operand.kind == OperandKind.LiteralInteger) true
    else
      facts.typeOf(typeIdOf(facts, Operand.id(operand))) match {
        case SPIRVType.Integer(_, _) => true
        case _                       => false
      }

  private def indexIsConstant(facts: ModuleFacts, operand: Operand): Boolean =
    operand.kind == OperandKind.LiteralInteger || hasConstantValue(facts, Operand.id(operand))

  private def structureIndexHolds(facts: ModuleFacts, operand: Operand, members: Int): Boolean =
    !indexIsInteger(facts, operand) || (indexIsConstant(facts, operand) && {
      val value = indexValue(facts, operand)
      value >= 0 && value < members
    })

  private def indexValue(facts: ModuleFacts, operand: Operand): Long =
    if (operand.kind == OperandKind.LiteralInteger) Operand.unsigned(operand)
    else constantValue(facts, Operand.id(operand))

  private def indexInRange(facts: ModuleFacts, operand: Operand, limit: Long): Boolean =
    !indexIsConstant(facts, operand) || {
      val value = indexValue(facts, operand)
      value >= 0 && value < limit
    }

  private def indexInArray(facts: ModuleFacts, operand: Operand, length: Int): Boolean =
    !hasConstantValue(facts, length) || indexInRange(facts, operand, constantValue(facts, length))

  private def hasConstantValue(facts: ModuleFacts, id: Int): Boolean = facts.definition(id) match {
    case Instruction.Constant(_, _, _)  => true
    case Instruction.ConstantNull(_, _) => true
    case _                              => false
  }

  private def constantValue(facts: ModuleFacts, id: Int): Long = facts.definition(id) match {
    case Instruction.Constant(_, _, value) =>
      Operand.unsigned(value) | (if (value.words.length > 1) value.words(1).toUnsigned.toLong << 32 else 0L)
    case _ => 0L
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def fixedSize(facts: ModuleFacts, typeId: Int): Boolean =
    facts.typeOf(typeId) match {
      case SPIRVType.RuntimeArray(_)      => false
      case SPIRVType.Array(element, _)    => fixedSize(facts, element)
      case SPIRVType.Vector(component, _) => fixedSize(facts, component)
      case SPIRVType.Matrix(column, _)    => fixedSize(facts, column)
      case SPIRVType.Struct(members)      =>
        var index = 0
        var fixed = true
        while (index < members.length && fixed) {
          fixed = fixedSize(facts, members(index))
          index += 1
        }
        fixed
      case _ => true
    }

  private def componentCount(facts: ModuleFacts, operands: Vec[Operand], position: Int): Int =
    facts.typeOf(typeIdOf(facts, idAt(operands, position))) match {
      case SPIRVType.Vector(_, count) => count.toInt
      case _                          => -1
    }

  private def copySizeHolds(facts: ModuleFacts, id: Int): Boolean =
    facts.typeOf(typeIdOf(facts, id)) match {
      case SPIRVType.Integer(width, signedness) =>
        if (!hasConstantValue(facts, id)) true
        else {
          val value = constantValue(facts, id)
          value != 0L && !(signedness == 1L && signBitSet(value, width))
        }
      case _ => true
    }

  private def signBitSet(value: Long, width: Long): Boolean =
    if (width >= 64L) value < 0L else ((value >>> (width - 1).toInt) & 1L) != 0L

  private def operandTypeId(operand: Operand, facts: ModuleFacts): Int =
    if (operand.kind == OperandKind.IdResultType) Operand.id(operand)
    else {
      val id = Operand.id(operand)
      if (!facts.isDefined(id)) -1 else Operand.resultType(facts.definition(id))
    }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def anyMatches(classes: Vec[TypeClass], tpe: SPIRVType, facts: ModuleFacts): Boolean = {
    var index = 0
    var found = false
    while (index < classes.length && !found) {
      found = classes(index).matches(tpe, facts.typeOf, facts.idBound)
      index += 1
    }
    found
  }

  private def resolve(ref: TypeRef, instruction: Instruction, facts: ModuleFacts): Int = ref match {
    case TypeRef.Result                    => declaredType(Operand.resultType(instruction), facts)
    case TypeRef.ResultComponent           => componentOf(resolve(TypeRef.Result, instruction, facts), facts)
    case TypeRef.ResultScalar              => scalarId(resolve(TypeRef.Result, instruction, facts), facts)
    case TypeRef.ResultStructMember(index) =>
      facts.typeOf(resolve(TypeRef.Result, instruction, facts)) match {
        case SPIRVType.Struct(members) => if (index >= 0 && index < members.length) members(index) else -1
        case _                         => -1
      }
    case TypeRef.ResultPointee =>
      facts.typeOf(resolve(TypeRef.Result, instruction, facts)) match {
        case SPIRVType.Pointer(_, pointee) => pointee
        case _                             => -1
      }
    case TypeRef.Operand(index) =>
      if (index >= 0 && index < instruction.operands.length)
        declaredType(operandTypeId(instruction.operands(index), facts), facts)
      else -1
    case TypeRef.OperandComponent(index) => componentOf(resolve(TypeRef.Operand(index), instruction, facts), facts)
    case TypeRef.OperandScalar(index)    => scalarId(resolve(TypeRef.Operand(index), instruction, facts), facts)
    case TypeRef.OperandPointee(index)   =>
      facts.typeOf(resolve(TypeRef.Operand(index), instruction, facts)) match {
        case SPIRVType.Pointer(_, pointee) => pointee
        case _                             => -1
      }
  }

  private def declaredType(id: Int, facts: ModuleFacts): Int = if (id > 0 && facts.isType(id)) id else -1

  private def componentOf(typeId: Int, facts: ModuleFacts): Int =
    if (typeId <= 0) -1
    else
      facts.typeOf(typeId) match {
        case SPIRVType.Vector(component, _) => component
        case SPIRVType.Matrix(column, _)    => column
        case _                              => -1
      }

  private def scalarId(typeId: Int, facts: ModuleFacts): Int = scalarId(typeId, facts, facts.idBound)

  private def scalarId(typeId: Int, facts: ModuleFacts, budget: Int): Int =
    if (typeId <= 0 || budget <= 0) -1
    else
      facts.typeOf(typeId) match {
        case SPIRVType.Vector(component, _) => scalarId(component, facts, budget - 1)
        case SPIRVType.Matrix(column, _)    => scalarId(column, facts, budget - 1)
        case SPIRVType.Bool | SPIRVType.Integer(_, _) | SPIRVType.Floating(_, _) => typeId
        case _                                                                   => -1
      }

  private def aspectValue(aspect: TypeAspect, typeId: Int, facts: ModuleFacts): Long =
    if (typeId <= 0) -1L
    else
      aspect match {
        case TypeAspect.Type =>
          facts.typeOf(typeId) match {
            case SPIRVType.UntypedPointer(_) => -1L
            case _                           => typeId.toLong
          }
        case TypeAspect.ComponentCount => componentCount(facts.typeOf(typeId))
        case TypeAspect.ComponentWidth => componentWidth(facts.typeOf(typeId), facts)
        case TypeAspect.TotalBits      =>
          val width = componentWidth(facts.typeOf(typeId), facts)
          val count = componentCount(facts.typeOf(typeId))
          if (width < 0L || count < 0L) -1L else width * count
        case TypeAspect.Logical => -1L
      }

  private def componentCount(tpe: SPIRVType): Long = tpe match {
    case SPIRVType.Vector(_, count)                                          => count
    case SPIRVType.Matrix(_, count)                                          => count
    case SPIRVType.Integer(_, _) | SPIRVType.Floating(_, _) | SPIRVType.Bool => 1L
    case _                                                                   => -1L
  }

  private def componentWidth(tpe: SPIRVType, facts: ModuleFacts): Long = componentWidth(tpe, facts, facts.idBound)

  private def componentWidth(tpe: SPIRVType, facts: ModuleFacts, budget: Int): Long =
    if (budget <= 0) -1L
    else
      tpe match {
        case SPIRVType.Integer(width, _)    => width
        case SPIRVType.Floating(width, _)   => width
        case SPIRVType.Vector(component, _) => componentWidth(facts.typeOf(component), facts, budget - 1)
        case SPIRVType.Matrix(column, _)    => componentWidth(facts.typeOf(column), facts, budget - 1)
        case SPIRVType.Bool                 => 1L
        case _                              => -1L
      }

  private def scalarOf(tpe: SPIRVType, facts: ModuleFacts): SPIRVType = scalarOf(tpe, facts, facts.idBound)

  private def scalarOf(tpe: SPIRVType, facts: ModuleFacts, budget: Int): SPIRVType =
    if (budget <= 0) SPIRVType.Unknown
    else
      tpe match {
        case SPIRVType.Vector(component, _) => scalarOf(facts.typeOf(component), facts, budget - 1)
        case SPIRVType.Matrix(column, _)    => scalarOf(facts.typeOf(column), facts, budget - 1)
        case SPIRVType.Struct(members)      =>
          if (members.isEmpty) tpe else scalarOf(facts.typeOf(members.head), facts, budget - 1)
        case other => other
      }

  private def isTypedPointer(tpe: SPIRVType): Boolean = tpe match {
    case SPIRVType.Pointer(_, _) => true
    case _                       => false
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  private def integer32Constant(facts: ModuleFacts, id: Int)(valid: Long => Boolean): Truth = {
    val value = facts.definition(id)
    if (value == null) Truth.Unknown
    else {
      val typeId = Operand.resultType(value)
      if (typeId <= 0) Truth.False
      else if (facts.definition(typeId) == null) Truth.Unknown
      else
        facts.typeOf(typeId) match {
          case SPIRVType.Integer(width, _) if width != 32L => Truth.False
          case SPIRVType.Integer(_, _)                     =>
            if (!facts.hasConstant(id)) Truth.Unknown else truth(valid(facts.constant(id)))
          case _ => Truth.False
        }
    }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def maskParameterId(operand: Operand, bit: Long, parameter: Int): Option[Int] =
    if (operand.kind.category != OperandKind.Category.BitEnum) None
    else {
      val mask       = Operand.unsigned(operand)
      val enumerants =
        Instruction.operandKinds.get(operand.kind).map(_.enumerants).getOrElse(Vec.empty[OperandEnumerant])
      var offset = 1
      var found  = -1
      var index  = 0
      while (index < enumerants.length && found < 0) {
        val enumerant = enumerants(index)
        if (enumerant.value != 0L && (mask & enumerant.value) != 0L) {
          if (enumerant.value == bit) found = offset + parameter
          offset += enumerant.parameterKinds.length
        }
        index += 1
      }
      if (found >= 0 && found < operand.words.length) Some(operand.words(found).raw) else None
    }

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  private def maskParameterHolds(check: TypeCheck, id: Int, facts: ModuleFacts): Truth =
    check match {
      case TypeCheck.Scope =>
        integer32Constant(facts, id)(value => value >= 0 && value < 64 && (facts.scopes & (1L << value)) != 0)
      case TypeCheck.Constant          => constantInstruction(facts, id)
      case TypeCheck.Declares(opcodes) =>
        val definition = facts.definition(id)
        if (definition == null) Truth.Unknown
        else truth(opcodes.contains(definition.definition.opcode.raw))
      case TypeCheck.AnyOf(checks) =>
        checks.foldLeft(Truth.False: Truth)((held, inner) => held.or(maskParameterHolds(inner, id, facts)))
      case _ => valueTypeHolds(check, id, facts)
    }

  private def valueTypeHolds(check: TypeCheck, id: Int, facts: ModuleFacts): Truth =
    if (!facts.isDefined(id)) Truth.Unknown
    else {
      val typeId = Operand.resultType(facts.definition(id))
      if (typeId <= 0) Truth.False
      else if (!facts.isDefined(typeId)) Truth.Unknown
      else typeHolds(check, facts.typeOf(typeId), facts)
    }

  private def typeHolds(check: TypeCheck, tpe: SPIRVType, facts: ModuleFacts): Truth = check match {
    case TypeCheck.TypeOf(classes)                    => truth(anyMatches(classes, tpe, facts))
    case TypeCheck.Shape(classes, components, widths) => truth(shapeHolds(facts, tpe, classes, components, widths))
    case TypeCheck.ArrayOf(classes, components, count, widths) =>
      tpe match {
        case SPIRVType.Array(element, lengthId) =>
          val length = facts.constant(lengthId)
          if (length == ModuleFacts.NoConstant) Truth.Unknown
          else {
            val elementType = facts.typeOf(element)
            val component   = shapeComponent(facts, elementType)
            truth(
              length == count && shapeCount(elementType) == components &&
                anyMatches(classes, component, facts) &&
                (widths.isEmpty || widths.contains(componentWidth(component, facts)))
            )
          }
        case _ => Truth.False
      }
    case TypeCheck.AnyOf(checks) =>
      checks.foldLeft(Truth.False: Truth)((held, check) => held.or(typeHolds(check, tpe, facts)))
    case TypeCheck.Constant | TypeCheck.Scope | TypeCheck.Declares(_) => Truth.Unknown
  }

  private def constantInstruction(facts: ModuleFacts, id: Int): Truth =
    if (!facts.isDefined(id)) Truth.Unknown
    else truth(isConstantCreation(facts.definition(id)))

  private def denotedType(facts: ModuleFacts, operand: Operand): SPIRVType = {
    val id = Operand.id(operand)
    if (facts.isType(id)) facts.typeOf(id) else valueType(facts, operand)
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  private def valueType(facts: ModuleFacts, operand: Operand): SPIRVType = {
    val definition = facts.definition(Operand.id(operand))
    if (definition == null) SPIRVType.Unknown
    else {
      val typeId = Operand.resultType(definition)
      if (typeId <= 0 || facts.definition(typeId) == null) SPIRVType.Unknown else facts.typeOf(typeId)
    }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  private def resultType(facts: ModuleFacts, instruction: Instruction): SPIRVType = {
    val id = Operand.resultType(instruction)
    if (id == 0 || facts.definition(id) == null) SPIRVType.Unknown else facts.typeOf(id)
  }

  private def fieldIndexes(instruction: Instruction): Array[Int] = {
    val shapes   = instruction.definition.shapes
    val repeated = shapes.indexWhere(_.quantifier == OperandQuantifier.Repeated)
    Array.tabulate(instruction.operands.length)(position =>
      if (repeated >= 0 && position >= repeated) repeated else position
    )
  }

  private def fieldStart(fields: Array[Int], field: Int): Int = {
    val at = fields.indexWhere(_ >= field)
    if (at < 0) fields.length else at
  }

  private def fieldPresent(fields: Array[Int], field: Int): Boolean = {
    val start = fieldStart(fields, field)
    start < fields.length && fields(start) == field
  }

  private def constituentsHolds(
      aspect: ConstituentAspect,
      instruction: Instruction,
      position: Int,
      facts: ModuleFacts,
      fields: Array[Int],
      result: SPIRVType
  ): Truth =
    if (result == SPIRVType.Unknown) Truth.Unknown
    else {
      val operands = instruction.operands
      val start    = fieldStart(fields, fields(position))
      aspect match {
        case ConstituentAspect.Type(vectorException) =>
          constituentType(facts, operands, position, result, vectorException, position - start)
        case other =>
          if (position != start) Truth.True
          else
            other match {
              case ConstituentAspect.Count(vectorException) =>
                result match {
                  case SPIRVType.Vector(_, _) if vectorException => Truth.True
                  case _                                         =>
                    topLevelCount(facts, result) match {
                      case count if count < 0 => Truth.Unknown
                      case count              => truth(operands.length - start == count)
                    }
                }
              case ConstituentAspect.ComponentTotal =>
                result match {
                  case SPIRVType.Vector(_, count) =>
                    val (total, known) = (start until operands.length)
                      .foldLeft((0L, true)) { case ((sum, complete), index) =>
                        val components = componentCount(denotedType(facts, operands(index)))
                        if (components < 0) (sum, false) else (sum + components, complete)
                      }
                    if (!known) Truth.Unknown else truth(total == count)
                  case _ => Truth.True
                }
              case ConstituentAspect.Minimum =>
                result match {
                  case SPIRVType.Vector(_, _) => truth(operands.length - start >= 2)
                  case _                      => Truth.True
                }
              case ConstituentAspect.Type(_) => Truth.True
            }
      }
    }

  private def constituentType(
      facts: ModuleFacts,
      operands: Vec[Operand],
      position: Int,
      result: SPIRVType,
      vectorException: Boolean,
      memberIndex: Int
  ): Truth = {
    val constituent = typeIdOf(facts, Operand.id(operands(position)))
    if (constituent < 0) Truth.Unknown
    else {
      result match {
        case SPIRVType.Vector(component, _) =>
          facts.typeOf(constituent) match {
            case SPIRVType.Vector(actual, _) if vectorException => truth(sameType(facts, actual, component))
            case SPIRVType.Vector(_, _)                         => Truth.False
            case _                                              => truth(sameType(facts, constituent, component))
          }
        case SPIRVType.Struct(members) =>
          truth(memberIndex >= 0 && memberIndex < members.length && sameType(facts, constituent, members(memberIndex)))
        case SPIRVType.Array(element, _)     => truth(sameType(facts, constituent, element))
        case SPIRVType.RuntimeArray(element) => truth(sameType(facts, constituent, element))
        case SPIRVType.Matrix(column, _)     => truth(sameType(facts, constituent, column))
        case _                               => Truth.Unknown
      }
    }
  }

  private def topLevelCount(facts: ModuleFacts, tpe: SPIRVType): Int = tpe match {
    case SPIRVType.Struct(members)  => members.length
    case SPIRVType.Array(_, length) =>
      val count = facts.constant(length)
      if (count == ModuleFacts.NoConstant || count < 0 || count > Int.MaxValue) -1 else count.toInt
    case SPIRVType.Matrix(_, count) => count.toInt
    case SPIRVType.Vector(_, count) => count.toInt
    case _                          => -1
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  private def idClassOf(facts: ModuleFacts, id: Int): Option[IdClass] = {
    val instruction = facts.definition(id)
    if (instruction == null) None
    else {
      val opcode = instruction.definition.opcode.raw
      if (opcode == "OpUndef") Some(IdClass.Undef)
      else if (opcode.startsWith("OpSpecConstant")) Some(IdClass.SpecConstant)
      else if (isVariable(instruction) && facts.isGlobalScope(id)) Some(IdClass.GlobalVariable)
      else if (isConstantCreation(instruction)) Some(IdClass.Constant)
      else None
    }
  }

  private def isVariable(instruction: Instruction): Boolean = instruction match {
    case Instruction.Variable(_, _, _, _)              => true
    case Instruction.UntypedVariableKHR(_, _, _, _, _) => true
    case _                                             => false
  }

  private def isConstantCreation(instruction: Instruction): Boolean =
    InstructionRequirements.all.get(instruction.definition.opcodeNumber.toInt).exists(_.grammarClass ==
      "Constant-Creation")

  private def concrete(facts: ModuleFacts, id: Int): Truth =
    concreteType(facts, id, Set.empty[Int], 64)

  private def concreteType(facts: ModuleFacts, id: Int, seen: Set[Int], budget: Int): Truth =
    if (budget <= 0 || seen(id)) Truth.True
    else
      facts.typeOf(id) match {
        case SPIRVType.Unknown                => Truth.Unknown
        case SPIRVType.RuntimeArray(_)        => Truth.False
        case SPIRVType.Array(element, length) =>
          concreteLength(facts, length).and(concreteType(facts, element, seen + id, budget - 1))
        case SPIRVType.Struct(members) =>
          members.foldLeft(Truth.True: Truth)((all, member) =>
            all.and(concreteType(facts, member, seen + id, budget - 1))
          )
        case SPIRVType.Vector(component, _)                 => concreteType(facts, component, seen + id, budget - 1)
        case SPIRVType.Matrix(column, _)                    => concreteType(facts, column, seen + id, budget - 1)
        case SPIRVType.Pointer(_, pointee)                  => concreteType(facts, pointee, seen + id, budget - 1)
        case SPIRVType.Image(sampledType, _, _, _, _, _, _) =>
          concreteType(facts, sampledType, seen + id, budget - 1)
        case SPIRVType.SampledImage(image)          => concreteType(facts, image, seen + id, budget - 1)
        case SPIRVType.Function(result, parameters) =>
          parameters.foldLeft(concreteType(facts, result, seen + id, budget - 1))((all, parameter) =>
            all.and(concreteType(facts, parameter, seen + id, budget - 1))
          )
        case _ => Truth.True
      }

  private def concreteLength(facts: ModuleFacts, length: Int): Truth =
    idClassOf(facts, length) match {
      case Some(IdClass.Constant)     => Truth.True
      case Some(IdClass.SpecConstant) => Truth.False
      case _                          => Truth.Unknown
    }

  private def constantInteger(facts: ModuleFacts, id: Int): Option[Option[Long]] =
    if (!facts.isDefined(id)) None
    else {
      val definition = facts.definition(id)
      val resultType = Operand.resultType(definition)
      if (resultType <= 0 || !facts.isDefined(resultType)) None
      else
        facts.typeOf(resultType) match {
          case SPIRVType.Integer(_, _) =>
            definition match {
              case Instruction.Constant(_, _, value) =>
                val words = value.words
                Some(Some(
                  if (words.length > 1) words(0).toUnsigned.toLong | (words(1).toUnsigned.toLong << 32)
                  else words(0).toUnsigned.toLong
                ))
              case Instruction.ConstantNull(_, _)     => Some(Some(0L))
              case other if isConstantCreation(other) => Some(None)
              case _                                  => None
            }
          case _ => None
        }
    }

  private def logicallyMatches(facts: ModuleFacts, left: Int, right: Int): Boolean =
    logicallyMatches(facts, left, right, 255, scala.collection.mutable.HashSet.empty[(Int, Int)])

  private def logicallyMatches(
      facts: ModuleFacts,
      left: Int,
      right: Int,
      budget: Int,
      visited: scala.collection.mutable.HashSet[(Int, Int)]
  ): Boolean =
    if (left <= 0 || right <= 0 || budget <= 0 || !visited.add((left, right))) true
    else
      (facts.typeOf(left), facts.typeOf(right)) match {
        case (SPIRVType.Struct(members), SPIRVType.Struct(other)) =>
          members.length == other.length && members.zip(other).forall { case (member, otherMember) =>
            member == otherMember || logicallyMatches(facts, member, otherMember, budget - 1, visited)
          }
        case (SPIRVType.Array(element, length), SPIRVType.Array(other, otherLength)) =>
          length == otherLength &&
          (element == other || logicallyMatches(facts, element, other, budget - 1, visited))
        case _ => left == right
      }

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  private def argumentMatches(
      facts: ModuleFacts,
      operands: Vec[Operand],
      position: Int,
      function: Int,
      argumentsFrom: Int,
      parametersFrom: Int
  ): Truth =
    if (function < 0 || function >= operands.length) Truth.Unknown
    else if (position == function) Truth.True
    else {
      val callee = facts.definition(Operand.id(operands(function)))
      if (callee == null) Truth.Unknown
      else {
        val target = callee match {
          case Instruction.ConstantFunctionPointerINTEL(_, _, called) => facts.definition(Operand.id(called))
          case other                                                  => other
        }
        if (target == null) Truth.Unknown
        else
          target match {
            case Instruction.Function(_, _, _, functionType) =>
              facts.typeOf(Operand.id(functionType)) match {
                case SPIRVType.Function(_, parameters) =>
                  val index = position - argumentsFrom + parametersFrom
                  if (index < 0 || index >= parameters.length) Truth.False
                  else {
                    val argument = typeIdOf(facts, Operand.id(operands(position)))
                    if (argument < 0) Truth.Unknown else truth(sameType(facts, argument, parameters(index)))
                  }
                case _ => Truth.Unknown
              }
            case _ => Truth.Unknown
          }
      }
    }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def continuedConstituentsHolds(
      facts: ModuleFacts,
      instruction: Instruction,
      index: Int,
      position: Int
  ): Truth = {
    def constituentsOf(current: Instruction): Vec[Operand] = current match {
      case Instruction.CompositeConstructContinuedINTEL(constituents) => constituents
      case Instruction.CompositeConstruct(_, _, constituents)         => constituents
      case _                                                          => Vec.empty[Operand]
    }
    var at: Int                  = index - 1
    var base: Int                = -1
    var chain: List[Instruction] = Nil
    while (at >= 0 && base < 0)
      facts.instructions(at) match {
        case current @ Instruction.CompositeConstructContinuedINTEL(_) =>
          chain = current :: chain
          at -= 1
        case current @ Instruction.CompositeConstruct(_, _, _) =>
          chain = current :: chain
          base = at
        case _ => at = -1
      }
    if (base < 0) Truth.Unknown
    else {
      val resultId = Operand.resultType(facts.instructions(base))
      val result   = if (resultId <= 0) SPIRVType.Unknown else facts.typeOf(resultId)
      if (result == SPIRVType.Unknown) Truth.Unknown
      else {
        val operands = instruction.operands
        val offset   = chain.foldLeft(0)((sum, current) => sum + constituentsOf(current).length)
        val isLast   =
          index + 1 >= facts.instructions.length || (facts.instructions(index + 1) match {
            case Instruction.CompositeConstructContinuedINTEL(_) => false
            case _                                               => true
          })
        val typeHeld  = constituentType(facts, operands, position, result, true, offset + position)
        val countHeld =
          if (!isLast || position != 0) Truth.True
          else
            topLevelCount(facts, result) match {
              case count if count < 0 => Truth.Unknown
              case count              => truth(offset + operands.length == count)
            }
        val totalHeld =
          if (!isLast || position != 0) Truth.True
          else
            result match {
              case SPIRVType.Vector(_, count) =>
                val components = (chain.flatMap(constituentsOf) ++ operands).foldLeft(Option(0L)) {
                  case (total, operand) =>
                    total.flatMap { sum =>
                      val components = componentCount(denotedType(facts, operand))
                      if (components < 0) None else Some(sum + components)
                    }
                }
                components.fold(Truth.Unknown)(total => truth(total == count))
              case _ => Truth.True
            }
        val minimumHeld =
          if (position != 0) Truth.True
          else
            result match {
              case SPIRVType.Vector(_, _) => truth(offset + operands.length >= 2)
              case _                      => Truth.True
            }
        typeHeld.and(countHeld).and(totalHeld).and(minimumHeld)
      }
    }
  }

  private case class CooperativeMatrixInfo(componentType: Int, rows: Long, columns: Long, use: Long)

  private def cooperativeMatrixInfo(facts: ModuleFacts, typeId: Int): Option[CooperativeMatrixInfo] =
    facts.definition(typeId) match {
      case Instruction.TypeCooperativeMatrixKHR(_, component, _, rows, columns, use) =>
        val rowCount    = facts.constant(Operand.id(rows))
        val columnCount = facts.constant(Operand.id(columns))
        val matrixUse   = facts.constant(Operand.id(use))
        if (
          rowCount == ModuleFacts.NoConstant || columnCount == ModuleFacts.NoConstant ||
          matrixUse == ModuleFacts.NoConstant
        ) None
        else Some(CooperativeMatrixInfo(Operand.id(component), rowCount, columnCount, matrixUse))
      case _ => None
    }

  private def componentTypeId(facts: ModuleFacts, typeId: Int): Int =
    facts.definition(typeId) match {
      case Instruction.TypeCooperativeMatrixKHR(_, component, _, _, _, _) => Operand.id(component)
      case Instruction.TypeCooperativeMatrixNV(_, component, _, _, _)     => Operand.id(component)
      case Instruction.TypeVectorIdEXT(_, component, _)                   => Operand.id(component)
      case _                                                              => typeId
    }

  private def cooperativeMatrixArrayLengthHolds(
      facts: ModuleFacts,
      instruction: Instruction,
      position: Int,
      matrix: TypeRef,
      extracting: Boolean
  ): Truth =
    facts.typeOf(typeIdOf(facts, idAt(instruction.operands, position))) match {
      case SPIRVType.Array(element, length) =>
        val info        = cooperativeMatrixInfo(facts, resolve(matrix, instruction, facts))
        val lengthValue = facts.constant(length)
        val elementType = facts.typeOf(element)
        info match {
          case None                                                       => Truth.Unknown
          case Some(CooperativeMatrixInfo(component, rows, columns, use)) =>
            val unsigned32 = elementType match {
              case SPIRVType.Integer(32, 0) => true
              case _                        => false
            }
            val componentType = facts.typeOf(component)
            val sameComponent = element == component || elementType == componentType
            val dimension     = if (use == 1L) rows else columns
            if (lengthValue == ModuleFacts.NoConstant) Truth.Unknown
            else {
              val lengthOk =
                if (extracting) {
                  if (unsigned32) {
                    if (use == 2L) {
                      componentType match {
                        case SPIRVType.Floating(16, _) => lengthValue == columns / 2
                        case _                         => lengthValue == columns
                      }
                    } else lengthValue == 8
                  } else sameComponent && lengthValue == dimension
                } else if (unsigned32) lengthValue == 8
                else lengthValue == dimension
              truth(lengthOk)
            }
        }
      case SPIRVType.Unknown => Truth.Unknown
      case _                 => Truth.False
    }

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  private def sparseResidentCode(facts: ModuleFacts, id: Int): Truth =
    if (!facts.isDefined(id)) Truth.Unknown
    else
      facts.definition(id) match {
        case Instruction.CompositeExtract(_, _, composite, indexes)
            if indexes.nonEmpty && Operand.unsigned(indexes.head) == 0L =>
          val structType = typeIdOf(facts, Operand.id(composite))
          val memberType = facts.typeOf(structType) match {
            case SPIRVType.Struct(members) if members.nonEmpty => members.head
            case _                                             => -1
          }
          if (memberType < 0) Truth.Unknown
          else if (!sameType(facts, memberType, typeIdOf(facts, id))) Truth.False
          else {
            val producer = facts.definition(Operand.id(composite))
            if (producer == null) Truth.Unknown
            else truth(producer.definition.opcode.raw.startsWith("OpImageSparse"))
          }
        case _ => Truth.Unknown
      }

  private def shapeComponent(facts: ModuleFacts, tpe: SPIRVType): SPIRVType = tpe match {
    case SPIRVType.Vector(component, _) => facts.typeOf(component)
    case scalar                         => scalar
  }

  private def shapeCount(tpe: SPIRVType): Long = tpe match {
    case SPIRVType.Vector(_, count) => count
    case _                          => 1L
  }

  private def shapeHolds(
      facts: ModuleFacts,
      tpe: SPIRVType,
      classes: Vec[TypeClass],
      components: Vec[Long],
      widths: Vec[Long]
  ): Boolean = {
    val component = shapeComponent(facts, tpe)
    anyMatches(classes, component, facts) &&
    (components.isEmpty || components.contains(shapeCount(tpe))) &&
    (widths.isEmpty || widths.contains(componentWidth(component, facts)))
  }

  private def shapeMatches(
      facts: ModuleFacts,
      tpe: SPIRVType,
      classes: Vec[TypeClass],
      components: Vec[Long],
      widths: Vec[Long],
      signedness: Long
  ): Truth = truth(
    shapeHolds(facts, tpe, classes, components, widths) &&
      (signedness < 0 ||
        (shapeComponent(facts, tpe) match {
          case SPIRVType.Integer(_, sign) => sign == signedness
          case _                          => true
        }))
  )

  private def arrayOfHolds(
      classes: Vec[TypeClass],
      widths: Vec[Long],
      instruction: Instruction,
      position: Int,
      facts: ModuleFacts
  ): Truth =
    denotedType(facts, instruction.operands(position)) match {
      case SPIRVType.Array(element, _) =>
        facts.typeOf(element) match {
          case SPIRVType.Array(_, _) | SPIRVType.RuntimeArray(_) => Truth.False
          case elementType                                       =>
            truth(
              anyMatches(classes, elementType, facts) &&
                (widths.isEmpty || widths.contains(componentWidth(elementType, facts)))
            )
        }
      case SPIRVType.Unknown => Truth.Unknown
      case _                 => Truth.False
    }

  private def componentType(facts: ModuleFacts, tpe: SPIRVType): SPIRVType = tpe match {
    case SPIRVType.Vector(component, _) => facts.typeOf(component)
    case SPIRVType.Pointer(_, pointee)  => facts.typeOf(pointee)
    case scalar                         => scalar
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  private def imageType(facts: ModuleFacts, tpe: SPIRVType, throughSampledImage: Boolean): SPIRVType.Image =
    tpe match {
      case image: SPIRVType.Image                               => image
      case SPIRVType.SampledImage(inner) if throughSampledImage =>
        facts.typeOf(inner) match {
          case image: SPIRVType.Image => image
          case _                      => null
        }
      case _ => null
    }

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  private def operandImage(facts: ModuleFacts, instruction: Instruction, index: Int): SPIRVType.Image =
    if (index < 0 || index >= instruction.operands.length) null
    else
      denotedType(facts, instruction.operands(index)) match {
        case SPIRVType.Pointer(_, pointee) => imageType(facts, facts.typeOf(pointee), throughSampledImage = true)
        case tpe                           => imageType(facts, tpe, throughSampledImage = true)
      }

  private def dimensionComponents(image: SPIRVType.Image): Long = image.dim match {
    case Dim.Cube => 3L
    case dim      =>
      val base = dim match {
        case Dim.Value1D     => 1L
        case Dim.Value2D     => 2L
        case Dim.Value3D     => 3L
        case Dim.Rect        => 2L
        case Dim.Buffer      => 1L
        case Dim.SubpassData => 2L
        case _               => 1L
      }
      if (image.arrayed == 1L) base + 1L else base
  }

  private def queryComponents(image: SPIRVType.Image): Long = {
    val base = image.dim match {
      case Dim.Value1D => 1L
      case Dim.Buffer  => 1L
      case Dim.Value2D => 2L
      case Dim.Cube    => 2L
      case Dim.Rect    => 2L
      case Dim.Value3D => 3L
      case _           => -1L
    }
    if (base < 0L) -1L else if (image.arrayed == 1L) base + 1L else base
  }

  private def isImageType(tpe: SPIRVType): Boolean = tpe match {
    case SPIRVType.Image(_, _, _, _, _, _, _) => true
    case _                                    => false
  }
  private def decoratedTarget(instruction: Instruction): Int = instruction match {
    case Instruction.MemberDecorate(structure, _, _)       => Operand.id(structure)
    case Instruction.MemberDecorateIdEXT(structure, _, _)  => Operand.id(structure)
    case Instruction.MemberDecorateString(structure, _, _) => Operand.id(structure)
    case Instruction.Decorate(target, _)                   => Operand.id(target)
    case Instruction.DecorateId(target, _)                 => Operand.id(target)
    case Instruction.DecorateString(target, _)             => Operand.id(target)
    case _                                                 => -1
  }

  private def decoratedMember(instruction: Instruction): Int = instruction match {
    case Instruction.MemberDecorate(_, member, _)       => Operand.unsigned(member).toInt
    case Instruction.MemberDecorateIdEXT(_, member, _)  => Operand.unsigned(member).toInt
    case Instruction.MemberDecorateString(_, member, _) => Operand.unsigned(member).toInt
    case _                                              => -1
  }

  private def isDecorationGroup(facts: ModuleFacts, id: Int): Boolean = facts.definition(id) match {
    case Instruction.DecorationGroup(_) => true
    case _                              => false
  }

  private def decorationTarget(
      instruction: Instruction,
      decoration: Long,
      expected: Long,
      subjects: Vec[DecorationSubject],
      facts: ModuleFacts
  ): Truth =
    if (decoration != expected) Truth.True
    else {
      val target = decoratedTarget(instruction)
      val member = decoratedMember(instruction)
      if (target < 0 || isDecorationGroup(facts, target)) Truth.Unknown
      else
        subjects.foldLeft(Truth.False: Truth)((found, subject) =>
          found.or(matchesSubject(facts, target, member, subject))
        )
    }

  private def matchesSubject(facts: ModuleFacts, target: Int, member: Int, subject: DecorationSubject): Truth =
    subject match {
      case DecorationSubject.StructType =>
        if (member >= 0) Truth.False else definedType(facts, target, facts.typeOf(target).isStruct)
      case DecorationSubject.ArrayType =>
        if (member >= 0) Truth.False else definedType(facts, target, facts.typeOf(target).isArray)
      case DecorationSubject.PointerType =>
        if (member >= 0) Truth.False else definedType(facts, target, facts.typeOf(target).isPointer)
      case DecorationSubject.Member =>
        if (!facts.isDefined(target)) Truth.Unknown
        else
          facts.typeOf(target) match {
            case SPIRVType.Struct(members) => truth(member >= 0 && member < members.length)
            case _                         => Truth.False
          }
      case DecorationSubject.MatrixMember =>
        if (!facts.isDefined(target)) Truth.Unknown
        else
          facts.typeOf(target) match {
            case SPIRVType.Struct(members) if member >= 0 && member < members.length =>
              val memberType = members(member)
              if (!facts.isType(memberType)) Truth.Unknown else truth(facts.isMatrixMember(memberType))
            case _ => Truth.False
          }
    }

  private def definedType(facts: ModuleFacts, target: Int, holds: Boolean): Truth =
    if (!facts.isDefined(target)) Truth.Unknown else truth(holds)

  private def decorationExclusive(
      instruction: Instruction,
      decoration: Long,
      group: Vec[Long],
      facts: ModuleFacts
  ): Truth =
    if (!group.contains(decoration)) Truth.True
    else {
      val target = decoratedTarget(instruction)
      val member = decoratedMember(instruction)
      if (target < 0 || isDecorationGroup(facts, target)) Truth.Unknown
      else {
        val exclusive = facts.decorations
          .of(target)
          .exists(applied =>
            applied.member == member && applied.decoration != decoration && group.contains(applied.decoration)
          )
        truth(!exclusive)
      }
    }

  private def positiveStride(operand: Operand, decoration: Long): Truth =
    if (Operand.unsigned(operand) != decoration) Truth.True
    else if (operand.words.length < 2) Truth.False
    else truth(operand.words(1).toUnsigned.toLong > 0L)

  private def structMember(
      instruction: Instruction,
      position: Int,
      facts: ModuleFacts
  )(test: (Int, Int, Int) => Truth): Truth = instruction match {
    case Instruction.TypeStruct(dest, members) =>
      val struct = Operand.id(dest)
      val member = position - 1
      if (member < 0 || member >= members.length) Truth.Unknown
      else if (!facts.isExplicit(struct)) Truth.True
      else test(struct, member, Operand.id(members(member)))
    case _ => Truth.True
  }

  private def explicitArrayStride(instruction: Instruction, facts: ModuleFacts): Truth =
    instruction match {
      case Instruction.TypeArray(dest, element, _) =>
        arrayStrideLayout(Operand.id(dest), Operand.id(element), facts)
      case Instruction.TypeRuntimeArray(dest, element) =>
        arrayStrideLayout(Operand.id(dest), Operand.id(element), facts)
      case _ => Truth.True
    }

  private def arrayStrideLayout(array: Int, element: Int, facts: ModuleFacts): Truth =
    if (!facts.isExplicit(array)) Truth.True
    else {
      val hasStride = facts.decorations.has(array, Decoration.ArrayStride) ||
        facts.decorations.has(array, Decoration.ArrayStrideIdEXT)
      truth(if (facts.containsBlock(element)) !hasStride else hasStride)
    }

  private def noOverlap(instruction: Instruction, position: Int, facts: ModuleFacts): Truth =
    structMember(instruction, position, facts)((struct, member, _) =>
      if (facts.memberOverlaps(struct, member)) Truth.False
      else if (facts.memberLayoutDecided(struct, member)) Truth.True
      else Truth.Unknown
    )

  private def distinctOffsets(instruction: Instruction, position: Int, facts: ModuleFacts): Truth =
    structMember(instruction, position, facts)((struct, member, _) =>
      if (facts.duplicateOffset(struct, member)) Truth.False
      else if (facts.memberLayoutDecided(struct, member)) Truth.True
      else Truth.Unknown
    )

  private def blockPointerArrayStride(instruction: Instruction, facts: ModuleFacts): Truth =
    instruction match {
      case Instruction.TypePointer(dest, _, dataType) =>
        val pointee = Operand.id(dataType)
        if (!facts.isType(pointee)) Truth.Unknown
        else {
          val block = facts.typeOf(pointee).isStruct &&
            (facts.decorations.has(pointee, Decoration.Block) || facts.decorations.has(pointee, Decoration.BufferBlock))
          truth(!block || !facts.decorations.has(Operand.id(dest), Decoration.ArrayStride))
        }
      case _ => Truth.True
    }

  private def blockNotNested(instruction: Instruction, decoration: Long, facts: ModuleFacts): Truth =
    if (decoration != Decoration.Block.toLong && decoration != Decoration.BufferBlock.toLong) Truth.True
    else {
      val target = decoratedTarget(instruction)
      if (target < 0 || isDecorationGroup(facts, target)) Truth.Unknown
      else truth(!facts.isNestedBlock(target))
    }
}
