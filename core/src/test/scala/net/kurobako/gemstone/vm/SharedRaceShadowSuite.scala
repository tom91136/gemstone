package net.kurobako.gemstone.vm

import net.kurobako.gemstone.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.LaunchGeometry.*
import scala.collection.mutable.ArrayBuffer

class SharedRaceShadowSuite extends Suite {

  private val origin = Coordinates(0, 0, 0)

  private class Fixture(
      unitLanes: Int = 1,
      sharedBytes: Int = 1 << 22,
      groupThreads: Int = 2048,
      independent: Boolean = false
  ) {
    val printed: ArrayBuffer[Event] = ArrayBuffer.empty[Event]
    val monitor: RaceMonitor        = RaceMonitor { event => printed += event; Right(()) }
    val shadow: SharedRaceShadow    =
      SharedRaceShadow(monitor, "k", origin, sharedBytes, unitLanes, groupThreads, independent)
  }

  test("a write and a read by different threads in one interval race") {
    val f = Fixture()
    f.shadow.access(0, 0x10L, write = true, atomic = false, offset = 8L, bytes = 4)
    f.shadow.access(1, 0x20L, write = false, atomic = false, offset = 8L, bytes = 4)
    assertEquals(f.monitor.detected, 1L)
    val race = f.monitor.reports.head
    assertEquals((race.first.instruction, race.second.instruction), (0x10L, 0x20L))
    assertEquals((race.first.thread, race.second.thread), (0, 1))
    assertEquals(race.offset, 8L)
  }

  test("a barrier starts a new interval") {
    val f = Fixture()
    f.shadow.access(0, 1L, write = true, atomic = false, offset = 0L, bytes = 4)
    f.shadow.barrier()
    f.shadow.access(1, 2L, write = false, atomic = false, offset = 0L, bytes = 4)
    assertEquals(f.monitor.detected, 0L)
  }

  test("two writes by different threads race, and one thread never races itself") {
    val f = Fixture()
    f.shadow.access(3, 1L, write = true, atomic = false, offset = 0L, bytes = 4)
    f.shadow.access(3, 2L, write = true, atomic = false, offset = 0L, bytes = 4)
    f.shadow.access(3, 3L, write = false, atomic = false, offset = 0L, bytes = 4)
    assertEquals(f.monitor.detected, 0L)
    f.shadow.access(4, 4L, write = true, atomic = false, offset = 2L, bytes = 1)
    assertEquals(f.monitor.detected, 1L)
  }

  test("reads alone never race") {
    val f = Fixture()
    for (thread <- 0 until 8) f.shadow.access(thread, 1L, write = false, atomic = false, offset = 0L, bytes = 4)
    assertEquals(f.monitor.detected, 0L)
  }

  test("a write after reads by several threads races with a reader other than the writer") {
    val f = Fixture()
    f.shadow.access(0, 1L, write = false, atomic = false, offset = 0L, bytes = 4)
    f.shadow.access(1, 2L, write = false, atomic = false, offset = 0L, bytes = 4)
    f.shadow.access(0, 3L, write = true, atomic = false, offset = 0L, bytes = 4)
    assertEquals(f.monitor.detected, 1L)
    assertEquals(f.monitor.reports.head.first.thread, 1)
  }

  test("atomics do not race with each other but race with plain accesses") {
    val f = Fixture()
    f.shadow.access(0, 1L, write = true, atomic = true, offset = 0L, bytes = 4)
    f.shadow.access(1, 2L, write = true, atomic = true, offset = 0L, bytes = 4)
    assertEquals(f.monitor.detected, 0L)
    f.shadow.access(2, 3L, write = false, atomic = false, offset = 0L, bytes = 4)
    assertEquals(f.monitor.detected, 1L)
  }

  test("an atomic write races with an earlier plain read") {
    val f = Fixture()
    f.shadow.access(0, 1L, write = false, atomic = false, offset = 0L, bytes = 4)
    f.shadow.access(1, 2L, write = true, atomic = true, offset = 0L, bytes = 4)
    assertEquals(f.monitor.detected, 1L)
  }

  test("disjoint bytes do not race") {
    val f = Fixture()
    f.shadow.access(0, 1L, write = true, atomic = false, offset = 0L, bytes = 4)
    f.shadow.access(1, 2L, write = true, atomic = false, offset = 4L, bytes = 4)
    assertEquals(f.monitor.detected, 0L)
  }

  test("threads of one lockstep unit do not race with each other") {
    val f = Fixture(unitLanes = 32)
    f.shadow.access(0, 1L, write = true, atomic = false, offset = 0L, bytes = 4)
    f.shadow.access(31, 2L, write = false, atomic = false, offset = 0L, bytes = 4)
    assertEquals(f.monitor.detected, 0L)
    f.shadow.access(32, 3L, write = false, atomic = false, offset = 0L, bytes = 4)
    assertEquals(f.monitor.detected, 1L)
  }

  test("a partial barrier orders only its participants") {
    val f = Fixture()
    f.shadow.access(0, 1L, write = true, atomic = false, offset = 0L, bytes = 4)
    f.shadow.barrier(thread => thread < 2)
    f.shadow.access(1, 2L, write = false, atomic = false, offset = 0L, bytes = 4)
    assertEquals(f.monitor.detected, 0L)
    f.shadow.access(3, 3L, write = true, atomic = false, offset = 16L, bytes = 4)
    f.shadow.barrier(thread => thread < 2)
    f.shadow.access(1, 4L, write = false, atomic = false, offset = 16L, bytes = 4)
    assertEquals(f.monitor.detected, 1L)
  }

  test("a race names the module of the program that launched it") {
    val printed = ArrayBuffer.empty[Event]
    val monitor = RaceMonitor(
      event => { printed += event; Right(()) },
      Some("/artifacts/cuda/sm_89/support-13.3/lib/libcublas.so.13")
    )
    val shadow = SharedRaceShadow(monitor, "k", origin, 16, 1, 64)
    shadow.access(0, 1L, write = true, atomic = false, offset = 0L, bytes = 1)
    shadow.access(1, 2L, write = true, atomic = false, offset = 0L, bytes = 1)
    val text = printed.head match {
      case Event.Print(_, arguments, _) =>
        arguments.toVector.collectFirst { case Event.PrintArgument.Text(value) => value }.getOrElse("")
      case other => fail(s"unexpected event $other")
    }
    assert(text.contains("module '/artifacts/cuda/sm_89/support-13.3/lib/libcublas.so.13'"), text)
  }

  test("a race is printed to stderr once per pair of instructions") {
    val f = Fixture()
    for (_ <- 0 until 3) {
      f.shadow.access(0, 1L, write = true, atomic = false, offset = 0L, bytes = 4)
      f.shadow.access(1, 2L, write = false, atomic = false, offset = 0L, bytes = 4)
      f.shadow.barrier()
    }
    assertEquals(f.monitor.detected, 3L)
    assertEquals(f.printed.size, 1)
    f.printed.head match {
      case Event.Print(_, _, stream) => assertEquals(stream, Event.PrintStream.Stderr)
      case other                     => fail(s"unexpected event $other")
    }
  }

  test("shared memory beyond the first allocation is shadowed") {
    val f = Fixture()
    f.shadow.access(0, 1L, write = true, atomic = false, offset = 1L << 20, bytes = 4)
    f.shadow.access(1, 2L, write = true, atomic = false, offset = 1L << 20, bytes = 4)
    assertEquals(f.monitor.detected, 1L)
  }

  test("checks parse from the environment") {
    assertEquals(ConcurrencyChecks.fromEnvironment(Map.empty), Right(ConcurrencyChecks.Off))
    assertEquals(
      ConcurrencyChecks.fromEnvironment(Map(environment.Checks -> "races")),
      Right(ConcurrencyChecks(races = true, failOnRace = false))
    )
    assertEquals(
      ConcurrencyChecks.parse(" races , fail "),
      Right(ConcurrencyChecks(races = true, failOnRace = true))
    )
    assert(ConcurrencyChecks.parse("fail").isLeft)
    assert(ConcurrencyChecks.parse("garbage").isLeft)
  }

  test("a monitor that must fail reports a fault once a race is seen") {
    val monitor: RaceMonitor = RaceMonitor(_ => Right(()))
    assertEquals(monitor.verdict(failOnRace = true), Right(()))
    val shadow = SharedRaceShadow(monitor, "k", origin, 16, 1, 64)
    shadow.access(0, 1L, write = true, atomic = false, offset = 0L, bytes = 1)
    shadow.access(1, 2L, write = true, atomic = false, offset = 0L, bytes = 1)
    assert(monitor.verdict(failOnRace = true).isLeft)
    assertEquals(monitor.verdict(failOnRace = false), Right(()))
  }

  test("an access that straddles the end of shared memory is tracked up to the end") {
    val f = Fixture(sharedBytes = 64)
    f.shadow.access(0, 1L, write = true, atomic = false, offset = 62L, bytes = 8)
    f.shadow.access(1, 2L, write = false, atomic = false, offset = 63L, bytes = 4)
    assertEquals(f.monitor.detected, 1L)
    assertEquals(f.monitor.reports.head.offset, 63L)
  }

  test("a plain read races with an atomic from another unit after two atomics from other units") {
    val f = Fixture(unitLanes = 32)
    f.shadow.access(40, 1L, write = true, atomic = true, offset = 0L, bytes = 4)
    f.shadow.access(0, 2L, write = true, atomic = true, offset = 0L, bytes = 4)
    f.shadow.access(0, 3L, write = false, atomic = false, offset = 0L, bytes = 4)
    assertEquals(f.monitor.detected, 1L)
    assertEquals(f.monitor.reports.head.first.thread, 40)
  }

  test("a plain read from either unit of two atomic writers races") {
    val f = Fixture(unitLanes = 32)
    f.shadow.access(40, 1L, write = true, atomic = true, offset = 0L, bytes = 4)
    f.shadow.access(0, 2L, write = true, atomic = true, offset = 0L, bytes = 4)
    f.shadow.access(40, 3L, write = false, atomic = false, offset = 0L, bytes = 4)
    assertEquals(f.monitor.detected, 1L)
    assertEquals(f.monitor.reports.head.first.thread, 0)
  }

  test("atomics from three units never race with each other") {
    val f = Fixture(unitLanes = 32)
    Seq(0, 40, 70, 0, 40).foreach(t => f.shadow.access(t, 1L, write = true, atomic = true, offset = 0L, bytes = 4))
    assertEquals(f.monitor.detected, 0L)
  }

  test("an access beyond the shared size is not tracked and does not allocate") {
    val f = Fixture(sharedBytes = 64)
    f.shadow.access(0, 1L, write = true, atomic = false, offset = 0x7ffffff0L, bytes = 4)
    f.shadow.access(1, 2L, write = true, atomic = false, offset = 0x7ffffff0L, bytes = 4)
    f.shadow.access(0, 3L, write = true, atomic = false, offset = 0x10000000L, bytes = 4)
    f.shadow.access(1, 4L, write = true, atomic = false, offset = 0x10000000L, bytes = 4)
    f.shadow.access(0, 5L, write = true, atomic = false, offset = -16L, bytes = 4)
    f.shadow.access(1, 6L, write = true, atomic = false, offset = -16L, bytes = 4)
    assertEquals(f.monitor.detected, 0L)
  }

  test("a barrier of some threads does not order their earlier accesses before the other threads") {
    val f = Fixture()
    f.shadow.access(0, 1L, write = true, atomic = false, offset = 0L, bytes = 4)
    f.shadow.barrier(thread => thread < 32)
    f.shadow.access(1, 2L, write = false, atomic = false, offset = 0L, bytes = 4)
    assertEquals(f.monitor.detected, 0L)
    f.shadow.access(32, 3L, write = false, atomic = false, offset = 0L, bytes = 4)
    assertEquals(f.monitor.detected, 1L)
    val race = f.monitor.reports.head
    assertEquals((race.first.thread, race.second.thread), (0, 32))
  }

  test("a barrier of some threads orders the order it carried: a chain of two barriers reaches the third thread") {
    val f = Fixture()
    f.shadow.access(0, 1L, write = true, atomic = false, offset = 0L, bytes = 4)
    f.shadow.barrier(thread => thread == 0 || thread == 1)
    f.shadow.barrier(thread => thread == 1 || thread == 2)
    f.shadow.access(2, 2L, write = false, atomic = false, offset = 0L, bytes = 4)
    assertEquals(f.monitor.detected, 0L)
  }

  test("a write after a thread's arrival is not ordered by the completion it did not release") {
    val f     = Fixture()
    val first = f.shadow.arrival(1)
    f.shadow.access(1, 1L, write = true, atomic = false, offset = 0L, bytes = 4)
    val second = f.shadow.arrival(2)
    f.shadow.waited(3, Array(first, second))
    f.shadow.access(3, 2L, write = false, atomic = false, offset = 0L, bytes = 4)
    assertEquals(f.monitor.detected, 1L)
  }

  test("a write before a thread's arrival is ordered for the threads that waited and not for the others") {
    val f = Fixture()
    f.shadow.access(1, 1L, write = true, atomic = false, offset = 0L, bytes = 4)
    val first  = f.shadow.arrival(1)
    val second = f.shadow.arrival(2)
    f.shadow.waited(3, Array(first, second))
    f.shadow.access(3, 2L, write = false, atomic = false, offset = 0L, bytes = 4)
    assertEquals(f.monitor.detected, 0L)
    f.shadow.access(4, 3L, write = false, atomic = false, offset = 0L, bytes = 4)
    assertEquals(f.monitor.detected, 1L)
  }

  test("what a releasing thread learned from an earlier completion reaches the thread that waits on its barrier") {
    val f = Fixture()
    f.shadow.access(1, 1L, write = true, atomic = false, offset = 0L, bytes = 4)
    val producer = f.shadow.arrival(1)
    f.shadow.waited(2, Array(producer))
    val relay = f.shadow.arrival(2)
    f.shadow.waited(3, Array(relay))
    f.shadow.access(3, 2L, write = false, atomic = false, offset = 0L, bytes = 4)
    assertEquals(f.monitor.detected, 0L)
  }

  test("a shadow another thread builds does not move the count the calling thread reads") {
    val before  = SharedRaceShadow.created
    val builder = Thread { () => Fixture(); () }
    builder.start()
    builder.join()
    assertEquals(SharedRaceShadow.created, before)
    Fixture()
    assertEquals(SharedRaceShadow.created, before + 1L)
  }

  private def read(f: Fixture, thread: Int, site: Long, offset: Long = 0L): Unit =
    f.shadow.access(thread, site, write = false, atomic = false, offset = offset, bytes = 4)

  private def write(f: Fixture, thread: Int, site: Long, offset: Long = 0L): Unit =
    f.shadow.access(thread, site, write = true, atomic = false, offset = offset, bytes = 4)

  test("a re-read after an ordering is stamped after it, so a later write by the ordered thread still races") {
    val f = Fixture()
    read(f, 1, 1L)
    f.shadow.barrier(Set(1, 2).contains)
    read(f, 1, 2L)
    write(f, 2, 3L)
    assertEquals(f.monitor.detected, 1L)
  }

  test("an mbarrier waiter is not ordered after what the arriver accessed after arriving") {
    val f      = Fixture()
    val ticket = f.shadow.arrival(1)
    write(f, 1, 1L)
    f.shadow.barrier(Set(1, 2).contains)
    f.shadow.waited(3, Array(ticket))
    read(f, 3, 2L)
    assertEquals(f.monitor.detected, 1L)
  }

  test("an mbarrier waiter is not ordered after what another thread wrote after the arriver arrived") {
    val f      = Fixture()
    val ticket = f.shadow.arrival(1)
    write(f, 2, 1L, 8L)
    f.shadow.barrier(Set(1, 2).contains)
    f.shadow.waited(3, Array(ticket))
    read(f, 3, 2L, 8L)
    assertEquals(f.monitor.detected, 1L)
  }

  test("a third reader after a barrier is kept and races with a later writer") {
    val f = Fixture()
    read(f, 1, 1L)
    read(f, 2, 2L)
    f.shadow.barrier(Set(1, 2, 4).contains)
    read(f, 3, 3L)
    write(f, 4, 4L)
    assert(f.monitor.reports.exists(race => race.first.thread == 3 && race.second.thread == 4), f.printed.toString)
  }

  test("a third writer after a barrier is kept and races with a later reader") {
    val f = Fixture()
    write(f, 1, 1L)
    write(f, 2, 2L)
    f.shadow.barrier(Set(1, 2, 4).contains)
    write(f, 3, 3L)
    read(f, 4, 4L)
    assert(f.monitor.reports.exists(race => race.first.thread == 3 && race.second.thread == 4), f.printed.toString)
  }

  test("a barrier reaches a participant above the 1024th thread that touched nothing before it") {
    val f = Fixture()
    write(f, 0, 1L)
    f.shadow.barrier(Set(0, 1100).contains)
    read(f, 1100, 2L)
    assertEquals(f.monitor.reports.map(_.describe), Vector.empty)
  }

  private def warpFixture(): Fixture = Fixture(unitLanes = 32, independent = true)

  private def store(f: Fixture, thread: Int, cohort: Int): Unit =
    f.shadow.access(thread, 1L, write = true, atomic = false, offset = 0L, bytes = 4, cohort = cohort)

  private def load(f: Fixture, thread: Int, cohort: Int = 0): Unit =
    f.shadow.access(thread, 2L, write = false, atomic = false, offset = 0L, bytes = 4, cohort = cohort)

  test("lanes of one warp race unless the later lane was in the earlier access's cohort") {
    val f = warpFixture()
    store(f, 0, cohort = 0xffff)
    load(f, 5)
    assertEquals(f.monitor.detected, 0L)
    load(f, 20)
    assertEquals(f.monitor.detected, 1L)
  }

  test("a warp sync of every lane orders earlier accesses before later ones, and one before the access does not") {
    val f = warpFixture()
    f.shadow.warpSync(0, -1)
    store(f, 0, cohort = 1)
    load(f, 20)
    assertEquals(f.monitor.detected, 1L)
    val g = warpFixture()
    store(g, 0, cohort = 1)
    g.shadow.warpSync(0, -1)
    load(g, 20)
    assertEquals(g.monitor.detected, 0L)
  }

  test("a partial warp sync orders only the pairs of lanes it names") {
    val f = warpFixture()
    store(f, 0, cohort = 1)
    f.shadow.warpSync(0, 1 | (1 << 20))
    load(f, 20)
    assertEquals(f.monitor.detected, 0L)
    load(f, 21)
    assertEquals(f.monitor.detected, 1L)
  }

  test("a sync of one warp does not order lanes of another warp") {
    val f = warpFixture()
    store(f, 0, cohort = 1)
    f.shadow.warpSync(0, -1)
    f.shadow.warpSync(1, -1)
    load(f, 33)
    assertEquals(f.monitor.detected, 1L)
  }

  test("two cohorts of one warp keep separate records, so a third lane races with the earlier cohort") {
    val f = warpFixture()
    store(f, 0, cohort = 0xf)
    store(f, 1, cohort = 0xf0)
    load(f, 2)
    assertEquals(f.monitor.detected, 1L)
  }

  test("a partial sync does not order the write of a lane whose record a same-cohort write replaced") {
    val f = warpFixture()
    store(f, 0, cohort = 0x3)
    store(f, 1, cohort = 0x3)
    f.shadow.warpSync(0, (1 << 1) | (1 << 20))
    load(f, 20)
    assertEquals(f.monitor.detected, 1L)
    assertEquals(f.monitor.reports.head.first.thread, 0)
  }

  test("a partial sync does not order the read of a lane whose record a same-cohort read replaced") {
    val f = warpFixture()
    load(f, 0, cohort = 0x3)
    load(f, 1, cohort = 0x3)
    f.shadow.warpSync(0, 1 | (1 << 20))
    store(f, 20, cohort = 0)
    assertEquals(f.monitor.detected, 1L)
    assertEquals(f.monitor.reports.head.first.thread, 1)
  }

  test("a sync that covers every lane a same-cohort record stands for orders it") {
    val f = warpFixture()
    store(f, 0, cohort = 0x3)
    store(f, 1, cohort = 0x3)
    f.shadow.warpSync(0, 0x3 | (1 << 20))
    load(f, 20)
    assertEquals(f.monitor.detected, 0L)
  }

  test(
    "an access ordered by a warp sync stays ordered, and a later unordered pair still races, after the clock wraps"
  ) {
    val f = warpFixture()
    store(f, 0, cohort = 1)
    f.shadow.warpSync(0, -1)
    f.shadow.nearClockWrap()
    f.shadow.warpSync(0, -1)
    f.shadow.warpSync(0, -1)
    load(f, 20)
    assertEquals(f.monitor.detected, 0L)
    f.shadow.warpSync(0, -1)
    store(f, 1, cohort = 2)
    f.shadow.warpSync(0, -1)
    f.shadow.nearClockWrap()
    f.shadow.warpSync(0, -1)
    f.shadow.warpSync(0, -1)
    store(f, 2, cohort = 4)
    load(f, 20)
    assertEquals(f.monitor.detected, 1L)
  }
}
