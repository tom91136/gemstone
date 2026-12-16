package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.IdClass
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass

object SPIRVRulesExtCooperativeMatrixNV {

  private val typeDeclarations = "3.32.6 Type-Declaration Instructions"
  private val memory           = "3.32.8 Memory Instructions"
  private val arithmetic       = "3.32.13 Arithmetic Instructions"
  private val memoryAccess     = "3.26 Memory Access"

  private def cite(section: String, opcode: String, quote: String): Citation =
    Citation.quoted(Document.CooperativeMatrixNV, section, opcode, quote)

  private def rule(opcode: String, operand: String, predicate: Predicate, citation: Citation): Rule =
    Rule(opcode, operand, predicate, citation)

  private def all(predicates: Predicate*): Predicate = Predicate.All(predicates.toVector)

  private val matrixType = TypeClass.Opaque("OpTypeCooperativeMatrixNV")

  private val integerScalar =
    Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector.empty[Long], -1L)

  private val constantIntegerScalar =
    all(Predicate.IdClassOf(Vector(IdClass.Constant, IdClass.SpecConstant)), integerScalar)

  private val integer32Scalar =
    Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector(32L), -1L)

  private val pointerIntoArray =
    Predicate.Pointer(
      Vector("Workgroup", "StorageBuffer", "PhysicalStorageBuffer"),
      Vector(TypeClass.Scalar, TypeClass.Vector)
    )

  private val booleanConstantOpcodes =
    Vector("OpConstantTrue", "OpConstantFalse", "OpConstant", "OpSpecConstantTrue", "OpSpecConstantFalse")

  private val columnMajor =
    all(Predicate.ValueOf(Vector(TypeClass.Bool)), Predicate.Declares(booleanConstantOpcodes))

  private val pointerQuote =
    "Its type must be an OpTypePointer whose Type operand is a scalar or vector type."
  private val strideQuote      = "It must be a 32-bit scalar integer type."
  private val columnMajorQuote =
    "It must be a boolean constant instruction, with false indicating row major and true indicating column major."

  private def matrixOperand(opcode: String, operand: String, quote: String): Rule =
    rule(opcode, operand, Predicate.ValueOf(Vector(matrixType)), cite(arithmetic, opcode, quote))

  val families: Vector[(String, Vector[Rule])] = Vector(
    "extCooperativeMatrixNV" ->
      (Vector(
        rule(
          "OpTypeCooperativeMatrixNV",
          "Component Type",
          Predicate.TypeOf(Vector(TypeClass.Integer, TypeClass.Floating)),
          cite(typeDeclarations, "OpTypeCooperativeMatrixNV", "Component Type must be a scalar numerical type.")
        ),
        rule(
          "OpTypeCooperativeMatrixNV",
          "Rows",
          constantIntegerScalar,
          cite(
            typeDeclarations,
            "OpTypeCooperativeMatrixNV",
            "Rows must be a constant instruction with scalar integer type."
          )
        ),
        rule(
          "OpTypeCooperativeMatrixNV",
          "Columns",
          constantIntegerScalar,
          cite(
            typeDeclarations,
            "OpTypeCooperativeMatrixNV",
            "Columns must be a constant instruction with scalar integer type."
          )
        ),
        rule(
          "OpCooperativeMatrixLoadNV",
          "IdResultType",
          Predicate.TypeOf(Vector(matrixType)),
          cite(
            memory,
            "OpCooperativeMatrixLoadNV",
            "Result Type is the type of the loaded object. It must be a cooperative matrix type."
          )
        ),
        rule(
          "OpCooperativeMatrixLoadNV",
          "Pointer",
          pointerIntoArray,
          cite(memory, "OpCooperativeMatrixLoadNV", pointerQuote)
        ),
        rule(
          "OpCooperativeMatrixLoadNV",
          "Stride",
          integer32Scalar,
          cite(memory, "OpCooperativeMatrixLoadNV", strideQuote)
        ),
        rule(
          "OpCooperativeMatrixLoadNV",
          "Column Major",
          columnMajor,
          cite(memory, "OpCooperativeMatrixLoadNV", columnMajorQuote)
        ),
        rule(
          "OpCooperativeMatrixStoreNV",
          "Pointer",
          pointerIntoArray,
          cite(memory, "OpCooperativeMatrixStoreNV", pointerQuote)
        ),
        rule(
          "OpCooperativeMatrixStoreNV",
          "Object",
          Predicate.ValueOf(Vector(matrixType)),
          cite(memory, "OpCooperativeMatrixStoreNV", "Its type must be an OpTypeCooperativeMatrixNV.")
        ),
        rule(
          "OpCooperativeMatrixStoreNV",
          "Stride",
          integer32Scalar,
          cite(memory, "OpCooperativeMatrixStoreNV", strideQuote)
        ),
        rule(
          "OpCooperativeMatrixStoreNV",
          "Column Major",
          columnMajor,
          cite(memory, "OpCooperativeMatrixStoreNV", columnMajorQuote)
        ),
        rule(
          "OpCooperativeMatrixLoadNV",
          "MemoryAccess",
          Predicate.MaskExcludes("MakePointerAvailable"),
          Citation.quoted(
            Document.CooperativeMatrixNV,
            memoryAccess,
            "",
            "Not valid with OpLoad or OpCooperativeMatrixLoadNV"
          )
        ),
        rule(
          "OpCooperativeMatrixStoreNV",
          "MemoryAccess",
          Predicate.MaskExcludes("MakePointerVisible"),
          Citation.quoted(
            Document.CooperativeMatrixNV,
            memoryAccess,
            "",
            "Not valid with OpStore or OpCooperativeMatrixStoreNV"
          )
        ),
        rule(
          "OpCooperativeMatrixLengthNV",
          "IdResultType",
          Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector(32L), 0L),
          cite(
            memory,
            "OpCooperativeMatrixLengthNV",
            "Result Type must be an OpTypeInt with 32-bit Width and 0 Signedness."
          )
        ),
        rule(
          "OpCooperativeMatrixLengthNV",
          "Type",
          Predicate.TypeOf(Vector(matrixType)),
          cite(memory, "OpCooperativeMatrixLengthNV", "Type is a cooperative matrix type.")
        ),
        rule(
          "OpCooperativeMatrixMulAddNV",
          "IdResultType",
          Predicate.TypeOf(Vector(matrixType)),
          cite(
            arithmetic,
            "OpCooperativeMatrixMulAddNV",
            "Result Type must be a cooperative matrix type with M rows and N columns."
          )
        )
      ) ++
        Vector(
          ("A", "A is a cooperative matrix with M rows and K columns."),
          ("B", "B is a cooperative matrix with K rows and N columns."),
          ("C", "C is a cooperative matrix with M rows and N columns.")
        ).map((operand, quote) => matrixOperand("OpCooperativeMatrixMulAddNV", operand, quote)))
  )
}
