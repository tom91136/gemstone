package net.kurobako.gemstone.server

import java.io.OutputStream
import java.nio.ByteBuffer
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.locks.ReentrantLock
import net.kurobako.gemstone.*
import net.kurobako.gemstone.concurrent.*
import net.kurobako.gemstone.rpc.*
import scala.util.control.NonFatal

/** Tells a client blocked on a long request that the server is alive. Responses and heartbeats share one lock and a
  * heartbeat is only written between `begin` and `respond`, so the client sees them in order, ahead of the response.
  */
class Heartbeat(raw: OutputStream) extends AutoCloseable {
  private val lock         = ReentrantLock()
  private val stateChanged = lock.newCondition()
  private val closed       = AtomicBoolean(false)
  private val frame        = ByteBuffer.allocate(Integer.BYTES).putInt(ExecutionRPC.HeartbeatMagic).array()
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private var executing = false
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private var lastWrite = 0L
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private var thread = Option.empty[Thread]

  private val interval = TimeUnit.MILLISECONDS.toNanos(ExecutionRPC.HeartbeatMillis.raw.toLong)

  def begin(): Unit = lock.withLock {
    executing = true
    lastWrite = platform.monotonicNanos
    if (thread.isEmpty && !closed.get()) {
      val started = Thread(() => run(), "gemstone-rpc-heartbeat")
      started.setDaemon(true)
      started.start()
      thread = Some(started)
    } else stateChanged.signalAll()
  }

  def respond(write: => Unit): Unit = lock.withLock {
    executing = false
    write
  }

  private def run(): Unit =
    try
      lock.withLock {
        while (!closed.get())
          if (!executing) stateChanged.await()
          else {
            val remaining = interval - (platform.monotonicNanos - lastWrite)
            if (remaining > 0L) {
              val _ = stateChanged.awaitNanos(remaining)
            } else {
              raw.write(frame)
              raw.flush()
              lastWrite = platform.monotonicNanos
            }
          }
      }
    catch { case NonFatal(_) | _: InterruptedException => () }

  override def close(): Unit = if (closed.compareAndSet(false, true)) {
    val running = lock.withLock {
      stateChanged.signalAll()
      thread
    }
    running.foreach(_.join(1000L))
  }
}
