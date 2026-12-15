package net.kurobako.gemstone.isa.spirv

import assembly.*
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.testing.*

object ExtInstRuleCases {

  final case class Witness(
      prefix: String,
      operands: Vector[String],
      suffix: String,
      environment: Validation.Environment = Validation.Environment.VulkanCompute
  ) {
    def text(values: Vector[String]): String =
      s"$prefix${values(1)} = OpExtInst ${values(0)} ${values(2)} ${values(3)} " +
        s"${values.drop(4).mkString(" ")}$suffix"
  }

  final case class Case(
      witness: String,
      changes: Vector[(Int, String)],
      expected: Vector[String],
      environment: Validation.Environment = Validation.Environment.VulkanCompute
  )

  private val suffix = "\nOpReturn\nOpFunctionEnd\n"

  private val glslBase =
    """%void = OpTypeVoid
      |%fn = OpTypeFunction %void
      |%int = OpTypeInt 32 0
      |%long = OpTypeInt 64 0
      |%float = OpTypeFloat 32
      |%double = OpTypeFloat 64
      |%v2int = OpTypeVector %int 2
      |%v4int = OpTypeVector %int 4
      |%v2float = OpTypeVector %float 2
      |%v3float = OpTypeVector %float 3
      |%v4float = OpTypeVector %float 4
      |%v2double = OpTypeVector %double 2
      |%v2dval = OpUndef %v2double
      |%mat = OpTypeMatrix %v4float 4
      |%mat24 = OpTypeMatrix %v2float 4
      |%struct2 = OpTypeStruct %float %float
      |%struct2i = OpTypeStruct %float %int
      |%struct2l = OpTypeStruct %float %long
      |%struct2vi = OpTypeStruct %float %v2int
      |%fptr = OpTypePointer Function %float
      |%iptr = OpTypePointer Function %int
      |%lptr = OpTypePointer Function %long
      |%v2iptr = OpTypePointer Function %v2int
      |%inptr = OpTypePointer Input %float
      |%indptr = OpTypePointer Input %double
      |%iniptr = OpTypePointer Input %int
      |%invecptr = OpTypePointer Input %v4float
      |%one = OpConstant %int 1
      |%lone = OpConstant %long 1
      |%fval = OpConstant %float 1.0
      |%dval = OpConstant %double 1.0
      |%v2ival = OpUndef %v2int
      |%v4ival = OpUndef %v4int
      |%v2fval = OpUndef %v2float
      |%v3fval = OpUndef %v3float
      |%v4fval = OpUndef %v4float
      |%matval = OpUndef %mat
      |%mat24val = OpUndef %mat24
      |%fptrval = OpUndef %fptr
      |%iptrval = OpUndef %iptr
      |%lptrval = OpUndef %lptr
      |%v2iptrval = OpUndef %v2iptr
      |%inptrval = OpUndef %inptr
      |%indptrval = OpUndef %indptr
      |%iniptrval = OpUndef %iniptr
      |%invecptrval = OpUndef %invecptr
      |""".stripMargin

  private val glslPrefix =
    s"""%glsl = OpExtInstImport "GLSL.std.450"
       |$glslBase%main = OpFunction %void None %fn
       |%entry = OpLabel
       |""".stripMargin

  private def glsl(resultType: String, instruction: String, operands: String*): Witness =
    Witness(glslPrefix, Vector(resultType, "%r", "%glsl", instruction) ++ operands, suffix)

  private[spirv] val witnesses: Map[String, Witness] = {
    val unary =
      Vector("Round", "RoundEven", "Trunc", "FSign", "Floor", "Ceil", "Fract", "InverseSqrt", "Normalize") ++
        Vector(
          "Radians",
          "Degrees",
          "Sin",
          "Cos",
          "Tan",
          "Asin",
          "Acos",
          "Atan",
          "Sinh",
          "Cosh",
          "Tanh",
          "Asinh",
          "Acosh",
          "Atanh",
          "Exp",
          "Log",
          "Exp2",
          "Log2"
        )
    val binary16 = Vector("Atan2", "Pow")
    val operands = Vector(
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
    val existing = Map(
      "FAbs"             -> glsl("%float", "FAbs", "%fval"),
      "SAbs"             -> glsl("%int", "SAbs", "%one"),
      "Sqrt"             -> glsl("%float", "Sqrt", "%fval"),
      "PackSnorm4x8"     -> glsl("%int", "PackSnorm4x8", "%v4fval"),
      "UnpackDouble2x32" -> glsl("%v2int", "UnpackDouble2x32", "%dval"),
      "FClamp"           -> glsl("%float", "FClamp", "%fval", "%fval", "%fval"),
      "Step"             -> glsl("%float", "Step", "%fval", "%fval")
    )
    existing ++
      unary.map(name => name -> glsl("%float", name, "%fval")).toMap ++
      binary16.map(name => name -> glsl("%float", name, "%fval", "%fval")).toMap ++
      operands.map((name, names) => name -> glsl("%float", name, names.map(_ => "%fval")*)).toMap ++ Map(
        "Round.vector"                 -> glsl("%v4float", "Round", "%v4fval"),
        "Radians.vector"               -> glsl("%v4float", "Radians", "%v4fval"),
        "Cross"                        -> glsl("%v3float", "Cross", "%v3fval", "%v3fval"),
        "Refract"                      -> glsl("%v4float", "Refract", "%v4fval", "%v4fval", "%fval"),
        "Refract.scalar"               -> glsl("%float", "Refract", "%fval", "%fval", "%fval"),
        "Length"                       -> glsl("%float", "Length", "%v4fval"),
        "Distance"                     -> glsl("%float", "Distance", "%v4fval", "%v4fval"),
        "Determinant"                  -> glsl("%float", "Determinant", "%matval"),
        "MatrixInverse"                -> glsl("%mat", "MatrixInverse", "%matval"),
        "Modf"                         -> glsl("%float", "Modf", "%fval", "%fptrval"),
        "ModfStruct"                   -> glsl("%struct2", "ModfStruct", "%fval"),
        "Frexp"                        -> glsl("%float", "Frexp", "%fval", "%iptrval"),
        "FrexpStruct"                  -> glsl("%struct2i", "FrexpStruct", "%fval"),
        "Ldexp"                        -> glsl("%float", "Ldexp", "%fval", "%one"),
        "PackUnorm4x8"                 -> glsl("%int", "PackUnorm4x8", "%v4fval"),
        "PackSnorm2x16"                -> glsl("%int", "PackSnorm2x16", "%v2fval"),
        "PackUnorm2x16"                -> glsl("%int", "PackUnorm2x16", "%v2fval"),
        "PackHalf2x16"                 -> glsl("%int", "PackHalf2x16", "%v2fval"),
        "PackDouble2x32"               -> glsl("%double", "PackDouble2x32", "%v2ival"),
        "UnpackSnorm2x16"              -> glsl("%v2float", "UnpackSnorm2x16", "%one"),
        "UnpackUnorm2x16"              -> glsl("%v2float", "UnpackUnorm2x16", "%one"),
        "UnpackHalf2x16"               -> glsl("%v2float", "UnpackHalf2x16", "%one"),
        "UnpackSnorm4x8"               -> glsl("%v4float", "UnpackSnorm4x8", "%one"),
        "UnpackUnorm4x8"               -> glsl("%v4float", "UnpackUnorm4x8", "%one"),
        "SSign"                        -> glsl("%int", "SSign", "%one"),
        "FindILsb"                     -> glsl("%int", "FindILsb", "%one"),
        "FindSMsb"                     -> glsl("%int", "FindSMsb", "%one"),
        "FindUMsb"                     -> glsl("%int", "FindUMsb", "%one"),
        "SSign.vector"                 -> glsl("%v2int", "SSign", "%v2ival"),
        "UMin"                         -> glsl("%int", "UMin", "%one", "%one"),
        "SMin"                         -> glsl("%int", "SMin", "%one", "%one"),
        "UMax"                         -> glsl("%int", "UMax", "%one", "%one"),
        "SMax"                         -> glsl("%int", "SMax", "%one", "%one"),
        "UClamp"                       -> glsl("%int", "UClamp", "%one", "%one", "%one"),
        "SClamp"                       -> glsl("%int", "SClamp", "%one", "%one", "%one"),
        "InterpolateAtCentroid"        -> glsl("%float", "InterpolateAtCentroid", "%inptrval"),
        "InterpolateAtSample"          -> glsl("%float", "InterpolateAtSample", "%inptrval", "%one"),
        "InterpolateAtOffset"          -> glsl("%float", "InterpolateAtOffset", "%inptrval", "%v2fval"),
        "InterpolateAtCentroid.vector" -> glsl("%v4float", "InterpolateAtCentroid", "%invecptrval")
      )
  }

  private def rule(instruction: String, operand: String, detail: String = "Type"): String =
    s"GLSL.std.450.$instruction.$operand.$detail"

  private def broken(instruction: String, operand: String, index: Int, breaking: String): Case =
    Case(instruction, Vector(index -> breaking), Vector(rule(instruction, operand)))

  private[spirv] val cases: Vector[Case] = {
    val floatUnary =
      Vector("Round", "RoundEven", "Trunc", "FSign", "Floor", "Ceil", "Fract", "InverseSqrt", "Normalize")
    val float16Unary = Vector(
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
    val float16Binary = Vector(("Atan2", "y", "x"), ("Pow", "x", "y"))
    val operands      = Vector(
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
    val existing = Vector(
      Case("FAbs", Vector(4 -> "%one"), Vector(rule("FAbs", "x", "Component"), rule("FAbs", "x", "SameType"))),
      Case("FAbs", Vector(4 -> "%v2fval"), Vector(rule("FAbs", "x", "SameType"))),
      Case("SAbs", Vector(0 -> "%float"), Vector(rule("SAbs", "ResultType", "Integer"))),
      Case("SAbs", Vector(4 -> "%fval"), Vector(rule("SAbs", "x", "Integer"))),
      Case("SAbs", Vector(4 -> "%lone"), Vector(rule("SAbs", "x", "SameShape"))),
      Case("Sqrt", Vector(4 -> "%one"), Vector(rule("Sqrt", "x", "Component"), rule("Sqrt", "x", "SameType"))),
      Case("Sqrt", Vector(4 -> "%v2fval"), Vector(rule("Sqrt", "x", "SameType"))),
      Case("PackSnorm4x8", Vector(4 -> "%v2fval"), Vector(rule("PackSnorm4x8", "v", "Components"))),
      Case("PackSnorm4x8", Vector(0 -> "%long"), Vector(rule("PackSnorm4x8", "ResultType", "ResultType"))),
      Case("UnpackDouble2x32", Vector(0 -> "%v4int"), Vector(rule("UnpackDouble2x32", "ResultType", "ResultType"))),
      Case("FClamp", Vector(4 -> "%one"), Vector(rule("FClamp", "x"))),
      Case("FClamp", Vector(5 -> "%one"), Vector(rule("FClamp", "minVal"))),
      Case("FClamp", Vector(6 -> "%one"), Vector(rule("FClamp", "maxVal"))),
      Case("Step", Vector(4 -> "%one"), Vector(rule("Step", "edge"))),
      Case("Step", Vector(5 -> "%one"), Vector(rule("Step", "x")))
    )
    existing ++
      floatUnary.map(name => broken(name, "x", 4, "%one")) ++
      float16Unary.map((name, operand) => broken(name, operand, 4, "%dval")) ++
      float16Binary.flatMap { (name, first, second) =>
        Vector(broken(name, first, 4, "%one"), broken(name, second, 5, "%one"))
      } ++
      operands.flatMap { (name, names) =>
        names.zipWithIndex.map((operand, index) => broken(name, operand, 4 + index, "%one"))
      } ++ Vector(
        Case("Round.vector", Vector(4 -> "%one"), Vector(rule("Round", "x"))),
        Case("Round.vector", Vector(4 -> "%v2fval"), Vector(rule("Round", "x"))),
        Case("Radians.vector", Vector(4 -> "%dval"), Vector(rule("Radians", "degrees"))),
        Case("Cross", Vector(4 -> "%v4fval"), Vector(rule("Cross", "x"))),
        Case("Cross", Vector(4 -> "%v4ival"), Vector(rule("Cross", "x"))),
        Case("Cross", Vector(0 -> "%v4float"), Vector(rule("Cross", "x"), rule("Cross", "y"))),
        Case("Refract", Vector(4 -> "%one"), Vector(rule("Refract", "I"), rule("Refract", "ResultType", "ComponentI"))),
        Case("Refract", Vector(6 -> "%v2fval"), Vector(rule("Refract", "eta"))),
        Case(
          "Refract.scalar",
          Vector(4 -> "%v2dval"),
          Vector(rule("Refract", "ResultType", "ComponentI"))
        ),
        Case("Length", Vector(0 -> "%v2float"), Vector(rule("Length", "ResultType", "Scalar"))),
        Case("Length", Vector(4 -> "%one"), Vector(rule("Length", "x"), rule("Length", "ResultType", "Scalar"))),
        Case(
          "Distance",
          Vector(0 -> "%v2float"),
          Vector(rule("Distance", "ResultType", "Scalarp0"), rule("Distance", "ResultType", "Scalarp1"))
        ),
        Case(
          "Distance",
          Vector(5 -> "%one"),
          Vector(rule("Distance", "p1"), rule("Distance", "ResultType", "Scalarp1"))
        ),
        Case("Determinant", Vector(4 -> "%v4fval"), Vector(rule("Determinant", "x", "Matrix"))),
        Case("Determinant", Vector(4 -> "%mat24val"), Vector(rule("Determinant", "x", "Square"))),
        Case(
          "Determinant",
          Vector(4 -> "%one"),
          Vector(rule("Determinant", "x", "Matrix"), rule("Determinant", "ResultType", "Component"))
        ),
        Case("Determinant", Vector(0 -> "%v2float"), Vector(rule("Determinant", "ResultType", "Component"))),
        Case(
          "MatrixInverse",
          Vector(4 -> "%mat24val"),
          Vector(rule("MatrixInverse", "x", "Square"), rule("MatrixInverse", "x", "SameType"))
        ),
        Case(
          "MatrixInverse",
          Vector(4 -> "%v4fval"),
          Vector(rule("MatrixInverse", "x", "Matrix"), rule("MatrixInverse", "x", "SameType"))
        ),
        Case("MatrixInverse", Vector(0 -> "%mat24"), Vector(rule("MatrixInverse", "x", "SameType"))),
        Case("Modf", Vector(4 -> "%one"), Vector(rule("Modf", "x"), rule("Modf", "ResultType", "SameX"))),
        Case("Modf", Vector(5 -> "%fval"), Vector(rule("Modf", "i", "Pointer"))),
        Case(
          "Modf",
          Vector(0 -> "%v2float"),
          Vector(rule("Modf", "ResultType", "SameX"), rule("Modf", "ResultType", "SamePointee"))
        ),
        Case(
          "ModfStruct",
          Vector(4 -> "%one"),
          Vector(
            rule("ModfStruct", "x"),
            rule("ModfStruct", "ResultType", "Member0"),
            rule("ModfStruct", "ResultType", "Member1")
          )
        ),
        Case("ModfStruct", Vector(0 -> "%struct2i"), Vector(rule("ModfStruct", "ResultType", "Member1"))),
        Case("ModfStruct", Vector(0 -> "%v2float"), Vector(rule("ModfStruct", "ResultType", "Struct"))),
        Case(
          "Frexp",
          Vector(4 -> "%one"),
          Vector(rule("Frexp", "x"), rule("Frexp", "ResultType", "SameType"))
        ),
        Case("Frexp", Vector(5 -> "%fptrval"), Vector(rule("Frexp", "exp", "Integer"))),
        Case("Frexp", Vector(5 -> "%lptrval"), Vector(rule("Frexp", "exp", "Integer"))),
        Case("Frexp", Vector(5 -> "%v2iptrval"), Vector(rule("Frexp", "exp", "Components"))),
        Case("Frexp", Vector(5 -> "%one"), Vector(rule("Frexp", "exp", "Pointer"))),
        Case("Frexp", Vector(0 -> "%v2float"), Vector(rule("Frexp", "ResultType", "SameType"))),
        Case("FrexpStruct", Vector(0 -> "%struct2l"), Vector(rule("FrexpStruct", "ResultType", "Member1"))),
        Case("FrexpStruct", Vector(0 -> "%struct2vi"), Vector(rule("FrexpStruct", "ResultType", "Components"))),
        Case("FrexpStruct", Vector(0 -> "%v2float"), Vector(rule("FrexpStruct", "ResultType", "Struct"))),
        Case(
          "FrexpStruct",
          Vector(4 -> "%v2fval"),
          Vector(rule("FrexpStruct", "ResultType", "Member0"), rule("FrexpStruct", "ResultType", "Components"))
        ),
        Case("Ldexp", Vector(5 -> "%fval"), Vector(rule("Ldexp", "exp"))),
        Case("Ldexp", Vector(5 -> "%v2ival"), Vector(rule("Ldexp", "exp", "Components"))),
        Case("Ldexp", Vector(4 -> "%one"), Vector(rule("Ldexp", "x"), rule("Ldexp", "ResultType", "SameType"))),
        Case("Ldexp", Vector(0 -> "%v2float"), Vector(rule("Ldexp", "ResultType", "SameType"))),
        Case("PackUnorm4x8", Vector(4 -> "%v2fval"), Vector(rule("PackUnorm4x8", "v"))),
        Case("PackUnorm4x8", Vector(0 -> "%long"), Vector(rule("PackUnorm4x8", "ResultType", "ResultType"))),
        Case("PackSnorm2x16", Vector(4 -> "%v4fval"), Vector(rule("PackSnorm2x16", "v"))),
        Case("PackUnorm2x16", Vector(0 -> "%long"), Vector(rule("PackUnorm2x16", "ResultType", "ResultType"))),
        Case("PackHalf2x16", Vector(4 -> "%v4ival"), Vector(rule("PackHalf2x16", "v"))),
        Case("PackDouble2x32", Vector(4 -> "%v2fval"), Vector(rule("PackDouble2x32", "v"))),
        Case("PackDouble2x32", Vector(0 -> "%int"), Vector(rule("PackDouble2x32", "ResultType", "ResultType"))),
        Case("UnpackSnorm2x16", Vector(4 -> "%fval"), Vector(rule("UnpackSnorm2x16", "p"))),
        Case("UnpackSnorm2x16", Vector(0 -> "%v4float"), Vector(rule("UnpackSnorm2x16", "ResultType", "ResultType"))),
        Case("UnpackUnorm2x16", Vector(0 -> "%v4float"), Vector(rule("UnpackUnorm2x16", "ResultType", "ResultType"))),
        Case("UnpackHalf2x16", Vector(4 -> "%fval"), Vector(rule("UnpackHalf2x16", "v"))),
        Case("UnpackSnorm4x8", Vector(4 -> "%v2ival"), Vector(rule("UnpackSnorm4x8", "p"))),
        Case("UnpackUnorm4x8", Vector(0 -> "%v2float"), Vector(rule("UnpackUnorm4x8", "ResultType", "ResultType"))),
        Case("SSign", Vector(4 -> "%fval"), Vector(rule("SSign", "x"))),
        Case("SSign", Vector(4 -> "%lone"), Vector(rule("SSign", "x"))),
        Case("SSign.vector", Vector(4 -> "%v4ival"), Vector(rule("SSign", "x"))),
        Case("SSign.vector", Vector(0 -> "%long"), Vector(rule("SSign", "x"))),
        Case("SSign", Vector(0 -> "%float"), Vector(rule("SSign", "ResultType", "Integer"))),
        Case("FindILsb", Vector(4 -> "%fval"), Vector(rule("FindILsb", "Value"))),
        Case("FindSMsb", Vector(4 -> "%lone"), Vector(rule("FindSMsb", "Value"))),
        Case("FindUMsb", Vector(0 -> "%float"), Vector(rule("FindUMsb", "ResultType", "Integer"))),
        Case("UMin", Vector(4 -> "%lone"), Vector(rule("UMin", "x"))),
        Case("UMin", Vector(4 -> "%v2ival"), Vector(rule("UMin", "x"))),
        Case("UMin", Vector(0 -> "%long"), Vector(rule("UMin", "x"), rule("UMin", "y"))),
        Case("SMin", Vector(5 -> "%v2ival"), Vector(rule("SMin", "y"))),
        Case("UMax", Vector(4 -> "%fval"), Vector(rule("UMax", "x"))),
        Case("SMax", Vector(5 -> "%fval"), Vector(rule("SMax", "y"))),
        Case("UClamp", Vector(4 -> "%lone"), Vector(rule("UClamp", "x"))),
        Case("SClamp", Vector(5 -> "%v2ival"), Vector(rule("SClamp", "minVal"))),
        Case(
          "InterpolateAtCentroid",
          Vector(4 -> "%fptrval"),
          Vector(rule("InterpolateAtCentroid", "interpolant", "Storage"))
        ),
        Case(
          "InterpolateAtCentroid",
          Vector(4 -> "%indptrval"),
          Vector(
            rule("InterpolateAtCentroid", "interpolant", "Pointee"),
            rule("InterpolateAtCentroid", "ResultType", "SameType")
          )
        ),
        Case(
          "InterpolateAtCentroid",
          Vector(4 -> "%iniptrval"),
          Vector(
            rule("InterpolateAtCentroid", "interpolant", "Pointee"),
            rule("InterpolateAtCentroid", "ResultType", "SameType")
          )
        ),
        Case(
          "InterpolateAtCentroid",
          Vector(0 -> "%v2float"),
          Vector(rule("InterpolateAtCentroid", "ResultType", "SameType"))
        ),
        Case("InterpolateAtSample", Vector(5 -> "%fval"), Vector(rule("InterpolateAtSample", "sample"))),
        Case("InterpolateAtOffset", Vector(5 -> "%v3fval"), Vector(rule("InterpolateAtOffset", "offset"))),
        Case(
          "InterpolateAtCentroid.vector",
          Vector(4 -> "%inptrval"),
          Vector(rule("InterpolateAtCentroid", "ResultType", "SameType"))
        ),
        Case(
          "Distance",
          Vector(4 -> "%one"),
          Vector(rule("Distance", "p0"), rule("Distance", "ResultType", "Scalarp0"))
        ),
        Case("FindILsb", Vector(0 -> "%float"), Vector(rule("FindILsb", "ResultType", "Integer"))),
        Case("FindSMsb", Vector(0 -> "%float"), Vector(rule("FindSMsb", "ResultType", "Integer"))),
        Case("FindUMsb", Vector(4 -> "%fval"), Vector(rule("FindUMsb", "Value"))),
        Case(
          "FrexpStruct",
          Vector(4 -> "%one"),
          Vector(rule("FrexpStruct", "x"), rule("FrexpStruct", "ResultType", "Member0"))
        ),
        Case(
          "InterpolateAtOffset",
          Vector(4 -> "%fptrval"),
          Vector(rule("InterpolateAtOffset", "interpolant", "Storage"))
        ),
        Case(
          "InterpolateAtOffset",
          Vector(4 -> "%indptrval"),
          Vector(
            rule("InterpolateAtOffset", "interpolant", "Pointee"),
            rule("InterpolateAtOffset", "ResultType", "SameType")
          )
        ),
        Case(
          "InterpolateAtOffset",
          Vector(0 -> "%v2float"),
          Vector(rule("InterpolateAtOffset", "ResultType", "SameType"))
        ),
        Case(
          "InterpolateAtSample",
          Vector(4 -> "%fptrval"),
          Vector(rule("InterpolateAtSample", "interpolant", "Storage"))
        ),
        Case(
          "InterpolateAtSample",
          Vector(4 -> "%indptrval"),
          Vector(
            rule("InterpolateAtSample", "interpolant", "Pointee"),
            rule("InterpolateAtSample", "ResultType", "SameType")
          )
        ),
        Case(
          "InterpolateAtSample",
          Vector(0 -> "%v2float"),
          Vector(rule("InterpolateAtSample", "ResultType", "SameType"))
        ),
        Case(
          "Modf",
          Vector(0 -> "%int"),
          Vector(
            rule("Modf", "ResultType", "Component"),
            rule("Modf", "ResultType", "SameX"),
            rule("Modf", "ResultType", "SamePointee")
          )
        ),
        Case("PackHalf2x16", Vector(0 -> "%long"), Vector(rule("PackHalf2x16", "ResultType", "ResultType"))),
        Case("PackSnorm2x16", Vector(0 -> "%long"), Vector(rule("PackSnorm2x16", "ResultType", "ResultType"))),
        Case("PackUnorm2x16", Vector(4 -> "%v4fval"), Vector(rule("PackUnorm2x16", "v"))),
        Case("Refract", Vector(5 -> "%one"), Vector(rule("Refract", "N"), rule("Refract", "ResultType", "ComponentN"))),
        Case("Refract", Vector(5 -> "%v2dval"), Vector(rule("Refract", "ResultType", "ComponentN"))),
        Case("Refract", Vector(6 -> "%dval"), Vector(rule("Refract", "ResultType", "Componenteta"))),
        Case("SClamp", Vector(0 -> "%float"), Vector(rule("SClamp", "ResultType", "Integer"))),
        Case("SClamp", Vector(4 -> "%fval"), Vector(rule("SClamp", "x"))),
        Case("SClamp", Vector(6 -> "%fval"), Vector(rule("SClamp", "maxVal"))),
        Case("SMax", Vector(0 -> "%float"), Vector(rule("SMax", "ResultType", "Integer"))),
        Case("SMax", Vector(4 -> "%fval"), Vector(rule("SMax", "x"))),
        Case("SMin", Vector(0 -> "%float"), Vector(rule("SMin", "ResultType", "Integer"))),
        Case("SMin", Vector(4 -> "%fval"), Vector(rule("SMin", "x"))),
        Case("UClamp", Vector(0 -> "%float"), Vector(rule("UClamp", "ResultType", "Integer"))),
        Case("UClamp", Vector(5 -> "%fval"), Vector(rule("UClamp", "minVal"))),
        Case("UClamp", Vector(6 -> "%fval"), Vector(rule("UClamp", "maxVal"))),
        Case("UMax", Vector(0 -> "%float"), Vector(rule("UMax", "ResultType", "Integer"))),
        Case("UMax", Vector(5 -> "%fval"), Vector(rule("UMax", "y"))),
        Case("UMin", Vector(0 -> "%float"), Vector(rule("UMin", "ResultType", "Integer"))),
        Case("UnpackDouble2x32", Vector(4 -> "%v2fval"), Vector(rule("UnpackDouble2x32", "v"))),
        Case("UnpackHalf2x16", Vector(0 -> "%v4float"), Vector(rule("UnpackHalf2x16", "ResultType", "ResultType"))),
        Case("UnpackSnorm4x8", Vector(0 -> "%v2float"), Vector(rule("UnpackSnorm4x8", "ResultType", "ResultType"))),
        Case("UnpackUnorm2x16", Vector(4 -> "%fval"), Vector(rule("UnpackUnorm2x16", "p"))),
        Case("UnpackUnorm4x8", Vector(4 -> "%v2ival"), Vector(rule("UnpackUnorm4x8", "p")))
      )
  }

  private val openCLPrefix: String =
    """OpCapability Kernel
      |%opencl = OpExtInstImport "OpenCL.std"
      |OpMemoryModel Physical64 OpenCL
      |%void = OpTypeVoid
      |%fn = OpTypeFunction %void
      |%bool = OpTypeBool
      |%char = OpTypeInt 8 0
      |%int = OpTypeInt 32 0
      |%long = OpTypeInt 64 0
      |%float = OpTypeFloat 32
      |%double = OpTypeFloat 64
      |%half = OpTypeFloat 16
      |%v2int = OpTypeVector %int 2
      |%v3int = OpTypeVector %int 3
      |%v4int = OpTypeVector %int 4
      |%v4long = OpTypeVector %long 4
      |%v2float = OpTypeVector %float 2
      |%v4float = OpTypeVector %float 4
      |%v2double = OpTypeVector %double 2
      |%charptr = OpTypePointer UniformConstant %char
      |%fptr = OpTypePointer Function %float
      |%iptr = OpTypePointer Function %int
      |%lptr = OpTypePointer Function %long
      |%v2iptr = OpTypePointer Function %v2int
      |%gptr = OpTypePointer CrossWorkgroup %int
      |%gfloatptr = OpTypePointer CrossWorkgroup %float
      |%gboolptr = OpTypePointer CrossWorkgroup %bool
      |%ghalfptr = OpTypePointer CrossWorkgroup %half
      |%v2long = OpTypeVector %long 2
      |%one = OpConstant %int 1
      |%lone = OpConstant %long 1
      |%fval = OpConstant %float 1.0
      |%dval = OpConstant %double 1.0
      |%charptrval = OpUndef %charptr
      |%fptrval = OpUndef %fptr
      |%iptrval = OpUndef %iptr
      |%lptrval = OpUndef %lptr
      |%v2iptrval = OpUndef %v2iptr
      |%gptrval = OpUndef %gptr
      |%gfloatptrval = OpUndef %gfloatptr
      |%gboolptrval = OpUndef %gboolptr
      |%ghalfptrval = OpUndef %ghalfptr
      |%v2fval = OpUndef %v2float
      |%v4fval = OpUndef %v4float
      |%v2ival = OpUndef %v2int
      |%v3ival = OpUndef %v3int
      |%v4ival = OpUndef %v4int
      |%v4longval = OpUndef %v4long
      |%v2longval = OpUndef %v2long
      |%v2dval = OpUndef %v2double
      |%main = OpFunction %void None %fn
      |%entry = OpLabel
      |""".stripMargin

  private def openCLWitness(instruction: String, resultType: String, operands: String*): Witness =
    Witness(
      openCLPrefix,
      Vector(resultType, "%r", "%opencl", instruction) ++ operands,
      suffix,
      Validation.Environment.OpenCLCompute
    )

  private def openCLFamilyWitness(instruction: String, resultType: String, value: String): Witness = {
    val operands = ExtendedInstruction.grammar("OpenCL.std")(instruction).operands
    openCLWitness(instruction, resultType, operands.map(_ => value)*)
  }

  private val openCLFloatFamily: Vector[String] =
    Vector(
      "acos",
      "acosh",
      "acospi",
      "asin",
      "asinh",
      "asinpi",
      "atan",
      "atanh",
      "atanpi",
      "cbrt",
      "ceil",
      "cos",
      "cosh",
      "cospi",
      "erfc",
      "erf",
      "exp",
      "exp2",
      "exp10",
      "expm1",
      "fabs",
      "floor",
      "lgamma",
      "log",
      "log2",
      "log10",
      "log1p",
      "logb",
      "rint",
      "round",
      "rsqrt",
      "sin",
      "sinh",
      "sinpi",
      "sqrt",
      "tan",
      "tanh",
      "tanpi",
      "tgamma",
      "trunc",
      "sign",
      "atan2",
      "atan2pi",
      "copysign",
      "fdim",
      "fmax",
      "fmin",
      "fmod",
      "hypot",
      "maxmag",
      "minmag",
      "nextafter",
      "pow",
      "powr",
      "remainder",
      "fmax_common",
      "fmin_common",
      "fma",
      "mad",
      "mix",
      "fclamp",
      "step",
      "smoothstep",
      "degrees",
      "radians"
    )

  private val openCLHalfFamily: Vector[String] = Vector(
    "half_cos",
    "half_exp",
    "half_exp2",
    "half_exp10",
    "half_log",
    "half_log2",
    "half_log10",
    "half_recip",
    "half_rsqrt",
    "half_sin",
    "half_sqrt",
    "half_tan",
    "native_cos",
    "native_exp",
    "native_exp2",
    "native_exp10",
    "native_log",
    "native_log2",
    "native_log10",
    "native_recip",
    "native_rsqrt",
    "native_sin",
    "native_sqrt",
    "native_tan",
    "half_divide",
    "half_powr",
    "native_divide",
    "native_powr"
  )

  private val openCLIntegerFamily: Vector[String] = Vector(
    "s_abs",
    "clz",
    "ctz",
    "popcount",
    "u_abs",
    "s_abs_diff",
    "s_add_sat",
    "u_add_sat",
    "s_hadd",
    "u_hadd",
    "s_rhadd",
    "u_rhadd",
    "s_max",
    "u_max",
    "s_min",
    "u_min",
    "s_mul_hi",
    "u_mul_hi",
    "s_sub_sat",
    "u_sub_sat",
    "u_abs_diff",
    "s_mad_hi",
    "u_mad_hi",
    "u_mad_sat",
    "s_mad_sat",
    "s_clamp",
    "u_clamp",
    "rotate"
  )

  private val openCLI32Family: Vector[String] =
    Vector("s_mul24", "u_mul24", "s_mad24", "u_mad24")

  private[spirv] val openCLWitnesses: Map[String, Witness] = (openCLFloatFamily ++ openCLHalfFamily).map(name =>
    s"OpenCL.$name" -> openCLFamilyWitness(name, "%float", "%fval")
  ).toMap ++
    (openCLIntegerFamily ++ openCLI32Family).map(name =>
      s"OpenCL.$name" -> openCLFamilyWitness(name, "%int", "%one")
    ).toMap ++ Map(
      "OpenCL.pown"            -> openCLWitness("pown", "%float", "%fval", "%one"),
      "OpenCL.rootn"           -> openCLWitness("rootn", "%float", "%fval", "%one"),
      "OpenCL.ldexp"           -> openCLWitness("ldexp", "%float", "%fval", "%one"),
      "OpenCL.ilogb"           -> openCLWitness("ilogb", "%int", "%fval"),
      "OpenCL.nan"             -> openCLWitness("nan", "%float", "%one"),
      "OpenCL.cross"           -> openCLWitness("cross", "%v4float", "%v4fval", "%v4fval"),
      "OpenCL.length"          -> openCLWitness("length", "%float", "%v4fval"),
      "OpenCL.fast_length"     -> openCLWitness("fast_length", "%float", "%v4fval"),
      "OpenCL.distance"        -> openCLWitness("distance", "%float", "%v4fval", "%v4fval"),
      "OpenCL.fast_distance"   -> openCLWitness("fast_distance", "%float", "%v4fval", "%v4fval"),
      "OpenCL.fract"           -> openCLWitness("fract", "%float", "%fval", "%fptrval"),
      "OpenCL.modf"            -> openCLWitness("modf", "%float", "%fval", "%fptrval"),
      "OpenCL.sincos"          -> openCLWitness("sincos", "%float", "%fval", "%fptrval"),
      "OpenCL.frexp"           -> openCLWitness("frexp", "%float", "%fval", "%iptrval"),
      "OpenCL.lgamma_r"        -> openCLWitness("lgamma_r", "%float", "%fval", "%iptrval"),
      "OpenCL.remquo"          -> openCLWitness("remquo", "%float", "%fval", "%fval", "%iptrval"),
      "OpenCL.select"          -> openCLWitness("select", "%float", "%fval", "%fval", "%one"),
      "OpenCL.bitselect"       -> openCLWitness("bitselect", "%float", "%fval", "%fval", "%fval"),
      "OpenCL.printf"          -> openCLWitness("printf", "%int", "%charptrval"),
      "OpenCL.prefetch"        -> openCLWitness("prefetch", "%void", "%gptrval", "%lone"),
      "OpenCL.vloadn"          -> openCLWitness("vloadn", "%v2int", "%lone", "%gptrval", "2"),
      "OpenCL.vload_half"      -> openCLWitness("vload_half", "%float", "%lone", "%ghalfptrval"),
      "OpenCL.vload_halfn"     -> openCLWitness("vload_halfn", "%v2float", "%lone", "%ghalfptrval", "2"),
      "OpenCL.vloada_halfn"    -> openCLWitness("vloada_halfn", "%v2float", "%lone", "%ghalfptrval", "2"),
      "OpenCL.vstoren"         -> openCLWitness("vstoren", "%void", "%v2ival", "%lone", "%gptrval"),
      "OpenCL.vstore_half"     -> openCLWitness("vstore_half", "%void", "%fval", "%lone", "%ghalfptrval"),
      "OpenCL.vstore_half_r"   -> openCLWitness("vstore_half_r", "%void", "%fval", "%lone", "%ghalfptrval", "0"),
      "OpenCL.vstore_halfn"    -> openCLWitness("vstore_halfn", "%void", "%v2fval", "%lone", "%ghalfptrval"),
      "OpenCL.vstore_halfn_r"  -> openCLWitness("vstore_halfn_r", "%void", "%v2fval", "%lone", "%ghalfptrval", "0"),
      "OpenCL.vstorea_halfn"   -> openCLWitness("vstorea_halfn", "%void", "%v2fval", "%lone", "%ghalfptrval"),
      "OpenCL.vstorea_halfn_r" ->
        openCLWitness("vstorea_halfn_r", "%void", "%v2fval", "%lone", "%ghalfptrval", "0"),
      "OpenCL.shuffle"        -> openCLWitness("shuffle", "%v4int", "%v4ival", "%v4ival"),
      "OpenCL.shuffle2"       -> openCLWitness("shuffle2", "%v4int", "%v4ival", "%v4ival", "%v4ival"),
      "OpenCL.u_upsample"     -> openCLWitness("u_upsample", "%long", "%one", "%one"),
      "OpenCL.s_upsample"     -> openCLWitness("s_upsample", "%long", "%one", "%one"),
      "OpenCL.normalize"      -> openCLWitness("normalize", "%v4float", "%v4fval"),
      "OpenCL.fast_normalize" -> openCLWitness("fast_normalize", "%v4float", "%v4fval")
    )

  private def openCLCase(witness: String, changes: Vector[(Int, String)], expected: Vector[String]): Case =
    Case(witness, changes, expected, Validation.Environment.OpenCLCompute)

  private def familyCases(instructions: Vector[String], breaking: String): Vector[Case] =
    instructions.flatMap { instruction =>
      val operands = ExtendedInstruction.grammar("OpenCL.std")(instruction).operands
      operands.zipWithIndex.map { (operand, index) =>
        openCLCase(
          s"OpenCL.$instruction",
          Vector((4 + index) -> breaking),
          Vector(s"OpenCL.std.$instruction.${operand.filterNot(_.isWhitespace)}.Type")
        )
      }
    }

  private def openCLRule(instruction: String, operand: String, detail: String = "Type"): String =
    s"OpenCL.std.$instruction.${operand.filterNot(_.isWhitespace)}.$detail"

  private[spirv] val openCLCases: Vector[Case] =
    familyCases(openCLFloatFamily ++ openCLHalfFamily, "%one") ++
      familyCases(openCLIntegerFamily, "%fval") ++
      familyCases(openCLI32Family, "%lone") ++ Vector(
        openCLCase("OpenCL.pown", Vector(4 -> "%one"), Vector(openCLRule("pown", "x"))),
        openCLCase("OpenCL.pown", Vector(5 -> "%fval"), Vector(openCLRule("pown", "y"))),
        openCLCase("OpenCL.pown", Vector(5 -> "%v2ival"), Vector(openCLRule("pown", "y", "Components"))),
        openCLCase("OpenCL.rootn", Vector(4 -> "%one"), Vector(openCLRule("rootn", "x"))),
        openCLCase("OpenCL.rootn", Vector(5 -> "%fval"), Vector(openCLRule("rootn", "y"))),
        openCLCase("OpenCL.rootn", Vector(5 -> "%v2ival"), Vector(openCLRule("rootn", "y", "Components"))),
        openCLCase("OpenCL.ldexp", Vector(4 -> "%one"), Vector(openCLRule("ldexp", "x"))),
        openCLCase("OpenCL.ldexp", Vector(5 -> "%fval"), Vector(openCLRule("ldexp", "k"))),
        openCLCase("OpenCL.ldexp", Vector(5 -> "%v2ival"), Vector(openCLRule("ldexp", "k", "Components"))),
        openCLCase("OpenCL.ilogb", Vector(0 -> "%float"), Vector(openCLRule("ilogb", "Result Type", "Integer"))),
        openCLCase("OpenCL.ilogb", Vector(4 -> "%one"), Vector(openCLRule("ilogb", "x"))),
        openCLCase("OpenCL.ilogb", Vector(4 -> "%v2fval"), Vector(openCLRule("ilogb", "x", "Components"))),
        openCLCase("OpenCL.nan", Vector(0 -> "%int"), Vector(openCLRule("nan", "Result Type"))),
        openCLCase("OpenCL.nan", Vector(4 -> "%fval"), Vector(openCLRule("nan", "nancode"))),
        openCLCase("OpenCL.nan", Vector(4 -> "%v2ival"), Vector(openCLRule("nan", "nancode", "Components"))),
        openCLCase("OpenCL.nan", Vector(4 -> "%lone"), Vector(openCLRule("nan", "nancode", "Width"))),
        openCLCase("OpenCL.cross", Vector(4 -> "%v2fval"), Vector(openCLRule("cross", "p0"))),
        openCLCase("OpenCL.cross", Vector(5 -> "%v2fval"), Vector(openCLRule("cross", "p1"))),
        openCLCase(
          "OpenCL.length",
          Vector(4 -> "%one"),
          Vector(openCLRule("length", "p"), openCLRule("length", "Result Type", "Component"))
        ),
        openCLCase("OpenCL.length", Vector(0 -> "%v2float"), Vector(openCLRule("length", "Result Type", "Component"))),
        openCLCase("OpenCL.fast_length", Vector(4 -> "%fval"), Vector(openCLRule("fast_length", "p"))),
        openCLCase(
          "OpenCL.distance",
          Vector(4 -> "%one"),
          Vector(openCLRule("distance", "p0"), openCLRule("distance", "Result Type", "Component"))
        ),
        openCLCase("OpenCL.distance", Vector(5 -> "%one"), Vector(openCLRule("distance", "p1"))),
        openCLCase(
          "OpenCL.distance",
          Vector(0 -> "%v2float"),
          Vector(openCLRule("distance", "Result Type", "Component"))
        ),
        openCLCase(
          "OpenCL.fast_distance",
          Vector(4 -> "%one"),
          Vector(openCLRule("fast_distance", "p0"), openCLRule("fast_distance", "Result Type", "Component"))
        ),
        openCLCase("OpenCL.fast_distance", Vector(5 -> "%one"), Vector(openCLRule("fast_distance", "p1"))),
        openCLCase(
          "OpenCL.fast_distance",
          Vector(0 -> "%v2float"),
          Vector(openCLRule("fast_distance", "Result Type", "Component"))
        ),
        openCLCase(
          "OpenCL.fast_length",
          Vector(0 -> "%v2float"),
          Vector(openCLRule("fast_length", "Result Type", "Component"))
        ),
        openCLCase("OpenCL.normalize", Vector(4 -> "%one"), Vector(openCLRule("normalize", "p"))),
        openCLCase("OpenCL.fast_normalize", Vector(4 -> "%fval"), Vector(openCLRule("fast_normalize", "p"))),
        openCLCase(
          "OpenCL.fract",
          Vector(4 -> "%one"),
          Vector(openCLRule("fract", "x"), openCLRule("fract", "ptr", "SamePointer"))
        ),
        openCLCase("OpenCL.fract", Vector(5 -> "%fval"), Vector(openCLRule("fract", "ptr", "Pointer"))),
        openCLCase("OpenCL.fract", Vector(5 -> "%iptrval"), Vector(openCLRule("fract", "ptr", "SamePointer"))),
        openCLCase(
          "OpenCL.modf",
          Vector(4 -> "%one"),
          Vector(openCLRule("modf", "x"), openCLRule("modf", "iptr", "SamePointer"))
        ),
        openCLCase("OpenCL.modf", Vector(5 -> "%fval"), Vector(openCLRule("modf", "iptr", "Pointer"))),
        openCLCase("OpenCL.modf", Vector(5 -> "%iptrval"), Vector(openCLRule("modf", "iptr", "SamePointer"))),
        openCLCase(
          "OpenCL.sincos",
          Vector(4 -> "%one"),
          Vector(openCLRule("sincos", "x"), openCLRule("sincos", "cosval", "SamePointer"))
        ),
        openCLCase("OpenCL.sincos", Vector(5 -> "%fval"), Vector(openCLRule("sincos", "cosval", "Pointer"))),
        openCLCase("OpenCL.sincos", Vector(5 -> "%iptrval"), Vector(openCLRule("sincos", "cosval", "SamePointer"))),
        openCLCase("OpenCL.frexp", Vector(4 -> "%one"), Vector(openCLRule("frexp", "x"))),
        openCLCase("OpenCL.frexp", Vector(5 -> "%fval"), Vector(openCLRule("frexp", "exp", "Pointer"))),
        openCLCase("OpenCL.frexp", Vector(5 -> "%lptrval"), Vector(openCLRule("frexp", "exp", "Integer"))),
        openCLCase("OpenCL.frexp", Vector(5 -> "%v2iptrval"), Vector(openCLRule("frexp", "exp", "Components"))),
        openCLCase("OpenCL.lgamma_r", Vector(4 -> "%one"), Vector(openCLRule("lgamma_r", "x"))),
        openCLCase("OpenCL.lgamma_r", Vector(5 -> "%fval"), Vector(openCLRule("lgamma_r", "signp", "Pointer"))),
        openCLCase("OpenCL.lgamma_r", Vector(5 -> "%lptrval"), Vector(openCLRule("lgamma_r", "signp", "Integer"))),
        openCLCase("OpenCL.lgamma_r", Vector(5 -> "%v2iptrval"), Vector(openCLRule("lgamma_r", "signp", "Components"))),
        openCLCase(
          "OpenCL.remquo",
          Vector(4 -> "%one"),
          Vector(openCLRule("remquo", "x"), openCLRule("remquo", "x", "SameType"))
        ),
        openCLCase("OpenCL.remquo", Vector(4 -> "%dval"), Vector(openCLRule("remquo", "x", "SameType"))),
        openCLCase(
          "OpenCL.remquo",
          Vector(5 -> "%one"),
          Vector(openCLRule("remquo", "y"), openCLRule("remquo", "y", "SameType"))
        ),
        openCLCase("OpenCL.remquo", Vector(5 -> "%dval"), Vector(openCLRule("remquo", "y", "SameType"))),
        openCLCase("OpenCL.remquo", Vector(6 -> "%fval"), Vector(openCLRule("remquo", "quo", "Pointer"))),
        openCLCase("OpenCL.remquo", Vector(6 -> "%lptrval"), Vector(openCLRule("remquo", "quo", "Integer"))),
        openCLCase("OpenCL.remquo", Vector(6 -> "%v2iptrval"), Vector(openCLRule("remquo", "quo", "Components"))),
        openCLCase("OpenCL.select", Vector(4 -> "%one"), Vector(openCLRule("select", "a"))),
        openCLCase("OpenCL.select", Vector(5 -> "%one"), Vector(openCLRule("select", "b"))),
        openCLCase("OpenCL.select", Vector(6 -> "%fval"), Vector(openCLRule("select", "c"))),
        openCLCase("OpenCL.select", Vector(6 -> "%v2ival"), Vector(openCLRule("select", "c", "Components"))),
        openCLCase("OpenCL.select", Vector(6 -> "%lone"), Vector(openCLRule("select", "c", "Width"))),
        openCLCase("OpenCL.bitselect", Vector(4 -> "%one"), Vector(openCLRule("bitselect", "a"))),
        openCLCase("OpenCL.bitselect", Vector(5 -> "%one"), Vector(openCLRule("bitselect", "b"))),
        openCLCase("OpenCL.bitselect", Vector(6 -> "%one"), Vector(openCLRule("bitselect", "c"))),
        openCLCase("OpenCL.printf", Vector(0 -> "%long"), Vector(openCLRule("printf", "Result Type", "ResultType"))),
        openCLCase("OpenCL.printf", Vector(4 -> "%fval"), Vector(openCLRule("printf", "format", "Pointer"))),
        openCLCase(
          "OpenCL.printf",
          Vector(4 -> "%iptrval"),
          Vector(openCLRule("printf", "format", "Pointer"), openCLRule("printf", "format", "Pointee"))
        ),
        openCLCase(
          "OpenCL.prefetch",
          Vector(0 -> "%float"),
          Vector(openCLRule("prefetch", "Result Type", "ResultType"))
        ),
        openCLCase("OpenCL.prefetch", Vector(4 -> "%fptrval"), Vector(openCLRule("prefetch", "ptr", "Storage"))),
        openCLCase("OpenCL.prefetch", Vector(4 -> "%gboolptrval"), Vector(openCLRule("prefetch", "ptr", "Pointee"))),
        openCLCase("OpenCL.prefetch", Vector(5 -> "%one"), Vector(openCLRule("prefetch", "num elements", "SizeT"))),
        openCLCase("OpenCL.vloadn", Vector(5 -> "%one"), Vector(openCLRule("vloadn", "p", "Pointer"))),
        openCLCase(
          "OpenCL.vloadn",
          Vector(5 -> "%gboolptrval"),
          Vector(openCLRule("vloadn", "p", "Pointer"), openCLRule("vloadn", "Result Type", "ComponentType"))
        ),
        openCLCase("OpenCL.vloadn", Vector(4 -> "%one"), Vector(openCLRule("vloadn", "offset", "SizeT"))),
        openCLCase("OpenCL.vloadn", Vector(0 -> "%float"), Vector(openCLRule("vloadn", "Result Type", "Type"))),
        openCLCase("OpenCL.vloadn", Vector(6 -> "4"), Vector(openCLRule("vloadn", "Result Type", "Count"))),
        openCLCase(
          "OpenCL.vloadn",
          Vector(5 -> "%gfloatptrval"),
          Vector(openCLRule("vloadn", "Result Type", "ComponentType"))
        ),
        openCLCase(
          "OpenCL.vloadn",
          Vector(6 -> "5"),
          Vector(openCLRule("vloadn", "n", "Value"), openCLRule("vloadn", "Result Type", "Count"))
        ),
        openCLCase("OpenCL.vload_half", Vector(5 -> "%fptrval"), Vector(openCLRule("vload_half", "p", "Pointer"))),
        openCLCase("OpenCL.vload_half", Vector(4 -> "%one"), Vector(openCLRule("vload_half", "offset", "SizeT"))),
        openCLCase(
          "OpenCL.vload_half",
          Vector(0 -> "%v2float"),
          Vector(openCLRule("vload_half", "Result Type", "Type"))
        ),
        openCLCase("OpenCL.vload_halfn", Vector(5 -> "%one"), Vector(openCLRule("vload_halfn", "p", "Pointer"))),
        openCLCase("OpenCL.vload_halfn", Vector(4 -> "%one"), Vector(openCLRule("vload_halfn", "offset", "SizeT"))),
        openCLCase(
          "OpenCL.vload_halfn",
          Vector(0 -> "%int"),
          Vector(openCLRule("vload_halfn", "Result Type", "Type"))
        ),
        openCLCase("OpenCL.vload_halfn", Vector(6 -> "4"), Vector(openCLRule("vload_halfn", "Result Type", "Count"))),
        openCLCase(
          "OpenCL.vload_halfn",
          Vector(6 -> "5"),
          Vector(openCLRule("vload_halfn", "n", "Value"), openCLRule("vload_halfn", "Result Type", "Count"))
        ),
        openCLCase("OpenCL.vloada_halfn", Vector(5 -> "%one"), Vector(openCLRule("vloada_halfn", "p", "Pointer"))),
        openCLCase("OpenCL.vloada_halfn", Vector(4 -> "%one"), Vector(openCLRule("vloada_halfn", "offset", "SizeT"))),
        openCLCase(
          "OpenCL.vloada_halfn",
          Vector(0 -> "%int"),
          Vector(openCLRule("vloada_halfn", "Result Type", "Type"))
        ),
        openCLCase(
          "OpenCL.vloada_halfn",
          Vector(6 -> "4"),
          Vector(openCLRule("vloada_halfn", "Result Type", "Count"))
        ),
        openCLCase(
          "OpenCL.vloada_halfn",
          Vector(6 -> "5"),
          Vector(openCLRule("vloada_halfn", "n", "Value"), openCLRule("vloada_halfn", "Result Type", "Count"))
        ),
        openCLCase("OpenCL.vstoren", Vector(4 -> "%one"), Vector(openCLRule("vstoren", "data", "Type"))),
        openCLCase("OpenCL.vstoren", Vector(4 -> "%v2fval"), Vector(openCLRule("vstoren", "data", "ComponentType"))),
        openCLCase("OpenCL.vstoren", Vector(6 -> "%one"), Vector(openCLRule("vstoren", "p", "Pointer"))),
        openCLCase("OpenCL.vstoren", Vector(5 -> "%one"), Vector(openCLRule("vstoren", "offset", "SizeT"))),
        openCLCase("OpenCL.vstoren", Vector(0 -> "%int"), Vector(openCLRule("vstoren", "Result Type", "ResultType"))),
        openCLCase("OpenCL.vstore_half", Vector(4 -> "%v2fval"), Vector(openCLRule("vstore_half", "data", "Type"))),
        openCLCase("OpenCL.vstore_half", Vector(6 -> "%one"), Vector(openCLRule("vstore_half", "p", "Pointer"))),
        openCLCase(
          "OpenCL.vstore_half",
          Vector(5 -> "%one"),
          Vector(openCLRule("vstore_half", "offset", "SizeT"))
        ),
        openCLCase(
          "OpenCL.vstore_half",
          Vector(0 -> "%int"),
          Vector(openCLRule("vstore_half", "Result Type", "ResultType"))
        ),
        openCLCase("OpenCL.vstore_half_r", Vector(4 -> "%v2fval"), Vector(openCLRule("vstore_half_r", "data", "Type"))),
        openCLCase("OpenCL.vstore_half_r", Vector(6 -> "%one"), Vector(openCLRule("vstore_half_r", "p", "Pointer"))),
        openCLCase(
          "OpenCL.vstore_half_r",
          Vector(5 -> "%one"),
          Vector(openCLRule("vstore_half_r", "offset", "SizeT"))
        ),
        openCLCase(
          "OpenCL.vstore_half_r",
          Vector(0 -> "%int"),
          Vector(openCLRule("vstore_half_r", "Result Type", "ResultType"))
        ),
        openCLCase("OpenCL.vstore_halfn", Vector(4 -> "%fval"), Vector(openCLRule("vstore_halfn", "data", "Type"))),
        openCLCase("OpenCL.vstore_halfn", Vector(6 -> "%one"), Vector(openCLRule("vstore_halfn", "p", "Pointer"))),
        openCLCase(
          "OpenCL.vstore_halfn",
          Vector(5 -> "%one"),
          Vector(openCLRule("vstore_halfn", "offset", "SizeT"))
        ),
        openCLCase(
          "OpenCL.vstore_halfn",
          Vector(0 -> "%int"),
          Vector(openCLRule("vstore_halfn", "Result Type", "ResultType"))
        ),
        openCLCase(
          "OpenCL.vstore_halfn_r",
          Vector(4 -> "%fval"),
          Vector(openCLRule("vstore_halfn_r", "data", "Type"))
        ),
        openCLCase("OpenCL.vstore_halfn_r", Vector(6 -> "%one"), Vector(openCLRule("vstore_halfn_r", "p", "Pointer"))),
        openCLCase(
          "OpenCL.vstore_halfn_r",
          Vector(5 -> "%one"),
          Vector(openCLRule("vstore_halfn_r", "offset", "SizeT"))
        ),
        openCLCase(
          "OpenCL.vstore_halfn_r",
          Vector(0 -> "%int"),
          Vector(openCLRule("vstore_halfn_r", "Result Type", "ResultType"))
        ),
        openCLCase(
          "OpenCL.vstorea_halfn",
          Vector(4 -> "%fval"),
          Vector(openCLRule("vstorea_halfn", "data", "Type"))
        ),
        openCLCase("OpenCL.vstorea_halfn", Vector(6 -> "%one"), Vector(openCLRule("vstorea_halfn", "p", "Pointer"))),
        openCLCase(
          "OpenCL.vstorea_halfn",
          Vector(5 -> "%one"),
          Vector(openCLRule("vstorea_halfn", "offset", "SizeT"))
        ),
        openCLCase(
          "OpenCL.vstorea_halfn",
          Vector(0 -> "%int"),
          Vector(openCLRule("vstorea_halfn", "Result Type", "ResultType"))
        ),
        openCLCase(
          "OpenCL.vstorea_halfn_r",
          Vector(4 -> "%fval"),
          Vector(openCLRule("vstorea_halfn_r", "data", "Type"))
        ),
        openCLCase(
          "OpenCL.vstorea_halfn_r",
          Vector(6 -> "%one"),
          Vector(openCLRule("vstorea_halfn_r", "p", "Pointer"))
        ),
        openCLCase(
          "OpenCL.vstorea_halfn_r",
          Vector(5 -> "%one"),
          Vector(openCLRule("vstorea_halfn_r", "offset", "SizeT"))
        ),
        openCLCase(
          "OpenCL.vstorea_halfn_r",
          Vector(0 -> "%int"),
          Vector(openCLRule("vstorea_halfn_r", "Result Type", "ResultType"))
        ),
        openCLCase("OpenCL.shuffle", Vector(4 -> "%v3ival"), Vector(openCLRule("shuffle", "x", "Shape"))),
        openCLCase("OpenCL.shuffle", Vector(4 -> "%v2fval"), Vector(openCLRule("shuffle", "x", "Component"))),
        openCLCase("OpenCL.shuffle", Vector(5 -> "%v4fval"), Vector(openCLRule("shuffle", "shuffle mask", "Shape"))),
        openCLCase("OpenCL.shuffle", Vector(5 -> "%v4longval"), Vector(openCLRule("shuffle", "shuffle mask", "Width"))),
        openCLCase("OpenCL.shuffle", Vector(5 -> "%v2ival"), Vector(openCLRule("shuffle", "shuffle mask", "Count"))),
        openCLCase(
          "OpenCL.shuffle2",
          Vector(4 -> "%v3ival"),
          Vector(openCLRule("shuffle2", "x", "Shape"), openCLRule("shuffle2", "x", "SameType"))
        ),
        openCLCase(
          "OpenCL.shuffle2",
          Vector(4 -> "%v2fval"),
          Vector(openCLRule("shuffle2", "x", "Component"), openCLRule("shuffle2", "x", "SameType"))
        ),
        openCLCase(
          "OpenCL.shuffle2",
          Vector(5 -> "%v3ival"),
          Vector(openCLRule("shuffle2", "x", "SameType"), openCLRule("shuffle2", "y", "Shape"))
        ),
        openCLCase("OpenCL.shuffle2", Vector(5 -> "%v2ival"), Vector(openCLRule("shuffle2", "x", "SameType"))),
        openCLCase("OpenCL.shuffle2", Vector(6 -> "%v4fval"), Vector(openCLRule("shuffle2", "shuffle mask", "Shape"))),
        openCLCase(
          "OpenCL.shuffle2",
          Vector(6 -> "%v4longval"),
          Vector(openCLRule("shuffle2", "shuffle mask", "Width"))
        ),
        openCLCase("OpenCL.shuffle2", Vector(6 -> "%v2ival"), Vector(openCLRule("shuffle2", "shuffle mask", "Count"))),
        openCLCase(
          "OpenCL.u_upsample",
          Vector(4 -> "%lone"),
          Vector(openCLRule("u_upsample", "hi", "Shape"), openCLRule("u_upsample", "lo", "SameType"))
        ),
        openCLCase("OpenCL.u_upsample", Vector(5 -> "%v2ival"), Vector(openCLRule("u_upsample", "lo", "SameType"))),
        openCLCase(
          "OpenCL.u_upsample",
          Vector(4 -> "%v2longval", 5 -> "%v2longval"),
          Vector(
            openCLRule("u_upsample", "hi", "Count"),
            openCLRule("u_upsample", "hi", "Shape"),
            openCLRule("u_upsample", "lo", "Shape")
          )
        ),
        openCLCase("OpenCL.u_upsample", Vector(0 -> "%v2long"), Vector(openCLRule("u_upsample", "hi", "Count"))),
        openCLCase(
          "OpenCL.s_upsample",
          Vector(4 -> "%lone"),
          Vector(openCLRule("s_upsample", "hi", "Shape"), openCLRule("s_upsample", "lo", "SameType"))
        ),
        openCLCase("OpenCL.s_upsample", Vector(5 -> "%v2ival"), Vector(openCLRule("s_upsample", "lo", "SameType"))),
        openCLCase(
          "OpenCL.s_upsample",
          Vector(4 -> "%v2longval", 5 -> "%v2longval"),
          Vector(
            openCLRule("s_upsample", "hi", "Count"),
            openCLRule("s_upsample", "hi", "Shape"),
            openCLRule("s_upsample", "lo", "Shape")
          )
        ),
        openCLCase("OpenCL.s_upsample", Vector(0 -> "%v2long"), Vector(openCLRule("s_upsample", "hi", "Count")))
      )

  val coveredRuleIds: Set[String] = (cases ++ openCLCases).flatMap(_.expected).toSet
}

class ExtInstRuleCoverageSuite extends Suite {
  import ExtInstRuleCases.*

  test("every extended instruction case has a valid witness and reports its rules") {
    val failures     = Vector.newBuilder[String]
    val allWitnesses = witnesses ++ openCLWitnesses
    val allCases     = cases ++ openCLCases
    allWitnesses.foreach { (name, witness) =>
      val reported = RuleCheck.violations(assemble(witness.text(witness.operands)), witness.environment)
      if (reported.nonEmpty) failures += s"$name: valid witness reports ${reported.map(_.rule).distinct}"
    }
    allCases.foreach { testCase =>
      val witness = allWitnesses.getOrElse(testCase.witness, fail(s"${testCase.witness}: no witness"))
      val changed = testCase.changes.foldLeft(witness.operands) { case (values, (index, value)) =>
        values.updated(index, value)
      }
      val reported =
        RuleCheck.violations(assemble(witness.text(changed)), testCase.environment).map(_.rule).distinct
      if (reported.toSet != testCase.expected.toSet)
        failures += s"${testCase.witness} ${testCase.changes}: expected ${testCase.expected.sorted}, " +
          s"reported ${reported.sorted}"
    }
    assertEquals(failures.result(), Vector.empty[String])
  }
}
