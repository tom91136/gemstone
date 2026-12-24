package net.kurobako.gemstone.server

import java.nio.file.Path
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.environment as env
import net.kurobako.gemstone.testing.*
import scala.concurrent.duration.FiniteDuration

private object native {
  lazy val directory: Path = Path.of(
    sys.env.getOrElse(
      env.NativeDir,
      throw IllegalStateException(s"${env.NativeDir} was not supplied by the build")
    )
  )

  def library(api: API): Path = directory.resolve(HostPlatform.current.library(api.lib))

  def executable(name: String): Path = directory.resolve(HostPlatform.current.executable(name))

  /** Use only the providers and optional loader layers built for these tests. */
  def providerEnvironment: Map[String, String] = Map(
    HostPlatform.current.libraryPathVariable -> directory.toString,
    "ZE_ENABLE_ALT_DRIVERS"                  -> library(API.LevelZero).toString,
    "ZEL_LIBRARY_PATH"                       -> directory.toString,
    "ZE_ENABLE_LOADER_DEBUG_TRACE"           -> "0",
    "OCL_ICD_FILENAMES"                      -> library(API.OpenCL).toString
  ) ++ Seq(env.OpenclCompilerExe, env.OpenclLlvmSpirvExe, env.OpenclLlvmLinkExe)
    .flatMap(name => sys.env.get(name).map(name -> _))

  /** A child environment that connects to the server at `endpoint` as `client`. */
  def serverEnvironment(
      endpoint: Transport.Endpoint,
      client: protocol.ClientId,
      set: Map[String, String] = Map.empty,
      unset: Set[String] = Set.empty
  ): Launch.Environment =
    Launch.Environment(Map(env.RpcEndpoint -> endpoint.toString, env.RpcClientId -> client.raw.toString) ++ set, unset)

  private val OverridePrefixes = Vector("GEMSTONE_", "ZE_", "ZEL_", "ZET_", "OCL_ICD_")
  private val OverrideNames    = Set("UR_ADAPTERS_FORCE_LOAD") ++ HostPlatform.current.preloadVariable

  def run(
      command: NonEmpty[Vec[String]],
      directory: Path,
      changes: Launch.Environment,
      timeout: FiniteDuration
  ): process.Result = {
    val inheritedOverrides = sys.env.keySet.filter(name =>
      OverridePrefixes.exists(name.startsWith(_)) || OverrideNames.contains(name)
    )
    process.run(command, directory, changes.set, inheritedOverrides ++ changes.unset, timeout)
  }
}
