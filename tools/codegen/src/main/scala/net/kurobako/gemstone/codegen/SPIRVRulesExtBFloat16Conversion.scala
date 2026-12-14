package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeAspect
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRef

object SPIRVRulesExtBFloat16Conversion {

  private def cite(opcode: String, quote: String): Citation = {
    val anchor = opcode match {
      case "OpConvertFToBF16INTEL" => "OpConvertFToBF16"
      case "OpConvertBF16ToFINTEL" => "OpConvertBF16ToF"
      case other                    => other
    }
    Citation.quoted(Document.BFloat16Conversion, "", anchor, quote)
  }

  private def rule(opcode: String, operand: String, predicate: Predicate, quote: String): Rule =
    Rule(opcode, operand, predicate, cite(opcode, quote))

  private def all(predicates: Predicate*): Predicate = Predicate.All(predicates.toVector)

  private val sameComponentsAsResult =
    Predicate.Relates(TypeRef.Target, TypeRef.Result, TypeAspect.ComponentCount, true)

  private val integer16 =
    Predicate.Shape(Vector(TypeClass.Integer), Vector.empty[Long], Vector(16L), -1L)

  private val floating32 =
    Predicate.Shape(Vector(TypeClass.Floating), Vector.empty[Long], Vector(32L), -1L)

  val families: Vector[(String, Vector[Rule])] = Vector(
    "extBFloat16Conversion" -> Vector(
      rule(
        "OpConvertFToBF16INTEL",
        "IdResultType",
        integer16,
        "Result Type must be a scalar or vector of integer type. The component width must be 16 bits."
      ),
      rule(
        "OpConvertFToBF16INTEL",
        "Float Value",
        all(floating32, sameComponentsAsResult),
        "Float Value must be a scalar or vector of floating-point type. It must have the same number of components as Result Type. The component width must be 32 bits."
      ),
      rule(
        "OpConvertBF16ToFINTEL",
        "IdResultType",
        floating32,
        "Result Type must be a scalar or vector of floating-point type. The component width must be 32 bits."
      ),
      rule(
        "OpConvertBF16ToFINTEL",
        "BFloat16 Value",
        all(integer16, sameComponentsAsResult),
        "BFloat16 Value must be a scalar or vector of integer type, which is interpreted as a bfloat16. The type must have the same number of components as Result Type. The component width must be 16 bits."
      )
    )
  )
}
