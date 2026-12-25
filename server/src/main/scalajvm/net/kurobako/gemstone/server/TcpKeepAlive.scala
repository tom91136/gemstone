package net.kurobako.gemstone.server

import java.net.Socket
import java.net.SocketOption
import java.net.StandardSocketOptions
import jdk.net.ExtendedSocketOptions
import net.kurobako.gemstone.rpc.ExecutionRPC

private[server] object TcpKeepAlive {
  private val timing: List[(SocketOption[Integer], Int)] = List(
    ExtendedSocketOptions.TCP_KEEPIDLE     -> ExecutionRPC.KeepAliveIdleSeconds.raw,
    ExtendedSocketOptions.TCP_KEEPINTERVAL -> ExecutionRPC.KeepAliveIntervalSeconds.raw,
    ExtendedSocketOptions.TCP_KEEPCOUNT    -> ExecutionRPC.KeepAliveCount.raw
  )

  def apply(socket: Socket): Unit = {
    val _         = socket.setOption(StandardSocketOptions.SO_KEEPALIVE, java.lang.Boolean.TRUE)
    val supported = socket.supportedOptions
    timing
      .filter((option, _) => supported.contains(option))
      .foreach((option, seconds) => socket.setOption(option, Integer.valueOf(seconds)))
  }
}
