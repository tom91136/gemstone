package net.kurobako.gemstone.profile

import net.kurobako.gemstone.testing.*
import scala.util.Using

class Sm89ProbeSuite extends Suite {
  private def table(name: String): Vector[Map[String, String]] =
    Using.resource(getClass.getResourceAsStream(s"/net/kurobako/gemstone/profile/$name")) { stream =>
      val lines =
        scala.io.Source.fromInputStream(stream).getLines().filter(line =>
          line.nonEmpty && !line.startsWith("#")
        ).toVector
      val header = lines.head.split('\t').toVector
      lines.tail.map(line => header.zip(line.split('\t').toVector).toMap)
    }

  private val rate = table("sm89-rate.tsv")

  private def rateAt(mode: String, warps: Int): Map[String, String] =
    rate.find(row => row("mode") == mode && row("warps") == warps.toString).fold(fail(s"no $mode at $warps warps")) {
      identity
    }

  private def interval(mode: String, warps: Int): Double =
    rateAt(mode, warps)("blockSpan").toDouble / (warps * rateAt(mode, warps)("ops").toDouble)

  test("no stream claims more than the 128 lanes per SM the guide allows") {
    rate.foreach { row =>
      assert(row("lanesPerSm").toDouble <= 128.0, s"${row("mode")} at ${row("warps")} warps: ${row("lanesPerSm")}")
    }
  }

  test("DMUL and DADD hold the committed 19-cycle FP64 interval at every warp count") {
    Vector(4, 8, 16, 32).foreach { warps =>
      assert(
        interval("dmul", warps) >= 18.0 && interval("dmul", warps) <= 20.0,
        s"dmul at $warps: ${interval("dmul", warps)}"
      )
      assert(
        interval("dadd", warps) >= 18.0 && interval("dadd", warps) <= 20.0,
        s"dadd at $warps: ${interval("dadd", warps)}"
      )
    }
  }

  test("a DFMA stream reaches the documented 2 FP64 lanes per cycle") {
    Vector(4, 8, 16, 32).foreach { warps =>
      assert(
        interval("dfma", warps) >= 15.0 && interval("dfma", warps) <= 17.0,
        s"dfma at $warps: ${interval("dfma", warps)}"
      )
    }
  }

  test("SHF serves more warp-ops per cycle than the FFMA stream") {
    assert(rateAt("shf", 32)("lanesPerSm").toDouble > rateAt("ffma", 32)("lanesPerSm").toDouble)
  }

  test("the hand-written FFMA stream falls short of 128 lanes per SM") {
    assert(rateAt("ffma", 32)("lanesPerSm").toDouble < 128.0)
  }

  test("integer adds do not lower the FFMA stream's time further") {
    val ffma = rateAt("ffma", 32)("blockSpan").toDouble
    val mix  = rateAt("mix_1_1", 32)("blockSpan").toDouble
    assert(math.abs(mix - ffma) <= ffma * 0.1, s"mix $mix against ffma $ffma")
  }

  private val queue = table("sm89-queue.tsv")

  private def stamps(row: Map[String, String], column: String): Vector[Long] =
    row(column).split(' ').filter(_.nonEmpty).map(_.toLong).toVector

  test("both bursts of a queue row run on one SMSP") {
    queue.foreach { row =>
      assert(
        row("warpA").toInt % 4 == row("warpB").toInt % 4,
        s"${row("case")}: warps ${row("warpA")} and ${row("warpB")}"
      )
    }
  }

  test("a short burst gets service while a long one is still running") {
    val longA = queue.find(_("case") == "a8_b2_d0").get
    assert(stamps(longA, "stampsB").last < stamps(longA, "stampsA").last)
    val longB = queue.find(_("case") == "a2_b8_d0").get
    assert(stamps(longB, "stampsA").last < stamps(longB, "stampsB").last)
  }

  test("two equal bursts have equal spans") {
    val row = queue.find(_("case") == "a8_b8_d0").get
    val a   = row("spanA").toDouble
    val b   = row("spanB").toDouble
    assert(math.abs(a - b) <= math.max(a, b) * 0.15, s"spans $a and $b differ by more than 15 percent")
  }

  private val sweep = table("sm89-sweep.tsv")

  private val sweepLoops =
    Vector("chain_ffma", "stream_ffma", "stream_mufu", "stream_dfma", "mixed_ldg", "reduce_tree")

  private def sweepAt(name: String, warps: Int): Double =
    sweep.find(row => row("loop") == name && row("warps") == warps.toString).fold(fail(s"no $name at $warps warps")) {
      row => row("cyclesPerTrip").toDouble
    }

  test("the six re-timed loops are recorded for every warp count") {
    sweepLoops.foreach { name =>
      val rows = sweep.filter(_("loop") == name)
      assert(rows.size == 3, s"$name: ${rows.size} rows")
      val counts = rows.map(_("warps").toInt).sorted
      assert(counts == Vector(1, 4, 16), s"$name: warps $counts")
      rows.foreach { row =>
        assert(row("cyclesPerTrip").toDouble > 0, s"$name at ${row("warps")} warps")
        assert(row("loopTop").startsWith("0x"), s"$name: loop top ${row("loopTop")}")
      }
    }
  }

  test("the FP64 sweep serialises across warps and the FMA chain hides") {
    assert(sweepAt("stream_dfma", 16) >= 5 * sweepAt("stream_dfma", 1))
    assert(sweepAt("chain_ffma", 16) <= 1.25 * sweepAt("chain_ffma", 1))
  }
}
