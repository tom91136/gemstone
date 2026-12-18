package net.kurobako.gemstone.isa.amdgpu

import VMDispatchMemory.*
import net.kurobako.gemstone.binary.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.concurrent.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.constraint.auto.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.vm.*
import scala.runtime.LongRef

private object VMDispatchMemory {

  /** A code-object global of `size` bytes at `address`, backed by bound external storage. */
  case class GlobalMapping(address: GuestAddress, size: Int >= 0, binding: GlobalBinding) derives CanEqual {
    def contains(value: Long): Boolean               = value >= address.raw && value - address.raw < size
    def overlaps(start: Long, length: Long): Boolean = start < address.raw + size && address.raw < start + length
    def offsetOf(value: Long): Long >= 0             = binding.offset + (value - address.raw).unsafe[Long >= 0]
  }

  private def annotate[A](access: String, address: Long, size: Int, result: Either[Fault, A]): Either[Fault, A] =
    result match {
      case Left(fault) => Left(annotated(access, address, size, fault))
      case other       => other
    }

  private def annotated(access: String, address: Long, size: Int, fault: Fault): Fault = fault match {
    case Fault.Memory(message) => Fault.Memory(s"AMDGPU $access address=0x${address.toHexString} size=$size: $message")
    case other                 => other
  }
}

/** One dispatch's memory routing; global bytes and their locks remain owned by the loaded program. */
private class VMDispatchMemory(
    kernel: CodeObjectKernel,
    private val kernarg: Array[Byte],
    private val dispatch: Array[Byte],
    allocations: Array[GlobalMapping],
    val memory: AddressSpace,
    val layout: AddressLayout.ReservedLayout,
    val kernargAddress: Long,
    val heap: Option[HeapRegion] = None,
    hostcall: Option[HostcallBuffer] = None,
    mappedGlobals: Array[(Long, Array[Byte])] = Array.empty
) {

  /** The same dispatch seen from another program's code, which brings its own images and global bindings. */
  def inCode(code: CodeObjectKernel, mappings: Array[GlobalMapping]): VMDispatchMemory =
    VMDispatchMemory(code, kernarg, dispatch, mappings, memory, layout, kernargAddress, heap, hostcall, mappedGlobals)

  val dispatchAddress: Long          = layout.amdgpuDispatch
  val queueAddress: Long             = layout.amdgpuQueue
  val privateSegment: PrivateSegment = PrivateSegment(layout)
  val codeWindows: CodeWindows       = CodeWindows(layout)
  // ROCr amd_queue_t ABI: aperture upper words follow the public queue, capabilities and write index.
  private val queueApertureAddress = queueAddress + 64L
  private val queueApertures       = LittleEndian.toArray(VMAddressSpace.LocalBase >>> 32, 4) ++
    LittleEndian.toArray(VMAddressSpace.PrivateBase >>> 32, 4)

  private val readOnlyAddress   = kernel.readOnlyAddress
  private val globalMemory      = kernel.globalMemory ++ mappedGlobals
  private val globalMemoryLocks = kernel.globalMemoryLocks
  // Dispatch-constant images, read-only for the kernel.
  private val immutableBases  = Array(kernargAddress, dispatchAddress, queueApertureAddress, readOnlyAddress)
  private val immutableImages = Array(kernarg, dispatch, queueApertures, kernel.readOnly)
  private val localBases      = immutableBases ++ globalMemory.map(_._1)
  private val localImages     = immutableImages ++ globalMemory.map(_._2)
  // Heap and stack addresses lie outside the ELF image; reject them before scanning its symbols and sections.
  private val aliasStart = allocations.view.map(_.address.raw).minOption.getOrElse(Long.MaxValue)
  private val aliasEnd   = allocations.view.map(region =>
    if (region.address.raw > Long.MaxValue - region.size) Long.MaxValue else region.address.raw + region.size
  ).maxOption.getOrElse(Long.MinValue)
  private val globalStart = globalMemory.view.map(_._1).minOption.getOrElse(Long.MaxValue)
  private val globalEnd   = globalMemory.view.map { case (base, bytes) =>
    if (base > Long.MaxValue - bytes.length) Long.MaxValue else base + bytes.length
  }.maxOption.getOrElse(Long.MinValue)

  /** The host answers the hostcall packets waiting in the buffer the kernel's arguments name. */
  def serviceHostcalls(): Either[Fault, Unit] = hostcall match {
    case None =>
      Left(Fault.Unsupported("s_sendmsg MSG_INTERRUPT needs a hostcall buffer, which the kernel's arguments lack"))
    case Some(HostcallBuffer(offset, listener)) =>
      for {
        _     <- memory.fenceHostMemory()
        bytes <- readBytes(kernargAddress + offset, 8)
        buffer = LittleEndian.decode(bytes, 0, 8)
        _ <- Either.cond(buffer != 0L, (), Fault.Unsupported("the dispatch's hostcall buffer is null"))
        _ <- listener.service(memory, buffer)
        _ <- memory.flushHostWrites()
      } yield ()
  }

  def isMutable(address: Long, size: Int >= 0): Boolean = immutableIndex(VMAddressSpace.canonical(address), size) < 0

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  def isExternal(address: Long, size: Int >= 0): Boolean = {
    val guest = VMAddressSpace.canonical(address)
    aliasedRegion(guest) == null && isMutable(guest, size) && globalRegionIndex(guest, size) < 0 &&
    !zeroTail(guest, size)
  }

  private val PageBytes = 4096L

  private def imageCount: Int = allocations.length + globalMemory.length

  private def imageBase(index: Int): Long =
    if (index < allocations.length) allocations(index).address.raw else globalMemory(index - allocations.length)._1

  private def imageLength(index: Int): Long =
    if (index < allocations.length) allocations(index).size.toLong
    else globalMemory(index - allocations.length)._2.length.toLong

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def overlapsImage(address: Long, size: Long): Boolean = {
    var index = 0
    var found = false
    while (index < imageCount && !found) {
      val base = imageBase(index)
      val end  = base + imageLength(index)
      found = base <= end && address < end && base < address + size
      index += 1
    }
    found
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def zeroTail(address: Long, size: Int >= 0): Boolean = {
    val overlapping = overlapsImage(address, size.toLong)
    var index       = 0
    var found       = false
    while (index < imageCount && !found) {
      val end = imageBase(index) + imageLength(index)
      found = !overlapping && end >= imageBase(index) && address >= end &&
        address + size <= (end | (PageBytes - 1L)) + 1L
      index += 1
    }
    found
  }

  // These memory-instruction helpers consume the allocation-free null sentinel returned by aliasedRegion.
  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  def readBytes(address: Long, size: Int >= 0): Either[Fault, Vec[Byte]] = {
    val guest   = VMAddressSpace.canonical(address)
    val binding = aliasedRegion(guest)
    if (binding != null) memory.read(binding.binding.region, binding.offsetOf(guest), size)
    else {
      val image = localImage(guest, size)
      if (image < 0)
        if (zeroTail(guest, size)) Right(Vec.fill(size)(0.toByte))
        else annotate("memory read", address, size, memory.read(GuestAddress(address), size))
      else {
        val offset = (guest - localBases(image)).toInt
        Right(Vec.unsafeWrapArray(java.util.Arrays.copyOfRange(localImages(image), offset, offset + size)))
      }
    }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  def readValueInto(address: Long, size: Int in 1 ~ 8, into: LongRef): Fault | Null = {
    val guest   = VMAddressSpace.canonical(address)
    val binding = aliasedRegion(guest)
    if (binding != null) memory.readValueInto(binding.binding.region, binding.offsetOf(guest), size, into)
    else {
      val image = localImage(guest, size)
      if (image < 0)
        if (zeroTail(guest, size)) { into.elem = 0L; null }
        else memory.readValueInto(GuestAddress(address), size, into) match {
          case null         => null
          case fault: Fault => annotated("memory read", address, size, fault)
        }
      else { into.elem = LittleEndian.decode(localImages(image), (guest - localBases(image)).toInt, size); null }
    }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  def writeBytes(address: Long, bytes: Array[Byte]): Either[Fault, Unit] = {
    val guest   = VMAddressSpace.canonical(address)
    val binding = aliasedRegion(guest)
    if (binding != null) memory.write(binding.binding.region, binding.offsetOf(guest), Vec.unsafeWrapArray(bytes))
    else {
      val index = globalRegionIndex(guest, bytes.length)
      if (index < 0)
        annotate("memory write", address, bytes.length, memory.write(GuestAddress(address), Vec.unsafeWrapArray(bytes)))
      else {
        val (base, image) = globalMemory(index)
        Array.copy(bytes, 0, image, (guest - base).toInt, bytes.length)
        Right(())
      }
    }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  def writeValue(address: Long, value: Long, size: Int in 1 ~ 8): Either[Fault, Unit] = {
    val guest   = VMAddressSpace.canonical(address)
    val binding = aliasedRegion(guest)
    if (binding != null) memory.writeValue(binding.binding.region, binding.offsetOf(guest), value, size)
    else {
      val index = globalRegionIndex(guest, size)
      if (index < 0) annotate("memory write", address, size, memory.writeValue(GuestAddress(address), value, size))
      else {
        val (base, bytes) = globalMemory(index)
        LittleEndian.write(value, bytes, (guest - base).toInt, size)
        Right(())
      }
    }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  def readCoherentValueInto(address: Long, size: Int in (4, 8), into: LongRef): Fault | Null = {
    val guest   = VMAddressSpace.canonical(address)
    val binding = aliasedRegion(guest)
    if (binding != null)
      memory.readCoherentValueInto(binding.binding.region, binding.offsetOf(guest), size, into)
    else if (globalRegionIndex(guest, size) < 0)
      memory.readCoherentValueInto(GuestAddress(address), size, into) match {
        case null         => null
        case fault: Fault => annotated("atomic", address, size, fault)
      }
    else AddressSpace.store(into, atomicModifyValue(address, size)(identity))
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  def atomicModifyValue(address: Long, size: Int in (4, 8))(update: Long => Long): Either[Fault, Long] = {
    val guest   = VMAddressSpace.canonical(address)
    val binding = aliasedRegion(guest)
    if (binding != null) memory.atomicModifyValue(binding.binding.region, binding.offsetOf(guest), size)(update)
    else {
      val index = globalRegionIndex(guest, size)
      if (index < 0)
        annotate("atomic", address, size, memory.atomicModifyValue(GuestAddress(address), size)(update))
      else {
        val (base, bytes) = globalMemory(index)
        globalMemoryLocks(index).withLock {
          val offset   = (guest - base).toInt
          val previous = LittleEndian.decode(bytes, offset, size)
          LittleEndian.write(update(previous), bytes, offset, size)
          Right(previous)
        }
      }
    }
  }

  // -1 is the miss sentinel for the dispatch-local and code-object images, indexing localBases and localImages.
  private def localImage(address: Long, size: Int): Int = {
    val local = immutableIndex(address, size)
    if (local >= 0) local
    else {
      val global = globalRegionIndex(address, size)
      if (global >= 0) immutableImages.length + global else -1
    }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def immutableIndex(address: Long, size: Int): Int = {
    var index = 0
    var found = -1
    while (index < immutableImages.length && found < 0) {
      if (ByteRange.contains(immutableImages(index).length, address - immutableBases(index), size.toLong)) found = index
      index += 1
    }
    found
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def globalRegionIndex(address: Long, size: Int): Int = {
    var index = 0
    var found = -1
    while (address >= globalStart && address <= globalEnd && index < globalMemory.length && found < 0) {
      val (base, bytes) = globalMemory(index)
      if (address >= base && address - base <= bytes.length.toLong - size) found = index
      index += 1
    }
    found
  }

  // Null is the allocation-free miss sentinel in this memory-instruction hot path.
  @SuppressWarnings(Array("scalafix:DisableSyntax.var", "scalafix:DisableSyntax.null"))
  private def aliasedRegion(address: Long): GlobalMapping | Null = {
    var index                        = 0
    var result: GlobalMapping | Null = null
    while (address >= aliasStart && address <= aliasEnd && index < allocations.length && result == null) {
      val region = allocations(index)
      if (region.contains(address)) result = region
      index += 1
    }
    result
  }
}
