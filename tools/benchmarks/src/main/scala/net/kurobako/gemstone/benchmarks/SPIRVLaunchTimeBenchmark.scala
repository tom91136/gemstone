package net.kurobako.gemstone.benchmarks

import cats.syntax.all.*
import net.kurobako.gemstone.benchmarks.BenchmarkArguments.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.spirv.*
import net.kurobako.gemstone.vm.*
import scala.util.Using

object SPIRVLaunchTimeBenchmark {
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

  private def run(options: Options, launch: LaunchControl): BenchmarkSample = {
    val task = KernelTask.validated(
      "launch",
      LaunchGeometry.Dimensions(options.lanes, 1, 1),
      LaunchGeometry.Dimensions(options.groups, 1, 1),
      Vec.empty
    ).fold(error => throw IllegalArgumentException(error), identity)
    val memory = BenchmarkMemory()
    Using.resource(
      WorkerPool(options.workers, multiprocessors = options.multiprocessors, minGroups = 1L, minWorkItems = 1L)
    ) { pool =>
      val program = BenchmarkPrograms.program(
        module(options.kernel, options.lanes),
        Validation.Environment.OpenCLCompute,
        pool
      )
      Measurement.repeatSucceeding(options.iterations)(
        program.execute(task, TaskContext(memory, launch(), _ => Right(())))
      )
    }
  }

  private def module(kernel: Kernel, lanes: Int > 0): Module = {
    val body = kernel match {
      case Kernel.Empty   => ""
      case Kernel.Barrier => "OpControlBarrier %workgroup %workgroup %semantics\n"
    }
    BenchmarkPrograms.assembly(s"""OpCapability Addresses
                                  |OpCapability Kernel
                                  |OpMemoryModel Physical64 OpenCL
                                  |OpEntryPoint Kernel %main "launch"
                                  |OpExecutionMode %main LocalSize ${lanes.raw} 1 1
                                  |%void = OpTypeVoid
                                  |%uint = OpTypeInt 32 0
                                  |%fn = OpTypeFunction %void
                                  |%workgroup = OpConstant %uint 2
                                  |%semantics = OpConstant %uint 264
                                  |%main = OpFunction %void None %fn
                                  |%entry = OpLabel
                                  |${body}OpReturn
                                  |OpFunctionEnd
                                  |""".stripMargin)
  }
}
