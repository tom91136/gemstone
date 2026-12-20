package net.kurobako.gemstone.server

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.rpc.*
import net.kurobako.gemstone.rpc.ExecutionRPC.*
import net.kurobako.gemstone.server.Transport.*
import net.kurobako.gemstone.server.recording.*
import net.kurobako.gemstone.testing.*
import scala.util.Using

class ConnectionSuite extends Suite {
  private def frame: Array[Byte] = {
    val (operation, payload) =
      Wire.Protocol[Operation].encodePayload(Operation.EnableHostMemory, ExecutionRPC.Limits).toOption.get
    helloFrame(ExecutionRPC.Schema.canonical) ++
      connections.requestFrame(client = 1L, process = 1L, incarnation = 1L, operation, payload)
  }

  private class StreamsChannel(val input: InputStream, val output: OutputStream) extends Channel {
    def readTimeout(value: Int >= 0): Unit = ()
    def isClosed: Boolean                  = false
    def close(): Unit                      = ()
  }

  for (recording <- List(false, true))
    test(s"a response write failure closes the connection without attempting a second response, recording=$recording") {
      val attempts = AtomicInteger()
      class FailingOutput extends OutputStream {
        private val helloBytes               = AtomicInteger()
        override def write(value: Int): Unit =
          if (helloBytes.incrementAndGet() > 8) { attempts.incrementAndGet(); throw IOException("broken output") }
      }
      val output = FailingOutput()
      files.temporary { directory =>
        val archive = directory.resolve("capture.msgpack")
        Using.resource(Journal.Writer(archive, Journal.Header(Journal.ExecutionProfile(1000L, 1)))) {
          writer =>
            Using.resource(Clients(
              _ => ExecutionSession(Nil, layout = AddressLayout.Host),
              client => writer.clientClosed(client)
            )) { clients =>
              Connection.serve(
                StreamsChannel(ByteArrayInputStream(frame), output),
                clients,
                1000,
                Option.when(recording)(writer),
                () => ()
              )
              assertEquals(attempts.get(), 1)
            }
        }
        if (recording) Using.resource(Journal.open(archive)) { reader =>
          assert(!reader.summary.replayable)
          assertEquals(reader.events.count(_.kind == Journal.Kind.Response), 0)
        }
      }
    }

  private class HeartbeatOutput extends ByteArrayOutputStream {
    private val observed = CountDownLatch(2)

    override def write(value: Int): Unit = synchronized {
      super.write(value)
      if (count >= 4 && ByteBuffer.wrap(buf, count - 4, 4).getInt == ExecutionRPC.HeartbeatMagic) observed.countDown()
    }

    override def write(bytes: Array[Byte], offset: Int, length: Int): Unit = synchronized {
      for (index <- offset until offset + length) write(bytes(index))
    }

    def awaitHeartbeats(): Unit = observed.await()
  }

  private def serveWithSlowFactory(output: ByteArrayOutputStream)(before: => Unit): DataInputStream = {
    Using.resource(Clients { _ =>
      before
      ExecutionSession(Nil, layout = AddressLayout.Host)
    }) { clients =>
      Connection.serve(StreamsChannel(ByteArrayInputStream(frame), output), clients, 1000, None, () => ())
    }
    val input = DataInputStream(ByteArrayInputStream(output.toByteArray))
    assertEquals(input.readInt(), ExecutionRPC.HelloResponseMagic)
    assertEquals(input.readInt(), 0)
    assertEquals(helloMessage(input), "")
    input
  }

  test("a request executing past the heartbeat interval is preceded by heartbeats") {
    val output     = HeartbeatOutput()
    val input      = serveWithSlowFactory(output)(output.awaitHeartbeats())
    val heartbeats = Iterator.continually(input.readInt()).takeWhile(_ == ExecutionRPC.HeartbeatMagic).size
    assert(heartbeats >= 2, s"heartbeats=$heartbeats")
  }

  test("a request answered within the heartbeat interval is not preceded by heartbeats") {
    val input = serveWithSlowFactory(ByteArrayOutputStream())(())
    assertEquals(input.readInt(), ExecutionRPC.ResponseMagic)
    assertEquals(input.readInt(), 0)
  }

  test("heartbeat closes promptly across concurrent cycles and failed writes") {
    val failed  = CountDownLatch(1)
    val failing = new OutputStream {
      override def write(value: Int): Unit = {
        failed.countDown()
        throw IOException("peer closed")
      }
      override def write(bytes: Array[Byte], offset: Int, length: Int): Unit = {
        failed.countDown()
        throw IOException("peer closed")
      }
    }
    Using.resource(Heartbeat(failing)) { heartbeat =>
      heartbeat.begin()
      assert(failed.await(5L, TimeUnit.SECONDS))
    }

    val workers = 8
    val done    = CountDownLatch(workers)
    val threads = Vector.tabulate(workers) { index =>
      val thread = Thread(
        () =>
          try
            (0 until 20).foreach { round =>
              Using.resource(Heartbeat(ByteArrayOutputStream())) { heartbeat =>
                heartbeat.begin()
                if ((index + round) % 2 == 0) heartbeat.respond(())
              }
            }
          finally done.countDown(),
        s"heartbeat-close-$index"
      )
      thread.setDaemon(true)
      thread.start()
      thread
    }
    assert(done.await(15L, TimeUnit.SECONDS))
    threads.foreach(_.join(1000L))
  }

  test("a session factory failure is an execution failure, not malformed input") {
    val output = ByteArrayOutputStream()
    Using.resource(Clients(_ => throw IllegalStateException("factory failed"))) { clients =>
      Connection.serve(StreamsChannel(ByteArrayInputStream(frame), output), clients, 1000, None, () => ())
    }
    val input = DataInputStream(ByteArrayInputStream(output.toByteArray))
    assertEquals(input.readInt(), ExecutionRPC.HelloResponseMagic)
    assertEquals(input.readInt(), 0)
    assertEquals(helloMessage(input), "")
    assertEquals(input.readInt(), ExecutionRPC.ResponseMagic)
    assertEquals(input.readInt(), 1)
    val error = summon[Wire.Codec[ExecutionFailure]].decode(input.readNBytes(input.readInt()), ExecutionRPC.Limits)
    assertEquals(error, Right(ExecutionFailure.Failed("factory failed")))
    assertEquals(input.read(), -1)
  }

  for (unix <- Seq(false, true)) test(s"idle connections survive but incomplete frames time out unix=$unix") {
    files.temporary { directory =>
      val bind = if (unix) Bind.Unix(directory.resolve("socket")) else Bind.Tcp()
      Using.resource(Server.start(Server.Settings(parallelism = 1, requestTimeoutMillis = 100, bind = bind))) { server =>
        Using.resource(Sockets.connect(server.endpoint, 5000)) { socket =>
          Thread.sleep(200)
          socket.output.write(frame)
          socket.output.flush()
          val input = DataInputStream(socket.input)
          assertEquals(input.readInt(), ExecutionRPC.HelloResponseMagic)
          assertEquals(input.readInt(), 0)
          assertEquals(helloMessage(input), "")
          assertEquals(input.readInt(), ExecutionRPC.ResponseMagic)
          assertEquals(input.readInt(), 0)
          input.readNBytes(input.readInt())
          socket.output.write(0x47)
          socket.output.flush()
          assertEquals(input.read(), -1)
        }
      }
    }
  }

  test("the first accepted request binds identity even when its session construction fails") {
    val (operation, payload) =
      Wire.Protocol[Operation].encodePayload(Operation.EnableHostMemory, ExecutionRPC.Limits).toOption.get
    val factories = AtomicInteger()
    val output    = ByteArrayOutputStream()
    Using.resource(Clients { _ =>
      if (factories.incrementAndGet() == 1) throw IllegalStateException("factory failed")
      ExecutionSession(Nil, layout = AddressLayout.Host)
    }) { clients =>
      Connection.serve(
        StreamsChannel(
          ByteArrayInputStream(frame ++
            connections.requestFrame(client = 1L, process = 2L, incarnation = 1L, operation, payload)),
          output
        ),
        clients,
        1000,
        None,
        () => ()
      )
    }
    val input = DataInputStream(ByteArrayInputStream(output.toByteArray))
    assertEquals(input.readInt(), ExecutionRPC.HelloResponseMagic)
    assertEquals(input.readInt(), 0)
    assertEquals(helloMessage(input), "")
    val failures = List.fill(2) {
      assertEquals(input.readInt(), ExecutionRPC.ResponseMagic)
      assertEquals(input.readInt(), 1)
      summon[Wire.Codec[ExecutionFailure]].decode(input.readNBytes(input.readInt()), ExecutionRPC.Limits)
    }
    assertEquals(
      failures,
      List(
        Right(ExecutionFailure.Failed("factory failed")),
        Right(ExecutionFailure.InvalidRequest("a connection cannot change client or process identity"))
      )
    )
    assertEquals(factories.get(), 1)
  }

  test("an out of memory error is reported against the server heap and the connection continues") {
    val (operation, payload) =
      Wire.Protocol[Operation].encodePayload(Operation.EnableHostMemory, ExecutionRPC.Limits).toOption.get
    val factories = AtomicInteger()
    val output    = ByteArrayOutputStream()
    Using.resource(Clients { _ =>
      if (factories.incrementAndGet() == 1) throw OutOfMemoryError("Java heap space")
      ExecutionSession(Nil, layout = AddressLayout.Host)
    }) { clients =>
      Connection.serve(
        StreamsChannel(
          ByteArrayInputStream(frame ++
            connections.requestFrame(client = 1L, process = 1L, incarnation = 1L, operation, payload)),
          output
        ),
        clients,
        1000,
        None,
        () => ()
      )
    }
    val input = DataInputStream(ByteArrayInputStream(output.toByteArray))
    assertEquals(input.readInt(), ExecutionRPC.HelloResponseMagic)
    assertEquals(input.readInt(), 0)
    assertEquals(helloMessage(input), "")
    assertEquals(input.readInt(), ExecutionRPC.ResponseMagic)
    assertEquals(input.readInt(), 1)
    val error = summon[Wire.Codec[ExecutionFailure]].decode(input.readNBytes(input.readInt()), ExecutionRPC.Limits)
    assert(
      error.exists {
        case ExecutionFailure.OutOfResources(detail) => detail.contains("server heap")
        case _                                       => false
      },
      error
    )
    assertEquals(input.readInt(), ExecutionRPC.ResponseMagic)
    assertEquals(input.readInt(), 0)
    val _ = input.readNBytes(input.readInt())
  }

  test("recording retains the request and response when session construction fails") {
    files.temporary { directory =>
      val archive = directory.resolve("capture.msgpack")
      Using.resource(Journal.Writer(archive, Journal.Header(Journal.ExecutionProfile(1000L, 1)))) { writer =>
        Using.resource(Clients(
          _ => throw IllegalStateException("factory failed"),
          client => writer.clientClosed(client)
        )) { clients =>
          Connection.serve(
            StreamsChannel(ByteArrayInputStream(frame), ByteArrayOutputStream()),
            clients,
            1000,
            Some(writer),
            () => ()
          )
        }
      }
      Using.resource(Journal.open(archive)) { reader =>
        assert(reader.summary.replayable)
        assertEquals(reader.summary.frames.raw, 3)
        assertEquals(reader.events.count(_.kind == Journal.Kind.Hello), 1)
        assertEquals(reader.events.count(_.kind == Journal.Kind.Request), 1)
        assertEquals(reader.events.count(_.kind == Journal.Kind.Response), 1)
      }
    }
  }
  private def helloFrame(schema: String, base: Long = AddressLayout.ReservedBase): Array[Byte] = {
    val bytes = schema.getBytes(StandardCharsets.UTF_8)
    ByteBuffer.allocate(
      16 + bytes.length
    ).putInt(ExecutionRPC.HelloMagic).putLong(base).putInt(bytes.length).put(bytes).array()
  }

  private def helloMessage(input: DataInputStream): String = {
    val size = input.readInt()
    String(input.readNBytes(size), StandardCharsets.UTF_8)
  }

  private def serveBytes(bytes: Array[Byte], factories: AtomicInteger): Array[Byte] = {
    val output = ByteArrayOutputStream()
    Using.resource(Clients { _ => factories.incrementAndGet(); ExecutionSession(Nil, layout = AddressLayout.Host) }) {
      clients =>
        Connection.serve(StreamsChannel(ByteArrayInputStream(bytes), output), clients, 1000, None, () => ())
    }
    output.toByteArray
  }

  test("schema mismatch is rejected before a session can be created") {
    val factories = AtomicInteger()
    // Same operations, different field representation.
    val changed = ExecutionRPC.Schema.canonical.replace("i64", "i32")
    assertNotEquals(changed, ExecutionRPC.Schema.canonical)
    val result = serveBytes(helloFrame(changed) ++ frame, factories)
    val input  = DataInputStream(ByteArrayInputStream(result))
    assertEquals(input.readInt(), ExecutionRPC.HelloResponseMagic)
    assertEquals(input.readInt(), 1)
    assert(helloMessage(input).contains("schema differs"))
    assertEquals(input.read(), -1)
    assertEquals(factories.get(), 0)
  }

  test("an unknown address layout is refused and names its base") {
    val factories = AtomicInteger()
    val other     = AddressLayout.ReservedBase ^ 0x1000L
    val result    = serveBytes(helloFrame(ExecutionRPC.Schema.canonical, other), factories)
    val input     = DataInputStream(ByteArrayInputStream(result))
    assertEquals(input.readInt(), ExecutionRPC.HelloResponseMagic)
    assertEquals(input.readInt(), 2)
    val message = helloMessage(input)
    assertEquals(message, f"unknown guest address layout: reserved base 0x$other%016x")
    assertEquals(input.read(), -1)
    assertEquals(factories.get(), 0)
  }

  test("every generated address layout is accepted") {
    for (layout <- AddressLayout.all) {
      val factories = AtomicInteger()
      val result    = serveBytes(helloFrame(ExecutionRPC.Schema.canonical, layout.reservedBase), factories)
      val input     = DataInputStream(ByteArrayInputStream(result))
      assertEquals(input.readInt(), ExecutionRPC.HelloResponseMagic)
      assertEquals(input.readInt(), 0)
      assertEquals(helloMessage(input), "")
      assertEquals(input.read(), -1)
    }
  }

  test("the client sends its reserved base and shows the server's refusal") {
    val reply       = ByteArrayOutputStream()
    val message     = "unknown guest address layout: reserved base 0x0000000000000000"
    val bytes       = message.getBytes(StandardCharsets.UTF_8)
    val replyOutput = DataOutputStream(reply)
    replyOutput.writeInt(ExecutionRPC.HelloResponseMagic)
    replyOutput.writeInt(2)
    replyOutput.writeInt(bytes.length)
    replyOutput.write(bytes)
    val sent  = ByteArrayOutputStream()
    val error = intercept[IOException] {
      protocol.hello(
        DataInputStream(ByteArrayInputStream(reply.toByteArray)),
        DataOutputStream(sent),
        AddressLayout.Host
      )
    }
    assert(error.getMessage.contains(message), error.getMessage)
    val sentInput = DataInputStream(ByteArrayInputStream(sent.toByteArray))
    assertEquals(sentInput.readInt(), ExecutionRPC.HelloMagic)
    assertEquals(sentInput.readLong(), AddressLayout.ReservedBase)
  }

  test("a hello with an older magic is refused instead of being read as a base") {
    val factories = AtomicInteger()
    val schema    = ExecutionRPC.Schema.canonical.getBytes(StandardCharsets.UTF_8)
    val base      = AddressLayout.ReservedBase
    // the older hello was magic, schema size, schema; a new server reads size and the first schema bytes as the base
    val older = ByteBuffer.allocate(16 + schema.length)
      .putInt(0x474d4833)
      .putInt((base >>> 32).toInt)
      .putInt(base.toInt)
      .putInt(schema.length)
      .put(schema)
      .array()
    assertEquals(serveBytes(older, factories).length, 0)
    assertEquals(factories.get(), 0)
  }

  test("a foreign hello reply is reported by its magic, not as a bad message size") {
    val reply  = ByteArrayOutputStream()
    val output = DataOutputStream(reply)
    output.writeInt(0x12345678)
    output.writeInt(0)
    val error = intercept[IOException] {
      protocol.hello(
        DataInputStream(ByteArrayInputStream(reply.toByteArray)),
        DataOutputStream(ByteArrayOutputStream()),
        AddressLayout.Host
      )
    }
    assert(error.getMessage.contains("0x12345678"), error.getMessage)
  }

  test("schema negotiation is required once and cannot be repeated") {
    val factories = AtomicInteger()
    val hello     = helloFrame(ExecutionRPC.Schema.canonical)
    assertEquals(serveBytes(frame.drop(hello.length), factories).length, 0)
    assertEquals(serveBytes(hello ++ hello, factories).length, 12)
    assertEquals(factories.get(), 0)
  }

  test("one schema negotiation permits multiple ordered requests") {
    val factories = AtomicInteger()
    val hello     = helloFrame(ExecutionRPC.Schema.canonical)
    val response  = serveBytes(frame ++ frame.drop(hello.length), factories)
    val input     = DataInputStream(ByteArrayInputStream(response))
    assertEquals(input.readInt(), ExecutionRPC.HelloResponseMagic)
    assertEquals(input.readInt(), 0)
    assertEquals(helloMessage(input), "")
    for (_ <- 0 until 2) {
      assertEquals(input.readInt(), ExecutionRPC.ResponseMagic)
      assertEquals(input.readInt(), 0)
      assertEquals(input.readNBytes(input.readInt()).toVector, Vector(0x90.toByte))
    }
    assertEquals(input.read(), -1)
    assertEquals(factories.get(), 1)
  }

  test("schema lengths are bounded before reading their bytes") {
    val factories = AtomicInteger()
    for (size <- Seq(-1, 0, ExecutionRPC.MaximumSchemaBytes.raw + 1)) {
      val prefix =
        ByteBuffer.allocate(16).putInt(ExecutionRPC.HelloMagic).putLong(AddressLayout.ReservedBase).putInt(size).array()
      assertEquals(serveBytes(prefix, factories).length, 0)
    }
    assertEquals(factories.get(), 0)
  }

  test("unknown string tags fail without executing an operation") {
    val factories = AtomicInteger()
    val request   = frame.clone()
    val tagOffset = helloFrame(ExecutionRPC.Schema.canonical).length + ExecutionRPC.RequestHeaderBytes
    request(tagOffset) = 'X'.toByte
    val input = DataInputStream(ByteArrayInputStream(serveBytes(request, factories)))
    assertEquals(input.readInt(), ExecutionRPC.HelloResponseMagic)
    assertEquals(input.readInt(), 0)
    assertEquals(helloMessage(input), "")
    assertEquals(input.readInt(), ExecutionRPC.ResponseMagic)
    assertEquals(input.readInt(), 1)
    val error = summon[Wire.Codec[ExecutionFailure]].decode(input.readNBytes(input.readInt()), ExecutionRPC.Limits)
    assert(error.exists {
      case ExecutionFailure.InvalidRequest(message) => message.contains("unknown Operation operation tag")
      case _                                        => false
    })
    assertEquals(input.read(), -1)
  }

  test("schema negotiation does not consume the recorded request frame budget") {
    files.temporary { directory =>
      val archive = directory.resolve("capture.msgpack")
      val header  = Journal.Header(
        Journal.ExecutionProfile(1000L, 1),
        Journal.Limits(maxFrameBytes = Journal.FrameByteSize(128))
      )
      Using.resource(Journal.Writer(archive, header)) { writer =>
        Using.resource(Clients(
          _ => ExecutionSession(Nil, layout = AddressLayout.Host),
          client => writer.clientClosed(client)
        )) { clients =>
          Connection.serve(
            StreamsChannel(ByteArrayInputStream(frame), ByteArrayOutputStream()),
            clients,
            1000,
            Some(writer),
            () => ()
          )
        }
      }
      Using.resource(Journal.open(archive)) { reader =>
        assert(reader.summary.replayable)
        assertEquals(reader.summary.frames.raw, 3)
        assertEquals(reader.summary.header.schema, ExecutionRPC.Schema.canonical)
      }
    }
  }

}
