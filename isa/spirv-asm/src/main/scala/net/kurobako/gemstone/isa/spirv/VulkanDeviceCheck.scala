package net.kurobako.gemstone.isa.spirv

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.graphics.VulkanDevice

private[spirv] object VulkanDeviceCheck {
  val CapabilityRule: String = "Vulkan-SPIR-V-capability"
  val ExtensionRule: String  = "Vulkan-SPIR-V-extension"
  private val Source         = "Vulkan 1.4.341 SPIR-V capability table (registry/vk.xml)"

  def satisfied(enable: VulkanCapabilityTable.Enable, device: VulkanDevice): Boolean = {
    val requires = enable.requires.isEmpty || enable.requires.exists { requirement =>
      VulkanCapabilityTable.versions.get(requirement) match {
        case Some(version) => version <= device.apiVersion
        case None          => device.extensionSet.contains(requirement)
      }
    }
    val feature =
      enable.feature.isEmpty || device.featureSet.contains(enable.feature)
    val property =
      enable.property.isEmpty || (device.property(enable.property) & enable.propertyValue) == enable.propertyValue
    requires && feature && property
  }

  private def describe(enable: VulkanCapabilityTable.Enable): String = {
    val requires = enable.requires.mkString(" or ")
    val feature  = Option.when(enable.feature.nonEmpty)(enable.feature)
    val property = Option.when(enable.property.nonEmpty)(s"${enable.property}=${enable.propertyValue}")
    Vector(Option.when(requires.nonEmpty)(requires), feature, property).flatten.mkString(" with ") match {
      case ""     => "no requirement"
      case detail => detail
    }
  }

  private def violation(instruction: Int, rule: String, detail: String): Validation.RuleViolation =
    Validation.RuleViolation(instruction, rule, Source, detail.unsafe[NonEmpty[String]])

  def violations(module: Module, device: VulkanDevice): Vec[Validation.RuleViolation] = {
    val builder = Vec.newBuilder[Validation.RuleViolation]
    module.instructions.zipWithIndex.foreach {
      case (Instruction.Capability(capability), index) =>
        val value = Operand.unsigned(capability).toInt
        val name  = VulkanCapabilityTable.capabilityNames.getOrElse(value, s"capability $value")
        VulkanCapabilityTable.capability(value) match {
          case None =>
            builder += violation(index, CapabilityRule, s"capability $name is not allowed in Vulkan")
          case Some(enables) if !enables.exists(satisfied(_, device)) =>
            builder += violation(
              index,
              CapabilityRule,
              s"capability $name needs ${enables.map(describe).mkString(", or ")}"
            )
          case Some(_) =>
        }
      case (Instruction.Extension(extension), index) =>
        val name = LiteralString.decode(extension.words)
        VulkanCapabilityTable.extension(name) match {
          case None =>
            val vulkan = name.stripPrefix("SPV_")
            if (!name.startsWith("SPV_") || !device.extensionSet.contains(s"VK_$vulkan"))
              builder += violation(index, ExtensionRule, s"SPIR-V extension $name is not allowed in Vulkan")
          case Some(enables) if !enables.exists(satisfied(_, device)) =>
            builder += violation(
              index,
              ExtensionRule,
              s"SPIR-V extension $name needs ${enables.map(describe).mkString(", or ")}"
            )
          case Some(_) =>
        }
      case _ =>
    }
    builder.result()
  }
}
