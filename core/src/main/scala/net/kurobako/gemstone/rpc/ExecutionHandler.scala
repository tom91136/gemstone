package net.kurobako.gemstone.rpc

import net.kurobako.gemstone.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.graphics.ShaderMetadata.*
import net.kurobako.gemstone.rpc.ExecutionRPC.*
import net.kurobako.gemstone.vm.*
import scala.util.control.NonFatal

/** Maps decoded RPC operations onto an execution session and encodes their replies. */
object ExecutionHandler {
  def apply(operation: Operation[?], session: ExecutionSession): Either[ExecutionFailure, msgpack.Encoded] =
    try dispatch(operation, session)
    catch { case NonFatal(error) => Left(ExecutionFailure.Failed(throwables.detail(error))) }

  private def dispatch(
      operation: Operation[?],
      session: ExecutionSession
  ): Either[ExecutionFailure, msgpack.Encoded] = operation match {
    case Operation.EnableHostMemory => encode(Operation.EnableHostMemory, session.enableHostMemory())
    case request @ Operation.PollHostMemory(completion)           => encode(request, session.pollHostMemory(completion))
    case request @ Operation.SupplyHostMemory(completion, ranges) =>
      encode(request, session.supplyHostMemory(completion, ranges))
    case Operation.Ping                               => encode(Operation.Ping, Right(()))
    case request @ Operation.RegisterAllocation(size) =>
      encode(request, session.registerAllocation(size))
    case request @ Operation.RegisterAllocationAddress(allocation, nativeBase, hostBacked, devices) =>
      encode(request, session.registerAllocationAddress(allocation, nativeBase, hostBacked, devices))
    case request @ Operation.SetAllocationDevices(allocation, devices) =>
      encode(request, session.setAllocationDevices(allocation, devices))
    case request @ Operation.SupplyHostSync(completion, ticket, observed) =>
      encode(request, session.supplyHostSync(completion, ticket, observed))
    case request @ Operation.ReleaseAllocation(allocation) =>
      encode(request, session.releaseAllocation(allocation))
    case request @ Operation.ExportAllocation(allocation) =>
      encode(request, session.exportAllocation(allocation))
    case request @ Operation.ImportAllocation(handle) =>
      encode(request, session.importAllocation(handle))
    case request @ Operation.CloseImportedAllocation(allocation) =>
      encode(request, session.closeImportedAllocation(allocation))
    case request @ Operation.WriteAllocation(allocation, offset, bytes) =>
      encode(request, session.write(allocation, offset, bytes))
    case request @ Operation.ReadAllocation(allocation, offset, size) =>
      encode(request, session.read(AllocationRange(allocation, offset, size)))
    case request @ Operation.WriteAllocationRectangle(
          allocation,
          offset,
          rowBytes,
          rowCount,
          sliceCount,
          rowPitch,
          slicePitch,
          bytes
        ) =>
      encode(
        request,
        session.writeRectangle(
          allocation,
          ExecutionSession.Rectangle(offset, rowBytes, rowCount, sliceCount, rowPitch, slicePitch),
          bytes
        )
      )
    case request @ Operation.ReadAllocationRectangle(
          allocation,
          offset,
          rowBytes,
          rowCount,
          sliceCount,
          rowPitch,
          slicePitch
        ) =>
      encode(
        request,
        session.readRectangle(
          allocation,
          ExecutionSession.Rectangle(offset, rowBytes, rowCount, sliceCount, rowPitch, slicePitch)
        )
      )
    case request @ Operation.LoadProgram(encoding, image, source) =>
      encode(request, session.load(encoding, image, source))
    case request @ Operation.DescribeSpecialization(image) =>
      encode(request, session.describeSpecialization(image))
    case request @ Operation.SpecializeImage(image, constants) =>
      encode(request, session.specializeImage(image, constants))
    case request @ Operation.LinkImages(images) =>
      encode(request, session.linkImages(images))
    case request @ Operation.PrepareShader(image, entry, stage, constants, device) =>
      encode(request, session.prepareShader(ShaderStage(image, entry, stage, constants, device)))
    case request @ Operation.ConfigureVulkanDevice(device) =>
      encode(request, session.configureVulkanDevice(device))
    case request @ Operation.SubmitGraphics(submission, device) =>
      encode(request, session.submitGraphics(submission, device))
    case request @ Operation.ReadGraphicsStatistics(completion) =>
      encode(request, session.readGraphicsStatistics(completion))
    case request @ Operation.UnloadProgram(program) =>
      encode(request, session.unload(program))
    case request @ Operation.DescribeProgram(program) =>
      encode(request, session.symbols(program))
    case request @ Operation.DescribeKernel(program, name) =>
      encode(request, session.kernel(program, name))
    case request @ Operation.DescribeImage(encoding, image, name) =>
      encode(request, session.describeImage(encoding, image, name))
    case request @ Operation.DescribeGlobal(program, name) =>
      encode(request, session.global(program, name))
    case request @ Operation.BindProgramGlobal(program, name, allocation, offset) =>
      encode(request, session.bindGlobal(program, name, allocation, offset))
    case request @ Operation.WriteProgramGlobal(program, name, offset, bytes) =>
      encode(request, session.writeGlobal(program, name, offset, bytes))
    case request @ Operation.BuildKernel(program, kernelName) =>
      encode(request, session.build(program, kernelName))
    case request @ Operation.Launch(
          program,
          kernelName,
          groupSize,
          groupCount,
          globalSize,
          workDim,
          globalOffset,
          privateSegmentBytes,
          groupSegmentBytes,
          arguments,
          pointerRelocations,
          discoverArgumentRelocations,
          descriptorBindings,
          argumentBuffer,
          clusterSize,
          cooperative,
          deviceHeap,
          device
        ) =>
      val created = KernelTask.validated(
        kernelName = kernelName,
        groupSize = groupSize,
        groupCount = groupCount,
        arguments = arguments,
        globalSize = Some(globalSize),
        privateSegmentBytes = privateSegmentBytes,
        groupSegmentBytes = groupSegmentBytes,
        pointerRelocations = pointerRelocations,
        workDim = workDim,
        globalOffset = globalOffset,
        discoverArgumentRelocations = discoverArgumentRelocations,
        argumentBuffer = argumentBuffer,
        cluster = clusterSize,
        cooperative = cooperative,
        deviceHeap = deviceHeap
      ).left.map(ExecutionFailure.InvalidRequest(_))
      val result = created match {
        case Left(error) => Left(error)
        case Right(task) => session.launch(program, task, descriptorBindings, device)
      }
      encode(request, result)
    case request @ Operation.QueryCompletion(completion) =>
      encode(request, session.completion(completion))
    case request @ Operation.CompletionDirtyRanges(completion, offset) =>
      encode(
        request,
        session.completionDirtyRanges(id = completion, offset = offset, limit = ExecutionRPC.PageElements)
      )
    case request @ Operation.CompletionPointerRelocations(completion, offset) =>
      encode(
        request,
        session.completionPointerRelocations(id = completion, offset = offset, limit = ExecutionRPC.PageElements)
      )
    case request @ Operation.CompletionPrints(completion) =>
      encode(request, session.completionPrints(completion).map(PrintText(_)))
    case request @ Operation.CompletionErrorPrints(completion) =>
      encode(request, session.completionPrints(completion, Event.PrintStream.Stderr).map(PrintText(_)))
    case request @ Operation.ReleaseCompletion(completion) =>
      encode(request, session.releaseCompletion(completion))
  }

  private def encode[A](
      operation: Operation[A],
      result: Either[ExecutionFailure, A]
  ): Either[ExecutionFailure, msgpack.Encoded] =
    result.flatMap(value =>
      operation.replyCodec.encoded(value, ExecutionRPC.Limits)
        .left.map(message => ExecutionFailure.Failed(s"${operation.productPrefix} reply: $message"))
    )

}
