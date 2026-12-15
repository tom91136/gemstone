package net.kurobako.gemstone.tools.conformance

import java.nio.file.Files
import java.nio.file.Path
import net.kurobako.gemstone.environment
import net.kurobako.gemstone.rpc.MemoryBudget
import scala.jdk.CollectionConverters.*

class ServerHeapSuite extends munit.FunSuite {
  private val runner      = 15983L << 20
  private val workstation = 123L << 30

  test("the server, two cases, and the build fit the memory of a CI runner") {
    val heap = CLI.serverHeapMegabytes(2, runner)
    assert(heap + 2 * CLI.CaseMegabytes + CLI.ReservedMegabytes <= (runner >> 20), s"heap $heap MB")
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
    val budget = CLI.memoryBudgetMegabytes(runner, CLI.serverHeapMegabytes(2, runner))
    for ((program, megabytes) <- selected)
      assert(
        2 * megabytes <= budget,
        s"$program records $megabytes MB, so two cases need ${2 * megabytes} MB of the $budget MB budget"
      )
  }

  test("a workstation keeps the heap sized by its concurrent cases") {
    assertEquals(CLI.serverHeapMegabytes(16, workstation), 28L << 10)
    assertEquals(CLI.serverHeapMegabytes(2, workstation), 14L << 10)
  }

  test("a small host keeps a usable heap") {
    assertEquals(CLI.serverHeapMegabytes(2, 8L << 30), CLI.MinimumHeapMegabytes)
  }

  test("the case budget is the memory the server heap and the reserve leave") {
    val heap = CLI.serverHeapMegabytes(2, runner)
    assertEquals(CLI.memoryBudgetMegabytes(runner, heap), (runner >> 20) - heap - CLI.ReservedMegabytes)
    assertEquals(CLI.memoryBudgetMegabytes(runner, heap), 2 * CLI.CaseMegabytes)
  }

  test("the case budget stays positive and bounded") {
    assertEquals(CLI.memoryBudgetMegabytes(8L << 30, CLI.MinimumHeapMegabytes), 1L)
    assertEquals(CLI.memoryBudgetMegabytes(Long.MaxValue, 28L << 10), Int.MaxValue.toLong)
  }

  test("the device a case sees is capped at the server heap's memory budget") {
    val heap = CLI.serverHeapMegabytes(2, runner)
    assertEquals(
      CLI.emulationSettings(2, 8, runner, heap)(environment.DeviceMemoryBytes).toLong,
      MemoryBudget.forHeap(heap << 20).limit
    )
  }

  test("an -Xmx override of the server options sets the advertised device memory") {
    val heap = CLI.effectiveHeapMegabytes(8, 64L << 30, Vector("-Xmx4g"))
    assertEquals(heap, 4096L)
    assertEquals(
      CLI.emulationSettings(8, 8, 64L << 30, heap)(environment.DeviceMemoryBytes).toLong,
      MemoryBudget.forHeap(4096L << 20).limit
    )
    assertEquals(CLI.effectiveHeapMegabytes(8, 64L << 30, Vector("-Xms1g", "-Xmx2g", "-Xmx1g")), 1024L)
    assertEquals(CLI.effectiveHeapMegabytes(8, 64L << 30, Vector("-Xmx1073741824")), 1024L)
    assertEquals(
      CLI.effectiveHeapMegabytes(8, 64L << 30, Vector("-Xmx")),
      CLI.serverHeapMegabytes(8, 64L << 30)
    )
  }

  test("the forwarded environment carries the checks and the device memory") {
    val forwarded =
      CLI.emulationSettings(2, 8, runner, CLI.serverHeapMegabytes(2, runner))(
        conformanceEnvironment.ForwardedEnvironmentKeys
      ).split(',').toSet
    assertEquals(forwarded, Set(environment.TraceList, environment.DeviceMemoryBytes, environment.Checks))
  }
}
