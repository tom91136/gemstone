package net.kurobako.gemstone.isa.spirv

import fixtures.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.*

class WorkGraphSuite extends Suite {

  private val header =
    """OpCapability Shader
      |OpCapability ShaderEnqueueAMDX
      |OpExtension "SPV_AMDX_shader_enqueue"
      |OpMemoryModel Logical GLSL450
      |""".stripMargin

  private val types =
    """%void = OpTypeVoid
      |%bool = OpTypeBool
      |%uint = OpTypeInt 32 0
      |%uint_0 = OpConstant %uint 0
      |%uint_1 = OpConstant %uint 1
      |%uint_2 = OpConstant %uint 2
      |%uint_3 = OpConstant %uint 3
      |%uint_4 = OpConstant %uint 4
      |%uint_5 = OpConstant %uint 5
      |%uint_6 = OpConstant %uint 6
      |%uint_7 = OpConstant %uint 7
      |%uint_8 = OpConstant %uint 8
      |%uint_10 = OpConstant %uint 10
      |%voidfn = OpTypeFunction %void
      |%out_array = OpTypeRuntimeArray %uint
      |%out_block = OpTypeStruct %out_array
      |%ptr_out_block = OpTypePointer StorageBuffer %out_block
      |%out = OpVariable %ptr_out_block StorageBuffer
      |%ptr_out_uint = OpTypePointer StorageBuffer %uint
      |%payload = OpTypeStruct %uint
      |%payload_array = OpTypeNodePayloadArrayAMDX %payload
      |%ptr_payload_array = OpTypePointer NodePayloadAMDX %payload_array
      |%ptr_payload = OpTypePointer NodePayloadAMDX %payload
      |%ptr_uint_payload = OpTypePointer NodePayloadAMDX %uint
      |%ptr_uint_input = OpTypePointer Input %uint
      |""".stripMargin

  private val decorations =
    """OpDecorate %out_block Block
      |OpMemberDecorate %out_block 0 Offset 0
      |OpDecorate %out DescriptorSet 0
      |OpDecorate %out Binding 0
      |OpDecorate %out_array ArrayStride 4
      |OpDecorate %payload TrackFinishWritingAMDX
      |""".stripMargin

  private def store(target: String, value: String, slot: Int): String =
    s"""%$target = OpAccessChain %ptr_out_uint %out %uint_0 %uint_$slot
       |OpStore %$target $value
       |""".stripMargin

  test("two nodes run over an allocated payload array, one dispatch per payload") {
    val module = spv"""
      $header
      OpEntryPoint GLCompute %main "main" %out
      OpEntryPoint GLCompute %nodeB "nodeB" %input_b %out
      OpExecutionMode %main LocalSize 1 1 1
      OpExecutionMode %nodeB LocalSize 1 1 1
      OpExecutionModeId %main IsApiEntryAMDX %uint_1
      OpExecutionModeId %main ShaderIndexAMDX %uint_0
      OpExecutionModeId %nodeB IsApiEntryAMDX %uint_1
      OpExecutionModeId %nodeB ShaderIndexAMDX %uint_1
      $decorations
      OpDecorateId %payload_array NodeMaxPayloadsAMDX %uint_4
      OpDecorateId %payload_array PayloadNodeNameAMDX %node_b_name
      OpDecorateId %payload_array PayloadNodeArraySizeAMDX %uint_2
      %node_b_name = OpConstantStringAMDX "nodeB"
      $types
      %input_b = OpVariable %ptr_payload_array NodePayloadAMDX
      %main = OpFunction %void None %voidfn
      %main_entry = OpLabel
      ${store("zero", "%uint_0", 0)}
      %array = OpAllocateNodePayloadsAMDX %ptr_payload_array %uint_4 %uint_2 %uint_0
      %length = OpNodePayloadArrayLengthAMDX %uint %array
      ${store("length_slot", "%length", 6)}
      %valid_0 = OpIsNodePayloadValidAMDX %bool %payload_array %uint_0
      %valid_0_value = OpSelect %uint %valid_0 %uint_1 %uint_0
      ${store("valid_0_slot", "%valid_0_value", 3)}
      %valid_1 = OpIsNodePayloadValidAMDX %bool %payload_array %uint_1
      %valid_1_value = OpSelect %uint %valid_1 %uint_1 %uint_0
      ${store("valid_1_slot", "%valid_1_value", 4)}
      %valid_5 = OpIsNodePayloadValidAMDX %bool %payload_array %uint_5
      %valid_5_value = OpSelect %uint %valid_5 %uint_1 %uint_0
      ${store("valid_5_slot", "%valid_5_value", 5)}
      %first = OpAccessChain %ptr_payload %array %uint_0
      %first_value = OpAccessChain %ptr_uint_payload %first %uint_0
      OpStore %first_value %uint_7
      %second = OpAccessChain %ptr_payload %array %uint_1
      %second_value = OpAccessChain %ptr_uint_payload %second %uint_0
      OpStore %second_value %uint_8
      OpEnqueueNodePayloadsAMDX %array
      OpReturn
      OpFunctionEnd
      %nodeB = OpFunction %void None %voidfn
      %nodeB_entry = OpLabel
      %input_length = OpNodePayloadArrayLengthAMDX %uint %input_b
      %input_element = OpAccessChain %ptr_payload %input_b %uint_0
      %input_value = OpAccessChain %ptr_uint_payload %input_element %uint_0
      %value = OpLoad %uint %input_value
      %sum_pointer = OpAccessChain %ptr_out_uint %out %uint_0 %uint_0
      %sum = OpLoad %uint %sum_pointer
      %next = OpIAdd %uint %sum %value
      OpStore %sum_pointer %next
      %length_pointer = OpAccessChain %ptr_out_uint %out %uint_0 %uint_1
      OpStore %length_pointer %input_length
      %finished = OpFinishWritingNodePayloadAMDX %bool %input_b
      %finished_value = OpSelect %uint %finished %uint_1 %uint_0
      %finished_pointer = OpAccessChain %ptr_out_uint %out %uint_0 %uint_2
      OpStore %finished_pointer %finished_value
      OpReturn
      OpFunctionEnd
    """
    val memory = RegionMemory()
    val out    = memory.allocate(40L)
    assertEquals(run(module, "main", memory, Vec(buffer(out))), Right(()))
    assertEquals(words(memory, out, 0, 7), Vec(15L, 1L, 1L, 1L, 1L, 0L, 2L))
  }

  test("a coalescing node receives every payload of one enqueue as one dispatch") {
    val module = spv"""
      $header
      OpEntryPoint GLCompute %main "main" %out
      OpEntryPoint GLCompute %nodeB "nodeB" %input_b %out
      OpExecutionMode %main LocalSize 1 1 1
      OpExecutionMode %nodeB LocalSize 1 1 1
      OpExecutionMode %nodeB CoalescingAMDX
      OpExecutionModeId %main IsApiEntryAMDX %uint_1
      OpExecutionModeId %main ShaderIndexAMDX %uint_0
      OpExecutionModeId %nodeB IsApiEntryAMDX %uint_1
      OpExecutionModeId %nodeB ShaderIndexAMDX %uint_1
      $decorations
      OpDecorateId %payload_array NodeMaxPayloadsAMDX %uint_4
      OpDecorateId %payload_array PayloadNodeNameAMDX %node_b_name
      OpDecorateId %payload_array PayloadNodeArraySizeAMDX %uint_2
      %node_b_name = OpConstantStringAMDX "nodeB"
      $types
      %input_b = OpVariable %ptr_payload_array NodePayloadAMDX
      %main = OpFunction %void None %voidfn
      %main_entry = OpLabel
      %array = OpAllocateNodePayloadsAMDX %ptr_payload_array %uint_4 %uint_2 %uint_0
      %first = OpAccessChain %ptr_payload %array %uint_0
      %first_value = OpAccessChain %ptr_uint_payload %first %uint_0
      OpStore %first_value %uint_7
      %second = OpAccessChain %ptr_payload %array %uint_1
      %second_value = OpAccessChain %ptr_uint_payload %second %uint_0
      OpStore %second_value %uint_8
      OpEnqueueNodePayloadsAMDX %array
      OpReturn
      OpFunctionEnd
      %nodeB = OpFunction %void None %voidfn
      %nodeB_entry = OpLabel
      %input_length = OpNodePayloadArrayLengthAMDX %uint %input_b
      %element_0 = OpAccessChain %ptr_payload %input_b %uint_0
      %value_0 = OpAccessChain %ptr_uint_payload %element_0 %uint_0
      %loaded_0 = OpLoad %uint %value_0
      %element_1 = OpAccessChain %ptr_payload %input_b %uint_1
      %value_1 = OpAccessChain %ptr_uint_payload %element_1 %uint_0
      %loaded_1 = OpLoad %uint %value_1
      %sum = OpIAdd %uint %loaded_0 %loaded_1
      %sum_slot = OpAccessChain %ptr_out_uint %out %uint_0 %uint_0
      OpStore %sum_slot %sum
      %length_slot = OpAccessChain %ptr_out_uint %out %uint_0 %uint_1
      OpStore %length_slot %input_length
      OpReturn
      OpFunctionEnd
    """
    val memory = RegionMemory()
    val out    = memory.allocate(40L)
    assertEquals(run(module, "main", memory, Vec(buffer(out))), Right(()))
    assertEquals(words(memory, out, 0, 2), Vec(15L, 2L))
  }

  test("PayloadDispatchIndirectAMDX sets the workgroup count of a node") {
    val module = spv"""
      $header
      OpEntryPoint GLCompute %main "main" %out
      OpEntryPoint GLCompute %nodeB "nodeB" %input_b %out %workgroup
      OpExecutionMode %main LocalSize 1 1 1
      OpExecutionMode %nodeB LocalSize 1 1 1
      OpExecutionModeId %main IsApiEntryAMDX %uint_1
      OpExecutionModeId %main ShaderIndexAMDX %uint_0
      OpExecutionModeId %nodeB IsApiEntryAMDX %uint_1
      OpExecutionModeId %nodeB ShaderIndexAMDX %uint_1
      OpDecorate %workgroup BuiltIn WorkgroupId
      OpDecorate %out_block Block
      OpMemberDecorate %out_block 0 Offset 0
      OpDecorate %out DescriptorSet 0
      OpDecorate %out Binding 0
      OpDecorate %out_array ArrayStride 4
      OpMemberDecorate %payload 0 PayloadDispatchIndirectAMDX
      OpDecorateId %payload_array NodeMaxPayloadsAMDX %uint_4
      OpDecorateId %payload_array PayloadNodeNameAMDX %node_b_name
      OpDecorateId %payload_array PayloadNodeArraySizeAMDX %uint_1
      %node_b_name = OpConstantStringAMDX "nodeB"
      $types
      %v3uint = OpTypeVector %uint 3
      %ptr_v3uint_input = OpTypePointer Input %v3uint
      %workgroup = OpVariable %ptr_v3uint_input Input
      %input_b = OpVariable %ptr_payload_array NodePayloadAMDX
      %main = OpFunction %void None %voidfn
      %main_entry = OpLabel
      %array = OpAllocateNodePayloadsAMDX %ptr_payload_array %uint_4 %uint_1 %uint_0
      %first = OpAccessChain %ptr_payload %array %uint_0
      %first_value = OpAccessChain %ptr_uint_payload %first %uint_0
      OpStore %first_value %uint_2
      OpEnqueueNodePayloadsAMDX %array
      OpReturn
      OpFunctionEnd
      %nodeB = OpFunction %void None %voidfn
      %nodeB_entry = OpLabel
      %group = OpLoad %v3uint %workgroup
      %group_x = OpCompositeExtract %uint %group 0
      %input_length = OpNodePayloadArrayLengthAMDX %uint %input_b
      %length_slot = OpAccessChain %ptr_out_uint %out %uint_0 %group_x
      OpStore %length_slot %input_length
      OpReturn
      OpFunctionEnd
    """
    val memory = RegionMemory()
    val out    = memory.allocate(40L)
    assertEquals(run(module, "main", memory, Vec(buffer(out))), Right(()))
    assertEquals(words(memory, out, 0, 2), Vec(1L, 1L))
  }

  test("allocating past NodeMaxPayloadsAMDX warns and uses the limit") {
    val module = spv"""
      $header
      OpEntryPoint GLCompute %main "main" %out
      OpEntryPoint GLCompute %nodeB "nodeB"
      OpExecutionMode %main LocalSize 1 1 1
      OpExecutionMode %nodeB LocalSize 1 1 1
      OpExecutionModeId %main IsApiEntryAMDX %uint_1
      OpExecutionModeId %main ShaderIndexAMDX %uint_0
      OpExecutionModeId %nodeB IsApiEntryAMDX %uint_1
      OpExecutionModeId %nodeB ShaderIndexAMDX %uint_1
      OpDecorate %out_block Block
      OpMemberDecorate %out_block 0 Offset 0
      OpDecorate %out DescriptorSet 0
      OpDecorate %out Binding 0
      OpDecorate %out_array ArrayStride 4
      OpDecorateId %payload_array NodeMaxPayloadsAMDX %uint_4
      OpDecorateId %payload_array PayloadNodeNameAMDX %node_b_name
      OpDecorateId %payload_array PayloadNodeArraySizeAMDX %uint_2
      %node_b_name = OpConstantStringAMDX "nodeB"
      $types
      %input_b = OpVariable %ptr_payload_array NodePayloadAMDX
      %main = OpFunction %void None %voidfn
      %main_entry = OpLabel
      %array = OpAllocateNodePayloadsAMDX %ptr_payload_array %uint_4 %uint_5 %uint_0
      %length = OpNodePayloadArrayLengthAMDX %uint %array
      %length_slot = OpAccessChain %ptr_out_uint %out %uint_0 %uint_0
      OpStore %length_slot %length
      OpEnqueueNodePayloadsAMDX %array
      OpReturn
      OpFunctionEnd
      %nodeB = OpFunction %void None %voidfn
      %nodeB_entry = OpLabel
      OpReturn
      OpFunctionEnd
    """
    val memory = RegionMemory()
    val out    = memory.allocate(40L)
    assertEquals(run(module, "main", memory, Vec(buffer(out))), Right(()))
    assertEquals(word(memory, out, 0), 4L)
    val monitor = StrictMonitor(_ => Right(()))
    assertEquals(
      load(module).flatMap(program =>
        execute(program, task("main", Vec(buffer(out))), memory, TaskControl(strict = Some(monitor)))
      ),
      Right(())
    )
    assertEquals(monitor.detected, 1L)
    assertEquals(monitor.verdict(fail = true).isLeft, true)
  }

  test("three nodes pass payloads down a chain") {
    val module = spv"""
      $header
      OpEntryPoint GLCompute %main "main" %out
      OpEntryPoint GLCompute %nodeB "nodeB" %input_b %out
      OpEntryPoint GLCompute %nodeC "nodeC" %input_c %out
      OpExecutionMode %main LocalSize 1 1 1
      OpExecutionMode %nodeB LocalSize 1 1 1
      OpExecutionMode %nodeC LocalSize 1 1 1
      OpExecutionModeId %main IsApiEntryAMDX %uint_1
      OpExecutionModeId %main ShaderIndexAMDX %uint_0
      OpExecutionModeId %nodeB IsApiEntryAMDX %uint_1
      OpExecutionModeId %nodeB ShaderIndexAMDX %uint_1
      OpExecutionModeId %nodeC IsApiEntryAMDX %uint_1
      OpExecutionModeId %nodeC ShaderIndexAMDX %uint_2
      $decorations
      OpDecorateId %payload_array NodeMaxPayloadsAMDX %uint_4
      OpDecorateId %payload_array PayloadNodeNameAMDX %node_b_name
      OpDecorateId %payload_array PayloadNodeArraySizeAMDX %uint_2
      OpDecorateId %payload_array_c NodeMaxPayloadsAMDX %uint_1
      OpDecorateId %payload_array_c PayloadNodeNameAMDX %node_c_name
      OpDecorateId %payload_array_c PayloadNodeArraySizeAMDX %uint_1
      %node_b_name = OpConstantStringAMDX "nodeB"
      %node_c_name = OpConstantStringAMDX "nodeC"
      $types
      %input_b = OpVariable %ptr_payload_array NodePayloadAMDX
      %input_c = OpVariable %ptr_payload_array_c NodePayloadAMDX
      %payload_array_c = OpTypeNodePayloadArrayAMDX %payload
      %ptr_payload_array_c = OpTypePointer NodePayloadAMDX %payload_array_c
      %main = OpFunction %void None %voidfn
      %main_entry = OpLabel
      %array = OpAllocateNodePayloadsAMDX %ptr_payload_array %uint_4 %uint_1 %uint_0
      %first = OpAccessChain %ptr_payload %array %uint_0
      %first_value = OpAccessChain %ptr_uint_payload %first %uint_0
      OpStore %first_value %uint_5
      OpEnqueueNodePayloadsAMDX %array
      OpReturn
      OpFunctionEnd
      %nodeB = OpFunction %void None %voidfn
      %nodeB_entry = OpLabel
      %b_element = OpAccessChain %ptr_payload %input_b %uint_0
      %b_value = OpAccessChain %ptr_uint_payload %b_element %uint_0
      %b_loaded = OpLoad %uint %b_value
      %b_next = OpIMul %uint %b_loaded %uint_10
      %b_array = OpAllocateNodePayloadsAMDX %ptr_payload_array_c %uint_4 %uint_1 %uint_0
      %b_new = OpAccessChain %ptr_payload %b_array %uint_0
      %b_new_value = OpAccessChain %ptr_uint_payload %b_new %uint_0
      OpStore %b_new_value %b_next
      OpEnqueueNodePayloadsAMDX %b_array
      OpReturn
      OpFunctionEnd
      %nodeC = OpFunction %void None %voidfn
      %nodeC_entry = OpLabel
      %c_element = OpAccessChain %ptr_payload %input_c %uint_0
      %c_value = OpAccessChain %ptr_uint_payload %c_element %uint_0
      %c_loaded = OpLoad %uint %c_value
      ${store("c_result", "%c_loaded", 2)}
      OpReturn
      OpFunctionEnd
    """
    val memory = RegionMemory()
    val out    = memory.allocate(40L)
    assertEquals(run(module, "main", memory, Vec(buffer(out))), Right(()))
    assertEquals(word(memory, out, 8), 50L)
  }

  test("a node enqueues itself up to MaxNodeRecursionAMDX") {
    val module = spv"""
      $header
      OpEntryPoint GLCompute %rec "rec" %out %input_rec %remaining
      OpExecutionMode %rec LocalSize 1 1 1
      OpExecutionModeId %rec IsApiEntryAMDX %uint_1
      OpExecutionModeId %rec ShaderIndexAMDX %uint_0
      OpExecutionModeId %rec MaxNodeRecursionAMDX %uint_3
      OpDecorate %remaining BuiltIn RemainingRecursionLevelsAMDX
      $decorations
      OpDecorateId %payload_array NodeMaxPayloadsAMDX %uint_1
      OpDecorateId %payload_array PayloadNodeNameAMDX %rec_name
      OpDecorateId %payload_array PayloadNodeArraySizeAMDX %uint_1
      %rec_name = OpConstantStringAMDX "rec"
      $types
      %input_rec = OpVariable %ptr_payload_array NodePayloadAMDX
      %remaining = OpVariable %ptr_uint_input Input
      %rec = OpFunction %void None %voidfn
      %rec_entry = OpLabel
      %count_pointer = OpAccessChain %ptr_out_uint %out %uint_0 %uint_0
      %count = OpLoad %uint %count_pointer
      %count_next = OpIAdd %uint %count %uint_1
      OpStore %count_pointer %count_next
      %levels = OpLoad %uint %remaining
      %levels_pointer = OpAccessChain %ptr_out_uint %out %uint_0 %uint_1
      OpStore %levels_pointer %levels
      %more = OpUGreaterThan %bool %levels %uint_0
      OpSelectionMerge %merge None
      OpBranchConditional %more %then %merge
      %then = OpLabel
      %array = OpAllocateNodePayloadsAMDX %ptr_payload_array %uint_4 %uint_1 %uint_0
      %element = OpAccessChain %ptr_payload %array %uint_0
      %element_value = OpAccessChain %ptr_uint_payload %element %uint_0
      OpStore %element_value %levels
      OpEnqueueNodePayloadsAMDX %array
      OpBranch %merge
      %merge = OpLabel
      OpReturn
      OpFunctionEnd
    """
    val memory  = RegionMemory()
    val out     = memory.allocate(40L)
    val payload = memory.allocate(4L)
    writeWords(memory, payload, 0, 42L)
    assertEquals(run(module, "rec", memory, Vec(buffer(out), buffer(payload, range = Some(4L)))), Right(()))
    assertEquals(words(memory, out, 0, 2), Vec(4L, 0L))
  }

  test("every work graph form renders its machine operation") {
    val opcodes = Seq(
      "OpAllocateNodePayloadsAMDX",
      "OpEnqueueNodePayloadsAMDX",
      "OpNodePayloadArrayLengthAMDX",
      "OpIsNodePayloadValidAMDX",
      "OpFinishWritingNodePayloadAMDX"
    )
    for (opcode <- opcodes) {
      val rendered = MachineSemantics.machine(opcode)
      assert(rendered.nonEmpty, s"$opcode has no machine form")
      assert(rendered.forall(_.outcome.isRight), s"$opcode does not render: ${rendered.map(_.outcome)}")
    }
  }

  test("enqueueing past MaxNodeRecursionAMDX faults") {
    val module = spv"""
      $header
      OpEntryPoint GLCompute %rec "rec" %input_rec
      OpExecutionMode %rec LocalSize 1 1 1
      OpExecutionModeId %rec IsApiEntryAMDX %uint_1
      OpExecutionModeId %rec ShaderIndexAMDX %uint_0
      OpExecutionModeId %rec MaxNodeRecursionAMDX %uint_0
      OpDecorateId %payload_array NodeMaxPayloadsAMDX %uint_1
      OpDecorateId %payload_array PayloadNodeNameAMDX %rec_name
      OpDecorateId %payload_array PayloadNodeArraySizeAMDX %uint_1
      %rec_name = OpConstantStringAMDX "rec"
      $types
      %input_rec = OpVariable %ptr_payload_array NodePayloadAMDX
      %rec = OpFunction %void None %voidfn
      %rec_entry = OpLabel
      %array = OpAllocateNodePayloadsAMDX %ptr_payload_array %uint_4 %uint_1 %uint_0
      OpEnqueueNodePayloadsAMDX %array
      OpReturn
      OpFunctionEnd
    """
    val memory  = RegionMemory()
    val payload = memory.allocate(4L)
    assertEquals(run(module, "rec", memory, Vec(buffer(payload, range = Some(4L)))).isLeft, true)
  }
}
