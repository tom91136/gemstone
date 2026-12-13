package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass

object SPIRVRulesCoreTypes {

  private val typeDeclarations = "3.3.6 Type-Declaration Instructions"

  private def cite(opcode: String, quote: String): Citation =
    Citation.core(typeDeclarations, opcode, quote)

  private def all(predicates: Predicate*): Predicate = Predicate.All(predicates.toVector)

  val families: Vector[(String, Vector[Rule])] = Vector(
    "coreTypeDeclarations" -> Vector(
      Rule(
        "OpTypeArray",
        "Length",
        all(
          Predicate.Declares(Vector("OpConstant", "OpSpecConstant", "OpSpecConstantOp")),
          Predicate.ValueOf(Vector(TypeClass.Integer))
        ),
        cite(
          "OpTypeArray",
          "Length must come from a constant instruction of an integer-type scalar whose value is at least 1."
        )
      ),
      Rule(
        "OpTypeFunction",
        "Parameter 0 Type, Parameter 1 Type, ...",
        all(Predicate.IsType, Predicate.Not(Predicate.TypeOf(Vector(TypeClass.Void)))),
        cite("OpTypeFunction", "It must not be OpTypeVoid"),
        name = "OpTypeFunction.ParameterType"
      ),
      Rule(
        "OpTypeForwardPointer",
        "Pointer Type",
        Predicate.Pointer(Vector.empty, Vector(TypeClass.Composite)),
        cite(
          "OpTypeForwardPointer",
          "Pointer Type is a forward reference to the result of an OpTypePointer."
        )
      ),
      Rule(
        "OpTypeForwardPointer",
        "Pointer Type",
        Predicate.Relation(SPIRVRules.TypeRelation.StorageClassIs(1)),
        cite(
          "OpTypePointer",
          "If there was a forward reference to this type from an OpTypeForwardPointer, the Storage Class of that instruction must equal the Storage Class of this instruction."
        ),
        detail = ".StorageClass"
      )
    )
  )
}
