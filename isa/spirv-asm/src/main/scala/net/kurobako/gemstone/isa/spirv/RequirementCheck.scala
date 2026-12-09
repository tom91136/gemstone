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

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  def violations(
      module: Module,
      facts: ModuleFacts,
      enforceCapabilities: Boolean = true
  ): Vec[RuleViolation] = {
    val result       = Vec.newBuilder[RuleViolation]
    val instructions = module.instructions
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
          capabilitySuffices = true,
          enforceCapabilities,
          facts,
          result
        )
      }
      OperandWalk.instruction(instruction) { (kind, words, offset, _) =>
        Instruction.operandKinds.get(kind).foreach { info =>
          val word     = words(offset).toUnsigned.toLong
          val selected =
            if (kind.category == OperandKind.Category.ValueEnum) info.enumerants.filter(_.value == word)
            else if (kind.category == OperandKind.Category.BitEnum) ExtensionEnumerants.selected(info, word)
            else Vec.empty[OperandEnumerant]
          selected.foreach { enumerant =>
            check(
              index,
              opcode,
              s"$kind.${enumerant.name}",
              versionNumber(enumerant.version, Int.MinValue),
              versionNumber(enumerant.lastVersion, Int.MaxValue),
              if (kind == OperandKind.Capability) Vec.empty[Int] else enumerant.capabilities,
              enumerant.extensions,
              capabilitySuffices = false,
              enforceCapabilities,
              facts,
              result
            )
          }
        }
      }
      index += 1
    }
    result.result()
  }

  /** A grammar version ("1.3", "None" or "") as `major * 256 + minor`, `-1` for extension-only, and `absent` when the
    * grammar names none.
    */
  private def versionNumber(version: String, absent: Int): Int =
    if (version.isEmpty) absent
    else if (version == "None") -1
    else {
      val parts = version.split('.')
      parts(0).toInt * 256 + parts(1).toInt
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
    val target                                      = if (operand.isEmpty) opcode else s"$opcode $operand"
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
