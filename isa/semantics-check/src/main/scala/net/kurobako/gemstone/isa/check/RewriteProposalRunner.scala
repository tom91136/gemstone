package net.kurobako.gemstone.isa.check

import java.nio.file.Files
import java.nio.file.Path
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.collection.Vec.*
import scala.jdk.CollectionConverters.*

/** Fits a [[RewriteProposal]] on the traces `RewriteSearchRunner --trace` writes, or evaluates one trace at a time
  * against a proposal fitted on all the others: the proved rewrites and search time after each window has evaluated a
  * share of its candidates, in the order the search took and in the order the proposal ranks.
  */
object RewriteProposalRunner {

  private val usage = "usage: RewriteProposalRunner train <counts.tsv> <trace>... | evaluate <trace>..."

  private val Shares = Vec(0.1, 0.25, 0.5, 1.0)

  private def read(path: String): Vec[RewriteProposal.Example] =
    RewriteProposal.examples(Files.readAllLines(Path.of(path)).iterator.asScala)

  private def estimated(path: String): String = {
    val sources = Files.readAllLines(Path.of(path)).asScala.filter(_.startsWith("[trial] ")).flatMap(line =>
      line.split(' ').find(_.startsWith("source=")).map(_.stripPrefix("source=")).filter(_ != "-")
    )
    s"${sources.count(_ == "estimate")} of ${sources.size} costed trials estimate"
  }

  /** Proved rewrites and milliseconds once each window has evaluated `share` of its trials in `order`. */
  private def reached(windows: Vec[Vec[RewriteProposal.Example]], share: Double)(
      order: Vec[RewriteProposal.Example] => Vec[RewriteProposal.Example]
  ): (Int, Double) =
    windows.map { trials =>
      val taken = order(trials).take(math.ceil(trials.size * share).toInt)
      (taken.count(_.proved), taken.map(_.millis).sum)
    }.foldLeft((0, 0.0))((total, one) => (total._1 + one._1, total._2 + one._2))

  def main(arguments: Array[String]): Unit = arguments.toList match {
    case "train" :: out :: traces if traces.nonEmpty =>
      val examples = traces.toVec.flatMap(read)
      Files.write(Path.of(out), RewriteProposal.fit(examples).write.asJava)
      traces.foreach(trace => println(s"[train] $trace ${estimated(trace)}"))
      println(s"[train] ${examples.size} trials, ${examples.count(_.proved)} proved, written to $out")
    case "evaluate" :: traces if traces.size > 1 =>
      val all = traces.toVec.map(trace => trace -> read(trace))
      all.foreach { (trace, held) =>
        val proposal = RewriteProposal.fit(all.filter(_._1 != trace).flatMap(_._2))
        val windows  = held.groupBy(example => (example.kernel, example.window)).values.toVec.map(_.sortBy(_.index))
        val firsts   = windows.filter(_.exists(_.proved))
        def first(order: Vec[RewriteProposal.Example]): Int = order.indexWhere(_.proved) + 1
        println(
          s"[evaluate] $trace windows=${windows.size} trials=${held.size} proved=${held.count(_.proved)} " +
            s"windows-proved=${firsts.size} first-searched=${firsts.map(first).sum} " +
            s"first-proposed=${firsts.map(trials => first(RewriteProposal.replay(trials, proposal))).sum} " +
            f"first-random=${firsts.map(t => (t.size + 1.0) / (t.count(_.proved) + 1.0)).sum}%.1f ${estimated(trace)}"
        )
        Shares.foreach { share =>
          val (searched, searchedMillis) = reached(windows, share)(identity)
          val (proposed, proposedMillis) = reached(windows, share)(RewriteProposal.replay(_, proposal))
          println(
            f"[evaluate] $trace share=$share%.2f searched-proved=$searched searched-ms=$searchedMillis%.0f " +
              f"proposed-proved=$proposed proposed-ms=$proposedMillis%.0f"
          )
        }
      }
    case _ => throw IllegalArgumentException(usage)
  }
}
