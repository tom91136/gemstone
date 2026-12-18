package net.kurobako.gemstone.isa.check

import java.nio.file.Files
import java.nio.file.Path
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.explorer.*
import net.kurobako.gemstone.flow.Window
import net.kurobako.gemstone.isa.sass.*
import net.kurobako.gemstone.isa.sass.asm.*
import scala.annotation.tailrec

/** Writes a kernel with a window replaced, laid out again and its control words regenerated.
  *
  * `usage: RewrittenCubinRunner <code-object> <kernel> <target> <output> <first> <last> [--lanes n] [--shared bytes]`
  * `[--record groups [--arguments arg,arg,...]] <spec>` where `spec` is a `|`-separated list of `keep:<index>` (the
  * window instruction at that index, word and all; SASS only) and instruction text.
  */
object RewrittenCubinRunner {

  private val usage =
    "usage: RewrittenCubinRunner <code-object> <kernel> <target> <output> <first> <last> [--lanes n] [--shared " +
      "bytes] [--record groups [--arguments arg,arg,...]] <spec>"

  private val flags = Set("--lanes", "--shared", "--record", "--arguments")

  private def sass(target: String): Boolean = target.startsWith("sm_")

  private def instruction(text: String): DecodedInstruction =
    DecodedInstruction(
      0.unsafe[Int >= 0],
      Parser.parse(text).fold(error => throw IllegalArgumentException(error), identity),
      None,
      None,
      None
    )

  private def failed[A](result: Either[String, A]): A =
    result.fold(error => throw IllegalArgumentException(error), identity)

  /** What the cost of `replacement` in `window` is against that of the instructions it replaces. */
  private def predicted[I](window: Window, original: Vec[I], replacement: Vec[I])(
      cost: (Window, Vec[I]) => Either[String, AMDGPUBlockCost.Cost]
  ): Either[String, String] = for {
    before <- cost(window, original)
    after  <- cost(window, replacement)
  } yield f"shifts ${after.shift} bytes: ${after.cycles}%.2f from ${before.cycles}%.2f cycles (${after.source.kind})"

  def main(arguments: Array[String]): Unit = {
    if (arguments.length < 7) throw IllegalArgumentException(usage)
    val Array(path, kernel, target, output, first, last) = arguments.take(6)
    @tailrec
    def options(rest: List[String], found: Map[String, String]): (Map[String, String], List[String]) = rest match {
      case flag :: value :: tail if flags(flag) => options(tail, found.updated(flag, value))
      case spec                                 => (found, spec)
    }
    val (parsed, spec) = options(arguments.drop(6).toList, Map.empty)
    val specText       = spec.mkString(" ")
    val image          = Vec.unsafeWrapArray(Files.readAllBytes(Path.of(path)))
    val lanes          = parsed.get("--lanes").fold(32)(_.toInt).unsafe[Int > 0]
    val shared         = parsed.get("--shared").fold(0L)(_.toLong).unsafe[Long >= 0]
    val argumentValues = parsed.get("--arguments").fold(Vec.empty[LaunchArgument])(LaunchArgument.parse(_)
      .fold(error => throw IllegalArgumentException(error), identity))
    val launch = parsed.get("--record") match {
      case None         => AMDGPUBlockCost.Launch.Stated(lanes, shared, None)
      case Some(groups) =>
        AMDGPUBlockCost.Launch.Recorded(
          failed(LaunchRecording.record(
            if (sass(target)) Language.SASS else Language.AMDGPU,
            image,
            kernel,
            lanes,
            groups.toInt.unsafe[Int > 0],
            argumentValues
          )),
          None
        )
    }
    val at                      = first.toInt.unsafe[Int >= 0]
    val (rewritten, prediction) =
      if (sass(target)) {
        val code   = failed(SASSModel.staticCode(image, kernel))._3
        val window = Window(
          code.indexWhere(_.address.raw > at).max(1) - 1,
          at,
          last.toInt.unsafe[Int >= 0],
          Set.empty,
          Set.empty
        )
        val replacement = Vec.from(specText.split('|')).filter(_.nonEmpty).flatMap {
          case kept if kept.startsWith("keep:") => Vec(code(window.first + kept.drop(5).toInt))
          case text                             => Vec(instruction(text))
        }
        val cost       = failed(SASSBlockCost.of(image, kernel, target, launch))
        val rewritten  = failed(cost.rewritten(window, replacement))
        val prediction = predicted(window, code.slice(window.first, window.last + 1), replacement)(cost.cost)
        (rewritten, prediction)
      } else {
        val found  = failed(AMDGPUModel.staticCode(image, kernel))
        val code   = found._3
        val graph  = found._1
        val window = Window(
          graph.blocks.indexWhere(block => block.first <= at && at <= block.last),
          at,
          last.toInt.unsafe[Int >= 0],
          Set.empty,
          Set.empty
        )
        val replacement = Vec.from(specText.split('|')).filter(_.nonEmpty)
        val cost        = failed(AMDGPUBlockCost.of(image, kernel, target, launch))
        val rewritten   = failed(cost.rewritten(window, replacement))
        val prediction  = predicted(window, code.slice(window.first, window.last + 1), replacement)(cost.cost)
        (rewritten, prediction)
      }
    Files.write(Path.of(output), rewritten.toArray)
    println(
      s"[emit] $kernel $first..$last ${prediction.fold(reason => s"not costed: $reason", identity)} -> $output"
    )
  }
}
