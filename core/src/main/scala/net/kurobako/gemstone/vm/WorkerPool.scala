package net.kurobako.gemstone.vm

import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.locks.ReentrantLock
import net.kurobako.gemstone.*
import net.kurobako.gemstone.concurrent.*
import net.kurobako.gemstone.constraint.*
import scala.annotation.tailrec
import scala.collection.mutable
import scala.concurrent.ExecutionContext
import scala.util.control.NonFatal

object WorkerPool {
  val DefaultMultiprocessors: Int > 0      = 4
  val WorkgroupsPerMultiprocessor: Int > 0 = 32
  def residencyFor(multiprocessors: Int > 0)
      : Int > 0      = (multiprocessors.raw * WorkgroupsPerMultiprocessor.raw).unsafe[Int > 0]
  val Residency: Int = residencyFor(DefaultMultiprocessors).raw
  private val Slice  = 100000L

  trait Task extends Runnable {
    def reject(error: Throwable): Unit
  }

  case class Measurement(taskCount: Long >= 0, workers: Int, elapsedNanos: Long)
}

/** One fixed CPU pool. A worker keeps claiming from one job without the lock, and returns to the queue, which rotates,
  * when new work arrives, while a job there has not started, or after a time slice; nested callers execute only their
  * awaited job. A launch only stays on the calling thread when it is too small to amortise queue traffic. A worker
  * claims one task at a time, in index order, and runs it at once, so every running task has all lower indices claimed
  * and running or done; a task may wait on a lower index (decoupled look-back) without waiting on one that no worker
  * has started.
  */
class WorkerPool(
    val parallelism: Int > 0,
    // Small groups can still contain long-running kernels. Do not raise the serial threshold
    // with the machine core count: even two independent groups can keep another worker busy.
    minGroups: Long >= 0 = 2L,
    minWorkItems: Long >= 0 = 32L,
    val multiprocessors: Int > 0 = WorkerPool.DefaultMultiprocessors,
    reporter: Throwable => Unit = _.printStackTrace(),
    measurement: Option[WorkerPool.Measurement => Unit] = None
) extends Workgroups with ExecutionContext with AutoCloseable {
  private class Job(
      val count: Long >= 0,
      val task: Long >= 0 => Either[Fault, Unit],
      val rejected: Option[Throwable => Unit]
  ) {
    private val cursor = AtomicLong(0L)
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    var active = 0
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    var started = false
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    var failure: Option[Fault] = None
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    @volatile var coscheduled = false
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    @volatile var finished: Boolean           = count == 0L
    val observed: Option[mutable.Set[String]] = measurement.map(_ => mutable.Set.empty[String])

    /** The next unclaimed index, or -1 when there is none. */
    def claim(): Long = {
      val index = cursor.getAndIncrement()
      if (index < count.raw) index else -1L
    }
    def exhausted: Boolean = cursor.get() >= count.raw
    def exhaust(): Unit    = cursor.set(count.raw)
  }
  private val lock        = ReentrantLock()
  private val workReady   = lock.newCondition()
  private val jobComplete = lock.newCondition()
  private val queue       = mutable.ArrayDeque.empty[Job]
  private val inWorker    = ThreadLocal.withInitial[Boolean](() => false)
  private val running     = ThreadLocal.withInitial[Option[Job]](() => None)
  private val extras      = mutable.Set.empty[Thread]
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  @volatile private var closed = false
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  @volatile private var failure: Option[Throwable] = None
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  @volatile private var unstarted = 0
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  @volatile private var arrivals = 0
  private val threads            = Array.tabulate(parallelism) { index =>
    val thread = Thread(() => workerLoop(), s"gemstone-worker-$index")
    thread.setDaemon(true)
    thread.start()
    thread
  }

  protected def slice: Long = WorkerPool.Slice

  private def enqueue(
      count: Long >= 0,
      task: Long >= 0 => Either[Fault, Unit],
      rejected: Option[Throwable => Unit] = None
  ): Job = lock.withLock {
    if (closed) throw RejectedExecutionException("execution pool is closed", failure.orNull)
    val job = Job(count, task, rejected)
    if (count > 0L) { queue.append(job); unstarted += 1; arrivals += 1; workReady.signalAll() }
    job
  }

  /** Claims one index of the next eligible job, waiting for one to arrive, and counts the caller among its workers. */
  private def take(until: Option[Job]): Option[(Job, Long >= 0)] = lock.withLock {
    // Helping another job can trap this caller in a long group even after its own
    // dispatch completes. Idle workers still share the full queue.
    def eligible: Int                             = queue.indexWhere(job => until.forall(_ eq job))
    @tailrec def next(): Option[(Job, Long >= 0)] = {
      while (!closed && eligible < 0 && until.forall(!_.finished)) workReady.await()
      if (closed || until.exists(_.finished)) None
      else {
        val job   = queue.remove(eligible)
        val index = job.claim()
        if (index < 0L) next()
        else {
          job.active += 1
          if (!job.started) { job.started = true; unstarted -= 1 }
          job.observed.foreach(_ += Thread.currentThread().getName)
          if (!job.exhausted) { queue.append(job); workReady.signal() }
          if (job.coscheduled) spawn(job)
          Some((job, index.unsafe[Long >= 0]))
        }
      }
    }
    next()
  }

  /** Runs the claimed index and then further ones of its job without the lock. A `shared` worker returns to the queue
    * for new work or after its time slice.
    */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def work(claimed: (Job, Long >= 0), shared: Boolean): Unit = {
    val (job, first)                 = claimed
    val current                      = Some(job)
    val expires                      = platform.monotonicNanos + slice
    var index: Long                  = first
    val arrived                      = arrivals
    var outcome: Either[Fault, Unit] = Right(())
    def stays: Boolean               = !closed &&
      (!shared || (arrived == arrivals && unstarted == 0 && platform.monotonicNanos < expires))
    try
      while (index >= 0L) {
        running.set(current)
        try outcome = job.task(index.unsafe[Long >= 0])
        catch {
          case NonFatal(error) =>
            val detail = throwables.detail(error)
            outcome = Left(Fault.Backend(detail))
          case error: OutOfMemoryError =>
            outcome = Left(Fault.OutOfResources(s"server heap exhausted: ${throwables.detail(error)}"))
          case error: Throwable =>
            outcome = Left(Fault.Backend(s"execution worker failed: ${throwables.detail(error)}"))
            throw error
        }
        index = if (outcome.isRight && stays) job.claim() else -1L
        if (index >= 0L && job.coscheduled) spawn(job)
      }
    finally {
      running.remove()
      // A task may throw a fatal error such as InterruptedException; the job
      // still has to be accounted for or it never completes.
      leave(job, outcome)
    }
  }

  private def leave(job: Job, outcome: Either[Fault, Unit]): Unit = {
    if (outcome.isLeft) job.exhaust()
    lock.withLock {
      job.active -= 1
      outcome.left.toOption.foreach(error => if (job.failure.isEmpty) job.failure = Some(error))
      if (job.exhausted) {
        queue.filterInPlace(_ ne job)
        if (job.active == 0) {
          job.finished = true
          jobComplete.signalAll()
          workReady.signalAll()
        }
      }
    }
  }

  private def spawn(job: Job): Unit = lock.withLock {
    if (!closed && !job.exhausted && extras.size < residency.raw - parallelism.raw) {
      val thread = Thread(() => helperLoop(job), s"gemstone-worker-extra-${extras.size}")
      thread.setDaemon(true)
      extras += thread
      thread.start()
    }
  }

  private def helperLoop(job: Job): Unit = {
    inWorker.set(true)
    try while (!closed && !job.finished) take(Some(job)).foreach(work(_, shared = false))
    catch {
      case _: InterruptedException if closed => Thread.currentThread().interrupt()
      case error: Throwable                  =>
        fail(error)
        throw error
    } finally {
      inWorker.remove()
      lock.withLock { val _ = extras -= Thread.currentThread() }
    }
  }

  private def workerLoop(): Unit = {
    inWorker.set(true)
    // ThreadLocal membership is worker state rather than an AutoCloseable resource.
    try while (!closed) take(None).foreach(work(_, shared = true))
    catch {
      case _: InterruptedException if closed => Thread.currentThread().interrupt()
      case error: Throwable                  =>
        fail(error)
        throw error
    } finally inWorker.remove()
  }

  private def fail(error: Throwable): Unit = {
    val rejected = lock.withLock {
      failure = Some(error)
      closed = true
      val unclaimed = queue.filterNot(_.exhausted)
      val callbacks = unclaimed.view.flatMap(_.rejected).toList
      val fault     = Fault.Backend(s"execution worker failed: ${throwables.detail(error)}")
      unclaimed.foreach { job =>
        job.failure = Some(fault)
        job.finished = true
      }
      queue.clear()
      workReady.signalAll()
      jobComplete.signalAll()
      callbacks
    }
    // Session cleanup can acquire other locks; never run it under the pool lock.
    rejected.foreach { reject =>
      try reject(error)
      catch { case cleanup: Throwable if cleanup ne error => error.addSuppressed(cleanup) }
    }
  }

  private def await(job: Job): Either[Fault, Unit] = {
    if (inWorker.get()) {
      while (!job.finished && !closed) take(Some(job)).foreach(work(_, shared = false))
    } else lock.withLock {
      while (!job.finished && !closed) jobComplete.await()
    }
    if (!job.finished)
      Left(Fault.Backend(failure.fold[NonEmpty[String]]("execution pool closed before the job completed")(error =>
        s"execution worker failed: ${throwables.detail(error)}"
      )))
    else job.failure.toLeft(())
  }

  override def execute(runnable: Runnable): Unit = {
    val _ = enqueue(
      1L,
      _ => {
        try runnable.run()
        catch { case NonFatal(error) => reportFailure(error) }
        Right(())
      },
      runnable match {
        case task: WorkerPool.Task => Some(task.reject(_))
        case _                     => None
      }
    )
  }

  override def reportFailure(cause: Throwable): Unit = reporter(cause)

  // A worker awaiting a nested job runs only that job's tasks, so one job never runs on more than the workers.
  override def concurrency: Int > 0 = parallelism

  override def residency: Int > 0 =
    math.max(parallelism.raw, WorkerPool.residencyFor(multiprocessors).raw).unsafe[Int > 0]

  override def coschedule(): Unit = running.get().foreach { job =>
    lock.withLock { job.coscheduled = true }
    spawn(job)
  }

  override def shouldParallel(taskCount: Long >= 0, workItemsPerTask: Long >= 0): Boolean =
    parallelism > 1 && taskCount > 1L &&
      (taskCount >= minGroups || workItemsPerTask >= minWorkItems)

  override def parallelFor(taskCount: Long >= 0)(
      task: Long >= 0 => Either[Fault, Unit]
  ): Either[Fault, Unit] = {
    val started  = if (measurement.nonEmpty) platform.monotonicNanos else 0L
    val enqueued =
      try Right(enqueue(taskCount, task))
      catch {
        case error: RejectedExecutionException =>
          Left(Fault.Backend(s"execution pool rejected task: ${throwables.detail(error)}"))
      }
    enqueued match {
      case Left(fault) => Left(fault)
      case Right(job)  =>
        val result = await(job)
        measurement.foreach { observe =>
          val workers = lock.withLock(job.observed.fold(0)(_.size))
          observe(WorkerPool.Measurement(taskCount, workers, platform.monotonicNanos - started))
        }
        result
    }
  }

  override def close(): Unit = {
    lock.withLock {
      closed = true
      queue.clear()
      workReady.signalAll()
      jobComplete.signalAll()
    }
    val helpers = lock.withLock(extras.toList)
    threads.foreach(_.interrupt())
    helpers.foreach(_.interrupt())
    threads.view.concat(helpers).filterNot(_ eq Thread.currentThread()).foreach(_.join())
  }
}
