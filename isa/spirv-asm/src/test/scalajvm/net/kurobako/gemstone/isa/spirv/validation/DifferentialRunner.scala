package net.kurobako.gemstone.isa.spirv.validation

import java.nio.file.Files
import java.nio.file.Path
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.isa.spirv.Validation
import net.kurobako.gemstone.testing.*
import scala.annotation.tailrec
import scala.util.Using

object DifferentialRunner {

  private val Usage: String =
    """usage: DifferentialRunner --corpus <dir> [--corpus <dir>...] --output <triage.tsv> [options]
      |  --base-limit <n>      valid modules mutated per environment (default 3)
      |  --mutation-limit <n>  mutants generated per base module (default 64)
      |  --id-alternatives <n> alternative ids tried per id operand (default 2)
      |  --reduce-limit <n>    disagreement classes minimised with spirv-reduce (default 16)
      |  --step-limit <n>      spirv-reduce step limit per reduction (default 500)
      |  --reduced-dir <dir>   write minimised cases here as assembly text
      |  --spirv-val <path>    validator executable (default: the pinned SPIRV-Tools build)
      |  --validation <mode>   Gemstone validation policy: strict (default) or compatible
      |""".stripMargin

  private case class Invocation(options: Campaign.Options, output: Path, validator: Option[Path])

  def main(args: Array[String]): Unit =
    if (args.contains("--help")) println(Usage)
    else {
      val invocation = parse(args.toVector)
      Using.resource(files.Directory("gemstone-spirv-validation-run-")) { directory =>
        val tools = SpirvTools
          .system(directory.path, invocation.validator)
          .fold(error => throw IllegalArgumentException(error), identity)
        val result = Campaign.run(invocation.options, tools)
        Option(invocation.output.getParent).foreach(Files.createDirectories(_))
        val _ = Files.writeString(invocation.output, Triage.render(result.metadata, result.rows))
        result.metadata.foreach(println)
      }
    }

  private def parse(arguments: Vector[String]): Invocation = {
    val defaults = Campaign.Options(
      corpora = Vec.empty,
      baseLimit = 3,
      mutationLimit = 64,
      idAlternatives = 2,
      reduceLimit = 16,
      stepLimit = 500,
      reducedDirectory = None
    )
    val parsed = loop(arguments.toList, Invocation(defaults, Path.of("triage.tsv"), None))
    if (parsed.options.corpora.isEmpty) throw IllegalArgumentException("at least one --corpus is required")
    parsed
  }

  @tailrec
  private def loop(remaining: List[String], invocation: Invocation): Invocation = remaining match {
    case Nil                         => invocation
    case "--corpus" :: value :: tail =>
      loop(
        tail,
        invocation.copy(options = invocation.options.copy(corpora = invocation.options.corpora :+ Path.of(value)))
      )
    case "--output" :: value :: tail =>
      loop(tail, invocation.copy(output = Path.of(value)))
    case "--base-limit" :: value :: tail =>
      loop(tail, invocation.copy(options = invocation.options.copy(baseLimit = number(value))))
    case "--mutation-limit" :: value :: tail =>
      loop(tail, invocation.copy(options = invocation.options.copy(mutationLimit = number(value))))
    case "--id-alternatives" :: value :: tail =>
      loop(tail, invocation.copy(options = invocation.options.copy(idAlternatives = number(value))))
    case "--reduce-limit" :: value :: tail =>
      loop(tail, invocation.copy(options = invocation.options.copy(reduceLimit = number(value))))
    case "--step-limit" :: value :: tail =>
      loop(tail, invocation.copy(options = invocation.options.copy(stepLimit = number(value))))
    case "--reduced-dir" :: value :: tail =>
      loop(tail, invocation.copy(options = invocation.options.copy(reducedDirectory = Some(Path.of(value)))))
    case "--spirv-val" :: value :: tail =>
      loop(tail, invocation.copy(validator = Some(Path.of(value))))
    case "--validation" :: value :: tail =>
      val policy = value match {
        case "strict"     => Validation.Policy.Strict
        case "compatible" => Validation.Policy.Compatible
        case other        => throw IllegalArgumentException(s"expected strict or compatible, not $other")
      }
      loop(tail, invocation.copy(options = invocation.options.copy(policy = policy)))
    case unknown :: _ => throw IllegalArgumentException(s"unknown argument $unknown\n$Usage")
  }

  private def number(value: String): Int =
    value.toIntOption.getOrElse(throw IllegalArgumentException(s"expected a number, not $value"))
}
