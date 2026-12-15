package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.ExtInstRule
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass

object SPIRVRulesL2GroupsImages {

  private def spec(opcode: String, quote: String): Citation = Citation.core("", opcode, quote)

  private def rule(
      opcode: String,
      operand: String,
      predicate: Predicate,
      citation: Citation,
      detail: String = ""
  ): Rule = Rule(opcode, operand, predicate, citation, detail)

  private val boolValue      = Predicate.ValueOf(Vector(TypeClass.Bool))
  private val sameAsResult   = Predicate.SameAsResult
  private val unsignedScalar = Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector.empty[Long], 0L)
  private val ballotValue    = Predicate.Shape(Vector(TypeClass.Integer), Vector(4L), Vector(32L), 0L)

  private def integer(components: Vector[Long]): Predicate =
    Predicate.Shape(Vector(TypeClass.Integer), components, Vector.empty[Long], -1L)

  private def anyOf(classes: TypeClass*): Predicate =
    Predicate.Shape(classes.toVector, Vector.empty[Long], Vector.empty[Long], -1L)

  private val groups: Vector[Rule] = Vector(
    rule(
      "OpGroupAll",
      "IdResultType",
      Predicate.TypeOf(Vector(TypeClass.Bool)),
      spec("OpGroupAll", "Result Type must be a Boolean type.")
    ),
    rule(
      "OpGroupBroadcast",
      "IdResultType",
      anyOf(TypeClass.Scalar, TypeClass.Vector),
      spec(
        "OpGroupBroadcast",
        "Result Type must be a scalar or vector of floating-point type, integer type, or Boolean type."
      )
    ),
    rule(
      "OpGroupBroadcast",
      "Value",
      sameAsResult,
      spec("OpGroupBroadcast", "The type of Value must be the same as Result Type.")
    ),
    rule(
      "OpGroupBroadcast",
      "LocalId",
      integer(Vector(1L, 2L, 3L)),
      spec(
        "OpGroupBroadcast",
        "LocalId must be an integer datatype. It must be a scalar, a vector with 2 components, or a vector with 3 components."
      )
    ),
    rule(
      "OpGroupNonUniformBroadcast",
      "IdResultType",
      anyOf(TypeClass.Scalar, TypeClass.Vector),
      spec(
        "OpGroupNonUniformBroadcast",
        "Result Type must be a scalar or vector of floating-point type, integer type, or Boolean type."
      )
    ),
    rule(
      "OpGroupNonUniformBroadcast",
      "Value",
      sameAsResult,
      spec("OpGroupNonUniformBroadcast", "The type of Value must be the same as Result Type.")
    ),
    rule(
      "OpGroupNonUniformBroadcast",
      "Invocation Id",
      unsignedScalar,
      spec(
        "OpGroupNonUniformBroadcast",
        "Invocation Id must be a scalar of integer type, whose Signedness operand is 0."
      )
    ),
    rule(
      "OpGroupNonUniformBallot",
      "IdResultType",
      ballotValue,
      spec(
        "OpGroupNonUniformBallot",
        "Result Type must be a vector of four components of integer type scalar, whose Width operand is 32 and whose Signedness operand is 0."
      )
    ),
    rule(
      "OpGroupNonUniformBallot",
      "Predicate",
      boolValue,
      spec("OpGroupNonUniformBallot", "Predicate must be a Boolean type.")
    ),
    rule(
      "OpGroupNonUniformShuffle",
      "IdResultType",
      anyOf(TypeClass.Scalar, TypeClass.Vector),
      spec(
        "OpGroupNonUniformShuffle",
        "Result Type must be a scalar or vector of floating-point type, integer type, or Boolean type."
      )
    ),
    rule(
      "OpGroupNonUniformShuffle",
      "Value",
      sameAsResult,
      spec("OpGroupNonUniformShuffle", "The type of Value must be the same as Result Type.")
    ),
    rule(
      "OpGroupNonUniformShuffle",
      "Invocation Id",
      unsignedScalar,
      spec(
        "OpGroupNonUniformShuffle",
        "Invocation Id must be a scalar of integer type, whose Signedness operand is 0."
      )
    ),
    rule(
      "OpGroupNonUniformQuadSwap",
      "IdResultType",
      anyOf(TypeClass.Scalar, TypeClass.Vector),
      spec(
        "OpGroupNonUniformQuadSwap",
        "Result Type must be a scalar or vector of floating-point type, integer type, or Boolean type."
      )
    ),
    rule(
      "OpGroupNonUniformQuadSwap",
      "Value",
      sameAsResult,
      spec("OpGroupNonUniformQuadSwap", "The type of Value must be the same as Result Type.")
    ),
    rule(
      "OpGroupNonUniformQuadSwap",
      "Direction",
      unsignedScalar,
      spec("OpGroupNonUniformQuadSwap", "Direction must be a scalar of integer type, whose Signedness operand is 0.")
    ),
    rule(
      "OpGroupIAdd",
      "IdResultType",
      integer(Vector.empty[Long]),
      spec("OpGroupIAdd", "Result Type must be a scalar or vector of integer type.")
    ),
    rule("OpGroupIAdd", "X", sameAsResult, spec("OpGroupIAdd", "The type of X must be the same as Result Type.")),
    rule(
      "OpGroupFMin",
      "IdResultType",
      anyOf(TypeClass.Floating),
      spec("OpGroupFMin", "Result Type must be a scalar or vector of floating-point type.")
    ),
    rule("OpGroupFMin", "X", sameAsResult, spec("OpGroupFMin", "The type of X must be the same as Result Type."))
  )

  private val sampledImageValue = Predicate.ValueOf(Vector(TypeClass.SampledImage))
  private val samplerValue      = Predicate.ValueOf(Vector(TypeClass.Sampler))
  private val fourComponents    =
    Predicate.Shape(Vector(TypeClass.Floating, TypeClass.Integer), Vector(4L), Vector.empty[Long], -1L)
  private val float32            = Predicate.Shape(Vector(TypeClass.Floating), Vector.empty[Long], Vector(32L), -1L)
  private val integer32          = Predicate.Shape(Vector(TypeClass.Integer), Vector.empty[Long], Vector(32L), -1L)
  private val float32OrInteger32 =
    Predicate.Shape(Vector(TypeClass.Floating, TypeClass.Integer), Vector.empty[Long], Vector(32L), -1L)
  private val integer32Scalar         = Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector(32L), -1L)
  private val integerScalar           = Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector.empty[Long], -1L)
  private val scalarOrVectorNumerical =
    Predicate.Shape(Vector(TypeClass.Floating, TypeClass.Integer), Vector.empty[Long], Vector.empty[Long], -1L)

  private def image(
      throughSampledImage: Boolean,
      dims: Vector[String] = Vector.empty,
      sampled: Vector[Long] = Vector.empty,
      ms: Vector[Long] = Vector.empty,
      arrayed: Vector[Long] = Vector.empty,
      pointer: Boolean = false
  ): Predicate = Predicate.Image(throughSampledImage, dims, sampled, ms, arrayed, pointer)

  private def coordinate(imageIndex: Int, integer: Boolean, extra: Int = 0): Predicate =
    Predicate.ImageCoordinate(imageIndex, integer, extra)

  private def resultComponent(imageIndex: Int): Predicate = Predicate.ComponentOfImage(-1, imageIndex)

  private val images: Vector[Rule] = Vector(
    rule(
      "OpTypeSampledImage",
      "Image Type",
      image(throughSampledImage = false, dims = Vector("1D", "2D", "3D", "Cube", "Rect", "Buffer")),
      spec(
        "OpTypeSampledImage",
        "Image Type must be an OpTypeImage. It is the type of the image in the combined sampler and image type. It must not have a Dim of SubpassData."
      )
    ),
    rule(
      "OpSampledImage",
      "IdResultType",
      Predicate.TypeOf(Vector(TypeClass.SampledImage)),
      spec("OpSampledImage", "Result Type must be OpTypeSampledImage.")
    ),
    rule(
      "OpSampledImage",
      "Image",
      image(
        throughSampledImage = false,
        dims = Vector("1D", "2D", "3D", "Cube", "Rect", "Buffer"),
        sampled = Vector(0L, 1L)
      ),
      spec(
        "OpSampledImage",
        "Image is an object whose type is an OpTypeImage, whose Sampled operand is 0 or 1, and whose Dim operand is not SubpassData."
      )
    ),
    rule(
      "OpSampledImage",
      "Sampler",
      samplerValue,
      spec("OpSampledImage", "Sampler must be an object whose type is OpTypeSampler.")
    ),
    rule(
      "OpImage",
      "IdResultType",
      Predicate.TypeOf(Vector(TypeClass.Image)),
      spec("OpImage", "Result Type must be OpTypeImage.")
    ),
    rule(
      "OpImage",
      "Sampled Image",
      sampledImageValue,
      spec("OpImage", "Sampled Image must have type OpTypeSampledImage whose Image Type is the same as Result Type."),
      detail = "Class"
    ),
    rule(
      "OpImage",
      "Sampled Image",
      Predicate.ImageOfResult(2),
      spec("OpImage", "Sampled Image must have type OpTypeSampledImage whose Image Type is the same as Result Type."),
      detail = "ImageType"
    ),
    rule(
      "OpImageTexelPointer",
      "IdResultType",
      Predicate.Pointer(Vector("Image"), Vector(TypeClass.Integer, TypeClass.Floating, TypeClass.Void)),
      spec(
        "OpImageTexelPointer",
        "Result Type must be an OpTypePointer whose Storage Class operand is Image. Its Type operand must be a scalar numerical type or OpTypeVoid."
      )
    ),
    rule(
      "OpImageTexelPointer",
      "Image",
      image(throughSampledImage = false, dims = Vector("1D", "2D", "3D", "Cube", "Rect", "Buffer"), pointer = true),
      spec(
        "OpImageTexelPointer",
        "Image must have a type of OpTypePointer with Type OpTypeImage. The Sampled Type of the type of Image must be the same as the Type pointed to by Result Type. The Dim operand of Type must not be SubpassData."
      )
    ),
    rule(
      "OpImageTexelPointer",
      "Image",
      Predicate.ComponentOfImage(-1, 2),
      spec(
        "OpImageTexelPointer",
        "The Sampled Type of the type of Image must be the same as the Type pointed to by Result Type."
      ),
      detail = "SampledType"
    ),
    rule(
      "OpImageTexelPointer",
      "Coordinate",
      coordinate(2, integer = true),
      spec(
        "OpImageTexelPointer",
        "It must have the number of components specified below, given the following Arrayed and Dim operands of the type of the OpTypeImage."
      ),
      detail = "Dimensions"
    ),
    rule(
      "OpImageTexelPointer",
      "Sample",
      integerScalar,
      spec("OpImageTexelPointer", "Sample must be an integer type scalar.")
    ),
    rule(
      "OpImageSampleImplicitLod",
      "IdResultType",
      fourComponents,
      spec(
        "OpImageSampleImplicitLod",
        "Result Type must be a vector of four components of floating-point type or integer type."
      ),
      detail = "Components"
    ),
    rule(
      "OpImageSampleImplicitLod",
      "Sampled Image",
      sampledImageValue,
      spec("OpImageSampleImplicitLod", "Sampled Image must be an object whose type is OpTypeSampledImage."),
      detail = "Class"
    ),
    rule(
      "OpImageSampleImplicitLod",
      "Sampled Image",
      image(
        throughSampledImage = true,
        dims = Vector("1D", "2D", "3D", "Cube", "Rect", "SubpassData"),
        ms = Vector(0L)
      ),
      spec(
        "OpImageSampleImplicitLod",
        "Its OpTypeImage must not have a Dim of Buffer. The MS operand of the underlying OpTypeImage must be 0."
      ),
      detail = "Constraints"
    ),
    rule(
      "OpImageSampleImplicitLod",
      "Coordinate",
      Predicate.AnyOf(Vector(
        float32,
        Predicate.All(Vector(
          Predicate.HasCapability("Float16ImageAMD"),
          Predicate.Shape(Vector(TypeClass.Floating), Vector.empty[Long], Vector(16L), -1L)
        ))
      )),
      Citation.WithException(
        spec("OpImageSampleImplicitLod", "Coordinate must be a scalar or vector of 32-bit floating-point type."),
        Citation.halfFloatFetch("scalar or vector of floating-point (incl. 16-bit OpTypeFloat) type")
      )
    ),
    rule(
      "OpImageSampleImplicitLod",
      "IdResultType",
      resultComponent(2),
      spec(
        "OpImageSampleImplicitLod",
        "Its components must be the same as Sampled Type of the underlying OpTypeImage (unless that underlying Sampled Type is OpTypeVoid)."
      ),
      detail = "SampledType"
    ),
    rule(
      "OpImageFetch",
      "IdResultType",
      fourComponents,
      spec("OpImageFetch", "Result Type must be a vector of four components of floating-point type or integer type."),
      detail = "Components"
    ),
    rule(
      "OpImageFetch",
      "IdResultType",
      resultComponent(2),
      spec(
        "OpImageFetch",
        "Its components must be the same as Sampled Type of the underlying OpTypeImage (unless that underlying Sampled Type is OpTypeVoid)."
      ),
      detail = "SampledType"
    ),
    rule(
      "OpImageFetch",
      "Image",
      image(
        throughSampledImage = false,
        dims = Vector("1D", "2D", "3D", "Rect", "Buffer", "SubpassData"),
        sampled = Vector(1L)
      ),
      spec(
        "OpImageFetch",
        "Image must be an object whose type is OpTypeImage. Its Dim operand must not be Cube, and its Sampled operand must be 1."
      )
    ),
    rule(
      "OpImageFetch",
      "Coordinate",
      integer32,
      spec("OpImageFetch", "Coordinate must be a 32-bit scalar or vector of integer type.")
    ),
    rule(
      "OpImageRead",
      "IdResultType",
      scalarOrVectorNumerical,
      spec("OpImageRead", "Result Type must be a scalar or vector of floating-point type or integer type."),
      detail = "Shape"
    ),
    rule(
      "OpImageRead",
      "IdResultType",
      resultComponent(2),
      spec(
        "OpImageRead",
        "It must be a scalar or vector with component type the same as Sampled Type of the OpTypeImage (unless that Sampled Type is OpTypeVoid)."
      ),
      detail = "SampledType"
    ),
    rule(
      "OpImageRead",
      "Image",
      image(throughSampledImage = false, sampled = Vector(0L, 2L)),
      spec("OpImageRead", "Image must be an object whose type is OpTypeImage with a Sampled operand of 0 or 2.")
    ),
    rule(
      "OpImageRead",
      "Coordinate",
      float32OrInteger32,
      spec("OpImageRead", "Coordinate must be a scalar or vector of 32-bit floating-point type or 32-bit integer type.")
    ),
    rule(
      "OpImageWrite",
      "Image",
      image(
        throughSampledImage = false,
        dims = Vector("1D", "2D", "3D", "Cube", "Rect", "Buffer"),
        sampled = Vector(0L, 2L)
      ),
      spec(
        "OpImageWrite",
        "Image must be an object whose type is OpTypeImage with a Sampled operand of 0 or 2. If the Arrayed operand is 1, then additional capabilities may be required; e.g., ImageCubeArray, or ImageMSArray. Its Dim operand must not be SubpassData."
      )
    ),
    rule(
      "OpImageWrite",
      "Coordinate",
      float32OrInteger32,
      spec(
        "OpImageWrite",
        "Coordinate must be a scalar or vector of 32-bit floating-point type or 32-bit integer type."
      )
    ),
    rule(
      "OpImageWrite",
      "Texel",
      scalarOrVectorNumerical,
      spec(
        "OpImageWrite",
        "Texel is the data to write. It must be a scalar or vector with component type the same as Sampled Type of the OpTypeImage (unless that Sampled Type is OpTypeVoid)."
      ),
      detail = "Shape"
    ),
    rule(
      "OpImageWrite",
      "Texel",
      Predicate.ComponentOfImage(2, 0),
      spec(
        "OpImageWrite",
        "Texel is the data to write. It must be a scalar or vector with component type the same as Sampled Type of the OpTypeImage (unless that Sampled Type is OpTypeVoid)."
      ),
      detail = "SampledType"
    ),
    rule(
      "OpImageQuerySizeLod",
      "IdResultType",
      integer(Vector.empty[Long]),
      spec("OpImageQuerySizeLod", "Result Type must be an integer type scalar or vector.")
    ),
    rule(
      "OpImageQuerySizeLod",
      "Image",
      image(throughSampledImage = false, dims = Vector("1D", "2D", "3D", "Cube"), ms = Vector(0L)),
      spec(
        "OpImageQuerySizeLod",
        "Image must be an object whose type is OpTypeImage. Its Dim operand must be one of 1D, 2D, 3D, or Cube, and its MS must be 0."
      )
    ),
    rule(
      "OpImageQuerySizeLod",
      "Level of Detail",
      integer32Scalar,
      spec(
        "OpImageQuerySizeLod",
        "Level of Detail is used to compute which mipmap level to query and must be a 32-bit integer type scalar."
      )
    ),
    rule(
      "OpImageQuerySizeLod",
      "IdResultType",
      Predicate.ResultComponentsOfImage(2),
      spec(
        "OpImageQuerySizeLod",
        "1 for the 1D dimensionality, 2 for the 2D and Cube dimensionalities, 3 for the 3D dimensionality, plus 1 more if the image type is arrayed."
      ),
      detail = "Components"
    )
  )

  private def extGlsl(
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

  private val glslExtended: Vector[ExtInstRule] = Vector(
    extGlsl(
      "FAbs",
      0,
      "x",
      Predicate.Shape(Vector(TypeClass.Floating), Vector.empty[Long], Vector.empty[Long], -1L),
      "The operand x must be a scalar or vector whose component type is floating-point.",
      "Component"
    ),
    extGlsl("FAbs", 0, "x", Predicate.SameAsResult, "Result Type and the type of x must be the same type.", "SameType"),
    extGlsl(
      "SAbs",
      -1,
      "Result Type",
      Predicate.Shape(Vector(TypeClass.Integer), Vector.empty[Long], Vector.empty[Long], -1L),
      "Result Type and the type of x must both be integer scalar or integer vector types.",
      "Integer"
    ),
    extGlsl(
      "SAbs",
      0,
      "x",
      Predicate.Shape(Vector(TypeClass.Integer), Vector.empty[Long], Vector.empty[Long], -1L),
      "Result Type and the type of x must both be integer scalar or integer vector types.",
      "Integer"
    ),
    extGlsl(
      "SAbs",
      0,
      "x",
      Predicate.SameShapeAsResult,
      "Result Type and operand types must have the same number of components with the same component width.",
      "SameShape"
    ),
    extGlsl(
      "Sqrt",
      0,
      "x",
      Predicate.Shape(Vector(TypeClass.Floating), Vector.empty[Long], Vector.empty[Long], -1L),
      "The operand x must be a scalar or vector whose component type is floating-point.",
      "Component"
    ),
    extGlsl("Sqrt", 0, "x", Predicate.SameAsResult, "Result Type and the type of x must be the same type.", "SameType"),

    extGlsl(
      "PackSnorm4x8",
      0,
      "v",
      Predicate.Shape(Vector(TypeClass.Floating), Vector(4L), Vector(32L), -1L),
      "The v operand must be a vector of 4 components whose type is a 32-bit floating-point.",
      "Components"
    ),
    extGlsl(
      "PackSnorm4x8",
      -1,
      "Result Type",
      Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector(32L), -1L),
      "Result Type must be a 32-bit integer type.",
      "ResultType"
    ),
    extGlsl(
      "UnpackDouble2x32",
      -1,
      "Result Type",
      Predicate.Shape(Vector(TypeClass.Integer), Vector(2L), Vector(32L), -1L),
      "Result Type must be a vector of 2 components whose type is a 32-bit integer.",
      "ResultType"
    ),
    extGlsl(
      "FClamp",
      0,
      "x",
      Predicate.All(Vector(
        Predicate.Shape(Vector(TypeClass.Floating), Vector.empty[Long], Vector.empty[Long], -1L),
        Predicate.SameAsResult
      )),
      "The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.",
      "Type"
    ),
    extGlsl(
      "FClamp",
      1,
      "minVal",
      Predicate.All(Vector(
        Predicate.Shape(Vector(TypeClass.Floating), Vector.empty[Long], Vector.empty[Long], -1L),
        Predicate.SameAsResult
      )),
      "The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.",
      "Type"
    ),
    extGlsl(
      "FClamp",
      2,
      "maxVal",
      Predicate.All(Vector(
        Predicate.Shape(Vector(TypeClass.Floating), Vector.empty[Long], Vector.empty[Long], -1L),
        Predicate.SameAsResult
      )),
      "The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.",
      "Type"
    ),
    extGlsl(
      "Step",
      0,
      "edge",
      Predicate.All(Vector(
        Predicate.Shape(Vector(TypeClass.Floating), Vector.empty[Long], Vector.empty[Long], -1L),
        Predicate.SameAsResult
      )),
      "The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.",
      "Type"
    ),
    extGlsl(
      "Step",
      1,
      "x",
      Predicate.All(Vector(
        Predicate.Shape(Vector(TypeClass.Floating), Vector.empty[Long], Vector.empty[Long], -1L),
        Predicate.SameAsResult
      )),
      "The operands must all be a scalar or vector whose component type is floating-point. Result Type and the type of all operands must be the same type.",
      "Type"
    )
  )

  val families: Vector[(String, Vector[Rule])] = Vector("groups" -> groups, "images" -> images)

  val extended: Vector[(String, Vector[ExtInstRule])] = Vector("extendedGlsl" -> glslExtended)
}
