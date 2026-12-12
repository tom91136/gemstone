package net.kurobako.gemstone.isa.spirv

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import scala.collection.mutable

private[spirv] enum VulkanPredicate derives CanEqual {
  case EntryPointSignature
  case StorageClassAllowed(values: Vec[Long])
  case StorageClassForbiddenIn(models: Vec[Long], values: Vec[Long])
  case StorageClassOnlyIn(models: Vec[Long], values: Vec[Long])
  case OriginLowerLeft
  case ExecutionModeForbidden(values: Vec[Long])
  case InitializerStorageClass(values: Vec[Long])
  case WorkgroupInitializerNull
  case UniformConstantType
  case StructVariable(storageClasses: Vec[Long], arrays: Boolean)
  case ImageSampled
  case ImageDimNot(values: Vec[Long])
  case DecorationForbidden(values: Vec[Long])
  case DecorationStorageClass(decorations: Vec[Long], storageClasses: Vec[Long])
  case DecorationStageForbidden(decorations: Vec[Long], model: Long, storageClass: Long)
  case FragmentIntegerInputFlat
  case LocationNotBuiltIn
  case ComponentAtMost(limit: Long)
  case PushConstantInterfaceUnique
  case BuiltInInterfaceUnique(storageClass: Long)
}

private[spirv] object VulkanCheck {

  final case class Finding(instruction: Int, detail: String) derives CanEqual

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  def violations(
      module: Module,
      facts: ModuleFacts,
      environment: Validation.Environment
  ): Vec[Validation.RuleViolation] = {
    val vulkan  = VulkanFacts.of(module, facts)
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

    def findings(predicate: VulkanPredicate, facts: VulkanFacts): Vec[Finding] = predicate match {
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
        decorationRows(facts).collect {
          case (instruction, _, decoration, _) if values.contains(decoration) =>
            Finding(instruction, s"decoration ${decorationName(decoration)} is not allowed in Vulkan")
        }
      case VulkanPredicate.DecorationStorageClass(decorations, storageClasses) =>
        decorationRows(facts).collect {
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
          decorationRows(facts).collect {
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
          val rows    = facts.decorationsInTypeGraph(variable)
          val located = rows.exists(row =>
            row.decoration == Decoration.Location.toLong || row.decoration == Decoration.Component.toLong
          )
          val builtIn = rows.exists(_.decoration == Decoration.BuiltIn.toLong)
          if (located && builtIn)
            Vec(Finding(
              rows.find(row =>
                row.decoration == Decoration.Location.toLong || row.decoration == Decoration.Component.toLong
              ).fold(variable.instruction)(_.instruction),
              "Location and Component must not be used with BuiltIn"
            ))
          else Vec.empty[Finding]
        }
      case VulkanPredicate.ComponentAtMost(limit) =>
        decorationRows(facts).collect {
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
          val builtIns = entry.interface.filter(id =>
            facts.variable(id).exists(_.storageClass == storageClass)
          ).flatMap(id => facts.variable(id).toVector.flatMap(facts.builtInsInTypeGraph))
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
    }

    private def decorationRows(facts: VulkanFacts): Vec[(Int, Int, Long, Vec[Long])] = {
      val rows = Vec.newBuilder[(Int, Int, Long, Vec[Long])]
      (0 until facts.facts.idBound).foreach { id =>
        if (!facts.decorationGroups.contains(id)) {
          val instruction = facts.facts.definitions(id)
          facts.facts.decorations.of(id).foreach(applied =>
            rows += ((instruction, id, applied.decoration, applied.parameters))
          )
        }
      }
      rows.result()
    }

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

    private def isOpaqueOrArray(facts: VulkanFacts, typeId: Int): Boolean = {
      val visited                        = mutable.HashSet.empty[Int]
      def visit(candidate: Int): Boolean =
        if (candidate < 0 || !visited.add(candidate)) false
        else
          facts.typeOf(candidate) match {
            case SPIRVType.Image(_, _, _, _, _, _, _) => true
            case SPIRVType.Sampler                    => true
            case SPIRVType.SampledImage(_)            => true
            case SPIRVType.Opaque(opcode)             =>
              opcode == "OpTypeAccelerationStructureKHR" || opcode == "OpTypeTensorARM"
            case SPIRVType.Array(element, _)     => visit(element)
            case SPIRVType.RuntimeArray(element) => visit(element)
            case _                               => false
          }
      visit(typeId)
    }

    private def isStructOrArrayOfStruct(facts: VulkanFacts, typeId: Int, arrays: Boolean): Boolean = {
      val visited                        = mutable.HashSet.empty[Int]
      def visit(candidate: Int): Boolean =
        if (candidate < 0 || !visited.add(candidate)) false
        else
          facts.typeOf(candidate) match {
            case SPIRVType.Struct(_)             => true
            case SPIRVType.Array(element, _)     => arrays && visit(element)
            case SPIRVType.RuntimeArray(element) => arrays && visit(element)
            case _                               => false
          }
      visit(typeId)
    }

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
      case other                    => s"decoration $other"
    }

    private def storageClassName(storageClass: Long): String = storageClass.toInt match {
      case StorageClass.Input     => "Input"
      case StorageClass.Output    => "Output"
      case StorageClass.Workgroup => "Workgroup"
      case other                  => s"storage class $other"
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
  }
}
