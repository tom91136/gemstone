package net.kurobako.gemstone.isa.nvidia

import VMExecution.*
import VMIR.*
import net.kurobako.gemstone.binary.Widths.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.semantics.*
import net.kurobako.gemstone.vm.*

private object VMSemantics {

  /** The result of [[stage]] for an instruction without staged semantics, which the interpreter's own cases handle.
    */
  val Unstaged: Either[Fault, Unit] = Left(Fault.IllegalInstruction("the instruction has no staged semantics"))

  /** Runs a staged instruction on every active lane. */
  def stage(instruction: Instruction, sinks: LaneLoop): Either[Fault, Unit] =
    NvidiaStaged.staged(Execute, instruction)(sinks)(Unstaged)

  def execute(instruction: Instruction, sinks: LaneLoop): Either[Fault, Step] = instruction match {
    case wide: Instruction.AtomicCompareExchangeWide =>
      advance(sinks.compareExchangeWide(wide.destinations, wide.address, wide.comparators, wide.sources, wide.space))
    case _ =>
      val staged = stage(instruction, sinks)
      if (staged eq Unstaged) executeStaged(instruction, sinks.context) else advance(staged)
  }

  private inline def advance(result: Either[Fault, Unit]): Either[Fault, Step] = result match {
    case Left(fault) => Left(fault)
    case _           => Advanced
  }

  private def executeStaged(instruction: Instruction, context: VMContext): Either[Fault, Step] = instruction match {
    case _: (Instruction.Branch | Instruction.BranchTable | Instruction.ReturnStackPush | Instruction.ReturnStackPop |
          Instruction.ReturnStackSave |
          Instruction.Call) | Instruction.NoOp | Instruction.Spin | Instruction.Return | Instruction.Exit =>
      executeControl(instruction, context)
    case Instruction.Trap | Instruction.CallBuiltin(_, _, _) | Instruction.Convergence(_, _) | Instruction.Yield |
        Instruction.Fence =>
      executeControlMachine(instruction, context)
    case Instruction.WarpReduce(operation = operation) =>
      Left(Fault.Backend(s"unsupported warp reduction operation: $operation"))
    case Instruction.InvalidateConditionFlag(flag) =>
      context.active.foreachLane(lane => context.effects.stage(VMWrite.ConditionFlag(lane, flag, None)))
      Advanced
    case Instruction.InvalidateAddThreeCarry =>
      context.active.foreachLane(lane => context.effects.stage(VMWrite.AddThreeCarry(lane, None)))
      Advanced
    case Instruction.Tensor(_: (Matrix.Operation.StoreMatrix | Matrix.Operation.Load | Matrix.Operation.Store)) =>
      executeTensorMachine(instruction, context)
    case Instruction.Tensor(operation: (Matrix.Operation.LoadMatrix | Matrix.Operation.Transpose |
          Matrix.Operation.Multiply | Matrix.Operation.Widen | Matrix.Operation.WarpgroupMultiply)) =>
      VMTensor.execute(operation, context)
    case _: (Instruction.MBarrierLoad | Instruction.MBarrierInit | Instruction.MBarrierInvalidate |
          Instruction.MBarrierArrive | Instruction.MBarrierTest | Instruction.MBarrierTransaction |
          Instruction.MBarrierPending | Instruction.WarpBarrier | Instruction.ClusterBarrier |
          Instruction.GridBarrier) =>
      executeBarrierMachine(instruction, context)
    case _: (Instruction.BarrierSync | Instruction.BarrierArrive | Instruction.BarrierReduce) =>
      executeWorkgroupBarrier(instruction, context)
    case _: (Instruction.SharedLockLoad | Instruction.SharedStoreUnlock) => executeLock(instruction, context)
    case _: (Instruction.ClusterMap | Instruction.ClusterRankOf | Instruction.ClusterTryCancel) =>
      executeClusterMachine(instruction, context)
    case Instruction.Texture(operation) => MachineSemantics.texture(VMMachineOps(context))(operation)
    case _: (Instruction.AsyncCopy | Instruction.AsyncBulkCopy | Instruction.AsyncBulkStore |
          Instruction.AsyncBulkFill | Instruction.AsyncBulkReduce | Instruction.AsyncSharedStore |
          Instruction.AsyncSharedReduce | Instruction.TensorMapCopy | Instruction.AsyncCommit |
          Instruction.AsyncWait) =>
      executeAsyncMachine(instruction, context)
    case _: (Instruction.AsyncTensor | Instruction.TensorMapReplace) => executeTensorMap(instruction, context)
    case _: (Instruction.StackAllocate | Instruction.StackSave | Instruction.StackRestore) =>
      executeStack(instruction, context)
    case _: (Instruction.TensorMemoryAllocate | Instruction.TensorMemoryDeallocate) |
        Instruction.TensorMemoryRelinquish =>
      executeTensorMemoryState(instruction, context)
    case _: (Instruction.TensorMemoryLoad | Instruction.TensorMemoryStore) =>
      executeTensorMemoryMove(instruction, context)
    case _: (Instruction.TensorMemoryCopy | Instruction.TensorMemoryShift | Instruction.TensorMemoryCommit) =>
      executeTensorMemoryCopy(instruction, context)
    case _: (Instruction.TensorMemoryClaim | Instruction.TensorMemoryRelease) =>
      executeTensorMemoryClaim(instruction, context)
    case other => Left(Fault.IllegalInstruction(s"unhandled ${context.kernel.isaName} instruction $other"))
  }

  private def executeControl(
      instruction: Instruction,
      context: VMContext
  ): Either[Fault, Step] =
    (instruction: @unchecked) match {
      case Instruction.Branch(target)              => VMMachineOps(context).jump(target)
      case Instruction.BranchTable(index, targets) =>
        VMMachineOps(context).branchTable(index, targets)
      case Instruction.ReturnStackPush(address) =>
        MachineSemantics.returnStackPush(Execute, VMMachineOps(context))(address)
      case Instruction.ReturnStackSave(source) =>
        context.active.foreachLane { lane =>
          context.lane(lane).returnStack.push(context.lane(lane).register(source))
        }
        Advanced
      case Instruction.ReturnStackPop(destination) =>
        advance(LaneFaults.everyLane(context) { lane =>
          val stack = context.lane(lane).returnStack
          Either.cond(
            stack.nonEmpty,
            context.effects.stageRegister(lane, destination, stack.pop()),
            Fault.Backend("return stack is empty")
          )
        })
      case Instruction.Call(function, returnParameters, parameters) =>
        VMMachineOps(context).call(function, returnParameters, parameters)
      case Instruction.NoOp | Instruction.Spin => Advanced
      case Instruction.Return                  => VMMachineOps(context).returnControl
      case Instruction.Exit                    => VMMachineOps(context).exit
    }

  private def executeControlMachine(instruction: Instruction, context: VMContext): Either[Fault, Step] = {
    val machine = VMMachineOps(context)
    (instruction: @unchecked) match {
      case Instruction.CallBuiltin(builtin, returnParameters, parameters) =>
        machine.callBuiltin(builtin, returnParameters, parameters)(machine.advance)
      case Instruction.Convergence(token, action) => MachineSemantics.convergence(machine)(token, action)
      case Instruction.Yield                      => machine.yieldLanes(machine.advance)
      case Instruction.Trap                       => machine.trap
      case Instruction.Fence                      => machine.fenceHost
    }
  }

  private def executeAsyncMachine(instruction: Instruction, context: VMContext): Either[Fault, Step] = {
    val machine = VMMachineOps(context)
    (instruction: @unchecked) match {
      case Instruction.AsyncCopy(destination, source, size, sourceSize) =>
        MachineSemantics.asyncCopy(Execute, machine)(destination, source, size, sourceSize)
      case copy: Instruction.AsyncBulkCopy    => MachineSemantics.bulkCopy(Execute, machine)(copy)
      case Instruction.AsyncCommit(bulk)      => machine.asyncCommit(bulk)(machine.advance)
      case Instruction.AsyncWait(count, bulk) => machine.asyncWait(count, bulk)(machine.advance)
      case Instruction.AsyncBulkStore(destination, source, size, byteMask) =>
        MachineSemantics.bulkStore(Execute, machine)(destination, source, size, byteMask)
      case Instruction.AsyncBulkFill(address, size) => MachineSemantics.bulkFill(Execute, machine)(address, size)
      case copy: Instruction.AsyncBulkReduce        => MachineSemantics.bulkReduce(Execute, machine)(copy)
      case Instruction.AsyncSharedStore(address, sources, width, barrier) =>
        MachineSemantics.sharedStore(Execute, machine)(address, sources, width, barrier)
      case Instruction.AsyncSharedReduce(address, source, width, operation, barrier) =>
        MachineSemantics.sharedReduce(Execute, machine)(address, source, width, operation, barrier)
      case Instruction.TensorMapCopy(destination, source) =>
        MachineSemantics.tensorMapCopy(Execute, machine)(destination, source)
    }
  }

  private def executeTensorMap(instruction: Instruction, context: VMContext): Either[Fault, Step] = {
    val machine = VMMachineOps(context)
    (instruction: @unchecked) match {
      case copy: Instruction.AsyncTensor => MachineSemantics.asyncTensor(Execute, machine)(copy)
      case Instruction.TensorMapReplace(address, field, index, value) =>
        MachineSemantics.tensorMapReplace(Execute, machine)(address, field, index, value)
    }
  }

  private def executeTensorMemoryState(instruction: Instruction, context: VMContext): Either[Fault, Step] = {
    val machine = VMMachineOps(context)
    (instruction: @unchecked) match {
      case Instruction.TensorMemoryAllocate(destination, columns) =>
        MachineSemantics.tensorMemoryAllocate(Execute, machine)(destination, columns)
      case Instruction.TensorMemoryDeallocate(address, columns) =>
        MachineSemantics.tensorMemoryDeallocate(Execute, machine)(address, columns)
      case Instruction.TensorMemoryRelinquish => MachineSemantics.tensorMemoryRelinquish(machine)
    }
  }

  private def executeTensorMemoryClaim(instruction: Instruction, context: VMContext): Either[Fault, Step] = {
    val machine = VMMachineOps(context)
    (instruction: @unchecked) match {
      case Instruction.TensorMemoryClaim(destination, claimed, granules) =>
        MachineSemantics.tensorMemoryClaim(Execute, machine)(destination, claimed, granules)
      case Instruction.TensorMemoryRelease(mask) => MachineSemantics.tensorMemoryRelease(machine)(mask)
    }
  }

  private def executeTensorMemoryMove(instruction: Instruction, context: VMContext): Either[Fault, Step] = {
    val machine = VMMachineOps(context)
    (instruction: @unchecked) match {
      case Instruction.TensorMemoryLoad(movement, destinations, address, reduction) =>
        MachineSemantics.tensorMemoryLoad(Execute, machine)(movement, destinations, address, reduction)
      case Instruction.TensorMemoryStore(movement, sources, address) =>
        MachineSemantics.tensorMemoryStore(Execute, machine)(movement, sources, address)
    }
  }

  private def executeTensorMemoryCopy(instruction: Instruction, context: VMContext): Either[Fault, Step] = {
    val machine = VMMachineOps(context)
    (instruction: @unchecked) match {
      case Instruction.TensorMemoryCopy(copy, address, descriptor) =>
        MachineSemantics.tensorMemoryCopy(Execute, machine)(copy, address, descriptor)
      case Instruction.TensorMemoryShift(address, pair) =>
        MachineSemantics.tensorMemoryShift(Execute, machine)(address, pair)
      case Instruction.TensorMemoryCommit(barrier, mask) =>
        MachineSemantics.tensorMemoryCommit(Execute, machine)(barrier, mask)
    }
  }

  private def executeBarrierMachine(instruction: Instruction, context: VMContext): Either[Fault, Step] = {
    val machine = VMMachineOps(context)
    (instruction: @unchecked) match {
      case Instruction.MBarrierLoad(address)        => MachineSemantics.mbarrierLoad(machine)(address)
      case Instruction.MBarrierInit(address, count) => MachineSemantics.mbarrierInit(machine)(address, count)
      case Instruction.MBarrierInvalidate(address)  => MachineSemantics.mbarrierInvalidate(machine)(address)
      case Instruction.MBarrierArrive(destination, address, count, bytes, drop, complete) =>
        MachineSemantics.mbarrierArrive(machine)(destination, address, count, bytes, drop, complete)
      case Instruction.MBarrierTransaction(address, bytes, complete) =>
        MachineSemantics.mbarrierTransaction(machine)(address, bytes, complete)
      case Instruction.MBarrierTest(destination, address, phase, parity, blocking, timeout) =>
        MachineSemantics.mbarrierTest(machine)(destination, address, phase, blocking, parity, timeout)
      case Instruction.MBarrierPending(destination, token) =>
        MachineSemantics.mbarrierPending(Execute, machine)(destination, token)
      case Instruction.WarpBarrier(memberMask, exclusive, _) =>
        if (exclusive) machine.warpPartition(memberMask) else machine.warpSync(memberMask)
      case Instruction.ClusterBarrier(arrive)     => machine.clusterBarrier(arrive)
      case Instruction.GridBarrier(flags, handle) =>
        if (handle.exists(value => absent(context, value))) machine.advance else machine.gridBarrier(flags)
    }
  }

  /** Whether no active lane holds a non-zero `value`. */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def absent(context: VMContext, value: Value): Boolean = {
    var empty = true
    context.active.foreachLane(lane => if (context.read(lane, value) != 0L) empty = false)
    empty
  }

  private def executeWorkgroupBarrier(instruction: Instruction, context: VMContext): Either[Fault, Step] = {
    val machine = VMMachineOps(context)
    (instruction: @unchecked) match {
      case Instruction.BarrierSync(id, count)   => MachineSemantics.barrierSync(Execute, machine)(id, count)
      case Instruction.BarrierArrive(id, count) => MachineSemantics.barrierArrive(Execute, machine)(id, count)
      case Instruction.BarrierReduce(result, id, predicate, count, negated) =>
        MachineSemantics.barrierReduce(Execute, machine)(result, id, predicate, count, negated)
    }
  }

  private def executeLock(instruction: Instruction, context: VMContext): Either[Fault, Step] = {
    val machine = VMMachineOps(context)
    (instruction: @unchecked) match {
      case Instruction.SharedLockLoad(destination, result, address, width) =>
        MachineSemantics.sharedLockLoad(Execute, machine)(destination, result, address, width)
      case Instruction.SharedStoreUnlock(destination, address, source, width) =>
        MachineSemantics.sharedStoreUnlock(Execute, machine)(destination, address, source, width)
    }
  }

  private def executeTensorMachine(instruction: Instruction, context: VMContext): Either[Fault, Step] = {
    val machine = VMMachineOps(context)
    (instruction: @unchecked) match {
      case Instruction.Tensor(Matrix.Operation.StoreMatrix(tile, sources, address, space)) =>
        MachineSemantics.storeMatrix(Execute, machine)(tile, sources, address, space)
      case Instruction.Tensor(Matrix.Operation.Load(fragment, destinations, address, stride, columnMajor, space)) =>
        MachineSemantics.loadFragment(Execute, machine)(fragment, destinations, address, stride, columnMajor, space)
      case Instruction.Tensor(Matrix.Operation.Store(fragment, sources, address, stride, columnMajor, space)) =>
        MachineSemantics.storeFragment(Execute, machine)(fragment, sources, address, stride, columnMajor, space)
    }
  }

  private def executeClusterMachine(instruction: Instruction, context: VMContext): Either[Fault, Step] = {
    val machine = VMMachineOps(context)
    (instruction: @unchecked) match {
      case Instruction.ClusterMap(destination, address, rank) =>
        MachineSemantics.clusterMap(Execute, machine)(destination, address, rank)
      case Instruction.ClusterRankOf(destination, address) =>
        MachineSemantics.clusterRank(Execute, machine)(destination, address)
      case Instruction.ClusterTryCancel(response, barrier, multicast) =>
        MachineSemantics.clusterTryCancel(Execute, machine)(response, barrier, multicast)
    }
  }

  private def executeStack(instruction: Instruction, context: VMContext): Either[Fault, Step] = {
    val machine = VMMachineOps(context)
    (instruction: @unchecked) match {
      case Instruction.StackAllocate(destination, size, alignment) =>
        MachineSemantics.stackAllocate(Execute, machine)(destination, size, alignment)
      case Instruction.StackSave(destination) => MachineSemantics.stackSave(machine)(destination)
      case Instruction.StackRestore(source)   => MachineSemantics.stackRestore(machine)(source)
    }
  }
}
