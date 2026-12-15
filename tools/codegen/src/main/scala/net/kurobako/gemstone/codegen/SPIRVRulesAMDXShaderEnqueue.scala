package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass

object SPIRVRulesAMDXShaderEnqueue {

  private def cite(opcode: String, quote: String): Citation =
    Citation.quoted(Document.ShaderEnqueue, "", opcode, quote)

  private def rule(opcode: String, operand: String, predicate: Predicate, quote: String): Rule =
    Rule(opcode, operand, predicate, cite(opcode, quote))

  private val boolType       = Predicate.TypeOf(Vector(TypeClass.Bool))
  private val uint32Scalar   = Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector(32L), -1L)
  private val payloadPointer =
    Predicate.Pointer(Vector("NodePayloadAMDX"), Vector.empty[TypeClass])

  val rules: Vector[Rule] = Vector(
    rule(
      "OpTypeNodePayloadArrayAMDX",
      "Payload Type",
      Predicate.IsType,
      "Payload Type is the type of each payload in the array."
    ),
    rule(
      "OpAllocateNodePayloadsAMDX",
      "IdResultType",
      Predicate.Pointer(
        Vector("NodePayloadAMDX"),
        Vector(TypeClass.Opaque("OpTypeNodePayloadArrayAMDX"))
      ),
      "Result Type must be an OpTypePointer to an OpTypeNodePayloadArrayAMDX in the NodePayloadAMDX storage class."
    ),
    rule(
      "OpAllocateNodePayloadsAMDX",
      "Visibility",
      Predicate.All(Vector(Predicate.ConstantInteger, Predicate.ConstantValueIn(Vector(2L, 4L)))),
      "Visibility must only be either Invocation or Workgroup."
    ),
    rule(
      "OpEnqueueNodePayloadsAMDX",
      "Payload Array",
      payloadPointer,
      "Payload Array is a pointer to a payload array that was previously allocated by OpAllocateNodePayloadsAMDX."
    ),
    rule(
      "OpNodePayloadArrayLengthAMDX",
      "IdResultType",
      uint32Scalar,
      "Result Type must be an OpTypeInt with 32-bit Width and 0 Signedness."
    ),
    rule(
      "OpNodePayloadArrayLengthAMDX",
      "Payload Array",
      payloadPointer,
      "Payload Array is a pointer to a payload array previously allocated by OpAllocateNodePayloadsAMDX, or " +
        "declared via OpVariable in the NodePayloadAMDX storage class as an input."
    ),
    rule(
      "OpIsNodePayloadValidAMDX",
      "IdResultType",
      boolType,
      "Result Type must be OpTypeBool."
    ),
    rule(
      "OpIsNodePayloadValidAMDX",
      "Payload Type",
      Predicate.TypeOf(Vector(TypeClass.Opaque("OpTypeNodePayloadArrayAMDX"))),
      "Payload Type must be an OpTypeNodePayloadArrayAMDX declaration."
    ),
    rule(
      "OpFinishWritingNodePayloadAMDX",
      "IdResultType",
      boolType,
      "Result Type must be OpTypeBool."
    ),
    rule(
      "OpFinishWritingNodePayloadAMDX",
      "Payload",
      payloadPointer,
      "Payload must be the result of an OpVariable in the NodePayloadAMDX storage class."
    )
  )
}
