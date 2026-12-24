package net.kurobako.gemstone.vm

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicIntegerArray
import java.util.concurrent.atomic.AtomicReference
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.testing.*
import scala.annotation.tailrec
import scala.concurrent.duration.*
import scala.util.Using

class PacingSuite extends Suite {
  private val Settle = 50L

  private def stepping(pace: Pace, count: Int, steps: AtomicInteger = AtomicInteger()): (Thread, AtomicInteger) = {
    val thread = Thread { () =>
      (0 until count).foreach { _ =>
        pace.step()
        val _ = steps.incrementAndGet()
      }
    }
    thread.setDaemon(true)
    thread.start()
    (thread, steps)
  }

  private def finished(thread: Thread): Boolean = { thread.join(10000L); !thread.isAlive }

  private def until(condition: => Boolean): Boolean = {
    val deadline = 10.seconds.fromNow
    while (!condition && deadline.hasTimeLeft()) Thread.sleep(1L)
    condition
  }

  test("an unengaged launch lets a group run any distance ahead of an idle one") {
    val pacing          = Pacing(2)
    val idle            = pacing.join()
    val (leader, steps) = stepping(pacing.join(), 100000)
    assert(finished(leader))
    assertEquals(steps.get(), 100000)
    idle.leave()
  }

  test("an engaged leader waits within the skew of the slowest group and resumes as it steps") {
    val pacing = Pacing(2)
    pacing.engage()
    val slowest         = pacing.join()
    val (leader, steps) = stepping(pacing.join(), 1000)
    Thread.sleep(Settle)
    val ahead = steps.get()
    assert(ahead <= Pacing.Skew + 1, ahead)
    assert(leader.isAlive)
    (0 until 1000).foreach(_ => slowest.step())
    assert(finished(leader))
    assertEquals(steps.get(), 1000)
  }

  test("a leader that registers before the slowest runs finishes even when its thread starts late") {
    val pacing = Pacing(2)
    pacing.engage()
    val slowest = pacing.join()
    // The leader's thread takes a while to start; registering the group must not depend on that thread.
    val (leader, steps) = stepping({ Thread.sleep(100L); pacing.join() }, 1000)
    (0 until 1000).foreach(_ => slowest.step())
    assert(finished(leader))
    assertEquals(steps.get(), 1000)
  }

  test("the slowest group never waits, and a group that finishes holds nobody back") {
    val pacing = Pacing(2)
    pacing.engage()
    val slowest       = pacing.join()
    val (leader, led) = stepping(pacing.join(), 1000)
    val (alone, ran)  = stepping(slowest, 50)
    assert(finished(alone))
    assertEquals(ran.get(), 50)
    slowest.leave()
    assert(finished(leader))
    assertEquals(led.get(), 1000)
  }

  test("groups spinning on each other keep stepping, so neither waits forever") {
    val pacing = Pacing(2)
    pacing.engage()
    val flag                             = AtomicBoolean()
    def group(run: Pace => Unit): Thread = {
      val thread = Thread { () =>
        val pace = pacing.join()
        run(pace)
        pace.leave()
      }
      thread.setDaemon(true)
      thread.start()
      thread
    }
    val waiter = group(pace => while (!flag.get()) pace.step())
    val setter = group { pace =>
      (0 until 10000).foreach(_ => pace.step())
      flag.set(true)
    }
    assert(finished(setter))
    assert(finished(waiter))
  }

  test("parked and finished groups hold nobody back, and a resumed group rejoins at the slowest clock") {
    val pacing = Pacing(3)
    pacing.engage()
    val parked   = pacing.join()
    val finisher = pacing.join()
    finisher.leave()
    val ran = parked.parked {
      val (leader, steps) = stepping(pacing.join(), 1000)
      (finished(leader), steps.get())
    }
    assertEquals(ran, (true, 1000))
    val ahead = AtomicInteger()
    val _     = stepping(pacing.join(), 1000, ahead)
    Thread.sleep(Settle)
    assert(ahead.get() <= Pacing.Skew + 1, ahead.get())
    parked.leave()
  }

  test("a launch from inside a group parks the group, so its peers run on while the nested launch waits on them") {
    val geometry = LaunchGeometry.forLaunch(LaunchGeometry.Dimensions(1, 1, 1), LaunchGeometry.Dimensions(2, 1, 1))
      .fold(message => fail(message), identity)
    val nested = LaunchGeometry.forLaunch(LaunchGeometry.Dimensions(1, 1, 1), LaunchGeometry.Dimensions(1, 1, 1))
      .fold(message => fail(message), identity)
    val peerDone = CountDownLatch(1)
    val result   = Using.resource(WorkerPool(2)) { pool =>
      Dispatch.forEachGroup(geometry, pool) { (index, _, pace) =>
        pace.engage()
        if (index == 0L)
          Dispatch.forEachGroup(nested, Workgroups.Sequential) { (_, _, _) =>
            if (peerDone.await(10L, TimeUnit.SECONDS)) Right(()) else Left(Fault.Hang("the peer waited on the parent"))
          }
        else {
          (0 until 1000).foreach(_ => pace.step())
          peerDone.countDown()
          Right(())
        }
      }
    }
    assertEquals(result, Right(()))
  }

  test("groups that wait on a peer which has not started all run, however few the workers") {
    val groups   = 4
    val geometry = LaunchGeometry.forLaunch(LaunchGeometry.Dimensions(1, 1, 1), LaunchGeometry.Dimensions(4, 1, 1))
      .fold(message => fail(message), identity)
    val arrived = AtomicInteger()
    val result  = Using.resource(WorkerPool(2)) { pool =>
      Dispatch.forEachGroup(geometry, pool) { (_, _, pace) =>
        pace.engage()
        val _        = arrived.incrementAndGet()
        val deadline = 10.seconds.fromNow
        while (arrived.get() < groups && deadline.hasTimeLeft()) pace.step()
        if (arrived.get() == groups) Right(()) else Left(Fault.Hang("a group waited on a peer that never started"))
      }
    }
    assertEquals(result, Right(()))
  }

  test("a launch with far more slots than groups keeps the running groups within the skew") {
    val pacing = Pacing(4096)
    pacing.engage()
    val slowest         = pacing.join()
    val (leader, steps) = stepping(pacing.join(), 5000)
    assert(until(steps.get() >= Pacing.Skew))
    val held = steps.get()
    assert(held <= Pacing.Skew + 1, held)
    (0 until 5000).foreach(_ => slowest.step())
    assert(finished(leader))
    assertEquals(steps.get(), 5000)
  }

  test("groups joining and leaving while others run keep them within the skew of the slowest") {
    val pacing = Pacing(4)
    pacing.engage()
    val slowest         = pacing.join()
    val (leader, steps) = stepping(pacing.join(), 5000)
    val deadline        = 10.seconds.fromNow
    while (steps.get() < Pacing.Skew && deadline.hasTimeLeft()) Thread.sleep(1L)
    val held = steps.get()
    assert(Pacing.Skew <= held && held <= Pacing.Skew + 1, held)
    (0 until 20).foreach { _ =>
      val visitor = pacing.join()
      (0 until 8).foreach(_ => visitor.step())
      visitor.leave()
    }
    Thread.sleep(Settle)
    assertEquals(steps.get(), held)
    (0 until 5000).foreach(_ => slowest.step())
    assert(finished(leader))
    assertEquals(steps.get(), 5000)
  }

  test("a group past the slots a launch starts with is paced, and paces the others") {
    for (slowestPast <- Seq(false, true)) {
      val pacing = Pacing(130, atOnce = 2)
      pacing.engage()
      val first           = Vector.fill(2)(pacing.join())
      val past            = Vector.fill(128)(pacing.join())
      val (slowest, lead) = if (slowestPast) (past.last, first.head) else (first.head, past.last)
      (first ++ past).filter(pace => (pace ne slowest) && (pace ne lead)).foreach(_.leave())
      val (leader, steps) = stepping(lead, 1000)
      assert(until(steps.get() >= Pacing.Skew))
      Thread.sleep(Settle)
      assert(steps.get() <= Pacing.Skew + 1, steps.get())
      (0 until 1000).foreach(_ => slowest.step())
      assert(finished(leader))
      assertEquals(steps.get(), 1000)
      lead.leave()
      slowest.leave()
    }
  }

  test("a launch with one slot never waits, whatever it steps") {
    val pacing = Pacing(1)
    assert(!pacing.pending)
    pacing.engage()
    val pace = pacing.join()
    assert(pace eq Pace.Free)
    (0 until 100000).foreach(_ => pace.step())
    pace.parked(())
    pace.leave()
    assert(pace eq Pace.Free)
  }

  test("engaging twice starts pacing once") {
    val started = AtomicInteger()
    val pacing  = Pacing(2, () => { val _ = started.incrementAndGet() })
    assert(pacing.pending)
    pacing.engage()
    assert(pacing.engaged)
    assert(!pacing.pending)
    pacing.engage()
    assertEquals(started.get(), 1)
  }

  test("joining across multiple slot words never fails while slots remain available") {
    val slots  = WorkerPool.Residency
    val pacing = Pacing(slots)
    pacing.engage()
    val held = (0 until slots).map(_ => pacing.join())
    held(0).leave()
    held(1).leave()
    val stop    = AtomicBoolean()
    val failure = AtomicReference[Option[Throwable]](None)
    val threads = (0 until 2).map { _ =>
      val thread = Thread { () =>
        @tailrec def loop(remaining: Int): Unit =
          if (remaining > 0 && !stop.get()) {
            val pace = pacing.join()
            pace.leave()
            loop(remaining - 1)
          }
        try loop(200000)
        catch {
          case error: Throwable =>
            val _ = failure.compareAndSet(None, Some(error))
            stop.set(true)
        }
      }
      thread.setDaemon(true)
      thread.start()
      thread
    }
    try {
      assert(threads.forall(finished(_)))
      failure.get().foreach(error => fail(s"spurious slot exhaustion: ${error.getMessage}", error))
    } finally {
      stop.set(true)
      held.drop(2).foreach(_.leave())
    }
  }

  test("a decoupled look-back launch larger than residency finishes under gfx90a residency and pacing") {
    val groups   = 586
    val geometry = LaunchGeometry.forLaunch(LaunchGeometry.Dimensions(1, 1, 1), LaunchGeometry.Dimensions(586, 1, 1))
      .fold(message => fail(message), identity)
    Using.resource(WorkerPool(2, multiprocessors = 4)) { pool =>
      (0 until 5).foreach { round =>
        val published = AtomicIntegerArray(groups)
        val result    = Dispatch.forEachGroup(geometry, pool) { (index, _, pace) =>
          val id = index.raw.toInt
          if (id > 0) {
            pace.engage()
            val deadline = 10.seconds.fromNow
            while (published.get(id - 1) == 0 && deadline.hasTimeLeft()) pace.step()
            if (published.get(id - 1) == 0)
              Left(Fault.Hang(s"round $round: group $id timed out waiting on ${id - 1}"))
            else {
              published.set(id, 1)
              Right(())
            }
          } else {
            published.set(0, 1)
            Right(())
          }
        }
        assertEquals(result, Right(()), s"round $round")
      }
    }
  }

  test("a failing or throwing workgroup cancels a spinning peer and keeps the first fault") {
    val geometry = LaunchGeometry.forLaunch(LaunchGeometry.Dimensions(1, 1, 1), LaunchGeometry.Dimensions(2, 1, 1))
      .fold(message => fail(message), identity)
    Using.resource(WorkerPool(2, minGroups = 1L, minWorkItems = 1L)) { pool =>
      def check(failFirst: () => Either[Fault, Unit]): Either[Fault, Unit] = {
        val spinning  = CountDownLatch(1)
        val cancelled = AtomicBoolean()
        val peer      = AtomicReference(Option.empty[Either[Fault, Unit]])
        val outcome   = Dispatch.forEachGroup(geometry, pool, () => cancelled.set(true)) { (index, _, pace) =>
          if (index == 0L) {
            assert(spinning.await(5L, TimeUnit.SECONDS))
            failFirst()
          } else {
            spinning.countDown()
            val deadline = 5.seconds.fromNow
            while (!cancelled.get() && deadline.hasTimeLeft()) pace.step()
            val result = if (cancelled.get()) Left(Fault.Cancelled) else Left(Fault.Hang("peer was not cancelled"))
            peer.set(Some(result))
            result
          }
        }
        assertEquals(peer.get(), Some(Left(Fault.Cancelled)))
        outcome
      }
      val expected = Left(Fault.InvalidRequest("first failure"))
      assertEquals(check(() => expected), expected)
      check(() => throw IllegalStateException("unexpected failure")) match {
        case Left(fault: Fault.Backend) => assert(fault.message.raw.contains("unexpected failure"))
        case other                      => fail(s"expected backend fault, got $other")
      }
    }
  }
}
