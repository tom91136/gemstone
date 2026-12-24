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

object AMDGPUMultiWaveBenchmark {
  private case class Options(iterations: Int > 0, rounds: Int > 0)

  val benchmark: Case = (
    iterations(5000),
    positive("rounds", "Shared-memory barrier rounds per dispatch", 4)
  ).mapN(Options(_, _)).map(options => launch => run(options, launch))

  private val TargetName = Target("gfx1030")

  private def compile(rounds: Int > 0): VMIR.Kernel = {
    val source = s"""s_load_dwordx2 s[6:7], s[0:1], 0
                    |s_waitcnt lgkmcnt(0)
                    |v_mov_b32 v2, v0
                    |v_lshlrev_b32 v1, 2, v0
                    |v_add_nc_u32 v3, 32, v0
                    |v_and_b32 v3, 0x7f, v3
                    |v_lshlrev_b32 v3, 2, v3
                    |s_mov_b32 s4, ${rounds.raw}
                    |loop:
                    |ds_write_b32 v1, v2
                    |s_barrier
                    |ds_read_b32 v4, v3
                    |s_waitcnt lgkmcnt(0)
                    |s_barrier
                    |v_add_nc_u32 v2, 1, v4
                    |s_sub_u32 s4, s4, 1
                    |s_cmp_lg_u32 s4, 0
                    |s_cbranch_scc1 loop
                    |v_lshlrev_b32 v5, 2, v0
                    |global_store_dword v5, v2, s[6:7]
                    |s_waitcnt vmcnt(0)
                    |s_endpgm
                    |""".stripMargin
    val assembly = Parser.parse(source).fold(error => throw IllegalArgumentException(error.toString), identity)
    val code     = Assembler.encode(assembly, TargetMode(TargetName, 32))
      .fold(error => throw IllegalArgumentException(error.toString), identity)
    val kernel = CodeObjectKernel("multi_wave", TargetName, 8, 512, 0, 0x80, 0x400 | 0x08, code, code.nonNegativeSize)
    VMCompiler().compile(kernel).fold(error => throw IllegalArgumentException(error.message), identity)
  }

  private def expected(rounds: Int): Vector[Int] = (0 until rounds).foldLeft(Vector.tabulate(128)(identity))(
    (values, _) =>
      Vector.tabulate(128)(lane => values((lane + 32) % 128) + 1)
  )

  private def run(options: Options, launch: LaunchControl): BenchmarkSample = {
    val memory   = BenchmarkMemory(128 * 4)
    val output   = memory.ids(0)
    val kernel   = compile(options.rounds)
    val dispatch = KernelTask.validated(
      "multi_wave",
      Dimensions(128, 1, 1),
      Dimensions.One,
      Vec(KernelTask.Argument.Memory(output, 0L))
    ).fold(error => throw IllegalArgumentException(error), identity)
    val sample = SequentialDispatch.repeat(options.iterations, kernel, dispatch, memory, launch)
    val wanted = expected(options.rounds.raw)
    (0 until 128).foreach { lane =>
      val actual = memory.getInt(output, lane * 4)
      if (actual != wanted(lane))
        throw IllegalStateException(s"multi-wave mismatch at lane $lane: $actual != ${wanted(lane)}")
    }
    sample
  }
}
