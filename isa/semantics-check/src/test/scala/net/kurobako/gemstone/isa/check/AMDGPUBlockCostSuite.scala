package net.kurobako.gemstone.isa.check

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.explorer.*
import net.kurobako.gemstone.flow.Window
import net.kurobako.gemstone.isa.amdgpu.Target
import net.kurobako.gemstone.profile.Architecture
import net.kurobako.gemstone.profile.BlockAnalysis
import net.kurobako.gemstone.profile.HardwareLoops
import net.kurobako.gemstone.profile.PipelineSimulator
import net.kurobako.gemstone.profile.ProfileStream
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.ArrayMemory
import net.kurobako.gemstone.vm.KernelTask
import net.kurobako.gemstone.vm.LaunchGeometry

class AMDGPUBlockCostSuite extends Suite {
  private val target   = WindowFixtures.calibrated
  private val function = "ctl_f4_tail"
  private val oneWave  = AMDGPUBlockCost.Launch.Stated(32, 65536L, Some(PipelineSimulator.Placement(Vec(1, 0, 0, 0))))

  private lazy val window: Window =
    AMDGPUWindows.of(WindowFixtures.compiled, function, target, 8).fold(fail(_), _.last)

  private lazy val text: Vec[String] = AMDGPUModel.staticCode(WindowFixtures.compiled, function)
    .fold(fail(_), _._3.slice(window.first, window.last + 1))

  private def costOf(launch: AMDGPUBlockCost.Launch, replacement: Vec[String]): AMDGPUBlockCost.Cost =
    AMDGPUBlockCost.of(WindowFixtures.compiled, function, target, launch).flatMap(_.cost(window, replacement))
      .fold(fail(_), identity)

  test("a rewrite that grows a loop past its fetch line is costed at the addresses the new layout gives") {
    val rows  = HardwareLoops.gfx1036(function)
    val added = Vec(7, 8, 9).map(n =>
      rows.head.copy(text = s"v_fma_f32 v$n, v$n, s5, s6", reads = Vec(s"v$n", "s5", "s6"), writes = Vec(s"v$n"))
    )
    val top  = rows.head.address.getOrElse(fail("the row has no address"))
    val laid = added.zipWithIndex.map((row, index) => row.copy(address = Some(top + 8L * index))) ++
      rows.map(row => row.copy(address = row.address.map(_ + 24L)))
    val expected = HardwareLoops.stream(laid, warps = 1, shared = 65536L, branchBytes = 4L)
      .flatMap(BlockAnalysis.of(_, Architecture.gfx1036, oneWave.placement))
      .fold(
        fail(_),
        _.regions.find(_.kind == BlockAnalysis.Kind.Loop).map(_.status) match {
          case Some(BlockAnalysis.Status.Executed(timing)) => timing.block.cyclesPerIteration
          case other                                       => fail(s"no executed loop: $other")
        }
      )
    val grown = costOf(oneWave, added.map(_.text) ++ text)
    assertEquals(grown.shift, 24)
    assertEquals(grown.cycles, expected)
    assert(grown.cycles - costOf(oneWave, text).cycles > 3.0, grown)
  }

  test("a launch of the loop is analysed at the cycles its static view gives") {
    val image    = ProgramListing.Image(Language.AMDGPU, WindowFixtures.compiled, None)
    val wave     = LaunchGeometry.Dimensions(32, 1, 1)
    val recorded = for {
      loaded   <- ProgramRun.load(image)
      run      <- ProgramRun.run(loaded, "ctl_f4_tail", wave, LaunchGeometry.Dimensions.One)
      analysis <- BlockAnalysis.of(run.stream, Architecture.gfx1036, oneWave.placement)
    } yield analysis.regions.filter(_.kind == BlockAnalysis.Kind.Loop).map(_.status)
    val static = costOf(AMDGPUBlockCost.Launch.Stated(32, 0L, oneWave.placement), text).cycles
    recorded match {
      case Right(Vec(BlockAnalysis.Status.Executed(timing))) => assertEquals(timing.block.cyclesPerIteration, static)
      case other                                             => fail(s"no executed loop: $other")
    }
  }

  private val trips = 5L

  private def launched(image: Vec[Byte], kernel: String, arguments: Vec[LaunchArgument] = Vec.empty): ProfileStream =
    LaunchRecording.record(Language.AMDGPU, image, kernel, 32, 1, arguments).fold(fail(_), identity)

  private def recorded(stream: ProfileStream): AMDGPUBlockCost.Launch =
    AMDGPUBlockCost.Launch.Recorded(stream, oneWave.placement)

  private def looped(stream: ProfileStream): (BlockAnalysis.Region, BlockAnalysis.Status) =
    BlockAnalysis.of(stream, Architecture.gfx1036, oneWave.placement).map(_.regions.filter(_.kind ==
      BlockAnalysis.Kind.Loop))
      .fold(
        fail(_),
        {
          case Vec(region) => region -> region.status
          case other       => fail(s"not one loop: $other")
        }
      )

  private def spanning(image: Vec[Byte], kernel: String, from: String, to: String): (Window, Vec[String]) = {
    val (graph, _, code) = AMDGPUModel.staticCode(image, kernel).fold(fail(_), identity)
    val first            = code.indexWhere(_.startsWith(from))
    val last             = code.indexWhere(_.startsWith(to))
    val block            = graph.blocks.indexWhere(block => block.first <= first && last <= block.last)
    assert(first >= 0 && last >= first && block >= 0, code)
    Window(block, first, last, Set.empty, Set.empty) -> code.slice(first, last + 1)
  }

  test("a recorded launch costs an unmodified loop that loads and stores as the dynamic view of the launch does") {
    val image            = WindowFixtures.stream
    val kernel           = WindowFixtures.streaming.raw
    val stream           = launched(image, kernel, LaunchFixtures.arguments(s"buffer:4096,buffer:4096,i32:$trips"))
    val (window, code)   = spanning(image, kernel, "v_fma_f32", "v_mov_b32 v7")
    val (region, status) = looped(stream)
    assertEquals(region.members.map(_.issues).distinct, Vec(trips))
    val stated = AMDGPUBlockCost.of(image, kernel, target, oneWave).flatMap(_.cost(window, code))
    assert(stated.left.exists(_.startsWith("no recorded memory traffic for s_load_dword")), stated)
    val cost = AMDGPUBlockCost.of(image, kernel, target, recorded(stream)).flatMap(_.cost(window, code))
    status match {
      case BlockAnalysis.Status.Executed(timing) =>
        assertEquals(cost, Right(AMDGPUBlockCost.Cost(timing.block.cyclesPerIteration, timing.block.source, 0)))
      case other => fail(s"the loop is not executed: $other")
    }
  }

  test("a load re-reading one line is charged the tier of its footprint, not the traffic it moved") {
    val source =
      """s_load_dword s16, s[4:5], 0x10
        |s_load_dwordx4 s[0:3], s[4:5], 0x0
        |s_waitcnt lgkmcnt(0)
        |loop:
        |s_load_dwordx8 s[8:15], s[0:1], 0x0
        |s_waitcnt lgkmcnt(0)
        |v_fma_f32 v6, v6, s8, s6
        |global_store_dword v0, v6, s[2:3]
        |s_add_i32 s16, s16, -1
        |s_cmp_lg_u32 s16, 0
        |s_cbranch_scc1 loop
        |s_endpgm
        |""".stripMargin
    val image          = WindowFixtures.assembled(source, WindowFixtures.streaming)
    val kernel         = WindowFixtures.streaming.raw
    val arguments      = LaunchFixtures.arguments("buffer:4096,buffer:4096,i32:16384")
    val stream         = launched(image, kernel, arguments)
    val (window, code) = spanning(image, kernel, "s_load_dwordx8", "s_cbranch_scc1")
    val cost           = AMDGPUBlockCost.of(image, kernel, target, recorded(stream)).flatMap(_.cost(window, code))
    val l2             = Architecture.gfx1036.latency.l2.getOrElse(fail("no l2 latency")).value
    cost match {
      case Right(found) => assert(found.cycles < l2, s"${found.cycles} cycles against the L2 latency $l2")
      case Left(reason) => fail(reason)
    }
  }

  test("a dependent load chain costs the probed tier latency of its working set") {
    val image          = WindowFixtures.compiled
    val kernel         = WindowFixtures.streaming.raw
    val arguments      = LaunchFixtures.arguments("buffer:32768,buffer:32768,i32:8192")
    val stream         = launched(image, kernel, arguments)
    val (window, code) = spanning(image, kernel, "s_load_dwordx8", "s_cbranch_scc0")
    val cost           = AMDGPUBlockCost.of(image, kernel, target, recorded(stream)).flatMap(_.cost(window, code))
    val l2             = Architecture.gfx1036.latency.l2.getOrElse(fail("no l2 latency")).value
    cost match {
      case Right(found) => assert(found.cycles >= l2, s"${found.cycles} cycles against the L2 latency $l2")
      case Left(reason) => fail(reason)
    }
  }

  test("a launch of a kernel with hidden arguments takes a value for each explicit parameter") {
    assert(LaunchRecording.record(
      Language.AMDGPU,
      WindowFixtures.hidden,
      "hidden_args",
      32,
      1,
      LaunchFixtures.arguments("buffer:4096,buffer:4096,i32:5")
    ).isRight)
  }

  test("a rewrite of a recorded loop costs what a launch of the rewritten kernel records") {
    val image          = WindowFixtures.stream
    val kernel         = WindowFixtures.streaming.raw
    val arguments      = LaunchFixtures.arguments(s"buffer:4096,buffer:4096,i32:$trips")
    val (window, code) = spanning(image, kernel, "v_fma_f32", "v_mov_b32 v7")
    val cost           =
      AMDGPUBlockCost.of(image, kernel, target, recorded(launched(image, kernel, arguments))).fold(fail(_), identity)
    Vec("" -> -4, "v_mov_b32 v7, v6\n" -> 0, "v_mov_b32 v7, v5\nv_mov_b32 v7, v6\n" -> 4).foreach { (tail, shift) =>
      val replacement = code.init ++ Vec.from(tail.linesIterator)
      looped(launched(WindowFixtures.streamOf(tail), kernel, arguments))._2 match {
        case BlockAnalysis.Status.Executed(timing) =>
          assertEquals(
            cost.cost(window, replacement),
            Right(AMDGPUBlockCost.Cost(timing.block.cyclesPerIteration, timing.block.source, shift)),
            replacement
          )
        case other => fail(s"the loop ending $tail is not executed: $other")
      }
    }
  }

  test("deleting the instruction that hides a hazard costs the s_nop the rewrite now needs") {
    val kernel = WindowFixtures.streaming
    val image  = WindowFixtures.assembled(
      """s_load_dwordx4 s[0:3], s[4:5], 0x0
        |s_load_dword s8, s[4:5], 0x10
        |v_mov_b32 v0, 0
        |s_waitcnt lgkmcnt(0)
        |loop:
        |v_mov_b32 v0, s0
        |v_mov_b32 v1, s1
        |global_atomic_fmin v[0:1], v2, off
        |v_mov_b32 v3, 0
        |s_denorm_mode 0
        |s_add_i32 s8, s8, -1
        |s_cmp_lg_u32 s8, 0
        |s_cbranch_scc1 loop
        |s_endpgm
        |""".stripMargin,
      kernel
    )
    val arguments        = LaunchFixtures.arguments("buffer:4096,buffer:4096,i32:5")
    val stream           = launched(image, kernel.raw, arguments)
    val (graph, _, code) = AMDGPUModel.staticCode(image, kernel.raw).fold(fail(_), identity)
    val at               = code.indexWhere(_.startsWith("v_mov_b32 v3"))
    val block            = graph.blocks.indexWhere(home => home.first <= at && at <= home.last)
    assert(at >= 0 && block >= 0, code)
    val window = Window(block, at, at, Set.empty, Set.empty)
    val cost   = AMDGPUBlockCost.of(image, kernel, target, recorded(stream)).fold(fail(_), identity)
    val kept   = cost.cost(window, Vec(code(at))).fold(fail(_), identity)
    val gone   = cost.cost(window, Vec.empty).fold(fail(_), identity)
    val atomic = "global_atomic_fmin v[0:1], v2, off"
    val moved  = "v_mov_b32 v3, 0"
    val mode   = "s_denorm_mode 0"
    assertEquals(
      AMDGPUBlockCost.hazardWaitStates(Vec(atomic, moved, mode), Vec(atomic, mode), Target("gfx1036")),
      Right(3)
    )
    assertEquals(
      AMDGPUBlockCost.hazardWaitStates(Vec(atomic, moved, mode), Vec(atomic, moved, mode), Target("gfx1036")),
      Right(0)
    )
    assert(gone.cycles - kept.cycles >= 2, s"$gone against $kept")
  }

  test("a rewrite whose memory instructions the recorded launch does not cover is refused with the reason") {
    val image          = WindowFixtures.stream
    val kernel         = WindowFixtures.streaming.raw
    val stream         = launched(image, kernel, LaunchFixtures.arguments(s"buffer:4096,buffer:4096,i32:$trips"))
    val (window, code) = spanning(image, kernel, "s_add_u32 s0", "s_load_dword s9")
    val cost           = AMDGPUBlockCost.of(image, kernel, target, recorded(stream)).fold(fail(_), identity)
    val whole          = cost.cost(window, code)
    assert(whole.isRight, whole)
    val changed = cost.cost(window, code.init :+ "s_load_dword s9, s[0:1], 0x4")
    assert(changed.left.exists(_.startsWith("no recorded memory traffic for s_load_dword s9")), changed)
    val moved = cost.cost(window, "s_add_u32 s0, s0, 8" +: code.tail)
    assert(moved.left.exists(_.contains("reads s0, s1, which the rewrite changes")), moved)
    val masked = cost.cost(window, "s_mov_b32 exec_lo, s6" +: code)
    assert(masked.left.exists(_.contains("writes the lane mask")), masked)
    val deleted = cost.cost(window, code.init)
    assert(deleted.isRight, deleted)
  }

  test("a loop with two paths is costed whether the recorded launch issues its blocks evenly or unevenly") {
    val kernel                                                   = "window"
    def costOf(image: Vec[Byte], launch: AMDGPUBlockCost.Launch) = {
      val (window, code) = spanning(image, kernel, "v_fma_f32", "v_fma_f32")
      AMDGPUBlockCost.of(image, kernel, target, launch).flatMap(_.cost(window, code))
    }
    val even   = WindowFixtures.branching(trips = 6, skipped = 100)
    val stream = launched(even, kernel)
    val stated = costOf(even, oneWave)
    assert(stated.left.exists(_.endsWith("has more than one path and no recorded issue counts")), stated)
    looped(stream)._2 match {
      case BlockAnalysis.Status.Executed(timing) =>
        assertEquals(costOf(even, recorded(stream)).map(_.cycles), Right(timing.block.cyclesPerIteration))
      case other => fail(s"the loop is not executed: $other")
    }
    val uneven     = WindowFixtures.branching(trips = 6, skipped = 2)
    val unevenCost = costOf(uneven, recorded(launched(uneven, kernel)))
    assert(unevenCost.isRight, unevenCost)
  }

  test("a rewrite that needs more registers is costed at the residency they leave") {
    val resident = AMDGPUBlockCost.Launch.Stated(32, 0L, None)
    val within   = costOf(resident, text :+ "v_mov_b32 v7, v5")
    val beyond   = costOf(resident, text :+ "v_mov_b32 v255, v5")
    assertEquals(within.shift, beyond.shift)
    assert(beyond.cycles > within.cycles, s"$within against $beyond")
  }

  test("a rewrite is emitted as a code object that runs to the same outputs") {
    val image          = WindowFixtures.stream
    val kernel         = WindowFixtures.streaming.raw
    val arguments      = LaunchFixtures.arguments(s"buffer:4096,buffer:4096,i32:$trips")
    val (window, code) = spanning(image, kernel, "v_fma_f32", "v_mov_b32 v7")
    val cost           =
      AMDGPUBlockCost.of(image, kernel, target, recorded(launched(image, kernel, arguments))).fold(fail(_), identity)
    val replacement = code.take(1) ++ Vec("s_nop 0") ++ code.drop(1)
    val emitted     = cost.rewritten(window, replacement).fold(fail(_), identity)
    val text        = AMDGPUModel.staticCode(emitted, kernel).fold(fail(_), _._3)
    assertEquals(text.slice(window.first, window.first + replacement.size), replacement)
    assertEquals(outputs(emitted, kernel, arguments), outputs(image, kernel, arguments))
  }

  private def outputs(image: Vec[Byte], kernel: String, values: Vec[LaunchArgument]): Vec[Vec[Byte]] = {
    val memory = ArrayMemory()
    val bound  = LaunchRecording.bind(Language.AMDGPU, image, kernel, memory, values).fold(fail(_), identity)
    val loaded = ProgramRun.load(ProgramListing.Image(Language.AMDGPU, image, None)).fold(fail(_), identity)
    try {
      val run = ProgramRun.runWithArguments(
        loaded,
        kernel.unsafe[NonEmpty[String]],
        LaunchGeometry.Dimensions(32, 1, 1),
        LaunchGeometry.Dimensions(1, 1, 1),
        memory,
        bound
      ).fold(fail(_), identity)
      assert(run.failure.isEmpty, run.failure)
      bound.collect { case KernelTask.Argument.Memory(region, _, Some(size)) =>
        memory.read(region, 0L, size.raw.toInt.unsafe[Int >= 0]).fold(error => fail(error.message.raw), identity)
      }
    } finally loaded.close()
  }

  test("an instruction that does nothing never costs a block less") {
    val kernel    = "clover_flux"
    val image     = WindowFixtures.flux
    val arguments = LaunchFixtures.arguments(Vec.fill(8)("buffer:1048576").mkString(",") + ",i32:256,i32:16,f64:1.0")
    val stream    = LaunchRecording.record(Language.AMDGPU, image, kernel, 128, 2, arguments).fold(fail(_), identity)
    val cost      = AMDGPUBlockCost.of(image, kernel, target, AMDGPUBlockCost.Launch.Recorded(stream, None))
      .fold(fail(_), identity)
    val region =
      AMDGPUWindows.of(image, kernel, target, 8).fold(fail(_), identity).find(w => w.first == 22 && w.last == 29)
        .getOrElse(fail("no window"))
    val code     = AMDGPUModel.staticCode(image, kernel).fold(fail(_), _._3.slice(region.first, region.last + 1))
    val original = cost.cost(region, code).fold(fail(_), _.cycles)
    (0 to code.size).foreach { at =>
      val grown = cost.cost(region, code.take(at) ++ Vec("s_cmp_ge_u32 s8, s14") ++ code.drop(at))
        .fold(fail(_), _.cycles)
      assert(grown >= original, s"a dead instruction at $at costs $grown against $original")
    }
  }

  test("a rewrite is charged the hazard nops it needs, and refused when the model cannot describe the block") {
    val gfx1036 = Target("gfx1036")
    val atomic  = "global_atomic_fmin v[0:1], v2, off"
    assertEquals(
      AMDGPUBlockCost.hazardWaitStates(Vec(atomic), Vec(atomic, "s_denorm_mode 0"), gfx1036),
      Right(3)
    )
    assertEquals(
      AMDGPUBlockCost.hazardWaitStates(
        Vec(atomic, "s_mov_b32 s0, 0"),
        Vec(atomic, "s_mov_b32 s0, 0", "s_denorm_mode 0"),
        gfx1036
      ),
      Right(2)
    )
    assertEquals(
      AMDGPUBlockCost.hazardWaitStates(Vec("s_mov_b32 s0, 0"), Vec("s_mov_b32 s0, 0", "s_denorm_mode 0"), gfx1036),
      Right(0)
    )
    assertEquals(
      AMDGPUBlockCost.hazardWaitStates(
        Vec(atomic),
        Vec(atomic, "s_mov_b32 s0, 0", "s_mov_b32 s1, 0", "s_mov_b32 s2, 0", "s_denorm_mode 0"),
        gfx1036
      ),
      Right(0)
    )
    val refused =
      AMDGPUBlockCost.hazardWaitStates(Vec("s_mov_b32 s0, 0"), Vec("global_atomic_fmin v[0:1], v2, off glc"), gfx1036)
    assert(refused.left.exists(_.contains("has no encoding for gfx1036")), refused)
  }
}
