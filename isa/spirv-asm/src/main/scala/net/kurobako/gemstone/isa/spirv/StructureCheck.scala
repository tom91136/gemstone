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

  def violations(module: Module, facts: ModuleFacts): Vec[RuleViolation] = layout(module) ++ ids(module, facts)

  /** The id rules alone, which every module can be held to. */
  def idViolations(module: Module, facts: ModuleFacts): Vec[RuleViolation] = ids(module, facts)

  private def detail(value: String): NonEmpty[String] = value.unsafe[NonEmpty[String]]

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def layout(module: Module): Vec[RuleViolation] = {
    val result        = Vec.newBuilder[RuleViolation]
    val instructions  = module.instructions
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
      if (inGraph) {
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
        if (section == Section.FunctionDefinitions.ordinal)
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
          opcode == Instruction.Definition.Undef.opcodeNumber.toInt
        if (contextDependent && current <= types) types else functions
    }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def ids(module: Module, facts: ModuleFacts): Vec[RuleViolation] = {
    val result       = Vec.newBuilder[RuleViolation]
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
          else if (id.toLong >= bound)
            result += RuleViolation(
              index,
              "L0.id.bound",
              idSource,
              detail(s"result id $id must be less than the id bound $bound")
            )
          if (!defined.add(id))
            result += RuleViolation(index, "L0.id.unique", idSource, detail(s"id $id is defined more than once"))
        }
        position += 1
      }
      index += 1
    }
    val seen = mutable.HashSet.empty[Int]
    index = 0
    while (index < instructions.length) {
      val instruction = instructions(index)
      val opcode      = instruction.opcode.raw
      OperandWalk.instruction(instruction) { (kind, words, offset, position) =>
        if (
          kind.category == OperandKind.Category.Id && kind != OperandKind.IdResult &&
          !extendedInstructionOperand(instruction, position)
        ) {
          val id = words(offset).raw
          if (!facts.definitions.contains(id))
            result += RuleViolation(index, "L0.id.defined", idSource, detail(s"$opcode references undefined id $id"))
          else if (!seen.contains(id) && !forwardAllowed(instruction, position))
            result += RuleViolation(
              index,
              "L0.id.forward",
              idSource,
              detail(s"$opcode references id $id before its definition")
            )
        }
      }
      val operands = instruction.operands
      var position = 0
      while (position < operands.length) {
        val operand = operands(position)
        if (operand.kind == OperandKind.IdResult) seen += Operand.id(operand)
        position += 1
      }
      index += 1
    }
    result.result()
  }

  private def forwardAllowed(instruction: Instruction, position: Int): Boolean = {
    val opcode    = instruction.opcodeNumber.toInt
    val isType    = InstructionRequirements.all.get(opcode).exists(_.grammarClass == "Type-Declaration")
    val allowance = if (isType) Some(ForwardReferences.types) else ForwardReferences.byOpcode.get(opcode)
    allowance.exists {
      case Allowance.AllIds          => true
      case Allowance.IdsAfter(index) => position > index
      case Allowance.IdAt(index)     => position == index
    }
  }

  /** The operands after the opcode of an extended instruction are typed by its set's grammar, not the core one. */
  private def extendedInstructionOperand(instruction: Instruction, position: Int): Boolean = {
    val opcode = instruction.opcodeNumber.toInt
    (opcode == Instruction.Definition.ExtInst.opcodeNumber.toInt ||
      opcode == Instruction.Definition.ExtInstWithForwardRefsKHR.opcodeNumber.toInt) && position > 3
  }
}
