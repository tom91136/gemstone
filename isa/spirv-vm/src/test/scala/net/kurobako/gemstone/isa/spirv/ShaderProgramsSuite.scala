package net.kurobako.gemstone.isa.spirv

import fixtures.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.isa.spirv.graphics.ShaderPrograms
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.*

class ShaderProgramsSuite extends Suite {
  private def encode(module: Module): Vec[Byte] = ISA.encode(module).fold(error => fail(error.message), identity)

  private val vertex = spv"""
    $vulkan
    OpEntryPoint Vertex %main "main"
    %void = OpTypeVoid
    %fn = OpTypeFunction %void
    %main = OpFunction %void None %fn
    %entry = OpLabel
    OpReturn
    OpFunctionEnd
  """

  private val warned = assemble(
    s"""; Version: 1.0
       |$vulkan
       |OpEntryPoint Vertex %main "main"
       |OpDecorate %one NoSignedWrap
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%one = OpConstant %uint 1
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin
  )

  test("the same shader image loads once") {
    val programs = ShaderPrograms(strict = false)
    val image    = encode(vertex)
    val first    = programs.load(image, Workgroups.Sequential).fold(error => fail(error.description), identity)
    val second   = programs.load(image, Workgroups.Sequential).fold(error => fail(error.description), identity)
    assert(first eq second)
  }

  test("strict mode rejects a shader image that only warns") {
    assert(ShaderPrograms(strict = false).load(encode(warned), Workgroups.Sequential).isRight)
    assert(ShaderPrograms(strict = true).load(encode(warned), Workgroups.Sequential).isLeft)
  }
}
