package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass

object SPIRVRulesExtSubgroupVote {

  private val modifications = "Modifications to the SPIR-V Specification, Version 1.1"

  private def cite(opcode: String, quote: String): Citation =
    Citation.quoted(Document.SubgroupVote, modifications, opcode, quote)

  private def rule(opcode: String, operand: String, predicate: Predicate, quote: String): Rule =
    Rule(opcode, operand, predicate, cite(opcode, quote))

  private val boolType  = Predicate.TypeOf(Vector(TypeClass.Bool))
  private val boolValue = Predicate.ValueOf(Vector(TypeClass.Bool))

  private def vote(opcode: String): Vector[Rule] = Vector(
    rule(opcode, "IdResultType", boolType, "Result Type must be a Boolean type."),
    rule(opcode, "Predicate", boolValue, "Predicate must be a Boolean type.")
  )

  val families: Vector[(String, Vector[Rule])] = Vector(
    "extSubgroupVote" -> Vector("OpSubgroupAllKHR", "OpSubgroupAnyKHR", "OpSubgroupAllEqualKHR").flatMap(vote)
  )
}
