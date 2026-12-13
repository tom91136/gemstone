package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRef
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRelation

object SPIRVRulesCoreDeviceEnqueue {

  private val enqueueInstructions = "3.3.22 Device-Side Enqueue Instructions"

  private def cite(opcode: String, quote: String): Citation =
    Citation.core(enqueueInstructions, opcode, quote)

  private def rule(opcode: String, operand: String, predicate: Predicate, quote: String): Rule =
    Rule(opcode, operand, predicate, cite(opcode, quote))

  private def all(predicates: Predicate*): Predicate = Predicate.All(predicates.toVector)

  private val integerScalar32 =
    Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector(32L), -1L)

  private val integerScalar =
    Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector.empty[Long], -1L)

  private val numEventsQuote =
    "Num Events specifies the number of event objects in the wait list pointed to by Wait Events and must be a 32-bit integer type scalar, which is treated as an unsigned integer."
  private val enqueueKernelNumEventsQuote =
    "Num Events specifies the number of event objects in the wait list pointed to by Wait Events and must be 32-bit integer type scalar, which is treated as an unsigned integer."
  private val paramSizeQuote =
    "Param Size is the size in bytes of the memory pointed to by Param and must be a 32-bit integer type scalar, which is treated as an unsigned integer."
  private val paramAlignQuote =
    "Param Align is the alignment of Param and must be a 32-bit integer type scalar, which is treated as an unsigned integer."
  private val invokeQuote = "Invoke must be an OpFunction whose OpTypeFunction operand has:"

  private val invokeOpcodes = Vector(
    "OpEnqueueKernel",
    "OpGetKernelNDrangeSubGroupCount",
    "OpGetKernelNDrangeMaxSubGroupSize",
    "OpGetKernelWorkGroupSize",
    "OpGetKernelPreferredWorkGroupSizeMultiple"
  )

  private val deviceEventPointer =
    Predicate.Pointer(Vector.empty, Vector(TypeClass.Opaque("OpTypeDeviceEvent")))
  private val deviceEventType = Predicate.ValueOf(Vector(TypeClass.Opaque("OpTypeDeviceEvent")))

  private val waitEventsQuote =
    "Wait Events specifies the list of wait event objects and must be a pointer to OpTypeDeviceEvent."
  private val enqueueMarkerRetEventQuote =
    "It must have a type of OpTypePointer to OpTypeDeviceEvent."
  private val enqueueKernelRetEventQuote =
    "Ret Event must be a pointer to OpTypeDeviceEvent which gets implicitly retained by this instruction."
  private val isValidEventQuote       = "Event must have a type of OpTypeDeviceEvent"
  private val setUserEventStatusQuote =
    "Event must have a type of OpTypeDeviceEvent that was produced by OpCreateUserEvent."
  private val captureEventQuote =
    "Event must have a type of OpTypeDeviceEvent that was produced by OpEnqueueKernel or OpEnqueueMarker."
  private val captureValueQuote =
    "Value must be a pointer to a scalar 8-bit integer type in the CrossWorkgroup Storage Class."

  val families: Vector[(String, Vector[Rule])] = Vector(
    "coreDeviceEnqueue" ->
      (Vector(
        rule("OpEnqueueMarker", "Num Events", integerScalar32, numEventsQuote),
        rule("OpEnqueueMarker", "Wait Events", deviceEventPointer, waitEventsQuote),
        rule("OpEnqueueMarker", "Ret Event", deviceEventPointer, enqueueMarkerRetEventQuote),
        rule("OpEnqueueKernel", "Num Events", integerScalar32, enqueueKernelNumEventsQuote),
        rule("OpEnqueueKernel", "Flags", integerScalar, "Flags must be an integer type scalar."),
        rule("OpEnqueueKernel", "Wait Events", deviceEventPointer, waitEventsQuote),
        rule("OpEnqueueKernel", "Ret Event", deviceEventPointer, enqueueKernelRetEventQuote),
        rule(
          "OpSetUserEventStatus",
          "Status",
          integerScalar32,
          "Status must have a type of 32-bit OpTypeInt treated as a signed integer."
        ),
        rule("OpSetUserEventStatus", "Event", deviceEventType, setUserEventStatusQuote),
        rule("OpIsValidEvent", "Event", deviceEventType, isValidEventQuote),
        rule("OpCaptureEventProfilingInfo", "Event", deviceEventType, captureEventQuote),
        rule(
          "OpCaptureEventProfilingInfo",
          "Profiling Info",
          integerScalar,
          "Profiling Info must be an integer type scalar."
        ),
        rule(
          "OpCaptureEventProfilingInfo",
          "Value",
          all(
            Predicate.Pointer(Vector("CrossWorkgroup"), Vector.empty),
            Predicate.TypeShape(
              TypeRef.OperandPointee("Value"),
              Vector(TypeClass.Integer),
              Vector(1L),
              Vector(8L),
              -1L
            )
          ),
          captureValueQuote
        ),
        rule(
          "OpBuildNDRange",
          "LocalWorkSize",
          Predicate.Relation(TypeRelation.SameAs(2)),
          "The type of LocalWorkSize must be the same as GlobalWorkSize."
        ),
        rule(
          "OpBuildNDRange",
          "GlobalWorkOffset",
          Predicate.Relation(TypeRelation.SameAs(2)),
          "The type of GlobalWorkOffset must be the same as GlobalWorkSize."
        )
      ) ++
        invokeOpcodes.map(opcode => rule(opcode, "Invoke", Predicate.Declares(Vector("OpFunction")), invokeQuote)) ++
        invokeOpcodes.flatMap(opcode =>
          Vector(
            rule(opcode, "Param Size", integerScalar32, paramSizeQuote),
            rule(opcode, "Param Align", integerScalar32, paramAlignQuote)
          )
        ))
  )
}
