package net.kurobako.gemstone.profile

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.vm.*

/** Temporary: coordinate descent for the T548 front-end constants against the real simulator, with the plan's held-out
  * check (fit on the control rows, score the layout rows, and the other way round) and a per-constant sensitivity list.
  */
object FitMain {
  import HardwareLoops.Row

  private val tolerance = 0.25

  private def analysed(
      architecture: Architecture,
      rows: Vec[Row],
      warps: Int
  ): PipelineSimulator.Block = {
    val branchBytes = if architecture.name.startsWith("sm") then 16L else 4L
    val placement   = Some(PipelineSimulator.Placement(Vec.tabulate(warps)(_ => 1)))
    HardwareLoops
      .stream(rows, warps, 0L, branchBytes, 32)
      .flatMap(BlockAnalysis.of(_, architecture, placement))
      .fold(
        message => throw new RuntimeException(message),
        _.regions.find(_.kind == BlockAnalysis.Kind.Loop).map(_.status) match {
          case Some(BlockAnalysis.Status.Executed(timing)) => timing.block
          case other                                       => throw new RuntimeException(s"no executed loop: $other")
        }
      )
  }

  private def modelled(architecture: Architecture, rows: Map[String, Vec[Row]], name: String): Double =
    try analysed(architecture, rows(name), 1).cyclesPerIteration
    catch { case _: RuntimeException => Double.NaN }

  private def error(
      rows: Map[String, Vec[Row]],
      measured: Map[String, Double],
      constants: Architecture
  ): (Int, Double, Double) = {
    var outside = 0
    var total   = 0.0
    var worst   = 0.0
    measured.toVector.sortBy(_._1).foreach { (name, cycles) =>
      val value    = modelled(constants, rows, name)
      val relative = if value.isNaN then 1.0 else math.abs(value - cycles) / cycles
      if relative > tolerance then outside += 1
      total += relative
      worst = math.max(worst, relative)
    }
    (outside, total / measured.size, worst)
  }

  private def estimate[A](value: A): Architecture.Sourced[A] =
    Architecture.Sourced(value, Architecture.Source.Estimate("t548 fit"))

  private def withConstants(
      architecture: Architecture,
      fetch: Option[Int],
      line: Int,
      branch: Int,
      condition: Int,
      scalar: Int
  ): Architecture = architecture.copy(
    fetchLine = fetch.map(estimate(_)),
    lineRedirect = Some(estimate(line)),
    branchRedirect = Some(estimate(branch)),
    conditionLatency = Some(estimate(condition)),
    scalarAfter = Map(Pipe.Fma -> estimate(scalar))
  )

  private def descent(
      architecture: Architecture,
      rows: Map[String, Vec[Row]],
      measured: Map[String, Double]
  ): Architecture = {
    var best                                    = (Int.MaxValue, Double.MaxValue, Architecture.gfx1030)
    def consider(constants: Architecture): Unit = {
      val score = error(rows, measured, constants)
      if score._1 < best._1 || (score._1 == best._1 && score._2 < best._2) then best = (score._1, score._2, constants)
    }
    for {
      fetch     <- Vector(Some(64), Some(32), None)
      branch    <- 4 to 34 by 2
      condition <- Vector(0, 4, 8, 12, 16)
      scalar    <- Vector(0, 2, 4, 6)
    }
      consider(withConstants(architecture, fetch, branch / 2, branch, condition, scalar))
    for (_ <- 1 to 4) {
      val c = best._3
      for (branch <- 4 to 40) consider(c.copy(branchRedirect = Some(estimate(branch))))
      for (line <- 0 to 40) consider(c.copy(lineRedirect = Some(estimate(line))))
      for (condition <- 0 to 21) consider(c.copy(conditionLatency = Some(estimate(condition))))
      for (scalar <- 0 to 7) consider(c.copy(scalarAfter = Map(Pipe.Fma -> estimate(scalar))))
      for (fetch <- Vector(Some(64), Some(32), None)) consider(c.copy(fetchLine = fetch.map(estimate(_))))
      for (issue <- Vector(None, Some(2), Some(4))) consider(c.copy(waveIssueCycles = issue.map(estimate(_))))
    }
    best._3
  }

  private def summary(constants: Architecture): String =
    s"issue ${constants.waveIssueCycles.map(_.value)} fetch ${constants.fetchLine.map(_.value)} " +
      s"line ${constants.lineRedirect.map(_.value)} branch ${constants.branchRedirect.map(_.value)} " +
      s"condition ${constants.conditionLatency.map(_.value)} scalar ${constants.scalarAfter.get(Pipe.Fma).map(_.value)}"

  private def report(
      rows: Map[String, Vec[Row]],
      measured: Map[String, Double],
      constants: Architecture
  ): Unit =
    measured.toVector.sortBy(_._1).foreach { (name, cycles) =>
      val value = modelled(constants, rows, name)
      val text  = if value.isNaN then "withheld" else f"$value%.2f"
      println(f"$name%-24s $cycles%7.2f $text%8s")
    }

  private def sensitivity(
      rows: Map[String, Vec[Row]],
      measured: Map[String, Double],
      constants: Architecture
  ): Unit = {
    val changes: Vector[(String, Architecture)] = Vector(
      "fetch line"    -> constants.copy(fetchLine = constants.fetchLine.map(value => estimate(value.value + 32))),
      "line redirect" -> constants.copy(lineRedirect = constants.lineRedirect.map(value => estimate(value.value + 1))),
      "branch redirect" ->
        constants.copy(branchRedirect = constants.branchRedirect.map(value => estimate(value.value + 1))),
      "condition latency" ->
        constants.copy(conditionLatency = constants.conditionLatency.map(value => estimate(value.value + 1))),
      "scalar after" -> constants.copy(scalarAfter =
        Map(Pipe.Fma -> estimate(constants.scalarAfter.get(Pipe.Fma).fold(0)(_.value + 1)))
      )
    )
    changes.foreach { (label, changed) =>
      val moved = measured.keys.toVector.sorted.filter { name =>
        val before = modelled(constants, rows, name)
        val after  = modelled(changed, rows, name)
        !before.isNaN && !after.isNaN && math.abs(after - before) >= 1.0
      }
      println(f"$label%-18s moves ${moved.size}%3d rows: ${moved.take(8).mkString(", ")}")
    }
  }

  def main(args: Array[String]): Unit = {
    val (architecture, rows, measured) = args(0) match {
      case "gfx1103" => (Architecture.gfx1103, HardwareLoopsAmdZ16.gfx1103, HardwareLoopsAmdZ16.gfx1103Cases)
      case "gfx1034" => (Architecture.gfx1034, HardwareLoopsAmdZ16.gfx1034, HardwareLoopsAmdZ16.gfx1034Cases)
      case other     => throw new IllegalArgumentException(other)
    }
    val control = measured.filter((name, _) => name.startsWith("ctl_"))
    val layout  = measured.filter((name, _) => name.startsWith("layout_"))
    val chosen  = descent(architecture, rows, measured)
    println(s"all rows: ${error(rows, measured, chosen)} ${summary(chosen)}")
    report(rows, measured, chosen)
    sensitivity(rows, measured, chosen)
    val controlFit = descent(architecture, rows, control)
    println(s"control fit: ${summary(controlFit)}; layout under it: ${error(rows, layout, controlFit)}")
    val layoutFit = descent(architecture, rows, layout)
    println(s"layout fit: ${summary(layoutFit)}; control under it: ${error(rows, control, layoutFit)}")
  }
}
