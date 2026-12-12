package net.kurobako.gemstone.vm

import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.locks.ReentrantLock
import net.kurobako.gemstone.*
import net.kurobako.gemstone.concurrent.*
import net.kurobako.gemstone.constraint.*
import scala.collection.mutable
import scala.concurrent.ExecutionContext
import scala.util.control.NonFatal

object WorkerPool {
  val DefaultMultiprocessors: Int > 0      = 4
  val WorkgroupsPerMultiprocessor: Int > 0 = 32
  def residencyFor(multiprocessors: Int > 0)
      : Int > 0      = (multiprocessors.raw * WorkgroupsPerMultiprocessor.raw).unsafe[Int > 0]
  val Residency: Int = residencyFor(DefaultMultiprocessors).raw

  trait Task extends Runnable {
    def reject(error: Throwable): Unit
  }

  case class Measurement(taskCount: Long >= 0, workers: Int, elapsedNanos: Long)
}

/** One fixed CPU pool. Jobs rotate after each task; nested callers execute only their awaited job. A launch only stays
  * on the calling thread when it is too small to amortise queue traffic. Tasks are claimed one at a time in index
  * order, so every running task has all lower indices claimed and running or done; a task may wait on a lower index
  * (decoupled look-back) without waiting on one that no worker has started.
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
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    var next: Long >= 0 = 0L
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    var active = 0
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    var failure: Option[Fault] = None
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    var coscheduled = false
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    @volatile var finished: Boolean           = count == 0L
    val observed: Option[mutable.Set[String]] = measurement.map(_ => mutable.Set.empty[String])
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
  private val threads                              = Array.tabulate(parallelism) { index =>
    val thread = Thread(() => workerLoop(), s"gemstone-worker-$index")
    thread.setDaemon(true)
    thread.start()
    thread
  }

  private def enqueue(
      count: Long >= 0,
      task: Long >= 0 => Either[Fault, Unit],
      rejected: Option[Throwable => Unit] = None
  ): Job = lock.withLock {
    if (closed) throw RejectedExecutionException("execution pool is closed", failure.orNull)
    val job = Job(count, task, rejected)
    if (count > 0L) { queue.append(job); workReady.signalAll() }
    job
  }

  private def take(until: Option[Job]): Option[(Job, Long >= 0)] = lock.withLock {
    // Helping another job can trap this caller in a long group even after its own
    // dispatch completes. Idle workers still share the full queue.
    def eligible: Int = queue.indexWhere(job => until.forall(_ eq job))
    while (!closed && eligible < 0 && until.forall(!_.finished)) workReady.await()
    if (closed || until.exists(_.finished)) None
    else {
      val job   = queue.remove(eligible)
      val index = job.next
      job.next = index + 1L
      job.active += 1
      job.observed.foreach(_ += Thread.currentThread().getName)
      if (job.next < job.count) { queue.append(job); workReady.signal() }
      if (job.coscheduled) spawn(job)
      Some((job, index))
    }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def execute(work: (Job, Long >= 0)): Unit = {
    val (job, index)                 = work
    var outcome: Either[Fault, Unit] = Right(())
    running.set(Some(job))
    try outcome = job.task(index)
    catch {
      case NonFatal(error) =>
        val detail = throwables.detail(error)
        outcome = Left(Fault.Backend(detail))
      case error: OutOfMemoryError =>
        outcome = Left(Fault.OutOfResources(s"server heap exhausted: ${throwables.detail(error)}"))
      case error: Throwable =>
        outcome = Left(Fault.Backend(s"execution worker failed: ${throwables.detail(error)}"))
        throw error
    } finally {
      running.remove()
      // A task may throw a fatal error such as InterruptedException; the job
      // still has to be accounted for or it never completes.
      val completed = outcome
      lock.withLock {
        job.active -= 1
        completed.left.toOption.foreach { error =>
          if (job.failure.isEmpty) job.failure = Some(error)
          queue.filterInPlace(_ ne job)
          job.next = job.count
        }
        if (job.active == 0 && job.next == job.count) {
          job.finished = true
          jobComplete.signalAll()
          workReady.signalAll()
        }
      }
    }
  }

  private def spawn(job: Job): Unit = lock.withLock {
    if (!closed && job.next < job.count && extras.size < residency.raw - parallelism.raw) {
      val thread = Thread(() => helperLoop(job), s"gemstone-worker-extra-${extras.size}")
      thread.setDaemon(true)
      extras += thread
      thread.start()
    }
  }

  private def helperLoop(job: Job): Unit = {
    inWorker.set(true)
    try while (!closed && !job.finished) take(Some(job)).foreach(execute(_))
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
    try while (!closed) take(None).foreach(execute(_))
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
      val callbacks = queue.view.flatMap(_.rejected).toList
      val fault     = Fault.Backend(s"execution worker failed: ${throwables.detail(error)}")
      queue.foreach { job =>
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
      while (!job.finished && !closed) take(Some(job)).foreach(execute(_))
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
