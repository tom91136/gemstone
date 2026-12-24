package net.kurobako.gemstone.rpc

import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.constraint.auto.given
import net.kurobako.gemstone.testing.*
import scala.util.Using

class SegmentedStorageSuite extends Suite {
  import StoredAllocation.Storage

  private given CanEqual[Thread.State, Thread.State] = CanEqual.derived

  private val Segment = StoredAllocation.SegmentBytes.toLong

  private def sized(size: Long): Storage = Storage(size.unsafe[Long > 0])

  private def stored(storage: Storage, offset: Long, bytes: Array[Byte]): Unit =
    storage.write(offset, bytes.length)(_ => storage.copyFrom(offset, bytes, 0, bytes.length))

  private def loaded(storage: Storage, offset: Long, length: Int): Array[Byte] = {
    val target = Array.ofDim[Byte](length)
    storage.read(offset, length)(_ => storage.copyTo(offset, target, 0, length))
    target
  }

  private def pattern(seed: Int, length: Int): Array[Byte] = Array.tabulate(length)(index => (seed + index).toByte)

  test("storage past the Int range keeps both ends and every segment boundary") {
    val storage            = sized(Int.MaxValue.toLong + 4096L)
    val probes: List[Long] = List(0L, Segment * 2L - 8L, storage.size - 16L)
    probes.zipWithIndex.foreach((offset, seed) => stored(storage, offset, pattern(seed, 16)))
    probes.zipWithIndex.foreach((offset, seed) =>
      assertEquals(loaded(storage, offset, 16).toVector, pattern(seed, 16).toVector)
    )
  }

  test("a scalar spanning a segment boundary round-trips little endian") {
    val storage = sized(Segment + 4096L)
    val offset  = Segment - 3L
    storage.write(offset, 8)(_ => storage.encode(offset, 0x0102030405060708L, 8))
    assertEquals(storage.read(offset, 8)(_ => storage.decode(offset, 8)), 0x0102030405060708L)
    assertEquals(loaded(storage, offset, 8).toVector, Vector[Byte](8, 7, 6, 5, 4, 3, 2, 1))
  }

  test("untouched segments read as zero and take no memory") {
    val storage = sized(Segment * 3L + 1L)
    assertEquals(storage.residentBytes, 0L)
    assertEquals(loaded(storage, Segment - 4L, 8).toVector, Vector.fill[Byte](8)(0))
    assertEquals(storage.read(Segment * 3L, 1)(_ => storage.decode(Segment * 3L, 1)), 0L)
    assertEquals(storage.residentBytes, 0L)
    stored(storage, Segment * 3L, Array[Byte](7))
    assertEquals(storage.residentBytes, 1L)
    stored(storage, 0L, Array[Byte](1))
    assertEquals(storage.residentBytes, Segment + 1L)
  }

  test("an allocation smaller than a segment backs only its own size") {
    val storage = sized(100L)
    stored(storage, 99L, Array[Byte](5))
    assertEquals(storage.residentBytes, 100L)
  }

  test("a segment the budget refuses fails the write and charges nothing") {
    val budget  = MemoryBudget(8L)
    val storage = Storage(100L.unsafe[Long > 0], budget = budget)
    val refused =
      try {
        stored(storage, 0L, Array[Byte](1))
        false
      } catch { case _: GuestMemoryExhausted => true }
    assert(refused)
    assertEquals(budget.used, 0L)
    assertEquals(storage.residentBytes, 0L)
  }

  test("materialised segments are charged until the storage is released") {
    val budget  = MemoryBudget(200L)
    val storage = Storage(100L.unsafe[Long > 0], budget = budget)
    stored(storage, 0L, Array[Byte](1))
    assertEquals(budget.used, 100L)
    storage.release()
    assertEquals(budget.used, 0L)
  }

  test("the last holder returns the charge after an in-flight write completes") {
    val budget  = MemoryBudget(100L)
    val storage = Storage(100L.unsafe[Long > 0], budget = budget)
    val holding = CountDownLatch(1)
    val finish  = CountDownLatch(1)
    val writer  = Thread(() =>
      storage.write(0L, 1L) { _ =>
        holding.countDown()
        finish.await()
        storage.copyFrom(0L, Array[Byte](1), 0, 1)
      }
    )
    writer.start()
    holding.await()
    val releaser = Thread(() => storage.release())
    releaser.start()
    val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5)
    while (
      releaser.getState != Thread.State.WAITING && releaser.getState != Thread.State.BLOCKED
      && System.nanoTime() < deadline
    )
      Thread.onSpinWait()
    finish.countDown()
    writer.join()
    releaser.join()
    assertEquals(budget.used, 0L)
  }

  private def budgeted(size: Long, segments: Int): (Storage, MemoryBudget) = {
    val budget = MemoryBudget(segments * 65536L)
    (Storage(size.unsafe[Long > 0], budget = budget), budget)
  }

  private def stepped(storage: Storage, offset: Long, width: Int): Unit =
    storage.write(offset, width.toLong) { _ =>
      val bounded = width.unsafe[Int in 0 ~ 8]
      storage.encode(offset, storage.decode(offset, bounded) + 1L, bounded)
    }

  private def decoded(storage: Storage, offset: Long, width: Int): Long =
    storage.read(offset, width.toLong)(_ => storage.decode(offset, width.unsafe[Int in 0 ~ 8]))

  test("one written byte in a large allocation backs and charges one small segment") {
    val (storage, budget) = budgeted(1L << 30, 1)
    stored(storage, 12345678L, Array[Byte](1))
    assertEquals(storage.residentBytes, 65536L)
    assertEquals(budget.used, 65536L)
    assertEquals(loaded(storage, 12345677L, 3).toVector, Vector[Byte](0, 1, 0))
  }

  test("the last segment backs only what remains of the allocation") {
    val (storage, budget) = budgeted(Segment * 1024L + 100L, 1)
    stored(storage, storage.size - 1L, Array[Byte](1))
    assertEquals(storage.residentBytes, 100L)
    assertEquals(budget.used, 100L)
  }

  test("scalars of every width round-trip at every split of a segment boundary") {
    val (storage, _) = budgeted(Segment * 1024L, 8)
    val value        = 0x0102030405060708L
    for {
      width <- List(2, 4, 8)
      lead  <- 1 until width
    } {
      val offset   = Segment * 3L - lead
      val expected = value & (-1L >>> (64 - width * 8))
      storage.write(offset, width.toLong)(_ => storage.encode(offset, value, width.unsafe[Int in 0 ~ 8]))
      assertEquals(decoded(storage, offset, width), expected)
      assertEquals(loaded(storage, offset, width).toVector, Vector.tabulate(width)(index => (8 - index).toByte))
    }
    assertEquals(storage.residentBytes, Segment * 2L)
  }

  test("copies from arrays and vectors cross several segment boundaries") {
    val (storage, budget) = budgeted(Segment * 1024L, 12)
    val length            = 3 * 65536 + 10
    val expected          = pattern(3, length)
    stored(storage, Segment - 5L, expected)
    storage.write(Segment * 8L - 5L, length)(_ => storage.copyFrom(Segment * 8L - 5L, Vec.unsafeWrapArray(expected)))
    assertEquals(loaded(storage, Segment - 5L, length).toVector, expected.toVector)
    assertEquals(loaded(storage, Segment * 8L - 5L, length).toVector, expected.toVector)
    assertEquals(storage.residentBytes, Segment * 10L)
    assertEquals(budget.used, Segment * 10L)
    val spanning = Array.fill[Byte](2 * 65536)(9)
    storage.read(Segment * 5L, spanning.length)(_ => storage.copyTo(Segment * 5L, spanning, 0, spanning.length))
    assertEquals(spanning.count(_ != 0), 0)
  }

  test("atomics of every width stay atomic across a segment boundary") {
    val threads = 4
    val rounds  = 5000
    Using.resource(Executors.newFixedThreadPool(threads)) { pool =>
      for (width <- List(2, 4, 8)) {
        val (storage, _) = budgeted(Segment * 1024L, 2)
        val offset       = Segment - width / 2
        val done         = CountDownLatch(threads)
        stepped(storage, offset, width)
        for (_ <- 0 until threads)
          pool.execute { () =>
            for (_ <- 0 until rounds) stepped(storage, offset, width)
            done.countDown()
          }
        assert(done.await(120, TimeUnit.SECONDS))
        assertEquals(decoded(storage, offset, width), (threads * rounds + 1L) & (-1L >>> (64 - width * 8)))
        assertEquals(storage.residentBytes, Segment * 2L)
      }
    }
  }

  test("two threads that first write both sides of a boundary keep both writes") {
    Using.resource(Executors.newFixedThreadPool(2)) { pool =>
      for (round <- 0 until 200) {
        val (storage, budget) = budgeted(Segment * 1024L, 2)
        val start             = CountDownLatch(1)
        val done              = CountDownLatch(2)
        val sides             = List(Segment - 64L, Segment)
        sides.zipWithIndex.foreach((offset, seed) =>
          pool.execute { () =>
            start.await()
            stored(storage, offset, pattern(seed + round, 64))
            done.countDown()
          }
        )
        start.countDown()
        assert(done.await(30, TimeUnit.SECONDS))
        sides.zipWithIndex.foreach((offset, seed) =>
          assertEquals(loaded(storage, offset, 64).toVector, pattern(seed + round, 64).toVector)
        )
        assertEquals(budget.used, Segment * 2L)
      }
    }
  }

  test("release returns the whole charge of many segments, also after a refused write") {
    val (storage, budget) = budgeted(Segment * 1024L, 20)
    for (index <- 0 until 18) stored(storage, Segment * index * 7L, Array[Byte](1))
    assertEquals(budget.used, Segment * 18L)
    val refused =
      try {
        stored(storage, Segment * 900L, Array.ofDim[Byte](3 * 65536))
        false
      } catch { case _: GuestMemoryExhausted => true }
    assert(refused)
    assertEquals(budget.used, Segment * 20L)
    storage.release()
    assertEquals(budget.used, 0L)
  }

  test("an allocation too large for small segments grows them and still crosses their boundaries") {
    val (storage, budget) = budgeted(Segment << 21, 4)
    val offset            = Segment * 2L - 4L
    storage.write(offset, 8)(_ => storage.encode(offset, 0x0102030405060708L, 8))
    assertEquals(decoded(storage, offset, 8), 0x0102030405060708L)
    assertEquals(storage.residentBytes, Segment * 4L)
    assertEquals(budget.used, Segment * 4L)
  }

  test("concurrent first writes to one segment all survive") {
    val threads = 8
    Using.resource(Executors.newFixedThreadPool(threads)) { pool =>
      for (round <- 0 until 500) {
        val storage = sized(threads * 64L)
        val start   = CountDownLatch(1)
        val done    = CountDownLatch(threads)
        for (thread <- 0 until threads)
          pool.execute { () =>
            start.await()
            stored(storage, thread * 64L, pattern(thread + round, 64))
            done.countDown()
          }
        start.countDown()
        assert(done.await(30, TimeUnit.SECONDS))
        for (thread <- 0 until threads)
          assertEquals(loaded(storage, thread * 64L, 64).toVector, pattern(thread + round, 64).toVector)
        assertEquals(storage.residentBytes, threads * 64L)
      }
    }
  }

  test("concurrent first writes across segments materialise each segment once") {
    val threads = 6
    Using.resource(Executors.newFixedThreadPool(threads)) { pool =>
      val storage = sized(Segment + 8192L)
      val start   = CountDownLatch(1)
      val done    = CountDownLatch(threads)
      val offsets = List(0L, 64L, 128L, Segment, Segment + 64L, Segment + 128L)
      offsets.zipWithIndex.foreach((offset, seed) =>
        pool.execute { () =>
          start.await()
          stored(storage, offset, pattern(seed, 64))
          done.countDown()
        }
      )
      start.countDown()
      assert(done.await(60, TimeUnit.SECONDS))
      offsets.zipWithIndex.foreach((offset, seed) =>
        assertEquals(loaded(storage, offset, 64).toVector, pattern(seed, 64).toVector)
      )
      assertEquals(storage.residentBytes, Segment + 8192L)
    }
  }

  test("a reader of one stripe never sees a half-written word") {
    val writers = 4
    val storage = sized(64L)
    val torn    = java.util.concurrent.atomic.AtomicInteger(0)
    Using.resource(Executors.newFixedThreadPool(writers + 2)) { pool =>
      val done = CountDownLatch(writers)
      for (writer <- 0 until writers)
        pool.execute { () =>
          val value = (writer + 1) * 0x01010101L
          for (_ <- 0 until 20000) storage.write(0L, 4)(_ => storage.encode(0L, value, 4))
          done.countDown()
        }
      for (_ <- 0 until 2)
        pool.execute { () =>
          while (done.getCount > 0) {
            val value = storage.read(0L, 4)(_ => storage.decode(0L, 4))
            val bytes = Vector(value & 0xff, (value >>> 8) & 0xff, (value >>> 16) & 0xff, (value >>> 24) & 0xff)
            if (bytes.distinct.length != 1) torn.incrementAndGet()
          }
        }
      assert(done.await(120, TimeUnit.SECONDS))
    }
    assertEquals(torn.get, 0)
  }
}
