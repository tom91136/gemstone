package net.kurobako.gemstone.profile

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import scala.annotation.tailrec
import scala.collection.mutable

/** Probe points: user-named boundaries on a launch's static instructions, and the sources they come from.
  *
  * A marker is the token `gemstone_probe_<name>` in an instruction's text, where the name is letters, digits, `_`, `.`
  * or `-`. Each ISA documents how an instruction's text can carry one (a label a branch names, for example); an ISA
  * whose executed text keeps no names is marked from addresses instead ([[at]]) or from its loops ([[loops]]).
  *
  * A loop of a recorded control flow graph contributes a `loop<k>.header` point at its header's first instruction and
  * one `loop<k>.latch` point (or `loop<k>.latch<j>` for the j-th of several) at each latch's last instruction, so the
  * region between the header and a latch is one iteration of the loop's body. With several graphs the graph's kernel
  * and its position prefix each name (`main#0.loop0.header`), since loop numbers restart per graph.
  */
object Probe {

  /** Where a probe point's name came from. A boundary that several sources name keeps the strongest: a user's name wins
    * over a marker, and a marker over a detected loop.
    */
  enum Origin(val rank: Int) derives CanEqual {
    case User   extends Origin(0)
    case Marker extends Origin(1)
    case Loop   extends Origin(2)
  }

  /** A named boundary before one static instruction of a kernel. */
  final case class Point(
      name: NonEmpty[String],
      kernel: NonEmpty[String],
      instruction: Int,
      origin: Origin = Origin.User
  ) derives CanEqual

  /** One point per boundary, and for each boundary that had several names the points that lost it with the point that
    * kept it.
    */
  final case class Resolved(points: Vec[Point], shadowed: Vec[(Point, Point)]) derives CanEqual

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
      marker(instruction.text).map(name => Point(name, instruction.kernel, index, Origin.Marker))
    })

  /** The probe points of the natural loops of the stream's control flow graphs. */
  def loops(stream: ProfileStream): Vec[Point] = {
    val several = stream.graphs.size > 1
    Vec.from(stream.graphs.zipWithIndex.flatMap { (graph, graphIndex) =>
      val kernel = NonEmpty.validate(graph.kernel)
      val prefix = if (several) s"${graph.kernel}#$graphIndex." else ""
      graph.controlFlow.loops.zipWithIndex.flatMap { (loop, index) =>
        val header = Point(
          NonEmpty.validate(s"$prefix" + s"loop$index.header"),
          kernel,
          graph.controlFlow.blocks(loop.header).first,
          Origin.Loop
        )
        val latches = loop.latches.zipWithIndex.map { (latch, latchIndex) =>
          val suffix = if (loop.latches.size == 1) "" else latchIndex.toString
          Point(
            NonEmpty.validate(s"$prefix" + s"loop$index.latch$suffix"),
            kernel,
            graph.controlFlow.blocks(latch).last,
            Origin.Loop
          )
        }
        header +: latches
      }
    })
  }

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

  /** Keeps the strongest name at each boundary, the first to come on a tie, and names every point it dropped with the
    * point that kept the boundary. Fails when one user name is given for two boundaries, which would merge their
    * regions.
    */
  def resolve(points: Vec[Point]): Either[String, Resolved] = {
    val repeated = points
      .filter(_.origin == Origin.User)
      .groupBy(_.name.raw)
      .collectFirst { case (name, same) if same.map(_.instruction).distinct.size > 1 => name }
    repeated match {
      case Some(name) => Left(s"probe $name is named at more than one address")
      case None       =>
        val kept     = mutable.LinkedHashMap.empty[Int, Point]
        val shadowed = Vec.newBuilder[Point]
        points.foreach { point =>
          kept.get(point.instruction) match {
            case Some(existing) if existing.origin.rank <= point.origin.rank => shadowed += point
            case Some(existing)                                              =>
              shadowed += existing
              kept(point.instruction) = point
            case None => kept(point.instruction) = point
          }
        }
        Right(Resolved(Vec.from(kept.values), shadowed.result().map(dropped => dropped -> kept(dropped.instruction))))
    }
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
