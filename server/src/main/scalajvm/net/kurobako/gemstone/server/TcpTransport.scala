package net.kurobako.gemstone.server

import java.net.InetSocketAddress
import java.net.ServerSocket
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.server.Transport.*
import scala.util.control.NonFatal

private[server] object TcpTransport {
  def listen(host: String, port: Int): Listener = {
    val socket = ServerSocket()
    try {
      socket.bind(InetSocketAddress(host, port))
      TcpListener(socket, host)
    } catch { case NonFatal(error) => socket.close(); throw error }
  }

  private class TcpListener(socket: ServerSocket, host: String) extends Listener {
    val endpoint: Endpoint = Endpoint.Tcp(host, socket.getLocalPort.unsafe[Port])
    def isClosed: Boolean  = socket.isClosed
    def accept(): Channel  = {
      val accepted = socket.accept()
      try {
        TcpKeepAlive(accepted)
        Sockets.TcpChannel(accepted)
      } catch { case NonFatal(error) => accepted.close(); throw error }
    }
    def close(): Unit = socket.close()
  }
}
