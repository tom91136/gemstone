package net.kurobako.gemstone.isa.nvidia

import VMExecution.*
import VMIR.*
import net.kurobako.gemstone.binary.Widths.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.semantics.*
import net.kurobako.gemstone.vm.*

private object LaneFaults {
  def undefinedFlag(context: VMContext, lane: WorkgroupLane, flag: VMConditionCodes.Flag): Fault =
    Fault.Backend(s"condition flag $flag is undefined at pc ${context.pc}, lane $lane")

  def undefinedCarry(context: VMContext, lane: WorkgroupLane): Fault =
    Fault.Backend(s"IADD3 carry state is undefined at pc ${context.pc}, lane $lane")

  def absent(instruction: String, lane: WorkgroupLane): Fault =
    Fault.Backend(s"$instruction lane $lane is absent from its member mask")

  /** Reports a shuffle by `lane` of the lane `from`, which is live but not executing the shuffle or outside the mask.
    */
  def inactiveSource(context: VMContext, lane: WorkgroupLane, from: WorkgroupLane, member: Boolean): Unit =
    if (!context.active.contains(from.raw) && context.frame.live.contains(from.raw))
      context.finding(
        StrictMonitor.Kind.InactiveLane,
        lane,
        context.frame,
        context.pc,
        s"the shuffle reads lane ${from & 31}, which is not executing it"
      )
    else if (!member)
      context.finding(
        StrictMonitor.Kind.InactiveLane,
        lane,
        context.frame,
        context.pc,
        s"the shuffle reads lane ${from & 31}, which is outside its mask"
      )

  /** Reports a warp collective of `lane` whose mask `mask` names live lanes that are not executing it. */
  def inactiveMembers(context: VMContext, lane: WorkgroupLane, mask: Long): Unit = {
    if (((mask >>> (lane & 31)) & 1L) == 0L)
      context.finding(
        StrictMonitor.Kind.MaskMismatch,
        lane,
        context.frame,
        context.pc,
        s"the mask 0x${mask.toHexString} leaves out the executing lane ${lane & 31}"
      )
    val inactive = mask & 0xffffffffL & ~context.active.warpBits(lane.raw) & context.frame.live.warpBits(lane.raw)
    if (inactive != 0L)
      context.finding(
        StrictMonitor.Kind.InactiveLane,
        lane,
        context.frame,
        context.pc,
        s"the mask 0x${mask.toHexString} names lanes 0x${inactive.toHexString}, which are not executing it"
      )
  }

  /** The predicates of the lanes in `members` of `lane`'s warp as bits, or -1 when any is undefined. */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  def gather(context: VMContext, lane: WorkgroupLane, members: Long, predicate: Predicate): Long = {
    val warpBase  = lane & ~31
    var remaining = members
    var votes     = 0L
    while (remaining != 0L && votes >= 0L) {
      val index = java.lang.Long.numberOfTrailingZeros(remaining)
      context.lane(WorkgroupLane.fromIndex(warpBase + index)).predicate(predicate) match {
        case Some(true)  => votes |= 1L << index
        case Some(false) => ()
        case None        => votes = -1L
      }
      remaining &= remaining - 1L
    }
    votes
  }

  /** The fault for the first lane in `members` whose predicate is undefined. */
  def undefinedVote(context: VMContext, lane: WorkgroupLane, members: Long, predicate: Predicate): Fault = {
    val warpBase = lane & ~31
    val index    = WarpLane.values.find(index =>
      (members & (1L << index)) != 0L &&
        context.lane(WorkgroupLane.fromIndex(warpBase + index)).predicate(predicate).isEmpty
    ).getOrElse(0.unsafe[WarpLane])
    context.undefined(WorkgroupLane.fromIndex(warpBase + index), predicate)
  }

  /** The atomic read-modify-write of one active lane: `update` of the old value staged into `effects` at the address
    * `address` names, once the address is checked aligned and the access observed, or the fault of a misaligned one.
    */
  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  inline def atomicLane(
      context: VMContext,
      effects: VMWriteBuffer,
      fetched: Option[Register],
      address: Value,
      width: ScalarBitWidth,
      space: MemorySpace,
      overwrites: Boolean
  )(inline update: WorkgroupLane => AtomicUpdate): Either[Fault, Unit] =
    everyLane(context) { lane =>
      val raw = context.read(lane, address)
      VMMemoryAccess.misalignedAtomic(context, lane, raw, width) match {
        case null =>
          val target = VMMemoryAccess.atomicTarget(context, space, raw, width)
          VMObservation.atomic(
            context,
            lane,
            raw,
            width.toScalarByteWidth.toLong,
            target == AtomicTarget.Shared,
            overwrites
          )
          val held = VMMemoryAccess.atomicAddress(context, target, raw)
          effects.stage(VMWrite.Atomic(lane, fetched, held, width, target, update(lane)))
          Completed
        case fault: Fault => Left(fault)
      }
    }

  /** An atomic read-modify-write on every active lane, which the write buffer applies when it commits, in its atomic
    * order.
    */
  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  class Atomic(
      context: VMContext,
      fetched: Option[Register],
      address: Value,
      source: Value,
      width: ScalarBitWidth,
      space: MemorySpace,
      overwrites: Boolean
  ) extends Sink.Binary[Long, Either[Fault, Unit]] {
    inline def apply(inline kernel: (Long, Long) => Long): Either[Fault, Unit] = {
      class Combined(operand: Long) extends AtomicUpdate {
        def apply(previous: Long): Long = kernel(previous, operand)
      }
      def lanes(
          context: VMContext,
          effects: VMWriteBuffer,
          fetched: Option[Register],
          address: Value,
          source: Value,
          width: ScalarBitWidth,
          space: MemorySpace,
          overwrites: Boolean
      ): Either[Fault, Unit] =
        atomicLane(context, effects, fetched, address, width, space, overwrites)(lane =>
          Combined(context.read(lane, source))
        )
      lanes(context, context.effects, fetched, address, source, width, space, overwrites)
    }
  }

  /** `function` on every active lane until the first fault, which it returns. */
  inline def everyLane(context: VMContext)(inline function: WorkgroupLane => Either[Fault, Unit])
      : Either[Fault, Unit] = everyLane(context.active)(function)

  /** `function` on every lane of `lanes` until the first fault, which it returns. */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  inline def everyLane(lanes: VMLaneMask)(inline function: WorkgroupLane => Either[Fault, Unit])
      : Either[Fault, Unit] = {
    var failure: Either[Fault, Unit] = Completed
    lanes.foreachLane { lane =>
      if (failure.isRight) failure = function(lane)
    }
    failure
  }
}
