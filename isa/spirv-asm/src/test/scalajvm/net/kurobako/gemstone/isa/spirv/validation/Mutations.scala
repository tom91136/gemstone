package net.kurobako.gemstone.isa.spirv.validation

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.isa.Version
import net.kurobako.gemstone.isa.spirv.*

object Mutations {

  case class Mutant(description: String, module: Module)

  def of(module: Module, limit: Int): Vec[Mutant] =
    Vec.from(
      drops(module).iterator
        .concat(duplicates(module))
        .concat(swaps(module))
        .concat(operands(module))
        .concat(headers(module))
        .take(math.max(limit, 0))
        .toVector
    )

  private def drops(module: Module): Vector[Mutant] =
    Vector.range(0, module.instructions.size).map { index =>
      Mutant(
        s"drop ${module.instructions(index).opcode}",
        module.copy(instructions = module.instructions.patch(index, Nil, 1))
      )
    }

  private def duplicates(module: Module): Vector[Mutant] =
    Vector.range(0, module.instructions.size).map { index =>
      val instruction = module.instructions(index)
      Mutant(
        s"duplicate ${instruction.opcode}",
        module.copy(instructions = module.instructions.patch(index, Vector(instruction, instruction), 1))
      )
    }

  private def swaps(module: Module): Vector[Mutant] =
    Vector.range(0, math.max(module.instructions.size - 1, 0)).map { index =>
      val first  = module.instructions(index)
      val second = module.instructions(index + 1)
      Mutant(
        s"swap ${first.opcode} ${second.opcode}",
        module.copy(instructions = module.instructions.updated(index, second).updated(index + 1, first))
      )
    }

  private def operands(module: Module): Vector[Mutant] = {
    val ids     = definedIds(module)
    val raws    = module.instructions.map(Instruction.encode)
    val mutants = Vector.range(0, module.instructions.size).flatMap { index =>
      val instruction = module.instructions(index)
      val raw         = raws(index)
      val offsets     = instruction.operands.scanLeft(0)((sum, operand) => sum + operand.words.length)
      Vector.range(0, instruction.operands.size).flatMap { operandIndex =>
        val operand = instruction.operands(operandIndex)
        val words   = operand.words
        if (words.length != 1) Vector.empty
        else {
          val word         = words.head
          val replacements =
            if (operand.kind.category == OperandKind.Category.Id && operand.kind != OperandKind.IdResult)
              ids.filter(id => id != word.raw).take(2).map(id => (s"id $id", Word(id)))
            else if (operand.kind.category == OperandKind.Category.Id) Vector.empty
            else Vector(("word 0", Word(0)), (s"word ${word.raw + 1}", Word(word.raw + 1))).filterNot(_._2 == word)
          replacements.flatMap { (label, replacement) =>
            rebuild(
              module,
              index,
              RawInstruction(raw.opcodeNumber, raw.operandWords.updated(offsets(operandIndex), replacement))
            )
              .map(mutated =>
                Mutant(
                  s"operand ${instruction.opcode} #$operandIndex ${operand.kind} ${word.raw}->$replacement ($label)",
                  mutated
                )
              )
          }
        }
      }
    }
    mutants.toVector
  }

  private def headers(module: Module): Vector[Mutant] = {
    val version = module.header.version
    val older   =
      if (version.minor > 0)
        Vector(Mutant("header version 1.0", module.copy(header = module.header.copy(version = Version(1, 0)))))
      else Vector.empty
    val bound =
      if (module.header.bound.raw != 1)
        Vector(Mutant("header bound 1", module.copy(header = module.header.copy(bound = Word(1)))))
      else Vector.empty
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
