package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeAspect
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRef

object SPIRVRulesL2ControlFlow {

  private val controlFlow = "3.3.17"
  private val loopControl = "3.2.22 Loop Control"

  private def cite(opcode: String, quote: String): SPIRVRules.Citation =
    SPIRVRules.Citation.core(controlFlow, opcode, quote)

  private def loopCite(quote: String): SPIRVRules.Citation =
    SPIRVRules.Citation.core(loopControl, "", quote)

  private val unrollQuote     = "This must not be used with the DontUnroll bit."
  private val dontUnrollQuote = "This must not be used with the Unroll, PeelCount, or PartialCount bits."

  val families: Vector[(String, Vector[Rule])] = Vector(
    "l2ControlFlow" -> Vector(
      Rule(
        "OpLoopMerge",
        "LoopControl",
        Predicate.MaskAtMostOne("LoopControl", Vector("Unroll", "DontUnroll")),
        loopCite(unrollQuote),
        ".Unroll"
      ),
      Rule(
        "OpLoopMerge",
        "LoopControl",
        Predicate.MaskAtMostOne("LoopControl", Vector("DontUnroll", "PeelCount")),
        loopCite(dontUnrollQuote),
        ".Peel"
      ),
      Rule(
        "OpLoopMerge",
        "LoopControl",
        Predicate.MaskAtMostOne("LoopControl", Vector("DontUnroll", "PartialCount")),
        loopCite(dontUnrollQuote),
        ".Partial"
      ),
      Rule(
        "OpPhi",
        "Variable, Parent, ...",
        Predicate.Relates(TypeRef.Target, TypeRef.Result, TypeAspect.Type, equal = true),
        cite("OpPhi", "All Variables must have a type matching Result Type."),
        name = "OpPhi.Variable.Type"
      ),
      Rule(
        "OpReturnValue",
        "Value",
        Predicate.Not(Predicate.ValueOf(Vector(TypeClass.Void))),
        cite("OpReturnValue", "Value must not have type OpTypeVoid."),
        name = "OpReturnValue.Value.NotVoid"
      ),
      Rule(
        "OpSwitch",
        "Target",
        Predicate.PairDeclares(Vector("OpLabel")),
        cite("OpSwitch", "Target must be alternating scalar integer literals and the <id> of a label."),
        name = "OpSwitch.Target.Label"
      )
    )
  )
}
