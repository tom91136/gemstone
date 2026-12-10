package net.kurobako.gemstone.isa.spirv

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import scala.collection.mutable

/** L1: the capabilities, extensions and versions the grammar requires of every instruction and every operand enumerant,
  * with capability prerequisites followed transitively.
  */
private[spirv] object RequirementCheck {
  import Validation.RuleViolation

  private val source = "SPIR-V grammar"

  private val capabilityNames: Map[Int, String] =
    Instruction.operandKinds.get(OperandKind.Capability).fold(Map.empty[Int, String])(
      _.enumerants.map(enumerant => enumerant.value.toInt -> enumerant.name.raw).toMap
    )

  private def detail(value: String): NonEmpty[String] = value.unsafe[NonEmpty[String]]

  private def capabilityList(values: Vec[Int]): String =
    values.map(value => capabilityNames.getOrElse(value, value.toString)).mkString(" or ")

  private def versionText(value: Int): String = s"${value / 256}.${value % 256}"

  @SuppressWarnings(Array("scalafix:DisableSyntax.var", "scalafix:DisableSyntax.null"))
  private final class Visitor(
      facts: ModuleFacts,
      result: mutable.Builder[RuleViolation, Vec[RuleViolation]],
      enforceCapabilities: Boolean
  ) extends ((OperandKind, Vec[Word], Int, Int) => Unit) {
    private var instruction: Instruction = null
    private var index: Int               = 0

    def start(value: Instruction, at: Int): Unit = {
      instruction = value
      index = at
    }

    private def checkEnumerant(kind: OperandKind, enumerant: OperandEnumerant): Unit =
      check(
        index,
        instruction.opcode.raw,
        s"$kind.${enumerant.name}",
        enumerant.minVersion,
        enumerant.lastVersionValue,
        if (kind == OperandKind.Capability) Vec.empty[Int] else enumerant.capabilities,
        enumerant.extensions,
        capabilitySuffices = false,
        enforceCapabilities,
        facts,
        result
      )

    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    def apply(kind: OperandKind, words: Vec[Word], offset: Int, position: Int): Unit =
      Instruction.operandKinds.get(kind).foreach { info =>
        val word = words(offset).toUnsigned.toLong
        if (kind.category == OperandKind.Category.ValueEnum) {
          var enumerantIndex = 0
          while (enumerantIndex < info.enumerants.length) {
            val enumerant = info.enumerants(enumerantIndex)
            if (enumerant.value == word) checkEnumerant(kind, enumerant)
            enumerantIndex += 1
          }
        } else if (kind.category == OperandKind.Category.BitEnum) {
          var enumerantIndex = 0
          while (enumerantIndex < info.enumerants.length) {
            val enumerant = info.enumerants(enumerantIndex)
            val selected  =
              if (enumerant.value == 0) word == 0 else (word & enumerant.value) == enumerant.value
            if (selected) checkEnumerant(kind, enumerant)
            enumerantIndex += 1
          }
        }
      }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  def violations(
      module: Module,
      facts: ModuleFacts,
      enforceCapabilities: Boolean = true
  ): Vec[RuleViolation] = {
    val result       = Vec.newBuilder[RuleViolation]
    val instructions = module.instructions
    val visitor      = Visitor(facts, result, enforceCapabilities)
    var index        = 0
    while (index < instructions.length) {
      val instruction  = instructions(index)
      val opcode       = instruction.opcode.raw
      val opcodeNumber = instruction.opcodeNumber.toInt
      InstructionRequirements.all.get(opcodeNumber).foreach { requirements =>
        check(
          index,
          opcode,
          "",
          requirements.minVersion,
          requirements.lastVersionValue,
          requirements.capabilityValues,
          requirements.extensions,
          capabilitySuffices =
            opcodeNumber != Instruction.Definition.TerminateInvocation.opcodeNumber.toInt,
          enforceCapabilities,
          facts,
          result
        )
      }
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
      index += 1
    }
    result.result()
  }

  private def check(
      index: Int,
      opcode: String,
      operand: String,
      minVersion: Int,
      lastVersion: Int,
      capabilities: Vec[Int],
      extensions: Vec[String],
      capabilitySuffices: Boolean,
      enforceCapabilities: Boolean,
      facts: ModuleFacts,
      result: mutable.Builder[RuleViolation, Vec[RuleViolation]]
  ): Unit = {
    def target: String                              = if (operand.isEmpty) opcode else s"$opcode $operand"
    def report(rule: String, message: String): Unit =
      result += RuleViolation(index, rule, source, detail(message))
    val hasCapability = capabilities.isEmpty || facts.capabilities.any(capabilities)
    if (enforceCapabilities && !hasCapability)
      report("L1.capability", s"$target requires one of these capabilities: ${capabilityList(capabilities)}")
    else if (lastVersion < facts.version)
      report("L1.version", s"$target requires SPIR-V ${versionText(lastVersion)} or earlier")
    else if (!(capabilitySuffices && capabilities.nonEmpty && hasCapability)) {
      if (minVersion > facts.version && !facts.hasAnyExtension(extensions)) {
        if (extensions.nonEmpty)
          report(
            "L1.extension",
            s"$target requires SPIR-V ${versionText(minVersion)} or later, or one of these extensions: " +
              extensions.mkString(" or ")
          )
        else report("L1.version", s"$target requires SPIR-V ${versionText(minVersion)} or later")
      } else if (minVersion == -1 && extensions.nonEmpty && !facts.hasAnyExtension(extensions))
        report("L1.extension", s"$target requires one of these extensions: ${extensions.mkString(" or ")}")
    }
  }
}
