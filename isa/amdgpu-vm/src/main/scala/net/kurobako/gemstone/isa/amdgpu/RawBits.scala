package net.kurobako.gemstone.isa.amdgpu

import net.kurobako.gemstone.binary.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.semantics.prelude.*

private[isa] object RawBits {
  inline def bits[T](value: T): Long = toRaw[T](value)

  /** The NaN an invalid operation gives: the negative default NaN. */
  inline def defaultNaN(width: Int in (16, 32, 64)): Long =
    IEEE754.signBit(width) | IEEE754.infinity(width) | IEEE754.quietBit(width)
}
