package net.kurobako.gemstone.isa.spirv

import net.kurobako.gemstone.collection.*

object RuleCheck {

  private val operandRules: java.util.HashMap[String, Array[Rule]] = {
    val rules = new java.util.HashMap[String, Array[Rule]]
    RuleTable.rules.flatMap(rule =>
      rule.target match {
        case Rule.Target.Operand(opcode, _, _, _) => Some(opcode -> rule)
        case Rule.Target.Kind(_)                  => None
      }
    ).groupBy(_._1).foreach { case (opcode, rows) => rules.put(opcode, rows.map(_._2).toArray) }
    rules
  }

  private val kindRules: Array[Vec[Rule]] = {
    val rules = Array.fill(OperandKind.values.length)(Vec.empty[Rule])
    RuleTable.rules.foreach(rule =>
      rule.target match {
        case Rule.Target.Kind(kind)          => rules(kind.ordinal) = rules(kind.ordinal) :+ rule
        case Rule.Target.Operand(_, _, _, _) =>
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
            case Rule.Target.Kind(_)              => false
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
      var position    = 0
      while (position < operands.length) {
        val operand = operands(position)
        if (rules != null) {
          var r = 0
          while (r < rules.length) {
            val rule = rules(r)
            if (
              rule.environments.contains(environment) && covers(rule, position) &&
              !holds(rule.predicate, instruction, position, facts)
            ) result += violation(instIndex, opcode, rule, position)
            r += 1
          }
        }
        val ofKind = kindRules(operand.kind.ordinal)
        var k      = 0
        while (k < ofKind.length) {
          val rule = ofKind(k)
          if (rule.environments.contains(environment) && !holds(rule.predicate, instruction, position, facts)) {
            result += violation(instIndex, opcode, rule, position)
          }
          k += 1
        }
        position += 1
      }
      instIndex += 1
    }
    result.result()
  }

  private def violation(instruction: Int, opcode: String, rule: Rule, index: Int): OperandViolation = {
    val operand = rule.target match {
      case Rule.Target.Operand(_, _, name, _) => name
      case Rule.Target.Kind(kind)             => kind.toString
    }
    OperandViolation(instruction, opcode, operand, index, rule.describe, rule.id, rule.citation)
  }

  private def covers(rule: Rule, position: Int): Boolean = rule.target match {
    case Rule.Target.Operand(_, index, _, OperandQuantifier.Repeated) => position >= index
    case Rule.Target.Operand(_, index, _, _)                          => position == index
    case Rule.Target.Kind(_)                                          => false
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.null", "scalafix:DisableSyntax.var"))
  private def holds(predicate: Predicate, instruction: Instruction, position: Int, facts: ModuleFacts): Boolean =
    predicate match {
      case Predicate.IsType =>
        val id = Operand.id(instruction.operands(position))
        facts.definition(id) == null || facts.isType(id)
      case Predicate.Declares(opcodes) =>
        val declaration = facts.definition(Operand.id(instruction.operands(position)))
        declaration == null || opcodes.contains(declaration.definition.opcode.raw)
      case Predicate.ValueOf(classes) =>
        val value = facts.definition(Operand.id(instruction.operands(position)))
        if (value == null) true
        else {
          val typeId = resultTypeOf(value)
          if (typeId <= 0) false
          else if (facts.definition(typeId) == null) true
          else anyMatches(classes, facts.typeOf(typeId), facts)
        }
      case Predicate.TypeOf(classes) =>
        val id = Operand.id(instruction.operands(position))
        facts.definition(id) == null || anyMatches(classes, facts.typeOf(id), facts)
      case Predicate.Scope =>
        integer32Constant(facts, Operand.id(instruction.operands(position))) { value =>
          value >= 0 && value < 64 && (facts.scopes & (1L << value)) != 0
        }
      case Predicate.MemorySemantics =>
        integer32Constant(facts, Operand.id(instruction.operands(position)))(value =>
          (value & ~facts.memorySemanticsBits) == 0L
        )
      case Predicate.ScalarComponent =>
        val id = Operand.id(instruction.operands(position))
        if (facts.definition(id) == null) true
        else {
          val tpe = facts.typeOf(id)
          tpe.isScalar || (facts.hasCapability(Capability.MaskedGatherScatterINTEL.toLong) && isTypedPointer(tpe))
        }
      case Predicate.WholeBytes =>
        val width = Operand.unsigned(instruction.operands(position))
        width > 0L && width % 8L == 0L
      case Predicate.OneOf(values)   => values.contains(Operand.unsigned(instruction.operands(position)))
      case Predicate.All(predicates) =>
        var index = 0
        var held  = true
        while (index < predicates.length && held) {
          held = holds(predicates(index), instruction, position, facts)
          index += 1
        }
        held
      case Predicate.AnyOf(predicates) =>
        var index = 0
        var held  = false
        while (index < predicates.length && !held) {
          held = holds(predicates(index), instruction, position, facts)
          index += 1
        }
        held
      case Predicate.HasCapability(capability)           => facts.hasCapability(capability)
      case Predicate.Relates(left, right, aspect, equal) =>
        val l = aspectValue(aspect, resolve(left, instruction, facts), facts)
        val r = aspectValue(aspect, resolve(right, instruction, facts), facts)
        if (l < 0L || r < 0L) true else if (equal) l == r else l != r
      case Predicate.AtLeast(left, right, aspect) =>
        val l = aspectValue(aspect, resolve(left, instruction, facts), facts)
        val r = aspectValue(aspect, resolve(right, instruction, facts), facts)
        l < 0L || r < 0L || l >= r
      case Predicate.PointerStorageClassMatches(operand) =>
        val storage =
          if (operand >= 0 && operand < instruction.operands.length)
            Operand.unsigned(instruction.operands(operand))
          else -1L
        facts.typeOf(operandTypeId(instruction.operands(position), facts)) match {
          case SPIRVType.Pointer(storageClass, _)     => storage < 0L || storageClass == storage
          case SPIRVType.UntypedPointer(storageClass) => storage < 0L || storageClass == storage
          case _                                      => true
        }
      case Predicate.IntegerSignedness(values) =>
        scalarOf(facts.typeOf(operandTypeId(instruction.operands(position), facts)), facts) match {
          case SPIRVType.Integer(_, signedness) => values.contains(signedness)
          case _                                => true
        }
      case Predicate.ComponentWidth(values) =>
        componentWidth(facts.typeOf(operandTypeId(instruction.operands(position), facts)), facts) match {
          case -1L   => true
          case width => values.contains(width)
        }
      case Predicate.PointerStorageClass(values) =>
        facts.typeOf(operandTypeId(instruction.operands(position), facts)) match {
          case SPIRVType.Pointer(storage, _)     => values.contains(storage)
          case SPIRVType.UntypedPointer(storage) => values.contains(storage)
          case _                                 => true
        }
      case Predicate.StorageClassIs(values) => values.contains(Operand.unsigned(instruction.operands(position)))
    }

  private def operandTypeId(operand: Operand, facts: ModuleFacts): Int =
    if (operand.kind == OperandKind.IdResultType) Operand.id(operand)
    else {
      val id = Operand.id(operand)
      if (!facts.isDefined(id)) -1 else resultTypeOf(facts.definition(id))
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
    case TypeRef.Result                    => declaredType(resultTypeOf(instruction), facts)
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
  private def integer32Constant(facts: ModuleFacts, id: Int)(valid: Long => Boolean): Boolean = {
    val value = facts.definition(id)
    if (value == null) true
    else {
      val typeId = resultTypeOf(value)
      if (typeId <= 0) false
      else if (facts.definition(typeId) == null) true
      else
        facts.typeOf(typeId) match {
          case SPIRVType.Integer(width, _) => width == 32L && (!isConstant(value) || valid(literal(value)))
          case _                           => false
        }
    }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def resultTypeOf(instruction: Instruction): Int = {
    val operands = instruction.operands
    var i        = 0
    var result   = 0
    while (i < operands.length && result == 0) {
      val op = operands(i)
      if (op.kind == OperandKind.IdResultType) result = Operand.id(op)
      i += 1
    }
    result
  }

  private def isConstant(instruction: Instruction): Boolean = instruction match {
    case Instruction.Constant(_, _, _) => true
    case _                             => false
  }

  private def literal(constant: Instruction): Long = constant match {
    case Instruction.Constant(_, _, value) =>
      Operand.unsigned(value) | (if (value.words.length > 1) value.words(1).toUnsigned.toLong << 32 else 0L)
    case _ => 0L
  }
}
