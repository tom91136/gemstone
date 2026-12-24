package net.kurobako.gemstone.isa.sass.asm

import cats.syntax.all.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.collection.Vec.*
import net.kurobako.gemstone.isa.sass.*
import scala.annotation.tailrec

/** The immediates that hold the address of an instruction which a new layout moves, found by data flow from the
  * register-indirect transfers that read them.
  */
private object CodeAddresses {

  /** The immediate `operand` of the instruction at `index` has to change from `previous` to `value`. */
  case class Patch(index: Int, operand: Int, previous: BigInt, value: BigInt)

  private type Register = (RegisterBank, Int)

  private enum Transfer derives CanEqual {
    case Return, Branch, Jump
  }

  private case class Use(index: Int, register: Register, transfer: Transfer)

  private enum Source derives CanEqual {
    case Immediate(operand: Int, value: BigInt)
    case Copy(register: Register)
    case Unknown
  }

  private case class Point(before: Int, register: Register, calls: List[Int])

  private case class Reached(use: Use, definitions: Set[(Int, Source)], outside: Boolean)

  private val Range = BigInt(1) << 32

  /** `instructions` are laid out at `addresses`, and `preserved` holds what each was decoded as before. `modern` is
    * whether calls keep their return addresses in registers rather than on a hardware stack.
    */
  def patches(
      instructions: Vec[Instruction],
      preserved: Vec[Option[DecodedInstruction]],
      addresses: Vec[Int],
      instructionBytes: Int,
      modern: Boolean
  ): Either[String, Vec[Patch]] = new Analysis(instructions, preserved, addresses, instructionBytes, modern).patches

  private def text(instruction: Instruction): String =
    Printer.print(instruction).getOrElse(instruction.mnemonic.raw)

  private def refusal(instruction: Instruction, reason: String): String =
    s"cannot move the code address that ${text(instruction)} reads: $reason"

  private def lastInteger(instruction: Instruction): BigInt =
    instruction.operands.reverseIterator.map(OperandQueries.integer(_)).collectFirst { case Some(value) => value }
      .getOrElse(BigInt(0))

  private def isCall(instruction: Instruction): Boolean = instruction.form match {
    case _: Form.Call | _: Form.Cal | _: Form.Jcal => true
    case _                                         => false
  }

  private def register(instruction: Instruction): Option[Register] =
    instruction.operands.iterator.map(OperandQueries.base(_)).collectFirst {
      case Operand.Register(bank @ (RegisterBank.R | RegisterBank.UR), index) => bank -> index
    }

  private def transfer(instruction: Instruction): Either[String, Option[(Register, Transfer)]] = {
    def indirect(transfer: Transfer) = register(instruction).map(_ -> transfer)
    def constant                     = instruction.operands.exists(OperandQueries.base(_) match {
      case _: Operand.ConstantBank => true
      case _                       => false
    })
    instruction.form match {
      case _: Form.Bra | _: Form.Brx | _: Form.Brxu | _: Form.Call | _: Form.Cal | _: Form.Jcal | _: Form.Jmp |
          _: Form.Jmx | _: Form.Jmxu if constant =>
        Left(refusal(instruction, "its target is in a constant bank"))
      case _: Form.Ret                                                => Right(indirect(Transfer.Return))
      case _: Form.Brx | _: Form.Brxu                                 => Right(indirect(Transfer.Branch))
      case _: Form.Jmx | _: Form.Jmxu                                 => Right(indirect(Transfer.Jump))
      case _ if isCall(instruction) && register(instruction).nonEmpty =>
        Either.cond(
          instruction.modifiers.contains(Instruction.Modifier.ABS),
          indirect(Transfer.Jump),
          refusal(instruction, "its target is relative to a register")
        )
      case _ => Right(None)
    }
  }

  private def written(instruction: Instruction, register: Register): Boolean =
    !ControlFlow.never(instruction) && !ControlFlow.leaves(instruction) && {
      val (bank, index) = register
      val operands      = instruction.operands.map(OperandQueries.base(_))
      val mnemonic      = instruction.mnemonic.raw
      val texture       = instruction.form match {
        case _: Form.Suld | _: Form.Tex | _: Form.Texs | _: Form.Tld | _: Form.Tld4 | _: Form.Txa | _: Form.Txd |
            _: Form.Tmml | _: Form.Txq => true
        case _ => false
      }
      val destinations =
        if (texture) operands
        else if (mnemonic.endsWith("SETP") || mnemonic.endsWith("PLOP3") || mnemonic == "FCHK") Vec.empty[Operand]
        else operands.dropWhile(PartialFunction.cond(_) { case _: Operand.Predicate => true }).take(1)
      val modifiers = instruction.modifiers
      val quad      = modifiers.exists(PartialFunction.cond(_) {
        case Instruction.Modifier.S128 | Instruction.Modifier.U128 | Instruction.Modifier.W128 => true
      })
      val width =
        if (texture || quad) 4
        else if (modifiers.contains(Instruction.Modifier.`96`)) 3
        else if (mnemonic == "CS2R" && !modifiers.contains(Instruction.Modifier.`32`)) 2
        else if (mnemonic == "SHF") 1
        else if (mnemonic.startsWith("I2F") && !modifiers.contains(Instruction.Modifier.F64)) 1
        else OperandQueries.words(instruction)
      destinations.exists(PartialFunction.cond(_) { case Operand.Register(`bank`, first) =>
        first != 255 && first <= index && index < first + width
      })
    }

  /** What the instruction, which writes `register`, puts in it. */
  private def source(instruction: Instruction, register: Register): Source = {
    val operands                     = instruction.operands
    def value(position: Int): Source = operands(position) match {
      case Operand.Integer(number) =>
        Source.Immediate(position, number)
      case Operand.Bits(number, _) =>
        Source.Immediate(position, number)
      case Operand.Register(bank @ (RegisterBank.R | RegisterBank.UR), index) if index != 255 =>
        Source.Copy(bank -> index)
      case _ => Source.Unknown
    }
    def defines = operands.headOption.exists(PartialFunction.cond(_) {
      case Operand.Register(bank, index) => bank == register._1 && index.raw == register._2
    })
    instruction.mnemonic.raw match {
      case "MOV" | "MOV32I" | "UMOV"
          if defines && instruction.modifiers.isEmpty &&
            (operands.size == 2 || operands.size == 3 && OperandQueries.integer(operands(2)).contains(BigInt(15))) =>
        value(1)
      case "R2UR" if defines && operands.size == 2 => value(1)
      case "IMAD" | "UIMAD"
          if defines && operands.size == 4 && instruction.modifiers.forall(PartialFunction.cond(_) {
            case Instruction.Modifier.MOV | Instruction.Modifier.U32 | Instruction.Modifier.S32 => true
          }) && OperandQueries.isZero(operands(1)) && OperandQueries.isZero(operands(2)) =>
        value(3)
      case _ => Source.Unknown
    }
  }

  private class Analysis(
      instructions: Vec[Instruction],
      preserved: Vec[Option[DecodedInstruction]],
      addresses: Vec[Int],
      instructionBytes: Int,
      modern: Boolean
  ) {
    private val indices: Map[BigInt, Int] = addresses.zipWithIndex.map((address, index) => BigInt(address) -> index)
      .toMap

    private val previous: Map[BigInt, Int] = preserved.zipWithIndex.collect {
      case (Some(old), index) if old.address.raw % instructionBytes == 0 => BigInt(old.address) -> index
    }.toMap

    private def target(index: Int): Option[Int] =
      instructions(index).operands.lastOption.flatMap(OperandQueries.integer(_)).flatMap(indices.get(_))

    private def callee(call: Int): Option[Int] =
      if (instructions(call).modifiers.contains(Instruction.Modifier.ABS)) None else target(call)

    private val calls: Map[Int, Vec[Int]] = instructions.indices.toVec
      .filter(index => isCall(instructions(index)) && !ControlFlow.never(instructions(index)))
      .flatMap(index => callee(index).map(_ -> index).toList).groupMap(_._1)(_._2)

    private class Flow(indirect: Map[Int, Set[Int]]) {
      private val successors: Vec[Vec[Int]] = instructions.indices.toVec.map { index =>
        val instruction = instructions(index)
        val next        = Vec(index + 1)
        def resumes     = if (ControlFlow.terminates(instruction)) Vec.empty[Int] else next
        val found       =
          if (ControlFlow.never(instruction)) next
          else instruction.form match {
            case _: Form.Brx | _: Form.Brxu | _: Form.Jmx | _: Form.Jmxu =>
              Vec.from(indirect.getOrElse(index, Set.empty[Int])) ++ resumes
            case _: Form.Ret => resumes
            case _           => ControlFlow.successors(instruction, index, target(index)).getOrElse(next)
          }
        found.filter(_ < instructions.size)
      }

      private val predecessors: Map[Int, Vec[Int]] = instructions.indices.toVec
        .flatMap(index => successors(index).map(_ -> index)).groupMap(_._1)(_._2)

      private val exits: Map[Int, Vec[Int]] = calls.map((entry, _) => entry -> returns(entry))

      private def returns(entry: Int): Vec[Int] = {
        @tailrec
        def walk(pending: List[Int], seen: Set[Int]): Set[Int] = pending match {
          case Nil                                   => seen
          case index :: rest if seen.contains(index) => walk(rest, seen)
          case index :: rest                         => walk(successors(index).toList ++ rest, seen + index)
        }
        Vec.from(walk(List(entry), Set.empty).filter(index =>
          instructions(index).form match {
            case _: Form.Ret => !ControlFlow.never(instructions(index))
            case _           => false
          }
        ))
      }

      /** The definitions found in the instruction before `point`, and the points to search from there. */
      private def after(index: Int, point: Point): (Vec[(Int, Source)], Vec[Point]) = {
        val instruction = instructions(index)
        val before      = Vec(point.copy(before = index))
        def skipped     = if (instruction.guard.isEmpty) Vec.empty[Point] else before
        if (ControlFlow.never(instruction)) Vec.empty[(Int, Source)] -> before
        else if (isCall(instruction))
          callee(index).filterNot(entry => point.calls.exists(callee(_).contains(entry))) match {
            case Some(entry) =>
              Vec.empty[(Int, Source)] ->
                (exits(entry).map(exit => Point(exit, point.register, index :: point.calls)) ++ skipped)
            case None => Vec(index -> Source.Unknown) -> skipped
          }
        else if (written(instruction, point.register))
          source(instruction, point.register) match {
            case Source.Copy(register) =>
              Vec.empty[(Int, Source)] -> (Vec(Point(index, register, point.calls)) ++ skipped)
            case definition => Vec(index -> definition) -> skipped
          }
        else Vec.empty[(Int, Source)] -> before
      }

      def reaching(use: Use): Reached = {
        @tailrec
        def walk(pending: List[Point], seen: Set[Point], found: Set[(Int, Source)], outside: Boolean): Reached =
          pending match {
            case Nil                                   => Reached(use, found, outside)
            case point :: rest if seen.contains(point) => walk(rest, seen, found, outside)
            case point :: rest                         =>
              val steps   = predecessors.getOrElse(point.before, Vec.empty[Int]).map(after(_, point))
              val callers = point.calls match {
                case call :: outer if callee(call).contains(point.before) => Vec(Point(call, point.register, outer))
                case Nil => calls.getOrElse(point.before, Vec.empty[Int]).map(Point(_, point.register, Nil))
                case _   => Vec.empty[Point]
              }
              walk(
                steps.flatMap(_._2).toList ++ callers.toList ++ rest,
                seen + point,
                found ++ steps.flatMap(_._1),
                outside || point.before == 0 && point.calls.isEmpty && !calls.contains(0)
              )
          }
        walk(List(Point(use.index, use.register, Nil)), Set.empty, Set.empty, outside = false)
      }
    }

    /** The index of the instruction that `value` names and the immediate that names it after the layout. */
    private def resolve(use: Use, value: BigInt): Option[(Int, BigInt)] = preserved(use.index).flatMap { old =>
      val instruction = instructions(use.index)
      val relative    = use.transfer == Transfer.Branch
      Option.when(!relative || old.address.raw % instructionBytes == 0)(()).flatMap { _ =>
        val oldBase = lastInteger(old.operation) + (if (relative) BigInt(old.address.raw + instructionBytes) else 0)
        val newBase =
          lastInteger(instruction) + (if (relative) BigInt(addresses(use.index) + instructionBytes) else 0)
        val named = (value + oldBase).mod(Range)
        val moved = use.transfer match {
          case Transfer.Return =>
            previous.get(named - instructionBytes).filter(index => isCall(instructions(index)))
              .map(call => (call + 1) -> BigInt(addresses(call) + instructionBytes))
          case Transfer.Branch | Transfer.Jump => previous.get(named).map(index => index -> BigInt(addresses(index)))
        }
        moved.map((index, address) => index -> (value + address - named - (newBase - oldBase)))
      }
    }

    @tailrec
    private def solve(uses: Vec[Use], indirect: Map[Int, Set[Int]]): Vec[Reached] = {
      val flow    = new Flow(indirect)
      val reached = uses.map(flow.reaching(_))
      val targets = reached.filter(_.use.transfer != Transfer.Return).map { found =>
        val values = found.definitions.collect { case (_, Source.Immediate(_, value)) => value }
        found.use.index ->
          (indirect.getOrElse(found.use.index, Set.empty[Int]) ++
            values.flatMap(resolve(found.use, _)).map(_._1))
      }.toMap
      val extended = indirect ++ targets
      if (extended == indirect) reached else solve(uses, extended)
    }

    private def moves(found: Reached): Either[String, Vec[Patch]] = {
      val use                                       = instructions(found.use.index)
      def check(condition: Boolean, reason: String) = Either.cond(condition, (), refusal(use, reason))
      for {
        _ <- check(modern, "the target keeps code addresses on a hardware stack")
        _ <- check(preserved(found.use.index).nonEmpty, "it was not in the decoded program")
        _ <- check(
          found.use.transfer == Transfer.Return || !found.outside,
          "its register is set outside the program"
        )
        moved <- Vec.from(found.definitions.toList.sortBy(_._1)).traverse { (index, definition) =>
          val at = text(instructions(index))
          definition match {
            case Source.Immediate(operand, value) =>
              for {
                _     <- check(preserved(index).nonEmpty, s"$at was not in the decoded program")
                named <- resolve(found.use, value)
                  .toRight(refusal(use, s"$at does not name an instruction that a layout can follow"))
              } yield Patch(index, operand, value, named._2)
            case _ => Left(refusal(use, s"$at does not give it as an immediate"))
          }
        }
      } yield moved
    }

    private def counters: Either[String, Unit] = instructions.indices.toVec.filter(index =>
      instructions(index).form match {
        case _: Form.Lepc | _: Form.Ulepc => true
        case _                            => false
      }
    ).traverse { index =>
      val call = (index + 1 until instructions.size).find(next => ControlFlow.leaves(instructions(next)))
        .filter(next => isCall(instructions(next)))
      val kept = call.exists(call =>
        preserved(index).zip(preserved(call)).exists((from, to) =>
          addresses(call) - addresses(index) == to.address.raw - from.address.raw
        )
      )
      Either.cond(kept, (), refusal(instructions(index), "the call after it does not keep its distance"))
    }.map(_ => ())

    def patches: Either[String, Vec[Patch]] = for {
      uses <- instructions.indices.toVec.traverse(index =>
        transfer(instructions(index)).map(_.map((register, transfer) => Use(index, register, transfer)))
      )
      indirect = uses.flatMap(_.toList)
      found <- (if (modern) solve(indirect, Map.empty) else indirect.map(Reached(_, Set.empty, outside = false)))
        .traverse(moves(_))
      _ <- counters
      moved = found.flatten.distinct
      _ <- moved.groupBy(patch => patch.index -> patch.operand).values.find(_.size > 1).map(conflict =>
        s"cannot move the code address in ${text(instructions(conflict.head.index))}: its readers disagree on it"
      ).toLeft(())
    } yield moved.filter(patch => patch.value != patch.previous)
  }
}
