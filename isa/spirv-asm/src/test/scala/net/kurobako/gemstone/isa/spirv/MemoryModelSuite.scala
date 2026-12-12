package net.kurobako.gemstone.isa.spirv

import assembly.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.isa.ValidationOutcome
import net.kurobako.gemstone.testing.*

class MemoryModelSuite extends Suite {

  private val environment = Validation.Environment.OpenCLLibrary

  private def broken(source: String): Vec[String] =
    RuleCheck.violations(assemble(source), environment).map(_.rule)

  private val prelude =
    """%void = OpTypeVoid
      |%int = OpTypeInt 32 0
      |%fn = OpTypeFunction %void
      |%main = OpFunction %void None %fn
      |%entry = OpLabel
      |""".stripMargin

  private val tail = "\nOpReturn\nOpFunctionEnd\n"

  private val scope      = "%scope = OpConstant %int 2\n"
  private val device     = "%device = OpConstant %int 1\n"
  private val queue      = "%queue = OpConstant %int 5\n"
  private val relaxed    = "%relaxed = OpConstant %int 0\n"
  private val acquire    = "%acquire = OpConstant %int 2\n"
  private val sequential = "%sequential = OpConstant %int 16\n"

  private def body(declarations: String, instruction: String): String =
    s"$prelude$declarations$instruction$tail"

  private def kernel(declarations: String, parameters: String, body: String): String =
    s"""OpCapability Addresses
       |OpCapability Kernel
       |OpMemoryModel Physical64 OpenCL
       |OpEntryPoint Kernel %main "main"
       |%void = OpTypeVoid
       |%int = OpTypeInt 32 0
       |%bool = OpTypeBool
       |%true = OpConstantTrue %bool
       |%scope = OpConstant %int 2
       |%sem = OpConstant %int 0
       |$declarations
       |%fn = OpTypeFunction %void${if (parameters.isEmpty) "" else " %int %int"}
       |%main = OpFunction %void None %fn
       |$parameters
       |%entry = OpLabel
       |$body
       |OpReturn
       |OpFunctionEnd
       |""".stripMargin

  private def accepted(source: String): Unit =
    assertEquals(
      Validation.validate(assemble(source), Validation.Environment.OpenCLCompute, Validation.Policy.Strict),
      ValidationOutcome.Accepted
    )

  test("the Vulkan memory model is declared exactly when its capability is") {
    assertEquals(broken("OpMemoryModel Logical Vulkan"), Vec("OpMemoryModel.MemoryModel"))
    assertEquals(
      broken("OpCapability VulkanMemoryModel\nOpMemoryModel Logical GLSL450"),
      Vec("OpMemoryModel.MemoryModel")
    )
    assertEquals(broken("OpCapability VulkanMemoryModel\nOpMemoryModel Logical Vulkan"), Vec.empty[String])
    assertEquals(broken("OpMemoryModel Logical GLSL450"), Vec.empty[String])
  }

  test("the Vulkan memory model needs SPIR-V 1.3") {
    assertEquals(
      broken("; Version: 1.0\nOpCapability VulkanMemoryModel\nOpMemoryModel Logical Vulkan"),
      Vec("OpMemoryModel.MemoryModel.version")
    )
    assertEquals(
      broken("; Version: 1.3\nOpCapability VulkanMemoryModel\nOpMemoryModel Logical Vulkan"),
      Vec.empty[String]
    )
  }

  test("Device scope needs its capability only under the Vulkan memory model") {
    assertEquals(
      broken(
        s"OpCapability VulkanMemoryModel\nOpMemoryModel Logical Vulkan\n${body(s"$device$relaxed", "OpMemoryBarrier %device %relaxed")}"
      ),
      Vec("IdScope")
    )
    assertEquals(
      broken(
        s"OpCapability VulkanMemoryModel\nOpCapability VulkanMemoryModelDeviceScope\nOpMemoryModel Logical Vulkan\n${body(s"$device$relaxed", "OpMemoryBarrier %device %relaxed")}"
      ),
      Vec.empty[String]
    )
    assertEquals(
      broken(s"OpMemoryModel Logical GLSL450\n${body(s"$device$relaxed", "OpMemoryBarrier %device %relaxed")}"),
      Vec.empty[String]
    )
  }

  test("QueueFamily scope needs the Vulkan memory model capability") {
    assertEquals(
      broken(s"OpMemoryModel Logical GLSL450\n${body(s"$queue$relaxed", "OpMemoryBarrier %queue %relaxed")}"),
      Vec("IdScope")
    )
    assertEquals(
      broken(
        s"OpCapability VulkanMemoryModel\nOpMemoryModel Logical Vulkan\n${body(s"$queue$relaxed", "OpMemoryBarrier %queue %relaxed")}"
      ),
      Vec.empty[String]
    )
  }

  test("the Vulkan memory model forbids the sequentially consistent order") {
    assertEquals(
      broken(
        s"OpCapability VulkanMemoryModel\nOpMemoryModel Logical Vulkan\n${body(s"$scope$sequential", "OpMemoryBarrier %scope %sequential")}"
      ),
      Vec("IdMemorySemantics")
    )
    assertEquals(
      broken(s"OpMemoryModel Logical GLSL450\n${body(s"$scope$sequential", "OpMemoryBarrier %scope %sequential")}"),
      Vec.empty[String]
    )
  }

  test("at most one memory order bit is set") {
    assertEquals(
      broken(s"OpMemoryModel Logical GLSL450\n${body(s"$scope$acquire", "OpMemoryBarrier %scope %acquire")}"),
      Vec.empty[String]
    )
    val both = "%both = OpConstant %int 10\n"
    assertEquals(
      broken(s"OpMemoryModel Logical GLSL450\n${body(s"$scope$both", "OpMemoryBarrier %scope %both")}"),
      Vec("IdMemorySemantics")
    )
  }

  test("memory semantics bits need the capability their table row enables") {
    val uniform   = "%uniform = OpConstant %int 64\n"
    val available = "%available = OpConstant %int 8192\n"
    assertEquals(
      broken(s"OpMemoryModel Logical GLSL450\n${body(s"$scope$uniform", "OpMemoryBarrier %scope %uniform")}"),
      Vec("IdMemorySemantics")
    )
    assertEquals(
      broken(
        s"OpCapability Shader\nOpMemoryModel Logical GLSL450\n${body(s"$scope$uniform", "OpMemoryBarrier %scope %uniform")}"
      ),
      Vec.empty[String]
    )
    assertEquals(
      broken(
        s"OpMemoryModel Logical GLSL450\n${body(s"$scope$available", "OpMemoryBarrier %scope %available")}"
      ),
      Vec("IdMemorySemantics")
    )
    assertEquals(
      broken(
        s"OpCapability VulkanMemoryModel\nOpMemoryModel Logical Vulkan\n${body(s"$scope$available", "OpMemoryBarrier %scope %available")}"
      ),
      Vec.empty[String]
    )
  }

  test("AtomicCounterMemory alone does not need the AtomicStorage capability") {
    val module = assemble(
      """OpCapability Shader
        |OpMemoryModel Logical GLSL450
        |OpEntryPoint GLCompute %main "main"
        |OpExecutionMode %main LocalSize 1 1 1
        |%void = OpTypeVoid
        |%int = OpTypeInt 32 0
        |%scope = OpConstant %int 2
        |%counter = OpConstant %int 3400
        |%fn = OpTypeFunction %void
        |%main = OpFunction %void None %fn
        |%entry = OpLabel
        |OpMemoryBarrier %scope %counter
        |OpReturn
        |OpFunctionEnd
        |""".stripMargin
    )
    assertEquals(
      Validation.validate(module, Validation.Environment.VulkanCompute, Validation.Policy.Strict),
      ValidationOutcome.Accepted
    )
  }

  test("Scope and Memory Semantics ids are OpConstant under Shader") {
    val nullScope = "%nullScope = OpConstantNull %int\n"
    val specScope = "%specScope = OpSpecConstant %int 2\n"
    val specSem   = "%specSem = OpSpecConstant %int 0\n"
    assertEquals(
      broken(
        s"OpCapability Shader\nOpMemoryModel Logical GLSL450\n${body(s"$nullScope$relaxed", "OpMemoryBarrier %nullScope %relaxed")}"
      ),
      Vec("IdScope")
    )
    assertEquals(
      broken(
        s"OpCapability Shader\nOpMemoryModel Logical GLSL450\n${body(s"$specScope$relaxed", "OpMemoryBarrier %specScope %relaxed")}"
      ),
      Vec("IdScope")
    )
    assertEquals(
      broken(
        s"OpCapability Shader\nOpMemoryModel Logical GLSL450\n${body(s"$scope$specSem", "OpMemoryBarrier %scope %specSem")}"
      ),
      Vec("IdMemorySemantics")
    )
    assertEquals(
      broken(
        s"OpCapability Shader\nOpMemoryModel Logical GLSL450\n${body(s"$scope$relaxed", "OpMemoryBarrier %scope %relaxed")}"
      ),
      Vec.empty[String]
    )
  }

  test("runtime scope and semantics ids are valid in Kernel modules") {
    accepted(
      kernel(
        "",
        "%scopeParam = OpFunctionParameter %int\n%semParam = OpFunctionParameter %int",
        "OpMemoryBarrier %scopeParam %semParam"
      )
    )
    accepted(
      kernel(
        "%specScope = OpSpecConstant %int 2\n%specSem = OpSpecConstant %int 0",
        "",
        "OpMemoryBarrier %specScope %specSem"
      )
    )
    accepted(
      kernel(
        "",
        "",
        "%selScope = OpSelect %int %true %scope %sem\n%selSem = OpSelect %int %true %sem %scope\nOpMemoryBarrier %selScope %selSem"
      )
    )
  }

  test("Coherent and Volatile decorations are not allowed with the Vulkan memory model") {
    val declaration = "%int = OpTypeInt 32 0\n%ptr = OpTypePointer Private %int\n%var = OpVariable %ptr Private\n"
    assertEquals(
      broken(s"OpCapability VulkanMemoryModel\nOpMemoryModel Logical Vulkan\n${declaration}OpDecorate %var Coherent"),
      Vec("OpDecorate.Decoration")
    )
    assertEquals(
      broken(s"OpCapability VulkanMemoryModel\nOpMemoryModel Logical Vulkan\n${declaration}OpDecorate %var Volatile"),
      Vec("OpDecorate.Decoration")
    )
    assertEquals(
      broken(
        s"OpCapability VulkanMemoryModel\nOpMemoryModel Logical Vulkan\n$declaration%struct = OpTypeStruct %int\nOpMemberDecorate %struct 0 Volatile"
      ),
      Vec("OpMemberDecorate.Decoration")
    )
    assertEquals(broken(s"OpMemoryModel Logical GLSL450\n${declaration}OpDecorate %var Coherent"), Vec.empty[String])
  }
}
