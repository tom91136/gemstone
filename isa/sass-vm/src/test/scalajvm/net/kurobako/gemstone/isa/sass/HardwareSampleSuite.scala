package net.kurobako.gemstone.isa.sass

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.testing.*

class HardwareSampleSuite extends Suite {

  private def resource(name: String): Vec[Byte] =
    Option(getClass.getResourceAsStream(s"hardware-sample/$name")).fold(fail(s"missing resource $name"))(stream =>
      try Vec.unsafeWrapArray(stream.readAllBytes())
      finally stream.close()
    )

  private def program(path: String): String = new String(resource(path).toArray, "UTF-8")

  private def table(name: String): Vec[Vec[String]] =
    Vec.from(program(name).linesIterator.toVector)
      .filter(line => line.nonEmpty && !line.startsWith("#"))
      .map(line => Vec.from(line.split('\t')))

  private case class Row(name: String, warps: Int, trips: Int, predicted: Double, measured: Double, body: String)

  private lazy val rows: Vec[Row] = table("sample.tsv").map {
    case Vec(name, warps, trips, predicted, measured, body) =>
      Row(name, warps.toInt, trips.toInt, predicted.toDouble, measured.toDouble, body)
    case other => fail(s"malformed sample row ${other.mkString("\t")}")
  }

  private case class ProbeRow(
      name: String,
      warps: Int,
      blockWarps: Int,
      trips: Int,
      predicted: Double,
      measured: Double
  )

  private def probeRows(name: String): Vec[ProbeRow] = table(name).map {
    case Vec(name, warps, blockWarps, trips, predicted, measured) =>
      ProbeRow(name, warps.toInt, blockWarps.toInt, trips.toInt, predicted.toDouble, measured.toDouble)
    case other => fail(s"malformed probe row ${other.mkString("\t")}")
  }

  private lazy val probes: Vec[ProbeRow] = probeRows("probes.tsv")

  private def rebuilt(path: String, body: String, threads: Int, resident: Option[Int] = None): HardwareSample.Probe =
    HardwareSample.rebuild(program(path), body, threads, resident).fold(reason => fail(s"$path: $reason"), identity)

  private def tolerance(row: (String, Double, Double)): Unit = {
    val (name, predicted, measured) = row
    val error                       = math.abs(predicted - measured) / measured
    assert(error <= 0.25, s"$name: predicted $predicted, measured $measured, ${error * 100}% over 25%")
  }

  test("every sampled loop rebuilds to its committed prediction and is within tolerance of the card") {
    assert(rows.nonEmpty)
    rows.foreach { row =>
      val probe = rebuilt(s"loops/${row.name}.sass", row.body, 32)
      assertEquals(probe.cycles, Some(row.predicted), row.name)
      tolerance((row.name, row.predicted, row.measured))
    }
  }

  test("every barrier and shuffle probe rebuilds to its committed prediction") {
    assert(probes.size == 108)
    probes.foreach { row =>
      val resident = Some(row.warps).filter(_ != row.blockWarps)
      val probe    = rebuilt(s"probes/${row.name}.sass", "", row.blockWarps * 32, resident)
      assertEquals(probe.cycles, Some(row.predicted), row.name)
    }
  }

  test("the one-warp probes are within tolerance of the card") {
    val alone = probes.filter(_.warps == 1)
    assert(alone.size == 71)
    alone.foreach(row => tolerance((row.name, row.predicted, row.measured)))
  }

  test("the multi-warp barrier rows agree once the prediction is scaled to wall time") {
    val multi = probes.filter(row => row.warps == row.blockWarps && row.name.matches("bar(1|2|4|8)_w([2-9]|..)"))
    assert(multi.size == 24)
    multi.foreach(row => tolerance((row.name, wall(row), row.measured)))
    val severalBarriers = multi.filter(row => !row.name.startsWith("bar1_"))
    assert(severalBarriers.size == 18)
    severalBarriers.foreach(row => assertEqualsDouble(wall(row), row.measured, 0.01, row.name))
  }

  test("the barrier rows with several blocks on a multiprocessor are within tolerance of the card") {
    val several = probes.filter(row => row.warps > row.blockWarps && row.name.startsWith("bar"))
    assert(several.size == 7)
    several.foreach(row => tolerance((s"${row.name} x${row.warps / row.blockWarps}", wall(row), row.measured)))
  }

  test("every instruction form probe rebuilds to its committed prediction and is within tolerance of the card") {
    val forms = probeRows("forms.tsv")
    assert(forms.nonEmpty)
    forms.foreach { row =>
      val probe = rebuilt(s"forms/${row.name}.sass", "", row.blockWarps * 32)
      assertEquals(probe.cycles, Some(row.predicted), row.name)
      tolerance((s"${row.name} x${row.warps}", if (row.warps == 1) row.predicted else wall(row), row.measured))
    }
  }

  private def wall(row: ProbeRow): Double = {
    val active = math.min(4, row.warps)
    row.predicted * active * ((row.warps + active - 1) / active)
  }
}
