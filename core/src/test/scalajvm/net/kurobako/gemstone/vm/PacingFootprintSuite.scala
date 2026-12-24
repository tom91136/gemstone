package net.kurobako.gemstone.vm

import com.sun.management.ThreadMXBean
import java.lang.management.ManagementFactory
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.testing.*

class PacingFootprintSuite extends Suite {
  private class Resident(multiplier: Int) extends RecordingWorkgroups {
    override def concurrency: Int > 0 = 8
    override def residency: Int > 0   = (8 * multiplier).unsafe[Int > 0]
  }

  private val geometry = LaunchGeometry.forLaunch(
    LaunchGeometry.Dimensions(1, 1, 1),
    LaunchGeometry.Dimensions(4096, 1, 1),
    None
  ).fold(message => fail(message), identity)

  private def allocated(workgroups: Workgroups): Long = {
    val bean = ManagementFactory.getThreadMXBean match {
      case bean: ThreadMXBean => bean
      case other              => fail(s"no allocation counters on $other")
    }
    def launch(): Unit =
      assertEquals(Dispatch.forEachGroup(geometry, workgroups)((_, _, _) => Right(())), Right(()))
    (0 until 50).foreach(_ => launch())
    val before = bean.getCurrentThreadAllocatedBytes
    (0 until 10).foreach(_ => launch())
    (bean.getCurrentThreadAllocatedBytes - before) / 10
  }

  test("a launch that never engages pacing allocates nothing for the residency beyond its workers") {
    val narrow = allocated(Resident(1))
    val wide   = allocated(Resident(336))
    assert(wide - narrow < 64 * 1024, s"$wide bytes for a launch at residency 2688, $narrow at residency 8")
  }
}
