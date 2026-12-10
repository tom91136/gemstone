package net.kurobako.gemstone.isa.spirv

import net.kurobako.gemstone.collection.*
import scala.collection.mutable

/** The capabilities a module declares, closed over the capabilities the grammar says they implicitly declare. */
private[spirv] final class CapabilitySet private (private val present: Array[Boolean]) {
  def contains(value: Int): Boolean = value >= 0 && value < present.length && present(value)

  /** Whether any of `values` is present. */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  def any(values: Vec[Int]): Boolean = {
    var index = 0
    var found = false
    while (index < values.length && !found) {
      found = contains(values(index))
      index += 1
    }
    found
  }
}

private[spirv] object CapabilitySet {
  private val capabilityEnumerants: Vec[OperandEnumerant] =
    Instruction.operandKinds.get(OperandKind.Capability).fold(Vec.empty[OperandEnumerant])(_.enumerants)

  private val maxValue: Int =
    capabilityEnumerants.foldLeft(0)((maximum, enumerant) => math.max(maximum, enumerant.value.toInt))

  /** Direct prerequisites by capability value, from the grammar's `Capability` kind. */
  private val prerequisites: Map[Int, Vec[Int]] =
    capabilityEnumerants.map(enumerant => enumerant.value.toInt -> enumerant.capabilities).toMap

  def of(declared: Iterable[Int]): CapabilitySet = {
    val present = Array.fill(maxValue + 1)(false)
    val pending = mutable.ArrayDeque.empty[Int]
    declared.foreach(pending.append(_))
    while (pending.nonEmpty) {
      val value = pending.removeLast()
      if (value >= 0 && value <= maxValue && !present(value)) {
        present(value) = true
        prerequisites.getOrElse(value, Vec.empty[Int]).foreach(pending.append(_))
      }
    }
    CapabilitySet(present)
  }
}

/** What the checks of one module consult, built once: its version, declared capabilities and extensions, the
  * instruction that defines each id, the ids declared by `OpTypeForwardPointer`, and the integer widths the decoder
  * needs to split operands.
  */
private[spirv] final class ModuleFacts private (
    val version: Int,
    val capabilities: CapabilitySet,
    val extensions: Set[String],
    val definitions: scala.collection.Map[Int, Int],
    val forwardPointers: Map[Int, Int],
    val widths: Map[Word, Int]
) {
  def hasAnyExtension(names: Vec[String]): Boolean = names.exists(extensions.contains)

  def hasExtension(name: String): Boolean = extensions.contains(name)
}

private[spirv] object ModuleFacts {

  def version(module: Module): Int = module.header.version.major * 256 + module.header.version.minor

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  def of(module: Module): ModuleFacts = {
    val declaredCapabilities   = mutable.ArrayBuffer.empty[Int]
    val extensions             = mutable.HashSet.empty[String]
    val definitions            = mutable.HashMap.empty[Int, Int]
    val forwardPointers        = mutable.HashMap.empty[Int, Int]
    var widths: Map[Word, Int] = Map.empty
    var index                  = 0
    while (index < module.instructions.length) {
      val instruction = module.instructions(index)
      instruction match {
        case Instruction.Capability(capability) => declaredCapabilities += Operand.unsigned(capability).toInt
        case Instruction.Extension(name)        => extensions += LiteralString.decode(name.words)
        case _                                  =>
      }
      val operands = instruction.operands
      var position = 0
      while (position < operands.length) {
        val operand = operands(position)
        if (operand.kind == OperandKind.IdResult) {
          val _ = definitions.getOrElseUpdate(Operand.id(operand), index)
        }
        if (
          operand.kind.category == OperandKind.Category.Id && instruction.definition ==
            Instruction.Definition.TypeForwardPointer
        ) {
          val _ = forwardPointers.getOrElseUpdate(Operand.id(operand), index)
        }
        position += 1
      }
      widths = ISA.recordWidths(widths, instruction)
      index += 1
    }
    ModuleFacts(
      version(module),
      CapabilitySet.of(declaredCapabilities),
      extensions.toSet,
      definitions,
      forwardPointers.toMap,
      widths
    )
  }
}
