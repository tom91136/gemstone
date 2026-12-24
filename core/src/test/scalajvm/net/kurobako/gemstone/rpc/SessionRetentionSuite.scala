package net.kurobako.gemstone.rpc

import java.lang.ref.WeakReference
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.*
import scala.util.Using

class SessionRetentionSuite extends Suite {
  private val Address = GuestAddress(0x100000L)

  private object ReadingProgram extends Backend.Program {
    override def symbols: Either[Fault, ProgramSymbols] = Right(ProgramSymbols(Vec.empty, Vec.empty))
    override def kernel(name: NonEmpty[String]): Either[Fault, KernelMetadata] =
      KernelMetadata.validated(0, 0, Vec.empty).left.map(Fault.InvalidRequest(_))
    override def execute(task: KernelTask, context: TaskContext): Either[Fault, Unit] =
      context.memory.readValue(Address, 8).map(_ => ())
  }

  private object ReadingBackend extends Backend {
    override val format: ProgramFormat                                  = ProgramFormat.PTXText
    override def load(image: Vec[Byte]): Either[Fault, Backend.Program] = Right(ReadingProgram)
  }

  private def checked[A](result: Either[Any, A]): A =
    result.fold(error => fail(s"unexpected failure: $error"), identity)

  private def collected(reference: WeakReference[?]): Boolean = {
    val deadline = System.nanoTime() + 10_000_000_000L
    while (Option(reference.get()).isDefined && System.nanoTime() < deadline) {
      System.gc()
      Thread.sleep(10L)
    }
    Option(reference.get()).isEmpty
  }

  private def closedSession(): WeakReference[MemoryBudget] = {
    val budget = MemoryBudget(1L << 20)
    Using.resource(ExecutionSession(List(ReadingBackend), layout = AddressLayout.Host, memory = budget)) { session =>
      val id = checked(session.registerAllocation(64))
      checked(session.registerAllocationAddress(id, Address))
      val program = checked(session.load(ProgramEncoding.PTXText, Vec.empty))
      val task    = checked(
        KernelTask.validated("kernel", LaunchGeometry.Dimensions.One, LaunchGeometry.Dimensions.One, Vec.empty)
      )
      val completion = checked(session.launch(program, task))
      assertEquals(session.awaitCompletion(completion), Right(()))
    }
    WeakReference(budget)
  }

  test("the threads that ran a session's kernels keep none of its memory once it closes") {
    assert(collected(closedSession()), "a closed session's memory is still reachable")
  }
}
