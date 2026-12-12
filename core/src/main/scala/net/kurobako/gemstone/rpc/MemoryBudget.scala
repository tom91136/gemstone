package net.kurobako.gemstone.rpc

import java.util.concurrent.atomic.AtomicLong

final class MemoryBudget(val limit: Long) {
  private val reserved = AtomicLong(0L)

  def used: Long = reserved.get()

  def reserve(bytes: Long): Boolean = {
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    var current = reserved.get()
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    var taken = false
    while (!taken && current <= limit - bytes) {
      taken = reserved.compareAndSet(current, current + bytes)
      if (!taken) current = reserved.get()
    }
    taken
  }

  def release(bytes: Long): Unit = { val _ = reserved.addAndGet(-bytes) }
}

object MemoryBudget {
  val Unlimited: MemoryBudget = MemoryBudget(Long.MaxValue)

  def apply(limit: Long): MemoryBudget = new MemoryBudget(limit)

  def forHeap(maximum: Long): MemoryBudget = MemoryBudget(maximum - maximum / 4)
}
