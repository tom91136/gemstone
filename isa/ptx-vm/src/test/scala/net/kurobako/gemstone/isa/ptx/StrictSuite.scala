package net.kurobako.gemstone.isa.ptx

import execution.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.nvidia.VMIR.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.*
import scala.collection.mutable

class StrictSuite extends Suite {

  private def kernelOf(body: Vector[String]): Vector[String] = Vector(
    ".version 8.0",
    ".target sm_80",
    ".address_size 64",
    ".visible .entry strict(.param .u64 out) {",
    ".shared .align 4 .b8 buf[256];",
    ".local .align 4 .b8 depot[16];",
    ".reg .u64 %out,%base,%offset,%addr;",
    ".reg .u32 %tid,%value;",
    "ld.param.u64 %out,[out];",
    "mov.u32 %tid,%tid.x;",
    "mov.u64 %base,buf;",
    "mul.wide.u32 %offset,%tid,4;",
    "add.u64 %addr,%base,%offset;"
  ) ++ body ++ Vector("st.global.u32 [%out],%value;", "ret;", "}")

  private val uninitialised = kernelOf(Vector("ld.shared.u32 %value,[%addr];"))

  private val initialised =
    kernelOf(Vector("st.shared.u32 [%addr],%tid;", "bar.sync 0;", "ld.shared.u32 %value,[%addr];"))

  private def ordinal(lines: Vector[String], text: String): Long =
    lines.filterNot(line => line.isEmpty || line.startsWith(".") || line.endsWith(":") || line == "}").indexWhere(
      _.startsWith(text)
    ).toLong

  private def run(
      lines: Vector[String],
      strict: Option[StrictMonitor],
      threads: Int = 64,
      observer: Option[LaunchObserver] = None
  ): Either[Fault, Unit] = {
    val memory  = DeviceMemory(16)
    val kernel  = compileKernel(lines.mkString("\n"))
    val args    = Map(("out": NonEmpty[String]) -> Argument.fromLong(memory.start.raw))
    val control = TaskControl(strict = strict, observer = observer)
    if (threads == 32) execute(kernel, 1, 32, args, memory, control)
    else execute(kernel, 1, 64, args, memory, control)
  }

  private def monitor() = StrictMonitor(_ => Right(()))

  test("a load of shared memory that nothing stored reports the load") {
    val checked = monitor()
    assertEquals(run(uninitialised, Some(checked)), Right(()))
    val load = ordinal(uninitialised, "ld.shared")
    assert(checked.detected > 0L, "nothing was reported")
    assert(
      checked.reports.forall(finding =>
        finding.kind == StrictMonitor.Kind.Uninitialised && finding.instruction == load
      ),
      checked.reports.map(_.describe).toString
    )
  }

  test("a load of shared memory that the thread stored first reports nothing") {
    val checked = monitor()
    assertEquals(run(initialised, Some(checked)), Right(()))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("with strict off the uninitialised kernel runs and no initialisation shadow is allocated") {
    val strictBefore = InitShadow.created
    assertEquals(run(uninitialised, Some(monitor())), Right(()))
    assert(InitShadow.created > strictBefore, "a strict launch built no shadow on the calling thread")
    val before = InitShadow.created
    assertEquals(run(uninitialised, None), Right(()))
    assertEquals(InitShadow.created, before)
  }

  private def divergent(body: Vector[String]): Vector[String] = Vector(
    ".version 8.0",
    ".target sm_80",
    ".address_size 64",
    ".visible .entry diverge(.param .u64 out) {",
    ".reg .u64 %out;",
    ".reg .u32 %t,%v,%w,%m,%b;",
    ".reg .pred %p,%q;",
    "ld.param.u64 %out,[out];",
    "mov.u32 %t,%tid.x;",
    "mov.u32 %v,%t;",
    "setp.eq.u32 %q,%t,%t;"
  ) ++ body ++ Vector("st.global.u32 [%out],%v;", "ret;", "}")

  private def partial(arrive: String): Vector[String] = divergent(
    Vector("setp.ge.u32 %p,%t,32;", "@%p bra DONE;", arrive, "DONE:")
  )

  private def odd(collective: String): Vector[String] = divergent(
    Vector("and.b32 %w,%t,1;", "setp.eq.u32 %p,%w,0;", "@%p bra JOIN;", collective, "JOIN:", "bar.sync 0;")
  )

  private def findings(lines: Vector[String], threads: Int): (Either[Fault, Unit], Vector[StrictMonitor.Finding]) = {
    val checked = monitor()
    val result  = run(lines, Some(checked), threads)
    (result, checked.reports)
  }

  private def only(kind: StrictMonitor.Kind, at: Long)(found: Vector[StrictMonitor.Finding]): Unit =
    assert(
      found.nonEmpty && found.forall(finding => finding.kind == kind && finding.instruction == at),
      found.map(_.describe).toString
    )

  // barrier.sync waits for "non-exited threads of all other warps participating in the barrier", and exit releases
  // "barriers exclusively waiting on arrivals from exited threads"
  test("a workgroup barrier that half the threads returned before reports nothing") {
    val (result, found) = findings(partial("bar.sync 0;"), 64)
    assertEquals(result, Right(()))
    assertEquals(found, Vector.empty)
  }

  test("a workgroup barrier that every thread reaches reports nothing") {
    assertEquals(findings(partial("bar.sync 0;").map(_.replace("@%p bra DONE;", "")), 64)._2, Vector.empty)
  }

  test("a named barrier of half the threads reports nothing") {
    assertEquals(findings(partial("bar.sync 1, 32;"), 64)._2, Vector.empty)
  }

  test("a shuffle that names a diverged lane reports the shuffle") {
    val lines           = odd("shfl.sync.idx.b32 %v,%v,0,31,-1;")
    val (result, found) = findings(lines, 32)
    assertEquals(result, Right(()))
    only(StrictMonitor.Kind.InactiveLane, ordinal(lines, "shfl.sync"))(found)
  }

  // shfl.sync: "results are undefined if a thread sources a register from an inactive thread or a thread that is not in
  // membermask"
  test("a shuffle that names a live lane outside the member mask reports the shuffle") {
    val lines = odd("shfl.sync.idx.b32 %v,%v,0,31,0xaaaaaaaa;")
    only(StrictMonitor.Kind.InactiveLane, ordinal(lines, "shfl.sync"))(findings(lines, 32)._2)
  }

  test("a shuffle that sources an executing lane outside the member mask of the reader reports the shuffle") {
    val lines = divergent(
      Vector(
        "and.b32 %w,%t,1;",
        "setp.eq.u32 %p,%w,0;",
        "mov.u32 %m,0xaaaaaaaa;",
        "@%p mov.u32 %m,0x55555555;",
        "shfl.sync.idx.b32 %v,%v,0,31,%m;"
      )
    )
    only(StrictMonitor.Kind.InactiveLane, ordinal(lines, "shfl.sync"))(findings(lines, 32)._2)
  }

  // vote.sync: "The behavior of vote.sync is undefined if the executing thread is not in the membermask."
  test("a vote by lanes that its own mask leaves out reports the vote") {
    val lines = divergent(Vector("vote.sync.ballot.b32 %b,%q,0xffff0000;"))
    only(StrictMonitor.Kind.MaskMismatch, ordinal(lines, "vote.sync"))(findings(lines, 32)._2)
  }

  test("a shuffle among the diverged lanes that took the same path reports nothing") {
    assertEquals(findings(odd("shfl.sync.idx.b32 %v,%v,1,31,0xaaaaaaaa;"), 32)._2, Vector.empty)
  }

  test("a vote whose mask names a diverged lane reports the vote") {
    val lines = odd("vote.sync.ballot.b32 %b,%q,-1;")
    only(StrictMonitor.Kind.InactiveLane, ordinal(lines, "vote.sync"))(findings(lines, 32)._2)
  }

  test("a vote among the lanes that took the same path reports nothing") {
    assertEquals(findings(odd("vote.sync.ballot.b32 %b,%q,0xaaaaaaaa;"), 32)._2, Vector.empty)
  }

  private def rejoining(collective: String): Vector[String] = divergent(
    Vector(
      "setp.lt.u32 %p,%t,16;",
      "selp.u32 %m,1,5,%p;",
      "mov.u32 %w,0;",
      "LOOP:",
      "add.u32 %w,%w,1;",
      "setp.lt.u32 %p,%w,%m;",
      "@%p bra LOOP;",
      collective
    )
  )

  // vote.sync and shfl.sync "wait until all non-exited threads corresponding to membermask have executed" them
  test("a full-mask vote reached at different times by lanes that rejoin reports nothing") {
    val (result, found) = findings(rejoining("vote.sync.ballot.b32 %b,%q,-1;"), 32)
    assertEquals(result, Right(()))
    assertEquals(found, Vector.empty)
  }

  test("a full-mask shuffle reached at different times by lanes that rejoin reports nothing") {
    val (result, found) = findings(rejoining("shfl.sync.idx.b32 %v,%v,31,31,-1;"), 32)
    assertEquals(result, Right(()))
    assertEquals(found, Vector.empty)
  }

  test("a warp barrier whose mask leaves out the arriving lanes reports the barrier") {
    val lines = divergent(Vector("bar.warp.sync 0xaaaaaaaa;"))
    only(StrictMonitor.Kind.MaskMismatch, ordinal(lines, "bar.warp.sync"))(findings(lines, 32)._2)
  }

  test("a warp barrier whose lanes name each other with different masks reports the barrier") {
    val lines = divergent(
      Vector(
        "and.b32 %w,%t,1;",
        "setp.eq.u32 %p,%w,0;",
        "mov.u32 %m,-1;",
        "@%p mov.u32 %m,0x55555555;",
        "bar.warp.sync %m;"
      )
    )
    assert(findings(lines, 32)._2.exists(_.kind == StrictMonitor.Kind.MaskMismatch))
  }

  test("a warp barrier whose mask names exactly the arriving lanes reports nothing") {
    assertEquals(findings(divergent(Vector("bar.warp.sync -1;")), 32)._2, Vector.empty)
  }

  private def sites(low: String, high: String): Vector[String] = divergent(
    Vector("setp.lt.u32 %p,%t,16;", "@%p bra LOW;", high, "bra DONE;", "LOW:", low, "DONE:")
  )

  test("two warp barrier sites with one mask that diverged lanes reach separately report nothing") {
    val (result, found) = findings(sites("bar.warp.sync -1;", "bar.warp.sync -1;"), 32)
    assertEquals(result, Right(()))
    assertEquals(found, Vector.empty)
  }

  test("two sites of one warp collective that diverged lanes reach separately report nothing") {
    for (collective <- Vector("shfl.sync.idx.b32 %v,%v,31,31,-1;", "vote.sync.ballot.b32 %v,%q,-1;")) {
      val (result, found) = findings(sites(collective, collective), 32)
      assertEquals(result, Right(()), collective)
      assertEquals(found, Vector.empty, collective)
    }
  }

  test("a warp collective in a device function that both sides call reports nothing") {
    val call =
      "{ .param .u32 in; .param .u32 out; st.param.u32 [in],%v; call (out), f, (in); ld.param.u32 %v,[out]; }"
    val (preamble, entry) = sites(call, call).splitAt(3)
    val function          = ".func (.param .u32 out) f(.param .u32 in) { .reg .u32 %v; ld.param.u32 %v,[in]; " +
      "shfl.sync.idx.b32 %v,%v,31,31,-1; st.param.u32 [out],%v; ret; }"
    val (result, found) = findings(preamble ++ Vector(function) ++ entry, 32)
    assertEquals(result, Right(()))
    assertEquals(found, Vector.empty)
  }

  test("two warp barrier sites whose masks overlap without being equal report the barrier") {
    val (_, found) = findings(sites("bar.warp.sync -1;", "bar.warp.sync 0xffff0000;"), 32)
    assert(found.exists(_.kind == StrictMonitor.Kind.MaskMismatch), found.map(_.describe).toString)
  }

  private val uninitialisedLocal = kernelOf(Vector("ld.local.u32 %value,[depot+8];"))

  private val initialisedLocal = kernelOf(Vector("st.local.u32 [depot+8],%tid;", "ld.local.u32 %value,[depot+8];"))

  test("a load of local memory that the thread never stored reports the load") {
    val checked = monitor()
    assertEquals(run(uninitialisedLocal, Some(checked)), Right(()))
    val load = ordinal(uninitialisedLocal, "ld.local")
    assert(checked.detected > 0L, "nothing was reported")
    assert(
      checked.reports.forall(finding =>
        finding.kind == StrictMonitor.Kind.Uninitialised && finding.instruction == load
      ),
      checked.reports.map(_.describe).toString
    )
  }

  test("a load of local memory that the thread stored first reports nothing") {
    val checked = monitor()
    assertEquals(run(initialisedLocal, Some(checked)), Right(()))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("with strict off a local load allocates no initialisation shadow") {
    val strictBefore = InitShadow.created
    assertEquals(run(uninitialisedLocal, Some(monitor())), Right(()))
    assert(InitShadow.created > strictBefore, "a strict launch built no shadow on the calling thread")
    val before = InitShadow.created
    assertEquals(run(uninitialisedLocal, None), Right(()))
    assertEquals(InitShadow.created, before)
  }

  private val globalRead = Vector(
    ".version 8.0",
    ".target sm_80",
    ".address_size 64",
    ".visible .entry gread(.param .u64 src, .param .u64 out) {",
    ".reg .u64 %src,%out;",
    ".reg .u32 %value;",
    "ld.param.u64 %src,[src];",
    "ld.param.u64 %out,[out];",
    "ld.global.u32 %value,[%src];",
    "st.global.u32 [%out],%value;",
    "ret;",
    "}"
  )

  private val globalAtomic = Vector(
    ".version 8.0",
    ".target sm_80",
    ".address_size 64",
    ".visible .entry gatomic(.param .u64 src, .param .u64 out) {",
    ".reg .u64 %src,%out;",
    ".reg .u32 %value,%one;",
    "ld.param.u64 %src,[src];",
    "ld.param.u64 %out,[out];",
    "mov.u32 %one,1;",
    "atom.global.add.u32 %value,[%src],%one;",
    "st.global.u32 [%out],%value;",
    "ret;",
    "}"
  )

  private def globalStoring(name: String, body: Vector[String]): Vector[String] = Vector(
    ".version 8.0",
    ".target sm_80",
    ".address_size 64",
    s".visible .entry $name(.param .u64 src, .param .u64 out) {",
    ".reg .u64 %src,%out;",
    ".reg .u32 %value,%one;",
    "ld.param.u64 %src,[src];",
    "ld.param.u64 %out,[out];",
    "mov.u32 %one,1;"
  ) ++ body ++ Vector("ret;", "}")

  private val globalExchange =
    globalStoring("gexch", Vector("atom.global.exch.b32 %value,[%src],%one;", "st.global.u32 [%out],%value;"))

  private val globalCompareSwap =
    globalStoring("gcas", Vector("atom.global.cas.b32 %value,[%src],%one,%one;", "st.global.u32 [%out],%value;"))

  private val globalReleaseStore = globalStoring("grelease", Vector("st.release.gpu.global.u32 [%src],%one;"))

  private val globalRelaxedStore = globalStoring("grelaxed", Vector("st.relaxed.gpu.global.u32 [%src],%one;"))

  private val globalWrite = Vector(
    ".version 8.0",
    ".target sm_80",
    ".address_size 64",
    ".visible .entry gwrite(.param .u64 src, .param .u64 out) {",
    ".reg .u64 %src;",
    ".reg .u32 %value;",
    "ld.param.u64 %src,[src];",
    "mov.u32 %value,7;",
    "st.global.u32 [%src],%value;",
    "ret;",
    "}"
  )

  private class Buffers {
    val memory: RegionMemory = RegionMemory()
    memory.trackWrites()
    val source: AllocationId = memory.allocate(64L)
    val out: AllocationId    = memory.allocate(64L)

    def launch(lines: Vector[String], strict: Option[StrictMonitor]): Either[Fault, Unit] =
      execute(
        compileKernel(lines.mkString("\n")),
        1,
        1,
        Map(
          ("src": NonEmpty[String]) -> Argument.fromLong(memory.address(source, 0L).toOption.get.raw),
          ("out": NonEmpty[String]) -> Argument.fromLong(memory.address(out, 0L).toOption.get.raw)
        ),
        memory,
        TaskControl(strict = strict)
      )
  }

  test("a load of a global allocation that nothing wrote reports the load and the allocation") {
    val buffers = Buffers()
    val checked = monitor()
    assertEquals(buffers.launch(globalRead, Some(checked)), Right(()))
    val load = ordinal(globalRead, "ld.global")
    assertEquals(
      checked.reports.map(finding => (finding.kind, finding.instruction)),
      Vector((StrictMonitor.Kind.Uninitialised, load))
    )
    assert(checked.reports.head.detail.contains(s"allocation ${buffers.source.raw}"), checked.reports.head.detail)
  }

  test("an atomic on a global allocation that nothing wrote reports the atomic") {
    val buffers = Buffers()
    val checked = monitor()
    assertEquals(buffers.launch(globalAtomic, Some(checked)), Right(()))
    val atomic = ordinal(globalAtomic, "atom.global")
    assertEquals(
      checked.reports.map(finding => (finding.kind, finding.instruction)),
      Vector((StrictMonitor.Kind.Uninitialised, atomic))
    )
  }

  test("a compare and swap on a global allocation that nothing wrote reports the swap") {
    val buffers = Buffers()
    val checked = monitor()
    assertEquals(buffers.launch(globalCompareSwap, Some(checked)), Right(()))
    val swap = ordinal(globalCompareSwap, "atom.global.cas")
    assertEquals(
      checked.reports.map(finding => (finding.kind, finding.instruction)),
      Vector((StrictMonitor.Kind.Uninitialised, swap))
    )
  }

  for (
    (label, store) <- Seq(
      "an exchange"     -> globalExchange,
      "a release store" -> globalReleaseStore,
      "a relaxed store" -> globalRelaxedStore
    )
  )
    test(s"$label on a global allocation that nothing wrote reports nothing and a later load reports nothing") {
      val buffers = Buffers()
      val checked = monitor()
      assertEquals(buffers.launch(store, Some(checked)), Right(()))
      assertEquals(checked.reports.map(_.describe), Vector.empty)
      assertEquals(buffers.launch(globalRead, Some(checked)), Right(()))
      assertEquals(checked.reports.map(_.describe), Vector.empty)
    }

  test("a global allocation filled by a host copy-in reports nothing") {
    val buffers = Buffers()
    val checked = monitor()
    assertEquals(buffers.memory.write(buffers.source, 0L, Vec[Byte](1, 2, 3, 4)), Right(()))
    assertEquals(buffers.launch(globalRead, Some(checked)), Right(()))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("a global allocation filled by a host scalar write reports nothing") {
    val buffers = Buffers()
    val checked = monitor()
    assertEquals(buffers.memory.writeValue(buffers.source, 0L, 0L, 4), Right(()))
    assertEquals(buffers.launch(globalRead, Some(checked)), Right(()))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("a global allocation written by an earlier kernel reports nothing in the next") {
    val buffers = Buffers()
    val checked = monitor()
    assertEquals(buffers.launch(globalWrite, Some(checked)), Right(()))
    assertEquals(buffers.launch(globalRead, Some(checked)), Right(()))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("with strict off a global load builds no global initialisation check") {
    val buffers      = Buffers()
    val strictBefore = GlobalInitCheck.created
    assertEquals(buffers.launch(globalRead, Some(monitor())), Right(()))
    assert(GlobalInitCheck.created > strictBefore, "a strict launch built no check on the calling thread")
    val before = GlobalInitCheck.created
    assertEquals(buffers.launch(globalRead, None), Right(()))
    assertEquals(GlobalInitCheck.created, before)
  }

  private def registerKernel(declarations: Vector[String], body: Vector[String]): Vector[String] = Vector(
    ".version 8.0",
    ".target sm_80",
    ".address_size 64",
    ".visible .entry strict(.param .u64 out) {",
    ".reg .u64 %out;",
    ".reg .u32 %t;",
    "ld.param.u64 %out,[out];",
    "mov.u32 %t,%tid.x;"
  ) ++ declarations ++ body ++ Vector("ret;", "}")

  private def registerFindings(lines: Vector[String], threads: Int = 32): Vector[StrictMonitor.Finding] =
    findings(lines, threads)._2

  private def onlyRegister(at: Long)(found: Vector[StrictMonitor.Finding]): Unit =
    assertEquals(
      found.map(finding => (finding.kind, finding.instruction)),
      Vector((StrictMonitor.Kind.UninitialisedRegister, at))
    )

  test("a register finding is labelled as a register read, not as memory") {
    val lines   = registerKernel(Vector(".reg .u32 %value;"), Vector("add.u32 %value,%value,1;"))
    val checked = monitor()
    assertEquals(run(lines, Some(checked)), Right(()))
    assertEquals(checked.reports.map(_.kind.label), Vector("read of an uninitialised register"))
  }

  test("a read of a register that nothing wrote reports it at the reading instruction") {
    val lines = registerKernel(
      Vector(".reg .u32 %value;"),
      Vector("add.u32 %value,%value,1;", "st.global.u32 [%out],%value;")
    )
    onlyRegister(ordinal(lines, "add.u32"))(registerFindings(lines))
  }

  test("a register the thread wrote before reading reports nothing") {
    val lines = registerKernel(
      Vector(".reg .u32 %value;"),
      Vector("mov.u32 %value,7;", "add.u32 %value,%value,1;", "st.global.u32 [%out],%value;")
    )
    assertEquals(registerFindings(lines), Vector.empty)
  }

  test("a vector move defines every register it writes") {
    val lines = registerKernel(
      Vector(".reg .u32 %a,%b,%c,%d;"),
      Vector("mov.v4.u32 {%a,%b,%c,%d},{%t,%t,%t,%t};", "st.global.v4.u32 [%out],{%a,%b,%c,%d};")
    )
    assertEquals(registerFindings(lines), Vector.empty)
  }

  test("a split defines both halves it writes") {
    val lines = registerKernel(
      Vector(".reg .u64 %pair;", ".reg .u32 %lo,%hi;"),
      Vector(
        "mov.u64 %pair,1;",
        "mov.b64 {%lo,%hi},%pair;",
        "st.global.u32 [%out],%lo;",
        "st.global.u32 [%out+4],%hi;"
      )
    )
    assertEquals(registerFindings(lines), Vector.empty)
  }

  test("a split reports the pair it reads but not the halves it writes") {
    val lines = registerKernel(
      Vector(".reg .u64 %pair;", ".reg .u32 %lo,%hi;"),
      Vector("mov.b64 {%lo,%hi},%pair;", "add.u32 %lo,%lo,1;", "add.u32 %hi,%hi,1;")
    )
    onlyRegister(ordinal(lines, "mov.b64"))(registerFindings(lines))
  }

  test("a split that discards one half leaves the discarded half undefined") {
    val lines = registerKernel(
      Vector(".reg .u64 %pair;", ".reg .u32 %lo,%hi;"),
      Vector("mov.u64 %pair,1;", "mov.b64 {_,%hi},%pair;", "add.u32 %hi,%hi,1;", "add.u32 %lo,%lo,1;")
    )
    onlyRegister(ordinal(lines, "add.u32 %lo"))(registerFindings(lines))
  }

  test("a combine defines the register it writes") {
    val lines = registerKernel(
      Vector(".reg .u64 %pair;", ".reg .u32 %lo,%hi;"),
      Vector("mov.u32 %lo,1;", "mov.u32 %hi,2;", "mov.b64 %pair,{%lo,%hi};", "st.global.u64 [%out],%pair;")
    )
    assertEquals(registerFindings(lines), Vector.empty)
  }

  test("a predicated write defines the register only on the lanes that executed it") {
    val lines = registerKernel(
      Vector(".reg .u32 %value;", ".reg .pred %p;"),
      Vector("setp.ge.u32 %p,%t,32;", "@%p mov.u32 %value,1;", "st.global.u32 [%out],%value;")
    )
    val found = registerFindings(lines, threads = 64)
    assertEquals(found.map(_.kind), Vector(StrictMonitor.Kind.UninitialisedRegister))
    assert(found.head.thread < 32, found.head.describe)
  }

  test("a register written on only one branch arm is undefined on the other") {
    val lines = registerKernel(
      Vector(".reg .u32 %value;", ".reg .pred %p;"),
      Vector("setp.eq.u32 %p,%t,0;", "@%p bra SKIP;", "mov.u32 %value,1;", "SKIP:", "st.global.u32 [%out],%value;")
    )
    val found = registerFindings(lines)
    assertEquals(found.map(_.kind), Vector(StrictMonitor.Kind.UninitialisedRegister))
    assertEquals(found.head.thread, 0)
  }

  test("with strict off an uninitialised register read reports nothing") {
    val lines = registerKernel(Vector(".reg .u32 %value;"), Vector("add.u32 %value,%value,1;"))
    assertEquals(run(lines, None), Right(()))
  }

  test("an observed launch that checks strictly keeps both its register recording and its strict findings") {
    val lines    = registerKernel(Vector(".reg .u32 %value;"), Vector("add.u32 %value,%value,1;"))
    val checked  = monitor()
    val uses     = mutable.ArrayBuffer.empty[RegisterUse]
    val observer = new LaunchObserver {
      def instruction(at: Fault.Location, state: ArchitecturalState): Either[Fault, Unit] = Right(())
      override def registers(issued: Long, use: => RegisterUse): Unit                     = uses += use
    }
    assertEquals(run(lines, Some(checked), observer = Some(observer)), Right(()))
    assert(uses.exists(_.reads.nonEmpty), uses.toString)
    onlyRegister(ordinal(lines, "add.u32"))(checked.reports)
  }
}
