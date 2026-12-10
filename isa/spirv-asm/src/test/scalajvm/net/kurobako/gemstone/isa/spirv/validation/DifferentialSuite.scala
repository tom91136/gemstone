package net.kurobako.gemstone.isa.spirv.validation

import java.nio.charset.StandardCharsets
import java.nio.file.Files
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.isa.spirv.*
import net.kurobako.gemstone.isa.spirv.asm.Parser
import net.kurobako.gemstone.isa.spirv.validation.Differential.Gemstone
import net.kurobako.gemstone.isa.spirv.validation.Differential.Outcome
import net.kurobako.gemstone.isa.spirv.validation.Differential.Row
import net.kurobako.gemstone.isa.spirv.validation.Differential.Verdict
import net.kurobako.gemstone.testing.*
import scala.util.Using

class DifferentialSuite extends Suite {

  private def rejection(outcome: Outcome): Gemstone = Gemstone(outcome, Vec.empty[Validation.Issue])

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

  test("universal target clamps versions SPIRV-Tools does not know") {
    assertEquals(Differential.universal(Version(1, 2)), "spv1.2")
    assertEquals(Differential.universal(Version(1, 7)), "spv1.6")
    assertEquals(Differential.universal(Version(2, 0)), "spv1.6")
  }

  test("OpenCL target falls back to the universal environment past SPIR-V 1.2") {
    val parsed = parse(kernel)
    val old    = parsed.copy(header = parsed.header.copy(version = Version(1, 2)))
    assertEquals(Differential.target(old, Validation.Environment.OpenCLCompute), "opencl2.2")
    assertEquals(Differential.target(parsed, Validation.Environment.OpenCLCompute), "spv1.6")
  }

  test("disagreements are classified and agreements are not rows") {
    val module = parse(compute)
    assertEquals(Differential.verdict(module, rejection(Outcome.Accepted), Outcome.Accepted), None)
    assertEquals(
      Differential.verdict(module, rejection(Outcome.Rejected("bad")), Outcome.Rejected("other")),
      None
    )
    assertEquals(
      Differential.verdict(module, rejection(Outcome.Accepted), Outcome.Rejected("bad")),
      Some(Verdict.GemstoneWrong)
    )
    assertEquals(
      Differential.verdict(module, rejection(Outcome.Unsupported("old")), Outcome.Rejected("bad")),
      Some(Verdict.SpecificationAmbiguous)
    )
    assertEquals(
      Differential.verdict(module, rejection(Outcome.Undecodable("broken")), Outcome.Accepted),
      Some(Verdict.GemstoneWrong)
    )
  }

  test("a rejection backed by the grammar is a spirv-val miss") {
    val module  = parse(kernel)
    val without = module.copy(instructions = module.instructions.filterNot {
      case Instruction.Capability(capability) => Operand.unsigned(capability) == Capability.Kernel
      case _                                  => false
    })
    val check = Differential.gemstone(without, Validation.Environment.OpenCLCompute)
    assertEquals(check.outcome.label, "rejected")
    assertEquals(Differential.verdict(without, check, Outcome.Accepted), Some(Verdict.SpirvValMisses))
  }

  test("a rejection without grammar backing is Gemstone's") {
    val library = parse("OpCapability Shader\nOpCapability Linkage\nOpMemoryModel Logical GLSL450")
    val check   = Differential.gemstone(library, Validation.Environment.VulkanGraphics)
    assertEquals(check.outcome.label, "rejected")
    assertEquals(Differential.verdict(library, check, Outcome.Accepted), Some(Verdict.GemstoneWrong))
  }

  test("rejection evidence comes from the module and the grammar") {
    val module = parse(compute)
    assertEquals(
      Differential.rejection(module, Vec(Validation.Issue.UnsupportedVersion(Version(1, 7)))),
      Verdict.SpecificationAmbiguous
    )
    assertEquals(Differential.rejection(module, Vec(Validation.Issue.MissingKernelCapability)), Verdict.GemstoneWrong)
  }

  test("rule verdicts follow the rule's backing") {
    val module                             = parse(compute)
    def rule(id: String): Validation.Issue =
      Validation.Issue.InvalidRule(Validation.RuleViolation(0, id, "test", "detail".unsafe[NonEmpty[String]]))
    assertEquals(Differential.rejection(module, Vec(rule("L1.capability"))), Verdict.SpirvValMisses)
    assertEquals(Differential.rejection(module, Vec(rule("L1.version"))), Verdict.SpirvValMisses)
    assertEquals(Differential.rejection(module, Vec(rule("L0.layout.section"))), Verdict.GemstoneWrong)
    assertEquals(Differential.rejection(module, Vec(rule("L0.id.forward"))), Verdict.GemstoneWrong)
  }

  test("a warned module is classified by its findings under either policy") {
    val module = parse("""
      ; Version: 1.0
      OpCapability Kernel
      OpMemoryModel Physical64 OpenCL
      OpEntryPoint Kernel %main "main"
      OpDecorate %sum NoSignedWrap
      %void = OpTypeVoid
      %uint = OpTypeInt 32 0
      %one = OpConstant %uint 1
      %fn = OpTypeFunction %void
      %main = OpFunction %void None %fn
      %entry = OpLabel
      %sum = OpIAdd %uint %one %one
      OpReturn
      OpFunctionEnd
    """)
    val environment = Validation.Environment.OpenCLCompute
    val compatible  = Differential.gemstone(module, environment, Validation.Policy.Compatible)
    val strict      = Differential.gemstone(module, environment, Validation.Policy.Strict)
    assertEquals(compatible.outcome, Outcome.Accepted)
    assert(compatible.warnings.nonEmpty)
    assertEquals(
      Differential.verdict(module, compatible, Outcome.Accepted),
      Differential.verdict(module, strict, Outcome.Accepted)
    )
    assertEquals(
      Differential.verdict(module, compatible, Outcome.Rejected("error")),
      Differential.verdict(module, strict, Outcome.Rejected("error"))
    )
  }

  test("the mutation cap spreads across mutation kinds") {
    val mutants = Mutations.of(parse(compute), 10, 2)
    val kinds   = mutants.map(_.description.takeWhile(_ != ' ')).distinct
    assert(kinds.size >= 4, kinds)
  }

  test("id alternatives are a parameter") {
    val module                          = parse(compute)
    def idEdits(alternatives: Int): Int =
      Mutations.of(module, 200, alternatives).count(_.description.contains("(id "))
    assert(idEdits(3) > idEdits(1))
  }

  test("mutants are judged in the environment they infer") {
    Using.resource(files.Directory("gemstone-mutant-environment-")) { directory =>
      assume(SpirvTools.find("spirv-val").isDefined, "spirv-val is not installed")
      val tools  = SpirvTools.system(directory.path).fold(error => fail(error), identity)
      val corpus = directory.path.resolve("corpus")
      val _      = Files.createDirectories(corpus)
      val module = parse("""OpCapability Addresses
        |OpCapability Kernel
        |OpCapability Linkage
        |OpMemoryModel Physical64 OpenCL
        |OpEntryPoint Kernel %main "main"
        |%void = OpTypeVoid
        |%fn = OpTypeFunction %void
        |%main = OpFunction %void None %fn
        |%label = OpLabel
        |OpReturn
        |OpFunctionEnd""".stripMargin)
      val bytes  = ISA.encode(module).fold(error => fail(error.message), identity)
      val _      = Files.write(corpus.resolve("library.spv"), bytes.toArray)
      val result = Campaign.run(Campaign.Options(Vec(corpus), 1, 48, 2, 0, 50, None), tools)
      assert(
        !result.rows.exists(row => row.mutation == "drop OpEntryPoint" && row.environment == "OpenCLCompute"),
        result.rows.mkString("\n")
      )
    }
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
    assertEquals(Triage.rows(Triage.render(Vec("note"), Vec(row))).fold(fail(_), identity), Vec(row))
  }

  test("triage parsing rejects malformed rows") {
    Triage.rows("garbage") match {
      case Left(message) => assert(message.contains("garbage"))
      case Right(rows)   => fail(s"expected a malformed row to fail, found $rows")
    }
    assert(Triage.rows("# only metadata\n").exists(_.isEmpty))
  }

  test("triage details stay inside one cell") {
    assertEquals(Triage.detail("first\tsecond\nthird"), "first second third")
    assert(Triage.detail("x" * 1000).length <= 400)
  }

  test("mutations are deterministic, bounded and one edit apart") {
    val module  = parse(compute)
    val mutants = Mutations.of(module, 24, 2)
    assertEquals(mutants.size, 24)
    assertEquals(Mutations.of(module, 24, 2).map(_.description), mutants.map(_.description))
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
      assertEquals(Differential.gemstone(module, environment).outcome, Outcome.Accepted)
      assertEquals(tools.validate(encoded, target), Outcome.Accepted)

      val broken      = parse(compute.replace("LocalSize 1 1 1", "LocalSize 0 1 1"))
      val brokenBytes = ISA.encode(broken).fold(error => fail(error.message), identity)
      val reference   = tools.validate(brokenBytes, target)
      assert(!reference.accepted)
      val check = Differential.gemstone(broken, environment)
      assertEquals(check.outcome, Outcome.Accepted)
      assertEquals(Differential.verdict(broken, check, reference), Some(Verdict.GemstoneWrong))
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

  private def triage(): Vec[Row] = Triage.rows(resource("/spirv-validation/triage.tsv")).fold(fail(_), identity)

  private def rule(signature: String): String = {
    val withoutVuid = signature.replaceAll("\\[VUID-[^\\]]*\\]", " ")
    val sentence    = withoutVuid.split("\\. ").headOption.getOrElse(withoutVuid).stripSuffix(".")
    Differential
      .normalise(sentence.replaceAll("%[A-Za-z0-9_]+", " ").replaceAll("[0-9]+", " "))
      .take(80)
  }

  test("the committed triage parses and keeps unique ids") {
    val rows = triage()
    assert(rows.nonEmpty)
    assertEquals(rows.map(_.id).distinct.size, rows.size)
    assert(rows.forall(_.verdict.label.nonEmpty))
  }

  test("committed reduced cases still reproduce their triage rows") {
    val rows = triage().filter(_.reduced != "-")
    Using.resource(files.Directory("gemstone-reduced-suite-")) { directory =>
      assume(
        SpirvTools.find("spirv-val").isDefined && SpirvTools.find("spirv-as").isDefined,
        "spirv-val and spirv-as are not installed"
      )
      val tools = SpirvTools.system(directory.path).fold(error => fail(error), identity)
      rows.groupBy(_.reduced).toVector.sortBy((name, _) => name).foreach { (name, group) =>
        val row         = group.head
        val text        = resource(s"/spirv-validation/reduced/$name")
        val module      = parse(text)
        val environment =
          Differential.environment(row.environment).getOrElse(fail(s"unknown environment ${row.environment}"))
        assertEquals(Differential.gemstone(module, environment).outcome, Outcome.Accepted, name)
        val bytes     = tools.assemble(text, versionTarget(text)).getOrElse(fail(s"$name does not assemble"))
        val reference = tools.validate(bytes, row.target)
        val expected  = rule(Differential.signature(row.spirvValDetail))
        val obtained  = rule(Differential.signature(reference.detail))
        val shorter   = if (obtained.length < expected.length) obtained else expected
        val longer    = if (obtained.length < expected.length) expected else obtained
        assert(
          shorter.length >= 20 && longer.startsWith(shorter),
          s"$name: expected $expected, obtained $obtained; target ${row.target}; validator ${tools.validator}; ${bytes.length} bytes:\n${tools.disassemble(bytes).getOrElse("<no disassembly>")}"
        )
      }
    }
  }

  private def versionTarget(text: String): String =
    text.linesIterator
      .collectFirst { case line if line.startsWith("; Version: ") => "spv" + line.stripPrefix("; Version: ").trim }
      .getOrElse("spv1.0")
}
