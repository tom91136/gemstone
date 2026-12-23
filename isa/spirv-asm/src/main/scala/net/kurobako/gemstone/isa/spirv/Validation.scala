package net.kurobako.gemstone.isa.spirv

import cats.data.Chain
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.graphics.VulkanDevice
import net.kurobako.gemstone.isa.*

object Validation {
  import Operand.*

  /** A broken rule: the index of the instruction in its module, the rule's stable id, where the rule comes from, and
    * what is wrong.
    */
  case class RuleViolation(instruction: Int, rule: String, source: String, detail: NonEmpty[String]) {
    def message: NonEmpty[String] =
      s"instruction $instruction: $detail ($rule from $source)".unsafe[NonEmpty[String]]
  }

  enum Issue derives CanEqual {
    case InvalidHeader(detail: NonEmpty[String])
    case InvalidOperand(violation: OperandViolation)
    case InvalidRule(violation: RuleViolation)
    case MissingKernelCapability
    case MissingKernelEntryPoint
    case MissingOpenCLMemoryModel
    case MissingShaderCapability
    case MissingGraphicsEntryPoint
    case MissingGLComputeEntryPoint
    case MissingGLSL450MemoryModel
    case UnsupportedFeature(detail: NonEmpty[String])
    case UnsupportedVersion(version: Version)

    def message: NonEmpty[String] = this match {
      case InvalidHeader(detail)       => detail
      case InvalidOperand(violation)   => violation.message
      case InvalidRule(violation)      => violation.message
      case MissingKernelCapability     => "OpCapability Kernel is required"
      case MissingKernelEntryPoint     => "an OpEntryPoint Kernel is required"
      case MissingOpenCLMemoryModel    => "an OpenCL physical-addressing OpMemoryModel is required"
      case MissingShaderCapability     => "OpCapability Shader is required"
      case MissingGraphicsEntryPoint   => "an OpEntryPoint Vertex or Fragment is required"
      case MissingGLComputeEntryPoint  => "an OpEntryPoint GLCompute is required"
      case MissingGLSL450MemoryModel   => "a GLSL450 or Vulkan OpMemoryModel is required"
      case UnsupportedFeature(detail)  => detail
      case UnsupportedVersion(version) =>
        s"SPIR-V ${version.major}.${version.minor} is newer than ${Instruction.version.major}.${Instruction.version.minor}"
    }
  }

  enum Environment derives CanEqual {
    case OpenCLCompute
    case OpenCLLibrary
    case VulkanCompute
    case VulkanGraphics
  }

  /** What a caller does with a module that breaks a specification rule: drivers run many such modules, so the default
    * is to report the broken rules as warnings and load it, and only strict mode rejects it.
    */
  enum Policy derives CanEqual {
    case Compatible
    case Strict
  }

  /** One validation's outcome, the broken rules a compatible policy tolerated, and the id reads that precede their
    * definition.
    */
  case class Report(
      outcome: ValidationOutcome[Issue],
      warnings: Vec[Issue],
      forwardReferences: Vec[ForwardReference] = Vec.empty
  ) derives CanEqual

  /** A read of `id` by the instruction at `instruction` before its definition. */
  case class ForwardReference(instruction: Int, id: Int) derives CanEqual

  private class Requirements(
      val capability: Int,
      val entryPoints: Set[Int],
      val acceptsMemoryModel: (Long, Long) => Boolean,
      val missingCapability: Issue,
      val missingEntryPoint: Issue,
      val missingMemoryModel: Issue,
      val requireEntryPoint: Boolean
  )

  private def issueWhen(condition: Boolean)(issue: => Issue): Chain[Issue] =
    if (condition) Chain.one(issue) else Chain.empty

  def environment(module: Module): Environment = {
    val models = module.instructions.collect { case Instruction.EntryPoint(executionModel = model) =>
      Operand.unsigned(model).toInt
    }
    if (models.contains(ExecutionModel.Kernel)) Environment.OpenCLCompute
    else if (models.contains(ExecutionModel.GLCompute)) Environment.VulkanCompute
    else if (models.contains(ExecutionModel.Vertex) || models.contains(ExecutionModel.Fragment))
      Environment.VulkanGraphics
    else if (isOpenCL(module)) Environment.OpenCLLibrary
    else Environment.VulkanGraphics
  }

  private def isOpenCL(module: Module): Boolean =
    module.instructions.exists {
      case Instruction.Capability(capability) => Operand.unsigned(capability) == Capability.Kernel
      case Instruction.MemoryModel(_, memory) => Operand.unsigned(memory) == MemoryModel.OpenCL
      case _                                  => false
    }

  def validate(
      module: Module,
      environment: Environment,
      policy: Policy = Policy.Compatible,
      device: Option[VulkanDevice] = None
  ): ValidationOutcome[Issue] =
    check(module, environment, policy, device).outcome

  def check(
      module: Module,
      environment: Environment,
      policy: Policy,
      device: Option[VulkanDevice] = None,
      preceding: Vec[Module] = Vec.empty
  ): Report = environment match {
    case Environment.OpenCLCompute | Environment.OpenCLLibrary =>
      checkEnvironment(module, environment, openCL, policy, device, preceding)
    case Environment.VulkanCompute =>
      checkEnvironment(
        module,
        environment,
        vulkan(Set(ExecutionModel.GLCompute), Issue.MissingGLComputeEntryPoint),
        policy,
        device,
        preceding
      )
    case Environment.VulkanGraphics => checkEnvironment(
        module,
        environment,
        vulkan(Set(ExecutionModel.Vertex, ExecutionModel.Fragment), Issue.MissingGraphicsEntryPoint),
        policy,
        device,
        preceding
      )
  }

  private val openCL: Requirements = Requirements(
    capability = Capability.Kernel,
    entryPoints = Set(ExecutionModel.Kernel),
    acceptsMemoryModel = (addressing, memory) =>
      (addressing == AddressingModel.Physical32 || addressing == AddressingModel.Physical64) &&
        (memory == MemoryModel.OpenCL || memory == MemoryModel.Vulkan),
    missingCapability = Issue.MissingKernelCapability,
    missingEntryPoint = Issue.MissingKernelEntryPoint,
    missingMemoryModel = Issue.MissingOpenCLMemoryModel,
    requireEntryPoint = true
  )

  private def vulkan(entryPoints: Set[Int], missingEntryPoint: Issue): Requirements = Requirements(
    capability = Capability.Shader,
    entryPoints = entryPoints,
    acceptsMemoryModel = (_, memory) => memory == MemoryModel.GLSL450 || memory == MemoryModel.Vulkan,
    missingCapability = Issue.MissingShaderCapability,
    missingEntryPoint = missingEntryPoint,
    missingMemoryModel = Issue.MissingGLSL450MemoryModel,
    requireEntryPoint = true
  )

  private def checkEnvironment(
      module: Module,
      environment: Environment,
      requirements: Requirements,
      policy: Policy,
      device: Option[VulkanDevice],
      preceding: Vec[Module]
  ): Report = {
    val facts        = ModuleFacts.of(module)
    val headerIssues =
      issueWhen(module.header.bound.toUnsigned.toLong == 0L)(Issue.InvalidHeader("id bound must be non-zero")) ++
        issueWhen(
          module.header.schema.toUnsigned.toLong != 0L
        )(Issue.InvalidHeader("reserved schema word must be zero"))
    val unsupported = Option.when(
      module.header.version.major > Instruction.version.major ||
        (module.header.version.major == Instruction.version.major &&
          module.header.version.minor > Instruction.version.minor)
    )(Issue.UnsupportedVersion(module.header.version))
    // decoded enumerant operands are single words
    val hasCapability = module.instructions.exists {
      case Instruction.Capability(capability) => unsigned(capability) == requirements.capability
      case _                                  => false
    }
    val entryPointPresent = module.instructions.exists {
      case Instruction.EntryPoint(executionModel = model) => requirements.entryPoints.contains(unsigned(model).toInt)
      case Instruction.ConditionalEntryPointINTEL(executionModel = model) =>
        requirements.entryPoints.contains(unsigned(model).toInt)
      case _ => false
    }
    val kernelEnvironment     = environment == Environment.OpenCLCompute || environment == Environment.OpenCLLibrary
    val unsupportedAddressing =
      if (kernelEnvironment) Option.empty[Issue]
      else
        module.instructions.collectFirst {
          case Instruction.MemoryModel(addressing, _)
              if unsigned(addressing) == AddressingModel.PhysicalStorageBuffer64.toLong =>
            Issue.UnsupportedFeature(
              "PhysicalStorageBuffer64 addressing needs the bufferDeviceAddress feature, which Gemstone does not support"
            )
        }
    val library    = kernelEnvironment && facts.capabilities.contains(Capability.Linkage)
    val entryIssue = issueWhen(requirements.requireEntryPoint && !entryPointPresent && !library)(
      requirements.missingEntryPoint
    )
    val hasMemoryModel = module.instructions.exists {
      case Instruction.MemoryModel(addressing, memory) =>
        requirements.acceptsMemoryModel(unsigned(addressing), unsigned(memory))
      case _ => false
    }
    // An OpenCL library without the Linkage capability is common on drivers, so the kernel environments only warn
    // about its missing entry point; a graphics or compute environment is asked for an entry point it must have.
    val baseIssues = Vec.from(
      (headerIssues ++
        issueWhen(!hasCapability)(requirements.missingCapability) ++
        (if (kernelEnvironment) Chain.empty else entryIssue) ++
        issueWhen(!hasMemoryModel)(requirements.missingMemoryModel)).toVector.view
    )
    val structure  = StructureCheck.check(module, facts)
    val vuidIssues = if (kernelEnvironment) Vec.empty[Issue]
    else
      VulkanCheck
        .violations(module, facts, environment, device, preceding)
        .map(Issue.InvalidRule(_))
    val deviceIssues = if (kernelEnvironment) Vec.empty[Issue]
    else
      device.fold(Vec.empty[Issue]) { advertised =>
        VulkanDeviceCheck.violations(module, advertised).map(Issue.InvalidRule(_))
      }
    val ruleIssues = Vec.from(
      (if (kernelEnvironment) entryIssue else Chain.empty).toVector.view ++
        RuleCheck.violations(facts, environment).view.map(Issue.InvalidOperand(_)) ++
        structure.violations.view.map(Issue.InvalidRule(_)) ++
        ControlFlowCheck.violations(facts).view.map(Issue.InvalidRule(_)) ++
        RequirementCheck.violations(module, facts).view.map(Issue.InvalidRule(_)) ++
        vuidIssues.view ++
        deviceIssues.view
    )
    val (invalidIssues, warnings) = policy match {
      case Policy.Strict     => (baseIssues ++ ruleIssues, Vec.empty[Issue])
      case Policy.Compatible => (baseIssues, ruleIssues)
    }
    val unsupportedIssues                 = Vec.from((unsupported.toVector ++ unsupportedAddressing.toVector).view)
    val outcome: ValidationOutcome[Issue] =
      if (invalidIssues.nonEmpty) ValidationOutcome.Rejected(invalidIssues.unsafe)
      else if (unsupportedIssues.nonEmpty) ValidationOutcome.Incomplete(unsupportedIssues.unsafe)
      else ValidationOutcome.Accepted
    Report(outcome, warnings, structure.forwardReferences)
  }
}
