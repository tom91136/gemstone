package net.kurobako.gemstone.isa.spirv

import VMInvocation.*
import VMMemory.*
import net.kurobako.gemstone.vm.*

private object Op {
  type Flow[A] = AddressSpace.ReadResult[A]

  val Done: AddressSpace.ReadResult[Unit] = Right(())

  /** An instruction whose operands failed load-time checks faults only when it executes. */
  class Fail(fault: Fault) extends Op {
    private val result                                                                      = Left(fault)
    def run(execution: InvocationState, memory: MemoryState): AddressSpace.ReadResult[Unit] = result
    override def failure: Option[Fault]                                                     = Some(fault)
  }

  /** An op whose run is a closure over its lowered operands; used where a dedicated class adds nothing. */
  class Dynamic(body: (InvocationState, MemoryState) => AddressSpace.ReadResult[Unit]) extends Op {
    def run(execution: InvocationState, memory: MemoryState): AddressSpace.ReadResult[Unit] = body(execution, memory)
  }

  /** Two adjacent instructions run as one dispatch step: `first` at its pc, then `second`, which stays in the op table
    * at `secondPc` so a suspension or preemption between them resumes there unfused.
    */
  final class Fused(val first: Op, val second: Op, val secondPc: Int) extends Op {
    override def firstHalf(execution: InvocationState, memory: MemoryState): AddressSpace.ReadResult[Unit] =
      first.run(execution, memory)

    def run(execution: InvocationState, memory: MemoryState): AddressSpace.ReadResult[Unit] =
      first.run(execution, memory) match {
        case Right(_) =>
          memory.pc = secondPc
          // the loop counts one issue per step, so the pair's second instruction is counted here, before it can
          // suspend or fault
          execution.issued += 1L
          second.run(execution, memory)
        case failed => failed
      }
  }

  /** A step that writes its result and falls through to the next instruction. */
  def step(body: (InvocationState, MemoryState) => AddressSpace.ReadResult[Unit]): Op =
    Dynamic { (execution, memory) =>
      body(execution, memory) match {
        case Right(_) =>
          execution.pc += 1
          Done
        case failed => failed
      }
    }

  /** `outcome`, then the invocation continues at the next instruction. */
  def advancing(execution: InvocationState)(outcome: => Flow[Unit]): Flow[Unit] =
    outcome.map(_ => execution.pc += 1)

  /** Suspends the invocation at a collective rendezvous built from its current position. */
  inline def suspend(
      execution: InvocationState,
      inline request: (Int, Int) => VMCollectives.Request
  ): AddressSpace.ReadResult[Unit] = {
    execution.suspend(request(execution.currentFunction.id, execution.pc))
    Done
  }

  /** Instructions without an execution effect. */
  object Next extends Op {
    def run(execution: InvocationState, memory: MemoryState): AddressSpace.ReadResult[Unit] = {
      execution.pc += 1
      Done
    }
    override def structural: Boolean = true
  }

  /** `count` consecutive instructions without an execution effect. */
  class Skip(count: Int) extends Op {
    def run(execution: InvocationState, memory: MemoryState): AddressSpace.ReadResult[Unit] = {
      execution.pc += count
      Done
    }
    override def structural: Boolean = true
  }

  def undefined(id: Int): Fault = Fault.InvalidRequest(s"SPIR-V value %$id is undefined")

  /** Whether `count` elements of `size` bytes past `base` leave the 64-bit address space; `count` is unsigned, as the
    * size_t offsets of OpenCL.std are.
    */
  def displacementOverflows(base: Long, count: Long, size: Long): Boolean =
    count < 0L || Math.multiplyHigh(count, size) != 0L || java.lang.Long.compareUnsigned(base + count * size, base) < 0

  def displacementFault(base: Long, count: Long, size: Long): Fault = Fault.Memory(
    s"SPIR-V address 0x${java.lang.Long.toHexString(base)} + ${java.lang.Long.toUnsignedString(count)} * $size bytes " +
      "leaves the address space"
  )

  /** The op a lowering produced, or one that faults with its load-time failure. */
  def lowered(op: Either[Fault, Op]): Op = op.fold(Fail(_), identity)

  /** Checks the memory scope and semantics operands of an atomic or barrier. */
  def memoryControls(values: InvocationValues, scope: Int, semantics: Int, opcode: String): Either[Fault, Unit] =
    for {
      memoryScope <- scalar(values, scope)
      _           <- Either.cond(
        memoryScope >= 0L && memoryScope <= 6L,
        (),
        Fault.InvalidRequest(s"$opcode has invalid memory scope $memoryScope")
      )
      memorySemantics <- scalar(values, semantics)
      _               <- Either.cond(
        (memorySemantics & ~0xffdeL) == 0L,
        (),
        Fault.InvalidRequest(
          s"$opcode has unknown memory-semantics bits 0x${java.lang.Long.toHexString(memorySemantics)}"
        )
      )
    } yield ()

  def isWorkgroupOrSubgroup(scope: Long): Boolean = scope == Scope.Workgroup || scope == Scope.Subgroup

  def dispatchLocal(values: InvocationValues, scope: Int): Boolean =
    scalar(values, scope).exists(memoryScope => isWorkgroupOrSubgroup(memoryScope) || memoryScope == Scope.Invocation)

  def scopeFault(opcode: String, scope: Long): Fault =
    Fault.Unsupported(s"$opcode execution scope $scope is not Subgroup or Workgroup")

  def scalar(values: InvocationValues, id: Int): Either[Fault, Long] =
    if (values.program.scalarSlot(id)) Right(values.scalars(id))
    else values.get(id) match {
      case Some(VMValue.Bits(_, Array(value))) => Right(value)
      case Some(VMValue.Bits(_, lanes)) => Left(Fault.InvalidRequest(s"SPIR-V value %$id has ${lanes.length} lanes"))
      case Some(_)                      => Left(Fault.InvalidRequest(s"SPIR-V value %$id is not numeric"))
      case None                         => Left(undefined(id))
    }

  def conditionalOperand(values: InvocationValues, pairs: Array[Int]): Either[Fault, Int] =
    (0 until pairs.length by 2).view
      .map(index => scalar(values, pairs(index)).map(value => (value != 0L, pairs(index + 1))))
      .collectFirst[Either[Fault, Int]] {
        case Left(error)            => Left(error)
        case Right((true, operand)) => Right(operand)
      }
      .getOrElse(Left(Fault.InvalidRequest("OpConditionalCopyObjectINTEL has no operand whose condition holds")))

  def bits(values: InvocationValues, id: Int): Either[Fault, Array[Long]] = values.get(id) match {
    case Some(VMValue.Bits(_, lanes)) => Right(lanes)
    case Some(_)                      => Left(Fault.InvalidRequest(s"SPIR-V value %$id is not numeric"))
    case None                         => Left(undefined(id))
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  def address(values: InvocationValues, id: Int): Either[Fault, Pointer] = {
    val found = values.pointer(id)
    if (found != null) Right(found) else Left(addressFault(values, id))
  }

  def addressFault(values: InvocationValues, id: Int): Fault = values.get(id) match {
    case Some(_) => Fault.InvalidRequest(s"SPIR-V value %$id is not a pointer")
    case None    => undefined(id)
  }

  def retag(value: VMValue, typeId: Int): VMValue = value match {
    case VMValue.Bits(_, lanes)      => VMValue.Bits(typeId, lanes)
    case VMValue.Address(_, pointer) => VMValue.Address(typeId, pointer)
  }

  /** Copies value `from` into `to` under the static type of `to`. */
  def transfer(values: InvocationValues, from: Int, to: Int, typeId: Int): Either[Fault, Unit] =
    transfer(values, values, from, to, typeId)

  def transfer(
      source: InvocationValues,
      target: InvocationValues,
      from: Int,
      to: Int,
      typeId: Int
  ): Either[Fault, Unit] =
    if (source.program.scalarSlot(from) && source.program.scalarSlot(to)) {
      target.scalars(to) = source.scalars(from)
      Right(())
    } else source.get(from) match {
      case Some(value) => Right(target.update(to, retag(value, typeId)))
      case None        => Left(undefined(from))
    }
}

/** One lowered instruction. Operand ids, shapes and widths are resolved when the program loads. */
private abstract class Op {
  def run(execution: InvocationState, memory: MemoryState): AddressSpace.ReadResult[Unit]

  def structural: Boolean = false

  /** The op run up to a preemption point between a fused pair's halves; a single op is indivisible. */
  def firstHalf(execution: InvocationState, memory: MemoryState): AddressSpace.ReadResult[Unit] =
    run(execution, memory)

  /** The fault lowering found, where the op only raises it. */
  def failure: Option[Fault] = None
}
