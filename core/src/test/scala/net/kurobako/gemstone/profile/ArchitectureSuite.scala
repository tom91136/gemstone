package net.kurobako.gemstone.profile

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.testing.*

class ArchitectureSuite extends Suite {
  import Architecture.*

  private val probed     = Source.Probed("probe", "card", "driver", "toolkit")
  private val documented = Source.Documented("document")
  private val published  = Source.Published("citation", "gpu")
  private val compiled   = Source.Compiled("ptxas", "cuda_13.3.r13.3/compiler.38244171_0", "sm_90")
  private val inherited  = Source.Inherited("sm_89", "same multiprocessor")
  private val estimate   = Source.Estimate("basis")

  private def known(name: String): Architecture = Architecture.named(name).getOrElse(fail(s"no architecture $name"))

  test("the probed RTX 4060 Ti reports the architecture, implementation and revision of its silicon") {
    val identity = Architecture.sm89.identity.getOrElse(fail("no identity"))
    assertEquals(
      (identity.architectureId.value, identity.implementation.value, identity.revision.value),
      (0x190, 6, 0xa1)
    )
    assertEquals(identity.chipId, 0x196)
    assertEquals(identity.implementation.source.kind, Source.Probed("", "", "", "").kind)
  }

  test("every target CUDA 13 compiles PTX for reports the chip of its reference silicon") {
    val chips = Architecture.all.flatMap(architecture => architecture.identity.map(architecture.name -> _.chipId))
    assertEquals(
      chips.sortBy(_._2),
      Vec(
        "sm_75"  -> 0x164,
        "sm_80"  -> 0x170,
        "sm_86"  -> 0x172,
        "sm_87"  -> 0x17b,
        "sm_90"  -> 0x180,
        "sm_89"  -> 0x196,
        "sm_100" -> 0x1a0,
        "sm_103" -> 0x1a3,
        "sm_120" -> 0x1b3
      )
    )
  }

  test("a target with a card of its own silicon reports its memory and DRAM rate per multiprocessor clock") {
    val sm89   = known("sm_89")
    val memory = sm89.memory.getOrElse(fail("no memory"))
    assertEquals((memory.busWidthBits.value, memory.l2Bytes.value), (128, 32L << 20))
    assertEquals(memory.busWidthBits.source.kind, Source.Estimate("").kind)
    assert(memory.l2Bytes.source.detail.contains("RTX 4060 Ti"))
    val dram = sm89.throughput.dram.getOrElse(fail("no DRAM rate"))
    assertEqualsDouble(dram.value, 288.0 * 1000.0 / (34 * 2535), 1e-9)
    assert(dram.source.detail.contains("34 multiprocessors at 2535 MHz"))
    assertEquals(Architecture.nvidiaDefault.memory, sm89.memory)
  }

  test("rdna targets report the memory of a shipping card of their own silicon") {
    Vec(
      "gfx1011" -> (2048, 4L << 20),
      "gfx1012" -> (128, 2L << 20),
      "gfx1030" -> (256, 4L << 20),
      "gfx1031" -> (192, 3L << 20),
      "gfx1100" -> (384, 6L << 20),
      "gfx1101" -> (256, 4L << 20),
      "gfx1102" -> (128, 2L << 20)
    ).foreach { (name, expected) =>
      val memory = known(name).memory.getOrElse(fail(s"$name has no memory"))
      assertEquals((memory.busWidthBits.value, memory.l2Bytes.value), expected)
    }
  }

  test("cdna and strix halo targets report the memory of a shipping card of their own silicon") {
    Vec(
      "gfx90a"  -> (4096, 8L << 20),
      "gfx942"  -> (8192, 32L << 20),
      "gfx950"  -> (8192, 32L << 20),
      "gfx1151" -> (256, 2L << 20)
    ).foreach { (name, expected) =>
      val memory = known(name).memory.getOrElse(fail(s"$name has no memory"))
      assertEquals((memory.busWidthBits.value, memory.l2Bytes.value), expected)
    }
  }

  test("a target derived from a carded one carries no card of its own") {
    assertEquals(known("sm_86").memory, None)
    assertEquals(known("sm_86").throughput.dram, None)
  }

  test("a shared-memory target has no device memory rate, only its on-die caches") {
    assertEquals(known("gfx1036").memory.flatMap(_.l1Bytes).map(_.value), Some(16384L))
    assertEquals(known("gfx1036").memory.map(_.l2Bytes.value), Some(262144L))
    assertEquals(known("gfx1036").throughput.dram, None)
    assertEquals(Architecture.amdgpuDefault.throughput.dram, None)
  }

  test("sources order strongest first") {
    assertEquals(
      Vec(estimate, inherited, compiled, published, documented, probed).sorted,
      Vec(probed, documented, published, compiled, inherited, estimate)
    )
  }

  test("the weakest of several sources is the least trusted") {
    assertEquals(Source.weakest(probed), probed)
    assertEquals(Source.weakest(probed, documented, probed), documented)
    assertEquals(Source.weakest(documented, published, probed), published)
    assertEquals(Source.weakest(documented, estimate, inherited), estimate)
  }

  test("each source names its kind") {
    assertEquals(
      Vec(probed, documented, published, compiled, inherited, estimate).map(_.kind),
      Vec("probed", "documented", "published", "compiled", "inherited", "estimate")
    )
  }

  test("each source details its provenance") {
    assertEquals(published.detail, "citation, measured on gpu")
    assertEquals(compiled.detail, "ptxas cuda_13.3.r13.3/compiler.38244171_0, target sm_90")
    assertEquals(inherited.detail, "from sm_89, same multiprocessor")
    assertEquals(estimate.detail, "basis")
  }

  test("every table is sourced and named once") {
    assertEquals(Architecture.all.map(_.name).distinct.size, Architecture.all.size)
    assertEquals(Architecture.all.flatMap(ArchitectureChecks.problems), Vec.empty[String])
  }

  test("aliases resolve to a table") {
    assert(Architecture.aliases.values.forall(Architecture.named(_).isDefined))
  }

  test("unlisted processors have no table") {
    assertEquals(Vec("gfx800", "gfx1001").map(Architecture.named), Vec(None, None))
  }

  test("sibling processors have tables") {
    assert(Vec("gfx805", "gfx902", "gfx909", "gfx1154", "gfx1171", "gfx1172").forall(Architecture.named(_).isDefined))
  }

  test("a derived architecture inherits every value from its origin") {
    val derived = Architecture.sm89.derived("sm_x", "same design")
    assertEquals(derived.name, "sm_x")
    assertEquals(
      ArchitectureChecks.values(derived).map(_.source).toSet,
      Set[Source](
        Source.Inherited("sm_89", "same design"),
        Source.Estimate(Architecture.sm89.latency.dram.source.detail)
      )
    )
    val withoutCard = Architecture.sm89.copy(
      throughput = Architecture.sm89.throughput.copy(dram = None),
      memory = None,
      identity = None
    )
    assertEquals(
      ArchitectureChecks.values(derived).map(_.value),
      ArchitectureChecks.values(withoutCard).map(_.value)
    )
  }

  private def assertMeasured(sourced: Sourced[Double], measured: Double): Unit =
    assertMeasured(Some(sourced), measured)

  private def assertMeasured(sourced: Option[Sourced[Double]], measured: Double): Unit = {
    assertEqualsDouble(sourced.fold(0.0)(_.value), measured, measured * 0.01)
    assertEquals(sourced.map(_.source.kind), Some("probed"))
  }

  test("sm_89 mufu rate matches its probe") {
    assertMeasured(Architecture.sm89.throughput.mufu, 15.9601)
  }

  test("sm_89 tensor rate matches its probe") {
    assertMeasured(Architecture.sm89.throughput.tensor, 511.2998)
  }

  test("sm_89 shared latency matches its probe") {
    assertMeasured(Architecture.sm89.latency.shared, 24.00)
  }

  test("sm_89 l1 latency matches its probe") {
    assertMeasured(Architecture.sm89.latency.l1, 39.97)
  }

  test("sm_89 l2 latency matches its probe") {
    assertMeasured(Architecture.sm89.latency.l2, 269.46)
  }

  test("sm_89 dram latency matches its probe") {
    assertMeasured(Architecture.sm89.latency.dram, 628.29)
  }

  test("sm_89 holds a barrier for its probed cycles") {
    val barrier = Architecture.sm89.barrierSync.getOrElse(fail("no barrier hold"))
    assertEquals(barrier.value, 24)
    assertEquals(barrier.source.kind, "probed")
    assertEquals(Architecture.sm89.barrierSkew.map(_.value), Some(2))
    assertEquals(Architecture.sm89.barrierSkew.map(_.source.kind), Some("probed"))
    assertEquals(Architecture.sm89.barrierDrain.map(_.value), Some(5))
    assertEquals(Architecture.sm89.barrierDrain.map(_.source.kind), Some("probed"))
    assertEquals(Architecture.sm89.barrierBlock.map(_.value), Some(7))
    assertEquals(Architecture.sm89.barrierBlock.map(_.source.kind), Some("probed"))
    assert(Vec(Architecture.sm86, Architecture.sm87, Architecture.sm88).forall(_.barrierBlock.isEmpty))
    assertEquals(Architecture.sm86.barrierSync.map(_.source.kind), Some("inherited"))
    assertEquals(Architecture.sm86.barrierSkew.map(_.source.kind), Some("inherited"))
  }

  test("sm_89 load rate matches its probe") {
    assertMeasured(Architecture.sm89.throughput.loads, 0.5)
  }

  test("sm_86, sm_87 and sm_88 inherit the sm_89 load rate") {
    val loadRate = Some((0.5, "inherited"))
    assertEquals(
      Vec(Architecture.sm86, Architecture.sm87, Architecture.sm88)
        .map(_.throughput.loads.map(sourced => (sourced.value, sourced.source.kind))),
      Vec(loadRate, loadRate, loadRate)
    )
  }

  test("sm_89 shares its fp64 pipe across partitions and its siblings inherit that") {
    assertEquals(Architecture.sm89.sharedPipes.keySet, Set(Pipe.Fp64))
    assertEquals(Architecture.sm89.sharedPipes(Pipe.Fp64).kind, "probed")
    assertEquals(Architecture.sm86.sharedPipes.view.mapValues(_.kind).toMap, Map(Pipe.Fp64 -> "inherited"))
    assertEquals(Architecture.sm90.sharedPipes, Map.empty[Pipe, Source])
  }

  test("sm_89 charges the constant-bank DFMA interval its probe measured") {
    val rate = Architecture.sm89.throughput.fp64Constant.getOrElse(fail("no constant fp64 rate"))
    assertEqualsDouble(32.0 / rate.value, 19.0, 1e-9)
    assertEquals(rate.source.kind, "probed")
    assertEquals(Architecture.sm86.throughput.fp64Constant.map(_.source.kind), Some("inherited"))
  }

  test("gfx1036 fma dependent latency is the chain probe, and its siblings have none") {
    assertEquals(Architecture.gfx1036.pipeLatency.view.mapValues(_.value).toMap, Map(Pipe.Fma -> 5))
    assertEquals(Architecture.gfx1036.pipeLatency(Pipe.Fma).source.kind, "probed")
    assertEquals(Architecture.gfx1030.pipeLatency, Map.empty[Pipe, Sourced[Int]])
  }

  test("gfx1036 back-edge redirect is the loop-control probe") {
    assertEquals(Architecture.gfx1036.branchRedirect.map(_.value), Some(23))
    assertEquals(Architecture.gfx1036.branchRedirect.map(_.source.kind), Some("probed"))
  }

  test("gfx1036 front end and pipe queue are the loop-control and layout probes") {
    val gfx = Architecture.gfx1036
    assertEquals(gfx.fetchLine.map(_.value), Some(64))
    assertEquals(gfx.lineRedirect.map(_.value), Some(11))
    assertEquals(gfx.conditionLatency.map(_.value), Some(11))
    assertEquals(gfx.scalarAfter.view.mapValues(_.value).toMap, Map(Pipe.Fma -> 3))
    assertEquals(gfx.pipeQueue.view.mapValues(_.value).toMap, Map(Pipe.Fp64 -> 1, Pipe.Mufu -> 1))
    val sources = gfx.fetchLine.toVector ++ gfx.lineRedirect ++ gfx.conditionLatency ++ gfx.scalarAfter.values ++
      gfx.pipeQueue.values
    assert(sources.forall(_.source.kind == "probed"))
    val sm = Architecture.sm89
    assertEquals(
      (sm.fetchLine, sm.lineRedirect, sm.conditionLatency, sm.scalarAfter, sm.pipeQueue),
      (None, None, None, Map.empty, Map.empty)
    )
  }

  test("gfx1036 fp64 rate matches its probe") {
    assertMeasured(Architecture.gfx1036.throughput.fp64, 7.9996)
  }

  test("gfx906 and gfx1012 front ends are the loop and placement probes") {
    def front(architecture: Architecture) = (
      architecture.fetchLine.map(_.value),
      architecture.lineRedirect.map(_.value),
      architecture.branchRedirect.map(_.value),
      architecture.conditionLatency.map(_.value),
      architecture.scalarAfter.view.mapValues(_.value).toMap,
      architecture.pipeQueue.view.mapValues(_.value).toMap
    )
    assertEquals(
      front(Architecture.gfx906),
      (None, None, Some(20), Some(8), Map.empty[Pipe, Int], Map.empty[Pipe, Int])
    )
    assertEquals(
      Architecture.gfx906.fetch.map(fetch => (fetch.block.value, fetch.cycles.value)),
      Some((32, 16))
    )
    assertEquals(
      front(Architecture.gfx1012),
      (Some(64), Some(7), Some(20), Some(12), Map(Pipe.Fma -> 2), Map.empty[Pipe, Int])
    )
    Vec(Architecture.gfx906, Architecture.gfx1012).foreach { gfx =>
      val sources = gfx.fetchLine.toVector ++ gfx.lineRedirect ++ gfx.branchRedirect ++ gfx.conditionLatency ++
        gfx.scalarAfter.values ++ gfx.pipeQueue.values ++ gfx.issueOrder ++ gfx.vectorIssueHold ++
        gfx.fetch.toVector
          .flatMap(fetch => Vector(fetch.block, fetch.cycles))
      assert(sources.nonEmpty && sources.forall(_.source.kind == "probed"), gfx.name)
    }
  }

  test("gfx906 and gfx1012 issue orders are the placement probe") {
    assertEquals(Architecture.gfx906.issueOrder.map(_.value), Some(Architecture.IssueOrder.OldestFirst))
    assertEquals(Architecture.gfx1012.issueOrder.map(_.value), Some(Architecture.IssueOrder.OldestFirst))
  }

  test("gfx1103 and gfx1034 front ends are the z16 probes") {
    def front(architecture: Architecture) = (
      architecture.fetchLine.map(_.value),
      architecture.lineRedirect.map(_.value),
      architecture.branchRedirect.map(_.value),
      architecture.conditionLatency.map(_.value),
      architecture.scalarAfter.view.mapValues(_.value).toMap,
      architecture.pipeQueue.view.mapValues(_.value).toMap
    )
    assertEquals(
      front(Architecture.gfx1103),
      (Some(64), Some(16), Some(33), Some(4), Map.empty[Pipe, Int], Map.empty[Pipe, Int])
    )
    assertEquals(
      front(Architecture.gfx1034),
      (Some(64), Some(13), Some(25), Some(8), Map.empty[Pipe, Int], Map.empty[Pipe, Int])
    )
    Vec(Architecture.gfx1103, Architecture.gfx1034).foreach { gfx =>
      val sources = gfx.fetchLine.toVector ++ gfx.lineRedirect ++ gfx.branchRedirect ++ gfx.conditionLatency ++
        gfx.scalarAfter.values ++ gfx.pipeQueue.values ++ gfx.issueOrder
      assert(sources.nonEmpty && sources.forall(_.source.kind == "probed"), gfx.name)
      assertEquals(gfx.issueOrder.map(_.value), Some(Architecture.IssueOrder.RoundRobin))
    }
  }

  test("gfx1036 shared latency matches its probe") {
    assertMeasured(Architecture.gfx1036.latency.shared, 54.0034)
  }

  test("gfx1036 l1 latency matches its probe") {
    assertMeasured(Architecture.gfx1036.latency.l1, 114.0037)
  }

  test("gfx1036 l2 latency matches its probe") {
    assertMeasured(Architecture.gfx1036.latency.l2, 232.0237)
  }

  test("gfx1036 dram latency matches its probe") {
    assertMeasured(Architecture.gfx1036.latency.dram, 595.7363)
  }

  test("gfx1036 scalar latency matches the scalar-load chain probe") {
    assertMeasured(Architecture.gfx1036.latency.scalar, 46.9)
  }

  test("gfx1150 memory latencies match the timing probe") {
    val gfx = Architecture.gfx1150
    assertMeasured(gfx.latency.shared, 49.03)
    assertMeasured(gfx.latency.l1.getOrElse(fail("no l1 latency")), 112.0)
    assertMeasured(gfx.latency.l2.getOrElse(fail("no l2 latency")), 228.0)
    assertMeasured(gfx.latency.dram, 773.0)
    assertEquals(gfx.shared.count.value, 32)
    assertEquals(gfx.shared.count.source.kind, "probed")
  }

  test("gfx1150 pipe latencies are the chain probe") {
    val gfx = Architecture.gfx1150
    assertEquals(gfx.pipeLatency.view.mapValues(_.value).toMap, Map(Pipe.Fma -> 5, Pipe.Fp64 -> 38))
    assert(gfx.pipeLatency.values.forall(_.source.kind == "probed"))
    assertEquals(Architecture.gfx1100.pipeLatency(Pipe.Fma).source.kind, "inherited")
  }

  test("gfx1150 peak rates match the probe") {
    val gfx = Architecture.gfx1150
    assertMeasured(gfx.throughput.fma, 254.5)
    assertMeasured(gfx.throughput.mufu, 32.6)
    assertMeasured(gfx.throughput.fp64, 4.2)
    assertEquals(gfx.throughput.tensor.source.kind, "estimate")
  }

  test("RDNA takes one address pass for each 32 lanes of a vector memory or LDS instruction") {
    assertEquals(Architecture.gfx1036.addressLanes.map(_.value), Some(32))
    assertEquals(Vec(32, 64).map(Architecture.gfx1036.addressPasses), Vec(1, 2))
    assertEquals(Architecture.gfx906.addressPasses(64), 1)
    assertEquals(Architecture.sm89.addressPasses(32), 1)
  }

  test("gfx906 issues a wave64 instruction over 4 cycles") {
    assertEquals(Architecture.gfx906.waveIssueCycles.map(_.value), Some(4.0))
    assertEquals(Architecture.gfx906.waveIssueCycles.map(_.source.kind), Some("probed"))
    assertEquals(Architecture.gfx906.vectorIssueHold.map(_.value), Some(true))
    assertEquals(Architecture.gfx906.vectorIssueHold.map(_.source.kind), Some("probed"))
    assertEquals(Architecture.gfx1036.waveIssueCycles.map(_.value), Some(1.0))
    assertEquals(Architecture.gfx1036.vectorIssueHold, None)
    assertEquals(Architecture.sm89.waveIssueCycles, None)
    assertEquals(Architecture.sm89.vectorIssueHold, None)
    assertEquals(Architecture.gfx908.vectorIssueHold, None)
    assertEquals(Architecture.gfx803.vectorIssueHold, None)
  }

  test("gfx90a latency is the MI210 measurement") {
    val latency = Architecture.gfx90a.latency
    assertEquals(latency.shared.value, 55.0)
    assertEquals(latency.l1.map(_.value), Some(125.0))
    assertEquals(latency.l2.map(_.value), Some(310.0))
    assertEquals(latency.dram.value, 748.0)
    assertEquals(latency.dram.source.kind, "published")
    assert(latency.dram.source.detail.contains("AMD Instinct MI210"))
  }

  test("gfx906 memory latencies are the Radeon VII probe") {
    val latency = Architecture.gfx906.latency
    assertMeasured(latency.shared, 60.0)
    assertMeasured(latency.l1.getOrElse(fail("no l1 latency")), 163.88)
    assertMeasured(latency.l2.getOrElse(fail("no l2 latency")), 297.55)
    assertMeasured(latency.dram, 664.08)
    assertMeasured(latency.scalar, 61.7)
    assert(latency.dram.source.detail.contains("Radeon VII"), latency.dram.source.detail)
    assert(latency.dram.source.detail.startsWith("latency_tiers.hip"), latency.dram.source.detail)
  }

  test("gfx906 pipe latencies are the Radeon VII chain probe") {
    val latency = Architecture.gfx906.pipeLatency
    assertEquals(latency.view.mapValues(_.value).toMap, Map(Pipe.Fma -> 7, Pipe.Fp64 -> 19, Pipe.Mufu -> 39))
    assert(latency.values.forall(_.source.kind == "probed"))
    assert(latency.values.forall(_.source.detail.contains("Radeon VII")))
  }

  test("gfx1012 memory latencies are the RX 5500 XT probe") {
    val latency = Architecture.gfx1012.latency
    assertMeasured(latency.shared, 52.08)
    assertMeasured(latency.l1.getOrElse(fail("no l1 latency")), 124.75)
    assertMeasured(latency.l2.getOrElse(fail("no l2 latency")), 232.2)
    assertMeasured(latency.dram, 571.12)
    assertMeasured(latency.scalar, 51.7)
    assert(latency.dram.source.detail.contains("RX 5500 XT"), latency.dram.source.detail)
  }

  test("gfx1012 pipe latencies are the RX 5500 XT chain probe") {
    val latency = Architecture.gfx1012.pipeLatency
    assertEquals(latency.view.mapValues(_.value).toMap, Map(Pipe.Fma -> 7, Pipe.Fp64 -> 23, Pipe.Mufu -> 28))
    assert(latency.values.forall(_.source.kind == "probed"))
  }

  test("gfx908 latency inherits gfx906's probe and estimates its memory tiers from it") {
    val a = Architecture.gfx908
    assertEquals(a.latency.shared.value, 60.0)
    assertEquals(a.latency.shared.source.kind, "inherited")
    assertEquals(a.latency.l1.map(_.source.kind), Some("inherited"))
    assertEquals(a.latency.l2.map(s => s.value -> s.source.kind), Some(297.55 -> "estimate"))
    assertEquals(a.latency.dram.value, 664.08)
    assertEquals(a.latency.dram.source.kind, "estimate")
    assertEquals(a.latency.scalar.map(s => s.value -> s.source.kind), Some(61.7 -> "inherited"))
    assert(a.latency.dram.source.detail.contains("Radeon VII"), a.latency.dram.source.detail)
  }

  test("cdna3 and cdna4 latency inherits shared and l1 and estimates l2 and dram from the MI210") {
    Vec(Architecture.gfx940, Architecture.gfx941, Architecture.gfx942, Architecture.gfx950).foreach { a =>
      assertEquals(a.latency.shared.source.kind, "inherited")
      assertEquals(a.latency.l1.map(_.source.kind), Some("inherited"))
      assertEquals(a.latency.l2.map(s => s.value -> s.source.kind), Some(310.0 -> "estimate"))
      assertEquals(a.latency.dram.source.kind, "estimate")
      assert(a.latency.dram.source.detail.contains("AMD Instinct MI210"))
    }
  }

  test("sm_120 l2 and dram latency are published from the RTX 5080") {
    val latency = Architecture.sm120.latency
    assertEquals(latency.l2.map(_.source.kind), Some("published"))
    assertEquals(latency.dram.source.kind, "published")
    assert(latency.dram.source.detail.contains("RTX 5080"))
  }

  test("sm_120 shared and l1 latency are the probe on the RTX 5070 Laptop") {
    val latency = Architecture.sm120.latency
    assertEqualsDouble(latency.shared.value, 34.0, 0.5)
    assertEqualsDouble(latency.l1.fold(0.0)(_.value), 43.97, 0.5)
    assertEquals(latency.shared.source.kind, "probed")
    assertEquals(latency.l1.map(_.source.kind), Some("probed"))
    assert(latency.shared.source.detail.contains("RTX 5070 Laptop"), latency.shared.source.detail)
    assert(latency.l1.exists(_.source.detail.contains("RTX 5070 Laptop")))
  }

  test("sm_120 records the laptop chase in its probe without taking the laptop's card rows") {
    val latency = Architecture.sm120.latency
    assertEquals(latency.l2.map(_.source.kind), Some("published"))
    assertEquals(latency.dram.source.kind, "published")
    assert(latency.dram.source.detail.contains("RTX 5080"))
    assert(latency.shared.source.detail.contains("RTX 5070 Laptop"), latency.shared.source.detail)
    assert(latency.shared.source.detail.contains("DRAM 961.9"), latency.shared.source.detail)
  }

  test("sm_120 keeps its documented mufu and fp64 rates") {
    assertEquals(Architecture.sm120.throughput.mufu.value, 16.0)
    assertEquals(Architecture.sm120.throughput.fp64.value, 2.0)
    assertEquals(Architecture.sm120.throughput.mufu.source.kind, "documented")
    assertEquals(Architecture.sm120.throughput.fp64.source.kind, "documented")
  }

  test("sm_120 front end is the RTX 5070 Laptop probe") {
    val front = Architecture.sm120
    assertEquals(front.branchRedirect.map(_.value), Some(10))
    assertEquals(front.branchRedirect.map(_.source.kind), Some("probed"))
    assertEquals(front.issueOrder.map(_.value), Some(Architecture.IssueOrder.RoundRobin))
    assertEquals(front.issueOrder.map(_.source.kind), Some("probed"))
    assert(front.branchRedirect.exists(_.source.detail.contains("RTX 5070 Laptop")))
  }

  test("sm_121 inherits the sm_120 front end") {
    assertEquals(Architecture.sm121.branchRedirect.map(_.source.kind), Some("inherited"))
    assertEquals(Architecture.sm121.issueOrder.map(_.source.kind), Some("inherited"))
  }

  test("sm_121 l2 and dram latency are estimates naming the RTX 5080") {
    val latency = Architecture.sm121.latency
    assertEquals(latency.shared.source.kind, "inherited")
    assertEquals(latency.l2.map(_.source.kind), Some("estimate"))
    assertEquals(latency.dram.source.kind, "estimate")
    assert(latency.dram.source.detail.contains("RTX 5080"))
  }

  test("gfx1030 latency is an estimate from the gfx1036 probe") {
    val latency = Architecture.gfx1030.latency
    assertEquals(latency.dram.value, 595.7363)
    assertEquals(latency.dram.source.kind, "estimate")
    assert(latency.dram.source.detail.contains("9950X3D"))
  }

  test("sm_72 fp64 rate is the documented 32 lanes") {
    assertEquals(Architecture.sm72.throughput.fp64.value, 32.0)
    assertEquals(Architecture.sm72.throughput.fp64.source.kind, "documented")
  }

  test("sm_103 and sm_110 fp64 rates are documented at 2 lanes") {
    Vec(Architecture.sm103, Architecture.sm110).foreach { a =>
      assertEquals(a.throughput.fp64.value, 2.0)
      assertEquals(a.throughput.fp64.source.kind, "documented")
    }
  }

  test("sm_37 fma rate cites the Programming Guide 11.8 table 3") {
    assert(Architecture.sm37.throughput.fma.source.detail.contains("Programming Guide 11.8, Table 3"))
  }

  test("sm_100 fma rate cites the Best Practices Guide 13 table 5") {
    assert(Architecture.sm100.throughput.fma.source.detail.contains("Best Practices Guide 13, Table 5"))
  }

  test("sm_90 arithmetic rates cite a document or a publication") {
    val sm90 = Architecture.sm90
    Vec(sm90.throughput.fma, sm90.throughput.alu, sm90.throughput.mufu, sm90.throughput.fp64, sm90.throughput.tensor)
      .foreach(value => assert(Set("documented", "published").contains(value.source.kind), value.source.detail))
  }

  test("sm_100 tensor rate cites the B200 peak and latency stays an estimate naming the H800 row") {
    val sm100 = Architecture.sm100
    assertEquals(sm100.throughput.tensor.source.kind, "documented")
    assert(sm100.throughput.tensor.source.detail.contains("B200"))
    assert(sm100.throughput.tensor.source.detail.contains("Table 3"))
    assertEquals(sm100.latency.dram.source.kind, "estimate")
    assert(sm100.latency.dram.source.detail.contains("H800"))
  }

  test("sm_101, sm_103 and sm_110 inherit the sm_100 tensor rate") {
    Vec(Architecture.sm101, Architecture.sm103, Architecture.sm110).foreach { a =>
      assertEquals(a.throughput.tensor.value, Architecture.sm100.throughput.tensor.value)
      assertEquals(a.throughput.tensor.source.kind, "inherited")
    }
  }

  test("kepler shared memory banks are 8 bytes wide") {
    assertEquals(
      Vec(Architecture.sm35, Architecture.sm37).map(a => a.name -> a.shared.bankBytes.value),
      Vec("sm_35" -> 8, "sm_37" -> 8)
    )
  }

  test("maxwell and pascal issue one instruction per scheduler") {
    assertEquals(
      Vec(
        Architecture.sm50,
        Architecture.sm52,
        Architecture.sm53,
        Architecture.sm60,
        Architecture.sm61,
        Architecture.sm62
      ).map(a => a.name -> a.throughput.issues.value),
      Vec("sm_50" -> 4.0, "sm_52" -> 4.0, "sm_53" -> 4.0, "sm_60" -> 2.0, "sm_61" -> 4.0, "sm_62" -> 4.0)
    )
  }

  test("kepler issue count is documented") {
    assertEquals(Architecture.sm37.throughput.issues.source.kind, "documented")
  }

  test("maxwell and pascal register partitions hold 16384 registers") {
    assertEquals(
      Vec(
        Architecture.sm50,
        Architecture.sm52,
        Architecture.sm53,
        Architecture.sm61,
        Architecture.sm62
      ).map(a => a.name -> a.limits.partitionRegisters.value),
      Vec("sm_50" -> 16384, "sm_52" -> 16384, "sm_53" -> 16384, "sm_61" -> 16384, "sm_62" -> 16384)
    )
  }

  test("ampere orin shared memory is 164 KiB, 163 KiB per workgroup") {
    assertEquals(
      Vec(Architecture.sm87, Architecture.sm88).map(a =>
        a.name -> (a.limits.shared.value, a.limits.workgroupShared.value)
      ),
      Vec("sm_87" -> (167936, 166912), "sm_88" -> (167936, 166912))
    )
  }

  test("southern islands shared memory is 32 KiB") {
    assertEquals(
      Vec(Architecture.gfx600, Architecture.gfx601, Architecture.gfx602).map(a => a.name -> a.limits.shared.value),
      Vec("gfx600" -> 32768, "gfx601" -> 32768, "gfx602" -> 32768)
    )
  }

  test("gfx125x lane registers are 1024") {
    assertEquals(
      Vec(Architecture.gfx1250, Architecture.gfx1251).map(a => a.name -> a.limits.laneRegisters.value),
      Vec("gfx1250" -> 1024, "gfx1251" -> 1024)
    )
  }

  test("sm86 front end is the RTX 3060 laptop probe") {
    val sm = Architecture.sm86
    assertEquals(sm.branchRedirect.map(_.value), Some(10))
    assertEquals(sm.branchRedirect.map(_.source.kind), Some("probed"))
    assert(sm.branchRedirect.exists(_.source.detail.contains("RTX 3060 Laptop")))
    assertEquals(sm.issueOrder.map(_.value), Some(Architecture.IssueOrder.RoundRobin))
    assertEquals(sm.issueOrder.map(_.source.kind), Some("probed"))
    assertEquals(
      (sm.fetchLine, sm.lineRedirect, sm.conditionLatency, sm.scalarAfter, sm.pipeQueue),
      (None, None, None, Map.empty[Pipe, Sourced[Int]], Map.empty[Pipe, Sourced[Int]])
    )
  }

  test("rdna3 family fp64 is the gfx1150 probe") {
    assertEquals(
      Vec(
        Architecture.gfx1100,
        Architecture.gfx1101,
        Architecture.gfx1102,
        Architecture.gfx1103,
        Architecture.gfx1150,
        Architecture.gfx1151,
        Architecture.gfx1152,
        Architecture.gfx1153,
        Architecture.gfx1154,
        Architecture.gfx1170,
        Architecture.gfx1171,
        Architecture.gfx1172
      ).map(a => a.name -> a.throughput.fp64.value),
      Vec(
        "gfx1100",
        "gfx1101",
        "gfx1102",
        "gfx1103",
        "gfx1150",
        "gfx1151",
        "gfx1152",
        "gfx1153",
        "gfx1154",
        "gfx1170",
        "gfx1171",
        "gfx1172"
      ).map(_ -> 4.2)
    )
  }

  test("the gfx1150 fp64 rate is the probe that the rest of rdna3 inherits") {
    assertMeasured(Architecture.gfx1150.throughput.fp64, 4.2)
    assertEquals(Architecture.gfx1100.throughput.fp64.source.kind, "inherited")
    assertEquals(
      Vec(Architecture.gfx1200, Architecture.gfx1250).map(a =>
        a.name -> (a.throughput.fp64.value, a.throughput.fp64.source.kind)
      ),
      Vec("gfx1200" -> (8.0, "estimate"), "gfx1250" -> (8.0, "estimate"))
    )
  }

  test("gfx125x cache line sizes are estimates") {
    assertEquals(
      Vec(Architecture.gfx1250, Architecture.gfx1251).map(a =>
        a.name -> Vec(a.global.sectorBytes, a.global.lineBytes).map(s => (s.value, s.source.kind))
      ),
      Vec(
        "gfx1250" -> Vec(128 -> "estimate", 128 -> "estimate"),
        "gfx1251" -> Vec(128 -> "inherited", 128 -> "inherited")
      )
    )
  }

  test("gfx1201 matrix rate is an estimate of its own") {
    assertEquals(
      Vec(Architecture.gfx1200, Architecture.gfx1201).map(a =>
        a.name -> (a.throughput.tensor.value, a.throughput.tensor.source.kind)
      ),
      Vec("gfx1200" -> (2048.0, "estimate"), "gfx1201" -> (2048.0, "estimate"))
    )
  }

  test("rdna2 sector size is an estimate") {
    assertEquals(
      Vec(Architecture.gfx1030, Architecture.gfx1036).map(a =>
        a.name -> (a.global.sectorBytes.value, a.global.sectorBytes.source.kind)
      ),
      Vec("gfx1030" -> (128, "estimate"), "gfx1036" -> (128, "estimate"))
    )
  }

  test("gfx8 cache lines are documented") {
    val lineBytes = (64, "documented")
    assertEquals(
      Vec(Architecture.gfx801, Architecture.gfx802, Architecture.gfx803, Architecture.gfx810).map(a =>
        a.name -> (a.global.lineBytes.value, a.global.lineBytes.source.kind)
      ),
      Vec("gfx801", "gfx802", "gfx803", "gfx810").map(_ -> lineBytes)
    )
  }

  test("unreachable cache geometry is documented for GCN and estimated elsewhere") {
    assertEquals(
      Vec(Architecture.gfx906, Architecture.gfx942, Architecture.gfx1030).map(a =>
        a.name -> Vec(a.global.sectorBytes, a.global.lineBytes).map(_.source.kind)
      ),
      Vec(
        "gfx906"  -> Vec("documented", "documented"),
        "gfx942"  -> Vec("estimate", "estimate"),
        "gfx1030" -> Vec("estimate", "estimate")
      )
    )
  }

  test("unreachable bank widths are documented in the ISA references") {
    assertEquals(
      Vec(
        Architecture.gfx600,
        Architecture.gfx601,
        Architecture.gfx602,
        Architecture.gfx700,
        Architecture.gfx906
      ).map(a => a.name -> a.shared.bankBytes.source.kind),
      Vec("gfx600", "gfx601", "gfx602", "gfx700", "gfx906").map(_ -> "documented")
    )
  }

  test("RDNA bank geometry is the documented 32 banks of 4 bytes") {
    assertEquals(
      Vec(Architecture.gfx1010, Architecture.gfx1030, Architecture.gfx1036).map(a =>
        a.name -> (a.shared.count.value, a.shared.bankBytes.value, a.shared.bankBytes.source.kind)
      ),
      Vec(
        "gfx1010" -> (32, 4, "documented"),
        "gfx1030" -> (32, 4, "documented"),
        "gfx1036" -> (32, 4, "documented")
      )
    )
    assertEquals(Architecture.gfx1010.throughput.shared.source.kind, "documented")
    assertEquals(Architecture.gfx1030.throughput.shared.source.kind, "documented")
  }

  test("gfx1010 issue rate cites the RDNA 1.0 ISA") {
    val issues = Architecture.gfx1010.throughput.issues
    assertEquals(issues.value, 4.0)
    assertEquals(issues.source.kind, "documented")
    assert(issues.source.detail.contains("RDNA 1.0"))
  }

  test("probed RDNA LDS latency names the card and the probe") {
    val expected = Vec(
      Architecture.gfx1010 -> (52.02, "AMD BC-250"),
      Architecture.gfx1034 -> (49.0, "AMD Radeon RX 6550M"),
      Architecture.gfx1103 -> (49.03, "AMD Radeon 780M Graphics")
    )
    expected.foreach { case (architecture, (cycles, card)) =>
      val shared = architecture.latency.shared
      assertEquals(shared.value, cycles)
      assertEquals(shared.source.kind, "probed")
      assert(shared.source.detail.startsWith("profile_timing.hip"), shared.source.detail)
      assert(shared.source.detail.contains(card), shared.source.detail)
    }
  }

  test("probed RDNA global-load tiers name the card and the probe") {
    val expected = Vec(
      Architecture.gfx1010 -> (124.67, 253.26, 393.59, "AMD BC-250"),
      Architecture.gfx1034 -> (104.81, 228.54, 814.45, "AMD Radeon RX 6550M")
    )
    expected.foreach { case (architecture, (l1, l2, dram, card)) =>
      val latency = architecture.latency
      assertEqualsDouble(latency.l1.fold(0.0)(_.value), l1, 0.5)
      assertEqualsDouble(latency.l2.fold(0.0)(_.value), l2, 0.5)
      assertEqualsDouble(latency.dram.value, dram, 0.5)
      assertEquals(latency.l1.map(_.source.kind), Some("probed"))
      assertEquals(latency.l2.map(_.source.kind), Some("probed"))
      assertEquals(latency.dram.source.kind, "probed")
      Vec(latency.l1, latency.l2).foreach(tier => assert(tier.exists(_.source.detail.contains(card)), card))
      assert(latency.dram.source.detail.contains(card), card)
      assert(latency.dram.source.detail.startsWith("latency_tiers.hip"), latency.dram.source.detail)
    }
  }

  test("unreachable fp64 rates are documented where ROCm states them") {
    assertEquals(
      Vec(
        Architecture.gfx908,
        Architecture.gfx90a,
        Architecture.gfx942,
        Architecture.gfx950,
        Architecture.gfx1030
      ).map(a => a.name -> a.throughput.fp64.source.kind),
      Vec(
        "gfx908"  -> "documented",
        "gfx90a"  -> "documented",
        "gfx942"  -> "documented",
        "gfx950"  -> "estimate",
        "gfx1030" -> "estimate"
      )
    )
  }

  test("unreachable matrix rates are documented where ROCm states them") {
    assertEquals(
      Vec(Architecture.gfx908, Architecture.gfx90a, Architecture.gfx942, Architecture.gfx950).map(a =>
        a.name -> a.throughput.tensor.source.kind
      ),
      Vec("gfx908" -> "documented", "gfx90a" -> "documented", "gfx942" -> "documented", "gfx950" -> "documented")
    )
  }

  test("unreachable issue and pipe rates are estimates") {
    assertEquals(
      Vec(
        Architecture.gfx906.throughput.issues,
        Architecture.gfx906.throughput.fma,
        Architecture.gfx906.throughput.alu,
        Architecture.gfx906.throughput.loadStore,
        Architecture.gfx906.throughput.shared,
        Architecture.gfx1030.throughput.fma,
        Architecture.gfx1150.throughput.alu
      ).map(_.source.kind),
      Vec("estimate", "documented", "documented", "estimate", "estimate", "documented", "documented")
    )
  }

  private case class Pair(first: Architecture.Sourced[String], second: Architecture.Sourced[Double])
  private case class Nested(
      pair: Pair,
      present: Option[Architecture.Sourced[Int]],
      absent: Option[Architecture.Sourced[Int]],
      listed: Vec[Architecture.Sourced[Long]]
  )

  test("values finds every sourced value in nested products, options and collections") {
    val nested = Nested(
      Pair(Sourced("a", probed), Sourced(1.5, documented)),
      Some(Sourced(2, estimate)),
      None,
      Vec(Sourced(3L, published))
    )
    assertEquals(ArchitectureChecks.values(nested).map(_.source), Vec(probed, documented, estimate, published))
  }
}
