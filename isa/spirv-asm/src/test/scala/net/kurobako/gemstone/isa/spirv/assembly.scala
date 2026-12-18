package net.kurobako.gemstone.isa.spirv

import munit.Location
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.*

/** SPIR-V test scaffolding for assembling and inspecting modules without executing them. */
private object assembly extends munit.Assertions {

  extension (context: StringContext) def spv(arguments: Any*)(using Location): Module = assemble(context.s(arguments*))

  def assemble(source: String)(using Location): Module =
    asm.Parser.parse(source).fold(error => fail(s"$error in\n$source"), identity)

  val openCLCapabilities: String =
    """OpCapability Addresses
      |OpCapability Kernel
      |OpCapability Int8
      |OpCapability Int16
      |OpCapability Int64
      |OpCapability Float16
      |OpCapability Float64
      |OpCapability Vector16""".stripMargin
  val openCLRest: String =
    """%opencl = OpExtInstImport "OpenCL.std"
      |OpMemoryModel Physical64 OpenCL""".stripMargin

  val openCL: String = openCLWith()

  /** The OpenCL prelude with further capability and extension declarations, each before the memory model. */
  def openCLWith(capabilities: String = "", extensions: String = ""): String =
    Vector(openCLCapabilities, capabilities, extensions, openCLRest).filter(_.nonEmpty).mkString("\n")

  val vulkanCapabilities: String = "OpCapability Shader"
  val vulkanRest: String         =
    """%glsl = OpExtInstImport "GLSL.std.450"
      |OpMemoryModel Logical GLSL450""".stripMargin

  val vulkan: String = vulkanWith()

  /** The Vulkan prelude with further capability and extension declarations, each before the memory model. */
  def vulkanWith(capabilities: String = "", extensions: String = ""): String =
    Vector(vulkanCapabilities, capabilities, extensions, vulkanRest).filter(_.nonEmpty).mkString("\n")

  def environment(module: Module): Validation.Environment = {
    val models = module.instructions.collect { case Instruction.EntryPoint(executionModel = model) =>
      model.words.head.raw
    }
    if (models.contains(ExecutionModel.Kernel)) Validation.Environment.OpenCLCompute
    else if (models.contains(ExecutionModel.GLCompute)) Validation.Environment.VulkanCompute
    else if (models.nonEmpty) Validation.Environment.VulkanGraphics
    else Validation.Environment.OpenCLLibrary
  }

  /** The rule an issue breaks, for a rule or an operand violation. */
  def rule(issue: Validation.Issue): String = issue match {
    case Validation.Issue.InvalidRule(violation)    => violation.rule
    case Validation.Issue.InvalidOperand(violation) => violation.rule
    case _                                          => ""
  }

  /** Asserts that `expected` is a warning under the compatible policy and a rejection under the strict one. */
  def tolerated(module: Module, environment: Validation.Environment, expected: String)(using Location): Unit = {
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

  /** Raw operands, only for modules that the assembler cannot express. */
  def operand(kind: OperandKind, values: Int*): Operand =
    Operand(kind, Vec.from(values.map(Word(_))).unsafe[NonEmpty[Vec[Word]]])

  /** A coverage witness: the text around one instruction, and the values its operands take. */
  case class Witness(prefix: String, opcode: String, operands: Vector[String], suffix: String) {
    def text(values: Vector[String]): String = {
      val name          = opcode.refine[NonEmpty[String]].fold(_ => fail(s"unknown opcode $opcode"), identity)
      val shapes        = Instruction.definitionsFor(name).head.shapes
      val hasResultType = shapes.headOption.exists(_.kind == OperandKind.IdResultType)
      val hasResult     = shapes.lift(if (hasResultType) 1 else 0).exists(_.kind == OperandKind.IdResult)
      val instruction   =
        if (hasResultType && hasResult) s"${values(1)} = $opcode ${values(0)} ${values.drop(2).mkString(" ")}"
        else if (hasResult) s"${values(0)} = $opcode ${values.drop(1).mkString(" ")}"
        else s"$opcode ${values.mkString(" ")}"
      s"$prefix$instruction$suffix"
    }
  }
}
