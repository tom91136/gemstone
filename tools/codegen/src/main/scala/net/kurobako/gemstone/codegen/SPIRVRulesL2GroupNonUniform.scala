package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.IdClass
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass

object SPIRVRulesL2GroupNonUniform {

  private def spec(opcode: String, quote: String): Citation = Citation.core("", opcode, quote)

  private def rule(
      opcode: String,
      operand: String,
      predicate: Predicate,
      citation: Citation,
      detail: String = ""
  ): Rule = Rule(opcode, operand, predicate, citation, detail)

  private val boolValue    = Predicate.ValueOf(Vector(TypeClass.Bool))
  private val sameAsResult = Predicate.SameAsResult

  private val scalarOrVectorAny =
    Predicate.Shape(
      Vector(TypeClass.Floating, TypeClass.Integer, TypeClass.Bool),
      Vector.empty[Long],
      Vector.empty[Long],
      -1L
    )
  private val scalarOrVectorFloat =
    Predicate.Shape(Vector(TypeClass.Floating), Vector.empty[Long], Vector.empty[Long], -1L)
  private val scalarOrVectorInteger =
    Predicate.Shape(Vector(TypeClass.Integer), Vector.empty[Long], Vector.empty[Long], -1L)
  private val scalarOrVectorUnsignedInteger =
    Predicate.Shape(Vector(TypeClass.Integer), Vector.empty[Long], Vector.empty[Long], 0L)
  private val scalarOrVectorBoolean =
    Predicate.Shape(Vector(TypeClass.Bool), Vector.empty[Long], Vector.empty[Long], -1L)
  private val unsignedIntegerScalar =
    Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector.empty[Long], 0L)
  private val ballot = Predicate.Shape(Vector(TypeClass.Integer), Vector(4L), Vector(32L), 0L)

  private def nonUniformResult(opcode: String, predicate: Predicate, quote: String): Rule =
    rule(opcode, "IdResultType", predicate, spec(opcode, quote))

  private def nonUniformValue(opcode: String, quote: String): Rule =
    rule(opcode, "Value", sameAsResult, spec(opcode, quote))

  private def constantOperand(opcode: String, operand: String, quote: String, detail: String): Rule =
    rule(opcode, operand, Predicate.IsConstant, spec(opcode, quote), detail)

  private def arithmetic(opcode: String, resultType: Predicate, resultQuote: String): Vector[Rule] =
    Vector(
      nonUniformResult(opcode, resultType, resultQuote),
      nonUniformValue(opcode, "The type of Value must be the same as Result Type."),
      rule(
        opcode,
        "ClusterSize",
        Predicate.Implies(Predicate.Not(Predicate.OperandOneOf(3, Vector(6L, 7L, 8L))), unsignedIntegerScalar),
        spec(opcode, "ClusterSize must be a scalar of integer type, whose Signedness operand is 0."),
        detail = "Type"
      ),
      rule(
        opcode,
        "ClusterSize",
        Predicate.Implies(Predicate.Not(Predicate.OperandOneOf(3, Vector(6L, 7L, 8L))), Predicate.IsConstant),
        spec(opcode, "ClusterSize must come from a constant instruction."),
        detail = "Constant"
      ),
      rule(
        opcode,
        "Operation",
        Predicate.Implies(Predicate.OneOf(Vector(3L)), Predicate.Present(5)),
        spec(opcode, "If Operation is ClusteredReduce, ClusterSize must be present."),
        detail = "ClusterSize"
      )
    )

  private val integerArithmetic = Vector(
    "OpGroupNonUniformIAdd",
    "OpGroupNonUniformIMul",
    "OpGroupNonUniformSMin",
    "OpGroupNonUniformSMax",
    "OpGroupNonUniformBitwiseAnd",
    "OpGroupNonUniformBitwiseOr",
    "OpGroupNonUniformBitwiseXor"
  ).flatMap(arithmetic(_, scalarOrVectorInteger, "Result Type must be a scalar or vector of integer type."))

  private val unsignedArithmetic = Vector("OpGroupNonUniformUMin", "OpGroupNonUniformUMax").flatMap(
    arithmetic(
      _,
      scalarOrVectorUnsignedInteger,
      "Result Type must be a scalar or vector of integer type, whose Signedness operand is 0."
    )
  )

  private val floatArithmetic = Vector(
    "OpGroupNonUniformFAdd",
    "OpGroupNonUniformFMul",
    "OpGroupNonUniformFMin",
    "OpGroupNonUniformFMax"
  ).flatMap(arithmetic(_, scalarOrVectorFloat, "Result Type must be a scalar or vector of floating-point type."))

  private val logicalArithmetic = Vector(
    "OpGroupNonUniformLogicalAnd",
    "OpGroupNonUniformLogicalOr",
    "OpGroupNonUniformLogicalXor"
  ).flatMap(arithmetic(_, scalarOrVectorBoolean, "Result Type must be a scalar or vector of Boolean type."))

  val rules: Vector[Rule] =
    Vector(
      nonUniformResult(
        "OpGroupNonUniformElect",
        Predicate.TypeOf(Vector(TypeClass.Bool)),
        "Result Type must be a Boolean type."
      ),
      nonUniformResult(
        "OpGroupNonUniformAll",
        Predicate.TypeOf(Vector(TypeClass.Bool)),
        "Result Type must be a Boolean type."
      ),
      rule(
        "OpGroupNonUniformAll",
        "Predicate",
        boolValue,
        spec("OpGroupNonUniformAll", "Predicate must be a Boolean type.")
      ),
      nonUniformResult(
        "OpGroupNonUniformAny",
        Predicate.TypeOf(Vector(TypeClass.Bool)),
        "Result Type must be a Boolean type."
      ),
      rule(
        "OpGroupNonUniformAny",
        "Predicate",
        boolValue,
        spec("OpGroupNonUniformAny", "Predicate must be a Boolean type.")
      ),
      nonUniformResult(
        "OpGroupNonUniformAllEqual",
        Predicate.TypeOf(Vector(TypeClass.Bool)),
        "Result Type must be a Boolean type."
      ),
      rule(
        "OpGroupNonUniformAllEqual",
        "Value",
        scalarOrVectorAny,
        spec(
          "OpGroupNonUniformAllEqual",
          "Value must be a scalar or vector of floating-point type, integer type, or Boolean type."
        )
      ),
      rule(
        "OpGroupNonUniformBroadcast",
        "Invocation Id",
        Predicate.Implies(
          Predicate.Not(Predicate.VersionAtLeast(1, 5)),
          Predicate.IdClassOf(Vector(IdClass.Constant))
        ),
        spec("OpGroupNonUniformBroadcast", "Before version 1.5, Invocation Id must come from a constant instruction."),
        detail = "Version"
      ),
      nonUniformResult(
        "OpGroupNonUniformBroadcastFirst",
        scalarOrVectorAny,
        "Result Type must be a scalar or vector of floating-point type, integer type, or Boolean type."
      ),
      nonUniformValue("OpGroupNonUniformBroadcastFirst", "The type of Value must be the same as Result Type."),
      nonUniformResult(
        "OpGroupNonUniformInverseBallot",
        Predicate.TypeOf(Vector(TypeClass.Bool)),
        "Result Type must be a Boolean type."
      ),
      rule(
        "OpGroupNonUniformInverseBallot",
        "Value",
        ballot,
        spec(
          "OpGroupNonUniformInverseBallot",
          "Value must be a vector of four components of integer type scalar, whose Width operand is 32 and whose Signedness operand is 0."
        )
      ),
      nonUniformResult(
        "OpGroupNonUniformBallotBitExtract",
        Predicate.TypeOf(Vector(TypeClass.Bool)),
        "Result Type must be a Boolean type."
      ),
      rule(
        "OpGroupNonUniformBallotBitExtract",
        "Value",
        ballot,
        spec(
          "OpGroupNonUniformBallotBitExtract",
          "Value must be a vector of four components of integer type scalar, whose Width operand is 32 and whose Signedness operand is 0."
        )
      ),
      rule(
        "OpGroupNonUniformBallotBitExtract",
        "Index",
        unsignedIntegerScalar,
        spec(
          "OpGroupNonUniformBallotBitExtract",
          "Index must be a scalar of integer type, whose Signedness operand is 0."
        )
      ),
      nonUniformResult(
        "OpGroupNonUniformBallotBitCount",
        unsignedIntegerScalar,
        "Result Type must be a scalar of integer type, whose Signedness operand is 0."
      ),
      rule(
        "OpGroupNonUniformBallotBitCount",
        "Value",
        ballot,
        spec(
          "OpGroupNonUniformBallotBitCount",
          "Value must be a vector of four components of integer type scalar, whose Width operand is 32 and whose Signedness operand is 0."
        )
      ),
      nonUniformResult(
        "OpGroupNonUniformBallotFindLSB",
        unsignedIntegerScalar,
        "Result Type must be a scalar of integer type, whose Signedness operand is 0."
      ),
      rule(
        "OpGroupNonUniformBallotFindLSB",
        "Value",
        ballot,
        spec(
          "OpGroupNonUniformBallotFindLSB",
          "Value must be a vector of four components of integer type scalar, whose Width operand is 32 and whose Signedness operand is 0."
        )
      ),
      nonUniformResult(
        "OpGroupNonUniformBallotFindMSB",
        unsignedIntegerScalar,
        "Result Type must be a scalar of integer type, whose Signedness operand is 0."
      ),
      rule(
        "OpGroupNonUniformBallotFindMSB",
        "Value",
        ballot,
        spec(
          "OpGroupNonUniformBallotFindMSB",
          "Value must be a vector of four components of integer type scalar, whose Width operand is 32 and whose Signedness operand is 0."
        )
      ),
      nonUniformResult(
        "OpGroupNonUniformShuffleXor",
        scalarOrVectorAny,
        "Result Type must be a scalar or vector of floating-point type, integer type, or Boolean type."
      ),
      nonUniformValue("OpGroupNonUniformShuffleXor", "The type of Value must be the same as Result Type."),
      rule(
        "OpGroupNonUniformShuffleXor",
        "Mask",
        unsignedIntegerScalar,
        spec("OpGroupNonUniformShuffleXor", "Mask must be a scalar of integer type, whose Signedness operand is 0.")
      ),
      nonUniformResult(
        "OpGroupNonUniformShuffleUp",
        scalarOrVectorAny,
        "Result Type must be a scalar or vector of floating-point type, integer type, or Boolean type."
      ),
      nonUniformValue("OpGroupNonUniformShuffleUp", "The type of Value must be the same as Result Type."),
      rule(
        "OpGroupNonUniformShuffleUp",
        "Delta",
        unsignedIntegerScalar,
        spec("OpGroupNonUniformShuffleUp", "Delta must be a scalar of integer type, whose Signedness operand is 0.")
      ),
      nonUniformResult(
        "OpGroupNonUniformShuffleDown",
        scalarOrVectorAny,
        "Result Type must be a scalar or vector of floating-point type, integer type, or Boolean type."
      ),
      nonUniformValue("OpGroupNonUniformShuffleDown", "The type of Value must be the same as Result Type."),
      rule(
        "OpGroupNonUniformShuffleDown",
        "Delta",
        unsignedIntegerScalar,
        spec("OpGroupNonUniformShuffleDown", "Delta must be a scalar of integer type, whose Signedness operand is 0.")
      ),
      nonUniformResult(
        "OpGroupNonUniformQuadBroadcast",
        scalarOrVectorAny,
        "Result Type must be a scalar or vector of floating-point type, integer type, or Boolean type."
      ),
      nonUniformValue("OpGroupNonUniformQuadBroadcast", "The type of Value must be the same as Result Type."),
      rule(
        "OpGroupNonUniformQuadBroadcast",
        "Index",
        unsignedIntegerScalar,
        spec("OpGroupNonUniformQuadBroadcast", "Index must be a scalar of integer type, whose Signedness operand is 0.")
      ),
      rule(
        "OpGroupNonUniformQuadBroadcast",
        "Index",
        Predicate.Implies(
          Predicate.Not(Predicate.VersionAtLeast(1, 5)),
          Predicate.IdClassOf(Vector(IdClass.Constant))
        ),
        spec("OpGroupNonUniformQuadBroadcast", "Before version 1.5, Index must come from a constant instruction."),
        detail = "Version"
      ),
      constantOperand(
        "OpGroupNonUniformQuadSwap",
        "Direction",
        "Direction must come from a constant instruction.",
        detail = "Constant"
      ),
      rule(
        "OpGroupNonUniformQuadSwap",
        "Direction",
        Predicate.Implies(Predicate.IsConstant, Predicate.ConstantValueIn(Vector(0L, 1L, 2L))),
        spec("OpGroupNonUniformQuadSwap", "Direction must be one of the above values."),
        detail = "Value"
      ),
      rule(
        "OpGroupNonUniformRotateKHR",
        "IdResultType",
        scalarOrVectorAny,
        Citation.quoted(
          SPIRVRules.Document.SubgroupRotate,
          "",
          "",
          "Result Type must be a scalar or vector of floating-point type, integer type, or Boolean type."
        )
      ),
      rule(
        "OpGroupNonUniformRotateKHR",
        "Value",
        sameAsResult,
        Citation.quoted(
          SPIRVRules.Document.SubgroupRotate,
          "",
          "",
          "The type of Value must be the same as Result Type."
        )
      ),
      rule(
        "OpGroupNonUniformRotateKHR",
        "Delta",
        unsignedIntegerScalar,
        Citation.quoted(
          SPIRVRules.Document.SubgroupRotate,
          "",
          "",
          "Delta must be a scalar of integer type, whose Signedness operand is 0."
        )
      ),
      rule(
        "OpGroupNonUniformRotateKHR",
        "ClusterSize",
        unsignedIntegerScalar,
        Citation.quoted(
          SPIRVRules.Document.SubgroupRotate,
          "",
          "",
          "ClusterSize must be a scalar of integer type, whose Signedness operand is 0."
        ),
        detail = "Type"
      ),
      rule(
        "OpGroupNonUniformRotateKHR",
        "ClusterSize",
        Predicate.IsConstant,
        Citation.quoted(
          SPIRVRules.Document.SubgroupRotate,
          "",
          "",
          "ClusterSize must come from a constant instruction."
        ),
        detail = "Constant"
      )
    ) ++ integerArithmetic ++ unsignedArithmetic ++ floatArithmetic ++ logicalArithmetic

  val families: Vector[(String, Vector[Rule])] = Vector("groupNonUniform" -> rules)
}
