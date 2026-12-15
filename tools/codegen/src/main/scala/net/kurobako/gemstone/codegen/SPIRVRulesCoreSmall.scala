package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeAspect
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRef

object SPIRVRulesCoreSmall {

  private val derivativeInstructions = "3.3.16 Derivative Instructions"
  private val geometryInstructions   = "3.3.19 Primitive Instructions"
  private val barrierInstructions    = "3.3.20 Barrier Instructions"
  private val constantInstructions   = "3.3.7 Constant-Creation Instructions"
  private val compositeInstructions  = "3.3.12 Composite Instructions"

  private def cite(section: String, opcode: String, quote: String): Citation =
    Citation.core(section, opcode, quote)

  private def all(predicates: Predicate*): Predicate = Predicate.All(predicates.toVector)

  private def sameTypeAsResult: Predicate =
    Predicate.Relates(TypeRef.Target, TypeRef.Result, TypeAspect.Type, true)

  private val integerScalar32 = Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector(32L), -1L)

  private val derivativeOpcodes =
    Vector("OpDPdxFine", "OpDPdyFine", "OpDPdxCoarse", "OpDPdyCoarse", "OpFwidthFine", "OpFwidthCoarse")

  private val geometryOpcodes = Vector("OpEmitStreamVertex", "OpEndStreamPrimitive")

  private val constantOpcodes = Vector("OpConstant", "OpSpecConstant", "OpSpecConstantOp", "OpConstantNull")

  val families: Vector[(String, Vector[Rule])] = Vector(
    "coreDerivative" -> derivativeOpcodes.map(opcode =>
      Rule(
        opcode,
        "P",
        sameTypeAsResult,
        cite(derivativeInstructions, opcode, "The type of P must be the same as Result Type.")
      )
    ),
    "coreGeometryStreams" -> geometryOpcodes.map(opcode =>
      Rule(
        opcode,
        "Stream",
        all(Predicate.Declares(constantOpcodes), Predicate.ValueOf(Vector(TypeClass.Integer))),
        cite(
          geometryInstructions,
          opcode,
          "Stream must be an <id> of a constant instruction with a scalar integer type."
        )
      )
    ),
    "coreNamedBarrier" -> Vector(
      Rule(
        "OpNamedBarrierInitialize",
        "Subgroup Count",
        integerScalar32,
        cite(
          barrierInstructions,
          "OpNamedBarrierInitialize",
          "Subgroup Count must be a 32-bit integer type scalar representing the number of subgroups that must reach the current point of execution."
        )
      ),
      Rule(
        "OpMemoryNamedBarrier",
        "Named Barrier",
        Predicate.ValueOf(Vector(TypeClass.Opaque("OpTypeNamedBarrier"))),
        cite(
          barrierInstructions,
          "OpMemoryNamedBarrier",
          "Named Barrier must be the type OpTypeNamedBarrier."
        )
      ),
      Rule(
        "OpNamedBarrierInitialize",
        "IdResultType",
        Predicate.TypeOf(Vector(TypeClass.Opaque("OpTypeNamedBarrier"))),
        cite(
          barrierInstructions,
          "OpNamedBarrierInitialize",
          "Result Type must be the type OpTypeNamedBarrier."
        )
      )
    ),
    "coreLiteralSampler" -> Vector(
      Rule(
        "OpConstantSampler",
        "Param",
        Predicate.OneOf(Vector(0L, 1L)),
        cite(
          constantInstructions,
          "OpConstantSampler",
          "Param is a 32-bit integer and is one of: 0: Non Normalized 1: Normalized"
        )
      ),
      Rule(
        "OpConstantSampler",
        "IdResultType",
        Predicate.TypeOf(Vector(TypeClass.Sampler)),
        cite(constantInstructions, "OpConstantSampler", "Result Type must be OpTypeSampler.")
      )
    ),
    "coreMatrix" -> Vector(
      Rule(
        "OpTranspose",
        "Matrix",
        Predicate.ValueOf(Vector(TypeClass.Matrix)),
        cite(compositeInstructions, "OpTranspose", "Matrix must be an object of type OpTypeMatrix."),
        detail = ".Type"
      ),
      Rule(
        "OpTranspose",
        "Matrix",
        Predicate.Relates(TypeRef.TargetScalar, TypeRef.ResultScalar, TypeAspect.Type, true),
        cite(
          compositeInstructions,
          "OpTranspose",
          "The types of the scalar components in Matrix and Result Type must be the same."
        ),
        detail = ".Component"
      )
    )
  )
}
