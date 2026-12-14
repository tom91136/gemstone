package net.kurobako.gemstone.rpc

import net.kurobako.gemstone.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.graphics.GraphicsProtocol.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.rpc.ExecutionRPC.*
import net.kurobako.gemstone.vm.*

/** Launch checks against the session allocations, which only the session can resolve. */
private object TaskValidation {
  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  def validate(
      task: KernelTask,
      allocations: AllocationAddressIndex,
      descriptorBindings: Vec[DescriptorBinding]
  ): Either[ExecutionFailure, Unit] = {
    def absent(id: AllocationId): Boolean = allocations.entry(id) == null
    def size(id: AllocationId): Long      = allocations.entry(id).size.toLong
    task.arguments.collectFirst {
      case KernelTask.Argument.Memory(region, _, _) if absent(region) =>
        ExecutionFailure.NotFound(s"kernel argument refers to unregistered allocation $region")
      case KernelTask.Argument.Memory(region, offset, _) if offset > size(region) =>
        ExecutionFailure.InvalidRequest(s"kernel argument offset $offset is outside allocation $region")
      case KernelTask.Argument.Memory(region, offset, Some(range)) if range > size(region) - offset =>
        ExecutionFailure.InvalidRequest("kernel argument range exceeds its allocation")
    }.orElse {
      val bound = descriptorBindings.map(_.argument.raw).toSet
      task.arguments.view.zipWithIndex.collectFirst {
        case (KernelTask.Argument.Descriptor, index) if !bound(index) =>
          ExecutionFailure.InvalidRequest(s"kernel argument $index has no descriptor binding")
      }
    }.orElse(task.argumentBuffer.collect {
      case buffer if absent(buffer.region) =>
        ExecutionFailure.NotFound(s"argument buffer refers to unregistered allocation ${buffer.region}")
      case buffer if buffer.offset >= size(buffer.region) =>
        ExecutionFailure.InvalidRequest("argument buffer offset is outside its allocation")
    }).orElse(task.deviceHeap.collect {
      case heap if absent(heap.region) =>
        ExecutionFailure.NotFound(s"device heap refers to unregistered allocation ${heap.region}")
      case heap if heap.offset > size(heap.region) || heap.size > size(heap.region) - heap.offset =>
        ExecutionFailure.InvalidRequest("device heap exceeds its allocation")
    }).toLeft(())
  }

  def referenced(task: KernelTask): Set[AllocationId] =
    task.arguments.collect { case KernelTask.Argument.Memory(region, _, _) => region }.toSet ++
      task.argumentBuffer.map(_.region) ++
      task.deviceHeap.map(_.region)
}
