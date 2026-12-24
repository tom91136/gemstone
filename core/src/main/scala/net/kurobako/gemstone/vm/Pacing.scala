package net.kurobako.gemstone.vm

import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicLongArray
import java.util.concurrent.locks.ReentrantLock
import net.kurobako.gemstone.*
import net.kurobako.gemstone.concurrent.*

object Pacing {

  /** The steps a work-group may run ahead of the slowest running one once pacing engages, give or take the steps a
    * group takes between publishing its clock. Grid-wide hand-offs that assume co-scheduled work-groups, such as a
    * block reading a count every block has just agreed on, tolerate a few dozen steps of drift; a descheduled host
    * thread is unbounded.
    */
  val Skew: Long = 16L

  val Vacant: Long         = Long.MaxValue
  val Parked: Long         = Long.MaxValue - 1L
  private val FloorWaiting = -2L
  // One slot per cache line pair keeps a work-group's clock off the lines its neighbours publish to.
  private val Stride = 16
  private val Spins  = 2048

  /** A group publishes its clock whenever its step count has all these bits clear. */
  val Publishing: Long = 3L

  /** A launch whose work-groups run one at a time, which nothing has to pace. */
  val Unpaced: Pacing = Pacing(0)

  // The clocks of the running groups are counted per level in a ring, so the lowest occupied level is a lower bound on
  // the slowest running clock, found without scanning the slots. A group stays within a skew and a publish of that
  // bound once it has read it, so the live levels stay closer together than the ring is long.
  private val Levels      = 64
  private val LevelMask   = Levels - 1
  private val Guard: Long = 48L
  private val WaitNanos   = 1000000L

  private val current = PlatformConcurrency.threadLocal[Pace](() => Pace.Free)

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private final class Slots(val first: Int, val end: Int) {
    val size: Int                                  = end - first
    val clocks: AtomicLongArray                    = AtomicLongArray(size * Stride)
    val waiting: AtomicLongArray                   = AtomicLongArray(size * Stride)
    val waitingOn: AtomicLongArray                 = AtomicLongArray(size)
    val waitingFor: AtomicLongArray                = AtomicLongArray(size)
    val waiters: Array[PlatformConcurrency.Waiter] = Array.ofDim[PlatformConcurrency.Waiter](size)
    val free: AtomicLongArray                      = AtomicLongArray((size + 63) / 64)

    locally {
      var slot = 0
      while (slot < size) { clocks.set(slot * Stride, Vacant); waitingOn.set(slot, -1L); slot += 1 }
      var word = 0
      while (word < free.length()) {
        var bits = 0L
        var bit  = 0
        while (bit < 64 && word * 64 + bit < size) { bits |= 1L << bit; bit += 1 }
        free.set(word, bits)
        word += 1
      }
    }

    def line(slot: Int): Int = (slot - first) * Stride
  }

  /** The pace of the work-group running on this thread, if any. */
  def enclosing: Pace = current.get()

  def within[A](pace: Pace)(run: => A): A = {
    val outer = current.get()
    current.set(pace)
    try run
    finally current.set(outer)
  }
}

/** Keeps the running work-groups of one launch within [[Pacing.Skew]] steps of one another once a group polls memory
  * another group writes. Work-groups of an ordinary launch run on independent host threads and drift arbitrarily far
  * apart when the host deschedules one; code that waits on other groups through global memory, such as a software grid
  * barrier, may assume they stay close. Until [[engage]] nothing waits, so data-parallel launches keep their
  * throughput.
  *
  * Each running group publishes a step clock in its own slot and counts itself at that clock's level. The lowest
  * occupied level bounds the slowest running clock from below, so a group within the skew of that bound reads one clock
  * for its check and never looks at the other slots. A group past the bound waits until the bound reaches the clock it
  * needs, so the slowest group never waits and every waiting group resumes once it steps.
  *
  * A group registers at the bound while holding a lock that the bound's advance also takes, and the group's count then
  * keeps the bound from rising while it holds that level, so after [[join]] returns the bound can never pass the
  * group's clock. A finished or [[Pace.parked]] group holds no slot clock and holds nobody back.
  *
  * A waiting group parks its thread until the bound reaches the clock it needs, and a group that moves the bound wakes
  * the waiters it releases, so a woken waiter never scans the slots. A waiter scans for the slowest group, and parks on
  * its slot, only while the bound trails by more than [[Guard]] levels, which a group that keeps within the skew cannot
  * do for long. A launch with no more groups than processors spins on that clock briefly first, since every group then
  * has a processor and the wait is usually short.
  */
@SuppressWarnings(Array("scalafix:DisableSyntax.var"))
class Pacing(private val slots: Int, onEngage: () => Unit = () => (), atOnce: Int = Int.MaxValue) {
  import Pacing.*

  @volatile private var active = false
  private val base             = Slots(0, math.min(slots, atOnce))
  @volatile private var grown  = base
  private val levels           = AtomicLongArray(Levels * Stride)
  private val floor            = AtomicLong(0L)
  private val spins            = if (slots <= PlatformConcurrency.processors()) Spins else 0
  private val claiming         = AtomicLong(0L)
  private val available        = AtomicInteger(slots)
  // A registration and a floor advance must not interleave: the advance checks a level and then moves the floor, and a
  // group that registered between the two would be left below the floor for good. Checks, steps, and publishes never
  // take the lock; only registering a group and moving the floor do.
  private val lock = ReentrantLock()

  def engaged: Boolean = active

  /** Whether [[engage]] would still change anything. */
  def pending: Boolean = !active && slots > 1

  /** Starts pacing: from now on every running group's steps count. */
  def engage(): Unit = if (pending) { active = true; onEngage() }

  /** The pace of a group starting now, on a free slot, at the clock of the slowest group still running. */
  def join(): Pace =
    if (slots <= 1) Pace.Free
    else {
      val slot = claim()
      val at   = enter(slot, 0L)
      Pace(this, slot, slots, level = at, clock = at)
    }

  /** Publishes a clock, which wakes the groups parked on this slot whose target it reaches, and advances the bound. */
  def publish(slot: Int, from: Long, to: Long): Unit = {
    // The new level must be counted before the old one empties, or the bound could pass a moving group.
    val _ = levels.getAndAdd((to & LevelMask).toInt * Stride, 1L)
    val _ = levels.getAndAdd((from & LevelMask).toInt * Stride, -1L)
    setClock(slot, to)
    advance(from)
  }

  /** Stops counting a group that waits on the host rather than on the launch. */
  def pause(slot: Int, from: Long): Unit = {
    val _ = levels.getAndAdd((from & LevelMask).toInt * Stride, -1L)
    setClock(slot, Parked)
    advance(from)
  }

  /** Stops counting a group that has finished, which frees its slot. */
  def leave(slot: Int, from: Long): Unit = {
    val _ = levels.getAndAdd((from & LevelMask).toInt * Stride, -1L)
    setClock(slot, Vacant)
    release(slot)
    advance(from)
  }

  /** Starts counting a suspended group again, at the slowest clock if it fell behind meanwhile. */
  def resume(slot: Int, clock: Long): Long = {
    val at = enter(slot, clock)
    if (at > floor.get()) advance()
    at
  }

  /** A lower bound on the clock of the slowest running group. Every publish, park and leave advances it over the levels
    * it emptied and wakes the waiters it reaches, so it trails the slowest group by at most the levels emptied since
    * the last of those, and never passes a running group.
    */
  def running(): Long = floor.get()

  private def advance(emptied: Long): Unit =
    if ((emptied & LevelMask) == (floor.get() & LevelMask) && levels.get((emptied & LevelMask).toInt * Stride) == 0L)
      advance()

  /** Advances the bound over every level that no running group holds, one level for each pass, then wakes the waiters
    * the advance reaches. Only one group can hold the lock, so only it moves the bound, and a waiter woken late still
    * sees the moved bound.
    */
  private def advance(): Unit =
    if (levels.get((floor.get() & LevelMask).toInt * Stride) == 0L) {
      val from = floor.get()
      val to   = lock.withLock {
        var lowest = floor.get()
        var walked = 0
        while (walked < Levels && levels.get((lowest & LevelMask).toInt * Stride) == 0L) {
          lowest += 1L
          walked += 1
        }
        floor.set(lowest)
        lowest
      }
      if (to > from) wakeFloor(to)
    }

  /** Waits until `clock` is within the skew of the slowest other running group. Returns a clock the slowest group is at
    * or past, which `clock` may be below. The bound is enough while it is close: a waiter parks on the bound value it
    * needs, and the publish that moves the bound there wakes it. `seen` caches the clocks of the other slots for the
    * caller, and the slots are scanned only when the bound trails by more than [[Guard]].
    */
  def awaitSlow(slot: Int, clock: Long, seen: Array[Long]): Long = {
    var at        = floor.get()
    var floorWait = true
    var waiting   = true
    while (waiting && clock - at > Skew) {
      if (floorWait && clock - at <= Guard) floorWait = waitFloor(slot, clock - Skew)
      else {
        floorWait = true
        val lowest = slowest(slot, seen)
        if (lowest < 0) { at = clock; waiting = false }
        else if (clock - seen(lowest) <= Skew) { at = math.min(clock, seen(lowest)); waiting = false }
        else block(slot, lowest, clock - Skew)
      }
      if (waiting) at = floor.get()
    }
    at
  }

  private def waitFloor(waiter: Int, target: Long): Boolean = {
    register(waiter, FloorWaiting, target)
    if (floor.get() < target) PlatformConcurrency.parkNanos(WaitNanos)
    val reached = floor.get() >= target
    deregister(waiter)
    reached
  }

  private def wakeFloor(at: Long): Unit = eachPart { part =>
    var index = 0
    while (index < part.size) {
      if (part.waitingOn.get(index) == FloorWaiting && part.waitingFor.get(index) <= at)
        PlatformConcurrency.unpark(part.waiters(index))
      index += 1
    }
  }

  /** Waits until the clock of `slot` reaches `target`. The slot's group publishes a clock at or past the target when it
    * steps on, parks, or leaves, so the wait ends unless that group itself waits, on a slower group in turn.
    */
  private def block(waiter: Int, slot: Int, target: Long): Unit =
    if (!spin(slot, target)) sleep(waiter, slot, target)

  private def spin(slot: Int, target: Long): Boolean = {
    var spun = 0
    val part = of(slot)
    while (spun < spins && part.clocks.get(part.line(slot)) < target) { PlatformConcurrency.onSpinWait(); spun += 1 }
    spun < spins
  }

  /** A waiter registers for a target clock, then reads the clock before it parks. The sequentially consistent store of
    * the clock, followed by the read of the waiter count, guarantees that either the publisher sees the registration or
    * the waiter sees the clock.
    */
  private def sleep(waiter: Int, slot: Int, target: Long): Unit = {
    val part = of(slot)
    register(waiter, slot.toLong, target)
    count(slot, 1L)
    while (part.clocks.get(part.line(slot)) < target) PlatformConcurrency.park()
    deregister(waiter)
    count(slot, -1L)
  }

  private def register(waiter: Int, on: Long, target: Long): Unit = {
    val part  = of(waiter)
    val index = waiter - part.first
    part.waiters(index) = PlatformConcurrency.waiter()
    part.waitingFor.set(index, target)
    part.waitingOn.set(index, on)
  }

  private def deregister(waiter: Int): Unit = {
    val part = of(waiter)
    part.waitingOn.set(waiter - part.first, -1L)
  }

  private def count(slot: Int, change: Long): Unit = {
    val part = of(slot)
    val _    = part.waiting.getAndAdd(part.line(slot), change)
  }

  private def wake(slot: Int, clock: Long): Unit = eachPart { part =>
    var index = 0
    while (index < part.size) {
      if (part.waitingOn.get(index) == slot && part.waitingFor.get(index) <= clock)
        PlatformConcurrency.unpark(part.waiters(index))
      index += 1
    }
  }

  /** The slot of the other running group with the lowest clock, whose clock is then `seen(slot)`, or -1 when none runs.
    * A group's `seen` clocks never exceed the real ones while a slot keeps its group, so only the slowest needs
    * re-reading, and a slot seen vacant or parked is re-read each time in case a group takes it. A slot reused by a
    * newcomer at a lower bound can leave a cached clock above the real one, which lets the caller run at most about two
    * skews ahead of that newcomer until it re-reads the slot.
    */
  private def slowest(self: Int, seen: Array[Long]): Int = {
    eachPart { part =>
      var index = 0
      while (index < part.size) {
        val slot = part.first + index
        if (slot != self && seen(slot) >= Parked)
          seen(slot) = PlatformConcurrency.getAcquire(part.clocks, index * Stride)
        index += 1
      }
    }
    var at       = lowestSeen(self, seen)
    var rounds   = 0
    var verified = false
    while (at >= 0 && !verified && rounds <= slots) {
      val clock = acquireClock(at)
      verified = clock == seen(at)
      if (!verified) { seen(at) = clock; at = lowestSeen(self, seen); rounds += 1 }
    }
    at
  }

  private def acquireClock(slot: Int): Long = {
    val part = of(slot)
    PlatformConcurrency.getAcquire(part.clocks, part.line(slot))
  }

  private def lowestSeen(self: Int, seen: Array[Long]): Int = {
    var lowest = Parked
    var at     = -1
    var slot   = 0
    while (slot < slots) {
      if (slot != self && seen(slot) < lowest) { lowest = seen(slot); at = slot }
      slot += 1
    }
    at
  }

  /** Counts a group at the lowest level it may start from. The lock keeps the floor still until the count lands, and
    * the count in turn keeps the floor from rising while the group holds that level, so a group that runs is never
    * below the floor.
    */
  private def enter(slot: Int, clock: Long): Long = {
    val at = lock.withLock {
      val start = math.max(clock, floor.get())
      val _     = levels.getAndAdd((start & LevelMask).toInt * Stride, 1L)
      start
    }
    setClock(slot, at)
    at
  }

  private def setClock(slot: Int, clock: Long): Unit = {
    val part = of(slot)
    part.clocks.set(part.line(slot), clock)
    if (part.waiting.get(part.line(slot)) > 0L) wake(slot, clock)
  }

  private def reserve(): Unit = {
    var left = available.get()
    while (left > 0 && !available.compareAndSet(left, left - 1)) left = available.get()
    if (left == 0) throw IllegalStateException(s"more than $slots work-groups of one launch run at once")
  }

  private def of(slot: Int): Slots = if (slot < base.end) base else grown

  private inline def eachPart(inline visit: Slots => Unit): Unit = {
    visit(base)
    val last = grown
    if (last ne base) visit(last)
  }

  private def claim(): Int = {
    reserve()
    var slot = -1
    while (slot < 0) {
      slot = claimFrom(base)
      if (slot < 0 && base.end < slots) slot = claimFrom(grow())
    }
    slot
  }

  private def grow(): Slots = {
    if (grown eq base) lock.withLock { if (grown eq base) grown = Slots(base.end, slots) }
    grown
  }

  private def claimFrom(part: Slots): Int = {
    val free  = part.free
    val start = ((claiming.getAndIncrement() & Long.MaxValue) % free.length()).toInt
    var slot  = -1
    var word  = 0
    while (slot < 0 && word < free.length()) {
      val at   = (start + word) % free.length()
      var bits = free.get(at)
      while (slot < 0 && bits != 0L) {
        val bit = bits & -bits
        if (free.compareAndSet(at, bits, bits ^ bit))
          slot = part.first + at * 64 + java.lang.Long.numberOfTrailingZeros(bit)
        else bits = free.get(at)
      }
      word += 1
    }
    slot
  }

  private def release(slot: Int): Unit = {
    val part  = of(slot)
    val index = slot - part.first
    val word  = index / 64
    val bit   = 1L << (index % 64)
    var bits  = part.free.get(word)
    while (!part.free.compareAndSet(word, bits, bits | bit)) bits = part.free.get(word)
    val _ = available.incrementAndGet()
  }
}

object Pace {

  /** The pace of a work-group that runs alone or alongside every other group on one thread. */
  val Free: Pace = Pace(Pacing.Unpaced, slot = -1, slots = 0, level = 0L, clock = 0L)
}

/** One work-group's place in its launch's [[Pacing]]. Only the thread running the group uses it. */
@SuppressWarnings(Array("scalafix:DisableSyntax.var"))
class Pace(pacing: Pacing, slot: Int, slots: Int, private var level: Long, private var clock: Long) {
  private lazy val seen = Array.fill(slots)(Pacing.Vacant)
  private var bound     = Long.MinValue
  private var parked    = 0

  def engaged: Boolean = pacing.engaged

  /** Whether [[engage]] would still change anything. */
  def pending: Boolean = pacing.pending

  /** Starts pacing the launch this group belongs to. */
  def engage(): Unit = pacing.engage()

  /** Counts one step, first waiting while this group is too far ahead of the slowest. */
  def step(): Unit = if (pacing.engaged) advance()

  private def advance(): Unit = {
    clock += 1L
    if (clock > bound) { publish(); bound = await() + Pacing.Skew }
    else if ((clock & Pacing.Publishing) == 0L) publish()
  }

  private def await(): Long = {
    val at = pacing.running()
    if (clock - at <= Pacing.Skew) math.min(clock, at) else pacing.awaitSlow(slot, clock, seen)
  }

  private def publish(): Unit = { pacing.publish(slot, level, clock); level = clock }

  /** Runs `blocking`, which waits on the host rather than on the launch, without holding the launch's other groups
    * back. The group rejoins at the slowest running group's clock if it fell behind meanwhile.
    */
  def parked[A](blocking: => A): A =
    if (slot < 0) blocking
    else {
      if (parked == 0) pacing.pause(slot, level)
      parked += 1
      try blocking
      finally {
        parked -= 1
        if (parked == 0) {
          clock = pacing.resume(slot, clock)
          level = clock
          bound = Long.MinValue
          java.util.Arrays.fill(seen, Pacing.Vacant)
        }
      }
    }

  def leave(): Unit = if (slot >= 0) pacing.leave(slot, level)
}
