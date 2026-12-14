package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass

object SPIRVRulesExtCooperativeVector {

  private val typeDeclarations = "3.42.6 Type-Declaration Instructions"
  private val memory           = "3.42.8 Memory Instructions"
  private val instructions     = "Modifications to the SPIR-V Specification, Version 1.6"

  private def cite(section: String, opcode: String, quote: String): Citation = {
    val anchor = if (opcode == "OpTypeVectorIdEXT") "OpTypeCooperativeVectorNV" else opcode
    Citation.quoted(Document.CooperativeVector, section, anchor, quote)
  }

  private def rule(opcode: String, operand: String, predicate: Predicate, citation: Citation): Rule =
    Rule(opcode, operand, predicate, citation)

  private val vectorType = TypeClass.Opaque("OpTypeVectorIdEXT")

  private val integer32Scalar =
    Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector(32L), -1L)

  private val constantInteger32Scalar =
    Predicate.All(Vector(Predicate.IsConstant, integer32Scalar))

  private def pointerToArray(storageClasses: Vector[String]): Predicate =
    Predicate.Pointer(storageClasses, Vector(TypeClass.Composite))

  private val loadStoreStorage = Vector("CrossWorkgroup", "Workgroup", "StorageBuffer", "PhysicalStorageBuffer")
  private val matrixStorage    = Vector("CrossWorkgroup", "StorageBuffer", "PhysicalStorageBuffer")

  private val loadPointerQuote =
    "Its type must be an OpTypePointer whose whose Type operand is an array type with a scalar or vector Element Type."
  private val matrixPointerQuote =
    "Its type must be an OpTypePointer whose Type operand is an array type with a scalar Element Type."

  val families: Vector[(String, Vector[Rule])] = Vector(
    "extCooperativeVector" -> Vector(
      rule(
        "OpTypeVectorIdEXT",
        "Component Type",
        Predicate.TypeOf(Vector(TypeClass.Integer, TypeClass.Floating)),
        cite(typeDeclarations, "OpTypeVectorIdEXT", "Component Type must be a scalar numerical type.")
      ),
      rule(
        "OpTypeVectorIdEXT",
        "Component Count",
        constantInteger32Scalar,
        cite(
          typeDeclarations,
          "OpTypeVectorIdEXT",
          "Component Count must be a constant instruction with scalar 32-bit integer type."
        )
      ),
      rule(
        "OpCooperativeVectorLoadNV",
        "IdResultType",
        Predicate.TypeOf(Vector(vectorType)),
        cite(
          memory,
          "OpCooperativeVectorLoadNV",
          "Result Type is the type of the loaded object. It must be a cooperative vector type."
        )
      ),
      rule(
        "OpCooperativeVectorLoadNV",
        "Pointer",
        pointerToArray(loadStoreStorage),
        cite(memory, "OpCooperativeVectorLoadNV", loadPointerQuote)
      ),
      rule(
        "OpCooperativeVectorStoreNV",
        "Pointer",
        pointerToArray(loadStoreStorage),
        cite(memory, "OpCooperativeVectorStoreNV", loadPointerQuote)
      ),
      rule(
        "OpCooperativeVectorStoreNV",
        "Object",
        Predicate.ValueOf(Vector(vectorType)),
        cite(memory, "OpCooperativeVectorStoreNV", "Its type must be an OpTypeCooperativeVectorNV.")
      ),
      rule(
        "OpCooperativeVectorMatrixMulAddNV",
        "IdResultType",
        Predicate.TypeOf(Vector(vectorType)),
        cite(instructions, "OpCooperativeVectorMatrixMulAddNV", "Result Type must be a cooperative vector type.")
      ),
      rule(
        "OpCooperativeVectorMatrixMulAddNV",
        "Input",
        Predicate.ValueOf(Vector(vectorType)),
        cite(instructions, "OpCooperativeVectorMatrixMulAddNV", "Input must be a cooperative vector.")
      ),
      rule(
        "OpCooperativeVectorMatrixMulAddNV",
        "Matrix",
        pointerToArray(matrixStorage),
        cite(instructions, "OpCooperativeVectorMatrixMulAddNV", matrixPointerQuote)
      ),
      rule(
        "OpCooperativeVectorMatrixMulNV",
        "IdResultType",
        Predicate.TypeOf(Vector(vectorType)),
        cite(instructions, "OpCooperativeVectorMatrixMulAddNV", "Result Type must be a cooperative vector type.")
      ),
      rule(
        "OpCooperativeVectorMatrixMulNV",
        "Input",
        Predicate.ValueOf(Vector(vectorType)),
        cite(instructions, "OpCooperativeVectorMatrixMulAddNV", "Input must be a cooperative vector.")
      ),
      rule(
        "OpCooperativeVectorOuterProductAccumulateNV",
        "A",
        Predicate.ValueOf(Vector(vectorType)),
        cite(
          instructions,
          "OpCooperativeVectorOuterProductAccumulateNV",
          "A and B must have cooperative vector types with the same Component Type."
        )
      ),
      rule(
        "OpCooperativeVectorOuterProductAccumulateNV",
        "B",
        Predicate.ValueOf(Vector(vectorType)),
        cite(
          instructions,
          "OpCooperativeVectorOuterProductAccumulateNV",
          "A and B must have cooperative vector types with the same Component Type."
        )
      ),
      rule(
        "OpCooperativeVectorReduceSumAccumulateNV",
        "V",
        Predicate.ValueOf(Vector(vectorType)),
        cite(instructions, "OpCooperativeVectorReduceSumAccumulateNV", "V must have a cooperative vector type.")
      )
    )
  )
}
