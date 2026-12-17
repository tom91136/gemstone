package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass

object SPIRVRulesExtVariableLengthArray {

  private def rule(opcode: String, operand: String, predicate: Predicate, quote: String): Rule =
    Rule(opcode, operand, predicate, Citation.quoted(Document.IntelVariableLengthArray, "", "", quote))

  private val integerScalar =
    Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector.empty[Long], -1L)

  private val lengthQuote = "It must have a scalar integer type."

  val families: Vector[(String, Vector[Rule])] = Vector(
    "extVariableLengthArray" -> Vector(
      rule("OpVariableLengthArrayINTEL", "Length", integerScalar, lengthQuote),
      rule("OpUntypedVariableLengthArrayINTEL", "Length", integerScalar, lengthQuote),
      rule(
        "OpUntypedVariableLengthArrayINTEL",
        "Element Type",
        Predicate.Concrete,
        "ElementType must be a Concrete Type."
      ),
      rule(
        "OpRestoreMemoryINTEL",
        "Ptr",
        Predicate.Pointer(Vector("Function"), Vector.empty),
        "It must be a pointer type with Function storage class."
      )
    )
  )
}
