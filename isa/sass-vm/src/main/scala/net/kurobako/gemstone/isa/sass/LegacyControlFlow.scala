package net.kurobako.gemstone.isa.sass

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.collection.Vec.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.constraint.auto.*
import scala.annotation.tailrec
import scala.collection.mutable

private object LegacyControlFlow {
  enum Kind derives CanEqual { case Break, Continue, Synchronisation }
  case class Setup(instruction: DecodedInstruction, kind: Kind, slot: Int in 0 ~ 15, target: Int >= 0)

  def setupKind(instruction: DecodedInstruction): Option[Kind] = instruction.operation.form match {
    case _: Form.Ssy  => Some(Kind.Synchronisation)
    case _: Form.Pbk  => Some(Kind.Break)
    case _: Form.Pcnt => Some(Kind.Continue)
    case _            => None
  }

  def transferKind(instruction: DecodedInstruction): Option[Kind] = instruction.operation.form match {
    case _: Form.Brk                                                            => Some(Kind.Break)
    case _: Form.Cont                                                           => Some(Kind.Continue)
    case _: Form.Sync                                                           => Some(Kind.Synchronisation)
    case _ if instruction.modifiers.lastOption.contains(Instruction.Modifier.S) => Some(Kind.Synchronisation)
    case _                                                                      => None
  }

  /** A legacy transfer's condition code, true when the comparison is inverted. `BRK.NEU` and friends test the zero flag
    * the preceding `ISET` leaves, like `BRA CC.NEU`.
    */
  def condition(instruction: DecodedInstruction): Option[Boolean] =
    instruction.modifiers.filterNot(_ == Instruction.Modifier.CC) match {
      case Vec(modifier) => VMConditionCodeForms.zeroFlagCondition(modifier)
      case _             => None
    }

  private def explicitTransfer(instruction: DecodedInstruction): Boolean = instruction.operation.form match {
    case _: Form.Brk | _: Form.Cont | _: Form.Sync => true
    case _                                         => false
  }

  /** A condition code on a legacy transfer other than the zero-flag tests a transfer implements. */
  def unsupportedCondition(instruction: DecodedInstruction): Option[Instruction.Modifier] =
    if (!explicitTransfer(instruction)) None
    else
      instruction.modifiers.find(modifier =>
        VMConditionCodeForms.isConditionCode(modifier) && VMConditionCodeForms.zeroFlagCondition(modifier).isEmpty
      )

  def never(instruction: DecodedInstruction): Boolean =
    instruction.guard.exists(guard => OperandQueries.isNeverPredicate(guard.predicate))

  /** Branches, returns, exits, kills and traps that never continue at the following instruction. A condition code makes
    * a branch conditional and a breakpoint without `TRAP` resumes; control-stack transfers are classified separately.
    */
  def terminates(instruction: DecodedInstruction): Boolean = instruction.guard.isEmpty &&
    (instruction.operation.form match {
      case _: Form.Bra =>
        !instruction.modifiers.contains(Instruction.Modifier.`CC`) && instruction.operands.size == 1
      case _: Form.Jmp | _: Form.Exit | _: Form.Ret | _: Form.Kill | _: Form.Brx |
          _: Form.Brxu | _: Form.Jmx => true
      case _: Form.Bpt => instruction.modifiers == Vec(Instruction.Modifier.TRAP)
      case _           => false
    })

  /** `PRET` of the following instruction, then `BRX`: a call through a register. */
  def isIndirectCall(instructions: Vec[DecodedInstruction], index: Int): Boolean =
    index > 0 && index + 1 < instructions.size && instructions(index).guard.isEmpty &&
      OperandQueries.is[Form.Brx](instructions(index).operation) && instructions(index - 1).guard.isEmpty &&
      OperandQueries.is[Form.Pret](instructions(index - 1).operation) &&
      instructions(index - 1).operands.flatMap(OperandQueries.integer(_)) ==
      Vec(BigInt(instructions(index + 1).address))

  /** Indirect calls enter functions, and every function after the first follows an unconditional terminator; trailing
    * NOP padding is not a function.
    */
  def functionEntries(instructions: Vec[DecodedInstruction]): Vec[Int] =
    if (!instructions.indices.exists(isIndirectCall(instructions, _))) Vec.empty
    else instructions.indices.drop(1).toVec.filter(index =>
      !instructions.drop(index).forall(instruction => OperandQueries.is[Form.Nop](instruction.operation)) &&
        terminates(instructions(index - 1))
    )

  /** Stands in a joined stack for the tokens only some of the joined paths hold. */
  private val Divergent = -1

  private case class Analysis(
      setups: Map[Int, Setup],
      stacks: Map[Int, List[Int]],
      bypassed: Map[Int, Set[Int]],
      routines: Map[Int, Int],
      calls: Vec[(Int, Int)],
      callees: Map[Int, Vec[Int]],
      work: Long
  )
}

/** Legacy SSY and PBK tokens, followed through the control-flow graph as the warp's control stack. Compilers may place
  * a token's blocks after its target, so a transfer pops whichever token its path pushed, not the lexically nearest.
  */
private class LegacyControlFlow(instructions: Vec[DecodedInstruction]) {
  import LegacyControlFlow.*

  private val indices: Map[Int, Int] = instructions.indices.map(index => instructions(index).address.raw -> index).toMap

  private def destination(instruction: DecodedInstruction): Option[Int] =
    instruction.operands.lastOption.flatMap(OperandQueries.integer).filter(_.isValidInt).flatMap(value =>
      indices.get(value.toInt)
    )

  private def target(instruction: DecodedInstruction): Int >= 0 = {
    if (instruction.operands.size != 1 || instruction.guard.nonEmpty)
      throw IllegalArgumentException("unsupported legacy control-stack setup")
    val target = OperandQueries.integer(instruction.operands.head).filter(_.isValidInt)
      .flatMap(_.toInt.refine[Int >= 0].toOption)
      .getOrElse(throw IllegalArgumentException("invalid legacy convergence target"))
    if (target <= instruction.address || !indices.contains(target))
      throw IllegalArgumentException("legacy convergence target must be a forward instruction")
    target
  }

  private val calls: Vec[(Int, Int)] = instructions.indices.toVec.flatMap { index =>
    instructions(index).operation.form match {
      case _: Form.Cal | _: Form.Jcal => destination(instructions(index)).map(index -> _)
      case _                          => None
    }
  }

  private val indirectCalls: Vec[Int] = instructions.indices.toVec.filter(isIndirectCall(instructions, _))
  private val entries: Vec[Int]       = functionEntries(instructions)

  private final case class Flow(
      tokens: Map[Int, (Kind, Int >= 0)],
      stacks: Map[Int, List[Int]],
      bypassed: Map[Int, Set[Int]],
      routines: Map[Int, Int],
      calls: Vec[(Int, Int)],
      callees: Map[Int, Vec[Int]],
      enclosing: Map[Int, Set[Int]],
      work: Long
  )

  private def dataflow(): Flow = {
    val tokens   = mutable.HashMap.empty[Int, (Kind, Int >= 0)]
    val stacks   = mutable.HashMap.empty[Int, List[Int]]
    val bypassed = mutable.HashMap.empty[Int, Set[Int]]
    val routines = mutable.HashMap.empty[Int, Int]
    val pending  = mutable.ArrayDeque.empty[Int]
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    var live = true
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    var work                                            = 0L
    def targets(token: Int, address: Int >= 0): Boolean = token != Divergent && tokens(token)._2 == address
    def inconsistent(index: Int): Nothing               =
      throw IllegalArgumentException(
        s"inconsistent legacy control stack at 0x${instructions(index).address.raw.toHexString}"
      )
    // arriving at a token's target reconverges it, so it and every token pushed after it leave the stack; paths joining
    // with different stacks keep what they share, and no later code may consume a token only some of them hold
    def reach(index: Int, path: List[Int], skipped: Set[Int], routine: Int): Unit = {
      val address = instructions(index).address
      if (skipped.exists(targets(_, address))) inconsistent(index)
      val stack = path.drop(path.lastIndexWhere(targets(_, address)) + 1)
      stacks.get(index) match {
        case Some(existing) if live =>
          work += existing.size + stack.size + 1
          val base = existing.reverseIterator.zip(stack.reverseIterator).takeWhile(_ == _).size
          val top  = existing.view.zip(stack).take(math.min(existing.size, stack.size) - base)
            .takeWhile(_ == _).size
          val joined = if (existing == stack) existing
          else (existing.take(top) ++ (Divergent :: existing.takeRight(base))).foldRight(List.empty[Int]) {
            case (Divergent, rest @ (Divergent :: _)) => rest
            case (token, rest)                        => token :: rest
          }
          val merged = bypassed(index) ++ skipped ++
            (existing.slice(top, existing.size - base) ++ stack.slice(top, stack.size - base)).filter(_ != Divergent)
          if (joined != existing || merged != bypassed(index)) {
            stacks(index) = joined
            bypassed(index) = merged
            pending.append(index)
          }
        case Some(_) => ()
        case None    =>
          stacks(index) = stack
          bypassed(index) = skipped
          routines(index) = routine
          pending.append(index)
      }
    }
    def step(index: Int): Unit = {
      work += 1
      val instruction                         = instructions(index)
      val stack                               = stacks(index)
      val skipped                             = bypassed(index)
      val routine                             = routines(index)
      def follow(index: Int, path: List[Int]) = reach(index, path, skipped, routine)
      def next(path: List[Int] = stack): Unit = if (index + 1 < instructions.size) follow(index + 1, path)
      if (never(instruction)) next()
      else (setupKind(instruction), transferKind(instruction)) match {
        case (Some(kind), _) =>
          tokens(index) = (kind, target(instruction))
          next(index :: stack)
        case (_, Some(kind)) =>
          val position = stack.indexWhere(token => token == Divergent || tokens(token)._1 == kind)
          if (position < 0) throw IllegalArgumentException("legacy control-stack transfer has no enclosing setup")
          if (stack(position) == Divergent) inconsistent(index)
          follow(indices(tokens(stack(position))._2), stack.drop(position + 1))
          if (instruction.guard.nonEmpty || condition(instruction).nonEmpty) next()
        case _ =>
          instruction.operation.form match {
            case _: Form.Bra | _: Form.Jmp | _: Form.Pret => follow(
                destination(instruction).getOrElse(
                  throw IllegalArgumentException("legacy branch targets an unknown address")
                ),
                stack
              )
            case _ => ()
          }
          if (!terminates(instruction)) next()
      }
    }
    def drain(): Unit = while (pending.nonEmpty) step(pending.removeHead())
    reach(0, Nil, Set.empty, 0)
    calls.foreach((_, entry) => reach(entry, Nil, Set.empty, entry))
    drain()
    // functions entered through a register start their own stacks, as direct callees do
    val indirect = entries.filter { entry =>
      val unreached = !stacks.contains(entry)
      if (unreached) { reach(entry, Nil, Set.empty, entry); drain() }
      unreached
    }
    // code reached only indirectly, such as switch cases, or not at all falls through from its predecessor, as it
    // would in a lexical layout
    live = false
    instructions.indices.drop(1).foreach { index =>
      if (!stacks.contains(index)) {
        val previous = index - 1
        val path     = if (tokens.contains(previous)) previous :: stacks(previous) else stacks(previous)
        reach(index, path, bypassed(previous), routines(previous))
        drain()
      }
    }
    // tokens that may be live together, including tokens only some joined paths hold, take distinct slots
    val allCalls  = calls ++ indirectCalls.flatMap(site => indirect.map(site -> _))
    val enclosing = mutable.HashMap.empty[Int, mutable.Set[Int]]
    tokens.keys.foreach { other =>
      work += stacks(other).size + bypassed(other).size
      stacks(other).foreach { token =>
        if (token != Divergent) enclosing.getOrElseUpdate(token, mutable.Set.empty) += other
      }
      bypassed(other).foreach(token => enclosing.getOrElseUpdate(token, mutable.Set.empty) += other)
    }
    Flow(
      tokens.toMap,
      stacks.toMap,
      bypassed.toMap,
      routines.toMap,
      allCalls,
      allCalls.groupMap((caller, _) => routines(caller))(_._2),
      enclosing.view.mapValues(_.toSet).toMap,
      work
    )
  }

  private def assign(flow: Flow, inherited: Map[Int, Set[Int]]): (Map[Int, Int in 0 ~ 15], Long) = {
    val slots = mutable.HashMap.empty[Int, Int in 0 ~ 15]
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    var work = 0L
    flow.tokens.keys.toVec.sorted.foreach { index =>
      val overlapping =
        flow.stacks(index).filter(_ != Divergent) ++ flow.bypassed(index) ++ flow.enclosing.getOrElse(index, Set.empty)
      work += overlapping.size + 1
      val occupied = overlapping.view.flatMap(slots.get).map(_.raw).toSet ++
        inherited.getOrElse(flow.routines(index), Set.empty)
      slots(index) = Vec.range[0, 16].find(slot => !occupied(slot))
        .getOrElse(throw IllegalArgumentException("legacy convergence nesting exceeds 16 tokens"))
    }
    (slots.toMap, work)
  }

  private def analyse(flow: Flow, inherited: Map[Int, Set[Int]]): Analysis = {
    val (slots, work) = assign(flow, inherited)
    Analysis(
      flow.tokens.map { case (index, (kind, target)) =>
        index -> Setup(instructions(index), kind, slots(index), target)
      }.toMap,
      flow.stacks,
      flow.bypassed,
      flow.routines,
      flow.calls,
      flow.callees,
      flow.work + work
    )
  }

  /** Whether the routine making the call at `site` can be reached again from the routine it calls. */
  private def recursive(result: Analysis, site: Int, entry: Int): Boolean = {
    @tailrec def reach(pending: List[Int], seen: Set[Int]): Boolean = pending match {
      case Nil                                        => false
      case head :: _ if head == result.routines(site) => true
      case head :: rest                               =>
        val next = result.callees.getOrElse(head, Vec.empty[Int]).filterNot(seen)
        reach(next.toList ++ rest, seen ++ next)
    }
    reach(List(entry), Set(entry))
  }

  /** The tokens live at `site`, which its callee may overwrite. */
  private def live(result: Analysis, site: Int): Vec[Int] =
    (Vec.from(result.stacks(site).filter(_ != Divergent)) ++ Vec.from(result.bypassed(site))).distinct

  private val analysis: Option[Analysis] = Option.when(
    instructions.exists(instruction => setupKind(instruction).nonEmpty || transferKind(instruction).nonEmpty)
  ) {
    val flow = dataflow()
    // a callee's tokens share the warp's stack with every token live at its call sites, so they take other slots;
    // a recursive call cannot avoid its own routine's slots and saves them instead
    @tailrec def settle(inherited: Map[Int, Set[Int]], total: Long): Analysis = {
      val result  = analyse(flow, inherited)
      val widened = {
        val slots = mutable.HashMap.from(inherited)
        result.calls.foreach { (site, entry) =>
          val live_ =
            if (recursive(result, site, entry)) Set.empty[Int]
            else live(result, site).map(result.setups(_).slot.raw).toSet
          slots(entry) = slots.getOrElse(entry, Set.empty) ++ live_ ++ slots.getOrElse(result.routines(site), Set.empty)
        }
        slots.toMap
      }
      if (widened == inherited) result.copy(work = result.work + total) else settle(widened, total + result.work)
    }
    settle(Map.empty, 0L)
  }

  val work: Long = analysis.fold(0L)(_.work)

  /** Tokens a recursive call saves on the lane's return stack and restores when its callee returns, by call address.
    */
  val saved: Map[Int, Vec[Setup]] = analysis.fold(Map.empty[Int, Vec[Setup]]) { result =>
    val sites = calls.map(_._1).toSet
    result.calls.collect { case (site, entry) if recursive(result, site, entry) && live(result, site).nonEmpty => site }
      .distinct.map { site =>
        if (!sites(site))
          throw IllegalArgumentException("recursive indirect calls inside a convergence region are not supported")
        instructions(site).address.raw -> live(result, site).map(result.setups).distinctBy(_.slot)
      }.toMap
  }

  val setups: Vec[Setup] = analysis.fold(Vec.empty[Setup])(_.setups.toVec.sortBy(_._1).map(_._2))

  private def popped(instruction: DecodedInstruction): Option[(Setup, Vec[Setup])] =
    transferKind(instruction).filterNot(_ => never(instruction)).flatMap(kind =>
      analysis.map { result =>
        val stack    = result.stacks(indices(instruction.address))
        val position = stack.indexWhere(token => token != Divergent && result.setups(token).kind == kind)
        if (position < 0) throw IllegalArgumentException("legacy control-stack transfer has no enclosing setup")
        (result.setups(stack(position)), Vec.from(stack.take(position)).map(result.setups))
      }
    )

  /** The token a transfer pops; a never-executed transfer pops none. */
  def transfer(instruction: DecodedInstruction): Option[Setup] = popped(instruction).map(_._1)

  /** Tokens above the popped one, innermost first, which the transfer also leaves. */
  def unwound(instruction: DecodedInstruction): Vec[Setup] = popped(instruction).fold(Vec.empty[Setup])(_._2)
}
