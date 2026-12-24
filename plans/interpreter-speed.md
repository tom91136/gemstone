# SPIR-V interpreter speed for the oneDNN programs

Status: closed as bounded. B1 (incremental mirror censuses) is built and measured faster and is kept; B2
(optimistic reads), A's first step (a scalar load path) and C's first step (fused op pairs) were built,
measured even, and reverted, with their numbers in Results. The 600 s case limit stays: no combination of the three options reaches the 7 times `mlp` needs, and
compiling SPIR-V to host machine code, the one lever past it, is a separate design that is not planned.
The oneDNN programs get smaller documented problem sizes that finish within the limit where such sizes
exist; that work is not done yet. The profile is the earlier one (`workload-corpus.md`, the oneDNN
interpreter bullets); the required speed-up is measured below on `mlp`. The three options are designed from
both and from the code as it is at this commit.

## Goal

Nine oneDNN HeCBench SYCL programs reach Gemstone's OpenCL device and run on the emulated SPIR-V
interpreter. Eight of them run to the 600 s case limit (blas-fp8gemm, blas-gemmEx2, blas-mxfp8gemm,
heun, mlaDecode, mlp, qkv, twell; blas-groupgemm skips itself). An earlier run profiled the interpreter on them
and found that no local change moves more than about a percent. This note designs the three structural
options - an allocation-free memory access path, lock-free or optimistic mirror reads, and a different
dispatch loop - and says which combination can finish these kernels inside 600 s.

Three of the eight now run with smaller SYCL arguments from `conformance/workloads/hecbench.toml`, each
passing or completing twice within 300 s on 4 CPUs: `blas-gemmEx2` in 253.5 s, `heun` in 242.7 s, and `mlp`
in 233.3 s (means of two runs). The other five have no smaller accepted size and stay at the limit. The
speed-up factors below are for the shipped arguments.

## Current state

The earlier profile is an 8-thread server JFR of `mlp` and `heun` at the limit: 602 s, 194,383 execution
samples, GC 3.6 s of 602, so the cost is CPU, not collection. Samples grouped by their first Gemstone
frame:

| path | share | inside it |
| --- | --- | --- |
| host-memory mirror of guest reads | 36% | settle the shard watch censuses 16.4%, acquire the shard lock 6.2%, copy the bytes 4.4%, the page attempt 3.0% |
| completion-memory read path | 15% | the per-read closure 6.6%, the thread-local run cache 4.6%, the segment split 3.7% |
| access-chain layout walk | 10.3% | `Option.getOrElse`, `None.get`, `storageTypeSize`/`runtimeType` |
| allocation address index | 9.4% | the binary search per access |
| instruction loop | 8.4% | `VMInterpreter.resumeInvocation` |
| everything else | 21% | arithmetic and control ops, invocation bookkeeping, atomics, GC |

Top allocation classes: `StampedRead` 16%, `VMMemory$Pointer` 13.3%, boxed `Long` 11.5%, `Right` 7.8%, a
`HostCoherence` lambda 6.5%, `VMValue$Address` 6.4%, `Tuple2` 6.3% + `Tuple2[]` 6.1%, `byte[]` 6.1%, `Some`
4.3%.

A fresh JFR of `mlp` alone at the 600 s limit (8 threads, this measurement) has 222,019 execution
samples in 602 s and 3.03 s of GC pause. Its hot methods are `Function0.apply$mcZ$sp` 10.6%,
`resumeInvocation` 7.1%, `ThreadLocalMap.getEntryAfterMiss` 6.9%, the per-read closure 6.7%, the address
index's `upperBound` 5.8%, `HostMemoryMirror.read` 5.4%, `ClassTag.apply` 4.2%, `Option.getOrElse` 4.0%,
`None.get` 3.5%, `scalarSlot` 3.0%, `Watch.settle` 2.3% and `HostMemoryMirror.acquire` 1.9%. Its
allocation sites are `StampedRead.apply` 17.1%, `Pointer.copy` 12.8%, `Long.valueOf` 11.9%, a
`DirectMethodHandle` allocation 11.1%, `VMValue.Address.apply` 6.8%, the by-name closure in
`HostMemoryMirror.read` 6.6%, `Tuple2` via `ArrowAssoc` 6.1%, `CompletionMemory.segments` 6.0%,
`Option.toRight` 4.1%, `ArraySeq.unsafeWrapArray` 4.0%, `wrapRefArray` 4.0%, `Some.apply` 3.8% and
`Either.map` 3.5%. The two profiles agree on the shape: the mirror, the completion read path and the
representation of pointers and reads dominate, and the dispatch loop is small.

Four local changes were each inside noise with the fixed-budget method (a fixed instruction budget, interleaved
base/head pairs): settling mirror watches from the shard state, walking access chains without the
`Option` machinery, reusing the address run cache in `locate`, and striping that cache by thread. The
OpenCL CTS work (work plan item 12) had already taken the scalar memory path's allocations out on the
untracked path (`readValueInto`, `LongRef`), which is why the remaining cost is spread over the vector,
pointer and mirror paths.

## How much faster it must get

Definition: the factor k by which interpreter throughput must grow so that a shipped case finishes
inside its 600 s limit. It is measured as the wall time a case needs to complete, divided by 600.

Measured on `mlp`, the smallest of the eight. Its shipped arguments are `3 128 784 512 10 1 1 100`: 3
layers, batch 128, 784 inputs, 512 hidden, 10 outputs, ReLU and bias on, 100 timed repeats. The program
runs 300 warm-up forwards before the timed ones, so its total is 400 forwards, and each forward is a
sequence of oneDNN GEMMs of 128x784x512, 128x512x512 and 128x512x10.

- At the 600 s limit, one case on 8 worker threads reaches the limit and does not finish,
  the same result as the earlier profile run.
- With the limit raised, 300 forwards on 8 worker threads complete in 3146.1 s (`1 passed`).
  The 400 forwards of the shipped case are the same work, so they need
  about 3146.1 * 400/300 = 4195 s.

So k is 7.0 at 8 threads. The shipped nine-program run gives each of 8 cases about one thread of the 8
(`GEMSTONE_THREAD_COUNT=8`, `CONFORMANCE_JOB_COUNT=8`), and one thread is slower than eight, so k there
is larger than 7; it is not measured. `heun` is far worse: each denoiser evaluation is two 99-channel
3x3 convolutions over 512x640, a step evaluates it twice, the case runs 18 steps per sample over 200
samples, and that is over ten thousand times the arithmetic of the `mlp` case.

## The ceiling of interpreter work

The profile above says what any change to the interpreter can remove. The three options target 79% of
samples in all; the remaining 21% is arithmetic and control semantics, invocation bookkeeping and GC,
which stay whatever the representation and dispatch. A perfect version of every option therefore gives
at most 1/(1-0.79) = 4.8 times, and each option's own bound is lower: the mirror's lock and census
settle are 22.6%, the completion path plus the layout walk and index are about 35%, and the loop is
8.4%.

k = 7.0 is above that ceiling. No combination of the three options reaches 600 s for `mlp`, and the
heavier programs are further away; the note's answer to "which combination can reach that" is: none.
The bounded close stands, and smaller documented problem sizes for the oneDNN programs are not done
yet.

## How a guest access runs today

One vector load from guest (host-mirrored) memory, which the oneDNN kernels do constantly:

1. `LoadValue.run` reaches `InvocationMachine.loadValue` (`InvocationMachine.scala:470`). The pointer
   operand comes from `InvocationValues.pointer` (`VMInvocation.scala:71`); on a fault `addressFault`
   calls `get` (`:65`), which allocates `Some` and a `VMValue`.
2. `MemoryState.read` (`VMMemory.scala:516`) wraps the access in `seen` (observer, race shadow, init
   shadow), finds no dispatch-owned storage, and resolves the guest address through
   `CompletionMemory.locate` (`CompletionMemory.scala:472`) and `AllocationAddressIndex.search`
   (`AllocationAddressIndex.scala:263`).
3. `readDeferred` -> `readSegments` (`CompletionMemory.scala:312`) -> `segments` (`:289`) resolves again,
   builds and sorts the allocation boundaries, and allocates `Tuple2`s and a `Vec`; each part goes to
   `HostCoherence.read` (`HostCoherence.scala:304`) with a fresh `StampedRead`.
4. `HostMemoryMirror.read` (`HostMemoryMirror.scala:944`) locks the touched shards, attempts the copy per
   page, and settles five watch censuses per shard on release.
5. A miss returns `AddressSpace.Pending`; the invocation records the stamp and yields, the driver serves
   the batch to the host client, and the instruction is re-run when the bytes arrive.

Per access that is several `Either`s, a `StampedRead`, a `Vec`, a byte array and `Tuple2`s, and often a
`Pointer` and a `VMValue`. The allocation list above is the same objects.

## Option A: an allocation-free memory access path

### What changes and where

1. Values. `InvocationValues.get` (`VMInvocation.scala:65`) boxes every scalar into
   `VMValue.Bits(typeId, Array(scalars(key)))`, and `lanes` (`:95`) allocates `Array(scalars(key))` for
   every scalar operand. Give the hot ops direct accessors (`scalar(key): Long`, and the existing
   `pointer(key): Pointer | Null`), let the object array hold pointers directly instead of
   `VMValue.Address` wrappers, and keep `get` for the cold and composite paths.
2. Pointers. `VMMemory.Pointer` (`VMMemory.scala:29`) is a case class of seven fields, four of them
   `Option`s, and every access chain and pointer load builds one (the largest single allocation site is
   `Pointer.copy`, 12.8%). Make the common pointer a compact record (address, pointee, storage class) and
   move the metadata (bounds, descriptors, sampler, matrix layout) to a side record, which the
   per-invocation `Arena.pointers` map (`:164`) already does for private pointers.
3. Reads. The read path allocates a `StampedRead`, a byte array, a `Vec` and an `Either` per read;
   `StampedRead.apply` alone is 17.1% of allocation pressure. Pass `(address, size, since)` as
   arguments, read into a per-invocation scratch buffer (the scalar path already does this with
   `readValueInto` and `LongRef`), and write the segment split into a reusable `ReadRangeBuffer`
   (`AddressSpace.scala:70`) instead of `Tuple2` vectors.
4. The mirror front end. `HostMemoryMirror.read` takes `allocation: => Option[HostMemoryRange]`, a
   by-name argument that closes over the stamp on every read (6.6% of allocation pressure) and
   evaluates the allocation index on a miss.
5. The run cache. `CompletionMemory.runOf` (`:119`) does a `ThreadLocal.get` per access (6.9% of samples
   in `ThreadLocalMap.getEntryAfterMiss`); the run cache can live in the worker's invocation state,
   since a worker owns its invocations.

### Invariants it must keep

- Value semantics exactly: scalar slots versus object slots, forward-reference marks
  (`InvocationValues.forwardExecuted`), and composites still stored as `VMValue.Bits`.
- Pointer metadata survives every move as it does now: address arithmetic, stores and loads, copies
  through memory, the `OpCopyMemory` relocation (`VMMemory.scala:714`), and the `Arena.pointers`
  protocol that keeps only entries whose stored address bits are unchanged.
- Faults keep their location: the same pc, lane and message.
- Every access still goes through the same coherence protocol, the same `since` stamp and the same
  retry.
- The race shadow, init shadow and profile observer see each access exactly once, in program order
  (`MemoryState.seen`, `VMMemory.scala:442`).
- Hot methods stay under the JIT size limit (`MethodSizeSuite`); a change that grows a method can lose.

### Expected gain, bounded by the profile

The removed allocations are 84% of allocation weight, but GC is 0.6% of the run, so the gain is not the
allocation volume: it is the dereference chains and megamorphic calls behind it. The samples it can
restructure are the completion read path (15%), the access-chain walk (10.3%), the address index (9.4%)
and the allocating front end of the mirror reads: about 35% in all, which is the bound. Realistic: 10 to
20% (1.1 to 1.25 times).

### Risks

- Losing pointer metadata across store and load; the `Arena.pointers` protocol is subtle.
- Growing hot methods past the inlining limit.
- The long tail of the suites (`spirvVm/testFull` is 2167 tests on the JVM, 2144 on native, 2128 on JS).

### Size

Eight to twelve files under `isa/spirv-vm` and `core`, one to three weeks.

### First measurable step

Direct scalar access in the five hottest ops only (load, store, access chain, phi, branch), measured with
The fixed-budget method: 2e9 instructions of heun, interleaved base and head pairs, an exclusive node.

## Option B: lock-free or optimistic reads in the host-memory mirror

### What changes and where

Every mirror read (`HostMemoryMirror.read`, `:944`) takes the locks of the shards it touches (`locked`,
`:810`; `acquire`, `:802`, spins 512 times and then parks), copies the bytes, and on release settles five
watch censuses per shard (`Watch.settle`, `:379`; `Shard.settle`, `:491`): five megamorphic `Function0`
calls that read the shard maps and update five `AtomicInteger`s, plus the `populatedShards` update. The
settle is 16.4% of the earlier profile's samples (10.6% as `Function0.apply$mcZ$sp` in the fresh profile) and the lock
6.2%.

Two changes, which can be built and measured separately:

1. Incremental censuses. Maintain each census count where its set changes (`Addresses.add`, `remove`,
   `include`; `accept`, `retire`, `forgetUnanswered`) instead of re-deriving it from five closures on
   every unlock. The watch then only compares a cached boolean. This keeps every lock.
2. Optimistic reads. The page directory (`Shard.pages`, `:471`) is a `mutable.LongMap` guarded by the
   shard lock, so a lock-free reader cannot even walk it safely. Design: each shard publishes an
   immutable snapshot (page number to page) through a volatile, rebuilt under the lock when it changes;
   a reader loads the snapshot, copies the bytes under a per-shard seqlock (a version bumped by every
   writer), and validates the version before using them. Valid bits and `withdrawn` limits stay in the
   locked path: a read whose bytes are not all valid, or whose stamp can use withdrawn answers, takes
   the lock as today. Writes, accepts and invalidations keep the lock.

### Invariants it must keep

- Coherence with host memory: a read returns only bytes valid for its stamp. The acquire numbering,
  `stale`/`withdrawn` claims and per-limit sets (`Withdrawn.claim`, `:426`) are unchanged; an optimistic
  read that races with an acquire falls back to the locked path and never returns a byte the locked path
  would refuse.
- No torn values: the copied bytes and the valid bits come from one state, hence the seqlock.
- The censuses stay exact. `missingCensus` and `demandedCensus` gate the `changed.await()` in
  `HostCoherence.poll` and `flushReads` (`HostCoherence.scala:68`, `:278`), and `issuedCensus` gates
  `awaitingReply`; a census wrong by one either spins forever or sleeps through a reply.
- The client exchange is untouched: `requests()`, `supply()`, `issuedAt`, and the one batch in flight.
- The race shadow, init shadow and observer see each lane access once. They are in `MemoryState.seen`,
  outside the mirror, so a retry inside the mirror must not re-enter them.
- Seeded schedules stay deterministic: the mirror never calls `schedule.pick`, and a retry never changes
  an invocation's step order. A retry may wait on the same exchange condition as today, nothing more.
- The shared-cache audit constrains it: the shard maps are shared across workers and today rely on the shard locks.
  Anything published for lock-free reading must be immutable or safely published
  (`AtomicReference`/volatile), never a mutable map read without a lock.
- Locked paths keep the ascending shard lock order.

### Expected gain, bounded by the profile

The mirror is 36% of samples; the settle and the lock are 22.6% of it, while the copy (4.4%) and the page
attempt (3.0%) remain. Incremental censuses alone could take much of the 16.4%. Combined: 10 to 20% (1.1
to 1.25 times), with 22.6% as the hard upper bound if both changes are perfect.

### Risks

- Coherence bugs under race, the hardest kind to find here; `HostMemoryMirrorConcurrencySuite` is
  long-tailed.
- Livelock under contention if optimistic retries are unbounded; they need a retry bound that falls back
  to the lock.
- Weaker memory ordering on aarch64; the seqlock needs explicit fences and a run on the aarch64 nodes.
- A snapshot rebuilt per write could cost the write-heavy paths; it needs chunked or copy-on-write
  snapshots.

### Size

Two to four files (`HostMemoryMirror.scala`, `HostCoherence.scala` and their suites), three to six weeks,
mostly verification.

### First measurable step

Incremental census maintenance only, measured with the fixed-budget method; it is small enough to land alone.

## Option C: a different dispatch loop

### What changes and where

`VMInterpreter.resumeInvocation` (`:1078`) is a while loop over `ops(at).run(execution, memory)`
(`:1103`): a megamorphic call over hundreds of `Op` subclasses (`Op.scala:169`), with pc tracking for the
race shadows, `issued` increments, an `Either` match, yielded and switching checks, and a charge every
1024 instructions (`ChargeInterval`, `:1063`; a slice is 64 charges, `:1066`).

Three variants:

- Threaded code: an integer opcode per pc and one `switch` in the loop. On the JVM that is one enormous
  method, past the huge-method limit, so it would run interpreted. Not recommended.
- Superinstructions: at load time, fuse sequences that are always adjacent (access chain + load, load +
  arithmetic, compare + branch, phi + copy) into one `Op`. A naive fused op that calls both `run`
  methods still pays two megamorphic calls; the gain comes from sharing the bookkeeping (one `Either`
  match, one yielded check, one pc update) and from the fused class being a single call site per member,
  which the JIT can inline.
- Compiling hot blocks: one `MethodHandle` per basic block, folded from the block's op handles and
  invoked per block. If the handles are constants the JIT can inline the chain after warm-up; the memory
  ops are the ones that benefit most, because it gives the JIT a chance to inline the memory path
  itself, which per-op dispatch never does.

### Invariants it must keep

- pc, label and predecessor bookkeeping used by faults and reconvergence (`InvocationMachine.enter`,
  `jump`); a fused op reports the fault of the right sub-instruction.
- Forward-reference marks, instance tracking (`tracksInstances`) and reconvergence joins.
- Preemption wherever a seeded schedule can switch (`VMLowering.everyPoint`, the `switching` array), and
  the charge accounting (`executed`, `issued`, one `TaskControl.checkpoint` per 1024 instructions, the
  64-charge slice).
- The profile observer sees one issue per instruction, with the same pc, in the same order
  (`Observed`, `:1151`).
- Collectives suspend at the same instruction boundary.

### Expected gain, bounded by the profile

The instruction loop is 8.4% of samples (7.1% in the fresh profile), so dispatch alone is bounded by
8.4% (1.09 times). The extra hope is that inlining memory ops lets the JIT remove work the profile
attributes to call overhead around the loop. Realistic: 3 to 6% (1.03 to 1.06 times).

### Risks

- Every op participates; a mistake is a wrong result, not a slow run.
- JIT behaviour is unpredictable and the fused form may be deoptimised.
- The existing loop is already written to be JIT-friendly, so the ceiling is low.

### Size

Two to six files plus tests, two to six weeks.

### First measurable step

Fuse the access-chain + load and compare + branch pairs at load time, measured with the fixed-budget method.

## Recommendation

Do not expect these options to bring the oneDNN programs inside 600 s: `mlp` needs 7 times the
throughput at 8 threads and more at the shipped one-thread share, while all three options together, at
their measured profile bounds, can give at most about 4.8 times and realistically 1.3 to 1.6.

If the goal is to make the interpreter as fast as it reasonably goes, do B first: its first step
(incremental censuses) is small, independent, and targets the single largest item in both profiles (the
census settle, 16.4% and 10.6%), and the optimistic read follows it. Then A, which removes the largest
allocation sites. Skip C: its bound is the smallest and its surface the largest. If the goal really is
600 s for these programs, the lever must be outside these three options - compiling SPIR-V to host
machine code rather than interpreting it, or keeping the limit for this corpus - and that is a separate
design.

## Decisions

- Decided 2026-12-24: the 600 s case limit stays for the full oneDNN corpus, and a SPIR-V to host machine code compiler is not planned. The oneDNN programs get smaller documented problem sizes that finish within the limit where such sizes exist; that work is not done yet. `mlp` is the smallest and needs 7 times, while `heun` and the `blas-*` programs need far more, so a plan that reaches `mlp` may still leave seven red.

## Results

Measured on `heun` from the HeCBench SYCL artifact through the emulated Level Zero device, one case per run, 8
worker threads, on an exclusive 3900x node, with the base and head trees built side by side on that node. A
pair is one base run and one head run, alternating their order; the ratio is base time / head time, so above 1
means the head is faster. No run reached the instruction budget: each ended at the program's own device-lost
failure after about 300 s. The runs therefore do not show that base and head did the same amount of work; equal
work per run is assumed.

| step | pairs | mean ratio | 95% interval | verdict |
| --- | --- | --- | --- | --- |
| B1 incremental censuses (e7afcf7be against b800467bf), wall | 10 | 1.086 | [1.055, 1.117] | kept |
| B1 incremental censuses, CPU (user+sys of the process tree) | 10 | 1.023 | [0.984, 1.062] | inside noise |
| B2 optimistic reads (09615daf0 against e7afcf7be), wall | 10 | 1.012 | [0.980, 1.045] | reverted |
| B2 optimistic reads, CPU | 10 | 1.029 | [0.990, 1.068] | inside noise |
| A1 scalar load fast path (566a7377a against e7afcf7be), wall | 10 | 1.002 | [0.961, 1.044] | reverted |
| A1 scalar load fast path, CPU | 10 | 1.000 | [0.944, 1.056] | inside noise |

Every pair of that B1 run favoured the head on wall time (10 of 10). An earlier wall-time run of the same two
trees gave 1.035 [0.993, 1.077]; pooled over both runs (20 pairs) B1 is 1.061 [1.034, 1.087]. The CPU-time
ratio moves less because the change removes lock settling and the waiting around it rather than arithmetic, and
its interval includes 1.0. B1 is kept on the pooled wall-time interval, with the equal-work caveat above.

B2 (a per-shard seqlock version bumped around every locked section, an immutable page directory published
through a volatile, and a bounded optimistic copy that falls back to the lock) moved 6 of 10 pairs the right
way on wall time and 7 of 10 on CPU time, with both intervals covering 1.0, so it was reverted and only
these numbers remain. Its optimistic path may simply be too rare on this workload, or the version bumps
around every locked section cost what the lock removal saves; the data cannot tell the two apart.

A1 (a direct scalar load path in the SPIR-V machine, skipping the `VMValue` decode when the load target is a
scalar slot) was exactly even - mean 1.002 on wall time and 1.000 on CPU time over 10 pairs - so it was
reverted too. One instruction's worth of allocation was too small a share of the run to see.

C1, the first step of option C, fused an access chain with the load that reads its result and a comparison
with the conditional branch that tests it into one `Op` at load time. This time it was measured at a fixed
instruction budget: `GEMSTONE_EXECUTION_MAX_INSTRUCTION_COUNT=2000000000`, 8 worker threads, on one
exclusive 7950x node, with the base (9c241c3ca) and head (58f32e4c6) trees built side by side there, over 10
interleaved pairs. The budget was picked from probe runs at 2e8, 1e9 and 2e9 instructions, whose case times
were 31.4 s, 70.0 s and about 110 s, so 2e9 instructions complete well before the device-lost failure the
earlier runs hit at about 300 s. All 20 runs ended with the same device-lost exception at 108.9 to 115.7 s of
case time, and none at the 600 s case limit; the case time follows the budget, so each run stopped at it.

| step | pairs | mean ratio | 95% interval | verdict |
| --- | --- | --- | --- | --- |
| C1 fused access-chain+load and compare+branch (58f32e4c6 against 9c241c3ca), wall | 10 | 0.987 | [0.971, 1.003] | reverted |
| C1 fused pairs, CPU (the run's process tree) | 10 | 0.991 | [0.978, 1.004] | inside noise |

The wall-time interval does not exclude 1.0 - two of the ten pairs went the head's way and eight the base's -
so C1 was reverted and only its tests, which pin the pair behaviour, remain. The fused step saved the loop
bookkeeping once per pair but paid for the split checks at every instruction and for the second call site
inside the fused op; on this workload the two did not pay off. The plan's advice to skip C stands.



Launches of very short workgroups are not worth a change. 10000 empty groups of one lane cost 194 to 795 ns per
group with 1 worker and 416 to 671 ns with 8 (`amdgpu-launch-time`, `ptx-launch-time`, `sass-launch-time`, and
`spirv-launch-time`, one round on an exclusive 5900X). Only SASS gains from more workers, 19%. The pacing slot that
each group claims is the largest part with 8 workers, 220 to 390 ns; allocation is the rest, and claiming groups in
blocks of 64 gained nothing. Six conformance programs were then timed per group in the server with 8 workers: OpenCL CTS
`bruteforce` and `commonfns/clamp`, HeCBench `laplace` and `streamcluster`, Torch `smoke/forward_backward`, and
Julia `core/broadcast`. None ran a group shorter than 5 us, and groups shorter than 10 us took 2.9% of the CPU time
in `bruteforce` and none in the other five. No AMDGPU or PTX program was in that sample. If short groups start to
matter, the first step is to let a worker keep its pacing slot over consecutive groups while pacing is not engaged.
