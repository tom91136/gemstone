package net.kurobako.gemstone.benchmarks

import cats.syntax.all.*
import java.io.DataInputStream
import java.io.DataOutputStream
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import net.kurobako.gemstone.benchmarks.BenchmarkArguments.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.AddressLayout
import net.kurobako.gemstone.rpc.*
import net.kurobako.gemstone.server.*
import net.kurobako.gemstone.server.Transport.*
import scala.util.Using

/** Persistent RPC round trips; server startup and connection setup are outside the measurement. */
object RPCRoundTripBenchmark {
  private enum SocketKind derives CanEqual {
    case TCP, UDS
  }

  val benchmark: Case = (choice("transport", "tcp" -> SocketKind.TCP, "uds" -> SocketKind.UDS), iterations(10000))
    .mapN((transport, iterations) => _ => run(transport, iterations))

  private def run(transport: SocketKind, iterations: Int > 0): BenchmarkSample = {
    val directory = Files.createTempDirectory("gemstone-rpc-benchmark-")
    try Using.Manager { use =>
        val bind = transport match {
          case SocketKind.TCP => Bind.Tcp()
          case SocketKind.UDS => Bind.Unix(directory.resolve("rpc.sock"))
        }
        val server  = use(Server.start(Server.Settings(parallelism = 1, bind = bind)))
        val channel = use(Sockets.connect(server.endpoint, 10000))
        val input   = DataInputStream(channel.input)
        val output  = DataOutputStream(channel.output)
        protocol.hello(input, output, AddressLayout.Host)
        val operation       = ExecutionRPC.Operation.Ping
        val (name, payload) = Wire.Protocol[ExecutionRPC.Operation].encodePayload(operation, ExecutionRPC.Limits)
          .fold(error => throw IllegalArgumentException(error), identity)
        val tag     = name.getBytes(StandardCharsets.UTF_8)
        val request = ByteBuffer.allocate(ExecutionRPC.RequestHeaderBytes.raw + tag.length + payload.length)
          .putInt(ExecutionRPC.RequestMagic).putLong(server.client.raw)
          .putLong(1L).putLong(1L).putInt(tag.length).putInt(payload.length).put(tag).put(payload).array()
        val reply = operation.replyCodec.encode((), ExecutionRPC.Limits)
          .fold(error => throw IllegalArgumentException(error), identity)
        val expected = ByteBuffer.allocate(ExecutionRPC.ResponseHeaderBytes.raw + reply.length)
          .putInt(ExecutionRPC.ResponseMagic).putInt(0).putInt(reply.length).put(reply).array()
        def exchange(): Unit = RPCRoundTripBenchmark.exchange(input, output, request, expected)
        exchange()
        Measurement.repeat(iterations)(exchange())
      }.get
    finally Files.delete(directory)
  }

  private[benchmarks] def exchange(
      input: DataInputStream,
      output: DataOutputStream,
      request: Array[Byte],
      expected: Array[Byte]
  ): Unit = {
    output.write(request)
    output.flush()
    val maximum = ExecutionRPC.ResponseHeaderBytes.raw + ExecutionRPC.MaximumPayload.raw
    val frame   = protocol.Frame.readResponse(input, maximum)
    val status  = protocol.Frame.integer(frame, ExecutionRPC.ResponseStatusOffset)
    if (status != 0) {
      val message = summon[Wire.Codec[ExecutionRPC.ExecutionFailure]]
        .decode(frame.drop(ExecutionRPC.ResponseHeaderBytes.raw), ExecutionRPC.Limits)
        .fold(detail => s"undecodable failure: $detail", failure => failure.message)
      throw IllegalStateException(s"RPC ping failed with status $status: $message")
    }
    if (!java.util.Arrays.equals(frame, expected))
      throw IllegalStateException(s"unexpected RPC ping reply: ${frame.map(byte => f"$byte%02x").mkString}")
  }
}
