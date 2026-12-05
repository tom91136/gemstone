package net.kurobako.gemstone.vm

import net.kurobako.gemstone.vm.LaunchGeometry.*
import net.kurobako.gemstone.vm.StrictMonitor.*
import scala.collection.mutable

/** The written bytes of an address range of `limit` bytes that no fixed allocation backs, such as one thread's local
  * window: a bit per byte in pages of 4096 bytes, allocated by the first write to the page. A read of a page nobody
  * wrote is a read of unwritten bytes, so a read never allocates, and an access outside `[0, limit)` is not tracked.
  * Only the interpreter thread that runs the workgroup calls it.
  */
@SuppressWarnings(Array("scalafix:DisableSyntax.var", "scalafix:DisableSyntax.null"))
class SparseInitShadow(monitor: StrictMonitor, kernel: String, group: Coordinates, what: String, limit: Long)
    derives CanEqual {
  import SparseInitShadow.*

  InitShadow.count()

  private val pages = mutable.LongMap.empty[Array[Long]]

  private def clampStart(address: Long): Long = math.max(address, 0L).min(limit)

  private def clampEnd(address: Long, bytes: Int): Long = math.min(address + math.max(bytes, 0), limit).max(0L)

  /** Marks `[address, address + bytes)` as written. */
  def write(address: Long, bytes: Int): Unit = {
    val last = clampEnd(address, bytes)
    var at   = clampStart(address)
    while (at < last) {
      val page = pages.getOrElseUpdate(at >>> PageBits, new Array[Long](PageWords))
      val in   = (at & PageMask).toInt
      page(in >> 6) |= 1L << (in & 63)
      at += 1L
    }
  }

  /** Marks `[address, address + bytes)` as unwritten again, for storage that is released and handed out afresh. */
  def clear(address: Long, bytes: Int): Unit = {
    val last = clampEnd(address, bytes)
    var at   = clampStart(address)
    while (at < last) {
      val page = pages.getOrNull(at >>> PageBits)
      if (page != null) {
        val in = (at & PageMask).toInt
        page(in >> 6) &= ~(1L << (in & 63))
      }
      at += 1L
    }
  }

  /** The first byte of `[address, address + bytes)` that nothing has written, if any. */
  def unwritten(address: Long, bytes: Int): Option[Long] = {
    val last = clampEnd(address, bytes)
    var at   = clampStart(address)
    var open = true
    while (open && at < last) {
      val page = pages.getOrNull(at >>> PageBits)
      val in   = (at & PageMask).toInt
      if (page == null || (page(in >> 6) & (1L << (in & 63))) == 0L) open = false else at += 1L
    }
    Option.when(at < last)(at)
  }

  /** Reports a read of `[address, address + bytes)` by `thread` at `instruction` when any byte of it is unwritten. */
  def read(thread: Int, function: Option[String], instruction: Long, address: Long, bytes: Int): Unit =
    unwritten(address, bytes).foreach { at =>
      monitor.report(
        Finding(Kind.Uninitialised, kernel, group, thread, function, instruction, s"$what address 0x${at.toHexString}")
      )
    }
}

object SparseInitShadow {
  private val PageBits  = 12
  private val PageMask  = (1L << PageBits) - 1L
  private val PageWords = 1 << (PageBits - 6)
}
