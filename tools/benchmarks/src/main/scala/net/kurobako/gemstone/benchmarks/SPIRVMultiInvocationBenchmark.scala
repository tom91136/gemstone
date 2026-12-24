package net.kurobako.gemstone.benchmarks

import cats.syntax.all.*
import net.kurobako.gemstone.benchmarks.BenchmarkArguments.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.spirv.*
import net.kurobako.gemstone.vm.*
import scala.util.Using

object SPIRVMultiInvocationBenchmark {
  private case class Options(
      iterations: Int > 0,
      groups: Int > 0,
      exchanges: Int > 0,
      workers: Int > 0
  )

  val benchmark: Case = (
    iterations(100),
    positive("groups", "Workgroups per dispatch", 8),
    positive("exchanges", "Shared-memory barrier exchanges per invocation", 4),
    workers
  ).mapN(Options(_, _, _, _)).map(options => launch => run(options, launch))

  private val Lanes: Int > 0 = 64

  private def run(options: Options, launch: LaunchControl): BenchmarkSample = {
    val memory = BenchmarkMemory(
      Math.multiplyExact(Math.multiplyExact(options.iterations, options.groups), Lanes.raw * 4)
    )
    val output = memory.ids(0)
    val tasks  = Vec.tabulate(options.iterations) { iteration =>
      KernelTask.validated(
        kernelName = "multi_invocation",
        groupSize = LaunchGeometry.Dimensions(Lanes, 1, 1),
        groupCount = LaunchGeometry.Dimensions(options.groups, 1, 1),
        arguments = Vec(
          KernelTask.Argument.Memory(output, (iteration.toLong * options.groups * Lanes.raw * 4L).unsafe[Long >= 0])
        )
      ).fold(error => throw IllegalArgumentException(error), identity)
    }
    val sample = Using.resource(WorkerPool(options.workers, minGroups = 1L, minWorkItems = 1L)) { workgroups =>
      val program = BenchmarkPrograms.program(
        module(options.exchanges),
        Validation.Environment.OpenCLCompute,
        workgroups
      )
      val measurement = Measurement {
        tasks.foreach(task =>
          Measurement.succeeded(program.execute(task, TaskContext(memory, launch(), _ => Right(()))))
        )
      }
      measurement.sample(options.iterations.widen[Long > 0])
    }
    val wanted = expected(options.exchanges.raw)
    (0 until options.iterations.raw * options.groups.raw * Lanes.raw).foreach { invocation =>
      val actual = memory.getInt(output, invocation * 4)
      val lane   = invocation % Lanes.raw
      if (actual != wanted(lane))
        throw IllegalStateException(s"multi-invocation mismatch at invocation $invocation: $actual != ${wanted(lane)}")
    }
    sample
  }

  private def expected(exchanges: Int)
      : Vector[Int] = (0 until exchanges).foldLeft(Vector.tabulate(Lanes.raw)(identity))((values, _) =>
    Vector.tabulate(Lanes.raw)(lane => values((lane + 1) % Lanes.raw) + 1)
  )

  private def module(exchanges: Int > 0): Module = {
    val body = (1 to exchanges.raw).map { index =>
      val previous = if (index == 1) "%lane" else s"%value${index - 1}"
      s"""OpStore %own $previous
         |OpControlBarrier %workgroup %workgroup %semantics
         |%loaded$index = OpLoad %uint %slot
         |OpControlBarrier %workgroup %workgroup %semantics
         |%value$index = OpIAdd %uint %loaded$index %one""".stripMargin
    }.mkString("\n")
    val source = s"""OpCapability Addresses
                    |OpCapability Kernel
                    |OpCapability Int64
                    |OpMemoryModel Physical64 OpenCL
                    |OpEntryPoint Kernel %main "multi_invocation" %gid %lid
                    |OpExecutionMode %main LocalSize ${Lanes.raw} 1 1
                    |OpDecorate %lid BuiltIn LocalInvocationIndex
                    |OpDecorate %gid BuiltIn GlobalInvocationId
                    |%void = OpTypeVoid
                    |%uint = OpTypeInt 32 0
                    |%ulong = OpTypeInt 64 0
                    |%v3ulong = OpTypeVector %ulong 3
                    |%gid_ptr = OpTypePointer Input %v3ulong
                    |%lid_ptr = OpTypePointer Input %uint
                    |%uint_ptr = OpTypePointer CrossWorkgroup %uint
                    |%shared_ptr = OpTypePointer Workgroup %uint
                    |%length = OpConstant %uint ${Lanes.raw}
                    |%tile_t = OpTypeArray %uint %length
                    |%tile_ptr = OpTypePointer Workgroup %tile_t
                    |%fn = OpTypeFunction %void %uint_ptr
                    |%one = OpConstant %uint 1
                    |%mask = OpConstant %uint ${Lanes.raw - 1}
                    |%workgroup = OpConstant %uint 2
                    |%semantics = OpConstant %uint 264
                    |%tile = OpVariable %tile_ptr Workgroup
                    |%lid = OpVariable %lid_ptr Input
                    |%gid = OpVariable %gid_ptr Input
                    |%main = OpFunction %void None %fn
                    |%out = OpFunctionParameter %uint_ptr
                    |%entry = OpLabel
                    |%lane = OpLoad %uint %lid
                    |%own = OpAccessChain %shared_ptr %tile %lane
                    |%peer = OpIAdd %uint %lane %one
                    |%masked = OpBitwiseAnd %uint %peer %mask
                    |%slot = OpAccessChain %shared_ptr %tile %masked
                    |$body
                    |%ids = OpLoad %v3ulong %gid
                    |%x = OpCompositeExtract %ulong %ids 0
                    |%pointer = OpPtrAccessChain %uint_ptr %out %x
                    |OpStore %pointer %value${exchanges.raw}
                    |OpReturn
                    |OpFunctionEnd
                    |""".stripMargin
    BenchmarkPrograms.assembly(source)
  }
}
