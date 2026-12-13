package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass

object SPIRVRulesCoreCapabilities {

  private val memoryInstructions = "3.3.8 Memory Instructions"
  private val controlFlow        = "3.3.17 Control-Flow Instructions"
  private val groupInstructions  = "3.3.21 Group and Subgroup Instructions"

  private def cite(section: String, opcode: String, quote: String): Citation =
    Citation.core(section, opcode, quote)

  private val integerScalar = Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector.empty, -1L)

  val families: Vector[(String, Vector[Rule])] = Vector(
    "coreKernel" -> Vector(
      Rule(
        "OpGenericPtrMemSemantics",
        "Pointer",
        Predicate.Pointer(Vector("Generic"), Vector.empty),
        cite(memoryInstructions, "OpGenericPtrMemSemantics", "Pointer must point to Generic Storage Class.")
      ),
      Rule(
        "OpGroupAsyncCopy",
        "Destination",
        Predicate.Pointer(Vector("Workgroup", "CrossWorkgroup"), Vector.empty),
        cite(
          groupInstructions,
          "OpGroupAsyncCopy",
          "Destination pointer Storage Class must be Workgroup or CrossWorkgroup."
        )
      ),
      Rule(
        "OpGroupAsyncCopy",
        "Num Elements",
        integerScalar,
        cite(
          groupInstructions,
          "OpGroupAsyncCopy",
          "Stride and NumElements must be a 32-bit integer type scalar if the addressing model is Physical32 and 64 bit integer type scalar if the Addressing Model is Physical64."
        ),
        detail = ".Width"
      ),
      Rule(
        "OpGroupAsyncCopy",
        "Stride",
        integerScalar,
        cite(
          groupInstructions,
          "OpGroupAsyncCopy",
          "Stride and NumElements must be a 32-bit integer type scalar if the addressing model is Physical32 and 64 bit integer type scalar if the Addressing Model is Physical64."
        ),
        detail = ".Width"
      ),
      Rule(
        "OpGroupAsyncCopy",
        "Source",
        Predicate.Relation(SPIRVRules.TypeRelation.PointsToSame(3)),
        cite(groupInstructions, "OpGroupAsyncCopy", "The type of Source must be the same as Destination.")
      ),
      Rule(
        "OpGroupAsyncCopy",
        "Event",
        Predicate.ValueOf(Vector(TypeClass.Opaque("OpTypeEvent"))),
        cite(groupInstructions, "OpGroupAsyncCopy", "Event must have a type of OpTypeEvent.")
      ),
      Rule(
        "OpGroupWaitEvents",
        "Events List",
        Predicate.Pointer(Vector.empty, Vector(TypeClass.Opaque("OpTypeEvent"))),
        cite(groupInstructions, "OpGroupWaitEvents", "Events List must be a pointer to OpTypeEvent.")
      ),
      Rule(
        "OpGroupWaitEvents",
        "Num Events",
        Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector(32L), -1L),
        cite(groupInstructions, "OpGroupWaitEvents", "Num Events must be a 32-bit integer type scalar.")
      )
    ),
    "coreKernelLifetime" -> Vector(
      Rule(
        "OpLifetimeStart",
        "Pointer",
        Predicate.Pointer(Vector("Function"), Vector.empty),
        cite(
          controlFlow,
          "OpLifetimeStart",
          "Its type must be an OpTypePointer with Storage Class Function."
        )
      ),
      Rule(
        "OpLifetimeStop",
        "Pointer",
        Predicate.Pointer(Vector("Function"), Vector.empty),
        cite(
          controlFlow,
          "OpLifetimeStop",
          "Its type must be an OpTypePointer with Storage Class Function."
        )
      )
    )
  )
}
