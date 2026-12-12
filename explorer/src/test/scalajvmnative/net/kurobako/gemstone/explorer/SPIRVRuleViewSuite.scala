package net.kurobako.gemstone.explorer

import net.kurobako.gemstone.isa.spirv.*
import net.kurobako.gemstone.testing.*

class SPIRVRuleViewSuite extends Suite {

  private def nestedKinds(kind: OperandKind): Vector[OperandKind] = {
    def walk(current: OperandKind, seen: Set[OperandKind]): Vector[OperandKind] =
      if (seen(current)) Vector.empty
      else
        current +:
          ((if (current.category == OperandKind.Category.Composite) current.components
            else
              Instruction.operandKinds.get(current).fold(Vector.empty[OperandKind])(
                _.enumerants.toVector.flatMap(_.parameterKinds.toVector)
              )).distinct.flatMap(walk(_, seen + current)))
    walk(kind, Set.empty).distinct
  }

  private def definitionOf(opcode: String): Option[Instruction.Definition] =
    Instruction.definitions.toVector.find(_.opcode.raw == opcode)

  private def expected(entry: View.Entry): Vector[Rule] =
    entry.mnemonic.split(' ').toVector match {
      case Vector(set, name) if ExtendedInstruction.names.get(set).exists(_.contains(name)) =>
        RuleTable.rules.toVector.filter(rule =>
          rule.target match {
            case Rule.Target.ExtInst(`set`, `name`, _, _, _) => true
            case _                                           => false
          }
        )
      case _ =>
        val mnemonic = entry.mnemonic
        definitionOf(mnemonic).fold(Vector.empty[Rule]) { definition =>
          val kinds = definition.shapes.toVector.flatMap(shape => nestedKinds(shape.kind)).distinct
          RuleTable.rules.toVector.filter(rule =>
            rule.target match {
              case Rule.Target.Operand(`mnemonic`, _, _, _) => true
              case Rule.Target.Kind(kind)                   => kinds.contains(kind)
              case _                                        => false
            }
          )
        }
    }

  test("every SPIR-V form shows the rules that target it, with their citations") {
    val failures = Vector.newBuilder[String]
    SPIRVModel.all.foreach { entry =>
      entry.forms.foreach { form =>
        val rules = expected(entry)
        val shown = form.constraints.map(_.takeWhile(_ != ':')).toSet
        rules.foreach { rule =>
          if (!shown.contains(rule.id)) failures += s"${entry.mnemonic} ${form.name}: $rule is not shown"
          if (rule.citation.isBlank) failures += s"${rule.id}: an empty citation"
          if (!form.constraints.contains(s"${rule.id}: ${rule.citation}"))
            failures += s"${entry.mnemonic} ${form.name}: ${rule.id} is shown without its citation"
        }
        form.constraints.foreach { constraint =>
          val id = constraint.takeWhile(_ != ':')
          if (!rules.exists(_.id == id)) failures += s"${entry.mnemonic} ${form.name}: $id is not a rule of the form"
          if (!constraint.contains(": ")) failures += s"${entry.mnemonic} ${form.name}: $constraint has no citation"
        }
      }
    }
    val found = failures.result()
    assert(found.isEmpty, found.mkString("\n"))
  }

  test("every operand slot with a rule names what it must be") {
    val failures = Vector.newBuilder[String]
    SPIRVModel.all.foreach { entry =>
      entry.forms.foreach { form =>
        entry.mnemonic.split(' ').toVector match {
          case Vector(set, name) if ExtendedInstruction.names.get(set).exists(_.contains(name)) =>
            form.operands.drop(2).zipWithIndex.foreach { (slot, index) =>
              val rule = RuleTable.rules.toVector.find(rule =>
                rule.target match {
                  case Rule.Target.ExtInst(`set`, `name`, at, _, OperandQuantifier.Repeated) => index >= at
                  case Rule.Target.ExtInst(`set`, `name`, at, _, _)                          => index == at
                  case _                                                                     => false
                }
              )
              rule.foreach(value =>
                if (!slot.detail.contains(value.describe))
                  failures += s"${entry.mnemonic} ${form.name} $index: ${slot.detail} does not describe ${value.id}"
              )
            }
          case _ =>
            definitionOf(entry.mnemonic).foreach { definition =>
              form.operands.zipWithIndex.foreach { (slot, index) =>
                definition.shapes.lift(index).foreach { shape =>
                  RuleCheck.of(entry.mnemonic, index, shape.kind).foreach { rule =>
                    if (!slot.detail.contains(rule.describe))
                      failures += s"${entry.mnemonic} ${form.name} $index: ${slot.detail} does not describe ${rule.id}"
                  }
                }
              }
            }
        }
      }
    }
    val found = failures.result()
    assert(found.isEmpty, found.mkString("\n"))
  }
}
