package net.kurobako.gemstone

/** JavaScript never hosts the native shims, so the layout only has to be a well-formed set of addresses. */
private[gemstone] object PlatformArchitecture {
  val aarch64: Boolean = false
  val ppc64le: Boolean = false
  val darwin: Boolean  = false
  val windows: Boolean = false
}
