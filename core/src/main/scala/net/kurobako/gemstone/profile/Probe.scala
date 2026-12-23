package net.kurobako.gemstone.profile

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*

object Probe {

  final case class Point(name: NonEmpty[String], kernel: NonEmpty[String], instruction: Int) derives CanEqual

  def marker(text: String): Option[NonEmpty[String]] = None

  def marked(stream: ProfileStream): Vec[Point] = Vec.empty

  def loops(stream: ProfileStream): Vec[Point] = Vec.empty

  def at(
      stream: ProfileStream,
      name: NonEmpty[String],
      kernel: NonEmpty[String],
      address: Long
  ): Either[String, Vec[Point]] = Left("not implemented")
}
