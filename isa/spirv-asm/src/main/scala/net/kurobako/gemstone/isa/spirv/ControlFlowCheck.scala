package net.kurobako.gemstone.isa.spirv

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import scala.collection.mutable

private[spirv] object ControlFlowCheck {
  import Validation.RuleViolation

  private enum ControlFlowRule(val id: String, val citation: String) {
    case blockLabel extends ControlFlowRule(
          "L3.block.label",
          "SPIR-V 1.6 specification 2.16.1 (CFG): \"Each block starts with a label.\""
        )
    case blockTerminate extends ControlFlowRule(
          "L3.block.terminate",
          "SPIR-V 1.6 specification 2.16.1 (CFG): \"The last instruction of each block is a block termination instruction.\""
        )
    case blockAfterTerminator extends ControlFlowRule(
          "L3.block.after-terminator",
          "SPIR-V 1.6 specification 2.16.1 (CFG): \"Each block termination instruction must be the last instruction in a block.\""
        )
    case blockTarget extends ControlFlowRule(
          "L3.block.target",
          "SPIR-V 1.6 specification 2.16.1 (CFG): \"All branches within a function must be to labels in that function.\""
        )
    case blockEntry extends ControlFlowRule(
          "L3.block.entry",
          "SPIR-V 1.6 specification 2.16.1 (CFG): \"The first block in a function definition is the entry point of that function and must not be the target of any branch.\""
        )
    case blockOrder extends ControlFlowRule(
          "L3.block.order",
          "SPIR-V 1.6 specification 2.16.1 (CFG): \"The order of blocks in a function must satisfy the rule that blocks appear before all blocks they dominate.\""
        )
    case mergeTarget extends ControlFlowRule(
          "L3.merge.target",
          "SPIR-V 1.6 specification, OpLoopMerge and OpSelectionMerge: \"Merge Block is the label of the merge block\" and \"Continue Target is the label of a block targeted for processing a loop continue\"."
        )
    case mergePosition extends ControlFlowRule(
          "L3.merge.position",
          "SPIR-V 1.6 specification, OpLoopMerge: \"it must be the second-to-last instruction in its block\"; OpSelectionMerge: \"This instruction must immediately precede either an OpBranchConditional or OpSwitch instruction.\""
        )
    case phiPosition extends ControlFlowRule(
          "L3.phi.position",
          "SPIR-V 1.6 specification, OpPhi: \"Within a block, this instruction must appear before all non-OpPhi instructions (except for OpLine and OpNoLine, which can be mixed with OpPhi).\""
        )
    case variablePosition extends ControlFlowRule(
          "L3.variable.position",
          "SPIR-V 1.6 specification 2.4: \"All OpVariable instructions in a function must be in the first block in the function. These instructions, together with any intermixed OpLine and OpNoLine instructions, must be the first instructions in that block.\""
        )
    case returnType extends ControlFlowRule(
          "L3.return.type",
          "SPIR-V 1.6 specification, OpReturn: \"Return with no value from a function with void return type.\"; OpReturnValue: \"Value is the value returned, by copy, and must match the Return Type operand of the OpTypeFunction type of the OpFunction body this return instruction is in. Value must not have type OpTypeVoid.\""
        )
    case phiPairs extends ControlFlowRule(
          "L3.phi.pairs",
          "SPIR-V 1.6 specification, OpPhi: \"There must be exactly one Parent i for each parent block of the current block in the CFG.\""
        )
    case phiParent extends ControlFlowRule(
          "L3.phi.parent",
          "SPIR-V 1.6 specification, OpPhi: \"Each Parent i block is the label of an immediate predecessor in the CFG of the current block.\""
        )
    case phiDuplicate extends ControlFlowRule(
          "L3.phi.duplicate",
          "SPIR-V 1.6 specification, OpPhi: \"There must be exactly one Parent i for each parent block of the current block in the CFG.\""
        )
    case phiType extends ControlFlowRule(
          "L3.phi.type",
          "SPIR-V 1.6 specification, OpPhi: \"All Variables must have a type matching Result Type.\""
        )
    case phiVoid extends ControlFlowRule(
          "L3.phi.void",
          "SPIR-V 1.6 specification, OpPhi: \"Result Type can be any type except OpTypeVoid.\""
        )
    case phiDominance extends ControlFlowRule(
          "L3.phi.dominance",
          "SPIR-V 1.6 specification, OpPhi: \"If Parent i is reachable in the CFG and Variable i is defined in a block, that defining block must dominate Parent i.\""
        )
    case dominateUse extends ControlFlowRule(
          "L3.dom.use",
          "SPIR-V 1.6 specification 2.16.1 (SSA): \"The definition of an SSA <id> should dominate all uses of it, with the following exceptions: Function calls may call functions not yet defined. ... An OpPhi can consume definitions that do not dominate it.\""
        )
    case mergeUnique extends ControlFlowRule(
          "L3.merge.unique",
          "SPIR-V 1.6 specification 2.11.1: \"the merge block declared by a header block must not be a merge block declared by any other header block\""
        )
    case mergeDominate extends ControlFlowRule(
          "L3.merge.dominate",
          "SPIR-V 1.6 specification 2.11.1: \"each header block must strictly structurally dominate its merge block\""
        )
    case loopBackEdge extends ControlFlowRule(
          "L3.loop.back-edge",
          "SPIR-V 1.6 specification 2.11.1: \"all back edges must branch to a loop header, with each loop header having exactly one back edge branching to it\""
        )
    case loopLatch extends ControlFlowRule(
          "L3.loop.latch",
          "SPIR-V 1.6 specification 2.11.1: \"all back edges must branch to a loop header, with each loop header having exactly one back edge branching to it\""
        )
    case loopContinueDistinct extends ControlFlowRule(
          "L3.loop.continue-distinct",
          "SPIR-V 1.6 specification 2.11.1: \"the Continue Target and merge block must be different blocks\""
        )
    case loopContinueDominance extends ControlFlowRule(
          "L3.loop.continue-dominance",
          "SPIR-V 1.6 specification 2.11.1: \"the loop header must structurally dominate the Continue Target\" and \"the Continue Target must structurally dominate the back-edge block\""
        )
    case loopContinuePostdominance extends ControlFlowRule(
          "L3.loop.continue-postdominance",
          "SPIR-V 1.6 specification 2.11.1: \"the back-edge block must structurally post dominate the Continue Target\""
        )
    case constructExit extends ControlFlowRule(
          "L3.construct.exit",
          "SPIR-V 1.6 specification 2.11.3: \"if a branch edge from block A to block B exits the structured control-flow construct S, then the exit must correspond to one of the following\" (the structured exits listed below it)"
        )
    case constructEntry extends ControlFlowRule(
          "L3.construct.entry",
          "SPIR-V 1.6 specification 2.11.3: \"all branches into a selection, loop or switch construct from structurally-reachable blocks outside the construct must be to the construct's header block\""
        )
    case constructMerge extends ControlFlowRule(
          "L3.construct.merge",
          "SPIR-V 1.6 specification 2.11.3: \"if a structured control-flow construct S contains the header block for a selection, loop or switch construct different from S, then S must also contain that construct's merge block\""
        )
    case switchHeader extends ControlFlowRule(
          "L3.switch.header",
          "SPIR-V 1.6 specification 2.11.3: \"the header block for S must structurally dominate every case construct associated with S\""
        )
    case switchTargetOrder extends ControlFlowRule(
          "L3.switch.target-order",
          "SPIR-V 1.6 specification 2.11.3: \"for any label T, all targets with label T must appear consecutively in the list of OpSwitch Target operands\""
        )
    case switchCaseFallThrough extends ControlFlowRule(
          "L3.switch.case-fall-through",
          "SPIR-V 1.6 specification 2.11.3: \"if T1 and T2 appear as labels of targets in the OpSwitch instruction and the case construct defined by T1 branches to the case construct defined by T2 then the last target with label T1 must immediately precede the first target with label T2 in the list of OpSwitch Target operands\""
        )
    case switchCaseFallThroughDefault extends ControlFlowRule(
          "L3.switch.case-fall-through-default",
          "SPIR-V 1.6 specification 2.11.3: \"if T1 and T2 appear as labels of targets in the OpSwitch instruction and the case construct defined by T1 branches to the Default case construct of the OpSwitch which in turn branches to the case construct defined by T2, then either: the block that defines the Default case construct must appear as a target label in the OpSwitch instruction, or the last target with label T1 must immediately precede the first target with label T2 in the list of OpSwitch Target operands\""
        )
    case switchCaseSingleEntry extends ControlFlowRule(
          "L3.switch.case-single-entry",
          "SPIR-V 1.6 specification 2.11.3: \"each case construct associated with S must not be branched to by more than one other case construct associated with S\""
        )
    case switchCaseSingleExit extends ControlFlowRule(
          "L3.switch.case-single-exit",
          "SPIR-V 1.6 specification 2.11.3: \"each case construct associated with S must not branch to more than one other case construct associated with S\""
        )
    case switchCaseExit extends ControlFlowRule(
          "L3.switch.case-exit",
          "SPIR-V 1.6 specification 2.11.3: \"if a branch edge from block A to block B exits the structured control-flow construct S, then the exit must correspond to one of the following\" (a case construct may only be left for another case target or Default block, the switch merge, a loop merge or continue target, or a back edge)"
        )
    case selectionStructured extends ControlFlowRule(
          "L3.structure.selection",
          "SPIR-V 1.6 specification 2.16.2: \"Selections must be structured. That is, an OpSelectionMerge instruction is required to precede: an OpSwitch instruction; an OpBranchConditional instruction that has different True Label and False Label operands where neither are declared merge blocks or Continue Targets.\""
        )
    case branchConditionalTargets extends ControlFlowRule(
          "L3.branch.conditional-targets",
          "SPIR-V 1.6 specification, OpBranchConditional: \"Starting with version 1.6, True Label and False Label must not be the same <id>.\""
        )
  }

  private[spirv] def ruleIds: Vector[String] = ControlFlowRule.values.toVector.map(_.id)

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  def violations(facts: ModuleFacts): Vec[RuleViolation] = {
    val flow   = facts.controlFlow
    val result = Vec.newBuilder[RuleViolation]
    var index  = 0
    while (index < flow.functionCount) {
      val function = flow.functions(index)
      blocks(flow, facts, function, result)
      phi(flow, facts, function, result)
      dominance(flow, facts, function, result)
      structured(flow, facts, function, result)
      index += 1
    }
    result.result()
  }

  private def report(
      result: mutable.Builder[RuleViolation, Vec[RuleViolation]],
      instruction: Int,
      rule: ControlFlowRule,
      detail: String
  ): Unit =
    result += RuleViolation(instruction, rule.id, rule.citation, detail.unsafe[NonEmpty[String]])

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def resultTypeOf(instruction: Instruction): Int = {
    val operands = instruction.operands
    var index    = 0
    var result   = 0
    while (index < operands.length && result == 0) {
      val operand = operands(index)
      if (operand.kind == OperandKind.IdResultType) result = Operand.id(operand)
      index += 1
    }
    result
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def walkIdOperands(facts: ModuleFacts, instruction: Instruction)(visit: Int => Unit): Unit = {
    val operands   = instruction.operands
    val selector   = if (operands.isEmpty) Word(0) else operands.head.words.head
    val skipLabels = instruction match {
      case Instruction.Branch(_) | Instruction.BranchConditional(_, _, _, _) | Instruction.Switch(_, _, _) |
          Instruction.LoopMerge(_, _, _) | Instruction.SelectionMerge(_, _) =>
        true
      case _ => false
    }
    val visitor: (OperandKind, Vec[Word], Int, Int) => Unit = (kind, words, offset, position) =>
      if (
        kind.category == OperandKind.Category.Id && kind != OperandKind.IdResult &&
        !extendedInstructionOperand(instruction, position) &&
        !(skipLabels && isLabel(facts, words(offset).raw))
      ) visit(words(offset).raw)
    var position = 0
    while (position < operands.length) {
      val operand = operands(position)
      try {
        val _ = OperandDecoder.walk(
          operand.kind,
          operand.words,
          0,
          position,
          selector,
          instruction.opcode,
          Instruction.operandKinds,
          facts.widths
        )(visitor)
      } catch {
        case _: OperandDecoder.Invalid =>
      }
      position += 1
    }
  }

  private def isLabel(facts: ModuleFacts, id: Int): Boolean =
    facts.isDefined(id) &&
      (facts.definition(id) match {
        case Instruction.Label(_) => true
        case _                    => false
      })

  private def extendedInstructionOperand(instruction: Instruction, position: Int): Boolean = {
    val opcode = instruction.opcodeNumber.toInt
    (opcode == Instruction.Definition.ExtInst.opcodeNumber.toInt ||
      opcode == Instruction.Definition.ExtInstWithForwardRefsKHR.opcodeNumber.toInt) && position > 3
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def blocks(
      flow: ControlFlowFacts,
      facts: ModuleFacts,
      function: FunctionFlow,
      result: mutable.Builder[RuleViolation, Vec[RuleViolation]]
  ): Unit = {
    val base  = function.firstBlock
    val count = function.blockCount
    if (count > 0) {
      val entry = base
      if (flow.predecessorCount(entry) > 0)
        report(
          result,
          flow.blockLabel(entry),
          ControlFlowRule.blockEntry,
          s"the entry block ${flow.blockId(entry)} is targeted by another block"
        )

      var local = 0
      while (local < count) {
        val block      = base + local
        val terminator = flow.blockTerminator(block)
        if (terminator < 0)
          report(
            result,
            flow.blockLabel(block),
            ControlFlowRule.blockTerminate,
            s"block ${flow.blockId(block)} has no block termination instruction"
          )
        val immediate = function.immediateDominator(local)
        if (immediate >= 0 && immediate < count && immediate > local)
          report(
            result,
            flow.blockLabel(block),
            ControlFlowRule.blockOrder,
            s"block ${flow.blockId(block)} appears before its dominator ${flow.blockId(base + immediate)}"
          )
        merges(flow, facts, block, result)
        targets(flow, facts, block, result)
        local += 1
      }

      variables(flow, facts, function, result)
      termination(flow, facts, function, result)
      returns(facts, function, result)
    }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def merges(
      flow: ControlFlowFacts,
      facts: ModuleFacts,
      block: Int,
      result: mutable.Builder[RuleViolation, Vec[RuleViolation]]
  ): Unit = {
    val instructions = facts.instructions
    var mergeIndex   = -1
    var mergeCount   = 0
    var index        = flow.blockLabel(block) + 1
    while (index <= flow.blockEnd(block)) {
      instructions(index) match {
        case Instruction.LoopMerge(_, _, _) | Instruction.SelectionMerge(_, _) =>
          mergeCount += 1
          if (mergeCount == 1) mergeIndex = index
          else
            report(
              result,
              index,
              ControlFlowRule.mergePosition,
              "a block declares at most one merge instruction"
            )
        case _ =>
      }
      index += 1
    }
    if (mergeIndex >= 0) {
      val terminator = flow.blockTerminator(block)
      instructions(mergeIndex) match {
        case Instruction.LoopMerge(merge, continue, _) =>
          val correct = terminator >= 0 &&
            (instructions(terminator) match {
              case Instruction.Branch(_) | Instruction.BranchConditional(_, _, _, _) => true
              case _                                                                 => false
            })
          if (terminator != mergeIndex + 1 || !correct)
            report(
              result,
              mergeIndex,
              ControlFlowRule.mergePosition,
              "OpLoopMerge must immediately precede an OpBranch or OpBranchConditional"
            )
          if (flow.blockMerge(block) < 0 && facts.isDefined(Operand.id(merge)))
            report(
              result,
              mergeIndex,
              ControlFlowRule.mergeTarget,
              s"merge block ${Operand.id(merge)} must be a label in the same function"
            )
          if (flow.blockContinue(block) < 0 && facts.isDefined(Operand.id(continue)))
            report(
              result,
              mergeIndex,
              ControlFlowRule.mergeTarget,
              s"continue target ${Operand.id(continue)} must be a label in the same function"
            )
        case Instruction.SelectionMerge(merge, _) =>
          val correct = terminator >= 0 &&
            (instructions(terminator) match {
              case Instruction.BranchConditional(_, _, _, _) | Instruction.Switch(_, _, _) => true
              case _                                                                       => false
            })
          if (terminator != mergeIndex + 1 || !correct)
            report(
              result,
              mergeIndex,
              ControlFlowRule.mergePosition,
              "OpSelectionMerge must immediately precede an OpBranchConditional or OpSwitch"
            )
          if (flow.blockMerge(block) < 0 && facts.isDefined(Operand.id(merge)))
            report(
              result,
              mergeIndex,
              ControlFlowRule.mergeTarget,
              s"merge block ${Operand.id(merge)} must be a label in the same function"
            )
        case _ =>
      }
    }
  }

  private def targets(
      flow: ControlFlowFacts,
      facts: ModuleFacts,
      block: Int,
      result: mutable.Builder[RuleViolation, Vec[RuleViolation]]
  ): Unit = {
    val terminator = flow.blockTerminator(block)
    if (terminator >= 0) {
      facts.instructions(terminator) match {
        case Instruction.BranchConditional(_, whenTrue, whenFalse, _) =>
          if (facts.version >= 0x0106 && Operand.id(whenTrue) == Operand.id(whenFalse))
            report(
              result,
              terminator,
              ControlFlowRule.branchConditionalTargets,
              "True Label and False Label must be different"
            )
        case _ =>
      }
      ControlFlowFacts.foreachTarget(facts.instructions(terminator)) { id =>
        val target = flow.blockOfLabel(id)
        if (target < 0) {
          if (facts.isDefined(id))
            report(result, terminator, ControlFlowRule.blockTarget, s"branch target $id is not a label")
        } else if (flow.blockFunction(target) != flow.blockFunction(block))
          report(result, terminator, ControlFlowRule.blockTarget, s"branch target $id is a label of another function")
      }
    }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def variables(
      flow: ControlFlowFacts,
      facts: ModuleFacts,
      function: FunctionFlow,
      result: mutable.Builder[RuleViolation, Vec[RuleViolation]]
  ): Unit = {
    val instructions = facts.instructions
    val base         = function.firstBlock
    val count        = function.blockCount
    val entry        = base
    var past         = false
    var index        = flow.blockLabel(entry) + 1
    while (index <= flow.blockEnd(entry)) {
      instructions(index) match {
        case Instruction.Variable(_, _, storage, _) =>
          if (Operand.unsigned(storage) == StorageClass.Function && past)
            report(
              result,
              index,
              ControlFlowRule.variablePosition,
              "OpVariable must be the first instruction of the entry block"
            )
        case Instruction.Line(_, _, _) | Instruction.NoLine() =>
        case _                                                => past = true
      }
      index += 1
    }
    var local = 1
    while (local < count) {
      val block = base + local
      index = flow.blockLabel(block) + 1
      while (index <= flow.blockEnd(block)) {
        instructions(index) match {
          case Instruction.Variable(_, _, storage, _) if Operand.unsigned(storage) == StorageClass.Function =>
            report(
              result,
              index,
              ControlFlowRule.variablePosition,
              "OpVariable in a function must be in its first block"
            )
          case _ =>
        }
        index += 1
      }
      local += 1
    }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def termination(
      flow: ControlFlowFacts,
      facts: ModuleFacts,
      function: FunctionFlow,
      result: mutable.Builder[RuleViolation, Vec[RuleViolation]]
  ): Unit = {
    val instructions = facts.instructions
    val debugSets    = instructions.collect {
      case Instruction.ExtInstImport(dest, name)
          if {
            val set = LiteralString.decode(name.words)
            set.startsWith("NonSemantic.") || set == "OpenCL.DebugInfo.100" || set == "DebugInfo"
          } =>
        Operand.id(dest)
    }.toSet
    def debug(instruction: Instruction): Boolean = instruction match {
      case Instruction.ExtInst(_, _, set, _, _) => debugSets.contains(Operand.id(set))
      case _                                    => false
    }
    val end       = if (function.functionEnd >= 0) function.functionEnd else instructions.length - 1
    var index     = function.function
    var seenBlock = false
    var inBlock   = false
    while (index <= end) {
      val instruction = instructions(index)
      instruction match {
        case Instruction.Function(_, _, _, _) | Instruction.FunctionParameter(_, _) | Instruction.FunctionEnd() =>
        case Instruction.Line(_, _, _) | Instruction.NoLine()                                                   =>
        case _ if debug(instruction)                                                                            =>
        case Instruction.Label(_)                                                                               =>
          seenBlock = true
          inBlock = true
        case _ =>
          if (!seenBlock)
            report(
              result,
              index,
              ControlFlowRule.blockLabel,
              s"${instruction.opcode} must appear inside a block"
            )
          else if (!inBlock)
            report(
              result,
              index,
              ControlFlowRule.blockAfterTerminator,
              s"${instruction.opcode} appears after the termination of a block"
            )
          else {
            val block = flow.blockOf(index)
            if (block >= 0 && flow.blockTerminator(block) == index) inBlock = false
          }
      }
      index += 1
    }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def returns(
      facts: ModuleFacts,
      function: FunctionFlow,
      result: mutable.Builder[RuleViolation, Vec[RuleViolation]]
  ): Unit = {
    val instructions = facts.instructions
    val returnType   = instructions(function.function) match {
      case Instruction.Function(resultType, _, _, _) => Operand.id(resultType)
      case _                                         => -1
    }
    val known      = returnType >= 0 && facts.isDefined(returnType)
    val voidReturn = known && facts.typeOf(returnType) == SPIRVType.Void
    val end        = if (function.functionEnd >= 0) function.functionEnd else instructions.length - 1
    var index      = function.function
    while (index <= end) {
      instructions(index) match {
        case Instruction.Return() =>
          if (known && !voidReturn)
            report(result, index, ControlFlowRule.returnType, "OpReturn requires a function with void return type")
        case Instruction.ReturnValue(value) =>
          val valueId   = Operand.id(value)
          val valueType = if (facts.isDefined(valueId)) resultTypeOf(facts.definition(valueId)) else -1
          if (known && voidReturn)
            report(
              result,
              index,
              ControlFlowRule.returnType,
              "OpReturnValue requires a function with a non-void return type"
            )
          else if (known && valueType >= 0 && valueType != returnType)
            report(
              result,
              index,
              ControlFlowRule.returnType,
              s"OpReturnValue has type $valueType but the function returns $returnType"
            )
        case _ =>
      }
      index += 1
    }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def uniquePredecessors(flow: ControlFlowFacts, block: Int): Int = {
    var count = 0
    var index = 0
    while (index < flow.predecessorCount(block)) {
      val predecessor = flow.predecessor(block, index)
      var earlier     = 0
      var duplicate   = false
      while (!duplicate && earlier < index) {
        duplicate = flow.predecessor(block, earlier) == predecessor
        earlier += 1
      }
      if (!duplicate) count += 1
      index += 1
    }
    count
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def isPredecessor(flow: ControlFlowFacts, block: Int, predecessor: Int): Boolean = {
    var index = 0
    var found = false
    while (!found && index < flow.predecessorCount(block)) {
      found = flow.predecessor(block, index) == predecessor
      index += 1
    }
    found
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def phi(
      flow: ControlFlowFacts,
      facts: ModuleFacts,
      function: FunctionFlow,
      result: mutable.Builder[RuleViolation, Vec[RuleViolation]]
  ): Unit = {
    val instructions = facts.instructions
    val base         = function.firstBlock
    var local        = 0
    while (local < function.blockCount) {
      val block = base + local
      val entry = local == 0
      var index = flow.blockLabel(block) + 1
      var past  = false
      while (index <= flow.blockEnd(block)) {
        instructions(index) match {
          case Instruction.Phi(resultType, _, incoming) =>
            if (entry || past)
              report(
                result,
                index,
                ControlFlowRule.phiPosition,
                "OpPhi must appear in a non-entry block before all non-OpPhi instructions"
              )
            phiInstruction(flow, facts, function, block, index, resultType, incoming, result)
          case Instruction.Line(_, _, _) | Instruction.NoLine() =>
          case _                                                => past = true
        }
        index += 1
      }
      local += 1
    }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def phiInstruction(
      flow: ControlFlowFacts,
      facts: ModuleFacts,
      function: FunctionFlow,
      block: Int,
      index: Int,
      resultType: Operand,
      incoming: Vec[Operand],
      result: mutable.Builder[RuleViolation, Vec[RuleViolation]]
  ): Unit = {
    val typeId = Operand.id(resultType)
    if (facts.typeOf(typeId) == SPIRVType.Void)
      report(result, index, ControlFlowRule.phiVoid, "OpPhi must not have a void result type")
    val unique = uniquePredecessors(flow, block)
    if (incoming.length != unique)
      report(
        result,
        index,
        ControlFlowRule.phiPairs,
        s"OpPhi has ${incoming.length} incoming pairs but block ${flow.blockId(block)} has $unique predecessors"
      )
    var pair = 0
    while (pair < incoming.length) {
      val words       = incoming(pair).words
      val value       = words(0).raw
      val parent      = words(1).raw
      val parentBlock = flow.blockOfLabel(parent)
      if (parentBlock < 0) {
        if (facts.isDefined(parent))
          report(result, index, ControlFlowRule.phiParent, s"OpPhi parent $parent is not a label of this function")
      } else if (flow.blockFunction(parentBlock) != flow.blockFunction(block))
        report(result, index, ControlFlowRule.phiParent, s"OpPhi parent $parent is a label of another function")
      else {
        if (!isPredecessor(flow, block, parentBlock))
          report(
            result,
            index,
            ControlFlowRule.phiParent,
            s"OpPhi parent ${flow.blockId(parentBlock)} is not a predecessor of block ${flow.blockId(block)}"
          )
        var earlier   = 0
        var duplicate = false
        while (!duplicate && earlier < pair) {
          duplicate = incoming(earlier).words(1).raw == parent
          earlier += 1
        }
        if (duplicate)
          report(
            result,
            index,
            ControlFlowRule.phiDuplicate,
            s"OpPhi lists parent ${flow.blockId(parentBlock)} more than once"
          )
        if (facts.isDefined(value) && facts.isDefined(typeId) && facts.typeOf(typeId) != SPIRVType.Void) {
          val valueType = resultTypeOf(facts.definition(value))
          if (valueType != typeId)
            report(
              result,
              index,
              ControlFlowRule.phiType,
              s"OpPhi value $value has type $valueType, not $typeId"
            )
          val defBlock = flow.blockOf(facts.definitions(value))
          if (
            defBlock >= 0 && flow.blockFunction(defBlock) == flow.blockFunction(block) &&
            function.isReachable(parentBlock - function.firstBlock) &&
            !function.dominates(defBlock - function.firstBlock, parentBlock - function.firstBlock)
          )
            report(
              result,
              index,
              ControlFlowRule.phiDominance,
              s"OpPhi value $value is defined in block ${flow.blockId(defBlock)} which does not dominate parent ${flow.blockId(parentBlock)}"
            )
        }
      }
      pair += 1
    }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def dominance(
      flow: ControlFlowFacts,
      facts: ModuleFacts,
      function: FunctionFlow,
      result: mutable.Builder[RuleViolation, Vec[RuleViolation]]
  ): Unit = {
    val instructions = facts.instructions
    val base         = function.firstBlock
    val end          = if (function.functionEnd >= 0) function.functionEnd else instructions.length - 1
    var index        = function.function
    while (index <= end) {
      val useBlock = flow.blockOf(index)
      if (useBlock >= 0 && function.isReachable(useBlock - base)) {
        val instruction = instructions(index)
        instruction match {
          case Instruction.Phi(_, _, _) =>
          case _                        =>
            walkIdOperands(facts, instruction) { id =>
              val defIndex = if (id >= 0 && id < facts.definitions.length) facts.definitions(id) else -1
              if (defIndex >= 0 && defIndex < index) {
                val defBlock = flow.blockOf(defIndex)
                if (defBlock >= 0) {
                  if (
                    flow.blockFunction(defBlock) == flow.blockFunction(useBlock) &&
                    !function.dominates(defBlock - base, useBlock - base)
                  )
                    report(
                      result,
                      index,
                      ControlFlowRule.dominateUse,
                      s"id $id is defined in block ${flow.blockId(defBlock)} which does not dominate its use in block ${flow.blockId(useBlock)}"
                    )
                } else {
                  val definition  = instructions(defIndex)
                  val defFunction = flow.functionOf(defIndex)
                  val crosses     =
                    defFunction >= 0 && defFunction != flow.functionOf(index) &&
                      (definition match {
                        case Instruction.Function(_, _, _, _) | Instruction.Label(_) => false
                        case _                                                       => true
                      })
                  if (crosses)
                    report(
                      result,
                      index,
                      ControlFlowRule.dominateUse,
                      s"id $id is used outside the function that defines it"
                    )
                }
              }
            }
        }
      }
      index += 1
    }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def structured(
      flow: ControlFlowFacts,
      facts: ModuleFacts,
      function: FunctionFlow,
      result: mutable.Builder[RuleViolation, Vec[RuleViolation]]
  ): Unit = {
    if (facts.hasCapability(Capability.Shader.toLong) && function.blockCount > 0) {
      val instructions = facts.instructions
      val base         = function.firstBlock
      val count        = function.blockCount
      val isLoopHeader = Array.fill(count)(false)
      val isSwitch     = Array.fill(count)(false)
      val isSelection  = Array.fill(count)(false)
      var local        = 0
      while (local < count) {
        val block     = base + local
        val mergeInst = flow.blockMergeInstruction(block)
        if (mergeInst >= 0) instructions(mergeInst) match {
          case Instruction.LoopMerge(_, _, _)   => isLoopHeader(local) = true
          case Instruction.SelectionMerge(_, _) =>
            val terminator = flow.blockTerminator(block)
            val switch     = terminator >= 0 &&
              (instructions(terminator) match {
                case Instruction.Switch(_, _, _) => true
                case _                           => false
              })
            if (switch) isSwitch(local) = true else isSelection(local) = true
          case _ =>
        }
        local += 1
      }

      val mergeOwner = Array.fill(count)(-1)
      local = 0
      while (local < count) {
        val block     = base + local
        val mergeInst = flow.blockMergeInstruction(block)
        if (mergeInst >= 0) {
          val merge = flow.blockMerge(block)
          if (merge >= 0) {
            val mergeLocal = merge - base
            if (mergeLocal >= 0 && mergeLocal < count) {
              if (mergeOwner(mergeLocal) >= 0)
                report(
                  result,
                  mergeInst,
                  ControlFlowRule.mergeUnique,
                  s"block ${flow.blockId(merge)} is the merge block of ${flow.blockId(base + mergeOwner(mergeLocal))} and ${flow.blockId(block)}"
                )
              else mergeOwner(mergeLocal) = local
              if (
                function.isStructurallyReachable(local) &&
                (mergeLocal == local || !function.structurallyDominates(local, mergeLocal))
              )
                report(
                  result,
                  mergeInst,
                  ControlFlowRule.mergeDominate,
                  s"header ${flow.blockId(block)} does not strictly structurally dominate its merge block ${flow.blockId(merge)}"
                )
            }
          }
        }
        local += 1
      }

      local = 0
      while (local < count) {
        if (isLoopHeader(local)) {
          val block = base + local
          val merge = flow.blockMerge(block)
          val cont  = flow.blockContinue(block)
          if (merge >= 0 && cont >= 0) {
            val mergeInst = flow.blockMergeInstruction(block)
            if (merge == cont)
              report(
                result,
                mergeInst,
                ControlFlowRule.loopContinueDistinct,
                "the continue target and the merge block are the same block"
              )
            if (function.isStructurallyReachable(local)) {
              val contLocal = cont - base
              if (contLocal >= 0 && contLocal < count) {
                if (!function.structurallyDominates(local, contLocal))
                  report(
                    result,
                    mergeInst,
                    ControlFlowRule.loopContinueDominance,
                    s"the loop header ${flow.blockId(block)} does not structurally dominate the continue target ${flow.blockId(cont)}"
                  )
                val back = function.backEdgeBlock(local)
                if (back >= 0) {
                  if (!function.structurallyDominates(contLocal, back))
                    report(
                      result,
                      mergeInst,
                      ControlFlowRule.loopContinueDominance,
                      s"the continue target ${flow.blockId(cont)} does not structurally dominate the back-edge block ${flow.blockId(base +
                          back)}"
                    )
                  if (!function.structurallyPostDominates(back, contLocal))
                    report(
                      result,
                      mergeInst,
                      ControlFlowRule.loopContinuePostdominance,
                      s"the back-edge block ${flow.blockId(base + back)} does not structurally post dominate the continue target ${flow.blockId(cont)}"
                    )
                }
              }
            }
          }
        }
        local += 1
      }

      var edge = 0
      while (edge < function.backEdgeFrom.length) {
        val from = function.backEdgeFrom(edge)
        val to   = function.backEdgeTo(edge)
        if (function.isStructurallyReachable(from) && !isLoopHeader(to))
          report(
            result,
            flow.blockLabel(base + from),
            ControlFlowRule.loopBackEdge,
            s"the back edge ${flow.blockId(base + from)} -> ${flow.blockId(base + to)} does not branch to a loop header"
          )
        edge += 1
      }
      local = 0
      while (local < count) {
        if (isLoopHeader(local) && function.isStructurallyReachable(local)) {
          val latches = function.backEdgeCount(local)
          if (latches != 1)
            report(
              result,
              flow.blockLabel(base + local),
              ControlFlowRule.loopLatch,
              s"the loop header ${flow.blockId(base + local)} has $latches back-edge blocks but requires exactly one"
            )
        }
        local += 1
      }

      constructs(flow, function, isLoopHeader, isSelection, isSwitch, result)
      switches(flow, facts, function, isSwitch, result)
      selections(flow, facts, function, result)
    }
  }

  private def inConstruct(
      function: FunctionFlow,
      header: Int,
      merge: Int,
      continueTarget: Int,
      loop: Boolean,
      block: Int
  ): Boolean =
    function.structurallyDominates(header, block) &&
      (!loop || continueTarget < 0 || !function.structurallyDominates(continueTarget, block)) &&
      (merge < 0 || !function.structurallyDominates(merge, block))

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def constructs(
      flow: ControlFlowFacts,
      function: FunctionFlow,
      isLoopHeader: Array[Boolean],
      isSelection: Array[Boolean],
      isSwitch: Array[Boolean],
      result: mutable.Builder[RuleViolation, Vec[RuleViolation]]
  ): Unit = {
    val base  = function.firstBlock
    val count = function.blockCount
    var local = 0
    while (local < count) {
      val block = base + local
      val merge = flow.blockMerge(block)
      if (function.isStructurallyReachable(local) && merge >= 0) {
        val mergeLocal = merge - base
        if (mergeLocal >= 0 && mergeLocal < count) {
          val loop          = isLoopHeader(local)
          val continueLocal = if (loop) flow.blockContinue(block) - base else -1
          var at            = 0
          while (at < count) {
            if (inConstruct(function, local, mergeLocal, continueLocal, loop, at)) {
              var successor = 0
              while (successor < flow.successorCount(base + at)) {
                val to = flow.successor(base + at, successor) - base
                if (
                  !inConstruct(function, local, mergeLocal, continueLocal, loop, to) &&
                  !structuredExit(flow, function, mergeLocal, continueLocal, loop, at, to)
                )
                  report(
                    result,
                    math.max(flow.blockTerminator(base + at), flow.blockLabel(base + at)),
                    ControlFlowRule.constructExit,
                    s"block ${flow.blockId(base +
                        at)} exits the construct of ${flow.blockId(block)} to ${flow.blockId(base + to)}"
                  )
                successor += 1
              }
              if (at != local) {
                var predecessor = 0
                while (predecessor < flow.predecessorCount(base + at)) {
                  val from = flow.predecessor(base + at, predecessor) - base
                  if (
                    from >= 0 && from < count && function.isStructurallyReachable(from) &&
                    !inConstruct(function, local, mergeLocal, continueLocal, loop, from)
                  )
                    report(
                      result,
                      flow.blockLabel(base + at),
                      ControlFlowRule.constructEntry,
                      s"block ${flow.blockId(base + from)} enters the construct of ${flow.blockId(block)} without branching to its header"
                    )
                  predecessor += 1
                }
              }
              if (
                at != local && function.isStructurallyReachable(at) &&
                (isLoopHeader(at) || isSelection(at) || isSwitch(at))
              ) {
                val nested = flow.blockMerge(base + at)
                if (
                  nested >= 0 &&
                  !inConstruct(function, local, mergeLocal, continueLocal, loop, nested - base)
                )
                  report(
                    result,
                    flow.blockLabel(base + at),
                    ControlFlowRule.constructMerge,
                    s"the construct of ${flow.blockId(block)} contains header ${flow.blockId(base + at)} but not its merge block ${flow.blockId(nested)}"
                  )
              }
            }
            at += 1
          }
          if (loop && continueLocal >= 0 && continueLocal != local) {
            var predecessor = 0
            while (predecessor < flow.predecessorCount(base + continueLocal)) {
              val from = flow.predecessor(base + continueLocal, predecessor) - base
              if (
                from >= 0 && from < count && function.isStructurallyReachable(from) &&
                !inConstruct(function, local, mergeLocal, continueLocal, loop = true, from) &&
                !isBackEdge(function, from, continueLocal)
              )
                report(
                  result,
                  flow.blockLabel(base + from),
                  ControlFlowRule.constructEntry,
                  s"block ${flow.blockId(base + from)} branches to the continue target ${flow.blockId(base +
                      continueLocal)} but is not in the loop construct of ${flow.blockId(block)}"
                )
              predecessor += 1
            }
            val back = function.backEdgeBlock(local)
            if (back >= 0) {
              at = 0
              while (at < count) {
                if (
                  function.structurallyDominates(continueLocal, at) &&
                  function.structurallyPostDominates(back, at)
                ) {
                  var successor = 0
                  while (successor < flow.successorCount(base + at)) {
                    val to     = flow.successor(base + at, successor) - base
                    val inside =
                      function.structurallyDominates(continueLocal, to) &&
                        function.structurallyPostDominates(back, to)
                    if (!inside && to != local && to != mergeLocal)
                      report(
                        result,
                        math.max(flow.blockTerminator(base + at), flow.blockLabel(base + at)),
                        ControlFlowRule.constructExit,
                        s"block ${flow.blockId(base +
                            at)} exits the continue construct of ${flow.blockId(block)} to ${flow.blockId(base + to)}"
                      )
                    successor += 1
                  }
                }
                at += 1
              }
            }
          }
        }
      }
      local += 1
    }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def switches(
      flow: ControlFlowFacts,
      facts: ModuleFacts,
      function: FunctionFlow,
      isSwitch: Array[Boolean],
      result: mutable.Builder[RuleViolation, Vec[RuleViolation]]
  ): Unit = {
    val instructions = facts.instructions
    val base         = function.firstBlock
    val count        = function.blockCount
    var local        = 0
    while (local < count) {
      if (isSwitch(local) && function.isStructurallyReachable(local)) {
        val block      = base + local
        val terminator = flow.blockTerminator(block)
        val merge      = flow.blockMerge(block)
        if (terminator >= 0) instructions(terminator) match {
          case Instruction.Switch(_, default, targets) =>
            val mergeLocal           = if (merge >= 0) merge - base else -1
            def check(id: Int): Unit = {
              val target      = flow.blockOfLabel(id)
              val targetLocal = if (target >= 0) target - base else -1
              if (
                targetLocal >= 0 && targetLocal < count && targetLocal != mergeLocal &&
                function.isStructurallyReachable(targetLocal) &&
                !function.structurallyDominates(local, targetLocal)
              )
                report(
                  result,
                  terminator,
                  ControlFlowRule.switchHeader,
                  s"the switch header ${flow.blockId(block)} does not structurally dominate its case target ${flow.blockId(target)}"
                )
            }
            check(Operand.id(default))
            var target = 0
            while (target < targets.length) {
              val label = targets(target).words.last.raw
              check(label)
              var earlier = -1
              var before  = target - 1
              while (earlier < 0 && before >= 0) {
                if (targets(before).words.last.raw == label) earlier = before
                before -= 1
              }
              if (earlier >= 0 && earlier != target - 1)
                report(
                  result,
                  terminator,
                  ControlFlowRule.switchTargetOrder,
                  s"the switch target $label appears again after a non-consecutive target"
                )
              target += 1
            }
            if (mergeLocal >= 0) caseConstructs(flow, function, block, terminator, default, targets, mergeLocal, result)
          case _ =>
        }
      }
      local += 1
    }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def caseConstructs(
      flow: ControlFlowFacts,
      function: FunctionFlow,
      header: Int,
      terminator: Int,
      default: Operand,
      targets: Vec[Operand],
      mergeLocal: Int,
      result: mutable.Builder[RuleViolation, Vec[RuleViolation]]
  ): Unit = {
    val base  = function.firstBlock
    val count = function.blockCount

    val slotOf    = Array.fill(count)(-1)
    val slotBlock = new Array[Int](targets.length + 1)
    val firstPos  = Array.fill(targets.length + 1)(-1)
    val lastPos   = Array.fill(targets.length + 1)(-1)
    var slots     = 0

    def slot(id: Int, position: Int): Int = {
      val block = flow.blockOfLabel(id)
      val local = if (block >= 0 && flow.blockFunction(block) == flow.blockFunction(header)) block - base else -1
      if (local < 0 || local >= count || local == mergeLocal) -1
      else {
        var found = slotOf(local)
        if (found < 0) {
          found = slots
          slots += 1
          slotOf(local) = found
          slotBlock(found) = local
        }
        if (position >= 0) {
          if (firstPos(found) < 0) firstPos(found) = position
          lastPos(found) = position
        }
        found
      }
    }

    val defaultSlot = slot(Operand.id(default), -1)
    var position    = 0
    while (position < targets.length) {
      val _ = slot(targets(position).words.last.raw, position)
      position += 1
    }

    if (slots > 0) {
      val mergeDominated = Array.fill(count)(-1)
      val owner          = Array.fill(count)(-2)
      val path           = new Array[Int](count)

      var at = 0
      while (at < count) {
        if (mergeDominated(at) < 0) {
          var current = at
          var top     = 0
          var value   = -1
          while (value < 0)
            if (current == mergeLocal) value = 1
            else if (mergeDominated(current) >= 0) value = mergeDominated(current)
            else {
              path(top) = current
              top += 1
              val parent = function.structuralParent(current)
              if (parent < 0 || parent >= count || parent == current) value = 0
              else current = parent
            }
          var index = 0
          while (index < top) {
            mergeDominated(path(index)) = value
            index += 1
          }
          if (mergeDominated(current) < 0) mergeDominated(current) = value
        }
        at += 1
      }

      at = 0
      while (at < count) {
        if (owner(at) == -2) {
          var current = at
          var top     = 0
          var found   = -2
          while (found == -2)
            if (mergeDominated(current) == 1) found = -1
            else if (owner(current) != -2) found = owner(current)
            else if (slotOf(current) >= 0) found = slotOf(current)
            else {
              path(top) = current
              top += 1
              val parent = function.structuralParent(current)
              if (parent < 0 || parent >= count || parent == current) found = -1
              else current = parent
            }
          var index = 0
          while (index < top) {
            owner(path(index)) = found
            index += 1
          }
          if (owner(current) == -2) owner(current) = found
        }
        at += 1
      }

      val exitTarget    = Array.fill(slots)(-1)
      val entrySource   = Array.fill(slots)(-1)
      val exitReported  = Array.fill(slots)(false)
      val entryReported = Array.fill(slots)(false)
      var exitCase      = false
      at = 0
      while (at < count) {
        val source = owner(at)
        if (source >= 0) {
          var edge = 0
          while (edge < flow.successorCount(base + at)) {
            val to      = flow.successor(base + at, edge) - base
            val toOwner = if (to >= 0 && to < count) owner(to) else -1
            val toSlot  = if (to >= 0 && to < count) slotOf(to) else -1
            val inside  =
              toOwner >= 0 &&
                (toOwner == source || function.structurallyDominates(slotBlock(source), slotBlock(toOwner)))
            if (!inside) {
              if (toSlot >= 0) {
                if (exitTarget(source) < 0) exitTarget(source) = toSlot
                else if (exitTarget(source) != toSlot && !exitReported(source)) {
                  exitReported(source) = true
                  report(
                    result,
                    terminator,
                    ControlFlowRule.switchCaseSingleExit,
                    s"the case construct that targets ${flow.blockId(slotBlock(source))} branches to more than one other case construct"
                  )
                }
                if (entrySource(toSlot) < 0) entrySource(toSlot) = source
                else if (entrySource(toSlot) != source && !entryReported(toSlot)) {
                  entryReported(toSlot) = true
                  report(
                    result,
                    terminator,
                    ControlFlowRule.switchCaseSingleEntry,
                    s"the case construct that targets ${flow.blockId(slotBlock(toSlot))} is branched to by more than one other case construct"
                  )
                }
              } else if (
                to != mergeLocal && !exitCase &&
                function.structurallyDominates(header - base, to) &&
                !function.structurallyDominates(mergeLocal, to) &&
                !structuredExit(flow, function, mergeLocal, -1, loop = false, at, to)
              ) {
                exitCase = true
                report(
                  result,
                  terminator,
                  ControlFlowRule.switchCaseExit,
                  s"the case construct that targets ${flow.blockId(slotBlock(source))} branches to ${flow.blockId(base + to)}, which is not a case target, the switch merge, or a structured exit"
                )
              }
            }
            edge += 1
          }
        }
        at += 1
      }

      var source = 0
      while (source < slots) {
        val target = exitTarget(source)
        if (target >= 0 && lastPos(source) >= 0) {
          if (lastPos(target) >= 0) {
            if (lastPos(source) + 1 != firstPos(target))
              report(
                result,
                terminator,
                ControlFlowRule.switchCaseFallThrough,
                s"the case construct that targets ${flow.blockId(slotBlock(source))} does not immediately precede its fall-through target ${flow.blockId(slotBlock(target))} in the OpSwitch target list"
              )
          } else if (defaultSlot >= 0) {
            val afterDefault = exitTarget(defaultSlot)
            if (afterDefault >= 0 && lastPos(afterDefault) >= 0 && lastPos(source) + 1 != firstPos(afterDefault))
              report(
                result,
                terminator,
                ControlFlowRule.switchCaseFallThroughDefault,
                s"the case construct that targets ${flow.blockId(slotBlock(source))} does not immediately precede the case construct ${flow.blockId(slotBlock(afterDefault))} reached through the Default case construct in the OpSwitch target list"
              )
          }
        }
        source += 1
      }
    }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def selections(
      flow: ControlFlowFacts,
      facts: ModuleFacts,
      function: FunctionFlow,
      result: mutable.Builder[RuleViolation, Vec[RuleViolation]]
  ): Unit = {
    val instructions = facts.instructions
    val base         = function.firstBlock
    val count        = function.blockCount
    val declared     = Array.fill(count)(false)
    var local        = 0
    while (local < count) {
      val block = base + local
      val merge = flow.blockMerge(block)
      if (merge >= 0 && merge - base >= 0 && merge - base < count) declared(merge - base) = true
      val cont = flow.blockContinue(block)
      if (cont >= 0 && cont - base >= 0 && cont - base < count) declared(cont - base) = true
      local += 1
    }
    local = 0
    while (local < count) {
      val block      = base + local
      val terminator = flow.blockTerminator(block)
      if (terminator >= 0 && function.isStructurallyReachable(local)) {
        val mergeInst = flow.blockMergeInstruction(block)
        val selection = mergeInst >= 0 &&
          (instructions(mergeInst) match {
            case Instruction.SelectionMerge(_, _) => true
            case _                                => false
          })
        instructions(terminator) match {
          case Instruction.BranchConditional(_, whenTrue, whenFalse, _) =>
            val trueId     = Operand.id(whenTrue)
            val falseId    = Operand.id(whenFalse)
            val trueBlock  = flow.blockOfLabel(trueId)
            val falseBlock = flow.blockOfLabel(falseId)
            val trueSeen   = trueBlock >= 0 && trueBlock - base >= 0 && trueBlock - base < count &&
              declared(trueBlock - base)
            val falseSeen = falseBlock >= 0 && falseBlock - base >= 0 && falseBlock - base < count &&
              declared(falseBlock - base)
            if (trueId != falseId && !trueSeen && !falseSeen && !selection)
              report(
                result,
                terminator,
                ControlFlowRule.selectionStructured,
                "a conditional branch with two unmerged targets requires OpSelectionMerge"
              )
          case Instruction.Switch(_, _, _) =>
            if (!selection)
              report(result, terminator, ControlFlowRule.selectionStructured, "OpSwitch requires OpSelectionMerge")
          case _ =>
        }
      }
      local += 1
    }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def isBackEdge(function: FunctionFlow, from: Int, to: Int): Boolean = {
    var index = 0
    var found = false
    while (!found && index < function.backEdgeFrom.length) {
      found = function.backEdgeFrom(index) == from && function.backEdgeTo(index) == to
      index += 1
    }
    found
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def backEdgeHeaderOfBlock(function: FunctionFlow, from: Int): Int = {
    var index = 0
    var found = -1
    while (found < 0 && index < function.backEdgeFrom.length) {
      if (function.backEdgeFrom(index) == from) found = function.backEdgeTo(index)
      index += 1
    }
    found
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def structuredExit(
      flow: ControlFlowFacts,
      function: FunctionFlow,
      merge: Int,
      continueTarget: Int,
      loop: Boolean,
      from: Int,
      to: Int
  ): Boolean =
    if (merge >= 0 && to == merge) true
    else if (loop && continueTarget >= 0 && to == continueTarget) true
    else if (isBackEdge(function, from, to)) true
    else {
      val backHeader = backEdgeHeaderOfBlock(function, from)
      val backMerge  =
        if (backHeader >= 0) flow.blockMerge(function.firstBlock + backHeader) - function.firstBlock else -1
      if (backHeader >= 0 && to == backMerge) true
      else {
        var current = from
        var allowed = false
        var done    = false
        while (!done && !allowed) {
          val parent = function.structuralParent(current)
          if (parent < 0 || parent >= function.blockCount || parent == current) done = true
          else {
            val index       = function.firstBlock + parent
            val parentMerge = flow.blockMerge(index) - function.firstBlock
            val parentCont  = flow.blockContinue(index) - function.firstBlock
            if ((parentMerge >= 0 && to == parentMerge) || (parentCont >= 0 && to == parentCont)) allowed = true
            current = parent
          }
        }
        allowed
      }
    }
}
