package net.kurobako.gemstone.isa.ptx

import execution.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.nvidia.VMIR.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.*

class WarpRaceSuite extends Suite {

  private def prologue(target: String): Vector[String] = Vector(
    ".version 8.0",
    s".target $target",
    ".address_size 64",
    ".visible .entry exchange(.param .u64 out) {",
    ".shared .align 4 .b8 buf[256];",
    ".reg .u64 %out,%base,%offset,%addr,%peer,%dest;",
    ".reg .u32 %tid,%value,%other,%shuffled;",
    ".reg .pred %p,%q;",
    "ld.param.u64 %out,[out];",
    "mov.u32 %tid,%tid.x;",
    "mov.u64 %base,buf;",
    "mul.wide.u32 %offset,%tid,4;",
    "add.u64 %addr,%base,%offset;",
    "sub.u64 %peer,%addr,64;",
    "add.u64 %dest,%out,%offset;",
    "add.u32 %value,%tid,1;",
    "mov.u32 %other,0;",
    "setp.ge.u32 %q,%tid,16;"
  )

  private val epilogue = Vector("DONE:", "st.global.u32 [%dest],%other;", "ret;", "}")

  /** The low half-warp stores, the warp joins, `sync` runs, and the high half-warp loads what the low half stored. */
  private def exchange(target: String, sync: String): String =
    (prologue(target) ++ Vector(
      "@%q bra JOIN;",
      "st.shared.u32 [%addr],%value;",
      "JOIN:",
      sync,
      "setp.lt.u32 %p,%tid,16;",
      "@%p bra DONE;",
      "ld.shared.u32 %other,[%peer];"
    ) ++ epilogue).mkString("\n")

  /** The low half-warp stores in one arm of a branch and the high half-warp loads in the other arm. */
  private def arms(target: String): String =
    (prologue(target) ++ Vector(
      "@%q bra LOAD;",
      "st.shared.u32 [%addr],%value;",
      "bra DONE;",
      "LOAD:",
      "ld.shared.u32 %other,[%peer];"
    ) ++ epilogue).mkString("\n")

  private val unsynchronised = ""
  private val syncwarp       = "bar.warp.sync 0xffffffff;"
  private val shuffle        = "shfl.sync.idx.b32 %shuffled,%value,0,0x1f,0xffffffff;"

  private def run(source: String, races: Option[RaceMonitor], schedule: ConcurrencySchedule = ConcurrencySchedule.Fixed)
      : Vector[Int] = {
    val memory = DeviceMemory(256)
    assertEquals(
      execute(
        compileKernel(source),
        1,
        32,
        Map(("out": NonEmpty[String]) -> Argument.fromLong(memory.start.raw)),
        memory,
        TaskControl(races = races),
        schedule = schedule
      ),
      Right(())
    )
    memory.ints(0, 32).toVector
  }

  private def reports(source: String): Vector[String] = {
    val checked = RaceMonitor(_ => Right(()))
    val _       = run(source, Some(checked))
    checked.reports.map(_.describe).toVector
  }

  test("diverged lanes of a warp that exchange shared memory without a warp sync race on sm_70 and newer") {
    for (target <- Seq("sm_70", "sm_80", "sm_90"))
      assert(reports(exchange(target, unsynchronised)).nonEmpty, s"$target: no race was reported")
  }

  test("a race between diverged cohorts names the store and the load") {
    val checked = RaceMonitor(_ => Right(()))
    val _       = run(exchange("sm_80", unsynchronised), Some(checked))
    assert(
      checked.reports.exists(race =>
        race.first.write && !race.second.write && race.first.thread < 16 && race.second.thread >= 16
      ),
      s"no report names a store by a low lane and a load by a high lane: ${checked.reports.map(_.describe)}"
    )
  }

  test("a store in one arm of a branch and a load in the other race on sm_70 and newer and not on sm_60") {
    assert(reports(arms("sm_80")).nonEmpty, "sm_80: no race was reported")
    assertEquals(reports(arms("sm_60")), Vector.empty[String])
  }

  test("the same exchange behind a warp sync or a shuffle reports nothing") {
    for (sync <- Seq(syncwarp, shuffle))
      assertEquals(reports(exchange("sm_80", sync)), Vector.empty[String])
  }

  test("the same exchange on sm_60 reports nothing") {
    assertEquals(reports(exchange("sm_60", unsynchronised)), Vector.empty[String])
  }

  test("with checks off the racy kernel runs and gives the result it gives with checks on") {
    val source = exchange("sm_80", unsynchronised)
    assertEquals(run(source, None), run(source, Some(RaceMonitor(_ => Right(())))))
  }

  test("converged lanes that store and load in the same instructions report nothing") {
    val source =
      (prologue("sm_80") ++ Vector(
        "st.shared.u32 [%addr],%value;",
        "add.u64 %peer,%addr,64;",
        "ld.shared.u32 %other,[%peer];"
      ) ++ epilogue).mkString("\n")
    assertEquals(reports(source), Vector.empty[String])
  }

  private def outcomes(target: String): Set[Vector[Int]] = (0L until 32L).map(seed =>
    run(arms(target), None, ConcurrencySchedule.Pct(seed, 2))
  ).toSet

  test("under pct the result of the racy exchange varies with the seed on sm_70 and newer") {
    assert(outcomes("sm_80").size > 1, "every seed gave one result")
  }

  test("under pct the result of the same exchange does not vary with the seed on sm_60") {
    assertEquals(outcomes("sm_60").size, 1)
  }

  test("a seeded run repeats under one seed") {
    val source = arms("sm_80")
    for (seed <- 0L until 8L)
      assertEquals(
        run(source, None, ConcurrencySchedule.Pct(seed, 2)),
        run(source, None, ConcurrencySchedule.Pct(seed, 2))
      )
  }

  /** The low half-warp stores and syncs at one `bar.warp.sync`, and the high half-warp syncs at another and loads. */
  private def twoSites(target: String): String =
    (prologue(target) ++ Vector(
      "@%q bra HIGH;",
      "st.shared.u32 [%addr],%value;",
      "bar.warp.sync 0xffffffff;",
      "bra DONE;",
      "HIGH:",
      "bar.warp.sync 0xffffffff;",
      "ld.shared.u32 %other,[%peer];"
    ) ++ epilogue).mkString("\n")

  private val twoSitesResult = Vector.tabulate(32)(lane => if (lane < 16) 0 else lane - 15)

  private val schedules: Vector[(String, ConcurrencySchedule)] = (0L until 200L).map(seed =>
    s"random:$seed" -> ConcurrencySchedule.Random(seed)
  ).toVector ++
    (0L until 50L).map(seed => s"pct:$seed:2" -> ConcurrencySchedule.Pct(seed, 2)).toVector

  test(
    "two bar.warp.sync sites with one mask meet on sm_70 and newer, and the high half reads what the low half stored"
  ) {
    for (target <- Seq("sm_70", "sm_80", "sm_90"))
      assertEquals(run(twoSites(target), None), twoSitesResult, target)
  }

  test("two bar.warp.sync sites with one mask meet under 200 random and 50 pct schedules") {
    val failed = schedules.flatMap { (name, schedule) =>
      val result = run(twoSites("sm_80"), None, schedule)
      Option.when(result != twoSitesResult)(s"$name: $result")
    }
    assertEquals(failed.size, 0, s"${failed.size} of ${schedules.size} schedules failed, first: ${failed.take(3)}")
  }

  test("two bar.warp.sync sites with one mask report no race on the exchange") {
    val checked = RaceMonitor(_ => Right(()))
    assertEquals(run(twoSites("sm_80"), Some(checked)), twoSitesResult)
    assertEquals(checked.reports.map(_.describe).toVector, Vector.empty[String])
  }

  test("two bar.warp.sync sites do not meet on sm_60, where all threads must execute the same instruction") {
    val memory  = DeviceMemory(256)
    val outcome = execute(
      compileKernel(twoSites("sm_60")),
      1,
      32,
      Map(("out": NonEmpty[String]) -> Argument.fromLong(memory.start.raw)),
      memory,
      TaskControl()
    )
    assert(outcome.isLeft, "the two sites met")
  }
}
