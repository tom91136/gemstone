package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeCheck
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRef

object SPIRVRulesExtSubgroupMMA {

  private def rule(opcode: String, operand: String, predicate: Predicate, quote: String): Rule =
    Rule(opcode, operand, predicate, Citation.quoted(Document.IntelSubgroupMMA, "", "", quote))

  private val integerOrFloating =
    Predicate.Shape(Vector(TypeClass.Integer, TypeClass.Floating), Vector.empty[Long], Vector.empty[Long], -1L)

  private val constantInteger32Scalar =
    Predicate.All(
      Vector(
        Predicate.IsConstant,
        Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector(32L), -1L)
      )
    )

  private val integerShape = TypeCheck.Shape(Vector(TypeClass.Integer), Vector.empty[Long], Vector.empty[Long])
  private val float32Shape = TypeCheck.Shape(Vector(TypeClass.Floating), Vector.empty[Long], Vector(32L))

  private def maskRequires(bit: Long, operand: String, check: TypeCheck): Predicate =
    Predicate.MaskRequires(bit, TypeRef.Operand(operand), Vector(check))

  private val matrixOperands = Predicate.All(
    Vector(
      maskRequires(0x1L, "Matrix A", integerShape),
      maskRequires(0x2L, "Matrix B", integerShape),
      maskRequires(0x10L, "Matrix A", integerShape),
      maskRequires(0x20L, "Matrix B", integerShape),
      maskRequires(0x40L, "Matrix A", integerShape),
      maskRequires(0x80L, "Matrix B", integerShape),
      maskRequires(0x100L, "Matrix A", float32Shape),
      maskRequires(0x200L, "Matrix B", float32Shape),
      maskRequires(0x400L, "Matrix A", integerShape),
      maskRequires(0x800L, "Matrix B", integerShape),
      maskRequires(0x1000L, "Matrix A", integerShape),
      maskRequires(0x2000L, "Matrix B", integerShape)
    )
  )

  val families: Vector[(String, Vector[Rule])] = Vector(
    "extSubgroupMMA" -> Vector(
      rule(
        "OpSubgroupMatrixMultiplyAccumulateINTEL",
        "K Dim",
        constantInteger32Scalar,
        "It must come from a constant instruction with scalar 32-bit integer type."
      ),
      rule(
        "OpSubgroupMatrixMultiplyAccumulateINTEL",
        "Matrix A",
        integerOrFloating,
        "The type of Matrix A must be a scalar or vector of floating-point or integer type."
      ),
      rule(
        "OpSubgroupMatrixMultiplyAccumulateINTEL",
        "Matrix B",
        integerOrFloating,
        "It must be a scalar or vector of floating-point or integer type."
      ),
      rule(
        "OpSubgroupMatrixMultiplyAccumulateINTEL",
        "Matrix C",
        integerOrFloating,
        "It must be a scalar or vector of floating-point or integer type."
      ),
      rule(
        "OpSubgroupMatrixMultiplyAccumulateINTEL",
        "MatrixMultiplyAccumulateOperands",
        matrixOperands,
        "Matrix Multiply Accumulate Operands is an optional literal that specifies additional information about " +
          "the matrix operands, such as ways to reinterpret the bits passed as the matrix operands."
      )
    )
  )
}
