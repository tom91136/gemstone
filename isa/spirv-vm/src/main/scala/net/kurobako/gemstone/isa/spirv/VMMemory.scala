package net.kurobako.gemstone.isa.spirv

import cats.syntax.all.*
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.locks.ReentrantLock
import net.kurobako.gemstone.*
import net.kurobako.gemstone.binary.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.collection.Vec.*
import net.kurobako.gemstone.concurrent.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.semantics.*
import net.kurobako.gemstone.vm.*
import scala.collection.mutable
import scala.runtime.LongRef

/** Flat SPIR-V addresses. Guest memory uses address-space addresses; dispatch-owned storage (unbound program globals,
  * workgroup and private bytes) sits in apertures above every guest address, selected by the top byte.
  */
private object VMMemory {
  case class MatrixLayout(stride: Int > 0, rowMajor: Boolean)

  val MaxImageDescriptorBytes: Long = ImageDescriptor.Layout.LevelTable + 15L * ImageDescriptor.Layout.LevelBytes +
    ImageDescriptor.Layout.SwizzleBytes + ImageDescriptor.Layout.PitchBytes

  val BufferDescriptorBytes: Long = 16L

  /** A typed address. Bounds, descriptor arrays, samplers and matrix layouts are descriptor and type metadata. */
  case class Pointer(
      address: Long,
      pointee: Int,
      storageClass: Int,
      bounds: Option[(Long, Long)] = None,
      descriptors: Option[Vector[Pointer]] = None,
      sampler: Option[Pointer] = None,
      matrixLayout: Option[MatrixLayout] = None
  )

  /** `stride` is the distance between rows in texels, which a row pitch may widen beyond `width`. */
  case class ImageLevel(
      pixels: Pointer,
      width: Long,
      height: Long,
      format: Int,
      samples: Int = 1,
      layers: Long = 1,
      depth: Long = 1,
      stride: Long
  )

  private inline val ApertureShift       = AddressLayout.SpirvApertureShift.toInt
  private inline val OffsetMask          = (1L << ApertureShift) - 1L
  private inline val WorkgroupOffsetMask = 0xffffffffL
  private inline val Alignment           = 16
  inline val GlobalAperture              = AddressLayout.SpirvGlobalAperture
  inline val WorkgroupAperture           = AddressLayout.SpirvWorkgroupAperture

  private inline val AcquireSemantics              = 0x2L
  private inline val ReleaseSemantics              = 0x4L
  private inline val AcquireReleaseSemantics       = 0x8L
  private inline val SequentialSemantics           = 0x10L
  private inline val UniformMemorySemantics        = 0x40L
  private inline val SubgroupMemorySemantics       = 0x80L
  private inline val WorkgroupMemorySemantics      = 0x100L
  private inline val CrossWorkgroupMemorySemantics = 0x200L
  private inline val ImageMemorySemantics          = 0x800L
  inline val PrivateAperture                       = AddressLayout.SpirvPrivateAperture

  def apertureAddress(aperture: Long, offset: Int): Long = (aperture << ApertureShift) | offset.toLong

  def aperture(address: Long): Long = address >>> ApertureShift

  private def apertureOffset(address: Long): Long =
    if (aperture(address) == WorkgroupAperture) address & WorkgroupOffsetMask else address & OffsetMask

  def offsetOf(address: Long): Long >= 0 = apertureOffset(address).unsafe[Long >= 0]

  /** The storage class an address belongs to, as generic casts observe it. */
  def storageClassOf(address: Long): Int = aperture(address) match {
    case WorkgroupAperture => StorageClass.Workgroup
    case PrivateAperture   => StorageClass.Function
    case _                 => StorageClass.CrossWorkgroup
  }

  private def aligned(offset: Int, alignment: Int): Int = {
    val boundary = math.max(Alignment, alignment)
    (offset + boundary - 1) & -boundary
  }

  /** Lays out the dispatch-owned variables of one aperture into an initial image. */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  class Layout(aperture: Long) {
    private val image     = mutable.ArrayBuilder.ofByte()
    private val patches   = mutable.ArrayBuffer.empty[(Int, Array[Byte])]
    private val unwritten = mutable.ArrayBuffer.empty[(Int, Int)]
    private val written   = mutable.ArrayBuffer.empty[(Int, Int)]
    private var size      = 0

    /** Notes that the `length` bytes at `address` hold no value until the program stores one. */
    def uninitialised(address: Long, length: Int): Unit = unwritten += (offsetOf(address).toInt -> length)

    def uninitialisedRanges(): Vector[(Int, Int)] = unwritten.toVector

    /** Notes that the `length` bytes at `address` take their value from an initialiser. */
    def initialised(address: Long, length: Int): Unit = written += (offsetOf(address).toInt -> length)

    def initialisedRanges(): Vector[(Int, Int)] = written.toVector

    def append(bytes: Vec[Byte], alignment: Int): Either[Fault, Long] = {
      val start = aligned(size, alignment)
      if (start < size || bytes.length > Int.MaxValue - alignment - start)
        Left(Fault.InvalidRequest(s"SPIR-V storage of ${start.toLong + bytes.length} bytes exceeds its aperture"))
      else {
        (size until start).foreach(_ => image += 0)
        image.addAll(bytes)
        size = start + bytes.length
        Right(apertureAddress(aperture, start))
      }
    }

    def reserve(bytes: Long, alignment: Int): Either[Fault, Long] =
      if (bytes < 0L || bytes > Int.MaxValue - Alignment - size)
        Left(Fault.InvalidRequest(s"invalid SPIR-V storage size $bytes"))
      else append(Vec.unsafeWrapArray(Array.ofDim[Byte](bytes.toInt)), alignment)

    /** Overwrites bytes already appended at `address` once the image is produced. */
    def patch(address: Long, bytes: Array[Byte]): Unit = patches += (offsetOf(address).toInt -> bytes)

    def result(): Array[Byte] = {
      val bytes = image.result()
      patches.foreach((offset, data) => Array.copy(data, 0, bytes, offset, data.length))
      bytes
    }
  }

  /** Bump-allocated private storage of one invocation. A function's variables are released when it returns. */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var", "scalafix:DisableSyntax.null"))
  class Arena {
    var bytes: Array[Byte]            = Array.ofDim[Byte](256)
    var top: Int                      = 0
    var init: SparseInitShadow | Null = null

    /** Pointers stored here with descriptor metadata, valid while the stored address bits are unchanged. */
    val pointers: mutable.LongMap[Pointer] = mutable.LongMap.empty

    def reset(image: Array[Byte]): Unit = {
      reserve(image.length)
      Array.copy(image, 0, bytes, 0, image.length)
      top = image.length
      // Clearing an empty LongMap still walks and reallocates its tables.
      if (pointers.nonEmpty) pointers.clear()
    }

    def allocate(size: Int, alignment: Int): Either[Fault, Long] = {
      val start = aligned(top, alignment)
      if (size < 0 || size > Int.MaxValue - alignment - start)
        Left(Fault.InvalidRequest(s"SPIR-V private storage of ${start.toLong + size} bytes exceeds its aperture"))
      else {
        reserve(start + size)
        java.util.Arrays.fill(bytes, start, start + size, 0.toByte)
        if (init != null) init.nn.clear(start.toLong, size)
        top = start + size
        Right(apertureAddress(PrivateAperture, start))
      }
    }

    private def reserve(size: Int): Unit =
      if (size > bytes.length)
        bytes = java.util.Arrays.copyOf(bytes, math.max(size, math.min(Int.MaxValue - Alignment, bytes.length * 2)))
  }

  /** Storage and relocation state shared by every workgroup of one dispatch. */
  class Storage(
      val memory: AddressSpace,
      relocations: Vec[KernelTask.PointerRelocation],
      declaredGlobals: Array[Byte],
      val handler: Event => Either[Fault, Unit],
      payloadCapacity: Int = 0
  ) {
    val lock: ReentrantLock      = ReentrantLock()
    val deviceQueue: DeviceQueue = DeviceQueue()

    private val reported: ConcurrentHashMap[Long, java.lang.Boolean] = ConcurrentHashMap()

    def undefined(pc: Int, kernel: String, detail: => String): Unit =
      if (
        !reported.containsKey(pc.toLong) &&
        Option(reported.putIfAbsent(pc.toLong, java.lang.Boolean.TRUE)).isEmpty
      ) {
        val message =
          s"SPIR-V undefined result warning: kernel '$kernel' instruction 0x${pc.toHexString}: $detail"
        val _ = handler(Event.Print(
          "%s\n",
          Vec(Event.PrintArgument.Text(message)),
          Event.PrintStream.Stderr
        ))
      }

    val globals: Array[Byte] = java.util.Arrays.copyOf(declaredGlobals, declaredGlobals.length + payloadCapacity)

    val payloads: WorkGraph.Runtime = WorkGraph.Runtime(declaredGlobals.length)

    // Client pointers stored in allocations without native pointer bytes; a pointer store replaces its entry.
    val pointers: ConcurrentHashMap[(AllocationId, Long), (AllocationId, Long)] = {
      val table = ConcurrentHashMap[(AllocationId, Long), (AllocationId, Long)]()
      relocations.foreach {
        case KernelTask.PointerRelocation(KernelTask.RelocationSource.Memory(source), offset, target, targetOffset) =>
          val _ = table.put(source -> offset, target -> targetOffset)
        case _ => ()
      }
      table
    }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var", "scalafix:DisableSyntax.null"))
  final class DescriptorCache {
    private var slots: DescriptorCache.Slots | Null = null

    def slot(address: Long, size: Int): Int =
      (((address ^ (size.toLong << 32)) * DescriptorCache.Golden) >>> (64 - DescriptorCache.Bits)).toInt

    def matches(at: Int, address: Long, size: Int): Boolean = {
      val current = slots
      current != null && current.nn.matches(at, address, size)
    }

    def value(at: Int): Long = slots.nn.value(at)

    def store(at: Int, address: Long, size: Int, value: Long): Unit = {
      val current = slots
      if (current == null) {
        val created = DescriptorCache.slots()
        slots = created
        created.store(at, address, size, value)
      } else current.store(at, address, size, value)
    }
  }

  object DescriptorCache {
    private val Bits   = 8
    private val Size   = 1 << Bits
    private val Golden = 0x9e3779b97f4a7c15L

    def apply(): DescriptorCache = new DescriptorCache

    final class Slots {
      private val addresses = new Array[Long](Size)
      private val sizes     = new Array[Int](Size)
      private val values    = new Array[Long](Size)
      private val present   = new Array[Boolean](Size)

      def matches(at: Int, address: Long, size: Int): Boolean =
        present(at) && addresses(at) == address && sizes(at) == size

      def value(at: Int): Long = values(at)

      def store(at: Int, address: Long, size: Int, value: Long): Unit = {
        addresses(at) = address
        sizes(at) = size
        values(at) = value
        present(at) = true
      }
    }

    def slots(): Slots = new Slots
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  object MemoryState {
    def apply(
        shared: Storage,
        observer: LaunchObserver | Null = null,
        descriptors: DescriptorCache = DescriptorCache()
    ): MemoryState = new MemoryState(shared, descriptors, observer)
  }

  // The executing invocation's storage and helper status are rebound before each resume.
  @SuppressWarnings(Array("scalafix:DisableSyntax.var", "scalafix:DisableSyntax.null"))
  class MemoryState(
      shared: Storage,
      descriptors: DescriptorCache,
      val observer: LaunchObserver | Null
  ) {
    private val memory                        = shared.memory
    def handler: Event => Either[Fault, Unit] = shared.handler
    def deviceQueue: DeviceQueue              = shared.deviceQueue
    def payloads: WorkGraph.Runtime           = shared.payloads
    def flushHostReads(): Either[Fault, Unit] = memory.flushHostReads()
    def readStamp: Long                       = memory.readStamp
    // the stamp of the executing invocation's pending read
    var since: Long                               = AddressSpace.Now
    def fence(): Either[Fault, Unit]              = memory.fenceHostMemory()
    var helperInvocation: Boolean                 = false
    var lane: Int >= 0                            = 0
    var races: SharedRaceShadow | Null            = null
    var global: GlobalRaceShadow.GroupRace | Null = null
    var init: InitShadow | Null                   = null
    var globalInit: GlobalInitCheck | Null        = null
    var strict: StrictMonitor | Null              = null
    var kernel: String                            = ""
    var group: LaunchGeometry.Coordinates         = LaunchGeometry.Coordinates.origin

    def tracking: Boolean   = global != null
    def strictMode: Boolean = strict != null

    def undefinedAt(pc: Int, detail: => String): Unit = shared.undefined(pc, kernel, detail)

    private var orderScope                            = GlobalRaceShadow.Device
    private var orderAcquire                          = false
    private var orderRelease                          = false
    var pc: Int                                       = 0
    var invocation: Arena                             = Arena()
    var workgroup: Array[Byte]                        = Array.emptyByteArray
    private def suppressed(pointer: Pointer): Boolean =
      helperInvocation && pointer.storageClass != StorageClass.Output && storage(pointer.address) == null

    def asynchronous(kind: LaunchObserver.AsyncKind, bytes: Long): Unit =
      if (observer != null) observer.nn.asynchronous(lane, kind, LaunchObserver.DefaultTarget, bytes)

    private def reads(kind: LaunchObserver.AccessKind): Boolean = kind == LaunchObserver.AccessKind.Read

    private def space(pointer: Pointer, kind: LaunchObserver.AccessKind): Space = aperture(pointer.address) match {
      case WorkgroupAperture => Space.Shared
      case PrivateAperture   => Space.Local
      case _                 => pointer.storageClass match {
          case StorageClass.Uniform | StorageClass.PushConstant | StorageClass.UniformConstant if reads(kind) =>
            Space.Constant
          case _ => Space.Global
        }
    }

    private def watch(
        pointer: Pointer,
        size: Int,
        kind: LaunchObserver.AccessKind,
        reached: Option[Space] = None
    ): Unit =
      if (
        pointer.storageClass != StorageClass.Input && pointer.storageClass != StorageClass.Output &&
        !outsideBounds(pointer, size.toLong) && (reads(kind) || !suppressed(pointer))
      ) {
        val resolved = reached.getOrElse(space(pointer, kind))
        val address  =
          if (resolved == Space.Shared || resolved == Space.Local) offsetOf(pointer.address).raw else pointer.address
        observer.nn.access(lane, resolved, kind, address, size.unsafe[Int >= 0])
      }

    private def raced(pointer: Pointer, size: Int, kind: LaunchObserver.AccessKind): Unit =
      if (aperture(pointer.address) == WorkgroupAperture && !outsideBounds(pointer, size.toLong))
        races.nn.access(
          lane,
          pc.toLong,
          write = kind != LaunchObserver.AccessKind.Read,
          atomic = kind == LaunchObserver.AccessKind.Atomic,
          offset = offsetOf(pointer.address).raw,
          bytes = size
        )

    private def deviceScope(scope: Long): Int =
      if (
        scope == Scope.Workgroup || scope == Scope.Subgroup || scope == Scope.Invocation || scope == Scope.ShaderCallKHR
      )
        GlobalRaceShadow.Workgroup
      else GlobalRaceShadow.Device

    private def reachesGlobal(semantics: Long): Boolean = {
      val named = semantics & (UniformMemorySemantics | CrossWorkgroupMemorySemantics | ImageMemorySemantics)
      named != 0L || (semantics & (WorkgroupMemorySemantics | SubgroupMemorySemantics)) == 0L
    }

    /** The scope and semantics operands of the atomic the next access belongs to. */
    def ordered(scope: Long, semantics: Long): Unit = {
      orderScope = deviceScope(scope)
      val reaches = reachesGlobal(semantics)
      orderAcquire = reaches && (semantics & (AcquireSemantics | AcquireReleaseSemantics | SequentialSemantics)) != 0L
      orderRelease = reaches && (semantics & (ReleaseSemantics | AcquireReleaseSemantics | SequentialSemantics)) != 0L
    }

    /** An `OpMemoryBarrier` at `scope` with `semantics`. */
    def fenced(scope: Long, semantics: Long): Unit =
      if (global != null && reachesGlobal(semantics)) {
        val sequential = (semantics & SequentialSemantics) != 0L
        global.nn.fence(
          acquire = sequential || (semantics & (AcquireSemantics | AcquireReleaseSemantics)) != 0L,
          release = sequential || (semantics & (ReleaseSemantics | AcquireReleaseSemantics)) != 0L,
          sequential = sequential,
          deviceScope(scope)
        )
      }

    private def racedGlobal(pointer: Pointer, size: Int, kind: LaunchObserver.AccessKind): Unit = {
      if (storage(pointer.address) == null && !outsideBounds(pointer, size.toLong))
        global.nn.access(
          lane,
          pc.toLong,
          pointer.address,
          size,
          write = kind != LaunchObserver.AccessKind.Read,
          strong = kind == LaunchObserver.AccessKind.Atomic,
          scope = orderScope,
          acquire = orderAcquire,
          release = orderRelease
        )
      orderScope = GlobalRaceShadow.Device
      orderAcquire = false
      orderRelease = false
    }

    private def globalRead(pointer: Pointer, size: Int): Unit =
      if (globalInit != null && storage(pointer.address) == null && !outsideBounds(pointer, size.toLong))
        globalInit.nn.read(lane, None, pc.toLong, pointer.address, size)

    private def written(pointer: Pointer, size: Int, kind: LaunchObserver.AccessKind): Unit =
      if (!outsideBounds(pointer, size.toLong)) aperture(pointer.address) match {
        case WorkgroupAperture =>
          val offset = offsetOf(pointer.address).raw
          if (kind != LaunchObserver.AccessKind.Write) init.nn.read(lane, None, pc.toLong, offset, size)
          if (kind != LaunchObserver.AccessKind.Read) init.nn.write(offset, size)
        case PrivateAperture if invocation.init != null =>
          val offset = offsetOf(pointer.address).raw
          if (kind != LaunchObserver.AccessKind.Write) invocation.init.nn.read(lane, None, pc.toLong, offset, size)
          if (kind != LaunchObserver.AccessKind.Read) invocation.init.nn.write(offset, size)
        case _ => ()
      }

    private def seen[E, A](
        pointer: Pointer,
        size: Int,
        kind: LaunchObserver.AccessKind,
        reached: Option[Space] = None
    )(result: Either[E, A]): Either[E, A] = {
      if (result.isRight) {
        if (observer != null) watch(pointer, size, kind, reached)
        if (races != null) raced(pointer, size, kind)
        if (global != null) racedGlobal(pointer, size, kind)
        if (init != null) written(pointer, size, kind)
        if (kind == LaunchObserver.AccessKind.Read) globalRead(pointer, size)
      }
      result
    }

    def promisedAlignment(pointer: Pointer, alignment: Int): Unit =
      if (strict != null && alignment > 1 && pointer.address % alignment.toLong != 0L)
        strict.nn.report(
          StrictMonitor.Finding(
            StrictMonitor.Kind.Misaligned,
            kernel,
            group,
            lane,
            None,
            pc.toLong,
            s"address 0x${java.lang.Long.toHexString(pointer.address)} is not aligned to $alignment"
          )
        )

    private def storage(address: Long): Array[Byte] | Null = aperture(address) match {
      case PrivateAperture   => invocation.bytes
      case WorkgroupAperture => workgroup
      case GlobalAperture    => shared.globals
      case _                 => null
    }

    private def extent(bytes: Array[Byte], address: Long): Int =
      if (aperture(address) == PrivateAperture) invocation.top else bytes.length

    /** The byte offset of `size` bytes at `address` within `bytes`, or -1 when they do not fit. */
    private def offsetIn(bytes: Array[Byte], address: Long, size: Int): Int = {
      val offset = apertureOffset(address)
      val limit  = extent(bytes, address)
      if (offset <= limit && size.toLong <= limit - offset) offset.toInt else -1
    }

    private def outOfRange(bytes: Array[Byte], address: Long, size: Int): Fault = Fault.InvalidRequest(
      s"SPIR-V access at 0x${java.lang.Long.toHexString(address)} + $size exceeds ${extent(bytes, address)} bytes"
    )

    private def start(bytes: Array[Byte], address: Long, size: Int): Either[Fault, Int] = {
      val offset = offsetIn(bytes, address, size)
      if (offset >= 0) Right(offset) else Left(outOfRange(bytes, address, size))
    }

    private def guest(address: Long, size: Int >= 0, operation: String): Either[Fault, AddressSpace.Location] =
      if (address == 0L) Left(Fault.InvalidRequest(s"cannot $operation a null SPIR-V pointer"))
      else memory.locate(GuestAddress(address), size)

    private def outsideBounds(address: Long, bounds: Option[(Long, Long)], size: Long): Boolean = bounds match {
      case Some((begin, end)) => address < begin || address > end || size > end - address
      case None               => false
    }

    private def outsideBounds(pointer: Pointer, size: Long): Boolean =
      outsideBounds(pointer.address, pointer.bounds, size)

    private def relocation(id: AllocationId, offset: Long): Option[(AllocationId, Long)] =
      if (shared.pointers.isEmpty || memory.hasNativePointers(id)) None
      else Option(shared.pointers.get(id -> offset))

    private def addressOf(target: (AllocationId, Long)): Either[Fault, Long] =
      target._2.refine[Long >= 0]
        .left.map(_ => Fault.InvalidRequest(s"negative SPIR-V pointer relocation offset ${target._2}"))
        .flatMap(memory.address(target._1, _)).map(_.raw)

    /** Whether `size` bytes at `pointer` lie inside dispatch-owned storage, or the pointer names guest memory. */
    def contains(pointer: Pointer, size: Long): Boolean = {
      val bytes = storage(pointer.address)
      bytes == null || (size <= Int.MaxValue && start(bytes, pointer.address, size.toInt).isRight)
    }

    def read(pointer: Pointer, size: Int >= 0): AddressSpace.ReadResult[Array[Byte]] =
      read(pointer, size, None)

    def read(pointer: Pointer, size: Int >= 0, reached: Space): AddressSpace.ReadResult[Array[Byte]] =
      read(pointer, size, Some(reached))

    private def read(pointer: Pointer, size: Int >= 0, reached: Option[Space]): AddressSpace.ReadResult[Array[Byte]] =
      seen(pointer, size.raw, LaunchObserver.AccessKind.Read, reached)(
        if (outsideBounds(pointer, size.raw)) Right(Array.ofDim[Byte](size))
        else {
          val bytes = storage(pointer.address)
          if (bytes != null)
            start(bytes, pointer.address, size).map(at => java.util.Arrays.copyOfRange(bytes, at, at + size))
          else
            guest(pointer.address, size, "read through") match {
              case Left(fault)                                     => Left(fault)
              case Right(AddressSpace.Location.Within(id, offset)) =>
                memory.readDeferred(id, offset, size, since).map(_.toArray)
              case Right(AddressSpace.Location.Absolute(address)) =>
                memory.readDeferred(address, size, since).map(_.toArray)
            }
        }
      )

    /** Reads a scalar from dispatch-owned storage into `registers(slot)`; false leaves it to [[readScalar]]. */
    def readLocalScalar(pointer: Pointer, size: Int in 1 ~ 8, registers: Array[Long], slot: Int): Boolean = {
      val read = !outsideBounds(pointer, size.raw) && {
        val bytes = storage(pointer.address)
        bytes != null && {
          val at = offsetIn(bytes, pointer.address, size)
          at >= 0 && {
            registers(slot) = LittleEndian.decode(bytes, at, size.widen[Int in 0 ~ 8])
            true
          }
        }
      }
      if (read) {
        if (observer != null) watch(pointer, size.raw, LaunchObserver.AccessKind.Read)
        if (races != null) raced(pointer, size.raw, LaunchObserver.AccessKind.Read)
        if (init != null) written(pointer, size.raw, LaunchObserver.AccessKind.Read)
      }
      read
    }

    def readScalar(pointer: Pointer, size: Int in 1 ~ 8): AddressSpace.ReadResult[Long] =
      seen(pointer, size.raw, LaunchObserver.AccessKind.Read)(
        if (outsideBounds(pointer, size.raw)) Right(0L) else load(pointer.address, size)
      )

    private val scalarCell = LongRef(0L)

    def readScalarAtInto(
        base: Pointer,
        offset: Long,
        size: Int in 1 ~ 8,
        registers: Array[Long],
        slot: Int
    ): Boolean = {
      val address = base.address + offset
      val plain   =
        observer == null && races == null && global == null && init == null && globalInit == null &&
          invocation.init == null && since == AddressSpace.Now && !memory.defersHostReads &&
          (size != 8 || shared.pointers.isEmpty)
      plain && {
        if (outsideBounds(address, base.bounds, size.raw)) { registers(slot) = 0L; true }
        else {
          val bytes = storage(address)
          if (bytes != null) {
            val at = offsetIn(bytes, address, size)
            if (at >= 0) { registers(slot) = LittleEndian.decode(bytes, at, size.widen[Int in 0 ~ 8]); true }
            else false
          } else if (address == 0L) false
          else {
            val fault = memory.readValueInto(GuestAddress(address), size, scalarCell)
            if (fault == null) { registers(slot) = scalarCell.elem; true }
            else false
          }
        }
      }
    }

    private def load(address: Long, size: Int in 1 ~ 8): AddressSpace.ReadResult[Long] = {
      val bytes = storage(address)
      if (bytes != null) {
        val at = offsetIn(bytes, address, size)
        if (at >= 0) Right(LittleEndian.decode(bytes, at, size.widen[Int in 0 ~ 8]))
        else Left(outOfRange(bytes, address, size))
      } else
        guest(address, size.widen[Int >= 0], "read through") match {
          case Left(fault)                                     => Left(fault)
          case Right(AddressSpace.Location.Within(id, offset)) =>
            (if (size == 8) relocation(id, offset) else None) match {
              case Some(target) => addressOf(target)
              case None         => memory.readValueDeferred(id, offset, size, since)
            }
          case Right(AddressSpace.Location.Absolute(target)) =>
            memory.readDeferred(
              target,
              size.widen[Int >= 0],
              since
            ).map(LittleEndian.decode(_, 0, size.widen[Int in 0 ~ 8]))
        }
    }

    /** A word of an image or sampler record at `offset` within it. Records are immutable facade metadata while a
      * dispatch runs, so each word is read once.
      */
    def descriptor(record: Pointer, offset: Long, size: Int in 1 ~ 8): AddressSpace.ReadResult[Long] = {
      val address = record.address + offset
      if (outsideBounds(address, record.bounds, size.raw)) Right(0L)
      else {
        val at = descriptors.slot(address, size.raw)
        if (descriptors.matches(at, address, size.raw)) Right(descriptors.value(at))
        else
          load(address, size).map { value =>
            descriptors.store(at, address, size.raw, value)
            value
          }
      }
    }

    // Image and sampler records are immutable facade metadata, even when their bytes use host backing. Their declared
    // relocations remain authoritative; ordinary shader pointer loads continue to read live native pointer bits.
    def descriptorPointer(record: Pointer, pointee: Int, storageClass: Int): Either[Fault, Option[Pointer]] =
      guest(record.address, 8, "read through").flatMap {
        case AddressSpace.Location.Within(id, offset) =>
          if (shared.pointers.isEmpty) Right(None)
          else
            Option(shared.pointers.get(id -> offset)) match {
              case Some(target) => addressOf(target).map(address => Some(Pointer(address, pointee, storageClass)))
              case None         => Right(None)
            }
        case AddressSpace.Location.Absolute(_) => Right(None)
      }

    def write(pointer: Pointer, bytes: Array[Byte]): Either[Fault, Unit] =
      seen(pointer, bytes.length, LaunchObserver.AccessKind.Write)(
        if (suppressed(pointer) || outsideBounds(pointer, bytes.length)) Right(())
        else {
          val target = storage(pointer.address)
          if (target != null)
            start(target, pointer.address, bytes.length).map(at => Array.copy(bytes, 0, target, at, bytes.length))
          else if (pointer.address == 0L) Left(nullWrite(pointer))
          else {
            val data = Vec.from(bytes)
            forgetRelocations(pointer.address, data.nonNegativeSize)
            memory.write(GuestAddress(pointer.address), data)
          }
        }
      )

    def writeScalar(pointer: Pointer, value: Long, size: Int in 1 ~ 8): Either[Fault, Unit] =
      seen(pointer, size.raw, LaunchObserver.AccessKind.Write)(overwrite(pointer, value, size))

    private def overwrite(pointer: Pointer, value: Long, size: Int in 1 ~ 8): Either[Fault, Unit] =
      overwriteAt(pointer, 0L, value, size)

    private def overwriteAt(base: Pointer, offset: Long, value: Long, size: Int in 1 ~ 8): Either[Fault, Unit] = {
      val address = base.address + offset
      if (
        (helperInvocation && base.storageClass != StorageClass.Output && storage(address) == null) ||
        outsideBounds(address, base.bounds, size.raw)
      ) AddressSpace.Ready
      else {
        val target = storage(address)
        if (target != null) {
          val at = offsetIn(target, address, size)
          if (at < 0) Left(outOfRange(target, address, size))
          else { LittleEndian.write(value, target, at, size.widen[Int in 0 ~ 8]); AddressSpace.Ready }
        } else if (address == 0L) Left(nullWrite(base))
        else {
          forgetRelocations(address, size.widen)
          memory.writeValue(GuestAddress(address), value, size)
        }
      }
    }

    def writeScalarAt(base: Pointer, offset: Long, value: Long, size: Int in 1 ~ 8): Either[Fault, Unit] =
      if (observer == null && races == null && global == null && init == null && globalInit == null)
        overwriteAt(base, offset, value, size)
      else writeScalar(base.copy(address = base.address + offset), value, size)

    private def nullWrite(pointer: Pointer): Fault = Fault.InvalidRequest(
      s"cannot write through a null SPIR-V pointer (pointee=%${pointer.pointee}, storage=${pointer.storageClass})"
    )

    /** Stores `source` at `target` and reports the stored pointer when the target allocation has no native pointers.
      * Private storage also keeps the descriptor metadata that the address bits cannot carry.
      */
    def writePointer(target: Pointer, source: Pointer): Either[Fault, Unit] =
      writeScalar(target, source.address, 8).flatMap(_ => track(target, source))

    private def relocate(target: Pointer, source: Pointer): Either[Fault, Unit] =
      overwrite(target, source.address, 8).flatMap(_ => track(target, source))

    private def track(target: Pointer, source: Pointer): Either[Fault, Unit] =
      if (suppressed(target) || outsideBounds(target, 8)) Right(())
      else if (aperture(target.address) == PrivateAperture) {
        if (
          source.bounds.isEmpty && source.descriptors.isEmpty && source.sampler.isEmpty && source.matrixLayout.isEmpty
        )
          invocation.pointers -= target.address
        else invocation.pointers.update(target.address, source)
        Right(())
      } else if (storage(target.address) != null) Right(())
      else
        guest(target.address, 8, "write through").flatMap {
          case AddressSpace.Location.Within(destination, offset) if !memory.hasNativePointers(destination) =>
            val located =
              if (storage(source.address) != null || source.address == 0L) None
              else memory.locate(GuestAddress(source.address), 0).toOption
            located match {
              case Some(AddressSpace.Location.Within(allocation, targetOffset)) =>
                shared.handler(Event.PointerRelocation(destination, offset, allocation, targetOffset))
              case _ => Right(())
            }
          case _ => Right(())
        }

    def readPointer(source: Pointer, pointee: Int, storageClass: Int): AddressSpace.ReadResult[Pointer] =
      readScalar(source, 8).map { address =>
        val described =
          if (aperture(source.address) != PrivateAperture || outsideBounds(source, 8)) None
          else invocation.pointers.get(source.address).filter(_.address == address)
        described.fold(Pointer(address, pointee, storageClass))(_.copy(pointee = pointee, storageClass = storageClass))
      }

    /** Copies `size` bytes. Pointers keep their private descriptor metadata, and client pointers in allocations without
      * native pointers arrive relocated.
      */
    def copy(destination: Pointer, origin: Pointer, size: Int >= 0): AddressSpace.ReadResult[Unit] =
      read(origin, size).flatMap(write(destination, _)).flatMap { _ =>
        val span = size.toLong - 8L
        if (
          span < 0L || suppressed(destination) || outsideBounds(destination, size.raw) ||
          outsideBounds(origin, size.raw)
        )
          Right(())
        else {
          def moved(at: Long): Pointer = destination.copy(address = destination.address + at)
          if (aperture(destination.address) == PrivateAperture)
            invocation.pointers.keys.view.filter(key =>
              key >= destination.address && key - destination.address <= span
            ).toVector.foreach(invocation.pointers -= _)
          if (aperture(origin.address) == PrivateAperture) {
            val described = invocation.pointers.view.filter { case (key, pointer) =>
              key >= origin.address && key - origin.address <= span && load(key, 8).contains(pointer.address)
            }.toVector
            described.traverse_ { case (key, pointer) => relocate(moved(key - origin.address), pointer) }
          } else if (storage(origin.address) != null || origin.address == 0L || shared.pointers.isEmpty) Right(())
          else
            memory.locate(GuestAddress(origin.address), size) match {
              case Right(AddressSpace.Location.Within(id, offset)) if !memory.hasNativePointers(id) =>
                relocations(id, offset, span).traverse_ { case (at, target) =>
                  addressOf(target).flatMap(address =>
                    relocate(moved(at), Pointer(address, 0, StorageClass.CrossWorkgroup))
                  )
                }
              case _ => Right(())
            }
        }
      }

    /** Client relocations no longer describe a pointer slot that a plain write overlaps, even in part. */
    private def forgetRelocations(address: Long, size: Int >= 0): Unit =
      if (!shared.pointers.isEmpty && size > 0)
        memory.locate(GuestAddress(address), size) match {
          case Right(AddressSpace.Location.Within(id, offset)) if !memory.hasNativePointers(id) =>
            val first = offset.raw - 7L
            relocations(id, first, size.raw + 6L).foreach { case (at, _) => shared.pointers.remove(id -> (first + at)) }
          case _ => ()
        }

    /** Relocated client pointers whose 8 bytes start within `span` bytes of `offset`, keyed by distance from it. */
    private def relocations(id: AllocationId, offset: Long, span: Long): Vector[(Long, (AllocationId, Long))] =
      if (span < shared.pointers.size.toLong)
        Vector.range(0L, span + 1L).flatMap(at => Option(shared.pointers.get(id -> (offset + at))).map(at -> _))
      else {
        val found = Vector.newBuilder[(Long, (AllocationId, Long))]
        shared.pointers.forEach { case ((source, at), target) =>
          if (source == id && at >= offset && at - offset <= span) found += (at - offset) -> target
        }
        found.result()
      }

    def atomicReadScalar(pointer: Pointer, size: Int in 1 ~ 8): Either[Fault, Long] = {
      globalRead(pointer, size.raw)
      seen(pointer, size.raw, LaunchObserver.AccessKind.Atomic)(atomicRead(pointer, size))
    }

    private def atomicRead(pointer: Pointer, size: Int in 1 ~ 8): Either[Fault, Long] =
      if (outsideBounds(pointer, size.raw)) Right(0L)
      else if (misaligned(pointer, size)) Left(misalignedAtomic(pointer, size))
      else {
        val target = storage(pointer.address)
        if (target != null) {
          def read(): Either[Fault, Long] =
            start(target, pointer.address, size).map(at =>
              LittleEndian.decode(target, at, size.widen[Int in 0 ~ 8])
            )
          if (aperture(pointer.address) == GlobalAperture) shared.lock.withLock(read()) else read()
        } else
          guest(pointer.address, size.widen[Int >= 0], "atomically access").flatMap { _ =>
            memory.atomicModifyValue(GuestAddress(pointer.address), size)(identity)
          }
      }

    /** No GPU this VM stands for performs an atomic that is not aligned to its size: NVIDIA reports a misaligned
      * address and AMD a memory violation. Ordinary loads and stores are not checked: producers declare packed accesses
      * with `Aligned` operands, and AMD GPUs perform misaligned ones.
      */
    private def misaligned(pointer: Pointer, size: Int in 1 ~ 8): Boolean = (pointer.address & (size - 1).toLong) != 0L

    private def misalignedAtomic(pointer: Pointer, size: Int in 1 ~ 8): Fault =
      Fault.Misaligned(s"$size-byte atomic at 0x${pointer.address.toHexString}")

    def atomicWriteScalar(pointer: Pointer, value: Long, size: Int in 1 ~ 8): Either[Fault, Unit] =
      atomicModifyScalar(pointer, size, overwrites = true)(_ => value).map(_ => ())

    def atomicModifyScalar(
        pointer: Pointer,
        size: Int in 1 ~ 8,
        dispatchLocal: Boolean = false,
        overwrites: Boolean = false
    )(update: Long => Long): Either[Fault, Long] = {
      if (!overwrites) globalRead(pointer, size.raw)
      seen(pointer, size.raw, LaunchObserver.AccessKind.Atomic)(atomicModify(pointer, size, dispatchLocal)(update))
    }

    private def atomicModify(pointer: Pointer, size: Int in 1 ~ 8, dispatchLocal: Boolean)(
        update: Long => Long
    ): Either[Fault, Long] =
      if (suppressed(pointer) || outsideBounds(pointer, size.raw)) Right(0L)
      else if (misaligned(pointer, size)) Left(misalignedAtomic(pointer, size))
      else {
        val target = storage(pointer.address)
        if (target != null) {
          def modify(): Either[Fault, Long] = start(target, pointer.address, size).map { at =>
            val width    = size.widen[Int in 0 ~ 8]
            val previous = LittleEndian.decode(target, at, width)
            LittleEndian.write(update(previous), target, at, width)
            previous
          }
          if (aperture(pointer.address) == GlobalAperture) shared.lock.withLock(modify()) else modify()
        } else
          guest(pointer.address, size.widen[Int >= 0], "atomically access").flatMap { _ =>
            forgetRelocations(pointer.address, size.widen)
            if (dispatchLocal) memory.atomicModifyLocalValue(GuestAddress(pointer.address), size)(update)
            else memory.atomicModifyValue(GuestAddress(pointer.address), size)(update)
          }
      }
  }

  object DeviceQueue {
    type Write = (Pointer, Array[Byte]) => Either[Fault, Unit]

    inline val Complete       = 0
    inline val Running        = 1
    inline val Submitted      = 2
    inline val Queued         = 3
    inline val FailedWaitList = -14

    inline val Success              = 0
    inline val InvalidQueue         = -102
    inline val InvalidNDRange       = -160
    inline val InvalidEventWaitList = -57
    inline val InvalidArgSize       = -51

    private enum Origin derives CanEqual {
      case Command, User
    }

    case class NDRange(dimensions: Int, offset: Vector[Long], global: Vector[Long], local: Vector[Long])

    case class Command(event: Long, waits: Vector[Long], action: Action)

    enum Action derives CanEqual {
      case Kernel(function: Int, range: NDRange, literal: Array[Byte], literalAlignment: Int, locals: Vector[Long])
      case Marker
    }

    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    private class EventState(
        var status: Int,
        var references: Int,
        val user: Boolean,
        val parent: Option[Long],
        val queued: Long
    ) {
      var children: Int                          = 0
      var executed: Boolean                      = false
      var start: Long                            = 0L
      var end: Long                              = 0L
      var complete: Long                         = 0L
      val captures: mutable.ArrayBuffer[Pointer] = mutable.ArrayBuffer.empty
    }
  }

  /** Commands that work-items enqueue to device queues. A dispatch runs them once its own work-items finish, in an
    * order that respects their wait lists; an event completes once its command and every command that command enqueued
    * have completed.
    */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  class DeviceQueue {
    import DeviceQueue.*

    private val lock                  = ReentrantLock()
    private val pending               = mutable.ArrayBuffer.empty[Command]
    private val events                = mutable.LongMap.empty[EventState]
    private var nextEvent             = 1L
    private var running: Option[Long] = None

    def isEmpty: Boolean = lock.withLock(pending.isEmpty)

    private def allocate(origin: Origin, references: Int): Long = {
      val handle = nextEvent
      nextEvent += 1
      val user   = origin == Origin.User
      val parent = if (user) None else running
      parent.foreach(events(_).children += 1)
      events.update(
        handle,
        EventState(if (user) Submitted else Queued, references, user, parent, platform.monotonicNanos)
      )
      handle
    }

    private def waitable(waits: Vector[Long]): Boolean = waits.forall(events.contains)

    /** Queues a command and returns its event, or the enqueue status that rejected it. */
    inline def enqueue(waits: Vector[Long], returned: Boolean)(inline command: Long => Command): Either[Int, Long] =
      lock.withLock {
        if (!waitable(waits)) Left(InvalidEventWaitList)
        else {
          val handle = allocate(Origin.Command, if (returned) 1 else 0)
          pending += command(handle)
          Right(handle)
        }
      }

    def userEvent(): Long = lock.withLock(allocate(Origin.User, 1))

    def valid(handle: Long): Boolean = lock.withLock(events.get(handle).exists(_.references > 0))

    def retain(handle: Long): Unit = lock.withLock(events.get(handle).foreach(_.references += 1))

    def release(handle: Long): Unit = lock.withLock(events.get(handle).foreach(event =>
      event.references = math.max(0, event.references - 1)
    ))

    def setStatus(handle: Long, status: Int, write: Write): Either[Fault, Unit] = lock.withLock {
      events.get(handle) match {
        case Some(event) if event.user && event.status > Complete =>
          complete(handle, if (status < Complete) status else Complete, write)
        case Some(_) => Left(Fault.InvalidRequest("set_user_event_status requires a user event that has not completed"))
        case None    => Left(Fault.InvalidRequest(s"device event $handle does not exist"))
      }
    }

    def capture(handle: Long, pointer: Pointer, write: Write): Either[Fault, Unit] = lock.withLock {
      events.get(handle) match {
        case Some(event) if event.status <= Complete => profile(event, pointer, write)
        case Some(event)                             =>
          event.captures += pointer
          Right(())
        case None => Left(Fault.InvalidRequest(s"device event $handle does not exist"))
      }
    }

    /** The next command whose wait list has completed. Commands waiting on failed events fail in turn. */
    def next(write: Write): Either[Fault, Option[Command]] = lock.withLock {
      def loop(): Either[Fault, Option[Command]] =
        pending.indexWhere(_.waits.forall(events(_).status <= Complete)) match {
          case -1    => Right(None)
          case index =>
            val command = pending.remove(index)
            if (command.waits.exists(events(_).status < Complete))
              executed(command.event, FailedWaitList, write).flatMap(_ => loop())
            else Right(Some(command))
        }
      loop()
    }

    def begin(command: Command): Unit = lock.withLock {
      val event = events(command.event)
      event.status = Running
      event.start = platform.monotonicNanos
      running = Some(command.event)
    }

    def finish(command: Command, write: Write): Either[Fault, Unit] = lock.withLock {
      running = None
      executed(command.event, Complete, write)
    }

    private def executed(handle: Long, status: Int, write: Write): Either[Fault, Unit] = {
      val event = events(handle)
      event.end = platform.monotonicNanos
      event.executed = true
      event.status = if (status < Complete) status else Running
      if (event.children == 0) complete(handle, status, write) else Right(())
    }

    private def complete(handle: Long, status: Int, write: Write): Either[Fault, Unit] = {
      val event = events(handle)
      event.status = status
      if (event.end == 0L) event.end = platform.monotonicNanos
      event.complete = platform.monotonicNanos
      for {
        _ <- event.captures.toVector.traverse_(profile(event, _, write))
        _ <- event.parent.fold[Either[Fault, Unit]](Right(())) { parentHandle =>
          val parent = events(parentHandle)
          parent.children -= 1
          if (parent.executed && parent.children == 0) complete(parentHandle, parent.status.min(Complete), write)
          else Right(())
        }
      } yield ()
    }

    private def profile(event: EventState, pointer: Pointer, write: Write): Either[Fault, Unit] = {
      val start     = if (event.start == 0L) event.queued else event.start
      val execution = math.max(1L, event.end - start)
      val bytes     = Array.ofDim[Byte](16)
      LittleEndian.write(execution, bytes, 0, 8)
      LittleEndian.write(math.max(execution, event.complete - start), bytes, 8, 8)
      write(pointer, bytes)
    }
  }
}
