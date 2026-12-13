package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule

object SPIRVRulesCoreModeSetting {

  private val modeSetting = "3.3.5 Mode-Setting Instructions"

  private def cite(opcode: String, quote: String): Citation =
    Citation.core(modeSetting, opcode, quote)

  private def all(predicates: Predicate*): Predicate = Predicate.All(predicates.toVector)

  val families: Vector[(String, Vector[Rule])] = Vector(
    "coreModeSetting" -> Vector(
      Rule(
        "OpEntryPoint",
        "Entry Point",
        Predicate.Declares(Vector("OpFunction")),
        cite("OpEntryPoint", "Entry Point must be the Result <id> of an OpFunction instruction."),
        name = "OpEntryPoint.EntryPointFunction"
      ),
      Rule(
        "OpEntryPoint",
        "Interface",
        all(
          Predicate.Declares(Vector("OpVariable", "OpUntypedVariableKHR")),
          Predicate.Not(Predicate.PointerStorageClass(Vector("Function")))
        ),
        cite("OpEntryPoint", "Interface is a list of <id> of global OpVariable instructions."),
        name = "OpEntryPoint.InterfaceVariable"
      ),
      Rule(
        "OpExecutionMode",
        "Entry Point",
        Predicate.IsEntryPoint,
        cite(
          "OpExecutionMode",
          "Entry Point must be the Entry Point <id> operand of an OpEntryPoint instruction."
        )
      ),
      Rule(
        "OpExecutionModeId",
        "Entry Point",
        Predicate.IsEntryPoint,
        cite(
          "OpExecutionModeId",
          "Entry Point must be the Entry Point <id> operand of an OpEntryPoint instruction."
        )
      ),
      Rule(
        "OpExecutionMode",
        "Mode",
        Predicate.EnumerantParameters(ids = false),
        cite(
          "OpExecutionMode",
          "This instruction is only valid if the Mode operand is an execution mode that takes no Extra Operands, or takes Extra Operands that are not <id> operands."
        )
      ),
      Rule(
        "OpExecutionModeId",
        "Mode",
        Predicate.EnumerantParameters(ids = true),
        cite(
          "OpExecutionModeId",
          "This instruction is only valid if the Mode operand is an execution mode that takes Extra Operands that are <id> operands. Otherwise, use OpExecutionMode."
        )
      )
    )
  )
}
