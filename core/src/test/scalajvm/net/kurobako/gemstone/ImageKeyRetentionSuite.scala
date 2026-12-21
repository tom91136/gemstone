package net.kurobako.gemstone

import java.lang.ref.WeakReference
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.testing.*

class ImageKeyRetentionSuite extends Suite {
  private def collected(reference: WeakReference[?]): Boolean = {
    val deadline = System.nanoTime() + 10_000_000_000L
    while (Option(reference.get()).isDefined && System.nanoTime() < deadline) {
      System.gc()
      Thread.sleep(10L)
    }
    Option(reference.get()).isEmpty
  }

  private def keyedImage(): (ImageKey, WeakReference[Array[Byte]]) = {
    val image     = Vec.from(Array.tabulate[Byte](1 << 20)(index => index.toByte))
    val reference = WeakReference(Vec.unsafeByteArray(image).get)
    val key       = ImageKey(image)
    assertEquals(key, ImageKey(Vec.from(Vec.unsafeByteArray(image).get)))
    (key, reference)
  }

  test("an image key keeps no reference to the image") {
    val (key, reference) = keyedImage()
    val retained         = !collected(reference)
    // Using the key after the collection keeps it reachable for the whole check.
    assertEquals(key, key)
    assert(!retained, "the image is still reachable from its key")
  }
}
