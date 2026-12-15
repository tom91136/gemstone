package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass

object SPIRVRulesExtTensorFloat32 {

  private def cite(quote: String): Citation =
    Citation.quoted(Document.TensorFloat32, "", "OpRoundFToTF32", quote)

  private val floating32 =
    Predicate.Shape(Vector(TypeClass.Floating), Vector.empty[Long], Vector(32L), -1L)

  val families: Vector[(String, Vector[Rule])] = Vector(
    "extTensorFloat32" -> Vector(
      Rule(
        "OpRoundFToTF32INTEL",
        "IdResultType",
        floating32,
        cite("Result Type must be a scalar or vector of 32-bit floating-point type.")
      ),
      Rule(
        "OpRoundFToTF32INTEL",
        "Float Value",
        Predicate.SameAsResult,
        cite("Float Value must have the same type as Result Type.")
      )
    )
  )
}
