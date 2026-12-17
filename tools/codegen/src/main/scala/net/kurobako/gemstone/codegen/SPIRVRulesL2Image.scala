package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeCheck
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
      "OpImageQuerySize",
      "IdResultType",
      Predicate.ResultComponentsOfImage(2),
      spec(
        "OpImageQuerySize",
        "1 for the 1D and Buffer dimensionalities, 2 for the 2D, Cube, and Rect dimensionalities, 3 for the 3D dimensionality, plus 1 more if the image type is arrayed."
      ),
      detail = "Components"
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

  private val fourComponents =
    Predicate.Shape(Vector(TypeClass.Floating, TypeClass.Integer), Vector(4L), Vector.empty[Long], -1L)
  private val drefScalar        = Predicate.Shape(Vector(TypeClass.Floating), Vector(1L), Vector.empty[Long], 32L)
  private val sampledImageValue = Predicate.ValueOf(Vector(TypeClass.SampledImage))
  private val nonBufferDims     = Vector("1D", "2D", "3D", "Cube", "Rect", "SubpassData")
  private val nonSubpassDims    = Vector("1D", "2D", "3D", "Cube", "Rect", "Buffer")
  private val projDims          = Vector("1D", "2D", "3D", "Rect")

  private def fourComponentResult(opcode: String): Vector[Rule] = Vector(
    rule(
      opcode,
      "IdResultType",
      fourComponents,
      spec(opcode, "Result Type must be a vector of four components of floating-point type or integer type."),
      detail = "Components"
    ),
    rule(
      opcode,
      "IdResultType",
      Predicate.ComponentOfImage(-1, 2),
      spec(
        opcode,
        "Its components must be the same as Sampled Type of the underlying OpTypeImage (unless that underlying Sampled Type is OpTypeVoid)."
      ),
      detail = "SampledType"
    )
  )

  private def drefResult(opcode: String): Vector[Rule] = Vector(
    rule(
      opcode,
      "IdResultType",
      Predicate.Shape(Vector(TypeClass.Floating, TypeClass.Integer), Vector(1L), Vector.empty[Long], -1L),
      spec(opcode, "Result Type must be a scalar of integer type or floating-point type."),
      detail = "Class"
    ),
    rule(
      opcode,
      "IdResultType",
      Predicate.ComponentOfImage(-1, 2),
      spec(opcode, "It must be the same as Sampled Type of the underlying OpTypeImage."),
      detail = "SampledType"
    )
  )

  private def sampledImageOperand(opcode: String, proj: Boolean): Vector[Rule] = Vector(
    rule(
      opcode,
      "Sampled Image",
      sampledImageValue,
      spec(opcode, "Sampled Image must be an object whose type is OpTypeSampledImage."),
      detail = "Class"
    ),
    if (proj)
      rule(
        opcode,
        "Sampled Image",
        image(throughSampledImage = true, dims = projDims, ms = Vector(0L), arrayed = Vector(0L)),
        spec(
          opcode,
          "The Dim operand of the underlying OpTypeImage must be 1D, 2D, 3D, or Rect, and the Arrayed and MS operands must be 0."
        ),
        detail = "Constraints"
      )
    else
      rule(
        opcode,
        "Sampled Image",
        image(throughSampledImage = true, dims = nonBufferDims, ms = Vector(0L)),
        spec(
          opcode,
          "Its OpTypeImage must not have a Dim of Buffer. The MS operand of the underlying OpTypeImage must be 0."
        ),
        detail = "Constraints"
      )
  )

  private val halfFloat = Predicate.HasCapability("Float16ImageAMD")

  private def float16(components: Vector[Long]): Predicate =
    Predicate.Shape(Vector(TypeClass.Floating), components, Vector(16L), -1L)

  private def halfOr(shape32: Predicate, components16: Vector[Long]): Predicate =
    Predicate.AnyOf(Vector(shape32, Predicate.All(Vector(halfFloat, float16(components16)))))

  private val coordinateHalfQuote = "scalar or vector of floating-point (incl. 16-bit OpTypeFloat) type"

  private def maskHalfOr(
      bit: String,
      parameter: Int,
      classes: Vector[TypeClass],
      components: Vector[Long]
  ): Predicate =
    Predicate.AnyOf(Vector(
      Predicate.MaskParameter(bit, parameter, Vector(TypeCheck.Shape(classes, components, Vector(32L)))),
      Predicate.All(Vector(
        halfFloat,
        Predicate.MaskParameter(
          bit,
          parameter,
          Vector(TypeCheck.Shape(Vector(TypeClass.Floating), components, Vector(16L)))
        )
      ))
    ))

  private def coordinateOperand(
      opcode: String,
      extra: Int,
      typePredicate: Predicate,
      typeQuote: String
  ): Vector[Rule] =
    Vector(
      rule(
        opcode,
        "Coordinate",
        halfOr(typePredicate, Vector.empty[Long]),
        Citation.WithException(spec(opcode, typeQuote), Citation.halfFloatFetch(coordinateHalfQuote)),
        detail = "Type"
      ),
      rule(
        opcode,
        "Coordinate",
        Predicate.ImageCoordinateAtLeast(2, extra),
        spec(opcode, "as needed by the definition of Sampled Image"),
        detail = if (extra > 0) "ProjDimensions" else "Dimensions"
      )
    )

  private val explicitCoordinate =
    Predicate.Shape(Vector(TypeClass.Floating, TypeClass.Integer), Vector.empty[Long], Vector(32L), -1L)

  private val coordinateFloatQuoteText = "Coordinate must be a scalar or vector of 32-bit floating-point type."

  private val coordinateVectorQuoteText = "Coordinate must be a vector of 32-bit floating-point type."

  private val sampling: Vector[Rule] =
    Vector(
      rule(
        "OpImageSampleImplicitLod",
        "Coordinate",
        Predicate.ImageCoordinateAtLeast(2, 0),
        spec("OpImageSampleImplicitLod", "as needed by the definition of Sampled Image"),
        detail = "Dimensions"
      )
    ) ++
      fourComponentResult("OpImageSampleExplicitLod") ++
      sampledImageOperand("OpImageSampleExplicitLod", proj = false) ++
      coordinateOperand(
        "OpImageSampleExplicitLod",
        0,
        explicitCoordinate,
        "Coordinate must be a scalar or vector of 32-bit floating-point type or 32-bit integer type."
      ) ++
      Vector(
        rule(
          "OpImageSampleExplicitLod",
          "Coordinate",
          Predicate.Implies(
            Predicate.Shape(Vector(TypeClass.Integer), Vector.empty[Long], Vector(32L), -1L),
            Predicate.HasCapability("Kernel")
          ),
          spec("OpImageSampleExplicitLod", "Unless the Kernel capability is declared, it must be floating point."),
          detail = "Kernel"
        )
      ) ++
      drefResult("OpImageSampleDrefImplicitLod") ++
      sampledImageOperand("OpImageSampleDrefImplicitLod", proj = false) ++
      coordinateOperand("OpImageSampleDrefImplicitLod", 0, float32, coordinateFloatQuoteText) ++
      Vector(
        rule(
          "OpImageSampleDrefImplicitLod",
          "Dref",
          drefScalar,
          spec("OpImageSampleDrefImplicitLod", "It must be a 32-bit floating-point type scalar."),
          detail = "Value"
        )
      ) ++
      drefResult("OpImageSampleDrefExplicitLod") ++
      sampledImageOperand("OpImageSampleDrefExplicitLod", proj = false) ++
      coordinateOperand("OpImageSampleDrefExplicitLod", 0, float32, coordinateFloatQuoteText) ++
      Vector(
        rule(
          "OpImageSampleDrefExplicitLod",
          "Dref",
          drefScalar,
          spec("OpImageSampleDrefExplicitLod", "It must be a 32-bit floating-point type scalar."),
          detail = "Value"
        )
      ) ++
      fourComponentResult("OpImageSampleProjImplicitLod") ++
      sampledImageOperand("OpImageSampleProjImplicitLod", proj = true) ++
      coordinateOperand("OpImageSampleProjImplicitLod", 1, float32, coordinateVectorQuoteText) ++
      fourComponentResult("OpImageSampleProjExplicitLod") ++
      sampledImageOperand("OpImageSampleProjExplicitLod", proj = true) ++
      coordinateOperand("OpImageSampleProjExplicitLod", 1, float32, coordinateVectorQuoteText) ++
      drefResult("OpImageSampleProjDrefImplicitLod") ++
      sampledImageOperand("OpImageSampleProjDrefImplicitLod", proj = true) ++
      coordinateOperand("OpImageSampleProjDrefImplicitLod", 1, float32, coordinateVectorQuoteText) ++
      Vector(
        rule(
          "OpImageSampleProjDrefImplicitLod",
          "Dref",
          drefScalar,
          spec("OpImageSampleProjDrefImplicitLod", "must be a 32-bit floating-point type scalar"),
          detail = "Value"
        )
      ) ++
      drefResult("OpImageSampleProjDrefExplicitLod") ++
      sampledImageOperand("OpImageSampleProjDrefExplicitLod", proj = true) ++
      coordinateOperand("OpImageSampleProjDrefExplicitLod", 1, float32, coordinateVectorQuoteText) ++
      Vector(
        rule(
          "OpImageSampleProjDrefExplicitLod",
          "Dref",
          drefScalar,
          spec("OpImageSampleProjDrefExplicitLod", "must be a 32-bit floating-point type scalar"),
          detail = "Value"
        )
      )

  private val integer32Scalar =
    Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector(32L), -1L)
  private val integer32 =
    Predicate.Shape(Vector(TypeClass.Integer), Vector.empty[Long], Vector(32L), -1L)

  private val gatherSampledImageDims = Vector("2D", "Cube", "Rect")

  private val fetchGather: Vector[Rule] = Vector(
    rule(
      "OpImageFetch",
      "Coordinate",
      Predicate.Implies(integer32, Predicate.ImageCoordinateAtLeast(2, 0)),
      spec("OpImageFetch", "as needed by the definition of Sampled Image"),
      detail = "Dimensions"
    ),
    rule(
      "OpImageGather",
      "IdResultType",
      fourComponents,
      spec("OpImageGather", "Result Type must be a vector of four components of floating-point type or integer type."),
      detail = "Components"
    ),
    rule(
      "OpImageGather",
      "IdResultType",
      Predicate.ComponentOfImage(-1, 2),
      spec(
        "OpImageGather",
        "Its components must be the same as Sampled Type of the underlying OpTypeImage (unless that underlying Sampled Type is OpTypeVoid)."
      ),
      detail = "SampledType"
    ),
    rule(
      "OpImageGather",
      "Sampled Image",
      sampledImageValue,
      spec("OpImageGather", "Sampled Image must be an object whose type is OpTypeSampledImage."),
      detail = "Class"
    ),
    rule(
      "OpImageGather",
      "Sampled Image",
      image(throughSampledImage = true, dims = gatherSampledImageDims, ms = Vector(0L)),
      spec(
        "OpImageGather",
        "Its OpTypeImage must have a Dim of 2D, Cube, or Rect. The MS operand of the underlying OpTypeImage must be 0."
      ),
      detail = "Constraints"
    ),
    rule(
      "OpImageGather",
      "Coordinate",
      float32,
      Citation.WithException(
        spec("OpImageGather", "Coordinate must be a scalar or vector of 32-bit floating-point type."),
        Citation.halfFloatFetch(coordinateHalfQuote)
      )
    ),
    rule(
      "OpImageGather",
      "Coordinate",
      Predicate.Implies(float32, Predicate.ImageCoordinateAtLeast(2, 0)),
      spec("OpImageGather", "as needed by the definition of Sampled Image"),
      detail = "Dimensions"
    ),
    rule(
      "OpImageGather",
      "Component",
      integer32Scalar,
      spec("OpImageGather", "It must be a 32-bit integer type scalar.")
    ),
    rule(
      "OpImageDrefGather",
      "IdResultType",
      fourComponents,
      spec(
        "OpImageDrefGather",
        "Result Type must be a vector of four components of floating-point type or integer type."
      ),
      detail = "Components"
    ),
    rule(
      "OpImageDrefGather",
      "IdResultType",
      Predicate.ComponentOfImage(-1, 2),
      spec(
        "OpImageDrefGather",
        "Its components must be the same as Sampled Type of the underlying OpTypeImage (unless that underlying Sampled Type is OpTypeVoid)."
      ),
      detail = "SampledType"
    ),
    rule(
      "OpImageDrefGather",
      "Sampled Image",
      sampledImageValue,
      spec("OpImageDrefGather", "Sampled Image must be an object whose type is OpTypeSampledImage."),
      detail = "Class"
    ),
    rule(
      "OpImageDrefGather",
      "Sampled Image",
      image(throughSampledImage = true, dims = gatherSampledImageDims, ms = Vector(0L)),
      spec(
        "OpImageDrefGather",
        "Its OpTypeImage must have a Dim of 2D, Cube, or Rect. The MS operand of the underlying OpTypeImage must be 0."
      ),
      detail = "Constraints"
    ),
    rule(
      "OpImageDrefGather",
      "Coordinate",
      float32,
      Citation.WithException(
        spec("OpImageDrefGather", "Coordinate must be a scalar or vector of 32-bit floating-point type."),
        Citation.halfFloatFetch(coordinateHalfQuote)
      )
    ),
    rule(
      "OpImageDrefGather",
      "Coordinate",
      Predicate.Implies(float32, Predicate.ImageCoordinateAtLeast(2, 0)),
      spec("OpImageDrefGather", "as needed by the definition of Sampled Image"),
      detail = "Dimensions"
    ),
    rule(
      "OpImageDrefGather",
      "Dref",
      drefScalar,
      spec("OpImageDrefGather", "It must be a 32-bit floating-point type scalar.")
    ),
    rule(
      "OpImageRead",
      "Coordinate",
      Predicate.Implies(explicitCoordinate, Predicate.ImageCoordinateAtLeast(2, 0)),
      spec("OpImageRead", "as needed by the definition of Image"),
      detail = "Dimensions"
    ),
    rule(
      "OpImageRead",
      "Image",
      Predicate.Implies(
        image(throughSampledImage = false, dims = nonSubpassDims),
        Predicate.AnyOf(Vector(
          Predicate.Not(Predicate.ImageFormat(Vector(0L))),
          Predicate.HasCapability("StorageImageReadWithoutFormat"),
          Predicate.HasCapability("Kernel")
        ))
      ),
      spec(
        "OpImageRead",
        "If the Image Dim operand is not SubpassData, the Image Format must not be Unknown, unless the StorageImageReadWithoutFormat or Kernel Capabilities were declared."
      ),
      detail = "Format"
    ),
    rule(
      "OpImageWrite",
      "Image",
      Predicate.AnyOf(Vector(
        Predicate.Not(Predicate.ImageFormat(Vector(0L))),
        Predicate.HasCapability("StorageImageWriteWithoutFormat"),
        Predicate.HasCapability("Kernel")
      )),
      spec(
        "OpImageWrite",
        "The Image Format must not be Unknown, unless the StorageImageWriteWithoutFormat or Kernel Capabilities were declared."
      ),
      detail = "Format"
    ),
    rule(
      "OpImageWrite",
      "Coordinate",
      Predicate.Implies(explicitCoordinate, Predicate.ImageCoordinateAtLeast(0, 0)),
      spec("OpImageWrite", "as needed by the definition of Image"),
      detail = "Dimensions"
    )
  )

  private val texelVector =
    TypeCheck.Shape(Vector(TypeClass.Floating, TypeClass.Integer), Vector(4L), Vector.empty[Long])
  private val texelScalar =
    TypeCheck.Shape(Vector(TypeClass.Floating, TypeClass.Integer), Vector(1L), Vector.empty[Long])
  private val texelAny =
    TypeCheck.Shape(Vector(TypeClass.Floating, TypeClass.Integer), Vector.empty[Long], Vector.empty[Long])
  private val vectorTexelQuote =
    "The second member must be a vector of four components of floating-point type or integer type."
  private val scalarTexelQuote = "The second member must be a scalar of integer type or floating-point type."
  private val anyTexelQuote    = "The second member must be a scalar or vector of floating-point type or integer type."

  private def sparseResult(opcode: String, second: TypeCheck, secondQuote: String): Vector[Rule] = Vector(
    rule(
      opcode,
      "IdResultType",
      Predicate.TypeOf(Vector(TypeClass.StructOf(2L, TypeClass.NonPointer))),
      spec(opcode, "Result Type must be an OpTypeStruct with two members."),
      detail = "Struct"
    ),
    rule(
      opcode,
      "IdResultType",
      Predicate.ResultMember(0, Vector(TypeCheck.Shape(Vector(TypeClass.Integer), Vector(1L), Vector.empty[Long]))),
      spec(opcode, "type must be an integer type scalar"),
      detail = "ResidencyCode"
    ),
    rule(opcode, "IdResultType", Predicate.ResultMember(1, Vector(second)), spec(opcode, secondQuote), detail = "Texel")
  )

  private def sparseDref(opcode: String): Vector[Rule] = Vector(
    rule(opcode, "Dref", drefScalar, spec(opcode, "It must be a 32-bit floating-point type scalar."), detail = "Value")
  )

  private def sparseCoordinate(opcode: String, coordinateType: Predicate, quote: String): Vector[Rule] =
    coordinateOperand(opcode, 0, coordinateType, quote)

  private val sparseInstructions: Vector[Rule] =
    sparseResult("OpImageSparseSampleImplicitLod", texelVector, vectorTexelQuote) ++
      sampledImageOperand("OpImageSparseSampleImplicitLod", proj = false) ++
      sparseCoordinate("OpImageSparseSampleImplicitLod", float32, coordinateFloatQuoteText) ++
      sparseResult("OpImageSparseSampleExplicitLod", texelVector, vectorTexelQuote) ++
      sampledImageOperand("OpImageSparseSampleExplicitLod", proj = false) ++
      sparseCoordinate(
        "OpImageSparseSampleExplicitLod",
        explicitCoordinate,
        "Coordinate must be a scalar or vector of 32-bit floating-point type or 32-bit integer type."
      ) ++
      Vector(
        rule(
          "OpImageSparseSampleExplicitLod",
          "Coordinate",
          Predicate.Implies(integer32, Predicate.HasCapability("Kernel")),
          spec(
            "OpImageSparseSampleExplicitLod",
            "Unless the Kernel capability is declared, it must be floating point."
          ),
          detail = "Kernel"
        )
      ) ++
      sparseResult("OpImageSparseSampleDrefImplicitLod", texelScalar, scalarTexelQuote) ++
      sampledImageOperand("OpImageSparseSampleDrefImplicitLod", proj = false) ++
      sparseCoordinate("OpImageSparseSampleDrefImplicitLod", float32, coordinateFloatQuoteText) ++
      sparseDref("OpImageSparseSampleDrefImplicitLod") ++
      sparseResult("OpImageSparseSampleDrefExplicitLod", texelScalar, scalarTexelQuote) ++
      sampledImageOperand("OpImageSparseSampleDrefExplicitLod", proj = false) ++
      sparseCoordinate("OpImageSparseSampleDrefExplicitLod", float32, coordinateFloatQuoteText) ++
      sparseDref("OpImageSparseSampleDrefExplicitLod") ++
      Vector(
        rule(
          "OpImageSparseFetch",
          "IdResultType",
          Predicate.TypeOf(Vector(TypeClass.StructOf(2L, TypeClass.NonPointer))),
          spec("OpImageSparseFetch", "Result Type must be an OpTypeStruct with two members."),
          detail = "Struct"
        ),
        rule(
          "OpImageSparseFetch",
          "IdResultType",
          Predicate.ResultMember(
            0,
            Vector(TypeCheck.Shape(Vector(TypeClass.Integer), Vector(1L), Vector.empty[Long]))
          ),
          spec("OpImageSparseFetch", "type must be an integer type scalar"),
          detail = "ResidencyCode"
        ),
        rule(
          "OpImageSparseFetch",
          "IdResultType",
          Predicate.ResultMember(1, Vector(texelVector)),
          spec("OpImageSparseFetch", vectorTexelQuote),
          detail = "Texel"
        ),
        rule(
          "OpImageSparseFetch",
          "Image",
          image(throughSampledImage = false, dims = Vector("1D", "2D", "3D", "Rect", "Buffer", "SubpassData")),
          spec(
            "OpImageSparseFetch",
            "Image must be an object whose type is OpTypeImage. Its Dim operand must not be Cube."
          ),
          detail = "NotCube"
        ),
        rule(
          "OpImageSparseFetch",
          "Coordinate",
          integer32,
          spec("OpImageSparseFetch", "Coordinate must be a 32-bit scalar or vector of integer type.")
        ),
        rule(
          "OpImageSparseFetch",
          "Coordinate",
          Predicate.Implies(integer32, Predicate.ImageCoordinateAtLeast(2, 0)),
          spec("OpImageSparseFetch", "as needed by the definition of Sampled Image"),
          detail = "Dimensions"
        )
      ) ++
      sparseResult("OpImageSparseGather", texelVector, vectorTexelQuote) ++
      Vector(
        rule(
          "OpImageSparseGather",
          "Sampled Image",
          sampledImageValue,
          spec("OpImageSparseGather", "Sampled Image must be an object whose type is OpTypeSampledImage."),
          detail = "Class"
        ),
        rule(
          "OpImageSparseGather",
          "Sampled Image",
          image(throughSampledImage = true, dims = gatherSampledImageDims),
          spec(
            "OpImageSparseGather",
            "Its OpTypeImage must have a Dim of 2D, Cube, or Rect."
          ),
          detail = "Constraints"
        ),
        rule(
          "OpImageSparseGather",
          "Coordinate",
          float32,
          spec("OpImageSparseGather", "Coordinate must be a scalar or vector of 32-bit floating-point type.")
        ),
        rule(
          "OpImageSparseGather",
          "Coordinate",
          Predicate.Implies(float32, Predicate.ImageCoordinateAtLeast(2, 0)),
          spec("OpImageSparseGather", "as needed by the definition of Sampled Image"),
          detail = "Dimensions"
        ),
        rule(
          "OpImageSparseGather",
          "Component",
          integer32Scalar,
          spec("OpImageSparseGather", "It must be a 32-bit integer type scalar.")
        )
      ) ++
      sparseResult("OpImageSparseDrefGather", texelVector, vectorTexelQuote) ++
      Vector(
        rule(
          "OpImageSparseDrefGather",
          "Sampled Image",
          sampledImageValue,
          spec("OpImageSparseDrefGather", "Sampled Image must be an object whose type is OpTypeSampledImage."),
          detail = "Class"
        ),
        rule(
          "OpImageSparseDrefGather",
          "Sampled Image",
          image(throughSampledImage = true, dims = gatherSampledImageDims),
          spec("OpImageSparseDrefGather", "Its OpTypeImage must have a Dim of 2D, Cube, or Rect."),
          detail = "Constraints"
        ),
        rule(
          "OpImageSparseDrefGather",
          "Coordinate",
          float32,
          spec("OpImageSparseDrefGather", "Coordinate must be a scalar or vector of 32-bit floating-point type.")
        ),
        rule(
          "OpImageSparseDrefGather",
          "Coordinate",
          Predicate.Implies(float32, Predicate.ImageCoordinateAtLeast(2, 0)),
          spec("OpImageSparseDrefGather", "as needed by the definition of Sampled Image"),
          detail = "Dimensions"
        ),
        rule(
          "OpImageSparseDrefGather",
          "Dref",
          drefScalar,
          spec("OpImageSparseDrefGather", "It must be a 32-bit floating-point type scalar.")
        )
      ) ++
      Vector(
        rule(
          "OpImageSparseTexelsResident",
          "IdResultType",
          Predicate.TypeOf(Vector(TypeClass.Bool)),
          spec("OpImageSparseTexelsResident", "Result Type must be a Boolean type scalar.")
        ),
        rule(
          "OpImageSparseTexelsResident",
          "Resident Code",
          Predicate.SparseResidentCode,
          spec(
            "OpImageSparseTexelsResident",
            "Resident Code is a value from an OpImageSparse"
          )
        )
      ) ++
      sparseResult("OpImageSparseRead", texelAny, anyTexelQuote) ++
      Vector(
        rule(
          "OpImageSparseRead",
          "Image",
          image(throughSampledImage = false, sampled = Vector(2L)),
          spec("OpImageSparseRead", "Image must be an object whose type is OpTypeImage with a Sampled operand of 2.")
        ),
        rule(
          "OpImageSparseRead",
          "Image",
          image(throughSampledImage = false, dims = nonSubpassDims),
          spec("OpImageSparseRead", "The Image Dim operand must not be SubpassData."),
          detail = "NotSubpass"
        ),
        rule(
          "OpImageSparseRead",
          "Coordinate",
          explicitCoordinate,
          spec(
            "OpImageSparseRead",
            "Coordinate must be a scalar or vector of 32-bit floating-point type or 32-bit integer type."
          )
        ),
        rule(
          "OpImageSparseRead",
          "Coordinate",
          Predicate.Implies(explicitCoordinate, Predicate.ImageCoordinateAtLeast(2, 0)),
          spec("OpImageSparseRead", "as needed by the definition of Image"),
          detail = "Dimensions"
        ),
        rule(
          "OpImageSparseRead",
          "Image",
          Predicate.AnyOf(Vector(
            Predicate.Not(Predicate.ImageFormat(Vector(0L))),
            Predicate.HasCapability("StorageImageReadWithoutFormat"),
            Predicate.HasCapability("Kernel")
          )),
          spec(
            "OpImageSparseRead",
            "The Image Format must not be Unknown unless the StorageImageReadWithoutFormat or Kernel Capabilities were declared."
          ),
          detail = "Format"
        )
      )

  private def imageMask(bit: String, parameter: Int, checks: Vector[TypeCheck]): Predicate =
    Predicate.MaskParameter(bit, parameter, checks)

  private val maskSection = "3.2.13 Image Operands"

  val kinds: Vector[(String, String, Predicate, Citation)] = Vector(
    (
      "ImageOperands.NonZero",
      "ImageOperands",
      Predicate.NotOneOf(Vector(0L)),
      Citation.core(maskSection, "", "At least one bit must be set")
    ),
    (
      "ImageOperands.Bias",
      "ImageOperands",
      maskHalfOr("Bias", 0, Vector(TypeClass.Floating), Vector(1L)),
      Citation.WithException(
        Citation.core(maskSection, "", "It must be a 32-bit floating-point type scalar using the IEEE 754 encoding."),
        Citation.halfFloatFetch("floating-point type (incl. 16-bit OpTypeFloat) scalar")
      )
    ),
    (
      "ImageOperands.Lod",
      "ImageOperands",
      maskHalfOr("Lod", 0, Vector(TypeClass.Floating, TypeClass.Integer), Vector(1L)),
      Citation.WithException(
        Citation.core(
          maskSection,
          "",
          "For sampling operations, it must be a 32-bit floating-point type scalar using the IEEE 754 encoding. For fetch operations, it must be a 32-bit integer type scalar."
        ),
        Citation.halfFloatFetch(
          "For sampling operations, it must be a floating-point type (incl. 16-bit OpTypeFloat) scalar."
        )
      )
    ),
    (
      "ImageOperands.Grad.Dx",
      "ImageOperands",
      maskHalfOr("Grad", 0, Vector(TypeClass.Floating), Vector.empty[Long]),
      Citation.WithException(
        Citation.core(
          maskSection,
          "",
          "They must be a scalar or vector of 32-bits floating-point type using the IEEE 754 encoding."
        ),
        Citation.halfFloatFetch("incl. 16-bit OpTypeFloat")
      )
    ),
    (
      "ImageOperands.Grad.Dy",
      "ImageOperands",
      maskHalfOr("Grad", 1, Vector(TypeClass.Floating), Vector.empty[Long]),
      Citation.WithException(
        Citation.core(
          maskSection,
          "",
          "They must be a scalar or vector of 32-bits floating-point type using the IEEE 754 encoding."
        ),
        Citation.halfFloatFetch("incl. 16-bit OpTypeFloat")
      )
    ),
    (
      "ImageOperands.ConstOffset",
      "ImageOperands",
      imageMask(
        "ConstOffset",
        0,
        Vector(
          TypeCheck.Shape(Vector(TypeClass.Integer), Vector.empty[Long], Vector(32L)),
          TypeCheck.Constant
        )
      ),
      Citation.core(
        maskSection,
        "",
        "It must be an <id> of a constant instruction with a 32-bit scalar or vector integer type."
      )
    ),
    (
      "ImageOperands.Offset",
      "ImageOperands",
      imageMask(
        "Offset",
        0,
        Vector(TypeCheck.Shape(Vector(TypeClass.Integer), Vector.empty[Long], Vector(32L)))
      ),
      Citation.core(maskSection, "", "It must be a 32-bit scalar or vector of integer type.")
    ),
    (
      "ImageOperands.ConstOffsets",
      "ImageOperands",
      imageMask(
        "ConstOffsets",
        0,
        Vector(
          TypeCheck.ArrayOf(Vector(TypeClass.Integer), 2L, 4L, Vector(32L)),
          TypeCheck.Constant
        )
      ),
      Citation.core(
        maskSection,
        "",
        "Offsets must be an <id> of a constant instruction making an array of size four of vectors of two 32-bits integer components."
      )
    ),
    (
      "ImageOperands.Sample",
      "ImageOperands",
      imageMask("Sample", 0, Vector(TypeCheck.Shape(Vector(TypeClass.Integer), Vector(1L), Vector(32L)))),
      Citation.core(maskSection, "", "It must be a 32-bit integer type scalar.")
    ),
    (
      "ImageOperands.MinLod",
      "ImageOperands",
      maskHalfOr("MinLod", 0, Vector(TypeClass.Floating), Vector(1L)),
      Citation.WithException(
        Citation.core(maskSection, "", "It must be a 32-bit floating-point type scalar using the IEEE 754 encoding."),
        Citation.halfFloatFetch("floating-point type (incl. 16-bit OpTypeFloat) scalar")
      )
    ),
    (
      "ImageOperands.MakeTexelAvailable",
      "ImageOperands",
      imageMask("MakeTexelAvailable", 0, Vector(TypeCheck.Scope)),
      Citation.core(
        maskSection,
        "",
        "A following operand is the memory scope that controls the availability operation."
      )
    ),
    (
      "ImageOperands.MakeTexelVisible",
      "ImageOperands",
      imageMask("MakeTexelVisible", 0, Vector(TypeCheck.Scope)),
      Citation.core(maskSection, "", "A following operand is the memory scope that controls the visibility operation.")
    )
  )

  private val sampledImageRules: Vector[Rule] = Vector(
    rule(
      "OpTypeSampledImage",
      "Image Type",
      Predicate.Implies(
        Predicate.VersionAtLeast(1, 6),
        Predicate.Not(image(throughSampledImage = false, dims = Vector("Buffer")))
      ),
      spec("OpTypeSampledImage", "Additionally, starting with version 1.6, it must not have a Dim of Buffer."),
      detail = "NotBuffer"
    ),
    rule(
      "OpSampledImage",
      "Image",
      Predicate.Implies(
        Predicate.VersionAtLeast(1, 6),
        Predicate.Not(image(throughSampledImage = false, dims = Vector("Buffer")))
      ),
      spec("OpSampledImage", "Additionally, starting with version 1.6, the Dim operand must not be Buffer."),
      detail = "NotBuffer"
    )
  )

  val families: Vector[(String, Vector[Rule])] = Vector(
    "imageQueries"     -> queries,
    "imageSampling"    -> sampling,
    "imageFetchGather" -> fetchGather,
    "imageSparse"      -> sparseInstructions,
    "imageSampledType" -> sampledImageRules
  )
}
