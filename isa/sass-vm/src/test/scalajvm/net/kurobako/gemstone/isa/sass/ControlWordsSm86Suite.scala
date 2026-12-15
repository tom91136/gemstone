package net.kurobako.gemstone.isa.sass

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.Workgroups
import scala.io.Source

class ControlWordsSm86Suite extends Suite {
  private case class Scheduled(
      source: String,
      kernel: String,
      path: ControlWords.Path,
      words: Vec[BigInt],
      schedule: Vec[Scheduling]
  ) {
    def name: String = s"$source $kernel #${path.first}"
  }

  private def resource(name: String): Array[Byte] =
    Option(getClass.getResourceAsStream(s"controlwords/$name")).fold(fail(s"missing resource $name"))(stream =>
      try stream.readAllBytes()
      finally stream.close()
    )

  private lazy val table: ControlWords.Table = ControlWords.tables.getOrElse("sm_86", fail("no sm_86 table"))

  private lazy val sources: Vec[String] =
    Vec.from(Source.fromBytes(resource("manifest-sm86.tsv"), "UTF-8").getLines().filter(_.nonEmpty).map { line =>
      val Array(source, target) = line.split('\t')
      s"$source.$target.cubin"
    })

  private lazy val corpus: Vec[Scheduled] = sources.flatMap { source =>
    val module  = Cubin.decode(Vec.unsafeWrapArray(resource(source))).fold(error => fail(s"$source: $error"), identity)
    val program = new LoadedProgram(module, Map.empty, Workgroups.Sequential, Harness.text)
    module.kernels.flatMap { kernel =>
      val (graph, uses, instructions) =
        program.staticCode(kernel.name).fold(error => fail(s"$source ${kernel.name}: ${error.message}"), identity)
      ControlWords.paths(graph, uses, instructions).map { path =>
        val code = instructions.slice(path.first, path.first + path.steps.size)
        Scheduled(source, kernel.name.raw, path, code.flatMap(_.encodingWord), code.flatMap(_.scheduling))
      }
    }
  }

  private def regenerated(unit: Scheduled): Vec[Scheduling] =
    ControlWords.regenerate(table, unit.path).fold(error => fail(s"${unit.name}: $error"), identity)

  test("every sm_86 kernel of the corpus has a ptxas schedule on each of its paths") {
    assertEquals(sources.size, 11)
    assertEquals(corpus.map(unit => (unit.source, unit.kernel)).distinct.size, 36)
    corpus.foreach { unit =>
      assertEquals(unit.schedule.size, unit.path.steps.size, unit.name)
      assertEquals(unit.words.size, unit.path.steps.size, unit.name)
    }
  }

  test("the sm_86 table is no stricter than ptxas on the kernels it was harvested from, but for the pinned paths") {
    val kept = corpus.filterNot(unit => ControlWords.heldOut(unit.source))
    assert(kept.nonEmpty && kept.size < corpus.size, "the corpus has harvested and held-out programs")
    val violating = kept.flatMap(unit =>
      ControlWords.violations(table, unit.path, unit.schedule, harvested = true).map(found => (unit.name, found._1))
    )
    assertEquals(
      violating,
      Vec(
        ("intchain.sm_86.cubin intfan #0", 8),
        ("intchain.sm_86.cubin intfan #0", 9),
        ("intchain.sm_86.cubin intfan #0", 21),
        ("intchain.sm_86.cubin intwide #0", 20),
        ("mufu.sm_86.cubin mufu #113", 133)
      )
    )
  }

  test("every sm_86 path regenerates to a schedule that meets the table") {
    corpus.foreach(unit =>
      assertEquals(ControlWords.violations(table, unit.path, regenerated(unit)), Vec.empty[(Int, String)], unit.name)
    )
  }

  test("the fields ptxas wrote on sm_86 encode back to its words, and regenerated fields decode as written") {
    corpus.foreach { unit =>
      unit.words.zip(unit.schedule).foreach((word, scheduling) =>
        assertEquals(ControlWords.encode(word, scheduling), word, unit.name)
      )
      unit.words.zip(regenerated(unit)).foreach { (word, scheduling) =>
        val encoded = ControlWords.encode(word, scheduling)
        assertEquals(Scheduling.decode(Generation.Modern, encoded), Right(Some(scheduling)), unit.name)
        assertEquals(
          Targets.disassemble(Array.tabulate(16)(at => (encoded >> (8 * at)).toByte), 86).map(_.operation),
          Targets.disassemble(Array.tabulate(16)(at => (word >> (8 * at)).toByte), 86).map(_.operation),
          s"${unit.name} stall ${scheduling.stall} yield ${scheduling.yieldHint}"
        )
      }
    }
  }
}
