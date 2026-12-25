package net.kurobako.gemstone.isa.nvidia

import net.kurobako.gemstone.memory.*

/** Virtual-address apertures shared by the NVIDIA execution backend. */
private[isa] object VMAddressSpace {
  inline val LocalLimit = 0x100000000L
  // NVIDIA's generic shared and local windows each span this much from a multiple of it.
  inline val WindowBytes     = 0x1000000L
  inline val LocalWindowBase = 0x1000000L
  // PTX bounds a thread's local storage to 512 KiB, which a frame that allocates from its stack may take whole.
  inline val LocalFrameSize = 0x80000L
  // frames this far apart keep literal local addresses private, and 512 of them fit the window
  inline val LocalFrameStride = 0x8000L
  // the driver keeps 576 bytes of each thread's local memory above its stack top, which ends the local window
  inline val LocalReserveBytes = 0x240L
  inline val StackTop          = WindowBytes - LocalReserveBytes
  inline val DefaultStackBytes = 1024L
  inline val SharedBase        = 0x10000000L
  inline val SharedLimit       = 0x40000000L
  inline val ParameterBase     = AddressLayout.NvidiaParameterBase
  @SuppressWarnings(Array("scalafix:ExplicitResultTypes"))
  inline val ParameterLimit = AddressLayout.NvidiaParameterLimit

  // Each cluster CTA's shared memory is a 16 MiB window. PTX shared::cluster addresses select it above
  // ClusterWindowBase; SASS selects it with bits 24..31 of the low word of an address whose high word is SR_SWINHI.
  inline val ClusterRankShift  = 24
  inline val ClusterWindowBase = 0x30000000L
  inline val SharedWindowBase  = AddressLayout.NvidiaSharedWindowBase
  @SuppressWarnings(Array("scalafix:ExplicitResultTypes"))
  inline val SharedWindowSize = AddressLayout.NvidiaSharedWindowLimit - AddressLayout.NvidiaSharedWindowBase
  inline val SharedOffsetMask = 0xffffffL

  /** Whether the access is in the CTA's own shared window or one that names a cluster rank's. */
  def isShared(address: Long, size: Int = 1): Boolean =
    size >= 0 &&
      ((address >= SharedBase && address <= SharedBase + WindowBytes - size.toLong) ||
        (address >= ClusterWindowBase && address <= SharedLimit - size.toLong) ||
        (address >= SharedWindowBase && address <= SharedWindowBase + SharedWindowSize - size.toLong))

  /** Whether the generic `address` is in the local window whose first byte is at `base`. */
  def isLocal(address: Long, base: Long = LocalWindowBase): Boolean =
    java.lang.Long.compareUnsigned(address - base, WindowBytes) < 0

  /** Whether the address is in the window the kernel's parameters and the device's allocations occupy, which the
    * hardware holds in the constant window.
    */
  def isConstant(address: Long): Boolean = address >= ParameterBase && address < ParameterLimit

  /** The cluster rank whose window holds a shared address, or -1 for the issuing CTA's own shared::cta window. */
  def clusterRank(address: Long): Int =
    if (address >= SharedWindowBase && address < SharedWindowBase + SharedWindowSize)
      ((address - SharedWindowBase) >>> ClusterRankShift).toInt
    else if (address >= ClusterWindowBase && address < SharedLimit)
      ((address - ClusterWindowBase) >>> ClusterRankShift).toInt
    else -1

  /** The address a shared address names within its CTA's own shared::cta window. */
  def sharedAddress(address: Long): Long =
    if (clusterRank(address) < 0) address else SharedBase + (address & SharedOffsetMask)

  /** The PTX shared::cluster address of the shared location `address` within the CTA of rank `rank`. */
  def clusterAddress(address: Long, rank: Int): Long =
    ClusterWindowBase + (rank.toLong << ClusterRankShift) + ((sharedAddress(address) - SharedBase) & SharedOffsetMask)
}
