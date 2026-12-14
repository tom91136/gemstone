package net.kurobako.gemstone.server

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.isa.spirv.*
import net.kurobako.gemstone.testing.*

class ValidateCommandSuite extends Suite {

  private val openCL: String =
    """OpCapability Addresses
      |OpCapability Kernel
      |OpCapability Int8
      |OpCapability Int16
      |OpCapability Int64
      |OpCapability Float16
      |OpCapability Float64
      |OpCapability Vector16
      |%opencl = OpExtInstImport "OpenCL.std"
      |OpMemoryModel Physical64 OpenCL""".stripMargin

  private val validKernel: Module = parse(
    s"""$openCL
       |OpEntryPoint Kernel %main "main"
       |%void = OpTypeVoid
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpReturn
       |OpFunctionEnd""".stripMargin
  )

  private val forwardReference: Module = parse(
    s"""$openCL
       |OpEntryPoint Kernel %main "main"
       |%void = OpTypeVoid
       |%uint = OpTypeInt 32 0
       |%zero = OpConstant %uint 0
       |%one = OpConstant %uint 1
       |%fn = OpTypeFunction %void
       |%main = OpFunction %void None %fn
       |%entry = OpLabel
       |OpBranch %body
       |%body = OpLabel
       |%first = OpIAdd %uint %later %one
       |%later = OpIAdd %uint %zero %one
       |OpReturn
       |OpFunctionEnd""".stripMargin
  )

  private val missingCapability: Module = parse(
    """OpCapability Addresses
      |OpMemoryModel Physical64 OpenCL
      |OpEntryPoint Kernel %main "main"
      |%void = OpTypeVoid
      |%fn = OpTypeFunction %void
      |%main = OpFunction %void None %fn
      |%entry = OpLabel
      |OpReturn
      |OpFunctionEnd""".stripMargin
  )

  private def parse(source: String): Module =
    asm.Parser.parse(source).fold(error => fail(s"$error in\n$source"), identity)

  private def image(module: Module): Vec[Byte] =
    ISA.encode(module).fold(error => fail(error.message.raw), identity)

  private final case class Result(status: Int, stdout: String, stderr: String)

  private def run(arguments: String*)(stdin: Vec[Byte] = Vec.empty[Byte]): Result = {
    val action  = CLI.command.parse(Vec("validate") ++ Vec.from(arguments)).fold(help => fail(help.toString), identity)
    val options = action match {
      case CLI.Action.ValidateModules(options) => options
      case other                               => fail(s"expected a validate action, found $other")
    }
    val out    = ByteArrayOutputStream()
    val err    = ByteArrayOutputStream()
    val status = Validate.run(
      options,
      ByteArrayInputStream(Vec.toArray(stdin)),
      PrintStream(out, true),
      PrintStream(err, true)
    )
    Result(status, out.toString(StandardCharsets.UTF_8), err.toString(StandardCharsets.UTF_8))
  }

  private def write(directory: Path, name: String, bytes: Vec[Byte]): Path = {
    val path = directory.resolve(name)
    val _    = Files.write(path, Vec.toArray(bytes))
    path
  }

  test("an accepted module is summarised and exits zero") {
    files.temporary { directory =>
      val path   = write(directory, "kernel.spv", image(validKernel))
      val result = run(path.toString)()
      assertEquals(result.status, 0, result.stderr)
      assertEquals(result.stdout, s"$path: accepted${System.lineSeparator()}")
      assertEquals(result.stderr, "")
    }
  }

  test("a module rejected under both policies reports its findings and exits one") {
    files.temporary { directory =>
      val path       = write(directory, "rejected.spv", image(missingCapability))
      val compatible = run(path.toString)()
      assertEquals(compatible.status, 1, compatible.stderr)
      assert(compatible.stdout.contains(s"$path: rejected"), compatible.stdout)
      assert(compatible.stderr.contains("OpCapability Kernel is required"), compatible.stderr)
      val strict = run("--checks", "strict", path.toString)()
      assertEquals(strict.status, 1, strict.stderr)
      assert(strict.stdout.contains(s"$path: rejected"), strict.stdout)
      assert(strict.stderr.contains("OpCapability Kernel is required"), strict.stderr)
    }
  }

  test("a rule violation warns under the compatible policy and rejects under strict") {
    files.temporary { directory =>
      val path       = write(directory, "forward.spv", image(forwardReference))
      val compatible = run(path.toString)()
      assertEquals(compatible.status, 0, compatible.stderr)
      assert(compatible.stdout.contains(s"$path: accepted with"), compatible.stdout)
      assert(compatible.stderr.contains("L0.id.forward"), compatible.stderr)
      assert(compatible.stderr.contains("OpIAdd"), compatible.stderr)
      assert(compatible.stderr.contains("SPIR-V specification"), compatible.stderr)
      val strict = run("--checks", "strict", path.toString)()
      assertEquals(strict.status, 1, strict.stderr)
      assert(strict.stdout.contains(s"$path: rejected"), strict.stdout)
      assert(strict.stderr.contains("L0.id.forward"), strict.stderr)
    }
  }

  test("a truncated file exits two and names the word offset") {
    files.temporary { directory =>
      val path   = write(directory, "truncated.spv", image(validKernel).take(24))
      val result = run(path.toString)()
      assertEquals(result.status, 2, result.stderr)
      assert(result.stderr.contains("word"), result.stderr)
      assert(result.stderr.contains(path.toString), result.stderr)
      assertEquals(result.stdout, "")
    }
  }

  test("a missing file exits two") {
    files.temporary { directory =>
      val path   = directory.resolve("absent.spv")
      val result = run(path.toString)()
      assertEquals(result.status, 2, result.stderr)
      assert(result.stderr.contains(path.toString), result.stderr)
      assertEquals(result.stdout, "")
    }
  }

  test("several files are each reported and the worst status wins") {
    files.temporary { directory =>
      val accepted  = write(directory, "accepted.spv", image(validKernel))
      val truncated = write(directory, "truncated.spv", image(validKernel).take(24))
      val absent    = directory.resolve("absent.spv")
      val result    = run(accepted.toString, truncated.toString, absent.toString)()
      assertEquals(result.status, 2, result.stderr)
      assert(result.stdout.contains(s"$accepted: accepted"), result.stdout)
      assert(result.stderr.contains(truncated.toString), result.stderr)
      assert(result.stderr.contains(absent.toString), result.stderr)
    }
  }

  test("standard input is read for the dash argument") {
    val result = run("-")(image(validKernel))
    assertEquals(result.status, 0, result.stderr)
    assert(result.stdout.contains("-: accepted"), result.stdout)
    assertEquals(result.stderr, "")
  }

  test("the target overrides the environment the module infers") {
    files.temporary { directory =>
      val path   = write(directory, "kernel.spv", image(validKernel))
      val vulkan = run("--target", "vulkan", path.toString)()
      assertEquals(vulkan.status, 1, vulkan.stderr)
      assert(vulkan.stderr.contains("OpCapability Shader is required"), vulkan.stderr)
      val graphics = run("--target", "vulkan-graphics", path.toString)()
      assertEquals(graphics.status, 1, graphics.stderr)
      assert(graphics.stderr.contains("Vertex or Fragment"), graphics.stderr)
    }
  }

  test("an incomplete module says why and is not accepted") {
    files.temporary { directory =>
      val newer  = validKernel.copy(header = validKernel.header.copy(version = Version(1, 7)))
      val path   = write(directory, "newer.spv", image(newer))
      val result = run(path.toString)()
      assertEquals(result.status, 1, result.stderr)
      assert(result.stdout.contains(s"$path: incomplete"), result.stdout)
      assert(result.stderr.contains("SPIR-V 1.7"), result.stderr)
    }
  }
}
