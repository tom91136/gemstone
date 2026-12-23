package net.kurobako.gemstone.isa.spirv

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.graphics.VulkanDevice
import scala.collection.mutable

private[spirv] sealed trait StructuralPredicate

private[spirv] object StructuralPredicate {
  given CanEqual[StructuralPredicate, StructuralPredicate] = CanEqual.derived
}

private[spirv] sealed trait FeaturePredicate

private[spirv] object FeaturePredicate {
  given CanEqual[FeaturePredicate, FeaturePredicate] = CanEqual.derived
}

private[spirv] sealed trait PipelinePredicate

private[spirv] object PipelinePredicate {
  given CanEqual[PipelinePredicate, PipelinePredicate] = CanEqual.derived
}

private[spirv] enum VulkanPredicate derives CanEqual {
  case AddressingModelAllowed(values: Vec[Long])                            extends VulkanPredicate, StructuralPredicate
  case EntryPointCallGraphAcyclic                                           extends VulkanPredicate, StructuralPredicate
  case ScopeLimited(role: VulkanFacts.ScopeRole, values: Vec[Long])         extends VulkanPredicate, StructuralPredicate
  case ScopeWorkgroupModels(role: VulkanFacts.ScopeRole, models: Vec[Long]) extends VulkanPredicate, StructuralPredicate
  case MemoryScopeInvocationRelaxed                                         extends VulkanPredicate, StructuralPredicate
  case SubgroupVoteMemoryScope                                              extends VulkanPredicate, StructuralPredicate
  case BarrierExecutionScopeSubgroup(models: Vec[Long])                     extends VulkanPredicate, StructuralPredicate
  case ComputeLocalSizeRequired                                             extends VulkanPredicate, StructuralPredicate
  case StaticPushConstantUnique                                             extends VulkanPredicate, StructuralPredicate
  case MemoryOrderAtMostOne                                                 extends VulkanPredicate, StructuralPredicate
  case NoSequentiallyConsistent                                             extends VulkanPredicate, StructuralPredicate
  case AtomicStoreNoAcquire                                                 extends VulkanPredicate, StructuralPredicate
  case AtomicLoadNoRelease                                                  extends VulkanPredicate, StructuralPredicate
  case MemoryBarrierNotRelaxed                                              extends VulkanPredicate, StructuralPredicate
  case OrderRequiresStorageBits                                             extends VulkanPredicate, StructuralPredicate
  case StorageBitsRequireOrder                                              extends VulkanPredicate, StructuralPredicate
  case MakeAvailableRelease                                                 extends VulkanPredicate, StructuralPredicate
  case MakeVisibleAcquire                                                   extends VulkanPredicate, StructuralPredicate
  case BarrierNoVolatile                                                    extends VulkanPredicate, StructuralPredicate
  case CompareExchangeUnequalNoRelease                                      extends VulkanPredicate, StructuralPredicate
  case CompareExchangeUnequalStronger                                       extends VulkanPredicate, StructuralPredicate
  case CompareExchangeUnequalStorage                                        extends VulkanPredicate, StructuralPredicate
  case CompareExchangeUnequalMakeVisible                                    extends VulkanPredicate, StructuralPredicate
  case CompareExchangeUnequalVolatile                                       extends VulkanPredicate, StructuralPredicate
  case StorageBlockStruct(storageClasses: Vec[Long], decorations: Vec[Long])
      extends VulkanPredicate, StructuralPredicate
  case DescriptorDecorated(storageClasses: Vec[Long]) extends VulkanPredicate, StructuralPredicate
  case InputAttachmentStorageClass                    extends VulkanPredicate, StructuralPredicate
  case DescriptorStorageCorrespondence                extends VulkanPredicate, StructuralPredicate
  case BoolInterfaceBuiltIn                           extends VulkanPredicate, StructuralPredicate
  case UntypedVariableDataType                        extends VulkanPredicate, StructuralPredicate
  case UntypedUniformConstantHeap                     extends VulkanPredicate, StructuralPredicate
  case FloatEncodingInterface(encodings: Vec[Long])   extends VulkanPredicate, StructuralPredicate
  case LoadDescriptorDecorated(resultClass: String)   extends VulkanPredicate, StructuralPredicate
  case UntypedPointerStorage(values: Vec[Long])       extends VulkanPredicate, StructuralPredicate
  case StoreOpaqueObject                              extends VulkanPredicate, StructuralPredicate
  case StoreUniformBlock                              extends VulkanPredicate, StructuralPredicate
  case RuntimeArrayInstantiation                      extends VulkanPredicate, StructuralPredicate
  case ArrayLengthUniformBlock                        extends VulkanPredicate, StructuralPredicate
  case StructOpaque                                   extends VulkanPredicate, StructuralPredicate
  case AtomicPointerStorage(values: Vec[Long])        extends VulkanPredicate, StructuralPredicate
  case PtrAccessChainStorage(values: Vec[Long])       extends VulkanPredicate, StructuralPredicate
  case PtrAccessChainCapability(storageClass: Long, capabilities: Vec[Long])
      extends VulkanPredicate, StructuralPredicate
  case ImageSampledType                           extends VulkanPredicate, StructuralPredicate
  case SampledImageSampled                        extends VulkanPredicate, StructuralPredicate
  case ImageFormatMatch                           extends VulkanPredicate, StructuralPredicate
  case TexelPointerAtomicFormat(untyped: Boolean) extends VulkanPredicate, StructuralPredicate
  case ImageQuerySampled                          extends VulkanPredicate, StructuralPredicate
  case SubpassDataShape                           extends VulkanPredicate, StructuralPredicate
  case SubpassDataCoordinates                     extends VulkanPredicate, StructuralPredicate
  case ImageOffsetSampled                         extends VulkanPredicate, StructuralPredicate
  case ImageGatherComponentConstant               extends VulkanPredicate, StructuralPredicate
  case ImageDrefNot3D                             extends VulkanPredicate, StructuralPredicate
  case ImageReadResultVector                      extends VulkanPredicate, StructuralPredicate
  case LocationRequiredNonStruct                  extends VulkanPredicate, StructuralPredicate
  case LocationRequiredStruct                     extends VulkanPredicate, StructuralPredicate
  case MemberLocationForbidden                    extends VulkanPredicate, StructuralPredicate
  case MemberLocationRequired                     extends VulkanPredicate, StructuralPredicate
  case PerVertexInput                             extends VulkanPredicate, StructuralPredicate
  case PerVertexFragmentArray                     extends VulkanPredicate, StructuralPredicate
  case ComponentTypeAllowed                       extends VulkanPredicate, StructuralPredicate
  case ComponentFits(doubled: Boolean)            extends VulkanPredicate, StructuralPredicate
  case ComponentValue64                           extends VulkanPredicate, StructuralPredicate
  case ComponentVector64                          extends VulkanPredicate, StructuralPredicate
  case ComponentArrayOfArrays(model: Long)        extends VulkanPredicate, StructuralPredicate
  case InterfaceSlotOverlap(storageClass: Long, models: Vec[Long], sameIndex: Boolean)
      extends VulkanPredicate, StructuralPredicate
  case InputInterpolationConflict                                    extends VulkanPredicate, StructuralPredicate
  case GroupBallotBitCountOperation                                  extends VulkanPredicate, StructuralPredicate
  case SpecializationConstantVariable(sized: String)                 extends VulkanPredicate, StructuralPredicate
  case DynamicIndexing(kind: String, capability: Long)               extends VulkanPredicate, StructuralPredicate
  case OffsetAligned(width: Long)                                    extends VulkanPredicate, StructuralPredicate
  case OffsetBaseTypes                                               extends VulkanPredicate, StructuralPredicate
  case OffsetBlockSize                                               extends VulkanPredicate, StructuralPredicate
  case OffsetFirstMember                                             extends VulkanPredicate, StructuralPredicate
  case XfbBufferStride                                               extends VulkanPredicate, StructuralPredicate
  case XfbBufferStream                                               extends VulkanPredicate, StructuralPredicate
  case XfbBufferOverlap                                              extends VulkanPredicate, StructuralPredicate
  case XfbBufferMemberConsistent                                     extends VulkanPredicate, StructuralPredicate
  case XfbCapture                                                    extends VulkanPredicate, StructuralPredicate
  case BuiltInAllowed(values: Vec[Long])                             extends VulkanPredicate, FeaturePredicate
  case ExplicitLayout                                                extends VulkanPredicate, FeaturePredicate
  case FPRoundingModeAllowed(values: Vec[Long])                      extends VulkanPredicate, FeaturePredicate
  case InvariantStorage                                              extends VulkanPredicate, FeaturePredicate
  case EntryPointSignature                                           extends VulkanPredicate, FeaturePredicate
  case StorageClassAllowed(values: Vec[Long])                        extends VulkanPredicate, FeaturePredicate
  case StorageClassForbiddenIn(models: Vec[Long], values: Vec[Long]) extends VulkanPredicate, FeaturePredicate
  case StorageClassOnlyIn(models: Vec[Long], values: Vec[Long])      extends VulkanPredicate, FeaturePredicate
  case OriginLowerLeft                                               extends VulkanPredicate, FeaturePredicate
  case ExecutionModeForbidden(values: Vec[Long])                     extends VulkanPredicate, FeaturePredicate
  case InitializerStorageClass(values: Vec[Long])                    extends VulkanPredicate, FeaturePredicate
  case WorkgroupInitializerNull                                      extends VulkanPredicate, FeaturePredicate
  case UniformConstantType                                           extends VulkanPredicate, FeaturePredicate
  case StructVariable(storageClasses: Vec[Long], arrays: Boolean)    extends VulkanPredicate, FeaturePredicate
  case ImageSampled                                                  extends VulkanPredicate, FeaturePredicate
  case ImageDimNot(values: Vec[Long])                                extends VulkanPredicate, FeaturePredicate
  case DecorationForbidden(values: Vec[Long])                        extends VulkanPredicate, FeaturePredicate
  case DecorationStorageClass(decorations: Vec[Long], storageClasses: Vec[Long])
      extends VulkanPredicate, FeaturePredicate
  case DecorationStageForbidden(decorations: Vec[Long], model: Long, storageClass: Long)
      extends VulkanPredicate, FeaturePredicate
  case FragmentIntegerInputFlat                                      extends VulkanPredicate, FeaturePredicate
  case LocationNotBuiltIn                                            extends VulkanPredicate, FeaturePredicate
  case ComponentAtMost(limit: Long)                                  extends VulkanPredicate, FeaturePredicate
  case PushConstantInterfaceUnique                                   extends VulkanPredicate, FeaturePredicate
  case BuiltInInterfaceUnique(storageClass: Long)                    extends VulkanPredicate, FeaturePredicate
  case ComputeWorkGroupDimensionLimit(dimension: Int, limit: String) extends VulkanPredicate, FeaturePredicate
  case ComputeWorkGroupInvocationsLimit                              extends VulkanPredicate, FeaturePredicate
  case ComputeSharedMemoryLimit                                      extends VulkanPredicate, FeaturePredicate
  case LocalSizeIdMaintenance4                                       extends VulkanPredicate, FeaturePredicate
  case StorageWidth(
      storageClasses: Vec[Long],
      width: Long,
      feature: String,
      exception: String,
      untypedEscape: Boolean,
      block: Boolean = false
  ) extends VulkanPredicate,
      FeaturePredicate
  case GroupSubgroupExtendedTypes                                           extends VulkanPredicate, FeaturePredicate
  case AtomicWidth(storageClasses: Vec[Long], feature: String)              extends VulkanPredicate, FeaturePredicate
  case MemoryScopeFeature(scope: Long, enabled: String, disabled: String)   extends VulkanPredicate, FeaturePredicate
  case ReadClockScopeFeature(scope: Long, feature: String)                  extends VulkanPredicate, FeaturePredicate
  case StorageImageFormatDecorated(write: Boolean)                          extends VulkanPredicate, FeaturePredicate
  case SubpassDataInputAttachmentIndex                                      extends VulkanPredicate, FeaturePredicate
  case SubgroupSupportedStage                                               extends VulkanPredicate, FeaturePredicate
  case LocalSizeMultiple(mode: Long, axes: Vec[Long], divisor: Long)        extends VulkanPredicate, FeaturePredicate
  case InstructionScopeLimited(opcode: String, values: Vec[Long])           extends VulkanPredicate, FeaturePredicate
  case CooperativeMatrixPointerStorage(values: Vec[Long])                   extends VulkanPredicate, FeaturePredicate
  case ExecutionModeRequiresFeature(modes: Vec[Long], feature: String)      extends VulkanPredicate, FeaturePredicate
  case RotateClusterSize(feature: String)                                   extends VulkanPredicate, FeaturePredicate
  case InitializerRequiresFeature(storageClass: Long, feature: String)      extends VulkanPredicate, FeaturePredicate
  case ImageOffsetOperand(feature: String)                                  extends VulkanPredicate, FeaturePredicate
  case StorageWidthForbidden(storageClasses: Vec[Long], widths: Vec[Long])  extends VulkanPredicate, FeaturePredicate
  case VectorComponentCount(feature: String, limit: Long)                   extends VulkanPredicate, FeaturePredicate
  case UniformRuntimeArrayLastMember(feature: String)                       extends VulkanPredicate, FeaturePredicate
  case BitOperationBaseWidth(feature: String)                               extends VulkanPredicate, FeaturePredicate
  case CapabilityStageOnly(capability: Long, models: Vec[Long])             extends VulkanPredicate, FeaturePredicate
  case ExecutionModeStageOnly(mode: Long, models: Vec[Long])                extends VulkanPredicate, FeaturePredicate
  case ExecutionModeRequiresCapability(mode: Long, capability: Long)        extends VulkanPredicate, FeaturePredicate
  case ExecutionModeExcludesModes(mode: Long, excluded: Vec[Long])          extends VulkanPredicate, FeaturePredicate
  case StorageClassRequiresCapability(storageClass: Long, capability: Long) extends VulkanPredicate, FeaturePredicate
  case StorageClassImageDim(storageClass: Long, dim: Long)                  extends VulkanPredicate, FeaturePredicate
  case StorageClassImageSampled(storageClass: Long, sampled: Vec[Long])     extends VulkanPredicate, FeaturePredicate
  case StorageClassDecorations(storageClass: Long, required: Vec[Long], forbidden: Vec[Long])
      extends VulkanPredicate, FeaturePredicate
  case ImageQueryNotConsumed(storageClass: Long)        extends VulkanPredicate, FeaturePredicate
  case ViewportRelativeDecoration(models: Vec[Long])    extends VulkanPredicate, FeaturePredicate
  case ViewportRelativeCompanion(companions: Vec[Long]) extends VulkanPredicate, FeaturePredicate
  case InterfaceNoPointerStorage(storageClasses: Vec[Long], pointerStorage: Vec[Long])
      extends VulkanPredicate, FeaturePredicate
  case ForwardPointerStorage(values: Vec[Long])               extends VulkanPredicate, FeaturePredicate
  case PointerConversionWidth(width: Long)                    extends VulkanPredicate, FeaturePredicate
  case SubpassDataArrayInputAttachmentIndex                   extends VulkanPredicate, StructuralPredicate
  case GroupBroadcastIndexConstant(opcode: String)            extends VulkanPredicate, FeaturePredicate
  case CopyMemorySizeMultiple                                 extends VulkanPredicate, FeaturePredicate
  case ImageOffsetLimit(gather: Boolean, minimum: Boolean)    extends VulkanPredicate, FeaturePredicate
  case LocationLimit                                          extends VulkanPredicate, FeaturePredicate
  case ImageWriteTexelComponents                              extends VulkanPredicate, StructuralPredicate
  case LongVectorPointerStorage                               extends VulkanPredicate, StructuralPredicate
  case StorageNonWritable(feature: String, models: Vec[Long]) extends VulkanPredicate, FeaturePredicate
  case InterfaceInputDeclared                                 extends VulkanPredicate, PipelinePredicate
  case InterfaceComponentType                                 extends VulkanPredicate, PipelinePredicate
  case InterfaceDecorationMatch                               extends VulkanPredicate, PipelinePredicate
  case InterfaceVectorWidening                                extends VulkanPredicate, PipelinePredicate
}

private[spirv] object VulkanCheck {

  final case class Finding(instruction: Int, detail: String) derives CanEqual

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  def violations(
      module: Module,
      facts: ModuleFacts,
      environment: Validation.Environment,
      device: Option[VulkanDevice] = None,
      preceding: Vec[Module] = Vec.empty
  ): Vec[Validation.RuleViolation] = {
    val vulkan  = VulkanFacts.of(module, facts, device)
    val builder = Vec.newBuilder[Validation.RuleViolation]
    var index   = 0
    while (index < VulkanRuleTable.rules.length) {
      val rule = VulkanRuleTable.rules(index)
      if (rule.environments.contains(environment)) {
        rule.findings(vulkan).distinct.foreach(finding =>
          builder += Validation.RuleViolation(
            finding.instruction,
            rule.id,
            rule.citation,
            finding.detail.unsafe[NonEmpty[String]]
          )
        )
      }
      index += 1
    }
    if (environment == Validation.Environment.VulkanGraphics)
      preceding.foreach { other =>
        val precedingFacts = VulkanFacts.of(other, ModuleFacts.of(other), device)
        builder ++= VulkanPipelineCheck.violations(precedingFacts, vulkan)
      }
    builder.result()
  }

  final case class VulkanRule(
      id: String,
      predicate: VulkanPredicate,
      environments: Environments,
      citation: String
  ) {
    def findings(facts: VulkanFacts): Vec[Finding] = VulkanPredicates.findings(predicate, facts)
  }

  private object VulkanPredicates {

    private def deviceOnly(predicate: VulkanPredicate): Boolean = predicate match {
      case VulkanPredicate.ComputeWorkGroupDimensionLimit(_, _) | VulkanPredicate.ComputeWorkGroupInvocationsLimit |
          VulkanPredicate.ComputeSharedMemoryLimit | VulkanPredicate.LocalSizeIdMaintenance4 |
          VulkanPredicate.StorageWidth(_, _, _, _, _, _) | VulkanPredicate.GroupSubgroupExtendedTypes |
          VulkanPredicate.AtomicWidth(_, _) | VulkanPredicate.MemoryScopeFeature(_, _, _) |
          VulkanPredicate.ReadClockScopeFeature(_, _) | VulkanPredicate.StorageImageFormatDecorated(_) |
          VulkanPredicate.SubpassDataInputAttachmentIndex | VulkanPredicate.SubgroupSupportedStage |
          VulkanPredicate.ExecutionModeRequiresFeature(_, _) | VulkanPredicate.RotateClusterSize(_) |
          VulkanPredicate.InitializerRequiresFeature(_, _) | VulkanPredicate.ImageOffsetOperand(_) |
          VulkanPredicate.VectorComponentCount(_, _) | VulkanPredicate.UniformRuntimeArrayLastMember(_) |
          VulkanPredicate.BitOperationBaseWidth(_) | VulkanPredicate.GroupBroadcastIndexConstant(_) |
          VulkanPredicate.CopyMemorySizeMultiple | VulkanPredicate.ImageOffsetLimit(_, _) |
          VulkanPredicate.LocationLimit | VulkanPredicate.StorageNonWritable(_, _) =>
        true
      case _ => false
    }

    def findings(predicate: VulkanPredicate, facts: VulkanFacts): Vec[Finding] = predicate match {
      case _: PipelinePredicate                               => Vec.empty[Finding]
      case _ if deviceOnly(predicate) && facts.device.isEmpty => Vec.empty[Finding]
      case p: StructuralPredicate                             => structural(p, facts)
      case p: FeaturePredicate                                => feature(p, facts)
    }

    private def structural(p: StructuralPredicate, facts: VulkanFacts): Vec[Finding] = p match {
      case VulkanPredicate.AddressingModelAllowed(values) =>
        if (values.contains(facts.facts.addressingModel.toLong)) Vec.empty[Finding]
        else
          Vec(
            Finding(
              memoryModelInstruction(facts),
              s"addressing model ${addressingModelName(facts.facts.addressingModel.toLong)} is not allowed in Vulkan"
            )
          )
      case VulkanPredicate.EntryPointCallGraphAcyclic =>
        facts.entryPoints.flatMap { entry =>
          facts.facts.recursion(entry.function) match {
            case Some(function) =>
              Vec(
                Finding(
                  entry.instruction,
                  s"the call graph of entry point ${entry.function} is recursive through function $function"
                )
              )
            case None => Vec.empty[Finding]
          }
        }
      case VulkanPredicate.ScopeLimited(role, values) =>
        facts.scopes.collect {
          case use if use.value >= 0 && role.covers(use.role) && !values.contains(use.value) =>
            Finding(use.instruction, s"scope ${scopeName(use.value)} is not allowed here")
        }
      case VulkanPredicate.ScopeWorkgroupModels(role, models) =>
        facts.entryPoints
          .flatMap { entry =>
            if (models.contains(entry.executionModel)) Vec.empty[Finding]
            else {
              val instructions = facts.entryPointInstructions(entry)
              facts.scopes.collect {
                case use
                    if use.value == Scope.Workgroup.toLong && role.covers(use.role) &&
                      instructions.contains(use.instruction) =>
                  Finding(
                    use.instruction,
                    s"a Workgroup scope is not allowed in ${executionModelName(entry.executionModel)}"
                  )
              }
            }
          }
          .distinct
      case VulkanPredicate.MemoryScopeInvocationRelaxed =>
        facts.scopes.flatMap { use =>
          if (use.role != VulkanFacts.ScopeRole.Memory || use.value != Scope.Invocation.toLong) Vec.empty[Finding]
          else {
            val nonRelaxed = facts.semantics.exists(semantics =>
              semantics.instruction == use.instruction && semantics.value >= 0 &&
                (semantics.value & MemoryOrderAllBits) != 0
            )
            if (nonRelaxed) Vec(Finding(use.instruction, "an Invocation memory scope requires Relaxed memory order"))
            else Vec.empty[Finding]
          }
        }
      case VulkanPredicate.SubgroupVoteMemoryScope =>
        val declared = facts.facts.hasCapability(Capability.SubgroupVoteKHR.toLong) ||
          facts.facts.hasCapability(Capability.GroupNonUniform.toLong) ||
          facts.facts.hasCapability(Capability.SubgroupBallotKHR.toLong)
        if (declared) Vec.empty[Finding]
        else
          facts.scopes.collect {
            case use if use.role == VulkanFacts.ScopeRole.Memory && use.value == Scope.Subgroup.toLong =>
              Finding(
                use.instruction,
                "a Subgroup memory scope needs SubgroupVoteKHR, GroupNonUniform or SubgroupBallotKHR"
              )
          }
      case VulkanPredicate.BarrierExecutionScopeSubgroup(models) =>
        facts.entryPoints
          .flatMap { entry =>
            if (models.nonEmpty && !models.contains(entry.executionModel)) Vec.empty[Finding]
            else {
              val instructions = facts.entryPointInstructions(entry)
              facts.scopes.collect {
                case use
                    if use.role == VulkanFacts.ScopeRole.Execution && instructions.contains(use.instruction) &&
                      isControlBarrier(facts, use.instruction) && use.value >= 0 &&
                      use.value != Scope.Subgroup.toLong =>
                  Finding(
                    use.instruction,
                    s"a barrier in ${executionModelName(entry.executionModel)} must use Subgroup as its execution scope"
                  )
              }
            }
          }
          .distinct
      case VulkanPredicate.ComputeLocalSizeRequired =>
        val workgroupSize = facts.decorationApplications.exists(application =>
          application.decoration == Decoration.BuiltIn.toLong &&
            application.parameters.contains(BuiltIn.WorkgroupSize.toLong)
        )
        facts.entryPoints.collect {
          case entry
              if entry.executionModel == ExecutionModel.GLCompute.toLong && !workgroupSize &&
                !facts
                  .entryPointModes(entry.function)
                  .exists(mode =>
                    mode.mode == ExecutionMode.LocalSize.toLong || mode.mode == ExecutionMode.LocalSizeId.toLong
                  ) =>
            Finding(
              entry.instruction,
              "a compute entry point needs LocalSize, LocalSizeId or a WorkgroupSize decoration"
            )
        }
      case VulkanPredicate.StaticPushConstantUnique =>
        facts.entryPoints.flatMap { entry =>
          val (_, referenced) = facts.reachedOperands(entry)
          val count           = facts.variables.count(variable =>
            variable.storageClass == StorageClass.PushConstant.toLong && referenced.contains(variable.id)
          )
          if (count <= 1) Vec.empty[Finding]
          else
            Vec(Finding(
              entry.instruction,
              s"entry point ${entry.function} statically uses $count PushConstant variables"
            ))
        }
      case VulkanPredicate.MemoryOrderAtMostOne =>
        facts.semantics.collect {
          case use if use.value >= 0 && java.lang.Long.bitCount(use.value & MemoryOrderAllBits) > 1 =>
            Finding(use.instruction, "MemorySemantics must have at most one non-relaxed memory order bit set")
        }
      case VulkanPredicate.NoSequentiallyConsistent =>
        facts.semantics.collect {
          case use if use.value >= 0 && (use.value & SequentiallyConsistent) != 0 =>
            Finding(use.instruction, "MemorySemantics must not use SequentiallyConsistent in Vulkan")
        }
      case VulkanPredicate.AtomicStoreNoAcquire =>
        facts.semantics.collect {
          case use
              if use.value >= 0 && (use.value & (Acquire | AcquireRelease)) != 0 &&
                isAtomicStore(facts, use.instruction) =>
            Finding(use.instruction, "OpAtomicStore must not use Acquire or AcquireRelease memory order")
        }
      case VulkanPredicate.AtomicLoadNoRelease =>
        facts.semantics.collect {
          case use
              if use.value >= 0 && (use.value & (Release | AcquireRelease)) != 0 &&
                isAtomicLoad(facts, use.instruction) =>
            Finding(use.instruction, "OpAtomicLoad must not use Release or AcquireRelease memory order")
        }
      case VulkanPredicate.MemoryBarrierNotRelaxed =>
        facts.semantics.collect {
          case use
              if use.value >= 0 && (use.value & MemoryOrderAllBits) == 0 && isMemoryBarrier(facts, use.instruction) =>
            Finding(use.instruction, "OpMemoryBarrier must not use Relaxed memory order")
        }
      case VulkanPredicate.OrderRequiresStorageBits =>
        facts.semantics.collect {
          case use
              if use.value >= 0 && (use.value & MemoryOrderAllBits) != 0 &&
                (use.value & VulkanStorageBits) == 0 =>
            Finding(
              use.instruction,
              "a non-relaxed memory order needs a Vulkan-supported storage class semantics bit"
            )
        }
      case VulkanPredicate.StorageBitsRequireOrder =>
        facts.semantics.collect {
          case use
              if use.value >= 0 && (use.value & VulkanStorageBits) != 0 &&
                (use.value & MemoryOrderAllBits) == 0 =>
            Finding(
              use.instruction,
              "a Vulkan-supported storage class semantics bit needs a non-relaxed memory order"
            )
        }
      case VulkanPredicate.MakeAvailableRelease =>
        facts.semantics.collect {
          case use
              if use.value >= 0 && (use.value & MakeAvailable) != 0 && (use.value & (Release | AcquireRelease)) == 0 =>
            Finding(use.instruction, "MemorySemantics with MakeAvailable must use Release or AcquireRelease")
        }
      case VulkanPredicate.MakeVisibleAcquire =>
        facts.semantics.collect {
          case use
              if use.value >= 0 && (use.value & MakeVisible) != 0 && (use.value & (Acquire | AcquireRelease)) == 0 =>
            Finding(use.instruction, "MemorySemantics with MakeVisible must use Acquire or AcquireRelease")
        }
      case VulkanPredicate.BarrierNoVolatile =>
        facts.semantics.collect {
          case use
              if use.value >= 0 && (use.value & Volatile) != 0 &&
                (isControlBarrier(facts, use.instruction) || isMemoryBarrier(facts, use.instruction)) =>
            Finding(use.instruction, "barrier instructions must not use the Volatile memory semantics bit")
        }
      case VulkanPredicate.CompareExchangeUnequalNoRelease =>
        compareExchanges(facts).collect {
          case (instruction, _, unequal) if unequal >= 0 && (unequal & (Release | AcquireRelease)) != 0 =>
            Finding(instruction, "UnequalMemorySemantics must not use Release or AcquireRelease")
        }
      case VulkanPredicate.CompareExchangeUnequalStronger =>
        compareExchanges(facts).collect {
          case (instruction, equal, unequal)
              if equal >= 0 && unequal >= 0 &&
                (((unequal & SequentiallyConsistent) != 0 && (equal & SequentiallyConsistent) == 0) ||
                  ((unequal & Acquire) != 0 &&
                    (equal & (Acquire | Release | AcquireRelease | SequentiallyConsistent)) == 0)) =>
            Finding(
              instruction,
              "UnequalMemorySemantics must not use a stronger memory order than EqualMemorySemantics"
            )
        }
      case VulkanPredicate.CompareExchangeUnequalStorage =>
        compareExchanges(facts).collect {
          case (instruction, equal, unequal)
              if equal >= 0 && unequal >= 0 && (unequal & ~equal & VulkanStorageBits) != 0 =>
            Finding(
              instruction,
              "UnequalMemorySemantics must not have a storage class semantics bit that EqualMemorySemantics does not"
            )
        }
      case VulkanPredicate.CompareExchangeUnequalMakeVisible =>
        compareExchanges(facts).collect {
          case (instruction, equal, unequal) if equal >= 0 && unequal >= 0 && (unequal & ~equal & MakeVisible) != 0 =>
            Finding(instruction, "UnequalMemorySemantics must not have MakeVisible unless EqualMemorySemantics does")
        }
      case VulkanPredicate.CompareExchangeUnequalVolatile =>
        compareExchanges(facts).collect {
          case (instruction, equal, unequal)
              if equal >= 0 && unequal >= 0 && ((equal ^ unequal) & Volatile) != 0 =>
            Finding(instruction, "UnequalMemorySemantics must have Volatile exactly when EqualMemorySemantics does")
        }
      case VulkanPredicate.StorageBlockStruct(storageClasses, decorations) =>
        facts.variables.collect {
          case variable
              if storageClasses.contains(variable.storageClass) && {
                val base = facts.peelArrays(facts.dataType(variable))
                base < 0 || !decorations.exists(decoration => facts.hasDecoration(base, decoration))
              } =>
            Finding(
              variable.instruction,
              s"a variable in ${storageClassName(variable.storageClass)} must point to a structure decorated ${decorations.map(decorationName).mkString(" or ")}"
            )
        }
      case VulkanPredicate.DescriptorDecorated(storageClasses) =>
        facts.variables.collect {
          case variable
              if storageClasses.contains(variable.storageClass) &&
                !(facts.hasDecoration(variable.id, Decoration.DescriptorSet) &&
                  facts.hasDecoration(variable.id, Decoration.Binding)) &&
                !facts.hasDecoration(variable.id, Decoration.BuiltIn) =>
            Finding(
              variable.instruction,
              "a variable in this storage class must be decorated with DescriptorSet and Binding"
            )
        }
      case VulkanPredicate.InputAttachmentStorageClass =>
        facts.decorationRows.collect {
          case (instruction, target, decoration, _)
              if decoration == Decoration.InputAttachmentIndex.toLong &&
                !associatedVariables(facts, target).exists(_.storageClass == StorageClass.UniformConstant.toLong) =>
            Finding(instruction, "InputAttachmentIndex is only allowed on UniformConstant variables")
        }
      case VulkanPredicate.DescriptorStorageCorrespondence =>
        facts.variables.collect {
          case variable
              if (facts.hasDecoration(variable.id, Decoration.DescriptorSet) ||
                facts.hasDecoration(variable.id, Decoration.Binding)) &&
                !descriptorStorageClasses.contains(variable.storageClass) =>
            Finding(variable.instruction, "a DescriptorSet or Binding variable must be in a descriptor storage class")
        }
      case VulkanPredicate.BoolInterfaceBuiltIn =>
        facts.variables.collect {
          case variable
              if (variable.storageClass == StorageClass.Input.toLong ||
                variable.storageClass == StorageClass.Output.toLong) &&
                facts.typeOf(facts.dataType(variable)) == SPIRVType.Bool &&
                !facts.decorationsInTypeGraph(variable).exists(_.decoration == Decoration.BuiltIn.toLong) =>
            Finding(variable.instruction, "an Input or Output variable of type OpTypeBool must be decorated BuiltIn")
        }
      case VulkanPredicate.UntypedVariableDataType =>
        facts.variables.collect {
          case variable
              if isUntyped(facts, variable) && variable.storageClass != StorageClass.UniformConstant.toLong &&
                variable.dataType.isEmpty =>
            Finding(variable.instruction, "an OpUntypedVariableKHR outside UniformConstant needs a Data Type operand")
        }
      case VulkanPredicate.UntypedUniformConstantHeap =>
        facts.variables.collect {
          case variable
              if isUntyped(facts, variable) && variable.storageClass == StorageClass.UniformConstant.toLong &&
                variable.dataType.isEmpty =>
            Finding(
              variable.instruction,
              "an OpUntypedVariableKHR in UniformConstant without a Data Type needs SamplerHeapEXT or ResourceHeapEXT"
            )
        }
      case VulkanPredicate.FloatEncodingInterface(encodings) =>
        facts.variables.collect {
          case variable
              if (variable.storageClass == StorageClass.Input.toLong ||
                variable.storageClass == StorageClass.Output.toLong) &&
                facts.typeContains(
                  facts.dataType(variable),
                  id =>
                    facts.typeOf(id) match {
                      case SPIRVType.Floating(_, Some(encoding)) => encodings.contains(encoding)
                      case _                                     => false
                    }
                ) =>
            Finding(
              variable.instruction,
              "this floating-point encoding must not be used in an Input or Output variable"
            )
        }
      case VulkanPredicate.LoadDescriptorDecorated(resultClass) =>
        facts.facts.instructions.zipWithIndex.flatMap {
          case (Instruction.Load(resultType, _, pointer, _), instruction) =>
            val pointerId    = Operand.id(pointer)
            val storageClass = pointerStorageClass(facts, pointerId)
            val exempt       =
              resultClass == "AccelerationStructure" &&
                (storageClass.contains(StorageClass.Private.toLong) ||
                  storageClass.contains(StorageClass.Function.toLong))
            if (
              matchesClass(facts, resultClass, Operand.id(resultType)) && !exempt &&
              !pointerFromDescriptor(facts, pointerId)
            )
              Vec(Finding(instruction, s"an OpLoad of $resultClass must be from a descriptor-decorated variable"))
            else Vec.empty[Finding]
          case _ => Vec.empty[Finding]
        }
      case VulkanPredicate.UntypedPointerStorage(values) =>
        facts.facts.instructions.zipWithIndex.collect {
          case (Instruction.TypeUntypedPointerKHR(_, storageClass), instruction)
              if !values.contains(Operand.unsigned(storageClass)) =>
            Finding(
              instruction,
              s"storage class ${Operand.unsigned(storageClass)} is not allowed for OpTypeUntypedPointerKHR"
            )
        }
      case VulkanPredicate.StoreOpaqueObject =>
        facts.facts.instructions.zipWithIndex.collect {
          case (Instruction.Store(_, src, _), instruction)
              if facts.typeContains(resultTypeOf(facts, Operand.id(src)), id => isOpaqueType(facts, id)) =>
            Finding(instruction, "an opaque object must not be stored to or modified")
        }
      case VulkanPredicate.StoreUniformBlock =>
        facts.facts.instructions.zipWithIndex.collect {
          case (Instruction.Store(pointer, _, _), instruction)
              if facts.variable(facts.pointerBase(Operand.id(pointer))).exists(variable =>
                variable.storageClass == StorageClass.Uniform.toLong &&
                  facts.hasDecoration(facts.peelArrays(facts.dataType(variable)), Decoration.Block)
              ) =>
            Finding(instruction, "a Uniform Block variable must not be stored to")
        }
      case VulkanPredicate.RuntimeArrayInstantiation =>
        facts.variables.collect {
          case variable
              if facts.typeContains(
                facts.dataType(variable),
                id =>
                  facts.typeOf(id) match {
                    case SPIRVType.RuntimeArray(_) => true
                    case _                         => false
                  }
              ) && !runtimeArrayAllowed(facts, variable) =>
            Finding(variable.instruction, "OpTypeRuntimeArray is not instantiated in an allowed way")
        }
      case VulkanPredicate.ArrayLengthUniformBlock =>
        facts.facts.instructions.zipWithIndex.collect {
          case (Instruction.ArrayLength(_, _, structure, arrayMember), instruction)
              if facts.variable(facts.pointerBase(Operand.id(structure))).exists { variable =>
                variable.storageClass == StorageClass.Uniform.toLong && {
                  val member = Operand.unsigned(arrayMember).toInt
                  facts.typeOf(facts.peelArrays(facts.dataType(variable))) match {
                    case SPIRVType.Struct(members) =>
                      member >= 0 && member < members.length &&
                      (facts.typeOf(members(member)) match {
                        case SPIRVType.RuntimeArray(_) => true
                        case _                         => false
                      })
                    case _ => false
                  }
                }
              } =>
            Finding(instruction, "OpArrayLength must not read a runtime array of a Uniform Block")
        }
      case VulkanPredicate.StructOpaque =>
        if (facts.facts.hasCapability(Capability.DescriptorHeapEXT.toLong)) Vec.empty[Finding]
        else
          facts.facts.instructions.zipWithIndex.collect {
            case (Instruction.TypeStruct(_, members), instruction)
                if members.exists(member => isOpaqueType(facts, facts.peelArrays(Operand.id(member)))) =>
              Finding(instruction, "a structure type must not contain an opaque type")
          }
      case VulkanPredicate.AtomicPointerStorage(values) =>
        atomicPointers(facts).flatMap { (index, pointer) =>
          pointerStorageClass(facts, pointer) match {
            case Some(storageClass) if !values.contains(storageClass) =>
              Vec(Finding(index, s"storage class $storageClass is not allowed for an atomic pointer"))
            case _ => Vec.empty[Finding]
          }
        }
      case VulkanPredicate.PtrAccessChainStorage(values) =>
        ptrAccessChainBases(facts).flatMap {
          case (instruction, base) =>
            pointerStorageClass(facts, base) match {
              case Some(storageClass) if !values.contains(storageClass) =>
                Vec(Finding(instruction, s"a Base in storage class $storageClass is not allowed"))
              case _ => Vec.empty[Finding]
            }
        }
      case VulkanPredicate.PtrAccessChainCapability(storageClass, capabilities) =>
        ptrAccessChainBases(facts).flatMap {
          case (instruction, base) =>
            if (
              pointerStorageClass(facts, base).contains(storageClass) &&
              !capabilities.exists(capability => facts.facts.hasCapability(capability))
            )
              Vec(
                Finding(
                  instruction,
                  s"a Base in storage class $storageClass needs one of ${capabilities.map(capabilityName).mkString(", ")}"
                )
              )
            else Vec.empty[Finding]
        }
      case VulkanPredicate.ImageSampledType =>
        facts.facts.instructions.zipWithIndex.collect {
          case (Instruction.TypeImage(_, sampledType, _, _, _, _, _, _, _), instruction)
              if !scalarAllowedSampledType(facts, Operand.id(sampledType)) =>
            Finding(
              instruction,
              "the Sampled Type of OpTypeImage must be a 32-bit float, 64-bit integer or 32-bit integer scalar"
            )
        }
      case VulkanPredicate.SampledImageSampled =>
        facts.facts.instructions.zipWithIndex.collect {
          case (Instruction.TypeSampledImage(_, imageType), instruction)
              if facts.typeOf(Operand.id(imageType)) match {
                case SPIRVType.Image(_, _, _, _, _, 1L, _) => false
                case _                                     => true
              } =>
            Finding(instruction, "OpTypeSampledImage must have an OpTypeImage with a Sampled operand of 1")
        }
      case VulkanPredicate.ImageFormatMatch =>
        val declared = facts.facts.instructions.zipWithIndex.collect {
          case (Instruction.TypeImage(_, sampledType, _, _, _, _, _, imageFormat, _), instruction)
              if !formatTypeMatches(facts, Operand.unsigned(imageFormat), Operand.id(sampledType)) =>
            Finding(instruction, "the Image Format must match the Sampled Type")
        }
        val accessed = facts.facts.instructions.zipWithIndex.flatMap {
          case (instruction, index)
              if instruction.definition.shapes.exists(_.kind == OperandKind.ImageOperands) =>
            val mask     = imageOperandsMask(instruction).getOrElse(0L)
            val explicit =
              if ((mask & ImageOperands.SignExtend.toLong) != 0L) Some(1L)
              else if ((mask & ImageOperands.ZeroExtend.toLong) != 0L) Some(0L)
              else None
            firstIdOfType(facts, instruction, imageLike).toVector.flatMap { imageId =>
              imageTypeOf(facts, imageId).toVector.flatMap { image =>
                val sampledSignedness = facts.typeOf(image.sampledType) match {
                  case SPIRVType.Integer(_, signedness) => Some(signedness)
                  case _                                => None
                }
                (explicit.orElse(sampledSignedness), formatSignedness(image.format)) match {
                  case (Some(access), Some(format)) if access != format =>
                    Vec(Finding(index, "the Image Format signedness must match the signedness of the access"))
                  case _ => Vec.empty[Finding]
                }
              }
            }
          case _ => Vec.empty[Finding]
        }
        declared ++ accessed
      case VulkanPredicate.TexelPointerAtomicFormat(untyped) =>
        atomicPointers(facts).flatMap { (index, pointer) =>
          val format = facts.facts.definition(pointer) match {
            case Instruction.ImageTexelPointer(_, _, image, _, _) if !untyped =>
              imageTypeOf(facts, Operand.id(image)).map(_.format)
            case Instruction.UntypedImageTexelPointerEXT(_, _, imageType, _, _, _) if untyped =>
              facts.typeOf(Operand.id(imageType)) match {
                case SPIRVType.Image(_, _, _, _, _, _, format) => Some(format)
                case _                                         => None
              }
            case _ => None
          }
          format match {
            case Some(value) if !texelFormats.contains(value) =>
              Vec(Finding(
                index,
                "an atomic texel pointer needs an image format of R64i, R64ui, R32f, R32i or R32ui"
              ))
            case _ => Vec.empty[Finding]
          }
        }
      case VulkanPredicate.ImageQuerySampled =>
        facts.facts.instructions.zipWithIndex.collect {
          case (Instruction.ImageQuerySizeLod(_, _, image, _), index)
              if !imageSampled(facts, Operand.id(image)).contains(1L) =>
            Finding(index, "OpImageQuerySizeLod must consume an image with Sampled 1")
          case (Instruction.ImageQueryLod(_, _, sampledImage, _), index)
              if !imageSampled(facts, Operand.id(sampledImage)).contains(1L) =>
            Finding(index, "OpImageQueryLod must consume an image with Sampled 1")
          case (Instruction.ImageQueryLevels(_, _, image), index)
              if !imageSampled(facts, Operand.id(image)).contains(1L) =>
            Finding(index, "OpImageQueryLevels must consume an image with Sampled 1")
        }
      case VulkanPredicate.SubpassDataShape =>
        facts.facts.instructions.zipWithIndex.collect {
          case (Instruction.TypeImage(_, _, dim, _, arrayed, _, sampled, _, _), instruction)
              if Operand.unsigned(dim) == Dim.SubpassData.toLong &&
                (Operand.unsigned(arrayed) != 0L || Operand.unsigned(sampled) != 2L) =>
            Finding(instruction, "a SubpassData image must be non-arrayed with Sampled 2")
        }
      case VulkanPredicate.SubpassDataCoordinates =>
        facts.facts.instructions.zipWithIndex.collect {
          case (Instruction.ImageRead(_, _, image, coordinate, _), index)
              if imageDim(facts, Operand.id(image)).contains(Dim.SubpassData.toLong) &&
                !isZeroVectorConstant(facts, Operand.id(coordinate)) =>
            Finding(index, "the coordinates of a SubpassData read must be a constant vector (0,0)")
          case (Instruction.ImageWrite(image, coordinate, _, _), index)
              if imageDim(facts, Operand.id(image)).contains(Dim.SubpassData.toLong) &&
                !isZeroVectorConstant(facts, Operand.id(coordinate)) =>
            Finding(index, "the coordinates of a SubpassData write must be a constant vector (0,0)")
        }
      case VulkanPredicate.SubpassDataArrayInputAttachmentIndex =>
        facts.variables.collect {
          case variable
              if (facts.typeOf(facts.dataType(variable)) match {
                case SPIRVType.Array(_, _) => true
                case _                     => false
              }) &&
                imageType(facts, facts.dataType(variable)).exists(_.dim == Dim.SubpassData.toLong) &&
                !facts.hasDecoration(variable.id, Decoration.InputAttachmentIndex.toLong) =>
            Finding(
              variable.instruction,
              "an arrayed SubpassData image variable needs the InputAttachmentIndex decoration"
            )
        }
      case VulkanPredicate.ImageOffsetSampled =>
        facts.facts.instructions.zipWithIndex.flatMap {
          case (instruction, index) if usesOffsetOperand(instruction) =>
            firstIdOfType(facts, instruction, sampledImageLike) match {
              case Some(id) if !imageSampled(facts, id).contains(1L) =>
                Vec(
                  Finding(
                    index,
                    "an image instruction with an Offset operand must consume a Sampled Image with Sampled 1"
                  )
                )
              case _ => Vec.empty[Finding]
            }
          case _ => Vec.empty[Finding]
        }
      case VulkanPredicate.ImageGatherComponentConstant =>
        facts.facts.instructions.zipWithIndex.collect {
          case (Instruction.ImageGather(_, _, _, _, component, _), index)
              if !isConstantInstruction(facts, Operand.id(component)) =>
            Finding(index, "the Component operand of OpImageGather must be a constant instruction")
          case (Instruction.ImageSparseGather(_, _, _, _, component, _), index)
              if !isConstantInstruction(facts, Operand.id(component)) =>
            Finding(index, "the Component operand of OpImageSparseGather must be a constant instruction")
        }
      case VulkanPredicate.ImageDrefNot3D =>
        facts.facts.instructions.zipWithIndex.collect {
          case (instruction, index)
              if instruction.definition.opcode.raw.contains("Dref") &&
                firstIdOfType(facts, instruction, imageLike).exists(id =>
                  imageDim(facts, id).contains(Dim.Value3D.toLong)
                ) =>
            Finding(index, "a Dref image instruction must not consume a 3D image")
        }
      case VulkanPredicate.ImageReadResultVector =>
        facts.facts.instructions.zipWithIndex.collect {
          case (Instruction.ImageRead(resultType, _, _, _, _), index)
              if !isVectorOfFour(facts, Operand.id(resultType)) =>
            Finding(index, "the Result Type of OpImageRead must be a vector of four components")
          case (Instruction.ImageSparseRead(resultType, _, _, _, _), index)
              if !isSparseResultOfFour(facts, Operand.id(resultType)) =>
            Finding(index, "the Result Type of OpImageSparseRead must be a vector of four components")
        }
      case VulkanPredicate.LocationRequiredNonStruct =>
        unlocatedInterface(facts).collect {
          case (variable, data) if !facts.typeOf(data).isStruct =>
            Finding(variable.instruction, "an interface variable of non-structure type must be decorated Location")
        }
      case VulkanPredicate.LocationRequiredStruct =>
        unlocatedInterface(facts).collect {
          case (variable, data) if facts.typeOf(data).isStruct && !facts.hasDecoration(data, Decoration.Block) =>
            Finding(
              variable.instruction,
              "an interface variable of structure type without Block must be decorated Location"
            )
        }
      case VulkanPredicate.MemberLocationForbidden =>
        facts.variables.collect {
          case variable
              if interfaceVariable(facts, variable) &&
                facts.decorationParameters(variable.id, Decoration.Location).nonEmpty &&
                memberDecorated(facts, interfaceDataType(facts, variable), Decoration.Location) =>
            Finding(variable.instruction, "members of a structure variable decorated Location must not have Location")
        }
      case VulkanPredicate.MemberLocationRequired =>
        unlocatedInterface(facts).collect {
          case (variable, data) if facts.hasDecoration(data, Decoration.Block) && missingMemberLocation(facts, data) =>
            Finding(variable.instruction, "every member of a Block structure without Location must have Location")
        }
      case VulkanPredicate.PerVertexInput =>
        val fragmentIds = interfaceIds(facts, ExecutionModel.Fragment.toLong)
        facts.decorationRows.collect {
          case (instruction, target, decoration, _)
              if decoration == Decoration.PerVertexKHR.toLong &&
                !associatedVariables(facts, target).exists(variable =>
                  variable.storageClass == StorageClass.Input.toLong && fragmentIds.contains(variable.id)
                ) =>
            Finding(instruction, "PerVertexKHR is only allowed on Input variables in a fragment shader")
        }
      case VulkanPredicate.PerVertexFragmentArray =>
        val fragmentIds = interfaceIds(facts, ExecutionModel.Fragment.toLong)
        facts.variables.collect {
          case variable
              if fragmentIds.contains(variable.id) && variable.storageClass == StorageClass.Input.toLong &&
                facts.hasDecoration(variable.id, Decoration.PerVertexKHR) && {
                  facts.typeOf(facts.dataType(variable)) match {
                    case SPIRVType.Array(_, _) | SPIRVType.RuntimeArray(_) => false
                    case _                                                 => true
                  }
                } =>
            Finding(variable.instruction, "a fragment Input decorated PerVertexKHR must be declared as an array")
        }
      case VulkanPredicate.ComponentTypeAllowed =>
        componentTargets(facts).flatMap {
          case (instruction, target, member, _) =>
            val typeId = componentType(facts, target, member)
            if (typeId < 0 || componentShapeAllowed(facts, typeId)) Vec.empty[Finding]
            else Vec(Finding(instruction, "Component must not be used with this type"))
        }
      case VulkanPredicate.ComponentFits(doubled) =>
        componentShapes(facts).flatMap { (instruction, component, width, count) =>
          if (
            !doubled && width > 0 && width <= 32 && component + count > 4 ||
            doubled && width == 64 && component + 2 * count > 4
          ) Vec(Finding(instruction, "the Component decoration exceeds the components of a location"))
          else Vec.empty[Finding]
        }
      case VulkanPredicate.ComponentValue64 =>
        componentShapes(facts).flatMap { (instruction, component, width, count) =>
          if (width == 64 && count <= 2 && (component == 1 || component == 3))
            Vec(Finding(instruction, "Component must not be 1 or 3 for 64-bit data types"))
          else Vec.empty[Finding]
        }
      case VulkanPredicate.ComponentVector64 =>
        componentShapes(facts).flatMap { (instruction, _, width, count) =>
          if (width == 64 && count > 2)
            Vec(Finding(
              instruction,
              "Component must not be used for a 64-bit vector with more than two components"
            ))
          else Vec.empty[Finding]
        }
      case VulkanPredicate.ComponentArrayOfArrays(storageClass) =>
        facts.entryPoints
          .flatMap { entry =>
            if (
              entry.executionModel == ExecutionModel.TessellationControl.toLong ||
              entry.executionModel == ExecutionModel.Geometry.toLong ||
              (storageClass == StorageClass.Output.toLong && entry.executionModel == ExecutionModel.MeshNV.toLong)
            ) Vec.empty[Finding]
            else
              entry.interface.flatMap(id => facts.variable(id)).collect {
                case variable
                    if variable.storageClass == storageClass &&
                      facts.hasDecoration(variable.id, Decoration.Component) &&
                      isArrayOfArraysOfScalarOrVector(facts, facts.dataType(variable)) =>
                  Finding(variable.instruction, "Component is not allowed on arrays of arrays in this entry point")
              }
          }
          .distinct
      case VulkanPredicate.InterfaceSlotOverlap(storageClass, models, sameIndex) =>
        facts.entryPoints
          .flatMap { entry =>
            if (models.nonEmpty && !models.contains(entry.executionModel)) Vec.empty[Finding]
            else {
              val variables = entry.interface
                .flatMap(id => facts.variable(id))
                .filter(variable =>
                  variable.storageClass == storageClass &&
                    !facts.decorationsInTypeGraph(variable).exists(_.decoration == Decoration.BuiltIn.toLong)
                )
                .distinct
              val (findings, _) =
                variables.foldLeft((Vector.empty[Finding], Map.empty[(Long, Long, Long, Long, Long), (Int, Long)])) {
                  case ((found, occupied), variable) =>
                    val index            = facts.decorationParameters(variable.id, Decoration.Index).getOrElse(-1L)
                    val stream           = facts.decorationParameters(variable.id, Decoration.Stream).getOrElse(0L)
                    val patch            = if (facts.hasDecoration(variable.id, Decoration.Patch)) 1L else 0L
                    val (conflict, next) =
                      facts.interfaceSlots(variable, entry.executionModel).foldLeft((false, occupied)) {
                        case ((conflict, slots), (location, component)) =>
                          val key = (location, component, stream, patch, if (sameIndex) index else -1L)
                          slots.get(key) match {
                            case Some((owner, ownerIndex))
                                if owner != variable.id && (!sameIndex || ownerIndex == index) =>
                              (true, slots)
                            case Some(_) => (conflict, slots)
                            case None    => (conflict, slots.updated(key, (variable.id, index)))
                          }
                      }
                    if (conflict)
                      (
                        found :+ Finding(
                          variable.instruction,
                          s"${storageClassName(storageClass)} location assignment overlaps another variable"
                        ),
                        next
                      )
                    else (found, next)
                }
              Vec.from(findings)
            }
          }
          .distinct
      case VulkanPredicate.InputInterpolationConflict =>
        facts.entryPoints
          .filter(_.executionModel == ExecutionModel.Fragment.toLong)
          .flatMap { entry =>
            val variables = entry.interface
              .flatMap(id => facts.variable(id))
              .filter(variable =>
                variable.storageClass == StorageClass.Input.toLong &&
                  !facts.decorationsInTypeGraph(variable).exists(_.decoration == Decoration.BuiltIn.toLong)
              )
              .distinct
            val byLocation = mutable.HashMap.empty[Long, Vec[Long]]
            variables.flatMap { variable =>
              facts.decorationParameters(variable.id, Decoration.Location) match {
                case Some(location) =>
                  val interpolation = interpolationDecorations(facts, variable)
                  byLocation.get(location) match {
                    case Some(other) if other != interpolation =>
                      Vec(
                        Finding(
                          variable.instruction,
                          s"Location $location is shared with different interpolation decorations"
                        )
                      )
                    case Some(_) => Vec.empty[Finding]
                    case None    => byLocation(location) = interpolation; Vec.empty[Finding]
                  }
                case None => Vec.empty[Finding]
              }
            }
          }
          .distinct
      case VulkanPredicate.GroupBallotBitCountOperation =>
        facts.facts.instructions.zipWithIndex.collect {
          case (Instruction.GroupNonUniformBallotBitCount(_, _, _, operation, _), index)
              if Operand.unsigned(operation) > 2L =>
            Finding(
              index,
              "the group operation of OpGroupNonUniformBallotBitCount must be Reduce, InclusiveScan or ExclusiveScan"
            )
        }
      case VulkanPredicate.SpecializationConstantVariable(sized) =>
        val sizedTypes = specConstantSizedTypes(facts, sized == "Array")
        facts.variables.flatMap { variable =>
          val dataType = facts.dataType(variable)
          sizedTypes.find(typeId => facts.typeContains(dataType, id => id == typeId)) match {
            case Some(typeId) if !specConstantAllowed(facts, variable, typeId, dataType) =>
              Vec(
                Finding(
                  variable.instruction,
                  s"the type of variable ${variable.id} contains $typeId sized by a specialization constant"
                )
              )
            case _ => Vec.empty[Finding]
          }
        }
      case VulkanPredicate.DynamicIndexing(kind, capability) =>
        if (facts.facts.hasCapability(capability)) Vec.empty[Finding]
        else
          facts.facts.instructions.zipWithIndex.flatMap {
            case (instruction, index) =>
              accessChain(instruction) match {
                case Some((base, indexes)) =>
                  facts.variable(facts.pointerBase(Operand.id(base))) match {
                    case Some(variable) if resourceKind(facts, variable) == kind =>
                      if (hasDynamicArrayIndex(facts, variable, indexes))
                        Vec(Finding(
                          index,
                          s"an index into a $kind descriptor array must be a constant integral expression"
                        ))
                      else Vec.empty[Finding]
                    case _ => Vec.empty[Finding]
                  }
                case None => Vec.empty[Finding]
              }
          }
      case VulkanPredicate.OffsetAligned(width) =>
        offsetTargets(facts).flatMap {
          case (instruction, offset, typeId) =>
            if (typeId >= 0 && offset >= 0 && containsElementWidth(facts, typeId, width) && offset % (width / 8) != 0)
              Vec(Finding(instruction, s"an Offset of a $width-bit object must be aligned to ${width / 8} bytes"))
            else Vec.empty[Finding]
        }
      case VulkanPredicate.OffsetBaseTypes =>
        offsetTargets(facts).flatMap {
          case (instruction, _, typeId) =>
            if (typeId >= 0 && hasUnsupportedComponentWidth(facts, typeId))
              Vec(Finding(instruction, "an Offset-decorated object must only contain 32-bit or 64-bit components"))
            else Vec.empty[Finding]
        }
      case VulkanPredicate.OffsetBlockSize =>
        Vec.from(facts.outputInterfaceTypes.toVector.flatMap { structure =>
          val members = facts.typeOf(structure) match {
            case SPIRVType.Struct(members) => members.indices.toVector
            case _                         => Vector.empty[Int]
          }
          val offsets = members.flatMap(member =>
            facts.memberDecorationValue(structure, member, Decoration.Offset).map(member -> _)
          )
          val wide =
            members.exists(member => containsElementWidth(facts, structMemberType(facts, structure, member), 64L))
          if (offsets.isEmpty || !wide) Vector.empty[Finding]
          else {
            val sizes = offsets.map { (member, offset) =>
              val size = facts.typeSize(structMemberType(facts, structure, member))
              if (size < 0) -1L else offset + size
            }
            val total = sizes.foldLeft(-1L)((maximum, size) => if (size < 0) -1L else math.max(maximum, size))
            if (total >= 0 && total % 8 != 0)
              Vector(
                Finding(
                  firstInstruction(facts, structure),
                  "an output block with a 64-bit member must be a multiple of 8 bytes"
                )
              )
            else Vector.empty[Finding]
          }
        })
      case VulkanPredicate.OffsetFirstMember =>
        Vec.from(facts.outputInterfaceTypes.toVector.flatMap { structure =>
          val members = facts.typeOf(structure) match {
            case SPIRVType.Struct(members) => members.indices.toVector
            case _                         => Vector.empty[Int]
          }
          val first = facts.memberDecorationValue(structure, 0, Decoration.Offset)
          val wide  =
            members.exists(member => containsElementWidth(facts, structMemberType(facts, structure, member), 64L))
          (first, wide) match {
            case (Some(offset), true) if offset % 8 != 0 =>
              Vector(
                Finding(
                  firstInstruction(facts, structure),
                  "the first member of a block with 64-bit members must be 8-byte aligned"
                )
              )
            case _ => Vector.empty[Finding]
          }
        })
      case VulkanPredicate.XfbBufferStride =>
        facts.entryPoints.flatMap { entry =>
          val grouped = captures(facts, entry).filter(_.buffer.isDefined).groupBy(_.buffer)
          grouped.values.flatMap { group =>
            val strides = group.flatMap(_.stride).distinct
            if (strides.length > 1)
              Vec(Finding(group.head.instruction, "variables in one XfbBuffer must have identical XfbStride"))
            else Vec.empty[Finding]
          }
        }.distinct
      case VulkanPredicate.XfbBufferStream =>
        facts.entryPoints.flatMap { entry =>
          val all = captures(facts, entry)
          if (!all.exists(_.stream.isDefined)) Vec.empty[Finding]
          else
            all.filter(_.buffer.isDefined).groupBy(_.buffer).values.flatMap { group =>
              if (group.flatMap(_.stream).distinct.length > 1)
                Vec(Finding(group.head.instruction, "variables in one XfbBuffer must specify the same Stream"))
              else Vec.empty[Finding]
            }
        }.distinct
      case VulkanPredicate.XfbBufferOverlap =>
        facts.entryPoints.flatMap { entry =>
          captures(facts, entry).filter(capture =>
            capture.buffer.isDefined && capture.offset.isDefined && capture.size >= 0
          )
            .groupBy(_.buffer)
            .values
            .flatMap { group =>
              val ranges = group.flatMap(capture =>
                capture.offset.map(offset => (offset, offset + capture.size, capture.instruction))
              )
              val overlaps = ranges.indices.flatMap { first =>
                ((first + 1) until ranges.length).flatMap { second =>
                  val a = ranges(first)
                  val b = ranges(second)
                  if (a._1 < b._2 && b._1 < a._2)
                    Vector(Finding(b._3, "transform feedback ranges in one XfbBuffer must not overlap"))
                  else Vector.empty[Finding]
                }
              }
              Vec.from(overlaps.distinct)
            }
        }.distinct
      case VulkanPredicate.XfbBufferMemberConsistent =>
        facts.entryPoints.flatMap { entry =>
          entry.interface.flatMap(id => facts.variable(id)).flatMap { variable =>
            if (variable.storageClass != StorageClass.Output.toLong) Vec.empty[Finding]
            else {
              val blockBuffer = facts.decorationParameters(variable.id, Decoration.XfbBuffer)
              facts.typeOf(facts.dataType(variable)) match {
                case SPIRVType.Struct(members) =>
                  val values = members.indices.flatMap { member =>
                    facts.memberDecorationValue(
                      facts.dataType(variable),
                      member,
                      Decoration.XfbBuffer
                    ).orElse(blockBuffer)
                  }
                  if (values.distinct.length > 1)
                    Vec(Finding(variable.instruction, "block members in one block must specify the same XfbBuffer"))
                  else Vec.empty[Finding]
                case _ => Vec.empty[Finding]
              }
            }
          }
        }.distinct
      case VulkanPredicate.XfbCapture =>
        facts.entryPoints.flatMap { entry =>
          captures(facts, entry).flatMap { capture =>
            val decorated = capture.buffer.isDefined || capture.stride.isDefined
            if (decorated && (capture.offset.isEmpty || !capture.buffer.isDefined || !capture.stride.isDefined))
              Vec(Finding(capture.instruction, "transform feedback needs Offset with XfbBuffer and XfbStride"))
            else Vec.empty[Finding]
          }
        }.distinct
      case VulkanPredicate.ImageWriteTexelComponents =>
        facts.facts.instructions.zipWithIndex.flatMap {
          case (Instruction.ImageWrite(image, _, texel, _), index) =>
            val format = facts.typeOf(resultTypeOf(facts, Operand.id(image))) match {
              case SPIRVType.Image(_, _, _, _, _, _, format) => format
              case _                                         => 0L
            }
            (imageFormatComponents(format), texelComponents(facts, Operand.id(texel))) match {
              case (Some(required), Some(actual)) if actual < required =>
                Vec(Finding(index, s"the Texel operand has $actual components but the image format needs $required"))
              case _ => Vec.empty[Finding]
            }
          case _ => Vec.empty[Finding]
        }
      case VulkanPredicate.LongVectorPointerStorage =>
        facts.facts.instructions.zipWithIndex.collect {
          case (Instruction.TypePointer(_, storage, pointee), index)
              if !longVectorPointerStorageClasses.contains(Operand.unsigned(storage)) &&
                containsLongVector(facts, Operand.id(pointee)) =>
            Finding(
              index,
              "a pointer to a vector with more than four components must not have this storage class"
            )
        }
    }

    private def feature(p: FeaturePredicate, facts: VulkanFacts): Vec[Finding] = p match {
      case VulkanPredicate.BuiltInAllowed(values) =>
        facts.decorationRows.collect {
          case (instruction, _, decoration, parameters)
              if decoration == Decoration.BuiltIn.toLong && parameters.nonEmpty && !values.contains(parameters.head) =>
            Finding(instruction, s"BuiltIn ${parameters.head} is not listed in Built-In Variables")
        }
      case VulkanPredicate.ExplicitLayout =>
        facts.variables
          .flatMap { variable =>
            val storage = variable.storageClass.toInt
            if (
              storage == StorageClass.Uniform || storage == StorageClass.StorageBuffer ||
              storage == StorageClass.PushConstant || storage == StorageClass.UniformConstant ||
              storage == StorageClass.PhysicalStorageBuffer
            ) {
              val data = facts.peelArrays(facts.dataType(variable))
              facts.typeOf(data) match {
                case SPIRVType.Struct(_)
                    if facts.hasDecoration(data, Decoration.Block) ||
                      facts.hasDecoration(data, Decoration.BufferBlock) =>
                  explicitLayoutFindings(facts, data)
                case _ => Vec.empty[Finding]
              }
            } else Vec.empty[Finding]
          }
          .distinct
      case VulkanPredicate.FPRoundingModeAllowed(values) =>
        facts.decorationRows.collect {
          case (instruction, _, decoration, parameters)
              if decoration == Decoration.FPRoundingMode.toLong && parameters.nonEmpty &&
                !values.contains(parameters.head) =>
            Finding(instruction, "FPRoundingMode must be round-to-nearest-even or round-towards-zero")
        }
      case VulkanPredicate.InvariantStorage =>
        facts.decorationRows.collect {
          case (instruction, target, decoration, _)
              if decoration == Decoration.Invariant.toLong &&
                !associatedVariables(facts, target).exists(variable =>
                  variable.storageClass == StorageClass.Input.toLong ||
                    variable.storageClass == StorageClass.Output.toLong
                ) =>
            Finding(instruction, "Invariant is only allowed on Input or Output variables and their structures")
        }
      case VulkanPredicate.EntryPointSignature =>
        facts.entryPoints.flatMap { entry =>
          val function = facts.facts.definition(entry.function)
          val holds    = function match {
            case Instruction.Function(_, _, _, functionType) =>
              facts.typeOf(Operand.id(functionType)) match {
                case SPIRVType.Function(result, parameters) =>
                  facts.typeOf(result) == SPIRVType.Void && parameters.isEmpty
                case _ => false
              }
            case _ => false
          }
          if (holds) Vec.empty[Finding]
          else Vec(Finding(entry.instruction, s"entry point ${entry.function} must return void and take no arguments"))
        }
      case VulkanPredicate.StorageClassAllowed(values) =>
        facts.storageClassOperands.collect {
          case (instruction, storageClass) if !values.contains(storageClass) =>
            Finding(instruction, s"storage class $storageClass is not allowed in Vulkan")
        }
      case VulkanPredicate.StorageClassForbiddenIn(models, values) =>
        facts.entryPoints.flatMap { entry =>
          if (!models.contains(entry.executionModel)) Vec.empty[Finding]
          else
            facts.entryPointStorageClasses(entry).collect {
              case (instruction, storageClass) if values.contains(storageClass) =>
                Finding(
                  instruction,
                  s"storage class $storageClass is not allowed in ${executionModelName(entry.executionModel)}"
                )
            }
        }
      case VulkanPredicate.StorageClassOnlyIn(models, values) =>
        facts.entryPoints.flatMap { entry =>
          if (models.contains(entry.executionModel)) Vec.empty[Finding]
          else
            facts.entryPointStorageClasses(entry).collect {
              case (instruction, storageClass) if values.contains(storageClass) =>
                Finding(
                  instruction,
                  s"storage class $storageClass is only allowed in ${models.map(executionModelName).mkString(", ")}, not ${executionModelName(entry.executionModel)}"
                )
            }
        }
      case VulkanPredicate.OriginLowerLeft =>
        val forbidden = Vec.from(facts.executionModes.values.flatten.collect {
          case mode if mode.mode == ExecutionMode.OriginLowerLeft.toLong =>
            Finding(mode.instruction, "the OriginLowerLeft execution mode is not allowed in Vulkan")
        })
        val missing = facts.entryPoints.flatMap { entry =>
          val hasOrigin =
            facts.entryPointModes(entry.function).exists(mode => mode.mode == ExecutionMode.OriginUpperLeft.toLong)
          if (entry.executionModel != ExecutionModel.Fragment.toLong || hasOrigin) Vec.empty[Finding]
          else Vec(Finding(entry.instruction, "a fragment entry point must declare OriginUpperLeft"))
        }
        forbidden ++ missing
      case VulkanPredicate.ExecutionModeForbidden(values) =>
        Vec.from(facts.executionModes.values.flatten.collect {
          case mode if values.contains(mode.mode) =>
            Finding(mode.instruction, s"execution mode ${executionModeName(mode.mode)} is not allowed in Vulkan")
        })
      case VulkanPredicate.InitializerStorageClass(values) =>
        facts.variables.collect {
          case variable if variable.initializer.isDefined && !values.contains(variable.storageClass) =>
            Finding(
              variable.instruction,
              s"a variable with an initializer must not have storage class ${variable.storageClass}"
            )
        }
      case VulkanPredicate.WorkgroupInitializerNull =>
        facts.variables.collect {
          case variable
              if variable.storageClass == StorageClass.Workgroup.toLong && variable.initializer.exists(initializer =>
                !isConstantNull(facts, initializer)
              ) =>
            Finding(variable.instruction, "a Workgroup variable with an initializer must use OpConstantNull")
        }
      case VulkanPredicate.UniformConstantType =>
        facts.variables.collect {
          case variable
              if variable.storageClass == StorageClass.UniformConstant.toLong && !isOpaqueOrArray(
                facts,
                facts.dataType(variable)
              ) =>
            Finding(
              variable.instruction,
              "a UniformConstant variable must be an image, sampler, sampled image, acceleration structure or tensor, or an array of one"
            )
        }
      case VulkanPredicate.StructVariable(storageClasses, arrays) =>
        facts.variables.collect {
          case variable
              if storageClasses.contains(variable.storageClass) && !isStructOrArrayOfStruct(
                facts,
                facts.dataType(variable),
                arrays
              ) =>
            Finding(
              variable.instruction,
              s"a variable in storage class ${variable.storageClass} must be a structure${
                  if (arrays) " or an array of structures" else ""
                }"
            )
        }
      case VulkanPredicate.ImageSampled =>
        facts.facts.instructions.zipWithIndex.collect {
          case (Instruction.TypeImage(_, _, _, _, _, _, sampled, _, _), instruction)
              if Operand.unsigned(sampled) != 1L && Operand.unsigned(sampled) != 2L =>
            Finding(instruction, s"OpTypeImage must have a Sampled operand of 1 or 2, not ${Operand.unsigned(sampled)}")
        }
      case VulkanPredicate.ImageDimNot(values) =>
        facts.facts.instructions.zipWithIndex.collect {
          case (Instruction.TypeImage(_, _, dim, _, _, _, _, _, _), instruction)
              if values.contains(Operand.unsigned(dim)) =>
            Finding(instruction, s"OpTypeImage must not have a Dim operand of ${imageDimName(Operand.unsigned(dim))}")
        }
      case VulkanPredicate.DecorationForbidden(values) =>
        facts.decorationRows.collect {
          case (instruction, _, decoration, _) if values.contains(decoration) =>
            Finding(instruction, s"decoration ${decorationName(decoration)} is not allowed in Vulkan")
        }
      case VulkanPredicate.DecorationStorageClass(decorations, storageClasses) =>
        facts.decorationRows.collect {
          case (instruction, target, decoration, _)
              if decorations.contains(decoration) && !associatedVariables(facts, target).exists(variable =>
                storageClasses.contains(variable.storageClass)
              ) =>
            Finding(
              instruction,
              s"decoration ${decorationName(decoration)} is only allowed on variables in storage class ${storageClasses.mkString(", ")}"
            )
        }
      case VulkanPredicate.DecorationStageForbidden(decorations, model, storageClass) =>
        val ids = interfaceIds(facts, model)
        if (ids.isEmpty) Vec.empty[Finding]
        else
          facts.decorationRows.collect {
            case (instruction, target, decoration, _)
                if decorations.contains(decoration) && associatedVariables(facts, target).exists(variable =>
                  ids.contains(variable.id) && variable.storageClass == storageClass
                ) =>
              Finding(
                instruction,
                s"decoration ${decorationName(decoration)} is not allowed on ${storageClassName(storageClass)} variables in ${executionModelName(model)}"
              )
          }
      case VulkanPredicate.FragmentIntegerInputFlat =>
        val ids = interfaceIds(facts, ExecutionModel.Fragment.toLong)
        if (ids.isEmpty) Vec.empty[Finding]
        else
          facts.variables.collect {
            case variable
                if ids.contains(variable.id) && variable.storageClass == StorageClass.Input.toLong &&
                  !hasFlat(facts, variable) && isIntegerOrDouble(facts, facts.dataType(variable)) =>
              Finding(
                variable.instruction,
                "an integer or double Input variable in a fragment shader must be decorated Flat"
              )
          }
      case VulkanPredicate.LocationNotBuiltIn =>
        facts.variables.flatMap { variable =>
          val rows     = facts.decorationsInTypeGraph(variable)
          val location = rows.find(row =>
            row.decoration == Decoration.Location.toLong || row.decoration == Decoration.Component.toLong
          )
          val builtIn = rows.exists(_.decoration == Decoration.BuiltIn.toLong)
          (location, builtIn) match {
            case (Some(row), true) =>
              Vec(Finding(row.instruction, "Location and Component must not be used with BuiltIn"))
            case _ => Vec.empty[Finding]
          }
        }
      case VulkanPredicate.ComponentAtMost(limit) =>
        facts.decorationRows.collect {
          case (instruction, _, decoration, parameters)
              if decoration == Decoration.Component.toLong && parameters.headOption.exists(_ > limit) =>
            Finding(instruction, s"Component must not be greater than $limit")
        }
      case VulkanPredicate.PushConstantInterfaceUnique =>
        facts.entryPoints.flatMap { entry =>
          val count = entry.interface.count(id =>
            facts.variable(id).exists(_.storageClass == StorageClass.PushConstant.toLong)
          )
          if (count <= 1) Vec.empty[Finding]
          else Vec(Finding(entry.instruction, s"entry point ${entry.function} lists $count PushConstant variables"))
        }
      case VulkanPredicate.BuiltInInterfaceUnique(storageClass) =>
        facts.entryPoints.flatMap { entry =>
          val builtIns = entry.interface
            .flatMap(id => facts.variable(id))
            .filter(_.storageClass == storageClass)
            .flatMap(variable => facts.builtInsInTypeGraph(variable))
          val duplicates = builtIns.groupBy(identity).collect { case (builtIn, uses) if uses.length > 1 => builtIn }
          if (duplicates.isEmpty) Vec.empty[Finding]
          else
            Vec(
              Finding(
                entry.instruction,
                s"BuiltIn ${duplicates.mkString(", ")} is used more than once by the ${storageClassName(storageClass)} interface"
              )
            )
        }
      case VulkanPredicate.ComputeWorkGroupDimensionLimit(dimension, limit) =>
        (workGroupSizes(facts), deviceLimit(facts, limit)) match {
          case (sizes, Some(maximum)) =>
            sizes.collect {
              case size if Vector(size.x, size.y, size.z)(dimension) > maximum =>
                Finding(
                  size.instruction,
                  s"LocalSize dimension $dimension is ${Vector(size.x, size.y, size.z)(dimension)}, above $limit $maximum"
                )
            }
          case _ => Vec.empty[Finding]
        }
      case VulkanPredicate.ComputeWorkGroupInvocationsLimit =>
        deviceLimit(facts, "maxComputeWorkGroupInvocations") match {
          case Some(maximum) =>
            workGroupSizes(facts).collect {
              case size if size.x * size.y * size.z > maximum =>
                Finding(
                  size.instruction,
                  s"${size.x} x ${size.y} x ${size.z} invocations is above maxComputeWorkGroupInvocations $maximum"
                )
            }
          case None => Vec.empty[Finding]
        }
      case VulkanPredicate.ComputeSharedMemoryLimit =>
        deviceLimit(facts, "maxComputeSharedMemorySize") match {
          case Some(maximum) =>
            facts.entryPoints.collect {
              case entry
                  if entry.executionModel == ExecutionModel.GLCompute.toLong &&
                    sharedMemorySize(facts, entry) > maximum =>
                Finding(
                  entry.instruction,
                  s"Workgroup storage ${sharedMemorySize(facts, entry)} bytes is above maxComputeSharedMemorySize $maximum"
                )
            }
          case None => Vec.empty[Finding]
        }
      case VulkanPredicate.LocalSizeIdMaintenance4 =>
        if (deviceFeature(facts, "maintenance4")) Vec.empty[Finding]
        else
          facts.entryPoints.flatMap { entry =>
            facts.entryPointModes(entry.function).collect {
              case mode if mode.mode == ExecutionMode.LocalSizeId.toLong =>
                Finding(mode.instruction, "LocalSizeId needs the maintenance4 feature")
            }
          }
      case VulkanPredicate.StorageWidth(storageClasses, width, feature, exception, untypedEscape, block) =>
        val escaped = deviceFeature(facts, feature) || deviceFeature(facts, exception) ||
          (untypedEscape && deviceFeature(facts, "shaderUntypedPointers"))
        if (escaped) Vec.empty[Finding]
        else
          facts.variables.collect {
            case variable
                if storageClasses.contains(variable.storageClass) &&
                  (!block ||
                    facts.hasDecoration(facts.peelArrays(facts.dataType(variable)), Decoration.Block.toLong)) &&
                  containsElementWidth(facts, facts.dataType(variable), width) =>
              Finding(
                variable.instruction,
                s"a $width-bit element in ${storageClassName(variable.storageClass)} needs the $feature feature"
              )
          }
      case VulkanPredicate.GroupSubgroupExtendedTypes =>
        if (deviceFeature(facts, "shaderSubgroupExtendedTypes")) Vec.empty[Finding]
        else
          facts.facts.instructions.zipWithIndex.collect {
            case (instruction, index)
                if instruction.definition.opcode.raw.startsWith("OpGroupNonUniform") &&
                  instruction.operands.exists(operand =>
                    operand.kind.category == OperandKind.Category.Id && extendedShape(
                      facts,
                      operandType(facts, operand)
                    )
                  ) =>
              Finding(
                index,
                "a group operation on an 8, 16 or 64-bit type needs the shaderSubgroupExtendedTypes feature"
              )
          }
      case VulkanPredicate.AtomicWidth(storageClasses, feature) =>
        if (deviceFeature(facts, feature)) Vec.empty[Finding]
        else
          facts.facts.instructions.zipWithIndex.collect {
            case (instruction, index)
                if instruction.definition.opcode.raw.startsWith("OpAtomic") &&
                  atomicPointer(facts, instruction).exists(pointer =>
                    pointerStorageClass(facts, pointer).exists(storageClasses.contains) &&
                      atomicWidth(facts, instruction) == 64L
                  ) =>
              Finding(index, s"a 64-bit integer atomic needs the $feature feature")
          }
      case VulkanPredicate.MemoryScopeFeature(scope, enabled, disabled) =>
        val applies = (enabled.isEmpty || deviceFeature(facts, enabled)) &&
          (disabled.isEmpty || !deviceFeature(facts, disabled))
        if (!applies) Vec.empty[Finding]
        else
          facts.scopes.collect {
            case use if use.role == VulkanFacts.ScopeRole.Memory && use.value == scope =>
              Finding(use.instruction, s"${scopeName(scope)} memory scope is not allowed by the device")
          }
      case VulkanPredicate.ReadClockScopeFeature(scope, feature) =>
        if (deviceFeature(facts, feature)) Vec.empty[Finding]
        else
          facts.facts.instructions.zipWithIndex.collect {
            case (instruction, index)
                if instruction.definition.opcode.raw == "OpReadClockKHR" &&
                  instruction.operands.collectFirst {
                    case operand if operand.kind == OperandKind.IdScope => facts.constant(Operand.id(operand))
                    case operand if operand.kind == OperandKind.Scope   => Some(Operand.unsigned(operand))
                  }.flatten.contains(scope) =>
              Finding(index, s"${scopeName(scope)} clock scope needs the $feature feature")
          }
      case VulkanPredicate.StorageImageFormatDecorated(write) =>
        val feature = if (write) "shaderStorageImageWriteWithoutFormat" else "shaderStorageImageReadWithoutFormat"
        val applies = facts.device.exists(device =>
          device.apiVersion < VulkanCapabilityTable.versions("VK_VERSION_1_3") &&
            !device.extensionSet.contains("VK_KHR_format_feature_flags2") &&
            !device.featureSet.contains(feature)
        )
        if (!applies) Vec.empty[Finding]
        else {
          val decoration = if (write) Decoration.NonWritable.toLong else Decoration.NonReadable.toLong
          facts.variables.collect {
            case variable
                if imageType(facts, facts.dataType(variable)).exists(image =>
                  image.sampled == 2L && image.format == 0L
                ) &&
                  !facts.hasDecoration(variable.id, decoration) =>
              Finding(
                variable.instruction,
                s"a storage image of Unknown format needs the $feature feature or the ${decorationName(decoration)} decoration"
              )
          }
        }
      case VulkanPredicate.SubpassDataInputAttachmentIndex =>
        if (deviceFeature(facts, "dynamicRenderingLocalRead")) Vec.empty[Finding]
        else
          facts.variables.collect {
            case variable
                if imageType(facts, facts.dataType(variable)).exists(_.dim == Dim.SubpassData.toLong) &&
                  !facts.hasDecoration(variable.id, Decoration.InputAttachmentIndex.toLong) =>
              Finding(variable.instruction, "a SubpassData image variable needs the InputAttachmentIndex decoration")
          }
      case VulkanPredicate.SubgroupSupportedStage =>
        facts.device match {
          case None         => Vec.empty[Finding]
          case Some(device) =>
            facts.entryPoints.flatMap { entry =>
              val stage = shaderStage(entry.executionModel)
              if ((device.property("subgroupSupportedStages") & stage) != 0L) Vec.empty[Finding]
              else {
                val reached = facts.entryPointInstructions(entry)
                facts.scopes.collect {
                  case use
                      if use.role == VulkanFacts.ScopeRole.Group && use.value == Scope.Subgroup.toLong &&
                        reached.contains(use.instruction) =>
                    Finding(
                      use.instruction,
                      s"a Subgroup group operation is not supported in ${executionModelName(entry.executionModel)}"
                    )
                }
              }
            }
        }
      case VulkanPredicate.LocalSizeMultiple(mode, axes, divisor) =>
        facts.entryPoints
          .filter(_.executionModel == ExecutionModel.GLCompute.toLong)
          .flatMap { entry =>
            val declared = facts.entryPointModes(entry.function).filter(_.mode == mode)
            val sizes    = workGroupSize(facts, entry)
            if (declared.isEmpty || sizes.isEmpty) Vec.empty[Finding]
            else {
              val (x, y, z) = sizes.get
              val values    = Vector(x, y, z)
              val axisFails = axes.exists(axis =>
                axis >= 0 && axis < values.length && values(axis.toInt) % divisor != 0
              )
              val productFails =
                (x % divisor) * (y % divisor) * (z % divisor) % divisor != 0
              if (axisFails || productFails)
                declared.map(mode =>
                  Finding(
                    mode.instruction,
                    s"${executionModeName(mode.mode)} needs a local workgroup size divisible by $divisor"
                  )
                )
              else Vec.empty[Finding]
            }
          }
      case VulkanPredicate.InstructionScopeLimited(opcode, values) =>
        facts.facts.instructions.zipWithIndex.flatMap {
          case (instruction, index) if instruction.definition.opcode.raw == opcode =>
            instruction.operands.flatMap { operand =>
              if (operand.kind != OperandKind.IdScope) Vec.empty[Finding]
              else
                facts.constant(Operand.id(operand)) match {
                  case Some(scope) if !values.contains(scope) =>
                    Vec(Finding(index, s"scope ${scopeName(scope)} is not allowed for $opcode"))
                  case _ => Vec.empty[Finding]
                }
            }
          case _ => Vec.empty[Finding]
        }
      case VulkanPredicate.CooperativeMatrixPointerStorage(values) =>
        facts.facts.instructions.zipWithIndex.flatMap {
          case (Instruction.CooperativeMatrixLoadKHR(_, _, pointer, _, _, _), index) =>
            pointerStorageClass(facts, Operand.id(pointer)) match {
              case Some(storageClass) if !values.contains(storageClass) =>
                Vec(Finding(
                  index,
                  s"storage class $storageClass is not allowed for the Pointer of OpCooperativeMatrixLoadKHR"
                ))
              case _ => Vec.empty[Finding]
            }
          case (Instruction.CooperativeMatrixStoreKHR(pointer, _, _, _, _), index) =>
            pointerStorageClass(facts, Operand.id(pointer)) match {
              case Some(storageClass) if !values.contains(storageClass) =>
                Vec(Finding(
                  index,
                  s"storage class $storageClass is not allowed for the Pointer of OpCooperativeMatrixStoreKHR"
                ))
              case _ => Vec.empty[Finding]
            }
          case _ => Vec.empty[Finding]
        }
      case VulkanPredicate.ExecutionModeRequiresFeature(modes, feature) =>
        if (deviceFeature(facts, feature)) Vec.empty[Finding]
        else
          Vec.from(facts.executionModes.values.flatten.collect {
            case mode if modes.contains(mode.mode) =>
              Finding(mode.instruction, s"execution mode ${executionModeName(mode.mode)} needs the $feature feature")
          })
      case VulkanPredicate.RotateClusterSize(feature) =>
        if (deviceFeature(facts, feature)) Vec.empty[Finding]
        else
          facts.facts.instructions.zipWithIndex.collect {
            case (Instruction.GroupNonUniformRotateKHR(_, _, _, _, _, Some(_)), index) =>
              Finding(index, s"the ClusterSize operand needs the $feature feature")
          }
      case VulkanPredicate.InitializerRequiresFeature(storageClass, feature) =>
        if (deviceFeature(facts, feature)) Vec.empty[Finding]
        else
          facts.variables.collect {
            case variable if variable.storageClass == storageClass && variable.initializer.isDefined =>
              Finding(
                variable.instruction,
                s"an initializer in storage class ${storageClassName(storageClass)} needs the $feature feature"
              )
          }
      case VulkanPredicate.ImageOffsetOperand(feature) =>
        if (deviceFeature(facts, feature)) Vec.empty[Finding]
        else
          facts.facts.instructions.zipWithIndex.collect {
            case (instruction, index)
                if (imageOperandsMask(instruction).getOrElse(0L) & ImageOperands.Offset.toLong) != 0L &&
                  !instruction.definition.opcode.raw.contains("Gather") =>
              Finding(index, s"the Offset image operand is only allowed with OpImage*Gather unless $feature is enabled")
          }
      case VulkanPredicate.StorageWidthForbidden(storageClasses, widths) =>
        facts.variables.collect {
          case variable
              if storageClasses.contains(variable.storageClass) &&
                widths.exists(width => containsElementWidth(facts, facts.dataType(variable), width)) =>
            Finding(
              variable.instruction,
              s"an object containing a ${widths.mkString(" or ")}-bit element must not have storage class ${storageClassName(variable.storageClass)}"
            )
        }
      case VulkanPredicate.VectorComponentCount(feature, limit) =>
        if (deviceFeature(facts, feature)) Vec.empty[Finding]
        else
          facts.facts.instructions.zipWithIndex.collect {
            case (Instruction.TypeVector(_, _, count), index)
                if Operand.unsigned(count) > limit || Operand.unsigned(count) <= 1 =>
              Finding(index, s"a vector Component Count needs the $feature feature above $limit components")
          }
      case VulkanPredicate.UniformRuntimeArrayLastMember(feature) =>
        if (deviceFeature(facts, feature)) Vec.empty[Finding]
        else
          facts.variables.flatMap { variable =>
            if (variable.storageClass != StorageClass.Uniform.toLong) Vec.empty[Finding]
            else {
              val structure = facts.peelArrays(facts.dataType(variable))
              facts.typeOf(structure) match {
                case SPIRVType.Struct(members)
                    if members.nonEmpty && facts.hasDecoration(structure, Decoration.Block.toLong) &&
                      (facts.typeOf(members.last) match {
                        case SPIRVType.RuntimeArray(_) => true
                        case _                         => false
                      }) =>
                  Vec(Finding(
                    variable.instruction,
                    s"an unsized array as the last Block member needs the $feature feature"
                  ))
                case _ => Vec.empty[Finding]
              }
            }
          }
      case VulkanPredicate.BitOperationBaseWidth(feature) =>
        if (deviceFeature(facts, feature)) Vec.empty[Finding]
        else
          facts.facts.instructions.zipWithIndex.collect {
            case (instruction, index)
                if bitOperationBase(instruction).exists(base => !isInt32OrVector(facts, base)) =>
              Finding(
                index,
                s"the Base operand of ${instruction.definition.opcode.raw} needs the $feature feature for a non-32-bit integer type"
              )
          }
      case VulkanPredicate.CapabilityStageOnly(capability, models) =>
        if (!facts.facts.hasCapability(capability)) Vec.empty[Finding]
        else
          facts.entryPoints.collect {
            case entry if !models.contains(entry.executionModel) =>
              Finding(
                entry.instruction,
                s"capability ${capabilityName(capability)} is not allowed in ${executionModelName(entry.executionModel)}"
              )
          }
      case VulkanPredicate.ExecutionModeStageOnly(mode, models) =>
        Vec.from(facts.executionModes.values.flatten.flatMap { record =>
          if (record.mode != mode) Vec.empty[Finding]
          else {
            val entryModels = facts.entryPoints.filter(_.function == record.entryPoint).map(_.executionModel)
            if (entryModels.isEmpty || entryModels.forall(models.contains)) Vec.empty[Finding]
            else
              Vec(
                Finding(
                  record.instruction,
                  s"execution mode ${executionModeName(mode)} is only allowed in ${models.map(executionModelName).mkString(", ")}"
                )
              )
          }
        })
      case VulkanPredicate.ExecutionModeRequiresCapability(mode, capability) =>
        if (facts.facts.hasCapability(capability)) Vec.empty[Finding]
        else
          Vec.from(facts.executionModes.values.flatten.collect {
            case record if record.mode == mode =>
              Finding(
                record.instruction,
                s"execution mode ${executionModeName(mode)} needs capability ${capabilityName(capability)}"
              )
          })
      case VulkanPredicate.ExecutionModeExcludesModes(mode, excluded) =>
        Vec.from(facts.executionModes.values.flatten.flatMap { record =>
          if (record.mode != mode) Vec.empty[Finding]
          else {
            val conflicts = facts.entryPointModes(record.entryPoint).filter(other => excluded.contains(other.mode))
            if (conflicts.isEmpty) Vec.empty[Finding]
            else
              Vec(
                Finding(
                  record.instruction,
                  s"execution mode ${executionModeName(mode)} excludes ${conflicts.map(other =>
                      executionModeName(other.mode)
                    ).distinct.mkString(", ")}"
                )
              )
          }
        })
      case VulkanPredicate.StorageClassRequiresCapability(storageClass, capability) =>
        if (facts.facts.hasCapability(capability)) Vec.empty[Finding]
        else
          facts.storageClassOperands.collect {
            case (instruction, value) if value == storageClass =>
              Finding(
                instruction,
                s"storage class ${storageClassName(value)} needs capability ${capabilityName(capability)}"
              )
          }
      case VulkanPredicate.StorageClassImageDim(storageClass, dim) =>
        facts.variables.collect {
          case variable
              if variable.storageClass == storageClass &&
                imageType(facts, facts.dataType(variable)).exists(_.dim != dim) =>
            Finding(
              variable.instruction,
              s"an image in storage class ${storageClassName(storageClass)} must have Dim ${imageDimName(dim)}"
            )
        }
      case VulkanPredicate.StorageClassImageSampled(storageClass, sampled) =>
        facts.variables.collect {
          case variable
              if variable.storageClass == storageClass &&
                imageType(facts, facts.dataType(variable)).exists(image => !sampled.contains(image.sampled)) =>
            Finding(
              variable.instruction,
              s"an image in storage class ${storageClassName(storageClass)} must have Sampled ${sampled.mkString(" or ")}"
            )
        }
      case VulkanPredicate.StorageClassDecorations(storageClass, required, forbidden) =>
        facts.variables.collect {
          case variable
              if variable.storageClass == storageClass &&
                (required.exists(decoration => !facts.hasDecoration(variable.id, decoration)) ||
                  forbidden.exists(decoration => facts.hasDecoration(variable.id, decoration))) =>
            Finding(
              variable.instruction,
              s"a variable in storage class ${storageClassName(storageClass)} has a wrong decoration"
            )
        }
      case VulkanPredicate.ImageQueryNotConsumed(storageClass) =>
        facts.facts.instructions.zipWithIndex.flatMap {
          case (instruction, index) if instruction.definition.opcode.raw.startsWith("OpImageQuery") =>
            imageOperand(instruction) match {
              case Some(image) =>
                val origin = Option(facts.facts.definition(Operand.id(image))) match {
                  case Some(Instruction.Load(_, _, pointer, _)) => pointerStorageClass(facts, Operand.id(pointer))
                  case _                                        => None
                }
                if (origin.contains(storageClass))
                  Vec(
                    Finding(
                      index,
                      s"an image in storage class ${storageClassName(storageClass)} must not be queried"
                    )
                  )
                else Vec.empty[Finding]
              case None => Vec.empty[Finding]
            }
          case _ => Vec.empty[Finding]
        }
      case VulkanPredicate.ViewportRelativeDecoration(models) =>
        facts.decorationRows.flatMap { case (instruction, target, decoration, _) =>
          if (decoration != Decoration.ViewportRelativeNV.toLong) Vec.empty[Finding]
          else
            facts.variable(target) match {
              case None           => Vec.empty[Finding]
              case Some(variable) =>
                val layer = facts.builtInsInTypeGraph(variable).contains(BuiltIn.Layer.toLong)
                val users = facts.entryPoints.filter(entry => entryVariables(facts, entry).exists(_.id == variable.id))
                val bad   = users.filter(entry => !models.contains(entry.executionModel))
                if (layer && bad.isEmpty) Vec.empty[Finding]
                else
                  Vec(
                    Finding(
                      instruction,
                      if (!layer) "ViewportRelativeNV needs a variable decorated with Layer"
                      else s"ViewportRelativeNV is not allowed in ${bad.map(entry =>
                          executionModelName(entry.executionModel)
                        ).distinct.mkString(", ")}"
                    )
                  )
            }
        }
      case VulkanPredicate.ViewportRelativeCompanion(companions) =>
        val relative = facts.decorationRows.collect {
          case (instruction, target, decoration, _) if decoration == Decoration.ViewportRelativeNV.toLong =>
            (instruction, target)
        }
        if (relative.isEmpty) Vec.empty[Finding]
        else
          facts.entryPoints.flatMap { entry =>
            val used = entryVariables(facts, entry)
            val uses = relative.filter((_, target) => used.exists(_.id == target))
            if (uses.isEmpty) Vec.empty[Finding]
            else {
              val companion = used.exists(variable =>
                facts.builtInsInTypeGraph(variable).exists(builtIn => companions.contains(builtIn))
              )
              if (companion) Vec.empty[Finding]
              else
                uses.map((instruction, _) =>
                  Finding(
                    instruction,
                    "ViewportRelativeNV needs a companion variable decorated with one of the required BuiltIns in the same entry point"
                  )
                )
            }
          }
      case VulkanPredicate.InterfaceNoPointerStorage(storageClasses, pointerStorage) =>
        facts.entryPoints.flatMap { entry =>
          entry.interface.flatMap { id =>
            facts.variable(id) match {
              case Some(variable)
                  if storageClasses.contains(variable.storageClass) &&
                    facts.typeContains(
                      facts.dataType(variable),
                      candidate =>
                        facts.typeOf(candidate) match {
                          case SPIRVType.Pointer(storageClass, _) => pointerStorage.contains(storageClass)
                          case _                                  => false
                        }
                    ) =>
                Vec(
                  Finding(
                    variable.instruction,
                    s"an interface variable must not contain a ${pointerStorage.map(storageClassName).mkString(" or ")} pointer"
                  )
                )
              case _ => Vec.empty[Finding]
            }
          }
        }
      case VulkanPredicate.ForwardPointerStorage(values) =>
        facts.facts.instructions.zipWithIndex.collect {
          case (Instruction.TypeForwardPointer(_, storageClass), index)
              if !values.contains(Operand.unsigned(storageClass)) =>
            Finding(
              index,
              s"OpTypeForwardPointer must have a Storage Class of ${values.map(storageClassName).mkString(" or ")}"
            )
        }
      case VulkanPredicate.PointerConversionWidth(width) =>
        if (facts.facts.addressingModel != AddressingModel.PhysicalStorageBuffer64) Vec.empty[Finding]
        else
          facts.facts.instructions.zipWithIndex.flatMap {
            case (instruction, index)
                if instruction.definition.opcode.raw == "OpConvertUToPtr" ||
                  instruction.definition.opcode.raw == "OpConvertPtrToU" =>
              val widths = instruction.operands.flatMap { operand =>
                if (operand.kind.category != OperandKind.Category.Id) Vec.empty[Long]
                else
                  operandType(facts, operand) match {
                    case SPIRVType.Integer(value, _) => Vec(value)
                    case _                           => Vec.empty[Long]
                  }
              }
              if (widths.exists(_ != width))
                Vec(Finding(index, s"${instruction.definition.opcode.raw} must use a $width-bit integer type"))
              else Vec.empty[Finding]
            case _ => Vec.empty[Finding]
          }
      case VulkanPredicate.GroupBroadcastIndexConstant(opcode) =>
        val dynamicallyUniform = deviceFeature(facts, "subgroupBroadcastDynamicId") && facts.facts.version >= 261
        if (dynamicallyUniform) Vec.empty[Finding]
        else
          facts.facts.instructions.zipWithIndex.collect {
            case (Instruction.GroupNonUniformBroadcast(_, _, _, _, invocationId), index)
                if opcode == "OpGroupNonUniformBroadcast" && !isConstantIntegral(facts, Operand.id(invocationId)) =>
              Finding(index, "the Id of OpGroupNonUniformBroadcast must be a constant instruction")
            case (Instruction.GroupNonUniformQuadBroadcast(_, _, _, _, component), index)
                if opcode == "OpGroupNonUniformQuadBroadcast" && !isConstantIntegral(facts, Operand.id(component)) =>
              Finding(index, "the Index of OpGroupNonUniformQuadBroadcast must be a constant instruction")
          }
      case VulkanPredicate.CopyMemorySizeMultiple =>
        facts.facts.instructions.zipWithIndex.flatMap {
          case (Instruction.CopyMemorySized(target, source, size, _, _), index) =>
            facts.constant(Operand.id(size)) match {
              case Some(value) if value >= 0 =>
                val classes = Vector(
                  pointerStorageClass(facts, Operand.id(target)),
                  pointerStorageClass(facts, Operand.id(source))
                )
                val eight   = classes.forall(_.exists(storageClass => storageFeature(facts, storageClass, 8)))
                val sixteen = classes.forall(_.exists(storageClass => storageFeature(facts, storageClass, 16)))
                val divisor = if (eight) 1L else if (sixteen) 2L else 4L
                if (value % divisor != 0)
                  Vec(Finding(index, s"the Size operand of OpCopyMemorySized must be a multiple of $divisor"))
                else Vec.empty[Finding]
              case _ => Vec.empty[Finding]
            }
          case _ => Vec.empty[Finding]
        }
      case VulkanPredicate.ImageOffsetLimit(gather, minimum) =>
        val limitName =
          if (gather) { if (minimum) "minTexelGatherOffset" else "maxTexelGatherOffset" }
          else { if (minimum) "minTexelOffset" else "maxTexelOffset" }
        deviceLimitValue(facts, limitName) match {
          case None        => Vec.empty[Finding]
          case Some(limit) =>
            facts.facts.instructions.zipWithIndex.flatMap {
              case (instruction, index) =>
                val applies =
                  if (gather) instruction.definition.opcode.raw.contains("Gather")
                  else
                    instruction.definition.opcode.raw.startsWith("OpImageSample") ||
                    instruction.definition.opcode.raw.startsWith("OpImageFetch")
                if (!applies) Vec.empty[Finding]
                else
                  constOffset(instruction) match {
                    case Some(id) =>
                      constantComponents(facts, id) match {
                        case Some(values) if values.exists(value => if (minimum) value < limit else value > limit) =>
                          Vec(Finding(index, s"an image offset is outside the $limitName limit $limit"))
                        case _ => Vec.empty[Finding]
                      }
                    case None => Vec.empty[Finding]
                  }
            }
        }
      case VulkanPredicate.LocationLimit =>
        facts.entryPoints
          .flatMap { entry =>
            interfaceLimits(facts, entry.executionModel).flatMap { (storageClass, limit) =>
              entry.interface
                .flatMap(id => facts.variable(id))
                .filter(variable =>
                  variable.storageClass == storageClass &&
                    !facts.decorationsInTypeGraph(variable).exists(_.decoration == Decoration.BuiltIn.toLong)
                )
                .distinct
                .flatMap { variable =>
                  facts.locationSpans(variable).collect {
                    case (location, span) if span > 0 && location >= 0 && location + span > limit =>
                      Finding(
                        variable.instruction,
                        s"Location $location plus the $span locations it consumes exceeds the limit of $limit"
                      )
                  }
                }
            }
          }
          .distinct
      case VulkanPredicate.StorageNonWritable(feature, models) =>
        if (deviceFeature(facts, feature)) Vec.empty[Finding]
        else
          facts.entryPoints
            .filter(entry => models.contains(entry.executionModel))
            .flatMap { entry =>
              entryVariables(facts, entry).collect {
                case variable if !nonWritable(facts, variable) && storageResource(facts, variable) =>
                  Finding(
                    variable.instruction,
                    s"a storage resource variable must be decorated NonWritable when $feature is not enabled"
                  )
              }
            }
            .distinct
    }

    /** The id of the ConstOffset image operand, when every parameter before it has a known shape. */
    private def constOffset(instruction: Instruction): Option[Int] =
      instruction.operands.find(_.kind == OperandKind.ImageOperands).flatMap { operand =>
        val words  = operand.words
        val target = ImageOperands.ConstOffset.toLong
        val mask   = if (words.isEmpty) 0L else words.head.toUnsigned.toLong
        if ((mask & target) == 0L) None
        else {
          val position = Iterator
            .iterate(1L)(_ << 1)
            .takeWhile(_ <= target)
            .filter(bit => (mask & bit) != 0L)
            .takeWhile(_ != target)
            .foldLeft(Option(1))((position, bit) =>
              position.flatMap(value => imageOperandParameterCount(bit).map(value + _))
            )
          position.flatMap(value => words.lift(value).map(_.raw))
        }
      }

    private def imageOperandParameterCount(bit: Long): Option[Int] =
      if (
        bit == ImageOperands.Bias.toLong || bit == ImageOperands.Lod.toLong ||
        bit == ImageOperands.ConstOffset.toLong || bit == ImageOperands.ConstOffsets.toLong ||
        bit == ImageOperands.Sample.toLong || bit == ImageOperands.MinLod.toLong ||
        bit == ImageOperands.MakeTexelAvailable.toLong || bit == ImageOperands.MakeTexelVisible.toLong
      ) Some(1)
      else if (bit == ImageOperands.Grad.toLong) Some(2)
      else if (
        bit == ImageOperands.NonPrivateTexel.toLong || bit == ImageOperands.VolatileTexel.toLong ||
        bit == ImageOperands.SignExtend.toLong || bit == ImageOperands.ZeroExtend.toLong ||
        bit == ImageOperands.Nontemporal.toLong
      ) Some(0)
      else None

    private def constantComponents(facts: VulkanFacts, id: Int): Option[Vector[Long]] =
      facts.facts.definition(id) match {
        case Instruction.ConstantComposite(_, _, constituents) =>
          constituents.foldLeft(Option(Vector.empty[Long])) { (values, constituent) =>
            values.flatMap(accumulated => signedConstant(facts, constituent).map(accumulated :+ _))
          }
        case _ =>
          facts.constant(id).map { value =>
            val signed = facts.typeOf(resultTypeOf(facts, id)) match {
              case SPIRVType.Integer(width, signedness) if signedness != 0 && width > 0 && width < 64 =>
                val shift = 64 - width
                (value << shift) >> shift
              case _ => value
            }
            Vector(signed)
          }
      }

    /** A constant's value as its declared type reads it: the words of a signed integer are sign-extended. */
    private def signedConstant(facts: VulkanFacts, operand: Operand): Option[Long] =
      facts.constantValue(operand).map { value =>
        operandType(facts, operand) match {
          case SPIRVType.Integer(width, signedness) if signedness != 0 && width > 0 && width < 64 =>
            val shift = 64 - width
            (value << shift) >> shift
          case _ => value
        }
      }

    private def storageFeature(facts: VulkanFacts, storageClass: Long, width: Int): Boolean = {
      val feature = storageClass.toInt match {
        case StorageClass.StorageBuffer =>
          if (width == 16) "storageBuffer16BitAccess" else "storageBuffer8BitAccess"
        case StorageClass.Uniform =>
          if (width == 16) "uniformAndStorageBuffer16BitAccess" else "uniformAndStorageBuffer8BitAccess"
        case StorageClass.PushConstant => if (width == 16) "storagePushConstant16" else "storagePushConstant8"
        case StorageClass.Input | StorageClass.Output => if (width == 16) "storageInputOutput16" else ""
        case _                                        => ""
      }
      deviceFeature(facts, feature)
    }

    private def imageOperand(instruction: Instruction): Option[Operand] = instruction match {
      case Instruction.ImageQueryFormat(_, _, image)     => Some(image)
      case Instruction.ImageQueryOrder(_, _, image)      => Some(image)
      case Instruction.ImageQuerySizeLod(_, _, image, _) => Some(image)
      case Instruction.ImageQuerySize(_, _, image)       => Some(image)
      case Instruction.ImageQueryLod(_, _, image, _)     => Some(image)
      case Instruction.ImageQueryLevels(_, _, image)     => Some(image)
      case Instruction.ImageQuerySamples(_, _, image)    => Some(image)
      case _                                             => None
    }

    private def bitOperationBase(instruction: Instruction): Option[Int] = instruction match {
      case Instruction.BitCount(_, _, base)                => Some(Operand.id(base))
      case Instruction.BitReverse(_, _, base)              => Some(Operand.id(base))
      case Instruction.BitFieldInsert(_, _, base, _, _, _) => Some(Operand.id(base))
      case Instruction.BitFieldSExtract(_, _, base, _, _)  => Some(Operand.id(base))
      case Instruction.BitFieldUExtract(_, _, base, _, _)  => Some(Operand.id(base))
      case _                                               => None
    }

    private def isInt32OrVector(facts: VulkanFacts, id: Int): Boolean = facts.typeOf(resultTypeOf(facts, id)) match {
      case SPIRVType.Integer(32, _)       => true
      case SPIRVType.Vector(component, _) => facts.typeOf(component) match {
          case SPIRVType.Integer(32, _) => true
          case _                        => false
        }
      case _ => false
    }

    private def sizeOfMode(facts: VulkanFacts, mode: VulkanFacts.ExecutionMode): Option[(Long, Long, Long)] =
      if (mode.mode == ExecutionMode.LocalSize.toLong && mode.parameters.length >= 3)
        Some((mode.parameters(0), mode.parameters(1), mode.parameters(2)))
      else if (mode.mode == ExecutionMode.LocalSizeId.toLong) {
        val values = facts.facts.instructions(mode.instruction).operands
          .filter(_.kind.category == OperandKind.Category.Id)
          .drop(2)
          .flatMap(operand => facts.constant(Operand.id(operand)))
        if (values.length >= 3) Some((values(0), values(1), values(2))) else None
      } else None

    private def workGroupSize(facts: VulkanFacts, entry: VulkanFacts.EntryPoint): Option[(Long, Long, Long)] =
      facts.entryPointModes(entry.function).flatMap(mode => sizeOfMode(facts, mode)).headOption

    private def associatedVariables(facts: VulkanFacts, id: Int): Vec[VulkanFacts.Variable] =
      facts.variables.filter(variable =>
        variable.id == id || containsType(facts, facts.dataType(variable), id, facts.facts.idBound)
      )

    private def containsType(facts: VulkanFacts, typeId: Int, id: Int, budget: Int): Boolean = {
      val visited                                        = mutable.HashSet.empty[Int]
      def visit(candidate: Int, remaining: Int): Boolean =
        if (candidate < 0 || remaining <= 0 || !visited.add(candidate)) false
        else if (candidate == id) true
        else
          facts.typeOf(candidate) match {
            case SPIRVType.Struct(members)   => members.indices.exists(member => visit(members(member), remaining - 1))
            case SPIRVType.Array(element, _) => visit(element, remaining - 1)
            case SPIRVType.RuntimeArray(element) => visit(element, remaining - 1)
            case _                               => false
          }
      visit(typeId, budget)
    }

    private def hasFlat(facts: VulkanFacts, variable: VulkanFacts.Variable): Boolean =
      facts.hasDecoration(variable.id, Decoration.Flat) ||
        facts.decorationsInTypeGraph(variable).exists(_.decoration == Decoration.Flat.toLong)

    private def interfaceIds(facts: VulkanFacts, model: Long): Set[Int] =
      facts.entryPoints.filter(_.executionModel == model).flatMap(_.interface).toSet

    private def isConstantNull(facts: VulkanFacts, id: Int): Boolean = facts.facts.definition(id) match {
      case Instruction.ConstantNull(_, _) => true
      case _                              => false
    }

    private def isOpaqueOrArray(facts: VulkanFacts, typeId: Int): Boolean =
      isOpaqueType(facts, facts.peelArrays(typeId))

    private val Acquire                = MemorySemantics.Acquire.toLong
    private val Release                = MemorySemantics.Release.toLong
    private val AcquireRelease         = MemorySemantics.AcquireRelease.toLong
    private val SequentiallyConsistent = MemorySemantics.SequentiallyConsistent.toLong
    private val MemoryOrderAllBits     = Acquire | Release | AcquireRelease | SequentiallyConsistent
    private val VulkanStorageBits      =
      MemorySemantics.UniformMemory.toLong | MemorySemantics.WorkgroupMemory.toLong |
        MemorySemantics.ImageMemory.toLong | MemorySemantics.OutputMemory.toLong
    private val MakeAvailable = MemorySemantics.MakeAvailable.toLong
    private val MakeVisible   = MemorySemantics.MakeVisible.toLong
    private val Volatile      = MemorySemantics.Volatile.toLong

    private def isAtomicStore(facts: VulkanFacts, instruction: Int): Boolean =
      instruction >= 0 && instruction < facts.facts.instructions.length &&
        (facts.facts.instructions(instruction).definition.opcode.raw == "OpAtomicStore" ||
          facts.facts.instructions(instruction).definition.opcode.raw == "OpAtomicFlagClear")

    private def isAtomicLoad(facts: VulkanFacts, instruction: Int): Boolean =
      instruction >= 0 && instruction < facts.facts.instructions.length &&
        facts.facts.instructions(instruction).definition.opcode.raw == "OpAtomicLoad"

    private def isMemoryBarrier(facts: VulkanFacts, instruction: Int): Boolean =
      instruction >= 0 && instruction < facts.facts.instructions.length &&
        (facts.facts.instructions(instruction).definition.opcode.raw == "OpMemoryBarrier" ||
          facts.facts.instructions(instruction).definition.opcode.raw == "OpMemoryNamedBarrier")

    private def compareExchanges(facts: VulkanFacts): Vec[(Int, Long, Long)] =
      facts.facts.instructions.zipWithIndex.collect {
        case (Instruction.AtomicCompareExchange(_, _, _, _, equal, unequal, _, _), index) =>
          (index, facts.constantValue(equal).getOrElse(-1L), facts.constantValue(unequal).getOrElse(-1L))
        case (Instruction.AtomicCompareExchangeWeak(_, _, _, _, equal, unequal, _, _), index) =>
          (index, facts.constantValue(equal).getOrElse(-1L), facts.constantValue(unequal).getOrElse(-1L))
      }

    private val descriptorStorageClasses: Set[Long] = Set(
      StorageClass.UniformConstant.toLong,
      StorageClass.Uniform.toLong,
      StorageClass.StorageBuffer.toLong
    )

    private def resultTypeOf(facts: VulkanFacts, id: Int): Int =
      Option(facts.facts.definition(id))
        .flatMap(_.operands.collectFirst {
          case operand if operand.kind == OperandKind.IdResultType => Operand.id(operand)
        })
        .getOrElse(-1)

    private def isOpaqueType(facts: VulkanFacts, id: Int): Boolean = facts.typeOf(id) match {
      case SPIRVType.Image(_, _, _, _, _, _, _) => true
      case SPIRVType.Sampler                    => true
      case SPIRVType.SampledImage(_)            => true
      case SPIRVType.Opaque(opcode) => opcode == "OpTypeAccelerationStructureKHR" || opcode == "OpTypeTensorARM"
      case _                        => false
    }

    private def isUntyped(facts: VulkanFacts, variable: VulkanFacts.Variable): Boolean =
      variable.instruction >= 0 && variable.instruction < facts.facts.instructions.length &&
        (facts.facts.instructions(variable.instruction) match {
          case Instruction.UntypedVariableKHR(_, _, _, _, _) => true
          case _                                             => false
        })

    private def matchesClass(facts: VulkanFacts, resultClass: String, typeId: Int): Boolean =
      (resultClass, facts.typeOf(typeId)) match {
        case ("Sampler", SPIRVType.Sampler)                                                => true
        case ("Image", SPIRVType.Image(_, _, _, _, _, _, _))                               => true
        case ("AccelerationStructure", SPIRVType.Opaque("OpTypeAccelerationStructureKHR")) => true
        case _                                                                             => false
      }

    private def pointerFromDescriptor(facts: VulkanFacts, pointer: Int): Boolean =
      facts.variable(facts.pointerBase(pointer)).exists(variable =>
        (facts.hasDecoration(variable.id, Decoration.Binding) &&
          facts.hasDecoration(variable.id, Decoration.DescriptorSet)) ||
          facts.hasDecoration(variable.id, Decoration.BuiltIn)
      )

    private def pointerStorageClass(facts: VulkanFacts, pointer: Int): Option[Long] =
      facts.typeOf(resultTypeOf(facts, pointer)) match {
        case SPIRVType.Pointer(storageClass, _)     => Some(storageClass)
        case SPIRVType.UntypedPointer(storageClass) => Some(storageClass)
        case _                                      => None
      }

    private def atomicPointer(facts: VulkanFacts, instruction: Instruction): Option[Int] =
      firstIdOfType(facts, instruction, (facts, id) => pointerStorageClass(facts, id).isDefined)

    private def atomicPointers(facts: VulkanFacts): Vec[(Int, Int)] =
      facts.facts.instructions.zipWithIndex.flatMap {
        case (instruction, index) if instruction.definition.opcode.raw.startsWith("OpAtomic") =>
          atomicPointer(facts, instruction).fold(Vec.empty[(Int, Int)])(pointer => Vec((index, pointer)))
        case _ => Vec.empty[(Int, Int)]
      }

    private def ptrAccessChainBases(facts: VulkanFacts): Vec[(Int, Int)] =
      facts.facts.instructions.zipWithIndex.collect {
        case (Instruction.PtrAccessChain(_, _, base, _, _), index)              => (index, Operand.id(base))
        case (Instruction.UntypedPtrAccessChainKHR(_, _, _, base, _, _), index) => (index, Operand.id(base))
      }

    private def runtimeArrayAllowed(facts: VulkanFacts, variable: VulkanFacts.Variable): Boolean = {
      val dataType  = facts.dataType(variable)
      val structure = facts.peelArrays(dataType)
      if (
        variable.storageClass == StorageClass.StorageBuffer.toLong ||
        variable.storageClass == StorageClass.PhysicalStorageBuffer.toLong
      ) facts.hasDecoration(structure, Decoration.Block)
      else if (variable.storageClass == StorageClass.Uniform.toLong)
        facts.hasDecoration(structure, Decoration.Block) ||
        facts.hasDecoration(structure, Decoration.BufferBlock)
      else if (variable.storageClass == StorageClass.UniformConstant.toLong)
        facts.typeOf(dataType) match {
          case SPIRVType.RuntimeArray(_) => true
          case _                         => false
        }
      else false
    }

    private def capabilityName(capability: Long): String = capability.toInt match {
      case Capability.VariablePointers              => "VariablePointers"
      case Capability.VariablePointersStorageBuffer => "VariablePointersStorageBuffer"
      case other                                    => s"capability $other"
    }

    private val texelFormats: Set[Long] = Set(
      ImageFormat.R64i.toLong,
      ImageFormat.R64ui.toLong,
      ImageFormat.R32f.toLong,
      ImageFormat.R32i.toLong,
      ImageFormat.R32ui.toLong
    )

    private def scalarAllowedSampledType(facts: VulkanFacts, id: Int): Boolean = facts.typeOf(id) match {
      case SPIRVType.Floating(32, _) => true
      case SPIRVType.Integer(32, _)  => true
      case SPIRVType.Integer(64, _)  => true
      case _                         => false
    }

    private def imageTypeOf(facts: VulkanFacts, id: Int): Option[SPIRVType.Image] =
      facts.typeOf(resultTypeOf(facts, id)) match {
        case image: SPIRVType.Image            => Some(image)
        case SPIRVType.SampledImage(imageType) =>
          facts.typeOf(imageType) match {
            case image: SPIRVType.Image => Some(image)
            case _                      => None
          }
        case _ => None
      }

    private def imageSampled(facts: VulkanFacts, id: Int): Option[Long] = imageTypeOf(facts, id).map(_.sampled)

    private def imageDim(facts: VulkanFacts, id: Int): Option[Long] = imageTypeOf(facts, id).map(_.dim)

    private def formatTypeMatches(facts: VulkanFacts, format: Long, sampledType: Int): Boolean = {
      val sampled = facts.typeOf(sampledType)
      format.toInt match {
        case ImageFormat.Unknown                                                   => true
        case value if value >= ImageFormat.Rgba32f && value <= ImageFormat.R8Snorm =>
          sampled match { case SPIRVType.Floating(32, _) => true; case _ => false }
        case value if value >= ImageFormat.Rgba32i && value <= ImageFormat.R8i =>
          sampled match { case SPIRVType.Integer(32, _) => true; case _ => false }
        case value if value >= ImageFormat.Rgba32ui && value <= ImageFormat.R8ui =>
          sampled match { case SPIRVType.Integer(32, _) => true; case _ => false }
        case ImageFormat.R64ui | ImageFormat.R64i =>
          sampled match { case SPIRVType.Integer(64, _) => true; case _ => false }
        case _ => true
      }
    }

    private def formatSignedness(format: Long): Option[Long] = format.toInt match {
      case value if value >= ImageFormat.Rgba32i && value <= ImageFormat.R8i   => Some(1L)
      case value if value >= ImageFormat.Rgba32ui && value <= ImageFormat.R8ui => Some(0L)
      case ImageFormat.R64i                                                    => Some(1L)
      case ImageFormat.R64ui                                                   => Some(0L)
      case _                                                                   => None
    }

    private def imageOperandsMask(instruction: Instruction): Option[Long] =
      instruction.operands.collectFirst {
        case operand if operand.kind == OperandKind.ImageOperands => operand.words.head.toUnsigned.toLong
      }

    private def isZeroVectorConstant(facts: VulkanFacts, id: Int): Boolean = facts.facts.definition(id) match {
      case Instruction.ConstantComposite(_, _, constituents) =>
        constituents.forall(constituent => facts.constantValue(constituent).contains(0L))
      case Instruction.ConstantNull(_, _) => true
      case _                              => false
    }

    private def usesOffsetOperand(instruction: Instruction): Boolean =
      instruction.operands.exists { operand =>
        operand.kind == OperandKind.ImageOperands && operand.words.nonEmpty && {
          val mask    = operand.words.head.toUnsigned.toLong
          val offsets =
            ImageOperands.ConstOffset.toLong | ImageOperands.Offset.toLong | ImageOperands.ConstOffsets.toLong
          (mask & offsets) != 0
        }
      }

    private def firstIdOfType(
        facts: VulkanFacts,
        instruction: Instruction,
        matches: (VulkanFacts, Int) => Boolean
    ): Option[Int] =
      instruction.operands.collectFirst {
        case operand
            if operand.kind.category == OperandKind.Category.Id && operand.kind != OperandKind.IdResultType &&
              operand.kind != OperandKind.IdResult && matches(facts, Operand.id(operand)) =>
          Operand.id(operand)
      }

    private def imageLike(facts: VulkanFacts, id: Int): Boolean =
      facts.typeOf(resultTypeOf(facts, id)) match {
        case SPIRVType.Image(_, _, _, _, _, _, _) => true
        case SPIRVType.SampledImage(_)            => true
        case _                                    => false
      }

    private def sampledImageLike(facts: VulkanFacts, id: Int): Boolean =
      facts.typeOf(resultTypeOf(facts, id)) match {
        case SPIRVType.SampledImage(_) => true
        case _                         => false
      }

    private def isConstantInstruction(facts: VulkanFacts, id: Int): Boolean =
      facts.facts.definition(id) match {
        case Instruction.Constant(_, _, _) | Instruction.SpecConstant(_, _, _) | Instruction.ConstantNull(_, _) =>
          true
        case _ => false
      }

    private def isVectorOfFour(facts: VulkanFacts, id: Int): Boolean = facts.typeOf(id) match {
      case SPIRVType.Vector(_, 4) => true
      case _                      => false
    }

    private def isSparseResultOfFour(facts: VulkanFacts, id: Int): Boolean = facts.typeOf(id) match {
      case SPIRVType.Vector(_, 4)                        => true
      case SPIRVType.Struct(members) if members.nonEmpty => isVectorOfFour(facts, members.head)
      case _                                             => false
    }

    private def interfaceVariable(facts: VulkanFacts, variable: VulkanFacts.Variable): Boolean = {
      val graphics = facts.entryPoints.exists(entry =>
        (entry.executionModel == ExecutionModel.Vertex.toLong ||
          entry.executionModel == ExecutionModel.Fragment.toLong) && entry.interface.contains(variable.id)
      )
      graphics &&
      (variable.storageClass == StorageClass.Input.toLong || variable.storageClass == StorageClass.Output.toLong) &&
      !facts.decorationsInTypeGraph(variable).exists(_.decoration == Decoration.BuiltIn.toLong)
    }

    private def interfaceDataType(facts: VulkanFacts, variable: VulkanFacts.Variable): Int = facts.dataType(variable)

    /** The interface variables with no Location decoration, and their data type. */
    private def unlocatedInterface(facts: VulkanFacts): Vec[(VulkanFacts.Variable, Int)] =
      facts.variables.collect {
        case variable
            if interfaceVariable(facts, variable) &&
              facts.decorationParameters(variable.id, Decoration.Location).isEmpty =>
          (variable, interfaceDataType(facts, variable))
      }

    private def memberDecorated(facts: VulkanFacts, structure: Int, decoration: Long): Boolean =
      facts.facts.decorations.of(structure).exists(application =>
        application.member >= 0 && application.decoration == decoration
      )

    private def missingMemberLocation(facts: VulkanFacts, structure: Int): Boolean =
      facts.typeOf(structure) match {
        case SPIRVType.Struct(members) =>
          members.indices.exists(index => facts.memberDecorationValue(structure, index, Decoration.Location).isEmpty)
        case _ => false
      }

    private def componentTargets(facts: VulkanFacts): Vec[(Int, Int, Option[Int], Long)] =
      facts.decorationApplications.flatMap { application =>
        if (application.decoration != Decoration.Component.toLong || application.parameters.isEmpty)
          Vec.empty[(Int, Int, Option[Int], Long)]
        else
          Vec((
            facts.facts.definitions(application.target),
            application.target,
            if (application.member >= 0) Some(application.member) else None,
            application.parameters.head
          ))
      }

    private def componentShapes(facts: VulkanFacts): Vec[(Int, Long, Long, Long)] =
      componentTargets(facts).flatMap { (instruction, target, member, component) =>
        val typeId = componentType(facts, target, member)
        if (typeId < 0) Vec.empty[(Int, Long, Long, Long)]
        else {
          val (width, count) = componentWidthCount(facts, typeId)
          Vec((instruction, component, width, count))
        }
      }

    private def componentType(facts: VulkanFacts, target: Int, member: Option[Int]): Int =
      member match {
        case Some(index) => structMemberType(facts, target, index)
        case None        =>
          facts.facts.definition(target) match {
            case Instruction.Variable(resultType, _, _, _) =>
              facts.typeOf(Operand.id(resultType)) match {
                case SPIRVType.Pointer(_, pointee) => pointee
                case _                             => -1
              }
            case Instruction.UntypedVariableKHR(_, _, _, dataType, _) =>
              dataType.map(Operand.id).getOrElse(-1)
            case _ => if (facts.facts.isType(target)) target else -1
          }
      }

    private def componentWidthCount(facts: VulkanFacts, typeId: Int): (Long, Long) = facts.typeOf(typeId) match {
      case SPIRVType.Integer(width, _)      => (width, 1L)
      case SPIRVType.Floating(width, _)     => (width, 1L)
      case SPIRVType.Vector(element, count) =>
        facts.typeOf(element) match {
          case SPIRVType.Integer(width, _)  => (width, count)
          case SPIRVType.Floating(width, _) => (width, count)
          case _                            => (-1L, 0L)
        }
      case _ => (-1L, 0L)
    }

    private def scalarOrVector(facts: VulkanFacts, typeId: Int): Boolean = facts.typeOf(typeId) match {
      case SPIRVType.Bool | SPIRVType.Integer(_, _) | SPIRVType.Floating(_, _) | SPIRVType.Vector(_, _) => true
      case _                                                                                            => false
    }

    private def componentShapeAllowed(facts: VulkanFacts, typeId: Int): Boolean = facts.typeOf(typeId) match {
      case SPIRVType.Bool | SPIRVType.Integer(_, _) | SPIRVType.Floating(_, _) => true
      case SPIRVType.Vector(_, _)                                              => true
      case SPIRVType.Array(element, _)                                         =>
        scalarOrVector(facts, element) ||
        (facts.typeOf(element) match {
          case SPIRVType.Array(inner, _) => scalarOrVector(facts, inner)
          case _                         => false
        })
      case _ => false
    }

    private def isArrayOfArraysOfScalarOrVector(facts: VulkanFacts, typeId: Int): Boolean =
      facts.typeOf(typeId) match {
        case SPIRVType.Array(first, _) =>
          facts.typeOf(first) match {
            case SPIRVType.Array(second, _) => scalarOrVector(facts, second)
            case _                          => false
          }
        case _ => false
      }

    private def interpolationDecorations(facts: VulkanFacts, variable: VulkanFacts.Variable): Vec[Long] = {
      val decorations =
        Vector(
          Decoration.PerVertexKHR,
          Decoration.Flat,
          Decoration.NoPerspective,
          Decoration.Sample,
          Decoration.Centroid
        )
      Vec.from(
        decorations
          .filter(decoration =>
            facts.hasDecoration(variable.id, decoration.toLong) ||
              facts.decorationsInTypeGraph(variable).exists(_.decoration == decoration.toLong)
          )
          .map(_.toLong)
      )
    }

    private def accessChain(instruction: Instruction): Option[(Operand, Vec[Operand])] = instruction match {
      case Instruction.AccessChain(_, _, base, indexes)         => Some((base, indexes))
      case Instruction.InBoundsAccessChain(_, _, base, indexes) => Some((base, indexes))
      case _                                                    => None
    }

    private def resourceKind(facts: VulkanFacts, variable: VulkanFacts.Variable): String = {
      val data = facts.peelArrays(facts.dataType(variable))
      variable.storageClass.toInt match {
        case StorageClass.Uniform =>
          facts.typeOf(data) match {
            case SPIRVType.Struct(_) if facts.hasDecoration(data, Decoration.BufferBlock) => "StorageBuffer"
            case SPIRVType.Struct(_) if facts.hasDecoration(data, Decoration.Block)       => "UniformBuffer"
            case _                                                                        => ""
          }
        case StorageClass.StorageBuffer   => "StorageBuffer"
        case StorageClass.UniformConstant =>
          facts.typeOf(data) match {
            case SPIRVType.Image(_, dim, _, _, _, sampled, _) =>
              if (dim == Dim.SubpassData.toLong) "InputAttachment"
              else if (dim == Dim.Buffer.toLong && sampled == 1) "UniformTexelBuffer"
              else if (dim == Dim.Buffer.toLong && sampled == 2) "StorageTexelBuffer"
              else if (sampled == 2) "StorageImage"
              else "SampledImage"
            case SPIRVType.Sampler         => "SampledImage"
            case SPIRVType.SampledImage(_) => "SampledImage"
            case _                         => ""
          }
        case _ => ""
      }
    }

    private def interfaceLimits(facts: VulkanFacts, executionModel: Long): Vec[(Long, Long)] = {
      def limit(name: String): Option[Long] = deviceLimit(facts, name)
      executionModel.toInt match {
        case ExecutionModel.Vertex =>
          Vec(
            limit("maxVertexInputAttributes").map(value => (StorageClass.Input.toLong, value)),
            limit("maxVertexOutputComponents").map(value => (StorageClass.Output.toLong, value / 4))
          ).flatten
        case ExecutionModel.Fragment =>
          Vec(
            limit("maxFragmentInputComponents").map(value => (StorageClass.Input.toLong, value / 4)),
            limit("maxFragmentOutputAttachments").map(value => (StorageClass.Output.toLong, value))
          ).flatten
        case _ => Vec.empty[(Long, Long)]
      }
    }

    private def storageResource(facts: VulkanFacts, variable: VulkanFacts.Variable): Boolean = {
      val kind = resourceKind(facts, variable)
      kind == "StorageImage" || kind == "StorageTexelBuffer" || kind == "StorageBuffer"
    }

    private def nonWritable(facts: VulkanFacts, variable: VulkanFacts.Variable): Boolean =
      facts.hasDecoration(variable.id, Decoration.NonWritable.toLong) || {
        val structure = facts.peelArrays(facts.dataType(variable))
        facts.typeOf(structure) match {
          case SPIRVType.Struct(members) =>
            members.indices.forall(index =>
              facts.hasMemberDecoration(structure, index, Decoration.NonWritable.toLong)
            )
          case _ => false
        }
      }

    private def containsLongVector(facts: VulkanFacts, typeId: Int): Boolean = {
      val visited                             = mutable.HashSet.empty[Int]
      def visit(id: Int, depth: Int): Boolean =
        depth <= 64 && visited.add(id) && (facts.typeOf(id) match {
          case SPIRVType.Vector(_, count)      => count > 4
          case SPIRVType.Matrix(column, _)     => visit(column, depth + 1)
          case SPIRVType.Array(element, _)     => visit(element, depth + 1)
          case SPIRVType.RuntimeArray(element) => visit(element, depth + 1)
          case SPIRVType.Struct(members)       => members.exists(member => visit(member, depth + 1))
          case _                               => false
        })
      visit(typeId, 0)
    }

    private val longVectorPointerStorageClasses: Set[Long] = Set(
      StorageClass.Function,
      StorageClass.Private,
      StorageClass.Uniform,
      StorageClass.Workgroup,
      StorageClass.StorageBuffer,
      StorageClass.PhysicalStorageBuffer,
      StorageClass.PushConstant,
      StorageClass.ShaderRecordBufferKHR
    ).map(_.toLong)

    private def texelComponents(facts: VulkanFacts, id: Int): Option[Long] =
      facts.typeOf(resultTypeOf(facts, id)) match {
        case SPIRVType.Vector(_, count)                         => Some(count)
        case SPIRVType.Integer(_, _) | SPIRVType.Floating(_, _) => Some(1L)
        case _                                                  => None
      }

    private def imageFormatComponents(format: Long): Option[Long] = format.toInt match {
      case ImageFormat.Unknown => None
      case ImageFormat.Rgba32f | ImageFormat.Rgba16f | ImageFormat.Rgba8 | ImageFormat.Rgba8Snorm |
          ImageFormat.Rgba16 | ImageFormat.Rgba16Snorm | ImageFormat.Rgba32i | ImageFormat.Rgba16i |
          ImageFormat.Rgba8i | ImageFormat.Rgba32ui | ImageFormat.Rgba16ui | ImageFormat.Rgba8ui |
          ImageFormat.Rgb10A2 | ImageFormat.Rgb10a2ui =>
        Some(4L)
      case ImageFormat.Rg32f | ImageFormat.Rg16f | ImageFormat.Rg16 | ImageFormat.Rg16Snorm |
          ImageFormat.Rg32i | ImageFormat.Rg16i | ImageFormat.Rg8i | ImageFormat.Rg32ui |
          ImageFormat.Rg16ui | ImageFormat.Rg8ui | ImageFormat.Rg8 | ImageFormat.Rg8Snorm =>
        Some(2L)
      case ImageFormat.R11fG11fB10f => Some(3L)
      case ImageFormat.R32f | ImageFormat.R16f | ImageFormat.R16 | ImageFormat.R16Snorm |
          ImageFormat.R32i | ImageFormat.R16i | ImageFormat.R8i | ImageFormat.R32ui |
          ImageFormat.R16ui | ImageFormat.R8ui | ImageFormat.R8 | ImageFormat.R8Snorm |
          ImageFormat.R64ui | ImageFormat.R64i =>
        Some(1L)
      case _ => None
    }

    private def hasDynamicArrayIndex(
        facts: VulkanFacts,
        variable: VulkanFacts.Variable,
        indexes: Vec[Operand]
    ): Boolean = {
      val (_, found) = indexes.foldLeft((facts.dataType(variable), false)) {
        case ((current, found), operand) if !found && current >= 0 =>
          facts.typeOf(current) match {
            case SPIRVType.Array(element, _) =>
              (element, !isConstantIntegral(facts, Operand.id(operand)))
            case SPIRVType.RuntimeArray(element) =>
              (element, !isConstantIntegral(facts, Operand.id(operand)))
            case _ => (-1, false)
          }
        case ((current, found), _) => (current, found)
      }
      found
    }

    private def isConstantIntegral(facts: VulkanFacts, id: Int): Boolean = facts.facts.definition(id) match {
      case Instruction.Constant(_, _, _) | Instruction.SpecConstant(_, _, _) |
          Instruction.SpecConstantOp(_, _, _, _) | Instruction.ConstantNull(_, _) =>
        true
      case _ => false
    }

    private final case class Capture(
        instruction: Int,
        offset: Option[Long],
        buffer: Option[Long],
        stride: Option[Long],
        stream: Option[Long],
        size: Long
    )

    private def captures(facts: VulkanFacts, entry: VulkanFacts.EntryPoint): Vec[Capture] = {
      val builder = Vec.newBuilder[Capture]
      entry.interface.foreach { id =>
        facts.variable(id).foreach { variable =>
          if (variable.storageClass == StorageClass.Output.toLong) {
            val data   = facts.dataType(variable)
            val offset = facts.decorationParameters(variable.id, Decoration.Offset)
            val buffer = facts.decorationParameters(variable.id, Decoration.XfbBuffer)
            val stride = facts.decorationParameters(variable.id, Decoration.XfbStride)
            val stream = facts.decorationParameters(variable.id, Decoration.Stream)
            facts.typeOf(data) match {
              case SPIRVType.Struct(members)
                  if members.indices.exists(member =>
                    facts.hasMemberDecoration(data, member, Decoration.Offset) ||
                      facts.hasMemberDecoration(data, member, Decoration.XfbBuffer) ||
                      facts.hasMemberDecoration(data, member, Decoration.XfbStride) ||
                      facts.hasMemberDecoration(data, member, Decoration.Stream)
                  ) =>
                members.indices.foreach { index =>
                  builder += Capture(
                    variable.instruction,
                    facts.memberDecorationValue(data, index, Decoration.Offset),
                    facts.memberDecorationValue(data, index, Decoration.XfbBuffer).orElse(buffer),
                    facts.memberDecorationValue(data, index, Decoration.XfbStride).orElse(stride),
                    facts.memberDecorationValue(data, index, Decoration.Stream).orElse(stream),
                    facts.typeSize(members(index))
                  )
                }
              case _ =>
                builder += Capture(
                  variable.instruction,
                  offset,
                  buffer,
                  stride,
                  stream,
                  facts.typeSize(data)
                )
            }
          }
        }
      }
      builder.result()
    }

    private def structMemberType(facts: VulkanFacts, structure: Int, member: Int): Int = facts.typeOf(structure) match {
      case SPIRVType.Struct(members) if member >= 0 && member < members.length => members(member)
      case _                                                                   => -1
    }

    private def hasUnsupportedComponentWidth(facts: VulkanFacts, typeId: Int): Boolean =
      facts.typeContains(
        typeId,
        id =>
          facts.typeOf(id) match {
            case SPIRVType.Integer(value, _)  => value != 32 && value != 64
            case SPIRVType.Floating(value, _) => value != 32 && value != 64
            case _                            => false
          }
      )

    private def offsetTargets(facts: VulkanFacts): Vec[(Int, Long, Int)] = {
      val types   = facts.outputInterfaceTypes
      val members = facts.decorationApplications.flatMap { application =>
        if (
          application.member >= 0 && types.contains(application.target) &&
          application.decoration == Decoration.Offset.toLong && application.parameters.nonEmpty
        )
          Vec((
            facts.facts.definitions(application.target),
            application.parameters.head,
            structMemberType(facts, application.target, application.member)
          ))
        else Vec.empty[(Int, Long, Int)]
      }
      val variables = facts.outputInterfaceVariables.flatMap { variable =>
        facts.decorationParameters(variable.id, Decoration.Offset) match {
          case Some(offset) =>
            Vec((facts.facts.definitions(variable.id), offset, facts.dataType(variable)))
          case None => Vec.empty[(Int, Long, Int)]
        }
      }
      members ++ variables
    }

    private def firstInstruction(facts: VulkanFacts, structure: Int): Int =
      facts.facts.definitions(structure)

    private def explicitLayoutFindings(facts: VulkanFacts, structure: Int): Vec[Finding] = {
      val builder                           = Vec.newBuilder[Finding]
      def typeInstruction(typeId: Int): Int =
        if (typeId >= 0 && typeId < facts.facts.definitions.length) facts.facts.definitions(typeId) else 0
      def visitType(typeId: Int, budget: Int): Unit =
        if (budget > 0)
          facts.typeOf(typeId) match {
            case SPIRVType.Array(element, _) =>
              if (facts.decorationParameters(typeId, Decoration.ArrayStride).isEmpty)
                builder += Finding(typeInstruction(typeId), "an array in a block needs an ArrayStride")
              visitType(element, budget - 1)
            case SPIRVType.RuntimeArray(element) =>
              if (facts.decorationParameters(typeId, Decoration.ArrayStride).isEmpty)
                builder += Finding(typeInstruction(typeId), "a runtime array in a block needs an ArrayStride")
              visitType(element, budget - 1)
            case SPIRVType.Matrix(column, _) =>
              visitType(column, budget - 1)
            case SPIRVType.Struct(_) =>
              visitStructure(typeId, budget - 1)
            case _ =>
          }
      def visitStructure(structId: Int, budget: Int): Unit =
        if (budget > 0)
          facts.typeOf(structId) match {
            case SPIRVType.Struct(members) =>
              members.indices.foreach { member =>
                val memberType = members(member)
                if (facts.memberDecorationValue(structId, member, Decoration.Offset).isEmpty)
                  builder += Finding(typeInstruction(structId), s"member $member needs an Offset")
                facts.typeOf(memberType) match {
                  case SPIRVType.Matrix(_, _) =>
                    if (facts.memberDecorationValue(structId, member, Decoration.MatrixStride).isEmpty)
                      builder += Finding(typeInstruction(structId), s"matrix member $member needs a MatrixStride")
                    val majorness =
                      facts.hasMemberDecoration(structId, member, Decoration.RowMajor) ^
                        facts.hasMemberDecoration(structId, member, Decoration.ColMajor)
                    if (!majorness)
                      builder += Finding(typeInstruction(structId), s"matrix member $member needs RowMajor or ColMajor")
                  case _ =>
                }
                visitType(memberType, budget - 1)
              }
            case _ =>
          }
      visitStructure(structure, facts.facts.idBound)
      builder.result()
    }

    private def isSpecConstant(facts: VulkanFacts, id: Int): Boolean = facts.facts.definition(id) match {
      case Instruction.SpecConstant(_, _, _) | Instruction.SpecConstantOp(_, _, _, _) => true
      case _                                                                          => false
    }

    private def specConstantSizedTypes(facts: VulkanFacts, array: Boolean): Set[Int] = {
      val result = mutable.HashSet.empty[Int]
      facts.facts.instructions.foreach {
        case Instruction.TypeArray(dest, _, length) if array && isSpecConstant(facts, Operand.id(length)) =>
          result += Operand.id(dest)
        case Instruction.TypeVectorIdEXT(dest, _, count) if !array && isSpecConstant(facts, Operand.id(count)) =>
          result += Operand.id(dest)
        case _ =>
      }
      result.toSet
    }

    private def specConstantAllowed(
        facts: VulkanFacts,
        variable: VulkanFacts.Variable,
        sized: Int,
        dataType: Int
    ): Boolean =
      dataType == sized ||
        variable.storageClass == StorageClass.Function.toLong ||
        variable.storageClass == StorageClass.Private.toLong ||
        (variable.storageClass == StorageClass.Workgroup.toLong &&
          !facts.hasDecoration(facts.peelArrays(dataType), Decoration.Block)) ||
        ((variable.storageClass == StorageClass.Input.toLong || variable.storageClass == StorageClass.Output.toLong) && {
          facts.typeOf(dataType) match {
            case SPIRVType.Array(element, _) => element == sized
            case _                           => false
          }
        })

    private def memoryModelInstruction(facts: VulkanFacts): Int = {
      val index = facts.facts.instructions.indexWhere(_.definition.opcode.raw == "OpMemoryModel")
      if (index < 0) 0 else index
    }

    private def isControlBarrier(facts: VulkanFacts, instruction: Int): Boolean =
      instruction >= 0 && instruction < facts.facts.instructions.length &&
        facts.facts.instructions(instruction).definition.opcode.raw.startsWith("OpControlBarrier")

    private def addressingModelName(model: Long): String = model.toInt match {
      case AddressingModel.Logical                 => "Logical"
      case AddressingModel.Physical32              => "Physical32"
      case AddressingModel.Physical64              => "Physical64"
      case AddressingModel.PhysicalStorageBuffer64 => "PhysicalStorageBuffer64"
      case other                                   => s"addressing model $other"
    }

    private def scopeName(scope: Long): String = scope.toInt match {
      case Scope.CrossDevice   => "CrossDevice"
      case Scope.Device        => "Device"
      case Scope.Workgroup     => "Workgroup"
      case Scope.Subgroup      => "Subgroup"
      case Scope.Invocation    => "Invocation"
      case Scope.QueueFamily   => "QueueFamily"
      case Scope.ShaderCallKHR => "ShaderCallKHR"
      case other               => s"scope $other"
    }

    private def isStructOrArrayOfStruct(facts: VulkanFacts, typeId: Int, arrays: Boolean): Boolean =
      facts.typeOf(if (arrays) facts.peelArrays(typeId) else typeId).isStruct

    private def isIntegerOrDouble(facts: VulkanFacts, typeId: Int): Boolean = {
      val visited                        = mutable.HashSet.empty[Int]
      def visit(candidate: Int): Boolean =
        if (candidate < 0 || !visited.add(candidate)) false
        else
          facts.typeOf(candidate) match {
            case SPIRVType.Integer(_, _)        => true
            case SPIRVType.Floating(64L, _)     => true
            case SPIRVType.Vector(component, _) => visit(component)
            case SPIRVType.Matrix(column, _)    => visit(column)
            case SPIRVType.Array(element, _)    => visit(element)
            case _                              => false
          }
      visit(typeId)
    }

    private def executionModelName(model: Long): String = model.toInt match {
      case ExecutionModel.Vertex                 => "Vertex"
      case ExecutionModel.Fragment               => "Fragment"
      case ExecutionModel.GLCompute              => "GLCompute"
      case ExecutionModel.TessellationControl    => "TessellationControl"
      case ExecutionModel.TessellationEvaluation => "TessellationEvaluation"
      case ExecutionModel.Geometry               => "Geometry"
      case ExecutionModel.RayGenerationKHR       => "RayGenerationKHR"
      case ExecutionModel.IntersectionKHR        => "IntersectionKHR"
      case ExecutionModel.AnyHitKHR              => "AnyHitKHR"
      case ExecutionModel.ClosestHitKHR          => "ClosestHitKHR"
      case ExecutionModel.MissKHR                => "MissKHR"
      case ExecutionModel.CallableKHR            => "CallableKHR"
      case ExecutionModel.TaskEXT                => "TaskEXT"
      case ExecutionModel.MeshEXT                => "MeshEXT"
      case other                                 => s"execution model $other"
    }

    private def executionModeName(mode: Long): String = mode.toInt match {
      case ExecutionMode.OriginLowerLeft    => "OriginLowerLeft"
      case ExecutionMode.PixelCenterInteger => "PixelCenterInteger"
      case other                            => s"execution mode $other"
    }

    private def decorationName(decoration: Long): String = decoration.toInt match {
      case Decoration.GLSLShared    => "GLSLShared"
      case Decoration.GLSLPacked    => "GLSLPacked"
      case Decoration.BuiltIn       => "BuiltIn"
      case Decoration.Location      => "Location"
      case Decoration.Component     => "Component"
      case Decoration.Flat          => "Flat"
      case Decoration.NoPerspective => "NoPerspective"
      case Decoration.Sample        => "Sample"
      case Decoration.Centroid      => "Centroid"
      case Decoration.Block         => "Block"
      case Decoration.BufferBlock   => "BufferBlock"
      case other                    => s"decoration $other"
    }

    private def storageClassName(storageClass: Long): String = storageClass.toInt match {
      case StorageClass.Input           => "Input"
      case StorageClass.Output          => "Output"
      case StorageClass.Workgroup       => "Workgroup"
      case StorageClass.PushConstant    => "PushConstant"
      case StorageClass.StorageBuffer   => "StorageBuffer"
      case StorageClass.Uniform         => "Uniform"
      case StorageClass.UniformConstant => "UniformConstant"
      case other                        => s"storage class $other"
    }

    private def imageDimName(dim: Long): String = dim.toInt match {
      case Dim.Value1D     => "1D"
      case Dim.Value2D     => "2D"
      case Dim.Value3D     => "3D"
      case Dim.Cube        => "Cube"
      case Dim.Rect        => "Rect"
      case Dim.Buffer      => "Buffer"
      case Dim.SubpassData => "SubpassData"
      case other           => s"Dim $other"
    }

    private final case class WorkGroupSize(instruction: Int, x: Long, y: Long, z: Long)

    private def deviceFeature(facts: VulkanFacts, name: String): Boolean =
      name.nonEmpty && facts.device.exists(_.featureSet.contains(name))

    private def deviceLimit(facts: VulkanFacts, name: String): Option[Long] =
      facts.device.map(_.limit(name)).filter(_ > 0)

    private def deviceLimitValue(facts: VulkanFacts, name: String): Option[Long] =
      facts.device.flatMap(device => device.limits.find(_.name == name).map(_.value))

    private def workGroupSizes(facts: VulkanFacts): Vec[WorkGroupSize] =
      facts.entryPoints
        .filter(_.executionModel == ExecutionModel.GLCompute.toLong)
        .flatMap { entry =>
          facts.entryPointModes(entry.function).flatMap { mode =>
            sizeOfMode(facts, mode) match {
              case Some((x, y, z)) => Vec(WorkGroupSize(mode.instruction, x, y, z))
              case None            => Vec.empty[WorkGroupSize]
            }
          }
        }

    private def entryVariables(facts: VulkanFacts, entry: VulkanFacts.EntryPoint): Vec[VulkanFacts.Variable] = {
      val (reachedInstructions, referenced) = facts.reachedOperands(entry)
      facts.variables.filter(variable =>
        reachedInstructions.contains(variable.instruction) || referenced.contains(variable.id)
      )
    }

    private def sharedMemorySize(facts: VulkanFacts, entry: VulkanFacts.EntryPoint): Long =
      entryVariables(facts, entry)
        .filter(_.storageClass == StorageClass.Workgroup.toLong)
        .foldLeft(0L) { (total, variable) =>
          val size = alignedTypeSize(facts, facts.dataType(variable))
          if (size < 0 || total < 0) -1L else math.min(total + size, Long.MaxValue / 2)
        }

    private def alignedTypeSize(facts: VulkanFacts, typeId: Int): Long = {
      val size      = declaredTypeSize(facts, typeId, 0)
      val alignment = typeAlignment(facts, typeId, 0)
      if (size < 0 || alignment <= 0) size
      else ((size + alignment - 1) / alignment) * alignment
    }

    private def declaredTypeSize(facts: VulkanFacts, typeId: Int, depth: Int): Long =
      if (depth > 64) -1L
      else
        facts.typeOf(typeId) match {
          case SPIRVType.Struct(members) if members.nonEmpty =>
            val offsets = members.indices.map(index =>
              facts.memberDecorationValue(typeId, index, Decoration.Offset.toLong)
            )
            if (offsets.forall(_.nonEmpty))
              offsets.indices.foldLeft(0L) { (total, index) =>
                val member = declaredTypeSize(facts, members(index), depth + 1)
                if (total < 0 || member < 0) -1L else total.max(offsets(index).get + member)
              }
            else facts.typeSize(typeId)
          case _ => facts.typeSize(typeId)
        }

    private def typeAlignment(facts: VulkanFacts, typeId: Int, depth: Int): Long =
      if (depth > 64) 1L
      else
        facts.typeOf(typeId) match {
          case SPIRVType.Bool                     => 4L
          case SPIRVType.Integer(width, _)        => math.max(1L, width / 8)
          case SPIRVType.Floating(width, _)       => math.max(1L, width / 8)
          case SPIRVType.Vector(component, count) =>
            val element = typeAlignment(facts, component, depth + 1)
            if (count == 2) element * 2 else if (count >= 3) element * 4 else element
          case SPIRVType.Matrix(column, _)     => typeAlignment(facts, column, depth + 1)
          case SPIRVType.Array(element, _)     => typeAlignment(facts, element, depth + 1)
          case SPIRVType.RuntimeArray(element) => typeAlignment(facts, element, depth + 1)
          case SPIRVType.Struct(members)       =>
            members.foldLeft(1L)((alignment, member) => math.max(alignment, typeAlignment(facts, member, depth + 1)))
          case SPIRVType.Pointer(_, _) | SPIRVType.UntypedPointer(_) => 8L
          case _                                                     => 4L
        }

    private def containsElementWidth(facts: VulkanFacts, typeId: Int, width: Long): Boolean =
      facts.typeContains(
        typeId,
        candidate =>
          facts.typeOf(candidate) match {
            case SPIRVType.Integer(value, _)  => value == width
            case SPIRVType.Floating(value, _) => value == width
            case _                            => false
          }
      )

    private def extendedShape(facts: VulkanFacts, shape: SPIRVType): Boolean = shape match {
      case SPIRVType.Integer(width, _)    => width == 8 || width == 16 || width == 64
      case SPIRVType.Floating(width, _)   => width == 16
      case SPIRVType.Vector(component, _) => extendedShape(facts, facts.typeOf(component))
      case _                              => false
    }

    private def operandType(facts: VulkanFacts, operand: Operand): SPIRVType =
      if (operand.kind == OperandKind.IdResultType) facts.typeOf(Operand.id(operand))
      else facts.typeOf(resultTypeOf(facts, Operand.id(operand)))

    private def atomicWidth(facts: VulkanFacts, instruction: Instruction): Long = {
      val widths = instruction.operands.iterator
        .filter(_.kind.category == OperandKind.Category.Id)
        .map(operand => operandType(facts, operand))
        .collect { case SPIRVType.Integer(width, _) => width }
        .toVector
      if (instruction.operands.exists(_.kind == OperandKind.IdResultType)) widths.headOption.getOrElse(-1L)
      else widths.lastOption.getOrElse(-1L)
    }

    private def imageType(facts: VulkanFacts, typeId: Int): Option[SPIRVType.Image] =
      facts.typeOf(facts.peelArrays(typeId)) match {
        case image: SPIRVType.Image => Some(image)
        case _                      => None
      }

    private def shaderStage(model: Long): Long = model.toInt match {
      case ExecutionModel.Vertex                 => 0x00000001L
      case ExecutionModel.TessellationControl    => 0x00000002L
      case ExecutionModel.TessellationEvaluation => 0x00000004L
      case ExecutionModel.Geometry               => 0x00000008L
      case ExecutionModel.Fragment               => 0x00000010L
      case ExecutionModel.GLCompute              => 0x00000020L
      case _                                     => 0L
    }
  }
}
