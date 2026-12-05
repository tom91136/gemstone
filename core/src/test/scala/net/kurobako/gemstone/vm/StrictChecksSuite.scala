package net.kurobako.gemstone.vm

import net.kurobako.gemstone.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.LaunchGeometry.*
import scala.collection.mutable.ArrayBuffer

class StrictChecksSuite extends Suite {

  private val origin = Coordinates(0, 0, 0)

  private class Fixture {
    val printed: ArrayBuffer[Event] = ArrayBuffer.empty[Event]
    val monitor: StrictMonitor      = StrictMonitor { event => printed += event; Right(()) }
  }

  test("strict parses alone, with races, and with fail") {
    assertEquals(
      ConcurrencyChecks.parse("strict"),
      Right(ConcurrencyChecks(races = false, failOnRace = false, strict = true))
    )
    assertEquals(
      ConcurrencyChecks.parse("races, strict,fail"),
      Right(ConcurrencyChecks(races = true, failOnRace = true, strict = true))
    )
    assertEquals(
      ConcurrencyChecks.parse("strict,fail"),
      Right(ConcurrencyChecks(races = false, failOnRace = true, strict = true))
    )
    assert(ConcurrencyChecks.parse("fail").isLeft)
    assert(ConcurrencyChecks.parse("strict,garbage").isLeft)
  }

  test("strict builds a strict monitor and no race monitor") {
    val checks = ConcurrencyChecks.parse("strict").getOrElse(ConcurrencyChecks.Off)
    assert(checks.monitor(_ => Right(())).isEmpty)
    assert(checks.strictMonitor(_ => Right(())).nonEmpty)
    assert(ConcurrencyChecks.Off.strictMonitor(_ => Right(())).isEmpty)
  }

  test("a strict finding fails the verdict only under fail") {
    val checks = ConcurrencyChecks(races = false, failOnRace = true, strict = true)
    val f      = Fixture()
    assertEquals(checks.verdict(None, Some(f.monitor)), Right(()))
    val shadow = InitShadow(f.monitor, "k", origin, "shared", 64)
    shadow.read(2, None, 0x40L, 0L, 4)
    assert(checks.verdict(None, Some(f.monitor)).isLeft)
    assertEquals(checks.copy(failOnRace = false).verdict(None, Some(f.monitor)), Right(()))
  }

  test("a read of bytes nothing wrote reports the instruction and the first unwritten byte") {
    val f      = Fixture()
    val shadow = InitShadow(f.monitor, "k", origin, "shared", 64)
    shadow.write(0L, 4)
    shadow.read(5, Some("f"), 0x20L, 0L, 4)
    assertEquals(f.monitor.detected, 0L)
    shadow.read(5, Some("f"), 0x20L, 2L, 4)
    assertEquals(f.monitor.detected, 1L)
    val finding = f.monitor.reports.head
    assertEquals((finding.thread, finding.function, finding.instruction), (5, Some("f"), 0x20L))
    assert(finding.detail.contains("0x4"), finding.detail)
    assert(f.printed.nonEmpty)
  }

  test("writes across a 64-byte word mark every byte, and accesses outside the allocation are not tracked") {
    val f      = Fixture()
    val shadow = InitShadow(f.monitor, "k", origin, "shared", 200)
    shadow.write(3L, 150)
    shadow.read(0, None, 1L, 3L, 150)
    assertEquals(f.monitor.detected, 0L)
    shadow.read(0, None, 2L, 2L, 1)
    shadow.read(0, None, 3L, 153L, 1)
    assertEquals(f.monitor.detected, 2L)
    shadow.read(0, None, 4L, 1L << 40, 4)
    shadow.read(0, None, 5L, -8L, 4)
    shadow.write(1L << 40, 4)
    assertEquals(f.monitor.detected, 2L)
  }

  test("one instruction prints once, and prints stop at the cap with a single notice") {
    val f      = Fixture()
    val shadow = InitShadow(f.monitor, "k", origin, "shared", 4096)
    for (_ <- 0 until 5) shadow.read(0, None, 7L, 0L, 4)
    assertEquals((f.monitor.detected, f.printed.size), (5L, 1))
    for (pc <- 0 until 100) shadow.read(0, None, 100L + pc, 0L, 4)
    assertEquals(f.monitor.reports.size, 64)
    assertEquals(f.printed.size, 65)
  }

  test("the shadow count is the calling thread's, whatever else runs in the process") {
    val f      = Fixture()
    val before = InitShadow.created
    val other  = Thread { () => InitShadow(f.monitor, "k", origin, "shared", 8); () }
    other.start()
    other.join()
    assertEquals(InitShadow.created, before)
    InitShadow(f.monitor, "k", origin, "shared", 8)
    assertEquals(InitShadow.created, before + 1L)
  }

  test("a sparse shadow reports reads of unwritten bytes, allocates on writes only, and ignores wild addresses") {
    val f      = Fixture()
    val before = InitShadow.created
    val shadow = SparseInitShadow(f.monitor, "k", origin, "local", 1L << 32)
    assertEquals(InitShadow.created, before + 1L)
    shadow.read(1, None, 0x10L, 1L << 20, 8)
    assertEquals(f.monitor.detected, 1L)
    shadow.write(4090L, 20)
    shadow.read(1, None, 0x20L, 4090L, 20)
    assertEquals(f.monitor.detected, 1L)
    shadow.read(1, None, 0x30L, 4089L, 2)
    shadow.read(1, None, 0x40L, 4109L, 2)
    assertEquals(f.monitor.detected, 3L)
    for (wild <- Seq(1L << 40, -64L, Long.MaxValue - 2L)) {
      shadow.write(wild, 8)
      shadow.read(1, None, 0x50L, wild, 8)
    }
    assertEquals(f.monitor.detected, 3L)
  }

  test("a cleared range of a sparse shadow is unwritten again and a clear never allocates a page") {
    val f      = Fixture()
    val shadow = SparseInitShadow(f.monitor, "k", origin, "private", 1L << 20)
    shadow.write(100L, 16)
    shadow.clear(104L, 4)
    assertEquals(shadow.unwritten(100L, 16), Some(104L))
    assertEquals(shadow.unwritten(108L, 8), None)
    shadow.clear(1L << 30, 8)
    shadow.clear(-8L, 16)
    assertEquals(shadow.unwritten(0L, 4), Some(0L))
    assertEquals(shadow.unwritten(100L, 4), None)
  }
}
