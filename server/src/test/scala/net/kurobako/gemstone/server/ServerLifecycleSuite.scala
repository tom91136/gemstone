package net.kurobako.gemstone.server

import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.locks.LockSupport
import net.kurobako.gemstone.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.*
import net.kurobako.gemstone.rpc.*
import net.kurobako.gemstone.rpc.ExecutionRPC.*
import net.kurobako.gemstone.server.Transport.*
import net.kurobako.gemstone.server.backend.*
import net.kurobako.gemstone.server.recording.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.*
import scala.util.Using

class ServerLifecycleSuite extends Suite {
  test("startup failure closes the journal and marks it unreplayable") {
    files.temporary { directory =>
      val archive = directory.resolve("failed.msgpack")
      val failure = intercept[IllegalStateException] {
        Server.start(
          Server.Settings(parallelism = 1, record = Some(archive)),
          (_, _) => throw IllegalStateException("backend startup failed")
        )
      }
      assertEquals(failure.getMessage, "backend startup failed")
      Using.resource(Journal.open(archive))(reader => assert(!reader.summary.replayable))
    }
  }

  test("server shutdown cancels execution before joining connection and worker threads") {
    val started   = CountDownLatch(1)
    val cancelled = CountDownLatch(1)
    class WaitingProgram extends Backend.Program {
      override def symbols: Either[Fault, ProgramSymbols] = Right(ProgramSymbols(Vec.empty, Vec.empty))
      override def kernel(name: NonEmpty[String]): Either[Fault, KernelMetadata] =
        KernelMetadata.validated(0, 1, Vec.empty).left.map(Fault.InvalidRequest(_))
      override def execute(task: KernelTask, context: TaskContext): Either[Fault, Unit] = {
        started.countDown()
        val deadline = platform.monotonicNanos + TimeUnit.SECONDS.toNanos(5)
        try {
          while (!context.control.isCancelled && platform.monotonicNanos < deadline)
            LockSupport.parkNanos(1_000_000L)
          Left(Fault.Backend("stopped"))
        } finally if (context.control.isCancelled) cancelled.countDown()
      }
    }
    class WaitingBackend extends Backend {
      override val format                                                 = ProgramFormat.PTXText
      override def load(image: Vec[Byte]): Either[Fault, Backend.Program] = Right(WaitingProgram())
    }
    Using.resource(Server.start(Server.Settings(parallelism = 1), (_, _) => Backends(List(WaitingBackend())))) { server =>
      Using.resource(connections.Client(server.endpoint, server.client)) { client =>
        val program    = client.call(Operation.LoadProgram(ProgramEncoding.PTXText, Vec.empty)).toOption.get
        val one        = LaunchGeometry.Dimensions.One
        val completion = client.call(Operation.Launch(
          program,
          "wait",
          one,
          one,
          one.toGlobalDimensions,
          1,
          LaunchGeometry.Coordinates.origin,
          0,
          0,
          Vec.empty,
          Vec.empty
        )).toOption.get
        assert(started.await(2, TimeUnit.SECONDS))
        val waiter = Thread(() =>
          try { val _ = client.awaitCompletion(completion) }
          catch { case _: IOException => () }
        )
        waiter.start()
        val closer = Thread(() => server.close())
        closer.start()
        closer.join(3000)
        waiter.join(3000)
        assert(!closer.isAlive, "shutdown waited before cancelling execution")
        assert(!waiter.isAlive)
        assertEquals(cancelled.getCount, 0L)
      }
    }
  }

  test("the accept loop keeps accepting after an out of memory error") {
    Using.resource(Sockets.listen(Bind.Tcp())) { underlying =>
      val failNext = AtomicBoolean(true)
      val served   = CountDownLatch(1)
      val listener = new Listener {
        def endpoint: Endpoint = underlying.endpoint
        def accept(): Channel  =
          if (failNext.getAndSet(false)) throw OutOfMemoryError("Java heap space")
          else {
            val channel = underlying.accept()
            served.countDown()
            channel
          }
        def isClosed: Boolean = underlying.isClosed
        def close(): Unit     = underlying.close()
      }
      Using.resources(WorkerPool(1), Clients(layout => ExecutionSession(Nil, layout = layout))) { (pool, clients) =>
        Using.resource(Server(listener, pool, clients, None, 1000)) { server =>
          server.startAccepting()
          val connecting = Thread(() => Using.resource(Sockets.connect(listener.endpoint, 10000))(_ => ()))
          connecting.start()
          assert(served.await(5, TimeUnit.SECONDS), "the accept loop stopped after an out of memory error")
          connecting.join()
        }
      }
    }
  }
}
