package net.kurobako.gemstone.isa.check

import net.kurobako.gemstone.collection.*
import scala.reflect.ClassTag

/** Traversals over [[net.kurobako.gemstone.collection.Vec]] shared by the generators and the checkers. */
private[check] object Traversal {

  /** Every result of `f` over `values`, or the first reason it gives. */
  def each[A, B: ClassTag](values: Vec[A])(f: A => Either[String, B]): Either[String, Vec[B]] =
    values.foldLeft[Either[String, Vec[B]]](Right(Vec.empty[B]))((found, value) =>
      found.flatMap(done => f(value).map(done :+ _))
    )
}
