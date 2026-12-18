package net.kurobako.gemstone.isa.spirv

import FusedPrograms.*
import fixtures.*
import net.kurobako.gemstone.binary.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.profile.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*
import net.kurobako.gemstone.vm.*
import net.kurobako.gemstone.vm.LaunchGeometry.*
import scala.collection.mutable

/** Pins the observable behaviour of the instruction pairs the VM fuses: the pair's fault location, seeded switch
  * points, the profile issue sequence, the charged instruction count and a suspended load's resumption.
  */
class FusedOpsSuite extends Suite {
  test("a fault in the load half reports the load's instruction") {
    val memory = RegionMemory()
    val out    = memory.allocate(8L)
    val loads  = pcs(
      overrun,
      {
        case _: Instruction.Load => true
        case _                   => false
      }
    )
    val result = execute(loaded(overrun), task("overrun", Vec(buffer(out)), local = Dimensions(4, 1, 1)), memory)
    val expected: Either[Option[Long], Unit] = Left(Some(loads.last.toLong))
    assertEquals(result.left.map(_.location.flatMap(_.instruction).map(_.raw)), expected)
  }

  test("the profile issue sequence is unchanged") {
    val memory = RegionMemory()
    val out    = memory.allocate(8L)
    val issues = profile(pairs, "pairs", memory, Vec(buffer(out)), Dimensions.One)
    // one issue per instruction, in program order, with no repeats or gaps
    assertEquals(issues, issues.indices.toVector)
    assert(issues.size > 10, issues)
  }

  test("the instruction budget counts the same instructions") {
    val memory = RegionMemory()
    val out    = memory.allocate(8L)
    val count  = profile(pairs, "pairs", memory, Vec(buffer(out)), Dimensions.One).size.toLong
    def run(instructions: Long): Either[Fault, Unit] = execute(
      loaded(pairs),
      task("pairs", Vec(buffer(out)), local = Dimensions.One),
      memory,
      TaskControl(TaskControl.Limits(maxInstructions = instructions.refine[Long > 0].value))
    )
    assertEquals(run(count), Right(()))
    val last = TaskControl.Limits(maxInstructions = (count - 1).refine[Long > 0].value).maxInstructions
    val exhausted: Either[Fault, Unit] = Left(Fault.BudgetExceeded(last))
    assertEquals(run(count - 1), exhausted)
  }

  test("a seeded schedule makes the spinner give way at its loads") {
    val memory = RegionMemory()
    val issues = seeded(spin, "spin", memory, Vec.empty, Dimensions(2, 1, 1), seed = 7L)
    val first  = issues.indexWhere(_._1 == 0)
    assert(first >= 0, issues)
    // a fused pair that skipped the load's switch point would spin for a whole slice (65536 instructions) first
    assert(first < 4096, s"lane 0 first issued after $first issues")
  }

  test("a load suspended by the host resumes at its own pc") {
    val backing = RegionMemory()
    val out     = backing.allocate(8L)
    writeWords(backing, out, 0, 5L, 7L)
    class Deferring extends ForwardingMemory(backing) {
      private val pending                                = mutable.Set.empty[Long]
      private val ready                                  = mutable.Set.empty[Long]
      override def defersHostReads: Boolean              = true
      override def flushHostReads(): Either[Fault, Unit] = {
        val _ = ready.addAll(pending)
        pending.clear()
        Right(())
      }
      override def read(region: AllocationId, offset: Long >= 0, size: Int >= 0): Either[Fault, Vec[Byte]] =
        awaitRead(readDeferred(region, offset, size, _))
      override def readDeferred(
          region: AllocationId,
          offset: Long >= 0,
          size: Int >= 0,
          since: Long
      ): AddressSpace.ReadResult[Vec[Byte]] =
        if (offset.raw == 0L || ready.contains(offset)) backing.read(region, offset, size)
        else {
          val _ = pending.add(offset)
          Left(AddressSpace.Pending)
        }
      override def readValueDeferred(
          region: AllocationId,
          offset: Long >= 0,
          size: Int in 1 ~ 8,
          since: Long
      ): AddressSpace.ReadResult[Long] =
        readDeferred(region, offset, size.widen[Int >= 0], since).map(bytes =>
          LittleEndian.decode(bytes, 0, size.widen[Int in 0 ~ 8])
        )
    }
    assertEquals(
      execute(loaded(pairs), task("pairs", Vec(buffer(out)), local = Dimensions(2, 1, 1)), Deferring()),
      Right(())
    )
    // the loop decrements each word to zero once its deferred read has been served
    assertEquals(words(backing, out, offset = 0, count = 2), Vec(0L, 0L))
  }

  private def profile(
      module: Module,
      entry: NonEmpty[String],
      memory: RegionMemory,
      arguments: Vec[KernelTask.Argument],
      local: Dimensions
  ): Vector[Int] = {
    val recorder = ProfileRecorder()
    assertEquals(
      execute(loaded(module), task(entry, arguments, local = local), memory, TaskControl(observer = Some(recorder))),
      Right(())
    )
    val stream  = recorder.stream
    val facts   = mutable.ArrayBuffer.empty[Int]
    val visitor = new ProfileStream.Visitor {
      override def issue(issue: ProfileStream.Issue): Unit = facts += issue.instruction.raw
    }
    stream.foreach(visitor)
    facts.toVector
  }

  private class Recording extends LaunchObserver {
    val issues: mutable.ArrayBuffer[(Int, Long)] = mutable.ArrayBuffer.empty

    override def instruction(at: Fault.Location, state: ArchitecturalState): Either[Fault, Unit] = {
      state match {
        case _: InvocationView =>
          issues += at.lane.map(_.raw).getOrElse(-1) -> at.instruction.map(_.raw).getOrElse(-1L)
        case other => fail(s"unexpected state $other")
      }
      Right(())
    }
  }

  private def seeded(
      module: Module,
      entry: NonEmpty[String],
      memory: RegionMemory,
      arguments: Vec[KernelTask.Argument],
      local: Dimensions,
      seed: Long
  ): Vector[(Int, Long)] = {
    val recorder = Recording()
    assertEquals(
      execute(
        loaded(module),
        task(entry, arguments, local = local),
        memory,
        TaskControl(observer = Some(recorder)),
        schedule = ConcurrencySchedule.Random(seed)
      ),
      Right(())
    )
    recorder.issues.toVector
  }
}
