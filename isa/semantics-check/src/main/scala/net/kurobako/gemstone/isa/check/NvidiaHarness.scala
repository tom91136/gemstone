package net.kurobako.gemstone.isa.check

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.collection.Vec.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.nvidia.*
import net.kurobako.gemstone.isa.sass.*
import net.kurobako.gemstone.semantics.*
import net.kurobako.gemstone.semantics.prelude.*
import net.kurobako.gemstone.semantics.render.*
import net.kurobako.gemstone.vm.*

// run takes lanes and memory while execute takes settings and results; the eight callers across five harnesses pass different subsets of that state
@SuppressWarnings(Array("bonsai:data-clump"))
object NvidiaHarness {
  private val Kernel: NonEmpty[String] = "reference".unsafe[NonEmpty[String]]

  /** The byte at `offset` of the constant bank of the run `seed` selects. */
  def constant(seed: Long, offset: Long): Byte = SeededMemory.byte(seed, offset)

  /** The byte at `offset` of constant bank `bank`: the bank the lane binds holds [[constant]]'s bytes, and every other
    * bank bytes of its own.
    */
  def constant(seed: Long, bank: Long, offset: Long): Byte =
    constant(seed, ((bank - InstructionSemantics.ConstantBank) << 32) + offset)

  /** Whether `size` bytes from `address` reach the constant bank where the lane binds it. */
  def bound(address: Long, size: Int): Boolean = {
    val offset = address - InstructionSemantics.ConstantBase
    offset > -size && offset < InstructionSemantics.ConstantBytes
  }

  /** The most bytes of shared memory a workgroup may allocate: the opt-in limit of the largest target. */
  inline val SharedBytes = 0x38c00

  /** The byte global memory holds at `address` until it is written, so every address is mapped. */
  def global(seed: Long, address: Long): Byte = SeededMemory.byte(~seed, address)

  /** `instructions` as the only routine of a kernel of one block of `lanes` threads, and what `read` takes of the
    * cohort at the end of the routine, the one instruction with a source, or why the run did not reach it.
    */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  def run[A](
      instructions: Vec[VMIR.PredicatedInstruction],
      registerCount: Int >= 0,
      predicateCount: Int >= 0,
      lanes: Int > 0,
      memory: AddressSpace,
      window: VMIR.LocalWindow = VMIR.LocalWindow(VMAddressSpace.LocalWindowBase, 0L)
  )(read: CohortView => A): Either[String, A] = {
    val routine = VMIR.Routine(
      Kernel,
      VMIR.ExecutableProgram(
        instructions,
        Vec.tabulate(instructions.size)(pc => if (pc == instructions.size - 1) 0L else VMIR.ExecutableProgram.NoSource)
      ),
      registerCount,
      predicateCount
    )
    var captured = Option.empty[A]
    // the observer sees the cohort NVIDIA execution exposes as the open architectural state of the launch
    val observer: LaunchObserver = (at, state) =>
      (at.instruction, state) match {
        case (Some(_), view: CohortView) =>
          captured = Some(read(view))
          Right(())
        case _ => Right(())
      }
    LaunchGeometry.forLaunch(LaunchGeometry.Dimensions(lanes, 1, 1), LaunchGeometry.Dimensions.One).left.map(_.raw)
      .flatMap(geometry =>
        VMInterpreter.execute(
          VMIR.Kernel(VMIR.Entry(routine, Vec.empty), Kernel, localWindow = window, localBounded = false),
          geometry,
          Map.empty,
          memory,
          TaskControl(observer = Some(observer))
        ).left.map(_.message.raw).flatMap(_ => captured.toRight("the run did not reach its end"))
      )
  }

  /** `instructions` for the lane `lane` alone, which `selector` marks by comparing `identity` with the lane. */
  def only(
      selector: VMIR.Predicate,
      identity: VMIR.Value,
      lane: Int,
      instructions: Vec[VMIR.Instruction]
  ): Vec[VMIR.PredicatedInstruction] =
    VMIR.PredicatedInstruction(
      VMIR.Instruction.SetPredicate(
        selector,
        VMIR.Comparison.Equal,
        VMIR.NumericFormat.Unsigned(32),
        identity,
        VMIR.Value.Immediate(lane.toLong)
      ),
      None
    ) +: instructions.map(instruction =>
      VMIR.PredicatedInstruction(instruction, Some(VMIR.ExecutionPredicate(selector, negated = false)))
    )

  /** The register writes of `settings`, each lane's in turn. */
  def laneSetup(
      selector: VMIR.Predicate,
      identity: VMIR.Value,
      lanes: Int,
      settings: Map[(Int, VMIR.Register), Long]
  ): Vec[VMIR.PredicatedInstruction] = Vec.tabulate(lanes) { lane =>
    val writes = settings.toVec.collect { case ((owner, slot), bits) if owner == lane => (slot, bits) }
    if (writes.isEmpty) Vec.empty[VMIR.PredicatedInstruction]
    else only(
      selector,
      identity,
      lane,
      writes.map((slot, bits) => VMIR.Instruction.Move(slot, VMIR.Value.Immediate(bits), 64))
    )
  }.flatten
}

/** One lane alone in its warp, block and grid, as the reference launches it, the constant bank it reads, whose bytes
  * follow the seed, and global memory holding [[NvidiaHarness.global]] until written, but where the constant bank is
  * bound. Shared memory is zero until written and exists below its allocation, by offset into the window. Local memory
  * is zero until written and every address of it is mapped. Warp collectives see only the lane itself.
  */
class NvidiaHarness(val seed: Long, val localBase: Long = VMAddressSpace.LocalWindowBase) {

  val globalBytes: SeededMemory = SeededMemory(NvidiaHarness.global(seed, _))
  val sharedBytes: SeededMemory = SeededMemory(_ => 0, NvidiaHarness.SharedBytes)
  val localBytes: SeededMemory  = SeededMemory(_ => 0)

  /** The constant banks, a byte of a bank at the bank above its offset, holding [[NvidiaHarness.constant]]'s. */
  val bankBytes: SeededMemory =
    SeededMemory(address => NvidiaHarness.constant(seed, address >>> 32, address & 0xffffffffL))

  /** The shared or local memory generic `address` reaches as the VM routes it, and the address there; none for one of
    * global memory.
    */
  def windowed(address: Long): Option[(memory: SeededMemory, address: Long)] =
    if (VMAddressSpace.isShared(address) && VMAddressSpace.clusterRank(address) <= 0)
      Some((sharedBytes, VMAddressSpace.sharedAddress(address) - VMAddressSpace.SharedBase))
    else Option.when(VMAddressSpace.isLocal(address, localBase))((localBytes, address))

  /** The `size` bytes of constant bank `bank` at `offset`, little-endian. */
  def bankWord(bank: Long, offset: Long, size: Int): Long = bankBytes.peek((bank << 32) + offset, size)

  /** `raw` as the prelude type `T`. */
  @SuppressWarnings(Array("scalafix:DisableSyntax.asInstanceOf"))
  private def value[T](raw: Long)(using typing: Type.Reified[T]): T =
    if (typing.tpe == Type.Bool) (raw != 0L).asInstanceOf[T] else raw.asInstanceOf[T]

  private class Lane extends Warp {
    def laneId(): UInt[32]                                = UInt[32](0)
    def warpId(): UInt[32]                                = UInt[32](0)
    def lanes(): UInt[32]                                 = UInt[32](1)
    def activeMask(): UInt[32]                            = UInt[32](1)
    def liveMask(): UInt[32]                              = UInt[32](1)
    def laneMaskEqual(): UInt[32]                         = UInt[32](1)
    def laneMaskLess(): UInt[32]                          = UInt[32](0)
    def laneMaskLessEqual(): UInt[32]                     = UInt[32](1)
    def laneMaskGreater(): UInt[32]                       = UInt[32](0xfffffffeL)
    def laneMaskGreaterEqual(): UInt[32]                  = UInt[32](0xffffffffL)
    def members(mask: UInt[32]): UInt[32]                 = mask & 1L
    def participants(mask: UInt[32]): UInt[32]            = alone(mask & 1L, mask)
    def ballot(predicate: Bool, mask: UInt[32]): UInt[32] = if (predicate) mask & 1L else UInt[32](0)

    def shuffle[T](value: T, lane: UInt[32]): T =
      if (lane == UInt[32](0)) value else throw IllegalArgumentException(s"lane ${lane.raw} is not in the warp")

    def leader[T](value: T): T = value

    def matchAny[T](value: T, members: UInt[32]): UInt[32] = alone(members & 1L, members)
    def matchAll[T](value: T, members: UInt[32]): UInt[32] = alone(members & 1L, members)

    private def alone[T](value: T, members: UInt[32]): T =
      if ((members & 1L) != UInt[32](0)) value else throw IllegalArgumentException("the lane does not participate")

    def reduceAdd[T](value: T, members: UInt[32])(using Type.Reified[T]): T     = alone(value, members)
    def reduceAnd[T](value: T, members: UInt[32])(using Type.Reified[T]): T     = alone(value, members)
    def reduceOr[T](value: T, members: UInt[32])(using Type.Reified[T]): T      = alone(value, members)
    def reduceXor[T](value: T, members: UInt[32])(using Type.Reified[T]): T     = alone(value, members)
    def reduceMinimum[T](value: T, members: UInt[32])(using Type.Reified[T]): T = alone(value, members)
    def reduceMaximum[T](value: T, members: UInt[32])(using Type.Reified[T]): T = alone(value, members)

    def reduceMinimumNumber[T](value: T, members: UInt[32])(using Type.Reified[T]): T = alone(value, members)
    def reduceMaximumNumber[T](value: T, members: UInt[32])(using Type.Reified[T]): T = alone(value, members)
  }

  private class Single extends Launch {
    def threadIdX(): UInt[32]          = UInt[32](0)
    def threadIdY(): UInt[32]          = UInt[32](0)
    def threadIdZ(): UInt[32]          = UInt[32](0)
    def blockIdX(): UInt[32]           = UInt[32](0)
    def blockIdY(): UInt[32]           = UInt[32](0)
    def blockIdZ(): UInt[32]           = UInt[32](0)
    def blockDimX(): UInt[32]          = UInt[32](1)
    def blockDimY(): UInt[32]          = UInt[32](1)
    def blockDimZ(): UInt[32]          = UInt[32](1)
    def gridDimX(): UInt[32]           = UInt[32](1)
    def gridDimY(): UInt[32]           = UInt[32](1)
    def gridDimZ(): UInt[32]           = UInt[32](1)
    def dynamicSharedBytes(): UInt[32] = UInt[32](0)
    def multiprocessorId(): UInt[32]   = UInt[32](0)
    def clusterCtaRank(): UInt[32]     = UInt[32](0)
    def clusterCtaCount(): UInt[32]    = UInt[32](1)
    def clusterCtaIdX(): UInt[32]      = UInt[32](0)
    def clusterCtaIdY(): UInt[32]      = UInt[32](0)
    def clusterCtaIdZ(): UInt[32]      = UInt[32](0)
    def clusterShapeX(): UInt[32]      = UInt[32](1)
    def clusterShapeY(): UInt[32]      = UInt[32](1)
    def clusterShapeZ(): UInt[32]      = UInt[32](1)
    def clusterIdX(): UInt[32]         = UInt[32](0)
    def clusterIdY(): UInt[32]         = UInt[32](0)
    def clusterIdZ(): UInt[32]         = UInt[32](0)
    def clusterCountX(): UInt[32]      = UInt[32](1)
    def clusterCountY(): UInt[32]      = UInt[32](1)
    def clusterCountZ(): UInt[32]      = UInt[32](1)
    def explicitCluster(): UInt[32]    = UInt[32](0)

    def cancelledCta(value: UInt[64], high: UInt[64]): UInt[64] =
      if ((high & 1L) != UInt[64](0)) value else throw IllegalArgumentException("the cancellation failed")

    // Counters are never staged into a checked definition.
    def clock(): UInt[64]         = throw UnsupportedOperationException("clock")
    def globalTimer(): UInt[64]   = throw UnsupportedOperationException("globalTimer")
    def gridWorkspace(): UInt[64] = UInt[64](0)
  }

  private class Bank extends Constants {
    def load[T](bank: UInt[32], offset: UInt[32])(using typing: Type.Reified[T]): T = {
      if (bank.raw != InstructionSemantics.ConstantBank.toLong)
        throw IllegalArgumentException(s"bank ${bank.raw} is not bound")
      val bytes = typing.tpe.bits / 8
      if (offset.raw + bytes > InstructionSemantics.ConstantBytes) throw IllegalArgumentException("past the bank")
      value(bankWord(bank.raw, offset.raw, bytes))
    }
  }

  /** Global, shared and local memory by address, and generic addresses routed to them; the other spaces are never
    * staged into a checked definition.
    */
  private class Global extends Memory {
    private def unstaged(what: String): Nothing = throw UnsupportedOperationException(what)

    private def bytes[T](using typing: Type.Reified[T]): Int = typing.tpe.bits / 8

    // execution faults an access that is not aligned to its width
    private def aligned[T](address: UInt[64])(using Type.Reified[T]): Long = {
      if ((address.raw & (bytes[T] - 1)) != 0L) throw IllegalArgumentException("misaligned")
      address.raw
    }

    // a load that reaches the bound constant bank reads its bytes, as execution does
    def loadGlobal[T](address: UInt[64])(using Type.Reified[T]): T =
      if (NvidiaHarness.bound(aligned(address), bytes[T])) {
        val offset = address.raw - InstructionSemantics.ConstantBase
        if (offset < 0L || offset + bytes[T] > InstructionSemantics.ConstantBytes)
          throw IllegalArgumentException("past the bank")
        value(bankWord(InstructionSemantics.ConstantBank.toLong, offset, bytes[T]))
      } else value(globalBytes.load(address.raw, bytes[T]))

    private def bits[T](stored: T): Long = stored match {
      case flag: Boolean => if (flag) 1L else 0L
      case raw: Long     => raw
    }

    def storeGlobal[T](address: UInt[64], stored: T)(using Type.Reified[T]): Unit = {
      if (NvidiaHarness.bound(aligned(address), bytes[T]))
        throw IllegalArgumentException("the constant bank is read-only")
      globalBytes.store(address.raw, bits(stored), bytes[T])
    }

    def loadShared[T](address: UInt[64])(using Type.Reified[T]): T =
      value(sharedBytes.load(aligned(address) - VMAddressSpace.SharedBase, bytes[T]))

    def storeShared[T](address: UInt[64], stored: T)(using Type.Reified[T]): Unit =
      sharedBytes.store(aligned(address) - VMAddressSpace.SharedBase, bits(stored), bytes[T])

    def loadLocal[T](address: UInt[64])(using Type.Reified[T]): T =
      value(localBytes.load(aligned(address), bytes[T]))

    def storeLocal[T](address: UInt[64], stored: T)(using Type.Reified[T]): Unit =
      localBytes.store(aligned(address), bits(stored), bytes[T])

    def alignLoadGlobal(address: UInt[64], bytes: UInt[64]): Unit  = wide(address, bytes)
    def alignStoreGlobal(address: UInt[64], bytes: UInt[64]): Unit = wide(address, bytes)
    def alignLoadShared(address: UInt[64], bytes: UInt[64]): Unit  = wide(address, bytes)
    def alignStoreShared(address: UInt[64], bytes: UInt[64]): Unit = wide(address, bytes)
    def alignLoadLocal(address: UInt[64], bytes: UInt[64]): Unit   = wide(address, bytes)
    def alignStoreLocal(address: UInt[64], bytes: UInt[64]): Unit  = wide(address, bytes)

    private def wide(address: UInt[64], bytes: UInt[64]): Unit =
      if ((address.raw & ((bytes.raw & -bytes.raw) - 1)) != 0L) throw IllegalArgumentException("misaligned")

    def load[T](address: UInt[64])(using Type.Reified[T]): T =
      windowed(aligned(address)).fold(loadGlobal(address))(at => value(at.memory.load(at.address, bytes[T])))

    def alignLoad(address: UInt[64], bytes: UInt[64]): Unit                 = wide(address, bytes)
    def store[T](address: UInt[64], stored: T)(using Type.Reified[T]): Unit =
      windowed(aligned(address)).fold(storeGlobal(address, stored))(at =>
        at.memory.store(at.address, bits(stored), bytes[T])
      )

    def alignStore(address: UInt[64], bytes: UInt[64]): Unit = wide(address, bytes)

    def localBase(): UInt[64]    = unstaged("localBase")
    def frameBase(): UInt[64]    = unstaged("frameBase")
    def sharedWindow(): UInt[64] = unstaged("sharedWindow")

    def reduceGlobal(
        address: UInt[64],
        data: Array[Byte],
        operator: TensorMap.Reduction,
        element: TensorMap.Element
    ): Unit = unstaged("reduceGlobal")

    def storeGlobalMasked(destination: UInt[64], source: UInt[64], bytes: UInt[64], mask: UInt[64]): Unit =
      unstaged("storeGlobalMasked")

    def textureRead(shape: String, handle: UInt[64], coordinates: UInt[64]*): Array[Byte] = unstaged("textureRead")
    def textureWord(data: Array[Byte], index: UInt[64], bytes: UInt[64]): UInt[64]        = unstaged("textureWord")
    def surfaceStore(shape: String, handle: UInt[64], arguments: UInt[64]*): Unit         = unstaged("surfaceStore")
    def surfaceReduce(shape: String, handle: UInt[64], arguments: UInt[64]*): Unit        = unstaged("surfaceReduce")
    def fence(): Unit                                                                     = unstaged("fence")

    def replaceTensorMap(map: Array[Byte], field: TensorMap.Field, index: Int, value: UInt[64]): Array[Byte] =
      unstaged("replaceTensorMap")

    def loadParameter[T](parameter: Int, offset: UInt[64])(using Type.Reified[T]): T = unstaged("loadParameter")
    def storeParameter[T](parameter: Int, offset: UInt[64], value: T)(using Type.Reified[T]): Unit =
      unstaged("storeParameter")
  }

  given Warp      = Lane()
  given Launch    = Single()
  given Constants = Bank()
  given Memory    = Global()
}
