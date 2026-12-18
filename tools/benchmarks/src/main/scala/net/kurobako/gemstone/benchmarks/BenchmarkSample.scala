package net.kurobako.gemstone.benchmarks

import net.kurobako.gemstone.constraint.*

object BenchmarkSample {
  enum AllocationScope derives CanEqual {
    case CallingThread, Workers, Unavailable
  }

  def aggregate[A](
      measured: Measurement[A],
      measurements: Vector[Measurement[Long]],
      operations: Long > 0
  ): BenchmarkSample = {
    val allocated = measurements.map(_.allocatedBytes)
    val total     = Option.when(allocated.forall(_.nonEmpty))(allocated.flatten.rawElements.sum.unsafe[Long >= 0])
    measured.sample(operations).copy(
      allocatedBytes = total,
      allocationScope = if (total.nonEmpty) AllocationScope.Workers else AllocationScope.Unavailable
    )
  }
}

case class BenchmarkSample(
    elapsedNanos: Long >= 0,
    operations: Long > 0,
    allocatedBytes: Option[Long >= 0],
    allocationScope: BenchmarkSample.AllocationScope
)
