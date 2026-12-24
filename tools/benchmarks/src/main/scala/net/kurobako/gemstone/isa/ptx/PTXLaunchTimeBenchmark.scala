package net.kurobako.gemstone.isa.ptx

import cats.syntax.all.*
import net.kurobako.gemstone.benchmarks.*
import net.kurobako.gemstone.benchmarks.BenchmarkArguments.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.nvidia.*
import net.kurobako.gemstone.isa.nvidia.VMIR.*
import net.kurobako.gemstone.vm.*
import net.kurobako.gemstone.vm.LaunchGeometry.*

object PTXLaunchTimeBenchmark {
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

  private lazy val empty = compile("""
    .version 8.0
    .target sm_80
    .address_size 64
    .visible .entry empty() { ret; }
  """)

  private lazy val barrier = compile("""
    .version 8.0
    .target sm_80
    .address_size 64
    .visible .entry barrier() { bar.sync 0; ret; }
  """)

  private def compile(source: String): VMIR.Kernel =
    VMCompiler.compile(source).fold(error => throw IllegalArgumentException(error.message), identity)

  private def run(options: Options, launch: LaunchControl): BenchmarkSample = {
    val kernel = options.kernel match {
      case Kernel.Empty   => empty
      case Kernel.Barrier => barrier
    }
    val geometry = LaunchGeometry.forLaunch(
      Dimensions(options.lanes, 1, 1),
      Dimensions(options.groups, 1, 1)
    ).fold(error => throw IllegalArgumentException(error), identity)
    val memory = BenchmarkMemory()
    Measurement.repeatPooled(options.iterations, options.workers, options.multiprocessors)(pool =>
      VMInterpreter.execute(
        kernel,
        geometry,
        Map.empty[NonEmpty[String], Argument],
        memory,
        launch(),
        pool
      )
    )
  }
}
