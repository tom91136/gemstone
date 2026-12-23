package net.kurobako.gemstone.isa.spirv

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import scala.collection.mutable

/** The Vulkan rules that compare the interface of one shader stage with the next.
  *
  * Slots follow the Location and Component Assignment rules of the Shader Interfaces chapter: a Location is four
  * Component words, scalars and vectors fill them (a 64-bit component takes two), and arrays, matrices and structs
  * consume consecutive Locations. Only user-defined interface variables named by an entry point are considered.
  */
private[spirv] object VulkanPipelineCheck {

  private val interfaceLocationLimit = 256L

  /** One component word of one stage's interface, with the variable (and decorations) that declared it. */
  private final case class Slot(
      location: Long,
      component: Long,
      variable: VulkanFacts.Variable,
      decorations: Vector[(Long, Vector[Long])],
      scalarType: Int
  )

  private type Slots = Map[(Long, Long), Vector[Slot]]

  /** Decorations that the interface matching rules compare, so the ones they except or that the match itself fixes are
    * left out: Location and Component identify the slot, BuiltIn variables are not user-defined, transform feedback
    * decorations and interpolation decorations are excepted, RelaxedPrecision is excepted between an input and an
    * output, and PerVertexKHR is handled by the matching type rule that peels the input array.
    */
  private val unmatchedDecorations: Set[Long] = Set(
    Decoration.Location,
    Decoration.Component,
    Decoration.BuiltIn,
    Decoration.XfbBuffer,
    Decoration.XfbStride,
    Decoration.Offset,
    Decoration.Stream,
    Decoration.Flat,
    Decoration.NoPerspective,
    Decoration.Centroid,
    Decoration.Sample,
    Decoration.RelaxedPrecision,
    Decoration.PerVertexKHR
  ).map(_.toLong)

  def violations(preceding: VulkanFacts, following: VulkanFacts): Vec[Validation.RuleViolation] = {
    val found = mutable.LinkedHashSet.empty[Validation.RuleViolation]
    pairs(preceding, following).foreach { (producer, consumer) =>
      val produced = slotsOf(preceding, producer)
      val consumed = slotsOf(following, consumer)
      VulkanRuleTable.rules.foreach { rule =>
        rule.predicate match {
          case VulkanPredicate.InterfaceInputDeclared =>
            undeclaredInputs(rule, consumed, produced).foreach { finding =>
              val _ = found.add(finding)
            }
          case VulkanPredicate.InterfaceComponentType =>
            componentMismatches(rule, preceding, following, produced, consumed).foreach { finding =>
              val _ = found.add(finding)
            }
          case VulkanPredicate.InterfaceDecorationMatch =>
            decorationMismatches(rule, produced, consumed).foreach { finding =>
              val _ = found.add(finding)
            }
          case VulkanPredicate.InterfaceVectorWidening =>
            following.device match {
              case Some(device) if !device.featureSet.contains("maintenance4") =>
                wideningMismatches(rule, preceding, following, produced, consumed).foreach { finding =>
                  val _ = found.add(finding)
                }
              case _ =>
            }
          case _ =>
        }
      }
    }
    Vec.from(found)
  }

  private def pairRank(model: Long): Int = model.toInt match {
    case ExecutionModel.Vertex                 => 0
    case ExecutionModel.TessellationControl    => 1
    case ExecutionModel.TessellationEvaluation => 2
    case ExecutionModel.Geometry               => 3
    case ExecutionModel.MeshEXT                => 4
    case ExecutionModel.MeshNV                 => 4
    case ExecutionModel.Fragment               => 5
    case _                                     => -1
  }

  private def pairs(
      preceding: VulkanFacts,
      following: VulkanFacts
  ): Vector[(VulkanFacts.EntryPoint, VulkanFacts.EntryPoint)] =
    for {
      producer <- preceding.entryPoints.toVector
      consumer <- following.entryPoints.toVector
      if pairRank(producer.executionModel) >= 0 && pairRank(producer.executionModel) < pairRank(consumer.executionModel)
    } yield (producer, consumer)

  private def violation(
      rule: VulkanCheck.VulkanRule,
      instruction: Int,
      detail: String
  ): Validation.RuleViolation =
    Validation.RuleViolation(instruction, rule.id, rule.citation, detail.unsafe[NonEmpty[String]])

  private def undeclaredInputs(
      rule: VulkanCheck.VulkanRule,
      consumed: Slots,
      produced: Slots
  ): Vector[Validation.RuleViolation] =
    consumed.keySet
      .diff(produced.keySet)
      .toVector
      .flatMap(slot => consumed.get(slot).flatMap(_.headOption))
      .groupBy(_.variable.id)
      .toVector
      .sortBy(_._1)
      .map { (_, slots) =>
        val first = slots.minBy(slot => (slot.location, slot.component))
        violation(
          rule,
          first.variable.instruction,
          s"Input Location ${first.location} Component ${first.component} is not declared as an Output by the preceding stage"
        )
      }

  private def componentMismatches(
      rule: VulkanCheck.VulkanRule,
      preceding: VulkanFacts,
      following: VulkanFacts,
      produced: Slots,
      consumed: Slots
  ): Vector[Validation.RuleViolation] = {
    val reported = mutable.LinkedHashSet.empty[Int]
    consumed.keySet.intersect(produced.keySet).toVector.sorted.flatMap { slot =>
      for {
        input  <- consumed.getOrElse(slot, Vector.empty).headOption
        output <- produced.getOrElse(slot, Vector.empty).headOption
        (inputKind, inputWidth)   = scalarKindWidth(following, input.scalarType)
        (outputKind, outputWidth) = scalarKindWidth(preceding, output.scalarType)
        if (inputKind != outputKind || inputWidth != outputWidth) && reported.add(input.variable.id)
      } yield violation(
        rule,
        input.variable.instruction,
        s"Location ${slot._1} Component ${slot._2} is $inputKind$inputWidth bits in the following stage but $outputKind$outputWidth bits in the preceding stage"
      )
    }
  }

  private def decorationMismatches(
      rule: VulkanCheck.VulkanRule,
      produced: Slots,
      consumed: Slots
  ): Vector[Validation.RuleViolation] = {
    val reported = mutable.LinkedHashSet.empty[Int]
    consumed.keySet.intersect(produced.keySet).toVector.sorted.flatMap { slot =>
      for {
        input  <- consumed.getOrElse(slot, Vector.empty).headOption
        output <- produced.getOrElse(slot, Vector.empty).headOption
        inputDecorations  = interfaceDecorations(input.decorations)
        outputDecorations = interfaceDecorations(output.decorations)
        if inputDecorations != outputDecorations && reported.add(input.variable.id)
      } yield violation(
        rule,
        input.variable.instruction,
        s"Location ${slot._1} Component ${slot._2} has decorations ${describe(inputDecorations)} in the following stage but ${describe(outputDecorations)} in the preceding stage"
      )
    }
  }

  private def wideningMismatches(
      rule: VulkanCheck.VulkanRule,
      preceding: VulkanFacts,
      following: VulkanFacts,
      produced: Slots,
      consumed: Slots
  ): Vector[Validation.RuleViolation] = {
    val reported = mutable.LinkedHashSet.empty[(Int, Int)]
    consumed.keySet.intersect(produced.keySet).toVector.sorted.flatMap { slot =>
      for {
        input       <- consumed.getOrElse(slot, Vector.empty).headOption
        output      <- produced.getOrElse(slot, Vector.empty).headOption
        outputCount <- vectorCount(preceding, output.variable)
        inputCount  <- vectorCount(following, input.variable)
        if outputCount > inputCount && reported.add((output.variable.id, input.variable.id))
      } yield violation(
        rule,
        input.variable.instruction,
        s"Location ${slot._1} Component ${slot._2} reads a $inputCount component vector but the preceding stage writes $outputCount components"
      )
    }
  }

  private def vectorCount(facts: VulkanFacts, variable: VulkanFacts.Variable): Option[Long] =
    facts.typeOf(facts.peelArrays(facts.dataType(variable))) match {
      case SPIRVType.Vector(_, count) => Some(count)
      case _                          => None
    }

  private def scalarKindWidth(facts: VulkanFacts, typeId: Int): (String, Long) = facts.typeOf(typeId) match {
    case SPIRVType.Bool               => ("Bool ", 1L)
    case SPIRVType.Integer(width, _)  => ("Int ", width)
    case SPIRVType.Floating(width, _) => ("Float ", width)
    case SPIRVType.Vector(element, _) => scalarKindWidth(facts, element)
    case _                            => ("Unknown ", 0L)
  }

  private def describe(decorations: Vector[String]): String =
    if (decorations.isEmpty) "none" else decorations.mkString(" ")

  private def interfaceDecorations(decorations: Vector[(Long, Vector[Long])]): Vector[String] =
    decorations
      .filterNot((decoration, _) => unmatchedDecorations.contains(decoration))
      .map((decoration, parameters) => s"$decoration(${parameters.mkString(",")})")
      .sorted

  private def slotsOf(facts: VulkanFacts, entry: VulkanFacts.EntryPoint): Slots = {
    val builder = mutable.HashMap.empty[(Long, Long), mutable.ArrayBuffer[Slot]]

    def emit(
        variable: VulkanFacts.Variable,
        location: Long,
        component: Long,
        decorations: Vector[(Long, Vector[Long])],
        scalarType: Int
    ): Unit =
      if (location >= 0 && location <= interfaceLocationLimit && component >= 0 && component < 4) {
        val _ = builder
          .getOrElseUpdate((location, component), mutable.ArrayBuffer.empty)
          .addOne(Slot(location, component, variable, decorations, scalarType))
      }

    def widthOf(typeId: Int): Long = facts.typeOf(typeId) match {
      case SPIRVType.Integer(width, _)  => width
      case SPIRVType.Floating(width, _) => width
      case _                            => 32L
    }

    // Each element of a repeated type starts one span further; stop once the span leaves the location limit.
    def eachSpan(start: Long, count: Long, span: Long)(element: Long => Unit): Unit = {
      val bounded = math.min(count, if (span > 0) interfaceLocationLimit / span + 1 else 1L)
      (0L until bounded).foreach(index => element(start + index * span))
    }

    def walk(
        variable: VulkanFacts.Variable,
        typeId: Int,
        location: Long,
        component: Long,
        decorations: Vector[(Long, Vector[Long])],
        depth: Int
    ): Unit =
      if (depth <= 64 && location >= 0 && location <= interfaceLocationLimit) facts.typeOf(typeId) match {
        case SPIRVType.Bool | SPIRVType.Integer(_, _) | SPIRVType.Floating(_, _) =>
          emit(variable, location, component, decorations, typeId)
        case SPIRVType.Vector(element, count) =>
          val components = count * (if (widthOf(element) == 64) 2L else 1L)
          (0L until math.min(components, interfaceLocationLimit * 4)).foreach { index =>
            val position = location * 4 + component + index
            emit(variable, position / 4, position % 4, decorations, element)
          }
        case SPIRVType.Matrix(column, count) =>
          val span = facts.locationSpan(column)
          eachSpan(location, count, span)(current => walk(variable, column, current, 0L, decorations, depth + 1))
        case SPIRVType.Array(element, lengthId) =>
          facts.constant(lengthId).foreach { length =>
            val span = facts.locationSpan(element)
            eachSpan(location, length, span)(current =>
              walk(variable, element, current, component, decorations, depth + 1)
            )
          }
        case SPIRVType.Struct(members) =>
          val structure = decorationsOf(facts, typeId, None)
          val _         = members.indices.foldLeft(location) { (current, index) =>
            val memberDecorations = decorationsOf(facts, typeId, Some(index))
            val memberComponent   = facts.memberDecorationValue(typeId, index, Decoration.Component).getOrElse(0L)
            walk(
              variable,
              members(index),
              current,
              memberComponent,
              decorations ++ structure ++ memberDecorations,
              depth + 1
            )
            current + math.max(facts.locationSpan(members(index)), 0L)
          }
        case _ =>
      }

    entry.interface.foreach { id =>
      facts.variable(id).foreach { variable =>
        val storage = variable.storageClass
        if (
          (storage == StorageClass.Input.toLong || storage == StorageClass.Output.toLong) &&
          facts.builtInsInTypeGraph(variable).isEmpty
        ) {
          val data                = interfaceDataType(facts, variable, entry.executionModel)
          val variableDecorations = decorationsOf(facts, variable.id, None)
          facts.decorationParameters(variable.id, Decoration.Location) match {
            case Some(location) =>
              walk(
                variable,
                data,
                location,
                facts.decorationParameters(variable.id, Decoration.Component).getOrElse(0L),
                variableDecorations,
                0
              )
            case None =>
              val structure = facts.peelArrays(data)
              facts.typeOf(structure) match {
                case SPIRVType.Struct(members) =>
                  val structureDecorations = variableDecorations ++ decorationsOf(facts, structure, None)
                  members.indices.foreach { index =>
                    facts.memberDecorationValue(structure, index, Decoration.Location).foreach { location =>
                      walk(
                        variable,
                        members(index),
                        location,
                        facts.memberDecorationValue(structure, index, Decoration.Component).getOrElse(0L),
                        structureDecorations ++ decorationsOf(facts, structure, Some(index)),
                        0
                      )
                    }
                  }
                case _ =>
              }
          }
        }
      }
    }
    builder.view.mapValues(slots => slots.toVector).toMap
  }

  private def interfaceDataType(facts: VulkanFacts, variable: VulkanFacts.Variable, model: Long): Int = {
    val raw    = facts.dataType(variable)
    val peeled =
      facts.hasDecoration(variable.id, Decoration.PerVertexKHR.toLong) ||
        (variable.storageClass == StorageClass.Input.toLong &&
          (model == ExecutionModel.TessellationControl.toLong || model == ExecutionModel.Geometry.toLong)) ||
        (variable.storageClass == StorageClass.Output.toLong &&
          (model == ExecutionModel.TessellationControl.toLong ||
            model == ExecutionModel.MeshEXT.toLong ||
            model == ExecutionModel.MeshNV.toLong))
    if (peeled)
      facts.typeOf(raw) match {
        case SPIRVType.Array(element, _)     => element
        case SPIRVType.RuntimeArray(element) => element
        case _                               => raw
      }
    else raw
  }

  private def decorationsOf(facts: VulkanFacts, id: Int, member: Option[Int]): Vector[(Long, Vector[Long])] =
    facts.facts.decorations
      .of(id)
      .collect {
        case applied if member.fold(applied.member < 0)(index => applied.member == index) =>
          (applied.decoration, applied.parameters.toVector)
      }
      .toVector
}
