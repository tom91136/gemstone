package net.kurobako.gemstone.vm

import java.util.concurrent.atomic.AtomicReferenceArray

object GlobalInitShadow {
  private val PageBits  = 12
  private val PageBytes = 1L << PageBits
  private val PageWords = 1 << (PageBits - 6)
  private val built     = ThreadLocal.withInitial[Array[Long]](() => Array(0L))

  /** The page that every byte of has been written, which needs no bitmap. */
  private val Full = Array.emptyLongArray

  /** The largest allocation whose page table is built; a larger one counts as written. */
  private val TrackedLimit = Int.MaxValue.toLong << PageBits

  /** How many shadows the calling thread has built, so a session that checks nothing can show it built none whatever
    * else runs in the process.
    */
  def created: Long = built.get()(0)
}

/** The written bytes of one device allocation, which lives as long as the allocation does and so spans launches. Pages
  * of 4096 bytes are allocated by the first partial write that reaches them, a page written whole is a shared marker,
  * and a read never allocates. Any thread may write or read it: a page is guarded by its own monitor.
  */
@SuppressWarnings(Array("scalafix:DisableSyntax.var", "scalafix:DisableSyntax.null"))
class GlobalInitShadow(val size: Long) derives CanEqual {
  import GlobalInitShadow.*

  built.get()(0) += 1L

  private val pages = AtomicReferenceArray[Array[Long]](
    if (size > TrackedLimit) 0 else ((size + PageBytes - 1L) >> PageBits).toInt
  )
  @volatile private var everything = size > TrackedLimit

  /** Every byte of the allocation counts as written from now on, as when something that cannot be tracked wrote it. */
  def writeAll(): Unit = everything = true

  private def clampEnd(offset: Long, bytes: Long): Long = math.min(offset + math.max(bytes, 0L), size).max(0L)

  /** Marks `[offset, offset + bytes)` as written; bytes outside the allocation are ignored. */
  def write(offset: Long, bytes: Long): Unit =
    if (!everything) {
      val last = clampEnd(offset, bytes)
      var at   = math.max(offset, 0L).min(size)
      while (at < last) {
        val index = (at >> PageBits).toInt
        val base  = index.toLong << PageBits
        val end   = math.min(last, base + PageBytes)
        if (at == base && end - base == PageBytes) pages.set(index, Full)
        else mark(index, (at - base).toInt, (end - base).toInt)
        at = end
      }
    }

  private def mark(index: Int, from: Int, until: Int): Unit = {
    var page = pages.get(index)
    if (page ne Full) {
      if (page == null) {
        val fresh = new Array[Long](PageWords)
        page = if (pages.compareAndSet(index, null, fresh)) fresh else pages.get(index)
      }
      if (page ne Full)
        page.synchronized {
          var bit = from
          while (bit < until)
            if ((bit & 63) == 0 && until - bit >= 64) { page(bit >> 6) = -1L; bit += 64 }
            else { page(bit >> 6) |= 1L << (bit & 63); bit += 1 }
        }
    }
  }

  /** The offset of the first byte of `[offset, offset + bytes)` that nothing has written, or -1 when every one has. */
  def firstUnwritten(offset: Long, bytes: Long): Long =
    if (everything) -1L
    else {
      val last = clampEnd(offset, bytes)
      var at   = math.max(offset, 0L).min(size)
      var open = -1L
      while (open < 0L && at < last) {
        val index = (at >> PageBits).toInt
        val base  = index.toLong << PageBits
        val end   = math.min(last, base + PageBytes)
        val page  = pages.get(index)
        if (page eq Full) at = end
        else if (page == null) open = at
        else
          page.synchronized {
            while (open < 0L && at < end) {
              val bit = (at - base).toInt
              if ((page(bit >> 6) & (1L << (bit & 63))) == 0L) open = at else at += 1L
            }
          }
      }
      open
    }
}
