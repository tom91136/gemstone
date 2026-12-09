package net.kurobako.gemstone.isa.spirv

import assembly.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.testing.*

/** Every rule of [[RuleTable]] has a module that satisfies it and a module where only its operand is broken. */
class RuleCoverageSuite extends Suite {

  private case class Witness(prefix: String, opcode: String, operands: Vector[String], suffix: String) {

    /** The witness as assembly, with the instruction's operands given by `values` in grammar order. */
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
    "OpTypeImage"    -> Witness(base, "OpTypeImage", Vector("%img", "%float", "2D", "0", "0", "0", "1", "Unknown"), ""),
    "OpFunction"     ->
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
    "OpGroupAll" ->
      Witness(functionHead, "OpGroupAll", Vector("%bool", "%g", "%scope", "%yes"), functionTail)
  )

  private val kindWitnesses: Map[OperandKind, (Witness, Int)] = Map(
    OperandKind.IdResultType ->
      (Witness(functionHead, "OpIAdd", Vector("%int", "%sum", "%one", "%one"), functionTail), 0),
    OperandKind.IdScope ->
      (Witness(functionHead, "OpControlBarrier", Vector("%scope", "%scope", "%sem"), functionTail), 0),
    OperandKind.IdMemorySemantics ->
      (Witness(functionHead, "OpMemoryBarrier", Vector("%scope", "%sem"), functionTail), 1)
  )

  private val values: Vector[(String, SPIRVType)] = Vector(
    "%one"  -> SPIRVType.Integer(32, 0),
    "%yes"  -> SPIRVType.Bool,
    "%fval" -> SPIRVType.Floating(32),
    "%ptr"  -> SPIRVType.Pointer(0, 0)
  )

  private val types: Vector[(String, SPIRVType)] = Vector(
    "%void"  -> SPIRVType.Void,
    "%bool"  -> SPIRVType.Bool,
    "%int"   -> SPIRVType.Integer(32, 0),
    "%float" -> SPIRVType.Floating(32),
    "%ptr"   -> SPIRVType.Pointer(0, 0),
    "%fn"    -> SPIRVType.Function(0, Vec.empty[Int])
  )

  private def firstNot(classes: Vec[TypeClass], candidates: Vector[(String, SPIRVType)]): String =
    candidates.find((_, tpe) => !classes.exists(_.matches(tpe))).map(_._1).getOrElse(
      fail(s"no candidate outside $classes")
    )

  private def breaking(predicate: Predicate): String = predicate match {
    case Predicate.IsType            => "%one"
    case Predicate.Declares(_)       => "%one"
    case Predicate.ValueOf(classes)  => firstNot(classes, values)
    case Predicate.TypeOf(classes)   => firstNot(classes, types)
    case Predicate.Scope             => "%notscope"
    case Predicate.MemorySemantics   => "%unknown_sem"
    case Predicate.ScalarComponent   => "%ptr"
    case Predicate.WholeBytes        => "7"
    case Predicate.OneOf(candidates) => (candidates.max + 1L).toString
  }

  test("every rule has a valid module and a module that breaks only it") {
    val environment = Validation.Environment.OpenCLLibrary
    val failures    = Vector.newBuilder[String]

    RuleTable.rules.foreach { rule =>
      val subject: Option[(Witness, Int)] = rule.target match {
        case Rule.Target.Operand(opcode, index, _, _) => witnesses.get(opcode).map((_, index))
        case Rule.Target.Kind(kind)                   => kindWitnesses.get(kind)
      }
      subject match {
        case None                   => failures += s"${rule.id}: no witness"
        case Some((witness, index)) =>
          val valid           = witness.text(witness.operands)
          val validViolations = RuleCheck.violations(assemble(valid), environment)
          if (validViolations.nonEmpty)
            failures += s"${rule.id}: valid witness reports ${validViolations.map(violation => violation.rule)}"
          val broken   = witness.text(witness.operands.updated(index, breaking(rule.predicate)))
          val module   = assemble(broken)
          val reported = RuleCheck.violations(module, environment)
          val at       = module.instructions.lastIndexWhere(_.definition.opcode.raw == witness.opcode)
          if (!reported.exists(_.rule == rule.id))
            failures += s"${rule.id}: broken witness reports ${reported.map(violation => violation.rule)} in\n$broken"
          if (!reported.forall(violation => violation.instruction == at && violation.index == index))
            failures += s"${rule.id}: broken witness reports elsewhere " +
              s"${reported.map(violation => (violation.rule, violation.instruction, violation.index))} in\n$broken"
      }
    }

    assertEquals(failures.result(), Vector.empty[String])
  }
}
