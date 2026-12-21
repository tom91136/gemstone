package net.kurobako.gemstone

import net.kurobako.gemstone.collection.*
import scala.util.hashing.MurmurHash3

/** Content identity of a module image, a 64-bit digest of its bytes.
  *
  * The key keeps no reference to the image: a cache entry must not keep a loaded image alive once its parsed value is
  * the only thing callers need. Equality is on the digest, whose collisions are not a practical concern.
  */
final class ImageKey private (private val murmur: Int, private val crc: Int) derives CanEqual {
  override def equals(other: Any): Boolean = other match {
    case that: ImageKey => murmur == that.murmur && crc == that.crc
    case _              => false
  }

  // The CRC32 alone, as before the digest: unequal images may share a bucket, never a key.
  override def hashCode(): Int = crc
}

object ImageKey {
  def apply(bytes: Vec[Byte]): ImageKey = {
    val array = Vec.unsafeByteArray(bytes).getOrElse(Vec.toArray(bytes))
    new ImageKey(MurmurHash3.bytesHash(array), PlatformChecksum.crc32(array))
  }
}
