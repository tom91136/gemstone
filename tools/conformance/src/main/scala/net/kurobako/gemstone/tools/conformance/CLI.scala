package net.kurobako.gemstone.tools.conformance

import cats.syntax.all.*
import com.monovore.decline.Command
import com.monovore.decline.Opts
import com.sun.management.OperatingSystemMXBean
import java.lang.management.ManagementFactory
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import net.kurobako.gemstone.*
import net.kurobako.gemstone.profile.DevicePreset
import net.kurobako.gemstone.rpc.MemoryBudget
import scala.concurrent.duration.*
import scala.jdk.CollectionConverters.*
import scala.sys.process.Process
import scala.sys.process.ProcessLogger
import scala.util.Try
import scala.util.Using
import scala.util.control.NonFatal
import sun.misc.Signal

object CLI {
  case class Suite(executable: Path, artifacts: Path, output: Path, root: Path)

  case class Server(
      java: Path,
      classpath: String,
      javaOptions: Vector[String],
      native: Path,
      jfr: Option[Path],
      listen: Option[String]
  )

  case class Emulation(
      suite: Suite,
      server: Server,
      workloads: Path,
      routes: Path,
      profile: String,
      workload: String,
      dryRun: Boolean,
      seeds: Vector[String],
      checks: Option[String],
      allocationRounding: Boolean,
      selectors: Vector[String]
  )

  private val MainClass              = "net.kurobako.gemstone.server.CLI"
  private val MaxInstructions        = "3300000000000"
  private val RetainedRecordings     = 5
  private val UnsafeAccess           = "--sun-misc-unsafe-memory-access=allow"
  private val HardwareMappingGranule = (2L << 20).toString

  private[conformance] val CaseMegabytes        = 3584L
  private[conformance] val ServerHeapMegabytes  = 5120L
  private[conformance] val OverheadMegabytes    = 256L
  private[conformance] val MinimumHeapMegabytes = 4096L
  private[conformance] val RunnerMegabytes      = "CONFORMANCE_RUNNER_MEGABYTES"

  private[conformance] def runnerMegabytes(configured: Option[String], detected: Long): Long =
    configured.flatMap(_.toLongOption).filter(_ > 0).getOrElse(detected >> 20)

  private[conformance] def residentMegabytes(status: Path): Option[Long] =
    if (!Files.isRegularFile(status)) None
    else
      Files.readAllLines(status).asScala.collectFirst {
        case line if line.startsWith("VmRSS:") => line.split("\\s+")(1).toLong / 1024
      }

  private[conformance] def reservedMegabytes(resident: Long): Long = resident + OverheadMegabytes

  private[conformance] def serverHeapMegabytes(jobs: Int, memory: Long, reserved: Long): Long = {
    val sized     = math.max(ServerHeapMegabytes, math.min(28L << 10, jobs.toLong * ServerHeapMegabytes / 2))
    val available = (memory >> 20) - jobs.toLong * CaseMegabytes - reserved
    math.max(MinimumHeapMegabytes, math.min(sized, available))
  }

  private[conformance] def effectiveHeapMegabytes(
      jobs: Int,
      memory: Long,
      reserved: Long,
      options: Vector[String]
  ): Long =
    options.reverseIterator
      .collectFirst { case option if option.startsWith("-Xmx") => heapOptionMegabytes(option.drop(4)) }
      .flatten
      .getOrElse(serverHeapMegabytes(jobs, memory, reserved))

  private def heapOptionMegabytes(value: String): Option[Long] = {
    val (digits, scale) = value.lastOption match {
      case Some('k') | Some('K') => (value.init, 1L << 10)
      case Some('m') | Some('M') => (value.init, 1L << 20)
      case Some('g') | Some('G') => (value.init, 1L << 30)
      case Some('t') | Some('T') => (value.init, 1L << 40)
      case _                     => (value, 1L)
    }
    digits.toLongOption.map(bytes => (bytes * scale) >> 20).filter(_ > 0L)
  }

  /** What the running cases may add up to: the memory left beside the server heap and the reserve. */
  private[conformance] def memoryBudgetMegabytes(memory: Long, heap: Long, reserved: Long): Long =
    math.max(1L, math.min(Int.MaxValue.toLong, (memory >> 20) - heap - reserved))

  private def path(name: String, help: String): Opts[Path] = Opts.option[String](name, help).map(Path.of(_))

  private val suite: Opts[Suite] = (
    path("executable", "Conformance driver"),
    path("artifacts", "Conformance artifact directory"),
    path("output", "Report directory"),
    path("root", "Repository root")
  ).mapN(Suite(_, _, _, _))

  private val server: Opts[Server] = (
    path("java", "Java executable for the Gemstone server and clients"),
    Opts.option[String]("classpath", "Gemstone server classpath"),
    Opts.options[String]("server-java-option", "Additional server JVM option").orEmpty.map(_.toVector),
    path("native", "Gemstone native runtime directory"),
    path("jfr", "Directory for server JFR recordings").orNone,
    Opts.option[String]("listen", "Server listen address; defaults to a per-run Unix socket").orNone
  ).mapN(Server(_, _, _, _, _, _))

  private val emulation: Opts[Emulation] = (
    suite,
    server,
    path("workloads", "Conformance workload directory"),
    path("routes", "Targets.cmake route script"),
    Opts.option[String]("profile", "Conformance build profile: complete, or a machine profile"),
    Opts.option[String]("workload", "Conformance workload").withDefault("short"),
    Opts.flag("dry-run", "List the selected cases per route without running them").orFalse,
    Opts.options[String](
      "seed",
      "Concurrency schedule for a seeded run; repeat for each schedule"
    ).orEmpty.map(_.toVector),
    Opts.option[String]("checks", "Concurrency checks for seeded runs; 'off' leaves them unset").orNone,
    Opts.flag("allocation-rounding", "Serve device allocation slack up to the hardware mapping granule").orFalse,
    Opts.arguments[String]("selector").orEmpty.map(_.toVector)
  ).mapN(Emulation(_, _, _, _, _, _, _, _, _, _, _))

  private val command = Command("conformance", "Run the GPU conformance suite") {
    Opts.subcommand("run", "Run artifacts directly on host devices") {
      (suite, path("profiles", "Machine profile directory"), Opts.arguments[String]("argument").orEmpty)
        .mapN((suite, profiles, arguments) => () => run(suite, Vector("--profiles", s"$profiles") ++ arguments))
    }.orElse(Opts.subcommand("emulate", "Run artifacts through Gemstone")(emulation.map(emulation =>
      () => emulate(emulation)
    )))
  }

  def main(arguments: Array[String]): Unit = command.parse(arguments.toVector, sys.env) match {
    case Left(help) =>
      Console.err.println(help)
      sys.exit(2)
    case Right(action) => action() match {
        case 0      => ()
        case status => sys.exit(status)
      }
  }

  private def run(suite: Suite, arguments: Vector[String], variables: Map[String, String] = Map.empty): Int = {
    val command =
      Vector(s"${suite.executable}", "run", "--artifacts", s"${suite.artifacts}", "--output", s"${suite.output}") ++
        arguments
    val relay    = new SignalRelay
    val previous = Vector("INT", "TERM").map(Signal(_)).map(signal => (signal, Signal.handle(signal, relay.handler)))
    try {
      val builder = ProcessBuilder(command*)
        .directory(suite.root.toFile)
        .inheritIO()
        .redirectInput(ProcessBuilder.Redirect.from(Path.of("/dev/null").toFile))
      builder.environment().putAll(variables.asJava)
      relay.start(builder).fold(signal => 128 + signal.getNumber, _.waitFor())
    } finally previous.foreach((signal, handler) => Signal.handle(signal, handler))
  }

  private def positive(name: String, default: Int): Int = configuration.lookup(sys.env, name).fold(default) { value =>
    configuration.positiveLong(value).map(_.raw).filter(_ <= Int.MaxValue)
      .fold(throw IllegalArgumentException(s"$name must be a positive integer: $value"))(_.toInt)
  }

  private[conformance] def executionWorkers(processors: Int): Int = math.max(1, math.min(64, processors))

  private def ompTeams(processors: Int): Int = math.max(1, math.min(16, processors / 2))

  private def timeoutScale: String =
    configuration.lookup(sys.env, environment.TimeoutScale).fold(s"${environment.TimeoutScaleDefault.raw}") { value =>
      configuration.scale(value).fold(
        throw IllegalArgumentException(
          s"${environment.TimeoutScale} must be a positive number with at most three decimals: $value"
        )
      )(_ => value)
    }

  private[conformance] def routeMatches(route: String, selector: String, inventory: Vector[String]): Boolean = {
    val shared = route.replaceFirst("^cuda-(ptx|sass)/", "cuda/")
    if (inventory.contains(selector)) route == selector
    else Vector(route, shared).exists(name => name == selector || name.startsWith(s"$selector/"))
  }

  private def routes(emulation: Emulation): Vector[String] = {
    val inventory =
      Process(Vector("cmake", s"-DCONFORMANCE_BUILD_PROFILE=${emulation.profile}", "-P", s"${emulation.routes}"))
        .!!.linesIterator.filter(_.nonEmpty).toVector
    require(inventory.nonEmpty, s"conformance build profile ${emulation.profile} has no routes")
    def matches(route: String, selector: String): Boolean = routeMatches(route, selector, inventory)
    val selectors                                         = emulation.selectors.filterNot(_ == "all")
    require(
      !emulation.selectors.contains("all") || emulation.selectors.sizeIs == 1,
      "all cannot be combined with target selectors"
    )
    selectors.foreach(selector =>
      require(
        inventory.exists(matches(_, selector)),
        s"unknown emulation target $selector; available: ${inventory.mkString(", ")}"
      )
    )
    inventory.filter(route => selectors.isEmpty || selectors.exists(matches(route, _)))
  }

  private def quoted(value: String): String = "'" + value.replace("'", "'\"'\"'") + "'"

  // HeCBench is judged against a physical card, so its cases report the preset of the route's target; every other
  // workload keeps the emulator's four-multiprocessor default.
  private def deviceRouting: String = {
    val presets = DevicePreset.all
      .map(preset => s"    ${preset.target}) printf '%s' ${quoted(preset.name)} ;;")
      .mkString("\n")
    s"""preset_for_target() {
       |  case "$$1" in
       |$presets
       |  esac
       |}
       |if [ -n "$$${conformanceEnvironment.Program}" ]; then
       |  case "$$${conformanceEnvironment.TargetBackendName}:$$${conformanceEnvironment.Program}" in
       |    cuda:hecbench_*|hip:hecbench_*)
       |      preset=$$(preset_for_target "$$${environment.TargetArch}")
       |      if [ -n "$$preset" ]; then set -- --device "$$preset" "$$@"; fi ;;
       |  esac
       |fi
       |""".stripMargin
  }

  private[conformance] def launcher(client: Vector[String], variables: Map[String, String]): String = {
    val inherited = sys.env.filter((key, _) => key.startsWith("GEMSTONE_"))
    val exports   = (inherited ++ variables).toVector.sortBy(_._1).map((key, value) => s"export $key=${quoted(value)}")
    val routing   =
      s"""unset ${conformanceEnvironment.DevicePattern}
         |if [ -n "$$${conformanceEnvironment.DeviceCount}" ]; then
         |  export ${environment.DeviceCount}="$$${conformanceEnvironment.DeviceCount}"
         |fi
         |if [ "$$${conformanceEnvironment.TargetBackendName}" = hip ]; then
         |  set -- --apis all "$$@"
         |fi
         |case "$$${conformanceEnvironment.TargetBackendName}" in
         |  cuda|hip|hsa|openacc)
         |    if [ -z "$$${environment.TargetArch}" ] && [ -n "$$${conformanceEnvironment.TargetArch}" ]; then
         |      export ${environment.TargetArch}="$$${conformanceEnvironment.TargetArch}"
         |    fi ;;
         |  levelzero|vulkan) export ${conformanceEnvironment.DevicePattern}='*Gemstone*' ;;
         |esac
         |if [ "$$${conformanceEnvironment.TargetBackendName}" = cuda ]; then
         |  case "$$${conformanceEnvironment.CudaCodeMode}" in
         |    ptx|sass) export ${environment.CudaCodeMode}="$$${conformanceEnvironment.CudaCodeMode}" ;;
         |    *) echo 'CUDA conformance requires an explicit ptx or sass route' >&2; exit 2 ;;
         |  esac
         |fi
         |toolchain="$$${conformanceEnvironment.SupportDir}/opencl-toolchain"
         |if [ -z "$$${environment.OpenclCompilerExe}" ] && [ -x "$$toolchain/bin/compiler/clang" ]; then
         |  export ${environment.OpenclCompilerExe}="$$toolchain/bin/compiler/clang"
         |fi
         |if [ -z "$$${environment.OpenclLlvmSpirvExe}" ] && [ -x "$$toolchain/bin/compiler/llvm-spirv" ]; then
         |  export ${environment.OpenclLlvmSpirvExe}="$$toolchain/bin/compiler/llvm-spirv"
         |fi
         |if [ -z "$$${environment.OpenclLlvmLinkExe}" ] && [ -x "$$toolchain/bin/compiler/llvm-link" ]; then
         |  export ${environment.OpenclLlvmLinkExe}="$$toolchain/bin/compiler/llvm-link"
         |fi
         |for nvjitlink in "$$${conformanceEnvironment.SupportDir}"/lib/libnvJitLink.so.[0-9]*; do
         |  if [ -z "$$${environment.CudaNvjitlinkLibraryFile}" ] && [ -f "$$nvjitlink" ]; then
         |    export ${environment.CudaNvjitlinkLibraryFile}="$$nvjitlink"
         |  fi
         |done
         |""".stripMargin
    (exports :+ routing :+ deviceRouting :+ s"exec ${client.map(quoted(_)).mkString(" ")} \"$$@\"").mkString("\n") +
      "\n"
  }

  private def endpoint(file: Path, server: Process): String = {
    val deadline             = 30.seconds.fromNow
    def read: Option[String] =
      Option.when(Files.isRegularFile(file))(Try(ujson.read(Files.readString(file))).toOption).flatten
        .flatMap(_.objOpt).flatMap(_.get("endpoint")).flatMap(_.strOpt)
    LazyList.continually { Thread.sleep(25L); read }
      .takeWhile(_ => server.isAlive() && deadline.hasTimeLeft())
      .collectFirst { case Some(value) => value }
      .orElse(read)
      .getOrElse(throw IllegalStateException(
        if (server.isAlive()) "Gemstone conformance server did not publish an endpoint"
        else s"Gemstone conformance server exited with ${server.exitValue()}"
      ))
  }

  private def prune(directory: Path, retained: Int): Unit = {
    val recordings = Using.resource(Files.list(directory))(_.toList.asScala.toVector)
      .filter(path => Files.isDirectory(path) && path.getFileName.toString.startsWith("emulate-"))
      .sortBy(path => Files.getLastModifiedTime(path).toMillis)
    recordings.dropRight(retained).foreach { path =>
      Using.resource(Files.walk(path))(_.toList.asScala.toVector).reverse.foreach(Files.deleteIfExists(_))
    }
  }

  private[conformance] def emulationSettings(
      jobs: Int,
      processors: Int,
      memory: Long,
      heapMegabytes: Long,
      reserved: Long
  ): Map[String, String] = {
    val workers = positive(environment.ExecutionThreadCount, executionWorkers(processors))
    val teams   = ompTeams(processors)
    Map(
      conformanceEnvironment.OpenclCtsAtomicIterationCount -> "16",
      conformanceEnvironment.OpenclCtsAtomicThreadCount    -> "128",
      conformanceEnvironment.OpenclCtsElementCount         -> "256",
      conformanceEnvironment.OpenclCtsWimpyOn              -> "1",
      conformanceEnvironment.OpenclCtsTimeoutSeconds       -> "600",
      conformanceEnvironment.ThreadCount                   -> s"$processors",
      conformanceEnvironment.TimeoutScale                  -> timeoutScale,
      "OMP_NUM_TEAMS_DEV"                                  -> s"$teams",
      "OMP_TEAMS_THREAD_LIMIT_DEV"                         -> "2",
      environment.ExecutionMaxInstructionCount             -> MaxInstructions
    ).map((key, default) => key -> sys.env.getOrElse(key, default)) ++ Map(
      conformanceEnvironment.JobCount                 -> s"$jobs",
      conformanceEnvironment.MemoryBudgetMegabytes    -> s"${memoryBudgetMegabytes(memory, heapMegabytes, reserved)}",
      environment.DeviceMemoryBytes                   -> s"${MemoryBudget.forHeap(heapMegabytes << 20).limit}",
      environment.ExecutionThreadCount                -> s"$workers",
      conformanceEnvironment.ForwardedEnvironmentKeys ->
        s"${environment.TraceList},${environment.DeviceMemoryBytes},${environment.Checks}"
    )
  }

  private def emulate(emulation: Emulation): Int = {
    val root            = emulation.suite.root
    val activeRoutes    = routes(emulation)
    val prepareScript   = root.resolve("conformance/interpreters/Prepare.cmake")
    val directoryOption = sys.env.get(conformanceEnvironment.InterpreterDirectory).toVector.map(dir =>
      s"-D${conformanceEnvironment.InterpreterDirectory}=$dir"
    )
    val listBuffer = new StringBuilder
    val listStatus = Process(
      Vector(
        s"${emulation.suite.executable}",
        "run",
        "--list-programs",
        "--direct",
        "--artifacts",
        s"${emulation.suite.artifacts}",
        "--workloads",
        s"${emulation.workloads.toAbsolutePath}",
        "--workload",
        emulation.workload
      ) ++ activeRoutes,
      root.toFile
    ).!(ProcessLogger(line => { val _ = listBuffer.append(line).append('\n') }, line => System.err.println(line)))
    require(listStatus == 0, s"driver program listing failed with exit code $listStatus")
    val programs       = listBuffer.toString.linesIterator.filter(_.nonEmpty).toVector
    val prepareCommand = Vector(
      "cmake",
      s"-DCONFORMANCE=${root.resolve("conformance").toAbsolutePath}",
      s"-DPROGRAMS=${programs.mkString(";")}"
    ) ++ directoryOption ++ Vector("-P", s"${prepareScript.toAbsolutePath}")
    val status = Process(prepareCommand, root.toFile).!
    require(status == 0, s"interpreter preparation failed with exit code $status")
    val processors = positive(environment.ThreadCount, sys.runtime.availableProcessors())
    val jobs       = positive(conformanceEnvironment.JobCount, math.max(1, math.min(16, processors / 2)))
    // the JVM reports the container's limit
    val detected = ManagementFactory.getOperatingSystemMXBean match {
      case system: OperatingSystemMXBean => system.getTotalMemorySize
      case _                             => Long.MaxValue
    }
    val memory    = runnerMegabytes(sys.env.get(RunnerMegabytes), detected) << 20
    val committed = {
      val bean = ManagementFactory.getMemoryMXBean
      bean.getHeapMemoryUsage.getCommitted + bean.getNonHeapMemoryUsage.getCommitted
    }
    val resident      = residentMegabytes(Path.of("/proc/self/status")).getOrElse(committed >> 20)
    val reserved      = reservedMegabytes(resident)
    val heapMegabytes = effectiveHeapMegabytes(jobs, memory, reserved, emulation.server.javaOptions)
    val heap          = s"-Xmx${heapMegabytes}m"
    val nativeDir     = s"${emulation.server.native.toAbsolutePath}"
    val settings      = emulationSettings(jobs, processors, memory, heapMegabytes, reserved) ++
      Map(environment.NativeDir -> nativeDir, conformanceEnvironment.NativeDir -> nativeDir) ++
      (if (emulation.allocationRounding) Map(environment.AllocationRounding -> HardwareMappingGranule) else Map.empty)
    def execute(settings: Map[String, String], output: Path): Int = {
      val suite = emulation.suite.copy(output = output)
      // a Unix socket path is limited to 107 bytes, which a deep checkout would exceed
      val session   = Files.createTempDirectory("gemstone-conformance-")
      val recording = emulation.server.jfr.map { jfr =>
        prune(Files.createDirectories(jfr), RetainedRecordings - 1)
        Files.createTempDirectory(jfr, "emulate-").resolve("server.jfr")
      }
      val java      = Vector(s"${emulation.server.java}")
      val serverJvm = Vector(heap, UnsafeAccess) ++ emulation.server.javaOptions ++ recording.toVector.flatMap(file =>
        Vector(
          s"-XX:StartFlightRecording=settings=profile,disk=true,maxsize=512m,dumponexit=true,filename=$file",
          "-Xlog:jfr+startup=off"
        )
      )
      // the probe reads device JSON from stdout, so JVM diagnostics must not land there
      val clientJvm = Vector(
        "-Xms32m",
        "-Xmx256m",
        UnsafeAccess,
        "-XX:+UseSerialGC",
        "-XX:TieredStopAtLevel=1",
        "-XX:ActiveProcessorCount=1",
        "-XX:-UsePerfData",
        "-Xlog:all=warning:stderr"
      )
      def gemstone(jvm: Vector[String], arguments: String*): Vector[String] =
        java ++ jvm ++ Vector("-cp", emulation.server.classpath, MainClass) ++ arguments
      val endpointFile = session.resolve("endpoint.json")
      val listen       =
        emulation.server.listen.getOrElse(s"unix://${session.resolve("rpc.sock").toUri.getRawPath}")
      val script = session.resolve("launcher.sh")
      Console.println(s"Conformance server: $jobs concurrent case(s), $heap, ${reserved}m reserved of ${memory >> 20}m")
      recording.foreach(file => Console.println(s"Conformance JFR recording: $file"))
      val process = Process(
        gemstone(serverJvm, "serve", "--listen", listen, "--endpoint-file", s"$endpointFile"),
        root.toFile,
        settings.toSeq*
      ).run(ProcessLogger(Console.println(_), Console.err.println(_)))
      val _ = sys.addShutdownHook(process.destroy())
      try {
        val address = endpoint(endpointFile, process)
        val _       = Files.writeString(
          script,
          launcher(gemstone(clientJvm, "run", "--server", address), settings),
          StandardCharsets.UTF_8
        )
        try
          run(
            suite,
            Vector("--direct", "--workloads", s"${emulation.workloads}", "--workload", emulation.workload) ++
              (if (emulation.dryRun) Vector("--dry-run") else Vector.empty) ++ activeRoutes ++
              Vector("--isolated-launcher", "--launcher", "--", "/bin/sh", s"$script"),
            settings
          )
        finally {
          val stopped =
            try Process(gemstone(clientJvm, "shutdown", "--server", address), root.toFile, settings.toSeq*).! == 0
            catch { case NonFatal(_) => false }
          if (!stopped) process.destroy()
        }
      } finally {
        if (process.isAlive()) process.destroy()
        val _ = process.exitValue()
        recording.foreach(file => Console.println(s"Conformance JFR written to: $file"))
        Vector(endpointFile, script, session.resolve("rpc.sock"), session).foreach(Files.deleteIfExists(_))
      }
    }

    val seeds  = if (emulation.dryRun) Vector.empty else emulation.seeds
    val checks =
      if (emulation.dryRun) Right(None)
      else SeededRun.seededChecks(seeds, emulation.checks)
    checks match {
      case Left(error) =>
        Console.err.println(s"Conformance: $error")
        1
      case Right(_) if seeds.isEmpty => execute(settings, emulation.suite.output)
      case Right(checks)             =>
        val schedules = SeededRun.schedules(seeds)
        val seeded    = emulation.suite.output.resolve("seeded")
        val attempts  = schedules.map { schedule =>
          Console.println(s"Conformance seeded run: ${schedule.value} (checks '${checks.getOrElse("off")}')")
          val runSettings =
            settings ++ Map(environment.Schedule -> schedule.value) ++ checks.map(environment.Checks -> _)
          val directory = seeded.resolve(schedule.tag)
          SeededRun.clearRun(directory)
          try {
            val status = execute(runSettings, directory)
            try Right((status, SeededRun.readRun(directory, schedule.value)))
            catch {
              case NonFatal(error) =>
                Left(
                  SeededRun.ScheduleFailure(
                    schedule.value,
                    s"no readable report (driver exit $status): ${failureMessage(error)}"
                  )
                )
            }
          } catch {
            case NonFatal(error) =>
              Left(SeededRun.ScheduleFailure(schedule.value, s"driver failed: ${failureMessage(error)}"))
          }
        }
        val completed  = attempts.collect { case Right(result) => result }
        val failures   = attempts.collect { case Left(failure) => failure }
        val runs       = completed.map(_._2)
        val statuses   = completed.map(_._1)
        val comparison = SeededRun.compare(runs, failures)
        val file       = seeded.resolve("report.md")
        val _          = Files.createDirectories(seeded)
        val _ = Files.writeString(file, SeededRun.report(comparison, emulation.workload, checks.getOrElse("off")))
        failures.foreach(failure =>
          Console.err.println(s"Conformance seeded run ${failure.schedule}: ${failure.message}")
        )
        Console.println(s"Conformance seeded report: $file")
        Console.println(
          s"Conformance seeded run: ${comparison.cases.size} case(s), " +
            s"${comparison.cases.count(_.verdict == SeededRun.Verdict.SeedDependent)} seed-dependent, " +
            s"${comparison.raced.size} raced, ${SeededRun.outcome(comparison, statuses)}"
        )
        if (SeededRun.failed(comparison, statuses)) 1 else 0
    }
  }

  private def failureMessage(error: Throwable): String =
    Option(error.getMessage).filter(_.nonEmpty).getOrElse(error.getClass.getSimpleName)
}
