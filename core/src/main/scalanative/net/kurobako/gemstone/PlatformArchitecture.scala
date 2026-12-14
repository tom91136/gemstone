package net.kurobako.gemstone

import net.kurobako.gemstone.string.*
import scala.scalanative.posix.sys.utsname
import scala.scalanative.posix.sys.utsnameOps.*
import scala.scalanative.unsafe.*

/** The host's machine architecture and platform, from `uname`: Scala Native has no `os.arch` property. */
private[gemstone] object PlatformArchitecture {
  private val host: Option[(String, String)] = {
    val name = stackalloc[utsname.utsname]()
    if (utsname.uname(name) != 0) None
    else Some((fromCString(name.sysname.at(0)), fromCString(name.machine.at(0))))
  }

  val aarch64: Boolean = host.exists {
    case (_, machine) => machine == "aarch64" || machine == "arm64"
  }
  val ppc64le: Boolean = host.exists {
    case (_, machine) => machine == "ppc64le"
  }
  val darwin: Boolean = host.exists {
    case (system, _) => system == "Darwin"
  }
  val windows: Boolean = host.exists {
    case (system, _) => system.toLowerCaseRoot.contains("windows")
  }
}
