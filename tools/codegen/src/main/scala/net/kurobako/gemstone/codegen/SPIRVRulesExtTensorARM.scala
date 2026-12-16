package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.IdClass
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass

object SPIRVRulesExtTensorARM {

  private val instructions = "Instructions"

  private def cite(opcode: String, quote: String): Citation =
    Citation.quoted(Document.TensorARM, instructions, opcode, quote)

  private def rule(opcode: String, operand: String, predicate: Predicate, quote: String, detail: String = ""): Rule =
    Rule(opcode, operand, predicate, cite(opcode, quote), detail)

  private def maskCite(quote: String): Citation =
    Citation.quoted(Document.TensorARM, "Tensor Operands", "", quote)

  private def maskRule(
      opcode: String,
      operand: String,
      predicate: Predicate,
      quote: String,
      detail: String = ""
  ): Rule =
    Rule(opcode, operand, predicate, maskCite(quote), detail)

  private def all(predicates: Predicate*): Predicate = Predicate.All(predicates.toVector)

  private val tensorType = TypeClass.Opaque("OpTypeTensorARM")

  private val integerScalar =
    Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector.empty[Long], -1L)

  private val constantIntegerScalar =
    all(Predicate.IdClassOf(Vector(IdClass.Constant, IdClass.SpecConstant)), integerScalar)

  private val rankQuote =
    "Rank must come from a constant instruction of scalar integer type and is interpreted as unsigned."
  private val shapeQuote =
    "Shape must be a constant instruction of type OpTypeArray whose Element Type is an integer, interpreted as unsigned, and whose Length is equal to Rank."
  private val coordinatesQuote =
    "Coordinates is an array whose Element Type must be an integer type and whose Length must be equal to the Rank of Tensor."

  val families: Vector[(String, Vector[Rule])] = Vector(
    "extTensorARM" -> Vector(
      rule(
        "OpTypeTensorARM",
        "Element Type",
        Predicate.TypeOf(Vector(TypeClass.Scalar)),
        "Element Type is the type of the individual elements of the tensor. It must be a scalar type."
      ),
      rule("OpTypeTensorARM", "Rank", constantIntegerScalar, rankQuote),
      rule(
        "OpTypeTensorARM",
        "Shape",
        all(
          Predicate.Declares(Vector("OpConstantComposite", "OpSpecConstantComposite", "OpConstantNull")),
          Predicate.ValueOf(Vector(TypeClass.Composite))
        ),
        shapeQuote
      ),
      rule(
        "OpTensorReadARM",
        "IdResultType",
        Predicate.TypeOf(Vector(TypeClass.Scalar, TypeClass.Composite)),
        "Result Type must be a scalar type or array of scalar type."
      ),
      rule(
        "OpTensorReadARM",
        "Tensor",
        Predicate.ValueOf(Vector(tensorType)),
        "Tensor must be a Ranked Tensor."
      ),
      rule(
        "OpTensorReadARM",
        "Coordinates",
        Predicate.ValueOf(Vector(TypeClass.Composite)),
        coordinatesQuote
      ),
      rule(
        "OpTensorWriteARM",
        "Tensor",
        Predicate.ValueOf(Vector(tensorType)),
        "Tensor must be a Ranked Tensor."
      ),
      rule(
        "OpTensorWriteARM",
        "Coordinates",
        Predicate.ValueOf(Vector(TypeClass.Composite)),
        coordinatesQuote
      ),
      rule(
        "OpTensorWriteARM",
        "Object",
        Predicate.ValueOf(Vector(TypeClass.Scalar, TypeClass.Composite)),
        "Object must be an object of scalar type or array of scalar type."
      ),
      rule(
        "OpTensorQuerySizeARM",
        "IdResultType",
        integerScalar,
        "Result Type must be an integer type scalar."
      ),
      rule(
        "OpTensorQuerySizeARM",
        "Dimension",
        constantIntegerScalar,
        "Dimension is a constant instruction of scalar integer type that is used to specify the dimension being queried."
      ),
      rule(
        "OpTensorQuerySizeARM",
        "Tensor",
        Predicate.ValueOf(Vector(tensorType)),
        "Tensor must be a Ranked Tensor."
      ),
      maskRule(
        "OpTensorReadARM",
        "TensorOperands",
        Predicate.MaskExcludes("TensorOperands.MakeElementAvailableARM"),
        "Only valid with OpTensorWriteARM."
      ),
      maskRule(
        "OpTensorWriteARM",
        "TensorOperands",
        Predicate.MaskExcludes("TensorOperands.OutOfBoundsValueARM"),
        "Only valid with OpTensorReadARM.",
        detail = "OutOfBoundsValueARM"
      ),
      maskRule(
        "OpTensorWriteARM",
        "TensorOperands",
        Predicate.MaskExcludes("TensorOperands.MakeElementVisibleARM"),
        "Only valid with OpTensorReadARM.",
        detail = "MakeElementVisibleARM"
      )
    )
  )

  val kinds: Vector[(String, String, Predicate, Citation)] = Vector(
    (
      "TensorOperands.NonPrivateElement",
      "TensorOperands",
      all(
        Predicate.MaskImplies("TensorOperands.MakeElementAvailableARM", "TensorOperands.NonPrivateElementARM"),
        Predicate.MaskImplies("TensorOperands.MakeElementVisibleARM", "TensorOperands.NonPrivateElementARM")
      ),
      maskCite("Requires NonPrivateElementARM to also be set.")
    )
  )
}
