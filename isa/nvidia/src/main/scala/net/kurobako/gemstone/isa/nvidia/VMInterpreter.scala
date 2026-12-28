package net.kurobako.gemstone.isa.nvidia

import VMExecution.*
import VMIR.*
import cats.syntax.all.*
import java.util.concurrent.atomic.AtomicReference
import net.kurobako.gemstone.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.constraint.auto.*
import net.kurobako.gemstone.profile.*
import net.kurobako.gemstone.vm.*
import net.kurobako.gemstone.vm.LaunchGeometry.*
import scala.collection.mutable
import scala.collection.mutable.ArrayBuffer
import scala.util.boundary
import scala.util.boundary.break

// seeded is called with allLanes but no shape, clusters with a shape but no allLanes, and seededClusters with both plus cooperative; the three callers pass different combinations
@SuppressWarnings(Array("bonsai:data-clump", "bonsai:duplicate-code"))
private[isa] object VMInterpreter {

  // The unit a cohort runs as: its identity follows it as it splits, parks and finishes, so a timeline can draw it.
  // A cohort in a partition runs apart from the other partitions of its warp until a barrier spans them.
  private case class Cohort(
      id: Int >= 0,
      pc: Pc,
      lanes: VMLaneMask,
      frame: VMFrame,
      partition: VMLaneMask = VMLaneMask.Empty,
      serialised: Boolean = false
  )
  private case class ClusterWaiting(cohort: Cohort, phase: Long, arrival: Boolean)

  /** Cluster barrier phases shared by the workgroups of one cluster, which a phase completes for once every live lane
    * of every member has arrived.
    */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private class ClusterSync {
    var phase                           = 0L
    var arrived                         = false
    var members: Vec[Phases]            = Vec.empty
    def completes(own: Phases): Boolean =
      if (members.isEmpty) own.arrival else members.exists(_.arrivals) && members.forall(_.arrival)
  }

  /** One workgroup's side of a [[ClusterSync]]: its lanes' arrivals and the cohorts waiting for a phase to complete. */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var", "scalafix:DisableSyntax.null"))
  private class Phases(laneCount: Int, live: () => VMLaneMask, val sync: ClusterSync, val name: String) {
    var race: GlobalRaceShadow.GroupRace | Null   = null
    lazy val waiting: ArrayBuffer[ClusterWaiting] = mutable.ArrayBuffer.empty[ClusterWaiting]
    lazy val lanePhase: Array[Long]               = Array.fill(laneCount)(-1L)
    lazy val waitedPhase: Array[Long]             = Array.fill(laneCount)(-1L)
    var arrived                                   = VMLaneMask.Empty

    def arrivals: Boolean = arrived.nonEmpty
    def arrival: Boolean  = arrived.intersect(live()) == live()

    /** Every member reached this phase's barrier: the cluster's workgroups are ordered, or the grid's epoch advances.
      */
    def passed(): Unit = {
      val groups = mutable.ArrayBuffer.empty[GlobalRaceShadow.GroupRace]
      sync.members.foreach(member => if (member.race != null) groups += member.race.nn)
      if (name == "grid") groups.foreach(_.gridBarrier()) else GlobalRaceShadow.order(groups.toSeq)
    }
  }

  // Frames compare by identity. From sm_70 a warp barrier is keyed by the kernel's frame, so it meets across calls.
  private enum BarrierKey derives CanEqual {
    case Workgroup(id: BarrierId)
    case Warp(base: WorkgroupLane.WarpBase, site: Option[Pc], frame: VMFrame, members: Long)
    case Convergence(base: WorkgroupLane.WarpBase, token: Long, frame: VMFrame)

    def describe: String = this match {
      case Workgroup(id)              => s"barrier $id"
      case Warp(base, site, frame, _) =>
        s"warp $base synchronisation ${site.fold(s"in ${frame.routine.name}")(pc => s"at ${frame.routine.name} pc $pc")}"
      case Convergence(base, token, frame) => s"warp $base convergence $token in ${frame.routine.name}"
    }
  }

  private case class Waiting(
      cohort: Cohort,
      key: BarrierKey,
      reduction: Option[BarrierReduction] = None,
      resumeOnArrival: Boolean = false
  )

  /** Cohorts ready to run in arrival order, at most one per frame and pc: a cohort arriving where one is already queued
    * joins its lanes. An index by frame and pc finds that cohort without scanning the queue, and a cohort taken from
    * the middle leaves an empty slot that is dropped when it reaches the head. The index is an open-addressing table
    * that deletes by shifting entries back, so steady-state adds and removals allocate nothing; it doubles only when
    * more cohorts are queued at once than ever before.
    */
  @SuppressWarnings(Array("scalafix:DisableSyntax.null", "scalafix:DisableSyntax.var"))
  private class ReadyQueue {
    private class Slot {
      var cohort: Cohort | Null = null
      var indexed               = true
      var pinned                = false
    }

    private val order  = mutable.ArrayDeque.empty[Slot]
    private val spare  = mutable.ArrayBuffer.empty[Slot]
    private var frames = 0
    private var count  = 0

    // a key is never zero because frame handles start at one, so zero marks a free entry
    private var keys  = Array.ofDim[Long](8)
    private var tags  = Array.ofDim[Int](8)
    private var slots = Array.ofDim[Slot | Null](8)
    private var shift = 61

    def size: Int         = count
    def isEmpty: Boolean  = count == 0
    def nonEmpty: Boolean = count != 0

    private def key(pc: Pc, frame: VMFrame): Long = {
      if (frame.readyId == 0) { frames += 1; frame.readyId = frames }
      (frame.readyId.toLong << 32) | (pc.toInt.toLong & 0xffffffffL)
    }

    // cohorts of different partitions at one pc stay apart, so a partition's tag is its first lane plus one
    private def tag(partition: VMLaneMask): Int = partition.headOption.fold(0)(_.raw + 1)

    private def home(at: Long): Int = ((at * 0x9e3779b97f4a7c15L) >>> shift).toInt

    /** The table position of the key and partition tag, or -1 when it is absent. */
    private def find(at: Long, tag: Int): Int = {
      val mask = keys.length - 1
      var i    = home(at)
      while (keys(i) != 0L && (keys(i) != at || tags(i) != tag)) i = (i + 1) & mask
      if (keys(i) != 0L) i else -1
    }

    private def place(at: Long, tag: Int, slot: Slot): Unit = {
      val mask = keys.length - 1
      var i    = home(at)
      while (keys(i) != 0L) i = (i + 1) & mask
      keys(i) = at
      tags(i) = tag
      slots(i) = slot
    }

    private def put(at: Long, tag: Int, slot: Slot): Unit = {
      if ((count + 1) * 2 > keys.length) {
        val oldKeys  = keys
        val oldTags  = tags
        val oldSlots = slots
        keys = Array.ofDim[Long](oldKeys.length * 2)
        tags = Array.ofDim[Int](oldKeys.length * 2)
        slots = Array.ofDim[Slot | Null](oldKeys.length * 2)
        shift -= 1
        var i = 0
        while (i < oldKeys.length) {
          if (oldKeys(i) != 0L) place(oldKeys(i), oldTags(i), oldSlots(i).nn)
          i += 1
        }
      }
      place(at, tag, slot)
    }

    /** Frees the table position, moving back the entries after it that probe through it. */
    private def erase(position: Int): Unit = {
      val mask = keys.length - 1
      var hole = position
      var next = (position + 1) & mask
      while (keys(next) != 0L) {
        if (((next - home(keys(next))) & mask) >= ((next - hole) & mask)) {
          keys(hole) = keys(next)
          tags(hole) = tags(next)
          slots(hole) = slots(next)
          hole = next
        }
        next = (next + 1) & mask
      }
      keys(hole) = 0L
      slots(hole) = null
    }

    private def fresh(cohort: Cohort, indexed: Boolean, pinned: Boolean): Slot = {
      val slot = if (spare.isEmpty) Slot() else spare.remove(spare.length - 1)
      slot.cohort = cohort
      slot.indexed = indexed
      slot.pinned = pinned
      slot
    }

    private def release(slot: Slot): Cohort = {
      val cohort = slot.cohort.nn
      if (slot.indexed) erase(find(key(cohort.pc, cohort.frame), tag(cohort.partition)))
      slot.cohort = null
      spare += slot
      count -= 1
      cohort
    }

    /** Queues the cohort, at the head when `first`, or adds its lanes to the cohort already queued at its pc in its
      * frame. A cohort that is `apart` does not join one already queued: that one issues first and this one follows. A
      * `pinned` cohort at the head issues next whatever the schedule would pick.
      */
    def add(cohort: Cohort, first: Boolean = false, apart: Boolean = false, pinned: Boolean = false): Unit = {
      val at        = key(cohort.pc, cohort.frame)
      val partition = tag(cohort.partition)
      val position  = find(at, partition)
      if (position < 0) {
        val queued = fresh(cohort, indexed = true, pinned)
        if (first) order.prepend(queued) else order += queued
        put(at, partition, queued)
        count += 1
      } else if (apart) {
        val queued = slots(position).nn
        val head   = fresh(queued.cohort.nn, indexed = true, pinned = true)
        queued.cohort = null
        slots(position) = head
        order.prepend(head)
        order.insert(1, fresh(cohort, indexed = false, pinned = true))
        count += 1
      } else {
        val queued   = slots(position).nn
        val existing = queued.cohort.nn
        queued.cohort = existing.copy(lanes = existing.lanes.union(cohort.lanes))
      }
    }

    private var ids    = Array.ofDim[Int](16)
    private var places = Array.ofDim[Int](16)

    /** Removes the pinned head when there is one, else the cohort with unit `following` when it is queued, and
      * otherwise the one the schedule picks. Without `independent` threads a warp stays in lockstep, so only the first
      * queued cohort of each warp can be chosen.
      */
    def choose(schedule: ConcurrencySchedule, following: Int, independent: Boolean): Cohort =
      if (count <= 1 || pinnedHead()) removeHead()
      else {
        if (ids.length < count) { ids = Array.ofDim[Int](count * 2); places = Array.ofDim[Int](count * 2) }
        var seen  = 0
        var found = -1
        var taken = 0
        var i     = 0
        while (i < order.size) {
          val queued = order(i).cohort
          if (queued ne null) {
            var warps = 0
            if (!independent) queued.lanes.foreachWarp((base, _) => warps |= 1 << (base >> 5))
            if ((warps & taken) == 0) {
              val unit: Int = queued.id
              ids(seen) = unit
              places(seen) = i
              if (unit == following) found = seen
              seen += 1
            }
            taken |= warps
          }
          i += 1
        }
        val choice = if (found >= 0) found else schedule.pick(ids, seen)
        removeAt(places(choice))
      }

    private def removeAt(target: Int): Cohort = {
      val slot   = order.remove(target)
      val cohort = release(slot)
      while (order.nonEmpty && (order.head.cohort eq null))
        spare += order.removeHead()
      cohort
    }

    private def pinnedHead(): Boolean = {
      while (order.nonEmpty && (order.head.cohort eq null)) spare += order.removeHead()
      order.nonEmpty && order.head.pinned
    }

    def removeHead(): Cohort = {
      var slot = order.removeHead()
      while (slot.cohort eq null) {
        spare += slot
        slot = order.removeHead()
      }
      release(slot)
    }

    /** Removes the cohort of the partition queued at the pc in the frame, or returns null when there is none. */
    def take(pc: Pc, frame: VMFrame, partition: VMLaneMask): Cohort | Null = {
      val position = find(key(pc, frame), tag(partition))
      if (position < 0) null
      else {
        val queued = slots(position).nn
        val cohort = queued.cohort
        queued.cohort = null
        erase(position)
        count -= 1
        cohort
      }
    }

    def cohorts: Iterable[Cohort] = order.map(_.cohort).collect { case cohort: Cohort => cohort }
  }

  private class Block(val laneCount: Int in 1 ~ 1024) {
    val workgroup: VMWorkgroup = VMWorkgroup(laneCount)
    val frames: VMFramePool    = VMFramePool(laneCount)
    val effects: VMWriteBuffer = VMWriteBuffer(laneCount.widen[Int > 0] * 4)

    def reset(): Unit = {
      workgroup.reset()
      workgroup.localInit = VMWorkgroup.NoLocalInit
      frames.reset()
      effects.clear()
    }
  }

  // Idle blocks are kept per processor and chosen by thread: one at least a warp wide and one narrower, so kernels that
  // launch narrow blocks between wide ones do not evict the wide block's storage. A slot hands a block to one borrower
  // at a time, and a reused block keeps only the storage its last workgroup needed.
  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  private val idle = Array.fill(sys.runtime.availableProcessors() * 2)(AtomicReference[Block | Null](null))

  private def slot(laneCount: Int in 1 ~ 1024): AtomicReference[Block | Null] =
    idle((PlatformConcurrency.threadId() % (idle.length / 2)).toInt * 2 + (if (laneCount < 32) 1 else 0))

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  private def borrow(laneCount: Int in 1 ~ 1024): Block = slot(laneCount).getAndSet(null) match {
    case block: Block if block.laneCount == laneCount =>
      block.reset()
      block
    case _ => Block(laneCount)
  }

  private def release(block: Block): Unit = slot(block.laneCount).set(block)

  // One idle cluster's blocks per processor, handed to one borrower at a time like the single-block slots.
  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  private val idleClusters = Array.fill(sys.runtime.availableProcessors())(AtomicReference[Vec[Block] | Null](null))

  private def clusterSlot: AtomicReference[Vec[Block] | Null] =
    idleClusters((PlatformConcurrency.threadId() % idleClusters.length).toInt)

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  private def borrow(laneCount: Int in 1 ~ 1024, size: Int): Vec[Block] = clusterSlot.getAndSet(null) match {
    case blocks: Vec[Block] if blocks.size == size && blocks.forall(_.laneCount == laneCount) =>
      blocks.foreach(_.reset())
      blocks
    case _ => Vec.fill(size)(Block(laneCount))
  }

  private def release(blocks: Vec[Block]): Unit = clusterSlot.set(blocks)

  /** Lays out `arguments` in the entry's parameter block. A longer argument contributes only its leading bytes. */
  def parameterBlock(entry: Entry, arguments: Map[NonEmpty[String], Argument]): Either[Fault, Array[Byte]] = {
    val bytes = Array.ofDim[Byte](entry.blockSize)
    val _     = entry.parameterBlock.copyToArray(bytes)
    entry.parameters.traverse_ { parameter =>
      arguments.get(parameter.name).toRight(Fault.InvalidRequest(s"missing kernel argument ${parameter.name}")).map(
        argument => argument.bytes.copyToArray(bytes, parameter.offset, parameter.widthBytes)
      )
    }.map(_ => bytes)
  }

  def execute(
      kernel: Kernel,
      geometry: LaunchGeometry,
      arguments: Map[NonEmpty[String], Argument],
      memory: AddressSpace,
      control: TaskControl = TaskControl(),
      workgroups: Workgroups = Workgroups.Sequential,
      dynamicSharedBytes: Int >= 0 = 0,
      cluster: Option[Dimensions] = None,
      cooperative: Boolean = false,
      heap: Option[HeapRegion] = None,
      handler: Event => Either[Fault, Unit] = _ => Right(()),
      schedule: ConcurrencySchedule = ConcurrencySchedule.Fixed,
      stackBytes: Int >= 0 = 0
  ): Either[Fault, Unit] =
    parameterBlock(kernel.entry, arguments).flatMap { block =>
      val device = VMDevice(
        DeviceHeap(memory),
        control,
        workgroups,
        handler = handler,
        heap = heap,
        schedule = schedule,
        stackBytes = stackBytes
      )
      device.observer.observed(_.launched(resources(kernel, geometry.groupVolume, dynamicSharedBytes.widen[Long >= 0])))
      launch(kernel, geometry, block, device, dynamicSharedBytes, cluster, cooperative)
    }

  def resources(kernel: Kernel, workgroupLanes: Int > 0, dynamicSharedBytes: Long >= 0): KernelResources =
    KernelResources(
      workgroupLanes = workgroupLanes,
      subgroupSize = 32,
      registersPerLane = kernel.registersPerLane,
      sharedBytes = kernel.staticSharedBytes + dynamicSharedBytes
    )

  /** The cluster shape a launch runs with: the launch's own, which must agree with any the kernel requires. */
  def clusterShape(kernel: Kernel, geometry: LaunchGeometry, requested: Option[Dimensions])
      : Either[Fault, Option[Dimensions]] = {
    val shape = requested.orElse(kernel.cluster)
    shape match {
      case Some(dimensions) if kernel.cluster.exists(_ != dimensions) =>
        Left(Fault.InvalidConfiguration(s"cluster shape $dimensions differs from the kernel's ${kernel.cluster.get}"))
      case Some(dimensions)
          if Axis.values.exists(axis => axis.select(geometry.groupCount).raw % axis.select(dimensions) != 0) =>
        Left(Fault.InvalidConfiguration(s"grid ${geometry.groupCount} is not a whole number of $dimensions clusters"))
      case Some(dimensions) if dimensions.x.raw * dimensions.y * dimensions.z > ClusterLimit =>
        Left(Fault.InvalidConfiguration(s"clusters are limited to $ClusterLimit workgroups, found $dimensions"))
      case _ => Right(shape)
    }
  }

  /** The most workgroups a cluster may hold, as the non-portable cluster size limit allows. */
  val ClusterLimit: Int = 16

  private val launchGrid: VMContext.Launch = launch(_, _, _, _, _)

  /** Runs every workgroup of one launch, including device-side launches sharing the parent's heap. */
  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  def launch(
      kernel: Kernel,
      geometry: LaunchGeometry,
      parameterBlock: Array[Byte],
      device: VMDevice,
      dynamicSharedBytes: Int >= 0,
      cluster: Option[Dimensions] = None,
      cooperative: Boolean = false
  ): Either[Fault, Unit] = {
    val scoped  = device.copy(control = device.control.scoped())
    val checked = scoped.control.races.fold(scoped)(monitor =>
      scoped.copy(globalRaces =
        GlobalRaceShadow(
          monitor,
          kernel.name.raw,
          scoped.memory,
          math.min(geometry.groupTotal, Int.MaxValue.toLong).toInt
        )
      )
    )
    val result = launchChecked(kernel, geometry, parameterBlock, checked, dynamicSharedBytes, cluster, cooperative)
    checked.globalRaces match {
      case null                     => ()
      case shadow: GlobalRaceShadow => shadow.close()
    }
    result
  }

  private def launchChecked(
      kernel: Kernel,
      geometry: LaunchGeometry,
      parameterBlock: Array[Byte],
      device: VMDevice,
      dynamicSharedBytes: Int >= 0,
      cluster: Option[Dimensions],
      cooperative: Boolean
  ): Either[Fault, Unit] =
    for {
      laneCount <- geometry.groupVolume.refine[Int in 1 ~ 1024]
        .left.map(_ =>
          Fault.InvalidConfiguration(s"workgroups are limited to 1024 lanes, found ${geometry.groupVolume}")
        )
      shape <- clusterShape(kernel, geometry, cluster)
      routine = kernel.entry.routine
      _ <- Either.cond(
        kernel.stackTop - routine.staticBytes - routine.dynamicBytes >= kernel.localWindow.origin,
        (),
        Fault.OutOfResources(s"the frame of ${routine.name} exceeds the local memory window")
      )
      allLanes = VMLaneMask.all(laneCount)
      log      = PrintLog()
      _ <- shape match {
        case Some(dimensions) if dimensions != Dimensions.One =>
          if (cooperative || device.schedule.seeded)
            seededClusters(
              kernel,
              geometry,
              dimensions,
              parameterBlock,
              device,
              dynamicSharedBytes,
              allLanes,
              log,
              cooperative
            )
          else clusters(kernel, geometry, dimensions, parameterBlock, device, dynamicSharedBytes, log)
        case _ if cooperative            => resident(kernel, geometry, parameterBlock, device, dynamicSharedBytes, log)
        case _ if device.schedule.seeded =>
          seeded(kernel, geometry, shape, parameterBlock, device, dynamicSharedBytes, allLanes, log)
        case _ =>
          Dispatch.forEachGroup(geometry, device.workgroups, () => device.control.cancel()) { (index, group, pace) =>
            val block = borrow(laneCount)
            try {
              val result = Execution(
                kernel,
                geometry,
                group,
                liveLanes(geometry, group, allLanes),
                parameterBlock,
                device,
                dynamicSharedBytes,
                block,
                shape,
                pace = pace
              ).run().left.map(_.at(Fault.Location(kernel.name, None, None, Some(group), None)))
              log.add(index, block.workgroup.prints)
              result
            } finally release(block)
          }
      }
      _ <- log.flush(device.handler)
    } yield ()

  /** Runs every workgroup of a seeded launch on this thread, a sweep giving each unfinished group one slice in an order
    * the launch schedule picks, so one group spinning on memory cannot starve the group it waits for.
    */
  private def tooManyOnOneThread(count: Long, kind: String): Fault =
    Fault.InvalidRequest(s"$count $kind cannot run on one thread")

  private def seeded(
      kernel: Kernel,
      geometry: LaunchGeometry,
      shape: Option[Dimensions],
      parameterBlock: Array[Byte],
      device: VMDevice,
      dynamicSharedBytes: Int >= 0,
      allLanes: VMLaneMask,
      log: PrintLog
  ): Either[Fault, Unit] =
    geometry.groupTotal.refine[Long in 1L ~ 2147483647L].left.map(_ =>
      tooManyOnOneThread(geometry.groupTotal, "workgroups")
    ).flatMap { count =>
      val laneCount = geometry.groupVolume.unsafe[Int in 1 ~ 1024]
      val spare     = mutable.ArrayDeque.empty[Block]
      sweep[Block](
        kernel,
        count.toInt,
        Residents.Window,
        "seeded workgroups wait on one another",
        device.schedule.forLaunch
      )(
        index => {
          val block = spare.removeLastOption().fold(Block(laneCount)) { block => block.reset(); block }
          val group = geometry.groupCoordinates(index.toLong.unsafe[Long >= 0])
          (
            block,
            Execution(
              kernel,
              geometry,
              group,
              liveLanes(geometry, group, allLanes),
              parameterBlock,
              device,
              dynamicSharedBytes,
              block,
              shape
            )
          )
        },
        (index, block) => {
          log.add(index.toLong, block.workgroup.prints)
          spare += block
        }
      )
    }

  /** The clusters of a launch of `geometry` whose clusters are `shape`. */
  private def clusterCount(geometry: LaunchGeometry, shape: Dimensions): Dimensions = Dimensions(
    (geometry.groupCount.x.raw / shape.x).unsafe[Int > 0],
    (geometry.groupCount.y.raw / shape.y).unsafe[Int > 0],
    (geometry.groupCount.z.raw / shape.z).unsafe[Int > 0]
  )

  /** The CTAs of one cluster of `shape`. */
  private def clusterSize(shape: Dimensions): Int = shape.x.raw * shape.y.raw * shape.z.raw

  /** The cluster coordinates of each rank of a cluster `shape`, at `origin`. */
  private def clusterGroups(origin: Coordinates, shape: Dimensions, size: Int): Vec[Coordinates] =
    Vec.tabulate(size) { rank =>
      Coordinates(
        (origin.x.raw * shape.x.raw + rank                 % shape.x.raw).unsafe[Int >= 0],
        (origin.y.raw * shape.y.raw + (rank / shape.x.raw) % shape.y.raw).unsafe[Int >= 0],
        (origin.z.raw * shape.z.raw + rank / (shape.x.raw * shape.y.raw)).unsafe[Int >= 0]
      )
    }

  /** Points a cluster's blocks at one another and readies the CTA-pair allocation mbarrier. */
  private def clusterSetup(kernel: Kernel, blocks: Vec[Block]): Unit = {
    val shared: Array[VMWorkgroup | Null] = Array.from(blocks.map(_.workgroup))
    blocks.zipWithIndex.foreach { (block, rank) =>
      block.workgroup.cluster = shared
      block.workgroup.clusterRank = rank
      // The driver readies the reserved mbarrier ptxas's CTA-pair tcgen05.alloc hands the address over with: the even
      // CTA's has completed its first phase, so it allocates at once, and the odd CTA's awaits the hand-over.
      kernel.pairAllocationBarrier.foreach { offset =>
        MBarrier.create(1L).foreach { barrier =>
          if (rank % 2 == 0) { val _ = barrier.arrive(count = 1L, expectedBytes = 0L) }
          block.workgroup.mbarriers(VMAddressSpace.SharedBase + offset) = barrier
        }
      }
    }
  }

  /** Runs every cluster's workgroups on this thread, retaining cluster addressing and sweeping all members together. A
    * cooperative grid shares one driver workspace and grid barrier across all of its clusters.
    */
  private def seededClusters(
      kernel: Kernel,
      geometry: LaunchGeometry,
      shape: Dimensions,
      parameterBlock: Array[Byte],
      device: VMDevice,
      dynamicSharedBytes: Int >= 0,
      allLanes: VMLaneMask,
      log: PrintLog,
      cooperative: Boolean
  ): Either[Fault, Unit] = {
    val launchDevice =
      if (cooperative) device.memory.allocate(GridWorkspaceBytes).map(block => device.copy(gridWorkspace = block.raw))
      else Right(device)
    launchDevice.flatMap { launchDevice =>
      val gridSync  = ClusterSync()
      val laneCount = geometry.groupVolume.unsafe[Int in 1 ~ 1024]
      val count     = clusterCount(geometry, shape)
      val size      = clusterSize(shape)
      LaunchGeometry.forLaunch(geometry.groupSize, count).left.map(Fault.InvalidRequest(_)).flatMap { grid =>
        grid.groupTotal.refine[Long in 1L ~ 2147483647L].left.map(_ =>
          tooManyOnOneThread(grid.groupTotal, "clusters")
        ).flatMap { total =>
          val window   = if (cooperative) total.toInt * size else math.max(size, Residents.Window / size * size)
          val building = mutable.HashMap.empty[Int, (Vec[Block], Vec[Execution])]
          def build(index: Int): (Vec[Block], Vec[Execution]) = {
            val origin = grid.groupCoordinates(index.toLong.unsafe[Long >= 0])
            val blocks = Vec.tabulate(size)(_ => Block(laneCount))
            val sync   = ClusterSync()
            val groups = clusterGroups(origin, shape, size)
            clusterSetup(kernel, blocks)
            val members = groups.zip(blocks).map((group, block) =>
              Execution(
                kernel,
                geometry,
                group,
                liveLanes(geometry, group, allLanes),
                parameterBlock,
                launchDevice,
                dynamicSharedBytes,
                block,
                Some(shape),
                sync,
                gridSync = gridSync
              )
            )
            sync.members = members.map(_.clusterPhases)
            (blocks, members)
          }
          sweep[Block](
            kernel,
            total.toInt * size,
            window,
            "seeded cluster workgroups wait on one another",
            launchDevice.schedule.forLaunch
          )(
            member => {
              val unit = building.getOrElseUpdate(member / size, build(member / size))
              if (member % size == size - 1) building.remove(member / size)
              (unit._1(member % size), unit._2(member % size))
            },
            (member, block) => log.add(member.toLong, block.workgroup.prints)
          )
        }
      }
    }
  }

  // Steps each member between checks for cluster barrier phases that others completed.
  private val ClusterSlice = 64

  /** Runs each cluster's workgroups together on one thread, sharing their shared memory and cluster barrier. */
  private def clusters(
      kernel: Kernel,
      geometry: LaunchGeometry,
      shape: Dimensions,
      parameterBlock: Array[Byte],
      device: VMDevice,
      dynamicSharedBytes: Int >= 0,
      log: PrintLog
  ): Either[Fault, Unit] = {
    val laneCount = geometry.groupVolume.unsafe[Int in 1 ~ 1024]
    val allLanes  = VMLaneMask.all(laneCount)
    val count     = clusterCount(geometry, shape)
    val size      = clusterSize(shape)
    LaunchGeometry.forLaunch(geometry.groupSize, count).left.map(Fault.InvalidRequest(_)).flatMap { grid =>
      Dispatch.forEachGroup(grid, device.workgroups, () => device.control.cancel()) { (index, origin, pace) =>
        val blocks = borrow(laneCount, size)
        try {
          val sync   = ClusterSync()
          val groups = clusterGroups(origin, shape, size)
          clusterSetup(kernel, blocks)
          val members = groups.zip(blocks).map((group, block) =>
            Execution(
              kernel,
              geometry,
              group,
              liveLanes(geometry, group, allLanes),
              parameterBlock,
              device,
              dynamicSharedBytes,
              block,
              Some(shape),
              sync,
              pace
            )
          )
          sync.members = members.map(_.clusterPhases)
          val result = interleave(
            kernel,
            members,
            "cluster members wait on one another",
            device.schedule.forWorkgroup(origin)
          )
          log.add(index, blocks.flatMap(_.workgroup.prints))
          result
        } finally release(blocks)
      }
    }
  }

  // Bytes of the workspace the driver hands a cooperative grid, whose second word is the grid barrier.
  private val GridWorkspaceBytes: Int > 0 = 256

  /** Runs every workgroup of a cooperative launch resident at once on one thread, so each can wait on the others. */
  private def resident(
      kernel: Kernel,
      geometry: LaunchGeometry,
      parameterBlock: Array[Byte],
      device: VMDevice,
      dynamicSharedBytes: Int >= 0,
      log: PrintLog
  ): Either[Fault, Unit] = {
    val laneCount = geometry.groupVolume.unsafe[Int in 1 ~ 1024]
    val allLanes  = VMLaneMask.all(laneCount)
    device.memory.allocate(GridWorkspaceBytes).flatMap { workspace =>
      val cooperative = device.copy(gridWorkspace = workspace.raw)
      val sync        = ClusterSync()
      val groups      =
        Vec.tabulate(geometry.groupTotal.toInt)(index => geometry.groupCoordinates(index.toLong.unsafe[Long >= 0]))
      val blocks  = groups.map(_ => Block(laneCount))
      val members = groups.zip(blocks).map((group, block) =>
        Execution(
          kernel,
          geometry,
          group,
          liveLanes(geometry, group, allLanes),
          parameterBlock,
          cooperative,
          dynamicSharedBytes,
          block,
          gridSync = sync
        )
      )
      sync.members = members.map(_.gridPhases)
      val result = interleave(
        kernel,
        members,
        "resident workgroups wait on one another",
        device.schedule.forLaunch
      )
      blocks.zipWithIndex.foreach((block, index) => log.add(index.toLong, block.workgroup.prints))
      result
    }
  }

  /** Steps each of `members` in turn until all finish, failing when a full sweep advances none. A seeded schedule picks
    * the order of each sweep, but every unfinished member still takes one slice per sweep.
    */
  private def interleave(
      kernel: Kernel,
      members: Vec[Execution],
      stuck: String,
      schedule: ConcurrencySchedule
  ): Either[Fault, Unit] =
    sweep[Unit](kernel, members.size, members.size, stuck, schedule)(index => ((), members(index)), (_, _) => ())

  /** As [[interleave]] for a launch that admits its members in index order as earlier ones finish, so no more than
    * `window` are resident, and hands each finished member's `R` back to `retire`.
    */
  private def sweep[R](kernel: Kernel, total: Int, window: Int, stuck: String, schedule: ConcurrencySchedule)(
      admit: Int => (R, Execution),
      retire: (Int, R) => Unit
  ): Either[Fault, Unit] =
    Residents.interleave[(R, Execution)](total, window, schedule)(
      index => {
        val member = admit(index)
        member._2.begin()
        Right(member)
      },
      (_, member) => {
        val execution = member._2
        val runnable  = execution.runnable
        execution.slice().left.map(execution.fault).map(_ => runnable || execution.runnable)
      },
      _._2.finished,
      (index, member) => retire(index, member._1),
      members => {
        val waits = members.flatMap(_._2.describeWaits).distinct.sorted
        Fault.Hang(s"execution deadlocked: ${kernel.name}: ${if (waits.nonEmpty) waits.mkString(", ") else stuck}")
      }
    )

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def liveLanes(geometry: LaunchGeometry, group: Coordinates, allLanes: VMLaneMask): VMLaneMask =
    if (geometry.isFull(group)) allLanes
    else {
      val live            = VMLaneMask.Builder()
      var start: Int >= 0 = 0
      while (start < geometry.groupVolume) {
        val count = math.min(64, geometry.groupVolume.raw - start).unsafe[Int in 1 ~ 64]
        val bits  = geometry.liveLanes(group, start, count)
        (0 until count).foreach(bit =>
          if (((bits >>> bit) & 1L) != 0L) live.add(WorkgroupLane.fromIndex(start.raw + bit))
        )
        start += 64
      }
      live.result()
    }

  private def warpMemberMask(instruction: Instruction): Option[Value] = instruction match {
    case Instruction.Shuffle(memberMask = memberMask)         => Some(memberMask)
    case Instruction.VoteBallot(memberMask = memberMask)      => Some(memberMask)
    case Instruction.Elect(_, _, memberMask)                  => Some(memberMask)
    case Instruction.WarpMatch(memberMask = memberMask)       => Some(memberMask)
    case Instruction.WarpReduceFloat(memberMask = memberMask) => Some(memberMask)
    case Instruction.VotePredicate(memberMask = memberMask)   => Some(memberMask)
    case Instruction.WarpReduce(memberMask = memberMask)      => Some(memberMask)
    // .sync.aligned forms run once all of a warp's live lanes reach them
    case _: (Instruction.Tensor | Instruction.TensorMemoryAllocate | Instruction.TensorMemoryDeallocate |
          Instruction.TensorMemoryLoad | Instruction.TensorMemoryStore) | Instruction.TensorMemoryRelinquish =>
      Some(Value.Immediate(0xffffffffL))
    case _ => None
  }

  private def warpgroupWide(instruction: Instruction): Boolean = instruction match {
    case Instruction.Tensor(Matrix.Operation.WarpgroupMultiply(_, _, _, _, _, _, _, _)) => true
    case _                                                                              => false
  }

  /** A warp collective as the `shared` instruction that every site with its qualifiers runs: each lane passes the mask
    * and `operands` in registers from 0 and its vote in predicate 0, and takes `results` and `flags` back.
    */
  private case class Exchange(
      shared: Instruction,
      memberMask: Value,
      operands: Vec[Value] = Vec.empty,
      voter: Option[(Predicate, Boolean)] = None,
      results: Vec[(Register, Register)] = Vec.empty,
      flags: Vec[(Predicate, Predicate)] = Vec.empty
  )

  private case class Site(cohort: Cohort, issued: PredicatedInstruction, exchange: Exchange)

  private def exchange(instruction: Instruction): Option[Exchange] = {
    val mask   = Value.Register(Register(0))
    val first  = Value.Register(Register(1))
    val second = Value.Register(Register(2))
    val third  = Value.Register(Register(3))
    val result = Register(4)
    val vote   = Predicate(0)
    val flag   = Predicate(1)
    instruction match {
      case Instruction.Shuffle(mode, destination, validity, source, lane, clamp, memberMask, width) =>
        Some(Exchange(
          Instruction.Shuffle(mode, result, Some(flag), first, second, third, mask, width),
          memberMask,
          operands = Vec(source, lane, clamp),
          results = Vec(destination -> result),
          flags = Vec.from(validity.map(_ -> flag))
        ))
      case Instruction.VoteBallot(destination, predicate, memberMask, negated) =>
        Some(Exchange(
          Instruction.VoteBallot(result, vote, mask),
          memberMask,
          voter = Some(predicate -> negated),
          results = Vec(destination -> result)
        ))
      case Instruction.VotePredicate(destination, predicate, memberMask, operation, negated) =>
        Some(Exchange(
          Instruction.VotePredicate(flag, vote, mask, operation),
          memberMask,
          voter = Some(predicate -> negated),
          flags = Vec(destination -> flag)
        ))
      case Instruction.WarpMatch(destination, predicate, source, memberMask, width, all) =>
        Some(Exchange(
          Instruction.WarpMatch(Some(result), Some(flag), first, mask, width, all),
          memberMask,
          operands = Vec(source),
          results = Vec.from(destination.map(_ -> result)),
          flags = Vec.from(predicate.map(_ -> flag))
        ))
      case Instruction.WarpReduce(destination, source, memberMask, operation, width) =>
        Some(Exchange(
          Instruction.WarpReduce(result, first, mask, operation, width),
          memberMask,
          operands = Vec(source),
          results = Vec(destination -> result)
        ))
      case Instruction.WarpReduceFloat(destination, source, memberMask, maximum, absolute, propagateNaN) =>
        Some(Exchange(
          Instruction.WarpReduceFloat(result, first, mask, maximum, absolute, propagateNaN),
          memberMask,
          operands = Vec(source),
          results = Vec(destination -> result)
        ))
      case _ => None
    }
  }

  private def inFunction(fault: Fault, name: NonEmpty[String]): Fault = fault match {
    case Fault.Memory(detail)             => Fault.Memory(s"$name: $detail")
    case Fault.Backend(detail)            => Fault.Backend(s"$name: $detail")
    case Fault.IllegalInstruction(detail) => Fault.IllegalInstruction(s"$name: $detail")
    case Fault.Trap(detail)               => Fault.Trap(s"$name: $detail")
    case Fault.Misaligned(detail)         => Fault.Misaligned(s"$name: $detail")
    case other                            => other
  }

  // Cohort and barrier state model the SIMT machine directly; the first fault ends the workgroup.
  @SuppressWarnings(Array("scalafix:DisableSyntax.null", "scalafix:DisableSyntax.var"))
  private class Execution(
      kernel: Kernel,
      geometry: LaunchGeometry,
      group: Coordinates,
      initialLive: VMLaneMask,
      parameterBlock: Array[Byte],
      device: VMDevice,
      dynamicSharedBytes: Int >= 0,
      block: Block,
      cluster: Option[Dimensions] = None,
      sync: ClusterSync = ClusterSync(),
      pace: Pace = Pace.Free,
      gridSync: ClusterSync = ClusterSync()
  ) extends VMLane.Undefined {
    private val workgroup   = block.workgroup
    private val effects     = block.effects
    private val sharedBytes = math.min(kernel.staticSharedBytes.raw + dynamicSharedBytes.raw, Int.MaxValue.toLong).toInt
    private val races: SharedRaceShadow | Null =
      device.control.races.map(
        SharedRaceShadow(_, kernel.name.raw, group, sharedBytes, 32, block.laneCount.raw, kernel.independentThreads)
      ).orNull
    workgroup.races = races
    private val groupRace: GlobalRaceShadow.GroupRace | Null = device.globalRaces match {
      case null                     => null
      case shadow: GlobalRaceShadow =>
        val count  = geometry.groupCount
        val linear = group.x.raw + count.x.raw.toLong * (group.y.raw + count.y.raw.toLong * group.z.raw)
        val shape  = cluster.getOrElse(Dimensions.One)
        val inside = cluster.map { _ =>
          val across = (count.x.raw / shape.x.raw).toLong
          val rows   = (count.y.raw / shape.y.raw).toLong
          (group.x.raw / shape.x.raw) + across * ((group.y.raw / shape.y.raw) + rows * (group.z.raw / shape.z.raw))
        }
        shadow.group(linear.toInt, group, inside.fold(-1)(_.toInt))
    }
    @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
    private val init: InitShadow | Null = device.control.strict match {
      case None          => null
      case Some(monitor) => InitShadow(monitor, kernel.name.raw, group, "shared", sharedBytes)
    }
    workgroup.init = init
    workgroup.localWindow = kernel.localWindow
    device.control.strict match {
      case None          => ()
      case Some(monitor) =>
        workgroup.localInit = Array.fill(workgroup.laneCount.raw)(
          SparseInitShadow(monitor, kernel.name.raw, group, "local", VMAddressSpace.LocalLimit)
        )
    }
    private val globalInit: GlobalInitCheck | Null =
      GlobalInitCheck(device.control.strict, device.memory, kernel.name.raw, group)
    private val observing                         = device.observer != null
    private val checking: VMLane.Undefined | Null =
      if (device.control.strict.isDefined && kernel.isaName.raw == "PTX") this else null
    private val root = VMFrame.entry(
      kernel,
      device.stackBytes,
      block.frames.acquire(kernel.entry.routine, observing, checking),
      initialLive
    )
    private val context = VMContext(
      kernel,
      geometry,
      group,
      workgroup,
      device,
      dynamicSharedBytes,
      effects,
      root,
      launchGrid,
      cluster.getOrElse(Dimensions.One),
      cluster.nonEmpty,
      races,
      groupRace,
      init,
      device.control.strict.orNull,
      globalInit
    )
    context.spin = SpinWatch((workgroup.laneCount + 31) >> 5, pace)

    def undefined(lane: WorkgroupLane, register: Register): Unit =
      context.finding(
        StrictMonitor.Kind.UninitialisedRegister,
        lane,
        context.frame,
        context.pc,
        s"${context.frame.routine.describeRegister(register)} was read before any write defined it"
      )
    private val schedule     = device.schedule.forWorkgroup(group)
    private val seeded       = device.schedule.seeded
    private var following    = -1
    private var live         = initialLive
    private val ready        = ReadyQueue()
    private var runningAhead = false
    private var runAhead     = 0
    private var sleeping     = false
    private var idle         = 0
    private val asleep       = mutable.ArrayBuffer.empty[Cohort]
    private val stalledUnits = mutable.HashSet.empty[Int]
    private val barrierMasks = mutable.LinkedHashMap.empty[BarrierKey, VMLaneMask]
    private val operations   = mutable.LinkedHashMap.empty[BarrierKey, Option[Option[PredicateOperation]]]
    private val counts       = mutable.LinkedHashMap.empty[BarrierKey, Int]
    private var units        = 0

    // Waiting cohorts by barrier key, in arrival order within a key. Emptied lists are kept for the next key, and the
    // two scratch lists hold one release at a time.
    private val waiting      = mutable.HashMap.empty[BarrierKey, mutable.ArrayBuffer[Waiting]]
    private val spareWaiting = mutable.ArrayBuffer.empty[mutable.ArrayBuffer[Waiting]]
    private val resumed      = mutable.ArrayBuffer.empty[Waiting]
    private val released     = mutable.ArrayBuffer.empty[Waiting]

    val clusterPhases: Phases = Phases(workgroup.laneCount, () => live, sync, "cluster")
    val gridPhases: Phases    = Phases(workgroup.laneCount, () => live, gridSync, "grid")
    clusterPhases.race = groupRace
    gridPhases.race = groupRace

    private type Run = boundary.Label[Either[Fault, Unit]]

    private def fail(fault: Fault)(using Run): Nothing = break(Left(fault))

    /** A fresh identity for a unit of execution. A cohort that splits into several gives each part its own, so a
      * timeline can draw the diverging paths apart.
      */
    private def mintUnit(): Int >= 0 = {
      val id = units
      units += 1
      id.unsafe[Int >= 0]
    }

    /** The unit a cohort runs as, which the timeline follows as it splits, parks and finishes. */
    private def unit(cohort: Cohort, state: MachineUnit.State): MachineUnit =
      MachineUnit(group, cohort.id, cohort.lanes.size.widen[Int >= 0], state)

    private def observe(frame: VMFrame, cohort: Cohort, active: VMLaneMask, issue: Long)(using Run): Unit =
      device.observer.observed { observer =>
        val at = location(frame, cohort.pc, active)
        observer.instruction(at, View(frame, active, unit(cohort, MachineUnit.State.Running), issue, cohort.pc)) match {
          case Left(fault) => fail(fault.at(at))
          case Right(())   => ()
        }
      }

    /** A change in what a unit is doing, which the timeline records between the issues it surrounds. */
    private inline def transition(cohort: Cohort, inline kind: MachineEvent.Kind, inline at: Fault.Location): Unit =
      device.observer.observed { observer =>
        val event = kind
        observer.transition(MachineEvent(unit(cohort, event.state), event, device.control.issued(), Some(at)))
      }

    /** A unit whose lanes have all left the machine finishes. */
    private inline def retire(cohort: Cohort): Unit =
      transition(cohort, MachineEvent.Kind.Retired, location(cohort.frame, cohort.pc, cohort.lanes))

    private inline def resume(value: Waiting)(using Run): Unit = {
      transition(
        value.cohort,
        MachineEvent.Kind.Resumed,
        location(value.cohort.frame, value.cohort.pc, value.cohort.lanes)
      )
      advance(value.cohort, value.cohort.lanes)
    }

    private class View(frame: VMFrame, active: VMLaneMask, machine: MachineUnit, issue: Long, pc: Pc)
        extends CohortView {
      def function: NonEmpty[String]               = frame.routine.name
      def unit: MachineUnit                        = machine
      def issued: Long                             = issue
      def begins: Boolean                          = frame.routine.program.begins(pc)
      override def schedule: Option[Schedule]      = frame.routine.program.schedule(pc)
      override def pipe: Option[Pipe]              = Pipes.of(frame.routine.program.instructions(pc.toInt).instruction)
      def subgroupSize: Int > 0                    = 32
      def eachLane(each: (Int >= 0) => Unit): Unit = active.foreachLane(lane => each(lane.toInt.unsafe[Int >= 0]))
      def text: String                             = frame.routine.program.sourceText(pc).getOrElse {
        val issued = frame.routine.program.instructions(pc.toInt)
        val guard  = issued.predication.fold("") { predication =>
          val name = frame.routine.predicateNames.lift(predication.predicate.raw)
          s"@${if (predication.negated) "!" else ""}${name.getOrElse(s"p${predication.predicate.raw}")} "
        }
        s"$guard${issued.instruction}"
      }
      def registerNames: Vec[NonEmpty[String]]  = frame.routine.registerNames
      def predicateNames: Vec[NonEmpty[String]] = frame.routine.predicateNames
      def lanes: Vec[Int >= 0]                  = {
        val indices = Vec.newBuilder[Int >= 0]
        active.foreachLane(lane => indices += lane.toInt.unsafe[Int >= 0])
        indices.result()
      }
      def register(lane: Int >= 0, slot: Int >= 0): Long =
        frame.lanes(WorkgroupLane.fromIndex(lane)).register(Register(slot))
      def predicate(lane: Int >= 0, slot: Int >= 0): Option[Boolean] =
        frame.lanes(WorkgroupLane.fromIndex(lane)).predicate(Predicate(slot))
    }

    // A cohort executes its lanes together, so only a lone active lane identifies the faulting one.
    private def location(frame: VMFrame, pc: Pc, active: VMLaneMask): Fault.Location = Fault.Location(
      kernel.name,
      Some(frame.routine.name),
      frame.routine.program.source(pc),
      Some(group),
      active.positiveSize.filter(_ == 1).flatMap(_ => active.headOption).map(_.toInt.unsafe[Int >= 0])
    )

    private def check(result: Either[Fault, Unit])(using Run): Unit = result match {
      case Left(fault) => fail(fault)
      case _           => ()
    }

    private def enqueue(cohort: Cohort): Unit = {
      val lanes = cohort.lanes.intersect(live)
      if (lanes.nonEmpty) {
        val queued = if (lanes eq cohort.lanes) cohort else cohort.copy(lanes = lanes)
        if (sleeping) asleep += queued
        else ready.add(
          queued,
          first = queued.serialised || runningAhead,
          apart = runningAhead && joins(cohort),
          pinned = queued.serialised ||
            (runningAhead && seeded && cohort.frame.routine.program.uniformLiveAt(cohort.pc))
        )
      }
    }

    // each path to a convergence barrier issues its own synchronise, which the last to arrive releases
    private def joins(cohort: Cohort): Boolean =
      cohort.frame.routine.program.instructions.lift(cohort.pc.toInt).exists(_.instruction match {
        case Instruction.Convergence(_, ConvergenceAction.Synchronise) => true
        case _                                                         => false
      })

    private def advance(cohort: Cohort, lanes: VMLaneMask)(using Run): Unit =
      if (cohort.pc.toInt == Int.MaxValue) fail(Fault.Backend("program counter overflow"))
      else { stalledUnits.clear(); enqueue(cohort.copy(pc = Pc(cohort.pc.unwrap + 1), lanes = lanes)) }

    private def enterCall(
        cohort: Cohort,
        call: DeviceCall,
        parameters: Vec[Parameter],
        returnParameters: Vec[Parameter]
    )(using Run): Unit = {
      val function = call.function
      val caller   = cohort.frame
      if (parameters.size != function.parameters.size)
        fail(Fault.Backend(
          s"device function ${function.routine.name} expects ${function.parameters.size} parameters, found ${parameters.size}"
        ))
      if (returnParameters.size != function.returnParameters.size)
        fail(Fault.Backend(
          s"device function ${function.routine.name} returns ${function.returnParameters.size} parameters, found ${returnParameters.size}"
        ))
      val lanes = block.frames.acquire(function.routine, observing, checking)
      call.lanes.foreachLane { lane =>
        val source = caller.lanes(lane)
        val target = lanes(lane)
        var index  = 0
        while (index < parameters.size) {
          source.copyParameter(parameters(index), target, function.parameters(index))
          index += 1
        }
      }
      // Each frame has its own window, so pointers into a caller frame stay valid.
      val localBase = caller.localBottom - function.routine.staticBytes
      val bottom    = localBase - function.routine.dynamicBytes
      if (caller.depth + 1 >= VMAddressSpace.CallDepthLimit || bottom < kernel.localWindow.origin)
        fail(Fault.OutOfResources(s"call depth exceeds the local memory window at ${function.routine.name}"))
      val frame = VMFrame(
        function.routine,
        lanes,
        localBase,
        if (kernel.recursiveFloor) caller.localFloor else caller.localFloor.min(bottom),
        Some(VMFrame.Continuation(caller, cohort.pc, returnParameters, function.returnParameters)),
        call.lanes
      )
      enqueue(Cohort(mintUnit(), Pc.Entry, call.lanes, frame, cohort.partition))
    }

    private def synchroniseWarpInstruction(
        memberMask: Value,
        cohort: Cohort,
        acrossCalls: Boolean
    ): (VMLaneMask, VMLaneMask) = {
      context.frame = cohort.frame
      context.active = cohort.lanes
      var parkedWarp = -1
      var parked     = 0L
      val gathered   = if (acrossCalls) live else cohort.frame.live
      val runnable   = cohort.lanes.filterLanes { lane =>
        val expected = gathered.warpBits(lane.raw) & live.warpBits(lane.raw) & context.read(lane, memberMask)
        val missing  = expected & ~cohort.lanes.warpBits(lane.raw)
        missing == 0L || {
          if ((lane.raw & ~31) != parkedWarp) {
            parkedWarp = lane.raw & ~31
            parked = if (acrossCalls) convergingLanes.warpBits(lane.raw) else converging(cohort.frame, lane.raw)
          }
          (missing & ~parked) == 0L
        }
      }
      runnable -> cohort.lanes.subtract(runnable)
    }

    /** The lanes of `lane`'s warp in `frame` that wait at a convergence barrier, which a warp instruction never
      * gathers.
      */
    private def converging(frame: VMFrame, lane: Int): Long = if (barrierMasks.isEmpty) 0L
    else
      barrierMasks.foldLeft(0L) {
        case (bits, (BarrierKey.Convergence(base, _, owner), arrived))
            if base.raw == (lane & ~31) && (owner eq frame) =>
          bits | arrived.warpBits(lane)
        case (bits, _) => bits
      }

    private def synchroniseWarpgroupInstruction(cohort: Cohort): (VMLaneMask, VMLaneMask) = {
      val runnable = cohort.lanes.filterLanes { lane =>
        val first = lane & -Warpgroup.Lanes
        var base  = first
        var ready = true
        while (ready && base < first + Warpgroup.Lanes) {
          ready =
            (cohort.frame.live.warpBits(base) & live.warpBits(base) & ~cohort.lanes.warpBits(base) &
              ~converging(cohort.frame, base)) == 0L
          base += 32
        }
        ready
      }
      runnable -> cohort.lanes.subtract(runnable)
    }

    private def releasePhases()(using Run): Unit = {
      release(clusterPhases)
      release(gridPhases)
    }

    private def release(phases: Phases)(using Run): Unit = {
      val sync = phases.sync
      if (sync.arrived) {
        if (sync.completes(phases) && (phases.arrived.nonEmpty || sync.members.nonEmpty)) {
          sync.phase += 1L
          phases.passed()
          if (sync.members.isEmpty) phases.arrived = VMLaneMask.Empty
          else sync.members.foreach(_.arrived = VMLaneMask.Empty)
        }
        val pending  = phases.waiting.toVector
        val departed = mutable.LongMap.empty[VMLaneMask]
        pending.foreach { entry =>
          if (!entry.arrival) departed.update(
            entry.phase,
            departed.get(entry.phase).fold(entry.cohort.lanes)(_.union(entry.cohort.lanes))
          )
        }
        phases.waiting.clear()
        pending.foreach { entry =>
          val participants = if (entry.arrival) phases.arrived
          else departed.getOrElse(entry.phase, VMLaneMask.Empty)
          val released = entry.cohort.lanes.intersect(live).filterLanes { lane =>
            val warp = live.warpBits(lane.raw)
            if (entry.arrival && entry.phase < sync.phase) true
            else (entry.arrival || entry.phase < sync.phase) && (participants.warpBits(lane.raw) & warp) == warp
          }
          if (!entry.arrival) released.foreachLane(lane => phases.waitedPhase(lane.raw) = entry.phase)
          transition(
            entry.cohort,
            MachineEvent.Kind.Resumed,
            location(entry.cohort.frame, entry.cohort.pc, released)
          )
          advance(entry.cohort, released)
          val remaining = entry.cohort.lanes.intersect(live).subtract(released)
          if (remaining.nonEmpty) phases.waiting += entry.copy(cohort = entry.cohort.copy(lanes = remaining))
        }
      }
    }

    private def livePart(base: WorkgroupLane.WarpBase, frame: VMFrame, members: Long): Long =
      (members & 0xffffffffL) & frame.live.warpBits(base.raw) & live.warpBits(base.raw)

    private def convergingLanes: VMLaneMask = if (barrierMasks.isEmpty) VMLaneMask.Empty
    else
      barrierMasks.foldLeft(VMLaneMask.Empty) {
        case (bits, (BarrierKey.Convergence(_, _, _), arrived)) => bits.union(arrived)
        case (bits, _)                                          => bits
      }

    private def expected(key: BarrierKey): VMLaneMask = {
      def warp(base: WorkgroupLane.WarpBase, frame: VMFrame, members: Long): VMLaneMask =
        VMLaneMask.ofWarp(base.raw, livePart(base, frame, members))
      key match {
        case BarrierKey.Workgroup(_)                  => live.subtract(convergingLanes)
        case BarrierKey.Warp(base, _, frame, members) =>
          val held =
            if (kernel.independentThreads) convergingLanes.warpBits(base.raw) else converging(frame, base.raw)
          warp(base, frame, members & ~held)
        case BarrierKey.Convergence(base, token, frame) =>
          warp(base, frame, workgroup.convergenceMask(base, token))
      }
    }

    private def participants(key: BarrierKey, arrived: VMLaneMask): Option[VMLaneMask] = {
      val count = counts.getOrElse(key, 0)
      if (count > 0) {
        var selected = VMLaneMask.Empty
        var threads  = 0
        var warp     = 0
        while (warp < workgroup.laneCount && threads < count) {
          val members = live.warpBits(warp)
          if (arrived.warpBits(warp) != 0L && (arrived.warpBits(warp) & members) == members) {
            selected = selected.union(arrived.filterLanes(lane => (lane.raw & ~31) == warp))
            threads += 32
          }
          warp += 32
        }
        Option.when(threads == count)(selected)
      } else {
        val required = expected(key)
        Option.when(arrived.intersect(required) == required)(arrived)
      }
    }

    private def reduce(released: mutable.ArrayBuffer[Waiting])(using Run): Unit =
      released.view.flatMap(_.reduction).headOption.foreach { first =>
        var reduced = first.result.combination.contains(PredicateOperation.And)
        var count   = 0L
        released.foreach { waiter =>
          waiter.reduction.foreach { reduction =>
            context.frame = waiter.cohort.frame
            waiter.cohort.lanes.foreachLane { lane =>
              context.predicate(lane, reduction.predicate) match {
                case Left(fault) => fail(fault)
                case Right(set)  =>
                  val value = set != reduction.negated
                  if (value) count += 1L
                  reduced = reduction.result.combination match {
                    case Some(PredicateOperation.And) => reduced && value
                    case Some(PredicateOperation.Or)  => reduced || value
                    case Some(PredicateOperation.Xor) => reduced ^ value
                    case None                         => reduced
                  }
              }
            }
          }
        }
        released.foreach(waiter =>
          waiter.reduction.foreach(reduction =>
            reduction.result match {
              case BarrierResult.Combined(destination, _) =>
                waiter.cohort.lanes.foreachLane(lane =>
                  waiter.cohort.frame.lanes(lane).setPredicate(destination, reduced)
                )
              case BarrierResult.Count(destination) =>
                waiter.cohort.lanes.foreachLane(lane => waiter.cohort.frame.lanes(lane).setRegister(destination, count))
            }
          )
        )
      }

    private def park(value: Waiting): Unit = {
      val parked = waiting.getOrElse(value.key, null)
      if (parked != null) parked += value
      else {
        val fresh =
          if (spareWaiting.isEmpty) mutable.ArrayBuffer.empty[Waiting] else spareWaiting.remove(spareWaiting.length - 1)
        fresh += value
        waiting(value.key) = fresh
      }
    }

    private def canResume(value: Waiting, arrived: VMLaneMask): Boolean =
      value.resumeOnArrival && value.cohort.lanes.filterLanes { lane =>
        val members = live.warpBits(lane.raw)
        (arrived.warpBits(lane.raw) & members) != members
      }.isEmpty

    /** Moves the parked cohorts that resume on arrival to `resumed`, leaving the others in order. */
    private def takeResumable(parked: mutable.ArrayBuffer[Waiting], arrived: VMLaneMask): Unit = {
      var kept  = 0
      var index = 0
      while (index < parked.length) {
        val value = parked(index)
        if (canResume(value, arrived)) resumed += value
        else { parked(kept) = value; kept += 1 }
        index += 1
      }
      parked.dropRightInPlace(parked.length - kept)
    }

    /** Moves the parked cohorts with a participating lane to `released`, leaving the others in order. */
    private def takeParticipating(parked: mutable.ArrayBuffer[Waiting], participants: VMLaneMask): Unit = {
      var kept  = 0
      var index = 0
      while (index < parked.length) {
        val value = parked(index)
        if (value.cohort.lanes.intersect(participants).nonEmpty) released += value
        else { parked(kept) = value; kept += 1 }
        index += 1
      }
      parked.dropRightInPlace(parked.length - kept)
    }

    /** A partition ends where a barrier releases lanes beyond it or lanes of another partition. */
    private def rejoinPartitions(released: mutable.ArrayBuffer[Waiting], participants: VMLaneMask): Unit =
      if (released.nonEmpty) {
        val partition = released.head.cohort.partition
        if (participants.subtract(partition).nonEmpty || released.exists(_.cohort.partition != partition))
          released.mapInPlace(waiter =>
            waiter.copy(cohort = waiter.cohort.copy(partition = VMLaneMask.Empty, serialised = false))
          )
      }

    /** The lanes of a workgroup barrier ran every access they made before it ahead of every one they make after. */
    private def ordered(participants: VMLaneMask): Unit = context.races match {
      case null                     => ()
      case shadow: SharedRaceShadow =>
        if (live.subtract(participants).isEmpty) shadow.barrier() else shadow.barrier(participants.contains(_))
    }

    /** The lanes of each warp ran a synchronising operation, which orders their earlier accesses before later ones. */
    private def warpSynchronised(lanes: VMLaneMask): Unit = context.races match {
      case null                     => ()
      case shadow: SharedRaceShadow => lanes.foreachWarp((base, bits) => shadow.warpSync(base >> 5, bits.toInt))
    }

    private def releaseBarrier(key: BarrierKey)(using Run): Unit = {
      val arrived = barrierMasks.getOrElse(key, VMLaneMask.Empty)
      val parked  = waiting.getOrElse(key, null)
      resumed.clear()
      if (parked != null) takeResumable(parked, arrived)
      resumed.foreach(resume(_))
      participants(key, arrived).foreach { participants =>
        key match {
          case BarrierKey.Workgroup(_) => ordered(participants)
          case _: BarrierKey.Warp      => warpSynchronised(participants)
          case _                       => ()
        }
        released.clear()
        if (parked != null) takeParticipating(parked, participants)
        val remaining = arrived.subtract(participants)
        if (remaining.nonEmpty) barrierMasks(key) = remaining
        else {
          val _ = barrierMasks.remove(key)
          val _ = counts.remove(key)
          val _ = operations.remove(key)
        }
        // A completed convergence token is no longer live. A legacy target can be reached along a path that skipped
        // the next SSY using this slot; it must not wait for the previous token's members.
        key match {
          case BarrierKey.Convergence(base, token, _) =>
            workgroup.completeConvergence(base, token)
          case _ => ()
        }
        key match {
          case _: (BarrierKey.Convergence | BarrierKey.Warp) => rejoinPartitions(released, participants)
          case _                                             => ()
        }
        reduce(released)
        released.foreach(resume(_))
      }
      if (parked != null && parked.isEmpty) {
        val _ = waiting.remove(key)
        spareWaiting += parked
      }
    }

    private val convergences = mutable.ArrayBuffer.empty[BarrierKey]

    private def releaseConvergences()(using Run): Unit = if (barrierMasks.nonEmpty) {
      convergences.clear()
      barrierMasks.keys.view.foreach {
        case key: BarrierKey.Convergence if covered(key, barrierMasks(key).warpBits(key.base.raw)) =>
          convergences += key
        case _ => ()
      }
      convergences.foreach(releaseBarrier(_))
    }

    private def releaseAll()(using Run): Unit =
      if (barrierMasks.nonEmpty) Vec.from(barrierMasks.keys).foreach(releaseBarrier(_))

    private def arriveWorkgroup(
        cohort: Cohort,
        arrival: WorkgroupArrival,
        reduction: Option[BarrierReduction],
        resume: Boolean
    )(
        using Run
    ): Unit = {
      val key       = BarrierKey.Workgroup(arrival.id)
      val operation = reduction.map(_.result.combination)
      counts.get(key) match {
        case Some(previous) if previous != arrival.count.raw =>
          fail(Fault.Backend(
            s"barrier ${arrival.id} thread count changed from $previous to ${arrival.count} before completion"
          ))
        case _ if operations.get(key).exists(_ != operation) =>
          fail(Fault.Backend(s"barrier ${arrival.id} mixes incompatible reduction and synchronisation operations"))
        case _ if barrierMasks.getOrElse(key, VMLaneMask.Empty).intersect(arrival.lanes).nonEmpty =>
          fail(Fault.Backend(s"barrier ${arrival.id} receives a repeated arrival before completion"))
        case _ =>
          counts(key) = arrival.count
          operations(key) = operation
          park(Waiting(cohort.copy(lanes = arrival.lanes), key, reduction, resume))
          barrierMasks(key) = barrierMasks.getOrElse(key, VMLaneMask.Empty).union(arrival.lanes)
          transition(
            cohort,
            MachineEvent.Kind.Blocked(MachineUnit.Reason.Barrier(s"barrier ${arrival.id}")),
            location(cohort.frame, cohort.pc, arrival.lanes)
          )
          releaseBarrier(key)
      }
    }

    /** The live lanes of the warp that `members` names, which a WARPSYNC.EXCLUSIVE partitions the warp into. */
    private def memberLanes(base: WorkgroupLane.WarpBase, members: Long, frame: VMFrame): VMLaneMask = {
      val builder = VMLaneMask.Builder()
      var lane    = 0
      while (lane < 32 && base + lane < workgroup.laneCount) {
        if (((members >>> lane) & 1L) != 0L && frame.live.contains(base + lane))
          builder.add(WorkgroupLane.fromIndex(base + lane))
        lane += 1
      }
      builder.result()
    }

    private def parkWarp(cohort: Cohort, lanes: VMLaneMask, key: BarrierKey)(using Run): Unit = {
      park(Waiting(cohort.copy(lanes = lanes), key))
      barrierMasks(key) = barrierMasks.getOrElse(key, VMLaneMask.Empty).union(lanes)
      transition(
        cohort,
        MachineEvent.Kind.Blocked(MachineUnit.Reason.Barrier(key.describe)),
        location(cohort.frame, cohort.pc, lanes)
      )
    }

    /** A warp barrier whose mask leaves out an arriving lane, or overlaps the mask another arrival at it names. */
    private def checkWarpMask(
        cohort: Cohort,
        base: WorkgroupLane.WarpBase,
        site: Option[Pc],
        scope: VMFrame,
        members: Long,
        lanes: VMLaneMask,
        groups: Vec[((WorkgroupLane.WarpBase, Long), VMLaneMask)]
    ): Unit = {
      val frame                         = cohort.frame
      val outside                       = lanes.filterLanes(lane => ((members >>> (lane & 31)) & 1L) == 0L)
      def clashes(names: Long): Boolean =
        ((names ^ members) & 0xffffffffL) != 0L && (names & members & 0xffffffffL) != 0L
      val other = barrierMasks.keys.collectFirst {
        case BarrierKey.Warp(`base`, at, parked, names) if at == site && (parked eq scope) && clashes(names) =>
          names
      }.orElse(groups.collectFirst { case ((`base`, names), _) if clashes(names) => names })
      outside.headOption.foreach(lane =>
        context.finding(
          StrictMonitor.Kind.MaskMismatch,
          lane,
          frame,
          cohort.pc,
          s"mask 0x${members.toHexString} leaves out the arriving lane ${lane & 31}"
        )
      )
      other.foreach(names =>
        lanes.headOption.foreach(lane =>
          context.finding(
            StrictMonitor.Kind.MaskMismatch,
            lane,
            frame,
            cohort.pc,
            s"mask 0x${members.toHexString} overlaps the mask 0x${names.toHexString} of other arriving lanes"
          )
        )
      )
    }

    private def arriveWarp(cohort: Cohort, lanes: VMLaneMask, key: BarrierKey)(using Run): Unit = {
      parkWarp(cohort, lanes, key)
      releaseBarrier(key)
    }

    /** A cohort arrives at the convergence barriers its lanes' tokens name, a warp's lanes at a time in order of token.
      */
    private def synchroniseConvergence(cohort: Cohort, active: VMLaneMask, token: Register)(using Run): Unit = {
      val frame = cohort.frame
      active.foreachWarp { (base, bits) =>
        var remaining = bits
        while (remaining != 0L) {
          var value = Long.MaxValue
          var scan  = remaining
          while (scan != 0L) {
            value = Math.min(
              value,
              frame.lanes(WorkgroupLane.fromIndex(base + java.lang.Long.numberOfTrailingZeros(scan))).register(token)
            )
            scan &= scan - 1L
          }
          var group = 0L
          scan = remaining
          while (scan != 0L) {
            val bit = java.lang.Long.numberOfTrailingZeros(scan)
            if (frame.lanes(WorkgroupLane.fromIndex(base + bit)).register(token) == value) group |= 1L << bit
            scan &= scan - 1L
          }
          remaining &= ~group
          val lanes = if (group == bits && active.size.raw == java.lang.Long.bitCount(group)) active
          else VMLaneMask.ofWarp(base, group)
          arriveConvergence(cohort, lanes, BarrierKey.Convergence(WorkgroupLane.warpBases(base >>> 5), value, frame))
        }
      }
    }

    private def covered(key: BarrierKey.Convergence, arrived: Long): Boolean =
      (livePart(key.base, key.frame, workgroup.convergenceMask(key.base, key.token)) & ~arrived) == 0L

    /** Lanes arriving at a convergence barrier release it once every lane it still waits for has arrived. The first to
      * arrive, finding the barrier complete, carry on without parking.
      */
    private def arriveConvergence(cohort: Cohort, arriving: VMLaneMask, key: BarrierKey.Convergence)(using
        Run
    ): Unit = {
      val bits    = arriving.warpBits(key.base.raw)
      val members = workgroup.convergenceMask(key.base, key.token)
      val drained = bits & ~members
      val current =
        if (cohort.serialised && (members & ~cohort.partition.warpBits(key.base.raw)) != 0L)
          cohort.copy(serialised = false)
        else cohort
      if (drained != 0L) advance(current, VMLaneMask.ofWarp(key.base.raw, drained))
      val lanes = if (drained == 0L) arriving else VMLaneMask.ofWarp(key.base.raw, bits & members)
      if (lanes.nonEmpty) {
        val arrived  = barrierMasks.getOrElse(key, VMLaneMask.Empty)
        val complete = covered(key, arrived.warpBits(key.base.raw) | lanes.warpBits(key.base.raw))
        if (complete && arrived.isEmpty) {
          workgroup.completeConvergence(key.base, key.token)
          transition(
            current,
            MachineEvent.Kind.Blocked(MachineUnit.Reason.Barrier(key.describe)),
            location(current.frame, current.pc, lanes)
          )
          transition(current, MachineEvent.Kind.Resumed, location(current.frame, current.pc, lanes))
          advance(current, lanes)
        } else {
          parkWarp(current, lanes, key)
          if (complete) releaseBarrier(key)
          else releaseWarpBarriers(key.base, key.frame)
        }
      }
    }

    private def releaseWarpBarriers(base: WorkgroupLane.WarpBase, frame: VMFrame)(using Run): Unit =
      if (barrierMasks.nonEmpty) {
        val keys = barrierMasks.keys.collect {
          case key: BarrierKey.Warp if key.base == base && (kernel.independentThreads || (key.frame eq frame)) => key
        }
        keys.toVector.foreach(releaseBarrier(_))
      }
    private inline def byWarp(lanes: VMLaneMask)(inline key: WorkgroupLane => Long)
        : Vec[((WorkgroupLane.WarpBase, Long), VMLaneMask)] = {
      val groups = mutable.Map.empty[(WorkgroupLane.WarpBase, Long), VMLaneMask.Builder]
      lanes.foreachLane(lane =>
        groups.getOrElseUpdate((WorkgroupLane.warpBases(lane >>> 5), key(lane)), VMLaneMask.Builder()).add(lane)
      )
      Vec.from(groups).map((group, builder) => group -> builder.result()).sortBy((group, _) => (group._1, group._2))
    }

    private def clusterBarrier(cohort: Cohort, active: VMLaneMask, arrival: Boolean)(using Run): Unit = {
      val phases           = clusterPhases
      var invalid          = false
      val implicitArrivals = VMLaneMask.Builder()
      active.foreachLane { lane =>
        val previous = phases.lanePhase(lane.raw)
        if (arrival) {
          if (previous > phases.waitedPhase(lane.raw)) invalid = true
          phases.lanePhase(lane.raw) = phases.sync.phase
        } else if (previous <= phases.waitedPhase(lane.raw)) {
          phases.lanePhase(lane.raw) = phases.sync.phase
          implicitArrivals.add(lane)
        }
      }
      if (invalid) fail(Fault.Backend("cluster barrier requires one arrival before each wait"))
      val implicitMask = implicitArrivals.result()
      if (implicitMask.nonEmpty) {
        phases.sync.arrived = true
        phases.arrived = phases.arrived.union(implicitMask)
      }
      if (arrival) {
        phases.sync.arrived = true
        phases.arrived = phases.arrived.union(active)
        phases.waiting += ClusterWaiting(cohort.copy(lanes = active), phases.sync.phase, arrival = true)
      } else {
        val groups = mutable.LongMap.empty[VMLaneMask.Builder]
        active.foreachLane(lane =>
          groups.getOrElseUpdate(phases.lanePhase(lane.raw), VMLaneMask.Builder()).add(lane)
        )
        groups.foreach((phase, lanes) =>
          phases.waiting += ClusterWaiting(cohort.copy(lanes = lanes.result()), phase, false)
        )
      }
      blockOnPhase(phases, cohort, active)
    }

    private def gridBarrier(cohort: Cohort, active: VMLaneMask, flags: Value)(using Run): Unit = {
      if (device.gridWorkspace == 0L)
        fail(Fault.Unsupported("grid synchronisation in a launch that is not cooperative"))
      var leader = false
      active.foreachLane(lane => leader ||= (context.read(lane, flags) & 1L) != 0L)
      if (leader)
        fail(Fault.Unsupported("grid synchronisation of one thread per workgroup (flag 1) is not implemented"))
      val phases = gridPhases
      active.foreachLane(lane => phases.lanePhase(lane.raw) = phases.sync.phase)
      phases.sync.arrived = true
      phases.arrived = phases.arrived.union(active)
      phases.waiting += ClusterWaiting(cohort.copy(lanes = active), phases.sync.phase, arrival = false)
      blockOnPhase(phases, cohort, active)
    }

    private def blockOnPhase(phases: Phases, cohort: Cohort, active: VMLaneMask)(using Run): Unit = {
      transition(
        cohort,
        MachineEvent.Kind.Blocked(MachineUnit.Reason.Cluster(s"${phases.name} phase ${phases.sync.phase}")),
        location(cohort.frame, cohort.pc, active)
      )
      release(phases)
    }

    private def complete(cohort: Cohort, mask: VMLaneMask)(using Run): Unit = {
      val frame = cohort.frame
      frame.live = frame.live.subtract(mask)
      frame.continuation match {
        case None               => live = live.subtract(mask)
        case Some(continuation) =>
          mask.foreachLane { lane =>
            val callee = frame.lanes(lane)
            val caller = continuation.caller.lanes(lane)
            var index  = 0
            while (index < continuation.sources.size) {
              callee.copyParameter(continuation.sources(index), caller, continuation.targets(index))
              index += 1
            }
          }
          // A lane is in exactly one cohort, running, ready or waiting, and leaves a frame's live set only by returning
          // or exiting from it. Once none are live, no cohort or waiter can run in or read this frame again.
          if (frame.live.isEmpty) block.frames.release(frame.lanes)
          advance(Cohort(mintUnit(), continuation.pc, mask, continuation.caller, cohort.partition), mask)
      }
    }

    private def checkpoint(cohort: Cohort)(using Run): Unit = cohort.lanes.positiveSize match {
      case Some(size) => check(device.control.checkpoint(size.widen[Int > 0]))
      case None       => ()
    }

    private def guarded(cohort: Cohort, instruction: PredicatedInstruction)(using Run): VMLaneMask =
      instruction.predication match {
        case None              => cohort.lanes
        case Some(predication) =>
          cohort.lanes.filterLanes(lane =>
            cohort.frame.lanes(lane).predicate(predication.predicate) match {
              case Some(value) => value != predication.negated
              case None        =>
                fail(Fault.Backend(
                  s"lane $lane: undefined ${cohort.frame.routine.describe(predication.predicate)} at pc ${cohort.pc}"
                ))
            }
          )
      }

    private def site(cohort: Cohort): Option[Site] =
      cohort.frame.routine.program.instructions.lift(cohort.pc.toInt).flatMap(issued =>
        exchange(issued.instruction).map(Site(cohort, issued, _))
      )

    /** Runs `cohort` with the cohorts that wait at other sites of the same warp collective, in its call or another, as
      * PTX defines it from sm_70, and says whether any lanes ran: those of each warp and mask whose named live lanes
      * all arrived.
      */
    private def meet(cohort: Cohort)(using Run): Boolean = site(cohort).exists { own =>
      val others = Vec.from(
        ready.cohorts.filter(other =>
          ((other.frame ne cohort.frame) || other.pc != cohort.pc) && other.partition == cohort.partition
        ).flatMap(site(_)).filter(_.exchange.shared == own.exchange.shared)
      )
      others.nonEmpty && {
        val sites  = own +: others
        val queued = sites.foldLeft(VMLaneMask.Empty)((all, at) => all.union(at.cohort.lanes)).intersect(live)
        val parked = convergingLanes
        val met    = byWarp(queued) { lane =>
          sites.collectFirst {
            case at if at.cohort.lanes.contains(lane.toInt) =>
              context.frame = at.cohort.frame
              context.pc = at.cohort.pc
              context.read(lane, at.exchange.memberMask)
          }.getOrElse(0L)
        }.foldLeft(VMLaneMask.Empty) { case (met, ((base, members), lanes)) =>
          val missing = live.warpBits(base.raw) & members & ~lanes.warpBits(base.raw)
          if ((missing & ~parked.warpBits(base.raw)) == 0L) met.union(lanes) else met
        }
        if (met.nonEmpty) runShared(sites, met)
        met.nonEmpty
      }
    }

    /** Each lane of `met` passes the operands of its own site to the shared instruction, in a frame of its own. */
    private def runShared(sites: Vec[Site], met: VMLaneMask)(using Run): Unit = {
      val first   = sites.head.cohort.frame
      val scratch = block.frames.acquire(first.routine)
      val running = sites.filter(_.cohort.lanes.intersect(met).nonEmpty)
      warpSynchronised(met)
      val issues = running.map { at =>
        val frame = at.cohort.frame
        val _     = ready.take(at.cohort.pc, frame, at.cohort.partition)
        enqueue(at.cohort.copy(lanes = at.cohort.lanes.subtract(met)))
        val cohort = at.cohort.copy(lanes = at.cohort.lanes.intersect(met))
        checkpoint(cohort)
        val active = guarded(cohort, at.issued)
        context.issued += 1L
        context.frame = frame
        context.pc = cohort.pc
        context.active = active
        context.cohort = cohort.lanes
        context.partition = cohort.partition
        val issue = if (observing) device.control.nextIssue() else 0L
        if (observing) observe(frame, cohort, active, issue)
        active.foreachLane { lane =>
          val passed = scratch(lane)
          passed.setRegister(Register(0), context.read(lane, at.exchange.memberMask))
          at.exchange.operands.zipWithIndex.foreach((operand, index) =>
            passed.setRegister(Register((index + 1).unsafe[Int >= 0]), context.read(lane, operand))
          )
          at.exchange.voter.foreach((predicate, negated) =>
            frame.lanes(lane).predicate(predicate) match {
              case Some(value) => passed.setPredicate(Predicate(0), value != negated)
              case None        =>
                fail(context.undefined(lane, predicate).at(location(frame, cohort.pc, active)))
            }
          )
        }
        (at, cohort, active, issue)
      }
      val active = issues.foldLeft(VMLaneMask.Empty) { case (all, (_, _, lanes, _)) => all.union(lanes) }
      val pc     = issues.head._2.pc
      context.frame = VMFrame(first.routine, scratch, first.localBase, first.localFloor, None, live)
      context.pc = pc
      context.active = active
      context.cohort = met
      effects.clear()
      if (active.nonEmpty)
        check(VMSemantics.execute(sites.head.exchange.shared, LaneLoop(context))
          .flatMap(_ => effects.commit(scratch, workgroup, device.memory, pc))
          .left.map(inFunction(_, first.routine.name).at(location(first, pc, active))))
      issues.foreach { (at, cohort, active, issue) =>
        val frame = cohort.frame
        context.frame = frame
        context.pc = cohort.pc
        context.active = active
        if (observing) {
          context.use.clear()
          at.issued.predication.foreach(predication => context.use.readPredicate(predication.predicate))
          frame.lanes.begin(context.use)
        }
        active.foreachLane { lane =>
          val target = frame.lanes(lane)
          if (observing) {
            val _ = context.read(lane, at.exchange.memberMask)
            at.exchange.operands.foreach(context.read(lane, _))
            at.exchange.voter.foreach((predicate, _) => target.predicate(predicate))
          }
          val from = scratch(lane)
          at.exchange.results.foreach((destination, source) => target.setRegister(destination, from.register(source)))
          at.exchange.flags.foreach((destination, source) =>
            from.predicate(source).foreach(target.setPredicate(destination, _))
          )
        }
        if (observing) {
          frame.lanes.end()
          device.observer.observed(_.registers(issue, context.use.result(frame.routine)))
        }
        advance(cohort, cohort.lanes)
      }
      block.frames.release(scratch)
    }

    private def step(cohort: Cohort, instruction: PredicatedInstruction)(using Run): Unit = {
      val frame = cohort.frame
      checkpoint(cohort)
      val active  = guarded(cohort, instruction)
      val skipped = if (instruction.predication.isEmpty) VMLaneMask.Empty else cohort.lanes.subtract(active)
      context.issued += 1L
      context.frame = frame
      context.pc = cohort.pc
      context.active = active
      context.cohort = cohort.lanes
      context.partition = cohort.partition
      // The launch's issue ordinal is its timeline's time axis; only an observed launch needs one.
      val issue = if (observing) device.control.nextIssue() else 0L
      if (observing) observe(frame, cohort, active, issue)
      if (observing) {
        // The guard is read before the issue is observed, so it is collected here rather than by the lane's own read.
        context.use.clear()
        instruction.predication.foreach(predication => context.use.readPredicate(predication.predicate))
        frame.lanes.begin(context.use)
      }
      effects.clear()
      val drained = instruction.instruction match {
        case Instruction.Yield => workgroup.convergingLanes(active)
        case _                 => VMLaneMask.Empty
      }
      val outcome = if (active.isEmpty) Advanced else VMSemantics.execute(instruction.instruction, LaneLoop(context))
      val result  = outcome match {
        case Right(_) =>
          effects.commit(frame.lanes, workgroup, device.memory, cohort.pc) match {
            case Left(fault) => Left(fault)
            case _           => outcome
          }
        case failure => failure
      }
      def report(taken: Boolean, targets: Vec[Pc]): Unit =
        if (observing) {
          val branches = instruction.instruction match {
            case _: Instruction.Branch | _: Instruction.BranchTable => true
            case _                                                  => false
          }
          if (branches) {
            val program                 = frame.routine.program
            def address(from: Pc): Long = {
              var index = from
              var found = Option.empty[Long]
              while (found.isEmpty && index.toInt < program.instructions.size) {
                found = program.source(index).map(_.raw)
                index = Pc(index.unwrap + 1)
              }
              found.getOrElse(ProfileStream.Unknown)
            }
            val known  = targets.map(address).filter(_ != ProfileStream.Unknown)
            val target = known.minOption.getOrElse(ProfileStream.Unknown)
            device.observer.observed(_.branch(taken, target))
          }
        }
      result match {
        case Left(fault)         => fail(inFunction(fault, frame.routine.name).at(location(frame, cohort.pc, active)))
        case Right(Step.Advance) =>
          report(taken = false, Vec(Pc(cohort.pc.unwrap + 1)))
          if (drained.isEmpty) advance(cohort, cohort.lanes)
          else {
            advance(cohort.copy(partition = drained), drained)
            advance(cohort.copy(partition = cohort.partition.subtract(drained)), cohort.lanes.subtract(drained))
          }
          instruction.instruction match {
            case Instruction.Convergence(_, ConvergenceAction.Break) | Instruction.Yield =>
              releaseConvergences()
            case _ => ()
          }
        case Right(Step.Jump(target)) =>
          report(taken = true, Vec(target))
          // The lanes that jump and the lanes that fall through are separate units from here on.
          enqueue(cohort.copy(id = mintUnit(), pc = target, lanes = active))
          advance(cohort, skipped)
        case Right(Step.Branches(arms, fallThrough)) =>
          report(taken = true, arms.map(_.target))
          var arm = 0
          while (arm < arms.size) {
            enqueue(cohort.copy(id = mintUnit(), pc = arms(arm).target, lanes = arms(arm).lanes))
            arm += 1
          }
          advance(cohort, skipped.union(fallThrough))
        case Right(Step.ClusterBarrier(arrival)) =>
          advance(cohort, skipped)
          clusterBarrier(cohort, active, arrival)
        case Right(Step.GridBarrier(flags)) =>
          advance(cohort, skipped)
          gridBarrier(cohort, active, flags)
        case Right(Step.WorkgroupBarrier(arrivals, blocking, reduction)) =>
          advance(cohort, skipped)
          arrivals.foreach(arriveWorkgroup(cohort, _, reduction, !blocking))
        case Right(Step.WarpSync(memberMask, exclusive)) =>
          advance(cohort, skipped)
          val groups = byWarp(active)(context.read(_, memberMask))
          val pinned = instruction.instruction match {
            case Instruction.WarpBarrier(_, _, atOneAddress) => atOneAddress
            case _                                           => false
          }
          val site  = Option.when(pinned || !kernel.independentThreads)(cohort.pc)
          val scope = if (kernel.independentThreads) root else frame
          groups.foreach { case ((base, members), lanes) =>
            if (context.strict != null) checkWarpMask(cohort, base, site, scope, members, lanes, groups)
            val arrival =
              if (exclusive) cohort.copy(partition = memberLanes(base, members, frame), serialised = true)
              else cohort
            arriveWarp(arrival, lanes, BarrierKey.Warp(base, site, scope, members))
          }
        case Right(Step.ConvergenceSync(token)) =>
          advance(cohort, skipped)
          synchroniseConvergence(cohort, active, token)
        case Right(Step.Call(calls, parameters, returnParameters)) =>
          advance(cohort, skipped)
          calls.foreach(enterCall(cohort, _, parameters, returnParameters))
        case Right(Step.Return(mask)) =>
          complete(cohort, mask)
          advance(cohort, skipped)
          if (skipped.isEmpty) retire(cohort)
          releasePhases()
          releaseAll()
        case Right(Step.Exit(mask)) =>
          frame.live = frame.live.subtract(mask)
          live = live.subtract(mask)
          advance(cohort, skipped)
          if (skipped.isEmpty) retire(cohort)
          releasePhases()
          releaseAll()
      }
      if (observing) {
        frame.lanes.end()
        device.observer.observed(_.registers(issue, context.use.result(frame.routine)))
      }
    }

    private def start(): Unit = {
      val _ = workgroup.allocateBuffer(parameterBlock.clone())
      enqueue(Cohort(mintUnit(), Pc.Entry, initialLive, root))
    }

    def finished: Boolean = live.isEmpty
    def runnable: Boolean = (ready.nonEmpty || asleep.nonEmpty) && !stuck

    def describeWaits: Vec[String] =
      Vec.from(waiting.values.flatMap(_.map(value =>
        s"${value.key.describe}, ${value.cohort.frame.routine.name} pc ${value.cohort.pc}"
      ))) ++
        Vec(clusterPhases, gridPhases).flatMap(phases =>
          Vec.from(phases.waiting.map(entry =>
            s"${phases.name} phase ${entry.phase}, ${entry.cohort.frame.routine.name} pc ${entry.cohort.pc}"
          ))
        ) ++
        (if (stuck) Vec.from(ready.cohorts.map(value => s"collective, ${value.frame.routine.name} pc ${value.pc}"))
         else Vec.empty)

    private def deadlock()(using Run): Nothing = {
      val waits = describeWaits.distinct.sorted
      fail(Fault.Hang(
        s"execution deadlocked: ${kernel.name}: ${if (waits.nonEmpty) waits.mkString(", ") else "no runnable cohort"}"
      ))
    }

    private def next()(using Run): Unit = {
      pace.step()
      if (asleep.nonEmpty) {
        idle += 1
        if (ready.isEmpty || allStalled || idle >= SpinBackoff) wake()
        if (ready.isEmpty) deadlock()
      }
      var cohort = if (seeded) ready.choose(schedule, following, kernel.independentThreads) else ready.removeHead()
      val frame  = cohort.frame
      frame.live = frame.live.intersect(live)
      val surviving = cohort.lanes.intersect(live)
      if (surviving ne cohort.lanes) cohort = cohort.copy(lanes = surviving)
      val instructions = frame.routine.program.instructions
      if (cohort.pc.toInt >= instructions.size)
        fail(Fault.Backend(s"program counter ${cohort.pc} is outside a ${instructions.size}-instruction program"))
      val instruction = instructions(cohort.pc.toInt)
      var met         = false
      warpMemberMask(instruction.instruction) match {
        case Some(memberMask) =>
          val queued = ready.take(cohort.pc, frame, cohort.partition)
          if (queued ne null) cohort = cohort.copy(lanes = cohort.lanes.union(queued.lanes))
          val (runnable, delayed) =
            if (warpgroupWide(instruction.instruction)) synchroniseWarpgroupInstruction(cohort)
            else
              synchroniseWarpInstruction(
                memberMask,
                cohort,
                kernel.independentThreads && frame.continuation.nonEmpty && exchange(instruction.instruction).nonEmpty
              )
          if (delayed.nonEmpty) {
            val waiting = cohort.copy(lanes = delayed)
            met = kernel.independentThreads && meet(waiting)
            if (!met) enqueue(waiting)
          }
          if (runnable ne cohort.lanes) cohort = cohort.copy(lanes = runnable)
          warpSynchronised(cohort.lanes)
        case None => ()
      }
      if (cohort.lanes.isEmpty) {
        if (!met) {
          val unit: Int = cohort.id
          stalledUnits += unit
          if (seeded) schedule.yielded(cohort.id)
        }
        if (seeded) following = -1
      } else {
        stalledUnits.clear()
        val yielding = instruction.instruction match {
          case Instruction.Yield | Instruction.Spin => true; case _ => false
        }
        sleeping = yielding && context.spin.recording && cohort.lanes.headOption.exists(context.spin.yielded(_))
        runningAhead = frame.routine.program.runsAhead && !yielding && runAhead < RunAheadLimit &&
          diverged(cohort, frame)
        runAhead = if (runningAhead) runAhead + 1 else 0
        val minted = units
        step(cohort, instruction)
        if (seeded) {
          if (yielding) schedule.yielded(cohort.id)
          val unit: Int = cohort.id
          following =
            if (yielding || units != minted || Pipes.switchesSchedule(instruction.instruction)) -1
            else unit
        }
        runningAhead = false
        sleeping = false
      }
    }

    private def wake(): Unit = {
      idle = 0
      val woken = asleep.toVector
      asleep.clear()
      woken.foreach(enqueue(_))
    }

    /** In an unseeded run, a path that has not yielded within this many steps queues behind the others, as a path
      * spinning without a yield would otherwise starve them. A seeded run keeps a path until its next memory point.
      */
    private inline val RunAheadLimit = 1 << 16

    /** A path that polls unchanged memory sleeps until the others have taken this many steps, or have none to take. */
    private inline val SpinBackoff = 1 << 8

    /** Whether the cohort is a path that split from lanes of its warp that are still live, as opposed to a whole warp,
      * which takes its turn with the other warps.
      */
    private def diverged(cohort: Cohort, frame: VMFrame): Boolean = cohort.lanes.headOption.exists { lane =>
      cohort.lanes.warpBits(lane.raw) != (frame.live.warpBits(lane.raw) & live.warpBits(lane.raw))
    }

    /** Every ready cohort has stalled since the last step that ran, so waiting longer cannot change anything. */
    private def allStalled: Boolean = stalledUnits.nonEmpty && stalledUnits.size >= ready.size && ready.cohorts.forall {
      cohort =>
        val unit: Int = cohort.id
        stalledUnits.contains(unit)
    }

    private def stuck: Boolean = allStalled && asleep.isEmpty

    def run(): Either[Fault, Unit] = boundary {
      start()
      while (live.nonEmpty) {
        if ((ready.isEmpty && asleep.isEmpty) || stuck) deadlock()
        next()
      }
      retireRace()
      Right(())
    }

    def begin(): Unit = start()

    private def retireRace(): Unit = groupRace match {
      case null                             => ()
      case race: GlobalRaceShadow.GroupRace => race.retire()
    }

    /** Runs at most a cluster slice of steps after releasing barrier phases other members completed. */
    def slice(): Either[Fault, Unit] = boundary {
      releasePhases()
      var steps = 0
      while (steps < ClusterSlice && live.nonEmpty && runnable) {
        next()
        steps += 1
      }
      releasePhases()
      if (live.isEmpty) retireRace()
      Right(())
    }

    def fault(error: Fault): Fault = error.at(Fault.Location(kernel.name, None, None, Some(group), None))
  }
}
