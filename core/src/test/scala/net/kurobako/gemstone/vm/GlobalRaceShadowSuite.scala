package net.kurobako.gemstone.vm

import net.kurobako.gemstone.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.GlobalRaceShadow.*
import net.kurobako.gemstone.vm.LaunchGeometry.*
import scala.collection.mutable.ArrayBuffer

class GlobalRaceShadowSuite extends Suite {

  private val first  = AllocationId(1L)
  private val second = AllocationId(2L)

  private class Fixture(groups: Int = 8, size: Int = 1 << 16) {
    val printed: ArrayBuffer[Event] = ArrayBuffer.empty[Event]
    val monitor: RaceMonitor        = RaceMonitor { event => printed += event; Right(()) }
    val memory: ArrayMemory         = ArrayMemory(first -> size, second -> 64)
    val shadow: GlobalRaceShadow    = GlobalRaceShadow(monitor, "k", memory, groups)
    val a: GroupRace                = shadow.group(0, Coordinates(0, 0, 0), -1)
    val b: GroupRace                = shadow.group(1, Coordinates(1, 0, 0), -1)
    val c: GroupRace                = shadow.group(2, Coordinates(2, 0, 0), -1)

    def at(id: AllocationId, offset: Long): Long = memory.address(id, offset.unsafe[Long >= 0]).toOption.get.raw

    def plain(group: GroupRace, thread: Int, site: Long, offset: Long, write: Boolean, bytes: Int = 4): Unit =
      group.access(
        thread,
        site,
        at(first, offset),
        bytes,
        write,
        strong = false,
        Workgroup,
        acquire = false,
        release = false
      )

    def strong(
        group: GroupRace,
        site: Long,
        offset: Long,
        write: Boolean,
        scope: Int = Device,
        acquire: Boolean = false,
        release: Boolean = false
    ): Unit = group.access(0, site, at(first, offset), 4, write, strong = true, scope, acquire, release)

    def relaxed(group: GroupRace, site: Long, offset: Long): Unit =
      group.access(0, site, at(first, offset), 4, write = true, strong = false, Device, false, false, relaxed = true)
  }

  test("a plain write and read from different workgroups race and the report names both") {
    val f = Fixture()
    f.plain(f.a, 3, 0x10L, 8L, write = true)
    f.plain(f.b, 5, 0x20L, 8L, write = false)
    assertEquals(f.monitor.detected, 1L)
    val race = f.monitor.reports.head
    assertEquals((race.first.instruction, race.second.instruction), (0x10L, 0x20L))
    assertEquals((race.first.thread, race.second.thread), (3, 5))
    assertEquals((race.first.group, race.second.group), (Some(Coordinates(0, 0, 0)), Some(Coordinates(1, 0, 0))))
    assertEquals((race.allocation, race.offset), (Some(1L), 8L))
    assert(race.describe.contains("global memory allocation 1"), race.describe)
  }

  test("one workgroup never races itself, and reads alone never race") {
    val f = Fixture()
    f.plain(f.a, 0, 1L, 0L, write = true)
    f.plain(f.a, 1, 2L, 0L, write = true)
    f.plain(f.b, 0, 3L, 64L, write = false)
    f.plain(f.c, 0, 4L, 64L, write = false)
    assertEquals(f.monitor.detected, 0L)
  }

  test("disjoint bytes of one granule do not race and overlapping bytes do") {
    val f = Fixture()
    f.plain(f.a, 0, 1L, 0L, write = true, bytes = 1)
    f.plain(f.b, 0, 2L, 1L, write = true, bytes = 1)
    assertEquals(f.monitor.detected, 0L)
    f.plain(f.c, 0, 3L, 0L, write = false, bytes = 4)
    assertEquals(f.monitor.detected, 1L)
  }

  test("an access that straddles two granules races on the second") {
    val f = Fixture()
    f.plain(f.a, 0, 1L, 6L, write = true, bytes = 4)
    f.plain(f.b, 0, 2L, 9L, write = false, bytes = 1)
    assertEquals(f.monitor.detected, 1L)
    assertEquals(f.monitor.reports.head.offset, 9L)
  }

  test("a device scope release store and acquire load order the data between workgroups") {
    val f = Fixture()
    f.plain(f.a, 0, 1L, 0L, write = true)
    f.strong(f.a, 2L, 128L, write = true, release = true)
    f.strong(f.b, 3L, 128L, write = false, acquire = true)
    f.plain(f.b, 0, 4L, 0L, write = false)
    assertEquals(f.monitor.detected, 0L)
  }

  test("a workgroup scope flag orders nothing between workgroups") {
    val f = Fixture()
    f.plain(f.a, 0, 1L, 0L, write = true)
    f.strong(f.a, 2L, 128L, write = true, scope = Workgroup, release = true)
    f.strong(f.b, 3L, 128L, write = false, scope = Workgroup, acquire = true)
    f.plain(f.b, 0, 4L, 0L, write = false)
    assert(
      f.monitor.reports.exists(r => r.first.instruction == 1L && r.second.instruction == 4L),
      f.monitor.reports.map(_.describe).toString
    )
  }

  test("a release at workgroup scope and an acquire at device scope race on the data") {
    val f = Fixture()
    f.plain(f.a, 0, 1L, 0L, write = true)
    f.strong(f.a, 2L, 128L, write = true, scope = Workgroup, release = true)
    f.strong(f.b, 3L, 128L, write = false, acquire = true)
    f.plain(f.b, 0, 4L, 0L, write = false)
    assert(f.monitor.reports.exists(r => r.first.instruction == 1L && r.second.instruction == 4L))
  }

  test("a relaxed flag orders nothing") {
    val f = Fixture()
    f.plain(f.a, 0, 1L, 0L, write = true)
    f.strong(f.a, 2L, 128L, write = true)
    f.strong(f.b, 3L, 128L, write = false)
    f.plain(f.b, 0, 4L, 0L, write = false)
    assert(f.monitor.reports.exists(r => r.first.instruction == 1L && r.second.instruction == 4L))
  }

  test("a store is ordered after reads made before a relaxed publish once its workgroup observed the publish") {
    val f = Fixture()
    f.plain(f.a, 0, 1L, 0L, write = false)
    f.relaxed(f.a, 2L, 128L)
    f.strong(f.b, 3L, 128L, write = false)
    f.plain(f.b, 0, 4L, 0L, write = true)
    assertEquals(f.monitor.detected, 0L)
  }

  test("a store stays unordered after reads made after the relaxed publish") {
    val f = Fixture()
    f.relaxed(f.a, 2L, 128L)
    f.plain(f.a, 0, 1L, 0L, write = false)
    f.strong(f.b, 3L, 128L, write = false)
    f.plain(f.b, 0, 4L, 0L, write = true)
    assert(f.monitor.reports.exists(r => r.first.instruction == 1L && r.second.instruction == 4L))
  }

  test("a store of a workgroup that never observed the relaxed publish races with the earlier read") {
    val f = Fixture()
    f.plain(f.a, 0, 1L, 0L, write = false)
    f.relaxed(f.a, 2L, 128L)
    f.plain(f.b, 0, 4L, 0L, write = true)
    assert(f.monitor.reports.exists(r => r.first.instruction == 1L && r.second.instruction == 4L))
  }

  test("a plain load of the relaxed publish does not order a store after the earlier read") {
    val f = Fixture()
    f.plain(f.a, 0, 1L, 0L, write = false)
    f.relaxed(f.a, 2L, 128L)
    f.plain(f.b, 0, 3L, 128L, write = false)
    f.plain(f.b, 0, 4L, 0L, write = true)
    assert(f.monitor.reports.exists(r => r.first.instruction == 1L && r.second.instruction == 4L))
  }

  test("a read is not ordered after a write of the publisher by observing a relaxed publish") {
    val f = Fixture()
    f.plain(f.a, 0, 1L, 0L, write = true)
    f.relaxed(f.a, 2L, 128L)
    f.strong(f.b, 3L, 128L, write = false)
    f.plain(f.b, 0, 4L, 0L, write = false)
    assert(f.monitor.reports.exists(r => r.first.instruction == 1L && r.second.instruction == 4L))
  }

  test("a write is not ordered after a write of the publisher by observing a relaxed publish") {
    val f = Fixture()
    f.plain(f.a, 0, 1L, 0L, write = true)
    f.plain(f.a, 0, 5L, 8L, write = false)
    f.relaxed(f.a, 2L, 128L)
    f.strong(f.b, 3L, 128L, write = false)
    f.plain(f.b, 0, 4L, 0L, write = true)
    assert(f.monitor.reports.exists(r => r.first.instruction == 1L && r.second.instruction == 4L))
  }

  test("two relaxed stores of one address from different workgroups still race after an observation") {
    val f = Fixture()
    f.relaxed(f.a, 1L, 0L)
    f.relaxed(f.a, 2L, 128L)
    f.strong(f.b, 3L, 128L, write = false)
    f.relaxed(f.b, 4L, 0L)
    assert(f.monitor.reports.exists(r => r.first.instruction == 1L && r.second.instruction == 4L))
  }

  test("the reads a relaxed publish was made after carry through a chain of relaxed publishes") {
    val f = Fixture()
    f.plain(f.a, 0, 1L, 0L, write = false)
    f.relaxed(f.a, 2L, 128L)
    f.strong(f.b, 3L, 128L, write = false)
    f.relaxed(f.b, 5L, 136L)
    f.strong(f.c, 6L, 136L, write = false)
    f.plain(f.c, 0, 4L, 0L, write = true)
    assertEquals(f.monitor.detected, 0L)
  }

  test("a deferred load takes a publish that a store made while the load was between its check and its read") {
    val f    = Fixture()
    val flag = f.at(first, 128L)
    f.b.access(0, 3L, flag, 4, write = false, strong = true, Device, acquire = true, release = false, deferred = true)
    f.plain(f.a, 0, 1L, 0L, write = true)
    f.a.access(0, 2L, flag, 4, write = true, strong = true, Device, acquire = false, release = true)
    f.b.observe(flag, Device, acquire = true)
    f.plain(f.b, 0, 4L, 0L, write = false)
    assertEquals(f.monitor.detected, 0L)
  }

  test("a load that takes before it reads misses a publish made in between and the data races") {
    val f    = Fixture()
    val flag = f.at(first, 128L)
    f.b.access(0, 3L, flag, 4, write = false, strong = true, Device, acquire = true, release = false)
    f.plain(f.a, 0, 1L, 0L, write = true)
    f.a.access(0, 2L, flag, 4, write = true, strong = true, Device, acquire = false, release = true)
    f.plain(f.b, 0, 4L, 0L, write = false)
    assert(f.monitor.reports.exists(r => r.first.instruction == 1L && r.second.instruction == 4L))
  }

  test("a deferred load orders nothing until it observes") {
    val f    = Fixture()
    val flag = f.at(first, 128L)
    f.plain(f.a, 0, 1L, 0L, write = true)
    f.a.access(0, 2L, flag, 4, write = true, strong = true, Device, acquire = false, release = true)
    f.b.access(0, 3L, flag, 4, write = false, strong = true, Device, acquire = true, release = false, deferred = true)
    f.plain(f.b, 0, 4L, 0L, write = false)
    assert(f.monitor.reports.exists(r => r.first.instruction == 1L && r.second.instruction == 4L))
  }

  test("a release fence before a relaxed flag and an acquire fence after a relaxed read order the data") {
    val f = Fixture()
    f.plain(f.a, 0, 1L, 0L, write = true)
    f.a.fence(acquire = false, release = true, sequential = false, Device)
    f.strong(f.a, 2L, 128L, write = true)
    f.strong(f.b, 3L, 128L, write = false)
    f.b.fence(acquire = true, release = false, sequential = false, Device)
    f.plain(f.b, 0, 4L, 0L, write = false)
    assertEquals(f.monitor.detected, 0L)
  }

  test("a relaxed read without an acquire fence orders nothing") {
    val f = Fixture()
    f.plain(f.a, 0, 1L, 0L, write = true)
    f.a.fence(acquire = false, release = true, sequential = false, Device)
    f.strong(f.a, 2L, 128L, write = true)
    f.strong(f.b, 3L, 128L, write = false)
    f.plain(f.b, 0, 4L, 0L, write = false)
    assertEquals(f.monitor.detected, 1L)
  }

  test("a workgroup scope fence orders nothing between workgroups") {
    val f = Fixture()
    f.plain(f.a, 0, 1L, 0L, write = true)
    f.a.fence(acquire = true, release = true, sequential = false, Workgroup)
    f.strong(f.a, 2L, 128L, write = true)
    f.strong(f.b, 3L, 128L, write = false)
    f.b.fence(acquire = true, release = true, sequential = false, Workgroup)
    f.plain(f.b, 0, 4L, 0L, write = false)
    assertEquals(f.monitor.detected, 1L)
  }

  test("sequential fences order through the order they ran in") {
    val f = Fixture()
    f.plain(f.a, 0, 1L, 0L, write = true)
    f.a.fence(acquire = true, release = true, sequential = true, Device)
    f.strong(f.a, 2L, 128L, write = true)
    f.strong(f.b, 3L, 128L, write = true)
    f.b.fence(acquire = true, release = true, sequential = true, Device)
    f.plain(f.b, 0, 4L, 0L, write = false)
    assertEquals(f.monitor.detected, 0L)
  }

  test("atomics at device scope never race with each other and race with plain accesses") {
    val f = Fixture()
    f.strong(f.a, 1L, 0L, write = true)
    f.strong(f.b, 2L, 0L, write = true)
    f.strong(f.c, 3L, 0L, write = true)
    assertEquals(f.monitor.detected, 0L)
    f.plain(f.c, 0, 4L, 0L, write = false)
    assertEquals(f.monitor.detected, 1L)
    assertEquals(f.monitor.reports.head.second.instruction, 4L)
  }

  test("an atomic at workgroup scope races with an atomic of another workgroup") {
    val f = Fixture()
    f.strong(f.a, 1L, 0L, write = true, scope = Workgroup)
    f.strong(f.b, 2L, 0L, write = true)
    assertEquals(f.monitor.detected, 1L)
  }

  test("cluster scope orders within a cluster and not across clusters") {
    val f   = Fixture()
    val in1 = f.shadow.group(3, Coordinates(3, 0, 0), 7)
    val in2 = f.shadow.group(4, Coordinates(4, 0, 0), 7)
    val out = f.shadow.group(5, Coordinates(5, 0, 0), 8)
    f.plain(in1, 0, 1L, 0L, write = true)
    f.strong(in1, 2L, 128L, write = true, scope = Cluster, release = true)
    f.strong(in2, 3L, 128L, write = false, scope = Cluster, acquire = true)
    f.plain(in2, 0, 4L, 0L, write = false)
    assertEquals(f.monitor.detected, 0L)
    f.strong(out, 5L, 128L, write = false, scope = Cluster, acquire = true)
    f.plain(out, 0, 6L, 0L, write = false)
    assert(f.monitor.reports.exists(r => r.first.instruction == 1L && r.second.instruction == 6L))
    assert(
      f.monitor.reports.exists(r => r.first.instruction == 2L && r.second.instruction == 5L),
      "the flag itself races"
    )
  }

  test("a grid barrier orders earlier accesses of every workgroup before later ones") {
    val f = Fixture()
    f.plain(f.a, 0, 1L, 0L, write = true)
    f.a.gridBarrier()
    f.b.gridBarrier()
    f.plain(f.b, 0, 2L, 0L, write = false)
    assertEquals(f.monitor.detected, 0L)
    f.plain(f.a, 0, 3L, 0L, write = true)
    assertEquals(f.monitor.detected, 1L)
  }

  test("an acquire release exchange chains the order through a third workgroup") {
    val f = Fixture()
    f.plain(f.a, 0, 1L, 0L, write = true)
    f.strong(f.a, 2L, 128L, write = true, release = true)
    f.strong(f.b, 3L, 128L, write = true, acquire = true, release = true)
    f.strong(f.c, 4L, 128L, write = false, acquire = true)
    f.plain(f.c, 0, 5L, 0L, write = false)
    assertEquals(f.monitor.detected, 0L)
  }

  test("an address outside every allocation builds no shadow") {
    val f = Fixture()
    f.a.access(0, 1L, 0x7fff0000L, 4, write = true, strong = false, Workgroup, acquire = false, release = false)
    f.a.access(0, 2L, -16L, 4, write = true, strong = false, Workgroup, acquire = false, release = false)
    f.a.access(0, 3L, f.at(second, 62L), 4, write = true, strong = false, Workgroup, acquire = false, release = false)
    assertEquals(f.shadow.pages, 0L)
    assertEquals(f.shadow.bytes, 0L)
  }

  test("a shadow holds only the pages of the bytes a launch touched and no more than the allocation") {
    val f = Fixture(size = 1 << 20)
    f.plain(f.a, 0, 1L, 40L, write = true)
    f.plain(f.b, 0, 2L, (1 << 20) - 4L, write = true)
    assertEquals(f.shadow.pages, 2L)
    assert(f.shadow.bytes < (1L << 16), s"${f.shadow.bytes}")
  }

  test("no shadow is counted when none is built") {
    val before = GlobalRaceShadow.created
    assertEquals(GlobalRaceShadow.created, before)
    GlobalRaceShadow(RaceMonitor(_ => Right(())), "k", ArrayMemory(), 1)
    assertEquals(GlobalRaceShadow.created, before + 1L)
  }

  test("a record dominated across clusters does not hide a cluster scoped race with the dropped record") {
    val f = Fixture(groups = 8)
    val r = f.shadow.group(3, Coordinates(3, 0, 0), 1)
    val w = f.shadow.group(4, Coordinates(4, 0, 0), 2)
    val x = f.shadow.group(5, Coordinates(5, 0, 0), 2)
    f.strong(r, 1L, 0L, write = true, release = true)
    f.strong(w, 2L, 0L, write = false, acquire = true)
    f.strong(w, 3L, 0L, write = true)
    f.strong(x, 4L, 0L, write = true, scope = Cluster)
    assert(
      f.monitor.reports.exists(race => race.first.instruction == 1L && race.second.instruction == 4L),
      f.monitor.reports.map(_.describe).toString
    )
  }

  test("a granule read by more workgroups than it has slots still reports a write unordered with the first reader") {
    val f      = Fixture(groups = 8)
    val others = (3 to 7).map(i => f.shadow.group(i, Coordinates(i.unsafe[Int >= 0], 0, 0), -1))
    val groups = Vector(f.a, f.b, f.c) ++ others.take(2)
    groups.zipWithIndex.foreach((group, i) => f.plain(group, 0, 100L + i, 0L, write = false))
    groups.drop(1).zipWithIndex.foreach((group, i) => f.strong(group, 200L + i, 128L, write = true, release = true))
    val writer = others(2)
    f.strong(writer, 300L, 128L, write = false, acquire = true)
    f.plain(writer, 0, 301L, 0L, write = true)
    assert(
      f.monitor.reports.exists(race => race.first.instruction == 100L && race.second.instruction == 301L),
      f.monitor.reports.map(_.describe).toString
    )
  }

  test("launches of one monitor share the shadow byte limit") {
    val printed = ArrayBuffer.empty[Event]
    val monitor = RaceMonitor { event => printed += event; Right(()) }
    val memory  = ArrayMemory(first -> (1 << 16))
    val one     = GlobalRaceShadow(monitor, "k", memory, 1, 3000L)
    val two     = GlobalRaceShadow(monitor, "k", memory, 1, 3000L)
    val address = memory.address(first, 0L.unsafe[Long >= 0]).toOption.get.raw
    Seq(one, two).foreach(shadow =>
      shadow.group(0, Coordinates(0, 0, 0), -1)
        .access(0, 1L, address, 4, write = true, strong = false, Workgroup, acquire = false, release = false)
    )
    assert(monitor.globalBytes <= 3000L, s"${monitor.globalBytes}")
    assert(printed.nonEmpty, "no notice was printed")
  }

  test("closing a shadow returns its bytes to the monitor's limit") {
    val monitor = RaceMonitor(_ => Right(()))
    val memory  = ArrayMemory(first -> (1 << 16))
    val address = memory.address(first, 0L.unsafe[Long >= 0]).toOption.get.raw
    val one     = GlobalRaceShadow(monitor, "k", memory, 1, 3000L)
    one.group(0, Coordinates(0, 0, 0), -1)
      .access(0, 1L, address, 4, write = true, strong = false, Workgroup, acquire = false, release = false)
    one.close()
    val two = GlobalRaceShadow(monitor, "k", memory, 1, 3000L)
    two.group(0, Coordinates(0, 0, 0), -1)
      .access(0, 1L, address, 4, write = true, strong = false, Workgroup, acquire = false, release = false)
    assertEquals(two.pages, 1L)
    assertEquals(two.bytes, one.bytes)
  }

  test("a page the limit refused is not counted") {
    val f    = Fixture()
    val tiny = GlobalRaceShadow(RaceMonitor(_ => Right(())), "k", f.memory, 1, 100L)
    tiny.group(0, Coordinates(0, 0, 0), -1)
      .access(0, 1L, f.at(first, 0L), 4, write = true, strong = false, Workgroup, acquire = false, release = false)
    assertEquals(tiny.pages, 0L)
    assertEquals(tiny.bytes, 32L)
  }

  test("a clock that ticks past the int range still orders a release before an acquire") {
    val f = Fixture()
    f.a.skip(Int.MaxValue.toLong - 2L)
    f.plain(f.a, 0, 1L, 0L, write = true)
    (0 until 4).foreach(_ => f.a.fence(acquire = false, release = true, sequential = false, Device))
    f.strong(f.a, 2L, 128L, write = true, release = true)
    f.strong(f.b, 3L, 128L, write = false, acquire = true)
    f.plain(f.b, 0, 4L, 0L, write = false)
    assertEquals(f.monitor.reports.map(_.describe), Vector.empty)
  }

  private def crowded(f: Fixture): (IndexedSeq[GroupRace], GroupRace) = {
    val others = (3 to 4).map(i => f.shadow.group(i, Coordinates(i.unsafe[Int >= 0], 0, 0), -1))
    (Vector(f.b, f.c, others.head), others(1))
  }

  test("a spilled record keeps the time of its own bytes, so a write ordered after the early byte reports nothing") {
    val f              = Fixture(groups = 8)
    val (fillers, far) = crowded(f)
    f.plain(f.a, 0, 1L, 0L, write = true, bytes = 1)
    f.strong(f.a, 2L, 128L, write = true, release = true)
    f.strong(f.b, 3L, 128L, write = false, acquire = true)
    fillers.zipWithIndex.foreach((group, i) => f.plain(group, 0, 10L + i, 1L + i, write = true, bytes = 1))
    f.plain(f.a, 0, 4L, 6L, write = true, bytes = 1)
    f.plain(far, 0, 5L, 5L, write = true, bytes = 1)
    f.plain(f.b, 0, 6L, 0L, write = true, bytes = 1)
    assertEquals(f.monitor.reports.map(_.describe), Vector.empty)
  }

  test("a spilled record keeps the scope of its own bytes, so two device scope atomics report nothing") {
    val f              = Fixture(groups = 8)
    val (fillers, far) = crowded(f)
    f.a.access(0, 1L, f.at(first, 0L), 1, write = true, strong = true, Workgroup, acquire = false, release = false)
    fillers.zipWithIndex.foreach((group, i) => f.plain(group, 0, 10L + i, 1L + i, write = true, bytes = 1))
    f.a.access(0, 2L, f.at(first, 6L), 1, write = true, strong = true, Device, acquire = false, release = false)
    f.plain(far, 0, 5L, 5L, write = true, bytes = 1)
    f.b.access(0, 3L, f.at(first, 6L), 1, write = true, strong = true, Device, acquire = false, release = false)
    assertEquals(f.monitor.reports.map(_.describe), Vector.empty)
  }

  test("the page objects count against the shadow bytes") {
    val f = Fixture()
    f.plain(f.a, 0, 1L, 0L, write = true)
    assert(f.shadow.bytes > 16L * 4L * 28L, s"${f.shadow.bytes}")
  }

  private class Chain(limit: Long, groups: Int) {
    val printed: ArrayBuffer[Event] = ArrayBuffer.empty[Event]
    val monitor: RaceMonitor        = RaceMonitor { event => printed += event; Right(()) }
    val memory: ArrayMemory         = ArrayMemory(first -> 4096)
    val shadow: GlobalRaceShadow    = GlobalRaceShadow(monitor, "k", memory, groups, limit)
    private val data                = memory.address(first, 0L.unsafe[Long >= 0]).toOption.get.raw
    private val flag                = memory.address(first, 64L.unsafe[Long >= 0]).toOption.get.raw

    def notices: Int = printed.count(_.toString.contains("shadow limit"))

    /** Each group takes the flag with an acquire unless `unordered` names it, reads and rewrites the data the previous
      * group wrote, and publishes the flag with a release, as a decoupled look-back does.
      */
    def run(until: Int, unordered: Set[Int] = Set.empty): Unit = (0 until until).foreach { i =>
      val group = shadow.group(i, Coordinates(i.unsafe[Int >= 0], 0, 0), -1)
      if (!unordered(i))
        group.access(0, 1L, flag, 4, write = false, strong = true, Device, acquire = true, release = false)
      group.access(0, 2L, data, 4, write = false, strong = false, Workgroup, acquire = false, release = false)
      group.access(0, 3L, data, 4, write = true, strong = false, Workgroup, acquire = false, release = false)
      group.access(0, 4L, flag, 4, write = true, strong = true, Device, acquire = false, release = true)
      group.retire()
    }
  }

  test("a look-back chain under the limit reports nothing and its clocks count against the shadow bytes") {
    val chain = Chain(1L << 30, 200)
    chain.run(200)
    assertEquals(chain.monitor.reports.map(_.describe), Vector.empty)
    assertEquals(chain.notices, 0)
    assert(chain.shadow.bytes > 8192L, s"${chain.shadow.bytes}")
  }

  test("a look-back chain under the limit still reports a group that skipped its acquire") {
    val chain = Chain(1L << 30, 40)
    chain.run(40, unordered = Set(20))
    assert(
      chain.monitor.reports.exists(race => race.first.instruction == 3L && race.second.instruction == 2L),
      chain.monitor.reports.map(_.describe).toString
    )
    assertEquals(chain.notices, 0)
  }

  test("retired groups give their clocks back, so a long chain holds only the flag's clock") {
    val chain = Chain(1L << 30, 2000)
    chain.run(2000)
    assertEquals(chain.monitor.reports.map(_.describe), Vector.empty)
    assert(chain.shadow.bytes < 200000L, s"${chain.shadow.bytes}")
  }

  test("a chain longer than the limit stays inside it, prints one notice, and reports nothing false") {
    val limit = 16L * 1024L
    val chain = Chain(limit, 2000)
    chain.run(2000)
    assert(chain.shadow.bytes <= limit, s"${chain.shadow.bytes}")
    assertEquals(chain.notices, 1)
    assertEquals(chain.monitor.reports.map(_.describe), Vector.empty)
  }

  test("a launch that synchronises on many addresses stays within the limit") {
    val limit            = 64L * 1024L
    val printed          = ArrayBuffer.empty[Event]
    val monitor          = RaceMonitor { event => printed += event; Right(()) }
    val memory           = ArrayMemory(first -> (1 << 20))
    val shadow           = GlobalRaceShadow(monitor, "k", memory, 2, limit)
    val writer           = shadow.group(0, Coordinates(0, 0, 0), -1)
    val reader           = shadow.group(1, Coordinates(1, 0, 0), -1)
    def at(i: Int): Long = memory.address(first, (i * 8L).unsafe[Long >= 0]).toOption.get.raw
    (0 until 20000).foreach { i =>
      writer.access(0, i.toLong, at(i), 4, write = true, strong = true, Device, acquire = false, release = true)
      reader.access(0, i.toLong, at(i), 4, write = false, strong = true, Device, acquire = true, release = false)
    }
    assert(shadow.bytes <= limit, s"${shadow.bytes}")
    assert(shadow.addresses * 64L <= limit, s"${shadow.addresses} addresses")
    assert(printed.exists(_.toString.contains("shadow limit")), printed.toString)
  }

  test("an address the limit refused counts as ordered") {
    val monitor = RaceMonitor(_ => Right(()))
    val memory  = ArrayMemory(first -> 64)
    val shadow  = GlobalRaceShadow(monitor, "k", memory, 2, 1L)
    val a       = shadow.group(0, Coordinates(0, 0, 0), -1)
    val b       = shadow.group(1, Coordinates(1, 0, 0), -1)
    val address = memory.address(first, 0L.unsafe[Long >= 0]).toOption.get.raw
    a.access(0, 1L, address, 4, write = true, strong = true, Device, acquire = false, release = true)
    b.access(0, 2L, address, 4, write = false, strong = true, Device, acquire = true, release = false)
    assertEquals(monitor.detected, 0L)
  }

  private def plainAt(group: GroupRace, site: Long, address: Long, write: Boolean): Unit =
    group.access(0, site, address, 4, write, strong = false, Workgroup, acquire = false, release = false)

  private def clusterRelease(group: GroupRace, site: Long, address: Long): Unit =
    group.access(0, site, address, 4, write = true, strong = true, Cluster, acquire = false, release = true)

  private def clusterAcquire(group: GroupRace, site: Long, address: Long): Unit =
    group.access(0, site, address, 4, write = false, strong = true, Cluster, acquire = true, release = false)

  test("a SyncVar the limit refused still orders a cluster scoped acquire") {
    val monitor                = RaceMonitor(_ => Right(()))
    val memory                 = ArrayMemory(first -> (1 << 16))
    val shadow                 = GlobalRaceShadow(monitor, "k", memory, 2, 2300L)
    val a                      = shadow.group(0, Coordinates(0, 0, 0), 0)
    val b                      = shadow.group(1, Coordinates(1, 0, 0), 0)
    def at(offset: Long): Long = memory.address(first, offset.unsafe[Long >= 0]).toOption.get.raw
    val flag                   = at(0L)
    val data                   = at(8L)
    plainAt(b, 0L, at(16L), write = false)
    plainAt(a, 1L, data, write = true)
    clusterRelease(a, 2L, flag)
    clusterAcquire(b, 3L, flag)
    plainAt(b, 4L, data, write = false)
    assertEquals(shadow.addresses, 0L)
    assertEquals(monitor.reports.map(_.describe), Vector.empty)
  }

  test("a cluster clock the limit refused still orders a cluster scoped acquire") {
    val monitor                = RaceMonitor(_ => Right(()))
    val memory                 = ArrayMemory(first -> (1 << 16))
    val shadow                 = GlobalRaceShadow(monitor, "k", memory, 2, 2540L)
    val a                      = shadow.group(0, Coordinates(0, 0, 0), 0)
    val b                      = shadow.group(1, Coordinates(1, 0, 0), 0)
    def at(offset: Long): Long = memory.address(first, offset.unsafe[Long >= 0]).toOption.get.raw
    val flag                   = at(0L)
    val data                   = at(8L)
    plainAt(b, 0L, at(16L), write = false)
    plainAt(a, 1L, data, write = true)
    clusterRelease(a, 2L, flag)
    clusterAcquire(b, 3L, flag)
    plainAt(b, 4L, data, write = false)
    assertEquals(shadow.addresses, 1L)
    assertEquals(monitor.reports.map(_.describe), Vector.empty)
  }

  test("a saturated device clock still orders a later cluster scoped acquire") {
    val monitor                = RaceMonitor(_ => Right(()))
    val memory                 = ArrayMemory(first -> (1 << 16))
    val shadow                 = GlobalRaceShadow(monitor, "k", memory, 2, 2530L)
    val a                      = shadow.group(0, Coordinates(0, 0, 0), 0)
    val b                      = shadow.group(1, Coordinates(1, 0, 0), 0)
    def at(offset: Long): Long = memory.address(first, offset.unsafe[Long >= 0]).toOption.get.raw
    val flag                   = at(0L)
    val data                   = at(8L)
    plainAt(b, 0L, at(16L), write = false)
    plainAt(a, 1L, data, write = true)
    a.access(0, 2L, flag, 4, write = true, strong = true, Device, acquire = false, release = true)
    clusterRelease(a, 3L, flag)
    clusterAcquire(b, 4L, flag)
    plainAt(b, 5L, data, write = false)
    assertEquals(monitor.reports.map(_.describe), Vector.empty)
  }

  test("an access that finds the launch closed prints no limit notice") {
    val printed = ArrayBuffer.empty[Event]
    val monitor = RaceMonitor { event => printed += event; Right(()) }
    val memory  = ArrayMemory(first -> 64)
    val shadow  = GlobalRaceShadow(monitor, "k", memory, 1, 1L)
    val group   = shadow.group(0, Coordinates(0, 0, 0), -1)
    val address = memory.address(first, 0L.unsafe[Long >= 0]).toOption.get.raw
    shadow.close()
    group.access(0, 1L, address, 4, write = true, strong = true, Device, acquire = false, release = true)
    shadow.syncFor(address)
    assert(!printed.exists(_.toString.contains("shadow limit")), printed.toString)
  }

  test(
    "a clock the limit refused orders its group after everything, so no access races that did not with full clocks"
  ) {
    val operations                                        = 400
    def script(seed: Long): Seq[(Int, Int, Int, Boolean)] = {
      val random = scala.util.Random(seed)
      Seq.tabulate(operations)(_ => (random.nextInt(6), random.nextInt(7), random.nextInt(4), random.nextBoolean()))
    }
    def racing(seed: Long, limit: Long): Set[Int] = {
      val monitor                = RaceMonitor(_ => Right(()))
      val memory                 = ArrayMemory(first -> 4096)
      val shadow                 = GlobalRaceShadow(monitor, "k", memory, 6, limit)
      val groups                 = Vector.tabulate(6)(i => shadow.group(i, Coordinates(i.unsafe[Int >= 0], 0, 0), -1))
      def at(offset: Long): Long = memory.address(first, offset.unsafe[Long >= 0]).toOption.get.raw
      script(seed).zipWithIndex.flatMap { case ((who, kind, cell, write), site) =>
        val group  = groups(who)
        val before = monitor.detected
        kind match {
          case 0 | 1 | 2 | 3 =>
            group.access(0, site.toLong, at(cell * 8L), 4, write, strong = false, Workgroup, false, false)
          case 4 =>
            group.access(0, site.toLong, at(256L + cell * 8L), 4, write = true, strong = true, Device, false, true)
          case 5 =>
            group.access(0, site.toLong, at(256L + cell * 8L), 4, write = false, strong = true, Device, true, false)
          case _ => group.fence(acquire = write, release = !write, sequential = false, Device)
        }
        Option.when(monitor.detected > before)(site)
      }.toSet
    }
    val degraded = for {
      seed  <- 0L until 24L
      limit <- Seq(900L, 1200L, 1600L, 2400L, 4000L)
    } yield {
      val full  = racing(seed, 1L << 30)
      val small = racing(seed, limit)
      assert(small.subsetOf(full), s"seed $seed limit $limit reported ${small -- full} that the full clocks did not")
      small != full
    }
    assert(degraded.contains(true), "no limit changed any finding, so the property was not exercised")
  }

  test("a read clock the limit refused orders every write after a read, so relaxed publishes never add a report") {
    val operations                                        = 500
    def script(seed: Long): Seq[(Int, Int, Int, Boolean)] = {
      val random = scala.util.Random(seed)
      Seq.tabulate(operations)(_ => (random.nextInt(6), random.nextInt(9), random.nextInt(4), random.nextBoolean()))
    }
    def racing(seed: Long, limit: Long): Set[Int] = {
      val monitor                = RaceMonitor(_ => Right(()))
      val memory                 = ArrayMemory(first -> 4096)
      val shadow                 = GlobalRaceShadow(monitor, "k", memory, 6, limit)
      val groups                 = Vector.tabulate(6)(i => shadow.group(i, Coordinates(i.unsafe[Int >= 0], 0, 0), -1))
      def at(offset: Long): Long = memory.address(first, offset.unsafe[Long >= 0]).toOption.get.raw
      script(seed).zipWithIndex.flatMap { case ((who, kind, cell, write), site) =>
        val group  = groups(who)
        val before = monitor.detected
        val flag   = at(256L + cell * 8L)
        kind match {
          case 0 | 1 | 2 | 3 =>
            group.access(0, site.toLong, at(cell * 8L), 4, write, strong = false, Workgroup, false, false)
          case 4 =>
            group.access(0, site.toLong, flag, 4, write = true, strong = true, Device, false, true)
          case 5 =>
            group.access(0, site.toLong, flag, 4, write = false, strong = true, Device, true, false)
          case 6 | 7 =>
            group.access(0, site.toLong, flag, 4, write = true, strong = false, Device, false, false, relaxed = true)
          case _ =>
            group.access(0, site.toLong, flag, 4, write = false, strong = true, Device, false, false, deferred = true)
            group.observe(flag, Device, acquire = false)
        }
        Option.when(monitor.detected > before)(site)
      }.toSet
    }
    val degraded = for {
      seed  <- 0L until 24L
      limit <- Seq(900L, 1200L, 1600L, 2400L, 4000L)
    } yield {
      val full  = racing(seed, 1L << 30)
      val small = racing(seed, limit)
      assert(small.subsetOf(full), s"seed $seed limit $limit reported ${small -- full} that the full clocks did not")
      small != full
    }
    assert(degraded.contains(true), "no limit changed any finding, so the property was not exercised")
  }

  test("retired groups give their read clocks back, so a long relaxed chain holds only the flag's clocks") {
    def peak(retire: Boolean): Long = {
      val groups                 = 1000
      val monitor                = RaceMonitor(_ => Right(()))
      val memory                 = ArrayMemory(first -> (1 << 16))
      val shadow                 = GlobalRaceShadow(monitor, "k", memory, groups, 1L << 30)
      def at(offset: Long): Long = memory.address(first, offset.unsafe[Long >= 0]).toOption.get.raw
      (0 until groups).foreach { i =>
        val group = shadow.group(i, Coordinates(i.unsafe[Int >= 0], 0, 0), -1)
        group.access(0, 1L, at(0L), 4, write = false, strong = true, Device, false, false, deferred = true)
        group.observe(at(0L), Device, acquire = false)
        group.access(0, 3L, at(0L), 4, write = true, strong = false, Device, false, false, relaxed = true)
        if (retire) group.retire()
      }
      shadow.bytes
    }
    val retired   = peak(retire = true)
    val unretired = peak(retire = false)
    assert(retired < 400000L, s"$retired")
    assert(unretired > 4 * retired, s"$unretired against $retired")
  }

  test("a deferred take runs for a workgroup whose first entry is still lazy") {
    val f    = Fixture()
    val flag = f.at(first, 128L)
    f.plain(f.a, 0, 1L, 0L, write = true)
    f.a.access(0, 2L, flag, 4, write = true, strong = true, Device, acquire = false, release = true)
    f.b.observe(flag, Device, acquire = true)
    f.plain(f.b, 0, 4L, 0L, write = false)
    assertEquals(f.monitor.detected, 0L)
  }
}
