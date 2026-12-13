package net.kurobako.gemstone.isa.amdgpu

import cats.syntax.all.*
import com.monovore.decline.Opts
import net.kurobako.gemstone.benchmarks.*
import net.kurobako.gemstone.benchmarks.BenchmarkArguments.*
import net.kurobako.gemstone.binary.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.collection.Vec.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.amdgpu.asm.Assembler
import net.kurobako.gemstone.isa.amdgpu.asm.Parser
import net.kurobako.gemstone.vm.*
import net.kurobako.gemstone.vm.LaunchGeometry.*

/** ALU-only companion to [[AMDGPUVectorCopyBenchmark]], isolating instruction and lane dispatch from guest memory.
  */
object AMDGPUALUBenchmark {
  private enum Mode derives CanEqual {
    case Move, Binary
  }

  private enum Wave derives CanEqual {
    case Wave64, Wave32
  }

  val benchmark: Case = (
    iterations(50),
    nonNegative("instructions", "ALU instructions per dispatch", 512),
    choice("mode", "move"    -> Mode.Move, "binary" -> Mode.Binary),
    choice("wave-size", "64" -> Wave.Wave64, "32"   -> Wave.Wave32),
    Opts.option[String]("instruction", "wave32 assembly to repeat instead of the mode's").orNone,
    Opts.option[String]("prologue", "wave32 assembly to run once before the repeated instruction").orNone
  ).mapN((iterations, instructions, mode, wave, instruction, prologue) =>
    launch => run(iterations, instructions, mode, wave, instruction, prologue, launch)
  )

  private def run(
      iterations: Int > 0,
      instructions: Int >= 0,
      mode: Mode,
      wave: Wave,
      instruction: Option[String],
      prologue: Option[String],
      launch: LaunchControl
  ): BenchmarkSample = {
    val (target, properties, code) = wave match {
      case Wave.Wave64 =>
        if (instruction.nonEmpty || prologue.nonEmpty)
          throw IllegalArgumentException("--instruction and --prologue need --wave-size 32")
        val word = mode match {
          case Mode.Move => 0x7e0002ebL
          // gfx9 VOP2 v_add_f32 v0, v1, v2
          case Mode.Binary => 0x02000501L
        }
        val words = Vec.fill(instructions)(word) :+ 0xbf810000L
        (Target("gfx900"), 0x08, words.flatMap(word => LittleEndian.toVec(word, 4)))
      case Wave.Wave32 =>
        val assembly = instruction.getOrElse(mode match {
          case Mode.Move   => "v_mov_b32 v0, v1"
          case Mode.Binary => "v_add_f32 v0, v1, v2"
        })
        val text    = (prologue.toSeq ++ Seq.fill(instructions)(assembly) :+ "s_endpgm").mkString("\n")
        val program = Parser.parse(text).fold(error => throw IllegalArgumentException(error.toString), identity)
        val encoded = Assembler.encode(program, TargetMode(Target("gfx1030"), 32))
          .fold(error => throw IllegalArgumentException(error.toString), identity)
        (Target("gfx1030"), 0x400 | 0x08, encoded)
    }
    val kernel   = CodeObjectKernel("alu", target, 0, 0, 0, 0, properties, code, code.nonNegativeSize)
    val prepared = VMCompiler().compile(kernel).fold(failure => throw RuntimeException(failure.message), identity)
    val dispatch = KernelTask.validated("alu", Dimensions(64, 1, 1), Dimensions.One, Vec.empty)
      .fold(message => throw IllegalArgumentException(message), identity)
    val memory = BenchmarkMemory()
    SequentialDispatch.repeat(iterations, prepared, dispatch, memory, launch)
  }
}
