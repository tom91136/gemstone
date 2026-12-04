package net.kurobako.gemstone.vm

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.vm.LaunchGeometry.*
import scala.collection.mutable

object RaceMonitor {

  /** One side of a race. `instruction` is the ISA's own instruction address within `function`, or within the kernel
    * when no function is named, as [[Fault.Location]] defines it.
    */
  case class Access(
      thread: Int,
      function: Option[String],
      instruction: Long,
      write: Boolean,
      atomic: Boolean,
      group: Option[Coordinates] = None
  ) {
    def describe: String =
      group.fold("")(at => s"workgroup (${at.x}, ${at.y}, ${at.z}) ") +
        s"thread $thread ${if (atomic) "atomically " else ""}${if (write) "wrote" else "read"} at " +
        function.fold("")(name => s"function '$name' ") + s"instruction 0x${instruction.toHexString}"
  }

  /** Two accesses to the shared byte `offset` of `group` with no workgroup barrier between them, or to the byte
    * `offset` of global `allocation` from different workgroups with no release and acquire edge between them; `first`
    * came first. `module` names the loaded module the kernel came from, when the task reported one.
    */
  case class Race(
      kernel: String,
      group: Coordinates,
      offset: Long,
      first: Access,
      second: Access,
      allocation: Option[Long] = None,
      module: Option[String] = None
  ) {
    def describe: String = allocation.fold(
      s"data race on shared memory offset 0x${offset.toHexString} in kernel '$kernel'" +
        module.fold("")(name => s" (module '$name')") +
        s", workgroup (${group.x}, ${group.y}, ${group.z}): ${first.describe} and ${second.describe} with no barrier between them"
    )(id =>
      s"data race on global memory allocation $id offset 0x${offset.toHexString} in kernel '$kernel'" +
        module.fold("")(name => s" (module '$name')") +
        s": ${first.describe} and ${second.describe} with no ordering between them"
    )
  }

  private val ReportLimit = 64
}

/** Collects the races of one task. Workgroups run on several threads, so every entry point is synchronised. */
@SuppressWarnings(Array("scalafix:DisableSyntax.var"))
class RaceMonitor(handler: Event => Either[Fault, Unit], module: Option[String] = None) {
  import RaceMonitor.*

  private val seen       = mutable.HashSet.empty[(String, Option[String], Long, Option[String], Long)]
  private val notices    = mutable.HashSet.empty[String]
  private val shadows    = mutable.ArrayBuffer.empty[GlobalRaceShadow]
  private val kept       = mutable.ArrayBuffer.empty[Race]
  private var total      = 0L
  private var suppressed = false

  def detected: Long = synchronized(total)

  private[vm] def register(shadow: GlobalRaceShadow): Unit = synchronized { val _ = shadows += shadow }

  private val shadowBytes = java.util.concurrent.atomic.AtomicLong(0L)

  /** Takes `delta` bytes of global shadow from the `limit` that every launch of this task shares. */
  private[vm] def reserve(delta: Long, limit: Long): Boolean =
    if (shadowBytes.addAndGet(delta) > limit) { shadowBytes.addAndGet(-delta); false }
    else true

  private[vm] def release(delta: Long): Unit = { val _ = shadowBytes.addAndGet(-delta) }

  /** The pages and bytes the global shadows of this task hold, which stay zero while no launch touches global memory.
    */
  def globalPages: Long = synchronized(shadows.map(_.pages).sum)

  def globalBytes: Long = synchronized(shadows.map(_.bytes).sum)

  def reports: Vector[Race] = synchronized(kept.toVector)

  /** Prints `text` to stderr once, however often it is raised. */
  def notice(text: String): Unit = synchronized {
    if (notices.add(text)) {
      val _ = handler(Event.Print("%s\n", Vec(Event.PrintArgument.Text(text)), Event.PrintStream.Stderr))
    }
  }

  /** Counts `race` and prints it to stderr unless this pair of instructions has been printed already. */
  def report(race: Race): Unit = synchronized {
    total += 1L
    val reported = if (race.module.isDefined) race else race.copy(module = module)
    val pair     =
      (
        reported.kernel,
        reported.first.function,
        reported.first.instruction,
        reported.second.function,
        reported.second.instruction
      )
    if (seen.add(pair))
      if (kept.size < ReportLimit) {
        kept += reported
        val _ = handler(Event.Print("%s\n", Vec(Event.PrintArgument.Text(reported.describe)), Event.PrintStream.Stderr))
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
        s"$total data race${if (total == 1L) "" else "s"} detected; the first: ${kept.headOption.fold("")(_.describe)}"
      ))
    else Right(())
  }
}
