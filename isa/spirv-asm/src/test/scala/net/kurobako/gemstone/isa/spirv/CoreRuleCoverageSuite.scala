package net.kurobako.gemstone.isa.spirv

import assembly.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.testing.*

object CoreRuleCases {
  val owned: Set[String] = Set(
    "OpTypeArray.Length",
    "OpTypeFunction.ParameterType",
    "OpTypeForwardPointer.PointerType",
    "OpTypeForwardPointer.PointerType.StorageClass",
    "OpGroupDecorate.DecorationGroup",
    "OpGroupDecorate.Targets",
    "OpGroupMemberDecorate.DecorationGroup",
    "OpMemberDecorate.StructureType",
    "OpMemberDecorateString.StructType",
    "OpDecorateId.Target",
    "OpDecorateString.Target",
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
        |%matval = OpUndef %m23
        |%matvali = OpUndef %m32i
        |%vecval = OpUndef %v3f
        |%main = OpFunction %void None %fn
        |%entry = OpLabel
        |""".stripMargin

  private val smallTail = "\nOpReturn\nOpFunctionEnd\n"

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
    "OpGroupDecorate"        -> Witness(groupBase, "OpGroupDecorate", Vector("%group", "%int"), ""),
    "OpGroupMemberDecorate"  -> Witness(groupBase, "OpGroupMemberDecorate", Vector("%group", "%struct", "0"), ""),
    "OpMemberDecorate"       -> Witness(base, "OpMemberDecorate", Vector("%struct", "0", "RelaxedPrecision"), ""),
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
    "OpLifetimeStart" -> Witness(kernelBase, "OpLifetimeStart", Vector("%var", "0"), kernelTail),
    "OpLifetimeStop"  -> Witness(kernelBase, "OpLifetimeStop", Vector("%var", "0"), kernelTail),
    "OpPtrDiff"       -> Witness(addressBase, "OpPtrDiff", Vector("%int", "%d", "%p1", "%p2"), ""),
    "OpSizeOf"        -> Witness(addressBase, "OpSizeOf", Vector("%int", "%s", "%p1"), "")
  )

  private val cases: Vector[Case] = Vector(
    new Case("OpTypeArray.Length", "OpTypeArray", 2, "%fval"),
    new Case("OpTypeArray.Length", "OpTypeArray", 2, "%undef"),
    new Case("OpTypeFunction.ParameterType", "OpTypeFunction", 2, "%void"),
    new Case("OpTypeForwardPointer.PointerType", "OpTypeForwardPointer", 0, "%intptr"),
    new Case("OpTypeForwardPointer.PointerType.StorageClass", "OpTypeForwardPointer", 1, "Workgroup"),
    new Case("OpGroupDecorate.DecorationGroup", "OpGroupDecorate", 0, "%int"),
    new Case("OpGroupDecorate.Targets", "OpGroupDecorate", 1, "%group"),
    new Case("OpGroupMemberDecorate.DecorationGroup", "OpGroupMemberDecorate", 0, "%struct"),
    new Case("OpMemberDecorate.StructureType", "OpMemberDecorate", 0, "%int"),
    new Case("OpMemberDecorateString.StructType", "OpMemberDecorateString", 0, "%int"),
    new Case("OpDecorateId.Target", "OpDecorateId", 0, "%group"),
    new Case("OpDecorateString.Target", "OpDecorateString", 0, "%group"),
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
    new Case("OpSizeOf.Pointer", "OpSizeOf", 2, "%one")
  )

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
}
