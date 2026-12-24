package net.kurobako.gemstone.isa.spirv

import assembly.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.testing.*

class TypeRulesSuite extends Suite {
  private val declarations =
    """%void = OpTypeVoid
      |%bool = OpTypeBool
      |%int = OpTypeInt 32 0
      |%sint = OpTypeInt 32 1
      |%long = OpTypeInt 64 0
      |%float = OpTypeFloat 32
      |%vec4 = OpTypeVector %float 4
      |%struct = OpTypeStruct %int %vec4
      |%opaque = OpTypeOpaque "thing"
      |%two = OpConstant %int 2
      |%zero = OpConstant %int 0
      |%one = OpConstant %int 1
      |%five = OpConstant %int 5
      |%fval = OpConstant %float 1.0
      |%arr = OpTypeArray %int %two
      |%ptr = OpTypePointer Function %int
      |%fptr = OpTypePointer Function %float
      |%vptr = OpTypePointer Function %vec4
      |%sptr = OpTypePointer Function %struct
      |%aptr = OpTypePointer Function %arr
      |%rt = OpTypeRuntimeArray %int
      |%rts = OpTypeStruct %int %rt
      |%rtptr = OpTypePointer Function %rt
      |%rtsptr = OpTypePointer Function %rts
      |%uptr = OpTypeUntypedPointerKHR Function
      |%fn = OpTypeFunction %void
      |""".stripMargin

  private def inFunction(body: String)(using munit.Location): Module =
    assemble(
      s"""$declarations
         |%main = OpFunction %void None %fn
         |%entry = OpLabel
         |$body
         |OpReturn
         |OpFunctionEnd
         |""".stripMargin
    )

  private def broken(module: Module): Vec[String] =
    RuleCheck
      .violations(module, Validation.Environment.VulkanCompute)
      .map(violation => violation.rule)

  test("a nested composite extraction walks every index") {
    assertEquals(broken(inFunction("%sv = OpUndef %struct\n%e = OpCompositeExtract %float %sv 1 2")), Vec.empty[String])
    assertEquals(
      broken(inFunction("%sv = OpUndef %struct\n%e = OpCompositeExtract %int %sv 1 2")),
      Vec("OpCompositeExtract.IdResultType.Walk")
    )
  }

  test("a composite extraction index is bounded at each level") {
    assertEquals(
      broken(inFunction("%sv = OpUndef %struct\n%e = OpCompositeExtract %float %sv 1 4")),
      Vec("OpCompositeExtract.Indexes.Bounds")
    )
    assertEquals(
      broken(inFunction("%sv = OpUndef %struct\n%e = OpCompositeExtract %float %sv 2 0")),
      Vec("OpCompositeExtract.Indexes.Bounds")
    )
  }

  test("an access chain walks arrays and stops at a non-composite") {
    assertEquals(
      broken(inFunction("%av = OpVariable %aptr Function\n%ac = OpAccessChain %ptr %av %one")),
      Vec.empty[String]
    )
    assertEquals(
      broken(inFunction("%av = OpVariable %aptr Function\n%ac = OpAccessChain %ptr %av %zero %one")),
      Vec("OpAccessChain.Indexes.Bounds")
    )
  }

  test("an access chain with no indexes points at the base object") {
    assertEquals(
      broken(inFunction("%var = OpVariable %ptr Function\n%ac = OpAccessChain %ptr %var")),
      Vec.empty[String]
    )
    assertEquals(
      broken(inFunction("%var = OpVariable %ptr Function\n%ac = OpAccessChain %fptr %var")),
      Vec("OpAccessChain.IdResultType.Walk")
    )
  }

  test("a null constant is a constant index") {
    assertEquals(
      broken(
        inFunction("%av = OpVariable %sptr Function\n%idx = OpConstantNull %int\n%ac = OpAccessChain %ptr %av %idx")
      ),
      Vec.empty[String]
    )
  }

  test("an arbitrary precision capability allows a non-byte integer width") {
    def widths(capabilities: String): Vec[String] =
      broken(
        assemble(
          s"""OpCapability Shader
             |$capabilities
             |OpMemoryModel Logical GLSL450
             |%void = OpTypeVoid
             |%fn = OpTypeFunction %void
             |%narrow = OpTypeInt 13 0
             |%main = OpFunction %void None %fn
             |%entry = OpLabel
             |OpReturn
             |OpFunctionEnd""".stripMargin
        )
      ).filter(_.startsWith("OpTypeInt"))
    assertEquals(widths(""), Vec("OpTypeInt.Width"))
    assertEquals(widths("OpCapability ArbitraryPrecisionIntegersALTERA"), Vec.empty[String])
    assertEquals(widths("OpCapability Int4TypeINTEL"), Vec("OpTypeInt.Width"))
  }

  test("the long vector capability allows other vector component counts") {
    def counts(capabilities: String): Vec[String] =
      broken(
        assemble(
          s"""OpCapability Shader
             |$capabilities
             |OpMemoryModel Logical GLSL450
             |%void = OpTypeVoid
             |%fn = OpTypeFunction %void
             |%float = OpTypeFloat 32
             |%long = OpTypeVector %float 32
             |%main = OpFunction %void None %fn
             |%entry = OpLabel
             |OpReturn
             |OpFunctionEnd""".stripMargin
        )
      ).filter(_.startsWith("OpTypeVector"))
    assertEquals(counts(""), Vec("OpTypeVector.ComponentCount"))
    assertEquals(counts("OpCapability LongVectorEXT"), Vec.empty[String])
  }

  test("a load of a struct containing a runtime array is not fixed size") {
    assertEquals(
      broken(inFunction("%v = OpVariable %rtsptr Function\n%l = OpLoad %rts %v")),
      Vec("OpLoad.IdResultType.Fixed")
    )
  }

  test("a copy of a runtime array pointer is not fixed size") {
    assertEquals(
      broken(inFunction("%r = OpVariable %rtptr Function\nOpCopyMemory %r %r")),
      Vec("OpCopyMemory.Target.Fixed")
    )
  }

  test("a copy needs at least one typed pointer and equal pointees") {
    assertEquals(
      broken(inFunction("%var = OpVariable %ptr Function\n%u = OpVariable %uptr Function\nOpCopyMemory %var %u")),
      Vec.empty[String]
    )
    assertEquals(
      broken(inFunction("%u = OpVariable %uptr Function\nOpCopyMemory %u %u")),
      Vec("OpCopyMemory.Target.Typed")
    )
    assertEquals(
      broken(inFunction("%var = OpVariable %ptr Function\n%fv = OpVariable %fptr Function\nOpCopyMemory %var %fv")),
      Vec("OpCopyMemory.Target.Pointee")
    )
  }

  test("vector shuffle components are bounded by both vectors and match the result") {
    assertEquals(
      broken(inFunction("%a = OpUndef %vec4\n%s = OpVectorShuffle %vec4 %a %a 0 7 1 2")),
      Vec.empty[String]
    )
    assertEquals(
      broken(inFunction("%a = OpUndef %vec4\n%s = OpVectorShuffle %vec4 %a %a 0 8 1 2")),
      Vec("OpVectorShuffle.Components.Range")
    )
    assertEquals(
      broken(inFunction("%a = OpUndef %vec4\n%s = OpVectorShuffle %vec4 %a %a 0 1")),
      Vec("OpVectorShuffle.IdResultType.Count")
    )
  }

  test("a variable initializer has the pointee's type") {
    assertEquals(broken(inFunction("%v = OpVariable %ptr Function %one")), Vec.empty[String])
    assertEquals(
      broken(inFunction("%v = OpVariable %ptr Function %fval")),
      Vec("OpVariable.Initializer.Type")
    )
  }

  test("an untyped access chain walks its Base Type") {
    val head = "%u = OpUntypedVariableKHR %uptr Function %struct\n"
    assertEquals(broken(inFunction(head + "%ac = OpUntypedAccessChainKHR %uptr %struct %u %one")), Vec.empty[String])
    assertEquals(
      broken(inFunction(head + "%ac = OpUntypedAccessChainKHR %uptr %struct %u %five")),
      Vec("OpUntypedAccessChainKHR.Indexes.Structure")
    )
  }

  test("an untyped array length index selects the last member of Structure") {
    val head = "%u = OpUntypedVariableKHR %uptr Function %struct\n"
    assertEquals(
      broken(inFunction(head + "%len = OpUntypedArrayLengthKHR %int %struct %u 1")),
      Vec.empty[String]
    )
    assertEquals(
      broken(inFunction(head + "%len = OpUntypedArrayLengthKHR %int %struct %u 0")),
      Vec("OpUntypedArrayLengthKHR.Arraymember.Bounds")
    )
  }

  test("an untyped array length result is a 32-bit unsigned integer") {
    val head = "%u = OpUntypedVariableKHR %uptr Function %struct\n"
    assertEquals(
      broken(inFunction(head + "%len = OpUntypedArrayLengthKHR %long %struct %u 1")),
      Vec("OpUntypedArrayLengthKHR.IdResultType.Type")
    )
    assertEquals(
      broken(inFunction(head + "%len = OpUntypedArrayLengthKHR %sint %struct %u 1")),
      Vec("OpUntypedArrayLengthKHR.IdResultType.Type")
    )
    assertEquals(broken(inFunction(head + "%len = OpUntypedArrayLengthKHR %int %struct %u 1")), Vec.empty[String])
  }

  test("a pointer access chain's Base Type may be a pointer type") {
    val head = "%u = OpUntypedVariableKHR %uptr Function %uptr\n"
    assertEquals(
      broken(inFunction(head + "%ac = OpUntypedPtrAccessChainKHR %uptr %ptr %u %one")),
      Vec.empty[String]
    )
  }

  test("a composite construct cannot build an opaque type") {
    assertEquals(
      broken(inFunction("%c = OpCompositeConstruct %opaque")),
      Vec("OpCompositeConstruct.IdResultType.Type")
    )
  }

  test("a queue type is a function parameter type") {
    val module = assemble(
      """OpCapability Kernel
        |OpCapability Pipes
        |OpMemoryModel Physical64 OpenCL
        |%void = OpTypeVoid
        |%queue = OpTypeQueue
        |%fn = OpTypeFunction %void %queue
        |""".stripMargin
    )
    assertEquals(broken(module), Vec.empty[String])
  }

  test("a pointer type is a pointer for OpSizeOf") {
    val module = assemble(
      """OpCapability Shader
        |OpCapability Addresses
        |OpMemoryModel Logical GLSL450
        |%void = OpTypeVoid
        |%uint = OpTypeInt 32 0
        |%ptr = OpTypePointer CrossWorkgroup %uint
        |%fn = OpTypeFunction %void
        |%main = OpFunction %void None %fn
        |%entry = OpLabel
        |%size = OpSizeOf %uint %ptr
        |OpReturn
        |OpFunctionEnd
        |""".stripMargin
    )
    assertEquals(broken(module), Vec.empty[String])
  }
}
