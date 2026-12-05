# Concurrency checking

Status: in progress; steps 1 to 5 are done, and step 6 is done for shared, local, and private memory initialisation and inactive lanes on NVIDIA and SPIR-V. It comes before `ecosystem-conformance.md` and `workload-corpus.md`, which need it to tell a race in a program from a defect in the emulator.

## Goal

Run a launch under a chosen, reproducible order of waves and workgroups, and report data races and undefined behaviour with the two program locations involved. The same runs check the emulator: a program that is free of races must give the same result under every order, so a result that changes with the order and has no race behind it is an emulator defect in barrier, atomic, or fence semantics.

## Current state

- Workgroups of a non-cooperative launch run on `WorkerPool` threads, so their order follows host thread scheduling, not anything a run can name. `Workgroups.Sequential` runs them one at a time, and a seeded schedule runs them on the calling thread in a seeded order.
- `Pacing` keeps running workgroups within a small step bound of the slowest once a launch polls global memory, to match NVIDIA hardware, where blocks leave a grid barrier at near-equal rates (`conformance-coverage.md` item 15).
- Within a workgroup the order is fixed. AMDGPU runs a wave until it reaches a barrier, ends, or suspends, and a resident wave yields after 64 backward branches. NVIDIA runs cohorts from a ready queue in arrival order; a cohort in a warp partition runs apart from the others until a barrier spans them.
- `ReplayDevice` replays a launch to any instruction from a memory snapshot. Replay is exact with sequential workgroups and with a seeded schedule that runs them on one thread.
- Nothing detects races. A race shows only when the fixed order happens to expose it, as the cuSPARSE `find_colors_ker` race did under host load.

## Design

### Schedules

- One schedule decides which wave or cohort runs next inside a workgroup and which workgroup runs next in a launch. The default stays today's fixed order, so normal runs keep their speed.
- **Random:** a uniform choice at each scheduling point, from a seed.
- **PCT:** probabilistic concurrency testing (Burckhardt et al., 2010). Random priorities with `d` priority change points find any bug of depth `d` with a known lower bound on probability per run.
- Under a seeded schedule every workgroup of the launch runs on one host thread. The seed, the schedule kind, the program, and the inputs then fix the run, and `ReplayDevice` can replay it. Parallelism comes from running many cases or seeds at once.
- Cross-workgroup interleaving keeps each workgroup's state and gives every unfinished workgroup one bounded slice per sweep, in the order the launch schedule picks. No workgroup can run a second slice while another runnable one waits, so a workgroup spinning on global memory cannot starve the group that sets its flag, and a cooperative grid barrier always reaches every arrival; the bound `Pacing` models therefore holds by construction without its atomic clock. A sweep in which no workgroup advances is reported as a hang. A seeded launch retains every workgroup's state, so memory grows with the grid.
- Scheduling points are barriers, yields, and ends today. Races need switches at memory operations too: shared, global, atomic, and fence instructions. ALU instructions are not scheduling points, which bounds the cost.
- NVIDIA sm_70 and newer may also reorder diverged cohorts of one warp, as independent thread scheduling allows. Older NVIDIA targets and AMDGPU keep a wave in lockstep.

### Race detection

- A race is two accesses to the same byte from different threads, at least one a write, at least one not atomic, with no happens-before order between them.
- **Shared memory:** barrier intervals. A shadow word per byte holds the last writer and a reader summary for the current interval, and a workgroup barrier starts a new interval. This is cheap and covers the common missing-`__syncthreads` bugs.
- **Global memory:** vector clocks per workgroup, in the FastTrack style, with release and acquire edges from atomics and fences. Scope matters: an atomic or fence at workgroup scope does not order accesses from another workgroup, so a scoped race is a race.
- **Warp level:** on sm_70 and newer, lanes that exchange data through shared memory without `__syncwarp` or a shuffle race with each other.
- Each ISA maps its own instructions to these events: SASS `MEMBAR` and `ATOM` scopes, PTX `.acquire`, `.release`, and scope qualifiers, AMDGPU `s_waitcnt` with cache controls and invalidates, and SPIR-V memory semantics and scope operands.
- A report names both accesses: kernel, instruction offset, source line when debug information has one, thread and workgroup, address space, allocation, and offset.

### Strict mode

- Reads of uninitialised shared memory, registers, or allocations.
- Barriers that only part of a workgroup reaches.
- Shuffles and votes that read inactive lanes, and `__syncwarp` masks that the arriving lanes do not match.
- Misaligned accesses that hardware tolerates but the ISA leaves undefined.

## Steps

### 1. Seeded order inside a workgroup

- A schedule interface in `core`, read by both interpreters at their existing scheduling points, with fixed and random kinds.
- An environment key for the schedule, generated through `GenerateEnvironment` like the other keys.
- Test first: a kernel whose result depends on wave order gives different results under two seeds, and the same result under one seed twice.

### 2. Seeded order across workgroups

- Done: a `random:<seed>` schedule reports itself seeded, and NVIDIA, AMDGPU, and SPIR-V launches run every workgroup on the calling thread as retained state advanced one slice per schedule-chosen sweep, cooperative launches and cluster launches included. A sweep visits every unfinished workgroup once, so a spin on global memory cannot starve its setter and grid barriers progress; a sweep with no progress is a hang. `ReplayDevice` takes its schedule from the checkpoint, so a seeded checkpoint replays under the schedule that made it. The fixed schedule keeps today's dispatcher and order, and `Dispatch` itself stays fixed-only; the interpreters own seeded interleaving.
- A seeded SPIR-V sweep spends one workgroup's charge budget across its invocations, so its slice stays bounded whatever the lane count.
- Test: workgroup order changes with the seed and repeats under one seed, cooperative grid barriers and cross-workgroup spin waits complete under several seeds, and a seeded replay matches its launch.

### 3. Memory scheduling points and PCT

- Done: under a seeded schedule a wave, cohort, or invocation gives up its turn after each memory, atomic, or fence instruction, and the schedule's `pick` chooses the next one inside the workgroup. AMDGPU ends a wave's slice with a `Switched` boundary at the instructions `MemoryPoints` names, NVIDIA keeps running a cohort until its next memory, fence, mbarrier, tensor, or async-copy instruction or a divergence, and SPIR-V preempts an invocation after an `OpLoad`, `OpStore`, `OpCopyMemory*`, `OpAtomic*`, `OpMemoryBarrier`, or an image, cooperative-matrix, or async-copy opcode. AMDGPU hostcalls are switch points too, and a seeded sweep across waves skips waves blocked on a semaphore or barrier until another wave progresses, so waiting waves cannot raise a false hang. ALU instructions are not switch points. SPIR-V cannot tell a private variable from shared memory at lowering, so its private accesses are switch points too. The fixed schedule consults none of this.
- Done: `pct:<seed>:<depth>` parses to `ConcurrencySchedule.Pct`. Threads get random priorities, the highest runnable priority runs, and `depth - 1` distinct change points each demote the thread that took that step below every thread demoted before it (depth is at most 4096). The launch length is unknown, so the change points fall log-uniformly over the first 2^24 steps, which keeps the bound within a small factor of a known length at any scale but is not the published bound. A thread that yields, blocks, or takes 4096 steps in a row drops below the others, so a spin cannot starve the thread that releases it. Across workgroups a PCT launch uses the random sweep.
- Done: a replay of a PCT launch from its checkpoint matches the launch, as for `random`.
- Measured on the benchmark cases (7950x under load 15, four pinned cores, JFR off, base and new alternating): the fixed schedule is not slower beyond the spread between rounds of the same build, with new/base medians of 0.84 to 1.07 over 11 cases in 4 rounds, and 1.33 for `amdgpu-alu` and 1.07 for `ptx-generic-shared`, which read 0.92 and 1.17 over 6 further rounds, so the host load dominates those two. Allocation per operation takes the same discrete values in both builds (`ptx-vector-add` 417 to 879 KB per operation). Under `random` and `pct` the single-wave benchmark kernels run at 0.7 to 1.3 times the fixed time, except `spirv-execution` at 2.6 and 2.7 times, and multi-warp NVIDIA kernels of 1024 lanes (`nvidia-control-flow`, `ptx-calls`) at 0.97 to 1.06 times. No benchmark case has more than one wave per AMDGPU workgroup or more than one invocation per SPIR-V workgroup, so the cost of a seeded multi-wave AMDGPU or multi-invocation SPIR-V launch is not measured.

### 4. Shared-memory races

- Done: `GEMSTONE_CHECKS=races` turns on barrier-interval detection on NVIDIA (SASS and PTX), AMDGPU, and SPIR-V, and `fail` makes a launch that raced fail with a fault. The key is a comma-separated list, so `strict` can join it in step 6. With the key unset no shadow is built.
- One `SharedRaceShadow` per workgroup keeps, per shared byte, two writers and two readers from different lockstep units, and a workgroup barrier starts a new interval by bumping an epoch. The shadow holds no more bytes than the workgroup's shared size, and accesses outside it are not tracked. Two records of a kind are kept in slots; a newer access from the same unit, or one that a thread ordered after the older record makes, replaces or refreshes it, and a third unrelated access moves to a spill table with one entry per unit and kind that costs 64 bytes, is bounded at 16 MiB per workgroup, and reports once when it is full. Each record carries the shadow's logical time when it was made, and each lockstep unit keeps a view of the time up to which it has learned of every other unit. A barrier among only some threads, and a named barrier on AMDGPU, joins the views of its participants over the workgroup's real thread count and orders only them, so a thread that did not take part still races with the participants' earlier accesses. A completed NVIDIA mbarrier phase orders an access after the phase only for the threads that waited on it, and only after what each arriving thread had accessed and learned when it arrived or completed a transaction, which the ticket of that arrival stores, so an unrelated thread and anything the arriver did later still race. Atomics race with plain accesses only.
- NVIDIA hooks cover tensor memory chunk loads, tensor box transfers (attributed to the issuing lane), and warpgroup matrix operand reads (attributed to the first lane of the warpgroup).
- Lanes of one warp or wave never race with each other here, because they run each instruction together. Warp-level races on sm_70 and newer belong to step 5 or 6.
- A report goes to the task's stderr as a print event and names kernel, workgroup, both threads, both instruction offsets, and the shared offset. Neither loader keeps source line tables, so no source line is named.
- SPIR-V counts a control barrier whose semantics name workgroup memory, with or without ordering bits. Shared memory of another CTA in a cluster is not shadowed.
- Test: per ISA, a reduction that misses a barrier reports a race, the same reduction with its barrier and a kernel with shared atomics report nothing, and with checks off no shadow is built.

### 5. Global-memory races

- Done: `GEMSTONE_CHECKS=races` also turns on global detection on NVIDIA (SASS and PTX), AMDGPU, and SPIR-V. With the key unset no global shadow is built, and an access costs one null test.
- One `GlobalRaceShadow` per launch keeps a vector clock per workgroup, as in FastTrack, and a `GroupRace` handle per workgroup. The workgroup is the unit of order, so two threads of one workgroup never race here, and intra-workgroup global races stay undetected. A report names the kernel, allocation, offset, both workgroups and threads, and both instruction offsets.
- The shadow covers only allocations that a launch touches. A page holds 4096 guest bytes in 8-byte granules with four access records each, and is built lazily up to the highest granule touched. The address is located in its allocation first, so an address outside every allocation builds nothing. A record that a newer access dominates is replaced, and when a fifth workgroup touches a granule whose four records all stay needed, the evicted record moves to a spill table that keeps the latest access of each workgroup and kind, so the shadow never forgets an access that is unordered with a later one. A spill entry holds the accesses of one workgroup that share a time, epoch, kind, and scope, merges only their byte masks, and costs 96 bytes. All pages and spill entries of every launch in one task together hold at most 1 GiB (14 bytes of shadow for each tracked byte, 256 bytes for each page, and 96 for each spill entry), a launch gives its bytes back when it returns, and the first access past the limit is reported once and leaves the granules it cannot hold unchecked. A page locks itself, so pool threads and a seeded single-thread run use the same code.
- A release publishes the group's clock at an address and ticks, and an acquire at that address joins it. Release and acquire fences snapshot and join the clock around strong accesses, and sequential fences order by the real-time order they ran in. A strong access (atomic, or a load or store the ISA orders) races with another only when the scope of one excludes the other workgroup, and a newer strong access replaces an older record only when both workgroups share a cluster, so a cluster-scoped access later in the cluster of the newer one is still checked against the older; a plain access races with any unordered access. Scopes are workgroup, cluster, and device, and system collapses to device.
- A cooperative grid barrier advances an epoch that orders every earlier access, a cluster barrier joins the clocks of the cluster's workgroups, and a completed mbarrier phase orders earlier shared accesses only for the threads that waited on it.
- PTX reads ordering from `.relaxed`, `.acquire`, `.release`, `.acq_rel`, `.sc`, `.volatile`, and scope qualifiers on `ld`, `st`, `atom`, `red`, and `fence`; `membar` is a sequential fence. SASS reads `STRONG` with `CTA`, `SM`, `GPU`, `VC`, or `SYS`, and `MEMBAR` and `CCTL.IVALL`; an acquire or release access is a strong access plus a fence. Both carry the code in a side table keyed by source address, like the schedule markers. Asynchronous bulk stores count as plain writes.
- AMDGPU has no scope bits on global accesses, so the mapping follows the idioms. A coherent load and an atomic are strong at device scope, a cache invalidate is an acquire fence, a writeback invalidate is both, and a `vmcnt` or `vscnt` wait to zero after a global store or atomic is a release fence that the next store publishes. A wait on `lgkmcnt` alone gives workgroup scope and so no edge. GDS barriers are not modelled.
- SPIR-V atomics are strong, with the scope operand and the acquire and release bits of the semantics. An edge reaches global memory when the semantics name Uniform, CrossWorkgroup, or Image memory, or no storage class at all; semantics naming only Workgroup or Subgroup memory give none. `OpMemoryBarrier` is a fence.
- Surface and texture accesses, and the device runtime out-parameters and printf argument reads of the NVIDIA built-in calls, report as plain global accesses of the issuing lane. A reduction on a surface reports as an atomic.
- Scalar AMDGPU accesses are attributed to lane 0. A race inside a vendor library is reported like any other. Warp-level races stay in step 6.
- Tests: per ISA, a last-block reduction without a fence reports a race and with the fence reports none, a flag at workgroup scope reports a race and at device scope with release and acquire reports none, a kernel of atomics reports none, checks off builds no global shadow, and an address outside every allocation builds no page. Core tests cover the clock rules and concurrent threads.

### 6. Strict mode

- Done for the first three families under Design, "Strict mode": `GEMSTONE_CHECKS=strict` joins `races` and `fail` in the key and turns on the checks below. `fail` fails the launch on a strict finding as it does on a race. A finding prints once per instruction and kind to stderr through `StrictMonitor`, with the cap and notice of `RaceMonitor`, and names kernel, workgroup, thread, and instruction offset. With `strict` unset no `InitShadow` is built and each hook costs one null comparison.
- Uninitialised memory: an `InitShadow` keeps a bit per byte of the workgroup's shared memory, sized by the allocation, so an access outside it is not tracked. NVIDIA (SASS and PTX) marks every write at `VMWorkgroup`'s two shared write paths, which cover stores, atomics, `cp.async`, tensor box transfers, and mbarrier initialisation, and checks each read and atomic at the race hooks. AMDGPU marks and checks LDS at the same hooks as the race shadow, and SPIR-V does so for the Workgroup aperture, where a variable with an initialiser (`OpConstantNull` under `VK_KHR_zero_initialize_workgroup_memory`) counts as written, because `OpVariable` makes the initialiser "the initial value of the variable's memory content". A `SparseInitShadow` covers storage that has no fixed allocation to size a bitmap by: a page of 4096 bytes is allocated by its first write, a read never allocates, and an address outside the declared limit is not tracked. NVIDIA keeps one per lane for local memory (marked in `VMWorkgroup.writeLocal`, checked at the local read hook), AMDGPU keeps an `InitShadow` over the scratch ring (marked in `PrivateSegment.Ring`, checked at the scratch read hook), and SPIR-V keeps one per invocation over the private aperture, which holds Function variables and Private globals. A SPIR-V Function variable is cleared when it is allocated, because the arena reuses the bytes of a returned call, and a Private global without an initialiser starts unwritten. Per the `OpVariable` text, a variable without an initialiser has a "poison" value. Registers and global allocations are not tracked: registers are a design note below, and global allocations are the next task, which uses the allocation lookup of the global race shadow. Shared memory of another CTA in a cluster is not checked, which matches the race shadow.
- Partial barriers: no ISA reports a barrier that completes without threads or waves that ended before it, because each ISA text makes that defined or leaves it unstated. PTX defines it: `barrier.sync` waits for "non-exited threads of all other warps participating in the barrier", and `exit` releases "barriers exclusively waiting on arrivals from exited threads". The AMDGPU instruction set XML says only "Synchronize waves within a threadgroup", and the LLVM AMDGPU execution synchronisation document says a thread that ends drops the workgroup barrier it joined, which is the PTX reading, so the emulator's tolerance of ended waves stays and strict mode does not report it. SPIR-V already fails a workgroup barrier that part of the workgroup left (`InvalidRequest`, "collective participation diverged within a workgroup"). A barrier with an explicit thread count is partial by design and is not reported. NVIDIA over-counts a partly exited warp at a named barrier with an explicit count, and `BarrierKey.Warp` is keyed by pc, so two `__syncwarp` call sites with one mask do not meet; both are base behaviour outside this step.
- Inactive lanes: on NVIDIA, a `shfl.sync` whose source lane is live but not executing it or outside the member mask (PTX: "results are undefined if a thread sources a register from an inactive thread or a thread that is not in membermask"), a `vote.sync` or ballot whose mask names such lanes, a `bar.warp.sync` mask that leaves out an arriving lane, and two arriving lanes that name each other with different masks. Exited lanes are not reported, because PTX excludes them from the mask. On SPIR-V, a subgroup shuffle (`OpGroupNonUniformShuffle`, the xor, up, down, rotate, and quad forms through the same resolver) whose source invocation lies outside the subgroup or did not reach the instruction: the specification makes the result poison "if Invocation Id is not part of the scope restricted tangle, or is greater than or equal to the size of the scope".
- Not done: misaligned accesses. NVIDIA already faults on them, as hardware does (`VMMemoryAccess.misaligned`). The AMDGPU instruction set XML (`AMD_GPU_MR_ISA_XML_2026_08_06`) does not state an alignment rule or what `ds_bpermute` returns for an inactive lane, and the SPIR-V lowering drops the `Aligned` memory operand, so there is nothing to check against in the first case and nothing to read in the second. AMDGPU inactive-lane reads are not done for the same reason.
- Not done: registers on PTX. A defined bit per virtual register needs a third lane kind beside the plain and observed lanes of `VMFramePool` (and its combination with the observed kind), a reporter that reaches the context for the thread and instruction, and a reset in `VMLane.clear`. The larger problem is false positives: LLVM lowers an `undef` operand of a `selp` or a phi copy to a read of a register that no path wrote, so a correct program reads undefined registers. Follow-up, not done: run the T294 corpus with a read-only counter of unwritten register reads, which reports nothing, and decide from that count whether a report can avoid false positives. That measurement belongs to step 7. SASS stays out because compilers read undefined registers on purpose.
- Limits: SPIR-V strict and race findings name the index of the instruction in the module's instruction list, not a source offset or opcode, because `VMProgram` keeps no word offsets and the finding format is shared with the race monitor.
- Tests: per ISA, a kernel that violates each implemented check reports it naming the instruction, a correct version reports nothing, and with `strict` off no `InitShadow` is allocated. The warp-level race part of this step belongs to a separate task.

### 7. Corpus runs

- Run the conformance workloads under a set of seeds. A case that changes result with the seed and reports no race points at the emulator. A case that reports a race points at the program or library.
- Add a bounded seeded workload to CI.

## Checks

- Test first, seen failing, for behaviour changes.
- The fixed order stays the default, and the full test and conformance runs stay as they are.
- The vendor conformance test suites are written to be free of races, so a race report or a seed-dependent result on them is investigated as an emulator defect first.
- Failures stay red.

## Risks to confirm

- Cost of shadow memory for global allocations of several GB. Shadowing only the allocations a launch touches may be enough.
- AMDGPU expresses ordering through cache controls and wait counts rather than scoped instructions, so mapping it to scopes needs care per generation.
- Spin loops under a random schedule can run for a long time before the waited-for wave runs. The yield on backward branches bounds this, but the bound may need to be part of the schedule.

## Non-goals

- Weak memory behaviour beyond sequential consistency, such as store buffering. Race detection already reports the missing synchronisation that such behaviour would expose.
- Host-side races between API calls and streams.
- Proving a program free of races. A clean run covers the schedules it ran.

## Open decisions

- Whether a race inside a vendor library fails a run. Recommendation: report it, and fail only for code the suite compiles, the same split the floor check uses.
- Schedule key format. Recommendation: one key with `fixed`, `random:<seed>`, and `pct:<seed>:<depth>`, and a separate key that enables race and strict checks, so a seeded run without checks stays cheap.
