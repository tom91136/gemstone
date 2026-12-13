package net.kurobako.gemstone.profile

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.flow.ControlFlowGraph
import net.kurobako.gemstone.profile.PipelineSimulator.*
import net.kurobako.gemstone.semantics.*
import net.kurobako.gemstone.vm.*
import net.kurobako.gemstone.vm.LaunchObserver.*
import scala.collection.mutable
import scala.jdk.CollectionConverters.*

object BlockAnalysis {

  enum Kind derives CanEqual {
    case Block, Loop

    def name: String = this match {
      case Block => "block"
      case Loop  => "loop"
    }
  }

  enum Status derives CanEqual {
    case NotExecuted
    case Withheld(reason: String)
    case Executed(timing: Timing)
  }

  case class Member(address: Long, text: Option[String], issues: Long)

  case class Timing(block: PipelineSimulator.Block, unknownPipes: Vec[Long])

  case class Region(label: String, kind: Kind, kernel: String, members: Vec[Member], status: Status)

  private type Counted = (ProfileStream.Instruction, Profile.Counters)
  private type Lookup  = Map[(String, Long), Counted]
  private type Slot    = (Long, Option[Counted], Extent)

  private case class Span(kind: Kind, header: Int, blocks: Vec[Int], latches: Vec[Int])

  def hex(address: Long): String = s"0x${java.lang.Long.toHexString(address)}"

  def of(
      stream: ProfileStream,
      architecture: Architecture,
      placement: Option[PipelineSimulator.Placement] = None
  ): Either[String, BlockAnalysis] =
    prepared(stream, architecture).map(prepared =>
      BlockAnalysis(stream.graphs.flatMap(graph => regionsOf(prepared, graph, placement)))
    )

  /** The region of `stream` named `label`, simulated without the other regions. A region's timing depends only on that
    * region's instructions and issue counts, so leaving the rest unanalysed gives the same result for less work.
    */
  def region(
      stream: ProfileStream,
      architecture: Architecture,
      placement: Option[PipelineSimulator.Placement],
      label: String
  ): Either[String, Region] =
    prepared(stream, architecture).flatMap { prepared =>
      val spans = stream.graphs.flatMap(graph => spansOf(graph.controlFlow).map(span => (graph, span)))
      spans.find((graph, span) => labelOf(graph, span) == label) match {
        case Some((graph, span)) => Right(regionOf(prepared, graph, span, placement))
        case None                =>
          val known = spans.map((graph, span) => labelOf(graph, span)).mkString(", ")
          Left(s"no region $label, known regions: $known")
      }
    }

  private case class Prepared(profile: Profile, lookup: Lookup, footprints: Map[Long, Long])

  private def prepared(stream: ProfileStream, architecture: Architecture): Either[String, Prepared] =
    if (stream.graphs.isEmpty) Left("stream has no control flow graphs, so there are no blocks to analyse")
    else {
      val profile        = Profiler.run(stream, architecture)
      val lookup: Lookup = profile.instructions.flatMap { case (instruction, counters) =>
        instruction.address.map(address => (instruction.kernel.raw, address.raw) -> (instruction, counters))
      }.toMap
      Right(Prepared(profile, lookup, footprints(stream, architecture)))
    }

  /** The distinct bytes each instruction touched, from the lines its accesses named: its working set, where the
    * counters' byte totals add up on every execution.
    */
  private def footprints(stream: ProfileStream, architecture: Architecture): Map[Long, Long] = {
    val line = architecture.global.lineBytes.value.toLong
    val per  = mutable.HashMap.empty[Long, java.util.TreeMap[Long, Long]]
    stream.foreach(Touched(stream, per, line))
    per.view.mapValues { lines =>
      lines.entrySet().iterator().asScala.foldLeft(0L)((bytes, entry) =>
        bytes + (entry.getValue - entry.getKey + 1) * line
      )
    }.toMap
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private class Touched(
      stream: ProfileStream,
      per: mutable.HashMap[Long, java.util.TreeMap[Long, Long]],
      line: Long
  ) extends ProfileStream.Visitor {
    private var current                                  = Option.empty[Long]
    override def issue(issue: ProfileStream.Issue): Unit =
      current = stream.instructions(issue.instruction).address.map(_.raw)
    override def access(
        lane: Int >= 0,
        space: Space,
        kind: AccessKind,
        address: Long,
        bytes: Int >= 0,
        scalar: Boolean
    ): Unit =
      if (space != Space.Constant && bytes > 0) current.foreach { at =>
        touched(
          per.getOrElseUpdate(at, new java.util.TreeMap[Long, Long]()),
          address / line,
          (address + bytes - 1) / line
        )
      }
  }

  /** Adds the line range `first` to `last` to the disjoint ranges `lines`, merging every range it meets. */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def touched(lines: java.util.TreeMap[Long, Long], first: Long, last: Long): Unit = {
    var start = first
    var end   = last
    Option(lines.floorEntry(start)).foreach { below =>
      if (below.getValue >= start) {
        start = math.min(start, below.getKey)
        end = math.max(end, below.getValue)
        lines.remove(below.getKey)
      }
    }
    var next = Option(lines.ceilingEntry(start))
    while (next.exists(_.getKey <= end)) {
      next.foreach { entry =>
        end = math.max(end, entry.getValue)
        lines.remove(entry.getKey)
      }
      next = Option(lines.ceilingEntry(start))
    }
    lines.put(start, end)
  }

  private def spansOf(cfg: ControlFlowGraph): Vec[Span] =
    if (cfg.reducible) reducibleSpans(cfg) else componentSpans(cfg)

  private def reducibleSpans(cfg: ControlFlowGraph): Vec[Span] = {
    val loops =
      cfg.loops.map(loop => Span(Kind.Loop, loop.header, loop.body.sorted, loop.latches))
    val inLoop   = loops.flatMap(_.blocks).toSet
    val unlooped = cfg.blocks.indices.filterNot(inLoop.contains)
    val straight = Vec.from(unlooped.map(block => Span(Kind.Block, block, Vec(block), Vec.empty)))
    (loops ++ straight).sortBy(_.header)
  }

  private def componentSpans(cfg: ControlFlowGraph): Vec[Span] = {
    val predecessors = cfg.blocks.indices
      .flatMap(source => cfg.blocks(source).successors.map(target => target -> source))
      .groupMap(_._1)(_._2)
    val cycles = components(cfg).filter { component =>
      component.size > 1 || component.exists(block => cfg.blocks(block).successors.contains(block))
    }
    val cyclic = cycles.flatten.toSet
    val loops  = cycles.map { component =>
      val members = component.toVector.sorted
      val header  =
        if (component.contains(cfg.entry)) cfg.entry
        else
          members
            .find(block => predecessors.getOrElse(block, Seq.empty).exists(!component.contains(_)))
            .getOrElse(members.head)
      val closing = members.filter(block => cfg.blocks(block).successors.contains(header))
      val latches =
        if (closing.nonEmpty) closing
        else members.filter(block => cfg.blocks(block).successors.exists(target => component.contains(target)))
      Span(Kind.Loop, header, Vec.from(members), Vec.from(latches))
    }
    val straight = cfg.blocks.indices
      .filterNot(block => cyclic.contains(block))
      .map(block => Span(Kind.Block, block, Vec(block), Vec.empty))
    (loops ++ straight).sortBy(_.header)
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def components(cfg: ControlFlowGraph): Vec[Set[Int]] = {
    val count        = cfg.blocks.size
    val nodes        = cfg.blocks.indices.filter(block => cfg.reachable(block))
    val reachable    = Array.tabulate(count)(block => cfg.reachable(block))
    val successors   = Array.tabulate(count)(block => cfg.blocks(block).successors.toArray)
    val predecessors = Array.fill(count)(mutable.ArrayBuffer.empty[Int])
    successors.zipWithIndex.foreach((targets, source) => targets.foreach(target => predecessors(target) += source))
    val visited = Array.fill(count)(false)
    val order   = mutable.ArrayBuffer.empty[Int]
    nodes.foreach { start =>
      if (!visited(start)) {
        visited(start) = true
        val stack = mutable.ArrayBuffer((start, 0))
        while (stack.nonEmpty) {
          val (block, next) = stack(stack.size - 1)
          if (next < predecessors(block).size) {
            stack(stack.size - 1) = (block, next + 1)
            val target = predecessors(block)(next)
            if (!visited(target) && reachable(target)) {
              visited(target) = true
              stack += ((target, 0))
            }
          } else {
            order += block
            stack.remove(stack.size - 1)
          }
        }
      }
    }
    val assigned = Array.fill(count)(false)
    val found    = mutable.ArrayBuffer.empty[Set[Int]]
    order.reverse.foreach { start =>
      if (!assigned(start)) {
        val component = mutable.Set.empty[Int]
        val stack     = mutable.ArrayBuffer(start)
        assigned(start) = true
        while (stack.nonEmpty) {
          val block = stack.remove(stack.size - 1)
          component += block
          successors(block).foreach { target =>
            if (!assigned(target) && reachable(target)) {
              assigned(target) = true
              stack += target
            }
          }
        }
        found += component.toSet
      }
    }
    Vec.from(found.toVector)
  }

  private def labelOf(graph: ProfileStream.Graph, span: Span): String =
    s"${graph.kernel}/${span.kind.name}@${hex(graph.offsets(graph.controlFlow.blocks(span.header).first))}"

  private def regionsOf(
      prepared: Prepared,
      graph: ProfileStream.Graph,
      placement: Option[PipelineSimulator.Placement]
  ): Vec[Region] =
    spansOf(graph.controlFlow).map(span => regionOf(prepared, graph, span, placement))

  private def regionOf(
      prepared: Prepared,
      graph: ProfileStream.Graph,
      span: Span,
      placement: Option[PipelineSimulator.Placement]
  ): Region = {
    val lookup = prepared.lookup
    val cfg    = graph.controlFlow
    val slots  = span.blocks.flatMap(block => cfg.blocks(block).first to cfg.blocks(block).last).map { index =>
      val address = graph.offsets(index)
      val end     = if (index + 1 < graph.offsets.size) graph.offsets(index + 1) else address + 1
      (address, lookup.get((graph.kernel, address)), Extent(address, end))
    }
    val members = slots.map { case (address, entry, _) =>
      Member(address, entry.map(_._1.text), entry.fold(0L)(_._2.issues))
    }
    val closing        = span.latches.map(block => graph.offsets(cfg.blocks(block).last)).toSet
    val label          = labelOf(graph, span)
    val status: Status =
      if (!members.exists(_.issues > 0L)) Status.NotExecuted
      else timing(prepared, span.kind, slots, members, closing, placement)
        .fold(Status.Withheld(_), Status.Executed(_))
    Region(label, span.kind, graph.kernel, members, status)
  }

  private def timing(
      prepared: Prepared,
      kind: Kind,
      slots: Vec[Slot],
      members: Vec[Member],
      closing: Set[Long],
      placement: Option[PipelineSimulator.Placement]
  ): Either[String, Timing] = {
    val profile = prepared.profile
    val lowered = slots.map { case (address, entry, extent) =>
      opOf(
        profile.architecture,
        address,
        entry,
        closing.contains(address),
        extent,
        prepared.footprints.getOrElse(address, 0L)
      )
    }
    for {
      _     <- lowered.collectFirst { case Left(reason) => reason }.toLeft(())
      block <- simulated(profile, kind, members, lowered.collect { case Right(op) => op }, placement)
    } yield Timing(
      block,
      slots.zip(lowered).collect { case ((address, _, _), Right(op)) if op.pipe.isEmpty => address }
    )
  }

  /** The cost of an uneven region is the weighted sum of the steady states of the streams that keep the instructions
    * issued at least `count` times. The weights telescope from the recorded counts, so an instruction issued in a
    * fraction `f` of the entries adds `f` of its cost; an even region has one stream and keeps its old cost.
    */
  private[profile] def simulated(
      profile: Profile,
      kind: Kind,
      members: Vec[Member],
      ops: Vec[Op],
      placement: Option[PipelineSimulator.Placement],
      runner: Option[Vec[Op] => PipelineSimulator.Block] = None
  ): Either[String, PipelineSimulator.Block] = {
    def simulate(kept: Vec[Op]): PipelineSimulator.Block = {
      val stream = kind match {
        case Kind.Block => PipelineSimulator.Stream.once(kept)
        case Kind.Loop  => PipelineSimulator.Stream.repeat(kept)
      }
      PipelineSimulator.simulate(profile.architecture, profile.occupancy, stream, placement)
    }
    val run    = runner.getOrElse(simulate _)
    val counts = members.map(_.issues)
    val entry  = counts.head
    val levels = counts.distinct.sorted.reverse
    val runs   = levels.iterator
      .map(level => run(ops.zip(counts).collect { case (op, count) if count >= level => op }))
      .takeWhile(result => !result.cyclesPerIteration.isNaN)
      .toVector
    val cycles =
      if (runs.size < levels.size) Double.NaN
      else if (levels.size == 1) runs.head.cyclesPerIteration
      else {
        val weights = levels.zip(levels.tail :+ 0L).map { case (high, low) =>
          (high - low).toDouble / entry.toDouble
        }
        runs.zip(weights).map((result, weight) => result.cyclesPerIteration * weight).sum
      }
    if (cycles.isNaN)
      Left(s"the steady state did not settle within ${PipelineSimulator.SettleLimit} cycles")
    else
      Either.cond(
        cycles.isFinite && cycles > 0.0,
        runs.last.copy(cyclesPerIteration = cycles),
        "no finite positive cycle count"
      )
  }

  private def opOf(
      architecture: Architecture,
      address: Long,
      entry: Option[Counted],
      backEdge: Boolean,
      extent: Extent,
      footprint: Long
  ): Either[String, Op] =
    entry match {
      case None                          => Left(s"no profile entry at ${hex(address)}")
      case Some((instruction, counters)) =>
        for {
          schedule <- instruction.schedule.toRight(s"no schedule at ${hex(address)}")
          latency  <- latencyOf(architecture, address, instruction, counters, schedule, footprint)
        } yield {
          val barrier = architecture.barrierSync.filter(_ => instruction.text.startsWith("BAR"))
          val shared  = instruction.space.contains(Space.Shared)
          val drain   = architecture.barrierDrain.filter(_ => barrier.isDefined)
          val hold    = barrier.map(cost =>
            Architecture.Sourced(cost.value + drain.fold(0)(_.value), drain.fold(cost.source)(_.source))
          )
          Op(
            instruction.pipe,
            lanesOf(counters),
            instruction.use.reads ++ (if (shared) Vec("mio") else Vec.empty),
            instruction.use.writes ++ (if (barrier.isDefined) Vec("mio") else Vec.empty),
            hold.getOrElse(latency),
            1,
            Some(stallOf(schedule)),
            trafficOf(counters),
            backEdge,
            rate = NvidiaLatency.operandRate(architecture, instruction.text),
            span = Some(extent),
            units = instruction.use.units,
            barrier = barrier,
            wide =
              if (instruction.text.startsWith("BAR")) architecture.barrierSync
              else if (instruction.text.startsWith("SHFL")) Some(latency)
              else None,
            writeBarrier = schedule match {
              case Schedule.Encoded(_, write, _, _) => write.map(_.raw)
              case _                                => None
            },
            readBarrier = schedule match {
              case Schedule.Encoded(_, _, read, _) => read.map(_.raw)
              case _                               => None
            },
            waitMask = schedule match {
              case Schedule.Encoded(_, _, _, wait) => wait.raw
              case _                               => 0
            }
          )
        }
    }

  private def trafficOf(counters: Profile.Counters): Traffic = {
    val memory = counters.memory.filterNot { case ((space, _), m) => space == Space.Constant && m.nonUniform == 0L }
    val issues = math.max(1L, counters.issues).toDouble
    Traffic(
      sectors = memory.values.map(_.sectors).sum / issues,
      wavefronts = memory.values.map(_.wavefronts).sum / issues,
      loads = if (memory.keys.exists(_._2 == AccessKind.Read)) 1.0 else 0.0
    )
  }

  private def stallOf(schedule: Schedule): Architecture.Sourced[Int] = schedule match {
    case encoded: Schedule.Encoded =>
      val (from, basis) = ProfileReport.encodedPlanning
      Architecture.Sourced(encoded.plannedCycles, Architecture.Source.Inherited(from, basis))
    case estimated: Schedule.Estimated =>
      val (_, basis) = ProfileReport.modelledPlanning
      Architecture.Sourced(estimated.plannedCycles, Architecture.Source.Estimate(basis))
    case assumed: Schedule.Assumed =>
      val (_, basis) = ProfileReport.assumedPlanning
      Architecture.Sourced(assumed.plannedCycles, Architecture.Source.Estimate(basis))
  }

  /** The load-to-use latency of the nearest memory tier that holds `footprint`, the working set an instruction touched:
    * it fits the L1 cache, else the L2, else DRAM. A target whose table gives no cache sizes keeps the nearest tier.
    */
  private def globalTier(architecture: Architecture, footprint: Long): Architecture.Sourced[Double] = {
    val latency = architecture.latency
    val l1      = architecture.memory.flatMap(_.l1Bytes)
    val l2      = architecture.memory.map(_.l2Bytes)
    if (l1.isEmpty && l2.isEmpty) latency.global._1
    else if (l1.exists(_.value >= footprint)) latency.l1.getOrElse(latency.global._1)
    else if (l2.exists(_.value >= footprint)) latency.l2.getOrElse(latency.dram)
    else latency.dram
  }

  private def assumedTier(architecture: Architecture, space: Space): Architecture.Sourced[Double] = {
    val latency = if (space == Space.Shared) architecture.latency.shared
    else architecture.latency.l1.getOrElse(architecture.latency.global._1)
    Architecture.Sourced(
      latency.value,
      Architecture.Source.Estimate(
        s"a static view records no accesses; assumed a first-level hit at the ${latency.value} cycle latency of the target table"
      )
    )
  }

  private def memoryTier(
      architecture: Architecture,
      counters: Profile.Counters,
      footprint: Long
  ): Option[Architecture.Sourced[Double]] = {
    val shared        = counters.memory.keys.exists(_._1 == Space.Shared)
    val constantLoads = counters.memory.exists { case ((space, _), m) => space == Space.Constant && m.nonUniform > 0 }
    val scalar        = counters.memory.values.exists(_.scalar > 0L)
    val global        = counters.memory.exists { case ((space, _), m) => space == Space.Global && m.scalar == 0L }
    val scalarTier    = Option.when(scalar) {
      val fits = architecture.memory.flatMap(_.l1Bytes).forall(_.value >= footprint)
      if (fits) architecture.latency.scalar.getOrElse(architecture.latency.global._1)
      else globalTier(architecture, footprint)
    }
    val tiers = Vec(
      Option.when(shared)(architecture.latency.shared),
      scalarTier,
      Option.when(global || constantLoads)(globalTier(architecture, footprint))
    ).flatten
    tiers.maxByOption(_.value)
  }

  private def tableLatency(
      architecture: Architecture,
      instruction: ProfileStream.Instruction,
      counters: Profile.Counters,
      footprint: Long
  ): Option[Architecture.Sourced[Int]] = {
    def whole(latency: Architecture.Sourced[Double]) =
      Architecture.Sourced(math.round(latency.value).toInt, latency.source)
    val producer = NvidiaLatency.producer(instruction.text)
    val sm       = NvidiaLatency.sm(architecture)
    memoryTier(architecture, counters, footprint).map(whole(_))
      .orElse(for {
        sm      <- sm
        p       <- producer
        latency <- NvidiaLatency.measured(sm, p)
      } yield whole(latency))
      .orElse(for {
        sm      <- sm
        p       <- producer
        latency <- NvidiaLatency.inherited(sm, p)
      } yield whole(latency))
      .orElse(for {
        sm      <- sm
        p       <- producer
        latency <- NvidiaLatency.estimated(sm, p)
      } yield whole(latency))
      .orElse(for {
        sm      <- sm
        p       <- producer
        latency <- NvidiaLatency.fixed(sm, p)
      } yield latency)
      .orElse(instruction.pipe.flatMap(architecture.pipeLatency.get))
      .orElse(instruction.space.map(space => whole(assumedTier(architecture, space))))
  }

  private def latencyOf(
      architecture: Architecture,
      address: Long,
      instruction: ProfileStream.Instruction,
      counters: Profile.Counters,
      schedule: Schedule,
      footprint: Long
  ): Either[String, Architecture.Sourced[Int]] = tableLatency(architecture, instruction, counters, footprint) match {
    case Some(latency)                     => Right(latency)
    case None if variableLatency(schedule) => Left(s"variable latency at ${hex(address)} has no table latency")
    case None                              =>
      val source = Architecture.Source.Estimate("no table latency; the planned issue cycles as a floor")
      Right(Architecture.Sourced(schedule.plannedCycles, source))
  }

  private def variableLatency(schedule: Schedule): Boolean = schedule match {
    case Schedule.Encoded(_, barrier, _, _) => barrier.nonEmpty
    case _                                  => false
  }

  private def lanesOf(counters: Profile.Counters): Int =
    math.round(counters.activeLanes.toDouble / math.max(1L, counters.issues).toDouble).toInt
}

case class BlockAnalysis(regions: Vec[BlockAnalysis.Region]) {
  def select(label: Option[String]): Either[String, Vec[BlockAnalysis.Region]] = label match {
    case None       => Right(regions)
    case Some(name) =>
      val found = regions.filter(_.label == name)
      Either.cond(found.nonEmpty, found, s"no region $name, known regions: ${regions.map(_.label).mkString(", ")}")
  }
}
