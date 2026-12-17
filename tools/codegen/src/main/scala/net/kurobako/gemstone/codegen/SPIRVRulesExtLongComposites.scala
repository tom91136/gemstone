package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.IdClass
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule

object SPIRVRulesExtLongComposites {

  private def rule(opcode: String, operand: String, predicate: Predicate, quote: String, name: String = ""): Rule =
    Rule(
      opcode,
      operand,
      predicate,
      Citation.quoted(Document.IntelLongComposites, "", "", quote),
      name = name
    )

  private val structMembers =
    "Member types follow the same rules as defined for Member types of OpTypeStruct."
  private val constantConstituents =
    "Constituents follow the same rules as defined for Constituents of OpConstantComposite instruction " +
      "and specify members of a structure, or elements of an array, or components of a vector, or columns of a matrix."
  private val specConstantConstituents =
    "Constituents follow the same rules as defined for Constituents of OpSpecConstantComposite instruction " +
      "and specify members of a structure, or elements of an array, or components of a vector, or columns of a matrix."

  val families: Vector[(String, Vector[Rule])] = Vector(
    "extLongComposites" -> Vector(
      rule(
        "OpTypeStructContinuedINTEL",
        "Member 0 type, member 1 type, ...",
        Predicate.IsType,
        structMembers,
        name = "OpTypeStructContinuedINTEL.MemberTypes"
      ),
      rule(
        "OpConstantCompositeContinuedINTEL",
        "Constituents",
        Predicate.IdClassOf(Vector(IdClass.Constant, IdClass.Undef)),
        constantConstituents
      ),
      rule(
        "OpSpecConstantCompositeContinuedINTEL",
        "Constituents",
        Predicate.IdClassOf(Vector(IdClass.SpecConstant, IdClass.Constant, IdClass.Undef)),
        specConstantConstituents
      ),
      rule(
        "OpCompositeConstructContinuedINTEL",
        "Constituents",
        Predicate.ContinuedConstituents,
        "Constituents follow the same rules as defined for Constituents of OpCompositeConstruct instruction " +
          "and specify members of a structure, or elements of an array, or components of a vector, or columns of a matrix."
      )
    )
  )
}
