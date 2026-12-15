package net.kurobako.gemstone.isa.spirv

import fixtures.*
import net.kurobako.gemstone.binary.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*
import net.kurobako.gemstone.vm.*

class BindlessTextureSuite extends Suite {
  private val header =
    openCLWith(
      """OpCapability BindlessTextureNV
        |OpCapability LiteralSampler""".stripMargin,
      """OpExtension "SPV_NV_bindless_texture"""".stripMargin
    )

  private case class Image(
      record: AllocationId,
      texels: AllocationId,
      view: ImageView,
      relocation: KernelTask.PointerRelocation
  ) {
    def argument: KernelTask.Argument = buffer(record, range = Some(view.size.toLong.unsafe[Long > 0]))
  }

  private def image(
      memory: RegionMemory,
      format: Int,
      texelBytes: Int,
      width: Int,
      height: Int,
      contents: Vec[Byte]
  ): Image = {
    val texels = memory.allocate((width * height * texelBytes).toLong.unsafe[Long > 0])
    contents.zipWithIndex.foreach((value, index) => memory.array(texels)(index) = value)
    val view   = ImageView(format, Vec(ImageLevel(width, height)), (width * height * texelBytes).toLong)
    val record = memory.allocate(view.size.toLong.unsafe[Long > 0])
    Image(record, texels, view, writeImage(memory, record, 0, view, texels))
  }

  private val headerTypes =
    """%void = OpTypeVoid
      |%uint = OpTypeInt 32 0
      |%ulong = OpTypeInt 64 0
      |%float = OpTypeFloat 32
      |%v2uint = OpTypeVector %uint 2
      |%v4uint = OpTypeVector %uint 4
      |%ro = OpTypeImage %void 2D 0 0 0 0 Unknown ReadOnly
      |%sampler_t = OpTypeSampler
      |%sampled = OpTypeSampledImage %ro""".stripMargin

  test("bindless image and sampler handles round-trip through their conversions") {
    val module = spv"""
      $header
      OpSamplerImageAddressingModeNV 64
      OpEntryPoint Kernel %main "bindless"
      $headerTypes
      %v4uint_ptr = OpTypePointer CrossWorkgroup %v4uint
      %ulong_ptr = OpTypePointer CrossWorkgroup %ulong
      %fn = OpTypeFunction %void %ro %sampler_t %v4uint_ptr %ulong_ptr
      %uint_1 = OpConstant %uint 1
      %uint_2 = OpConstant %uint 2
      %where = OpConstantComposite %v2uint %uint_1 %uint_2
      %main = OpFunction %void None %fn
      %src = OpFunctionParameter %ro
      %samp = OpFunctionParameter %sampler_t
      %out = OpFunctionParameter %v4uint_ptr
      %handles = OpFunctionParameter %ulong_ptr
      %entry = OpLabel
      %image_handle = OpConvertImageToUNV %ulong %src
      %image_again = OpConvertUToImageNV %ro %image_handle
      %texel = OpImageRead %v4uint %image_again %where
      OpStore %out %texel
      %sampler_handle = OpConvertSamplerToUNV %ulong %samp
      %sampler_again = OpConvertUToSamplerNV %sampler_t %sampler_handle
      %combined = OpSampledImage %sampled %image_again %sampler_again
      OpStore %handles %image_handle
      OpReturn
      OpFunctionEnd
    """
    val memory = RegionMemory()
    val source = image(memory, ImageFormat.R32ui, 4, 4, 3, littleEndian((0 until 12).map(_.toLong), 32))
    val state  = memory.allocate(SamplerBytes.toLong.unsafe[Long > 0])
    writeSampler(memory, state, 0, Sampler())
    val out     = memory.allocate(16L)
    val handles = memory.allocate(8L)
    assertEquals(
      run(
        module,
        "bindless",
        memory,
        Vec(
          source.argument,
          buffer(state, range = Some(SamplerBytes.toLong.unsafe[Long > 0])),
          buffer(out),
          buffer(handles)
        ),
        relocations = Vec(source.relocation)
      ),
      Right(())
    )
    assertEquals(words(memory, out, offset = 0, count = 1), Vec(9L))
    assertEquals(LittleEndian.decode(memory.bytes(handles), 0, 8), memory.address(source.record, 0L).value.raw)
  }

  test("a sampled-image handle reads the combined descriptor it addresses") {
    val module = spv"""
      $header
      OpSamplerImageAddressingModeNV 64
      OpEntryPoint Kernel %main "sampled"
      $headerTypes
      %v2float = OpTypeVector %float 2
      %v4uint_ptr = OpTypePointer CrossWorkgroup %v4uint
      %ulong_ptr = OpTypePointer CrossWorkgroup %ulong
      %combined_ptr = OpTypePointer CrossWorkgroup %uint
      %fn = OpTypeFunction %void %combined_ptr %v4uint_ptr %ulong_ptr
      %uint_1 = OpConstant %uint 1
      %uint_2 = OpConstant %uint 2
      %where = OpConstantComposite %v2uint %uint_1 %uint_2
      %main = OpFunction %void None %fn
      %combined = OpFunctionParameter %combined_ptr
      %out = OpFunctionParameter %v4uint_ptr
      %handles = OpFunctionParameter %ulong_ptr
      %entry = OpLabel
      %handle = OpConvertPtrToU %ulong %combined
      %sampled_value = OpConvertUToSampledImageNV %sampled %handle
      %texel = OpImageRead %v4uint %sampled_value %where
      OpStore %out %texel
      %again = OpConvertSampledImageToUNV %ulong %sampled_value
      OpStore %handles %again
      OpReturn
      OpFunctionEnd
    """
    val memory      = RegionMemory()
    val source      = image(memory, ImageFormat.R32ui, 4, 4, 3, littleEndian((0 until 12).map(_.toLong), 32))
    val viewAt      = 0
    val combinedAt  = 256
    val descriptors =
      memory.allocate((combinedAt + CombinedBytes).toLong.unsafe[Long > 0])
    val view     = writeImage(memory, descriptors, viewAt, source.view, source.texels)
    val combined = writeCombined(memory, descriptors, combinedAt, viewAt -> source.view, Sampler())
    val out      = memory.allocate(16L)
    val handles  = memory.allocate(8L)
    assertEquals(
      run(
        module,
        "sampled",
        memory,
        Vec(
          buffer(
            descriptors,
            combinedAt.toLong.refine[Long >= 0].value,
            Some(CombinedBytes.toLong.refine[Long > 0].value)
          ),
          buffer(out),
          buffer(handles)
        ),
        relocations = Vec(view, combined)
      ),
      Right(())
    )
    assertEquals(words(memory, out, offset = 0, count = 1), Vec(9L))
    assertEquals(
      LittleEndian.decode(memory.bytes(handles), 0, 8),
      memory.address(descriptors, 0L).value.raw + combinedAt
    )
  }

  test("a zero handle faults instead of naming a descriptor") {
    val module = spv"""
      $header
      OpEntryPoint Kernel %main "zero"
      $headerTypes
      %v4uint_ptr = OpTypePointer CrossWorkgroup %v4uint
      %fn = OpTypeFunction %void %v4uint_ptr
      %ulong_0 = OpConstant %ulong 0
      %main = OpFunction %void None %fn
      %out = OpFunctionParameter %v4uint_ptr
      %entry = OpLabel
      %image = OpConvertUToImageNV %ro %ulong_0
      OpReturn
      OpFunctionEnd
    """
    val memory = RegionMemory()
    val out    = memory.allocate(16L)
    assertEquals(
      run(module, "zero", memory, Vec(buffer(out))),
      Left(Fault.InvalidRequest("bindless handle 0x0 does not address a descriptor"))
    )
  }

  test("a two-word handle names the same descriptor address as a 64-bit one") {
    val module = spv"""
      $header
      OpSamplerImageAddressingModeNV 64
      OpEntryPoint Kernel %main "split"
      $headerTypes
      %v4uint_ptr = OpTypePointer CrossWorkgroup %v4uint
      %ulong_ptr = OpTypePointer CrossWorkgroup %ulong
      %image_ptr = OpTypePointer CrossWorkgroup %uint
      %fn = OpTypeFunction %void %image_ptr %v4uint_ptr %ulong_ptr
      %uint_1 = OpConstant %uint 1
      %uint_2 = OpConstant %uint 2
      %uint_32 = OpConstant %uint 32
      %where = OpConstantComposite %v2uint %uint_1 %uint_2
      %main = OpFunction %void None %fn
      %descriptor = OpFunctionParameter %image_ptr
      %out = OpFunctionParameter %v4uint_ptr
      %handles = OpFunctionParameter %ulong_ptr
      %entry = OpLabel
      %address = OpConvertPtrToU %ulong %descriptor
      %low = OpUConvert %uint %address
      %shifted = OpShiftRightLogical %ulong %address %uint_32
      %high = OpUConvert %uint %shifted
      %split = OpCompositeConstruct %v2uint %low %high
      %image = OpConvertUToImageNV %ro %split
      %texel = OpImageRead %v4uint %image %where
      OpStore %out %texel
      OpStore %handles %address
      OpReturn
      OpFunctionEnd
    """
    val memory  = RegionMemory()
    val source  = image(memory, ImageFormat.R32ui, 4, 4, 3, littleEndian((0 until 12).map(_.toLong), 32))
    val out     = memory.allocate(16L)
    val handles = memory.allocate(8L)
    assertEquals(
      run(
        module,
        "split",
        memory,
        Vec(source.argument, buffer(out), buffer(handles)),
        relocations = Vec(source.relocation)
      ),
      Right(())
    )
    assertEquals(words(memory, out, offset = 0, count = 1), Vec(9L))
    assertEquals(LittleEndian.decode(memory.bytes(handles), 0, 8), memory.address(source.record, 0L).value.raw)
  }
}
