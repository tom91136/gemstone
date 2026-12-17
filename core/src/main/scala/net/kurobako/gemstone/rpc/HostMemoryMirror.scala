package net.kurobako.gemstone.rpc

import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.locks.ReentrantLock
import net.kurobako.gemstone.*
import net.kurobako.gemstone.binary.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.rpc.ExecutionRPC.*
import net.kurobako.gemstone.vm.AddressSpace
import scala.collection.mutable
import scala.runtime.LongRef

/** Sparse host bytes shared by aliases within one dispatch. Pages are spread over 64 shards, each behind its own lock,
  * so lanes working on different pages do not contend. An operation takes the locks of the shards it touches in
  * ascending order; one that fetches ahead, or looks at every page, takes them all. A read that misses requests the
  * invalid bytes of every page it touches, narrowed to the registered allocation holding its address. A miss that
  * continues a sequential scan requests a window that doubles per step, up to the batch budget, so a scan costs a round
  * trip per window instead of per page. The client may reply with less than was requested (it stops at memory it cannot
  * read): bytes a read was not waiting on are forgotten, and bytes it was waiting on become unreadable.
  *
  * Acquires are numbered. One drops clean answers, bytes or unreadable marks, from the reads that begin after it. A
  * read stamped with the number current when it first missed may still use them, so that no rate of acquires keeps it
  * from its bytes. A reply that an acquire overtook answers only the reads begun before its batch was issued.
  */
private class HostMemoryMirror(
    maxBatchBytes: Int >= 8 = 1048576,
    maxBatchRanges: Int > 0 = 1024,
    pageSize: Int > 0 = PlatformPageSize.bytes.unsafe[Int > 0],
    budget: MemoryBudget = MemoryBudget.Unlimited
) {
  require(
    pageSize.raw == java.lang.Integer.highestOneBit(pageSize.raw),
    s"page size must be a power of two: ${pageSize.raw}"
  )
  private val pageShift = java.lang.Integer.numberOfTrailingZeros(pageSize)

  private def bitsBytes(bits: Int): Long = math.max(8L, (bits.toLong + 63L) / 64L * 8L)
  private val PageBytes: Long            = pageSize.toLong
  private val ValidBytes: Long           = bitsBytes(pageSize)
  private val WordsBytes: Long           =
    bitsBytes(pageSize) + bitsBytes(pageSize / 2) + bitsBytes(pageSize / 4) + bitsBytes(pageSize / 8)

  private val held = AtomicLong(0L)
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private var released = false

  @SuppressWarnings(Array("bonsai:test-only-member"))
  def residentBytes: Long = held.get()

  def release(): Unit = locked(EveryShard) {
    if (!released) {
      released = true
      val bytes = held.getAndSet(0L)
      if (bytes != 0L) budget.release(bytes)
    }
  }

  private def charge(bytes: Long): Unit = {
    if (released || !budget.reserve(bytes)) throw GuestMemoryExhausted.mirror(held.get() + bytes)
    val _ = held.addAndGet(bytes)
  }

  private def refund(bytes: Long): Unit =
    if (!released) {
      budget.release(bytes)
      val _ = held.addAndGet(-bytes)
    }

  private def charged[A](bytes: Long)(create: => A): A = {
    charge(bytes)
    try create
    catch {
      case error: OutOfMemoryError => refund(bytes); throw error
    }
  }

  private def newPage(): Page = charged(PageBytes + ValidBytes)(Page())

  private def newWithdrawn(): Withdrawn = charged(PageBytes + ValidBytes)(Withdrawn())

  private def retirePage(page: Page): Unit = refund(page.liveBytes)

  private def number(address: Long): Long = address >>> pageShift
  private def offset(address: Long): Int  = (address & (pageSize - 1).toLong).toInt

  // validity is byte-exact so that a fetch never replaces a byte another lane has written
  @SuppressWarnings(Array("scalafix:DisableSyntax.var", "scalafix:DisableSyntax.null"))
  private class Page {
    // whether any store has recorded an atomic width, which plain stores must then clear
    var atomics                                 = false
    val bytes: Array[Byte]                      = Array.ofDim[Byte](pageSize)
    private var valid: java.util.BitSet | Null  = java.util.BitSet(pageSize)
    private var remaining                       = pageSize.raw
    private var words1: java.util.BitSet | Null = null
    private var words2: java.util.BitSet | Null = null
    private var words4: java.util.BitSet | Null = null
    private var words8: java.util.BitSet | Null = null

    def liveBytes: Long =
      PageBytes + (if (valid eq null) 0L else ValidBytes) + (if (words1 eq null) 0L else WordsBytes)

    private def dropValid(): Unit = {
      valid = null
      remaining = 0
      refund(ValidBytes)
    }

    private def restoreValid(): java.util.BitSet = valid match {
      case null =>
        val made = charged(ValidBytes) {
          val bits = java.util.BitSet(pageSize)
          bits.set(0, pageSize)
          bits
        }
        valid = made
        remaining = 0
        made
      case bits => bits
    }

    def isValid(at: Int): Boolean = valid match {
      case null => true
      case bits => bits.get(at)
    }

    def fullyValid(from: Int, until: Int): Boolean = valid match {
      case null => true
      case bits => bits.nextClearBit(from) >= until
    }

    def firstClear(from: Int): Int = valid match {
      case null => pageSize
      case bits => bits.nextClearBit(from)
    }

    def nextValid(from: Int): Int = valid match {
      case null => if (from < pageSize.raw) from else -1
      case bits => bits.nextSetBit(from)
    }

    def includeValid(target: java.util.BitSet): Unit = valid match {
      case null => target.set(0, pageSize)
      case bits => target.or(bits)
    }

    def andNotValid(target: java.util.BitSet): Unit = valid match {
      case null => target.clear()
      case bits => target.andNot(bits)
    }

    def retainValid(target: java.util.BitSet): Unit = valid match {
      case null => ()
      case bits => target.and(bits)
    }

    def copyValidInto(from: Int, until: Int, target: Array[Byte], at: Int): Unit = valid match {
      case null => Array.copy(bytes, from, target, at, until - from)
      case bits =>
        runs(bits.get(from, until))((start, end) =>
          Array.copy(bytes, from + start, target, at + start, end - start)
        )
    }

    def setValid(from: Int, until: Int): Unit = valid match {
      case null => ()
      case bits =>
        if (bits.nextClearBit(from) >= until) ()
        else {
          val next = bits.nextSetBit(from)
          if (next < 0 || next >= until) {
            remaining -= until - from
            bits.set(from, until)
            if (remaining == 0) dropValid()
          } else {
            bits.set(from, until)
            remaining = pageSize.raw - bits.cardinality
            if (remaining == 0) dropValid()
          }
        }
    }

    def addValid(wanted: java.util.BitSet): Unit = valid match {
      case null => ()
      case bits =>
        bits.or(wanted)
        remaining = pageSize.raw - bits.cardinality
        if (remaining == 0) dropValid()
    }

    def clearValid(dropped: java.util.BitSet): Unit =
      if (!dropped.isEmpty) {
        val bits = restoreValid()
        bits.andNot(dropped)
        remaining = pageSize.raw - bits.cardinality
      }

    def hasValid: Boolean = valid match {
      case null => true
      case bits => !bits.isEmpty
    }

    def validSize: Int = pageSize.raw - remaining

    private def allocateWords(): Unit = {
      val w1 = java.util.BitSet(pageSize)
      val w2 = java.util.BitSet(pageSize / 2)
      val w4 = java.util.BitSet(pageSize / 4)
      val w8 = java.util.BitSet(pageSize / 8)
      words1 = w1
      words2 = w2
      words4 = w4
      words8 = w8
    }

    private def ensureWords(): Unit = if (words1 eq null) charged(WordsBytes)(allocateWords())

    private def wordAt(width: Int): java.util.BitSet | Null = width match {
      case 8 => words8
      case 4 => words4
      case 2 => words2
      case _ => words1
    }

    def wordNextSet(width: Int, from: Int): Int = wordAt(width) match {
      case null => -1
      case bits => bits.nextSetBit(from)
    }

    def wordNextClear(width: Int, from: Int): Int = wordAt(width) match {
      case null => from
      case bits => bits.nextClearBit(from)
    }

    def atomicWidth(offset: Int): Int in (0, 1, 2, 4, 8) = {
      def set(width: Int, index: Int): Boolean = wordAt(width) match {
        case null => false
        case bits => bits.get(index)
      }
      if (set(8, offset / 8)) 8
      else if (set(4, offset / 4)) 4
      else if (set(2, offset / 2)) 2
      else if (set(1, offset)) 1
      else 0
    }

    def clearWords(from: Int, until: Int): Unit = {
      def clear(bits: java.util.BitSet | Null, width: Int): Unit = bits match {
        case null  => ()
        case words => words.clear(from / width, (until + width - 1) / width)
      }
      clear(words1, 1)
      clear(words2, 2)
      clear(words4, 4)
      clear(words8, 8)
    }

    def markWord(offset: Int, width: Int): Unit = {
      ensureWords()
      wordAt(width) match {
        case null  => ()
        case words => words.set(offset / width)
      }
    }

    def expandAtomics(mask: java.util.BitSet): Unit = {
      def expand(bits: java.util.BitSet | Null, width: Int): Unit = bits match {
        case null  => ()
        case words =>
          var index = words.nextSetBit(0)
          while (index >= 0) {
            val start = index * width
            val next  = mask.nextSetBit(start)
            if (next >= start && next < start + width) mask.set(start, start + width)
            index = words.nextSetBit(index + 1)
          }
      }
      expand(words8, 8)
      expand(words4, 4)
      expand(words2, 2)
      expand(words1, 1)
    }
  }

  private class Addresses(census: Option[Census] = None) {
    val pages: mutable.LongMap[java.util.BitSet] = mutable.LongMap.empty[java.util.BitSet]
    // page numbers in ascending order; only removals leave it valid, and then it may name pages that are gone
    @SuppressWarnings(Array("scalafix:DisableSyntax.var", "scalafix:DisableSyntax.null"))
    private var ordered: Array[Long] | Null = null
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    private var held = false
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    private def sync(): Unit = {
      val now = pages.nonEmpty
      if (now != held) {
        held = now
        census.foreach(target => if (now) target.join() else target.leave())
      }
    }
    @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
    def sortedPages(): Array[Long] = {
      val cached = ordered
      if (cached != null && cached.length <= 2 * pages.size + 16) cached
      else {
        val numbers = pages.keys.toArray
        java.util.Arrays.sort(numbers)
        ordered = numbers
        numbers
      }
    }
    def nonEmpty: Boolean                = pages.nonEmpty
    def contains(address: Long): Boolean = pages.get(number(address)).exists(_.get(offset(address)))
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    def containsAny(address: Long, size: Int): Boolean = {
      var any = false
      spans(address, size) { (number, offset, length, _) =>
        any = any || pages.get(number).exists { bits =>
          val next = bits.nextSetBit(offset)
          next >= 0 && next < offset + length
        }
      }
      any
    }
    @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
    def add(address: Long, size: Int = 1): Unit = spans(address, size) { (number, offset, length, _) =>
      pages.getOrNull(number) match {
        case null =>
          ordered = null
          val bits = java.util.BitSet(pageSize)
          bits.set(offset, offset + length)
          pages.update(number, bits)
          sync()
        case bits => bits.set(offset, offset + length)
      }
    }
    def remove(address: Long, size: Int = 1): Unit = spans(address, size) { (number, offset, length, _) =>
      pages.get(number).foreach { bits =>
        bits.clear(offset, offset + length)
        if (bits.isEmpty) { val _ = pages.subtractOne(number); sync() }
      }
    }
    @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
    def include(other: Addresses): Unit = other.pages.foreach { (number, added) =>
      pages.getOrNull(number) match {
        case null =>
          ordered = null
          pages.update(number, java.util.BitSet.valueOf(added.toLongArray))
          sync()
        case bits => bits.or(added)
      }
    }
    @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
    def page(number: Long): java.util.BitSet = pages.getOrNull(number) match {
      case null =>
        ordered = null
        val bits = java.util.BitSet(pageSize)
        pages.update(number, bits)
        sync()
        bits
      case bits => bits
    }
    def dropIfEmpty(number: Long): Unit =
      if (pages.get(number).exists(_.isEmpty)) { val _ = pages.subtractOne(number); sync() }
    def clear(): Unit = { pages.clear(); sync() }
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    def addMatching(address: Long, size: Int, into: Addresses): Unit = spans(address, size) {
      (number, offset, length, _) =>
        pages.get(number).foreach { bits =>
          var index = bits.nextSetBit(offset)
          while (index >= 0 && index < offset + length) {
            into.add((number << pageShift) + index.toLong)
            index = bits.nextSetBit(index + 1)
          }
        }
    }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private inline def spans(address: Long, size: Int)(inline f: (Long, Int, Int, Int) => Unit): Unit = {
    var consumed = 0
    while (consumed < size) {
      val current = address + consumed.toLong
      val length  = math.min(pageSize - offset(current), size - consumed)
      f(number(current), offset(current), length, consumed)
      consumed += length
    }
  }

  // the number of shards whose set is occupied; drained counts the times it fell to zero
  private class Census {
    private val holders   = AtomicInteger()
    private val emptied   = AtomicLong()
    def occupied: Boolean = holders.get > 0
    def drained: Long     = emptied.get
    def join(): Unit      = { val _ = holders.incrementAndGet() }
    def leave(): Unit     = if (holders.decrementAndGet() == 0) { val _ = emptied.incrementAndGet() }
  }

  private val missingCensus    = Census()
  private val demandedCensus   = Census()
  private val dirtyCensus      = Census()
  private val unreadableCensus = Census()
  private val issuedCensus     = Census()
  // shards holding pages, unreadable bytes or issued reads, so that an acquire visits only those
  private val populatedShards = AtomicLong()
  private val invalidations   = AtomicLong()
  // the acquire number when the outstanding batch was issued, guarded by every shard lock
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private var issuedAt = 0L

  private val shardCount    = 64
  private val EveryShard    = -1L
  private val SpinLimit     = 512
  private val NoBytes       = Array.emptyByteArray
  private inline val Hit    = 0
  private inline val Fresh  = 1
  private inline val Missed = 2

  /** Answers of one page that reads stamped below their limit may still use. */
  private class Withdrawn {
    val bytes: Array[Byte] = Array.ofDim[Byte](pageSize)
    // the answers that say the client cannot read the byte
    val unreadable: java.util.BitSet = java.util.BitSet(pageSize)
    // disjoint sets of bytes by limit
    private val limits = mutable.LongMap.empty[java.util.BitSet]

    def liveBytes: Long = PageBytes + ValidBytes + limits.size.toLong * ValidBytes

    def isEmpty: Boolean = limits.isEmpty

    def usable(since: Long): java.util.BitSet = {
      val found = java.util.BitSet(pageSize)
      limits.foreachEntry((limit, bits) => if (limit > since) found.or(bits))
      found
    }

    /** Takes those of `offered` that no answer with as late a limit holds. A later limit means the mirror held the
      * answer later, and on a tie the one held came from a current byte, so the one kept is never the older.
      */
    def claim(limit: Long, offered: java.util.BitSet): java.util.BitSet = {
      val claimed = java.util.BitSet.valueOf(offered.toLongArray)
      limits.foreachEntry((held, bits) => if (held >= limit) claimed.andNot(bits))
      if (!claimed.isEmpty) {
        limits.foreachEntry((held, bits) => if (held < limit) bits.andNot(claimed))
        unreadable.andNot(claimed)
        limits.getOrElseUpdate(limit, charged(ValidBytes)(java.util.BitSet(pageSize))).or(claimed)
        prune()
      }
      claimed
    }

    def forget(from: Int, until: Int): Unit = {
      limits.foreachValue(_.clear(from, until))
      prune()
    }

    private def prune(): Unit = {
      val before = limits.size
      limits.filterInPlace((_, bits) => !bits.isEmpty)
      val dropped = before - limits.size
      if (dropped != 0) refund(dropped.toLong * ValidBytes)
    }
  }

  private def rangeBits(from: Int, until: Int): java.util.BitSet = {
    val result = java.util.BitSet(pageSize)
    result.set(from, until)
    result
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private inline def runs(set: java.util.BitSet)(inline f: (Int, Int) => Unit): Unit = {
    var from = set.nextSetBit(0)
    while (from >= 0) {
      val until = set.nextClearBit(from)
      f(from, until)
      from = set.nextSetBit(until)
    }
  }

  /** The page-addressed state of one slice of the address space. Callers hold the slot's lock. */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private class Shard(val slot: Int) {
    val withdrawn: mutable.LongMap[Withdrawn] = mutable.LongMap.empty[Withdrawn]
    val pages: mutable.LongMap[Page]          = mutable.LongMap.empty[Page]
    val missing: Addresses                    = Addresses(Some(missingCensus))
    // requested bytes that the client could not read
    val unreadable: Addresses = Addresses(Some(unreadableCensus))
    val issued: Addresses     = Addresses(Some(issuedCensus))
    // the part of missing that a read is waiting on, as opposed to the rest of its page
    val demanded: Addresses = Addresses(Some(demandedCensus))
    val changed: Addresses  = Addresses(Some(dirtyCensus))
    // in-flight read bytes that an acquire has overtaken
    val stale: Addresses = Addresses()

    private var populated = false

    def settle(): Unit = {
      val now = pages.nonEmpty || unreadable.nonEmpty || issued.nonEmpty
      if (now != populated) {
        populated = now
        val bit = 1L << slot
        val _   = if (now) populatedShards.updateAndGet(_ | bit) else populatedShards.updateAndGet(_ & ~bit)
      }
    }

    def atomicWidth(address: Long): Int in (0, 1, 2, 4, 8) =
      pages.get(number(address)).fold[Int in (0, 1, 2, 4, 8)](0)(_.atomicWidth(offset(address)))

    @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
    def present(number: Long, offset: Int, length: Int): Boolean = {
      val page = pages.getOrNull(number)
      page != null && page.fullyValid(offset, offset + length)
    }

    def copy(number: Long, offset: Int, length: Int, into: Array[Byte], at: Int): Unit =
      Array.copy(pages(number).bytes, offset, into, at, length)

    def valueAt(number: Long, offset: Int, length: Int): Long = {
      val bytes = pages(number).bytes
      var value = 0L
      var index = 0
      while (index < length) { value |= (bytes(offset + index) & 0xffL) << (index * 8); index += 1 }
      value
    }

    /** [[present]] and [[copy]] for a read stamped `since`, which may also use answers withdrawn after it began. */
    def earlier(number: Long, offset: Int, length: Int, since: Long, into: Array[Byte], at: Int): Boolean =
      withdrawn.get(number).exists { kept =>
        val page   = pages.get(number)
        val usable = kept.usable(since)
        usable.andNot(kept.unreadable)
        page.foreach(_.includeValid(usable))
        val found = usable.nextClearBit(offset) >= offset + length
        if (found && into.nonEmpty) {
          Array.copy(kept.bytes, offset, into, at, length)
          page.foreach(_.copyValidInto(offset, offset + length, into, at))
        }
        found
      }

    def unreadableTo(number: Long, offset: Int, length: Int, since: Long): Boolean =
      unreadable.containsAny((number << pageShift) + offset.toLong, length) || since != AddressSpace.Now &&
        withdrawn.get(number).exists { kept =>
          val lost = kept.usable(since)
          lost.and(kept.unreadable)
          pages.get(number).foreach(_.andNotValid(lost))
          lost.and(rangeBits(offset, offset + length))
          !lost.isEmpty
        }

    def unrequested(number: Long, offset: Int, length: Int): Boolean = {
      val page      = pages.get(number)
      val requested = missing.pages.get(number)
      (offset until offset + length).exists(at => !page.exists(_.isValid(at)) && !requested.exists(_.get(at)))
    }

    def retire(address: Long, size: Int = 1): Unit = {
      if (missing.nonEmpty) missing.remove(address, size)
      if (demanded.nonEmpty) demanded.remove(address, size)
    }

    def requestPage(number: Long, from: Int, until: Int, waiting: Boolean): Unit = {
      val base                                = number << pageShift
      def request(start: Int, end: Int): Unit = {
        missing.add(base + start.toLong, end - start)
        if (waiting) demanded.add(base + start.toLong, end - start)
      }
      pages.get(number) match {
        case None       => request(from, until)
        case Some(page) =>
          var gap = page.firstClear(from)
          while (gap < until) {
            val filled = page.nextValid(gap) match { case -1 => until; case next => math.min(next, until) }
            request(gap, filled)
            gap = page.firstClear(filled)
          }
      }
    }

    def requestSpeculative(number: Long, allocation: Option[HostMemoryRange]): Unit =
      allocation match {
        case None        => requestPage(number, 0, pageSize, waiting = false)
        case Some(range) =>
          val base  = number << pageShift
          val from  = math.max(range.address.raw, base) - base
          val until = math.min(range.address.raw + range.size, base + pageSize) - base
          if (from < until) requestPage(number, from.toInt, until.toInt, waiting = false)
      }

    def write(number: Long, offset: Int, length: Int, values: Vec[Byte], consumed: Int, word: Int): Unit = {
      val page = pages.getOrElseUpdate(number, newPage())
      if (page.atomics) page.clearWords(offset, offset + length)
      var at = 0
      while (at < length) { page.bytes(offset + at) = values(consumed + at); at += 1 }
      page.setValid(offset, offset + length)
      if (word != 0) {
        page.atomics = true
        page.markWord(offset, word)
      }
      val address = (number << pageShift) + offset.toLong
      changed.add(address, length)
      if (unreadable.nonEmpty) unreadable.remove(address, length)
      retire(address, length)
    }

    def observe(address: Long, value: Byte): Unit =
      if (!changed.contains(address)) {
        val page  = pages.getOrElseUpdate(number(address), newPage())
        val index = offset(address)
        page.bytes(index) = value
        page.setValid(index, index + 1)
        retire(address)
      }

    private def store(wanted: java.util.BitSet, into: Array[Byte], offset: Int, values: Vec[Byte], consumed: Int)
        : Unit = runs(wanted) { (from, until) =>
      var index = from
      while (index < until) { into(index) = values(consumed + index - offset); index += 1 }
    }

    // `limit` bounds the reads that may use the bytes an acquire overtook
    @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
    def accept(number: Long, offset: Int, length: Int, values: Vec[Byte], consumed: Int, limit: Long): Unit = {
      val base      = (number << pageShift) + offset.toLong
      val wanted    = rangeBits(offset, offset + length)
      val overtaken = stale.pages.getOrNull(number)
      if (overtaken != null) {
        val late = rangeBits(offset, offset + length)
        late.and(overtaken)
        if (!late.isEmpty) {
          val kept = withdrawn.getOrElseUpdate(number, newWithdrawn())
          store(kept.claim(limit, late), kept.bytes, offset, values, consumed)
          wanted.andNot(late)
        }
      }
      pages.get(number).foreach(_.andNotValid(wanted))
      if (!wanted.isEmpty) {
        val page = pages.getOrElseUpdate(number, newPage())
        store(wanted, page.bytes, offset, values, consumed)
        page.addValid(wanted)
      }
      retire(base, length)
      issued.remove(base, length)
      stale.remove(base, length)
    }

    @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
    def requested(number: Long, offset: Int, length: Int): Boolean = {
      val asked = missing.pages.getOrNull(number)
      val sent  = issued.pages.getOrNull(number)
      if (asked == null) sent != null && sent.nextClearBit(offset) >= offset + length
      else if (sent == null) asked.nextClearBit(offset) >= offset + length
      else {
        val both = java.util.BitSet.valueOf(asked.toLongArray)
        both.or(sent)
        both.nextClearBit(offset) >= offset + length
      }
    }

    // requested bytes that no reply carried: the client stopped short of memory it cannot read
    def forgetUnanswered(limit: Long): Unit = {
      issued.pages.foreach { (number, unanswered) =>
        demanded.pages.get(number).foreach { waiting =>
          val lost = java.util.BitSet.valueOf(unanswered.toLongArray)
          lost.and(waiting)
          if (!lost.isEmpty) {
            waiting.andNot(lost)
            demanded.dropIfEmpty(number)
            stale.pages.get(number).foreach { overtaken =>
              val late = java.util.BitSet.valueOf(lost.toLongArray)
              late.and(overtaken)
              if (!late.isEmpty) {
                val kept = withdrawn.getOrElseUpdate(number, newWithdrawn())
                kept.unreadable.or(kept.claim(limit, late))
                lost.andNot(late)
              }
            }
            if (!lost.isEmpty) unreadable.page(number).or(lost)
          }
        }
        missing.pages.get(number).foreach(requested => requested.andNot(unanswered))
        missing.dropIfEmpty(number)
      }
      abandon()
    }

    def abandon(): Unit = {
      issued.clear()
      stale.clear()
    }

    private def clean(number: Long, page: Page, from: Int, until: Int): java.util.BitSet = {
      val found = rangeBits(from, until)
      page.retainValid(found)
      changed.pages.get(number).foreach(found.andNot)
      found
    }

    // moves the clean answers in [from, until) out of reach of the reads stamped `acquire` or later
    private def withdraw(number: Long, from: Int, until: Int, acquire: Long): Unit = {
      // dirty bytes are valid, so equal counts leave nothing to withdraw
      pages.get(number)
        .filter(page => page.validSize > changed.pages.get(number).fold(0)(_.cardinality))
        .foreach { page =>
          val dropped = clean(number, page, from, until)
          if (!dropped.isEmpty) {
            val kept = withdrawn.getOrElseUpdate(number, newWithdrawn())
            runs(kept.claim(acquire, dropped))((start, end) =>
              Array.copy(page.bytes, start, kept.bytes, start, end - start)
            )
            page.clearValid(dropped)
          }
        }
      unreadable.pages.get(number).foreach { marked =>
        val dropped = rangeBits(from, until)
        dropped.and(marked)
        if (!dropped.isEmpty) {
          val kept = withdrawn.getOrElseUpdate(number, newWithdrawn())
          kept.unreadable.or(kept.claim(acquire, dropped))
          unreadable.remove((number << pageShift) + from.toLong, until - from)
        }
      }
    }

    def invalidate(number: Long, offset: Int, length: Int, acquire: Long): Unit = {
      issued.addMatching((number << pageShift) + offset.toLong, length, stale)
      withdraw(number, offset, offset + length, acquire)
    }

    def invalidateAll(acquire: Long): Unit = {
      stale.include(issued)
      unreadable.pages.keys.toArray.foreach(withdraw(_, 0, pageSize, acquire))
      pages.filterInPlace { (number, page) =>
        withdraw(number, 0, pageSize, acquire)
        val kept = page.hasValid
        if (!kept) retirePage(page)
        kept
      }
    }

    def discard(number: Long, offset: Int, length: Int): Unit = {
      pages.get(number).foreach(page => page.clearValid(clean(number, page, offset, offset + length)))
      withdrawn.get(number).foreach { kept =>
        kept.forget(offset, offset + length)
        if (kept.isEmpty) {
          val _ = withdrawn.subtractOne(number)
          refund(kept.liveBytes)
        }
      }
    }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var", "scalafix:DisableSyntax.null"))
  private class Slot(index: Int) {
    val lock: ReentrantLock           = ReentrantLock()
    private var created: Shard | Null = null
    def shard: Shard                  = {
      val existing = created
      if (existing != null) existing
      else {
        val fresh = Shard(index)
        created = fresh
        fresh
      }
    }
    def existing: Shard | Null = created
  }

  private val slots = Array.tabulate(shardCount)(Slot(_))

  private def shardAt(number: Long): Shard = slots(shardIndex(number)).shard

  private def shardIndex(number: Long): Int = (number & 63L).toInt

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  private def populated: Array[Shard] = {
    val found = mutable.ArrayBuffer.empty[Shard]
    slots.foreach { slot =>
      val shard = slot.existing
      if (shard != null) found += shard
    }
    found.toArray
  }

  // the shards holding pages `first` to `last`
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def touching(first: Long, last: Long): Long =
    if (last - first >= 63L) EveryShard
    else {
      var mask    = 0L
      var current = first
      while (current <= last) { mask |= 1L << shardIndex(current); current += 1 }
      mask
    }

  private def touching(ranges: Vec[HostMemoryRange]): Long =
    ranges.foldLeft(0L) { (mask, range) =>
      if (mask == EveryShard) mask
      else mask | touching(number(range.address.raw), number(range.address.raw + range.size - 1))
    }

  // holds are short, so a brief spin avoids parking behind a lane that is about to release
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def acquire(lock: ReentrantLock): Unit = {
    var spins = 0
    while (spins < SpinLimit && !lock.tryLock()) { PlatformConcurrency.onSpinWait(); spins += 1 }
    if (spins == SpinLimit) lock.lock()
  }

  /** Runs `body` holding the locks of the shards in `mask` in ascending order, which makes them deadlock free. */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var", "scalafix:DisableSyntax.null"))
  private inline def locked[A](mask: Long)(inline body: => A): A = {
    var pending = mask
    while (pending != 0L) {
      acquire(slots(java.lang.Long.numberOfTrailingZeros(pending)).lock)
      pending &= pending - 1L
    }
    try body
    finally {
      // descending, so that the first lock is released only once every shard has settled
      var held = mask
      while (held != 0L) {
        val last  = 63 - java.lang.Long.numberOfLeadingZeros(held)
        val slot  = slots(last)
        val shard = slot.existing
        if (shard != null) shard.settle()
        slot.lock.unlock()
        held &= ~(1L << last)
      }
    }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var", "scalafix:DisableSyntax.null"))
  private inline def inShards(mask: Long)(inline f: Shard => Unit): Unit = {
    var pending = mask
    while (pending != 0L) {
      val shard = slots(java.lang.Long.numberOfTrailingZeros(pending)).existing
      if (shard != null) f(shard)
      pending &= pending - 1L
    }
  }

  private def bytes(address: Long, size: Int): Vec[Byte] = {
    val result = Array.ofDim[Byte](size)
    spans(address, size)((number, offset, length, consumed) =>
      shardAt(number).copy(number, offset, length, result, consumed)
    )
    Vec.unsafeWrapArray(result)
  }

  private def atomicWidth(address: Long): Int in (0, 1, 2, 4, 8) = shardAt(number(address)).atomicWidth(address)

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def selectedDirty(selected: Vec[HostMemoryRange]): Addresses = {
    val result = Addresses()
    val masks  = mutable.LongMap.empty[java.util.BitSet]
    selected.foreach { range =>
      val last    = range.address.raw + range.size
      var address = range.address.raw
      while (address < last) {
        val number = address >> pageShift
        val base   = number << pageShift
        val end    = math.min(base + pageSize, last)
        if (shardAt(number).changed.pages.contains(number))
          masks.getOrElseUpdate(number, java.util.BitSet(pageSize)).set((address - base).toInt, (end - base).toInt)
        address = base + pageSize
      }
    }
    masks.foreach { (number, mask) =>
      val shard = shardAt(number)
      shard.changed.pages.get(number).foreach { dirty =>
        shard.pages.get(number).foreach { page =>
          val base = number << pageShift
          page.expandAtomics(mask)
          mask.and(dirty)
          var offset = mask.nextSetBit(0)
          while (offset >= 0) {
            val end = math.min(mask.nextClearBit(offset), pageSize)
            result.add(base + offset.toLong, end - offset)
            offset = mask.nextSetBit(end)
          }
        }
      }
    }
    result
  }

  private val maxWindow = math.max(1, maxBatchBytes.raw / pageSize)
  // end page of a scan's latest window -> that window's length in pages
  private val scans = mutable.LongMap.empty[Int]

  // the pages [start, end) to fetch for a first miss on pages [first, last]; a miss within one window of the end of an
  // earlier window continues that scan with a window twice as long
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def window(first: Long, last: Long): (Long, Long) = {
    var prior = -1L
    scans.foreach((end, length) => if (end <= first && first - end <= length && end > prior) prior = end)
    val start = if (prior < 0) first else prior
    val count = if (prior < 0) 1 else math.min(maxWindow, 2 * scans(prior))
    val end   = math.max(start + count, last + 1)
    if (prior >= 0) scans.subtractOne(prior)
    else if (scans.size >= 64) scans.clear()
    scans.update(end, (end - start).toInt)
    (start, end)
  }

  // copies the bytes if all are valid. Otherwise demands the invalid ones, and with `windowed` also fetches ahead; a
  // first miss reports Fresh instead when it needs `windowed`, so the caller can take every shard for the window
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def attempt(
      begin: Long,
      size: Int,
      result: Array[Byte],
      allocation: => Option[HostMemoryRange],
      windowed: Boolean,
      since: Long
  ): Int = {
    var absent = false
    var fresh  = false
    spans(begin, size) { (number, offset, length, consumed) =>
      val shard = shardAt(number)
      if (shard.present(number, offset, length)) {
        if (!absent && result.nonEmpty) shard.copy(number, offset, length, result, consumed)
      } else if (since == AddressSpace.Now || !shard.earlier(number, offset, length, since, result, consumed)) {
        absent = true
        fresh = fresh || shard.unrequested(number, offset, length)
      }
    }
    if (!absent) Hit
    else if (fresh && !windowed) Fresh
    else {
      if (fresh) {
        val bounds       = allocation
        val (start, end) = window(number(begin), number(begin + size - 1))
        var current      = start
        while (current < end) { shardAt(current).requestSpeculative(current, bounds); current += 1 }
      }
      spans(begin, size)((number, offset, length, _) =>
        shardAt(number).requestPage(number, offset, offset + length, waiting = true)
      )
      Missed
    }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  def read(stamped: StampedRead, allocation: => Option[HostMemoryRange]): Option[Vec[Byte]] =
    if (stamped.size == 0) Some(Vec.empty[Byte])
    else {
      val begin  = stamped.address.raw
      val first  = number(begin)
      val result = Array.ofDim[Byte](stamped.size)
      var code   =
        locked(touching(first, number(begin + stamped.size - 1)))(
          attempt(begin, stamped.size, result, allocation, false, stamped.since)
        )
      if (code == Fresh)
        code = locked(EveryShard)(attempt(begin, stamped.size, result, allocation, true, stamped.since))
      if (code == Hit) Some(Vec.unsafeWrapArray(result)) else None
    }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  def peek(stamped: StampedRead, into: LongRef): Boolean =
    if (stamped.size == 0) { into.elem = 0L; true }
    else {
      val begin = stamped.address.raw
      var value = 0L
      var hit   = true
      locked(touching(number(begin), number(begin + stamped.size - 1))) {
        spans(begin, stamped.size) { (number, offset, length, consumed) =>
          val shard = shardAt(number)
          if (hit && shard.present(number, offset, length)) value |=
            shard.valueAt(number, offset, length) << (consumed * 8)
          else hit = false
        }
      }
      if (hit) into.elem = value
      hit
    }

  /** Demands the invalid bytes of `count` reads in one pass over the shards they touch, without copying. Returns
    * whether any read has bytes still to arrive.
    */
  // one call per pointer argument of a launch, beside a locked update of the mirror
  @SuppressWarnings(Array("scalafix:DisableSyntax.var", "bonsai:unspecialised-function"))
  def stage(
      addresses: Array[Long],
      sizes: Array[Int],
      count: Int,
      allocation: Long => Option[HostMemoryRange]
  ): Boolean = {
    var mask = 0L
    var at   = 0
    while (at < count) {
      if (sizes(at) > 0) mask |= touching(number(addresses(at)), number(addresses(at) + sizes(at) - 1))
      at += 1
    }
    var missed = false
    var fresh  = List.empty[Int]
    locked(mask) {
      at = 0
      while (at < count) {
        if (sizes(at) > 0) {
          val begin = addresses(at)
          attempt(begin, sizes(at), NoBytes, allocation(begin), windowed = false, AddressSpace.Now) match {
            case Hit   => ()
            case Fresh => missed = true; fresh = at :: fresh
            case _     => missed = true
          }
        }
        at += 1
      }
    }
    if (fresh.nonEmpty)
      locked(EveryShard)(fresh.foreach { index =>
        val begin = addresses(index)
        val _     = attempt(begin, sizes(index), NoBytes, allocation(begin), windowed = true, AddressSpace.Now)
      })
    missed
  }

  /** Applies `update` to the aligned word at `address` in one step against every other access to the mirror, returning
    * the previous value. The word is fetched like a read when absent, and left dirty with an atomic width.
    */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  def modify(
      address: GuestAddress,
      size: Int in (1, 2, 4, 8),
      allocation: => Option[HostMemoryRange],
      since: Long = AddressSpace.Now
  )(update: Long => Long): Option[Long] = {
    val begin                     = address.raw
    val first                     = number(begin)
    val buffer                    = Array.ofDim[Byte](size)
    var previous                  = 0L
    def published(code: Int): Int = {
      if (code == Hit) {
        val width = size.widen[Int in 0 ~ 8]
        previous = LittleEndian.decode(buffer, 0, width)
        LittleEndian.write(update(previous), buffer, 0, width)
        shardAt(first).write(first, offset(begin), size, Vec.unsafeWrapArray(buffer), 0, size)
      }
      code
    }
    def runLocal(mask: Long): Int = locked(mask) {
      published(attempt(begin, size, buffer, allocation, windowed = false, since))
    }
    def runEvery: Int = locked(EveryShard) {
      published(attempt(begin, size, buffer, allocation, windowed = true, since))
    }
    var code = runLocal(1L << shardIndex(first))
    if (code == Fresh) code = runEvery
    if (code == Hit) Some(previous) else None
  }

  def write(at: GuestAddress, values: Vec[Byte], atomicWidth: Int in (0, 1, 2, 4, 8) = 0): Unit =
    if (values.nonEmpty) {
      val address = at.raw
      // Preserve the width of naturally aligned stores when publishing a batch.
      // Mixed-width overlapping accesses do not have a cross-agent atomicity guarantee.
      val word: Int = if (atomicWidth != 0 && address % atomicWidth == 0) atomicWidth else 0
      locked(touching(number(address), number(address + values.size - 1))) {
        spans(address, values.size)((number, offset, length, consumed) =>
          shardAt(number).write(number, offset, length, values, consumed, if (consumed == 0) word else 0)
        )
      }
    }

  /** Counts system invalidations, so an observation made earlier can be recognised as possibly out of date. */
  def generation: Long = invalidations.get

  /** Record a value returned by a native atomic operation without making it dirty for publication. An observation that
    * began at `since` is dropped once a system invalidation has happened after it, because the host may have changed
    * the word in between.
    */
  def observeAtomic(address: GuestAddress, values: Vec[Byte], since: Long): Unit =
    if (values.nonEmpty)
      locked(1L | touching(number(address.raw), number(address.raw + values.size - 1))) {
        if (since == invalidations.get)
          values.zipWithIndex.foreach { case (value, position) =>
            val target = address.raw + position.toLong
            shardAt(number(target)).observe(target, value)
          }
      }

  // the first byte at or after `from` in the page that belongs to a naturally aligned atomic word of any width
  private def nextAtomicByte(page: Page, from: Int): Int = {
    def next(width: Int): Int = page.wordNextSet(width, from / width) match {
      case -1    => Int.MaxValue
      case index => index * width
    }
    math.min(math.min(next(8), next(4)), math.min(next(2), next(1)))
  }

  private val wordWidths = List(2, 4, 8)

  // the length of the leading part of `[from, until)` over which the page's atomic width stays that of `from`
  private def uniformWidth(page: Page, from: Int, until: Int): Int = {
    val width = page.atomicWidth(from)
    if (width == 0) math.min(until, nextAtomicByte(page, from)) - from
    else {
      val first = from / width
      val last  = math.min(page.wordNextClear(width, first), (until + width - 1) / width)
      val wider = wordWidths.filter(_ > width).map(w =>
        page.wordNextSet(w, from / w) match {
          case -1    => Int.MaxValue
          case index => math.max(index * w, from + 1)
        }
      )
      math.min(math.min(until, last * width), wider.foldLeft(Int.MaxValue)(math.min)) - from
    }
  }

  private def flushRun(chunks: mutable.ArrayBuffer[HostMemoryRange], start: Long, size: Int): Unit =
    if (size > 0) chunks += HostMemoryRange(GuestAddress(start), size.toLong.unsafe[Long > 0])

  /** Visits the pages of several disjoint sets in ascending order. */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private class Cursor(sources: Array[Addresses]) {
    private val ordered   = sources.map(_.sortedPages())
    private val positions = Array.ofDim[Int](sources.length)
    private var current   = 0

    /** The next page number, or -1 once every page has been visited. */
    def next(): Long = {
      var best  = -1
      var least = Long.MaxValue
      var at    = 0
      while (at < ordered.length) {
        val position = positions(at)
        if (position < ordered(at).length && (best < 0 || ordered(at)(position) < least)) {
          best = at
          least = ordered(at)(position)
        }
        at += 1
      }
      if (best < 0) -1L
      else {
        positions(best) += 1
        current = best
        least
      }
    }

    /** The bits of the page last returned, null if it has left its set since the order was taken. */
    def bits(number: Long): java.util.BitSet | Null = sources(current).pages.getOrNull(number)
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var", "scalafix:DisableSyntax.null"))
  private def storeRanges(cursor: Cursor): Vec[HostMemoryRange] = {
    val chunks        = mutable.ArrayBuffer.empty[HostMemoryRange]
    var remaining     = maxBatchBytes.raw
    var start         = 0L
    var size          = 0
    var width         = 0
    var capacity      = 0
    var full          = false
    def close(): Unit = { flushRun(chunks, start, size); size = 0 }
    var number        = cursor.next()
    while (number >= 0 && !full) {
      val bits = cursor.bits(number)
      if (bits != null) {
        val page = shardAt(number).pages(number)
        val base = number << pageShift
        var from = bits.nextSetBit(0)
        while (from >= 0 && !full) {
          val until = bits.nextClearBit(from)
          var at    = from
          while (at < until && !full) {
            val sw: Int = page.atomicWidth(at)
            val length  = math.max(1, uniformWidth(page, at, until))
            val address = base + at.toLong
            if (size > 0 && start + size == address && width == sw && size < capacity) {
              val take = math.min(length, capacity - size)
              size += take
              remaining -= take
              at += take
            } else {
              close()
              val unit = math.max(1, sw)
              if (chunks.size >= maxBatchRanges || remaining < unit) full = true
              else {
                capacity = math.min(65536, remaining / unit * unit)
                val take = math.min(length, capacity)
                start = address
                size = take
                width = sw
                remaining -= take
                at += take
              }
            }
          }
          from = bits.nextSetBit(until)
        }
      }
      number = cursor.next()
    }
    close()
    Vec.from(chunks)
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var", "scalafix:DisableSyntax.null"))
  private def readRanges(cursor: Cursor): Vec[HostMemoryRange] = {
    val chunks        = mutable.ArrayBuffer.empty[HostMemoryRange]
    var remaining     = maxBatchBytes.raw
    var full          = false
    var start         = 0L
    var size          = 0
    def close(): Unit = { flushRun(chunks, start, size); size = 0 }
    var number        = cursor.next()
    while (number >= 0 && !full && remaining > 0) {
      val base = number << pageShift
      val bits = cursor.bits(number)
      if (bits != null) {
        var from = bits.nextSetBit(0)
        while (from >= 0 && !full && remaining > 0) {
          val end = bits.nextClearBit(from)
          var at  = from
          while (at < end && !full && remaining > 0) {
            val address = base + at.toLong
            if (size == 0 || start + size != address) {
              close()
              full = chunks.size >= maxBatchRanges
              start = address
            }
            if (!full) {
              val take = math.min(end - at, remaining)
              size += take
              at += take
              remaining -= take
            }
          }
          from = bits.nextSetBit(end)
        }
      }
      number = cursor.next()
    }
    close()
    Vec.from(chunks)
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  def isUnreadable(stamped: StampedRead): Boolean = (stamped.since != AddressSpace.Now || unreadableCensus.occupied) &&
    stamped.size > 0 && {
      val begin = stamped.address.raw
      locked(touching(number(begin), number(begin + stamped.size - 1))) {
        var any = false
        spans(begin, stamped.size)((number, offset, length, _) =>
          any = any || shardAt(number).unreadableTo(number, offset, length, stamped.since)
        )
        any
      }
    }

  def hasPending: Boolean = demandedCensus.occupied
  def hasDirty: Boolean   = dirtyCensus.occupied

  def hasDirty(selected: Vec[HostMemoryRange]): Boolean = dirtyCensus.occupied &&
    locked(touching(selected))(selectedDirty(selected).nonEmpty)

  /** Counts transitions of the demanded bytes from some to none, which release the waiting readers. */
  def drains: Long = demandedCensus.drained

  def awaitingReply: Boolean = issuedCensus.occupied

  def requests(): Vec[HostMemoryRange] =
    if (!missingCensus.occupied) Vec.empty[HostMemoryRange]
    else
      locked(EveryShard) {
        // only the latest request can still be answered, so earlier unsent ones must not count as in flight
        populated.foreach(_.abandon())
        issuedAt = invalidations.get
        val result = readRanges(Cursor(populated.map(_.missing)))
        result.foreach(range =>
          spans(range.address.raw, range.size.toIntExact)((number, offset, length, _) =>
            shardAt(number).issued.add((number << pageShift) + offset.toLong, length)
          )
        )
        result
      }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  def supply(values: Vec[HostMemoryBytes]): Either[NonEmpty[String], Unit] = locked(EveryShard) {
    val valid = values.forall { value =>
      var all = true
      spans(value.address.raw, value.bytes.size)((number, offset, length, _) =>
        all = all && shardAt(number).requested(number, offset, length)
      )
      all
    }
    if (!valid) {
      populated.foreach(_.abandon())
      Left("host memory reply includes bytes that were not requested")
    } else {
      values.foreach { value =>
        spans(value.address.raw, value.bytes.size)((number, offset, length, consumed) =>
          shardAt(number).accept(number, offset, length, value.bytes, consumed, issuedAt + 1)
        )
      }
      populated.foreach(_.forgetUnanswered(issuedAt + 1))
      Right(())
    }
  }

  private def take(sources: Array[Addresses]): Vec[HostMemoryBytes] = {
    val result = storeRanges(Cursor(sources)).map { range =>
      HostMemoryBytes(range.address, bytes(range.address.raw, range.size.toIntExact), atomicWidth(range.address.raw))
    }
    result.foreach(range =>
      spans(range.address.raw, range.bytes.size)((number, offset, length, _) =>
        shardAt(number).changed.remove((number << pageShift) + offset.toLong, length)
      )
    )
    result
  }

  def takeDirty(): Vec[HostMemoryBytes] =
    if (!dirtyCensus.occupied) Vec.empty[HostMemoryBytes]
    else locked(EveryShard)(take(populated.map(_.changed)))

  def takeDirty(selected: Vec[HostMemoryRange]): Vec[HostMemoryBytes] =
    if (!dirtyCensus.occupied) Vec.empty[HostMemoryBytes]
    else locked(touching(selected))(take(Array(selectedDirty(selected))))

  /** An acquire of `selected`, for a system-scope load: later reads of those bytes see only what is fetched after this
    * call. Unpublished writes stay.
    */
  def invalidateClean(selected: Vec[HostMemoryRange]): Unit = locked(touching(selected)) {
    val acquire = invalidations.incrementAndGet()
    selected.foreach { range =>
      spans(range.address.raw, range.size.toIntExact)((number, offset, length, _) =>
        shardAt(number).invalidate(number, offset, length, acquire)
      )
    }
  }

  /** Drops every answer for the clean bytes of `ranges`, including those withdrawn for earlier reads. */
  def discard(ranges: Vec[HostMemoryRange]): Unit = locked(touching(ranges)) {
    ranges.foreach { range =>
      spans(range.address.raw, range.size.toIntExact)((number, offset, length, _) =>
        shardAt(number).discard(number, offset, length)
      )
    }
  }

  /** An acquire of every address: later reads see only what is fetched after this call. Unpublished writes stay. */
  def invalidateClean(): Unit =
    // batches are issued and answered under every lock, so holding the first orders this acquire's number against them
    locked(1L) {
      val acquire = invalidations.incrementAndGet()
      val others  = populatedShards.get & ~1L
      locked(others)(inShards(others | 1L)(_.invalidateAll(acquire)))
    }
}
