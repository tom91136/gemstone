package net.kurobako.gemstone.profile

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.testing.*

class Gfx803ProbeSuite extends Suite {
  import Architecture.*

  private def probeRows: Map[String, Double] = {
    val stream = Option(getClass.getResourceAsStream("gfx803-probe.tsv"))
      .getOrElse(fail("missing gfx803-probe.tsv"))
    val text =
      try scala.io.Source.fromInputStream(stream).mkString
      finally stream.close()
    text
      .split('\n')
      .toSeq
      .map(_.trim)
      .filter(line => line.nonEmpty && !line.startsWith("#"))
      .map { line =>
        line.split('\t').toList.filter(_.nonEmpty) match {
          case name :: value :: _ => name -> value.toDouble
          case _                  => fail(s"bad probe row: $line")
        }
      }
      .toMap
  }

  private def row(rows: Map[String, Double], name: String): Double =
    rows.getOrElse(name, fail(s"no probe row $name"))

  test("gfx803 load tiers are the RX 550 probe") {
    val gfx     = Architecture.gfx803
    val rows    = probeRows
    val latency = gfx.latency
    assertEqualsDouble(latency.shared.value, row(rows, "latency.shared"), 0.01)
    assertEqualsDouble(latency.l1.fold(0.0)(_.value), row(rows, "latency.l1"), 0.01)
    assertEqualsDouble(latency.l2.fold(0.0)(_.value), row(rows, "latency.l2"), 0.01)
    assertEqualsDouble(latency.dram.value, row(rows, "latency.dram"), 0.01)
    assertEqualsDouble(latency.scalar.fold(0.0)(_.value), row(rows, "latency.scalar"), 0.01)
    Vec(latency.shared, latency.dram, latency.l1.get, latency.l2.get, latency.scalar.get).foreach(r =>
      assertEquals(r.source.kind, "probed")
    )
    assert(latency.dram.source.detail.contains("RX 550"), latency.dram.source.detail)
    assert(latency.shared.source.detail.startsWith("probe.cl"), latency.shared.source.detail)
  }

  test("gfx803 charges the multiply-add pipe the v_mad chain and records the quarter-rate v_fma") {
    val gfx  = Architecture.gfx803
    val rows = probeRows
    val mad  = row(rows, "chain.mad")
    val fma  = row(rows, "chain.fma")
    assertEqualsDouble(gfx.pipeLatency(Pipe.Fma).value.toDouble, mad, 0.5)
    assert(fma >= mad * 2.5, s"v_fma_f32 $fma against v_mad_f32 $mad is not the quarter rate")
    assertEqualsDouble(gfx.pipeLatency(Pipe.Fp64).value.toDouble, row(rows, "chain.fp64"), 0.5)
    assertEqualsDouble(gfx.pipeLatency(Pipe.Mufu).value.toDouble, row(rows, "chain.mufu"), 0.5)
    assert(gfx.pipeLatency.values.forall(_.source.kind == "probed"))
    assert(gfx.pipeLatency.values.forall(_.source.detail.contains("RX 550")))
  }

  test("gfx803 pipe rates are the RX 550 rate probe") {
    val gfx  = Architecture.gfx803
    val rows = probeRows
    assertEqualsDouble(gfx.throughput.fma.value, row(rows, "rate.mad"), 0.01)
    assertEqualsDouble(gfx.throughput.alu.value, row(rows, "rate.alu"), 0.01)
    assertEqualsDouble(gfx.throughput.mufu.value, row(rows, "rate.mufu"), 0.01)
    assert(row(rows, "rate.fma") * 2.5 <= row(rows, "rate.mad"), "the v_fma_f32 rate is not the quarter rate")
    Vec(gfx.throughput.fma, gfx.throughput.alu, gfx.throughput.mufu).foreach(r =>
      assertEquals(r.source.kind, "probed")
    )
  }

  test("gfx803 keeps the unprobed rows of its family") {
    val gfx = Architecture.gfx803
    assertEquals(gfx.throughput.fp64.source.kind, "estimate")
    assertEquals(gfx.throughput.loadStore.source.kind, "estimate")
    assertEquals(gfx.throughput.issues.source.kind, "estimate")
    assertEquals(gfx.throughput.shared.source.kind, "estimate")
    assertEquals(gfx.throughput.tensor.source.kind, "documented")
    assertEquals(gfx.shared.count.source.kind, "documented")
  }
}
