package net.kurobako.gemstone.isa.ptx

import execution.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.nvidia.VMIR.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.profile.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.*
import scala.collection.mutable

/** The timing replay against the RTX 4060 Ti, replaying the exact PTX that was timed there. Each kernel copies 512
  * bytes into shared memory and runs 32 FFMAs on the copied value, 1000 rounds in the VM; the hardware rows are cycles
  * per round from `clock64` around the loop, 10000 rounds: serial 134.04, overlapped 95.04.
  *
  * Hardware: GeForce RTX 4060 Ti, sm_89, driver 620.85.02, PTX 7.1 JIT, 2026-12-10. Absolute cycles are not a goal: the
  * model is checked on the ratio between the two pipelines, which is what overlap analysis claims.
  */
class TimingValidationSuite extends Suite {

  private val rounds = 1000

  private val serialSource: String =
    """.version 7.1
.target sm_80
.address_size 64

.visible .entry serial(.param .u64 p_src, .param .u64 p_dst, .param .u32 p_rounds)
{
  .shared .align 16 .b8 buf[512];
  .reg .b64 %rd<10>;
  .reg .b32 %r<10>;
  .reg .f32 %f<6>;
  .reg .pred %p<2>;

  ld.param.u64 %rd1, [p_src];
  ld.param.u64 %rd2, [p_dst];
  ld.param.u32 %r1, [p_rounds];
  mov.u32 %r2, %tid.x;
  shl.b32 %r3, %r2, 4;
  cvt.u64.u32 %rd3, %r3;
  add.u64 %rd4, %rd1, %rd3;
  mov.u32 %r4, buf;
  add.u32 %r5, %r4, %r3;

  mov.f32 %f0, 0f3F800000;
  mov.f32 %f1, 0f3F800001;
  mov.f32 %f2, 0f3F800002;
  mov.f32 %f3, 0f3F800003;

  mov.u64 %rd5, %clock64;
  mov.u32 %r6, 0;
LOOP:
  cp.async.ca.shared.global [%r5], [%rd4], 16;
  cp.async.commit_group;
  cp.async.wait_group 0;
  ld.shared.f32 %f4, [%r5];
  fma.rn.f32 %f0, %f0, %f4, %f0;
  fma.rn.f32 %f1, %f1, %f4, %f1;
  fma.rn.f32 %f2, %f2, %f4, %f2;
  fma.rn.f32 %f3, %f3, %f4, %f3;
  fma.rn.f32 %f0, %f0, %f4, %f0;
  fma.rn.f32 %f1, %f1, %f4, %f1;
  fma.rn.f32 %f2, %f2, %f4, %f2;
  fma.rn.f32 %f3, %f3, %f4, %f3;
  fma.rn.f32 %f0, %f0, %f4, %f0;
  fma.rn.f32 %f1, %f1, %f4, %f1;
  fma.rn.f32 %f2, %f2, %f4, %f2;
  fma.rn.f32 %f3, %f3, %f4, %f3;
  fma.rn.f32 %f0, %f0, %f4, %f0;
  fma.rn.f32 %f1, %f1, %f4, %f1;
  fma.rn.f32 %f2, %f2, %f4, %f2;
  fma.rn.f32 %f3, %f3, %f4, %f3;
  fma.rn.f32 %f0, %f0, %f4, %f0;
  fma.rn.f32 %f1, %f1, %f4, %f1;
  fma.rn.f32 %f2, %f2, %f4, %f2;
  fma.rn.f32 %f3, %f3, %f4, %f3;
  fma.rn.f32 %f0, %f0, %f4, %f0;
  fma.rn.f32 %f1, %f1, %f4, %f1;
  fma.rn.f32 %f2, %f2, %f4, %f2;
  fma.rn.f32 %f3, %f3, %f4, %f3;
  fma.rn.f32 %f0, %f0, %f4, %f0;
  fma.rn.f32 %f1, %f1, %f4, %f1;
  fma.rn.f32 %f2, %f2, %f4, %f2;
  fma.rn.f32 %f3, %f3, %f4, %f3;
  fma.rn.f32 %f0, %f0, %f4, %f0;
  fma.rn.f32 %f1, %f1, %f4, %f1;
  fma.rn.f32 %f2, %f2, %f4, %f2;
  fma.rn.f32 %f3, %f3, %f4, %f3;
  add.u32 %r6, %r6, 1;
  setp.lt.u32 %p0, %r6, %r1;
  @%p0 bra LOOP;

  add.f32 %f4, %f0, %f1;
  add.f32 %f4, %f4, %f2;
  add.f32 %f4, %f4, %f3;
  mov.u64 %rd6, %clock64;
  sub.u64 %rd7, %rd6, %rd5;
  st.global.u64 [%rd2], %rd7;
  st.global.f32 [%rd2+8], %f4;
  ret;
}"""

  private val overlapSource: String =
    """.version 7.1
.target sm_80
.address_size 64

.visible .entry overlap(.param .u64 p_src, .param .u64 p_dst, .param .u32 p_rounds)
{
  .shared .align 16 .b8 buf[1024];
  .reg .b64 %rd<10>;
  .reg .b32 %r<10>;
  .reg .f32 %f<6>;
  .reg .pred %p<2>;

  ld.param.u64 %rd1, [p_src];
  ld.param.u64 %rd2, [p_dst];
  ld.param.u32 %r1, [p_rounds];
  mov.u32 %r2, %tid.x;
  shl.b32 %r3, %r2, 4;
  cvt.u64.u32 %rd3, %r3;
  add.u64 %rd4, %rd1, %rd3;
  mov.u32 %r4, buf;
  add.u32 %r5, %r4, %r3;

  mov.f32 %f0, 0f3F800000;
  mov.f32 %f1, 0f3F800001;
  mov.f32 %f2, 0f3F800002;
  mov.f32 %f3, 0f3F800003;

  mov.u64 %rd5, %clock64;
  cp.async.ca.shared.global [%r5], [%rd4], 16;
  cp.async.commit_group;
  mov.u32 %r6, 1;
LOOP:
  and.b32 %r7, %r6, 1;
  shl.b32 %r7, %r7, 9;
  add.u32 %r8, %r4, %r7;
  add.u32 %r8, %r8, %r3;
  cp.async.ca.shared.global [%r8], [%rd4], 16;
  cp.async.commit_group;
  cp.async.wait_group 1;
  and.b32 %r7, %r6, 1;
  xor.b32 %r7, %r7, 1;
  shl.b32 %r7, %r7, 9;
  add.u32 %r9, %r4, %r7;
  add.u32 %r9, %r9, %r3;
  ld.shared.f32 %f4, [%r9];
  fma.rn.f32 %f0, %f0, %f4, %f0;
  fma.rn.f32 %f1, %f1, %f4, %f1;
  fma.rn.f32 %f2, %f2, %f4, %f2;
  fma.rn.f32 %f3, %f3, %f4, %f3;
  fma.rn.f32 %f0, %f0, %f4, %f0;
  fma.rn.f32 %f1, %f1, %f4, %f1;
  fma.rn.f32 %f2, %f2, %f4, %f2;
  fma.rn.f32 %f3, %f3, %f4, %f3;
  fma.rn.f32 %f0, %f0, %f4, %f0;
  fma.rn.f32 %f1, %f1, %f4, %f1;
  fma.rn.f32 %f2, %f2, %f4, %f2;
  fma.rn.f32 %f3, %f3, %f4, %f3;
  fma.rn.f32 %f0, %f0, %f4, %f0;
  fma.rn.f32 %f1, %f1, %f4, %f1;
  fma.rn.f32 %f2, %f2, %f4, %f2;
  fma.rn.f32 %f3, %f3, %f4, %f3;
  fma.rn.f32 %f0, %f0, %f4, %f0;
  fma.rn.f32 %f1, %f1, %f4, %f1;
  fma.rn.f32 %f2, %f2, %f4, %f2;
  fma.rn.f32 %f3, %f3, %f4, %f3;
  fma.rn.f32 %f0, %f0, %f4, %f0;
  fma.rn.f32 %f1, %f1, %f4, %f1;
  fma.rn.f32 %f2, %f2, %f4, %f2;
  fma.rn.f32 %f3, %f3, %f4, %f3;
  fma.rn.f32 %f0, %f0, %f4, %f0;
  fma.rn.f32 %f1, %f1, %f4, %f1;
  fma.rn.f32 %f2, %f2, %f4, %f2;
  fma.rn.f32 %f3, %f3, %f4, %f3;
  fma.rn.f32 %f0, %f0, %f4, %f0;
  fma.rn.f32 %f1, %f1, %f4, %f1;
  fma.rn.f32 %f2, %f2, %f4, %f2;
  fma.rn.f32 %f3, %f3, %f4, %f3;
  add.u32 %r6, %r6, 1;
  setp.lt.u32 %p0, %r6, %r1;
  @%p0 bra LOOP;
  cp.async.wait_group 0;

  add.f32 %f4, %f0, %f1;
  add.f32 %f4, %f4, %f2;
  add.f32 %f4, %f4, %f3;
  mov.u64 %rd6, %clock64;
  sub.u64 %rd7, %rd6, %rd5;
  st.global.u64 [%rd2], %rd7;
  st.global.f32 [%rd2+8], %f4;
  ret;
}"""

  private val restartSource: String =
    """.version 8.6
.target sm_80
.address_size 64

.visible .entry restart(.param .u64 p_src, .param .u64 p_dst, .param .u32 p_rounds)
{
  .reg .b32 %r<4>;
  .reg .f64 %fd<4>;
  .reg .pred %p<2>;

  ld.param.u32 %r1, [p_rounds];
  mov.f64 %fd1, 0d3FF0000000000000;
  mov.u32 %r2, 0;
LOOP:
  fma.rn.f64 %fd2, %fd1, %fd1, %fd1;
  add.u32 %r2, %r2, 1;
  setp.lt.u32 %p0, %r2, %r1;
  @%p0 bra LOOP;
  ret;
}"""

  private def recorded(source: String): ProfileStream = {
    val compiled = compileKernel(source)
    val memory   = DeviceMemory(8192)
    val recorder = ProfileRecorder()
    val result   = execute(
      compiled,
      1,
      32,
      Map(
        ("p_src": NonEmpty[String])    -> Argument.fromLong(memory.start.raw),
        ("p_dst": NonEmpty[String])    -> Argument.fromLong(memory.start.raw + 4096L),
        ("p_rounds": NonEmpty[String]) -> Argument.fromLong(rounds.toLong)
      ),
      memory,
      control = TaskControl(observer = Some(recorder))
    )
    assertSucceeded(result)
    recorder.stream
  }

  private def replayed(source: String): TimingReplay.Result =
    TimingReplay.replay(recorded(source), Architecture.sm89)

  private def perRound(result: TimingReplay.Result): Double = result.counters.cycles.toDouble / rounds.toDouble

  private val serialHardware  = 134.04
  private val overlapHardware = 95.04

  test("the replay ranks the serial cp.async pipeline above the overlapped one, as the RTX 4060 Ti does") {
    val serial  = replayed(serialSource)
    val overlap = replayed(overlapSource)
    assert(serialHardware > overlapHardware)
    assert(
      perRound(serial) > perRound(overlap),
      f"modelled serial ${perRound(serial)}%.2f against overlapped ${perRound(overlap)}%.2f cycles per round"
    )
    assert(
      overlap.counters.overlap > serial.counters.overlap,
      f"modelled overlap ${overlap.counters.overlap}%.3f for the double buffer against ${serial.counters.overlap}%.3f serial"
    )
  }

  test("the replay's serial-over-overlapped ratio matches the measured one within 25 percent") {
    val modelled = perRound(replayed(serialSource)) / perRound(replayed(overlapSource))
    val measured = serialHardware / overlapHardware
    assert(
      math.abs(modelled - measured) / measured <= 0.25,
      f"modelled ratio $modelled%.3f against measured $measured%.3f"
    )
  }

  test("a dfma loop trip restarts the fp64 pipe after its first result") {
    val stream      = recorded(restartSource)
    val base        = Architecture.sm89
    val without     = TimingReplay.replay(stream, base.copy(pipeRestart = Map.empty))
    val withRestart = TimingReplay.replay(stream, base)
    def dfma(result: TimingReplay.Result): Vector[TimingReplay.Entry] =
      result.entries.toVector.filter(entry => stream.instructions(entry.instruction).text.startsWith("fma.rn.f64"))
    val plain     = dfma(without)
    val restarted = dfma(withRestart)
    assert(plain.size > 2, s"${plain.size} fp64 issues")
    assert(
      plain(1).begin < plain.head.end + base.pipeRestart(Pipe.Fp64).value,
      s"began at ${plain(1).begin} after ${plain.head.end}"
    )
    assert(
      restarted(1).begin >= restarted.head.end + base.pipeRestart(Pipe.Fp64).value,
      s"began at ${restarted(1).begin} after ${restarted.head.end}"
    )
  }

  test("each taken back-edge costs the redirect, so the loop's cycles rise by the holds it replaces") {
    val stream       = recorded(serialSource)
    val without      = TimingReplay.replay(stream, Architecture.sm89.copy(branchRedirect = None))
    val withRedirect = TimingReplay.replay(stream, Architecture.sm89)
    val redirect     = Architecture.sm89.branchRedirect.get.value.toLong
    val branches     = mutable.ArrayBuffer.empty[(Boolean, ProfileStream.Issue)]
    stream.foreach(new ProfileStream.Visitor {
      private val seen                                        = mutable.ArrayBuffer.empty[ProfileStream.Issue]
      override def issue(issue: ProfileStream.Issue): Unit    = seen += issue
      override def branch(taken: Boolean, target: Long): Unit = branches += ((taken, seen.last))
    })
    val expected = branches.collect {
      case (true, issue) =>
        val hold = Option
          .when(issue.begins)(stream.instructions(issue.instruction).schedule)
          .flatten
          .fold(1L)(schedule => math.max(1L, schedule.plannedCycles.toLong))
        redirect - hold
    }
    assert(expected.nonEmpty)
    assertEquals(withRedirect.counters.cycles - without.counters.cycles, expected.sum)
  }
}
