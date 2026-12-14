package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass

object SPIRVRulesExtShaderBallot {

  private val modifications = "Modifications to the SPIR-V Specification, Version 1.1"

  private def cite(opcode: String, quote: String): Citation =
    Citation.quoted(Document.ShaderBallot, modifications, opcode, quote)

  private def rule(opcode: String, operand: String, predicate: Predicate, quote: String): Rule =
    Rule(opcode, operand, predicate, cite(opcode, quote))

  private val boolValue = Predicate.ValueOf(Vector(TypeClass.Bool))

  private val scalar32 = Predicate.Shape(
    Vector(TypeClass.OneOf(Vector(TypeClass.Integer, TypeClass.Floating))),
    Vector(1L),
    Vector(32L),
    -1L
  )

  private val ballot = Predicate.Shape(Vector(TypeClass.Integer), Vector(4L), Vector(32L), -1L)

  val families: Vector[(String, Vector[Rule])] = Vector(
    "extShaderBallot" -> Vector(
      rule(
        "OpSubgroupBallotKHR",
        "IdResultType",
        ballot,
        "Result Type must be a 4 component vector of 32 bit integer types."
      ),
      rule("OpSubgroupBallotKHR", "Predicate", boolValue, "Predicate must be a Boolean type."),
      rule(
        "OpSubgroupFirstInvocationKHR",
        "IdResultType",
        scalar32,
        "Result Type must be a 32-bit integer type or a 32-bit float type scalar."
      ),
      rule(
        "OpSubgroupFirstInvocationKHR",
        "Value",
        Predicate.SameAsResult,
        "The type of Value must be the same as Result Type."
      ),
      rule(
        "OpSubgroupReadInvocationKHR",
        "IdResultType",
        scalar32,
        "Result Type must be a 32-bit integer type or a 32-bit float type scalar."
      ),
      rule(
        "OpSubgroupReadInvocationKHR",
        "Value",
        Predicate.SameAsResult,
        "The type of Value must be the same as Result Type."
      )
    )
  )
}
