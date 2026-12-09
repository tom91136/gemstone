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
}

/** One enumerant of an operand kind. `capabilities` are the capabilities it requires, except on the `Capability` kind,
  * where they are the capabilities it implicitly declares.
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
)
