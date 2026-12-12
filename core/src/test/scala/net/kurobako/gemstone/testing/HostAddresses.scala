package net.kurobako.gemstone.testing

import net.kurobako.gemstone.memory.*

/** Values a host program's user-space pointer can take, derived from the selected layout: the bottom and top of the
  * range, a mid-range address below the reserved range, an address just below and just above it, and one address just
  * below every window the layout maps below the host user limit. The reserved range itself is excluded: the host cannot
  * hold a pointer there.
  */
object HostAddresses {
  val Bottom: Long = 0x10000L
  val Top: Long    = AddressLayout.HostUserLimit - 0x1000L

  /** Half the reserved base: a mid-range address below the reserved range. */
  val Middle: Long = AddressLayout.ReservedBase / 2

  /** Just below the reserved range, and one just past it, reachable on larger address spaces. */
  val BelowReserved: Long = AddressLayout.ReservedBase - 0x1000L
  val AboveReserved: Long = AddressLayout.ReservedLimit + 0x1000L

  /** An address the host cannot hold: inside the range the native shims reserve, or beyond every user-space pointer. */
  def guestOnly(address: Long): Boolean =
    (address >= AddressLayout.ReservedBase && address < AddressLayout.ReservedLimit) ||
      java.lang.Long.compareUnsigned(address, AddressLayout.HostUserLimit) >= 0

  /** One address just below every window the layout maps below the host user limit; none is an allocation. */
  private val windowSamples: List[Long] =
    AddressLayout.Windows.collect { case (_, base, _) if base < AddressLayout.HostUserLimit => base - 0x1000L }

  val Samples: List[Long] = List(Bottom, Middle, BelowReserved, AboveReserved, Top) ++ windowSamples.distinct

  /** Samples clear of the 4 GiB generic window an NVIDIA machine reads as thread-local storage. */
  val AboveLocalWindow: List[Long] = Samples.filter(_ >= 0x100000000L)
}
