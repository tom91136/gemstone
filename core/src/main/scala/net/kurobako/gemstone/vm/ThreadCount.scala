package net.kurobako.gemstone.vm

final class ThreadCount {
  private val counts = new ThreadLocal[Array[Long]] {
    override def initialValue(): Array[Long] = Array(0L)
  }

  def get: Long = counts.get()(0)

  def increment(): Unit = counts.get()(0) += 1L
}
