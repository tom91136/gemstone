package net.kurobako.gemstone.profile

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.testing.*
import scala.util.Using

class Sm89ProbeSuite extends Suite {
  private def table(name: String): Vec[Map[String, String]] =
    Using.resource(getClass.getResourceAsStream(s"/net/kurobako/gemstone/profile/$name")) { stream =>
      val lines =
        scala.io.Source.fromInputStream(stream).getLines().filter(line =>
          line.nonEmpty && !line.startsWith("#")
        ).toVector
      val header = lines.head.split('\t').toVector
      Vec.from(lines.tail.map(line => header.zip(line.split('\t').toVector).toMap))
    }

  private val rate = table("sm89-rate.tsv")

  private def rateAt(mode: String, warps: Int): Map[String, String] =
    rate.find(row => row("mode") == mode && row("warps") == warps.toString).fold(fail(s"no $mode at $warps warps")) {
      identity
    }

  private def interval(mode: String, warps: Int): Double =
    rateAt(mode, warps)("blockSpan").toDouble / (warps * rateAt(mode, warps)("ops").toDouble)

  private def partitionInterval(mode: String, warps: Int): Double = 4 * interval(mode, warps)

  test("DMUL and DADD hold the committed 19-cycle FP64 interval at every warp count") {
    Vec(4, 8, 16, 32).foreach { warps =>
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
    Vec(4, 8, 16, 32).foreach { warps =>
      assert(
        interval("dfma", warps) >= 15.0 && interval("dfma", warps) <= 17.0,
        s"dfma at $warps: ${interval("dfma", warps)}"
      )
    }
  }

  test("an even accumulator costs a cycle more than an odd one") {
    assert(partitionInterval("ffma_even", 32) > partitionInterval("ffma", 32))
    assert(partitionInterval("ffma", 32) > partitionInterval("ffma_odd", 32))
  }

  test("pairing the fixed operand's parity with the accumulator reaches the full FADD rate") {
    assert(partitionInterval("fadd_cross", 32) < partitionInterval("fadd", 32))
  }

  test("a constant-bank operand removes one register read") {
    assert(partitionInterval("ffma_cb", 32) < partitionInterval("ffma", 32))
  }

  test("IADD3 and SHF keep a two-cycle floor whatever the banks") {
    assert(partitionInterval("iadd3_cross", 32) >= 2.0)
    assert(partitionInterval("shf_cross", 32) >= 2.0)
  }

  test("two banks predict the single-destination rows") {
    def near(mode: String, expected: Double): Unit = {
      val got = partitionInterval(mode, 32)
      assert(math.abs(got - expected) <= expected * 0.1, s"$mode: $got against $expected")
    }
    near("sd_m2_even", 3.0)
    near("sd_m2_odd", 3.0)
    near("sd_m2_mix", 2.0)
    near("sd_same3", 1.0)
    val a = partitionInterval("sd_perm_a", 32)
    val b = partitionInterval("sd_perm_b", 32)
    assert(math.abs(a - b) <= a * 0.05, s"slot permutations differ: $a against $b")
  }

  test("each reused source saves a bank read, down to one cycle an op") {
    for {
      parity <- Vec("even", "odd")
      flags  <- 0 to 7
    } {
      val expected = math.max(1, 3 - Integer.bitCount(flags)).toDouble
      val got      = partitionInterval(s"sd_reuse_${parity}_$flags", 32)
      assert(math.abs(got - expected) <= expected * 0.1, s"$parity flags $flags: $got against $expected")
    }
  }

  test("four and eight banks do not fit the single-destination rows") {
    assert(partitionInterval("sd_m8_012", 32) > 1.5, "the mixed mod-8 triple took the one-bank time")
  }

  private val queue = table("sm89-queue.tsv")

  private def stamps(row: Map[String, String], column: String): Vec[Long] =
    Vec.from(row(column).split(' ').filter(_.nonEmpty).map(_.toLong))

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

  private def sweepAt(name: String, warps: Int): Double =
    sweep.find(row => row("loop") == name && row("warps") == warps.toString).fold(fail(s"no $name at $warps warps")) {
      row => row("cyclesPerTrip").toDouble
    }

  test("the FP64 sweep serialises across warps and the FMA chain hides") {
    assert(sweepAt("stream_dfma", 16) >= 5 * sweepAt("stream_dfma", 1))
    assert(sweepAt("chain_ffma", 16) <= 1.25 * sweepAt("chain_ffma", 1))
  }
}
