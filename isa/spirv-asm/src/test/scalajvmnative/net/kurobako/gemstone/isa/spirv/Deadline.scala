package net.kurobako.gemstone.isa.spirv

import java.util.concurrent.ExecutionException
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import munit.Assertions.fail
import munit.Location

object Deadline {
  def completesWithin[A](millis: Long)(body: => A)(using Location): A = {
    val task   = new FutureTask[A](() => body)
    val thread = new Thread(task)
    thread.setDaemon(true)
    thread.start()
    try task.get(millis, TimeUnit.MILLISECONDS)
    catch {
      case _: TimeoutException       => fail(s"did not terminate within $millis ms")
      case error: ExecutionException => throw error.getCause
    }
  }
}
