package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass

object SPIRVRulesExtRawAccessChains {

  private def rule(opcode: String, operand: String, predicate: Predicate, quote: String): Rule =
    Rule(opcode, operand, predicate, Citation.quoted(Document.RawAccessChainsNV, "Instructions", opcode, quote))

  private def all(predicates: Predicate*): Predicate = Predicate.All(predicates.toVector)

  private val integerScalar =
    Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector.empty[Long], -1L)

  private val integer32Scalar =
    Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector(32L), -1L)

  private val integer32Quote =
    "Index and Offset must be a scalar integer type with a 32-bit width."

  val families: Vector[(String, Vector[Rule])] = Vector(
    "extRawAccessChains" -> Vector(
      rule(
        "OpRawAccessChainNV",
        "Base",
        Predicate.Pointer(Vector("StorageBuffer", "PhysicalStorageBuffer", "Uniform"), Vector.empty),
        "The storage class must be StorageBuffer, PhysicalStorageBuffer, or Uniform."
      ),
      rule(
        "OpRawAccessChainNV",
        "Byte stride",
        all(Predicate.IsConstant, integerScalar),
        "Stride must be a scalar OpConstant of integer type."
      ),
      rule("OpRawAccessChainNV", "Element index", integer32Scalar, integer32Quote),
      rule("OpRawAccessChainNV", "Byte offset", integer32Scalar, integer32Quote),
      Rule(
        "OpRawAccessChainNV",
        "RawAccessChainOperands",
        Predicate.MaskImpliesNot(2L, 1L),
        Citation.quoted(Document.RawAccessChainsNV, "", "", "Must not be used with RobustnessPerComponentNV.")
      )
    )
  )
}
