package net.kurobako.gemstone.tools.conformance

import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import javax.xml.parsers.DocumentBuilderFactory
import net.kurobako.gemstone.vm.ConcurrencySchedule
import org.w3c.dom.Element
import scala.jdk.CollectionConverters.*
import scala.util.Using

/** Reads the runs of one seeded workload, compares them with the fixed schedule, and writes the triage report.
  *
  * A case that changes result with the schedule and reports no race points at the emulator. A case that reports a race
  * points at the code that raced: a vendor program, a library the program loaded, or a vendor namespace linked into the
  * suite binary is a vendor module, and any other code is compiled by the suite. A race line without a module, or with
  * the stable `program-<id>` id, is attributed by its kernel and function names.
  */
object SeededRun {
  enum Status(val label: String) derives CanEqual {
    case Passed  extends Status("pass")
    case Skipped extends Status("skip")
    case Failed  extends Status("fail")
    case Missing extends Status("missing")
  }

  enum Verdict(val label: String) derives CanEqual {
    case Stable        extends Verdict("stable")
    case SeedDependent extends Verdict("seed-dependent (no race; emulator defect candidate)")
    case NotRun        extends Verdict("not run (skipped or missing)")
    case RaceInProgram extends Verdict("race in program (fails)")
    case RaceInVendor  extends Verdict("race in vendor module (recorded)")
  }

  final case class Schedule(value: String) {
    def tag: String = value.replace(':', '-')
  }

  final case class CaseResult(
      name: String,
      route: String,
      program: String,
      status: Status,
      message: String,
      failures: Vector[String]
  ) {
    def identity: String = name.substring(route.length + program.length + 2)
  }

  final case class Race(caseName: String, program: String, schedule: String, line: String) {
    def vendor: Boolean =
      SeededRun.isVendorProgram(program) ||
        SeededRun.raceModule(line).exists(module =>
          !SeededRun.isStableProgramId(module) && !SeededRun.isProgramImage(module, program)
        ) ||
        SeededRun.raceKernel(line).exists(SeededRun.isVendorSymbol) ||
        SeededRun.raceFunctions(line).exists(SeededRun.isVendorSymbol)
  }

  private val StableProgramId = """program-\d+""".r

  /** Whether `module` is the stable id `ExecutionSession` uses when a load carried no source path. */
  def isStableProgramId(module: String): Boolean = StableProgramId.matches(module)

  /** Whether the conformance program `program` is a vendor test, whose code no suite source builds. */
  def isVendorProgram(program: String): Boolean = program.startsWith("vendor_")

  /** Whether `module` is the image the program itself was built as, by file name; a library the program loads is not. */
  def isProgramImage(module: String, program: String): Boolean = {
    val name = module.split('/').lastOption.getOrElse(module)
    name == program || name.startsWith(s"$program.")
  }

  /** The C++ namespaces of the header libraries a suite binary can link in, whose code is the vendor's even when the
    * suite compiles it. A vendor library loaded as its own module is attributed by [[isProgramImage]] instead.
    */
  private val VendorNamespaces = Set("rocprim", "hipcub", "thrust", "cub", "ck", "rocwmma", "composable_kernel")

  /** The outermost namespace of an Itanium-mangled C++ symbol, if it has one. */
  def symbolNamespace(symbol: String): Option[String] =
    if (!symbol.startsWith("_ZN")) None
    else {
      var index = 3
      while (index < symbol.length && "KVrRO".contains(symbol.charAt(index))) index += 1
      val start = index
      while (index < symbol.length && symbol.charAt(index).isDigit) index += 1
      if (index == start || index >= symbol.length) None
      else
        symbol.substring(start, index).toIntOption.flatMap { length =>
          Option.when(index + length <= symbol.length)(symbol.substring(index, index + length))
        }
    }

  /** Whether `symbol` is defined in a vendor library's namespace, whatever module it was linked into. */
  def isVendorSymbol(symbol: String): Boolean = symbolNamespace(symbol).exists(VendorNamespaces.contains)

  private val SharedRaceLine =
    """^data race on shared memory offset 0x[0-9a-f]+ in kernel '([^']*)'(?: \(module '([^']*)'\))?, workgroup \(\d+, \d+, \d+\): thread \d+ (?:atomically )?(?:wrote|read) at (?:function '[^']*' )?instruction 0x[0-9a-f]+ and thread \d+ (?:atomically )?(?:wrote|read) at (?:function '[^']*' )?instruction 0x[0-9a-f]+ with no barrier between them$""".r

  private val GlobalRaceLine =
    """^data race on global memory allocation \d+ offset 0x[0-9a-f]+ in kernel '([^']*)'(?: \(module '([^']*)'\))?: workgroup \(\d+, \d+, \d+\) thread \d+ (?:atomically )?(?:wrote|read) at (?:function '[^']*' )?instruction 0x[0-9a-f]+ and workgroup \(\d+, \d+, \d+\) thread \d+ (?:atomically )?(?:wrote|read) at (?:function '[^']*' )?instruction 0x[0-9a-f]+ with no ordering between them$""".r

  private val RaceLinePatterns = Vector(SharedRaceLine, GlobalRaceLine)

  private val FunctionName = """function '([^']*)'""".r

  /** Whether `line` is exactly one race line from the monitor, not program text that quotes one. */
  def isRaceLine(line: String): Boolean = RaceLinePatterns.exists(_.matches(line.trim))

  /** The loaded module named on a race line, if the emulator reported one. */
  def raceModule(line: String): Option[String] =
    RaceLinePatterns.iterator
      .map(_.findFirstMatchIn(line.trim))
      .collectFirst { case Some(matched) => Option(matched.group(2)) }
      .flatten

  /** The kernel named on a race line. */
  def raceKernel(line: String): Option[String] =
    RaceLinePatterns.iterator
      .map(_.findFirstMatchIn(line.trim))
      .collectFirst { case Some(matched) => Option(matched.group(1)) }
      .flatten

  /** The functions named on a race line's two accesses. */
  def raceFunctions(line: String): Vector[String] =
    FunctionName.findAllMatchIn(line).map(_.group(1)).toVector

  /** The checks a seeded run asks the server for; `off` and `none` leave `GEMSTONE_CHECKS` unset. */
  def checksSetting(checks: String): Either[String, Option[String]] =
    checks.trim.toLowerCase(java.util.Locale.ROOT) match {
      case ""             => Left("checks must not be empty; use 'off' to disable")
      case "off" | "none" => Right(None)
      case _              => Right(Some(checks))
    }

  /** Rejects `--checks` without `--seed`, where it would have no effect, and validates the check list. */
  def seededChecks(seeds: Vector[String], checks: Option[String]): Either[String, Option[String]] =
    if (seeds.isEmpty) {
      if (checks.isDefined) Left("--checks needs --seed") else Right(None)
    } else checksSetting(checks.getOrElse("races"))

  /** Removes a schedule's output from an earlier invocation, so a failed driver cannot be read as a current run. */
  def clearRun(directory: Path): Unit =
    if (Files.exists(directory)) {
      val paths = Using.resource(Files.walk(directory))(_.iterator().asScala.toVector)
      paths.reverse.foreach(path => Files.deleteIfExists(path))
      ()
    }

  final case class ScheduleFailure(schedule: String, message: String)

  final case class Run(
      schedule: String,
      cases: Vector[CaseResult],
      races: Vector[Race],
      racesTruncated: Boolean = false
  )

  private final case class Detail(
      name: String,
      program: String,
      races: Vector[String],
      failures: Vector[String],
      truncated: Boolean
  )

  final case class CaseComparison(
      name: String,
      program: String,
      results: Vector[(String, Status)],
      outputDiffers: Boolean,
      races: Vector[Race],
      failures: Vector[(String, String)],
      verdict: Verdict
  ) {
    def seedDependent: Boolean = results.map(_._2).distinct.sizeIs > 1
  }

  final case class Comparison(
      schedules: Vector[String],
      cases: Vector[CaseComparison],
      scheduleFailures: Vector[ScheduleFailure] = Vector.empty,
      racesTruncated: Boolean = false
  ) {
    def failed: Boolean =
      scheduleFailures.nonEmpty ||
        cases.exists(_.results.exists((_, status) => status == Status.Failed || status == Status.Missing)) ||
        cases.exists(c =>
          c.verdict == Verdict.SeedDependent || c.verdict == Verdict.RaceInProgram || c.verdict == Verdict.NotRun
        )
    def raced: Vector[CaseComparison] = cases.filter(_.races.nonEmpty)
  }

  /** Whether the command exits red: a failed comparison or any non-zero driver status. */
  def failed(comparison: Comparison, driverStatuses: Vector[Int]): Boolean =
    comparison.failed || driverStatuses.exists(_ != 0)

  /** The word the summary prints; it must agree with the exit status. */
  def outcome(comparison: Comparison, driverStatuses: Vector[Int]): String =
    if (failed(comparison, driverStatuses)) "failed" else "passed"

  def schedules(seeds: Vector[String]): Vector[Schedule] = {
    val canonical = seeds.map { value =>
      if (value.trim.isEmpty) throw IllegalArgumentException("blank concurrency schedule")
      ConcurrencySchedule.parse(value) match {
        case Left(_)         => throw IllegalArgumentException(s"invalid concurrency schedule '$value'")
        case Right(schedule) => Schedule(render(schedule))
      }
    }
    (Schedule("fixed") +: canonical).distinctBy(_.value)
  }

  private def render(schedule: ConcurrencySchedule): String = schedule match {
    case ConcurrencySchedule.Fixed          => "fixed"
    case random: ConcurrencySchedule.Random => s"random:${random.seed}"
    case pct: ConcurrencySchedule.Pct       => s"pct:${pct.seed}:${pct.depth}"
  }

  def readRun(directory: Path, schedule: String): Run = {
    val run       = latestRun(directory)
    val cases     = readJunit(run.resolve("junit.xml"))
    val byProgram = cases.groupBy(c => (c.route, c.program)).view.mapValues(_.map(_.name)).toMap
    val logs      = Using.resource(Files.walk(run))(_.iterator().asScala.toVector)
    val details   = logs
      .filter(path => path.getFileName.toString == "output.log" && Files.isRegularFile(path))
      .flatMap { path =>
        val parts = run.relativize(path).iterator().asScala.map(_.toString).toVector
        val owner = parts match {
          case Vector(route, program, index, _) if index.forall(_.isDigit) =>
            val batch = path.getParent.resolve("batch.cases")
            val names =
              if (Files.isRegularFile(batch)) Files.readAllLines(batch, StandardCharsets.UTF_8).asScala.toVector
              else byProgram.getOrElse((route, program), Vector.empty).lift(index.toInt).toVector
            names.map(name => (name, program))
          case _ => Vector.empty
        }
        val lines = Files.readAllLines(path, StandardCharsets.UTF_8).asScala.toVector
        val races = lines.map(_.trim).filter(isRaceLine)
        owner.map((name, program) =>
          Detail(
            name,
            program,
            races,
            failures(lines),
            lines.exists(_.trim == "further data races are not printed")
          )
        )
      }
      .toVector
    val races = details.flatMap(detail => detail.races.map(line => Race(detail.name, detail.program, schedule, line)))
    val failuresByCase = details.groupMapReduce(_.name)(_.failures)(_ ++ _)
    Run(
      schedule,
      cases.map(c => c.copy(failures = failuresByCase.getOrElse(c.name, Vector.empty).distinct)),
      races,
      details.exists(_.truncated)
    )
  }

  def compare(runs: Vector[Run], scheduleFailures: Vector[ScheduleFailure] = Vector.empty): Comparison = {
    val names  = runs.flatMap(_.cases.map(_.name)).distinct
    val lookup = runs.map(run => run.schedule -> run.cases.map(c => c.name -> c).toMap).toMap
    val cases  = names.map { name =>
      val results  = runs.map(run => run.schedule -> lookup(run.schedule).get(name).fold(Status.Missing)(_.status))
      val outputs  = runs.flatMap(run => lookup(run.schedule).get(name)).map(_.message).distinct
      val races    = runs.flatMap(_.races.filter(_.caseName == name))
      val failures = runs.flatMap(run =>
        lookup(run.schedule).get(name).toVector.flatMap(c => c.failures.map(test => run.schedule -> test))
      )
      val program   = runs.iterator.flatMap(_.cases.find(_.name == name)).next().program
      val tentative = CaseComparison(name, program, results, outputs.sizeIs > 1, races, failures, Verdict.Stable)
      tentative.copy(verdict = verdict(tentative))
    }
    Comparison(runs.map(_.schedule), cases, scheduleFailures, runs.exists(_.racesTruncated))
  }

  private def verdict(c: CaseComparison): Verdict =
    if (c.races.nonEmpty) {
      if (c.races.forall(_.vendor)) Verdict.RaceInVendor else Verdict.RaceInProgram
    } else if (c.results.exists((_, status) => status == Status.Missing)) Verdict.NotRun
    else if (c.seedDependent && c.results.exists((_, status) => status == Status.Skipped)) Verdict.NotRun
    else if (c.seedDependent) Verdict.SeedDependent
    else Verdict.Stable

  def report(comparison: Comparison, workload: String, checks: String): String = {
    val schedules = comparison.schedules
    val summary   = Status.values.map(status => status -> comparison.cases.count(_.results.exists(_._2 == status)))
    val lines     = new StringBuilder
    def append(line: String): Unit = { val _ = lines.append(line).append('\n') }
    append("# Seeded conformance run")
    append("")
    append(s"- workload: `$workload`")
    append(s"- checks: `$checks`")
    append(s"- schedules: ${schedules.map(schedule => s"`$schedule`").mkString(", ")}")
    append(
      s"- cases: ${comparison.cases.size} (${summary.map((status, count) => s"$count ${status.label}").mkString(", ")})"
    )
    val raceCount = comparison.raced.map(_.races.size).sum
    append(
      s"- races: ${if (comparison.racesTruncated) "at least " else ""}$raceCount line(s) in ${comparison.raced.size} case(s)"
    )
    if (comparison.racesTruncated)
      append("- the monitor stopped after its report limit; the true race count is higher")
    append("")
    if (schedules.isEmpty) {
      append("No schedule produced a report.")
      append("")
    } else {
      append("## Cases")
      append("")
      append(s"| case | ${schedules.mkString(" | ")} | verdict |")
      append(s"| --- | ${schedules.map(_ => "---").mkString(" | ")} | --- |")
      comparison.cases.foreach { c =>
        val result = c.results.map((_, status) => status.label).mkString(" | ")
        append(s"| ${c.name} | $result | ${c.verdict.label} |")
      }
      append("")
    }
    append("## Failed schedules")
    append("")
    comparison.scheduleFailures match {
      case Vector() => append("None.")
      case failed   =>
        append("| schedule | failure |")
        append("| --- | --- |")
        failed.foreach(failure => append(s"| ${failure.schedule} | ${failure.message.replace("|", "\\|")} |"))
    }
    append("")
    append("## Failing tests")
    append("")
    comparison.cases.flatMap(c => c.failures.map(entry => (c, entry))) match {
      case Vector() => append("None.")
      case failed   =>
        append("| case | schedule | failing test |")
        append("| --- | --- | --- |")
        failed.foreach((c, entry) => append(s"| ${c.name} | ${entry._1} | ${entry._2} |"))
    }
    append("")
    append("## Seed-dependent results")
    append("")
    comparison.cases.filter(_.verdict == Verdict.SeedDependent) match {
      case Vector()  => append("None.")
      case dependent =>
        append("A case that changes result with the schedule and reports no race points at the emulator. Reduce it and")
        append("report it with the route, seed, and schedule.")
        append("")
        dependent.foreach { c =>
          append(s"- `${c.name}`: ${c.results.map((schedule, status) => s"$schedule ${status.label}").mkString(", ")}" +
            (if (c.outputDiffers) " (failure output also differs)" else ""))
        }
    }
    append("")
    append("## Races")
    append("")
    comparison.raced match {
      case Vector() => append("None.")
      case raced    =>
        append("| case | schedule | race |")
        append("| --- | --- | --- |")
        raced.foreach(c =>
          c.races.foreach(race => append(s"| ${race.caseName} | ${race.schedule} | ${race.line.replace("|", "\\|")} |"))
        )
    }
    append("")
    append("## Vendor-module races (recorded, not failing)")
    append("")
    comparison.raced.flatMap(_.races).filter(_.vendor) match {
      case Vector() => append("None.")
      case vendor   => vendor.foreach(race => append(s"- `${race.caseName}` (${race.schedule}): ${race.line}"))
    }
    append("")
    lines.toString
  }

  private def latestRun(directory: Path): Path = {
    val direct = directory.resolve("direct")
    require(Files.isDirectory(direct), s"seeded run has no direct report directory: $direct")
    val runs = Using.resource(Files.list(direct))(
      _.iterator().asScala.filter(path =>
        Files.isDirectory(path) && path.getFileName.toString.startsWith("run-")
      ).toVector
    )
    runs.maxByOption(
      _.getFileName.toString
    ).getOrElse(throw IllegalArgumentException(s"seeded run has no run directory under $direct"))
  }

  private def readJunit(file: Path): Vector[CaseResult] = {
    require(Files.isRegularFile(file), s"seeded run has no JUnit report: $file")
    val factory = DocumentBuilderFactory.newInstance()
    factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
    factory.setFeature("http://xml.org/sax/features/external-general-entities", false)
    factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false)
    factory.setXIncludeAware(false)
    factory.setExpandEntityReferences(false)
    val document = factory.newDocumentBuilder().parse(file.toFile)
    val nodes    = document.getElementsByTagName("testcase")
    (0 until nodes.getLength).toVector.map { index =>
      val element = nodes.item(index) match {
        case element: Element => element
        case other            => throw IllegalArgumentException(s"invalid JUnit testcase node: ${other.getNodeName}")
      }
      val name  = element.getAttribute("name")
      val parts = name.split('/').toVector
      require(parts.sizeIs >= 3, s"invalid JUnit case name: $name")
      val children = (0 until element.getChildNodes.getLength).map(index => element.getChildNodes.item(index)).toVector
      val failure  =
        children.collectFirst { case e: Element if e.getTagName == "failure" || e.getTagName == "error" => e }
      val skipped = children.collectFirst { case e: Element if e.getTagName == "skipped" => e }
      val output  = children.collectFirst { case e: Element if e.getTagName == "system-out" => e.getTextContent }
      val status  = if (failure.nonEmpty) Status.Failed else if (skipped.nonEmpty) Status.Skipped else Status.Passed
      val message = failure.orElse(skipped).map(_.getAttribute("message")).getOrElse("") + output.getOrElse("")
      CaseResult(name, parts(0), parts(1), status, normalise(message), Vector.empty)
    }
  }

  private def normalise(text: String): String =
    "Randomness seeded to: \\d+".r.replaceAllIn(text, "Randomness seeded to: <seed>")

  private def failures(lines: Vector[String]): Vector[String] = {
    val separators = lines.indices.filter(index => lines(index).matches("-{20,}"))
    separators
      .collect {
        case index if index + 2 < lines.size && lines(index + 2).matches("-{20,}") && lines(index + 1).trim.nonEmpty =>
          lines(index + 1).trim
      }
      .distinct
      .toVector
  }
}
