package net.kurobako.gemstone.server

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.net.SocketTimeoutException
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.AddressLayout
import net.kurobako.gemstone.platform.*
import net.kurobako.gemstone.rpc.ExecutionRPC.*
import net.kurobako.gemstone.server.Transport.*
import net.kurobako.gemstone.server.protocol.*
import net.kurobako.gemstone.server.recording.*
import net.kurobako.gemstone.testing.*
import scala.annotation.tailrec
import scala.util.Failure
import scala.util.Try
import scala.util.Using

class TransportSuite extends Suite {

  test("endpoints preserve escaped Unix paths and distinguish bind port zero from a destination") {
    val endpoint = Endpoint.Unix(Path.of("/tmp/socket with # and % and λ").toAbsolutePath)
    assertEquals(Endpoint.parse(endpoint.toString), Right(endpoint))
    assert(Bind.parse("tcp://127.0.0.1:0").isRight)
    assert(Endpoint.parse("tcp://127.0.0.1:0").isLeft)
    for (
      value <- Seq(
        "unix:relative",
        "unix://host/tmp/socket",
        "unix:///tmp/a%00b",
        "tcp://host:1/path",
        "tcp://user@host:1",
        "tcp://host:65536",
        "tcp://host:1?x",
        "ws://host:1"
      )
    )
      assert(Endpoint.parse(value).isLeft, value)
    assertEquals(
      Bind.parse("unix:///tmp/a%00b"),
      Left("invalid endpoint 'unix:///tmp/a%00b': Unix endpoint must not contain a NUL character")
    )
  }

  for (unix <- Seq(false, true)) {
    test(s"RPC registration, allocation transfer, finish and revocation work over unix=$unix") {
      files.temporary { directory =>
        val bind = if (unix) Bind.Unix(directory.resolve("socket with space")) else Bind.Tcp()
        Using.Manager { use =>
          val server     = use(Server.start(Server.Settings(parallelism = 1, bind = bind)))
          val id         = use(Control.register(server.endpoint)).client
          val client     = use(connections.Client(server.endpoint, id))
          val allocation = client.call(Operation.RegisterAllocation(20000L))
            .fold(error => fail(error.message), identity)
          val bytes = Vec.from(Array.tabulate[Byte](20000)(index => (index * 13).toByte))
          assertEquals(client.call(Operation.WriteAllocation(allocation, 0L, bytes)), Right(()))
          assertEquals(client.call(Operation.ReadAllocation(allocation, 0L, 20000)), Right(bytes))
          client.finish()
          val next = use(connections.Client(server.endpoint, id))
          assert(
            next.call(Operation.ReadAllocation(allocation, 0L, 1)).isLeft,
            "finish must release the previous session before acknowledgement"
          )
          assertEquals(next.call(Operation.Ping), Right(()))
          Control.release(server.endpoint, id)
          assert(next.call(Operation.Ping).isLeft, "release revokes an already connected client")
        }.get
        if (unix) assert(!Files.exists(directory.resolve("socket with space")))
      }
    }

    test(s"server shutdown interrupts an idle connection over unix=$unix") {
      files.temporary { directory =>
        val bind   = if (unix) Bind.Unix(directory.resolve("socket")) else Bind.Tcp()
        val server = Server.start(Server.Settings(parallelism = 1, bind = bind))
        Using.resource(Sockets.connect(server.endpoint, 2000)) { channel =>
          try {
            // A completed handshake proves the server accepted this connection before shutdown.
            protocol.hello(DataInputStream(channel.input), DataOutputStream(channel.output), AddressLayout.Host)
            val closed = CompletableFuture.runAsync(() => server.close())
            closed.get(5L, TimeUnit.SECONDS)
            assertEquals(channel.input.read(), -1)
          } finally server.close()
        }
      }
    }

    test(s"recording replays across transports from unix=$unix") {
      files.temporary { directory =>
        val archive = directory.resolve("capture.rpc")
        val bind    = if (unix) Bind.Unix(directory.resolve("record.sock")) else Bind.Tcp()
        Using.resource(Server.start(Server.Settings(parallelism = 1, bind = bind, record = Some(archive)))) { server =>
          Using.resource(connections.Client(server.endpoint, server.client)) { client =>
            assertEquals(client.call(Operation.Ping), Right(()))
            client.finish()
          }
        }
        val target = if (unix) Bind.Tcp() else Bind.Unix(directory.resolve("replay.sock"))
        val report = Replay.run(
          Replay.Options(archive),
          _ => {
            val server = Server.start(Server.Settings(parallelism = 1, bind = target))
            Replay.Target(server.endpoint, () => server.close())
          }
        )
        assertEquals(report.requests.raw, 1)
        assert(Journal.inspect(archive).replayable)
      }
    }

    test(s"writing to a peer-closed socket fails with IOException over unix=$unix") {
      files.temporary { directory =>
        val bind = if (unix) Bind.Unix(directory.resolve("closed.sock")) else Bind.Tcp()
        Using.resource(Sockets.listen(bind)) { listener =>
          Using.resource(Sockets.connect(listener.endpoint, 5000)) { client =>
            Using.resource(listener.accept())(_ => ())
            val payload = Array.fill[Byte](65536)(0x42.toByte)
            val _       = intercept[IOException] {
              (0 until 200).foreach { _ =>
                client.output.write(payload)
                client.output.flush()
              }
            }
          }
        }
      }
    }
  }

  for (
    (bound, host) <- Seq(
      "127.0.0.1" -> "127.0.0.1",
      "localhost" -> "localhost",
      "[::1]"     -> "::1",
      "[::1]"     -> "[::1]",
      "0.0.0.0"   -> "127.0.0.1",
      "0.0.0.0"   -> "::1"
    )
  )
    test(s"a TCP listener on $bound accepts a client of $host and reports its port") {
      Using.resource(Sockets.listen(Bind.Tcp(bound))) { listener =>
        val port = listener.endpoint match {
          case Endpoint.Tcp(name, port) =>
            assertEquals(name, bound)
            port
          case other => fail(s"expected a TCP endpoint, got $other")
        }
        Using.resource(Sockets.connect(Endpoint.Tcp(host, port), 5000)) { client =>
          Using.resource(listener.accept()) { server =>
            client.output.write(Array[Byte](1, 2, 3))
            client.output.flush()
            assertEquals(server.input.readNBytes(3).toVector, Vector[Byte](1, 2, 3))
            server.readTimeout(100)
            val _ = intercept[SocketTimeoutException](server.input.read())
          }
        }
      }
    }

  test("a TCP listener refuses a port in use and a host that does not resolve") {
    Using.resource(Sockets.listen(Bind.Tcp())) { listener =>
      val taken = Bind.parse(listener.endpoint.toString).fold(fail(_), identity)
      val error = intercept[IOException](Sockets.listen(taken))
      assert(error.getMessage.nonEmpty, error)
    }
    val _ = intercept[IOException](Sockets.listen(Bind.Tcp("host.invalid")))
  }

  test("a TCP listener rebinds its port after the server closes an accepted connection first") {
    val bind = Using.resource(Sockets.listen(Bind.Tcp())) { listener =>
      val taken = Bind.parse(listener.endpoint.toString).fold(fail(_), identity)
      Using.resource(Sockets.connect(listener.endpoint, 5000)) { client =>
        val server = listener.accept()
        server.close()
        client.close()
      }
      taken
    }
    Using.resource(listenOnceReleased(bind, monotonicNanos + TimeUnit.SECONDS.toNanos(10)))(_ => ())
  }

  @tailrec private def listenOnceReleased(bind: Bind, deadline: Long): Listener = Try(Sockets.listen(bind)) match {
    case Failure(_: IOException) if monotonicNanos < deadline =>
      Thread.sleep(10)
      listenOnceReleased(bind, deadline)
    case attempt => attempt.get
  }

  for (unix <- Seq(false, true))
    test(s"closing a listener ends a blocked accept over unix=$unix") {
      files.temporary { directory =>
        val listener = Sockets.listen(if (unix) Bind.Unix(directory.resolve("accept.sock")) else Bind.Tcp())
        try {
          val accepted = CompletableFuture[Try[Channel]]()
          Thread { () =>
            val _ = accepted.complete(Try(listener.accept()))
          }.start()
          val _ = intercept[TimeoutException](accepted.get(300L, TimeUnit.MILLISECONDS))
          listener.close()
          accepted.get(5L, TimeUnit.SECONDS) match {
            case Failure(_: IOException) => ()
            case other                   => fail(s"expected the accept to end with an IOException, got $other")
          }
          assert(listener.isClosed)
        } finally listener.close()
      }
    }

  test("Unix listeners preserve existing paths, including paths replaced after binding") {
    files.temporary { directory =>
      val path  = SocketPath.of(directory.resolve("socket"))
      val moved = path.resolveSibling(s"${path.getFileName}.moved")
      try {
        Files.writeString(path, "existing")
        val _ = intercept[IOException](Sockets.listen(Bind.Unix(path)))
        assertEquals(Files.readString(path), "existing")
        Files.delete(path)
        val listener = Sockets.listen(Bind.Unix(path))
        try {
          Files.move(path, moved)
          Files.writeString(path, "replacement")
        } finally {
          listener.close()
          listener.close()
        }
        assertEquals(Files.readString(path), "replacement")
      } finally {
        val _ = Files.deleteIfExists(path)
        val _ = Files.deleteIfExists(moved)
      }
    }
  }

  test("long socket paths bind while another one is in use") {
    files.temporary { directory =>
      val deep = directory.resolve((1 to 6).map(_ => "0123456789abcdef").mkString("/"))
      Files.createDirectories(deep)
      Using.resource(Sockets.listen(Bind.Unix(deep.resolve("first")))) { first =>
        Using.resource(Sockets.listen(Bind.Unix(deep.resolve("second")))) { second =>
          assertNotEquals(first.endpoint, second.endpoint)
        }
      }
    }
  }

  test("a Unix socket under a long temporary directory moves to a short per-user directory") {
    files.temporary { directory =>
      val deep = directory.resolve((1 to 6).map(_ => "0123456789abcdef").mkString("/"))
      Files.createDirectories(deep)
      val requested = deep.resolve("socket")
      Using.resource(Sockets.listen(Bind.Unix(requested))) { listener =>
        val bound = listener.endpoint match {
          case Endpoint.Unix(path) => path
          case other               => fail(s"expected a Unix endpoint, got $other")
        }
        assertEquals(SocketPath.of(bound), bound)
        assertNotEquals(bound, requested)
        Using.resource(Sockets.connect(listener.endpoint, 5000)) { client =>
          Using.resource(listener.accept()) { server =>
            client.output.write(Array[Byte](1, 2, 3))
            client.output.flush()
            assertEquals(server.input.readNBytes(3).toVector, Vector[Byte](1, 2, 3))
          }
        }
      }
      assert(!Files.exists(requested))
    }
  }
}
