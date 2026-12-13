import com.sun.management.OperatingSystemMXBean
import java.lang.management.ManagementFactory
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import sbt.internal.util.MessageOnlyException
import scala.jdk.CollectionConverters.*
import scala.sys.process.Process
import scala.sys.process.ProcessLogger

object NativeCodestyle {
  private val ExcludedSegments   = Set("generated", "licences", "third_party", "vendor")
  private val CompiledExtensions = Set("c", "cc", "cpp", "cu", "cxx", "hip")
  private val TidyJobBytes       = 4L << 30
  private val AvailableMemory    = raw"(?m)^MemAvailable:\s+(\d+) kB$$".r
  private val DatabaseFile       = raw""""file"\s*:\s*"((?:[^"\\]|\\.)*)"""".r

  def format(roots: Seq[Path], container: Option[ToolchainContainer] = None): Unit =
    clangFormat(sources(roots), Seq("-i"), "clang-format failed", container)

  def lint(
      roots: Seq[Path],
      database: Path,
      log: String => Unit,
      container: Option[ToolchainContainer] = None
  ): Unit = {
    val files = sources(roots)
    clangFormat(files, Seq("--dry-run", "--Werror"), "sources are not clang-formatted; run format", container)
    tidy(files, database.toAbsolutePath.normalize, log, container)
  }

  private def tidy(
      files: Seq[Path],
      database: Path,
      log: String => Unit,
      container: Option[ToolchainContainer]
  ): Unit = {
    val units = DatabaseFile.findAllMatchIn(Files.readString(database.resolve("compile_commands.json")))
      .map(entry => Path.of(entry.group(1).replace("\\\\", "\\").replace("\\\"", "\"")).normalize).toSet
    val (checked, rest) = files.partition(units)
    val skipped         = rest.count(path => extension(path).exists(CompiledExtensions))
    log(s"clang-tidy: ${checked.size} translation units; $skipped outside the compile database skipped")
    val pool = Executors.newFixedThreadPool(tidyJobs)
    try {
      val runs = pool.invokeAll(checked.map { file =>
        (() => {
          val output  = Vector.newBuilder[String]
          val command =
            Seq("clang-tidy", "--quiet", "--experimental-custom-checks", s"-p=$database", "--extra-arg=-w", s"$file")
          val status =
            Process(container.fold(command)(c => c.wrap(command, c.root))).!(ProcessLogger(output += _, output += _))
          (status, output.result())
        }): Callable[(Int, Vector[String])]
      }.asJava).asScala.toVector.map(_.get)
      runs.foreach((status, output) => if (status != 0) output.foreach(log))
      if (runs.exists(_._1 != 0)) throw MessageOnlyException("clang-tidy reported errors; see .clang-tidy")
    } finally pool.shutdown()
  }

  // template-heavy translation units take several GiB each, so memory bounds parallelism before cores do
  private def tidyJobs: Int = {
    val cores = BuildEnvironment.threadCount
    ManagementFactory.getOperatingSystemMXBean match {
      case system: OperatingSystemMXBean =>
        val limit     = system.getTotalMemorySize - Runtime.getRuntime.totalMemory
        val available = hostAvailableMemory.getOrElse(system.getFreeMemorySize).min(limit)
        (available / TidyJobBytes).toInt.max(1).min(cores)
      case _ => cores
    }
  }

  private def hostAvailableMemory: Option[Long] = {
    val meminfo = Path.of("/proc/meminfo")
    Option.when(Files.isReadable(meminfo))(Files.readString(meminfo)).flatMap(AvailableMemory.findFirstMatchIn(_))
      .map(_.group(1).toLong << 10)
  }

  private def clangFormat(
      files: Seq[Path],
      options: Seq[String],
      failure: String,
      container: Option[ToolchainContainer]
  ): Unit = {
    val command = Seq("clang-format") ++ options ++ files.map(_.toString)
    if (files.nonEmpty && Process(container.fold(command)(c => c.wrap(command, c.root))).! != 0)
      throw MessageOnlyException(failure)
  }

  private def extension(path: Path): Option[String] = {
    val name = path.getFileName.toString
    val dot  = name.lastIndexOf('.')
    Option.when(dot > 0 && dot < name.length - 1)(name.substring(dot + 1).toLowerCase(java.util.Locale.ROOT))
  }

  private def sources(roots: Seq[Path]): Seq[Path] =
    roots.map(_.toAbsolutePath.normalize).flatMap { root =>
      Process(Seq("git", "-C", s"$root", "ls-files", "--cached", "--others", "--exclude-standard")).!!
        .linesIterator.filterNot(_.split('/').exists(ExcludedSegments)).map(root.resolve(_))
        .filter(Files.isRegularFile(_)).filter(path => extension(path).exists(CompiledExtensions))
    }.distinct.sortBy(_.toString)
}
