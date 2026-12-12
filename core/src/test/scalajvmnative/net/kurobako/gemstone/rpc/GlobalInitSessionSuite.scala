package net.kurobako.gemstone.rpc

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.rpc.ExecutionRPC.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.*
import scala.collection.mutable.ArrayBuffer
import scala.util.Using

class GlobalInitSessionSuite extends Suite {
  private val encoding = ProgramEncoding.PTXText

  private type Probe = (AllocationId, AddressSpace) => Either[Fault, Unit]

  private class ProbeBackend(probe: Probe) extends Backend {
    override val format: ProgramFormat                                  = encoding.format
    override def load(image: Vec[Byte]): Either[Fault, Backend.Program] = Right(new Backend.Program {
      override def symbols: Either[Fault, ProgramSymbols] = Right(ProgramSymbols(Vec.empty, Vec.empty))
      override def kernel(name: NonEmpty[String]): Either[Fault, KernelMetadata] =
        KernelMetadata.validated(
          8,
          1,
          Vec(KernelMetadata.Parameter(8, 0, KernelMetadata.ParameterKind.Allocation, false))
        ).left.map(Fault.InvalidRequest(_))
      override def execute(task: KernelTask, context: TaskContext): Either[Fault, Unit] =
        task.arguments.headOption match {
          case Some(KernelTask.Argument.Memory(region, _, _)) => probe(region, context.memory)
          case _ => Left(Fault.InvalidRequest("memory argument is required"))
        }
      override def close(): Unit = ()
    })
  }

  private val strict = ConcurrencyChecks(races = false, failOnRace = false, strict = true)

  private def launch(service: ExecutionSession, allocation: AllocationId): Either[ExecutionFailure, Unit] = {
    val program = service.load(encoding, Vec[Byte](1)).toOption.get
    val task    = KernelTask.validated(
      "probe",
      LaunchGeometry.Dimensions.One,
      LaunchGeometry.Dimensions.One,
      Vec(KernelTask.Argument.Memory(allocation, 0L))
    ).toOption.get
    service.launch(program, task).flatMap(service.awaitCompletion)
  }

  private def probing(checks: ConcurrencyChecks)(body: (ExecutionSession, ArrayBuffer[(Boolean, Long, Long)]) => Unit)
      : Unit = {
    val seen         = ArrayBuffer.empty[(Boolean, Long, Long)]
    val probe: Probe = (region, memory) => {
      seen += ((memory.tracksWrites, memory.firstUnwritten(region, 0L, 8), memory.firstUnwritten(region, 8L, 8)))
      Right(())
    }
    Using.resource(ExecutionSession(
      backends = List(ProbeBackend(probe)),
      checks = checks,
      layout = AddressLayout.Host
    ))(body(_, seen))
  }

  private def scalar(allocation: AllocationId, offset: Long, size: Int in 1 ~ 8) =
    AllocationScalar(allocation, offset.unsafe[Long >= 0], size)

  test("a strict session sees a fresh allocation unwritten and a host copy-in marks its bytes") {
    probing(strict) { (service, seen) =>
      val allocation = service.registerAllocation(64L).toOption.get
      assertEquals(launch(service, allocation), Right(()))
      assertEquals(seen.last, (true, 0L, 8L))
      assertEquals(service.write(allocation, 0L, Vec[Byte](1, 2, 3, 4, 5, 6, 7, 8)), Right(()))
      assertEquals(launch(service, allocation), Right(()))
      assertEquals(seen.last, (true, -1L, 8L))
    }
  }

  test("a scalar write, an atomic update and a rectangle write mark the bytes they reach") {
    probing(strict) { (service, seen) =>
      val allocation = service.registerAllocation(256L).toOption.get
      assertEquals(service.writeValue(scalar(allocation, 0L, 4), 5L), Right(()))
      assertEquals(service.atomicModifyValue(scalar(allocation, 4L, 4))(_ + 1L), Right(0L))
      assertEquals(launch(service, allocation), Right(()))
      assertEquals(seen.last, (true, -1L, 8L))
      val rectangle = ExecutionSession.Rectangle(8L, 2, 2, 1, 16, 32)
      assertEquals(service.writeRectangle(allocation, rectangle, Vec[Byte](1, 2, 3, 4)), Right(()))
      assertEquals(launch(service, allocation), Right(()))
      assertEquals(seen.last, (true, -1L, 10L))
    }
  }

  test("bytes a kernel stored stay written for the next launch") {
    val stores       = ArrayBuffer.empty[Long]
    val probe: Probe = (region, memory) =>
      if (stores.isEmpty) { stores += 1L; memory.write(region, 8L, Vec[Byte](9, 9, 9, 9, 9, 9, 9, 9)) }
      else { stores += memory.firstUnwritten(region, 8L, 8); Right(()) }
    Using.resource(ExecutionSession(
      backends = List(ProbeBackend(probe)),
      checks = strict,
      layout = AddressLayout.Host
    )) { service =>
      val allocation = service.registerAllocation(64L).toOption.get
      assertEquals(launch(service, allocation), Right(()))
      assertEquals(launch(service, allocation), Right(()))
      assertEquals(stores.last, -1L)
    }
  }

  test("a host-backed allocation counts as written whatever the session wrote to it") {
    probing(strict) { (service, seen) =>
      val allocation = service.registerAllocation(64L).toOption.get
      assertEquals(service.registerAllocationAddress(allocation, GuestAddress(0x100000L), hostBacked = true), Right(()))
      assertEquals(launch(service, allocation), Right(()))
      assertEquals(seen.last, (true, -1L, -1L))
    }
  }

  test("a session without strict tracks nothing and builds no written-byte shadow") {
    probing(ConcurrencyChecks.Off) { (service, seen) =>
      val before     = GlobalInitShadow.created
      val allocation = service.registerAllocation(64L).toOption.get
      assertEquals(service.write(allocation, 0L, Vec[Byte](1, 2, 3, 4)), Right(()))
      assertEquals(launch(service, allocation), Right(()))
      assertEquals(seen.last, (false, -1L, -1L))
      assertEquals(GlobalInitShadow.created, before)
    }
  }

  test("a strict session builds one written-byte shadow per allocation") {
    probing(strict) { (service, _) =>
      val before = GlobalInitShadow.created
      service.registerAllocation(64L): Unit
      service.registerAllocation(64L): Unit
      assertEquals(GlobalInitShadow.created, before + 2L)
    }
  }
}
