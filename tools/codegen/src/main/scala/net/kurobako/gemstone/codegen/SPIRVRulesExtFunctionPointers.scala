package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule

object SPIRVRulesExtFunctionPointers {

  private def rule(opcode: String, operand: String, predicate: Predicate, quote: String): Rule =
    Rule(opcode, operand, predicate, Citation.quoted(Document.IntelFunctionPointers, "", "", quote))

  val families: Vector[(String, Vector[Rule])] = Vector(
    "extFunctionPointers" -> Vector(
      rule(
        "OpConstantFunctionPointerINTEL",
        "Function",
        Predicate.Declares(Vector("OpFunction")),
        "the OpFunction to call"
      ),
      rule(
        "OpFunctionPointerCallINTEL",
        "Operand 1",
        Predicate.ArgumentMatchesFunction(function = 2, argumentsFrom = 3, parametersFrom = 0),
        "Argument N is the object to copy to parameter N."
      )
    )
  )
}
