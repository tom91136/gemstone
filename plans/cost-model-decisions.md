# Cost model: decisions for the user

Collected during the autonomous drive that started on 2026-11-03. Every recommendation was accepted on 2026-12-24.

## Observed AMDGPU benchmark cost

`amdgpu-alu --observe` remains about 8 times slower than plain after the disassembler fixes, which gave about 1.1 times (operand-count table memoised per opcode, no cats `traverse` per operand, one schema computation). The benchmark compiles a fresh straight-line kernel and attaches a fresh recorder for every sample, so each sample pays the first sighting of every static instruction: interning its location and rendering its text. A real profile of one launch pays that once per static instruction.

Decided 2026-12-24: accepted as recommended. A per-program text cache that outlives the kernel and recorder would make the benchmark measure something a real profile never does, and would add cross-launch state to the VM.

Two further decoder attempts on 2026-11-06 gave no measurable gain and were discarded: array-indexed layout field lookups, and one `Field.get` per field shared between `fields` and `mods` in `decodeOperands`. JFR shows the cost spread across `EncodingField` map hashing, per-candidate `fields` maps and `BigInt` construction, `ClassTag`-driven copies, and the `encodeFields` re-encode filter in `InstructionCodec.decode`. A gain would need a different representation of encodings and fields in `decode`, which was not tried.

Measured again on 2026-12-14 under the benchmark protocol (`amdgpu-alu --observe`, 512 instructions in one wave of 64 lanes, 50 launches per sample, base and new classpaths alternating in rounds, median of 8 rounds): the observed run took 19.5 ms per sample and allocated 31.2 MB before, and 14.9 ms and 26.9 MB after, so 24 percent less time and 14 percent less allocation. With one launch per sample, the shape of a real profile, it took 8.03 ms and 9.04 MB before and 7.78 ms and 9.04 MB after, which is 3 percent less time and no change in allocation. Two changes gave the gain, each kept on its own alternating measurement: the control flow graph is built once per kernel rather than once per launch (16 percent less time, 12 percent less allocation), and a layout's fields are looked up in an array indexed by the field's ordinal instead of a hash map, with the source domain table kept per ISA (12 percent less time, 14 percent less allocation). A dense array of register uses in the recorder and a Long fast path in field placement gave no measurable gain and were discarded.

## `CodeObjectKernel` equality suppression

Removing the two unused `scalafix:CaseClassEquality` suppressions on `readOnly` and `globalMemory` exposed bonsai `unstable-equality` warnings, so the suppressions now name `bonsai:unstable-equality`. The existing comment still holds: kernels are never compared, and the arrays back VM memory without copying.

Decided 2026-12-24: accepted as recommended. Making the fields an immutable wrapper would copy the code object images on load.

## sm_89 findings report `documented`

Each finding now names the weakest source its cycles rest on. Sector and bank-conflict findings on `sm89` show `documented`, because the sector size, line size and bank layout come from the CUDA guide, even though the rates themselves were probed. Only idle-lane findings show `probed`.

Decided 2026-12-24: accepted as recommended. This is the rule the plan set out: a finding is only as trusted as its least trusted input.

## ptxas latency harvest stays out of the build

Step 2 decodes the scheduling fields from each SASS instruction, so planned issue cycles need no table. The harvested ptxas table (1008 rows, `sm_35` to `sm_121`, ptxas 11.8.89 and 13.3.73) has no consumer yet. Its generator reproduces it byte for byte from the pinned containers. Turning it into an `sbt codegen` output would make codegen fetch CUDA packages, which is a new build-system rule.

Decided 2026-12-24: keep it out of the repository until a consumer exists, such as a PTX cost fallback or a PTX-to-SASS mapping. The generator and table are in `/tmp/gemstone-cost/harvest/sass-schedule/`; at the end of the drive they move into the Nextcloud probe kit.

## bonsai `NamespaceImports` no longer flags test imports

On 2026-11-06 `<module>/Test/scalafix --check` passes for `core`, `coreJS`, `coreNative`, `ptxVm`, `sassVm`, `explorer`, `explorerJS`, `testSupportJS`, and `spirvVm` on branch `f3-cost-model`, with no `NamespaceImports` finding on `import net.kurobako.gemstone.testing.Suite`. The 304-file finding recorded on 2026-11-03 does not reproduce with the bonsai build on this host, so no test files changed for it.

## ncu version in `ProfileGoldenSuite`

`ProfileGoldenSuite.scala:15` names ncu 2026.2.1. The probe kit's `profile-soraws-uk-sm_89.tar.gz` carries a `versions.txt` recording ncu 2026.2.1.0 (build 38283040) beside the memory-counter CSV, so that header stands. The step 2 source-counter probes are a different set, run under ncu 2026.1.0.0, as `ProfileSourceGoldenSuite.scala:14` and the source tarball's `NOTES.txt` record; both headers name the ncu that produced their rows.

## AMDGPU issue cycles: LLVM's throughput rule and LDS key

Approved 2026-11-06.

Issue cycles sum `ReleaseAtCycles` per resource, divide by `NumUnits` and take the maximum over resources, as LLVM's subtarget emitter merges a sched class's write resources. That matches llvm-mca on every probed row, including `v_swap_b32` on gfx906 (2), which a per-entry maximum gets wrong (1).

LDS-DMA loads share a mnemonic with the plain load. Timing keyed by mnemonic alone gave both forms the plain cost. Timing is now keyed by mnemonic and form. A record is in the LDS form when its assembly string has an `lds` token. The VM reads the form from the `lds` modifier on the decoded instruction.

A mnemonic with plain and LDS records is keyed in each table. An LDS-only mnemonic is keyed in the plain table under its own name, and `timing` falls back to that plain row on an LDS-table miss. `buffer_store_lds_dword` is LDS-only. LLVM has no GFX10 record for it, so gfx1030 has no timing, and the gfx906 row stands in for the check.

llvm-mca confirms 10 gfx1030 LDS rows (`global_load_*` and `scratch_load_*`) at 2 cycles, against 1 for the plain forms. llvm-mca hangs on the gfx1030 buffer-load LDS form, so those keys have no llvm-mca cross-check, though llvm-mc assembles the form. No LDS record in the LLVM 23.1.0 dump carries a GFX11 or GFX12 predicate, and llvm-mc rejects the gfx1100 buffer-load LDS spelling. gfx1100 has no LDS keys.

The change moves 22 `buffer_store_lds_dword` processor entries from the LDS table to the plain table. The 22 processors are GFX8 and GFX9 targets, not only the gfx906 family. The committed file holds 602 LDS processor entries from 224 LDS table entries in 19 of 28 tables. The regenerated file holds 580 from 216 in 19 of 28.

Settled against LLVM 23.1.0 llvm-mc: the gfx1030 `global_load_ubyte` saddr form assembles, every global and scratch load and store width and address form on gfx9 to gfx12 encodes as llvm-mc does (`GlobalScratchEncodingSuite`), and the LDS spellings are the dedicated `*_load_lds_*` mnemonics with the `lds` modifier accepted only where llvm-mc accepts it.

## AMDGPU scheduling generator without Python

`GenerateAMDGPUSched` no longer embeds a Python exporter. It runs `llvm-min-tblgen --print-records` into a temporary dump, which `AMDGPUSchedRecords` reads one line at a time, keeping only the scheduling classes and fields it uses. The dump is deleted afterwards.

The former `--dump-json` route peaked at 20.6 GiB resident (21635412 KiB, 29 s wall clock) over a 574 MB JSON file. `--print-records` peaks at 1.35 GiB (1415788 KiB, 10 s).

`GenerateAMDGPUISA` no longer passes `--python` to the scheduling generator. Codegen still runs `python3` for the ACO model, which is Python source. Identical reruns give identical bytes.

## Wave64 doubling on RDNA covers VALU and address passes

RDNA issues a wave64 VALU instruction in two passes on a SIMD32. Scalar, export and branch instructions issue once per wave. The first cut doubled everything. The 2026-12-24 decision doubled VALU only and left vector memory and LDS address throughput to a measurement.

The gfx1036 probe of 2026-12-24 ran 64 independent `global_load_dword` or `ds_read_b32` per loop with 1 to 16 waves on one SIMD. With 16 waves a wave32 instruction takes 1.02 to 1.06 cycles and a wave64 one 2.03 to 2.09, for distinct and for equal addresses. A wave64 vector load or LDS read therefore takes two address passes, and the model charged one. `Architecture.addressLanes` is the lanes one pass covers, 32 on RDNA. The simulator, the static costs and the replay charge the passes to the partition. Stores and atomics were not probed and take the same rule. The other RDNA targets inherit it.

## Profile stream format 4

The NVIDIA and AMDGPU schedules both entered the stream in this uncommitted change, so the stream moves from 3 to 4 once, not twice. The report schema moves from 2 to 3 once.

The per-instruction compute pipe (`Pipe`, optional per instruction) joins format 4 for the same reason. Neither format has shipped, so the pipe adds no version bump.

## CI reds on `8e24c88a`

CI failed on the pushed commit: one lint hit, `BenchmarkProfileSuite` asking for fixtures CI cannot build, and two CUDA conformance regressions on every target. The working tree fixes all four. Evidence and notes are in `/tmp/gemstone-cost/ci/`.
- PTX `control/cuda/early-exit` hung. The reconvergence plan put a join in front of the bare `ret` that an early return branches to, so the returning lanes parked there while the rest waited for them at `bar.warp.sync`. A branch whose join block only returns, exits or traps now gets no join, as ptxas emits a plain `EXIT`.
- SASS `atomics/cuda/integer-operations` summed 1604 instead of 8256 in each block's add slot, while the grid-wide sums were correct. Cohorts interleaved through uniform-register code, so the following `VOTEU`, `UFLO` and `REDUX` ran on partial cohorts. `ExecutableProgram.runsAhead` (`e82f8b79`) prevents that interleaving: with it forced to `false`, each block's add slot reads 1604, and with it on, 8256. The `YIELD` drain was not the cause. The owed-lane workaround that first hid the sum is removed in `70a586bd`.
- Fixture-backed benchmarks now report skipped when `generateBenchmarkFixtures` has not run, as the codegen suites do for missing generated inputs.

Decision: the user approved on 2026-11-06 keeping the immediate `YIELD` drain, which matches hardware, and dropping the owed-lane design. The sm_89 probes (RTX 4060 Ti, CUDA 13.3 `nvcc` and `ptxas`) showed:
- A lane that executes `YIELD` leaves the pending convergence barrier at once, and `BSYNC` does not wait for it. The earlier premise that `BSYNC` waits for yielded lanes is false.
- `NANOSLEEP` does the same. A sleeping lane leaves the barrier, and `BSYNC` completes with one lane per mask.
- A compare-and-swap contended counter and a spin lock reach the hardware values with the immediate drain (496 and 2016 for the spin lock).
- A counted loop containing `YIELD` does not reconverge after the loop.

Applied in `20f20db8`: SASS `YIELD` lowers to `Yield`, which drains lanes from every convergence barrier of their warp at once. PTX already lowers `yield` to `Yield`, so both front ends share the rule. The approval of 2026-11-06 also covered lowering `NANOSLEEP.WARP` to the immediate drain, by analogy and without a measurement. T759 measured that form and the analogy does not hold, so it now lowers to `Spin`.

The user approved the same lowering for the unmodified `NANOSLEEP` form on 2026-11-06. It is what ptxas emits for `__nanosleep`, and the probes measured it. With one sleep before the join, the odd lanes leave the barrier and finish as `__activemask()` 0xaaaaaaaa, and the even lanes finish as 0x55555555. Without the sleep, all 32 lanes reconverge at 0xffffffff. The other sleep shapes (a store before the sleep, two sleeps, a store either side, a shorter sleep) gave the same split, three runs each. `Pause` and `pauseLanes` are removed, as nothing produces them after this change.

While testing the guarded and unmodified forms, the emulator merged yield-drained lanes back with lanes still in the barrier at the same PC, so they reconverged at `VOTE`. `VMInterpreter` now keeps drained lanes in their own partition for that step. The guarded-`YIELD` fixture (`guardedYieldSm89`) was written by hand from the sm_89 shape.

T759 ran both on the RTX 4060 Ti (driver 620.85.02) as hand-written SASS with regenerated control words, three launches each. The guarded `YIELD` gives 0x55555555 for even lanes and 0xaaaaaaaa for odd lanes, as the emulator does, and 0xffffffff where the guard holds for no lane. `NANOSLEEP.WARP` does not drain: every lane reads 0xffffffff after a sleep of 0xf4240, 0x1 or `RZ`, after two sleeps, and with a store either side. It does sleep, for about 1,000,000 cycles at 0xf4240. A bounded spin probe shows that it does not switch paths either. A side that waits for the other side's shared write never sees it in 1,000 iterations with `NANOSLEEP.WARP` or `NOP`, and sees it on the second iteration with `NANOSLEEP` or `YIELD`. SASS `NANOSLEEP.WARP` therefore lowers to `Spin`, which lets other warps run and leaves the lanes in their barriers. `NANOSLEEP.RAND.WARP.SYNCS` follows it, unmeasured, as it did before. The emulator may still run diverged paths in turn where the card would not. ptxas emits `NANOSLEEP.WARP` for `__nanosleep` on sm_75, and PTX `nanosleep.u32` still lowers to `Yield` for every target. No sm_75 card was probed.

PTX `nanosleep.u32` lowers to `Yield` in ptxVm, as unmodified SASS `NANOSLEEP` does, under the 2026-11-06 approval. `compiler nanosleep PTX lanes that sleep before a join leave the barrier at once, as on sm_89` in `CompilerExecutionSuite` pins the probe masks: 0xaaaaaaaa for odd lanes and 0x55555555 for even lanes. Before the change, every lane reached 0xffffffff. The existing PTX suites pass unedited, and `Reconvergence.scala` needed no change.

The conformance cases were not rerun locally. The integers reproduction is the test `integer atomics and CAS loops count each lane once per block and per grid` in `ControlFlowSuite`, which loads the `integersSm86` fixture. The probe passed the same listing under the immediate drain.

## Architecture audits

The user approved every audit recommendation on 2026-11-07. Evidence is in `nvidia-report.md`, `nvidia-report-2.md`, `amd-report.md`, and `amd-report-2.md`, kept with the probe kit.

A value whose cited document nobody could read is an `Estimate` naming that document, even where the value is probably right. Downloading the document upgrades it.

`gfx1251.global` stays `Inherited` from the `gfx1250` `Estimate`, not `Estimate` as audit row W7 asked, because `derived` tags every derived chip `Inherited`.

`gfx906.fp64` is an `Estimate`. The second AMD audit read a Wikipedia row that agrees with it, but not the primary source.

## Divide pipe classification differs by ISA

Integer and float divide differ across ISAs in pipe classification. SPIR-V classifies integer divide (`SDiv`, `UDiv`, `SMod`, `UMod`, `SRem`) as `Alu`, and float divide (`FDiv`, `FRem`, `FMod`) as `Mufu`, or `Fp64` at 64 bits. NVIDIA gives neither a pipe, because its divide is a multi-instruction sequence, so its cost sits in the instructions it expands to.

## sm_89 rates

Hand-written SASS streams of exactly 128 named ops between two clock reads, no loop, counts verified by disassembling the timed cubins, give the block span at 1, 4, 8, 16 and 32 warps (`sm89-rate.tsv`, `Sm89ProbeSuite`). The rate saturates at one warp per partition, and the cycles per op follow the most register reads one bank serves in an instruction.

The evidence is on the FFMA and FADD forms. An even accumulator with `R30` and `R28` reads three even-bank registers and takes 3.05 cycles; an odd accumulator takes 2.05; the mixed stream is 2.55, their mean. `FADD` takes 1.56, and pairing each accumulator's parity with a fixed operand of the opposite parity gives 1.07, the 128-lane rate. Replacing one register source by a constant-bank operand takes FFMA from 2.55 to 1.55. This is the FMA shortfall: the documented 128 lanes is reached only when no bank is read twice in a cycle, and the common three-register form averages 2.5 reads.

Single-destination streams separate the bank counts: 128 `FFMA R0, Ra, Rb, Rc` with the sources fixed. Two banks (even and odd register numbers) predict every one of them: 3.05 measured with three even sources and 3.04 with three odd, 2.05 with two even and one odd, 1.06 when all three name one register, 3.02 when the destination is also a source, and the same 3.05 for both permutations of the same three registers across the Ra, Rb and Rc slots. Four banks fail the two-even-one-odd row (predict 1, measure 2.05) and eight banks fail the all-even row. Two banks also predict the even, odd and plain FFMA rows and the FADD rows. The one row they miss is `ffma_f29` (`Rn, Rn, R30, R29`): two banks predict 2 and 1.55 is measured. No rule predicts every row, so no bank term is added to the model; the rows are recorded in `sm89-rate.tsv`. The `.reuse` flag removes a bank read. The toolchain's assembler rejects the suffix on sm_89 `FFMA` and `IADD3`, so the probe sets the bits in the encoded control word. 128 `FFMA R0, Ra, Rb, Rc` with three sources in one bank take 3.02 cycles each with no flag, 2.03 with one, and 1.09 with two or with three (`sd_reuse` rows, 2026-12-24, driver 620.85.02). Each flagged source saves one of the reads, and an op still takes at least a cycle. The model has no bank term, so it charges none of this and nothing changes in it.

`IADD3` and `SHF` keep a two-cycle floor even when bank-paired (`iadd3_cross` 2.08, `shf_cross` 2.07), so both are 64-lane units. The earlier SHF reading of 60.2 lanes is reproduced at 61.9, and the 128 of the guide is not reached by either integer form.

`DMUL` and `DADD` hold 18.9 cycles per warp-op from 4 to 32 warps, flat, which confirms the committed 19-cycle interval and is 1.7 lanes per SM against the 2 the guide gives; a `DFMA` stream reads 15.9, the documented 2 lanes, so the two forms do not share one measured interval.

The loop-overhead and SM-pair hypotheses stay refuted.

Warp loads on sm_89 run at 0.5 per SM clock for up to 8 bytes per lane, and at 0.25 per SM clock for 16 bytes per lane.

## Values kept as cited

Volta `l1` 28 keeps its published source. The decision of 2026-12-24 was to tag it `Estimate`, because no source read confirmed the Volta figure. Table 3.1 of Jia et al. (arXiv 1903.07486), read the same day, has a V100 column, and its L1 data hit latency there is 28 cycles, so the premise no longer holds.

sm_75 `dram` keeps the T4 value of 296. An unnamed Turing figure of 434, with caching prevented, disagrees with it. Decided 2026-12-24: keep 296.

`gfx1150` tensor values stay on `gfx1150`. Inheriting them from `gfx1100` would be circular.

## Limits the cost model accepts

Decided 2026-12-12: every limit below is fixed where the VM or its recorded facts can decide the right charge, rather than accepted. The approval `cost-model.md` listed as open is closed.

- AMDGPU `s_load` still records the global address space, because it reaches global memory, but the profile keeps its scalar flag and `Architecture.Latency` has a `scalar` tier. A dependent `s_load` chain over a 2 KiB constant working set, 16 unrolled hops per back-edge, min of five launches (2026-12-12), gives gfx1036 46.9 cycles, gfx906 61.7 and gfx1012 51.7. A scalar access takes that tier while its working set fits the target's first-level cache and falls to the L2/DRAM rows beyond, as the L1 tier does; a target without a scalar row keeps the global tier.
- SPIR-V structural instructions charge no issue. The VM lowering marks the ops that only move the interpreter through the module (`Next`/`Skip`, labels and merges), the mark travels in the recorded issue, and the profiler charges nothing for it. The issue stays in the stream, because the sandbox trace shows labels to the user. The marked opcodes fall out of the lowering rather than a list of names.
- A SPIR-V read of `Uniform`, `PushConstant` or `UniformConstant` memory still records `Space.Constant`, but the profiler now reads the per-lane addresses the VM already reports for one access: if the lanes addressed more than one place, the access is charged the load path (sectors, load term and global latency), and a broadcast stays free. No static analysis is added.
- The parent's read of its child-launch parameter buffer is fixed at fair cost. `MemoryState.read` takes the space to report, and the device-enqueue lowering, which knows the buffer is not a parameter block, reports `Space.Global`. Nothing has to tell it from `ld.param` by address.
- SPIR-V and PTX costs describe the VM's instruction stream, not compiled code. The profile summary states it beside the numbers: this is a property of the model, not a defect.

## amd.com documents to download

The sources report, kept with the probe kit, lists in section 4 the amd.com documents to download by hand. Downloading a document upgrades the values it backs, under the rule in Architecture audits.

Lane T735 (2026-12-23) settled what it could from documents it could open. The ROCm Instinct microarchitecture pages (MI100, MI250, MI300, MI350) give the CDNA per-CU matrix and vector FP64 rates, so those values are now `Documented`; the GCN and RDNA whitepapers and the GCN3 and Southern Islands ISA guides give the SIMD widths, LDS bank geometry and 64-byte GCN cache lines; the Kepler and RTX Blackwell whitepapers give the Kepler SMX issue count and the RTX 5080 FP16 tensor peak. The NVIDIA per-SM L1 return rate stays an `Estimate`, because no document read states it.

Still to download by hand, because www.amd.com could not be reached from the lane host:
- the CDNA, CDNA 2, CDNA 3 and CDNA 4 architecture whitepapers;
- the Radeon RX 6900 XT, RX 5700 XT, RX 7900 XTX and RX 9070 XT specifications;
- the Instinct MI100, MI250X, MI300X and MI355X specifications;
- AMD RDNA 2 and RDNA 4 documentation that states data cache line sizes.

Every value that remains an `Estimate` names in its source text the document that would settle it, or says what the read document does not give. No value was changed without a document.

## Generic aliases

`gfx9` and `gfx12` stay aliases of `gfx900` and `gfx1200`. The LLVM generic processor names are decoder targets of their own, from one table in `Target` that lists the processors each runs on; the cost model aliases each generic to its first member.

LLVM 23.1.0 `gfx12-generic` differs from `gfx1200` only by `FeatureRequiresCOV6`, a code object requirement the catalogue does not model. Timing and decode do not need it, so the alias already behaves as the generic does. `gfx9-generic` omits `FeatureMadMixInsts`, so the `gfx9` alias decodes `mad_mix` forms that `gfx9-generic` lacks. Code built for `gfx9-generic` never contains them.

Code objects with a generic mach load: the ELF mach name from `EncodingConstants.ELFMachine` refines to a target, and a generic target decodes only the encodings every member shares.

## Output review notes

- `Kernel.assembly` returns the decode error as a value instead of falling back silently, `LoadedProgram.staticCode` keeps one result per instruction, and the explorer renders a failure as `undecodable` text that bounds a rewrite window, while a launch trace names the reason beside the lowered form (`KernelAssemblySuite`).
- An unused `SRC2` on VOP3 no longer selects a literal. A source field the encoding does not read is ignored when a layout's conditions are checked, and a literal marker in it is kept through the re-encode, so `v_add_f64` with SRC2 = 255 decodes as the same 8-byte instruction and the next instruction follows. `llvm-mc` 23 disassembles SRC2 = 0, 2, 128, 254 and 255 alike on gfx906 and gfx1030, and the RDNA 2 ISA calls SRC2 the third operand, unused in VOPC forms. Canonical encodings are unchanged.
- `nvidia-control-flow --isa sass` builds its kernel for the `--architecture` target, records that target's SASS text and regenerates the control words, so the profile plans issue cycles (`BenchmarkProfileSuite`). An architecture that is not a SASS target fails with its name.
- On GFX6 and GFX7, `v_readlane_b32` and `v_writelane_b32` are VOP2 opcodes 1 and 2, which `Binary` now decodes and the encoder now emits. `llvm-mc` 23.1.6 assembles the constant and SGPR lane selects of both to the same four encodings on gfx600, gfx601, gfx602 and gfx700 to gfx705, but cannot disassemble any of them (`disassembly not yet supported for subtarget`), so the decode side is checked by re-encoding. LLVM's `VOP2Instructions.td` says of both "These are special and do not read the exec mask"; the Sea Islands ISA (rev 1.0, chapter 12) gives the VOP2 forms with Src1 = Lane Select, "Ignores exec mask" and a wavefront of 64 threads, and the RDNA 3 ISA's pseudocode takes the wave64 lane select as S1[5:0] and ignores EXEC for the VGPR read and write, so the lane select is taken modulo 64. `LaneMoveDecodeSuite` and `AMDGPULegacySuite` cover both instructions, both lane-select kinds, and the modulo and EXEC semantics on GFX6 and GFX7.
- The LLVM oracle corpus holds only encodings the Gemstone encoder also produces, so it cannot find a decode gap against `llvm-mc` output. Comparing against compiled vendor code did: 2,829,129 distinct AMDGPU instructions from ROCm 7.1.1 libraries (gfx803 compiled from source, gfx1030 to gfx1201) and 42,379,138 distinct SASS instructions from the CUDA 11.8 and 13.3 libraries (sm_35 to sm_121) found four decoder defects, all fixed: GFX6/GFX7 VOP2 lane moves were rejected, SASS address selectors were unparsable, duplicate literal-source encodings made `s_fmamk_f32` ambiguous, and 16-bit data-share operands on GFX11 lost the top bit of their register index (`ds_store_b16 v135, v146` read `v18.h`). Every other difference is a naming or formatting difference of the same encoding; the Maxwell counts are incomplete because the flat listing does not carry their bundle control words.
