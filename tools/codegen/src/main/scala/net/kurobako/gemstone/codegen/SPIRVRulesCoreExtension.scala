package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule

object SPIRVRulesCoreExtension {

  private val extension = "Extension Instructions"

  val families: Vector[(String, Vector[Rule])] = Vector(
    "coreExtension" -> Vector(
      Rule(
        "OpExtInst",
        "Set",
        Predicate.Declares(Vector("OpExtInstImport")),
        Citation.core(extension, "OpExtInst", "Set is the result of an OpExtInstImport instruction.")
      )
    )
  )
}
