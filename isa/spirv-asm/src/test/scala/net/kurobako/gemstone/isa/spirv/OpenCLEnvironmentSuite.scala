package net.kurobako.gemstone.isa.spirv

import assembly.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.testing.*

class OpenCLEnvironmentSuite extends Suite {

  private def module(types: String = "", body: String = ""): Module =
    assemble(
      s"""OpCapability Addresses
         |OpCapability Kernel
         |OpMemoryModel Physical64 OpenCL
         |OpEntryPoint Kernel %main "main"
         |%void = OpTypeVoid
         |%uint = OpTypeInt 32 0
         |%float = OpTypeFloat 32
         |%fn = OpTypeFunction %void
         |%uintptr = OpTypePointer Function %uint
         |$types
         |%scope = OpConstant %uint 2
         |%sem = OpConstant %uint 0
         |%one = OpConstant %uint 1
         |%main = OpFunction %void None %fn
         |%entry = OpLabel
         |%var = OpVariable %uintptr Function
         |$body
         |OpReturn
         |OpFunctionEnd""".stripMargin
    )

  private def rule(issue: Validation.Issue): String = issue match {
    case Validation.Issue.InvalidRule(violation)    => violation.rule
    case Validation.Issue.InvalidOperand(violation) => violation.rule
    case _                                          => ""
  }

  private def tolerated(module: Module, expected: String)(using munit.Location): Unit = {
    val environment = Validation.Environment.OpenCLCompute
    val compatible  = Validation.check(module, environment, Validation.Policy.Compatible)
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

  test("a valid OpenCL kernel has no warnings") {
    val report = Validation.check(
      module(body = "%loaded = OpAtomicLoad %uint %var %scope %sem"),
      Validation.Environment.OpenCLCompute,
      Validation.Policy.Compatible
    )
    assertEquals(report.outcome, ValidationOutcome.Accepted)
    assert(report.warnings.isEmpty, report.warnings.map(_.message).mkString("; "))
  }

  test("a signed integer type warns by default and is rejected in strict mode") {
    tolerated(module(types = "%sint = OpTypeInt 32 1"), "OpTypeInt.Signedness.OpenCL")
  }

  test("an arbitrary precision capability allows a non-byte integer width") {
    def report(capability: String): Validation.Report =
      Validation.check(
        assemble(
          s"""${openCLWith(
              capabilities = capability,
              extensions =
                if (capability.nonEmpty) "OpExtension \"SPV_ALTERA_arbitrary_precision_integers\"" else ""
            )}
             |OpEntryPoint Kernel %main "main"
             |%void = OpTypeVoid
             |%narrow = OpTypeInt 13 0
             |%fn = OpTypeFunction %void
             |%main = OpFunction %void None %fn
             |%entry = OpLabel
             |OpReturn
             |OpFunctionEnd""".stripMargin
        ),
        Validation.Environment.OpenCLCompute,
        Validation.Policy.Strict
      )
    assert(report("").outcome match {
      case ValidationOutcome.Rejected(_) => true
      case _                             => false
    })
    assertEquals(
      report("OpCapability ArbitraryPrecisionIntegersALTERA").outcome,
      ValidationOutcome.Accepted
    )
  }

  test("a non-zero image Sampled operand warns by default and is rejected in strict mode") {
    tolerated(module(types = "%img = OpTypeImage %void 2D 0 0 0 1 Unknown"), "OpTypeImage.Sampled.OpenCL")
  }

  test("the relaxed printf extension allows another address space for format") {
    def printfRules(extension: String): Vec[String] =
      Validation.check(
        assemble(
          s"""${openCLWith(extensions = extension)}
             |OpEntryPoint Kernel %main "main"
             |%void = OpTypeVoid
             |%int = OpTypeInt 32 0
             |%char = OpTypeInt 8 0
             |%charptr = OpTypePointer CrossWorkgroup %char
             |%format = OpVariable %charptr CrossWorkgroup
             |%fn = OpTypeFunction %void
             |%main = OpFunction %void None %fn
             |%entry = OpLabel
             |%result = OpExtInst %int %opencl printf %format
             |OpReturn
             |OpFunctionEnd""".stripMargin
        ),
        Validation.Environment.OpenCLCompute,
        Validation.Policy.Strict
      ) match {
        case Validation.Report(ValidationOutcome.Rejected(issues), _, _) =>
          issues.map(rule).filter(_.contains("printf"))
        case other => Vec.empty[String]
      }
    assertEquals(printfRules(""), Vec("OpenCL.std.printf.format.Pointer"))
    assertEquals(
      printfRules("OpExtension \"SPV_EXT_relaxed_printf_string_address_space\""),
      Vec.empty[String]
    )
  }

  test("an atomic on a non-kernel pointer warns by default and is rejected in strict mode") {
    tolerated(
      module(
        types = "%ucptr = OpTypePointer UniformConstant %uint",
        body = "%ucval = OpUndef %ucptr\n%added = OpAtomicIAdd %uint %ucval %scope %sem %one"
      ),
      "OpAtomicIAdd.Pointer.OpenCL"
    )
  }

  test("an operand the facts cannot decide is not a violation") {
    val violations = RuleCheck.violations(
      module(body = "%added = OpAtomicIAdd %uint %undefined %scope %sem %one"),
      Validation.Environment.OpenCLCompute
    )
    assertEquals(violations.filter(_.rule == "OpAtomicIAdd.Pointer.OpenCL"), Vec.empty[OperandViolation])
  }

  test("an undefined result type or value is undecided, not a violation") {
    val violations = RuleCheck.violations(
      module(body =
        "%loaded = OpAtomicLoad %undefinedType %var %scope %sem\n" +
          "%added = OpAtomicIAdd %uint %var %scope %sem %undefinedValue"
      ),
      Validation.Environment.OpenCLCompute
    )
    assertEquals(
      violations.filter(violation => violation.rule.endsWith(".OpenCL")),
      Vec.empty[OperandViolation]
    )
  }
}
