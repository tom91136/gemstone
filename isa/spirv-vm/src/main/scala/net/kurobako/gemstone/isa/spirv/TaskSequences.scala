package net.kurobako.gemstone.isa.spirv

import java.util.concurrent.locks.ReentrantLock
import net.kurobako.gemstone.concurrent.*
import scala.collection.mutable

private[isa] trait TaskSequences {
  def create[T](function: Any, pipelined: Any, stallEnableClusters: Any, getCapacity: Any, asyncCapacity: Any): T
  def async(sequence: Any, arguments: Any*): Unit
  def get[T](sequence: Any): T
  def release(sequence: Any): Unit
}

@SuppressWarnings(Array("scalafix:DisableSyntax.var"))
private[isa] final class TaskThread(val function: Int, val arguments: Array[VMValue]) {
  var running: Boolean = false
}

private[isa] final class TaskSequence(val function: Int, val asyncCapacity: Long, val getCapacity: Long) {
  val threads: mutable.ArrayBuffer[TaskThread] = mutable.ArrayBuffer.empty
  val results: mutable.ArrayBuffer[VMValue]    = mutable.ArrayBuffer.empty
}

@SuppressWarnings(Array("scalafix:DisableSyntax.var"))
private[isa] final class TaskSequenceState {
  private val lock      = ReentrantLock()
  private val sequences = mutable.LongMap.empty[TaskSequence]
  private var next      = 1L

  def create(function: Int, asyncCapacity: Long, getCapacity: Long): Long = lock.withLock {
    val handle = next
    next += 1
    sequences.update(handle, TaskSequence(function, asyncCapacity, getCapacity))
    handle
  }

  def get(handle: Long): Option[TaskSequence] = lock.withLock(sequences.get(handle))

  def release(handle: Long): Unit = lock.withLock { val _ = sequences.remove(handle) }
}

@SuppressWarnings(Array("scalafix:DisableSyntax.var"))
private[isa] final class TaskCapture {
  var value: Option[VMValue] = None
}
