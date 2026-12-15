package net.kurobako.gemstone.profile

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.vm.*

/** Temporary: coordinate descent for the T548 front-end constants against the real simulator. */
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

  private def error(
      rows: Map[String, Vec[Row]],
      measured: Map[String, Double],
      constants: Architecture
  ): (Int, Double, Double) = {
    var outside = 0
    var total   = 0.0
    var worst   = 0.0
    measured.toVector.sortBy(_._1).foreach { (name, cycles) =>
      val modelled =
        try analysed(constants, rows(name), 1).cyclesPerIteration
        catch { case _: RuntimeException => Double.NaN }
      val relative = if modelled.isNaN then 1.0 else math.abs(modelled - cycles) / cycles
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

  def main(args: Array[String]): Unit = {
    val (architecture, rows, measured) = args(0) match {
      case "gfx1103" => (Architecture.gfx1103, HardwareLoopsAmdZ16.gfx1103, HardwareLoopsAmdZ16.gfx1103Cases)
      case "gfx1034" => (Architecture.gfx1034, HardwareLoopsAmdZ16.gfx1034, HardwareLoopsAmdZ16.gfx1034Cases)
      case other     => throw new IllegalArgumentException(other)
    }
    var best                                    = (Int.MaxValue, Double.MaxValue, Architecture.gfx1030)
    def consider(constants: Architecture): Unit = {
      val score = error(rows, measured, constants)
      if score._1 < best._1 || (score._1 == best._1 && score._2 < best._2) then best = (score._1, score._2, constants)
    }
    for {
      fetch     <- Vector(Some(64), Some(32), None)
      branch    <- 4 to 30 by 2
      condition <- Vector(0, 4, 8, 12, 16)
      scalar    <- Vector(0, 2, 4, 6)
    }
      consider(withConstants(architecture, fetch, branch / 2, branch, condition, scalar))
    for (_ <- 1 to 4) {
      val c = best._3
      for (branch <- 4 to 31) consider(c.copy(branchRedirect = Some(estimate(branch))))
      for (line <- 0 to 31) consider(c.copy(lineRedirect = Some(estimate(line))))
      for (condition <- 0 to 21) consider(c.copy(conditionLatency = Some(estimate(condition))))
      for (scalar <- 0 to 7) consider(c.copy(scalarAfter = Map(Pipe.Fma -> estimate(scalar))))
      for (fetch <- Vector(Some(64), Some(32), None)) consider(c.copy(fetchLine = fetch.map(estimate(_))))
      for (issue <- Vector(None, Some(2), Some(4))) consider(c.copy(waveIssueCycles = issue.map(estimate(_))))
    }
    val chosen = best._3
    println(
      s"best outside ${best._1} mean ${best._2} issue ${chosen.waveIssueCycles.map(_.value)} fetch ${chosen.fetchLine.map(_.value)} line ${chosen.lineRedirect.map(_.value)} " +
        s"branch ${chosen.branchRedirect.map(_.value)} condition ${chosen.conditionLatency.map(_.value)} scalar ${chosen.scalarAfter.get(Pipe.Fma).map(_.value)}"
    )
    measured.toVector.sortBy(_._1).foreach { (name, cycles) =>
      val modelled =
        try f"${analysed(chosen, rows(name), 1).cyclesPerIteration}%.2f"
        catch { case _: RuntimeException => "withheld" }
      println(f"$name%-24s $cycles%7.2f $modelled%8s")
    }
  }
}
