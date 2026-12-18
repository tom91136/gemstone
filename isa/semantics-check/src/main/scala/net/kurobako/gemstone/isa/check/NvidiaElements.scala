package net.kurobako.gemstone.isa.check

import net.kurobako.gemstone.binary.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.nvidia.VMIR
import net.kurobako.gemstone.isa.nvidia.VMIR.Matrix.*

object NvidiaElements {
  extension (element: Element) {

    /** The container `code` reads back from, its other bits clear. */
    def container(code: Long): Long = element match {
      case Element.TF32                => (code & 0x7ffffL) << 13
      case Element.E3M2 | Element.E2M3 => code & 0x3fL
      case Element.E2M1Byte            => (code & 0xfL) << 2
      case _                           => Bits.truncate(code, element.bits.widen)
    }
  }

  /** The selector of a sparsity descriptor, zero when it is not a literal. */
  def sparsitySelector(value: VMIR.Value): Int = value match {
    case VMIR.Value.Immediate(literal) => literal.toInt & 3
    case _                             => 0
  }

  /** The metadata nibble `fields` pack, each two-bit field at its place, read from `input`. */
  def selectionNibble(fields: Seq[Int])(input: String => Long): Long =
    fields.zipWithIndex.foldLeft(0L)((nibble, field) => nibble | ((input(s"e${field._1}") & 3L) << (2 * field._2)))
}
