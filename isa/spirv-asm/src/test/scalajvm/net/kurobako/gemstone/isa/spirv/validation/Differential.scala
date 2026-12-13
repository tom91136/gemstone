package net.kurobako.gemstone.isa.spirv.validation

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.isa.spirv.*

object Differential {

  enum Outcome derives CanEqual {
    case Accepted
    case Rejected(message: String)
    case Unsupported(message: String)
    case Undecodable(message: String)

    def accepted: Boolean = this match {
      case Accepted => true
      case _        => false
    }

    def label: String = this match {
      case Accepted       => "accepted"
      case Rejected(_)    => "rejected"
      case Unsupported(_) => "unsupported"
      case Undecodable(_) => "undecodable"
    }

    def detail: String = this match {
      case Accepted             => ""
      case Rejected(message)    => message
      case Unsupported(message) => message
      case Undecodable(message) => message
    }
  }

  enum Verdict(val label: String) derives CanEqual {
    case GemstoneWrong          extends Verdict("gemstone-wrong")
    case SpirvValMisses         extends Verdict("spirv-val-misses")
    case SpecificationAmbiguous extends Verdict("specification-ambiguous")
    case Invalid                extends Verdict("invalid")
  }

  object Verdict {
    def parse(label: String): Option[Verdict] = values.find(verdict => verdict.label == label)
  }

  case class Row(
      id: String,
      source: String,
      module: String,
      mutation: String,
      environment: String,
      target: String,
      gemstone: String,
      spirvVal: String,
      verdict: Verdict,
      gemstoneDetail: String,
      spirvValDetail: String,
      reduced: String
  )

  case class Gemstone(
      outcome: Outcome,
      issues: Vec[Validation.Issue],
      warnings: Vec[Validation.Issue] = Vec.empty
  )

  def gemstone(
      module: Module,
      environment: Validation.Environment,
      policy: Validation.Policy = Validation.Policy.Strict
  ): Gemstone = {
    val report = Validation.check(module, environment, policy)
    val check  = report.outcome match {
      case ValidationOutcome.Accepted           => Outcome.Accepted
      case ValidationOutcome.Rejected(issues)   => Outcome.Rejected(issues.map(_.message).mkString("; "))
      case ValidationOutcome.Incomplete(issues) =>
        Outcome.Unsupported(issues.map(_.message).mkString("; "))
    }
    val issues = report.outcome match {
      case ValidationOutcome.Rejected(values)   => values
      case ValidationOutcome.Incomplete(values) => values
      case ValidationOutcome.Accepted           => Vec.empty[Validation.Issue]
    }
    Gemstone(check, issues, report.warnings)
  }

  def environment(module: Module): Validation.Environment = Validation.environment(module)

  def environment(name: String): Option[Validation.Environment] =
    Validation.Environment.values.find(environment => environment.toString == name)

  def target(module: Module, environment: Validation.Environment): String = environment match {
    case Validation.Environment.OpenCLCompute | Validation.Environment.OpenCLLibrary =>
      if (module.header.version.major == 1 && module.header.version.minor <= 2) "opencl2.2"
      else universal(module.header.version)
    case Validation.Environment.VulkanCompute | Validation.Environment.VulkanGraphics =>
      vulkan(module.header.version)
  }

  def universal(version: Version): String =
    if (version.major != 1) "spv1.6" else s"spv1.${math.min(version.minor, 6)}"

  def vulkan(version: Version): String =
    if (version.minor <= 0) "vulkan1.0"
    else if (version.minor <= 3) "vulkan1.1"
    else if (version.minor == 4) "vulkan1.1spv1.4"
    else if (version.minor == 5) "vulkan1.2"
    else "vulkan1.3"

  def verdict(module: Module, gemstone: Gemstone, reference: Outcome): Option[Verdict] =
    if (gemstone.outcome.accepted && gemstone.warnings.nonEmpty)
      reference match {
        case Outcome.Accepted       => Some(rejection(module, gemstone.warnings))
        case Outcome.Rejected(_)    => None
        case Outcome.Unsupported(_) => Some(Verdict.SpecificationAmbiguous)
        case Outcome.Undecodable(_) => Some(Verdict.SpecificationAmbiguous)
      }
    else
      (gemstone.outcome, reference) match {
        case (Outcome.Accepted, Outcome.Rejected(_))    => Some(Verdict.GemstoneWrong)
        case (Outcome.Undecodable(_), _)                => Some(Verdict.GemstoneWrong)
        case (Outcome.Rejected(_), Outcome.Accepted)    => Some(rejection(module, gemstone.issues))
        case (Outcome.Unsupported(_), _)                => Some(Verdict.SpecificationAmbiguous)
        case (_, Outcome.Unsupported(_))                => Some(Verdict.SpecificationAmbiguous)
        case (_, Outcome.Undecodable(_))                => Some(Verdict.SpecificationAmbiguous)
        case (Outcome.Accepted, Outcome.Accepted)       => None
        case (Outcome.Rejected(_), Outcome.Rejected(_)) => None
      }

  def rejection(module: Module, issues: Vec[Validation.Issue]): Verdict = {
    val evidence = issues.map(issue => evidenceFor(module, issue))
    if (evidence.contains(Verdict.SpirvValMisses)) Verdict.SpirvValMisses
    else if (evidence.contains(Verdict.SpecificationAmbiguous)) Verdict.SpecificationAmbiguous
    else Verdict.GemstoneWrong
  }

  private def evidenceFor(module: Module, issue: Validation.Issue): Verdict = issue match {
    case Validation.Issue.MissingKernelCapability => capability(module, Capability.Kernel)
    case Validation.Issue.MissingShaderCapability => capability(module, Capability.Shader)
    case Validation.Issue.MissingKernelEntryPoint | Validation.Issue.MissingGraphicsEntryPoint |
        Validation.Issue.MissingGLComputeEntryPoint =>
      if (declares(module, Capability.Linkage)) Verdict.GemstoneWrong else Verdict.SpirvValMisses
    case Validation.Issue.MissingOpenCLMemoryModel | Validation.Issue.MissingGLSL450MemoryModel =>
      Verdict.SpirvValMisses
    case Validation.Issue.InvalidHeader(_)       => Verdict.SpirvValMisses
    case Validation.Issue.UnsupportedFeature(_)  => Verdict.SpecificationAmbiguous
    case Validation.Issue.UnsupportedVersion(_)  => Verdict.SpecificationAmbiguous
    case Validation.Issue.InvalidOperand(_)      => Verdict.SpecificationAmbiguous
    case Validation.Issue.InvalidRule(violation) =>
      if (violation.rule.startsWith("L1.")) Verdict.SpirvValMisses else Verdict.GemstoneWrong
  }

  private def capability(module: Module, capability: Int): Verdict = {
    val fromEntryPoint = entryPointCapability(module).contains(capability)
    val fromGrammar    = module.instructions.exists { instruction =>
      InstructionRequirements.all.get(instruction.opcodeNumber.toInt).exists(requirements =>
        requirements.capabilities.exists(name => name == capabilityName(capability))
      )
    }
    if (fromEntryPoint || fromGrammar) Verdict.SpirvValMisses else Verdict.GemstoneWrong
  }

  private def capabilityName(capability: Int): String = capability match {
    case Capability.Kernel => "Kernel"
    case Capability.Shader => "Shader"
    case _                 => ""
  }

  private def entryPointCapability(module: Module): Option[Int] =
    module.instructions.iterator
      .flatMap {
        case Instruction.EntryPoint(executionModel = model) =>
          Operand.unsigned(model).toInt match {
            case ExecutionModel.Kernel                                                      => Some(Capability.Kernel)
            case ExecutionModel.GLCompute | ExecutionModel.Vertex | ExecutionModel.Fragment =>
              Some(Capability.Shader)
            case _ => None
          }
        case _ => None
      }
      .nextOption()

  private def declares(module: Module, capability: Int): Boolean =
    module.instructions.exists {
      case Instruction.Capability(declared) => Operand.unsigned(declared) == capability
      case _                                => false
    }

  def citation(gemstone: Outcome, reference: Outcome): String = (gemstone, reference) match {
    case (_, Outcome.Rejected(detail))    => detail
    case (Outcome.Rejected(detail), _)    => detail
    case (Outcome.Unsupported(detail), _) => detail
    case (Outcome.Undecodable(detail), _) => detail
    case _                                => ""
  }

  def normalise(text: String): String = text.split("\\s+").filter(_.nonEmpty).mkString(" ")

  def signature(detail: String): String = {
    val first = detail.linesIterator.map(normalise).find(_.nonEmpty).getOrElse("")
    first.replaceFirst("^error: line [0-9]+: ", "").trim
  }

  def ruleClass(signature: String): String =
    normalise(
      signature
        .replaceAll("\\[VUID-[^\\]]*\\]", " ")
        .replaceAll("%[A-Za-z0-9_]+", " ")
        .replaceAll("'[0-9]+'", "' '")
        .replaceAll("[0-9]+", " ")
    )
}
