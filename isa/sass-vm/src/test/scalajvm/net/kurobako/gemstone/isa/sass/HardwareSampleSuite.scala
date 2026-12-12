package net.kurobako.gemstone.isa.sass

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.testing.*

/** The HeCBench loop sample timed on the RTX 4060 Ti (sm_89). `sample.tsv` holds the card, driver and toolkit in its
  * header and, per loop, the warp count, trip count, static prediction, measured cycles per trip and the loop body's
  * instruction words; `loops/<name>.sass` is the scaffold that was timed around them, so the prediction can be
  * recomputed from the committed pieces.
  *
  * The 35 percent bound is the sample's, not the plan's starting 25: the three loops over 25 (SHFL and shared-memory
  * bodies) are recorded as the sample's finding rather than dropped.
  */
class HardwareSampleSuite extends Suite {

  private def resource(name: String): Vec[Byte] =
    Option(getClass.getResourceAsStream(s"hardware-sample/$name")).fold(fail(s"missing resource $name"))(stream =>
      try Vec.unsafeWrapArray(stream.readAllBytes())
      finally stream.close()
    )

  private case class Row(name: String, warps: Int, trips: Int, predicted: Double, measured: Double, body: String)

  private lazy val rows: Vec[Row] =
    Vec.from(new String(resource("sample.tsv").toArray, "UTF-8").linesIterator.toVector)
      .filter(line => line.nonEmpty && !line.startsWith("#"))
      .map { line =>
        line.split('\t') match {
          case Array(name, warps, trips, predicted, measured, body) =>
            Row(name, warps.toInt, trips.toInt, predicted.toDouble, measured.toDouble, body)
          case other => fail(s"malformed sample row ${other.mkString("\t")}")
        }
      }

  private def program(name: String): String = new String(resource(s"loops/$name.sass").toArray, "UTF-8")

  test("every sampled loop rebuilds to its committed prediction and is within tolerance of the card") {
    val tolerance = 0.35
    assert(rows.nonEmpty)
    rows.foreach { row =>
      val probe =
        HardwareSample.rebuild(program(row.name), row.body).fold(reason => fail(s"${row.name}: $reason"), identity)
      assertEquals(probe.cycles, Some(row.predicted), row.name)
      val error = math.abs(row.predicted - row.measured) / row.measured
      assert(
        error <= tolerance,
        s"${row.name}: predicted ${row.predicted}, measured ${row.measured}, ${error * 100}% over the $tolerance tolerance"
      )
    }
  }
}
