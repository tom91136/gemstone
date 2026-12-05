package net.kurobako.gemstone.vm

import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.vm.LaunchGeometry.*
import net.kurobako.gemstone.vm.StrictMonitor.*

object GlobalInitCheck {
  private val built = ThreadLocal.withInitial[Array[Long]](() => Array(0L))

  /** How many checks the calling thread has built, so a run without `strict` can show it built none. */
  def created: Long = built.get()(0)

  /** The check for one workgroup, or none when the launch is not strict or the memory does not track its writes. */
  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  def apply(strict: Option[StrictMonitor], memory: AddressSpace, kernel: String, group: Coordinates): GlobalInitCheck |
    Null =
    strict match {
      case Some(monitor) if memory.tracksWrites => new GlobalInitCheck(monitor, memory, kernel, group)
      case _                                    => null
    }
}

/** Reports reads of device allocation bytes that no earlier write reached, using the written bytes the memory keeps for
  * each allocation across launches. An address that no allocation holds is not checked.
  */
class GlobalInitCheck private (monitor: StrictMonitor, memory: AddressSpace, kernel: String, group: Coordinates)
    derives CanEqual {
  GlobalInitCheck.built.get()(0) += 1L

  /** Reports a read of `[address, address + bytes)` by `thread` at `instruction` when any byte of it is unwritten. */
  def read(thread: Int, function: Option[String], instruction: Long, address: Long, bytes: Int): Unit =
    if (bytes > 0)
      memory.locate(GuestAddress(address), bytes.unsafe[Int >= 0]) match {
        case Right(AddressSpace.Location.Within(allocation, offset)) =>
          val at = memory.firstUnwritten(allocation, offset, bytes.unsafe[Int >= 0])
          if (at >= 0L)
            monitor.report(
              Finding(
                Kind.Uninitialised,
                kernel,
                group,
                thread,
                function,
                instruction,
                s"global allocation ${allocation.unwrap.raw} offset 0x${at.toHexString}"
              )
            )
        case _ => ()
      }
}
