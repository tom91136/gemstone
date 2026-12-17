package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeCheck

object SPIRVRulesExtMemoryAliasing {

  private def rule(opcode: String, operand: String, predicate: Predicate, quote: String, name: String = ""): Rule =
    Rule(opcode, operand, predicate, Citation.quoted(Document.IntelMemoryAccessAliasing, "", "", quote), name = name)

  private val aliasScopeList =
    TypeCheck.Declares(Vector("OpAliasScopeListDeclINTEL"))

  val kinds: Vector[(String, String, Predicate, Citation)] = Vector(
    (
      "MemoryAccess.AliasScope",
      "MemoryAccess",
      Predicate.All(Vector(
        Predicate.MaskParameter("MemoryAccess.AliasScopeINTELMask", 0, Vector(aliasScopeList)),
        Predicate.MaskParameter("MemoryAccess.NoAliasINTELMask", 0, Vector(aliasScopeList))
      )),
      Citation.quoted(
        Document.IntelMemoryAccessAliasing,
        "",
        "",
        "The Result is used by AliasScopeINTEL and NoAliasINTEL decorations and AliasScopeINTEL and " +
          "NoAliasINTEL memory operands."
      )
    )
  )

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
