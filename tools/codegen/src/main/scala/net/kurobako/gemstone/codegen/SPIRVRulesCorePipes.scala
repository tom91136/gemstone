package net.kurobako.gemstone.codegen

import net.kurobako.gemstone.codegen.SPIRVRules.Citation
import net.kurobako.gemstone.codegen.SPIRVRules.Document
import net.kurobako.gemstone.codegen.SPIRVRules.Predicate
import net.kurobako.gemstone.codegen.SPIRVRules.Rule
import net.kurobako.gemstone.codegen.SPIRVRules.TypeClass

object SPIRVRulesCorePipes {

  private val pipeInstructions = "3.3.23 Pipe Instructions"

  private def cite(opcode: String, quote: String): Citation =
    Citation.core(pipeInstructions, opcode, quote)

  private def rule(opcode: String, operand: String, predicate: Predicate, quote: String): Rule =
    Rule(opcode, operand, predicate, cite(opcode, quote))

  private val integerScalar32 =
    Predicate.Shape(Vector(TypeClass.Integer), Vector(1L), Vector(32L), -1L)

  private val genericPointer =
    Predicate.Pointer(Vector("Generic"), Vector.empty)

  private val integerResultQuote         = "Result Type must be a 32-bit integer type scalar."
  private val unsignedIntegerResultQuote =
    "Result Type must be a 32-bit integer type scalar, which should be treated as an unsigned value."
  private val genericPointerQuote = "Pointer must have a type of OpTypePointer with Storage Class Generic."
  private val packetSizeQuote     =
    "Packet Size must be a 32-bit integer type scalar that represents the size in bytes of each packet in the pipe."
  private val packetAlignmentQuote =
    "Packet Alignment must be a 32-bit integer type scalar that represents the alignment in bytes of each packet in the pipe."
  private val indexQuote =
    "Index must be a 32-bit integer type scalar, which is treated as an unsigned value."
  private val numPacketsQuote =
    "Num Packets must be a 32-bit integer type scalar, which is treated as an unsigned value."
  private val numPacketsWriteQuote =
    "Num Packets must be a 32-bit OpTypeInt which is treated as an unsigned value."

  private val integerResultOpcodes = Vector(
    "OpReadPipe",
    "OpWritePipe",
    "OpReservedReadPipe",
    "OpReservedWritePipe"
  )

  private val readOnlyPipeOpcodes = Vector(
    "OpReadPipe",
    "OpReservedReadPipe",
    "OpReserveReadPipePackets",
    "OpCommitReadPipe",
    "OpGroupReserveReadPipePackets",
    "OpGroupCommitReadPipe"
  )

  private val writeOnlyPipeOpcodes = Vector(
    "OpWritePipe",
    "OpReservedWritePipe",
    "OpReserveWritePipePackets",
    "OpCommitWritePipe",
    "OpGroupReserveWritePipePackets",
    "OpGroupCommitWritePipe"
  )

  private val readWritePipeOpcodes = Vector("OpGetNumPipePackets", "OpGetMaxPipePackets")

  private val reserveIdOpcodes = Vector(
    "OpReservedReadPipe",
    "OpReservedWritePipe",
    "OpCommitReadPipe",
    "OpCommitWritePipe",
    "OpGroupCommitReadPipe",
    "OpGroupCommitWritePipe",
    "OpIsValidReserveId"
  )

  private val pipeType      = Predicate.ValueOf(Vector(TypeClass.Opaque("OpTypePipe")))
  private val reserveIdType = Predicate.ValueOf(Vector(TypeClass.Opaque("OpTypeReserveId")))

  private val readOnlyPipeQuote  = "Pipe must have a type of OpTypePipe with ReadOnly access qualifier."
  private val writeOnlyPipeQuote = "Pipe must have a type of OpTypePipe with WriteOnly access qualifier."
  private val readWritePipeQuote = "Pipe must have a type of OpTypePipe with ReadOnly or WriteOnly access qualifier."
  private val reserveIdQuote     = "Reserve Id must have a type of OpTypeReserveId."

  private val unsignedIntegerResultOpcodes = Vector("OpGetNumPipePackets", "OpGetMaxPipePackets")

  private val reserveIdResultOpcodes = Vector(
    "OpReserveReadPipePackets",
    "OpReserveWritePipePackets",
    "OpGroupReserveReadPipePackets",
    "OpGroupReserveWritePipePackets"
  )

  private val reserveIdResultQuote   = "Result Type must be an OpTypeReserveId."
  private val pipeStorageResultQuote = "Result Type must be OpTypePipeStorage."
  private val pipeResultQuote        = "Result Type must be OpTypePipe."

  private val pointerOpcodes = Vector("OpReadPipe", "OpWritePipe", "OpReservedReadPipe", "OpReservedWritePipe")

  private val packetOpcodes = Vector(
    "OpReadPipe",
    "OpWritePipe",
    "OpReservedReadPipe",
    "OpReservedWritePipe",
    "OpReserveReadPipePackets",
    "OpReserveWritePipePackets",
    "OpCommitReadPipe",
    "OpCommitWritePipe",
    "OpGetNumPipePackets",
    "OpGetMaxPipePackets",
    "OpGroupReserveReadPipePackets",
    "OpGroupReserveWritePipePackets",
    "OpGroupCommitReadPipe",
    "OpGroupCommitWritePipe"
  )

  private def blockingRule(opcode: String, operand: String, predicate: Predicate, quote: String): Rule =
    Rule(opcode, operand, predicate, Citation.quoted(Document.BlockingPipes, "", "", quote))

  private val blockingPointerQuote =
    "Pointer must have a type of OpTypePointer with the same data type as Pipe and a Generic Storage Class."

  private val blockingPacketAlignmentQuote =
    "Packet Alignment must be a 32-bit integer type scalar that presents the alignment in bytes of each packet in the pipe."

  private val blockingFamilies: Vector[(String, Vector[Rule])] = Vector(
    "blockingPipes" ->
      (Vector(
        blockingRule("OpReadPipeBlockingALTERA", "Pipe", pipeType, readOnlyPipeQuote),
        blockingRule("OpWritePipeBlockingALTERA", "Pipe", pipeType, writeOnlyPipeQuote),
        blockingRule("OpReadPipeBlockingALTERA", "Pointer", genericPointer, blockingPointerQuote),
        blockingRule("OpWritePipeBlockingALTERA", "Pointer", genericPointer, blockingPointerQuote),
        blockingRule("OpReadPipeBlockingALTERA", "Packet Size", integerScalar32, packetSizeQuote),
        blockingRule("OpWritePipeBlockingALTERA", "Packet Size", integerScalar32, packetSizeQuote),
        blockingRule("OpReadPipeBlockingALTERA", "Packet Alignment", integerScalar32, blockingPacketAlignmentQuote),
        blockingRule("OpWritePipeBlockingALTERA", "Packet Alignment", integerScalar32, blockingPacketAlignmentQuote)
      ))
  )

  val families: Vector[(String, Vector[Rule])] = blockingFamilies ++ Vector(
    "corePipes" ->
      (integerResultOpcodes.map(opcode => rule(opcode, "IdResultType", integerScalar32, integerResultQuote)) ++
        unsignedIntegerResultOpcodes.map(opcode =>
          rule(opcode, "IdResultType", integerScalar32, unsignedIntegerResultQuote)
        ) ++
        Vector(
          rule(
            "OpIsValidReserveId",
            "IdResultType",
            Predicate.TypeOf(Vector(TypeClass.Bool)),
            "Result Type must be a Boolean type."
          )
        ) ++
        reserveIdResultOpcodes.map(opcode =>
          rule(
            opcode,
            "IdResultType",
            Predicate.TypeOf(Vector(TypeClass.Opaque("OpTypeReserveId"))),
            reserveIdResultQuote
          )
        ) ++
        Vector(
          rule(
            "OpConstantPipeStorage",
            "IdResultType",
            Predicate.TypeOf(Vector(TypeClass.Opaque("OpTypePipeStorage"))),
            pipeStorageResultQuote
          ),
          rule(
            "OpCreatePipeFromPipeStorage",
            "IdResultType",
            Predicate.TypeOf(Vector(TypeClass.Opaque("OpTypePipe"))),
            pipeResultQuote
          )
        ) ++
        pointerOpcodes.map(opcode => rule(opcode, "Pointer", genericPointer, genericPointerQuote)) ++
        readOnlyPipeOpcodes.map(opcode => rule(opcode, "Pipe", pipeType, readOnlyPipeQuote)) ++
        writeOnlyPipeOpcodes.map(opcode => rule(opcode, "Pipe", pipeType, writeOnlyPipeQuote)) ++
        readWritePipeOpcodes.map(opcode => rule(opcode, "Pipe", pipeType, readWritePipeQuote)) ++
        reserveIdOpcodes.map(opcode => rule(opcode, "Reserve Id", reserveIdType, reserveIdQuote)) ++
        packetOpcodes.flatMap(opcode =>
          Vector(
            rule(opcode, "Packet Size", integerScalar32, packetSizeQuote),
            rule(opcode, "Packet Alignment", integerScalar32, packetAlignmentQuote)
          )
        ) ++
        Vector(
          rule("OpReservedReadPipe", "Index", integerScalar32, indexQuote),
          rule("OpReservedWritePipe", "Index", integerScalar32, indexQuote),
          rule("OpReserveReadPipePackets", "Num Packets", integerScalar32, numPacketsQuote),
          rule("OpReserveWritePipePackets", "Num Packets", integerScalar32, numPacketsWriteQuote),
          rule("OpGroupReserveReadPipePackets", "Num Packets", integerScalar32, numPacketsQuote),
          rule("OpGroupReserveWritePipePackets", "Num Packets", integerScalar32, numPacketsQuote)
        )),
    "corePipeStorage" -> Vector(
      rule(
        "OpCreatePipeFromPipeStorage",
        "Pipe Storage",
        Predicate.ValueOf(Vector(TypeClass.Opaque("OpTypePipeStorage"))),
        "Pipe Storage must be a pipe-storage object created from OpConstantPipeStorage."
      )
    )
  )
}
