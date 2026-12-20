package net.kurobako.gemstone.isa.sass

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.isa.sass.Instruction.*

@SuppressWarnings(Array("scalafix:DisableSyntax.return", "scalafix:DisableSyntax.var"))
private object SpinPreamble {

  private type Word = (RegisterBank, Int)

  def of(function: DecodedFunction): Set[Int] = {
    val instructions = function.instructions
    if (!instructions.exists(isCompareStore)) Set.empty
    else {
      val labels = instructions.map(_.address.raw).toSet
      var found  = Set.empty[Int]
      var index  = 0
      while (index < instructions.length) {
        val instruction = instructions(index)
        if (isLoad(instruction) && preamble(instruction, index, instructions, labels))
          found += instruction.address.raw
        index += 1
      }
      found
    }
  }

  private def isLoad(instruction: DecodedInstruction): Boolean = instruction.operation.form match {
    case _: Form.Lds | _: Form.Ld | _: Form.Ldg | _: Form.Ldl => true
    case _                                                    => false
  }

  private def isAtomic(instruction: DecodedInstruction): Boolean = instruction.operation.form match {
    case _: Form.Atoms | _: Form.Atom | _: Form.Atomg | _: Form.Red | _: Form.Redg | _: Form.Reds => true
    case _                                                                                        => false
  }

  private def isCompareStore(instruction: DecodedInstruction): Boolean =
    isAtomic(instruction) &&
      instruction.modifiers.exists(modifier => modifier == Modifier.CAS || modifier == Modifier.CAST)

  private def isBranch(instruction: DecodedInstruction): Boolean = instruction.operation.form match {
    case _: Form.Bra => true
    case _           => false
  }

  private def isSync(instruction: DecodedInstruction): Boolean = instruction.operation.form match {
    case _: Form.Sync | _: Form.Bsync | _: Form.Brk => true
    case _: Form.Nop                                => instruction.modifiers.lastOption.contains(Modifier.S)
    case _                                          => false
  }

  private def setsCarry(instruction: DecodedInstruction): Boolean =
    instruction.operands.headOption.exists(OperandQueries.has(_, OperandSelector.CC))

  private def readsCarry(instruction: DecodedInstruction): Boolean =
    instruction.modifiers.contains(Modifier.X)

  private def predicateDestination(instruction: DecodedInstruction): Option[Int] =
    instruction.operands.headOption.flatMap(predicateOf)

  private def wide(instruction: DecodedInstruction): Boolean =
    instruction.modifiers.contains(Modifier.`64`) ||
      ((isLoad(instruction) || isAtomic(instruction) || instruction.mnemonic.raw.startsWith("ST")) &&
        instruction.modifiers.exists(modifier =>
          modifier == Modifier.U64 || modifier == Modifier.S64 || modifier == Modifier.F64
        )) ||
      instruction.mnemonic.raw.startsWith("DADD")

  private def mentions(operand: Operand): Vec[Word] = operand match {
    case register @ Operand.Register(bank, index) =>
      if (OperandQueries.isZero(register)) Vec.empty else Vec((bank, index.raw))
    case Operand.Qualified(inner, _)              => mentions(inner)
    case Operand.Unary(inner, _, _, _)            => mentions(inner)
    case Operand.Group(values)                    => values.flatMap(mentions)
    case Operand.Address(base, index, _, _, _, _) =>
      base.fold(Vec.empty[Word])(mentions) ++ index.fold(Vec.empty[Word])(mentions)
    case _ => Vec.empty
  }

  private def predicateOf(operand: Operand): Option[Int] = OperandQueries.base(operand) match {
    case Operand.Predicate(Some(index), _, _) => Some(index.raw)
    case _                                    => None
  }

  private def addressIndex(instruction: DecodedInstruction): Int =
    instruction.operands.indexWhere(operand =>
      OperandQueries.base(operand) match {
        case _: Operand.Address => true
        case _                  => false
      }
    )

  private def destinationIndex(instruction: DecodedInstruction): Int = {
    val operands = instruction.operands
    if (operands.isEmpty) -1
    else if (isLoad(instruction)) 0
    else if (isAtomic(instruction)) {
      val address = addressIndex(instruction)
      if (
        address >= 1 &&
        (OperandQueries.base(operands(address - 1)) match {
          case _: Operand.Register => true
          case _                   => false
        })
      ) address - 1
      else -1
    } else if (instruction.mnemonic.raw.startsWith("ST") || isBranch(instruction)) -1
    else 0
  }

  private def writes(instruction: DecodedInstruction): Set[Word] = {
    val index = destinationIndex(instruction)
    if (index < 0 || predicateDestination(instruction).nonEmpty) Set.empty
    else
      mentions(instruction.operands(index)).toSet.flatMap { (bank, word) =>
        if (wide(instruction)) Set((bank, word), (bank, word + 1)) else Set((bank, word))
      }
  }

  private def reads(instruction: DecodedInstruction): Set[Word] = {
    val destination = destinationIndex(instruction)
    instruction.operands.zipWithIndex.flatMap { (operand, index) =>
      if (index == destination && predicateDestination(instruction).isEmpty && !isAtomic(instruction)) Vec.empty[Word]
      else value(operand, instruction)
    }.toSet
  }

  private def casParts(instruction: DecodedInstruction): Option[(Vec[Word], Operand, Vec[Word], Vec[Word])] = {
    val operands = instruction.operands
    val address  = addressIndex(instruction)
    if (address < 0 || operands.size < address + 3) None
    else
      Some((
        if (address >= 1) value(operands(address - 1), instruction) else Vec.empty[Word],
        operands(address),
        value(operands(address + 1), instruction),
        value(operands(address + 2), instruction)
      ))
  }

  private def words(values: Vec[Word]): Set[Word] = values.toSet

  private def value(operand: Operand, instruction: DecodedInstruction): Vec[Word] =
    if (wide(instruction)) mentions(operand).flatMap((bank, word) => Vec((bank, word), (bank, word + 1)))
    else mentions(operand)

  private def preamble(
      load: DecodedInstruction,
      start: Int,
      instructions: Vec[DecodedInstruction],
      labels: Set[Int]
  ): Boolean = {
    val address = load.operands.lift(1)
    val loaded  = words(value(load.operands.head, load))
    if (address.isEmpty || loaded.isEmpty) return false
    val at      = address.get
    var taint   = loaded
    var guarded = Set.empty[Int]
    var carried = false
    var found   = -1
    var index   = start + 1
    while (found < 0 && index < instructions.length) {
      val instruction = instructions(index)
      if (instruction.mnemonic.raw.startsWith("EXIT") || instruction.mnemonic.raw.startsWith("RET"))
        index = instructions.length
      else {
        if (
          instruction.guard.exists(guard => guard.predicate.index.map(_.raw).exists(guarded)) &&
          !isBranch(instruction) && !isSync(instruction)
        ) return false
        if (
          instruction.operands.flatMap(predicateOf).exists(guarded) &&
          predicateDestination(instruction).isEmpty && !isBranch(instruction) && !isSync(instruction)
        ) return false
        if (isCompareStore(instruction)) casParts(instruction) match {
          case Some((_, casAddress, compare, _)) if sameAddress(casAddress, at) && words(compare).exists(taint) =>
            found = index
          case Some((_, _, compare, _)) if words(compare).exists(taint) =>
            return false
          case _ => ()
        }
        if (found < 0) {
          val written = writes(instruction)
          val read    = reads(instruction)
          val uses    = read.exists(taint) || (carried && readsCarry(instruction))
          predicateDestination(instruction) match {
            case Some(predicate)               => if (uses) guarded += predicate
            case None if written.exists(taint) =>
              if (!alu(instruction)) return false
              else if (!uses) taint = taint -- written
            case None if uses =>
              if (alu(instruction)) taint = taint ++ written
              else return false
            case None => ()
          }
          if (setsCarry(instruction)) carried = uses
        }
        index += 1
      }
    }
    found >= 0 && {
      retries(instructions, found, load.address.raw, labels) match {
        case Some(branch) => !escapes(instructions, branch, taint -- writes(instructions(found)))
        case None         => false
      }
    }
  }

  private def alu(instruction: DecodedInstruction): Boolean =
    !isLoad(instruction) && !isAtomic(instruction) && !isBranch(instruction) && !isSync(instruction) &&
      !instruction.mnemonic.raw.startsWith("ST") &&
      !instruction.mnemonic.raw.startsWith("BAR") &&
      !instruction.mnemonic.raw.startsWith("BSYNC") &&
      !instruction.mnemonic.raw.startsWith("BSSY") &&
      !instruction.mnemonic.raw.startsWith("SYNC") &&
      !instruction.mnemonic.raw.startsWith("SSY") &&
      !instruction.mnemonic.raw.startsWith("PBK") &&
      !instruction.mnemonic.raw.startsWith("BRK") &&
      !instruction.mnemonic.raw.startsWith("EXIT") &&
      !instruction.mnemonic.raw.startsWith("RET") &&
      !instruction.mnemonic.raw.startsWith("YIELD") &&
      !instruction.mnemonic.raw.startsWith("NOP") &&
      !instruction.mnemonic.raw.startsWith("WARPSYNC")

  private def sameAddress(left: Operand, right: Operand): Boolean = same(left, right)

  private def same(left: Operand, right: Operand): Boolean = {
    val a = OperandQueries.without(left, OperandSelector.reuse)
    val b = OperandQueries.without(right, OperandSelector.reuse)
    (a, b) match {
      case (Operand.Address(ab, ai, ad, as, am, adesc), Operand.Address(bb, bi, bd, bs, bm, bdesc)) =>
        sameOption(ab, bb) && sameOption(ai, bi) && ad == bd && as == bs && am == bm && sameOption(adesc, bdesc)
      case (Operand.Qualified(ai, as), Operand.Qualified(bi, bs))         => as == bs && same(ai, bi)
      case (Operand.Unary(ai, an, ac, aa), Operand.Unary(bi, bn, bc, ba)) =>
        an == bn && ac == bc && aa == ba && same(ai, bi)
      case (Operand.Group(av), Operand.Group(bv)) => av.size == bv.size && av.zip(bv).forall((x, y) => same(x, y))
      case _                                      => a == b
    }
  }

  private def sameOption(left: Option[Operand], right: Option[Operand]): Boolean = (left, right) match {
    case (Some(a), Some(b)) => same(a, b)
    case (None, None)       => true
    case _                  => false
  }

  private def retries(
      instructions: Vec[DecodedInstruction],
      casIndex: Int,
      load: Int,
      labels: Set[Int]
  ): Option[Int] = {
    val cas         = instructions(casIndex)
    val destination = casParts(cas).map(_._1).getOrElse(Vec.empty[Word])
    var derived     = cas.operands.lift(addressIndex(cas) - 1).flatMap(predicateOf).toSet
    var carried     = false
    var index       = casIndex + 1
    while (index < instructions.length) {
      val instruction = instructions(index)
      val read        = reads(instruction)
      val uses        = read.exists(words(destination)) || (carried && readsCarry(instruction))
      predicateDestination(instruction).foreach { predicate =>
        if (
          uses ||
          instruction.operands.exists(operand => predicateOf(operand).exists(derived))
        ) derived += predicate
      }
      if (setsCarry(instruction)) carried = uses
      if (isBranch(instruction)) {
        val target = instruction.operands.lastOption.flatMap(OperandQueries.integer)
        if (target.exists(_ <= cas.address.raw)) {
          val back = target.exists(value => value >= load && value.isValidInt && labels.contains(value.toInt))
          return Option.when(
            back && instruction.guard.exists(guard => guard.predicate.index.map(_.raw).exists(derived))
          )(index)
        }
      }
      index += 1
    }
    None
  }

  private val PostBoundary = Set("BAR", "BSYNC", "SYNC", "EXIT", "RET", "YIELD", "NOP")

  private def escapes(instructions: Vec[DecodedInstruction], branch: Int, loaded: Set[Word]): Boolean = {
    var remaining = loaded
    var index     = branch + 1
    while (remaining.nonEmpty && index < instructions.length) {
      val instruction = instructions(index)
      if (PostBoundary.exists(instruction.mnemonic.raw.startsWith)) remaining = Set.empty
      else {
        if (predicateDestination(instruction).isEmpty && reads(instruction).exists(remaining)) return true
        remaining = remaining -- writes(instruction)
        index += 1
      }
    }
    false
  }
}
