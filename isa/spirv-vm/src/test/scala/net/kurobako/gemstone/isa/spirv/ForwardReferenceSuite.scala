package net.kurobako.gemstone.isa.spirv

import fixtures.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.testing.*

class ForwardReferenceSuite extends Suite {

  private def kernel(body: String): Module = spv"""
    $openCL
    OpEntryPoint Kernel %main "main" %out
    %void = OpTypeVoid
    %uint = OpTypeInt 32 0
    %zero = OpConstant %uint 0
    %one = OpConstant %uint 1
    %ptr_uint = OpTypePointer CrossWorkgroup %uint
    %fn = OpTypeFunction %void %ptr_uint
    %main = OpFunction %void None %fn
    %out = OpFunctionParameter %ptr_uint
    %entry = OpLabel
    $body
    OpReturn
    OpFunctionEnd
  """

  test("a read before its definition faults instead of using a zero register") {
    val memory = RegionMemory()
    val region = memory.allocate(4L)
    val result = run(
      kernel("""%first = OpIAdd %uint %later %one
               |%later = OpIAdd %uint %zero %one
               |OpStore %out %first""".stripMargin),
      "main",
      memory,
      Vec(buffer(region))
    )
    result match {
      case Left(fault) =>
        assert(fault.description.contains("reads id %"), fault.description.raw)
        assert(fault.description.contains("OpIAdd at instruction"), fault.description.raw)
      case Right(()) => fail(s"expected a fault, stored ${words(memory, region, 0, 1)}")
    }
  }

  test("a forward reference dominated by its definition still runs") {
    val memory = RegionMemory()
    val region = memory.allocate(4L)
    val module = spv"""
      $openCL
      OpEntryPoint Kernel %main "main" %out
      %void = OpTypeVoid
      %uint = OpTypeInt 32 0
      %one = OpConstant %uint 1
      %ptr_uint = OpTypePointer CrossWorkgroup %uint
      %fn = OpTypeFunction %void %ptr_uint
      %main = OpFunction %void None %fn
      %out = OpFunctionParameter %ptr_uint
      %entry = OpLabel
      OpBranch %definition
      %use = OpLabel
      %sum = OpIAdd %uint %later %one
      OpStore %out %sum
      OpReturn
      %definition = OpLabel
      %later = OpIAdd %uint %one %one
      OpBranch %use
      OpFunctionEnd
    """
    assertEquals(run(module, "main", memory, Vec(buffer(region))), Right(()))
    assertEquals(words(memory, region, 0, 1), Vec(3L))
  }
}
