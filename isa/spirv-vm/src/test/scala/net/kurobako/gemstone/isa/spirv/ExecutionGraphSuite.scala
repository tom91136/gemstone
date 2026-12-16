package net.kurobako.gemstone.isa.spirv

import fixtures.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.graphics.ShaderMetadata.*
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.testing.*

class ExecutionGraphSuite extends Suite {

  private val nodeB =
    """OpCapability Shader
      |OpCapability ShaderEnqueueAMDX
      |OpExtension "SPV_AMDX_shader_enqueue"
      |OpMemoryModel Logical GLSL450
      |OpEntryPoint GLCompute %nodeB "nodeB" %input_b %out_b
      |OpExecutionMode %nodeB LocalSize 1 1 1
      |OpExecutionModeId %nodeB IsApiEntryAMDX %uint_1
      |OpExecutionModeId %nodeB ShaderIndexAMDX %uint_0
      |OpDecorate %out_block Block
      |OpMemberDecorate %out_block 0 Offset 0
      |OpDecorate %out_b DescriptorSet 0
      |OpDecorate %out_b Binding 0
      |OpDecorate %out_array ArrayStride 4
      |OpDecorateId %input_array NodeMaxPayloadsAMDX %uint_4
      |OpDecorateId %input_array PayloadNodeNameAMDX %node_b_name
      |OpDecorateId %input_array PayloadNodeArraySizeAMDX %uint_2
      |OpDecorateId %output_array NodeMaxPayloadsAMDX %uint_4
      |OpDecorateId %output_array PayloadNodeNameAMDX %node_c_name
      |OpDecorateId %output_array PayloadNodeArraySizeAMDX %uint_1
      |%node_b_name = OpConstantStringAMDX "nodeB"
      |%node_c_name = OpConstantStringAMDX "nodeC"
      |%void = OpTypeVoid
      |%uint = OpTypeInt 32 0
      |%uint_0 = OpConstant %uint 0
      |%uint_1 = OpConstant %uint 1
      |%uint_2 = OpConstant %uint 2
      |%uint_4 = OpConstant %uint 4
      |%voidfn = OpTypeFunction %void
      |%payload = OpTypeStruct %uint
      |%input_array = OpTypeNodePayloadArrayAMDX %payload
      |%output_array = OpTypeNodePayloadArrayAMDX %payload
      |%ptr_input_array = OpTypePointer NodePayloadAMDX %input_array
      |%ptr_output_array = OpTypePointer NodePayloadAMDX %output_array
      |%ptr_payload = OpTypePointer NodePayloadAMDX %payload
      |%ptr_uint_payload = OpTypePointer NodePayloadAMDX %uint
      |%input_b = OpVariable %ptr_input_array NodePayloadAMDX
      |%out_array = OpTypeRuntimeArray %uint
      |%out_block = OpTypeStruct %out_array
      |%ptr_out_block = OpTypePointer StorageBuffer %out_block
      |%out_b = OpVariable %ptr_out_block StorageBuffer
      |%nodeB = OpFunction %void None %voidfn
      |%nodeB_entry = OpLabel
      |%e0 = OpAccessChain %ptr_payload %input_b %uint_0
      |%v0p = OpAccessChain %ptr_uint_payload %e0 %uint_0
      |%v0 = OpLoad %uint %v0p
      |%e1 = OpAccessChain %ptr_payload %input_b %uint_1
      |%v1p = OpAccessChain %ptr_uint_payload %e1 %uint_0
      |%v1 = OpLoad %uint %v1p
      |%arr0 = OpAllocateNodePayloadsAMDX %ptr_output_array %uint_4 %uint_1 %uint_1
      |%p0 = OpAccessChain %ptr_payload %arr0 %uint_0
      |%p0v = OpAccessChain %ptr_uint_payload %p0 %uint_0
      |%d0 = OpIMul %uint %v0 %uint_2
      |OpStore %p0v %d0
      |OpEnqueueNodePayloadsAMDX %arr0
      |%arr1 = OpAllocateNodePayloadsAMDX %ptr_output_array %uint_4 %uint_1 %uint_1
      |%p1 = OpAccessChain %ptr_payload %arr1 %uint_0
      |%p1v = OpAccessChain %ptr_uint_payload %p1 %uint_0
      |%d1 = OpIMul %uint %v1 %uint_2
      |OpStore %p1v %d1
      |OpEnqueueNodePayloadsAMDX %arr1
      |OpReturn
      |OpFunctionEnd
      |""".stripMargin

  private val nodeC =
    """OpCapability Shader
      |OpCapability ShaderEnqueueAMDX
      |OpExtension "SPV_AMDX_shader_enqueue"
      |OpMemoryModel Logical GLSL450
      |OpEntryPoint GLCompute %nodeC "nodeC" %input_c %out_c
      |OpExecutionMode %nodeC LocalSize 1 1 1
      |OpExecutionModeId %nodeC IsApiEntryAMDX %uint_1
      |OpExecutionModeId %nodeC ShaderIndexAMDX %uint_1
      |OpDecorate %out_block Block
      |OpMemberDecorate %out_block 0 Offset 0
      |OpDecorate %out_c DescriptorSet 0
      |OpDecorate %out_c Binding 0
      |OpDecorate %out_array ArrayStride 4
      |OpDecorateId %input_array NodeMaxPayloadsAMDX %uint_4
      |OpDecorateId %input_array PayloadNodeNameAMDX %node_c_name
      |OpDecorateId %input_array PayloadNodeArraySizeAMDX %uint_1
      |%node_c_name = OpConstantStringAMDX "nodeC"
      |%void = OpTypeVoid
      |%uint = OpTypeInt 32 0
      |%uint_0 = OpConstant %uint 0
      |%uint_1 = OpConstant %uint 1
      |%uint_4 = OpConstant %uint 4
      |%voidfn = OpTypeFunction %void
      |%payload = OpTypeStruct %uint
      |%input_array = OpTypeNodePayloadArrayAMDX %payload
      |%ptr_input_array = OpTypePointer NodePayloadAMDX %input_array
      |%ptr_payload = OpTypePointer NodePayloadAMDX %payload
      |%ptr_uint_payload = OpTypePointer NodePayloadAMDX %uint
      |%input_c = OpVariable %ptr_input_array NodePayloadAMDX
      |%out_array = OpTypeRuntimeArray %uint
      |%out_block = OpTypeStruct %out_array
      |%ptr_out_block = OpTypePointer StorageBuffer %out_block
      |%ptr_out_uint = OpTypePointer StorageBuffer %uint
      |%out_c = OpVariable %ptr_out_block StorageBuffer
      |%nodeC = OpFunction %void None %voidfn
      |%nodeC_entry = OpLabel
      |%element = OpAccessChain %ptr_payload %input_c %uint_0
      |%value_ptr = OpAccessChain %ptr_uint_payload %element %uint_0
      |%value = OpLoad %uint %value_ptr
      |%slot = OpAccessChain %ptr_out_uint %out_c %uint_0 %uint_0
      |%old = OpLoad %uint %slot
      |%sum = OpIAdd %uint %old %value
      |OpStore %slot %sum
      |OpReturn
      |OpFunctionEnd
      |""".stripMargin

  test("a linked work graph keeps every node and dispatches a root with an initial payload") {
    val b        = spv"$nodeB"
    val c        = spv"$nodeC"
    val linked   = Linkage.link(Vector(b, c), _ => false).toOption.get._1
    val image    = ISA.encode(linked).toOption.get
    val prepared =
      ShaderPreparation.prepare(ShaderStage(image, "nodeB".unsafe, ShaderStageKind.Compute, Vec.empty)).toOption.get
    assertEquals(prepared.payloads.raw, 1)
    assertEquals(prepared.descriptors.map(d => (d.set.raw, d.binding.raw)).toSet, Set((0, 0)))
    val module  = ISA.decode(prepared.image).toOption.get
    val memory  = RegionMemory()
    val out     = memory.allocate(8L)
    val payload = memory.allocate(8L)
    writeWords(memory, payload, 0, 5L, 7L)
    assertEquals(
      run(module, "nodeB", memory, Vec(buffer(out), buffer(out), buffer(payload, range = Some(8L)))),
      Right(())
    )
    assertEquals(words(memory, out, 0, 2), Vec(24L, 0L))
  }
}
