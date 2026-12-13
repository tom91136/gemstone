package net.kurobako.gemstone.testing

private object host {
  def variable(name: String): Option[String] = sys.env.get(name).filter(_.nonEmpty)

  def availableThreads: Long = sys.runtime.availableProcessors()

  def windows: Boolean =
    System.getProperty("os.name").toLowerCase(java.util.Locale.ROOT).startsWith("windows")
}
