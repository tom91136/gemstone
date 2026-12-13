# Workload corpus

Status: in progress. Step 1 and T42 are done. The bounded workload now meets the 300 s headroom budget (183.6 s total in the default-concurrency run). Step 2's harness is fixed: the manifest now comes from the Makefile run targets and the runtime data tree, and the emulation rerun of all 536 built programs is complete and classified (33 pass, 29 completion only, 66 fail, 408 time limit) against a hardware rerun of the same set, with 17 emulator defects recorded (the collision symbol-copy defect is fixed). The runtime defects behind asyncAllocation, atomicSystemWide, ssm, stiff-ode, vdi, sps2d and flame and the empty launches of gc and graphB_ are fixed, and these programs now run to the emulation time limit or their own check, except sps2d, which exhausts the server heap; perlin now allocates its 8.5 GB host buffer and launches its kernel. A second emulated pass over the 267 hardware-passing programs at a 60 s limit found no regression: 16 of the 17 recorded defects no longer fail, the last is bm3d's missing PNG decoder, and hungarian's second module-load cause is fixed. Step 3 has the HIP model built (486 of 554 selected benchmarks) and hardware-classified on gfx1036 (186 pass, 102 completion, 198 fail), and the emulated HIP rerun of the 288 hardware pass/complete programs is done (53 pass or complete, 235 fail, 193 of them at the 600 s time limit), the SYCL model built (517 of 543), hardware-classified on the Arc A750 (187 pass, 119 completion, 129 fail) and run on Intel's CPU OpenCL runtime as a reference without Gemstone (163 pass, 105 completion, 22 fail, 16 time limit), and the OpenMP model built (345 of 363), hardware-classified on the RTX 4060 Ti (163 pass, 93 completion, 71 fail) and run on the host CPU without offload as a reference (89 pass, 68 completion, 50 fail, 49 time limit); the Gemstone-emulated SYCL and OpenMP runs are classified (SYCL 12 pass, 16 completion, 247 at the case limit and 31 fail of 306 after the alias-layout fix and the rerun of the 192 first-run failures, with mcpr and lulesh, two of the time limits, steady progress rather than hangs as step 3 records; OpenMP 18 pass (8 completion only), 234 at the case limit and 3 fail of the 255 in the rebuilt artifact). Triage uses `concurrency-checking.md` to separate races from emulator defects. Step 5's seeded runs are done over the 62 CUDA and 53 HIP pass/complete cases: after heap-safe reruns 74 pass, 30 are time limits, 8 are program races and 3 exhaust the race shadow's memory. CI runs `hecbench-bounded` through `long` and `xlong`; `short` and the full `hecbench` workload run no more than before. Step 4's static analysis is done: 7939 CUDA sm_89 kernel rows and 3991 HIP gfx1030 kernels have a recorded result, none of the CUDA kernels is fully analysed against 3967 of the HIP ones, and the reasons are grouped in step 4; its 13-loop hardware sample on the RTX 4060 Ti is measured and compared (all 13 within 25 percent). The three remaining SYCL SPIR-V gaps are handled on the emulated route: two are fixed and one is an invalid module that the compatible policy runs (step 3). The managed-variable gap behind `hungarian` is fixed in both shims, and the gfx1030 route now selects the Radeon RX 6800 device preset.

## Goal

Add HeCBench as a conformance source: a large set of real kernels in CUDA, HIP, SYCL, and OpenMP. It widens conformance coverage, and gives `static-pipeline.md` and `rewrite-search.md` hundreds of real kernels to analyse instead of a few benchmark cases.

## Current state

- `conformance/miniapps` builds BabelStream, miniBUDE, CloverLeaf, TeaLeaf, ggml, and an ImGui scene through `conformance_miniapp`, with per-model patches and a `miniapps` workload.
- HeCBench (`zjin-lcf/HeCBench`, BSD-3-Clause) has 567 benchmarks: 566 in CUDA, 563 in HIP, 554 in SYCL, and 367 in OpenMP. It includes its own ports of miniBUDE, BabelStream, LULESH, XSBench, RSBench, and miniWeather in all four models.
- Its `benchmarks.yaml` gives each benchmark's categories, models, test arguments, timeout, and an output pattern. For many benchmarks the pattern matches a timing line, so it shows that a run finished, not that its result is correct.
- Some benchmarks take input data through DVC from an S3 bucket that allows anonymous reads.

## Design

- One pinned HeCBench commit, built through its CMake per model with the conformance compilers: CUDA through `nvcc` and Clang, HIP through `hipcc`, SYCL through `icpx`, and OpenMP through the offload routes.
- Correctness comes from each benchmark's own output. A case passes when the output reports a pass and no failure. A benchmark that verifies nothing counts as a completion case and is reported apart. The split is derived from the output on every run, not kept as a list.
- HeCBench maintains its miniBUDE and BabelStream ports apart from the upstream programs in `conformance/miniapps`. Both stay: the upstream programs cover more models, and the HeCBench copies are separate code to test.
- Workloads follow the existing pattern: a bounded `hecbench-bounded` for CI and a full `hecbench`. Sharding uses the existing regex partition policy.
- The corpus admits permissive and copyleft benchmarks. Each benchmark family's licence text is classified as permissive, copyleft, non-commercial, proprietary, or unknown. Non-commercial, proprietary, and unknown families are left out; unknown families are listed in the generated report for manual classification. The classification is generated from the licence files, not kept as a list of names.

## Steps

### 1. Build

Done for the CUDA nvcc 13.3 fatbin route at sm_89.

- HeCBench is pinned at `4426c9fbdbb5e54b3776bf04a72774f8da4973b3` by SHA256 in `conformance/dependencies.cmake`. The 53 DVC archives that the CUDA benchmarks need are derived from the `.dvc` pointers at that commit (MD5, size, and path) and pinned by MD5 and size; 919,870,463 bytes compressed. cxxopts 3.3.1 and the fmt 7.1.2 source that `src/si-cuda` fetches are pinned by SHA256, so configure needs neither git nor network.
- `conformance/hecbench` stages the pinned source, places the build-input archives, classifies every CUDA benchmark family by its licence text, and configures and builds the admitted targets with `ninja -k 0` in a nested build, one target per benchmark. The outer artifact carries only the binaries that built, plus a generated failure list with the first compiler error for each.
- Every model and the other routes remain for later steps.

Build results at this commit:

- 559 CUDA benchmark directories are listed, 555 have a permissive or copyleft licence, and 554 are selected. 537 built.
- 17 selected benchmarks did not build: diamond (`zlib.h` missing), heun (`cudnn.h` missing), minmax (`thrust::distance` is absent under CUDA 13.3), and 14 that configure skips because the image lacks their dependency: allreduce, ccl, halo-finder, miniWeather, moe-combine, pingpong, and sparkler (MPI); ge-spmm, gerbil, hbc, mmcsf, and warpsort (Boost); stsg (GDAL); xlqc (Eigen).
- axhelm is not selected because the CUDA 13.3 image has no Fortran compiler; its BlasLapack archive is not staged. It is listed separately in the failure report.
- Four families are left out by licence: cm (CC-BY-NC-3.0), vanGenuchten (Dhara non-commercial), complex (NVIDIA proprietary), and wedford (unknown, its licence file is only an apex URL). The generated classification over the 559 CUDA directories is 526 permissive, 29 copyleft, 2 non-commercial, 1 proprietary, and 1 unknown.

### 2. Run

- Run the CUDA models first with the arguments from `benchmarks.yaml`, under the bounded time limit, and classify each result as pass, fail, completion only, or time limit.
- Benchmarks sized for real GPUs that exceed the limit get smaller arguments, recorded next to the measured time that justified each change.

Triage of the first failing benchmarks on the cuda sm_89 vendor artifact, compared against the RTX 4060 Ti on this host:

- `bitpacking`: emulator defect in the CUDA fatbin loader. The `-rdc` device-link wrapper registers its linked cubin before the per-object metadata stubs; a stub at the same target replaced the linked image, so the module had no kernels and every launch failed with `CUDA_ERROR_NOT_FOUND`. The benchmark ignored the failed launches and printed FAIL for every size. The loader now keeps the first executable cubin at a target over same-target metadata stubs (`cfbdf318`, failing test in `native/cuda/test/code-mode.cpp`). With the compress loop at eight iterations, all six shipped sizes pass on `cuda-sass/sm_89` in 479.8 s and on PTX; the shipped 1000 iterations over 100M elements exceed the 600 s case timeout on `cuda-sass/sm_89`.
- `chemv` and `winograd`: the same loader defect. Both pass on hardware and, after the fix, on `cuda-sass/sm_89` (86 s and 29 s) and on PTX.
- `mdh`: the same loader defect. The benchmark's shipped inputs make its check vacuous: `gendata` sets `size[iatom]` to `natom` (5877) and `xkappa` is 0.0736, so `-xkappa * (dist - size[iatom])` is about +432 for every atom pair. `expf` overflows to `+inf` on both CPU and GPU, `fabsf(inf - inf) > 1e-3f` is false, and the program prints PASS without comparing a finite value. With `-itmax 1` and the default 1e11 instruction budget the first kernel is cut off after 61 s and the later launches fail, so the case prints FAIL in 64 s. A probe with a 1e12 budget reported 333-406 s per kernel on SASS, which exceeds the 600 s case limit for three kernels, and 20-38 s on PTX. The default `itmax 100` is dominated by the benchmark's serial CPU reference (6.4 s per iteration), which exceeds the case timeout on hardware too. No argument changes the hardcoded inputs, so the check cannot be made meaningful this way; mdh is not counted as verified and is not in the bounded workload.
- `laplace`: the same loader defect, reported as unsupported cubin text relocation `0x4a` because the per-object relocatable image was selected instead of the linked cubin. A reduced `NUM 256` build passes on both routes with the same 3185 iterations and norms as hardware (SASS 299.9 s, PTX 168 s). The shipped `NUM 1024` default needs 27,250 GPU iterations at 16 times the grid size, and its serial CPU reference alone exceeds 15 minutes on this host, so it is a time limit.

Harness correction and reclassification:

The first classification called 369 programs benchmark failures because the artifact manifest only carried the 144 `benchmarks.yaml` `test.args`. The per-benchmark Makefile `run:` targets were ignored, so 550 programs ran with no arguments (for example `adamw` and `atan2` printed their usage lines), and every case ran in its report directory, so relative data paths such as `../data/bfs/graph1MW_6.txt` did not resolve. That was a harness defect, not a benchmark failure, and it invalidated the emulator comparison for those programs.

- The artifact now generates its manifest from the pinned source: `make -n run` expands each benchmark's `run:` target, including make variables and line continuations. The `benchmarks.yaml` arguments override the run target when present, preserving the smaller upstream test configuration. Programs with no run target or with shell syntax in it are listed in `hecbench-unparsed-runs.txt`.
- The files the run target and the source literals open relative to the benchmark directory are copied into a source-shaped tree under `data/hecbench/tree/`, and the driver runs each case with that tree as its working directory. Paths that do not exist are listed in `hecbench-missing-data.txt`; most are outputs, and the remainder are sibling-model data (for example `urng-sycl`, `sobel-sycl`) or data HeCBench does not ship (`daphne`, `resnet-kernels`, `tpacf`).
- The generated tree is 1.1 GiB. The support artifact grows by that amount.
- Test-first: `conformance_hecbench` now builds synthetic Makefiles with a fixed argument list, a make variable, a missing data file, a shell target, and a yaml override, and checks the manifest, the copied data, and the two reports. The build also fails if a program whose run target returns arguments ends up with an empty manifest entry.
- The driver test runs a case in a configured directory and checks its reported working directory as well as its arguments.

Hardware rerun with the corrected manifest on the RTX 4060 Ti (535 programs; `cmp` and `si` are triaged separately):

| Result | Cases |
| --- | --- |
| Pass | 289 |
| Completion only | 189 |
| Fail | 48 |
| Time limit | 9 |

That replaces the earlier 369 benchmark failures. 478 programs pass or complete on hardware. The 48 failures are mostly missing data (`aes`, `bicgstab`, `daphne`, `deredundancy`, `egs`, `leukocyte`, `lr`, `mace`, `minibude`, `minimap2`, `mpc`, `sobel`, `ss`, `tgvnn`, `tonemapping`, `urng`, `word2vec`) and programs whose own check fails on this GPU (`assert`, `attention-paged`, `blockScan`, `channelShuffle`, `flip`, `nbody`, `storeKVCache`, `topk`, and others). `si` exceeds 32 GiB of host memory and is not run; `cmp` hangs for 600 s.

Emulation rerun with the corrected manifest:

All 536 built HeCBench CUDA programs were rerun on `cuda-sass/sm_89` in 48 interleaved shards (`CONFORMANCE_CASE_SHARD`) across the CI nodes, with the 600 s case limit. A case that exceeds the limit is a time limit, one whose own output reports failure is a fail, and a program with no pass or fail marker is a completion.

| Result | Cases |
| --- | --- |
| Pass | 33 |
| Completion only | 29 |
| Fail | 66 |
| Time limit | 408 |

The time limits dominate because the emulator is 20 to 200 times slower than the RTX 4060 Ti and the Makefile run targets are sized for hardware. Shrinking a program's arguments is the bounded workload's per-program job (T42) and is not repeated across the whole corpus.

Against the RTX 4060 Ti: 326 cases pass or complete on hardware, 29 time out there, and 181 fail there. The first hardware rerun ran cases in parallel, so its failures can be contention; every failure used for triage was rechecked serially (`CONFORMANCE_JOB_COUNT=1`), and a hardware pass is trusted either way. Of the hardware passes, 59 also pass or complete under emulation, 250 hit the emulation time limit, and 17 fail under emulation. 131 more hit the emulation time limit while also failing on hardware, 47 fail on both, 27 time out on both, and 5 differ otherwise.

New or confirmed emulator defects (fail under emulation, pass on hardware; the shipped invocation is the reduced case and each reproduces in seconds):

- `asyncAllocation 2000 50`: fixed. The runtime memory pool entry points (`cudaDeviceGetDefaultMemPool`, `cudaMemPoolSetAttribute`, `cudaMallocAsync`, `cudaFreeAsync`) now forward to the driver pool. The shipped workload runs and hits the emulation time limit.
- `atomicSystemWide 1000`: fixed. `cudaGetDeviceProperties` left `managedMemory` and every other field past `multiProcessorCount` unset; it now reports each field from its device attribute. The program completes and prints `systemWideAtomics completed, returned OK`.
- `ssm`, `stiff-ode` and `vdi`: fixed. `cudaFuncSetAttribute` now stores the opt-in dynamic shared memory limit, enforces it at launch, and `cudaGetDeviceProperties` reports `sharedMemPerBlockOptin`, so `vdi`'s local memory query sees the card's 99 KiB. All three start their kernels and hit the emulation time limit.
- `blas-groupgemm` and `megablocks`: fixed. The SASS VM's `LDGSTS` lowering did not admit the `CONSTANT` modifier used by libcublas' `ampere_fp16_s16816gemm_fp16_64x64_ldg8_f2f_stages_64x6_nn` and `ampere_bf16_s16816gemm_bf16_64x64_sliced1x2_ldg8_f2f_stages_64x6_nn` (`LDGSTS.E.BYPASS.LTC128B.128.CONSTANT`), so the kernel build failed and cuBLAS returned `CUBLAS_STATUS_EXECUTION_FAILED` (13). `CONSTANT` is a memory semantic that the VM already accepts and ignores for `LDG`/`STG`, because every access shares one coherent memory image; `b6f6ce19` admits it for `LDGSTS` too (failing test `sharedUniformCopyConstantSm86` in `isa/sass-vm` `SharedMemorySuite`). After the fix `blas-groupgemm` passes its own check under emulation at 8 experts and one repeat (`Maximum absolute error: 5.970459e-01 (tolerance 1.000000e+00) -> PASS`, 463 s), while `megablocks` and the shipped arguments of both exceed the 600 s case limit.
- `bm3d noised-bufferfly-20.png denoised.png 20 color bufferfly.png`: CImg cannot recognise the input PNG, which exists in the data tree. The hardware run decoded it with ImageMagick (`convert`, raw log under /var/tmp/gs/t351/hw), and the run environment on the emulation hosts has neither `convert` nor `gm`; the same binary gets past the load where ImageMagick exists and then exceeds the emulation time limit. This is an environment gap: the hosts need a PNG decoder on `PATH`.
- `collision`: assertion `(numDups > 0) == dup` fails. Fixed: the CUDA runtime's symbol queries and copies were unimplemented stubs (`operation not supported`), so the host read zeros instead of the kernel's `hasDuplicate` results. `cudaGetSymbolAddress`, `cudaGetSymbolSize`, `cudaMemcpyToSymbol`, `cudaMemcpyFromSymbol` and their async forms now work; the reduced case is the `cuda/code-mode` test "CUDA symbol queries and copies reach a registered device variable".
- `flame 1000`: fixed. The kernel build rejected `F2I.S16.F16.TRUNC.NTZ` with a register `H1` source; the SASS VM's F2I lowering now reads the half through `VMHalfCompiler.scalarHalf` (reduced case in `FloatingFormSuite`). The case builds and runs, then hits the emulation time limit.
- `gc ../mis-cuda/internet.egr 100`: time limit. `cudaDeviceProp.maxThreadsPerMultiProcessor` was unset, so every launch was empty; with the property reported the case runs until the emulation time limit.
- `graphB_`: time limit. Same empty-launch cause, now fixed; the heap corruption no longer reproduces and the case runs until the emulation time limit.
- `hungarian output.txt`: fixed. The shims now implement managed variable registration: the CUDA shim exports `__cudaRegisterManagedVar` and `__cudaInitModule` and binds the managed program global to host-backed memory, and the HIP shim exports `__hipRegisterManagedVar`, allocates the managed value and writes its address into each device's pointer slot; both report failures like the other registration entry points. Native tests cover both, and both `hungarian` builds run to exit 0 under the emulator (HIP at the shipped size, CUDA at n=8). A second cause appeared in the next pass: its 8 MiB `.nv.global` is SHT_NOBITS, and the cubin reader filled a NOBITS global with zeros and then refused any initialiser over 1 MiB (`cubin global exceeds supported initialiser size`), so the module did not load. A NOBITS global now carries no bytes and only its extent (test "a zero-filled cubin global keeps its extent without materialising its bytes" in `CubinParserSuite`), and the case reaches the emulation time limit.
- `mlaDecode`: fixed, the same `LDGSTS` `CONSTANT` defect in `ampere_s16816gemm_bf16_128x64_ldg8_tn` (kernel.h:129). It now runs on `cuda-sass/sm_89` and hits the 600 s case limit.
- `perlin`: fixed. A host-backed alias extent was capped at `Int.MaxValue` (`HostExtentLimit` in `ExecutionSession`, `HostMemoryRange.size` was an `Int`); the range now carries a 64-bit extent over the RPC. `cudaMallocHost` of 8.5 GB (4 * 61440 * 34560 bytes) succeeds and the program launches its 2123366400-pixel kernel.
- `sps2d`: the 32-bit limit in `memsetNow` is fixed (it streams 4 MiB chunks), but the 6.9 GB dense buffer then exhausts the conformance server heap: the 4 GiB heap OOMs and an 8 GiB heap retry was killed on the 3900x. It needs a big-memory node.
- `ssm2 100 8 2048 80 1 64 128`: with the shipped size it fails after printing the OpenMP reference time, before its check table. A smaller run (`ssm2 1 2 256 8 2 32 64`) passes the 32 and 64 chunk paths and stops on the 128 chunk at the instruction budget of a plain CLI run (100000000; the conformance launcher sets 3300000000000), so this does not establish a time limit; the shipped size was not rerun.

The bounded workload is green under emulation on `cuda-sass/sm_89`: 8 passed (2 completion only), 0 failed, 0 time limit in 154.2 s, so the earlier defects in `abacus`, `sdma`, `fsm` and `streamcluster` no longer reproduce with the bounded arguments.

The first classification's defect list was built on the broken harness and is superseded by this one.

Second emulated pass: the 267 programs that pass or complete on the RTX 4060 Ti but failed or hit the emulation time limit above were run once more on `cuda-sass/sm_89` with a 60 s case limit, four cases at a time in one job. 264 reached the limit without an error, so they are not finished rather than failed; the driver kills the process tree and their logs hold no progress line, except `heartwall` (`frame progress: 0`), `jacobi` (`Error after iteration 0 = 0.00781059`) and `segsort` (`CUDA error (check memory info.): operation not supported`, from the unimplemented runtime `cudaMemGetInfo`; the driver `cuMemGetInfo` exists). Two failed: `bm3d`, still the missing PNG decoder, and `hungarian`, at module load. No case regressed, and with the fixes since, 16 of the 17 recorded defects now reach the emulation time limit instead of failing.

Argument changes and measured times:

- `bitpacking`: 1000 to 3 compress iterations, 179.5 s in the default-concurrency bounded run and 199.2 s with two jobs.
- `laplace`: `NUM 1024` to 256 and tolerance 1e-6 to 1e-4, 733 iterations, 183.6 s in the default-concurrency bounded run and 206.2 s with two jobs.
- `minimod`: no arguments, overriding the Makefile run target, 4.4 s completion.
- `softmax`: `repeat` 100 to 32, keeping the shipped slice count and size, 439.9 s. The shipped arguments exceed 600 s under emulation and pass on hardware.
- `mdh`: not bounded; see above.
- The time limits keep their shipped arguments in this pass. Shrinking them needs a per-program measured search; the current set is dominated by the large neural, BLAS, and stencil kernels.
- The `cuda-ptx` artifact does not carry HeCBench because `BUILD_HECBENCH` is fatbin-only, so the PTX comparison compiled the same sources with `-gencode arch=compute_89,code=compute_89` and ran them through `GEMSTONE_CUDA_CODE_MODE=ptx`.

### 3. Other models

- HIP, SYCL, and OpenMP, in that order.

HIP build on the `amd-hip` route (gfx1030, ROCm 7.1.1):

- `conformance/hecbench` builds one HeCBench model per artifact, chosen from the route (cuda, hip, sycl or omp), with that model's own target list, run-target manifest and data tree. Program names are model-qualified (`hecbench_<name>_hip`); the CUDA model keeps its existing names so its workloads do not change.
- 554 HIP benchmark directories are selected after the same licence classification; 486 built with `ninja -k 0`. The manifest has 486 entries from the HIP model's own Makefile run targets.
- 68 did not build. 51 need ROCm libraries the HIP conformance image does not carry (27 hipblas, 11 hipsparse, 6 hipblaslt, 3 rocwmma, 2 hipfft, 1 miopen, 1 hipsolver), 14 need MPI, Boost, GDAL or Eigen, diamond needs `zlib.h`, one benchmark needs `stb_image.h`, and openmp fails to link `-lhipblas`.
- Hardware classification on gfx1036: the bounded workload's HIP counterparts ran on the iGPU (HSA_OVERRIDE_GFX_VERSION=10.3.0, 120 s probe limit). abacus, fsm, laplace, overlap and sdma pass; minimod and streamcluster complete without a pass or fail marker; bitpacking hits the time limit because the bounded source patches are CUDA-only.
- The hardware rerun of the 486 built programs through the conformance driver on the amd-hip target is complete: 186 pass, 102 completion, and 198 fail, of which 113 hit the 600 s case limit and 85 failed otherwise. 288 programs pass or complete. It ran as four `CONFORMANCE_CASE_SHARD=i/4` driver processes on the one gfx1036 iGPU (the 600 s limit is unchanged; time limits measured under four-way sharing may include contention). bc250 cannot take a shard because it has no HIP container image, and the z16 probe stayed queued. The per-program table is `/var/tmp/gs/t352/evidence/hip-hardware-classification-full.tsv`.
- Emulated rerun of the 288 hardware pass/complete programs on the `hip/gfx1030` route (Gemstone emulator, 8 concurrent cases, the artifact's 600 s case limit kept by running with the driver's 32-thread reference count): two driver shards of 144 cases, run-1796875295469529068-0 (7748 s) and run-1796893856082955396-0 (8864 s). 53 passed, 26 of them completion only, and 235 failed, 193 at the 600 s time limit. The other 42 failures are 18 memory-aperture violations (the kernel accesses a null or near-null address; the disassembly of `rfs` and `ne` shows the faulting instruction adding an index to a kernel pointer argument that was zero, and the same programs fail with two concurrent cases, so it is not concurrency memory pressure), 3 host-memory accesses the client does not register (enabling system paging does not change them). Their hardware pass came from the gfx1036 APU, whose GPU shares memory with the CPU, but a kernel reading a plain host pointer faults on that same iGPU and on the z16 RX 6550M (a discrete RDNA2 part), so a discrete gfx1030 without XNACK would not run them either: this is a property of the program, not an emulator limitation, 8 silent exits, 4 `hipErrorOutOfMemory` (the emulated device reports 1 GiB of global memory), 2 missing runtime libraries (`libhiprand.so.1`), 1 missing shim symbol (`__hipRegisterManagedVar`; fixed: the HIP shim allocates the managed value and writes its address into each device's pointer slot, with a native test), 1 thrust launch error, 1 host heap corruption, 1 LU tile over the device opt-in limit (fixed: the shim now reports the LDS size for `sharedMemPerBlockOptin` and the `hipDeviceAttributeSharedMemPerBlockOptin` query, with a native test), 1 wrong result, and 2 exits with no message. The emulated device was the emulator default preset (4 multiprocessors, 1 GiB) because no gfx1030 preset existed and the conformance launcher applied a route's device preset only for cuda; gfx1030 now has the Radeon RX 6800 preset (60 multiprocessors, 16 GB) and the launcher applies it to HeCBench cases on HIP too. The named programs allocate more than 1 GiB (`rfs 100 5000000` asks for 2,000,000,000 bytes, `ne 8192 8192 100` for 1 GiB plus 768 MiB) and ignore the failed allocation, which is what zeroed their kernel pointers; with the preset they run until the 100000000-instruction budget of a plain CLI run instead of faulting. A 60 s rerun of the 288 with the preset, the managed fix and libhiprand in the support closure ran 287 (slu did not build): 22 passed (14 completion only), 260 were not finished at the 60 s limit, and 5 failed quickly - axhelm (libquadmath.so.0 missing from the closure), lci and quantAQLM (kernel reads or writes host memory the client does not register), perlin (out of memory, out of scope) and stiff-ode (`hipFuncSetAttribute` is an unsupported generated stub). The earlier non-time-limit groups (8 silent exits, 2 exits with no message, 1 thrust launch error, 1 heap corruption, 1 wrong result) did not reappear within 60 s.

SYCL build on the `sycl` route (icpx 2026.1):

- 543 SYCL benchmark directories are selected after licence classification and 517 built. 26 did not: 4 miss headers (zlib.h, stb_image.h, oneapi/ccl.hpp, dpct/dpct.hpp), the blas-* and heun targets fail to link, filter, gelu and intrinsics-cast hit icpx source errors, and ge-spmm and hbc need Boost. axhelm is listed separately for the missing Fortran compiler.
- The manifest is generated from the SYCL model's own Makefile run targets.
- Hardware classification on the Intel Arc A750 of this workstation (Level Zero): 517 programs, 187 pass, 119 completion, 129 fail (82 of them at the 600 s case limit), so 306 pass or complete. The per-program table is `/var/tmp/gs/t361/evidence/arc-hardware.tsv`. The x1e Intel UHD 630 (gen9) cannot run it: the image's Level Zero driver returns `ZE_RESULT_ERROR_UNINITIALIZED` for gen9, neither the image nor the x1e host has an Intel GPU OpenCL driver, and the CPU OpenCL device alone is rejected by the SYCL device probe, which requires a GPU with a PCI identity.
- The `CONFORMANCE_HECBENCH_SYCL_TARGET` flag did not reach the HeCBench build script (`Build.cmake` runs as its own CMake process), so the shipped artifact compiles without `USE_GPU` and its programs select the CPU device. Forwarding the model flags (commit `e99414b0`) gives a GPU-target artifact (`spir64`) for the hardware run; the CPU-selector artifact remains for the reference run on the CPU OpenCL device, which runs each case through an isolated launcher that selects `opencl:cpu`.
- Reference run on Intel's CPU OpenCL runtime, without Gemstone: the conformance driver needs the Arc present for its device probe, so each case runs through an isolated launcher that selects `opencl:cpu`. All 306 hardware pass/complete programs are classified: 163 pass, 105 completion, 22 fail, 16 time limit (`/var/tmp/gs/t361/evidence/sycl-cpu-xps9710.tsv`). The 22 failures all pass on the Arc and are CPU-device or program limits: 10 crash in the Intel CPU runtime (its kernel compiler, or MKL LAPACK, matrix hardware or the free-memory query it does not provide), 6 print their own FAIL after numerically different results (asmooth, babelstream, concurrentKernels, determinant, dxtc2, warpexchange), 3 select a GPU device explicitly (nbnxm, p2p, putget), asyncAllocation has no async USM, and ring and vote fail after their kernels ran.
- Emulated run of the same 306 programs on the `sycl` route (Gemstone's Level Zero driver through `ZE_ENABLE_ALT_DRIVERS`, with the artifact's Level Zero UR adapter forced by `UR_ADAPTERS_FORCE_LOAD` and the probe selecting `level_zero:0`, 600 s case limit, 8 threads with `GEMSTONE_TIMEOUT_SCALE=0.25`): the first run gave 16 pass or complete, 98 at the 600 s case limit and 192 fail. The 192 were rerun after the alias-layout fix: 8 pass, 4 completion, 149 time limit, 29 fail and 2 without a result (`meanshift` and `zmddft`, which the rebuilt artifact does not hold). Merged over the 306, first-run result unless rerun: 12 pass, 16 completion, 247 time limit and 31 fail. The 29 rerun failures group by first error line as 11 `UR_RESULT_ERROR_INVALID_ARGUMENT`, 4 `Level-Zero error:700000041879048196` (oneMKL BLAS kernels), 3 `The program was built for 1 devices` (other SPIR-V gaps), 2 NULL pointer arguments, 2 device lost (`pointerchase`, `sundials`), 2 missing MPI libraries (`miniWeather`, `pingpong`), and one each of a oneMKL LAPACK error, a NULL pointer in a fill, an empty log, no matrix hardware, and a case with no error text.
- `mcpr` and `lulesh` at the case limit are making steady progress, not hanging. One program at a time on the 3900x (8 threads, 8 GiB server heap, 1200 s case limit), with the shim's launch timestamps and the server's per-completion instruction counts: `lulesh` completed 16 launches totalling 15.0 billion instructions (largest 4.43 billion) in 1200 s, and `mcpr` stayed in one launch of its first kernel, which executed 13.5 billion instructions at 58 million per second without finishing. Thread dumps of the server JVM, the client JVM and the HeCBench process a minute apart show the server workers in the SPIR-V interpreter during the launches, the client JVM waiting for its child program, and the shim's RPC thread in the socket poll, and every launch that ended before the limit did so normally. The shipped run targets then need over 33 h for `lulesh` (100 iterations, and one already exceeds 1200 s) and hours for `mcpr` (20 launches; the first alone exceeded 232 s). The `mcpr` JFR recording has no dominant hot spot (the interpreter's own top frames are about 16 per cent of samples and GC pauses are 0.65 s of 256 s), so no clear-share inefficiency is fixed. Proposal, not applied: `hecbench_lulesh_sycl` in the bounded workload could take the Makefile's test arguments (`-i 1 -s 32 -r 11 -b 1 -c 1`), which completed in 18 s with 243 million instructions, while `mcpr` cannot be bounded by arguments, because its problem size is a compile-time constant and repeat 1 still runs two launches, the first of which alone exceeded 232 s.

OpenMP build on the `cuda/sm_89/clang` route (clang OpenMP offload to the RTX 4060 Ti):

- The only OpenMP offload compiler available to the corpus is clang: the openacc route needs NVHPC images that are not present here, and gcc in the images has no offload plugin. HeCBench's omp model is selected explicitly (`CONFORMANCE_HECBENCH_MODEL=omp`) with `-fopenmp -fopenmp-targets=nvptx64-nvidia-cuda --offload-arch=sm_89`.
- 363 OpenMP benchmark directories are selected after licence classification; 345 built. 18 did not: 10 fail to link the half-precision conversions (`__extendhfsf2`, `__truncsfhf2`), attentionMultiHead uses a variable-length array the target rejects, interval and stiff-ode fail in nvlink, diamond needs `zlib.h`, mace includes `hip/hip_runtime.h`, miniWeather needs MPI, minmax has a source error, xlqc needs Eigen, axhelm needs Fortran, and blas-gemm is not configured. The manifest comes from the omp model's own Makefile run targets.
- Hardware classification on the RTX 4060 Ti: 345 programs, 163 pass, 93 completion, 71 fail (18 at the 600 s case limit), so 256 pass or complete. The per-program table is `/var/tmp/gs/t361/evidence/omp-hardware.tsv`.
- Reference run on the host CPU with `OMP_TARGET_OFFLOAD=DISABLED`, without Gemstone. All 256 hardware pass/complete programs are classified: 89 pass, 68 completion, 50 fail, 49 time limit (`/var/tmp/gs/t361/evidence/omp-cpu.tsv`).
- Emulated run of the same programs on the `cuda-sass/sm_89/clang` route through Gemstone's CUDA driver (clang libomptarget, 600 s case limit, 8 threads with `GEMSTONE_TIMEOUT_SCALE=0.25`, four concurrent cases): the rebuilt artifact holds 255 of the 256 (`attentionMultiHead` did not build this time) and all 255 are classified: 18 pass (8 completion only), 234 at the 600 s case limit and 3 fail. The three failures are `boxfilter` and `recursiveGaussian` (`cuLaunchKernelEx` reports `device kernel image is invalid`; the cause, byte-selected `I2F` sources, is fixed by `50e9aa87`, and both now reach the time limit) and `backprop`, a HeCBench program defect rather than a Gemstone one: `hidden_delta` is mapped `to:` when the target-data region is entered and computed on the host inside it, and the second kernel reads the device copy without a `target update to`, so the unmodified program also fails on the RTX 4060 Ti; with the update added it passes on the emulator in both code modes, at size 16 and at the corpus size. At the corpus size (65536) the launch also exceeds the default 100000000-instruction limit, and the passing runs raised it with `GEMSTONE_EXECUTION_MAX_INSTRUCTION_COUNT`.
- Rate samples with `GEMSTONE_TRACE_LIST=perf` at a 60 s case limit, in parallel groups per second. OpenMP: `abacus` 338, `accuracy` 143, `ace` 57, `adjacent` 59, `aidw` 0.7, `aligned-types` 166, `all-pairs-distance` 2625, `amgmk` 1922, `aobench` 22, `asmooth` 58. SYCL: `addBiasQKV` 1270, `aidw` 1.3, `all-pairs-distance` 855, `amgmk` 1611, `aobench` 103, `asta` 0.5, `atan2` 6693, `atomicCAS` 154, `atomicCost` 3906, `base64e` 4352. The samples cover 10 of the 234 OpenMP time limits and 10 of the 247 SYCL ones; the rest (224 OpenMP, 237 SYCL) have no measured rate.
- SPIR-V instruction loop rate: on `tools/benchmarks` `spirv-execution --mode arithmetic --groups 4096 --instructions 64 --workers 1` (70 instructions per invocation, 5,734,400 issues per sample) one issue costs 8.8 ns on main and 8.0 ns after hoisting the resume loop's invariants out of the per-instruction loop (median of 45 samples per variant in alternating exclusive rounds, ratio 0.915); the call-heavy case is 8.7 per cent faster when a scalar return no longer boxes its value (ratio 0.913). Both changes are in `isa/spirv-vm`.
- A flat-dispatch prototype for the SPIR-V instruction loop (one int code per instruction, matched in the loop with the op as the fallback case) measured 0.79 to 0.88 on the arithmetic benchmark when only scalar integer addition was translated, but 0.90 to 0.96 on arithmetic and 1.04 to 1.07 on the call-heavy case once six cases shared the loop (shared workstation, 5 to 7 alternating rounds, no exclusive node number), so it did not clear the 20 per cent bar and was not carried further.

### 4. Kernel corpus

The static analysis and the hardware sample on the RTX 4060 Ti are done (see the end of this step).

`BenchmarkRunner analyse` now takes an embedded kernel image as well as a benchmark case: `--image <path>` reads a cubin, a code object, an executable carrying either, or a directory of them, `--kernel <name>` narrows to one kernel, and `--architecture` is optional for an image because the target it names selects the model. For each kernel it decodes the code with the loader the VM uses (`Cubin` and `LoadedProgram` for SASS, `CodeObject` and `LoadedProgram` for AMDGPU), issues every instruction once in layout order through `StaticProfile.stream`, and reports every region's status and steady-state cycles from `BlockAnalysis`, or the first reason it was withheld.

The corpus is the HeCBench artifact of step 1 for CUDA and step 3 for HIP. The CUDA executables hold their cubins in zstd-compressed fatbin entries, so the 1368 sm_89 cubins of the 600 programs that carry one were extracted first (`/var/tmp/gs/t380/extract-cuda.py`). The 486 HIP gfx1030 executables are read directly; their clang offload bundles carry 510 code objects. The HIP code is costed with the gfx1036 model, the only calibrated AMDGPU model, because gfx1030 has no probed front end of its own.

| Corpus | Kernels | Fully analysed | Partly analysed | Not analysed | Skipped images |
| --- | --- | --- | --- | --- | --- |
| CUDA sm_89 | 7939 | 0 | 7748 | 191 | 2 |
| HIP gfx1030 | 3991 | 3967 | 24 | 0 | 7 |

"Fully analysed" means every region of the kernel executed. Raw results are in `/var/tmp/gs/t394/results/cuda.jsonl` (the rerun on the current input path) and `/var/tmp/gs/t380/results/cuda.jsonl` and `hip.jsonl` (the earlier run), grouped by `/var/tmp/gs/t380/group.py`.

CUDA regions withheld (155972), by the instruction named in the reason:

- `DSETP.GEU.AND` 25571, `MUFU.LG2` 20530, `NOP` 14354, `LDG.E` 8922, `LD.E.U16` 7441, `SHFL.BFLY` 7135, `LDS` 6705, `LDG.E.64` 6192, `FCHK` 6112, `LDC.64` 4729, then `LDG.E.U16` 3232, `LDG.E.64.CONSTANT` 2971, `LDL` 2868, `MUFU.EX2` 2842 and `MUFU.SIN` 2407.
- The first groups are model gaps. `NvidiaLatency` has no producer for `DSETP`, `FCHK`, `SHFL`, `MUFU` or `F2F`, and a load gets no memory tier because a static view records no accesses, so `BlockAnalysis.latencyOf` withholds it. An `LDG` is the first withheld reason of 5088 kernels.
- `NOP` has no pipe and no encoded stall, so `StaticTiming` gives it no schedule and `BlockAnalysis.opOf` withholds every block that holds one; every withheld CUDA kernel has such a region, and 1117 kernels withhold only NOPs. A one-cycle estimate for a pipeless instruction without a schedule is the trivial fix.
- `@!PT LDS` and the other scheduled-memory rows are the same schedule gap on a real memory instruction.

CUDA kernels not analysed (191):

- 183 cubins list no kernels (`the image lists no kernels`).
- 4 kernels fail with an unsupported `F2I.S16.F16.TRUNC.NTZ` source selector: decoder gap in `isa/sass-asm/.../Cubin.scala`.
- 4 kernels call a device function outside the kernel that is not linked (`_Z5mergePKmPmPK6ulong4S4_S4_`, `_Z16setUpperDiagonalR5SeedLi`, `_Z21Fresnel_Sine_Integrald`).
- 2 cubins are skipped because the image holds no kernel image.

The earlier run's input-path gaps are closed: a cubin with a CUDA-specific section whose recorded file extent runs past the image now decodes (the section keeps its memory extent and a file-backed prefix), unbound constant and text relocation targets are bound to placeholder addresses in static analysis while a launch still rejects them, and the text relocation kinds 0x37, 0x38, 0x39, 0x3a, 0x3b, 0x3e, 0x3f, 0x40, 0x42, 0x44, 0x45, 0x4a and 0x64 resolve (0x44/0x45 are a loader-selected YIELD/NOP slot, left as encoded because both candidates are scheduling-only).

HIP:

- 3967 of 3991 kernels are fully analysed, over 134359 executed regions.
- 16 kernels are withheld for irreducible control flow (812 regions): `BlockAnalysis` analyses only reducible graphs.
- 8 kernels are withheld for a missing schedule on `VBinary` and `VMadF32` rows (13 regions).
- 7 executables carry no code object.

The producer and schedule gaps named above are closed: `NvidiaLatency` now names `DSETP`, `FCHK`, `SHFL`, `MUFU` and `F2F` (SHFL reuses the probed SHFL.DOWN row, and the others inherit or estimate from the probe of their unit, each with its basis in the source), `NOP` takes the schedule its control word encodes, a static memory row assumes a first-level hit when no access is recorded, and the HIP `VBinary`/`VMadF32` schedules decode again while irreducible graphs are analysed as components. The table and counts above come from the input-path rerun before those model fixes; a rerun on the images that match the earlier 1028-image baseline went from 31461 to 947 withheld CUDA regions and from 825 to 1 withheld HIP regions.

Hardware sample: done. `HardwareSample` (in `isa/sass-vm` test sources) takes one loop of a compiled sm_89 cubin, keeps its body instruction words unchanged and splices them into a scaffold that the repository's SASS assembler encodes: a trip counter, two `S2R SR_CLOCKLO` reads and a store of both clock halves and the trip count to the output buffer. The result is written into a carrier cubin and every control word is regenerated by `ControlWords`; `hardware-sample/launch.cpp` is the driver launcher. The sample is 13 loops of the 1430 single-block loops among the 1813 executed loop regions of the corpus results (the other 383 are not one straight block), chosen to cover the main region kinds: FP32 chains, FP64, SHFL, shared loads and stores with barriers, global loads, integer, PRMT and mixed control. Of 18 chosen loops, 4 have bodies reading constant-bank offsets beyond the carrier's 24-byte parameter bank, which the regenerator rejects, and 1 computes its store address from zeroed registers, which faults. Each loop ran one warp, 4096 trips, 8 repeats after a warm-up on the RTX 4060 Ti (sm_89, driver 620.85.02) with ptxas 13.3.73 loop bodies; the rows are committed in `hardware-sample/sample.tsv` with the scaffold text in `hardware-sample/loops/`, the body words in the row, and `HardwareSampleSuite` rebuilds every prediction from them.

| Loop | Predicted | Measured | Error |
| --- | --- | --- | --- |
| `mixbench_ffma16` | 88.00 | 88.00 | 0.0% |
| `mcpr_dadd4` | 202.00 | 186.00 | 8.6% |
| `cloverleaf_shfl` | 206.00 | 224.01 | 8.0% |
| `d2q9_lds` | 56.00 | 54.00 | 3.7% |
| `radixsort_bar` | 116.00 | 105.00 | 10.5% |
| `atomic_if` | 39.00 | 40.00 | 2.5% |
| `random_int` | 50.00 | 43.00 | 16.3% |
| `aes_prmt` | 45.00 | 45.00 | 0.0% |
| `lzss_plop3` | 118.00 | 107.00 | 10.3% |
| `fwt_bar_fadd` | 121.00 | 122.00 | 0.8% |
| `mr_small` | 33.00 | 33.00 | 0.0% |
| `is_lds_bar` | 116.00 | 105.06 | 10.4% |
| `contract_ldg` | 70.00 | 74.05 | 5.5% |

Mean error 5.9 percent, median 5.5, worst 16.3. Every loop is within the 25 percent bound.

The model's rules for a warp-wide instruction, each with the probed value it carries on the RTX 4060 Ti (driver 620.85.02):

- `barrierSync` 24: a `BAR.SYNC` occupies the shared pipe for 24 cycles, flat in the barrier count (1, 2, 4 and 8 barriers cost 34, 58, 106 and 202 cycles per trip).
- `barrierSkew` 2: the barrier completion grows by 2 cycles for each warp sharing the block beyond the first; with the per-partition prediction scaled to wall time, the 2- and 4-warp rows agree.
- `barrierDrain` 5: a shared access starts no earlier than the barrier completion plus 5 cycles.
- Warp-wide completion: a `BAR.SYNC` or `SHFL` completes a fixed number of cycles after it issues, and the back-edge waits for that completion while ALU work in between proceeds.
- Scoreboards: an op issues only when every outstanding op on the scoreboards named in its wait mask has completed.

Limits, with numbers:

- 8 warps per block: 24 modelled against 48 measured for one barrier (192 against 314 for eight), so `barrierSkew` is only right up to 4 warps per block.
- The scoreboard rule moves four probe rows away from the card: `lds_gap0` 38 to 58 against 43 (35 percent off), `lds_gap4` 51 to 58 against 47, `chain2` 92 to 121 against 102 and `chain6` 168 to 217 against 182. The cause is not established: the release time is the instruction's table latency (24 cycles for an `LDS`, 48 for a `DADD`), which may be longer than the card's, but no probe separates that from the rest of the loop.
- One-op loops are 10 to 16 cycles off (`shfl1` 25 against 35, `bar1_head` 24 against 40), since a loop of one op is dominated by fixed overhead.
- `cyclesPerIteration` is per partition, since `PipelineSimulator` divides by the active partition count; for more than one warp per block it is a per-partition share while the probe table's measured values are per-warp wall time.


### 5. Seeded runs

Done for the 62 CUDA cases that passed or completed under emulation in step 2 and the 53 HIP cases that did in step 3, on `cuda-sass/sm_89` and `hip/gfx1030`, each case under the fixed order and the `random:1`, `random:2` and `pct:1:2` schedules with `races` checks on and the 600 s case limit kept (16 shards, 115 cases, 460 case-schedules). The main run used 8 concurrent cases; "stable" there only meant the same status four times, so the first table splits the outcomes by cause:

| Main run | Cases |
| --- | --- |
| Pass under all four schedules | 56 |
| Fail under all four, every failure a time limit | 8 |
| Fail under all four, another cause | 24 |
| Mixed result, every failure a time limit | 11 |
| Mixed result, another cause | 10 |
| Program race reported | 6 |

Every case that failed for another cause was rerun with a heap it cannot exhaust. At jobs=2 the server gets 14G (7G per concurrent case), where T362 ran 8 HIP cases with 28G on the 7950x and T351 ran 4 CUDA cases with 4G on the 16-thread nodes; the four cases still short of heap at 14G ran at jobs=5, the CLI's 28G maximum. Final classification after the reruns:

| Result | Cases |
| --- | --- |
| Pass | 74 |
| Time limit (a schedule at the 600 s limit) | 30 |
| Program race (a race line names a program kernel) | 8 |
| Race-shadow memory exhaustion | 3 |

The 30 time limits are `aop`, `backprop_hip`, `bitpacking`, `cmp`, `cobahh_hip`, `crc64`, `crc64_hip`, `crs`, `doh_hip`, `f16atomic_hip`, `gibbs`, `heat2d_hip`, `hmm`, `hybridsort_hip`, `intrinsics-cast_hip`, `laplace3d`, `laplace3d_hip`, `lavaMD_hip`, `linearprobing`, `multimaterial`, `multimaterial_hip`, `myocyte`, `nlll`, `nlll_hip`, `rfs`, `seam-carving`, `spaxpby`, `triad`, `winograd` and `winograd_hip`. Each has at least one schedule at exactly 600 s and none fails for another reason.

The 8 program races are `amgmk_hip` (`relax`), `atomicPerf_hip`, `attention_hip` (`attention_kernel1`), `bh_hip` (`BoundingBoxKernel`), `ccsd-trpdrv_hip` (`ccsd_kernel`), `linearprobing_hip`, `minisweep_hip` (`wavefronts`) and `segsort_hip` (`bb_bin_histo`). No race names a vendor module. The HIP reports carry the AMDGPU ordering limits recorded in `concurrency-checking.md`.

The 3 memory cases are `overlap_hip`, `pns_hip` and `rmsnorm-rope_hip`, and they were a defect of the global race shadow rather than of the schedule. `GlobalRaceShadow` kept one `SyncVar` per synchronised address until the launch closed, each holding two `Published` objects with a device `Clock` and a cluster map, and every `Clock` allocated a `mutable.LongMap` at once, while the limit counted only 32 bytes per clock entry: a class histogram of a seeded `pns_hip` run at 7 GiB used showed 7.22M `SyncVar`s, 14.44M `Published`s and `Clock`s, and 28.9M `LongMap`s, about 1.5 KiB retained per synchronised address, and the same case in the plain fixed order passed at the same heap, so the seed was not the trigger. Fixed: a clock keeps its first entry in itself and allocates a map only for a second, a cluster map is allocated only when a cluster-scoped publication reaches it, and each `SyncVar` and page-table node is charged against the same limit, with a refused address counting as ordered (`concurrency-checking.md` step 5). `hecbench_pns_hip` alone with `--seed random:1` and `races` checks at jobs=4 (26G heap) now completes in the fixed order in 397.38 s and under `random:1` in 581.74 s, and `hecbench_overlap_hip` with `hecbench_rmsnorm-rope_hip` pass together at jobs=2 (14G heap), where they could not finish at 28G before.

## Checks

- Test first, seen failing, for behaviour changes in gemstone.
- Every emulator defect found gets a reduced case in gemstone's own suites.
- Failures stay red.

## Findings

Reconnaissance at HeCBench `4426c9fbdbb5e54b3776bf04a72774f8da4973b3`:

- Input data: 57 benchmarks need DVC archives, 1.72 GB compressed in total (CUDA, HIP, and SYCL 1.72 GB, OpenMP 1.21 GB). The largest are diamond (658 MB), mpc (275 MB), and rsmt (194 MB). Some archives hold headers, so they are build inputs, not only run inputs. Seven benchmarks download data outside DVC, ge-spmm the largest at over 600 MB.
- Build: the CMake configures every benchmark at once, and each `<name>-<model>` target builds alone. The CUDA model builds in 194 s on 8 cores, 538 of 544 targets. diamond and heun miss `zlib.h` and `cudnn.h`, minmax fails on `thrust::distance` under CUDA 13.3, and sad, seam-carving, and testSNAP need DVC headers. `src/si-cuda` fetches cxxopts and fmt with git at configure time.
- Correctness: none of the 166 output patterns in `benchmarks.yaml` checks a result; all capture a timing or throughput value, and 342 entries have no test. 276 benchmarks print PASS or FAIL themselves, so the pass and fail signal comes from the output, as the design says.
- Licences: 134 benchmarks carry a licence other than BSD-3-Clause, 30 of them copyleft. cm and vanGenuchten are non-commercial, and complex is NVIDIA proprietary.
- Run time: the yaml arguments that exist are sized for real GPUs (softmax, attention, jacobi). Several benchmarks without a yaml test need input files or arguments to run at all.

Step 1 at the same commit:

- Staging the three build-input DVC archives fixed sad, seam-carving, and testSNAP; they build. The remaining CUDA build failures are the 17 above.
- The full `hecbench` workload discovers the 537 built programs on the same artifact. The first `hecbench-bounded` run through Gemstone on `cuda-sass/sm_89` selected assert, bitpacking, minimod, and overlap: 1 verified pass, 1 completion only, 2 failed, 0 skipped, and 0 time limit in 24.8 s. overlap passes, minimod completes without a pass or fail marker, assert fails on the RTX 4060 Ti too (its Release build defines `NDEBUG`, which compiles out the device asserts the program expects to trigger, so it prints `returned ERROR!`), and bitpacking prints FAIL for every size. The run exits non-zero because failures stay red.
- A probe of larger defaults found page-rank passing in 266 s and overlap in 21 s; chemv, winograd, mdh, and laplace fail under emulation, with laplace failing its own verification after one iteration. Step 2 needs the yaml arguments, smaller inputs, or both before those can be bounded.

Ticket T42 (bounded arguments):

- Rule: every `hecbench-bounded` case must finish within half the 600 s case limit (300 s) in the measured bounded run, so a loaded machine and CI retain headroom. The default 16-job run on 2026-11-17 took 183.6 s in total; the 2-job run took 225.1 s.
- Default test arguments from `benchmarks.yaml` now override the per-benchmark Makefile `run:` target (144 programs have yaml arguments). The artifact generates `data/hecbench/hecbench-arguments.json` and `data/hecbench/hecbench-directories.json` after the build, and installs the source-shaped data tree the run targets need. The conformance driver merges workload `program_arguments` over the generated arguments and runs each program in its data directory.
- `bitpacking`: `main()` takes no command-line arguments. Shipped `kernels.cu` runs 1000 compress iterations. The staging patch runs 3 iterations, measured at 179.5 s in the default-concurrency bounded run and 199.2 s with two jobs, passing all six sizes.
- `laplace`: `main(void)` takes no command-line arguments. Shipped `NUM 1024` needs 27,250 GPU iterations and its serial CPU reference exceeds 15 minutes. The staging patch uses `NUM 256` and lowers the convergence tolerance from 1e-6 to 1e-4, giving 733 iterations and 183.6 s in the default-concurrency bounded run (206.2 s with two jobs), passing with the same GPU and CPU norms. `NUM 128` is not valid: `BLOCK_SIZE` is 128, so the grid dimension becomes zero and the benchmark prints PASS after one empty iteration.
- `minimod`: the Makefile run target (`--grid 256 --nsteps 1000`) exceeds 300 s under emulation. The bounded workload overrides it with no arguments and the program's default case, which completes in 4.4 s; the case has no pass or fail marker.
- `mdh`: `-itmax 1` is the smallest argument and brings the GPU work within reach, but the process still runs the serial CPU reference and three kernels, so it exceeds 600 s once each kernel is allowed to complete. At the default 1e11 instruction budget the first kernel is cut off after 61 s and the later launches fail, and the case prints FAIL in 64 s. Its inputs are hardcoded (`size[iatom]` is `natom` 5877 and `xkappa` is 0.0736), so `-xkappa * (dist - size[iatom])` is about +432 for every pair; `expf` overflows to `+inf` on both sides and the comparator's NaN test prints PASS without checking a value. No command-line input changes that, and the benchmark source is not patched to hide it. `mdh` is therefore not in the bounded workload and is not counted as a verified pass.

Step 3, emulated SYCL and OpenMP:

- The SPIR-V validator rejected every module DPC++ emitted with Intel alias-scope declarations at module scope (`OpAliasDomainDeclINTEL`, `OpAliasScopeDeclINTEL`, `OpAliasScopeListDeclINTEL`), 85 of the 192 first-run failures. The instructions were absent from the generated layout table, so the checker treated them as function-body instructions and also rejected the `OpDecorate` that follows them. SPIRV-Tools classifies them in the annotations section (`source/val/validation_state.cpp`, `SPV_INTEL_memory_access_aliasing`) and the SPIR-V VM already lowers them as no-ops; they are in `SPIRVLayout.sections` now, with a `StructureSuite` case. `hecbench_accuracy_sycl` then runs to the case limit instead of failing in 2 s.
- `UR_RESULT_ERROR_DEVICE_LOST` is what the Level Zero driver returns for an execution fault. It now records the reason before marking the device lost (`lostStatus` in `native/levelzero/src/driver.cpp`), so a levelzero trace names it. The first full run had 86 device-lost SYCL failures, clustered in the shards where the server ran out of heap; reruns at 4 and 8 GiB with four concurrent cases still ended in `OutOfMemoryError`, so the cause is server heap exhaustion: an `OutOfMemoryError` killed the connection or worker thread, and every client of that server lost its device. After the alias fix and the rerun of the 192 first-run failures, 2 still ended in device lost (`pointerchase`, `sundials`); their launch was later rejected by the RPC sequence bound, because the pointer relocation list of a 2 MiB array of pointers is 262144 entries over the old 16384. The wire element bound now derives from the payload bound (2097152 entries) while completion result paging keeps its own 16384-entry page: `pointerchase` completes and `sundials` reaches the 1200 s process limit.
- An `OutOfMemoryError` in one job or on one RPC connection now fails only that request, with an out-of-resources failure that names the server heap. The pool, the other sessions, and the server keep working.
- Guest memory is charged to a per-server budget when a storage segment is materialised, so untouched storage stays free. The budget is 3/4 of the JVM maximum heap, and a write that does not fit fails with the API's out-of-memory error. At 1/2 the server suite's 2 GiB + 4 KiB CUDA case fails in its 4 GiB test JVM.
- The host memory mirror is bounded and charged. A page now holds 4.6 KiB for each 4 KiB it mirrors (the bytes and the validity bits, which are dropped once every byte is valid) instead of 5.7 KiB, and its atomic width bitsets are allocated only on the first atomic store. Charged to the same per-server memory budget as guest memory, at their real size: page bytes, validity bits, atomic width bitsets, and the withdrawn-answer buffers an acquire moves clean bytes into; a charge is returned when its structure is dropped and the rest when the completion retires. Not charged: the sparse bookkeeping bitsets that index requested, issued, dirty and unreadable bytes. A refused page ends that one completion with an out-of-resources failure naming host memory copies, and other sessions keep running. With `mcpr`, `lulesh` and `moe-sum` running together at an 8 GiB server heap, `moe-sum` ended with the budget's own message (copies of host memory took 1.9 GB), the other two reached their time limit, and no `Java heap space` appeared.
- Three SYCL programs reported `The program was built for 1 devices` after the alias fix, for other SPIR-V gaps, and now run on the emulated route. `f16atomic` has a SPIR-V 1.0 module that uses `OpDecorateId` with `NoAliasINTEL`, which the specification allows only from SPIR-V 1.2, so the compatible policy warns and runs it and strict mode still rejects it. `fhd` uses the retired `GlobalVariableDecorationsINTEL` capability 6146 and `HostAccessINTEL` decoration 6147, which that extension defines outside the pinned grammar (SPIRV-Headers main carries only their replacements, 6187 to 6191), and the host access name now names its device global. `fluidSim` declares a 128-bit integer that only moves 64-bit words through `OpBitcast` and `OpCompositeExtract`, so the VM carries it as two 64-bit words and leaves 128-bit arithmetic unsupported. The bounded runs of all three pass on the emulated route.
- The 29 SYCL failures of the rerun were each rerun once at `3e7dbf863` from a 24-program artifact. Besides the two device-lost programs corrected above: `gels` passes; `blas-gemm`, `shampoo`, `muon`, `rayleighBenardConvection`, `lut-gemm` and `segsort` reach the 1200 s process limit (the oneMKL kernels are slow, and the older `Level-Zero error:700000041879048196` did not reappear); `merge` stores past the workgroup image because its binary search index is a two's-complement negation widened to 64 bits, which only 32-bit local addressing wraps back into the window (the VM now wraps Workgroup offsets at 32 bits); `split` and `radixsort` store past it in a warp-synchronous scan that reads slots other lanes wrote without a barrier, so the VM's one-invocation-at-a-time order reads keys as counts, and a different schedule moves the fault (the lanes-in-step rule covers only modules that declare a `SubgroupSize`); `jacobi` and `jaccard` fault on a subgroup shuffle whose source lane is inactive; `urng` faults on an out-of-range float-to-unsigned conversion; `memtest`, `sobol`, `logprob`, `segment-reduce2`, `kiss` and `kurtosis` lose the RPC (empty error detail, no JVM out-of-memory in the server JFR) and then pass a null pointer; `sort` crashes with no message because the HeCBench process segfaults in the Level Zero shim's host memory writeback to an unmapped address while the server exits normally; `determinant` keeps the known `potrf` computation error.

Step 5 (seeded runs):

- Per-case table and classification: `/var/tmp/gs/t381/aggregate/cases.tsv` (main run) and `/var/tmp/gs/t381/final.tsv` (after the reruns), built by `aggregate.py` and `final.py` from each schedule's `junit.xml` and `output.log` under `/var/tmp/gs/t381/reports/<shard>/`; raw shard logs are under `/var/tmp/gs/t381/logs/`, and the rerun reports under `/var/tmp/gs/t381/rerun/`.
- The main run at 8 concurrent cases had 56 cases pass all four schedules, 32 fail all four (8 of them only by time limit) and 21 change result; the failures were mostly the server JVM running out of heap (`-Xmx4096m` on the 31G nodes) or the 600 s limit, and the 6 race reports were separate. Splitting by cause is what showed the 32 all-fail cases that a "stable" count had hidden.
- The reruns at jobs=2 (14G heap) and jobs=5 (28G) settled them: 74 pass, 30 time limit, 8 program races, 3 race-shadow memory cases. Nothing failed for a wrong result without a race after the heap was raised.
- Race lines, deduplicated over schedules: `ccsd-trpdrv_hip` 3200, `minisweep_hip` 34, `amgmk_hip` 8, `segsort_hip` 8, `bh_hip` 6, `attention_hip` 2, plus `atomicPerf_hip` and `linearprobing_hip` in the reruns. All name a kernel of the program and none names a vendor module.
- The heap probe (`pns_hip` alone, jobs=4, 26G): the fixed order without checks passes in 129 s; with `--seed random:1` the fixed order fails at 181.7 s and random:1 at 207.9 s with GC overhead at a full 26.6G heap. The histogram at 7G is dominated by `GlobalRaceShadow$SyncVar` (7.22M), `$Published` and `$Clock` (14.44M each) and their `LongMap` arrays, about 1.5 KiB per synchronized address. This is a defect of the race shadow's unbounded per-address clock map, not of the seeded schedule.
- AMDGPU interpreter rate, measured with the AMDGPU cases of `tools/benchmarks` at one worker thread on sora-ci-x1e and sora-ci-xps9710: a vector move costs about 120 ns per wave instruction at wave64 (1.9 ns per lane instruction) and a vector floating-point add about 600 ns (9.3 ns per lane). Running the same 64 lanes as two wave32 waves costs 1.2 to 1.5 times the wave64 dispatch, which puts 50 to 100 ns of every wave instruction in per-wave overhead rather than per-lane work. Walking the local work-item id instead of dividing the linear id per lane (two divisions and an allocation for each lane of every wave) gained 17 percent on an empty kernel but lost 10 percent on the real HIP cloverleaf case in eight alternating exclusive rounds (ratios alu-0 0.826, alu-128 0.980, vec-16 0.980, clover-10 1.102), so it was dropped; no change cleared the 5 percent bar without a loss elsewhere. An integer two-operand add costs the same as a bitwise and (about 49 ns per wave instruction at wave32) while a float add costs 150 ns, so the extra is the float handling, not operand fetch.

- The shared NVIDIA interpreter's rate (2026-12-13, bc250, one worker thread, counts from one recorded launch): a PTX integer loop runs at 130 ns per warp issue (4.0 ns per lane instruction), a shared-memory loop at 244 ns (7.6), a vector add at 390 ns (12.2) and the globalToShmemAsyncCopy GEMM (sm_89 cubin, 16 blocks) at 815 ns (25.5). Two candidate fixes, trimming lane masks to their used words and removing the Long and Option boxing from the lane read path, moved the cases by under 5% each (the boxing by 1.8% on the GEMM, 2.4% on the shared case), so neither was kept: the rate is the same before and after. The cost is spread over the per-lane register and predicate accesses of the lane loop (61.5% of GEMM samples) rather than one repeated waste, so the next step is the flat register file design, not a fix. A prototype of that design was then measured (bc250, exclusive, four alternating rounds): one block per frame, comparing the lane-major layout with the register-major one that keeps the values of one warp instruction side by side, gained 7.7 percent at best on the integer loop (register-major) and lost 5.7 percent on the shared-memory loop, with no GEMM number, and it broke the nvidia suite (standalone lanes and growth on demand), so the design was dropped.

## Risks to confirm

- HIP, SYCL, and OpenMP build times, measured rather than extrapolated from the CUDA count.
- Run times under emulation, which decide the bounded workload's arguments.

## Non-goals

- Performance comparison with hardware.
- Fixing benchmarks upstream, beyond reporting what is found.

## Open decisions

- Whether completion-only benchmarks are in the CI workload. Recommendation: yes, since a crash or a hang is still a failure, but reported apart from verified results.
- Whether to compare results across models of the same benchmark where the benchmark does not verify itself. Recommendation: later, only for benchmarks whose output is deterministic.
- How configure-time downloads are fed. Recommendation: pin the DVC archives and the cxxopts and fmt sources in the dependency cache, as for the other conformance sources, so the build needs neither git nor network.
