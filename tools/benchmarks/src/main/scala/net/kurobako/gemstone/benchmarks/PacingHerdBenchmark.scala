package net.kurobako.gemstone.benchmarks

import cats.syntax.all.*
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import net.kurobako.gemstone.benchmarks.BenchmarkArguments.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.vm.*

/** Leader steps while `waiters` groups contend for one launch's pacing: the herd cost of a publish and of a waiter's
  * wake. The `parked` and `unpaced` modes are the controls that separate the pacing machinery from plain host
  * oversubscription, and `alone` is the leader with no competitors.
  */
object PacingHerdBenchmark {
  private enum Mode derives CanEqual {
    case Paced, Parked, Unpaced, Alone
  }

  private case class Options(waiters: Int >= 0, mode: Mode, seconds: Int > 0)

  val benchmark: Case = (
    nonNegative("waiters", "Waiting groups alongside the leader", 126),
    choice("mode", "paced" -> Mode.Paced, "parked" -> Mode.Parked, "unpaced" -> Mode.Unpaced, "alone" -> Mode.Alone),
    positive("seconds", "Measured seconds", 2)
  ).mapN(Options(_, _, _)).map(options => _ => run(options))

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def run(options: Options): BenchmarkSample = {
    val waiters = options.waiters.raw
    val pacing  = if (options.mode == Mode.Alone) Pacing(1) else Pacing(waiters + 1)
    if (options.mode != Mode.Alone) pacing.engage()
    val leader  = pacing.join()
    val done    = AtomicBoolean(false)
    val steps   = AtomicLong(0L)
    val threads = (0 until waiters).map(_ =>
      Thread { () =>
        options.mode match {
          case Mode.Paced =>
            val pace = pacing.join()
            try while (!done.get()) pace.step()
            finally pace.leave()
          case Mode.Parked =>
            val pace = pacing.join()
            try while (!done.get()) pace.parked(Thread.sleep(1L))
            finally pace.leave()
          case Mode.Unpaced =>
            while (!done.get()) Thread.onSpinWait()
          case Mode.Alone => ()
        }
      }
    )
    threads.foreach { thread => thread.setDaemon(true); thread.start() }
    val measured = Measurement {
      val deadline = System.nanoTime() + options.seconds.raw.toLong * 1000000000L
      while (System.nanoTime() < deadline) {
        leader.step()
        val _ = steps.incrementAndGet()
      }
    }
    done.set(true)
    leader.leave()
    threads.foreach(_.join(30000L))
    measured.sample(steps.get().unsafe[Long > 0])
  }
}
