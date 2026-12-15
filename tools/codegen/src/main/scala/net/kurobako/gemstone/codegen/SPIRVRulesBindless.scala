package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass

object SPIRVRulesBindless {

  private def bindless(opcode: String, quote: String): Citation =
    Citation.quoted(
      SPIRVRules.Document.BindlessTexture,
      "Modifications to the SPIR-V Specification, Version 1.3",
      opcode,
      quote
    )

  private def heap(opcode: String, quote: String): Citation =
    Citation.quoted(
      SPIRVRules.Document.DescriptorHeap,
      "Modifications to the SPIR-V Specification, Version 1.6, Revision 5",
      opcode,
      quote
    )

  private def rule(opcode: String, operand: String, predicate: Predicate, citation: Citation): Rule =
    Rule(opcode, operand, predicate, citation)

  private def typeOf(classes: TypeClass*): Predicate = Predicate.TypeOf(classes.toVector)

  private val integerShape =
    Predicate.Shape(Vector(TypeClass.Integer), Vector.empty[Long], Vector.empty[Long], -1L)

  val families: Vector[(String, Vector[Rule])] = Vector(
    "bindlessTexture" -> Vector(
      rule(
        "OpConvertUToImageNV",
        "IdResultType",
        typeOf(TypeClass.Image),
        bindless("OpConvertUToImageNV", "Result Type must be of type OpTypeImage")
      ),
      rule(
        "OpConvertUToSamplerNV",
        "IdResultType",
        typeOf(TypeClass.Sampler),
        bindless("OpConvertUToSamplerNV", "Result Type is of type OpTypeSampler")
      ),
      rule(
        "OpConvertUToSampledImageNV",
        "IdResultType",
        typeOf(TypeClass.SampledImage),
        bindless("OpConvertUToSampledImageNV", "Result Type is of type OpTypeSampledImage")
      ),
      rule(
        "OpConvertImageToUNV",
        "Operand",
        Predicate.ValueOf(Vector(TypeClass.Image)),
        bindless("OpConvertImageToUNV", "Operand is of type OpTypeImage.")
      ),
      rule(
        "OpConvertSamplerToUNV",
        "Operand",
        Predicate.ValueOf(Vector(TypeClass.Sampler)),
        bindless("OpConvertSamplerToUNV", "Operand is of type OpTypeSampler")
      ),
      rule(
        "OpConvertSampledImageToUNV",
        "Operand",
        Predicate.ValueOf(Vector(TypeClass.SampledImage)),
        bindless("OpConvertSampledImageToUNV", "Operand is of type OpTypeSampledImage")
      ),
      rule(
        "OpSamplerImageAddressingModeNV",
        "Bit Width",
        Predicate.OneOf(Vector(32L, 64L)),
        bindless(
          "OpSamplerImageAddressingModeNV",
          "Bit Width takes either a value of 32 or 64, any other value is invalid."
        )
      )
    ),
    "descriptorHeap" -> Vector(
      rule(
        "OpTypeBufferEXT",
        "StorageClass",
        Predicate.StorageClassIs(Vector("Uniform", "StorageBuffer")),
        heap("OpTypeBufferEXT", "Storage Class must be Uniform or StorageBuffer.")
      ),
      rule(
        "OpConstantSizeOfEXT",
        "IdResultType",
        Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector(32L, 64L), -1L),
        heap("OpConstantSizeOfEXT", "Result Type must be a 32-bit or 64-bit integer type scalar.")
      ),
      rule(
        "OpConstantSizeOfEXT",
        "Type",
        Predicate.Declares(Vector(
          "OpTypeBufferEXT",
          "OpTypeImage",
          "OpTypeAccelerationStructureKHR",
          "OpTypeTensorARM",
          "OpTypeSampler"
        )),
        heap("OpConstantSizeOfEXT", "Type must be a descriptor type instruction.")
      ),
      rule(
        "OpBufferPointerEXT",
        "IdResultType",
        Predicate.Pointer(Vector("Uniform", "StorageBuffer"), Vector.empty[TypeClass]),
        heap(
          "OpBufferPointerEXT",
          "Result Type must be a pointer type with a Storage Class of Uniform or StorageBuffer."
        )
      ),
      rule(
        "OpUntypedImageTexelPointerEXT",
        "IdResultType",
        Predicate.All(
          Vector(typeOf(TypeClass.UntypedPointer), Predicate.PointerStorageClass(Vector("Image")))
        ),
        heap(
          "OpUntypedImageTexelPointerEXT",
          "Result Type must be OpTypeUntypedPointerKHR whose Storage Class operand is Image."
        )
      ),
      rule(
        "OpUntypedImageTexelPointerEXT",
        "ImageType",
        Predicate.All(
          Vector(
            typeOf(TypeClass.Image),
            Predicate.Not(
              Predicate.Image(
                sampledImage = false,
                dims = Vector("SubpassData"),
                sampled = Vector.empty,
                ms = Vector.empty,
                arrayed = Vector.empty,
                pointer = false
              )
            )
          )
        ),
        heap(
          "OpUntypedImageTexelPointerEXT",
          "Image Type must be an OpTypeImage. The Dim operand of Image Type must not be SubpassData."
        )
      ),
      rule(
        "OpUntypedImageTexelPointerEXT",
        "Image",
        Predicate.ValueOf(Vector(TypeClass.UntypedPointer)),
        heap("OpUntypedImageTexelPointerEXT", "Image must have a type of OpTypeUntypedPointerKHR")
      ),
      rule(
        "OpUntypedImageTexelPointerEXT",
        "Coordinate",
        integerShape,
        heap("OpUntypedImageTexelPointerEXT", "Coordinate must be a scalar or vector of integer type.")
      ),
      rule(
        "OpUntypedImageTexelPointerEXT",
        "Sample",
        Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector.empty[Long], -1L),
        heap("OpUntypedImageTexelPointerEXT", "Sample must be an integer type scalar.")
      ),
      rule(
        "OpMemberDecorateIdEXT",
        "Structure Type",
        Predicate.Declares(Vector("OpTypeStruct")),
        heap("OpMemberDecorateIdEXT", "Structure Type is the <id> of a type from OpTypeStruct.")
      )
    )
  )
}
