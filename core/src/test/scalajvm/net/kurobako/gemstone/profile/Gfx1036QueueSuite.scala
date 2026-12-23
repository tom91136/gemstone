package net.kurobako.gemstone.profile

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.profile.PipelineSimulator.*
import net.kurobako.gemstone.testing.*
import scala.util.Using

/** The gfx1036 shared pipe queue across waves: per-wave timings of three warps on one SIMD, and the pipeline
  * simulator's prediction for three warps on one scheduler partition.
  *
  * One SIMD is one scheduler, so the model's `Placement(Vec(3, 0, 0, 0))` is the same three waves on one scheduler. A
  * spread placement models the same waves on every partition, and each partition serves its oldest ready wave, so
  * `Placement(Vec(3, 3, 3, 3))` must give the same per-wave gaps as the one-partition placement.
  */
class Gfx1036QueueSuite extends Suite {
  private case class Row(kind: String, delay: Int, window: Int, simd: Int, waveid: Int, ops: Long, end: Long)

  private val rows: Vec[Row] = Using.resource(
    getClass.getResourceAsStream("/net/kurobako/gemstone/profile/gfx1036-queue.tsv")
  ) { stream =>
    val lines = scala.io.Source
      .fromInputStream(stream)
      .getLines()
      .filter(line => line.nonEmpty && !line.startsWith("#"))
      .toVector
    val header = lines.head.split('\t').toVector
    Vec.from(lines.tail.map { line =>
      val cells = header.zip(line.split('\t').toVector).toMap
      Row(
        cells("kind"),
        cells("delay").toInt,
        cells("window").toInt,
        cells("simd").toInt,
        cells("waveid").toInt,
        cells("ops").toLong,
        cells("end").toLong
      )
    })
  }

  private def waves(kind: String, delay: Int): Map[Int, Map[Int, Row]] =
    rows
      .filter(row => row.kind == kind && row.delay == delay)
      .groupBy(_.simd)
      .view
      .mapValues(_.map(row => row.waveid -> row).toMap)
      .toMap

  private def median(values: Seq[Long]): Double = {
    val sorted = values.sorted
    if (sorted.size % 2 == 1) sorted(sorted.size / 2).toDouble
    else (sorted(sorted.size / 2 - 1) + sorted(sorted.size / 2)) / 2.0
  }

  test("three warps arriving together are served oldest first") {
    val simds = waves("order", 0)
    assertEquals(simds.keySet, Set(0, 1, 2, 3))
    simds.foreach { (simd, warps) =>
      assert(
        warps(0).end < warps(1).end && warps(1).end < warps(2).end,
        s"simd $simd: ${warps.toSeq.sortBy(_._1).map((id, row) => s"w$id ${row.end}").mkString(", ")}"
      )
    }
  }

  test("a late-arriving wave is served after the older ones until the stagger passes their burst") {
    val near = waves("order", 8)
    near.foreach { (simd, warps) =>
      assert(
        warps(0).end < warps(1).end && warps(1).end < warps(2).end,
        s"simd $simd at delay 8: ${warps.toSeq.sortBy(_._1).map((id, row) => s"w$id ${row.end}").mkString(", ")}"
      )
    }
    val far = waves("order", 16)
    far.foreach { (simd, warps) =>
      assert(
        warps(2).end < warps(1).end && warps(1).end < warps(0).end,
        s"simd $simd at delay 16: ${warps.toSeq.sortBy(_._1).map((id, row) => s"w$id ${row.end}").mkString(", ")}"
      )
    }
  }

  test("round robin is refuted: the oldest wave takes most of the pipe") {
    Vec(0, 8, 16).foreach { delay =>
      waves("share", delay).foreach { (simd, warps) =>
        val ops = warps.view.mapValues(_.ops).toMap
        assert(
          ops(0) > ops(1) && ops(1) > ops(2),
          s"delay $delay simd $simd: shares ${ops.toSeq.sortBy(_._1).mkString(", ")}"
        )
        assert(
          ops(0) >= 3 * ops(2),
          s"delay $delay simd $simd: the oldest ${ops(0)} against the youngest ${ops(2)} is not a clear skew"
        )
      }
    }
  }

  test("the model matches the measured completion gaps of three warps on one partition") {
    val measured = waves("order", 0)
    val gaps     = Vec(1, 2).map { waveid =>
      median(measured.values.map(warps => warps(waveid).end - warps(0).end).toSeq)
    }
    val documented = Architecture.Source.Documented("gfx1036 queue probe")
    val body       = Vec.fill(32)(
      Op(Some(Pipe.Fp64), 32, Vec.empty, Vec.empty, Architecture.Sourced(40, documented), 1)
    )
    val block = PipelineSimulator.simulate(
      Architecture.gfx1036,
      Some(Occupancy(1, 3, 48, Map.empty)),
      Stream.once(body),
      Some(Placement(Vec(3, 0, 0, 0)))
    )
    val last      = block.entries.groupBy(_.warp).view.mapValues(_.map(_.issue).max).toMap
    val predicted = Vec(1, 2).map(waveid => (last(waveid) - last(0)).toDouble)
    gaps.zip(predicted).zipWithIndex.foreach { case ((seen, model), at) =>
      assert(
        math.abs(model - seen) <= seen * 0.25,
        s"wave ${at + 1}: model $model against measured $seen"
      )
    }
  }

  test("the model matches the measured gaps of three waves on each of four partitions") {
    val measured = waves("order", 0)
    val gaps     = Vec(1, 2).map { waveid =>
      median(measured.values.map(warps => warps(waveid).end - warps(0).end).toSeq)
    }
    val documented = Architecture.Source.Documented("gfx1036 queue probe")
    val body       = Vec.fill(32)(
      Op(Some(Pipe.Fp64), 32, Vec.empty, Vec.empty, Architecture.Sourced(40, documented), 1)
    )
    val block = PipelineSimulator.simulate(
      Architecture.gfx1036,
      Some(Occupancy(1, 12, 48, Map.empty)),
      Stream.once(body),
      Some(Placement(Vec(3, 3, 3, 3)))
    )
    val last      = block.entries.groupBy(_.warp).view.mapValues(_.map(_.issue).max).toMap
    val predicted = Vec(1, 2).map(waveid => (last(waveid) - last(0)).toDouble)
    gaps.zip(predicted).zipWithIndex.foreach { case ((seen, model), at) =>
      assert(
        math.abs(model - seen) <= seen * 0.25,
        s"wave ${at + 1}: model $model against measured $seen"
      )
    }
  }
}
