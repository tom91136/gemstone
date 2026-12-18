package net.kurobako.gemstone.isa.check

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.isa.check.Equivalence.Operand
import net.kurobako.gemstone.isa.check.Equivalence.Step
import net.kurobako.gemstone.semantics.render.Type
import net.kurobako.gemstone.testing.Suite

/** Helpers for the suites that build steps from the cases of one differential lane. */
trait CaseSteps extends Suite {

  protected def lane: Vec[Case]

  private def register(tpe: Type): Boolean = tpe match {
    case Type.Integer(32, _) | Type.Float(32) => true
    case _                                    => false
  }

  protected def named(mnemonic: String, arity: Int): Case =
    lane.find(kase =>
      kase.definition.name == mnemonic && kase.definition.results.size == 1 &&
        kase.definition.parameters.size == arity &&
        kase.definition.parameters.forall(parameter => register(parameter.tpe))
    ).getOrElse(fail(s"no $mnemonic with $arity register operands and one result"))

  protected def exact(instance: String): Case =
    lane.find(_.instance == instance).getOrElse(fail(s"no instance $instance"))

  protected def step(kase: Case, operands: Vec[Operand], results: Vec[String]): Step = {
    val parameters = kase.definition.parameters
    val outputs    = kase.definition.results
    if (operands.size != parameters.size)
      fail(s"${kase.instance} takes ${parameters.size} operands, not ${operands.size}")
    if (results.size != outputs.size)
      fail(s"${kase.instance} has ${outputs.size} results, not ${results.size}")
    Step(kase, parameters.map(_.name).zip(operands).toMap, outputs.map(_.name).zip(results).toMap)
  }
}
