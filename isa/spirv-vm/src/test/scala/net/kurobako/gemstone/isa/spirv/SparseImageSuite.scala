package net.kurobako.gemstone.isa.spirv

import fixtures.*
import net.kurobako.gemstone.binary.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*

private object SparseImageSuite {

  val Levels: Vec[ImageLevel] = Vec(ImageLevel(4, 2), ImageLevel(2, 1, offset = 32L))
  val Texels: Seq[Float]      = Seq(1f, 2f, 3f, 4f, 5f, 6f, 7f, 8f, 9f, 10f)

  val Small: Vec[ImageLevel]  = Vec(ImageLevel(2, 2))
  val SmallTexels: Seq[Float] = Seq(1f, 2f, 3f, 4f)

  val FirstTexel: Vec[Long] = Vec(0x1L, 0xffffffffL)

  val HalfSmall: Vec[Long] = Vec(0x5L)

  def single(value: Float): Long = IEEE754.floatToBinary32(value).raw & 0xffffffffL
}

class SparseImageSuite extends Suite {
  import SparseImageSuite.*

  test("a texel beside a bound block of a sparse level reads code 2 and zero") {
    val residency = Vec(1L, 0L)
    assertEquals(fetchBlock(x = 0, y = 0, residency), Vec(0L, single(1f), 0L, 0L, single(1f)))
    assertEquals(fetchBlock(x = 1, y = 0, residency), Vec(2L, 0L, 0L, 0L, 0L))
  }

  test("a sparse level reads residency words past the first") {
    val residency = Vec(0L, 0x1L)
    assertEquals(fetchBlock(x = 0, y = 4, residency), Vec(0L, single(33f), 0L, 0L, single(1f)))
    assertEquals(fetchBlock(x = 1, y = 4, residency), Vec(2L, 0L, 0L, 0L, 0L))
  }

  test("a sparse fetch of a resident page reports code 0 and the texel") {
    assertEquals(fetch(level = 0, x = 0, y = 0, residency = FirstTexel), Vec(0L, single(1f), 0L, 0L, single(1f)))
  }

  test("a sparse fetch of a non-resident page reports code 2 and a zero texel") {
    assertEquals(fetch(level = 0, x = 0, y = 1, residency = FirstTexel), Vec(2L, 0L, 0L, 0L, 0L))
  }

  test("a sparse fetch of a non-resident level reports code 2 and a zero texel") {
    assertEquals(fetch(level = 1, x = 0, y = 0, residency = Vec(0xffffffffL, 0L)), Vec(2L, 0L, 0L, 0L, 0L))
  }

  test("a sparse storage read of a resident page reports code 0 and the texel") {
    assertEquals(read(x = 0, y = 0, residency = FirstTexel), Vec(0L, single(1f), 0L, 0L, single(1f)))
  }

  test("a sparse storage read of a non-resident page reports code 2 and a zero texel") {
    assertEquals(read(x = 0, y = 1, residency = FirstTexel), Vec(2L, 0L, 0L, 0L, 0L))
  }

  test("a sparse gather reports code 0 when every gathered texel is resident") {
    assertEquals(gather(residency = Vec(0xffffffffL)), Vec(0L, single(3f), single(4f), single(2f), single(1f)))
  }

  test("a sparse gather reports code 1 when some gathered texels are not resident") {
    assertEquals(gather(residency = HalfSmall), Vec(1L, single(3f), 0L, 0L, single(1f)))
  }

  test("a sparse gather reports code 2 when no gathered texel is resident") {
    assertEquals(gather(residency = Vec(0L)), Vec(2L, 0L, 0L, 0L, 0L))
  }

  test("a sparse sample reports code 0 and the filtered texel when it is resident") {
    assertEquals(sample(residency = Vec(0xffffffffL)), Vec(0L, single(2.5f), 0L, 0L, single(1f)))
  }

  test("a sparse sample reports code 1 when some of its taps are not resident") {
    assertEquals(sample(residency = HalfSmall), Vec(1L, single(1f), 0L, 0L, single(0.5f)))
  }

  test("a sparse projective sample divides the coordinate by q") {
    assertEquals(projective(residency = Vec(0xffffffffL)).head, 0L)
  }

  test("a sparse projective implicit sample of a single-level image reports code 0") {
    assertEquals(
      projectiveImplicit(residency = Vec(0xffffffffL)),
      Vec(0L, single(2.5f), 0L, 0L, single(1f))
    )
  }

  test("a sparse depth-comparison gather reports one comparison per gathered texel") {
    assertEquals(drefGather(residency = Vec(0xffffffffL)), Vec(0L, single(1f), single(1f), single(1f), single(1f)))
  }

  test("a sparse implicit depth-comparison sample reports code 0 and its scalar") {
    assertEquals(drefImplicit(residency = Vec(0xffffffffL)).take(2), Vec(0L, single(1f)))
  }

  test("a sparse projective depth-comparison sample reports code 0 and its scalar") {
    assertEquals(projectiveDref(residency = Vec(0xffffffffL)).take(2), Vec(0L, single(1f)))
    assertEquals(projectiveDrefExplicit(residency = Vec(0xffffffffL)).take(2), Vec(0L, single(1f)))
  }

  test("a sparse depth-comparison sample reports a scalar texel") {
    assertEquals(dref(residency = Vec(0xffffffffL)).take(2), Vec(0L, single(1f)))
  }

  test("a sparse implicit-lod sample of a single-level image reports code 0") {
    assertEquals(implicitSample(residency = Vec(0xffffffffL)), Vec(0L, single(2.5f), 0L, 0L, single(1f)))
  }

  test("sparse texels are resident only for code 0") {
    assertEquals(resident(0L), 1L)
    assertEquals(resident(1L), 0L)
    assertEquals(resident(2L), 0L)
  }

  private val Linear: Sampler = Sampler(
    minFilter = ImageDescriptor.Filter.Linear,
    magFilter = ImageDescriptor.Filter.Linear
  )

  private def fetchBlock(x: Int, y: Int, residency: Vec[Long]): Vec[Long] =
    dispatch(
      body = "%sparse = OpImageSparseFetch %sparse_vec %image_val %coord",
      member = "%v4float",
      residency = residency,
      levels = Vec(ImageLevel(8, 8)),
      texels = Seq.tabulate(64)(index => index.toFloat + 1f),
      constants = s"%cx = OpConstant %int $x\n%cy = OpConstant %int $y\n%coord = OpConstantComposite %v2int %cx %cy"
    )

  private def fetch(level: Int, x: Int, y: Int, residency: Vec[Long]): Vec[Long] =
    dispatch(
      body = "%sparse = OpImageSparseFetch %sparse_vec %image_val %coord Lod %level",
      member = "%v4float",
      residency = residency,
      levels = Levels,
      texels = Texels,
      constants =
        s"%level = OpConstant %int $level\n%cx = OpConstant %int $x\n%cy = OpConstant %int $y\n%coord = OpConstantComposite %v2int %cx %cy"
    )

  private def read(x: Int, y: Int, residency: Vec[Long]): Vec[Long] =
    dispatch(
      body = "%sparse = OpImageSparseRead %sparse_vec %storage_val %coord",
      member = "%v4float",
      residency = residency,
      levels = Levels,
      texels = Texels,
      constants = s"%cx = OpConstant %int $x\n%cy = OpConstant %int $y\n%coord = OpConstantComposite %v2int %cx %cy"
    )

  private def gather(residency: Vec[Long]): Vec[Long] =
    dispatch(
      body = "%sparse = OpImageSparseGather %sparse_vec %sampled %coordf %component",
      member = "%v4float",
      residency = residency,
      levels = Small,
      texels = SmallTexels
    )

  private def sample(residency: Vec[Long]): Vec[Long] =
    dispatch(
      body = "%sparse = OpImageSparseSampleExplicitLod %sparse_vec %sampled %coordf Lod %lod",
      member = "%v4float",
      residency = residency,
      levels = Small,
      texels = SmallTexels,
      sampler = Linear
    )

  private def projective(residency: Vec[Long]): Vec[Long] =
    dispatch(
      body = "%sparse = OpImageSparseSampleProjExplicitLod %sparse_vec %sampled %coord3 Lod %lod",
      member = "%v4float",
      residency = residency,
      levels = Small,
      texels = SmallTexels,
      sampler = Linear
    )

  private def projectiveImplicit(residency: Vec[Long]): Vec[Long] =
    dispatch(
      body = "%sparse = OpImageSparseSampleProjImplicitLod %sparse_vec %sampled %coord3",
      member = "%v4float",
      residency = residency,
      levels = Small,
      texels = SmallTexels,
      sampler = Linear
    )

  private def drefGather(residency: Vec[Long]): Vec[Long] =
    dispatch(
      body = "%sparse = OpImageSparseDrefGather %sparse_vec %sampled %coordf %ref",
      member = "%v4float",
      residency = residency,
      levels = Small,
      texels = SmallTexels,
      sampler = Sampler(compareOp = Some(ImageDescriptor.CompareOp.Less))
    )

  private def drefImplicit(residency: Vec[Long]): Vec[Long] =
    dispatch(
      body = "%sparse = OpImageSparseSampleDrefImplicitLod %sparse_scalar %sampled %coordf %ref",
      member = "%float",
      residency = residency,
      levels = Small,
      texels = SmallTexels,
      sampler = Sampler(compareOp = Some(ImageDescriptor.CompareOp.Less))
    )

  private def projectiveDref(residency: Vec[Long]): Vec[Long] =
    dispatch(
      body = "%sparse = OpImageSparseSampleProjDrefImplicitLod %sparse_scalar %sampled %coord3 %ref",
      member = "%float",
      residency = residency,
      levels = Small,
      texels = SmallTexels,
      sampler = Sampler(compareOp = Some(ImageDescriptor.CompareOp.Less))
    )

  private def projectiveDrefExplicit(residency: Vec[Long]): Vec[Long] =
    dispatch(
      body = "%sparse = OpImageSparseSampleProjDrefExplicitLod %sparse_scalar %sampled %coord3 %ref Lod %lod",
      member = "%float",
      residency = residency,
      levels = Small,
      texels = SmallTexels,
      sampler = Sampler(compareOp = Some(ImageDescriptor.CompareOp.Less))
    )

  private def dref(residency: Vec[Long]): Vec[Long] =
    dispatch(
      body = "%sparse = OpImageSparseSampleDrefExplicitLod %sparse_scalar %sampled %coordf %ref Lod %lod",
      member = "%float",
      residency = residency,
      levels = Small,
      texels = SmallTexels,
      sampler = Sampler(compareOp = Some(ImageDescriptor.CompareOp.Less))
    )

  private def implicitSample(residency: Vec[Long]): Vec[Long] =
    dispatch(
      body = "%sparse = OpImageSparseSampleImplicitLod %sparse_vec %sampled %coordf",
      member = "%v4float",
      residency = residency,
      levels = Small,
      texels = SmallTexels,
      sampler = Linear
    )

  private def resident(code: Long): Long = {
    val module = spv"""
      OpCapability Shader
      OpCapability SparseResidency
      OpMemoryModel Logical GLSL450
      OpEntryPoint GLCompute %main "main" %out
      OpExecutionMode %main LocalSize 1 1 1
      OpDecorate %out DescriptorSet 0
      OpDecorate %out Binding 0
      %void = OpTypeVoid
      %bool = OpTypeBool
      %int = OpTypeInt 32 1
      %int_ptr = OpTypePointer StorageBuffer %int
      %fn = OpTypeFunction %void
      %out = OpVariable %int_ptr StorageBuffer
      %zero = OpConstant %int 0
      %one = OpConstant %int 1
      %code = OpConstant %int $code
      %main = OpFunction %void None %fn
      %entry = OpLabel
      %result = OpImageSparseTexelsResident %bool %code
      %value = OpSelect %int %result %one %zero
      OpStore %out %value
      OpReturn
      OpFunctionEnd
    """
    val memory = RegionMemory()
    val out    = memory.allocate(4L)
    assertEquals(
      run(module, "main", memory, Vec(buffer(out, range = Some(4L.refine[Long > 0].value)))),
      Right(())
    )
    words(memory, out, 0, 1).head
  }

  private def dispatch(
      body: String,
      member: String,
      residency: Vec[Long],
      levels: Vec[ImageLevel],
      texels: Seq[Float],
      constants: String = "",
      sampler: Sampler = Sampler()
  ): Vec[Long] = {
    val module = spv"""
      OpCapability Shader
      OpCapability SparseResidency
      OpMemoryModel Logical GLSL450
      OpEntryPoint GLCompute %main "main" %image %sampler %storage %out
      OpExecutionMode %main LocalSize 1 1 1
      OpDecorate %image DescriptorSet 0
      OpDecorate %image Binding 0
      OpDecorate %sampler DescriptorSet 0
      OpDecorate %sampler Binding 1
      OpDecorate %storage DescriptorSet 0
      OpDecorate %storage Binding 2
      OpDecorate %out DescriptorSet 0
      OpDecorate %out Binding 3
      OpMemberDecorate %out_block 0 Offset 0
      OpMemberDecorate %out_block 1 Offset 4
      %void = OpTypeVoid
      %bool = OpTypeBool
      %int = OpTypeInt 32 1
      %float = OpTypeFloat 32
      %v2int = OpTypeVector %int 2
      %v2float = OpTypeVector %float 2
      %v3float = OpTypeVector %float 3
      %v4float = OpTypeVector %float 4
      %image_type = OpTypeImage %float 2D 0 0 0 1 Unknown
      %storage_type = OpTypeImage %float 2D 0 0 0 2 R32f
      %image_ptr = OpTypePointer UniformConstant %image_type
      %storage_ptr = OpTypePointer UniformConstant %storage_type
      %sampler_type = OpTypeSampler
      %sampler_ptr = OpTypePointer UniformConstant %sampler_type
      %sampled_type = OpTypeSampledImage %image_type
      %sparse_vec = OpTypeStruct %int %v4float
      %sparse_scalar = OpTypeStruct %int %float
      %out_block = OpTypeStruct %int $member
      %out_ptr = OpTypePointer StorageBuffer %out_block
      %int_ptr = OpTypePointer StorageBuffer %int
      %member_ptr = OpTypePointer StorageBuffer $member
      %fn = OpTypeFunction %void
      %image = OpVariable %image_ptr UniformConstant
      %sampler = OpVariable %sampler_ptr UniformConstant
      %storage = OpVariable %storage_ptr UniformConstant
      %out = OpVariable %out_ptr StorageBuffer
      %zero = OpConstant %int 0
      %one = OpConstant %int 1
      %component = OpConstant %int 0
      %ref = OpConstant %float 0.5
      %lod = OpConstant %float 0
      %half = OpConstant %float 0.5
      %onef = OpConstant %float 1
      %coordf = OpConstantComposite %v2float %half %half
      %coord3 = OpConstantComposite %v3float %half %half %onef
      $constants
      %main = OpFunction %void None %fn
      %entry = OpLabel
      %image_val = OpLoad %image_type %image
      %storage_val = OpLoad %storage_type %storage
      %sampler_val = OpLoad %sampler_type %sampler
      %sampled = OpSampledImage %sampled_type %image_val %sampler_val
      $body
      %code = OpCompositeExtract %int %sparse 0
      %texel = OpCompositeExtract $member %sparse 1
      %out_code = OpAccessChain %int_ptr %out %zero
      %out_texel = OpAccessChain %member_ptr %out %one
      OpStore %out_code %code
      OpStore %out_texel %texel
      OpReturn
      OpFunctionEnd
    """
    val memory     = RegionMemory()
    val texelBytes = Vec.from(texels.flatMap(value => LittleEndian.toVec(single(value), 4)))
    val texelsAt   = memory.allocate(texelBytes)
    val view       = ImageView(
      ImageFormat.R32f,
      levels,
      texelBytes = texelBytes.size.toLong,
      residency = Some(residency)
    )
    val descriptorSize = view.size.toLong.refine[Long > 0].value
    val descriptors    = memory.allocate((view.size + SamplerBytes).toLong.refine[Long > 0].value)
    val out            = memory.allocate(20L)
    writeImage(memory, descriptors, 0, view, texelsAt)
    writeSampler(memory, descriptors, view.size, sampler)
    val arguments = Vec(
      buffer(descriptors, 0L, Some(descriptorSize)),
      buffer(descriptors, view.size.toLong.refine[Long >= 0].value, Some(SamplerBytes.toLong.refine[Long > 0].value)),
      buffer(descriptors, 0L, Some(descriptorSize)),
      buffer(out, range = Some(20L.refine[Long > 0].value))
    )
    assertEquals(run(module, "main", memory, arguments), Right(()))
    words(memory, out, 0, 5)
  }
}
