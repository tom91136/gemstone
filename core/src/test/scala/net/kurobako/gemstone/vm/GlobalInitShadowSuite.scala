package net.kurobako.gemstone.vm

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.LaunchGeometry.*
import scala.collection.mutable.ArrayBuffer

class GlobalInitShadowSuite extends Suite {

  test("a fresh shadow reports its first byte and a write moves the first unwritten byte past it") {
    val shadow = GlobalInitShadow(10000L)
    assertEquals(shadow.firstUnwritten(0L, 8L), 0L)
    shadow.write(0L, 6L)
    assertEquals(shadow.firstUnwritten(0L, 8L), 6L)
    assertEquals(shadow.firstUnwritten(0L, 6L), -1L)
    assertEquals(shadow.firstUnwritten(2L, 4L), -1L)
  }

  test("a write across pages marks the pages it covers whole and the edges byte by byte") {
    val shadow = GlobalInitShadow(20000L)
    shadow.write(4000L, 9000L)
    assertEquals(shadow.firstUnwritten(4000L, 9000L), -1L)
    assertEquals(shadow.firstUnwritten(3999L, 2L), 3999L)
    assertEquals(shadow.firstUnwritten(12999L, 2L), 13000L)
    assertEquals(shadow.firstUnwritten(8192L, 4096L), -1L)
  }

  test("a read of unwritten bytes allocates no page and accesses outside the allocation are ignored") {
    val shadow = GlobalInitShadow(64L)
    assertEquals(shadow.firstUnwritten(0L, 64L), 0L)
    shadow.write(60L, 100L)
    assertEquals(shadow.firstUnwritten(60L, 4L), -1L)
    assertEquals(shadow.firstUnwritten(1L << 40, 4L), -1L)
    shadow.write(-8L, 4L)
    shadow.write(1L << 40, 4L)
    assertEquals(shadow.firstUnwritten(0L, 4L), 0L)
  }

  test("writeAll makes every byte written") {
    val shadow = GlobalInitShadow(1L << 20)
    shadow.writeAll()
    assertEquals(shadow.firstUnwritten(0L, 1L << 20), -1L)
  }

  test("an allocation too large to track counts as written") {
    val shadow = GlobalInitShadow(1L << 50)
    assertEquals(shadow.firstUnwritten(1L << 40, 8L), -1L)
  }

  test("concurrent writers to one page lose no byte") {
    val shadow  = GlobalInitShadow(4096L)
    val workers = (0 until 8).map(worker =>
      Thread(() => (worker until 4096 by 8).foreach(at => shadow.write(at.toLong, 1L)))
    )
    workers.foreach(_.start())
    workers.foreach(_.join())
    assertEquals(shadow.firstUnwritten(0L, 4096L), -1L)
  }

  test("the shadow count is the calling thread's") {
    val before = GlobalInitShadow.created
    val other  = Thread { () => GlobalInitShadow(8L); () }
    other.start()
    other.join()
    assertEquals(GlobalInitShadow.created, before)
    GlobalInitShadow(8L)
    assertEquals(GlobalInitShadow.created, before + 1L)
  }

  private class Fixture {
    val printed: ArrayBuffer[Event] = ArrayBuffer.empty[Event]
    val monitor: StrictMonitor      = StrictMonitor { event => printed += event; Right(()) }
    val memory: ArrayMemory         = ArrayMemory()
    memory.trackWrites()
    val id: AllocationId       = memory.allocate(256L)
    val address: GuestAddress  = memory.address(id, 0L).toOption.get
    val check: GlobalInitCheck = GlobalInitCheck(Some(monitor), memory, "k", Coordinates(0, 0, 0)).nn
  }

  test("a tracked array memory starts unwritten and a write marks only its bytes") {
    val f = Fixture()
    assert(f.memory.tracksWrites)
    assertEquals(f.memory.firstUnwritten(f.id, 0L, 16), 0L)
    assertEquals(f.memory.write(f.id, 4L, Vec[Byte](1, 2, 3, 4)), Right(()))
    assertEquals(f.memory.firstUnwritten(f.id, 4L, 4), -1L)
    assertEquals(f.memory.firstUnwritten(f.id, 0L, 8), 0L)
    assertEquals(f.memory.firstUnwritten(f.id, 4L, 8), 8L)
  }

  test("a scalar write and an atomic update mark their bytes") {
    val f = Fixture()
    assertEquals(f.memory.writeValue(f.id, 16L, 7L, 8), Right(()))
    assertEquals(f.memory.firstUnwritten(f.id, 16L, 8), -1L)
    assertEquals(f.memory.atomicModifyValue(f.id, 32L, 4)(_ + 1L), Right(0L))
    assertEquals(f.memory.firstUnwritten(f.id, 32L, 4), -1L)
    assertEquals(f.memory.firstUnwritten(f.id, 36L, 4), 36L)
  }

  test("raw array access counts the whole allocation as written") {
    val f = Fixture()
    val _ = f.memory.array(f.id)
    assertEquals(f.memory.firstUnwritten(f.id, 0L, 256), -1L)
  }

  test("an untracked memory reports every byte as written and builds no shadow") {
    val before = GlobalInitShadow.created
    val memory = ArrayMemory()
    val id     = memory.allocate(64L)
    assert(!memory.tracksWrites)
    assertEquals(memory.firstUnwritten(id, 0L, 64), -1L)
    assertEquals(GlobalInitShadow.created, before)
  }

  test("a read of unwritten bytes reports the allocation and the offset of the first one") {
    val f = Fixture()
    f.memory.write(f.id, 0L, Vec[Byte](1, 2, 3, 4)): Unit
    f.check.read(3, Some("f"), 0x40L, f.address.raw, 4)
    assertEquals(f.monitor.detected, 0L)
    f.check.read(3, Some("f"), 0x40L, f.address.raw + 2L, 4)
    assertEquals(f.monitor.detected, 1L)
    val finding = f.monitor.reports.head
    assertEquals(
      (finding.kind, finding.thread, finding.function, finding.instruction),
      (StrictMonitor.Kind.Uninitialised, 3, Some("f"), 0x40L)
    )
    assert(finding.detail.contains("0x4"), finding.detail)
  }

  test("a read outside every allocation reports nothing") {
    val f = Fixture()
    f.check.read(0, None, 0L, 8L, 4)
    assertEquals(f.monitor.detected, 0L)
  }

  test("no check is built without strict or without a memory that tracks writes") {
    val before = GlobalInitCheck.created
    val plain  = ArrayMemory()
    plain.allocate(8L): Unit
    assert(Option(GlobalInitCheck(None, ArrayMemory(), "k", Coordinates(0, 0, 0))).isEmpty)
    assert(Option(GlobalInitCheck(Some(StrictMonitor(_ => Right(()))), plain, "k", Coordinates(0, 0, 0))).isEmpty)
    assertEquals(GlobalInitCheck.created, before)
    val tracked = ArrayMemory()
    tracked.trackWrites()
    assert(Option(GlobalInitCheck(Some(StrictMonitor(_ => Right(()))), tracked, "k", Coordinates(0, 0, 0))).nonEmpty)
    assertEquals(GlobalInitCheck.created, before + 1L)
  }
}
