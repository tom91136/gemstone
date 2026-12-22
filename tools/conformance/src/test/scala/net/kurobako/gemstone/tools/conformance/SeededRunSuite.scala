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

  /** A line in the monitor's exact format, so the reader's anchored match is exercised. */
  private def race(module: Option[String] = None, offset: Long = 0x4L, kernel: String = "reduce"): String =
    s"data race on shared memory offset 0x${offset.toHexString} in kernel '$kernel'" +
      module.fold("")(name => s" (module '$name')") +
      ", workgroup (0, 0, 0): thread 0 wrote at instruction 0x8 and thread 1 read at instruction 0xc " +
      "with no barrier between them\n"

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
          race()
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
        runDirectory(root, schedule, Vector(("r1/unified/alpha", "pass", race(offset = 0L)))),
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
          Vector(("r1/vendor_cuda_cusparse/alpha", "pass", race()))
        ),
        schedule
      )
    }
    val comparison = SeededRun.compare(runs)
    assertEquals(comparison.cases.map(_.verdict), Vector(Verdict.RaceInVendor))
    assert(!comparison.failed)
  }

  test("a quoted race phrase is not counted as a race") {
    val root = Files.createTempDirectory("seeded-quoted-race-")
    val run  = SeededRun.readRun(
      runDirectory(
        root,
        "fixed",
        Vector(("r1/unified/alpha", "pass", "note: data race on shared memory offset 0x0\nok\n"))
      ),
      "fixed"
    )
    assertEquals(run.races, Vector.empty)
  }

  test("a truncated race report says at least the printed count") {
    val root   = Files.createTempDirectory("seeded-truncated-")
    val output =
      "data race on shared memory offset 0x4 in kernel 'reduce', workgroup (0, 0, 0): thread 0 wrote at " +
        "instruction 0x8 and thread 1 read at instruction 0xc with no barrier between them\n" +
        "further data races are not printed\n"
    val run = SeededRun.readRun(runDirectory(root, "fixed", Vector(("r1/unified/alpha", "pass", output))), "fixed")
    val comparison = SeededRun.compare(Vector(run))
    assert(SeededRun.report(comparison, "w", "races").contains("at least 1 line(s)"), "report must not under-count")
  }

  test("a case skipped under one schedule is not an emulator defect") {
    val root = Files.createTempDirectory("seeded-skip-")
    val runs = Vector(
      SeededRun.readRun(
        runDirectory(root.resolve("a"), "fixed", Vector(("r1/unified/alpha", "pass", "ok\n"))),
        "fixed"
      ),
      SeededRun.readRun(
        runDirectory(root.resolve("b"), "random-1", Vector(("r1/unified/alpha", "skip", ""))),
        "random-1"
      )
    )
    val comparison = SeededRun.compare(runs)
    assertEquals(comparison.cases.head.verdict.label, "not run (skipped or missing)")
    assert(comparison.failed)
  }

  test("a raced case is not listed as a seed-dependent result with no race") {
    val root = Files.createTempDirectory("seeded-raced-dependent-")
    val race =
      "data race on shared memory offset 0x4 in kernel 'k', workgroup (0, 0, 0): thread 0 wrote at instruction 0x8 " +
        "and thread 1 read at instruction 0xc with no barrier between them\n"
    val runs = Vector(
      SeededRun.readRun(
        runDirectory(root.resolve("a"), "fixed", Vector(("r1/unified/alpha", "pass", "ok\n"))),
        "fixed"
      ),
      SeededRun.readRun(
        runDirectory(root.resolve("b"), "random-1", Vector(("r1/unified/alpha", "failure", race))),
        "random-1"
      )
    )
    val text  = SeededRun.report(SeededRun.compare(runs), "w", "races")
    val start = text.indexOf("## Seed-dependent results")
    val end   = text.indexOf("## Races")
    assert(start >= 0 && end > start)
    assert(
      !text.substring(start, end).contains("r1/unified/alpha"),
      "raced case must not appear in the no-race section"
    )
  }

  test("equivalent schedule spellings run once") {
    assertEquals(
      SeededRun.schedules(Vector("FIXED", "fixed", "random:01", "random:1", "pct:02:3", "pct:2:3")).map(_.value),
      Vector("fixed", "random:1", "pct:2:3")
    )
  }

  test("a blank seed is refused") {
    interceptMessage[IllegalArgumentException]("blank concurrency schedule") {
      SeededRun.schedules(Vector(""))
    }
  }

  test("an empty check list is refused") {
    assertEquals(SeededRun.checksSetting(""), Left("checks must not be empty; use 'off' to disable"))
    assertEquals(SeededRun.checksSetting("off"), Right(None))
    assertEquals(SeededRun.checksSetting("none"), Right(None))
    assertEquals(SeededRun.checksSetting("races,fail"), Right(Some("races,fail")))
  }

  test("checks without a seed are refused") {
    assertEquals(SeededRun.seededChecks(Vector.empty, Some("races")), Left("--checks needs --seed"))
    assertEquals(SeededRun.seededChecks(Vector.empty, None), Right(None))
    assertEquals(SeededRun.seededChecks(Vector("random:1"), None), Right(Some("races")))
    assertEquals(SeededRun.seededChecks(Vector("random:1"), Some("off")), Right(None))
  }

  test("a schedule without a report is recorded and the report still lists it") {
    val root = Files.createTempDirectory("seeded-schedule-failure-")
    val run  = SeededRun.readRun(runDirectory(root, "fixed", Vector(("r1/unified/alpha", "pass", "ok\n"))), "fixed")
    val comparison =
      SeededRun.compare(Vector(run), Vector(SeededRun.ScheduleFailure("random-1", "server did not start")))
    assert(comparison.failed)
    val text = SeededRun.report(comparison, "w", "races")
    assert(text.contains("## Failed schedules"))
    assert(text.contains("random-1"))
    assert(text.contains("server did not start"))
  }

  test("clearing a schedule removes an earlier run") {
    val directory = Files.createTempDirectory("seeded-clear-")
    write(directory.resolve("direct/run-1/junit.xml"), "<testsuite/>")
    SeededRun.clearRun(directory)
    assert(!Files.exists(directory))
  }

  test("the summary word matches a non-zero driver status") {
    val root = Files.createTempDirectory("seeded-word-")
    val run  = SeededRun.readRun(runDirectory(root, "fixed", Vector(("r1/unified/alpha", "pass", "ok\n"))), "fixed")
    val comparison = SeededRun.compare(Vector(run))
    assertEquals(SeededRun.outcome(comparison, Vector(0)), "passed")
    assertEquals(SeededRun.outcome(comparison, Vector(0, 124)), "failed")
  }

  test("a race line must match the monitor format") {
    val line =
      "data race on shared memory offset 0x4 in kernel 'reduce' (module '/artifacts/support/lib/libx.so'), " +
        "workgroup (0, 0, 0): thread 0 atomically wrote at function 'f' instruction 0x8 and thread 1 read at " +
        "instruction 0xc with no barrier between them"
    assert(SeededRun.isRaceLine(line))
    assertEquals(SeededRun.raceModule(line), Some("/artifacts/support/lib/libx.so"))
    assert(!SeededRun.isRaceLine(line.replace(" with no barrier between them", "")))
    assert(!SeededRun.isRaceLine("note: " + line))
  }

  test("a global race line matches the monitor format") {
    val line =
      "data race on global memory allocation 7 offset 0x10 in kernel 'reduce' " +
        "(module '/artifacts/support/lib/libx.so'): workgroup (0, 0, 0) thread 0 atomically wrote at " +
        "function 'f' instruction 0x8 and workgroup (1, 0, 0) thread 1 read at instruction 0xc with no ordering " +
        "between them"
    assert(SeededRun.isRaceLine(line))
    assertEquals(SeededRun.raceModule(line), Some("/artifacts/support/lib/libx.so"))
    val bare = line.replace(" (module '/artifacts/support/lib/libx.so')", "")
    assert(SeededRun.isRaceLine(bare))
    assertEquals(SeededRun.raceModule(bare), None)
    assert(!SeededRun.isRaceLine(line.replace(" with no ordering between them", "")))
  }

  test("a stable program id falls back to the program-name split") {
    val line      = race(Some("program-7"), offset = 0L)
    val root      = Files.createTempDirectory("seeded-program-id-")
    val suiteRuns = Vector("fixed", "random-1").map { schedule =>
      SeededRun.readRun(
        runDirectory(root.resolve("suite"), schedule, Vector(("r1/unified/alpha", "pass", line))),
        schedule
      )
    }
    val vendorRuns = Vector("fixed", "random-1").map { schedule =>
      SeededRun.readRun(
        runDirectory(root.resolve("vendor"), schedule, Vector(("r1/vendor_cuda_cusparse/alpha", "pass", line))),
        schedule
      )
    }
    assertEquals(SeededRun.compare(suiteRuns).cases.map(_.verdict), Vector(Verdict.RaceInProgram))
    assertEquals(SeededRun.compare(vendorRuns).cases.map(_.verdict), Vector(Verdict.RaceInVendor))
  }

  test("a race names the loaded module and a loaded library is a vendor module") {
    val line = race(Some("/artifacts/cuda/sm_89/support-13.3/lib/libcublas.so.13"), offset = 0L)
    assert(SeededRun.isRaceLine(line))
    assertEquals(SeededRun.raceModule(line), Some("/artifacts/cuda/sm_89/support-13.3/lib/libcublas.so.13"))
    assertEquals(SeededRun.raceModule(race(offset = 0L)), None)
    val root = Files.createTempDirectory("seeded-support-module-")
    val runs = Vector("fixed", "random-1").map { schedule =>
      SeededRun.readRun(runDirectory(root, schedule, Vector(("r1/unified/alpha", "pass", line))), schedule)
    }
    val comparison = SeededRun.compare(runs)
    assertEquals(comparison.cases.map(_.verdict), Vector(Verdict.RaceInVendor))
    assert(!comparison.failed)
  }

  test("a vendor kernel linked into the suite image is recorded, whatever the module path") {
    val kernel = "_ZN7rocprim17ROCPRIM_400100_NS6detail17trampoline_kernelINS1_24wrapped_partition_configE"
    val line   = race(Some("/artifacts/hip/gfx906/unified"), offset = 0L, kernel = kernel)
    assertEquals(SeededRun.raceKernel(line), Some(kernel))
    assert(SeededRun.isVendorSymbol(kernel))
    val root = Files.createTempDirectory("seeded-linked-vendor-")
    val runs = Vector("fixed", "random-1").map { schedule =>
      SeededRun.readRun(runDirectory(root, schedule, Vector(("r1/unified/alpha", "pass", line))), schedule)
    }
    val comparison = SeededRun.compare(runs)
    assertEquals(comparison.cases.map(_.verdict), Vector(Verdict.RaceInVendor))
    assert(!comparison.failed)
  }

  test("a suite kernel linked into the same image fails") {
    val kernel = "_ZN12_GLOBAL__N_17overlapEPj"
    val line   = race(Some("/artifacts/hip/gfx906/unified"), offset = 0L, kernel = kernel)
    assert(!SeededRun.isVendorSymbol(kernel))
    val root = Files.createTempDirectory("seeded-linked-suite-")
    val runs = Vector("fixed", "random-1").map { schedule =>
      SeededRun.readRun(runDirectory(root, schedule, Vector(("r1/unified/alpha", "pass", line))), schedule)
    }
    val comparison = SeededRun.compare(runs)
    assertEquals(comparison.cases.map(_.verdict), Vector(Verdict.RaceInProgram))
    assert(comparison.failed)
  }

  test("a vendor function named on an access is recorded like a vendor kernel") {
    val function = "_ZN6thrust6system6detail7generic11somethingEv"
    val line     =
      "data race on shared memory offset 0x4 in kernel 'k', workgroup (0, 0, 0): thread 0 wrote at " +
        s"function '$function' instruction 0x8 and thread 1 read at instruction 0xc with no barrier between them\n"
    assert(SeededRun.isRaceLine(line))
    assertEquals(SeededRun.raceFunctions(line), Vector(function))
    assert(SeededRun.isVendorSymbol(function))
    val root = Files.createTempDirectory("seeded-vendor-function-")
    val runs = Vector("fixed", "random-1").map { schedule =>
      SeededRun.readRun(runDirectory(root, schedule, Vector(("r1/unified/alpha", "pass", line))), schedule)
    }
    assertEquals(SeededRun.compare(runs).cases.map(_.verdict), Vector(Verdict.RaceInVendor))
  }

  test("a symbol's outermost namespace decides whether it is vendor code") {
    assertEquals(SeededRun.symbolNamespace("_ZN7rocprim6detail3fooEv"), Some("rocprim"))
    assertEquals(SeededRun.symbolNamespace("_ZNK6thrust6system3barEv"), Some("thrust"))
    assertEquals(SeededRun.symbolNamespace("_ZN12_GLOBAL__N_17overlapEPj"), Some("_GLOBAL__N_1"))
    assertEquals(SeededRun.symbolNamespace("plainKernel"), None)
    assertEquals(SeededRun.symbolNamespace("_Z7ordinaryv"), None)
    assert(SeededRun.isVendorSymbol("_ZN7rocprim6detail3fooEv"))
    assert(!SeededRun.isVendorSymbol("_ZN12_GLOBAL__N_17overlapEPj"))
  }

  test("a vendor program's race is recorded even when the module is a suite image") {
    val line = race(Some("/artifacts/cuda/sm_89/unified"), offset = 0L)
    val root = Files.createTempDirectory("seeded-suite-module-")
    val runs = Vector("fixed", "random-1").map { schedule =>
      SeededRun.readRun(runDirectory(root, schedule, Vector(("r1/vendor_cuda_cusparse/alpha", "pass", line))), schedule)
    }
    val comparison = SeededRun.compare(runs)
    assertEquals(comparison.cases.map(_.verdict), Vector(Verdict.RaceInVendor))
    assert(!comparison.failed)
  }

  test("a race in a vendor program's own executable is recorded") {
    val line = race(Some("/artifacts/hip/gfx906/vendor_hip_rocthrust_count"), offset = 0L)
    val root = Files.createTempDirectory("seeded-vendor-executable-")
    val runs = Vector("fixed", "random-1").map { schedule =>
      SeededRun.readRun(
        runDirectory(root, schedule, Vector(("r1/vendor_hip_rocthrust_count/alpha", "pass", line))),
        schedule
      )
    }
    val comparison = SeededRun.compare(runs)
    assertEquals(comparison.cases.map(_.verdict), Vector(Verdict.RaceInVendor))
    assert(!comparison.failed)
  }

  test("a race without a module keeps the program-name split") {
    val suite     = race(offset = 0L)
    val vendor    = suite
    val root      = Files.createTempDirectory("seeded-module-fallback-")
    val suiteRuns = Vector("fixed", "random-1").map { schedule =>
      SeededRun.readRun(
        runDirectory(root.resolve("suite"), schedule, Vector(("r1/unified/alpha", "pass", suite))),
        schedule
      )
    }
    val vendorRuns = Vector("fixed", "random-1").map { schedule =>
      SeededRun.readRun(
        runDirectory(root.resolve("vendor"), schedule, Vector(("r1/vendor_cuda_cusparse/alpha", "pass", vendor))),
        schedule
      )
    }
    assertEquals(SeededRun.compare(suiteRuns).cases.map(_.verdict), Vector(Verdict.RaceInProgram))
    assertEquals(SeededRun.compare(vendorRuns).cases.map(_.verdict), Vector(Verdict.RaceInVendor))
  }

  test("the report names each schedule, the verdict, and each race") {
    val root = Files.createTempDirectory("seeded-report-")
    val runs = Vector(
      SeededRun.readRun(runDirectory(root, "fixed", Vector(("r1/unified/alpha", "pass", "ok\n"))), "fixed"),
      SeededRun.readRun(
        runDirectory(root, "random-1", Vector(("r1/unified/alpha", "pass", race(offset = 0L)))),
        "random:1"
      )
    )
    val text = SeededRun.report(SeededRun.compare(runs), "seeded-bounded", "races")
    assert(text.contains("| case | fixed | random:1 | verdict |"), text)
    assert(text.contains("| r1/unified/alpha | pass | pass | race in program (fails) |"), text)
    assert(text.contains("data race on shared memory offset 0x0"), text)
  }
}
