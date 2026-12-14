package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass

object SPIRVRulesTaskSequence {

  private def rule(opcode: String, operand: String, predicate: Predicate, quote: String): Rule =
    Rule(opcode, operand, predicate, Citation.quoted(Document.TaskSequence, "", "", quote))

  private val sequenceType = Predicate.ValueOf(Vector(TypeClass.Opaque("OpTypeTaskSequenceALTERA")))

  val families: Vector[(String, Vector[Rule])] = Vector(
    "taskSequences" -> Vector(
      rule(
        "OpTaskSequenceCreateALTERA",
        "IdResultType",
        Predicate.TypeOf(Vector(TypeClass.Opaque("OpTypeTaskSequenceALTERA"))),
        "Result Type must be OpTypeTaskSequenceALTERA."
      ),
      rule(
        "OpTaskSequenceCreateALTERA",
        "Function",
        Predicate.PairDeclares(Vector("OpFunction")),
        "Function is an OpFunction."
      ),
      rule("OpTaskSequenceAsyncALTERA", "Sequence", sequenceType, "Sequence must have type OpTypeTaskSequenceALTERA."),
      rule("OpTaskSequenceGetALTERA", "Sequence", sequenceType, "Sequence must have type OpTypeTaskSequenceALTERA."),
      rule(
        "OpTaskSequenceReleaseALTERA",
        "Sequence",
        sequenceType,
        "Sequence must have type OpTypeTaskSequenceALTERA."
      )
    )
  )
}
