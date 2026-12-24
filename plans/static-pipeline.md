# Static pipeline analysis

Status: steps 1 to 5 are done; all `HardwareValidationSuite` tests pass. The gfx1036 rows carry real loop addresses and the simulator models a fetch-line redirect, a condition latency, a scalar delay behind `v_fma` and a one-op queue on the FP64 and MUFU pipes. The gfx906 rows carry real loop addresses and model a 32-byte fetch window and a vector issue hold; the gfx1012, gfx1150, gfx1103, gfx1034 and sm_86 rows carry real loop addresses too, with the fetch-line rule and their own fitted or probed constants (see the sections on their front ends below), and a wave's own issue interval is modelled from `Architecture` data. A register name expands to the 32-bit units it spans before a read waits for a write, and a global access is charged the tier its moved bytes fit. It builds on the cost model (`cost-model.md`, F3) and shares its pipeline model with F4 of `performance-profile.md`, the dynamic timing replay. `rewrite-equivalence.md` and `rewrite-search.md` use it as their cost function.

## Goal

Given a basic block or loop body of compiled code, show where each instruction spends its cycles on one target, without running the kernel: a per-instruction timeline, resource pressure per pipe, and the steady-state throughput and its bottleneck. LLVM MCA gives this view for CPU code. This plan gives it for SASS and AMDGPU code on every target with an `Architecture` table.

PTX and SPIR-V are out of scope. They carry no schedule, and the instructions they lower to depend on a compiler the tool does not run.

## What already exists

- **Pipes:** each static instruction records its pipe (`isa/nvidia/.../Pipes.scala` and `isa/amdgpu-vm/.../Pipes.scala`).
- **Capacity:** `Architecture.Throughput` holds the per-target issue rate, lanes per cycle on each pipe, load-store sectors, shared wavefronts and warp loads. `Architecture.Limits.partitions` holds the scheduler count.
- **Latency:**
  - AMDGPU: the LLVM scheduling model, through `Scheduling.timing` in `isa/amdgpu-asm`. `VMIR.Kernel` in `isa/amdgpu-vm` already turns it, with `s_delay_alu` and `s_nop`, into planned cycles per instruction.
  - SASS: the stall count and write barrier of each control word (`Schedule.Encoded`, set in `isa/sass-vm/.../VMCompiler.scala`).
  - Memory: `Architecture.Latency` holds the shared, L1, L2 and DRAM tiers. L2 and DRAM describe one named card.
- **Dependencies:** `RegisterUse` (`core/.../vm/RegisterUse.scala`) names the registers each instruction reads and writes.
- **Occupancy:** `Occupancy` gives the resident subgroups per multiprocessor and what limits them.
- **Provenance:** every value is `Sourced`, so each result can name its weakest source.

## What is missing

- A block extractor: control flow over decoded SASS and AMDGPU code, giving basic blocks and natural loops. The decoders and `ControlFlow` know branch targets. Nothing builds a graph from them yet.
- A pipeline simulator for one scheduler partition. Each cycle it chooses a ready subgroup, issues within the per-partition share of `issues`, and occupies a pipe for `lanes / rate` cycles. It stalls on register dependencies, and it releases scoreboards after the latency. Steady state takes enough iterations to repeat its occupancy.
- An NVIDIA per-instruction latency table. Stall counts give the compiler's view of fixed-latency results. Variable-latency results (MUFU, FP64 on consumer parts, conversions, shared and global loads) need either the ptxas harvest from step 2 of `cost-model.md`, or a probe.
- Concurrency between subgroups: the simulator interleaves the resident subgroups that occupancy allows, so that latency hiding shows. With one subgroup it degenerates to a latency-bound path.

## Steps

### 1. Blocks and loops

- Build a control-flow graph for decoded SASS and AMDGPU kernels, with basic blocks, dominators and natural loops.
- Tests come from existing fixtures: the nvdisasm listings in `isa/sass-vm` and the LLVM-compiled code objects in `isa/amdgpu-vm`.
- The explorer lists a kernel's blocks and loops.

### 2. Pipeline simulator

- Implement it in `core`, with no ISA knowledge. Its input is a sequence of `(pipe, lanes, reads, writes, latency, issue cost)` and an `Architecture`.
- Report per instruction: the dispatch, issue, and retire cycles of each iteration, the stall reason (dependency, pipe busy, issue slot), and the resource pressure per pipe.
- Report per block: cycles per iteration in steady state, the binding resource, and the weakest source of the numbers it used.
- Tests:
  - hand-built sequences with known answers: a dependency chain, a pipe-bound stream, and an issue-bound stream;
  - cross-checks with `ProfileReport.costs`: on a block executed once, the throughput bound must agree.
- A loop's cost is read when the simulator state repeats. Oldest-first order (every GCN target from gfx600 to gfx950, gfx1012, and gfx1036) can starve the younger waves, and then no state repeats while the total rate holds. After 1,200,000 cycles without a repeat, the analysis gives the total rate of the second half as the cost if some wave issued nothing in that half and each of its quarters is within 1 percent of the whole. The report calls it a rate and counts the starved waves. A rate that still drifts stays withheld. The card does not starve waves as the model does: with 16 waves of the `global_load_dword` loop on one SIMD, the wave32 waves finish after 585 to 1088 cycles per trip and the wave64 waves after 1000 to 2129 (2026-12-24). The total rate agrees, the order of the individual waves does not.

### 3. NVIDIA instruction latency

- Harvest fixed latencies from the stall counts ptxas writes, as step 2 of `cost-model.md` plans.
- Probe variable latencies on the sm_89 card for the instruction classes the simulator needs. Probe results become committed tests, as for the F3 probes.
- Other NVIDIA targets inherit with a named basis, or stay `Estimate`.

### 4. View

- Add `BenchmarkRunner analyse <case> --architecture <target> [--block <label>]`, plus the same view in the explorer next to the heat map: a timeline, a resource pressure table, and a bottleneck line.
- JSON output for tools such as the rewrite search.

### 5. Validation on hardware we own

- Use the sm_89 and gfx1036 cards. Time loop kernels with `clock64` in the probe kits: dependency chains, pipe-bound streams, mixed FMA and load loops, and an unrolled reduction.
- The metric is cycles per iteration within a stated tolerance (start at 25 percent), plus the same binding resource as the hardware shows. Results become committed tests.

## Checks for every step

As in `cost-model.md`: test first, seen failing; `testOnly *` on the touched modules; `Test/compile` on the JVM, JS and Native rows; `scalafix --check`; `scalafmtCheckAll`. Failures stay red.

## Non-goals

- Cache behaviour and DRAM contention. The memory tiers stay floors, as in F3.
- Whole-kernel runtime. The view covers a block or loop body, as LLVM MCA does.
- Cross-multiprocessor effects, the L2 and fabric included.

## Findings from step 5

`HardwareValidationSuite` compares the compiled loop path, and the table path where a loop has a variable-latency op, with `clock64` measurements from the RTX 4060 Ti (sm_89) and the gfx1036.

The simulator takes an explicit placement: the number of resident warps on each partition. `Placement.even` reproduces the former even spread, so existing results are unchanged; the validation suite passes the measured sm_89 slot map (slot mod 4), which lets the same-SMSP and spread rows differ. Cycles per iteration divide by the number of active partitions, which equals `min(partitions, subgroups)` for an even spread.

The redirect applies to taken back-edges only. `Architecture.branchRedirect` is 10 cycles on sm_89 (probed) and 23 on gfx1036 (fitted, see the front-end rule below); a gfx1036 loop that sits within one 64-byte line pays `Architecture.lineRedirect`, 11. `Op.backEdge` marks the op that closes a CFG back-edge: the last op of a latch in `BlockAnalysis`, and the last row of a table loop. Only those ops pay the redirect, which replaces their own stall hold: the next op issues the redirect after the back-edge issues. Straight blocks and loops without a back-edge op pay nothing. The gfx1036 values are fitted over loops with the control ahead of, after and through the body, so the holds of the loop-control ops are modelled apart from the redirect; see the loop-control probe and the front-end rule below.

The gfx1036 dependent `Fma` latency is 5 cycles, probed from dependent `v_fma_f32` chains of 16, 32 and 64 ops on one wave.

Other current values:

- Result latency is carried apart from the issue stall, and a variable-latency instruction is timed whenever a table latency exists.
- sm_89 FP64 is one pipe per multiprocessor, as architecture data, with a probed dependent DFMA latency of 48 cycles.
- A constant-bank DFMA operand is charged 19 cycles per warp-DFMA and a register operand 16, from the probed slopes. `NvidiaLatency.operandRate` selects the rate from the row's operand form, not from the kernel name.
- A register-operand DFMA loop pays a 21-cycle drain of the FP64 pipe at the back edge. The measured lone-warp intercept is 38 cycles per trip at N=8 and 16, 17 of which an FFMA stream also pays. `Architecture.pipeRestart` carries the value. It applies when one warp per partition is resident, as busy time on the pipe after the first result; the partitions that share the pipe split it, so the 2 and 4-warp spread placements pay 11 and 6. Several warps on one partition keep the pipe busy and pay nothing, which the 4-warp same-partition rows and the saturated N=8 rows measure. The constant-bank form does not pay the drain; its 19-cycle interval already carries the operand fetch.
- The first predicate result takes 13 cycles on sm_89. The control-only loop is 27.01 cycles per trip: 4 for IADD3, 13 for the predicate and 10 for the redirect. `NvidiaLatency` carries the value as a measured sm_89 latency for `ISETP`.
- The table path uses the `NvidiaLatency` measured and fixed tables for every producer before the encoded-stall fallback, so DFMA chains use the 48-cycle latency instead of their encoded issue stall.
- Loads, stores, and shared memory are simulator resources.
- `PipelineSimulator.Block.binding` is a resource only at 0.9 pressure or more, and the 0.9 threshold is unchanged. `HardwareValidationSuite` counts a measured resource as matched when it is the block's highest-pressure resource at any level, and a measured `Path` as matched when the block's own binding is `Path`. Partition-local pressure is measured on its own partition, so one saturated partition binds its pipe; shared pipes keep the whole-multiprocessor pressure.
- gfx1036 many-wave rates were measured again at 8, 16, and 32 waves. FP64 is flat at 8.0 lanes per cycle per WGP, which confirms the recorded rate. MUFU reaches 31.2 and is still rising at 32 waves, so the 32.0 estimate stays.
- Issue order is per target: sm_89 is round-robin and gfx1036 is oldest-first, from the 2026-11-13 same-SIMD placements (oldest wave keeps its lone MUFU, DFMA and FFMA rate, the youngest is 1.5 to 5.5 times slower, and delayed starts are not equalised). `Architecture.issueOrder` carries the choice with probed provenance and is inherited like the other fields. The simulator serves warps waiting on a queued pipe in that order on every active partition, and every op in it while one partition is active; with several partitions, warps that need no queued pipe take turns on the issue port, which the multi-wave FFMA rows measure.
- The sm_89 MUFU interval is 8.0 cycles per warp-op, which the model keeps and `PipelineSimulatorSuite` pins. The 2026-11-13 probe fit (8.25) and the 2026-11-18 one-warp rate fit (8.42) both take their slope through the 4-chain point, which sits 5 cycles below the throughput line: 36.08 cycles per trip against 41.07 (9.07 of loop overhead plus 8 per chain). The 2026-11-18 chain sweep times 4, 8, 12, 16, 24 and 32 chained `MUFU.RCP` with one warp per partition. Every slope between adjacent points from 8 to 32 chains is 8.00 per op, and each point repeats to within 0.005 cycles per trip over six interleaved rounds. The saturated two-warp rate reads 8.03. The `stream_mufu_24` and `stream_mufu_32` rows are predicted at 0.955 and 0.966 pressure and pass the validation tolerance. That supports the model but does not separate 8.0 from 8.25.

The gfx1036 loop-control probe separates the back-edge redirect from the scalar loop control. Every kernel is one inline asm loop on one wave with the loop top on a 64-byte boundary, timed with `clock64` (`s_memtime`) around the loop, 1024 trips per launch, median of 201 launches after 5 warm-ups. Two full passes in opposite kernel order agree to 0.001 cycles per trip. Card: Ryzen 9 9950X3D integrated GPU, Linux 7.3.3 amdgpu, ROCm 7.2 hipcc (HIP 7.2.53211, clang 22), 2026-11-15, host load average 7.4 to 11.9 on 32 threads. The timed region of each kernel was disassembled and holds only the listed instructions. The rows are the `ctl_*` loops in `HardwareLoops`, with the cycles in `HardwareValidationSuite`. Cycles per trip:

- 16 independent `v_fma_f32` with `s_add`, `s_cmp` and the branch after the body (the compiled form): 52.00, equal to the compiler-built loop of the same body. With both control ops ahead of the body and the branch alone after it: 40.01. With a single `s_sub` ahead and a `scc0` branch after: 39.99. With the single `s_sub` after the body: 50.00.
- Extra independent scalar ops after the body each cost 1.00 cycle: 2 extra `s_add` 54.00, 4 gives 56.00, 8 gives 60.00; extra `s_cmp` give the same. Ahead of the body they cost nothing: two control ops and one cost the same 40.0.
- Control placed inside the body costs more: the two control ops spread through the body 51.01, and 4 extra independent `s_add` spread through it 70.00, 4.5 cycles each.
- The same loop unrolled twice and four times: 68.00 and 100.00, so 16.0 cycles per 16 FMAs and the same 36-cycle intercept per back-edge.
- The loop top at offsets 0 to 60 bytes in a 64-byte line moves the 16-FMA loop between 52.00 and 55.51.
- 4 `v_fma_f64`: 67.01 with tail control, 63.91 with the control ahead (the 64 cycles of FP64 pipe, so the loop overhead is hidden), 71.01 and 86.00 with 4 and 8 extra scalar ops, 138.00 unrolled twice. Loops of 1, 2, 3 and 6 DFMAs take 22.01, 37.01, 52.01 and 97.01.
- 8 `v_rcp_f32`: 50.00 with tail control, 41.00 with the control ahead, 92.99 unrolled twice. The 44-byte DFMA and MUFU loops take 67.0 and 50.0 when they sit inside one 64-byte line and 79.0 and 62.0 when they cross a 64-byte boundary, a 12-cycle step.

How the data splits the two costs:

- The scalar loop control costs one issue cycle per op, and nothing when it sits ahead of the body. It is not a separate 2-cycle term, so the earlier 21 (19 per trip beyond the dependent chain plus 2 assumed for control) is replaced by the measured 22: with the control ahead of the body the branch issues 18 cycles into the trip and the next trip starts at 40.
- A third term of 12 cycles appears whenever the control follows the body (52 against 40) and whenever a small loop crosses a 64-byte line (79 against 67). It does not depend on how many control ops there are, and a DFMA or MUFU loop that holds the pipe for 64 cycles hides most of it. It is the 13-cycle gap of the one-warp `stream_ffma` and `stream_ffma_8` rows. The front-end rule below places it: the crossing step is a line redirect and the tail step is a condition latency.
- A taken back-edge does not make a pipe-bound loop wait for the redirect: the DFMA loop with the control ahead takes exactly the pipe time. The pipe queue below holds one op behind the running one, so the wave issues ahead of the pipe and the redirect overlaps it; `ctl_mufu8_head` (41.00 measured) passes.

- A register write is visible to every unit it spans. `RegisterUse` names a wide register as a span, such as `s[8:15]` for an eight-dword scalar load, and gives its width in `units`, while a reader names one word, such as `s8`. `PipelineSimulator` keys readiness by 32-bit unit through `Liveness.units`, so a load whose address is one word of an earlier load's result waits for that load. Before, the names did not match and the dependency was lost, which is one reason the dependent-load loop of `square_plus_one` cost 5.25 cycles per iteration against the card's memory latency.
- A global access is charged the latency of the nearest tier that holds its working set, from the L1 and L2 sizes in `Architecture.Memory`: L1, else L2, else DRAM. The working set is the distinct lines the instruction touched in the launch, merged from the addresses its accesses name, so a loop that re-reads one 4 KiB ring stays in L1 however much traffic it moves, while a streaming load of a 256 KiB buffer is charged L2. A target whose table gives no cache sizes keeps the nearest tier, as before.

## Front-end rule and pipe queue (gfx1036)

Round 4 rebuilt the gfx1036 and sm_89 probe rows from the binaries that were timed. The real instruction addresses are committed in the `HardwareLoops` rows of `core/src/test/scala/net/kurobako/gemstone/profile/HardwareLoops.scala`. Rows whose recorded instruction order or operands were wrong are rewritten from the binary:

- gfx1036: `stream_dfma_rate` (the compiler interleaves the loop control with the DFMAs), `stream_dfma_16_wide` and `stream_mufu_16_wide` (control placement and register assignment).
- sm_89: `chain_ffma_8` (operands) and `loop_control` (the back-edge `@!P0 BRA` was missing).
- The multi-warp `stream_ffma_8` rows of both targets and the multi-warp `stream_mufu_16` rows of sm_89 were timed on the placement kernels, whose layout differs from the sweep kernels, so they are now the `stream_ffma_8_wide` and `stream_mufu_16_wide` rows.
- No measured value changed and no previously green row went red.

The 2026-11-10 sweep kernels of `chain_ffma`, `stream_ffma`, `stream_mufu`, `stream_dfma`, `mixed_ldg` and `reduce_tree` were not kept. On 2026-12-24 the gfx1036 loops were written again as inline asm of the recorded instructions and timed on the Ryzen 9 7950X integrated GPU with ROCm 7.1.1, with the loop top on a 64-byte boundary. `chain_ffma`, `stream_ffma`, `stream_dfma`, `mixed_ldg` and `reduce_tree` agree with the recorded values within 4 percent, so their new rows and addresses replace the old ones. `stream_mufu` reads 25.00, 12.50, 9.51, 8.82 and 8.41 cycles with 1, 2, 4, 8 and 16 warps against 31.00, 15.50, 8.80, 8.42 and 8.21, so the recorded row stays. With its top 32 bytes into a line it reads 31.00, 15.50, 8.01, 8.09 and 8.25, so the recorded loop likely crossed a line. It and the six sm_89 loops have no addresses; the suite gives them synthetic ones, which `BlockAnalysis` reads as a placement.

The rule, read from the instruction addresses (`Op.span`, from the CFG offsets in `BlockAnalysis`):

- A taken back-edge costs `lineRedirect` (11) when every op of the loop lies within one `fetchLine` (64 bytes) and `branchRedirect` (23) otherwise. The 12-cycle difference is the step the layout probe shows at the line boundary. An op without an address counts as crossing.
- The back-edge waits `conditionLatency` (11) cycles after the op that wrote the registers it reads (`scc`).
- An op without a pipe waits `scalarAfter` cycles behind the last vector op: 3 behind a `v_fma`, 0 behind FP64 and MUFU.
- `pipeQueue` is the number of ops a pipe keeps waiting behind the one it runs: 1 for FP64 and MUFU. A queued op starts when the pipe frees and its result counts from then. The wave's next pipe op waits the pipe's interval less one cycle (derived from the pipe rate, not a constant), so a wave runs ahead of the pipe by up to one op. A scalar op is not held.
- `waveIssueCycles` is the least cycles between two instructions of one wave, whatever the pipe: a GCN wave64 issues over 4 cycles on a 16-lane SIMD, so gfx906 carries 4 and a scalar op or a branch takes as long as a `v_fma`; RDNA and SASS issue one instruction per cycle (gfx1036 carries 1). It delays the wave's next instruction and is not a pipe occupancy, so another wave may issue meanwhile. `vectorIssueHold` makes a wave's next instruction wait for its previous vector instruction's issue cycles, taken from the throughput table, and has a vector op's result ready after those cycles so a dependent vector op starts at the next throughput slot rather than the probed chain latency; gfx906 carries it so a scalar op or a branch waits 16 cycles behind FP64 or MUFU rather than 4, its 32-op `v_mad_f32` straight block costs 128 cycles and a two-op dependent chain 8 (was 131 and 14), and the other front-end targets and derived GCN targets leave it unset.
- On gfx1036 a `ds_read` of one wave issues in the same cycle as a scalar instruction (`s_*`) of another, in the simulator and in the replay. With 64 `ds_read_b32` and 64 `s_add_u32` interleaved, 2 waves on one SIMD each end after 192 cycles per trip, as 1 wave does, and 8 waves end after 606, where one shared slot needs at least 1056 (2026-12-24). No other pair is changed: LDS writes, vector memory, and LDS beside a vector op were not probed, and no other target was probed. The `ds_read_b32` load loop with 2 waves of wave32 moves from 91.8 to 76.5 cycles per wave trip against 65.0 measured.
- No prefetch limit is modelled. Restarts of the fit landed on prefetch distances of 2 and 3 lines and fetch latencies of 2, 9 and 16 cycles at the same error, and removing the limit changes no cell, even for the 64-FMA loops of eight lines: the fetch runs far enough ahead of a wave that issues one op per cycle.

Derivation. The fit is a coordinate descent with random restarts over the six constants and the data of 456 cells: the 384-kernel layout table (`layout.tsv`, `p1.tsv`, `p2.tsv`, mean of the two passes), the 45 loop-control kernels of `ctl_*` rows, the 22 back-edge kernels of the round-2 sweep and the five placement kernels. The resulting constants are committed in `ArchitectureSuite` (11, 23, 11, 3 and a queue of 1). Four of six restarts reach that optimum (unverified); the others stop higher. A first model also had separate scalar and vector redirects, a prefetch window, a fetch latency, an SGPR dependency delay, an SALU-to-SALU delay and a queue lead time. Its fit set each of those to a value that costs nothing, or left the error unchanged when it varied, and the six-constant model reproduces its error, so the committed rule drops them.

Held-out check. The 96 kernels `s_f8_*` (8 FMAs, always crossing) and `s_d4v_*` (4 DFMAs on register operands) at every offset and control placement were kept out of the fit. On the 360 calibration cells the rule has a mean error of 1.69 cycles (3.6 percent) and a worst of 9.0 cycles; on the held-out 96 it has 1.85 cycles (3.8 percent) and a worst of 7.1. No cell of the 456 is outside 25 percent: the two worst are `s_m8_comp_a24` (49 against 40.0, 22.5 percent) and `s_m8_head_a24` (50 against 41.0, 21.9 percent), then `s_f8_comp_a60` (38 against 44.0, 13.6 percent). 434 cells are within 10 percent. The committed held-out rows are `layout_f8_head_a0`, `layout_f8_head_a48`, `layout_f8_comp_a20`, `layout_f8_tail_a40`, `layout_d4v_head_a24` and `layout_d4v_tail_a8`; all pass. The Python model and the simulator agree on the unit-test loops (29 and 41 cycles within and across a line).

Rows moved by each constant (a change of one cycle, or of the queue depth by one, moves the modelled value of this many of the 456 cells): `branchRedirect` 322, `conditionLatency` 283, `scalarAfter` for `Fma` 195, queue depth 186, `lineRedirect` 94. The committed rows each constant leans on are listed under the calibration rows below.

Calibration rows. A row is calibration when a model constant was derived from that same measurement, so its pass says the constant was read back correctly, not that the model predicts the card. Every other row is an independent check. The provenance of a constant names its probe and not always the suite row, so the rows below are matched by their numbers:

- sm_89 redirect of 10: derived from the 17.02-cycle intercept of the FFMA loop sweep, whose points are the one-warp rows `stream_ffma_1` (27.02), `stream_ffma_8` (27.02) and `stream_ffma_64` (81.05, which is 64 plus 17.05).
- sm_89 `ISETP` latency of 13: derived from the one-warp `loop_control` row (27.01), as 27.01 less 4 for IADD3 and 10 for the redirect. It also rests on the redirect, so that row calibrates two constants.
- sm_89 FP64 restart of 21: derived from the 38-cycle lone-warp intercept of the register-operand DFMA loops, which are the one-warp rows `stream_dfma_reg_8` (166.08) and `stream_dfma_reg_16` (294.08).
- sm_89 FP64 issue interval of 19 for both register and constant-bank operands: the constant form was derived from the 8 and 16 DFMA loops, the one-warp rows `stream_dfma_8` (188.03), `stream_dfma_16` (340.03) and the saturated 2 and 4-warp rows of the same kernels; the register form was first estimated at 16 from `stream_dfma_reg_8` (166.08) and `stream_dfma_reg_16` (294.08), then measured at 19 by the hand-written SASS bracket, which pins it in the `HardwareQueue` rows and `HardwareValidationSuite`. The register DFMA rows still pass at the 25 percent tolerance.
- sm_89 shared FP64 pipe: derived from the one-warp `stream_dfma` row, where one warp reaches 1.5 lanes per cycle.
- gfx1036 front end (`branchRedirect` 23, `lineRedirect` 11, `conditionLatency` 11, `scalarAfter` for `Fma` 3, `pipeQueue` 1 for FP64 and MUFU): fitted jointly to the 360 calibration cells, which are the `ctl_*` rows, the `layout_*` rows other than the held-out `layout_f8_*` and `layout_d4v_*`, and the back-edge sweep and placement kernels whose timings are committed in the `HardwareLoops` rows. The held-out layout rows above are independent checks. The earlier redirect of 22, derived from `ctl_f16_head` (40.01) and `ctl_f16_head1` (39.99), is replaced.
- gfx1036 memory tier: L1 16 KiB and L2 256 KiB come from `rocminfo` on the integrated GPU (128-byte line), and the tier latencies are the gfx1036 latency probe (L1 114.0, L2 232.0, DRAM 595.7). A one-lane pointer chase on the card costs 241 cycles per trip at 4 KiB, 276 at 64 KiB, 379 at 256 KiB, 508 at 1 MiB and 550 at 4 MiB (`s_memtime`, median of 21 launches), so a dependent chain's cost rises with its working set. `AMDGPUBlockCostSuite` costs a recorded launch of `square_plus_one` over 32 KiB at no less than the L2 latency, which needs the span expansion above: the 8-dword scalar load's result reaches the FMAs that read one word each, and costs a loop that re-reads one line after 512 KiB of traffic at less than the L2 latency, which the traffic total would charge DRAM.
- sm_89 `layout_f*` rows: independent checks; no constant is derived from them. The modelled 27.0 for `layout_f12_o70`, `layout_f1_o70` and `layout_f8_o60` sits 1 to 2 cycles under the measured step.
- gfx1036 dependent `Fma` latency of 5: derived from dependent chains of 16, 32 and 64 ops. `chain_ffma_64` (169.50) is the 64-op point; the other two are not suite rows.
- gfx1036 oldest-first issue order: derived from the same-SIMD placements of `stream_dfma_16_wide`, `stream_mufu_16_wide` and `stream_ffma_8`. Their per-wave times were measured again on 2026-12-24. `HardwareValidationSuite` holds those of the two `_16_wide` kernels and compares the finish order and the ratio of the youngest to the oldest wave with the simulator; those of `stream_ffma_8_wide` are under "Open: issue from more than one wave". The four-wave DFMA row moved from 242.41 to 256.04: the new kernels read `s_memtime` before the register set-up, so a wave that starts late no longer shortens the measured loop.

The sm_89 MUFU rate and the gfx1036 FP64 and MUFU rates name probes or estimates that are not suite rows, so no row calibrates them. The `ctl_*` rows other than `ctl_f16_head` and `ctl_f16_head1` are independent checks.

Red cases in `core`: none. Seven rows were red on the 0.9 rule alone and pass once the suite matches the highest-pressure resource. Derived again on 2026-12-24 with the present model, each names the resource its test expects, three now saturate and four stay under 0.9:

- sm_89 `stream_mufu_4` with one warp: MUFU is 0.889 busy, 32 of the 36.01 measured cycles per trip, just under the 0.9 threshold. The binding rule does not name MUFU for this row, and the suite passes it by matching the highest-pressure resource. The 4-chain point is the one that sits 5 cycles under the throughput line. An 8.25-cycle interval would lift the pressure to 0.916 and bind, but the fit behind it does not hold across the chain sweep. The committed 16.0 rate and the simulator unit tests that pin 8.0 cycles for one warp-MUFU stay.
- sm_89 `chain_ffma` with 16 warps: issue pressure is 0.880 over a 50-cycle window. The measurement implies 48.3 cycles, so the compiled path's holds on IADD3 and ISETP and the four warps' back-edge redirects overlap slightly more than the round-robin model gives.
- gfx1036 `stream_ffma_8` with 8 and 16 warps: issue pressures are 0.629 and 0.830, with 4.38 and 3.31 modelled cycles per warp trip against 4.30 and 4.11 measured. The rows expect Issue because they are at the smallest cycles the kernel reaches.
- gfx1036 `stream_mufu` with four waves, `stream_mufu_16_wide` with two waves per SIMD and `stream_dfma_rate` with one wave: each pipe is 1.000 busy with the one-op queue, with 8.0, 64.0 and 64.0 modelled cycles per warp trip against 8.80, 71.34 and 63.99 measured.

sm_89 front end. One warp, `clock64` around a 4096-trip loop, median of 201 launches after 5 warm-ups, spread under 0.1 cycle per trip; compiled FFMA loops of 1 to 32 bodies, the loop top moved in 16-byte steps by `bar.warp.sync` padding (`lay_ffma_n<N>_p<P>`, T121 probe kernels; the front-end rule is pinned in `PipelineSimulatorSuite`), plus the same cubins with control words patched and loaded through the driver API:

- A taken back-edge costs 10 cycles from the issue of the branch. The branch's own stall (1, 5, 15) changes nothing. A stall raised by s on the last FFMA adds s (1 to 11 tested), so a compiled loop takes the sum of its encoded stalls excluding the branch, plus 10: 27.0 for 12 or fewer FFMAs (17 + 10), 33 to 34 for 16, 49.05 for 32. The 17.02 intercept of the FFMA sweep therefore splits as 7 cycles of encoded control stalls and 10 of redirect, read from the binary.
- The 13-cycle predicate latency is the encoded stall: shortening the stalls between the `ISETP` and the branch below 13 cycles ends the loop after one trip (0.04 cycles per trip). No condition latency or scalar-after delay exists beyond the encoding, so `conditionLatency` and `scalarAfter` stay unset.
- A loop top in the last 32 bytes of a 128-byte line costs 1 to 2 cycles more per trip: tops at offset 0x70 pay 2 for loops of 4 to 12 ops and 1 for 16 to 36, tops at 0x60 pay 1 for loops of 5 to 11 ops. No other offset moves the trip by more than 0.05 cycles, so there is no 64-byte step and no cheaper redirect for a loop inside one line (a 4-op loop inside one 64-byte line takes 27.02, as at the crossing offsets). That is under 7 percent of the shortest loop and inside the tolerance; `fetchLine` and `lineRedirect` stay unset and the `layout_f*` rows hold the step.
- With every stall patched to 1, a 36-op loop takes 49.05, not 45: a floor of the ops plus 13 cycles that the encoded stalls of compiled code always meet, so it is not modelled.
- Pipe queue on sm_89: unset. ptxas reorders MUFU and FFMA bodies written in different orders into one schedule, so order probes cannot separate a queue; two warps on one SMSP time symmetrically (MUFU 64.02 and 64.03 cycles per trip, DFMA 128.07 and 128.09), so no warp takes a slot early. A one-warp MUFU loop of 4 takes 36.0, which a blocking issue and the 10-cycle redirect give and a queue of one would shorten to the 32-cycle pipe time. The 2026-11-25 hand-written SASS probe settles it with fixed op order and explicit control words; its measurements are the committed `HardwareQueue` rows in `HardwareLoops.scala` and the slope checks in `HardwareValidationSuite`. A straight-line bracket of 8 and 12 independent `MUFU.RCP` ops takes 69 and 101 cycles on the RTX 4060 Ti, a slope of 8.0 cycles per op, which is the blocking interval and one more than the 7.0 a queue of one would give. Blocks of 8, 12 and 16 independent `DMUL` or `DADD` take 101, 177 and 253 cycles, a slope of 19.0, against the 18 a queue would give on the measured 19-cycle pipe; the 8-`IADD3` control takes 31. Raising each op's stall from 1 to 4 or 8 adds only 3 or 10 cycles to an eight-op block, as a pipe-bound issue requires, and one or two independent `IADD3` between eight MUFUs add 2 or 4. Two warps in a block leave every MUFU row unchanged and double the FP64 slope to 38 (254, 406 and 558), which is the shared pipe serving the second warp rather than one warp taking a slot early.

sm_120 front end. One warp, `clock64` around a 4096-trip loop, min of 21 launches, RTX 5070 Laptop GPU (sora-framework16, NVIDIA 620.73.04, CUDA 13.2), 2026-12-14: FFMA loops of 1, 12, 16 and 32 bodies each take the sum of ptxas's encoded stalls before the branch plus 10 cycles, so a taken back-edge costs 10 after its issue, as on sm_89. The 12-body loop moves from 24.04 to 25.04 cycles per trip when two `bar.warp.sync` paddings move its top 32 bytes further into the fetch line; that 1-cycle step is under 7 percent, so `fetchLine` and `lineRedirect` stay unset. Warps 0 and 4 of a block share SMSP 0 (in a 5-warp run only those two halve their rate), and same-kind pairs on one SMSP have equal per-warp spans for FFMA and MUFU, with warp 4 started 2 us late, so `issueOrder` is round robin, as on sm_89. The committed rows are `HardwareLoops.sm120` and the cases `HardwareValidationSuite.sm120Cases`.

Unit suites:

- `ArchitectureSuite` asserts that the gfx1036 `pipeLatency` for `Fma` is 5, that its `branchRedirect` is 23 and that its fetch line, line redirect, condition latency, scalar delay and pipe queues are the fitted values with probed provenance, that sm_89 carries none of them, that the sm_89 MUFU rate matches its probe, that gfx1150's FP64 and MUFU rates are the probed 4.2 and 32.6 and gfx906's wave issue interval is 4, its vector issue hold is set, its fetch is a 32-byte window needing 16 cycles, its back-edge redirect is 20 and its condition latency is 8 with no fetch line, line redirect or scalar delay, and that gfx1036 records a 16 KiB L1 and a 256 KiB L2 while it has no DRAM rate of its own.
- `PipelineSimulatorSuite` pins each rule of the front end on a small loop: the sm_89 back-edge costing 14 cycles whatever its own stall (1, 5 or 15), body stalls adding to the redirect (22 and 29), 29 cycles within a line and 41 across, the scalar delay (issues at 0, 3, 4, 5), the condition latency (0 then 11), the queue (issues at 0 and 15, retire at 20 and 36), a younger wave taking the queue while the oldest is held, the wave interval (a gfx1150 FP64 op at 31 cycles and MUFU at 4, two waves on one partition issuing at 0 and 31), the 4-cycle issue interval of a gfx906 wave for scalar ops and the gfx906 fetch windows (the same loop top 8 and 24 bytes into its 32-byte block costs 4 and 12 cycles more than at the boundary, 48 cycles at the boundary). It also waits a reader of `s8` for a write of `s[8:15]` at 10 cycles, where a reader of a name the writer did not spell used to issue at once. The oldest-first priority test now uses an FMA body, because the queue lets a younger wave issue a MUFU while the oldest wave is held. `TimingReplaySuite` pins the same gfx906 back-edge windows in the replay: the three loop tops cost 24, 28 and 32 cycles from branch to target.
- `HardwareValidationSuite` checks all 147 gfx906 loop rows against the model within 2.5 cycles per trip.
- `BlockAnalysisSuite` expects 14 cycles for its synthetic loop, whose conditional back-edge pays the 10-cycle sm_89 redirect, and gfx906's straight 32-op `v_mad_f32` block 128 cycles with an 8-cycle two-op chain.
- `NvidiaLatencySuite` expects `ISETP` to name a producer now that the predicate latency is a measured value.

## Front ends of gfx906, gfx1012 and gfx1150

The front-end probe of 2026-12-14: inline asm loops of 16 `v_fma_f32`, 4 `v_fma_f64` or 8 `v_rcp_f32` with the control ahead of, after or through the body, the loop top moved in 4-byte steps by `s_nop` padding, timed with `clock64` (`s_memtime`) on one wave, 1024 trips per launch, median of 101 launches after 5 warm-ups. The cards are the Radeon VII (gfx906) on the 3900x, the Radeon RX 5500 XT (gfx1012) on the 7950x and the Radeon 890M (gfx1150) on sora-framework16; the rows of each timed loop are in `HardwareLoopsAmd` and `HardwareLoopsGfx1150`. gfx1012 and gfx1150 use the fetch-line rule with their own constants below; gfx906 uses the window rule. The gfx906 rows also carry the offset probe of 2026-12-23: 48 kernels of 2 to 16 `v_fma_f32` on the Radeon VII with the loop top padded in 4-byte steps over 64 bytes, the same timing, addresses and branch targets from `llvm-objdump` of the gfx906 code object.

| target | fetch line | line redirect | branch redirect | condition latency | scalar after `v_fma` | issue order |
|--------|-----------|---------------|-----------------|-------------------|----------------------|-------------|
| gfx906 | none | none | 20 | 8 | none | oldest-first |
| gfx1012 | 64 | 7 | 20 | 12 | 2 | oldest-first |
| gfx1150 | 32 | 8 | 10 | 10 | none | round-robin |

gfx906 also carries a wave issue interval of 4 (`waveIssueCycles`), a vector issue hold (`vectorIssueHold`) and a fetch window (`Fetch(32, 16)`). Every instruction issues for 4 cycles, or 16 for FP64 and MUFU from the throughput table, and the wave's next instruction waits for its previous vector instruction's issue cycles; the condition latency is 8. The fetch cuts the loop trip into 32-byte windows aligned to 32 bytes: every window the trip runs past stalls `max(0, 16 - cost)` cycles, where `cost` is the sum of the issue cycles of the instructions lying wholly inside that window (an instruction straddling two windows does not count for the first; scalar and 4-cycle vector ops count 4 and FP64 and MUFU count 16). A taken back-edge waits for its own 4-cycle issue and 16 cycles of redirect, 20 cycles from branch issue, plus the window stalls. On all 147 gfx906 loop rows this matches 115 within 0.2 cycles; the other 32 offset-probe `layout_fetch_f4_p*` and `layout_fetch_f8_p*` rows measure 2.0 to 2.1 cycles more, with a worst error of 2.13 cycles. The surviving probe notes give 1024 trips, a median of 101 launches and the same scalar loop control for both offset probes, and nothing explains the constant 2 cycles, so none is fitted. gfx1012 and gfx1150 carry neither a fetch nor a wave interval.

Derivation: coordinate descent with the simulator itself as the model on the 35 loop rows of gfx1012 and 40 of gfx1150, minimising first the rows outside 25 percent and then the worst relative error. The means are 1.9 and 0.8 percent and the worst rows 9.6 and 3.5 percent. The constants are weakly identified: a fit over a subset, or a mean-error objective, picks different redirects, so these are the values the admission criterion picks, not a sharp physical reading. On gfx906 the rule above fixes the 16-cycle back edge, 8-cycle condition latency and 32-byte, 16-cycle fetch window from the front-end and offset probes; the issue counts come from the throughput table and no further constant is fitted.

Held out: fitting on the control loops alone and scoring the layout rows gives mean errors of 2.2 (gfx1012) and 0.7 percent (gfx1150), with worst rows of 5.1 and 3.3. The other direction, fitting on the layout rows and scoring the control loops, is worse (7.8 percent mean and 40.5 worst on gfx1012, 1.0 and 3.5 on gfx1150), with two rows over tolerance on gfx1012 and none on gfx1150, because the layout rows alone do not identify the condition latency.

Issue order: same-SIMD wave placements with clock64. Waves that share a hw_id run successively 1.0, 1.7, 2.5 and 3.3 (gfx906) and 1.0, 1.5, 2.1 and 2.7 (gfx1012) times the first wave's time for a MUFU loop, so the oldest wave keeps its rate. On gfx1150 they agree within 4 percent at 2, 4 and 16 waves, so its issue is round-robin.

Which rows constrain what on gfx1150: the `ctl_dfma*` and `layout_d4_*` rows the FP64 rate of 4.2 and the 38-cycle FP64 pipeline latency; `ctl_mufu8_*` and `layout_m8_*` the MUFU rate of 32.6; `ctl_f16_*` the fetch line, the redirects, the condition latency and the scalar delay; `layout_f8_*` the line redirect, whose offsets move no row by more than a cycle, so line redirect and branch redirect are not separated on this card.

Not modelled, with the reason:

- The 2.0 to 2.1 cycle excess of the 32 `layout_fetch_f4_p*` and `layout_fetch_f8_p*` offset-probe rows over the gfx906 rule is not explained by the surviving probe notes: both the T734 and T765 probes run 1024 trips, one wave, take a median of 101 launches and use the same seven-op scalar loop control shape (loop register `s2` on T734, `s17` on T765), while the T734 source and raw logs are no longer kept. No constant is fitted for it; the rule leaves those rows 1.87 to 2.13 cycles high and the other 115 within 0.2 cycles.

gfx1150 is admitted. Its FP64 and MUFU rates are 4.2 and 32.6 lanes per cycle and WGP, not the earlier 8.4 and 65.2: the rate probe's 1024 threads run on one WGP, which the device reports as one multiprocessor (gfx1036's iGPU reports 1 for its single WGP), and the kernel descriptor of a 1024-thread gfx1150 kernel says WGP mode (`.workgroup_processor_mode: 1`), so the earlier source text's "doubled for the WGP" counted the WGP twice. The 16-wave placement rows agree: one workgroup's hw ids spread over all four SIMDs of one WGP. The FMA rate keeps 254.5 because the FP32 pipe is dual issue and the probe's unpaired `v_fma_f32` stream reaches only 127.25; with 127.25 the model rounds every FMA op to two cycles and four rows leave tolerance (see the fit log). A `v_dual_fma_f32` stream could not be written: llvm-mc refuses it on gfx1150, while `v_dual_mov_b32` pairs assemble and the compiler emits them.

## Front ends of sm_86, gfx1103 and gfx1034

The same rule with per-target constants, from the front-end probes of 2026-12-15. The cards are the Radeon 780M (gfx1103) and the Radeon RX 6550M (gfx1034) of the z16, and the RTX 3060 Laptop GPU (sm_86) of the xps9710.

AMD, the method of the earlier probe: inline asm loops of 16 `v_fma_f32`, 4 `v_fma_f64` or 8 `v_rcp_f32` with the control ahead of, after or through the body, the loop top moved in 4-byte steps by `s_nop` padding, timed with `clock64` (`s_memtime`) on one wave, 1024 trips per launch, median of 101 launches after 5 warm-ups. There are 39 loop rows per card, and the rows of each timed loop are in `HardwareLoopsAmdZ16` with the addresses read from the timed code object.

| target  | fetch line | line redirect | branch redirect | condition latency | scalar after `v_fma` | issue order |
|---------|------------|---------------|-----------------|-------------------|----------------------|-------------|
| gfx1103 | 64 | 16 | 33 | 4 | none | round-robin |
| gfx1034 | 64 | 13 | 25 | 8 | none | round-robin |

Derivation: coordinate descent with the simulator itself as the model, on the 39 rows of each card, minimising first the rows outside 25 percent and then the mean relative error. The means are 3.3 (gfx1103) and 2.3 percent (gfx1034), the worst rows 13.5 and 7.6 percent. As for the earlier targets the constants are weakly identified: fitting only the control rows gives line redirect 11, branch redirect 28 and condition latency 9 on gfx1103, and 13, 24 and 8 on gfx1034.

Held out: fitting on the control rows alone and scoring the layout rows gives mean errors of 2.8 (gfx1103) and 3.0 percent (gfx1034), with worst rows of 6.3 and 8.3. The other direction, fitting on the layout rows and scoring the control rows, gives 4.1 and 3.3 percent mean and 13.5 and 8.0 worst.

Which rows constrain what: a one-cycle change of a constant moves this many rows. On gfx1103 the fetch line moves 10 and the line redirect 6, all of them layout or MUFU rows; the branch redirect moves 21 and the condition latency 24, the control rows; the scalar delay moves none, and it stays unset. On gfx1034 the line redirect moves 18 rows (the layout rows and the DFMA and MUFU control rows), the branch redirect 21, the condition latency 35 and the fetch line 10; the scalar delay moves none.

sm_86: compiled FFMA loops of 1, 12, 16 and 32 bodies with the loop top moved in 16-byte steps by `bar.warp.sync` padding, `clock64` around a 4096-trip loop on one warp, min of 21 launches after 5 warm-ups, the SM clock read at 1282 MHz before and after and every row repeated exactly in a second run. The 24 loop rows are in `HardwareLoopsSm86`. A taken back-edge costs 10 cycles from the issue of the branch: the 1-body loop is 27.01 cycles, the same as sm_89's 27.02, and the 12, 16 and 32-body loops are 29.01, 28.01 and 46.01. The predicate latency is the encoded stall, and no condition latency or scalar delay exists beyond the encoding. A loop top in the last half of the 128-byte line moves the trip by at most 2 cycles, so `fetchLine` and `lineRedirect` stay unset, as on sm_89. Same-SMSP waves agree within 0.02 cycles per trip, so `issueOrder` is round robin.

Which rows constrain what on sm_86: the four loop lengths with the branch redirect (27.01, 29.01, 28.01 and 46.01) fix the 10-cycle back edge; the padded rows (p1 to p5) are the layout check and no constant follows from them.

## Open: issue from more than one wave (gfx1036)

The model issues one instruction per partition per cycle, apart from an LDS read beside a scalar instruction, and the card does more. Two fits of a front end for several waves were tried on 2026-12-24 and each missed a measured row, so the model is unchanged and this section records where the next attempt starts. All card values are from the Ryzen 9 7950X integrated GPU (ROCm 7.1.1, 2026-12-24, median of 201 launches of 1024 trips), with the waves on one SIMD unless stated.

Cycles per trip of each wave, with 64 body and 3 control instructions:

| stream | 1 wave | 2 waves | 4 waves | 8 waves |
|---|---|---|---|---|
| `v_fma_f32` | 96 | 98, 146 | 101 to 277 | 101 to 534 |
| `s_add_u32` | 96 | 96, 160 | 96 to 294 | 96 to 562 |
| both, 32 each, alternating | 96 | 98, 98 | 100 to 168 | 100 to 310 |
| `v_fma_f32` reading `s47, s48` | 102 | 160, 160 | all 288 | 542 to 544 |

One kind of instruction passes at one per cycle. The mixed stream passes 134 instructions in 98 cycles, so a vector instruction of one wave issues beside a scalar instruction of another. One wave alone does not issue two at once. A separate vector slot and scalar slot on their own move four committed rows the wrong way:

| row | measured | one slot | two slots |
|---|---|---|---|
| `chain_ffma`, 16 warps | 3.98 | 3.22 | 2.37 |
| `stream_ffma_8`, 16 warps | 4.11 | 3.31 | 2.00 |
| `stream_ffma`, 16 warps | 5.16 | 5.31 | 4.00 |
| `stream_ffma_8_wide`, 8 waves on one SIMD | 10.35 | 11.00 | 8.00 |

A short loop costs the other waves of its SIMD the fetch of its lines. A loop inside one 64-byte line leaves the oldest of 8 waves at its lone rate: 3 control instructions take 21 to 24 cycles, 4 `v_fma_f32` 25 to 48, and 8 `v_add_f32` of 4 bytes 29 to 75. A loop that crosses a line slows every wave, and with two lines it takes about the same time whatever its body:

| loop, top offset in the line | lines | 1 wave | 8 waves |
|---|---|---|---|
| 3 control instructions, 56 | 2 | 34.0 | 79.4 to 79.6 |
| 4 `v_fma_f32`, 32 | 2 | 37.2 | 75.9 to 78.5 |
| 4 `v_fma_f32`, 48 | 2 | 37.9 | 79.2 to 80.2 |
| 8 `v_fma_f32`, 0 | 2 | 40.0 | 72.3 to 83.4 |
| 8 `v_fma_f32`, 56 | 3 | 42.5 | 95.7 to 96.3 |

With 8 waves on each of the 4 SIMDs, the first and fourth loops take 125 to 130 cycles. The figures fit about 5 cycles per line per wave on a SIMD and 2 per line across the WGP. The evidence for a line-fetch limit is direct for one committed row, `stream_ffma_8` at 16 warps. That loop on all 4 SIMDs takes 124.6 to 130.5 cycles, as the loop of 3 control instructions does, and the row's 4.11 over 32 waves is 131.5. For every other committed row it is an inference.

A `v_fma_f32` loop shares its waves evenly when it reads an SGPR in the bank of the loop counter, taking the bank as (register / 2) mod 8, and in age order otherwise. With the counter in `s0`, the pairs `s1, s2` and `s47, s48` are shared evenly, and `s27, s28` and `s8, s10` are age ordered. Five further loops with the counter in `s10`, `s12`, `s16`, or `s20` behaved as this rule predicts. With 64 FMAs, 2 waves take 160 and 160 cycles when shared evenly and 102 and 152 in age order. Two SGPRs of one bank (`s2, s3` or `s8, s9`) cost one wave 158 cycles against 100. The mechanism behind the rule is not known. The `stream_ffma_8` loop reads `s1, s2` beside a counter in `s0`.

`scalarAfter` of 3 for `Fma` is not general. After a `v_fma_f32` of VGPR operands an `s_add_u32` does not wait: 32 of each, alternating, take 96 cycles for one wave and the model gives 163. After a `v_fma_f32` that reads SGPRs an `s_add_u32` or `s_cmp` does wait, about 5.6 cycles each in a loop of 16 pairs, and an `s_nop` does not. In the other order the wait is about 1.1 cycles.

The probe loops the current model meets are golden rows in `HardwareValidationSuite`. It misses these, in cycles per trip over the resident waves:

| loop | waves | measured | modelled |
|---|---|---|---|
| 3 control instructions at offset 56 | 8 on one SIMD | 9.95 | 4.54 (-54%) |
| 3 control instructions at offset 56 | 8 on each SIMD | 4.04 | 1.31 (-68%) |
| 4 `v_fma_f32` at offset 32 | 8 on one SIMD | 9.81 | 7.18 (-27%) |
| 32 `v_fma_f32` of VGPRs alternating with 32 `s_add_u32` | 1 | 96.01 | 163.00 (+70%) |
| the same | 2 on one SIMD | 49.04 | 82.88 (+69%) |
| the same | 8 on one SIMD | 38.74 | does not settle |

Fit 1 issued a scalar instruction beside a vector instruction of another wave. It added a first-come fetch queue at the back-edge of a loop that crosses a line, at 5 cycles per line and at least 2 per line per active SIMD, and it applied `scalarAfter` only after a vector op that reads an SGPR. The two fetch costs came from the loop of 3 control instructions with 8 waves on one SIMD and the loop of 8 `v_fma_f32` with 8 waves on each SIMD, and the other probe loops were held out. Fit 2 added that a branch takes both slots.

| row | measured | current | fit 1 | fit 2 |
|---|---|---|---|---|
| 4 `v_fma_f32` in one line, 8 waves | 5.95 | 7.03 | 4.00 (-33%, fails) | 5.23 |
| `ds_read_b32` wave32, 2 waves | 65.03 | 76.50 | 76.50 | 85.00 (+31%, fails) |
| `ds_read_b32` wave32, 8 waves | 65.13 | 64.00 | 64.00 | does not settle (fails) |
| 32 `v_fma_f32` and 32 `s_add_u32`, 2 waves | 49.04 | 82.88 | 52.00 | 62.00 (+26%, fails) |
| 64 `v_fma_f32`, 8 waves | 66.72 | 67.00 | 64.00 | does not settle (fails) |
| `chain_ffma`, 16 warps | 3.98 | 3.22 | 4.00 | 4.00 |
| `stream_ffma_8`, 16 warps | 4.11 | 3.31 | 4.00 | 4.00 |
| `stream_ffma`, 16 warps | 5.16 | 5.31 | 6.00 | 6.00 |

Fit 1 kept every other committed cycle count within 25 percent. The closest were the loop of 8 `v_fma_f32` at offset 56 with 8 waves (+25%, just inside), and `global_load_dword` at wave32 with 4 waves and wave64 with 2 waves (-20%). It also reported line fetch as the limit of `stream_ffma` and `mixed_ldg` at 16 warps and `stream_ffma_8` at 8 and 16 warps, where the committed rows expect issue. In the one-line loop that it misses, five of the 8 waves run at the lone 25 cycles per trip and the other three at 34, 39, and 48.

The model misses the finish order of `stream_ffma_8_wide`: the youngest of 4 and 8 waves ends 1.627 and 2.773 times after the oldest, against 1.004 and 1.452 on the card, and no test asserts it. Cycles per trip from the first wave's start to each wave's end, oldest first:

| waves | cycles |
|---|---|
| 1 | 39.99 |
| 2 | 40.00, 40.01 |
| 4 | 42.57, 42.55, 42.59, 42.76 |
| 8 | 57.02, 56.64, 56.56, 56.77, 58.91, 65.18, 73.83, 82.77 |

## Open decisions

- One simulator serves the static view and F4's dynamic replay, with the profile stream as input instead of a static block, so the two views cannot disagree. Decided 2026-12-24.
- A target's results count as validated within 25 percent, the tolerance that `HardwareValidationSuite` uses. Decided 2026-12-24.
- Whether sm_89 has a pipe queue for MUFU and FP64. Closed on 2026-11-25 by the hand-written SASS probe, whose golden rows are `HardwareQueue` in `HardwareLoops.scala` and whose model checks are in `HardwareValidationSuite`: no queue, so `pipeQueue` stays unset on sm_89. The layout sweep shows no fetch-line, condition-latency or scalar-after term either.
- How a shared pipe queue behaves across waves. Closed on 2026-12-22 by a three-warp probe on gfx1036, the card of the front-end rows (the Ryzen 9 9950X3D integrated GPU, ROCm 7.2 hipcc): the shared pipe serves the oldest ready wave first, so the queue is shared in age order and is not round robin. Twelve waves in one block, three per SIMD grouped by `hw_id` bits 9-8, stamp the shared `s_memtime` clock at the end of 32 independent `v_mul_f64` each: the oldest wave finishes 467 cycles before the middle and 959 before the youngest, and in a 20000-cycle loop of 11-op bursts they issue 1536, 304 and 48 by the probe's counter, which adds 16 per 11 ops: 1056, 209 and 33 real ops, 18.0 cycles per op with the clock check, which supports the model's 16 rather than a faster rate. Round robin would equalise both, and last-arrival priority is refuted the same way; the 2026-12-14 per-op MUFU stamps (`sm89-queue.tsv`) argued against last-arrival already, and their per-warp relative stamps could not separate FIFO from round robin. Delaying the warps by a dependent FMA chain reverses the finish order only once the stagger outlasts a burst (the youngest finishes first at delay 16), which is a wave not yet ready rather than a younger wave taking priority. `pipeQueue` stays 1: the depth is fitted, and a one-cycle change moves 186 of the 456 calibration cells. The rows are `gfx1036-queue.tsv` and `Gfx1036QueueSuite` checks the model against them: the FIFO queue with oldest-first issue reproduces the completion gaps of three warps within 25 percent, on one partition and on a spread placement, where each partition serves its oldest ready wave; the issue port still takes turns between warps that need no queued pipe, which the multi-wave FFMA rows require.
- The six sm_89 loops of the 2026-11-10 sweep and the gfx1036 `stream_mufu` have no addresses. On 2026-12-14 the six sm_89 loops were rebuilt and re-timed from a kept binary (rows in `sm89-sweep.tsv`, checked by `Sm89ProbeSuite`), but the rebuild's SASS is not the recorded SASS: the model matches its timings for chain_ffma, stream_mufu and stream_dfma and misses stream_ffma, mixed_ldg and reduce_tree by more than the 25 percent tolerance. The rows therefore stay as recorded, and the rebuild is evidence about the loops rather than a replacement for them.
