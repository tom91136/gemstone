package net.kurobako.gemstone.isa.spirv

import Op.*
import VMInvocation.*
import VMMemory.*
import VMProgram.*
import net.kurobako.gemstone.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.vm.*

private object WorkGraphOps {
  import Operand.*

  def execute(execution: InvocationState, instruction: Instruction): Flow[Unit] = {
    val values  = execution.values
    val memory  = execution.memory
    val program = values.program
    instruction match {
      case Instruction.AllocateNodePayloadsAMDX(
            resultType = t,
            dest = d,
            visibility = visibility,
            payloadCount = payloadCount,
            nodeIndex = nodeIndex
          ) =>
        advancing(execution) {
          for {
            scope   <- scalar(values, id(visibility))
            count   <- scalar(values, id(payloadCount))
            index   <- scalar(values, id(nodeIndex))
            located <- payloadArrayType(program, id(t))
            (element, declared) = located
            _ <- Either.cond(
              scope == Scope.Invocation || scope == Scope.Workgroup,
              (),
              Fault.InvalidRequest(
                s"OpAllocateNodePayloadsAMDX visibility scope $scope is not Invocation or Workgroup"
              )
            )
            _ <- Either.cond(
              declared.arraySize.forall(_ >= declared.baseIndex + index),
              (),
              Fault.InvalidRequest(
                s"OpAllocateNodePayloadsAMDX node index $index is outside PayloadNodeArraySizeAMDX ${declared.arraySize}"
              )
            )
            bounded <- boundedCount(memory, declared, count)
            sized   <- payloadLayout(program, element, bounded)
            (elementBytes, totalBytes, alignment) = sized
            info                                  = WorkGraph.ArrayInfo(bounded, elementBytes, declared.node)
            offset <- memory.payloads.allocate(totalBytes, alignment, info)
          } yield {
            val start = apertureAddress(GlobalAperture, memory.payloads.base + offset)
            values.update(
              id(d),
              VMValue.Address(
                id(t),
                Pointer(start, declared.element, StorageClass.NodePayloadAMDX, Some(start -> (start + totalBytes)))
              )
            )
          }
        }
      case Instruction.EnqueueNodePayloadsAMDX(payload) =>
        advancing(execution) {
          for {
            pointer <- address(values, id(payload))
            offset  <- payloadOffset(memory, pointer)
            info    <- memory.payloads.info(offset).toRight(Fault.InvalidRequest(
              s"OpEnqueueNodePayloadsAMDX payload array at 0x${java.lang.Long.toHexString(pointer.address)} was not allocated"
            ))
            node   <- info.node.toRight(Fault.InvalidRequest("OpEnqueueNodePayloadsAMDX payload array names no node"))
            target <- program.workGraph.nodes.get(node).toRight(Fault.InvalidRequest(
              s"OpEnqueueNodePayloadsAMDX names node '$node', which the module does not declare"
            ))
            size <- (info.length * info.elementBytes).refine[Int >= 0].left.map(_ =>
              Fault.InvalidRequest(s"SPIR-V payload array of ${info.length} elements is too large")
            )
            bytes <- memory.read(pointer, size)
            _     <- memory.payloads.enqueue(
              node,
              bytes,
              info.length,
              info.elementBytes,
              target.coalescing,
              target.maxRecursion
            )
          } yield ()
        }
      case Instruction.NodePayloadArrayLengthAMDX(resultType = t, dest = d, payloadArray = array) =>
        advancing(execution) {
          for {
            pointer <- address(values, id(array))
            offset  <- payloadOffset(memory, pointer)
            info    <- memory.payloads.info(offset).toRight(Fault.InvalidRequest(
              s"OpNodePayloadArrayLengthAMDX payload array at 0x${java.lang.Long.toHexString(pointer.address)} was not allocated"
            ))
          } yield values.updateScalar(id(d), id(t), info.length.toLong)
        }
      case Instruction.IsNodePayloadValidAMDX(
            resultType = t,
            dest = d,
            payloadType = payloadType,
            nodeIndex = nodeIndex
          ) =>
        advancing(execution) {
          for {
            index    <- scalar(values, id(nodeIndex))
            declared <- program.workGraph.payloadTypes.get(id(payloadType)).toRight(Fault.InvalidRequest(
              s"OpIsNodePayloadValidAMDX %${id(payloadType)} is not an OpTypeNodePayloadArrayAMDX declaration"
            ))
          } yield values.updateScalar(
            id(d),
            id(t),
            if (valid(program.workGraph, declared, index)) 1L else 0L
          )
        }
      case Instruction.FinishWritingNodePayloadAMDX(resultType = t, dest = d, payload = payload) =>
        advancing(execution) {
          for {
            pointer <- address(values, id(payload))
            offset  <- payloadOffset(memory, pointer)
            info    <- memory.payloads.info(offset).toRight(Fault.InvalidRequest(
              s"OpFinishWritingNodePayloadAMDX payload at 0x${java.lang.Long.toHexString(pointer.address)} was not allocated"
            ))
            _ <- Either.cond(
              info.expectedWriters > 0 && !memory.payloads.coalescing,
              (),
              Fault.InvalidRequest(
                "OpFinishWritingNodePayloadAMDX payload is not an enqueued input payload with a tracked structure"
              )
            )
          } yield {
            val group = execution.invocation.groupId
            values.updateScalar(
              id(d),
              id(t),
              if (memory.payloads.finishWriting(info, (group.x, group.y, group.z))) 1L else 0L
            )
          }
        }
      case _ => Left(Fault.Unsupported(s"${instruction.opcode} is not a work graph operation"))
    }
  }

  private def valid(graph: WorkGraph.Module, declared: WorkGraph.PayloadArrayType, index: Long): Boolean =
    index >= 0L && declared.arraySize.forall(index < _) && graph.byIndex.contains(declared.baseIndex + index)

  private def advancing(execution: InvocationState)(outcome: => Flow[Unit]): Flow[Unit] =
    outcome.map(_ => execution.pc += 1)

  private def payloadArrayType(
      program: VMProgram,
      pointerType: Int
  ): Either[Fault, (Int, WorkGraph.PayloadArrayType)] =
    program.runtimeType(pointerType) match {
      case Some(RuntimeType.Pointer(StorageClass.NodePayloadAMDX, arrayType)) =>
        program.runtimeType(arrayType) match {
          case Some(RuntimeType.Array(element, _)) =>
            program.workGraph.payloadTypes.get(arrayType) match {
              case Some(declared) => Right((element, declared))
              case None           =>
                Left(Fault.InvalidRequest(s"SPIR-V payload array type %$arrayType has no declaration"))
            }
          case _ => Left(Fault.InvalidRequest(s"SPIR-V pointer %$pointerType does not address a payload array"))
        }
      case _ => Left(Fault.InvalidRequest(s"SPIR-V pointer %$pointerType is not in the NodePayloadAMDX storage class"))
    }

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  private def boundedCount(
      memory: MemoryState,
      declared: WorkGraph.PayloadArrayType,
      count: Long
  ): Either[Fault, Int] =
    if (count < 0L || count > Int.MaxValue.toLong)
      Left(Fault.InvalidRequest(s"OpAllocateNodePayloadsAMDX payload count $count is invalid"))
    else if (count > declared.maxPayloads) {
      val message =
        s"OpAllocateNodePayloadsAMDX allocates $count payloads, past NodeMaxPayloadsAMDX ${declared.maxPayloads}"
      memory.strict match {
        case null =>
          memory.handler(Event.Print(
            "%s\n",
            Vec(Event.PrintArgument.Text(s"warning: $message")),
            Event.PrintStream.Stderr
          )).map(_ => declared.maxPayloads.toInt)
        case monitor =>
          monitor.nn.report(StrictMonitor.Finding(
            StrictMonitor.Kind.Undefined,
            memory.kernel,
            memory.group,
            memory.lane,
            None,
            memory.pc.toLong,
            message
          ))
          Right(declared.maxPayloads.toInt)
      }
    } else Right(count.toInt)

  private def payloadLayout(program: VMProgram, element: Int, count: Int): Either[Fault, (Int, Int, Int)] =
    for {
      size <- program.typeSize(element).refine[Int > 0].left.map(_ =>
        Fault.InvalidRequest(
          s"SPIR-V payload type %$element has no size"
        )
      )
      bytes <- (size.raw.toLong * count).refine[Long in 0L ~ 2147483647L].left.map(_ =>
        Fault.InvalidRequest(
          s"SPIR-V payload array of $count elements of ${size.raw} bytes is too large"
        )
      )
    } yield (size.raw, bytes.toIntExact, program.typeAlignment(element))

  private def payloadOffset(memory: MemoryState, pointer: Pointer): Either[Fault, Long] =
    if (aperture(pointer.address) != GlobalAperture)
      Left(Fault.InvalidRequest(
        s"SPIR-V payload pointer 0x${java.lang.Long.toHexString(pointer.address)} is not in payload storage"
      ))
    else {
      val offset = offsetOf(pointer.address).raw - memory.payloads.base
      if (offset < 0L) Left(Fault.InvalidRequest("SPIR-V payload pointer lies below the payload storage"))
      else Right(offset)
    }
}
