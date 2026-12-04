package net.kurobako.gemstone.vm

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.vm.LaunchGeometry.*
import scala.collection.mutable

object RaceMonitor {

  /** One side of a race. `instruction` is the ISA's own instruction address within `function`, or within the kernel
    * when no function is named, as [[Fault.Location]] defines it.
    */
  case class Access(thread: Int, function: Option[String], instruction: Long, write: Boolean, atomic: Boolean) {
    def describe: String =
      s"thread $thread ${if (atomic) "atomically " else ""}${if (write) "wrote" else "read"} at " +
        function.fold("")(name => s"function '$name' ") + s"instruction 0x${instruction.toHexString}"
  }

  /** Two accesses to the shared byte `offset` of `group` with no workgroup barrier between them; `first` came first. */
  case class Race(kernel: String, group: Coordinates, offset: Long, first: Access, second: Access) {
    def describe: String =
      s"data race on shared memory offset 0x${offset.toHexString} in kernel '$kernel', workgroup " +
        s"(${group.x}, ${group.y}, ${group.z}): ${first.describe} and ${second.describe} with no barrier between them"
  }

  private val ReportLimit = 64
}

/** Collects the races of one task. Workgroups run on several threads, so every entry point is synchronised. */
@SuppressWarnings(Array("scalafix:DisableSyntax.var"))
class RaceMonitor(handler: Event => Either[Fault, Unit]) {
  import RaceMonitor.*

  private val seen       = mutable.HashSet.empty[(String, Option[String], Long, Option[String], Long)]
  private val kept       = mutable.ArrayBuffer.empty[Race]
  private var total      = 0L
  private var suppressed = false

  def detected: Long = synchronized(total)

  def reports: Vector[Race] = synchronized(kept.toVector)

  /** Counts `race` and prints it to stderr unless this pair of instructions has been printed already. */
  def report(race: Race): Unit = synchronized {
    total += 1L
    val pair = (race.kernel, race.first.function, race.first.instruction, race.second.function, race.second.instruction)
    if (seen.add(pair))
      if (kept.size < ReportLimit) {
        kept += race
        val _ = handler(Event.Print("%s\n", Vec(Event.PrintArgument.Text(race.describe)), Event.PrintStream.Stderr))
      } else if (!suppressed) {
        suppressed = true
        val _ = handler(Event.Print(
          "%s\n",
          Vec(Event.PrintArgument.Text("further data races are not printed")),
          Event.PrintStream.Stderr
        ))
      }
  }

  /** The fault a task fails with when it raced and `failOnRace` asks for one. */
  def verdict(failOnRace: Boolean): Either[Fault, Unit] = synchronized {
    if (failOnRace && total > 0L)
      Left(Fault.Assertion(
        s"$total shared-memory data race${if (total == 1L) "" else "s"} detected; the first: ${kept.headOption.fold("")(_.describe)}"
      ))
    else Right(())
  }
}
