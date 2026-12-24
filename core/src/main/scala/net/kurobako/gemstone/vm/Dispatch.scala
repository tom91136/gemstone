package net.kurobako.gemstone.vm

import java.util.concurrent.atomic.AtomicReference
import net.kurobako.gemstone.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.constraint.auto.*
import scala.util.control.NonFatal

object Dispatch {

  /** Run every work-group of `geometry`, in parallel when `workgroups` judges the launch large enough. Each group gets
    * its [[Pace]] in the launch's [[Pacing]]; a launch from inside a group parks the enclosing group until it returns.
    * When a group fails or throws, `onFailure` runs after the first failure is recorded so sibling groups can stop.
    */
  def forEachGroup(geometry: LaunchGeometry, workgroups: Workgroups, onFailure: () => Unit = () => ())(
      run: (Long >= 0, LaunchGeometry.Coordinates, Pace) => Either[Fault, Unit]
  ): Either[Fault, Unit] = forEachGroup[Fault](geometry, workgroups, fault => fault, fault => fault, onFailure)(run)

  /** As above for ISA-specific failures: the first failure `run` reports wins over the scheduler's own faults, which
    * `fromFault` converts.
    */
  def forEachGroup[E](geometry: LaunchGeometry, workgroups: Workgroups, toFault: E => Fault, fromFault: Fault => E)(
      run: (Long >= 0, LaunchGeometry.Coordinates, Pace) => Either[E, Unit]
  ): Either[E, Unit] = forEachGroup(geometry, workgroups, toFault, fromFault, () => ())(run)

  def forEachGroup[E](
      geometry: LaunchGeometry,
      workgroups: Workgroups,
      toFault: E => Fault,
      fromFault: Fault => E,
      onFailure: () => Unit
  )(
      run: (Long >= 0, LaunchGeometry.Coordinates, Pace) => Either[E, Unit]
  ): Either[E, Unit] = {
    val total: Long >= 0 = geometry.groupTotal
    val first            = AtomicReference(Option.empty[E])
    val parallel         = workgroups.shouldParallel(total, geometry.groupVolume)
    val pacing           =
      if (!parallel) Pacing.Unpaced
      else
        Pacing(
          math.min(total.raw, workgroups.residency.toLong).toInt,
          workgroups.coschedule,
          workgroups.concurrency.raw
        )
    def record(error: E): Unit = {
      val _ = first.compareAndSet(None, Some(error))
      onFailure()
    }
    Pacing.enclosing.parked {
      workgroups.forEach(total, parallel) { index =>
        try {
          val pace = pacing.join()
          try
            Pacing.within(pace)(run(index, geometry.groupCoordinates(index), pace)).left.map { error =>
              record(error)
              toFault(error)
            }
          finally pace.leave()
        } catch {
          case NonFatal(error) =>
            val fault = Fault.Backend(throwables.detail(error))
            record(fromFault(fault))
            Left(fault)
          case error: OutOfMemoryError =>
            val fault = Fault.OutOfResources(s"server heap exhausted: ${throwables.detail(error)}")
            record(fromFault(fault))
            Left(fault)
          case error: Throwable =>
            val fault = Fault.Backend(s"execution worker failed: ${throwables.detail(error)}")
            record(fromFault(fault))
            throw error
        }
      }.left.map(fault => first.get().getOrElse(fromFault(fault)))
    }
  }
}
