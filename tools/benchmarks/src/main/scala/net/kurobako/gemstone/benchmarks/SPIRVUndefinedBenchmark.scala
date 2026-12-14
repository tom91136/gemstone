package net.kurobako.gemstone.benchmarks

import cats.syntax.all.*
import net.kurobako.gemstone.benchmarks.BenchmarkArguments.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.spirv.*
import net.kurobako.gemstone.vm.*
import scala.util.Using

/** Defined conversions and subgroup shuffles in a loop: the path the undefined-result checks wrap. */
object SPIRVUndefinedBenchmark {
  private enum Mode derives CanEqual {
    case Convert, Shuffle
  }

  private case class Options(
      mode: Mode,
      iterations: Int > 0,
      groups: Int > 0,
      instructions: Int > 0,
      workers: Int > 0
  )

  val benchmark: Case = (
    choice("mode", "convert" -> Mode.Convert, "shuffle" -> Mode.Shuffle),
    iterations(20),
    positive("groups", "Workgroups per dispatch", 256),
    positive("instructions", "Conversions or shuffles per invocation", 64),
    workers
  ).mapN(Options(_, _, _, _, _)).map(options => launch => run(options, launch))

  private def run(options: Options, launch: LaunchControl): BenchmarkSample = {
    val lanes: Int > 0 = if (options.mode == Mode.Shuffle) Lanes else 1
    val width: Int     = lanes.raw
    val memory = BenchmarkMemory(Math.multiplyExact(Math.multiplyExact(options.iterations, options.groups), width * 4))
    val output = memory.ids(0)
    val tasks  = Vec.tabulate(options.iterations) { iteration =>
      KernelTask.validated(
        kernelName = "undefined",
        groupSize = LaunchGeometry.Dimensions(lanes, 1, 1),
        groupCount = LaunchGeometry.Dimensions(options.groups, 1, 1),
        arguments =
          Vec(KernelTask.Argument.Memory(output, (iteration.toLong * options.groups * width * 4L).unsafe[Long >= 0]))
      ).fold(error => throw IllegalArgumentException(error), identity)
    }
    val sample = Using.resource(WorkerPool(options.workers, minGroups = 1L, minWorkItems = 1L)) { workgroups =>
      val program =
        ISA.encode(module(options.instructions, options.mode)).left.map(error => Fault.InvalidRequest(error.message))
          .flatMap(SPIRVBackend(Validation.Environment.OpenCLCompute, workgroups = workgroups).load(_))
          .fold(error => throw IllegalArgumentException(error.message), identity)
      val measurement = Measurement {
        tasks.foreach(task =>
          Measurement.succeeded(program.execute(task, TaskContext(memory, launch(), _ => Right(()))))
        )
      }
      measurement.sample(options.iterations.widen[Long > 0])
    }
    (0 until options.iterations.raw * options.groups * width).foreach { invocation =>
      val lane     = invocation % width
      val actual   = memory.getInt(output, invocation * 4)
      val expected =
        if (options.mode == Mode.Convert) invocation % options.groups
        else (lane + options.instructions.raw)       % Lanes
      if (actual != expected)
        throw IllegalStateException(s"SPIR-V result mismatch at invocation $invocation: $actual != $expected")
    }
    sample
  }

  private val Lanes: Int > 0 = 32

  private def module(instructions: Int > 0, mode: Mode): Module = {
    val chain = (1 to instructions.raw).map { index =>
      if (mode == Mode.Convert)
        s"%f$index = OpConvertSToF %float %r${index - 1}\n%r$index = OpConvertFToS %uint %f$index"
      else s"%r$index = OpGroupNonUniformShuffle %uint %subgroup %r${index - 1} %peerm"
    }
    val shifted =
      if (mode == Mode.Convert) ""
      else """|%peer = OpIAdd %uint %lane %one
              |%peerm = OpBitwiseAnd %uint %peer %mask""".stripMargin
    val source = s"""OpCapability Kernel
                    |OpCapability Int64
                    |OpCapability Addresses
                    |OpCapability GroupNonUniform
                    |OpCapability GroupNonUniformShuffle
                    |OpMemoryModel Physical64 OpenCL
                    |OpEntryPoint Kernel %main "undefined" %gid %lid
                    |OpExecutionMode %main LocalSize $Lanes 1 1
                    |OpDecorate %gid BuiltIn GlobalInvocationId
                    |OpDecorate %lid BuiltIn LocalInvocationId
                    |%void = OpTypeVoid
                    |%uint = OpTypeInt 32 0
                    |%float = OpTypeFloat 32
                    |%ulong = OpTypeInt 64 0
                    |%v3ulong = OpTypeVector %ulong 3
                    |%input = OpTypePointer Input %v3ulong
                    |%v3uint = OpTypeVector %uint 3
                    |%lid_ptr = OpTypePointer Input %v3uint
                    |%global = OpTypePointer CrossWorkgroup %uint
                    |%kernel_type = OpTypeFunction %void %global
                    |%subgroup = OpConstant %uint 3
                    |%mask = OpConstant %uint ${Lanes - 1}
                    |%one = OpConstant %uint 1
                    |%gid = OpVariable %input Input
                    |%lid = OpVariable %lid_ptr Input
                    |%main = OpFunction %void None %kernel_type
                    |%output = OpFunctionParameter %global
                    |%entry = OpLabel
                    |%ids = OpLoad %v3ulong %gid
                    |%local3 = OpLoad %v3uint %lid
                    |%local = OpCompositeExtract %uint %local3 0
                    |%x = OpCompositeExtract %ulong %ids 0
                                        |%lane = OpUConvert %uint ${if (mode == Mode.Convert) "%x" else "%local"}
                    |%r0 = OpUConvert %uint %lane
                    |$shifted
                    |${chain.mkString("\n")}
                    |%pointer = OpPtrAccessChain %global %output %x
                    |OpStore %pointer %r${instructions.raw}
                    |OpReturn
                    |OpFunctionEnd""".stripMargin
    asm.Parser.parse(source).fold(error => throw IllegalArgumentException(error.toString), identity)
  }
}
