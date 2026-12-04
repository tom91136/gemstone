package net.kurobako.gemstone.vm

import net.kurobako.gemstone.*
import net.kurobako.gemstone.string.*

object ConcurrencyChecks {
  private val Tokens = Set("races", "strict", "fail")

  val Off: ConcurrencyChecks = ConcurrencyChecks(races = false, failOnRace = false, strict = false)

  /** A comma-separated list of `races`, which reports shared-memory races on stderr, `strict`, which reports undefined
    * behaviour that the interpreters otherwise tolerate, and `fail`, which also fails a launch that raced or broke a
    * strict check. The empty list turns every check off.
    */
  def parse(value: String): Either[String, ConcurrencyChecks] = {
    val tokens = value.split(',').toVector.map(_.trim.toLowerCaseRoot).filter(_.nonEmpty)
    tokens.find(token => !Tokens.contains(token)) match {
      case Some(unknown) => Left(s"unknown concurrency check '$unknown': expected 'races', 'strict', or 'fail'")
      case None if tokens.contains("fail") && !tokens.contains("races") && !tokens.contains("strict") =>
        Left("concurrency check 'fail' needs 'races' or 'strict'")
      case None =>
        Right(
          ConcurrencyChecks(
            races = tokens.contains("races"),
            failOnRace = tokens.contains("fail"),
            strict = tokens.contains("strict")
          )
        )
    }
  }

  def fromEnvironment(values: Map[String, String]): Either[String, ConcurrencyChecks] =
    configuration.lookup(values, environment.Checks).fold(Right(Off))(parse(_))
}

/** Which checks a launch runs besides executing, from `GEMSTONE_CHECKS`. */
case class ConcurrencyChecks(races: Boolean, failOnRace: Boolean, strict: Boolean = false) derives CanEqual {

  /** The monitor one task reports races to, or none when race checking is off. `module` names the loaded module on a
    * race line.
    */
  def monitor(handler: Event => Either[Fault, Unit], module: Option[String] = None): Option[RaceMonitor] =
    Option.when(races)(RaceMonitor(handler, module))

  /** The monitor one task reports strict-mode findings to, or none when strict checking is off. */
  def strictMonitor(handler: Event => Either[Fault, Unit]): Option[StrictMonitor] =
    Option.when(strict)(StrictMonitor(handler))

  /** The fault a task that raced or broke a strict check fails with, once it has otherwise succeeded. */
  def verdict(monitor: Option[RaceMonitor], strictMonitor: Option[StrictMonitor] = None): Either[Fault, Unit] =
    monitor.fold(Right(()))(_.verdict(failOnRace)).flatMap(_ => strictMonitor.fold(Right(()))(_.verdict(failOnRace)))
}
