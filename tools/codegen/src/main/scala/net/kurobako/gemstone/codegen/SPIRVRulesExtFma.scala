package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass

object SPIRVRulesExtFma {

  private def cite(quote: String): Citation =
    Citation.quoted(Document.Fma, "", "OpFmaKHR", quote)

  private val resultType =
    Predicate.Shape(Vector(TypeClass.Floating), Vector.empty[Long], Vector.empty[Long], -1L)

  private val sameAsResult = Predicate.SameAsResult

  private val valueQuote = "The types of Operand 1, Operand 2, and Operand 3 must be the same as Result Type."

  val families: Vector[(String, Vector[Rule])] = Vector(
    "extFma" ->
      (Vector(
        Rule(
          "OpFmaKHR",
          "IdResultType",
          resultType,
          cite("Result Type must be a scalar or vector of floating-point type.")
        )
      ) ++ Vector("Operand 1", "Operand 2", "Operand 3").map(operand =>
        Rule("OpFmaKHR", operand, sameAsResult, cite(valueQuote))
      ))
  )
}
