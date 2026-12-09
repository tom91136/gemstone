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
    Validation.validate(spv"", Validation.Environment.OpenCLCompute) match {
      case ValidationOutcome.Rejected(issues) => assertEquals(issues.length, 3)
      case other                              => fail(s"expected invalid, found $other")
    }
  }

  test("OpenCL libraries may omit an entry point but still require the OpenCL environment") {
    assertEquals(Validation.validate(spv"$openCL", Validation.Environment.OpenCLLibrary), ValidationOutcome.Accepted)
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
    Validation.validate(module, Validation.Environment.VulkanCompute) match {
      case ValidationOutcome.Rejected(issues) =>
        assert(issues.exists {
          case Validation.Issue.InvalidRule(violation) => violation.rule == "L0.id.defined"
          case _                                       => false
        })
      case other => fail(s"expected rejection, found $other")
    }
  }
}
