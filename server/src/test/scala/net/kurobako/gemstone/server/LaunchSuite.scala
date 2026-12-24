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
  private val root     = Path.of("/opt/gemstone").toAbsolutePath.normalize()
  private val hosts    = HostPlatform.values.toVector

  private def parse(arguments: String*): Either[String, Launch.Options] =
    Command("run", "test launcher options")(CLI.launchOptions).parse(arguments).left.map(help => help.toString)

  private def library(host: HostPlatform, api: API): Path = root.resolve(host.library(api.lib))

  private def selected(apis: API*): NonEmpty[Set[API]] = apis.toSet.unsafe

  test("API lists are comma-separated sets") {
    def apis(value: String) = parse("--apis", value, "--", "application").map(_.apis)
    assertEquals(apis("hip,hsa,cuda,opencl,vulkan,levelzero"), Right(selected(API.values.toSeq*)))
    assertEquals(apis("all"), Right(selected(API.values.toSeq*)))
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

  private def separator(host: HostPlatform): String = host.pathSeparator

  private def directorySeparator(host: HostPlatform): String = host match {
    case HostPlatform.Windows => "\\"
    case _                    => "/"
  }

  for (host <- hosts)
    test(s"all selected APIs coexist in one environment on $host") {
      val inherited = host.preloadVariable.map(_ -> "/existing.so").toMap + (host.libraryPathVariable -> "/vendor/lib")
      val environment =
        Launch.prepareEnvironment(selected(API.values.toSeq*), root, endpoint, client, inherited, host)
      val interposed  = Vector(API.CUDA, API.HIP, API.HSA, API.OpenCL).map(api => library(host, api).toString)
      val directories = Vector(API.CUDA, API.HIP, API.HSA, API.OpenCL, API.Vulkan).map(library(host, _))
        .flatMap(path => Option(path.getParent))
        .distinct
        .map(_.toString)

      host match {
        case HostPlatform.Linux =>
          assertEquals(environment.set("LD_PRELOAD"), (interposed :+ "/existing.so").mkString(separator(host)))
          assertEquals(environment.set("LD_LIBRARY_PATH"), (directories :+ "/vendor/lib").mkString(separator(host)))
        case HostPlatform.Darwin =>
          assert(!environment.set.contains("DYLD_INSERT_LIBRARIES"))
          assertEquals(environment.set("DYLD_LIBRARY_PATH"), (directories :+ "/vendor/lib").mkString(separator(host)))
          assertEquals(environment.set("DYLD_FRAMEWORK_PATH"), root.toString)
        case HostPlatform.Windows =>
          assert(environment.set.get("LD_PRELOAD").isEmpty)
          assertEquals(environment.set("PATH"), (directories :+ "/vendor/lib").mkString(separator(host)))
      }
      assertEquals(environment.set("OCL_ICD_FILENAMES"), library(host, API.OpenCL).toString)
      assertEquals(
        environment.set("OCL_ICD_VENDORS"),
        s"${root.resolve("opencl").resolve("vendors")}${directorySeparator(host)}"
      )
      assertEquals(environment.set("ZE_ENABLE_ALT_DRIVERS"), library(host, API.LevelZero).toString)
      assertEquals(environment.set(env.RpcEndpoint), s"$endpoint")
      assertEquals(environment.set(env.RpcClientId), s"$client")
    }

  private def launched(host: HostPlatform, libraries: Path*): Vector[String] =
    host.launcher.toVector.flatMap(name => root.resolve(name).toString +: libraries.map(_.toString).toVector :+ "--")

  for (host <- hosts)
    test(s"every selected library goes through the launcher where $host has one") {
      val environment = Launch.prepareEnvironment(selected(API.values.toSeq*), root, endpoint, client, Map.empty, host)
      assertEquals(
        environment.command(Seq("application", "argument")),
        launched(host, API.values.toSeq.map(library(host, _))*) ++ Seq("application", "argument")
      )
    }

  test("only Windows needs a launcher") {
    assertEquals(HostPlatform.Windows.launcher, Some("gemstone_launch.exe"))
    assertEquals(HostPlatform.Linux.launcher, None)
    assertEquals(HostPlatform.Darwin.launcher, None)
  }

  for (host <- hosts)
    test(s"a management library beside the providers follows its API through the launcher on $host") {
      files.temporary { directory =>
        val management = directory.resolve(host.library("libnvidia-ml.so.1"))
        Files.createFile(management)
        def command(api: API) =
          Launch.prepareEnvironment(selected(api), directory, endpoint, client, Map.empty, host).command(Nil)
        assertEquals(command(API.CUDA).contains(management.toString), host.launcher.isDefined)
        assert(!command(API.HIP).contains(management.toString))
      }
    }

  for (host <- hosts)
    test(s"validation requires the providers and the launcher of $host") {
      files.temporary { directory =>
        val options = parse("--apis", "cuda", "--", "application").fold(fail(_), identity).copy(directory = directory)
        Files.createFile(directory.resolve(host.library(API.CUDA.lib)))
        host.launcher.foreach { name =>
          assert(Launch.validate(options, host).swap.exists(_.endsWith(name)))
          Files.createFile(directory.resolve(name))
        }
        assertEquals(Launch.validate(options, host), Right(()))
      }
    }

  test("a Windows program path uses backslashes, as the runtime would write it") {
    assertEquals(HostPlatform.Windows.program("./tools/run.bat"), ".\\tools\\run.bat")
    assertEquals(HostPlatform.Linux.program("./tools/run.sh"), "./tools/run.sh")
    assertEquals(HostPlatform.Darwin.program("./tools/run.sh"), "./tools/run.sh")
  }

  test("arguments are quoted only where the Windows C runtime would alter them") {
    val quoted = List(
      "plain"             -> "plain",
      "back\\slash"       -> "back\\slash",
      ""                  -> "\"\"",
      "two words"         -> "\"two words\"",
      "~\"a\"~[b]"        -> "\"~\\\"a\\\"~[b]\"",
      "trailing space \\" -> "\"trailing space \\\\\"",
      "after slash \\\""  -> "\"after slash \\\\\\\"\""
    )
    quoted.foreach { (value, expected) =>
      assertEquals(HostPlatform.Windows.argument(value), expected)
      assertEquals(HostPlatform.Linux.argument(value), value)
      assertEquals(HostPlatform.Darwin.argument(value), value)
    }
  }

  test("the inherited Windows search path is kept whatever the case of its name") {
    val environment = Launch.prepareEnvironment(
      selected(API.CUDA),
      root,
      endpoint,
      client,
      Map("Path" -> "/vendor/lib"),
      HostPlatform.Windows
    )
    assertEquals(environment.set("PATH"), s"$root;/vendor/lib")
  }

  for (host <- hosts)
    test(s"a Level Zero only environment interposes nothing on $host") {
      val environment = Launch.prepareEnvironment(selected(API.LevelZero), root, endpoint, client, Map.empty, host)
      assert(host.preloadVariable.forall(name => !environment.set.contains(name)))
      assert(!environment.set.contains(host.libraryPathVariable))
      assertEquals(environment.set("ZE_ENABLE_ALT_DRIVERS"), library(host, API.LevelZero).toString)
      assertEquals(environment.command(Nil), launched(host, library(host, API.LevelZero)))
    }

  for (host <- hosts)
    test(s"the OpenCL environment serves both ICD loader conventions on $host") {
      val environment = Launch.prepareEnvironment(selected(API.OpenCL), root, endpoint, client, Map.empty, host)
      assertEquals(environment.set("OCL_ICD_FILENAMES"), library(host, API.OpenCL).toString)
      val vendors  = environment.set("OCL_ICD_VENDORS")
      val trailing = directorySeparator(host)
      assert(vendors.endsWith(trailing))
      assertEquals(Path.of(vendors.dropRight(trailing.length)), root.resolve("opencl").resolve("vendors"))
      host.frameworkVariable match {
        case Some(name) => assertEquals(environment.set(name), root.toString)
        case None       => assert(!environment.set.contains("DYLD_FRAMEWORK_PATH"))
      }
    }

  for (host <- hosts)
    test(s"Vulkan loader directory is absent when Vulkan is not selected on $host") {
      val environment = Launch.prepareEnvironment(selected(API.CUDA), root, endpoint, client, Map.empty, host)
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
    val host     = HostPlatform.current
    val api      = if (host.preloads) API.HSA else API.OpenCL
    val variable = if (host.preloads) host.preloadVariable.get else "OCL_ICD_FILENAMES"
    val result   = Launch.launch(selected(api), directory, Map.empty) { environment =>
      environment.set(variable)
    }
    assertEquals(result, Right(directory.toAbsolutePath.normalize().resolve(host.library(api.lib)).toString))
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
    val host = HostPlatform.current
    API.values.foreach { api =>
      val library = native.directory.resolve(host.library(api.lib))
      assert(Files.isRegularFile(library), s"missing native library for $api: $library")
    }
  }

  test("OCL_ICD_VENDORS reaches the generated OpenCL vendor file by concatenation") {
    val environment = Launch.prepareEnvironment(selected(API.OpenCL), native.directory, endpoint, client, Map.empty)
    val vendors     = environment.set("OCL_ICD_VENDORS")
    assert(Files.isDirectory(Path.of(vendors)), s"OCL_ICD_VENDORS is not a directory: $vendors")
    val icd = Path.of(s"${vendors}gemstone.icd")
    assert(Files.isRegularFile(icd), s"OCL_ICD_VENDORS concatenation does not reach vendor file: $icd")
  }

}
