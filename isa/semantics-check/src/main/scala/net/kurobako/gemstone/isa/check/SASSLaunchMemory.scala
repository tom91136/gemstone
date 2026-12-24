package net.kurobako.gemstone.isa.check

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.collection.Vec.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.nvidia.*
import net.kurobako.gemstone.semantics.render.Type

private[check] object SASSLaunchMemory {
  import VMIR.*

  private type Touch = (address: Value, bytes: Int, loads: Boolean, space: MemoryAccess)

  /** The address, bytes, direction and space of the shared or local access `instruction` makes, if it makes one. */
  def touched(instruction: Instruction): Option[Touch] = (instruction match {
    case Instruction.Load(_, address, width, _, space)                  => Some((address, width.raw / 8, true, space))
    case Instruction.LoadVector(destinations, address, width, _, space) =>
      Some((address, destinations.size * width.raw / 8, true, space))
    case Instruction.Store(address, _, width, space)             => Some((address, width.raw / 8, false, space))
    case Instruction.StoreVector(address, sources, width, space) =>
      Some((address, sources.size * width.raw / 8, false, space))
    case _ => None
  }).filter(touch =>
    touch._4 match {
      case MemoryAccess.Shared | MemoryAccess.Local => true
      case _                                        => false
    }
  )
}

/** The shared and local memory a lowered SASS instruction reads and writes, which the VM holds itself and so starts
  * empty and does not give back. Before a run it takes the bytes `shared` and `local` hold, `steps` record the address
  * of each such access and whether it executed, and after it each store's bytes are read back, as a launch's registers
  * are. [[settle]] then loads and stores them in `shared` and `local` as the definition does.
  */
private[check] final class SASSLaunchMemory(
    steps: Vec[VMIR.PredicatedInstruction],
    registerCount: Int >= 0,
    shared: SeededMemory,
    local: SeededMemory
) {
  import VMIR.*

  /** The registers of an access: its address, whether it executed, then one for each byte of a store. */
  private case class Access(address: Int, bytes: Int, loads: Boolean, space: MemoryAccess) {
    def executed: Int = address + 1
    def first: Int    = address + 2
    def end: Int      = first + (if (loads) 0 else bytes)
  }

  private val slot: Int => Register = index => Register(index.unsafe[Int >= 0])

  private def register(index: Int): Value = Value.Register(slot(index))

  private val accesses: Vec[Access] =
    steps.flatMap(step => SASSLaunchMemory.touched(step.instruction)).foldLeft(Vec.empty[Access])((found, touch) =>
      found :+ Access(found.lastOption.fold(registerCount.raw)(_.end), touch.bytes, touch.loads, touch.space)
    )

  /** The bytes of `space` and the address its offset 0 has on the VM. */
  private def held(space: MemoryAccess): (memory: SeededMemory, base: Long) = space match {
    case MemoryAccess.Shared => (shared, VMAddressSpace.SharedBase)
    case _                   => (local, 0L)
  }

  /** The registers the instrumented steps use beyond the lowering's. */
  val registers: Int = accesses.lastOption.fold(0)(_.end - registerCount.raw)

  /** The stores that put the bytes `shared` and `local` hold in the VM's memory of each. */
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

  /** `steps`, each shared or local access preceded by a record of its address and followed by a record that it
    * executed, and the reads of what each store wrote.
    */
  val instrumented: Vec[PredicatedInstruction] = {
    val bare = (instruction: Instruction) => PredicatedInstruction(instruction, None)
    val body = located.flatMap { (step, access) =>
      access.fold(Vec(step)) { found =>
        val address = SASSLaunchMemory.touched(step.instruction).map(_.address).getOrElse(Value.Immediate(0L))
        Vec(
          bare(Instruction.Move(slot(found.address), address, 64)),
          bare(Instruction.Move(slot(found.executed), Value.Immediate(0L), 64)),
          step,
          PredicatedInstruction(Instruction.Move(slot(found.executed), Value.Immediate(1L), 64), step.predication)
        )
      }
    }
    val reads = located.flatMap((step, access) =>
      access.filterNot(_.loads).toVec.map { found =>
        val destinations = Vec.tabulate(found.bytes)(index => slot(found.first + index))
        PredicatedInstruction(
          if (found.bytes == 1)
            Instruction.Load(destinations.head, register(found.address), 8, false, found.space)
          else Instruction.LoadVector(destinations, register(found.address), 8, false, found.space),
          step.predication
        )
      }
    )
    body ++ reads
  }

  /** Where the registers of [[instrumented]] are read back from the run. */
  val outputs: Vec[(NvidiaReference.Slot, Type)] =
    Vec.tabulate(registers)(index =>
      (NvidiaReference.Slot.Registers(Vec(slot(registerCount.raw + index))), Type.unsigned(64))
    )

  /** Loads and stores in `shared` and `local` what the accesses that executed did, from the values of [[outputs]]. */
  def settle(read: Vec[Long]): Unit = accesses.foreach { access =>
    val at = access.address - registerCount.raw
    if (read(access.executed - registerCount.raw) == 1L) {
      val (memory, base) = held(access.space)
      val offset         = read(at) - base
      if (access.loads) (0 until access.bytes).foreach(index => memory.load(offset + index, 1))
      else
        memory.write(offset, Vec.tabulate(access.bytes)(index => read(access.first - registerCount.raw + index).toByte))
    }
  }
}
