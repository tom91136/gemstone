package net.kurobako.gemstone.server

import scala.util.matching.Regex

enum HostPlatform derives CanEqual {
  case Linux, Darwin, Windows

  def library(name: String): String = this match {
    case Linux   => name
    case Darwin  => name.replaceFirst("\\.so\\.([0-9]+)$", ".$1.dylib")
    case Windows => HostPlatform.windowsLibraries.getOrElse(name, HostPlatform.windowsLibrary(name))
  }

  def executable(name: String): String = this match {
    case Windows => s"$name.exe"
    case _       => name
  }

  def variable(environment: Map[String, String], name: String): Option[String] = this match {
    case Windows => environment.collectFirst { case (key, value) if key.equalsIgnoreCase(name) => value }
    case _       => environment.get(name)
  }

  def argument(value: String): String = this match {
    case Windows if value.isEmpty || value.exists(" \t\"".contains(_)) =>
      val escaped = """(\\*)"""".r.replaceAllIn(value, m => Regex.quoteReplacement(s"${m.group(1) * 2}\\\""))
      val closing = "\\" * value.reverseIterator.takeWhile(_ == '\\').size
      s"\"$escaped$closing\""
    case _ => value
  }

  def launcher: Option[String] = this match {
    case Windows => Some(executable("gemstone_launch"))
    case _       => None
  }

  def program(name: String): String = this match {
    case Windows => name.replace('/', '\\')
    case _       => name
  }

  def preloadVariable: Option[String] = this match {
    case Linux   => Some("LD_PRELOAD")
    case Darwin  => Some("DYLD_INSERT_LIBRARIES")
    case Windows => None
  }

  def libraryPathVariable: String = this match {
    case Linux   => "LD_LIBRARY_PATH"
    case Darwin  => "DYLD_LIBRARY_PATH"
    case Windows => "PATH"
  }

  def pathSeparator: String = this match {
    case Windows => ";"
    case _       => ":"
  }

  def directorySeparator: String = this match {
    case Windows => "\\"
    case _       => "/"
  }

  def providers: Set[API] = this match {
    case Linux   => API.values.toSet
    case Darwin  => Set(API.OpenCL, API.Vulkan)
    case Windows => Set(API.CUDA, API.HIP, API.OpenCL, API.Vulkan, API.LevelZero)
  }

  def preloads: Boolean = this == Linux

  def frameworkVariable: Option[String] = this match {
    case Darwin => Some("DYLD_FRAMEWORK_PATH")
    case _      => None
  }
}

object HostPlatform {
  private val windowsLibraries = Map(
    "libcuda.so.1"            -> "nvcuda.dll",
    "libamdhip64.so.7"        -> "amdhip64_7.dll",
    "libhsa-runtime64.so.1"   -> "hsa-runtime64.dll",
    "libhsakmt.so.1"          -> "hsakmt.dll",
    "libOpenCL_gemstone.so.1" -> "OpenCL.dll",
    "vulkan/libvulkan.so.1"   -> "vulkan/vulkan-1.dll",
    "libze_gemstone.so.1"     -> "ze_gemstone.dll",
    "libnvidia-ml.so.1"       -> "nvml.dll",
    "librocm_smi64.so.1"      -> "rocm_smi64.dll",
    "libamd_smi.so.26"        -> "amd_smi.dll"
  )

  private def windowsLibrary(name: String): String =
    name.replaceFirst("^.*/", "").replaceFirst("^lib", "").replaceFirst("\\.so(\\.[0-9]+)?$", ".dll")

  val current: HostPlatform = {
    val name = System.getProperty("os.name").toLowerCase(java.util.Locale.ROOT)
    if (name.contains("mac")) HostPlatform.Darwin
    else if (name.contains("win")) HostPlatform.Windows
    else HostPlatform.Linux
  }
}
