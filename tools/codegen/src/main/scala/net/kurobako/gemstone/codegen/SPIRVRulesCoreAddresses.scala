package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeAspect
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRef

object SPIRVRulesCoreAddresses {

  private val memory        = "3.3.8 Memory Instructions"
  private val miscellaneous = "3.3.1 Miscellaneous Instructions"

  private def cite(opcode: String, quote: String): Citation =
    Citation.core(memory, opcode, quote)

  private def all(predicates: Predicate*): Predicate = Predicate.All(predicates.toVector)

  private val pointer = Predicate.ValueOf(Vector(TypeClass.Pointer))

  private val samePointerTypeQuote =
    "The types of Operand 1 and Operand 2 must be OpTypePointer of exactly the same type"

  val families: Vector[(String, Vector[Rule])] = Vector(
    "coreAddresses" -> Vector(
      Rule(
        "OpPtrDiff",
        "Operand 1",
        all(pointer, Predicate.Relates(TypeRef.Target, TypeRef.Operand("Operand 2"), TypeAspect.Type, true)),
        cite("OpPtrDiff", samePointerTypeQuote)
      ),
      Rule(
        "OpPtrDiff",
        "Operand 2",
        all(pointer, Predicate.Relates(TypeRef.Target, TypeRef.Operand("Operand 1"), TypeAspect.Type, true)),
        cite("OpPtrDiff", samePointerTypeQuote)
      ),
      Rule(
        "OpSizeOf",
        "Pointer",
        Predicate.ValueOf(Vector(TypeClass.Pointer)),
        Citation.core(miscellaneous, "OpSizeOf", "Pointer must point to a concrete type.")
      ),
      Rule(
        "OpInBoundsPtrAccessChain",
        "Element",
        Predicate.ValueOf(Vector(TypeClass.Integer)),
        cite(
          "OpPtrAccessChain",
          "Element is treated as a signed count of elements E, relative to the original Base element B"
        )
      ),
      Rule(
        "OpPtrDiff",
        "IdResultType",
        Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector.empty[Long], -1L),
        cite("OpPtrDiff", "Result Type must be an integer type scalar.")
      ),
      Rule(
        "OpInBoundsPtrAccessChain",
        "Base",
        Predicate.AnyOf(
          Vector(
            pointer,
            Predicate.All(
              Vector(
                Predicate.HasCapability("MaskedGatherScatterINTEL"),
                Predicate.ValueOf(Vector(TypeClass.VectorOf(TypeClass.Pointer)))
              )
            )
          )
        ),
        Citation.WithException(
          cite("OpAccessChain", "Base must be a pointer."),
          Citation.quoted(
            Document.MaskedGatherScatter,
            "",
            "",
            "Allow vector of physical pointer type to be used by OpVariable, OpAccessChain, OpInBoundsAccessChain, OpPtrAccessChain, OpInBoundsPtrAccessChain, OpPtrEqual, OpPtrNotEqual and OpPtrDiff instructions."
          )
        )
      ),
      Rule(
        "OpInBoundsPtrAccessChain",
        "Indexes",
        Predicate.ValueOf(Vector(TypeClass.Integer)),
        cite("OpAccessChain", "Each index in Indexes must have a scalar integer type")
      )
    )
  )
}
