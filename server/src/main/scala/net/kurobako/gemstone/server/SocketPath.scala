package net.kurobako.gemstone.server

import java.nio.charset.StandardCharsets
import java.nio.file.FileAlreadyExistsException
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.Path
import java.nio.file.attribute.PosixFileAttributeView
import java.nio.file.attribute.PosixFilePermissions

/** One rule for Unix socket paths that the host cannot hold in `sockaddr_un.sun_path`.
  *
  * `sun_path` is 104 bytes on Darwin and 108 on Linux, so a socket under a long temporary directory cannot be bound or
  * connected. A path over the shared limit is placed in a short per-user directory under the host temporary directory,
  * named by the FNV-1a hash of the requested path. `native/rpc/platform_posix.cpp` carries the same rule, so the server
  * and the native client derive the same location from the same path.
  */
object SocketPath {

  /** Text bytes every host accepts, with room for the terminator. */
  private val Limit = 100

  private val Offset = 0xcbf29ce484222325L
  private val Prime  = 0x100000001b3L

  def of(path: Path): Path = {
    val text = path.toString
    if (text.getBytes(StandardCharsets.UTF_8).length <= Limit) path
    else directory.resolve(f"${hash(text)}%016x.sock")
  }

  private def hash(text: String): Long =
    text.getBytes(StandardCharsets.UTF_8).foldLeft(Offset)((value, byte) => (value ^ (byte & 0xffL)) * Prime)

  /** The login name as `native/rpc` reads it, reduced to the characters both sides accept. */
  private def owner: String = {
    val raw = sys.env.get("USER").orElse(sys.env.get("USERNAME")).getOrElse("user")
    raw.map { character =>
      if (character < 128 && (character.isLetterOrDigit || character == '-' || character == '.' || character == '_'))
        character
      else '_'
    }
      .take(32)
  }

  /** A short private directory per user, created on first use and left for the next socket. */
  private def directory: Path = {
    val base =
      if (java.io.File.separatorChar == '\\') Path.of(System.getProperty("java.io.tmpdir"))
      else Path.of("/tmp")
    val path = base.resolve(s"gemstone-$owner")
    try Files.createDirectory(path)
    catch { case _: FileAlreadyExistsException => () }
    if (!Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS)) throw java.io.IOException(s"$path is not a directory")
    Option(Files.getFileAttributeView(path, classOf[PosixFileAttributeView])).foreach { view =>
      view.setPermissions(PosixFilePermissions.fromString("rwx------"))
    }
    path
  }
}
