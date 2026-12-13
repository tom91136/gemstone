package net.kurobako.gemstone.benchmarks

import cats.syntax.all.*
import com.monovore.decline.Opts
import net.kurobako.gemstone.benchmarks.BenchmarkArguments.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.spirv.*
import net.kurobako.gemstone.vm.*
import scala.util.Using

object SPIRVSubgroupStepBenchmark {
  private case class Options(
      fixed: Boolean,
      iterations: Int > 0,
      groups: Int > 0,
      exchanges: Int > 0,
      lanes: Int > 0,
      workers: Int > 0
  )

  val benchmark: Case = (
    Opts.argument[String]("mode").withDefault("fixed")
      .mapValidated(mode =>
        mode match {
          case "fixed" => true.validNel
          case "plain" => false.validNel
          case other   => s"mode must be fixed or plain, not $other".invalidNel
        }
      ),
    iterations(50),
    positive("groups", "Workgroups per dispatch", 64),
    positive("exchanges", "Workgroup memory exchanges per lane", 8),
    Opts.argument[Int]("lanes").withDefault(32)
      .mapValidated(value => value.refine[Int > 0].leftMap(_ => "lanes must be positive").toValidatedNel),
    workers
  ).mapN(Options(_, _, _, _, _, _)).map(options => launch => run(options, launch))

  private def run(options: Options, launch: LaunchControl): BenchmarkSample = {
    val lanes  = options.lanes.raw
    val memory = BenchmarkMemory(Math.multiplyExact(Math.multiplyExact(options.iterations, options.groups), lanes * 4))
    val output = memory.ids(0)
    val tasks  = Vec.tabulate(options.iterations) { iteration =>
      KernelTask.validated(
        kernelName = "exchange",
        groupSize = LaunchGeometry.Dimensions(options.lanes, 1, 1),
        groupCount = LaunchGeometry.Dimensions(options.groups, 1, 1),
        arguments =
          Vec(KernelTask.Argument.Memory(output, (iteration.toLong * options.groups * lanes * 4L).unsafe[Long >= 0]))
      ).fold(error => throw IllegalArgumentException(error), identity)
    }
    val sample = Using.resource(WorkerPool(options.workers, minGroups = 1L, minWorkItems = 1L)) { workgroups =>
      val program =
        ISA.encode(module(options.exchanges, options.fixed, options.lanes)).left.map(error =>
          Fault.InvalidRequest(error.message)
        )
          .flatMap(SPIRVBackend(Validation.Environment.OpenCLCompute, workgroups = workgroups).load(_))
          .fold(error => throw IllegalArgumentException(error.message), identity)
      val measurement = Measurement {
        tasks.foreach(task =>
          Measurement.succeeded(program.execute(task, TaskContext(memory, launch(), _ => Right(()))))
        )
      }
      measurement.sample(options.iterations.widen[Long > 0])
    }
    (0 until options.iterations.raw * options.groups * lanes).foreach { invocation =>
      val actual = memory.getInt(output, invocation * 4)
      if (actual != options.exchanges.raw)
        throw IllegalStateException(s"SPIR-V result mismatch at invocation $invocation: $actual != $options.exchanges")
    }
    sample
  }

  private def module(exchanges: Int > 0, fixed: Boolean, lanes: Int > 0): Module = {
    val body = (1 to exchanges.raw).map { index =>
      s"""%value$index = OpLoad %uint %own
         |%incremented$index = OpIAdd %uint %value$index %one
         |OpStore %own %incremented$index""".stripMargin
    }
    val source = s"""${prelude(fixed)}
                    |OpEntryPoint Kernel %main "exchange" %lid %gid
                    |OpExecutionMode %main LocalSize $lanes 1 1
                    |${if (fixed) s"OpExecutionMode %main SubgroupSize $lanes" else ""}
                    |OpDecorate %lid BuiltIn LocalInvocationIndex
                    |OpDecorate %gid BuiltIn GlobalInvocationId
                    |%void = OpTypeVoid
                    |%uint = OpTypeInt 32 0
                    |%ulong = OpTypeInt 64 0
                    |%v3ulong = OpTypeVector %ulong 3
                    |%gid_ptr = OpTypePointer Input %v3ulong
                    |%uint_ptr = OpTypePointer CrossWorkgroup %uint
                    |%shared_ptr = OpTypePointer Workgroup %uint
                    |%lid_ptr = OpTypePointer Input %uint
                    |%length = OpConstant %uint $lanes
                    |%tile_t = OpTypeArray %uint %length
                    |%tile_ptr = OpTypePointer Workgroup %tile_t
                    |%fn = OpTypeFunction %void %uint_ptr
                    |%one = OpConstant %uint 1
                    |%tile = OpVariable %tile_ptr Workgroup
                    |%lid = OpVariable %lid_ptr Input
                    |%gid = OpVariable %gid_ptr Input
                    |%main = OpFunction %void None %fn
                    |%out = OpFunctionParameter %uint_ptr
                    |%entry = OpLabel
                    |%lane = OpLoad %uint %lid
                    |%own = OpAccessChain %shared_ptr %tile %lane
                    |${body.mkString("\n")}
                    |%final = OpLoad %uint %own
                    |%global = OpLoad %v3ulong %gid
                    |%global_x = OpCompositeExtract %ulong %global 0
                    |%out_slot = OpPtrAccessChain %uint_ptr %out %global_x
                    |OpStore %out_slot %final
                    |OpReturn
                    |OpFunctionEnd""".stripMargin
    asm.Parser.parse(source).fold(error => throw IllegalArgumentException(error.toString), identity)
  }

  private def prelude(fixed: Boolean): String =
    Vector(
      "OpCapability Addresses",
      "OpCapability Kernel",
      "OpCapability Int64",
      if (fixed) "OpCapability SubgroupDispatch" else "",
      "OpMemoryModel Physical64 OpenCL"
    ).filter(_.nonEmpty).mkString("\n")
}
