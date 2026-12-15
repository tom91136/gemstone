package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.ExtInstRule
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.TypeAspect
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRef
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRelation

object SPIRVRulesExtInstOpenCL {

  private def rule(
      instruction: String,
      index: Int,
      operand: String,
      predicate: Predicate,
      quote: String,
      detail: String,
      quantifier: String = "One"
  ): ExtInstRule =
    ExtInstRule(
      "OpenCL.std",
      instruction,
      index,
      operand,
      quantifier,
      predicate,
      Citation.opencl(instruction, quote),
      detail
    )

  private def result(instruction: String, predicate: Predicate, quote: String, detail: String): ExtInstRule =
    rule(instruction, -1, "Result Type", predicate, quote, detail)

  private def all(predicates: Predicate*): Predicate = Predicate.All(predicates.toVector)

  private val same = Predicate.SameAsResult

  private val vectorSizes: Vector[Long] = Vector(1L, 2L, 3L, 4L, 8L, 16L)

  private def shape(
      component: TypeClass,
      components: Vector[Long] = vectorSizes,
      widths: Vector[Long] = Vector.empty
  ): Predicate =
    Predicate.Shape(Vector(component), components, widths, -1L)

  private val float      = shape(TypeClass.Floating)
  private val integer    = shape(TypeClass.Integer)
  private val i32        = shape(TypeClass.Integer, widths = Vector(32L))
  private val floatOrInt = Predicate.Shape(
    Vector(TypeClass.OneOf(Vector(TypeClass.Floating, TypeClass.Integer))),
    vectorSizes,
    Vector.empty,
    -1L
  )

  private def relates(left: TypeRef, right: TypeRef, aspect: TypeAspect = TypeAspect.ComponentCount): Predicate =
    Predicate.Relates(left, right, aspect, equal = true)

  private def namesList(names: Vector[String]): String = names match {
    case Vector(one)     => s"Result Type and $one"
    case Vector(a, b)    => s"Result Type, $a and $b"
    case Vector(a, b, c) => s"Result Type, $a, $b and $c"
    case many            => s"Result Type, ${many.init.mkString(", ")} and ${many.last}"
  }

  private def sameTypeQuote(names: Vector[String], classes: String): String =
    s"${namesList(names)} must be $classes. All of the operands, including the Result Type operand, must be of the same type."

  private def family(
      instructions: Vector[(String, Vector[String])],
      classes: String,
      operandShape: Predicate
  ): Vector[ExtInstRule] =
    instructions.flatMap { (instruction, names) =>
      val quote = sameTypeQuote(names, classes)
      names.zipWithIndex.map { (operand, index) =>
        rule(instruction, index, operand, all(operandShape, same), quote, "Type")
      }
    }

  private val floatClasses   = "floating-point or vector(2,3,4,8,16) of floating-point values"
  private val halfClasses    = "float or vector(2,3,4,8,16) of float values"
  private val integerClasses = "integer or vector(2,3,4,8,16) of integer values"
  private val i32Classes     = "i32 or vector(2,3,4,8,16) of i32 values"

  private def unary(names: Vector[String]): Vector[(String, Vector[String])] = names.map(name => name -> Vector("x"))

  private val floatUnary: Vector[(String, Vector[String])] = unary(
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
      "sign"
    )
  )

  private val floatBinary: Vector[(String, Vector[String])] = Vector(
    "atan2"       -> Vector("y", "x"),
    "atan2pi"     -> Vector("y", "x"),
    "copysign"    -> Vector("x", "y"),
    "fdim"        -> Vector("x", "y"),
    "fmax"        -> Vector("x", "y"),
    "fmin"        -> Vector("x", "y"),
    "fmod"        -> Vector("x", "y"),
    "hypot"       -> Vector("x", "y"),
    "maxmag"      -> Vector("x", "y"),
    "minmag"      -> Vector("x", "y"),
    "nextafter"   -> Vector("x", "y"),
    "pow"         -> Vector("x", "y"),
    "powr"        -> Vector("x", "y"),
    "remainder"   -> Vector("x", "y"),
    "fmax_common" -> Vector("x", "y"),
    "fmin_common" -> Vector("x", "y")
  )

  private val floatTernary: Vector[(String, Vector[String])] = Vector(
    "fma"    -> Vector("a", "b", "c"),
    "mad"    -> Vector("a", "b", "c"),
    "mix"    -> Vector("x", "y", "a"),
    "fclamp" -> Vector("x", "minval", "maxval")
  )

  private val halfUnary: Vector[(String, Vector[String])] = unary(
    Vector(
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
      "native_tan"
    )
  )

  private val halfBinary: Vector[(String, Vector[String])] =
    Vector("half_divide", "half_powr", "native_divide", "native_powr").map(name => name -> Vector("x", "y"))

  private val integerUnary: Vector[(String, Vector[String])] =
    unary(Vector("s_abs", "clz", "ctz", "popcount", "u_abs"))

  private val integerBinary: Vector[(String, Vector[String])] = Vector(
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
    "u_abs_diff"
  ).map(name => name -> Vector("x", "y"))

  private val integerTernary: Vector[(String, Vector[String])] = Vector(
    "s_mad_hi"  -> Vector("a", "b", "c"),
    "u_mad_hi"  -> Vector("a", "b", "c"),
    "u_mad_sat" -> Vector("x", "y", "z"),
    "s_mad_sat" -> Vector("x", "y", "z"),
    "s_clamp"   -> Vector("x", "minval", "maxval"),
    "u_clamp"   -> Vector("x", "minval", "maxval"),
    "rotate"    -> Vector("v", "i")
  )

  private val i32Binary: Vector[(String, Vector[String])] =
    Vector("s_mul24", "u_mul24").map(name => name -> Vector("x", "y"))

  private val i32Ternary: Vector[(String, Vector[String])] =
    Vector("s_mad24", "u_mad24").map(name => name -> Vector("x", "y", "z"))

  private def mathFamilies: Vector[ExtInstRule] =
    family(floatUnary, floatClasses, float) ++
      family(floatBinary, floatClasses, float) ++
      family(floatTernary, floatClasses, float) ++
      family(halfUnary, halfClasses, float) ++
      family(halfBinary, halfClasses, float) ++
      family(integerUnary, integerClasses, integer) ++
      family(integerBinary, integerClasses, integer) ++
      family(integerTernary, integerClasses, integer) ++
      family(i32Binary, i32Classes, i32) ++
      family(i32Ternary, i32Classes, i32)

  private def conversions: Vector[ExtInstRule] = Vector(
    "degrees" -> "radians",
    "radians" -> "degrees"
  ).flatMap { (instruction, operand) =>
    Vector(
      rule(
        instruction,
        0,
        operand,
        all(float, same),
        s"Result Type and $operand must be floating-point or vector(2,3,4,8,16) of floating-point values. " +
          "All of the operands, including the Result Type operand, must be of the same type.",
        "Type"
      )
    )
  } ++ Vector("normalize", "fast_normalize").map { instruction =>
    rule(
      instruction,
      0,
      "p",
      all(shape(TypeClass.Floating, Vector(1L, 2L, 3L, 4L)), same),
      "Result Type and p must be floating-point or vector(2,3,4) of floating-point values. " +
        "All of the operands, including the Result Type operand, must be of the same type.",
      "Type"
    )
  }

  private def stepRules: Vector[ExtInstRule] = Vector(
    ("step", Vector("edge", "x"), "edge and x"),
    ("smoothstep", Vector("edge0", "edge1", "x"), "edge 0, edge 1 and x")
  ).flatMap { (instruction, names, display) =>
    val quote =
      s"Result Type, $display must be floating-point or vector(2,3,4,8,16) of floating-point values. " +
        "All of the operands, including the Result Type operand, must be of the same type."
    names.zipWithIndex.map { (operand, index) =>
      rule(instruction, index, operand, all(float, same), quote, "Type")
    }
  }

  private def pownRules: Vector[ExtInstRule] =
    Vector("pown", "rootn").flatMap { instruction =>
      Vector(
        rule(
          instruction,
          0,
          "x",
          all(float, same),
          "Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. " +
            "Result Type and x operands must be of the same type.",
          "Type"
        ),
        rule(instruction, 1, "y", i32, "y must be i32 or vector(2,3,4,8,16) of i32 values.", "Type"),
        rule(
          instruction,
          1,
          "y",
          relates(TypeRef.Operand("y"), TypeRef.Operand("x")),
          "y operand must have the same component count as Result Type and x operands.",
          "Components"
        )
      )
    }

  private def ldexpRules: Vector[ExtInstRule] = Vector(
    rule(
      "ldexp",
      0,
      "x",
      all(float, same),
      "Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values. " +
        "Result Type and x operands must be of the same type.",
      "Type"
    ),
    rule("ldexp", 1, "k", i32, "k must be i32 or vector(2,3,4,8,16) of i32 values.", "Type"),
    rule(
      "ldexp",
      1,
      "k",
      relates(TypeRef.Operand("k"), TypeRef.Operand("x")),
      "k operand must have the same component count as Result Type and x operands.",
      "Components"
    )
  )

  private def ilogbRules: Vector[ExtInstRule] = Vector(
    result("ilogb", i32, "Result Type must be i32 or vector(2,3,4,8,16) of i32 values.", "Integer"),
    rule("ilogb", 0, "x", float, "x must be floating-point or vector(2,3,4,8,16) of floating-point values.", "Type"),
    rule(
      "ilogb",
      0,
      "x",
      relates(TypeRef.Result, TypeRef.Operand("x")),
      "Result Type and x operands must have the same component count.",
      "Components"
    )
  )

  private def nanRules: Vector[ExtInstRule] = Vector(
    result("nan", float, "Result Type must be floating-point or vector(2,3,4,8,16) of floating-point values.", "Type"),
    rule("nan", 0, "nancode", integer, "nancode must be integer or vector(2,3,4,8,16) of integer values.", "Type"),
    rule(
      "nan",
      0,
      "nancode",
      relates(TypeRef.Result, TypeRef.Operand("nancode")),
      "Result Type and nancode operands must have the same component count.",
      "Components"
    ),
    rule(
      "nan",
      0,
      "nancode",
      relates(TypeRef.Result, TypeRef.Operand("nancode"), TypeAspect.ComponentWidth),
      "The primitive data type size of nancode and Result Type must be equal.",
      "Width"
    )
  )

  private def crossRules: Vector[ExtInstRule] =
    Vector(0, 1).map(index =>
      rule(
        "cross",
        index,
        if (index == 0) "p0" else "p1",
        all(Predicate.Shape(Vector(TypeClass.Floating), Vector(3L, 4L), Vector.empty, -1L), same),
        "Result Type, p 0 and p 1 must be  vector(3,4) of floating-point values. " +
          "All of the operands, including the Result Type operand, must be of the same type.",
        "Type"
      )
    )

  private def lengthRules: Vector[ExtInstRule] =
    Vector("length" -> Vector(1L, 2L, 3L, 4L), "fast_length" -> Vector(2L, 3L, 4L)).flatMap {
      (instruction, components) =>
        Vector(
          rule(
            instruction,
            0,
            "p",
            Predicate.Shape(Vector(TypeClass.Floating), components, Vector.empty, -1L),
            s"p must be ${
                if (instruction == "length") "floating-point or " else ""
              }vector(2,3,4) of floating-point values.",
            "Type"
          ),
          result(
            instruction,
            relates(TypeRef.Result, TypeRef.OperandScalar("p"), TypeAspect.Type),
            "Result Type and p operands must have the same component type",
            "Component"
          )
        )
    }

  private def distanceRules: Vector[ExtInstRule] =
    Vector("distance", "fast_distance").flatMap { instruction =>
      Vector(0, 1).map { index =>
        rule(
          instruction,
          index,
          if (index == 0) "p0" else "p1",
          Predicate.Shape(Vector(TypeClass.Floating), Vector(1L, 2L, 3L, 4L), Vector.empty, -1L),
          "p 0 and p 1 must be floating-point or vector(2,3,4) of floating-point values.",
          "Type"
        )
      } :+ result(
        instruction,
        relates(TypeRef.Result, TypeRef.OperandScalar("p0"), TypeAspect.Type),
        "Result Type, p 0 and p 1 operands must have the same component type",
        "Component"
      )
    }

  private def pointerPairRules(instruction: String, pointer: String): Vector[ExtInstRule] = Vector(
    rule(
      instruction,
      0,
      "x",
      float,
      "Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values.",
      "Type"
    ),
    rule(
      instruction,
      1,
      pointer,
      Predicate.Pointer(Vector.empty, Vector.empty),
      s"$pointer must be a pointer ( global, local, private, generic) to floating-point or vector(2,3,4,8,16) " +
        "of floating-point values.",
      "Pointer"
    ),
    rule(
      instruction,
      1,
      pointer,
      Predicate.Relation(SPIRVRules.TypeRelation.PointeeOf(4)),
      "All of the operands, including the Result Type operand, must be of the same type, or must be a pointer to " +
        "the same type.",
      "SamePointer"
    )
  )

  private def frexpRules: Vector[ExtInstRule] =
    Vector("frexp", "lgamma_r").flatMap { instruction =>
      val pointer = if (instruction == "frexp") "exp" else "signp"
      Vector(
        rule(
          instruction,
          0,
          "x",
          float,
          "Result Type and x must be floating-point or vector(2,3,4,8,16) of floating-point values.",
          "Type"
        ),
        rule(
          instruction,
          1,
          pointer,
          Predicate.Pointer(Vector.empty, Vector.empty),
          s"$pointer must be a pointer ( global, local, private, generic) to i32 or vector(2,3,4,8,16) of i32 values.",
          "Pointer"
        ),
        rule(
          instruction,
          1,
          pointer,
          Predicate.TypeShape(
            TypeRef.OperandPointee(pointer),
            Vector(TypeClass.Integer),
            vectorSizes,
            Vector(32L),
            -1L
          ),
          s"$pointer must be a pointer ( global, local, private, generic) to i32 or vector(2,3,4,8,16) of i32 values.",
          "Integer"
        ),
        rule(
          instruction,
          1,
          pointer,
          relates(TypeRef.OperandPointee(pointer), TypeRef.Operand("x")),
          s"$pointer operand must point to an i32 with the same component count as Result Type and x operands.",
          "Components"
        )
      )
    }

  private val remquoTypeQuote =
    "Result Type, x and y must be floating-point or vector(2,3,4,8,16) of floating-point values."
  private val remquoSameQuote = "Result Type, x and y operands must be of the same type."

  private def remquoRules: Vector[ExtInstRule] = Vector(
    rule("remquo", 0, "x", float, remquoTypeQuote, "Type"),
    rule("remquo", 0, "x", same, remquoSameQuote, "SameType"),
    rule("remquo", 1, "y", float, remquoTypeQuote, "Type"),
    rule("remquo", 1, "y", same, remquoSameQuote, "SameType"),
    rule(
      "remquo",
      2,
      "quo",
      Predicate.Pointer(Vector.empty, Vector.empty),
      "quo must be a pointer ( global, local, private, generic) to i32 or vector(2,3,4,8,16) of i32 values.",
      "Pointer"
    ),
    rule(
      "remquo",
      2,
      "quo",
      Predicate.TypeShape(TypeRef.OperandPointee("quo"), Vector(TypeClass.Integer), vectorSizes, Vector(32L), -1L),
      "quo must be a pointer ( global, local, private, generic) to i32 or vector(2,3,4,8,16) of i32 values.",
      "Integer"
    ),
    rule(
      "remquo",
      2,
      "quo",
      relates(TypeRef.OperandPointee("quo"), TypeRef.Operand("x")),
      "quo operand must point to an i32 with the same component count as Result Type, x and y operands.",
      "Components"
    )
  )

  private def selectRules: Vector[ExtInstRule] = Vector(
    rule(
      "select",
      0,
      "a",
      all(floatOrInt, same),
      "Result Type, a and b must be floating-point or integer or vector(2,3,4,8,16) of floating-point or integer " +
        "values. Result Type, a and b must have the same type.",
      "Type"
    ),
    rule(
      "select",
      1,
      "b",
      all(floatOrInt, same),
      "Result Type, a and b must be floating-point or integer or vector(2,3,4,8,16) of floating-point or integer " +
        "values. Result Type, a and b must have the same type.",
      "Type"
    ),
    rule(
      "select",
      2,
      "c",
      Predicate.Shape(Vector(TypeClass.Integer), vectorSizes, Vector.empty, -1L),
      "c must be integer or vector(2,3,4,8,16) of integer values.",
      "Type"
    ),
    rule(
      "select",
      2,
      "c",
      relates(TypeRef.Operand("c"), TypeRef.Result),
      "c operand must have the same component count and component bit width as the rest of the operands.",
      "Components"
    ),
    rule(
      "select",
      2,
      "c",
      relates(TypeRef.Operand("c"), TypeRef.Result, TypeAspect.ComponentWidth),
      "c operand must have the same component count and component bit width as the rest of the operands.",
      "Width"
    )
  )

  private def bitselectRules: Vector[ExtInstRule] =
    Vector("a", "b", "c").zipWithIndex.map { (operand, index) =>
      rule(
        "bitselect",
        index,
        operand,
        all(floatOrInt, same),
        "Result Type, a, b and c must be floating-point or integer or vector(2,3,4,8,16) of floating-point or " +
          "integer values. All of the operands, including the Result Type operand, must be of the same type.",
        "Type"
      )
    }

  private def printfRules: Vector[ExtInstRule] = Vector(
    result(
      "printf",
      Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector(32L), -1L),
      "Result Type must be i32.",
      "ResultType"
    ),
    rule(
      "printf",
      0,
      "format",
      Predicate.AnyOf(
        Vector(
          Predicate.Pointer(Vector("UniformConstant"), Vector.empty),
          Predicate.All(
            Vector(
              Predicate.HasExtension("SPV_EXT_relaxed_printf_string_address_space"),
              Predicate.Pointer(Vector("CrossWorkgroup", "Workgroup", "Function", "Generic"), Vector.empty)
            )
          )
        )
      ),
      "format must be a pointer ( constant) to i8.",
      "Pointer"
    ),
    rule(
      "printf",
      0,
      "format",
      Predicate.TypeShape(TypeRef.OperandPointee("format"), Vector(TypeClass.Integer), Vector(1L), Vector(8L), -1L),
      "format must be a pointer ( constant) to i8.",
      "Pointee"
    )
  )

  private def prefetchRules: Vector[ExtInstRule] = Vector(
    result("prefetch", Predicate.TypeOf(Vector(TypeClass.Void)), "Result Type must be void.", "ResultType"),
    rule(
      "prefetch",
      0,
      "ptr",
      Predicate.Pointer(Vector("CrossWorkgroup"), Vector.empty),
      "ptr must be a pointer ( global) to floating-point, integer or vector(2,3,4,8,16) of floating-point, integer values.",
      "Storage"
    ),
    rule(
      "prefetch",
      0,
      "ptr",
      Predicate.TypeShape(
        TypeRef.OperandPointee("ptr"),
        Vector(TypeClass.OneOf(Vector(TypeClass.Floating, TypeClass.Integer))),
        vectorSizes,
        Vector.empty,
        -1L
      ),
      "ptr must be a pointer ( global) to floating-point, integer or vector(2,3,4,8,16) of floating-point, integer values.",
      "Pointee"
    ),
    rule("prefetch", 1, "num elements", Predicate.SizeT, "num_elements must be size_t.", "SizeT")
  )

  private val vectorCounts: Vector[Long] = Vector(2L, 3L, 4L, 8L, 16L)

  private val globalLocalPrivateConstantGeneric: Vector[String] =
    Vector("CrossWorkgroup", "Workgroup", "Private", "Function", "UniformConstant", "Generic")
  private val globalLocalPrivateGeneric: Vector[String] =
    Vector("CrossWorkgroup", "Workgroup", "Private", "Function", "Generic")

  private def pointerOperand(
      name: String,
      storage: Vector[String],
      classes: Vector[TypeClass],
      widths: Vector[Long] = Vector.empty
  ): Predicate =
    all(
      Predicate.Pointer(storage, Vector.empty),
      Predicate.TypeShape(TypeRef.OperandPointee(name), classes, Vector(1L), widths, -1L)
    )

  private def vectorLoadRules(instruction: String, scalar: Boolean, half: Boolean): Vector[ExtInstRule] = {
    val pQuote =
      if (half) "p must be a pointer ( global , local , private , constant , generic ) to half ."
      else "p must be a pointer ( global , local , private , constant , generic ) to floating-point , integer ."
    val classes     = if (half) Vector(TypeClass.Floating) else Vector(TypeClass.Floating, TypeClass.Integer)
    val widths      = if (half) Vector(16L) else Vector.empty[Long]
    val resultShape =
      if (half) Predicate.Shape(Vector(TypeClass.Floating), if (scalar) Vector(1L) else vectorCounts, Vector.empty, -1L)
      else Predicate.Shape(Vector(TypeClass.Floating, TypeClass.Integer), vectorCounts, Vector.empty, -1L)
    val resultQuote =
      if (half && scalar) "Result Type must be float."
      else if (half) "Result Type must be vector(2,3,4,8,16) of float values."
      else "Result Type must be vector(2,3,4,8,16) of floating-point or integer values."
    Vector(
      rule(instruction, 0, "offset", Predicate.SizeT, "offset must be size_t.", "SizeT"),
      rule(
        instruction,
        1,
        "p",
        pointerOperand("p", globalLocalPrivateConstantGeneric, classes, widths),
        pQuote,
        "Pointer"
      ),
      rule(instruction, -1, "Result Type", resultShape, resultQuote, "Type")
    ) ++
      (if (scalar) Vector.empty
       else
         Vector(
           rule(instruction, 2, "n", Predicate.OneOf(vectorCounts), "n must be 2, 3, 4, 8 or 16.", "Value"),
           rule(
             instruction,
             -1,
             "Result Type",
             Predicate.ComponentCountEquals("n", TypeRef.Result),
             if (half) "Result Type component count must be equal to n."
             else
               "Result Type component count must be equal to n and its component type must be equal to the type pointed by p.",
             "Count"
           )
         )) ++
      (if (half) Vector.empty
       else
         Vector(
           rule(
             instruction,
             -1,
             "Result Type",
             Predicate.Relates(TypeRef.ResultComponent, TypeRef.OperandPointee("p"), TypeAspect.Type, equal = true),
             "Result Type component count must be equal to n and its component type must be equal to the type pointed by p.",
             "ComponentType"
           )
         ))
  }

  private def vectorStoreRules(instruction: String, half: Boolean, vector: Boolean): Vector[ExtInstRule] = {
    val (dataPredicate, dataQuote) =
      if (half && vector)
        (
          Predicate.Shape(Vector(TypeClass.Floating), vectorCounts, Vector(32L, 64L), -1L),
          "data must be vector(2,3,4,8,16) of float or double values."
        )
      else if (half)
        (
          Predicate.Shape(Vector(TypeClass.Floating), Vector(1L), Vector(32L, 64L), -1L),
          "data must be float or double ."
        )
      else
        (
          Predicate.Shape(Vector(TypeClass.Floating, TypeClass.Integer), vectorCounts, Vector.empty, -1L),
          "data must be vector(2,3,4,8,16) of floating-point or integer values."
        )
    val (pQuote, classes, widths) =
      if (half)
        (
          "p must be a pointer ( global , local , private , generic ) to half .",
          Vector(TypeClass.Floating),
          Vector(16L)
        )
      else
        (
          "p must be a pointer ( global , local , private , generic ) to floating-point , integer .",
          Vector(TypeClass.Floating, TypeClass.Integer),
          Vector.empty[Long]
        )
    Vector(
      rule(instruction, 0, "data", dataPredicate, dataQuote, "Type")
    ) ++
      (if (half) Vector.empty
       else
         Vector(
           rule(
             instruction,
             0,
             "data",
             Predicate.Relates(
               TypeRef.OperandComponent("data"),
               TypeRef.OperandPointee("p"),
               TypeAspect.Type,
               equal = true
             ),
             "data component type must be equal to the type pointed by p.",
             "ComponentType"
           )
         )) ++ Vector(
        rule(instruction, 1, "offset", Predicate.SizeT, "offset must be size_t.", "SizeT"),
        rule(instruction, 2, "p", pointerOperand("p", globalLocalPrivateGeneric, classes, widths), pQuote, "Pointer"),
        rule(
          instruction,
          -1,
          "Result Type",
          Predicate.TypeOf(Vector(TypeClass.Void)),
          "Result Type must be void.",
          "ResultType"
        )
      )
  }

  private def shuffleRules(instruction: String, vectors: Vector[String]): Vector[ExtInstRule] = {
    val maskIndex = vectors.length
    val shape     = Predicate.Shape(
      Vector(TypeClass.Floating, TypeClass.Integer),
      Vector(2L, 4L, 8L, 16L),
      Vector.empty,
      -1L
    )
    val shapeQuote =
      if (vectors.length > 1)
        "Result Type, x and y must be vector(2,4,8,16) of floating-point or integer values."
      else "Result Type and x must be vector(2,4,8,16) of floating-point or integer values."
    vectors.zipWithIndex.map { (operand, index) =>
      rule(instruction, index, operand, shape, shapeQuote, "Shape")
    } ++ Vector(
      rule(
        instruction,
        maskIndex,
        "shuffle mask",
        Predicate.Shape(Vector(TypeClass.Integer), Vector(2L, 4L, 8L, 16L), Vector.empty, -1L),
        "shuffle mask must be vector(2,4,8,16) of integer values.",
        "Shape"
      ),
      rule(
        instruction,
        maskIndex,
        "shuffle mask",
        relates(TypeRef.Operand("shuffle mask"), TypeRef.Result, TypeAspect.ComponentWidth),
        "The size of each component in shuffle mask must match the size of each component in Result Type.",
        "Width"
      ),
      rule(
        instruction,
        maskIndex,
        "shuffle mask",
        relates(TypeRef.Result, TypeRef.Operand("shuffle mask"), TypeAspect.ComponentCount),
        "Result Type must have the same component type as x and component count as shuffle mask.",
        "Count"
      ),
      rule(
        instruction,
        0,
        "x",
        relates(TypeRef.ResultComponent, TypeRef.OperandComponent("x"), TypeAspect.Type),
        "Result Type must have the same component type as x and component count as shuffle mask.",
        "Component"
      )
    ) ++
      (if (vectors.length > 1)
         Vector(
           rule(
             instruction,
             0,
             "x",
             Predicate.Relation(TypeRelation.SameAs(5)),
             "x and y must be of the same type.",
             "SameType"
           )
         )
       else Vector.empty)
  }

  private def upsampleRules(instruction: String): Vector[ExtInstRule] = {
    val shape = Predicate.Shape(Vector(TypeClass.Integer), vectorSizes, Vector(8L, 16L, 32L), -1L)
    val quote = "hi and lo must be i8 , i16 or i32 or vector(2,3,4,8,16) of i8 , i16 or i32 values."
    Vector(
      rule(instruction, 0, "hi", shape, quote, "Shape"),
      rule(instruction, 1, "lo", shape, quote, "Shape"),
      rule(
        instruction,
        1,
        "lo",
        Predicate.Relation(TypeRelation.SameAs(4)),
        "hi and lo operands must be of the same type.",
        "SameType"
      ),
      rule(
        instruction,
        0,
        "hi",
        relates(TypeRef.Result, TypeRef.Operand("hi"), TypeAspect.ComponentCount),
        "Result Type must have the same component count as hi and lo operands.",
        "Count"
      )
    )
  }

  private def vectorRules: Vector[ExtInstRule] =
    vectorLoadRules("vloadn", scalar = false, half = false) ++
      vectorLoadRules("vload_half", scalar = true, half = true) ++
      vectorLoadRules("vload_halfn", scalar = false, half = true) ++
      vectorLoadRules("vloada_halfn", scalar = false, half = true) ++
      vectorStoreRules("vstoren", half = false, vector = true) ++
      Vector("vstore_half", "vstore_half_r").flatMap(vectorStoreRules(_, half = true, vector = false)) ++
      Vector("vstore_halfn", "vstore_halfn_r", "vstorea_halfn", "vstorea_halfn_r")
        .flatMap(vectorStoreRules(_, half = true, vector = true)) ++
      shuffleRules("shuffle", Vector("x")) ++
      shuffleRules("shuffle2", Vector("x", "y")) ++
      upsampleRules("u_upsample") ++
      upsampleRules("s_upsample")

  val extended: Vector[(String, Vector[ExtInstRule])] = Vector(
    "extendedOpenCL" -> (
      mathFamilies ++
        conversions ++
        stepRules ++
        pownRules ++
        ldexpRules ++
        ilogbRules ++
        nanRules ++
        crossRules ++
        lengthRules ++
        distanceRules ++
        pointerPairRules("fract", "ptr") ++
        pointerPairRules("modf", "iptr") ++
        pointerPairRules("sincos", "cosval") ++
        frexpRules ++
        remquoRules ++
        selectRules ++
        bitselectRules ++
        printfRules ++
        prefetchRules ++
        vectorRules
    )
  )
}
