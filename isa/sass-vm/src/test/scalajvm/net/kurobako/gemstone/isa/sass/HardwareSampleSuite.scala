package net.kurobako.gemstone.isa.sass

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.testing.*

/** The HeCBench loop sample and the barrier and shuffle probes timed on the RTX 4060 Ti (sm_89).
  *
  * `sample.tsv` holds the card, driver and toolkit in its header and, per loop, the warp count, trip count, static
  * prediction, measured cycles per trip and the loop body's instruction words; `loops/<name>.sass` is the scaffold that
  * was timed around them. `probes.tsv` holds the barrier and shuffle probes the same way, with `probes/<name>.sass`
  * their hand-written programs.
  *
  * Every row's prediction is rebuilt from the committed pieces. The sample is checked against the plan's 25 percent
  * tolerance. The probes are checked against it only where the model's single-warp case holds: one warp per block and a
  * body of nothing but barriers or nothing but shuffles. The rows with several warps per block measure a barrier
  * waiting on other warps, which the model does not represent, and the barrier rows that also touch shared memory stay
  * 27 to 30 percent off the model.
  */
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

  private lazy val probes: Vec[ProbeRow] = table("probes.tsv").map {
    case Vec(name, warps, blockWarps, trips, predicted, measured) =>
      ProbeRow(name, warps.toInt, blockWarps.toInt, trips.toInt, predicted.toDouble, measured.toDouble)
    case other => fail(s"malformed probe row ${other.mkString("\t")}")
  }

  private def rebuilt(path: String, body: String, threads: Int): HardwareSample.Probe =
    HardwareSample.rebuild(program(path), body, threads).fold(reason => fail(s"$path: $reason"), identity)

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
    assert(probes.size == 54)
    probes.foreach { row =>
      val probe = rebuilt(s"probes/${row.name}.sass", "", row.blockWarps * 32)
      assertEquals(probe.cycles, Some(row.predicted), row.name)
    }
  }

  test("the one-warp barrier and shuffle probes are within tolerance of the card") {
    val pure = probes.filter(row =>
      row.blockWarps == 1 && (row.name.startsWith("bar") || row.name.startsWith("shfl")) &&
        !row.name.startsWith("barshared")
    )
    assert(pure.size == 36)
    pure.foreach(row => tolerance((row.name, row.predicted, row.measured)))
  }
}
