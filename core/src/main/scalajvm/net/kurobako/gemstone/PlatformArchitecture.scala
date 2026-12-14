package net.kurobako.gemstone

/** The host's machine architecture, as the JVM reports it. */
private[gemstone] object PlatformArchitecture {
  val aarch64: Boolean = System.getProperty("os.arch") match {
    case "aarch64" | "arm64" => true
    case _                   => false
  }
  val ppc64le: Boolean = System.getProperty("os.arch") match {
    case "ppc64le" => true
    case _         => false
  }
  val darwin: Boolean  = System.getProperty("os.name").toLowerCase(java.util.Locale.ROOT).contains("mac")
  val windows: Boolean = System.getProperty("os.name").toLowerCase(java.util.Locale.ROOT).contains("windows")
}
