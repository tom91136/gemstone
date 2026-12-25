package net.kurobako.gemstone.isa.ptx

import cats.syntax.all.*
import net.kurobako.gemstone.benchmarks.*
import net.kurobako.gemstone.benchmarks.BenchmarkArguments.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.nvidia.*
import net.kurobako.gemstone.isa.nvidia.VMIR.*
import net.kurobako.gemstone.vm.*
import net.kurobako.gemstone.vm.LaunchGeometry.*

/** A byte fill whose lanes run a few straight-line instructions each, as Julia's broadcast assignment compiles to. The
  * thread count stays the same across block sizes, and `repeats` lengthens the body without a loop.
  */
object PTXFillBenchmark {
  private case class Options(iterations: Int > 0, lanes: Int > 0, groups: Int > 0, repeats: Int > 0, workers: Int > 0)

  private val Threads = 65536

  val benchmark: Case = (
    iterations(4),
    positive("lanes", "Lanes per group", 1024),
    positive("repeats", "Copies of the 16-instruction body", 1),
    workers
  ).mapN((_, _, _, _)).mapValidated { (iterations, lanes, repeats, workers) =>
    (Threads / lanes.raw).refine[Int > 0]
      .leftMap(_ => s"lanes must be at most $Threads")
      .map(Options(iterations, lanes, _, repeats, workers))
      .toValidatedNel
  }.map(options => launch => run(options, launch))

  private def body(copy: Int): String = s"""
      ld.param.b32 %r1, [extent];
      ld.param.b32 %r2, [width];
      mov.u32 %r3, %ctaid.x;
      mov.u32 %r4, %tid.x;
      mul.lo.s32 %r5, %r3, %r2;
      add.s32 %r6, %r4, %r5;
      add.s32 %r7, %r6, 1;
      setp.gt.s32 %p1, %r7, %r1;
      @%p1 bra skip$copy;
      ld.param.b64 %rd2, [output];
      cvt.u64.u32 %rd3, %r5;
      cvt.u64.u32 %rd4, %r4;
      add.s64 %rd5, %rd4, %rd3;
      add.s64 %rd1, %rd2, %rd5;
      ld.param.b8 %rs1, [value];
      st.global.b8 [%rd1], %rs1;
    skip$copy:"""

  private def source(repeats: Int > 0): String = s""".version 8.0
    .target sm_75
    .address_size 64
    .visible .entry fill(.param .u64 output, .param .u32 extent, .param .u32 width, .param .u8 value) {
      .reg .pred %p<2>;
      .reg .b16 %rs<2>;
      .reg .b32 %r<8>;
      .reg .b64 %rd<6>;
      ${(0 until repeats.raw).map(body).mkString}
      ret;
    }"""

  private def run(options: Options, launch: LaunchControl): BenchmarkSample = {
    val size   = options.lanes.raw * options.groups.raw
    val kernel = VMCompiler.compile(source(options.repeats))
      .fold(error => throw IllegalArgumentException(error.message), identity)
    val geometry = LaunchGeometry.forLaunch(Dimensions(options.lanes, 1, 1), Dimensions(options.groups, 1, 1))
      .fold(error => throw IllegalArgumentException(error), identity)
    val memory     = BenchmarkMemory(size)
    val output     = memory.ids(0)
    val parameters = Map(
      ("output": NonEmpty[String]) -> Argument.fromLong(memory.base(output).raw),
      ("extent": NonEmpty[String]) -> Argument.fromLong(size.toLong),
      ("width": NonEmpty[String])  -> Argument.fromLong(options.lanes.raw.toLong),
      ("value": NonEmpty[String])  -> Argument.fromLong(1L)
    )
    val sample = Measurement.repeatPooled(options.iterations, options.workers)(pool =>
      VMInterpreter.execute(kernel, geometry, parameters, memory, launch(), pool)
    )
    if (memory.array(output).exists(_ != 1)) throw IllegalStateException("a byte was not filled")
    sample
  }
}
