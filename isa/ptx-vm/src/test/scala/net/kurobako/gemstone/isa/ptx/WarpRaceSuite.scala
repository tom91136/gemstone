package net.kurobako.gemstone.isa.ptx

import execution.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.nvidia.CohortView
import net.kurobako.gemstone.isa.nvidia.VMIR.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.*
import scala.collection.mutable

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

  /** The even lanes run `even` and the odd lanes run `odd`, two sites of one warp, and each lane stores `%result`. */
  private def split(target: String, even: String, odd: String, functions: Vector[String] = Vector.empty): String =
    (Vector(
      ".version 8.0",
      s".target $target",
      ".address_size 64"
    ) ++ functions ++ Vector(
      ".visible .entry exchange(.param .u64 out) {",
      ".reg .u64 %out,%offset,%dest;",
      ".reg .u32 %tid,%value,%from,%result;",
      ".reg .pred %odd,%vote,%voted;",
      "ld.param.u64 %out,[out];",
      "mov.u32 %tid,%tid.x;",
      "mul.wide.u32 %offset,%tid,4;",
      "add.u64 %dest,%out,%offset;",
      "and.b32 %value,%tid,1;",
      "setp.ne.u32 %odd,%value,0;",
      "@%odd bra ODD;",
      even,
      "bra DONE;",
      "ODD:",
      odd,
      "DONE:",
      "st.global.u32 [%dest],%result;",
      "ret;",
      "}"
    )).mkString("\n")

  private def lanes(even: Int => Int, odd: Int => Int): Vector[Int] =
    Vector.tabulate(32)(lane => if (lane % 2 == 0) even(lane) else odd(lane))

  private def all(value: Int): Vector[Int] = Vector.fill(32)(value)

  /** `card` holds what an RTX 4060 Ti (sm_89) returned for the two sites. */
  private def meet(
      even: String,
      odd: String,
      card: Vector[Int],
      targets: Seq[String],
      functions: Vector[String] = Vector.empty
  )(using munit.Location): Unit = {
    for (target <- targets) assertEquals(run(split(target, even, odd, functions), None), card, target)
    val failed = schedules.flatMap { (name, schedule) =>
      val result = run(split("sm_89", even, odd, functions), None, schedule)
      Option.when(result != card)(s"$name: $result")
    }
    assertEquals(failed.size, 0, s"${failed.size} of ${schedules.size} schedules failed, first: ${failed.take(3)}")
  }

  private def shuffled(value: String, from: String): String =
    s"add.u32 %value,%tid,$value; $from shfl.sync.idx.b32 %result,%value,%from,0x1f,0xffffffff;"

  test("two shfl.sync sites with one mask read each other's lanes on sm_70 and newer") {
    val targets = Seq("sm_70", "sm_80", "sm_89", "sm_90")
    val swap    = "xor.b32 %from,%tid,1;"
    meet(shuffled("1000", swap), shuffled("2000", swap), lanes(_ + 2001, _ + 999), targets)
    meet(shuffled("100", "mov.u32 %from,1;"), shuffled("100", "mov.u32 %from,2;"), lanes(_ => 101, _ => 102), targets)
  }

  test("two vote.sync sites with one mask vote over both sides on sm_70 and newer") {
    val targets                         = Seq("sm_70", "sm_80", "sm_89", "sm_90")
    def any(comparison: String): String =
      s"setp.$comparison.u32 %vote,%tid,%tid; vote.sync.any.pred %voted,%vote,0xffffffff; selp.u32 %result,1,0,%voted;"
    meet(any("ne"), any("eq"), all(1), targets)
    def ballot(divisor: Int, negation: String): String =
      s"rem.u32 %value,%tid,$divisor; setp.eq.u32 %vote,%value,0; " +
        s"vote.sync.ballot.b32 %result,$negation%vote,0xffffffff;"
    meet(ballot(3, ""), ballot(5, ""), all(0x43049061), targets)
    meet(ballot(3, "!"), ballot(5, ""), all(0x1651c534), targets)
  }

  test("two match.sync sites with one mask compare the values of both sides on sm_70 and newer") {
    val pairs = "and.b32 %value,%tid,30; match.any.sync.b32 %result,%value,0xffffffff;"
    meet(pairs, pairs, Vector.tabulate(32)(lane => 3 << (lane & 30)), Seq("sm_70", "sm_80", "sm_89", "sm_90"))
  }

  test("two redux.sync sites with one mask reduce over both sides") {
    def add(value: Int): String = s"mov.u32 %value,$value; redux.sync.add.s32 %result,%value,0xffffffff;"
    meet(add(1), add(100), all(1616), Seq("sm_80", "sm_89", "sm_90"))
  }

  test("an observer sees each site of a warp collective issue once, with the lanes that took it") {
    val swap                     = "xor.b32 %from,%tid,1;"
    val seen                     = mutable.ArrayBuffer.empty[(Long, Vector[Int])]
    val observer: LaunchObserver = (at, state) => {
      state match {
        case cohort: CohortView =>
          seen += at.instruction.fold(-1L)(_.raw) -> cohort.lanes.map(_.raw.toInt).toVector
        case _ => ()
      }
      Right(())
    }
    val memory  = DeviceMemory(256)
    val outcome = execute(
      compileKernel(split("sm_80", shuffled("1000", swap), shuffled("2000", swap))),
      1,
      32,
      Map(("out": NonEmpty[String]) -> Argument.fromLong(memory.start.raw)),
      memory,
      TaskControl(observer = Some(observer))
    )
    assertEquals(outcome, Right(()))
    val even = Vector.range(0, 32, 2)
    val odd  = Vector.range(1, 32, 2)
    assertEquals(seen.filter((ordinal, _) => ordinal == 9L || ordinal == 13L).toSet, Set(9L -> even, 13L -> odd))
    assertEquals(seen.count((ordinal, _) => ordinal == 9L || ordinal == 13L), 2)
  }

  private def hangs(target: String, even: String, odd: String)(using munit.Location): Unit = {
    val memory  = DeviceMemory(256)
    val outcome = execute(
      compileKernel(split(target, even, odd)),
      1,
      32,
      Map(("out": NonEmpty[String]) -> Argument.fromLong(memory.start.raw)),
      memory,
      TaskControl()
    )
    outcome match {
      case Left(Fault.Hang(_)) => ()
      case other               => fail(s"$target: the two sites met: $other")
    }
  }

  test("sites of one warp collective whose qualifiers differ do not meet, as the card hangs") {
    def vote(mode: String): String =
      s"vote.sync.$mode.pred %voted,%odd,0xffffffff; selp.u32 %result,1,0,%voted;"
    hangs("sm_89", vote("any"), vote("all"))
    def redux(operation: String): String = s"redux.sync.$operation.s32 %result,%tid,0xffffffff;"
    hangs("sm_89", redux("add"), redux("max"))
  }

  test("two warp collective sites do not meet on sm_60") {
    val shuffle = shuffled("100", "xor.b32 %from,%tid,1;")
    hangs("sm_60", shuffle, shuffle)
  }

  /** A device function that runs `body` on its argument in `%value` and returns `%result`. */
  private def function(name: String, body: String): String =
    s".func (.param .u32 out) $name(.param .u32 in) { .reg .u32 %tid,%value,%from,%result; .reg .pred %vote; " +
      s"ld.param.u32 %value,[in]; $body st.param.u32 [out],%result; ret; }"

  private def call(name: String): String =
    s"{ .param .u32 in; .param .u32 out; st.param.u32 [in],%value; call (out), $name, (in); ld.param.u32 %result,[out]; }"

  private val reduce = "redux.sync.add.s32 %result,%value,0xffffffff;"

  test("a warp collective in a device function that both sides call gathers both calls on sm_70 and newer") {
    val targets = Seq("sm_70", "sm_80", "sm_89", "sm_90")
    def both(even: String, odd: String, body: String, card: Vector[Int], on: Seq[String] = targets): Unit =
      meet(s"$even ${call("f")}", s"$odd ${call("f")}", card, on, Vector(function("f", body)))
    both(
      "add.u32 %value,%tid,1000;",
      "add.u32 %value,%tid,2000;",
      "mov.u32 %tid,%tid.x; xor.b32 %from,%tid,1; shfl.sync.idx.b32 %result,%value,%from,0x1f,0xffffffff;",
      lanes(_ + 2001, _ + 999)
    )
    both(
      "rem.u32 %value,%tid,3;",
      "rem.u32 %value,%tid,5;",
      "setp.eq.u32 %vote,%value,0; vote.sync.ballot.b32 %result,%vote,0xffffffff;",
      all(0x43049061)
    )
    val pairs = "and.b32 %value,%tid,30;"
    both(
      pairs,
      pairs,
      "match.any.sync.b32 %result,%value,0xffffffff;",
      Vector.tabulate(32)(lane => 3 << (lane & 30))
    )
    both("mov.u32 %value,1;", "mov.u32 %value,100;", reduce, all(1616), Seq("sm_80", "sm_89", "sm_90"))
  }

  /** A device function that calls itself until `depth` is 0 and then runs `last`. */
  private def recursion(last: String): String = Vector(
    ".func (.param .u32 out) h(.param .u32 in, .param .u32 depth) {",
    ".reg .u32 %value,%left,%result;",
    ".reg .pred %last;",
    "ld.param.u32 %value,[in];",
    "ld.param.u32 %left,[depth];",
    "setp.eq.u32 %last,%left,0;",
    "@%last bra LAST;",
    "sub.u32 %left,%left,1;",
    "{ .param .u32 i; .param .u32 d; .param .u32 o; st.param.u32 [i],%value; st.param.u32 [d],%left;",
    "call (o), h, (i, d); ld.param.u32 %result,[o]; }",
    "bra OUT;",
    "LAST:",
    last,
    "OUT:",
    "st.param.u32 [out],%result;",
    "ret;",
    "}"
  ).mkString("\n")

  private def descending(depth: Int): String =
    s"{ .param .u32 i; .param .u32 d; .param .u32 o; st.param.u32 [i],%value; st.param.u32 [d],$depth; " +
      "call (o), h, (i, d); ld.param.u32 %result,[o]; }"

  test("sites of a warp collective meet whatever chain of calls reaches them") {
    val f                                                                   = function("f", reduce)
    def reduced(even: String, odd: String, functions: Vector[String]): Unit =
      meet(s"mov.u32 %value,1; $even", s"mov.u32 %value,100; $odd", all(1616), Seq("sm_89"), functions)
    reduced(call("f"), call("g"), Vector(f, function("g", reduce)))
    reduced(reduce, call("f"), Vector(f))
    reduced(call("f"), call("g"), Vector(f, function("g", call("f"))))
    reduced(descending(0), descending(2), Vector(recursion(reduce)))
  }

  test("a warp collective in a device function does not wait for a side that never calls it, as on the card") {
    meet(
      s"mov.u32 %value,1; ${call("f")}",
      "mov.u32 %result,0;",
      lanes(_ => 16, _ => 0),
      Seq("sm_89"),
      Vector(function("f", reduce))
    )
  }

  /** Each side stores its value in its shared slot, synchronises through `even` or `odd`, and loads the slot of its
    * neighbour on the other side, after `evenFirst` and `oddFirst`.
    */
  private def neighbours(evenFirst: String, oddFirst: String)(using munit.Location): Unit = {
    def slot(lane: String): String = s"mul.wide.u32 %offset,$lane,4; mov.u64 %out,sh; add.u64 %out,%out,%offset;"
    def side(add: Int, sync: String): String =
      s"add.u32 %value,%tid,$add; ${slot("%tid")} st.shared.u32 [%out],%value; $sync " +
        s"xor.b32 %from,%tid,1; ${slot("%from")} ld.shared.u32 %result,[%out];"
    val f = function("f", syncwarp)
    Seq(
      (call("f"), call("f"), Vector(f)),
      (call("f"), call("g"), Vector(f, function("g", syncwarp))),
      (syncwarp, call("f"), Vector(f)),
      (call("f"), call("g"), Vector(f, function("g", call("f")))),
      (descending(0), descending(2), Vector(recursion(syncwarp)))
    ).foreach { (even, odd, functions) =>
      val declared = ".shared .align 4 .b8 sh[128];" +: functions
      val card     = lanes(_ + 201, _ + 99)
      meet(evenFirst + side(100, even), oddFirst + side(200, odd), card, Seq("sm_70", "sm_89"), declared)
    }
  }

  test("bar.warp.sync in device functions orders the stores of both sides on sm_70 and newer, as on the card") {
    neighbours("", "")
  }

  test("bar.warp.sync in device functions waits for the side that is late, as on the card") {
    def late(label: String): String =
      s"mov.u32 %from,0;\n$label: add.u32 %from,%from,1; setp.lt.u32 %vote,%from,64; @%vote bra $label;\n"
    neighbours(late("WAITE"), "")
    neighbours("", late("WAITO"))
  }
}
