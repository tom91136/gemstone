package net.kurobako.gemstone.isa.nvidia

import VMIR.*
import net.kurobako.gemstone.collection.*
import scala.collection.immutable.BitSet

/** The program counters at which a value a warp collective produced is still to be read. A collective computes over the
  * lanes that reach it together, so a diverged path that runs between a collective and the reads of its result can
  * merge with a sibling that computed a result over other lanes, which no lockstep warp could do. At every other
  * program counter a path switch is safe.
  */
@SuppressWarnings(Array("scalafix:DisableSyntax.var"))
private[isa] object UniformLiveness {

  private val PredicateBase = 1 << 20

  def of(instructions: Vec[PredicatedInstruction]): Array[Boolean] = {
    val size = instructions.size
    val code = Array.tabulate(size)(instructions(_))
    if (!code.exists(predicated => collective(predicated.instruction))) Array.fill(size)(false)
    else {
      val tainted = taint(code)
      val live    = liveness(code)
      Array.tabulate(size)(pc => tainted(pc).exists(live(pc)))
    }
  }

  private def collective(instruction: Instruction): Boolean = instruction match {
    case _: (Instruction.Shuffle | Instruction.VoteBallot | Instruction.Elect | Instruction.WarpMatch |
          Instruction.WarpReduceFloat | Instruction.VotePredicate | Instruction.WarpReduce | Instruction.UniformMove) =>
      true
    case _ => false
  }

  private def slots(registers: Vec[Register], predicates: Vec[Predicate]): Seq[Int] =
    registers.map(_.raw).toSeq ++ predicates.map(_.raw + PredicateBase).toSeq

  private def reads(predicated: PredicatedInstruction): Seq[Int] = {
    val uses = RegisterUses.of(predicated)
    slots(uses.registersRead, uses.predicatesRead)
  }

  private def writes(predicated: PredicatedInstruction): Seq[Int] = {
    val uses = RegisterUses.of(predicated.instruction)
    slots(uses.registersWritten, uses.predicatesWritten)
  }

  private def successors(code: Array[PredicatedInstruction], pc: Int): Seq[Int] = {
    val next    = if (pc + 1 < code.length) Seq(pc + 1) else Seq.empty
    val guarded = code(pc).predication.isDefined
    code(pc).instruction match {
      case Instruction.Branch(target)          => if (guarded) target.toInt +: next else Seq(target.toInt)
      case Instruction.BranchTable(_, targets) => targets.map(_.toInt).toSeq ++ next
      case Instruction.Exit | Instruction.Return | Instruction.Trap => if (guarded) next else Seq.empty
      case _                                                        => next
    }
  }

  private def taint(code: Array[PredicatedInstruction]): Array[BitSet] = {
    val in      = Array.fill(code.length)(BitSet.empty)
    var changed = true
    while (changed) {
      changed = false
      var pc = 0
      while (pc < code.length) {
        val predicated = code(pc)
        val written    = writes(predicated)
        val infected   = collective(predicated.instruction) || reads(predicated).exists(in(pc))
        val kept       = if (predicated.predication.isEmpty) in(pc) -- written else in(pc)
        val out        = if (infected) kept ++ written else kept
        successors(code, pc).foreach { next =>
          if (!out.subsetOf(in(next))) { in(next) = in(next) ++ out; changed = true }
        }
        pc += 1
      }
    }
    in
  }

  private def liveness(code: Array[PredicatedInstruction]): Array[BitSet] = {
    val live    = Array.fill(code.length)(BitSet.empty)
    var changed = true
    while (changed) {
      changed = false
      var pc = code.length - 1
      while (pc >= 0) {
        val out    = successors(code, pc).foldLeft(BitSet.empty)((acc, next) => acc ++ live(next))
        val killed = if (code(pc).predication.isEmpty) writes(code(pc)) else Seq.empty
        val in     = (out -- killed) ++ reads(code(pc))
        if (in != live(pc)) { live(pc) = in; changed = true }
        pc -= 1
      }
    }
    live
  }
}
