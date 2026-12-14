package net.kurobako.gemstone.isa.spirv

import assembly.*
import net.kurobako.gemstone.testing.*
import scala.collection.mutable

class ControlFlowSuite extends Suite {

  private case class Witness(valid: String, broken: String, expected: Vector[String] = Vector.empty) {
    def rules(id: String): Vector[String] = if (expected.isEmpty) Vector(id) else expected
  }

  private val prelude: String =
    """OpCapability Shader
      |%dbgset = OpExtInstImport "DebugInfo"
      |OpMemoryModel Logical GLSL450
      |OpEntryPoint GLCompute %main "main"
      |OpExecutionMode %main LocalSize 1 1 1
      |%void = OpTypeVoid
      |%bool = OpTypeBool
      |%int = OpTypeInt 32 0
      |%one = OpConstant %int 1
      |%true = OpConstantTrue %bool
      |%fn = OpTypeFunction %void
      |%ifn = OpTypeFunction %int
      |%ptr = OpTypePointer Function %int
      |""".stripMargin

  private def fn(text: String): String =
    s"$prelude%main = OpFunction %void None %fn\n$text\nOpFunctionEnd"

  private def module(text: String): String = s"$prelude$text"

  private def rules(source: String): Vector[String] = {
    val assembled = assemble(source)
    ControlFlowCheck.violations(ModuleFacts.of(assembled)).map(_.rule).toVector
  }

  private def accepted(source: String)(using munit.Location): Unit =
    assertEquals(rules(source), Vector.empty[String])

  private def rejects(source: String, rule: String)(using munit.Location): Unit = {
    val reported = rules(source)
    assert(reported.contains(rule), s"$rule not reported, found $reported")
  }

  private val selection: String =
    """%entry = OpLabel
      |OpSelectionMerge %merge None
      |OpBranchConditional %true %then %else
      |%then = OpLabel
      |OpBranch %merge
      |%else = OpLabel
      |OpBranch %merge
      |%merge = OpLabel
      |OpReturn""".stripMargin

  private val loop: String =
    """%entry = OpLabel
      |OpBranch %header
      |%header = OpLabel
      |OpLoopMerge %merge %continue None
      |OpBranchConditional %true %body %merge
      |%body = OpLabel
      |OpBranch %continue
      |%continue = OpLabel
      |OpBranch %header
      |%merge = OpLabel
      |OpReturn""".stripMargin

  private val witnesses: Map[String, Witness] = Map(
    "L3.block.label" -> Witness(
      fn("%p = OpFunctionParameter %ptr\n%dbg = OpExtInst %void %dbgset 28 %one %p %one\n%entry = OpLabel\nOpReturn"),
      fn("%x = OpIAdd %int %one %one\n%entry = OpLabel\nOpReturn")
    ),
    "L3.block.terminate" -> Witness(
      fn("%entry = OpLabel\nOpReturn"),
      fn("%entry = OpLabel")
    ),
    "L3.block.after-terminator" -> Witness(
      fn("%entry = OpLabel\nOpReturn"),
      fn("%entry = OpLabel\nOpReturn\n%x = OpIAdd %int %one %one")
    ),
    "L3.block.target" -> Witness(
      module("""%main = OpFunction %void None %fn
               |%entry = OpLabel
               |OpBranch %next
               |%next = OpLabel
               |OpReturn
               |OpFunctionEnd""".stripMargin),
      module("""%main = OpFunction %void None %fn
               |%entry = OpLabel
               |OpBranch %other
               |OpFunctionEnd
               |%helper = OpFunction %void None %fn
               |%helper_entry = OpLabel
               |OpBranch %other
               |%other = OpLabel
               |OpReturn
               |OpFunctionEnd""".stripMargin)
    ),
    "L3.block.entry" -> Witness(
      fn("%entry = OpLabel\nOpReturn"),
      fn("""%entry = OpLabel
           |OpLoopMerge %merge %continue None
           |OpBranch %continue
           |%continue = OpLabel
           |OpBranch %entry
           |%merge = OpLabel
           |OpReturn""".stripMargin)
    ),
    "L3.block.order" -> Witness(
      fn("""%entry = OpLabel
           |OpBranch %a
           |%a = OpLabel
           |OpBranch %b
           |%b = OpLabel
           |OpReturn""".stripMargin),
      fn("""%entry = OpLabel
           |OpBranch %a
           |%b = OpLabel
           |OpBranch %a
           |%a = OpLabel
           |OpLoopMerge %exit %b None
           |OpBranchConditional %true %b %exit
           |%exit = OpLabel
           |OpReturn""".stripMargin)
    ),
    "L3.merge.target" -> Witness(
      fn(loop),
      fn("""%entry = OpLabel
           |OpBranch %header
           |%header = OpLabel
           |OpLoopMerge %int %continue None
           |OpBranch %continue
           |%continue = OpLabel
           |OpBranch %header""".stripMargin)
    ),
    "L3.merge.position" -> Witness(
      fn(selection),
      fn("""%entry = OpLabel
           |OpSelectionMerge %merge None
           |OpNop
           |OpBranchConditional %true %a %merge
           |%a = OpLabel
           |OpBranch %merge
           |%merge = OpLabel
           |OpReturn""".stripMargin)
    ),
    "L3.phi.position" -> Witness(
      fn("""%entry = OpLabel
           |OpBranch %next
           |%next = OpLabel
           |%phi = OpPhi %int %one %entry
           |OpReturn""".stripMargin),
      fn("""%entry = OpLabel
           |OpBranch %next
           |%next = OpLabel
           |%x = OpIAdd %int %one %one
           |%phi = OpPhi %int %one %entry
           |OpReturn""".stripMargin)
    ),
    "L3.variable.position" -> Witness(
      fn("%entry = OpLabel\n%var = OpVariable %ptr Function\nOpReturn"),
      fn("%entry = OpLabel\n%x = OpIAdd %int %one %one\n%var = OpVariable %ptr Function\nOpReturn")
    ),
    "L3.return.type" -> Witness(
      fn("%entry = OpLabel\nOpReturn"),
      module("""%main = OpFunction %int None %ifn
               |%entry = OpLabel
               |OpReturn
               |OpFunctionEnd""".stripMargin)
    ),
    "L3.phi.pairs" -> Witness(
      fn("""%entry = OpLabel
           |OpBranch %next
           |%next = OpLabel
           |%phi = OpPhi %int %one %entry
           |OpReturn""".stripMargin),
      fn("""%entry = OpLabel
           |OpSelectionMerge %merge None
           |OpBranchConditional %true %a %b
           |%a = OpLabel
           |OpBranch %merge
           |%b = OpLabel
           |OpBranch %merge
           |%merge = OpLabel
           |%phi = OpPhi %int %one %a
           |OpReturn""".stripMargin)
    ),
    "L3.phi.parent" -> Witness(
      fn("""%entry = OpLabel
           |OpBranch %next
           |%next = OpLabel
           |%phi = OpPhi %int %one %entry
           |OpReturn""".stripMargin),
      fn("""%entry = OpLabel
           |OpBranch %next
           |%next = OpLabel
           |%phi = OpPhi %int %one %later
           |OpBranch %later
           |%later = OpLabel
           |OpReturn""".stripMargin)
    ),
    "L3.phi.duplicate" -> Witness(
      fn("""%entry = OpLabel
           |OpBranch %next
           |%next = OpLabel
           |%phi = OpPhi %int %one %entry
           |OpReturn""".stripMargin),
      fn("""%entry = OpLabel
           |OpSelectionMerge %merge None
           |OpBranchConditional %true %a %b
           |%a = OpLabel
           |OpBranch %merge
           |%b = OpLabel
           |OpBranch %merge
           |%merge = OpLabel
           |%phi = OpPhi %int %one %a %one %a
           |OpReturn""".stripMargin)
    ),
    "L3.phi.type" -> Witness(
      fn("""%entry = OpLabel
           |OpBranch %next
           |%next = OpLabel
           |%phi = OpPhi %int %one %entry
           |OpReturn""".stripMargin),
      fn("""%entry = OpLabel
           |OpBranch %next
           |%next = OpLabel
           |%phi = OpPhi %bool %one %entry
           |OpReturn""".stripMargin)
    ),
    "L3.phi.void" -> Witness(
      fn("""%entry = OpLabel
           |OpBranch %next
           |%next = OpLabel
           |%phi = OpPhi %int %one %entry
           |OpReturn""".stripMargin),
      fn("""%entry = OpLabel
           |OpBranch %next
           |%next = OpLabel
           |%phi = OpPhi %void %one %entry
           |OpReturn""".stripMargin)
    ),
    "L3.phi.dominance" -> Witness(
      fn("""%entry = OpLabel
           |OpSelectionMerge %merge None
           |OpBranchConditional %true %a %b
           |%a = OpLabel
           |%x = OpIAdd %int %one %one
           |OpBranch %merge
           |%b = OpLabel
           |OpBranch %merge
           |%merge = OpLabel
           |%phi = OpPhi %int %x %a %one %b
           |OpReturn""".stripMargin),
      fn("""%entry = OpLabel
           |OpSelectionMerge %merge None
           |OpBranchConditional %true %a %b
           |%a = OpLabel
           |%x = OpIAdd %int %one %one
           |OpBranch %merge
           |%b = OpLabel
           |OpBranch %merge
           |%merge = OpLabel
           |%phi = OpPhi %int %x %b %one %a
           |OpReturn""".stripMargin)
    ),
    "L3.dom.use" -> Witness(
      fn("""%entry = OpLabel
           |OpBranch %a
           |%a = OpLabel
           |%x = OpIAdd %int %one %one
           |OpBranch %b
           |%b = OpLabel
           |%y = OpIAdd %int %x %one
           |OpReturn""".stripMargin),
      fn("""%entry = OpLabel
           |OpSelectionMerge %merge None
           |OpBranchConditional %true %a %b
           |%a = OpLabel
           |%x = OpIAdd %int %one %one
           |OpBranch %merge
           |%b = OpLabel
           |%y = OpIAdd %int %x %one
           |OpBranch %merge
           |%merge = OpLabel
           |OpReturn""".stripMargin)
    ),
    "L3.merge.unique" -> Witness(
      fn(selection),
      fn("""%entry = OpLabel
           |OpBranch %h2
           |%h1 = OpLabel
           |OpSelectionMerge %merge None
           |OpSwitch %one %merge 1 %merge
           |%h2 = OpLabel
           |OpSelectionMerge %merge None
           |OpBranchConditional %true %x %y
           |%x = OpLabel
           |OpBranch %merge
           |%y = OpLabel
           |OpBranch %merge
           |%merge = OpLabel
           |OpReturn""".stripMargin)
    ),
    "L3.merge.dominate" -> Witness(
      fn(selection),
      fn("""%entry = OpLabel
           |OpBranch %merge
           |%merge = OpLabel
           |OpBranch %header
           |%header = OpLabel
           |OpSelectionMerge %merge None
           |OpBranchConditional %true %a %b
           |%a = OpLabel
           |OpBranch %exit
           |%b = OpLabel
           |OpBranch %exit
           |%exit = OpLabel
           |OpReturn""".stripMargin)
    ),
    "L3.loop.back-edge" -> Witness(
      fn(loop),
      fn("""%entry = OpLabel
           |OpBranch %a
           |%a = OpLabel
           |OpBranch %b
           |%b = OpLabel
           |OpBranch %a""".stripMargin)
    ),
    "L3.loop.latch" -> Witness(
      fn(loop),
      fn("""%entry = OpLabel
           |OpBranch %header
           |%header = OpLabel
           |OpLoopMerge %merge %continue None
           |OpBranchConditional %true %continue %body
           |%continue = OpLabel
           |OpBranch %header
           |%body = OpLabel
           |OpBranch %header
           |%merge = OpLabel
           |OpReturn""".stripMargin)
    ),
    "L3.loop.continue-distinct" -> Witness(
      fn(loop),
      fn("""%entry = OpLabel
           |OpBranch %header
           |%header = OpLabel
           |OpLoopMerge %merge %merge None
           |OpBranch %merge
           |%merge = OpLabel
           |OpBranch %header""".stripMargin)
    ),
    "L3.loop.continue-dominance" -> Witness(
      fn(loop),
      fn("""%entry = OpLabel
           |OpBranch %header
           |%header = OpLabel
           |OpLoopMerge %merge %continue None
           |OpBranch %continue
           |%continue = OpLabel
           |OpBranch %merge
           |%merge = OpLabel
           |OpBranch %header""".stripMargin)
    ),
    "L3.loop.continue-postdominance" -> Witness(
      fn(loop),
      fn("""%entry = OpLabel
           |OpBranch %header
           |%header = OpLabel
           |OpLoopMerge %merge %continue None
           |OpBranch %body
           |%body = OpLabel
           |OpBranch %continue
           |%continue = OpLabel
           |OpBranchConditional %true %latch %merge
           |%latch = OpLabel
           |OpBranch %header
           |%merge = OpLabel
           |OpReturn""".stripMargin)
    ),
    "L3.construct.exit" -> Witness(
      fn(selection),
      fn("""%entry = OpLabel
           |OpSelectionMerge %outer_merge None
           |OpBranchConditional %true %header %outer_other
           |%header = OpLabel
           |OpSelectionMerge %merge None
           |OpBranchConditional %true %then %else
           |%then = OpLabel
           |OpBranch %outer_other
           |%else = OpLabel
           |OpBranch %merge
           |%outer_other = OpLabel
           |OpBranch %outer_merge
           |%merge = OpLabel
           |OpBranch %outer_merge
           |%outer_merge = OpLabel
           |OpReturn""".stripMargin)
    ),
    "L3.construct.entry" -> Witness(
      fn(loop),
      fn("""%entry = OpLabel
           |OpBranch %header
           |%header = OpLabel
           |OpLoopMerge %merge %continue None
           |OpBranch %inner
           |%inner = OpLabel
           |OpLoopMerge %inner_merge %inner_continue None
           |OpBranchConditional %true %inner_body %inner_merge
           |%inner_body = OpLabel
           |OpBranch %inner_continue
           |%inner_continue = OpLabel
           |OpBranch %inner
           |%inner_merge = OpLabel
           |OpBranch %continue
           |%continue = OpLabel
           |OpBranch %header
           |%merge = OpLabel
           |OpBranch %inner""".stripMargin)
    ),
    "L3.construct.merge" -> Witness(
      fn(loop),
      fn("""%entry = OpLabel
           |OpBranch %header
           |%header = OpLabel
           |OpLoopMerge %merge %continue None
           |OpBranch %inner
           |%inner = OpLabel
           |OpSelectionMerge %merge None
           |OpBranchConditional %true %a %b
           |%a = OpLabel
           |OpBranch %continue
           |%b = OpLabel
           |OpBranch %merge
           |%continue = OpLabel
           |OpBranch %header
           |%merge = OpLabel
           |OpReturn""".stripMargin),
      expected = Vector("L3.merge.unique", "L3.merge.dominate", "L3.construct.merge")
    ),
    "L3.switch.header" -> Witness(
      fn("""%entry = OpLabel
           |OpBranch %header
           |%header = OpLabel
           |OpSelectionMerge %merge None
           |OpSwitch %one %merge 1 %a 2 %b
           |%a = OpLabel
           |OpBranch %merge
           |%b = OpLabel
           |OpBranch %merge
           |%merge = OpLabel
           |OpReturn""".stripMargin),
      fn("""%entry = OpLabel
           |OpSelectionMerge %outer_merge None
           |OpBranchConditional %true %header %sidetrack
           |%header = OpLabel
           |OpSelectionMerge %merge None
           |OpSwitch %one %merge 1 %outer_merge
           |%sidetrack = OpLabel
           |OpBranch %outer_merge
           |%merge = OpLabel
           |OpBranch %outer_merge
           |%outer_merge = OpLabel
           |OpReturn""".stripMargin)
    ),
    "L3.switch.target-order" -> Witness(
      fn("""%entry = OpLabel
           |OpBranch %header
           |%header = OpLabel
           |OpSelectionMerge %merge None
           |OpSwitch %one %merge 1 %a 2 %b
           |%a = OpLabel
           |OpBranch %merge
           |%b = OpLabel
           |OpBranch %merge
           |%merge = OpLabel
           |OpReturn""".stripMargin),
      fn("""%entry = OpLabel
           |OpBranch %header
           |%header = OpLabel
           |OpSelectionMerge %merge None
           |OpSwitch %one %merge 1 %a 2 %b 3 %a
           |%a = OpLabel
           |OpBranch %merge
           |%b = OpLabel
           |OpBranch %merge
           |%merge = OpLabel
           |OpReturn""".stripMargin)
    ),
    "L3.switch.case-fall-through" -> Witness(
      fn("""%entry = OpLabel
           |OpSelectionMerge %merge None
           |OpSwitch %one %merge 1 %a 2 %b
           |%a = OpLabel
           |OpBranch %b
           |%b = OpLabel
           |OpBranch %merge
           |%merge = OpLabel
           |OpReturn""".stripMargin),
      fn("""%entry = OpLabel
           |OpSelectionMerge %merge None
           |OpSwitch %one %merge 2 %b 1 %a
           |%a = OpLabel
           |OpBranch %b
           |%b = OpLabel
           |OpBranch %merge
           |%merge = OpLabel
           |OpReturn""".stripMargin)
    ),
    "L3.switch.case-fall-through-default" -> Witness(
      fn("""%entry = OpLabel
           |OpSelectionMerge %merge None
           |OpSwitch %one %d 1 %a 2 %b
           |%a = OpLabel
           |OpBranch %d
           |%d = OpLabel
           |OpBranch %b
           |%b = OpLabel
           |OpBranch %merge
           |%merge = OpLabel
           |OpReturn""".stripMargin),
      fn("""%entry = OpLabel
           |OpSelectionMerge %merge None
           |OpSwitch %one %d 2 %b 1 %a
           |%a = OpLabel
           |OpBranch %d
           |%d = OpLabel
           |OpBranch %b
           |%b = OpLabel
           |OpBranch %merge
           |%merge = OpLabel
           |OpReturn""".stripMargin)
    ),
    "L3.switch.case-single-entry" -> Witness(
      fn("""%entry = OpLabel
           |OpSelectionMerge %merge None
           |OpSwitch %one %d 1 %a 2 %c
           |%d = OpLabel
           |OpBranch %merge
           |%a = OpLabel
           |OpBranch %c
           |%c = OpLabel
           |OpBranch %merge
           |%merge = OpLabel
           |OpReturn""".stripMargin),
      fn("""%entry = OpLabel
           |OpSelectionMerge %merge None
           |OpSwitch %one %d 1 %a 2 %c
           |%d = OpLabel
           |OpBranch %c
           |%a = OpLabel
           |OpBranch %c
           |%c = OpLabel
           |OpBranch %merge
           |%merge = OpLabel
           |OpReturn""".stripMargin)
    ),
    "L3.switch.case-single-exit" -> Witness(
      fn("""%entry = OpLabel
           |OpSelectionMerge %merge None
           |OpSwitch %one %d 1 %a 2 %b
           |%d = OpLabel
           |OpBranch %a
           |%a = OpLabel
           |OpBranch %merge
           |%b = OpLabel
           |OpBranch %merge
           |%merge = OpLabel
           |OpReturn""".stripMargin),
      fn("""%entry = OpLabel
           |OpSelectionMerge %merge None
           |OpSwitch %one %d 1 %a 2 %b
           |%d = OpLabel
           |OpBranchConditional %true %a %b
           |%a = OpLabel
           |OpBranch %merge
           |%b = OpLabel
           |OpBranch %merge
           |%merge = OpLabel
           |OpReturn""".stripMargin),
      expected = Vector("L3.switch.case-single-exit", "L3.structure.selection")
    ),
    "L3.switch.case-exit" -> Witness(
      fn("""%entry = OpLabel
           |OpSelectionMerge %merge None
           |OpSwitch %one %merge 1 %a 2 %b
           |%a = OpLabel
           |OpBranch %b
           |%b = OpLabel
           |OpBranch %merge
           |%merge = OpLabel
           |OpReturn""".stripMargin),
      fn("""%entry = OpLabel
           |OpSelectionMerge %merge None
           |OpSwitch %one %merge 1 %a 2 %b
           |%a = OpLabel
           |OpBranch %sidetrack
           |%b = OpLabel
           |OpBranch %sidetrack
           |%sidetrack = OpLabel
           |OpBranch %merge
           |%merge = OpLabel
           |OpReturn""".stripMargin)
    ),
    "L3.structure.selection" -> Witness(
      fn(selection),
      fn("""%entry = OpLabel
           |OpBranchConditional %true %a %b
           |%a = OpLabel
           |OpBranch %merge
           |%b = OpLabel
           |OpBranch %merge
           |%merge = OpLabel
           |OpReturn""".stripMargin)
    ),
    "L3.branch.conditional-targets" -> Witness(
      fn(selection),
      fn("""%entry = OpLabel
           |OpBranchConditional %true %next %next
           |%next = OpLabel
           |OpReturn""".stripMargin)
    )
  )

  test("every rule has a valid module and a module that breaks only it") {
    val failures = Vector.newBuilder[String]
    val live     = ControlFlowCheck.ruleIds
    if (live.distinct.size != live.size) failures += s"duplicate rule ids ${live.diff(live.distinct)}"
    live.foreach(id => if (!witnesses.contains(id)) failures += s"$id: no witness")
    witnesses.keys.foreach(id => if (!live.contains(id)) failures += s"$id: not a rule")
    witnesses.toVector.sortBy(_._1).foreach { (id, witness) =>
      val valid =
        try rules(witness.valid)
        catch {
          case error: RuntimeException => failures += s"$id: valid module threw $error"; Vector.empty
        }
      if (valid.nonEmpty) failures += s"$id: valid module reports $valid"
      val broken =
        try rules(witness.broken)
        catch {
          case error: RuntimeException => failures += s"$id: broken module threw $error"; Vector.empty
        }
      if (broken != witness.rules(id)) failures += s"$id: broken module reports $broken"
    }
    assertEquals(failures.result(), Vector.empty[String])
  }

  test("a linear forward reference is left to the L0 forward-reference rule") {
    val source = fn("""%entry = OpLabel
                      |%x = OpIAdd %int %later %one
                      |%later = OpIAdd %int %one %one
                      |OpReturn""".stripMargin)
    assertEquals(rules(source), Vector.empty[String])
  }

  test("a structured selection and a structured loop are accepted") {
    accepted(fn(selection))
    accepted(fn(loop))
  }

  test("OpReturnValue must match the function's return type") {
    rejects(
      module("""%main = OpFunction %int None %ifn
               |%entry = OpLabel
               |OpReturnValue %true
               |OpFunctionEnd""".stripMargin),
      "L3.return.type"
    )
  }

  test("dominance is computed per function, not from the first block's index") {
    accepted(
      module("""%main = OpFunction %void None %fn
               |%entry = OpLabel
               |OpReturn
               |OpFunctionEnd
               |%helper = OpFunction %void None %fn
               |%helper_entry = OpLabel
               |OpSelectionMerge %merge None
               |OpBranchConditional %true %a %b
               |%a = OpLabel
               |OpBranch %merge
               |%b = OpLabel
               |OpBranch %merge
               |%merge = OpLabel
               |OpReturn
               |OpFunctionEnd""".stripMargin)
    )
  }

  test("a switch with one target label is one predecessor") {
    accepted(fn("""%entry = OpLabel
                  |OpSelectionMerge %next None
                  |OpSwitch %one %next 1 %next
                  |%next = OpLabel
                  |%phi = OpPhi %int %one %entry
                  |OpReturn""".stripMargin))
  }

  test("a self-looping unreachable block does not hang the dominator computation") {
    Deadline.completesWithin(10000) {
      val _ = rules(fn("""%entry = OpLabel
                         |OpReturn
                         |%p1 = OpLabel
                         |OpBranchConditional %true %p1 %b
                         |%p2 = OpLabel
                         |OpBranch %b
                         |%b = OpLabel
                         |OpReturn""".stripMargin))
    }
  }

  test("an infinite loop does not hang the post-dominator computation") {
    Deadline.completesWithin(10000) {
      val _ = rules(fn("""%entry = OpLabel
                         |OpBranchConditional %true %loop %exit
                         |%loop = OpLabel
                         |OpBranch %loop
                         |%exit = OpLabel
                         |OpReturn""".stripMargin))
    }
  }

  test("an unreachable predecessor does not disturb a reachable block") {
    accepted(fn("""%entry = OpLabel
                   |%x = OpIAdd %int %one %one
                   |OpBranch %merge
                   |%dead = OpLabel
                   |OpBranch %merge
                   |%merge = OpLabel
                   |%y = OpIAdd %int %x %one
                   |OpReturn""".stripMargin))
  }

  test("an unreachable cycle does not report block order") {
    accepted(fn("""%entry = OpLabel
                   |OpReturn
                   |%b5 = OpLabel
                   |OpBranch %b7
                   |%b6 = OpLabel
                   |OpBranch %b7
                   |%b7 = OpLabel
                   |OpBranch %b6""".stripMargin))
  }

  test("forward dominators match a brute-force reference on random CFGs") {
    randomDominators()
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def randomDominators(): Unit = {
    val random   = scala.util.Random(376L)
    val failures = Vector.newBuilder[String]
    var graph    = 0
    while (graph < 60) {
      val count      = 2 + random.nextInt(7)
      val successors = Array.fill(count)(mutable.ArrayBuffer.empty[Int])
      var block      = 0
      while (block < count) {
        val degree = random.nextInt(4)
        var edge   = 0
        while (edge < degree) {
          successors(block) += random.nextInt(count)
          edge += 1
        }
        block += 1
      }
      val text = new StringBuilder
      text.append("OpCapability Kernel\nOpMemoryModel Physical64 OpenCL\n")
      text.append("%void = OpTypeVoid\n%bool = OpTypeBool\n%int = OpTypeInt 32 0\n")
      text.append("%one = OpConstant %int 1\n%true = OpConstantTrue %bool\n")
      text.append("%fn = OpTypeFunction %void\n")
      text.append("%main = OpFunction %void None %fn\n")
      block = 0
      while (block < count) {
        text.append(s"%b$block = OpLabel\n")
        successors(block).toVector match {
          case Vector()       => text.append("OpReturn\n")
          case Vector(target) => text.append(s"OpBranch %b$target\n")
          case targets        =>
            text.append(s"OpSwitch %one %b${targets.head}")
            targets.tail.zipWithIndex.foreach((target, position) =>
              text.append(s" ${position + 1} %b$target")
            )
            text.append("\n")
        }
        block += 1
      }
      text.append("OpFunctionEnd\n")
      val assembled = assemble(text.toString)
      Deadline.completesWithin(10000) {
        val flow      = ModuleFacts.of(assembled).controlFlow.functions(0)
        val reference = referenceDominators(count, successors.map(_.toArray).toArray)
        var entry     = 0
        while (entry < count) {
          var candidate = 0
          while (candidate < count) {
            if (flow.dominates(entry, candidate) != reference(candidate).contains(entry))
              failures += s"graph $graph: dominates($entry, $candidate) differs from the reference"
            candidate += 1
          }
          entry += 1
        }
      }
      graph += 1
    }
    assertEquals(failures.result(), Vector.empty[String])
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def referenceDominators(count: Int, successors: Array[Array[Int]]): Array[Set[Int]] = {
    val reachable = Array.fill(count)(false)
    val pending   = mutable.ArrayDeque.empty[Int]
    reachable(0) = true
    pending.append(0)
    while (pending.nonEmpty) {
      val block = pending.removeLast()
      successors(block).foreach(target =>
        if (!reachable(target)) {
          reachable(target) = true
          pending.append(target)
        }
      )
    }
    val dominators = Array.tabulate(count)(block => if (reachable(block)) (0 until count).toSet else Set(block))
    dominators(0) = Set(0)
    var changed = true
    while (changed) {
      changed = false
      var block = 0
      while (block < count) {
        if (reachable(block) && block != 0) {
          val predecessors = (0 until count).filter(from => reachable(from) && successors(from).contains(block))
          val next         =
            if (predecessors.isEmpty) Set(block) else predecessors.map(dominators(_)).reduce(_ intersect _) + block
          if (next != dominators(block)) {
            dominators(block) = next
            changed = true
          }
        }
        block += 1
      }
    }
    dominators
  }
}
