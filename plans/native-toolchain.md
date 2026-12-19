# Native toolchain

Status: done. Steps 1 to 7 are complete. Step 6 moved the Clang CUDA, SYCL, HIP, and nvcc routes onto the sysroot; the CUDA 11.8 routes stay off it, and every route records its glibc and glibcxx floor in `artifact.toml`. `Verify.cmake`'s relocation test stays. Step 7 moved `conformance_clang_release` to 23.1.5; the CUDA emulator provides `cuMemGetAllocationGranularity`, so the OpenMP miniapps pass, and conformance lint accepts the deliberate inline assembly. Native `lint` is clean with clang-tidy 23.1.5, and host and container OpenCL tests run the toolchain image's pinned compiler. The four risks are settled, with the limits recorded under Risks. CI run 50418114513 on `6f9cb1451` (2026-12-19) built every complete-profile artifact target and printed Relocation verified (T669's report has the per-target table), and its `lint`, `test (Native, ubuntu-24.04)`, `ctest`, `sanitize`, and `smoke` jobs passed.

## Goal

Ship native runtime DSOs that need nothing beyond a glibc at or above a stated floor, and lint them with the newest LLVM. Local and CI results must agree whatever distribution the host runs. The conformance package uses the same sysroot where vendor libraries allow it.

## Current state

- A local build of `libcuda.so.1`, `libamdhip64.so.7`, and the other DSOs needs `libstdc++.so.6` and `libgcc_s.so.1`, and reaches `GLIBC_2.34`. `native/CMakeLists.txt` sets hidden visibility but no static runtime.
- CI's `build`, `test`, `ctest`, and `lint` jobs run on the `ubuntu-24.04` host with LLVM tools unpacked from the release tarball. Only conformance builds and per-backend conformance lint run in containers.
- `conformance_clang_release` (23.1.5) sets the conformance compiler and the artifact cache keys. `conformance_clang_tools_release` (23.1.5) sets the tools, including `clang-format` and `clang-tidy`.
- The Fedora 45 host has LLVM 23.1.5. Native `clang-tidy` reports nothing that CI does not, and the OpenCL tests run the pinned compiler extracted from the toolchain image instead of the host's.
- The conformance package is already relocatable: `Assemble.cmake` sets `$ORIGIN` run paths, and `Verify.cmake` runs a moved copy. It has no glibc floor.

## Design

The compiler version does not set the glibc floor. The sysroot does. The C++ runtime is what ties a DSO to a recent system, so the design separates three things.

### Pins

- **Sysroot image digest:** the glibc floor of what ships. It changes rarely and deliberately.
- **Tools LLVM:** native compile, static libc++, `clang-format`, `clang-tidy`, and `clangd`. It changes freely, to get newer diagnostics. This widens `conformance_clang_format_release` into `conformance_clang_tools_release`.
- **Conformance compilers:** `conformance_clang_release`, ROCm, and oneAPI, which are what the suite tests. They change separately, because a change rebuilds artifacts.

### Sysroot

- AlmaLinux 8, glibc 2.28, from the recipe in `~/polyregion/sysroot/Dockerfile` (`just build-sysroot`).
- The recipe is copied into gemstone, because CI has no `~/polyregion`, and its base image is pinned by digest. Polyregion pulls an unpinned `almalinux:8`.
- `gcc-toolset-15` replaces `gcc-toolset-12`, because C++23 sources need it and AlmaLinux 8 provides it. Native DSOs do not use it. Conformance programs do.
- The sysroot is a directory inside the toolchain image, not the image's own system. LLVM's release binaries need `GLIBC_2.34` and cannot run on it, so the image is based on a current distribution and compiles with `--sysroot`.

### Native DSOs

- Compile with tools LLVM and `--sysroot`.
- Link libc++, libc++abi, and libunwind statically, built as PIC with `LIBCXX_HERMETIC_STATIC_LIBRARY=ON`, plus `-nostdinc++`, `-nostdlib++`, `-static-libgcc`, `-Bsymbolic`, and `--exclude-libs,ALL`. `-nostdinc++` is required: without it the driver also searches the libc++ headers in the LLVM tarball. A version script exports only the API.
- A probe built this way needs only glibc libraries, reaches `GLIBC_2.16`, exports only its API symbol, and loaded and threw a C++ exception on plain AlmaLinux 8.
- Polyregion links `-static-libstdc++` instead, and records in `native/CMakeLists.txt` that a static libstdc++ next to AMD's libraries splits the locale registry and crashes AMD. libc++ has its own namespace and state, so it cannot share that registry. The OpenCL ICD can load a gemstone DSO next to a vendor one, so this applies here.

### Lint and editor

- `clang-tidy` and `clangd` read the compile database of the native build, so findings reflect the headers that ship.
- The toolchain file adds libc++ with `-isystem`, so libc++ is a system include, and `HeaderFilterRegex` admits only `native` and `conformance` headers. Findings therefore come from the repository's own headers.
- The repository mounts at the same absolute path in the image, so `compile_commands.json` also works from a host editor.

### Conformance package

- Programs link libstdc++ dynamically, because a process must hold one copy once vendor libraries are present. The toolset's `libstdc++_nonshared` is expected to keep the requirement at the sysroot's base `libstdc++.so.6`.
- Each route records its highest `GLIBC_` and `GLIBCXX_` versions in `artifact.toml`, computed from its ELF files. Objects the suite compiles must stay within the sysroot. Vendor libraries set the rest, and the record reports it.

## Steps

### 1. Triage

- Lint: run `clang-tidy` 23 on the native sources, dedupe across translation units, and count by check. Decide fix or disable for each check.
- OpenCL: find the cause of `sycl/vendor_sycl_sample_fcorr_1d_usm/fourier-correlation-1d-usm`, red on main with OpenCL error -11 while building MKL's DFT kernel, and fix it on its own. Confirm that the 32 local OpenCL `ctest` failures all share the LLVM 23 and DPC++ reader mismatch.
- This step changes no toolchain.

### 2. Toolchain image

- Add the sysroot recipe and a toolchain image holding tools LLVM, the sysroot, and hermetic libc++.
- Add the tools pin. CI's `clang-format` and `clang-tidy` move to it, and the same commit disables `bugprone-signed-bitwise` and `readability-trailing-comma` and applies the 185 fixes for the other checks from step 1.

### 3. Native build in the image

- Build the native DSOs in the image, locally and in CI, through the existing container mechanism.
- `lint`, `build`, `test`, and `ctest` use it.
- OpenCL native tests and host server tests take their compiler from the pinned conformance toolchain, which clears the local failures.

### 4. Memory, integer, and shift coverage

- Run native `ctest` in one ASan and UBSan build (`-fsanitize=address,shift,signed-integer-overflow,bounds -fno-sanitize-recover=all`), in the image, as a CI job, so a report fails the test. Leak detection starts off, because the runtimes keep process-lifetime state on purpose. `~/polyregion/native/toolchains/linux-clang-amd64-asan.cmake` is the existing pattern.
- The build links the shared runtime (`-shared-libsan`, `-frtlib-add-rpath`), because `-z defs` rejects shared libraries with the static runtime. CUDA tests prepend to `LD_LIBRARY_PATH` instead of replacing it, and the Level Zero co-loaded test puts the ASan runtime first in `LD_PRELOAD`. The package check accepts the sanitizer runtime, because a sanitised DSO is not shipped.
- `bugprone-signed-char-misuse` is enabled and its findings are fixed. `-Wshift-sign-overflow` is in the native flags. `clang-tidy` runs with `-w`, so compiler warnings come from the build.

### 5. Prove the floor

- Package check on every shipped DSO: each `DT_NEEDED` is a library the sysroot's glibc provides, and no symbol version is newer than that glibc. Both limits are read from the sysroot, not kept in a list. The `ctest` job runs these tests in the image.
- `native/test/almalinux8-smoke.sh` runs the native tests in a plain AlmaLinux 8 image, from the `smoke` job against a normal native build, so the floor is tested and not only inferred.

### 6. Conformance package

- `cuda/sm_89/clang` uses the sysroot. The `llvm-offload` stage builds `libomp` and the offload runtime against it, and the Clang CUDA toolchain and lint stages set `CONFORMANCE_SYSROOT`. The route records `glibc = "2.27"` and `glibcxx = "3.4.22"` in `artifact.toml`; every object the suite compiles stays within the sysroot.
- The `sycl` route uses the sysroot. The SYCL toolchain and lint stages copy `/opt/sysroot` and set `CONFORMANCE_SYSROOT`, so `icpx` compiles the suite's objects with `--sysroot` and `--gcc-toolchain` on the sysroot's `gcc-toolset-15`. CTS shard 0 records `glibc = "2.17"` and `glibcxx = "3.4.22"` in `artifact.toml`, down from `2.38` and `3.4.32`, and `emulate --prebuilt --workload xlong` passes 607 of 625 cases before and after. The vendor runtimes the artifact bundles are not part of the floor.
- The nvcc routes use the sysroot for CUDA 13.3 (`sm_75` and later). `toolchain-cuda-sysroot` gives nvcc the sysroot's `gcc-toolset-15` as host compiler through `CUDAHOSTCXX`; `cuda/sm_89` records `glibc = "2.27"` and `glibcxx = "3.4.22"` in `artifact.toml`, down from `2.38` and `3.4.32`, and `cuda/sm_75` records the same. The CUDA 11.8 routes (`sm_35`, `sm_50`, `sm_60`, `sm_70`) keep the image's GCC 11 as nvcc's host compiler and keep `cuda/sm_70`'s `glibc = "2.38"` and `glibcxx = "3.4.32"`: nvcc 11.8 supports host GCC only to 11. Forcing gcc-toolset-15 with `-allow-unsupported-compiler` fails in `c++config.h` with `error: user-defined literal operator not found`, while the sysroot's GCC 8.5 stops at `version: No such file or directory` and then magic_enum's `static assertion failed with "magic_enum unsupported compiler"`. On `cuda-sass/sm_89`, `emulate --prebuilt --workload xlong` passes 2563 of 2657 cases after the move, against 2559 before; the extra failures before were three timeouts under a loaded node and one numba IPC case that passed on rerun, and the two remaining Julia failures are the same before and after.
- `hip/gfx1030` and `hip/gfx906` use the sysroot. The HIP toolchain and lint stages copy `/opt/sysroot` and set `CONFORMANCE_SYSROOT`, `Assemble.cmake` passes `conformance_sysroot_flags` to `CMAKE_HIP_FLAGS`, and `-lpthread` covers the sysroot's separate libpthread. The four OpenMP miniapps and the vendor examples link with `--allow-shlib-undefined`, because ROCm's `libomp`, `libomptarget`, and library runtimes are Ubuntu builds newer than the sysroot; no other target gets the flag. The routes record `glibc = "2.27"` and `glibcxx = "3.4.22"` in `artifact.toml`, down from `2.38` and `3.4.32`. `emulate --prebuilt --workload xlong` passes 612 of 644 cases after and 611 before on the same host code; the three cases failing after fail before too. The vendor runtimes the artifact bundles are not part of the floor.
- The work-directory signature includes the sysroot flags, so a cached build configured without the sysroot is discarded.
- Move one compiler family at a time after plain Clang; `icpx`, `hipcc`, and `nvcc` use the sysroot, and the CUDA 11.8 routes stay off it.
- Each route records its floor in `artifact.toml`, and `Verify.cmake`'s relocation test stays.
- A route that cannot use the sysroot stays as it is, and the record shows its floor.

### 7. Compiler bump

- Move `conformance_clang_release` separately, once the above is in place. It changes the compiler under test and rebuilds the Clang-route artifacts.
- `conformance_clang_release` is 23.1.5, the same release as the tools pin. The release and source archives are verified against their SHA256, and the Clang-route artifacts and `llvm-offload` archive rebuild.
- The new offload runtime asks the CUDA emulator for `cuMemGetAllocationGranularity`; the native driver now returns it, and the OpenMP miniapps pass on all 34 Clang routes. The new codegen also exposed two legacy SASS emulator defects, now fixed: `BRK` ignored its condition code on sm_35, and the generic address proof rejected `IMNMX.XHI` on sm_50 and sm_60.
- clang-tidy 23's `portability-no-assembler` is off for the conformance unified sources, and the one `readability-redundant-lambda-parameter-list` finding is fixed.

## Checks

- Test first, seen failing, for behaviour changes.
- A full native `ctest` and `native/lint`, in the image, must pass at each step.
- `conformance/emulate --prebuilt --workload xlong` on the affected routes at step 6.
- Failures stay red.

## Risks

All four risks from the first draft are settled. Each is closed, and the limits that remain are stated under it.

### C++ across the DSOs

Only the C ABI crosses a `dlopen` boundary. There are six `dlopen` calls under `native/`. `native/cuda/src/runtime.cpp` opens nvJitLink and binds eight functions whose parameters are `void *`, `int`, `size_t`, and `const char *`, and it opens its own library with `RTLD_NOLOAD` to resolve exported C entry points by name. The other four are tests that open `libcuda.so.1` or the Level Zero driver and look up C entry points. `native/hsa/src/amdgpu_state.cpp` also calls `dlsym(RTLD_NEXT)` for libc file functions. No lookup passes a `std::` type, and `native/cmake/CheckExports.cmake` fails the build when a DSO exports any `_Z` symbol, so a C++ symbol cannot be bound across a boundary by accident.

Allocator ownership does not cross either. Buffers that cross the API are caller memory or vendor memory. A probe DSO built with the sanitiser flags imports `_Znam` and `_ZdlPvm` from the ASan runtime, and a `new[]` in that DSO freed with `delete` in the caller is reported as `alloc-dealloc-mismatch`.

Exceptions are the limit. A probe built with the shipped flags threw `std::runtime_error` from an `extern "C"` function in a hermetic DSO. A caller with its own hermetic libc++ reached only `catch (...)`, and its typed handlers for `std::runtime_error` and `std::exception` missed. A caller built with GCC 13 and libstdc++ aborted with `libc++abi: terminating due to uncaught exception of type std::runtime_error`. An exception that leaves an entry point is therefore a defect for every consumer, and the invariant is that none does.

Before T300 the code kept that invariant by hand, and no common dispatch layer enforced it. The ten API DSOs export 3362 functions. The generated stubs cover about 2100 of them and return the API's not-supported code without running C++. Roughly 1060 outside Vulkan are hand-written definitions with the exported name (`cuInit` in `native/cuda/src/runtime.cpp`, for example): 323 CUDA driver, 172 HIP, 168 HSA, 49 HSA KFD thunk, 75 Level Zero, 145 OpenCL, 62 NVML, 39 ROCm SMI, and 27 AMD SMI. Vulkan has 180 generated boundary wrappers in `gemstone_vulkan_boundaries.inc` that mapped `std::bad_alloc` to `VK_ERROR_OUT_OF_HOST_MEMORY` and rethrew anything else, 519 Vulkan functions are stubs, and 20 are hand-written. The RPC helpers in `native/cuda/src/runtime.cpp` are `noexcept` and catch everything, but an allocation failure inside an exported entry point terminates the process.

Closed for the ten DSOs by T300. Every exported function is now a generated boundary. The generated `<prefix>_impl_names.h` is force-included and redeclares each hand-written definition with `__asm__("gemstone_impl_<name>")`, so the hand-written sources keep their names and the `gemstone_impl_*` symbols stay local under the version scripts and `-Bsymbolic`. The generated `<prefix>_boundaries.cpp` defines the exported name as a `noexcept` function that calls the impl inside `try`, catches `std::bad_alloc` and `...`, and returns the API's out-of-memory or generic code from `gemstone::boundary::failure` in `native/include/gemstone/boundary.hpp`. Status results return the API's codes (`CUDA_ERROR_OUT_OF_MEMORY` and `CUDA_ERROR_UNKNOWN`, `hipErrorOutOfMemory` and `hipErrorUnknown`, `CL_OUT_OF_HOST_MEMORY` and `CL_OUT_OF_RESOURCES`, and the equivalents for HSA, the KFD thunk, Level Zero, NVML, ROCm SMI, AMD SMI, and Vulkan). Handle and pointer returns with a trailing status pointer set it and return null. Other pointer returns return null, and `const char *` returns return "internal error". The libc interposers in the HSA DSO set `errno` to `ENOMEM` or `EIO` and return -1. Level Zero dispatch tables and extension addresses are wrapped by generated guards. Vulkan now catches `...`. `CheckExports.cmake` compares `nm -D` against the generated `<prefix>_exports.txt` in both directions and fails the build when an exported function is missing from it or is not a boundary, alias, stub, libc interposer, or listed manual Vulkan function. The functions with no way to report failure call `std::terminate` explicitly: 6 in CUDA, 5 in HIP, 1 in OpenCL, 88 in HSA (signal and queue index operations and the two signal waits), and 1 in AMD SMI. They are the `Kind::Terminating` cases in the generated `*_fault_cases.hpp` files. Each DSO has a `boundary/<api>` test that forces `std::bad_alloc` and a non-`bad_alloc` exception through every generated boundary in a forked child and checks the documented code. A control library without the boundary is registered as `WILL_FAIL` (`boundary/<api>-control`), and all its cases abort with SIGABRT. Vulkan has an equivalent case, "an exception that escapes an implementation becomes a Vulkan result", which aborted against the old `bad_alloc`-only catch. What remains by convention is the 20 hand-written Vulkan functions listed as `manual` in `gemstone_vulkan_exports.txt` (the entries that can allocate catch `...` themselves, and the rest write a fixed answer into caller memory), and the functions the sources hand out by address. Those are the Level Zero extension addresses returned by `zeDriverGetExtensionFunctionAddress` and the three `cudartInterfaceTable` module loaders, which use `gemstone::boundary::guarded<&function>()` (generated in `gemstone_levelzero_guards.hpp` and `gemstone_cuda_guards.hpp`) by hand, with the CUDA ones named in `Boundary.handedOut` in `NativeAPIs.scala` so that a fault case covers each. `CheckExports.cmake` reads function symbols only, so an exported data symbol is outside it.

### libstdc++ behaviour

Closed for the native DSOs. Every native job builds in the toolchain image with Clang 23.1.5, the sysroot, and the hermetic libc++ (`/opt/libcxx`, and `/opt/libcxx-asan` in the `sanitize` job), so the sources build and the tests pass without libstdc++: 783 `ctest` cases pass in the `sanitize` job of run 50418114513, and `ctest` passed in runs 46243162857 and 46040782286. Nothing in `native/` or `conformance/` tests `__GLIBCXX__` or `_LIBCPP_*`.

Two things still build against libstdc++, both on purpose. The conformance host driver and its unit tests (`conformanceHost`) build with the host compiler, which is GCC 13.3.0 on `ubuntu-24.04`. The conformance programs link libstdc++ dynamically, as the design requires. Polyregion keeps `-static-libstdc++`. The GCC 13 floor in `native/CMakeLists.txt` is checked by `native/gccBuild` in the `build` job, which builds the DSOs with the runner's GCC 13 in about three minutes at four CPUs. It links with lld, because `gemstone_cuda` combines its named `cuda.map` with the generated anonymous version script, which GNU ld rejects.

### Cost of the image build

Closed. In run 47236340975 the `build` job took 53.8 minutes, of which generated sources took 8.1 and the compile step 33.8. The compile step covers the Scala compile, a cold toolchain image build, and the native CMake build. The slowest image steps were the pinned LLVM tools download (206 s), the oneAPI compiler stage pull (166 s), the sysroot install (107 s), and the libc++ runtimes build (78 s). The 376 native compile steps ran in 6.0 minutes, and the 131 steps of the conformance host build that follow took 1.5. Downstream jobs load the exported image in under a minute. `sanitize` took 26.6 minutes, `smoke` 0.8, and `ctest` 5.2 and 4.8 in the two earlier runs.

Fifty jobs failed in that run, but `build`, `lint`, `test (Native)`, `sanitize`, and `smoke` passed. `ctest` failed in set-up when the `setup-java` action download timed out. `conformance-build (cuda-1)` and `(cuda-11)` hit the 20 minute limit in `apt-install build-essential`, on a stalled Ubuntu mirror. The `Emulate` steps of 46 conformance shards failed. I read the log of `conformance (cuda-13)`: one case timed out after 4800 s and one `tools/profile` case exited 1, out of 2098. I did not read the others.

Rootless podman wrote `/output` only because `ToolchainContainer.identity` passes `--userns keep-id` with `--user`. Docker's `--user <uid>:<gid>` alone makes `cp` fail under podman: `cp: cannot stat '/output/.': Permission denied`, with no files copied. With `--userns keep-id` the same command copied all five files and exited 0.

### ASan with the hermetic libc++

Closed. The `sanitize` job builds every native target with `-fsanitize=address,shift,signed-integer-overflow,bounds` and links the shared ASan runtime and the ASan-instrumented static libc++ (`_LIBCPP_INSTRUMENTED_WITH_ASAN 1`, from `/opt/libcxx-asan`). Container-overflow checks stay on, because the job sets only `detect_leaks=0`.

False reports do not occur with this combination. A probe with the same flags exercised `std::vector<std::string>`, `std::deque`, `std::ostringstream`, `std::regex`, `std::filesystem`, and `std::format`, and ASan stayed silent. A `std::vector` read past its size was reported, so the vector annotations are active. They live in the headers, so they compile into every instrumented translation unit.

`std::string` was the last limit: its annotations are compiled into libc++, so with the plain library a read past the size of a heap string that stays inside its capacity was not reported (reads past the capacity still hit the heap redzone). The image builds a second libc++ with `LLVM_USE_SANITIZER=Address` into `/opt/libcxx-asan` (`conformance/Containerfile`), and `native/toolchains/linux-x86_64-libcxx-asan.cmake` points the sanitize target at it (354 `__asan` symbols): a probe that reads one byte past the size of a heap string is silent against the plain library and reports a container-overflow against the instrumented one. It costs about 20 s of image build time at 16 jobs, 30.6 MB of image size (2.6 MB compressed in the CI cache) and no measurable pull time. It landed in `85c0acab2`, and the sanitize job passes its 783 tests with it.

A false report is possible when a translation unit that mutates a container is not instrumented. A `std::vector` reserved in an instrumented unit and grown with `push_back` in an uninstrumented one gave a `container-overflow` on the next instrumented read, and the same code built entirely with ASan printed `sum=28`. The sanitiser build instruments every native unit, and no container crosses a DSO boundary, so this does not occur today. A prebuilt C++ object linked into that build would introduce it.

## Non-goals

- Architectures other than x86_64 for now; `platform-support.md` covers the port plan, and the polyregion recipe covers several.
- Raising the floor of vendor libraries.
- A static glibc.

## Decisions

- `clang-tidy` 23 reported 981 unique findings across nine checks. `bugprone-signed-bitwise` (417) and `readability-trailing-comma` (379) are disabled: the first flags shift amounts such as `size_t{8} << 20` and vendor API flags, and `clang-analyzer-core.BitwiseShift` already catches real shift errors. The other 185 are fixed.
- The pre-commit hook calls `clang-format` from the toolchain image, so a distribution update stops blocking commits.
- The floor check reports vendor routes and fails only for objects the suite compiles.
- `cuda/sm_89/clang` uses the sysroot. The `llvm-offload` stage builds `libomp` and the offload runtime with `--sysroot` and the sysroot's `gcc-toolset-15`, so `support-offload` needs `GLIBC_2.27` and `GLIBCXX_3.4.22`. The route records `glibc = "2.27"` and `glibcxx = "3.4.22"` in `artifact.toml`, and every object the suite compiles stays within the sysroot.
- `portability-no-assembler` is disabled for the conformance unified sources only, because their inline PTX and SASS are the behaviour under test; the native drivers keep the check.
- Native lint was rerun with the toolchain image's clang-tidy 23.1.5 over 96 translation units and reported no findings. No check or `NOLINT` suppression changed.
- The OpenCL compiler is extracted from the toolchain image into `target/native/opencl-toolchain`. CMake's test environment and the server test environment both point at it, so `ctest` and the server suites run one DPC++ release rather than host clang with the host's newer `llvm-spirv`.
- Vendor CUDA on the sysroot sets `CMAKE_SYSROOT` and points `CUDAToolkit_rt_LIBRARY` at the sysroot's `librt`, because `FindCUDAToolkit` otherwise looks for its static runtime dependency on the host. The install's runtime dependency scan uses the container's `objdump`, because the compiler's toolset objdump cannot run there and the scan only reads ELF headers.
