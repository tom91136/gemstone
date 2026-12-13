package net.kurobako.gemstone.isa.spirv

import net.kurobako.gemstone.testing.*
import scala.io.Codec
import scala.io.Source
import scala.util.Using

class RuleFormCoverageSuite extends Suite {

  private val capabilityExtensions: Map[String, Set[String]] =
    Instruction.operandKinds.get(OperandKind.Capability).fold(Map.empty[String, Set[String]])(
      _.enumerants.toVector.map(enumerant => enumerant.name.raw -> enumerant.extensions.toSet).toMap
    )

  private case class Reason(selector: String, operand: String, text: String) {
    def isKindReason: Boolean = selector.startsWith("kind:") || selector.startsWith("category:")

    def matchesKind(kind: OperandKind): Boolean = selector match {
      case s"kind:$name"     => kind.toString == name
      case s"category:$name" => kind.category.toString == name
      case _                 => false
    }

    def matchesInstruction(
        opcode: String,
        requirements: Option[InstructionRequirements],
        kind: OperandKind
    ): Boolean = {
      val selected = selector match {
        case s"capability:$name" => requirements.exists(_.capabilities.contains(name))
        case s"extension:$name"  =>
          requirements.exists(requirement =>
            requirement.extensions.contains(name) ||
              requirement.capabilities.exists(capability =>
                capabilityExtensions.getOrElse(capability, Set.empty).contains(name)
              )
          )
        case s"class:$name"  => requirements.exists(_.grammarClass == name)
        case s"opcode:$name" => opcode == name
        case _               => false
      }
      selected && (operand == "*" || operand == kind.toString)
    }

    def matchesSet(set: String): Boolean = selector == s"set:$set"
  }

  private val reasons: Vector[Reason] =
    Using.resource(
      Source.fromInputStream(
        Option(getClass.getResourceAsStream("/rule-coverage/reasons.tsv"))
          .getOrElse(fail("missing rule-coverage/reasons.tsv"))
      )(using Codec.UTF8)
    )(source =>
      source
        .getLines()
        .filterNot(line => line.isBlank || line.startsWith("#"))
        .map { line =>
          line.split('\t').toVector match {
            case Vector(selector, operand, text) => Reason(selector, operand, text)
            case fields                          => fail(s"malformed reason row with ${fields.size} fields: $line")
          }
        }
        .toVector
    )

  private val positionRules: Map[String, Vector[(Int, OperandQuantifier, Rule)]] =
    RuleTable.rules.toVector
      .flatMap(rule =>
        rule.target match {
          case Rule.Target.Operand(opcode, index, _, quantifier) => Some(opcode -> ((index, quantifier, rule)))
          case _                                                 => None
        }
      )
      .groupBy(_._1)
      .view
      .mapValues(_.map(_._2))
      .toMap

  private val kindRules: Map[OperandKind, Vector[Rule]] =
    RuleTable.rules.toVector
      .flatMap(rule =>
        rule.target match {
          case Rule.Target.Kind(kind) => Some(kind -> rule)
          case _                      => None
        }
      )
      .groupBy(_._1)
      .view
      .mapValues(_.map(_._2))
      .toMap

  private val extRules: Map[(String, String), Vector[(Int, OperandQuantifier, Rule)]] =
    RuleTable.rules.toVector
      .flatMap(rule =>
        rule.target match {
          case Rule.Target.ExtInst(set, instruction, index, _, quantifier) =>
            Some((set, instruction) -> ((index, quantifier, rule)))
          case _ => None
        }
      )
      .groupBy(_._1)
      .view
      .mapValues(_.map(_._2))
      .toMap

  private def maskParametersOf(predicate: Predicate): Vector[(Long, Int)] = predicate match {
    case Predicate.MaskParameter(bit, parameter, _) => Vector(bit -> parameter)
    case Predicate.All(predicates)                  => predicates.toVector.flatMap(maskParametersOf)
    case Predicate.AnyOf(predicates)                => predicates.toVector.flatMap(maskParametersOf)
    case Predicate.Not(predicate)                   => maskParametersOf(predicate)
    case Predicate.Implies(condition, consequence)  => maskParametersOf(condition) ++ maskParametersOf(consequence)
    case _                                          => Vector.empty
  }

  private val checkedMaskParameters: Map[OperandKind, Set[OperandKind]] =
    kindRules.toVector
      .flatMap { (mask, rules) =>
        val enumerants = Instruction.operandKinds.get(mask).toVector.flatMap(_.enumerants.toVector)
        rules
          .flatMap(rule => maskParametersOf(rule.predicate))
          .flatMap { (bit, parameter) =>
            enumerants
              .find(_.value == bit)
              .flatMap(_.parameterKinds.toVector.lift(parameter))
              .map(mask -> _)
          }
      }
      .groupMap(_._1)(_._2)
      .view
      .mapValues(_.toSet)
      .toMap

  private def positionRule(opcode: String, index: Int): Option[Rule] =
    positionRules
      .get(opcode)
      .flatMap(
        _.find((at, quantifier, _) => at == index || (quantifier == OperandQuantifier.Repeated && index >= at))
          .map(_._3)
      )

  private def extRule(set: String, instruction: String, index: Int): Option[Rule] =
    extRules
      .get((set, instruction))
      .flatMap(
        _.find((at, quantifier, _) => at == index || (quantifier == OperandQuantifier.Repeated && index >= at))
          .map(_._3)
      )

  private def grammarChecked(kind: OperandKind): Boolean = kind match {
    case OperandKind.IdResult => true
    case OperandKind.LiteralInteger | OperandKind.LiteralString | OperandKind.LiteralFloat |
        OperandKind.LiteralExtInstInteger | OperandKind.LiteralSpecConstantOpInteger |
        OperandKind.LiteralContextDependentNumber =>
      true
    case _ if kind.category == OperandKind.Category.Composite => kind.components.forall(grammarChecked)
    case _                                                    => false
  }

  private def parameterKinds(kind: OperandKind): Vector[OperandKind] =
    Instruction.operandKinds
      .get(kind)
      .toVector
      .flatMap(_.enumerants.toVector.flatMap(_.parameterKinds.toVector))

  private case class Nested(kind: OperandKind, parent: Option[OperandKind])

  private def nestedKinds(kind: OperandKind): Vector[Nested] = {
    def walk(current: OperandKind, parent: Option[OperandKind], seen: Set[OperandKind]): Vector[Nested] =
      if (seen(current)) Vector.empty
      else
        Nested(current, parent) +:
          ((if (current.category == OperandKind.Category.Composite) current.components
            else parameterKinds(current)).distinct.flatMap(walk(_, Some(current), seen + current)))
    walk(kind, None, Set.empty).distinct
  }

  private case class Position(
      opcode: String,
      index: Int,
      kind: OperandKind,
      parent: Option[OperandKind],
      requirements: Option[InstructionRequirements]
  )

  private def positions: Vector[Position] =
    Instruction.definitions.toVector.flatMap { definition =>
      val requirements = InstructionRequirements.all.get(definition.opcodeNumber.toInt)
      definition.shapes.toVector.zipWithIndex.flatMap { (shape, index) =>
        nestedKinds(shape.kind).map(nested =>
          Position(definition.opcode.raw, index, nested.kind, nested.parent, requirements)
        )
      }
    }

  private def uncoveredByRule(position: Position): Boolean =
    positionRule(position.opcode, position.index).isEmpty &&
      kindRules.getOrElse(position.kind, Vector.empty).isEmpty &&
      !grammarChecked(position.kind) &&
      !position.parent.exists(parent => checkedMaskParameters.getOrElse(parent, Set.empty).contains(position.kind))

  private def reasonsFor(position: Position): Vector[Reason] =
    reasons.filter(reason =>
      !reason.isKindReason && reason.matchesInstruction(position.opcode, position.requirements, position.kind)
    )

  private def uncoveredKinds: Vector[OperandKind] =
    OperandKind.values.toVector.filter(kind =>
      kindRules.getOrElse(kind, Vector.empty).isEmpty && !grammarChecked(kind)
    )

  private def kindReasons(kind: OperandKind): Vector[Reason] = reasons.filter(_.matchesKind(kind))

  private def extendedInstructions: Vector[(String, String, Vector[String])] =
    ExtendedInstruction.grammar.toVector.sortBy(_._1).flatMap { (set, instructions) =>
      instructions.toVector.sortBy(_._1).map { (instruction, grammar) =>
        val (_, operands) = grammar
        (set, instruction, operands.toVector)
      }
    }

  test("every instruction operand has a rule, a grammar check or a reason") {
    val failures = positions.filter(uncoveredByRule).flatMap { position =>
      val matching = reasonsFor(position)
      if (matching.nonEmpty) None
      else {
        val capabilities = position.requirements.fold("")(_.capabilities.mkString("|"))
        val grammarClass = position.requirements.fold("")(_.grammarClass)
        Some(
          s"${position.opcode} operand ${position.index} (${position.kind}, class $grammarClass, " +
            s"capabilities ${if (capabilities.isEmpty) "-" else capabilities}): " +
            "no rule and no reason"
        )
      }
    }
    assert(failures.isEmpty, failures.mkString("\n"))
  }

  test("every operand kind has a rule, a grammar check or a reason") {
    val failures = uncoveredKinds.flatMap { kind =>
      val matching = kindReasons(kind)
      if (matching.nonEmpty) None
      else Some(s"$kind (${kind.category}): no rule and no reason")
    }
    assert(failures.isEmpty, failures.mkString("\n"))
  }

  test("every extended instruction operand has a rule or a reason") {
    val failures = extendedInstructions.flatMap { (set, instruction, operands) =>
      operands.indices.flatMap { index =>
        if (extRule(set, instruction, index).nonEmpty) None
        else {
          val matching = reasons.filter(_.matchesSet(set))
          if (matching.nonEmpty) None
          else Some(s"$set $instruction operand $index: no rule and no reason")
        }
      }
    }
    assert(failures.isEmpty, failures.mkString("\n"))
  }

  test("every reason excuses something") {
    val uncovered    = positions.filter(uncoveredByRule)
    val openKinds    = uncoveredKinds
    val openExtended = extendedInstructions.flatMap { (set, instruction, operands) =>
      operands.indices.filter(index => extRule(set, instruction, index).isEmpty).map(index => (set, instruction, index))
    }
    val stale = reasons.filter { reason =>
      if (reason.isKindReason) !openKinds.exists(reason.matchesKind)
      else if (reason.selector.startsWith("set:")) !openExtended.exists((set, _, _) => reason.matchesSet(set))
      else
        !uncovered.exists(position => reason.matchesInstruction(position.opcode, position.requirements, position.kind))
    }
    assert(stale.isEmpty, stale.map(reason => s"${reason.selector} ${reason.operand}: ${reason.text}").mkString("\n"))
  }

  test("every reason selector names something in the grammar") {
    val capabilityNames = Instruction.operandKinds
      .get(OperandKind.Capability)
      .fold(Set.empty[String])(_.enumerants.toVector.map(_.name.raw).toSet)
    val kindNames      = OperandKind.values.toVector.map(_.toString).toSet
    val categoryNames  = OperandKind.Category.values.toVector.map(_.toString).toSet
    val classNames     = InstructionRequirements.all.toVector.map(_._2.grammarClass).toSet
    val opcodeNames    = Instruction.definitions.toVector.map(_.opcode.raw).toSet
    val extensionNames = InstructionRequirements.all.toVector
      .flatMap(_._2.extensions)
      .toSet ++ capabilityExtensions.values.flatten
    val setNames = ExtendedInstruction.grammar.keySet
    val failures = reasons.flatMap { reason =>
      val colon  = reason.selector.indexOf(':')
      val target = (reason.selector.take(colon), reason.selector.drop(colon + 1))
      val known  = target match {
        case ("capability", name) => capabilityNames(name)
        case ("extension", name)  => extensionNames(name)
        case ("class", name)      => classNames(name)
        case ("opcode", name)     => opcodeNames(name)
        case ("set", name)        => setNames(name)
        case ("kind", name)       => kindNames(name)
        case ("category", name)   => categoryNames(name)
        case _                    => false
      }
      Option.when(!known)(s"unknown selector ${reason.selector}")
    }
    assert(failures.isEmpty, failures.mkString("\n"))
  }
}
