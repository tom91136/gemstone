package net.kurobako.gemstone.vm

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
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
  private val SlotBytes        = 28L
  private val SpillBytes       = 96L
  private val PageBytes        = 256L
  private val FunctionBits     = 48
  private val SiteMask         = (1L << FunctionBits) - 1L
  private val WriteBit         = 1 << 8
  private val StrongBit        = 1 << 9
  private val ScopeShift       = 10
  private val RelaxedBit       = 1 << 12
  private val ThreadShift      = 13
  private val ThreadMask       = (1 << 19) - 1
  private val MaskBits         = 0xff
  private val KindBits         = WriteBit | StrongBit | RelaxedBit | (3 << ScopeShift)
  private[vm] val DefaultLimit = 1L << 30
  private val built            = ThreadCount()

  /** How many shadows the calling thread has built, so a run that checks nothing can show it built none whatever else
    * runs in the process.
    */
  def created: Long = built.get

  private[vm] final class Located(val allocation: Long, val offset: Long)

  /** Where a clock's bytes are counted. */
  private[vm] trait Budget {
    def take(bytes: Long): Boolean
    def give(bytes: Long): Unit
  }

  private[vm] object Unbudgeted extends Budget {
    override def take(bytes: Long): Boolean = true
    override def give(bytes: Long): Unit    = ()
  }

  private val ClockEntryBytes   = 32L
  private val ClockBytes        = 40L
  private val SyncVarShellBytes = 152L
  private val MapEntryBytes     = 72L
  private val TableBytes        = 40L

  private val SyncVarBytes   = SyncVarShellBytes + MapEntryBytes
  private val PageTableBytes = MapEntryBytes + TableBytes
  private val PageNodeBytes  = MapEntryBytes

  /** A vector clock: the latest time of each workgroup that the owner is ordered after. Each entry is counted by the
    * clock's budget. When the budget refuses an entry the clock becomes the top clock, which is ordered after every
    * time of every workgroup and holds no entries, so it can only hide a race. Joining the top clock gives the top
    * clock, so the loss of an entry spreads to everything ordered after it and never to a clock that stays exact.
    */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var", "scalafix:DisableSyntax.null"))
  private[vm] final class Clock(budget: Budget = Unbudgeted) {
    private var firstGroup                          = -1L
    private var firstTime                           = 0L
    private var times: mutable.LongMap[Long] | Null = null
    private var top                                 = false

    def saturated: Boolean = top

    def get(group: Int): Long = at(group.toLong)

    private def at(group: Long): Long =
      if (top) Long.MaxValue
      else {
        val table = times
        if (table != null) table.nn.getOrElse(group, 0L)
        else if (firstGroup == group) firstTime
        else 0L
      }

    def set(group: Int, time: Long): Unit = put(group.toLong, time)

    private def put(group: Long, time: Long): Unit = if (!top) {
      val table = times
      if (table != null) {
        if (table.nn.contains(group)) table.nn.update(group, time)
        else if (budget.take(ClockEntryBytes)) table.nn.update(group, time)
        else saturate()
      } else if (firstGroup == group) firstTime = time
      else if (firstGroup < 0L) {
        if (budget.take(ClockEntryBytes)) { firstGroup = group; firstTime = time }
        else saturate()
      } else if (budget.take(ClockEntryBytes)) {
        val made = mutable.LongMap.empty[Long]
        made.update(firstGroup, firstTime)
        made.update(group, time)
        times = made
        firstGroup = -1L
      } else saturate()
    }

    private def foreachEntry(f: (Long, Long) => Unit): Unit = {
      val table = times
      if (table != null) table.nn.foreachEntry(f)
      else if (firstGroup >= 0L) f(firstGroup, firstTime)
    }

    def join(other: Clock): Unit =
      if ((other ne this) && !top) {
        if (other.top) saturate()
        else other.foreachEntry((group, time) => if (!top && time > at(group)) put(group, time))
      }

    def copy(): Clock = { val result = Clock(budget); result.join(this); result }

    def saturate(): Unit = {
      release()
      top = true
    }

    /** Gives back every counted entry; a clock that is released holds nothing and is not used again. */
    def release(): Unit = {
      val table   = times
      val entries = if (table != null) table.nn.size.toLong else if (firstGroup >= 0L) 1L else 0L
      budget.give(entries * ClockEntryBytes)
      times = null
      firstGroup = -1L
      firstTime = 0L
    }
  }

  /** What one address published to the workgroups that reach it. A publication at cluster scope is visible only within
    * its cluster.
    */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var", "scalafix:DisableSyntax.null"))
  private[vm] final class Published(budget: Budget) {
    private val device                                  = Clock(budget)
    private var clusters: mutable.LongMap[Clock] | Null = null

    def publish(from: Clock, scope: Int, cluster: Int): Unit = synchronized {
      if (scope >= Device) device.join(from)
      if (scope >= Cluster && cluster >= 0 && !device.saturated) {
        val table = clusterTable()
        val key   = cluster.toLong
        if (table.contains(key)) table(key).join(from)
        else if (budget.take(ClockBytes)) {
          val made = Clock(budget)
          table.update(key, made)
          made.join(from)
        } else device.saturate()
      }
    }

    private def clusterTable(): mutable.LongMap[Clock] = {
      val have = clusters
      if (have != null) have.nn
      else {
        val made = mutable.LongMap.empty[Clock]
        clusters = made
        made
      }
    }

    def visibleTo(into: Clock, scope: Int, cluster: Int): Unit = synchronized {
      if (scope >= Device || device.saturated) into.join(device)
      if (scope >= Cluster && cluster >= 0) {
        val table = clusters
        if (table != null) table.nn.get(cluster.toLong).foreach(into.join(_))
      }
    }

    def saturate(): Unit = synchronized {
      device.saturate()
      val table = clusters
      if (table != null) table.nn.foreachValue(_.saturate())
    }
  }

  /** What releases at one address published, and separately the reads that the relaxed stores at it were made after. */
  private[vm] final class SyncVar(budget: Budget) {
    private val ordered = Published(budget)
    private val reads   = Published(budget)

    def publish(from: Clock, scope: Int, cluster: Int): Unit = ordered.publish(from, scope, cluster)

    def visibleTo(into: Clock, scope: Int, cluster: Int): Unit = ordered.visibleTo(into, scope, cluster)

    def publishReads(from: Clock, scope: Int, cluster: Int): Unit = reads.publish(from, scope, cluster)

    def readsVisibleTo(into: Clock, scope: Int, cluster: Int): Unit = reads.visibleTo(into, scope, cluster)

    def saturate(): Unit = { ordered.saturate(); reads.saturate() }
  }

  private[vm] val Top: SyncVar = {
    val made = SyncVar(Unbudgeted)
    made.saturate()
    made
  }

  /** An access of one workgroup to a granule that no longer fits its four slots. Accesses of equal time, epoch, kind,
    * and scope share one entry and union their bytes.
    */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private[vm] final class Spill(val owner: Int, val time: Long, val epoch: Int, var meta: Int, val site: Long)

  /** The race state of up to one page of an allocation, four recorded accesses per eight bytes. */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var", "scalafix:DisableSyntax.null"))
  private[vm] final class Page {
    var capacity                                                    = 0
    var owner                                                       = Array.emptyIntArray
    var time                                                        = Array.emptyLongArray
    var site                                                        = Array.emptyLongArray
    var meta                                                        = Array.emptyIntArray
    var epoch                                                       = Array.emptyIntArray
    var spilled: mutable.LongMap[mutable.ArrayBuffer[Spill]] | Null = null

    def spills(granule: Int): mutable.ArrayBuffer[Spill] = {
      if (spilled == null) spilled = mutable.LongMap.empty[mutable.ArrayBuffer[Spill]]
      spilled.nn.getOrElseUpdate(granule.toLong, mutable.ArrayBuffer.empty[Spill])
    }

    def resize(granules: Int): Unit = {
      owner = java.util.Arrays.copyOf(owner, granules * Slots)
      time = java.util.Arrays.copyOf(time, granules * Slots)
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
    private val clock                 = Clock(shadow.ClockBudget)
    private val readsSeen             = Clock(shadow.ClockBudget)
    private var own                   = 1L
    private var epoch                 = 0
    private var fenced: Clock | Null  = null
    private var fencedScope           = Workgroup
    private var pending: Clock | Null = null

    private var started = false

    private def begin(): Unit = if (!started) { started = true; clock.set(index, own) }

    /** The number that names `routine` in the sites of this launch's accesses. */
    def function(routine: String): Long = shadow.function(routine)

    private[GlobalRaceShadow] def ordered(group: Int, time: Long, recorded: Int): Boolean =
      recorded < epoch || time <= clock.get(group)

    private[GlobalRaceShadow] def readOrdered(group: Int, time: Long): Boolean = time <= readsSeen.get(group)

    private[GlobalRaceShadow] def now: Long = own

    private[GlobalRaceShadow] def epochNow: Int = epoch

    private[GlobalRaceShadow] def clockOf: Clock = { begin(); clock }

    private[GlobalRaceShadow] def take(all: Clock): Unit = clock.join(all)

    private def tick(): Unit = { begin(); own += 1L; clock.set(index, own) }

    /** Checks and records `thread`'s access of `bytes` bytes at the guest `address`, reporting at most one race. A
      * `strong` access is an atomic, or a load or store the ISA orders, which races with other strong accesses only
      * where a scope leaves the other workgroup out. A `relaxed` store is one the ISA cannot tell from a relaxed atomic
      * store: it races with accesses that are not atomic, and not with a strong access. `acquire` and `release` give it
      * edges at `scope`. A `deferred` load leaves taking what earlier stores published to `observe`, which the caller
      * runs once the load has read its value. An address that lies in no allocation is not tracked.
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
        release: Boolean,
        relaxed: Boolean = false,
        deferred: Boolean = false
    ): Unit = if (bytes > 0 && !shadow.isClosed) shadow.resolve(address, bytes) match {
      case null             => ()
      case located: Located =>
        begin()
        val reaches = strong && scope > Workgroup
        if (reaches && !(deferred && !write)) takePublished(address, scope, acquire, write)
        shadow.touch(this, located, thread, site, bytes, write, strong, relaxed, scope)
        if (write && relaxed && scope > Workgroup) {
          val reads = clock.copy()
          reads.join(readsSeen)
          shadow.syncFor(address).publishReads(reads, scope, cluster)
          reads.release()
          tick()
        }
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

    /** Takes what the stores to `address` published, for a strong load that `access` left to run after it read its
      * value, because a store that the load observed publishes before it writes, and a take before the read can miss
      * the publication of a store that the read then sees.
      */
    def observe(address: Long, scope: Int, acquire: Boolean): Unit =
      if (!shadow.isClosed && scope > Workgroup) {
        begin()
        takePublished(address, scope, acquire, write = false)
      }

    private def takePublished(address: Long, scope: Int, acquire: Boolean, write: Boolean): Unit = {
      val published = shadow.sync(address)
      if (acquire) published.foreach(_.visibleTo(clock, scope, cluster))
      else published.foreach(_.visibleTo(laterAcquire(), scope, cluster))
      if (!write) published.foreach(_.readsVisibleTo(readsSeen, scope, cluster))
    }

    private def laterAcquire(): Clock = pending match {
      case null        => val made = Clock(shadow.ClockBudget); pending = made; made
      case have: Clock => have
    }

    /** A fence at `scope`. A release fence lets the atomic stores after it publish what came before it, and an acquire
      * fence takes what the atomic loads before it read. Sequential fences are ordered by the order they ran in.
      */
    def fence(acquire: Boolean, release: Boolean, sequential: Boolean, scope: Int): Unit = if (scope > Workgroup) {
      begin()
      if (sequential) shadow.sequential.visibleTo(clock, scope, cluster)
      if (acquire || sequential)
        pending match {
          case null        => ()
          case seen: Clock => clock.join(seen)
        }
      if (release || sequential) {
        releaseFenced()
        fenced = clock.copy()
        fencedScope = scope
        if (sequential) shadow.sequential.publish(clock, scope, cluster)
        tick()
      }
    }

    /** This workgroup left a grid barrier that every workgroup of the launch reached. */
    def gridBarrier(): Unit = epoch += 1

    private[GlobalRaceShadow] def advance(): Unit = tick()

    private[vm] def skip(ticks: Long): Unit = { begin(); own += ticks; clock.set(index, own) }

    /** This workgroup has finished: its clocks give their bytes back, and it makes no further access. */
    def retire(): Unit = {
      clock.release()
      readsSeen.release()
      releaseFenced()
      pending match {
        case null        => ()
        case held: Clock => held.release()
      }
    }

    private def releaseFenced(): Unit = fenced match {
      case null        => ()
      case held: Clock => held.release()
    }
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
  * nothing. The pages of every launch of one monitor together hold at most a fixed number of bytes, and a launch gives
  * its bytes back when it closes; the first access beyond the limit is reported once and is not tracked. A granule that
  * more workgroups touch than it has slots keeps the latest access of each in a spill table, which the limit counts as
  * well, so an access that is not recorded in a slot is still checked.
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

  GlobalRaceShadow.built.increment()
  monitor.register(this)

  private val clusters         = AtomicReferenceArray[Integer](math.max(groups, 1))
  private val places           = AtomicReferenceArray[Coordinates](math.max(groups, 1))
  private val allocated        = ConcurrentHashMap[Long, ConcurrentHashMap[Long, Page]]()
  private val syncs            = ConcurrentHashMap[Long, SyncVar]()
  private val refused          = AtomicBoolean(false)
  private val names            = mutable.ArrayBuffer.empty[String]
  private val held             = AtomicLong(0L)
  private val peak             = AtomicLong(0L)
  private val pageCount        = AtomicInteger(0)
  private val clustered        = AtomicBoolean(false)
  private[vm] val sequential   = SyncVar(ClockBudget)
  @volatile private var closed = false

  /** How many pages and shadow bytes this launch held at most. */
  def pages: Long = pageCount.get().toLong
  def bytes: Long = peak.get()

  private[vm] def addresses: Long = syncs.size.toLong

  private[vm] def isClosed: Boolean = closed

  /** The launch is over: its pages go, and the bytes they held return to the limit its monitor shares among launches.
    */
  def close(): Unit = {
    closed = true
    allocated.clear()
    syncs.clear()
    monitor.release(held.getAndSet(0L))
  }

  /** Counts clock entries against the same limit as the pages. */
  private[vm] object ClockBudget extends Budget {
    override def take(bytes: Long): Boolean = if (closed) false else charge(bytes) || { limitReached(); false }

    override def give(bytes: Long): Unit =
      if (bytes > 0L && !closed) { val _ = held.addAndGet(-bytes); monitor.release(bytes) }
  }

  private def charge(delta: Long): Boolean =
    monitor.reserve(delta, limit) && {
      val _ = peak.accumulateAndGet(held.addAndGet(delta), (a, b) => math.max(a, b))
      true
    }

  /** The handle for workgroup number `index` of the launch, which is in cluster `cluster`, or -1 for none. */
  def group(index: Int, coordinates: Coordinates, cluster: Int): GroupRace = {
    if (cluster >= 0) clustered.set(true)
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

  private[vm] def sync(address: Long): Option[SyncVar] = {
    val found = syncs.get(address)
    if (found != null) Some(found)
    else if (refused.get()) Some(Top)
    else None
  }

  private[vm] def syncFor(address: Long): SyncVar = {
    val found = syncs.get(address)
    if (found != null) found
    else {
      val made = syncs.computeIfAbsent(
        address,
        _ => if (!closed && charge(SyncVarBytes)) SyncVar(ClockBudget) else null
      )
      if (made != null) made
      else {
        if (!closed) { refused.set(true); limitReached() }
        Top
      }
    }
  }

  private def includes(scope: Int, a: Int, b: Int): Boolean =
    scope >= Device ||
      (scope == Cluster && {
        val cluster = clusters.get(a)
        cluster != null && cluster.intValue >= 0 && cluster == clusters.get(b)
      })

  private def sameCluster(a: Int, b: Int): Boolean =
    a == b || !clustered.get() || {
      val cluster = clusters.get(a)
      cluster != null && cluster.intValue >= 0 && cluster == clusters.get(b)
    }

  private def page(allocation: Long, index: Long): Page | Null = {
    val table = allocated.computeIfAbsent(
      allocation,
      _ => if (!closed && charge(PageTableBytes)) ConcurrentHashMap[Long, Page]() else null
    )
    if (table == null) { if (!closed) limitReached(); null }
    else {
      val found = table.get(index)
      if (found != null) found
      else {
        val made = table.computeIfAbsent(index, _ => if (!closed && charge(PageNodeBytes)) Page() else null)
        if (made == null) { if (!closed) limitReached(); null }
        else made
      }
    }
  }

  private[vm] def touch(
      by: GroupRace,
      where: Located,
      thread: Int,
      site: Long,
      bytes: Int,
      write: Boolean,
      strong: Boolean,
      relaxed: Boolean,
      scope: Int
  ): Unit = {
    var at    = where.offset
    val end   = where.offset + bytes
    var found = false
    while (at < end && !closed) {
      val inside = (at & ((1 << GranuleShift) - 1)).toInt
      val count  = math.min((1 << GranuleShift) - inside, (end - at).toInt)
      val mask   = ((1 << count) - 1) << inside
      val target = page(where.allocation, at >> PageShift)
      val slot   = ((at >> GranuleShift).toInt) & (Granules - 1)
      if (target != null) target.synchronized {
        if (slot >= target.capacity && !grow(target, slot + 1)) limitReached()
        else found = granule(target, slot, by, where, at, mask, thread, site, write, strong, relaxed, scope, found)
      }
      at += count
    }
  }

  private def limitReached(): Unit =
    monitor.notice(
      s"global race shadow limit of $limit bytes reached; accesses to granules it cannot hold are not checked"
    )

  private def grow(target: Page, needed: Int): Boolean = {
    val granules = math.min(Granules, math.max(needed, math.max(16, target.capacity * 2)))
    val first    = target.capacity == 0
    val delta    = (granules - target.capacity).toLong * Slots * SlotBytes + (if (first) PageBytes else 0L)
    if (!charge(delta)) false
    else {
      if (first) pageCount.incrementAndGet()
      target.resize(granules)
      true
    }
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
      relaxed: Boolean,
      scope: Int,
      alreadyReported: Boolean
  ): Boolean = {
    val base     = slot * Slots
    var reported = alreadyReported
    var s        = 0
    while (s < Slots) {
      val owner = target.owner(base + s) - 1
      if (
        owner >= 0 && !reported &&
        clashes(
          by,
          owner,
          target.time(base + s),
          target.epoch(base + s),
          target.meta(base + s),
          mask,
          write,
          strong,
          relaxed,
          scope
        )
      ) {
        reported = true
        report(where, at, owner, target.site(base + s), target.meta(base + s), by, thread, site, write, strong)
      }
      s += 1
    }
    target.spilled match {
      case null                                               => ()
      case table: mutable.LongMap[mutable.ArrayBuffer[Spill]] =>
        table.get(slot.toLong).foreach(_.foreach { entry =>
          if (
            !reported &&
            clashes(by, entry.owner, entry.time, entry.epoch, entry.meta, mask, write, strong, relaxed, scope)
          ) {
            reported = true
            report(where, at, entry.owner, entry.site, entry.meta, by, thread, site, write, strong)
          }
        })
    }
    record(target, base, by, mask, thread, site, write, strong, relaxed, scope)
    reported
  }

  private def clashes(
      by: GroupRace,
      owner: Int,
      time: Long,
      epoch: Int,
      old: Int,
      mask: Int,
      write: Boolean,
      strong: Boolean,
      relaxed: Boolean,
      scope: Int
  ): Boolean =
    owner != by.index &&
      (old & mask & MaskBits) != 0 &&
      (write || (old & WriteBit) != 0) &&
      !((strong || relaxed) &&
        (old & (StrongBit | RelaxedBit)) != 0 &&
        (strong || (old & StrongBit) != 0) &&
        includes(scope, by.index, owner) &&
        includes((old >> ScopeShift) & 3, owner, by.index)) &&
      !by.ordered(owner, time, epoch) &&
      !((old & WriteBit) == 0 && by.readOrdered(owner, time))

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

  private def spill(target: Page, granule: Int, at: Int): Unit = {
    val owner = target.owner(at) - 1
    val meta  = target.meta(at)
    val kept  = target.spills(granule)
    kept.find(entry =>
      entry.owner == owner && (entry.meta & KindBits) == (meta & KindBits) && entry.time == target.time(at) &&
        entry.epoch == target.epoch(at)
    ) match {
      case Some(entry) => entry.meta |= meta & MaskBits
      case None        =>
        if (charge(SpillBytes)) kept += Spill(owner, target.time(at), target.epoch(at), meta, target.site(at))
        else limitReached()
    }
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
      relaxed: Boolean,
      scope: Int
  ): Unit = {
    var chosen = -1
    var empty  = -1
    var s      = 0
    while (s < Slots) {
      val owner = target.owner(base + s) - 1
      if (owner < 0) { if (empty < 0) empty = s }
      else {
        val old       = target.meta(base + s)
        val covered   = (old & MaskBits & ~mask) == 0
        val dominated = covered &&
          (write || (old & WriteBit) == 0) &&
          (!relaxed || (old & RelaxedBit) != 0) &&
          (!strong || ((old & StrongBit) != 0 && scope <= ((old >> ScopeShift) & 3) && sameCluster(owner, by.index))) &&
          (owner == by.index || by.ordered(owner, target.time(base + s), target.epoch(base + s)))
        if (dominated) {
          if (chosen < 0) chosen = s else target.owner(base + s) = 0
        }
      }
      s += 1
    }
    val slot =
      if (chosen >= 0) chosen
      else if (empty >= 0) empty
      else {
        val victim = by.index & (Slots - 1)
        spill(target, base / Slots, base + victim)
        victim
      }
    target.owner(base + slot) = by.index + 1
    target.time(base + slot) = by.now
    target.site(base + slot) = site
    target.epoch(base + slot) = by.epochNow
    target.meta(base + slot) = mask | (if (write) WriteBit else 0) | (if (strong) StrongBit else 0) |
      (if (relaxed) RelaxedBit else 0) | (scope << ScopeShift) | ((thread & ThreadMask) << ThreadShift)
  }
}
