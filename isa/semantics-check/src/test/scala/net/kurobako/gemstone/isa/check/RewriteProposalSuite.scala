package net.kurobako.gemstone.isa.check

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.flow.Window
import net.kurobako.gemstone.profile.Architecture
import net.kurobako.gemstone.testing.*

class RewriteProposalSuite extends Suite {

  private val window = Window(0, 1, 2, Set.empty, Set("v1"))

  private def measure(cycles: Double) = RewriteSearch.Measure(cycles, Architecture.Source.Estimate("a test"))

  private def trial(
      move: String,
      opcode: String,
      candidate: Vec[String],
      cost: Option[Double],
      proved: Option[Double]
  ) =
    RewriteSearch.Trial(
      move,
      opcode,
      candidate,
      bits = cost.map(_ => 0L),
      cost = cost.map(cycles => Right(measure(cycles))),
      nanos = 2_000_000L,
      proved = proved
    )

  private val report = RewriteSearch.Report(
    window,
    seed = 1L,
    budget = 3,
    evaluated = 3,
    candidates = 2,
    wrong = 0,
    before = measure(4.0),
    rewrites = Vec.empty,
    uncosted = Vec.empty,
    trials = Vec(
      trial("Opcode", "v_add_nc_u32", Vec("v_sub_nc_u32 v2, v1, v1"), Some(4.0), None),
      trial("Delete", "v_mov_b32", Vec("v_add_nc_u32 v2, v1, v1"), Some(3.0), Some(1.0)),
      trial("Insert", "s_nop", Vec("s_nop 0", "v_add_nc_u32 v2, v1, v1", "v_mov_b32 v5, v2"), None, None)
    ),
    proposed = 9
  )

  private def example(move: String, opcode: String, proved: Boolean) =
    RewriteProposal.Example("k", "0..1", 0, move, opcode, proved, if (proved) 1.0 else 0.0, 1.0)

  test("trial lines are read back as training examples in evaluation order") {
    val lines    = RewriteSearch.trace("kernel", window, Right(report))
    val examples = RewriteProposal.examples(lines.iterator)
    assertEquals(examples.map(_.window).distinct, Vec("1..2"))
    assertEquals(examples.map(_.kernel).distinct, Vec("kernel"))
    assertEquals(examples.map(_.index), Vec(0, 1, 2))
    assertEquals(examples.map(example => (example.move, example.opcode)), report.trials.map(t => (t.move, t.opcode)))
    assertEquals(examples.map(_.proved), Vec(false, true, false))
    assertEquals(examples.map(_.gain), Vec(0.0, 1.0, 0.0))
    assertEquals(examples.map(_.millis), Vec(2.0, 2.0, 2.0))
    assert(lines.exists(_.startsWith("[spend] kernel 1..2 proposed=9 evaluated=3 distinct=3 ")), lines)
  }

  test("an empty proposal weighs every move alike") {
    val uniform = RewriteProposal.uniform
    assertEquals(uniform.weight("Delete", "v_mov_b32"), uniform.weight("Insert", "s_nop"))
  }

  test("a feature is weighed by its smoothed proved rate and an unseen opcode by its move") {
    val fitted = RewriteProposal.fit(
      Vec(example("Delete", "v_mov_b32", proved = true), example("Delete", "v_mov_b32", proved = false)) ++
        Vec.fill(6)(example("Opcode", "v_mov_b32", proved = false)) ++
        Vec.fill(2)(example("Insert", "s_nop", proved = false))
    )
    val seen    = fitted.weight("Delete", "v_mov_b32")
    val unseen  = fitted.weight("Delete", "s_and_b32")
    val other   = fitted.weight("Opcode", "v_mov_b32")
    val novel   = fitted.weight("Swap", "v_mov_b32")
    val sparser = fitted.weight("Insert", "s_nop")
    assert(seen > unseen && unseen > other, (seen, unseen, other))
    assert(novel > other && sparser > other, (novel, sparser, other))
    assert(Vec(seen, unseen, other, novel, sparser).forall(_ > 0.0))
  }

  test("the fitted counts survive writing and reading") {
    val fitted = RewriteProposal.fit(Vec(example("Delete", "v_mov_b32", true), example("Swap", "IADD3", false)))
    assertEquals(RewriteProposal.read(fitted.write.iterator), Right(fitted))
    assert(RewriteProposal.read(Iterator("Delete\tv_mov_b32\tx\t1")).isLeft)
  }

  test("the opcode of a move is the instruction it changes, or the one it inserts, without guard or modifiers") {
    val current = Vec("@P0 IMAD.U32 R1, RZ, RZ, c[0x0][0x28]", "IADD3 R4, R2, 0x2, RZ")
    assertEquals(RewriteProposal.opcode("Opcode", current, Vec(current(0), "IMAD R4, R2, 0x2, RZ")), "IADD3")
    assertEquals(RewriteProposal.opcode("Delete", current, Vec(current(1))), "IMAD")
    assertEquals(RewriteProposal.opcode("Insert", current, current.patch(1, Vec("MOV R0, R0"), 0)), "MOV")
    assertEquals(RewriteProposal.opcode("Delete", current, Vec.empty), "IMAD")
    assertEquals(RewriteProposal.opcode("Insert", Vec("s_nop 0"), Vec("s_nop 0", "v_mov_b32 v0, v0")), "v_mov_b32")
  }

  test("a replay puts each window's trials in the order the proposal ranks them") {
    val trials = Vec(
      example("Opcode", "v_mov_b32", proved = false),
      example("Swap", "v_add_nc_u32", proved = false),
      example("Delete", "v_mov_b32", proved = true)
    ).zipWithIndex.map((example, index) => example.copy(index = index))
    val favour = RewriteProposal.fit(Vec(example("Delete", "v_mov_b32", true), example("Opcode", "v_mov_b32", false)))
    assertEquals(RewriteProposal.replay(trials, RewriteProposal.uniform).map(_.index), Vec(0, 1, 2))
    assertEquals(RewriteProposal.replay(trials, favour).map(_.index), Vec(2, 1, 0))
  }
}
