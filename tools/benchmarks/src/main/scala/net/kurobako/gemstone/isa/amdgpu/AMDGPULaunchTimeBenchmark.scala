package net.kurobako.gemstone.isa.amdgpu

import cats.syntax.all.*
import net.kurobako.gemstone.benchmarks.*
import net.kurobako.gemstone.benchmarks.BenchmarkArguments.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.collection.Vec.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.amdgpu.asm.Assembler
import net.kurobako.gemstone.isa.amdgpu.asm.Parser
import net.kurobako.gemstone.vm.*
import net.kurobako.gemstone.vm.LaunchGeometry.*

object AMDGPULaunchTimeBenchmark {
  private enum Kernel derives CanEqual {
    case Empty, Barrier
  }

  private case class Options(
      kernel: Kernel,
      iterations: Int > 0,
      groups: Int > 0,
      lanes: Int > 0,
      workers: Int > 0,
      multiprocessors: Int > 0
  )

  val benchmark: Case = (
    choice("kernel", "empty" -> Kernel.Empty, "barrier" -> Kernel.Barrier),
    iterations(1),
    positive("groups", "Workgroups per launch", 1),
    positive("lanes", "Work-items per workgroup", 1),
    workers,
    multiprocessors
  ).mapN(Options(_, _, _, _, _, _)).map(options => launch => run(options, launch))

  private val TargetName = Target("gfx1030")

  private lazy val empty   = compile("s_endpgm")
  private lazy val barrier = compile("s_barrier\ns_endpgm")

  private def compile(source: String): VMIR.Kernel = {
    val assembly = Parser.parse(source).fold(error => throw IllegalArgumentException(error.toString), identity)
    val code     = Assembler.encode(assembly, TargetMode(TargetName, 32))
      .fold(error => throw IllegalArgumentException(error.toString), identity)
    val kernel = CodeObjectKernel("launch", TargetName, 0, 0, 0, 0, 0x400 | 0x08, code, code.nonNegativeSize)
    VMCompiler().compile(kernel).fold(error => throw IllegalArgumentException(error.message), identity)
  }

  private def run(options: Options, launch: LaunchControl): BenchmarkSample = {
    val kernel = options.kernel match {
      case Kernel.Empty   => empty
      case Kernel.Barrier => barrier
    }
    val task = KernelTask.validated(
      "launch",
      Dimensions(options.lanes, 1, 1),
      Dimensions(options.groups, 1, 1),
      Vec.empty
    ).fold(error => throw IllegalArgumentException(error), identity)
    val memory = BenchmarkMemory()
    Measurement.repeatPooled(options.iterations, options.workers, options.multiprocessors)(pool =>
      VMInterpreter.execute(
        kernel,
        KernelLaunch(task, TaskContext(memory, launch(), _ => Right(())), pool),
        Vec.empty
      )
    )
  }
}
