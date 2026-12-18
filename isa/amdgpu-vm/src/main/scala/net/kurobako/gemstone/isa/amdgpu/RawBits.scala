package net.kurobako.gemstone.isa.amdgpu

import net.kurobako.gemstone.semantics.prelude.*

private[isa] object RawBits {
  inline def bits[T](value: T): Long = toRaw[T](value)
}
