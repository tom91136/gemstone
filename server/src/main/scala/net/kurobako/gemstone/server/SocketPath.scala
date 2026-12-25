package net.kurobako.gemstone.server

import java.io.File
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.FileAlreadyExistsException
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.Path
import java.nio.file.attribute.PosixFileAttributeView
import java.nio.file.attribute.PosixFilePermissions

object SocketPath {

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

  private def owner: String = {
    val raw = sys.env.get("USER").orElse(sys.env.get("USERNAME")).getOrElse("user")
    raw.map { character =>
      if (character < 128 && (character.isLetterOrDigit || character == '-' || character == '.' || character == '_'))
        character
      else '_'
    }
      .take(32)
  }

  private def directory: Path = {
    val base = if (File.separatorChar == '\\') Path.of(sys.props("java.io.tmpdir")) else Path.of("/tmp")
    val path = base.resolve(s"gemstone-$owner")
    try Files.createDirectories(path)
    catch { case _: FileAlreadyExistsException => () }
    if (!Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS)) throw IOException(s"$path is not a directory")
    Option(Files.getFileAttributeView(path, classOf[PosixFileAttributeView])).foreach { view =>
      view.setPermissions(PosixFilePermissions.fromString("rwx------"))
    }
    path
  }
}
