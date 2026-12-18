package net.kurobako.gemstone

import net.kurobako.gemstone.collection.*

/** Content identity of a module image. The CRC32 is computed once, so large images are not rescanned by lookups, and
  * equality still compares every byte.
  */
case class ImageKey(bytes: Vec[Byte]) derives CanEqual {
  private val hash = PlatformChecksum.crc32(Vec.unsafeByteArray(bytes).getOrElse(Vec.toArray(bytes)))

  override def hashCode(): Int = hash
}
