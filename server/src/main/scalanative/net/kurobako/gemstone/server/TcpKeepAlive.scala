package net.kurobako.gemstone.server

import java.net.Socket

private[server] object TcpKeepAlive {
  def apply(socket: Socket): Unit = socket.setKeepAlive(true)
}
