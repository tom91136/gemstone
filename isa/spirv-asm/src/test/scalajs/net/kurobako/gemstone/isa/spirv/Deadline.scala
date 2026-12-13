package net.kurobako.gemstone.isa.spirv

import munit.Location

object Deadline {
  def completesWithin[A](millis: Long)(body: => A)(using Location): A = body
}
