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

  private def launching(pool: WorkerPool, count: Long >= 0)(
      task: Long >= 0 => Either[Fault, Unit]
  ): java.util.concurrent.FutureTask[Either[Fault, Unit]] = {
    val launch = java.util.concurrent.FutureTask[Either[Fault, Unit]](() => pool.parallelFor(count)(task))
    val caller = Thread(launch)
    caller.setDaemon(true)
    caller.start()
    val deadline = platform.monotonicNanos + TimeUnit.SECONDS.toNanos(5L)
    while (caller.getState != Thread.State.WAITING && !launch.isDone && platform.monotonicNanos < deadline)
      Thread.`yield`()
    launch
  }

  test("a worker keeps claiming from one launch while no new work waits") {
    val release = CountDownLatch(1)
    val order   = java.util.concurrent.ConcurrentLinkedQueue[Int]()
    Using.resource(WorkerPool(1)) { pool =>
      val launches = Vector.tabulate(2)(launch =>
        launching(pool, 512L) { index =>
          if (launch == 0 && index == 0L) assertEquals(release.await(5L, TimeUnit.SECONDS), true)
          val _ = order.add(launch)
          Right(())
        }
      )
      release.countDown()
      launches.foreach(launch => assertEquals(launch.get(20L, TimeUnit.SECONDS), Right(())))
    }
    val seen     = order.asScala.toVector
    val switches = seen.zip(seen.drop(1)).count(_ != _)
    assertEquals(seen.size, 1024)
    assert(switches < 256, s"the worker changed launch $switches times over ${seen.size} groups")
  }

  test("work submitted while a launch runs starts at the next group boundary") {
    val entered = CountDownLatch(1)
    val release = CountDownLatch(1)
    val visited = AtomicInteger()
    Using.resource(WorkerPool(1)) { pool =>
      val large = launching(pool, 4096L) { index =>
        if (index == 0L) { entered.countDown(); assertEquals(release.await(5L, TimeUnit.SECONDS), true) }
        val _ = visited.incrementAndGet()
        Right(())
      }
      assertEquals(entered.await(5L, TimeUnit.SECONDS), true)
      val short = java.util.concurrent.FutureTask[Int](() => visited.get())
      pool.execute(short)
      release.countDown()
      val preceding = short.get(5L, TimeUnit.SECONDS)
      assert(preceding <= 2, s"new work waited for $preceding groups")
      assertEquals(large.get(20L, TimeUnit.SECONDS), Right(()))
    }
  }

  test("work that arrives sends every worker back to the queue at its next group boundary") {
    val step    = java.util.concurrent.Semaphore(0, true)
    val entered = java.util.concurrent.Semaphore(0)
    val stopped = java.util.concurrent.atomic.AtomicBoolean()
    val pool    = new WorkerPool(4, minGroups = 1, minWorkItems = 1) {
      override protected def slice: Long = TimeUnit.HOURS.toNanos(1L)
    }
    Using.resource(pool) { pool =>
      val long = launching(pool, 1000000L) { _ =>
        entered.release()
        step.acquire()
        if (stopped.get()) Left(Fault.Backend("stopped")) else Right(())
      }
      try {
        assertEquals(entered.tryAcquire(4, 5L, TimeUnit.SECONDS), true)
        val both  = CountDownLatch(2)
        val short = launching(pool, 2L) { _ =>
          entered.release()
          both.countDown()
          if (both.await(5L, TimeUnit.SECONDS)) Right(()) else Left(Fault.Backend("no second worker"))
        }
        (1 to 4).foreach { _ =>
          step.release()
          assertEquals(entered.tryAcquire(5L, TimeUnit.SECONDS), true)
        }
        assertEquals(short.get(10L, TimeUnit.SECONDS), Right(()): Either[Fault, Unit])
      } finally {
        stopped.set(true)
        step.release(1000000)
      }
      assertEquals(long.get(20L, TimeUnit.SECONDS), Left(Fault.Backend("stopped")): Either[Fault, Unit])
    }
  }

  test("a launch from inside a group gets further workers while another launch holds them") {
    val occupied = CountDownLatch(4)
    val finished = java.util.concurrent.atomic.AtomicBoolean()
    Using.resource(WorkerPool(4, minGroups = 1, minWorkItems = 1)) { pool =>
      val long = launching(pool, 1000000L) { _ =>
        occupied.countDown()
        if (!finished.get()) Thread.sleep(1L)
        Right(())
      }
      assertEquals(occupied.await(5L, TimeUnit.SECONDS), true)
      val together = CountDownLatch(3)
      val nested   = java.util.concurrent.FutureTask[Either[Fault, Unit]](() =>
        pool.parallelFor(3L) { _ =>
          together.countDown()
          assertEquals(together.await(5L, TimeUnit.SECONDS), true)
          Right(())
        }
      )
      pool.execute(nested)
      try assertEquals(nested.get(10L, TimeUnit.SECONDS), Right(()))
      finally finished.set(true)
      assertEquals(long.get(20L, TimeUnit.SECONDS), Right(()))
    }
  }

  test("launches that share one worker all advance before any of them ends") {
    val counts = AtomicIntegerArray(3)
    val others = java.util.concurrent.atomic.AtomicInteger(Int.MaxValue)
    Using.resource(WorkerPool(1)) { pool =>
      val launches = Vector.tabulate(3)(launch =>
        launching(pool, 2000L) { index =>
          val until = platform.monotonicNanos + 20000L
          while (platform.monotonicNanos < until) {}
          val _ = counts.incrementAndGet(launch)
          if (index == 1999L) {
            val _ = others.accumulateAndGet((0 until 3).map(counts.get).min, math.min)
          }
          Right(())
        }
      )
      launches.foreach(launch => assertEquals(launch.get(30L, TimeUnit.SECONDS), Right(())))
    }
    assert(others.get() > 1000, s"a launch had run ${others.get()} groups when another ended")
  }

  test("groups that wait on a lower index finish while launches outnumber the workers") {
    for (workers <- Seq(2, 3, 8))
      Using.resource(WorkerPool(workers.unsafe[Int > 0], minGroups = 1, minWorkItems = 1)) { pool =>
        val launches = Vector.fill(2 * workers + 1) {
          val done = AtomicIntegerArray(400)
          launching(pool, 400L) { index =>
            val deadline = platform.monotonicNanos + TimeUnit.SECONDS.toNanos(10L)
            while (index > 0L && done.get(index.toInt - 1) == 0 && platform.monotonicNanos < deadline) Thread.`yield`()
            assert(index == 0L || done.get(index.toInt - 1) == 1, s"group $index waited on a group nobody ran")
            done.set(index.toInt, 1)
            Right(())
          }
        }
        launches.foreach(launch => assertEquals(launch.get(30L, TimeUnit.SECONDS), Right(())))
      }
  }

  test("every group of competing launches runs exactly once") {
    Using.resource(WorkerPool(3, minGroups = 1, minWorkItems = 1)) { pool =>
      val visits   = Vector.tabulate(12)(launch => AtomicIntegerArray(1 + launch * launch * 37))
      val launches = visits.map { visited =>
        java.util.concurrent.FutureTask[Either[Fault, Unit]](() =>
          pool.parallelFor(visited.length().toLong.unsafe[Long >= 0]) { index =>
            val _ = visited.incrementAndGet(index.toInt)
            Right(())
          }
        )
      }
      launches.foreach(pool.execute(_))
      launches.foreach(launch => assertEquals(launch.get(20L, TimeUnit.SECONDS), Right(())))
      visits.foreach(visited =>
        assertEquals((0 until visited.length()).filter(visited.get(_) != 1), Seq.empty[Int])
      )
    }
  }

  test("a failed group stops its launch and leaves a competing launch whole") {
    val failed = java.util.concurrent.atomic.AtomicBoolean()
    val late   = AtomicInteger()
    val other  = AtomicInteger()
    Using.resource(WorkerPool(4, minGroups = 1, minWorkItems = 1)) { pool =>
      val visited = AtomicIntegerArray(20000)
      val failing = launching(pool, 20000L) { index =>
        if (failed.get()) { val _ = late.incrementAndGet() }
        val _ = visited.incrementAndGet(index.toInt)
        if (index == 100L) { failed.set(true); Left(Fault.Cancelled) }
        else { Thread.sleep(1L); Right(()) }
      }
      val whole = launching(pool, 200L) { _ =>
        val _ = other.incrementAndGet()
        Right(())
      }
      assertEquals(failing.get(20L, TimeUnit.SECONDS), Left(Fault.Cancelled))
      assertEquals(whole.get(20L, TimeUnit.SECONDS), Right(()))
      assertEquals((0 until 20000).filter(visited.get(_) > 1), Seq.empty[Int])
      assert(late.get() < 100, s"${late.get()} groups started after the failure")
      assertEquals(other.get(), 200)
    }
  }

  test("closing the pool stops a running launch without repeating a group") {
    val running = CountDownLatch(2)
    val visited = AtomicIntegerArray(100000)
    val pool    = WorkerPool(2, minGroups = 1, minWorkItems = 1)
    val launch  = launching(pool, 100000L) { index =>
      val _ = visited.incrementAndGet(index.toInt)
      running.countDown()
      try Thread.sleep(1L)
      catch { case _: InterruptedException => Thread.currentThread().interrupt() }
      Right(())
    }
    try assertEquals(running.await(5L, TimeUnit.SECONDS), true)
    finally pool.close()
    assert(launch.get(10L, TimeUnit.SECONDS).isLeft)
    assertEquals((0 until 100000).filter(visited.get(_) > 1), Seq.empty[Int])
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
