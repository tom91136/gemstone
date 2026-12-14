package net.kurobako.gemstone.isa.spirv

import Op.*
import VMInvocation.*
import cats.syntax.all.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.vm.*

private object TaskSequenceOps {
  import Operand.*

  type Runner = (Int, Array[VMValue]) => Either[Fault, Option[VMValue]]

  private val captures = ThreadLocal[TaskCapture]()

  def capture: Option[TaskCapture] = Option(captures.get())

  def capture_=(value: Option[TaskCapture]): Unit = captures.set(value.orNull)

  private val opcodes = Set(
    "OpTaskSequenceCreateALTERA",
    "OpTaskSequenceAsyncALTERA",
    "OpTaskSequenceGetALTERA",
    "OpTaskSequenceReleaseALTERA"
  )

  def executes(instruction: Instruction): Boolean = opcodes(instruction.opcode.raw)

  def execute(execution: InvocationState, instruction: Instruction): Flow[Unit] = instruction match {
    case Instruction.TaskSequenceCreateALTERA(t, d, function, _, _, getCapacity, asyncCapacity) =>
      advancing(execution) {
        Right(execution.values.updateScalar(
          id(d),
          id(t),
          execution.memory.taskSequences.create(
            id(function),
            unsigned(asyncCapacity) & 0xffffffffL,
            unsigned(getCapacity) & 0xffffffffL
          )
        ))
      }
    case Instruction.TaskSequenceAsyncALTERA(sequence, arguments) =>
      async(execution, id(sequence), arguments.map(id(_)))
    case Instruction.TaskSequenceGetALTERA(t, d, sequence) =>
      get(execution, ResultIds(t, d), id(sequence))
    case Instruction.TaskSequenceReleaseALTERA(sequence) =>
      advancing(execution)(
        scalar(execution.values, id(sequence)).map(handle => execution.memory.taskSequences.release(handle))
      )
    case _ => Left(Fault.Unsupported(s"${instruction.opcode} is not a task sequence operation"))
  }

  private def advancing(execution: InvocationState)(outcome: => Flow[Unit]): Flow[Unit] =
    outcome.map(_ => execution.pc += 1)

  private def sequence(execution: InvocationState, operand: Int): Either[Fault, TaskSequence] =
    scalar(execution.values, operand).flatMap { handle =>
      execution.memory.taskSequences.get(handle).toRight(
        Fault.InvalidRequest(s"SPIR-V task sequence $handle does not exist")
      )
    }

  private def runner(execution: InvocationState): Either[Fault, Runner] =
    Option(execution.memory.taskRunner).toRight(Fault.InvalidRequest("SPIR-V task sequences have no runner"))

  private def runOldest(sequence: TaskSequence, run: Runner): Either[Fault, Option[VMValue]] =
    sequence.threads.headOption match {
      case None                           => Left(Fault.Hang("SPIR-V task sequence has no task thread to run"))
      case Some(thread) if thread.running =>
        Left(Fault.Hang("SPIR-V task sequence deadlocked: a task thread waits on itself"))
      case Some(thread) =>
        thread.running = true
        val outcome = run(thread.function, thread.arguments)
        thread.running = false
        outcome.flatMap {
          case Some(value) =>
            if (sequence.results.size.toLong >= sequence.getCapacity)
              Left(Fault.Hang("SPIR-V task sequence deadlocked: its result capacity is full"))
            else {
              sequence.results += value
              sequence.threads.remove(0)
              Right(Some(value))
            }
          case None =>
            sequence.threads.remove(0)
            Right(None)
        }
    }

  private def async(execution: InvocationState, operand: Int, arguments: Vec[Int]): Flow[Unit] = {
    val values = execution.values
    for {
      sequence <- sequence(execution, operand)
      run      <- runner(execution)
      supplied <- arguments.toVector.traverse(argument =>
        values.get(argument).toRight(undefined(argument))
      )
      _ <- {
        val thread = TaskThread(sequence.function, supplied.toArray)
        if (sequence.threads.size.toLong < sequence.asyncCapacity) {
          sequence.threads += thread
          Right(())
        } else runOldest(sequence, run).map { _ =>
          sequence.threads += thread
          ()
        }
      }
    } yield execution.pc += 1
  }

  private def get(execution: InvocationState, ids: ResultIds, operand: Int): Flow[Unit] =
    for {
      sequence <- sequence(execution, operand)
      run      <- runner(execution)
      returned <- if (sequence.results.nonEmpty) Right(true) else runOldest(sequence, run).map(_.isDefined)
      _        <-
        if (returned) Right(())
        else
          Left(
            Fault.InvalidRequest("OpTaskSequenceGetALTERA requires a task sequence function that returns a value")
          )
      value <- sequence.results.headOption.toRight(
        Fault.Hang("SPIR-V task sequence deadlocked: no result to return")
      )
    } yield {
      sequence.results.remove(0)
      execution.values.update(ids.dest, retag(value, ids.resultType))
      execution.pc += 1
    }
}
