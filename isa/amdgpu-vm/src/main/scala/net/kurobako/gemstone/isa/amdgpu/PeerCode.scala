package net.kurobako.gemstone.isa.amdgpu

import VMDispatchMemory.*
import net.kurobako.gemstone.vm.*

private object PeerCode {

  /** Another program's function, decoded for the calling wave, with that program's global bindings. */
  class Program(val kernel: VMIR.Kernel, val start: Int, val mappings: Array[GlobalMapping])

  val Alone: PeerCode = (_, _, _) => Right(Option.empty[Program])
}

/** The other programs of a session, whose code a wave may call into. */
private trait PeerCode {

  /** The function in code window `window` holding `address` as a wave of `caller` runs it, or nothing if absent. */
  def resolve(window: ProgramWindow, address: Long, caller: CodeObjectKernel): Either[Fault, Option[PeerCode.Program]]
}
