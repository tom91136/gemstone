package net.kurobako.gemstone.semantics.render

import java.nio.file.Files
import java.nio.file.Path
import net.kurobako.gemstone.testing.*
import scala.concurrent.duration.*
import scala.jdk.CollectionConverters.*

class BitwuzlaSuite extends Suite {
  private val unparsable = "(set-logic QF_BV)\n(assert (bogus))\n(check-sat)\n"

  // 2xy as a difference of squares: unsat, and past any limit a test would spend proving it
  private val hard =
    """|(set-logic QF_BV)
       |(declare-const x (_ BitVec 64))
       |(declare-const y (_ BitVec 64))
       |(define-fun l () (_ BitVec 128)
       |  (bvshl (bvmul ((_ zero_extend 64) x) ((_ zero_extend 64) y)) (_ bv1 128)))
       |(define-fun r () (_ BitVec 128)
       |  (bvsub (bvsub (bvmul (bvadd ((_ zero_extend 64) x) ((_ zero_extend 64) y))
       |                        (bvadd ((_ zero_extend 64) x) ((_ zero_extend 64) y)))
       |                 (bvmul ((_ zero_extend 64) x) ((_ zero_extend 64) x)))
       |          (bvmul ((_ zero_extend 64) y) ((_ zero_extend 64) y))))
       |(assert (distinct l r))
       |(check-sat)""".stripMargin

  private def installed(): Path = {
    assume(Bitwuzla.executable.isDefined, "no bitwuzla binary on GEMSTONE_BITWUZLA_EXE or PATH")
    Bitwuzla.executable.get
  }

  private def stub(directory: Path, lines: String*): Path = {
    assume(java.io.File.separatorChar == '/', "the solver stub is a shell script")
    val solver = directory.resolve("solver")
    Files.writeString(solver, (Seq("#!/bin/sh") ++ lines).mkString("\n") + "\n")
    assert(solver.toFile.setExecutable(true), solver.toString)
    solver
  }

  test("a query the solver rejects reports its reason instead of waiting out the limit") {
    val verdict = Bitwuzla.solve(installed(), unparsable, 5.seconds)
    verdict match {
      case Verdict.Undecided(reason) => assert(reason.contains("query.smt2"), reason)
      case other                     => fail(s"expected the solver's reason, got $other")
    }
  }

  test("a check that reaches the solver's limit is reported as unknown, not as a missing verdict") {
    files.temporary { directory =>
      val arguments = directory.resolve("arguments")
      val solver    = stub(directory, s"""printf '%s\\n' "$$@" > '$arguments'""", "echo unknown")
      assertEquals(Bitwuzla.solve(solver, hard, 3.seconds), Verdict.Undecided("solver returned unknown"))
      val recorded = Files.readAllLines(arguments).asScala.toSeq
      assertEquals(recorded.take(3), Seq("-m", "-T", "1500"))
      assert(recorded.lift(3).exists(_.endsWith("query.smt2")), recorded)
    }
  }

  test("a check the solver outlives is reported as no verdict within the limit") {
    files.temporary { directory =>
      val solver = stub(directory, "exec sleep 60")
      assertEquals(Bitwuzla.solve(solver, hard, 1.second), Verdict.Undecided("no verdict within 1 second"))
    }
  }
}
