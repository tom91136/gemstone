package net.kurobako.gemstone.profile

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.testing.Suite

class PipelineSimulatorSettleSuite extends Suite {

  private val source = Architecture.Source.Estimate("a settle test")

  private def serial(size: Int, registers: Int, latency: Int): PipelineSimulator.Stream = {
    val ops = Vec.tabulate(size) { at =>
      PipelineSimulator.Op(
        pipe = Some(Pipe.values(at % Pipe.values.length)),
        lanes = 32,
        reads = Vec(s"r${(at + registers - 1) % registers}"),
        writes = Vec(s"r${at % registers}"),
        latency = Architecture.Sourced(latency, source),
        issue = if (at % 7 == 0) 2 else 1
      )
    }
    PipelineSimulator.Stream.repeat(ops)
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def random(size: Int, registers: Int, maxLatency: Int, seed: Long): PipelineSimulator.Stream = {
    var state                 = seed
    def next(bound: Int): Int = {
      state = state * 6364136223846793005L + 1442695040888963407L
      (state >>> 33).toInt.abs % bound
    }
    val ops = Vec.tabulate(size) { _ =>
      PipelineSimulator.Op(
        pipe = Some(Pipe.values(next(Pipe.values.length))),
        lanes = 32,
        reads = Vec.fill(2)(s"r${next(registers)}").distinct,
        writes = Vec(s"r${next(registers)}"),
        latency = Architecture.Sourced(1 + next(maxLatency), source),
        issue = if (next(5) == 0) 2 else 1
      )
    }
    PipelineSimulator.Stream.repeat(ops)
  }

  private case class Case(label: String, stream: PipelineSimulator.Stream, warps: Int, limit: Long)

  private val cases: Vec[Case] = Vec(
    Case("serial-64-4-16", serial(64, 64, 16), 4, 200000L),
    Case("serial-128-8-32", serial(128, 128, 32), 8, 200000L),
    Case("serial-256-8-64", serial(256, 256, 64), 8, 200000L),
    Case("random-512-8-128-short", random(512, 128, 128, 1L), 8, 10000L),
    Case("random-512-8-128-walk", random(512, 128, 128, 1L), 8, 20000L),
    Case("random-512-8-128-long", random(512, 128, 128, 1L), 8, 30000L),
    Case("random-128-16-32", random(128, 64, 32, 1L), 16, 200000L),
    Case("random-96-1-8", random(96, 32, 8, 7L), 1, 200000L),
    Case("serial-32-8-4", serial(32, 16, 4), 8, 50000L),
    Case("random-32-2-4-bound", random(32, 8, 4, 3L), 2, 50000L)
  )

  private def number(value: Double): String =
    if (value.isNaN) "NaN"
    else if (value == 0.0) "0"
    else java.lang.Long.toHexString(java.lang.Double.doubleToRawLongBits(value))

  private def render(block: PipelineSimulator.Block): String =
    s"cycles=${number(block.cyclesPerIteration)}|binding=${block.binding}|" +
      s"noise=${number(block.noise)}|entries=${block.entries.size}|steady=${block.steady}|" +
      s"pressure=${block.pressure.map((binding, value) => s"$binding=${number(value)}").mkString(";")}|" +
      s"source=${block.source}"

  private def line(one: Case): String = {
    val Case(label, stream, warps, limit) = one
    val placement                         = PipelineSimulator.Placement(Vec(warps, warps, warps, warps))
    val block = PipelineSimulator.simulate(Architecture.sm89, None, stream, Some(placement), limit)
    s"$label|${render(block)}"
  }

  private val golden = Vec(
    "serial-64-4-16|cycles=406ee00000000000|binding=Arithmetic(Fp64)|noise=407c800000000000|entries=270|steady=true|pressure=Issue=3fb0953f39010954;Arithmetic(Fma)=3f8af286bca1af28;Arithmetic(Alu)=3f9af286bca1af28;Arithmetic(Mufu)=3fbaf286bca1af28;Arithmetic(Fp64)=3ff0000000000000;Arithmetic(Tensor)=3f88dfded5818dfe|source=Estimate(a settle test)",
    "serial-128-8-32|cycles=407db00000000000|binding=Arithmetic(Fp64)|noise=408c800000000000|entries=1058|steady=true|pressure=Issue=3fb13f0e8d344724;Arithmetic(Fma)=3f8c0677a574f39b;Arithmetic(Alu)=3f9c0677a574f39b;Arithmetic(Mufu)=3fbc0677a574f39b;Arithmetic(Fp64)=3ff0000000000000;Arithmetic(Tensor)=3f8af286bca1af28|source=Estimate(a settle test)",
    "serial-256-8-64|cycles=408e480000000000|binding=Arithmetic(Fp64)|noise=409db00000000000|entries=2090|steady=true|pressure=Issue=3fb0e87cb297a51e;Arithmetic(Fma)=3f8b79caa2366c51;Arithmetic(Alu)=3f9af286bca1af28;Arithmetic(Mufu)=3fbaf286bca1af28;Arithmetic(Fp64)=3ff0000000000000;Arithmetic(Tensor)=3f8af286bca1af28|source=Estimate(a settle test)",
    "random-512-8-128-short|cycles=NaN|binding=Path|noise=3ff3800000000000|entries=491|steady=true|pressure=Issue=NaN|source=Estimate(a settle test)",
    "random-512-8-128-walk|cycles=NaN|binding=Path|noise=400d400000000000|entries=1193|steady=true|pressure=Issue=NaN|source=Estimate(a settle test)",
    "random-512-8-128-long|cycles=NaN|binding=Path|noise=4003000000000000|entries=1815|steady=true|pressure=Issue=NaN|source=Estimate(a settle test)",
    "random-128-16-32|cycles=407ee00000000000|binding=Arithmetic(Fp64)|noise=408c800000000000|entries=4234|steady=true|pressure=Issue=3fb0953f39010954;Arithmetic(Fma)=3f88dfded5818dfe;Arithmetic(Alu)=3f95c3e2fad15c3e;Arithmetic(Mufu)=3fbd052ea3c1d053;Arithmetic(Fp64)=3ff0000000000000;Arithmetic(Tensor)=3f8e0e829751e0e8|source=Estimate(a settle test)",
    "random-96-1-8|cycles=4074300000000000|binding=Arithmetic(Fp64)|noise=0|entries=96|steady=true|pressure=Issue=3fb3058c48ea99c2;Arithmetic(Fma)=3f8c88526d5fe6a3;Arithmetic(Alu)=3fa3058c48ea99c2;Arithmetic(Mufu)=3fbe1e1e1e1e1e1e;Arithmetic(Fp64)=3ff0000000000000;Arithmetic(Tensor)=3f8c88526d5fe6a3|source=Estimate(a settle test)",
    "serial-32-8-4|cycles=405c800000000000|binding=Arithmetic(Fp64)|noise=4067c00000000000|entries=285|steady=true|pressure=Issue=3fb1f7047dc11f70;Arithmetic(Fma)=3f8f7047dc11f704;Arithmetic(Alu)=3f9f7047dc11f704;Arithmetic(Mufu)=3fbaf286bca1af28;Arithmetic(Fp64)=3ff0000000000000;Arithmetic(Tensor)=3f8af286bca1af28|source=Estimate(a settle test)",
    "random-32-2-4-bound|cycles=405c800000000000|binding=Arithmetic(Fp64)|noise=405c800000000000|entries=104|steady=true|pressure=Issue=3fb1f7047dc11f70;Arithmetic(Fma)=3f8674c59d31674c;Arithmetic(Alu)=3fa674c59d31674c;Arithmetic(Mufu)=3fb1f7047dc11f70;Arithmetic(Fp64)=3ff0000000000000;Arithmetic(Tensor)=3f8f7047dc11f704|source=Estimate(a settle test)"
  )

  require(cases.size == golden.size)

  cases.zip(golden).foreach { (one, expected) =>
    test(s"${one.label} gives its recorded block") {
      assertEquals(line(one), expected)
    }
  }

  private val StarvedLimit = 100000L

  private def starved(sectors: Int => Double): PipelineSimulator.Block = {
    val ops = Vec.tabulate(150000) { at =>
      PipelineSimulator.Op(
        pipe = None,
        lanes = 32,
        reads = Vec.empty,
        writes = Vec.empty,
        latency = Architecture.Sourced(1, source),
        issue = 1,
        traffic = PipelineSimulator.Traffic(sectors = sectors(at))
      )
    }
    PipelineSimulator.simulate(
      Architecture.gfx1036,
      None,
      PipelineSimulator.Stream.repeat(ops),
      Some(PipelineSimulator.Placement(Vec(16, 0, 0, 0))),
      StarvedLimit
    )
  }

  test("a starved schedule with a settled total rate gives that rate and says so") {
    val block = starved(_ => 0.0)
    assertEquals(block.cyclesPerIteration, 150000.0)
    assertEquals(block.starved, 15)
    assert(BlockAnalysisReport.bottleneck(block).contains("a rate"), BlockAnalysisReport.bottleneck(block))
  }

  test("a starved schedule whose total rate still drifts stays withheld") {
    val rate  = Architecture.gfx1036.throughput.loadStore.value
    val block = starved(at => rate * (2 + at / 2000))
    assert(block.cyclesPerIteration.isNaN, block.cyclesPerIteration)
  }
}
