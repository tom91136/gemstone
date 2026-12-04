package net.kurobako.gemstone.vm

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReferenceArray
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.vm.LaunchGeometry.*
import net.kurobako.gemstone.vm.RaceMonitor.*
import scala.collection.mutable

object GlobalRaceShadow {

  /** How far an atomic, a fence, or a release reaches. System scope counts as [[Device]], which is the widest scope the
    * emulator has.
    */
  inline val Workgroup = 0
  inline val Cluster   = 1
  inline val Device    = 2

  private val PageShift        = 12
  private val GranuleShift     = 3
  private val Granules         = 1 << (PageShift - GranuleShift)
  private val Slots            = 4
  private val SlotBytes        = 24L
  private val FunctionBits     = 48
  private val SiteMask         = (1L << FunctionBits) - 1L
  private val WriteBit         = 1 << 8
  private val StrongBit        = 1 << 9
  private val ScopeShift       = 10
  private val ThreadShift      = 12
  private val ThreadMask       = (1 << 20) - 1
  private val MaskBits         = 0xff
  private[vm] val DefaultLimit = 1L << 30
  private val built            = ThreadLocal.withInitial[Array[Long]](() => Array(0L))

  /** How many shadows the calling thread has built, so a run that checks nothing can show it built none whatever else
    * runs in the process.
    */
  def created: Long = built.get()(0)

  private[vm] final class Located(val allocation: Long, val offset: Long)

  /** A vector clock: the latest time of each workgroup that the owner is ordered after. */
  private[vm] final class Clock {
    private val times = mutable.LongMap.empty[Int]

    def get(group: Int): Int = times.getOrElse(group.toLong, 0)

    def set(group: Int, time: Int): Unit = times.update(group.toLong, time)

    def join(other: Clock): Unit =
      if (other ne this)
        other.times.foreachEntry((group, time) => if (time > times.getOrElse(group, 0)) times.update(group, time))

    def copy(): Clock = { val result = Clock(); result.join(this); result }
  }

  /** What releases at one address published. A publication at cluster scope is visible only within its cluster. */
  private[vm] final class SyncVar {
    private val device   = Clock()
    private val clusters = mutable.LongMap.empty[Clock]

    def publish(from: Clock, scope: Int, cluster: Int): Unit = synchronized {
      if (scope >= Device) device.join(from)
      if (scope >= Cluster && cluster >= 0) clusters.getOrElseUpdate(cluster.toLong, Clock()).join(from)
    }

    def visibleTo(into: Clock, scope: Int, cluster: Int): Unit = synchronized {
      if (scope >= Device) into.join(device)
      if (scope >= Cluster && cluster >= 0) clusters.get(cluster.toLong).foreach(into.join(_))
    }
  }

  /** The race state of up to one page of an allocation, four recorded accesses per eight bytes. */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private[vm] final class Page {
    var capacity = 0
    var ident    = Array.emptyLongArray
    var site     = Array.emptyLongArray
    var meta     = Array.emptyIntArray
    var epoch    = Array.emptyIntArray

    def resize(granules: Int): Unit = {
      ident = java.util.Arrays.copyOf(ident, granules * Slots)
      site = java.util.Arrays.copyOf(site, granules * Slots)
      meta = java.util.Arrays.copyOf(meta, granules * Slots)
      epoch = java.util.Arrays.copyOf(epoch, granules * Slots)
      capacity = granules
    }
  }

  /** One workgroup's view of the launch's global memory. The workgroup is the unit of order: its threads are ordered
    * among themselves by barriers the other races checks track, so accesses of one workgroup never race here. A handle
    * belongs to the thread that runs the workgroup.
    */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var", "scalafix:DisableSyntax.null"))
  final class GroupRace private[GlobalRaceShadow] (shadow: GlobalRaceShadow, val index: Int, val cluster: Int)
      derives CanEqual {
    private val clock                 = Clock()
    private var epoch                 = 0
    private var fenced: Clock | Null  = null
    private var fencedScope           = Workgroup
    private var pending: Clock | Null = null

    clock.set(index, 1)

    /** The number that names `routine` in the sites of this launch's accesses. */
    def function(routine: String): Long = shadow.function(routine)

    private[GlobalRaceShadow] def ordered(group: Int, time: Int, recorded: Int): Boolean =
      recorded < epoch || time <= clock.get(group)

    private[GlobalRaceShadow] def now: Int = clock.get(index)

    private[GlobalRaceShadow] def epochNow: Int = epoch

    private[GlobalRaceShadow] def clockOf: Clock = clock

    private[GlobalRaceShadow] def take(all: Clock): Unit = clock.join(all)

    private def tick(): Unit = clock.set(index, clock.get(index) + 1)

    /** Checks and records `thread`'s access of `bytes` bytes at the guest `address`, reporting at most one race. A
      * `strong` access is an atomic, or a load or store the ISA orders, which races with other strong accesses only
      * where a scope leaves the other workgroup out. `acquire` and `release` give it edges at `scope`. An address that
      * lies in no allocation is not tracked.
      */
    def access(
        thread: Int,
        site: Long,
        address: Long,
        bytes: Int,
        write: Boolean,
        strong: Boolean,
        scope: Int,
        acquire: Boolean,
        release: Boolean
    ): Unit = if (bytes > 0) shadow.resolve(address, bytes) match {
      case null             => ()
      case located: Located =>
        val reaches = strong && scope > Workgroup
        if (reaches) {
          if (acquire) shadow.sync(address).foreach(_.visibleTo(clock, scope, cluster))
          else shadow.sync(address).foreach(_.visibleTo(laterAcquire(), scope, cluster))
        }
        shadow.touch(this, located, thread, site, bytes, write, strong, scope)
        if (reaches && write) {
          if (release) {
            shadow.syncFor(address).publish(clock, scope, cluster)
            tick()
          } else
            fenced match {
              case null         => ()
              case prior: Clock =>
                shadow.syncFor(address).publish(prior, math.min(fencedScope, scope), cluster)
            }
        }
    }

    private def laterAcquire(): Clock = pending match {
      case null        => val made = Clock(); pending = made; made
      case have: Clock => have
    }

    /** A fence at `scope`. A release fence lets the atomic stores after it publish what came before it, and an acquire
      * fence takes what the atomic loads before it read. Sequential fences are ordered by the order they ran in.
      */
    def fence(acquire: Boolean, release: Boolean, sequential: Boolean, scope: Int): Unit = if (scope > Workgroup) {
      if (sequential) shadow.sequential.visibleTo(clock, scope, cluster)
      if (acquire || sequential)
        pending match {
          case null        => ()
          case seen: Clock => clock.join(seen)
        }
      if (release || sequential) {
        fenced = clock.copy()
        fencedScope = scope
        if (sequential) shadow.sequential.publish(clock, scope, cluster)
        tick()
      }
    }

    /** This workgroup left a grid barrier that every workgroup of the launch reached. */
    def gridBarrier(): Unit = epoch += 1

    private[GlobalRaceShadow] def advance(): Unit = tick()
  }

  /** Orders every access the `members` made so far before every access they make next, as a cluster barrier does for
    * the workgroups of one cluster. They must all be waiting at it.
    */
  def order(members: Seq[GroupRace]): Unit = {
    val all = Clock()
    members.foreach(member => all.join(member.clockOf))
    members.foreach { member => member.take(all); member.advance() }
  }
}

/** The race state of a launch's global memory, which every workgroup reports into whatever thread runs it, so every
  * entry point is safe to call concurrently. It holds a page for each page of an allocation that an access touched and
  * no more, a page holds the granules up to the last one touched, and an address that lies in no allocation touches
  * nothing. Together the pages hold at most a fixed number of bytes; the first access beyond that is reported once and
  * is not tracked.
  *
  * Order is a vector clock for each workgroup, as in FastTrack: a release publishes the clock at its address, and an
  * acquire of that address takes it. A sequential fence publishes to and takes from one launch-wide clock, which orders
  * those fences by the order they ran in.
  */
@SuppressWarnings(Array("scalafix:DisableSyntax.var", "scalafix:DisableSyntax.null"))
class GlobalRaceShadow(
    monitor: RaceMonitor,
    kernel: String,
    memory: AddressSpace,
    groups: Int,
    limit: Long = GlobalRaceShadow.DefaultLimit
) derives CanEqual {
  import GlobalRaceShadow.*

  GlobalRaceShadow.built.get()(0) += 1L
  monitor.register(this)

  private val clusters       = AtomicReferenceArray[Integer](math.max(groups, 1))
  private val places         = AtomicReferenceArray[Coordinates](math.max(groups, 1))
  private val allocated      = ConcurrentHashMap[Long, ConcurrentHashMap[Long, Page]]()
  private val syncs          = ConcurrentHashMap[Long, SyncVar]()
  private val names          = mutable.ArrayBuffer.empty[String]
  private val used           = AtomicLong(0L)
  private val pageCount      = AtomicInteger(0)
  private[vm] val sequential = SyncVar()

  /** How many pages and shadow bytes this launch holds. */
  def pages: Long = pageCount.get().toLong
  def bytes: Long = used.get()

  /** The handle for workgroup number `index` of the launch, which is in cluster `cluster`, or -1 for none. */
  def group(index: Int, coordinates: Coordinates, cluster: Int): GroupRace = {
    clusters.set(index, Integer.valueOf(cluster))
    places.set(index, coordinates)
    GroupRace(this, index, cluster)
  }

  private[vm] def function(routine: String): Long = synchronized {
    val index = names.indexOf(routine)
    (if (index >= 0) index + 1L else { names += routine; names.size.toLong }) << FunctionBits
  }

  private def named(site: Long): (Option[String], Long) = {
    val index = (site >>> FunctionBits).toInt
    (Option.when(index > 0)(synchronized(names(index - 1))), site & SiteMask)
  }

  private[vm] def resolve(address: Long, bytes: Int): Located | Null =
    memory.locate(GuestAddress(address), bytes.unsafe[Int >= 0]) match {
      case Right(AddressSpace.Location.Within(allocation, offset)) => Located(allocation.unwrap.raw, offset.raw)
      case _                                                       => null
    }

  private[vm] def sync(address: Long): Option[SyncVar] = Option(syncs.get(address))

  private[vm] def syncFor(address: Long): SyncVar = syncs.computeIfAbsent(address, _ => SyncVar())

  private def includes(scope: Int, a: Int, b: Int): Boolean =
    scope >= Device ||
      (scope == Cluster && {
        val cluster = clusters.get(a)
        cluster != null && cluster.intValue >= 0 && cluster == clusters.get(b)
      })

  private def page(allocation: Long, index: Long): Page = {
    val table = allocated.computeIfAbsent(allocation, _ => ConcurrentHashMap[Long, Page]())
    val found = table.get(index)
    if (found != null) found
    else
      table.computeIfAbsent(index, _ => { pageCount.incrementAndGet(); Page() })
  }

  private[vm] def touch(
      by: GroupRace,
      where: Located,
      thread: Int,
      site: Long,
      bytes: Int,
      write: Boolean,
      strong: Boolean,
      scope: Int
  ): Unit = {
    var at    = where.offset
    val end   = where.offset + bytes
    var found = false
    while (at < end) {
      val inside = (at & ((1 << GranuleShift) - 1)).toInt
      val count  = math.min((1 << GranuleShift) - inside, (end - at).toInt)
      val mask   = ((1 << count) - 1) << inside
      val target = page(where.allocation, at >> PageShift)
      val slot   = ((at >> GranuleShift).toInt) & (Granules - 1)
      target.synchronized {
        if (slot >= target.capacity && !grow(target, slot + 1)) monitor.notice(
          s"global race shadow limit of $limit bytes reached; later global accesses are not checked"
        )
        else found = granule(target, slot, by, where, at, mask, thread, site, write, strong, scope, found)
      }
      at += count
    }
  }

  private def grow(target: Page, needed: Int): Boolean = {
    val granules = math.min(Granules, math.max(needed, math.max(16, target.capacity * 2)))
    val delta    = (granules - target.capacity).toLong * Slots * SlotBytes
    if (used.addAndGet(delta) > limit) { used.addAndGet(-delta); false }
    else { target.resize(granules); true }
  }

  private def granule(
      target: Page,
      slot: Int,
      by: GroupRace,
      where: Located,
      at: Long,
      mask: Int,
      thread: Int,
      site: Long,
      write: Boolean,
      strong: Boolean,
      scope: Int,
      alreadyReported: Boolean
  ): Boolean = {
    val base     = slot * Slots
    var reported = alreadyReported
    var s        = 0
    while (s < Slots) {
      val id = target.ident(base + s)
      if (id != 0L) {
        val old = target.meta(base + s)
        if ((old & mask & MaskBits) != 0) {
          val owner = (id >>> 32).toInt - 1
          if (
            owner != by.index && (write || (old & WriteBit) != 0) && !reported &&
            !(strong && (old & StrongBit) != 0 && includes(scope, by.index, owner) &&
              includes((old >> ScopeShift) & 3, owner, by.index)) &&
            !by.ordered(owner, id.toInt, target.epoch(base + s))
          ) {
            reported = true
            report(where, at, owner, target.site(base + s), old, by, thread, site, write, strong)
          }
        }
      }
      s += 1
    }
    record(target, base, by, mask, thread, site, write, strong, scope)
    reported
  }

  private def report(
      where: Located,
      at: Long,
      owner: Int,
      earlierSite: Long,
      earlier: Int,
      by: GroupRace,
      thread: Int,
      site: Long,
      write: Boolean,
      strong: Boolean
  ): Unit = {
    val (earlierFunction, earlierAt) = named(earlierSite)
    val (function, instruction)      = named(site)
    monitor.report(Race(
      kernel,
      Coordinates.origin,
      at,
      Access(
        (earlier >>> ThreadShift) & ThreadMask,
        earlierFunction,
        earlierAt,
        (earlier & WriteBit) != 0,
        (earlier & StrongBit) != 0,
        Option(places.get(owner))
      ),
      Access(thread, function, instruction, write, strong, Option(places.get(by.index))),
      Some(where.allocation)
    ))
  }

  private def record(
      target: Page,
      base: Int,
      by: GroupRace,
      mask: Int,
      thread: Int,
      site: Long,
      write: Boolean,
      strong: Boolean,
      scope: Int
  ): Unit = {
    var chosen = -1
    var empty  = -1
    var s      = 0
    while (s < Slots) {
      val id = target.ident(base + s)
      if (id == 0L) { if (empty < 0) empty = s }
      else {
        val old       = target.meta(base + s)
        val owner     = (id >>> 32).toInt - 1
        val covered   = (old & MaskBits & ~mask) == 0
        val dominated = covered &&
          (write || (old & WriteBit) == 0) &&
          (!strong || ((old & StrongBit) != 0 && scope <= ((old >> ScopeShift) & 3))) &&
          (owner == by.index || by.ordered(owner, id.toInt, target.epoch(base + s)))
        if (dominated) {
          if (chosen < 0) chosen = s else target.ident(base + s) = 0L
        }
      }
      s += 1
    }
    val slot = if (chosen >= 0) chosen else if (empty >= 0) empty else by.index & (Slots - 1)
    target.ident(base + slot) = ((by.index + 1).toLong << 32) | (by.now.toLong & 0xffffffffL)
    target.site(base + slot) = site
    target.epoch(base + slot) = by.epochNow
    target.meta(base + slot) = mask | (if (write) WriteBit else 0) | (if (strong) StrongBit else 0) |
      (scope << ScopeShift) | ((thread & ThreadMask) << ThreadShift)
  }
}
