package net.kurobako.gemstone.vm

import scala.collection.mutable

/** Interleaves a launch's workgroups on one thread, as a seeded schedule runs them. */
object Residents {

  /** The workgroups a seeded launch keeps resident at once, which does not depend on the host's thread count, so one
    * seed picks one interleaving everywhere. A launch of this many workgroups or fewer is resident in full.
    */
  val Window: Int = WorkerPool.Residency

  /** Admits workgroups `0` until `total` in index order, keeping at most `window` resident. Each sweep steps every
    * resident member once, in an order `schedule` shuffles when it is seeded, then retires the finished and admits
    * successors. A sweep that advances no member and admits none is a deadlock, which `hang` describes. `step` reports
    * whether it advanced its member, and the first fault stops the launch.
    */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  def interleave[M](total: Int, window: Int, schedule: ConcurrencySchedule)(
      admit: Int => Either[Fault, M],
      step: (Int, M) => Either[Fault, Boolean],
      finished: M => Boolean,
      retire: (Int, M) => Unit,
      hang: Seq[M] => Fault
  ): Either[Fault, Unit] = {
    val ids                    = mutable.ArrayBuffer.empty[Int]
    val members                = mutable.ArrayBuffer.empty[M]
    val order                  = Array.ofDim[Int](math.max(1, math.min(total, window)))
    var next                   = 0
    var failure: Option[Fault] = None
    def refill(): Boolean      = {
      val before = next
      while (failure.isEmpty && ids.size < window && next < total) {
        admit(next) match {
          case Left(fault)   => failure = Some(fault)
          case Right(member) =>
            ids += next
            members += member
        }
        next += 1
      }
      next != before
    }
    val _ = refill()
    while (failure.isEmpty && members.nonEmpty) {
      val size  = members.size
      var count = 0
      var index = 0
      while (index < size) {
        if (!finished(members(index))) { order(count) = index; count += 1 }
        index += 1
      }
      if (schedule.seeded) ConcurrencySchedule.shuffle(schedule, order, count)
      var progressed = false
      var position   = 0
      while (position < count && failure.isEmpty) {
        val at = order(position)
        step(ids(at), members(at)) match {
          case Left(fault)  => failure = Some(fault)
          case Right(moved) => progressed ||= moved
        }
        position += 1
      }
      if (failure.isEmpty) {
        var kept = 0
        index = 0
        while (index < size) {
          if (finished(members(index))) retire(ids(index), members(index))
          else {
            ids(kept) = ids(index)
            members(kept) = members(index)
            kept += 1
          }
          index += 1
        }
        ids.dropRightInPlace(size - kept)
        members.dropRightInPlace(size - kept)
        val admitted = refill()
        if (failure.isEmpty && members.nonEmpty && !progressed && !admitted) failure = Some(hang(members.toSeq))
      }
    }
    members.indices.foreach(index => retire(ids(index), members(index)))
    failure.toLeft(())
  }
}
