package net.kurobako.gemstone.isa.spirv

import net.kurobako.gemstone.collection.*

/** Interprets the rule table over one module: builds the facts once, then checks every operand against the rules that
  * name its instruction position or its kind. Rule rows are data ([[RuleTable]]); the engine owns their meaning.
  */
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

  /** The constraint the table places on the operand at grammar position `index` of `opcode`, or else on its kind. */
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

  /** The operand rules of `opcode`, in table order. */
  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  def rulesFor(opcode: String): Vec[Rule] = {
    val rules = operandRules.get(opcode)
    if (rules == null) Vec.empty[Rule] else Vec.from(rules)
  }

  /** The kind rules of `kind`, in table order. */
  def rulesFor(kind: OperandKind): Vec[Rule] = kindRules(kind.ordinal)

  /** The operands of `module` that break the table, in module order. */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var", "scalafix:DisableSyntax.null"))
  def violations(module: Module, environment: Validation.Environment): Vec[OperandViolation] = {
    val facts        = ModuleFacts.build(module)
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
              !holds(rule.predicate, operand, facts)
            ) result += violation(instIndex, opcode, rule, position)
            r += 1
          }
        }
        val ofKind = kindRules(operand.kind.ordinal)
        var k      = 0
        while (k < ofKind.length) {
          val rule = ofKind(k)
          if (rule.environments.contains(environment) && !holds(rule.predicate, operand, facts)) {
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

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  private def holds(predicate: Predicate, operand: Operand, facts: ModuleFacts): Boolean = predicate match {
    case Predicate.IsType =>
      val id = Operand.id(operand)
      facts.definition(id) == null || facts.isType(id)
    case Predicate.Declares(opcodes) =>
      val declaration = facts.definition(Operand.id(operand))
      declaration == null || opcodes.contains(declaration.definition.opcode.raw)
    case Predicate.ValueOf(classes) =>
      val value = facts.definition(Operand.id(operand))
      if (value == null) true
      else {
        val typeId = resultTypeOf(value)
        if (typeId <= 0) false
        else if (facts.definition(typeId) == null) true
        else classes.exists(_.matches(facts.typeOf(typeId)))
      }
    case Predicate.TypeOf(classes) =>
      val id = Operand.id(operand)
      facts.definition(id) == null || classes.exists(_.matches(facts.typeOf(id)))
    case Predicate.Scope =>
      integer32Constant(facts, Operand.id(operand)) { value =>
        value >= 0 && value < 64 && (facts.scopes & (1L << value)) != 0
      }
    case Predicate.MemorySemantics =>
      integer32Constant(facts, Operand.id(operand))(value => (value & ~facts.memorySemanticsBits) == 0L)
    case Predicate.ScalarComponent =>
      val id = Operand.id(operand)
      if (facts.definition(id) == null) true
      else {
        val tpe = facts.typeOf(id)
        tpe.isScalar || (facts.hasCapability(Capability.MaskedGatherScatterINTEL.toLong) && tpe.isPointer)
      }
    case Predicate.WholeBytes =>
      val width = Operand.unsigned(operand)
      width > 0L && width % 8L == 0L
    case Predicate.OneOf(values) => values.contains(Operand.unsigned(operand))
  }

  /** Whether `id` is a 32-bit integer whose `OpConstant` value, when it is one, satisfies `valid`. */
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

  /** The value of an `OpConstant`'s literal, low word first, as the low 64 bits. */
  private def literal(constant: Instruction): Long = constant match {
    case Instruction.Constant(_, _, value) =>
      Operand.unsigned(value) | (if (value.words.length > 1) value.words(1).toUnsigned.toLong << 32 else 0L)
    case _ => 0L
  }
}
