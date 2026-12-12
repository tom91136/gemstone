package net.kurobako.gemstone.benchmarks

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.nio.ByteBuffer
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.rpc.*
import net.kurobako.gemstone.testing.*

class RPCRoundTripSuite extends Suite {
  private val expected = ByteBuffer.allocate(ExecutionRPC.ResponseHeaderBytes.raw)
    .putInt(ExecutionRPC.ResponseMagic).putInt(0).putInt(0).array()

  private def exchange(stream: Array[Byte], expected: Array[Byte] = expected): Unit =
    RPCRoundTripBenchmark.exchange(
      DataInputStream(ByteArrayInputStream(stream)),
      DataOutputStream(ByteArrayOutputStream()),
      Array[Byte](1),
      expected
    )

  test("passes over heartbeats ahead of the ping reply") {
    val stream = ByteBuffer.allocate(Integer.BYTES * 3 + expected.length)
      .putInt(ExecutionRPC.HeartbeatMagic).putInt(ExecutionRPC.HeartbeatMagic).putInt(ExecutionRPC.HeartbeatMagic)
      .put(expected).array()
    exchange(stream)
  }

  test("reports the server status and message") {
    val encoded = summon[Wire.Codec[ExecutionRPC.ExecutionFailure]]
      .encoded(ExecutionRPC.ExecutionFailure.Failed("execution session failed"), ExecutionRPC.Limits)
      .fold(fail(_), identity)
    val payload = java.util.Arrays.copyOf(encoded.bytes, encoded.length)
    val stream  = ByteBuffer.allocate(ExecutionRPC.ResponseHeaderBytes.raw + payload.length)
      .putInt(ExecutionRPC.ResponseMagic).putInt(1).putInt(payload.length).put(payload).array()
    val error = intercept[IllegalStateException](exchange(stream, Array.emptyByteArray))
    assert(error.getMessage.contains("status 1"))
    assert(error.getMessage.contains("execution session failed"))
  }
}
