package net.kurobako.gemstone.profile

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import scala.annotation.tailrec

/** Probe points: user-named boundaries on a launch's static instructions, and the sources they come from.
  *
  * A marker is the token `gemstone_probe_<name>` in an instruction's text, where the name is letters, digits, `_`, `.`
  * or `-`. Each ISA documents how an instruction's text can carry one (a label a branch names, for example); an ISA
  * whose executed text keeps no names is marked from addresses instead ([[at]]) or from its loops ([[loops]]).
  *
  * A loop of a recorded control flow graph contributes a `loop<k>.header` point at its header's first instruction and
  * one `loop<k>.latch` point (or `loop<k>.latch<j>` for the j-th of several) at each latch's last instruction, so the
  * region between the header and a latch is one iteration of the loop's body.
  */
object Probe {

  /** A named boundary before one static instruction of a kernel. */
  final case class Point(name: NonEmpty[String], kernel: NonEmpty[String], instruction: Int) derives CanEqual

  /** The token that names a probe point in an instruction's text. */
  val Marker: String = "gemstone_probe_"

  private def nameChar(value: Char): Boolean =
    value.isLetterOrDigit || value == '_' || value == '.' || value == '-'

  /** The name a marker gives this instruction text, if it carries one. */
  def marker(text: String): Option[NonEmpty[String]] = {
    @tailrec
    def find(at: Int): Option[NonEmpty[String]] = {
      val next = text.indexOf(Marker, at)
      if (next < 0) None
      else {
        val start = next + Marker.length
        val end   = text.indexWhere(value => !nameChar(value), start) match {
          case -1  => text.length
          case cut => cut
        }
        if (end > start) text.substring(start, end).refine[NonEmpty[String]].toOption
        else find(start)
      }
    }
    find(0)
  }

  /** The probe points named by markers in the stream's instruction text, in instruction order. */
  def marked(stream: ProfileStream): Vec[Point] =
    Vec.from(stream.instructions.zipWithIndex.flatMap { (instruction, index) =>
      marker(instruction.text).map(name => Point(name, instruction.kernel, index))
    })

  /** The probe points of the natural loops of the stream's control flow graphs. */
  def loops(stream: ProfileStream): Vec[Point] =
    Vec.from(stream.graphs.flatMap { graph =>
      val kernel = NonEmpty.validate(graph.kernel)
      graph.controlFlow.loops.zipWithIndex.flatMap { (loop, index) =>
        val header = Point(
          NonEmpty.validate(s"loop$index.header"),
          kernel,
          graph.controlFlow.blocks(loop.header).first
        )
        val latches = loop.latches.zipWithIndex.map { (latch, latchIndex) =>
          val suffix = if (loop.latches.size == 1) "" else latchIndex.toString
          Point(NonEmpty.validate(s"loop$index.latch$suffix"), kernel, graph.controlFlow.blocks(latch).last)
        }
        header +: latches
      }
    })

  /** The probe point named `name` at the first instruction of `kernel` whose recorded address is `address`. An address
    * is a boundary, so a source address that lowers to several instructions marks only where it starts.
    */
  def at(
      stream: ProfileStream,
      name: NonEmpty[String],
      kernel: NonEmpty[String],
      address: Long
  ): Either[String, Vec[Point]] = locate(stream, name, address, Some(kernel))

  /** The probe point named `name` at the first instruction whose recorded address is `address`, whichever kernel the
    * stream launched first.
    */
  def at(stream: ProfileStream, name: NonEmpty[String], address: Long): Either[String, Vec[Point]] =
    locate(stream, name, address, None)

  private def locate(
      stream: ProfileStream,
      name: NonEmpty[String],
      address: Long,
      kernel: Option[NonEmpty[String]]
  ): Either[String, Vec[Point]] =
    stream.instructions.zipWithIndex.collectFirst {
      case (instruction, index)
          if instruction.address.exists(_.raw == address) && kernel.forall(_ == instruction.kernel) =>
        Point(name, instruction.kernel, index)
    } match {
      case Some(point) => Right(Vec(point))
      case None => Left(s"no instruction at 0x${address.toHexString}${kernel.fold("")(name => s" of ${name.raw}")}")
    }

  /** A probe named by a command line: `name@address`, the address in decimal or hexadecimal. */
  def parse(spec: String): Either[String, (NonEmpty[String], Long)] = {
    val at = spec.lastIndexOf('@')
    if (at <= 0 || at == spec.length - 1) Left(s"a probe is name@address: $spec")
    else
      spec.substring(0, at).refine[NonEmpty[String]].left.map(_ => s"a probe needs a name: $spec").flatMap { name =>
        val digits  = spec.substring(at + 1)
        val address =
          if (digits.startsWith("0x") || digits.startsWith("0X"))
            try Right(java.lang.Long.parseUnsignedLong(digits.substring(2), 16))
            catch { case _: NumberFormatException => Left(s"not an address: $digits") }
          else digits.toLongOption.toRight(s"not an address: $digits")
        address.map(name -> _)
      }
  }
}
