package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule

object SPIRVRulesCoreDebug {

  private val debug = "Debug Instructions"

  private def cite(opcode: String, quote: String): Citation =
    Citation.core(debug, opcode, quote)

  private val string = Predicate.Declares(Vector("OpString"))

  val families: Vector[(String, Vector[Rule])] = Vector(
    "coreDebug" -> Vector(
      Rule(
        "OpSource",
        "File",
        string,
        cite("OpSource", "File is an OpString instruction and is the source-level file name.")
      ),
      Rule(
        "OpLine",
        "File",
        string,
        cite("OpLine", "File must be an OpString instruction and is the source-level file name.")
      ),
      Rule(
        "OpMemberName",
        "Type",
        Predicate.Declares(Vector("OpTypeStruct")),
        cite("OpMemberName", "Type is the <id> from an OpTypeStruct instruction.")
      )
    )
  )
}
