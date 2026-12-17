package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRef

object SPIRVRulesCoreSubgroupDispatch {

  private val enqueueInstructions = "3.3.22 Device-Side Enqueue Instructions"

  private def cite(opcode: String, quote: String): Citation =
    Citation.core(enqueueInstructions, opcode, quote)

  private def rule(opcode: String, operand: String, predicate: Predicate, quote: String): Rule =
    Rule(opcode, operand, predicate, cite(opcode, quote))

  private val integerScalar32 =
    Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector(32L), -1L)

  private val invokeQuote    = "Invoke must be an OpFunction whose OpTypeFunction operand has:"
  private val paramSizeQuote =
    "Param Size is the size in bytes of the memory pointed to by Param and must be a 32-bit integer type scalar, which is treated as an unsigned integer."
  private val paramAlignQuote =
    "Param Align is the alignment of Param and must be a 32-bit integer type scalar, which is treated as an unsigned integer."

  private val opcodes = Vector("OpGetKernelLocalSizeForSubgroupCount", "OpGetKernelMaxNumSubgroups")

  private val pointerTo8BitInteger =
    Predicate.All(
      Vector(
        Predicate.Pointer(Vector.empty, Vector(TypeClass.Integer)),
        Predicate.TypeShape(TypeRef.OperandPointee("Param"), Vector(TypeClass.Integer), Vector(1L), Vector(8L), -1L)
      )
    )

  private val paramQuote =
    "Param is the first parameter of the function specified by Invoke and must be a pointer to an 8-bit integer type scalar."

  val families: Vector[(String, Vector[Rule])] = Vector(
    "coreSubgroupDispatch" ->
      (opcodes.map(opcode =>
        rule(opcode, "IdResultType", integerScalar32, "Result Type must be a 32-bit integer type scalar.")
      ) ++
        Vector(
          rule(
            "OpGetKernelLocalSizeForSubgroupCount",
            "Subgroup Count",
            integerScalar32,
            "Subgroup Count must be a 32-bit integer type scalar."
          )
        ) ++
        opcodes.map(opcode => rule(opcode, "Invoke", Predicate.Declares(Vector("OpFunction")), invokeQuote)) ++
        Vector(
          rule(
            "OpGetKernelLocalSizeForSubgroupCount",
            "Param",
            Predicate.All(Vector(pointerTo8BitInteger, Predicate.ArgumentMatchesFunction(3, 4, 0))),
            paramQuote
          ),
          rule(
            "OpGetKernelMaxNumSubgroups",
            "Param",
            Predicate.All(Vector(pointerTo8BitInteger, Predicate.ArgumentMatchesFunction(2, 3, 0))),
            paramQuote
          )
        ) ++
        opcodes.flatMap(opcode =>
          Vector(
            rule(opcode, "Param Size", integerScalar32, paramSizeQuote),
            rule(opcode, "Param Align", integerScalar32, paramAlignQuote)
          )
        ))
  )
}
