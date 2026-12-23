package net.kurobako.gemstone.explorer

import com.raquo.laminar.api.L.*
import com.raquo.laminar.codecs.StringAsIsCodec
import java.nio.charset.StandardCharsets
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.collection.Vec.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.profile.*
import net.kurobako.gemstone.string.*
import net.kurobako.gemstone.vm.LaunchGeometry.*

/** Loads a compiled GPU program, runs it on the real VM, and shows what it did: the instructions it ran, the semantics
  * of the one a step selects, and the occupancy of the launch over its issue stream.
  */
object ProgramPage {

  private val minimum = htmlAttr("min", StringAsIsCodec)
  private val maximum = htmlAttr("max", StringAsIsCodec)

  def apply(targets: Map[Language, Var[Option[String]]]): HtmlElement = {
    val language   = Var(Language.PTX)
    val source     = Var(Examples.mandelbrot)
    val kernel     = Var("mandelbrot")
    val launchText = Var("<<<[4,1,1],[8,8,1]>>>")
    val status     = Var[Either[String, String]](Right(""))
    val loaded     = Var(Option.empty[ProgramRun.Loaded])
    val trace      = Var(Trace.empty)
    val rows       = Var(Vec.empty[Row])
    val liveness   = Var(Liveness.empty)
    val selected   = Var(Option.empty[Long])
    val result     = Var(Option.empty[ProgramRun.Run])
    val heatOn     = Var(false)
    val metric     = Var(Heat.Metric.Issues)
    val chosen     = Var(Option.empty[Architecture])
    val probes     = Var(Vec.empty[Probes.Named])
    val probeName  = Var("")

    val heat = loaded.signal.combineWith(result.signal, chosen.signal).map {
      case (Some(program), Some(found), Some(architecture)) =>
        val profile = found.profiled(architecture)
        Some((
          profile,
          program.listing.toOption.map(listing => Heat.of(listing, profile)),
          Heat.topFindings(profile, 5)
        ))
      case _ => None
    }

    val flow = loaded.signal.combineWith(kernel.signal).map {
      case (Some(program), name) => FlowView.flow(program.image, name).map(value => (program.image.language, value))
      case _                     => Left("Load a program to draw its control flow.")
    }

    val blocks = result.signal.combineWith(chosen.signal).map {
      case (Some(found), Some(architecture)) => Some(BlockAnalysisView.model(found.stream, architecture))
      case _                                 => None
    }

    val summary = loaded.signal.combineWith(heat).map {
      case (Some(program), Some((profile, _, top))) => Some(HeatView.summary(profile, top, program.listing.toOption))
      case _                                        => None
    }

    def target: Option[String] = targets(language.now()).now()

    def clear(): Unit = {
      loaded.now().foreach(_.close())
      loaded.set(None)
      trace.set(Trace.empty)
      rows.set(Vec.empty)
      liveness.set(Liveness.empty)
      selected.set(None)
      result.set(None)
      probes.set(Vec.empty)
    }

    def load(): Unit = {
      clear()
      image(language.now(), source.now(), target)
        .flatMap(bytes => ProgramRun.load(ProgramListing.Image(language.now(), bytes, target))) match {
        case Left(error)    => status.set(Left(error))
        case Right(program) =>
          loaded.set(Some(program))
          // The dropdown follows the architecture the image names, so the listing decodes it as it was compiled.
          program.image.target.foreach(value => targets(program.image.language).set(Some(value)))
          kernel.set(program.kernels.headOption.fold("")(_.raw))
          status.set(
            program.listing match {
              case Left(error)    => Left(s"loaded ${program.kernels.size} kernels, but no listing: $error")
              case Right(listing) =>
                Right(s"loaded ${program.kernels.size} kernels and listed ${listing.lines.size} instructions")
            }
          )
      }
    }

    def run(): Unit = {
      val request = for {
        program <- loaded.now().toRight("load a program first")
        name    <- kernel.now().refine[NonEmpty[String]].left.map(_ => "name a kernel")
        config  <- launch(launchText.now())
      } yield (program, name, config)
      request.flatMap((program, name, config) =>
        ProgramRun.run(program, name, config.lanes, config.groups).map(found => program -> found)
      ) match {
        case Left(error)             => status.set(Left(error))
        case Right((program, found)) =>
          trace.set(found.trace)
          rows.set(Timeline.layout(found.trace))
          liveness.set(Liveness.of(found.trace))
          selected.set(found.trace.steps.headOption.map(_.issue))
          Var.set(result -> Some(found), chosen -> ProgramRun.defaultArchitecture(program.image.language))
          val stopped   = found.failure.fold("")(fault => s", stopped: ${fault.description.raw}")
          val truncated = if (found.complete) "" else s", recorded the first ${found.trace.steps.size} issues"
          status.set(Right(s"${found.trace.steps.size} issues over ${rows.now().size} workgroups$stopped$truncated"))
      }
    }

    def seek(issue: Long): Unit = {
      val last = math.max(0L, trace.now().issues - 1L)
      selected.set(Some(math.max(0L, math.min(issue, last))))
    }

    def move(by: Long): Unit = seek(selected.now().getOrElse(0L) + by)

    /** Names the instruction of the selected step, keeping its address so a rerun resolves it again. */
    def markCurrent(): Unit =
      for {
        name    <- probeName.now().refine[NonEmpty[String]].toOption
        issue   <- selected.now()
        step    <- trace.now().stepAt(issue)
        address <- step.location.instruction
      } {
        val named = Probes.Named(name, address.raw)
        probes.now().find(probe => probe.name == name && probe.address != named.address) match {
          case Some(other) => status.set(Left(s"probe $name is already named at 0x${other.address.toHexString}"))
          case None if !probes.now().exists(_ == named) => probes.update(_ :+ named)
          case None                                     => ()
        }
      }

    div(
      cls := "page program",
      div(
        cls := "toolbar",
        Explorer.languageTabs(language) { value =>
          clear()
          language.set(value)
          source.set(if (value == Language.PTX) Examples.ptx else example(value))
          status.set(Right(""))
        },
        child <-- language.signal.map(value => Explorer.targetSelect(value.model, targets(value))),
        label(
          cls := "field",
          "kernel",
          input(
            cls := "kernel",
            controlled(value <-- kernel.signal, onInput.mapToValue --> kernel)
          )
        ),
        label(
          cls := "field",
          "launch",
          input(
            cls         := "launch",
            placeholder := "<<<[4,1,1],[8,8,1]>>>",
            title       := "grid dimensions, then lanes per workgroup; the second bracket may be omitted",
            controlled(value <-- launchText.signal, onInput.mapToValue --> launchText)
          )
        ),
        button("Load", onClick --> (_ => load())),
        button(cls := "primary", "Run", onClick --> (_ => run())),
        label(
          cls := "field",
          "probe",
          input(
            cls         := "probe",
            placeholder := "name",
            controlled(value <-- probeName.signal, onInput.mapToValue --> probeName)
          )
        ),
        button("Mark", onClick --> (_ => markCurrent())),
        span(
          cls := "probe-list",
          child.text <--
            probes.signal.map(_.map(probe => s"${probe.name.raw}@0x${probe.address.toHexString}").mkString(", "))
        )
      ),
      div(
        cls := "status-line",
        cls <-- status.signal.map(_.fold(_ => "error", _ => "ok")),
        child.text <-- status.signal.map(_.merge)
      ),
      div(
        cls := "program-panes",
        div(
          cls := "pane source",
          textArea(
            spellCheck := false,
            controlled(value <-- source.signal, onInput.mapToValue --> source)
          )
        ),
        div(
          cls := "pane listing",
          HeatView.controls(heatOn, metric, chosen),
          child <-- chosen.signal.map(architecture => if (architecture.isEmpty) HeatView.choose else emptyNode),
          child <-- loaded.signal.combineWith(selected.signal, trace.signal, heat, heatOn.signal, metric.signal).map {
            case (Some(program), choice, recorded, profiled, shaded, measure) =>
              val current = choice.flatMap(recorded.stepAt)
              val heats   =
                profiled.flatMap(_._2).filter(_.size == program.lines.size).getOrElse(Vec.empty[Option[LineHeat]])
              val maximum = Heat.maximum(heats, measure)
              val shown   = shaded && heats.nonEmpty
              div(
                cls := "listing-body",
                Option.when(shown)(HeatView.legend(measure, maximum)),
                div(
                  cls := "lines",
                  program.lines.zipWithIndex.map { (line, index) =>
                    val here = current.exists(step =>
                      step.location.instruction.map(_.raw).contains(line.address) &&
                        (step.location.function.isEmpty || step.location.function == line.function)
                    )
                    val found = heats.lift(index).flatten
                    val level = if (shaded) found.fold(0)(value => Heat.level(measure.value(value), maximum)) else 0
                    div(
                      cls := Vec(
                        "line",
                        if (here) "current" else "",
                        if (level > 0) s"heat heat-$level" else ""
                      ).filter(_.nonEmpty).mkString(" "),
                      title := found.filter(_ => shaded).fold("")(Heat.hover),
                      span(cls := "address", SandboxEvidence.address(program.image.language, line.address)),
                      Option.when(shown)(
                        span(cls := "heat-value", found.fold("")(value => Heat.format(measure.value(value))))
                      ),
                      span(cls := "text", line.text)
                    )
                  }
                )
              )
            case (None, _, _, _, _, _) => div(cls := "empty", "Load a program to list its instructions.")
          },
          child <-- result.signal.combineWith(chosen.signal, probes.signal).map {
            case (Some(found), Some(architecture), named) if named.nonEmpty =>
              Probes.regions(found.stream, architecture, named) match {
                case Left(error)   => div(cls := "empty", error)
                case Right(timing) =>
                  div(
                    cls := "probe-regions",
                    Option.when(timing.counters.truncated)(
                      div(
                        cls := "empty",
                        s"the replay stopped at ${timing.counters.cycles} cycles; the regions are partial"
                      )
                    ),
                    timing.probeError.map(error => div(cls := "empty", error)),
                    timing.shadowed.map { (dropped, winner) =>
                      div(cls := "probe-shadowed", s"probe ${dropped.name.raw} shadowed by ${winner.name.raw}")
                    },
                    timing.regions.sortBy(region => -region.cycles).map { region =>
                      val reasons = region.stalls.toVector
                        .sortBy((stall, _) => stall.ordinal)
                        .map((stall, cycles) => s"$stall $cycles")
                        .mkString(", ")
                      div(
                        cls := "probe-region",
                        s"${region.from.raw} -> ${region.to.fold("end")(_.raw)}: ${region.occurrences} x, " +
                          s"${region.cycles} cycles, ${region.issues} issues" +
                          (if (reasons.isEmpty) "" else s" ($reasons)")
                      )
                    }
                  )
              }
            case (Some(_), None, named) if named.nonEmpty =>
              div(cls := "empty", "Choose an architecture to time the probes.")
            case (None, _, named) if named.nonEmpty => div(cls := "empty", "Run the program to time the probes.")
            case _                                  => emptyNode
          }
        ),
        div(
          cls := "pane flow",
          child <-- flow.map {
            case Left(message)                => div(cls := "empty", message)
            case Right((flowLanguage, value)) => FlowView.render(flowLanguage, value)
          }
        )
      ),
      child <-- summary.map(_.getOrElse(emptyNode)),
      child <-- blocks.map(_.fold(emptyNode)(BlockAnalysisPanel.render)),
      div(
        cls := "timeline-pane",
        child <-- liveness.signal.combineWith(trace.signal).map { (live, recorded) =>
          if (recorded.issues == 0L) emptyNode else LivenessView.render(recorded, live)(seek(_))
        },
        child <-- rows.signal.combineWith(trace.signal).map { (bands, recorded) =>
          if (bands.isEmpty) div(cls := "empty", "Run a program to draw its occupancy over time.")
          else TimelineView.render(recorded, bands)(seek(_))
        },
        legendBar
      ),
      child <-- selected.signal.combineWith(trace.signal, loaded.signal, liveness.signal).map {
        case (Some(issue), recorded, program, live) =>
          val step = recorded.stepAt(issue)
          div(
            cls := "step-view",
            div(
              cls := "step-controls",
              button("\u25c0", onClick --> (_ => move(-1L))),
              input(
                typ     := "range",
                minimum := "0",
                maximum := math.max(0L, recorded.issues - 1L).toString,
                controlled(
                  value <-- selected.signal.map(_.getOrElse(0L).toString),
                  onInput.mapToValue --> ((text: String) => text.toLongOption.foreach(seek(_)))
                )
              ),
              button("\u25b6", onClick --> (_ => move(1L))),
              span(cls := "step-count", s"issue $issue of ${recorded.issues}")
            ),
            step.fold(div(cls := "empty", "No issue recorded."))(value => detail(value, program, live, recorded))
          )
        case (None, _, _, _) => emptyNode
      }
    )
  }

  private def example(language: Language): String = language match {
    case Language.PTX    => Examples.mandelbrot
    case Language.SASS   => SassExample.cubin
    case Language.AMDGPU => AmdgpuExample.codeObject
    case Language.SPIRV  => SpirvExample.module
  }

  /** The bytes of `source`: text for PTX, an assembled module for SPIR-V assembly, hex for the binary ISAs. */
  private def image(language: Language, source: String, target: Option[String]): Either[String, Vec[Byte]] =
    language match {
      case Language.PTX   => Right(Vec.from(source.getBytes(StandardCharsets.UTF_8)))
      case Language.SPIRV =>
        if (source.linesIterator.exists(_.trim.startsWith("Op"))) SPIRVModel.assemble(source, target).flatMap(Hex.parse)
        else Hex.parse(source)
      case Language.SASS | Language.AMDGPU => Hex.parse(source)
    }

  private def dimensions(text: String): Either[String, Dimensions] = text.split(',').map(_.trim).toVec match {
    case Vec(x, y, z) =>
      for {
        first  <- positive(x)
        second <- positive(y)
        third  <- positive(z)
      } yield Dimensions(first, second, third)
    case _ => Left(s"expected three comma-separated positive dimensions, got '$text'")
  }

  /** A CUDA-style launch: the grid of workgroups first, optionally followed by the lanes of each workgroup. */
  private def launch(text: String): Either[String, Launch] = text.trim match {
    case LaunchSyntax(groups, lanes) =>
      for {
        count <- dimensions(groups)
        size  <- dimensions(lanes)
      } yield Launch(count, size)
    case GridSyntax(groups) =>
      dimensions(groups).map(count => Launch(count, Dimensions(1, 1, 1)))
    case _ => Left("expected <<<[gridX,gridY,gridZ]>>> or <<<[gridX,gridY,gridZ],[lanesX,lanesY,lanesZ]>>>")
  }

  private val LaunchSyntax = """<<<\s*\[([^\]]*)]\s*,\s*\[([^\]]*)]\s*>>>""".r
  private val GridSyntax   = """<<<\s*\[([^\]]*)]\s*>>>""".r

  private case class Launch(groups: Dimensions, lanes: Dimensions)

  private def positive(text: String): Either[String, Int > 0] =
    text.toIntOption.toRight(s"'$text' is not a number").flatMap(_.refine[Int > 0].left.map(_.raw))

  /** What a step ran, where it was, what it read and wrote, and what the instruction it ran means. */
  private def detail(
      step: TraceStep,
      program: Option[ProgramRun.Loaded],
      live: Liveness,
      recorded: Trace
  ): HtmlElement = {
    val line      = program.flatMap(_.listing.toOption).flatMap(_.find(step.location))
    val liveNames = live.liveAt(recorded, step.issue.toInt)
    div(
      cls := "step-detail",
      div(
        cls := "step-head",
        span(cls := "badge", step.location.kernel.raw),
        code(line.fold("<no listing for this instruction>")(_.text))
      ),
      table(
        cls := "step-facts",
        tbody(
          tr(th("workgroup"), td(coordinates(step.location.workgroup))),
          tr(th("unit"), td(s"${step.unit.ordinal.raw} of ${step.unit.lanes.raw} lanes")),
          tr(th("lane"), td(step.location.lane.fold("all lanes")(_.raw.toString))),
          tr(th("function"), td(step.location.function.fold("-")(_.raw))),
          tr(
            th("where"),
            td(step.location.instruction.fold("-")(value =>
              SandboxEvidence.address(programLanguage(program), value.raw)
            ))
          ),
          tr(
            th("live"),
            td(if (live.reported) s"${liveNames.size} registers per lane" else "not reported by this ISA's view")
          ),
          tr(th("reads"), td(registerNames(step.use.reads))),
          tr(th("writes"), td(registerNames(step.use.writes)))
        )
      ),
      liveRegisters(live, liveNames),
      values(step.values),
      line.fold(div(cls := "empty", "The program's listing has no instruction here."))(value =>
        definition(programLanguage(program), boundary(program), value.mnemonic)
      )
    )
  }

  private def registerNames(found: Vec[String]): String =
    if (found.isEmpty) "-" else found.mkString(", ")

  /** The registers the unit holds live just before the step, which is the pressure the instruction adds to. */
  private def liveRegisters(live: Liveness, names: Vec[String]): HtmlElement =
    if (!live.reported) div(cls := "empty", "This ISA's view reports no register uses.")
    else if (names.isEmpty) div(cls := "live-registers", h4("Live registers"), p(cls := "empty", "None."))
    else
      div(
        cls := "live-registers",
        h4(s"Live registers (${names.size})"),
        div(cls := "names", names.map(name => span(cls := "register", name)))
      )

  /** The machine's registers at the step, one column per lane of the unit. */
  private def values(found: Vec[RegisterValue]): HtmlElement =
    if (found.isEmpty) div(cls := "empty", "This ISA's view names no registers to show.")
    else {
      val names = found.map(_.name).distinct
      val lanes = found.map(_.lane).distinct
      val cells = found.reverse.map(value => (value.name, value.lane) -> value.bits).toMap
      div(
        cls := "values",
        h4("Values"),
        table(
          thead(tr(th(""), lanes.map(lane => th(if (lane < 0) "wave" else s"lane $lane")))),
          tbody(names.map { name =>
            tr(
              th(name),
              lanes.map { lane =>
                td(cells.get((name, lane)).fold("-")(SandboxEvidence.bits(_)))
              }
            )
          })
        )
      )
    }

  private def coordinates(value: Option[Coordinates]): String =
    value.fold("-")(point => s"(${point.x.raw}, ${point.y.raw}, ${point.z.raw})")

  private def programLanguage(program: Option[ProgramRun.Loaded]): Language =
    program.fold(Language.PTX)(_.image.language)

  private def boundary(program: Option[ProgramRun.Loaded]): Option[String] = program.flatMap(_.image.target)

  /** The catalogue's semantics for `mnemonic`, as the instructions page renders them. */
  private def definition(language: Language, target: Option[String], mnemonic: String): HtmlElement = {
    val entries = language.model.entries(target)
    entries.find(_.key == mnemonic.toLowerCaseRoot) match {
      case None => div(cls := "semantics", h4("Semantics"), p(cls := "pending", s"$mnemonic is not in the catalogue."))
      case Some(entry) =>
        entry.forms.headOption match {
          case None =>
            div(cls := "semantics", h4("Semantics"), p(cls := "pending", "The catalogue has no form for this."))
          case Some(form) =>
            div(
              cls := "semantics",
              h4(s"Semantics of ${entry.mnemonic}"),
              MachineSemanticsPanel.render(
                language.model.semanticsOf(entry, form),
                language,
                () => target,
                laneLimit = Some(1)
              )
            )
        }
    }
  }

  private val legendBar: HtmlElement = div(
    cls := "legend-items",
    span(cls := "legend-item"),
    span(cls := "segment running", "running"),
    span(cls := "segment blocked barrier", "barrier"),
    span(cls := "segment blocked memory", "memory"),
    span(cls := "segment blocked collective", "collective"),
    span(cls := "segment blocked members", "lanes"),
    span(cls := "segment retired", "finished")
  )
}
