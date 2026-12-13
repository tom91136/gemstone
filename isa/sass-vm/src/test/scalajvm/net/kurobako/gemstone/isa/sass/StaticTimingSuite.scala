package net.kurobako.gemstone.isa.sass

import net.kurobako.gemstone.binary.Widths.ScalarBitWidth
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.nvidia.VMIR
import net.kurobako.gemstone.profile.Pipe
import net.kurobako.gemstone.semantics.Space
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.*

class StaticTimingSuite extends Suite {

  private val name = "sumloop".unsafe[NonEmpty[String]]

  private lazy val program: LoadedProgram = {
    val image = getClass.getResourceAsStream("/net/kurobako/gemstone/isa/sass/controlwords/branches.sm_89.cubin")
    val bytes = Vec.unsafeWrapArray(image.readAllBytes())
    LoadedProgram(
      Cubin.decode(bytes).fold(error => fail(error.raw), identity),
      Map.empty,
      Workgroups.Sequential,
      _ => None
    )
  }

  private lazy val instructions: Vec[DecodedInstruction] =
    program.staticCode(name).fold(error => fail(error.message), _._3)

  private lazy val timing = program.staticTiming(name).fold(error => fail(error.message), identity)

  test("each instruction has its offset") {
    assertEquals(timing.map(_.offset), instructions.map(_.address.raw.toLong))
  }

  test("every instruction has the schedule its control word encodes") {
    val unlowered = instructions.zip(timing).filter((_, row) => row.schedule.isEmpty).map(_._1.mnemonic.raw).distinct
    assertEquals(unlowered, Vec.empty[String])
    instructions.zip(timing).foreach { (instruction, row) =>
      assertEquals(
        row.schedule,
        instruction.scheduling.map(word =>
          Schedule.Encoded(word.stall, word.writeBarrier, word.readBarrier, word.waitMask)
        )
      )
    }
  }

  test("integer arithmetic issues on its pipes") {
    val pipes = instructions.zip(timing).map((instruction, row) => instruction.mnemonic.raw -> row.pipe)
    assert(pipes.contains("IADD3" -> Some(Pipe.Alu)), pipes)
    assert(pipes.contains("IMAD" -> Some(Pipe.Fma)), pipes)
    assert(pipes.contains("ISETP" -> Some(Pipe.Alu)), pipes)
  }

  test("loads and stores name their memory space and arithmetic does not") {
    val spaces = instructions.zip(timing).map((instruction, row) => instruction.mnemonic.raw -> row.space)
    assert(spaces.contains("LDG" -> Some(Space.Global)), spaces)
    assert(spaces.contains("STG" -> Some(Space.Global)), spaces)
    assert(spaces.contains("ULDC" -> Some(Space.Constant)), spaces)
    assert(spaces.contains("IADD3" -> None), spaces)
  }

  test("a pipeless instruction keeps the schedule its encoding carries") {
    val nop = instructions.zip(timing).find(_._1.mnemonic.raw == "NOP").getOrElse(fail("no NOP in the fixture"))
    assert(nop._1.scheduling.nonEmpty, nop)
    assertEquals(
      nop._2.schedule,
      nop._1.scheduling.map(word => Schedule.Encoded(word.stall, word.writeBarrier, word.readBarrier, word.waitMask))
    )
    assertEquals(nop._2.pipe, None)
  }

  test("a parameter load names the constant space while a global load names global") {
    def space(instruction: VMIR.Instruction): Option[Space] = {
      val program = VMIR.ExecutableProgram(Vec(VMIR.PredicatedInstruction(instruction, None)), Vec(0L))
      StaticTiming.of(program, Vec(0L), Vec.empty).head.space
    }
    val destination = VMIR.Register(0)
    val address     = VMIR.Value.Immediate(0L)
    val width       = 32.unsafe[ScalarBitWidth]
    assertEquals(
      space(VMIR.Instruction.Load(destination, address, width, signed = false, VMIR.MemoryAccess.Parameter)),
      Some(Space.Constant)
    )
    assertEquals(
      space(VMIR.Instruction.Load(destination, address, width, signed = false, VMIR.MemoryAccess.Global(false))),
      Some(Space.Global)
    )
  }

  test("a launch's resources hold the kernel's registers and the lanes asked for") {
    val resources =
      program.staticResources(name, 128.unsafe[Int > 0], 0L.unsafe[Long >= 0]).fold(e => fail(e.message), identity)
    assertEquals(resources.workgroupLanes.raw, 128)
    assertEquals(resources.subgroupSize.raw, 32)
    assert(resources.registersPerLane.exists(_.raw > 0), resources)
  }
}
