package net.kurobako.gemstone.server

import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.Path
import java.nio.file.attribute.BasicFileAttributes
import java.util.concurrent.atomic.AtomicBoolean
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.server.Transport.*
import scala.util.control.NonFatal

/** Opens TCP and Unix socket channels for endpoints. */
object Sockets {

  /** Socket adapter also keeps TCP options out of the RPC connection loop. */
  private[server] class TcpChannel(socket: Socket) extends Channel {
    socket.setTcpNoDelay(true)
    def input: InputStream                        = socket.getInputStream
    def output: OutputStream                      = socket.getOutputStream
    def readTimeout(milliseconds: Int >= 0): Unit = socket.setSoTimeout(milliseconds)
    def isClosed: Boolean                         = socket.isClosed
    def close(): Unit                             = socket.close()
  }

  def connect(endpoint: Endpoint, timeoutMillis: Int > 0): Channel = endpoint match {
    case Endpoint.Tcp(host, port) =>
      val socket = Socket()
      try {
        socket.connect(InetSocketAddress(host.stripPrefix("[").stripSuffix("]"), port.raw), timeoutMillis)
        val channel = TcpChannel(socket)
        channel.readTimeout(timeoutMillis.widen[Int >= 0])
        channel
      } catch {
        case NonFatal(error) => socket.close(); throw error
      }
    case Endpoint.Unix(path) => UnixTransport.connect(SocketPath.of(path), timeoutMillis)
  }

  def listen(bind: Bind): Listener = bind match {
    case Bind.Tcp(host, port) => TcpTransport.listen(host, port)
    case Bind.Unix(requested) =>
      val path = SocketPath.of(requested)
      require(path.isAbsolute, "Unix listener path must be absolute")
      // Never unlink a pre-existing path: it may belong to another running server.
      val created  = !Files.exists(path, LinkOption.NOFOLLOW_LINKS)
      val listener = UnixTransport.listen(path)
      val owner    = try Files.readAttributes(path, classOf[BasicFileAttributes], LinkOption.NOFOLLOW_LINKS).fileKey()
      catch {
        case NonFatal(error) =>
          try listener.close()
          catch { case NonFatal(cleanup) => error.addSuppressed(cleanup) }
          throw error
      }
      UnixListener(listener, path, owner, created)
  }

  /** Removes the socket file on close only while it is still the one this listener bound. */
  private class UnixListener(listener: Listener, path: Path, owner: AnyRef, created: Boolean) extends Listener {
    private val closed     = AtomicBoolean(false)
    val endpoint: Endpoint = Endpoint.Unix(path)
    def isClosed: Boolean  = listener.isClosed
    def accept(): Channel  = listener.accept()

    @SuppressWarnings(Array("scalafix:DisableSyntax.null"))
    private def owned(): Boolean =
      if (owner != null)
        java.util.Objects.equals(
          Files.readAttributes(path, classOf[BasicFileAttributes], LinkOption.NOFOLLOW_LINKS).fileKey(),
          owner
        )
      else created && !Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)

    def close(): Unit = if (closed.compareAndSet(false, true)) {
      try listener.close()
      finally if (Files.exists(path, LinkOption.NOFOLLOW_LINKS) && owned()) Files.deleteIfExists(path): Unit
    }
  }
}
