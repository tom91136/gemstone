package net.kurobako.gemstone.isa.spirv

import fixtures.*
import net.kurobako.gemstone.binary.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*
import net.kurobako.gemstone.vm.*

/** Results the SPIR-V specification leaves undefined: the compatible default warns once and gives a fixed value, strict
  * mode faults.
  */
class UndefinedResultsSuite extends Suite {

  private final case class Outcome(result: Either[Fault, Unit], warnings: Vector[String])

  private def launch(
      module: Module,
      entry: NonEmpty[String],
      memory: AddressSpace,
      arguments: Vec[KernelTask.Argument],
      local: Int > 0,
      strict: Boolean
  ): Outcome = {
    val events = Vector.newBuilder[String]
    val result = execute(
      load(module, strict = strict).value,
      task(entry, arguments, local = testDimensions(local)),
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

  private def conversionModule(body: String): Module = spv"""
    OpCapability Shader
    $openCL
    OpEntryPoint Kernel %main "convert"
    OpExecutionMode %main LocalSize 4 1 1
    %void = OpTypeVoid
    %uint = OpTypeInt 32 0
    %uchar = OpTypeInt 8 0
    %float = OpTypeFloat 32
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %float_ptr = OpTypePointer CrossWorkgroup %float
    %fn = OpTypeFunction %void %uint_ptr %float_ptr
    %main = OpFunction %void None %fn
    %out = OpFunctionParameter %uint_ptr
    %in = OpFunctionParameter %float_ptr
    %entry = OpLabel
    %value = OpLoad %float %in
    $body
    OpReturn
    OpFunctionEnd
  """

  private def convertToUnsigned(width: Int): Module = conversionModule(s"""
    %converted = OpConvertFToU %${if (width == 8) "uchar" else "uint"} %value
    %wide = OpUConvert %uint %converted
    OpStore %out %wide
  """)

  private def convertToSigned: Module = conversionModule("""
    %converted = OpConvertFToS %uint %value
    OpStore %out %converted
  """)

  private def input(memory: RegionMemory, value: Float): (AllocationId, AllocationId) = {
    memory.trackWrites()
    val out = memory.allocate(4L)
    val in  = memory.allocate(4L)
    memory.writeValue(in, 0L, IEEE754.floatToBinary32(value).toLong, 4).value
    (out, in)
  }

  private def stored(memory: RegionMemory, out: AllocationId): Long =
    LittleEndian.decode(memory.bytes(out), 0, 4)

  private def conversionArguments(out: AllocationId, in: AllocationId): Vec[KernelTask.Argument] =
    Vec(buffer(out, 0L, Some(4L)), buffer(in, 0L, Some(4L)))

  test("an out-of-range unsigned conversion warns once and gives the value measured on real devices") {
    val memory    = RegionMemory()
    val (out, in) = input(memory, Float.NaN)
    val outcome   = launch(convertToUnsigned(8), "convert", memory, conversionArguments(out, in), 4, strict = false)
    assertEquals(outcome.result, Right(()))
    assertEquals(stored(memory, out), 0L)
    assertEquals(outcome.warnings.size, 1)
    assert(outcome.warnings.head.contains("kernel 'convert'"), outcome.warnings.head)
    assert(outcome.warnings.head.contains("OpConvertFToU"), outcome.warnings.head)
  }

  test("a finite out-of-range unsigned conversion truncates the saturated value as gfx1036 does") {
    val memory    = RegionMemory()
    val (out, in) = input(memory, 300.0f)
    val outcome   = launch(convertToUnsigned(8), "convert", memory, conversionArguments(out, in), 4, strict = false)
    assertEquals(outcome.result, Right(()))
    assertEquals(stored(memory, out), 44L)
    assertEquals(outcome.warnings.size, 1)
  }

  test("an infinite unsigned conversion saturates at the result width") {
    val memory    = RegionMemory()
    val (out, in) = input(memory, Float.PositiveInfinity)
    val outcome   = launch(convertToUnsigned(32), "convert", memory, conversionArguments(out, in), 4, strict = false)
    assertEquals(outcome.result, Right(()))
    assertEquals(stored(memory, out), 0xffffffffL)
    assertEquals(outcome.warnings.size, 1)
  }

  test("an out-of-range signed conversion warns once and gives the saturated value") {
    val memory    = RegionMemory()
    val (out, in) = input(memory, Float.PositiveInfinity)
    val outcome   = launch(convertToSigned, "convert", memory, conversionArguments(out, in), 4, strict = false)
    assertEquals(outcome.result, Right(()))
    assertEquals(stored(memory, out), Int.MaxValue.toLong)
    assertEquals(outcome.warnings.size, 1)
  }

  test("a conversion with a result warns nothing") {
    val memory    = RegionMemory()
    val (out, in) = input(memory, 3.7f)
    val outcome   = launch(convertToUnsigned(8), "convert", memory, conversionArguments(out, in), 4, strict = false)
    assertEquals(outcome.result, Right(()))
    assertEquals(stored(memory, out), 3L)
    assertEquals(outcome.warnings, Vector.empty)
  }

  for ((label, module) <- Seq("unsigned" -> convertToUnsigned(8), "signed" -> convertToSigned))
    test(s"an out-of-range $label conversion faults in strict mode") {
      val memory    = RegionMemory()
      val (out, in) = input(memory, Float.NaN)
      val outcome   = launch(module, "convert", memory, conversionArguments(out, in), 4, strict = true)
      assert(outcome.result.isLeft, outcome.result.toString)
      assertEquals(outcome.warnings, Vector.empty)
    }

  private def shuffleModule(body: String): Module = spv"""
    OpCapability Shader
    OpCapability GroupNonUniform
    OpCapability GroupNonUniformShuffle
    $openCL
    OpEntryPoint Kernel %main "shuffle" %lid
    OpDecorate %lid BuiltIn LocalInvocationIndex
    %void = OpTypeVoid
    %bool = OpTypeBool
    %uint = OpTypeInt 32 0
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %lid_ptr = OpTypePointer Input %uint
    %lid = OpVariable %lid_ptr Input
    %subgroup = OpConstant %uint 3
    %one = OpConstant %uint 1
    %four = OpConstant %uint 4
    %eight = OpConstant %uint 8
    %twenty = OpConstant %uint 20
    %fn = OpTypeFunction %void %uint_ptr
    %main = OpFunction %void None %fn
    %out = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    %index = OpLoad %uint %lid
    %low = OpULessThan %bool %index %four
    OpSelectionMerge %done None
    OpBranchConditional %low %taken %done
    %taken = OpLabel
    $body
    %slot = OpPtrAccessChain %uint_ptr %out %index
    OpStore %slot %value
    OpBranch %done
    %done = OpLabel
    OpReturn
    OpFunctionEnd
  """

  private def launchShuffle(body: String, strict: Boolean): (Outcome, Seq[Long]) = {
    val memory  = RegionMemory()
    val region  = memory.allocate(32L)
    val outcome = launch(shuffleModule(body), "shuffle", memory, Vec(buffer(region, 0L, Some(32L))), 8, strict)
    (outcome, words(memory, region, 0, 8))
  }

  private def shuffleOf(operand: String): String =
    s"%source = $operand\n%value = OpGroupNonUniformShuffle %uint %subgroup %index %source"

  test("a shuffle of an invocation that left the subgroup keeps the invocation's own value and warns") {
    val (outcome, values) = launchShuffle(shuffleOf("OpIAdd %uint %index %four"), strict = false)
    assertEquals(outcome.result, Right(()))
    assertEquals(values, Seq(0L, 1L, 2L, 3L, 0L, 0L, 0L, 0L))
    assertEquals(outcome.warnings.size, 1)
    assert(outcome.warnings.head.contains("kernel 'shuffle'"), outcome.warnings.head)
    assert(outcome.warnings.head.contains("not active"), outcome.warnings.head)
    assert(outcome.warnings.head.contains("keeps its own value"), outcome.warnings.head)
  }

  test("a shuffle of an invocation beyond the subgroup keeps the invocation's own value and warns") {
    val (outcome, values) = launchShuffle(shuffleOf("OpIAdd %uint %index %eight"), strict = false)
    assertEquals(outcome.result, Right(()))
    assertEquals(values, Seq(0L, 1L, 2L, 3L, 0L, 0L, 0L, 0L))
    assertEquals(outcome.warnings.size, 1)
    assert(outcome.warnings.head.contains("outside the subgroup"), outcome.warnings.head)
    assert(outcome.warnings.head.contains("keeps its own value"), outcome.warnings.head)
  }

  test("a shuffle between invocations that all reach it reads them and warns nothing") {
    val (outcome, values) = launchShuffle(shuffleOf("OpBitwiseXor %uint %index %one"), strict = false)
    assertEquals(outcome.result, Right(()))
    assertEquals(values, Seq(1L, 0L, 3L, 2L, 0L, 0L, 0L, 0L))
    assertEquals(outcome.warnings, Vector.empty)
  }

  test("a broadcast from an invocation that did not take part keeps the invocation's own value and warns") {
    val (outcome, values) = launchShuffle(
      "%value = OpGroupNonUniformBroadcast %uint %subgroup %index %four",
      strict = false
    )
    assertEquals(outcome.result, Right(()))
    assertEquals(values, Seq(0L, 1L, 2L, 3L, 0L, 0L, 0L, 0L))
    assertEquals(outcome.warnings.size, 1)
    assert(outcome.warnings.head.contains("not active"), outcome.warnings.head)
    assert(outcome.warnings.head.contains("keeps its own value"), outcome.warnings.head)
  }

  test("a shuffle of an inactive invocation faults in strict mode") {
    val (outcome, _) = launchShuffle(shuffleOf("OpIAdd %uint %index %four"), strict = true)
    assert(outcome.result.isLeft, outcome.result.toString)
  }

  private def shiftModule(operation: String): Module = spv"""
    OpCapability Shader
    OpCapability SubgroupShuffleINTEL
    ${openCLWith(extensions = "OpExtension \"SPV_INTEL_subgroups\"")}
    OpEntryPoint Kernel %main "shift" %lid
    OpDecorate %lid BuiltIn LocalInvocationIndex
    %void = OpTypeVoid
    %bool = OpTypeBool
    %uint = OpTypeInt 32 0
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %lid_ptr = OpTypePointer Input %uint
    %lid = OpVariable %lid_ptr Input
    %one = OpConstant %uint 1
    %four = OpConstant %uint 4
    %fn = OpTypeFunction %void %uint_ptr
    %main = OpFunction %void None %fn
    %out = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    %index = OpLoad %uint %lid
    %other = OpIAdd %uint %index %one
    %low = OpULessThan %bool %index %four
    OpSelectionMerge %done None
    OpBranchConditional %low %taken %done
    %taken = OpLabel
    $operation
    %slot = OpPtrAccessChain %uint_ptr %out %index
    OpStore %slot %shifted
    OpBranch %done
    %done = OpLabel
    OpReturn
    OpFunctionEnd
  """

  private def launchShift(strict: Boolean): (Outcome, Seq[Long]) = {
    val memory  = RegionMemory()
    val region  = memory.allocate(32L)
    val outcome = launch(
      shiftModule("%shifted = OpSubgroupShuffleUpINTEL %uint %index %other %one"),
      "shift",
      memory,
      Vec(buffer(region, 0L, Some(32L))),
      8,
      strict
    )
    (outcome, words(memory, region, 0, 8))
  }

  test("an Intel shuffle-up of an absent source reads zero and warns") {
    val (outcome, values) = launchShift(strict = false)
    assertEquals(outcome.result, Right(()))
    assertEquals(values, Seq(0L, 1L, 2L, 3L, 0L, 0L, 0L, 0L))
    assertEquals(outcome.warnings.size, 1)
    assert(outcome.warnings.head.contains("kernel 'shift'"), outcome.warnings.head)
    assert(outcome.warnings.head.contains("absent"), outcome.warnings.head)
    assert(outcome.warnings.head.contains("reading zero"), outcome.warnings.head)
  }

  test("an Intel shuffle-up of an absent source faults in strict mode") {
    val (outcome, _) = launchShift(strict = true)
    assert(outcome.result.isLeft, outcome.result.toString)
  }

  private def bitFieldModule: Module = spv"""
    OpCapability Shader
    ${openCLWith("OpCapability BitInstructions", "OpExtension \"SPV_KHR_bit_instructions\"")}
    OpEntryPoint Kernel %main "field"
    OpExecutionMode %main LocalSize 1 1 1
    %void = OpTypeVoid
    %uint = OpTypeInt 32 0
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %fn = OpTypeFunction %void %uint_ptr
    %base = OpConstant %uint 0xffff
    %offset = OpConstant %uint 30
    %count = OpConstant %uint 4
    %main = OpFunction %void None %fn
    %out = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    %field = OpBitFieldUExtract %uint %base %offset %count
    OpStore %out %field
    OpReturn
    OpFunctionEnd
  """

  private def launchBitField(strict: Boolean): (Outcome, Long) = {
    val memory  = RegionMemory()
    val region  = memory.allocate(4L)
    val outcome =
      launch(bitFieldModule, "field", memory, Vec(buffer(region, 0L, Some(4L))), 1, strict)
    (outcome, LittleEndian.decode(memory.bytes(region), 0, 4))
  }

  test("a bit-field outside the component width warns once and uses the defined fallback") {
    val (outcome, value) = launchBitField(strict = false)
    assertEquals(outcome.result, Right(()))
    assertEquals(value, 0L)
    assertEquals(outcome.warnings.size, 1)
    assert(outcome.warnings.head.contains("kernel 'field'"), outcome.warnings.head)
    assert(outcome.warnings.head.contains("bit-field"), outcome.warnings.head)
  }

  test("a bit-field outside the component width faults in strict mode") {
    val (outcome, _) = launchBitField(strict = true)
    assert(outcome.result.isLeft, outcome.result.toString)
  }
}
