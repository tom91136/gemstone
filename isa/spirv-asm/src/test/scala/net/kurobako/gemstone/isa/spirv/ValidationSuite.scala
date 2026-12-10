package net.kurobako.gemstone.isa.spirv

import assembly.*
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.testing.*

class ValidationSuite extends Suite {
  private val kernel =
    """OpEntryPoint Kernel %main "main"
      |%void = OpTypeVoid
      |%fn = OpTypeFunction %void
      |%main = OpFunction %void None %fn
      |%entry = OpLabel
      |OpReturn
      |OpFunctionEnd""".stripMargin

  private val compute =
    """OpEntryPoint GLCompute %main "main"
      |%void = OpTypeVoid
      |%fn = OpTypeFunction %void
      |%main = OpFunction %void None %fn
      |%entry = OpLabel
      |OpReturn
      |OpFunctionEnd""".stripMargin

  test("OpenCL compute environment is accepted") {
    val module = spv"""
      $openCL
      $kernel
    """
    assertEquals(Validation.validate(module, Validation.Environment.OpenCLCompute), ValidationOutcome.Accepted)
  }

  test("Vulkan compute environment accepts Shader GLCompute with Logical GLSL450 memory") {
    val module = spv"""
      $vulkan
      $compute
    """
    assertEquals(Validation.validate(module, Validation.Environment.VulkanCompute), ValidationOutcome.Accepted)
    assertNotEquals(Validation.validate(module, Validation.Environment.OpenCLCompute), ValidationOutcome.Accepted)
  }

  test("an empty module fails closed") {
    Validation.validate(spv"", Validation.Environment.OpenCLCompute, Validation.Policy.Strict) match {
      case ValidationOutcome.Rejected(issues) => assertEquals(issues.length, 3)
      case other                              => fail(s"expected invalid, found $other")
    }
  }

  test("OpenCL libraries may omit an entry point only when they declare Linkage") {
    val library = spv"""
      OpCapability Addresses
      OpCapability Kernel
      OpCapability Linkage
      %opencl = OpExtInstImport "OpenCL.std"
      OpMemoryModel Physical64 OpenCL
    """
    assertEquals(Validation.validate(library, Validation.Environment.OpenCLLibrary), ValidationOutcome.Accepted)
    assertNotEquals(
      Validation.validate(spv"$openCL", Validation.Environment.OpenCLLibrary, Validation.Policy.Strict),
      ValidationOutcome.Accepted
    )
    assertNotEquals(Validation.validate(spv"$vulkan", Validation.Environment.OpenCLLibrary), ValidationOutcome.Accepted)
  }

  test("the validator reports an undefined id") {
    val module = spv"""
      $vulkan
      OpEntryPoint GLCompute %main "main"
      OpName %missing "missing"
      %void = OpTypeVoid
      %fn = OpTypeFunction %void
      %main = OpFunction %void None %fn
      %entry = OpLabel
      OpReturn
      OpFunctionEnd
    """
    Validation.validate(module, Validation.Environment.VulkanCompute, Validation.Policy.Strict) match {
      case ValidationOutcome.Rejected(issues) =>
        assert(issues.exists {
          case Validation.Issue.InvalidRule(violation) => violation.rule == "L0.id.defined"
          case _                                       => false
        })
      case other => fail(s"expected rejection, found $other")
    }
  }

  private def rejects(module: Module, environment: Validation.Environment, rule: String)(using munit.Location): Unit =
    Validation.validate(module, environment, Validation.Policy.Strict) match {
      case ValidationOutcome.Rejected(issues) =>
        assert(
          issues.exists {
            case Validation.Issue.InvalidRule(violation) => violation.rule == rule
            case _                                       => false
          },
          issues.map(_.message).mkString("; ")
        )
      case other => fail(s"expected rejection, found $other")
    }

  test("the validator rejects an instruction from a later version") {
    val module = spv"""
      ; Version: 1.0
      $vulkan
      OpEntryPoint GLCompute %main "main"
      OpModuleProcessed "processed"
      %void = OpTypeVoid
      %fn = OpTypeFunction %void
      %main = OpFunction %void None %fn
      %entry = OpLabel
      OpReturn
      OpFunctionEnd
    """
    rejects(module, Validation.Environment.VulkanCompute, "L1.version")
  }

  test("the validator rejects an instruction outside its layout section") {
    val module = spv"""
      $vulkan
      OpEntryPoint GLCompute %main "main"
      %void = OpTypeVoid
      %fn = OpTypeFunction %void
      %main = OpFunction %void None %fn
      %entry = OpLabel
      OpReturn
      OpFunctionEnd
      OpCapability Linkage
    """
    rejects(module, Validation.Environment.VulkanCompute, "L0.layout.section")
  }

  test("the validator rejects an instruction whose capability is missing") {
    val module = spv"""
      $openCL
      %float = OpTypeFloat 32
      %vector = OpTypeVector %float 4
      %matrix = OpTypeMatrix %vector 4
    """
    rejects(module, Validation.Environment.OpenCLLibrary, "L1.capability")
  }
}
