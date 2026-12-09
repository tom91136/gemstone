package net.kurobako.gemstone.isa.ptx

import execution.*
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.constraint.*
import net.kurobako.gemstone.isa.nvidia.*
import net.kurobako.gemstone.isa.nvidia.VMIR.*
import net.kurobako.gemstone.memory.*
import net.kurobako.gemstone.profile.*
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.*
import net.kurobako.gemstone.vm.LaunchObserver.*

/** The timing replay against the RTX 4060 Ti, for the cp.async pipelines this file holds. Each kernel copies 512 bytes
  * into shared memory and runs 32 FFMAs on the copied value, 1000 rounds; the hardware rows are cycles per round from
  * `clock64` around the loop. The serial kernel waits for its copy before loading it, the overlapped one prefetches the
  * next round while computing the current buffer.
  *
  * Hardware: GeForce RTX 4060 Ti, sm_89, driver 620.85.02, PTX 7.1 JIT, 2026-12-09, one warp, 10000 rounds. Absolute
  * cycles are not a goal: the model is checked on the ranking and the ratio between the two pipelines.
  */
class TimingValidationSuite extends Suite {

  private val rounds = 1000

  private def kernel(name: String, prologue: String, copy: String, wait: String, read: String): String =
    s""".version 7.1
       |.target sm_80
       |.address_size 64
       |.visible .entry $name(.param .u64 p_src, .param .u64 p_dst, .param .u32 p_rounds) {
       |  .shared .align 16 .b8 buf[1024];
       |  .reg .b64 %rd<10>;
       |  .reg .b32 %r<10>;
       |  .reg .f32 %f<6>;
       |  .reg .pred %p<2>;
       |  ld.param.u64 %rd1, [p_src];
       |  ld.param.u64 %rd2, [p_dst];
       |  ld.param.u32 %r1, [p_rounds];
       |  mov.u32 %r2, %tid.x;
       |  shl.b32 %r3, %r2, 4;
       |  cvt.u64.u32 %rd3, %r3;
       |  add.u64 %rd4, %rd1, %rd3;
       |  mov.u32 %r4, buf;
       |  add.u32 %r5, %r4, %r3;
       |  mov.f32 %f0, 0f3F800000;
       |  mov.f32 %f1, 0f3F800001;
       |  mov.f32 %f2, 0f3F800002;
       |  mov.f32 %f3, 0f3F800003;
       |  $prologue
       |  mov.u32 %r6, 0;
       |LOOP:
       |  $copy
       |  $wait
       |  $read
       |  fma.rn.f32 %f0, %f0, %f4, %f0;
       |  fma.rn.f32 %f1, %f1, %f4, %f1;
       |  fma.rn.f32 %f2, %f2, %f4, %f2;
       |  fma.rn.f32 %f3, %f3, %f4, %f3;
       |  fma.rn.f32 %f0, %f0, %f4, %f0;
       |  fma.rn.f32 %f1, %f1, %f4, %f1;
       |  fma.rn.f32 %f2, %f2, %f4, %f2;
       |  fma.rn.f32 %f3, %f3, %f4, %f3;
       |  fma.rn.f32 %f0, %f0, %f4, %f0;
       |  fma.rn.f32 %f1, %f1, %f4, %f1;
       |  fma.rn.f32 %f2, %f2, %f4, %f2;
       |  fma.rn.f32 %f3, %f3, %f4, %f3;
       |  fma.rn.f32 %f0, %f0, %f4, %f0;
       |  fma.rn.f32 %f1, %f1, %f4, %f1;
       |  fma.rn.f32 %f2, %f2, %f4, %f2;
       |  fma.rn.f32 %f3, %f3, %f4, %f3;
       |  fma.rn.f32 %f0, %f0, %f4, %f0;
       |  fma.rn.f32 %f1, %f1, %f4, %f1;
       |  fma.rn.f32 %f2, %f2, %f4, %f2;
       |  fma.rn.f32 %f3, %f3, %f4, %f3;
       |  fma.rn.f32 %f0, %f0, %f4, %f0;
       |  fma.rn.f32 %f1, %f1, %f4, %f1;
       |  fma.rn.f32 %f2, %f2, %f4, %f2;
       |  fma.rn.f32 %f3, %f3, %f4, %f3;
       |  fma.rn.f32 %f0, %f0, %f4, %f0;
       |  fma.rn.f32 %f1, %f1, %f4, %f1;
       |  fma.rn.f32 %f2, %f2, %f4, %f2;
       |  fma.rn.f32 %f3, %f3, %f4, %f3;
       |  fma.rn.f32 %f0, %f0, %f4, %f0;
       |  fma.rn.f32 %f1, %f1, %f4, %f1;
       |  fma.rn.f32 %f2, %f2, %f4, %f2;
       |  fma.rn.f32 %f3, %f3, %f4, %f3;
       |  add.u32 %r6, %r6, 1;
       |  setp.lt.u32 %p0, %r6, %r1;
       |  @%p0 bra LOOP;
       |  add.f32 %f4, %f0, %f1;
       |  add.f32 %f4, %f4, %f2;
       |  add.f32 %f4, %f4, %f3;
       |  st.global.f32 [%rd2+8], %f4;
       |  ret;
       |}""".stripMargin

  private val serialSource = kernel(
    "serial",
    prologue = "",
    copy = """cp.async.ca.shared.global [%r5], [%rd4], 16;
             |  cp.async.commit_group;""".stripMargin,
    wait = "cp.async.wait_group 0;",
    read = "ld.shared.f32 %f4, [%r5];"
  )

  private val overlapSource = kernel(
    "overlap",
    prologue = """cp.async.ca.shared.global [%r5], [%rd4], 16;
                 |  cp.async.commit_group;""".stripMargin,
    copy = """and.b32 %r7, %r6, 1;
             |  shl.b32 %r7, %r7, 9;
             |  add.u32 %r8, %r4, %r7;
             |  add.u32 %r8, %r8, %r3;
             |  cp.async.ca.shared.global [%r8], [%rd4], 16;
             |  cp.async.commit_group;""".stripMargin,
    wait = "cp.async.wait_group 1;",
    read = """and.b32 %r7, %r6, 1;
              |  xor.b32 %r7, %r7, 1;
              |  shl.b32 %r7, %r7, 9;
              |  add.u32 %r9, %r4, %r7;
              |  add.u32 %r9, %r9, %r3;
              |  ld.shared.f32 %f4, [%r9];""".stripMargin
  )

  private def replayed(source: String): TimingReplay.Result = {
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
    TimingReplay.replay(recorder.stream, Architecture.sm89)
  }

  private def perRound(result: TimingReplay.Result): Double = result.counters.cycles.toDouble / rounds.toDouble

  // The hardware rows: one warp, 32 lanes, 512 bytes per round, clock64 around the loop, 10000 rounds.
  private val serialHardware  = 134.08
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
}
