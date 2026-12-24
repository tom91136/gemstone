package net.kurobako.gemstone.isa.check

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.collection.Vec.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.nvidia.*
import net.kurobako.gemstone.semantics.render.Type

private[check] object SASSLaunchMemory {
  import VMIR.*

  private type Touch = (address: Value, bytes: Int, loads: Boolean, space: MemoryAccess)

  /** The address, bytes, direction and space of the shared, local or generic access `instruction` makes, if it makes
    * one.
    */
  def touched(instruction: Instruction): Option[Touch] = (instruction match {
    case Instruction.Load(_, address, width, _, space)                  => Some((address, width.raw / 8, true, space))
    case Instruction.LoadVector(destinations, address, width, _, space) =>
      Some((address, destinations.size * width.raw / 8, true, space))
    case Instruction.Store(address, _, width, space)             => Some((address, width.raw / 8, false, space))
    case Instruction.StoreVector(address, sources, width, space) =>
      Some((address, sources.size * width.raw / 8, false, space))
    case Instruction.Atomic(_, address, _, width, MemorySpace.Generic, _) =>
      Some((address, width.raw / 8, false, MemoryAccess.Generic(false)))
    case Instruction.AtomicCompareExchange(_, address, _, _, width, MemorySpace.Generic) =>
      Some((address, width.raw / 8, false, MemoryAccess.Generic(false)))
    case _ => None
  }).filter(touch =>
    touch._4 match {
      case MemoryAccess.Shared | MemoryAccess.Local | MemoryAccess.Generic(_) => true
      case _                                                                  => false
    }
  )
}

/** The shared and local memory a lowered SASS instruction reads and writes, which the VM holds itself and so starts
  * empty and does not give back. Before a run it takes the bytes `harness` holds of each, `steps` record the address of
  * each such access and whether it executed, and after it each store's bytes are read back, as a launch's registers
  * are. [[settle]] then loads and stores them in `harness` as the definition does, those of a generic address where it
  * reaches a window.
  */
private[check] final class SASSLaunchMemory(
    steps: Vec[VMIR.PredicatedInstruction],
    registerCount: Int >= 0,
    predicateCount: Int >= 0,
    harness: NvidiaHarness
) {
  import VMIR.*

  /** The ranges of generic addresses that hold every window: the addresses below 4 GiB, where the local, shared and
    * cluster windows are, and the CTA's own window of SWIN.
    */
  private val windows: Vec[(base: Long, size: Long)] = Vec(
    (1L, VMAddressSpace.LocalLimit - 1L),
    (VMAddressSpace.SharedWindowBase, 1L << VMAddressSpace.ClusterRankShift)
  )

  /** The registers of an access: its address, whether it executed, then for a store how far past the base of each range
    * of [[windows]] a generic address lies, and one for each of its bytes.
    */
  private case class Access(address: Int, bytes: Int, loads: Boolean, space: MemoryAccess) {
    val routed: Boolean       = !loads && PartialFunction.cond(space) { case MemoryAccess.Generic(_) => true }
    def executed: Int         = address + 1
    val tests: Int            = if (routed) windows.size else 0
    def past(range: Int): Int = address + 2 + range
    def first: Int            = address + 2 + tests
    def end: Int              = first + (if (loads) 0 else bytes)
  }

  private val slot: Int => Register = index => Register(index.unsafe[Int >= 0])

  private def register(index: Int): Value = Value.Register(slot(index))

  private val accesses: Vec[Access] =
    steps.flatMap(step => SASSLaunchMemory.touched(step.instruction)).foldLeft(Vec.empty[Access])((found, touch) =>
      found :+ Access(found.lastOption.fold(registerCount.raw)(_.end), touch.bytes, touch.loads, touch.space)
    )

  /** The bytes of `space` and the address its offset 0 has on the VM. */
  private def held(space: MemoryAccess): (memory: SeededMemory, base: Long) = space match {
    case MemoryAccess.Shared => (harness.sharedBytes, VMAddressSpace.SharedBase)
    case _                   => (harness.localBytes, 0L)
  }

  /** The bytes an access of `space` at `address` reaches and the address there, none for global memory. */
  private def reached(space: MemoryAccess, address: Long): Option[(memory: SeededMemory, address: Long)] = space match {
    case MemoryAccess.Generic(_) => harness.windowed(address)
    case _                       =>
      val (memory, base) = held(space)
      Some((memory, address - base))
  }

  /** The registers the instrumented steps use beyond the lowering's. */
  val registers: Int = accesses.lastOption.fold(0)(_.end - registerCount.raw)

  /** The predicates they use beyond the lowering's `predicateCount`, one for each test of [[windows]] a store takes. */
  val predicates: Int = accesses.map(_.tests).sum

  /** The stores that put the bytes `harness` holds of shared and local memory in the VM's memory of each. */
  val preload: Vec[Instruction] = Vec(MemoryAccess.Shared, MemoryAccess.Local).flatMap { space =>
    val (memory, base) = held(space)
    memory.held.toVec.sortBy(_._1).map((address, byte) =>
      Instruction.Store(Value.Immediate(base + address), Value.Immediate(byte & 0xffL), 8, space)
    )
  }

  private val located: Vec[(step: PredicatedInstruction, access: Option[Access])] = {
    val found = accesses.iterator
    val out   = Vec.newBuilder[(step: PredicatedInstruction, access: Option[Access])]
    steps.foreach(step => out += ((step, SASSLaunchMemory.touched(step.instruction).map(_ => found.next()))))
    out.result()
  }

  /** `steps`, each access [[SASSLaunchMemory.touched]] names preceded by a record of its address and followed by a
    * record that it executed, and the reads of what each store wrote, a generic one only where it reaches a window.
    */
  val instrumented: Vec[PredicatedInstruction] = {
    val bare = (instruction: Instruction) => PredicatedInstruction(instruction, None)
    val body = located.flatMap { (step, access) =>
      access.fold(Vec(step)) { found =>
        val address = SASSLaunchMemory.touched(step.instruction).map(_.address).getOrElse(Value.Immediate(0L))
        Vec(
          bare(Instruction.Move(slot(found.address), address, 64)),
          bare(Instruction.Move(slot(found.executed), Value.Immediate(0L), 64))
        ) ++ Vec.tabulate(found.tests)(range =>
          bare(Instruction.Move(slot(found.past(range)), Value.Immediate(-1L), 64))
        ) ++ Vec(
          step,
          PredicatedInstruction(Instruction.Move(slot(found.executed), Value.Immediate(1L), 64), step.predication)
        ) ++ Vec.tabulate(found.tests)(range =>
          PredicatedInstruction(
            Instruction.IntegerBinary(
              IntegerOperation.Subtract,
              slot(found.past(range)),
              register(found.address),
              Value.Immediate(windows(range).base),
              64
            ),
            step.predication
          )
        )
      }
    }
    val tested = Iterator.from(predicateCount.raw)
    val reads  = located.flatMap((step, access) =>
      access.filterNot(_.loads).toVec.flatMap { found =>
        val destinations = Vec.tabulate(found.bytes)(index => slot(found.first + index))
        val read         =
          if (found.bytes == 1) Instruction.Load(destinations.head, register(found.address), 8, false, found.space)
          else Instruction.LoadVector(destinations, register(found.address), 8, false, found.space)
        if (!found.routed) Vec(PredicatedInstruction(read, step.predication))
        else
          Vec.tabulate(found.tests) { range =>
            val within = Predicate(tested.next().unsafe[Int >= 0])
            Vec(
              bare(Instruction.SetPredicate(
                within,
                Comparison.LessThan,
                NumericFormat.Unsigned(64),
                register(found.past(range)),
                Value.Immediate(windows(range).size)
              )),
              PredicatedInstruction(read, Some(ExecutionPredicate(within, negated = false)))
            )
          }.flatten
      }
    )
    body ++ reads
  }

  /** Where the registers of [[instrumented]] are read back from the run. */
  val outputs: Vec[(NvidiaReference.Slot, Type)] =
    Vec.tabulate(registers)(index =>
      (NvidiaReference.Slot.Registers(Vec(slot(registerCount.raw + index))), Type.unsigned(64))
    )

  /** Loads and stores in `harness` what the accesses that executed did, from the values of [[outputs]]. */
  def settle(read: Vec[Long]): Unit = accesses.foreach { access =>
    val at = access.address - registerCount.raw
    if (read(access.executed - registerCount.raw) == 1L)
      reached(access.space, read(at)).foreach { found =>
        if (access.loads) (0 until access.bytes).foreach(index => found.memory.load(found.address + index, 1))
        else
          found.memory.write(
            found.address,
            Vec.tabulate(access.bytes)(index => read(access.first - registerCount.raw + index).toByte)
          )
      }
  }
}
