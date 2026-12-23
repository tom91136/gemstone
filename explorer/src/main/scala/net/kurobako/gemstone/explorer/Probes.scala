package net.kurobako.gemstone.explorer

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.profile.*

object Probes {

  final case class Named(name: NonEmpty[String], address: Long) derives CanEqual

  def resolve(stream: ProfileStream, named: Vec[Named]): Either[String, Vec[Probe.Point]] = Left("not implemented")

  def regions(
      stream: ProfileStream,
      architecture: Architecture,
      named: Vec[Named]
  ): Either[String, TimingReplay.Result] = Left("not implemented")
}
