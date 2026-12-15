package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.ConstituentAspect
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.IdClass
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeAspect
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRef

object SPIRVRulesExtUnique {

  private val sameAsResult = Predicate.SameAsResult

  private def quoted(document: Document, opcode: String, quote: String): Citation =
    Citation.quoted(document, "", opcode, quote)

  private def intel(document: Document, quote: String): Citation =
    Citation.quoted(document, "", "", quote)

  private val intScalarOrVector =
    Predicate.Shape(Vector(TypeClass.Integer), Vector.empty[Long], Vector.empty[Long], -1L)
  private val uintScalarOrVector =
    Predicate.Shape(Vector(TypeClass.Integer), Vector.empty[Long], Vector.empty[Long], 0L)
  private val uint32ScalarOrVector =
    Predicate.Shape(Vector(TypeClass.Integer), Vector.empty[Long], Vector(32L), 0L)
  private val int32ScalarOrVector =
    Predicate.Shape(Vector(TypeClass.Integer), Vector.empty[Long], Vector(32L), -1L)

  private val partitionRules: Vector[Rule] = Vector(
    Rule(
      "OpGroupNonUniformPartitionEXT",
      "IdResultType",
      Predicate.Shape(Vector(TypeClass.Integer), Vector(4L), Vector(32L), -1L),
      quoted(
        Document.SubgroupPartitioned,
        "OpGroupNonUniformPartitionEXT",
        "Result Type must be a 4 component vector of 32 bit integer types."
      )
    ),
    Rule(
      "OpGroupNonUniformPartitionEXT",
      "Value",
      Predicate.ValueOf(Vector(TypeClass.Scalar, TypeClass.Vector)),
      quoted(
        Document.SubgroupPartitioned,
        "OpGroupNonUniformPartitionEXT",
        "Value must be a scalar or vector type."
      )
    )
  )

  private def replicate(
      opcode: String,
      resultQuote: String,
      idClass: Option[(Vector[IdClass], String)]
  ): Vector[Rule] =
    Vector(
      Rule(
        opcode,
        "IdResultType",
        Predicate.TypeOf(Vector(TypeClass.Composite)),
        quoted(Document.ReplicatedComposites, opcode, resultQuote)
      ),
      Rule(
        opcode,
        "Value",
        Predicate.Constituents(ConstituentAspect.Type(vectorException = false)),
        quoted(
          Document.ReplicatedComposites,
          opcode,
          "Value must have the same type as the constituents of the result."
        )
      )
    ) ++ idClass.toVector.map { (classes, quote) =>
      Rule(
        opcode,
        "Value",
        Predicate.IdClassOf(classes),
        quoted(Document.ReplicatedComposites, opcode, quote),
        detail = "IdClass"
      )
    }

  private val replicateRules: Vector[Rule] =
    replicate(
      "OpConstantCompositeReplicateEXT",
      "Result Type must be a homegeneous composite type.",
      Some(
        (
          Vector(IdClass.Constant, IdClass.Undef),
          "Value must be the <id> of a non-specialization constant-instruction declarations or an *OpUndef*."
        )
      )
    ) ++ replicate(
      "OpSpecConstantCompositeReplicateEXT",
      "Result Type must be a homogeneous composite type.",
      Some(
        (
          Vector(IdClass.SpecConstant, IdClass.Constant, IdClass.Undef),
          "Value must be the <id> of a specialization constant, constant declaration, or an *OpUndef*."
        )
      )
    ) ++ replicate(
      "OpCompositeConstructReplicateEXT",
      "Result Type must be a homogeneous composite type.",
      None
    )

  private val microscalingRules: Vector[Rule] = Vector(
    Rule(
      "OpBitcastExtractEXT",
      "IdResultType",
      Predicate.Shape(Vector(TypeClass.Integer, TypeClass.Floating), Vector.empty[Long], Vector.empty[Long], -1L),
      quoted(
        Document.OcpMicroscalingTypes,
        "OpBitcastExtractEXT",
        "Result Type must be a scalar or vector of numerical type with the same number of components as Base."
      )
    ),
    Rule(
      "OpBitcastExtractEXT",
      "Base",
      Predicate.Shape(Vector(TypeClass.Integer, TypeClass.Floating), Vector.empty[Long], Vector.empty[Long], -1L),
      quoted(
        Document.OcpMicroscalingTypes,
        "OpBitcastExtractEXT",
        "Base must be a scalar or vector of numerical type whose components must have a bit width greater " +
          "than that of Result Type."
      )
    ),
    Rule(
      "OpBitcastExtractEXT",
      "Base",
      Predicate.AtLeast(TypeRef.Operand("Base"), TypeRef.Result, TypeAspect.ComponentWidth),
      quoted(
        Document.OcpMicroscalingTypes,
        "OpBitcastExtractEXT",
        "Base must be a scalar or vector of numerical type whose components must have a bit width greater " +
          "than that of Result Type."
      ),
      detail = "Width"
    ),
    Rule(
      "OpBitcastExtractEXT",
      "Offset",
      Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector.empty[Long], -1L),
      quoted(Document.OcpMicroscalingTypes, "OpBitcastExtractEXT", "Offset must be a scalar integer type.")
    )
  )

  private val ternaryBitwiseRules: Vector[Rule] =
    Vector(
      Rule(
        "OpBitwiseFunctionINTEL",
        "IdResultType",
        Predicate.Shape(Vector(TypeClass.Integer), Vector.empty[Long], Vector.empty[Long], -1L),
        intel(Document.IntelTernaryBitwise, "Result Type must be a scalar or vector of integer type.")
      )
    ) ++ Vector("A", "B", "C").map(operand =>
      Rule(
        "OpBitwiseFunctionINTEL",
        operand,
        sameAsResult,
        intel(Document.IntelTernaryBitwise, "The types of A, B, and C must be the same as Result Type.")
      )
    ) ++ Vector(
      Rule(
        "OpBitwiseFunctionINTEL",
        "LUTIndex",
        Predicate.All(
          Vector(
            Predicate.IsConstant,
            Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector(32L), -1L)
          )
        ),
        intel(Document.IntelTernaryBitwise, "It must be a constant instruction with scalar 32-bit integer type.")
      )
    )

  private def sameIntegerOperand(opcode: String, operand: String): Rule =
    Rule(
      opcode,
      operand,
      sameAsResult,
      intel(
        Document.IntelShaderIntegerFunctions2,
        "The type of Operand 1 and Operand 2 must be the same as Result Type."
      )
    )

  private def countRules(opcode: String): Vector[Rule] = Vector(
    Rule(
      opcode,
      "IdResultType",
      uint32ScalarOrVector,
      intel(
        Document.IntelShaderIntegerFunctions2,
        "Result Type must be a scalar or vector of integer type, whose Width operand is 32 and whose " +
          "Signedness operand is 0."
      )
    ),
    Rule(
      opcode,
      "Operand",
      sameAsResult,
      intel(Document.IntelShaderIntegerFunctions2, "The type of Operand must be the same as Result Type.")
    )
  )

  private def saturatingRules(opcode: String, resultType: Predicate): Vector[Rule] =
    Rule(
      opcode,
      "IdResultType",
      resultType,
      intel(
        Document.IntelShaderIntegerFunctions2,
        "Result Type must be a scalar or vector of integer type" + (
          if (resultType == uintScalarOrVector) ", whose Signedness operand is 0." else "."
        )
      )
    ) +: Vector("Operand 1", "Operand 2").map(sameIntegerOperand(opcode, _))

  private def multiplyRules(opcode: String, resultType: Predicate): Vector[Rule] =
    Rule(
      opcode,
      "IdResultType",
      resultType,
      intel(
        Document.IntelShaderIntegerFunctions2,
        "Result Type must be a scalar or vector of integer type, whose Width operand is 32" + (
          if (resultType == uint32ScalarOrVector) " and whose Signedness operand is 0." else "."
        )
      )
    ) +: Vector("Operand 1", "Operand 2").map(operand =>
      Rule(
        opcode,
        operand,
        sameAsResult,
        intel(
          Document.IntelShaderIntegerFunctions2,
          "The type of Operand 1 and Operand 2 must be the same type as Result Type."
        )
      )
    )

  private val integerFunctionRules: Vector[Rule] =
    Vector("OpUCountLeadingZerosINTEL", "OpUCountTrailingZerosINTEL").flatMap(countRules) ++
      Vector(
        Rule(
          "OpAbsISubINTEL",
          "IdResultType",
          uintScalarOrVector,
          intel(
            Document.IntelShaderIntegerFunctions2,
            "Result Type must be a scalar or vector of integer type, whose Signedness operand is 0."
          )
        )
      ) ++ Vector("Operand 1", "Operand 2").map { operand =>
        Rule(
          "OpAbsISubINTEL",
          operand,
          Predicate.All(
            Vector(
              intScalarOrVector,
              Predicate.Relates(TypeRef.Operand(operand), TypeRef.Result, TypeAspect.ComponentCount, equal = true),
              Predicate.Relates(TypeRef.Operand(operand), TypeRef.Result, TypeAspect.ComponentWidth, equal = true)
            )
          ),
          intel(
            Document.IntelShaderIntegerFunctions2,
            "The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have " +
              "the same number of components as Result Type. They must have the same component width as Result Type."
          )
        )
      } ++ saturatingRules("OpAbsUSubINTEL", uintScalarOrVector) ++
      Vector("OpIAddSatINTEL", "OpIAverageINTEL", "OpIAverageRoundedINTEL", "OpISubSatINTEL")
        .flatMap(saturatingRules(_, intScalarOrVector)) ++
      Vector("OpUAddSatINTEL", "OpUAverageINTEL", "OpUAverageRoundedINTEL", "OpUSubSatINTEL")
        .flatMap(saturatingRules(_, uintScalarOrVector)) ++
      multiplyRules("OpIMul32x16INTEL", int32ScalarOrVector) ++
      multiplyRules("OpUMul32x16INTEL", uint32ScalarOrVector)

  val families: Vector[(String, Vector[Rule])] = Vector(
    "extensionUnique" -> (
      partitionRules ++ replicateRules ++ microscalingRules ++ ternaryBitwiseRules ++ integerFunctionRules
    )
  )
}
