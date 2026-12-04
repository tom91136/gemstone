package net.kurobako.gemstone.vm

import net.kurobako.gemstone.*
import net.kurobako.gemstone.string.*
import net.kurobako.gemstone.vm.LaunchGeometry.*
import scala.collection.mutable
import scala.util.Random as ScalaRandom

// shuffle works in place with count = -1 for the whole array, while the AMDGPU and SPIR-V loops shuffle tabulated index arrays with an explicit count
@SuppressWarnings(Array("bonsai:duplicate-code"))
object ConcurrencySchedule {

  case object Fixed extends ConcurrencySchedule {
    override def choose(candidates: Int): Int = 0
  }

  class Random(val seed: Long) extends ConcurrencySchedule {
    private val rng = ScalaRandom(mixSeed(seed, Coordinates.origin))

    override def choose(candidates: Int): Int =
      if (candidates <= 1) 0 else rng.nextInt(candidates)

    override def seeded: Boolean = true

    override def forWorkgroup(group: Coordinates): ConcurrencySchedule =
      Random(mixSeed(seed, group))

    override def forLaunch: ConcurrencySchedule =
      Random(mixSeed(seed ^ 0x6a09e667f3bcc909L, Coordinates.origin))
  }

  /** Probabilistic concurrency testing (Burckhardt et al., 2010): the runnable thread of highest priority always runs,
    * and `depth - 1` distinct change points each demote the thread that took that step below every other, including
    * every thread demoted earlier. The launch length is unknown, so the change points fall log-uniformly over the first
    * 2^24 steps and not uniformly over a fixed length.
    */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  class Pct(val seed: Long, val depth: Int) extends ConcurrencySchedule {
    private val rng               = ScalaRandom(mixSeed(seed, Coordinates.origin))
    val changePoints: Array[Long] = {
      val points = mutable.TreeSet.empty[Long]
      while (points.size < depth - 1) points += math.floor(math.pow(2.0, rng.nextDouble() * PctSpan)).toLong
      points.toArray
    }
    private val priorities = mutable.HashMap.empty[Int, Long]
    private var steps      = 0L
    private var demotions  = 0L
    private var last       = -1
    private var streak     = 0

    private def priority(id: Int): Long = priorities.getOrElseUpdate(id, depth + (rng.nextLong() >>> 2))

    override def choose(candidates: Int): Int =
      if (candidates <= 1) 0 else rng.nextInt(candidates)

    override def pick(ids: Array[Int], count: Int): Int = {
      var best     = 0
      var bestRank = priority(ids(0))
      var i        = 1
      while (i < count) {
        val rank = priority(ids(i))
        if (rank > bestRank) { best = i; bestRank = rank }
        i += 1
      }
      val chosen = ids(best)
      steps += 1
      val hit = java.util.Arrays.binarySearch(changePoints, steps)
      if (hit >= 0) demote(chosen)
      if (chosen == last) streak += 1
      else { last = chosen; streak = 1 }
      if (streak == PctPatience) { yielded(chosen); streak = 0 }
      best
    }

    private def demote(id: Int): Unit = {
      demotions += 1
      priorities(id) = -demotions
    }

    override def yielded(id: Int): Unit = demote(id)

    override def seeded: Boolean = true

    override def forWorkgroup(group: Coordinates): ConcurrencySchedule =
      Pct(mixSeed(seed, group), depth)

    override def forLaunch: ConcurrencySchedule =
      Pct(mixSeed(seed ^ 0x6a09e667f3bcc909L, Coordinates.origin), depth)
  }

  private inline val PctSpan = 24.0

  private inline val MaxPctDepth = 4096

  /** A thread that takes this many steps in a row yields, so a spin on another thread's write ends. */
  private inline val PctPatience = 1 << 12

  def mixSeed(base: Long, group: Coordinates): Long = {
    val z0 = (base + 0x9e3779b97f4a7c15L) ^
      (group.x.raw.toLong * 0x9e3779b97f4a7c15L + group.y.raw.toLong * 0xbf58476d1ce4e5b9L +
        group.z.raw.toLong * 0x94d049bb133111ebL)
    val z1 = (z0 ^ (z0 >>> 30)) * 0xbf58476d1ce4e5b9L
    val z2 = (z1 ^ (z1 >>> 27)) * 0x94d049bb133111ebL
    z2 ^ (z2 >>> 31)
  }

  /** Shuffles the first `count` entries of `order` in place with `schedule`'s Fisher-Yates choices. */
  @SuppressWarnings(Array("scalafix:DisableSyntax.var"))
  def shuffle(schedule: ConcurrencySchedule, order: Array[Int], count: Int = -1): Unit = {
    var i = if (count < 0) order.length - 1 else count - 1
    while (i > 0) {
      val j   = schedule.choose(i + 1)
      val tmp = order(i)
      order(i) = order(j)
      order(j) = tmp
      i -= 1
    }
  }

  def parse(value: String): Either[String, ConcurrencySchedule] = {
    val trimmed = value.trim
    if (trimmed.isEmpty || trimmed.equalsIgnoreCase("fixed")) Right(Fixed)
    else if (trimmed.toLowerCaseRoot.startsWith("random:")) {
      val seedStr = trimmed.substring("random:".length).trim
      seedStr.toLongOption match {
        case Some(seed) => Right(Random(seed))
        case None       => Left(s"invalid random seed in schedule '$value': expected a 64-bit integer")
      }
    } else if (trimmed.toLowerCaseRoot.startsWith("pct:")) {
      trimmed.substring("pct:".length).split(':') match {
        case Array(seedStr, depthStr) =>
          (seedStr.trim.toLongOption, depthStr.trim.toIntOption) match {
            case (Some(seed), Some(depth)) if depth >= 1 && depth <= MaxPctDepth => Right(Pct(seed, depth))
            case _                                                               =>
              Left(s"invalid PCT schedule '$value': expected a 64-bit seed and a depth from 1 to $MaxPctDepth")
          }
        case _ => Left(s"invalid PCT schedule '$value': expected 'pct:<seed>:<depth>'")
      }
    } else {
      Left(s"unknown concurrency schedule '$value': expected 'fixed', 'random:<seed>' or 'pct:<seed>:<depth>'")
    }
  }

  def fromEnvironment(values: Map[String, String]): Either[String, ConcurrencySchedule] =
    configuration.lookup(values, environment.Schedule) match {
      case Some(value) => parse(value)
      case None        => Right(Fixed)
    }
}

sealed trait ConcurrencySchedule derives CanEqual {
  def choose(candidates: Int): Int

  /** The index among the first `count` runnable threads in `ids` that takes the next step. */
  def pick(ids: Array[Int], count: Int): Int = choose(count)

  /** Notes that thread `id` gave up its turn, so a thread that spins on another is not picked again ahead of it. */
  def yielded(id: Int): Unit = ()

  /** Whether this schedule fixes the order across workgroups, and so runs a launch on one host thread. */
  def seeded: Boolean = false

  def forWorkgroup(group: Coordinates): ConcurrencySchedule = this

  /** A fresh schedule for one launch's workgroup order, so reusing a schedule replays the same launch. */
  def forLaunch: ConcurrencySchedule = this
}
