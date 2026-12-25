package net.kurobako.gemstone.server

import java.io.IOException
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.rpc.ExecutionRPC
import net.kurobako.gemstone.server.Transport.*
import scala.scalanative.unsafe.*

private[server] object TcpTransport {
  @extern
  private object Bindings {
    @blocking
    @name("gemstone_tcp_listen") def listen(host: CString, port: CInt, error: Ptr[CString]): CInt = extern
    @name("gemstone_tcp_port") def port(fd: CInt): CInt                                           = extern
    @blocking
    @name("gemstone_tcp_accept") def accept(fd: CInt, idle: CInt, interval: CInt, count: CInt): CInt = extern
  }

  def listen(host: String, port: Int): Listener = Zone {
    val error = stackalloc[CString]()
    val fd    = Bindings.listen(toCString(host.stripPrefix("[").stripSuffix("]")), port, error)
    if (fd < 0) throw IOException(s"cannot listen on $host:$port: ${fromCString(!error)}")
    val bound = UnixTransport.checked(Bindings.port(fd)).unsafe[Port]
    UnixTransport.listener(fd, Endpoint.Tcp(host, bound), accept, writeTimeout = 0)
  }

  private def accept(fd: Int): Int = Bindings.accept(
    fd,
    ExecutionRPC.KeepAliveIdleSeconds.raw,
    ExecutionRPC.KeepAliveIntervalSeconds.raw,
    ExecutionRPC.KeepAliveCount.raw
  )
}
