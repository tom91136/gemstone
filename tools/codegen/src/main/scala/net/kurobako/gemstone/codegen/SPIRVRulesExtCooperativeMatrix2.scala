package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVPredicates.sameAsResult
import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeAspect
import net.kurobako.gemstone.codegen.SPIRVRules.TypeCheck
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRef

object SPIRVRulesExtCooperativeMatrix2 {

  private val memory     = "3.49.8 Memory Instructions"
  private val arithmetic = "3.49.13 Arithmetic Instructions"
  private val conversion = "3.49.11 Conversion Instructions"
  private val function   = "3.49.9 Function Instructions"

  private def cite(section: String, opcode: String, quote: String): Citation =
    Citation.quoted(Document.CooperativeMatrix2, section, opcode, quote)

  private def rule(
      opcode: String,
      operand: String,
      predicate: Predicate,
      citation: Citation,
      detail: String = ""
  ): Rule =
    Rule(opcode, operand, predicate, citation, detail = detail)

  private val matrixType = TypeClass.Opaque("OpTypeCooperativeMatrixKHR")
  private val layoutType = TypeClass.Opaque("OpTypeTensorLayoutNV")

  private val functionDeclares = Predicate.Declares(Vector("OpFunction"))
  private val pointerValue     = Predicate.ValueOf(Vector(TypeClass.Pointer))

  val families: Vector[(String, Vector[Rule])] = Vector(
    "extCooperativeMatrix2" -> Vector(
      rule(
        "OpCooperativeMatrixConvertNV",
        "IdResultType",
        Predicate.TypeOf(Vector(matrixType)),
        cite(conversion, "OpCooperativeMatrixConvertNV", "Result Type must be an OpTypeCooperativeMatrixKHR.")
      ),
      rule(
        "OpCooperativeMatrixConvertNV",
        "Matrix",
        Predicate.ValueOf(Vector(matrixType)),
        cite(
          conversion,
          "OpCooperativeMatrixConvertNV",
          "The type of Matrix must be an OpTypeCooperativeMatrixKHR with the same Component Type, Scope, Rows, and Columns as Result Type."
        )
      ),
      rule(
        "OpCooperativeMatrixReduceNV",
        "IdResultType",
        Predicate.TypeOf(Vector(matrixType)),
        cite(arithmetic, "OpCooperativeMatrixReduceNV", "Result Type must be an OpTypeCooperativeMatrixKHR")
      ),
      rule(
        "OpCooperativeMatrixReduceNV",
        "Matrix",
        Predicate.ValueOf(Vector(matrixType)),
        cite(
          arithmetic,
          "OpCooperativeMatrixReduceNV",
          "The type of Matrix must be an OpTypeCooperativeMatrixKHR with the same Component Type as Result Type."
        )
      ),
      rule(
        "OpCooperativeMatrixReduceNV",
        "CombineFunc",
        functionDeclares,
        cite(
          arithmetic,
          "OpCooperativeMatrixReduceNV",
          "CombineFunc must be an OpFunction with two parameters whose types and result type all match the component type of Matrix."
        )
      ),
      rule(
        "OpCooperativeMatrixReduceNV",
        "Reduce",
        Predicate.MaskImpliesNot(4L, 1L | 2L),
        Citation.quoted(
          Document.CooperativeMatrix2,
          "",
          "",
          "It is invalid to combine 2x2 with Row or Column."
        )
      ),
      rule(
        "OpCooperativeMatrixLoadTensorNV",
        "IdResultType",
        Predicate.TypeOf(Vector(matrixType)),
        cite(
          memory,
          "OpCooperativeMatrixLoadTensorNV",
          "Result Type is the type of the loaded object. It must be a cooperative matrix type."
        )
      ),
      rule(
        "OpCooperativeMatrixLoadTensorNV",
        "Pointer",
        pointerValue,
        cite(memory, "OpCooperativeMatrixLoadTensorNV", "Pointer is a pointer from which the matrix will be loaded.")
      ),
      rule(
        "OpCooperativeMatrixLoadTensorNV",
        "Object",
        sameAsResult,
        cite(memory, "OpCooperativeMatrixLoadTensorNV", "It must have the same type as Result Type.")
      ),
      rule(
        "OpCooperativeMatrixLoadTensorNV",
        "TensorLayout",
        Predicate.ValueOf(Vector(layoutType)),
        cite(
          memory,
          "OpCooperativeMatrixLoadTensorNV",
          "TensorLayout is a tensor layout that affects addressing calculations."
        )
      ),
      rule(
        "OpCooperativeMatrixLoadTensorNV",
        "Memory Operand",
        Predicate.MaskExcludes("MakePointerAvailable"),
        Citation.quoted(
          Document.CooperativeMatrix2,
          "3.26 Memory Operands",
          "",
          "Not valid with OpLoad or OpCooperativeMatrixLoadKHR or OpCooperativeMatrixLoadTensorNV"
        )
      ),
      rule(
        "OpCooperativeMatrixLoadTensorNV",
        "Tensor Addressing Operands",
        Predicate.MaskedPointerStorageClass(
          "Pointer",
          "TensorAddressingOperands.DecodeFunc",
          Vector("PhysicalStorageBuffer", "StorageBuffer")
        ),
        cite(
          memory,
          "OpCooperativeMatrixLoadTensorNV",
          "If the operands include DecodeFunc, then Pointer must point to PhysicalStorageBuffer or StorageBuffer storage class."
        )
      ),
      rule(
        "OpCooperativeMatrixLoadTensorNV",
        "Tensor Addressing Operands",
        Predicate.MaskParameter(
          "TensorAddressingOperands.TensorView",
          0,
          Vector(TypeCheck.AnyOf(Vector(
            TypeCheck.Declares(Vector("OpTypeTensorViewNV")),
            TypeCheck.TypeOf(Vector(TypeClass.Opaque("OpTypeTensorViewNV")))
          )))
        ),
        Citation.quoted(
          Document.CooperativeMatrix2,
          "",
          "",
          "The <id> of a tensor view is specified in a subsequent operand."
        ),
        detail = "TensorView"
      ),
      rule(
        "OpCooperativeMatrixLoadTensorNV",
        "Tensor Addressing Operands",
        Predicate.MaskParameter(
          "TensorAddressingOperands.DecodeFunc",
          0,
          Vector(TypeCheck.Declares(Vector("OpFunction")))
        ),
        Citation.quoted(
          Document.CooperativeMatrix2,
          "",
          "",
          "The <id> of a function is specified in a subsequent operand."
        ),
        detail = "DecodeFunc"
      ),
      rule(
        "OpCooperativeMatrixStoreTensorNV",
        "Pointer",
        pointerValue,
        cite(memory, "OpCooperativeMatrixStoreTensorNV", "Pointer is a pointer to which the matrix will be stored.")
      ),
      rule(
        "OpCooperativeMatrixStoreTensorNV",
        "Object",
        Predicate.ValueOf(Vector(matrixType)),
        cite(memory, "OpCooperativeMatrixStoreTensorNV", "Its type must be an OpTypeCooperativeMatrixKHR.")
      ),
      rule(
        "OpCooperativeMatrixStoreTensorNV",
        "TensorLayout",
        Predicate.ValueOf(Vector(layoutType)),
        cite(
          memory,
          "OpCooperativeMatrixStoreTensorNV",
          "TensorLayout is a tensor layout that affects addressing calculations."
        )
      ),
      rule(
        "OpCooperativeMatrixStoreTensorNV",
        "Memory Operand",
        Predicate.MaskExcludes("MakePointerVisible"),
        Citation.quoted(
          Document.CooperativeMatrix2,
          "3.26 Memory Operands",
          "",
          "Not valid with OpStore or OpCooperativeMatrixStoreKHR or OpCooperativeMatrixStoreTensorNV"
        )
      ),
      rule(
        "OpCooperativeMatrixStoreTensorNV",
        "Tensor Addressing Operands",
        Predicate.MaskExcludes("TensorAddressingOperands.DecodeFunc"),
        Citation.quoted(
          Document.CooperativeMatrix2,
          "",
          "",
          "DecodeFunc is not allowed with OpCooperativeMatrixStoreTensorNV."
        )
      ),
      rule(
        "OpCooperativeMatrixStoreTensorNV",
        "Tensor Addressing Operands",
        Predicate.MaskParameter(
          "TensorAddressingOperands.TensorView",
          0,
          Vector(TypeCheck.AnyOf(Vector(
            TypeCheck.Declares(Vector("OpTypeTensorViewNV")),
            TypeCheck.TypeOf(Vector(TypeClass.Opaque("OpTypeTensorViewNV")))
          )))
        ),
        Citation.quoted(
          Document.CooperativeMatrix2,
          "",
          "",
          "The <id> of a tensor view is specified in a subsequent operand."
        ),
        detail = "TensorView"
      ),
      rule(
        "OpCooperativeMatrixPerElementOpNV",
        "IdResultType",
        Predicate.Relates(TypeRef.Result, TypeRef.Operand("Matrix"), TypeAspect.Type, true),
        cite(function, "OpCooperativeMatrixPerElementOpNV", "Result Type must match the type of Matrix.")
      ),
      rule(
        "OpCooperativeMatrixPerElementOpNV",
        "Matrix",
        Predicate.ValueOf(Vector(matrixType)),
        cite(function, "OpCooperativeMatrixPerElementOpNV", "The type of Matrix must be an OpTypeCooperativeMatrixKHR.")
      ),
      rule(
        "OpCooperativeMatrixPerElementOpNV",
        "Operands",
        Predicate.ArgumentMatchesFunction(function = 3, argumentsFrom = 4, parametersFrom = 3),
        cite(
          function,
          "OpCooperativeMatrixPerElementOpNV",
          "any optional operands are passed in order as the remaining parameters."
        )
      ),
      rule(
        "OpCooperativeMatrixPerElementOpNV",
        "Func",
        functionDeclares,
        cite(
          function,
          "OpCooperativeMatrixPerElementOpNV",
          "Func must be an OpFunction whose return type matches the component type of Matrix"
        )
      ),
      rule(
        "OpCooperativeMatrixTransposeNV",
        "IdResultType",
        Predicate.TypeOf(Vector(matrixType)),
        cite(conversion, "OpCooperativeMatrixTransposeNV", "Result Type must be an OpTypeCooperativeMatrixKHR.")
      ),
      rule(
        "OpCooperativeMatrixTransposeNV",
        "Matrix",
        Predicate.ValueOf(Vector(matrixType)),
        cite(
          conversion,
          "OpCooperativeMatrixTransposeNV",
          "The type of Matrix must be an OpTypeCooperativeMatrixKHR with the same Scope as Result Type, and with Rows, and Columns swapped relative to Result Type."
        )
      )
    )
  )
}
