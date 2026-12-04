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

  test("workgroups on several threads report each pair once and lose no race") {
    val f       = Fixture(groups = 16)
    val writers = (0 until 8).map(i => f.shadow.group(8 + i, Coordinates(i.unsafe[Int >= 0], 0, 0), -1))
    val threads = writers.zipWithIndex.map((group, i) =>
      Thread(() => for (n <- 0 until 200) f.plain(group, i, 0x100L + i, n * 4L % 4096L, write = true))
    )
    threads.foreach(_.start())
    threads.foreach(_.join())
    assert(f.monitor.detected > 0L)
    assert(f.monitor.reports.size <= 64)
  }
}
