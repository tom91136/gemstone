package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeAspect
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRef

object SPIRVRulesExtIntelSubgroups {

  private def cite(opcode: String, quote: String): Citation =
    Citation.quoted(Document.IntelSubgroups, "", opcode, quote)

  private def rule(opcode: String, operand: String, predicate: Predicate, quote: String, detail: String = ""): Rule =
    Rule(opcode, operand, predicate, cite(opcode, quote), detail)

  private def sameAsResult: Predicate = Predicate.SameAsResult

  private val scalarOrVector =
    Predicate.TypeOf(Vector(TypeClass.Scalar, TypeClass.Vector))
  private val integer32Scalar =
    Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector(32L), -1L)
  private val pointerToScalar =
    Predicate.Pointer(Vector.empty, Vector(TypeClass.Scalar))
  private val integerScalarOrVector =
    Predicate.Shape(Vector(TypeClass.Integer), Vector.empty[Long], Vector.empty[Long], -1L)
  private val sampledImage =
    Predicate.Image(false, Vector.empty, Vector(0L, 2L), Vector.empty, Vector.empty, false)

  private val resultTypeQuote      = "Result Type may be a scalar or vector type."
  private val resultTypeBlockQuote =
    "Result Type may be a scalar or vector type, and its component type must be equal to the type pointed to by Ptr."
  private val pointerQuote    = "The type of Ptr must be a pointer type, and must point to a scalar type."
  private val imageQuote      = "Image must be an object whose type is OpTypeImage with a Sampled operand of 0 or 2."
  private val coordinateQuote = "Coordinate is an integer scalar or vector."

  private def shuffle(
      opcode: String,
      values: Vector[(String, String)],
      index: String,
      indexQuote: String
  ): Vector[Rule] =
    rule(opcode, "IdResultType", scalarOrVector, resultTypeQuote) +:
      values.map((operand, quote) => rule(opcode, operand, sameAsResult, quote)) :+
      rule(opcode, index, integer32Scalar, indexQuote)

  private def imageBlock(opcode: String): Vector[Rule] = Vector(
    rule(opcode, "Image", sampledImage, imageQuote),
    rule(opcode, "Coordinate", integerScalarOrVector, coordinateQuote)
  )

  val families: Vector[(String, Vector[Rule])] = Vector(
    "extIntelSubgroups" -> (
      shuffle(
        "OpSubgroupShuffleINTEL",
        Vector("Data" -> "The type of Data must be the same as Result Type."),
        "InvocationId",
        "InvocationId must be a 32-bit integer type scalar."
      ) ++
        shuffle(
          "OpSubgroupShuffleDownINTEL",
          Vector(
            "Current" -> "The type of Current and Next must be the same as Result Type.",
            "Next"    -> "The type of Current and Next must be the same as Result Type."
          ),
          "Delta",
          "Delta must be a 32-bit integer type scalar."
        ) ++
        shuffle(
          "OpSubgroupShuffleUpINTEL",
          Vector(
            "Previous" -> "The type of Previous and Current must be the same as Result Type.",
            "Current"  -> "The type of Previous and Current must be the same as Result Type."
          ),
          "Delta",
          "Delta must be a 32-bit integer type scalar."
        ) ++
        shuffle(
          "OpSubgroupShuffleXorINTEL",
          Vector("Data" -> "The type of Data must be the same as Result Type."),
          "Value",
          "Value must be a 32-bit integer type scalar."
        ) ++
        Vector(
          rule(
            "OpSubgroupBlockReadINTEL",
            "IdResultType",
            scalarOrVector,
            resultTypeBlockQuote
          ),
          rule(
            "OpSubgroupBlockReadINTEL",
            "IdResultType",
            Predicate.Relates(TypeRef.ResultScalar, TypeRef.OperandPointee("Ptr"), TypeAspect.Type, true),
            resultTypeBlockQuote,
            detail = "Component"
          ),
          rule("OpSubgroupBlockReadINTEL", "Ptr", pointerToScalar, pointerQuote),
          rule("OpSubgroupBlockWriteINTEL", "Ptr", pointerToScalar, pointerQuote),
          rule(
            "OpSubgroupBlockWriteINTEL",
            "Data",
            Predicate.Relates(TypeRef.TargetScalar, TypeRef.OperandPointee("Ptr"), TypeAspect.Type, true),
            "The component type of Data must be equal to the type pointed to by Ptr."
          )
        ) ++
        Vector(
          rule("OpSubgroupImageBlockReadINTEL", "IdResultType", scalarOrVector, resultTypeQuote)
        ) ++ imageBlock("OpSubgroupImageBlockReadINTEL") ++ imageBlock("OpSubgroupImageBlockWriteINTEL")
    ),
    "extIntelSubgroupBufferPrefetch" -> Vector(
      Rule(
        "OpSubgroupBlockPrefetchINTEL",
        "Ptr",
        Predicate.Pointer(Vector("CrossWorkgroup"), Vector(TypeClass.Integer)),
        Citation.quoted(
          Document.IntelSubgroupBufferPrefetch,
          "",
          "OpSubgroupBlockPrefetchINTEL",
          "Ptr must be a pointer into the CrossWorkgroup Storage Class. If it is an OpTypePointer pointer, it must point to an integer type scalar type."
        )
      ),
      Rule(
        "OpSubgroupBlockPrefetchINTEL",
        "NumBytes",
        Predicate.All(
          Vector(
            Predicate.IsConstant,
            Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector(32L), 0L)
          )
        ),
        Citation.quoted(
          Document.IntelSubgroupBufferPrefetch,
          "",
          "OpSubgroupBlockPrefetchINTEL",
          "NumBytes must be a 32-bit integer type scalar whose Signedness operand is 0, and must come from a constant instruction."
        )
      )
    )
  )
}
