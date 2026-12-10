package net.kurobako.gemstone.isa.spirv

import VMInvocation.*
import VMMemory.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.vm.*
import scala.collection.mutable

/** Marks the id reads that validation found before their definition and faults when such a read finds the definition
  * has not executed in the invocation. Only instructions that take part in a forward reference are wrapped, so every
  * other instruction keeps its lowered cost.
  */
private object ForwardChecks {

  private final class Marks(indexOf: Array[Int]) {
    def index(id: Int): Int = if (id >= 0 && id < indexOf.length) indexOf(id) else -1
  }

  private def indexes(references: Vector[Int], bound: Int): Marks = {
    val indexOf = Array.fill(bound)(-1)
    references.distinct.sorted.zipWithIndex.foreach { (id, index) =>
      if (id >= 0 && id < bound) indexOf(id) = index
    }
    Marks(indexOf)
  }

  private class Defined(inner: Op, indexes: Array[Int]) extends Op {
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    def run(execution: InvocationState, memory: MemoryState): AddressSpace.ReadResult[Unit] =
      inner.run(execution, memory) match {
        case right @ Right(_) =>
          if (!execution.yielded) {
            var index = 0
            while (index < indexes.length) {
              execution.values.markForward(indexes(index))
              index += 1
            }
          }
          right
        case left => left
      }
    override def failure: Option[Fault] = inner.failure
  }

  private class Checked(inner: Op, indexes: Array[Int], ids: Array[Int], opcode: String) extends Op {
    @SuppressWarnings(Array("scalafix:DisableSyntax.return", "scalafix:DisableSyntax.var"))
    def run(execution: InvocationState, memory: MemoryState): AddressSpace.ReadResult[Unit] = {
      var index = 0
      while (index < indexes.length) {
        if (!execution.values.forwardExecuted(indexes(index))) {
          val id   = ids(index)
          val name = execution.values.program.names.get(id).fold("")(value => s" ($value)")
          return Left(Fault.InvalidRequest(
            s"SPIR-V $opcode at instruction ${execution.pc} reads id %$id$name " +
              "before its definition has executed"
          ))
        }
        index += 1
      }
      inner.run(execution, memory)
    }
    override def failure: Option[Fault] = inner.failure
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  def wrap(program: VMProgram, ops: Array[Op], references: Vec[Validation.ForwardReference]): Array[Op] =
    if (references.isEmpty) ops
    else {
      val instructions = program.module.instructions
      val bound        = program.idBound
      val marks        = indexes(references.map(_.id).toVector, bound)
      val definitions  = Array.fill(bound)(-1)
      var pc           = 0
      while (pc < instructions.length) {
        val operands = instructions(pc).operands
        var position = 0
        while (position < operands.length) {
          val operand = operands(position)
          if (operand.kind == OperandKind.IdResult) {
            val id = Operand.id(operand)
            if (id >= 0 && id < bound && definitions(id) < 0) definitions(id) = pc
          }
          position += 1
        }
        pc += 1
      }
      val uses    = mutable.HashMap.empty[Int, mutable.ArrayBuffer[(Int, Int)]]
      val defines = mutable.HashMap.empty[Int, mutable.ArrayBuffer[Int]]
      references.foreach { reference =>
        val index = marks.index(reference.id)
        if (index >= 0) {
          uses.getOrElseUpdate(reference.instruction, mutable.ArrayBuffer.empty) += ((index, reference.id))
          val definition = if (reference.id >= 0 && reference.id < bound) definitions(reference.id) else -1
          if (definition >= 0) {
            val indexes = defines.getOrElseUpdate(definition, mutable.ArrayBuffer.empty)
            if (!indexes.contains(index)) indexes += index
          }
        }
      }
      val wrapped = new Array[Op](ops.length)
      var index   = 0
      while (index < ops.length) {
        val defined = defines.get(index) match {
          case Some(indexes) => Defined(ops(index), indexes.toArray)
          case None          => ops(index)
        }
        wrapped(index) = uses.get(index) match {
          case Some(entries) =>
            Checked(defined, entries.map(_._1).toArray, entries.map(_._2).toArray, instructions(index).opcode.raw)
          case None => defined
        }
        index += 1
      }
      wrapped
    }
}
