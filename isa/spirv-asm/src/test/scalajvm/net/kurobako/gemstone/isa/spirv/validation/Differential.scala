package net.kurobako.gemstone.isa.spirv.validation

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

  def gemstone(module: Module, environment: Validation.Environment): Outcome =
    Validation.validate(module, environment) match {
      case ValidationOutcome.Accepted           => Outcome.Accepted
      case ValidationOutcome.Rejected(issues)   => Outcome.Rejected(issues.map(_.message).mkString("; "))
      case ValidationOutcome.Incomplete(issues) => Outcome.Unsupported(issues.map(_.message).mkString("; "))
    }

  def environment(module: Module): Validation.Environment = {
    val models = module.instructions.collect { case Instruction.EntryPoint(executionModel = model) =>
      Operand.unsigned(model).toInt
    }
    if (models.contains(ExecutionModel.Kernel)) Validation.Environment.OpenCLCompute
    else if (models.contains(ExecutionModel.GLCompute)) Validation.Environment.VulkanCompute
    else if (models.contains(ExecutionModel.Vertex) || models.contains(ExecutionModel.Fragment))
      Validation.Environment.VulkanGraphics
    else if (openCL(module)) Validation.Environment.OpenCLLibrary
    else Validation.Environment.VulkanGraphics
  }

  def environment(name: String): Option[Validation.Environment] =
    Validation.Environment.values.find(environment => environment.toString == name)

  private def openCL(module: Module): Boolean =
    module.instructions.exists {
      case Instruction.Capability(capability) => Operand.unsigned(capability) == Capability.Kernel
      case Instruction.MemoryModel(_, memory) => Operand.unsigned(memory) == MemoryModel.OpenCL
      case _                                  => false
    }

  def target(module: Module, environment: Validation.Environment): String = environment match {
    case Validation.Environment.OpenCLCompute | Validation.Environment.OpenCLLibrary =>
      if (module.header.version.major == 1 && module.header.version.minor <= 2) "opencl2.2"
      else universal(module.header.version)
    case Validation.Environment.VulkanCompute | Validation.Environment.VulkanGraphics =>
      vulkan(module.header.version)
  }

  def universal(version: Version): String =
    if (version.major == 1) s"spv1.${version.minor}" else "spv1.0"

  def vulkan(version: Version): String =
    if (version.minor <= 0) "vulkan1.0"
    else if (version.minor <= 3) "vulkan1.1"
    else if (version.minor == 4) "vulkan1.1spv1.4"
    else if (version.minor == 5) "vulkan1.2"
    else "vulkan1.3"

  def verdict(gemstone: Outcome, reference: Outcome): Option[Verdict] = (gemstone, reference) match {
    case (Outcome.Accepted, Outcome.Rejected(_))    => Some(Verdict.GemstoneWrong)
    case (Outcome.Undecodable(_), _)                => Some(Verdict.GemstoneWrong)
    case (Outcome.Rejected(_), Outcome.Accepted)    => Some(Verdict.SpecificationAmbiguous)
    case (Outcome.Unsupported(_), _)                => Some(Verdict.SpecificationAmbiguous)
    case (_, Outcome.Unsupported(_))                => Some(Verdict.SpecificationAmbiguous)
    case (_, Outcome.Undecodable(_))                => Some(Verdict.SpecificationAmbiguous)
    case (Outcome.Accepted, Outcome.Accepted)       => None
    case (Outcome.Rejected(_), Outcome.Rejected(_)) => None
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
}
