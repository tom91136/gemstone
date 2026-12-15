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

/** The same mixed-backing and pointer-publication scenarios run through every native API. */
class MemoryPublicationSuite extends Suite {
  private val Booleans = List(false, true)

  override def baseTimeout: FiniteDuration = 150.seconds
  for {
    api  <- HostPlatform.current.providers.toList.filter(_.memoryClient).map(_.id).sorted
    unix <- Booleans
  }
    test(s"$api mixed memory and pointer publication unix=$unix") {
      val directory = native.directory
      val client    = directory.resolve(s"gemstone_memory_$api")
      assert(Files.isExecutable(client))
      files.temporary { vendors =>
        val icd = vendors.resolve("gemstone.icd")
        val _   = Files.writeString(icd, directory.resolve("libOpenCL_gemstone.so.1").toString + "\n")
        Using.resource(Server.start(
          Server.Settings(
            limits = TaskControl.Limits(1000000000L),
            parallelism = 2,
            bind = if (unix) Transport.Bind.Unix(vendors.resolve("rpc.sock")) else Transport.Bind.Tcp()
          )
        )) { server =>
          val result = native.run(
            Vec.nonEmpty(client.toString),
            directory,
            native.serverEnvironment(
              server.endpoint,
              server.client,
              native.providerEnvironment ++
                Map(env.TestMemoryProbeList -> "review", "OCL_ICD_VENDORS" -> vendors.toString),
              Set(env.SystemPagingOn, "UR_ADAPTERS_FORCE_LOAD")
            ),
            120.seconds
          )
          assertEquals(result.exit, 0, result.diagnostic)
          assertEquals(
            result.stdout.linesIterator.filter(_.startsWith("verified ")).toList,
            List(
              "verified disjoint device writes",
              "verified mixed backing publication",
              "verified synchronised device pointer replacement"
            ),
            result.diagnostic
          )
        }
      }
    }

  for (kind <- List("shared", "host") if HostPlatform.current.providers(API.LevelZero))
    test(s"levelzero concurrent kernels add into disjoint slices of one $kind allocation") {
      val directory = native.directory
      val client    = directory.resolve("gemstone_memory_levelzero")
      assert(Files.isExecutable(client))
      files.temporary { vendors =>
        Using.resource(Server.start(
          Server.Settings(
            limits = TaskControl.Limits(1000000000L),
            parallelism = 4,
            bind = Transport.Bind.Unix(vendors.resolve("rpc.sock"))
          )
        )) { server =>
          val result = native.run(
            Vec.nonEmpty(client.toString),
            directory,
            native.serverEnvironment(
              server.endpoint,
              server.client,
              native.providerEnvironment ++
                Map(env.TestMemoryProbeList -> "slices", env.TestMemoryAllocationMode -> kind),
              Set(env.SystemPagingOn, "UR_ADAPTERS_FORCE_LOAD")
            ),
            120.seconds
          )
          assertEquals(result.exit, 0, result.diagnostic)
          assertEquals(
            result.stdout.linesIterator.filter(_.startsWith("verified ")).toList,
            List("verified disjoint slices lists=3 launches=100"),
            result.diagnostic
          )
        }
      }
    }
}
