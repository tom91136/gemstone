# Performance Profile Model

Status: F0, F1 and F2 are done as recorded in `performance-profile-resume.md`, F3 is done in `cost-model.md`, and F4 is done as an offline timing replay (`core/.../profile/TimingReplay.scala`, `TimingReport.scala`), validated by timing pipelined cp.async kernels on the RTX 4060 Ti. Nsight Compute warp-state sampling is not available in this environment (ncu 2022.1.1 predates sm_89), so that half of the F4 validation stays open. F5 is partly done: the sm_90 and sm_100 family tables are audited with their provenance recorded, `profile` and `timing` share their target and output flags with pinned JSON schemas, and every simplification of F0 to F4 is listed below; the node cards' LDS latency is probed, and F5 stays open only where no reachable hardware or offline document can settle an estimate (the sm_90/sm_100 memory latency and L1 load rate, and the iGPU global-load tiers; the gfx803 rows are now probed on the RX 550 of the 6700k). Probe points are done too: a named boundary on a static instruction, from source markers, explorer-named addresses or detected loops, with region statistics (cycles, issues, stalls by reason between two probes) in `TimingReport` and its JSON schema. Everything this work needs to know about the repository is in this file; "What already exists" summarises the machine semantics it builds on.

## Goal

Gemstone should explain why a kernel is slow, with a profile whose shape matches the hardware's. It is not cycle-accurate.

A profile here means:
- per-kernel and per-region statistics (instruction mix, memory transactions, divergence, stalls by reason, occupancy);
- a timeline whose phases and bottlenecks rank the same way the hardware's do.

"Profile-accurate" means that the top bottlenecks Gemstone reports for a kernel are the ones a hardware profiler (Nsight Compute, rocprof) reports, in the same order, and that their relative sizes are within a stated tolerance. Absolute cycle counts are not a goal.

Target questions:
- Is this TMA or bulk-copy pipeline actually overlapping loads with compute, or is it serialised?
- Which accesses are uncoalesced or misaligned, and what do they cost in sectors and transactions?
- Where are the shared-memory bank conflicts, and how many replays do they cause?
- How divergent is each region, and where do lanes reconverge?
- Is occupancy limited by registers, shared memory or block size? What is the register pressure over time?
- Which instructions dominate the cost: transcendentals, 64-bit integer, atomics, tensor ops?
- Where do warps or waves stall, and why: barrier, memory dependency, async wait, scoreboard?

## Non-goals

- Cycle-accurate timing, or modelling caches as exact replacement policies.
- Modelling the warp scheduler's exact policy. A simple, documented policy is enough if rankings hold.
- Graphics pipelines.
- Replacing hardware profilers. Gemstone is for kernels without hardware, and for explaining what a profiler shows.

## Principles

- **One source of effects.** Costs attach to the machine algebra's primitives (memory by space, barriers, async completion, control requests), not to hand-written VM paths. A profile is a third interpretation next to execute and render: an observer over primitive calls, or a cost instance.
- **No cost on unobserved runs.** As with the timeline and liveness work, profiling runs only when an observer is attached. The unobserved VM path does not change.
- **Separate the facts from the model.** The VM records facts: addresses, masks, events, register use. Per-architecture models turn facts into costs. Models are data (tables) plus small pure functions, versioned per architecture.
- **Validated against hardware.** Every model table comes from probes or vendor documentation, with provenance. Committed tests encode the probe results, as with `HardwareGoldenSuite`; probe tarballs are never committed.
- **Statistics are derived, never stored twice.** Counters are computed from the event stream, so new statistics need no VM change.

## What already exists

Machine semantics (finished):
- **Algebra:** `core/.../semantics/MachineAlgebra.scala` (memory reads and writes by space with per-lane addresses, barrier arrive and park, async completion, per-lane control requests), `UnitAlgebra` and `UnitView` (cross-lane operations within a warp, wave or subgroup), and the lane `Algebra[V]`. Each ISA has its machine trait: `NvidiaMachine` (PTX and SASS, through VMIR), `AmdGpuMachine` and `SPIRVMachine`.
- **Instances:** the algebra is parametric over the value type. The execute instances are the VMs (`isa/nvidia/.../VMMachineOps.scala`, `VMInterpreter.WaveRun` in amdgpu-vm, `isa/spirv-vm/.../InvocationMachine.scala`); the render instances print executable Scala (`*MachineRender`, `StepRenderer`). `Primitive(name, function)` (`core/.../semantics/Primitive.scala`) wraps large layout functions (TMA boxes, tcgen05 layouts, wmma fragments) that execute and render share. A cost model can be a third instance or an observer at the same sites.
- **Coverage:** `explorer/src/test/scalajvmnative/net/kurobako/gemstone/explorer/CoverageSuite.scala` classifies every instruction form of every target: Machine or lane semantics (executable), NoOp, NotModelled (no observable effect in the model), Mechanics (decoded but executed by hand-written VM code outside the algebra) or NotImplemented. Exceptions are listed with reasons in `explorer/src/test/resources/coverage/policy.tsv`. Mechanics is zero on every target; NotImplemented remains only on SASS (263 target and form pairs) and AMDGPU (1025, mostly gfx1250 and gfx1251, which need hardware evidence). A cost model therefore sees every executed instruction through the algebra.
- **Typed operand domains:** operand fields carry their real domain (register ranges, named values, immediates with width and range) for AMDGPU, SASS, PTX and SPIR-V. They give instruction classes and operand kinds for cost tables without new decoding.
- **Observation:** `core/.../vm/LaunchObserver.scala`, timeline units with issue ordinals (`MachineUnit`), block and resume events with reasons (`MachineEvent`), task budgets (`TaskControl`). Observed paths exist only when an observer is attached.
- **Liveness:** per-issue register reads and writes (`core/.../vm/RegisterUse.scala`, `isa/nvidia/.../VMRegisterUse.scala`), live spans and register timelines in the explorer (`explorer/.../SandboxRunner.scala` runs the real VM on a synthesised program; there is no second VM).
- **Divergence:** units split on branches and reconverge through the convergence operations.

Performance rules the VM follows, which this work must keep:
- The unobserved path allocates nothing new per issue; observed-only work stays behind the observer check.
- Every hot method stays under the JIT inlining size limit (`isa/nvidia/.../MethodSizeSuite.scala`, also in amdgpu-vm and spirv-vm).
- Benchmark protocol: `tools/benchmarks` holds 23 cases (`BenchmarkRunner list`; `BenchmarkRunner run <case> --warmup 30 --samples 40` prints one JSON line per sample and records JFR unless `--no-jfr`). Compare a base classpath with the new one in alternating rounds (base then new, then new then base), pinned to the same cores, and accept at a median ratio of 1.01 or better on a quiet host. On a busy host, compare the JFR recordings instead: total allocated bytes (`jdk.ThreadAllocationStatistics`) and CPU execution samples, with allocation sites (`jfr view allocation-by-site`) to attribute a change. The coordinator's local scripts for this (`.plan/bench2.sh`, `.plan/bench-jfr.sh`, `.plan/build-point.sh` for a HEAD baseline) are not committed.
- Known baseline cost: the nvidia `Cohort` carries a unit id for the timeline, which made each cohort copy a third larger (ptx-integer-alu allocates 16% more than before the id existed).

Hardware and probes:
- Local: an RTX 4060 Ti (sm_89) and an AMD gfx1036. Lab NVIDIA reruns are slow and need agreement first.
- The probe kit and its README live outside the repository (`/home/tom/Nextcloud/Notes/gemstone_ref_gpus/probes/`), with importers (`import_nvidia.py`, `import_amd.py`). Every probe result becomes a committed test (for example `isa/ptx-vm/.../HardwareGoldenSuite.scala`, `hardwareGoldenTables.scala`); probe tarballs are never committed.
- Workloads: the benchmark cases and the conformance suites under `conformance/` (OpenCL CTS, miniapps, workloads).

No F3 or F4 item is open: instruction cost tables are done in `cost-model.md`, and overlap is modelled by the offline replay (F4). The VM still treats async work as complete at issue, a stated simplification.

## Architecture

### 1. Event stream (facts)

Extend the observer so that, when attached, each machine primitive emits a typed event:
- `MemoryAccess(unit, pc, space, width, lane addresses, active mask, kind)`, where kind is load, store, atomic or bulk;
- `AsyncIssue(unit, pc, op, bytes, completion target)` and `AsyncComplete`, with completion carried as an event instead of happening at issue;
- `BarrierArrive`, `BarrierRelease`, `Park(reason)`, `Resume`;
- `ControlSplit(unit, arms, masks)` and `Reconverge`;
- `Issue(unit, pc, instruction class, active lanes)`.

These come from the execute instance's primitives when an observer is present, at the same sites the algebra already defines. Lane address arrays reuse the context scratch, so no per-issue allocation is added when observing.

### 2. Models (per architecture)

Small pure functions over events, with per-architecture tables:
- **Coalescing:** lane addresses to 32-byte sectors and 128-byte lines (NVIDIA), or 64-byte transactions (AMDGPU). Reports transactions per request and efficiency.
- **Banks:** shared and LDS addresses to bank conflicts and replays (32 banks of 4 bytes, plus the 64-bit modes; LDS with 32 or 64 banks).
- **Instruction cost:** instruction class to issue cost and latency class (ALU, FMA, SFU and transcendental, int64, conversion, tensor, memory, atomic).
- **Occupancy:** registers per thread, shared memory per block and block size against SM or CU limits, using cubin and code-object metadata, or SASS register counts.
- **Async:** bulk, TMA and `cp.async` transfer time from bytes and a bandwidth class, plus a fixed latency.

Tables are versioned data files per architecture, such as `perf/sm_89.tsv` and `perf/gfx1030.tsv`, each with provenance (probe, card, driver, toolkit).

### 3. Timing model (overlap)

An event-driven model on top of the stream, enough to see overlap:
- each unit has a ready time;
- an issue costs its class's issue slots on the unit's scheduler;
- results become available after the class latency, so dependent issues wait (a scoreboard from register use);
- async completion is a timed event, and waits block until it fires;
- the memory model gives transaction counts and a bandwidth-limited service time per space.

The scheduler policy is round robin over ready units per scheduler, documented as a simplification.

This runs as a replay over the recorded event stream, offline from VM execution, so VM semantics and speed are unaffected and models can be iterated without re-running kernels.

### 4. Probe points and statistics

- **Probe points:** a named boundary before one static instruction of a kernel (`core/.../profile/Probe.scala`). A region runs from a probe to the next probe that issues on the same warp, and the tail region runs to that warp's last issue. They come from three sources:
  - **source markers**: an instruction whose text carries `gemstone_probe_<name>` (name = letters, digits, `_`, `.`, `-`). What the executed text keeps decides what can be marked. PTX renders its own statements, so `bra.uni gemstone_probe_a;` before `gemstone_probe_a:` carries the name (checked in `ptxVm`'s ProfileSuite). SASS disassembly, AMDGPU code objects and SPIR-V modules render numeric operands only (a cubin has addresses, an AMDGPU label is an offset, a SPIR-V id is a number), so their points are named on the stream by address or instruction index instead.
  - **the explorer**, which names the instruction of the selected step by its address (`Probe.at` resolves an address to the first instruction there), keeps the boundary by address so a rerun resolves it again, clears the names when a program is loaded, and replays the recorded stream for the chosen architecture with them, showing each region's occurrences, cycles, issues and stalls (its replay stops at a cycle limit, so a long launch reports partial regions rather than stalling the page);
  - **detected loops**: for each natural loop of a recorded control flow graph, a `loop<k>.header` point at the header's first instruction and a `loop<k>.latch` point (or `loop<k>.latch<j>`) at each latch's last, so the region between them is one iteration. Loop numbers restart per graph, so with several graphs in one stream the graph's kernel and position prefix the names (`main#0.loop0.header`).
  `benchmarks timing` adds them with `--probe name@address` (decimal or hex, repeatable), `--marker-probes` and `--loop-probes`.
  A boundary that several sources name keeps the strongest: a user's name over a marker, and a marker over a loop. The points it shadowed are reported (`probe` lines in the timing JSON and summary), and one user name at two addresses is an error rather than a silently merged region.
- **Statistics:** per region and per kernel:
  - instruction mix;
  - transactions and efficiency per space;
  - bank-conflict replays;
  - divergence efficiency (active lanes per issue) and reconvergence depth;
  - stall time by reason;
  - occupancy and its limiter;
  - register pressure (peak and time-weighted);
  - async overlap ratio (time with async work in flight and compute issuing).
- **Region statistics:** between two probe points the replay reports the cycles their spans covered, the issues inside them and the stall cycles those issues were held for, by reason. They aggregate by (from, to) pair over every warp and pass with an occurrence count, and are `region` lines in the timing JSON (`from`, `to`, `occurrences`, `cycles`, `issues`, `stalls`, with `to` = `end` for the tail region).
- **Output:** a stable machine-readable schema (JSON lines), an explorer view (timeline, heat map over the listing, top bottlenecks), and a CLI summary.

## Phases

### F0: event stream

- Add the event types and emit them from the machine primitives, only when an observer is attached.
- Check with the benchmark protocol above that unobserved ratios stay within 1.01 (or that allocation and CPU samples do not grow, on a busy host), that `MethodSizeSuite` passes, and that observed overhead is measured and reported.
- Record and replay streams for the benchmark kernels.

### F1: memory and divergence statistics (no timing)

- Coalescing and bank models for sm_89 and gfx1030.
- Divergence efficiency and reconvergence.
- Explorer heat map over the listing.
- Validate against Nsight Compute (sm_89, local) and rocprof (gfx1036, local) on a set of kernels:
  - transactions per request;
  - shared-memory bank conflicts;
  - branch efficiency.

### F2: occupancy and register pressure

- Occupancy from metadata, with the limiter named.
- Register pressure over time from liveness.
- Validate occupancy against the CUDA occupancy calculator and vendor-reported values.

### F3: instruction cost tables

- Per-class issue cost and latency tables for sm_89 and gfx1030, from microbenchmark probes run with the existing probe kit, encoded as committed tests.
- Instruction-mix cost statistics.

### F4: timing model and pipelining

Done: the event-driven replay (`TimingReplay`) runs offline over a recorded launch, so no execute path changed. Each subgroup is a unit with its recorded issue sequence; a partition issues at most its share of `Throughput.issues` per cycle, round robin; a register read waits for the write that produces it, at the latency of `NvidiaLatency`, `Architecture.pipeLatency` or the memory tier; memory requests take the load-store, shared and loads rates and the space's latency; a `Transfer` completes on its barrier or group after a bandwidth-limited service time plus the latency floor; `Commit`, `WaitGroups`, mbarrier `Expect`/`Arrive`/`Complete`/`Wait` and workgroup barrier parks block the unit until their event fires.

Overlap analysis is reported by `TimingReport`: the async overlap ratio (cycles with a transfer in flight and an issue, over cycles with a transfer in flight), transfers in flight, distinct shared buffers written (a double buffer shows two), waits and blocked cycles, and stall cycles by reason and by instruction. `benchmarks timing <case> --architecture <target>` prints the summary and `--json` the schema.

Validated by timing rather than Nsight Compute: ncu 2022.1.1 on this host does not support sm_89 (`--list-chips` has no AD106, and profiling fails with "Profiling is not supported on device 0"), and no newer ncu is installed. `TimingValidationSuite` runs two one-warp cp.async pipelines in the VM (512 bytes into shared plus 32 FFMAs on the copied value per round) and compares the replay with `clock64` rows measured on the RTX 4060 Ti: 134.04 cycles per round serial and 95.04 overlapped. The replay reproduces their ranking and ranks the double buffer's overlap ratio above the serial pipeline's, and its serial-over-overlapped ratio is checked against the measured one at the 25 percent tolerance. Absolute cycles are low because the asynchronous copy engine is modelled with the L1 latency floor and the compute block issues one instruction per cycle; that gap is recorded here rather than fitted.

A try-wait's timeout operand is carried from the PTX form through VMIR, the machine algebra and the observation, so the replay bounds the wait and counts the timeout (`ProfileSuite`'s "a try_wait timeout bounds the replay's wait"). Scalar memory accesses are recorded as scalar in the observation and the stream, so the replay counts them against the wait counter the target uses: LGKM through RDNA 3 and KM from GFX12 (`ProfileSuite`'s "a scalar load then s_waitcnt lgkmcnt(0) blocks the replay" and "a scalar load on GFX12 blocks the replay on kmcnt"). `branchRedirect`, `waveIssueCycles` and `pipeRestart` apply from the branch outcome and target each issue records. A taken back-edge is priced by `Architecture.backEdgeRedirect`, the rule the static simulator uses, from its target and the end of the branch instruction. The replay needs the stream's control flow to know both as code addresses, so this covers AMDGPU and SASS; PTX records statement ordinals and SPIR-V op indices, and both pay `branchRedirect`.

A taken forward branch on sm_89 costs the 10 cycles of `branchRedirect` from its issue, so the replay charges it without the fetch-line or fetch-offset rules (2026-12-24, driver 620.85.02). The probe is a loop whose `@P0 BRA` with stall 5 skips 0 to 6, 8, 16, 32, or 64 `IADD3`s, with the loop top at three 16-byte offsets. Taken it measures 37 cycles per trip in every case. Its twin that falls through measures 32 plus 2 per `IADD3`, and 32 with none. `NOP` fillers do not serve here: the regenerated words give them stall 0, which made the fall-through twin cost 33 cycles each and put a taken branch over two or more at 58.

### F5: more architectures and polish

- Tables for sm_90 and sm_100 from documented values and any lab data already collected. New lab runs only by agreement.
  Done as an audit: sm_90's rates are documented or published; sm_100's tensor rate is now the documented B200 peak (NVIDIA Blackwell Architecture Technical Brief V2.1, Table 3: 2.2 petaFLOPS dense FP16/BF16 per GPU, 4.5 with sparsity), unchanged at 4096 multiply-accumulates per SM per cycle, and sm_101, sm_103 and sm_110 inherit it. sm_100's latency (the H800 row of Luo et al. as a Hopper-class order), its L1 load rate and its chip revision stay estimates, and sm_120 and sm_121 publish their L2 and DRAM latency from the RTX 5080; sm_120's shared and L1 latency are now probed on the RTX 5070 Laptop (34.00 and 43.97, `profile_timing.cu`).
  Open: the Hopper and Blackwell whitepapers publish neither load-to-use latency nor an L1 load rate, and no sm_90 or sm_100 card is in the fleet.
- Tables for other AMDGPU targets as probes allow.
  Done: the RDNA 1.0 and RDNA 2 ISA guides are read and now cite the LDS geometry of gfx1010, gfx1030 and gfx1036. LLVM 23.1.0's per-processor rows confirm the 64 KiB addressable LDS, 32 LDS banks, unaligned buffer/scratch/DS access and the 1536-VGPR targets (gfx1100, gfx1101, gfx1151) that the model already cites from LLVM, and the RDNA 1.0 ISA's single-cycle instruction issue now backs gfx1010's issue rate. The HIP timing probe ran on the BC-250 (gfx1010, 52.02 LDS cycles), z16's 780M (gfx1103, 49.03) and z16's RX 6550M (gfx1034, 49.00), and each card's measured LDS latency is now its shared-latency row. A pointer-chase working-set sweep added to a copy of the probe (`latency_tiers.hip`) then measured the global-load tiers on the BC-250 and the RX 6550M, so both cards' latency rows are probed in full; that chase had no warm pass and measured memory at every size above 64 KiB, so its L2 rows were DRAM values. The warmed line-granular chase of this round gives the BC-250 (gfx1010) L1 125, L2 253 and DRAM 394, and the RX 6550M (gfx1034) L1 105, L2 228 and DRAM 814, with the RX 6550M's DRAM row read from 32 to 64 MiB because its 438 to 441 plateau from 2 to 16 MiB is its infinity cache, which the model does not have. The Radeon VII (gfx906) and the RX 5500 XT (gfx1012) are probed in full this round: gfx906 reads LDS 60.00, L1 164, L2 298 and DRAM 664 cycles, and gfx1012 reads LDS 52.08, L1 125, L2 232 and DRAM 571; dependent FMA, FP64 and MUFU chains add pipe latencies on both (7, 19 and 39 on gfx906, 7, 23 and 28 on gfx1012). The Radeon VII reports 8 MiB of L2 but its curve steps between 4 and 8 MiB, so its effective L2 is 4 MiB.
  Open: the 780M (gfx1103) and 890M (gfx1150) global-load tiers stay as they were, because their chase windows come back below the L1 latency or 2^32-wrapped: the shared iGPU is preempted and the wave's clock counter jumps between CUs, so no tier can be read from those runs. The BC-250 reports gfx1013 under the conformance image's ROCm 7.1.1 (the earlier round's ROCm 7.2 runtime reported gfx1010, and no HSA override is set), and the probe on it reproduces the 52.02 LDS chain; the warmed chase rows above are that card's and correct the gfx1010 row.
  framework16 (sm_120 and gfx1150): the gfx1150 rows are recorded from earlier probes and a round-3 rerun reproduced them exactly. A clock64 CUDA timing probe written in this round (`profile_timing.cu`, and a driver-API form for old cards) ran on the RTX 5070 Laptop (sm_120: LDS 34.00, one global load 43.97, warmed chase L2 339 and DRAM 962 at 64 MiB at a steady 2.83 GHz SM clock), on the RTX 4060 Ti (sm_89), on the TITAN X (sm_61) and on the GT 710 (sm_35); only the sm_120 shared and L1 rows are encoded, because the published RTX 5080 L2 and DRAM rows are for a different card; the laptop's warmed chase (L2 339, DRAM 962 at 64 MiB) is recorded in the probe's source text instead, since the sm_120 preset is the RTX 5080. The 2026-12-14 front-end probe on the same laptop reads a taken back-edge at 10 cycles for sm_120 and round-robin issue, so sm_120 is now a calibrated rewrite-search target.
- CLI and JSON schema stabilisation. Done: `profile` and `timing` take the same target and output flags (`--architecture`, `--stream`, `--replay`, `--json <file>`), both reports document their JSON field list, and each is pinned by a golden JSON test.
- Documentation of every simplification. Done: see Simplifications below.

### Where the time goes in time-limited HeCBench programs

The HeCBench programs that stop at their time limit are the largest workload the emulator
cannot finish, so the next speed investment was chosen from their profile rather than from one
program. Per route, the programs already classified at their time limit were sorted by name and
every k-th was taken: 21 CUDA SASS programs of the 411 at the 600 s limit, 20 HIP programs of the
261 at a 60 s limit, and all 20 of the 24-program SYCL artifact that reached 600 s. Each ran alone
in its own server on an exclusive node for a fixed 120 s case window, with the server JVM's JFR
profile recording and the performance trace on.

Every sample was bucketed by the innermost stack frame matching a rule on
`<class>.<method>`: instruction semantics by class, per-instruction scheduling and dispatch,
memory-model and race bookkeeping, RPC and host transfer, and the rest as other, with the per-lane
register and mask access kept apart because every semantics class pays it. The case window runs
from the first to the last sample whose stack holds a Gemstone ISA/VM/server frame, so server
start-up and shutdown are not counted. The classifier is a scratch script, not part of the
repository; its rule table is the record of how each bucket is matched.

| route | cases | samples | ALU | memory | tensor | control | unnamed semantics | scheduling | race and write buffer | lane state | RPC and host | runtime |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| CUDA SASS | 21 | 1,081,319 | 2.1% | 6.6% | 0.0% | 0.4% | 9.5% | 15.3% | 1.9% | 36.9% | 11.9% | 15.5% |
| SYCL | 20 | 683,529 | 0.0% | 4.9% | 0.1% | 1.7% | 5.6% | 26.3% | 1.7% | 0.0% | 17.8% | 42.0% |
| HIP | 20 | 997,808 | 0.1% | 0.0% | 0.0% | 0.0% | 0.0% | 50.7% | 0.6% | 0.0% | 32.7% | 15.9% |
| all | 61 | 2,762,656 | 0.9% | 3.8% | 0.0% | 0.6% | 5.1% | 30.8% | 1.3% | 14.4% | 20.9% | 22.2% |

ALU is integer, FP and transcendental semantics; memory is global, shared and atomic accesses;
runtime is the JVM and Scala runtime plus Gemstone code outside the ISA and RPC. On HIP and SYCL
the interpreter's step loop runs the instruction semantics inline, so its frame is counted as
scheduling and the named semantics rarely appear.

No program is dominated (over half its samples) by ALU, memory or tensor semantics. The dominant
bucket is the per-lane access in 8 of the 21 CUDA SASS programs, the interpreter step loop in 9
of the 20 HIP programs and the host-memory path in 4 more, and no single bucket clears half on
SYCL, where scheduling and the runtime lead. The arithmetic is negligible everywhere: the measured
ideal fused block (8.285x) applied to the measured ALU share gives 0.8% pooled (1.9% on CUDA
SASS), and its scheduling-only prototype (1.058x) 1.7% pooled. Applied to the whole arithmetic
plus per-lane path, which is what the hand-written fused block really removed, the CUDA gain would
be about 34%, an extrapolation from one integer loop rather than a measured ceiling. The
interpreter step loop, the host-memory mirror and the per-lane operand path are the measured
targets.

### The instruction lease of the interpreter step loop

Every instruction a wave steps is charged against the execution's instruction allowance.
A worker holds its share in a lease in a per-thread cell and refills it from the shared
allowance, and a refill is a read-lock round trip plus a compare-and-set on a counter every
worker contends for. The lease was 1024 lane instructions, so a 64-lane wave refilled every
16 instructions, and on the HIP profile the refill path was 4 to 10 percent of samples and
its lock traffic more than the samples show.

The lease is now 32768 lane instructions, still below one 65536-instruction slice so a refill
crosses at most one slice boundary and the slice callbacks keep their cadence. The budget, the
reclaim path and the point at which a charge is rejected are unchanged, and a wave run
computes its lease cell once instead of per instruction. The image-sampling state is also
allocated on first use rather than for every wave.

Measured on one exclusive node, the same 120 s case window for every run, three runs each,
work done in the window (parallel groups completed, from the `perf` trace; median run):

| case | before | after |
| --- | ---: | ---: |
| wlcpow | 5 launches, 39,065 groups | 7 launches, 54,691 groups |
| meanshift | 125 launches, 19,625 groups | 211 launches, 33,127 groups |
| mr | 449 launches, 175,559 groups | 543 launches, 212,313 groups |
| lombscargle | 40 launches, 4,003,840 groups | 58 launches, 5,805,568 groups |

That is 1.40x to 1.69x more work done in the same window. The three runs of a case agreed to
within one launch except wlcpow and lombscargle, which agreed to within one launch either way;
the launch is the resolution, as a launch only ends when its workgroups do.

What the frames cannot split: the FP width, the memory space and most instruction classes are
runtime parameters rather than method names, so the arithmetic is one bucket and the per-lane
access one; an anonymous lane loop is named from the semantics classes its bytecode references
and stays unnamed when it references none. JFR samples Java threads only, so native time (RPC
waits, driver work) shows only as the Java frame that called it. The server's only counter in a
plain run counts workgroup dispatches, not instructions, so an instruction rate would need an
attached observer.

The per-lane operand path was then measured on five of those CUDA SASS programs (three
alternating runs of each variant, one exclusive node, the same 120 s window and classifier): a
pre-decode that matches each operand once per issue (its kind and register slot or immediate)
instead of once per lane. The work done in the window rose on the two most lane-bound programs,
mixbench from 512-672 to 672-800 dispatched workgroups (median +10%, outside its spread) and
aidw from a median of 240 to 280 (spreads 200-280 against 160-320 overlap); blockScan (2227104
workgroups in every run), lda (500 in every run) and f16max (bimodal at 2097152 or 3145728 in
both variants) did not move beyond their spread. The per-lane bucket's share of samples barely
changes (mixbench 79.9% to 78.8%, aidw 67.0% to 59.2%) because samples shift between inlined
frames (`VMLane.register` and `VMContext.read` into `VMLanes.apply`) rather than disappearing.
The operand match is therefore a small part of the cost: the per-lane object hop and the
register array read remain, and the earlier register-file prototype that attacks those measured
at most 7.7% on one benchmark. The pre-decode was not taken: a gain on one program does not pay for a
second operand read path, so the next measurement combines it with a flat register file.

### Cutting the host-memory and RPC path

The frames of the RPC/host bucket were then split by method: the address index and the dispatch
memory's host read path hold nearly all of it. Every guest access re-resolved its address through
`AllocationAddressIndex`, whose `run` did four binary searches over `immutable.Vector` entries and
allocated a `Run`, and `CompletionMemory` wrapped that in a two-entry cache that allocated a
`Tuple2` on every miss; in tissue 18% of the window's samples were in that tuple allocation
alone. A host-backed 1-8 byte load then re-resolved the same address four more times and built a
`Vec` of segments, a byte array and a second `Vec` before decoding.

The index now keeps its entries in sorted arrays and `run` reuses the two candidate positions
its searches already found instead of searching again for the entry. The dispatch memory's
two-entry run cache became per-thread: each worker keeps its own pair of runs plus the index
snapshot they belong to, so a hit costs no search and a miss allocates nothing but the `Run` the
index makes anyway. Scalar host reads and writes resolve their address once and then read or
write the mirror directly (a peek that decodes in place, no intermediate byte or `Vec`
allocation), and a staged read of a range that one entry covers is staged whole instead of being
split at its edges.

Measured on four time-limited programs (two HIP, one CUDA SASS, one SYCL), three runs each on
one node, alternating the two builds, with the same fixed case window as the profiled runs
(GEMSTONE_TIMEOUT_SCALE, here 60 s because the job had 16 CPUs), JFR bucket share and
workgroups completed from the perf trace:

| program | RPC/host share, before | after | workgroups before | after |
| --- | ---: | ---: | ---: | ---: |
| tissue (HIP) | 61.8% (55.8-65.2) | 19.4% (17.0-23.6) | 512 | 1,024 |
| scatterThrust (HIP) | 58.2% (57.5-58.8) | 22.4% (21.6-23.0) | 2.55M | 6.58M |
| zmddft (CUDA SASS) | 16.6% (16.0-17.2) | 6.8% (4.7-8.2) | 218k | 279k |
| gemv (HIP) | 29.0% (28.7-29.3) | 19.1% (17.7-21.4) | 28.5k | 30.0k |

Every program improves: the bucket share falls from 61.8% to 19.4% on tissue, from 58.2% to 22.4% on
scatterThrust, from 16.6% to 6.8% on zmddft and from 29.0% to 19.1% on gemv, and the work done in
the window doubles on tissue, rises 2.6x on scatterThrust and 27% on zmddft (gemv's workgroups are
level within their spread). A shared page-keyed run cache was tried first and rejected: it moved 38%
of tissue's window into cache-line contention and did 7-13% less work than the baseline. Dropping
the run cache instead of making it per-thread was also measured, and lost 11% of gemv's work while
halving tissue's bucket share. The remaining bucket is per-access mirror bookkeeping (shard locks,
page maps, validity bits) and the round trips that wait on the client, not address arithmetic.

## Simplifications

Every place where the F0 to F4 model departs from the hardware, one sentence each.

- The event stream records subgroup issues and their memory accesses, not hardware performance counters, so stall reasons are the replay's inference from dependencies, issue slots, pipe occupancy and waits.
- Tables are typed Scala data with a `Source` per value rather than the `perf/*.tsv` files this plan sketched, so provenance cannot drift from the number.
- In the VM, asynchronous work completes at issue; overlap between a transfer and compute exists only in the offline replay.
- Caches are modelled by sector, line and latency tier rather than as exact replacement policies, which is a stated non-goal.
- The profiler groups lanes into subgroup issues by issue ordinal, and for SPIR-V by per-lane occurrence when every issue has one lane.
- Occupancy follows the `cuda_occupancy.h` algorithm generalised to RDNA2, and the shared-memory limit is compared only where the driver grants the full carveout, since it shrinks the carveout when shared memory does not bind.
- PTX occupancy counts module-level `.shared` that the entry point may not use, and SPIR-V counts every `Workgroup` variable in the module.
- Register pressure is backward liveness over each subgroup's recorded issue sequence in 32-bit register units, a static view rather than a time-weighted hardware sample.
- Device-side child launches are not reported, so occupancy covers top-level launches only.
- Cost tables are per instruction class rather than per instruction form, so every form of a class costs the same.
- Most AMDGPU cost tables are estimate-only: the issue, FMA and ALU rates are recalled from whitepapers, the MUFU rate is assumed at a quarter of FP32, and the FP64 ratios are recalled or assumed, with probed or published values only on gfx906, gfx1012, gfx1036, gfx1150 and gfx90a.
- A finding's cycles come from the architecture's throughput bound rather than from the replay, so they are an upper-bound estimate of the cycles the resource spends.
- The replay's scheduler is round robin over ready units per partition rather than the hardware's exact policy, so only rankings and relative magnitudes are claimed.
- The asynchronous copy engine is modelled with the L1 latency floor and the compute block issues one instruction per cycle, so absolute replay cycles are low; the gap is recorded rather than fitted.
- The replay treats every taken branch to an address at or below its own as a loop back-edge, so `pipeRestart` and `Architecture.backEdgeRedirect` also apply to a backward jump that closes no loop.
- Wait counters come from one `LaunchObserver` enum and are assigned from each access's space, kind and scalar flag rather than from the backend's own counter bookkeeping.
- A try-wait's timeout hint is a suspend time in nanoseconds in PTX, while the replay treats it as cycles, so only the presence and relative size of a bounded wait are modelled.
- Warp-state sampling validation is unavailable because ncu 2022.1.1 predates sm_89, so F4 is validated by timing cp.async pipelines against `clock64` rows on the RTX 4060 Ti at a 25 percent tolerance.
- The memory model serves a request at a fixed tier latency plus a bandwidth-limited service time, not a queueing model of the memory system.
- Probe regions are per warp and summed, so their cycles can exceed the launch's wall cycles; a probe crossed while its own region is open continues that region, so an instruction that lowers to several issues and a self-loop do not close empty regions onto themselves.
- The explorer replays at most 500,000 cycles of a recorded stream, and reports a region set as partial when it stops there: a measured 0.84 s in linked JavaScript on a cluster node (1,000,000 cycles took 1.74 s), so the limit keeps one replay near a second.

## Checks for every task

- Build with sbt 2 through the running server (`sbt --client`). The modules involved are `core`, `nvidia` (`isa/nvidia`, shared by PTX and SASS), `ptxVm`, `sassVm`, `amdgpuVm`, `spirvVm`, `explorer` and `benchmarks` (`tools/benchmarks`).
- Run tests with `testOnly *` (for example `sbt --client "nvidia/testOnly *"`). Plain `test` runs only tests whose inputs changed.
- `Test/compile` for the whole build, `scalafmtCheckAll`, and `<module>/scalafix --check` on the modules touched (only hand-written files must be clean).
- `MethodSizeSuite` in `isa/nvidia`, `isa/amdgpu-vm` and `isa/spirv-vm` tests keeps hot methods under the JIT inlining size limit.
- The benchmark protocol above for any change on an execute path, observed or not.
- Never change an existing test's expectation without showing the old one was wrong.

## Validation

- **Kernel set:** the benchmark cases, conformance kernels with known behaviour, and purpose-built pathological kernels (strided access, bank-conflict patterns, divergent branches, register-heavy loops, serialised versus pipelined TMA).
- **Metric:**
  - for each kernel, the top-3 bottleneck ranking matches the hardware profiler's;
  - relative magnitudes are within a stated tolerance (start at 25%, tighten per phase);
  - each pathological kernel's defect is detected and attributed to the right instruction.
- Results are encoded as committed tests, with provenance.

## Risks

- **Observer overhead** on large kernels: keep the event stream compact (per-warp records, address compression) and allow sampling.
- **Table provenance:** vendor numbers are sparse. Probe where hardware exists, and mark the rest as estimates.
- **Async semantics:** introducing completion as an event must not change functional results. The replay is separate from execution for that reason.
- **Model drift between architectures:** keep tables data-only with per-arch tests.
- **Scope creep toward cycle accuracy:** hold the line at ranking and relative magnitude.

## Open questions

- Decided 2026-12-24: the cost model is an observer over the event stream plus offline replay, built as `TimingReplay`. It is simpler, keeps VM code paths unchanged, and models can change without recompiling semantics.
- Event stream size limits and sampling policy for long kernels.
- Which hardware profiler metrics are the reference set for each validation metric.
- How probe points map across PTX and SASS for the same kernel (line tables, labels).
