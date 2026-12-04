package net.kurobako.gemstone.vm

import net.kurobako.gemstone.vm.LaunchGeometry.*
import net.kurobako.gemstone.vm.RaceMonitor.*
import scala.collection.mutable

object SharedRaceShadow {
  private val InitialBytes = 1 << 16
  private val Slots        = 4
  private val FirstReader  = 2
  private val FunctionBits = 48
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
  */
@SuppressWarnings(Array("scalafix:DisableSyntax.var"))
class SharedRaceShadow(monitor: RaceMonitor, kernel: String, group: Coordinates, sharedBytes: Int, unitLanes: Int)
    derives CanEqual {
  import SharedRaceShadow.*

  SharedRaceShadow.built.get()(0) += 1L

  private var capacity = 0
  private var epoch    = 1
  private var stamp    = Array.emptyIntArray
  private var flags    = Array.emptyByteArray
  private var who      = Array.emptyIntArray
  private var where    = Array.emptyLongArray
  private var born     = Array.emptyIntArray
  private var floors   = Array.emptyIntArray
  private var phases   = 0
  private val names    = mutable.ArrayBuffer.empty[String]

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
    capacity = size
  }

  private inline def lockstep(a: Int, b: Int): Boolean = a / unitLanes == b / unitLanes

  /** Checks and records `thread`'s access of `bytes` bytes at shared `offset`, reporting at most one race. Bytes
    * outside the workgroup's shared memory are not tracked.
    */
  def access(thread: Int, site: Long, write: Boolean, atomic: Boolean, offset: Long, bytes: Int): Unit = {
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
        }
        val bits = flags(at).toInt
        if (!found) {
          var slot = 0
          while (!found && slot < (if (write) Slots else FirstReader)) {
            val other = who(at * Slots + slot)
            if (
              other != 0 && !lockstep(other - 1, thread) && !(atomic && (bits & (1 << slot)) != 0) &&
              born(at * Slots + slot) >= floor(thread)
            ) {
              found = true
              conflict(
                other - 1,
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
        record(at, thread, site, write, atomic, bits)
        at += 1
      }
    }
  }

  private def record(at: Int, thread: Int, site: Long, write: Boolean, atomic: Boolean, bits: Int): Unit = {
    val low                  = if (write) 0 else FirstReader
    val base                 = at * Slots + low
    val one                  = who(base)
    val two                  = who(base + 1)
    val oneUnit              = one != 0 && lockstep(one - 1, thread)
    val twoUnit              = two != 0 && lockstep(two - 1, thread)
    def put(slot: Int): Unit = {
      val mask = 1 << (low + slot)
      who(base + slot) = thread + 1
      where(base + slot) = site
      born(base + slot) = phases
      flags(at) = ((bits & ~mask) | (if (atomic) mask else 0)).toByte
    }
    def atomicAt(slot: Int): Boolean   = (bits & (1 << (low + slot))) != 0
    def supersedes(slot: Int): Boolean = if (write) !(atomic && !atomicAt(slot)) else atomicAt(slot) && !atomic
    if (oneUnit) { if (supersedes(0)) put(0) }
    else if (twoUnit) { if (supersedes(1)) put(1) }
    else if (one == 0) put(0)
    else if (two == 0) put(1)
    else if (!atomic) {
      if (atomicAt(0)) put(0)
      else if (atomicAt(1)) put(1)
    }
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

  private inline def floor(thread: Int): Int = if (thread < floors.length) floors(thread) else 0

  /** A transaction barrier completed a phase and returns the number that names it; only the threads that [[waited]] on
    * that number are ordered after the accesses made before it.
    */
  def completed(): Int = { phases += 1; phases }

  /** `thread` observed the completion numbered `phase`, which orders its later accesses after earlier ones. */
  def waited(thread: Int, phase: Int): Unit = {
    if (thread >= floors.length) floors = java.util.Arrays.copyOf(floors, math.max(thread + 1, floors.length * 2))
    if (floors(thread) < phase) floors(thread) = phase
  }

  /** Every live thread of the workgroup reached a barrier: all earlier accesses are ordered before later ones. */
  def barrier(): Unit = {
    epoch += 1
    if (epoch == Int.MaxValue) { java.util.Arrays.fill(stamp, 0); epoch = 1 }
  }

  /** The lockstep units `participates` selects reached a barrier, as [[barrier]] with a predicate on threads does. */
  def barrierUnits(participates: Int => Boolean): Unit = barrier(thread => participates(thread / unitLanes))

  /** The threads `participates` selects reached a barrier, which orders their own earlier accesses before their later
    * ones and says nothing of the others, so the accesses of other threads stay recorded.
    */
  def barrier(participates: Int => Boolean): Unit = {
    var at = 0
    while (at < capacity) {
      if (stamp(at) == epoch) {
        var slot = at * Slots
        while (slot < at * Slots + Slots) {
          if (who(slot) != 0 && participates(who(slot) - 1)) who(slot) = 0
          slot += 1
        }
      }
      at += 1
    }
  }
}
