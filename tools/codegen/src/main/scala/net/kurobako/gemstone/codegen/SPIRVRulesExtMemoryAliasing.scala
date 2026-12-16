package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule

object SPIRVRulesExtMemoryAliasing {

  private def rule(opcode: String, operand: String, predicate: Predicate, quote: String, name: String = ""): Rule =
    Rule(opcode, operand, predicate, Citation.quoted(Document.IntelMemoryAccessAliasing, "", "", quote), name = name)

  val families: Vector[(String, Vector[Rule])] = Vector(
    "extMemoryAccessAliasing" -> Vector(
      rule(
        "OpAliasScopeDeclINTEL",
        "Alias Domain",
        Predicate.Declares(Vector("OpAliasDomainDeclINTEL")),
        "it must be the result id of OpAliasDomainDeclINTEL instruction."
      ),
      rule(
        "OpAliasScopeListDeclINTEL",
        "AliasScope 1, AliasScope 2, ...",
        Predicate.Declares(Vector("OpAliasScopeDeclINTEL")),
        "it must be the result id of OpAliasScopeDeclINTEL",
        name = "OpAliasScopeListDeclINTEL.AliasScope"
      )
    )
  )
}
