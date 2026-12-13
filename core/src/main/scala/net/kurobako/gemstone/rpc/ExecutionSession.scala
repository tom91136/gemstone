package net.kurobako.gemstone.rpc

import java.util.concurrent.atomic.AtomicReference
import java.util.concurrent.locks.ReentrantLock
import net.kurobako.gemstone.*
import net.kurobako.gemstone.binary.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.collection.Vec.*
import net.kurobako.gemstone.concurrent.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.constraint.auto.*
import net.kurobako.gemstone.graphics.*
import net.kurobako.gemstone.graphics.GraphicsProtocol.*
import net.kurobako.gemstone.graphics.ShaderMetadata.*
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.rpc.ExecutionRPC.*
import net.kurobako.gemstone.vm.*
import scala.annotation.tailrec
import scala.collection.immutable.Queue
import scala.collection.mutable
import scala.concurrent.ExecutionContext
import scala.runtime.LongRef
import scala.util.control.NonFatal

object ExecutionSession {

  /** `sliceCount` slices of `rowCount` rows of `rowBytes` bytes, starting at `offset` of an allocation. */
  case class Rectangle(
      offset: Long >= 0,
      rowBytes: Int > 0,
      rowCount: Int > 0,
      sliceCount: Int > 0,
      rowPitch: Int > 0,
      slicePitch: Int > 0
  ) derives CanEqual

  private def defaultAllocationWindows(layout: AddressLayout.ReservedLayout): Int > 0 =
    ((layout.allocationLimit - layout.allocationBase) / AddressLayout.AllocationStride).toInt.unsafe[Int > 0]

  private def defaultProgramWindows(layout: AddressLayout.ReservedLayout): Int > 0 =
    (((layout.programLimit - layout.programBase) / AddressLayout.ProgramStride) - 1L).toInt.unsafe[Int > 0]

  // the host mirror describes an allocation extent with an Int
  private val HostExtentLimit: Long = Int.MaxValue

  private val Closed = ExecutionFailure.Failed("execution session is closed")

  private def notRegistered(id: AllocationId): ExecutionFailure =
    ExecutionFailure.NotFound(s"allocation $id is not registered")

  private def notLoaded(id: ProgramId): ExecutionFailure = ExecutionFailure.NotFound(s"program $id is not loaded")

  private def syntheticAddress(layout: AddressLayout.ReservedLayout, id: AllocationId): GuestAddress =
    GuestAddress(layout.allocationBase + (id.raw - 1L) * AddressLayout.AllocationStride)

  private def failure(fault: Fault): ExecutionFailure = fault match {
    case Fault.InvalidRequest(_)                 => ExecutionFailure.InvalidRequest(fault.description)
    case Fault.NotFound(_)                       => ExecutionFailure.NotFound(fault.description)
    case Fault.Unsupported(_)                    => ExecutionFailure.Unsupported(fault.description)
    case Fault.InvalidProgram(_)                 => ExecutionFailure.InvalidProgram(fault.description)
    case Fault.InvalidConfiguration(_)           => ExecutionFailure.InvalidConfiguration(fault.description)
    case Fault.OutOfResources(_)                 => ExecutionFailure.OutOfResources(fault.description)
    case Fault.Memory(_)                         => ExecutionFailure.IllegalAddress(fault.description)
    case Fault.Misaligned(_)                     => ExecutionFailure.MisalignedAddress(fault.description)
    case Fault.IllegalInstruction(_)             => ExecutionFailure.IllegalInstruction(fault.description)
    case Fault.Trap(_)                           => ExecutionFailure.Trapped(fault.description)
    case Fault.Assertion(_)                      => ExecutionFailure.AssertionFailed(fault.description)
    case Fault.Hang(_) | Fault.BudgetExceeded(_) => ExecutionFailure.TimedOut(fault.description)
    case _                                       => ExecutionFailure.Failed(fault.description)
  }

  private def rejected(fault: Fault): ExecutionFailure = fault match {
    case Fault.InvalidRequest(_) | Fault.Unsupported(_) => ExecutionFailure.InvalidProgram(fault.description)
    case _                                              => failure(fault)
  }

  private def memoryFault(error: ExecutionFailure): Fault = Fault.Memory(s"memory operation failed: ${error.message}")

  private def outOfRange(id: AllocationId, offset: Long, size: Long, limit: Long > 0): ExecutionFailure =
    ExecutionFailure.InvalidRequest(s"allocation $id: byte range $offset + $size exceeds allocation size $limit")

  private val Written: Either[Fault, Unit] = Right(())

  /** Program retention and binding reservations share the session state lock. */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private class ProgramEntry(
      val loaded: Backend.Program,
      val source: Option[String],
      val window: Option[ProgramWindow]
  ) {
    private var retained                               = Set.empty[AllocationId]
    private var reservation: Option[Set[AllocationId]] = None
    private var unloading                              = false
    def allocations: Set[AllocationId]                 = retained
    def isBinding: Boolean                             = reservation.nonEmpty
    def isUnloading: Boolean                           = unloading
    def beginBinding(allocation: AllocationId): Unit   = {
      require(!isBinding && !unloading, "program cannot begin another binding")
      reservation = Some(retained)
      retained += allocation
    }
    def finishBinding(accepted: Boolean): Unit = {
      if (!accepted) reservation.foreach(previous => retained = previous)
      reservation = None
    }
    def beginUnload(): Unit = {
      require(!isBinding && !unloading, "program cannot begin unloading")
      unloading = true
    }
  }

  private case class State(
      programs: Map[ProgramId, ProgramEntry],
      completions: Map[CompletionId, Completion],
      nextAllocation: AllocationId,
      nextProgram: ProgramId,
      nextCompletion: CompletionId,
      addresses: AllocationAddressIndex = AllocationAddressIndex.Empty,
      released: Queue[AllocationId] = Queue.empty,
      nextProgramWindow: ProgramWindow = ProgramWindow(1L),
      releasedProgramWindows: Queue[ProgramWindow] = Queue.empty,
      programWindows: Map[ProgramWindow, ProgramId] = Map.empty
  ) {
    def allocation(id: AllocationId): Option[StoredAllocation] = Option(addresses.entry(id)).map(_.allocation)
    def hasHostBackedAllocations: Boolean                      = addresses.hasHostBacked

    def withAllocation(id: AllocationId, allocation: StoredAllocation): State =
      copy(addresses = addresses.updated(id, allocation))
    def withoutAllocation(id: AllocationId): State =
      copy(addresses = addresses.removed(id), released = released.enqueue(id))
    def withoutAllocations: State = copy(addresses = AllocationAddressIndex.Empty, released = Queue.empty)
    def withoutPrograms: State    = copy(
      programs = Map.empty,
      completions = Map.empty,
      programWindows = Map.empty,
      releasedProgramWindows = Queue.empty,
      nextProgramWindow = ProgramWindow(1L)
    )

    def withProgram(id: ProgramId, entry: ProgramEntry): State =
      copy(
        programs = programs.updated(id, entry),
        programWindows = entry.window.fold(programWindows)(programWindows.updated(_, id))
      )
    def withoutProgram(id: ProgramId): State =
      programs.get(id) match {
        case Some(entry) =>
          copy(
            programs = programs.removed(id),
            programWindows = entry.window.fold(programWindows)(programWindows.removed),
            releasedProgramWindows = entry.window.fold(releasedProgramWindows)(releasedProgramWindows.enqueue)
          )
        case None => this
      }

    /** A fresh window while the layout has one, then the longest released one. */
    def window(capacity: Int > 0): Option[(AllocationId, State)] =
      if (nextAllocation.raw <= capacity.raw)
        Some(nextAllocation -> copy(nextAllocation = nextAllocation.next))
      else released.dequeueOption.map((id, rest) => id -> copy(released = rest))

    def programWindow(capacity: Int > 0): Option[(ProgramWindow, State)] =
      if (nextProgramWindow.raw <= capacity.raw)
        Some(nextProgramWindow -> copy(nextProgramWindow = nextProgramWindow.next))
      else releasedProgramWindows.dequeueOption.map((window, rest) => window -> copy(releasedProgramWindows = rest))

    def loaded(id: ProgramId): Either[ExecutionFailure, ProgramEntry] =
      programs.get(id).filterNot(_.isUnloading).toRight(notLoaded(id))

    def hasPendingCompletion(program: ProgramId): Boolean =
      completions.values.exists(completion => completion.program.contains(program) && completion.isPending)
  }
}

/** Process-neutral program and memory receiver shared by every native API facade. */
class ExecutionSession(
    backends: List[Backend],
    taskLimits: TaskControl.Limits = TaskControl.Limits.Default,
    executionContext: ExecutionContext = ExecutionContext.parasitic,
    parallelism: Int > 0 = 1,
    specialization: Option[Backend.Specialization] = None,
    graphics: Option[GraphicsBackend] = None,
    maxPrintEvents: Int > 0 = 16384,
    schedule: ConcurrencySchedule = ConcurrencySchedule.Fixed,
    checks: ConcurrencyChecks = ConcurrencyChecks.Off,
    ipc: IpcExports = IpcExports(),
    allocationWindows: Option[Int > 0] = None,
    programWindows: Option[Int > 0] = None,
    layout: AddressLayout.ReservedLayout,
    memory: MemoryBudget = MemoryBudget.Unlimited
) extends AutoCloseable {
  import ExecutionSession.*

  private val registry = BackendRegistry(backends)

  private val allocationWindowCount: Int > 0 =
    allocationWindows.getOrElse(ExecutionSession.defaultAllocationWindows(layout))
  private val programWindowCount: Int > 0 =
    programWindows.getOrElse(ExecutionSession.defaultProgramWindows(layout))

  private val state = AtomicReference(
    State(Map.empty, Map.empty, AllocationId(1L), ProgramId(1L), CompletionId(1L))
  )

  private val stateLock            = ReentrantLock()
  private val stateChanged         = PlatformConcurrency.condition(stateLock)
  private val pendingCompletions   = mutable.Queue.empty[Completion]
  private val programLifecycleLock = PlatformConcurrency.readWriteLock()
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private var executionWorkers = 0
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  @volatile private var closed = false

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  private val host = HostCoherence(
    stateLock,
    stateChanged,
    id => state.get().completions.get(id),
    () => closed,
    (address, size) => {
      val entry = state.get().addresses.resolve(address, size)
      entry != null && entry.allocation.hostBacked
    },
    address =>
      state.get().addresses.resolve(address, 1) match {
        case null  => None
        case entry =>
          Option.when(entry.size <= HostExtentLimit)(HostMemoryRange(entry.base, entry.size.toInt.unsafe[Int > 0]))
      },
    () => state.get().hasHostBackedAllocations
  )

  /** The current state of an open session; callers hold the state lock. */
  private def open: Either[ExecutionFailure, State] = if (closed) Left(Closed) else Right(state.get())

  def registerAllocation(size: Long > 0): Either[ExecutionFailure, AllocationId] = stateLock.withLock {
    open.flatMap { current =>
      if (size > StoredAllocation.MaximumBytes)
        Left(ExecutionFailure.OutOfResources(s"allocation of $size bytes exceeds ${StoredAllocation.MaximumBytes}"))
      else
        current.window(allocationWindowCount) match {
          case None =>
            Left(
              ExecutionFailure.OutOfResources(s"session exhausted its ${allocationWindowCount.raw} allocation windows")
            )
          case Some((id, reserved)) =>
            val allocation =
              StoredAllocation(StoredAllocation.Storage(size, checks.strict, memory), syntheticAddress(layout, id))
            state.set(reserved.withAllocation(id, allocation))
            Right(id)
        }
    }
  }

  /** Register an immutable client-address alias; storage and lifetime remain owned by the allocation. */
  def registerAllocationAddress(
      id: AllocationId,
      address: GuestAddress,
      hostBacked: Boolean = false,
      devices: Int = StoredAllocation.AllDevices
  ): Either[ExecutionFailure, Unit] = stateLock.withLock {
    open.flatMap { current =>
      current.allocation(id).toRight(notRegistered(id)).flatMap { allocation =>
        val size = allocation.size.raw
        if (address.raw <= 0 || address.raw > Long.MaxValue - size)
          Left(ExecutionFailure.InvalidRequest("allocation address alias has an invalid or overflowing range"))
        else if (hostBacked && size > HostExtentLimit)
          Left(ExecutionFailure.OutOfResources(s"host-backed allocation of $size bytes exceeds $HostExtentLimit"))
        else if (allocation.aliased && allocation.base == address && allocation.hostBacked == hostBacked) Right(())
        else if (allocation.aliased)
          Left(ExecutionFailure.InvalidRequest("allocation address alias cannot be remapped"))
        else if (
          current.addresses.allocations.exists(other =>
            other.aliased && address.raw < other.base.raw + other.size && other.base.raw < address.raw + size
          )
        ) Left(ExecutionFailure.InvalidRequest("allocation address aliases overlap"))
        else {
          if (hostBacked) allocation.storage.markWritten()
          val aliased = allocation.copy(base = address, aliased = true, hostBacked = hostBacked, devices = devices)
          state.set(current.withAllocation(id, aliased))
          Right(())
        }
      }
    }
  }

  /** Restricts the dispatches that may access an allocation to those of the devices in the bit set. */
  def setAllocationDevices(id: AllocationId, devices: Int): Either[ExecutionFailure, Unit] = stateLock.withLock {
    open.flatMap { current =>
      current.allocation(id).toRight(notRegistered(id)).map { allocation =>
        state.set(current.withAllocation(id, allocation.copy(devices = devices)))
      }
    }
  }

  def releaseAllocation(id: AllocationId): Either[ExecutionFailure, Unit] = stateLock.withLock {
    val current = state.get()
    current.allocation(id) match {
      case None                                                                  => Left(notRegistered(id))
      case Some(_) if current.programs.values.exists(_.allocations.contains(id)) =>
        Left(ExecutionFailure.InvalidRequest(s"allocation $id is retained by a program global"))
      case Some(_) if current.completions.values.exists(_.allocations.contains(id)) =>
        Left(ExecutionFailure.InvalidRequest(s"allocation $id is retained by completion"))
      case Some(allocation) =>
        state.set(current.withoutAllocation(id))
        retire(allocation)
        Right(())
    }
  }

  private def retire(allocation: StoredAllocation): Unit = {
    if (!allocation.imported) ipc.revoke(allocation.storage)
    allocation.storage.release()
  }

  def exportAllocation(id: AllocationId): Either[ExecutionFailure, Vec[Byte]] = stateLock.withLock {
    open.flatMap { current =>
      current.allocation(id).toRight(notRegistered(id)).flatMap { allocation =>
        if (allocation.hostBacked || allocation.imported)
          Left(ExecutionFailure.InvalidRequest(s"allocation $id cannot be exported"))
        else Right(ipc.exported(allocation.storage))
      }
    }
  }

  def importAllocation(handle: Vec[Byte]): Either[ExecutionFailure, ImportedAllocation] = stateLock.withLock {
    open.flatMap { current =>
      current.window(allocationWindowCount) match {
        case None =>
          Left(
            ExecutionFailure.OutOfResources(s"session exhausted its ${allocationWindowCount.raw} allocation windows")
          )
        case Some((id, reserved)) =>
          ipc.opened(handle).map { storage =>
            state.set(reserved.withAllocation(
              id,
              StoredAllocation(storage, syntheticAddress(layout, id), imported = true)
            ))
            ImportedAllocation(id, storage.size)
          }
      }
    }
  }

  def closeImportedAllocation(id: AllocationId): Either[ExecutionFailure, Unit] = stateLock.withLock {
    val current = state.get()
    current.allocation(id) match {
      case Some(allocation) if allocation.imported => releaseAllocation(id)
      case Some(_) => Left(ExecutionFailure.InvalidRequest(s"allocation $id was not imported"))
      case None    => Left(notRegistered(id))
    }
  }

  def load(
      encoding: ProgramEncoding,
      image: Vec[Byte],
      source: Option[String] = None
  ): Either[ExecutionFailure, ProgramId] = {
    // Reserve the identity under the state lock, but decode outside it: allocation
    // and dispatch requests must not wait behind loading a large code object.
    val reserved = stateLock.withLock {
      open.map { current =>
        state.set(current.copy(nextProgram = current.nextProgram.next))
        current.nextProgram
      }
    }
    reserved.flatMap { id =>
      val loaded = programLifecycleLock.writeLock().withLock(
        backendFor(encoding).flatMap(_.load(image).left.map(rejected(_)))
      )
      loaded match {
        case Left(error)    => Left(error)
        case Right(program) =>
          val window   = reserveWindow(program)
          val prepared = window.flatMap { reserved =>
            program.bindFunctionPointerNamespace(id).left.map(failure(_)).flatMap { _ =>
              reserved.fold[Either[ExecutionFailure, Unit]](Right(())) { value =>
                program.bindCodeWindow(value, layout).left.map(failure(_))
              }
            }.map(_ => reserved)
          }
          val installed = prepared.flatMap { reserved =>
            stateLock.withLock {
              open.map(current => state.set(current.withProgram(id, ProgramEntry(program, source, reserved))))
            }
          }
          installed match {
            case Left(error) =>
              programLifecycleLock.writeLock().withLock(program.close())
              window.toOption.flatten.foreach(discardWindow)
              Left(error)
            case Right(_) => Right(id)
          }
      }
    }
  }

  private def reserveWindow(program: Backend.Program): Either[ExecutionFailure, Option[ProgramWindow]] =
    if (!program.usesCodeWindow) Right(None)
    else stateLock.withLock {
      open.flatMap { current =>
        current.programWindow(programWindowCount).toRight(
          ExecutionFailure.OutOfResources(s"session exhausted its ${programWindowCount.raw} program windows")
        ).map { (window, next) =>
          state.set(next)
          Some(window)
        }
      }
    }

  private def discardWindow(window: ProgramWindow): Unit = stateLock.withLock {
    val current = state.get()
    state.set(current.copy(releasedProgramWindows = current.releasedProgramWindows.enqueue(window)))
  }

  def describeImage(
      encoding: ProgramEncoding,
      image: Vec[Byte],
      name: NonEmpty[String]
  ): Either[ExecutionFailure, KernelMetadata] =
    backendFor(encoding).flatMap { backend =>
      backend.load(image).left.map(rejected(_)).flatMap { program =>
        try program.kernel(name).left.map(failure(_))
        finally program.close()
      }
    }

  private def specializer: Either[ExecutionFailure, Backend.Specialization] =
    specialization.toRight(ExecutionFailure.InvalidRequest("image specialization is unavailable"))

  private def graphicsBackend: Either[ExecutionFailure, GraphicsBackend] =
    graphics.toRight(ExecutionFailure.Unsupported("graphics backend is unavailable"))

  def describeSpecialization(image: Vec[Byte]): Either[ExecutionFailure, Vec[SpecializationInfo]] =
    specializer.flatMap(_.describe(image).left.map(failure(_)))

  def prepareShader(shader: ShaderStage): Either[ExecutionFailure, PreparedShader] =
    graphicsBackend.flatMap(_.prepare(shader).left.map(failure(_)))

  def specializeImage(image: Vec[Byte], constants: Vec[SpecializationConstant]): Either[ExecutionFailure, Vec[Byte]] =
    specializer.flatMap(_.specialize(image, constants).left.map(failure(_)))

  def linkImages(images: Vec[LinkInput]): Either[ExecutionFailure, Backend.LinkedImage] =
    specializer.flatMap(_.link(images.map(_.image)).left.map(failure(_)))

  def unload(id: ProgramId): Either[ExecutionFailure, Unit] = {
    // Reserve unloading before entering the backend. Keep bound allocations retained
    // until close finishes, without holding the session state lock during backend work.
    val reserved = stateLock.withLock {
      val current = state.get()
      current.loaded(id).flatMap { entry =>
        if (entry.isBinding) Left(ExecutionFailure.InvalidRequest(s"program $id has a global binding in progress"))
        else if (current.hasPendingCompletion(id))
          Left(ExecutionFailure.InvalidRequest(s"program $id is retained by pending execution"))
        else { entry.beginUnload(); Right(entry.loaded) }
      }
    }
    reserved.map { program =>
      try programLifecycleLock.writeLock().withLock(program.close())
      finally {
        stateLock.withLock {
          val current = state.get()
          state.set(current.withoutProgram(id))
        }
        cleanupClosedSession()
      }
    }
  }

  def kernel(id: ProgramId, name: NonEmpty[String]): Either[ExecutionFailure, KernelMetadata] =
    describe(id)(_.kernel(name))

  def build(id: ProgramId, name: NonEmpty[String]): Either[ExecutionFailure, Unit] = describe(id)(_.build(name))

  def symbols(id: ProgramId): Either[ExecutionFailure, ProgramSymbols] = describe(id)(_.symbols)

  def global(id: ProgramId, name: NonEmpty[String]): Either[ExecutionFailure, ProgramGlobal] =
    describe(id)(_.global(name))

  // Unload and session cleanup make a program unavailable, then close it under the write lock.
  private def describe[A](id: ProgramId)(query: Backend.Program => Either[Fault, A]): Either[ExecutionFailure, A] =
    program(id).flatMap(_ =>
      programLifecycleLock.readLock().withLock(program(id).flatMap(query(_).left.map(failure(_))))
    )

  /** Bind outside the state lock while reserving program/allocation ownership across backend preparation. */
  def bindGlobal(
      id: ProgramId,
      name: NonEmpty[String],
      allocation: AllocationId,
      offset: Long >= 0
  ): Either[ExecutionFailure, Unit] = {
    val result = programLifecycleLock.writeLock().withLock {
      val reserved = stateLock.withLock {
        for {
          current <- open
          entry   <- current.loaded(id)
          _       <- Either.cond(
            !current.hasPendingCompletion(id),
            (),
            ExecutionFailure.InvalidRequest("cannot bind globals during pending execution")
          )
          stored <- current.allocation(allocation).toRight(notRegistered(allocation))
        } yield {
          entry.beginBinding(allocation)
          stored.size -> entry
        }
      }
      reserved.flatMap { (size, entry) =>
        val attempted =
          try
            program(id).flatMap { loaded =>
              loaded.global(name)
                .flatMap(image => GlobalBinding.validated(name, allocation, offset, image.size, size))
                .flatMap(loaded.bindGlobal(name, _, BindingMemory))
                .left.map(failure(_))
            }
          catch {
            case NonFatal(error) =>
              Left(ExecutionFailure.Failed(s"program global binding failed: ${throwables.detail(error)}"))
          }
        stateLock.withLock {
          entry.finishBinding(attempted.isRight && !closed)
          open.flatMap(_ => attempted)
        }
      }
    }
    cleanupClosedSession()
    result
  }

  private object Storage extends CompletionMemory.Storage {
    override def lock: ReentrantLock           = stateLock
    override def index: AllocationAddressIndex = state.get().addresses
    override def tracksWrites: Boolean         = checks.strict

    override protected def unregistered(id: AllocationId): Fault                   = memoryFault(notRegistered(id))
    override protected def outside(range: AllocationRange, limit: Long > 0): Fault =
      memoryFault(outOfRange(range.allocation, range.offset, range.size.toLong, limit))

    override def read(
        entry: AllocationAddressIndex.Entry,
        offset: Long >= 0,
        size: Int >= 0
    ): Either[Fault, Vec[Byte]] = {
      val storage = entry.allocation.storage
      storage.read(offset, size.toLong) { live =>
        if (!live) Left(unregistered(entry.id))
        else {
          val bytes = Array.ofDim[Byte](size)
          storage.copyTo(offset, bytes, 0, size)
          Right(Vec.unsafeWrapArray(bytes))
        }
      }
    }

    @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
    override def readValueInto(
        entry: AllocationAddressIndex.Entry,
        offset: Long >= 0,
        size: Int in 1 ~ 8,
        into: LongRef
    ): Fault | Null = {
      val storage = entry.allocation.storage
      storage.read(offset, size.toLong) { live =>
        if (!live) unregistered(entry.id)
        else { into.elem = storage.decode(offset, size.widen[Int in 0 ~ 8]); null }
      }
    }

    override def write(
        entry: AllocationAddressIndex.Entry,
        offset: Long >= 0,
        bytes: Vec[Byte],
        completion: Completion
    ): Either[Fault, Unit] = {
      val storage = entry.allocation.storage
      storage.write(offset, bytes.length) { live =>
        if (!live) Left(unregistered(entry.id))
        else {
          storage.copyFrom(offset, bytes)
          if (bytes.nonEmpty) completion.markDirty(entry, offset, bytes.nonNegativeSize)
          Written
        }
      }
    }

    override def writeValue(
        entry: AllocationAddressIndex.Entry,
        offset: Long >= 0,
        value: Long,
        size: Int in 1 ~ 8,
        completion: Completion
    ): Either[Fault, Unit] = {
      val storage = entry.allocation.storage
      storage.write(offset, size.toLong) { live =>
        if (!live) Left(unregistered(entry.id))
        else {
          storage.encode(offset, value, size.widen[Int in 0 ~ 8])
          completion.markDirty(entry, offset, size)
          Written
        }
      }
    }

    override def atomicModifyValue(
        entry: AllocationAddressIndex.Entry,
        offset: Long >= 0,
        size: Int in 1 ~ 8,
        completion: Completion
    )(update: Long => Long): Either[Fault, Long] = {
      val storage = entry.allocation.storage
      storage.write(offset, size.toLong) { live =>
        if (!live) Left(unregistered(entry.id))
        else {
          val width    = size.widen[Int in 0 ~ 8]
          val previous = storage.decode(offset, width)
          storage.encode(offset, update(previous), width)
          completion.markDirty(entry, offset, size)
          Right(previous)
        }
      }
    }
  }

  private object BindingMemory extends AddressSpace {
    override def nvidiaWindows: Int = state.get().addresses.nvidiaWindows
    override def read(region: AllocationId, offset: Long >= 0, size: Int >= 0): Either[Fault, Vec[Byte]] =
      ExecutionSession.this.read(AllocationRange(region, offset, size)).left.map(memoryFault(_))
    override def write(region: AllocationId, offset: Long >= 0, bytes: Vec[Byte]): Either[Fault, Unit] =
      ExecutionSession.this.write(region, offset, bytes).left.map(memoryFault(_))
    override def atomicModifyValue(region: AllocationId, offset: Long >= 0, size: Int in 1 ~ 8)(
        update: Long => Long
    ): Either[Fault, Long] =
      ExecutionSession.this.atomicModifyValue(AllocationScalar(region, offset, size))(update).left.map(memoryFault(_))
    override def address(region: AllocationId, offset: Long >= 0): Either[Fault, GuestAddress] =
      Storage.address(region, offset)
    override def locate(address: GuestAddress, size: Int >= 0): Either[Fault, AddressSpace.Location] =
      Storage.locate(address, size)
  }

  def writeGlobal(
      id: ProgramId,
      name: NonEmpty[String],
      offset: Long >= 0,
      bytes: Vec[Byte]
  ): Either[ExecutionFailure, Unit] =
    stateLock.withLock(open.flatMap(_.loaded(id))).flatMap(_ =>
      programLifecycleLock.writeLock().withLock(program(id).flatMap(_.writeGlobal(
        name,
        offset,
        bytes
      ).left.map(failure(_))))
    )

  // Called after validation while holding stateLock; workers start after that lock is released.
  private def enqueue(current: State, program: Option[ProgramId], references: Set[AllocationId], device: Int)(
      execute: Completion.Execute
  ): CompletionId = {
    val id     = current.nextCompletion
    val module =
      program.flatMap(id => current.programs.get(id).flatMap(_.source)).orElse(program.map(id => s"program-${id.raw}"))
    val control = TaskControl(
      taskLimits,
      onSlice = () => host.schedulePublication(id),
      races = checks.monitor(handleEvent(id, _), module),
      strict = checks.strictMonitor(handleEvent(id, _))
    )
    val completion = Completion(id, program, execute, references, control, device, maxPrintEvents, memory)
    state.set(current.copy(completions = current.completions.updated(id, completion), nextCompletion = id.next))
    pendingCompletions.enqueue(completion)
    id
  }

  def launch(
      program: ProgramId,
      task: KernelTask,
      descriptorBindings: Vec[DescriptorBinding] = Vec.empty,
      device: Int = 0
  ): Either[ExecutionFailure, CompletionId] = {
    val accepted = stateLock.withLock {
      for {
        current <- open
        entry   <- current.loaded(program)
        _ <- Either.cond(!entry.isBinding, (), ExecutionFailure.InvalidRequest("program global binding is in progress"))
        loaded = entry.loaded
        effective <-
          if (!task.discoverArgumentRelocations) Right(task)
          else
            loaded.kernel(task.kernelName).left.map(failure(_)).flatMap(metadata =>
              task.withPointerRelocations(TaskValidation.discover(task, metadata, current.addresses))
                .left.map(ExecutionFailure.InvalidRequest(_))
            )
        _ <- TaskValidation.validate(effective, current.addresses, descriptorBindings)
        _ <- effective.argumentBuffer.fold[Either[ExecutionFailure, Unit]](Right(())) { buffer =>
          loaded.kernel(effective.kernelName).left.map(failure(_)).flatMap(metadata =>
            Either.cond(
              metadata.argumentBlockSize.toLong <=
                current.addresses.entry(buffer.region).size.raw - buffer.offset,
              (),
              ExecutionFailure.InvalidRequest("kernel argument block exceeds its allocation")
            )
          )
        }
        images <-
          if (descriptorBindings.isEmpty) Right(Set.empty[AllocationId])
          else graphics.toRight(ExecutionFailure.Unsupported("descriptor preparation backend is unavailable")).flatMap(
            _.validateDescriptorBindings(
              descriptorBindings,
              effective.arguments.nonNegativeSize,
              id => current.allocation(id).map(_.size)
            ).left.map(message => ExecutionFailure.InvalidRequest(s"invalid descriptor bindings: $message"))
          )
      } yield enqueue(
        current,
        Some(program),
        TaskValidation.referenced(effective) ++ entry.allocations ++ images,
        device
      ) { context =>
        if (descriptorBindings.isEmpty) loaded.execute(effective, context).map(_ => None)
        else graphics.toRight(Fault.Unsupported("graphics backend is unavailable")).flatMap(
          _.withDescriptorBindings(descriptorBindings, context.memory, context.control) {
            (preparedMemory, descriptors, relocations) =>
              val replacements = descriptorBindings.zip(descriptors).map { (binding, range) =>
                binding.argument.raw -> KernelTask.Argument.Memory(range.allocation, range.offset, Some(range.size))
              }.toMap
              effective.withArguments(Vec.from(effective.arguments.zipWithIndex.map { (argument, index) =>
                replacements.getOrElse(index, argument)
              })).flatMap(_.withPointerRelocations(relocations)).left.map(Fault.InvalidRequest(_)).flatMap(prepared =>
                loaded.execute(prepared, context.withMemory(preparedMemory)).map(_ => None)
              )
          }
        )
      }
    }
    accepted.foreach(_ => startExecutionWorker())
    accepted
  }

  def submitGraphics(submission: GraphicsSubmission, device: Int): Either[ExecutionFailure, CompletionId] = {
    val accepted = stateLock.withLock {
      for {
        current    <- open
        backend    <- graphicsBackend
        references <- backend.validate(submission, id => current.allocation(id).map(_.size))
          .left.map(message => ExecutionFailure.InvalidRequest(s"invalid graphics submission: $message"))
      } yield enqueue(current, None, references, device)(backend.execute(submission, _).map(Some(_)))
    }
    accepted.foreach(_ => startExecutionWorker())
    accepted
  }

  def readGraphicsStatistics(id: CompletionId): Either[ExecutionFailure, GraphicsStatistics] = stateLock.withLock {
    completionRecord(id).flatMap { record =>
      if (record.status != CompletionStatus.Succeeded)
        Left(ExecutionFailure.InvalidRequest("graphics completion has not succeeded"))
      else record.graphicsStatistics.toRight(ExecutionFailure.InvalidRequest("completion is not a graphics submission"))
    }
  }

  private class ExecutionWorker extends WorkerPool.Task {
    override def run(): Unit                    = runPendingCompletions()
    override def reject(error: Throwable): Unit = failPendingCompletions(
      ExecutionFailure.Failed(s"execution worker failed: ${throwables.detail(error)}")
    )
  }

  private def startExecutionWorker(): Unit = {
    val startWorker = stateLock.withLock {
      if (closed || pendingCompletions.isEmpty || executionWorkers >= parallelism) false
      else { executionWorkers += 1; true }
    }
    if (startWorker)
      try executionContext.execute(ExecutionWorker())
      catch {
        case NonFatal(error) =>
          failPendingCompletions(ExecutionFailure.Failed(s"cannot schedule execution: ${throwables.detail(error)}"))
      }
  }

  private def runPendingCompletions(): Unit = {
    def dequeueLocked(): Option[Completion] = {
      val value = pendingCompletions.dequeueFirst(_ => true)
      if (value.isEmpty) executionWorkers -= 1
      value
    }
    @tailrec def loop(next: Option[Completion]): Unit =
      next match {
        case None             => ()
        case Some(completion) =>
          val id     = completion.id
          val result =
            try
              programLifecycleLock.readLock().withLock {
                val executed = completion.execute(
                  TaskContext(
                    CompletionMemory(Storage, host, completion),
                    completion.control,
                    handleEvent(id, _),
                    programs,
                    schedule,
                    layout
                  )
                ).flatMap(done => checks.verdict(completion.control.races, completion.control.strict).map(_ => done))
                host.retire(completion)
                executed.left.map(failure(_))
              }
            catch {
              case error: OutOfMemoryError =>
                Left(ExecutionFailure.OutOfResources(s"server heap exhausted: ${throwables.detail(error)}"))
              case NonFatal(error) =>
                Left(ExecutionFailure.Failed(s"program executor failed: ${throwables.detail(error)}"))
              case error: Throwable =>
                stateLock.withLock {
                  state.get().completions.get(id).foreach(_.finish(
                    CompletionStatus.Failed(
                      ExecutionFailure.Failed(s"program executor failed: ${throwables.detail(error)}")
                    )
                  ))
                  stateChanged.signalAll()
                }
                throw error
            }
          val following = stateLock.withLock {
            state.get().completions.get(id).foreach { record =>
              result.fold(
                error => record.finish(CompletionStatus.Failed(error)),
                statistics => record.finish(CompletionStatus.Succeeded, statistics)
              )
              stateChanged.signalAll()
            }
            dequeueLocked()
          }
          loop(following)
      }
    try loop(stateLock.withLock(dequeueLocked()))
    catch {
      case error: Throwable =>
        try failPendingCompletions(ExecutionFailure.Failed(s"execution worker failed: ${throwables.detail(error)}"))
        catch { case cleanup: Throwable if cleanup ne error => error.addSuppressed(cleanup) }
        throw error
    }
    cleanupClosedSession()
  }

  private def failPendingCompletions(error: ExecutionFailure): Unit = {
    stateLock.withLock {
      pendingCompletions.foreach(_.finish(CompletionStatus.Failed(error)))
      pendingCompletions.clear()
      executionWorkers -= 1
      stateChanged.signalAll()
    }
    cleanupClosedSession()
  }

  override def close(): Unit = {
    stateLock.withLock {
      if (!closed) {
        closed = true
        state.get().completions.values.foreach(_.control.cancel())
        pendingCompletions.foreach(_.finish(
          CompletionStatus.Failed(ExecutionFailure.Failed("execution session closed before dispatch"))
        ))
        pendingCompletions.clear()
        stateChanged.signalAll()
      }
    }
    cleanupClosedSession()
  }

  private def cleanupClosedSession(): Unit = {
    val programs = stateLock.withLock {
      val current = state.get()
      if (
        !closed || executionWorkers != 0 ||
        current.programs.values.exists(entry => entry.isBinding || entry.isUnloading)
      )
        None
      else {
        state.set(current.withoutAllocations.withoutPrograms)
        current.addresses.allocations.foreach(retire)
        current.completions.values.foreach(_.releaseHostMemory())
        Some(current.programs.values.map(_.loaded).toVector)
      }
    }
    programs.foreach(loaded => programLifecycleLock.writeLock().withLock(loaded.foreach(_.close())))
  }

  def completion(id: CompletionId): Either[ExecutionFailure, CompletionStatus] =
    stateLock.withLock(completionRecord(id).map(_.status))

  private def completionRecord(id: CompletionId): Either[ExecutionFailure, Completion] =
    state.get().completions.get(id).toRight(ExecutionFailure.NotFound(s"completion $id does not exist"))

  private def succeededCompletion[A](id: CompletionId)(value: Completion => A): Either[ExecutionFailure, A] =
    stateLock.withLock {
      completionRecord(id).flatMap { record =>
        record.status match {
          case CompletionStatus.Pending => Left(ExecutionFailure.InvalidRequest(s"completion $id is still pending"))
          case CompletionStatus.Failed(error) => Left(error)
          case CompletionStatus.Succeeded     => Right(value(record))
        }
      }
    }

  def enableHostMemory(): Either[ExecutionFailure, Unit] = stateLock.withLock(open.map(_ => host.enable()))

  def pollHostMemory(id: CompletionId): Either[ExecutionFailure, HostMemoryBatch] = host.poll(id)

  def supplyHostMemory(id: CompletionId, ranges: Vec[HostMemoryBytes]): Either[ExecutionFailure, Unit] =
    host.supply(id, ranges)

  def supplyHostSync(id: CompletionId, ticket: Long, observed: Long): Either[ExecutionFailure, Unit] =
    host.supplySync(id, ticket, observed)

  def awaitCompletion(id: CompletionId): Either[ExecutionFailure, Unit] = stateLock.withLock {
    try {
      @tailrec def await(result: Either[ExecutionFailure, CompletionStatus]): Either[ExecutionFailure, Unit] =
        if (result.contains(CompletionStatus.Pending) && !closed) { stateChanged.await(); await(completion(id)) }
        else
          result.flatMap {
            case CompletionStatus.Succeeded     => Right(())
            case CompletionStatus.Failed(error) => Left(error)
            case CompletionStatus.Pending => Left(ExecutionFailure.Failed("execution session closed before completion"))
          }
      await(completion(id))
    } catch {
      case _: InterruptedException =>
        Thread.currentThread().interrupt()
        Left(ExecutionFailure.Failed("completion wait was interrupted"))
    }
  }

  def completionDirtyRanges(
      id: CompletionId,
      offset: Int >= 0,
      limit: Int > 0
  ): Either[ExecutionFailure, Vec[DirtyRange]] =
    succeededCompletion(id)(_.dirtyRanges(offset, limit))

  def completionPointerRelocations(
      id: CompletionId,
      offset: Int >= 0,
      limit: Int > 0
  ): Either[ExecutionFailure, Vec[KernelTask.PointerRelocation]] =
    succeededCompletion(id)(_.pointerRelocations(offset, limit))

  def completionPrints(
      id: CompletionId,
      stream: Event.PrintStream = Event.PrintStream.Stdout
  ): Either[ExecutionFailure, String] =
    succeededCompletion(id)(_.prints).map(_.filter(_.stream == stream)).flatMap { prints =>
      prints.foldLeft[Either[ExecutionFailure, mutable.StringBuilder]](Right(mutable.StringBuilder())) {
        (accumulated, event) =>
          accumulated.flatMap(builder =>
            PrintRenderer.render(event, maxOutputChars = 1024 * 1024).left.map(message =>
              ExecutionFailure.Failed(s"printf rendering failed: $message")
            )
              .map(builder.append)
          )
      }.map(_.result())
    }

  def releaseCompletion(id: CompletionId): Either[ExecutionFailure, Unit] = stateLock.withLock {
    completionRecord(id).flatMap { record =>
      if (record.isPending) Left(ExecutionFailure.InvalidRequest(s"completion $id is still pending"))
      else {
        val current = state.get()
        state.set(current.copy(completions = current.completions.removed(id)))
        record.releaseHostMemory()
        Right(())
      }
    }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  private inline def accessAllocation[A](id: AllocationId, offset: Long >= 0, size: Long)(
      inline access: StoredAllocation => Either[ExecutionFailure, A]
  ): Either[ExecutionFailure, A] =
    if (closed) Left(Closed)
    else {
      val entry = state.get().addresses.entry(id)
      if (entry == null) Left(notRegistered(id))
      else if (!ByteRange.contains(entry.size, offset, size))
        Left(outOfRange(id, offset, size, entry.size))
      else access(entry.allocation)
    }

  def read(range: AllocationRange): Either[ExecutionFailure, Vec[Byte]] =
    accessAllocation(range.allocation, range.offset, range.size.toLong)(allocation =>
      allocation.storage.read(range.offset, range.size.toLong)(live =>
        if (!live) Left(notRegistered(range.allocation))
        else {
          val bytes = Array.ofDim[Byte](range.size)
          allocation.storage.copyTo(range.offset, bytes, 0, range.size)
          Right(Vec.unsafeWrapArray(bytes))
        }
      )
    )

  def readValue(scalar: AllocationScalar): Either[ExecutionFailure, Long] =
    accessAllocation(scalar.allocation, scalar.offset, scalar.size.toLong)(allocation =>
      allocation.storage.read(scalar.offset, scalar.size.toLong)(live =>
        if (!live) Left(notRegistered(scalar.allocation))
        else Right(allocation.storage.decode(scalar.offset, scalar.size.widen[Int in 0 ~ 8]))
      )
    )

  def write(id: AllocationId, offset: Long >= 0, bytes: Vec[Byte]): Either[ExecutionFailure, Unit] =
    accessAllocation(id, offset, bytes.length.toLong)(allocation =>
      allocation.storage.write(offset, bytes.length)(live =>
        if (!live) Left(notRegistered(id))
        else Right(allocation.storage.copyFrom(offset, bytes))
      )
    )

  /** Packed size and allocation span of a rectangle of `sliceCount` slices of `rowCount` rows of `rowBytes` bytes. */
  private def rectangleLayout(
      rowBytes: Int > 0,
      rowCount: Int > 0,
      sliceCount: Int > 0,
      rowPitch: Int > 0,
      slicePitch: Int > 0
  ): Either[ExecutionFailure, (Int, Long)] = {
    val packedSlice = rowBytes.toLong * rowCount
    if (rowCount > 1 && rowPitch < rowBytes)
      Left(ExecutionFailure.InvalidRequest(s"rectangle row pitch $rowPitch is below the row size $rowBytes"))
    else if (sliceCount > 1 && slicePitch.toLong < (rowCount - 1).toLong * rowPitch + rowBytes)
      Left(ExecutionFailure.InvalidRequest(s"rectangle slice pitch $slicePitch is below the slice extent"))
    else if (packedSlice > MaximumPayload || packedSlice * sliceCount > MaximumPayload)
      Left(ExecutionFailure.InvalidRequest(s"rectangle of ${packedSlice * sliceCount} bytes exceeds the payload limit"))
    else
      Right(
        (
          (packedSlice * sliceCount).toInt,
          (sliceCount - 1).toLong * slicePitch + (rowCount - 1).toLong * rowPitch + rowBytes
        )
      )
  }

  private inline def eachRectangleRow(rowBytes: Int, rowCount: Int, sliceCount: Int, rowPitch: Int, slicePitch: Int)(
      inline visit: (Long, Int) => Unit
  ): Unit =
    for {
      slice <- 0 until sliceCount
      row   <- 0 until rowCount
    } visit(slice.toLong * slicePitch + row.toLong * rowPitch, (slice * rowCount + row) * rowBytes)

  def readRectangle(id: AllocationId, rectangle: Rectangle): Either[ExecutionFailure, Vec[Byte]] = {
    import rectangle.*
    rectangleLayout(rowBytes, rowCount, sliceCount, rowPitch, slicePitch).flatMap(layout =>
      accessAllocation(id, offset, layout._2)(allocation =>
        allocation.storage.read(offset, layout._2)(live =>
          if (!live) Left(notRegistered(id))
          else {
            val packed = Array.ofDim[Byte](layout._1)
            eachRectangleRow(rowBytes, rowCount, sliceCount, rowPitch, slicePitch)((from, to) =>
              allocation.storage.copyTo(offset.raw + from, packed, to, rowBytes)
            )
            Right(Vec.unsafeWrapArray(packed))
          }
        )
      )
    )
  }

  def writeRectangle(id: AllocationId, rectangle: Rectangle, bytes: Vec[Byte]): Either[ExecutionFailure, Unit] = {
    import rectangle.*
    rectangleLayout(rowBytes, rowCount, sliceCount, rowPitch, slicePitch).flatMap(layout =>
      if (bytes.length != layout._1)
        Left(ExecutionFailure.InvalidRequest(s"rectangle needs ${layout._1} bytes, got ${bytes.length}"))
      else
        accessAllocation(id, offset, layout._2)(allocation =>
          allocation.storage.write(offset, layout._2)(live =>
            if (!live) Left(notRegistered(id))
            else {
              val packed = bytes.toArray
              eachRectangleRow(rowBytes, rowCount, sliceCount, rowPitch, slicePitch)((to, from) =>
                allocation.storage.copyFrom(offset.raw + to, packed, from, rowBytes)
              )
              Right(())
            }
          )
        )
    )
  }

  def writeValue(scalar: AllocationScalar, value: Long): Either[ExecutionFailure, Unit] =
    accessAllocation(scalar.allocation, scalar.offset, scalar.size.toLong)(allocation =>
      allocation.storage.write(scalar.offset, scalar.size.toLong)(live =>
        if (!live) Left(notRegistered(scalar.allocation))
        else Right(allocation.storage.encode(scalar.offset, value, scalar.size.widen[Int in 0 ~ 8]))
      )
    )

  def atomicModifyValue(scalar: AllocationScalar)(update: Long => Long): Either[ExecutionFailure, Long] =
    accessAllocation(scalar.allocation, scalar.offset, scalar.size.toLong)(allocation =>
      allocation.storage.write(scalar.offset, scalar.size.toLong) { live =>
        if (!live) Left(notRegistered(scalar.allocation))
        else {
          val width    = scalar.size.widen[Int in 0 ~ 8]
          val previous = allocation.storage.decode(scalar.offset, width)
          allocation.storage.encode(scalar.offset, update(previous), width)
          Right(previous)
        }
      }
    )

  private def program(id: ProgramId): Either[ExecutionFailure, Backend.Program] =
    stateLock.withLock(state.get().loaded(id).map(_.loaded))

  private def backendFor(encoding: ProgramEncoding): Either[ExecutionFailure, Backend] =
    registry.backend(encoding.format).left.map(_ =>
      ExecutionFailure.Unsupported(s"unknown program encoding: $encoding")
    )

  private val programs: ProgramDirectory = new ProgramDirectory {
    override def program(id: ProgramId): Option[Backend.Program] =
      stateLock.withLock(state.get().programs.get(id).collect { case p if !p.isUnloading => p.loaded })
    override def programAt(window: ProgramWindow): Option[Backend.Program] =
      stateLock.withLock {
        state.get().programWindows.get(window).flatMap(id => state.get().programs.get(id)).collect {
          case p if !p.isUnloading => p.loaded
        }
      }
  }

  private def handleEvent(completion: CompletionId, event: Event): Either[Fault, Unit] = event match {
    case event: Event.Print =>
      stateLock.withLock {
        completionRecord(completion).flatMap(_.record(event))
      }.left.map(error => Fault.EventHandling(s"print capture failed: ${error.message}"))
    case Event.PointerRelocation(source, sourceOffset, target, targetOffset) =>
      stateLock.withLock {
        state.get().completions.get(completion).foreach(_.record(
          KernelTask.PointerRelocation(KernelTask.RelocationSource.Memory(source), sourceOffset, target, targetOffset)
        ))
      }
      Right(())
  }
}
