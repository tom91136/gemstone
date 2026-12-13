package net.kurobako.gemstone.isa.spirv

import fixtures.*
import net.kurobako.gemstone.binary.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*
import net.kurobako.gemstone.vm.*

/** Declarations and barriers from extensions no toolchain at hand emits for ordinary sources, hand-assembled from their
  * specifications: SPV_KHR_constant_data, SPV_EXT_replicated_composites, SPV_INTEL_long_composites,
  * SPV_EXT_long_vector, OpTypeOpaque, SPV_INTEL_unstructured_loop_controls, named barriers and SPV_EXT_split_barrier.
  */
class ExtensionDeclarationSuite extends Suite {
  private def kernel(capabilities: String, declarations: String, body: String, count: Int): Vec[Long] = {
    val declared = capabilities.linesIterator.toVector.filter(_.nonEmpty)
    val module   = spv"""
      ${openCLWith(
        declared.filter(_.startsWith("OpCapability")).mkString("\n"),
        declared.filter(_.startsWith("OpExtension")).mkString("\n")
      )}
      OpEntryPoint Kernel %main "main"
      %void = OpTypeVoid
      %uint = OpTypeInt 32 0
      %uchar = OpTypeInt 8 0
      %ulong = OpTypeInt 64 0
      %uint_ptr = OpTypePointer CrossWorkgroup %uint
      %fn = OpTypeFunction %void %uint_ptr
      ${Vec.tabulate(count)(index => s"%ulong_$index = OpConstant %ulong $index").mkString("\n")}
      $declarations
      %main = OpFunction %void None %fn
      %out = OpFunctionParameter %uint_ptr
      %entry = OpLabel
      $body
      OpReturn
      OpFunctionEnd
    """
    val memory = RegionMemory()
    val out    = memory.allocate((count * 4L).unsafe[Long > 0])
    assertEquals(run(module, "main", memory, Vec(buffer(out))), Right(()))
    words(memory, out, 0, count)
  }

  private def store(index: Int, value: String): String =
    s"""%slot_$index = OpInBoundsPtrAccessChain %uint_ptr %out %ulong_$index
       |OpStore %slot_$index $value""".stripMargin

  test("OpConstantDataKHR packs narrow elements lowest first, and replicated composites repeat one constituent") {
    val values = kernel(
      """OpCapability ConstantDataKHR
        |OpCapability ReplicatedCompositesEXT
        |OpExtension "SPV_KHR_constant_data"
        |OpExtension "SPV_EXT_replicated_composites"""".stripMargin,
      """%uint_5 = OpConstant %uint 5
        |%uint_3 = OpConstant %uint 3
        |%text_type = OpTypeArray %uchar %uint_5
        |%text = OpConstantDataKHR %text_type 0x6c6c6548 0x0000006f
        |%v3uint = OpTypeVector %uint 3
        |%pair = OpTypeArray %v3uint %uint_3
        |%seven = OpConstant %uint 7
        |%sevens = OpConstantCompositeReplicateEXT %v3uint %seven
        |%rows = OpConstantCompositeReplicateEXT %pair %sevens
        |%spec = OpSpecConstantCompositeReplicateEXT %v3uint %uint_3""".stripMargin,
      Vec(
        "%first = OpCompositeExtract %uchar %text 0",
        "%first_word = OpUConvert %uint %first",
        store(0, "%first_word"),
        "%last = OpCompositeExtract %uchar %text 4",
        "%last_word = OpUConvert %uint %last",
        store(1, "%last_word"),
        "%row = OpCompositeExtract %uint %rows 2 1",
        store(2, "%row"),
        "%runtime = OpCompositeConstructReplicateEXT %pair %spec",
        "%element = OpCompositeExtract %uint %runtime 1 2",
        store(3, "%element")
      ).mkString("\n"),
      4
    )
    assertEquals(values, Vec(0x48L, 0x6fL, 7L, 3L))
  }

  test("SPV_INTEL_long_composites continuations extend the type, constant and construction they follow") {
    val values = kernel(
      """OpCapability LongCompositesINTEL
        |OpExtension "SPV_INTEL_long_composites"""".stripMargin,
      """%wide = OpTypeStruct %uint %uint
        |OpTypeStructContinuedINTEL %uint
        |OpTypeStructContinuedINTEL %uint
        |%one = OpConstant %uint 1
        |%two = OpConstant %uint 2
        |%three = OpConstant %uint 3
        |%four = OpConstant %uint 4
        |%value = OpConstantComposite %wide %one %two
        |OpConstantCompositeContinuedINTEL %three
        |OpConstantCompositeContinuedINTEL %four""".stripMargin,
      Vec(
        "%fourth = OpCompositeExtract %uint %value 3",
        store(0, "%fourth"),
        "%built = OpCompositeConstruct %wide %four %three",
        "OpCompositeConstructContinuedINTEL %two %one",
        "%built_fourth = OpCompositeExtract %uint %built 3",
        store(1, "%built_fourth")
      ).mkString("\n"),
      2
    )
    assertEquals(values, Vec(4L, 1L))
  }

  test("OpTypeVectorIdEXT sizes a vector by a constant, and OpTypeOpaque declares a pointee without members") {
    val values = kernel(
      """OpCapability LongVectorEXT
        |OpExtension "SPV_EXT_long_vector"""".stripMargin,
      """%uint_5 = OpConstant %uint 5
        |%v5uint = OpTypeVectorIdEXT %uint %uint_5
        |%opaque = OpTypeOpaque "struct.Foo"
        |%opaque_ptr = OpTypePointer CrossWorkgroup %opaque
        |%null = OpConstantNull %opaque_ptr
        |%bool = OpTypeBool
        |%nine = OpConstant %uint 9
        |%ten = OpConstant %uint 10""".stripMargin,
      Vec(
        "%vector = OpCompositeConstruct %v5uint %nine %nine %nine %nine %ten",
        "%doubled = OpIAdd %v5uint %vector %vector",
        "%fifth = OpCompositeExtract %uint %doubled 4",
        store(0, "%fifth"),
        "%cast = OpBitcast %opaque_ptr %out",
        "%null_equal = OpPtrEqual %bool %cast %null",
        "%flag = OpSelect %uint %null_equal %nine %ten",
        store(1, "%flag")
      ).mkString("\n"),
      2
    )
    assertEquals(values, Vec(20L, 10L))
  }

  test("OpFreezeKHR fixes poison at the zero the VM gives it, and OpBitcastExtractEXT reads a bit field") {
    val values = kernel(
      """OpCapability PoisonFreezeKHR
        |OpCapability BitcastExtractEXT
        |OpExtension "SPV_KHR_poison_freeze"
        |OpExtension "SPV_EXT_ocp_microscaling_types"""".stripMargin,
      """%poison = OpPoisonKHR %uint
        |%ushort = OpTypeInt 16 0
        |%v2uint = OpTypeVector %uint 2
        |%v2uchar = OpTypeVector %uchar 2
        |%word = OpConstant %uint 0x12345678
        |%other = OpConstant %uint 0xfedcba98
        |%words = OpConstantComposite %v2uint %word %other
        |%twelve = OpConstant %uint 12
        |%forty = OpConstant %uint 40""".stripMargin,
      Vec(
        "%frozen = OpFreezeKHR %uint %poison",
        store(0, "%frozen"),
        "%again = OpFreezeKHR %uint %word",
        store(1, "%again"),
        "%field = OpBitcastExtractEXT %ushort %word %twelve",
        "%field_word = OpUConvert %uint %field",
        store(2, "%field_word"),
        "%fields = OpBitcastExtractEXT %v2uchar %words %twelve",
        "%second = OpCompositeExtract %uchar %fields 1",
        "%second_word = OpUConvert %uint %second",
        store(3, "%second_word"),
        "%outside = OpBitcastExtractEXT %ushort %word %forty",
        "%outside_word = OpUConvert %uint %outside",
        store(4, "%outside_word")
      ).mkString("\n"),
      5
    )
    assertEquals(values, Vec(0L, 0x12345678L, 0x2345L, 0xcbL, 0L))
  }

  test("OpAbortKHR ends the launch with its message") {
    val module = spv"""
      ${openCLWith("OpCapability AbortKHR", "OpExtension \"SPV_KHR_abort\"")}
      OpEntryPoint Kernel %main "main"
      %void = OpTypeVoid
      %uint = OpTypeInt 32 0
      %fn = OpTypeFunction %void
      %code = OpConstant %uint 0xdead
      %main = OpFunction %void None %fn
      %entry = OpLabel
      OpAbortKHR %uint %code
      OpFunctionEnd
    """
    val result = run(module, "main", RegionMemory())
    assert(
      result.left.exists(_.message.raw.contains("OpAbortKHR terminated the invocation with message [dead]")),
      result
    )
  }

  test("OpLoopControlINTEL hints its loop without changing it") {
    val values = kernel(
      """OpCapability UnstructuredLoopControlsINTEL
        |OpExtension "SPV_INTEL_unstructured_loop_controls"""".stripMargin,
      """%bool = OpTypeBool
        |%zero = OpConstant %uint 0
        |%one = OpConstant %uint 1
        |%four = OpConstant %uint 4""".stripMargin,
      Vec(
        "OpBranch %header",
        "%header = OpLabel",
        "%i = OpPhi %uint %zero %entry %next %header",
        "%next = OpIAdd %uint %i %one",
        "%more = OpULessThan %bool %next %four",
        "OpLoopControlINTEL 4 2",
        "OpBranchConditional %more %header %exit",
        "%exit = OpLabel",
        store(0, "%next")
      ).mkString("\n"),
      1
    )
    assertEquals(values, Vec(4L))
  }

  /** Each of eight invocations in two four-lane subgroups writes its id to workgroup memory, synchronises through
    * `barrier`, then reads its neighbour's.
    */
  private def exchange(capabilities: String, declarations: String, barrier: String): Vec[Long] = {
    val declared = capabilities.linesIterator.toVector.filter(_.nonEmpty)
    val module   = spv"""
      ${openCLWith(
        declared.filter(_.startsWith("OpCapability")).mkString("\n") + "\nOpCapability SubgroupDispatch",
        declared.filter(_.startsWith("OpExtension")).mkString("\n")
      )}
      OpEntryPoint Kernel %main "main" %lid
      OpExecutionMode %main SubgroupSize 4
      OpDecorate %lid BuiltIn LocalInvocationIndex
      %void = OpTypeVoid
      %uint = OpTypeInt 32 0
      %ulong = OpTypeInt 64 0
      %uint_8 = OpConstant %uint 8
      %one = OpConstant %uint 1
      %seven = OpConstant %uint 7
      %workgroup = OpConstant %uint 2
      %subgroups = OpConstant %uint 2
      %acquire_release = OpConstant %uint 0x108
      %release = OpConstant %uint 0x104
      %acquire = OpConstant %uint 0x102
      %shared_type = OpTypeArray %uint %uint_8
      %shared_ptr = OpTypePointer Workgroup %shared_type
      %local_uint_ptr = OpTypePointer Workgroup %uint
      %uint_ptr = OpTypePointer CrossWorkgroup %uint
      %lid_ptr = OpTypePointer Input %uint
      %lid = OpVariable %lid_ptr Input
      %shared = OpVariable %shared_ptr Workgroup
      $declarations
      %fn = OpTypeFunction %void %uint_ptr
      %main = OpFunction %void None %fn
      %out = OpFunctionParameter %uint_ptr
      %entry = OpLabel
      %index = OpLoad %uint %lid
      %mine = OpInBoundsAccessChain %local_uint_ptr %shared %index
      OpStore %mine %index
      $barrier
      %next = OpIAdd %uint %index %one
      %wrapped = OpBitwiseAnd %uint %next %seven
      %theirs = OpInBoundsAccessChain %local_uint_ptr %shared %wrapped
      %read = OpLoad %uint %theirs
      %slot = OpInBoundsPtrAccessChain %uint_ptr %out %index
      OpStore %slot %read
      OpReturn
      OpFunctionEnd
    """
    val memory = RegionMemory()
    val out    = memory.allocate(32L)
    assertEquals(run(module, "main", memory, Vec(buffer(out)), local = testDimensions(8)), Right(()))
    words(memory, out, offset = 0, count = 8)
  }

  test("a named barrier over every subgroup of the workgroup synchronises it") {
    assertEquals(
      exchange(
        "OpCapability NamedBarrier",
        "%named_type = OpTypeNamedBarrier",
        """%named = OpNamedBarrierInitialize %named_type %subgroups
          |OpMemoryNamedBarrier %named %workgroup %acquire_release""".stripMargin
      ),
      Vec.tabulate(8)(index => ((index + 1) % 8).toLong)
    )
  }

  test("a split barrier's wait synchronises the invocations that arrived") {
    assertEquals(
      exchange(
        """OpCapability SplitBarrierEXT
          |OpExtension "SPV_EXT_split_barrier"""".stripMargin,
        "",
        """OpControlBarrierArriveEXT %workgroup %workgroup %release
          |OpControlBarrierWaitEXT %workgroup %workgroup %acquire""".stripMargin
      ),
      Vec.tabulate(8)(index => ((index + 1) % 8).toLong)
    )
  }

  test("SPV_INTEL_function_variants selects the variants whose conditions hold for a device in no registry") {
    // the conditions forward-reference specialisation constants, as multi-target modules may
    val module = spv"""
      OpCapability SpecConditionalINTEL
      ${openCLWith(
        """OpCapability FunctionVariantsINTEL
          |OpConditionalCapabilityINTEL %matches_target Int64Atomics""".stripMargin,
        """OpExtension "SPV_INTEL_function_variants"
          |OpConditionalExtensionINTEL %runs_kernels "SPV_KHR_expect_assume"
          |OpExtension "SPV_KHR_ray_tracing"""".stripMargin
      )}
      OpConditionalEntryPointINTEL %matches_target Kernel %targeted "main"
      OpConditionalEntryPointINTEL %runs_kernels Kernel %fallback "main"
      %void = OpTypeVoid
      %bool = OpTypeBool
      %uint = OpTypeInt 32 0
      %uint_ptr = OpTypePointer CrossWorkgroup %uint
      %fn = OpTypeFunction %void %uint_ptr
      %one = OpConstant %uint 1
      %two = OpConstant %uint 2
      %matches_target = OpSpecConstantTargetINTEL %bool 7
      %runs_kernels = OpSpecConstantCapabilitiesINTEL %bool Kernel Addresses
      %traces_rays = OpSpecConstantCapabilitiesINTEL %bool Kernel RayTracingKHR
      %targeted = OpFunction %void None %fn
      %targeted_out = OpFunctionParameter %uint_ptr
      %targeted_entry = OpLabel
      OpStore %targeted_out %one
      OpReturn
      OpFunctionEnd
      %fallback = OpFunction %void None %fn
      %out = OpFunctionParameter %uint_ptr
      %entry = OpLabel
      %chosen = OpConditionalCopyObjectINTEL %uint %matches_target %one %traces_rays %one %runs_kernels %two
      OpStore %out %chosen
      OpReturn
      OpFunctionEnd
    """
    val memory = RegionMemory()
    val out    = memory.allocate(4L)
    assertEquals(run(module, "main", memory, Vec(buffer(out))), Right(()))
    assertEquals(words(memory, out, offset = 0, count = 1), Vec(2L))
  }

  test("a conditional copy selects the operand of the first condition that holds at run time") {
    val module = spv"""
      ${openCLWith(
        "OpCapability SpecConditionalINTEL\nOpCapability FunctionVariantsINTEL",
        "OpExtension \"SPV_INTEL_function_variants\""
      )}
      OpEntryPoint Kernel %kernel "main"
      %void = OpTypeVoid
      %bool = OpTypeBool
      %uint = OpTypeInt 32 0
      %uint_ptr = OpTypePointer CrossWorkgroup %uint
      %fn = OpTypeFunction %void %uint_ptr
      %zero = OpConstant %uint 0
      %one = OpConstant %uint 1
      %two = OpConstant %uint 2
      %kernel = OpFunction %void None %fn
      %out = OpFunctionParameter %uint_ptr
      %entry = OpLabel
      OpStore %out %one
      %value = OpLoad %uint %out
      %is_zero = OpIEqual %bool %value %zero
      %is_one = OpIEqual %bool %value %one
      %chosen = OpConditionalCopyObjectINTEL %uint %is_zero %zero %is_one %two
      OpStore %out %chosen
      OpReturn
      OpFunctionEnd
    """
    val memory = RegionMemory()
    val out    = memory.allocate(4L)
    assertEquals(run(module, "main", memory, Vec(buffer(out))), Right(()))
    assertEquals(words(memory, out, offset = 0, count = 1), Vec(2L))
  }

  test("a conditional copy faults when no condition holds at run time") {
    val module = spv"""
      ${openCLWith(
        "OpCapability SpecConditionalINTEL\nOpCapability FunctionVariantsINTEL",
        "OpExtension \"SPV_INTEL_function_variants\""
      )}
      OpEntryPoint Kernel %kernel "main"
      %void = OpTypeVoid
      %bool = OpTypeBool
      %uint = OpTypeInt 32 0
      %uint_ptr = OpTypePointer CrossWorkgroup %uint
      %fn = OpTypeFunction %void %uint_ptr
      %zero = OpConstant %uint 0
      %one = OpConstant %uint 1
      %two = OpConstant %uint 2
      %kernel = OpFunction %void None %fn
      %out = OpFunctionParameter %uint_ptr
      %entry = OpLabel
      OpStore %out %one
      %value = OpLoad %uint %out
      %is_zero = OpIEqual %bool %value %zero
      %is_two = OpIEqual %bool %value %two
      %chosen = OpConditionalCopyObjectINTEL %uint %is_zero %zero %is_two %two
      OpStore %out %chosen
      OpReturn
      OpFunctionEnd
    """
    val memory = RegionMemory()
    val out    = memory.allocate(4L)
    assert(run(module, "main", memory, Vec(buffer(out))).isLeft)
  }

  test("pipe storage holds a program-scope pipe that persists across the launches of its program") {
    val module = spv"""
      OpCapability Pipes
      OpCapability PipeStorage
      OpCapability GenericPointer
      $openCL
      OpEntryPoint Kernel %produce "produce"
      OpEntryPoint Kernel %consume "consume"
      OpName %storage "storage"
      %void = OpTypeVoid
      %uint = OpTypeInt 32 0
      %storage_type = OpTypePipeStorage
      %pipe_type = OpTypePipe ReadWrite
      %uint_ptr = OpTypePointer CrossWorkgroup %uint
      %private_ptr = OpTypePointer Function %uint
      %generic_ptr = OpTypePointer Generic %uint
      %fn = OpTypeFunction %void %uint_ptr
      %uint_4 = OpConstant %uint 4
      %uint_41 = OpConstant %uint 41
      %uint_42 = OpConstant %uint 42
      %storage = OpConstantPipeStorage %storage_type 4 4 3
      %produce = OpFunction %void None %fn
      %status = OpFunctionParameter %uint_ptr
      %produce_entry = OpLabel
      %packet = OpVariable %private_ptr Function
      %packet_generic = OpPtrCastToGeneric %generic_ptr %packet
      %pipe = OpCreatePipeFromPipeStorage %pipe_type %storage
      OpStore %packet %uint_41
      %first = OpWritePipe %uint %pipe %packet_generic %uint_4 %uint_4
      OpStore %packet %uint_42
      %second = OpWritePipe %uint %pipe %packet_generic %uint_4 %uint_4
      %count = OpGetNumPipePackets %uint %pipe %uint_4 %uint_4
      OpStore %status %count
      OpReturn
      OpFunctionEnd
      %consume = OpFunction %void None %fn
      %out = OpFunctionParameter %uint_ptr
      %consume_entry = OpLabel
      %received = OpVariable %private_ptr Function
      %received_generic = OpPtrCastToGeneric %generic_ptr %received
      %source = OpCreatePipeFromPipeStorage %pipe_type %storage
      %read = OpReadPipe %uint %source %received_generic %uint_4 %uint_4
      %value = OpLoad %uint %received
      OpStore %out %value
      OpReturn
      OpFunctionEnd
    """
    val memory  = RegionMemory()
    val status  = memory.allocate(4L)
    val out     = memory.allocate(4L)
    val storage = memory.allocate(28L)
    // the driver binds each program-scope global to an allocation of its own, which keeps it across launches
    val result = load(module).flatMap(program =>
      program.bindGlobal("storage", GlobalBinding.validated("storage", storage, 0L, 28L, 28L).value, memory)
        .flatMap(_ => execute(program, task("produce", Vec(buffer(status))), memory))
        .flatMap(_ => execute(program, task("consume", Vec(buffer(out))), memory))
    )
    assertEquals(result, Right(()))
    assertEquals(words(memory, status, offset = 0, count = 1), Vec(2L))
    assertEquals(words(memory, out, offset = 0, count = 1), Vec(41L))
  }

  test("an alias-scope decoration on a SPIR-V 1.1 module runs by default and is rejected in strict mode") {
    val module = spv"""
      ; Version: 1.1
      ${openCLWith(
        "OpCapability MemoryAccessAliasingINTEL",
        "OpExtension \"SPV_INTEL_memory_access_aliasing\""
      )}
      OpEntryPoint Kernel %main "main"
      %domain = OpAliasDomainDeclINTEL
      %scope = OpAliasScopeDeclINTEL %domain
      %list = OpAliasScopeListDeclINTEL %scope
      OpDecorateId %out AliasScopeINTEL %list
      %uint = OpTypeInt 32 0
      %uint_ptr = OpTypePointer CrossWorkgroup %uint
      %fn = OpTypeFunction %void %uint_ptr
      %main = OpFunction %void None %fn
      %out = OpFunctionParameter %uint_ptr
      %entry = OpLabel
      OpReturn
      OpFunctionEnd
    """
    val memory = RegionMemory()
    val out    = memory.allocate(4L)
    assert(load(module, strict = true).isLeft)
    assertEquals(run(module, "main", memory, Vec(buffer(out))), Right(()))
  }

  test("a 128-bit integer moves its two words through bitcasts and a composite extract") {
    val module = spv"""
      ${openCLWith(
        capabilities = "OpCapability ArbitraryPrecisionIntegersALTERA",
        extensions = "OpExtension \"SPV_INTEL_arbitrary_precision_integers\""
      )}
      OpEntryPoint Kernel %main "main"
      %double = OpTypeFloat 64
      %v4double = OpTypeVector %double 4
      %v2double = OpTypeVector %double 2
      %u128 = OpTypeInt 128 0
      %v2u128 = OpTypeVector %u128 2
      %v2double_ptr = OpTypePointer CrossWorkgroup %v2double
      %fn = OpTypeFunction %void %v2double_ptr
      %a = OpConstant %double 1.5
      %b = OpConstant %double 2.5
      %c = OpConstant %double 3.5
      %d = OpConstant %double 4.5
      %v4 = OpConstantComposite %v4double %a %b %c %d
      %main = OpFunction %void None %fn
      %out = OpFunctionParameter %v2double_ptr
      %entry = OpLabel
      %pair = OpBitcast %v2u128 %v4
      %high = OpCompositeExtract %u128 %pair 1
      %v2 = OpBitcast %v2double %high
      OpStore %out %v2
      OpReturn
      OpFunctionEnd
    """
    val memory = RegionMemory()
    val out    = memory.allocate(16L)
    assertEquals(run(module, "main", memory, Vec(buffer(out))), Right(()))
    assertEquals(
      Seq(LittleEndian.decode(memory.bytes(out), 0, 8), LittleEndian.decode(memory.bytes(out), 8, 8)),
      Seq(floatingBits(3.5, 64), floatingBits(4.5, 64))
    )
  }

  test("a dynamic vector extract of a 128-bit component is refused") {
    val module = spv"""
      ${openCLWith(
        capabilities = "OpCapability ArbitraryPrecisionIntegersALTERA",
        extensions = "OpExtension \"SPV_INTEL_arbitrary_precision_integers\""
      )}
      OpEntryPoint Kernel %main "main"
      %double = OpTypeFloat 64
      %v4double = OpTypeVector %double 4
      %uint = OpTypeInt 32 0
      %u128 = OpTypeInt 128 0
      %v2u128 = OpTypeVector %u128 2
      %fn = OpTypeFunction %void
      %one = OpConstant %uint 1
      %a = OpConstant %double 1.5
      %b = OpConstant %double 2.5
      %c = OpConstant %double 3.5
      %d = OpConstant %double 4.5
      %v4 = OpConstantComposite %v4double %a %b %c %d
      %main = OpFunction %void None %fn
      %entry = OpLabel
      %pair = OpBitcast %v2u128 %v4
      %word = OpVectorExtractDynamic %u128 %pair %one
      OpReturn
      OpFunctionEnd
    """
    run(module, "main", RegionMemory()) match {
      case Left(Fault.Unsupported(message)) => assert(message.contains("OpVectorExtractDynamic"), message)
      case other                            => fail(s"expected an unsupported dynamic extract, found $other")
    }
  }

  private def wideKernel(operation: String, declarations: String = ""): String =
    s"""
      ${openCLWith(
        capabilities = "OpCapability ArbitraryPrecisionIntegersALTERA",
        extensions = "OpExtension \"SPV_INTEL_arbitrary_precision_integers\""
      )}
      OpEntryPoint Kernel %main "main"
      %void = OpTypeVoid
      %bool = OpTypeBool
      %double = OpTypeFloat 64
      %uint = OpTypeInt 32 0
      %ulong = OpTypeInt 64 0
      %u128 = OpTypeInt 128 0
      %ptr = OpTypePointer CrossWorkgroup %u128
      %uint_ptr = OpTypePointer CrossWorkgroup %uint
      %fn = OpTypeFunction %void %ptr %ptr %uint_ptr %ptr
      %true = OpConstantTrue %bool
      %one = OpConstant %uint 1
      %zero = OpConstant %uint 0
      %one64 = OpConstant %ulong 1
      $declarations
      %main = OpFunction %void None %fn
      %in = OpFunctionParameter %ptr
      %in2 = OpFunctionParameter %ptr
      %flag = OpFunctionParameter %uint_ptr
      %out = OpFunctionParameter %ptr
      %entry = OpLabel
      %a = OpLoad %u128 %in
      %b = OpLoad %u128 %in2
      %f = OpLoad %uint %flag
      %cond = OpIEqual %bool %f %zero
      $operation
      OpReturn
      OpFunctionEnd
    """

  test("only lane-moving operations accept a 128-bit integer") {
    case class Row(
        name: String,
        operation: String,
        flag: Int = 0,
        expected: Option[Seq[Long]] = None,
        declarations: String = ""
    )
    val first  = Seq(0x1111111111111111L, 0x2222222222222222L)
    val second = Seq(0x1111111111111111L, 0x3333333333333333L)
    val cases  = Seq(
      Row("OpIAdd", "%r = OpIAdd %u128 %a %b"),
      Row("OpISub", "%r = OpISub %u128 %a %b"),
      Row("OpIMul", "%r = OpIMul %u128 %a %b"),
      Row("OpUDiv", "%r = OpUDiv %u128 %a %b"),
      Row("OpShiftLeftLogical", "%r = OpShiftLeftLogical %u128 %a %b"),
      Row("OpShiftRightLogical", "%r = OpShiftRightLogical %u128 %a %b"),
      Row("OpSNegate", "%r = OpSNegate %u128 %a"),
      Row("OpBitwiseAnd", "%r = OpBitwiseAnd %u128 %a %b"),
      Row("OpNot", "%r = OpNot %u128 %a"),
      Row("OpBitCount", "%r = OpBitCount %u128 %a"),
      Row("OpUConvertTo64", "%r = OpUConvert %ulong %a"),
      Row("OpUConvertFrom64", "%r = OpUConvert %u128 %one64"),
      Row("OpConvertUToF", "%r = OpConvertUToF %double %a"),
      Row("OpIEqual", "%r = OpIEqual %bool %a %b"),
      Row("OpULessThan", "%r = OpULessThan %bool %a %b"),
      Row("OpAtomicIAdd", "%r = OpAtomicIAdd %u128 %in %one %zero %a"),
      Row("OpSelectTrue", "%r = OpSelect %u128 %cond %a %b\nOpStore %out %r", expected = Some(first)),
      Row("OpSelectFalse", "%r = OpSelect %u128 %cond %a %b\nOpStore %out %r", flag = 1, expected = Some(second)),
      Row(
        "OpPhiFromLeft",
        """OpSelectionMerge %join None
          |OpBranchConditional %cond %left %right
          |%left = OpLabel
          |OpBranch %join
          |%right = OpLabel
          |OpBranch %join
          |%join = OpLabel
          |%r = OpPhi %u128 %a %left %b %right
          |OpStore %out %r""".stripMargin,
        expected = Some(first)
      ),
      Row(
        "OpPhiFromRight",
        """OpSelectionMerge %join None
          |OpBranchConditional %cond %left %right
          |%left = OpLabel
          |OpBranch %join
          |%right = OpLabel
          |OpBranch %join
          |%join = OpLabel
          |%r = OpPhi %u128 %a %left %b %right
          |OpStore %out %r""".stripMargin,
        flag = 1,
        expected = Some(second)
      ),
      Row(
        "OpSelectTwoLaneCondition",
        "%r = OpSelect %u128 %cond2 %a %b",
        declarations =
          """%false = OpConstantFalse %bool
            |%v2bool = OpTypeVector %bool 2
            |%cond2 = OpConstantComposite %v2bool %true %false""".stripMargin
      ),
      Row(
        "OpSelectFourLaneCondition",
        "%pair = OpBitcast %v2u128 %v4\n%r = OpSelect %v2u128 %cond4 %pair %pair",
        declarations =
          """%false = OpConstantFalse %bool
            |%v4bool = OpTypeVector %bool 4
            |%cond4 = OpConstantComposite %v4bool %true %false %true %false
            |%v2u128 = OpTypeVector %u128 2
            |%v4double = OpTypeVector %double 4
            |%d0 = OpConstant %double 0.0
            |%d1 = OpConstant %double 1.0
            |%d2 = OpConstant %double 2.0
            |%d3 = OpConstant %double 3.0
            |%v4 = OpConstantComposite %v4double %d0 %d1 %d2 %d3""".stripMargin
      ),
      Row("OpLoadOpStore", "OpStore %out %a", expected = Some(first))
    )
    for (row <- cases) {
      val memory = RegionMemory()
      val in     = memory.allocate(16L)
      val in2    = memory.allocate(16L)
      val flag   = memory.allocate(4L)
      val out    = memory.allocate(16L)
      Seq(first, second).zip(Seq(in, in2)).foreach { (words, region) =>
        LittleEndian.write(words(0), memory.array(region), 0, 8)
        LittleEndian.write(words(1), memory.array(region), 8, 8)
      }
      LittleEndian.write(row.flag.toLong, memory.array(flag), 0, 4)
      run(
        assemble(wideKernel(row.operation, row.declarations)),
        "main",
        memory,
        Vec(buffer(in), buffer(in2), buffer(flag), buffer(out))
      ) match {
        case Right(()) if row.expected.nonEmpty =>
          assertEquals(
            Seq(LittleEndian.decode(memory.bytes(out), 0, 8), LittleEndian.decode(memory.bytes(out), 8, 8)),
            row.expected.get,
            row.name
          )
        case Right(()) =>
          fail(s"${row.name} produced a value instead of refusing a 128-bit integer")
        case Left(Fault.Unsupported(message)) =>
          assert(row.expected.isEmpty, s"${row.name} refused: $message")
        case other => fail(s"${row.name}: $other")
      }
    }
  }
}
