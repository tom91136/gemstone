package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.IdClass
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeCheck
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRef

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
    Predicate.All(Vector(Predicate.IdClassOf(Vector(IdClass.Constant, IdClass.SpecConstant)), integer32Scalar))

  private def pointerToArray(storageClasses: Vector[String]): Predicate =
    Predicate.Pointer(storageClasses, Vector(TypeClass.Composite))

  private val loadStoreStorage = Vector("CrossWorkgroup", "Workgroup", "StorageBuffer", "PhysicalStorageBuffer")
  private val matrixStorage    = Vector("CrossWorkgroup", "StorageBuffer", "PhysicalStorageBuffer")

  private val loadPointerQuote =
    "Its type must be an OpTypePointer whose whose Type operand is an array type with a scalar or vector Element Type."
  private val matrixPointerQuote =
    "Its type must be an OpTypePointer whose Type operand is an array type with a scalar Element Type."

  private val int32 =
    Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector(32L), -1L)
  private val constantInt32 =
    Predicate.All(Vector(Predicate.IsConstant, int32))
  private val booleanScalar =
    Predicate.Shape(Vector(TypeClass.Bool), Vector(1L), Vector.empty[Long], -1L)

  private val interpretationsQuote =
    "InputInterpretation, MatrixInterpretation, BiasInterpretation, M, and K must be 32-bit integers."
  private val offsetQuote       = "must be a 32 bit integer."
  private val memoryLayoutQuote =
    "It must come from a 32-bit integer constant instruction"
  private val transposeQuote = "Transpose must have a scalar boolean type."

  private def memory(
      opcode: String,
      operand: String,
      predicate: Predicate,
      quote: String
  ): Rule =
    rule(opcode, operand, predicate, cite(memory, opcode, quote))

  private def instruction(
      opcode: String,
      operand: String,
      predicate: Predicate,
      quote: String,
      cited: String = ""
  ): Rule =
    rule(
      opcode,
      operand,
      predicate,
      cite(instructions, if (cited.isEmpty) opcode else cited, quote)
    )

  private def reinterpreted(opcode: String, cited: String): Vector[Rule] =
    Vector(
      instruction(opcode, "InputInterpretation", constantInt32, interpretationsQuote, cited),
      instruction(opcode, "MatrixInterpretation", constantInt32, interpretationsQuote, cited),
      instruction(opcode, "M", constantInt32, interpretationsQuote, cited),
      instruction(opcode, "K", constantInt32, interpretationsQuote, cited),
      instruction(opcode, "MemoryLayout", constantInt32, memoryLayoutQuote, cited),
      instruction(opcode, "Transpose", booleanScalar, transposeQuote, cited)
    )

  private val integerShape = TypeCheck.Shape(Vector(TypeClass.Integer), Vector.empty[Long], Vector.empty[Long])

  private val inputSignedQuote =
    "If Input is an integer type, then its components are treated as signed if the MatrixBSignedComponents " +
      "Cooperative Matrix Operand is present and are treated as unsigned otherwise."

  val families: Vector[(String, Vector[Rule])] = Vector(
    "extCooperativeVector" ->
      (Vector(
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
        ),
        memory("OpCooperativeVectorLoadNV", "Offset", int32, "Offset must be a 32-bit integer."),
        rule(
          "OpCooperativeVectorLoadNV",
          "MemoryAccess",
          Predicate.MaskExcludes("MakePointerAvailable"),
          Citation.quoted(
            Document.CooperativeVector,
            "3.26 Memory Operands",
            "",
            "Not valid with OpLoad or OpCooperativeVectorLoadNV"
          )
        ),
        memory("OpCooperativeVectorStoreNV", "Offset", int32, "Offset must be a 32-bit integer."),
        rule(
          "OpCooperativeVectorStoreNV",
          "MemoryAccess",
          Predicate.MaskExcludes("MakePointerVisible"),
          Citation.quoted(
            Document.CooperativeVector,
            "3.26 Memory Operands",
            "",
            "Not valid with OpStore or OpCooperativeVectorStoreNV"
          )
        )
      ) ++ reinterpreted("OpCooperativeVectorMatrixMulAddNV", "") ++
        reinterpreted("OpCooperativeVectorMatrixMulNV", "OpCooperativeVectorMatrixMulAddNV") ++
        Vector(
          instruction(
            "OpCooperativeVectorMatrixMulAddNV",
            "MatrixOffset",
            int32,
            "MatrixOffset must be a 32 bit integer."
          ),
          instruction(
            "OpCooperativeVectorMatrixMulAddNV",
            "Bias",
            pointerToArray(matrixStorage),
            matrixPointerQuote
          ),
          instruction(
            "OpCooperativeVectorMatrixMulAddNV",
            "BiasOffset",
            int32,
            "BiasOffset must be a 32 bit integer."
          ),
          instruction(
            "OpCooperativeVectorMatrixMulAddNV",
            "BiasInterpretation",
            constantInt32,
            interpretationsQuote
          ),
          instruction(
            "OpCooperativeVectorMatrixMulNV",
            "Matrix",
            pointerToArray(matrixStorage),
            matrixPointerQuote,
            "OpCooperativeVectorMatrixMulAddNV"
          ),
          instruction(
            "OpCooperativeVectorMatrixMulNV",
            "MatrixOffset",
            int32,
            "MatrixOffset must be a 32 bit integer.",
            "OpCooperativeVectorMatrixMulAddNV"
          ),
          instruction(
            "OpCooperativeVectorOuterProductAccumulateNV",
            "Pointer",
            pointerToArray(loadStoreStorage),
            "Its type must be an OpTypePointer whose Type is an array type with a scalar of vector Element Type. The storage class of Pointer must be Workgroup, CrossWorkgroup, StorageBuffer or PhysicalStorageBuffer."
          ),
          instruction("OpCooperativeVectorOuterProductAccumulateNV", "Offset", int32, offsetQuote),
          instruction(
            "OpCooperativeVectorOuterProductAccumulateNV",
            "MemoryLayout",
            constantInt32,
            memoryLayoutQuote
          ),
          instruction(
            "OpCooperativeVectorOuterProductAccumulateNV",
            "MatrixInterpretation",
            int32,
            "MatrixInterpretation controls the type used for accumulation and must be a 32 bit integer."
          ),
          instruction(
            "OpCooperativeVectorOuterProductAccumulateNV",
            "MatrixStride",
            int32,
            "It must be a scalar 32 bit integer and its exact semantics depend on MemoryLayout."
          ),
          instruction(
            "OpCooperativeVectorReduceSumAccumulateNV",
            "Pointer",
            pointerToArray(loadStoreStorage),
            "Its type must be an OpTypePointer whose Type operand is an array type whose Element Type is a scalar or vector type. The storage class of Pointer must be Workgroup, CrossWorkgroup, StorageBuffer or PhysicalStorageBuffer."
          ),
          instruction("OpCooperativeVectorReduceSumAccumulateNV", "Offset", int32, offsetQuote),
          instruction(
            "OpCooperativeVectorMatrixMulAddNV",
            "CooperativeMatrixOperands",
            Predicate.All(Vector(
              Predicate.MaskRequires(
                0x2L,
                TypeRef.Operand("Input"),
                Vector(integerShape)
              ),
              Predicate.MaskRequires(
                0x8L,
                TypeRef.Result,
                Vector(integerShape)
              )
            )),
            inputSignedQuote
          ),
          instruction(
            "OpCooperativeVectorMatrixMulNV",
            "CooperativeMatrixOperands",
            Predicate.All(Vector(
              Predicate.MaskRequires(
                0x2L,
                TypeRef.Operand("Input"),
                Vector(integerShape)
              ),
              Predicate.MaskRequires(
                0x8L,
                TypeRef.Result,
                Vector(integerShape)
              )
            )),
            inputSignedQuote,
            "OpCooperativeVectorMatrixMulAddNV"
          )
        ))
  )
}
