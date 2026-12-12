package net.kurobako.gemstone.server

import com.monovore.decline.Command
import java.nio.file.Files
import java.nio.file.Path
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.environment as env
import net.kurobako.gemstone.profile.DevicePreset
import net.kurobako.gemstone.server.*
import net.kurobako.gemstone.server.Transport.*
import net.kurobako.gemstone.server.protocol.*
import net.kurobako.gemstone.testing.*
import scala.util.Using

class LaunchSuite extends Suite {
  private val endpoint = Endpoint.Tcp("127.0.0.1", Port(43123))
  private val client   = ClientId(7L)
  private val root     = Path.of("/opt/gemstone")

  private def parse(arguments: String*): Either[String, Launch.Options] =
    Command("run", "test launcher options")(CLI.launchOptions).parse(arguments).left.map(help => help.toString)

  private val host = HostPlatform.current

  private def library(api: API): Path = root.resolve(host.library(api.lib))

  private def selected(apis: API*): NonEmpty[Set[API]] = apis.toSet.unsafe

  test("API lists are comma-separated sets") {
    def apis(value: String) = parse("--apis", value, "--", "application").map(_.apis)
    assertEquals(apis("hip,hsa,cuda,opencl,vulkan,levelzero"), Right(selected(API.values.toSeq*)))
    assert(apis("sycl").isLeft)
    assert(apis("cuda,").isLeft)
  }

  test("launcher accepts the public run syntax") {
    val parsed = parse("--apis", "hip,hsa", "--", "application", "argument")
      .fold(help => fail(help), value => value)

    assertEquals(parsed.apis, selected(API.HIP, API.HSA))
    assertEquals(parsed.serverEndpoint, None)
    assertEquals(parsed.executable.raw, "application")
    assertEquals(parsed.arguments.map(argument => s"$argument").toVector, Vector("argument"))
  }

  test("process arguments allow empty strings and reject embedded NUL at the boundary") {
    assertEquals(parse("--", "application", "").map(_.arguments.map(_.raw).toVector), Right(Vector("")))
    assert(parse("--", "bad\u0000application").isLeft)
    assert(parse("--", "application", "bad\u0000argument").isLeft)
  }

  test("launcher accepts a shared server endpoint") {
    val parsed = parse("--server", "tcp://127.0.0.1:43123", "--", "application")
      .fold(help => fail(help), value => value)

    assertEquals(parsed.serverEndpoint, Some(Endpoint.Tcp("127.0.0.1", Port(43123))))
  }

  private val rtx5080 = DevicePreset.all.find(_.name == "GeForce RTX 5080").getOrElse(fail("missing preset"))

  test("launcher takes a device preset and rejects an unknown one") {
    val parsed = parse("--device", "GeForce RTX 5080", "--", "application")
      .fold(help => fail(help), value => value)

    assertEquals(parsed.environment.get(env.Device), Some("GeForce RTX 5080"))
    assert(parse("--device", "GeForce RTX 9999", "--", "application").isLeft)
  }

  test("a device preset sets its device and target") {
    assertEquals(
      Launch.deviceEnvironment(rtx5080, Map.empty),
      Right(Map(env.Device -> "GeForce RTX 5080", env.TargetArch -> "sm_120"))
    )
  }

  test("a device preset accepts its own target and rejects a conflicting one") {
    assertEquals(
      Launch.deviceEnvironment(rtx5080, Map(env.TargetArch -> "sm_120")).map(_(env.Device)),
      Right("GeForce RTX 5080")
    )
    assert(Launch.deviceEnvironment(rtx5080, Map(env.TargetArch -> "sm_89")).isLeft)
  }

  test("all selected APIs coexist in one environment") {
    val environment = Launch.prepareEnvironment(
      selected(API.values.toSeq*),
      root,
      endpoint,
      client,
      Map(host.preloadVariable -> "/existing.so", host.libraryPathVariable -> "/vendor/lib")
    )

    val preload = Vector(API.CUDA, API.HIP, API.HSA, API.OpenCL)
      .map(api => library(api).toString) :+ "/existing.so"
    if (host.preloads) assertEquals(environment.set(host.preloadVariable), preload.mkString(":"))
    assertEquals(environment.set(host.libraryPathVariable), s"$root:${root.resolve("vulkan")}:/vendor/lib")
    assertEquals(environment.set("OCL_ICD_FILENAMES"), library(API.OpenCL).toString)
    assertEquals(environment.set("OCL_ICD_VENDORS"), s"${root.resolve("opencl").resolve("vendors")}/")
    assertEquals(environment.set("ZE_ENABLE_ALT_DRIVERS"), library(API.LevelZero).toString)
    assertEquals(environment.set(env.RpcEndpoint), s"$endpoint")
    assertEquals(environment.set(env.RpcClientId), s"$client")
  }

  test("the OpenCL environment serves both ICD loader conventions") {
    val environment = Launch.prepareEnvironment(selected(API.OpenCL), root, endpoint, client, Map.empty)
    assertEquals(environment.set("OCL_ICD_FILENAMES"), library(API.OpenCL).toString)
    val vendors = environment.set("OCL_ICD_VENDORS")
    assert(vendors.endsWith("/"))
    assertEquals(Path.of(vendors), root.resolve("opencl").resolve("vendors"))
    host.frameworkVariable.foreach(name => assertEquals(environment.set(name), root.toString))
  }

  test("Vulkan loader directory is absent when Vulkan is not selected") {
    val environment = Launch.prepareEnvironment(selected(API.CUDA), root, endpoint, client, Map.empty)
    assertEquals(environment.set(host.libraryPathVariable), s"$root")
    assert(!environment.set(host.libraryPathVariable).contains(s"${root.resolve("vulkan")}"))
  }

  test("process-scoped execution profiles reject malformed values before launch") {
    val result = Launch.launch(
      selected(API.CUDA),
      root,
      Map(env.ExecutionMaxInstructionCount -> "not-a-number")
    )(_ => 0)
    assert(result.isLeft)
    assert(result.swap.exists(_.contains("invalid execution profile")))
  }

  private val directory = Path.of("/unused")
  private val apis      = selected(API.OpenCL)

  test("child exit status is preserved") {
    assertEquals(Launch.launch(apis, directory, Map.empty)(_ => 7), Right(7))
  }

  test("child receives the selected provider environment") {
    val result = Launch.launch(apis, directory, Map.empty) { environment =>
      environment.set("OCL_ICD_FILENAMES")
    }
    assertEquals(result, Right(directory.toAbsolutePath.normalize().resolve(host.library(API.OpenCL.lib)).toString))
  }

  test("child receives an isolated client from a shared server") {
    Using.resource(Server.start(Server.Settings(parallelism = 2))) { server =>
      val result = Launch.launch(apis, directory, Map.empty, Some(server.endpoint)) { environment =>
        val first  = environment.set(env.RpcClientId)
        val second = Launch.launch(apis, directory, Map.empty, Some(server.endpoint)) { other =>
          assertEquals(other.set(env.RpcEndpoint), server.endpoint.toString)
          other.set(env.RpcClientId)
        }
        first -> second
      }
      assert(result.exists { case (first, second) =>
        first != server.client.raw.toString && second.exists(_ != first)
      })
    }
  }

  test("launcher library names match the native build outputs") {
    host.providers.foreach { api =>
      val library = native.directory.resolve(host.library(api.lib))
      assert(Files.isRegularFile(library), s"missing native library for $api: $library")
    }
  }

}
