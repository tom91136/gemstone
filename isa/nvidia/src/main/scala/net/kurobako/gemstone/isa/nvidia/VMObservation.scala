package net.kurobako.gemstone.isa.nvidia

import VMIR.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.semantics.*
import net.kurobako.gemstone.vm.*
import net.kurobako.gemstone.vm.LaunchObserver.*

/** What an observed launch learns of a lane's memory accesses and asynchronous work. Every entry point is a single
  * field read and branch when no observer is attached.
  */
@SuppressWarnings(Array("scalafix:DisableSyntax.null"))
private object VMObservation {

  private def index(lane: WorkgroupLane): Int >= 0 = lane.toInt.unsafe[Int >= 0]

  private def count(bytes: Long): Int >= 0 = bytes.min(Int.MaxValue.toLong).toInt.unsafe[Int >= 0]

  private def parameterSpace(kind: AccessKind): Space = if (kind == AccessKind.Read) Space.Constant else Space.Global

  /** The offset of a shared address within its CTA's shared window. */
  def sharedOffset(address: Long): Long = VMAddressSpace.sharedAddress(address) - VMAddressSpace.SharedBase

  /** The shared offset of `address` when it lies in this workgroup's own shared memory, which is all that is shadowed.
    */
  private def ownShared(context: VMContext, address: Long): Boolean =
    context.workgroup.sharedOwner(address) eq context.workgroup

  private def raced(context: VMContext, lane: WorkgroupLane, kind: AccessKind, address: Long, bytes: Long): Unit =
    if (ownShared(context, address)) {
      val routine  = context.frame.routine
      val at       = context.offsetOf(context.frame, context.pc)
      val preamble = kind == AccessKind.Read &&
        routine.program.source(context.pc).exists(source => routine.atomicReads.contains(source.raw.toInt))
      val locked = context.workgroup.sharedLocks.get(VMAddressSpace.sharedAddress(address)).contains(lane.toInt)
      context.races match {
        case null                     => ()
        case shadow: SharedRaceShadow =>
          shadow.access(
            lane.toInt,
            if (routine eq context.kernel.entry.routine) at else shadow.function(routine.name.raw) | at,
            write = kind != AccessKind.Read,
            atomic = kind == AccessKind.Atomic || preamble || locked,
            offset = sharedOffset(address),
            bytes = count(bytes),
            cohort = context.cohort.warpBits(lane.toInt).toInt
          )
      }
      context.init match {
        case null               => ()
        case shadow: InitShadow =>
          if (kind != AccessKind.Write) {
            shadow.read(lane.toInt, context.functionOf(context.frame), at, sharedOffset(address), count(bytes))
          }
      }
    }

  def released(context: VMContext, lane: WorkgroupLane, address: Long): Unit =
    context.races match {
      case null                     => ()
      case shadow: SharedRaceShadow =>
        VMAsync.mbarrier(context, address).foreach(found => if (found.races eq shadow) found.released(lane.toInt))
    }

  def waited(context: VMContext, lane: WorkgroupLane, address: Long): Unit =
    context.races match {
      case null                     => ()
      case shadow: SharedRaceShadow =>
        VMAsync.mbarrier(context, address).foreach(found =>
          if (found.races eq shadow) shadow.waited(lane.toInt, found.completion)
        )
    }

  private def globalRaced(
      context: VMContext,
      lane: WorkgroupLane,
      kind: AccessKind,
      address: Long,
      bytes: Long
  ): Unit = context.groupRace match {
    case null                              => ()
    case group: GlobalRaceShadow.GroupRace =>
      val program  = context.frame.routine.program
      val order    = program.order(context.pc)
      val atomic   = kind == AccessKind.Atomic
      val at       = program.source(context.pc).fold(context.pc.toInt.toLong)(_.raw)
      val preamble = kind == AccessKind.Read &&
        context.frame.routine.program.source(context.pc).exists(source =>
          context.frame.routine.atomicReads.contains(source.raw.toInt)
        )
      val site =
        if (context.frame.routine eq context.kernel.entry.routine) at
        else group.function(context.frame.routine.name.raw) | at
      group.access(
        lane.toInt,
        site,
        address,
        count(bytes).raw,
        write = kind != AccessKind.Read,
        strong = atomic || preamble || MemoryOrder.isStrong(order),
        scope = if (preamble) GlobalRaceShadow.Device else MemoryOrder.scope(order).reach,
        acquire = !preamble && MemoryOrder.isAcquire(order),
        release = !preamble && MemoryOrder.isRelease(order)
      )
  }

  private def globalInitRead(
      context: VMContext,
      lane: WorkgroupLane,
      kind: AccessKind,
      address: Long,
      bytes: Long
  ): Unit = context.globalInit match {
    case null                   => ()
    case check: GlobalInitCheck =>
      if (kind != AccessKind.Write)
        check.read(
          lane.toInt,
          context.functionOf(context.frame),
          context.offsetOf(context.frame, context.pc),
          address,
          count(bytes).raw
        )
  }

  private def globalAccessed(
      context: VMContext,
      lane: WorkgroupLane,
      kind: AccessKind,
      address: Long,
      bytes: Long
  ): Unit = {
    globalRaced(context, lane, kind, address, bytes)
    globalInitRead(context, lane, kind, address, bytes)
  }

  /** A fence instruction: the order its qualifiers name, for the global memory this workgroup shares with the rest. */
  def fence(context: VMContext): Unit = context.groupRace match {
    case null                              => ()
    case group: GlobalRaceShadow.GroupRace =>
      val order = context.frame.routine.program.order(context.pc)
      if (MemoryOrder.isFence(order))
        group.fence(
          acquire = MemoryOrder.isAcquire(order),
          release = MemoryOrder.isRelease(order),
          sequential = MemoryOrder.isSequential(order),
          MemoryOrder.scope(order).reach
        )
  }

  private def racedResolved(
      context: VMContext,
      lane: WorkgroupLane,
      kind: AccessKind,
      space: MemoryAccess,
      address: Long,
      bytes: Long
  ): Unit = VMMemoryAccess.route(context, space, address, count(bytes))(
    (_, _) => (),
    raced(context, lane, kind, address, bytes),
    local => localRead(context, lane, kind, local, bytes),
    globalAccessed(context, lane, kind, address, bytes)
  )

  private def localRead(context: VMContext, lane: WorkgroupLane, kind: AccessKind, address: Long, bytes: Long): Unit = {
    val init = context.workgroup.localInit
    if (init.length != 0 && kind != AccessKind.Write)
      init(lane.raw).read(
        lane.toInt,
        context.functionOf(context.frame),
        context.offsetOf(context.frame, context.pc),
        address,
        count(bytes)
      )
  }

  /** An access to the space `access` resolves `address` to. */
  inline def access(
      context: VMContext,
      inline lane: WorkgroupLane,
      inline kind: AccessKind,
      inline space: MemoryAccess,
      inline address: Long,
      inline bytes: Long
  ): Unit = {
    context.observer.observed(observer => resolved(context, observer, lane, kind, space, address, bytes))
    if (context.tracked) racedResolved(context, lane, kind, space, address, bytes)
  }

  /** An access to the shared window of some CTA of the cluster. */
  inline def shared(
      context: VMContext,
      inline lane: WorkgroupLane,
      inline kind: AccessKind,
      inline address: Long,
      inline bytes: Long
  ): Unit = {
    context.observer.observed(observer => in(observer, lane, Space.Shared, kind, sharedOffset(address), bytes))
    if (context.tracked) raced(context, lane, kind, address, bytes)
  }

  /** A read or write of this workgroup's shared `address` that only the race shadow learns of. */
  inline def race(
      context: VMContext,
      inline lane: WorkgroupLane,
      inline kind: AccessKind,
      inline address: Long,
      inline bytes: Long
  ): Unit =
    if (context.tracked) raced(context, lane, kind, address, bytes)

  /** An atomic read-modify-write of the shared or global `address`. */
  inline def atomic(
      context: VMContext,
      inline lane: WorkgroupLane,
      inline address: Long,
      inline bytes: Long,
      inline shared: Boolean,
      inline overwrites: Boolean
  ): Unit = {
    context.observer.observed { observer =>
      if (shared) in(observer, lane, Space.Shared, AccessKind.Atomic, sharedOffset(address), bytes)
      else in(observer, lane, Space.Global, AccessKind.Atomic, address, bytes)
    }
    if (context.tracked)
      if (shared) raced(context, lane, AccessKind.Atomic, address, bytes)
      else if (overwrites) globalRaced(context, lane, AccessKind.Atomic, address, bytes)
      else globalAccessed(context, lane, AccessKind.Atomic, address, bytes)
  }

  /** An access to device memory. */
  inline def global(
      context: VMContext,
      inline lane: WorkgroupLane,
      inline kind: AccessKind,
      inline address: Long,
      inline bytes: Long
  ): Unit = {
    context.observer.observed(observer => in(observer, lane, Space.Global, kind, address, bytes))
    if (context.globalTracked) globalAccessed(context, lane, kind, address, bytes)
  }

  /** A surface or texture access, which only the race shadow learns of. */
  def surface(context: VMContext, lane: WorkgroupLane, kind: AccessKind, address: Long, bytes: Long): Unit =
    if (context.globalTracked) globalAccessed(context, lane, kind, address, bytes)

  /** An asynchronous transfer that names no barrier. */
  inline def asynchronous(context: VMContext, inline lane: WorkgroupLane, inline bytes: Long): Unit =
    context.observer.observed(observer => step(observer, lane, AsyncKind.Transfer, DefaultTarget, bytes))

  /** A transfer that completes on the mbarrier at the shared `barrier` of the CTA `cta`. */
  inline def transfer(
      context: VMContext,
      inline lane: WorkgroupLane,
      inline cta: VMWorkgroup,
      inline barrier: Long,
      inline bytes: Long
  ): Unit =
    context.observer.observed(observer => step(observer, lane, AsyncKind.Transfer, target(cta, barrier), bytes))

  /** `kind` at the mbarrier at the shared address `address`, which `bytes` qualifies. */
  inline def barrier(
      context: VMContext,
      inline lane: WorkgroupLane,
      inline kind: AsyncKind,
      inline address: Long,
      inline bytes: Long
  ): Unit =
    context.observer.observed(observer => mbarrier(context, observer, lane, kind, address, bytes))

  /** `kind` for each active lane's group of the class `bulk` names, which `bytes` qualifies. */
  inline def groups(context: VMContext, inline kind: AsyncKind, inline bulk: Boolean, inline bytes: Long): Unit =
    context.observer.observed(observer =>
      context.active.foreachLane(lane => step(observer, lane, kind, groupClass(bulk), bytes))
    )

  /** The global run `run` of a tensor transfer, unless it lies outside the tensor. */
  inline def run(
      context: VMContext,
      inline lane: WorkgroupLane,
      inline kind: AccessKind,
      inline transfer: Array[Byte],
      inline run: Long
  ): Unit = {
    context.observer.observed { observer =>
      if (TensorLayout.runInside(transfer, run.toInt))
        in(
          observer,
          lane,
          Space.Global,
          kind,
          TensorLayout.runAddress(transfer, run.toInt),
          TensorLayout.runBytes(transfer, run.toInt)
        )
    }
    if (context.globalTracked && TensorLayout.runInside(transfer, run.toInt))
      globalAccessed(
        context,
        lane,
        kind,
        TensorLayout.runAddress(transfer, run.toInt),
        TensorLayout.runBytes(transfer, run.toInt)
      )
  }

  /** The shared chunks of a tensor transfer's box in the CTA `cta`, placed from the shared address `start`. */
  inline def box(
      context: VMContext,
      inline lane: WorkgroupLane,
      inline kind: AccessKind,
      inline cta: VMWorkgroup,
      inline start: Long,
      inline transfer: Array[Byte]
  ): Unit = {
    context.observer.observed(observer => chunks(observer, lane, kind, start, transfer))
    if (context.tracked && (cta eq context.workgroup)) racedChunks(context, lane, kind, start, transfer)
  }

  private def racedChunks(
      context: VMContext,
      lane: WorkgroupLane,
      kind: AccessKind,
      start: Long,
      transfer: Array[Byte]
  ): Unit =
    TensorLayout.place(transfer, start)((offset, _, count) => raced(context, lane, kind, offset, count.toLong))

  private def chunks(
      observer: LaunchObserver,
      lane: WorkgroupLane,
      kind: AccessKind,
      start: Long,
      transfer: Array[Byte]
  ): Unit =
    TensorLayout.place(transfer, start)((offset, _, count) =>
      in(observer, lane, Space.Shared, kind, sharedOffset(offset), count.toLong)
    )

  private def groupClass(bulk: Boolean): Long = if (bulk) 1L else 0L

  private def target(cta: VMWorkgroup, barrier: Long): Long =
    sharedOffset(barrier) | (cta.clusterRank.toLong << 32)

  private def in(
      observer: LaunchObserver,
      lane: WorkgroupLane,
      space: Space,
      kind: AccessKind,
      address: Long,
      bytes: Long
  ): Unit = observer.access(index(lane), space, kind, address, count(bytes))

  private def step(observer: LaunchObserver, lane: WorkgroupLane, kind: AsyncKind, target: Long, bytes: Long): Unit =
    observer.asynchronous(index(lane), kind, target, bytes)

  private def mbarrier(
      context: VMContext,
      observer: LaunchObserver,
      lane: WorkgroupLane,
      kind: AsyncKind,
      address: Long,
      bytes: Long
  ): Unit =
    context.workgroup.sharedOwner(address) match {
      case null               => ()
      case owner: VMWorkgroup => step(observer, lane, kind, target(owner, address), bytes)
    }

  private def resolved(
      context: VMContext,
      observer: LaunchObserver,
      lane: WorkgroupLane,
      kind: AccessKind,
      space: MemoryAccess,
      address: Long,
      bytes: Long
  ): Unit = VMMemoryAccess.route(context, space, address, count(bytes))(
    (_, _) => in(observer, lane, parameterSpace(kind), kind, address, bytes),
    in(observer, lane, Space.Shared, kind, sharedOffset(address), bytes),
    local => in(observer, lane, Space.Local, kind, local, bytes),
    in(observer, lane, Space.Global, kind, address, bytes)
  )
}
