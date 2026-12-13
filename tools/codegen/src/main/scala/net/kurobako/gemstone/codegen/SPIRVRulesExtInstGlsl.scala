package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.ExtInstRule
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.TypeAspect
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRef

object SPIRVRulesExtInstGlsl {

  private def rule(
      instruction: String,
      index: Int,
      operand: String,
      predicate: Predicate,
      quote: String,
      detail: String
  ): ExtInstRule =
    ExtInstRule(
      "GLSL.std.450",
      instruction,
      index,
      operand,
      "One",
      predicate,
      Citation.glsl(instruction, quote),
      detail
    )

  private def result(instruction: String, predicate: Predicate, quote: String, detail: String): ExtInstRule =
    rule(instruction, -1, "Result Type", predicate, quote, detail)

  private def all(predicates: Predicate*): Predicate = Predicate.All(predicates.toVector)

  private val float       = Predicate.Shape(Vector(TypeClass.Floating), Vector.empty, Vector.empty, -1L)
  private val float16or32 = Predicate.Shape(Vector(TypeClass.Floating), Vector.empty, Vector(16L, 32L), -1L)
  private val integer     = Predicate.Shape(Vector(TypeClass.Integer), Vector.empty, Vector.empty, -1L)
  private val same        = Predicate.SameAsResult
  private val sameShape   = Predicate.SameShapeAsResult

  private def vectorOf(components: Vector[Long], widths: Vector[Long]): Predicate =
    Predicate.Shape(Vector(TypeClass.Floating), components, widths, -1L)

  private def integerOf(components: Vector[Long], widths: Vector[Long]): Predicate =
    Predicate.Shape(Vector(TypeClass.Integer), components, widths, -1L)

  private def relates(
      left: TypeRef,
      right: TypeRef,
      aspect: TypeAspect = TypeAspect.ComponentCount
  ): Predicate =
    Predicate.Relates(left, right, aspect, equal = true)

  private def sameOperand(instruction: String, index: Int, operand: String, quote: String): ExtInstRule =
    rule(instruction, index, operand, all(float, same), quote, "Type")

  private def integerOperand(instruction: String, index: Int, operand: String, quote: String): ExtInstRule =
    rule(instruction, index, operand, all(integer, sameShape), quote, "Type")

  private def unaryFloat(instruction: String, operand: String, shape: Predicate, classText: String): ExtInstRule =
    rule(
      instruction,
      0,
      operand,
      all(shape, same),
      s"The operand $operand must be a scalar or vector whose component type is $classText. " +
        s"Result Type and the type of $operand must be the same type.",
      "Type"
    )

  private val floatUnary: Vector[String] =
    Vector("Round", "RoundEven", "Trunc", "FSign", "Floor", "Ceil", "Fract", "InverseSqrt", "Normalize")

  private val float16Unary: Vector[(String, String)] = Vector(
    "Radians" -> "degrees",
    "Degrees" -> "radians",
    "Sin"     -> "x",
    "Cos"     -> "x",
    "Tan"     -> "x",
    "Asin"    -> "x",
    "Acos"    -> "x",
    "Atan"    -> "y_over_x",
    "Sinh"    -> "x",
    "Cosh"    -> "x",
    "Tanh"    -> "x",
    "Asinh"   -> "x",
    "Acosh"   -> "x",
    "Atanh"   -> "x",
    "Exp"     -> "x",
    "Log"     -> "x",
    "Exp2"    -> "x",
    "Log2"    -> "x"
  )

  private val float16Binary: Vector[(String, String, String, String)] =
    Vector(("Atan2", "y", "x", "x and y"), ("Pow", "x", "y", "x and y"))

  private val floatOperands: Vector[(String, Vector[String])] = Vector(
    "FMin"        -> Vector("x", "y"),
    "FMax"        -> Vector("x", "y"),
    "NMin"        -> Vector("x", "y"),
    "NMax"        -> Vector("x", "y"),
    "FMix"        -> Vector("x", "y", "a"),
    "SmoothStep"  -> Vector("edge0", "edge1", "x"),
    "Fma"         -> Vector("a", "b", "c"),
    "NClamp"      -> Vector("x", "minVal", "maxVal"),
    "Reflect"     -> Vector("I", "N"),
    "FaceForward" -> Vector("N", "I", "Nref")
  )

  private val floatOperandQuote: String =
    "The operands must all be a scalar or vector whose component type is floating-point. " +
      "Result Type and the type of all operands must be the same type."

  private def unaryRules: Vector[ExtInstRule] =
    floatUnary.map(instruction => unaryFloat(instruction, "x", float, "floating-point")) ++
      float16Unary.map { (instruction, operand) =>
        unaryFloat(instruction, operand, float16or32, "16-bit or 32-bit floating-point")
      }

  private def float16BinaryRules: Vector[ExtInstRule] =
    float16Binary.flatMap { (instruction, first, second, sentence) =>
      Vector(first, second).zipWithIndex.map { (operand, index) =>
        rule(
          instruction,
          index,
          operand,
          all(float16or32, same),
          s"The operand $sentence must be a scalar or vector whose component type is 16-bit or 32-bit " +
            "floating-point. Result Type and the type of all operands must be the same type.",
          "Type"
        )
      }
    }

  private def floatOperandRules: Vector[ExtInstRule] =
    floatOperands.flatMap { (instruction, names) =>
      names.zipWithIndex.map((name, index) => sameOperand(instruction, index, name, floatOperandQuote))
    }

  private def crossRules: Vector[ExtInstRule] =
    Vector(0, 1).map(index =>
      rule(
        "Cross",
        index,
        if (index == 0) "x" else "y",
        all(vectorOf(Vector(3L), Vector.empty), same),
        "All the operands must be vectors of 3 components of a floating-point type. " +
          "Result Type and the type of all operands must be the same type.",
        "Type"
      )
    )

  private val sameComponentType: String =
    "Result Type, the type of I, the type of N, and the type of eta must all have the same component type."

  private def refractRules: Vector[ExtInstRule] =
    Vector("I" -> 0, "N" -> 1).map { (operand, index) =>
      rule(
        "Refract",
        index,
        operand,
        float,
        "The type of I and N must be a scalar or vector with a floating-point component type.",
        "Type"
      )
    } ++ Vector(
      rule(
        "Refract",
        2,
        "eta",
        Predicate.Shape(Vector(TypeClass.Floating), Vector(1L), Vector.empty, -1L),
        "The type of eta must be a floating-point scalar.",
        "Type"
      )
    ) ++ Vector("I", "N", "eta").map(operand =>
      result(
        "Refract",
        relates(TypeRef.ResultScalar, TypeRef.OperandScalar(operand), TypeAspect.Type),
        sameComponentType,
        s"Component$operand"
      )
    )

  private def lengthRules: Vector[ExtInstRule] = Vector(
    rule(
      "Length",
      0,
      "x",
      float,
      "The operand x must be a scalar or vector whose component type is floating-point.",
      "Type"
    ),
    result(
      "Length",
      relates(TypeRef.Result, TypeRef.OperandScalar("x"), TypeAspect.Type),
      "Result Type must be a scalar of the same type as the component type of x.",
      "Scalar"
    )
  )

  private def distanceRules: Vector[ExtInstRule] =
    Vector("p0" -> 0, "p1" -> 1).map { (operand, index) =>
      rule(
        "Distance",
        index,
        operand,
        float,
        "The operands must all be a scalar or vector whose component type is floating-point.",
        "Type"
      )
    } ++ Vector("p0", "p1").map(operand =>
      result(
        "Distance",
        relates(TypeRef.Result, TypeRef.OperandScalar(operand), TypeAspect.Type),
        "Result Type must be a scalar of the same type as the component type of the operands.",
        s"Scalar$operand"
      )
    )

  private def matrixRules(instruction: String): Vector[ExtInstRule] = {
    val matrix = Predicate.ValueOf(Vector(TypeClass.Matrix))
    Vector(
      rule(instruction, 0, "x", matrix, "The operand x must be a square matrix.", "Matrix"),
      rule(
        instruction,
        0,
        "x",
        Predicate.Implies(matrix, relates(TypeRef.Operand("x"), TypeRef.OperandComponent("x"))),
        "The operand x must be a square matrix.",
        "Square"
      )
    )
  }

  private def determinantRules: Vector[ExtInstRule] =
    matrixRules("Determinant") :+ result(
      "Determinant",
      relates(TypeRef.Result, TypeRef.OperandScalar("x"), TypeAspect.Type),
      "Result Type must be the same type as the component type in the columns of x.",
      "Component"
    )

  private def matrixInverseRules: Vector[ExtInstRule] =
    matrixRules("MatrixInverse") :+ rule(
      "MatrixInverse",
      0,
      "x",
      same,
      "Result Type and the type of x must be the same type.",
      "SameType"
    )

  private val modfQuote: String =
    "Result Type, the type of x, and the type i points to must all be the same type and have a floating-point " +
      "component type."

  private def modfRules: Vector[ExtInstRule] = Vector(
    rule(
      "Modf",
      0,
      "x",
      float,
      "The operand x must be a scalar or vector whose component type is floating-point.",
      "Type"
    ),
    rule(
      "Modf",
      1,
      "i",
      Predicate.Pointer(Vector.empty, Vector.empty),
      "The operand i must have a pointer type.",
      "Pointer"
    ),
    result("Modf", relates(TypeRef.Result, TypeRef.Operand("x"), TypeAspect.Type), modfQuote, "SameX"),
    result("Modf", relates(TypeRef.Result, TypeRef.OperandPointee("i"), TypeAspect.Type), modfQuote, "SamePointee"),
    result("Modf", float, modfQuote, "Component")
  )

  private val structOfTwo = Predicate.TypeOf(
    Vector(TypeClass.StructOf(2L, TypeClass.OneOf(Vector(TypeClass.Scalar, TypeClass.Vector))))
  )

  private def modfStructRules: Vector[ExtInstRule] = Vector(
    rule(
      "ModfStruct",
      0,
      "x",
      float,
      "The operand x must be a scalar or vector whose component type is floating-point.",
      "Type"
    ),
    result("ModfStruct", structOfTwo, "Result Type must be an OpTypeStruct with two members.", "Struct"),
    result(
      "ModfStruct",
      relates(TypeRef.ResultStructMember(0), TypeRef.Operand("x"), TypeAspect.Type),
      "The two members of the returned struct and x must all be the same type.",
      "Member0"
    ),
    result(
      "ModfStruct",
      relates(TypeRef.ResultStructMember(1), TypeRef.Operand("x"), TypeAspect.Type),
      "The two members of the returned struct and x must all be the same type.",
      "Member1"
    )
  )

  private val expPointerQuote: String =
    "The exp operand must be a pointer to a scalar or vector with integer component type, with 32-bit component width."

  private def frexpRules: Vector[ExtInstRule] = Vector(
    rule(
      "Frexp",
      0,
      "x",
      float,
      "The operand x must be a scalar or vector whose component type is floating-point.",
      "Type"
    ),
    rule("Frexp", 1, "exp", Predicate.Pointer(Vector.empty, Vector.empty), expPointerQuote, "Pointer"),
    rule(
      "Frexp",
      1,
      "exp",
      Predicate.TypeShape(TypeRef.OperandPointee("exp"), Vector(TypeClass.Integer), Vector.empty, Vector(32L), -1L),
      expPointerQuote,
      "Integer"
    ),
    rule(
      "Frexp",
      1,
      "exp",
      relates(TypeRef.OperandPointee("exp"), TypeRef.Operand("x")),
      "The number of components in x and what exp points to must be the same.",
      "Components"
    ),
    result(
      "Frexp",
      relates(TypeRef.Result, TypeRef.Operand("x"), TypeAspect.Type),
      "Result Type must be the same type as the type of x.",
      "SameType"
    )
  )

  private def frexpStructRules: Vector[ExtInstRule] = Vector(
    rule(
      "FrexpStruct",
      0,
      "x",
      float,
      "The operand x must be a scalar or vector whose component type is floating-point.",
      "Type"
    ),
    result("FrexpStruct", structOfTwo, "Result Type must be an OpTypeStruct with two members.", "Struct"),
    result(
      "FrexpStruct",
      relates(TypeRef.ResultStructMember(0), TypeRef.Operand("x"), TypeAspect.Type),
      "Member 0 must have the same type as the type of x.",
      "Member0"
    ),
    result(
      "FrexpStruct",
      Predicate.TypeShape(
        TypeRef.ResultStructMember(1),
        Vector(TypeClass.Integer),
        Vector.empty,
        Vector(32L),
        -1L
      ),
      "Member 1 must be a scalar or vector with integer component type, with 32-bit component width.",
      "Member1"
    ),
    result(
      "FrexpStruct",
      relates(TypeRef.ResultStructMember(1), TypeRef.Operand("x")),
      "These two members and x must have the same number of components.",
      "Components"
    )
  )

  private def ldexpRules: Vector[ExtInstRule] = Vector(
    rule(
      "Ldexp",
      0,
      "x",
      float,
      "The operand x must be a scalar or vector whose component type is floating-point.",
      "Type"
    ),
    rule(
      "Ldexp",
      1,
      "exp",
      integer,
      "The exp operand must be a scalar or vector with integer component type.",
      "Type"
    ),
    rule(
      "Ldexp",
      1,
      "exp",
      relates(TypeRef.Operand("exp"), TypeRef.Operand("x")),
      "The number of components in x and exp must be the same.",
      "Components"
    ),
    result(
      "Ldexp",
      relates(TypeRef.Result, TypeRef.Operand("x"), TypeAspect.Type),
      "Result Type must be the same type as the type of x.",
      "SameType"
    )
  )

  private val packShapes: Vector[(String, Long, Boolean)] = Vector(
    ("PackUnorm4x8", 4L, true),
    ("PackSnorm2x16", 2L, true),
    ("PackUnorm2x16", 2L, true),
    ("PackHalf2x16", 2L, true),
    ("PackDouble2x32", 2L, false)
  )

  private def packRules: Vector[ExtInstRule] =
    packShapes.flatMap { (instruction, components, floating) =>
      val (valueShape, resultShape, valueText, resultText) =
        if (floating)
          (
            vectorOf(Vector(components), Vector(32L)),
            integerOf(Vector(1L), Vector(32L)),
            "floating-point",
            "Result Type must be a 32-bit integer type."
          )
        else
          (
            integerOf(Vector(components), Vector(32L)),
            vectorOf(Vector(1L), Vector(64L)),
            "integer",
            "Result Type must be a 64-bit floating-point scalar."
          )
      Vector(
        rule(
          instruction,
          0,
          "v",
          valueShape,
          s"The v operand must be a vector of $components components whose type is a 32-bit $valueText.",
          "Type"
        ),
        result(instruction, resultShape, resultText, "ResultType")
      )
    }

  private val unpackShapes: Vector[(String, String, Long, Boolean)] = Vector(
    ("UnpackSnorm2x16", "p", 2L, true),
    ("UnpackUnorm2x16", "p", 2L, true),
    ("UnpackHalf2x16", "v", 2L, true),
    ("UnpackSnorm4x8", "p", 4L, true),
    ("UnpackUnorm4x8", "p", 4L, true),
    ("UnpackDouble2x32", "v", 2L, false)
  )

  private def unpackRules: Vector[ExtInstRule] =
    unpackShapes.flatMap { (instruction, operand, components, floating) =>
      val (valueShape, valueText) =
        if (floating)
          (integerOf(Vector(1L), Vector(32L)), s"The $operand operand must be a scalar with 32-bit integer type.")
        else
          (vectorOf(Vector(1L), Vector(64L)), "The v operand must be a scalar whose type is 64-bit floating point.")
      val value      = rule(instruction, 0, operand, valueShape, valueText, "Type")
      val resultRule =
        if (instruction == "UnpackDouble2x32") Vector.empty
        else
          Vector(
            result(
              instruction,
              vectorOf(Vector(components), Vector(32L)),
              s"Result Type must be a vector of $components components whose type is 32-bit floating point.",
              "ResultType"
            )
          )
      value +: resultRule
    }

  private val integerUnary: Vector[(String, String)] =
    Vector("SSign" -> "x", "FindILsb" -> "Value", "FindSMsb" -> "Value", "FindUMsb" -> "Value")

  private def integerUnaryRules: Vector[ExtInstRule] =
    integerUnary.flatMap { (instruction, operand) =>
      val quote =
        s"Result Type and the type of $operand must both be integer scalar or integer vector types. " +
          "Result Type and operand types must have the same number of components with the same component width."
      Vector(
        result(instruction, integer, quote, "Integer"),
        integerOperand(instruction, 0, operand, quote)
      )
    }

  private val integerBinary: Vector[String] = Vector("UMin", "SMin", "UMax", "SMax")

  private def integerBinaryRules: Vector[ExtInstRule] =
    integerBinary.flatMap { instruction =>
      val quote =
        "Result Type and the type of x and y must both be integer scalar or integer vector types. " +
          "Result Type and operand types must have the same number of components with the same component width."
      Vector(result(instruction, integer, quote, "Integer")) ++
        Vector("x", "y").zipWithIndex.map((operand, index) => integerOperand(instruction, index, operand, quote))
    }

  private def integerClampRules: Vector[ExtInstRule] =
    Vector("UClamp", "SClamp").flatMap { instruction =>
      val quote =
        "Result Type and the type of the operands must both be integer scalar or integer vector types. " +
          "Result Type and operand types must have the same number of components with the same component width."
      Vector(result(instruction, integer, quote, "Integer")) ++
        Vector("x", "minVal", "maxVal").zipWithIndex.map((operand, index) =>
          integerOperand(instruction, index, operand, quote)
        )
    }

  private def interpolateRules: Vector[(String, Vector[ExtInstRule])] = Vector(
    "InterpolateAtCentroid" -> Vector.empty,
    "InterpolateAtSample"   -> Vector(
      rule(
        "InterpolateAtSample",
        1,
        "sample",
        Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector(32L), -1L),
        "The sample operand must be a scalar 32-bit integer.",
        "Type"
      )
    ),
    "InterpolateAtOffset" -> Vector(
      rule(
        "InterpolateAtOffset",
        1,
        "offset",
        Predicate.Shape(Vector(TypeClass.Floating), Vector(2L), Vector(32L), -1L),
        "The offset operand must be a vector of 2 components of 32-bit floating-point type.",
        "Type"
      )
    )
  ).map { (instruction, extra) =>
    val common = Vector(
      rule(
        instruction,
        0,
        "interpolant",
        Predicate.Pointer(Vector("Input"), Vector.empty),
        "The operand interpolant must be a pointer to the Input Storage Class.",
        "Storage"
      ),
      rule(
        instruction,
        0,
        "interpolant",
        Predicate.TypeShape(
          TypeRef.OperandPointee("interpolant"),
          Vector(TypeClass.Floating),
          Vector.empty,
          Vector(32L),
          -1L
        ),
        "The operand interpolant must be a pointer to a scalar or vector whose component type is 32-bit floating-point.",
        "Pointee"
      ),
      result(
        instruction,
        Predicate.Relation(SPIRVRules.TypeRelation.SameAsPointeeOf(4)),
        "Result Type and the type that interpolant points to must be the same type.",
        "SameType"
      )
    )
    instruction -> (common ++ extra)
  }

  val extended: Vector[(String, Vector[ExtInstRule])] = Vector(
    "extendedGlslOperands" -> (
      unaryRules ++
        float16BinaryRules ++
        floatOperandRules ++
        crossRules ++
        refractRules ++
        lengthRules ++
        distanceRules ++
        determinantRules ++
        matrixInverseRules ++
        modfRules ++
        modfStructRules ++
        frexpRules ++
        frexpStructRules ++
        ldexpRules ++
        packRules ++
        unpackRules ++
        integerUnaryRules ++
        integerBinaryRules ++
        integerClampRules ++
        interpolateRules.flatMap(_._2)
    )
  )
}
