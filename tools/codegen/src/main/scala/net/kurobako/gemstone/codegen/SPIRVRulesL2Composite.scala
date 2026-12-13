package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.ConstituentAspect
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeAspect
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRef
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRelation

object SPIRVRulesL2Composite {

  private val composite = "3.3.12"

  private def cite(opcode: String, quote: String): SPIRVRules.Citation =
    SPIRVRules.Citation.core(composite, opcode, quote)

  private val constructTypeQuote =
    "Result Type must be a composite type, whose top-level members/elements/components/columns have the same " +
      "type as the types of the operands, with one exception. The exception is that for constructing a vector, " +
      "the operands may also be vectors with the same component type as the Result Type component type."
  private val constructTotalQuote =
    "If constructing a vector, the total number of components in all the operands must equal the number of " +
      "components in Result Type."
  private val constructCountQuote =
    "There must be exactly one Constituent for each top-level member/element/component/column of the result, " +
      "with one exception."
  private val constructMinimumQuote = "If constructing a vector, there must be at least two Constituent operands."
  private val copyLogicalQuote      =
    "Result Type must not equal the type of Operand (see OpCopyObject), but Result Type must logically match the " +
      "Operand type."
  private val copyObjectQuote = "Result Type must equal Operand type. Result Type can be any type except OpTypeVoid."

  private def all(predicates: Predicate*): Predicate = Predicate.All(predicates.toVector)

  val families: Vector[(String, Vector[Rule])] = Vector(
    "l2CompositeOperands" -> Vector(
      Rule(
        "OpCompositeConstruct",
        "Constituents",
        Predicate.Constituents(ConstituentAspect.Type(vectorException = true)),
        cite("OpCompositeConstruct", constructTypeQuote),
        ".Type"
      ),
      Rule(
        "OpCompositeConstruct",
        "Constituents",
        Predicate.Constituents(ConstituentAspect.ComponentTotal),
        cite("OpCompositeConstruct", constructTotalQuote),
        ".Components"
      ),
      Rule(
        "OpCompositeConstruct",
        "Constituents",
        Predicate.Constituents(ConstituentAspect.Count(vectorException = true)),
        cite("OpCompositeConstruct", constructCountQuote),
        ".Count"
      ),
      Rule(
        "OpCompositeConstruct",
        "Constituents",
        Predicate.Constituents(ConstituentAspect.Minimum),
        cite("OpCompositeConstruct", constructMinimumQuote),
        ".Minimum"
      ),
      Rule(
        "OpCompositeExtract",
        "Composite",
        Predicate.ValueOf(Vector(TypeClass.Composite)),
        cite("OpCompositeExtract", "Extract a part of a composite object."),
        ".Type"
      ),
      Rule(
        "OpCompositeInsert",
        "Composite",
        Predicate.ValueOf(Vector(TypeClass.Composite)),
        cite("OpCompositeInsert", "Make a copy of a composite object, while modifying one part of it."),
        ".Type"
      ),
      Rule(
        "OpCopyObject",
        "IdResultType",
        Predicate.Not(Predicate.TypeOf(Vector(TypeClass.Void))),
        cite("OpCopyObject", copyObjectQuote),
        ".NotVoid"
      ),
      Rule(
        "OpCopyObject",
        "Operand",
        Predicate.Relates(TypeRef.Target, TypeRef.Result, TypeAspect.Type, equal = true),
        cite("OpCopyObject", copyObjectQuote),
        ".Same"
      ),
      Rule(
        "OpCopyLogical",
        "IdResultType",
        Predicate.Relates(TypeRef.Result, TypeRef.Operand("Operand"), TypeAspect.Type, equal = false),
        cite("OpCopyLogical", copyLogicalQuote),
        ".NotSame"
      ),
      Rule(
        "OpCopyLogical",
        "Operand",
        Predicate.Relates(TypeRef.Target, TypeRef.Result, TypeAspect.Logical, equal = true),
        cite("OpCopyLogical", copyLogicalQuote),
        ".Logical"
      ),
      Rule(
        "OpVectorExtractDynamic",
        "IdResultType",
        Predicate.TypeOf(Vector(TypeClass.Scalar)),
        cite("OpVectorExtractDynamic", "Result Type must be a scalar type."),
        ".Type"
      ),
      Rule(
        "OpVectorInsertDynamic",
        "IdResultType",
        Predicate.TypeOf(Vector(TypeClass.Vector)),
        cite("OpVectorInsertDynamic", "Result Type must be an OpTypeVector."),
        ".Type"
      ),
      Rule(
        "OpVectorInsertDynamic",
        "Vector",
        Predicate.Relates(TypeRef.Target, TypeRef.Result, TypeAspect.Type, equal = true),
        cite(
          "OpVectorInsertDynamic",
          "Vector must have the same type as Result Type and is the vector that the non-written components are " +
            "copied from."
        ),
        ".Same"
      ),
      Rule(
        "OpVectorInsertDynamic",
        "Component",
        Predicate.Relates(TypeRef.Target, TypeRef.ResultComponent, TypeAspect.Type, equal = true),
        cite(
          "OpVectorInsertDynamic",
          "Component is the value supplied for the component selected by Index. It must have the same type as the " +
            "type of components in Result Type."
        ),
        ".Component"
      ),
      Rule(
        "OpVectorInsertDynamic",
        "Index",
        Predicate.ValueOf(Vector(TypeClass.Integer)),
        cite("OpVectorInsertDynamic", "Index must be a scalar integer."),
        ".Type"
      )
    )
  )
}
