package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule

object SPIRVRulesExtPoisonFreeze {

  val families: Vector[(String, Vector[Rule])] = Vector(
    "extPoisonFreeze" -> Vector(
      Rule(
        "OpFreezeKHR",
        "Value",
        Predicate.SameAsResult,
        Citation.quoted(
          Document.PoisonFreeze,
          "",
          "OpFreezeKHR",
          "The Type of Value must be the same as Result Type."
        )
      )
    )
  )
}
