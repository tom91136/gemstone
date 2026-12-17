package net.kurobako.gemstone.codegen

import scala.collection.mutable

/** Assigns dense ids in first-use order so equal records are stored once. */
private[codegen] final class Interner[A] {
  private val ids    = mutable.HashMap.empty[A, Int]
  private val values = mutable.ArrayBuffer.empty[A]

  def apply(value: A): Int = ids.getOrElseUpdate(value, { values += value; values.size - 1 })
  def result: Vector[A]    = values.toVector
}
