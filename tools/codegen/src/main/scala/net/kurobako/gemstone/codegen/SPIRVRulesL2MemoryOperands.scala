package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.IdClass
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeAspect
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRef
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRelation

object SPIRVRulesL2MemoryOperands {

  private val memory = "3.3.8"

  private def core(opcode: String, quote: String): SPIRVRules.Citation =
    SPIRVRules.Citation.core(memory, opcode, quote)

  private def untyped(opcode: String, quote: String): SPIRVRules.Citation =
    SPIRVRules.Citation.untyped("Modifications to the SPIR-V Specification, Version 1.6", opcode, quote)

  private def untypedSection(quote: String): SPIRVRules.Citation =
    SPIRVRules.Citation.untyped("Modifications to the SPIR-V Specification, Version 1.6", "", quote)

  private def all(predicates: Predicate*): Predicate = Predicate.All(predicates.toVector)

  private val copyMaskQuote =
    "If two masks are present, the first applies to Target and must not include MakePointerVisible, and the " +
      "second applies to Source and must not include MakePointerAvailable."
  private val oneMaskQuote   = "Before version 1.4, at most one memory operands mask can be provided."
  private val copySizedQuote =
    "Copy from the memory pointed to by Source to the memory pointed to by Target."
  private val initializerClassQuote =
    "Initializer must be an <id> from a constant instruction or a global (module scope) OpVariable instruction."
  private val pointerCompareQuote = "Result Type must be a Boolean type scalar."
  private val storageQuote        =
    "The Storage Class operand of the type of both Operand 1 and Operand 2 must match."
  private val pointerTypeQuote =
    "If the types of Operand 1 and Operand 2 are OpTypePointer, they must be the same type."
  private val dataTypeQuote         = "It is the type of the object in memory."
  private val dataTypeRequiredQuote =
    "Data Type must be specified if Storage Class is Function, Private, or Workgroup."
  private val untypedInitializerQuote =
    "Initializer must be an <id> from a constant instruction or a global (module scope) variable."
  private val untypedInitializerTypeQuote = "Initializer must have the same type as Data Type."
  private val rwQuote                     = "The value must be either 0 (for read) or 1 (for write)."
  private val localityQuote               =
    "The value must be between 0 (for no locality) and 3 (for extreme locality) inclusive."
  private val cacheTypeQuote = "The value must be either 0 (for instruction cache) or 1 (for data cache)."
  private val allOrNoneQuote = "Either all optional operands must be specified or none must be specified."

  private val pointerValue = Predicate.ValueOf(Vector(TypeClass.Pointer))
  private val integerValue = Predicate.ValueOf(Vector(TypeClass.Integer))

  private def copyMasks(opcode: String, first: Int, second: Int): Vector[Rule] = Vector(
    Rule(
      opcode,
      "MemoryAccess#0",
      Predicate.Implies(Predicate.Present(second), Predicate.MaskExcludes("MakePointerVisible")),
      core(opcode, copyMaskQuote),
      name = s"$opcode.MemoryOperands.TargetMask"
    ),
    Rule(
      opcode,
      "MemoryAccess#1",
      Predicate.MaskExcludes("MakePointerAvailable"),
      core(opcode, copyMaskQuote),
      name = s"$opcode.MemoryOperands.SourceMask"
    ),
    Rule(
      opcode,
      "MemoryAccess#0",
      Predicate.Implies(Predicate.Not(Predicate.VersionAtLeast(1, 4)), Predicate.Not(Predicate.Present(second))),
      core(opcode, oneMaskQuote),
      name = s"$opcode.MemoryOperands.Version"
    )
  )

  private def pointerComparison(opcode: String): Vector[Rule] = Vector(
    Rule(
      opcode,
      "IdResultType",
      Predicate.TypeOf(Vector(TypeClass.Bool)),
      core(opcode, pointerCompareQuote),
      ".Type"
    ),
    Rule(
      opcode,
      "Operand 1",
      Predicate.Relation(TypeRelation.StorageClassIs(3)),
      untypedSection(storageQuote),
      ".Storage"
    ),
    Rule(
      opcode,
      "Operand 1",
      Predicate.Relation(TypeRelation.SamePointerType(3)),
      untypedSection(pointerTypeQuote),
      ".Type"
    ),
    Rule(
      opcode,
      "Operand 2",
      Predicate.Relation(TypeRelation.StorageClassIs(2)),
      untypedSection(storageQuote),
      ".Storage"
    ),
    Rule(
      opcode,
      "Operand 2",
      Predicate.Relation(TypeRelation.SamePointerType(2)),
      untypedSection(pointerTypeQuote),
      ".Type"
    )
  )

  private def optionalValue(opcode: String, operand: String, values: Vector[Long], quote: String): Rule =
    Rule(
      opcode,
      operand,
      all(integerValue, Predicate.ConstantInteger, Predicate.ConstantValueIn(values)),
      untyped(opcode, quote),
      ".Value"
    )

  val families: Vector[(String, Vector[Rule])] = Vector(
    "l2MemoryOperands" -> (
      Vector(
        Rule(
          "OpStore",
          "Object",
          Predicate.Relation(TypeRelation.SameAsPointeeOf(0)),
          core("OpStore", "Its type must be an OpTypePointer whose Type operand is the same as the type of Object."),
          ".Pointee"
        ),
        Rule(
          "OpVariable",
          "Initializer",
          Predicate.IdClassOf(Vector(IdClass.Constant, IdClass.SpecConstant, IdClass.GlobalVariable)),
          core("OpVariable", initializerClassQuote),
          ".Class"
        ),
        Rule("OpCopyMemorySized", "Target", pointerValue, core("OpCopyMemorySized", copySizedQuote), ".Pointer"),
        Rule("OpCopyMemorySized", "Source", pointerValue, core("OpCopyMemorySized", copySizedQuote), ".Pointer"),
        Rule(
          "OpUntypedVariableKHR",
          "Data Type",
          Predicate.IsType,
          untyped("OpUntypedVariableKHR", dataTypeQuote),
          ".Type"
        ),
        Rule(
          "OpUntypedVariableKHR",
          "StorageClass",
          Predicate.Implies(
            Predicate.StorageClassIs(Vector("Function", "Private", "Workgroup")),
            Predicate.Present(3)
          ),
          untyped("OpUntypedVariableKHR", dataTypeRequiredQuote),
          ".DataType"
        ),
        Rule(
          "OpUntypedVariableKHR",
          "Initializer",
          Predicate.Relates(TypeRef.Target, TypeRef.Operand("Data Type"), TypeAspect.Type, equal = true),
          untyped("OpUntypedVariableKHR", untypedInitializerTypeQuote),
          ".Type"
        ),
        Rule(
          "OpUntypedVariableKHR",
          "Initializer",
          Predicate.IdClassOf(Vector(IdClass.Constant, IdClass.SpecConstant, IdClass.GlobalVariable)),
          untyped("OpUntypedVariableKHR", untypedInitializerQuote),
          ".Class"
        ),
        optionalValue("OpUntypedPrefetchKHR", "RW", Vector(0L, 1L), rwQuote),
        optionalValue("OpUntypedPrefetchKHR", "Locality", Vector(0L, 1L, 2L, 3L), localityQuote),
        optionalValue("OpUntypedPrefetchKHR", "Cache Type", Vector(0L, 1L), cacheTypeQuote),
        Rule(
          "OpUntypedPrefetchKHR",
          "RW",
          Predicate.Present(4),
          untyped("OpUntypedPrefetchKHR", allOrNoneQuote),
          ".All"
        )
      ) ++ copyMasks("OpCopyMemory", 2, 3) ++ copyMasks("OpCopyMemorySized", 3, 4)
        ++ pointerComparison("OpPtrEqual") ++ pointerComparison("OpPtrNotEqual")
    )
  )
}
