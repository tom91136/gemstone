package net.kurobako.gemstone.isa.check

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.explorer.*
import net.kurobako.gemstone.flow.Window
import net.kurobako.gemstone.isa.sass.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.ArrayMemory
import net.kurobako.gemstone.vm.KernelTask
import net.kurobako.gemstone.vm.LaunchGeometry
import scala.io.Source

/** What an RTX 4060 Ti returned from a SASS window rewrite, replayed by the VM from the original cubin and the emitter:
  * `rewrite-hardware.tsv` holds, per drawn scalar, the out buffer the card returned from the original collatz kernel of
  * `branches.sm_89.cubin` and from the same kernel with window 0..1 rewritten to keep:1, twenty repeats each.
  */
class RewriteHardwareSuite extends Suite {
  private val kernel = "collatz"
  private val target = "sm_89"

  private def resource(name: String): Vec[Byte] =
    Option(getClass.getResourceAsStream(name)).fold(fail(s"missing resource $name"))(stream =>
      try Vec.unsafeWrapArray(stream.readAllBytes())
      finally stream.close()
    )

  private lazy val rows: Vec[(Long, Vec[Byte], Vec[Byte])] =
    Vec.from(
      Source.fromBytes(
        resource("/net/kurobako/gemstone/isa/check/rewrite/rewrite-hardware.tsv").toArray,
        "UTF-8"
      ).getLines().filter(line => line.nonEmpty && !line.startsWith("#")).map { line =>
        line.split('\t').toSeq match {
          case Seq(x, original, rewritten) =>
            (java.lang.Long.parseLong(x.drop(2), 16), hex(original), hex(rewritten))
          case other => fail(s"malformed row $other")
        }
      }
    )

  private def hex(text: String): Vec[Byte] =
    Vec.from(text.grouped(2).map(Integer.parseInt(_, 16).toByte))

  private def outputs(image: Vec[Byte], x: Long): Vec[Byte] = {
    val memory = ArrayMemory()
    val values = LaunchFixtures.arguments(s"buffer:4,i32:$x")
    val bound  = LaunchRecording.bind(Language.SASS, image, kernel, memory, values).fold(fail(_), identity)
    val loaded = ProgramRun.load(ProgramListing.Image(Language.SASS, image, None)).fold(fail(_), identity)
    try {
      val run = ProgramRun.runWithArguments(
        loaded,
        kernel.unsafe[NonEmpty[String]],
        LaunchGeometry.Dimensions(32, 1, 1),
        LaunchGeometry.Dimensions(1, 1, 1),
        memory,
        bound
      ).fold(fail(_), identity)
      assert(run.failure.isEmpty, run.failure)
      val (region, size) = bound.collectFirst { case KernelTask.Argument.Memory(buffer, _, Some(bytes)) =>
        (buffer, bytes)
      }.getOrElse(fail("the launch has no out buffer"))
      memory.read(region, 0L, size.raw.toInt.unsafe[Int >= 0]).fold(error => fail(error.message.raw), identity)
    } finally loaded.close()
  }

  test("the card's outputs for the collatz rewrite are what the VM computes from both cubins") {
    val image = SASSFixtures.cubin("branches.sm_89.cubin")
    val code  = SASSModel.staticCode(image, kernel).fold(fail(_), _._3)
    val cost  = SASSBlockCost.of(image, kernel, target, AMDGPUBlockCost.Launch.Stated(32, 0L, None))
      .fold(fail(_), identity)
    val rewritten =
      cost.rewritten(Window(0, 0, 1, Set.empty, Set.empty), Vec(code(1))).fold(fail(_), identity)
    val laid = SASSModel.staticCode(rewritten, kernel).fold(fail(_), _._3)
    assertEquals(laid.size, code.size - 1)
    assert(rewritten != image)
    assert(rows.nonEmpty)
    rows.foreach { (x, original, rewrittenCard) =>
      assertEquals(outputs(image, x), original, s"original x=$x")
      assertEquals(outputs(rewritten, x), rewrittenCard, s"rewritten x=$x")
    }
  }
}
