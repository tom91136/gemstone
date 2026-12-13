package net.kurobako.gemstone.benchmarks

import cats.syntax.all.*
import com.monovore.decline.Opts
import java.util.concurrent.ConcurrentLinkedQueue
import net.kurobako.gemstone.benchmarks.BenchmarkArguments.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.rpc.*
import net.kurobako.gemstone.vm.*
import scala.jdk.CollectionConverters.*
import scala.util.Using

/** Host-backed bytes through a real session and the host memory mirror: the kernel reads and writes valid pages of a
  * registered host allocation, so no client exchange is involved and the mirror's page and bitset work is measured.
  */
object HostMemoryBenchmark {
  private case class Options(iterations: Int > 0, pages: Int > 0, workers: Int > 0)
  val benchmark: Case = (
    positive("iterations", "Read and write pairs per page", 256),
    positive("pages", "Host pages registered", 4096),
    positive("workers", "Concurrent memory clients", 4)
  ).mapN(Options(_, _, _)).map(options => _ => run(options))

  private def checked[E, A](result: Either[E, A]): A =
    result.fold(error => throw IllegalStateException(error.toString), identity)

  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  private def run(parsed: Options): BenchmarkSample = {
    val pageBytes = 4096L
    val extent    = (parsed.pages.toLong * pageBytes).unsafe[Long > 0]
    val address   = GuestAddress(0x100000000L)
    val completed = ConcurrentLinkedQueue[Measurement[Long]]()
    Using.resource(WorkerPool(parsed.workers, minGroups = 1L, minWorkItems = 1L)) { workers =>
      val backend = HostBackend(parsed, address, workers, completed)
      Using.resource(ExecutionSession(List(backend), layout = AddressLayout.Host)) { session =>
        val id = checked(session.registerAllocation(extent))
        checked(session.registerAllocationAddress(id, address, hostBacked = true))
        checked(session.enableHostMemory())
        val program = checked(session.load(ProgramEncoding.PTXText, Vec.empty))
        val task    = checked(KernelTask.validated(
          kernelName = "host",
          groupSize = LaunchGeometry.Dimensions.One,
          groupCount = LaunchGeometry.Dimensions(parsed.workers, 1, 1),
          arguments = Vec.empty
        ))
        val measured = Measurement {
          val completion = checked(session.launch(program, task))
          checked(session.awaitCompletion(completion))
          checked(session.releaseCompletion(completion))
        }
        val measurements = completed.asScala.toVector
        require(measurements.size == parsed.workers.raw, "missing worker measurements")
        val allocated = measurements.map(_.allocatedBytes)
        val total     = Option.when(allocated.forall(_.nonEmpty))(
          allocated.flatten.rawElements.sum.unsafe[Long >= 0]
        )
        measured
          .sample((parsed.iterations.toLong * parsed.pages.toLong * parsed.workers.toLong).unsafe[Long > 0])
          .copy(
            allocatedBytes = total,
            allocationScope = if (total.nonEmpty) BenchmarkSample.AllocationScope.Workers
            else BenchmarkSample.AllocationScope.Unavailable
          )
      }
    }
  }

  private class HostBackend(
      options: Options,
      address: GuestAddress,
      workers: Workgroups,
      completed: ConcurrentLinkedQueue[Measurement[Long]]
  ) extends Backend {
    override val format: ProgramFormat                                  = ProgramFormat.PTXText
    override def load(image: Vec[Byte]): Either[Fault, Backend.Program] = Right(Program())

    private class Program extends Backend.Program {
      override def symbols: Either[Fault, ProgramSymbols] = Right(ProgramSymbols(Vec.empty, Vec.empty))
      override def kernel(name: NonEmpty[String]): Either[Fault, KernelMetadata] =
        KernelMetadata.validated(0, 0, Vec.empty).left.map(Fault.InvalidRequest(_))

      @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
      override def execute(task: KernelTask, context: TaskContext): Either[Fault, Unit] =
        workers.parallelFor(options.workers.widen[Long >= 0]) { worker =>
          val first = (worker.raw.toLong * options.pages.raw / options.workers.raw).unsafe[Long >= 0]
          val last  = ((worker.raw.toLong + 1L) * options.pages.raw / options.workers.raw).unsafe[Long >= 0]
          var page  = first
          while (page < last) {
            val target = address.offset(page * 4096L)
            checked(context.memory.write(target, Vec.fill(8)(1.toByte)))
            page += 1L
          }
          val measured = Measurement {
            var performed = 0L
            var index     = 0
            while (index < options.iterations) {
              var page = first
              while (page < last) {
                val target = address.offset(page * 4096L)
                val loaded = checked(context.memory.read(target, 8))
                checked(context.memory.write(target, loaded))
                performed += 1L
                page += 1L
              }
              index += 1
            }
            performed
          }
          val _ = completed.add(measured)
          Right(())
        }
    }
  }
}
