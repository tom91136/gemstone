package net.kurobako.gemstone.profile

import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.profile.HardwareLoops.Row
import net.kurobako.gemstone.testing.*
import net.kurobako.gemstone.vm.*

/** Cycles per iteration of loop kernels timed with `clock64` against the simulator. Each measured value is the median
  * over launches of the slowest resident warp's loop cycles, divided by iterations and resident warps, so it is the
  * multiprocessor cycles per warp iteration that [[PipelineSimulator.Block.cyclesPerIteration]] reports. Shared memory
  * pins residency to one workgroup per SM on sm_89 and two per WGP on gfx1036, which holds twice the warps listed.
  *
  * sm_89: RTX 4060 Ti (34 SMs), NVIDIA 620.70.06, CUDA 13.3, 2026-11-10, 1734 launches per case (51 launches on each of
  * 34 SMs), spread under 0.1 percent.
  *
  * gfx1036: Ryzen 9 9950X3D integrated GPU (one WGP, 2 CUs, 2200 MHz), Linux 7.2.15 amdgpu, ROCm 7.2 hipcc, 2026-11-10,
  * 202 launches per case. Cases whose slowest-wave time varies more than 10 percent between launches are not listed.
  * The MUFU and FP64 rows at 4, 8 and 16 warps run 8, 16 and 32 resident waves, all co-resident.
  *
  * The gfx1036 `chain_ffma`, `stream_ffma`, `stream_dfma`, `mixed_ldg` and `reduce_tree` rows were measured again on
  * 2026-12-24 on the Ryzen 9 7950X integrated GPU with ROCm 7.1.1 hipcc (HIP 7.1.52802, clang 20): one inline asm loop
  * of the recorded instructions with its top on a 64-byte boundary, `s_memtime` as the first instruction of the block,
  * 1024 iterations in two workgroups, 201 launches after 5 warm-ups. Stamped after the register set-up, the third and
  * fourth waves of a SIMD start the clock late and the slowest wave reads under the FP64 pipe time.
  *
  * The sweep and placement rows were measured on 2026-11-11 with 201 launches after 5 warm-ups: 4096 iterations per
  * launch on sm_89 at host load average 11.8 to 32.7, and 1024 iterations per launch on gfx1036 in two workgroups per
  * launch at host load average 6.9 to 8.6 on 32 threads. The gfx1036 values are shader cycles: `clock64` lowers to
  * `s_memtime`, which counts `SHADER_CYCLES`.
  *
  * The 2026-11-13 probe rows were measured with 201 launches after 5 warm-ups: 4096 iterations per launch on sm_89 at
  * host load average 30 to 36, and 1024 to 4096 iterations on gfx1036 at host load average 21 to 31. Those gfx1036 rows
  * hold one workgroup per launch and divide by the warps listed, not the two workgroups the earlier gfx1036 rows hold.
  * The 2026-11-20 `layout_f*` rows on sm_89 time one warp, 4096 iterations per launch, median of 201 launches after 5
  * warm-ups, with the loop top moved in 16-byte steps by `bar.warp.sync` padding; `layout_f12_hold8` and
  * `layout_f12_bra1` are the same cubin with control words patched (last FFMA stall 8, branch stall 1). Placements
  * follow slot mod 4 on sm_89 and `hw_id1` bits 9-8 on gfx1036; `same SMSP` and `same SIMD` put every warp on one
  * partition.
  *
  * The 2026-11-15 `ctl_*` rows time one wave in one workgroup on the same gfx1036 under Linux 7.3.3 amdgpu and ROCm 7.2
  * hipcc (HIP 7.2.53211, clang 22), 201 launches after 5 warm-ups of 1024 iterations, at host load average 7.4 to 11.9
  * on 32 threads. Each loop is one inline asm block with its top on a 64-byte boundary, and its timed region was
  * disassembled to hold only the listed instructions. The body is 16 independent `v_fma_f32`, 4 `v_fma_f64` or 8
  * `v_rcp_f32`. The loop control follows the body (`tail`), precedes it (`head`, `head1` with one control op), sits
  * inside it (`mid`), gains independent `s_add` after the body (`add2`, `add4`, `add8`) or has the body unrolled twice.
  * `head1` and `tail1` count with a single `s_sub_u32`. The `ctl_f4_*` and `ctl_dfma{1,2,6}_tail` rows are further
  * loops of the same probe with 4 `v_fma_f32` and 1, 2 and 6 `v_fma_f64`.
  *
  * The `layout_*` rows come from the 2026-11-15 layout probe on the same card and toolchain at host load average 17 to
  * 21: 385 inline asm loops of 4, 8 or 16 `v_fma_f32`, 4 `v_fma_f64` or 8 `v_rcp_f32` with the loop control after the
  * body (`tail`), ahead of it (`head`) or interleaved as the compiler places it (`comp`), each at loop-top offsets of 0
  * to 124 bytes in 4-byte steps (`a<offset>`), timed as the `ctl_*` rows in two passes of opposite order that agree to
  * 0.33 cycles. The committed rows are its calibration and hold-out points. The 8-FMA and 4-DFMA register-operand loops
  * (`layout_f8_*`, `layout_d4v_*`) were held out of the front-end fit.
  *
  * The `probe_*` rows are inline asm loops from the 2026-12-24 wave probes on the Ryzen 9 7950X integrated GPU (ROCm
  * 7.1.1, median of 201 launches), 1 to 8 waves on one SIMD or 8 waves on each of 4; an `_a<offset>` suffix is the loop
  * top's place in its 64-byte line. `plans/static-pipeline.md` lists the probe measurements the model misses.
  *
  * The expected binding is the partition-local resource, the issue slots or a non-shared pipe, when the placement
  * leaves one wave set on a partition, or one wave on each active partition, and the case saturates it. A spread
  * placement with several waves per partition is `Path` when the case runs over 25 percent above the smallest cycles
  * per iteration the card reached with 1 to 32 resident warps, and otherwise the resource at that smallest value.
  *
  * The model matches an expected resource when that resource has the highest pressure of the block, at any level, and
  * matches `Path` when its own binding is `Path`, which needs every pressure below the saturation threshold.
  */
class HardwareValidationSuite extends Suite {
  import ProfileReport.Binding

  private val tolerance = 0.25

  private case class At(name: String, warps: Vec[Int])

  private case class Measured(
      kernel: String,
      warps: Int,
      cycles: Double,
      binding: Option[Binding],
      placement: Option[At] = None
  )

  private val oneSmsp   = At("one SMSP", Vec(1, 0, 0, 0))
  private val split2    = At("different SMSPs", Vec(1, 1, 0, 0))
  private val same2     = At("same SMSP", Vec(2, 0, 0, 0))
  private val same4     = At("same SMSP", Vec(4, 0, 0, 0))
  private val same8     = At("same SMSP", Vec(8, 0, 0, 0))
  private val slots4    = At("slots 0-3", Vec(1, 1, 1, 1))
  private val spread4   = At("slots 0,4,8,12", Vec(4, 0, 0, 0))
  private val oneSimd   = At("one SIMD", Vec(1, 0, 0, 0))
  private val sameSimd2 = At("same SIMD", Vec(2, 0, 0, 0))
  private val sameSimd4 = At("same SIMD", Vec(4, 0, 0, 0))
  private val sameSimd8 = At("same SIMD", Vec(8, 0, 0, 0))
  private val eachSimd1 = At("one per SIMD", Vec(1, 1, 1, 1))
  private val eachSimd2 = At("two per SIMD", Vec(2, 2, 2, 2))
  private val eachSimd4 = At("four per SIMD", Vec(4, 4, 4, 4))
  private val eachSimd8 = At("eight per SIMD", Vec(8, 8, 8, 8))

  private val sm89Shared: Long    = 101376L
  private val sm120Shared: Long   = 0L
  private val gfx1036Shared: Long = 65536L

  private val sm89Cases = Vec(
    Measured("chain_ffma", 1, 39.01, Some(Binding.Path)),
    Measured("chain_ffma", 4, 9.75, Some(Binding.Path)),
    Measured("chain_ffma", 16, 3.02, Some(Binding.Issue)),
    Measured("stream_ffma", 1, 34.01, Some(Binding.Path)),
    Measured("stream_ffma", 4, 8.50, Some(Binding.Path)),
    Measured("stream_ffma", 16, 5.75, Some(Binding.Issue)),
    Measured("stream_mufu", 1, 73.01, Some(Binding.Arithmetic(Pipe.Mufu))),
    Measured("stream_mufu", 4, 18.25, Some(Binding.Arithmetic(Pipe.Mufu))),
    Measured("stream_mufu", 16, 16.00, Some(Binding.Arithmetic(Pipe.Mufu))),
    Measured("stream_dfma", 1, 166.51, Some(Binding.Path)),
    Measured("stream_dfma", 4, 128.20, Some(Binding.Arithmetic(Pipe.Fp64))),
    Measured("stream_dfma", 16, 128.20, Some(Binding.Arithmetic(Pipe.Fp64))),
    Measured("mixed_ldg", 1, 78.23, Some(Binding.Path)),
    Measured("mixed_ldg", 4, 21.80, Some(Binding.Path)),
    Measured("mixed_ldg", 16, 8.00, Some(Binding.Loads)),
    Measured("reduce_tree", 1, 41.01, Some(Binding.Path)),
    Measured("reduce_tree", 4, 10.25, Some(Binding.Path)),
    Measured("reduce_tree", 16, 5.75, Some(Binding.Issue)),
    Measured("stream_ffma_1", 1, 27.02, Some(Binding.Path)),
    Measured("stream_ffma_1", 2, 13.51, Some(Binding.Path), Some(split2)),
    Measured("stream_ffma_1", 2, 16.01, Some(Binding.Path), Some(same2)),
    Measured("stream_ffma_1", 4, 6.76, Some(Binding.Path), Some(slots4)),
    Measured("stream_ffma_1", 4, 8.01, Some(Binding.Path), Some(spread4)),
    Measured("stream_ffma_8", 1, 27.02, Some(Binding.Path)),
    Measured("stream_ffma_8", 2, 13.51, Some(Binding.Path), Some(split2)),
    Measured("stream_ffma_8", 2, 16.01, Some(Binding.Path), Some(same2)),
    Measured("stream_ffma_8", 4, 6.76, Some(Binding.Path), Some(slots4)),
    Measured("stream_ffma_8", 4, 12.61, Some(Binding.Path), Some(spread4)),
    Measured("stream_ffma_64", 1, 81.05, Some(Binding.Path)),
    Measured("stream_dfma_1", 1, 61.02, Some(Binding.Path)),
    Measured("stream_dfma_1", 2, 30.51, Some(Binding.Path), Some(split2)),
    Measured("stream_dfma_1", 4, 19.01, Some(Binding.Arithmetic(Pipe.Fp64)), Some(slots4)),
    Measured("stream_dfma_1", 4, 19.01, Some(Binding.Arithmetic(Pipe.Fp64)), Some(spread4)),
    Measured("stream_dfma_8", 1, 188.03, Some(Binding.Arithmetic(Pipe.Fp64))),
    Measured("stream_dfma_8", 2, 152.02, Some(Binding.Arithmetic(Pipe.Fp64)), Some(split2)),
    Measured("stream_dfma_8", 4, 152.01, Some(Binding.Arithmetic(Pipe.Fp64)), Some(slots4)),
    Measured("stream_dfma_8", 4, 152.59, Some(Binding.Arithmetic(Pipe.Fp64)), Some(spread4)),
    Measured("stream_dfma_16", 1, 340.03, Some(Binding.Arithmetic(Pipe.Fp64))),
    Measured("stream_dfma_reg_1", 1, 65.07, Some(Binding.Path)),
    Measured("stream_dfma_reg_1", 2, 32.54, Some(Binding.Path), Some(split2)),
    Measured("stream_dfma_reg_1", 4, 17.28, Some(Binding.Arithmetic(Pipe.Fp64)), Some(slots4)),
    Measured("stream_dfma_reg_1", 4, 17.27, Some(Binding.Arithmetic(Pipe.Fp64)), Some(spread4)),
    Measured("stream_dfma_reg_8", 1, 166.08, Some(Binding.Path)),
    Measured("stream_dfma_reg_8", 2, 128.04, Some(Binding.Arithmetic(Pipe.Fp64)), Some(split2)),
    Measured("stream_dfma_reg_8", 4, 128.03, Some(Binding.Arithmetic(Pipe.Fp64)), Some(slots4)),
    Measured("stream_dfma_reg_8", 4, 128.22, Some(Binding.Arithmetic(Pipe.Fp64)), Some(spread4)),
    Measured("stream_dfma_reg_16", 1, 294.08, Some(Binding.Arithmetic(Pipe.Fp64))),
    Measured("chain_ffma_1", 1, 27.02, Some(Binding.Path)),
    Measured("chain_ffma_16", 1, 71.03, Some(Binding.Path)),
    Measured("chain_dfma_1", 1, 61.02, Some(Binding.Path)),
    Measured("chain_dfma_8", 1, 384.02, Some(Binding.Path)),
    Measured("chain_dfma_16", 1, 768.02, Some(Binding.Path)),
    Measured("stream_mufu_1", 1, 28.01, Some(Binding.Path)),
    Measured("stream_mufu_4", 1, 36.01, Some(Binding.Arithmetic(Pipe.Mufu))),
    Measured("stream_mufu_16", 1, 137.01, Some(Binding.Arithmetic(Pipe.Mufu))),
    Measured("stream_mufu_24", 1, 201.07, Some(Binding.Arithmetic(Pipe.Mufu))),
    Measured("stream_mufu_32", 1, 265.08, Some(Binding.Arithmetic(Pipe.Mufu))),
    Measured("stream_mufu_16_wide", 2, 128.43, Some(Binding.Arithmetic(Pipe.Mufu)), Some(same2)),
    Measured("stream_mufu_16_wide", 4, 128.04, Some(Binding.Arithmetic(Pipe.Mufu)), Some(same4)),
    Measured("stream_mufu_16_wide", 8, 128.01, Some(Binding.Arithmetic(Pipe.Mufu)), Some(same8)),
    Measured("stream_dfma_reg_2", 1, 81.01, Some(Binding.Path)),
    Measured("stream_dfma_reg_4", 1, 113.01, Some(Binding.Path)),
    Measured("loop_control", 1, 27.01, Some(Binding.Path)),
    Measured("layout_f12_o40", 1, 27.03, Some(Binding.Path)),
    Measured("layout_f12_o70", 1, 29.03, Some(Binding.Path)),
    Measured("layout_f12_hold8", 1, 34.03, Some(Binding.Path)),
    Measured("layout_f12_bra1", 1, 27.03, Some(Binding.Path)),
    Measured("layout_f1_o70", 1, 29.02, Some(Binding.Path)),
    Measured("layout_f1_o00", 1, 27.03, Some(Binding.Path)),
    Measured("layout_f8_o60", 1, 28.03, Some(Binding.Path)),
    Measured("chain_ffma_8", 1, 39.01, Some(Binding.Path)),
    Measured("chain_ffma_8", 4, 11.88, Some(Binding.Issue), Some(same4)),
    Measured("chain_ffma_8", 8, 11.08, Some(Binding.Issue), Some(same8)),
    Measured("stream_ffma_8_wide", 4, 12.91, Some(Binding.Path), Some(same4)),
    Measured("stream_ffma_8_wide", 8, 11.54, Some(Binding.Issue), Some(same8))
  )

  private val sm120Cases = Vec(
    Measured("loop_f1_p0", 1, 23.03, Some(Binding.Path), Some(oneSmsp)),
    Measured("loop_f12_p0", 1, 24.04, Some(Binding.Path), Some(oneSmsp)),
    Measured("loop_f12_p2", 1, 25.04, Some(Binding.Path), Some(oneSmsp)),
    Measured("chain_f16", 1, 71.03, Some(Binding.Path), Some(oneSmsp))
  )

  private val sm86Cases = Vec(
    Measured("loop_f12_p0", 1, 29.01, Some(Binding.Path), Some(oneSmsp)),
    Measured("loop_f12_p1", 1, 27.01, Some(Binding.Path), Some(oneSmsp)),
    Measured("loop_f12_p2", 1, 27.01, Some(Binding.Path), Some(oneSmsp)),
    Measured("loop_f12_p3", 1, 27.01, Some(Binding.Path), Some(oneSmsp)),
    Measured("loop_f12_p4", 1, 27.01, Some(Binding.Path), Some(oneSmsp)),
    Measured("loop_f12_p5", 1, 27.01, Some(Binding.Path), Some(oneSmsp)),
    Measured("loop_f16_p0", 1, 28.01, Some(Binding.Path), Some(oneSmsp)),
    Measured("loop_f16_p1", 1, 28.01, Some(Binding.Path), Some(oneSmsp)),
    Measured("loop_f16_p2", 1, 28.01, Some(Binding.Path), Some(oneSmsp)),
    Measured("loop_f16_p3", 1, 28.01, Some(Binding.Path), Some(oneSmsp)),
    Measured("loop_f16_p4", 1, 28.01, Some(Binding.Path), Some(oneSmsp)),
    Measured("loop_f16_p5", 1, 28.01, Some(Binding.Path), Some(oneSmsp)),
    Measured("loop_f1_p0", 1, 27.01, Some(Binding.Path), Some(oneSmsp)),
    Measured("loop_f1_p1", 1, 27.01, Some(Binding.Path), Some(oneSmsp)),
    Measured("loop_f1_p2", 1, 27.01, Some(Binding.Path), Some(oneSmsp)),
    Measured("loop_f1_p3", 1, 27.01, Some(Binding.Path), Some(oneSmsp)),
    Measured("loop_f1_p4", 1, 27.01, Some(Binding.Path), Some(oneSmsp)),
    Measured("loop_f1_p5", 1, 27.01, Some(Binding.Path), Some(oneSmsp)),
    Measured("loop_f32_p0", 1, 46.01, Some(Binding.Path), Some(oneSmsp)),
    Measured("loop_f32_p1", 1, 44.01, Some(Binding.Path), Some(oneSmsp)),
    Measured("loop_f32_p2", 1, 44.01, Some(Binding.Path), Some(oneSmsp)),
    Measured("loop_f32_p3", 1, 44.01, Some(Binding.Path), Some(oneSmsp)),
    Measured("loop_f32_p4", 1, 44.01, Some(Binding.Path), Some(oneSmsp)),
    Measured("loop_f32_p5", 1, 44.01, Some(Binding.Path), Some(oneSmsp))
  )

  private val gfx1036WaveFinishes: Map[String, Vec[Vec[Double]]] = Map(
    "stream_dfma_16_wide" -> Vec(
      Vec(255.95),
      Vec(271.91, 512.01),
      Vec(272.77, 529.20, 784.64, 1024.18),
      Vec(275.21, 534.74, 793.83, 1050.97, 1305.88, 1560.22, 1812.16, 2048.47)
    ),
    "stream_mufu_16_wide" -> Vec(
      Vec(93.00),
      Vec(96.00, 142.56),
      Vec(96.10, 144.47, 216.17, 274.18),
      Vec(96.36, 145.06, 216.88, 277.04, 342.99, 405.82, 470.04, 531.29)
    )
  )

  private def onOneSimd(kernel: String, at: At, binding: Binding): Measured = {
    val waves  = at.warps.sum
    val finish = gfx1036WaveFinishes(kernel).find(_.size == waves).getOrElse(fail(s"no $waves waves of $kernel"))
    Measured(kernel, waves, finish.max / waves, Some(binding), Some(at))
  }

  private val gfx1036Cases = Vec(
    Measured("chain_ffma", 1, 32.00, Some(Binding.Path)),
    Measured("chain_ffma", 2, 16.00, Some(Binding.Path)),
    Measured("chain_ffma", 16, 3.98, None),
    Measured("stream_ffma", 1, 26.00, Some(Binding.Path)),
    Measured("stream_ffma", 2, 13.00, Some(Binding.Path)),
    Measured("stream_ffma", 16, 5.16, Some(Binding.Issue)),
    Measured("stream_mufu", 1, 31.00, Some(Binding.Path)),
    Measured("stream_mufu", 2, 15.50, Some(Binding.Path)),
    Measured("stream_dfma", 1, 69.01, Some(Binding.Arithmetic(Pipe.Fp64))),
    Measured("stream_dfma", 2, 34.50, Some(Binding.Arithmetic(Pipe.Fp64))),
    Measured("mixed_ldg", 1, 79.50, Some(Binding.Path)),
    Measured("mixed_ldg", 2, 39.60, Some(Binding.Path)),
    Measured("mixed_ldg", 16, 5.49, Some(Binding.Issue)),
    Measured("reduce_tree", 1, 25.01, Some(Binding.Path)),
    Measured("reduce_tree", 2, 12.50, Some(Binding.Path)),
    Measured("stream_mufu", 4, 8.80, Some(Binding.Arithmetic(Pipe.Mufu))),
    Measured("stream_mufu", 8, 8.42, Some(Binding.Arithmetic(Pipe.Mufu))),
    Measured("stream_mufu", 16, 8.21, Some(Binding.Arithmetic(Pipe.Mufu))),
    Measured("stream_dfma", 4, 32.94, Some(Binding.Arithmetic(Pipe.Fp64))),
    Measured("stream_dfma", 8, 32.51, Some(Binding.Arithmetic(Pipe.Fp64))),
    Measured("stream_dfma", 16, 32.26, Some(Binding.Arithmetic(Pipe.Fp64))),
    Measured("stream_ffma_1", 1, 13.01, Some(Binding.Path)),
    Measured("stream_ffma_8", 1, 22.00, Some(Binding.Path)),
    Measured("stream_ffma_8", 4, 6.20, Some(Binding.Path)),
    Measured("stream_ffma_8", 8, 4.30, Some(Binding.Issue)),
    Measured("stream_ffma_8", 16, 4.11, Some(Binding.Issue)),
    Measured("stream_ffma_64", 1, 50.00, Some(Binding.Path)),
    Measured("chain_ffma_1", 1, 13.01, Some(Binding.Path)),
    Measured("chain_ffma_64", 1, 169.50, Some(Binding.Path)),
    Measured("stream_mufu_1", 1, 11.00, Some(Binding.Path)),
    Measured("stream_mufu_8", 1, 31.00, Some(Binding.Path)),
    Measured("stream_mufu_16", 1, 46.50, Some(Binding.Path)),
    Measured("stream_dfma_1", 1, 11.02, Some(Binding.Path)),
    Measured("stream_dfma_4", 1, 39.52, Some(Binding.Path)),
    Measured("stream_dfma_16", 1, 127.98, Some(Binding.Arithmetic(Pipe.Fp64))),
    onOneSimd("stream_dfma_16_wide", oneSimd, Binding.Arithmetic(Pipe.Fp64)),
    onOneSimd("stream_dfma_16_wide", sameSimd2, Binding.Arithmetic(Pipe.Fp64)),
    onOneSimd("stream_dfma_16_wide", sameSimd4, Binding.Arithmetic(Pipe.Fp64)),
    Measured("stream_dfma_16_wide", 4, 63.99, Some(Binding.Arithmetic(Pipe.Fp64)), Some(eachSimd1)),
    Measured("stream_dfma_16_wide", 8, 63.81, Some(Binding.Arithmetic(Pipe.Fp64)), Some(eachSimd2)),
    Measured("stream_dfma_16_wide", 16, 60.62, Some(Binding.Arithmetic(Pipe.Fp64)), Some(eachSimd4)),
    Measured("stream_dfma_rate", 1, 63.99, Some(Binding.Arithmetic(Pipe.Fp64)), Some(oneSimd)),
    onOneSimd("stream_mufu_16_wide", oneSimd, Binding.Path),
    onOneSimd("stream_mufu_16_wide", sameSimd2, Binding.Arithmetic(Pipe.Mufu)),
    onOneSimd("stream_mufu_16_wide", sameSimd4, Binding.Arithmetic(Pipe.Mufu)),
    onOneSimd("stream_mufu_16_wide", sameSimd8, Binding.Arithmetic(Pipe.Mufu)),
    Measured("stream_mufu_16_wide", 4, 23.25, Some(Binding.Path), Some(eachSimd1)),
    Measured("stream_mufu_16_wide", 8, 17.84, Some(Binding.Arithmetic(Pipe.Mufu)), Some(eachSimd2)),
    Measured("stream_mufu_16_wide", 16, 16.97, Some(Binding.Arithmetic(Pipe.Mufu)), Some(eachSimd4)),
    Measured("stream_mufu_16_wide", 32, 16.45, Some(Binding.Arithmetic(Pipe.Mufu)), Some(eachSimd8)),
    Measured("stream_ffma_8_wide", 4, 10.69, Some(Binding.Issue), Some(sameSimd4)),
    Measured("stream_ffma_8_wide", 8, 10.35, Some(Binding.Issue), Some(sameSimd8)),
    Measured("ctl_f16_tail", 1, 52.00, Some(Binding.Path), Some(oneSimd)),
    Measured("ctl_f16_head", 1, 40.01, Some(Binding.Path), Some(oneSimd)),
    Measured("ctl_f16_head1", 1, 39.99, Some(Binding.Path), Some(oneSimd)),
    Measured("ctl_f16_tail1", 1, 50.00, Some(Binding.Path), Some(oneSimd)),
    Measured("ctl_f16_tail_add2", 1, 54.00, Some(Binding.Path), Some(oneSimd)),
    Measured("ctl_f16_tail_add8", 1, 60.00, Some(Binding.Path), Some(oneSimd)),
    Measured("ctl_f16_mid", 1, 51.01, Some(Binding.Path), Some(oneSimd)),
    Measured("ctl_f16_unroll2", 1, 68.00, Some(Binding.Path), Some(oneSimd)),
    Measured("ctl_dfma4_tail", 1, 67.01, None, Some(oneSimd)),
    Measured("ctl_dfma4_head", 1, 63.91, None, Some(oneSimd)),
    Measured("ctl_dfma4_tail_add4", 1, 71.01, None, Some(oneSimd)),
    Measured("ctl_dfma4_unroll2", 1, 138.00, None, Some(oneSimd)),
    Measured("ctl_mufu8_tail", 1, 50.00, None, Some(oneSimd)),
    Measured("ctl_mufu8_head", 1, 41.00, None, Some(oneSimd)),
    Measured("ctl_f4_tail", 1, 29.01, Some(Binding.Path), Some(oneSimd)),
    Measured("ctl_f4_head", 1, 21.01, Some(Binding.Path), Some(oneSimd)),
    Measured("ctl_dfma1_tail", 1, 22.01, None, Some(oneSimd)),
    Measured("ctl_dfma2_tail", 1, 37.01, None, Some(oneSimd)),
    Measured("ctl_dfma6_tail", 1, 97.01, None, Some(oneSimd)),
    Measured("layout_f4_tail_a24", 1, 41.00, Some(Binding.Path), Some(oneSimd)),
    Measured("layout_f4_head_a24", 1, 36.99, Some(Binding.Path), Some(oneSimd)),
    Measured("layout_f8_head_a0", 1, 39.98, Some(Binding.Path), Some(oneSimd)),
    Measured("layout_f8_head_a48", 1, 35.00, Some(Binding.Path), Some(oneSimd)),
    Measured("layout_f16_comp_a0", 1, 44.01, Some(Binding.Path), Some(oneSimd)),
    Measured("layout_d4_head_a32", 1, 70.00, None, Some(oneSimd)),
    Measured("layout_m8_head_a28", 1, 54.99, None, Some(oneSimd)),
    Measured("layout_f8_comp_a20", 1, 41.99, Some(Binding.Path), Some(oneSimd)),
    Measured("layout_f8_tail_a40", 1, 45.34, Some(Binding.Path), Some(oneSimd)),
    Measured("layout_d4v_head_a24", 1, 63.91, None, Some(oneSimd)),
    Measured("layout_d4v_tail_a8", 1, 67.01, None, Some(oneSimd)),
    Measured("layout_f16_tail_a60", 1, 55.47, Some(Binding.Path), Some(oneSimd)),
    Measured("layout_m8_tail_a40", 1, 62.00, None, Some(oneSimd)),
    Measured("probe_branch_a56", 1, 34.03, None, Some(oneSimd)),
    Measured("probe_ffma4_a0", 1, 25.03, None, Some(oneSimd)),
    Measured("probe_ffma4_a0", 8, 5.95, None, Some(sameSimd8)),
    Measured("probe_ffma4_a32", 1, 37.19, None, Some(oneSimd)),
    Measured("probe_ffma8_a0", 1, 40.01, None, Some(oneSimd)),
    Measured("probe_ffma8_a0", 8, 10.42, None, Some(sameSimd8)),
    Measured("probe_ffma8_a0", 32, 4.06, None, Some(eachSimd8)),
    Measured("probe_ffma8_a56", 1, 42.53, None, Some(oneSimd)),
    Measured("probe_ffma8_a56", 8, 12.03, None, Some(sameSimd8)),
    Measured("probe_ffma64", 1, 96.01, None, Some(oneSimd)),
    Measured("probe_ffma64", 2, 72.79, None, Some(sameSimd2)),
    Measured("probe_ffma64", 8, 66.72, None, Some(sameSimd8)),
    Measured("probe_chain", 1, 108.01, None, Some(oneSimd)),
    Measured("probe_chain", 4, 27.04, None, Some(sameSimd4))
  )

  private val gfx1036LoadLoopCycles: Vec[(String, Int, Vec[(Int, Double)])] = Vec(
    ("global_load_dword", 32, Vec((1, 174.43), (2, 87.29), (4, 80.02), (8, 72.10), (16, 68.00))),
    ("global_load_dword", 64, Vec((1, 230.46), (2, 172.78), (4, 148.71), (8, 138.43), (16, 133.09))),
    ("ds_read_b32", 32, Vec((1, 129.00), (2, 65.03), (4, 65.01), (8, 65.13), (16, 65.04))),
    ("ds_read_b32", 64, Vec((1, 193.00), (2, 145.03), (4, 138.45), (8, 133.47), (16, 130.74)))
  )

  private def branchBytes(architecture: Architecture): Long =
    if architecture == Architecture.sm89 || architecture == Architecture.sm120 || architecture == Architecture.sm86 then
      16L
    else 4L

  /** Lanes of a wave: 64 on GCN, 32 on RDNA and SASS. */
  private def wave(architecture: Architecture): Int = if architecture == Architecture.gfx906 then 64 else 32

  private def analysed(
      architecture: Architecture,
      rows: Vec[Row],
      warps: Int,
      shared: Long,
      placement: Option[PipelineSimulator.Placement]
  ): PipelineSimulator.Block =
    HardwareLoops.stream(
      rows,
      warps,
      shared,
      branchBytes(architecture),
      wave(architecture)
    ).flatMap(BlockAnalysis.of(_, architecture, placement)).fold(
      fail(_),
      _.regions.find(_.kind == BlockAnalysis.Kind.Loop).map(_.status) match {
        case Some(BlockAnalysis.Status.Executed(timing)) => timing.block
        case Some(BlockAnalysis.Status.Withheld(why))    => fail(s"analysis withheld: $why")
        case other                                       => fail(s"no executed loop: $other")
      }
    )

  private def assertWithin(modelled: Double, measured: Double): Unit =
    assert(
      math.abs(modelled - measured) <= tolerance * measured,
      f"modelled $modelled%.2f against measured $measured%.2f cycles per iteration"
    )

  private def measured(cases: Map[String, Double]): Vec[Measured] =
    Vec.from(cases.toVector.sortBy(_._1).map((name, cycles) => Measured(name, 1, cycles, None, Some(oneSimd))))

  private def assertBinding(block: PipelineSimulator.Block, expected: Binding): Unit = {
    val leading = block.pressure.maxBy(_._2)
    val actual  = if expected == Binding.Path then block.binding else leading._1
    assertEquals(actual, expected, f"pressure ${leading._2}%.3f on ${leading._1}, model binding ${block.binding}")
  }

  private def variableLatency(row: Row): Boolean = row.schedule match {
    case Schedule.Encoded(_, barrier, _, _) => barrier.nonEmpty
    case _                                  => false
  }

  private def tableLatency(architecture: Architecture, row: Row): Architecture.Sourced[Int] = {
    def whole(latency: Architecture.Sourced[Double]) =
      Architecture.Sourced(math.round(latency.value).toInt, latency.source)
    val table = for {
      sm       <- NvidiaLatency.sm(architecture)
      producer <- NvidiaLatency.producer(row.text)
      latency  <- NvidiaLatency.measured(sm, producer).map(whole(_)).orElse(NvidiaLatency.fixed(sm, producer))
    } yield latency
    table.getOrElse(row.schedule match {
      case Schedule.Encoded(_, write, _, _) if write.nonEmpty && row.text.startsWith("LDG") =>
        architecture.latency.l1.fold(fail("no l1 latency"))(l1 =>
          Architecture.Sourced(math.round(l1.value).toInt, l1.source)
        )
      case schedule =>
        Architecture.Sourced(
          schedule.plannedCycles,
          Architecture.Source.Inherited("compiler encoding", "the compiler's encoded issue stalls")
        )
    })
  }

  private def traffic(architecture: Architecture, row: Row): PipelineSimulator.Traffic =
    if (HardwareLoops.loads(row))
      PipelineSimulator.Traffic(sectors = 128.0 / architecture.global.sectorBytes.value, loads = 1.0)
    else PipelineSimulator.Traffic.none

  private def simulated(
      architecture: Architecture,
      rows: Vec[Row],
      warps: Int,
      placement: Option[PipelineSimulator.Placement]
  ): PipelineSimulator.Block = {
    val ops = rows.zipWithIndex.map { case (row, index) =>
      PipelineSimulator.Op(
        row.pipe,
        wave(architecture),
        row.reads,
        row.writes,
        tableLatency(architecture, row),
        1,
        traffic = traffic(architecture, row),
        backEdge = index == rows.size - 1,
        rate = NvidiaLatency.operandRate(architecture, row.text)
      )
    }
    PipelineSimulator.simulate(
      architecture,
      Some(Occupancy(1, warps, architecture.limits.subgroups.value, Map.empty)),
      PipelineSimulator.Stream.repeat(ops),
      placement
    )
  }

  private def finishes(rows: Vec[Row], waves: Int): Vec[Double] = {
    val trips = 256
    val floor = Architecture.Sourced(1, Architecture.Source.Estimate("the planned issue cycles"))
    val ops   = rows.zipWithIndex.map { (row, index) =>
      PipelineSimulator.Op(
        row.pipe,
        wave(Architecture.gfx1036),
        row.reads,
        row.writes,
        row.pipe.flatMap(Architecture.gfx1036.pipeLatency.get).getOrElse(floor),
        1,
        backEdge = index == rows.size - 1
      )
    }
    val placed = PipelineSimulator.Placement(Vec(waves, 0, 0, 0))
    val block  = PipelineSimulator.simulate(
      Architecture.gfx1036,
      None,
      PipelineSimulator.Stream.once(Vec.fill(trips)(ops).flatten),
      Some(placed)
    )
    Vec.tabulate(waves)(w => block.entries.filter(_.warp == w).map(_.retire).max.toDouble / trips)
  }

  private def register(
      architecture: Architecture,
      loops: Map[String, Vec[Row]],
      cases: Vec[Measured],
      shared: Long
  ): Unit = cases.foreach { measured =>
    val rows      = loops(measured.kernel)
    val placement = measured.placement.map(at => PipelineSimulator.Placement(at.warps))
    val name      = s"${architecture.name} ${measured.kernel} with ${measured.warps} warps per workgroup" +
      measured.placement.fold("")(at => s" (${at.name})")
    val direct = rows.exists(variableLatency(_))
    test(s"$name: compiled loop cycles per iteration within 25 percent") {
      assertWithin(analysed(architecture, rows, measured.warps, shared, placement).cyclesPerIteration, measured.cycles)
    }
    measured.binding.foreach { expected =>
      test(s"$name: compiled loop binding") {
        assertBinding(analysed(architecture, rows, measured.warps, shared, placement), expected)
      }
    }
    if direct then {
      test(s"$name: table latency cycles per iteration within 25 percent") {
        assertWithin(simulated(architecture, rows, measured.warps, placement).cyclesPerIteration, measured.cycles)
      }
      measured.binding.foreach { expected =>
        test(s"$name: table latency binding") {
          assertBinding(simulated(architecture, rows, measured.warps, placement), expected)
        }
      }
    }
  }

  private def expectationsFollowRule(architecture: Architecture, cases: Vec[Measured]): Unit =
    test(s"${architecture.name} spread bindings follow the 25 percent rule") {
      val broken = cases.groupBy(_.kernel).values.flatMap { rows =>
        val floor = rows.minBy(_.cycles)
        floor.binding.filter(_ != Binding.Path).fold(Vec.empty[Measured]) { saturated =>
          rows.filter { row =>
            val spread   = row.placement.exists(at => at.warps.count(_ > 0) > 1 && at.warps.max > 1)
            val expected =
              if !spread then row.binding.getOrElse(Binding.Path)
              else if (row.cycles > floor.cycles * (1 + tolerance)) Binding.Path
              else saturated
            row.binding.exists(_ != expected)
          }
        }
      }
      assert(broken.isEmpty, broken.map(row => s"${row.kernel} with ${row.warps} warps").mkString(", "))
    }

  register(Architecture.sm89, HardwareLoops.sm89, sm89Cases, sm89Shared)
  register(Architecture.sm86, HardwareLoopsSm86.rows, sm86Cases, 0L)
  register(Architecture.sm120, HardwareLoops.sm120, sm120Cases, sm120Shared)
  register(Architecture.gfx1036, HardwareLoops.gfx1036, gfx1036Cases, gfx1036Shared)
  register(Architecture.gfx906, HardwareLoops.gfx906, measured(HardwareLoopsAmd.gfx906Cases), 0L)
  register(Architecture.gfx1012, HardwareLoops.gfx1012, measured(HardwareLoopsAmd.gfx1012Cases), 0L)
  register(Architecture.gfx1103, HardwareLoopsAmdZ16.gfx1103, measured(HardwareLoopsAmdZ16.gfx1103Cases), 0L)
  register(Architecture.gfx1034, HardwareLoopsAmdZ16.gfx1034, measured(HardwareLoopsAmdZ16.gfx1034Cases), 0L)
  register(Architecture.gfx1150, HardwareLoops.gfx1150, measured(HardwareLoopsGfx1150.cases), 0L)
  expectationsFollowRule(Architecture.sm89, sm89Cases)
  expectationsFollowRule(Architecture.gfx1036, gfx1036Cases)

  gfx1036LoadLoopCycles.foreach { (load, lanes, runs) =>
    runs.foreach { (waves, cycles) =>
      test(s"gfx1036 wave$lanes $load loop with $waves waves on one SIMD within 25 percent") {
        val block = HardwareLoops
          .stream(HardwareLoops.gfx1036Loads(load), waves, gfx1036Shared, branchBytes(Architecture.gfx1036), lanes)
          .flatMap(BlockAnalysis.of(_, Architecture.gfx1036, Some(PipelineSimulator.Placement(Vec(waves, 0, 0, 0)))))
          .fold(
            fail(_),
            _.regions.find(_.kind == BlockAnalysis.Kind.Loop).map(_.status) match {
              case Some(BlockAnalysis.Status.Executed(timing)) => timing.block
              case other                                       => fail(s"no executed loop: $other")
            }
          )
        assertWithin(block.cyclesPerIteration, cycles)
        if (lanes == 64 && waves >= 4)
          assertBinding(block, if load.startsWith("ds") then Binding.Shared else Binding.LoadStore)
      }
    }
  }

  gfx1036WaveFinishes.toVector.sortBy(_._1).foreach { (kernel, runs) =>
    runs.filter(_.size > 1).foreach { measured =>
      test(s"gfx1036 $kernel: ${measured.size} waves on one SIMD finish in age order at the measured ratio") {
        val modelled = finishes(HardwareLoops.gfx1036(kernel), measured.size)
        val shown    = modelled.map(cycles => f"$cycles%.2f").mkString(", ")
        assertEquals(modelled, modelled.sorted, shown)
        for {
          older   <- measured.indices
          younger <- measured.indices if measured(younger) > 1.05 * measured(older)
        }
          assert(modelled(younger) > modelled(older), shown)
        val expected = measured.last / measured.head
        val ratio    = modelled.last / modelled.head
        assert(math.abs(ratio - expected) <= tolerance * expected, f"ratio $ratio%.3f against $expected%.3f: $shown")
      }
    }
  }

  test("gfx906 loop rows are within 2.5 cycles per trip of the model") {
    val placement = PipelineSimulator.Placement(oneSimd.warps)
    val failures  = HardwareLoopsAmd.gfx906Cases.toVector.sortBy(_._1).flatMap { case (name, cycles) =>
      val modelled =
        analysed(Architecture.gfx906, HardwareLoops.gfx906(name), 1, 0L, Some(placement)).cyclesPerIteration
      Option.when(math.abs(modelled - cycles) > 2.5)(f"$name modelled $modelled%.2f measured $cycles%.2f")
    }
    assertEquals(HardwareLoopsAmd.gfx906Cases.size, 147)
    assert(failures.isEmpty, failures.take(10).mkString("; "))
  }

  test("sm89 straight-line probe rows agree with their own issue intervals") {
    val control = HardwareQueue.sm89.find(row => row.name == "ctl").get
    assertEquals(control.cycles, 31.0)
    HardwareQueue.sm89.groupBy(row => (row.name, row.warps)).foreach { (_, rows) =>
      val low  = rows.minBy(_.n)
      val high = rows.maxBy(_.n)
      if (high.n != low.n)
        assertEqualsDouble(
          (high.cycles - low.cycles) / (high.n - low.n),
          HardwareQueue.slope(low.name, low.warps),
          1e-9
        )
    }
  }

  test("sm89 MUFU issues back to back at the blocking interval without a queue") {
    val measured   = HardwareQueue.slope("mufu", 1)
    val rate       = Architecture.sm89.throughput.rate(Pipe.Mufu).value
    val partitions = Architecture.sm89.limits.partitions.value
    assertEquals(measured, math.ceil(32.0 * partitions / rate))
    assertEquals(Architecture.sm89.pipeQueue.get(Pipe.Mufu), None)
  }

  test("sm89 FP64 issues back to back at the probed interval for one warp") {
    val model = math.ceil(32.0 / Architecture.sm89.throughput.rate(Pipe.Fp64).value)
    assertEquals(HardwareQueue.slope("dmul", 1), 19.0)
    assertEquals(HardwareQueue.slope("dadd", 1), 19.0)
    assertEquals(HardwareQueue.slope("dmul", 1), model)
  }

  test("sm89 FP64 issues at twice the probed interval for two warps") {
    val model = math.ceil(64.0 / Architecture.sm89.throughput.rate(Pipe.Fp64).value)
    assertEquals(HardwareQueue.slope("dmul", 2), 38.0)
    assertEquals(HardwareQueue.slope("dadd", 2), 38.0)
    assertEquals(HardwareQueue.slope("dmul", 2), model)
  }
}
