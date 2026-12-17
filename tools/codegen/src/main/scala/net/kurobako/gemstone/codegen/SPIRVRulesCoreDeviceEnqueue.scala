package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeCheck
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRef
import net.kurobako.gemstone.codegen.SPIRVRules.TypeRelation

object SPIRVRulesCoreDeviceEnqueue {

  private val enqueueInstructions = "3.3.22 Device-Side Enqueue Instructions"

  private def cite(opcode: String, quote: String): Citation =
    Citation.core(enqueueInstructions, opcode, quote)

  private def rule(opcode: String, operand: String, predicate: Predicate, quote: String, detail: String = ""): Rule =
    Rule(opcode, operand, predicate, cite(opcode, quote), detail)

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

  private val invokeParameters = Vector(
    ("OpEnqueueKernel", 8, 9),
    ("OpGetKernelNDrangeSubGroupCount", 3, 4),
    ("OpGetKernelNDrangeMaxSubGroupSize", 3, 4),
    ("OpGetKernelWorkGroupSize", 2, 3),
    ("OpGetKernelPreferredWorkGroupSizeMultiple", 2, 3)
  )

  private val ndRangeOpcodes = Vector(
    "OpEnqueueKernel",
    "OpGetKernelNDrangeSubGroupCount",
    "OpGetKernelNDrangeMaxSubGroupSize"
  )

  private val queueOpcodes = Vector("OpEnqueueMarker", "OpEnqueueKernel")

  private val int32ResultOpcodes = Vector(
    "OpEnqueueMarker",
    "OpEnqueueKernel",
    "OpGetKernelNDrangeSubGroupCount",
    "OpGetKernelNDrangeMaxSubGroupSize",
    "OpGetKernelWorkGroupSize",
    "OpGetKernelPreferredWorkGroupSizeMultiple"
  )

  private val queueType            = Predicate.ValueOf(Vector(TypeClass.Opaque("OpTypeQueue")))
  private val ndRangeType          = Predicate.ValueOf(Vector(TypeClass.StructOf(4L, TypeClass.NonPointer)))
  private val pointerTo8BitInteger =
    all(
      Predicate.Pointer(Vector.empty, Vector(TypeClass.Integer)),
      Predicate.TypeShape(TypeRef.OperandPointee("Param"), Vector(TypeClass.Integer), Vector(1L), Vector(8L), -1L)
    )

  private val int32ResultQuote = "Result Type must be a 32-bit integer type scalar."
  private val queueQuote       = "Queue must be of the type OpTypeQueue."
  private val ndRangeQuote     =
    "The type of ND Range must be an OpTypeStruct whose members are as described by the Result Type of OpBuildNDRange."
  private val paramQuote =
    "Param is the first parameter of the function specified by Invoke and must be a pointer to an 8-bit integer type scalar."
  private val createUserEventQuote    = "Result Type must be OpTypeDeviceEvent."
  private val isValidEventResultQuote = "Result Type must be a Boolean type."
  private val defaultQueueQuote       = "Result Type must be an OpTypeQueue."
  private val ndRangeResultQuote      =
    "Result Type must be an OpTypeStruct with the following ordered list of members, starting from the first to last:"
  private val dimensionQuote =
    "A 32-bit integer type scalar that specifies the number of dimensions in the global size and the workgroup size."
  private val workSizeQuote =
    "An OpTypeArray with 3 elements, where each element is a 32-bit integer type scalar if the addressing model is Physical32 " +
      "or a 64-bit integer type scalar if the addressing model is Physical64."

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
        ) ++
        int32ResultOpcodes.map(opcode => rule(opcode, "IdResultType", integerScalar32, int32ResultQuote)) ++
        queueOpcodes.map(opcode => rule(opcode, "Queue", queueType, queueQuote)) ++
        ndRangeOpcodes.map(opcode =>
          rule(opcode, "ND Range", ndRangeType, ndRangeQuote)
        ) ++
        invokeParameters.map((opcode, invoke, param) =>
          rule(
            opcode,
            "Param",
            all(pointerTo8BitInteger, Predicate.ArgumentMatchesFunction(invoke, param, 0)),
            paramQuote
          )
        ) ++
        Vector(
          rule(
            "OpCreateUserEvent",
            "IdResultType",
            Predicate.TypeOf(Vector(TypeClass.Opaque("OpTypeDeviceEvent"))),
            createUserEventQuote
          ),
          rule("OpIsValidEvent", "IdResultType", Predicate.TypeOf(Vector(TypeClass.Bool)), isValidEventResultQuote),
          rule(
            "OpGetDefaultQueue",
            "IdResultType",
            Predicate.TypeOf(Vector(TypeClass.Opaque("OpTypeQueue"))),
            defaultQueueQuote
          ),
          rule(
            "OpBuildNDRange",
            "IdResultType",
            Predicate.TypeOf(Vector(TypeClass.StructOf(4L, TypeClass.NonPointer))),
            ndRangeResultQuote,
            detail = "Struct"
          ),
          rule(
            "OpBuildNDRange",
            "IdResultType",
            Predicate.ResultMember(0, Vector(TypeCheck.Shape(Vector(TypeClass.Integer), Vector(1L), Vector(32L)))),
            dimensionQuote,
            detail = "Dimensions"
          ),
          rule(
            "OpBuildNDRange",
            "IdResultType",
            Predicate.All(
              Vector(1, 2, 3).map(index =>
                Predicate.ResultMember(
                  index,
                  Vector(TypeCheck.ArrayOf(Vector(TypeClass.Integer), 1L, 3L, Vector(32L, 64L)))
                )
              )
            ),
            workSizeQuote,
            detail = "WorkSizes"
          )
        ))
  )
}
