package net.kurobako.gemstone.profile

import net.kurobako.gemstone.testing.*
import scala.util.Using

/** The sm_89 probe rows of `sm89-rate.tsv`, `sm89-queue.tsv` and `sm89-sweep.tsv`, read back so the committed numbers
  * stay tied to the physical claims they support. The probe sources and kept binaries are in `/var/tmp/gs/t503/probe`.
  */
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

  private def rateAt(mode: String, warps: Int): Double =
    rate.find(row => row("mode") == mode && row("warps") == warps.toString).fold(fail(s"no $mode at $warps warps")) {
      row => row("cycles").toDouble
    }

  test("one warp reaches the documented 128-lane FMA rate") {
    val ffma = rateAt("ffma_acc", 1)
    assert(ffma <= 128.0 / 0.75, s"128 FFMA took $ffma cycles, under 0.75 warp-ops per cycle")
  }

  test("one warp per partition does not slow the FMA pipe") {
    val one  = rateAt("ffma_acc", 1)
    val four = rateAt("ffma_acc", 4)
    assert(four <= one * 1.25, s"4 warps took $four cycles against $one for 1 warp")
  }

  test("integer add reaches the FMA rate but SHF is a half-rate unit") {
    val ffma = rateAt("ffma_acc", 1)
    val iadd = rateAt("iadd3_acc", 1)
    val shf  = rateAt("shf_l", 1)
    assert(iadd <= ffma * 1.25, s"IADD3 took $iadd cycles against $ffma FFMA cycles")
    assert(shf >= ffma * 1.5, s"SHF took $shf cycles against $ffma FFMA cycles, not half rate")
    assert(rateAt("shf_same", 1) >= shf, "a shared shift operand was faster than distinct ones")
  }

  test("predication is not faster than a plain FMA") {
    assert(rateAt("pred_ffma", 1) >= rateAt("ffma_acc", 1))
  }

  test("a constant-bank addend costs the same as a register one") {
    val plain = rateAt("ffma_acc", 1)
    val bank  = rateAt("ffma_cb", 1)
    assert(math.abs(bank - plain) <= plain * 0.1, s"constant bank $bank against register $plain")
  }

  test("the FP64 pipe settles at the committed 19-cycle interval") {
    val saturated = rateAt("dmul", 32) / (32.0 * 128.0)
    assert(saturated >= 19.0 && saturated <= 20.5, s"$saturated cycles per warp-DMUL")
    assert(rateAt("dmul", 1) / 128.0 >= 19.0, "a lone warp ran faster than the pipe interval")
  }

  test("integer adds are not free beside FMAs") {
    assert(rateAt("mix_ffma_iadd_1_3", 1) >= 2 * rateAt("ffma_acc", 1))
  }

  private val queue = table("sm89-queue.tsv")

  private def queueAt(name: String): Map[String, String] =
    queue.find(row => row("case") == name).fold(fail(s"no queue row $name"))(identity)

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

  test("a short burst is served before a long one ends, whichever warp runs it") {
    val longA = queueAt("a8_b2_d0")
    assert(stamps(longA, "stampsB").last < stamps(longA, "stampsA").last, "the 2-op warp ended after the 8-op warp")
    assert(
      stamps(longA, "stampsB").last <= 20,
      s"the 2-op warp's last op waited until ${stamps(longA, "stampsB").last}"
    )
    val longB = queueAt("a2_b8_d0")
    assert(stamps(longB, "stampsA").last < stamps(longB, "stampsB").last, "the 2-op warp ended after the 8-op warp")
  }

  test("two equal bursts share the pipe evenly") {
    val row = queueAt("a8_b8_d0")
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
      val rows = sweep.filter(_.apply("loop") == name)
      assert(rows.size == 3, s"$name: ${rows.size} rows")
      val vector = rows.map(_.apply("warps").toInt).sorted
      assert(vector == Vector(1, 4, 16), s"$name: warps $vector")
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
