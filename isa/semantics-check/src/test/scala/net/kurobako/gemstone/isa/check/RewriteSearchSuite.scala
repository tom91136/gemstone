package net.kurobako.gemstone.isa.check

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.explorer.*
import net.kurobako.gemstone.flow.Window
import net.kurobako.gemstone.isa.amdgpu.*
import net.kurobako.gemstone.isa.amdgpu.asm.*
import net.kurobako.gemstone.profile.Architecture
import net.kurobako.gemstone.profile.BlockAnalysis
import net.kurobako.gemstone.profile.HardwareLoops
import net.kurobako.gemstone.profile.PipelineSimulator
import net.kurobako.gemstone.semantics.render.Bitwuzla
import net.kurobako.gemstone.testing.*
import scala.concurrent.duration.*

class RewriteSearchSuite extends Suite {
  override def baseTimeout: FiniteDuration = 100.seconds

  private val target = WindowFixtures.calibrated
  private val kernel = "window"

  private val oneWave = AMDGPUBlockCost.Launch.Stated(32, 65536L, Some(PipelineSimulator.Placement(Vec(1, 0, 0, 0))))

  private val search   = RewriteSearch.Config(seed = 1L, budget = 3, temperature = 1.0, states = 2, limit = 8)
  private val sentence = RewriteSearch.Config(seed = 7L, budget = 6, temperature = 1.0, states = 4, limit = 4)

  private def installed(): Unit =
    assume(Bitwuzla.executable.isDefined, "no bitwuzla binary on GEMSTONE_BITWUZLA_EXE or PATH")

  private def measure(cycles: Double, noise: Double) =
    RewriteSearch.Measure(cycles, Architecture.Source.Estimate("a test"), noise)

  test("a cost difference inside the measured uncertainty of the mean is not a gain") {
    // The noises are those the simulator measures for these blocks on the typed sm_89 launch.
    assert(!RewriteSearch.gain(measure(13.25, 0.875), measure(13.06, 0.875)), "jacobi_step's MOV deletion")
    assert(!RewriteSearch.gain(measure(6.90, 2.60), measure(6.80, 2.60)), "bitPackKernel's VABSDIFF replacement")
    assert(!RewriteSearch.gain(measure(3.00, 0.25), measure(2.90, 0.25)), "a one-pass block with close finishes")
    assert(!RewriteSearch.gain(measure(3.50, 0.0833), measure(3.45, 0.25)), "the larger noise bounds the difference")
  }

  test("a deleted instruction on the critical path survives the margin") {
    assert(RewriteSearch.gain(measure(3.50, 0.0833), measure(3.25, 0.0833)), "div_kernel's MOV deletion")
    assert(RewriteSearch.gain(measure(30.0, 0.0), measure(29.0, 0.0)))
  }

  private def windows(image: Vec[Byte], size: Int, function: String = kernel): Vec[Window] =
    AMDGPUWindows.of(image, function, target, size).fold(fail(_), identity)

  private def assembly(image: Vec[Byte], function: String = kernel): Vec[String] =
    AMDGPUModel.staticCode(image, function).fold(fail(_), _._3)

  private def searchOf(
      image: Vec[Byte],
      window: Window,
      config: RewriteSearch.Config = search,
      function: String = kernel
  ) =
    RewriteSearch.amdgpu(image, function, target, window, oneWave, config) match {
      case Right(report) => report
      case Left(reason)  => fail(s"the window ${window.first}..${window.last} is not searchable: $reason")
    }

  private def holding(function: String, size: Int, mnemonic: String): Window = {
    val text = assembly(WindowFixtures.compiled, function)
    val at   = text.indexWhere(_.startsWith(mnemonic))
    windows(WindowFixtures.compiled, size, function).find(window => window.first <= at && at <= window.last)
      .getOrElse(fail(s"no window of $function holds $mnemonic: $text"))
  }

  private def validated(row: String): PipelineSimulator.Block =
    HardwareLoops.stream(HardwareLoops.gfx1036(row), warps = 1, shared = 65536L, branchBytes = 4L)
      .flatMap(BlockAnalysis.of(_, Architecture.gfx1036, oneWave.placement))
      .fold(
        fail(_),
        _.regions.find(_.kind == BlockAnalysis.Kind.Loop).map(_.status) match {
          case Some(BlockAnalysis.Status.Executed(timing)) => timing.block
          case other                                       => fail(s"no executed loop: $other")
        }
      )

  test("the unmodified loop of a validated row costs what the static view gives that row") {
    val report = searchOf(WindowFixtures.compiled, holding("ctl_f4_tail", 8, "v_fma_f32"), function = "ctl_f4_tail")
    val row    = validated("ctl_f4_tail")
    assertEquals(report.before.cycles, row.cyclesPerIteration)
    assertEquals(report.before.source, row.source)
  }

  test("a dead instruction in a validated loop is deleted as a proved rewrite at the cost of the loop without it") {
    installed()
    val window  = holding("ctl_f4_dead", 2, "v_mov_b32")
    val text    = assembly(WindowFixtures.compiled, "ctl_f4_dead")
    val report  = searchOf(WindowFixtures.compiled, window, RewriteSearch.Config.default, "ctl_f4_dead")
    val kept    = Vec.from(window.first to window.last).map(text(_)).filterNot(_.startsWith("v_mov_b32"))
    val rewrite = report.rewrites.find(_.candidate == kept).getOrElse(fail(s"no rewrite leaves $kept: $report"))
    assertEquals(rewrite.after.cycles, validated("ctl_f4_tail").cyclesPerIteration)
    assert(rewrite.after.cycles < rewrite.before.cycles, rewrite)
    assertEquals(rewrite.source, Architecture.Source.weakest(rewrite.before.source, rewrite.after.source))
    assert(rewrite.line.contains(s"(${rewrite.source.kind})"), rewrite.line)
    assert(rewrite.line.contains("shifts -4 bytes"), rewrite.line)
    println(s"[rewrite] ctl_f4_dead ${rewrite.line}")
  }

  test("a target without a calibrated model is reported, not estimated") {
    val window = AMDGPUWindows.of(WindowFixtures.loop, WindowFixtures.kernel, "gfx1030", 8).fold(fail(_), _.head)
    Vec("gfx1030", "gfx1100").foreach { name =>
      assertEquals(
        RewriteSearch.amdgpu(WindowFixtures.loop, WindowFixtures.kernel, name, window, oneWave).left.map(identity),
        Left(s"no calibrated pipeline model for $name")
      )
    }
  }

  test("a target is calibrated only by a probed branch redirect or issue order") {
    val architectures = Vec(
      Architecture.sm89,
      Architecture.gfx1036,
      Architecture.gfx1150,
      Architecture.sm120,
      Architecture.gfx906,
      Architecture.gfx1012,
      Architecture.gfx1103,
      Architecture.gfx1034,
      Architecture.sm86,
      Architecture.gfx1030
    )
    assertEquals(
      architectures.map(a => a.name -> BlockRegion.calibrated(a)),
      Vec(
        "sm_89"   -> true,
        "gfx1036" -> true,
        "gfx1150" -> true,
        "sm_120"  -> true,
        "gfx906"  -> true,
        "gfx1012" -> true,
        "gfx1103" -> true,
        "gfx1034" -> true,
        "sm_86"   -> true,
        "gfx1030" -> false
      )
    )
  }

  test("a loop that reaches memory is reported as not costed") {
    val window = holding("square_plus_one", 8, "v_fma_f32")
    val found  = RewriteSearch.amdgpu(WindowFixtures.compiled, "square_plus_one", target, window, oneWave)
    assert(found.left.exists(_.startsWith("no recorded memory traffic for ")), found)
  }

  test("a dead instruction in a loop that loads and stores is deleted as a proved rewrite under a recorded launch") {
    installed()
    val image    = WindowFixtures.stream
    val function = WindowFixtures.streaming.raw
    val text     = assembly(image, function)
    val at       = text.indexWhere(_.startsWith("v_mov_b32 v7"))
    val window   = windows(image, 2, function).find(window => window.first <= at && at <= window.last)
      .getOrElse(fail(s"no window holds the dead move: $text"))
    val stated = RewriteSearch.amdgpu(image, function, target, window, oneWave)
    assert(stated.left.exists(_.startsWith("no recorded memory traffic for ")), stated)
    def recorded(of: Vec[Byte]) =
      LaunchRecording.record(
        Language.AMDGPU,
        of,
        function,
        32,
        1,
        LaunchFixtures.arguments("buffer:4096,buffer:4096,i32:5")
      ).fold(fail(_), identity)
    val launch   = AMDGPUBlockCost.Launch.Recorded(recorded(image), oneWave.placement)
    val report   = RewriteSearch.amdgpu(image, function, target, window, launch).fold(fail(_), identity)
    val kept     = Vec.from(window.first to window.last).map(text(_)).filterNot(_.startsWith("v_mov_b32"))
    val rewrite  = report.rewrites.find(_.candidate == kept).getOrElse(fail(s"no rewrite leaves $kept: $report"))
    val relaunch = BlockAnalysis.of(recorded(WindowFixtures.streamOf("")), Architecture.gfx1036, oneWave.placement)
      .fold(fail(_), _.regions.filter(_.kind == BlockAnalysis.Kind.Loop).map(_.status))
    relaunch match {
      case Vec(BlockAnalysis.Status.Executed(timing)) =>
        assertEquals(rewrite.after.cycles, timing.block.cyclesPerIteration)
      case other => fail(s"the loop without the move is not executed: $other")
    }
    assert(rewrite.after.cycles < rewrite.before.cycles, rewrite)
    assertEquals(rewrite.source, Architecture.Source.weakest(rewrite.before.source, rewrite.after.source))
    assert(rewrite.line.contains(s"(${rewrite.source.kind})"), rewrite.line)
    assert(report.uncosted.forall(_.reason.startsWith("no recorded memory traffic")), report.uncosted)
    println(s"[rewrite] stream ${rewrite.line}")
  }

  private val recomputed: Vec[Byte] = WindowFixtures.streamOf("v_lshlrev_b32 v7, 2, v6\nv_mov_b32 v7, v7\n", "v7")

  private def recording(image: Vec[Byte], function: String) =
    AMDGPUBlockCost.Launch.Recorded(
      LaunchRecording.record(
        Language.AMDGPU,
        image,
        function,
        32,
        1,
        LaunchFixtures.arguments("buffer:4096,buffer:4096,i32:5")
      ).fold(fail(_), identity),
      oneWave.placement
    )

  private def feedingStore(image: Vec[Byte], function: String): (Window, Vec[String]) = {
    val text   = assembly(image, function)
    val first  = text.indexWhere(_.startsWith("v_lshlrev_b32 v7"))
    val last   = text.indexWhere(_.startsWith("global_store_dword"))
    val window = windows(image, 3, function).find(window => window.first <= first && last <= window.last)
      .getOrElse(fail(s"no window holds the shift, the copy and the store: $text"))
    (window, Vec.from(window.first to window.last).map(text(_)))
  }

  test("a rewrite that changes only the value a kept store writes is proved and costed under a recorded launch") {
    installed()
    val function       = WindowFixtures.streaming.raw
    val (window, code) = feedingStore(recomputed, function)
    val report         = RewriteSearch.amdgpu(recomputed, function, target, window, recording(recomputed, function))
      .fold(fail(_), identity)
    val kept  = code.filterNot(_.startsWith("v_mov_b32 v7"))
    val found = report.rewrites.find(_.candidate == kept).getOrElse(fail(s"no rewrite leaves $kept: $report"))
    assert(found.after.cycles < found.before.cycles, found)
    assert(!report.uncosted.exists(_.reason.contains("reads v7")), report.uncosted)
  }

  test("a rewrite that changes the address a kept store writes through is refused under a recorded launch") {
    val function       = WindowFixtures.streaming.raw
    val (window, code) = feedingStore(recomputed, function)
    val cost           = AMDGPUBlockCost.of(recomputed, function, target, recording(recomputed, function))
      .fold(fail(_), identity)
    assert(cost.cost(window, code).isRight)
    val valued = cost.cost(window, code.filterNot(_.startsWith("v_mov_b32 v7")))
    assert(valued.isRight, valued)
    val moved = cost.cost(window, code.init ++ Vec("v_add_nc_u32 v0, v0, 4", code.last))
    assert(moved.left.exists(_.contains("reads v0, which the rewrite changes")), moved)
  }

  test("candidates the cost refuses are listed under the reason") {
    val report = RewriteSearch.Report(
      Window(0, 1, 2, Set.empty, Set("v1")),
      seed = 1L,
      budget = 3,
      evaluated = 2,
      candidates = 0,
      wrong = 0,
      before = RewriteSearch.Measure(1.0, Architecture.Source.Estimate("a test")),
      rewrites = Vec.empty,
      uncosted = Vec(("s_nop 0", "no model"), ("s_nop 1", "no model"))
    )
    assertEquals(
      RewriteSearch.lines("fixture", report.window, Right(report)),
      Vec(
        "[rewrite] fixture 1..2 live-out=v1 candidates=0 wrong=0 rewrites=0",
        "[rewrite]   not costed candidates=2: no model"
      )
    )
  }

  private val dead: Vec[Byte] = WindowFixtures.assembled(
    """s_mov_b32 s0, 0
      |v_add_nc_u32 v2, v1, v1
      |v_add_nc_u32 v3, v1, v4
      |v_mov_b32 v5, v3
      |s_endpgm
      |""".stripMargin
  )

  private val overwritten: Vec[Byte] = WindowFixtures.assembled(
    """v_add_nc_u32 v2, v1, v4
      |v_mov_b32 v5, v2
      |s_endpgm
      |""".stripMargin
  )

  private lazy val deadWindow: Window =
    windows(dead, 3).find(_.first == 0).getOrElse(fail("no window at 0"))

  private lazy val overwrittenWindow: Window =
    windows(overwritten, 1).find(window => window.first == 0 && window.liveOut.contains("v2"))
      .getOrElse(fail("no window at 0 with v2 live out"))

  private val unobserved: Vec[Byte] = WindowFixtures.assembled(
    """v_add_nc_u32 v2, v1, v1
      |v_add_nc_u32 v3, v1, v4
      |s_endpgm
      |""".stripMargin
  )

  private lazy val unobservedWindow: Window =
    windows(unobserved, 2).find(window => window.first == 0 && window.last == 1)
      .getOrElse(fail("no window 0..1"))

  test("a fixed seed and budget prove a rewrite of a dead result with fewer model cycles") {
    installed()
    val text   = assembly(dead)
    val report = searchOf(dead, deadWindow)
    assert(report.rewrites.nonEmpty, report)
    report.rewrites.foreach { rewrite =>
      assert(rewrite.after.cycles < rewrite.before.cycles, rewrite)
      assert(rewrite.evidence.instructions.nonEmpty, rewrite)
    }
    val removed = Vec(text(0), text(2))
    assert(report.rewrites.exists(_.candidate == removed), s"no rewrite deletes ${text(1)}: ${report.rewrites}")
  }

  test("a window that leaves no write live out is deleted as a proven rewrite") {
    installed()
    val report   = searchOf(unobserved, unobservedWindow)
    val deletion = report.rewrites.find(_.candidate.isEmpty).getOrElse(fail(s"no whole-window deletion: $report"))
    assertEquals(deletion.reason, "no write is live out", deletion)
    assert(deletion.after.cycles < deletion.before.cycles, deletion)
    assert(deletion.evidence.instructions.nonEmpty, deletion)
  }

  test("a cheaper candidate that changes a live-out value is never reported") {
    installed()
    val report = searchOf(overwritten, overwrittenWindow)
    assertEquals(report.rewrites.size, 0, report)
    assert(report.wrong > 0, report)
  }

  test("proof rejects a candidate that changes a live-out value") {
    installed()
    val candidate = Vec("v_sub_nc_u32 v2, v1, v4", "v_mov_b32 v5, v2")
    RewriteSearch.prove(overwritten, kernel, target, overwrittenWindow, candidate) match {
      case Right(Proof.Result.Rejected(_, _)) => ()
      case other                              => fail(s"expected a refutation, got $other")
    }
  }

  test("the trace holds each distinct candidate once, with the proved deletion's move, opcode and gain") {
    installed()
    val text   = assembly(dead)
    val report = searchOf(dead, deadWindow)
    assertEquals(report.trials.map(_.candidate).distinct.size, report.trials.size)
    assertEquals(report.trials.count(_.cost.exists(_.isRight)), report.candidates)
    assert(report.proposed >= report.trials.size - 1, report)
    report.rewrites.foreach { rewrite =>
      val trial = report.trials.find(_.candidate == rewrite.candidate).getOrElse(fail(s"no trial of $rewrite"))
      assertEquals(trial.proved, Some(rewrite.before.cycles - rewrite.after.cycles))
    }
    val deletion = report.trials.find(_.candidate == Vec(text(0), text(2))).getOrElse(fail(s"no deletion: $report"))
    assertEquals((deletion.move, deletion.opcode), ("Delete", "v_add_nc_u32"))
    assert(deletion.proved.isDefined, deletion)
    assertEquals(report.trials.count(_.proved.isDefined), report.rewrites.size)
  }

  test("an insert the floor rules out is skipped before filtering and costing, keeping the proved rewrites") {
    installed()
    val text    = assembly(dead)
    val report  = searchOf(dead, deadWindow)
    val inserts = report.trials.filter(_.move == "Insert")
    assert(inserts.nonEmpty, report.trials.map(_.move))
    inserts.foreach { trial =>
      assert(trial.bits.isEmpty, trial)
      assert(trial.cost.isEmpty, trial)
      assertEquals(trial.nanos, 0L, trial)
    }
    val traced  = RewriteSearch.trace("dead", deadWindow, Right(report))
    val skipped = traced.filter(line => line.startsWith("[trial]") && line.contains("move=Insert"))
    assertEquals(skipped.size, inserts.size)
    skipped.foreach(line => assert(line.contains("skipped=true"), line))
    val spend = traced.find(_.startsWith("[spend]")).getOrElse(fail("no spend line"))
    val count = """skipped=(\d+)""".r.findFirstMatchIn(spend).map(_.group(1).toInt)
      .getOrElse(fail(s"no skipped count: $spend"))
    assert(count >= inserts.size, spend)
    assert(report.rewrites.exists(_.candidate == Vec(text(0), text(2))), report.rewrites)
  }

  test("a trial's opcode is read from the sequence its move was proposed on, whatever the walk accepts meanwhile") {
    installed()
    val original = assembly(dead).slice(deadWindow.first, deadWindow.last + 1)
    val report   = searchOf(dead, deadWindow, search.copy(budget = 1))
    assert(report.accepted > 0, report)
    report.trials.foreach(trial =>
      assertEquals(trial.opcode, RewriteProposal.opcode(trial.move, original, trial.candidate), trial)
    )
  }

  test("a proposal that favours deletions evaluates them first and proves the same rewrites") {
    installed()
    def example(move: String, proved: Boolean) =
      RewriteProposal.Example("k", "0..1", 0, move, "v_add_nc_u32", proved, if (proved) 1.0 else 0.0, 1.0)
    val text                                     = assembly(dead)
    val others                                   = Vec("Opcode", "Swap", "Insert", "Immediate").map(example(_, false))
    val favour                                   = RewriteProposal.fit(example("Delete", true) +: others)
    val uniform                                  = searchOf(dead, deadWindow)
    val ranked                                   = searchOf(dead, deadWindow, search.copy(proposal = favour))
    def first(report: RewriteSearch.Report): Int = report.trials.indexWhere(_.proved.isDefined)
    assertEquals(ranked.trials.head.move, "Delete")
    assert(first(ranked) < first(uniform), (ranked.trials.map(_.move), uniform.trials.map(_.move)))
    Vec(uniform, ranked).foreach(report =>
      assert(report.rewrites.exists(_.candidate == Vec(text(0), text(2))), report.rewrites)
    )
  }

  test("the same seed and budget give the same report") {
    installed()
    def rows(report: RewriteSearch.Report): Vec[(Vec[String], Vec[String], Double, String)] =
      report.rewrites.map(rewrite => (rewrite.original, rewrite.candidate, rewrite.after.cycles, rewrite.source.kind))
    val first  = searchOf(dead, deadWindow, sentence)
    val second = searchOf(dead, deadWindow, sentence)
    assertEquals(first.evaluated, second.evaluated)
    assertEquals(first.candidates, second.candidates)
    assertEquals(first.wrong, second.wrong)
    assertEquals(rows(first), rows(second))
  }

  private def withUnprintable(function: NonEmpty[String]): (Vec[Byte], Int) = {
    val image   = WindowFixtures.compiled
    val decoded = CodeObject.decode(image).fold(error => fail(error.message.raw), identity)
    val mode    = TargetMode(decoded.target.fold(error => fail(error.message.raw), identity))
    val code    = decoded.kernelCode(function).fold(error => fail(error.message.raw), identity)
    val steps   = LazyList.unfold(0) { offset =>
      Binary.decodeStatementAt(code, offset.unsafe[Int >= 0], mode).toOption.map { step =>
        ((offset, step), offset + step.size.raw)
      }
    }.toVector
    val offset = steps.collectFirst {
      case (offset, step) if step.size == 8 && Printer.render(Program(Vec(step.statement))).startsWith("v_") =>
        offset
    }.getOrElse(fail(s"no 8-byte vector instruction in ${function.raw}"))
    val form = Parser.parse("v_fmaak_f32 v5, 0x2f800000, v5, 0x2f800000")
      .fold(error => fail(error.toString), _.statements.head)
    val replacement = Binary.encodeStatement(form, mode).fold(error => fail(error.toString), identity)
    val spliced     = decoded
      .patchKernel(function, code.patch(offset, replacement, replacement.size))
      .fold(error => fail(error.message.raw), _.image)
    val printed = assembly(spliced, function.raw)
    val at      = printed.indexWhere(text => Parser.parse(text).isLeft)
    assert(at >= 0, printed)
    (spliced, at)
  }

  test("an unprintable instruction bounds the windows and leaves the others searched") {
    installed()
    val function    = WindowFixtures.streaming
    val (image, at) = withUnprintable(function)
    assert(Parser.parse(assembly(image, function.raw)(at)).isLeft, assembly(image, function.raw)(at))
    val all = windows(image, 8, function.raw)
    assert(all.forall(window => window.last < at || at < window.first), all)
    assert(all.exists(_.last < at) && all.exists(_.first > at), all)
    assert(all.exists { window =>
      RewriteSearch.amdgpu(image, function.raw, target, window, oneWave, search).isRight
    })
  }

  private val pcRelative: Vec[Byte] = WindowFixtures.assembled(
    """v_mov_b32 v1, 0
      |v_add_nc_u32 v2, v1, v1
      |v_add_nc_u32 v3, v1, v4
      |s_getpc_b64 s[0:1]
      |v_add_nc_u32 v5, v1, v4
      |v_mov_b32 v6, v5
      |v_add_nc_u32 v7, v1, v4
      |v_add_nc_u32 v8, v1, v4
      |s_endpgm
      |""".stripMargin
  )

  test("an unresolvable PC-relative anchor refuses a size-changing rewrite on either side") {
    val image = pcRelative
    val text  = assembly(image)
    val at    = text.indexWhere(_.startsWith("s_getpc_b64"))
    assert(at >= 0, text)
    val all    = windows(image, 2)
    val before = all.filter(_.last < at)
    val after  = all.filter(_.first > at)
    assert(before.nonEmpty && after.nonEmpty, all)
    val cost                               = AMDGPUBlockCost.of(image, kernel, target, oneWave).fold(fail(_), identity)
    def grown(window: Window): Vec[String] =
      Vec(text(window.first), "s_nop 0") ++ text.slice(window.first + 1, window.last + 1)
    val shifted   = cost.cost(before.head, grown(before.head))
    val unshifted = cost.cost(after.head, grown(after.head))
    assert(shifted.left.exists(_.contains("relative to the program counter")), shifted)
    assert(unshifted.left.exists(_.contains("relative to the program counter")), unshifted)
  }

  private val anchored: Vec[Byte] = WindowFixtures.assembled(
    """s_getpc_b64 s[0:1]
      |s_add_u32 s0, s0, 0x18
      |s_addc_u32 s1, s1, 0
      |v_mov_b32 v1, 0
      |v_mov_b32 v2, 0
      |v_mov_b32 v3, 0
      |v_mov_b32 v4, 0
      |s_mov_b32 s2, s0
      |s_endpgm
      |""".stripMargin
  )

  test("an anchor reaching into the code a window moves refuses that window") {
    val image = anchored
    val text  = assembly(image)
    assert(text.head.startsWith("s_getpc_b64"), text)
    val anchorAt = text.indexWhere(_.startsWith("s_getpc_b64"))
    val targetAt = text.indexWhere(_.startsWith("s_mov_b32 s2, s0"))
    assert(anchorAt < targetAt, text)
    val window = windows(image, 2).find(w => anchorAt < w.first && w.last < targetAt)
      .getOrElse(fail(s"no window between the anchor and its target: $text"))
    val cost  = AMDGPUBlockCost.of(image, kernel, target, oneWave).fold(fail(_), identity)
    val grown = Vec(text(window.first), "s_nop 0") ++ text.slice(window.first + 1, window.last + 1)
    val moved = cost.cost(window, grown)
    assert(moved.left.exists(_.contains("relative to the program counter")), moved)
  }

  private def fixture(
      name: String,
      image: Vec[Byte],
      function: String,
      size: Int,
      config: RewriteSearch.Config = RewriteSearch.Config.default
  ): Unit =
    test(s"the $name fixture reports only proved rewrites with fewer model cycles") {
      installed()
      windows(image, size, function).foreach { window =>
        val result = RewriteSearch.amdgpu(image, function, target, window, oneWave, config)
        result.foreach(_.rewrites.foreach { rewrite =>
          assert(rewrite.after.cycles < rewrite.before.cycles, rewrite)
          assert(rewrite.evidence.instructions.nonEmpty, rewrite)
        })
        RewriteSearch.lines(name, window, result).foreach(println)
      }
    }

  fixture("ctl_f4_tail", WindowFixtures.compiled, "ctl_f4_tail", 8)
  fixture("ctl_f4_dead", WindowFixtures.compiled, "ctl_f4_dead", 8)
  fixture("square_plus_one", WindowFixtures.compiled, "square_plus_one", 8, search)
}
