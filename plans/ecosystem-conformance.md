# Ecosystem conformance

Status: in progress. Step 1 is done. Step 2 (Numba) passes on the real RTX 4060 Ti: in Run I, 1999 cases pass, 63 skip, and none fail, of 2062 (direct route). On the emulated `cuda-ptx/sm_89` route, Run J passes 1916, skips 63, and fails 83, and each of those 83 passes on the real device. Step 3 (Julia) has partial results: BabelStream passes on the emulated `cuda-ptx` routes, the four CUDA.jl `core` cases get past CUPTI and fail on other emulator gaps (Run H), the `hip/gfx1030` route runs `device/array` and `device/execution_control` and passes both, and on `levelzero` the oneAPI.jl `array`, `execution` and `device/intrinsics` cases pass (Run K) while `fft` still fails inside oneMKL. Step 7 has started: its NVML half is done, and AMD SMI remains. Step 5 (Triton) passes on the real RTX 4060 Ti and on the emulated `cuda-sass/sm_89` route (Runs L and M); no AMD target ran. Steps 4 and 6 have not started. It depends on `concurrency-checking.md` steps 1 and 2 to classify failures, which are done (its steps 3 to 7 are not marked done). Step 7 depends on `machine-identity.md`, whose steps 1 to 5 are marked done.

Each result below names the route or real device it ran on and identifies its run; run logs are not kept in the repository, so the run IDs below are the stable references. Runs A to D lived under the worktree's `target/conformance/emulated/direct/`. Paths that begin with a route name, such as `cuda-ptx-sm_89/`, are relative to the run directory:

- Run A: `run-1794816923696879407-0`, the `interpreters-bounded` workload on `cuda-ptx/sm_89` and `cuda-ptx/sm_89/clang`, before the include list was corrected. Per route, `junit.xml` lists 241 testcases: 232 pass and 9 fail (Numba 238 cases: 232 pass, 6 fail; Julia 3 cases: all fail).
- Run B: `run-1794818705200584085-0`, the same workload on the `levelzero` route. `junit.xml` lists 4 testcases, all failed. Superseded by Run D, below.
- Run C: `run-1794828293754483810-0`, the same workload on `cuda-ptx/sm_89` and `cuda-ptx/sm_89/clang` with the corrected include list (`conformance/workloads/interpreters-bounded.toml`, commit `95d826fa`). `junit.xml` lists 500 testcases, 250 per route: 476 pass and 24 fail, 12 per route.
- Run D: `run-1794830667312584475-0`, the same workload on the `levelzero` route, after the `oneAPI.jls` failure history was moved aside. `junit.xml` lists 4 testcases: 3 failed and 1 passed on retry.
- Run E: `run-1794838871438054626-0`, the same workload on `cuda-ptx/sm_89` and `cuda-ptx/sm_89/clang`, from an empty interpreter directory, after the T50 fixes. The run summary reports `470 passed (0 completion only), 8 skipped, 22 failed (0 time limit), 0 not run of 500 cases in 112.2 s`. Per route, `junit.xml` lists 250 testcases: 235 pass, 4 skip, 11 fail.
- Run F: `run-1794833570282972333-0`, the same workload on `hip/gfx1030`, after the listing and shim fixes.
- Run G: `run-1794840321391561769-0`, four `julia_tests_oneapi` cases on `levelzero` with `GEMSTONE_TRACE_LIST=levelzero`.
- Run K: `run-1796840508757200933-0`, `julia_tests_oneapi` (`array`, `execution`, `fft`, `device/intrinsics`, `kernelinterface`, `unions`, `kernelabstractions`) on the `levelzero` route from main `0b9ca371`, 8 threads, `GEMSTONE_TRACE_LIST=levelzero`.

## Goal

Run GPU packages from Python and Julia unchanged under gemstone, with their vendor libraries as shipped, and keep them as conformance cases. Gemstone stays at its layer: above the kernel driver, below the vendor implementation. It provides `libcuda.so.1`, the HIP and HSA runtimes, the Level Zero driver, and the OpenCL ICD, and nothing in a package or vendor library is replaced or patched.

## Current state

- Conformance builds C, C++, CUDA, HIP, SYCL, and OpenMP programs in containers, runs them under gemstone, and groups them into workloads such as `short`, `miniapps`, and the bounded vendor conformance test suites.
- The `interpreters-bounded` workload runs Numba, Triton, and Julia cases on the emulated `cuda-ptx` and `levelzero` routes (Runs A to D) and Triton on the emulated `cuda-sass/sm_89` route (Run L). No Numba or Julia case has run on a `cuda-sass` route. No interpreter case has run on the `hip` route, which stops at discovery (Step 3).

## Packages

- **Numba** (`numba-cuda`): generates PTX through NVVM and calls the driver API directly. Small, and the first case.
- **Julia:** CUDA.jl, AMDGPU.jl, oneAPI.jl, and KernelAbstractions.jl. BabelStream's Julia variants `CUDAStream.jl`, `AMDGPUStream.jl`, and `oneAPIStream.jl` have been attempted (Step 3). `KernelAbstractionsStream.jl` has not.
- **CuPy:** NVRTC and the CUDA maths libraries (cuBLAS, cuFFT, cuRAND, cuSPARSE, cuSOLVER) as shipped.
- **Triton:** its own compiler, producing cubins for NVIDIA and code objects for AMD.
- **PyTorch:** precompiled fat binaries, cuBLAS and cuDNN, NVRTC for fused element-wise kernels, and Triton through `torch.compile`. The largest, and the last.

## Design

- A new conformance source kind for interpreter-hosted programs. Its environment is pinned by a lock file: pip requirements with hashes, or a Julia `Manifest.toml`. The environment builds on the host at run time and caches keyed by the lock file.
- A case is a test identifier from the package's own suite, or a small program kept in gemstone. Each package's suite is far larger than an emulated run can afford, so bounded workloads choose by module or name pattern, not by a hand-kept list.
- Each failure is classified: emulator defect, missing entry point, missing code for the target (a wheel with no SASS or PTX for it), race in the program or library (from `concurrency-checking.md`), or time limit.

## Steps

### 1. Harness and inventory

- The source kind, the environment cache, and one Numba case end to end.
- For each package, record which driver-level libraries it loads and which entry points it calls, so missing entry points appear as a list before any test runs.
- Completed:
  - Interpreter-hosted source kind with lock-file keyed environment cache in `conformance/interpreters/`.
  - Numba environment pinned via `requirements-numba.txt` and standalone CPython 3.12.
  - Driver inventory for Numba (Run E, `cuda-ptx-sm_89/python_numba/0/output.log`, emulated `cuda-ptx/sm_89`): driver API 13030; the case now derives its expected set from the package, `numba.cuda.cudadrv.drvapi.API_PROTOTYPES`, and fails when the driver lacks an entry point Numba calls. The log reports `entry points called by numba: 75` and `missing entry points called by numba: 0`, so the case passes. It also lists the entry points `cuda-bindings` exposes that Numba does not call: 392, of which 19 are missing under gemstone, the EGL, GL, and VDPAU interop entry points (`cuEGLStream*`, `cuEventCreateFromEGLSync`, `cuGLGetDevices`, `cuGraphicsEGLRegisterImage`, `cuGraphicsGLRegister*`, `cuGraphicsResourceGetMappedEglFrame`, `cuGraphicsVDPAURegister*`, `cuVDPAUCtxCreate`, `cuVDPAUGetDevice`). Run A's earlier figures (467 referenced, 19 missing) counted every name `cuda-bindings` exposes, not what Numba calls.
  - `smoke/vector_add` passes on `cuda-ptx/sm_89` and `cuda-ptx/sm_89/clang` (Run E `junit.xml`). No `cuda-sass/sm_89` case has run.

### 2. Numba

- Bounded subsets of the driver and kernel tests in `numba-cuda`.
- Completed (Runs A and C, emulated `cuda-ptx/sm_89` and `cuda-ptx/sm_89/clang`):
  - Run A: 238 bounded cases per route, 232 pass and 6 fail. Run C: 245 per route, 238 pass and 7 fail. The failing cases are the same on both routes. The occupancy case `cudadrv/test_cuda_driver.py::TestCudaDriver::test_cuda_driver_occupancy` passes on both routes (Run A and Run C `junit.xml`).
  - Run E, after the harness fixes: 245 cases per route, 235 pass, 4 skip, 6 atomics plus `test_max_reduce` fail. Skips are now reported as skipped (the 8 skips across both routes), where Runs A and C counted them as passes. Each of the 14 failures carries the label `package mismatch`, derived from the failure text: the `'atom.add.f64' not found`-style assertion or the `Signature mismatch` error, with no Gemstone error code present. The label `emulator defect` is now reserved for output that carries a `CUDA_ERROR_*` code.
  - Failing cases:
    - `cudapy/test_atomics.py`: `test_atomic_add_double`, `_2`, `_3`, `_global`, `_global_2`, and `_global_3` fail in Run E and in T65's real run. The legacy test tree (`numba/cuda/tests`, in the lead's interpreter) expects `red` above runtime version (12, 1) and `atom` otherwise, then asserts `f'{inst}.add.f64'` (`site-packages/numba/cuda/tests/cudapy/test_atomics.py`, about lines 560-573). The runtime is above (12, 1) in both runs, so the test expects `red`, while NVVM 13.3 emits `atom`. T65's real run failed on `'red.shared.add.f64' not found` (three cases) and `'red.add.f64' not found` (three cases). numba-cuda 0.30.4 accepts `(red|atom)` (`numba_cuda/numba/cuda/tests/cudapy/test_atomics.py`, about lines 684-698). On T71, all 26 shared `test_atomic_*_double*` cases pass on the real RTX 4060 Ti (Run I). The cause is the legacy test tree's expectation, not the emulator or the runtime version.
  - `cudapy/test_reduction.py::TestReduction::test_max_reduce`: not selected in Run A, whose include pattern named `cudapy/test_reduce.py`. Run C selects the whole module: its other six cases pass on each route, and `test_max_reduce` fails on both routes with `TypeError: Signature mismatch: 2 argument types given, but function takes 1 arguments` at `numba/cuda/kernels/reduction.py:241`, before any launch (`cuda-ptx-sm_89/python_numba/224/output.log`). The real RTX 4060 Ti fails it the same way on the legacy tree (t47 real-GPU run). On T71 it passes on the real RTX 4060 Ti in 7.22 s (pins `numba-7262f6e75c95be89`, commit `8fb8d006`), so the failure came from the legacy copy of `kernels/reduction.py`, not from the emulator.

- Run I, direct route on the real RTX 4060 Ti, pinned environment `numba-dccec4165817b571` (numpy 2.4.6, pytest 9.0.1, commit `8fb8d006`): `conformance: 1999 passed (0 completion only), 63 skipped, 0 failed (0 time limit), 0 not run of 2062 cases in 6715.4 s`. The earlier run on numpy 2.4.6 and pytest 8.4.2 (pins `numba-7262f6e75c95be89`, 5428.0 s) gave the same counts. The lead's T65 run on the same device, legacy interpreter (T65 real run, commit `9902f1b7`): `conformance: 1074 passed (0 completion only), 37 skipped, 411 failed (0 time limit), 0 not run of 1522 cases in 1786.6 s`. T65 collected the legacy `numba/cuda/tests` tree and T71 collects `numba_cuda/numba/cuda/tests`, which is why the populations differ (1522 and 2062 ids).
  - Like-for-like on the 1439 shared ids: 401 fail to pass, 997 pass to pass, 9 pass to skip, 13 skip to pass, 19 skip to skip, and no pass to fail or fail to fail. Only in T65: 83 ids (10 failed, 68 passed, 5 skipped), in legacy-only files (`cudadrv/test_mvc.py`, `cudadrv/test_ptds.py`) or legacy versions of shared files (40 in `cudapy/test_ufuncs.py`). Only in T71: 623 ids (588 passed, 35 skipped), in `numba_cuda`-only files (`cudapy/test_flow_control.py`, `cudapy/test_fp8_bindings.py`, `cudapy/test_bfloat16.py`, and others) or in `numba_cuda` versions of shared files.
  - Causes and fixes. numba and numba-cuda are not patched:
    - Group A (353 cases, NVVM rejects `-arch=compute_NN`): the system nvrtc 11.6 (`/usr/local/cuda`) loaded beside NVVM 13.3.73 advertised sm_35 to sm_87, so NVVM rejected `compute_35`. Pinned `nvidia-cuda-nvrtc==13.3.33`.
    - Group B (41 cases, `TypeError: Signature mismatch` raised by numba-cuda's `FixupArgs` pass, for example `TestGUFuncScalar.test_gufunc_old_style_scalar_as_array`): pinned `nvidia-nvjitlink==13.3.33`, which numba-cuda's `cu13` extra does not install. The captured output holds no nvJitLink warning, so this attribution rests on the fix, not on a logged warning.
    - Shim: the interpreter ran with PYTHONPATH and no site processing, so numba-cuda's `.pth` redirector never loaded and `numba.cuda` resolved to the legacy copy. The shim now drops PYTHONPATH and sets `CUDA_HOME`.
    - Group C (10 cases, `fixture 'r' not found`): the T71 collection no longer contains these ids. The legacy tree that T65 ran defines `test_multiple_hcmp_1` to `_5` (in `cudapy/test_intrinsics.py` and `cudapy/test_operator.py`) as functions taking `(r, a, b, c)`. Pytest collected them as tests and read `r`, `a`, `b` and `c` as fixtures, so setup failed (T65 real run, `run-1794938738622090499-0/cuda-ptx-sm_89/python_numba/1178/output.log`). numba-cuda 0.30.4 renames them to module-level helpers `multiple_hcmp_N`, with no `test_` prefix, so pytest does not collect them. The collected methods `test_multiple_float16_comparisons` in `TestCudaIntrinsic` and `TestOperatorModule` still call the helpers, and both pass on the real GPU (Run I). The T65 failures were collection artefacts, not kernel results. Discovery does not follow the package's own `pytest.ini`: the numba-cuda wheel ships none, and the command passes `-c conformance/interpreters/python/pytest.ini`. The rename, not the config, removed the ids. The `filecheck==1.0.6` pin stays, because `numba_cuda/numba/cuda/testing.py:25` imports `filecheck` on Python 3.10 and later.
    - Collection errors (14 before the pins): pinned numpy 2.4.6, cffi 2.1.1 and ml-dtypes 0.7.0. numpy 2.5.1 was tried and failed collection: `npdatetime_helpers.py:31` raises a DeprecationWarning for `np.timedelta64("nat")`, and `pytest.ini` `filterwarnings = error` makes it a collection error (`real-run-3.log`). The pin stays at 2.4.6 with that reason in `requirements-numba.txt`. pytest 9.0.1 is kept.
    - Caching: numba 0.68.x stamps cache index files with a sha256 of the source; numba-cuda 0.30.4 stamps `(st_mtime, st_size)`. CPU and CUDA entries share one `.nbi`, so each side discards the other's index. Pinned numba 0.67.0 with llvmlite 0.49.0, the newest release whose stamp matches.
  - Skips (63): benchmarks needing torch or cupy, multi-GPU cases, test binaries not built (`NUMBA_CUDA_TEST_BIN_DIR` unset), nvdisasm, upstream Issue #317 (seven `test_streams` cases), and runtime-version gates. Seven cooperative-groups cases, five doc examples, and `test_cffi.py::TestCFFI::test_from_buffer` that T65 skipped now pass. The likely cause is the static `libcudadevrt.a`, present in the T71 venv and not found under the lead's interpreter. This is not confirmed.
- Run J, emulated `cuda-ptx/sm_89`, `CONFORMANCE_JOB_COUNT=2`, on the final pins (numpy 2.4.6 and pytest 9.0.1, key `numba-dccec4165817b571`; `conformance: 1934 passed (0 completion only), 63 skipped, 65 failed (0 time limit), 0 not run of 2062 cases in 4789.7 s`). Run 3 on key `numba-7262f6e75c95be89` (numpy 2.4.6 and pytest 8.4.2; 83 failures) is superseded. The same route on the T65 interpreter gives `conformance: 1051 passed (0 completion only), 37 skipped, 434 failed (0 time limit), 0 not run of 1522 cases in 1394.6 s` (T65 emulated run).
  - Like-for-like on the 1439 shared ids: 417 fail to pass, 948 pass to pass, 26 pass to fail, 7 fail to fail, 9 pass to skip, 8 skip to fail, 5 skip to pass, and 19 skip to skip.
  - The 65 failing ids on T71 are: 24 absent from T65, 7 failing there, 26 passing there, and 8 skipped there. The 34 that passed or skipped on T65 are new emulator-side failures. Classification: 48 `emulator defect` (a `CUDA_ERROR_*` code in the output) and 17 `unclassified`.
  - Against run 3, 19 failures are gone and one is new: `cudadrv/test_managed_alloc.py::TestManagedAlloc::test_managed_array_attach_global` (`AssertionError: False is not true`). Run 3 used pytest 8.4.2, so the two runs differ in pins as well as in the emulator; the cause of the change is not established.
  - All 65 pass on the real RTX 4060 Ti in Run I, and so do the 19 ids that dropped out. A pass on real hardware with the same pins points at the emulator, but no root cause is confirmed. Each failure's first error line was listed in the T71 lane report for ticketing.

### 3. Julia

- `JuliaStream.jl` on CUDA, AMDGPU, oneAPI, and KernelAbstractions, compared with the C++ models.
- Bounded subsets of each package's tests.
- Completed:
  - The pinned Julia manifests under `conformance/interpreters/julia/` pin Julia 1.13.4 (`julia_version = 1.13.4`) and KernelAbstractions.jl 0.10.7. CUDA.jl 6.5.1 and CUPTI.jl 6.5.1 are pinned in `cuda/tests/Manifest.toml` and `cuda/babelstream/Manifest.toml`, AMDGPU.jl 2.11.0 in `amdgpu/tests/Manifest.toml`, and oneAPI.jl 2.10.0 in `oneapi/tests/Manifest.toml`.

#### CUDA.jl

Runs A and C, emulated, `cuda-ptx/sm_89` and `cuda-ptx/sm_89/clang`:

- Run A: `core/initialization` and `core/cudadrv` fail on both routes at start with `CUPTI.CUPTIError(code=CUPTI.CUptiResult(0x00000001))` (`cuda-ptx-sm_89/julia_tests_cuda/1/output.log` and `/0/output.log`).
- Run C: all four `core` cases fail on both routes with the same error: `core/array` (`julia_tests_cuda/0`), `core/broadcast` (`/1`), `core/cudadrv` (`/2`), and `core/initialization` (`/3`). Each stops at its first CUPTI call and prints no testset result line, so no per-case pass count exists (Run C `output.log` files).
- Run E: the same four `core` cases fail on both routes, each labelled `unclassified`: the failure text carries a `CUPTI.CUPTIError` and no Gemstone error code or known upstream mismatch (Run E). The cause was the CUPTI export-table gap described below, since closed.
- Run H, emulated `cuda-ptx/sm_89` only, after the export tables above (`conformance: 0 passed (0 completion only), 0 skipped, 4 failed (0 time limit), 0 not run of 4 cases in 82.3 s`). No case reaches a CUPTI error. The first errors:
  - `core/array` (43.5 s) and `core/broadcast` (69.1 s): `CUDA error: operation not supported (code 801, ERROR_NOT_SUPPORTED)` from `cuDeviceGraphMemTrim`, called by `trim_pools` in `reclaim.jl:140` (Run H case logs `case0.log` and `case1.log`, lines 78-90).
  - `core/cudadrv` (65.6 s): 205 pass, 9 fail, 12 error, 1 broken of 227 (`emu-out/case2.log`, line 69). Failures include `cache_config`, `shmem_config`, and `limit` readbacks (`cudadrv.jl:200`, `:212`, `:226`), the JIT error log (`:303`), event timing (`:332-336`), and 801 errors at `:364`, `:632`, `:857`, `:1090`, `:1101`, and `:1173`, and `invalid argument` at `:564-572`.
  - `core/initialization` (82.3 s): 56 pass, 1 fail, 1 error of 58 (`emu-out/case3.log`, line 73). The subprocess initialisation check fails (`initialization.jl:29`, its output is not captured), and `stream_flags(stream())` raises 801 (`initialization.jl:310`).
  - A worktree whose path contains `cupti` (or another substring of CUDACore's `runtime_libraries` list) makes every loaded library warn `CUDA runtime library ... was loaded from a system path`. With a worktree named `lane-cupti`, 57544 bytes sat unread in the test worker's stderr pipe while the worker blocked in `uv_write`, and `core/cudadrv` and `core/initialization` hit the 1800 s limit (T56 emulated run on lane `lane-cupti`, commit `4d406068`). Run H used a worktree path without those substrings.
- Real RTX 4060 Ti baselines (t47 real-GPU runs): `core/initialization` 63 of 63 pass in 29.2 s; `core/cudadrv` 2216 pass and 1 broken of 2217 in 45.4 s.
- `julia_babelstream_cuda/babelstream` failed on both routes in Runs A and C: `CUDA error: operation not supported (code 801)` from `cuThreadExchangeStreamCaptureMode`, reached through `relaxed_capture_mode` (`cudadrv/graph.jl:53`) (`cuda-ptx-sm_89/julia_babelstream_cuda/0/output.log` of Run A). The entry point is now implemented with the per-thread mode exchange and the capture-unsafe prohibition (`native/cuda/src/runtime.cpp`, `native/include/gemstone/graph.hpp`), with a committed native test in `native/cuda/test/graphs.cpp`. The semantics follow T50 probes of the real RTX 4060 Ti driver. In Run E the case passes on both routes (`junit.xml`: `julia_babelstream_cuda/babelstream` passed on `cuda-ptx-sm_89` and `cuda-ptx-sm_89-clang`).
- Run A's include list named `base/array` and `base/broadcast`, but the package's `--list` output names them `core/array` and `core/broadcast` (t47 `--list` probe on the real RTX 4060 Ti), so neither was selected. Commit `95d826fa` fixes the names, and Run C selects both.

Earlier t24 runs, not repeated on this branch. The build revision is not recorded:

- `base/array` on device `Gemstone PTX emulator`: 128 pass, 79 error, 207 total (t24 run). The route is not recorded.
- `base/broadcast` on device `Gemstone PTX emulator`: 0 pass, 25 error, 25 total (`julia-test-cuda-broadcast.log`). The route is not recorded in the log.
- `CUDAStream.jl` on the real RTX 4060 Ti: the t24 real-GPU run names the device. It has no launch or verification line, so no BabelStream result is claimed.

CUPTI export tables, the cause of the `core` failures, now served. `cuptiGetVersion` in libcupti 2026.3.1 (API 13.4.1, the Julia depot artefact `julia-cuda-2f323917ba77a1e0`) requests two driver export tables through `cuGetExportTable` and fails with `CUPTI_ERROR_INVALID_PARAMETER` when the first request fails. Observed on the real RTX 4060 Ti driver 620.70.06 with an interposed `libcuda.so.1` that wrapped every table entry and logged its calls (T56 probe; the derived contract is pinned by the native tests named below):

- Table `7cb63f9b9ca48e42a484beb66e6aed7f`: first word 560 (70 words, 67 non-null entries; entries 36 and 37 are null). libcupti calls only entry 67, from `libcupti.so+0x1038e9`, as `(void **out, void **callbacks, unsigned index, unsigned count)` with `index` 8 and `count` 227. Disassembly of the driver entry (`libcuda.so.620.70.06+0x54a600`) and direct calls from the T56 probe program (`probe2-real.log`) give its contract: null `out` or `callbacks` returns 400 (`CUDA_ERROR_INVALID_HANDLE`) and leaves `*out` alone; the first call fixes the registered table and count for the process; later calls ignore their own table and count; `index < count` stores `callbacks[index]` and returns 0, otherwise stores null and returns 1.
- Table `d7bd8af8e7acca4abdbcfb1f1b3fcf33`: first word 112 (14 words, 13 non-null entries). libcupti calls only entry 3, from `libcupti.so+0xfe80e`, as `(int *state)`. Null returns 1; the state is 2 before `cuInit`, 0 after it, and 1 after driver teardown (T56 probe).
- libcupti requests `d7bd...` once more at process exit (T56 real-init export trace). The real driver then answers `CUDA_ERROR_DEINITIALIZED` (4) for both tables and leaves the output pointer untouched (T56 probe `FINI` lines).
- Real runs of the four `core` cases with the logging driver request only these two tables for libcupti and call only those two entries: `core/initialization` 63 of 63 pass in 29.5 s, `core/cudadrv` 2216 pass and 1 broken of 2217 in 40.9 s, `core/broadcast` 46 of 46 pass in 29.0 s (T56 real-GPU runs; call traces `real-*-exp.log`). `core/array` fails on the real GPU before any CUPTI use with `ArgumentError: Package ChainRulesCore not found in current path` from `test/core/array.jl:2` (`real-core_array-run.log`, line 78). The pinned test environment lacks that package.
- The real libnvidia-ml also requests table `69a28e9f24498b47b030c5da330ea4e9` (408 bytes) and calls entries 19 to 25 during those runs. Gemstone ships its own NVML, which does not request it.
- Unobserved entries of both tables stay null in Gemstone, as in `DriverMetadataInterfaceTable`. Their signatures are unknown.

Gemstone serves both tables (`native/cuda/src/runtime.cpp`: `ToolsDriverStateTable`, `ToolsCallbackRegistryTable`) with entries 3 and 67 implemented to the contracts above. The state is 0 once `cuInit` has succeeded, and 1 once the command queue is destroyed at exit. Both table requests return `CUDA_ERROR_DEINITIALIZED` after teardown. Native tests: `native/cuda/test/execution-unavailable-smoke.cpp` (entry 3 argument check, entry 67 contract), `cross-workgroup.cpp` (state 0 after `cuInit` under the emulator service), and `tools-export-tables-exit.cpp` (state 2 before `cuInit`, then status 4 and state 1 after teardown). The earlier emulator trace for the failing request was captured in the T47 lane.

#### AMDGPU.jl

- `device/array`: 22 of 22 pass, and `device/execution_control`: 5 of 5 pass, both on emulated `Gemstone gfx1036`. These are earlier t24 runs; the logs did not record the route.
- `hip/gfx1030` route, emulated, after the listing and shim fixes (Run F, run directory `run-1794833570282972333-0`): `julia_tests_amdgpu` discovers 99 cases (T50 `--list` run). The bounded workload selects `device/array` and `device/execution_control`; both pass (27.87 s and 28.27 s), and `julia_babelstream_amdgpu/babelstream` fails in 6.56 s. Two defects hid the cases before. `--list` ran AMDGPU.jl's Enzyme setup and `cases()` did not parse the boxed test list; `package_tests.jl` now stubs `Pkg.add` for listing and parses the box and bullet forms. The shim did not set `ROCM_PATH` on the hip route, because the emulated `libamdhip64` sits on `LD_LIBRARY_PATH`, not `LD_PRELOAD`, so AMDGPU.jl loaded the host vendor HIP and reported `hipErrorNoDevice`; `shim-julia.sh.in` now derives it from `LD_LIBRARY_PATH`. Earlier t47 notes on the `ROCR_VISIBLE_DEVICES` and `HIP_VISIBLE_DEVICES` selectors apply to the listing branch only.
- `AMDGPUStream.jl` on the hip route fails with `Device 1 out of range (1..0)` (emulated: `run-1794833570282972333-0/hip-gfx1030/julia_babelstream_amdgpu/0/output.log`; earlier t24 runs with and without gemstone). Cause: the pinned BabelStream source enumerates devices with `AMDGPU.get_agents(:gpu)` inside a `try`, and AMDGPU.jl 2.11.0 defines no `get_agents` (no match in `packages/AMDGPU/xsnzc/src` of the depot `julia-amdgpu-2842773f81864b0b`), so the error is swallowed and the device list is empty. Classification: package mismatch, not an emulator defect.
- The C++ HIP BabelStream on `Gemstone gfx1030` passes (earlier t24 run).

#### oneAPI.jl

Runs B, D and K, emulated `levelzero` route. CI run 47757154254 (`b5cf45e1`) is the last completed CI run whose `levelzero-0` and `levelzero-1` report artefacts were read for the current state:

- `level-zero` testset (`levelzero/julia_tests_oneapi/2/output.log`): Run B had 50 pass, 1 error, of 51. The error is `ZE_RESULT_ERROR_HANDLE_OBJECT_IN_USE` at `level-zero.jl:377`. It did not recur in Run D. There, attempt 1 failed at 8.08 s (line 34) and attempt 2 passed 50 of 50 in 33.7 s (lines 36-40). The first-attempt cause is not captured, so the case is classified flaky and passed on retry. Real Intel Arc A750: 50 of 50 pass (t24 real-GPU run).
- `array` testset (`levelzero/julia_tests_oneapi/0/output.log`): 53 pass, 36 error, of 89, in Run B and again in Run D. All 36 errors are `ZE_RESULT_ERROR_UNSUPPORTED_FEATURE`. The status comes from the SPIR-V virtual machine: its trace for the failing kernel `gpu_mapreduce_1d_kernel_` prints `Gemstone Level Zero: composite insertion requires scalar data` (t24 SPIR-V VM trace, line 71), raised as `Fault.Unsupported` at `isa/spirv-vm/src/main/scala/net/kurobako/gemstone/isa/spirv/InvocationMachine.scala:920`, where the inserted value or the composite has no scalar lanes (pointer-valued composites). That trace is from a t24 run, not Run D, whose logs do not print it. This is a missing machine feature, not a package limitation: the same testset passes 244 of 244 on the real Arc A750 (t24 real-GPU run). Construct and extract on pointer-valued composites reject the same way, so a fix needs a new representation in the machine and is not made here. Fixed since: `f54f4219` ("carry pointers in spirv composites") gives a pointer inside a composite its address lane and makes `OpCompositeInsert` accept a pointer member, with the 11 reduced cases of `PointerCompositeSuite` (`isa/spirv-vm`). Run K passes `array` (251 of 251, 1105.0 s) and CI run 47757154254 passes it too (251 of 251, 3039.5 s), so the 36 errors no longer reproduce.
- `execution` testset (`levelzero/julia_tests_oneapi/1/output.log`): 35 pass, 1 fail, 32 error, 1 broken, of 69. All 32 errors are `ZE_RESULT_ERROR_UNSUPPORTED_FEATURE`; the source has not been traced for this testset and is inferred to be the same fault as `array`. The failure at `execution.jl:237` (`"" == "2"`, from `oneAPI.@print`) is inferred to be device printf output not forwarded. No trace confirms it. Run K passes `execution` (154.9 s), so neither the 32 errors nor the `@print` mismatch reproduce; the Level Zero completion does forward device prints (`collectCompletion` calls `CompletionPrints`, `native/rpc/completion.cpp`).
- Run B reported all four cases failed. Run D supersedes it: 1 passed and 3 failed. The failure-marker drop that made the intermediate run select one case is recorded in the report.
- CI run 43820128008 (main `d1fcdea9`), shard `sycl-0`, emulated `sycl` route (`4260 passed (0 completion only), 30 skipped, 50 failed (0 time limit), 0 not run of 4340 cases in 3511.5 s`). The 50 failures are one `julia_babelstream_oneapi` case and 49 `julia_tests_oneapi` cases, all labelled `emulator defect` by the old default. Read from the shard's report artefact (the `output.log` of each case):
  - 42 cases print `ZE_RESULT_ERROR_UNSUPPORTED_FEATURE`: `array`, `execution`, `gpuarrays/*` (accumulate, base, broadcasting, `ext/jld2`, findall, indexing, linalg, math, random, reductions, reverse, sorting, sparse, statistics, uniformscaling, unions), `indexing`, `onemkl`, and `sorting`. Four of them were rerun locally with `GEMSTONE_TRACE_LIST=levelzero` (Run G: `sorting`, `gpuarrays/random`, `gpuarrays/reverse`, `gpuarrays/reductions/sum prod`); each logs `Gemstone Level Zero: composite insertion requires scalar data` next to the status (Run G trace), the known pointer-valued composite fault. The other 38 share the status but were not traced individually. This run is on `d1fcdea9`, before `f54f4219`, so these composite failures are the ones fixed above; Run K and CI run 47757154254 do not reproduce them for `array` and `execution`.
  - 5 cases fail before any kernel with `ArgumentError: Package X not found in current path`: `device/intrinsics` (UnsafeAtomics), `fft` (AbstractFFTs), and `kernelabstractions`, `kernelinterface`, and `unions` (KernelInterface). The test workers' project lacks these packages. This is new, not an emulator defect, and is not yet fixed. Fixed by `273d4b70`, which adds AbstractFFTs, KernelInterface and UnsafeAtomics to the pinned test project; Run K passes `device/intrinsics` and `fft` gets past package loading to oneMKL, so the packages resolve.
  - `level-zero`: `ZE_RESULT_ERROR_HANDLE_OBJECT_IN_USE` at `level-zero.jl:377`, the same error as Run B. It is flaky (Run D passed on retry) and has no cause established.
  - `profile`: PTI logs `Level-Zero Introspection API is not present. Local Collection not possible`, then the testset errors. New; Gemstone's Level Zero driver does not expose the tracing layer. Not traced further.
  - `babelstream`: `@LocalMemory not defined`, the known package mismatch. The case passes in CI run 47757154254 (14.5 s), so no label is produced.
- `oneAPIStream.jl` fails at load with `UndefVarError: @LocalMemory not defined in Main` (`levelzero/julia_babelstream_oneapi/0/output.log`). The same error appears without gemstone (t24 run, line 3), so the emulator does not cause it. A grep of the depot's packages (`target/conformance/interpreters/julia-oneapi-9151e77dcb2fe024/packages/`) finds no `macro LocalMemory` and no `@LocalMemory`, so this is a test-artefact mismatch, not an emulator defect. Its junit label reads `emulator defect`, the default `classify` returns when no keyword matches (`conformance/interpreters/julia/package_tests.jl:5-12`). That label is wrong for this case. `babelstream.jl` now classifies `@LocalMemory` with `not defined` as `package mismatch` (`273d4b70`), and the case passes in CI run 47757154254.
- Still failing on the current tree: `fft` (Run K 114.0 s; `commit failed (-1)` from oneMKL `mkl/fft.jl:191`. T203 traced the failing plan commit's Level Zero calls and no Gemstone entry point returned an error, so the cause is not established in Gemstone), and `gpuarrays/sparse` (CI run 47757154254 timed out at 4800 s; T330 measured 623 s with 8 threads and found it slow, not hung, because CI has 4 vCPUs). `array` is slow rather than broken: 3039.5 s in CI and 1105.0 s in Run K. Run K also passes `kernelabstractions` (3800.0 s), and does not reach `kernelinterface` or `unions`.
- The C++ SYCL BabelStream passes on the emulated `Gemstone Virtual SPIR-V GPU`, at its default double precision (earlier t24 run; route not recorded). Its `--float` option is rejected (`levelzero-babelstream-cpp-float.log`).

#### KernelAbstractionsStream.jl

No run log exists for any route. No result is claimed.

#### Environment footprints

Measured with `du` in the t47 lane:

- Standalone CPython 3.12.16: 234 MB.
- Numba environment: 551 MB. The wheels cache is a separate directory, 163 MB.
- Standalone Julia 1.13.4: 1.1 GB.
- Julia depots: CUDA.jl 5.0 GB, AMDGPU.jl 1.2 GB, oneAPI.jl 3.3 GB.

### 4. CuPy

- Array, kernel, and maths-library tests, on CUDA first.

### 5. Triton

- The tutorial kernels (vector add, softmax, matrix multiply) and a bounded subset of the unit tests, on NVIDIA and AMD targets.
- Completed:
  - The `triton` interpreter package, environment pinned by `requirements-triton.txt` (Triton 3.9.0, numpy 2.4.6, pytest 9.0.1), cases in `conformance/interpreters/python/triton_cases.py`: a driver entry-point inventory, the three tutorial kernels written without a tensor framework (device memory through libcuda with ctypes), and the bounded unit subset. The Triton source for the tests is pinned in `conformance/dependencies.cmake`. The environment is 1.1 GB.
  - The bounded unit subset is the Triton v3.9.0 test modules that need no third-party tensor framework: `language/test_compile_only.py`, `language/test_frontend.py`, `language/test_module.py`, `runtime/test_interpreter.py`, `test_filecheck.py`, `test_utils.py`, `tools/test_linear_layout.py`, and `tools/test_stable_toposort.py`, 924 cases. The rest of Triton's suite imports torch, so it is out of this subset. On Python 3.12 the wheel declares no runtime dependency of its own.
  - Inventory on the RTX 4060 Ti: driver API 13050, 22 entry points called by Triton, 0 missing. The expected set is derived from the dlsym list in the wheel's `backends/nvidia/driver.c` and the undefined `cu*` symbols of the compiled launcher.
  - Run L, direct route on the real RTX 4060 Ti (`cuda-sass/sm_89`, `run-1796835717688764844-0`): `928 passed (0 completion only), 0 skipped, 0 failed (0 time limit), 0 not run of 928 cases in 3.3 s`. The tutorial cases pass in 2.52 s (matmul), 2.85 s (softmax) and 2.90 s (vector add); the inventory in 1.46 s.
  - Run M, emulated `cuda-sass/sm_89` (`run-1796838543220310637-0`): `928 passed (0 completion only), 0 skipped, 0 failed (0 time limit), 0 not run of 928 cases in 5.7 s`. The inventory reports driver API 13030 with the same 22 entry points and 0 missing. No case fails, so no failure needs a classification and no emulator defect is recorded.
  - The package attaches to every vendor CUDA route. A cubin-only image has a load path on PTX routes too (`native/cuda/src/runtime.cpp`, `cudartLoadModuleImage` and `__cudaRegisterFatBinary` fall back to the cubin when the code mode does not execute PTX), but only the SASS route has run.
- AMD: no target ran. Triton's AMD driver subclasses a torch-based `GPUDriver` (`triton/backends/driver.py:163`), and only reports itself active under a ROCm PyTorch build (`triton/backends/amd/driver.py:361-366`), so an AMD target needs a ROCm torch, a multi-GB wheel outside this round. Blocked on that.

### 6. PyTorch

- Small model forward and backward passes, `torch.compile` through Triton, and a bounded subset of the CUDA tests. CUDA wheels first, ROCm wheels after AMDGPU.jl and Triton on AMD pass.

### 7. Management queries

- Tests that call NVML or AMD SMI, such as device utilisation queries.
- Completed for NVML through its Python bindings:
  - The `nvml` interpreter package runs `python_nvml` (`conformance/interpreters/python/management_cases.py`) on the `vendor` CUDA routes, selected by `conformance/workloads/management-bounded.toml`. Its cases are `nvml/inventory`, `nvml/device`, `nvml/memory`, `nvml/utilization`, `nvml/clocks`, `nvml/processes`, and `nvml/sensors`. `nvml/inventory` derives the NVML entry points pynvml calls from the shipped package source and checks each resolves; `nvml/device` compares NVML's name, UUID, PCI bus ID, and memory total with the CUDA driver bindings; the others query memory, utilisation, clocks, process lists, and sensors. The environment is `conformance/interpreters/python/requirements-nvml.txt`: nvidia-ml-py 13.580.82, cuda-bindings 13.1.0, and cuda-pathfinder 1.5.0, installed with hashes.
  - Real RTX 4060 Ti, direct route `cuda-ptx/sm_89` (run-1796827105979638137-0): `conformance: 7 passed (0 completion only), 0 skipped, 0 failed (0 time limit), 0 not run of 7 cases`. The host driver 620.85.02 reports CUDA driver API 13050; NVML and CUDA agree on name (`NVIDIA GeForce RTX 4060 Ti`), UUID (`GPU-be85ffc0-f526-d05e-a2c2-8bfeee2105b3`), and PCI bus ID, and their memory totals differ by 2.4% (NVML 17175674880, CUDA 16767713280), within the case's 5% tolerance. Sensors read temperature 48 C, power 10952 mW, and fan 0%.
  - Emulated `cuda-ptx/sm_89` (run-1796827114558264206-0): `conformance: 7 passed (0 completion only), 0 skipped, 0 failed (0 time limit), 0 not run of 7 cases`. The device is the default `Gemstone PTX emulator`; NVML and CUDA agree on name, UUID (`GPU-4748494a-4b4c-4d4e-4f50-515253545556`), PCI bus ID, and 8 GiB total memory. Memory used and GPU and memory utilisation read 0, graphics, SM, and memory clocks read 1500 MHz, both process lists are empty, and temperature, power, and fan return not-supported, as the machine-identity design expects for sensors.
  - Emulated `cuda-sass/sm_89` (run-1796827128725582509-0): `conformance: 7 passed (0 completion only), 0 skipped, 0 failed (0 time limit), 0 not run of 7 cases`, the same results on the SASS route.
  - `nvml/inventory` on the emulated route reports driver API 13030 and 377 entry points called by pynvml, none missing. nvidia-ml-py 13.615.71 was tried first and reports 15 missing entry points (`nvmlDeviceGetAdaptiveTgpModeInfo_v1`, `nvmlDeviceGetBankRemapperStatus_v1`, `nvmlDeviceGetGpuFabricInfo_v4`, `nvmlDeviceGetMemoryLimits_v1`, `nvmlDeviceGetNvLinkTelemetrySamples_v1`, `nvmlDevicePerfMetricsGetSamples_v1`, `nvmlDeviceSetAdaptiveTgpMode_v1`, `nvmlDeviceSetMemoryLimits_v1`, `nvmlDeviceSetNvlinkBwModeAsync_v1`, `nvmlEventSetGetContextCount_v1`, `nvmlEventSetGetContextData_v1`, `nvmlEventSetGetContextInfo_v1`, `nvmlEventSetGetGpuOperationalEventContextLegacyXid_v1`, `nvmlEventSetRegisterGpuOperationalEvents_v1`, `nvmlEventSetWait_v3`), all newer than the pinned CUDA 13.3 NVML header, so the requirement is pinned to the version that matches the header.
  - No emulated case fails, so none needs a race or emulator-defect classification. Every case that runs on the emulated route also passes on the real card.
- Remaining: AMD SMI. The amdsmi Python interface comes from the ROCm tree (`py-interface`), not a wheel, and the workstation has no AMD discrete GPU, so it needs an environment built from that interface and a HIP-route baseline for the gfx1036 integrated GPU.

## Checks

- Test first, seen failing, for behaviour changes in gemstone.
- Every failure carries a classification, and emulator defects get a reduced case in gemstone's own suites.
- Failures stay red.

## Risks to confirm

- Size: the PyTorch CUDA wheels and their NVIDIA dependencies are several GB, and the ROCm wheels are larger. The cache must hold them without bloating every conformance image. The CUDA.jl depot alone is 5.0 GB (Step 3).
- Time: PyTorch loads cuBLAS and cuDNN and runs many small kernels at start-up, which may not fit an emulated time budget.
- Driver version checks: packages may compare the driver version gemstone reports with the toolkit they ship, and refuse to run below it. The Numba inventory reports driver API 13030 (Run A `cuda-ptx-sm_89/python_numba/0/output.log`, line 1).
- Targets: a wheel carries SASS for a fixed set of architectures plus PTX for the newest, so the target must be one it covers.
- Licences: whether vendor wheels may sit in the conformance cache and package, or must be fetched at build time only.
- Device discovery: a failed case drops out of the next discovery, because `cases()` ignores the failure-marker bullets. The `hip/gfx1030` route now discovers 99 AMDGPU.jl cases (Step 3). The `levelzero` route now passes `array`, `execution`, `device/intrinsics` and `kernelabstractions` (Run K), and `fft` still fails inside oneMKL (Step 3).
- Discovery failures: a program whose listing fails is now one failed case named `discovery` with the listing output and its classification, and every other program in the target still runs (CI run 43820128008 lost 16 of 23 shards to one program's failed listing, for example `conformance: test discovery failed for cuda-sass-sm_86/julia_tests_cuda (exit 1)` in shard `cuda-3`).
- Listing without a host driver: the Julia listing now runs under the route's emulated driver and clears only the device selectors, because CUDA.jl's `setup.jl` asserts `CUDA.functional(true)` and its list depends on the device. CI failed with `CUDA driver not found` since the listing had cleared the emulated driver. `listing.jl` stubs `Pkg.add` and the print-only `CUDA.versioninfo`, which hits the CUPTI gap above. Proof: a Fedora 45 container with no `/dev/nvidia*`, `/dev/kfd`, or `/dev/dri` and no driver libraries in `ldconfig -p` ran `emulate --dry-run` for `cuda-ptx/sm_89`, `hip/gfx1030`, and `levelzero` and listed `julia_tests_cuda` 4, `julia_tests_amdgpu` 2, and `julia_tests_oneapi` 3 cases (T50 container probe, exit 0).

## PTX on the `cuda-sass` routes

- Programs that hand the driver PTX at run time (Numba through `cuLinkAddData` and `cuLinkComplete`, CUDA.jl through `cuModuleLoadDataEx`) failed with `CUDA_ERROR_NOT_SUPPORTED` on every SASS route, because the strict mode refused text PTX. A real driver compiles the PTX for its GPU.
- Gemstone now compiles the PTX that a module load or link supplies to a cubin for the route's architecture with `libnvJitLink` (`nvJitLinkAddData` with PTX inputs and `-arch=sm_NN`, then `nvJitLinkGetLinkedCubin`), and executes the SASS. Several link inputs go to one link, so extern functions resolve across them. Embedded fatbin PTX is unchanged: the fatbin's cubin runs.
- Why `libnvJitLink`: the CUDA toolkit EULA's Attachment A lists `libnvJitLink.so` and `libnvJitLink_static.a` as redistributable ("NVIDIA JIT Linking Library") and names neither `ptxas` nor `nvlink`. The 13.3 CUDA support closure already ships `libnvJitLink`, so nothing new enters the artifact.
- `GEMSTONE_CUDA_NVJITLINK_LIBRARY_FILE` names the library. The `sbt` launcher derives it from `lib/libnvJitLink.so.<major>` in the artifact's support closure.
- No library: `CUDA_ERROR_JIT_COMPILER_NOT_FOUND`. `nvJitLinkCreate` rejecting the architecture (`NVJITLINK_ERROR_UNSUPPORTED_ARCH`, which 13.3 returns for `sm_70` and below): `CUDA_ERROR_NO_BINARY_FOR_GPU`. PTX newer than the library (`Unsupported .version` in the error log): `CUDA_ERROR_UNSUPPORTED_PTX_VERSION`. Any other failure: `CUDA_ERROR_INVALID_PTX`. The library's error log goes to stderr.
- The 11.8 support closure (`sm_35` to `sm_70` routes) has no `libnvJitLink`, which CUDA 12 introduced, so those routes report `CUDA_ERROR_JIT_COMPILER_NOT_FOUND` for run-time PTX. The 13.x library cannot target them either.
- Open: Numba's NVVM 13.3 rejects `-arch=compute_50`, so libdevice cases that target `compute_50` fail before any driver call on both code modes.

## Non-goals

- Replacing or patching any package or vendor library.
- Performance numbers from these runs.
- JAX, TensorFlow, and other frameworks until these pass.

## Open decisions

- Where environments build. Decided: on the host at run time, keyed by the lock file. The Julia runs executed on Fedora 45, not in a container.
- Whether the first Julia target is CUDA.jl or AMDGPU.jl. Recommendation: CUDA.jl, since it goes through the same PTX path as Numba, then AMDGPU.jl and oneAPI.jl.
