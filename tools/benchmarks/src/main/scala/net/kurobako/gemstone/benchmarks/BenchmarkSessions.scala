package net.kurobako.gemstone.benchmarks

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.rpc.*
import net.kurobako.gemstone.vm.*

private[benchmarks] object BenchmarkSessions {
  def checked[E, A](result: Either[E, A]): A =
    result.fold(error => throw IllegalStateException(error.toString), identity)

  abstract class InertProgram extends Backend.Program {
    final override def symbols: Either[Fault, ProgramSymbols] = Right(ProgramSymbols(Vec.empty, Vec.empty))

    final override def kernel(name: NonEmpty[String]): Either[Fault, KernelMetadata] =
      KernelMetadata.validated(0, 0, Vec.empty).left.map(Fault.InvalidRequest(_))
  }

  abstract class InertBackend extends Backend {
    final override val format: ProgramFormat = ProgramFormat.PTXText

    protected def program: Backend.Program

    final override def load(image: Vec[Byte]): Either[Fault, Backend.Program] = Right(program)
  }

  def measure(session: ExecutionSession, kernel: NonEmpty[String], workers: Int > 0): Measurement[Unit] = {
    val program = checked(session.load(ProgramEncoding.PTXText, Vec.empty))
    val task    = checked(KernelTask.validated(
      kernelName = kernel,
      groupSize = LaunchGeometry.Dimensions.One,
      groupCount = LaunchGeometry.Dimensions(workers, 1, 1),
      arguments = Vec.empty
    ))
    Measurement {
      val completion = checked(session.launch(program, task))
      checked(session.awaitCompletion(completion))
      checked(session.releaseCompletion(completion))
    }
  }
}
