package net.kurobako.gemstone.isa.ptx

import execution.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.nvidia.VMIR.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.*

class GlobalRaceSuite extends Suite {

  private val header = Vector(".version 8.0", ".target sm_80", ".address_size 64")

  private def lastBlock(
      release: String,
      acquire: String,
      counter: String = "atom.global.add.u32 %old,[%t],1;"
  ): Vector[String] = header ++ Vector(
    ".visible .entry lastblock(.param .u64 partial, .param .u64 ticket, .param .u64 out) {",
    ".reg .u64 %p,%t,%o,%a;",
    ".reg .u32 %bid,%v,%old,%x,%y;",
    ".reg .pred %notlast;",
    "ld.param.u64 %p,[partial];",
    "ld.param.u64 %t,[ticket];",
    "ld.param.u64 %o,[out];",
    "mov.u32 %bid,%ctaid.x;",
    "add.u32 %v,%bid,1;",
    "mul.wide.u32 %a,%bid,4;",
    "add.u64 %a,%p,%a;",
    "st.global.u32 [%a],%v;",
    release,
    counter,
    "setp.ne.u32 %notlast,%old,1;",
    "@%notlast bra DONE;",
    acquire,
    "ld.global.u32 %x,[%p];",
    "ld.global.u32 %y,[%p+4];",
    "add.u32 %x,%x,%y;",
    "st.global.u32 [%o],%x;",
    "DONE:",
    "ret;",
    "}"
  )

  private def flag(publish: String, consume: String): Vector[String] = header ++ Vector(
    ".visible .entry flag(.param .u64 data, .param .u64 flag, .param .u64 out) {",
    ".reg .u64 %d,%f,%o;",
    ".reg .u32 %bid,%v,%seen,%x;",
    ".reg .pred %reader;",
    "ld.param.u64 %d,[data];",
    "ld.param.u64 %f,[flag];",
    "ld.param.u64 %o,[out];",
    "mov.u32 %bid,%ctaid.x;",
    "setp.ne.u32 %reader,%bid,0;",
    "@%reader bra READ;",
    "mov.u32 %v,42;",
    "st.global.u32 [%d],%v;",
    publish,
    "bra DONE;",
    "READ:",
    consume,
    "ld.global.u32 %x,[%d];",
    "st.global.u32 [%o],%x;",
    "DONE:",
    "ret;",
    "}"
  )

  private val counters: Vector[String] = header ++ Vector(
    ".visible .entry counters(.param .u64 data, .param .u64 flag, .param .u64 out) {",
    ".reg .u64 %f;",
    ".reg .u32 %old;",
    "ld.param.u64 %f,[flag];",
    "atom.global.add.u32 %old,[%f],1;",
    "red.global.add.u32 [%f],1;",
    "atom.global.max.u32 %old,[%f],7;",
    "ret;",
    "}"
  )

  private def wild(offset: Long): Vector[String] = header ++ Vector(
    ".visible .entry wild(.param .u64 data, .param .u64 flag, .param .u64 out) {",
    ".reg .u64 %d,%a;",
    ".reg .u32 %v;",
    "ld.param.u64 %d,[data];",
    s"add.u64 %a,%d,$offset;",
    "mov.u32 %v,1;",
    "st.global.u32 [%a],%v;",
    "ret;",
    "}"
  )

  private def clustered(sync: Vector[String]): Vector[String] = header ++ Vector(
    ".visible .entry cl(.param .u64 data, .param .u64 out)",
    ".reqnctapercluster 2, 1, 1",
    "{",
    ".reg .u64 %d,%o;",
    ".reg .u32 %bid,%v;",
    ".reg .pred %first;",
    "ld.param.u64 %d,[data];",
    "ld.param.u64 %o,[out];",
    "mov.u32 %bid,%ctaid.x;",
    "setp.eq.u32 %first,%bid,0;",
    "mov.u32 %v,7;",
    "@%first st.global.u32 [%d],%v;"
  ) ++ sync ++ Vector(
    "@!%first ld.global.u32 %v,[%d];",
    "@!%first st.global.u32 [%o],%v;",
    "ret;",
    "}"
  )

  private def completion(waiter: String) = header ++ Vector(
    ".visible .entry mb(.param .u64 data, .param .u64 out) {",
    ".shared .align 8 .b64 bar;",
    ".shared .align 4 .b32 cell;",
    ".reg .u32 %t,%v;",
    ".reg .u64 %state;",
    ".reg .pred %zero,%early,%late,%p;",
    "mov.u32 %t,%tid.x;",
    "setp.eq.u32 %zero,%t,0;",
    "@%zero mbarrier.init.shared::cta.b64 [bar],1;",
    "bar.sync 0;",
    "mov.u32 %v,5;",
    "@%zero st.shared.u32 [cell],%v;",
    "@%zero mbarrier.arrive.shared::cta.b64 %state,[bar];",
    "setp.eq.u32 %early,%t,32;",
    "@!%early bra AFTER;",
    waiter,
    "ld.shared.u32 %v,[cell];",
    "AFTER:",
    "setp.eq.u32 %late,%t,64;",
    "@!%late bra DONE;",
    "ld.shared.u32 %v,[cell];",
    "DONE:",
    "ret;",
    "}"
  )

  private def deviceQuery(offset: String): Vector[String] = header ++ Vector(
    ".extern .func (.param .b32 query_retval) cudaGetDevice(.param .b64 query_pointer);",
    ".visible .entry query(.param .u64 data, .param .u64 flag, .param .u64 out) {",
    ".reg .u64 %d,%o,%a;",
    ".reg .u32 %bid,%returned;",
    "ld.param.u64 %d,[data];",
    "mov.u32 %bid,%ctaid.x;",
    s"mul.wide.u32 %o,%bid,$offset;",
    "add.u64 %a,%d,%o;",
    "{",
    ".param .b64 pointer;",
    ".param .b32 returned;",
    "st.param.b64 [pointer],%a;",
    "call.uni (returned), cudaGetDevice, (pointer);",
    "ld.param.b32 %returned,[returned];",
    "}",
    "ret;",
    "}"
  )

  test("a device runtime out-parameter written by two workgroups to one address reports a race") {
    val shared = monitor()
    assertEquals(run(deviceQuery("0"), 2, Some(shared))._1, Right(()))
    assert(shared.detected > 0L, "no race was reported")
    val apart = monitor()
    assertEquals(run(deviceQuery("16"), 2, Some(apart))._1, Right(()))
    assertEquals(apart.reports.map(_.describe), Vector.empty)
  }

  private def arrivals(before: String, after: String) = header ++ Vector(
    ".visible .entry arrivals(.param .u64 data, .param .u64 out) {",
    ".shared .align 8 .b64 bar;",
    ".shared .align 4 .b32 cell;",
    ".reg .u32 %t,%v;",
    ".reg .u64 %state;",
    ".reg .pred %zero,%a,%b,%c,%p;",
    "mov.u32 %t,%tid.x;",
    "setp.eq.u32 %zero,%t,0;",
    "@%zero mbarrier.init.shared::cta.b64 [bar],2;",
    "bar.sync 0;",
    "mov.u32 %v,5;",
    "setp.eq.u32 %a,%t,32;",
    "setp.eq.u32 %b,%t,64;",
    "setp.eq.u32 %c,%t,96;",
    "@!%a bra AFTERA;",
    before,
    "mbarrier.arrive.shared::cta.b64 %state,[bar];",
    after,
    "AFTERA:",
    "@!%b bra AFTERB;",
    "mbarrier.arrive.shared::cta.b64 %state,[bar];",
    "AFTERB:",
    "@!%c bra DONE;",
    "WAIT:",
    "mbarrier.test_wait.parity.shared::cta.b64 %p,[bar],0;",
    "@!%p bra WAIT;",
    "ld.shared.u32 %v,[cell];",
    "DONE:",
    "ret;",
    "}"
  )

  private val partial = header ++ Vector(
    ".visible .entry partial(.param .u64 data, .param .u64 out) {",
    ".shared .align 4 .b32 cell;",
    ".reg .u32 %t,%v;",
    ".reg .pred %zero,%reader;",
    "mov.u32 %t,%tid.x;",
    "mov.u32 %v,5;",
    "setp.eq.u32 %zero,%t,0;",
    "@%zero st.shared.u32 [cell],%v;",
    "setp.lt.u32 %reader,%t,32;",
    "@!%reader bra OTHER;",
    "bar.sync 1, 32;",
    "bra DONE;",
    "OTHER:",
    "setp.eq.u32 %reader,%t,32;",
    "@!%reader bra DONE;",
    "ld.shared.u32 %v,[cell];",
    "DONE:",
    "ret;",
    "}"
  )

  test("a write after a thread's mbarrier arrival is not ordered for the thread that waited on the completion") {
    val write   = "st.shared.u32 [cell],%v;"
    val checked = monitor()
    assertEquals(run(arrivals("", write), 1, Some(checked), 128)._1, Right(()))
    assert(checked.reports.exists(race => Set(race.first.thread, race.second.thread) == Set(32, 96)), "no race")
    val ordered = monitor()
    assertEquals(run(arrivals(write, ""), 1, Some(ordered), 128)._1, Right(()))
    assertEquals(ordered.reports.map(_.describe), Vector.empty)
  }

  test("a named barrier of one warp does not order its writes before a thread of another warp") {
    val checked = monitor()
    assertEquals(run(partial, 1, Some(checked), 64)._1, Right(()))
    assert(checked.reports.exists(race => Set(race.first.thread, race.second.thread) == Set(0, 32)), "no race")
  }

  private def ordinal(lines: Vector[String], text: String): Long =
    lines.filterNot(line => line.isEmpty || line.startsWith(".") || line.endsWith(":") || line == "}").indexWhere(
      _.startsWith(text)
    ).toLong

  private def run(
      lines: Vector[String],
      blocks: Int,
      races: Option[RaceMonitor],
      threads: Int = 1
  ): (Either[Fault, Unit], DeviceMemory) = {
    val kernel = compileKernel(lines.mkString("\n"))
    val memory = DeviceMemory(4096)
    val start  = memory.start.raw
    val result = execute(
      kernel,
      blocks.unsafe[Int > 0],
      threads.unsafe[Int > 0],
      Map(
        ("data": NonEmpty[String])    -> Argument.fromLong(start),
        ("partial": NonEmpty[String]) -> Argument.fromLong(start),
        ("flag": NonEmpty[String])    -> Argument.fromLong(start + 256L),
        ("ticket": NonEmpty[String])  -> Argument.fromLong(start + 256L),
        ("out": NonEmpty[String])     -> Argument.fromLong(start + 512L)
      ),
      memory,
      TaskControl(races = races)
    )
    (result, memory)
  }

  private def monitor() = RaceMonitor(_ => Right(()))

  private def names(checked: RaceMonitor, first: Long, second: Long): Boolean =
    checked.reports.exists(race => race.first.instruction == first && race.second.instruction == second)

  private val fence = "fence.acq_rel.gpu;"

  test("a last-block reduction without a fence reports a race naming the store and the load") {
    val lines   = lastBlock("", "")
    val checked = monitor()
    assertEquals(run(lines, 2, Some(checked))._1, Right(()))
    val store = ordinal(lines, "st.global.u32 [%a]")
    val load  = ordinal(lines, "ld.global.u32 %x,[%p];")
    assert(checked.detected > 0L, "no race was reported")
    assert(names(checked, store, load), s"no report names $store and $load: ${checked.reports.map(_.describe)}")
  }

  test("a last-block reduction with the fences on both sides reports nothing") {
    val checked = monitor()
    assertEquals(run(lastBlock(fence, fence), 2, Some(checked))._1, Right(()))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("a last-block reduction with a fence only at workgroup scope reports a race") {
    val checked = monitor()
    assertEquals(run(lastBlock("fence.acq_rel.cta;", "fence.acq_rel.cta;"), 2, Some(checked))._1, Right(()))
    assert(checked.detected > 0L, "no race was reported")
  }

  test("a workgroup-scope atomic counter does not order the data of another workgroup") {
    val checked = monitor()
    val counter = "atom.add.global.relaxed.cta.u32 %old,[%t],1;"
    assertEquals(run(lastBlock(fence, fence, counter), 2, Some(checked))._1, Right(()))
    assert(checked.detected > 0L, "no race was reported")
  }

  test("a device-scope atomic counter orders the data of another workgroup") {
    val checked = monitor()
    val counter = "atom.add.global.relaxed.gpu.u32 %old,[%t],1;"
    assertEquals(run(lastBlock(fence, fence, counter), 2, Some(checked))._1, Right(()))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("a flag released at workgroup scope and read from another workgroup reports a race on the data") {
    val lines   = flag("st.release.cta.global.u32 [%f],%v;", "ld.acquire.cta.global.u32 %seen,[%f];")
    val checked = monitor()
    assertEquals(run(lines, 2, Some(checked))._1, Right(()))
    val store = ordinal(lines, "st.global.u32 [%d]")
    val load  = ordinal(lines, "ld.global.u32 %x,[%d];")
    assert(names(checked, store, load), s"no report names $store and $load: ${checked.reports.map(_.describe)}")
  }

  test("a flag released and acquired at device scope orders the data") {
    val lines   = flag("st.release.gpu.global.u32 [%f],%v;", "ld.acquire.gpu.global.u32 %seen,[%f];")
    val checked = monitor()
    assertEquals(run(lines, 2, Some(checked))._1, Right(()))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("a flag written and read relaxed does not order the data") {
    val lines   = flag("st.relaxed.gpu.global.u32 [%f],%v;", "ld.relaxed.gpu.global.u32 %seen,[%f];")
    val checked = monitor()
    assertEquals(run(lines, 2, Some(checked))._1, Right(()))
    assert(checked.detected > 0L, "no race was reported")
  }

  test("atomics on global memory report nothing") {
    val checked          = monitor()
    val (result, memory) = run(counters, 4, Some(checked))
    assertEquals(result, Right(()))
    assertEquals(memory.readInt32(GuestAddress(memory.start.raw + 256L)).toOption, Some(13))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("a cluster barrier orders global accesses of the cluster's workgroups") {
    val sync    = Vector("barrier.cluster.arrive.release.aligned;", "barrier.cluster.wait.acquire.aligned;")
    val checked = monitor()
    assertEquals(run(clustered(sync), 2, Some(checked))._1, Right(()))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
    val racy = monitor()
    assertEquals(run(clustered(Vector.empty), 2, Some(racy))._1, Right(()))
    assert(racy.detected > 0L, "no race was reported")
  }

  test("a completed mbarrier phase orders shared accesses for the threads that waited on it only") {
    val wait    = Vector("WAIT:", "mbarrier.test_wait.parity.shared::cta.b64 %p,[bar],0;", "@!%p bra WAIT;")
    val checked = monitor()
    assertEquals(run(completion(wait.mkString("\n")), 1, Some(checked), 96)._1, Right(()))
    val threads = checked.reports.map(race => Set(race.first.thread, race.second.thread))
    assert(threads.exists(_.contains(64)), s"the thread that did not wait was not reported: $threads")
    assert(threads.forall(!_.contains(32)), s"the thread that waited was reported: $threads")
  }

  private def bulkStore(stride: Int): Vector[String] = Vector(
    ".version 8.6",
    ".target sm_100",
    ".address_size 64",
    ".visible .entry bulk(.param .u64 out) {",
    ".shared .align 16 .b8 data[32];",
    ".reg .u64 %out,%off;",
    ".reg .u32 %bid;",
    "st.shared.u64 [data],1;",
    "fence.proxy.async.shared::cta;",
    "ld.param.u64 %out,[out];",
    "mov.u32 %bid,%ctaid.x;",
    s"mul.wide.u32 %off,%bid,$stride;",
    "add.u64 %out,%out,%off;",
    "cp.async.bulk.global.shared::cta.bulk_group [%out],[data],32;",
    "cp.async.bulk.commit_group;",
    "cp.async.bulk.wait_group.read 0;",
    "ret;",
    "}"
  )

  test("asynchronous bulk stores of two workgroups to one address report a race and to their own report nothing") {
    val shared = monitor()
    assertEquals(run(bulkStore(0), 2, Some(shared))._1, Right(()))
    assert(shared.detected > 0L, "no race was reported")
    val apart = monitor()
    assertEquals(run(bulkStore(32), 2, Some(apart))._1, Right(()))
    assertEquals(apart.reports.map(_.describe), Vector.empty)
  }

  test("with checks off the racy kernels report nothing and no global shadow is built") {
    val before = GlobalRaceShadow.created
    assertEquals(run(lastBlock("", ""), 2, None)._1, Right(()))
    assertEquals(GlobalRaceShadow.created, before)
  }

  test("an address outside every allocation builds no shadow and an access just inside builds one page") {
    val checked = monitor()
    assert(run(wild(0x10000000L), 1, Some(checked))._1.isLeft)
    assert(run(wild(4094L), 1, Some(checked))._1.isLeft)
    assertEquals(checked.globalPages, 0L)
    val inside = monitor()
    assertEquals(run(wild(4092L), 1, Some(inside))._1, Right(()))
    assertEquals(inside.globalPages, 1L)
    assert(inside.globalBytes < (1L << 16), s"${inside.globalBytes}")
  }
}
