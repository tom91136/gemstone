package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass

object SPIRVRulesExtUniformGroupInstructions {

  private def cite(opcode: String, quote: String): Citation = {
    val anchor = if (opcode == "OpGroupLogicalAndKHR") "OpGroupBitwiseLogicalAndKHR" else opcode
    Citation.quoted(Document.UniformGroupInstructions, "", anchor, quote)
  }

  private def rule(opcode: String, operand: String, predicate: Predicate, quote: String): Rule =
    Rule(opcode, operand, predicate, cite(opcode, quote))

  private val integerScalarOrVector =
    Predicate.Shape(Vector(TypeClass.Integer), Vector.empty[Long], Vector.empty[Long], -1L)
  private val floatingScalarOrVector =
    Predicate.Shape(Vector(TypeClass.Floating), Vector.empty[Long], Vector.empty[Long], -1L)
  private val booleanScalarOrVector =
    Predicate.Shape(Vector(TypeClass.Bool), Vector.empty[Long], Vector.empty[Long], -1L)
  private val scope = Predicate.ScopeIs(Vector("Workgroup", "Subgroup"))

  private def group(opcode: String, resultType: Predicate, resultQuote: String): Vector[Rule] = Vector(
    rule(opcode, "IdResultType", resultType, resultQuote),
    rule(opcode, "Execution", scope, "Execution is a Scope. It must be either Workgroup or Subgroup."),
    rule(opcode, "X", Predicate.SameAsResult, "The type of X must be the same as Result Type.")
  )

  private val integerQuote = "Result Type must be a scalar or vector of integer type."
  private val floatQuote   = "Result Type must be a scalar or vector of floating-point type."
  private val boolQuote    = "Result Type must be a scalar or vector of Boolean type."

  val families: Vector[(String, Vector[Rule])] = Vector(
    "extUniformGroupInstructions" ->
      (Vector("OpGroupIMulKHR", "OpGroupBitwiseAndKHR", "OpGroupBitwiseOrKHR", "OpGroupBitwiseXorKHR").flatMap(
        group(_, integerScalarOrVector, integerQuote)
      ) ++
        group("OpGroupFMulKHR", floatingScalarOrVector, floatQuote) ++
        Vector("OpGroupLogicalAndKHR", "OpGroupLogicalOrKHR", "OpGroupLogicalXorKHR").flatMap(
          group(_, booleanScalarOrVector, boolQuote)
        ))
  )
}
