package net.kurobako.gemstone

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Files
import java.nio.file.Path

private object PlatformPageSize {
  private inline val AuxvPageSize = 6L

  val bytes: Int =
    if (sys.props("os.name") == "Linux") linux()
    else if (sys.props("os.name") == "Mac OS X" && sys.props("os.arch") == "aarch64") 16384
    else 4096

  private def linux(): Int = {
    val words = ByteBuffer.wrap(Files.readAllBytes(Path.of("/proc/self/auxv"))).order(ByteOrder.nativeOrder())
    @annotation.tailrec
    def next(): Int =
      if (words.remaining() < 2 * java.lang.Long.BYTES) 0
      else {
        val kind  = words.getLong()
        val value = words.getLong()
        if (kind == AuxvPageSize) value.toInt else next()
      }
    val found = next()
    if (found > 0) found else 4096
  }
}
