package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVPredicates.sameAsResult
import net.kurobako.gemstone.codegen.SPIRVRules.Rule

object SPIRVRulesL2Atomic {

  private val atomicInstructions = "3.3.18 Atomic Instructions"

  private def cite(opcode: String, quote: String): SPIRVRules.Citation =
    SPIRVRules.Citation.core(atomicInstructions, opcode, quote)

  private val comparatorQuote = "This type must also match the type of Comparator."
  private val weakQuote       = "Has the same semantics as OpAtomicCompareExchange."

  val families: Vector[(String, Vector[Rule])] = Vector(
    "l2Atomic" -> Vector(
      Rule("OpAtomicCompareExchange", "Comparator", sameAsResult, cite("OpAtomicCompareExchange", comparatorQuote)),
      Rule("OpAtomicCompareExchangeWeak", "Comparator", sameAsResult, cite("OpAtomicCompareExchangeWeak", weakQuote))
    )
  )
}
