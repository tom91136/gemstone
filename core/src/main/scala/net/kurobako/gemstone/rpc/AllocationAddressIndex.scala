package net.kurobako.gemstone.rpc

import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.vm.AddressSpace
import scala.collection.immutable
import scala.collection.mutable

private object AllocationAddressIndex {

  object Entry {
    def apply(id: AllocationId, allocation: StoredAllocation): Entry = new Entry(id, allocation)
  }

  class Entry private (val id: AllocationId, val allocation: StoredAllocation) {
    def base: GuestAddress = allocation.base
    def size: Long > 0     = allocation.size

    /** Only for addresses this entry resolved. */
    def offsetOf(address: GuestAddress): Long >= 0 = (address.raw - base.raw).unsafe[Long >= 0]
  }

  type Entries = Array[Entry]

  @SuppressWarnings(Array("scalafix:BannedSyntax.explicit-new"))
  val Empty: AllocationAddressIndex =
    new AllocationAddressIndex(Array.empty, Array.empty, immutable.Vector.empty, 0, 0)

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def windowMask(aliases: Entries, synthetic: Entries): Int = {
    var mask = 0
    aliases.foreach(entry => mask |= AddressSpace.nvidiaWindowMask(entry.base.raw, entry.size.raw))
    synthetic.foreach(entry => mask |= AddressSpace.nvidiaWindowMask(entry.base.raw, entry.size.raw))
    mask
  }

  /** The number of bases at or below `address`, in unsigned order. */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def upperBound(entries: Entries, address: Long): Int = {
    var low  = 0
    var high = entries.length
    while (low < high) {
      val middle = (low + high) >>> 1
      if (java.lang.Long.compareUnsigned(entries(middle).base.raw, address) <= 0) low = middle + 1
      else high = middle
    }
    low
  }

  /** The unsigned span `[low, high)` around an address in which no allocation starts or ends, and the entry (or null)
    * that holds all of it.
    */
  case class Run(low: Long, high: Long, entry: Entry | Null)

  private def inserted(entries: Entries, entry: Entry): Entries = {
    val at     = upperBound(entries, entry.base.raw)
    val result = Array.ofDim[Entry](entries.length + 1)
    System.arraycopy(entries, 0, result, 0, at)
    result(at) = entry
    System.arraycopy(entries, at, result, at + 1, entries.length - at)
    result
  }

  private def without(entries: Entries, entry: Entry): Entries = {
    val at = entries.indexWhere(_ eq entry)
    if (at < 0) entries
    else {
      val result = Array.ofDim[Entry](entries.length - 1)
      System.arraycopy(entries, 0, result, 0, at)
      System.arraycopy(entries, at + 1, result, at, entries.length - at - 1)
      result
    }
  }
}

/** Immutable address snapshot, published with the allocation map. Readers need neither locks nor map iterators. Client
  * aliases are disjoint and so are synthetic ranges, but an alias may overlap a synthetic range (CUDA device addresses
  * start at the synthetic base); an alias then takes precedence.
  */
private class AllocationAddressIndex private (
    private val aliases: AllocationAddressIndex.Entries,
    private val synthetic: AllocationAddressIndex.Entries,
    private val byId: immutable.Vector[AllocationAddressIndex.Entry | Null],
    private val hostBackedCount: Int,
    private val windows: Int
) {
  import AllocationAddressIndex.*

  def hasHostBacked: Boolean = hostBackedCount > 0
  def nvidiaWindows: Int     = windows

  @SuppressWarnings(Array("scalafix:DisableSyntax.null", "scalafix:BannedSyntax.explicit-new"))
  def updated(id: AllocationId, allocation: StoredAllocation): AllocationAddressIndex = {
    val previous  = removed(id)
    val entry     = Entry(id, allocation)
    val position  = (id.raw - 1L).toInt
    val aliases   = if (allocation.aliased) inserted(previous.aliases, entry) else previous.aliases
    val synthetic = if (allocation.aliased) previous.synthetic else inserted(previous.synthetic, entry)
    new AllocationAddressIndex(
      aliases,
      synthetic,
      previous.byId.padTo(position + 1, null).updated(position, entry),
      previous.hostBackedCount + (if (allocation.hostBacked) 1 else 0),
      windowMask(aliases, synthetic)
    )
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.null", "scalafix:BannedSyntax.explicit-new"))
  def removed(id: AllocationId): AllocationAddressIndex = {
    val existing = entry(id)
    if (existing eq null) this
    else {
      val keptAliases   = without(aliases, existing)
      val keptSynthetic = without(synthetic, existing)
      new AllocationAddressIndex(
        keptAliases,
        keptSynthetic,
        byId.updated((id.raw - 1L).toInt, null),
        hostBackedCount - (if (existing.allocation.hostBacked) 1 else 0),
        windowMask(keptAliases, keptSynthetic)
      )
    }
  }

  def allocations: Iterable[StoredAllocation] = byId.view.collect { case entry: Entry => entry.allocation }

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  def entry(id: AllocationId): Entry | Null =
    if (id.raw <= byId.length.toLong) byId((id.raw - 1L).toInt) else null

  /** The entry backing the whole range, preferring an alias; null when none does. */
  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  def resolve(address: GuestAddress, size: Int >= 0): Entry | Null = {
    val alias = search(aliases, address.raw, size)
    if (alias != null) alias else search(synthetic, address.raw, size)
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  def findAlias(address: GuestAddress, size: Int >= 0): Option[(AllocationId, Long >= 0)] = {
    val entry = search(aliases, address.raw, size)
    if (entry == null) None else Some(entry.id -> entry.offsetOf(address))
  }

  def overlapsAlias(address: Long, size: Long): Boolean = {
    val above    = upperBound(aliases, address)
    val previous =
      if (above == 0) false
      else {
        val entry = aliases(above - 1)
        entry.base.raw + entry.size.raw > address
      }
    previous || (above < aliases.length && aliases(above).base.raw < address + size)
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  def resolveRounded(address: GuestAddress, size: Int >= 0, rounding: Long > 0): Entry | Null = {
    val exact = resolve(address, size)
    if (exact != null) exact
    else if (address.raw < 0 || address.raw > Long.MaxValue - size || resolve(address, 1) != null) null
    else {
      val below = nearestBelow(address.raw)
      if (below == null) null
      else {
        val end = below.base.raw + below.size.raw
        if (end < below.base.raw || address.raw < end) null
        else {
          val rounded = roundedUp(end, rounding.raw)
          val next    = nearestAbove(address.raw)
          val limit   = if (java.lang.Long.compareUnsigned(next, rounded) < 0) next else rounded
          if (address.raw + size <= limit) below else null
        }
      }
    }
  }

  private def roundedUp(end: Long, rounding: Long): Long =
    if (end > Long.MaxValue - (rounding - 1L)) Long.MaxValue else (end + rounding - 1L) / rounding * rounding

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  private def nearestBelow(address: Long): Entry | Null = {
    val alias     = entryBelow(aliases, address)
    val synthetic = entryBelow(this.synthetic, address)
    if (alias == null) synthetic
    else if (synthetic == null) alias
    else if (java.lang.Long.compareUnsigned(synthetic.base.raw, alias.base.raw) > 0) synthetic
    else alias
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  private def entryBelow(entries: Entries, address: Long): Entry | Null = {
    val at = upperBound(entries, address)
    if (at == 0) null else entries(at - 1)
  }

  private def nearestAbove(address: Long): Long = {
    val alias     = entryAbove(aliases, address)
    val synthetic = entryAbove(this.synthetic, address)
    if (java.lang.Long.compareUnsigned(alias, synthetic) <= 0) alias else synthetic
  }

  private def entryAbove(entries: Entries, address: Long): Long = {
    val at = upperBound(entries, address)
    if (at == entries.length) Long.MaxValue else entries(at).base.raw
  }

  /** The span around `address` over which every lookup resolves to the same entry. */
  def run(address: Long): Run = computeRun(address)

  @SuppressWarnings(Array("scalafix:DisableSyntax.var", "scalafix:DisableSyntax.null"))
  private def computeRun(address: Long): Run = {
    var low        = 0L
    var high       = -1L
    var aliasAbove = -1
    var synAbove   = -1
    var which      = 0
    while (which < 2) {
      val entries = if (which == 0) aliases else synthetic
      val above   = upperBound(entries, address)
      if (which == 0) aliasAbove = above else synAbove = above
      if (above > 0) {
        val start = entries(above - 1).base.raw
        val end   = start + entries(above - 1).size.raw
        if (java.lang.Long.compareUnsigned(start, low) > 0) low = start
        if (java.lang.Long.compareUnsigned(end, address) <= 0) {
          if (java.lang.Long.compareUnsigned(end, low) > 0) low = end
        } else if (java.lang.Long.compareUnsigned(end, high) < 0) high = end
      }
      if (above < entries.length && java.lang.Long.compareUnsigned(entries(above).base.raw, high) < 0)
        high = entries(above).base.raw
      which += 1
    }
    val entry =
      if (aliasAbove > 0 && holds(aliases, aliasAbove - 1, address)) aliases(aliasAbove - 1)
      else if (synAbove > 0 && holds(synthetic, synAbove - 1, address)) synthetic(synAbove - 1)
      else null
    Run(low, high, entry)
  }

  private def holds(entries: Entries, at: Int, address: Long): Boolean =
    AddressRanges.containsUnsigned(entries(at).base.raw, entries(at).size.raw, address, 1)

  /** Allocation boundaries strictly between `begin` and `end`, unsorted and possibly repeated. */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  def boundaries(begin: Long, end: Long, into: mutable.ArrayBuilder.ofLong): Unit = {
    def collect(entries: Entries): Unit = {
      // Ranges are disjoint, so the range before the first base above `begin` is the only earlier one that may cross it.
      var index = math.max(0, upperBound(entries, begin) - 1)
      while (index < entries.length && entries(index).base.raw < end) {
        val start = entries(index).base.raw
        val limit = start + entries(index).size.raw
        if (start > begin) into.addOne(start)
        if (limit > begin && limit < end) into.addOne(limit)
        index += 1
      }
    }
    collect(aliases)
    collect(synthetic)
  }

  // Among disjoint ranges the last base at or below the address is the candidate, so a zero-width lookup at a shared
  // boundary resolves to the range that starts there.
  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  private def search(entries: Entries, address: Long, size: Int): Entry | Null = {
    val candidate = upperBound(entries, address)
    if (candidate == 0) null
    else {
      val entry = entries(candidate - 1)
      if (AddressRanges.containsUnsigned(entry.base.raw, entry.size.raw, address, size)) entry else null
    }
  }
}
