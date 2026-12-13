package net.kurobako.gemstone.profile

import scala.compiletime.constValue
import scala.compiletime.erasedValue

/** Generic AMDGPU processors and the processors each runs on: one table, shared by the instruction targets, the cost
  * model's aliases and the native runtimes.
  */
object AmdgpuGeneric {

  type Families = (
      ("gfx9-generic", ("gfx900", "gfx902", "gfx904", "gfx906", "gfx909", "gfx90c")),
      ("gfx9-4-generic", ("gfx942", "gfx950")),
      ("gfx10-1-generic", ("gfx1010", "gfx1011", "gfx1012", "gfx1013")),
      ("gfx10-3-generic", ("gfx1030", "gfx1031", "gfx1032", "gfx1033", "gfx1034", "gfx1035", "gfx1036")),
      (
          "gfx11-generic",
          ("gfx1100", "gfx1101", "gfx1102", "gfx1103", "gfx1150", "gfx1151", "gfx1152", "gfx1153", "gfx1154")
      ),
      ("gfx11-7-generic", ("gfx1170", "gfx1171", "gfx1172")),
      ("gfx12-generic", ("gfx1200", "gfx1201"))
  )

  private type Keys[T <: Tuple] <: Tuple = T match {
    case EmptyTuple        => EmptyTuple
    case (name, _) *: tail => name *: Keys[tail]
  }

  type Supported = Tuple.Union[Keys[Families]]

  private inline def names[T <: Tuple]: Vector[String] =
    inline erasedValue[T] match {
      case _: EmptyTuple     => Vector.empty
      case _: (head *: tail) => constValue[head].toString +: names[tail]
    }

  private inline def families[T <: Tuple]: Vector[(String, Vector[String])] =
    inline erasedValue[T] match {
      case _: EmptyTuple                => Vector.empty
      case _: ((name, members) *: tail) => (constValue[name].toString -> names[members & Tuple]) +: families[tail]
    }

  /** Each generic processor and its members, in table order. */
  val table: Vector[(String, Vector[String])] = families[Families]

  val members: Map[String, Vector[String]] = table.toMap
}
