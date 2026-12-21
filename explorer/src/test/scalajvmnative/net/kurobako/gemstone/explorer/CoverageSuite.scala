package net.kurobako.gemstone.explorer

import java.util.concurrent.Callable
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.collection.Vec.*
import net.kurobako.gemstone.profile.AmdgpuGeneric
import net.kurobako.gemstone.testing.*
import scala.collection.mutable
import scala.concurrent.duration.*
import scala.io.Codec
import scala.io.Source
import scala.util.Using
import scala.util.matching.Regex

class CoverageSuite extends Suite {
  // classifying every target of every ISA takes about two minutes on 8 CPUs
  override def baseTimeout: FiniteDuration = 15.minutes
  private val lanes                        = Set("Lane", "Machine", "Both", "LoadTime")
  private val executable                   = Set("Lane", "Machine", "Both")

  /** The classes a policy row may expect. `Unverified` marks a form with executable semantics taken from documentation
    * rather than hardware evidence: its row must match an executable form, where the others must equal its class.
    */
  private val exceptions  = Set("NoOp", "NotModelled", "NotImplemented", "NotInstantiated", "Unverified")
  private val ratchetPath = "explorer/src/test/resources/coverage/ratchet.tsv"

  private case class Classified(isa: String, target: Option[String], mnemonic: String, name: String, actual: String) {
    def label: String                = s"$isa ${target.getOrElse("-")} $mnemonic $name"
    lazy val processors: Vec[String] = {
      val name = target.getOrElse("")
      AmdgpuGeneric.members.get(name).fold(Vec(name))(_.toVec)
    }
  }

  private case class Rule(isa: String, target: Regex, mnemonic: Regex, form: Regex, expected: String, reason: String)

  private case class Ratchet(isa: String, actual: String, limit: Int)

  private def table(name: String): Vec[Vec[String]] = {
    val stream = Option(getClass.getResourceAsStream(s"/coverage/$name")).getOrElse(fail(s"missing coverage/$name"))
    Using.resource(Source.fromInputStream(stream)(using Codec.UTF8)) { source =>
      Vec.from(source.getLines().drop(1).map(_.split('\t').toVec))
    }
  }

  private def classOf(semantics: Semantics): String = semantics match {
    case Semantics.Lane(_)             => "Lane"
    case Semantics.Machine(_)          => "Machine"
    case Semantics.Both(_, _)          => "Both"
    case Semantics.NoOp(_)             => "NoOp"
    case Semantics.LoadTime(_)         => "LoadTime"
    case Semantics.Unavailable(reason) => unavailableClass(reason)
  }

  private def unavailableClass(reason: Unavailable): String = reason match {
    case Unavailable.Mechanics(_)       => "Mechanics"
    case Unavailable.NotModelled(_)     => "NotModelled"
    case Unavailable.NotImplemented(_)  => "NotImplemented"
    case Unavailable.NotInstantiated(_) => "NotInstantiated"
    case Unavailable.Unclassified       => "Unclassified"
  }

  private def walk(language: Language): Vec[Option[String]] = {
    val model = language.model
    if (model.targets.isEmpty) Vec(None) else model.targets.map(target => Some(target))
  }

  // same-named forms of an entry are told apart by their order in it, as name#2 from the second on
  private def named(forms: Vec[View.Form]): Vec[(String, View.Form)] = {
    val seen = mutable.Map.empty[String, Int].withDefaultValue(0)
    forms.map { form =>
      seen(form.name) += 1
      val ordinal = seen(form.name)
      (if (ordinal == 1) form.name else s"${form.name}#$ordinal", form)
    }
  }

  private def classifyEntry(model: Model, language: Language, target: Option[String], entry: View.Entry)
      : Vec[Classified] =
    named(entry.forms).map((name, form) =>
      Classified(language.toString, target, entry.mnemonic, name, classOf(model.semanticsOf(entry, form)))
    )

  private def classifyTarget(language: Language, target: Option[String], pool: ExecutorService)
      : Vec[Classified] = {
    val model   = language.model
    val entries = model.entries(target)
    entries.headOption.foreach(entry =>
      entry.forms.headOption.foreach(form => model.semantics(entry, form))
    )
    if (entries.size <= 1) entries.flatMap(classifyEntry(model, language, target, _))
    else
      entries
        .map(entry =>
          pool.submit(new Callable[Vec[Classified]] {
            def call(): Vec[Classified] = classifyEntry(model, language, target, entry)
          })
        )
        .flatMap(_.get())
  }

  private lazy val classified: Vec[Classified] = {
    val pool = Executors.newFixedThreadPool(
      math.max(1, Runtime.getRuntime.availableProcessors()),
      (runnable: Runnable) => {
        val thread = new Thread(runnable)
        thread.setDaemon(true)
        thread
      }
    )
    try Language.values.toVec.flatMap(language => walk(language).flatMap(classifyTarget(language, _, pool)))
    finally pool.shutdown()
  }

  private lazy val rules: Vec[Rule] =
    table("policy.tsv").map(row =>
      Rule(isa = row(0), target = row(1).r, mnemonic = row(2).r, form = row(3).r, expected = row(4), reason = row(5))
    )

  private lazy val ratchet: Vec[Ratchet] = table("ratchet.tsv").map(row => Ratchet(row(0), row(1), row(2).toInt))

  private lazy val rulesByIsa: Map[String, Vector[Rule]] = rules.toVector.groupBy(_.isa)

  private val matchedRules = mutable.Map.empty[Classified, Option[Rule]]

  private val rulesByTarget   = mutable.Map.empty[(String, Option[String]), Vector[Rule]]
  private val rulesByMnemonic = mutable.Map.empty[(String, Option[String], String), Vector[Rule]]

  private def targetRules(form: Classified): Vector[Rule] =
    rulesByTarget.getOrElseUpdate(
      (form.isa, form.target),
      rulesByIsa.getOrElse(form.isa, Vector.empty).filter(rule => form.processors.exists(rule.target.matches(_)))
    )

  private def mnemonicRules(form: Classified): Vector[Rule] =
    rulesByMnemonic.getOrElseUpdate(
      (form.isa, form.target, form.mnemonic),
      targetRules(form).filter(_.mnemonic.matches(form.mnemonic))
    )

  private def ruleFor(form: Classified): Option[Rule] =
    matchedRules.getOrElseUpdate(form, mnemonicRules(form).find(_.form.matches(form.name)))

  private def covers(rule: Rule, form: Classified): Boolean =
    rule.isa == form.isa && form.processors.exists(rule.target.matches(_)) && rule.mnemonic.matches(form.mnemonic) &&
      rule.form.matches(form.name)

  test("policy rows expect an exception class and give a reason") {
    val invalid = rules.collect {
      case rule if !exceptions(rule.expected) =>
        s"${rule.isa} ${rule.mnemonic}: expects ${rule.expected}, which is not an exception"
      case rule if rule.reason.trim.isEmpty => s"${rule.isa} ${rule.mnemonic}: no reason"
    }
    assert(invalid.isEmpty, invalid.mkString("\n"))
  }

  test("each form has the class of its first matching policy row") {
    val mismatches = classified.flatMap(form =>
      ruleFor(form)
        .filter(rule => if (rule.expected == "Unverified") !executable(form.actual) else rule.expected != form.actual)
        .map(rule => s"${form.label}: expected ${rule.expected}, got ${form.actual}")
    )
    assert(mismatches.isEmpty, mismatches.mkString("\n"))
  }

  test("forms outside the lane, machine, both and load-time classes have a policy row") {
    val unruled = classified.filter(form => !lanes(form.actual) && ruleFor(form).isEmpty)
    assert(unruled.isEmpty, unruled.map(form => s"${form.label}: ${form.actual}").mkString("\n"))
  }

  test("every policy row matches a form on some target") {
    val firstMatched = mutable.Set.empty[Rule]
    classified.foreach(form => ruleFor(form).foreach(firstMatched += _))
    val formsByIsa = classified.groupBy(_.isa)
    val stale      = rules.filterNot(rule =>
      firstMatched(rule) || formsByIsa.getOrElse(rule.isa, Seq.empty).exists(covers(rule, _))
    )
    assert(stale.isEmpty, stale.map(rule => s"${rule.isa} ${rule.mnemonic} ${rule.form}").mkString("\n"))
  }

  test("class counts stay within the ratchet") {
    val counts = ratchet.map(entry =>
      (entry, classified.count(form => form.isa == entry.isa && form.actual == entry.actual))
    )
    val exceeded = counts.collect {
      case (entry, count) if count > entry.limit => s"${entry.isa} ${entry.actual}: $count, ratchet ${entry.limit}"
    }
    counts.foreach { (entry, count) =>
      if (count < entry.limit)
        println(s"ratchet: lower ${entry.isa} ${entry.actual} from ${entry.limit} to $count in $ratchetPath")
    }
    assert(exceeded.isEmpty, exceeded.mkString("\n"))
  }

  test("sibling processors are classified") {
    val unclassified = Vec("gfx805", "gfx902", "gfx909", "gfx1154", "gfx1171", "gfx1172").filterNot(name =>
      classified.exists(form => form.isa == "AMDGPU" && form.target.contains(name))
    )
    assert(unclassified.isEmpty, unclassified.mkString("\n"))
  }
}
