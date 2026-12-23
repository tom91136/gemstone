package net.kurobako.gemstone.benchmarks

import cats.syntax.all.*
import com.monovore.decline.Command
import com.monovore.decline.Opts
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.atomic.AtomicBoolean
import net.kurobako.gemstone.*
import net.kurobako.gemstone.benchmarks.BenchmarkArguments.*
import net.kurobako.gemstone.benchmarks.PlatformBenchmarks.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.profile.*
import net.kurobako.gemstone.toolchain.*
import net.kurobako.gemstone.vm.*
import scala.util.Using

object BenchmarkRunner {
  case class Options(
      warmups: Int >= 0,
      samples: Int > 0,
      name: String,
      arguments: Vector[String],
      jfr: Boolean,
      observe: Boolean
  )

  case class ProfileOptions(
      architecture: Architecture,
      stream: Option[Path],
      replay: Option[Path],
      json: Option[Path]
  )

  case class AnalyseOptions(
      architecture: Architecture,
      stream: Option[Path],
      replay: Option[Path],
      block: Option[String],
      json: Boolean
  )

  case class TimingOptions(
      architecture: Architecture,
      stream: Option[Path],
      replay: Option[Path],
      json: Option[Path],
      probes: Vec[String],
      markers: Boolean,
      loops: Boolean
  )

  case class ImageOptions(
      architecture: Option[Architecture],
      image: Path,
      kernel: Option[String],
      block: Option[String],
      json: Boolean
  )

  enum Action derives CanEqual {
    case List
    case Run(options: Options, benchmark: LaunchControl => BenchmarkSample)
    case Profile(options: ProfileOptions, benchmark: LaunchControl => BenchmarkSample)
    case Analyse(options: AnalyseOptions, benchmark: LaunchControl => BenchmarkSample)
    case Timing(options: TimingOptions, benchmark: LaunchControl => BenchmarkSample)
    case AnalyseImage(options: ImageOptions)
  }

  private val Top = 10

  private val ArchitectureNames = Architecture.all.map(_.name).mkString(", ")

  val command: Command[Action] = Command("benchmarks", "Run Gemstone microbenchmarks")(
    Opts.subcommands(
      Command("list", "List available benchmark cases")(Opts(Action.List)),
      Command("run", "Run one benchmark")((
        Opts.argument[String]("case"),
        nonNegative("warmup", "Warmup iterations", 1),
        positive("samples", "Measured samples", 5),
        Opts.flag("no-jfr", help = "Disable the default JVM flight recording").orFalse,
        Opts.flag("observe", help = "Attach a fresh ProfileRecorder to every launch").orFalse,
        Opts.arguments[String]("case-argument").orEmpty
      ).tupled.mapValidated { (name, warmups, samples, noJfr, observe, arguments) =>
        PlatformBenchmarks.parse(name, arguments)
          .map(run =>
            Action.Run(Options(warmups, samples, name, arguments.toVector, !noJfr, observe), run)
          ).toValidatedNel
      }),
      Command("profile", "Profile one launch of a benchmark case")((
        Opts.argument[String]("case"),
        Opts.option[String]("architecture", help = s"Architecture: $ArchitectureNames").orNone,
        Opts.option[String]("stream", help = "Write the profile stream to this file").map(Path.of(_)).orNone,
        Opts.option[String](
          "replay",
          help = "Read a profile stream instead of running the case"
        ).map(Path.of(_)).orNone,
        Opts.option[String]("json", help = "Write the profile as JSON lines to this file").map(Path.of(_)).orNone,
        Opts.arguments[String]("case-argument").orEmpty
      ).tupled.mapValidated { (name, architecture, stream, replay, json, arguments) =>
        selectProfile(name, architecture, stream, replay, json, arguments.toVector).toValidatedNel
      }),
      Command("analyse", "Analyse the basic blocks and loops of one launch of a benchmark case")((
        Opts.argument[String]("case").orNone,
        Opts.option[String]("architecture", help = s"Architecture: $ArchitectureNames").orNone,
        Opts.option[String](
          "image",
          help = "Analyse the kernels of this cubin, code object or executable instead of a case"
        ).map(Path.of(_)).orNone,
        Opts.option[String]("kernel", help = "Analyse only the kernel with this name").orNone,
        Opts.option[String]("stream", help = "Write the profile stream to this file").map(Path.of(_)).orNone,
        Opts.option[String](
          "replay",
          help = "Read a profile stream instead of running the case"
        ).map(Path.of(_)).orNone,
        Opts.option[String]("block", help = "Report only the region with this label").orNone,
        Opts.flag("json", help = "Print the analysis as JSON").orFalse,
        Opts.arguments[String]("case-argument").orEmpty
      ).tupled.mapValidated { (name, architecture, image, kernel, stream, replay, block, json, arguments) =>
        selectAnalyse(name, architecture, image, kernel, stream, replay, block, json, arguments.toVector)
          .toValidatedNel
      }),
      Command("timing", "Replay one launch of a benchmark case through the timing model")((
        Opts.argument[String]("case"),
        Opts.option[String]("architecture", help = s"Architecture: $ArchitectureNames").orNone,
        Opts.option[String]("stream", help = "Write the profile stream to this file").map(Path.of(_)).orNone,
        Opts.option[String](
          "replay",
          help = "Read a profile stream instead of running the case"
        ).map(Path.of(_)).orNone,
        Opts.option[String]("json", help = "Write the timing as JSON lines to this file").map(Path.of(_)).orNone,
        Opts.options[String]("probe", help = "Name a probe point as name@address, in decimal or hex (repeatable)")
          .orEmpty.map(_.toVector),
        Opts.flag("marker-probes", help = "Add a probe point at every source marker in the stream").orFalse,
        Opts.flag("loop-probes", help = "Add a probe point at every detected loop header and latch").orFalse,
        Opts.arguments[String]("case-argument").orEmpty
      ).tupled.mapValidated { (name, architecture, stream, replay, json, probes, markers, loops, arguments) =>
        selectTiming(name, architecture, stream, replay, json, probes, markers, loops, arguments.toVector)
          .toValidatedNel
      })
    )
  )

  def main(arguments: Array[String]): Unit = {
    workarounds.install()
    command.parse(arguments.toSeq) match {
      case Left(help) =>
        Console.err.println(help)
        if (help.errors.nonEmpty) sys.exit(2)
      case Right(Action.List) => PlatformBenchmarks.cases.foreach(entry => Console.out.println(entry.name))
      case Right(Action.Run(options, benchmark)) =>
        Using.resource(PlatformMetrics.startRecording(options.name, options.jfr)) { _ =>
          val architecture = PlatformBenchmarks.find(options.name).toOption
            .flatMap(entry => architectureFor(entry, None).toOption)
          val measure = () => benchmark(launch(options.observe, architecture))
          (0 until options.warmups).foreach(_ => measure())
          Vec.indices(options.samples.widen[Int >= 0]).foreach { sample =>
            val started = platform.epochMillis
            Console.out.println(ujson.write(result(options, sample, measure(), started)))
          }
        }
      case Right(Action.Profile(options, benchmark)) =>
        stream(options.replay, benchmark, options.architecture) match {
          case Left(error) =>
            Console.err.println(error)
            sys.exit(1)
          case Right(recorded) =>
            persist(options.stream, recorded)
            val profile = Profiler.run(recorded, options.architecture)
            Console.out.println(ProfileReport.summary(profile, Top))
            options.json.foreach(path =>
              Files.writeString(path, ProfileReport.jsonLines(profile).map(_ + "\n").mkString)
            )
        }
      case Right(Action.Analyse(options, benchmark)) =>
        val analysed = stream(options.replay, benchmark, options.architecture).flatMap { recorded =>
          persist(options.stream, recorded)
          BlockAnalysis.of(recorded, options.architecture).flatMap(_.select(options.block))
        }
        analysed match {
          case Left(error) =>
            Console.err.println(error)
            sys.exit(1)
          case Right(regions) if options.json =>
            Console.out.println(ujson.write(BlockAnalysisReport.json(regions), indent = 2))
          case Right(regions) =>
            Console.out.println(BlockAnalysisReport.text(regions))
        }
      case Right(Action.Timing(options, benchmark)) =>
        stream(options.replay, benchmark, options.architecture) match {
          case Left(error) =>
            Console.err.println(error)
            sys.exit(1)
          case Right(recorded) =>
            persist(options.stream, recorded)
            val named = options.probes.foldLeft[Either[String, Vec[Probe.Point]]](Right(Vec.empty)) {
              (found, spec) =>
                found.flatMap(points =>
                  Probe.parse(spec).flatMap((name, address) => Probe.at(recorded, name, address)).map(points ++ _)
                )
            }
            named match {
              case Left(error) =>
                Console.err.println(error)
                sys.exit(1)
              case Right(points) =>
                val probes = points ++
                  (if (options.markers) Probe.marked(recorded) else Vec.empty[Probe.Point]) ++
                  (if (options.loops) Probe.loops(recorded) else Vec.empty[Probe.Point])
                val result = TimingReplay.replay(recorded, options.architecture, probes = probes)
                Console.out.println(TimingReport.summary(result, Top))
                options.json.foreach(path =>
                  Files.writeString(path, TimingReport.jsonLines(result).map(_ + "\n").mkString)
                )
            }
        }
      case Right(Action.AnalyseImage(options)) =>
        KernelAnalysis.run(options.architecture, options.image, options.kernel, options.block, options.json) match {
          case Left(error) =>
            Console.err.println(error)
            sys.exit(1)
          case Right(lines) => lines.foreach(Console.out.println)
        }
    }
  }

  def launch(observe: Boolean, architecture: Option[Architecture]): LaunchControl = {
    val checks = ConcurrencyChecks.fromEnvironment(sys.env).fold(error => sys.error(error), identity)
    LaunchControl(
      architecture,
      () =>
        TaskControl(
          observer = Option.when(observe)(ProfileRecorder()),
          races = checks.monitor(_ => Right(())),
          strict = checks.strictMonitor(_ => Right(()))
        )
    )
  }

  def record(
      benchmark: LaunchControl => BenchmarkSample,
      architecture: Option[Architecture]
  ): Either[String, ProfileStream] = {
    val recorder = ProfileRecorder()
    val claimed  = AtomicBoolean(false)
    val _        = benchmark(LaunchControl(
      architecture,
      () =>
        if (claimed.compareAndSet(false, true)) TaskControl(observer = Some(recorder))
        else TaskControl()
    ))
    val recorded = recorder.stream
    Either.cond(recorded.instructions.nonEmpty, recorded, "case launched no kernel")
  }

  private def selectCase(
      name: String,
      architecture: Option[String],
      stream: Option[Path],
      replay: Option[Path],
      arguments: Vector[String]
  ): Either[String, (Architecture, LaunchControl => BenchmarkSample)] =
    for {
      _         <- Either.cond(stream.isEmpty || replay.isEmpty, (), "--stream and --replay are exclusive")
      entry     <- PlatformBenchmarks.find(name)
      resolved  <- architectureFor(entry, architecture)
      benchmark <- PlatformBenchmarks.parse(name, arguments)
    } yield (resolved, benchmark)

  private def selectProfile(
      name: String,
      architecture: Option[String],
      stream: Option[Path],
      replay: Option[Path],
      json: Option[Path],
      arguments: Vector[String]
  ): Either[String, Action] =
    selectCase(name, architecture, stream, replay, arguments).map { (resolved, benchmark) =>
      Action.Profile(ProfileOptions(resolved, stream, replay, json), benchmark)
    }

  private def selectAnalyse(
      name: Option[String],
      architecture: Option[String],
      image: Option[Path],
      kernel: Option[String],
      stream: Option[Path],
      replay: Option[Path],
      block: Option[String],
      json: Boolean,
      arguments: Vector[String]
  ): Either[String, Action] =
    image match {
      case Some(path) =>
        for {
          _ <- Either.cond(name.isEmpty, (), "give either a case or --image, not both")
          _ <- Either.cond(
            stream.isEmpty && replay.isEmpty,
            (),
            "--image cannot be combined with --stream or --replay"
          )
          _        <- Either.cond(arguments.isEmpty, (), "case arguments need a case")
          resolved <- architecture match {
            case Some(requested) =>
              Architecture.named(requested).toRight(s"unknown architecture: $requested").map(Some(_))
            case None => Right(None)
          }
        } yield Action.AnalyseImage(ImageOptions(resolved, path, kernel, block, json))
      case None =>
        for {
          caseName  <- name.toRight("a case is required without --image")
          requested <- architecture.toRight("--architecture is required for a case")
          action    <- selectCase(caseName, Some(requested), stream, replay, arguments).map { (resolved, benchmark) =>
            Action.Analyse(AnalyseOptions(resolved, stream, replay, block, json), benchmark)
          }
        } yield action
    }

  private def selectTiming(
      name: String,
      architecture: Option[String],
      stream: Option[Path],
      replay: Option[Path],
      json: Option[Path],
      probes: Vector[String],
      markers: Boolean,
      loops: Boolean,
      arguments: Vector[String]
  ): Either[String, Action] =
    selectCase(name, architecture, stream, replay, arguments).map { (resolved, benchmark) =>
      Action.Timing(TimingOptions(resolved, stream, replay, json, Vec.from(probes), markers, loops), benchmark)
    }

  private[benchmarks] def architectureFor(
      entry: PlatformBenchmarks.Entry,
      requested: Option[String]
  ): Either[String, Architecture] =
    (entry.platform, requested) match {
      case (None, _)                       => Left(s"${entry.name} runs no VM")
      case (_, Some(name))                 => Architecture.named(name).toRight(s"unknown architecture: $name")
      case (Some(Platform.Nvidia), None)   => Right(Architecture.nvidiaDefault)
      case (Some(Platform.Amdgpu), None)   => Right(Architecture.amdgpuDefault)
      case (Some(Platform.Portable), None) => Left(s"${entry.name} needs --architecture ($ArchitectureNames)")
    }

  private def stream(
      replay: Option[Path],
      benchmark: LaunchControl => BenchmarkSample,
      architecture: Architecture
  ): Either[String, ProfileStream] =
    replay match {
      case Some(path) =>
        Using.resource(DataInputStream(BufferedInputStream(Files.newInputStream(path))))(ProfileStream.read(_))
      case None => record(benchmark, Some(architecture))
    }

  private def persist(file: Option[Path], recorded: ProfileStream): Unit =
    file.foreach(path =>
      Using.resource(DataOutputStream(BufferedOutputStream(Files.newOutputStream(path))))(recorded.write)
    )

  def result(
      options: Options,
      sample: Int >= 0,
      measurement: BenchmarkSample,
      startedEpochMillis: Long = platform.epochMillis
  ): ujson.Obj = ujson.Obj(
    "schema"               -> "gemstone-benchmark-v2",
    "case"                 -> options.name,
    "arguments"            -> ujson.Arr.from(options.arguments),
    "platform"             -> PlatformMetrics.platform,
    "started_epoch_millis" -> startedEpochMillis.toString,
    "sample"               -> sample.raw,
    "warmups"              -> options.warmups.raw,
    "observed"             -> options.observe,
    "operation_count"      -> measurement.operations.toString,
    "elapsed_nanos"        -> measurement.elapsedNanos.toString,
    "allocated_bytes"      ->
      measurement.allocatedBytes.fold[ujson.Value](ujson.Null)(bytes => ujson.Str(bytes.toString)),
    "allocation_scope" ->
      (measurement.allocationScope match {
        case BenchmarkSample.AllocationScope.CallingThread => "calling-thread"
        case BenchmarkSample.AllocationScope.Workers       => "workers"
        case BenchmarkSample.AllocationScope.Unavailable   => "unavailable"
      }),
    "correct" -> true
  )
}
