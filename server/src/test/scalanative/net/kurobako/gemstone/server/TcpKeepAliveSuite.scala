package net.kurobako.gemstone.server

import net.kurobako.gemstone.rpc.ExecutionRPC.KeepAliveCount
import net.kurobako.gemstone.rpc.ExecutionRPC.KeepAliveIdleSeconds
import net.kurobako.gemstone.rpc.ExecutionRPC.KeepAliveIntervalSeconds
import net.kurobako.gemstone.server.Transport.*
import net.kurobako.gemstone.testing.*
import scala.scalanative.posix.netinet.in.IPPROTO_TCP
import scala.scalanative.posix.netinet.tcp.TCP_NODELAY
import scala.scalanative.posix.sys.socket
import scala.scalanative.unsafe.*
import scala.util.Using

@extern
private object TcpOptions {
  @name("gemstone_tcp_keepidle") def keepIdle: CInt   = extern
  @name("gemstone_tcp_keepintvl") def keepIntvl: CInt = extern
  @name("gemstone_tcp_keepcnt") def keepCount: CInt   = extern
}

class TcpKeepAliveSuite extends Suite {

  private def option(fd: Int, level: Int, name: Int): Int = {
    val value  = stackalloc[CInt]()
    val length = stackalloc[socket.socklen_t]()
    !length = sizeof[CInt].toUInt
    assertEquals(socket.getsockopt(fd, level, name, value, length), 0)
    !value
  }

  test("accepted tcp sockets carry the keepalive timing and send without delay") {
    Using.Manager { use =>
      val listener = use(Sockets.listen(Bind.Tcp("127.0.0.1", 0)))
      val _        = use(Sockets.connect(listener.endpoint, 5000))
      val accepted = use(listener.accept())
      val fd       = UnixTransport.descriptor(accepted).getOrElse(fail("accepted channel has no descriptor"))
      assertEquals(
        (
          option(fd, socket.SOL_SOCKET, socket.SO_KEEPALIVE) != 0,
          option(fd, IPPROTO_TCP, TcpOptions.keepIdle),
          option(fd, IPPROTO_TCP, TcpOptions.keepIntvl),
          option(fd, IPPROTO_TCP, TcpOptions.keepCount),
          option(fd, IPPROTO_TCP, TCP_NODELAY) != 0
        ),
        (true, KeepAliveIdleSeconds.raw, KeepAliveIntervalSeconds.raw, KeepAliveCount.raw, true)
      )
    }.get
  }
}
