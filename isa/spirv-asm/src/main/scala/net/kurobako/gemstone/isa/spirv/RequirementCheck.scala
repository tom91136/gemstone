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
    Instruction.operandKinds.get(OperandKind.Capability).fold(Map.empty[Int, String])(info =>
      ExtensionEnumerants.of(info).map(enumerant => enumerant.value.toInt -> enumerant.name.raw).toMap
    )

  private val enumerantsByKind: Array[Vec[OperandEnumerant]] =
    OperandKind.values.map(kind =>
      Instruction.operandKinds.get(kind).fold(Vec.empty[OperandEnumerant])(ExtensionEnumerants.of)
    )

  private def detail(value: String): NonEmpty[String] = value.unsafe[NonEmpty[String]]

  def capabilityName(value: Int): String = capabilityNames.getOrElse(value, value.toString)

  private def capabilityList(values: Vec[Int]): String =
    values.map(capabilityName).mkString(" or ")

  private def versionText(value: Int): String = s"${value / 256}.${value % 256}"

  private enum Failure derives CanEqual {
    case Capability(capabilities: Vec[Int])
    case Extension(minVersion: Int, extensions: Vec[String])
    case Version(minVersion: Int)
    case Removed(lastVersion: Int)
  }

  private def failure(
      minVersion: Int,
      lastVersion: Int,
      capabilities: Vec[Int],
      extensions: Vec[String],
      capabilitySuffices: Boolean,
      enforceCapabilities: Boolean,
      facts: ModuleFacts
  ): Option[Failure] = {
    val hasCapability = capabilities.isEmpty || facts.capabilities.any(capabilities)
    if (enforceCapabilities && !hasCapability) Some(Failure.Capability(capabilities))
    else if (lastVersion < facts.version) Some(Failure.Removed(lastVersion))
    else if (!(capabilitySuffices && capabilities.nonEmpty && hasCapability)) {
      if (minVersion > facts.version && !facts.hasAnyExtension(extensions)) {
        if (extensions.nonEmpty) Some(Failure.Extension(minVersion, extensions))
        else Some(Failure.Version(minVersion))
      } else if (minVersion == -1 && extensions.nonEmpty && !facts.hasAnyExtension(extensions))
        Some(Failure.Extension(-1, extensions))
      else None
    } else None
  }

  private def report(
      result: mutable.Builder[RuleViolation, Vec[RuleViolation]],
      index: Int,
      opcode: String,
      operand: String,
      failure: Failure
  ): Unit = {
    val target          = if (operand.isEmpty) opcode else s"$opcode $operand"
    val (rule, message) = failure match {
      case Failure.Capability(capabilities) =>
        "L1.capability" -> s"requires one of these capabilities: ${capabilityList(capabilities)}"
      case Failure.Extension(minVersion, extensions) if minVersion == -1 =>
        "L1.extension" -> s"requires one of these extensions: ${extensions.mkString(" or ")}"
      case Failure.Extension(minVersion, extensions) =>
        "L1.extension" ->
          (s"requires SPIR-V ${versionText(minVersion)} or later, or one of these extensions: " +
            extensions.mkString(" or "))
      case Failure.Version(minVersion)  => "L1.version" -> s"requires SPIR-V ${versionText(minVersion)} or later"
      case Failure.Removed(lastVersion) => "L1.version" -> s"requires SPIR-V ${versionText(lastVersion)} or earlier"
    }
    result += RuleViolation(index, rule, source, detail(s"$target $message"))
  }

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

    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    def apply(kind: OperandKind, words: Vec[Word], offset: Int, position: Int): Unit = {
      val enumerants     = enumerantsByKind(kind.ordinal)
      val word           = words(offset).toUnsigned.toLong
      val valueEnum      = kind.category == OperandKind.Category.ValueEnum
      val bitEnum        = kind.category == OperandKind.Category.BitEnum
      var enumerantIndex = 0
      while (enumerantIndex < enumerants.length) {
        val enumerant = enumerants(enumerantIndex)
        val selected  =
          if (valueEnum) enumerant.value == word
          else if (bitEnum) {
            if (enumerant.value == 0) word == 0 else (word & enumerant.value) == enumerant.value
          } else false
        if (selected) {
          val capabilities =
            if (kind == OperandKind.Capability) Vec.empty[Int] else enumerant.capabilities
          failure(
            enumerant.minVersion,
            enumerant.lastVersionValue,
            capabilities,
            enumerant.extensions,
            capabilitySuffices = false,
            enforceCapabilities,
            facts
          ) match {
            case Some(found) => report(result, index, instruction.opcode.raw, s"$kind.${enumerant.name}", found)
            case None        =>
          }
        }
        enumerantIndex += 1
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
      InstructionRequirements.all.get(opcodeNumber) match {
        case Some(requirements) =>
          failure(
            requirements.minVersion,
            requirements.lastVersionValue,
            requirements.capabilityValues,
            requirements.extensions,
            capabilitySuffices =
              opcodeNumber != Instruction.Definition.TerminateInvocation.opcodeNumber.toInt,
            enforceCapabilities,
            facts
          ) match {
            case Some(found) => report(result, index, opcode, "", found)
            case None        =>
          }
        case None =>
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
}
