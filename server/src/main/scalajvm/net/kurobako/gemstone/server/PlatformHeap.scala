package net.kurobako.gemstone.server

private[server] object PlatformHeap {
  def maximum: Option[Long] = Some(sys.runtime.maxMemory())
}
