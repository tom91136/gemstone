package net.kurobako.gemstone.isa.spirv

import fixtures.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.bits.*
import net.kurobako.gemstone.testing.either.*
import net.kurobako.gemstone.vm.*

class QCOMImageSuite extends Suite {
  private val header =
    openCLWith(
      """OpCapability TextureBoxFilterQCOM
        |OpCapability TextureBlockMatchQCOM""".stripMargin,
      """OpExtension "SPV_QCOM_image_processing"""".stripMargin
    )

  private def float(value: Float): Long = single(value)

  private final case class Outcome(result: Either[Fault, Unit], warnings: Vector[String])

  private def launch(
      module: Module,
      entry: NonEmpty[String],
      memory: AddressSpace,
      arguments: Vec[KernelTask.Argument],
      relocations: Vec[KernelTask.PointerRelocation],
      strict: Boolean
  ): Outcome = {
    val events = Vector.newBuilder[String]
    val result = execute(
      load(module).value,
      task(entry, arguments, relocations = relocations),
      memory,
      TaskControl(strict = Option.when(strict)(StrictMonitor(_ => Right(())))),
      handler = {
        case Event.Print(_, arguments, _) =>
          events ++= arguments.collect { case Event.PrintArgument.Text(text) => text }
          Right(())
        case _ => Right(())
      }
    )
    Outcome(result, events.result())
  }

  private def image(memory: RegionMemory, format: Int, width: Int, height: Int, contents: Vec[Byte])
      : (KernelTask.Argument, KernelTask.PointerRelocation) = {
    val texels = memory.allocate((width * height * 4).toLong.unsafe[Long > 0])
    contents.zipWithIndex.foreach((value, index) => memory.array(texels)(index) = value)
    val view   = ImageView(format, Vec(ImageLevel(width, height)), (width * height * 4).toLong)
    val record = memory.allocate(view.size.toLong.unsafe[Long > 0])
    (
      buffer(record, range = Some(view.size.toLong.unsafe[Long > 0])),
      writeImage(memory, record, 0, view, texels)
    )
  }

  test("a box filter averages the texels its box covers") {
    val module = spv"""
      $header
      OpEntryPoint Kernel %main "box"
      %void = OpTypeVoid
      %uint = OpTypeInt 32 0
      %float = OpTypeFloat 32
      %v2float = OpTypeVector %float 2
      %v4float = OpTypeVector %float 4
      %ro = OpTypeImage %void 2D 0 0 0 0 Unknown ReadOnly
      %sampler_t = OpTypeSampler
      %sampled = OpTypeSampledImage %ro
      %v4float_ptr = OpTypePointer CrossWorkgroup %v4float
      %fn = OpTypeFunction %void %ro %sampler_t %v4float_ptr
      %float_1_5 = OpConstant %float 1.5
      %float_2 = OpConstant %float 2
      %where = OpConstantComposite %v2float %float_1_5 %float_1_5
      %box = OpConstantComposite %v2float %float_2 %float_2
      %nearest = OpConstantSampler %sampler_t ClampToEdge 0 Nearest
      %main = OpFunction %void None %fn
      %src = OpFunctionParameter %ro
      %samp = OpFunctionParameter %sampler_t
      %out = OpFunctionParameter %v4float_ptr
      %entry = OpLabel
      %combined = OpSampledImage %sampled %src %samp
      %averaged = OpImageBoxFilterQCOM %v4float %combined %where %box
      OpStore %out %averaged
      OpReturn
      OpFunctionEnd
    """
    val memory                   = RegionMemory()
    val texels                   = (0 until 4).map(row => (0 until 4).map(column => row * 10L + column)).flatten
    val (descriptor, relocation) = image(memory, ImageFormat.R32ui, 4, 4, littleEndian(texels, 32))
    val state                    = memory.allocate(SamplerBytes.toLong.unsafe[Long > 0])
    writeSampler(memory, state, 0, Sampler(unnormalized = true))
    val out = memory.allocate(16L)
    assertEquals(
      run(
        module,
        "box",
        memory,
        Vec(descriptor, buffer(state, range = Some(SamplerBytes.toLong.unsafe[Long > 0])), buffer(out)),
        relocations = Vec(relocation)
      ),
      Right(())
    )
    assertEquals(words(memory, out, offset = 0, count = 4), Vec(float(11f), 0L, 0L, float(1f)))
  }

  test("block match sums the differences of a block in each component") {
    val module = spv"""
      $header
      OpEntryPoint Kernel %main "match"
      %void = OpTypeVoid
      %uint = OpTypeInt 32 0
      %float = OpTypeFloat 32
      %v2uint = OpTypeVector %uint 2
      %v4float = OpTypeVector %float 4
      %ro = OpTypeImage %void 2D 0 0 0 0 Unknown ReadOnly
      %sampler_t = OpTypeSampler
      %sampled = OpTypeSampledImage %ro
      %v4float_ptr = OpTypePointer CrossWorkgroup %v4float
      %fn = OpTypeFunction %void %ro %ro %v4float_ptr %v4float_ptr
      %uint_0 = OpConstant %uint 0
      %uint_1 = OpConstant %uint 1
      %uint_2 = OpConstant %uint 2
      %target_at = OpConstantComposite %v2uint %uint_1 %uint_1
      %reference_at = OpConstantComposite %v2uint %uint_0 %uint_0
      %block = OpConstantComposite %v2uint %uint_2 %uint_2
      %nearest = OpConstantSampler %sampler_t ClampToEdge 0 Nearest
      %main = OpFunction %void None %fn
      %src = OpFunctionParameter %ro
      %ref = OpFunctionParameter %ro
      %sad_out = OpFunctionParameter %v4float_ptr
      %ssd_out = OpFunctionParameter %v4float_ptr
      %entry = OpLabel
      %target = OpSampledImage %sampled %src %nearest
      %reference = OpSampledImage %sampled %ref %nearest
      %sad = OpImageBlockMatchSADQCOM %v4float %target %target_at %reference %reference_at %block
      OpStore %sad_out %sad
      %ssd = OpImageBlockMatchSSDQCOM %v4float %target %target_at %reference %reference_at %block
      OpStore %ssd_out %ssd
      OpReturn
      OpFunctionEnd
    """
    val memory                           = RegionMemory()
    val values                           = (0 until 4).map(row => (0 until 4).map(column => row * 10L + column)).flatten
    val (target, targetRelocation)       = image(memory, ImageFormat.R32ui, 4, 4, littleEndian(values, 32))
    val (reference, referenceRelocation) =
      image(memory, ImageFormat.R32ui, 4, 4, littleEndian(values.map(_ + 2), 32))
    val sadOut = memory.allocate(16L)
    val ssdOut = memory.allocate(16L)
    assertEquals(
      run(
        module,
        "match",
        memory,
        Vec(target, reference, buffer(sadOut), buffer(ssdOut)),
        relocations = Vec(targetRelocation, referenceRelocation)
      ),
      Right(())
    )
    assertEquals(words(memory, sadOut, offset = 0, count = 4), Vec(float(36f), 0L, 0L, 0L))
    assertEquals(words(memory, ssdOut, offset = 0, count = 4), Vec(float(324f), 0L, 0L, 0L))
  }

  test("a reference block outside the image warns and uses the clamped texel") {
    val module = spv"""
      $header
      OpEntryPoint Kernel %main "outside"
      %void = OpTypeVoid
      %uint = OpTypeInt 32 0
      %float = OpTypeFloat 32
      %v2uint = OpTypeVector %uint 2
      %v4float = OpTypeVector %float 4
      %ro = OpTypeImage %void 2D 0 0 0 0 Unknown ReadOnly
      %sampler_t = OpTypeSampler
      %sampled = OpTypeSampledImage %ro
      %v4float_ptr = OpTypePointer CrossWorkgroup %v4float
      %fn = OpTypeFunction %void %ro %ro %v4float_ptr
      %uint_1 = OpConstant %uint 1
      %uint_2 = OpConstant %uint 2
      %uint_3 = OpConstant %uint 3
      %target_at = OpConstantComposite %v2uint %uint_1 %uint_1
      %reference_at = OpConstantComposite %v2uint %uint_3 %uint_3
      %block = OpConstantComposite %v2uint %uint_2 %uint_2
      %nearest = OpConstantSampler %sampler_t ClampToEdge 0 Nearest
      %main = OpFunction %void None %fn
      %src = OpFunctionParameter %ro
      %ref = OpFunctionParameter %ro
      %out = OpFunctionParameter %v4float_ptr
      %entry = OpLabel
      %target = OpSampledImage %sampled %src %nearest
      %reference = OpSampledImage %sampled %ref %nearest
      %sad = OpImageBlockMatchSADQCOM %v4float %target %target_at %reference %reference_at %block
      OpStore %out %sad
      OpReturn
      OpFunctionEnd
    """
    val memory                           = RegionMemory()
    val values                           = (0 until 4).map(row => (0 until 4).map(column => row * 10L + column)).flatten
    val (target, targetRelocation)       = image(memory, ImageFormat.R32ui, 4, 4, littleEndian(values, 32))
    val (reference, referenceRelocation) = image(memory, ImageFormat.R32ui, 4, 4, littleEndian(values, 32))
    val out                              = memory.allocate(16L)
    def checked(strict: Boolean)         = launch(
      module,
      "outside",
      memory,
      Vec(target, reference, buffer(out)),
      Vec(targetRelocation, referenceRelocation),
      strict
    )
    val compatible = checked(strict = false)
    assertEquals(compatible.result, Right(()))
    assertEquals(compatible.warnings.count(_.contains("outside the reference image")), 1)
    assertEquals(words(memory, out, offset = 0, count = 4), Vec(float(66f), 0L, 0L, 0L))
    val strict = checked(strict = true)
    assert(strict.result.left.exists(_.message.contains("outside the reference image")), strict.result)
  }
}
