package net.kurobako.gemstone.isa.sass

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.nvidia.*
import net.kurobako.gemstone.isa.nvidia.VMIR.*
import net.kurobako.gemstone.profile.Pipe
import net.kurobako.gemstone.semantics.Space
import net.kurobako.gemstone.vm.Schedule

/** The offset, pipe, planned issue cycles and memory space of each decoded instruction, as a launch profiles it: the
  * pipe is the first one among the lowered instructions [[VMAssembler.source]] attributes to it, the schedule the one
  * its control word encodes, and the space the one its lowered instruction reaches.
  */
private[isa] object StaticTiming {

  type Row = (offset: Long, pipe: Option[Pipe], schedule: Option[Schedule], space: Option[Space])

  def of(program: ExecutableProgram, offsets: Vec[Long], decoded: Vec[DecodedInstruction]): Vec[Row] = {
    val lowered   = offsets.zipWithIndex.toMap
    val pipes     = Array.fill[Option[Pipe]](offsets.size)(None)
    val schedules = Array.fill[Option[Schedule]](offsets.size)(None)
    val spaces    = Array.fill[Option[Space]](offsets.size)(None)
    program.instructions.indices.foreach { pc =>
      val at = Pc(pc.unsafe[Int >= 0])
      program.source(at).flatMap(address => lowered.get(address.raw)).foreach { index =>
        if (pipes(index).isEmpty) pipes(index) = Pipes.of(program.instructions(pc).instruction)
        if (schedules(index).isEmpty) schedules(index) = program.schedule(at)
        if (spaces(index).isEmpty) spaces(index) = space(program.instructions(pc).instruction)
      }
    }
    decoded.zip(offsets).foreach { (instruction, offset) =>
      lowered.get(offset).foreach { index =>
        if (schedules(index).isEmpty)
          schedules(index) =
            instruction.scheduling.map(word =>
              Schedule.Encoded(word.stall, word.writeBarrier, word.readBarrier, word.waitMask)
            )
      }
    }
    Vec.tabulate(offsets.size)(index => (offsets(index), pipes(index), schedules(index), spaces(index)))
  }

  private def space(instruction: Instruction): Option[Space] =
    explicitSpace(instruction).orElse(Option.when(Pipes.reachesMemory(instruction))(Space.Global))

  private def explicitSpace(instruction: Instruction): Option[Space] = instruction match {
    case Instruction.Load(access = access)                    => accessSpace(access)
    case Instruction.LoadVector(access = access)              => accessSpace(access)
    case Instruction.Store(access = access)                   => accessSpace(access)
    case Instruction.StoreVector(access = access)             => accessSpace(access)
    case Instruction.Atomic(space = space)                    => atomicSpace(space)
    case Instruction.AtomicCompareExchange(space = space)     => atomicSpace(space)
    case Instruction.AtomicCompareExchangeWide(space = space) => atomicSpace(space)
    case _: (Instruction.SharedLockLoad | Instruction.SharedStoreUnlock | Instruction.MBarrierLoad |
          Instruction.AsyncSharedStore | Instruction.AsyncSharedReduce | Instruction.AsyncBulkFill |
          Instruction.AsyncBulkReduce) =>
      Some(Space.Shared)
    case _: (Instruction.AsyncCopy | Instruction.AsyncBulkCopy | Instruction.AsyncBulkStore) => Some(Space.Shared)
    case _                                                                                   => None
  }

  private def accessSpace(access: MemoryAccess): Option[Space] = access match {
    case MemoryAccess.Global(_) | MemoryAccess.Generic(_) => Some(Space.Global)
    case MemoryAccess.Shared                              => Some(Space.Shared)
    case MemoryAccess.Local                               => Some(Space.Local)
    case MemoryAccess.Parameter                           => Some(Space.Constant)
  }

  private def atomicSpace(space: MemorySpace): Option[Space] = space match {
    case MemorySpace.Generic | MemorySpace.Global => Some(Space.Global)
    case MemorySpace.Shared                       => Some(Space.Shared)
  }
}
