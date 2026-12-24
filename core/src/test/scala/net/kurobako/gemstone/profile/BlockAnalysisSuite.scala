package net.kurobako.gemstone.profile

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.flow.*
import net.kurobako.gemstone.semantics.Space
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.*
import net.kurobako.gemstone.vm.LaunchGeometry.*

class BlockAnalysisSuite extends Suite {

  private class State(
      val issued: Long,
      val text: String,
      override val schedule: Option[Schedule] = None,
      override val pipe: Option[Pipe] = None,
      override val space: Option[Space] = None
  ) extends ArchitecturalState {
    def begins: Boolean   = true
    def unit: MachineUnit =
      MachineUnit(Coordinates(1, 2, 3), issued.toInt.unsafe[Int >= 0], 32.unsafe[Int >= 0], MachineUnit.State.Running)
    def subgroupSize: Int > 0                    = 32
    def eachLane(each: (Int >= 0) => Unit): Unit = (0 until 32).foreach(lane => each(lane.unsafe))
  }

  private val addresses = Vec[Long](0x10L, 0x18L, 0x20L, 0x28L, 0x30L)
  private val graph     = ControlFlowGraph(Vec(Some(Vec(1)), Some(Vec(2)), Some(Vec(3)), Some(Vec(2, 4)), None), 0)
  private val latencies = Vec(3, 5, 4, 2)
  private val uses      = Vec(
    RegisterUse(Vec.empty, Vec("r1")),
    RegisterUse(Vec("r1"), Vec.empty),
    RegisterUse(Vec("r0"), Vec("r1")),
    RegisterUse(Vec("r1"), Vec("r0"))
  )

  private def at(address: Long): Fault.Location =
    Fault.Location("k", Some("f"), Some(address.unsafe), Some(Coordinates(1, 2, 3)), Some(0.unsafe))

  private def estimated(index: Int): Option[Schedule] = Some(Schedule.Estimated(latencies(index).unsafe[Int >= 0]))

  private def record(indices: Vec[Int], schedule: Int => Option[Schedule] = estimated): ProfileStream = {
    val recorder = ProfileRecorder()
    recorder.controlFlow("k", graph, addresses)
    indices.zipWithIndex.foreach { (index, issued) =>
      val state = State(issued.toLong, s"op$index", schedule(index))
      assertEquals(recorder.instruction(at(addresses(index)), state), Right(()))
      recorder.registers(issued.toLong, uses(index))
    }
    recorder.stream
  }

  private def recordNamed(indices: Vec[Int], texts: Vec[String]): ProfileStream = {
    val recorder = ProfileRecorder()
    recorder.controlFlow("k", graph, addresses)
    indices.zipWithIndex.foreach { (index, issued) =>
      val state = State(issued.toLong, texts(index), estimated(index))
      assertEquals(recorder.instruction(at(addresses(index)), state), Right(()))
      recorder.registers(issued.toLong, uses(index))
    }
    recorder.stream
  }

  private val branchAddresses = Vec[Long](0x10L, 0x18L, 0x20L, 0x28L, 0x30L, 0x38L)
  private val branchGraph     = ControlFlowGraph(
    Vec(Some(Vec(1)), Some(Vec(2, 3)), Some(Vec(4)), Some(Vec(4)), Some(Vec(1, 5)), None),
    0
  )
  private val plainGraph = ControlFlowGraph(
    Vec(Some(Vec(1)), Some(Vec(3)), None, Some(Vec(4)), Some(Vec(1, 5)), None),
    0
  )
  private val nestedGraph = ControlFlowGraph(
    Vec(Some(Vec(1)), Some(Vec(2, 3)), Some(Vec(2, 4)), Some(Vec(4)), Some(Vec(1, 5)), None),
    0
  )
  private val branchLatencies = Vec(1, 1, 20, 1, 1, 1)
  private val branchUses      = Vec(
    RegisterUse(Vec.empty, Vec("r0")),
    RegisterUse(Vec("r0"), Vec("r1")),
    RegisterUse(Vec("r1"), Vec("r2")),
    RegisterUse(Vec("r1"), Vec("r2")),
    RegisterUse(Vec("r2"), Vec("r0")),
    RegisterUse(Vec("r0"), Vec.empty)
  )

  private def recordCounts(counts: Vec[(Int, Int)], cfg: ControlFlowGraph): ProfileStream = {
    val recorder = ProfileRecorder()
    recorder.controlFlow("k", cfg, branchAddresses)
    counts.flatMap { case (index, count) => Vec.fill(count)(index) }.zipWithIndex.foreach { (index, issued) =>
      val state = State(issued.toLong, s"op$index", estimatedAt(branchLatencies(index)))
      assertEquals(recorder.instruction(at(branchAddresses(index)), state), Right(()))
      recorder.registers(issued.toLong, branchUses(index))
    }
    recorder.stream
  }

  private def estimatedAt(cycles: Int): Option[Schedule] = Some(Schedule.Estimated(cycles.unsafe[Int >= 0]))

  private def report(stream: ProfileStream): ujson.Value =
    BlockAnalysis.of(stream, Architecture.sm89).fold(fail(_), analysis => BlockAnalysisReport.json(analysis.regions))

  private def region(json: ujson.Value, label: String): ujson.Value =
    json.arr.find(_("label").str == label).getOrElse(fail(s"no region $label"))

  private def loopCycles(stream: ProfileStream): Double = {
    val loop = region(report(stream), "k/loop@0x18")
    assertEquals(loop("status").str, "executed")
    loop("cyclesPerIteration").num
  }

  test("a loop and a straight block report the cycles of their simulated streams") {
    val json     = report(record(Vec(0, 1, 2, 3)))
    val straight = region(json, "k/block@0x10")
    assertEquals(straight("kind").str, "block")
    assertEquals(straight("status").str, "executed")
    assertEqualsDouble(straight("cyclesPerIteration").num, expected = 8.0, delta = 1e-9)
    assertEquals(straight("binding").str, "path")
    val loop = region(json, "k/loop@0x20")
    assertEquals(loop("kind").str, "loop")
    assertEquals(loop("status").str, "executed")
    assertEqualsDouble(loop("cyclesPerIteration").num, expected = 14.0, delta = 1e-9)
    assertEquals(loop("binding").str, "path")
  }

  test("a barrier holds its warp for the cycles the target gives it") {
    def cycles(texts: Vec[String]): Double =
      region(report(recordNamed(Vec(0, 1, 2, 3), texts)), "k/loop@0x20")("cyclesPerIteration").num
    val plain = region(report(record(Vec(0, 1, 2, 3))), "k/loop@0x20")("cyclesPerIteration").num
    val one   = cycles(Vec("op0", "op1", "BAR.SYNC", "op3"))
    val two   = cycles(Vec("op0", "op1", "BAR.SYNC", "BAR.SYNC"))
    assertEqualsDouble(plain, 14.0, 1e-9)
    assertEqualsDouble(one, 39.0, 1e-9)
    assert(two >= one, s"one=$one two=$two")
  }

  test("a conditional block taken on some iterations costs between never and always") {
    val without = loopCycles(recordCounts(Vec(0 -> 4, 1 -> 4, 3 -> 4, 4 -> 4, 5 -> 1), plainGraph))
    val uneven  = loopCycles(recordCounts(Vec(0 -> 4, 1 -> 4, 2 -> 2, 3 -> 2, 4 -> 4, 5 -> 1), branchGraph))
    val always  = loopCycles(recordCounts(Vec(0 -> 4, 1 -> 4, 2 -> 4, 3 -> 4, 4 -> 4, 5 -> 1), branchGraph))
    assert(without < uneven, s"$without should be below $uneven")
    assert(uneven < always, s"$uneven should be below $always")
  }

  test("an inner loop in a region is costed from its recorded issue counts") {
    val loop = region(
      report(recordCounts(Vec(0 -> 4, 1 -> 4, 2 -> 8, 3 -> 2, 4 -> 4, 5 -> 1), nestedGraph)),
      "k/loop@0x18"
    )
    assertEquals(loop("status").str, "executed")
    assert(loop("cyclesPerIteration").num > 0.0)
  }

  test("a count above the region entry is costed") {
    val loop = region(
      report(recordCounts(Vec(0 -> 4, 1 -> 4, 2 -> 6, 3 -> 2, 4 -> 4, 5 -> 1), branchGraph)),
      "k/loop@0x18"
    )
    assertEquals(loop("status").str, "executed")
    assert(loop("cyclesPerIteration").num > 0.0)
  }

  test("a block that never executed is listed without timing") {
    val block = region(report(record(Vec(0, 1, 2, 3))), "k/block@0x30")
    assertEquals(block("status").str, "not executed")
    assertEquals(block.obj.get("cyclesPerIteration"), None)
  }

  test("an instruction without a profile entry withholds its block and names it") {
    val loop = region(report(record(Vec(0, 1, 2))), "k/loop@0x20")
    assertEquals(loop("status").str, "withheld")
    assert(loop("reason").str.contains("0x28"))
    assertEquals(loop.obj.get("cyclesPerIteration"), None)
  }

  test("an instruction without a schedule withholds its block and names it") {
    val unscheduled = record(Vec(0, 1, 2, 3), index => if (index == 2) None else estimated(index))
    val loop        = region(report(unscheduled), "k/loop@0x20")
    assertEquals(loop("status").str, "withheld")
    assert(loop("reason").str.contains("0x20"))
    assertEquals(loop.obj.get("cyclesPerIteration"), None)
  }

  test("a variable latency instruction without a table latency withholds its block and says so") {
    val variable = record(
      Vec(0, 1, 2, 3),
      index =>
        if (index == 2) Some(Schedule.Encoded(3.unsafe[Int in 0 ~ 15], Some(0.unsafe[Int in 0 ~ 5])))
        else estimated(index)
    )
    val loop = region(report(variable), "k/loop@0x20")
    assertEquals(loop("status").str, "withheld")
    assert(loop("reason").str.contains("no table latency"))
  }

  test("estimated latencies reach the output as estimates") {
    val source = region(report(record(Vec(0, 1, 2, 3))), "k/block@0x10")("source")
    assertEquals(source("kind").str, "estimate")
    assertEquals(source("detail").str, "LLVM scheduling-model estimates")
  }

  test("an unknown block label is rejected and the error lists the known labels") {
    val analysis = BlockAnalysis.of(record(Vec(0, 1, 2, 3)), Architecture.sm89).fold(fail(_), identity)
    analysis.select(Some("k/block@0x99")) match {
      case Left(error) =>
        assert(error.contains("k/block@0x10"))
        assert(error.contains("k/loop@0x20"))
        assert(error.contains("k/block@0x30"))
      case Right(_) => fail("selected an unknown label")
    }
  }

  test("a region analysed on its own costs what the full analysis gives") {
    Vec(
      "uneven" -> recordCounts(Vec(0 -> 4, 1 -> 4, 2 -> 2, 3 -> 2, 4 -> 4, 5 -> 1), branchGraph),
      "even"   -> record(Vec(0, 1, 2, 3))
    ).foreach { (kind, stream) =>
      val full = BlockAnalysis.of(stream, Architecture.sm89).fold(fail(_), identity)
      full.regions.foreach { found =>
        val alone = BlockAnalysis.region(stream, Architecture.sm89, None, found.label)
        assertEquals(alone, Right(found), kind)
      }
    }
  }

  test("only the region asked for is analysed") {
    val stream = recordCounts(Vec(0 -> 4, 1 -> 4, 2 -> 2, 3 -> 2, 4 -> 4, 5 -> 1), branchGraph)
    val full   = BlockAnalysis.of(stream, Architecture.sm89).fold(fail(_), identity)
    assert(full.regions.size > 1, full.regions.map(_.label))
    assertEquals(
      BlockAnalysis.region(stream, Architecture.sm89, None, "k/loop@0x18").map(_.label),
      Right("k/loop@0x18")
    )
  }

  test("a variable-latency producer with a table latency is analysed") {
    val texts = Vec(
      "DSETP.GEU.AND P0, PT, R12, c[3][0x8], PT;",
      "FCHK P0, R3, R2;",
      "SHFL.BFLY PT, R3, R0, 0x10, 0x1f;",
      "MUFU.RSQ R4, R4;",
      "F2F.F64.F32 R4, R4;"
    )
    val cfg       = ControlFlowGraph(Vec(Some(Vec(1)), Some(Vec(2)), Some(Vec(3)), Some(Vec(4)), None), 0)
    val addresses = Vec[Long](0x10L, 0x18L, 0x20L, 0x28L, 0x30L)
    val recorder  = ProfileRecorder()
    recorder.controlFlow("k", cfg, addresses)
    texts.zipWithIndex.foreach { (text, index) =>
      val state = State(
        index.toLong,
        text,
        Some(Schedule.Encoded(1.unsafe[Int in 0 ~ 15], writeBarrier = Some(0.unsafe[Int in 0 ~ 5]))),
        Some(Pipe.Alu)
      )
      assertEquals(recorder.instruction(at(addresses(index)), state), Right(()))
      recorder.registers(index.toLong, RegisterUse(Vec.empty, Vec.empty))
    }
    val analysis = BlockAnalysis.of(recorder.stream, Architecture.sm89).fold(fail(_), identity)
    val withheld = analysis.regions.flatMap { region =>
      region.status match {
        case BlockAnalysis.Status.Withheld(reason) => Some(s"${region.label}: $reason")
        case _                                     => None
      }
    }
    assertEquals(withheld, Vec.empty[String])
  }

  test("a region holding an asynchronous copy commit is costed as a lower bound on sm_89 alone") {
    val texts     = Vec("FFMA R4, R5, R6, R4;", "LDGDEPBAR;", "DEPBAR.LE SB0, 0x0;")
    val cfg       = ControlFlowGraph(Vec(Some(Vec(1)), Some(Vec(2)), None), 0)
    val addresses = Vec[Long](0x10L, 0x20L, 0x30L)
    val recorder  = ProfileRecorder()
    recorder.controlFlow("k", cfg, addresses)
    texts.zipWithIndex.foreach { (text, index) =>
      val barrier = Option.when(text.startsWith("LDGDEPBAR"))(0.unsafe[Int in 0 ~ 5])
      val state   = State(index.toLong, text, Some(Schedule.Encoded(1.unsafe[Int in 0 ~ 15], writeBarrier = barrier)))
      assertEquals(recorder.instruction(at(addresses(index)), state), Right(()))
      recorder.registers(index.toLong, RegisterUse(Vec.empty, Vec.empty))
    }
    def statuses(architecture: Architecture) =
      BlockAnalysis.of(recorder.stream, architecture).fold(fail(_), _.regions.map(_.status))
    statuses(Architecture.sm89) match {
      case Vec(BlockAnalysis.Status.Executed(timing)) =>
        assertEquals(timing.block.source.kind, "estimate")
        assert(timing.block.source.detail.startsWith("a lower bound"), timing.block.source)
      case other => fail(other.toString)
    }
    statuses(Architecture.sm86) match {
      case Vec(BlockAnalysis.Status.Withheld(reason)) =>
        assertEquals(reason, "variable latency at 0x20 has no table latency")
      case other => fail(other.toString)
    }
  }

  test("an irreducible graph is analysed with each cyclic component as one loop") {
    val cfg       = ControlFlowGraph(Vec(Some(Vec(1, 2)), Some(Vec(2, 3)), Some(Vec(1, 3)), None), 0)
    val addresses = Vec[Long](0x10L, 0x18L, 0x20L, 0x28L)
    val recorder  = ProfileRecorder()
    recorder.controlFlow("k", cfg, addresses)
    addresses.zipWithIndex.foreach { (address, index) =>
      val state = State(index.toLong, s"op$index", Some(Schedule.Estimated(1.unsafe[Int >= 0])))
      assertEquals(recorder.instruction(at(address), state), Right(()))
      recorder.registers(index.toLong, RegisterUse(Vec.empty, Vec.empty))
    }
    val json = report(recorder.stream)
    val loop = region(json, "k/loop@0x18")
    assertEquals(loop("status").str, "executed")
    assert(loop("cyclesPerIteration").num > 0.0)
    assertEquals(region(json, "k/block@0x10")("status").str, "executed")
  }

  test("a whole-graph component is labelled at the entry") {
    val cfg       = ControlFlowGraph(Vec(Some(Vec(1, 2)), Some(Vec(0)), Some(Vec(0, 1))), 2)
    val addresses = Vec[Long](0x10L, 0x18L, 0x20L)
    val recorder  = ProfileRecorder()
    recorder.controlFlow("k", cfg, addresses)
    addresses.zipWithIndex.foreach { (address, index) =>
      val state = State(index.toLong, s"op$index", Some(Schedule.Estimated(1.unsafe[Int >= 0])))
      assertEquals(recorder.instruction(at(address), state), Right(()))
      recorder.registers(index.toLong, RegisterUse(Vec.empty, Vec.empty))
    }
    assertEquals(region(report(recorder.stream), "k/loop@0x20")("status").str, "executed")
  }

  test("a static memory instruction without recorded accesses is analysed at an assumed first-level tier") {
    val recorder = ProfileRecorder()
    recorder.controlFlow("k", graph, addresses)
    Vec(0, 1).zipWithIndex.foreach { (index, issued) =>
      val state = State(
        issued.toLong,
        s"LDG R$index",
        Some(Schedule.Encoded(1.unsafe[Int in 0 ~ 15], writeBarrier = Some(0.unsafe[Int in 0 ~ 5]))),
        None,
        Some(Space.Global)
      )
      assertEquals(recorder.instruction(at(addresses(index)), state), Right(()))
      recorder.registers(issued.toLong, RegisterUse(Vec.empty, Vec.empty))
    }
    val block = region(report(recorder.stream), "k/block@0x10")
    assertEquals(block("status").str, "executed")
    assertEquals(block("source")("kind").str, "estimate")
    assertEqualsDouble(block("cyclesPerIteration").num, expected = 41.0, delta = 1e-9)
    assert(block("source")("detail").str.contains("39.97"), block("source"))
  }

  test("a stream without control flow graphs is rejected") {
    val recorder = ProfileRecorder()
    assertEquals(recorder.instruction(at(0x10L), State(0L, "op")), Right(()))
    assert(BlockAnalysis.of(recorder.stream, Architecture.sm89).isLeft)
  }

  private class WaveState(val issued: Long, val text: String) extends ArchitecturalState {
    def begins: Boolean   = true
    def unit: MachineUnit =
      MachineUnit(Coordinates(1, 2, 3), issued.toInt.unsafe[Int >= 0], 64.unsafe[Int >= 0], MachineUnit.State.Running)
    def subgroupSize: Int > 0                    = 64.unsafe[Int > 0]
    def eachLane(each: (Int >= 0) => Unit): Unit = (0 until 64).foreach(lane => each(lane.unsafe))
    override def schedule: Option[Schedule]      = Some(Schedule.Estimated(1.unsafe[Int >= 0]))
    override def pipe: Option[Pipe]              = Some(Pipe.Fma)
  }

  private def blockOf(architecture: Architecture, texts: Vec[String], uses: Vec[RegisterUse]): Double = {
    val count = texts.size
    val start = Vec.tabulate(count)(index => 0x10L + index * 8L)
    val graph = ControlFlowGraph(
      Vec.tabulate(count)(index => Option.when(index + 1 < count)(Vec(index + 1))),
      0
    )
    val recorder = ProfileRecorder()
    recorder.controlFlow("k", graph, start)
    texts.zipWithIndex.foreach { (text, index) =>
      val state = new WaveState(index.toLong, text)
      assertEquals(recorder.instruction(at(start(index)), state), Right(()))
      recorder.registers(index.toLong, uses(index))
    }
    BlockAnalysis.of(recorder.stream, architecture).fold(fail(_), identity).regions match {
      case Vec(region) =>
        region.status match {
          case BlockAnalysis.Status.Executed(timing) => timing.block.cyclesPerIteration
          case other                                 => fail(s"the block is not executed: $other")
        }
      case other => fail(s"not one block: ${other.map(_.label)}")
    }
  }

  private def blockCost(architecture: Architecture, text: String): Double =
    blockOf(architecture, Vec.fill(32)(text), Vec.fill(32)(RegisterUse.empty))

  private def chainCost(architecture: Architecture, text: String): Double =
    blockOf(
      architecture,
      Vec(text, text),
      Vec(RegisterUse(Vec.empty, Vec("r0")), RegisterUse(Vec("r0"), Vec.empty))
    )

  test("a block with v_fma_f32 on gfx803 costs four times its v_mad_f32 twin at the pipe rate") {
    val gfx803 = Architecture.gfx803
    val mad    = blockCost(gfx803, "v_mad_f32 v0, v0, v1, v2")
    val fma    = blockCost(gfx803, "v_fma_f32 v0, v0, v1, v2")
    assertEqualsDouble(fma, mad * 4.0, 0.7 * mad)
    assertEqualsDouble(mad, 161.0, 1e-9)
    assertEqualsDouble(fma, 544.0, 1e-9)
    val madChain = chainCost(gfx803, "v_mad_f32 v0, v0, v1, v2")
    val fmaChain = chainCost(gfx803, "v_fma_f32 v0, v0, v1, v2")
    assertEqualsDouble(madChain, 12.0, 1e-9)
    assertEqualsDouble(fmaChain, 34.0, 1e-9)
    val rate = NvidiaLatency.operandRate(gfx803, "v_fma_f32 v0, v0, v1, v2").getOrElse(fail("no v_fma_f32 rate"))
    assertEqualsDouble(rate.value, 15.8, 0.001)
    assertEquals(rate.source.kind, "probed")
    assert(rate.source.detail.contains("RX 550"), rate.source.detail)
    assert(rate.source.detail.contains("2026-12-08"), rate.source.detail)
    val gfx906 = Architecture.gfx906
    val mad906 = blockCost(gfx906, "v_mad_f32 v0, v0, v1, v2")
    val fma906 = blockCost(gfx906, "v_fma_f32 v0, v0, v1, v2")
    assertEqualsDouble(fma906, mad906, 1e-9)
    assertEqualsDouble(fma906, 128.0, 1e-9)
    val mad906Chain = chainCost(gfx906, "v_mad_f32 v0, v0, v1, v2")
    val fma906Chain = chainCost(gfx906, "v_fma_f32 v0, v0, v1, v2")
    assertEqualsDouble(mad906Chain, 8.0, 1e-9)
    assertEqualsDouble(fma906Chain, 8.0, 1e-9)
    assertEquals(NvidiaLatency.operandRate(gfx906, "v_fma_f32 v0, v0, v1, v2"), None)
  }

  test("a non-settling level stops an uneven region without simulating the later levels") {
    val counts  = Vec(4L, 4L, 2L, 2L, 4L, 1L)
    val members = Vec.from(counts.zipWithIndex.map((count, at) => BlockAnalysis.Member(0x10L + at * 8L, None, count)))
    val failed  = PipelineSimulator.Block(
      entries = Vec.empty,
      cyclesPerIteration = Double.NaN,
      binding = ProfileReport.Binding.Path,
      pressure = Vec.empty,
      source = Architecture.Source.Estimate("test"),
      steady = true,
      noise = 0.0
    )
    val calls  = new java.util.concurrent.atomic.AtomicInteger(0)
    val result = BlockAnalysis.simulated(
      Profiler.run(record(Vec(0, 1, 2, 3)), Architecture.sm89),
      BlockAnalysis.Kind.Loop,
      members,
      Vec.empty[PipelineSimulator.Op],
      None,
      Some { _ => calls.incrementAndGet(); failed }
    )
    assert(result.isLeft, result)
    assert(result.left.toOption.get.contains("did not settle"), result)
    assertEquals(calls.get(), 1)
  }
}
