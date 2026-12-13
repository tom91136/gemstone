package net.kurobako.gemstone.isa.spirv

import assembly.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.testing.*

class RequirementSuite extends Suite {
  private def violations(module: Module): Vec[Validation.RuleViolation] =
    RequirementCheck.violations(module, ModuleFacts.of(module))

  private def rules(module: Module): Seq[String] = violations(module).map(_.rule).toVector

  test("a kernel with declared capabilities satisfies the grammar") {
    val module = assemble(
      s"""$openCL
         |OpEntryPoint Kernel %main "main"
         |%void = OpTypeVoid
         |%fn = OpTypeFunction %void
         |%main = OpFunction %void None %fn
         |%entry = OpLabel
         |OpReturn
         |OpFunctionEnd""".stripMargin
    )
    assertEquals(rules(module), Seq.empty[String])
  }

  test("an instruction needs the capability the grammar names") {
    val text =
      s"""$openCL
         |%float = OpTypeFloat 32
         |%vector = OpTypeVector %float 4
         |%matrix = OpTypeMatrix %vector 4""".stripMargin
    assert(rules(assemble(text)).contains("L1.capability"))
    assertEquals(rules(assemble("OpCapability Matrix\n" + text)), Seq.empty[String])
  }

  test("capability prerequisites are followed transitively") {
    val module = assemble(
      """OpCapability Geometry
        |OpMemoryModel Logical GLSL450
        |%float = OpTypeFloat 32
        |%vector = OpTypeVector %float 4
        |%matrix = OpTypeMatrix %vector 4""".stripMargin
    )
    assertEquals(rules(module), Seq.empty[String])
  }

  test("a capability introduced later needs its version") {
    val text =
      """OpCapability GroupNonUniform
        |OpCapability Shader
        |OpMemoryModel Logical GLSL450""".stripMargin
    assert(rules(assemble("; Version: 1.0\n" + text)).contains("L1.version"))
    assertEquals(rules(assemble("; Version: 1.3\n" + text)), Seq.empty[String])
  }

  test("an instruction introduced later needs its version") {
    val text =
      """OpCapability Shader
        |OpMemoryModel Logical GLSL450
        |OpModuleProcessed "processed"""".stripMargin
    assert(rules(assemble("; Version: 1.0\n" + text)).contains("L1.version"))
    assertEquals(rules(assemble("; Version: 1.1\n" + text)), Seq.empty[String])
  }

  test("an instruction removed later needs an earlier version") {
    val text =
      """OpCapability Shader
        |OpCapability Kernel
        |OpMemoryModel Logical GLSL450
        |%int = OpTypeInt 32 0
        |%bool = OpTypeBool
        |%one = OpConstant %int 1
        |%less = OpLessOrGreater %bool %one %one""".stripMargin
    assertEquals(rules(assemble("; Version: 1.5\n" + text)), Seq.empty[String])
    assert(rules(assemble("; Version: 1.6\n" + text)).contains("L1.version"))
  }

  test("an extension-only capability needs its extension") {
    val text =
      """OpCapability Shader
        |OpCapability SubgroupBallotKHR
        |OpMemoryModel Logical GLSL450""".stripMargin
    assert(rules(assemble(text)).contains("L1.extension"))
    assertEquals(rules(assemble("OpExtension \"SPV_KHR_shader_ballot\"\n" + text)), Seq.empty[String])
  }

  test("a capability outside the grammar but in an extension needs that extension") {
    val text =
      """OpCapability Shader
        |OpCapability GlobalVariableDecorationsINTEL
        |OpMemoryModel Logical GLSL450""".stripMargin
    assert(rules(assemble(text)).contains("L1.extension"))
    assertEquals(
      rules(assemble("OpExtension \"SPV_INTEL_global_variable_decorations\"\n" + text)),
      Seq.empty[String]
    )
  }

  test("an instruction needs its version even when its capability is declared") {
    val text =
      """OpCapability Shader
        |OpMemoryModel Logical GLSL450
        |%void = OpTypeVoid
        |%fn = OpTypeFunction %void
        |%main = OpFunction %void None %fn
        |%entry = OpLabel
        |OpTerminateInvocation
        |OpFunctionEnd""".stripMargin
    assert(rules(assemble("; Version: 1.5\n" + text)).contains("L1.extension"))
    val withExtension =
      """OpCapability Shader
        |OpExtension "SPV_KHR_terminate_invocation"
        |OpMemoryModel Logical GLSL450
        |%void = OpTypeVoid
        |%fn = OpTypeFunction %void
        |%main = OpFunction %void None %fn
        |%entry = OpLabel
        |OpTerminateInvocation
        |OpFunctionEnd""".stripMargin
    assertEquals(rules(assemble("; Version: 1.5\n" + withExtension)), Seq.empty[String])
    assertEquals(rules(assemble("; Version: 1.6\n" + text)), Seq.empty[String])
  }

  test("an enumerant needs its last version") {
    val text =
      """OpCapability Shader
        |OpMemoryModel Logical GLSL450
        |OpDecorate %void BufferBlock
        |%void = OpTypeVoid""".stripMargin
    assert(rules(assemble("; Version: 1.6\n" + text)).contains("L1.version"))
    assertEquals(rules(assemble("; Version: 1.3\n" + text)), Seq.empty[String])
  }

  test("an enumerant needs its extension") {
    val text =
      """OpCapability Shader
        |OpMemoryModel Logical GLSL450
        |OpDecorate %void ExplicitInterpAMD
        |%void = OpTypeVoid""".stripMargin
    assert(rules(assemble(text)).contains("L1.extension"))
    val withExtension = text.replace(
      "OpCapability Shader",
      "OpCapability Shader\nOpExtension \"SPV_AMD_shader_explicit_vertex_parameter\""
    )
    assertEquals(rules(assemble(withExtension)), Seq.empty[String])
  }

  test("a ClipDistance builtin needs its capability, which spirv-val 2026.2 misses") {
    val text =
      """OpCapability Shader
        |OpMemoryModel Logical GLSL450
        |OpMemberDecorate %perVertex 2 BuiltIn ClipDistance
        |%float = OpTypeFloat 32
        |%perVertex = OpTypeStruct %float %float %float %float""".stripMargin
    assert(rules(assemble(text)).contains("L1.capability"))
    val withCapability = text.replace("OpCapability Shader", "OpCapability Shader\nOpCapability ClipDistance")
    assertEquals(rules(assemble(withCapability)), Seq.empty[String])
  }

  test("an enumerant needs the capability it names") {
    val vulkanModule = assemble(
      s"""$vulkan
         |%void = OpTypeVoid
         |OpDecorate %void RelaxedPrecision""".stripMargin
    )
    assertEquals(rules(vulkanModule), Seq.empty[String])
    val openCLModule = assemble(
      s"""$openCL
         |%void = OpTypeVoid
         |OpDecorate %void RelaxedPrecision""".stripMargin
    )
    assert(rules(openCLModule).contains("L1.capability"))
  }

  test("capability prerequisites are known and acyclic") {
    val enumerants = Instruction.operandKinds(OperandKind.Capability).enumerants
    val known      = enumerants.map(_.value).toSet
    enumerants.foreach(_.capabilities.foreach(value => assert(known.contains(value.toLong), s"unknown $value")))
    val prerequisites = enumerants.map(enumerant => enumerant.value -> enumerant.capabilities.toVector).toMap
    def visit(value: Long, path: Set[Long]): Unit = {
      assert(!path.contains(value), s"capability $value is in a cycle")
      prerequisites.getOrElse(value, Vector.empty).foreach(next => visit(next, path + value))
    }
    enumerants.foreach(enumerant => visit(enumerant.value, Set.empty))
  }

  test("every instruction requirement is well formed") {
    val capabilities = Instruction.operandKinds(OperandKind.Capability).enumerants.map(_.value).toSet
    InstructionRequirements.all.foreach { (opcode, requirements) =>
      assert(requirements.minVersion == -1 || requirements.minVersion >= 256, s"$opcode version")
      assert(requirements.lastVersionValue >= requirements.minVersion, s"$opcode last version")
      requirements.capabilityValues.foreach(value => assert(capabilities.contains(value.toLong), s"$opcode $value"))
      if (requirements.minVersion == -1 && requirements.capabilityValues.isEmpty)
        assert(requirements.extensions.nonEmpty, s"$opcode has no way to enable it")
    }
  }

  test("every operand enumerant requirement is well formed") {
    Instruction.operandKinds.values.foreach { info =>
      info.enumerants.foreach { enumerant =>
        assert(
          enumerant.version.isEmpty || enumerant.version == "None" || enumerant.version.matches("[0-9]+\\.[0-9]+"),
          s"${info.kind}.${enumerant.name} version ${enumerant.version}"
        )
        assert(
          enumerant.lastVersion.isEmpty || enumerant.lastVersion.matches("[0-9]+\\.[0-9]+"),
          s"${info.kind}.${enumerant.name} last version"
        )
      }
    }
  }
}
