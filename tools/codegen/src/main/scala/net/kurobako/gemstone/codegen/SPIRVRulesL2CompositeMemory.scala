package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRelation
import net.kurobako.gemstone.codegen.SPIRVRules.TypeWalk

object SPIRVRulesL2CompositeMemory {

  private def core(section: String, instruction: String, quote: String): SPIRVRules.Citation =
    SPIRVRules.Citation.core(section, instruction, quote)

  private def untyped(instruction: String, quote: String, section: String = ""): SPIRVRules.Citation =
    SPIRVRules.Citation.untyped(section, instruction, quote)

  private val memory    = "3.3.8"
  private val composite = "3.3.12"

  private def same(position: Int): TypeRelation         = TypeRelation.SameAs(position)
  private def pointee(position: Int): TypeRelation      = TypeRelation.PointeeOf(position)
  private def pointsToSame(position: Int): TypeRelation = TypeRelation.PointsToSame(position)
  private def component(position: Int): TypeRelation    = TypeRelation.ComponentOf(position)
  private def pointeeType(position: Int): TypeRelation  = TypeRelation.SameAsPointeeOf(position)
  private def storageClass(position: Int): TypeRelation = TypeRelation.StorageClassIs(position)

  private def member(base: Int, pointee: Boolean, indexesFrom: Int): TypeWalk =
    TypeWalk.Member(base, pointee, indexesFrom, strict = true)

  private def pointerMember(base: Int, pointee: Boolean, indexesFrom: Int): TypeWalk =
    TypeWalk.PointerMember(base, pointee, indexesFrom)

  private def index(base: Int, pointee: Boolean, indexesFrom: Int): TypeWalk =
    TypeWalk.Index(base, pointee, indexesFrom, strict = true)

  private def chainIndex(base: Int, pointee: Boolean, indexesFrom: Int): TypeWalk =
    TypeWalk.Index(base, pointee, indexesFrom, strict = false)

  private def structureIndex(base: Int, pointee: Boolean, indexesFrom: Int): TypeWalk =
    TypeWalk.StructureIndex(base, pointee, indexesFrom)

  private val pointer = Predicate.ValueOf(Vector(TypeClass.Pointer))
  private val integer = Predicate.ValueOf(Vector(TypeClass.Integer))

  private def accessChain(opcode: String, indexesFrom: Int): Vector[Rule] = Vector(
    Rule(
      opcode,
      "IdResultType",
      Predicate.TypeOf(Vector(TypeClass.TypedPointer)),
      core(memory, "OpAccessChain", "Result Type must be an OpTypePointer"),
      ".Type"
    ),
    Rule(
      opcode,
      "IdResultType",
      Predicate.Relation(storageClass(2)),
      core(memory, "OpAccessChain", "Its Storage Class operand must be the same as the Storage Class of Base"),
      ".Storage"
    ),
    Rule(
      opcode,
      "IdResultType",
      Predicate.Walk(pointerMember(2, pointee = true, indexesFrom)),
      core(
        memory,
        "OpAccessChain",
        "Its Type operand must be the type reached by walking the Base\u2019s type hierarchy down to the last provided index in Indexes if Indexes is not empty"
      ),
      ".Walk"
    ),
    Rule(
      opcode,
      "Indexes",
      Predicate.Walk(structureIndex(2, pointee = true, indexesFrom)),
      core(
        memory,
        "OpAccessChain",
        "if indexing into a structure, must be an OpConstant whose value is in bounds for selecting a member"
      ),
      ".Structure"
    ),
    Rule(
      opcode,
      "Indexes",
      Predicate.Walk(chainIndex(2, pointee = true, indexesFrom)),
      core(
        memory,
        "OpAccessChain",
        "Once any non-composite type is reached, there must be no remaining (unused) indexes"
      ),
      ".Bounds"
    )
  )

  private def untypedAccessChain(opcode: String, cited: String, element: Boolean): Vector[Rule] = {
    val indexesFrom = if (element) 5 else 4
    Vector(
      Rule(
        opcode,
        "IdResultType",
        Predicate.TypeOf(Vector(TypeClass.UntypedPointer)),
        untyped(cited, "Result Type must be an OpTypeUntypedPointerKHR"),
        ".Type"
      ),
      Rule(
        opcode,
        "Base Type",
        if (element) Predicate.IsType else Predicate.TypeOf(Vector(TypeClass.NonPointer)),
        if (element) untyped(cited, "It must be a type-declaration instruction")
        else untyped(cited, "It must be a non-pointer type-declaration instruction"),
        ".Type"
      ),
      Rule(opcode, "Base", pointer, untyped(cited, "the type of Base must be a pointer type"), ".Type"),
      Rule(
        opcode,
        "IdResultType",
        Predicate.Relation(storageClass(3)),
        untyped(cited, "Its Storage Class operand must be the same Storage Class as Base"),
        ".Storage"
      ),
      Rule(
        opcode,
        "Indexes",
        Predicate.Walk(structureIndex(2, pointee = false, indexesFrom)),
        untyped(
          cited,
          if (element) "Has the same semantics as OpPtrAccessChain"
          else "Has the same semantics as OpAccessChain"
        ),
        ".Structure"
      ),
      Rule(
        opcode,
        "Indexes",
        Predicate.Walk(chainIndex(2, pointee = false, indexesFrom)),
        untyped(cited, "Indexes walk the type hierarchy of Base Type instead of Base"),
        ".Walk"
      )
    )
  }

  val families: Vector[(String, Vector[Rule])] = Vector(
    "l2Composite" -> Vector(
      Rule(
        "OpCompositeConstruct",
        "IdResultType",
        Predicate.TypeOf(Vector(TypeClass.Composite)),
        core(composite, "OpCompositeConstruct", "Result Type must be a composite type"),
        ".Type"
      ),
      Rule(
        "OpCompositeExtract",
        "IdResultType",
        Predicate.Walk(member(2, pointee = false, 3)),
        core(
          composite,
          "OpCompositeExtract",
          "Result Type must be the type of object selected by the last provided index"
        ),
        ".Walk"
      ),
      Rule(
        "OpCompositeExtract",
        "Indexes",
        Predicate.Walk(index(2, pointee = false, 3)),
        core(composite, "OpCompositeExtract", "All indexes must be in bounds"),
        ".Bounds"
      ),
      Rule(
        "OpCompositeInsert",
        "IdResultType",
        Predicate.Relation(same(3)),
        core(composite, "OpCompositeInsert", "Result Type must be the same type as Composite"),
        ".Same"
      ),
      Rule(
        "OpCompositeInsert",
        "Object",
        Predicate.Walk(member(3, pointee = false, 4)),
        core(
          composite,
          "OpCompositeInsert",
          "The type of the part selected to modify must match the type of Object"
        ),
        ".Selected"
      ),
      Rule(
        "OpCompositeInsert",
        "Indexes",
        Predicate.Walk(index(3, pointee = false, 4)),
        core(composite, "OpCompositeInsert", "All indexes must be in bounds"),
        ".Bounds"
      ),
      Rule(
        "OpVectorShuffle",
        "IdResultType",
        Predicate.TypeOf(Vector(TypeClass.Vector)),
        core(composite, "OpVectorShuffle", "Result Type must be an OpTypeVector"),
        ".Type"
      ),
      Rule(
        "OpVectorShuffle",
        "Vector 1",
        Predicate.Relation(component(0)),
        core(
          composite,
          "OpVectorShuffle",
          "Vector 1 and Vector 2 must both have vector types, with the same Component Type as Result Type"
        ),
        ".Component"
      ),
      Rule(
        "OpVectorShuffle",
        "Vector 2",
        Predicate.Relation(component(0)),
        core(
          composite,
          "OpVectorShuffle",
          "Vector 1 and Vector 2 must both have vector types, with the same Component Type as Result Type"
        ),
        ".Component"
      ),
      Rule(
        "OpVectorShuffle",
        "Components",
        Predicate.ComponentRange(2, 3),
        core(
          composite,
          "OpVectorShuffle",
          "All Component literals must either be FFFFFFFF or in [0, N - 1]"
        ),
        ".Range"
      ),
      Rule(
        "OpVectorShuffle",
        "IdResultType",
        Predicate.ComponentCount(resultType = 0, componentsFrom = 4),
        core(
          composite,
          "OpVectorShuffle",
          "The number of components in Result Type must be the same as the number of Component operands"
        ),
        ".Count"
      )
    ),
    "l2Memory" -> Vector(
      Rule(
        "OpLoad",
        "IdResultType",
        Predicate.FixedSize,
        core(
          memory,
          "OpLoad",
          "It must be a type with fixed size; i.e., it must not be, nor include, any OpTypeRuntimeArray types"
        ),
        ".Fixed"
      ),
      Rule(
        "OpLoad",
        "Pointer",
        Predicate.Relation(pointee(0)),
        core(memory, "OpLoad", "Its type must be an OpTypePointer whose Type operand is the same as Result Type"),
        ".Pointee"
      ),
      Rule(
        "OpStore",
        "Pointer",
        Predicate.Relation(pointee(1)),
        core(
          memory,
          "OpStore",
          "Its type must be an OpTypePointer whose Type operand is the same as the type of Object"
        ),
        ".Pointee"
      ),
      Rule(
        "OpCopyMemory",
        "Target",
        Predicate.Relation(pointsToSame(1)),
        core(
          memory,
          "OpCopyMemory",
          "Both operands must be non-void pointers and having the same <id> Type operand in their OpTypePointer type declaration"
        ),
        ".Pointee"
      ),
      Rule(
        "OpCopyMemory",
        "Target",
        Predicate.Relation(TypeRelation.OneTyped(1)),
        untyped(
          "",
          "Both operands must be pointers and at least one must be an OpTypePointer type",
          section = "Modifications to the SPIR-V Specification, Version 1.6"
        ),
        ".Typed"
      ),
      Rule(
        "OpCopyMemory",
        "Target",
        Predicate.PointeeFixedSize,
        core(
          memory,
          "OpCopyMemory",
          "The copied type must have a fixed size; i.e., it must not be, nor include, any OpTypeRuntimeArray types"
        ),
        ".Fixed"
      ),
      Rule(
        "OpCopyMemorySized",
        "Size",
        integer,
        core(memory, "OpCopyMemorySized", "It must have a scalar integer type"),
        ".Type"
      ),
      Rule(
        "OpCopyMemorySized",
        "Size",
        Predicate.CopySize,
        core(
          memory,
          "OpCopyMemorySized",
          "the constant value must not be 0. It is invalid for both the constant\u2019s type to have Signedness of 1 and to have the sign bit set"
        ),
        ".Constant"
      ),
      Rule(
        "OpVariable",
        "StorageClass",
        Predicate.Relation(storageClass(0)),
        core(memory, "OpVariable", "It must be the same as the Storage Class operand of the Result Type"),
        ".Storage"
      ),
      Rule(
        "OpVariable",
        "StorageClass",
        Predicate.EnumerantNot("StorageClass", Vector("Generic")),
        core(memory, "OpVariable", "It must not be Generic"),
        ".Generic"
      ),
      Rule(
        "OpVariable",
        "Initializer",
        Predicate.Relation(pointeeType(0)),
        core(
          memory,
          "OpVariable",
          "Initializer must have the same type as the type pointed to by Result Type"
        ),
        ".Type"
      )
    ),
    "l2AccessChain" ->
      (accessChain("OpAccessChain", 3) ++
        accessChain("OpInBoundsAccessChain", 3) ++
        accessChain("OpPtrAccessChain", 4) ++
        accessChain("OpInBoundsPtrAccessChain", 4)),
    "l2UntypedPointers" ->
      (Vector(
        Rule(
          "OpUntypedVariableKHR",
          "IdResultType",
          Predicate.TypeOf(Vector(TypeClass.UntypedPointer)),
          untyped("OpUntypedVariableKHR", "Result Type must be an OpTypeUntypedPointerKHR"),
          ".Type"
        ),
        Rule(
          "OpUntypedVariableKHR",
          "StorageClass",
          Predicate.Relation(storageClass(0)),
          untyped(
            "OpUntypedVariableKHR",
            "It must be the same storage class as the Storage Class operand of the Result Type"
          ),
          ".Storage"
        ),
        Rule(
          "OpUntypedVariableKHR",
          "StorageClass",
          Predicate.EnumerantNot("StorageClass", Vector("Generic")),
          untyped("OpUntypedVariableKHR", "It must not be Generic"),
          ".Generic"
        )
      ) ++ untypedAccessChain("OpUntypedAccessChainKHR", "OpUntypedAccessChainKHR", element = false)
        ++ untypedAccessChain("OpUntypedInBoundsAccessChainKHR", "OpUntypedAccessChainKHR", element = false)
        ++ untypedAccessChain("OpUntypedPtrAccessChainKHR", "OpUntypedPtrAccessChainKHR", element = true)
        ++ untypedAccessChain("OpUntypedInBoundsPtrAccessChainKHR", "OpUntypedPtrAccessChainKHR", element = true)
        ++ Vector(
          Rule(
            "OpUntypedPrefetchKHR",
            "Pointer Type",
            Predicate.Relation(TypeRelation.StorageClassIn(Vector("CrossWorkgroup"))),
            untyped(
              "OpUntypedPrefetchKHR",
              "The type of Pointer must be a pointer whose Storage Class is CrossWorkgroup"
            ),
            ".Storage"
          ),
          Rule(
            "OpUntypedPrefetchKHR",
            "Num Bytes",
            integer,
            untyped("OpUntypedPrefetchKHR", "Its type must be an integer scalar"),
            ".Type"
          )
        ) ++ Vector(
          Rule(
            "OpUntypedArrayLengthKHR",
            "IdResultType",
            Predicate.IntegerType(width = 32L, signedness = 0L),
            untyped("OpUntypedArrayLengthKHR", "Result Type must be an OpTypeInt with 32-bit Width and 0 Signedness"),
            ".Type"
          ),
          Rule(
            "OpUntypedArrayLengthKHR",
            "Pointer",
            pointer,
            untyped("OpUntypedArrayLengthKHR", "The type of Pointer must be a pointer type"),
            ".Type"
          ),
          Rule(
            "OpUntypedArrayLengthKHR",
            "Array member",
            Predicate.Walk(TypeWalk.LastMember(2)),
            untyped(
              "OpUntypedArrayLengthKHR",
              "Array member is an unsigned 32-bit integer index of the last member of Structure"
            ),
            ".Bounds"
          )
        ))
  )
}
