package net.kurobako.gemstone.vm

import net.kurobako.gemstone.vm.LaunchGeometry.*
import net.kurobako.gemstone.vm.StrictMonitor.*

object InitShadow {
  private val built = ThreadLocal.withInitial[Array[Long]](() => Array(0L))

  /** How many shadows the calling thread has built, so a run without `strict` can show it built none whatever else runs
    * in the process.
    */
  def created: Long = built.get()(0)

  private[vm] def count(): Unit = built.get()(0) += 1L
}

/** A bit per byte of an allocation of `size` bytes, set once the byte is written. The bits are allocated up front and
  * sized by the allocation, so an access outside it is not tracked and never grows the shadow. Only the interpreter
  * thread that runs the workgroup calls it.
  */
@SuppressWarnings(Array("scalafix:DisableSyntax.var"))
class InitShadow(monitor: StrictMonitor, kernel: String, group: Coordinates, what: String, size: Int) derives CanEqual {
  InitShadow.count()

  private val bits = new Array[Long]((math.max(size, 0) + 63) >> 6)

  private inline def start(offset: Long): Int = math.max(offset, 0L).min(size.toLong).toInt

  private inline def end(offset: Long, bytes: Int): Int =
    math.min(offset + math.max(bytes, 0), size.toLong).max(0L).toInt

  /** Marks the bytes `[offset, offset + bytes)` as written. */
  def write(offset: Long, bytes: Int): Unit = {
    val last = end(offset, bytes)
    var at   = start(offset)
    while (at < last)
      if ((at & 63) == 0 && last - at >= 64) { bits(at >> 6) = -1L; at += 64 }
      else { bits(at >> 6) |= 1L << (at & 63); at += 1 }
  }

  /** The first byte of `[offset, offset + bytes)` that nothing has written, if any. */
  def unwritten(offset: Long, bytes: Int): Option[Int] = {
    val last = end(offset, bytes)
    var at   = start(offset)
    while (at < last && (bits(at >> 6) & (1L << (at & 63))) != 0L) at += 1
    Option.when(at < last)(at)
  }

  /** Reports a read of `[offset, offset + bytes)` by `thread` at `instruction` when any byte of it is unwritten. */
  def read(thread: Int, function: Option[String], instruction: Long, offset: Long, bytes: Int): Unit =
    unwritten(offset, bytes).foreach { at =>
      monitor.report(
        Finding(Kind.Uninitialised, kernel, group, thread, function, instruction, s"$what offset 0x${at.toHexString}")
      )
    }
}
