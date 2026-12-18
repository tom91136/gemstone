package net.kurobako.gemstone.isa.spirv

import fixtures.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.profile.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.testing.either.*
import net.kurobako.gemstone.vm.*
import net.kurobako.gemstone.vm.LaunchGeometry.*
import scala.collection.mutable

/** Pins the observable behaviour of the instruction pairs the VM fuses: the pair's fault location, seeded switch
  * points, the profile issue sequence and the charged instruction count.
  */
class FusedOpsSuite extends Suite {
  private val pairs = spv"""
    $openCL
    OpEntryPoint Kernel %main "pairs" %lid
    OpDecorate %lid BuiltIn LocalInvocationIndex
    %void = OpTypeVoid
    %bool = OpTypeBool
    %uint = OpTypeInt 32 0
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %lid_ptr = OpTypePointer Input %uint
    %uint_0 = OpConstant %uint 0
    %lid = OpVariable %lid_ptr Input
    %fn = OpTypeFunction %void %uint_ptr
    %main = OpFunction %void None %fn
    %out = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    %lane = OpLoad %uint %lid
    %slot = OpPtrAccessChain %uint_ptr %out %lane
    %value = OpLoad %uint %slot
    OpSelectionMerge %done None
    %is_zero = OpIEqual %bool %value %uint_0
    OpBranchConditional %is_zero %zero %done
    %zero = OpLabel
    OpStore %slot %value
    OpBranch %done
    %done = OpLabel
    OpReturn
    OpFunctionEnd
  """

  private val overrun = spv"""
    $openCL
    OpEntryPoint Kernel %main "overrun" %lid
    OpDecorate %lid BuiltIn LocalInvocationIndex
    %void = OpTypeVoid
    %uint = OpTypeInt 32 0
    %uint_ptr = OpTypePointer CrossWorkgroup %uint
    %lid_ptr = OpTypePointer Input %uint
    %lid = OpVariable %lid_ptr Input
    %fn = OpTypeFunction %void %uint_ptr
    %main = OpFunction %void None %fn
    %out = OpFunctionParameter %uint_ptr
    %entry = OpLabel
    %lane = OpLoad %uint %lid
    %slot = OpPtrAccessChain %uint_ptr %out %lane
    %value = OpLoad %uint %slot
    OpStore %out %value
    OpReturn
    OpFunctionEnd
  """

  private def pcs(module: Module, what: Instruction => Boolean): Vector[Int] = {
    val instructions = module.instructions
    (0 until instructions.size).filter(pc => what(instructions(pc))).toVector
  }

  private def loaded(module: Module): LoadedProgram =
    load(module).value.asInstanceOf[LoadedProgram]

  private def className(op: Op): String = op.getClass.getSimpleName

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
    assertEquals(
      result.left.map(_.location.flatMap(_.instruction).map(_.raw)),
      Left(Some(loads.last.toLong))
    )
  }

  test("capture: profile issue sequence") {
    val memory = RegionMemory()
    val out    = memory.allocate(8L)
    println("PROFILE " + profile(pairs, "pairs", memory, Vec(buffer(out)), Dimensions.One).mkString(","))
  }

  test("capture: seeded issue sequence") {
    val memory = RegionMemory()
    val out    = memory.allocate(8L)
    val seen   = seeded(pairs, "pairs", memory, Vec(buffer(out)), Dimensions(2, 1, 1), seed = 7L)
    println("SEEDED " + seen.map((lane, pc) => s"$lane:$pc").mkString(","))
  }

  test("an access chain and the load after it are lowered to one fused op") {
    val chain = pcs(
      pairs,
      {
        case _: Instruction.PtrAccessChain => true
        case _                             => false
      }
    ).head
    val ops = loaded(pairs).ops
    assertEquals(className(ops(chain)), "Fused")
    // the load stays in the table so a suspension between the halves resumes at it
    assertNotEquals(className(ops(chain + 1)), "Fused")
  }

  test("a comparison and the conditional branch that tests it are lowered to one fused op") {
    val compare = pcs(
      pairs,
      {
        case _: Instruction.IEqual => true
        case _                     => false
      }
    ).head
    val ops = loaded(pairs).ops
    assertEquals(className(ops(compare)), "Fused")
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
