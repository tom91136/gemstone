package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeAspect
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRef

object SPIRVRulesCoreShader {

  private val memoryInstructions     = "3.3.8 Memory Instructions"
  private val derivativeInstructions = "3.3.16 Derivative Instructions"

  private val integerUnsigned =
    Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector(32L, 64L), 0L)

  private val floating32 =
    Predicate.Shape(Vector(TypeClass.Floating), Vector.empty[Long], Vector(32L), -1L)

  private val sameTypeAsResult =
    Predicate.Relates(TypeRef.Target, TypeRef.Result, TypeAspect.Type, true)

  private val derivativeOpcodes = Vector("OpDPdx", "OpDPdy", "OpFwidth")

  val families: Vector[(String, Vector[Rule])] = Vector(
    "coreArrayLength" -> Vector(
      Rule(
        "OpArrayLength",
        "IdResultType",
        integerUnsigned,
        Citation.core(
          memoryInstructions,
          "OpArrayLength",
          "Result Type must be an OpTypeInt with 32- or 64-bit Width and 0 Signedness."
        )
      ),
      Rule(
        "OpArrayLength",
        "Structure",
        Predicate.Pointer(Vector.empty, Vector(TypeClass.Composite)),
        Citation.core(
          memoryInstructions,
          "OpArrayLength",
          "Structure must be a logical pointer to an OpTypeStruct whose last member is a run-time array."
        )
      )
    ),
    "coreShaderDerivative" ->
      (derivativeOpcodes.flatMap(opcode =>
        Vector(
          Rule(
            opcode,
            "IdResultType",
            floating32,
            Citation.core(
              derivativeInstructions,
              opcode,
              "Result Type must be a scalar or vector of floating-point type using the IEEE 754 encoding. The component width must be 32 bits."
            )
          ),
          Rule(
            opcode,
            "P",
            sameTypeAsResult,
            Citation.core(
              derivativeInstructions,
              opcode,
              "The type of P must be the same as Result Type. P is the value to take the derivative of."
            )
          )
        )
      ))
  )
}
