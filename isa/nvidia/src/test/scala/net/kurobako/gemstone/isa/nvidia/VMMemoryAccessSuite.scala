package net.kurobako.gemstone.isa.nvidia

import VMIR.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.semantics.Space
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.*
import net.kurobako.gemstone.vm.LaunchGeometry.*
import programs.*
import scala.collection.mutable
import scala.runtime.LongRef

class VMMemoryAccessSuite extends Suite {
  private val sharedBase = VMAddressSpace.SharedBase
  private val allocation = AllocationId(1)

  private class ObservedMemory extends RegionMemory(AllocationId(1) -> 64) {
    val base: GuestAddress                     = GuestAddress(RegionMemory.Base)
    val scalarWrites: mutable.ArrayBuffer[Int] = mutable.ArrayBuffer.empty
    val systemWrites: mutable.ArrayBuffer[Int] = mutable.ArrayBuffer.empty
    val systemReads: mutable.ArrayBuffer[Int]  = mutable.ArrayBuffer.empty

    override def writeValue(address: GuestAddress, value: Long, size: Int in 1 ~ 8): Either[Fault, Unit] = {
      scalarWrites += size
      super.writeValue(address, value, size)
    }
    override def readSystemValue(address: GuestAddress, size: Int in 1 ~ 8): Either[Fault, Long] = {
      systemReads += size
      super.readValue(address, size)
    }
    override def writeSystemValue(address: GuestAddress, value: Long, size: Int in 1 ~ 8): Either[Fault, Unit] = {
      systemWrites += size
      super.writeValue(address, value, size)
    }
    def word(offset: Int >= 0): Int = getInt(allocation, offset)
  }

  test("a uniform warp unlock cannot clear a subsequent owner's lock") {
    class LockMemory extends ObservedMemory {
      override def writeValue(address: GuestAddress, value: Long, size: Int in 1 ~ 8): Either[Fault, Unit] =
        super.writeValue(address, value, size).flatMap { _ =>
          if (scalarWrites.size == 1)
            atomicModifyValue(address, size)(_ => 1L).map(previous => assertEquals(previous, 0L))
          else Right(())
        }
    }
    val memory = LockMemory()
    memory.putInt(allocation, 0, 1)
    val instructions = Vec(
      Instruction.Store(Value.Immediate(memory.base.raw), Value.Immediate(0), 32, MemoryAccess.Global(false)),
      Instruction.Return
    )
    assertEquals(execute(instructions, memory, threads = 32), Right(()))
    assertEquals(memory.word(0), 1)
  }

  test("uniform stores from distinct warps retain separate transactions") {
    val memory       = ObservedMemory()
    val instructions = Vec(
      Instruction.Store(
        Value.Immediate(memory.base.raw),
        Value.Immediate(7),
        32,
        MemoryAccess.Global(false)
      ),
      Instruction.Return
    )
    assertEquals(execute(instructions, memory, threads = 64), Right(()))
    assertEquals(Vec.from(memory.scalarWrites), Vec(4, 4))
    assertEquals(Right(memory.word(0)), Right(7))
  }

  test("a uniform global load reads its address once per warp and broadcasts the value") {
    @SuppressWarnings(Array("scalafix:DisableSyntax.var", "scalafix:DisableSyntax.null"))
    class ChangingMemory extends RegionMemory(allocation -> 320) {
      val base: GuestAddress = GuestAddress(RegionMemory.Base)
      var reads              = 0
      override def readValueInto(address: GuestAddress, size: Int in 1 ~ 8, into: LongRef): Fault | Null = {
        val fault = super.readValueInto(address, size, into)
        if (fault == null) {
          reads += 1
          if (reads == 1) putInt(allocation, 0, 22)
        }
        fault
      }
    }
    val memory = ChangingMemory()
    memory.putInt(allocation, 0, 11)
    val output  = memory.base.raw + 16L
    val program = Vec(
      Instruction.Move(r(0), immediate(memory.base.raw), 64),
      Instruction.Load(r(1), register(0), 32, false, MemoryAccess.Global(false)),
      Instruction.IntegerBinary(
        IntegerOperation.MultiplyLow,
        r(2),
        Value.ThreadId(LaunchGeometry.Axis.X),
        immediate(4),
        64
      ),
      Instruction.IntegerBinary(IntegerOperation.Add, r(2), register(2), immediate(output), 64),
      Instruction.Store(register(2), register(1), 32, MemoryAccess.Global(false)),
      Instruction.Return
    )
    assertEquals(execute(program, memory, threads = 64), Right(()))
    assertEquals(memory.reads, 2)
    assertEquals(
      Vec.tabulate(64)(index => memory.getInt(allocation, (16 + index * 4).unsafe[Int >= 0])),
      Vec.tabulate(64)(index => if (index < 32) 11 else 22)
    )
  }

  test("shared, local, and generic vector accesses preserve their address routing") {
    val memory  = ObservedMemory()
    val base    = memory.base
    val frame   = VMAddressSpace.LocalWindowBase + VMAddressSpace.StackTop
    val program = Vec(
      Instruction.Move(r(0), Value.Immediate(11), 32),
      Instruction.Move(r(1), Value.Immediate(22), 32),
      Instruction.StoreVector(
        Value.Immediate(sharedBase),
        Vec(register(0), register(1)),
        32,
        MemoryAccess.Shared
      ),
      Instruction.LoadVector(Vec(r(2), r(3)), Value.Immediate(sharedBase), 32, false, MemoryAccess.Shared),
      Instruction.Store(Value.Immediate(base.raw), register(2), 32, MemoryAccess.Global(false)),
      Instruction.Store(Value.Immediate(base.raw + 4L), register(3), 32, MemoryAccess.Global(false)),
      Instruction.StoreVector(
        Value.FrameBase,
        Vec(register(0), register(1)),
        32,
        MemoryAccess.Local
      ),
      Instruction.LoadVector(Vec(r(4), r(5)), Value.FrameBase, 32, false, MemoryAccess.Local),
      Instruction.Store(Value.Immediate(base.raw + 8L), register(4), 32, MemoryAccess.Global(false)),
      Instruction.Store(Value.Immediate(base.raw + 12L), register(5), 32, MemoryAccess.Global(false)),
      Instruction.StoreVector(
        Value.Immediate(sharedBase + 8L),
        Vec(register(0), register(1)),
        32,
        MemoryAccess.Generic(false)
      ),
      Instruction.LoadVector(
        Vec(r(6), r(7)),
        Value.Immediate(sharedBase + 8L),
        32,
        false,
        MemoryAccess.Generic(false)
      ),
      Instruction.Store(Value.Immediate(base.raw + 16L), register(6), 32, MemoryAccess.Global(false)),
      Instruction.Store(Value.Immediate(base.raw + 20L), register(7), 32, MemoryAccess.Global(false)),
      Instruction.StoreVector(
        Value.Immediate(frame + 8L),
        Vec(register(0), register(1)),
        32,
        MemoryAccess.Generic(false)
      ),
      Instruction.LoadVector(Vec(r(8), r(9)), Value.Immediate(frame + 8L), 32, false, MemoryAccess.Generic(false)),
      Instruction.Store(Value.Immediate(base.raw + 24L), register(8), 32, MemoryAccess.Global(false)),
      Instruction.Store(Value.Immediate(base.raw + 28L), register(9), 32, MemoryAccess.Global(false)),
      Instruction.Return
    )
    assertEquals(execute(program, memory), Right(()))
    assertEquals(
      Vec.tabulate(8)(index => memory.word((index * 4).unsafe[Int >= 0])),
      Vec(11, 22, 11, 22, 11, 22, 11, 22)
    )
  }

  test("generic stores to registered allocations below 4 GiB reach global memory") {
    class LowMemory extends ArrayMemory {
      val globalWrites: mutable.ArrayBuffer[Long] = mutable.ArrayBuffer.empty
      override def writeValue(address: GuestAddress, value: Long, size: Int in 1 ~ 8): Either[Fault, Unit] = {
        globalWrites += address.raw
        super.writeValue(address, value, size)
      }
    }
    val memory = LowMemory()
    memory.allocate(allocation, 64, GuestAddress(sharedBase))
    memory.allocate(AllocationId(2), 64, GuestAddress(8L))
    val program = Vec(
      Instruction.Store(Value.Immediate(sharedBase), Value.Immediate(0x1111), 32, MemoryAccess.Generic(false)),
      Instruction.Store(Value.Immediate(8L), Value.Immediate(0x2222), 32, MemoryAccess.Generic(false)),
      Instruction.Return
    )
    assertEquals(execute(program, memory), Right(()))
    assertEquals(Vec.from(memory.globalWrites), Vec(sharedBase, 8L))
    assertEquals(memory.getInt(allocation, 0), 0x1111)
    assertEquals(memory.getInt(AllocationId(2), 0), 0x2222)
  }

  test("generic window access skips allocation lookup until the window holds one") {
    class CountingMemory extends ArrayMemory {
      val lookups: mutable.ArrayBuffer[Long] = mutable.ArrayBuffer.empty
      override def locate(address: GuestAddress, size: Int >= 0): Either[Fault, AddressSpace.Location] = {
        lookups += address.raw
        super.locate(address, size)
      }
    }
    val memory = CountingMemory()
    memory.allocate(allocation, 64, GuestAddress(ArrayMemory.Base))
    val shared = Vec(
      Instruction.Store(Value.Immediate(sharedBase + 8L), Value.Immediate(0x3333), 32, MemoryAccess.Generic(false)),
      Instruction.Return
    )
    assertEquals(execute(shared, memory), Right(()))
    assertEquals(memory.lookups.length, 0)

    memory.allocate(AllocationId(2), 64, GuestAddress(sharedBase))
    val global = Vec(
      Instruction.Store(Value.Immediate(sharedBase + 8L), Value.Immediate(0x4444), 32, MemoryAccess.Generic(false)),
      Instruction.Return
    )
    assertEquals(execute(global, memory), Right(()))
    assertEquals(memory.getInt(AllocationId(2), 8), 0x4444)
    assert(memory.lookups.nonEmpty)
  }

  test("generic atomics on a registered allocation below 4 GiB reach global memory") {
    val memory = ArrayMemory()
    memory.allocate(allocation, 64, GuestAddress(sharedBase))
    val program = Vec(
      Instruction.Atomic(
        Some(r(0)),
        Value.Immediate(sharedBase),
        Value.Immediate(1),
        32,
        MemorySpace.Generic,
        AtomicOperation.Add
      ),
      Instruction.Return
    )
    assertEquals(execute(program, memory), Right(()))
    assertEquals(memory.getInt(allocation, 0), 1)
  }

  test("shared-window generic loads, stores and atomics alias explicit shared storage") {
    val memory   = ObservedMemory()
    val output   = memory.base
    val alias    = VMAddressSpace.SharedWindowBase + 16L
    val explicit = sharedBase + 16L
    val program  = Vec(
      Instruction.StoreVector(
        Value.Immediate(alias),
        Vec(Value.Immediate(11), Value.Immediate(22)),
        32,
        MemoryAccess.Generic(false)
      ),
      Instruction.LoadVector(Vec(r(0), r(1)), Value.Immediate(explicit), 32, false, MemoryAccess.Shared),
      Instruction.Atomic(
        Some(r(2)),
        Value.Immediate(alias),
        Value.Immediate(7),
        32,
        MemorySpace.Generic,
        AtomicOperation.Add
      ),
      Instruction.Load(r(3), Value.Immediate(explicit), 32, false, MemoryAccess.Shared),
      Instruction.Store(Value.Immediate(explicit), Value.Immediate(42), 32, MemoryAccess.Shared),
      Instruction.Load(r(4), Value.Immediate(alias), 32, false, MemoryAccess.Generic(false)),
      Instruction.StoreVector(
        Value.Immediate(output.raw),
        Vec(
          register(0),
          register(1),
          register(2),
          register(3),
          register(4)
        ),
        32,
        MemoryAccess.Global(false)
      ),
      Instruction.Return
    )
    assertEquals(execute(program, memory), Right(()))
    assertEquals(
      Vec.tabulate(5)(index => memory.word((index * 4).unsafe[Int >= 0])),
      Vec(11, 22, 11, 18, 42)
    )
  }

  test("shared-window bounds exclude other cluster CTAs and straddling or overflowing accesses") {
    val base  = VMAddressSpace.SharedWindowBase
    val limit = base + VMAddressSpace.SharedWindowSize
    assert(VMAddressSpace.isShared(base))
    assert(VMAddressSpace.isShared(limit - 8, 8))
    for (address <- Vec(base - 1, limit, limit - 4, Long.MaxValue)) assert(!VMAddressSpace.isShared(address, 8))
    for (address <- Vec(base - 8, limit, Long.MaxValue & ~7L)) {
      val memory     = ObservedMemory()
      val operations = Vec(
        Instruction.Load(r(0), Value.Immediate(address), 64, false, MemoryAccess.Generic(false)),
        Instruction.Store(Value.Immediate(address), Value.Immediate(1), 64, MemoryAccess.Generic(false)),
        Instruction.Atomic(
          Some(r(0)),
          Value.Immediate(address),
          Value.Immediate(1),
          64,
          MemorySpace.Generic,
          AtomicOperation.Add
        )
      )
      operations.foreach { operation =>
        assert(execute(Vec(operation, Instruction.Return), memory).left.toOption.exists {
          case Fault.Memory(_) => true
          case _               => false
        })
      }
    }
  }

  test("global and generic vector stores retain coherent packed writes and system scope") {
    val memory = ObservedMemory()
    val base   = memory.base
    val vector = Vec(
      Instruction.Move(r(0), Value.Immediate(101), 32),
      Instruction.Move(r(1), Value.Immediate(668), 32),
      Instruction.StoreVector(
        Value.Immediate(base.raw),
        Vec(register(0), register(1)),
        32,
        MemoryAccess.Global(false)
      ),
      Instruction.Return
    )
    assertEquals(execute(vector, memory), Right(()))
    assertEquals(Vec.from(memory.scalarWrites), Vec(8))

    memory.scalarWrites.clear()
    val system = Vec(
      Instruction.Move(r(0), Value.Immediate(303), 32),
      Instruction.Store(Value.Immediate(base.raw + 16L), register(0), 32, MemoryAccess.Global(true)),
      Instruction.Load(r(1), Value.Immediate(base.raw + 16L), 32, false, MemoryAccess.Global(true)),
      Instruction.Return
    )
    assertEquals(execute(system, memory), Right(()))
    assertEquals(Vec.from(memory.systemWrites), Vec(4))
    assertEquals(Vec.from(memory.systemReads), Vec(4))
    assertEquals(Right(memory.word(16)), Right(303))

    memory.systemWrites.clear()
    memory.systemReads.clear()
    val vectorSystem = Vec(
      Instruction.Move(r(0), Value.Immediate(101), 32),
      Instruction.Move(r(1), Value.Immediate(668), 32),
      Instruction.StoreVector(
        Value.Immediate(base.raw + 24L),
        Vec(register(0), register(1)),
        32,
        MemoryAccess.Global(true)
      ),
      Instruction.LoadVector(
        Vec(r(2), r(3)),
        Value.Immediate(base.raw + 24L),
        32,
        false,
        MemoryAccess.Global(true)
      ),
      Instruction.StoreVector(
        Value.Immediate(base.raw + 32L),
        Vec(register(2), register(3)),
        32,
        MemoryAccess.Generic(true)
      ),
      Instruction.LoadVector(
        Vec(r(4), r(5)),
        Value.Immediate(base.raw + 32L),
        32,
        false,
        MemoryAccess.Generic(true)
      ),
      Instruction.Return
    )
    assertEquals(execute(vectorSystem, memory), Right(()))
    assertEquals(Vec.from(memory.systemWrites), Vec(4, 4, 4, 4))
    assertEquals(Vec.from(memory.systemReads), Vec(4, 4, 4, 4))
    assertEquals(Right(memory.word(24)), Right(101))
    assertEquals(Right(memory.word(28)), Right(668))
    assertEquals(Right(memory.word(32)), Right(101))
    assertEquals(Right(memory.word(36)), Right(668))
  }

  test("generic parameter-buffer scalar and vector accesses stay inside the parameter buffer") {
    val memory    = ObservedMemory()
    val parameter = Value.Immediate(VMAddressSpace.ParameterBase)
    val program   = Vec(
      Instruction.Move(r(0), Value.Immediate(0x11223344L), 32),
      Instruction.Store(parameter, register(0), 32, MemoryAccess.Generic(false)),
      Instruction.Load(r(1), parameter, 32, false, MemoryAccess.Generic(true)),
      Instruction.LoadVector(Vec(r(2), r(3)), parameter, 32, false, MemoryAccess.Generic(true)),
      Instruction.StoreVector(
        Value.Immediate(memory.base.raw),
        Vec(register(1), register(2), register(3)),
        32,
        MemoryAccess.Global(false)
      ),
      Instruction.Return
    )
    assertEquals(
      execute(
        program,
        memory,
        parameters = Vec(KernelParameter("block", 0, 8)),
        arguments = Map(("block": NonEmpty[String]) -> Argument(Vec[Byte](1, 2, 3, 4, 5, 6, 7, 8).unsafe))
      ),
      Right(())
    )
    assertEquals(Vec(memory.word(0), memory.word(4), memory.word(8)), Vec(0x11223344, 0x11223344, 0x08070605))
    assertEquals(Vec.from(memory.scalarWrites), Vec(4, 4, 4))
    assert(memory.systemReads.isEmpty)
  }

  private def executeWithWholeWindow(instructions: Vec[Instruction], memory: AddressSpace): Either[Fault, Unit] = {
    val compiled = kernel(instructions, Vec.empty)
    LaunchGeometry.forLaunch(Dimensions.One, Dimensions.One).left.map(Fault.InvalidRequest(_)).flatMap(
      VMInterpreter.execute(
        compiled,
        _,
        Map.empty,
        memory,
        stackBytes = VMAddressSpace.StackTop.toInt.unsafe[Int >= 0]
      )
    )
  }

  private def refusals(address: Long, access: MemoryAccess): Vec[Option[String]] = {
    val space = access match {
      case MemoryAccess.Global(_) => MemorySpace.Global
      case _                      => MemorySpace.Generic
    }
    Vec(
      Instruction.Load(r(0), Value.Immediate(address), 32, false, access),
      Instruction.Store(Value.Immediate(address), Value.Immediate(1), 32, access),
      Instruction.Atomic(Some(r(0)), Value.Immediate(address), Value.Immediate(1), 32, space, AtomicOperation.Add)
    ).map(operation =>
      executeWithWholeWindow(Vec(operation, Instruction.Return), ObservedMemory()).left.toOption.map(_.message.raw)
    )
  }

  test("generic accesses reach shared and local memory through windows of 16 MiB, and global memory outside them") {
    Vec(sharedBase, sharedBase + 0xfffffcL, 0x1000000L, 0x1fffffcL).foreach { address =>
      assertEquals(refusals(address, MemoryAccess.Generic(false)), Vec(None, None, None), address.toHexString)
    }
    Vec(sharedBase - 4L, sharedBase + 0x1000000L, 0x20000000L, 8L, 0xfffffcL, 0x2000000L).foreach { address =>
      assert(refusals(address, MemoryAccess.Generic(false)).forall(_.nonEmpty), address.toHexString)
    }
  }

  test("a global access at an address of a window faults, naming the window and the address") {
    Vec(sharedBase + 8L -> "shared", 0x1000008L -> "local").foreach { (address, window) =>
      refusals(address, MemoryAccess.Global(false)).foreach(refusal =>
        assert(
          refusal.exists(message =>
            message.contains(s"$window window") && message.contains(s"0x${address.toHexString}")
          ),
          refusal.toString
        )
      )
    }
  }

  test("a generic vector access cannot leave a window through its base") {
    Vec(sharedBase + 0x1000000L, 0x2000000L).foreach { edge =>
      def outcomes(start: Long, elements: Int) = {
        val registers = Vec.tabulate(elements)(index => r(index))
        Vec(
          Instruction.LoadVector(registers, Value.Immediate(start), 32, false, MemoryAccess.Generic(false)),
          Instruction.StoreVector(
            Value.Immediate(start),
            Vec.tabulate(elements)(index => register(index)),
            32,
            MemoryAccess.Generic(false)
          )
        ).map(access => executeWithWholeWindow(Vec(access, Instruction.Return), ObservedMemory()))
      }
      assertEquals(outcomes(edge - 16L, 4), Vec(Right(()), Right(())))
      assert(
        outcomes(edge - 8L, 4).forall {
          case Left(_: Fault.Misaligned) => true
          case _                         => false
        },
        edge.toHexString
      )
      assert(outcomes(edge - 8L, 3).forall(_.isLeft), edge.toHexString)
    }
  }

  test("no host user-space address reaches parameter, constant, shared or global memory") {
    for (
      (accesses, samples) <- List(
        List(MemoryAccess.Global(false))                              -> HostAddresses.Samples,
        List(MemoryAccess.Generic(false), MemoryAccess.Generic(true)) -> HostAddresses.AboveLocalWindow
      )
    )
      for {
        access <- accesses
        sample <- samples
      } {
        val program = Vec(Instruction.Load(r(0), Value.Immediate(sample), 32, false, access), Instruction.Return)
        assert(
          execute(program, ObservedMemory()).isLeft,
          s"host address 0x${sample.toHexString} resolved through $access"
        )
      }
  }

  test("vector memory faults still surface when the complete range is out of bounds") {
    val memory  = ObservedMemory()
    val outside = memory.base.raw + 64L
    val program = Vec(
      Instruction.LoadVector(Vec(r(0), r(1)), Value.Immediate(outside), 32, false, MemoryAccess.Generic(false)),
      Instruction.Return
    )
    assert(execute(program, memory).left.toOption.exists {
      case Fault.Memory(_) => true
      case _               => false
    })
  }

  test("parameter buffers retain exact boundaries across allocation and workgroup reuse") {
    val workgroup = VMWorkgroup(1)
    val block     = workgroup.allocateBuffer(Array[Byte](1, 2))
    val next      = workgroup.allocateBuffer(Array[Byte](3, 4))
    assertEquals(block, VMAddressSpace.ParameterBase)
    assertEquals(workgroup.bufferBytes(block, 2).map(_.toSeq), Some(Seq[Byte](1, 2)))
    assertEquals(workgroup.withBuffer(block + 1, 2)((_, offset) => Option(offset))(None), None)
    assertEquals(workgroup.withBuffer(block + 2, 0)((_, offset) => Option(offset))(None), Some(2))
    assertEquals(workgroup.bufferBytes(next, 2).map(_.toSeq), Some(Seq[Byte](3, 4)))
    assertEquals(workgroup.withBuffer(Long.MaxValue, 1)((_, offset) => Option(offset))(None), None)
    workgroup.reset()
    assertEquals(workgroup.withBuffer(next, 1)((_, offset) => Option(offset))(None), None)
    assertEquals(workgroup.allocateBuffer(Array[Byte](7)), VMAddressSpace.ParameterBase)
  }

  private def executePredicated(
      instructions: Vec[PredicatedInstruction],
      memory: AddressSpace,
      threads: Int > 0
  ): Either[Fault, Unit] =
    LaunchGeometry.forLaunch(Dimensions(threads, 1, 1), Dimensions.One).left.map(Fault.InvalidRequest(_)).flatMap(
      VMInterpreter.execute(
        Kernel(Entry(Routine("test", ExecutableProgram(instructions), 0, 0), Vec.empty), "PTX"),
        _,
        Map.empty,
        memory
      )
    )

  private val LaneFault = "lane (\\d+):".r

  private def faultLane(result: Either[Fault, Unit]): Option[String] = result match {
    case Left(Fault.Memory(detail)) => LaneFault.findFirstMatchIn(detail).map(_.group(1))
    case _                          => None
  }

  test("a faulting staged store reports the lane that issued it") {
    val memory                                  = ObservedMemory()
    val outside                                 = immediate(memory.base.raw + 0x100000L)
    def on(lane: Int, instruction: Instruction) =
      PredicatedInstruction(instruction, Some(ExecutionPredicate(p(0), lane == 0)))
    val program = Vec(
      PredicatedInstruction(
        Instruction.SetPredicate(p(0), Comparison.Equal, NumericFormat.Unsigned(32), Value.LaneId, immediate(1)),
        None
      ),
      on(1, Instruction.Load(r(0), immediate(memory.base.raw), 32, false, MemoryAccess.Global(false))),
      on(0, Instruction.Store(outside, immediate(0), 32, MemoryAccess.Global(true))),
      PredicatedInstruction(Instruction.Return, None)
    )
    assertEquals(faultLane(executePredicated(program, memory, 2)), Some("0"))
  }

  test("a faulting read preparation reports the lane whose range faulted") {
    class PreparedMemory extends ObservedMemory {
      override def prepareReads(ranges: AddressSpace.ReadRanges): Either[Fault, Unit] =
        (0 until ranges.length).foldLeft[Either[Fault, Unit]](Right(()))((result, index) =>
          result.flatMap(_ => locate(ranges.address(index), ranges.size(index)).map(_ => ()))
        )
    }
    val memory  = PreparedMemory()
    val program = Vec(
      Instruction.IntegerBinary(IntegerOperation.MultiplyLow, r(1), Value.LaneId, immediate(0x100000L), 64),
      Instruction.IntegerBinary(IntegerOperation.Add, r(1), register(1), immediate(memory.base.raw), 64),
      Instruction.Load(r(0), register(1), 32, false, MemoryAccess.Global(false)),
      Instruction.Return
    )
    assertEquals(faultLane(execute(program, memory, threads = 2)), Some("1"))
  }

  private val block                        = Vec(KernelParameter("block", 0, 16))
  private val blockBytes                   = Vec.tabulate(16)(index => (0xf0 + index).toByte)
  private def parameterAt(offset: Long)    = immediate(VMAddressSpace.ParameterBase + offset)
  private def always(issued: Instruction)  = PredicatedInstruction(issued, None)
  private def guarded(issued: Instruction) = PredicatedInstruction(issued, Some(ExecutionPredicate(p(0), false)))

  private def executeBlock(
      instructions: Vec[PredicatedInstruction],
      memory: AddressSpace,
      threads: Int > 0,
      control: TaskControl = TaskControl()
  ): Either[Fault, Unit] =
    LaunchGeometry.forLaunch(Dimensions(threads, 1, 1), Dimensions.One).left.map(Fault.InvalidRequest(_)).flatMap(
      VMInterpreter.execute(
        Kernel(Entry(Routine("test", ExecutableProgram(instructions), 0, 0), block), "PTX"),
        _,
        Map(("block": NonEmpty[String]) -> Argument(blockBytes.unsafe)),
        memory,
        control
      )
    )

  private def fromLane(first: Int) = always(
    Instruction.SetPredicate(
      p(0),
      Comparison.GreaterThanOrEqual,
      NumericFormat.Unsigned(32),
      Value.LaneId,
      immediate(first)
    )
  )

  test("a parameter load at a fixed address reaches every active lane of every warp and no other") {
    for (access <- Vec(MemoryAccess.Parameter, MemoryAccess.Global(false), MemoryAccess.Generic(false))) {
      val threads = 70
      val memory  = RegionMemory(allocation -> threads * 16)
      val target  = r(9)
      val program = Vec(
        fromLane(3),
        always(Instruction.Move(r(0), immediate(7), 32)),
        always(Instruction.Move(r(1), immediate(8), 32)),
        always(Instruction.Move(r(2), immediate(9), 32)),
        always(Instruction.Move(r(3), immediate(10), 32)),
        guarded(Instruction.Load(r(0), parameterAt(4), 8, true, access)),
        guarded(Instruction.LoadVector(Vec(r(1), r(2), r(3)), parameterAt(4), 32, false, access)),
        always(Instruction.IntegerBinary(
          IntegerOperation.MultiplyLow,
          target,
          Value.ThreadId(LaunchGeometry.Axis.X),
          immediate(16),
          64
        )),
        always(Instruction.IntegerBinary(
          IntegerOperation.Add,
          target,
          Value.Register(target),
          immediate(RegionMemory.Base),
          64
        )),
        always(Instruction.StoreVector(
          Value.Register(target),
          Vec(register(0), register(1), register(2), register(3)),
          32,
          MemoryAccess.Global(false)
        )),
        always(Instruction.Return)
      )
      assertEquals(executeBlock(program, memory, 70), Right(()))
      for (lane <- 0 until threads) {
        val words = Vec.tabulate(4)(index => memory.getInt(allocation, (lane * 16 + index * 4).unsafe[Int >= 0]))
        assertEquals(
          words,
          if ((lane & 31) < 3) Vec(7, 8, 9, 10) else Vec(-12, 0xf7f6f5f4, 0xfbfaf9f8, 0xfffefdfc),
          clues(access, lane)
        )
      }
    }
  }

  test("an observed parameter load at a fixed address reports the access of each active lane") {
    val seen     = mutable.ArrayBuffer.empty[(Int, Space, LaunchObserver.AccessKind, Long, Int)]
    val observer = new LaunchObserver {
      def instruction(at: Fault.Location, state: ArchitecturalState): Either[Fault, Unit] = Right(())
      override def access(
          lane: Int >= 0,
          space: Space,
          kind: LaunchObserver.AccessKind,
          address: Long,
          bytes: Int >= 0,
          scalar: Boolean
      ): Unit = seen += ((lane.raw, space, kind, address, bytes.raw))
    }
    val program = Vec(
      fromLane(30),
      guarded(Instruction.Load(r(0), parameterAt(8), 32, false, MemoryAccess.Parameter)),
      always(Instruction.Return)
    )
    assertEquals(executeBlock(program, RegionMemory(), 64, TaskControl(observer = Some(observer))), Right(()))
    assertEquals(
      seen.toVector,
      Vector(30, 31, 62, 63).map(lane =>
        (lane, Space.Constant, LaunchObserver.AccessKind.Read, VMAddressSpace.ParameterBase + 8L, 4)
      )
    )
  }

  test("a faulting parameter load at a fixed address names the first active lane") {
    val faults = Vec(
      Instruction.Load(r(0), parameterAt(1), 32, false, MemoryAccess.Generic(false)),
      Instruction.Load(r(0), parameterAt(14), 32, false, MemoryAccess.Parameter),
      Instruction.Load(r(0), parameterAt(64), 32, false, MemoryAccess.Parameter),
      Instruction.LoadVector(Vec(r(0), r(1)), parameterAt(12), 32, false, MemoryAccess.Parameter),
      Instruction.LoadVector(Vec(r(0), r(1)), parameterAt(4), 32, false, MemoryAccess.Generic(false))
    )
    for (load <- faults) {
      val result = executeBlock(Vec(fromLane(5), guarded(load), always(Instruction.Return)), RegionMemory(), 64)
      assert(result.left.exists(_.message.raw.contains("lane 5: ")), clues(load, result))
    }
  }
}
