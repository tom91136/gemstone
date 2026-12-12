package net.kurobako.gemstone.isa.amdgpu

import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.vm.*

/** The programs of one session share the device address space: window `n` loads at `Base + n * Stride`, between the low
  * addresses of an unbound image and the dispatch constants. A function pointer is therefore an address any other
  * program of the session can call.
  */
private object CodeWindows {
  val Base: Long   = AddressLayout.ProgramBase
  val Stride: Long = AddressLayout.ProgramStride
  val Limit: Long  = AddressLayout.ProgramLimit

  val Capacity: Long = (Limit - Base) / Stride

  /** Where a program's image loads in `window`, or why it cannot be given one. */
  def loadBase(window: ProgramWindow, extent: Long): Either[Fault, Long] =
    if (window.raw >= Capacity)
      Left(Fault.OutOfResources(s"program window ${window.raw} exceeds the $Capacity code windows"))
    else if (extent > Stride)
      Left(Fault.OutOfResources(s"code object spans $extent bytes, beyond the $Stride bytes of a code window"))
    else Right(Base + window.raw * Stride)

  /** The window holding `address`. */
  def program(address: Long): Option[ProgramWindow] =
    Option.when(address >= Base + Stride && address < Limit) {
      ProgramWindow(((address - Base) / Stride).unsafe[Long > 0])
    }
}
