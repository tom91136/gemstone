package net.kurobako.gemstone.rpc

import java.util.concurrent.CountDownLatch
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import net.kurobako.gemstone.PlatformPageSize
import net.kurobako.gemstone.binary.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.constraint.auto.given
import net.kurobako.gemstone.graphics.GraphicsBackend
import net.kurobako.gemstone.graphics.GraphicsProtocol.*
import net.kurobako.gemstone.graphics.ShaderMetadata.*
import net.kurobako.gemstone.graphics.VulkanDevice
import net.kurobako.gemstone.graphics.VulkanDeviceValue
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.rpc.ExecutionRPC.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.*
import net.kurobako.gemstone.vm.LaunchGeometry.*
import scala.collection.mutable
import scala.runtime.LongRef
import scala.util.Try
import scala.util.Using

class ExecutionSessionSuite extends Suite {
  private val encoding = ProgramEncoding.PTXText
  private val page     = PlatformPageSize.bytes

  private type Execute = (KernelTask, AddressSpace, Event => Either[Fault, Unit]) => Either[Fault, Unit]

  /** Writes 42 to the first memory argument and prints it. */
  private val writeFirstArgument: Execute = (task, memory, handler) =>
    task.arguments.headOption match {
      case Some(KernelTask.Argument.Memory(region, offset, _)) =>
        for {
          _ <- memory.write(region, offset, Vec[Byte](42))
          _ <- handler(Event.Print("done %d", Vec(Event.PrintArgument.Integer(Vec(42L), 32))))
        } yield ()
      case _ => Left(Fault.InvalidRequest("memory argument is required"))
    }

  private class TestBackend(execute: Execute = writeFirstArgument, usesWindow: Boolean = false) extends Backend {
    val programClosed: AtomicBoolean                                    = AtomicBoolean()
    override val format: ProgramFormat                                  = ExecutionSessionSuite.this.encoding.format
    override def load(image: Vec[Byte]): Either[Fault, Backend.Program] =
      Right(Program(programClosed, execute, usesWindow))
  }

  private class Program(
      closed: AtomicBoolean,
      run: Execute = writeFirstArgument,
      usesWindow: Boolean = false
  ) extends Backend.Program {
    override def usesCodeWindow: Boolean                = usesWindow
    override def symbols: Either[Fault, ProgramSymbols] = Right(ProgramSymbols(Vec.empty, Vec.empty))
    override def kernel(name: NonEmpty[String]): Either[Fault, KernelMetadata] =
      KernelMetadata.validated(
        8,
        1,
        Vec(KernelMetadata.Parameter(8, 0, KernelMetadata.ParameterKind.Allocation, false))
      )
        .left.map(Fault.InvalidRequest(_))
    override def execute(task: KernelTask, context: TaskContext): Either[Fault, Unit] =
      run(task, context.memory, context.handler)
    override def close(): Unit = closed.set(true)
  }

  private class RejectingBackend(fault: Fault) extends Backend {
    override val format: ProgramFormat                                  = ExecutionSessionSuite.this.encoding.format
    override def load(image: Vec[Byte]): Either[Fault, Backend.Program] = Left(fault)
  }

  private class ProgramBackend(program: => Backend.Program) extends Backend {
    override val format: ProgramFormat                                  = ExecutionSessionSuite.this.encoding.format
    override def load(image: Vec[Byte]): Either[Fault, Backend.Program] = Right(program)
  }

  private def task(name: NonEmpty[String], arguments: KernelTask.Argument*): KernelTask =
    KernelTask.validated(name, LaunchGeometry.Dimensions.One, LaunchGeometry.Dimensions.One, Vec.from(arguments))
      .toOption.get

  private def pooled(workers: WorkerPool, backend: Backend): ExecutionSession =
    ExecutionSession(
      List(backend),
      executionContext = workers,
      parallelism = workers.parallelism,
      layout = AddressLayout.Host
    )

  test("a race line names the module passed to load") {
    val program = new Backend.Program {
      override def symbols: Either[Fault, ProgramSymbols] = Right(ProgramSymbols(Vec.empty, Vec.empty))
      override def kernel(name: NonEmpty[String]): Either[Fault, KernelMetadata] =
        KernelMetadata.validated(0, 0, Vec.empty).left.map(Fault.InvalidRequest(_))
      override def execute(task: KernelTask, context: TaskContext): Either[Fault, Unit] = {
        context.control.races.foreach(
          _.report(
            RaceMonitor.Race(
              "kernel",
              Coordinates(0, 0, 0),
              0L,
              RaceMonitor.Access(0, None, 1L, write = true, atomic = false),
              RaceMonitor.Access(1, None, 2L, write = true, atomic = false)
            )
          )
        )
        Right(())
      }
    }
    Using.resource(
      ExecutionSession(
        List(ProgramBackend(program)),
        checks = ConcurrencyChecks(races = true, failOnRace = false),
        layout = AddressLayout.Host
      )
    ) { service =>
      val loaded     = service.load(encoding, Vec.empty, Some("/artifacts/support-13.3/lib/libfoo.so")).toOption.get
      val completion = service.launch(loaded, task("race")).toOption.get
      assertEquals(service.awaitCompletion(completion), Right(()))
      val text = service.completionPrints(completion, Event.PrintStream.Stderr).toOption.get
      assert(text.contains("module '/artifacts/support-13.3/lib/libfoo.so'"), text)
    }
  }

  test("allocations past the Int range accept host and kernel accesses at their end") {
    Using.resource(ExecutionSession(backends = List(TestBackend()), layout = AddressLayout.Host)) { service =>
      val size       = Int.MaxValue.toLong + 4096L
      val allocation = service.registerAllocation(size.unsafe[Long > 0]).toOption.get
      val tail       = (size - 8L).unsafe[Long >= 0]
      assertEquals(service.write(allocation, tail, Vec[Byte](1, 2, 3, 4, 5, 6, 7, 8)), Right(()))
      assertEquals(service.read(AllocationRange(allocation, tail, 8)), Right(Vec[Byte](1, 2, 3, 4, 5, 6, 7, 8)))
      assertEquals(service.readValue(AllocationScalar(allocation, tail, 8)), Right(0x0807060504030201L))
      assert(service.write(allocation, (size - 1L).unsafe[Long >= 0], Vec[Byte](1, 2)).isLeft)
      val program    = service.load(encoding, Vec[Byte](1)).toOption.get
      val completion = service.launch(program, task("write", KernelTask.Argument.Memory(allocation, tail))).toOption.get
      assertEquals(service.awaitCompletion(completion), Right(()))
      assertEquals(service.read(AllocationRange(allocation, tail, 2)), Right(Vec[Byte](42, 2)))
      val granule = (tail.raw / Completion.DirtyGranuleBytes.raw * Completion.DirtyGranuleBytes.raw).unsafe[Long >= 0]
      assertEquals(
        service.completionDirtyRanges(completion, 0, 8),
        Right(Vec(DirtyRange(allocation, granule, (size - granule.raw).toInt.unsafe[Int > 0])))
      )
    }
  }

  test("a host-backed alias describes an allocation past the Int range") {
    Using.resource(ExecutionSession(backends = List(TestBackend()), layout = AddressLayout.Host)) { service =>
      val large = service.registerAllocation((Int.MaxValue.toLong + 1L).unsafe[Long > 0]).toOption.get
      assertEquals(service.registerAllocationAddress(large, GuestAddress(0x1000L), hostBacked = true), Right(()))
      val fitting = service.registerAllocation(Int.MaxValue.toLong.unsafe[Long > 0]).toOption.get
      assertEquals(service.registerAllocationAddress(fitting, GuestAddress(0x200000000L), hostBacked = true), Right(()))
    }
  }

  test("a copy across the Int range boundary of a host-backed allocation keeps its bytes") {
    Using.resource(ExecutionSession(backends = List(TestBackend()), layout = AddressLayout.Host)) { service =>
      val size = (Int.MaxValue.toLong + 8192L).unsafe[Long > 0]
      val id   = service.registerAllocation(size).toOption.get
      assertEquals(service.registerAllocationAddress(id, GuestAddress(0x100000000L), hostBacked = true), Right(()))
      val offset  = (Int.MaxValue.toLong - 28L).unsafe[Long >= 0]
      val payload = Vec.from((0 until 64).map(_.toByte))
      assertEquals(service.write(id, offset, payload), Right(()))
      assertEquals(service.read(AllocationRange(id, offset, 64)), Right(payload))
    }
  }

  test("an allocation beyond the storage limit is refused") {
    Using.resource(ExecutionSession(backends = List(TestBackend()), layout = AddressLayout.Host)) { service =>
      val refused = service.registerAllocation((StoredAllocation.MaximumBytes + 1L).unsafe[Long > 0])
      refused match {
        case Left(ExecutionFailure.OutOfResources(_)) => ()
        case other                                    => fail(s"expected out of resources, got $other")
      }
      assert(service.registerAllocation(StoredAllocation.MaximumBytes.unsafe[Long > 0]).isRight)
    }
  }

  test("an out of memory error fails one completion and leaves the shared pool running") {
    val exhausted = AtomicBoolean(true)
    val backend   = new TestBackend((_, _, _) =>
      if (exhausted.getAndSet(false)) throw OutOfMemoryError("Java heap space")
      else Right(())
    )
    Using.resource(WorkerPool(2)) { workers =>
      Using.resources(pooled(workers, backend), pooled(workers, new TestBackend())) { (failing, working) =>
        val failingProgram = failing.load(encoding, Vec.empty).toOption.get
        val workingProgram = working.load(encoding, Vec.empty).toOption.get
        val failingBuffer  = failing.registerAllocation(8L.unsafe[Long > 0]).toOption.get
        val workingBuffer  = working.registerAllocation(8L.unsafe[Long > 0]).toOption.get
        val first          =
          failing.launch(failingProgram, task("exhaust", KernelTask.Argument.Memory(failingBuffer, 0L))).toOption.get
        failing.awaitCompletion(first) match {
          case Left(ExecutionFailure.OutOfResources(detail)) => assert(detail.contains("server heap"), detail)
          case other                                         => fail(s"expected out of resources, got $other")
        }
        val second =
          working.launch(workingProgram, task("work", KernelTask.Argument.Memory(workingBuffer, 0L))).toOption.get
        assertEquals(working.awaitCompletion(second), Right(()))
        val third =
          failing.launch(failingProgram, task("retry", KernelTask.Argument.Memory(failingBuffer, 0L))).toOption.get
        assertEquals(failing.awaitCompletion(third), Right(()))
      }
    }
  }

  test("a refused guest segment fails its completion as out of resources and leaves the session usable") {
    Using.resource(ExecutionSession(
      backends = List(TestBackend()),
      layout = AddressLayout.Host,
      memory = MemoryBudget(16L)
    )) { service =>
      val large   = service.registerAllocation(1024L.unsafe[Long > 0]).toOption.get
      val program = service.load(encoding, Vec.empty).toOption.get
      val first   = service.launch(program, task("write", KernelTask.Argument.Memory(large, 0L))).toOption.get
      service.awaitCompletion(first) match {
        case Left(ExecutionFailure.OutOfResources(detail)) => assert(detail.contains("guest memory"), detail)
        case other                                         => fail(s"expected out of resources, got $other")
      }
      val small  = service.registerAllocation(8L.unsafe[Long > 0]).toOption.get
      val second = service.launch(program, task("write", KernelTask.Argument.Memory(small, 0L))).toOption.get
      assertEquals(service.awaitCompletion(second), Right(()))
    }
  }

  private val hostWrite: Execute = (_, memory, _) => memory.write(GuestAddress(0x1000L), Vec.fill(8)(1.toByte))

  test("host mirror pages are charged to the session budget and returned when the completion retires") {
    val budget = MemoryBudget(1L << 20)
    Using.resource(ExecutionSession(List(TestBackend(hostWrite)), layout = AddressLayout.Host, memory = budget)) {
      service =>
        assertEquals(service.enableHostMemory(), Right(()))
        val program    = service.load(encoding, Vec[Byte](1)).toOption.get
        val completion = service.launch(program, task("host")).toOption.get
        assertEquals(service.awaitCompletion(completion), Right(()))
        assert(budget.used > 0L, "host mirror pages were not charged")
        assertEquals(service.releaseCompletion(completion), Right(()))
        assertEquals(budget.used, 0L)
    }
  }

  test("a failed host-memory completion returns its mirror charge") {
    val budget  = MemoryBudget(1L << 20)
    val backend = TestBackend((_, memory, _) =>
      memory.write(GuestAddress(0x1000L), Vec.fill(8)(1.toByte)).flatMap(_ => Left(Fault.Trap("host fault")))
    )
    Using.resource(ExecutionSession(List(backend), layout = AddressLayout.Host, memory = budget)) { service =>
      assertEquals(service.enableHostMemory(), Right(()))
      val program    = service.load(encoding, Vec[Byte](1)).toOption.get
      val completion = service.launch(program, task("host")).toOption.get
      assert(service.awaitCompletion(completion).isLeft)
      assert(budget.used > 0L, "host mirror pages were not charged")
      assertEquals(service.releaseCompletion(completion), Right(()))
      assertEquals(budget.used, 0L)
    }
  }

  test("closing a session returns the mirror charge of an unreleased completion") {
    val budget = MemoryBudget(1L << 20)
    Using.resource(ExecutionSession(List(TestBackend(hostWrite)), layout = AddressLayout.Host, memory = budget)) {
      service =>
        assertEquals(service.enableHostMemory(), Right(()))
        val program    = service.load(encoding, Vec[Byte](1)).toOption.get
        val completion = service.launch(program, task("host")).toOption.get
        assertEquals(service.awaitCompletion(completion), Right(()))
        assert(budget.used > 0L, "host mirror pages were not charged")
        service.close()
        assertEquals(budget.used, 0L)
    }
  }

  test("closing a session returns the mirror charge of a cancelled dispatch") {
    val budget   = MemoryBudget(1L << 20)
    val finished = CountDownLatch(1)
    val disposed = CountDownLatch(1)
    class WaitingProgram extends Program(AtomicBoolean()) {
      override def execute(task: KernelTask, context: TaskContext): Either[Fault, Unit] =
        try
          context.memory
            .write(GuestAddress(0x1000L), Vec.fill(8)(1.toByte))
            .flatMap(_ => context.memory.fenceHostMemory())
        finally finished.countDown()
      override def close(): Unit = { disposed.countDown(); super.close() }
    }
    Using.resource(WorkerPool(1)) { workers =>
      Using.resource(
        ExecutionSession(
          List(ProgramBackend(WaitingProgram())),
          executionContext = workers,
          parallelism = workers.parallelism,
          layout = AddressLayout.Host,
          memory = budget
        )
      ) { service =>
        assertEquals(service.enableHostMemory(), Right(()))
        val program    = service.load(encoding, Vec[Byte](1)).toOption.get
        val completion = service.launch(program, task("wait")).toOption.get
        assert(service.pollHostMemory(completion).toOption.get.sync.nonEmpty)
        assert(budget.used > 0L, "host mirror pages were not charged")
        service.close()
        assert(finished.await(5, TimeUnit.SECONDS))
        assert(disposed.await(5, TimeUnit.SECONDS))
        assertEquals(budget.used, 0L)
      }
    }
  }

  test("a refused host mirror page fails only its completion while another session keeps running") {
    val budget = MemoryBudget(page + page / 8 + 8L)
    val greedy = TestBackend((_, memory, _) =>
      memory.write(GuestAddress(page.toLong), Vec.fill(page)(1.toByte))
        .flatMap(_ => memory.write(GuestAddress(2L * page), Vec.fill(page)(2.toByte)))
    )
    Using.resource(WorkerPool(2)) { workers =>
      Using.resources(
        ExecutionSession(
          List(greedy),
          executionContext = workers,
          parallelism = workers.parallelism,
          layout = AddressLayout.Host,
          memory = budget
        ),
        ExecutionSession(
          List(TestBackend()),
          executionContext = workers,
          parallelism = workers.parallelism,
          layout = AddressLayout.Host,
          memory = budget
        )
      ) { (failing, working) =>
        assertEquals(failing.enableHostMemory(), Right(()))
        val failingProgram = failing.load(encoding, Vec[Byte](1)).toOption.get
        val first          = failing.launch(failingProgram, task("host")).toOption.get
        failing.awaitCompletion(first) match {
          case Left(ExecutionFailure.OutOfResources(detail)) => assert(detail.contains("host memory"), detail)
          case other                                         => fail(s"expected out of resources, got $other")
        }
        val buffer         = working.registerAllocation(8L.unsafe[Long > 0]).toOption.get
        val workingProgram = working.load(encoding, Vec[Byte](2)).toOption.get
        val second = working.launch(workingProgram, task("write", KernelTask.Argument.Memory(buffer, 0L))).toOption.get
        assertEquals(working.awaitCompletion(second), Right(()))
        assertEquals(failing.releaseCompletion(first), Right(()))
      }
    }
  }

  test("a refused page in a host memory reply ends the reading completion and returns its charge") {
    val budget    = MemoryBudget(page + page / 8)
    val firstPage = AtomicBoolean(true)
    val backend   = TestBackend { (_, memory, _) =>
      val at = if (firstPage.getAndSet(false)) 2L * page - 8L else page.toLong
      memory.read(GuestAddress(at), 16).map(_ => ())
    }
    Using.resource(WorkerPool(2)) { workers =>
      Using.resource(
        ExecutionSession(
          List(backend),
          executionContext = workers,
          parallelism = workers.parallelism,
          layout = AddressLayout.Host,
          memory = budget
        )
      ) { service =>
        assertEquals(service.enableHostMemory(), Right(()))
        val program    = service.load(encoding, Vec[Byte](1)).toOption.get
        val completion = service.launch(program, task("read")).toOption.get
        val batch      = service.pollHostMemory(completion).toOption.get
        assertEquals(batch.reads.map(_.address.raw), Vec(page.toLong))
        assertEquals(batch.reads.map(_.size.raw), Vec(2L * page))
        val supplied = service.supplyHostMemory(
          completion,
          batch.reads.map(range => HostMemoryBytes(range.address, Vec.fill(range.size.toIntExact)(1.toByte)))
        )
        assert(supplied.isLeft, s"supplied both pages: $supplied")
        service.awaitCompletion(completion) match {
          case Left(ExecutionFailure.OutOfResources(detail)) => assert(detail.contains("host memory"), detail)
          case other                                         => fail(s"expected out of resources, got $other")
        }
        assertEquals(service.releaseCompletion(completion), Right(()))
        assertEquals(budget.used, 0L)
        val next      = service.launch(program, task("read")).toOption.get
        val nextBatch = service.pollHostMemory(next).toOption.get
        assertEquals(
          service.supplyHostMemory(
            next,
            nextBatch.reads.map(range => HostMemoryBytes(range.address, Vec.fill(range.size.toIntExact)(2.toByte)))
          ),
          Right(())
        )
        assertEquals(service.awaitCompletion(next), Right(()))
        assertEquals(service.releaseCompletion(next), Right(()))
        assertEquals(budget.used, 0L)
      }
    }
  }

  test("a completion released after a refused reply leaves no charge behind") {
    val budget  = MemoryBudget(page + page / 8 + 8L)
    val after   = CountDownLatch(1)
    val done    = CountDownLatch(1)
    val refused = AtomicBoolean()
    Using.resource(WorkerPool(4)) { workers =>
      val backend = TestBackend { (_, memory, _) =>
        workers.parallelFor(2L) { lane =>
          if (lane == 0) { val _ = memory.read(GuestAddress(2L * page - 8L), 16); Right(()) }
          else {
            if (!after.await(60L, TimeUnit.SECONDS)) throw IllegalStateException("release did not happen")
            try memory.write(GuestAddress(3L * page), Vec.fill(8)(1.toByte))
            catch { case _: GuestMemoryExhausted => refused.set(true); Right(()) }
            finally done.countDown()
          }
        }
      }
      Using.resource(
        ExecutionSession(
          List(backend),
          executionContext = workers,
          parallelism = workers.parallelism,
          layout = AddressLayout.Host,
          memory = budget
        )
      ) { service =>
        assertEquals(service.enableHostMemory(), Right(()))
        val program    = service.load(encoding, Vec[Byte](1)).toOption.get
        val completion = service.launch(program, task("read")).toOption.get
        val batch      = service.pollHostMemory(completion).toOption.get
        assert(
          service.supplyHostMemory(
            completion,
            batch.reads.map(range => HostMemoryBytes(range.address, Vec.fill(range.size.toIntExact)(1.toByte)))
          ).isLeft
        )
        assertEquals(service.releaseCompletion(completion), Right(()))
        after.countDown()
        assert(done.await(60L, TimeUnit.SECONDS), "the second lane did not finish")
        assert(refused.get(), "a released mirror created a page")
        assertEquals(budget.used, 0L)
      }
    }
  }

  private def sharing(epoch: Long = 7L): (IpcExports, ExecutionSession, ExecutionSession) = {
    val exports = IpcExports(epoch)
    (
      exports,
      ExecutionSession(backends = List(TestBackend()), ipc = exports, layout = AddressLayout.Host),
      ExecutionSession(backends = List(TestBackend()), ipc = exports, layout = AddressLayout.Host)
    )
  }

  private def bytesOf(session: ExecutionSession, id: AllocationId, size: Int >= 0): Vec[Byte] =
    session.read(AllocationRange(id, 0L, size)).toOption.get

  test("exporting an allocation yields one stable handle and refuses host-backed or unknown allocations") {
    val (_, owner, other) = sharing()
    Using.resources(owner, other) { (owner, _) =>
      val id     = owner.registerAllocation(16L.unsafe[Long > 0]).toOption.get
      val handle = owner.exportAllocation(id).toOption.get
      assertEquals(handle.length, 64)
      assertEquals(owner.exportAllocation(id), Right(handle))
      val mirrored = owner.registerAllocation(16L.unsafe[Long > 0]).toOption.get
      assertEquals(owner.registerAllocationAddress(mirrored, GuestAddress(0x1000L), hostBacked = true), Right(()))
      owner.exportAllocation(mirrored) match {
        case Left(ExecutionFailure.InvalidRequest(_)) => ()
        case other                                    => fail(s"expected invalid request, got $other")
      }
      owner.exportAllocation(AllocationId(99L)) match {
        case Left(ExecutionFailure.NotFound(_)) => ()
        case other                              => fail(s"expected not found, got $other")
      }
    }
  }

  test("importing a handle in another session shares storage and rejects stale, foreign and malformed handles") {
    val (_, owner, importer) = sharing()
    Using.resources(owner, importer) { (owner, importer) =>
      val id       = owner.registerAllocation(16L.unsafe[Long > 0]).toOption.get
      val _        = owner.write(id, 0L, Vec[Byte](1, 2, 3))
      val handle   = owner.exportAllocation(id).toOption.get
      val imported = importer.importAllocation(handle).toOption.get
      assertEquals(imported.size: Long, 16L)
      assertEquals(bytesOf(importer, imported.allocation, 3), Vec[Byte](1, 2, 3))
      val _ = importer.write(imported.allocation, 1L, Vec[Byte](9))
      assertEquals(bytesOf(owner, id, 3), Vec[Byte](1, 9, 3))
      assert(importer.importAllocation(handle.slice(0, 63)).isLeft)
      assert(importer.importAllocation(Vec.fill(64)(0.toByte)).isLeft)
      assert(importer.importAllocation(handle.updated(24, (handle(24) + 1).toByte)).isLeft)
      Using.resource(ExecutionSession(
        backends = List(TestBackend()),
        ipc = IpcExports(8L),
        layout = AddressLayout.Host
      )) { foreign =>
        assert(foreign.importAllocation(handle).isLeft)
      }
    }
  }

  test("closing an import keeps the owner's data, refuses ordinary allocations and survives the owner's free") {
    val (_, owner, importer) = sharing()
    Using.resources(owner, importer) { (owner, importer) =>
      val id     = owner.registerAllocation(16L.unsafe[Long > 0]).toOption.get
      val _      = owner.write(id, 0L, Vec[Byte](5, 6))
      val handle = owner.exportAllocation(id).toOption.get
      val first  = importer.importAllocation(handle).toOption.get
      assertEquals(importer.closeImportedAllocation(first.allocation), Right(()))
      assert(importer.read(AllocationRange(first.allocation, 0L, 2)).isLeft)
      assertEquals(bytesOf(owner, id, 2), Vec[Byte](5, 6))
      assert(importer.closeImportedAllocation(first.allocation).isLeft)
      val local = importer.registerAllocation(16L.unsafe[Long > 0]).toOption.get
      assert(importer.closeImportedAllocation(local).isLeft)
      val second = importer.importAllocation(handle).toOption.get
      assertEquals(owner.releaseAllocation(id), Right(()))
      assertEquals(bytesOf(importer, second.allocation, 2), Vec[Byte](5, 6))
      assert(importer.importAllocation(handle).isLeft)
      assertEquals(importer.closeImportedAllocation(second.allocation), Right(()))
    }
  }

  test("closing the owner's session revokes its handles") {
    val (_, owner, importer) = sharing()
    Using.resource(importer) { importer =>
      val id     = owner.registerAllocation(16L.unsafe[Long > 0]).toOption.get
      val handle = owner.exportAllocation(id).toOption.get
      owner.close()
      assert(importer.importAllocation(handle).isLeft)
    }
  }

  test("printf keeps standard output and standard error apart") {
    val backend = TestBackend((_, _, handler) =>
      for {
        _ <- handler(Event.Print("out", Vec.empty))
        _ <- handler(Event.Print("err", Vec.empty, Event.PrintStream.Stderr))
        _ <- handler(Event.Print("out", Vec.empty))
      } yield ()
    )
    Using.resource(ExecutionSession(backends = List(backend), layout = AddressLayout.Host)) { service =>
      val allocation = service.registerAllocation(8).toOption.get
      val program    = service.load(encoding, Vec[Byte](1)).toOption.get
      val completion = service.launch(program, task("print", KernelTask.Argument.Memory(allocation, 0L))).toOption.get
      assertEquals(service.awaitCompletion(completion), Right(()))
      assertEquals(service.completionPrints(completion), Right("outout"))
      assertEquals(service.completionPrints(completion, Event.PrintStream.Stderr), Right("err"))
    }
  }

  test("printf retention accepts its limit and fails on the next event") {
    for (events <- List(2, 3)) {
      val backend = TestBackend((_, _, handler) =>
        (0 until events).foldLeft[Either[Fault, Unit]](Right(()))((result, _) =>
          result.flatMap(_ => handler(Event.Print("hello", Vec.empty)))
        )
      )
      Using.resource(ExecutionSession(backends = List(backend), maxPrintEvents = 2, layout = AddressLayout.Host)) {
        service =>
          val allocation = service.registerAllocation(8).toOption.get
          val program    = service.load(encoding, Vec[Byte](1)).toOption.get
          val completion =
            service.launch(program, task("print", KernelTask.Argument.Memory(allocation, 0L))).toOption.get
          if (events == 2) {
            assertEquals(service.awaitCompletion(completion), Right(()))
            assertEquals(service.completionPrints(completion), Right("hellohello"))
          } else {
            val failure = service.awaitCompletion(completion).swap.toOption.get
            assert(failure.message.contains("device printf event limit exceeded"))
            assertEquals(service.completion(completion), Right(CompletionStatus.Failed(failure)))
          }
      }
    }
  }

  test("a running program finds the other loaded programs of its session until they unload") {
    val loaded = mutable.ArrayBuffer.empty[Backend.Program]
    val seen   = AtomicReference(Vec.empty[Option[Backend.Program]])
    @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
    var ids = Vec.empty[ProgramId]
    class Probing extends Program(AtomicBoolean()) {
      override def execute(task: KernelTask, context: TaskContext): Either[Fault, Unit] = {
        seen.set(ids.map(context.programs.program))
        Right(())
      }
    }
    val backend = ProgramBackend { val program = Probing(); loaded += program; program }
    Using.resource(ExecutionSession(List(backend), layout = AddressLayout.Host)) { service =>
      ids = Vec(service.load(encoding, Vec[Byte](1)).toOption.get, service.load(encoding, Vec[Byte](2)).toOption.get)
      def launch() = {
        val completion = service.launch(ids(1), task("probe")).toOption.get
        assertEquals(service.awaitCompletion(completion), Right(()))
        seen.get()
      }
      assertEquals(launch(), Vec(Some(loaded(0)), Some(loaded(1))))
      assertEquals(service.unload(ids(0)), Right(()))
      assertEquals(launch(), Vec(None, Some(loaded(1))))
    }
  }

  test("launch failures report where the fault arose") {
    val where   = Fault.Location("probe", None, Some(8L), Some(LaunchGeometry.Coordinates.origin), Some(2))
    val backend = TestBackend((_, _, _) => Left(Fault.Unsupported("opcode 7").at(where)))
    Using.resource(ExecutionSession(List(backend), layout = AddressLayout.Host)) { service =>
      val program    = service.load(encoding, Vec[Byte](1)).toOption.get
      val completion = service.launch(program, task("probe")).toOption.get
      assertEquals(
        service.awaitCompletion(completion).left.map(_.message: String),
        Left("opcode 7 (kernel 'probe', instruction 0x8, workgroup (0, 0, 0), lane 2)")
      )
    }
  }

  test("launch faults report the failure kind a runtime distinguishes") {
    val cases = Vec[(Fault, ExecutionFailure)](
      Fault.InvalidRequest("a")       -> ExecutionFailure.InvalidRequest("a"),
      Fault.NotFound("a")             -> ExecutionFailure.NotFound("a"),
      Fault.Unsupported("a")          -> ExecutionFailure.Unsupported("a"),
      Fault.InvalidProgram("a")       -> ExecutionFailure.InvalidProgram("a"),
      Fault.InvalidConfiguration("a") -> ExecutionFailure.InvalidConfiguration("a"),
      Fault.OutOfResources("a")       -> ExecutionFailure.OutOfResources("a"),
      Fault.Memory("a")               -> ExecutionFailure.IllegalAddress("a"),
      Fault.Misaligned("a")           -> ExecutionFailure.MisalignedAddress("a"),
      Fault.IllegalInstruction("a")   -> ExecutionFailure.IllegalInstruction("a"),
      Fault.Trap("a")                 -> ExecutionFailure.Trapped("a"),
      Fault.Assertion("a")            -> ExecutionFailure.AssertionFailed("a"),
      Fault.Hang("a")                 -> ExecutionFailure.TimedOut("a"),
      Fault.BudgetExceeded(5L)        -> ExecutionFailure.TimedOut("instruction budget of 5 was exhausted"),
      Fault.Backend("a")              -> ExecutionFailure.Failed("a"),
      Fault.EventHandling("a")        -> ExecutionFailure.Failed("a"),
      Fault.Cancelled                 -> ExecutionFailure.Failed("execution was cancelled")
    )
    cases.foreach { (fault, expected) =>
      Using.resource(ExecutionSession(List(TestBackend((_, _, _) => Left(fault))), layout = AddressLayout.Host)) {
        service =>
          val program    = service.load(encoding, Vec[Byte](1)).toOption.get
          val completion = service.launch(program, task("probe")).toOption.get
          assertEquals(service.awaitCompletion(completion), Left(expected), fault)
      }
    }
  }

  test("a backend that rejects its image reports an invalid program") {
    val rejections = Vec[Fault](Fault.InvalidRequest("bad image"), Fault.Unsupported("bad form"))
    rejections.foreach { fault =>
      Using.resource(ExecutionSession(List(RejectingBackend(fault)), layout = AddressLayout.Host)) { service =>
        assertEquals(service.load(encoding, Vec[Byte](1)), Left(ExecutionFailure.InvalidProgram(fault.message)))
        assertEquals(
          service.describeImage(encoding, Vec[Byte](1), "probe"),
          Left(ExecutionFailure.InvalidProgram(fault.message))
        )
      }
    }
  }

  private class BuildingProgram(built: AtomicReference[Vec[String]]) extends Program(AtomicBoolean()) {
    override def build(name: NonEmpty[String]): Either[Fault, Unit] = {
      built.updateAndGet(_ :+ (name: String))
      if (name == "broken") Left(Fault.InvalidProgram("cannot compile")) else Right(())
    }
    override def execute(task: KernelTask, context: TaskContext): Either[Fault, Unit] =
      Left(Fault.Backend("build must not dispatch"))
  }

  test("building a kernel reports the program's compile fault without dispatching") {
    val built   = AtomicReference(Vec.empty[String])
    val backend = ProgramBackend(BuildingProgram(built))
    Using.resource(ExecutionSession(List(backend), layout = AddressLayout.Host)) { service =>
      val program = service.load(encoding, Vec[Byte](1)).toOption.get
      assertEquals(service.build(program, "fine"), Right(()))
      assertEquals(service.build(program, "broken"), Left(ExecutionFailure.InvalidProgram("cannot compile")))
      assertEquals(built.get(), Vec("fine", "broken"))
      service.build(ProgramId(99L), "fine") match {
        case Left(ExecutionFailure.NotFound(_)) => ()
        case other                              => fail(s"unexpected $other")
      }
    }
  }

  test("host transfer requirements follow allocation registration and release") {
    val observed = AtomicBoolean()
    Using.resource(ExecutionSession(
      List(TestBackend((_, memory, _) => Right(observed.set(memory.defersHostReads)))),
      layout = AddressLayout.Host
    )) {
      service =>
        val device                         = service.registerAllocation(8).toOption.get
        val program                        = service.load(encoding, Vec[Byte](1)).toOption.get
        val probe                          = task("probe", KernelTask.Argument.Memory(device, 0L))
        def check(expected: Boolean): Unit = {
          val completion = service.launch(program, probe).toOption.get
          assertEquals(service.awaitCompletion(completion), Right(()))
          assertEquals(observed.get(), expected)
          assertEquals(service.releaseCompletion(completion), Right(()))
        }
        check(false)
        val host = service.registerAllocation(8).toOption.get
        assertEquals(service.registerAllocationAddress(host, GuestAddress(0x1000L), hostBacked = true), Right(()))
        check(true)
        assert(service.registerAllocationAddress(host, GuestAddress(0x1000L), hostBacked = false).isLeft)
        check(true)
        val secondHost = service.registerAllocation(8).toOption.get
        assertEquals(service.registerAllocationAddress(secondHost, GuestAddress(0x2000L), hostBacked = true), Right(()))
        check(true)
        assertEquals(service.releaseAllocation(host), Right(()))
        check(true)
        assertEquals(service.releaseAllocation(secondHost), Right(()))
        check(false)
        assertEquals(service.enableHostMemory(), Right(()))
        check(true)
    }
  }

  test("image specialization delegates to the configured specializer and fails without one") {
    val unavailable = Left(ExecutionFailure.InvalidRequest("image specialization is unavailable"))
    Using.resource(ExecutionSession(List.empty, layout = AddressLayout.Host)) { service =>
      assertEquals(service.describeSpecialization(Vec.empty), unavailable)
      assertEquals(service.specializeImage(Vec.empty, Vec.empty), unavailable)
      assertEquals(service.linkImages(Vec.empty), unavailable)
    }
    val image     = Vec[Byte](1, 2, 3)
    val constants = Vec(SpecializationConstant(Binary32(7L), Vec[Byte](9)))
    object Specializer extends Backend.Specialization {
      override def describe(input: Vec[Byte]): Either[Fault, Vec[SpecializationInfo]] =
        Either.cond(input == image, Vec(SpecializationInfo(Binary32(7L), 1)), Fault.InvalidRequest("image"))
      override def specialize(input: Vec[Byte], supplied: Vec[SpecializationConstant]): Either[Fault, Vec[Byte]] =
        Either.cond(
          input == image && supplied == constants,
          input ++ supplied.head.value,
          Fault.InvalidRequest("image")
        )
      override def link(inputs: Vec[Vec[Byte]]): Either[Fault, Backend.LinkedImage] =
        Right(Backend.LinkedImage(inputs.flatten, Vec.empty))
    }
    Using.resource(ExecutionSession(List.empty, specialization = Some(Specializer), layout = AddressLayout.Host)) {
      service =>
        assertEquals(
          service.linkImages(Vec(LinkInput(image), LinkInput(Vec[Byte](4)))),
          Right(Backend.LinkedImage(Vec[Byte](1, 2, 3, 4), Vec.empty))
        )
        assertEquals(service.describeSpecialization(image), Right(Vec(SpecializationInfo(Binary32(7L), 1))))
        assertEquals(service.specializeImage(image, constants), Right(Vec[Byte](1, 2, 3, 9)))
        assertEquals(service.describeSpecialization(Vec.empty), Left(ExecutionFailure.InvalidRequest("image")))
    }
  }

  test("allocation address aliases are immutable and non-overlapping") {
    Using.resource(ExecutionSession(List.empty, layout = AddressLayout.Host)) { service =>
      val first  = service.registerAllocation(16).toOption.get
      val second = service.registerAllocation(16).toOption.get
      assertEquals(service.registerAllocationAddress(first, GuestAddress(0x1000L)), Right(()))
      assertEquals(service.registerAllocationAddress(first, GuestAddress(0x1000L)), Right(()))
      assert(service.registerAllocationAddress(first, GuestAddress(0x2000L)).isLeft)
      assert(service.registerAllocationAddress(second, GuestAddress(0x1008L)).isLeft)
      assertEquals(service.registerAllocationAddress(second, GuestAddress(0x2000L)), Right(()))
    }
  }

  for ((name, size, secondOffset) <- List(("an unrelated allocation", 8, None), ("a disjoint range", 256, Some(128L))))
    test(s"an atomic update does not block writes to $name") {
      Using.resource(ExecutionSession(List(TestBackend()), layout = AddressLayout.Host)) { service =>
        val first   = service.registerAllocation(size.toLong.unsafe[Long > 0]).toOption.get
        val second  = if (secondOffset.isEmpty) service.registerAllocation(8).toOption.get else first
        val offset  = secondOffset.getOrElse(0L).unsafe[Long >= 0]
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        val written = CountDownLatch(1)
        val atomic  = FutureTask[Either[ExecutionFailure, Long]](() =>
          service.atomicModifyValue(AllocationScalar(first, 0L, 8)) { previous =>
            entered.countDown()
            if (!release.await(5L, TimeUnit.SECONDS)) throw IllegalStateException("atomic update was not released")
            previous + 1L
          }
        )
        val writer = FutureTask[Either[ExecutionFailure, Unit]] { () =>
          val result = service.writeValue(AllocationScalar(second, offset, 8), 42L)
          written.countDown()
          result
        }
        val atomicThread = Thread(atomic, "paused-allocation-atomic")
        val writeThread  = Thread(writer, "unrelated-allocation-write")
        atomicThread.start()
        val independent = try {
          assert(entered.await(5L, TimeUnit.SECONDS))
          writeThread.start()
          written.await(1L, TimeUnit.SECONDS)
        } finally release.countDown()
        assertEquals(atomic.get(5L, TimeUnit.SECONDS), Right(0L))
        assertEquals(writer.get(5L, TimeUnit.SECONDS), Right(()))
        atomicThread.join()
        writeThread.join()
        assertEquals(service.readValue(AllocationScalar(second, offset, 8)), Right(42L))
        assert(independent, "one allocation's atomic update held the session lock across an unrelated write")
      }
    }

  test("service translates API ownership into a VM task and records VM events") {
    val backend = TestBackend()
    Using.resource(ExecutionSession(List(backend), layout = AddressLayout.Host)) { service =>
      val allocation = service.registerAllocation(8).toOption.get
      val program    = service.load(encoding, Vec[Byte](1)).toOption.get
      val completion = service.launch(program, task("write", KernelTask.Argument.Memory(allocation, 2L))).toOption.get
      assertEquals(service.completion(completion), Right(CompletionStatus.Succeeded))
      assertEquals(service.read(AllocationRange(allocation, 2L, 1)), Right(Vec[Byte](42)))
      assertEquals(service.completionPrints(completion), Right("done 42"))
      assertEquals(
        service.completionDirtyRanges(id = completion, offset = 0, limit = ExecutionRPC.PageElements),
        Right(Vec(DirtyRange(allocation, 0L, 8)))
      )
    }
    assert(backend.programClosed.get())
  }

  test("sparse writeback pages preserve every written granule and exclude unwritten gaps") {
    val count   = ExecutionRPC.PageElements.raw + 3
    val granule = Completion.DirtyGranuleBytes.raw.toLong
    val pitch   = 2L * granule
    val backend = TestBackend((task, memory, _) =>
      task.arguments.headOption match {
        case Some(KernelTask.Argument.Memory(region, _, _)) =>
          (0 until count).foldLeft[Either[Fault, Unit]](Right(())) { (result, index) =>
            result.flatMap(_ => memory.write(region, (index.toLong * pitch).unsafe[Long >= 0], Vec[Byte](42)))
          }
        case _ => Left(Fault.InvalidRequest("memory argument is required"))
      }
    )
    Using.resource(ExecutionSession(List(backend), layout = AddressLayout.Host)) { service =>
      val allocation = service.registerAllocation((count * pitch).unsafe[Long > 0]).toOption.get
      val program    = service.load(encoding, Vec[Byte](1)).toOption.get
      val completion = service.launch(program, task("write", KernelTask.Argument.Memory(allocation, 0L))).toOption.get
      assertEquals(service.awaitCompletion(completion), Right(()))
      val first =
        service.completionDirtyRanges(id = completion, offset = 0, limit = ExecutionRPC.PageElements).toOption.get
      val second = service.completionDirtyRanges(
        id = completion,
        offset = ExecutionRPC.PageElements,
        limit = ExecutionRPC.PageElements
      ).toOption.get
      assertEquals(first.length, ExecutionRPC.PageElements.raw)
      assertEquals(second.length, 3)
      assertEquals(
        service.completionDirtyRanges(id = completion, offset = 0, limit = ExecutionRPC.PageElements),
        Right(first)
      )
      assertEquals(
        service.completionDirtyRanges(
          id = completion,
          offset = count.unsafe[Int >= 0],
          limit = ExecutionRPC.PageElements
        ),
        Right(Vec.empty[DirtyRange])
      )
      assertEquals(
        service.completionDirtyRanges(id = completion, offset = Int.MaxValue, limit = ExecutionRPC.PageElements),
        Right(Vec.empty[DirtyRange])
      )
      val ranges = first ++ second
      assertEquals(service.completionDirtyRanges(id = completion, offset = 1, limit = 2), Right(ranges.slice(1, 3)))
      assertEquals(
        service.completionDirtyRanges(id = completion, offset = (count - 1).unsafe[Int >= 0], limit = 2),
        Right(ranges.takeRight(1))
      )
      assertEquals(
        service.completionDirtyRanges(id = completion, offset = 1, limit = Int.MaxValue),
        Right(ranges.drop(1))
      )
      assertEquals(ranges.map(_.offset.raw), Vec.from(0 until count).map(_.toLong * pitch))
      assert(ranges.forall(range => range.allocation == allocation && range.size.raw.toLong == granule))
      val operation = ExecutionRPC.Operation.CompletionDirtyRanges(completion, 0)
      for (page <- Vec(first, second))
        assert(operation.replyCodec.encode(page, ExecutionRPC.Limits).isRight)
      for (index <- 0 until count) {
        val at = (index.toLong * pitch).unsafe[Long >= 0]
        assertEquals(service.read(AllocationRange(allocation, at, 1)), Right(Vec[Byte](42)))
        assertEquals(
          service.read(AllocationRange(allocation, (at.raw + granule).unsafe[Long >= 0], 1)),
          Right(Vec[Byte](0))
        )
      }
      assertEquals(service.releaseCompletion(completion), Right(()))
      assert(service.completionDirtyRanges(id = completion, offset = 0, limit = ExecutionRPC.PageElements).isLeft)
    }
  }

  test("parallel sparse writes and cross-stripe atomics publish every touched granule") {
    Using.resource(WorkerPool(4)) { workers =>
      val backend = TestBackend { (task, memory, _) =>
        val KernelTask.Argument.Memory(region, _, _) = task.arguments.head: @unchecked
        workers.parallelFor(128L) { index =>
          val offset = ((index.raw * 31L % 128L) * 16L).unsafe[Long >= 0]
          for {
            _ <- memory.writeValue(region, offset, index.raw + 1L, 8)
            _ <- memory.atomicModifyValue(region, 4095L, 8)(_ + 1L)
          } yield ()
        }
      }
      Using.resource(ExecutionSession(List(backend), layout = AddressLayout.Host)) { service =>
        val allocation = service.registerAllocation(8192).toOption.get
        val program    = service.load(encoding, Vec[Byte](1)).toOption.get
        val completion =
          service.launch(program, task("parallel", KernelTask.Argument.Memory(allocation, 0L))).toOption.get
        assertEquals(service.awaitCompletion(completion), Right(()))
        assertEquals(service.readValue(AllocationScalar(allocation, 4095L, 8)), Right(128L))
        assertEquals(
          service.completionDirtyRanges(id = completion, offset = 0, limit = ExecutionRPC.PageElements),
          Right(Vec(DirtyRange(allocation, 0L, 8192)))
        )
        (0 until 128).foreach { index =>
          val offset = ((index.toLong * 31L % 128L) * 16L).unsafe[Long >= 0]
          assertEquals(service.readValue(AllocationScalar(allocation, offset, 8)), Right(index.toLong + 1L))
          assertEquals(
            service.readValue(AllocationScalar(allocation, (offset.raw + 8L).unsafe[Long >= 0], 8)),
            Right(0L)
          )
        }
      }
    }
  }

  test("pointer relocation metadata is paged without losing identities or offsets") {
    val count   = ExecutionRPC.PageElements.raw + 1
    val backend = TestBackend { (task, _, handler) =>
      val KernelTask.Argument.Memory(region, _, _) = task.arguments.head: @unchecked
      (0 until count).foldLeft[Either[Fault, Unit]](Right(())) { (result, index) =>
        result.flatMap(_ => handler(Event.PointerRelocation(region, (index.toLong * 16).unsafe[Long >= 0], region, 0L)))
      }
    }
    Using.resource(ExecutionSession(List(backend), layout = AddressLayout.Host)) { session =>
      val allocation = session.registerAllocation((count * 16).toLong.unsafe[Long > 0]).toOption.get
      val program    = session.load(encoding, Vec[Byte](1)).toOption.get
      val completion = session.launch(program, task("write", KernelTask.Argument.Memory(allocation, 0L))).toOption.get
      assertEquals(session.awaitCompletion(completion), Right(()))
      val first =
        session.completionPointerRelocations(id = completion, offset = 0, limit = ExecutionRPC.PageElements)
          .toOption.get
      val second = session.completionPointerRelocations(
        id = completion,
        offset = ExecutionRPC.PageElements,
        limit = ExecutionRPC.PageElements
      ).toOption.get
      assertEquals(first.size, ExecutionRPC.PageElements.raw)
      assertEquals(second.size, 1)
      assertEquals(
        session.completionPointerRelocations(id = completion, offset = 0, limit = ExecutionRPC.PageElements),
        Right(first)
      )
      assertEquals((first ++ second).map(_.sourceOffset.raw), Vec.tabulate(count)(_.toLong * 16))
      assertEquals(
        session.completionPointerRelocations(id = completion, offset = 1, limit = 2),
        Right(first.slice(1, 3))
      )
      assertEquals(
        session.completionPointerRelocations(id = completion, offset = (count - 1).unsafe[Int >= 0], limit = 2),
        Right(second)
      )
      assertEquals(
        session.completionPointerRelocations(id = completion, offset = 1, limit = Int.MaxValue),
        Right((first ++ second).drop(1))
      )
      assert((first ++ second).forall(value =>
        value.source == KernelTask.RelocationSource.Memory(allocation) &&
          value.target == allocation && value.targetOffset == 0L
      ))
      for (page <- Vec(first, second))
        assert(
          ExecutionRPC.Operation.CompletionPointerRelocations(completion, 0).replyCodec
            .encode(page, ExecutionRPC.Limits).isRight
        )
      for (offset <- Vec(count.unsafe[Int >= 0], Int.MaxValue.unsafe[Int >= 0]))
        assertEquals(
          session.completionPointerRelocations(id = completion, offset = offset, limit = ExecutionRPC.PageElements),
          Right(Vec.empty[KernelTask.PointerRelocation])
        )
      assertEquals(session.releaseCompletion(completion), Right(()))
      assert(
        session.completionPointerRelocations(id = completion, offset = 0, limit = ExecutionRPC.PageElements).isLeft
      )
    }
  }

  test("unloading retains bound allocations until backend close finishes, including failed close") {
    for (failClose <- List(false, true)) {
      val entered = CountDownLatch(1)
      val release = CountDownLatch(1)
      class ClosingProgram extends Program(AtomicBoolean()) {
        override def global(name: NonEmpty[String]): Either[Fault, ProgramGlobal] =
          ProgramGlobal.validated(8L, Vec.empty).left.map(Fault.InvalidRequest(_))
        override def bindGlobal(name: NonEmpty[String], binding: GlobalBinding, memory: AddressSpace)
            : Either[Fault, Unit]  = Right(())
        override def close(): Unit = {
          entered.countDown()
          if (!release.await(5, TimeUnit.SECONDS)) throw IllegalStateException("backend close was not released")
          if (failClose) throw IllegalStateException("close failed")
        }
      }
      Using.resource(ExecutionSession(List(ProgramBackend(ClosingProgram())), layout = AddressLayout.Host)) { session =>
        val allocation = session.registerAllocation(8).toOption.get
        val program    = session.load(encoding, Vec[Byte](1)).toOption.get
        assertEquals(session.bindGlobal(program, "global", allocation, 0L), Right(()))
        val unloading = FutureTask(() => Try(session.unload(program)))
        val worker    = Thread(unloading)
        worker.start()
        try {
          assert(entered.await(5, TimeUnit.SECONDS), "backend close did not start")
          assert(session.symbols(program).isLeft, "unloading program remained visible")
          assert(session.releaseAllocation(allocation).isLeft, "allocation escaped backend close")
        } finally {
          release.countDown()
          worker.join(5000L)
        }
        val result = unloading.get(5, TimeUnit.SECONDS)
        assertEquals(result.isFailure, failClose, result.toString)
        if (!failClose) assertEquals(result.get, Right(()))
        assertEquals(session.releaseAllocation(allocation), Right(()))
      }
    }
  }

  test("acknowledged host fences wake polling reads from another worker") {
    Using.resource(WorkerPool(2)) { workers =>
      val backend = TestBackend { (_, memory, _) =>
        val staged = CountDownLatch(1)
        workers.parallelFor(2L) { lane =>
          if (lane == 0) {
            assertEquals(memory.readDeferred(GuestAddress(0x1000L), 4, AddressSpace.Now), Left(AddressSpace.Pending))
            staged.countDown()
            memory.flushHostReads()
          } else {
            if (!staged.await(5, TimeUnit.SECONDS)) throw IllegalStateException("host read was not staged")
            memory.fenceHostMemory()
          }
        }
      }
      Using.resource(pooled(workers, backend)) { service =>
        assertEquals(service.enableHostMemory(), Right(()))
        val program = service.load(encoding, Vec[Byte](1)).toOption.get
        val pump    = FutureTask[Unit](() =>
          (0 until 512).foreach { _ =>
            val completion = service.launch(program, task("read-and-fence")).toOption.get
            @annotation.tailrec
            def poll(): Unit = {
              val batch = service.pollHostMemory(completion).fold(error => fail(error.message), identity)
              batch.sync.foreach(sync => assertEquals(service.supplyHostSync(completion, sync.ticket, 0L), Right(())))
              if (batch.reads.nonEmpty)
                assertEquals(
                  service.supplyHostMemory(
                    completion,
                    batch.reads.map(range => HostMemoryBytes(range.address, Vec.fill(range.size.toIntExact)(1.toByte)))
                  ),
                  Right(())
                )
              if (!batch.completed) poll()
            }
            poll()
            assertEquals(service.releaseCompletion(completion), Right(()))
          }
        )
        val thread = Thread(pump, "host-fence-read-regression")
        thread.setDaemon(true)
        thread.start()
        try pump.get(15, TimeUnit.SECONDS)
        finally {
          service.close()
          thread.join(5000)
        }
      }
    }
  }

  for (sync <- List(false, true)) test(s"closing a session cancels pending host memory and queued work, fence=$sync") {
    val finished = CountDownLatch(1)
    val disposed = CountDownLatch(1)
    class WaitingProgram extends Program(AtomicBoolean()) {
      override def execute(task: KernelTask, context: TaskContext): Either[Fault, Unit] =
        try
          if (sync) context.memory.fenceHostMemory()
          else {
            assertEquals(
              context.memory.readDeferred(GuestAddress(0x1000L), 4, AddressSpace.Now),
              Left(AddressSpace.Pending)
            )
            context.memory.flushHostReads()
          }
        finally finished.countDown()
      override def close(): Unit = disposed.countDown()
    }
    Using.resource(WorkerPool(1)) { workers =>
      Using.resource(pooled(workers, ProgramBackend(WaitingProgram()))) { service =>
        assertEquals(service.enableHostMemory(), Right(()))
        val allocation = service.registerAllocation(8).toOption.get
        val program    = service.load(encoding, Vec[Byte](1)).toOption.get
        val waiting    = task("wait", KernelTask.Argument.Memory(allocation, 0L))
        val first      = service.launch(program, waiting).toOption.get
        val batch      = service.pollHostMemory(first).toOption.get
        assertEquals(batch.sync.nonEmpty, sync)
        assertEquals(batch.reads.nonEmpty, !sync)
        val queued = service.launch(program, waiting).toOption.get
        assert(service.releaseAllocation(allocation).isLeft)
        assert(service.unload(program).isLeft)
        assert(service.releaseCompletion(first).isLeft)
        service.close()
        assert(finished.await(5, TimeUnit.SECONDS), "host-memory waiter survived session close")
        assert(disposed.await(5, TimeUnit.SECONDS), "program outlived cancelled dispatches")
        assert(service.awaitCompletion(first).isLeft)
        assert(service.awaitCompletion(queued).isLeft)
        assert(service.supplyHostMemory(first, Vec.empty).isLeft)
      }
    }
  }

  test("argument buffers reject missing allocations and out-of-bounds kernel blocks before dispatch") {
    Using.resource(ExecutionSession(List(TestBackend()), layout = AddressLayout.Host)) { service =>
      val allocation = service.registerAllocation(16).toOption.get
      val program    = service.load(encoding, Vec[Byte](1)).toOption.get
      val retired    = service.registerAllocation(16).toOption.get
      assertEquals(service.releaseAllocation(retired), Right(()))
      val invalid = Vec(
        KernelTask.ArgumentBuffer(retired, 0L),
        KernelTask.ArgumentBuffer(allocation, 16L),
        KernelTask.ArgumentBuffer(allocation, 9L)
      )
      for (buffer <- invalid) {
        val task = KernelTask.validated(
          kernelName = "write",
          groupSize = LaunchGeometry.Dimensions.One,
          groupCount = LaunchGeometry.Dimensions.One,
          arguments = Vec.empty,
          argumentBuffer = Some(buffer)
        ).toOption.get
        assert(service.launch(program, task).isLeft, s"accepted invalid buffer $buffer")
      }
      assertEquals(service.releaseAllocation(allocation), Right(()))
    }
  }

  private val unresolvedPointer = 0x7f405e98b490L

  private def launchWithUnresolvedPointer(execute: (GuestAddress, AddressSpace) => Either[Fault, Unit])
      : Either[ExecutionFailure, Unit] = {
    val backend = TestBackend { (task, memory, _) =>
      val buffer = task.argumentBuffer.get
      memory.read(buffer.region, buffer.offset, 8).flatMap { bytes =>
        val bits = LittleEndian.decode(bytes, 0, 8)
        if (bits != unresolvedPointer) Left(Fault.Backend(s"kernel saw pointer bits $bits"))
        else execute(GuestAddress(bits), memory)
      }
    }
    Using.resource(ExecutionSession(List(backend), layout = AddressLayout.Host)) { service =>
      val allocation = service.registerAllocation(16).toOption.get
      assertEquals(service.write(allocation, 0L, LittleEndian.toVec(unresolvedPointer, 8)), Right(()))
      val program = service.load(encoding, Vec[Byte](1)).toOption.get
      val launch  = KernelTask.validated(
        kernelName = "write",
        groupSize = LaunchGeometry.Dimensions.One,
        groupCount = LaunchGeometry.Dimensions.One,
        arguments = Vec.empty,
        argumentBuffer = Some(KernelTask.ArgumentBuffer(allocation, 0L))
      ).toOption.get
      service.launch(program, launch).flatMap(service.awaitCompletion)
    }
  }

  test("an unresolved pointer argument that the kernel only compares launches with its bits intact") {
    assertEquals(launchWithUnresolvedPointer((_, _) => Right(())), Right(()))
  }

  private def assertFaultsAt(result: Either[ExecutionFailure, Unit]): Unit = result match {
    case Left(ExecutionFailure.IllegalAddress(message)) =>
      assert(message.contains(GuestAddress(unresolvedPointer).show), message)
    case other => fail(s"expected a memory fault, got $other")
  }

  test("a load through an unresolved pointer argument faults at the access and names the address") {
    assertFaultsAt(launchWithUnresolvedPointer((address, memory) => memory.read(address, 4).map(_ => ())))
  }

  test("a store through an unresolved pointer argument faults at the access and names the address") {
    assertFaultsAt(launchWithUnresolvedPointer((address, memory) => memory.write(address, Vec[Byte](1))))
  }

  test("no host user-space address resolves to session memory") {
    val backend = TestBackend { (task, memory, _) =>
      val start = task.arguments.headOption match {
        case Some(KernelTask.Argument.Memory(region, _, _)) => memory.address(region, 0L)
        case _                                              => Left(Fault.InvalidRequest("memory argument is required"))
      }
      start.flatMap { address =>
        if (!HostAddresses.guestOnly(address.raw)) Left(Fault.Backend(s"allocation at ${address.show}"))
        else
          HostAddresses.Samples.collectFirst {
            case sample
                if memory.read(GuestAddress(sample), 1).isRight ||
                  memory.write(GuestAddress(sample), Vec[Byte](1)).isRight =>
              Fault.Backend(s"host address 0x${sample.toHexString} resolved")
          }.toLeft(())
      }
    }
    Using.resource(ExecutionSession(List(backend), layout = AddressLayout.Host)) { service =>
      val allocation = service.registerAllocation(64).toOption.get
      val program    = service.load(encoding, Vec[Byte](1)).toOption.get
      val launched   = service.launch(program, task("write", KernelTask.Argument.Memory(allocation, 0L))).toOption.get
      assertEquals(service.awaitCompletion(launched), Right(()))
    }
  }

  test("released allocation windows are reused once the session has no fresh ones") {
    val capacity = (AddressLayout.AllocationLimit - AddressLayout.AllocationBase) / AddressLayout.AllocationStride
    Using.resource(ExecutionSession(List(TestBackend()), layout = AddressLayout.Host)) { service =>
      val ids = Vector.fill(capacity.toInt)(service.registerAllocation(1).toOption.get)
      assert(service.registerAllocation(1).isLeft, "session handed out more windows than the layout holds")
      assertEquals(service.releaseAllocation(ids(7)), Right(()))
      assertEquals(service.releaseAllocation(ids(3)), Right(()))
      val reused = Vector(service.registerAllocation(1), service.registerAllocation(1))
      assertEquals(reused.flatMap(_.toOption).toSet, Set(ids(7), ids(3)))
      assert(service.registerAllocation(1).isLeft, "session handed out more windows than were released")
    }
  }

  test("imported allocations reuse released windows once the session has no fresh ones") {
    val exports = IpcExports(7L)
    Using.resources(
      ExecutionSession(backends = List(TestBackend()), ipc = exports, layout = AddressLayout.Host),
      ExecutionSession(
        backends = List(TestBackend()),
        ipc = exports,
        allocationWindows = Some(2),
        layout = AddressLayout.Host
      )
    ) { (owner, importer) =>
      val id     = owner.registerAllocation(16L.unsafe[Long > 0]).toOption.get
      val handle = owner.exportAllocation(id).toOption.get
      val first  = importer.importAllocation(handle).toOption.get
      val second = importer.importAllocation(handle).toOption.get
      assert(importer.importAllocation(handle).isLeft, "session handed out more windows than the layout holds")
      assertEquals(importer.closeImportedAllocation(first.allocation), Right(()))
      assertEquals(importer.importAllocation(handle).map(_.allocation), Right(first.allocation))
      assertEquals(importer.closeImportedAllocation(second.allocation), Right(()))
      assertEquals(importer.importAllocation(handle).map(_.allocation), Right(second.allocation))
    }
  }

  test("a program that uses no code window does not consume one") {
    Using.resource(ExecutionSession(List(TestBackend()), programWindows = Some(2), layout = AddressLayout.Host)) {
      service =>
        val programs = Vector.fill(3)(service.load(encoding, Vec.empty).toOption.get)
        assertEquals(programs.map(_.raw), Vector(1L, 2L, 3L))
    }
  }

  test("programs that use code windows reuse released ones while their identities stay unique") {
    val bound   = mutable.ArrayBuffer.empty[ProgramWindow]
    val backend = new Backend {
      override val format: ProgramFormat                                  = ExecutionSessionSuite.this.encoding.format
      override def load(image: Vec[Byte]): Either[Fault, Backend.Program] = Right(new Backend.Program {
        override def usesCodeWindow: Boolean                = true
        override def symbols: Either[Fault, ProgramSymbols] = Right(ProgramSymbols(Vec.empty, Vec.empty))
        override def kernel(name: NonEmpty[String]): Either[Fault, KernelMetadata] =
          KernelMetadata.validated(0, 0, Vec.empty).left.map(Fault.InvalidRequest(_))
        override def bindCodeWindow(
            window: ProgramWindow,
            layout: AddressLayout.ReservedLayout
        ): Either[Fault, Unit] = {
          bound += window
          Right(())
        }
        override def execute(task: KernelTask, context: TaskContext): Either[Fault, Unit] = Right(())
      })
    }
    Using.resource(ExecutionSession(List(backend), programWindows = Some(2), layout = AddressLayout.Host)) { service =>
      val first  = service.load(encoding, Vec[Byte](1)).toOption.get
      val second = service.load(encoding, Vec[Byte](2)).toOption.get
      service.load(encoding, Vec[Byte](3)) match {
        case Left(ExecutionFailure.OutOfResources(detail)) =>
          assert(detail.raw.contains("2 program windows"), detail.raw)
        case other => fail(s"expected out of resources, got $other")
      }
      assertEquals(service.unload(first), Right(()))
      val third = service.load(encoding, Vec[Byte](3)).toOption.get
      assert(third.raw > second.raw)
      assertEquals(Set(first.raw, second.raw, third.raw).size, 3)
      assertEquals(bound.map(_.raw).toVector, Vector(1L, 2L, 1L))
    }
  }

  test("the layout's program window count is the session's limit") {
    val capacity = ((AddressLayout.ProgramLimit - AddressLayout.ProgramBase) / AddressLayout.ProgramStride) - 1L
    Using.resource(ExecutionSession(List(TestBackend(usesWindow = true)), layout = AddressLayout.Host)) { service =>
      val ids = Vector.fill(capacity.toInt)(service.load(encoding, Vec.empty).toOption.get)
      service.load(encoding, Vec.empty) match {
        case Left(ExecutionFailure.OutOfResources(detail)) =>
          assertEquals(detail.raw, s"session exhausted its $capacity program windows")
        case other => fail(s"expected out of resources, got $other")
      }
      assertEquals(service.unload(ids(7)), Right(()))
      val reused = service.load(encoding, Vec.empty).toOption.get
      assert(reused.raw > ids.last.raw)
      assert(service.load(encoding, Vec.empty).isLeft)
    }
  }

  test("a session's guest windows follow its layout, not the host's") {
    val foreign  = AddressLayout.all.find(_.base != AddressLayout.Host.base).get
    val observed = mutable.ArrayBuffer.empty[(AddressLayout.ReservedLayout, Long)]
    val bound    = mutable.ArrayBuffer.empty[(ProgramWindow, AddressLayout.ReservedLayout)]
    val backend  = new Backend {
      override val format: ProgramFormat                                  = ExecutionSessionSuite.this.encoding.format
      override def load(image: Vec[Byte]): Either[Fault, Backend.Program] = Right(new Backend.Program {
        override def usesCodeWindow: Boolean                = true
        override def symbols: Either[Fault, ProgramSymbols] = Right(ProgramSymbols(Vec.empty, Vec.empty))
        override def kernel(name: NonEmpty[String]): Either[Fault, KernelMetadata] =
          KernelMetadata.validated(
            8,
            1,
            Vec(KernelMetadata.Parameter(8, 0, KernelMetadata.ParameterKind.Allocation, false))
          ).left.map(Fault.InvalidRequest(_))
        override def bindCodeWindow(
            window: ProgramWindow,
            layout: AddressLayout.ReservedLayout
        ): Either[Fault, Unit] = {
          bound += (window -> layout)
          Right(())
        }
        override def execute(task: KernelTask, context: TaskContext): Either[Fault, Unit] = {
          val address = context.memory.address(AllocationId(1L), 0L).toOption.map(_.raw).getOrElse(-1L)
          observed += (context.layout -> address)
          Right(())
        }
      })
    }
    Using.resource(ExecutionSession(List(backend), layout = foreign)) { service =>
      val program = service.load(encoding, Vec[Byte](1)).toOption.get
      assertEquals(service.registerAllocation(8L.unsafe[Long > 0]).isRight, true)
      val completion = service.launch(
        program,
        task("kernel", KernelTask.Argument.Memory(AllocationId(1L), 0L, Some(8)))
      ).toOption.get
      assertEquals(service.awaitCompletion(completion), Right(()))
      assertEquals(bound.toVector, Vector(ProgramWindow(1L) -> foreign))
      assertEquals(observed.toVector, Vector(foreign -> foreign.allocationBase))
    }
  }

  test("descriptor slots without a binding are rejected before dispatch") {
    val invoked = AtomicBoolean()
    val backend = TestBackend { (_, _, _) =>
      invoked.set(true)
      Right(())
    }
    Using.resource(ExecutionSession(List(backend), layout = AddressLayout.Host)) { service =>
      val program = service.load(encoding, Vec[Byte](1)).toOption.get
      assertEquals(
        service.launch(program, task("write", KernelTask.Argument.Local(8L), KernelTask.Argument.Descriptor)),
        Left(ExecutionFailure.InvalidRequest("kernel argument 1 has no descriptor binding"))
      )
      assert(!invoked.get())
    }
  }

  for (bufferBacked <- Vec(false, true))
    test(s"dispatch retains argument allocation (buffer=$bufferBacked) while unrelated addresses can be reused") {
      val entered = CountDownLatch(1)
      val release = CountDownLatch(1)
      val backend = TestBackend { (task, memory, handler) =>
        entered.countDown()
        if (!release.await(5, TimeUnit.SECONDS)) Left(Fault.Backend("dispatch release timed out"))
        else task.argumentBuffer match {
          case None         => writeFirstArgument(task, memory, handler)
          case Some(buffer) => memory.write(buffer.region, buffer.offset, Vec[Byte](42))
        }
      }
      Using.resource(WorkerPool(1)) { workers =>
        Using.resource(pooled(workers, backend)) { service =>
          val used    = service.registerAllocation(16).toOption.get
          val unused  = service.registerAllocation(8).toOption.get
          val address = GuestAddress(4096L)
          assertEquals(service.registerAllocationAddress(unused, address), Right(()))
          val program = service.load(encoding, Vec[Byte](1)).toOption.get
          val task    = KernelTask.validated(
            kernelName = "write",
            groupSize = LaunchGeometry.Dimensions.One,
            groupCount = LaunchGeometry.Dimensions.One,
            arguments = if (bufferBacked) Vec.empty else Vec(KernelTask.Argument.Memory(used, 8L)),
            argumentBuffer = Option.when(bufferBacked)(KernelTask.ArgumentBuffer(used, 8L))
          ).toOption.get
          val completion = service.launch(program, task).toOption.get
          try {
            assert(entered.await(5, TimeUnit.SECONDS))
            assert(service.releaseAllocation(used).isLeft)
            assertEquals(service.releaseAllocation(unused), Right(()))
            val replacement = service.registerAllocation(8).toOption.get
            assertEquals(service.registerAllocationAddress(replacement, address), Right(()))
          } finally release.countDown()
          assertEquals(service.awaitCompletion(completion), Right(()))
          assertEquals(service.read(AllocationRange(used, 8L, 1)), Right(Vec[Byte](42)))
          assertEquals(service.releaseCompletion(completion), Right(()))
          assertEquals(service.releaseAllocation(used), Right(()))
        }
      }
    }

  test("independent dispatches can rendezvous before either completes") {
    val entered = CountDownLatch(2)
    val release = CountDownLatch(1)
    val backend = TestBackend { (_, _, _) =>
      entered.countDown()
      if (release.await(5, TimeUnit.SECONDS)) Right(()) else Left(Fault.Backend("rendezvous timed out"))
    }
    Using.resource(WorkerPool(2)) { workers =>
      Using.resource(pooled(workers, backend)) { service =>
        val program    = service.load(encoding, Vec[Byte](1)).toOption.get
        val first      = service.launch(program, task("rendezvous")).toOption.get
        val second     = service.launch(program, task("rendezvous")).toOption.get
        val concurrent = entered.await(1, TimeUnit.SECONDS)
        val retained   = service.unload(program).isLeft
        release.countDown()
        assertEquals(service.awaitCompletion(first), Right(()))
        assertEquals(service.awaitCompletion(second), Right(()))
        assert(retained, "program retired while dispatches were running")
        assert(concurrent, "one dispatch prevented the other from entering execution")
      }
    }
  }

  test("overlapping dispatches keep host read replies and cached bytes separate") {
    val firstRead = CountDownLatch(1)
    val release   = CountDownLatch(1)
    val backend   = TestBackend { (_, memory, handler) =>
      memory.awaitRead(memory.readDeferred(GuestAddress(0x1000L), 1, _)).flatMap { _ =>
        firstRead.countDown()
        if (!release.await(5, TimeUnit.SECONDS)) Left(Fault.Cancelled)
        else
          memory.read(GuestAddress(0x1000L), 1).flatMap(bytes => handler(Event.Print(bytes.head.toString, Vec.empty)))
      }
    }
    Using.resource(WorkerPool(2)) { workers =>
      Using.resource(pooled(workers, backend)) { service =>
        assertEquals(service.enableHostMemory(), Right(()))
        val program = service.load(encoding, Vec[Byte](1)).toOption.get
        val first   = service.launch(program, task("isolate")).toOption.get
        val initial = service.pollHostMemory(first).toOption.get
        assertEquals(initial.reads.size, 1)
        assertEquals(
          service.supplyHostMemory(first, Vec(HostMemoryBytes(GuestAddress(0x1000L), Vec[Byte](11)))),
          Right(())
        )
        assert(firstRead.await(2, TimeUnit.SECONDS))
        val second  = service.launch(program, task("isolate")).toOption.get
        val polling = FutureTask(() => service.pollHostMemory(second))
        val pump    = Thread(polling, "gemstone-isolation-test")
        pump.start()
        try {
          val batch = polling.get(2, TimeUnit.SECONDS).toOption.get
          assertEquals(batch.reads.size, 1)
          assertEquals(
            service.supplyHostMemory(second, Vec(HostMemoryBytes(GuestAddress(0x1000L), Vec[Byte](22)))),
            Right(())
          )
        } finally release.countDown()
        assertEquals(service.awaitCompletion(first), Right(()))
        assertEquals(service.awaitCompletion(second), Right(()))
        pump.join(5000)
        assertEquals(service.completionPrints(first), Right("11"))
        assertEquals(service.completionPrints(second), Right("22"))
      }
    }
  }

  @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
  private def coherentLoad(memory: AddressSpace, address: GuestAddress, size: Int in 1 ~ 8): Either[Fault, Long] = {
    val into = LongRef(0L)
    memory.readCoherentValueInto(address, size, into) match {
      case null         => Right(into.elem)
      case fault: Fault => Left(fault)
    }
  }

  test("a coherent load of host memory observes the host value through a native atomic") {
    val backend = TestBackend { (_, memory, handler) =>
      coherentLoad(memory, GuestAddress(0x1000L), 4).flatMap(value => handler(Event.Print(value.toString, Vec.empty)))
    }
    Using.resource(WorkerPool(1)) { workers =>
      Using.resource(pooled(workers, backend)) { service =>
        assertEquals(service.enableHostMemory(), Right(()))
        val program    = service.load(encoding, Vec[Byte](1)).toOption.get
        val completion = service.launch(program, task("coherent-host")).toOption.get
        @annotation.tailrec
        def poll(): Unit = {
          val batch = service.pollHostMemory(completion).fold(error => fail(error.message), identity)
          batch.sync.foreach { sync =>
            assert(sync.atomic.exists(atom => atom.address == GuestAddress(0x1000L) && atom.size == 4))
            assertEquals(service.supplyHostSync(completion, sync.ticket, 7L), Right(()))
          }
          if (!batch.completed) poll()
        }
        poll()
        assertEquals(service.awaitCompletion(completion), Right(()))
        assertEquals(service.completionPrints(completion), Right("7"))
      }
    }
  }

  test("a coherent load of device memory acquires, so host bytes cached before it are requested again") {
    val backend = TestBackend { (task, memory, handler) =>
      task.arguments.headOption match {
        case Some(KernelTask.Argument.Memory(region, offset, _)) =>
          val host = GuestAddress(0x1000L)
          for {
            first  <- memory.awaitRead(memory.readDeferred(host, 1, _))
            cached <- memory.read(host, 1)
            _      <- coherentLoad(memory, memory.address(region, offset).toOption.get, 4)
            second <- memory.awaitRead(memory.readDeferred(host, 1, _))
            _      <- handler(Event.Print(s"${first.head} ${cached.head} ${second.head}", Vec.empty))
          } yield ()
        case _ => Left(Fault.InvalidRequest("memory argument is required"))
      }
    }
    Using.resource(WorkerPool(1)) { workers =>
      Using.resource(pooled(workers, backend)) { service =>
        assertEquals(service.enableHostMemory(), Right(()))
        val allocation = service.registerAllocation(8).toOption.get
        val program    = service.load(encoding, Vec[Byte](1)).toOption.get
        val completion = service.launch(program, task("coherent-acquire", KernelTask.Argument.Memory(allocation, 0L)))
          .toOption.get
        @annotation.tailrec
        def poll(next: Int): Unit = {
          val batch = service.pollHostMemory(completion).fold(error => fail(error.message), identity)
          batch.sync.foreach(sync => assertEquals(service.supplyHostSync(completion, sync.ticket, 0L), Right(())))
          if (batch.reads.nonEmpty)
            assertEquals(
              service.supplyHostMemory(
                completion,
                batch.reads.map(range => HostMemoryBytes(range.address, Vec.fill(range.size.toIntExact)(next.toByte)))
              ),
              Right(())
            )
          if (!batch.completed) poll(if (batch.reads.nonEmpty) next + 11 else next)
        }
        poll(11)
        assertEquals(service.awaitCompletion(completion), Right(()))
        assertEquals(service.completionPrints(completion), Right("11 11 22"))
      }
    }
  }

  test("a store to bytes another worker is waiting to read wakes that worker") {
    Using.resource(WorkerPool(2)) { workers =>
      val staged  = CountDownLatch(1)
      val backend = TestBackend { (_, memory, _) =>
        workers.parallelFor(2L) { lane =>
          if (lane == 0) {
            assertEquals(memory.readDeferred(GuestAddress(0x1000L), 1, AddressSpace.Now), Left(AddressSpace.Pending))
            staged.countDown()
            memory.flushHostReads()
          } else if (!staged.await(5, TimeUnit.SECONDS)) Left(Fault.Cancelled)
          else { Thread.sleep(200); memory.write(GuestAddress(0x1000L), Vec[Byte](5)) }
        }
      }
      Using.resource(pooled(workers, backend)) { service =>
        assertEquals(service.enableHostMemory(), Right(()))
        val program    = service.load(encoding, Vec[Byte](1)).toOption.get
        val completion = service.launch(program, task("store-wakes-reader")).toOption.get
        val pump       = FutureTask[Unit] { () =>
          @annotation.tailrec
          def poll(): Unit = {
            val batch = service.pollHostMemory(completion).fold(error => fail(error.message), identity)
            batch.sync.foreach(sync => assertEquals(service.supplyHostSync(completion, sync.ticket, 0L), Right(())))
            if (!batch.completed) poll()
          }
          poll()
        }
        val thread = Thread(pump, "store-wakes-reader-pump")
        thread.setDaemon(true)
        thread.start()
        try pump.get(15, TimeUnit.SECONDS)
        finally {
          service.close()
          thread.join(TimeUnit.SECONDS.toMillis(15))
        }
      }
    }
  }

  private def exchanging(lanes: Int, backend: Backend)(
      client: (ExecutionSession, CompletionId) => Unit
  ): Unit =
    Using.resource(WorkerPool(lanes.refine[Int > 0].toOption.get)) { workers =>
      Using.resource(pooled(workers, backend)) { service =>
        assertEquals(service.enableHostMemory(), Right(()))
        val program    = service.load(encoding, Vec[Byte](1)).toOption.get
        val completion = service.launch(program, task("exchange")).toOption.get
        client(service, completion)
      }
    }

  private def polling(service: ExecutionSession, completion: CompletionId) = {
    val polled = FutureTask(() => service.pollHostMemory(completion).fold(error => fail(error.message), identity))
    val thread = Thread(polled, "gemstone-exchange-poll")
    thread.setDaemon(true)
    thread.start()
    polled
  }

  private def next(service: ExecutionSession, completion: CompletionId): HostMemoryBatch =
    polling(service, completion).get(5, TimeUnit.SECONDS)

  private def reply(batch: HostMemoryBatch, value: Byte): Vec[HostMemoryBytes] =
    batch.reads.map(range => HostMemoryBytes(range.address, Vec.fill(range.size.toIntExact)(value)))

  @annotation.tailrec
  private def drain(service: ExecutionSession, completion: CompletionId): Unit = {
    val batch = next(service, completion)
    batch.sync.foreach(sync => assertEquals(service.supplyHostSync(completion, sync.ticket, 0L), Right(())))
    if (batch.reads.nonEmpty) assertEquals(service.supplyHostMemory(completion, reply(batch, 1)), Right(()))
    if (!batch.completed) drain(service, completion)
  }

  test("a poll waits for the outstanding read batch, and a rejected reply releases it") {
    val backend = TestBackend { (_, memory, _) =>
      memory.awaitRead(memory.readDeferred(GuestAddress(0x1000L), 4, _)).map(_ => ())
    }
    exchanging(1, backend) { (service, completion) =>
      val first  = next(service, completion)
      val second = polling(service, completion)
      intercept[TimeoutException](second.get(200, TimeUnit.MILLISECONDS))
      assert(service.supplyHostMemory(completion, Vec(HostMemoryBytes(GuestAddress(0x200000L), Vec[Byte](9)))).isLeft)
      val again = second.get(5, TimeUnit.SECONDS)
      assertEquals(again.reads, first.reads)
      assertEquals(service.supplyHostMemory(completion, reply(again, 1)), Right(()))
      drain(service, completion)
      assertEquals(service.awaitCompletion(completion), Right(()))
    }
  }

  test("a read reply that arrives after its dispatch finished is accepted") {
    val published = CountDownLatch(1)
    val staged    = CountDownLatch(1)
    val address   = GuestAddress(0x1000L)
    val backend   = TestBackend { (_, memory, _) =>
      assertEquals(memory.readDeferred(address, 4, AddressSpace.Now), Left(AddressSpace.Pending))
      staged.countDown()
      val writer = Thread(() =>
        if (published.await(5, TimeUnit.SECONDS)) assertEquals(memory.write(address, Vec.fill(4)(5.toByte)), Right(()))
      )
      writer.start()
      try memory.flushHostReads()
      finally writer.join(5000)
    }
    exchanging(1, backend) { (service, completion) =>
      val batch = next(service, completion)
      published.countDown()
      assertEquals(service.awaitCompletion(completion), Right(()))
      assertEquals(service.supplyHostMemory(completion, reply(batch, 1)), Right(()))
      assert(next(service, completion).completed)
    }
  }

  test("a reader resumes once its demand is answered while another worker still waits") {
    val published = CountDownLatch(1)
    val staged    = CountDownLatch(1)
    val resumed   = CountDownLatch(1)
    val backend   = TestBackend { (_, memory, _) =>
      val second = Thread(() =>
        if (published.await(5, TimeUnit.SECONDS)) {
          assertEquals(memory.readDeferred(GuestAddress(0x200000L), 4, AddressSpace.Now), Left(AddressSpace.Pending))
          staged.countDown()
          val _ = memory.flushHostReads()
        }
      )
      second.start()
      assertEquals(memory.readDeferred(GuestAddress(0x1000L), 4, AddressSpace.Now), Left(AddressSpace.Pending))
      val first = memory.flushHostReads()
      resumed.countDown()
      second.join(15000)
      first
    }
    exchanging(1, backend) { (service, completion) =>
      val batch = next(service, completion)
      published.countDown()
      assert(staged.await(5, TimeUnit.SECONDS))
      assertEquals(service.supplyHostMemory(completion, reply(batch, 1)), Right(()))
      val released = resumed.await(5, TimeUnit.SECONDS)
      drain(service, completion)
      assert(released, "the first reader stayed parked on another worker's demand")
      assertEquals(service.awaitCompletion(completion), Right(()))
    }
  }

  test("a read completes with one reply while another lane keeps acquiring") {
    val done    = AtomicBoolean()
    val backend = TestBackend { (_, memory, _) =>
      val spinner = Thread(() => while (!done.get) memory.invalidateHostReads())
      spinner.start()
      try
        memory.awaitRead(memory.readDeferred(GuestAddress(0x1000L), 4, _)).map(bytes =>
          assertEquals(bytes, Vec.fill(4)(1.toByte))
        )
      finally {
        done.set(true)
        spinner.join(15000)
      }
    }
    exchanging(1, backend) { (service, completion) =>
      val batch = next(service, completion)
      assertEquals(service.supplyHostMemory(completion, reply(batch, 1)), Right(()))
      val after = next(service, completion)
      assertEquals(after.reads, Vec.empty[HostMemoryRange], "the acquiring lane made the read fetch again")
      assert(after.completed)
      assertEquals(service.awaitCompletion(completion), Right(()))
    }
  }

  test("a pending read does not take a value older than a native atomic on its word") {
    val address = GuestAddress(0x1000L)
    val backend = TestBackend { (_, memory, _) =>
      assertEquals(memory.readDeferred(address, 4, AddressSpace.Now), Left(AddressSpace.Pending))
      val since = memory.readStamp
      for {
        _ <- memory.flushHostReads()
        _ <- memory.atomicModifyValue(address, 4)(_ + 1)
        _ = assertEquals(memory.readDeferred(address, 4, since), Left(AddressSpace.Pending))
        _ <- memory.awaitRead(memory.readDeferred(address, 4, _))
      } yield ()
    }
    exchanging(1, backend) { (service, completion) =>
      drain(service, completion)
      assertEquals(service.awaitCompletion(completion), Right(()))
    }
  }

  test("a release waits until the client has applied the stores a poll handed out") {
    val handed   = CountDownLatch(1)
    val released = CountDownLatch(1)
    val backend  = TestBackend { (_, memory, _) =>
      assertEquals(memory.write(GuestAddress(0x200000L), Vec[Byte](7)), Right(()))
      val releasing = Thread(() =>
        if (handed.await(5, TimeUnit.SECONDS) && memory.flushHostWrites().isRight) released.countDown()
      )
      releasing.start()
      val read = memory.awaitRead(memory.readDeferred(GuestAddress(0x1000L), 4, _))
      releasing.join(15000)
      read.map(_ => ())
    }
    exchanging(1, backend) { (service, completion) =>
      val batch = next(service, completion)
      assertEquals(batch.writes.map(_.address), Vec(GuestAddress(0x200000L)))
      handed.countDown()
      val early = released.await(200, TimeUnit.MILLISECONDS)
      assertEquals(service.supplyHostMemory(completion, reply(batch, 1)), Right(()))
      drain(service, completion)
      assert(!early, "the release returned before the client had applied the stores")
      assert(released.await(5, TimeUnit.SECONDS))
      assertEquals(service.awaitCompletion(completion), Right(()))
    }
  }

  test("a kernel that only stores to host memory publishes while it runs") {
    val seen = CountDownLatch(1)
    class StoreOnly extends Program(AtomicBoolean()) {
      override def execute(task: KernelTask, context: TaskContext): Either[Fault, Unit] =
        context.memory.write(GuestAddress(0x1000L), Vec[Byte](7)).flatMap { _ =>
          @annotation.tailrec
          def run(remaining: Int): Either[Fault, Unit] =
            if (remaining == 0 || seen.await(1, TimeUnit.MILLISECONDS)) Right(())
            else context.control.checkpoint(1024) match {
              case Left(fault) => Left(fault)
              case Right(())   => run(remaining - 1)
            }
          run(2000)
        }
    }
    exchanging(1, ProgramBackend(StoreOnly())) { (service, completion) =>
      val batch = next(service, completion)
      assert(!batch.completed, "the stores arrived only when the kernel ended")
      assertEquals(batch.writes.map(write => write.address -> write.bytes), Vec(GuestAddress(0x1000L) -> Vec[Byte](7)))
      seen.countDown()
      drain(service, completion)
      assertEquals(service.awaitCompletion(completion), Right(()))
    }
  }

  test("pointer-bearing scalar arguments are relocated from client aliases, including one past the end") {
    val captured = AtomicReference(Vec.empty[KernelTask.PointerRelocation])
    class PointerProgram
        extends Program(AtomicBoolean(), (task, _, _) => Right(captured.set(task.pointerRelocations))) {
      override def kernel(name: NonEmpty[String]): Either[Fault, KernelMetadata] =
        KernelMetadata.validated(16, 1, Vec(KernelMetadata.Parameter(16, 0, KernelMetadata.ParameterKind.Scalar, true)))
          .left.map(Fault.InvalidRequest(_))
    }
    Using.resource(ExecutionSession(List(ProgramBackend(PointerProgram())), layout = AddressLayout.Host)) { service =>
      val target = service.registerAllocation(64).toOption.get
      val next   = service.registerAllocation(64).toOption.get
      assertEquals(service.registerAllocationAddress(target, GuestAddress(0x1000L)), Right(()))
      assertEquals(service.registerAllocationAddress(next, GuestAddress(0x1040L)), Right(()))
      val program = service.load(encoding, Vec[Byte](1)).toOption.get
      val scalar  = LittleEndian.toVec(0x1008L, 8) ++ LittleEndian.toVec(0x1080L, 8)
      val task    = KernelTask.validated(
        "relocate",
        LaunchGeometry.Dimensions.One,
        LaunchGeometry.Dimensions.One,
        Vec(KernelTask.Argument.Scalar(scalar.unsafe)),
        discoverArgumentRelocations = true
      ).toOption.get
      val completion = service.launch(program, task).toOption.get
      assertEquals(service.completion(completion), Right(CompletionStatus.Succeeded))
      assertEquals(
        captured.get(),
        Vec(
          KernelTask.PointerRelocation(KernelTask.RelocationSource.Argument(0), 0L, target, 8L),
          KernelTask.PointerRelocation(KernelTask.RelocationSource.Argument(0), 8L, next, 64L)
        )
      )
    }
  }

  test("unknown encodings fail without invoking a backend") {
    val backend = TestBackend()
    Using.resource(ExecutionSession(List(backend), layout = AddressLayout.Host)) { service =>
      assert(service.load(ProgramEncoding.CUDACubin, Vec.empty).left.exists {
        case ExecutionFailure.Unsupported(_) => true
        case _                               => false
      })
    }
    assert(!backend.programClosed.get())
  }

  test("address lookup rejects unsigned offsets that overflow signed subtraction") {
    val backend = TestBackend { (_, memory, _) =>
      memory.locate(GuestAddress(0x1007L), 1).toOption.get match {
        case AddressSpace.Location.Within(_, offset) => assertEquals(offset.raw, 7L)
        case AddressSpace.Location.Absolute(_)       => fail("registered allocation must resolve relatively")
      }
      assert(memory.locate(GuestAddress(0x1008L), 1).isLeft)
      assert(memory.locate(GuestAddress(Long.MinValue + 0x2000L), 1).isLeft)
      assert(memory.read(GuestAddress(Long.MinValue + 0x2000L), 1).isLeft)
      Right(())
    }
    Using.resource(ExecutionSession(List(backend), layout = AddressLayout.Host)) { service =>
      val allocation = service.registerAllocation(8).toOption.get
      assertEquals(service.registerAllocationAddress(allocation, GuestAddress(0x1000L)), Right(()))
      val program    = service.load(encoding, Vec[Byte](1)).toOption.get
      val completion = service.launch(program, task("address", KernelTask.Argument.Memory(allocation, 0L))).toOption.get
      assertEquals(service.completion(completion), Right(CompletionStatus.Succeeded))
    }
  }

  test("output relocations replace only the same allocation and source offset") {
    val events  = AtomicReference(Vec.empty[Event])
    val backend = TestBackend((_, _, handler) =>
      events.get().foldLeft[Either[Fault, Unit]](Right(()))((result, event) => result.flatMap(_ => handler(event)))
    )
    Using.resource(ExecutionSession(List(backend), layout = AddressLayout.Host)) { session =>
      val first  = session.registerAllocation(32).toOption.get
      val second = session.registerAllocation(32).toOption.get
      events.set(Vec(
        Event.PointerRelocation(first, 0L, second, 1L),
        Event.PointerRelocation(first, 8L, second, 2L),
        Event.PointerRelocation(second, 0L, first, 3L),
        Event.PointerRelocation(first, 0L, first, 4L)
      ))
      val program    = session.load(encoding, Vec[Byte](1)).toOption.get
      val completion = session.launch(program, task("relocations")).toOption.get
      assertEquals(session.awaitCompletion(completion), Right(()))
      assertEquals(
        session.completionPointerRelocations(id = completion, offset = 0, limit = ExecutionRPC.PageElements),
        Right(Vec(
          KernelTask.PointerRelocation(KernelTask.RelocationSource.Memory(first), 8L, second, 2L),
          KernelTask.PointerRelocation(KernelTask.RelocationSource.Memory(second), 0L, first, 3L),
          KernelTask.PointerRelocation(KernelTask.RelocationSource.Memory(first), 0L, first, 4L)
        ))
      )
      events.set(Vec.empty)
      val next = session.launch(program, task("relocations")).toOption.get
      assertEquals(session.awaitCompletion(next), Right(()))
      assertEquals(
        session.completionPointerRelocations(id = next, offset = 0, limit = ExecutionRPC.PageElements),
        Right(Vec.empty[KernelTask.PointerRelocation])
      )
    }
  }

  test("executor exceptions fail one completion and release resources while the worker continues") {
    val entered = CountDownLatch(1)
    val release = CountDownLatch(1)
    val backend = TestBackend { (task, memory, handler) =>
      if (task.kernelName == "throw") {
        entered.countDown()
        if (!release.await(5, TimeUnit.SECONDS)) throw IllegalStateException("test release timed out")
        throw IllegalStateException("backend exploded")
      }
      writeFirstArgument(task, memory, handler)
    }
    Using.resource(WorkerPool(1)) { workers =>
      Using.resource(pooled(workers, backend)) { session =>
        val allocation = session.registerAllocation(8).toOption.get
        val program    = session.load(encoding, Vec[Byte](1)).toOption.get
        val failed     = session.launch(program, task("throw", KernelTask.Argument.Memory(allocation, 0L))).toOption.get
        assert(entered.await(5, TimeUnit.SECONDS))
        val queued = try {
          assert(session.releaseAllocation(allocation).isLeft)
          session.launch(program, task("write", KernelTask.Argument.Memory(allocation, 0L))).toOption.get
        } finally release.countDown()
        session.awaitCompletion(failed) match {
          case Left(ExecutionFailure.Failed(message)) => assert(message.contains("backend exploded"))
          case other                                  => fail(s"expected failed execution, got $other")
        }
        assertEquals(session.awaitCompletion(queued), Right(()))
        assertEquals(session.read(AllocationRange(allocation, 0L, 1)), Right(Vec[Byte](42)))
        assertEquals(session.releaseCompletion(failed), Right(()))
        assertEquals(session.releaseCompletion(queued), Right(()))
        assertEquals(session.unload(program), Right(()))
        assert(backend.programClosed.get())
        assertEquals(session.releaseAllocation(allocation), Right(()))
      }
    }
  }

  test("fatal execution fails current and queued sessions without swallowing the original error") {
    val entered  = CountDownLatch(1)
    val release  = CountDownLatch(1)
    val escaped  = CountDownLatch(1)
    val observed = AtomicReference[Throwable]()
    val fatal    = LinkageError("broken backend linkage")
    val backend  = TestBackend { (_, _, _) =>
      Thread.currentThread().setUncaughtExceptionHandler { (_, error) =>
        observed.set(error)
        escaped.countDown()
      }
      entered.countDown()
      if (!release.await(5, TimeUnit.SECONDS)) throw IllegalStateException("test release timed out")
      throw fatal
    }
    val otherBackend = TestBackend()
    Using.resource(WorkerPool(1)) { workers =>
      Using.resource(pooled(workers, backend)) { first =>
        Using.resource(pooled(workers, otherBackend)) { second =>
          val firstProgram  = first.load(encoding, Vec[Byte](1)).toOption.get
          val secondProgram = second.load(encoding, Vec[Byte](1)).toOption.get
          val current       = first.launch(firstProgram, task("probe")).toOption.get
          val queued        = try {
            assert(entered.await(5, TimeUnit.SECONDS))
            (
              first.launch(firstProgram, task("probe")).toOption.get,
              second.launch(secondProgram, task("probe")).toOption.get
            )
          } finally release.countDown()
          assert(escaped.await(5, TimeUnit.SECONDS))
          assert(observed.get() eq fatal)
          List((first, current), (first, queued._1), (second, queued._2)).foreach { (session, completion) =>
            session.completion(completion) match {
              case Right(CompletionStatus.Failed(ExecutionFailure.Failed(message))) =>
                assert(message.contains("broken backend linkage"))
              case other => fail(s"expected terminal failure, got $other")
            }
            assert(session.awaitCompletion(completion).isLeft)
            assert(session.pollHostMemory(completion).isLeft)
            assertEquals(session.releaseCompletion(completion), Right(()))
          }
          val rejected = second.launch(secondProgram, task("probe")).toOption.get
          assert(second.awaitCompletion(rejected).isLeft)
          assertEquals(second.releaseCompletion(rejected), Right(()))
          assertEquals(first.unload(firstProgram), Right(()))
          assert(backend.programClosed.get())
        }
        assert(otherBackend.programClosed.get())
      }
    }
  }

  private def filled(service: ExecutionSession, size: Int > 0): AllocationId = {
    val allocation = service.registerAllocation(size).toOption.get
    assertEquals(service.write(allocation, 0L, Vec.tabulate(size)(index => index.toByte)), Right(()))
    allocation
  }

  test("rectangle reads gather pitched rows across slices") {
    Using.resource(ExecutionSession(Nil, layout = AddressLayout.Host)) { service =>
      val allocation = filled(service, 64)
      val rows       = service.readRectangle(allocation, ExecutionSession.Rectangle(3L, 2, 3, 2, 5, 20))
      assertEquals(rows.map(_.toList), Right(List[Byte](3, 4, 8, 9, 13, 14, 23, 24, 28, 29, 33, 34)))
      val single = service.readRectangle(allocation, ExecutionSession.Rectangle(7L, 4, 1, 1, 4, 4))
      assertEquals(single, service.read(AllocationRange(allocation, 7L, 4)))
      val wide = service.readRectangle(allocation, ExecutionSession.Rectangle(0L, 1, 1, 3, 1, 31))
      assertEquals(wide.map(_.toList), Right(List[Byte](0, 31, 62)))
    }
  }

  test("rectangle writes scatter packed rows and leave gaps untouched") {
    Using.resource(ExecutionSession(Nil, layout = AddressLayout.Host)) { service =>
      val allocation = filled(service, 64)
      val packed     = Vec[Byte](-1, -2, -3, -4, -5, -6, -7, -8, -9, -10, -11, -12)
      assertEquals(
        service.writeRectangle(allocation, ExecutionSession.Rectangle(3L, 2, 3, 2, 5, 20), packed),
        Right(())
      )
      val expected = (0 until 64).map(_.toByte).toArray
      val targets  = for {
        slice  <- 0 until 2
        row    <- 0 until 3
        column <- 0 until 2
      } yield 3 + slice * 20 + row * 5 + column
      targets.zip(packed).foreach((index, value) => expected(index) = value)
      assertEquals(service.read(AllocationRange(allocation, 0L, 64)).map(_.toList), Right(expected.toList))
      assertEquals(service.readRectangle(allocation, ExecutionSession.Rectangle(3L, 2, 3, 2, 5, 20)), Right(packed))
    }
  }

  test("rectangle transfers reject geometry outside the allocation or the protocol") {
    Using.resource(ExecutionSession(Nil, layout = AddressLayout.Host)) { service =>
      val allocation                                      = filled(service, 64)
      def invalid[A](result: Either[ExecutionFailure, A]) = result match {
        case Left(ExecutionFailure.InvalidRequest(_)) => ()
        case other                                    => fail(s"expected an invalid request, got $other")
      }
      invalid(service.readRectangle(allocation, ExecutionSession.Rectangle(40L, 2, 3, 2, 5, 20)))
      invalid(service.readRectangle(allocation, ExecutionSession.Rectangle(63L, 2, 1, 1, 2, 2)))
      invalid(service.readRectangle(allocation, ExecutionSession.Rectangle(64L, 1, 1, 1, 1, 1)))
      invalid(service.readRectangle(allocation, ExecutionSession.Rectangle(0L, 4, 2, 1, 3, 8)))
      invalid(service.readRectangle(allocation, ExecutionSession.Rectangle(0L, 2, 3, 2, 5, 10)))
      invalid(service.readRectangle(allocation, ExecutionSession.Rectangle(0L, 1, 2, 2, 2147483647, 2147483647)))
      invalid(service.readRectangle(allocation, ExecutionSession.Rectangle(0L, 1048576, 1024, 1, 1048576, 1073741824)))
      invalid(service.writeRectangle(allocation, ExecutionSession.Rectangle(0L, 2, 2, 1, 4, 8), Vec[Byte](1, 2, 3)))
      invalid(service.writeRectangle(allocation, ExecutionSession.Rectangle(62L, 2, 2, 1, 4, 8), Vec[Byte](1, 2, 3, 4)))
      assertEquals(
        service.read(AllocationRange(allocation, 0L, 64)).map(_.toList),
        Right((0 until 64).map(_.toByte).toList)
      )
      service.readRectangle(AllocationId(9999L), ExecutionSession.Rectangle(0L, 1, 1, 1, 1, 1)) match {
        case Left(ExecutionFailure.InvalidRequest(_)) => fail("an unknown allocation is not an invalid request")
        case Left(_)                                  => ()
        case Right(value)                             => fail(s"unexpected bytes $value")
      }
    }
  }

  test("rectangle operations dispatch through the execution handler") {
    Using.resource(ExecutionSession(Nil, layout = AddressLayout.Host)) { service =>
      val allocation = filled(service, 64)
      val request    = Operation.ReadAllocationRectangle(allocation, 3L, 2, 3, 2, 5, 20)
      val reply      = ExecutionHandler(request, service).map { encoded =>
        val bytes = java.util.Arrays.copyOf(encoded.bytes, encoded.length)
        request.replyCodec.decode(bytes, ExecutionRPC.Limits).fold(error => fail(error), identity)
      }
      assertEquals(reply.map(_.toList), Right(List[Byte](3, 4, 8, 9, 13, 14, 23, 24, 28, 29, 33, 34)))
    }
  }

  test("device facts configured once reach every later shader preparation") {
    val seen     = Vec.newBuilder[Option[VulkanDevice]]
    val graphics = new GraphicsBackend {
      override def prepare(shader: ShaderStage): Either[Fault, PreparedShader] = {
        seen += shader.device
        Right(
          PreparedShader(
            shader.image,
            shader.entry,
            shader.kind,
            Vec.empty,
            pushConstants = false,
            Vec.empty,
            None,
            earlyFragmentTests = false,
            fragmentQuads = false
          )
        )
      }
      override def validate(
          submission: GraphicsSubmission,
          size: AllocationId => Option[Long > 0]
      ): Either[String, Set[AllocationId]] = Left("unused")
      override def validateDescriptorBindings(
          bindings: Vec[DescriptorBinding],
          argumentCount: Int >= 0,
          size: AllocationId => Option[Long > 0]
      ): Either[String, Set[AllocationId]] = Left("unused")
      override def withDescriptorBindings[A](
          bindings: Vec[DescriptorBinding],
          memory: AddressSpace,
          control: TaskControl
      )(execute: (AddressSpace, Vec[GraphicsRange], Vec[KernelTask.PointerRelocation]) => Either[Fault, A])
          : Either[Fault, A] = Left(Fault.InvalidRequest("unused"))
      override def execute(
          submission: GraphicsSubmission,
          context: TaskContext
      ): Either[Fault, GraphicsStatistics] = Left(Fault.InvalidRequest("unused"))
    }
    val device = VulkanDevice(
      4202496,
      Vec("VK_KHR_16bit_storage"),
      Vec("storageBuffer16BitAccess"),
      Vec(VulkanDeviceValue("subgroupSupportedOperations", 1L)),
      Vec(VulkanDeviceValue("maxComputeSharedMemorySize", 65536L))
    )
    val shader = ShaderStage(Vec.empty, "main", ShaderStageKind.Compute, Vec.empty)
    Using.resource(
      ExecutionSession(
        backends = List(TestBackend()),
        graphics = Some(graphics),
        layout = AddressLayout.Host
      )
    ) { service =>
      assert(service.prepareShader(shader).isRight)
      service.configureVulkanDevice(device)
      assert(service.prepareShader(shader).isRight)
      assert(service.prepareShader(shader).isRight)
    }
    assertEquals(seen.result(), Vec(None, Some(device), Some(device)))
  }
}
