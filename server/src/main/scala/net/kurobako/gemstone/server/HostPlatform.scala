package net.kurobako.gemstone.server

enum HostPlatform(val id: String) derives CanEqual {
  case Linux  extends HostPlatform("linux")
  case Darwin extends HostPlatform("darwin")

  def library(name: String): String = this match {
    case Linux  => name
    case Darwin => name.replaceFirst("\\.so\\.([0-9]+)$", ".$1.dylib")
  }

  def preloadVariable: String = this match {
    case Linux  => "LD_PRELOAD"
    case Darwin => "DYLD_INSERT_LIBRARIES"
  }

  def libraryPathVariable: String = this match {
    case Linux  => "LD_LIBRARY_PATH"
    case Darwin => "DYLD_LIBRARY_PATH"
  }

  def providers: Set[API] = this match {
    case Linux  => API.values.toSet
    case Darwin => Set(API.OpenCL)
  }

  def preloads: Boolean = this match {
    case Linux  => true
    case Darwin => false
  }

  def frameworkVariable: Option[String] = this match {
    case Linux  => None
    case Darwin => Some("DYLD_FRAMEWORK_PATH")
  }
}

object HostPlatform {
  val current: HostPlatform =
    if (System.getProperty("os.name").toLowerCase(java.util.Locale.ROOT).contains("mac")) HostPlatform.Darwin
    else HostPlatform.Linux
}
