package net.kurobako.gemstone.benchmarks

import java.nio.file.Files
import java.nio.file.Path
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.collection.Vec.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.amdgpu.LoadedProgram as AMDGPUProgram
import net.kurobako.gemstone.isa.sass.Cubin
import net.kurobako.gemstone.isa.sass.LoadedProgram as SASSProgram
import net.kurobako.gemstone.isa.sass.asm.Printer
import net.kurobako.gemstone.profile.*
import net.kurobako.gemstone.vm.*
import scala.collection.mutable
import scala.jdk.CollectionConverters.*

/** Feeds the kernels of the images in an executable (or a bare cubin or code object) to [[BlockAnalysis]], one issue
  * per instruction in layout order, and reports for each kernel the regions it analysed and the first reason it could
  * not.
  */
object KernelAnalysis {

  /** One region's outcome: analysed with its steady-state cost, or withheld with the reason. */
  case class Region(
      label: String,
      kind: String,
      status: String,
      reason: Option[String],
      cycles: Option[Double],
      binding: Option[String],
      source: Option[Architecture.Source]
  )

  /** One kernel's outcome over all of its regions. */
  case class Result(
      file: String,
      kernel: String,
      target: String,
      status: String,
      reason: Option[String],
      regions: Vec[Region]
  )

  private val Warp                = 32.unsafe[Int > 0]
  private val Wave                = 64.unsafe[Int > 0]
  private val NoShared: Long >= 0 = 0L.unsafe[Long >= 0]

  def run(
      architecture: Option[Architecture],
      image: Path,
      kernel: Option[String],
      block: Option[String],
      json: Boolean
  ): Either[String, Vec[String]] =
    if (!Files.exists(image)) Left(s"no such file or directory: $image")
    else
      files(image).foldLeft[Either[String, Vec[String]]](Right(Vec.empty)) { (lines, file) =>
        for {
          soFar <- lines
          bytes <- read(file)
          found <- analyse(file.toString, bytes, architecture, kernel, block)
        } yield soFar ++ found.map(if (json) renderJson(_) else renderText(_))
      }

  private def files(image: Path): Vec[Path] =
    if (!Files.isDirectory(image)) Vec(image)
    else {
      val listing = Files.list(image)
      try Vec.from(listing.iterator().asScala.toVector.filter(Files.isRegularFile(_)).sortBy(_.getFileName.toString))
      finally listing.close()
    }

  private def read(path: Path): Either[String, Vec[Byte]] =
    try Right(Vec.unsafeWrapArray(Files.readAllBytes(path)))
    catch { case error: java.io.IOException => Left(s"cannot read $path: ${error.getMessage}") }

  private def analyse(
      file: String,
      bytes: Vec[Byte],
      architecture: Option[Architecture],
      filter: Option[String],
      block: Option[String]
  ): Either[String, Vec[Result]] = {
    val images = KernelImages.images(bytes)
    if (images.isEmpty)
      Right(Vec(Result(file, "-", "-", "skipped", Some("no kernel image"), Vec.empty)))
    else {
      val seen = mutable.HashMap.empty[String, Int]
      val kept = mutable.ArrayBuffer.empty[Result]
      images.foreach(image =>
        analyseImage(file, image, architecture, filter, block).foreach { result =>
          if (result.kernel == "-") kept += result
          else
            seen.get(result.kernel) match {
              case None                                            => seen(result.kernel) = kept.size; kept += result
              case Some(index) if rank(result) > rank(kept(index)) => kept(index) = result
              case _                                               => ()
            }
        }
      )
      val found   = Vec.from(kept.toVector)
      val missing = filter.filter(name => !found.exists(_.kernel == name))
      Right(missing.fold(found)(name =>
        found :+ Result(file, name, "-", "missing", Some("the image holds no kernel with this name"), Vec.empty)
      ))
    }
  }

  private def rank(result: Result): Int = result.status match {
    case "analysed"           => 3
    case "withheld" | "empty" => 2
    case "unanalysed"         => 1
    case _                    => 0
  }

  private def analyseImage(
      file: String,
      image: KernelImages.Image,
      architecture: Option[Architecture],
      filter: Option[String],
      block: Option[String]
  ): Vec[Result] = {
    val target = image.machine
    val model  = architecture match {
      case Some(chosen) => Right(chosen)
      case None         => Architecture.named(target).toRight(s"no architecture named $target")
    }
    image match {
      case KernelImages.Image.Cuda(module) =>
        val program = SASSProgram(
          module,
          Map.empty,
          Workgroups.Sequential,
          instruction => Printer.print(instruction).toOption
        )
        try listed(program.symbols).fold(
            reason => Vec(Result(file, "-", target, "unanalysed", Some(reason), Vec.empty)),
            _.filter(name => filter.forall(_ == name.raw))
              .flatMap(name => analyseKernel(file, target, name, model, block)(analyseCuda(program, _, _)))
          )
        finally program.close()
      case KernelImages.Image.Amdgpu(codeObject) =>
        val program = AMDGPUProgram.load(codeObject)
        try listed(program.symbols).fold(
            reason => Vec(Result(file, "-", target, "unanalysed", Some(reason), Vec.empty)),
            _.filter(name => filter.forall(_ == name.raw))
              .flatMap(name => analyseKernel(file, target, name, model, block)(analyseAmdgpu(program, _, _)))
          )
        finally program.close()
    }
  }

  private def listed(symbols: Either[Fault, net.kurobako.gemstone.isa.ProgramSymbols])
      : Either[String, Vec[NonEmpty[String]]] =
    symbols.left.map(fault).flatMap { value =>
      val kernels = value.kernels.map(_.name)
      Either.cond(kernels.nonEmpty, kernels, "the image lists no kernels")
    }

  private def analyseKernel(
      file: String,
      target: String,
      name: NonEmpty[String],
      model: Either[String, Architecture],
      block: Option[String]
  )(analyse: (NonEmpty[String], Architecture) => Either[String, Vec[Region]]): Vec[Result] =
    model match {
      case Left(reason)        => Vec(Result(file, name.raw, target, "unanalysed", Some(reason), Vec.empty))
      case Right(architecture) =>
        val outcome = analyse(name, architecture).flatMap(regions =>
          block match {
            case None        => Right(regions)
            case Some(label) =>
              Either.cond(regions.exists(_.label == label), regions.filter(_.label == label), s"no region $label")
          }
        )
        Vec(outcome match {
          case Left(reason)   => Result(file, name.raw, target, "unanalysed", Some(reason), Vec.empty)
          case Right(regions) =>
            val withheld = regions.collectFirst { case region if region.status == "withheld" => region.reason }
              .flatten
              .orElse(Option.when(regions.exists(_.status == "not executed"))("a region was not executed"))
            val status =
              if (regions.isEmpty) "empty" else if (withheld.nonEmpty) "withheld" else "analysed"
            Result(file, name.raw, target, status, withheld, regions)
        })
    }

  private def fault(error: Fault): String = error.message.raw

  private def analyseCuda(
      program: SASSProgram,
      kernel: NonEmpty[String],
      architecture: Architecture
  ): Either[String, Vec[Region]] = for {
    code      <- program.staticCode(kernel).left.map(fault)
    timing    <- program.staticTiming(kernel).left.map(fault)
    resources <- program.staticResources(kernel, Warp, NoShared).left.map(fault)
    rows = Vec.tabulate(code._3.size) { index =>
      StaticProfile.Row(
        timing(index).offset,
        Printer.print(code._3(index).operation).getOrElse(code._3(index).mnemonic.raw),
        timing(index).pipe,
        timing(index).schedule,
        code._2(index),
        space = timing(index).space
      )
    }
    stream   <- StaticProfile.stream(kernel, code._1, rows, rows.indices.toVec, resources)
    analysis <- BlockAnalysis.of(stream, architecture)
  } yield regionsOf(analysis, rows)

  private def analyseAmdgpu(
      program: AMDGPUProgram,
      kernel: NonEmpty[String],
      architecture: Architecture
  ): Either[String, Vec[Region]] = for {
    code      <- program.staticCode(kernel).left.map(fault)
    timing    <- program.staticTiming(kernel).left.map(fault)
    resources <- program.staticResources(kernel, Wave, NoShared).left.map(fault)
    rows = Vec.tabulate(code._3.size) { index =>
      StaticProfile.Row(
        timing(index).offset.toLong,
        code._3(index).fold(error => s"undecodable: $error", identity),
        timing(index).pipe,
        timing(index).schedule,
        code._2(index)
      )
    }
    stream   <- StaticProfile.stream(kernel, code._1, rows, rows.indices.toVec, resources)
    analysis <- BlockAnalysis.of(stream, architecture)
  } yield regionsOf(analysis, rows)

  private def regionsOf(analysis: BlockAnalysis, rows: Vec[StaticProfile.Row]): Vec[Region] =
    analysis.regions.map { region =>
      val outcome = region.status match {
        case BlockAnalysis.Status.Executed(timing) =>
          (
            "executed",
            None,
            Some(timing.block.cyclesPerIteration),
            Some(BlockAnalysisReport.bottleneck(timing.block)),
            Some(timing.block.source)
          )
        case BlockAnalysis.Status.Withheld(detail) =>
          ("withheld", Some(described(detail, rows)), None, None, None)
        case BlockAnalysis.Status.NotExecuted => ("not executed", None, None, None, None)
      }
      val (status, reason, cycles, binding, source) = outcome
      Region(region.label, region.kind.name, status, reason, cycles, binding, source)
    }

  private val Address = "0x([0-9a-f]+)".r

  private def described(reason: String, rows: Vec[StaticProfile.Row]): String =
    Address.findFirstMatchIn(reason).fold(reason) { found =>
      val address = java.lang.Long.parseUnsignedLong(found.group(1), 16)
      rows.find(_.address == address).fold(reason)(row => s"$reason (${row.text})")
    }

  private def renderText(result: Result): String = {
    val reason = result.reason.fold("")(detail => s", $detail")
    val source = result.regions.flatMap(_.source).maxOption.fold("")(value => s", source ${value.kind}")
    val counts = s"${result.regions.size} regions, ${result.regions.count(_.status == "executed")} executed"
    s"${result.file} ${result.kernel} (${result.target}): ${result.status}$reason$source [$counts]"
  }

  private def renderJson(result: Result): String = ujson.write(
    ujson.Obj(
      "file"    -> result.file,
      "kernel"  -> result.kernel,
      "target"  -> result.target,
      "status"  -> result.status,
      "reason"  -> result.reason.fold[ujson.Value](ujson.Null)(ujson.Str(_)),
      "regions" -> ujson.Arr.from(result.regions.map { region =>
        ujson.Obj(
          "label"              -> region.label,
          "kind"               -> region.kind,
          "status"             -> region.status,
          "reason"             -> region.reason.fold[ujson.Value](ujson.Null)(ujson.Str(_)),
          "cyclesPerIteration" -> region.cycles.fold[ujson.Value](ujson.Null)(ujson.Num(_)),
          "binding"            -> region.binding.fold[ujson.Value](ujson.Null)(ujson.Str(_)),
          "source"             -> region.source.fold[ujson.Value](ujson.Null)(source =>
            ujson.Obj("kind" -> source.kind, "detail" -> source.detail)
          )
        )
      })
    ),
    indent = -1
  )
}
