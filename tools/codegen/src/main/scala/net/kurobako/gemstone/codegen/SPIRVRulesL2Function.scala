package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule

object SPIRVRulesL2Function {

  private val function = "3.3.9"

  private def cite(opcode: String, quote: String): SPIRVRules.Citation =
    SPIRVRules.Citation.core(function, opcode, quote)

  val families: Vector[(String, Vector[Rule])] = Vector(
    "l2Function" -> Vector(
      Rule(
        "OpFunctionCall",
        "Argument 0, Argument 1, ...",
        Predicate.ArgumentMatchesFunction(function = 2, argumentsFrom = 3, parametersFrom = 0),
        cite("OpFunctionCall", "Argument N is the object to copy to parameter N of Function."),
        name = "OpFunctionCall.Argument.Type"
      )
    )
  )
}
