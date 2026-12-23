package net.kurobako.gemstone.profile

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.string.*

/** A [[TimingReplay]] as JSON lines and as a text summary. The JSON schema is versioned by `schema`: one `timing` line
  * for the launch, one `instruction` line for each static instruction that issued, ranked the way a sampling profiler
  * ranks them, by the cycles each spent stalled, and one `region` line for each pair of probe points that occurred.
  *
  * The `timing` line has `record`, `schema`, `cycles`, `issueCycles`, `issueDensity` (issues per cycle), `stalls` (a
  * reason to cycles object) and `source` (the `kind` and `detail` of the weakest architecture value the model used). It
  * adds `async` (`transfers`, `bytes`, `cycles`, `overlap`, `overlapRate`, `concurrency`, `buffers`) when a transfer
  * ran, `waits` (`count`, `blockedCycles`, `timeouts`) when a unit waited, and `truncated` when the replay hit its
  * cycle limit. Each `instruction` line has `record`, `index`, `issues`, `held`, `stalls`, `kernel` and `text`, plus
  * `function` and `address` where the stream has them. Each `region` line has `record`, `from`, `to` (`end` for the
  * region after the last probe), `occurrences`, `cycles`, `issues` and `stalls`. A `probe` line reports a point a
  * stronger one shadowed (`name`, `instruction`, `by`) or a probe set that could not be used (`error`).
  */
object TimingReport {

  val Schema: Int = 3

  private def stallName(stall: TimingReplay.Stall): String = stall.toString.toLowerCaseRoot

  private def stalls(value: Map[TimingReplay.Stall, Long]): ujson.Obj =
    ujson.Obj.from(value.toVector.sortBy((stall, _) => stall.ordinal).map((stall, cycles) =>
      stallName(stall) -> ujson.Num(cycles)
    ))

  def jsonLines(result: TimingReplay.Result): Vec[String] = {
    val counters = result.counters
    val launch   = ujson.Obj(
      "record"       -> "timing",
      "schema"       -> Schema,
      "cycles"       -> counters.cycles.toDouble,
      "issueCycles"  -> counters.issueCycles.toDouble,
      "issueDensity" -> counters.issueDensity,
      "stalls"       -> stalls(counters.stalls),
      "source"       -> ujson.Obj("kind" -> result.source.kind, "detail" -> result.source.detail)
    )
    if (counters.asyncCycles > 0L) {
      launch("async") = ujson.Obj(
        "transfers"   -> counters.transfers.toDouble,
        "bytes"       -> counters.transferBytes.toDouble,
        "cycles"      -> counters.asyncCycles.toDouble,
        "overlap"     -> counters.overlapCycles.toDouble,
        "overlapRate" -> counters.overlap,
        "concurrency" -> counters.concurrency,
        "buffers"     -> counters.buffers
      )
    }
    if (counters.waits > 0L)
      launch("waits") = ujson.Obj(
        "count"         -> counters.waits.toDouble,
        "blockedCycles" -> counters.waitCycles.toDouble,
        "timeouts"      -> counters.timeouts.toDouble
      )
    if (counters.truncated) launch("truncated") = true
    val instructions = result.instructions.zipWithIndex.collect {
      case (value, index) if value.issues > 0L =>
        val line = ujson.Obj(
          "record" -> "instruction",
          "index"  -> index,
          "issues" -> value.issues.toDouble,
          "held"   -> value.held.toDouble,
          "stalls" -> stalls(value.stalls),
          "kernel" -> value.instruction.kernel.raw,
          "text"   -> value.instruction.text
        )
        value.instruction.function.foreach(name => line("function") = name.raw)
        value.instruction.address.foreach(address => line("address") = ujson.Str(address.raw.toString))
        line
    }
    val probeLines =
      result.probeError.map(error => ujson.Obj("record" -> "probe", "error" -> error)).toVector ++
        result.shadowed.map { (dropped, winner) =>
          ujson.Obj(
            "record"      -> "probe",
            "name"        -> dropped.name.raw,
            "instruction" -> dropped.instruction.toDouble,
            "by"          -> winner.name.raw
          )
        }
    val regions = result.regions.map { region =>
      ujson.Obj(
        "record"      -> "region",
        "from"        -> region.from.raw,
        "to"          -> region.to.fold("end")(_.raw),
        "occurrences" -> region.occurrences.toDouble,
        "cycles"      -> region.cycles.toDouble,
        "issues"      -> region.issues.toDouble,
        "stalls"      -> stalls(region.stalls)
      )
    }
    (launch +: (instructions ++ Vec.from(probeLines) ++ regions)).map(ujson.write(_))
  }

  /** A short text summary: the timeline's length and density, the asynchronous overlap, the ranked stall reasons, and
    * the `top` instructions that held the most cycles.
    */
  def summary(result: TimingReplay.Result, top: Int): String = {
    val counters = result.counters
    val lines    = Vec.newBuilder[String]
    lines += s"architecture ${result.source.kind}"
    lines += f"timing: ${counters.cycles}%d cycles, issue density ${counters.issueDensity * 100.0}%.1f%%, source " +
      s"[${result.source.kind}]"
    if (counters.asyncCycles > 0L)
      lines += f"async: ${counters.transfers}%d transfers, ${counters.transferBytes}%d bytes, overlap " +
        f"${counters.overlap * 100.0}%.1f%% of ${counters.asyncCycles}%d async cycles, at most " +
        s"${counters.concurrency} in flight over ${counters.buffers} buffers"
    if (counters.waits > 0L) {
      val timedOut = if (counters.timeouts > 0L) s", ${counters.timeouts} timed out" else ""
      lines += f"waits: ${counters.waits}%d, ${counters.waitCycles}%d cycles blocked$timedOut"
    }
    if (counters.truncated) lines += "truncated: the replay hit its cycle limit"
    counters.ranked.foreach((stall, cycles) => lines += f"stall ${stallName(stall)}: $cycles%d cycles")
    def probeAt(index: Int): String =
      result.instructions.lift(index).fold(s"instruction $index")(value => ProfileStream.located(value.instruction))
    result.probeError.foreach(error => lines += s"probes: $error; no regions were reported")
    result.shadowed.foreach { (dropped, winner) =>
      lines += s"probe ${dropped.name.raw} shadowed by ${winner.name.raw} at ${probeAt(dropped.instruction)}"
    }
    result.regions.sortBy(region => -region.cycles).foreach { region =>
      val to      = region.to.fold("end")(_.raw)
      val once    = if (region.occurrences == 1L) "occurrence" else "occurrences"
      val reasons =
        region.stalls.toVector.sortBy((stall, _) => stall.ordinal).map((stall, cycles) =>
          s"${stallName(stall)} $cycles"
        )
      val held = if (reasons.isEmpty) "" else reasons.mkString(", ")
      lines += f"region ${region.from.raw} -> $to: ${region.occurrences}%d $once, ${region.cycles}%d cycles, " +
        f"${region.issues}%d issues ($held)"
    }
    val held = result.ranked
    if (held.nonEmpty) lines += "top instructions by held cycles:"
    held.take(top).foreach { value =>
      val reasons =
        value.stalls.toVector.sortBy((stall, _) => stall.ordinal).map((stall, cycles) => s"${stallName(stall)} $cycles")
      lines += f"  ${value.held}%d held over ${value.issues}%d issues (${reasons.mkString(", ")}) at " +
        ProfileStream.located(value.instruction)
    }
    lines.result().mkString("\n")
  }
}
