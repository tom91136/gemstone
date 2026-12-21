package net.kurobako.gemstone.tools.conformance

import java.nio.file.Files
import java.nio.file.Path
import net.kurobako.gemstone.environment
import net.kurobako.gemstone.rpc.MemoryBudget
import scala.jdk.CollectionConverters.*

class ServerHeapSuite extends munit.FunSuite {
  private val runner      = 15983L << 20
  private val workstation = 123L << 30
  private val reserved    = CLI.reservedMegabytes(512L)

  test("the runner memory can be given explicitly") {
    assertEquals(CLI.runnerMegabytes(Some("15983"), 64L << 30), 15983L)
    assertEquals(CLI.runnerMegabytes(None, 64L << 30), 65536L)
    assertEquals(CLI.runnerMegabytes(Some("nonsense"), 64L << 30), 65536L)
    assertEquals(CLI.runnerMegabytes(Some("-1"), 64L << 30), 65536L)
  }

  test("the reserve follows what the driver JVM holds") {
    assertEquals(reserved, 512L + CLI.OverheadMegabytes)
    assert(CLI.reservedMegabytes(2L << 10) > reserved)
    assert(reserved < 1024L, s"$reserved MB reserved on a runner whose driver JVM held 512 MB")
    val status = Files.createTempFile("status", ".txt")
    Files.writeString(status, "Name:\tjava\nVmRSS:\t 524288 kB\n")
    assertEquals(CLI.residentMegabytes(status), Some(512L))
    Files.delete(status)
    assertEquals(CLI.residentMegabytes(status), None)
  }

  test("the server heap is capped by the peak it measured, not by the case split") {
    assertEquals(CLI.serverHeapMegabytes(2, runner, reserved), CLI.ServerHeapMegabytes)
  }

  test("two julia cases fit the memory budget of a CI runner") {
    val heap   = CLI.serverHeapMegabytes(2, runner, reserved)
    val budget = CLI.memoryBudgetMegabytes(runner, heap, reserved)
    assert(2 * 4800 <= budget, s"two 4800 MB cases need 9600 MB of the $budget MB budget")
  }

  test("the server, two cases, and the build fit the memory of a CI runner") {
    val heap = CLI.serverHeapMegabytes(2, runner, reserved)
    assert(heap + 2 * CLI.CaseMegabytes + reserved <= (runner >> 20), s"heap $heap MB")
  }

  test("two oneAPI package-test cases fit the memory budget of a CI runner") {
    val record  = Path.of(sys.props("gemstone.conformance.shardCosts"))
    val entries = Files
      .readAllLines(record)
      .asScala
      .map(_.trim)
      .map(_.split("[ ()]+", 3))
      .collect {
        case Array("set", name, rest) if name.startsWith("conformance_memory_") =>
          name.stripPrefix("conformance_memory_") -> rest.stripSuffix(")").toLong
      }
      .toMap
    val measured = Set("julia_tests_oneapi")
    val selected = entries.filter((program, _) => measured.contains(program))
    assertEquals(selected.keySet, measured)
    val heap   = CLI.serverHeapMegabytes(2, runner, reserved)
    val budget = CLI.memoryBudgetMegabytes(runner, heap, reserved)
    for ((program, megabytes) <- selected)
      assert(
        2 * megabytes <= budget,
        s"$program records $megabytes MB, so two cases need ${2 * megabytes} MB of the $budget MB budget"
      )
  }

  test("a workstation keeps the heap sized by its concurrent cases") {
    assertEquals(CLI.serverHeapMegabytes(16, workstation, reserved), 28L << 10)
    assertEquals(CLI.serverHeapMegabytes(2, workstation, reserved), CLI.ServerHeapMegabytes)
  }

  test("a small host keeps a usable heap") {
    assertEquals(CLI.serverHeapMegabytes(2, 8L << 30, reserved), CLI.MinimumHeapMegabytes)
  }

  test("the case budget is the memory the server heap and the reserve leave") {
    val heap = CLI.serverHeapMegabytes(2, runner, reserved)
    assertEquals(CLI.memoryBudgetMegabytes(runner, heap, reserved), (runner >> 20) - heap - reserved)
    val tight = CLI.serverHeapMegabytes(2, runner, 4096L)
    assertEquals(CLI.memoryBudgetMegabytes(runner, tight, 4096L), 2 * CLI.CaseMegabytes)
  }

  test("the case budget stays positive and bounded") {
    assertEquals(CLI.memoryBudgetMegabytes(8L << 30, 8L << 10, reserved), 1L)
    assertEquals(CLI.memoryBudgetMegabytes(Long.MaxValue, 28L << 10, reserved), Int.MaxValue.toLong)
  }

  test("the device a case sees is capped at the server heap's memory budget") {
    val heap = CLI.serverHeapMegabytes(2, runner, reserved)
    assertEquals(
      CLI.emulationSettings(2, 8, runner, heap, reserved)(environment.DeviceMemoryBytes).toLong,
      MemoryBudget.forHeap(heap << 20).limit
    )
  }

  test("execution workers fill the machine, whatever the case concurrency") {
    assertEquals(CLI.executionWorkers(1), 1)
    assertEquals(CLI.executionWorkers(4), 4)
    assertEquals(CLI.executionWorkers(128), 64)
    assume(sys.env.get(environment.ExecutionThreadCount).forall(_.isEmpty))
    val heap = CLI.serverHeapMegabytes(2, runner, reserved)
    for (jobs <- Seq(1, 2, 4)) {
      val settings = CLI.emulationSettings(jobs, 4, runner, heap, reserved)
      assertEquals(settings(environment.ExecutionThreadCount), "4", s"jobs $jobs")
      assertEquals(settings("OMP_NUM_TEAMS_DEV"), "2", s"jobs $jobs")
    }
  }

  test("an -Xmx override of the server options sets the advertised device memory") {
    val heap = CLI.effectiveHeapMegabytes(8, 64L << 30, reserved, Vector("-Xmx4g"))
    assertEquals(heap, 4096L)
    assertEquals(
      CLI.emulationSettings(8, 8, 64L << 30, heap, reserved)(environment.DeviceMemoryBytes).toLong,
      MemoryBudget.forHeap(4096L << 20).limit
    )
    assertEquals(CLI.effectiveHeapMegabytes(8, 64L << 30, reserved, Vector("-Xms1g", "-Xmx2g", "-Xmx1g")), 1024L)
    assertEquals(CLI.effectiveHeapMegabytes(8, 64L << 30, reserved, Vector("-Xmx1073741824")), 1024L)
    assertEquals(
      CLI.effectiveHeapMegabytes(8, 64L << 30, reserved, Vector("-Xmx")),
      CLI.serverHeapMegabytes(8, 64L << 30, reserved)
    )
  }

  test("the forwarded environment carries the checks and the device memory") {
    val heap      = CLI.serverHeapMegabytes(2, runner, reserved)
    val forwarded =
      CLI.emulationSettings(2, 8, runner, heap, reserved)(
        conformanceEnvironment.ForwardedEnvironmentKeys
      ).split(',').toSet
    assertEquals(forwarded, Set(environment.TraceList, environment.DeviceMemoryBytes, environment.Checks))
  }
}
