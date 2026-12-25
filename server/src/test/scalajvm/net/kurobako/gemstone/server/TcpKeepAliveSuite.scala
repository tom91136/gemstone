package net.kurobako.gemstone.server

import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.StandardSocketOptions
import jdk.net.ExtendedSocketOptions
import net.kurobako.gemstone.rpc.ExecutionRPC.KeepAliveCount
import net.kurobako.gemstone.rpc.ExecutionRPC.KeepAliveIdleSeconds
import net.kurobako.gemstone.rpc.ExecutionRPC.KeepAliveIntervalSeconds
import net.kurobako.gemstone.testing.*
import scala.util.Using

class TcpKeepAliveSuite extends Suite {

  test("accepted tcp sockets carry the keepalive timing") {
    Using.Manager { use =>
      val loopback = InetAddress.getLoopbackAddress
      val server   = use(ServerSocket(0, 1, loopback))
      val _        = use(Socket(loopback, server.getLocalPort))
      val accepted = use(server.accept())
      TcpKeepAlive(accepted)
      assertEquals(accepted.getOption(StandardSocketOptions.SO_KEEPALIVE).booleanValue, true)
      assertEquals(accepted.getOption(ExtendedSocketOptions.TCP_KEEPIDLE).intValue, KeepAliveIdleSeconds.raw)
      assertEquals(accepted.getOption(ExtendedSocketOptions.TCP_KEEPINTERVAL).intValue, KeepAliveIntervalSeconds.raw)
      assertEquals(accepted.getOption(ExtendedSocketOptions.TCP_KEEPCOUNT).intValue, KeepAliveCount.raw)
    }.get
  }
}
