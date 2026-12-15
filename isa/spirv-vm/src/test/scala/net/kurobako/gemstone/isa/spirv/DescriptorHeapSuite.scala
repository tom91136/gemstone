package net.kurobako.gemstone.isa.spirv

import fixtures.*
import net.kurobako.gemstone.binary.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*
import net.kurobako.gemstone.vm.*

class DescriptorHeapSuite extends Suite {
  private val header =
    openCLWith(
      """OpCapability DescriptorHeapEXT
        |OpCapability ImageBasic
        |OpCapability ImageReadWrite""".stripMargin,
      """OpExtension "SPV_EXT_descriptor_heap"""".stripMargin
    )

  private val heapTypes =
    """%void = OpTypeVoid
      |%uint = OpTypeInt 32 0
      |%v2uint = OpTypeVector %uint 2
      |%heap_type = OpTypeUntypedPointerKHR UniformConstant
      |%data_type = OpTypeUntypedPointerKHR StorageBuffer
      |%uint_ptr = OpTypePointer CrossWorkgroup %uint
      |%uint_0 = OpConstant %uint 0
      |%uint_1 = OpConstant %uint 1
      |%uint_4 = OpConstant %uint 4
      |%btype = OpTypeBufferEXT StorageBuffer
      |%array = OpTypeRuntimeArray %btype
      |%size = OpConstantSizeOfEXT %uint %btype""".stripMargin

  private def descriptor(
      memory: RegionMemory,
      region: AllocationId,
      offset: Int,
      data: AllocationId,
      size: Long
  ): Unit = {
    val bytes = memory.array(region)
    LittleEndian.write(memory.address(data, 0L).value.raw, bytes, offset, 8)
    LittleEndian.write(size, bytes, offset + 8, 8)
  }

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

  test("a buffer pointer addresses the data its descriptor holds, bounded by its size") {
    val module = spv"""
      $header
      OpEntryPoint Kernel %main "buffer"
      OpDecorateId %array ArrayStrideIdEXT %size
      $heapTypes
      %fn = OpTypeFunction %void %heap_type %data_type
      %main = OpFunction %void None %fn
      %heap = OpFunctionParameter %heap_type
      %out = OpFunctionParameter %data_type
      %entry = OpLabel
      %buffer = OpUntypedAccessChainKHR %heap_type %array %heap %uint_1
      %data = OpBufferPointerEXT %data_type %buffer
      %texel = OpLoad %uint %data
      OpStore %out %texel
      OpReturn
      OpFunctionEnd
    """
    val memory  = RegionMemory()
    val storage = memory.allocate(4L)
    writeWords(memory, storage, 0, 1234L)
    val descriptors = memory.allocate(32L)
    descriptor(memory, descriptors, 0, memory.allocate(4L), 4L)
    descriptor(memory, descriptors, 16, storage, 4L)
    val out = memory.allocate(4L)
    assertEquals(run(module, "buffer", memory, Vec(buffer(descriptors), buffer(out))), Right(()))
    assertEquals(word(memory, out, 0), 1234L)
  }

  test("a buffer pointer reads no texel past the descriptor size") {
    val module = spv"""
      $header
      OpEntryPoint Kernel %main "bounds"
      OpDecorateId %array ArrayStrideIdEXT %size
      $heapTypes
      %fn = OpTypeFunction %void %heap_type %data_type
      %main = OpFunction %void None %fn
      %heap = OpFunctionParameter %heap_type
      %out = OpFunctionParameter %data_type
      %entry = OpLabel
      %buffer = OpUntypedAccessChainKHR %heap_type %array %heap %uint_0
      %data = OpBufferPointerEXT %data_type %buffer
      %moved = OpPtrAccessChain %data_type %data %uint_4
      %texel = OpLoad %uint %moved
      OpStore %out %texel
      OpReturn
      OpFunctionEnd
    """
    val memory  = RegionMemory()
    val storage = memory.allocate(4L)
    writeWords(memory, storage, 0, 1234L)
    val descriptors = memory.allocate(16L)
    descriptor(memory, descriptors, 0, storage, 4L)
    val out = memory.allocate(4L)
    writeWords(memory, out, 0, 99L)
    assertEquals(run(module, "bounds", memory, Vec(buffer(descriptors), buffer(out))), Right(()))
    assertEquals(word(memory, out, 0), 0L)
  }

  test("a descriptor size is the record size of its type") {
    val module = spv"""
      $header
      OpEntryPoint Kernel %main "sizes"
      OpDecorateId %array ArrayStrideIdEXT %size
      $heapTypes
      %sampler_type = OpTypeSampler
      %image_type = OpTypeImage %void 2D 0 0 0 0 Unknown ReadOnly
      %sampler_size = OpConstantSizeOfEXT %uint %sampler_type
      %image_size = OpConstantSizeOfEXT %uint %image_type
      %fn = OpTypeFunction %void %uint_ptr
      %main = OpFunction %void None %fn
      %target = OpFunctionParameter %uint_ptr
      %entry = OpLabel
      OpStore %target %size
      %after = OpPtrAccessChain %uint_ptr %target %uint_1
      OpStore %after %sampler_size
      %last = OpPtrAccessChain %uint_ptr %target %uint_1
      %more = OpPtrAccessChain %uint_ptr %last %uint_1
      OpStore %more %image_size
      OpReturn
      OpFunctionEnd
    """
    val memory = RegionMemory()
    val out    = memory.allocate(12L)
    assertEquals(run(module, "sizes", memory, Vec(buffer(out))), Right(()))
    assertEquals(
      words(memory, out, 0, 3),
      Vec(16L, SamplerBytes.toLong, VMMemory.MaxImageDescriptorBytes)
    )
  }

  private def atomicModule(sample: String): Module = spv"""
      $header
      OpEntryPoint Kernel %main "atomic"
      OpDecorateId %array ArrayStrideIdEXT %size
      $heapTypes
      %image_type = OpTypeImage %uint 2D 0 0 0 2 R32ui ReadWrite
      %image_ptr = OpTypeUntypedPointerKHR Image
      %coord = OpConstantComposite %v2uint %uint_0 %uint_0
      %fn = OpTypeFunction %void %image_type %uint_ptr
      %main = OpFunction %void None %fn
      %image = OpFunctionParameter %image_type
      %out = OpFunctionParameter %uint_ptr
      %entry = OpLabel
      %texel = OpUntypedImageTexelPointerEXT %image_ptr %image_type %image %coord $sample
      %old = OpAtomicIAdd %uint %texel %uint_1 %uint_0 %uint_1
      OpStore %out %old
      OpReturn
      OpFunctionEnd
    """

  private def atomicArguments(view: ImageView, record: AllocationId, out: AllocationId): Vec[KernelTask.Argument] =
    Vec(buffer(record, range = Some(view.size.toLong.unsafe[Long > 0])), buffer(out))

  test("an untyped image texel pointer addresses a texel for atomics") {
    val memory     = RegionMemory()
    val view       = ImageView(ImageFormat.R32ui, Vec(ImageLevel(2, 2)), 16L)
    val texels     = memory.allocate(16L)
    val record     = memory.allocate(view.size.toLong.unsafe[Long > 0])
    val relocation = writeImage(memory, record, 0, view, texels)
    val out        = memory.allocate(4L)
    assertEquals(
      run(
        atomicModule("%uint_0"),
        "atomic",
        memory,
        atomicArguments(view, record, out),
        relocations = Vec(relocation)
      ),
      Right(())
    )
    assertEquals(word(memory, out, 0), 0L)
    assertEquals(word(memory, texels, 0), 1L)
  }

  test("a non-zero sample on a single-sample image warns and uses sample zero") {
    val memory                   = RegionMemory()
    val view                     = ImageView(ImageFormat.R32ui, Vec(ImageLevel(2, 2)), 16L)
    val texels                   = memory.allocate(16L)
    val record                   = memory.allocate(view.size.toLong.unsafe[Long > 0])
    val relocation               = writeImage(memory, record, 0, view, texels)
    val out                      = memory.allocate(4L)
    def checked(strict: Boolean) =
      launch(atomicModule("%uint_1"), "atomic", memory, atomicArguments(view, record, out), Vec(relocation), strict)
    val compatible = checked(strict = false)
    assertEquals(compatible.result, Right(()))
    assertEquals(compatible.warnings.count(_.contains("using sample 0")), 1)
    val strict = checked(strict = true)
    assert(strict.result.left.exists(_.message.contains("sample")), strict.result)
  }
}
