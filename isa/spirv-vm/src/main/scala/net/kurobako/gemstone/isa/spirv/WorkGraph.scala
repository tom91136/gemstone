package net.kurobako.gemstone.isa.spirv

import java.util.concurrent.locks.ReentrantLock
import net.kurobako.gemstone.concurrent.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.vm.*
import scala.collection.mutable

private object WorkGraph {

  val Capacity: Int = 1 << 20

  case class PayloadArrayType(
      element: Int,
      nodeName: Option[Int] = None,
      node: Option[NonEmpty[String]] = None,
      maxPayloads: Long = 0L,
      baseIndex: Long = 0L,
      arraySize: Option[Long] = None,
      sparse: Boolean = false,
      sharesLimitsWith: Option[Int] = None
  )

  case class Node(
      name: NonEmpty[String],
      function: Int,
      shaderIndex: Long = -1L,
      apiEntry: Boolean = true,
      coalescing: Boolean = false,
      maxRecursion: Long = 0L,
      staticWorkgroups: Option[(Long, Long, Long)] = None,
      maxWorkgroups: Option[(Long, Long, Long)] = None,
      sharesInputWith: Option[Int] = None
  )

  case class Module(
      nodes: Map[NonEmpty[String], Node] = Map.empty,
      byIndex: Map[Long, NonEmpty[String]] = Map.empty,
      payloadTypes: Map[Int, PayloadArrayType] = Map.empty,
      strings: Map[Int, String] = Map.empty,
      dispatchIndirect: Map[Int, Int] = Map.empty,
      trackFinishWriting: Set[Int] = Set.empty
  ) {
    def isEmpty: Boolean = nodes.isEmpty
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  final class ArrayInfo(val length: Int, val elementBytes: Int, val node: Option[NonEmpty[String]]) {
    private val writers      = mutable.HashSet.empty[(Int, Int, Int)]
    var expectedWriters: Int = 0

    private[WorkGraph] def finished(group: (Int, Int, Int)): Boolean = {
      val _ = writers.add(group)
      writers.size >= expectedWriters
    }
  }

  case class Dispatch(node: NonEmpty[String], payloads: Array[Byte], count: Int, depth: Long)

  private case class Running(node: Node, depth: Long)

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  class Runtime(val base: Int) {
    private val lock                     = ReentrantLock()
    private val arrays                   = mutable.LongMap.empty[ArrayInfo]
    private val queue                    = mutable.ArrayDeque.empty[Dispatch]
    private var top                      = 0
    private var running: Option[Running] = None

    def allocate(bytes: Int, alignment: Int, info: ArrayInfo): Either[Fault, Int] = lock.withLock {
      val start = aligned(top, alignment)
      if (bytes < 0 || start.toLong + bytes > Capacity.toLong)
        Left(Fault.InvalidRequest(
          s"SPIR-V node payload storage of ${start.toLong + bytes} bytes exceeds $Capacity"
        ))
      else {
        top = start + bytes
        arrays.update(start.toLong, info)
        Right(start)
      }
    }

    def info(offset: Long): Option[ArrayInfo] = lock.withLock(arrays.get(offset))

    def finishWriting(info: ArrayInfo, group: (Int, Int, Int)): Boolean = lock.withLock(info.finished(group))

    def enqueue(
        node: NonEmpty[String],
        payloads: Array[Byte],
        count: Int,
        elementBytes: Int,
        coalescing: Boolean,
        maxRecursion: Long
    ): Either[Fault, Unit] = lock.withLock {
      val depth = running match {
        case Some(at) if at.node.name == node => at.depth + 1L
        case _                                => 0L
      }
      if (depth > maxRecursion)
        Left(Fault.InvalidRequest(
          s"node '$node' enqueued itself $depth times, past MaxNodeRecursionAMDX $maxRecursion"
        ))
      else if (coalescing) {
        queue.append(Dispatch(node, payloads, count, depth))
        Right(())
      } else {
        var index = 0
        while (index < count) {
          queue.append(Dispatch(
            node,
            java.util.Arrays.copyOfRange(payloads, index * elementBytes, (index + 1) * elementBytes),
            1,
            depth
          ))
          index += 1
        }
        Right(())
      }
    }

    def next(): Option[Dispatch] = lock.withLock(if (queue.isEmpty) None else Some(queue.removeHead()))

    def begin(node: Node, depth: Long): Unit = lock.withLock { running = Some(Running(node, depth)) }

    def end(): Unit = lock.withLock { running = None }

    def remainingRecursion: Long =
      lock.withLock(running.fold(0L)(at => math.max(0L, at.node.maxRecursion - at.depth)))

    def shaderIndex: Long = lock.withLock(running.fold(-1L)(_.node.shaderIndex))

    def coalescing: Boolean = lock.withLock(running.exists(_.node.coalescing))
  }

  private def aligned(offset: Int, alignment: Int): Int =
    math.max(1, alignment) match {
      case unit => ((offset + unit - 1) / unit) * unit
    }
}
