package net.kurobako.gemstone.explorer

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.profile.*

/** Probe points named in the explorer. A boundary is kept by address, so a rerun of the program can resolve it again
  * against the new stream, and the regions it bounds are the timing replay's.
  */
object Probes {

  /** Cycles the explorer's replay runs before it stops and reports the regions as partial: 500,000 cycles takes about
    * 0.84 s in linked JavaScript on a cluster node, and 1,000,000 took 1.74 s.
    */
  val Limit: Long = 500000L

  /** One boundary the user named: the name and the listing address it was marked at. */
  final case class Named(name: NonEmpty[String], address: Long) derives CanEqual

  /** Resolves the named boundaries against the recorded stream, or names the first address it cannot find. */
  def resolve(stream: ProfileStream, named: Vec[Named]): Either[String, Vec[Probe.Point]] =
    named.foldLeft[Either[String, Vec[Probe.Point]]](Right(Vec.empty)) { (found, probe) =>
      found.flatMap(points => Probe.at(stream, probe.name, probe.address).map(points ++ _))
    }

  /** The timing replay of the recorded stream with the named probes, bounded so a long launch cannot stall the page. */
  def regions(
      stream: ProfileStream,
      architecture: Architecture,
      named: Vec[Named],
      limit: Long = Limit
  ): Either[String, TimingReplay.Result] =
    resolve(stream, named).map(points => TimingReplay.replay(stream, architecture, limit = limit, probes = points))
}
