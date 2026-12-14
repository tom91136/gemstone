package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass

object SPIRVRulesExtExpectAssume {

  private def cite(opcode: String, quote: String): Citation =
    Citation.quoted(Document.ExpectAssume, "", opcode, quote)

  private def rule(opcode: String, operand: String, predicate: Predicate, quote: String): Rule =
    Rule(opcode, operand, predicate, cite(opcode, quote))

  private val boolType  = Predicate.TypeOf(Vector(TypeClass.Bool))
  private val boolValue = Predicate.ValueOf(Vector(TypeClass.Bool))

  private val integerOrBoolean = Predicate.Shape(
    Vector(TypeClass.OneOf(Vector(TypeClass.Integer, TypeClass.Bool))),
    Vector.empty[Long],
    Vector.empty[Long],
    -1L
  )

  val families: Vector[(String, Vector[Rule])] = Vector(
    "extExpectAssume" -> Vector(
      rule("OpAssumeTrueKHR", "Condition", boolValue, "Condition must be a scalar of Boolean type."),
      rule(
        "OpExpectKHR",
        "IdResultType",
        integerOrBoolean,
        "Result Type must be a scalar or vector of integer type or Boolean type."
      ),
      rule(
        "OpExpectKHR",
        "Value",
        Predicate.SameAsResult,
        "The type of Value and ExpectedValue must be the same as Result Type."
      ),
      rule(
        "OpExpectKHR",
        "ExpectedValue",
        Predicate.SameAsResult,
        "The type of Value and ExpectedValue must be the same as Result Type."
      )
    )
  )
}
