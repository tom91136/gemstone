package net.kurobako.gemstone.server

import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import net.kurobako.gemstone.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.environment as env
import net.kurobako.gemstone.profile.DevicePreset
import net.kurobako.gemstone.server.*
import net.kurobako.gemstone.server.Transport.*
import net.kurobako.gemstone.server.protocol.*
import scala.util.Using
import scala.util.control.NonFatal

object Launch {
  case class Environment(set: Map[String, String], unset: Set[String], launcher: Vector[String] = Vector.empty) {
    def command(program: Seq[String]): Seq[String] = launcher ++ program

    def applyTo(target: java.util.Map[String, String]): Unit = {
      unset.foreach(target.remove(_))
      set.foreach { case (name, value) => target.put(name, value) }
    }
  }

  type Executable = Executable.Type
  object Executable extends Newtype[NonEmpty[String]] {
    override protected def violation(value: NonEmpty[String]): Option[NonEmpty[String]] =
      Option.when[NonEmpty[String]](value.contains('\u0000'))("executable must not contain a NUL character")
  }

  type Argument = Argument.Type
  object Argument extends Newtype[String] {
    override protected def violation(value: String): Option[NonEmpty[String]] =
      Option.when[NonEmpty[String]](value.contains('\u0000'))("command argument contains a NUL character")
  }

  case class Options(
      apis: NonEmpty[Set[API]],
      serverEndpoint: Option[Endpoint],
      directory: Path,
      executable: Executable,
      arguments: Vec[Argument],
      environment: Map[String, String]
  )

  private class RunningProcess(val process: Process) extends AutoCloseable {
    private val stopping     = AtomicBoolean(false)
    private val shutdownHook = Thread(() => stop(), "gemstone-launcher-cleanup")
    sys.runtime.addShutdownHook(shutdownHook)

    private def stop(): Unit =
      if (stopping.compareAndSet(false, true)) {
        val descendants = process.descendants()
        try descendants.forEach { descendant =>
            val _ = descendant.destroyForcibly()
          }
        finally descendants.close()
        val _ = process.destroyForcibly()
        try {
          val _ = process.waitFor(2, TimeUnit.SECONDS)
        } catch case _: InterruptedException => Thread.currentThread().interrupt()
      }

    override def close(): Unit = {
      try sys.runtime.removeShutdownHook(shutdownHook)
      catch case _: IllegalStateException => ()
      stop()
    }
  }

  // Workaround for Scala Native, whose blocking waitFor path spins in a future
  // wait while the child runs. Polling with a short sleep avoids that spin.
  private def waitForChild(process: Process): Int = {
    while (process.isAlive()) Thread.sleep(20L)
    process.exitValue()
  }

  def validate(options: Options, host: HostPlatform = HostPlatform.current): Either[String, Unit] =
    (options.apis.toList.map(api => host.library(api.lib)) ++ host.launcher)
      .map(options.directory.resolve(_)).find(path => !Files.isRegularFile(path))
      .toLeft(()).left.map(path => s"runtime provider is not a regular file: $path")

  def deviceEnvironment(device: DevicePreset, inherited: Map[String, String]): Either[String, Map[String, String]] =
    inherited.get(env.TargetArch).filter(_.nonEmpty) match {
      case Some(target) if target != device.target =>
        Left(s"${env.Device} ${device.name} targets ${device.target}, but ${env.TargetArch} is $target")
      case _ => Right(Map(env.Device -> device.name, env.TargetArch -> device.target))
    }

  /** Run a process. Call `validate` first to report a missing runtime provider as a usage error. */
  def run(options: Options): Either[String, Int] =
    launch(options.apis, options.directory, sys.env ++ options.environment, options.serverEndpoint) { changes =>
      val host      = HostPlatform.current
      val arguments = options.arguments.map(argument => host.argument(argument.raw))
      val command   = changes.command(host.program(options.executable.raw) +: arguments)
      val builder   = ProcessBuilder(command*).inheritIO()
      changes.copy(set = changes.set ++ options.environment).applyTo(builder.environment())
      Using.resource(RunningProcess(builder.start()))(running => waitForChild(running.process))
    }

  private class Registration(endpoint: Endpoint, loss: Control.OwnerLoss) extends AutoCloseable {
    private val owner           = Control.register(endpoint, loss = loss)
    val client: ClientId        = owner.client
    private val released        = AtomicBoolean(false)
    private val releaseFinished = CountDownLatch(1)
    private def release(): Unit =
      if (released.compareAndSet(false, true)) {
        try Control.release(endpoint, client)
        finally releaseFinished.countDown()
      } else releaseFinished.await()

    // A timed-out child must not strand execution workers in the shared server.
    // Bound shutdown even when the remote server no longer responds.
    private val shutdownHook = Thread(
      () => {
        val cleanup = Thread(
          () =>
            try release()
            catch { case NonFatal(_) => () },
          "gemstone-client-release"
        )
        cleanup.setDaemon(true)
        cleanup.start()
        try cleanup.join(500L)
        catch { case _: InterruptedException => Thread.currentThread().interrupt() }
      },
      "gemstone-client-cleanup"
    )
    sys.runtime.addShutdownHook(shutdownHook)

    override def close(): Unit = {
      try release()
      catch { case NonFatal(error) => scribe.warn(s"client release failed: ${throwables.detail(error)}") }
      owner.close()
      try { val _ = sys.runtime.removeShutdownHook(shutdownHook) }
      catch { case _: IllegalStateException => () }
    }
  }

  def launch[A](
      apis: NonEmpty[Set[API]],
      directory: Path,
      inherited: Map[String, String],
      serverEndpoint: Option[Endpoint] = None
  )(child: Launch.Environment => A): Either[String, A] =
    try
      serverEndpoint match {
        case Some(endpoint) =>
          val loss = HostPlatform.current.launcher.fold(Control.OwnerLoss.Drain)(_ => Control.OwnerLoss.Revoke)
          Using.resource(Registration(endpoint, loss)) { registration =>
            Right(child(prepareEnvironment(apis, directory, endpoint, registration.client, inherited)))
          }
        case None => Server.Settings.fromEnvironment(inherited)
            .left.map(message => s"invalid execution profile: $message").map { settings =>
              Using.resource(Server.start(settings)) { running =>
                child(prepareEnvironment(apis, directory, running.endpoint, running.client, inherited))
              }
            }
      }
    catch { case NonFatal(error) => Left(throwables.detail(error)) }

  def prepareEnvironment(
      apis: NonEmpty[Set[API]],
      directory: Path,
      endpoint: Endpoint,
      client: ClientId,
      inherited: Map[String, String],
      host: HostPlatform = HostPlatform.current
  ): Launch.Environment = {
    val root                    = directory.toAbsolutePath.normalize()
    def library(api: API): Path = root.resolve(host.library(api.lib))
    val interposed              = API.values.view.filter(apis).collect {
      case api @ (API.CUDA | API.HIP | API.HSA | API.OpenCL) => library(api)
    }.toVector
    val preload     = if (host.preloads) interposed else Vector.empty
    val directories = (interposed ++ Option.when(apis(API.Vulkan))(library(API.Vulkan)))
      .flatMap(path => Option(path.getParent))
      .distinct
    val inheritedPreload     = host.preloadVariable.toVector.flatMap(name => inherited.get(name).filter(_.nonEmpty))
    val inheritedLibraryPath = host.variable(inherited, host.libraryPathVariable).filter(_.nonEmpty).toVector
    val common               = Map[String, String](
      env.RpcEndpoint -> endpoint.toString,
      env.RpcClientId -> s"$client"
    )
    val dynamic                                                                      = Map.newBuilder[String, String]
    def searchPath(name: String, own: Vector[Path], inherited: Vector[String]): Unit =
      if (own.nonEmpty) dynamic += name -> (own.map(path => s"$path") ++ inherited).mkString(host.pathSeparator)
    host.preloadVariable.foreach(name => searchPath(name, preload, inheritedPreload))
    searchPath(host.libraryPathVariable, directories, inheritedLibraryPath)
    host.frameworkVariable.foreach(name => if (apis(API.OpenCL)) dynamic += name -> s"$root")
    if (apis(API.OpenCL)) {
      dynamic += "OCL_ICD_FILENAMES" -> s"${library(API.OpenCL)}"
      // the Khronos ICD loader concatenates the entries of this directory onto the value, so it must end in a separator
      dynamic += "OCL_ICD_VENDORS" -> s"${root.resolve("opencl").resolve("vendors")}${host.directorySeparator}"
    }
    if (apis(API.LevelZero)) {
      dynamic += "ZE_ENABLE_ALT_DRIVERS"        -> s"${library(API.LevelZero)}"
      dynamic += "ZE_ENABLE_LOADER_DEBUG_TRACE" -> "0"
    }
    Launch.Environment(common ++ dynamic.result(), RemovedOverrides, launcherCommand(apis, root, host))
  }

  private def launcherCommand(apis: NonEmpty[Set[API]], root: Path, host: HostPlatform): Vector[String] =
    host.launcher.fold(Vector.empty[String]) { launcher =>
      val selected                    = API.values.toVector.filter(apis)
      def resolve(name: String): Path = root.resolve(host.library(name))
      val management = selected.flatMap(_.management).distinct.map(resolve).filter(Files.isRegularFile(_))
      val libraries  = selected.map(api => resolve(api.lib)) ++ management
      (s"${root.resolve(launcher)}" +: libraries.map(path => s"$path")) :+ "--"
    }

  private val RemovedOverrides = Set(
    env.RecordFile,
    "HSA_ENABLE_DTIF",
    "HSA_TOOLS_LIB",
    "OCL_ICD_VENDORS",
    "OCL_ICD_FILENAMES",
    "ONEAPI_DEVICE_SELECTOR",
    "SYCL_DEVICE_FILTER",
    "ZE_ENABLE_ALT_DRIVERS"
  )
}
