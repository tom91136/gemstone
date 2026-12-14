package net.kurobako.gemstone.isa.spirv

import fixtures.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*
import net.kurobako.gemstone.vm.*

class StrictSuite extends Suite {

  private def reduction(body: String): Module = spv"""
    OpCapability Shader
    OpCapability GroupNonUniformShuffle
    $openCL
    OpEntryPoint Kernel %main "reduce" %builtin
    OpExecutionMode %main LocalSize 64 1 1
    OpDecorate %builtin BuiltIn LocalInvocationId
    %void = OpTypeVoid
    %uint = OpTypeInt 32 0
    %ulong = OpTypeInt 64 0
    %id_vector = OpTypeVector %ulong 3
    %id_vector_ptr = OpTypePointer Input %id_vector
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %shared_ptr = OpTypePointer Workgroup %uint
    %length = OpConstant %uint 64
    %tile_t = OpTypeArray %uint %length
    %tile_ptr = OpTypePointer Workgroup %tile_t
    %fn = OpTypeFunction %void %uint_ptr
    %zero = OpConstant %uint 0
    %workgroup = OpConstant %uint 2
    %semantics = OpConstant %uint 264
    %tile = OpVariable %tile_ptr Workgroup
    %builtin = OpVariable %id_vector_ptr Input
    %main = OpFunction %void None %fn
    %out = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    %ids = OpLoad %id_vector %builtin
    %wide = OpCompositeExtract %ulong %ids 0
    %lane = OpUConvert %uint %wide
    %own = OpAccessChain %shared_ptr %tile %lane
    $body
    OpReturn
    OpFunctionEnd
  """

  private val uninitialised = reduction("""
    %value = OpLoad %uint %own
    OpStore %out %value
  """)

  private val initialised = reduction("""
    OpStore %own %lane
    OpControlBarrier %workgroup %workgroup %semantics
    %value = OpLoad %uint %own
    OpStore %out %value
  """)

  private def run(module: Module, strict: Option[StrictMonitor]): Unit = {
    val memory = RegionMemory()
    val region = memory.allocate(4L)
    assertEquals(
      execute(
        load(module, strict = strict.isDefined).value,
        task("reduce", Vec(buffer(region, 0L, Some(4L))), local = testDimensions(64)),
        memory,
        TaskControl(strict = strict)
      ),
      Right(())
    )
  }

  private def monitor() = StrictMonitor(_ => Right(()))

  test("a load of workgroup memory that nothing stored reports an uninitialised read") {
    val checked = monitor()
    run(uninitialised, Some(checked))
    assert(checked.detected > 0L, "nothing was reported")
    assert(checked.reports.forall(_.kind == StrictMonitor.Kind.Uninitialised), checked.reports.map(_.describe).toString)
  }

  test("a load of workgroup memory that the invocation stored first reports nothing") {
    val checked = monitor()
    run(initialised, Some(checked))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("with strict off the uninitialised kernel runs and no initialisation shadow is allocated") {
    val strictBefore = InitShadow.created
    run(uninitialised, Some(monitor()))
    assert(InitShadow.created > strictBefore, "a strict launch built no shadow on the calling thread")
    val before = InitShadow.created
    run(uninitialised, None)
    assertEquals(InitShadow.created, before)
  }

  private def scalar(globals: String, locals: String, body: String): Module = spv"""
    OpCapability Shader
    OpCapability GroupNonUniformShuffle
    $openCL
    OpEntryPoint Kernel %main "reduce"
    OpExecutionMode %main LocalSize 4 1 1
    %void = OpTypeVoid
    %uint = OpTypeInt 32 0
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %function_ptr = OpTypePointer Function %uint
    %private_ptr = OpTypePointer Private %uint
    %fn = OpTypeFunction %void %uint_ptr
    %zero = OpConstant %uint 0
    %seven = OpConstant %uint 7
    $globals
    %main = OpFunction %void None %fn
    %out = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    $locals
    $body
    OpReturn
    OpFunctionEnd
  """

  private val functionRead = scalar(
    "",
    "%slot = OpVariable %function_ptr Function",
    """
    %value = OpLoad %uint %slot
    OpStore %out %value
  """
  )

  private val functionStored = scalar(
    "",
    "%slot = OpVariable %function_ptr Function",
    """
    OpStore %slot %seven
    %value = OpLoad %uint %slot
    OpStore %out %value
  """
  )

  private val functionInitialised = scalar(
    "",
    "%slot = OpVariable %function_ptr Function %seven",
    """
    %value = OpLoad %uint %slot
    OpStore %out %value
  """
  )

  private val privateRead = scalar(
    "%slot = OpVariable %private_ptr Private",
    "",
    """
    %value = OpLoad %uint %slot
    OpStore %out %value
  """
  )

  private val privateStored = scalar(
    "%slot = OpVariable %private_ptr Private",
    "",
    """
    OpStore %slot %seven
    %value = OpLoad %uint %slot
    OpStore %out %value
  """
  )

  private val privateInitialised = scalar(
    "%slot = OpVariable %private_ptr Private %seven",
    "",
    """
    %value = OpLoad %uint %slot
    OpStore %out %value
  """
  )

  private def runScalar(module: Module, strict: Option[StrictMonitor]): Unit = {
    val memory = RegionMemory()
    val region = memory.allocate(4L)
    assertEquals(
      execute(
        load(module, strict = strict.isDefined).value,
        task("reduce", Vec(buffer(region, 0L, Some(4L))), local = testDimensions(4)),
        memory,
        TaskControl(strict = strict)
      ),
      Right(())
    )
  }

  for ((name, module) <- Seq("function" -> functionRead, "private" -> privateRead))
    test(s"a load of a $name variable that nothing stored reports an uninitialised read") {
      val checked = monitor()
      runScalar(module, Some(checked))
      assert(checked.detected > 0L, "nothing was reported")
      assert(
        checked.reports.forall(_.kind == StrictMonitor.Kind.Uninitialised),
        checked.reports.map(_.describe).toString
      )
    }

  for (
    (name, module) <- Seq(
      "a stored function variable"       -> functionStored,
      "an initialised function variable" -> functionInitialised,
      "a stored private variable"        -> privateStored,
      "an initialised private variable"  -> privateInitialised
    )
  )
    test(s"a load of $name reports nothing") {
      val checked = monitor()
      runScalar(module, Some(checked))
      assertEquals(checked.reports.map(_.describe), Vector.empty)
    }

  test("with strict off the uninitialised variables run and no initialisation shadow is allocated") {
    val strictBefore = InitShadow.created
    runScalar(functionRead, Some(monitor()))
    runScalar(privateRead, Some(monitor()))
    assert(InitShadow.created > strictBefore, "a strict launch built no shadow on the calling thread")
    val before = InitShadow.created
    runScalar(functionRead, None)
    runScalar(privateRead, None)
    assertEquals(InitShadow.created, before)
  }

  private def shuffle(source: String): Module = spv"""
    OpCapability Shader
    OpCapability GroupNonUniformShuffle
    $openCL
    OpEntryPoint Kernel %main "reduce" %lid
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
    %fn = OpTypeFunction %void %uint_ptr
    %main = OpFunction %void None %fn
    %out = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    %index = OpLoad %uint %lid
    %low = OpULessThan %bool %index %four
    OpSelectionMerge %done None
    OpBranchConditional %low %taken %done
    %taken = OpLabel
    $source
    %value = OpGroupNonUniformShuffle %uint %subgroup %index %source
    %slot = OpPtrAccessChain %uint_ptr %out %index
    OpStore %slot %value
    OpBranch %done
    %done = OpLabel
    OpReturn
    OpFunctionEnd
  """

  private def runShuffle(module: Module, strict: Option[StrictMonitor]): Either[Fault, Unit] = {
    val memory = RegionMemory()
    val region = memory.allocate(32L)
    execute(
      load(module, strict = strict.isDefined).value,
      task("reduce", Vec(buffer(region, 0L, Some(32L))), local = testDimensions(8)),
      memory,
      TaskControl(strict = strict)
    )
  }

  // OpGroupNonUniformShuffle: "The resulting value is poison if Invocation Id is not part of the scope restricted
  // tangle, or is greater than or equal to the size of the scope."
  test("a shuffle that reads an invocation which left the subgroup faults in strict mode") {
    val checked = monitor()
    runShuffle(shuffle("%source = OpIAdd %uint %index %four"), Some(checked)) match {
      case Left(Fault.InvalidRequest(message)) =>
        assert(message.contains("not active"), message)
        assert(message.contains("kernel 'reduce'"), message)
      case result => fail(s"expected an inactive-lane fault, found $result")
    }
  }

  test("a shuffle that reads an invocation beyond the size of the subgroup faults in strict mode") {
    val checked = monitor()
    runShuffle(shuffle("%source = OpIAdd %uint %index %eight"), Some(checked)) match {
      case Left(Fault.InvalidRequest(message)) => assert(message.contains("outside the subgroup"), message)
      case result                              => fail(s"expected an out-of-range fault, found $result")
    }
  }

  test("a shuffle between invocations that all reach it reports nothing") {
    val checked = monitor()
    assertEquals(runShuffle(shuffle("%source = OpBitwiseXor %uint %index %one"), Some(checked)), Right(()))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("with strict off a shuffle of an inactive lane runs and reports nothing") {
    assertEquals(runShuffle(shuffle("%source = OpIAdd %uint %index %four"), None), Right(()))
  }

  private def zeroed(initialiser: String): Module = spv"""
    OpCapability Shader
    OpCapability GroupNonUniformShuffle
    $openCL
    OpEntryPoint Kernel %main "reduce" %builtin
    OpExecutionMode %main LocalSize 64 1 1
    OpDecorate %builtin BuiltIn LocalInvocationId
    %void = OpTypeVoid
    %uint = OpTypeInt 32 0
    %ulong = OpTypeInt 64 0
    %id_vector = OpTypeVector %ulong 3
    %id_vector_ptr = OpTypePointer Input %id_vector
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %shared_ptr = OpTypePointer Workgroup %uint
    %length = OpConstant %uint 64
    %tile_t = OpTypeArray %uint %length
    %tile_ptr = OpTypePointer Workgroup %tile_t
    %fn = OpTypeFunction %void %uint_ptr
    %null = OpConstantNull %tile_t
    %tile = OpVariable %tile_ptr Workgroup $initialiser
    %builtin = OpVariable %id_vector_ptr Input
    %main = OpFunction %void None %fn
    %out = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    %ids = OpLoad %id_vector %builtin
    %wide = OpCompositeExtract %ulong %ids 0
    %lane = OpUConvert %uint %wide
    %own = OpAccessChain %shared_ptr %tile %lane
    %value = OpLoad %uint %own
    OpStore %out %value
    OpReturn
    OpFunctionEnd
  """

  // OpVariable: "If Initializer is present, it will be the initial value of the variable's memory content." A
  // Workgroup variable may take an OpConstantNull initialiser with VK_KHR_zero_initialize_workgroup_memory.
  test("a load of a workgroup variable with an initialiser reports nothing") {
    val checked = monitor()
    run(zeroed("%null"), Some(checked))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("a load of a workgroup variable without an initialiser still reports the load") {
    val checked = monitor()
    run(zeroed(""), Some(checked))
    assert(checked.detected > 0L, "nothing was reported")
  }

  private def globalKernel(entry: String, body: String): Module = spv"""
    OpCapability Shader
    OpCapability GroupNonUniformShuffle
    $openCL
    OpEntryPoint Kernel %main $entry
    OpExecutionMode %main LocalSize 1 1 1
    %void = OpTypeVoid
    %uint = OpTypeInt 32 0
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %fn = OpTypeFunction %void %uint_ptr %uint_ptr
    %seven = OpConstant %uint 7
    %device = OpConstant %uint 1
    %none = OpConstant %uint 0
    %main = OpFunction %void None %fn
    %src = OpFunctionParameter %uint_ptr
    %out = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    $body
    OpReturn
    OpFunctionEnd
  """

  private val globalRead = globalKernel(
    "\"gread\"",
    """
    %value = OpLoad %uint %src
    OpStore %out %value
  """
  )

  private val globalAtomic = globalKernel(
    "\"gatomic\"",
    """
    %old = OpAtomicIAdd %uint %src %device %none %seven
    OpStore %out %old
  """
  )

  private val globalExchange = globalKernel(
    "\"gexch\"",
    """
    %old = OpAtomicExchange %uint %src %device %none %seven
    OpStore %out %old
  """
  )

  private val globalAtomicStore = globalKernel(
    "\"gstore\"",
    """
    OpAtomicStore %src %device %none %seven
  """
  )

  private val globalWrite = globalKernel(
    "\"gwrite\"",
    """
    OpStore %src %seven
  """
  )

  private class Buffers {
    val memory: RegionMemory = RegionMemory()
    memory.trackWrites()
    val source: AllocationId = memory.allocate(4L)
    val out: AllocationId    = memory.allocate(4L)

    def launch(module: Module, name: String, strict: Option[StrictMonitor]): Unit =
      assertEquals(
        execute(
          load(module, strict = strict.isDefined).value,
          task(
            name.unsafe[NonEmpty[String]],
            Vec(buffer(source, 0L, Some(4L)), buffer(out, 0L, Some(4L))),
            local = testDimensions(1)
          ),
          memory,
          TaskControl(strict = strict)
        ),
        Right(())
      )
  }

  test("a load of a global allocation that nothing wrote reports the load and the allocation") {
    val buffers = Buffers()
    val checked = monitor()
    buffers.launch(globalRead, "gread", Some(checked))
    assertEquals(checked.reports.map(_.kind), Vector(StrictMonitor.Kind.Uninitialised))
    assert(checked.reports.head.detail.contains(s"allocation ${buffers.source.raw}"), checked.reports.head.detail)
    assertEquals(checked.reports.head.instruction, 25L)
  }

  test("an atomic on a global allocation that nothing wrote reports the atomic") {
    val buffers = Buffers()
    val checked = monitor()
    buffers.launch(globalAtomic, "gatomic", Some(checked))
    assertEquals(
      checked.reports.map(finding => (finding.kind, finding.instruction)),
      Vector((StrictMonitor.Kind.Uninitialised, 25L))
    )
  }

  for (
    (label, module, name) <- Seq(
      ("an exchange", globalExchange, "gexch"),
      ("an atomic store", globalAtomicStore, "gstore")
    )
  )
    test(s"$label on a global allocation that nothing wrote reports nothing and a later load reports nothing") {
      val buffers = Buffers()
      val checked = monitor()
      buffers.launch(module, name, Some(checked))
      assertEquals(checked.reports.map(_.describe), Vector.empty)
      buffers.launch(globalRead, "gread", Some(checked))
      assertEquals(checked.reports.map(_.describe), Vector.empty)
    }

  test("a global allocation filled by a host copy-in reports nothing") {
    val buffers = Buffers()
    val checked = monitor()
    assertEquals(buffers.memory.write(buffers.source, 0L, Vec[Byte](1, 2, 3, 4)), Right(()))
    buffers.launch(globalRead, "gread", Some(checked))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("a global allocation filled by a host scalar write reports nothing") {
    val buffers = Buffers()
    val checked = monitor()
    assertEquals(buffers.memory.writeValue(buffers.source, 0L, 0L, 4), Right(()))
    buffers.launch(globalRead, "gread", Some(checked))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("a global allocation written by an earlier kernel reports nothing in the next") {
    val buffers = Buffers()
    val checked = monitor()
    buffers.launch(globalWrite, "gwrite", Some(checked))
    buffers.launch(globalRead, "gread", Some(checked))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("with strict off a global load builds no global initialisation check") {
    val buffers      = Buffers()
    val strictBefore = GlobalInitCheck.created
    buffers.launch(globalRead, "gread", Some(monitor()))
    assert(GlobalInitCheck.created > strictBefore, "a strict launch built no check on the calling thread")
    val before = GlobalInitCheck.created
    buffers.launch(globalRead, "gread", None)
    assertEquals(GlobalInitCheck.created, before)
  }

  private def promised(body: String): Module = spv"""
    OpCapability Shader
    $openCL
    OpEntryPoint Kernel %main "promise"
    OpExecutionMode %main LocalSize 1 1 1
    %void = OpTypeVoid
    %uint = OpTypeInt 32 0
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %fn = OpTypeFunction %void %uint_ptr %uint_ptr
    %seven = OpConstant %uint 7
    %four = OpConstant %uint 4
    %main = OpFunction %void None %fn
    %src = OpFunctionParameter %uint_ptr
    %out = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    $body
    OpReturn
    OpFunctionEnd
  """

  private def runPromised(module: Module, source: Long >= 0, target: Long >= 0, strict: Option[StrictMonitor]): Unit = {
    val memory = RegionMemory()
    val region = memory.allocate(8L)
    assertEquals(
      execute(
        load(module, strict = strict.isDefined).value,
        task(
          "promise",
          Vec(buffer(region, source, Some(4L)), buffer(region, target, Some(4L))),
          local = testDimensions(1)
        ),
        memory,
        TaskControl(strict = strict)
      ),
      Right(())
    )
  }

  private val alignedLoad = promised("""
    %value = OpLoad %uint %src Aligned 4
    OpStore %out %value
  """)

  private val alignedStore = promised("""
    OpStore %out %seven Aligned 4
  """)

  private val alignedCopy = promised("""
    OpCopyMemory %out %src Aligned 4 Aligned 4
  """)

  private val singleMaskCopy = promised("""
    OpCopyMemory %out %src Aligned 4
  """)

  private val differingMasksCopy = promised("""
    OpCopyMemory %out %src Aligned 4 Aligned 8
  """)

  private val sizedSingleMaskCopy = promised("""
    OpCopyMemorySized %out %src %four Aligned 4
  """)

  test("a load that breaks its Aligned memory operand reports a misaligned access") {
    val checked = monitor()
    runPromised(alignedLoad, 2L, 0L, Some(checked))
    assertEquals(checked.reports.map(_.kind), Vector(StrictMonitor.Kind.Misaligned))
  }

  test("a load that meets its Aligned memory operand reports nothing") {
    val checked = monitor()
    runPromised(alignedLoad, 4L, 0L, Some(checked))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("a store that breaks its Aligned memory operand reports a misaligned access") {
    val checked = monitor()
    runPromised(alignedStore, 0L, 2L, Some(checked))
    assertEquals(checked.reports.map(_.kind), Vector(StrictMonitor.Kind.Misaligned))
  }

  test("a copy checks the Aligned memory operand of each pointer") {
    val checked = monitor()
    runPromised(alignedCopy, 2L, 2L, Some(checked))
    assertEquals(checked.detected, 2L)
    assertEquals(checked.reports.size, 1)
  }

  test("one Aligned mask on a copy applies to the source as well as the target") {
    val checked = monitor()
    runPromised(singleMaskCopy, 2L, 0L, Some(checked))
    assertEquals(checked.detected, 1L)
    assertEquals(checked.reports.map(_.kind), Vector(StrictMonitor.Kind.Misaligned))
  }

  test("one Aligned mask on a sized copy applies to the source as well as the target") {
    val checked = monitor()
    runPromised(sizedSingleMaskCopy, 2L, 0L, Some(checked))
    assertEquals(checked.detected, 1L)
    assertEquals(checked.reports.map(_.kind), Vector(StrictMonitor.Kind.Misaligned))
  }

  test("two Aligned masks on a copy apply to their own pointer") {
    val checked = monitor()
    runPromised(differingMasksCopy, 4L, 4L, Some(checked))
    assertEquals(checked.detected, 1L)
    assertEquals(checked.reports.map(_.kind), Vector(StrictMonitor.Kind.Misaligned))
  }

  test("with strict off a misaligned access runs and reports nothing") {
    runPromised(alignedLoad, 2L, 0L, None)
  }

  test("a program loaded without strict builds no alignment check") {
    val checked = monitor()
    val memory  = RegionMemory()
    val region  = memory.allocate(8L)
    assertEquals(
      execute(
        load(alignedLoad, strict = false).value,
        task("promise", Vec(buffer(region, 2L, Some(4L)), buffer(region, 0L, Some(4L))), local = testDimensions(1)),
        memory,
        TaskControl(strict = Some(checked))
      ),
      Right(())
    )
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }
}
