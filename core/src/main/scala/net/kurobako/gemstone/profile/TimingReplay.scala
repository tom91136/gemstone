package net.kurobako.gemstone.profile

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.semantics.*
import net.kurobako.gemstone.vm.*
import net.kurobako.gemstone.vm.LaunchGeometry.*
import net.kurobako.gemstone.vm.LaunchObserver.*
import scala.collection.mutable

/** An event-driven timing replay of a recorded launch: the facts a [[ProfileStream]] holds, scheduled as a machine
  * would run them. Each subgroup is a unit with its own instruction sequence; a partition issues at most its share of
  * the architecture's issue rate; a register read waits for the write that produces it; a memory request occupies its
  * pipe and returns after the architecture's latency; and an asynchronous transfer completes on a barrier or group
  * after a bandwidth-limited service time, so a wait for it blocks until then.
  *
  * The replay reports, for every issue, when it began and how long it was held, and per stall reason how many cycles
  * the launch spent in it. From the same timeline it reports how much asynchronous work was in flight while compute
  * issued, which is the overlap ratio a pipelined kernel is judged by.
  *
  * This is a model, not the machine: caches are latency floors, the scheduler is round robin (or the architecture's
  * stated order), the memory system is a pipe with a service time, and one resident wave is timed. It is enough to rank
  * bottlenecks; it is not cycle accurate.
  */
object TimingReplay {

  /** Why a unit could not issue in a cycle. */
  enum Stall derives CanEqual {

    /** The unit's previous issue still occupies it: a compiler-encoded stall or a fixed inter-issue hold. */
    case Scheduled

    /** A register the next issue reads has not been written back yet (the scoreboard). */
    case Dependency

    /** A pipe or memory path the next issue needs is busy: arithmetic, load-store, shared or loads. */
    case PipeBusy

    /** The partition's issue slots went to another unit this cycle, or its own slot was used. */
    case IssueSlot

    /** The unit waits for an asynchronous transfer or group of transfers. */
    case AsyncWait

    /** The unit parks at a workgroup barrier. */
    case Barrier
  }

  /** One request of a recorded issue: the lanes that accessed together, by space and kind, and whether a scalar
    * instruction made it for the whole wave.
    */
  case class Access(space: Space, kind: AccessKind, addresses: Vec[Long], bytes: Vec[Int], scalar: Boolean = false)
      derives CanEqual {

    def uniform: Boolean = addresses.forall(_ == addresses.headOption.getOrElse(0L))
  }

  /** An asynchronous step of a recorded issue, aggregated over the lanes that reported the same one. */
  case class AsyncStep(kind: AsyncKind, target: Long, bytes: Long) derives CanEqual

  /** One recorded issue and the facts recorded under it. `begins` says whether the issue begins a source instruction,
    * as [[ArchitecturalState.begins]] does, so a machine that splits one instruction into several issues pays its
    * schedule once; `park` is a barrier the unit parked at after issuing.
    */
  case class Step(
      instruction: Int,
      lanes: Int,
      issued: Long,
      begins: Boolean,
      accesses: Vec[Access],
      async: Vec[AsyncStep],
      park: Option[MachineUnit.Reason],
      branch: Option[ProfileStream.Branch]
  ) derives CanEqual

  /** One replayed issue: the cycle it began (`begin`), the cycle its result is held to (`end`), the cycles it waited
    * for (`held`), and the reason that held it most, if any.
    */
  case class Entry(
      warp: Int,
      instruction: Int,
      issued: Long,
      begin: Long,
      end: Long,
      held: Long,
      stall: Option[Stall]
  ) derives CanEqual

  /** What the replay measured over the whole launch.
    *
    * `asyncCycles` counts cycles with at least one transfer in flight, `issueCycles` cycles with at least one issue,
    * and `overlapCycles` cycles with both. `concurrency` is the most transfers in flight at once. `buffers` is the
    * number of distinct shared-memory address ranges the transfers wrote, so a double buffer shows two.
    */
  case class Counters(
      cycles: Long,
      stalls: Map[Stall, Long],
      asyncCycles: Long,
      issueCycles: Long,
      overlapCycles: Long,
      transfers: Long,
      transferBytes: Long,
      waits: Long,
      waitCycles: Long,
      timeouts: Long,
      concurrency: Int,
      buffers: Int,
      truncated: Boolean
  ) derives CanEqual {

    /** The fraction of asynchronous time in which compute also issued: 0 is a serialised pipeline, 1 fully overlapped.
      */
    def overlap: Double = if (asyncCycles == 0L) 0.0 else overlapCycles.toDouble / asyncCycles.toDouble

    /** The fraction of cycles with an issue. */
    def issueDensity: Double = if (cycles == 0L) 0.0 else issueCycles.toDouble / cycles.toDouble

    /** The stall reasons ranked by cycles, largest first. */
    def ranked: Vec[(Stall, Long)] = Vec.from(stalls.toVector.sortBy((stall, cycles) => (-cycles, stall.ordinal)))
  }

  /** One static instruction's share of the stall cycles, so a report can rank instructions as a profiler samples them.
    * `issues` is how many times it issued and `stalls` the cycles it was held, by reason.
    */
  case class InstructionStall(
      instruction: ProfileStream.Instruction,
      issues: Long,
      stalls: Map[Stall, Long]
  ) derives CanEqual {

    /** The cycles this instruction spent stalled. */
    def held: Long = stalls.values.sum
  }

  /** A replayed launch: its issues, its counters, the stalls of each static instruction that issued, the weakest source
    * among the architecture values the timeline rests on, and the statistics of each probe region.
    */
  case class Result(
      entries: Vec[Entry],
      counters: Counters,
      instructions: Vec[InstructionStall],
      source: Architecture.Source,
      regions: Vec[Region] = Vec.empty,
      shadowed: Vec[(Probe.Point, Probe.Point)] = Vec.empty,
      probeError: Option[String] = None
  ) derives CanEqual {

    /** The instructions ranked by stalled cycles, as a sampling profiler ranks them. */
    def ranked: Vec[InstructionStall] =
      Vec.from(instructions.filter(_.held > 0L).toVector.sortBy(value => (-value.held, value.instruction.text)))
  }

  /** What happened between two probe points: how many times the pair occurred, the cycles their spans covered, the
    * issues inside them and the stall cycles those issues were held for, by reason. `to` is absent for the tail region
    * after the last probe.
    */
  case class Region(
      from: NonEmpty[String],
      to: Option[NonEmpty[String]],
      occurrences: Long,
      cycles: Long,
      issues: Long,
      stalls: Map[Stall, Long]
  ) derives CanEqual

  /** Cycles the replay runs before it gives up on a stream that never unblocks. */
  val Limit: Long = 20000000L

  private val PipeCount     = Pipe.values.length
  private val AddressPasses = PipeCount + 3

  private val CounterClasses = WaitCounter.values.length

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private final class Warp(val index: Int, val partition: Int, val workgroup: Coordinates, val steps: Vec[Step]) {
    var position: Int                                 = 0
    var next: Long                                    = 0L
    var block: Option[Block]                          = None
    var done: Boolean                                 = false
    var demands: Option[Vec[Demand]]                  = None
    var opened: Option[Span]                          = None
    var lastEnd: Long                                 = 0L
    val ready: mutable.Map[String, Long]              = mutable.Map.empty[String, Long]
    val pending: Array[Long]                          = Array.fill(Stall.values.length)(0L)
    val restarts: mutable.Map[Pipe, Long]             = mutable.Map.empty[Pipe, Long]
    val outstanding: Array[mutable.ArrayBuffer[Long]] =
      Array.fill(TimingReplay.CounterClasses)(mutable.ArrayBuffer.empty[Long])

    def current: Step = steps(position)
  }

  private sealed trait Block
  private case class WaitBarrier(target: Long, phase: Long, deadline: Long) extends Block
  private case class WaitGroups(count: Long)                                extends Block
  private case class WaitingCounter(counter: WaitCounter, count: Long)      extends Block
  private case class Parked(target: Long, phase: Long)                      extends Block

  /** One mbarrier's state: the arrival count a phase expects (from `mbarrier.init`), the arrivals and transaction bytes
    * it has seen, and the phases it completed. A phase completes when its arrivals and its transaction bytes are both
    * satisfied, and completions are applied only to the phase that was current when their transfer began.
    */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private final class BarrierState {
    var expectedArrivals: Long = 1L
    var arrivals: Long         = 0L
    var expected: Long         = 0L
    var completed: Long        = 0L
    var phase: Long            = 0L

    def init(count: Long): Unit = {
      expectedArrivals = math.max(1L, count)
      arrivals = 0L
      expected = 0L
      completed = 0L
      phase = 0L
    }

    def arrive(count: Long, bytes: Long): Unit = {
      arrivals += count
      expected += bytes
      settle()
    }

    def expect(bytes: Long): Unit = {
      expected += bytes
      settle()
    }

    def complete(bytes: Long): Unit = {
      completed += bytes
      settle()
    }

    private def settle(): Unit =
      while (arrivals >= expectedArrivals && completed >= expected && (arrivals > 0L || expected > 0L)) {
        arrivals -= expectedArrivals
        expected -= completed
        completed = 0L
        phase += 1L
      }

    /** Whether a wait for the parity `waiting` has been satisfied: the current phase parity differs from it, whether
      * the parity came from the `.parity` form or from an mbarrier state token.
      */
    def satisfied(waiting: Long): Boolean = phase % 2L != waiting
  }

  /** One workgroup barrier: the phase and the warps that arrived in it. A phase releases when every warp of the
    * workgroup still running has arrived; a warp that arrives once a phase is complete starts the next one, and waiters
    * of the completed phase are released by their phase number, not by the arrival set.
    */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private final class ParkState {
    var phase: Long       = 0L
    var arrived: Set[Int] = Set.empty

    def complete(live: Set[Int]): Boolean = arrived.nonEmpty && live.subsetOf(arrived)

    def arrive(warp: Int, live: Set[Int]): Long = {
      if (complete(live)) {
        phase += 1L
        arrived = Set.empty
      }
      arrived += warp
      phase
    }
  }

  private final class Demand(val resource: Int, val cycles: Long, val source: Architecture.Source)

  /** An open probe region on one warp: the probe that opened it, when, and what issued inside it so far. */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private final class Span(val from: NonEmpty[String], val start: Long) {
    var issues: Long        = 0L
    val stalls: Array[Long] = Array.fill(Stall.values.length)(0L)
  }

  /** Everything measured between one pair of probe points over the launch. */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private final class RegionTotal {
    var occurrences: Long   = 0L
    var cycles: Long        = 0L
    var issues: Long        = 0L
    val stalls: Array[Long] = Array.fill(Stall.values.length)(0L)
  }

  /** Reads the stream once into per-unit issue sequences, keeping each issue's requests and asynchronous steps. */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private final class Collect extends ProfileStream.Visitor {
    private val built = mutable.LinkedHashMap.empty[(Coordinates, Int), mutable.ArrayBuffer[Step]]
    private val requests: mutable.LinkedHashMap[(Int, Space, AccessKind, Boolean), AccessRequest] =
      mutable.LinkedHashMap.empty
    private val async: mutable.ArrayBuffer[AsyncStep] = mutable.ArrayBuffer.empty
    private val ordinals                              = mutable.HashMap.empty[Int, Int]
    private var current: Option[(Coordinates, Int)]   = None
    private var park: Option[MachineUnit.Reason]      = None
    private var branch: Option[ProfileStream.Branch]  = None
    private var instruction                           = 0
    private var lanes                                 = 0
    private var issued                                = 0L
    private var begins                                = true

    def units: Vector[((Coordinates, Int), Vec[Step])] =
      built.toVector.map((key, steps) => (key, Vec.from(steps)))

    private def flush(): Unit = current.foreach { key =>
      val accesses = requests.values.map(request =>
        Access(
          request.space,
          request.kind,
          Vec.from(request.addresses.take(request.count)),
          Vec.from(request.bytes.take(request.count)),
          request.scalar
        )
      )
      built.getOrElseUpdate(key, mutable.ArrayBuffer.empty) += Step(
        instruction,
        lanes,
        issued,
        begins,
        Vec.from(accesses),
        Vec.from(async),
        park,
        branch
      )
      requests.clear()
      async.clear()
      park = None
      branch = None
    }

    override def issue(issue: ProfileStream.Issue): Unit = {
      flush()
      if (issue.structural) current = None
      else {
        val subgroup = issue.lanes.headOption.fold(issue.unit.raw)(lane => lane.raw / issue.subgroupSize.raw)
        current = Some((issue.workgroup, subgroup))
        instruction = issue.instruction.raw
        lanes = issue.lanes.size
        issued = issue.issued
        begins = issue.begins
        issue.lanes.foreach(lane => ordinals(lane.raw) = 0)
      }
    }

    override def access(
        lane: Int >= 0,
        space: Space,
        kind: AccessKind,
        address: Long,
        bytes: Int >= 0,
        scalar: Boolean
    ): Unit = {
      val ordinal = ordinals.getOrElse(lane.raw, 0)
      ordinals(lane.raw) = ordinal + 1
      requests.getOrElseUpdate((ordinal, space, kind, scalar), AccessRequest(space, kind, scalar)).add(address, bytes)
    }

    override def asynchronous(lane: Int >= 0, kind: AsyncKind, target: Long, bytes: Long): Unit =
      async += AsyncStep(kind, target, bytes)

    override def branch(taken: Boolean, target: Long): Unit = branch = Some(ProfileStream.Branch(taken, target))

    override def transition(event: MachineEvent): Unit = event.kind match {
      case MachineEvent.Kind.Blocked(reason) => park = Some(reason)
      case _                                 => ()
    }

    def finish(): Unit = flush()
  }

  private def sectors(access: Access, architecture: Architecture): Long =
    if (access.space == Space.Shared) 0L
    else
      MemoryModel.touched(
        access.addresses.toArray,
        access.bytes.toArray,
        access.addresses.size,
        architecture.global.sectorBytes.value
      )

  private def wavefronts(access: Access, architecture: Architecture): Long =
    if (access.space != Space.Shared) 0L
    else
      MemoryModel.wavefronts(
        access.addresses.toArray,
        access.bytes.toArray,
        access.addresses.size,
        architecture.shared.count.value,
        architecture.shared.bankBytes.value
      )

  private def same(first: Coordinates, second: Coordinates): Boolean =
    first.x == second.x && first.y == second.y && first.z == second.z

  private def scheduleSource(schedule: Schedule): Architecture.Source = schedule match {
    case Schedule.Encoded(_, _, _, _) =>
      Architecture.Source.Inherited("compiler encoding", "the compiler's encoded issue stalls")
    case Schedule.Estimated(_) => Architecture.Source.Estimate("LLVM scheduling-model estimates")
    case Schedule.Assumed(_)   => Architecture.Source.Estimate("one issue cycle where no scheduling row decodes")
  }

  private def latencyOf(
      architecture: Architecture,
      instruction: ProfileStream.Instruction,
      step: Step
  ): (Long, Option[Architecture.Source]) = {
    val effective  = step.accesses.filterNot(access => access.space == Space.Constant && access.uniform)
    val spaces     = effective.iterator.filterNot(_.scalar).map(_.space).toSet
    val scalar     = step.accesses.exists(_.scalar)
    val scalarTier = Option.when(scalar)(architecture.latency.scalar).flatten
    val tiers      = Vec(
      Option.when(spaces.contains(Space.Shared))(architecture.latency.shared),
      scalarTier.orElse(Option.when(scalar)(architecture.latency.global._1)),
      Option.when(spaces.exists(_ != Space.Shared))(architecture.latency.global._1)
    ).flatten
    val memory = tiers.maxByOption(_.value).map(tier => (math.round(tier.value), tier.source))
    val table  = NvidiaLatency.producer(instruction.text).flatMap { producer =>
      NvidiaLatency.latency(architecture, producer).map(_.value)
    }
    val form = architecture.formLatency(instruction.text)
    memory match {
      case Some((cycles, source)) => (cycles, Some(source))
      case None                   =>
        val cycles = form.map(_.value).orElse(table)
          .orElse(instruction.pipe.flatMap(pipe => architecture.pipeLatency.get(pipe)).map(_.value))
          .orElse(instruction.schedule.map(_.plannedCycles))
          .getOrElse(1)
        (math.max(1L, cycles.toLong), form.map(_.source))
    }
  }

  /** Replays `stream` under `architecture`'s timing model. Only the first resident wave is timed: enough subgroups to
    * fill the multiprocessor, taken in launch order by whole workgroups and placed over the partitions. A stream with
    * no occupancy times one subgroup.
    */
  def replay(
      stream: ProfileStream,
      architecture: Architecture,
      occupancy: Option[Occupancy] = None,
      placement: Option[PipelineSimulator.Placement] = None,
      limit: Long = Limit,
      probes: Vec[Probe.Point] = Vec.empty
  ): Result = {
    val collect = Collect()
    stream.foreach(collect)
    collect.finish()
    val resident = occupancy
      .orElse(stream.resources.map(resources => Occupancy.of(architecture.limits, resources)))
      .fold(placement.fold(1)(_.warpsPerPartition.sum))(_.subgroups)
    val chosen     = choose(collect.units, resident)
    val partitions = architecture.limits.partitions.value
    val spread     = placement
      .filter(_.warpsPerPartition.size == partitions)
      .getOrElse(PipelineSimulator.Placement.even(chosen.size, partitions))
    val assigned = spread.warpsPerPartition
    val offsets  = assigned.scanLeft(0)(_ + _)
    val warps    = Vec.from(chosen.zipWithIndex.map { case (((workgroup, _), steps), index) =>
      val partition = assigned.indices.find(p => index >= offsets(p) && index < offsets(p + 1)).getOrElse(0)
      Warp(index, partition, workgroup, steps)
    })
    run(architecture, warps, stream.instructions, stream.graphs, limit, probes)
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def choose(
      units: Vector[((Coordinates, Int), Vec[Step])],
      resident: Int
  ): Vector[((Coordinates, Int), Vec[Step])] = {
    val grouped = mutable.LinkedHashMap.empty[Coordinates, mutable.ArrayBuffer[((Coordinates, Int), Vec[Step])]]
    units.foreach(entry => grouped.getOrElseUpdate(entry._1._1, mutable.ArrayBuffer.empty) += entry)
    val byWorkgroup = grouped.valuesIterator.map(_.sortBy(_._1._2).toVector).toVector
    val kept        = mutable.ArrayBuffer.empty[((Coordinates, Int), Vec[Step])]
    var taken       = 0
    val groups      = byWorkgroup.iterator
    while (groups.hasNext && taken < resident) {
      val group = groups.next()
      val room  = resident - taken
      if (group.size <= room) {
        kept ++= group
        taken += group.size
      } else {
        kept ++= group.take(room)
        taken = resident
      }
    }
    if (kept.isEmpty) units.take(math.max(1, resident)) else kept.toVector
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def run(
      architecture: Architecture,
      warps: Vec[Warp],
      instructions: Vec[ProfileStream.Instruction],
      graphs: Vec[ProfileStream.Graph],
      limit: Long,
      probes: Vec[Probe.Point]
  ): Result = {
    val rates      = architecture.throughput
    val pipes      = instructions.map(value => value.pipe.orElse(NvidiaLatency.operandPipe(architecture, value.text)))
    val partitions = architecture.limits.partitions.value
    val members    = Vec.tabulate(partitions)(p => warps.filter(_.partition == p))
    val pointers   = Array.fill(partitions)(0)

    val extents: Map[String, (Set[Long], Map[Long, Long])] = graphs.map { graph =>
      val offsets = graph.offsets.toVector
      graph.kernel -> (offsets.toSet, offsets.zip(offsets.drop(1)).toMap)
    }.toMap

    val lanesOf = mutable.HashMap.empty[Int, Int]
    warps.foreach(warp =>
      warp.steps.foreach { step =>
        if (!lanesOf.contains(step.instruction)) lanesOf(step.instruction) = step.lanes
      }
    )
    val baseIssue =
      architecture.waveIssueCycles.filter(_.value > 1.0).fold(1L)(cycles => math.ceil(cycles.value).toLong)
    def instructionCycles(index: Int): Long = {
      val instruction = instructions(index)
      val lanes       = lanesOf.getOrElse(index, 1)
      instruction.pipe.flatMap { pipe =>
        val rate   = NvidiaLatency.operandRate(architecture, instruction.text).getOrElse(rates.rate(pipe))
        val shared = architecture.sharedPipes.contains(pipe)
        if (rate.value <= 0.0) None
        else Some(math.ceil(lanes.toDouble * (if (shared) 1 else partitions) / rate.value).toLong)
      }.fold(baseIssue)(math.max(baseIssue, _))
    }
    val fetchCache = mutable.HashMap.empty[(String, Long, Long), Option[Architecture.Sourced[Int]]]
    def loopBackEdge(
        instruction: ProfileStream.Instruction,
        target: Long,
        end: Option[Long]
    ): Option[Architecture.Sourced[Int]] =
      end match {
        case None         => architecture.backEdgeRedirect(target, None)
        case Some(finish) =>
          val kernel = instruction.kernel.raw
          fetchCache.getOrElseUpdate(
            (kernel, target, finish), {
              val (_, ends) = extents(kernel)
              val members   = instructions.indices.flatMap { index =>
                val current = instructions(index)
                current.address match {
                  case Some(address) if current.kernel.raw == kernel && address.raw >= target && address.raw < finish =>
                    val start = address.raw
                    val stop  = ends.getOrElse(start, start + 4L)
                    Some((start, stop, instructionCycles(index)))
                  case _ => None
                }
              }
              architecture.backEdgeRedirect(target, Some(finish), Vec.from(members))
            }
          )
      }

    def loop(instruction: ProfileStream.Instruction, target: Long): Option[(Long, Option[Long])] =
      for {
        address        <- instruction.address.map(_.raw)
        (starts, ends) <- extents.get(instruction.kernel.raw)
        if target <= address && starts.contains(address) && starts.contains(target)
      } yield (target, ends.get(address))

    val resolved                            = Probe.resolve(probes)
    val probeAt: Map[Int, NonEmpty[String]] =
      resolved.toOption.fold(Map.empty[Int, NonEmpty[String]])(_.points.map(point =>
        point.instruction -> point.name
      ).toMap)
    val shadowed   = resolved.toOption.fold(Vec.empty[(Probe.Point, Probe.Point)])(_.shadowed)
    val probeError = resolved.fold(error => Some(error), _ => None)
    val spanTotals = mutable.LinkedHashMap.empty[(NonEmpty[String], Option[NonEmpty[String]]), RegionTotal]

    val busy: mutable.Map[Int, Long]                  = mutable.Map.empty
    val queued: mutable.Map[Int, mutable.Queue[Long]] = mutable.Map.empty
    val sources: mutable.Set[Architecture.Source]     =
      mutable.Set(rates.issues.source, architecture.limits.partitions.source)
    val barriers: mutable.Map[(Coordinates, Long), BarrierState] = mutable.Map.empty
    val parks: mutable.Map[(Coordinates, Long), ParkState]       = mutable.Map.empty

    val barrierDone: mutable.PriorityQueue[(Long, Coordinates, Long, Long, Long)] =
      mutable.PriorityQueue.empty(using Ordering.by[(Long, Coordinates, Long, Long, Long), Long](_._1).reverse)
    val transferEnds: mutable.PriorityQueue[Long]     = mutable.PriorityQueue.empty(using Ordering.Long.reverse)
    val groupFlight: Array[mutable.ArrayBuffer[Long]] = Array.fill(warps.size)(mutable.ArrayBuffer.empty)
    val groupDone: Array[mutable.ArrayBuffer[Long]]   = Array.fill(warps.size)(mutable.ArrayBuffer.empty)
    var asyncBusy                                     = 0L

    val entries        = mutable.ArrayBuffer.empty[Entry]
    val stalls         = Array.fill(Stall.values.length)(0L)
    val perInstruction = Array.fill(instructions.size)(Array.fill(Stall.values.length)(0L))
    val issues         = Array.fill(instructions.size)(0L)
    var asyncCycles    = 0L
    var issueCycles    = 0L
    var overlapCycles  = 0L
    var transfers      = 0L
    var transferBytes  = 0L
    var waits          = 0L
    var waitCycles     = 0L
    var timeouts       = 0L
    var concurrency    = 0
    var buffers        = Set.empty[(Long, Long)]
    var carry          = 0.0
    var rotation       = 0

    def barrier(key: (Coordinates, Long)): BarrierState = barriers.getOrElseUpdate(key, BarrierState())
    def park(key: (Coordinates, Long)): ParkState       = parks.getOrElseUpdate(key, ParkState())

    def depth(resource: Int): Int =
      if (resource < PipeCount) architecture.pipeQueue.get(Pipe.values(resource)).fold(0)(_.value) else 0

    def resourceKey(warp: Warp, resource: Int): Int =
      if (resource < PipeCount) resource * partitions + warp.partition
      else if (resource == AddressPasses) PipeCount * partitions + (resource - PipeCount) + warp.partition
      else PipeCount * partitions + (resource - PipeCount)

    def waiting(key: Int, t: Long): Int = queued.get(key).fold(0) { starts =>
      while (starts.nonEmpty && starts.head <= t) starts.dequeue(): Unit
      starts.size
    }

    def accepts(key: Int, resource: Int, t: Long): Boolean =
      busy.getOrElse(key, 0L) <= t || waiting(key, t) < depth(resource)

    def claims(step: Step): Vec[Demand] = {
      val instruction = instructions(step.instruction)
      val used        = pipes(step.instruction)
      val shared      = used.exists(pipe => architecture.sharedPipes.contains(pipe))
      val demands     = mutable.ArrayBuffer.empty[Demand]
      used.foreach { pipe =>
        val rate = NvidiaLatency.operandRate(architecture, instruction.text).getOrElse(rates.rate(pipe))
        val per  = if (shared) 1 else partitions
        if (rate.value > 0.0)
          demands += Demand(pipe.ordinal, math.ceil(step.lanes.toDouble * per / rate.value).toLong, rate.source)
      }
      if (!step.async.exists(_.kind == AsyncKind.Transfer)) {
        val sectorCount = step.accesses.map(sectors(_, architecture)).sum
        if (sectorCount > 0L && rates.loadStore.value > 0.0)
          demands += Demand(
            PipeCount,
            math.ceil(sectorCount / rates.loadStore.value).toLong,
            ProfileReport.sectorSourceOf(architecture)
          )
        val waveCount = step.accesses.map(wavefronts(_, architecture)).sum
        if (waveCount > 0L && rates.shared.value > 0.0)
          demands += Demand(
            PipeCount + 1,
            math.ceil(waveCount / rates.shared.value).toLong,
            ProfileReport.conflictSourceOf(architecture)
          )
        rates.loads.foreach { rate =>
          if (step.accesses.exists(_.kind == AccessKind.Read) && rate.value > 0.0)
            demands += Demand(PipeCount + 2, math.ceil(1.0 / rate.value).toLong, rate.source)
        }
        architecture.addressLanes.foreach { width =>
          val passes = architecture.addressPasses(step.lanes)
          if (passes > 1 && step.accesses.exists(a => !a.scalar && !(a.space == Space.Constant && a.uniform)))
            demands += Demand(AddressPasses, passes.toLong, width.source)
        }
      }
      Vec.from(demands)
    }

    def demandsOf(warp: Warp): Vec[Demand] = warp.demands.getOrElse {
      val demands = claims(warp.current)
      warp.demands = Some(demands)
      demands
    }

    def blockedNow(block: Block, warp: Warp, t: Long): Boolean = block match {
      case WaitBarrier(target, phase, deadline) =>
        t < deadline && !barrier((warp.workgroup, target)).satisfied(phase)
      case WaitGroups(count)              => groupDone(warp.index).count(_ > t) > count
      case WaitingCounter(counter, count) => warp.outstanding(counter.ordinal).count(_ > t) > count
      case Parked(target, phase)          =>
        val state = park((warp.workgroup, target))
        val live  = warps.filter(other => !other.done && same(other.workgroup, warp.workgroup)).map(_.index).toSet
        state.phase == phase && !state.complete(live)
    }

    def blocks(warp: Warp, t: Long): Option[Stall] = {
      warp.block = warp.block.filter { block =>
        val keep = blockedNow(block, warp, t)
        if (!keep) block match {
          case WaitBarrier(target, phase, deadline)
              if deadline <= t && !barrier((warp.workgroup, target)).satisfied(phase) =>
            timeouts += 1L
          case _ => ()
        }
        keep
      }
      warp.block match {
        case Some(Parked(_, _))    => Some(Stall.Barrier)
        case Some(_)               => Some(Stall.AsyncWait)
        case None if warp.next > t => Some(Stall.Scheduled)
        case None                  =>
          val use = instructions(warp.current.instruction).use
          if (!use.reads.forall(name => warp.ready.getOrElse(name, 0L) <= t)) Some(Stall.Dependency)
          else if (demandsOf(warp).exists(demand => !accepts(resourceKey(warp, demand.resource), demand.resource, t)))
            Some(Stall.PipeBusy)
          else None
      }
    }

    def processBarrierDone(t: Long): Unit =
      while (barrierDone.nonEmpty && barrierDone.head._1 <= t) {
        val (_, workgroup, target, bytes, phase) = barrierDone.dequeue()
        val state                                = barrier((workgroup, target))
        if (state.phase == phase) state.complete(bytes)
      }

    def liveTransfers(t: Long): Int = {
      while (transferEnds.nonEmpty && transferEnds.head <= t) transferEnds.dequeue(): Unit
      transferEnds.size
    }

    def transfer(warp: Warp, step: Step, target: Long, bytes: Long, t: Long): Long = {
      val sectorBytes = architecture.global.sectorBytes.value
      val bankBytes   = architecture.shared.count.value * architecture.shared.bankBytes.value
      val read        = if (rates.loadStore.value > 0.0)
        math.ceil(bytes.toDouble / (rates.loadStore.value * sectorBytes)).toLong
      else 0L
      val write =
        if (rates.shared.value > 0.0) math.ceil(bytes.toDouble / bankBytes.toDouble / rates.shared.value).toLong else 0L
      val cycles = math.max(1L, math.max(read, write))
      val start  = math.max(t, asyncBusy)
      asyncBusy = start + cycles
      val spaces = step.accesses.iterator.map(_.space).filterNot(_ == Space.Constant).toSet
      val floors = Vec(
        Option.when(spaces.contains(Space.Shared))(architecture.latency.shared),
        Option.when(spaces.exists(_ != Space.Shared))(architecture.latency.global._1)
      ).flatten
      val floor   = floors.maxByOption(_.value).getOrElse(architecture.latency.global._1)
      val latency = math.round(floor.value)
      floors.foreach(value => sources += value.source)
      sources += rates.loadStore.source
      sources += rates.shared.source
      val done = start + cycles + latency
      transfers += 1L
      transferBytes += bytes
      transferEnds += done
      if (target != DefaultTarget)
        barrierDone += ((done, warp.workgroup, target, bytes, barrier((warp.workgroup, target)).phase))
      done
    }

    def counted(kind: AsyncKind): Boolean = kind match {
      case AsyncKind.Transfer | AsyncKind.Arrival | AsyncKind.Arrive | AsyncKind.Expect | AsyncKind.Complete => true
      case _                                                                                                 => false
    }

    def closeRegion(warp: Warp, to: Option[NonEmpty[String]], at: Long): Unit = warp.opened.foreach { span =>
      val total = spanTotals.getOrElseUpdate((span.from, to), RegionTotal())
      total.occurrences += 1L
      total.cycles += at - span.start
      total.issues += span.issues
      var index = 0
      while (index < span.stalls.length) {
        total.stalls(index) += span.stalls(index)
        index += 1
      }
      warp.opened = None
    }

    def recordRegion(warp: Warp, step: Step, t: Long, end: Long): Unit = {
      warp.opened.foreach { span =>
        span.issues += 1L
        var index = 0
        while (index < warp.pending.length) {
          span.stalls(index) += warp.pending(index)
          index += 1
        }
      }
      probeAt.get(step.instruction).foreach { name =>
        if (!warp.opened.exists(_.from == name)) {
          closeRegion(warp, Some(name), t)
          warp.opened = Some(Span(name, t))
        }
      }
      warp.lastEnd = end
    }

    def handle(warp: Warp, step: Step, t: Long): Unit = {
      val merged = mutable.LinkedHashMap.empty[(AsyncKind, Long), Long]
      step.async.foreach { entry =>
        merged.get((entry.kind, entry.target)) match {
          case Some(existing) if counted(entry.kind) =>
            merged((entry.kind, entry.target)) = existing + entry.bytes
          case Some(_) => ()
          case None    => merged((entry.kind, entry.target)) = entry.bytes
        }
      }
      merged.foreach { case ((kind, target), bytes) =>
        kind match {
          case AsyncKind.Transfer =>
            val done = transfer(warp, step, target, bytes, t)
            groupFlight(warp.index) += done
            if (step.accesses.exists(_.space == Space.Shared)) sharedBuffers(step)
          case AsyncKind.Commit =>
            val group = groupFlight(warp.index)
            groupDone(warp.index) += (if (group.isEmpty) t else group.max)
            group.clear()
          case AsyncKind.WaitGroups =>
            waits += 1L
            if (groupDone(warp.index).count(_ > t) > bytes) warp.block = Some(WaitGroups(bytes))
          case AsyncKind.WaitCounter =>
            waits += 1L
            WaitCounter.values.toVector.lift(target.toInt).foreach { counter =>
              if (warp.outstanding(counter.ordinal).count(_ > t) > bytes)
                warp.block = Some(WaitingCounter(counter, bytes))
            }
          case AsyncKind.Wait =>
            waits += 1L
            if (!barrier((warp.workgroup, target)).satisfied(bytes))
              warp.block = Some(WaitBarrier(target, bytes, Long.MaxValue))
          case AsyncKind.Timeout =>
            warp.block = warp.block.map {
              case WaitBarrier(at, waitPhase, _) => WaitBarrier(at, waitPhase, t + bytes)
              case other                         => other
            }
          case AsyncKind.Init     => barrier((warp.workgroup, target)).init(bytes)
          case AsyncKind.Arrival  => barrier((warp.workgroup, target)).arrive(bytes, 0L)
          case AsyncKind.Arrive   => barrier((warp.workgroup, target)).expect(bytes)
          case AsyncKind.Expect   => barrier((warp.workgroup, target)).expect(bytes)
          case AsyncKind.Complete => barrier((warp.workgroup, target)).complete(bytes)
        }
      }
      step.park.foreach {
        case MachineUnit.Reason.Barrier(id) =>
          val key   = (warp.workgroup, id.hashCode.toLong)
          val state = park(key)
          val live  = warps.filter(other => !other.done && same(other.workgroup, warp.workgroup)).map(_.index).toSet
          warp.block = Some(Parked(key._2, state.arrive(warp.index, live)))
        case _ => ()
      }
    }

    def sharedBuffers(step: Step): Unit =
      step.accesses.foreach { access =>
        if (access.space == Space.Shared && access.kind == AccessKind.Write && access.addresses.nonEmpty)
          buffers += ((access.addresses.min, access.addresses.max))
      }

    def counterClass(access: Access): Option[WaitCounter] =
      if (access.scalar) {
        architecture.scalarCounter.foreach(value => sources += value.source)
        Some(architecture.scalarCounter.fold(WaitCounter.Lgkm)(_.value))
      } else
        access.space match {
          case Space.Shared   => Some(WaitCounter.Lgkm)
          case Space.Global   => Some(if (access.kind == AccessKind.Read) WaitCounter.Vm else WaitCounter.Vs)
          case Space.Local    => Some(WaitCounter.Vm)
          case Space.Constant => if (access.uniform) None else Some(WaitCounter.Vm)
          case _              => Some(WaitCounter.Vm)
        }

    def issue(warp: Warp, t: Long): Unit = {
      val step        = warp.current
      val instruction = instructions(step.instruction)
      val demands     = demandsOf(warp)
      val vector      = architecture.vectorIssueHold.filter(_.value).flatMap { _ =>
        instruction.pipe.flatMap { pipe =>
          demands.collectFirst { case demand if demand.resource == pipe.ordinal => demand.cycles }
        }
      }
      var pipeStart   = t
      var memoryStart = t
      demands.foreach { demand =>
        val key   = resourceKey(warp, demand.resource)
        val start = math.max(t, busy.getOrElse(key, 0L))
        busy(key) = start + demand.cycles
        if (depth(demand.resource) > 0) queued.getOrElseUpdate(key, mutable.Queue.empty) += start
        sources += demand.source
        if (demand.resource < PipeCount) pipeStart = math.max(pipeStart, start)
        else memoryStart = math.max(memoryStart, start)
      }
      val (table, tier) = latencyOf(architecture, instruction, step)
      tier.foreach(source => sources += source)
      val effective = vector.fold(table)(cycles => math.min(table, cycles))
      val latency   = math.max(pipeStart, memoryStart) - t + effective
      instruction.use.writes.foreach(name => warp.ready(name) = t + latency)
      step.accesses.foreach { access =>
        counterClass(access).foreach(counter => warp.outstanding(counter.ordinal) += memoryStart + table)
      }
      sources += instruction.schedule.fold(Architecture.Source.Estimate("no schedule recorded"))(schedule =>
        scheduleSource(schedule)
      )
      handle(warp, step, t)
      val branch   = step.branch
      val backEdge = branch.exists(value =>
        value.taken && instructions(step.instruction).address.exists(address => value.target <= address.raw)
      )
      instruction.pipe.foreach { pipe =>
        if (
          architecture.pipeRestart.contains(pipe) && NvidiaLatency.operandRate(architecture, instruction.text).isEmpty
        )
          warp.restarts(pipe) = math.max(warp.restarts.getOrElse(pipe, 0L), t + latency)
      }
      if (backEdge) {
        val live = warps.filter(warp => !warp.done)
        if (live.forall(warp => members(warp.partition).count(other => !other.done) <= 1)) {
          val active = live.map(_.partition).distinct.size
          warp.restarts.foreach { (pipe, gate) =>
            architecture.pipeRestart.get(pipe).foreach { cycles =>
              val drain = math.ceil(cycles.value / math.max(1, active).toDouble).toLong
              val key   = resourceKey(warp, pipe.ordinal)
              busy(key) = math.max(busy.getOrElse(key, 0L), gate) + drain
              sources += cycles.source
            }
          }
        }
        warp.restarts.clear()
      }
      val scheduled = instruction.schedule.filter(_ => step.begins) match {
        case Some(Schedule.Encoded(stall, _, _, _)) => math.max(1, stall)
        case Some(Schedule.Estimated(cycles))       => math.max(1, cycles)
        case Some(Schedule.Assumed(cycles))         => math.max(1, cycles)
        case None                                   => 1
      }
      val wave = architecture.waveIssueCycles.filter(_.value > 1.0)
      wave.foreach(value => sources += value.source)
      architecture.vectorIssueHold.filter(_ => vector.isDefined).foreach(value => sources += value.source)
      val hold = math.max(
        math.max(scheduled.toLong, wave.fold(1L)(cycles => math.ceil(cycles.value).toLong)),
        vector.getOrElse(1L)
      )
      val redirect = branch.filter(_.taken).flatMap { value =>
        loop(instructions(step.instruction), value.target) match {
          case Some((target, end)) => loopBackEdge(instructions(step.instruction), target, end)
          case None                => architecture.branchRedirect
        }
      }
      redirect.foreach(value => sources += value.source)
      warp.next = t + redirect.fold(hold)(_.value.toLong)
      issues(step.instruction) += 1L
      val stall = Stall.values.zip(warp.pending).maxByOption(_._2).filter(_._2 > 0L).map(_._1)
      entries += Entry(warp.index, step.instruction, step.issued, t, t + latency, warp.pending.sum, stall)
      if (probeAt.nonEmpty) recordRegion(warp, step, t, t + latency)
      java.util.Arrays.fill(warp.pending, 0L)
      warp.position += 1
      warp.demands = None
      if (warp.position >= warp.steps.size) warp.done = true
    }

    val oldest = architecture.issueOrder.exists(_.value == Architecture.IssueOrder.OldestFirst)
    architecture.issueOrder.foreach(order => sources += order.source)

    var t = 0L
    while (t <= limit && warps.exists(!_.done)) {
      processBarrierDone(t)
      val exact = rates.issues.value + carry
      val whole = math.floor(exact).toLong
      carry = exact - whole.toDouble
      val cap       = math.max(1, math.ceil(rates.issues.value / partitions).toInt)
      var available = whole
      var anyIssued = false
      var offset    = 0
      while (offset < partitions) {
        val p        = if (oldest) offset else (rotation + offset) % partitions
        val group    = members(p)
        val anchor   = if (oldest) 0 else pointers(p)
        var scalar   = 0
        var shared   = 0
        var examined = 0
        var pointer  = anchor
        val issued   = mutable.Set.empty[Int]
        while ((scalar < cap || shared < cap) && examined < group.size) {
          val index = (anchor + examined) % group.size
          val warp  = group(index)
          examined += 1
          if (!warp.done && blocks(warp, t).isEmpty) {
            val port      = architecture.issuePort(instructions(warp.current.instruction).text)
            val addScalar = if (port == PipelineSimulator.Port.SharedRead) 0 else 1
            val addShared = if (port == PipelineSimulator.Port.Scalar) 0 else 1
            val used      = math.max(scalar, shared)
            val added     = math.max(scalar + addScalar, shared + addShared) - used
            if (scalar + addScalar <= cap && shared + addShared <= cap && added <= available) {
              if (port != PipelineSimulator.Port.Both) sources ++= architecture.sharedReadBesideScalar.map(_.source)
              issue(warp, t)
              issued += warp.index
              scalar += addScalar
              shared += addShared
              available -= added
              pointer = (index + 1) % group.size
            }
          }
        }
        if (issued.nonEmpty && !oldest) pointers(p) = pointer
        group.foreach { warp =>
          if (!warp.done && !issued.contains(warp.index)) {
            val reason = blocks(warp, t).getOrElse(Stall.IssueSlot)
            stalls(reason.ordinal) += 1L
            warp.pending(reason.ordinal) += 1L
            perInstruction(warp.current.instruction)(reason.ordinal) += 1L
            if (reason == Stall.AsyncWait || reason == Stall.Barrier) waitCycles += 1L
          }
        }
        if (issued.nonEmpty) anyIssued = true
        offset += 1
      }
      rotation = (rotation + 1) % partitions
      val inFlight = liveTransfers(t)
      concurrency = math.max(concurrency, inFlight)
      if (inFlight > 0) {
        asyncCycles += 1L
        if (anyIssued) overlapCycles += 1L
      }
      if (anyIssued) issueCycles += 1L
      t += 1L
    }
    warps.foreach(warp => closeRegion(warp, None, warp.lastEnd))
    val truncated = t > limit && warps.exists(!_.done)

    val counters = Counters(
      cycles = t,
      stalls = Stall.values.zip(stalls).collect { case (stall, cycles) if cycles > 0L => stall -> cycles }.toMap,
      asyncCycles = asyncCycles,
      issueCycles = issueCycles,
      overlapCycles = overlapCycles,
      transfers = transfers,
      transferBytes = transferBytes,
      waits = waits,
      waitCycles = waitCycles,
      timeouts = timeouts,
      concurrency = concurrency,
      buffers = buffers.size,
      truncated = truncated
    )
    val instructionStalls = Vec.tabulate(instructions.size)(index =>
      InstructionStall(
        instructions(index),
        issues(index),
        Stall.values.zip(perInstruction(index)).collect { case (stall, cycles) if cycles > 0L => stall -> cycles }.toMap
      )
    )
    val regions = Vec.from(spanTotals.toVector
      .sortBy((key, _) => (key._1.raw, key._2.fold("")(_.raw)))
      .map { case ((from, to), total) =>
        Region(
          from,
          to,
          total.occurrences,
          total.cycles,
          total.issues,
          Stall.values.zip(total.stalls).collect { case (stall, cycles) if cycles > 0L => stall -> cycles }.toMap
        )
      })
    Result(Vec.from(entries), counters, instructionStalls, sources.max, regions, shadowed, probeError)
  }
}
