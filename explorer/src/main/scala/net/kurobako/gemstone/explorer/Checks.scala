package net.kurobako.gemstone.explorer

import net.kurobako.gemstone.vm.ConcurrencyChecks
import scala.util.Try

/** `GEMSTONE_CHECKS` for the explorer, parsed as the server parses it. Scala.js has no process environment, so there it
  * takes the default.
  */
private[explorer] object Checks {
  def from(values: Map[String, String]): ConcurrencyChecks =
    ConcurrencyChecks.fromEnvironment(values).getOrElse(ConcurrencyChecks.Off)

  def current: ConcurrencyChecks = from(Try(sys.env).getOrElse(Map.empty))
}
