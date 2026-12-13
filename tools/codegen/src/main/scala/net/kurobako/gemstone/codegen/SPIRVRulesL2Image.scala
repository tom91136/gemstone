package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass

object SPIRVRulesL2Image {

  private def spec(opcode: String, quote: String): Citation = Citation.core("", opcode, quote)

  private def rule(
      opcode: String,
      operand: String,
      predicate: Predicate,
      citation: Citation,
      detail: String = ""
  ): Rule =
    Rule(opcode, operand, predicate, citation, detail)

  private val integerScalar = Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector.empty[Long], -1L)
  private val integerAny    = Predicate.Shape(Vector(TypeClass.Integer), Vector.empty[Long], Vector.empty[Long], -1L)
  private val float32       = Predicate.Shape(Vector(TypeClass.Floating), Vector.empty[Long], Vector.empty[Long], 32L)
  private val float2        = Predicate.Shape(Vector(TypeClass.Floating), Vector(2L), Vector.empty[Long], -1L)

  private def image(
      throughSampledImage: Boolean,
      dims: Vector[String] = Vector.empty,
      sampled: Vector[Long] = Vector.empty,
      ms: Vector[Long] = Vector.empty,
      arrayed: Vector[Long] = Vector.empty,
      pointer: Boolean = false
  ): Predicate = Predicate.Image(throughSampledImage, dims, sampled, ms, arrayed, pointer)

  private val queries: Vector[Rule] = Vector(
    rule(
      "OpImageQueryFormat",
      "IdResultType",
      integerScalar,
      spec("OpImageQueryFormat", "Result Type must be a scalar integer type.")
    ),
    rule(
      "OpImageQueryFormat",
      "Image",
      image(throughSampledImage = false),
      spec("OpImageQueryFormat", "Image must be an object whose type is OpTypeImage.")
    ),
    rule(
      "OpImageQueryOrder",
      "IdResultType",
      integerScalar,
      spec("OpImageQueryOrder", "Result Type must be a scalar integer type.")
    ),
    rule(
      "OpImageQueryOrder",
      "Image",
      image(throughSampledImage = false),
      spec("OpImageQueryOrder", "Image must be an object whose type is OpTypeImage.")
    ),
    rule(
      "OpImageQuerySize",
      "IdResultType",
      integerAny,
      spec("OpImageQuerySize", "Result Type must be an integer type scalar or vector.")
    ),
    rule(
      "OpImageQuerySize",
      "Image",
      image(throughSampledImage = false, dims = Vector("1D", "2D", "3D", "Cube", "Rect", "Buffer")),
      spec(
        "OpImageQuerySize",
        "Image must be an object whose type is OpTypeImage. Its Dim operand must be one of those listed under Result Type, above."
      )
    ),
    rule(
      "OpImageQuerySize",
      "Image",
      Predicate.Implies(
        image(throughSampledImage = false, dims = Vector("1D", "2D", "3D", "Cube")),
        Predicate.AnyOf(Vector(
          image(throughSampledImage = false, ms = Vector(1L)),
          image(throughSampledImage = false, sampled = Vector(0L, 2L))
        ))
      ),
      spec(
        "OpImageQuerySize",
        "Additionally, if its Dim is 1D, 2D, 3D, or Cube, it must also have either an MS of 1 or a Sampled of 0 or 2."
      ),
      detail = "MSOrSampled"
    ),
    rule(
      "OpImageQueryLod",
      "IdResultType",
      float2,
      spec("OpImageQueryLod", "Result Type must be a two-component floating-point type vector.")
    ),
    rule(
      "OpImageQueryLod",
      "Sampled Image",
      image(throughSampledImage = true, dims = Vector("1D", "2D", "3D", "Cube"), ms = Vector(0L)),
      spec(
        "OpImageQueryLod",
        "Sampled Image must be an object whose type is OpTypeSampledImage. Its OpTypeImage Dim operand must be one of 1D, 2D, 3D, or Cube, and its MS must be 0."
      )
    ),
    rule(
      "OpImageQueryLod",
      "Coordinate",
      float32,
      spec("OpImageQueryLod", "Coordinate must be a scalar or vector of 32-bit floating-point type.")
    ),
    rule(
      "OpImageQueryLevels",
      "IdResultType",
      integerScalar,
      spec("OpImageQueryLevels", "Result Type must be a scalar integer type.")
    ),
    rule(
      "OpImageQueryLevels",
      "Image",
      image(throughSampledImage = false, dims = Vector("1D", "2D", "3D", "Cube"), ms = Vector(0L)),
      spec(
        "OpImageQueryLevels",
        "Image must be an object whose type is OpTypeImage. Its Dim operand must be one of 1D, 2D, 3D, or Cube, and its MS must be 0."
      )
    ),
    rule(
      "OpImageQuerySamples",
      "IdResultType",
      integerScalar,
      spec("OpImageQuerySamples", "Result Type must be a scalar integer type.")
    ),
    rule(
      "OpImageQuerySamples",
      "Image",
      image(throughSampledImage = false, dims = Vector("2D"), ms = Vector(1L)),
      spec(
        "OpImageQuerySamples",
        "Image must be an object whose type is OpTypeImage. Its Dim operand must be one of 2D and MS of 1."
      )
    )
  )

  val families: Vector[(String, Vector[Rule])] = Vector("imageQueries" -> queries)
}
