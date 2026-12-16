package net.kurobako.gemstone.isa.spirv

import assembly.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.testing.*

object CoreRuleCases {
  final case class Break(expected: Vector[String], opcode: String, index: Int, value: String)

  private def breaks(suffix: String, at: Int, value: String, opcodes: String*): Vector[Break] =
    opcodes.toVector.map(opcode => Break(Vector(s"$opcode.$suffix"), opcode, at, value))

  private def paired(suffix: String, other: String, at: Int, value: String, opcodes: String*): Vector[Break] =
    opcodes.toVector.map(opcode => Break(Vector(s"$opcode.$suffix", s"$opcode.$other"), opcode, at, value))

  val breaks: Vector[Break] =
    breaks(
      "IdResultType",
      0,
      "%bool",
      "OpReadPipe",
      "OpWritePipe",
      "OpReservedReadPipe",
      "OpReservedWritePipe",
      "OpGetNumPipePackets",
      "OpGetMaxPipePackets"
    ) ++
      breaks("IdResultType", 0, "%int", "OpIsValidReserveId") ++
      breaks("Pointer", 3, "%wgval", "OpReadPipe", "OpWritePipe") ++
      breaks("Pointer", 5, "%wgval", "OpReservedReadPipe", "OpReservedWritePipe") ++
      breaks(
        "PacketSize",
        4,
        "%fval",
        "OpReadPipe",
        "OpWritePipe",
        "OpReserveReadPipePackets",
        "OpReserveWritePipePackets"
      ) ++
      breaks("PacketSize", 6, "%fval", "OpReservedReadPipe", "OpReservedWritePipe") ++
      breaks("PacketSize", 2, "%fval", "OpCommitReadPipe", "OpCommitWritePipe") ++
      breaks(
        "PacketSize",
        3,
        "%fval",
        "OpGetNumPipePackets",
        "OpGetMaxPipePackets",
        "OpGroupCommitReadPipe",
        "OpGroupCommitWritePipe"
      ) ++
      breaks("PacketSize", 5, "%fval", "OpGroupReserveReadPipePackets", "OpGroupReserveWritePipePackets") ++
      breaks(
        "PacketAlignment",
        5,
        "%fval",
        "OpReadPipe",
        "OpWritePipe",
        "OpReserveReadPipePackets",
        "OpReserveWritePipePackets"
      ) ++
      breaks("PacketAlignment", 7, "%fval", "OpReservedReadPipe", "OpReservedWritePipe") ++
      breaks("PacketAlignment", 3, "%fval", "OpCommitReadPipe", "OpCommitWritePipe") ++
      breaks(
        "PacketAlignment",
        4,
        "%fval",
        "OpGetNumPipePackets",
        "OpGetMaxPipePackets",
        "OpGroupCommitReadPipe",
        "OpGroupCommitWritePipe"
      ) ++
      breaks("PacketAlignment", 6, "%fval", "OpGroupReserveReadPipePackets", "OpGroupReserveWritePipePackets") ++
      breaks("Index", 4, "%fval", "OpReservedReadPipe", "OpReservedWritePipe") ++
      breaks("NumPackets", 3, "%fval", "OpReserveReadPipePackets", "OpReserveWritePipePackets") ++
      breaks("NumPackets", 4, "%fval", "OpGroupReserveReadPipePackets", "OpGroupReserveWritePipePackets") ++
      breaks("PipeStorage", 2, "%pipe", "OpCreatePipeFromPipeStorage") ++
      breaks(
        "IdResultType",
        0,
        "%int",
        "OpReserveReadPipePackets",
        "OpReserveWritePipePackets",
        "OpGroupReserveReadPipePackets",
        "OpGroupReserveWritePipePackets"
      ) ++
      breaks("IdResultType", 0, "%int", "OpConstantPipeStorage", "OpCreatePipeFromPipeStorage") ++
      breaks("NumEvents", 3, "%fval", "OpEnqueueMarker") ++
      breaks("NumEvents", 5, "%fval", "OpEnqueueKernel") ++
      breaks("Flags", 3, "%fval", "OpEnqueueKernel") ++ breaks("Flags", 3, "%v2ival", "OpEnqueueKernel") ++
      breaks("Invoke", 8, "%one", "OpEnqueueKernel") ++
      breaks("Invoke", 3, "%one", "OpGetKernelNDrangeSubGroupCount", "OpGetKernelNDrangeMaxSubGroupSize") ++
      breaks("Invoke", 2, "%one", "OpGetKernelWorkGroupSize", "OpGetKernelPreferredWorkGroupSizeMultiple") ++
      breaks("ParamSize", 10, "%fval", "OpEnqueueKernel") ++
      breaks("ParamSize", 5, "%fval", "OpGetKernelNDrangeSubGroupCount", "OpGetKernelNDrangeMaxSubGroupSize") ++
      breaks("ParamSize", 4, "%fval", "OpGetKernelWorkGroupSize", "OpGetKernelPreferredWorkGroupSizeMultiple") ++
      breaks("ParamAlign", 11, "%fval", "OpEnqueueKernel") ++
      breaks("ParamAlign", 6, "%fval", "OpGetKernelNDrangeSubGroupCount", "OpGetKernelNDrangeMaxSubGroupSize") ++
      breaks("ParamAlign", 5, "%fval", "OpGetKernelWorkGroupSize", "OpGetKernelPreferredWorkGroupSizeMultiple") ++
      breaks("Status", 1, "%fval", "OpSetUserEventStatus") ++
      breaks("ProfilingInfo", 1, "%fval", "OpCaptureEventProfilingInfo") ++
      breaks("ProfilingInfo", 1, "%v2ival", "OpCaptureEventProfilingInfo") ++
      breaks("LocalWorkSize", 3, "%fval", "OpBuildNDRange") ++
      breaks("GlobalWorkOffset", 4, "%fval", "OpBuildNDRange") ++
      breaks("IdResultType", 0, "%float", "OpGetKernelLocalSizeForSubgroupCount", "OpGetKernelMaxNumSubgroups") ++
      breaks("SubgroupCount", 2, "%fval", "OpGetKernelLocalSizeForSubgroupCount") ++
      breaks("Invoke", 3, "%one", "OpGetKernelLocalSizeForSubgroupCount") ++
      breaks("Invoke", 2, "%one", "OpGetKernelMaxNumSubgroups") ++
      breaks("ParamSize", 5, "%fval", "OpGetKernelLocalSizeForSubgroupCount") ++
      breaks("ParamSize", 4, "%fval", "OpGetKernelMaxNumSubgroups") ++
      breaks("ParamAlign", 6, "%fval", "OpGetKernelLocalSizeForSubgroupCount") ++
      breaks("ParamAlign", 5, "%fval", "OpGetKernelMaxNumSubgroups") ++
      breaks("IdResultType", 0, "%float", "OpArrayLength") ++
      breaks("Structure", 2, "%one", "OpArrayLength") ++
      paired("IdResultType", "P", 0, "%int", "OpDPdx", "OpDPdy", "OpFwidth") ++
      breaks("P", 2, "%one", "OpDPdx", "OpDPdy", "OpFwidth") ++
      breaks("Source", 4, "%wgfloatvar", "OpGroupAsyncCopy") ++
      breaks("Event", 7, "%one", "OpGroupAsyncCopy") ++
      breaks("EventsList", 2, "%one", "OpGroupWaitEvents") ++
      breaks("Targets", 1, "%int", "OpGroupMemberDecorate") ++
      breaks("Pipe", 2, "%one", "OpReadPipe", "OpWritePipe", "OpReservedReadPipe", "OpReservedWritePipe") ++
      breaks("Pipe", 0, "%one", "OpReadPipeBlockingALTERA", "OpWritePipeBlockingALTERA") ++
      breaks("Pointer", 1, "%wgval", "OpReadPipeBlockingALTERA", "OpWritePipeBlockingALTERA") ++
      breaks("PacketSize", 2, "%fval", "OpReadPipeBlockingALTERA", "OpWritePipeBlockingALTERA") ++
      breaks("PacketAlignment", 3, "%fval", "OpReadPipeBlockingALTERA", "OpWritePipeBlockingALTERA") ++
      breaks("IdResultType", 0, "%int", "OpTaskSequenceCreateALTERA") ++
      breaks("Function", 2, "%one", "OpTaskSequenceCreateALTERA") ++
      breaks("Sequence", 0, "%one", "OpTaskSequenceAsyncALTERA", "OpTaskSequenceReleaseALTERA") ++
      breaks("Sequence", 2, "%one", "OpTaskSequenceGetALTERA") ++
      breaks(
        "Pipe",
        2,
        "%one",
        "OpReserveReadPipePackets",
        "OpReserveWritePipePackets",
        "OpGetNumPipePackets",
        "OpGetMaxPipePackets"
      ) ++
      breaks("Pipe", 0, "%one", "OpCommitReadPipe", "OpCommitWritePipe") ++
      breaks("Pipe", 3, "%one", "OpGroupReserveReadPipePackets", "OpGroupReserveWritePipePackets") ++
      breaks("Pipe", 1, "%one", "OpGroupCommitReadPipe", "OpGroupCommitWritePipe") ++
      breaks("ReserveId", 3, "%one", "OpReservedReadPipe", "OpReservedWritePipe") ++
      breaks("ReserveId", 1, "%one", "OpCommitReadPipe", "OpCommitWritePipe") ++
      breaks("ReserveId", 2, "%one", "OpGroupCommitReadPipe", "OpGroupCommitWritePipe", "OpIsValidReserveId") ++
      breaks("WaitEvents", 4, "%one", "OpEnqueueMarker") ++
      breaks("WaitEvents", 6, "%one", "OpEnqueueKernel") ++
      breaks("RetEvent", 5, "%one", "OpEnqueueMarker") ++
      breaks("RetEvent", 7, "%one", "OpEnqueueKernel") ++
      breaks("Event", 0, "%one", "OpSetUserEventStatus", "OpCaptureEventProfilingInfo") ++
      breaks("Event", 2, "%one", "OpIsValidEvent") ++
      breaks("Value", 2, "%one", "OpCaptureEventProfilingInfo") ++
      breaks(
        "IdResultType",
        0,
        "%bool",
        "OpEnqueueMarker",
        "OpEnqueueKernel",
        "OpGetKernelNDrangeSubGroupCount",
        "OpGetKernelNDrangeMaxSubGroupSize",
        "OpGetKernelWorkGroupSize",
        "OpGetKernelPreferredWorkGroupSizeMultiple"
      ) ++
      breaks("Queue", 2, "%one", "OpEnqueueMarker", "OpEnqueueKernel") ++
      breaks("NDRange", 4, "%one", "OpEnqueueKernel") ++
      breaks("NDRange", 2, "%one", "OpGetKernelNDrangeSubGroupCount", "OpGetKernelNDrangeMaxSubGroupSize") ++
      breaks("Param", 9, "%one", "OpEnqueueKernel") ++
      breaks(
        "Param",
        4,
        "%one",
        "OpGetKernelNDrangeSubGroupCount",
        "OpGetKernelNDrangeMaxSubGroupSize",
        "OpGetKernelLocalSizeForSubgroupCount"
      ) ++
      breaks(
        "Param",
        3,
        "%one",
        "OpGetKernelWorkGroupSize",
        "OpGetKernelPreferredWorkGroupSizeMultiple",
        "OpGetKernelMaxNumSubgroups"
      ) ++
      breaks("IdResultType", 0, "%int", "OpCreateUserEvent", "OpIsValidEvent", "OpGetDefaultQueue") ++
      breaks("PayloadType", 1, "%one", "OpTypeNodePayloadArrayAMDX") ++
      breaks("IdResultType", 0, "%int", "OpAllocateNodePayloadsAMDX") ++
      breaks("Visibility", 2, "%one", "OpAllocateNodePayloadsAMDX") ++
      breaks("PayloadArray", 0, "%one", "OpEnqueueNodePayloadsAMDX") ++
      breaks("IdResultType", 0, "%bool", "OpNodePayloadArrayLengthAMDX") ++
      breaks("PayloadArray", 2, "%one", "OpNodePayloadArrayLengthAMDX") ++
      breaks("IdResultType", 0, "%int", "OpIsNodePayloadValidAMDX") ++
      breaks("PayloadType", 2, "%int", "OpIsNodePayloadValidAMDX") ++
      breaks("IdResultType", 0, "%int", "OpFinishWritingNodePayloadAMDX") ++
      breaks("Payload", 2, "%one", "OpFinishWritingNodePayloadAMDX")

  val owned: Set[String] = Set(
    "OpTypeArray.Length",
    "OpTypeFunction.ParameterType",
    "OpTypeForwardPointer.PointerType",
    "OpTypeForwardPointer.PointerType.StorageClass",
    "OpSource.File",
    "OpLine.File",
    "OpMemberName.Type",
    "OpExtInst.Set",
    "OpGroupDecorate.DecorationGroup",
    "OpGroupDecorate.Targets",
    "OpGroupMemberDecorate.DecorationGroup",
    "OpMemberDecorate.StructureType",
    "OpMemberDecorateString.StructType",
    "OpDecorateId.Target",
    "OpDecorateString.Target",
    "OpDecorate.Decoration.ExtraOperands",
    "OpDecorateId.Decoration.ExtraOperands",
    "OpDecorateString.Decoration.Parameters",
    "OpMemberDecorateString.Decoration.Parameters",
    "OpEntryPoint.EntryPointFunction",
    "OpEntryPoint.InterfaceVariable",
    "OpExecutionMode.EntryPoint",
    "OpExecutionModeId.EntryPoint",
    "OpDPdxFine.P",
    "OpDPdyFine.P",
    "OpDPdxCoarse.P",
    "OpDPdyCoarse.P",
    "OpFwidthFine.P",
    "OpFwidthCoarse.P",
    "OpEmitStreamVertex.Stream",
    "OpEndStreamPrimitive.Stream",
    "OpNamedBarrierInitialize.SubgroupCount",
    "OpMemoryNamedBarrier.NamedBarrier",
    "OpConstantSampler.Param",
    "OpTranspose.Matrix.Type",
    "OpTranspose.Matrix.Component",
    "OpGenericPtrMemSemantics.Pointer",
    "OpGroupAsyncCopy.Destination",
    "OpGroupAsyncCopy.NumElements.Width",
    "OpGroupAsyncCopy.Stride.Width",
    "OpGroupWaitEvents.NumEvents",
    "OpLifetimeStart.Pointer",
    "OpLifetimeStop.Pointer",
    "OpPtrDiff.Operand1",
    "OpPtrDiff.Operand2",
    "OpSizeOf.Pointer"
  ) ++ breaks.flatMap(_.expected) ++ Set(
    "OpExecutionMode.Mode",
    "OpExecutionModeId.Mode",
    "OpBuildNDRange.IdResultType.Struct",
    "OpBuildNDRange.IdResultType.Dimensions",
    "OpBuildNDRange.IdResultType.WorkSizes"
  )
}

class CoreRuleCoverageSuite extends Suite {

  private case class Witness(prefix: String, opcode: String, operands: Vector[String], suffix: String) {
    def text(values: Vector[String]): String = {
      val name          = opcode.refine[NonEmpty[String]].fold(_ => fail(s"unknown opcode $opcode"), identity)
      val shapes        = Instruction.definitionsFor(name).head.shapes
      val hasResultType = shapes.headOption.exists(_.kind == OperandKind.IdResultType)
      val hasResult     = shapes.lift(if (hasResultType) 1 else 0).exists(_.kind == OperandKind.IdResult)
      val instruction   =
        if (hasResultType && hasResult) s"${values(1)} = $opcode ${values(0)} ${values.drop(2).mkString(" ")}"
        else if (hasResult) s"${values(0)} = $opcode ${values.drop(1).mkString(" ")}"
        else s"$opcode ${values.mkString(" ")}"
      s"$prefix$instruction$suffix"
    }
  }

  private case class Case(opcode: String, changes: Vector[(Int, String)], expected: Vector[String]) {
    def this(rule: String, opcode: String, index: Int, breaking: String) =
      this(opcode, Vector(index -> breaking), Vector(rule))
  }

  private val base =
    """%void = OpTypeVoid
      |%bool = OpTypeBool
      |%int = OpTypeInt 32 0
      |%float = OpTypeFloat 32
      |%fn = OpTypeFunction %void
      |%one = OpConstant %int 1
      |%fval = OpConstant %float 1.0
      |%undef = OpUndef %int
      |%struct = OpTypeStruct %int
      |%intptr = OpTypePointer CrossWorkgroup %int
      |""".stripMargin

  private val groupBase = base + "%group = OpDecorationGroup\n"

  private val functionBase =
    base +
      """%uptr = OpTypePointer UniformConstant %int
        |%uvar = OpVariable %uptr UniformConstant
        |%ptr = OpTypePointer Function %int
        |%main = OpFunction %void None %fn
        |%entry = OpLabel
        |%fvar = OpVariable %ptr Function
        |OpReturn
        |OpFunctionEnd
        |%other = OpFunction %void None %fn
        |%otherEntry = OpLabel
        |OpReturn
        |OpFunctionEnd
        |""".stripMargin

  private val entryBase = functionBase + "OpEntryPoint GLCompute %main \"main\" %uvar\n"

  private val smallBase =
    base +
      """%v2f = OpTypeVector %float 2
        |%v3f = OpTypeVector %float 3
        |%v3i = OpTypeVector %int 3
        |%m23 = OpTypeMatrix %v2f 3
        |%m32 = OpTypeMatrix %v3f 2
        |%m32i = OpTypeMatrix %v3i 2
        |%nb = OpTypeNamedBarrier
        |%sampler = OpTypeSampler
        |%barval = OpNamedBarrierInitialize %nb %one
        |%sem = OpConstant %int 2
        |%matval = OpUndef %m23
        |%matvali = OpUndef %m32i
        |%vecval = OpUndef %v3f
        |%main = OpFunction %void None %fn
        |%entry = OpLabel
        |""".stripMargin

  private val smallTail = "\nOpReturn\nOpFunctionEnd\n"

  private val lineBase =
    "%file = OpString \"file\"\n" + base +
      """%main = OpFunction %void None %fn
        |%entry = OpLabel
        |""".stripMargin

  private val lineTail = "\nOpReturn\nOpFunctionEnd\n"

  private val kernelBase =
    base +
      """%genptr = OpTypePointer Generic %int
        |%genval = OpUndef %genptr
        |%event = OpTypeEvent
        |%eventval = OpConstantNull %event
        |%evptr = OpTypePointer Private %event
        |%evvar = OpVariable %evptr Private
        |%wgptr = OpTypePointer Workgroup %int
        |%wgvar = OpVariable %wgptr Workgroup
        |%wgfloat = OpTypePointer Workgroup %float
        |%wgfloatvar = OpVariable %wgfloat Workgroup
        |%cptr = OpTypePointer CrossWorkgroup %int
        |%cvar = OpVariable %cptr CrossWorkgroup
        |%privptr = OpTypePointer Private %int
        |%privvar = OpVariable %privptr Private
        |%scope2 = OpConstant %int 2
        |%main = OpFunction %void None %fn
        |%entry = OpLabel
        |%var = OpVariable %ptr Function
        |""".stripMargin

  private val kernelTail = "\nOpReturn\nOpFunctionEnd\n"

  private val addressBase =
    base +
      """%pp = OpTypePointer Function %int
        |%p1 = OpUndef %pp
        |%p2 = OpUndef %pp
        |%p3 = OpUndef %intptr
        |""".stripMargin

  private val pipeBase =
    base +
      """%scope2 = OpConstant %int 2
        |%pipe = OpTypePipe ReadOnly
        |%wpipe = OpTypePipe WriteOnly
        |%rid = OpTypeReserveId
        |%pst = OpTypePipeStorage
        |%psptr = OpTypePointer UniformConstant %pst
        |%psvar = OpVariable %psptr UniformConstant
        |%psloaded = OpLoad %pst %psvar
        |%genptr = OpTypePointer Generic %int
        |%genval = OpUndef %genptr
        |%wgptr = OpTypePointer Workgroup %int
        |%wgval = OpUndef %wgptr
        |""".stripMargin

  private val taskBase =
    base +
      """%seq_t = OpTypeTaskSequenceALTERA
        |%seqval = OpUndef %seq_t
        |%taskmain = OpFunction %void None %fn
        |%taskentry = OpLabel
        |OpReturn
        |OpFunctionEnd
        |""".stripMargin

  private val deviceBase =
    base +
      """%v2i = OpTypeVector %int 2
        |%v2ival = OpUndef %v2i
        |%queue = OpTypeQueue
        |%qptr = OpTypePointer Private %queue
        |%qvar = OpVariable %qptr Private
        |%qval = OpUndef %queue
        |%event = OpTypeDeviceEvent
        |%evptr = OpTypePointer Private %event
        |%evvar = OpVariable %evptr Private
        |%evval = OpUndef %event
        |%char = OpTypeInt 8 0
        |%cwchar = OpTypePointer CrossWorkgroup %char
        |%cwcharval = OpUndef %cwchar
        |%three = OpConstant %int 3
        |%garr = OpTypeArray %int %three
        |%nd = OpTypeStruct %int %garr %garr %garr
        |%ndval = OpUndef %nd
        |%ndfloat = OpTypeStruct %float %garr %garr %garr
        |%ndshort = OpTypeStruct %int %int %garr %garr
        |%cwptr = OpTypePointer CrossWorkgroup %int
        |%cwval = OpUndef %cwptr
        |%kfn = OpTypeFunction %void %cwchar
        |%kern = OpFunction %void None %kfn
        |%kparam = OpFunctionParameter %cwchar
        |%klabel = OpLabel
        |OpReturn
        |OpFunctionEnd
        |%main = OpFunction %void None %fn
        |%entry = OpLabel
        |""".stripMargin

  private val deviceTail = "\nOpReturn\nOpFunctionEnd\n"

  private val workGraphBase =
    base +
      """%payload = OpTypeStruct %int
        |%payload_array = OpTypeNodePayloadArrayAMDX %payload
        |%paptr = OpTypePointer NodePayloadAMDX %payload_array
        |%ppptr = OpTypePointer NodePayloadAMDX %int
        |%pavar = OpVariable %paptr NodePayloadAMDX
        |%scope2 = OpConstant %int 2
        |%main = OpFunction %void None %fn
        |%entry = OpLabel
        |""".stripMargin

  private val workGraphTail = deviceTail

  private val subgroupBase =
    base +
      """%char = OpTypeInt 8 0
        |%cwchar = OpTypePointer CrossWorkgroup %char
        |%cwcharval = OpUndef %cwchar
        |%kfn = OpTypeFunction %void %cwchar
        |%kern = OpFunction %void None %kfn
        |%kparam = OpFunctionParameter %cwchar
        |%klabel = OpLabel
        |OpReturn
        |OpFunctionEnd
        |%main = OpFunction %void None %fn
        |%entry = OpLabel
        |""".stripMargin

  private val subgroupTail = deviceTail

  private val shaderBase =
    base +
      """%long = OpTypeInt 64 0
        |%iptr = OpTypePointer Function %struct
        |%ptrval = OpUndef %iptr
        |%main = OpFunction %void None %fn
        |%entry = OpLabel
        |""".stripMargin

  private val shaderTail = deviceTail

  private val witnesses: Map[String, Witness] = Map(
    "OpTypeArray"          -> Witness(base, "OpTypeArray", Vector("%arr", "%int", "%one"), ""),
    "OpTypeFunction"       -> Witness(base, "OpTypeFunction", Vector("%fn2", "%void", "%struct"), ""),
    "OpTypeForwardPointer" ->
      Witness(
        base,
        "OpTypeForwardPointer",
        Vector("%cross", "CrossWorkgroup"),
        "\n%cross = OpTypePointer CrossWorkgroup %struct"
      ),
    "OpSource" ->
      Witness(
        "%glsl = OpExtInstImport \"GLSL.std.450\"\n%file = OpString \"file\"\n",
        "OpSource",
        Vector("GLSL", "450", "%file", "\"source\""),
        "\n" + base
      ),
    "OpLine"       -> Witness(lineBase, "OpLine", Vector("%file", "0", "0"), lineTail),
    "OpMemberName" ->
      Witness("", "OpMemberName", Vector("%struct", "0", "\"member\""), "\n" + base),
    "OpExtInst" ->
      Witness(
        "%glsl = OpExtInstImport \"GLSL.std.450\"\n" + base,
        "OpExtInst",
        Vector("%float", "%r", "%glsl", "1", "%fval"),
        ""
      ),
    "OpGroupDecorate"        -> Witness(groupBase, "OpGroupDecorate", Vector("%group", "%int"), ""),
    "OpGroupMemberDecorate"  -> Witness(groupBase, "OpGroupMemberDecorate", Vector("%group", "%struct", "0"), ""),
    "OpMemberDecorate"       -> Witness(base, "OpMemberDecorate", Vector("%struct", "0", "RelaxedPrecision"), ""),
    "OpDecorate"             -> Witness(base, "OpDecorate", Vector("%int", "SpecId", "1"), ""),
    "OpMemberDecorateString" ->
      Witness(base, "OpMemberDecorateString", Vector("%struct", "0", "UserSemantic", "\"x\""), ""),
    "OpDecorateId"     -> Witness(groupBase, "OpDecorateId", Vector("%int", "AlignmentId", "%one"), ""),
    "OpDecorateString" -> Witness(groupBase, "OpDecorateString", Vector("%int", "UserSemantic", "\"x\""), ""),
    "OpEntryPoint"     -> Witness(functionBase, "OpEntryPoint", Vector("GLCompute", "%main", "\"main\"", "%uvar"), ""),
    "OpExecutionMode"  ->
      Witness(entryBase, "OpExecutionMode", Vector("%main", "LocalSize", "1", "1", "1"), ""),
    "OpExecutionModeId" ->
      Witness(entryBase, "OpExecutionModeId", Vector("%main", "LocalSizeId", "%one", "%one", "%one"), ""),
    "OpDPdxFine"         -> Witness(smallBase, "OpDPdxFine", Vector("%float", "%d", "%fval"), smallTail),
    "OpDPdyFine"         -> Witness(smallBase, "OpDPdyFine", Vector("%float", "%d", "%fval"), smallTail),
    "OpDPdxCoarse"       -> Witness(smallBase, "OpDPdxCoarse", Vector("%float", "%d", "%fval"), smallTail),
    "OpDPdyCoarse"       -> Witness(smallBase, "OpDPdyCoarse", Vector("%float", "%d", "%fval"), smallTail),
    "OpFwidthFine"       -> Witness(smallBase, "OpFwidthFine", Vector("%float", "%d", "%fval"), smallTail),
    "OpFwidthCoarse"     -> Witness(smallBase, "OpFwidthCoarse", Vector("%float", "%d", "%fval"), smallTail),
    "OpEmitStreamVertex" ->
      Witness(smallBase, "OpEmitStreamVertex", Vector("%one"), smallTail),
    "OpEndStreamPrimitive" ->
      Witness(smallBase, "OpEndStreamPrimitive", Vector("%one"), smallTail),
    "OpNamedBarrierInitialize" ->
      Witness(smallBase, "OpNamedBarrierInitialize", Vector("%nb", "%bar", "%one"), smallTail),
    "OpMemoryNamedBarrier" ->
      Witness(smallBase, "OpMemoryNamedBarrier", Vector("%barval", "%one", "%sem"), smallTail),
    "OpConstantSampler" ->
      Witness(smallBase, "OpConstantSampler", Vector("%sampler", "%s", "None", "0", "Nearest"), smallTail),
    "OpTranspose"              -> Witness(smallBase, "OpTranspose", Vector("%m32", "%t", "%matval"), smallTail),
    "OpGenericPtrMemSemantics" ->
      Witness(kernelBase, "OpGenericPtrMemSemantics", Vector("%int", "%m", "%genval"), kernelTail),
    "OpGroupAsyncCopy" ->
      Witness(
        kernelBase,
        "OpGroupAsyncCopy",
        Vector("%event", "%ev", "%scope2", "%wgvar", "%cvar", "%one", "%one", "%eventval"),
        kernelTail
      ),
    "OpGroupWaitEvents" ->
      Witness(kernelBase, "OpGroupWaitEvents", Vector("%scope2", "%one", "%evvar"), kernelTail),
    "OpLifetimeStart"            -> Witness(kernelBase, "OpLifetimeStart", Vector("%var", "0"), kernelTail),
    "OpLifetimeStop"             -> Witness(kernelBase, "OpLifetimeStop", Vector("%var", "0"), kernelTail),
    "OpPtrDiff"                  -> Witness(addressBase, "OpPtrDiff", Vector("%int", "%d", "%p1", "%p2"), ""),
    "OpSizeOf"                   -> Witness(addressBase, "OpSizeOf", Vector("%int", "%s", "%p1"), ""),
    "OpTypeNodePayloadArrayAMDX" ->
      Witness(base, "OpTypeNodePayloadArrayAMDX", Vector("%pa", "%int"), ""),
    "OpAllocateNodePayloadsAMDX" ->
      Witness(
        workGraphBase,
        "OpAllocateNodePayloadsAMDX",
        Vector("%paptr", "%r", "%scope2", "%one", "%one"),
        workGraphTail
      ),
    "OpEnqueueNodePayloadsAMDX" ->
      Witness(workGraphBase, "OpEnqueueNodePayloadsAMDX", Vector("%pavar"), workGraphTail),
    "OpNodePayloadArrayLengthAMDX" ->
      Witness(workGraphBase, "OpNodePayloadArrayLengthAMDX", Vector("%int", "%r", "%pavar"), workGraphTail),
    "OpIsNodePayloadValidAMDX" ->
      Witness(
        workGraphBase,
        "OpIsNodePayloadValidAMDX",
        Vector("%bool", "%r", "%payload_array", "%one"),
        workGraphTail
      ),
    "OpFinishWritingNodePayloadAMDX" ->
      Witness(workGraphBase, "OpFinishWritingNodePayloadAMDX", Vector("%bool", "%r", "%pavar"), workGraphTail),
    "OpLifetimeStart"          -> Witness(kernelBase, "OpLifetimeStart", Vector("%var", "0"), kernelTail),
    "OpLifetimeStop"           -> Witness(kernelBase, "OpLifetimeStop", Vector("%var", "0"), kernelTail),
    "OpPtrDiff"                -> Witness(addressBase, "OpPtrDiff", Vector("%int", "%d", "%p1", "%p2"), ""),
    "OpSizeOf"                 -> Witness(addressBase, "OpSizeOf", Vector("%int", "%s", "%p1"), ""),
    "OpReadPipeBlockingALTERA" ->
      Witness(pipeBase, "OpReadPipeBlockingALTERA", Vector("%pipe", "%genval", "%one", "%one"), ""),
    "OpWritePipeBlockingALTERA" ->
      Witness(pipeBase, "OpWritePipeBlockingALTERA", Vector("%wpipe", "%genval", "%one", "%one"), ""),
    "OpTaskSequenceCreateALTERA" ->
      Witness(
        taskBase,
        "OpTaskSequenceCreateALTERA",
        Vector("%seq_t", "%s", "%taskmain", "0", "0", "1", "1"),
        ""
      ),
    "OpTaskSequenceAsyncALTERA" ->
      Witness(taskBase, "OpTaskSequenceAsyncALTERA", Vector("%seqval", "%one"), ""),
    "OpTaskSequenceGetALTERA" ->
      Witness(taskBase, "OpTaskSequenceGetALTERA", Vector("%int", "%g", "%seqval"), ""),
    "OpTaskSequenceReleaseALTERA" ->
      Witness(taskBase, "OpTaskSequenceReleaseALTERA", Vector("%seqval"), ""),
    "OpReadPipe" ->
      Witness(pipeBase, "OpReadPipe", Vector("%int", "%r", "%pipe", "%genval", "%one", "%one"), ""),
    "OpWritePipe" ->
      Witness(pipeBase, "OpWritePipe", Vector("%int", "%r", "%wpipe", "%genval", "%one", "%one"), ""),
    "OpReservedReadPipe" ->
      Witness(
        pipeBase,
        "OpReservedReadPipe",
        Vector("%int", "%r", "%pipe", "%rid", "%one", "%genval", "%one", "%one"),
        ""
      ),
    "OpReservedWritePipe" ->
      Witness(
        pipeBase,
        "OpReservedWritePipe",
        Vector("%int", "%r", "%wpipe", "%rid", "%one", "%genval", "%one", "%one"),
        ""
      ),
    "OpReserveReadPipePackets" ->
      Witness(pipeBase, "OpReserveReadPipePackets", Vector("%rid", "%r", "%pipe", "%one", "%one", "%one"), ""),
    "OpReserveWritePipePackets" ->
      Witness(pipeBase, "OpReserveWritePipePackets", Vector("%rid", "%r", "%wpipe", "%one", "%one", "%one"), ""),
    "OpCommitReadPipe"    -> Witness(pipeBase, "OpCommitReadPipe", Vector("%pipe", "%rid", "%one", "%one"), ""),
    "OpCommitWritePipe"   -> Witness(pipeBase, "OpCommitWritePipe", Vector("%wpipe", "%rid", "%one", "%one"), ""),
    "OpGetNumPipePackets" ->
      Witness(pipeBase, "OpGetNumPipePackets", Vector("%int", "%n", "%pipe", "%one", "%one"), ""),
    "OpGetMaxPipePackets" ->
      Witness(pipeBase, "OpGetMaxPipePackets", Vector("%int", "%n", "%pipe", "%one", "%one"), ""),
    "OpGroupReserveReadPipePackets" ->
      Witness(
        pipeBase,
        "OpGroupReserveReadPipePackets",
        Vector("%rid", "%r", "%scope2", "%pipe", "%one", "%one", "%one"),
        ""
      ),
    "OpGroupReserveWritePipePackets" ->
      Witness(
        pipeBase,
        "OpGroupReserveWritePipePackets",
        Vector("%rid", "%r", "%scope2", "%wpipe", "%one", "%one", "%one"),
        ""
      ),
    "OpGroupCommitReadPipe" ->
      Witness(pipeBase, "OpGroupCommitReadPipe", Vector("%scope2", "%pipe", "%rid", "%one", "%one"), ""),
    "OpGroupCommitWritePipe" ->
      Witness(pipeBase, "OpGroupCommitWritePipe", Vector("%scope2", "%wpipe", "%rid", "%one", "%one"), ""),
    "OpIsValidReserveId" ->
      Witness(pipeBase, "OpIsValidReserveId", Vector("%bool", "%b", "%rid"), ""),
    "OpCreatePipeFromPipeStorage" ->
      Witness(pipeBase, "OpCreatePipeFromPipeStorage", Vector("%pipe", "%p", "%psloaded"), ""),
    "OpConstantPipeStorage" ->
      Witness(pipeBase, "OpConstantPipeStorage", Vector("%pst", "%ps", "1", "1", "1"), ""),
    "OpEnqueueMarker" ->
      Witness(deviceBase, "OpEnqueueMarker", Vector("%int", "%r", "%qval", "%one", "%evvar", "%evvar"), deviceTail),
    "OpEnqueueKernel" ->
      Witness(
        deviceBase,
        "OpEnqueueKernel",
        Vector(
          "%int",
          "%r",
          "%qval",
          "%one",
          "%ndval",
          "%one",
          "%evvar",
          "%evvar",
          "%kern",
          "%cwcharval",
          "%one",
          "%one",
          "%one"
        ),
        deviceTail
      ),
    "OpGetKernelNDrangeSubGroupCount" ->
      Witness(
        deviceBase,
        "OpGetKernelNDrangeSubGroupCount",
        Vector("%int", "%r", "%ndval", "%kern", "%cwcharval", "%one", "%one"),
        deviceTail
      ),
    "OpGetKernelNDrangeMaxSubGroupSize" ->
      Witness(
        deviceBase,
        "OpGetKernelNDrangeMaxSubGroupSize",
        Vector("%int", "%r", "%ndval", "%kern", "%cwcharval", "%one", "%one"),
        deviceTail
      ),
    "OpGetKernelWorkGroupSize" ->
      Witness(
        deviceBase,
        "OpGetKernelWorkGroupSize",
        Vector("%int", "%r", "%kern", "%cwcharval", "%one", "%one"),
        deviceTail
      ),
    "OpGetKernelPreferredWorkGroupSizeMultiple" ->
      Witness(
        deviceBase,
        "OpGetKernelPreferredWorkGroupSizeMultiple",
        Vector("%int", "%r", "%kern", "%cwcharval", "%one", "%one"),
        deviceTail
      ),
    "OpSetUserEventStatus" ->
      Witness(deviceBase, "OpSetUserEventStatus", Vector("%evval", "%one"), deviceTail),
    "OpCaptureEventProfilingInfo" ->
      Witness(deviceBase, "OpCaptureEventProfilingInfo", Vector("%evval", "%one", "%cwcharval"), deviceTail),
    "OpIsValidEvent" ->
      Witness(deviceBase, "OpIsValidEvent", Vector("%bool", "%v", "%evval"), deviceTail),
    "OpBuildNDRange" ->
      Witness(deviceBase, "OpBuildNDRange", Vector("%nd", "%r", "%one", "%one", "%one"), deviceTail),
    "OpGetKernelLocalSizeForSubgroupCount" ->
      Witness(
        subgroupBase,
        "OpGetKernelLocalSizeForSubgroupCount",
        Vector("%int", "%r", "%one", "%kern", "%cwcharval", "%one", "%one"),
        subgroupTail
      ),
    "OpGetKernelMaxNumSubgroups" ->
      Witness(
        subgroupBase,
        "OpGetKernelMaxNumSubgroups",
        Vector("%int", "%r", "%kern", "%cwcharval", "%one", "%one"),
        subgroupTail
      ),
    "OpCreateUserEvent" ->
      Witness(deviceBase, "OpCreateUserEvent", Vector("%event", "%ev"), deviceTail),
    "OpGetDefaultQueue" ->
      Witness(deviceBase, "OpGetDefaultQueue", Vector("%queue", "%q"), deviceTail),
    "OpArrayLength" ->
      Witness(shaderBase, "OpArrayLength", Vector("%int", "%r", "%ptrval", "0"), shaderTail),
    "OpDPdx"   -> Witness(shaderBase, "OpDPdx", Vector("%float", "%r", "%fval"), shaderTail),
    "OpDPdy"   -> Witness(shaderBase, "OpDPdy", Vector("%float", "%r", "%fval"), shaderTail),
    "OpFwidth" -> Witness(shaderBase, "OpFwidth", Vector("%float", "%r", "%fval"), shaderTail)
  )

  private val cases: Vector[Case] = Vector(
    new Case("OpTypeArray.Length", "OpTypeArray", 2, "%fval"),
    new Case("OpTypeArray.Length", "OpTypeArray", 2, "%undef"),
    new Case("OpTypeFunction.ParameterType", "OpTypeFunction", 2, "%void"),
    new Case("OpTypeForwardPointer.PointerType", "OpTypeForwardPointer", 0, "%intptr"),
    new Case("OpTypeForwardPointer.PointerType.StorageClass", "OpTypeForwardPointer", 1, "Workgroup"),
    new Case("OpSource.File", "OpSource", 2, "%glsl"),
    new Case("OpLine.File", "OpLine", 0, "%int"),
    new Case("OpMemberName.Type", "OpMemberName", 0, "%int"),
    new Case("OpExtInst.Set", "OpExtInst", 2, "%int"),
    new Case("OpGroupDecorate.DecorationGroup", "OpGroupDecorate", 0, "%int"),
    new Case("OpGroupDecorate.Targets", "OpGroupDecorate", 1, "%group"),
    new Case("OpGroupMemberDecorate.DecorationGroup", "OpGroupMemberDecorate", 0, "%struct"),
    new Case("OpMemberDecorate.StructureType", "OpMemberDecorate", 0, "%int"),
    new Case("OpMemberDecorateString.StructType", "OpMemberDecorateString", 0, "%int"),
    new Case("OpDecorateId.Target", "OpDecorateId", 0, "%group"),
    new Case("OpDecorateString.Target", "OpDecorateString", 0, "%group"),
    Case(
      "OpDecorate",
      Vector(1 -> "AlignmentId", 2 -> "%one"),
      Vector("OpDecorate.Decoration.ExtraOperands")
    ),
    Case(
      "OpDecorateId",
      Vector(1 -> "SpecId", 2 -> "1"),
      Vector("OpDecorateId.Decoration.ExtraOperands")
    ),
    Case(
      "OpDecorateString",
      Vector(1 -> "SpecId", 2 -> "1"),
      Vector("OpDecorateString.Decoration.Parameters")
    ),
    Case(
      "OpMemberDecorateString",
      Vector(2 -> "SpecId", 3 -> "1"),
      Vector("OpMemberDecorateString.Decoration.Parameters")
    ),
    new Case("OpEntryPoint.EntryPointFunction", "OpEntryPoint", 1, "%int"),
    new Case("OpEntryPoint.InterfaceVariable", "OpEntryPoint", 3, "%one"),
    new Case("OpEntryPoint.InterfaceVariable", "OpEntryPoint", 3, "%fvar"),
    new Case("OpExecutionMode.EntryPoint", "OpExecutionMode", 0, "%other"),
    new Case("OpExecutionModeId.EntryPoint", "OpExecutionModeId", 0, "%other"),
    new Case("OpDPdxFine.P", "OpDPdxFine", 2, "%one"),
    new Case("OpDPdyFine.P", "OpDPdyFine", 2, "%one"),
    new Case("OpDPdxCoarse.P", "OpDPdxCoarse", 2, "%one"),
    new Case("OpDPdyCoarse.P", "OpDPdyCoarse", 2, "%one"),
    new Case("OpFwidthFine.P", "OpFwidthFine", 2, "%one"),
    new Case("OpFwidthCoarse.P", "OpFwidthCoarse", 2, "%one"),
    new Case("OpEmitStreamVertex.Stream", "OpEmitStreamVertex", 0, "%fval"),
    new Case("OpEndStreamPrimitive.Stream", "OpEndStreamPrimitive", 0, "%fval"),
    new Case("OpNamedBarrierInitialize.SubgroupCount", "OpNamedBarrierInitialize", 2, "%fval"),
    new Case("OpMemoryNamedBarrier.NamedBarrier", "OpMemoryNamedBarrier", 0, "%fval"),
    new Case("OpConstantSampler.Param", "OpConstantSampler", 3, "2"),
    new Case("OpTranspose.Matrix.Type", "OpTranspose", 2, "%vecval"),
    new Case("OpTranspose.Matrix.Component", "OpTranspose", 2, "%matvali"),
    new Case("OpGenericPtrMemSemantics.Pointer", "OpGenericPtrMemSemantics", 2, "%wgvar"),
    new Case("OpGroupAsyncCopy.Destination", "OpGroupAsyncCopy", 3, "%privvar"),
    new Case("OpGroupAsyncCopy.NumElements.Width", "OpGroupAsyncCopy", 5, "%fval"),
    new Case("OpGroupAsyncCopy.Stride.Width", "OpGroupAsyncCopy", 6, "%fval"),
    new Case("OpGroupWaitEvents.NumEvents", "OpGroupWaitEvents", 1, "%fval"),
    new Case("OpLifetimeStart.Pointer", "OpLifetimeStart", 0, "%wgvar"),
    new Case("OpLifetimeStop.Pointer", "OpLifetimeStop", 0, "%wgvar"),
    Case("OpPtrDiff", Vector(2 -> "%one"), Vector("OpPtrDiff.Operand1", "OpPtrDiff.Operand2")),
    new Case("OpSizeOf.Pointer", "OpSizeOf", 2, "%one"),
    Case(
      "OpExecutionMode",
      Vector(1 -> "LocalSizeId", 2 -> "%one", 3 -> "%one", 4 -> "%one"),
      Vector("OpExecutionMode.Mode")
    ),
    Case(
      "OpExecutionModeId",
      Vector(1 -> "LocalSize", 2 -> "1", 3 -> "1", 4 -> "1"),
      Vector("OpExecutionModeId.Mode")
    ),
    new Case("OpBuildNDRange.IdResultType.Struct", "OpBuildNDRange", 0, "%int"),
    new Case("OpBuildNDRange.IdResultType.Dimensions", "OpBuildNDRange", 0, "%ndfloat"),
    new Case("OpBuildNDRange.IdResultType.WorkSizes", "OpBuildNDRange", 0, "%ndshort")
  ) ++ CoreRuleCases.breaks.map(b => new Case(b.opcode, Vector(b.index -> b.value), b.expected))

  test("every core rule has a valid module and a module that breaks it") {
    val owned    = CoreRuleCases.owned
    val live     = RuleTable.rules.map(rule => rule.id -> rule).toMap
    val covered  = cases.flatMap(_.expected).toSet
    val failures = Vector.newBuilder[String]
    owned.foreach(id => if (!live.contains(id)) failures += s"$id: not a rule of the table")
    live.keys.foreach(id => if (owned.contains(id) && !covered.contains(id)) failures += s"$id: no test case")
    covered.foreach(id => if (!owned.contains(id)) failures += s"$id: covered here but not owned by this suite")

    cases.foreach { testCase =>
      witnesses.get(testCase.opcode) match {
        case None          => failures += s"${testCase.opcode}: no witness"
        case Some(witness) =>
          val environment     = Validation.Environment.VulkanCompute
          val validViolations = RuleCheck.violations(assemble(witness.text(witness.operands)), environment)
          if (validViolations.nonEmpty) failures +=
            s"${testCase.opcode}: valid witness reports ${validViolations.map(_.rule)}"
          val changed = testCase.changes.foldLeft(witness.operands) { case (values, (index, value)) =>
            values.updated(index, value)
          }
          val reported =
            RuleCheck.violations(assemble(witness.text(changed)), environment).map(_.rule).distinct
          if (reported.toSet != testCase.expected.toSet) failures +=
            s"${testCase.opcode} ${testCase.changes}: expected ${testCase.expected.sorted}, reported ${reported.sorted}"
      }
    }
    assertEquals(failures.result(), Vector.empty[String])
  }

  test("a forward reference resolves to its later declaration") {
    val module = assemble(
      """%void = OpTypeVoid
        |%int = OpTypeInt 32 0
        |%fn = OpTypeFunction %void
        |OpEntryPoint GLCompute %main "main"
        |%main = OpFunction %void None %fn
        |%entry = OpLabel
        |OpReturn
        |OpFunctionEnd
        |""".stripMargin
    )
    assertEquals(
      RuleCheck.violations(module, Validation.Environment.VulkanCompute).map(_.rule).toVector,
      Vector.empty[String]
    )
  }

  test("an untyped pointer is accepted where a pointer type is required") {
    val module = assemble(
      pipeBase +
        """%upt = OpTypeUntypedPointerKHR Generic
          |%upv = OpUndef %upt
          |%r = OpReadPipe %int %pipe %upv %one %one
          |%d = OpPtrDiff %int %upv %upv
          |%s = OpSizeOf %int %upv
          |""".stripMargin
    )
    val reported = RuleCheck.violations(module, Validation.Environment.OpenCLCompute).map(_.rule).toVector
    assertEquals(
      reported.filter(rule =>
        Set("OpReadPipe.Pointer", "OpPtrDiff.Operand1", "OpPtrDiff.Operand2", "OpSizeOf.Pointer").contains(rule)
      ),
      Vector.empty[String]
    )
  }
}
