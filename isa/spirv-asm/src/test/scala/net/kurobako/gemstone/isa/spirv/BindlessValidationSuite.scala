package net.kurobako.gemstone.isa.spirv

import assembly.*
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.testing.*

class BindlessValidationSuite extends Suite {

  private val bindless =
    """OpCapability Addresses
      |OpCapability Kernel
      |OpCapability BindlessTextureNV
      |OpExtension "SPV_NV_bindless_texture"
      |OpMemoryModel Physical64 OpenCL
      |OpSamplerImageAddressingModeNV 64
      |OpEntryPoint Kernel %main "main"
      |%void = OpTypeVoid
      |%uint = OpTypeInt 32 0
      |%ulong = OpTypeInt 64 0
      |%image = OpTypeImage %void 2D 0 0 0 0 Unknown ReadOnly
      |%sampler = OpTypeSampler
      |%sampled = OpTypeSampledImage %image
      |%fn = OpTypeFunction %void
      |%main = OpFunction %void None %fn
      |%entry = OpLabel
      |%handle = OpUndef %ulong""".stripMargin

  private val bindlessTail = "\nOpReturn\nOpFunctionEnd"

  private def bindlessModule(body: String): Module = spv"$bindless\n$body$bindlessTail"

  private val heap =
    """OpCapability Addresses
      |OpCapability Kernel
      |OpCapability Shader
      |OpCapability DescriptorHeapEXT
      |OpExtension "SPV_EXT_descriptor_heap"
      |OpMemoryModel Physical64 OpenCL
      |OpEntryPoint Kernel %main "main"
      |OpDecorate %heap BuiltIn ResourceHeapEXT
      |%void = OpTypeVoid
      |%uint = OpTypeInt 32 0
      |%buffer = OpTypeBufferEXT StorageBuffer
      |%heap_type = OpTypeUntypedPointerKHR UniformConstant
      |%data_type = OpTypeUntypedPointerKHR StorageBuffer
      |%heap = OpVariable %heap_type UniformConstant
      |%fn = OpTypeFunction %void
      |%main = OpFunction %void None %fn
      |%entry = OpLabel""".stripMargin

  private val heapTail = "\nOpReturn\nOpFunctionEnd"

  private def heapModule(body: String): Module = spv"$heap\n$body$heapTail"

  private def rejects(module: Module, environment: Validation.Environment, rule: String)(using munit.Location): Unit =
    Validation.validate(module, environment, Validation.Policy.Strict) match {
      case ValidationOutcome.Rejected(issues) =>
        assert(
          issues.exists {
            case Validation.Issue.InvalidOperand(violation) => violation.rule == rule
            case Validation.Issue.InvalidRule(violation)    => violation.rule == rule
            case _                                          => false
          },
          issues.map(_.message).mkString("; ")
        )
      case other => fail(s"expected rejection by $rule, found $other")
    }

  private def accepts(module: Module, environment: Validation.Environment)(using munit.Location): Unit =
    Validation.validate(module, environment, Validation.Policy.Strict) match {
      case ValidationOutcome.Accepted => ()
      case other                      => fail(s"expected acceptance, found $other")
    }

  private val openCL = Validation.Environment.OpenCLCompute

  test("bindless texture conversions accept handles of their opaque types") {
    accepts(
      bindlessModule(
        """%u1 = OpConvertUToImageNV %image %handle
          |%u2 = OpConvertUToSamplerNV %sampler %handle
          |%u3 = OpConvertUToSampledImageNV %sampled %handle
          |%h1 = OpConvertImageToUNV %ulong %u1
          |%h2 = OpConvertSamplerToUNV %ulong %u2
          |%h3 = OpConvertSampledImageToUNV %ulong %u3""".stripMargin
      ),
      openCL
    )
  }

  test("bindless texture conversions reject the wrong opaque types") {
    rejects(bindlessModule("%u = OpConvertUToImageNV %uint %handle"), openCL, "OpConvertUToImageNV.IdResultType")
    rejects(
      bindlessModule("%u = OpConvertUToSamplerNV %image %handle"),
      openCL,
      "OpConvertUToSamplerNV.IdResultType"
    )
    rejects(
      bindlessModule("%u = OpConvertUToSampledImageNV %image %handle"),
      openCL,
      "OpConvertUToSampledImageNV.IdResultType"
    )
    rejects(bindlessModule("%h = OpConvertImageToUNV %ulong %handle"), openCL, "OpConvertImageToUNV.Operand")
    rejects(bindlessModule("%h = OpConvertSamplerToUNV %ulong %handle"), openCL, "OpConvertSamplerToUNV.Operand")
    rejects(
      bindlessModule("%h = OpConvertSampledImageToUNV %ulong %handle"),
      openCL,
      "OpConvertSampledImageToUNV.Operand"
    )
  }

  test("the sampler image addressing mode is 32 or 64") {
    val invalid = spv"""
      OpCapability Addresses
      OpCapability Kernel
      OpCapability BindlessTextureNV
      OpExtension "SPV_NV_bindless_texture"
      OpMemoryModel Physical64 OpenCL
      OpSamplerImageAddressingModeNV 33
    """
    rejects(invalid, openCL, "OpSamplerImageAddressingModeNV.BitWidth")
  }

  test("descriptor heap declarations accept their types") {
    accepts(
      heapModule(
        """%size = OpConstantSizeOfEXT %uint %buffer
          |%data = OpBufferPointerEXT %data_type %heap""".stripMargin
      ),
      openCL
    )
  }

  test("the buffer type's storage class is Uniform or StorageBuffer") {
    rejects(heapModule("%other = OpTypeBufferEXT Private"), openCL, "OpTypeBufferEXT.StorageClass")
  }

  test("the descriptor size query takes a 32- or 64-bit integer of a descriptor type") {
    rejects(heapModule("%size = OpConstantSizeOfEXT %buffer %buffer"), openCL, "OpConstantSizeOfEXT.IdResultType")
    rejects(heapModule("%size = OpConstantSizeOfEXT %uint %uint"), openCL, "OpConstantSizeOfEXT.Type")
  }

  test("a buffer pointer's result is a pointer into the buffer storage") {
    rejects(heapModule("%data = OpBufferPointerEXT %uint %heap"), openCL, "OpBufferPointerEXT.IdResultType")
  }

  test("an untyped image texel pointer names an image texel") {
    val types =
      """%v2uint = OpTypeVector %uint 2
        |%image_type = OpTypeImage %void 2D 0 0 0 0 Unknown ReadWrite
        |%image_ptr = OpTypeUntypedPointerKHR Image
        |%uint_0 = OpConstant %uint 0
        |%coord = OpConstantComposite %v2uint %uint_0 %uint_0
        |%float = OpTypeFloat 32
        |%float_0 = OpConstant %float 0
        |%image_value = OpUndef %image_ptr""".stripMargin
    accepts(
      spv"$heap\n$types\n%texel = OpUntypedImageTexelPointerEXT %image_ptr %image_type %image_value %coord %uint_0$heapTail",
      openCL
    )
    rejects(
      spv"$heap\n$types\n%texel = OpUntypedImageTexelPointerEXT %data_type %image_type %image_value %coord %uint_0$heapTail",
      openCL,
      "OpUntypedImageTexelPointerEXT.IdResultType"
    )
    rejects(
      spv"$heap\n$types\n%texel = OpUntypedImageTexelPointerEXT %image_ptr %uint %image_value %coord %uint_0$heapTail",
      openCL,
      "OpUntypedImageTexelPointerEXT.ImageType"
    )
    rejects(
      spv"$heap\n$types\n%texel = OpUntypedImageTexelPointerEXT %image_ptr %image_type %uint %coord %uint_0$heapTail",
      openCL,
      "OpUntypedImageTexelPointerEXT.Image"
    )
    rejects(
      spv"$heap\n$types\n%texel = OpUntypedImageTexelPointerEXT %image_ptr %image_type %image_value %float_0 %uint_0$heapTail",
      openCL,
      "OpUntypedImageTexelPointerEXT.Coordinate"
    )
    rejects(
      spv"$heap\n$types\n%texel = OpUntypedImageTexelPointerEXT %image_ptr %image_type %image_value %coord %coord$heapTail",
      openCL,
      "OpUntypedImageTexelPointerEXT.Sample"
    )
  }

  test("a member decoration with id operands names a structure type") {
    val wrongTarget = spv"""
      $heap
      %struct = OpTypeStruct %uint
      OpMemberDecorateIdEXT %uint 0 OffsetIdEXT %struct
    """
    rejects(wrongTarget, openCL, "OpMemberDecorateIdEXT.StructureType")
  }
}
