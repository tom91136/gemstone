package net.kurobako.gemstone.server

import java.nio.file.Files
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.environment as env
import net.kurobako.gemstone.server.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.*
import scala.concurrent.duration.*
import scala.util.Using

/** The native driver client exercises the CUDA shim, shared execution transport and PTX execution together. */
class CUDACrossWorkgroupSuite extends Suite {
  override def baseTimeout: FiniteDuration = 120.seconds

  private val provided = HostPlatform.current.providers(API.CUDA)

  private def runtimeDirectory = {
    val path = native.directory
    assert(Files.isDirectory(path), s"generated CUDA runtime directory is missing: $path")
    path
  }

  for (workers <- Vec(1, 4) if provided)
    test(s"native CUDA 128-bit payload publication, compaction and atomic counts with $workers workers") {
      val directory = runtimeDirectory
      val runtime   = native.library(API.CUDA)
      val client    = native.executable("cuda_cross_workgroup_test")
      assert(Files.isRegularFile(runtime), s"CUDA runtime is missing: $runtime")
      assert(Files.isExecutable(client), s"CUDA test executable is missing: $client")
      Using.resource(Server.start(
        Server.Settings(limits = TaskControl.Limits(1000000L), parallelism = workers.unsafe[Int > 0])
      )) { server =>
        val result = native.run(
          Vec.nonEmpty(
            client.toString,
            "~[unified-memory]~[large-memory]~[multi-device]"
          ),
          directory,
          native.serverEnvironment(
            server.endpoint,
            server.client,
            Map(env.TestCudaLibraryFile -> runtime.toString, env.TargetArch -> "sm_90", env.SystemPagingOn -> "1")
          ),
          90.seconds
        )
        assertEquals(result.exit, 0, result.diagnostic)
      }

    }

  if (provided) test("native cross-device copy ordering on two devices") {
    val directory = runtimeDirectory
    Using.resource(Server.start(Server.Settings(limits = TaskControl.Limits(1000000000L), parallelism = 2))) { server =>
      val result = native.run(
        Vec.nonEmpty(native.executable("cuda_cross_workgroup_test").toString, "[multi-device]"),
        directory,
        native.serverEnvironment(
          server.endpoint,
          server.client,
          Map(
            env.TestCudaLibraryFile -> native.library(API.CUDA).toString,
            env.DeviceCount         -> "2",
            env.TargetArch          -> "sm_90"
          )
        ),
        90.seconds
      )
      assertEquals(result.exit, 0, result.diagnostic)
    }
  }

  for (
    name <- Vec(
      "CUDA device allocations past 2 GiB reach both ends and every power-of-two boundary",
      "CUDA host-backed allocations past 2 GiB accept accesses at both ends"
    )
  ) if (provided) test(s"native large-memory case: $name") {
    val directory = runtimeDirectory
    Using.resource(Server.start(Server.Settings(limits = TaskControl.Limits(1000000L), parallelism = 2))) { server =>
      val result = native.run(
        Vec.nonEmpty(native.executable("cuda_cross_workgroup_test").toString, name),
        directory,
        native.serverEnvironment(
          server.endpoint,
          server.client,
          Map(env.TestCudaLibraryFile -> native.library(API.CUDA).toString, env.SystemPagingOn -> "1")
        ),
        90.seconds
      )
      assertEquals(result.exit, 0, result.diagnostic)
    }
  }

  // One process per case keeps unsupported registration from hiding later cases.
  // These explicit allocations/registrations must not depend on system paging.
  for (
    name <- Vec(
      "CUDA managed interior aliases preserve host edits between launches",
      "CUDA pinned interior aliases preserve host edits between launches",
      "CUDA registered stack subrange supports kernels and unregister",
      "CUDA registered heap subrange supports kernels and unregister",
      "CUDA managed pointer graph preserves interior targets and pointer bytes",
      "CUDA managed device pointer publication preserves host addresses",
      "CUDA runtime host registration supports a borrowed stack range"
    )
  ) if (provided) test(name) {
    val directory = runtimeDirectory
    Using.resource(Server.start(Server.Settings(limits = TaskControl.Limits(1000000L), parallelism = 2))) {
      server =>
        val result = native.run(
          Vec.nonEmpty(
            native.executable("cuda_cross_workgroup_test").toString,
            name
          ),
          directory,
          native.serverEnvironment(
            server.endpoint,
            server.client,
            Map(env.TestCudaLibraryFile -> native.library(API.CUDA).toString),
            Set(env.SystemPagingOn)
          ),
          30.seconds
        )
        assertEquals(result.exit, 0, result.diagnostic)
    }
  }

}
