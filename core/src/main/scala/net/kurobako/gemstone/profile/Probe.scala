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
        var end   = start
        while (end < text.length && nameChar(text.charAt(end))) end += 1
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
  ): Either[String, Vec[Point]] =
    stream.instructions.zipWithIndex.collectFirst {
      case (instruction, index) if instruction.kernel == kernel && instruction.address.exists(_.raw == address) =>
        Point(name, kernel, index)
    } match {
      case Some(point) => Right(Vec(point))
      case None        => Left(s"no instruction of ${kernel.raw} at 0x${address.toHexString}")
    }
}
