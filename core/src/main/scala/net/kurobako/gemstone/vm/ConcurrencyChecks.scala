package net.kurobako.gemstone.vm

import net.kurobako.gemstone.*
import net.kurobako.gemstone.string.*

object ConcurrencyChecks {
  val Off: ConcurrencyChecks = ConcurrencyChecks(races = false, failOnRace = false)

  /** A comma-separated list of `races`, which reports shared-memory races on stderr, and `fail`, which also fails a
    * launch that raced. The empty list turns every check off.
    */
  def parse(value: String): Either[String, ConcurrencyChecks] = {
    val tokens = value.split(',').toVector.map(_.trim.toLowerCaseRoot).filter(_.nonEmpty)
    tokens.find(token => token != "races" && token != "fail") match {
      case Some(unknown) => Left(s"unknown concurrency check '$unknown': expected 'races' or 'fail'")
      case None if tokens.contains("fail") && !tokens.contains("races") =>
        Left("concurrency check 'fail' needs 'races'")
      case None => Right(ConcurrencyChecks(races = tokens.contains("races"), failOnRace = tokens.contains("fail")))
    }
  }

  def fromEnvironment(values: Map[String, String]): Either[String, ConcurrencyChecks] =
    configuration.lookup(values, environment.Checks).fold(Right(Off))(parse(_))
}

/** Which checks a launch runs besides executing, from `GEMSTONE_CHECKS`. */
case class ConcurrencyChecks(races: Boolean, failOnRace: Boolean) derives CanEqual {

  /** The monitor one task reports to, or none when no check is on. */
  def monitor(handler: Event => Either[Fault, Unit]): Option[RaceMonitor] =
    Option.when(races)(RaceMonitor(handler))

  /** The fault a task that raced fails with, once it has otherwise succeeded. */
  def verdict(monitor: Option[RaceMonitor]): Either[Fault, Unit] =
    monitor.fold(Right(()))(_.verdict(failOnRace))
}
