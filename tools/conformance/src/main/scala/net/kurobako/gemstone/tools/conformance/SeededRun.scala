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
  * points at the program that launched the kernel, or at a vendor program whose kernels come from a vendor library.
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
    case RaceInProgram extends Verdict("race in program (fails)")
    case RaceInVendor  extends Verdict("race in vendor program (recorded)")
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
    def vendor: Boolean = program.startsWith("vendor_")
  }

  final case class Run(schedule: String, cases: Vector[CaseResult], races: Vector[Race])

  private final case class Detail(name: String, program: String, races: Vector[String], failures: Vector[String])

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

  final case class Comparison(schedules: Vector[String], cases: Vector[CaseComparison]) {
    def failed: Boolean =
      cases.exists(_.results.exists((_, status) => status == Status.Failed || status == Status.Missing)) ||
        cases.exists(c => c.seedDependent || c.verdict == Verdict.RaceInProgram)
    def raced: Vector[CaseComparison] = cases.filter(_.races.nonEmpty)
  }

  def schedules(seeds: Vector[String]): Vector[Schedule] = {
    seeds.foreach { value =>
      if (ConcurrencySchedule.parse(value).isLeft)
        throw IllegalArgumentException(s"invalid concurrency schedule '$value'")
    }
    (Schedule("fixed") +: seeds.map(Schedule(_))).distinctBy(_.value)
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
          case Vector(route, program, index, _) if index.forall(_.isDigit) && route != "warmup" =>
            val batch = path.getParent.resolve("batch.cases")
            val names =
              if (Files.isRegularFile(batch)) Files.readAllLines(batch, StandardCharsets.UTF_8).asScala.toVector
              else byProgram.getOrElse((route, program), Vector.empty).lift(index.toInt).toVector
            names.map(name => (name, program))
          case _ => Vector.empty
        }
        val lines = Files.readAllLines(path, StandardCharsets.UTF_8).asScala.toVector
        owner.map((name, program) =>
          Detail(name, program, lines.filter(_.contains("data race on ")).map(_.trim), failures(lines))
        )
      }
      .toVector
    val races = details.flatMap(detail => detail.races.map(line => Race(detail.name, detail.program, schedule, line)))
    val failuresByCase = details.groupMapReduce(_.name)(_.failures)(_ ++ _)
    Run(schedule, cases.map(c => c.copy(failures = failuresByCase.getOrElse(c.name, Vector.empty).distinct)), races)
  }

  def compare(runs: Vector[Run]): Comparison = {
    require(runs.nonEmpty, "a seeded comparison needs at least one run")
    val first = runs.head
    val names =
      runs.foldLeft(first.cases.map(_.name))((all, run) => all ++ run.cases.map(_.name).filterNot(all.contains))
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
    Comparison(runs.map(_.schedule), cases)
  }

  private def verdict(c: CaseComparison): Verdict =
    if (c.races.nonEmpty) {
      if (c.races.forall(_.vendor)) Verdict.RaceInVendor else Verdict.RaceInProgram
    } else if (c.seedDependent) Verdict.SeedDependent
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
    append(s"- races: ${comparison.raced.map(_.races.size).sum} line(s) in ${comparison.raced.size} case(s)")
    append("")
    append("## Cases")
    append("")
    append(s"| case | ${schedules.mkString(" | ")} | verdict |")
    append(s"| --- | ${schedules.map(_ => "---").mkString(" | ")} | --- |")
    comparison.cases.foreach { c =>
      val result = c.results.map((_, status) => status.label).mkString(" | ")
      append(s"| ${c.name} | $result | ${c.verdict.label} |")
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
    comparison.cases.filter(_.seedDependent) match {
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
    append("## Vendor-program races (recorded, not failing)")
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
      val message = failure.orElse(skipped).map(_.getAttribute("message")).getOrElse("") + output.fold("")(normalise)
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
