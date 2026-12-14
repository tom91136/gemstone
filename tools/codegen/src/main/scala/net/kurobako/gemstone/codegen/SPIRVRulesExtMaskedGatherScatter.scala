package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeAspect
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRef

object SPIRVRulesExtMaskedGatherScatter {


  private def cite(opcode: String, quote: String): Citation =
    Citation.quoted(Document.MaskedGatherScatter, "", opcode, quote)

  private def rule(opcode: String, operand: String, predicate: Predicate, quote: String): Rule =
    Rule(opcode, operand, predicate, cite(opcode, quote))

  private def all(predicates: Predicate*): Predicate = Predicate.All(predicates.toVector)

  private val pointerVector = Predicate.ValueOf(Vector(TypeClass.VectorOf(TypeClass.Pointer)))
  private val boolVector    = Predicate.ValueOf(Vector(TypeClass.VectorOf(TypeClass.Bool)))

  private val sameComponentsAsResult =
    Predicate.Relates(TypeRef.Target, TypeRef.Result, TypeAspect.ComponentCount, true)

  val families: Vector[(String, Vector[Rule])] = Vector(
    "extMaskedGatherScatter" -> Vector(
      rule(
        "OpMaskedGatherINTEL",
        "PtrVector",
        pointerVector,
        "PtrVector is a vector with physical pointer type Component Type, containing addresses from where the instruction reads."
      ),
      rule(
        "OpMaskedGatherINTEL",
        "Mask",
        all(boolVector, sameComponentsAsResult),
        "Mask is a vector of boolean values with the same number of elements as the Result Type."
      ),
      rule(
        "OpMaskedGatherINTEL",
        "FillEmpty",
        Predicate.Relates(TypeRef.Target, TypeRef.ResultComponent, TypeAspect.Type, true),
        "FillEmpty is used to fill the masked-off lanes of the result. It must be of the same type as the Component Type of Result Type."
      ),
      rule(
        "OpMaskedScatterINTEL",
        "PtrVector",
        pointerVector,
        "PtrVector is a vector with physical pointer type Component Type, containing addresses where the instruction stores the scattered values."
      ),
      rule(
        "OpMaskedScatterINTEL",
        "InputVector",
        Predicate.ValueOf(Vector(TypeClass.Vector)),
        "InputVector is a vector of values to scatter."
      ),
      rule(
        "OpMaskedScatterINTEL",
        "Mask",
        all(
          boolVector,
          Predicate.Relates(TypeRef.Target, TypeRef.Operand("InputVector"), TypeAspect.ComponentCount, true)
        ),
        "Mask is a vector of boolean values with the same number of elements as the InputVector."
      )
    )
  )
}
