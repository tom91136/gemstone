package net.kurobako.gemstone.isa.spirv

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*

object OperandEnumerant {

  /** Reads the name, value, version, last version, capability values, extensions, parameter kinds and aliases separated
    * by spaces, with list elements separated by commas.
    */
  def parse(text: String): OperandEnumerant = {
    val fields                           = text.split(" ", -1)
    def list(field: String): Vec[String] = Vec.from(field.split(',')).filter(_.nonEmpty)
    OperandEnumerant(
      name = fields(0).unsafe[NonEmpty[String]],
      value = fields(1).toLong,
      parameterKinds = Vec.from(list(fields(6)).view.map(OperandKind.valueOf(_))),
      aliases = Vec.from(list(fields(7)).view.map(_.unsafe[NonEmpty[String]])),
      version = fields(2),
      lastVersion = fields(3),
      capabilities = Vec.from(list(fields(4)).view.map(_.toInt)),
      extensions = Vec.from(list(fields(5)))
    )
  }

  /** A grammar version ("1.3", "None" or "") as `major * 256 + minor`, `-1` for extension-only and `absent` when the
    * grammar names none.
    */
  private def encoded(version: String, absent: Int): Int =
    if (version.isEmpty) absent
    else if (version == "None") -1
    else {
      val parts = version.split('.')
      parts(0).toInt * 256 + parts(1).toInt
    }

  def minOf(version: String): Int = encoded(version, Int.MinValue)

  def maxOf(version: String): Int = encoded(version, Int.MaxValue)
}

/** One enumerant of an operand kind. `capabilities` are the capabilities it requires, except on the `Capability` kind,
  * where they are the capabilities it implicitly declares. `minVersion` and `lastVersionValue` are the encoded version
  * range, computed once when the table is parsed.
  */
case class OperandEnumerant(
    name: NonEmpty[String],
    value: Long,
    parameterKinds: Vec[OperandKind],
    aliases: Vec[NonEmpty[String]],
    version: String = "",
    lastVersion: String = "",
    capabilities: Vec[Int] = Vec.empty,
    extensions: Vec[String] = Vec.empty
) {
  val minVersion: Int       = OperandEnumerant.minOf(version)
  val lastVersionValue: Int = OperandEnumerant.maxOf(lastVersion)
}
