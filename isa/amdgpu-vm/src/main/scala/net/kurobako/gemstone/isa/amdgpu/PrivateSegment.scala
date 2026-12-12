package net.kurobako.gemstone.isa.amdgpu

import net.kurobako.gemstone.binary.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.semantics.*
import net.kurobako.gemstone.semantics.prelude.*

/** The private segment hardware layout: a queue's scratch ring of wave slots, each a lane's bytes dword-interleaved
  * across the wave. ROCr builds the scratch buffer descriptor from the ring (`FillBufRsrcWord0` to `_Word3`,
  * `InitScratchSRD`), and the ISA maps a lane's private byte `p` of wave `w` to
  * `ring + w * waveBytes + (p / 4) * waveSize * 4 + lane * 4 + p % 4`. A kernel's prologue adds the wave's offset to
  * the descriptor base, so a buffer access and a scratch instruction reach the same bytes.
  */
private[isa] object PrivateSegment {

  def apply(layout: AddressLayout.ReservedLayout): PrivateSegment =
    new PrivateSegment(layout.amdgpuScratch, layout.amdgpuScratchLimit)

  /** The smallest per-lane allocation, which keeps every ring slot positive. */
  inline val Floor = 4096

  /** Whether the target passes the scratch wavefront offset as a system SGPR. GFX942 and GFX11 and later have
    * architected flat scratch instead, whose FLAT_SCRATCH pair the hardware sets per wave.
    */
  def wavefrontOffset(isa: ISA): Boolean = isa match {
    case ISA.GFX6 | ISA.GFX7 | ISA.GFX8 | ISA.GFX9 | ISA.CDNA1 | ISA.CDNA2 | ISA.RDNA1 | ISA.RDNA2 => true
    case _                                                                                         => false
  }

  /** ROCr rounds a wave's scratch to `mem_alignment_size`, 1024 bytes before GFX11 and 256 from GFX11 on, which is 16
    * and 4 bytes a lane of a wave64.
    */
  def alignment(generation: ResourceGeneration): Int = generation match {
    case ResourceGeneration.GFX11 | ResourceGeneration.GFX12 => 4
    case _                                                   => 16
  }

  /** The bytes one lane's private segment occupies in its wave slot. */
  def laneBytes(generation: ResourceGeneration, privateSegmentSize: Long): Int =
    alignUp(math.max(Floor.toLong, privateSegmentSize), alignment(generation))

  /** The bytes one wave's slot occupies: every lane's segment dword-interleaved across it. */
  def waveBytes(generation: ResourceGeneration, privateSegmentSize: Long, waveSize: Int in (32, 64)): Int =
    laneBytes(generation, privateSegmentSize) * waveSize

  /** The INDEX_STRIDE dword 3 field that names `waveSize` elements a stride. */
  def indexStrideField(waveSize: Int in (32, 64)): Long = if (waveSize == 32) 2L else 3L

  private def alignUp(value: Long, alignment: Int): Int = {
    val rounded = (value + alignment - 1) / alignment * alignment
    math.toIntExact(rounded)
  }

  /** The byte of the wave slot lane `lane` reaches at private byte `offset`, as [[BufferResource.placed]] places a
    * dword-interleaved access: a negative offset stays negative, so it names the dword rows before the wave.
    */
  def placed(waveSize: Int in (32, 64), lane: Long, offset: Long): Long =
    BufferResource.placed(
      stride = 0L,
      element = 4,
      indexing = true,
      indexStride = waveSize,
      at = lane,
      within = offset
    )

  /** How many leading `component`-byte parts of an access of `bytes` at private `offset` fit below the descriptor's
    * NUM_RECORDS bytes. Hardware leaves a private offset lower bound to the ring; a negative offset is in range here
    * and the ring bounds it. A descriptor with no records holds nothing.
    */
  def inRange(word2: Long, offset: Long, bytes: Int, component: Int): Int = {
    val records = BufferResource.numRecords(word2)
    val leading = math.min(bytes.toLong, math.max(0L, records - offset))
    (leading / component * component).toInt
  }

  /** [[inRange]] over the prelude types a rendered definition carries. */
  def valid(word2: UInt[32], offset: UInt[64], bytes: Int, component: Int): UInt[32] =
    fromRaw[UInt[32]](
      inRange(
        word2 = toRaw[UInt[32]](word2),
        offset = toRaw[UInt[64]](offset),
        bytes = bytes,
        component = component
      ).toLong
    )

  /** Which range `base` selects: a descriptor in the private segment reads private memory, any other global memory. */
  def select(base: UInt[64], global: UInt[32], scratch: UInt[32]): UInt[32] =
    PrivateSegment(AddressLayout.Host).select(base, global, scratch)

  /** [[isPrivate]] over the prelude type a rendered definition carries. */
  def selectsPrivate(base: UInt[64]): Bool = PrivateSegment(AddressLayout.Host).selectsPrivate(base)

  /** The negation of [[selectsPrivate]]. */
  def selectsGlobal(base: UInt[64]): Bool = PrivateSegment(AddressLayout.Host).selectsGlobal(base)

  /** The four descriptor dwords of a dispatch's ring, in the order the private segment buffer SGPRs hold them. */
  def descriptor(
      layout: AddressLayout.ReservedLayout,
      isa: ISA,
      ringBytes: Int,
      waveSize: Int in (32, 64)
  ): Array[Long] =
    PrivateSegment(layout).descriptor(isa, ringBytes, waveSize)

  private val Selects = 0L | (1L << 3) | (2L << 6) | (3L << 9)

  private def word3(generation: ResourceGeneration, waveSize: Int in (32, 64)): Long = generation match {
    // NUM_FORMAT=UINT, DATA_FORMAT=32, ELEMENT_SIZE=1, INDEX_STRIDE, ADD_TID_ENABLE=1.
    case ResourceGeneration.GFX8 | ResourceGeneration.GFX9 =>
      Selects | (4L << 12) | (4L << 15) | (1L << 19) | (indexStrideField(waveSize) << 21) | (1L << 23)
    // FORMAT=32_UINT, RESOURCE_LEVEL=1, ADD_TID_ENABLE=1, OOB_SELECT=2, with
    // INDEX_STRIDE as CP fills it for the wave.
    case ResourceGeneration.GFX10 =>
      Selects | (20L << 12) | (1L << 20) | (indexStrideField(waveSize) << 21) | (1L << 23) | (2L << 28)
    // FORMAT=32_UINT, ADD_TID_ENABLE=1, OOB_SELECT=2.
    case _ =>
      Selects | (20L << 12) | (indexStrideField(waveSize) << 21) | (1L << 23) | (2L << 28)
  }

  /** The workgroup's scratch ring: `waveCount` wave slots of [[waveBytes]], allocated when a lane first writes one. */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var", "scalafix:DisableSyntax.null"))
  final class Ring(
      val laneBytes: Int,
      val waveSize: Int in (32, 64),
      val waveCount: Int > 0
  ) {
    val waveBytes: Int = laneBytes * waveSize
    val bytes: Int     = waveBytes * waveCount

    private var storage: Array[Byte] | Null = null

    def waveOffset(wave: Int >= 0): Int = wave.raw * waveBytes

    def contains(at: Long, size: Int): Boolean = at >= 0L && at + size <= bytes.toLong

    @SuppressWarnings(Array("scalafix:DisableSyntax.var", "scalafix:DisableSyntax.null"))
    private def cells(): Array[Byte] = storage match {
      case null =>
        val allocated = Array.ofDim[Byte](bytes)
        storage = allocated
        allocated
      case value => value
    }

    def byte(at: Long): Byte = storage match {
      case null  => 0.toByte
      case value => value(at.toInt)
    }

    def readDword(at: Long): Long = storage match {
      case null  => 0L
      case value => LittleEndian.decode(value, at.toInt, 4)
    }

    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    def read(at: Long, size: Int): Long = storage match {
      case null  => 0L
      case value =>
        size match {
          case 1 => value(at.toInt).toLong & 0xffL
          case 2 => LittleEndian.decode(value, at.toInt, 2)
          case 4 => LittleEndian.decode(value, at.toInt, 4)
          case _ =>
            var bytes = 0L
            var index = 0
            while (index < size) { bytes |= (value(at.toInt + index).toLong & 0xffL) << (index * 8); index += 1 }
            bytes
        }
    }

    /** The written bytes of the ring, when the launch checks strictly. */
    var init: net.kurobako.gemstone.vm.InitShadow | Null = null

    def writeDword(at: Long, value: Long): Unit = {
      if (init != null) init.nn.write(at, 4)
      LittleEndian.write(value, cells(), at.toInt, 4)
    }

    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    def write(at: Long, value: Long, size: Int): Unit = {
      if (init != null) init.nn.write(at, size)
      val destination = cells()
      size match {
        case 1 => destination(at.toInt) = value.toByte
        case 2 => LittleEndian.write(value, destination, at.toInt, 2)
        case 4 => LittleEndian.write(value, destination, at.toInt, 4)
        case _ =>
          var index = 0
          while (index < size) { destination(at.toInt + index) = (value >>> (index * 8)).toByte; index += 1 }
      }
    }
  }
}

/** One session's private segment window. The guest byte address a dispatch's scratch ring starts at is [[base]];
  * nothing routes that address through guest memory, the executor resolves accesses the descriptor places here to the
  * workgroup's ring.
  */
private[isa] final class PrivateSegment(val base: Long, val limit: Long) {

  /** Whether `at` lies in the scratch ring's reserved window. */
  def inWindow(at: Long): Boolean =
    java.lang.Long.compareUnsigned(at, base) >= 0 && java.lang.Long.compareUnsigned(at, limit) < 0

  /** Whether a descriptor based at `at` names the private segment: the null descriptor, or one in the scratch window.
    */
  def isPrivate(at: Long): Boolean = at == 0L || inWindow(at)

  /** Which range `base` selects: a descriptor in the private segment reads private memory, any other global memory. */
  def select(base: UInt[64], global: UInt[32], scratch: UInt[32]): UInt[32] =
    if (selectsPrivate(base)) scratch else global

  /** [[isPrivate]] over the prelude type a rendered definition carries. */
  def selectsPrivate(base: UInt[64]): Bool = isPrivate(toRaw[UInt[64]](base))

  /** The negation of [[selectsPrivate]]. */
  def selectsGlobal(base: UInt[64]): Bool = !selectsPrivate(base)

  /** The four descriptor dwords of a dispatch's ring, in the order the private segment buffer SGPRs hold them. */
  def descriptor(isa: ISA, ringBytes: Int, waveSize: Int in (32, 64)): Array[Long] = {
    val generation = ResourceGeneration.of(isa)
    Array(word0, word1(generation), ringBytes.toLong, PrivateSegment.word3(generation, waveSize))
  }

  /** ROCr `FillBufRsrcWord0`: BASE_ADDRESS is the ring's guest address. */
  private def word0: Long = base & 0xffffffffL

  /** ROCr `FillBufRsrcWord1`: BASE_ADDRESS_HI, STRIDE 0 and SWIZZLE_ENABLE 1. */
  private def word1(generation: ResourceGeneration): Long = generation match {
    case ResourceGeneration.GFX11 | ResourceGeneration.GFX12 => (base >>> 32) | (1L << 30)
    case _                                                   => (base >>> 32) | (1L << 31)
  }
}
