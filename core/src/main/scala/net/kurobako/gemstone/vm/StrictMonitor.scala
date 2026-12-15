package net.kurobako.gemstone.vm

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.vm.LaunchGeometry.*
import scala.collection.mutable

object StrictMonitor {

  /** The undefined behaviour a strict-mode check found. */
  enum Kind(val label: String) derives CanEqual {
    case Uninitialised         extends Kind("read of uninitialised memory")
    case UninitialisedRegister extends Kind("read of an uninitialised register")
    case InactiveLane          extends Kind("read of an inactive lane")
    case MaskMismatch          extends Kind("warp mask does not match the arriving lanes")
    case BarrierDivergence     extends Kind("barrier not executed by every invocation")
    case Misaligned            extends Kind("misaligned memory access")
    case Undefined             extends Kind("undefined behaviour")
  }

  /** One finding. `instruction` is the ISA's own instruction address within `function`, or within the kernel when no
    * function is named, as [[Fault.Location]] defines it.
    */
  case class Finding(
      kind: Kind,
      kernel: String,
      group: Coordinates,
      thread: Int,
      function: Option[String],
      instruction: Long,
      detail: String
  ) {
    def describe: String =
      s"strict: ${kind.label} in kernel '$kernel', workgroup (${group.x}, ${group.y}, ${group.z}): thread $thread at " +
        function.fold("")(name => s"function '$name' ") + s"instruction 0x${instruction.toHexString}: $detail"
  }

  private val ReportLimit = 64
}

/** Collects the strict-mode findings of one task with the printing and cap rules of [[RaceMonitor]]. Workgroups run on
  * several threads, so every entry point is synchronised.
  */
@SuppressWarnings(Array("scalafix:DisableSyntax.var"))
class StrictMonitor(handler: Event => Either[Fault, Unit]) derives CanEqual {
  import StrictMonitor.*

  private val seen       = mutable.HashSet.empty[(Kind, String, Option[String], Long)]
  private val kept       = mutable.ArrayBuffer.empty[Finding]
  private var total      = 0L
  private var suppressed = false

  def detected: Long = synchronized(total)

  def reports: Vector[Finding] = synchronized(kept.toVector)

  /** Counts `finding` and prints it to stderr unless this kind has been printed for this instruction already. */
  def report(finding: Finding): Unit = synchronized {
    total += 1L
    if (seen.add((finding.kind, finding.kernel, finding.function, finding.instruction)))
      if (kept.size < ReportLimit) {
        kept += finding
        val _ = handler(Event.Print("%s\n", Vec(Event.PrintArgument.Text(finding.describe)), Event.PrintStream.Stderr))
      } else if (!suppressed) {
        suppressed = true
        val _ = handler(Event.Print(
          "%s\n",
          Vec(Event.PrintArgument.Text("further strict-mode findings are not printed")),
          Event.PrintStream.Stderr
        ))
      }
  }

  /** The fault a task fails with when it broke a strict check and `fail` asks for one. */
  def verdict(fail: Boolean): Either[Fault, Unit] = synchronized {
    if (fail && total > 0L)
      Left(Fault.Assertion(
        s"$total strict-mode finding${if (total == 1L) "" else "s"}; the first: ${kept.headOption.fold("")(_.describe)}"
      ))
    else Right(())
  }
}
