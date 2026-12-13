package net.kurobako.gemstone.server

import scala.scalanative.runtime.GC

private[server] object PlatformHeap {
  def maximum: Option[Long] = sys.env.get("GC_MAXIMUM_HEAP_SIZE").map(_ => GC.getMaxHeapSize().toLong)
}
