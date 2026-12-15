package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeAspect
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRef

object SPIRVRulesExtArithmeticFence {

  private def cite(quote: String): Citation =
    Citation.quoted(Document.ArithmeticFence, "", "", quote)

  val families: Vector[(String, Vector[Rule])] = Vector(
    "extArithmeticFence" -> Vector(
      Rule(
        "OpArithmeticFenceEXT",
        "Target",
        Predicate.Shape(Vector(TypeClass.Floating), Vector.empty[Long], Vector.empty[Long], -1L),
        cite("Target must be scalar or vector of floating-point type.")
      ),
      Rule(
        "OpArithmeticFenceEXT",
        "IdResultType",
        Predicate.Relates(TypeRef.Result, TypeRef.Operand("Target"), TypeAspect.Type, true),
        cite("Result Type must be the same as the return type of the Target instruction.")
      )
    )
  )
}
