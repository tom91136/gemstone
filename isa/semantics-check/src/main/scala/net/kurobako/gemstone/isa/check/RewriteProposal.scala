package net.kurobako.gemstone.isa.check

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.collection.Vec.*
import scala.util.Random

/** A proposal distribution over one-move candidates, fitted on the trials of earlier searches: each move and the
  * opcode it acts on is weighed by how often such candidates were proved with a gain, smoothed towards the rate of the
  * move and that towards the rate of all moves, so a feature never seen keeps the weight of its move.
  */
final case class RewriteProposal(counts: Map[(String, String), RewriteProposal.Count]) {
  import RewriteProposal.*

  private def rate(proved: Int, tried: Int, prior: Double): Double = (proved + Strength * prior) / (tried + Strength)

  private val total = counts.values.foldLeft(Count(0, 0))(_ + _)
  private val base  = (total.proved + 1.0) / (total.tried + 2.0)
  private val moves = counts.toVec.groupMapReduce(_._1._1)(_._2)(_ + _).map((move, count) =>
    move -> rate(count.proved, count.tried, base)
  )

  def weight(move: String, opcode: String): Double = {
    val prior = moves.getOrElse(move, base)
    counts.get((move, opcode)).fold(prior)(count => rate(count.proved, count.tried, prior))
  }

  private def weighed[A](feature: A => (String, String))(item: A): Double = {
    val (move, opcode) = feature(item)
    weight(move, opcode)
  }

  /** `items` from the highest weight down, keeping their order among equal weights. */
  def ranked[A](items: Vec[A])(feature: A => (String, String)): Vec[A] =
    if (counts.isEmpty) items else items.sortBy(item => -weighed(feature)(item))

  /** One of `items`, drawn in proportion to its weight; an empty proposal draws as `Random.nextInt` does. */
  def draw[A](items: Vec[A], random: Random)(feature: A => (String, String)): A =
    if (counts.isEmpty) items(random.nextInt(items.size))
    else {
      val weights = items.map(weighed(feature))
      val point   = random.nextDouble() * weights.sum
      val at      = weights.scanLeft(0.0)(_ + _).drop(1).indexWhere(_ > point)
      items(if (at < 0) items.size - 1 else at)
    }

  def write: Vec[String] =
    counts.toVec.sortBy(_._1).map { case ((move, opcode), count) =>
      s"$move\t$opcode\t${count.tried}\t${count.proved}"
    }
}

object RewriteProposal {

  final case class Count(tried: Int, proved: Int) {
    def +(other: Count): Count = Count(tried + other.tried, proved + other.proved)
  }

  /** One candidate a search evaluated, as its trace gives it: where, which move on which opcode, and its outcome. */
  final case class Example(
      kernel: String,
      window: String,
      index: Int,
      move: String,
      opcode: String,
      proved: Boolean,
      gain: Double,
      millis: Double
  )

  private val Strength = 2.0

  val uniform: RewriteProposal = RewriteProposal(Map.empty)

  def fit(examples: Vec[Example]): RewriteProposal =
    RewriteProposal(
      examples.groupMapReduce(example => (example.move, example.opcode))(example =>
        Count(1, if (example.proved) 1 else 0)
      )(_ + _)
    )

  def read(lines: Iterator[String]): Either[String, RewriteProposal] =
    lines.filter(_.nonEmpty).foldLeft[Either[String, Map[(String, String), Count]]](Right(Map.empty)) { (found, line) =>
      found.flatMap(counts =>
        line.split('\t') match {
          case Array(move, opcode, tried, proved) =>
            (tried.toIntOption, proved.toIntOption) match {
              case (Some(tried), Some(proved)) => Right(counts.updated((move, opcode), Count(tried, proved)))
              case _                           => Left(s"not a count: $line")
            }
          case _ => Left(s"not a proposal row: $line")
        }
      )
    }.map(RewriteProposal(_))

  private def mnemonic(text: String): String =
    text.trim.split("\\s+").dropWhile(_.startsWith("@")).headOption.fold("-")(_.takeWhile(_ != '.'))

  /** The opcode a one-move `candidate` of `current` acts on: the instruction it inserts, or else the one it changes. */
  def opcode(move: String, current: Vec[String], candidate: Vec[String]): String = {
    val at = current.iterator.zip(candidate.iterator).takeWhile(_ == _).size
    (if (move == "Insert") candidate.lift(at) else current.lift(at)).fold("-")(mnemonic)
  }

  /** The examples of the `[trial]` lines of a trace, in the order the search evaluated them. */
  def examples(lines: Iterator[String]): Vec[Example] =
    lines.filter(_.startsWith("[trial] ")).map { line =>
      val words  = line.split(' ')
      val fields = words.drop(3).takeWhile(!_.startsWith("candidate=")).map(_.split("=", 2)).collect {
        case Array(key, value) => key -> value
      }.toMap
      Example(
        words(1),
        words(2),
        fields("index").toInt,
        fields("move"),
        fields("opcode"),
        fields("proved") != "-",
        fields("proved").toDoubleOption.getOrElse(0.0),
        fields("ms").toDouble
      )
    }.toVec

  /** The trials of one window in the order `proposal` would have evaluated them. */
  def replay(trials: Vec[Example], proposal: RewriteProposal): Vec[Example] =
    proposal.ranked(trials)(example => (example.move, example.opcode))
}
