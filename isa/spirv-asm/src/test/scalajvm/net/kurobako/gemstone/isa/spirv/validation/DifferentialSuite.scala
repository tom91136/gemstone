package net.kurobako.gemstone.isa.spirv.validation

import java.nio.charset.StandardCharsets
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.isa.spirv.*
import net.kurobako.gemstone.isa.spirv.asm.Parser
import net.kurobako.gemstone.isa.spirv.validation.Differential.Outcome
import net.kurobako.gemstone.isa.spirv.validation.Differential.Row
import net.kurobako.gemstone.isa.spirv.validation.Differential.Verdict
import net.kurobako.gemstone.testing.*
import scala.util.Using

class DifferentialSuite extends Suite {

  private def parse(source: String): Module = Parser.parse(source).fold(error => fail(error.toString), identity)

  private val compute: String =
    """OpCapability Shader
      |OpMemoryModel Logical GLSL450
      |OpEntryPoint GLCompute %main "main"
      |OpExecutionMode %main LocalSize 1 1 1
      |%void = OpTypeVoid
      |%fn = OpTypeFunction %void
      |%main = OpFunction %void None %fn
      |%label = OpLabel
      |OpReturn
      |OpFunctionEnd""".stripMargin

  private val kernel: String =
    """OpCapability Kernel
      |OpMemoryModel Physical64 OpenCL
      |OpEntryPoint Kernel %main "main"
      |%void = OpTypeVoid
      |%fn = OpTypeFunction %void
      |%main = OpFunction %void None %fn
      |%label = OpLabel
      |OpReturn
      |OpFunctionEnd""".stripMargin

  test("environment follows the entry point, then the OpenCL markers") {
    assertEquals(Differential.environment(parse(compute)), Validation.Environment.VulkanCompute)
    assertEquals(Differential.environment(parse(kernel)), Validation.Environment.OpenCLCompute)
    assertEquals(
      Differential.environment(parse("OpCapability Kernel\nOpMemoryModel Physical64 OpenCL")),
      Validation.Environment.OpenCLLibrary
    )
    assertEquals(
      Differential.environment(parse("OpCapability Shader\n%glsl = OpExtInstImport \"GLSL.std.450\"")),
      Validation.Environment.VulkanGraphics
    )
  }

  test("Vulkan target follows the SPIR-V version") {
    assertEquals(Differential.vulkan(Version(1, 0)), "vulkan1.0")
    assertEquals(Differential.vulkan(Version(1, 1)), "vulkan1.1")
    assertEquals(Differential.vulkan(Version(1, 3)), "vulkan1.1")
    assertEquals(Differential.vulkan(Version(1, 4)), "vulkan1.1spv1.4")
    assertEquals(Differential.vulkan(Version(1, 5)), "vulkan1.2")
    assertEquals(Differential.vulkan(Version(1, 6)), "vulkan1.3")
  }

  test("OpenCL target falls back to the universal environment past SPIR-V 1.2") {
    val parsed = parse(kernel)
    val old    = parsed.copy(header = parsed.header.copy(version = Version(1, 2)))
    assertEquals(Differential.target(old, Validation.Environment.OpenCLCompute), "opencl2.2")
    assertEquals(Differential.target(parsed, Validation.Environment.OpenCLCompute), "spv1.6")
  }

  test("disagreements are classified and agreements are not rows") {
    assertEquals(Differential.verdict(Outcome.Accepted, Outcome.Accepted), None)
    assertEquals(Differential.verdict(Outcome.Rejected("bad"), Outcome.Rejected("other")), None)
    assertEquals(
      Differential.verdict(Outcome.Accepted, Outcome.Rejected("bad")),
      Some(Verdict.GemstoneWrong)
    )
    assertEquals(
      Differential.verdict(Outcome.Rejected("bad"), Outcome.Accepted),
      Some(Verdict.SpecificationAmbiguous)
    )
    assertEquals(
      Differential.verdict(Outcome.Unsupported("old"), Outcome.Rejected("bad")),
      Some(Verdict.SpecificationAmbiguous)
    )
    assertEquals(
      Differential.verdict(Outcome.Undecodable("broken"), Outcome.Accepted),
      Some(Verdict.GemstoneWrong)
    )
  }

  test("triage rows round-trip through the tab-separated form") {
    val row = Row(
      id = "D0001",
      source = "conformance",
      module = "a/b.spv",
      mutation = "-",
      environment = "VulkanCompute",
      target = "vulkan1.1",
      gemstone = "accepted",
      spirvVal = "rejected",
      verdict = Verdict.GemstoneWrong,
      gemstoneDetail = "",
      spirvValDetail = "invalid workgroup size",
      reduced = "R000.spvasm"
    )
    assertEquals(Triage.parse(Triage.line(row)), Some(row))
    assertEquals(Triage.rows(Triage.render(Vec("note"), Vec(row))), Vec(row))
  }

  test("triage details stay inside one cell") {
    assertEquals(Triage.detail("first\tsecond\nthird"), "first second third")
    assert(Triage.detail("x" * 1000).length <= 400)
  }

  test("mutations are deterministic, bounded and one edit apart") {
    val module  = parse(compute)
    val mutants = Mutations.of(module, 24)
    assertEquals(mutants.size, 24)
    assertEquals(Mutations.of(module, 24).map(_.description), mutants.map(_.description))
    assertEquals(mutants.head.module.instructions.size, module.instructions.size - 1)
    assert(mutants.forall(mutant => mutant.module.header.bound.raw >= 1))
  }

  test("spirv-val and Gemstone agree on a valid module and disagree one rule away") {
    Using.resource(files.Directory("gemstone-differential-suite-")) { directory =>
      assume(SpirvTools.find("spirv-val").isDefined, "spirv-val is not installed")
      val tools       = SpirvTools.system(directory.path).fold(error => fail(error), identity)
      val module      = parse(compute)
      val target      = Differential.target(module, Validation.Environment.VulkanCompute)
      val environment = Differential.environment(module)
      val encoded     = ISA.encode(module).fold(error => fail(error.message), identity)
      assertEquals(Differential.gemstone(module, environment), Outcome.Accepted)
      assertEquals(tools.validate(encoded, target), Outcome.Accepted)

      val broken      = parse(compute.replace("LocalSize 1 1 1", "LocalSize 0 1 1"))
      val brokenBytes = ISA.encode(broken).fold(error => fail(error.message), identity)
      val reference   = tools.validate(brokenBytes, target)
      assert(!reference.accepted)
      assertEquals(Differential.gemstone(broken, environment), Outcome.Accepted)
      assertEquals(Differential.verdict(Outcome.Accepted, reference), Some(Verdict.GemstoneWrong))
    }
  }

  test("spirv-reduce minimises a disagreement") {
    Using.resource(files.Directory("gemstone-reduce-suite-")) { directory =>
      assume(
        SpirvTools.find("spirv-val").isDefined && SpirvTools.find("spirv-reduce").isDefined,
        "spirv-val and spirv-reduce are not installed"
      )
      val tools     = SpirvTools.system(directory.path).fold(error => fail(error), identity)
      val broken    = parse(compute.replace("OpExecutionMode %main LocalSize 1 1 1\n", ""))
      val target    = Differential.target(broken, Validation.Environment.VulkanCompute)
      val bytes     = ISA.encode(broken).fold(error => fail(error.message), identity)
      val reference = tools.validate(bytes, target)
      val signature = Differential.signature(reference.detail)
      assert(signature.nonEmpty)
      val reduced = tools.reduce(broken, target, signature, 50)
      assert(reduced.nonEmpty, s"no reduction of: ${reference.detail}")
    }
  }

  private def resource(name: String): String =
    Using.resource(getClass.getResourceAsStream(name)) { stream =>
      Option(stream).fold(fail(s"no resource $name"))(input => String(input.readAllBytes(), StandardCharsets.UTF_8))
    }

  test("the committed triage parses and keeps unique ids") {
    val rows = Triage.rows(resource("/spirv-validation/triage.tsv"))
    assert(rows.nonEmpty)
    assertEquals(rows.map(_.id).distinct.size, rows.size)
    assert(rows.forall(_.verdict.label.nonEmpty))
  }

  test("committed reduced cases still reproduce their triage rows") {
    val rows = Triage.rows(resource("/spirv-validation/triage.tsv")).filter(_.reduced != "-")
    Using.resource(files.Directory("gemstone-reduced-suite-")) { directory =>
      assume(SpirvTools.find("spirv-val").isDefined, "spirv-val is not installed")
      val tools = SpirvTools.system(directory.path).fold(error => fail(error), identity)
      rows.groupBy(_.reduced).toVector.sortBy((name, _) => name).foreach { (name, group) =>
        val row         = group.head
        val module      = parse(resource(s"/spirv-validation/reduced/$name"))
        val environment =
          Differential.environment(row.environment).getOrElse(fail(s"unknown environment ${row.environment}"))
        assertEquals(Differential.gemstone(module, environment), Outcome.Accepted, name)
        val bytes     = ISA.encode(module).fold(error => fail(error.message), identity)
        val reference = tools.validate(bytes, row.target)
        assert(!reference.accepted, s"$name: ${reference.detail}")
      }
    }
  }
}
