package net.kurobako.gemstone.isa.spirv

import fixtures.*
import java.util.concurrent.atomic.AtomicReference
import net.kurobako.gemstone.binary.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.semantics.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*
import net.kurobako.gemstone.vm.*
import net.kurobako.gemstone.vm.LaunchGeometry.*
import scala.collection.mutable

class VMMemorySuite extends Suite {
  private def storage(memory: AddressSpace, globals: Array[Byte] = Array.emptyByteArray): VMMemory.Storage =
    VMMemory.Storage(memory, Vec.empty, globals, _ => Right(()))

  test("guest stores write through and loads observe other writers") {
    val backing          = RegionMemory()
    val region           = backing.allocate(8200L)
    val memory           = VMMemory.MemoryState(storage(backing))
    val base             = backing.address(region, 0L).value.raw
    def at(offset: Long) = VMMemory.Pointer(base + offset, 0, StorageClass.CrossWorkgroup)
    assertEquals(memory.writeScalar(at(4094L), 0x12345678L, 4), Right(()))
    assertEquals(backing.bytes(region).slice(4094, 4098), LittleEndian.toVec(0x12345678L, 4))
    assertEquals(backing.write(region, 0L, Vec.fill(8200)(9.toByte)), Right(()))
    assertEquals(
      backing.awaitRead { since => memory.since = since; memory.readScalar(at(4094L), 4) },
      Right(0x09090909L)
    )
    assertEquals(memory.atomicReadScalar(at(8L), 4), Right(0x09090909L))
  }

  test("kernel stores reach the address space as one write each") {
    val offsets    = Vec[Long >= 0](0L, 8L, 62L, 66L, 4094L, 8191L)
    val parameters = offsets.indices.map(index => s"%out$index")
    val module     = spv"""
      $openCL
      OpEntryPoint Kernel %main "sparse"
      %void = OpTypeVoid
      %uint = OpTypeInt 32 0
      %uint_ptr = OpTypePointer CrossWorkgroup %uint
      %fn = OpTypeFunction %void ${parameters.map(_ => "%uint_ptr").mkString(" ")}
      %value = OpConstant %uint 0x12345678
      %main = OpFunction %void None %fn
      ${parameters.map(parameter => s"$parameter = OpFunctionParameter %uint_ptr").mkString("\n")}
      %entry = OpLabel
      ${parameters.map(parameter => s"OpStore $parameter %value").mkString("\n")}
      %third = OpLoad %uint %out2
      OpStore %out0 %third
      %fifth = OpLoad %uint %out4
      OpStore %out1 %fifth
      OpReturn
      OpFunctionEnd
    """
    val writes = AtomicReference(Vec.empty[(Long, Int)])
    class RecordingMemory extends RegionMemory() {
      override def write(id: AllocationId, offset: Long >= 0, bytes: Vec[Byte]): Either[Fault, Unit] =
        super.write(id, offset, bytes).map { _ =>
          val _ = writes.updateAndGet(_ :+ (offset.raw -> bytes.size))
        }
    }
    val memory = RecordingMemory()
    val region = memory.allocate(8200L)
    assertEquals(run(module, "sparse", memory, offsets.map(buffer(region, _))), Right(()))
    assertEquals(writes.get(), offsets.map(_.raw -> 4) ++ Vec(0L -> 4, 8L -> 4))
    val expected = Array.ofDim[Byte](8200)
    offsets.foreach(offset => LittleEndian.write(0x12345678L, expected, offset.toInt, 4))
    assertEquals(memory.bytes(region), Vec.from(expected))
  }

  test("a workgroup access wraps its offset at 32 bits") {
    val memory = RegionMemory()
    val out    = memory.allocate(4L)
    val module = spv"""
      ${openCLWith("OpCapability GenericPointer")}
      OpEntryPoint Kernel %main "wrapping"
      %void = OpTypeVoid
      %uint = OpTypeInt 32 0
      %ulong = OpTypeInt 64 0
      %uint_0 = OpConstant %uint 0
      %uint_2 = OpConstant %uint 2
      %uint_3 = OpConstant %uint 3
      %uint_7 = OpConstant %uint 7
      %uint_4294967294 = OpConstant %uint 4294967294
      %tile_t = OpTypeArray %uint %uint_3
      %tile_ptr = OpTypePointer Workgroup %tile_t
      %shared_ptr = OpTypePointer Workgroup %uint
      %generic_ptr = OpTypePointer Generic %uint
      %out_ptr = OpTypePointer CrossWorkgroup %uint
      %fn = OpTypeFunction %void %out_ptr
      %tile = OpVariable %tile_ptr Workgroup
      %main = OpFunction %void None %fn
      %out = OpFunctionParameter %out_ptr
      %entry = OpLabel
      %first = OpAccessChain %shared_ptr %tile %uint_0
      OpStore %first %uint_7
      %generic = OpPtrCastToGeneric %generic_ptr %first
      %base = OpPtrAccessChain %generic_ptr %generic %uint_2
      %index = OpUConvert %ulong %uint_4294967294
      %target = OpPtrAccessChain %generic_ptr %base %index
      %value = OpLoad %uint %target
      OpStore %out %value
      OpReturn
      OpFunctionEnd
    """
    assertEquals(run(module, "wrapping", memory, Vec(buffer(out))), Right(()))
    assertEquals(words(memory, out, 0, 1), Vec(7L))
  }

  private def workgroup(lanes: Int, body: String): Module = spv"""
    ${openCLWith("OpCapability GenericPointer")}
    OpEntryPoint Kernel %main "wrapping" %builtin
    OpExecutionMode %main LocalSize $lanes 1 1
    OpDecorate %builtin BuiltIn LocalInvocationId
    %void = OpTypeVoid
    %uint = OpTypeInt 32 0
    %ulong = OpTypeInt 64 0
    %bool = OpTypeBool
    %id_vector = OpTypeVector %ulong 3
    %id_vector_ptr = OpTypePointer Input %id_vector
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %shared_ptr = OpTypePointer Workgroup %uint
    %generic_ptr = OpTypePointer Generic %uint
    %uint_0 = OpConstant %uint 0
    %uint_1 = OpConstant %uint 1
    %uint_2 = OpConstant %uint 2
    %uint_3 = OpConstant %uint 3
    %uint_7 = OpConstant %uint 7
    %uint_9 = OpConstant %uint 9
    %uint_4294967294 = OpConstant %uint 4294967294
    %tile_t = OpTypeArray %uint %uint_3
    %tile_ptr = OpTypePointer Workgroup %tile_t
    %fn = OpTypeFunction %void %uint_ptr
    %tile = OpVariable %tile_ptr Workgroup
    %builtin = OpVariable %id_vector_ptr Input
    %main = OpFunction %void None %fn
    %out = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    %ids = OpLoad %id_vector %builtin
    %wide = OpCompositeExtract %ulong %ids 0
    %lane = OpUConvert %uint %wide
    %first = OpAccessChain %shared_ptr %tile %uint_0
    %base = OpAccessChain %shared_ptr %tile %uint_2
    %generic_base = OpPtrCastToGeneric %generic_ptr %base
    %index = OpUConvert %ulong %uint_4294967294
    %target = OpPtrAccessChain %generic_ptr %generic_base %index
    $body
    OpFunctionEnd
  """

  private def launch(
      module: Module,
      memory: AddressSpace,
      out: AllocationId,
      local: Dimensions,
      control: TaskControl,
      strict: Boolean = false
  ): Either[Fault, Unit] =
    load(module, strict = strict).flatMap(program =>
      execute(program, task("wrapping", Vec(buffer(out)), local = local), memory, control)
    )

  test("a wrapped workgroup store races with a direct store to the same element") {
    val memory  = RegionMemory()
    val out     = memory.allocate(4L)
    val checked = RaceMonitor(_ => Right(()))
    val module  = workgroup(
      2,
      """
      %is_first = OpIEqual %bool %lane %uint_0
      OpSelectionMerge %merge None
      OpBranchConditional %is_first %direct %wrapped
      %direct = OpLabel
      OpStore %first %uint_7
      OpBranch %merge
      %wrapped = OpLabel
      OpStore %target %uint_9
      OpBranch %merge
      %merge = OpLabel
      OpReturn
    """
    )
    assertEquals(launch(module, memory, out, testDimensions(2), TaskControl(races = Some(checked))), Right(()))
    assert(checked.detected > 0L, "no race was reported")
    assertEquals(checked.reports.map(_.offset), Vector(0L))
  }

  test("a wrapped workgroup store initialises the element it writes") {
    val memory  = RegionMemory()
    val out     = memory.allocate(8L)
    val checked = StrictMonitor(_ => Right(()))
    val module  = workgroup(
      1,
      """
      OpStore %target %uint_9
      %direct_value = OpLoad %uint %first
      OpStore %out %direct_value
      OpStore %first %uint_7
      %wrapped_value = OpLoad %uint %target
      %second = OpPtrAccessChain %uint_ptr %out %uint_1
      OpStore %second %wrapped_value
      OpReturn
    """
    )
    assertEquals(
      launch(module, memory, out, testDimensions(1), TaskControl(strict = Some(checked)), strict = true),
      Right(())
    )
    assertEquals(checked.reports.map(_.describe), Vector.empty)
    assertEquals(words(memory, out, 0, 2), Vec(9L, 7L))
  }

  private class Recording extends LaunchObserver {
    val addresses: mutable.ArrayBuffer[(Space, Long)] = mutable.ArrayBuffer.empty

    def instruction(at: Fault.Location, state: ArchitecturalState): Either[Fault, Unit] = Right(())

    override def access(
        lane: Int >= 0,
        space: Space,
        kind: LaunchObserver.AccessKind,
        address: Long,
        bytes: Int >= 0,
        scalar: Boolean
    ): Unit = {
      val _ = addresses += space -> address
    }
  }

  test("an observer sees a wrapped workgroup access at the wrapped address") {
    val memory   = RegionMemory()
    val out      = memory.allocate(4L)
    val observer = Recording()
    assertEquals(
      launch(
        workgroup(1, "OpStore %target %uint_9\nOpReturn"),
        memory,
        out,
        testDimensions(1),
        TaskControl(observer = Some(observer))
      ),
      Right(())
    )
    assertEquals(observer.addresses.toVector, Vector(Space.Shared -> 0L))
  }
}
