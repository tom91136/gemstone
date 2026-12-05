package net.kurobako.gemstone.vm

import net.kurobako.gemstone.vm.LaunchGeometry.*
import net.kurobako.gemstone.vm.RaceMonitor.*
import scala.collection.mutable

object SharedRaceShadow {

  /** What a thread released to a transaction barrier by arriving at it: the time of the arrival and everything the
    * thread had learned of other threads until then.
    */
  final class Ticket private[vm] (
      private[vm] val unit: Int,
      private[vm] val cut: Int,
      private[vm] val view: mutable.LongMap[Int]
  )

  private val InitialBytes = 1 << 16
  private val Slots        = 4
  private val FirstReader  = 2
  private val FunctionBits = 48
  private val Lanes        = 32
  private val SpillBytes   = 64L
  private val SpillLimit   = 1L << 24
  private val SiteMask     = (1L << FunctionBits) - 1L
  private val built        = ThreadLocal.withInitial[Array[Long]](() => Array(0L))

  /** How many shadows the calling thread has built, so a run that checks nothing can show it built none whatever else
    * runs in the process.
    */
  def created: Long = built.get()(0)
}

/** The race state of one workgroup's shared memory, per byte: two writers and two readers, each pair from different
  * lockstep units, which stand for every writer and reader of the current barrier interval. It holds `sharedBytes`
  * bytes at most, and accesses outside that range are not tracked. A barrier that every live thread reaches starts a
  * new interval by bumping the epoch, so it costs the same whatever the allocation. Only the interpreter thread that
  * runs the workgroup calls it.
  *
  * Threads of one lockstep unit of `unitLanes` threads run each instruction together, so the shadow orders their
  * accesses and reports only pairs from different units. A `site` is the instruction address, with the number
  * [[function]] returned for a routine other than the kernel's own in the bits above 48.
  *
  * With `independent` set, the lanes of a 32 thread unit no longer run each instruction together, so every thread is a
  * unit of its own. An access carries the lanes of its issuing cohort, which it does not race with, and a [[warpSync]]
  * orders the lanes it covers as a barrier of those threads does. A record then stands for the lanes of one cohort that
  * accessed the byte between two orderings, and the access of another thread races with it unless it is ordered after
  * each of them.
  */
@SuppressWarnings(Array("scalafix:DisableSyntax.var", "scalafix:DisableSyntax.null"))
class SharedRaceShadow(
    monitor: RaceMonitor,
    kernel: String,
    group: Coordinates,
    sharedBytes: Int,
    unitLanes: Int,
    groupThreads: Int,
    independent: Boolean = false
) derives CanEqual {
  import SharedRaceShadow.*

  SharedRaceShadow.built.get()(0) += 1L

  private var capacity                                                      = 0
  private var epoch                                                         = 1
  private var stamp                                                         = Array.emptyIntArray
  private var flags                                                         = Array.emptyByteArray
  private var who                                                           = Array.emptyIntArray
  private var where                                                         = Array.emptyLongArray
  private var born                                                          = Array.emptyIntArray
  private var cohorts                                                       = Array.emptyIntArray
  private var members                                                       = Array.emptyIntArray
  private var counter                                                       = 0
  private var spilled: mutable.LongMap[mutable.ArrayBuffer[Spilled]] | Null = null
  private var spillHeld                                                     = 0L
  private var views: mutable.LongMap[mutable.LongMap[Int]] | Null           = null
  private val names                                                         = mutable.ArrayBuffer.empty[String]

  /** The number that names `routine` in the sites of its accesses. */
  def function(routine: String): Long = {
    val index = names.indexOf(routine)
    (if (index >= 0) index + 1L else { names += routine; names.size.toLong }) << FunctionBits
  }

  private def grow(needed: Int): Unit = {
    val size = math.min(sharedBytes, math.max(needed, math.max(InitialBytes, capacity * 2)))
    stamp = java.util.Arrays.copyOf(stamp, size)
    flags = java.util.Arrays.copyOf(flags, size)
    who = java.util.Arrays.copyOf(who, size * Slots)
    where = java.util.Arrays.copyOf(where, size * Slots)
    born = java.util.Arrays.copyOf(born, size * Slots)
    if (independent) {
      cohorts = java.util.Arrays.copyOf(cohorts, size * Slots)
      members = java.util.Arrays.copyOf(members, size * Slots)
    }
    capacity = size
  }

  private inline def unit(thread: Int): Int = if (independent) thread else thread / unitLanes

  private inline def lockstep(a: Int, b: Int): Boolean = unit(a) == unit(b)

  private inline def converged(cohort: Int, earlier: Int, thread: Int): Boolean =
    independent && earlier / Lanes == thread / Lanes && ((cohort >>> (thread & (Lanes - 1))) & 1) != 0

  /** The thread of the record in `slot` that the access of `thread` is unordered with, or -1 when it is ordered after
    * every thread the record stands for.
    */
  private def unordered(slot: Int, thread: Int): Int = {
    val owner = who(slot) - 1
    if (!independent) { if (lockstep(owner, thread) || released(thread, owner, born(slot))) -1 else owner }
    else {
      val base    = owner & ~(Lanes - 1)
      var pending = members(slot)
      var found   = -1
      while (found < 0 && pending != 0) {
        val member = base + java.lang.Integer.numberOfTrailingZeros(pending)
        pending &= pending - 1
        if (member != thread && !converged(cohorts(slot), member, thread) && !released(thread, member, born(slot)))
          found = member
      }
      found
    }
  }

  /** Checks and records `thread`'s access of `bytes` bytes at shared `offset`, reporting at most one race. Bytes
    * outside the workgroup's shared memory are not tracked.
    */
  def access(
      thread: Int,
      site: Long,
      write: Boolean,
      atomic: Boolean,
      offset: Long,
      bytes: Int,
      cohort: Int = 0
  ): Unit = {
    val first = math.max(offset, 0L)
    val last  = math.min(offset + bytes, sharedBytes.toLong)
    if (first < last) {
      val start = first.toInt
      val end   = last.toInt
      if (end > capacity) grow(end)
      var found = false
      var at    = start
      while (at < end) {
        if (stamp(at) != epoch) {
          stamp(at) = epoch
          flags(at) = 0
          java.util.Arrays.fill(who, at * Slots, at * Slots + Slots, 0)
          unspill(at)
        }
        val bits = flags(at).toInt
        if (!found) {
          var slot = 0
          while (!found && slot < (if (write) Slots else FirstReader)) {
            val culprit = if (who(at * Slots + slot) != 0) unordered(at * Slots + slot, thread) else -1
            if (culprit >= 0 && !(atomic && (bits & (1 << slot)) != 0)) {
              found = true
              conflict(
                culprit,
                where(at * Slots + slot),
                slot < FirstReader,
                (bits & (1 << slot)) != 0,
                thread,
                site,
                write,
                atomic,
                at
              )
            }
            slot += 1
          }
        }
        if (!found) found = clashSpilled(at, thread, site, write, atomic)
        record(at, thread, site, write, atomic, bits, cohort)
        at += 1
      }
    }
  }

  private final class Spilled(
      val unit: Int,
      val write: Boolean,
      val atomic: Boolean,
      var thread: Int,
      var site: Long,
      var born: Int,
      var cohort: Int
  )

  private def unspill(at: Int): Unit = if (spilled != null)
    spilled.nn.remove(at.toLong).foreach(entries => spillHeld -= entries.size * SpillBytes)

  private def clashSpilled(at: Int, thread: Int, site: Long, write: Boolean, atomic: Boolean): Boolean =
    spilled match {
      case null                                                 => false
      case table: mutable.LongMap[mutable.ArrayBuffer[Spilled]] =>
        table.get(at.toLong).flatMap(_.find { entry =>
          (write || entry.write) && !lockstep(entry.thread, thread) && !(atomic && entry.atomic) &&
          !converged(entry.cohort, entry.thread, thread) && !released(thread, entry.thread, entry.born)
        }).exists { entry =>
          conflict(entry.thread, entry.site, entry.write, entry.atomic, thread, site, write, atomic, at)
          true
        }
    }

  private def spill(at: Int, thread: Int, site: Long, write: Boolean, atomic: Boolean, cohort: Int): Unit = {
    if (spilled == null) spilled = mutable.LongMap.empty[mutable.ArrayBuffer[Spilled]]
    val entries = spilled.nn.getOrElseUpdate(at.toLong, mutable.ArrayBuffer.empty[Spilled])
    val owner   = unit(thread)
    entries.find(entry => entry.unit == owner && entry.write == write && entry.atomic == atomic) match {
      case Some(entry) =>
        entry.born = counter
        entry.cohort = cohort
      case None =>
        if (spillHeld + SpillBytes > SpillLimit)
          monitor.notice(
            s"shared race shadow spill limit of $SpillLimit bytes reached; some shared accesses are not checked"
          )
        else {
          spillHeld += SpillBytes
          entries += Spilled(owner, write, atomic, thread, site, counter, cohort)
        }
    }
  }

  private def record(
      at: Int,
      thread: Int,
      site: Long,
      write: Boolean,
      atomic: Boolean,
      bits: Int,
      cohort: Int
  ): Unit = {
    val low                 = if (write) 0 else FirstReader
    val base                = at * Slots + low
    def atomicAt(slot: Int) = (bits & (1 << (low + slot))) != 0
    def occupied(slot: Int) = who(base + slot) != 0
    def owner(slot: Int)    = who(base + slot) - 1
    def sameUnit(slot: Int) = occupied(slot) &&
      (if (independent) owner(slot) / Lanes == thread / Lanes && cohorts(base + slot) == cohort
       else lockstep(owner(slot), thread))
    def sameKind(slot: Int)  = sameUnit(slot) && atomicAt(slot) == atomic
    def dominated(slot: Int) = occupied(slot) && (!atomic || atomicAt(slot)) && unordered(base + slot, thread) < 0
    def put(slot: Int): Unit = {
      val mask = 1 << (low + slot)
      who(base + slot) = thread + 1
      where(base + slot) = site
      born(base + slot) = counter
      if (independent) {
        cohorts(base + slot) = cohort
        members(base + slot) = 1 << (thread & (Lanes - 1))
      }
      flags(at) = ((bits & ~mask) | (if (atomic) mask else 0)).toByte
    }
    def refresh(slot: Int): Unit =
      if (!independent) born(base + slot) = counter
      else if (born(base + slot) == counter) members(base + slot) |= 1 << (thread & (Lanes - 1))
      else put(slot)
    if (sameKind(0)) refresh(0)
    else if (sameKind(1)) refresh(1)
    else if (dominated(0)) put(0)
    else if (dominated(1)) put(1)
    else if (!occupied(0)) put(0)
    else if (!occupied(1)) put(1)
    else spill(at, thread, site, write, atomic, cohort)
  }

  private def conflict(
      earlier: Int,
      earlierSite: Long,
      earlierWrite: Boolean,
      earlierAtomic: Boolean,
      thread: Int,
      site: Long,
      write: Boolean,
      atomic: Boolean,
      at: Int
  ): Unit = monitor.report(Race(
    kernel,
    group,
    at.toLong,
    access(earlier, earlierSite, earlierWrite, earlierAtomic),
    access(thread, site, write, atomic)
  ))

  private def access(thread: Int, site: Long, write: Boolean, atomic: Boolean): Access = {
    val index = (site >>> FunctionBits).toInt
    Access(thread, Option.when(index > 0)(names(index - 1)), site & SiteMask, write, atomic)
  }

  private[vm] def nearClockWrap(): Unit = counter = Int.MaxValue - 2

  private def tick(): Int = {
    counter += 1
    if (counter == Int.MaxValue) { java.util.Arrays.fill(stamp, 0); views = null; counter = 1 }
    counter
  }

  private def released(accessor: Int, owner: Int, stamped: Int): Boolean = views match {
    case null                                         => false
    case table: mutable.LongMap[mutable.LongMap[Int]] =>
      table.get(unit(accessor).toLong).exists(_.getOrElse(unit(owner).toLong, 0) > stamped)
  }

  private def row(owner: Int): mutable.LongMap[Int] = {
    if (views == null) views = mutable.LongMap.empty[mutable.LongMap[Int]]
    views.nn.getOrElseUpdate(owner.toLong, mutable.LongMap.empty[Int])
  }

  private def learn(into: mutable.LongMap[Int], from: mutable.LongMap[Int]): Unit =
    from.foreachEntry((unit, cut) => if (cut > into.getOrElse(unit, 0)) into.update(unit, cut))

  /** `thread` releases what it accessed so far to a transaction barrier it arrives at, and returns the ticket for it.
    * The accesses it makes after this call are not part of the release.
    */
  def arrival(thread: Int): Ticket = {
    val owner = unit(thread)
    val cut   = tick()
    Ticket(owner, cut, row(owner).clone())
  }

  /** `thread` observed a completed phase of the barrier whose arrivals gave `tickets`. Its later accesses are ordered
    * after what each arriving thread had accessed and learned when it arrived; the other threads of the workgroup are
    * not.
    */
  def waited(thread: Int, tickets: Array[Ticket]): Unit = {
    val own = row(unit(thread))
    tickets.foreach { ticket =>
      if (ticket.cut > own.getOrElse(ticket.unit.toLong, 0)) own.update(ticket.unit.toLong, ticket.cut)
      learn(own, ticket.view)
    }
  }

  /** Every live thread of the workgroup reached a barrier: all earlier accesses are ordered before later ones. */
  def barrier(): Unit = {
    epoch += 1
    if (epoch == Int.MaxValue) { java.util.Arrays.fill(stamp, 0); epoch = 1 }
  }

  /** The lockstep units `participates` selects reached a barrier, as [[barrier]] with a predicate on threads does. */
  def barrierUnits(participates: Int => Boolean): Unit = barrier(thread => participates(thread / unitLanes))

  /** The threads `participates` selects reached a barrier, which orders what each accessed before the later accesses of
    * every one of them and says nothing of the other threads.
    */
  def barrier(participates: Int => Boolean): Unit =
    order((0 until groupThreads).filter(participates).map(unit).distinct)

  /** The lanes `lanes` (a bit per lane) of warp number `warp` synchronised, which orders what each accessed before the
    * later accesses of every one of them. Lanes beyond the workgroup are ignored, and a shadow whose units are whole
    * warps has nothing to order.
    */
  def warpSync(warp: Int, lanes: Int): Unit = if (independent) {
    val first = warp * Lanes
    order((0 until math.min(Lanes, groupThreads - first)).filter(lane => (lanes & (1 << lane)) != 0).map(first + _))
  }

  private def order(units: Seq[Int]): Unit = if (units.nonEmpty) {
    val cut    = tick()
    val merged = mutable.LongMap.empty[Int]
    units.foreach(member => learn(merged, row(member)))
    units.foreach(member => merged.update(member.toLong, cut))
    units.foreach(member => learn(row(member), merged))
  }
}
