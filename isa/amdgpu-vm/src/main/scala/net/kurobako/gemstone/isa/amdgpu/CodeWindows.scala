package net.kurobako.gemstone.isa.amdgpu

import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.vm.*

/** The programs of one session share the device address space: window `n` loads at `base + n * stride`, between the low
  * addresses of an unbound image and the dispatch constants. A function pointer is therefore an address any other
  * program of the session can call.
  */
private final class CodeWindows(val base: Long, val limit: Long) {
  val stride: Long   = AddressLayout.ProgramStride
  val capacity: Long = (limit - base) / stride

  /** Where a program's image loads in `window`, or why it cannot be given one. */
  def loadBase(window: ProgramWindow, extent: Long): Either[Fault, Long] =
    if (window.raw >= capacity)
      Left(Fault.OutOfResources(s"program window ${window.raw} exceeds the $capacity code windows"))
    else if (extent > stride)
      Left(Fault.OutOfResources(s"code object spans $extent bytes, beyond the $stride bytes of a code window"))
    else Right(base + window.raw * stride)

  /** The window holding `address`. */
  def program(address: Long): Option[ProgramWindow] =
    Option.when(address >= base + stride && address < limit) {
      ProgramWindow(((address - base) / stride).unsafe[Long > 0])
    }
}

private object CodeWindows {
  def apply(layout: AddressLayout.ReservedLayout): CodeWindows =
    new CodeWindows(layout.programBase, layout.programLimit)
}
