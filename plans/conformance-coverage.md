# Conformance Coverage Follow-up

Status: open. Items deferred from the vendor-suite and coverage expansion of the conformance project (tiers `short`, `long`, `xlong`, `all`; vendor test suites; PTX-only CUDA artifacts; device printf; AMD image sampling; cross-program calls; RPC heartbeats). Everything this work needs to know is in this file.

## Standing rules

- No known reds. A failure is root-caused and fixed in the emulator or a shim. Skips are only for genuine capability gaps the test itself detects, or that follow from a toolchain or device capability, never from a hand list of failing cases.
- A bug found through conformance also gets a unit or regression test in the owning module (Scala for VM bugs, native ctest for shim bugs), red before the fix and green after.
- Heavy local work runs under `systemd-run --user --scope -p MemoryMax=<cap> -p MemorySwapMax=0`. Emulation runs use `CONFORMANCE_JOB_COUNT` explicitly; the CLI default (`processors / 2`) does not account for per-case memory.

## Verification still owed

CI runs the `xlong` tier on the complete profile. Locally the merged tree passed conformance host ctest, native ctest, the Scala suites of every module, `conformance/codestyleLint`, `bonsaiAnalyse`, `lintSources` apart from 10 findings of bonsai rules that wait on bonsai tuning (CI does not load bonsai), and container builds of `hip/gfx1150`, `cuda/sm_120` and `openacc/sm_120`. Still owed:

- The remaining complete-profile container builds (still owed locally) and the package size check: the complete-profile package of CI run 48251395005 (`e7800eee`, 40G unpacked) is 5.85 GiB packed with `zstd -12 --long=31` (`Package.cmake`), and 6.13 GiB re-packed from the same tree with `--long=30`; the 10G limit holds with room to spare. The last recorded figure was 4.69 GiB at `--long=30`.
- The release tier `all` on emulated targets: the Level Zero CTS from about case 8896 (the earlier families are fixed, see item 1), the remaining 1 GB SVM variants (item 2), all `[release]` CUDA samples on `cuda-sass/sm_70`, `cuda-sass/sm_50` and metal `cuda-sass` (metal is a host with an RTX 5070 and gfx1150 that this lane cannot reach: blocked).
  2026-12-10: the `[release]` vendor CUDA sample workload (`vendor_cuda_*`, specs `[release]`) passed 27 of 27 on `cuda-sass/sm_50` in 969 s and 28 of 29 on `cuda-sass/sm_70` in 1550.4 s; `vendor_cuda_sample_globalToShmemAsyncCopy` timed out after 1200 s and needs triage.
- Done: `vendor_cuda_sample_globalToShmemAsyncCopy` was sized for emulation (T379, 2026-12-11). It runs 256x256 matrices with nIter = 5, as other samples are sized, because at 1280x1280 over 101 launches it could not finish in its 1200 s case budget on sm_70. On sm_70 neither `cuda::memcpy_async` nor `cuda::barrier` emits an asynchronous instruction (the artifact cubin has no LDGSTS, DEPBAR or SYNCS; CCCL uses cp.async only from sm_80), so it was a plain synchronous GEMM: the SASS VM took 1.8 to 2.1 s of CPU per block (about 43 000 warp instructions/s), 800 s per launch and about 84 000 s for the case, where a V100 runs one launch in 4.6 ms. At the new size `cuda-sass/sm_70` (4.5 s), `cuda-ptx/sm_70` (5.0 s) and `cuda-sass/sm_89` (4.2 s) pass emulated, and the reduced kernel self-verifies on a V100 (0.051 ms per launch, no mismatches).
- `cuda-ptx/sm_70` emulated.
  2026-12-10: the `[release]` vendor CUDA sample workload on `cuda-ptx/sm_70`, shard 0/2, passed 11 of 11 cases in 214.1 s. Shard 1/2: 9 passed, 1 failed of 10 in 1321.6 s; `vendor_cuda_sample_globalToShmemAsyncCopy` timed out after 1200 s, the same case that times out on `cuda-sass/sm_70` (it passes on `sm_50`).
- A wide emulated pass over SASS programs after the warp partition changes (item 13) and the legacy address rewrite (item 8).
- One report mentioned a `hip/gfx908` complete-profile failure at `conformance/artifacts/Assemble.cmake:263` (`artifacts/hip/gfx908/artifact.toml`) without a log. Checked in CI run 48251395005 (now finished, so its logs are available): shard `amd-4` builds `hip-gfx908 hsa-gfx908 hsa-gcc-gfx908`, and its log shows `[5/8] Building hip-gfx908 conformance artifact` and `-- Relocation verified: /output/hip/gfx908 with /output/hip/support-gfx908` with the job concluding success. The reported failure is not reproducible.


## Items

| # | Item | Where | Size | Status |
|---|---|---|---|---|
| 1 | Level Zero `all` tier from about case 8896 | `conformance/cts/levelzero`, `native/levelzero` | L | known families fixed; run owed |
| 2 | Level Zero 1 GB SVM case cost | `core/.../rpc/HostCoherence.scala`, `HostMemoryMirror.scala` | M | done |
| 3 | HSA queue drain bound | `native/hsa/src/runtime.cpp` | S | done |
| 4 | SPIR-V linking inside the emulator | `isa/spirv-asm` `Linkage`, Level Zero shim | M | done |
| 5 | Print text bound | `core/.../rpc/ExecutionRPC.scala` | S | done |
| 6 | gfx90a image capability in the device model | `native/hsa/include/gemstone/hsa/device_model.hpp` | S | done |
| 7 | Multiple emulated devices | emulator, all shims | L | done, with limits |
| 8 | Legacy `LEA.HI.X` auxiliary predicate | `isa/sass-vm` | M | done |
| 9 | Legacy SASS semantics without hardware evidence | `isa/sass-vm` | M | done, with the non-X `RZ,RZ` form unclassified |
| 10 | Explorer entry for `warpPartition` | `explorer` | XS | done |
| 11 | Device-lost and fault stickiness outside HIP | `native/levelzero`, `native/opencl` | S | done |
| 12 | Smaller items | various | XS | done; verification below |
| 13 | Labeled partition ballot on emulated SASS | `isa/nvidia`, `isa/sass-vm` | M | done |
| 14 | Known shim and test-harness limits | various | S | done |
| 15 | Workgroup skew and the cuSPARSE `find_colors_ker` race | `core/.../vm/Pacing.scala`, NVIDIA and AMDGPU interpreters | M | done |
| 16 | Level Zero module failures on the `all` tier | `native/levelzero`, `conformance/cts/levelzero` | S | done |
| 17 | Interpreter artifacts are not relocatable | `conformance/interpreters`, `conformance/artifacts` | S | done |

## 1. Level Zero `all` tier

The `all` tier runs all 21323 Level Zero CTS cases (`short`, `long` and `xlong` use an allow-list). Earlier runs were OOM-killed around cases 8896 to 9417 with four 1 GB SVM cases at once under a 16G scope that also held sbt. The failure families from cases 0 to 8896 are fixed:

- `ImmediateAppend*` allocate with alignment 12. The shim now rounds the alignment to the allocation granularity, as Intel's compute-runtime does (`granularityAlignment`, `native/levelzero/src/driver.cpp`).
- `SyncTimeoutParams` overshot the 2% timeout bound by the 50 us default Linux timer slack. Timed shim waits narrow the thread's slack (`TightTimerSlack`, `waitWithin` in `native/include/gemstone/command_queue.hpp`), and the driver runs these cases with no other case on the machine (`LevelzeroExclusivePrograms`, `LevelzeroExclusiveCases` in `conformance/src/suite_policy.hpp`). 282 of 282 passed at the default job count.
- fp16 atomics: 16-bit load, store and exchange work (`AtomicOps` `memoryWidth`, `AtomicSuite`).
- `zeCommandListAppendMemoryCopyTests.GivenZeroRegionParams*` (4 cases): an empty copy region is a no-op that succeeds, as in Intel's compute-runtime; the shim rejected it.

Resume the run from about case 8896 with `CONFORMANCE_JOB_COUNT=2` and a 12G scope; root-cause each new failure family.

2026-12-09: the `all` tier ran as `CONFORMANCE_CASE_SHARD=0/2` on the 3900x with two jobs and a 4 GB sbt heap: 10041 passed, 457 skipped, 4 failed, 161 not run of 10663 cases in 12330.8 s, ending on the script's 3.5 h cap (the driver marked the outstanding cases not run and returned 124). The four failures are `levelzero_cts_test_module` cases 37, 195, 197 and 199. Triage is parked: the reports are on the 3900x's local disk, and the node is drained for a hardware test. Shard 1/2 and the 161 not-run cases remain.

2026-12-10: shard 1/4 (5331 cases, two jobs) ran in 4772.6 s: 5089 passed, 239 skipped, 3 failed, 0 not run. The failures are `VerifyEventMappedTimestampProfilingTests/EventMappedTimestampProfilingTests.GivenEventMappedTimestampWhenCommandCompletesThenTimestampsAreRelationallyCorrect/0` (timed out after 960 s), `EmptyCopySignalAndWaitCheckParam/EmptyCopySignalAndWaitCheck.GivenEmptyCopyWhenSignalEventIsSetWhenSecondCommandIsExecutedThenWorkFinishes/2` (exit status 1) and `zeDeviceMakeImageResidentTests.GivenMultipleThreadsWhenMakingImageResidentFollowedByEvictThenSuccessIsReturned` (exit status 1). Not classified yet.

Shard 3/4: 5109 passed, 221 skipped, 1 failed, 0 not run of 5331 in 4447.8 s. The failure is `levelzero/julia_babelstream_oneapi/discovery`: the prebuilt wrapper script does `cd /home/runner/work/gemstone/gemstone/target/conformance/interpret...`, the CI build path, so the interpreter artifacts are not relocatable; this is an artifact-relocation limit, not a kernel defect.

Shard 0/4: 5091 passed, 240 skipped, 1 failed, 0 not run of 5332 in 4481.1 s, again only `levelzero/julia_tests_oneapi/discovery` (same relocation limit). Every Level Zero kernel case in this quarter passes, which also covers the 161 cases the capped 0/2 run left not run.

Shard 2/4: 5114 passed, 217 skipped, 0 failed of 5331 in 4225.2 s. With 0/4, 1/4 and 3/4, the whole `all` tier has now run across quarter shards on the complete-profile package. The three kernel failures from 1/4 (event mapped timestamp timeout, empty copy signal/wait, image resident multithread) are still to classify.

Classification of the three 1/4 failures (2026-12-10), two still open:
- `VerifyEventMappedTimestampProfilingTests/EventMappedTimestampProfilingTests.GivenEventMappedTimestampWhenCommandCompletesThenTimestampsAreRelationallyCorrect/0`: `zeCommandListAppendLaunchKernel` returns `ZE_RESULT_ERROR_INVALID_ARGUMENT`, and the test then hangs until it is killed at 960 s.
- `EmptyCopySignalAndWaitCheckParam/EmptyCopySignalAndWaitCheck.GivenEmptyCopyWhenSignalEventIsSetWhenSecondCommandIsExecutedThenWorkFinishes/2`: the fill check counts 128 mismatching bytes where 0 are expected.
- `zeDeviceMakeImageResidentTests.GivenMultipleThreadsWhenMakingImageResidentFollowedByEvictThenSuccessIsReturned`: `zeContextMakeImageResident` and `zeContextEvictImage` returned `ZE_RESULT_ERROR_UNSUPPORTED_FEATURE` because neither was in the context DDI table. Fixed 2026-12-11: both are implemented (`contextImage`) and covered by a native test; red before the fix (null DDI entries and `ZE_RESULT_ERROR_UNSUPPORTED_FEATURE`), green after (686/686 native tests).

2026-12-11: with the `levelzero` artifact rebuilt locally at HEAD (594 s, relocation verified), a targeted rerun of the three cases gave 8 passed, 2 failed of 10 in 960 s. The image residency cases pass; the mapped timestamp case still times out at 960 s and the empty-copy fill case still fails.

2026-12-11: of the two Level Zero `all`-tier failures still open, the mapped-timestamp one is fixed and the empty-copy one is an upstream CTS expectation bug. `VerifyEventMappedTimestampProfilingTests/EventMappedTimestampProfilingTests.GivenEventMappedTimestampWhenCommandCompletesThenTimestampsAreRelationallyCorrect/0` runs an immediate command list on the default context while its event pool is on a fresh context; the shim rejected an event from another context with `ZE_RESULT_ERROR_INVALID_ARGUMENT` before recording the launch, so the event never signalled and the case hung. Intel accepts events across contexts (probed on the Arc A750), so the shim no longer checks the event's context (`retainCommandEvents`, `listSignal`, `listWait`, `listResetEvent`), and the case passes emulated in 1.17 s. `EmptyCopySignalAndWaitCheckParam/EmptyCopySignalAndWaitCheck.GivenEmptyCopyWhenSignalEventIsSetWhenSecondCommandIsExecutedThenWorkFinishes/2` fills with a 4-byte pattern `0x8` and expects `0x08080808` per int, but Level Zero repeats the pattern bytes, so the correct content is `0x00000008` per int; the Arc A750 writes exactly that in the same empty-fill-then-wait sequence and the shim matches it, so the case fails on its own expectation and stays open as an upstream level-zero-tests bug.

## 2. Level Zero 1 GB SVM case cost

Done. The host mirror fetches page windows with sequential readahead up to 1 MiB (clamped to registered allocations), is sharded by page into 64 locks, batches `prepareReads`, and keeps workgroup-or-narrower atomics on host memory in the mirror (`HostMemoryMirror.scala`, `HostCoherence.scala`, `AddressSpace.atomicModifyLocalValue`). The client replies with the readable runs of what the server requested (`readableExtent`, `native/rpc/completion.cpp`); unreadable bytes fault. `svm_to_usm_non_atomic`, `svm_to_usm_atomic` and `usm_to_svm_non_atomic` (1 GB) pass in 149 to 161 s at load 11 to 20. The other `_1GB` variants (immediate, 2KB tails, advised or prefetched, `svm_to_svm`) are part of the owed `all` run.

Speculative window bytes may be older than a later first use without an acquire or system-scope load; this is not tracked per byte.

## 7. Multiple emulated devices

`GEMSTONE_DEVICE_COUNT` (1 to 16, `native/include/gemstone/devices.hpp`) sets the device count for CUDA, HIP, HSA, Level Zero, OpenCL and Vulkan, with per-device ownership, peer access queries and identity. Level Zero honours `ZE_AFFINITY_MASK`. The conformance driver passes two devices to the cases in `LevelzeroMultiDeviceCases` and to the HIP vendor cases in `conformance_vendor_environment` (`rocFFT/multi_gpu`, `HIP-Basic/multi_gpu_data_transfer`). The ten Level Zero cases pass, except the sub-device affinity case, which skips because no sub-devices are modelled. rocFFT `multi_gpu` passes on two emulated devices; the upstream example's brick strides (`{1, 64, 8, 512}` for a 4x8x8 brick) read past each device buffer, so `conformance/vendor/hip.cmake` patches them to the compact layout, and the example's result check (also patched in) now holds.

Peer access and allocation visibility follow each API's own rules; see item 14.

## 8. Legacy `LEA.HI.X` auxiliary predicate

Done. Cache-hinted generic memory (`CV`, `WT`), MUFU, BFI, PRMT, SHF and ISET scalar forms, control-flow-target windows, call-frame proofs, the sm_50 `FSET`/`DSET` zero-flag combine, the copy-form `LEA.HI.X` predicate read by a branch guard (cuSPARSE coomm and spgemm choosing a global or shared atomic; the predicate is the same global-space test as the window form), `IMNMX.XHI`, and `FSET`/`DSET` with a condition-code register destination (`LegacyAddressRewrite.scala`, `LegacyFlowGraph.scala`, `VMIntegerCompiler.scala`, `VMFloatingCompiler.scala`; `GenericMemorySuite`, `ConditionCodeSuite`, `MinMaxSuite`, `LegacyVideoSuite`). All 3997 kernels in the 107 sm_50 cuSPARSE cubins build. The four sm_60 libcudacxx programs pass emulated.

Hardware evidence (x1e GTX 1050 Ti Max-Q, sm_61, driver 580.196.07, 2026-12-10): `FSET` and `DSET` with a register `.CC` destination write the mask and condition-code nibble the emulator models, and a bare `IMNMX.XHI` leaves the flags a following `IMNMX.U32.XLO` reads (`HardwareGoldenSuite` "sm_61 hardware: FSET and DSET with a register condition-code destination define the saved nibble", "sm_61 hardware: IMNMX.XHI without a condition-code destination leaves the flags IMNMX.XLO reads"). The copy-form `LEA.HI.X` predicate stays inferred: on the card the copy form and the window form agree and read true for every probed address, from null and sub-4 GiB values up to full-range 64-bit ones, while the emulator's own generic layout classifies low addresses as shared or local and its branch path on the high rows did not match the card, so the raw predicate is not reproduced. BRX indirect calls push empty frames and `RET` does not record the BRX return site; the proof stays conservative there.

A wider probe across architectures found library kernels using `TEX.LZ` with a handle outside the kernel arguments (about 1142 kernels), `CCTL.E.IV` (322), `SGXT.U32` (108) and `SR_SWINLO` (44). None of them is known to be reached by a program the conformance suite runs.

## 9. Legacy SASS semantics

Done, with one form unclassified. `IADD3` with a zero condition-code destination (`IADD3 RZ.CC, a, b, c`) is a legal encoding: ptxas emits it when only the carry of a low word is needed, and the following `IADD3.X` reads that carry. The emulator rejected it; it now accepts a zero destination in the producing and consuming forms and computes into a scratch register (`VMIntegerCompiler`). Hardware rows for that form and for the `.X` set idioms with `RZ` operands on sm_35 (GT 710, driver 470.256.02), sm_61 (TITAN X, driver 580.196.07) and sm_70 (V100, driver R550) are in `HardwareGoldenSuite` ("sm_61 hardware: IADD3 RZ.CC leaves the carry IADD3.X reads"; "sm_35/sm_61/sm_70 hardware: the 64-bit loop test follows the condition code"; "sm_35/sm_61/sm_70 hardware: a set with one RZ operand after IADD RZ.CC"). The non-X `RZ,RZ` form was patched into a cubin by hand: it read as an operand comparison, but the patched predicate consumer followed with only one slot of distance, so the result cannot be told from a stale predicate read and the emulator is unchanged. The sm_35 trap-mode listing in the texture fixtures: the GT 710 faults on a trap-mode surface reduction (CUDA_ERROR_ILLEGAL_INSTRUCTION) at in-range and out-of-range coordinates, while zero and clamp modes succeed in range and fault out of range, so the fixture's `SURED...TRAP` is a fault as the suite models. Exclusive WARPSYNC groups run one at a time to the convergence barrier on hardware (RTX 4060 Ti, sm_89, driver 620.85.02), and the NVIDIA interpreter now pins a group of an exclusive partition until a convergence barrier spans it (`WarpSuite` "hardware: exclusive WARPSYNC groups run one at a time to the convergence barrier").

## 12. Smaller items

Done: `conformance/vendor/hip/cases.cmake` holds the case loop; `matchesDft` is O(N log N) (radix-2 and Bluestein) with an error bound that scales with `log2 N`; ptx-vm tests use legal `sured` forms; `conformance/vendor/hip/offload_targets.cmake` replaces the Python target scan; helper-level negative checks in `conformance/tests/reference_test.cpp`. HIP launch-time kernel build failures keep returning an error from the launch; only execution faults abort the process.

Verified: rocFFT `callback` passes emulated on gfx1030 and gfx90a. With a perturbed callback it fails on emulated and metal gfx1150; a perturbed rocFFT output fails `matchesDft` on metal; unperturbed, both pass on metal. libcudacxx `group_memcpy_async_16b` timed out at 400 s on `cuda-sass/sm_75` and `sm_120` because SASS kernel compilation scanned the instruction list per lookup (`VMCompiler`); with indexed lookups `sm_120` passes in 23 s and `sm_75` in 28 s. `sameMean` took its standard error from the device variance, so a single outlier widened its own threshold; it now uses the host variance, as the null hypothesis allows. `matchesDft` prints the observed error and its bound, and a NaN output fails. On metal gfx1150 the worst correct output, `rocFFT/callback`, sits at 0.094 of the bound without the factor 64; `complex_complex` at 0.019; `complex_real` and `real_complex` are exact (one run each). Cold-cache PTX JIT of the clang unified module takes about 12 minutes on the metal RTX 5070; the driver's JIT warm-up absorbs it (718 s against its 7200 s bound), after which the 1005 timed `cuda-ptx-clang` unified cases reuse the 341 MB cache and finish in 437 s, the slowest in 10.6 s.

## 14. Known shim and test-harness limits

Done. Neither limit remains.

- 8- and 16-bit host atomics used to fault when their aligned 32-bit word extended past the allocation. Host atomics now keep the atomic's own width (1, 2, 4 or 8 bytes) through the host mirror and the native compare-exchange, so an atomic at the end of an allocation stays inside it (`HostSubwordAtomicSuite`).
- Peer access used to be enforced at the memory access only for HSA and hsakmt allocations, and `hipDeviceDisablePeerAccess` did not revoke a grant. Every shim now names its launch device and registers each allocation's device set, following each API's own rule:
  - CUDA and HIP device memory belongs to its device until `cuCtxEnablePeerAccess`, `cudaDeviceEnablePeerAccess` or `hipDeviceEnablePeerAccess` grants a peer access, and `cuCtxDisablePeerAccess`, `cudaDeviceDisablePeerAccess` or `hipDeviceDisablePeerAccess` revokes it (CUDA C Programming Guide, peer-to-peer memory access; HIP peer access API). A grant is directed from the calling device to the peer device. Managed, host-pinned and registered system memory stays visible to every device, as those APIs specify.
  - OpenCL memory objects are visible to every device of their context (OpenCL specification: memory objects are created in a context and used by the devices associated with it), and a launch names its command queue's device.
  - Level Zero device memory is owned by its device and, with every device pair P2P-capable, accessible to its owner plus its peers within the context (`zeMemAllocDevice`: an allocation is used only with its context; `zeDeviceCanAccessPeer` names the peer set), while host memory is context-wide; a launch names its kernel's device.
  - Vulkan has no cross-device access in core, so memory belongs to the physical device of its `VkDevice`, and a dispatch names that device.

## 15. Workgroup skew and the cuSPARSE `find_colors_ker` race

Emulated cuSPARSE `cg` and `bicgstab` hang under host load on every SASS generation. `cusparse::find_colors_ker` (SpSV analysis) computes levels one at a time: each level ends with a grid barrier (`RED` plus an `LDG.E.CV` spin), then thread 0 of every block reads the shared queue count and stores it to `levels[l]`, then blocks append rows for the next level. If one block reads the count after another block has started appending, it stores an inflated count, rows drop out of every later level, the count never reaches the row count, and the barrier counters run off their array.

This is a data race under the CUDA memory model: nothing orders the late block's read against the other block's append. It relies on an implicit property of NVIDIA hardware, where all blocks of a launch run at near-equal rates and leave a grid barrier within about a microsecond, so the window is never hit. The emulator runs the workgroups of a non-cooperative launch on pool threads that the host can deschedule for milliseconds, which exposes it.

The emulator matches the hardware property instead of working around the library: once a launch polls global memory (a warp re-reads the same global address with an unchanged value across yields, `SpinWatch`), running workgroups stay within a small step bound of the slowest running one (`Pacing`). Unstarted, finished and host-blocked workgroups do not hold others back. `GridPacingSuite` reproduces the level pattern with one workgroup held after the barrier; it fails without pacing. Engaged launches cost about 20% more; others are unaffected. SPIR-V is not wired: its interpreter runs invocations one at a time in long slices and has no polling detector.

Two other defects showed up on the same samples. Legacy SASS read-only polling loops never yielded (`LegacyFlowGraph.pollingBranches`, `LegacySpinSuite`). `EXIT` ignored its predicate operand, so `@P0 EXIT P2` in CUDA 13.3 cuSPARSE `csrmv_v3_kernel` retired lane 0 before it added its row and every SpMV on sm_75 and newer was wrong (`VMControlCompiler`, `ControlFlowSuite`). With grid 64, `cg` and `bicgstab` now match the RTX 5070 (13 and 32 iterations) on emulated sm_50, sm_60, sm_75 and sm_120, in 32 to 96 s per case.

## 16. Level Zero module failures on the `all` tier

The Level Zero `all` run and a module-program rerun on emulated Level Zero failed five cases:

- `zeKernelSetIntermediateCacheConfigTest.GivenValidkernelHandleWhileSettingIntermediateCacheConfigurationThenSuccessIsReturned`
- `ModuleGetKernelNamesParamTests/ModuleGetKernelNamesTests.GivenValidModuleWhenGettingKernelNamesThenCorrectKernelNumberAndNamesAreReturned/{0,2,3,4}`

Done. Three defects, each reduced to a Gemstone test first:
- `zeKernelSetCacheConfig` (the "IntermediateCacheConfig" case calls it) was never wired into the kernel dispatch table, so the loader returned `ZE_RESULT_ERROR_UNSUPPORTED_FEATURE`. It is now implemented (`kernelSetCacheConfig` in `native/levelzero/src/driver.cpp`, the value kept on the `Kernel`), rejecting a flag mask above `ZE_CACHE_CONFIG_FLAG_LARGE_SLM | ZE_CACHE_CONFIG_FLAG_LARGE_DATA` with `ZE_RESULT_ERROR_INVALID_ENUMERATION`. Covered in `native/levelzero/test/levelzero_smoke.cpp`; the case failed 5 assertions before and all 683 native tests pass after.
- `0kernels.spv` was rejected at module creation with "invalid SPIR-V module: an OpEntryPoint Kernel is required". A valid library module may have no entry point, so `Validation.validate` applies the library requirements to an `OpenCLCompute` environment when the module has no Kernel entry point. Covered in the new `EntryPointSuite`.
- `zeModuleGetKernelNames` returned entry points in lexicographic order (`kernel1`, `kernel10`, `kernel2`, ...); the CTS expects module order. `VMLoader` keeps the entry-point order in a `SeqMap` and `VMProgram.kernelNames` returns it. Covered in `EntryPointSuite`.

## 17. Interpreter artifacts are not relocatable

An interpreter program is a shim that resolves an environment cache outside the artifact (a pinned interpreter plus a Julia depot or Python virtual environment keyed by the package's lock file). The shim embedded the cache path of the machine that configured it as its default, so a package built in CI named `/home/runner/work/gemstone/gemstone/target/conformance/interpreters` and every discovery on a run host failed with `cd: ...: No such file or directory`. This is T353's four `julia_*_oneapi/discovery` failures on Level Zero and the three `cuda-ptx/sm_89` ones (`python_numba`, `julia_babelstream_cuda`, `julia_tests_cuda`). `Verify.cmake` skipped interpreter programs because the cache deliberately stays out of the artifact, so the embedded path escaped the relocation check.

Done. `Assemble.cmake` computes the cache path relative to the artifact root from the route's own components (`../../interpreters` for `levelzero`, `../../../interpreters` for `cuda-ptx/sm_89`) and the shims resolve it against their own directory at run time, the interpreter equivalent of the `$ORIGIN` run paths; `CONFORMANCE_INTERPRETER_DIRECTORY` from the invoking environment still overrides it. `Verify.cmake` now reads every interpreter shim and fails when it names the build machine's cache. The new host test `conformance_interpreter_relocation` configures a shim in a build tree, moves it and its cache into a package layout, and runs the program: red before the fix (`cd: .../build/target/conformance/interpreters: No such file or directory`), green after. The Python environment's own references (the `bin/python3` link and `pyvenv.cfg`'s `home` and `executable`) are relative to the cache, so the cache itself can move: after a move, `sys.prefix` and `sys.base_prefix` stay under the moved tree. From the moved package tree with no `CONFORMANCE_INTERPRETER_DIRECTORY`, all five programs that failed discovery on the CI package discover again: `python_numba` (2062 cases), `julia_babelstream_cuda` (1), `julia_tests_cuda` (87), `julia_babelstream_oneapi` (1) and `julia_tests_oneapi` (64). Case runs on the RTX 4060 Ti: `python_numba inventory` and `smoke/vector_add` pass, `julia_tests_cuda core/broadcast` passes 46 of 46, and `julia_babelstream_cuda babelstream` runs. Julia depots are addressed through `JULIA_DEPOT_PATH`, which the shim sets per run: a depot moved to a new path still loads its packages from there.
