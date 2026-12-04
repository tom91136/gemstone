package net.kurobako.gemstone.isa.ptx

import execution.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.nvidia.*
import net.kurobako.gemstone.isa.nvidia.VMIR.*
import net.kurobako.gemstone.isa.nvidia.fixtures.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.*

class SharedRaceSuite extends Suite {

  private def reduction(barrier: String): Vector[String] = Vector(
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
  )

  private val atomics: Vector[String] = Vector(
    ".version 8.0",
    ".target sm_80",
    ".address_size 64",
    ".visible .entry count(.param .u64 out) {",
    ".shared .align 4 .b8 buf[16];",
    ".reg .u64 %out,%base;",
    ".reg .u32 %tid,%value,%old;",
    ".reg .pred %p;",
    "ld.param.u64 %out,[out];",
    "mov.u32 %tid,%tid.x;",
    "mov.u64 %base,buf;",
    "atom.shared.add.u32 %old,[%base],1;",
    "bar.sync 0;",
    "setp.ne.u32 %p,%tid,0;",
    "@%p bra DONE;",
    "ld.shared.u32 %value,[%base];",
    "st.global.u32 [%out],%value;",
    "DONE:",
    "ret;",
    "}"
  )

  private def ordinal(lines: Vector[String], text: String): Long =
    lines.filterNot(line => line.isEmpty || line.startsWith(".") || line.endsWith(":") || line == "}").indexWhere(
      _.startsWith(text)
    ).toLong

  private def run(lines: Vector[String], races: Option[RaceMonitor]): (Either[Fault, Unit], Option[Int]) = {
    val kernel = compileKernel(lines.mkString("\n"))
    val memory = DeviceMemory(16)
    val result = execute(
      kernel,
      1,
      64,
      Map(("out": NonEmpty[String]) -> Argument.fromLong(memory.start.raw)),
      memory,
      TaskControl(races = races)
    )
    (result, memory.readInt32(memory.start).toOption)
  }

  private def monitor() = RaceMonitor(_ => Right(()))

  test("a reduction missing its barrier reports a race naming both instructions") {
    val lines   = reduction("")
    val checked = monitor()
    assertEquals(run(lines, Some(checked))._1, Right(()))
    val store = ordinal(lines, "st.shared")
    val load  = ordinal(lines, "ld.shared")
    assert(checked.detected > 0L, "no race was reported")
    assert(
      checked.reports.exists(race => race.first.instruction == store && race.second.instruction == load),
      s"no report names the store at $store and the load at $load: ${checked.reports.map(_.describe)}"
    )
  }

  test("a reduction with its barrier reports nothing") {
    val checked = monitor()
    assertEquals(run(reduction("bar.sync 0;"), Some(checked))._1, Right(()))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("atomics on shared memory report nothing") {
    val checked         = monitor()
    val (result, value) = run(atomics, Some(checked))
    assertEquals(result, Right(()))
    assertEquals(value, Some(64))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }

  test("with checks off the racy kernel runs and no shadow is allocated") {
    val before = SharedRaceShadow.created
    assertEquals(run(reduction(""), Some(monitor()))._1, Right(()))
    assert(SharedRaceShadow.created > before, "a checked launch built no shadow on the calling thread")
    val unchecked = SharedRaceShadow.created
    assertEquals(run(reduction(""), None)._1, Right(()))
    assertEquals(SharedRaceShadow.created, unchecked)
  }

  private def boxKernel(before: String, issue: String, after: String): String =
    s""".version 8.6
.target sm_90
.address_size 64
.visible .entry box(.param .align 64 .b8 load[128], .param .align 64 .b8 store[128], .param .u32 x, .param .u32 y) {
 .shared .align 1024 .b8 box[1024];
 .shared .align 8 .b64 bar;
 .reg .u64 %map, %token;
 .reg .u32 %thread, %x, %y, %addr, %r;
 .reg .pred %p, %first, %leader;
 ld.param.u32 %x, [x];
 ld.param.u32 %y, [y];
 mov.u32 %thread, %tid.x;
 setp.eq.u32 %first, %thread, 0;
 @%first mbarrier.init.shared::cta.b64 [bar], 1;
 bar.sync 0;
 $before
 $issue
 $after
 ret;
}
"""

  private def boxRun(source: String, races: Option[RaceMonitor]): Either[Fault, Unit] = {
    val (w, h)               = (40, 20)
    val tensor               = w * h * 4
    val memory               = DeviceMemory((2 * tensor).unsafe[Int >= 0])
    def describe(base: Long) =
      TensorMaps.tiled(
        base,
        TensorMap.Element.F32,
        Vec(w.toLong, h.toLong),
        Vec(w * 4L),
        Vec(32, 8),
        swizzle = 0,
        nanFill = false
      )
    def argument(name: String, bytes: Array[Byte]): (NonEmpty[String], Argument) =
      (name.unsafe[NonEmpty[String]], Argument(Vec.from(bytes).unsafe[NonEmpty[Vec[Byte]]]))
    execute(
      compileKernel(source),
      1,
      128,
      Map(
        argument("load", describe(memory.start.raw)),
        argument("store", describe(memory.start.raw + tensor)),
        ("x": NonEmpty[String]) -> Argument.fromLong(0L),
        ("y": NonEmpty[String]) -> Argument.fromLong(0L)
      ),
      memory,
      TaskControl(races = races)
    )
  }

  private val storeBox = "@%first st.shared.u32 [box], 7;"

  private val issueLoad = Vector(
    "mov.b64 %map, load;",
    "cvta.param.u64 %map, %map;",
    "cp.async.bulk.tensor.2d.shared::cluster.global.tile.mbarrier::complete_tx::bytes [box], [%map, {%x, %y}], [bar];",
    "mbarrier.arrive.expect_tx.release.cta.shared::cta.b64 %token, [bar], 1024;"
  ).mkString("\n ")

  private val waitLoad = Vector(
    "WAIT:",
    "mbarrier.try_wait.parity.shared::cta.b64 %p, [bar], 0;",
    "@!%p bra WAIT;"
  ).mkString("\n ")

  private val fetchBox = Vector(
    "mov.b64 %map, store;",
    "cvta.param.u64 %map, %map;",
    "cp.async.bulk.tensor.2d.global.shared::cta.tile.bulk_group [%map, {%x, %y}], [box];",
    "cp.async.bulk.commit_group;",
    "cp.async.bulk.wait_group.read 0;"
  ).mkString("\n ")

  private def byLeader(leader: Int, body: String): String =
    s"setp.eq.u32 %leader, %thread, $leader;\n @!%leader bra DONE;\n $body\nDONE:"

  test("a tensor load into a box another thread stored to without a barrier reports a race") {
    val checked = monitor()
    val kernel  = boxKernel(storeBox, byLeader(32, s"$issueLoad\n $waitLoad"), "")
    assertEquals(boxRun(kernel, Some(checked)), Right(()))
    assert(checked.detected > 0L, "no race was reported")
  }

  test("a tensor store from a box another thread stored to without a barrier reports a race") {
    val checked = monitor()
    assertEquals(boxRun(boxKernel(storeBox, byLeader(32, fetchBox), ""), Some(checked)), Right(()))
    assert(checked.detected > 0L, "no race was reported")
  }

  test("a tensor load that every thread waits for on its mbarrier before reading reports nothing") {
    val read    = "mov.u32 %addr, box;\n mad.lo.u32 %addr, %thread, 4, %addr;\n ld.shared.u32 %r, [%addr];"
    val lead    = "setp.eq.u32 %leader, %thread, 0;\n @!%leader bra WAIT;"
    val checked = monitor()
    val kernel  = boxKernel("", s"$lead $issueLoad", s"$waitLoad\n $read")
    assertEquals(boxRun(kernel, Some(checked)), Right(()))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }
  test("a shared access far outside the allocation runs as with checks off and reports nothing") {
    val source = Vector(
      ".version 8.0",
      ".target sm_80",
      ".address_size 64",
      ".visible .entry far() {",
      ".shared .align 4 .b8 buf[64];",
      ".reg .u32 %tid,%addr,%value;",
      "mov.u32 %tid,%tid.x;",
      "mov.u32 %addr,buf;",
      "add.u32 %addr,%addr,0x1fff0000;",
      "mad.lo.u32 %addr,%tid,4,%addr;",
      "st.shared.u32 [%addr],%tid;",
      "ld.shared.u32 %value,[%addr];",
      "ret;",
      "}"
    ).mkString("\n")
    val checked                        = monitor()
    val kernel                         = compileKernel(source)
    def go(races: Option[RaceMonitor]) =
      execute(kernel, 1, 64, Map.empty, DeviceMemory(16), TaskControl(races = races))
    assertEquals(go(Some(checked)), go(None))
    assertEquals(checked.reports.map(_.describe), Vector.empty)
  }
}
