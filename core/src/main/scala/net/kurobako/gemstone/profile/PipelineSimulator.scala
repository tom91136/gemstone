package net.kurobako.gemstone.profile

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.flow.Liveness
import scala.annotation.tailrec
import scala.collection.mutable

object PipelineSimulator {
  enum Stall derives CanEqual {
    case Dependency, PipeBusy, IssueSlot, Scheduled
  }

  /** What an op asks of the memory system per issue: global sectors, shared wavefronts, warp load instructions and the
    * lanes of a vector memory or LDS access.
    */
  case class Traffic(sectors: Double = 0.0, wavefronts: Double = 0.0, loads: Double = 0.0, lanes: Int = 0)

  object Traffic {
    val none: Traffic = Traffic()
  }

  /** The bytes an op occupies, `end` exclusive. */
  case class Extent(start: Long, end: Long)

  /** Which side of a partition's issue slot an instruction takes: a scalar instruction and a shared read take one each,
    * so two waves can issue them together.
    */
  enum Port derives CanEqual {
    case Scalar, SharedRead, Both
  }

  case class Op(
      pipe: Option[Pipe],
      lanes: Int,
      reads: Vec[String],
      writes: Vec[String],
      latency: Architecture.Sourced[Int],
      issue: Int,
      stall: Option[Architecture.Sourced[Int]] = None,
      traffic: Traffic = Traffic.none,
      backEdge: Boolean = false,
      rate: Option[Architecture.Sourced[Double]] = None,
      span: Option[Extent] = None,
      units: Map[String, Int] = Map.empty,
      barrier: Option[Architecture.Sourced[Int]] = None,
      wide: Option[Architecture.Sourced[Int]] = None,
      writeBarrier: Option[Int] = None,
      readBarrier: Option[Int] = None,
      waitMask: Int = 0,
      port: Port = Port.Both
  ) {
    lazy val readUnits: Vec[String]  = reads.flatMap(name => Liveness.units(name, units.getOrElse(name, 1)))
    lazy val writeUnits: Vec[String] = writes.flatMap(name => Liveness.units(name, units.getOrElse(name, 1)))
  }

  object Stream {
    private case class Repeat(body: Vec[Op]) extends Stream {
      def op(position: Long): Option[Op] = Some(body((position % body.size).toInt))
      def ops: Vec[Op]                   = body
      def period: Option[Int]            = Some(body.size)
      def overlapped: Stream             = this
    }

    private case class Once(ops: Vec[Op]) extends Stream {
      def op(position: Long): Option[Op] = Option.when(position < ops.size)(ops(position.toInt))
      def period: Option[Int]            = None
      def overlapped: Stream             = Repeat(ops)
    }

    def repeat(body: Vec[Op]): Stream = Repeat(body)

    def once(ops: Vec[Op]): Stream = Once(ops)
  }

  trait Stream {
    def op(position: Long): Option[Op]
    def ops: Vec[Op]
    def period: Option[Int]

    /** The stream of successive waves through one slot: each wave runs the stream once and a new one follows. */
    def overlapped: Stream
  }

  case class Entry(
      warp: Int,
      iteration: Long,
      index: Int,
      dispatch: Long,
      issue: Long,
      retire: Long,
      stalls: Map[Stall, Long]
  )

  case class Block(
      entries: Vec[Entry],
      cyclesPerIteration: Double,
      binding: ProfileReport.Binding,
      pressure: Vec[(ProfileReport.Binding, Double)],
      source: Architecture.Source,
      steady: Boolean,
      noise: Double,
      starved: Int = 0
  )

  object Placement {
    def even(subgroups: Int, partitions: Int): Placement =
      Placement(
        Vec.tabulate(partitions)(partition =>
          subgroups / partitions + (if (partition < subgroups % partitions) 1 else 0)
        )
      )
  }

  /** Resident warps on each partition, in partition order. */
  case class Placement(warpsPerPartition: Vec[Int])

  @tailrec
  private def settled(indices: Array[Int], times: Array[Long], t: Long, at: Int = 0): Boolean =
    if (at == indices.length) true
    else if (times(indices(at)) > t) false
    else settled(indices, times, t, at + 1)

  @tailrec
  private def cleared(mask: Int, scoreboards: Array[Long], t: Long, bit: Int = 0): Boolean =
    if (bit == Scoreboards) true
    else if ((mask & (1 << bit)) != 0 && scoreboards(bit) > t) false
    else cleared(mask, scoreboards, t, bit + 1)

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private class Pending(hashes: Array[Long]) {
    private var ids   = Array.ofDim[Int](16)
    private var times = Array.ofDim[Long](16)
    private var size  = 0

    def add(id: Int, time: Long): Unit = {
      if (size == ids.length) {
        ids = java.util.Arrays.copyOf(ids, size * 2)
        times = java.util.Arrays.copyOf(times, size * 2)
      }
      ids(size) = id
      times(size) = time
      size += 1
    }

    def rebuild(values: Array[Long], now: Long): Unit = {
      size = 0
      values.indices.foreach(id => if (values(id) > now) add(id, values(id)))
    }

    def hash(values: Array[Long], now: Long): Long = {
      var sum  = 0L
      var read = 0
      var keep = 0
      while (read < size) {
        val id   = ids(read)
        val time = times(read)
        if (time > now && values(id) == time) {
          sum += (hashes(id) * 0x9e3779b97f4a7c15L) ^ ((time - now) * 0xc2b2ae3d27d4eb4fL)
          ids(keep) = id
          times(keep) = time
          keep += 1
        }
        read += 1
      }
      size = keep
      sum
    }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def stallMap(counts: Array[Long]): Map[Stall, Long] = {
    var out   = Map.empty[Stall, Long]
    var index = 0
    while (index < counts.length) {
      if (counts(index) > 0L) out = out.updated(Stall.fromOrdinal(index), counts(index))
      index += 1
    }
    out
  }

  private def mixKey(key: Long, value: Long): Long =
    java.lang.Long.rotateLeft((key ^ value) * 0xbf58476d1ce4e5b9L, 31)

  private def deadlineHash(name: Long, deadline: Long, t: Long): Long =
    (name * 0x9e3779b97f4a7c15L) ^ ((deadline - t) * 0xc2b2ae3d27d4eb4fL)

  private def sameSlots(a: Array[Long], now: Long, b: Array[Long], other: Long): Boolean =
    a.indices.forall(slot => math.max(0L, a(slot) - now) == math.max(0L, b(slot) - other))

  private def sameActive(a: Array[Long], now: Long, b: Array[Long], other: Long): Boolean =
    a.indices.forall { unit =>
      val live = a(unit) > now
      live == (b(unit) > other) && (!live || a(unit) - now == b(unit) - other)
    }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private class Warp(units: Int, hashes: Array[Long]) {
    var position: Long                                         = 0L
    var dispatch: Long                                         = 0L
    var next: Long                                             = 0L
    var done: Boolean                                          = false
    val stallCounts: Array[Long]                               = Array.fill(Stall.values.length)(0L)
    val ready: Array[Long]                                     = Array.fill(units)(0L)
    val readyPending: Pending                                  = Pending(hashes)
    val restarts: mutable.HashMap[ProfileReport.Binding, Long] = mutable.HashMap.empty
    var scalarFrom: Long                                       = 0L
    var vectorFrom: Long                                       = 0L
    var wideUntil: Long                                        = 0L
    val condition: Array[Long]                                 = Array.fill(units)(0L)
    val conditionPending: Pending                              = Pending(hashes)
    val scoreboards: Array[Long]                               = Array.fill(Scoreboards)(0L)
  }

  private case class Window(
      length: Long,
      passes: Double,
      busy: Map[ProfileReport.Binding, Long],
      issued: Long,
      from: Long,
      starved: Int = 0
  )

  private case class Claim(resource: ProfileReport.Binding, cycles: Long, sources: Vec[Architecture.Source])

  private case class Units(reads: Array[Int], writes: Array[Int])

  /** Which ops an attempt may serve: those that need no queued pipe, those waiting on one, or either. */
  private enum Phase derives CanEqual {
    case Free, Queued, Any
  }

  private val Barrier = "barrier"

  // stalls leave small bubbles in a resource that still bounds the block
  private val Saturated = 0.9

  private val Scoreboards = 6
  private val Resources   = Pipe.values.length + 5

  private def ordinal(resource: ProfileReport.Binding): Int = resource match {
    case ProfileReport.Binding.Issue            => 0
    case ProfileReport.Binding.Arithmetic(pipe) => 1 + pipe.ordinal
    case ProfileReport.Binding.LoadStore        => Pipe.values.length + 1
    case ProfileReport.Binding.Shared           => Pipe.values.length + 2
    case ProfileReport.Binding.Loads            => Pipe.values.length + 3
    case ProfileReport.Binding.Path             => Pipe.values.length + 4
  }

  private case class Residency(count: Int, active: Int, scheduled: Architecture.IssueOrder, total: Int, block: Int)

  private def residency(architecture: Architecture, occupancy: Option[Occupancy], placement: Option[Placement]) = {
    val partitions = architecture.limits.partitions.value
    val resident   = placement.getOrElse(Placement.even(occupancy.fold(1)(_.subgroups), partitions)).warpsPerPartition
    val active     = resident.count(_ > 0)
    val order      = architecture.issueOrder.map(_.value).getOrElse(Architecture.IssueOrder.RoundRobin)
    Residency(
      resident.maxOption.getOrElse(1),
      active,
      order,
      resident.sum,
      occupancy.fold(1)(o => math.max(1, (o.subgroups + o.workgroups - 1) / math.max(1, o.workgroups)))
    )
  }

  /** Cycles of one settle before it gives up: a stream whose state has not repeated by then has no steady state to
    * report, and its marks would grow without bound. A rate that `RateTolerance` accepts is reported instead for a
    * schedule that starves waves.
    */
  val SettleLimit: Long = 1200000L

  private val RateTolerance = 0.01

  /** The cycles per iteration of a stream that waves run once. Waves in lockstep through one pipe finish in an order
    * that one more instruction can change, so with several of them the cost is the steady state of waves that follow
    * one another, which depends only on what the pipes and the dependencies allow. The entries stay those of one pass.
    */
  def simulate(
      architecture: Architecture,
      occupancy: Option[Occupancy],
      stream: Stream,
      placement: Option[Placement] = None,
      limit: Long = SettleLimit
  ): Block = {
    val waves   = residency(architecture, occupancy, placement)
    val block   = pass(architecture, waves, stream, limit)
    val overlap = stream.period.isEmpty && waves.count > 1 &&
      (waves.active > 1 || waves.scheduled == Architecture.IssueOrder.RoundRobin)
    if (!overlap) block
    else {
      val turns  = waves.copy(scheduled = Architecture.IssueOrder.RoundRobin)
      val steady = pass(architecture, turns, stream.overlapped, limit)
      block.copy(
        cyclesPerIteration = steady.cyclesPerIteration,
        binding = steady.binding,
        pressure = steady.pressure,
        source = steady.source,
        noise = steady.noise
      )
    }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def pass(
      architecture: Architecture,
      waves: Residency,
      stream: Stream,
      limit: Long
  ): Block = {
    val rates      = architecture.throughput
    val partitions = architecture.limits.partitions.value
    val count      = waves.count
    val active     = waves.active
    val scheduled  = waves.scheduled
    val slots      = math.max(1, (rates.issues.value / partitions).toInt)
    val names      = (stream.ops.flatMap(op => op.readUnits ++ op.writeUnits) :+ Barrier).distinct
    val ids        = names.zipWithIndex.toMap
    val hashes     = names.map(_.hashCode.toLong).toArray
    val barrierId  = ids(Barrier)
    val unitsOf    = new java.util.IdentityHashMap[Op, Units]()
    stream.ops.foreach(op => unitsOf.put(op, Units(op.readUnits.map(ids).toArray, op.writeUnits.map(ids).toArray)))
    val warps       = Vec.fill(count)(Warp(names.size, hashes))
    val busyUntil   = Array.fill(Resources)(0L)
    val queued      = Array.fill(Resources)(Vec.empty[Long])
    val busyCycles  = mutable.Map.empty[ProfileReport.Binding, Long]
    val timeline    = mutable.ArrayBuffer.empty[Entry]
    val sources     = mutable.Set(rates.issues.source, architecture.limits.partitions.source)
    val spans       = stream.period.fold(Vec.empty[Extent])(p => Vec.tabulate(p)(stream.op(_).flatMap(_.span)).flatten)
    var issuedSlots = 0L
    var scalarSide  = 0
    var sharedSide  = 0
    val skew        = architecture.barrierSkew.fold(0L)(_.value.toLong)

    def claim(
        resource: ProfileReport.Binding,
        demand: Double,
        rate: Architecture.Sourced[Double],
        sharers: Int,
        also: Vec[Architecture.Source]
    ): Option[Claim] =
      Option.when(demand > 0.0 && rate.value > 0.0)(
        Claim(resource, math.ceil(demand * sharers / rate.value).toLong, rate.source +: also)
      )

    val claimCache = new java.util.IdentityHashMap[Op, Vec[Claim]]()

    def passed(claim: Claim, lanes: Int): Claim = {
      val passes = architecture.addressPasses(lanes)
      if (passes <= claim.cycles) claim
      else Claim(claim.resource, passes.toLong, claim.sources ++ architecture.addressLanes.map(_.source))
    }

    def claims(op: Op): Vec[Claim] = Option(claimCache.get(op)).getOrElse {
      val found = Vec(
        op.pipe.flatMap { pipe =>
          val shared = architecture.sharedPipes.get(pipe)
          claim(
            ProfileReport.Binding.Arithmetic(pipe),
            op.lanes.toDouble,
            op.rate.getOrElse(rates.rate(pipe)),
            if (shared.isDefined) active else partitions,
            Vec.from(shared)
          )
        },
        claim(
          ProfileReport.Binding.LoadStore,
          op.traffic.sectors,
          rates.loadStore,
          active,
          Vec(ProfileReport.sectorSourceOf(architecture))
        ).map(passed(_, op.traffic.lanes)),
        claim(
          ProfileReport.Binding.Shared,
          op.traffic.wavefronts,
          rates.shared,
          active,
          Vec(ProfileReport.conflictSourceOf(architecture))
        ).map(passed(_, op.traffic.lanes)),
        rates.loads.flatMap(claim(ProfileReport.Binding.Loads, op.traffic.loads, _, active, Vec.empty)),
        op.barrier.map(sync =>
          architecture.barrierBlock.fold(Claim(ProfileReport.Binding.Shared, sync.value.toLong, Vec(sync.source))) {
            unit =>
              val perWarp = math.max(unit.value.toDouble / waves.block, skew.toDouble)
              Claim(ProfileReport.Binding.Shared, math.ceil(perWarp * active).toLong, Vec(unit.source))
          }
        )
      ).flatten
      claimCache.put(op, found)
      found
    }

    val baseIssue =
      architecture.waveIssueCycles.filter(_.value > 1.0).fold(1L)(cycles => math.ceil(cycles.value).toLong)
    def issueCycles(op: Op): Long = op.pipe.flatMap { pipe =>
      claims(op).collectFirst {
        case demand if demand.resource == ProfileReport.Binding.Arithmetic(pipe) => demand.cycles
      }
    }.fold(baseIssue)(math.max(baseIssue, _))
    val instructions = stream.period.fold(Vec.empty[(Long, Long, Long)]) { period =>
      val found = Vec.tabulate(period)(index => stream.op(index.toLong)).flatMap(_.flatMap { op =>
        op.span.map(span => (span.start, span.end, issueCycles(op)))
      })
      if (found.size == period) found else Vec.empty[(Long, Long, Long)]
    }
    val redirect =
      if (spans.isEmpty) architecture.branchRedirect
      else
        architecture.backEdgeRedirect(
          spans.map(_.start).min,
          Option.when(stream.period.contains(spans.size))(spans.map(_.end).max),
          instructions
        )

    def depth(resource: ProfileReport.Binding): Int = resource match {
      case ProfileReport.Binding.Arithmetic(pipe) => architecture.pipeQueue.get(pipe).fold(0)(_.value)
      case _                                      => 0
    }

    def accepts(demand: Claim, t: Long): Boolean = {
      val slot = ordinal(demand.resource)
      busyUntil(slot) <= t || queued(slot).count(_ > t) < depth(demand.resource)
    }

    val fair   = scheduled == Architecture.IssueOrder.OldestFirst && active > 1
    val served = Array.fill(count)(false)

    val noClaims = Vec.empty[Claim]

    def attempt(index: Int, t: Long, phase: Phase): Boolean = {
      val warp = warps(index)
      if (!warp.done) {
        stream.op(warp.position) match {
          case None =>
            warp.done = true
            false
          case Some(op) =>
            val cost    = math.min(op.issue, slots)
            val scalar  = if (op.port == Port.SharedRead) 0 else cost
            val shared  = if (op.port == Port.Scalar) 0 else cost
            val barrier = op.barrier.filter(_ => architecture.barrierBlock.isDefined)
              .map(sync => sync.value.toLong + skew * (waves.block - 1L))
            val held = warp.next > t || (if (op.pipe.isDefined) warp.vectorFrom else warp.scalarFrom) > t ||
              (op.backEdge && warp.wideUntil > t) || (barrier.isDefined && warp.ready(barrierId) > t)
            val gated  = architecture.conditionLatency.filter(_ => op.backEdge)
            val unit   = unitsOf.get(op)
            val reads  = unit.reads
            val writes = unit.writes
            val scores = cleared(op.waitMask, warp.scoreboards, t)
            val ready  = settled(reads, warp.ready, t) &&
              (gated.isEmpty || settled(reads, warp.condition, t)) && scores
            val demands = if (held || !ready) noClaims else claims(op)
            val waits   = demands.exists(demand => depth(demand.resource) > 0)
            val serves  = phase match {
              case Phase.Free   => !waits
              case Phase.Queued => waits
              case Phase.Any    => true
            }
            val free = demands.forall(accepts(_, t))
            if (serves && !held && ready && free && scalarSide + scalar <= slots && sharedSide + shared <= slots) {
              val starts =
                demands.map(demand => demand.resource -> math.max(t, busyUntil(ordinal(demand.resource))))
              val begin = op.pipe.flatMap(pipe =>
                starts.collectFirst {
                  case (ProfileReport.Binding.Arithmetic(`pipe`), start) => start
                }
              ).getOrElse(t)
              val vectorCycles = architecture.vectorIssueHold.filter(_.value).flatMap { _ =>
                op.pipe.flatMap { pipe =>
                  demands.collectFirst {
                    case demand if demand.resource == ProfileReport.Binding.Arithmetic(pipe) => demand.cycles
                  }
                }
              }
              val extended = barrier.zip(op.barrier).fold(0L)((block, sync) => block - sync.value)
              val latency  =
                vectorCycles.fold(op.latency.value.toLong)(cycles => math.min(op.latency.value.toLong, cycles))
              val (iteration, opIndex) = stream.period match {
                case Some(p) => (warp.position / p, (warp.position % p).toInt)
                case None    => (0L, warp.position.toInt)
              }
              demands.zip(starts).foreach { case (demand, (_, begins)) =>
                val slot = ordinal(demand.resource)
                busyUntil(slot) = begins + demand.cycles
                if (depth(demand.resource) > 0)
                  queued(slot) = queued(slot).filter(_ > t) :+ begins
                busyCycles(demand.resource) = busyCycles.getOrElse(demand.resource, 0L) + demand.cycles
                sources ++= demand.sources
              }
              writes.foreach { r =>
                val until = math.max(warp.ready(r), begin + latency + extended)
                if (warp.ready(r) != until) {
                  warp.ready(r) = until
                  warp.readyPending.add(r, until)
                }
              }
              op.writeBarrier.foreach(bit => warp.scoreboards(bit) = math.max(warp.scoreboards(bit), begin + latency))
              op.readBarrier.foreach(bit => warp.scoreboards(bit) = math.max(warp.scoreboards(bit), t + 1))
              architecture.conditionLatency.foreach(condition =>
                writes.foreach { r =>
                  val until = t + condition.value
                  if (warp.condition(r) != until) {
                    warp.condition(r) = until
                    warp.conditionPending.add(r, until)
                  }
                }
              )
              gated.foreach(condition => sources += condition.source)
              op.pipe.foreach { pipe =>
                val after = architecture.scalarAfter.get(pipe)
                after.foreach(a => sources += a.source)
                warp.scalarFrom = t + after.fold(0L)(_.value.toLong)
                val queue = architecture.pipeQueue.get(pipe)
                queue.foreach(q => sources += q.source)
                val cycles = demands.collectFirst {
                  case demand if demand.resource == ProfileReport.Binding.Arithmetic(pipe) => demand.cycles
                }
                warp.vectorFrom = t + queue.flatMap(_ => cycles).fold(1L)(c => math.max(1L, c - 1L))
              }
              sources += op.latency.source
              op.stall.foreach(stall => sources += stall.source)
              val taken = redirect.filter(_ => op.backEdge)
              taken.foreach(redirect => sources += redirect.source)
              val restarted = op.pipe.filter(pipe => architecture.pipeRestart.contains(pipe) && op.rate.isEmpty)
              restarted.foreach { pipe =>
                val binding = ProfileReport.Binding.Arithmetic(pipe)
                if (!warp.restarts.contains(binding))
                  warp.restarts(binding) = begin + latency
              }
              timeline +=
                Entry(index, iteration, opIndex, warp.dispatch, t, begin + latency, stallMap(warp.stallCounts))
              op.wide.foreach { wide =>
                val later = op.barrier.fold(0L)(_ => skew * math.max(0L, waves.total.toLong - 1L))
                warp.wideUntil = math.max(warp.wideUntil, t + barrier.getOrElse(wide.value.toLong + later))
              }
              barrier.foreach { cycles =>
                warp.ready(barrierId) = t + cycles
                warp.readyPending.add(barrierId, t + cycles)
                sources ++= architecture.barrierSkew.map(_.source) ++ op.barrier.map(_.source)
              }
              warp.position += 1
              val issue = architecture.waveIssueCycles.filter(_.value > 1.0)
              val hold  = math.max(
                math.max(
                  math.max(1L, op.stall.fold(1L)(_.value.toLong)),
                  issue.fold(1L)(cycles => math.ceil(cycles.value).toLong)
                ),
                vectorCycles.getOrElse(1L)
              )
              issue.foreach(cycles => sources += cycles.source)
              architecture.vectorIssueHold.filter(_ => vectorCycles.isDefined).foreach(value => sources += value.source)
              warp.next = t + taken.fold(hold)(_.value.toLong)
              if (op.backEdge) {
                if (count == 1)
                  warp.restarts.foreachEntry { (binding, gate) =>
                    val restart = binding match {
                      case ProfileReport.Binding.Arithmetic(pipe) => architecture.pipeRestart.get(pipe)
                      case _                                      => None
                    }
                    restart.foreach { cycles =>
                      val drain = math.ceil(cycles.value / math.max(1, active).toDouble).toLong
                      val slot  = ordinal(binding)
                      busyUntil(slot) = busyUntil(slot).max(gate) + drain
                      sources += cycles.source
                    }
                  }
                warp.restarts.clear()
              }
              warp.dispatch = t + 1
              java.util.Arrays.fill(warp.stallCounts, 0L)
              scalarSide += scalar
              sharedSide += shared
              if (op.port != Port.Both) sources ++= architecture.sharedReadBesideScalar.map(_.source)
              true
            } else {
              val reason =
                if (held) Stall.Scheduled
                else if (!ready) Stall.Dependency
                else if (!free) Stall.PipeBusy
                else Stall.IssueSlot
              warp.stallCounts(reason.ordinal) += 1L
              false
            }
        }
      } else false
    }

    def cycle(t: Long, start: Int): Int = {
      scalarSide = 0
      sharedSide = 0
      var next = start
      var at   = 0
      while (at < count) {
        served(at) = false
        at += 1
      }
      if (fair) {
        at = 0
        while (at < count && (scalarSide < slots || sharedSide < slots)) {
          val index = (start + at) % count
          if (attempt(index, t, Phase.Free)) {
            next = (index + 1) % count
            served(index) = true
          }
          at += 1
        }
        at = 0
        while (at < count) {
          if (!served(at)) attempt(at, t, Phase.Queued)
          at += 1
        }
      } else {
        at = 0
        val anchor = if (scheduled == Architecture.IssueOrder.OldestFirst) 0 else next
        while (at < count) {
          val index = (anchor + at) % count
          if (attempt(index, t, Phase.Any)) next = (index + 1) % count
          at += 1
        }
      }
      issuedSlots += math.max(scalarSide, sharedSide)
      next
    }

    def activeAhead[K](times: scala.collection.Map[K, Long], now: Long): Map[K, Long] =
      times.view.collect { case (key, time) if time > now => key -> (time - now) }.toMap

    def activeQueued(times: Vec[Long], now: Long): Vec[Long] = times.filter(_ > now).map(_ - now)

    def stateKey(t: Long, start: Int, period: Long): Long = {
      def deadlineSum[K](map: mutable.HashMap[K, Long]): Long = {
        var sum = 0L
        map.foreachEntry((name, deadline) => if (deadline > t) sum += deadlineHash(name.hashCode.toLong, deadline, t))
        sum
      }
      def slotSum(times: Array[Long]): Long = {
        var sum  = 0L
        var slot = 0
        while (slot < times.length) {
          val deadline = times(slot)
          if (deadline > t) sum += deadlineHash(slot.toLong, deadline, t)
          slot += 1
        }
        sum
      }
      def queueSum: Long = {
        var sum  = 0L
        var slot = 0
        while (slot < queued.length) {
          val times = queued(slot)
          var at    = 0
          while (at < times.size) {
            val deadline = times(at)
            if (deadline > t) sum += deadlineHash(slot.toLong + at, deadline, t)
            at += 1
          }
          slot += 1
        }
        sum
      }
      var key   = mixKey(0x9e3779b97f4a7c15L, start.toLong)
      var index = 0
      while (index < warps.size) {
        val warp = warps(index)
        key = mixKey(key, warp.position % period)
        key = mixKey(key, math.max(0L, warp.next - t))
        key = mixKey(key, math.max(0L, warp.scalarFrom - t))
        key = mixKey(key, math.max(0L, warp.vectorFrom - t))
        key = mixKey(key, math.max(0L, warp.wideUntil - t))
        key = mixKey(key, warp.readyPending.hash(warp.ready, t))
        key = mixKey(key, warp.conditionPending.hash(warp.condition, t))
        key = mixKey(key, slotSum(warp.scoreboards))
        key = mixKey(key, deadlineSum(warp.restarts))
        index += 1
      }
      key = mixKey(key, slotSum(busyUntil))
      mixKey(key, queueSum)
    }

    final case class WarpState(
        position: Long,
        dispatch: Long,
        next: Long,
        done: Boolean,
        stalls: Array[Long],
        scalarFrom: Long,
        vectorFrom: Long,
        wideUntil: Long,
        ready: Array[Long],
        condition: Array[Long],
        scoreboards: Array[Long],
        restarts: Map[ProfileReport.Binding, Long]
    )

    final case class Machine(
        time: Long,
        start: Int,
        warps: Vec[WarpState],
        busyUntil: Array[Long],
        queued: Array[Vec[Long]],
        busyCycles: Map[ProfileReport.Binding, Long],
        issued: Long
    )

    def machine(time: Long, at: Int): Machine =
      Machine(
        time,
        at,
        warps.map(warp =>
          WarpState(
            warp.position,
            warp.dispatch,
            warp.next,
            warp.done,
            warp.stallCounts.clone(),
            warp.scalarFrom,
            warp.vectorFrom,
            warp.wideUntil,
            warp.ready.clone(),
            warp.condition.clone(),
            warp.scoreboards.clone(),
            warp.restarts.toMap
          )
        ),
        busyUntil.clone(),
        queued.clone(),
        busyCycles.toMap,
        issuedSlots
      )

    def restoreMachine(saved: Machine): Unit = {
      warps.zip(saved.warps).foreach { (warp, before) =>
        warp.position = before.position
        warp.dispatch = before.dispatch
        warp.next = before.next
        warp.done = before.done
        System.arraycopy(before.stalls, 0, warp.stallCounts, 0, before.stalls.length)
        warp.scalarFrom = before.scalarFrom
        warp.vectorFrom = before.vectorFrom
        warp.wideUntil = before.wideUntil
        System.arraycopy(before.ready, 0, warp.ready, 0, before.ready.length)
        System.arraycopy(before.condition, 0, warp.condition, 0, before.condition.length)
        System.arraycopy(before.scoreboards, 0, warp.scoreboards, 0, before.scoreboards.length)
        warp.restarts.clear()
        warp.restarts ++= before.restarts
      }
      warps.foreach { warp =>
        warp.readyPending.rebuild(warp.ready, saved.time)
        warp.conditionPending.rebuild(warp.condition, saved.time)
      }
      System.arraycopy(saved.busyUntil, 0, busyUntil, 0, busyUntil.length)
      System.arraycopy(saved.queued, 0, queued, 0, queued.length)
      busyCycles.clear()
      busyCycles ++= saved.busyCycles
      issuedSlots = saved.issued
    }

    def resume(from: Machine, until: Long): Machine = {
      restoreMachine(from)
      var t     = from.time
      var start = from.start
      while (t < until) {
        val next = cycle(t, start)
        t += 1
        start = if (scheduled == Architecture.IssueOrder.OldestFirst && !fair) 0 else next
      }
      machine(t, start)
    }

    def matches(mark: Machine, t: Long, start: Int, period: Long): Boolean =
      mark.start == start && warps.zip(mark.warps).forall { (warp, before) =>
        warp.position % period == before.position % period &&
        math.max(0L, warp.next - t) == math.max(0L, before.next - mark.time) &&
        math.max(0L, warp.scalarFrom - t) == math.max(0L, before.scalarFrom - mark.time) &&
        math.max(0L, warp.vectorFrom - t) == math.max(0L, before.vectorFrom - mark.time) &&
        math.max(0L, warp.wideUntil - t) == math.max(0L, before.wideUntil - mark.time) &&
        sameActive(warp.ready, t, before.ready, mark.time) &&
        sameActive(warp.condition, t, before.condition, mark.time) &&
        sameSlots(warp.scoreboards, t, before.scoreboards, mark.time) &&
        activeAhead(warp.restarts, t) == activeAhead(before.restarts, mark.time)
      } &&
        sameSlots(busyUntil, t, mark.busyUntil, mark.time) &&
        queued.indices.forall(slot => activeQueued(queued(slot), t) == activeQueued(mark.queued(slot), mark.time))

    def windowOf(mark: Machine, t: Long, period: Long): Window =
      Window(
        length = t - mark.time,
        passes = warps.zip(mark.warps).map((warp, before) => warp.position - before.position).sum / period.toDouble,
        busy =
          busyCycles.toMap.map((resource, cycles) => resource -> (cycles - mark.busyCycles.getOrElse(resource, 0L))),
        issued = issuedSlots - mark.issued,
        from = mark.time
      )

    val Checkpoint = 8192L

    /** Oldest-first can starve waves, so that no state repeats while the total rate holds. The rate of the second half
      * of such a run is its cost.
      */
    def rateOf(checkpoints: Vec[Machine], t: Long, period: Long): Option[Window] = {
      val half     = checkpoints.filter(_.time >= t / 2)
      val quarter  = half.size / 4
      val position = (mark: Machine) => mark.warps.map(_.position).sum.toDouble
      Option.when(scheduled == Architecture.IssueOrder.OldestFirst && quarter > 0) {
        val end   = machine(t, 0)
        val marks = Vec.tabulate(4)(k => half(k * quarter)) :+ end
        val rates = marks.zip(marks.tail).map((from, to) => (position(to) - position(from)) / (to.time - from.time))
        val total = (position(end) - position(marks.head)) / (end.time - marks.head.time)
        val idle  = warps.zip(marks.head.warps).count((warp, before) => warp.position == before.position)
        Option.when(idle > 0 && rates.forall(rate => math.abs(rate - total) <= RateTolerance * total))(
          windowOf(marks.head, t, period).copy(starved = idle)
        )
      }.flatten
    }

    /** Whether any warp or resource still has a deadline after `t` that could release an issue. */
    def pending(t: Long): Boolean =
      warps.exists { warp =>
        warp.next > t || warp.vectorFrom > t || warp.scalarFrom > t || warp.wideUntil > t ||
        warp.ready.exists(_ > t) || warp.condition.exists(_ > t) ||
        warp.scoreboards.exists(_ > t) || warp.restarts.values.exists(_ > t)
      } || busyUntil.exists(_ > t) || queued.exists(_.exists(_ > t))

    def settle(t0: Long, start0: Int): Window = stream.period match {
      case None =>
        var t      = t0
        var start  = start0
        var issued = issuedSlots
        var stuck  = false
        while (!warps.forall(_.done) && !stuck) {
          val next = cycle(t, start)
          stuck = !warps.forall(_.done) && issuedSlots == issued && !pending(t)
          issued = issuedSlots
          t += 1
          start = if (scheduled == Architecture.IssueOrder.OldestFirst && !fair) 0 else next
        }
        if (stuck) Window(0L, 0.0, Map.empty, 0L, -1L)
        else
          Window(
            length = (timeline.map(_.retire) ++ busyUntil).maxOption.getOrElse(0L),
            passes = count.toDouble,
            busy = busyCycles.toMap,
            issued = issuedSlots,
            from = -1L
          )
      case Some(p) =>
        val marks                 = mutable.LongMap.empty[Long]
        val exact                 = mutable.LongMap.empty[List[Machine]]
        val checkpoints           = mutable.ArrayBuffer.empty[Machine]
        var t                     = t0
        var start                 = start0
        var found: Option[Window] = None
        var nextCheckpoint        = t
        while (found.isEmpty && t <= limit) {
          if (t == nextCheckpoint) {
            checkpoints += machine(t, start)
            nextCheckpoint += Checkpoint
          }
          val key = stateKey(t, start, p)
          marks.getOrElseUpdate(key, t) match {
            case mark if mark == t => ()
            case mark              =>
              val chain = exact.getOrElse(key, List.empty[Machine])
              chain.find(before => matches(before, t, start, p)) match {
                case Some(before)                         => found = Some(windowOf(before, t, p))
                case None if chain.exists(_.time == mark) => ()
                case None                                 =>
                  val current  = machine(t, start)
                  val issuedTo = timeline.size
                  val seen     = sources.toSet
                  val saved    = resume(checkpoints((mark / Checkpoint).toInt), mark)
                  timeline.dropRightInPlace(timeline.size - issuedTo)
                  sources.clear()
                  sources ++= seen
                  restoreMachine(current)
                  if (matches(saved, t, start, p)) found = Some(windowOf(saved, t, p))
                  else exact.update(key, (chain :+ saved :+ current).sortBy(_.time))
              }
          }
          if (found.isEmpty) {
            val next = cycle(t, start)
            t += 1
            start = if (scheduled == Architecture.IssueOrder.OldestFirst && !fair) 0 else next
          }
        }
        found.orElse(rateOf(Vec.from(checkpoints), t, p)).getOrElse(Window(0L, 0.0, Map.empty, 0L, -1L))
    }

    val window    = settle(0L, 0)
    val length    = window.length.toDouble
    val resources =
      window.busy.collect { case (resource, cycles) if cycles > 0L => resource }.toVector.sortBy(ordinal(_))
    val pressure: Vec[(ProfileReport.Binding, Double)] =
      (ProfileReport.Binding.Issue, window.issued / (slots * length)) +: Vec.from(resources).map(resource =>
        (resource, window.busy(resource) / length)
      )
    val noise =
      if (count * active == 0) 0.0
      else if (window.from < 0L) {
        val finishes = warps.indices
          .map(w => timeline.filter(_.warp == w).map(_.retire).maxOption.getOrElse(0L)).sorted
        if (finishes.size < 2) 0.0 else (finishes.last - finishes(finishes.size - 2)).toDouble / count / active
      } else {
        val starts = timeline.filter(entry => entry.issue >= window.from && entry.index == 0)
          .map(_.issue).toVector.sorted
        val half = starts.size / 2
        if (half == 0) 0.0
        else
          starts.indices.foldLeft(0.0) { (largest, cut) =>
            val end  = cut + half
            val span = starts(end % starts.size) - starts(cut) + (if (end < starts.size) 0L else window.length)
            math.max(
              largest,
              math.abs(span.toDouble / half - (window.length - span).toDouble / (starts.size - half)) / active
            )
          }
      }
    val (top, peak) = pressure.maxBy(_._2)
    Block(
      entries = Vec.from(timeline),
      cyclesPerIteration = length / window.passes / active,
      binding = if (peak >= Saturated) top else ProfileReport.Binding.Path,
      pressure = pressure,
      source = sources.max,
      steady = stream.period.isDefined,
      noise = noise,
      starved = window.starved
    )
  }
}
