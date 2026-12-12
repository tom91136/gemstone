package net.kurobako.gemstone

import scala.scalanative.posix.sys.utsname
import scala.scalanative.posix.sys.utsnameOps.*
import scala.scalanative.unsafe.*

/** The host's machine architecture, from `uname`: Scala Native has no `os.arch` property. */
private[gemstone] object PlatformArchitecture {
  val aarch64: Boolean = {
    val name = stackalloc[utsname.utsname]()
    if (utsname.uname(name) != 0) false
    else {
      val machine = fromCString(name.machine.at(0))
      machine == "aarch64" || machine == "arm64"
    }
  }
}
