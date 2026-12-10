package net.kurobako.gemstone.isa.spirv

import assembly.*
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.testing.*

class ValidationPolicySuite extends Suite {

  private val forwardReference = assemble(
    s"""$openCL
       |OpEntryPoint Kernel %main "main"
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%zero = OpConstant %uint 0
       |%one = OpConstant %uint 1
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpBranch %body
       |%body = OpLabel
       |%first = OpIAdd %uint %later %one
       |%later = OpIAdd %uint %zero %one
       |OpReturn
       |OpFunctionEnd""".stripMargin
  )

  private val arbitraryPrecision = assemble(
    s"""${openCLWith(capabilities = "OpCapability ArbitraryPrecisionIntegersALTERA")}
       |OpEntryPoint Kernel %main "main"
       |%void = OpTypeVoid
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin
  )

  private val clipDistance = assemble(
    """OpCapability Shader
      |%glsl = OpExtInstImport "GLSL.std.450"
      |OpMemoryModel Logical GLSL450
      |OpEntryPoint Vertex %main "main" %out
      |OpDecorate %gl_PerVertex Block
      |OpMemberDecorate %gl_PerVertex 0 BuiltIn Position
      |OpMemberDecorate %gl_PerVertex 1 BuiltIn ClipDistance
      |%void = OpTypeVoid
      |%float = OpTypeFloat 32
      |%v4float = OpTypeVector %float 4
      |%gl_PerVertex = OpTypeStruct %v4float %float
      |%out_ptr = OpTypePointer Output %gl_PerVertex
      |%out = OpVariable %out_ptr Output
      |%fn = OpTypeFunction %void
      |%main = OpFunction %void None %fn
      |%entry = OpLabel
      |OpReturn
      |OpFunctionEnd""".stripMargin
  )

  private val noSignedWrap = assemble(
    s"""; Version: 1.0
       |$openCL
       |OpEntryPoint Kernel %main "main"
       |OpDecorate %sum NoSignedWrap
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%one = OpConstant %uint 1
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |%sum = OpIAdd %uint %one %one
       |OpReturn
       |OpFunctionEnd""".stripMargin
  )

  private val validKernel = assemble(
    s"""$openCL
       |OpEntryPoint Kernel %main "main"
       |%void = OpTypeVoid
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin
  )

  private def rule(issue: Validation.Issue): String = issue match {
    case Validation.Issue.InvalidRule(violation)    => violation.rule
    case Validation.Issue.InvalidOperand(violation) => violation.rule
    case _                                          => ""
  }

  private def tolerated(
      module: Module,
      environment: Validation.Environment,
      expected: String
  )(using munit.Location): Unit = {
    val compatible = Validation.check(module, environment, Validation.Policy.Compatible)
    assertEquals(compatible.outcome, ValidationOutcome.Accepted)
    assert(
      compatible.warnings.exists(rule(_) == expected),
      compatible.warnings.map(_.message).mkString("; ")
    )
    Validation.check(module, environment, Validation.Policy.Strict) match {
      case Validation.Report(ValidationOutcome.Rejected(issues), warnings, _) =>
        assert(issues.exists(rule(_) == expected), issues.map(_.message).mkString("; "))
        assert(warnings.isEmpty, warnings.map(_.message).mkString("; "))
      case other => fail(s"expected rejection, found ${other.outcome}")
    }
  }

  test("a forward reference drivers run is a warning by default and rejected in strict mode") {
    tolerated(forwardReference, Validation.Environment.OpenCLCompute, "L0.id.forward")
  }

  test("a vendor capability without its extension is a warning by default and rejected in strict mode") {
    tolerated(arbitraryPrecision, Validation.Environment.OpenCLCompute, "L1.extension")
  }

  test("a built-in member decoration without its capability is a warning by default and rejected in strict mode") {
    tolerated(clipDistance, Validation.Environment.VulkanGraphics, "L1.capability")
  }

  test("a decoration without its version or extension is a warning by default and rejected in strict mode") {
    tolerated(noSignedWrap, Validation.Environment.OpenCLCompute, "L1.extension")
  }

  test("a kernel module without an entry point warns by default and is rejected in strict mode") {
    val module = assemble(
      """OpCapability Kernel
        |OpMemoryModel Physical64 OpenCL
        |%void = OpTypeVoid
        |%fn = OpTypeFunction %void
        |%main = OpFunction %void None %fn
        |%entry = OpLabel
        |OpReturn
        |OpFunctionEnd""".stripMargin
    )
    val compatible = Validation.check(module, Validation.Environment.OpenCLCompute, Validation.Policy.Compatible)
    assertEquals(compatible.outcome, ValidationOutcome.Accepted)
    assert(
      compatible.warnings.contains(Validation.Issue.MissingKernelEntryPoint),
      compatible.warnings.map(_.message).mkString("; ")
    )
    Validation.check(module, Validation.Environment.OpenCLCompute, Validation.Policy.Strict).outcome match {
      case ValidationOutcome.Rejected(issues) =>
        assert(issues.contains(Validation.Issue.MissingKernelEntryPoint), issues.map(_.message).mkString("; "))
      case other => fail(s"expected rejection, found $other")
    }
  }

  test("a valid module has no warnings") {
    val report = Validation.check(validKernel, Validation.Environment.OpenCLCompute, Validation.Policy.Compatible)
    assertEquals(report.outcome, ValidationOutcome.Accepted)
    assert(report.warnings.isEmpty, report.warnings.map(_.message).mkString("; "))
  }

  test("the environment checks stay errors under the compatible policy") {
    val module = assemble(
      """OpCapability Kernel
         |OpMemoryModel Physical64 OpenCL
         |OpEntryPoint Kernel %main "main"
         |%void = OpTypeVoid
         |%fn = OpTypeFunction %void
         |%main = OpFunction %void None %fn
         |%entry = OpLabel
         |OpReturn
         |OpFunctionEnd""".stripMargin
    )
    Validation.check(module, Validation.Environment.VulkanCompute, Validation.Policy.Compatible).outcome match {
      case ValidationOutcome.Rejected(_) => ()
      case other                         => fail(s"expected rejection, found $other")
    }
  }
}
