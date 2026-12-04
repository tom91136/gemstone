package net.kurobako.gemstone.vm

import net.kurobako.gemstone.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.LaunchGeometry.*
import scala.collection.mutable.ArrayBuffer

class SharedRaceShadowSuite extends Suite {

  private val origin = Coordinates(0, 0, 0)

  private class Fixture(unitLanes: Int = 1, sharedBytes: Int = 1 << 22) {
    val printed: ArrayBuffer[Event] = ArrayBuffer.empty[Event]
    val monitor: RaceMonitor        = RaceMonitor { event => printed += event; Right(()) }
    val shadow: SharedRaceShadow    = SharedRaceShadow(monitor, "k", origin, sharedBytes, unitLanes)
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
    assert(ConcurrencyChecks.parse("strict").isLeft)
    assert(ConcurrencyChecks.parse("garbage").isLeft)
  }

  test("a monitor that must fail reports a fault once a race is seen") {
    val monitor: RaceMonitor = RaceMonitor(_ => Right(()))
    assertEquals(monitor.verdict(failOnRace = true), Right(()))
    val shadow = SharedRaceShadow(monitor, "k", origin, 16, 1)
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

  test("a shadow another thread builds does not move the count the calling thread reads") {
    val before  = SharedRaceShadow.created
    val builder = Thread { () => Fixture(); () }
    builder.start()
    builder.join()
    assertEquals(SharedRaceShadow.created, before)
    Fixture()
    assertEquals(SharedRaceShadow.created, before + 1L)
  }
}
