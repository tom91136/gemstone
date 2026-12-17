package net.kurobako.gemstone.codegen

import java.nio.file.Files
import java.nio.file.Path
import java.security.DigestInputStream
import java.security.MessageDigest
import java.util.HexFormat
import scala.util.Using

object Digest {
  def sha256(bytes: Array[Byte]): String =
    HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes))

  def sha256(path: Path): String = {
    val digest = MessageDigest.getInstance("SHA-256")
    val _      = Using.resource(DigestInputStream(Files.newInputStream(path), digest))(
      _.transferTo(java.io.OutputStream.nullOutputStream())
    )
    HexFormat.of().formatHex(digest.digest())
  }
}
