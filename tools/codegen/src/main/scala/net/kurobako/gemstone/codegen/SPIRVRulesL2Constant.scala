package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.ConstituentAspect
import net.kurobako.gemstone.codegen.SPIRVRules.IdClass
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule

object SPIRVRulesL2Constant {

  private val constantCreation = "3.3.7"

  private def cite(opcode: String, quote: String): SPIRVRules.Citation =
    SPIRVRules.Citation.core(constantCreation, opcode, quote)

  private val compositeTypeQuote =
    "Result Type must be a composite type, whose top-level members/elements/components/columns have the same " +
      "type as the types of the Constituents."
  private val compositeCountQuote =
    "There must be exactly one Constituent for each top-level member/element/component/column of the result."
  private val constantClassQuote =
    "The Constituents must all be <id>s of non-specialization constant-instruction declarations or an OpUndef."
  private val specConstantClassQuote =
    "The Constituents must be the <id> of other specialization constants, constant declarations, or an OpUndef."

  private def compositeRules(opcode: String, classes: Vector[IdClass], classQuote: String): Vector[Rule] = Vector(
    Rule(
      opcode,
      "Constituents",
      Predicate.Constituents(ConstituentAspect.Type(vectorException = false)),
      cite(opcode, compositeTypeQuote),
      ".Type"
    ),
    Rule(
      opcode,
      "Constituents",
      Predicate.Constituents(ConstituentAspect.Count(vectorException = false)),
      cite(opcode, compositeCountQuote),
      ".Count"
    ),
    Rule(opcode, "Constituents", Predicate.IdClassOf(classes), cite(opcode, classQuote), ".Class")
  )

  val families: Vector[(String, Vector[Rule])] = Vector(
    "l2ConstantComposite" ->
      (compositeRules(
        "OpConstantComposite",
        Vector(IdClass.Constant, IdClass.Undef),
        constantClassQuote
      ) ++ compositeRules(
        "OpSpecConstantComposite",
        Vector(IdClass.SpecConstant, IdClass.Constant, IdClass.Undef),
        specConstantClassQuote
      ))
  )
}
