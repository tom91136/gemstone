package net.kurobako.gemstone.isa.nvidia

import VMIR.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*

private object VMFrame {

  /** A frame's return point: caller parameter `targets(i)` receives callee return parameter `sources(i)`. */
  case class Continuation(caller: VMFrame, pc: Pc, targets: Vec[Parameter], sources: Vec[Parameter])

  /** The kernel's own frame, at the top of the stack, whose threads may reach the stack limit below that top. */
  def entry(kernel: Kernel, stackBytes: Int >= 0, lanes: VMLanes, live: VMLaneMask): VMFrame = {
    val routine = kernel.entry.routine
    val limit   = if (stackBytes == 0) VMAddressSpace.DefaultStackBytes else stackBytes.toLong
    val base    = kernel.stackTop - routine.staticBytes
    val floor   = kernel.stackTop -
      ((limit.max(routine.staticBytes + routine.calleeBytes.getOrElse(0L: Long >= 0)) + 15L) & -16L)
    VMFrame(routine, lanes, base, floor.min(base - routine.dynamicBytes), None, live)
  }
}

/** One activation of a routine: its lanes' registers, the local address of its static storage and the lowest local
  * address its threads may access.
  */
@SuppressWarnings(Array("scalafix:DisableSyntax.var"))
private class VMFrame(
    val routine: Routine,
    val lanes: VMLanes,
    val localBase: Long,
    val localFloor: Long,
    val continuation: Option[VMFrame.Continuation],
    var live: VMLaneMask
) {
  val localBottom: Long = localBase - routine.dynamicBytes
  val depth: Int        = continuation.fold(0)(_.caller.depth + 1)

  /** The interpreter's handle for this frame in its ready queue, which assigns it when it first queues a cohort. */
  var readyId = 0
}
