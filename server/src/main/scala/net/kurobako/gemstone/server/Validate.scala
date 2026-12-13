package net.kurobako.gemstone.server

import java.io.InputStream
import java.io.PrintStream
import java.nio.file.Files
import java.nio.file.Path
import net.kurobako.gemstone.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.isa.spirv.*
import net.kurobako.gemstone.string.*
import scala.util.control.NonFatal

object Validate {
  object Target {
    def parse(value: String): Either[String, Target] = value.toLowerCaseRoot match {
      case "universal"       => Right(Target.Universal)
      case "opencl"          => Right(Target.OpenCL)
      case "opencl-library"  => Right(Target.OpenCLLibrary)
      case "vulkan"          => Right(Target.Vulkan)
      case "vulkan-graphics" => Right(Target.VulkanGraphics)
      case _                 =>
        Left(
          s"unknown validation target '$value': expected universal, opencl, opencl-library, vulkan, or vulkan-graphics"
        )
    }
  }

  enum Target derives CanEqual {
    case Universal, OpenCL, OpenCLLibrary, Vulkan, VulkanGraphics

    def environment(module: Module): Validation.Environment = this match {
      case Universal      => Validation.environment(module)
      case OpenCL         => Validation.Environment.OpenCLCompute
      case OpenCLLibrary  => Validation.Environment.OpenCLLibrary
      case Vulkan         => Validation.Environment.VulkanCompute
      case VulkanGraphics => Validation.Environment.VulkanGraphics
    }
  }

  case class Options(policy: Validation.Policy, target: Target, inputs: Vec[String])

  @SuppressWarnings(Array("scalafix:ForbiddenAPIs"))
  def standardInput: InputStream = System.in

  def run(options: Options, stdin: InputStream, out: PrintStream, err: PrintStream): Int = {
    lazy val standardInput: Vec[Byte] = readAll(stdin)
    options.inputs.foldLeft(0) { (worst, input) =>
      val bytes = if (input == "-") Right(standardInput)
      else
        try Right(Vec.unsafeWrapArray(Files.readAllBytes(Path.of(input))))
        catch { case NonFatal(error) => Left(throwables.detail(error)) }
      val status = bytes match {
        case Left(detail) => err.println(s"$input: cannot read: $detail"); 2
        case Right(image) => ISA.decode(image) match {
            case Left(error)   => err.println(s"$input: ${error.message.raw}"); 2
            case Right(module) =>
              val report   = Validation.check(module, options.target.environment(module), options.policy)
              val reported = report.warnings.toVector.view ++
                (report.outcome match {
                  case ValidationOutcome.Accepted           => Vector.empty
                  case ValidationOutcome.Rejected(issues)   => issues.toVector
                  case ValidationOutcome.Incomplete(issues) => issues.toVector
                })
              reported.foreach(issue => err.println(finding(input, module, issue)))
              report.outcome match {
                case ValidationOutcome.Accepted =>
                  val warnings = report.warnings.size
                  out.println(
                    if (warnings == 0) s"$input: accepted"
                    else s"$input: accepted with $warnings ${if (warnings == 1) "warning" else "warnings"}"
                  )
                  0
                case ValidationOutcome.Rejected(_)        => out.println(s"$input: rejected"); 1
                case ValidationOutcome.Incomplete(issues) =>
                  out.println(s"$input: incomplete: ${issues.map(_.message.raw).mkString("; ")}")
                  1
              }
          }
      }
      math.max(worst, status)
    }
  }

  private def readAll(stdin: InputStream): Vec[Byte] = {
    val chunk = Array.ofDim[Byte](8192)
    Vec.from(Iterator.continually(stdin.read(chunk)).takeWhile(_ >= 0).flatMap(count => chunk.view.take(count)))
  }

  private def finding(file: String, module: Module, issue: Validation.Issue): String = {
    val index = issue match {
      case Validation.Issue.InvalidRule(violation)    => Some(violation.instruction)
      case Validation.Issue.InvalidOperand(violation) => Some(violation.instruction)
      case _                                          => None
    }
    val text = index.flatMap(index => module.instructions.lift(index))
      .map(instruction => spirv.asm.Printer.render(module, instruction) + ": ")
    s"$file: ${text.getOrElse("")}${issue.message.raw}"
  }
}
