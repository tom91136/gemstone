package net.kurobako.gemstone.isa.spirv

import assembly.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.graphics.VulkanDevice
import net.kurobako.gemstone.graphics.VulkanDeviceValue
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.testing.*

class VulkanDeviceSuite extends Suite {
  private val api10: Int = VulkanCapabilityTable.versions("VK_VERSION_1_0")
  private val api11: Int = VulkanCapabilityTable.versions("VK_VERSION_1_1")
  private val api12: Int = VulkanCapabilityTable.versions("VK_VERSION_1_2")

  private def device(
      apiVersion: Int = api12,
      extensions: Vector[String] = Vector.empty,
      features: Vector[String] = Vector.empty,
      properties: Vector[(String, Long)] = Vector.empty
  ): VulkanDevice =
    VulkanDevice(
      apiVersion,
      Vec.from(extensions),
      Vec.from(features),
      Vec.from(properties.map((name, value) => VulkanDeviceValue(name, value))),
      Vec.empty
    )

  private val compute =
    s"""$vulkan
       |OpEntryPoint GLCompute %main "main"
       |OpExecutionMode %main LocalSize 1 1 1
       |%void = OpTypeVoid
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin

  private def module(capabilities: String = "", extensions: String = ""): Module =
    assemble(compute.replace(vulkan, vulkanWith(capabilities, extensions)))

  private def findings(module: Module, device: VulkanDevice): Vector[String] =
    VulkanDeviceCheck.violations(module, device).map(violation => s"${violation.rule}: ${violation.detail}").toVector

  test("a capability absent from the Vulkan registry is not allowed") {
    val result = findings(module("OpCapability Addresses"), device())
    assertEquals(result.map(_.split(':').head), Vector(VulkanDeviceCheck.CapabilityRule))
    assert(result.head.contains("Addresses"), result.head)
  }

  test("a capability whose feature the device advertises is accepted") {
    assertEquals(
      findings(module("OpCapability Int64"), device(features = Vector("shaderInt64"))),
      Vector.empty
    )
  }

  test("a capability whose feature the device lacks is named") {
    val result = findings(module("OpCapability Int64"), device())
    assertEquals(result.map(_.split(':').head), Vector(VulkanDeviceCheck.CapabilityRule))
    assert(result.head.contains("Int64"), result.head)
    assert(result.head.contains("shaderInt64"), result.head)
  }

  test("a capability needs both its feature and the version or extension that exposes it") {
    val capability = "OpCapability StorageBuffer16BitAccess"
    val feature    = Vector("storageBuffer16BitAccess")
    assertEquals(findings(module(capability), device(features = feature)), Vector.empty)
    val missingVersion = findings(module(capability), device(apiVersion = api10, features = feature))
    assert(missingVersion.nonEmpty)
    assert(missingVersion.head.contains("VK_KHR_16bit_storage"), missingVersion.head)
    val missingFeature = findings(module(capability), device())
    assert(missingFeature.head.contains("storageBuffer16BitAccess"), missingFeature.head)
    val extension = findings(
      module(capability),
      device(apiVersion = api10, extensions = Vector("VK_KHR_16bit_storage"), features = feature)
    )
    assertEquals(extension, Vector.empty)
  }

  test("a capability whose property bits the device reports is accepted") {
    val capability = "OpCapability GroupNonUniform"
    assertEquals(
      findings(
        module(capability),
        device(apiVersion = api11, properties = Vector("subgroupSupportedOperations" -> 1L))
      ),
      Vector.empty
    )
    val missing = findings(module(capability), device(apiVersion = api11))
    assert(missing.head.contains("subgroupSupportedOperations"), missing.head)
  }

  test("a SPIR-V extension the driver enables is accepted") {
    assertEquals(
      findings(module(extensions = "OpExtension \"SPV_KHR_16bit_storage\""), device(apiVersion = api11)),
      Vector.empty
    )
  }

  test("a SPIR-V extension the driver does not enable is named") {
    val result = findings(module(extensions = "OpExtension \"SPV_KHR_16bit_storage\""), device(apiVersion = api10))
    assertEquals(result.map(_.split(':').head), Vector(VulkanDeviceCheck.ExtensionRule))
    assert(result.head.contains("SPV_KHR_16bit_storage"), result.head)
  }

  test("a compatible policy warns about an unsupported capability and a strict one rejects it") {
    val assembled  = module("OpCapability Int64")
    val compatible =
      Validation.check(assembled, Validation.Environment.VulkanCompute, Validation.Policy.Compatible, Some(device()))
    assertEquals(compatible.outcome, ValidationOutcome.Accepted)
    assert(compatible.warnings.exists {
      case Validation.Issue.InvalidRule(violation) => violation.rule == VulkanDeviceCheck.CapabilityRule
      case _                                       => false
    })
    val strict =
      Validation.check(assembled, Validation.Environment.VulkanCompute, Validation.Policy.Strict, Some(device()))
    assert(strict.outcome match {
      case ValidationOutcome.Rejected(_) => true
      case _                             => false
    })
  }

  test("without device facts no capability is judged") {
    val report =
      Validation.check(module("OpCapability Int64"), Validation.Environment.VulkanCompute, Validation.Policy.Strict)
    assertEquals(report.outcome, ValidationOutcome.Accepted)
  }
}
