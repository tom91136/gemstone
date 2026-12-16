package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeAspect
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRef

object SPIRVRulesExtTensorAddressing {

  private def rule(opcode: String, operand: String, predicate: Predicate, quote: String): Rule =
    Rule(opcode, operand, predicate, Citation.quoted(Document.TensorAddressingNV, "", "", quote))

  private def all(predicates: Predicate*): Predicate = Predicate.All(predicates.toVector)

  private val integer32Scalar =
    Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector(32L), -1L)

  private val constantInteger32Scalar = all(Predicate.IsConstant, integer32Scalar)

  private val constantBooleanScalar =
    all(
      Predicate.Declares(
        Vector("OpConstantTrue", "OpConstantFalse", "OpConstant", "OpSpecConstantTrue", "OpSpecConstantFalse")
      ),
      Predicate.Shape(Vector(TypeClass.Bool), Vector(1L), Vector.empty[Long], -1L)
    )

  private val dimensionQuote =
    "must be a constant instruction with scalar 32-bit integer type. The value must be greater than zero and less than or equal to 5."

  private def sameAsResult(opcode: String, operand: String): Rule =
    rule(
      opcode,
      operand,
      Predicate.Relates(TypeRef.Operand(operand), TypeRef.Result, TypeAspect.Type, true),
      s"The type of $operand must be Result Type."
    )

  private def repeated32(opcode: String, operand: String, quote: String): Rule =
    rule(opcode, operand, integer32Scalar, quote)

  val families: Vector[(String, Vector[Rule])] = Vector(
    "extTensorAddressing" -> (
      Vector(
        rule(
          "OpTypeTensorLayoutNV",
          "Dim",
          all(constantInteger32Scalar, Predicate.ConstantValueIn(Vector(1L, 2L, 3L, 4L, 5L))),
          s"Dim is the number of dimensions in the tensor layout, and $dimensionQuote"
        ),
        rule(
          "OpTypeTensorLayoutNV",
          "ClampMode",
          constantInteger32Scalar,
          "ClampMode is a Tensor Clamp Mode which controls how out of bounds coordinates are treated, and must be a constant instruction with scalar 32-bit integer type."
        ),
        rule(
          "OpTypeTensorViewNV",
          "Dim",
          all(constantInteger32Scalar, Predicate.ConstantValueIn(Vector(1L, 2L, 3L, 4L, 5L))),
          s"Dim is the number of dimensions in the tensor view, and $dimensionQuote"
        ),
        rule(
          "OpTypeTensorViewNV",
          "HasDimensions",
          constantBooleanScalar,
          "It must be a constant instruction with scalar boolean type."
        ),
        rule(
          "OpTypeTensorViewNV",
          "p",
          constantInteger32Scalar,
          "They each must be a constant instruction with scalar 32-bit integer type"
        ),
        sameAsResult("OpTensorLayoutSetBlockSizeNV", "TensorLayout"),
        repeated32(
          "OpTensorLayoutSetBlockSizeNV",
          "BlockSize",
          "The BlockSize operands must each be a scalar 32-bit integer type."
        ),
        sameAsResult("OpTensorLayoutSetDimensionNV", "TensorLayout"),
        repeated32(
          "OpTensorLayoutSetDimensionNV",
          "Dim",
          "The Dim operands must each be a scalar 32-bit integer type."
        ),
        sameAsResult("OpTensorLayoutSetStrideNV", "TensorLayout"),
        repeated32(
          "OpTensorLayoutSetStrideNV",
          "Stride",
          "The Stride operands must each be a scalar 32-bit integer type."
        ),
        sameAsResult("OpTensorLayoutSliceNV", "TensorLayout"),
        repeated32(
          "OpTensorLayoutSliceNV",
          "Operands",
          "The Offset and Span operands must each be a scalar 32-bit integer type."
        ),
        sameAsResult("OpTensorLayoutSetClampValueNV", "TensorLayout"),
        repeated32("OpTensorLayoutSetClampValueNV", "Value", "Value must be a scalar 32-bit integer type."),
        sameAsResult("OpTensorViewSetDimensionNV", "TensorView"),
        repeated32(
          "OpTensorViewSetDimensionNV",
          "Dim",
          "The Dim operands must each be a scalar 32-bit integer type."
        ),
        sameAsResult("OpTensorViewSetStrideNV", "TensorView"),
        repeated32(
          "OpTensorViewSetStrideNV",
          "Stride",
          "The Stride operands must each be a scalar 32-bit integer type."
        ),
        sameAsResult("OpTensorViewSetClipNV", "TensorView"),
        repeated32(
          "OpTensorViewSetClipNV",
          "ClipRowOffset",
          "The Clip operands must each be a scalar 32-bit integer type."
        ),
        repeated32(
          "OpTensorViewSetClipNV",
          "ClipRowSpan",
          "The Clip operands must each be a scalar 32-bit integer type."
        ),
        repeated32(
          "OpTensorViewSetClipNV",
          "ClipColOffset",
          "The Clip operands must each be a scalar 32-bit integer type."
        ),
        repeated32(
          "OpTensorViewSetClipNV",
          "ClipColSpan",
          "The Clip operands must each be a scalar 32-bit integer type."
        )
      )
    )
  )
}
