package net.kurobako.gemstone.isa.spirv

import fixtures.*
import net.kurobako.gemstone.binary.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.bits.*
import net.kurobako.gemstone.testing.either.*
import net.kurobako.gemstone.vm.*

class AtomicSuite extends Suite {
  private val AtomicWidths = Seq(32, 64)

  private val semantics =
    MemorySemantics.SubgroupMemory | MemorySemantics.WorkgroupMemory | MemorySemantics.CrossWorkgroupMemory

  /** Kernel over one `CrossWorkgroup` pointer `%target` to `element`, with `%scope`, `%semantics` and indices. */
  private def kernel(element: String, constants: String, body: String): Module = spv"""
    ${openCLWith(
      """OpCapability AtomicFloat16AddEXT
        |OpCapability AtomicFloat32AddEXT
        |OpCapability AtomicFloat64AddEXT
        |OpCapability AtomicFloat16MinMaxEXT
        |OpCapability AtomicFloat32MinMaxEXT
        |OpCapability AtomicFloat64MinMaxEXT""".stripMargin,
      """OpExtension "SPV_EXT_shader_atomic_float_add"
        |OpExtension "SPV_EXT_shader_atomic_float16_add"
        |OpExtension "SPV_EXT_shader_atomic_float_min_max"""".stripMargin
    )}
    OpEntryPoint Kernel %main "atomic"
    %void = OpTypeVoid
    %bool = OpTypeBool
    %uint = OpTypeInt 32 0
    %ulong = OpTypeInt 64 0
    %float = OpTypeFloat 32
    %half = OpTypeFloat 16
    %ptr = OpTypePointer CrossWorkgroup $element
    %fn = OpTypeFunction %void %ptr
    %scope = OpConstant %uint ${Scope.Workgroup}
    %semantics = OpConstant %uint $semantics
    %zero = OpConstant %uint 0
    %one = OpConstant %uint 1
    %two = OpConstant %uint 2
    %three = OpConstant %uint 3
    $constants
    %main = OpFunction %void None %fn
    %target = OpFunctionParameter %ptr
    %entry = OpLabel
    $body
    OpReturn
    OpFunctionEnd
  """

  private def store(index: String, value: String): String =
    s"""%${value}_out = OpPtrAccessChain %ptr %target %$index
       |OpStore %${value}_out %$value""".stripMargin

  private def runKernel(module: Module, initial: Vec[Byte], size: Long > 0)(using munit.Location): Vec[Byte] = {
    val memory = RegionMemory()
    val target = memory.allocate(size)
    val _      = initial.copyToArray(memory.array(target))
    assertEquals(run(module, "atomic", memory, Vec(buffer(target))), Right(()))
    memory.bytes(target)
  }

  for {
    (storage, block) <- Seq("Uniform" -> "BufferBlock", "StorageBuffer" -> "Block")
    width            <- AtomicWidths
  } test(s"$width-bit descriptor atomics preserve prior values in $storage storage") {
    val slots  = (0 until 5).map(index => s"%slot$index = OpAccessChain %element_ptr %buffer %index0 %index$index")
    val module = spv"""
      ; Version: 1.3
      $vulkan
      OpEntryPoint GLCompute %main "descriptor_atomics" %buffer
      OpExecutionMode %main LocalSize 1 1 1
      OpDecorate %array ArrayStride ${width / 8}
      OpDecorate %block $block
      OpMemberDecorate %block 0 Offset 0
      OpDecorate %buffer DescriptorSet 0
      OpDecorate %buffer Binding 0
      %void = OpTypeVoid
      %uint = OpTypeInt 32 0
      %element = OpTypeInt $width 0
      %array = OpTypeRuntimeArray %element
      %block = OpTypeStruct %array
      %block_ptr = OpTypePointer $storage %block
      %element_ptr = OpTypePointer $storage %element
      %fn = OpTypeFunction %void
      %device = OpConstant %uint ${Scope.Device}
      %relaxed = OpConstant %uint ${MemorySemantics.Relaxed}
      ${(0 until 5).map(index => s"%index$index = OpConstant %uint $index").mkString("\n")}
      %five = OpConstant %element 5
      %seven = OpConstant %element 7
      %buffer = OpVariable %block_ptr $storage
      %main = OpFunction %void None %fn
      %entry = OpLabel
      ${slots.mkString("\n")}
      OpAtomicStore %slot0 %device %relaxed %seven
      %loaded = OpAtomicLoad %element %slot0 %device %relaxed
      %exchanged = OpAtomicExchange %element %slot0 %device %relaxed %five
      %matched = OpAtomicCompareExchange %element %slot0 %device %relaxed %relaxed %seven %five
      %unmatched = OpAtomicCompareExchange %element %slot0 %device %relaxed %relaxed %five %five
      OpStore %slot1 %loaded
      OpStore %slot2 %exchanged
      OpStore %slot3 %matched
      OpStore %slot4 %unmatched
      OpReturn
      OpFunctionEnd
    """
    val bytes: Int in 0 ~ 8 = if (width == 32) 4 else 8
    val memory              = RegionMemory()
    val descriptor          = memory.allocate((5 * width / 8).toLong.refine[Long > 0].value)
    assertEquals(run(module, "descriptor_atomics", memory, Vec(buffer(descriptor))), Right(()))
    assertEquals(memory.bytes(descriptor), Vec(7L, 7L, 7L, 5L, 7L).flatMap(LittleEndian.toVec(_, bytes)))
  }

  test("atomic flag test-and-set returns the prior state and clear resets the flag") {
    val module = kernel(
      "%uint",
      "",
      s"""%first = OpAtomicFlagTestAndSet %bool %target %scope %semantics
         |%second = OpAtomicFlagTestAndSet %bool %target %scope %semantics
         |OpAtomicFlagClear %target %scope %semantics
         |%third = OpAtomicFlagTestAndSet %bool %target %scope %semantics
         |%first_set = OpSelect %uint %first %one %zero
         |%second_set = OpSelect %uint %second %one %zero
         |%third_set = OpSelect %uint %third %one %zero
         |${store("one", "first_set")}
         |${store("two", "second_set")}
         |${store("three", "third_set")}""".stripMargin
    )
    assertEquals(runKernel(module, Vec.empty, 16L), Vec(1L, 0L, 1L, 0L).flatMap(LittleEndian.toVec(_, 4)))
  }

  test("typed 64-bit atomic add and unsigned minimum return prior values") {
    val module = kernel(
      "%ulong",
      """%addend = OpConstant %ulong 3
        |%minimum = OpConstant %ulong 7""".stripMargin,
      s"""OpAtomicStore %target %scope %semantics %minimum
         |%added = OpAtomicIAdd %ulong %target %scope %semantics %addend
         |%minimised = OpAtomicUMin %ulong %target %scope %semantics %minimum
         |${store("one", "added")}
         |${store("two", "minimised")}""".stripMargin
    )
    assertEquals(
      runKernel(module, LittleEndian.toVec(10L, 8), 24L),
      Vec(7L, 7L, 10L).flatMap(LittleEndian.toVec(_, 8))
    )
  }

  test("integer atomic read-modify-write operations return the prior value") {
    for (
      (operation, initial, source, updated) <- Seq(
        ("OpAtomicIIncrement", 10L, None, 11L),
        ("OpAtomicIDecrement", 10L, None, 9L),
        ("OpAtomicISub", 10L, Some(3L), 7L),
        ("OpAtomicSMin", 1L, Some(0xffffffffL), 0xffffffffL),
        ("OpAtomicSMax", 0xffffffffL, Some(1L), 1L),
        ("OpAtomicUMax", 10L, Some(3L), 10L),
        ("OpAtomicAnd", 10L, Some(3L), 2L),
        ("OpAtomicOr", 10L, Some(3L), 11L),
        ("OpAtomicXor", 10L, Some(3L), 9L)
      )
    ) {
      val module = kernel(
        "%uint",
        source.fold("")(value => s"%source = OpConstant %uint $value"),
        s"""%old = $operation %uint %target %scope %semantics${source.fold("")(_ => " %source")}
           |${store("one", "old")}""".stripMargin
      )
      assertEquals(
        runKernel(module, LittleEndian.toVec(initial, 4), 8L),
        LittleEndian.toVec(updated, 4) ++ LittleEndian.toVec(initial, 4),
        operation
      )
    }
  }

  test("bodiless atom_inc, atom_dec, atom_max, atom_min and atom_xchg builtins resolve") {
    val module = spv"""
      $openCL
      OpCapability Linkage
      OpEntryPoint Kernel %main "atomic"
      OpDecorate %inc LinkageAttributes "_Z8atom_incPU3AS1Vi" Import
      OpDecorate %dec LinkageAttributes "_Z8atom_decPU3AS1Vi" Import
      OpDecorate %max LinkageAttributes "_Z8atom_maxPU3AS1Vii" Import
      OpDecorate %min LinkageAttributes "_Z8atom_minPU3AS1Vii" Import
      OpDecorate %xchg LinkageAttributes "_Z9atom_xchgPU3AS1Vii" Import
      %void = OpTypeVoid
      %int = OpTypeInt 32 1
      %ptr = OpTypePointer CrossWorkgroup %int
      %fn = OpTypeFunction %void %ptr
      %unary = OpTypeFunction %int %ptr
      %binary = OpTypeFunction %int %ptr %int
      %ten = OpConstant %int 10
      %twenty = OpConstant %int 20
      %minus_one = OpConstant %int -1
      %minus_three = OpConstant %int -3
      %seven = OpConstant %int 7
      %one = OpConstant %int 1
      %two = OpConstant %int 2
      %three = OpConstant %int 3
      %four = OpConstant %int 4
      %five = OpConstant %int 5
      %six = OpConstant %int 6
      %inc = OpFunction %int None %unary
      %inc_arg = OpFunctionParameter %ptr
      OpFunctionEnd
      %dec = OpFunction %int None %unary
      %dec_arg = OpFunctionParameter %ptr
      OpFunctionEnd
      %max = OpFunction %int None %binary
      %max_arg = OpFunctionParameter %ptr
      %max_value = OpFunctionParameter %int
      OpFunctionEnd
      %min = OpFunction %int None %binary
      %min_arg = OpFunctionParameter %ptr
      %min_value = OpFunctionParameter %int
      OpFunctionEnd
      %xchg = OpFunction %int None %binary
      %xchg_arg = OpFunctionParameter %ptr
      %xchg_value = OpFunctionParameter %int
      OpFunctionEnd
      %main = OpFunction %void None %fn
      %target = OpFunctionParameter %ptr
      %entry = OpLabel
      OpStore %target %ten
      %old0 = OpFunctionCall %int %inc %target
      %old1 = OpFunctionCall %int %dec %target
      %old2 = OpFunctionCall %int %max %target %twenty
      %old3 = OpFunctionCall %int %max %target %minus_one
      %old4 = OpFunctionCall %int %min %target %minus_three
      %old5 = OpFunctionCall %int %xchg %target %seven
      ${store("one", "old0")}
      ${store("two", "old1")}
      ${store("three", "old2")}
      ${store("four", "old3")}
      ${store("five", "old4")}
      ${store("six", "old5")}
      OpReturn
      OpFunctionEnd
    """
    assertEquals(
      runKernel(module, Vec.empty, 28L),
      Vec(7L, 10L, 11L, 10L, 20L, 20L, 0xfffffffdL).flatMap(LittleEndian.toVec(_, 4))
    )
  }

  test("atomic max and min take signedness from the mangled name, not the module type") {
    for ((elementType, suffix, width) <- Seq(("OpTypeInt 32 0", "i", 32), ("OpTypeInt 64 0", "l", 64))) {
      val extreme      = ((BigInt(1) << width) - 1).toString
      val penultimate  = ((BigInt(1) << width) - 3).toString
      val expectedLast = -3L & (if (width == 32) 0xffffffffL else -1L)
      val module       = spv"""
        $openCL
        OpCapability Linkage
        OpEntryPoint Kernel %main "atomic"
        OpDecorate %max LinkageAttributes "_Z8atom_maxPU3AS1V$suffix$suffix" Import
        OpDecorate %min LinkageAttributes "_Z8atom_minPU3AS1V$suffix$suffix" Import
        %void = OpTypeVoid
        %element = $elementType
        %ptr = OpTypePointer CrossWorkgroup %element
        %fn = OpTypeFunction %void %ptr
        %binary = OpTypeFunction %element %ptr %element
        %ten = OpConstant %element 10
        %minus_one = OpConstant %element $extreme
        %minus_three = OpConstant %element $penultimate
        %one = OpConstant %element 1
        %two = OpConstant %element 2
        %max = OpFunction %element None %binary
        %max_arg = OpFunctionParameter %ptr
        %max_value = OpFunctionParameter %element
        OpFunctionEnd
        %min = OpFunction %element None %binary
        %min_arg = OpFunctionParameter %ptr
        %min_value = OpFunctionParameter %element
        OpFunctionEnd
        %main = OpFunction %void None %fn
        %target = OpFunctionParameter %ptr
        %entry = OpLabel
        OpStore %target %ten
        %old0 = OpFunctionCall %element %max %target %minus_one
        %old1 = OpFunctionCall %element %min %target %minus_three
        %out1 = OpPtrAccessChain %ptr %target %one
        OpStore %out1 %old0
        %out2 = OpPtrAccessChain %ptr %target %two
        OpStore %out2 %old1
        OpReturn
        OpFunctionEnd
      """
      val expected     = Seq(expectedLast, 10L, 10L)
      val elementBytes = (width / 8).unsafe[Int in 0 ~ 8]
      assertEquals(
        runKernel(module, Vec.empty, (width / 8 * 3).toLong.unsafe[Long > 0]),
        expected.flatMap(LittleEndian.toVec(_, elementBytes)),
        s"$width-bit"
      )
    }
  }

  test("the atomic_dec alias resolves like atom_dec") {
    val module = spv"""
      $openCL
      OpCapability Linkage
      OpEntryPoint Kernel %main "atomic"
      OpDecorate %dec LinkageAttributes "_Z10atomic_decPU3AS1Vi" Import
      %void = OpTypeVoid
      %int = OpTypeInt 32 1
      %ptr = OpTypePointer CrossWorkgroup %int
      %fn = OpTypeFunction %void %ptr
      %unary = OpTypeFunction %int %ptr
      %ten = OpConstant %int 10
      %one = OpConstant %int 1
      %dec = OpFunction %int None %unary
      %dec_arg = OpFunctionParameter %ptr
      OpFunctionEnd
      %main = OpFunction %void None %fn
      %target = OpFunctionParameter %ptr
      %entry = OpLabel
      OpStore %target %ten
      %old = OpFunctionCall %int %dec %target
      %out1 = OpPtrAccessChain %ptr %target %one
      OpStore %out1 %old
      OpReturn
      OpFunctionEnd
    """
    assertEquals(runKernel(module, Vec.empty, 8L), LittleEndian.toVec(9L, 4) ++ LittleEndian.toVec(10L, 4))
  }

  test("floating atomic load, store and exchange treat values as typed raw bits") {
    val module = kernel(
      "%float",
      """%first = OpConstant %float 1.5
        |%second = OpConstant %float 2.5""".stripMargin,
      s"""OpAtomicStore %target %scope %semantics %first
         |%loaded = OpAtomicLoad %float %target %scope %semantics
         |%exchanged = OpAtomicExchange %float %target %scope %semantics %second
         |${store("one", "loaded")}
         |${store("two", "exchanged")}""".stripMargin
    )
    assertEquals(
      runKernel(module, Vec.empty, 12L),
      Vec(single(2.5f), single(1.5f), single(1.5f)).flatMap(LittleEndian.toVec(_, 4))
    )
  }

  test("floating atomic minimum and maximum return prior values") {
    val module = kernel(
      "%float",
      """%initial = OpConstant %float 3.0
        |%minimum = OpConstant %float 1.0
        |%maximum = OpConstant %float 5.0""".stripMargin,
      s"""OpAtomicStore %target %scope %semantics %initial
         |%old_minimum = OpAtomicFMinEXT %float %target %scope %semantics %minimum
         |%old_maximum = OpAtomicFMaxEXT %float %target %scope %semantics %maximum
         |${store("one", "old_minimum")}
         |${store("two", "old_maximum")}""".stripMargin
    )
    assertEquals(
      runKernel(module, Vec.empty, 12L),
      Vec(single(5f), single(3f), single(1f)).flatMap(LittleEndian.toVec(_, 4))
    )
  }

  test("half atomic add returns prior values and leaves neighbours untouched") {
    val module = kernel(
      "%half",
      "%addend = OpConstant %half 2.5",
      s"""%old = OpAtomicFAddEXT %half %target %scope %semantics %addend
         |${store("two", "old")}""".stripMargin
    )
    assertEquals(
      runKernel(module, Vec(half(1.5f), half(7f), half(0f)).flatMap(LittleEndian.toVec(_, 2)), 6L),
      Vec(half(4f), half(7f), half(1.5f)).flatMap(LittleEndian.toVec(_, 2))
    )
  }

  test("half atomic minimum and maximum return prior values") {
    val module = kernel(
      "%half",
      """%minimum = OpConstant %half 1.0
        |%maximum = OpConstant %half 5.0""".stripMargin,
      s"""%old_minimum = OpAtomicFMinEXT %half %target %scope %semantics %minimum
         |%old_maximum = OpAtomicFMaxEXT %half %target %scope %semantics %maximum
         |${store("one", "old_minimum")}
         |${store("two", "old_maximum")}""".stripMargin
    )
    assertEquals(
      runKernel(module, Vec(half(3f), half(0f), half(0f)).flatMap(LittleEndian.toVec(_, 2)), 6L),
      Vec(half(5f), half(3f), half(1f)).flatMap(LittleEndian.toVec(_, 2))
    )
  }

  test("half atomic load, store and exchange treat values as typed raw bits") {
    val module = kernel(
      "%half",
      """%first = OpConstant %half 1.5
        |%second = OpConstant %half 2.5""".stripMargin,
      s"""OpAtomicStore %target %scope %semantics %first
         |%loaded = OpAtomicLoad %half %target %scope %semantics
         |%exchanged = OpAtomicExchange %half %target %scope %semantics %second
         |${store("one", "loaded")}
         |${store("two", "exchanged")}""".stripMargin
    )
    assertEquals(
      runKernel(module, Vec(half(0f), half(7f), half(0f)).flatMap(LittleEndian.toVec(_, 2)), 6L),
      Vec(half(2.5f), half(1.5f), half(1.5f)).flatMap(LittleEndian.toVec(_, 2))
    )
  }

  test("half atomic add on workgroup memory returns prior values") {
    val module = kernel(
      "%half",
      """%wg_ptr = OpTypePointer Workgroup %half
        |%local = OpVariable %wg_ptr Workgroup
        |%initial = OpConstant %half 1.5
        |%addend = OpConstant %half 2.5""".stripMargin,
      s"""OpStore %local %initial
         |%old = OpAtomicFAddEXT %half %local %scope %semantics %addend
         |%final = OpLoad %half %local
         |${store("one", "old")}
         |${store("two", "final")}""".stripMargin
    )
    assertEquals(
      runKernel(module, Vec.empty, 6L),
      Vec(half(0f), half(1.5f), half(4f)).flatMap(LittleEndian.toVec(_, 2))
    )
  }

  test("half atomic minimum and maximum on workgroup memory return prior values") {
    val module = kernel(
      "%half",
      """%wg_ptr = OpTypePointer Workgroup %half
        |%local = OpVariable %wg_ptr Workgroup
        |%initial = OpConstant %half 3.0
        |%minimum = OpConstant %half 1.0
        |%maximum = OpConstant %half 5.0""".stripMargin,
      s"""OpStore %local %initial
         |%old_minimum = OpAtomicFMinEXT %half %local %scope %semantics %minimum
         |%old_maximum = OpAtomicFMaxEXT %half %local %scope %semantics %maximum
         |%final = OpLoad %half %local
         |${store("zero", "final")}
         |${store("one", "old_minimum")}
         |${store("two", "old_maximum")}""".stripMargin
    )
    assertEquals(
      runKernel(module, Vec.empty, 6L),
      Vec(half(5f), half(3f), half(1f)).flatMap(LittleEndian.toVec(_, 2))
    )
  }

  /** A kernel that runs `access` through `%moved`, a pointer `offset` bytes past `%target`. */
  private def offsetKernel(element: String, offset: Int, access: String): Module = kernel(
    element,
    s"""%offset = OpConstant %ulong $offset
       |%value = OpConstant $element 1""".stripMargin,
    s"""%address = OpConvertPtrToU %ulong %target
       |%shifted = OpIAdd %ulong %address %offset
       |%moved = OpConvertUToPtr %ptr %shifted
       |$access""".stripMargin
  )

  private def offsetRun(element: String, offset: Int, access: String)(using munit.Location) = {
    val memory = RegionMemory()
    val target = memory.allocate(32L)
    run(offsetKernel(element, offset, access), "atomic", memory, Vec(buffer(target)))
  }

  for {
    (element, size) <- Seq("%uint" -> 4, "%ulong" -> 8)
    (name, access)  <- Seq(
      "OpAtomicIAdd"            -> s"%old = OpAtomicIAdd $element %moved %scope %semantics %value",
      "OpAtomicLoad"            -> s"%old = OpAtomicLoad $element %moved %scope %semantics",
      "OpAtomicStore"           -> "OpAtomicStore %moved %scope %semantics %value",
      "OpAtomicCompareExchange" ->
        s"%old = OpAtomicCompareExchange $element %moved %scope %semantics %semantics %value %value"
    )
  } {
    test(s"$size-byte $name at a multiple of its size runs") {
      assertEquals(offsetRun(element, size, access), Right(()))
    }
    test(s"$size-byte $name at an odd multiple of ${size / 2} bytes faults as misaligned") {
      val result = offsetRun(element, size / 2, access)
      assert(result.left.exists { case Fault.Misaligned(_) => true; case _ => false }, result)
    }
  }

  test("loads and stores that declare byte alignment run at any offset") {
    assertEquals(
      offsetRun("%ulong", 3, "%loaded = OpLoad %ulong %moved Aligned 1\nOpStore %moved %loaded Aligned 1"),
      Right(())
    )
  }
}
