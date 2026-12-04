package net.kurobako.gemstone.tools.conformance

import SeededRun.*
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path

class SeededRunSuite extends munit.FunSuite {
  private def write(path: Path, text: String): Unit = {
    Files.createDirectories(path.getParent)
    val _ = Files.writeString(path, text, StandardCharsets.UTF_8)
  }

  private def xmlEscaped(text: String): String =
    text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

  private def runDirectory(root: Path, schedule: String, cases: Vector[(String, String, String)]): Path = {
    val directory = root.resolve(schedule)
    val run       = directory.resolve("direct/run-1")
    val counters  = scala.collection.mutable.HashMap.empty[String, Int]
    val testcases = cases.map { case (name, status, output) =>
      val key   = name.split('/').take(2).mkString("/")
      val index = counters.getOrElse(key, 0)
      counters(key) = index + 1
      val parts = name.split('/').toVector
      val body  = status match {
        case "pass"    => ""
        case "skip"    => "\n    <skipped message=\"SKIP\" />"
        case "failure" =>
          s"\n    <failure message=\"exit status 1\" />\n    <system-out>${xmlEscaped(output)}</system-out>"
      }
      val element =
        if (body.isEmpty) s"""  <testcase name="$name" classname="${parts(0)}" time="0.1"/>"""
        else s"""  <testcase name="$name" classname="${parts(0)}" time="0.1">$body\n  </testcase>"""
      val _ = write(run.resolve(parts(0)).resolve(parts(1)).resolve(s"$index").resolve("output.log"), output)
      element
    }
    val junit =
      s"""<?xml version="1.0" encoding="UTF-8"?>
         |<testsuite name="conformance" tests="${cases.size}" failures="0" skipped="0" time="1.000">
         |${testcases.mkString("\n")}
         |</testsuite>
         |""".stripMargin
    val _ = write(run.resolve("junit.xml"), junit)
    directory
  }

  test("schedules always run the fixed order first and tag each report directory") {
    assertEquals(
      SeededRun.schedules(Vector("random:1", "pct:2:3", "fixed")).map(_.tag),
      Vector("fixed", "random-1", "pct-2-3")
    )
  }

  test("an unknown schedule is refused") {
    interceptMessage[IllegalArgumentException]("invalid concurrency schedule 'random:x'") {
      SeededRun.schedules(Vector("random:x"))
    }
  }

  test("JUnit statuses and failure output are read") {
    val root      = Files.createTempDirectory("seeded-run-")
    val directory = runDirectory(
      root,
      "fixed",
      Vector(
        ("r1/unified/alpha", "pass", "ok\n"),
        ("r1/unified/beta", "failure", "failed\nRandomness seeded to: 12345\n"),
        ("r1/unified/gamma", "skip", "skipped\n")
      )
    )
    val run = SeededRun.readRun(directory, "fixed")
    assertEquals(
      run.cases.map(c => c.name -> c.status),
      Vector(
        "r1/unified/alpha" -> Status.Passed,
        "r1/unified/beta"  -> Status.Failed,
        "r1/unified/gamma" -> Status.Skipped
      )
    )
    assert(run.cases(1).message.contains("Randomness seeded to: <seed>"))
  }

  test("a race line in a case's output log is attached to that case") {
    val root      = Files.createTempDirectory("seeded-race-")
    val directory = runDirectory(
      root,
      "random-1",
      Vector(
        ("r1/unified/alpha", "pass", "ok\n"),
        (
          "r1/unified/beta",
          "pass",
          "data race on shared memory offset 0x4 in kernel 'reduce', workgroup (0, 0, 0): thread 0 wrote at instruction 0x8\n"
        )
      )
    )
    val run = SeededRun.readRun(directory, "random-1")
    assertEquals(run.races.map(_.caseName), Vector("r1/unified/beta"))
    assertEquals(run.races.map(_.program), Vector("unified"))
  }

  test("a failing Catch2 test is named from the shard output") {
    val root      = Files.createTempDirectory("seeded-catch2-")
    val separator = "-" * 40
    val output    =
      s"""$separator
         |atomics/cuda/integer-operations
         |$separator
         |./unified/src/cuda/memory_atomics.cu:190: FAILED:
         |  block 0 word 0: expected 8256, got 9142
         |""".stripMargin
    val run =
      SeededRun.readRun(runDirectory(root, "random-2", Vector(("r1/unified/shard", "failure", output))), "random:2")
    assertEquals(run.cases.head.failures, Vector("atomics/cuda/integer-operations"))
  }

  test("a case that keeps its result does not fail") {
    val root = Files.createTempDirectory("seeded-stable-")
    val runs = Vector("fixed", "random-1").map { schedule =>
      SeededRun.readRun(runDirectory(root, schedule, Vector(("r1/unified/alpha", "pass", "ok\n"))), schedule)
    }
    val comparison = SeededRun.compare(runs)
    assertEquals(comparison.cases.map(_.verdict), Vector(Verdict.Stable))
    assert(!comparison.failed)
  }

  test("a case that changes result with no race points at the emulator") {
    val root = Files.createTempDirectory("seeded-dependent-")
    val runs = Vector(
      SeededRun.readRun(runDirectory(root, "fixed", Vector(("r1/unified/alpha", "pass", "ok\n"))), "fixed"),
      SeededRun.readRun(runDirectory(root, "random-1", Vector(("r1/unified/alpha", "failure", "bad\n"))), "random-1")
    )
    val comparison = SeededRun.compare(runs)
    assertEquals(comparison.cases.map(_.verdict), Vector(Verdict.SeedDependent))
    assert(comparison.cases.head.seedDependent)
    assert(comparison.failed)
  }

  test("a race in a suite program fails the run") {
    val root = Files.createTempDirectory("seeded-program-race-")
    val runs = Vector("fixed", "random-1").map { schedule =>
      SeededRun.readRun(
        runDirectory(root, schedule, Vector(("r1/unified/alpha", "pass", "data race on shared memory offset 0x0\n"))),
        schedule
      )
    }
    val comparison = SeededRun.compare(runs)
    assertEquals(comparison.cases.map(_.verdict), Vector(Verdict.RaceInProgram))
    assert(comparison.failed)
  }

  test("a race in a vendor program is recorded and does not fail") {
    val root = Files.createTempDirectory("seeded-vendor-race-")
    val runs = Vector("fixed", "random-1").map { schedule =>
      SeededRun.readRun(
        runDirectory(
          root,
          schedule,
          Vector(("r1/vendor_cuda_cusparse/alpha", "pass", "data race on global memory allocation 7\n"))
        ),
        schedule
      )
    }
    val comparison = SeededRun.compare(runs)
    assertEquals(comparison.cases.map(_.verdict), Vector(Verdict.RaceInVendor))
    assert(!comparison.failed)
  }

  test("the report names each schedule, the verdict, and each race") {
    val root = Files.createTempDirectory("seeded-report-")
    val runs = Vector(
      SeededRun.readRun(runDirectory(root, "fixed", Vector(("r1/unified/alpha", "pass", "ok\n"))), "fixed"),
      SeededRun.readRun(
        runDirectory(root, "random-1", Vector(("r1/unified/alpha", "pass", "data race on shared memory offset 0x0\n"))),
        "random:1"
      )
    )
    val text = SeededRun.report(SeededRun.compare(runs), "seeded-bounded", "races")
    assert(text.contains("| case | fixed | random:1 | verdict |"), text)
    assert(text.contains("| r1/unified/alpha | pass | pass | race in program (fails) |"), text)
    assert(text.contains("data race on shared memory offset 0x0"), text)
  }
}
