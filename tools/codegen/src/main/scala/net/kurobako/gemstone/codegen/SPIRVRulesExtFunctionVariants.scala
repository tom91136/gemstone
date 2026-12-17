package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.IdClass
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass

object SPIRVRulesExtFunctionVariants {

  private def rule(opcode: String, operand: String, predicate: Predicate, quote: String): Rule =
    Rule(opcode, operand, predicate, Citation.quoted(Document.IntelFunctionVariants, "", "", quote))

  private def all(predicates: Predicate*): Predicate = Predicate.All(predicates.toVector)

  private val booleanSpecConstant =
    all(
      Predicate.IdClassOf(Vector(IdClass.SpecConstant)),
      Predicate.Shape(Vector(TypeClass.Bool), Vector(1L), Vector.empty[Long], -1L)
    )

  private val conditionQuote =
    "must be the result of a specialization constant of scalar Boolean type."
  private val entryPointQuote = "The rest of the operands matches OpEntryPoint."

  private def condition(opcode: String, operand: String): Rule =
    rule(opcode, operand, booleanSpecConstant, conditionQuote)

  val families: Vector[(String, Vector[Rule])] = Vector(
    "extFunctionVariants" -> Vector(
      condition("OpConditionalExtensionINTEL", "Condition"),
      condition("OpConditionalEntryPointINTEL", "Condition"),
      condition("OpConditionalCapabilityINTEL", "Condition"),
      rule(
        "OpConditionalEntryPointINTEL",
        "Entry Point",
        Predicate.Declares(Vector("OpFunction")),
        entryPointQuote
      ),
      rule(
        "OpConditionalEntryPointINTEL",
        "Interface",
        all(
          Predicate.Declares(Vector("OpVariable", "OpUntypedVariableKHR")),
          Predicate.Not(Predicate.PointerStorageClass(Vector("Function")))
        ),
        entryPointQuote
      ),
      rule(
        "OpConditionalCopyObjectINTEL",
        "Condition 0, Operand 0, +\nCondition 1, Operand 1, +\n...",
        Predicate.PairTypeMatchesResult(pairsFrom = 2),
        "The types of all Operand X operands must match the Result Type."
      )
    )
  )
}
