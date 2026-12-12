package net.kurobako.gemstone.vm

import java.util.concurrent.CountDownLatch
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicIntegerArray
import net.kurobako.gemstone.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.testing.*
import scala.jdk.CollectionConverters.*
import scala.util.Using

class WorkerPoolSuite extends Suite {
  private given CanEqual[Thread.State, Thread.State] = CanEqual.derived

  // Blocking waits must run outside the suite monitor held by MUnit's by-name assert.
  test("large dispatches yield to queued work within a bounded number of groups") {
    val entered = CountDownLatch(1)
    val release = CountDownLatch(1)
    val visited = AtomicInteger()
    Using.resource(WorkerPool(1)) { pool =>
      val large = java.util.concurrent.FutureTask[Either[Fault, Unit]](() =>
        pool.parallelFor(65536L) { index =>
          if (index == 0L) { entered.countDown(); assertEquals(release.await(5L, TimeUnit.SECONDS), true) }
          val _ = visited.incrementAndGet()
          Right(())
        }
      )
      val caller = Thread(large, "large-dispatch-regression")
      caller.start()
      val short = java.util.concurrent.FutureTask[Int](() => visited.get())
      try {
        assertEquals(entered.await(5L, TimeUnit.SECONDS), true)
        pool.execute(short)
      } finally release.countDown()
      val precedingGroups = short.get(5L, TimeUnit.SECONDS)
      assertEquals(large.get(5L, TimeUnit.SECONDS), Right(()))
      caller.join()
      assert(precedingGroups <= 256, s"queued work waited for $precedingGroups groups from one dispatch")
    }
  }

  test("concurrently running groups are the lowest unfinished indices, so a group can wait on a lower one") {
    val arrived = AtomicInteger()
    val gate    = CountDownLatch(4)
    val first   = java.util.concurrent.ConcurrentLinkedQueue[Long]()
    Using.resource(WorkerPool(4, minGroups = 1, minWorkItems = 1)) { pool =>
      val result = pool.parallelFor(200L) { index =>
        if (arrived.getAndIncrement() < 4) {
          first.add(index.raw)
          gate.countDown()
          assertEquals(gate.await(5L, TimeUnit.SECONDS), true)
        }
        Right(())
      }
      assertEquals(result, Right(()): Either[Fault, Unit])
    }
    assertEquals(first.asScala.toSeq.sorted, Seq(0L, 1L, 2L, 3L))
  }

  test("joining workgroups does not enter an unrelated launch that can block the caller") {
    val entered       = CountDownLatch(1)
    val releaseGroup  = CountDownLatch(1)
    val releaseLaunch = CountDownLatch(1)
    Using.resource(WorkerPool(1)) { pool =>
      val outer = java.util.concurrent.FutureTask[Either[Fault, Unit]](() =>
        pool.parallelFor(3L) { index =>
          if (index == 0L) { entered.countDown(); assertEquals(releaseGroup.await(5L, TimeUnit.SECONDS), true) }
          Right(())
        }
      )
      val unrelated = java.util.concurrent.FutureTask[Boolean](() =>
        releaseLaunch.await(5L, TimeUnit.SECONDS)
      )
      pool.execute(outer)
      val completed = try {
        assertEquals(entered.await(5L, TimeUnit.SECONDS), true)
        pool.execute(unrelated)
        releaseGroup.countDown()
        try { outer.get(1L, TimeUnit.SECONDS); true }
        catch { case _: TimeoutException => false }
      } finally {
        releaseGroup.countDown()
        releaseLaunch.countDown()
      }
      assertEquals(outer.get(5L, TimeUnit.SECONDS), Right(()))
      assertEquals(unrelated.get(5L, TimeUnit.SECONDS), true)
      assert(completed, "a workgroup join entered an unrelated launch before returning to its own caller")
    }
  }

  test("a workgroup join cannot be trapped in another dispatch's long group") {
    val entered      = CountDownLatch(1)
    val releaseGroup = CountDownLatch(1)
    val releaseOther = CountDownLatch(1)
    Using.resource(WorkerPool(1)) { pool =>
      val outer = java.util.concurrent.FutureTask[Either[Fault, Unit]](() =>
        pool.parallelFor(3L) { index =>
          if (index == 0L) { entered.countDown(); assertEquals(releaseGroup.await(5L, TimeUnit.SECONDS), true) }
          Right(())
        }
      )
      val other = java.util.concurrent.FutureTask[Either[Fault, Unit]](() =>
        pool.parallelFor(1L) { _ =>
          assertEquals(releaseOther.await(5L, TimeUnit.SECONDS), true)
          Right(())
        }
      )
      val caller = Thread(other, "independent-workgroup-caller")
      pool.execute(outer)
      val completed = try {
        assertEquals(entered.await(5L, TimeUnit.SECONDS), true)
        caller.start()
        // WAITING here means parallelFor has enqueued its job and is awaiting completion.
        val deadline = platform.monotonicNanos + TimeUnit.SECONDS.toNanos(5L)
        while (caller.getState != Thread.State.WAITING && platform.monotonicNanos < deadline) Thread.`yield`()
        assertEquals(caller.getState, Thread.State.WAITING)
        releaseGroup.countDown()
        try { outer.get(1L, TimeUnit.SECONDS); true }
        catch { case _: TimeoutException => false }
      } finally {
        releaseGroup.countDown()
        releaseOther.countDown()
      }
      assertEquals(outer.get(5L, TimeUnit.SECONDS), Right(()))
      assertEquals(other.get(5L, TimeUnit.SECONDS), Right(()))
      caller.join()
      assert(completed, "a completed dispatch's caller was executing another dispatch's long group")
    }
  }

  test("bounded workgroups visit each task index exactly once") {
    Using.resource(WorkerPool(2, minGroups = 1, minWorkItems = 1)) { workgroups =>
      val visited = AtomicIntegerArray(32)
      val result  = workgroups.parallelFor(32L) { index =>
        assert(index >= 0L && index < 32L, s"out-of-range task index: $index")
        val _ = visited.incrementAndGet(index.toInt)
        Right(())
      }
      assertEquals(result, Right(()): Either[Fault, Unit])
      (0 until 32).foreach(index => assertEquals(visited.get(index), 1, s"task index $index"))
    }
  }
  test("ExecutionContext submissions can join nested workgroups when every worker is occupied") {
    Using.resource(WorkerPool(2, minGroups = 1, minWorkItems = 1)) { pool =>
      val entered = CountDownLatch(2)
      val visited = AtomicInteger()
      val tasks   = Vector.fill(2)(java.util.concurrent.FutureTask[Either[Fault, Unit]] { () =>
        entered.countDown()
        assertEquals(entered.await(5L, TimeUnit.SECONDS), true)
        pool.parallelFor(8L) { _ =>
          pool.parallelFor(3L) { _ =>
            val _ = visited.incrementAndGet()
            Right(())
          }
        }
      })
      tasks.foreach(pool.execute(_))
      tasks.foreach(task => assertEquals(task.get(5L, TimeUnit.SECONDS), Right(())))
      assertEquals(visited.get(), 48)
      assertEquals(pool.parallelFor(1L)(_ => Left(Fault.Cancelled)), Left(Fault.Cancelled))
    }
  }

  test("ExecutionContext reports failed submissions and continues accepting work") {
    val observed = java.util.concurrent.atomic.AtomicReference(Option.empty[Throwable])
    val reported = CountDownLatch(1)
    val error    = IllegalStateException("failed task")
    Using.resource(WorkerPool(
      1,
      reporter = failure => {
        observed.set(Some(failure))
        reported.countDown()
      }
    )) { pool =>
      pool.execute(() => throw error)
      assertEquals(reported.await(5L, TimeUnit.SECONDS), true)
      assertEquals(observed.get(), Some(error))
      val next = java.util.concurrent.FutureTask[Int](() => 42)
      pool.execute(next)
      assertEquals(next.get(5L, TimeUnit.SECONDS), 42)
    }
  }

  test("workgroup measurements are supplied to the caller") {
    val measured = java.util.concurrent.atomic.AtomicReference(Option.empty[WorkerPool.Measurement])
    Using.resource(WorkerPool(2, measurement = Some(value => measured.set(Some(value))))) { pool =>
      assertEquals(pool.parallelFor(7L)(_ => Right(())), Right(()))
      val result = measured.get().getOrElse(fail("missing measurement"))
      assertEquals(result.taskCount.raw, 7L)
      assert(result.workers >= 1 && result.workers <= 2)
      assert(result.elapsedNanos >= 0L)
    }
  }
  test("fatal workgroup errors wake callers with failure and reject subsequent submissions") {
    val escaped  = CountDownLatch(1)
    val observed = java.util.concurrent.atomic.AtomicReference[Throwable]()
    val fatal    = LinkageError("broken workgroup linkage")
    Using.resource(WorkerPool(1)) { pool =>
      val result = pool.parallelFor(1L) { _ =>
        Thread.currentThread().setUncaughtExceptionHandler { (_, error) =>
          observed.set(error)
          escaped.countDown()
        }
        throw fatal
      }
      assert(result.isLeft)
      assert(escaped.await(5L, TimeUnit.SECONDS))
      assert(observed.get() eq fatal)
      assert(pool.parallelFor(1L)(_ => Right(())).isLeft)
      intercept[RejectedExecutionException](pool.execute(() => ()))
    }
  }

  test("an out of memory error fails its job and the pool keeps working") {
    Using.resource(WorkerPool(1)) { pool =>
      val exhausted = pool.parallelFor(1L)(_ => throw OutOfMemoryError("Java heap space"))
      exhausted match {
        case Left(Fault.OutOfResources(detail)) => assert(detail.contains("server heap"), detail)
        case other                              => fail(s"expected out of resources, got $other")
      }
      assertEquals(pool.parallelFor(1L)(_ => Right(())), Right(()))
    }
  }

  test("launch residency and coscheduled helpers follow the multiprocessor count") {
    Using.resource(WorkerPool(2)) { pool =>
      assertEquals(pool.residency.raw, 128)
    }
    Using.resource(WorkerPool(2, multiprocessors = 16)) { pool =>
      assertEquals(pool.residency.raw, 512)
    }
    Using.resource(WorkerPool(2, multiprocessors = 84)) { pool =>
      assertEquals(pool.residency.raw, 2688)
    }
    val gate = CountDownLatch(160)
    Using.resource(WorkerPool(2, minGroups = 1, minWorkItems = 1, multiprocessors = 5)) { pool =>
      val result = pool.parallelFor(160L) { index =>
        if (index == 0L) pool.coschedule()
        gate.countDown()
        assertEquals(gate.await(5L, TimeUnit.SECONDS), true)
        Right(())
      }
      assertEquals(result, Right(()): Either[Fault, Unit])
    }
  }

}
