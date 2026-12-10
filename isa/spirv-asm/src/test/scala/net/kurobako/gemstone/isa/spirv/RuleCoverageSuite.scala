package net.kurobako.gemstone.isa.spirv

import assembly.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.testing.*

class RuleCoverageSuite extends Suite {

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

  private case class Case(rule: String, opcode: String, index: Int, breaking: String)

  private val base =
    """%void = OpTypeVoid
      |%bool = OpTypeBool
      |%int = OpTypeInt 32 0
      |%long = OpTypeInt 64 0
      |%float = OpTypeFloat 32
      |%ptr = OpTypePointer Function %int
      |%fn = OpTypeFunction %void
      |%one = OpConstant %int 1
      |%fval = OpConstant %float 1.0
      |%yes = OpConstantTrue %bool
      |%scope = OpConstant %int 2
      |%scope64 = OpConstant %long 2
      |%notscope = OpConstant %int 9
      |%sem = OpConstant %int 264
      |%unknown_sem = OpConstant %int 65536
      |""".stripMargin

  private val vector             = "%vec4 = OpTypeVector %float 4\n"
  private val functionHead       = s"$base%main = OpFunction %void None %fn\n%entry = OpLabel\n"
  private val functionTail       = "\nOpReturn\nOpFunctionEnd\n"
  private val variableHead       = s"$functionHead%var = OpVariable %ptr Function\n"
  private val vectorHead         = s"$base$vector%main = OpFunction %void None %fn\n%entry = OpLabel\n"
  private val vectorVariableHead = s"$vectorHead%var = OpVariable %ptr Function\n%vu = OpUndef %vec4\n"

  private val witnesses: Map[String, Witness] = Map(
    "OpTypeVector"   -> Witness(base, "OpTypeVector", Vector("%v", "%float", "4"), ""),
    "OpTypeMatrix"   -> Witness(s"$base$vector", "OpTypeMatrix", Vector("%m", "%vec4", "3"), ""),
    "OpTypeInt"      -> Witness(base, "OpTypeInt", Vector("%i", "32", "0"), ""),
    "OpTypeFloat"    -> Witness(base, "OpTypeFloat", Vector("%f", "32"), ""),
    "OpTypePointer"  -> Witness(base, "OpTypePointer", Vector("%p", "Function", "%int"), ""),
    "OpTypeArray"    -> Witness(base, "OpTypeArray", Vector("%a", "%int", "%one"), ""),
    "OpTypeFunction" -> Witness(base, "OpTypeFunction", Vector("%fn2", "%void"), ""),
    "OpTypeImage"    -> Witness(
      base,
      "OpTypeImage",
      Vector("%img", "%float", "2D", "0", "0", "0", "1", "Unknown"),
      ""
    ),
    "OpFunction" ->
      Witness(
        base,
        "OpFunction",
        Vector("%void", "%main", "None", "%fn"),
        "\n%entry = OpLabel\nOpReturn\nOpFunctionEnd\n"
      ),
    "OpFunctionCall"      -> Witness(functionHead, "OpFunctionCall", Vector("%void", "%call", "%main"), functionTail),
    "OpBranch"            -> Witness(functionHead, "OpBranch", Vector("%entry"), functionTail),
    "OpBranchConditional" ->
      Witness(functionHead, "OpBranchConditional", Vector("%yes", "%entry", "%entry"), functionTail),
    "OpSwitch"         -> Witness(functionHead, "OpSwitch", Vector("%one", "%entry"), functionTail),
    "OpSelectionMerge" -> Witness(functionHead, "OpSelectionMerge", Vector("%entry", "None"), functionTail),
    "OpLoopMerge"      -> Witness(functionHead, "OpLoopMerge", Vector("%entry", "%entry", "None"), functionTail),
    "OpLoad"           -> Witness(variableHead, "OpLoad", Vector("%int", "%v", "%var"), functionTail),
    "OpStore"          -> Witness(variableHead, "OpStore", Vector("%var", "%one"), functionTail),
    "OpCopyMemory"     -> Witness(variableHead, "OpCopyMemory", Vector("%var", "%var"), functionTail),
    "OpVariable"       -> Witness(functionHead, "OpVariable", Vector("%ptr", "%var", "Function"), functionTail),
    "OpAccessChain"    ->
      Witness(variableHead, "OpAccessChain", Vector("%ptr", "%ac", "%var", "%one"), functionTail),
    "OpInBoundsAccessChain" ->
      Witness(variableHead, "OpInBoundsAccessChain", Vector("%ptr", "%ac", "%var", "%one"), functionTail),
    "OpPtrAccessChain" ->
      Witness(variableHead, "OpPtrAccessChain", Vector("%ptr", "%ac", "%var", "%one", "%one"), functionTail),
    "OpAtomicLoad" ->
      Witness(variableHead, "OpAtomicLoad", Vector("%int", "%v", "%var", "%scope", "%sem"), functionTail),
    "OpAtomicStore" ->
      Witness(variableHead, "OpAtomicStore", Vector("%var", "%scope", "%sem", "%one"), functionTail),
    "OpAtomicExchange" ->
      Witness(variableHead, "OpAtomicExchange", Vector("%int", "%v", "%var", "%scope", "%sem", "%one"), functionTail),
    "OpAtomicIAdd" ->
      Witness(variableHead, "OpAtomicIAdd", Vector("%int", "%v", "%var", "%scope", "%sem", "%one"), functionTail),
    "OpAtomicCompareExchange" ->
      Witness(
        variableHead,
        "OpAtomicCompareExchange",
        Vector("%int", "%v", "%var", "%scope", "%sem", "%sem", "%one", "%one"),
        functionTail
      ),
    "OpVectorExtractDynamic" ->
      Witness(vectorVariableHead, "OpVectorExtractDynamic", Vector("%float", "%v", "%vu", "%one"), functionTail),
    "OpGroupAll"       -> Witness(functionHead, "OpGroupAll", Vector("%bool", "%g", "%scope", "%yes"), functionTail),
    "OpIAdd"           -> Witness(functionHead, "OpIAdd", Vector("%int", "%sum", "%one", "%one"), functionTail),
    "OpControlBarrier" ->
      Witness(functionHead, "OpControlBarrier", Vector("%scope", "%scope", "%sem"), functionTail),
    "OpMemoryBarrier" -> Witness(functionHead, "OpMemoryBarrier", Vector("%scope", "%sem"), functionTail)
  )

  private val cases: Vector[Case] = Vector(
    Case("IdResultType", "OpIAdd", 0, "%one"),
    Case("IdScope", "OpControlBarrier", 0, "%notscope"),
    Case("IdMemorySemantics", "OpMemoryBarrier", 1, "%unknown_sem"),
    Case("OpTypeVector.ComponentType", "OpTypeVector", 1, "%ptr"),
    Case("OpTypeVector.ComponentCount", "OpTypeVector", 2, "17"),
    Case("OpTypeMatrix.ColumnType", "OpTypeMatrix", 1, "%void"),
    Case("OpTypeMatrix.ColumnCount", "OpTypeMatrix", 2, "5"),
    Case("OpTypeInt.Width", "OpTypeInt", 1, "7"),
    Case("OpTypeInt.Signedness", "OpTypeInt", 2, "2"),
    Case("OpTypeFloat.Width", "OpTypeFloat", 1, "65"),
    Case("OpTypePointer.Type", "OpTypePointer", 2, "%one"),
    Case("OpTypeArray.ElementType", "OpTypeArray", 1, "%one"),
    Case("OpTypeFunction.ReturnType", "OpTypeFunction", 1, "%one"),
    Case("OpTypeImage.SampledType", "OpTypeImage", 1, "%bool"),
    Case("OpTypeImage.Depth", "OpTypeImage", 3, "3"),
    Case("OpTypeImage.Arrayed", "OpTypeImage", 4, "2"),
    Case("OpTypeImage.MS", "OpTypeImage", 5, "2"),
    Case("OpTypeImage.Sampled", "OpTypeImage", 6, "3"),
    Case("OpFunction.FunctionType", "OpFunction", 3, "%int"),
    Case("OpFunctionCall.Function", "OpFunctionCall", 2, "%one"),
    Case("OpBranch.TargetLabel", "OpBranch", 0, "%one"),
    Case("OpBranchConditional.Condition", "OpBranchConditional", 0, "%one"),
    Case("OpBranchConditional.TrueLabel", "OpBranchConditional", 1, "%one"),
    Case("OpBranchConditional.FalseLabel", "OpBranchConditional", 2, "%one"),
    Case("OpSwitch.Selector", "OpSwitch", 0, "%fval"),
    Case("OpSwitch.Default", "OpSwitch", 1, "%one"),
    Case("OpSelectionMerge.MergeBlock", "OpSelectionMerge", 0, "%one"),
    Case("OpLoopMerge.MergeBlock", "OpLoopMerge", 0, "%one"),
    Case("OpLoopMerge.ContinueTarget", "OpLoopMerge", 1, "%one"),
    Case("OpLoad.Pointer", "OpLoad", 2, "%one"),
    Case("OpStore.Pointer", "OpStore", 0, "%one"),
    Case("OpCopyMemory.Target", "OpCopyMemory", 0, "%one"),
    Case("OpCopyMemory.Source", "OpCopyMemory", 1, "%one"),
    Case("OpVariable.IdResultType", "OpVariable", 0, "%int"),
    Case("OpAccessChain.Base", "OpAccessChain", 2, "%one"),
    Case("OpAccessChain.Indexes", "OpAccessChain", 3, "%fval"),
    Case("OpInBoundsAccessChain.Base", "OpInBoundsAccessChain", 2, "%one"),
    Case("OpInBoundsAccessChain.Indexes", "OpInBoundsAccessChain", 3, "%fval"),
    Case("OpPtrAccessChain.Base", "OpPtrAccessChain", 2, "%one"),
    Case("OpPtrAccessChain.Element", "OpPtrAccessChain", 3, "%fval"),
    Case("OpPtrAccessChain.Indexes", "OpPtrAccessChain", 4, "%fval"),
    Case("OpAtomicLoad.Pointer", "OpAtomicLoad", 2, "%one"),
    Case("OpAtomicStore.Pointer", "OpAtomicStore", 0, "%one"),
    Case("OpAtomicExchange.Pointer", "OpAtomicExchange", 2, "%one"),
    Case("OpAtomicIAdd.Pointer", "OpAtomicIAdd", 2, "%one"),
    Case("OpAtomicCompareExchange.Pointer", "OpAtomicCompareExchange", 2, "%one"),
    Case("OpVectorExtractDynamic.Vector", "OpVectorExtractDynamic", 2, "%one"),
    Case("OpVectorExtractDynamic.Index", "OpVectorExtractDynamic", 3, "%fval"),
    Case("OpGroupAll.Predicate", "OpGroupAll", 3, "%one")
  )

  test("every rule has a valid module and a module that breaks only it") {
    val environment = Validation.Environment.OpenCLLibrary
    val failures    = Vector.newBuilder[String]
    val ids         = RuleTable.rules.map(_.id)
    if (ids.distinct.size != ids.size) failures += s"duplicate rule ids ${ids.diff(ids.distinct)}"
    val live   = RuleTable.rules.map(rule => rule.id -> rule).toMap
    val byRule = cases.groupBy(_.rule)

    live.keys.foreach(id => if (!byRule.contains(id)) failures += s"$id: no test case")
    byRule.keys.foreach(id => if (!live.contains(id)) failures += s"$id: not a rule of the table")

    cases.foreach { testCase =>
      witnesses.get(testCase.opcode) match {
        case None          => failures += s"${testCase.rule}: no witness for ${testCase.opcode}"
        case Some(witness) =>
          val validViolations = RuleCheck.violations(assemble(witness.text(witness.operands)), environment)
          if (validViolations.nonEmpty) failures +=
            s"${testCase.rule}: valid witness reports ${validViolations.map(_.rule)}"
          val broken   = assemble(witness.text(witness.operands.updated(testCase.index, testCase.breaking)))
          val reported = RuleCheck.violations(broken, environment)
          val at       = broken.instructions.lastIndexWhere(_.definition.opcode.raw == witness.opcode)
          if (!reported.exists(_.rule == testCase.rule))
            failures += s"${testCase.rule}: broken witness reports ${reported.map(_.rule)}"
          if (!reported.forall(violation => violation.instruction == at && violation.index == testCase.index))
            failures += s"${testCase.rule}: broken witness reports elsewhere " +
              s"${reported.map(violation => (violation.rule, violation.instruction, violation.index))}"
      }
    }

    assertEquals(failures.result(), Vector.empty[String])
  }
}
