package net.kurobako.gemstone.isa.spirv.validation

import java.nio.file.Files
import java.nio.file.Path
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.isa.spirv.*
import net.kurobako.gemstone.testing.*
import scala.concurrent.duration.*

final class SpirvTools(
    val validator: Path,
    val reducer: Option[Path],
    val disassembler: Option[Path],
    val assembler: Option[Path],
    directory: Path
) {

  def version: String = {
    val result = process.run(Seq(validator.toString, "--version"), directory, Map.empty, Set.empty, 60.seconds)
    if (result.exit == 0) result.stdout.linesIterator.nextOption().getOrElse("unknown") else "unknown"
  }

  def assemble(text: String, target: String): Option[Vec[Byte]] = assembler.flatMap { executable =>
    val source = directory.resolve("assemble.spvasm")
    val output = directory.resolve("assemble.spv")
    val _      = Files.writeString(source, text)
    val _      = Files.deleteIfExists(output)
    val result = process.run(
      Seq(executable.toString, "--target-env", target, source.toString, "-o", output.toString),
      directory,
      Map.empty,
      Set.empty,
      60.seconds
    )
    Option.when(result.exit == 0 && Files.isRegularFile(output))(()).map { _ =>
      Vec.unsafeWrapArray(Files.readAllBytes(output))
    }
  }

  def validate(bytes: Vec[Byte], target: String): Differential.Outcome =
    validate(bytes, Some(target))

  def validateUniversally(bytes: Vec[Byte]): Differential.Outcome = validate(bytes, None)

  private def validate(bytes: Vec[Byte], target: Option[String]): Differential.Outcome = {
    val file   = directory.resolve("candidate.spv")
    val _      = Files.write(file, bytes.toArray)
    val result = process.run(
      Seq(validator.toString) ++ target.toVector.flatMap(value => Seq("--target-env", value)) ++ Seq(file.toString),
      directory,
      Map.empty,
      Set.empty,
      60.seconds
    )
    if (result.exit == 0) Differential.Outcome.Accepted
    else Differential.Outcome.Rejected((result.stderr + "\n" + result.stdout).trim)
  }

  def disassemble(bytes: Vec[Byte]): Option[String] = disassembler.flatMap { executable =>
    val file   = directory.resolve("disassemble.spv")
    val _      = Files.write(file, bytes.toArray)
    val result = process.run(Seq(executable.toString, file.toString), directory, Map.empty, Set.empty, 60.seconds)
    Option.when(result.exit == 0)(result.stdout)
  }

  def reduce(module: Module, target: String, signature: String, stepLimit: Int): Option[Module] =
    for {
      executable <- reducer
      bytes      <- ISA.encode(module).toOption
      _          <- Option.when(validateUniversally(bytes).accepted)(())
      reduced    <- reduce(executable, bytes, target, signature, stepLimit)
    } yield reduced

  private def reduce(
      executable: Path,
      bytes: Vec[Byte],
      target: String,
      signature: String,
      stepLimit: Int
  ): Option[Module] = {
    val input  = directory.resolve("reduce-input.spv")
    val output = directory.resolve("reduce-output.spv")
    val script = directory.resolve("interesting.sh")
    val _      = Files.write(input, bytes.toArray)
    val _      = Files.writeString(script, SpirvTools.InterestingScript)
    val _      = Files.deleteIfExists(output)
    val _      = process.run(
      Seq(
        executable.toString,
        input.toString,
        "-o",
        output.toString,
        s"--step-limit=$stepLimit",
        "--",
        "/bin/sh",
        script.toString,
        SpirvTools.shellQuote(validator.toString),
        SpirvTools.shellQuote(target),
        SpirvTools.shellQuote(signature),
        SpirvTools.shellQuote(disassembler.map(_.toString).getOrElse(""))
      ),
      directory,
      Map.empty,
      Set.empty,
      5.minutes
    )
    Option.when(Files.isRegularFile(output))(()).flatMap { _ =>
      ISA.decode(Vec.unsafeWrapArray(Files.readAllBytes(output))).toOption
    }
  }
}

object SpirvTools {
  private val InterestingScript: String =
    """#!/bin/sh
      |validator="$1"
      |target="$2"
      |expected="$3"
      |disassembler="$4"
      |module="$5"
      |if [ -n "$disassembler" ]; then
      |  "$disassembler" "$module" 2>/dev/null | grep -q 'OpEntryPoint' || exit 1
      |fi
      |out=$("$validator" --target-env "$target" "$module" 2>&1)
      |status=$?
      |[ "$status" -ne 0 ] || exit 1
      |first=$(printf '%s\n' "$out" | sed '/^[[:space:]]*$/d' | sed -n '1p' | sed 's/^error: line [0-9][0-9]*: //' | tr -s '[:space:]' ' ' | sed 's/^ //; s/ $//')
      |case "$first" in
      |  "$expected"*) exit 0 ;;
      |esac
      |exit 1
      |""".stripMargin

  private def shellQuote(value: String): String = "'" + value.replace("'", "'\\''") + "'"

  def system(
      directory: Path,
      validator: Option[Path] = None,
      pinned: Option[Path] = sys.props.get("gemstone.spirv.tools").map(Path.of(_))
  ): Either[String, SpirvTools] =
    pinned match {
      case Some(bin) =>
        val required = Vector("spirv-val", "spirv-as", "spirv-dis", "spirv-reduce")
        val missing  = required.filterNot(name => Files.isExecutable(bin.resolve(name)))
        if (missing.nonEmpty)
          Left(s"the pinned SPIRV-Tools in $bin lack ${missing.mkString(", ")}; prepare them with 'sbt spirvAsm/test'")
        else {
          val tools = new SpirvTools(
            validator.getOrElse(bin.resolve("spirv-val")),
            Some(bin.resolve("spirv-reduce")),
            Some(bin.resolve("spirv-dis")),
            Some(bin.resolve("spirv-as")),
            directory
          )
          if (validator.isDefined) Right(tools) else checked(tools, bin)
        }
      case None =>
        validator match {
          case Some(executable) => Right(new SpirvTools(executable, None, None, None, directory))
          case None             =>
            Left(
              "spirv-val is not configured; prepare the pinned SPIRV-Tools with 'sbt spirvAsm/test' or pass --spirv-val"
            )
        }
    }

  private def checked(tools: SpirvTools, bin: Path): Either[String, SpirvTools] = {
    val stamp    = bin.getParent.resolve("VERSION")
    val expected =
      if (Files.isRegularFile(stamp)) Files.readString(stamp).trim.split(' ').headOption.getOrElse("") else ""
    val actual = tools.version.split(' ').lift(1).map(_.stripSuffix(",")).getOrElse(tools.version)
    if (expected.isEmpty)
      Left(s"the pinned SPIRV-Tools in $bin have no VERSION stamp; prepare them with 'sbt spirvAsm/test'")
    else if (actual != expected)
      Left(
        s"spirv-val in $bin reports $actual but the pin is $expected; prepare the pinned tools with 'sbt spirvAsm/test'"
      )
    else Right(tools)
  }
}
