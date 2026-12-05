package net.kurobako.gemstone.isa.ptx

import execution.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.nvidia.VMIR.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.*
import net.kurobako.gemstone.vm.LaunchGeometry.*

class ConcurrencyScheduleSuite extends Suite with ConcurrencyScheduleKernels {

  private val kernelSource =
    """.version 7.0
      |.target sm_70
      |.address_size 64
      |.visible .entry race_kernel(.param .u64 out) {
      |  .reg .u64 %out_addr;
      |  .reg .u32 %tid;
      |  .reg .pred %p;
      |  ld.param.u64 %out_addr, [out];
      |  mov.u32 %tid, %tid.x;
      |  setp.ge.u32 %p, %tid, 32;
      |  @%p bra WARP1;
      |WARP0:
      |  st.global.u32 [%out_addr], 100;
      |  bra.uni FINISH;
      |WARP1:
      |  st.global.u32 [%out_addr], 200;
      |  bra.uni FINISH;
      |FINISH:
      |  ret;
      |}""".stripMargin

  private val orderSource =
    """.version 7.0
      |.target sm_70
      |.address_size 64
      |.visible .entry order_kernel(.param .u64 out) {
      |  .reg .u64 %out_addr;
      |  .reg .u32 %tid, %value, %next;
      |  .reg .pred %p;
      |  ld.param.u64 %out_addr, [out];
      |  mov.u32 %tid, %tid.x;
      |  setp.ge.u32 %p, %tid, 32;
      |  @%p bra WARP1;
      |WARP0:
      |  ld.global.u32 %value, [%out_addr];
      |  mul.lo.u32 %next, %value, 2;
      |  st.global.u32 [%out_addr], %next;
      |  bra.uni FINISH;
      |WARP1:
      |  ld.global.u32 %value, [%out_addr];
      |  mul.lo.u32 %next, %value, 2;
      |  add.u32 %next, %next, 1;
      |  st.global.u32 [%out_addr], %next;
      |  bra.uni FINISH;
      |FINISH:
      |  ret;
      |}""".stripMargin

  private def runWithSchedule(schedule: ConcurrencySchedule): Int =
    run(kernelSource, schedule)

  private def run(source: String, schedule: ConcurrencySchedule): Int = {
    val kernel = compileKernel(source)
    val memory = DeviceMemory(64)
    val result = execute(
      kernel,
      blocks = 1,
      threads = 64,
      arguments = Map(("out": NonEmpty[String]) -> Argument.fromLong(memory.start.raw)),
      memory = memory,
      schedule = schedule
    )
    assertEquals(result, Right(()))
    memory.readInt32(memory.start).toOption.get
  }

  test("cohort order in workgroup changes with seed and reproduces under same seed and fixed default") {
    val fixed    = runWithSchedule(ConcurrencySchedule.Fixed)
    val outcomes = (0L until 8L).map(seed => runWithSchedule(ConcurrencySchedule.Random(seed)))

    assertEquals(outcomes, (0L until 8L).map(seed => runWithSchedule(ConcurrencySchedule.Random(seed))))
    assertEquals(outcomes.toSet, Set(100, 200))
    assert(outcomes.contains(fixed))
  }

  private def cells(source: String, schedule: ConcurrencySchedule): (Int, Int) = {
    val kernel = compileKernel(source)
    val memory = DeviceMemory(64)
    val result = execute(
      kernel,
      blocks = 1,
      threads = 64,
      arguments = Map(("out": NonEmpty[String]) -> Argument.fromLong(memory.start.raw)),
      memory = memory,
      schedule = schedule
    )
    assertEquals(result, Right(()))
    (memory.readInt32(memory.start).toOption.get, memory.readInt32(memory.start.offset(4L)).toOption.get)
  }

  test("an unsynchronised counter loses an update under some seeded schedules and repeats under one seed") {
    val counts = (0L until 16L).map(seed => cells(counterSource, ConcurrencySchedule.Random(seed))._1)
    assert(counts.contains(1), s"no seed lost an update: $counts")
    assertEquals(counts, (0L until 16L).map(seed => cells(counterSource, ConcurrencySchedule.Random(seed))._1))
    assert(cells(counterSource, ConcurrencySchedule.Fixed)._1 >= 1)
  }

  test("PCT finds an ordering bug of depth two that random seeds rarely find") {
    val source                                                  = depthTwoSource(12)
    def found(schedule: Long => ConcurrencySchedule): Seq[Long] = (0L until 400L).filter(seed =>
      cells(source, schedule(seed))._2 == 1
    )
    val random = found(ConcurrencySchedule.Random(_))
    val pct    = found(ConcurrencySchedule.Pct(_, 2))
    assert(pct.nonEmpty, "PCT found no seed in 400")
    assert(pct.size > random.size, s"PCT found ${pct.size} seeds, random ${random.size}")
    assertEquals(pct, found(ConcurrencySchedule.Pct(_, 2)))
    assertEquals(cells(source, ConcurrencySchedule.Fixed)._2, 0)
  }

  test("warps that wait on a named barrier until one warp arrives never report a hang under any seed") {
    val source = """.version 7.0
      |.target sm_70
      |.address_size 64
      |.visible .entry named(.param .u64 out) {
      |  .reg .u64 %out_addr;
      |  .reg .u32 %tid, %value;
      |  .reg .pred %p;
      |  ld.param.u64 %out_addr, [out];
      |  mov.u32 %tid, %tid.x;
      |  setp.ge.u32 %p, %tid, 32;
      |  @%p bra WAIT;
      |  ld.global.u32 %value, [%out_addr];
      |  add.u32 %value, %value, 1;
      |  st.global.u32 [%out_addr], %value;
      |  bar.arrive 1, 128;
      |  bra.uni FINISH;
      |WAIT:
      |  bar.sync 1, 128;
      |FINISH:
      |  ret;
      |}""".stripMargin
    val kernel = compileKernel(source)
    for {
      seed <- 0L until 32L
      make <- Seq[Long => ConcurrencySchedule](ConcurrencySchedule.Random(_), ConcurrencySchedule.Pct(_, 3))
    } {
      val memory = DeviceMemory(64)
      assertEquals(
        execute(
          kernel,
          blocks = 1,
          threads = 128,
          arguments = Map(("out": NonEmpty[String]) -> Argument.fromLong(memory.start.raw)),
          memory = memory,
          schedule = make(seed)
        ),
        Right(()),
        s"seed $seed"
      )
    }
  }

  test("one seeded schedule repeats the same launch in one process") {
    val schedule = ConcurrencySchedule.Random(1L)
    val first    = run(orderSource, schedule)
    val repeats  = (1 to 8).map(_ => run(orderSource, schedule))
    assert(repeats.forall(_ == first), s"launch order changed between launches: $first then $repeats")
  }

  test("workgroup order changes with seed and reproduces under the same seed") {
    val fixed    = workgroupOrder(ConcurrencySchedule.Fixed)
    val seed0    = workgroupOrder(ConcurrencySchedule.Random(0L))
    val repeated = ConcurrencySchedule.Random(1L)
    val seed1    = workgroupOrder(repeated)
    val again    = workgroupOrder(repeated)

    assertEquals(seed1, again)
    assertNotEquals(seed0, seed1)
    assert(fixed == seed0 || fixed == seed1)
  }

  test("a cooperative launch with a grid barrier completes under several seeds") {
    val source = """.version 8.0
      |.target sm_80
      |.address_size 64
      |.visible .entry grid_sync(.param .u64 out) {
      |  .reg .pred %p<4>;
      |  .reg .b32 %r<16>;
      |  .reg .b64 %rd<10>;
      |  ld.param.u64 %rd0, [out];
      |  mov.u32 %r0, %envreg2;
      |  mov.u32 %r1, %envreg1;
      |  cvt.u64.u32 %rd1, %r0;
      |  cvt.u64.u32 %rd2, %r1;
      |  shl.b64 %rd2, %rd2, 32;
      |  or.b64 %rd1, %rd1, %rd2;
      |  mov.u32 %r2, %ctaid.x;
      |  mov.u32 %r3, %ntid.x;
      |  mov.u32 %r4, %tid.x;
      |  mov.u32 %r5, %nctaid.x;
      |  mad.lo.u32 %r6, %r2, %r3, %r4;
      |  mul.lo.u32 %r7, %r5, %r3;
      |  mul.wide.u32 %rd3, %r6, 4;
      |  add.u64 %rd4, %rd0, %rd3;
      |  mov.u32 %r8, 1;
      |  st.global.u32 [%rd4], %r8;
      |  add.u64 %rd5, %rd1, 4;
      |  setp.ne.u32 %p1, %r4, 0;
      |  setp.eq.u32 %p2, %r2, 0;
      |  sub.u32 %r9, 0x80000001, %r5;
      |  selp.u32 %r10, %r9, 1, %p2;
      |  bar.sync 0;
      |  @%p1 bra AFTER;
      |  atom.add.release.gpu.u32 %r11, [%rd5], %r10;
      |SPIN:
      |  ld.acquire.gpu.u32 %r12, [%rd5];
      |  xor.b32 %r13, %r12, %r11;
      |  setp.gt.s32 %p3, %r13, -1;
      |  @%p3 bra SPIN;
      |AFTER:
      |  bar.sync 0;
      |  add.u32 %r14, %r6, 1;
      |  rem.u32 %r14, %r14, %r7;
      |  mul.wide.u32 %rd6, %r14, 4;
      |  add.u64 %rd7, %rd0, %rd6;
      |  ld.global.u32 %r15, [%rd7];
      |  ld.global.u32 %r8, [%rd4];
      |  add.u32 %r8, %r8, %r15;
      |  add.u64 %rd8, %rd4, 800;
      |  st.global.u32 [%rd8], %r8;
      |  ret;
      |}""".stripMargin
    for {
      seed <- 0L to 3L
      make <- Seq[Long => ConcurrencySchedule](ConcurrencySchedule.Random(_), ConcurrencySchedule.Pct(_, 3))
    } {
      val (result, memory) = launch(source, 3, 8, make(seed), cooperative = true)
      assertEquals(result, Right(()))
      assertEquals(memory.words(800L, 24), Vec.fill(24)(2L))
    }
  }

  test("a workgroup spinning on a flag another sets completes under several seeds") {
    for {
      seed <- 0L to 3L
      make <- Seq[Long => ConcurrencySchedule](ConcurrencySchedule.Random(_), ConcurrencySchedule.Pct(_, 3))
    } {
      val (result, memory) = launch(spinSource, 2, 1, make(seed))
      assertEquals(result, Right(()))
      assertEquals(memory.ints(4L, 1), Vec(1))
    }
  }

  private val residentSource = """.version 8.0
    |.target sm_80
    |.address_size 64
    |.visible .entry resident(.param .u64 out) {
    |  .reg .b32 %r<5>;
    |  .reg .b64 %rd<2>;
    |  .reg .pred %p;
    |  ld.param.u64 %rd0, [out];
    |  atom.global.add.u32 %r0, [%rd0], 1;
    |  add.u32 %r1, %r0, 1;
    |  atom.global.max.u32 %r2, [%rd0+4], %r1;
    |  mov.u32 %r4, 0;
    |LOOP:
    |  add.u32 %r4, %r4, 1;
    |  setp.lt.u32 %p, %r4, 100;
    |  @%p bra LOOP;
    |  atom.global.add.u32 %r3, [%rd0], 0xffffffff;
    |  ret;
    |}""".stripMargin

  test("a seeded launch keeps no more workgroups resident than a processor holds") {
    val groups: Int > 0 = 512
    for (make <- Seq[Long => ConcurrencySchedule](ConcurrencySchedule.Random(_), ConcurrencySchedule.Pct(_, 3))) {
      val (result, memory) = launch(residentSource, groups, 1, make(5L))
      assertEquals(result, Right(()))
      val (live, peak) = (memory.ints(0L, 1).head, memory.ints(4L, 1).head)
      assertEquals(live, 0)
      assert(peak > 1 && peak <= Residents.Window, s"$peak of $groups workgroups were resident at once")
    }
  }

  private val plantedSource = """.version 8.0
    |.target sm_80
    |.address_size 64
    |.visible .entry planted(.param .u64 data, .param .u64 ticket) {
    |  .shared .align 4 .b8 buf[64];
    |  .reg .u64 %d, %t, %a, %b, %o;
    |  .reg .u32 %old, %k, %flag, %off, %v;
    |  ld.param.u64 %d, [data];
    |  ld.param.u64 %t, [ticket];
    |  atom.global.add.u32 %old, [%t], 1;
    |  min.u32 %k, %old, 200;
    |  mul.wide.u32 %a, %k, 4;
    |  add.u64 %a, %d, %a;
    |  st.global.u32 [%a], %old;
    |  mov.u64 %b, buf;
    |  st.shared.u32 [%b], %k;
    |  add.u32 %flag, %k, 56;
    |  shr.u32 %flag, %flag, 8;
    |  shl.b32 %off, %flag, 5;
    |  cvt.u64.u32 %o, %off;
    |  add.u64 %b, %b, %o;
    |  ld.shared.u32 %v, [%b];
    |  ret;
    |}""".stripMargin

  test("a seeded launch of more workgroups than are resident still checks races and strict reads in late groups") {
    val races  = RaceMonitor(_ => Right(()))
    val strict = StrictMonitor(_ => Right(()))
    val memory = DeviceMemory(4096)
    assertEquals(
      execute(
        compileKernel(plantedSource),
        256,
        1,
        Map(
          ("data": NonEmpty[String])   -> Argument.fromLong(memory.start.raw),
          ("ticket": NonEmpty[String]) -> Argument.fromLong(memory.start.raw + 2048L)
        ),
        memory,
        TaskControl(races = Some(races), strict = Some(strict)),
        schedule = ConcurrencySchedule.Random(3L)
      ),
      Right(())
    )
    val late = (group: Option[Coordinates]) => group.exists(_.x.raw > Residents.Window)
    assert(
      races.reports.exists(race => late(race.first.group) && late(race.second.group)),
      races.reports.map(_.describe).toString
    )
    assert(
      strict.reports.exists(finding =>
        finding.kind == StrictMonitor.Kind.Uninitialised && finding.group.x.raw > Residents.Window
      ),
      strict.reports.map(_.describe).toString
    )
  }

  private val chainSource = """.version 8.0
    |.target sm_80
    |.address_size 64
    |.visible .entry chain(.param .u64 flag) {
    |  .reg .u64 %f;
    |  .reg .u32 %old;
    |  ld.param.u64 %f, [flag];
    |  atom.add.acq_rel.gpu.u32 %old, [%f], 1;
    |  ret;
    |}""".stripMargin

  test("a seeded chain of release and acquire atomics frees each retired workgroup's clocks") {
    val races  = RaceMonitor(_ => Right(()))
    val memory = DeviceMemory(64)
    assertEquals(
      execute(
        compileKernel(chainSource),
        2048,
        1,
        Map(("flag": NonEmpty[String]) -> Argument.fromLong(memory.start.raw)),
        memory,
        TaskControl(races = Some(races)),
        schedule = ConcurrencySchedule.Random(3L)
      ),
      Right(())
    )
    assertEquals(races.reports.map(_.describe), Vector.empty)
    assert(races.globalBytes > 32L * 2048L, s"${races.globalBytes}")
    assert(races.globalBytes < 16L * 1024L * 1024L, s"${races.globalBytes}")
  }

  test("a seeded launch keeps explicit 1x1x1 cluster addressing") {
    val source = """.version 8.0
      |.target sm_90
      |.address_size 64
      |.visible .entry explicit(.param .u64 out) {
      |  .reg .pred %p;
      |  .reg .b32 %r;
      |  .reg .b64 %rd;
      |  ld.param.u64 %rd, [out];
      |  mov.pred %p, %is_explicit_cluster;
      |  selp.u32 %r, 1, 0, %p;
      |  st.global.u32 [%rd], %r;
      |  ret;
      |}""".stripMargin
    val (result, memory) = launch(source, 1, 1, ConcurrencySchedule.Random(7L), cluster = Some(Dimensions.One))
    assertEquals(result, Right(()))
    assertEquals(memory.ints(0L, 1), Vec(1))
  }

  private def sharedExchange(barrier: String): String =
    Vector(
      ".version 8.0",
      ".target sm_80",
      ".address_size 64",
      ".visible .entry reduce(.param .u64 out) {",
      ".shared .align 4 .b8 buf[256];",
      ".reg .u64 %out,%base,%offset,%addr;",
      ".reg .u32 %tid,%value,%other;",
      ".reg .pred %p;",
      "ld.param.u64 %out,[out];",
      "mov.u32 %tid,%tid.x;",
      "mov.u64 %base,buf;",
      "mul.wide.u32 %offset,%tid,4;",
      "add.u64 %addr,%base,%offset;",
      "add.u32 %value,%tid,1;",
      "st.shared.u32 [%addr],%value;",
      barrier,
      "setp.ge.u32 %p,%tid,32;",
      "@%p bra DONE;",
      "ld.shared.u32 %other,[%addr+128];",
      "add.u32 %value,%value,%other;",
      "st.global.u32 [%out],%value;",
      "DONE:",
      "ret;",
      "}"
    ).mkString("\n")

  private def raceReports(schedule: ConcurrencySchedule, source: String): Vector[String] = {
    val checked = RaceMonitor(_ => Right(()))
    val memory  = DeviceMemory(16)
    assertEquals(
      execute(
        compileKernel(source),
        1,
        64,
        Map(("out": NonEmpty[String]) -> Argument.fromLong(memory.start.raw)),
        memory,
        TaskControl(races = Some(checked)),
        schedule = schedule
      ),
      Right(())
    )
    checked.reports.map(_.describe).toVector
  }

  test("race checking under a pct schedule reports an unordered shared exchange and not one behind a barrier") {
    for (seed <- 0L until 16L) {
      assert(
        raceReports(ConcurrencySchedule.Pct(seed, 2), sharedExchange("")).nonEmpty,
        s"seed $seed: no race reported"
      )
      assertEquals(
        raceReports(ConcurrencySchedule.Pct(seed, 2), sharedExchange("bar.sync 0;")),
        Vector.empty[String]
      )
    }
  }
}
