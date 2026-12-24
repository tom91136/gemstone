package net.kurobako.gemstone.server

import java.nio.ByteBuffer
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.TimeUnit
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.platform.*
import net.kurobako.gemstone.rpc.ExecutionRPC.*
import net.kurobako.gemstone.server.*
import net.kurobako.gemstone.server.protocol.*
import net.kurobako.gemstone.testing.*
import scala.util.Using

/** Socket-level isolation coverage shared by both server implementations. */
class SharedServerSuite extends Suite {

  private def register(client: connections.Client, size: Long > 0): AllocationId =
    client.call(Operation.RegisterAllocation(size)).fold(
      error => fail(error.message),
      value => value
    )

  test("an allocation past the Int range is addressable at its end over the wire") {
    Using.Manager { use =>
      val server     = use(Server.start(Server.Settings(parallelism = 2)))
      val owner      = use(Control.register(server.endpoint))
      val client     = use(connections.Client(server.endpoint, owner.client))
      val size       = Int.MaxValue.toLong + 4096L
      val allocation = register(client, size.unsafe[Long > 0])
      val value      = Vec.unsafeWrapArray(ByteBuffer.allocate(4).putInt(0x0a0b0c0d).array())
      val tail       = (size - 4L).unsafe[Long >= 0]
      assertEquals(client.call(Operation.WriteAllocation(allocation, tail, value)), Right(()))
      assertEquals(client.call(Operation.ReadAllocation(allocation, tail, 4)).map(int(_)), Right(0x0a0b0c0d))
      assert(client.call(Operation.ReadAllocation(allocation, (size - 3L).unsafe[Long >= 0], 4)).isLeft)
    }.get
  }

  private def int(bytes: Vec[Byte]): Int = ByteBuffer.wrap(Vec.toArray(bytes)).getInt()

  private def ping(server: Server, client: ClientId): Either[ExecutionFailure, Unit] =
    Using.resource(connections.Client(server.endpoint, client))(_.call(Operation.Ping))

  private def eventually(message: String)(condition: => Boolean): Unit = {
    val deadline = monotonicNanos + TimeUnit.SECONDS.toNanos(10)
    while (!condition && monotonicNanos < deadline) Thread.sleep(10)
    assert(condition, message)
  }

  test("a lost owner ends a bound client even while it is connected") {
    Using.Manager { use =>
      val server  = use(Server.start(Server.Settings(parallelism = 2)))
      val owner   = use(Control.register(server.endpoint, loss = Control.OwnerLoss.Revoke))
      val program = use(connections.Client(server.endpoint, owner.client))
      assertEquals(program.call(Operation.Ping), Right(()))
      owner.close()
      eventually("the client outlived its owner")(program.call(Operation.Ping).isLeft)
    }.get
  }

  test("a lost owner leaves a connected program its client until the program disconnects") {
    Using.Manager { use =>
      val server     = use(Server.start(Server.Settings(parallelism = 2)))
      val owner      = use(Control.register(server.endpoint))
      val program    = use(connections.Client(server.endpoint, owner.client))
      val allocation = register(program, 4L)
      owner.close()
      assert(program.call(Operation.ReadAllocation(allocation, 0L, 4)).isRight)
      program.close()
      eventually("the orphaned client remained registered")(ping(server, owner.client).isLeft)
    }.get
  }

  test("a release by the owner and then by its closed connection leaves the server serving") {
    Using.Manager { use =>
      val server = use(Server.start(Server.Settings(parallelism = 2)))
      val owner  = use(Control.register(server.endpoint, loss = Control.OwnerLoss.Revoke))
      Control.release(server.endpoint, owner.client)
      owner.close()
      assert(ping(server, owner.client).isLeft)
      val next = use(Control.register(server.endpoint))
      assert(next.client != owner.client)
      assertEquals(ping(server, next.client), Right(()))
    }.get
  }

  test("an owner silent for longer than the request timeout keeps its client") {
    Using.Manager { use =>
      val server = use(Server.start(Server.Settings(parallelism = 2, requestTimeoutMillis = 100)))
      val owner  = use(Control.register(server.endpoint, loss = Control.OwnerLoss.Revoke))
      Thread.sleep(1000)
      assertEquals(ping(server, owner.client), Right(()))
    }.get
  }
  test("shared clients cannot access each other's allocations or identify as each other") {
    Using.Manager { use =>
      val server = use(Server.start(Server.Settings(parallelism = 2)))
      val a      = use(Control.register(server.endpoint)).client
      val b      = use(Control.register(server.endpoint)).client
      val first  = use(connections.Client(server.endpoint, a))
      val second = use(connections.Client(server.endpoint, b))
      assert(a != b)
      val firstAllocation = register(first, 4L)
      assert(first.call(Operation.ReadAllocation(
        firstAllocation,
        0L,
        4
      )).isRight)
      assert(second.call(Operation.ReadAllocation(
        firstAllocation,
        0L,
        4
      )).isLeft)
      val secondAllocation = register(second, 4L)
      assert(second.call(Operation.ReadAllocation(
        secondAllocation,
        0L,
        4
      )).isRight)
      Control.release(server.endpoint, a)
      assertEquals(
        first.call(Operation.ReadAllocation(firstAllocation, 0L, 4)),
        Left(ExecutionFailure.NotFound("client session was closed"))
      )
      assert(second.call(Operation.ReadAllocation(
        secondAllocation,
        0L,
        4
      )).isRight)
    }.get
  }

  for (count <- Vector[Int > 0](3, 5, 9))
    test(s"$count simultaneous clients retain independent server-issued allocation state") {
      Using.Manager { use =>
        val server  = use(Server.start(Server.Settings(parallelism = 2)))
        val clients = Vector.fill(count)(
          use(connections.Client(
            server.endpoint,
            use(Control.register(server.endpoint)).client
          ))
        )
        val executor = use(threads.Pool(count)).executor
        val written  = CyclicBarrier(count)
        type RoundResult = (expected: Int, write: Either[ExecutionFailure, Unit], read: Either[ExecutionFailure, Int])
        val results = Vector.newBuilder[CompletableFuture[Either[ExecutionFailure, Vector[RoundResult]]]]
        clients.zipWithIndex.foreach { case (client, index) =>
          results += CompletableFuture.supplyAsync(
            () =>
              client.call(Operation.RegisterAllocation(4L)) match {
                case Left(error)       => Left(error)
                case Right(allocation) => Right(Vector.tabulate(3) { round =>
                    val expected = index * 97 + round
                    val bytes    = Vec.unsafeWrapArray(ByteBuffer.allocate(4).putInt(expected).array())
                    val write    = client.call(Operation.WriteAllocation(allocation, 0L, bytes))
                    val _        = written.await(10, TimeUnit.SECONDS)
                    (
                      expected,
                      write,
                      client.call(Operation.ReadAllocation(
                        allocation,
                        0L,
                        4
                      )).map(int(_))
                    )
                  })
              },
            executor
          )
        }
        val completed = results.result().map(_.get(10, TimeUnit.SECONDS))
        completed.foreach {
          case Left(error)   => fail(error.message)
          case Right(rounds) => rounds.foreach { case (expected, write, read) =>
              assertEquals(write, Right(()))
              assertEquals(read, Right(expected))
            }
        }
      }.get
    }

  test("process incarnation separates reused PIDs while same-process connections share state") {
    Using.Manager { use =>
      val server     = use(Server.start(Server.Settings(parallelism = 2)))
      val client     = use(Control.register(server.endpoint)).client
      val first      = use(connections.Client(server.endpoint, client, process = 42L, incarnation = 17L))
      val same       = use(connections.Client(server.endpoint, client, process = 42L, incarnation = 17L))
      val reused     = use(connections.Client(server.endpoint, client, process = 42L, incarnation = 18L))
      val other      = use(connections.Client(server.endpoint, client, process = 43L, incarnation = 17L))
      val allocation = register(first, 4L)
      val value      = Vec.unsafeWrapArray(ByteBuffer.allocate(4).putInt(123).array())
      assert(first.call(Operation.WriteAllocation(allocation, 0L, value)).isRight)
      assertEquals(
        same.call(Operation.ReadAllocation(allocation, 0L, 4)).map(int(_)),
        Right(123)
      )
      assert(reused.call(Operation.ReadAllocation(allocation, 0L, 4)).isLeft)
      assert(other.call(Operation.ReadAllocation(allocation, 0L, 4)).isLeft)
      val reusedAllocation = register(reused, 4L)
      assertEquals(
        reused.call(Operation.ReadAllocation(
          reusedAllocation,
          0L,
          4
        )).map(int(_)),
        Right(0)
      )
      first.close()
      assertEquals(
        same.call(Operation.ReadAllocation(allocation, 0L, 4)).map(int(_)),
        Right(123)
      )
    }.get
  }

}
