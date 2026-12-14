package net.kurobako.gemstone.isa.spirv

import fixtures.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.spirv.asm.Parser
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*

class TaskSequenceSuite extends Suite {
  private val header =
    s"""OpCapability TaskSequenceALTERA
       |OpCapability Int64
       |$openCL""".stripMargin

  private val types =
    """%void = OpTypeVoid
      |%uint = OpTypeInt 32 0
      |%ulong = OpTypeInt 64 0
      |%uint_ptr = OpTypePointer CrossWorkgroup %uint
      |%sequence_t = OpTypeTaskSequenceALTERA
      |%uint_0 = OpConstant %uint 0
      |%uint_1 = OpConstant %uint 1
      |%uint_2 = OpConstant %uint 2
      |%uint_3 = OpConstant %uint 3
      |%uint_10 = OpConstant %uint 10
      |""".stripMargin

  test("async calls run on get, which returns their results oldest first") {
    val module = spv"""
      $header
      OpEntryPoint Kernel %main "main"
      $types
      %main_type = OpTypeFunction %void %uint_ptr
      %task_type = OpTypeFunction %uint %uint_ptr %uint
      %work = OpFunction %uint None %task_type
      %target = OpFunctionParameter %uint_ptr
      %value = OpFunctionParameter %uint
      %worker = OpLabel
      %scaled = OpIMul %uint %value %uint_10
      %slot = OpPtrAccessChain %uint_ptr %target %value
      OpStore %slot %scaled
      OpReturnValue %scaled
      OpFunctionEnd
      %main = OpFunction %void None %main_type
      %out = OpFunctionParameter %uint_ptr
      %entry = OpLabel
      %sequence = OpTaskSequenceCreateALTERA %sequence_t %work 0 0 2 2
      OpTaskSequenceAsyncALTERA %sequence %out %uint_1
      OpTaskSequenceAsyncALTERA %sequence %out %uint_2
      %got_first = OpTaskSequenceGetALTERA %uint %sequence
      %got_second = OpTaskSequenceGetALTERA %uint %sequence
      %slot_first = OpPtrAccessChain %uint_ptr %out %uint_3
      OpStore %slot_first %got_first
      %slot_second = OpPtrAccessChain %uint_ptr %out %uint_1
      OpStore %slot_second %got_second
      OpTaskSequenceReleaseALTERA %sequence
      OpReturn
      OpFunctionEnd
    """
    val memory = RegionMemory()
    val out    = memory.allocate(16L)
    assertEquals(run(module, "main", memory, Vec(buffer(out))), Right(()))
    assertEquals(words(memory, out, offset = 0, count = 4), Vec(0L, 20L, 20L, 10L))
  }

  test("async at capacity runs the oldest thread first") {
    val module = spv"""
      $header
      OpEntryPoint Kernel %main "main"
      $types
      %main_type = OpTypeFunction %void %uint_ptr
      %task_type = OpTypeFunction %uint %uint_ptr %uint
      %work = OpFunction %uint None %task_type
      %target = OpFunctionParameter %uint_ptr
      %value = OpFunctionParameter %uint
      %worker = OpLabel
      %scaled = OpIMul %uint %value %uint_10
      %slot = OpPtrAccessChain %uint_ptr %target %value
      OpStore %slot %scaled
      OpReturnValue %scaled
      OpFunctionEnd
      %main = OpFunction %void None %main_type
      %out = OpFunctionParameter %uint_ptr
      %entry = OpLabel
      %sequence = OpTaskSequenceCreateALTERA %sequence_t %work 0 0 1 1
      OpTaskSequenceAsyncALTERA %sequence %out %uint_1
      OpTaskSequenceAsyncALTERA %sequence %out %uint_2
      %ran_slot = OpPtrAccessChain %uint_ptr %out %uint_1
      %ran = OpLoad %uint %ran_slot
      %ran_out = OpPtrAccessChain %uint_ptr %out %uint_3
      OpStore %ran_out %ran
      %got_first = OpTaskSequenceGetALTERA %uint %sequence
      %got_second = OpTaskSequenceGetALTERA %uint %sequence
      %slot_first = OpPtrAccessChain %uint_ptr %out %uint_1
      OpStore %slot_first %got_first
      %slot_second = OpPtrAccessChain %uint_ptr %out %uint_2
      OpStore %slot_second %got_second
      OpTaskSequenceReleaseALTERA %sequence
      OpReturn
      OpFunctionEnd
    """
    val memory = RegionMemory()
    val out    = memory.allocate(16L)
    assertEquals(run(module, "main", memory, Vec(buffer(out))), Right(()))
    assertEquals(words(memory, out, offset = 0, count = 4), Vec(0L, 10L, 20L, 10L))
  }

  test("a task that gets from its own sequence reports a deadlock") {
    val module = spv"""
      $header
      OpEntryPoint Kernel %main "main"
      $types
      %main_type = OpTypeFunction %void
      %task_type = OpTypeFunction %uint %sequence_t
      %self = OpFunction %uint None %task_type
      %own = OpFunctionParameter %sequence_t
      %worker = OpLabel
      %waiting = OpTaskSequenceGetALTERA %uint %own
      OpReturnValue %waiting
      OpFunctionEnd
      %main = OpFunction %void None %main_type
      %entry = OpLabel
      %sequence = OpTaskSequenceCreateALTERA %sequence_t %self 0 0 1 1
      OpTaskSequenceAsyncALTERA %sequence %sequence
      %got = OpTaskSequenceGetALTERA %uint %sequence
      OpReturn
      OpFunctionEnd
    """
    val memory  = RegionMemory()
    val outcome = run(module, "main", memory)
    assert(outcome.left.exists(_.description.contains("deadlocked")), outcome.toString)
  }

  test("the INTEL names decode to the ALTERA task sequence and blocking pipe instructions") {
    val module = Parser.parse(
      """OpCapability TaskSequenceALTERA
        |OpCapability BlockingPipesALTERA
        |OpCapability Kernel
        |OpCapability Addresses
        |OpCapability Pipes
        |OpCapability Int64
        |OpMemoryModel Physical64 OpenCL
        |%void = OpTypeVoid
        |%uint = OpTypeInt 32 0
        |%uint_0 = OpConstant %uint 0
        |%pipe = OpTypePipe ReadOnly
        |%generic = OpTypePointer Generic %uint
        |%sequence = OpTypeTaskSequenceINTEL
        |%fn = OpTypeFunction %void
        |%main = OpFunction %void None %fn
        |%entry = OpLabel
        |%packet = OpVariable %generic Function
        |OpReadPipeBlockingINTEL %pipe %packet %uint_0 %uint_0
        |OpWritePipeBlockingINTEL %pipe %packet %uint_0 %uint_0
        |%created = OpTaskSequenceCreateINTEL %sequence %main 0 0 0 0
        |OpTaskSequenceAsyncINTEL %created
        |%got = OpTaskSequenceGetINTEL %uint %created
        |OpTaskSequenceReleaseINTEL %created
        |OpReturn
        |OpFunctionEnd
        |""".stripMargin
    ).value
    val opcodes = module.instructions.map(_.opcode.raw).toVector
    assert(opcodes.contains("OpReadPipeBlockingALTERA"), opcodes)
    assert(opcodes.contains("OpWritePipeBlockingALTERA"), opcodes)
    assert(opcodes.contains("OpTaskSequenceCreateALTERA"), opcodes)
    assert(opcodes.contains("OpTaskSequenceAsyncALTERA"), opcodes)
    assert(opcodes.contains("OpTaskSequenceGetALTERA"), opcodes)
    assert(opcodes.contains("OpTaskSequenceReleaseALTERA"), opcodes)
    assert(opcodes.contains("OpTypeTaskSequenceALTERA"), opcodes)
  }
}
