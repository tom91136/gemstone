package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeAspect
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRef

object SPIRVRulesL2Arithmetic {

  private val arithmetic = "3.3.13 Arithmetic Instructions"
  private val conversion = "3.3.11 Conversion Instructions"

  private def cite(section: String, opcode: String, quote: String): SPIRVRules.Citation =
    SPIRVRules.Citation.core(section, opcode, quote)

  private def typeIs(classes: TypeClass*): Predicate = Predicate.TypeOf(Vector(classes*))

  private def valueIs(classes: TypeClass*): Predicate = Predicate.ValueOf(Vector(classes*))

  private def all(predicates: Predicate*): Predicate = Predicate.All(Vector(predicates*))

  private def sameAsResult: Predicate = Predicate.Relates(TypeRef.Target, TypeRef.Result, TypeAspect.Type, true)

  private def sameCountAsResult: Predicate =
    Predicate.Relates(TypeRef.Target, TypeRef.Result, TypeAspect.ComponentCount, true)

  private def sameWidthAsResult: Predicate =
    Predicate.Relates(TypeRef.Target, TypeRef.Result, TypeAspect.ComponentWidth, true)

  private def differentWidthFromResult: Predicate =
    Predicate.Relates(TypeRef.Target, TypeRef.Result, TypeAspect.ComponentWidth, false)

  private def sameComponentAsResult: Predicate =
    Predicate.Relates(TypeRef.Target, TypeRef.ResultComponent, TypeAspect.Type, true)

  private def sameTypeAs(operand: String): Predicate =
    Predicate.Relates(TypeRef.Target, TypeRef.Operand(operand), TypeAspect.Type, true)

  private def sameCountAs(operand: String): Predicate =
    Predicate.Relates(TypeRef.Target, TypeRef.Operand(operand), TypeAspect.ComponentCount, true)

  private def sameWidthAs(operand: String): Predicate =
    Predicate.Relates(TypeRef.Target, TypeRef.Operand(operand), TypeAspect.ComponentWidth, true)

  private val integerScalarOrVector  = Vector(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))
  private val floatingScalarOrVector = Vector(TypeClass.Floating, TypeClass.VectorOf(TypeClass.Floating))

  private val integerResult  = typeIs(integerScalarOrVector*)
  private val integerOperand = valueIs(integerScalarOrVector*)
  private val unsignedResult = all(integerResult, Predicate.IntegerSignedness(Vector(0L)))
  private val floatingResult = typeIs(floatingScalarOrVector*)

  private val integerSameShape = all(integerOperand, sameCountAsResult, sameWidthAsResult)

  private val floatingSameCount = all(valueIs(floatingScalarOrVector*), sameCountAsResult)

  private val integerSameCount = all(integerOperand, sameCountAsResult)

  private def binary(
      opcode: String,
      result: Predicate,
      operand: Predicate,
      resultQuote: String,
      operandQuote: String,
      section: String
  ): Vector[Rule] =
    Vector(
      Rule(opcode, "IdResultType", result, cite(section, opcode, resultQuote)),
      Rule(opcode, "Operand 1", operand, cite(section, opcode, operandQuote)),
      Rule(opcode, "Operand 2", operand, cite(section, opcode, operandQuote))
    )

  private val integerAddQuote =
    "The type of Operand 1 and Operand 2 must be a scalar or vector of integer type. They must have the same " +
      "number of components as Result Type. They must have the same component width as Result Type."
  private val integerAddResultQuote = "Result Type must be a scalar or vector of integer type."
  private val floatAddQuote         = "The types of Operand 1 and Operand 2 both must be the same as Result Type."
  private val floatResultQuote      = "Result Type must be a scalar or vector of floating-point type."

  val families: Vector[(String, Vector[Rule])] = Vector(
    "l2ArithmeticInteger" -> (
      Vector(
        Rule(
          "OpSNegate",
          "IdResultType",
          integerResult,
          cite(arithmetic, "OpSNegate", integerAddResultQuote)
        ),
        Rule(
          "OpSNegate",
          "Operand",
          integerSameShape,
          cite(
            arithmetic,
            "OpSNegate",
            "Operand\u2019s type must be a scalar or vector of integer type. It must have the same number of components " +
              "as Result Type. The component width must equal the component width in Result Type."
          )
        ),
        Rule("OpIAdd", "IdResultType", integerResult, cite(arithmetic, "OpIAdd", integerAddResultQuote)),
        Rule("OpIAdd", "Operand 1", integerSameShape, cite(arithmetic, "OpIAdd", integerAddQuote)),
        Rule("OpIAdd", "Operand 2", integerSameShape, cite(arithmetic, "OpIAdd", integerAddQuote))
      ) ++
        Vector("OpISub", "OpIMul", "OpSDiv", "OpSRem", "OpSMod").flatMap(opcode =>
          binary(opcode, integerResult, integerSameShape, integerAddResultQuote, integerAddQuote, arithmetic)
        ) ++
        Vector(
          Rule(
            "OpUDiv",
            "IdResultType",
            unsignedResult,
            cite(
              arithmetic,
              "OpUDiv",
              "Result Type must be a scalar or vector of integer type, whose Signedness operand is 0."
            )
          ),
          Rule("OpUDiv", "Operand 1", sameAsResult, cite(arithmetic, "OpUDiv", floatAddQuote)),
          Rule("OpUDiv", "Operand 2", sameAsResult, cite(arithmetic, "OpUDiv", floatAddQuote)),
          Rule(
            "OpUMod",
            "IdResultType",
            unsignedResult,
            cite(
              arithmetic,
              "OpUMod",
              "Result Type must be a scalar or vector of integer type, whose Signedness operand is 0."
            )
          ),
          Rule("OpUMod", "Operand 1", sameAsResult, cite(arithmetic, "OpUMod", floatAddQuote)),
          Rule("OpUMod", "Operand 2", sameAsResult, cite(arithmetic, "OpUMod", floatAddQuote))
        )
    ),
    "l2ArithmeticFloating" -> (
      Vector(
        Rule("OpFNegate", "IdResultType", floatingResult, cite(arithmetic, "OpFNegate", floatResultQuote)),
        Rule(
          "OpFNegate",
          "Operand",
          sameAsResult,
          cite(arithmetic, "OpFNegate", "The type of Operand must be the same as Result Type.")
        )
      ) ++
        Vector("OpFAdd", "OpFSub", "OpFMul", "OpFDiv", "OpFRem", "OpFMod").flatMap(opcode =>
          binary(opcode, floatingResult, sameAsResult, floatResultQuote, floatAddQuote, arithmetic)
        )
    ),
    "l2ConversionNumeric" -> Vector(
      Rule(
        "OpConvertFToU",
        "IdResultType",
        unsignedResult,
        cite(
          conversion,
          "OpConvertFToU",
          "Result Type must be a scalar or vector of integer type, whose Signedness operand is 0."
        )
      ),
      Rule(
        "OpConvertFToU",
        "Float Value",
        floatingSameCount,
        cite(
          conversion,
          "OpConvertFToU",
          "Float Value must be a scalar or vector of floating-point type. It must have the same number of " +
            "components as Result Type."
        )
      ),
      Rule(
        "OpConvertFToS",
        "IdResultType",
        integerResult,
        cite(conversion, "OpConvertFToS", "Result Type must be a scalar or vector of integer type.")
      ),
      Rule(
        "OpConvertFToS",
        "Float Value",
        floatingSameCount,
        cite(
          conversion,
          "OpConvertFToS",
          "Float Value must be a scalar or vector of floating-point type. It must have the same number of " +
            "components as Result Type."
        )
      ),
      Rule(
        "OpConvertSToF",
        "IdResultType",
        floatingResult,
        cite(conversion, "OpConvertSToF", "Result Type must be a scalar or vector of floating-point type.")
      ),
      Rule(
        "OpConvertSToF",
        "Signed Value",
        integerSameCount,
        cite(
          conversion,
          "OpConvertSToF",
          "Signed Value must be a scalar or vector of integer type. It must have the same number of components " +
            "as Result Type."
        )
      ),
      Rule(
        "OpConvertUToF",
        "IdResultType",
        floatingResult,
        cite(conversion, "OpConvertUToF", "Result Type must be a scalar or vector of floating-point type.")
      ),
      Rule(
        "OpConvertUToF",
        "Unsigned Value",
        integerSameCount,
        cite(
          conversion,
          "OpConvertUToF",
          "Unsigned Value must be a scalar or vector of integer type. It must have the same number of components " +
            "as Result Type."
        )
      ),
      Rule(
        "OpSatConvertSToU",
        "IdResultType",
        integerResult,
        cite(conversion, "OpSatConvertSToU", "Result Type must be a scalar or vector of integer type.")
      ),
      Rule(
        "OpSatConvertSToU",
        "Signed Value",
        integerSameCount,
        cite(
          conversion,
          "OpSatConvertSToU",
          "Signed Value must be a scalar or vector of integer type. It must have the same number of components " +
            "as Result Type."
        )
      ),
      Rule(
        "OpSatConvertUToS",
        "IdResultType",
        integerResult,
        cite(conversion, "OpSatConvertUToS", "Result Type must be a scalar or vector of integer type.")
      ),
      Rule(
        "OpSatConvertUToS",
        "Unsigned Value",
        integerSameCount,
        cite(
          conversion,
          "OpSatConvertUToS",
          "Unsigned Value must be a scalar or vector of integer type. It must have the same number of components " +
            "as Result Type."
        )
      )
    ),
    "l2ConversionWidth" -> Vector(
      Rule(
        "OpUConvert",
        "IdResultType",
        unsignedResult,
        cite(
          conversion,
          "OpUConvert",
          "Result Type must be a scalar or vector of integer type, whose Signedness operand is 0."
        )
      ),
      Rule(
        "OpUConvert",
        "Unsigned Value",
        all(integerSameCount, differentWidthFromResult),
        cite(
          conversion,
          "OpUConvert",
          "Unsigned Value must be a scalar or vector of integer type. It must have the same number of components " +
            "as Result Type. The component width must not equal the component width in Result Type."
        )
      ),
      Rule(
        "OpSConvert",
        "IdResultType",
        integerResult,
        cite(conversion, "OpSConvert", "Result Type must be a scalar or vector of integer type.")
      ),
      Rule(
        "OpSConvert",
        "Signed Value",
        all(integerSameCount, differentWidthFromResult),
        cite(
          conversion,
          "OpSConvert",
          "Signed Value must be a scalar or vector of integer type. It must have the same number of components " +
            "as Result Type. The component width must not equal the component width in Result Type."
        )
      ),
      Rule(
        "OpFConvert",
        "IdResultType",
        floatingResult,
        cite(conversion, "OpFConvert", "Result Type must be a scalar or vector of floating-point type.")
      ),
      Rule(
        "OpFConvert",
        "Float Value",
        all(
          valueIs(floatingScalarOrVector*),
          sameCountAsResult,
          Predicate.Relates(TypeRef.Target, TypeRef.Result, TypeAspect.Type, false)
        ),
        cite(
          conversion,
          "OpFConvert",
          "Float Value must be a scalar or vector of floating-point type. It must have the same number of " +
            "components as Result Type. The component type must not equal the component type in Result Type."
        )
      ),
      Rule(
        "OpQuantizeToF16",
        "IdResultType",
        all(
          typeIs(TypeClass.FloatingWithoutEncoding, TypeClass.VectorOf(TypeClass.FloatingWithoutEncoding)),
          Predicate.ComponentWidth(Vector(32L))
        ),
        cite(
          conversion,
          "OpQuantizeToF16",
          "Result Type must be a scalar or vector of floating-point type. The component width must be 32 bits " +
            "and must not have a Floating Point Encoding operand."
        )
      ),
      Rule(
        "OpQuantizeToF16",
        "Value",
        sameAsResult,
        cite(conversion, "OpQuantizeToF16", "The type of Value must be the same as Result Type.")
      )
    ),
    "l2ArithmeticLinearAlgebra" -> Vector(
      Rule(
        "OpVectorTimesScalar",
        "IdResultType",
        typeIs(TypeClass.VectorOf(TypeClass.Floating)),
        cite(arithmetic, "OpVectorTimesScalar", "Result Type must be a vector of floating-point type.")
      ),
      Rule(
        "OpVectorTimesScalar",
        "Vector",
        sameAsResult,
        cite(arithmetic, "OpVectorTimesScalar", "The type of Vector must be the same as Result Type.")
      ),
      Rule(
        "OpVectorTimesScalar",
        "Scalar",
        sameComponentAsResult,
        cite(
          arithmetic,
          "OpVectorTimesScalar",
          "Scalar must have the same type as the Component Type in Result Type."
        )
      ),
      Rule(
        "OpMatrixTimesScalar",
        "IdResultType",
        typeIs(TypeClass.MatrixOf(TypeClass.VectorOf(TypeClass.Floating))),
        cite(
          arithmetic,
          "OpMatrixTimesScalar",
          "Result Type must be an OpTypeMatrix whose Column Type is a vector of floating-point type."
        )
      ),
      Rule(
        "OpMatrixTimesScalar",
        "Matrix",
        sameAsResult,
        cite(arithmetic, "OpMatrixTimesScalar", "The type of Matrix must be the same as Result Type.")
      ),
      Rule(
        "OpMatrixTimesScalar",
        "Scalar",
        Predicate.Relates(TypeRef.Target, TypeRef.ResultScalar, TypeAspect.Type, true),
        cite(
          arithmetic,
          "OpMatrixTimesScalar",
          "Scalar must have the same type as the Component Type in Result Type."
        )
      ),
      Rule(
        "OpVectorTimesMatrix",
        "IdResultType",
        typeIs(TypeClass.VectorOf(TypeClass.Floating)),
        cite(arithmetic, "OpVectorTimesMatrix", "Result Type must be a vector of floating-point type.")
      ),
      Rule(
        "OpVectorTimesMatrix",
        "Vector",
        all(
          valueIs(TypeClass.VectorOf(TypeClass.Floating)),
          Predicate.Relates(TypeRef.TargetComponent, TypeRef.ResultComponent, TypeAspect.Type, true),
          Predicate.Relates(TypeRef.Target, TypeRef.OperandComponent("Matrix"), TypeAspect.ComponentCount, true)
        ),
        cite(
          arithmetic,
          "OpVectorTimesMatrix",
          "Vector must be a vector with the same Component Type as the Component Type in Result Type. Its " +
            "number of components must equal the number of components in each column in Matrix."
        )
      ),
      Rule(
        "OpVectorTimesMatrix",
        "Matrix",
        all(
          valueIs(TypeClass.MatrixOf(TypeClass.VectorOf(TypeClass.Floating))),
          Predicate.Relates(TypeRef.TargetScalar, TypeRef.ResultComponent, TypeAspect.Type, true),
          Predicate.Relates(TypeRef.Target, TypeRef.Result, TypeAspect.ComponentCount, true)
        ),
        cite(
          arithmetic,
          "OpVectorTimesMatrix",
          "Matrix must be a matrix with the same Component Type as the Component Type in Result Type. Its number " +
            "of columns must equal the number of components in Result Type."
        )
      ),
      Rule(
        "OpMatrixTimesVector",
        "IdResultType",
        typeIs(TypeClass.VectorOf(TypeClass.Floating)),
        cite(arithmetic, "OpMatrixTimesVector", "Result Type must be a vector of floating-point type.")
      ),
      Rule(
        "OpMatrixTimesVector",
        "Matrix",
        all(
          valueIs(TypeClass.MatrixOf(TypeClass.VectorOf(TypeClass.Floating))),
          Predicate.Relates(TypeRef.TargetComponent, TypeRef.Result, TypeAspect.Type, true)
        ),
        cite(
          arithmetic,
          "OpMatrixTimesVector",
          "Matrix must be an OpTypeMatrix whose Column Type is Result Type."
        )
      ),
      Rule(
        "OpMatrixTimesVector",
        "Vector",
        all(
          valueIs(TypeClass.VectorOf(TypeClass.Floating)),
          Predicate.Relates(TypeRef.TargetComponent, TypeRef.ResultComponent, TypeAspect.Type, true),
          Predicate.Relates(TypeRef.Target, TypeRef.Operand("Matrix"), TypeAspect.ComponentCount, true)
        ),
        cite(
          arithmetic,
          "OpMatrixTimesVector",
          "Vector must be a vector with the same Component Type as the Component Type in Result Type. Its number " +
            "of components must equal the number of columns in Matrix."
        )
      ),
      Rule(
        "OpMatrixTimesMatrix",
        "IdResultType",
        typeIs(TypeClass.MatrixOf(TypeClass.VectorOf(TypeClass.Floating))),
        cite(
          arithmetic,
          "OpMatrixTimesMatrix",
          "Result Type must be an OpTypeMatrix whose Column Type is a vector of floating-point type."
        )
      ),
      Rule(
        "OpMatrixTimesMatrix",
        "LeftMatrix",
        all(
          valueIs(TypeClass.MatrixOf(TypeClass.VectorOf(TypeClass.Floating))),
          Predicate.Relates(TypeRef.TargetComponent, TypeRef.ResultComponent, TypeAspect.Type, true)
        ),
        cite(
          arithmetic,
          "OpMatrixTimesMatrix",
          "LeftMatrix must be a matrix whose Column Type is the same as the Column Type in Result Type."
        )
      ),
      Rule(
        "OpMatrixTimesMatrix",
        "RightMatrix",
        all(
          valueIs(TypeClass.MatrixOf(TypeClass.VectorOf(TypeClass.Floating))),
          Predicate.Relates(TypeRef.TargetScalar, TypeRef.ResultScalar, TypeAspect.Type, true),
          Predicate.Relates(TypeRef.Target, TypeRef.Result, TypeAspect.ComponentCount, true),
          Predicate.Relates(TypeRef.TargetComponent, TypeRef.Operand("LeftMatrix"), TypeAspect.ComponentCount, true)
        ),
        cite(
          arithmetic,
          "OpMatrixTimesMatrix",
          "RightMatrix must be a matrix with the same Component Type as the Component Type in Result Type. Its " +
            "number of columns must equal the number of columns in Result Type. Its columns must have the same " +
            "number of components as the number of columns in LeftMatrix."
        )
      ),
      Rule(
        "OpOuterProduct",
        "IdResultType",
        typeIs(TypeClass.MatrixOf(TypeClass.VectorOf(TypeClass.Floating))),
        cite(
          arithmetic,
          "OpOuterProduct",
          "Result Type must be an OpTypeMatrix whose Column Type is a vector of floating-point type."
        )
      ),
      Rule(
        "OpOuterProduct",
        "Vector 1",
        Predicate.Relates(TypeRef.Target, TypeRef.ResultComponent, TypeAspect.Type, true),
        cite(
          arithmetic,
          "OpOuterProduct",
          "Vector 1 must have the same type as the Column Type in Result Type."
        )
      ),
      Rule(
        "OpOuterProduct",
        "Vector 2",
        all(
          valueIs(TypeClass.VectorOf(TypeClass.Floating)),
          Predicate.Relates(TypeRef.TargetComponent, TypeRef.ResultScalar, TypeAspect.Type, true),
          Predicate.Relates(TypeRef.Target, TypeRef.Result, TypeAspect.ComponentCount, true)
        ),
        cite(
          arithmetic,
          "OpOuterProduct",
          "Vector 2 must be a vector with the same Component Type as the Component Type in Result Type. Its " +
            "number of components must equal the number of columns in Result Type."
        )
      ),
      Rule(
        "OpDot",
        "IdResultType",
        typeIs(TypeClass.Floating),
        cite(arithmetic, "OpDot", "Result Type must be a floating-point type scalar.")
      ),
      Rule(
        "OpDot",
        "Vector 1",
        all(
          valueIs(TypeClass.VectorOf(TypeClass.Floating)),
          sameTypeAs("Vector 2"),
          Predicate.Relates(TypeRef.TargetComponent, TypeRef.Result, TypeAspect.Type, true)
        ),
        cite(
          arithmetic,
          "OpDot",
          "Vector 1 and Vector 2 must be vectors of the same type, and their component type must be Result Type."
        )
      ),
      Rule(
        "OpDot",
        "Vector 2",
        valueIs(TypeClass.VectorOf(TypeClass.Floating)),
        cite(
          arithmetic,
          "OpDot",
          "Vector 1 and Vector 2 must be vectors of the same type, and their component type must be Result Type."
        )
      )
    ),
    "l2ArithmeticExtended" -> {
      val member  = TypeClass.OneOf(Vector(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer)))
      val members =
        Predicate.Relates(TypeRef.ResultStructMember(0), TypeRef.ResultStructMember(1), TypeAspect.Type, true)
      val sameMember    = Predicate.Relates(TypeRef.Target, TypeRef.ResultStructMember(0), TypeAspect.Type, true)
      val carryUnsigned =
        all(typeIs(TypeClass.StructOf(2L, member)), Predicate.IntegerSignedness(Vector(0L)), members)
      val carrySigned = all(typeIs(TypeClass.StructOf(2L, member)), members)
      Vector(
        Rule(
          "OpIAddCarry",
          "IdResultType",
          carryUnsigned,
          cite(
            arithmetic,
            "OpIAddCarry",
            "Result Type must be from OpTypeStruct. The struct must have two members, and the two members must be " +
              "the same type. The member type must be a scalar or vector of integer type, whose Signedness " +
              "operand is 0."
          )
        ),
        Rule(
          "OpIAddCarry",
          "Operand 1",
          sameMember,
          cite(
            arithmetic,
            "OpIAddCarry",
            "Operand 1 and Operand 2 must have the same type as the members of Result Type."
          )
        ),
        Rule(
          "OpIAddCarry",
          "Operand 2",
          sameMember,
          cite(
            arithmetic,
            "OpIAddCarry",
            "Operand 1 and Operand 2 must have the same type as the members of Result Type."
          )
        ),
        Rule(
          "OpISubBorrow",
          "IdResultType",
          carryUnsigned,
          cite(
            arithmetic,
            "OpISubBorrow",
            "Result Type must be from OpTypeStruct. The struct must have two members, and the two members must be " +
              "the same type. The member type must be a scalar or vector of integer type, whose Signedness " +
              "operand is 0."
          )
        ),
        Rule(
          "OpISubBorrow",
          "Operand 1",
          sameMember,
          cite(
            arithmetic,
            "OpISubBorrow",
            "Operand 1 and Operand 2 must have the same type as the members of Result Type."
          )
        ),
        Rule(
          "OpISubBorrow",
          "Operand 2",
          sameMember,
          cite(
            arithmetic,
            "OpISubBorrow",
            "Operand 1 and Operand 2 must have the same type as the members of Result Type."
          )
        ),
        Rule(
          "OpUMulExtended",
          "IdResultType",
          carryUnsigned,
          cite(
            arithmetic,
            "OpUMulExtended",
            "Result Type must be from OpTypeStruct. The struct must have two members, and the two members must be " +
              "the same type. The member type must be a scalar or vector of integer type, whose Signedness " +
              "operand is 0."
          )
        ),
        Rule(
          "OpUMulExtended",
          "Operand 1",
          sameMember,
          cite(
            arithmetic,
            "OpUMulExtended",
            "Operand 1 and Operand 2 must have the same type as the members of Result Type."
          )
        ),
        Rule(
          "OpUMulExtended",
          "Operand 2",
          sameMember,
          cite(
            arithmetic,
            "OpUMulExtended",
            "Operand 1 and Operand 2 must have the same type as the members of Result Type."
          )
        ),
        Rule(
          "OpSMulExtended",
          "IdResultType",
          carrySigned,
          cite(
            arithmetic,
            "OpSMulExtended",
            "Result Type must be from OpTypeStruct. The struct must have two members, and the two members must be " +
              "the same type. The member type must be a scalar or vector of integer type."
          )
        ),
        Rule(
          "OpSMulExtended",
          "Operand 1",
          sameMember,
          cite(
            arithmetic,
            "OpSMulExtended",
            "Operand 1 and Operand 2 must have the same type as the members of Result Type."
          )
        ),
        Rule(
          "OpSMulExtended",
          "Operand 2",
          sameMember,
          cite(
            arithmetic,
            "OpSMulExtended",
            "Operand 1 and Operand 2 must have the same type as the members of Result Type."
          )
        )
      )
    },
    "l2ArithmeticDotProduct" -> {
      def dot(
          opcode: String,
          result: Predicate,
          resultQuote: String,
          vector1: Predicate,
          vector2: Predicate,
          vectorsQuote: String,
          accumulator: Boolean
      ): Vector[Rule] = {
        val base = Vector(
          Rule(opcode, "IdResultType", result, cite(arithmetic, opcode, resultQuote)),
          Rule(opcode, "Vector 1", vector1, cite(arithmetic, opcode, vectorsQuote)),
          Rule(opcode, "Vector 2", vector2, cite(arithmetic, opcode, vectorsQuote))
        )
        if (accumulator) base :+ Rule(
          opcode,
          "Accumulator",
          sameAsResult,
          cite(arithmetic, opcode, "The type of Accumulator must be the same as Result Type.")
        )
        else base
      }
      def sameTypeOperands: (Predicate, Predicate) = (
        all(valueIs(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer)), sameTypeAs("Vector 2")),
        valueIs(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))
      )
      val (same1, same2)     = sameTypeOperands
      val sameTypeQuote      = "Vector 1 and Vector 2 must have the same type."
      val integerResultQuote =
        "Result Type must be an scalar integer type whose Width must be greater than or equal to that of the " +
          "components of Vector 1 and Vector 2."
      val unsignedResultQuote =
        "Result Type must be an scalar integer type with Signedness of 0 whose Width must be greater than or " +
          "equal to that of the components of Vector 1 and Vector 2."
      def dotResult(packed: Int): Predicate =
        all(
          typeIs(TypeClass.Integer),
          Predicate.AnyOf(
            Vector(
              all(
                Predicate.Present(packed),
                Predicate.AtLeastValue(TypeRef.Result, TypeAspect.ComponentWidth, 8L)
              ),
              all(
                Predicate.Not(Predicate.Present(packed)),
                Predicate.AtLeast(TypeRef.Result, TypeRef.Operand("Vector 1"), TypeAspect.ComponentWidth),
                Predicate.AtLeast(TypeRef.Result, TypeRef.Operand("Vector 2"), TypeAspect.ComponentWidth)
              )
            )
          )
        )
      def dotUnsignedResult(packed: Int): Predicate =
        all(dotResult(packed), Predicate.IntegerSignedness(Vector(0L)))
      val sudotQuote =
        "Vector 1 and Vector 2 must be either 32-bit integers (enabled by the DotProductInput4x8BitPacked " +
          "capability) or vectors of integer type with the same number of components and same component Width " +
          "(enabled by the DotProductInput4x8Bit or DotProductInputAll capability)."
      val (sudot1, sudot2) = (
        all(
          valueIs(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer)),
          sameCountAs("Vector 2"),
          sameWidthAs("Vector 2")
        ),
        valueIs(TypeClass.Integer, TypeClass.VectorOf(TypeClass.Integer))
      )
      dot("OpSDot", dotResult(4), integerResultQuote, same1, same2, sameTypeQuote, accumulator = false) ++
        dot("OpUDot", dotUnsignedResult(4), unsignedResultQuote, same1, same2, sameTypeQuote, accumulator = false) ++
        dot(
          "OpSDotAccSat",
          dotResult(5),
          integerResultQuote,
          same1,
          same2,
          sameTypeQuote,
          accumulator = true
        ) ++
        dot(
          "OpUDotAccSat",
          dotUnsignedResult(5),
          unsignedResultQuote,
          same1,
          same2,
          sameTypeQuote,
          accumulator = true
        ) ++
        dot(
          "OpSUDot",
          dotResult(4),
          integerResultQuote,
          sudot1,
          sudot2,
          sudotQuote,
          accumulator = false
        ) ++
        dot(
          "OpSUDotAccSat",
          dotResult(5),
          integerResultQuote,
          sudot1,
          sudot2,
          sudotQuote,
          accumulator = true
        )
    },
    "l2ConversionPointer" -> {
      val maskedGather = Predicate.HasCapability("MaskedGatherScatterINTEL")
      Vector(
        Rule(
          "OpConvertPtrToU",
          "IdResultType",
          all(
            Predicate.AnyOf(Vector(
              typeIs(TypeClass.Integer),
              all(maskedGather, typeIs(TypeClass.VectorOf(TypeClass.Integer)))
            )),
            Predicate.IntegerSignedness(Vector(0L))
          ),
          cite(
            conversion,
            "OpConvertPtrToU",
            "Result Type must be a scalar of integer type, whose Signedness operand is 0."
          )
        ),
        Rule(
          "OpConvertPtrToU",
          "Pointer",
          Predicate.AnyOf(Vector(
            valueIs(TypeClass.Pointer),
            all(maskedGather, valueIs(TypeClass.VectorOf(TypeClass.Pointer)))
          )),
          cite(conversion, "OpConvertPtrToU", "Pointer must be a physical pointer type.")
        ),
        Rule(
          "OpConvertUToPtr",
          "IdResultType",
          Predicate.AnyOf(Vector(
            typeIs(TypeClass.Pointer),
            all(maskedGather, typeIs(TypeClass.VectorOf(TypeClass.Pointer)))
          )),
          cite(conversion, "OpConvertUToPtr", "Result Type must be a physical pointer type.")
        ),
        Rule(
          "OpConvertUToPtr",
          "Integer Value",
          all(
            Predicate.AnyOf(Vector(
              valueIs(TypeClass.Integer),
              all(maskedGather, valueIs(TypeClass.VectorOf(TypeClass.Integer)))
            )),
            Predicate.IntegerSignedness(Vector(0L))
          ),
          cite(
            conversion,
            "OpConvertUToPtr",
            "Integer Value must be a scalar of integer type, whose Signedness operand is 0."
          )
        ),
        Rule(
          "OpPtrCastToGeneric",
          "IdResultType",
          all(typeIs(TypeClass.Pointer), Predicate.PointerStorageClass(Vector("Generic"))),
          cite(
            conversion,
            "OpPtrCastToGeneric",
            "Result Type must be an OpTypePointer. Its Storage Class must be Generic."
          )
        ),
        Rule(
          "OpPtrCastToGeneric",
          "Pointer",
          all(
            valueIs(TypeClass.Pointer),
            Predicate.PointerStorageClass(Vector("Workgroup", "CrossWorkgroup", "Function")),
            Predicate.Relates(TypeRef.TargetPointee, TypeRef.ResultPointee, TypeAspect.Type, true)
          ),
          cite(
            conversion,
            "OpPtrCastToGeneric",
            "Pointer must point to the Workgroup, CrossWorkgroup, or Function Storage Class. Result Type and " +
              "Pointer must point to the same type."
          )
        ),
        Rule(
          "OpGenericCastToPtr",
          "IdResultType",
          all(
            typeIs(TypeClass.Pointer),
            Predicate.PointerStorageClass(Vector("Workgroup", "CrossWorkgroup", "Function"))
          ),
          cite(
            conversion,
            "OpGenericCastToPtr",
            "Result Type must be an OpTypePointer. Its Storage Class must be Workgroup, CrossWorkgroup, or Function."
          )
        ),
        Rule(
          "OpGenericCastToPtr",
          "Pointer",
          all(
            valueIs(TypeClass.Pointer),
            Predicate.PointerStorageClass(Vector("Generic")),
            Predicate.Relates(TypeRef.TargetPointee, TypeRef.ResultPointee, TypeAspect.Type, true)
          ),
          cite(
            conversion,
            "OpGenericCastToPtr",
            "Pointer must point to the Generic Storage Class. Result Type and Pointer must point to the same type."
          )
        ),
        Rule(
          "OpGenericCastToPtrExplicit",
          "IdResultType",
          all(typeIs(TypeClass.Pointer), Predicate.PointerStorageClassMatches("Storage")),
          cite(
            conversion,
            "OpGenericCastToPtrExplicit",
            "Result Type must be an OpTypePointer. Its Storage Class must be Storage."
          )
        ),
        Rule(
          "OpGenericCastToPtrExplicit",
          "Pointer",
          all(
            valueIs(TypeClass.Pointer),
            Predicate.PointerStorageClass(Vector("Generic")),
            Predicate.Relates(TypeRef.TargetPointee, TypeRef.ResultPointee, TypeAspect.Type, true)
          ),
          cite(
            conversion,
            "OpGenericCastToPtrExplicit",
            "Pointer must have a type of OpTypePointer whose Type is the same as the Type of Result Type. Pointer " +
              "must point to the Generic Storage Class."
          )
        ),
        Rule(
          "OpGenericCastToPtrExplicit",
          "Storage",
          Predicate.StorageClassIs(Vector("Workgroup", "CrossWorkgroup", "Function")),
          cite(
            conversion,
            "OpGenericCastToPtrExplicit",
            "Storage must be one of the following literal values from Storage Class: Workgroup, CrossWorkgroup, " +
              "or Function."
          )
        ),
        Rule(
          "OpBitcast",
          "IdResultType",
          typeIs(
            TypeClass.Pointer,
            TypeClass.Integer,
            TypeClass.Floating,
            TypeClass.VectorOf(TypeClass.Integer),
            TypeClass.VectorOf(TypeClass.Floating)
          ),
          cite(
            conversion,
            "OpBitcast",
            "Result Type must be an OpTypePointer, or a scalar or vector of numerical-type."
          )
        ),
        Rule(
          "OpBitcast",
          "Operand",
          all(
            valueIs(
              TypeClass.Pointer,
              TypeClass.Integer,
              TypeClass.Floating,
              TypeClass.VectorOf(TypeClass.Integer),
              TypeClass.VectorOf(TypeClass.Floating)
            ),
            Predicate.Relates(TypeRef.Target, TypeRef.Result, TypeAspect.TotalBits, true),
            Predicate.Relates(TypeRef.Target, TypeRef.Result, TypeAspect.Type, false)
          ),
          cite(
            conversion,
            "OpBitcast",
            "Operand must have a type of OpTypePointer, or a scalar or vector of numerical-type. It must be a " +
              "different type than Result Type."
          )
        )
      )
    }
  )
}
