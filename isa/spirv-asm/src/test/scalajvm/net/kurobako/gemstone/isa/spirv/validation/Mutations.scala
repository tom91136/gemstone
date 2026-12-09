package net.kurobako.gemstone.isa.spirv.validation

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.isa.Version
import net.kurobako.gemstone.isa.spirv.*
import scala.annotation.tailrec

object Mutations {

  case class Mutant(description: String, module: Module)

  def of(module: Module, limit: Int, idAlternatives: Int): Vec[Mutant] =
    Vec.from(
      roundRobin(
        Vector(
          drops(module),
          duplicates(module),
          swaps(module),
          operands(module, idAlternatives),
          headers(module)
        ),
        math.max(limit, 0)
      )
    )

  private def roundRobin(parts: Vector[Iterator[Mutant]], limit: Int): Vector[Mutant] = {
    val out = Vector.newBuilder[Mutant]
    @tailrec
    def loop(active: Vector[Iterator[Mutant]], produced: Int): Unit =
      if (produced >= limit) ()
      else {
        val alive = active.filter(_.hasNext)
        if (alive.isEmpty) ()
        else {
          out += alive.head.next()
          loop(alive.tail :+ alive.head, produced + 1)
        }
      }
    loop(parts, 0)
    out.result()
  }

  private def drops(module: Module): Iterator[Mutant] =
    module.instructions.indices.iterator.map { index =>
      Mutant(
        s"drop ${module.instructions(index).opcode}",
        module.copy(instructions = module.instructions.patch(index, Nil, 1))
      )
    }

  private def duplicates(module: Module): Iterator[Mutant] =
    module.instructions.indices.iterator.map { index =>
      val instruction = module.instructions(index)
      Mutant(
        s"duplicate ${instruction.opcode}",
        module.copy(instructions = module.instructions.patch(index, Vector(instruction, instruction), 1))
      )
    }

  private def swaps(module: Module): Iterator[Mutant] =
    Iterator.range(0, math.max(module.instructions.size - 1, 0)).map { index =>
      val first  = module.instructions(index)
      val second = module.instructions(index + 1)
      Mutant(
        s"swap ${first.opcode} ${second.opcode}",
        module.copy(instructions = module.instructions.updated(index, second).updated(index + 1, first))
      )
    }

  private def operands(module: Module, idAlternatives: Int): Iterator[Mutant] = {
    val ids  = definedIds(module)
    val raws = module.instructions.map(instruction => Instruction.encode(instruction))
    Iterator.range(0, module.instructions.size).flatMap { index =>
      val instruction = module.instructions(index)
      val raw         = raws(index)
      val offsets     = instruction.operands.scanLeft(0)((sum, operand) => sum + operand.words.length)
      Iterator.range(0, instruction.operands.size).flatMap { operandIndex =>
        val operand = instruction.operands(operandIndex)
        val words   = operand.words
        if (words.length != 1) Iterator.empty
        else {
          val word         = words.head
          val replacements =
            if (operand.kind.category == OperandKind.Category.Id && operand.kind != OperandKind.IdResult)
              ids.iterator
                .filter(id => id != word.raw)
                .take(math.max(idAlternatives, 0))
                .map(id => (s"id $id", Word(id)))
            else if (operand.kind.category == OperandKind.Category.Id) Iterator.empty
            else
              Iterator(("word 0", Word(0)), (s"word ${word.raw + 1}", Word(word.raw + 1)))
                .filterNot((_, replacement) => replacement.raw == word.raw)
          replacements.flatMap { (label, replacement) =>
            rebuild(
              module,
              index,
              RawInstruction(raw.opcodeNumber, raw.operandWords.updated(offsets(operandIndex), replacement))
            ).map(mutated =>
              Mutant(
                s"operand ${instruction.opcode} #$operandIndex ${operand.kind} ${word.raw}->${replacement.raw} ($label)",
                mutated
              )
            )
          }
        }
      }
    }
  }

  private def headers(module: Module): Iterator[Mutant] = {
    val version = module.header.version
    val older   =
      if (version.minor > 0)
        Iterator(Mutant("header version 1.0", module.copy(header = module.header.copy(version = Version(1, 0)))))
      else Iterator.empty
    val bound =
      if (module.header.bound.raw != 1)
        Iterator(Mutant("header bound 1", module.copy(header = module.header.copy(bound = Word(1)))))
      else Iterator.empty
    older ++ bound
  }

  private def definedIds(module: Module): Vec[Int] =
    module.instructions
      .flatMap(_.operands.collect {
        case operand if operand.kind == OperandKind.IdResult => operand.words.head.raw
      })
      .distinct

  private def rebuild(module: Module, index: Int, raw: RawInstruction): Option[Module] = {
    val raws = module.instructions.zipWithIndex.map { (instruction, position) =>
      if (position == index) raw else Instruction.encode(instruction)
    }
    ISA.decode(RawModule(module.header, raws, module.endianness)).toOption
  }
}
