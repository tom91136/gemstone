package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.IdClass
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass

object SPIRVRulesExtCooperativeMatrix {

  private val typeDeclarations = "3.42.6 Type-Declaration Instructions"
  private val memory           = "3.42.8 Memory Instructions"
  private val arithmetic       = "3.42.13 Arithmetic Instructions"
  private val miscellaneous    = "3.42.1 Miscellaneous Instructions"

  private def cite(section: String, opcode: String, quote: String): Citation =
    Citation.quoted(Document.CooperativeMatrix, section, opcode, quote)

  private def rule(opcode: String, operand: String, predicate: Predicate, citation: Citation): Rule =
    Rule(opcode, operand, predicate, citation)

  private def all(predicates: Predicate*): Predicate = Predicate.All(predicates.toVector)

  private val matrixType = TypeClass.Opaque("OpTypeCooperativeMatrixKHR")

  private val integer32Scalar =
    Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector(32L), -1L)

  private val constantInstruction =
    Predicate.IdClassOf(Vector(IdClass.Constant, IdClass.SpecConstant))

  private val constantInteger32Scalar =
    all(constantInstruction, integer32Scalar)

  private val scalarOrVectorPointee =
    Predicate.Pointer(Vector.empty, Vector(TypeClass.Scalar, TypeClass.Vector))

  private def sizeRule(opcode: String, operand: String): Rule =
    rule(
      opcode,
      operand,
      constantInteger32Scalar,
      cite(typeDeclarations, opcode, s"$operand must be a constant instruction with scalar 32-bit integer type.")
    )

  val families: Vector[(String, Vector[Rule])] = Vector(
    "extCooperativeMatrix" -> (
      Vector(
        rule(
          "OpCooperativeMatrixLengthKHR",
          "IdResultType",
          Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector(32L), 0L),
          cite(
            miscellaneous,
            "OpCooperativeMatrixLengthKHR",
            "Result Type must be an OpTypeInt with 32-bit Width and 0 Signedness."
          )
        ),
        rule(
          "OpCooperativeMatrixLengthKHR",
          "Type",
          Predicate.TypeOf(Vector(matrixType)),
          cite(miscellaneous, "OpCooperativeMatrixLengthKHR", "Type is a cooperative matrix type.")
        ),
        rule(
          "OpTypeCooperativeMatrixKHR",
          "Component Type",
          Predicate.TypeOf(Vector(TypeClass.Integer, TypeClass.Floating)),
          cite(typeDeclarations, "OpTypeCooperativeMatrixKHR", "Component Type must be a scalar numerical type.")
        ),
        sizeRule("OpTypeCooperativeMatrixKHR", "Scope"),
        sizeRule("OpTypeCooperativeMatrixKHR", "Rows"),
        sizeRule("OpTypeCooperativeMatrixKHR", "Columns"),
        rule(
          "OpTypeCooperativeMatrixKHR",
          "Use",
          all(integer32Scalar, constantInstruction, Predicate.ConstantValueIn(Vector(0L, 1L, 2L))),
          cite(
            typeDeclarations,
            "OpTypeCooperativeMatrixKHR",
            "Use must be a constant instruction scalar 32-bit integer type whose value corresponds to a Cooperative Matrix Use."
          )
        ),
        rule(
          "OpCooperativeMatrixLoadKHR",
          "IdResultType",
          Predicate.TypeOf(Vector(matrixType)),
          cite(
            memory,
            "OpCooperativeMatrixLoadKHR",
            "Result Type is the type of the loaded object. It must be a cooperative matrix type."
          )
        ),
        rule(
          "OpCooperativeMatrixLoadKHR",
          "Pointer",
          scalarOrVectorPointee,
          cite(
            memory,
            "OpCooperativeMatrixLoadKHR",
            "Pointer is a pointer. Its type must be an OpTypePointer whose Type operand is a scalar or vector type."
          )
        ),
        rule(
          "OpCooperativeMatrixLoadKHR",
          "MemoryLayout",
          constantInteger32Scalar,
          cite(
            memory,
            "OpCooperativeMatrixLoadKHR",
            "It must come from a 32-bit integer constant instruction whose value corresponds to a Cooperative Matrix Layout."
          )
        ),
        rule(
          "OpCooperativeMatrixLoadKHR",
          "Stride",
          integer32Scalar,
          cite(
            memory,
            "OpCooperativeMatrixLoadKHR",
            "It must be a 32-bit scalar integer type and its exact semantics depend on MemoryLayout."
          )
        ),
        rule(
          "OpCooperativeMatrixStoreKHR",
          "Pointer",
          scalarOrVectorPointee,
          cite(
            memory,
            "OpCooperativeMatrixStoreKHR",
            "Pointer is a pointer. Its type must be an OpTypePointer whose Type operand is a scalar or vector type."
          )
        ),
        rule(
          "OpCooperativeMatrixStoreKHR",
          "Object",
          Predicate.ValueOf(Vector(matrixType)),
          cite(memory, "OpCooperativeMatrixStoreKHR", "Its type must be an OpTypeCooperativeMatrixKHR.")
        ),
        rule(
          "OpCooperativeMatrixStoreKHR",
          "MemoryLayout",
          constantInteger32Scalar,
          cite(
            memory,
            "OpCooperativeMatrixStoreKHR",
            "It must come from a 32-bit integer constant instruction whose value corresponds to a Cooperative Matrix Layout."
          )
        ),
        rule(
          "OpCooperativeMatrixStoreKHR",
          "Stride",
          integer32Scalar,
          cite(
            memory,
            "OpCooperativeMatrixStoreKHR",
            "It must be a 32-bit scalar integer type and its exact semantics depend on MemoryLayout."
          )
        )
      ) ++
        Vector(
          (
            "IdResultType",
            "Result Type must be a cooperative matrix type with M rows and N columns whose Use must be MatrixAccumulatorKHR."
          ),
          ("A", "A is a cooperative matrix with M rows and K columns whose Use must be MatrixAKHR."),
          ("B", "B is a cooperative matrix with K rows and N columns whose Use must be MatrixBKHR."),
          ("C", "C is a cooperative matrix with M rows and N columns whose Use must be MatrixAccumulatorKHR.")
        ).map { (operand, quote) =>
          rule(
            "OpCooperativeMatrixMulAddKHR",
            operand,
            if (operand == "IdResultType") Predicate.TypeOf(Vector(matrixType))
            else Predicate.ValueOf(Vector(matrixType)),
            cite(arithmetic, "OpCooperativeMatrixMulAddKHR", quote)
          )
        }
    )
  )
}
