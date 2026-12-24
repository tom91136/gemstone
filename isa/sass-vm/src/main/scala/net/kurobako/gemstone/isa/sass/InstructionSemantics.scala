package net.kurobako.gemstone.isa.sass

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.collection.Vec.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.nvidia.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.semantics.render.*
import scala.annotation.tailrec
import scala.collection.mutable

/** The staged semantics one SASS instruction lowers to on a target, followed by an `EXIT`, as a definition over the
  * registers it uses: 32-bit registers, truth-valued predicates and, where the lowering joins a register pair into one
  * value, the pair as a 64-bit value named after its first register. `PT` reads as true and writes to it are discarded.
  */
// describe takes a sm and requirements for rendering while machine takes a decoded instruction; SASSModel and SPIRVKernel call them with different argument shapes
@SuppressWarnings(Array("bonsai:data-clump"))
object InstructionSemantics {
  private val Kernel: NonEmpty[String] = "semantics"

  /** The constant bank an instance's constant operands name; it is bound to memory at [[ConstantBase]], so each of its
    * reads stays a load of the bank.
    */
  val ConstantBank: Int = 3

  private[isa] val ConstantBase: Long = AddressLayout.SassConstantBase

  /** The bytes of the constant bank. */
  private[isa] val ConstantBytes: Int >= 0 = 0x10000

  /** The address the first byte of a thread's local window has among the local addresses definitions compute. */
  private[isa] def localOrigin(sm: Int): Long = VMConstantBank.localWindow(sm)

  /** The steps an instruction lowers to after the kernel's `prologue`, each under its predicate, and the register and
    * predicate slots each name stands for: one slot, or the low then the high register of a pair. `rendered` is the
    * steps with each such pair joined into one value, and `naming` names and types what they use.
    */
  // the semantics-check reference runs the lowering the rendered semantics describe
  @SuppressWarnings(Array("bonsai:test-only-member"))
  private[isa] case class SASSLowering(
      prologue: Vec[VMIR.Instruction],
      steps: Vec[VMIR.PredicatedInstruction],
      registerCount: Int >= 0,
      predicateCount: Int >= 0,
      registers: Map[String, Vec[VMIR.Register]],
      predicates: Map[String, VMIR.Predicate],
      rendered: Vec[VMIR.PredicatedInstruction],
      naming: SlotNaming,
      state: Set[String]
  )

  /** Whether a step runs under the predicate its instruction's guard is copied to. Nothing reads that predicate after
    * the instruction, so it has no name.
    */
  private def guarded(step: VMIR.PredicatedInstruction): Boolean =
    step.predication.exists(held => held.predicate == VMRegisters.Predicate.Guard.slot && !held.negated)

  /** Names registers by their spelling, or the operand `operands` binds it to, and constant operands by the field
    * `constants` binds their offset to; `pairs` maps the slot each pair renders as to its name. Under `barriers`, the
    * convergence barrier registers are named `B0` on as 64-bit values.
    */
  private class Spelled(
      layout: VMRegisters.Layout,
      operands: Map[String, String],
      constants: Map[Long, (name: String, tpe: Type)],
      pairs: Map[VMIR.Register, String],
      barriers: Boolean
  ) extends SlotNaming {

    def name(slot: VMIR.Register): Option[String] =
      layout.spelling(slot).map(spelling => operands.getOrElse(spelling, spelling))

    private def barrier(slot: VMIR.Register): Option[String] =
      Option.when(barriers)((0 until 16).find(index => layout.barrier(index.unsafe[Int in 0 ~ 15]) == slot))
        .flatten.map(index => s"B$index")

    private def state(slot: VMIR.Register): Option[Naming.Name] =
      Option.when(barriers && slot == layout.barrierResult)(Naming.Name("barrierResult", Type.unsigned(32)))
        .orElse(Option.when(barriers && slot == layout.returnAddress)(
          Naming.Name("returnAddress", Type.unsigned(64))
        ))

    def predicate(slot: VMIR.Predicate): Option[String] =
      Option.unless(slot == VMRegisters.Predicate.Guard.slot)(VMRegisters.spelling(slot)).flatten
        .map(spelling => operands.getOrElse(spelling, spelling))

    def resolve(slot: Slot): Vec[Naming.Name] = (slot match {
      case Slot.Gpr(register) =>
        pairs.get(register).map(Naming.Name.spelt(_, Type.unsigned(64)))
          .orElse(name(register).map(Naming.Name.spelt(_, Type.unsigned(32))))
          .orElse(barrier(register).map(Naming.Name.spelt(_, Type.unsigned(64))))
          .orElse(state(register))
      case Slot.Pred(predicate) => this.predicate(predicate).map(Naming.Name.spelt(_, Type.Bool))
    }).toVec

    override def constant(slot: VMIR.Predicate): Option[Boolean] =
      if (slot == VMRegisters.Predicate.True.slot) Some(true)
      else if (slot == VMRegisters.Predicate.False.slot) Some(false)
      else None

    override def constantBank(address: Long)
        : Option[(bank: Long, field: Option[(name: String, tpe: Type)], offset: Long)] =
      Option.when(address >= ConstantBase && address < ConstantBase + ConstantBytes) {
        val offset = address - ConstantBase
        // a wide operand reads its words from the operand's offset up
        constants.find((start, _) => offset >= start && offset < start + 16) match {
          case Some((start, field)) => (ConstantBank.toLong, Some(field), offset - start)
          case None                 => (ConstantBank.toLong, None, offset)
        }
      }
  }

  private def parameterBase(sm: Int >= 35): Int >= 0 =
    (if (sm < 70) 0x140 else if (sm < 90) 0x160 else if (sm < 100) 0x210 else 0x380).unsafe[Int >= 0]

  /** The lowered instructions attributed to the SASS instruction at `at`, each with its predicate, and whether it
    * branches.
    */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def attributed(statements: Vec[VMAssembler.Statement], at: Long)
      : (steps: Vec[VMIR.PredicatedInstruction], branches: Boolean) = {
    val found    = mutable.ArrayBuffer.empty[VMIR.PredicatedInstruction]
    var current  = Option.empty[Long]
    var branches = false
    statements.foreach {
      case VMAssembler.Statement.Source(address, _, _, _)                                  => current = Some(address)
      case VMAssembler.Statement.Execute(instruction, predication) if current.contains(at) =>
        found.append(VMIR.PredicatedInstruction(instruction, predication))
      case VMAssembler.Statement.Branch(_, _) if current.contains(at) => branches = true
      case _                                                          => ()
    }
    (found.toVec, branches)
  }

  /** Whether steps that accompany branches only select the target or leave control-stack tokens: an indirect branch's
    * comparisons ending in a trap for unknown targets, or a legacy transfer's unwinding. Predicated steps that
    * accompany branches are the alternatives of a dispatch.
    */
  private def transfers(steps: Vec[VMIR.Instruction]): Boolean =
    steps.lastOption.contains(VMIR.Instruction.Trap) || steps.forall {
      case VMIR.Instruction.NoOp | VMIR.Instruction.Convergence(_, _) => true
      case _                                                          => false
    }

  /** Where the instruction sits in the function it lowers in, and the instructions around it that make it lower as it
    * does in a program: the BSYNC a convergence barrier's target follows, the end of a collective, the setup a legacy
    * control-stack transfer pops and the call a return returns to. Targets the explorer spells as `0x20` name the
    * function's final EXIT.
    */
  private def surrounding(sm: Int >= 35, instruction: Instruction): Either[String, (Vec[Instruction], Int)] = {
    def decode(mnemonic: String, modifiers: Vec[Instruction.Modifier], operands: Operand*) =
      InstructionDefinitions.decode(mnemonic, modifiers, Vec.from(operands), None)
    val end = Operand.Integer(0x20)
    for {
      exit   <- decode("EXIT", Vec.empty)
      nop    <- decode("NOP", Vec.empty)
      placed <- instruction.form match {
        case setup: Form.Bssy =>
          setup.operands.headOption.toRight("BSSY has no barrier").flatMap(barrier =>
            decode("BSYNC", Vec.empty, barrier).map(sync => (Vec(instruction, sync, exit), 0))
          )
        case _: Form.Warpsync if instruction.modifiers.contains(Instruction.Modifier.COLLECTIVE) =>
          decode("ENDCOLLECTIVE", Vec.empty).map(close => (Vec(instruction, close, exit), 0))
        case _: Form.Endcollective =>
          decode("WARPSYNC", Vec(Instruction.Modifier.COLLECTIVE, Instruction.Modifier.ALL), end).map(open =>
            (Vec(open, instruction, exit), 1)
          )
        case _: Form.Ret if instruction.operands.nonEmpty =>
          decode("CALL", Vec(Instruction.Modifier.REL, Instruction.Modifier.NOINC), Operand.Integer(0x10))
            .map(call => (Vec(call, instruction, exit), 1))
        case _ =>
          LegacyControlFlow.transferKind(DecodedInstruction(0, instruction, None, None, None)).filter(_ =>
            Generation.of(sm) != Generation.Modern
          ) match {
            case Some(kind) =>
              val mnemonic = kind match {
                case LegacyControlFlow.Kind.Break           => "PBK"
                case LegacyControlFlow.Kind.Continue        => "PCNT"
                case LegacyControlFlow.Kind.Synchronisation => "SSY"
              }
              decode(mnemonic, Vec.empty, end).map(setup => (Vec(setup, instruction, exit), 1))
            case None if ControlFlow.directTarget(instruction) => Right((Vec(instruction, nop, exit), 0))
            case None                                          => Right((Vec(instruction, exit), 0))
          }
      }
    } yield placed
  }

  /** The kernel the instruction lowers in, and where in it the instruction sits. */
  private case class Placed(
      module: Cubin.Module,
      function: DecodedFunction,
      statements: Vec[VMAssembler.Statement],
      registerCount: Int >= 0,
      position: Int
  )

  private def placed(sm: Int >= 35, instruction: Instruction): Either[Unrendered, Placed] =
    for {
      placed <- surrounding(sm, instruction).left.map(Unrendered.Rejected(_))
      (instructions, position) = placed
      function                 = DecodedFunction(
        Kernel.raw,
        instructions.zipWithIndex.map((operation, index) =>
          DecodedInstruction((index * 16).unsafe[Int >= 0], operation, None, None, None)
        )
      )
      base   = parameterBase(sm)
      module = Cubin.Module(
        sm,
        Vec(
          Cubin.Section(0, s".text.$Kernel", 1, 0L, 0, 0, 0, Vec.empty),
          Cubin.Section(1, s".nv.constant0.$Kernel", 1, 2L, base, 0, 0, Vec.fill(base)(0.toByte)),
          Cubin.Section(2, s".nv.constant$ConstantBank.$Kernel", 1, 2L, ConstantBytes, 0, 0, Vec.empty)
        ),
        Vec(Cubin.Kernel(Kernel, 0, base, 0, Vec.empty)),
        Vec.empty
      )
      (statements, registerCount, _) <- VMCompiler.lowerKernel(
        module,
        module.kernels.head,
        Vec(function),
        Map(Cubin.constantSymbol(2) -> GuestAddress(ConstantBase))
      ).left.map {
        case VMCompiler.Failure.NoProduct(reason)   => Unrendered.Malformed(reason.raw)
        case VMCompiler.Failure.Unsupported(reason) => Unrendered.Rejected(reason.raw)
      }
    } yield Placed(module, function, statements, registerCount, position)

  /** The instructions the lowering attributes to the placed instruction, with branches resolved and predicates kept. */
  private def program(placed: Placed): Vec[VMIR.PredicatedInstruction] =
    VMAssembler.assemble(placed.statements).toOption.fold(Vec.empty[VMIR.PredicatedInstruction])(assembled =>
      assembled.instructions.zipWithIndex.collect {
        case (instruction, pc) if assembled.source(VMIR.Pc(pc.unsafe[Int >= 0])).contains(placed.position * 16L) =>
          instruction
      }
    )

  /** The steps `instruction` lowers to on `sm` and the slots of the registers and predicates it names, spelt as the
    * keys of `operands`, or why it does not lower.
    */
  private[isa] def lowered(
      sm: Int >= 35,
      instruction: Instruction,
      operands: Map[String, String],
      constants: Map[Long, (name: String, tpe: Type)]
  ): Either[Unrendered, SASSLowering] =
    for {
      at <- placed(sm, instruction)
      found      = attributed(at.statements, at.position * 16L)
      predicated = found.steps.filter(_.predication.nonEmpty)
      steps <-
        if (
          found.branches &&
          (predicated.nonEmpty || instruction.guard.nonEmpty || transfers(found.steps.map(_.instruction)))
        ) Left(Unrendered.Unstaged(Vec("Branch")))
        else if (!predicated.forall(guarded(_)))
          Left(Unrendered.Rejected(s"$instruction lowers to predicated steps"))
        else if (found.steps.isEmpty) Left(Unrendered.Unstaged(Vec("NoOp")))
        else Right(found.steps)
    } yield lowering(at, steps, false, operands, constants)

  /** `predicated` as lowered in `placed`, with the registers and predicates they name as `lowered` names them. The
    * machine path names the convergence barriers under `barriers`.
    */
  private def lowering(
      placed: Placed,
      predicated: Vec[VMIR.PredicatedInstruction],
      barriers: Boolean,
      operands: Map[String, String],
      constants: Map[Long, (name: String, tpe: Type)]
  ): SASSLowering = {
    val layout  = VMRegisters.Layout.of(placed.module.kernels.head, Vec(placed.function))
    val steps   = predicated.map(_.instruction)
    val general = (0 until layout.generalCount + layout.uniformCount).map(index =>
      VMIR.Register(index.unsafe[Int >= 0])
    )
    val predicates      = (0 until VMRegisters.PredicateCount).map(index => VMIR.Predicate(index.unsafe[Int >= 0]))
    val spelt           = Spelled(layout, operands, constants, Map.empty, barriers)
    val (pairs, naming) = joined(steps, Spelled(layout, operands, constants, _, barriers), candidates(steps, spelt))
    val state           = Set.from(
      (Vec.tabulate(16)(index => layout.barrier(index.unsafe[Int in 0 ~ 15])) :+ layout.barrierResult :+
        layout.returnAddress).flatMap(slot => spelt.resolve(Slot.Gpr(slot)).map(_.name))
    )
    SASSLowering(
      placed.statements.takeWhile {
        case VMAssembler.Statement.Source(_, _, _, _) => false
        case _                                        => true
      }.collect { case VMAssembler.Statement.Execute(initial, None) => initial },
      predicated,
      placed.registerCount,
      VMRegisters.PredicateCount,
      general.flatMap(slot => spelt.name(slot).map(_ -> Vec(slot))).toMap ++
        pairs.map((low, name) => name -> Vec(low, VMIR.Register((low.raw + 1).unsafe[Int >= 0]))),
      predicates.flatMap(slot => spelt.predicate(slot).map(_ -> slot)).toMap,
      predicated.map(step => step.copy(instruction = join(step.instruction, pairs.keySet))),
      naming,
      state
    )
  }

  /** The pairs that render as one value, by their low register, and the naming that renders them so: each candidate
    * whose registers the steps also read or write one at a time stays two registers.
    */
  @tailrec
  private def joined(
      steps: Vec[VMIR.Instruction],
      spelling: Map[VMIR.Register, String] => Spelled,
      pairs: Map[VMIR.Register, String]
  ): (Map[VMIR.Register, String], Spelled) = {
    val naming  = spelling(pairs.map((low, name) => paired(low) -> name))
    val names   = Names(naming)
    val _       = StepRenderer.describe(joins(steps, pairs.keySet), names)
    val touched = names.touched
    val split   = pairs.filter((low, _) =>
      touched(Slot.Gpr(low)) || touched(Slot.Gpr(VMIR.Register((low.raw + 1).unsafe[Int >= 0])))
    )
    if (split.isEmpty) (pairs, naming) else joined(steps, spelling, pairs -- split.keySet)
  }

  /** The slot a pair whose low register is `low` renders as. */
  private def paired(low: VMIR.Register): VMIR.Register = VMIR.Register((low.raw + (1 << 20)).unsafe[Int >= 0])

  /** The register pairs the steps join into one value or split one value into, by their low register. */
  private def candidates(steps: Vec[VMIR.Instruction], naming: Spelled): Map[VMIR.Register, String] = {
    def pair(low: VMIR.Register, high: VMIR.Register): Option[(VMIR.Register, String)] =
      Option.when(high.raw == low.raw + 1 && naming.name(high).nonEmpty)(naming.name(low)).flatten.map(low -> _)
    steps.flatMap {
      case VMIR.Instruction.MoveCombine(_, Vec(VMIR.Value.Register(low), VMIR.Value.Register(high)), part)
          if part == 32 =>
        pair(low, high)
      case VMIR.Instruction.MoveSplit(Vec(Some(low), Some(high)), _, part) if part == 32 => pair(low, high)
      case _                                                                             => None
    }.toMap
  }

  /** The steps with each join of a pair in `pairs` into one value, and each split of one value into such a pair, as a
    * move of the pair.
    */
  private def joins(steps: Vec[VMIR.Instruction], pairs: Set[VMIR.Register]): Vec[VMIR.Instruction] =
    steps.map(join(_, pairs))

  private def join(step: VMIR.Instruction, pairs: Set[VMIR.Register]): VMIR.Instruction = step match {
    case VMIR.Instruction.MoveCombine(destination, Vec(VMIR.Value.Register(low), VMIR.Value.Register(_)), part)
        if part == 32 && pairs(low) => VMIR.Instruction.Move(destination, VMIR.Value.Register(paired(low)), 64)
    case VMIR.Instruction.MoveSplit(Vec(Some(low), Some(_)), source, part) if part == 32 && pairs(low) =>
      VMIR.Instruction.Move(paired(low), source, 64)
    case other => other
  }

  /** The definition named `mnemonic` that `instruction` lowers to on `sm`, or why there is none. A register or
    * predicate the instruction spells as a key of `operands`, such as `R1` or `P0`, takes its value as its name; other
    * physical registers keep their spelling, and the lowering's own are temporaries. A constant operand at an offset
    * that is a key of `constants` reads the bank at the field its value names, of the type it gives. Operands are
    * declared in `order` and must satisfy `requirements` for the instruction to encode.
    */
  def describe(
      mnemonic: String,
      sm: Int >= 35,
      instruction: Instruction,
      operands: Map[String, String],
      constants: Map[Long, (name: String, tpe: Type)],
      order: Vec[String],
      requirements: Vec[Term]
  ): Either[Unrendered, Definition] =
    lowered(sm, instruction, operands, constants).flatMap { described =>
      StepRenderer.definition(
        StepRenderer.Spec(mnemonic, order, requirements),
        described.rendered,
        Names(described.naming)
      )
    }

  /** The machine definitions `instruction` lowers to on `sm` that have machine semantics, named `mnemonic` and declared
    * as [[describe]] declares them, each with the lane steps and guard before it, or why one has none; a failure to
    * lower is the only result when it does not lower.
    */
  def machine(
      mnemonic: String,
      sm: Int >= 35,
      instruction: Instruction,
      operands: Map[String, String],
      constants: Map[Long, (name: String, tpe: Type)],
      order: Vec[String],
      requirements: Vec[Term]
  ): Vec[Either[Unrendered, Definition]] =
    placed(sm, instruction).map { at =>
      val lowered = lowering(at, program(at), true, operands, constants)
      StepRenderer.machine(
        StepRenderer.Spec(mnemonic, order, requirements),
        lowered.rendered,
        Names(lowered.naming),
        lowered.state
      )
    }.fold(failure => Vec(Left(failure)), identity)
}
