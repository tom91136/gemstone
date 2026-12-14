package net.kurobako.gemstone.codegen

import java.nio.file.Files
import java.nio.file.Path
import net.kurobako.gemstone.testing.*

class GenerateSPIRVISASuite extends Suite {
  private def grammar(
      omitted: Set[String] = Set.empty,
      omittedOperands: Set[String] = Set.empty,
      duplicatedOperands: Set[String] = Set.empty
  ): String =
    s"""{
      "magic_number":"0x07230203", "major_version":1,"minor_version":6,"revision":1,
      "instructions":[
        {"opname":"OpFixture","opcode":7,"class":"Miscellaneous","operands":[
          {"kind":"IdResult"},
          {"kind":"IdRef","name":"Type"},
          {"kind":"IdRef","name":"Value"},
          {"kind":"IdRef","name":"Value"},
          {"kind":"IdRef","name":"Optional","quantifier":"?"},
          {"kind":"IdRef","name":"Operands","quantifier":"*"}]},
        {"opname":"OpNop","opcode":0,"class":"Miscellaneous"},
        ${generator.ruleInstructions(omitted, omittedOperands, duplicatedOperands)}],
      "operand_kinds":[{"kind":"IdResult","category":"Id"},{"kind":"IdRef","category":"Id"},
        {"kind":"IdResultType","category":"Id"},
        {"kind":"IdScope","category":"Id"},{"kind":"IdMemorySemantics","category":"Id"},
        {"kind":"Dim","category":"ValueEnum","enumerants":[${generator.dimensions}]},
        {"kind":"StorageClass","category":"ValueEnum","enumerants":[
          ${generator.storageClasses.zipWithIndex.map { case (name, index) =>
        s"""{"enumerant":"$name","value":${index + 1}}"""
      }.mkString(",")}]},
        ${generator.loopControlKind},
        {"kind":"Scope","category":"ValueEnum","enumerants":[
          {"enumerant":"Second","value":2},{"enumerant":"First","value":1}]},
        ${generator.decorationKind}]
    }"""

  private val extended = generator.extendedInstructions("GLSL.std.450")

  private def withFixtureOp(grammar: String): String =
    grammar.replace("\"instructions\":[", "\"instructions\":[{\"opname\":\"fixture_op\",\"opcode\":17},")

  private def fixture[A](text: String)(body: (Path, Path, Path) => A): A = generator.inDirectory { directory =>
    val input  = directory.resolve("grammar.json")
    val ext    = Files.createDirectory(directory.resolve("ext"))
    val output = directory.resolve("output")
    Files.writeString(input, text)
    Files.writeString(ext.resolve("extinst.glsl.std.450.grammar.json"), withFixtureOp(extended))
    Files.writeString(
      ext.resolve("extinst.opencl.std.100.grammar.json"),
      withFixtureOp(generator.extendedInstructions("OpenCL.std"))
    )
    body(input, ext, output)
  }

  private def generate(input: Path, ext: Path, output: Path): Unit =
    GenerateSPIRVISA.main(Array(
      "instructions",
      input.toString,
      ext.toString,
      output.toString,
      output.resolveSibling("native").toString
    ))

  private def source(output: Path, name: String): String =
    Files.readString(output.resolve("net/kurobako/gemstone/isa/spirv").resolve(name))

  test("small grammar preserves optional/repeated operands, disambiguates names, and orders opcodes") {
    fixture(grammar()) { (input, ext, output) =>
      generate(input, ext, output)
      val instructions = source(output, "Instruction.scala").replaceAll("\\s+", " ")
      assert(
        instructions.contains(
          "case Fixture( dest: Operand, dataType: Operand, valueA: Operand, valueB: Operand, optional: Option[Operand], srcs: Vec[Operand] )"
        ),
        instructions
      )
      assert(instructions.indexOf("case Nop()") < instructions.indexOf("case Fixture("))
      val modes = source(output, "Scope.scala").replaceAll("\\s+", " ")
      assert(modes.contains("final val First: Int = 1"))
      assert(modes.contains("final val Second: Int = 2"))
      assert(modes.indexOf("First") < modes.indexOf("Second"))
      val fixtureOps = source(output, "ExtendedInstruction.scala").linesIterator
        .count(_.trim.replaceAll("\\s+", " ") == "final val FixtureOp = 17")
      assertEquals(fixtureOps, 2)
      val before = source(output, "Instruction.scala")
      generate(input, ext, output)
      assertEquals(source(output, "Instruction.scala"), before)
    }
  }

  test("invalid opcodes fail before replacing existing generated files") {
    fixture(grammar()) { (input, ext, output) =>
      generate(input, ext, output)
      val before = source(output, "Instruction.scala")
      Files.writeString(input, grammar().replace("\"opcode\":7", "\"opcode\":65536"))
      val error = intercept[IllegalArgumentException](generate(input, ext, output))
      assert(error.getMessage.contains("between 0 and 65535"))
      assertEquals(source(output, "Instruction.scala"), before)
    }
  }

  test("a rule naming an ambiguous operand fails generation") {
    fixture(grammar(duplicatedOperands = Set("Initializer"))) { (input, ext, output) =>
      val error = intercept[IllegalArgumentException](generate(input, ext, output))
      assert(error.getMessage.contains("operands named Initializer"), error.getMessage)
    }
  }

  test("a rule naming a missing operand occurrence fails generation") {
    fixture(grammar(omittedOperands = Set("MemoryAccess"))) { (input, ext, output) =>
      val error = intercept[IllegalArgumentException](generate(input, ext, output))
      assert(error.getMessage.contains("operands named MemoryAccess"), error.getMessage)
    }
  }

  test("a rule naming an opcode the grammar does not have fails generation") {
    fixture(grammar(omitted = Set("OpGroupAll"))) { (input, ext, output) =>
      val error = intercept[IllegalArgumentException](generate(input, ext, output))
      assert(error.getMessage.contains("OpGroupAll is not in the grammar"), error.getMessage)
    }
  }

  test("a vulkan row whose quote is not in the pinned VU text fails generation") {
    generator.inDirectory { directory =>
      val validusage = directory.resolve("validusage.json")
      Files.writeString(
        validusage,
        """{"validation":{"StandaloneSpirv":{"core":[{"vuid":"VUID-StandaloneSpirv-None-04633",
          |"text":"Every entry point must have no return value and accept no arguments"}]}}}""".stripMargin
      )
      val documents = Map(SPIRVRules.Document.Vulkan -> VulkanRules.document(validusage))
      val vuid      = "VUID-StandaloneSpirv-None-04633"
      val rule      = VulkanRules.Rule(
        vuid,
        VulkanRules.Predicate.EntryPointSignature,
        Vector("VulkanCompute"),
        SPIRVRules.Citation.quoted(
          SPIRVRules.Document.Vulkan,
          "",
          vuid,
          "Every entry point must have no return value and accept no arguments"
        )
      )
      assert(GenerateSPIRVISA.renderVulkanRuleTable(Vector(rule), documents).contains(rule.vuid))
      val altered = rule.copy(citation =
        SPIRVRules.Citation.quoted(SPIRVRules.Document.Vulkan, "", vuid, "Every entry point must have a return value")
      )
      val error =
        intercept[IllegalArgumentException](GenerateSPIRVISA.renderVulkanRuleTable(Vector(altered), documents))
      assert(error.getMessage.contains(vuid), error.getMessage)
    }
  }

  test("duplicate extended instruction opcodes are rejected with a useful diagnostic") {
    fixture(grammar()) { (input, ext, output) =>
      Files.writeString(
        ext.resolve("extinst.opencl.std.100.grammar.json"),
        """{"instructions":[{"opname":"first","opcode":17},{"opname":"second","opcode":17}]}"""
      )
      val error = intercept[IllegalArgumentException](generate(input, ext, output))
      assert(error.getMessage.contains("duplicate extended instruction opcodes"))
      assert(!Files.exists(output))
    }
  }

  test("the Vulkan registry's SPIR-V tables parse into capability, extension and device fact data") {
    val registry = VulkanCapabilities.parse(
      """<registry>
        |  <types>
        |    <type category="struct" name="VkPhysicalDeviceFeatures">
        |      <member><type>VkBool32</type> <name>shaderInt64</name></member>
        |    </type>
        |    <type category="struct" name="VkPhysicalDeviceVulkan11Features">
        |      <member values="VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_1_1_FEATURES"><type>VkStructureType</type> <name>sType</name></member>
        |      <member><type>VkBool32</type> <name>storageBuffer16BitAccess</name></member>
        |    </type>
        |    <type category="struct" name="VkPhysicalDeviceVulkan11Properties">
        |      <member values="VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_1_1_PROPERTIES"><type>VkStructureType</type> <name>sType</name></member>
        |      <member><type>uint32_t</type> <name>subgroupSupportedOperations</name></member>
        |    </type>
        |    <type category="struct" name="VkPhysicalDeviceLimits">
        |      <member><type>uint32_t</type> <name>maxComputeSharedMemorySize</name></member>
        |      <member><type>uint32_t</type> <name>maxComputeWorkGroupSize</name>[3]</member>
        |      <member><type>float</type> <name>maxSamplerLodBias</name></member>
        |    </type>
        |  </types>
        |  <enums>
        |    <enum value="1" name="VK_TRUE"/>
        |    <enum bitpos="0" name="VK_SUBGROUP_FEATURE_BASIC_BIT"/>
        |  </enums>
        |  <spirvextensions>
        |    <spirvextension name="SPV_KHR_16bit_storage">
        |      <enable version="VK_VERSION_1_1"/>
        |      <enable extension="VK_KHR_16bit_storage"/>
        |    </spirvextension>
        |  </spirvextensions>
        |  <spirvcapabilities>
        |    <spirvcapability name="Int64">
        |      <enable struct="VkPhysicalDeviceFeatures" feature="shaderInt64" requires="VK_VERSION_1_0"/>
        |    </spirvcapability>
        |    <spirvcapability name="GroupNonUniform">
        |      <enable property="VkPhysicalDeviceVulkan11Properties" member="subgroupSupportedOperations" value="VK_SUBGROUP_FEATURE_BASIC_BIT" requires="VK_VERSION_1_1"/>
        |    </spirvcapability>
        |    <spirvcapability name="StorageBuffer16BitAccess">
        |      <enable struct="VkPhysicalDeviceVulkan11Features" feature="storageBuffer16BitAccess" requires="VK_VERSION_1_2"/>
        |    </spirvcapability>
        |  </spirvcapabilities>
        |</registry>""".stripMargin
    )
    assertEquals(registry.capabilities.map(_.name), Vector("Int64", "GroupNonUniform", "StorageBuffer16BitAccess"))
    assertEquals(registry.extensions.map(_.name), Vector("SPV_KHR_16bit_storage"))
    assertEquals(
      registry.extensions.head.enables.map(_.requires),
      Vector(Vector("VK_VERSION_1_1"), Vector("VK_KHR_16bit_storage"))
    )
    assertEquals(
      registry.structureTypes("VkPhysicalDeviceVulkan11Features"),
      "VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_1_1_FEATURES"
    )
    assertEquals(
      registry.integerMembers("VkPhysicalDeviceLimits").map(_.name),
      Vector("maxComputeSharedMemorySize", "maxComputeWorkGroupSize")
    )
    val values = Map("Int64" -> 11, "GroupNonUniform" -> 61, "StorageBuffer16BitAccess" -> 4438)
    val source = VulkanCapabilities.renderScala(registry, values)
    assert(source.contains("""property = "subgroupSupportedOperations", propertyValue = 1L"""), source)
    assert(source.contains("""requires = Vec("VK_VERSION_1_2")"""), source)
    val native = VulkanCapabilities.renderNative(registry)
    assert(native.contains("s0.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_1_1_FEATURES;"), native)
    assert(
      native.contains("""{"maxComputeWorkGroupSize[2]", static_cast<uint64_t>(limits.maxComputeWorkGroupSize[2])}"""),
      native
    )
    assert(!native.contains("maxSamplerLodBias"), native)
  }
}
