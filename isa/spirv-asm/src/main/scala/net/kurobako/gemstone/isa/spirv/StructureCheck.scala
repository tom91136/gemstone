package net.kurobako.gemstone.isa.spirv

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import scala.collection.mutable

/** L0: the logical layout of a module (SPIR-V specification 2.4) and its ids. */
private[spirv] object StructureCheck {
  import ForwardReferences.Allowance
  import InstructionLayout.Section
  import Validation.RuleViolation

  private val layoutSource = "SPIR-V specification 2.4"
  private val idSource     = "SPIR-V specification 2.2 and 2.4"

  def check(module: Module, facts: ModuleFacts): Result = {
    val (idViolations, forward) = ids(module, facts)
    Result(layout(module) ++ idViolations, forward)
  }

  case class Result(violations: Vec[RuleViolation], forwardReferences: Vec[Validation.ForwardReference])

  private def detail(value: String): NonEmpty[String] = value.unsafe[NonEmpty[String]]

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def layout(module: Module): Vec[RuleViolation] = {
    val result          = Vec.newBuilder[RuleViolation]
    val instructions    = module.instructions
    val nonSemanticSets = instructions.collect {
      case Instruction.ExtInstImport(dest, name) if LiteralString.decode(name.words).startsWith("NonSemantic.") =>
        Operand.id(dest)
    }.toSet
    def nonSemantic(instruction: Instruction): Boolean = instruction match {
      case Instruction.ExtInst(_, _, set, _, _)                   => nonSemanticSets.contains(Operand.id(set))
      case Instruction.ExtInstWithForwardRefsKHR(_, _, set, _, _) => nonSemanticSets.contains(Operand.id(set))
      case _                                                      => false
    }
    var index         = 0
    var section       = Section.Capabilities.ordinal
    var inFunction    = false
    var hasLabel      = false
    var hasDefinition = false
    var inGraph       = false
    while (index < instructions.length) {
      val instruction                                 = instructions(index)
      val opcode                                      = instruction.opcodeNumber.toInt
      val name                                        = instruction.opcode.raw
      def report(rule: String, message: String): Unit =
        result += RuleViolation(index, rule, layoutSource, detail(message))
      if (nonSemantic(instruction)) {
        ()
      } else if (inGraph) {
        if (opcode == Instruction.Definition.GraphEndARM.opcodeNumber.toInt) inGraph = false
      } else if (opcode == Instruction.Definition.Function.opcodeNumber.toInt) {
        if (inFunction) report("L0.layout.function", s"$name cannot be declared in a function body")
        else {
          inFunction = true
          hasLabel = false
          section = math.max(section, Section.FunctionDefinitions.ordinal)
        }
      } else if (inFunction) {
        if (opcode == Instruction.Definition.FunctionEnd.opcodeNumber.toInt) {
          inFunction = false
          if (!hasLabel) {
            if (hasDefinition) report("L0.layout.function", s"$name declares a function after a definition")
          } else hasDefinition = true
        } else if (opcode == Instruction.Definition.Label.opcodeNumber.toInt) hasLabel = true
        else if (opcode == Instruction.Definition.FunctionParameter.opcodeNumber.toInt && hasLabel)
          report("L0.layout.function", s"$name must follow OpFunction before any block")
      } else {
        val next = moduleSection(opcode, section)
        if (next < section) report("L0.layout.section", s"$name is in an invalid layout section")
        else section = next
        val inFunctionBody = opcode == Instruction.Definition.Line.opcodeNumber.toInt ||
          opcode == Instruction.Definition.NoLine.opcodeNumber.toInt
        if (section == Section.FunctionDefinitions.ordinal && !inFunctionBody)
          report("L0.layout.section", s"$name must appear in a function")
        if (opcode == Instruction.Definition.GraphARM.opcodeNumber.toInt) inGraph = true
      }
      index += 1
    }
    var memoryModels = 0
    index = 0
    while (index < instructions.length) {
      if (instructions(index).definition == Instruction.Definition.MemoryModel) {
        memoryModels += 1
        if (memoryModels > 1)
          result += RuleViolation(
            index,
            "L0.layout.section",
            layoutSource,
            detail("a module has a single OpMemoryModel")
          )
      }
      index += 1
    }
    if (inFunction) result += RuleViolation(
      instructions.length - 1,
      "L0.layout.function",
      layoutSource,
      detail("a function is not closed by OpFunctionEnd")
    )
    result.result()
  }

  /** The layout section `opcode` may occupy, given the sections already seen; instructions that may appear both at
    * module scope and in a function take the module-scope section while the module is still before functions.
    */
  private def moduleSection(opcode: Int, current: Int): Int = {
    val types     = Section.Types.ordinal
    val functions = Section.FunctionDefinitions.ordinal
    InstructionLayout.sections.get(opcode) match {
      case Some(section) => section.ordinal
      case None          =>
        val contextDependent = opcode == Instruction.Definition.Variable.opcodeNumber.toInt ||
          opcode == Instruction.Definition.UntypedVariableKHR.opcodeNumber.toInt ||
          opcode == Instruction.Definition.ExtInst.opcodeNumber.toInt ||
          opcode == Instruction.Definition.ExtInstWithForwardRefsKHR.opcodeNumber.toInt ||
          opcode == Instruction.Definition.Line.opcodeNumber.toInt ||
          opcode == Instruction.Definition.NoLine.opcodeNumber.toInt ||
          opcode == Instruction.Definition.Undef.opcodeNumber.toInt ||
          opcode == Instruction.Definition.PoisonKHR.opcodeNumber.toInt
        if (contextDependent && current <= types) types else functions
    }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var", "scalafix:DisableSyntax.null"))
  private final class IdVisitor(
      facts: ModuleFacts,
      result: mutable.Builder[RuleViolation, Vec[RuleViolation]],
      forward: mutable.Builder[Validation.ForwardReference, Vec[Validation.ForwardReference]]
  ) extends ((OperandKind, Vec[Word], Int, Int) => Unit) {
    private val seen                     = mutable.HashSet.empty[Int]
    private var instruction: Instruction = null
    private var index: Int               = 0

    def start(instruction: Instruction, index: Int): Unit = {
      this.instruction = instruction
      this.index = index
    }

    def finish(): Unit = {
      val operands = instruction.operands
      var position = 0
      while (position < operands.length) {
        val operand = operands(position)
        if (operand.kind == OperandKind.IdResult) seen += Operand.id(operand)
        position += 1
      }
    }

    def apply(kind: OperandKind, words: Vec[Word], offset: Int, position: Int): Unit =
      if (
        kind.category == OperandKind.Category.Id && kind != OperandKind.IdResult &&
        !extendedInstructionOperand(instruction, position)
      ) {
        val id = words(offset).raw
        if (!facts.isDefined(id))
          result += RuleViolation(
            index,
            "L0.id.defined",
            idSource,
            detail(s"${instruction.opcode} references undefined id $id")
          )
        else if (!seen.contains(id) && !forwardAllowed(instruction, index, position, id, facts)) {
          result += RuleViolation(
            index,
            "L0.id.forward",
            idSource,
            detail(s"${instruction.opcode} references id $id before its definition")
          )
          forward += Validation.ForwardReference(index, id)
        }
      }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def ids(module: Module, facts: ModuleFacts): (Vec[RuleViolation], Vec[Validation.ForwardReference]) = {
    val result       = Vec.newBuilder[RuleViolation]
    val forward      = Vec.newBuilder[Validation.ForwardReference]
    val instructions = module.instructions
    val bound        = module.header.bound.toUnsigned.toLong
    val defined      = mutable.HashSet.empty[Int]
    var index        = 0
    while (index < instructions.length) {
      val operands = instructions(index).operands
      var position = 0
      while (position < operands.length) {
        val operand = operands(position)
        if (operand.kind == OperandKind.IdResult) {
          val id = Operand.id(operand)
          if (id == 0)
            result += RuleViolation(index, "L0.id.bound", idSource, detail("result id 0 is not a valid id"))
          else if (java.lang.Integer.toUnsignedLong(id) >= bound)
            result += RuleViolation(
              index,
              "L0.id.bound",
              idSource,
              detail(s"result id ${java.lang.Integer.toUnsignedString(id)} must be less than the id bound $bound")
            )
          if (!defined.add(id))
            result += RuleViolation(index, "L0.id.unique", idSource, detail(s"id $id is defined more than once"))
        }
        position += 1
      }
      index += 1
    }
    val visitor = IdVisitor(facts, result, forward)
    index = 0
    while (index < instructions.length) {
      val instruction = instructions(index)
      visitor.start(instruction, index)
      val operands = instruction.operands
      val selector = if (operands.isEmpty) Word(0) else operands.head.words.head
      var position = 0
      while (position < operands.length) {
        val operand = operands(position)
        try {
          val _ = OperandDecoder.walk(
            operand.kind,
            operand.words,
            0,
            position,
            selector,
            instruction.opcode,
            Instruction.operandKinds,
            facts.widths
          )(visitor)
        } catch {
          case _: OperandDecoder.Invalid =>
        }
        position += 1
      }
      visitor.finish()
      index += 1
    }
    (result.result(), forward.result())
  }

  private def forwardAllowed(
      instruction: Instruction,
      index: Int,
      position: Int,
      id: Int,
      facts: ModuleFacts
  ): Boolean = {
    val opcode = instruction.opcodeNumber.toInt
    if (isFunction(facts, id)) true
    else if (
      opcode != Instruction.Definition.TypeForwardPointer.opcodeNumber.toInt &&
      InstructionRequirements.all.get(opcode).exists(_.grammarClass == "Type-Declaration")
    ) facts.forwardPointers.get(id).exists(_ < index)
    else
      ForwardReferences.byOpcode.get(opcode).exists {
        case Allowance.AllIds         => true
        case Allowance.IdsAfter(from) => position > from
        case Allowance.IdAt(at)       => position == at
      }
  }

  private def isFunction(facts: ModuleFacts, id: Int): Boolean =
    facts.definition(id) match {
      case _: Instruction.Function => true
      case _                       => false
    }

  /** The operands after the opcode of an extended instruction are typed by its set's grammar, not the core one. */
  private def extendedInstructionOperand(instruction: Instruction, position: Int): Boolean = {
    val opcode = instruction.opcodeNumber.toInt
    (opcode == Instruction.Definition.ExtInst.opcodeNumber.toInt ||
      opcode == Instruction.Definition.ExtInstWithForwardRefsKHR.opcodeNumber.toInt) && position > 3
  }
}
