# Platform support

Status: steps 1 and 2 are done on Linux aarch64, and step 1 (the JVM side) also on macOS arm64. The JVM test matrix runs on both hosts without the x86_64 native toolchain image, `spirvVm` and the pure server suites included, and the native-dependent suites run on x86_64 and, against the aarch64 native build, on Linux aarch64. The aarch64 native toolchain image builds on orangepi6plus and the native shims build and run with it: 676 of 699 `native/test` cases pass and 23 are skipped, the two OpenCL link tests report the missing SPIR-V translator as a capability gap and the discovery tests report the amd64 vendor packages as one. On macOS arm64 the JVM side of step 5 also runs: `spirvVm` passes, the pure server suites pass, and the OpenCL and Vulkan shims build there with their server suites passing, while the native-dependent server tests for the other APIs are blocked by the missing macOS shims. The OpenCL conformance programs also build there without a container and the `short` OpenCL slice runs on the M2: 877 cases, 819 passed, 25 skipped and 33 failed, against 876 cases with no failure on x86_64, and every remaining failure is a case that passes when the kernels are translated by llvm-spirv instead of clang's SPIR-V backend, the only translator macOS has; the same 33 fail on x86_64 when the shim is forced to use that backend. The CI workflow now has an `ubuntu-24.04-arm` leg (JVM matrix plus the native build and `native/test`) and an arm64 macOS leg for the host JVM suites; the first real run waits for a push. Linux aarch64 is the first target; macOS arm64, Windows, and ppc64le follow. This plan is the port plan, not the port.

## Goal

Gemstone proper, meaning the emulator server, the ISA VMs, the native shims, and the CLI, should run on every major platform, as `~/polyregion` does. The conformance suite is a separate matter: it needs vendor GPU toolchains, so only parts of it will ever build on non-x86_64 hosts, and that is accepted. The JVM side and the native shims come first because everything else loads them.

## Current state

The emulator itself is host-independent. The ISA VMs are pure Scala, and no Scala source checks `os.arch` or `os.name`. What ties the repository to Linux and x86_64 is the build toolchain, the container images, the native test tools, codegen, and the server's launch code with its `.so` names and `LD_*` variables.

### Build and toolchain

- `build.sbt:879` and `build.sbt:905` pass `native/toolchains/linux-<arch>-libcxx.cmake` and its ASan variant to the native build, chosen by `os.arch`. That file sets `CMAKE_SYSTEM_PROCESSOR` to the host architecture (`native/toolchains/linux-x86_64-libcxx.cmake:2`) and `--target=<host triple>` (`:11`).
- The native toolchain image is the `native-toolchain-base` stage of `conformance/Containerfile`, extended by `native-toolchain-x86_64` (which adds the oneAPI OpenCL compiler) or `native-toolchain-aarch64`. It unpacks `LLVM-...-Linux-X64.tar.xz` (or `Linux-ARM64` on aarch64) (`conformance/Containerfile:196`) and keeps only the host target (`:209`), copies the host sysroot (`:211`), and builds hermetic libc++ with `-DCMAKE_C_COMPILER_TARGET=<host triple>` (`:225`).
- The sysroot stage installs AlmaLinux 8 for the `RHEL_TRIPLE` and `GNU_TRIPLE` build arguments, which default to x86_64 (`conformance/Containerfile:112-113`), and the GCC links under `/opt/sysroot/usr/lib/gcc` assume those triples (`:138-140`).
- The container CMake download is the `linux-x86_64` or `linux-aarch64` archive, chosen by `TARGET_ARCH` (`conformance/Containerfile:19-21`, `:69-76`).
- `native/cmake/Tools.cmake` downloads amd64 `.deb` packages for the discovery tests on x86_64 hosts, for example `rocminfo` (`:54`), `nvidia-smi` (`:63`), and `xpumanager` (`:75`), and searches `/usr/lib/x86_64-linux-gnu` (`:152`).
- CI runs every job on `ubuntu-24.04` (`.github/workflows/build.yml:39`), and the Bitwuzla download is `Bitwuzla-Linux-x86_64-static` (`.github/workflows/build.yml:476`).

### Codegen

- The SASS tables are recovered by running pinned NVIDIA `nvdisasm` binaries. `tools/codegen/src/main/scala/net/kurobako/gemstone/codegen/References.scala:72` names `targets/x86_64-linux`, `:80-81` and `:91-92` pin `amd64` nvdisasm packages, and `:108-109` build every CUDA artifact name as `amd64`. `ExtractSASS.scala:83` and `:208` record the platform as `ubuntu2204/x86_64`.
- `README.md:64-65` already states that `codegen` needs Linux x86_64 and gcc. The generated sources are checked in, so a build on another host does not need codegen; only regenerating them does.

### Native shims

- The C and C++ sources are portable C++23. There are no x86 intrinsics, inline assembly, or `__x86_64__` guards outside generated headers; the one `__asm__` is a symbol alias in `native/include/gemstone/unsupported.hpp:21`.
- The Linux-specific calls are `prctl` (`native/include/gemstone/command_queue.hpp:18`, `:38`, `:51`), `/proc/self/maps` and `/proc/self/statm` (`native/rpc/guest_window.cpp:58`, `:84`), `/proc/self/stat` (`native/rpc/process_identity.hpp:38`), `memfd_create` and `SYS_newfstatat` (`native/hsa/src/amdgpu_state.cpp:48`, `:75`), `SYS_memfd_create` (`native/levelzero/src/driver.cpp:2506`), and `/proc/self/task` (`native/test/gemstone/test_support.hpp:114`).
- `MAP_FIXED_NOREPLACE` (`native/rpc/guest_window.cpp:26`) does not exist on macOS, and the guest-window reservation reads `/proc`.
- The server names its shims with Linux suffixes (`server/src/main/scala/net/kurobako/gemstone/server/API.scala:14-19`) and launches children with `LD_PRELOAD` and `LD_LIBRARY_PATH` (`server/src/main/scala/net/kurobako/gemstone/server/Launch.scala:164-184`).
- The Scala Native side already guards Linux against the rest (`server/src/main/resources/scala-native/gemstone_unix.c:55`, `:96`).

### Host-dependent JVM code

- `core/src/main/scala/net/kurobako/gemstone/rpc/HostMemoryMirror.scala` now takes a page size, the host's by default (`PlatformPageSize`: `/proc/self/auxv` on Linux, 16 KiB on Apple Silicon, 4 KiB elsewhere), and derives every page number, offset and mask from it. Previously it fixed the host page size at 4096 bytes, which breaks on aarch64 kernels with 16 KiB or 64 KiB pages.
- `build.sbt:548` and `:695` take `GEMSTONE_NATIVE_DIR` (and, for the server, the `GEMSTONE_OPENCL_*` compiler paths) from the environment when set, and force `native / nativeArtifact` only when it is not. Previously every `spirvVm` and server test needed the x86_64 toolchain image even for suites that never load a shim; the only suite under `isa/spirv-vm/src/test` that reads the native directory is `GraphicsCodecOracleSuite` (`isa/spirv-vm/src/test/scalajvmnative/net/kurobako/gemstone/isa/spirv/graphics/GraphicsCodecOracleSuite.scala`), which now assumes-skip when its oracle binary is absent.
- Bitwuzla is an external binary (`GEMSTONE_BITWUZLA_EXE`). Its suites assume-skip when it is absent, so on a host without an aarch64 build they skip rather than fail.

### Conformance

- `conformance/Containerfile` is x86_64 throughout: the CMake archive (`:65`), the LLVM tools (`:81`, `:97`), the sysroot (`:105-106`), `LLVM_TARGETS_TO_BUILD="X86;NVPTX"` (`:156`), the oneAPI compiler copied from the Intel image (`:224-238`), the ROCm `arch=amd64` repository (`:323`), the `x86_64-linux-gnu` library paths (`:376-379`, `:644`, `:653`), the CUDA `targets/x86_64-linux` paths (`:516-521`, `:576-578`), and the NVHPC `Linux_x86_64` root (`:742-748`).
- The CUDA and NVHPC base images are pinned by digest (`conformance/artifacts/Toolchains.cmake:23-26`, `:78-81`); the oneAPI toolkit image is x86_64-only.
- The interpreter environments download x86_64 Python and Julia (`conformance/interpreters/Environment.cmake:4`, `:9`), and the ImGui miniapp looks for `lvp_icd.x86_64.json` (`conformance/miniapps/imgui.cmake:7`).
- Container image tags hash the stage definition, build arguments, and context (`conformance/cmake/ContainerBuild.cmake:113-124`), with no target architecture in the tag. An aarch64 build would reuse an x86_64 image of the same tag.
- The conformance host driver forks and executes POSIX children (`conformance/src/process.cpp:257`, `:274`, `:463`, `:484`) and reads `/proc` (`:193`, `:200`); `:33-34` uses `prctl`.
- Vendor stack availability: on aarch64 Linux, CUDA exists for arm64 SBSA, while ROCm and oneAPI do not ship aarch64. The pinned conformance images and toolchains in this repository are all x86_64 today.

### Measured on aarch64 hosts

Node tools:

- `orangepi6plus`: Linux aarch64, Fedora 45 (kernel 7.3.6, 4 KiB pages), 12 CPUs, 31 GiB RAM, 168 GiB free on `/srv/node`. It has JDK 25 (Red Hat build), gcc 16.2.1, podman 6.2.1, git, curl, and rsync; cmake, ninja, clang, and sbt are missing, so the lane downloaded sbt 2.0.11 into its directory.
- `m2`: macOS 26.5 on an M2 Max, 12 CPUs, 32 GiB, 16 KiB host pages. It has Apple clang 21, git, curl, rsync, sbt in `/opt/homebrew/bin`, and JDK 25 in `~/gs-jdk-25`; the system `java` is a stub with no runtime.

JVM suites, `testFull` per project on the host's JVM (the node's JDK 25 on the Orange Pi, Temurin JDK 25 on the Mac):

- `core/test`: 1432 total, 0 failed, 1430 passed, 2 skipped on both hosts.
- `spirvVm/test` on the M2: 1987 total, 0 failed, 1986 passed, 1 skipped. The skipped one is `GraphicsCodecOracleSuite`, which has no native oracle binary on these hosts. It starts without the toolchain image because the build takes `GEMSTONE_NATIVE_DIR` from the environment when it is set.
- `ptxVm/test`, `ptxAsm/test`, `sassAsm/test`, `nvidia/test`, `sassVm/test`, `amdgpuVm/test`, `spirvAsm/test`, `amdgpuAsm/test`, `explorer/test`, `benchmarks/test`, `conformanceTool/test`, `samples/test`, and `codestyle/test` all pass with no failures on both hosts. `ptxVm/test` is 6900 passed and 4 ignored; `sassVm` 7156 total, 7152 passed, 4 skipped, 330 ignored; `amdgpuVm` 3548 total, 3544 passed, 4 skipped, 24 ignored; `spirvAsm` 150 total, 146 passed, 4 skipped; `sassAsm` 126; `amdgpuAsm` 134; `ptxAsm` 77; `nvidia` 351; `explorer` 131; `benchmarks` 51; `conformanceTool` 43 total, 42 passed, 1 skipped; `samples` 4; `codestyle` 6.
- A batch `ptxVm/test` run once reported 1394 passed but silently omitted `HardwareTableSuite`, which passes 5501 of 5501 when run alone. sbt 2's `test` is incremental and does not name the suites it skips: after `ptxVm/testFull` ran all 70 suites, an immediate `ptxVm/test` printed `No tests to run for ptxVm / Test / testQuick`, on the Orange Pi and on the M2. `testFull` is therefore the only form whose total covers every suite, and the matrix and CI use it (`.github/workflows/build.yml:482`).
- `server/test` on the M2: 380 total, 199 failed, 181 passed; every failure is a native-dependent suite (its shims do not exist on macOS) and the pure suites pass. The same native-dependent suites fail on the Orange Pi without the shims. The M2 run at main had 224 failed, 116 passed and 40 skipped because of two test defects the M2 exposed, both fixed: `Journal.scala` against the test helper `journal.scala` collided on its case-insensitive file system (`NoClassDefFoundError: Journal$ (wrong name: journal$)`), and `HostMemoryExecutionSuite` assumed 4 KiB pages on a 16 KiB host. One `ConnectionSuite` test failed in the first Orange Pi run and passed on rerun, so it is timing-flaky, not an aarch64 defect.
- `codegen/test`: `GenerateTargetMemorySuite` fails on every host (it expects no `gfx1036` row although `Architecture.gfx1036` has memory); on the Orange Pi `GenerateOfficialAPIManifestSuite` also fails because the node has no clang.
- `semanticsCheck/test`: 288 total, 192 passed, 96 skipped on the M2; on the Orange Pi two tests time out at 80 s (`SASSWindowsSuite`, `MemoryProofSuite`), which is the slow host rather than a wrong result.
- `testSupport/test`: `TestingSuite` fails on the M2 only, because the child's `/private/var/...` working directory does not equal the given `/var/...`.

Native on the Orange Pi, with the node's gcc 16.2.1 and a user-level CMake 3.31.10 and Ninja 1.13.2:

- With `BUILD_TESTING=ON`, configure fails in `native/cmake/Tools.cmake:40` (`cannot extract rocminfo`): `:38` runs `dpkg-deb`, which Fedora does not have, and the pinned packages are amd64 anyway.
- With `BUILD_TESTING=OFF`, configure succeeds and the DSO build reaches 50 of 113 compile steps before failing on the CUDA shim. GCC 16's libstdc++ triggers `-Wtemplate-body` in `/usr/include/c++/16/format` and `-Werror=maybe-uninitialized` at `native/cuda/src/runtime.cpp:1739` (`toolsSubscriber`), so `cc1plus` stops on `-Werror`. The shipped image uses Clang 23 with hermetic libc++, which does not produce these warnings, so the failure is a host-compiler difference rather than an intrinsics problem.

## Design

The host architecture should be a parameter of the toolchain, not a fork of the build. Three layers stay separate.

### Sysroot and toolchain image

- Parameterise the sysroot stage by triple, as `~/polyregion/sysroot/Dockerfile` does with `RHEL_TRIPLE` and `GNU_TRIPLE` (`~/polyregion/sysroot/build.sh:8-12` maps x86_64, aarch64, ppc64le, riscv64, and arm to their triples), and by the architecture's AlmaLinux repository. The glibc floor is a property of the sysroot, so each architecture gets its own sysroot tree in the image.
- Unpack the LLVM release for the host architecture. LLVM publishes `Linux-X64` and `Linux-ARM64` (and other) archives; the tools pin chooses the archive per architecture, and the hermetic libc++ build targets the same triple.
- Rename the native toolchain files to `linux-<arch>-libcxx.cmake`, set `CMAKE_SYSTEM_PROCESSOR` and `--target` from the arch, and choose the file in `build.sbt` from `sys.props("os.arch")`. Polyregion already keeps one toolchain file per target (`~/polyregion/native/toolchains/linux-clang-aarch64.cmake`, `-ppc64le`, `-riscv64`, `darwin-clang-arm64.cmake`, `windows-msvc-arm64.cmake`).
- Add the target architecture to the container image tag, so a mixed-architecture cache cannot reuse the wrong image.

### Native build

- The sources need no intrinsics port. Linux aarch64 should build as it does on x86_64 once the toolchain is multi-arch.
- `native/cmake/Tools.cmake` should select the vendor tool package by architecture, or omit the discovery tools where no package exists. The tests that exercise them should report the omission, not fail.
- macOS needs a Darwin port of the Linux-specific code: `/proc` readers, `prctl`, `memfd_create`, `SYS_newfstatat`, `MAP_FIXED_NOREPLACE`, and the `.so` naming and `LD_*` launch variables. This is the largest native item.
- Windows needs a DLL build and a process and socket layer. The conformance driver's `fork`/`exec` process layer (`conformance/src/process.cpp`) needs a Windows implementation.

### JVM and tests

- `spirvVm` and the server tests take `GEMSTONE_NATIVE_DIR` from the environment when it is set, and only force `native / nativeArtifact` when it is not (`build.sbt:548`, `:695`). That lets pure suites run on a host without the toolchain image while keeping the native-dependent suites honest.
- `HostMemoryMirror` uses the host page size (`PlatformPageSize`: `/proc/self/auxv` on Linux, 16 KiB on Apple Silicon, 4 KiB elsewhere), not a constant 4096.
- Bitwuzla should be built for aarch64 (it builds from source) or the suites keep skipping.

### Conformance

- Each architecture's conformance matrix follows the vendor stacks that exist there. The emulator can run prebuilt artifacts on any host because the artifacts' GPU code is host-independent, but the host executable in each artifact is not, so only routes whose artifacts were built for that host can run.
- Linux aarch64: CUDA arm64 SBSA is the one full vendor route; OpenCL and Vulkan may follow if arm64 ICDs and toolchains exist. ROCm, oneAPI SYCL, Level Zero, and NVHPC OpenACC have no aarch64 toolchains, so their routes stay x86_64-only.
- macOS arm64: OpenCL (deprecated by Apple) and Vulkan through MoltenVK are the only possible routes; there is no CUDA, ROCm, SYCL, Level Zero, or OpenACC.
- Windows x86_64: CUDA, HIP, SYCL, OpenCL, Vulkan, and Level Zero all exist, so the route matrix could match Linux once the driver and native shims build; OpenACC through NVHPC does not exist on Windows.
- ppc64le: CUDA on Power is the only GPU stack likely to exist (the ac922 has four V100s), so only the CUDA routes, and only if the pinned CUDA release still ships ppc64le.

### CI

- Add an `ubuntu-24.04-arm` runner for the JVM matrix and the native build, mirroring polyregion's matrix (`~/polyregion/.github/workflows/linux-build.yaml`). Polyregion builds each architecture on its own runner (arm64 and x86_64 Linux, arm64 and x86_64 macOS, amd64 and arm64 Windows) instead of cross-compiling for the native legs, and keeps the cross builds (`cross-build.yaml`) for the architectures it has no runner for.
- Keep the conformance matrix on x86_64 for the full profile, and give aarch64 a reduced profile with the routes that exist there.
- macOS and Windows runners cover their JVM matrices first; native jobs follow when the ports land.
- The CI workflow (`.github/workflows/build.yml`) has a `test` job that is a matrix over the runner. The `ubuntu-24.04-arm` leg builds the aarch64 native toolchain image and the shims, runs `native/test`, then runs `testsJVM/testFull` with `GEMSTONE_NATIVE_DIR` on that build, so the server and spirvVm suites run against the shims. The memory fixtures come from the x86_64 `build` job as the `memory-fixtures` artifact, because the conformance images that build them are x86_64 only. The LLVM tools and Bitwuzla steps select the host architecture's archive (Bitwuzla 0.9.1 publishes Linux arm64 and macOS arm64 builds, pinned by hash beside the x86_64 one in `conformance/artifacts/Toolchains.cmake`). A `macos-26` leg runs `testsHost/testFull`, the new platform partition of the JVM suites that need no native toolchain; `testSupport` and `amdgpuVm` are in it and pass on the M2.
- Checked locally: the workflow parses and actionlint finds only one pre-existing expression error; the aarch64 native build and `native/test` ran on orangepi6plus, the JVM matrix on aarch64 ran there too, and the macOS partition ran on the M2. The new legs have not run on GitHub; the first run waits for a push, and the details and logs are in the lane's report.

## Steps

### 1. Linux aarch64 JVM (small, about 1 to 3 days)

- Done. `spirvVm` and the server tests take `GEMSTONE_NATIVE_DIR` from the environment when it is set, so the pure suites run without the toolchain image, and `HostMemoryMirror` uses the host page size.
- Measured: `spirvVm/test` 1978 total, 0 failed, 1977 passed, 1 skipped on both the Orange Pi and the M2; `core/test` 1432 total, 0 failed, 1430 passed, 2 skipped on both. The full per-project totals are above.
- The x86_64 path is unchanged when the variable is not set: in gs-ci on z16, `show spirvVm/Test/envVars` printed the built native directory, `spirvVm/testFull` passed 1978 (its native oracle suite included), `server/testFull` passed 372, and `core/testFull` passed 1432 (2 Bitwuzla tests skipped: gs-ci has no bitwuzla binary). `scalafmtCheckAll`, `scalafmtSbtCheck` and `scalafixAll --check` passed.
- Remains: the `ubuntu-24.04-arm` CI legs have not run on GitHub yet; the first run waits for a push. The native-dependent server suites now run on aarch64 with the native build of step 3: `server/testFull` 380 total and `spirvVm/testFull` 1987 total, 0 failed on orangepi6plus, the same totals as x86_64 on the same commit.

### 2. Linux aarch64 native toolchain (medium, about 1 to 2 weeks)

- Done: the `conformance/Containerfile` stages take the sysroot triple (`RHEL_TRIPLE`, `GNU_TRIPLE`), the LLVM release archive (`LLVM_ARCHIVE`, `LLVM_TARGET_TRIPLE`), the libc++ compiler target, and the CMake archive (`TARGET_ARCH`) as build arguments, and `Toolchains.cmake` maps the host architecture to each of them, so the architecture keys the image tag. The oneAPI OpenCL compiler is x86_64 only, so only the x86_64 stage (`native-toolchain-x86_64`) copies it on top of `native-toolchain-base`; aarch64 uses `native-toolchain-aarch64`. `native/toolchains/linux-aarch64-libcxx{,-asan}.cmake` exist and `build.sbt` picks the toolchain file by `os.arch`.
- Measured on orangepi6plus: the aarch64 image builds in 1141 s and is 2.25 GB (2249722690 bytes).
- x86_64 is unchanged: the image still builds, `native/test` passes all 696 cases, and `native/codestyleLint` is clean.
- Done: the memory fixtures `native/test` needs are built by the conformance images, which stay x86_64 only, so an aarch64 host reuses an x86_64 build through `GEMSTONE_PREBUILT_MEMORY_FIXTURES` instead of running the container recipe.
- Remaining: the conformance stages are still x86_64 only, which step 4 covers.

### 3. Linux aarch64 native build and tests (medium, about 1 week)

- Done: `native/` configures, builds, and runs `native/test` with the shipped aarch64 toolchain (Clang 23, hermetic libc++, AlmaLinux 8 sysroot) on orangepi6plus. The pinned vendor discovery tools are amd64 packages, so `native/cmake/Tools.cmake` fetches them only on x86_64 and the tests report the omission as a capability gap on other architectures.
- Measured after the address layout fix and the OpenCL capability guard: 699 cases, 676 passed, 23 skipped, 0 failed. The two OpenCL link tests, `opencl/OpenCL libraries stay unloaded until linked into an executable` and `opencl/OpenCL links a multi-device program created from binaries`, now report the missing SPIR-V translator as a capability gap like the other skipped cases: linking SPIR-V needs `llvm-spirv` and `llvm-link` for reverse translation, and those ship with the x86_64 oneAPI compiler only.
- Done: the guest address layout fits a 48-bit aarch64 host and a 47-bit macOS arm64 process. `GenerateAddressLayout` derives every architecture from one definition with one shared range size of 64 TiB: x86-64 keeps its reserved range `[2^47, 2^47 + 64 TiB)` above 4-level user space, aarch64 on Linux reserves `[33 TiB, 97 TiB)`, above AddressSanitizer's aarch64 shadow (which ends at 32 TiB + 64 GiB) and below the kernel's default PIE floor at 2/3 of 2^48 minus 1 TiB (measured PIE base about 170 TiB, loader and stack near 2^48), and arm64 macOS reserves `[32 TiB, 96 TiB)`, inside the 47 bits a macOS process has. The Scala side selects at run time (`os.arch` and `os.name`, or `uname` on Scala Native) and the native header with `#if __APPLE__ && __arm64__`, so the session and the shims agree. The hello carries the client's reserved base and the server refuses a different one, and a journal records the base it was made with, so a client, a server or a replay of another architecture cannot silently disagree. Halving the range halves the window counts: 16384 allocation windows and 8192 program windows; `registerAllocation` recycles released ids once the fresh ones run out (`importAllocation` does not), and the largest measured workload uses 128 allocations. A process using the legacy mmap layout (unlimited stack) maps libraries from 64 TiB and cannot fit the range anywhere; it reports the reservation error instead. The kernel's maximum randomization (33 bits, 32 TiB) puts the PIE floor at about 138.7 TiB, above the 64 TiB range, so that setting is supported now. The margin above the ASan shadow is established for 48-bit kernels only.
- Done: one server process serves clients of different guest address layouts instead of refusing a client whose hello base differs. A session takes the layout its client names in the hello (any base `GenerateAddressLayout` knows; an unknown one keeps the refusal), and every reserved window of the session follows it: the synthetic allocation window and the allocation and program window counts, the program code windows behind function pointers, and the AMDGPU kernarg, dispatch, queue and private segment windows. The windows outside the reserved range (NVIDIA shared and parameter, SASS constant bank, SPIR-V apertures, graphics scratch, the AMDGPU flat local and private apertures, the texture table) are identical in every layout and stay global. No reserved-range value enters compiled code or a shared cache: the content-keyed image caches stay layout-free, and the code window base is applied per program after the cache. The journal (format 6) records each connection's negotiated base as its first event, and replay presents it, so an archive recorded under one layout replays on a host of another; the header holds no base.
- Measured with that build: `server/testFull` 380 total and `spirvVm/testFull` 1987 total, 0 failed on orangepi6plus, the same totals as x86_64 on the same commit. The native-dependent server suites all pass against the aarch64 shims, and the memory coherence, memory publication and concurrent atomic suites passed 183 tests in each of 20 repetitions with no differing run.
- Remaining: an aarch64 OpenCL compiler for the `opencl-compiler` tests, which currently fall back to the image's Clang 23 SPIR-V backend.

### 4. Linux aarch64 conformance (large, about 4 to 8 weeks)

- Done: the conformance stages take the host platform as build arguments. `Toolchains.cmake` maps the host architecture to the Ubuntu base, the sysroot triples, the LLVM archive and host target, and the CUDA target directory (`sbsa-linux` on aarch64); x86_64 passes nothing extra, so its image keys stay as they were except where the stage text itself changed (a changed key rebuilds that image for the whole cluster). One definition per route produces the stage, the build arguments and the support key for either host, and the exported llvm-offload archive is keyed by host architecture. A route exists only when its vendor publishes for the host architecture: CUDA and Vulkan on aarch64, everything else x86_64 only. `complete` narrows to the host's routes and names each absent one with its reason; naming an absent backend is a configure error. The interpreter pins carry the aarch64 wheel hashes beside the x86_64 ones, and `miniapps/imgui.cmake` finds the lavapipe ICD by the host processor name.
- Done: OpenCL has a compiler set per host. `conformance_vendor_platforms_opencl` is `x86_64 aarch64` while SYCL and Level Zero keep oneAPI's x86_64-only set, so the route exists on both hosts and the others still name their reason. One route definition picks the stage by host: `toolchain-opencl` is unchanged on x86_64 (oneAPI's clang, llvm-spirv and llvm-link, same stage text and image keys), and `toolchain-opencl-aarch64` carries the pinned Clang 23, llvm-link from the same release, and SPIRV-LLVM-Translator 23.1.4 built from its pinned source against that LLVM's CMake package and libraries, with SPIRV-Headers at the revision its tag pins and both archives pinned by SHA-256 in `Toolchains.cmake` (no distro package, no download at configure time). `conformance_opencl_commands` names the compiler and the translator by host, and the artifact's support closure carries the set the host has, so the runtime finds clang, llvm-spirv and llvm-link under `opencl-toolchain`.
- Measured on orangepi6plus: the CUDA 13.3 SBSA image builds in 31 minutes and is 6.77 GB; the CUDA 13.3 vendor artifact for sm_80 builds in 78 minutes and is 3.3 GB.
- Measured with the emulator: the conformance host driver builds on aarch64, and the bounded CUDA slice runs on both hosts with identical results: 722 cases, 670 passed, 52 skipped, 0 failed on orangepi6plus (aarch64) and on xps9710 (x86_64), with no case present on one host only and no status difference. The slice is the `short` workload without the interpreter-hosted programs (the Julia CUDA environment needs `libcuda.so.1` when it is prepared), so it is the native CUDA cases of the short workload: unified sass and ptx, miniapps, and CUDA samples.
- Measured with the emulator: the Vulkan route builds on orangepi6plus (the toolchain-vulkan image and a 673 MB artifact) and runs there. The short workload's Vulkan slice is 190 cases (the 185 Vulkan CTS cases and the 5 Vulkan miniapp cases) and has the same result on both hosts: 190 passed, 0 skipped, 0 failed on orangepi6plus and on x86_64, with no case present on one host only and no status difference. The `vulkan-info` workload is identical too: 8203 cases, 5769 passed, 2433 skipped and 1 failed on both hosts, no case present on one host only and no status difference. Its one failure, `dEQP-VK.api.driver_properties.driver_id_match`, is now an expected failure in that workload: the CTS accepts only driver ids registered with Khronos and Gemstone has none, so the case cannot pass truthfully on any host.
- Measured with the emulator: the OpenCL route builds on orangepi6plus (the toolchain image and a 551 MB artifact) and the short workload's OpenCL slice is 876 cases, with the same case names on both hosts: 868 passed, 3 skipped and 5 failed on orangepi6plus against 873 passed, 3 skipped and 0 failed on x86_64. Three failures are device-enqueue cases and come from the compiler version, not the host: `unified/edge-cases/runtime/opencl/device-enqueue/local-arguments/n32-l16`, `device_execution/enqueue_block` and `device_execution/enqueue_flags` fail the same way on x86_64 when that host runs LLVM 23's clang and llvm-spirv 23 instead of oneAPI's LLVM 22 (the same 98 focused cases, no status difference against aarch64). The other two, `image_streams/1Darray` and `image_streams/2D`, reach the 2400 s timeout on orangepi6plus, where x86_64 finishes them in 358.6 s and 404.1 s; they stay red as a host-speed limit.
- Remaining: the three device-enqueue cases that LLVM 23's compiler set fails, and the two image_streams cases that exceed the timeout on the aarch64 host.
- Blocked by: ROCm, oneAPI, Level Zero, and the pinned NVHPC not shipping aarch64.

### 5. macOS arm64 (medium to large)

- JVM done: `spirvVm/testFull` passes on the M2 (1987 total, 0 failed, 1986 passed, 1 skipped for the missing native oracle binary) and `server/testFull` runs 380 with 199 failed and 181 passed, every failure a native-dependent suite whose shims do not exist on macOS. The pure server suites pass, `scalafixAll --check` is clean on the M2, `scalafmtCheckAll` is clean on x86_64, and the x86_64 server gate is 380 of 380. The M2 exposed two host-dependent test defects, both fixed: the `journal` test helper collided with `Journal` on the case-insensitive file system, and `HostMemoryExecutionSuite` assumed 4 KiB pages.
- Add a macOS CI job.
- Native shims need the Darwin port described above; conformance is limited to OpenCL and MoltenVK.
- Effort: JVM days, native about 2 to 4 weeks, conformance weeks.
- Blocked by: the Linux-specific native code and the `.so`/`LD_*` server launch model.
- Address layout: `DarwinArm64` reserves `[32 TiB, 96 TiB)` in a 47-bit process. Measured on the M2 and M4 (macOS 26.5, arm64): `machdep.virtual_address_size` reports 47 bits, so the user limit is 128 TiB and 128 TiB cannot be reserved anywhere because that is the whole address space; the highest mappable page sits at 128 TiB - 32 MiB. A 64 TiB reservation at every base from 8 GiB to 56 TiB succeeds in a plain executable, in a Homebrew Python, and in a Python process with the OpenCL framework loaded, 20 starts each, with at least 1 TiB clear of any mapping on both sides; base 64 TiB collides with the top 32 MiB macOS keeps. The range is one shared 64 TiB size for every architecture, and the Scala side tells Darwin arm64 from Linux arm64 by `os.name` (the native header by `__APPLE__`).
- Done: `native/rpc` builds on the M2 and its tests pass through a platform layer (`native/include/gemstone/platform.hpp` with a Linux and a Darwin implementation); the JVM suites measured on the M2 (JDK 25) match the Linux land log for the unchanged projects: core 1441, nvidia 351, sassAsm 126, ptxAsm 77, amdgpuAsm 134, samples 4, codegen 221, conformanceTool 43, explorer 132, semanticsCheck 288, testSupport 5, codestyle 6 and benchmarks 57. Two macOS-specific JVM failures were fixed on the way: the temporary-directory helper resolves its path (macOS `/var` is a symlink) and the publicapi plugin's `javaOptions` is uncached so the sbt action cache cannot replay another worktree's jar path. `toolchainCheck` has not run there because it needs the Scala Native toolchain.
- Done (OpenCL): the OpenCL shim builds on the M2 as `libOpenCL_gemstone.1.dylib`, `native/build` and `native/test` run there from `build.sbt` on the host cmake and ninja without a container (212 tests, 0 failed; the skips are the tests' own missing-capability skips for the absent SPIR-V translator), and the OpenCL server suites pass on the M2 (36 coherence, 2 publication and 2 concurrent-atomic tests). `HostPlatform` is the one place that names each runtime provider and its loader variables: Linux keeps `LD_PRELOAD`/`LD_LIBRARY_PATH`, macOS uses the `DYLD_*` names. Measured on the M2, only `DYLD_FRAMEWORK_PATH` with an `OpenCL.framework` bundle interposes on a program linked against Apple's framework; inserting the library, with or without a flat namespace, leaves Apple's implementation answering. A program linked against the Khronos ICD loader works through `OCL_ICD_FILENAMES` or `OCL_ICD_VENDORS`, and clinfo, an unmodified framework-linked program, enumerates the Gemstone platform through the launch command. Limits: SIP strips `DYLD_*` from protected binaries, so the framework route needs an unprotected program, and pyopencl is not installed on the M2 (nothing may be installed there), so that program kind is unmeasured.
- Done (OpenCL conformance): the OpenCL conformance programs (the CTS, the BabelStream and miniBUDE OpenCL miniapps, and the unified suite) build on the M2 without a container against the Gemstone shim (`-DOpenCL_LIBRARY=<shim path>` at configure) and the Khronos headers, and the `short` OpenCL slice runs through the emulator there: 877 cases, 819 passed, 25 skipped and 33 failed, none over its time limit. The same slice on x86_64 has 876 cases: 873 passed, 3 skipped and none failed. Of the 55 case-status differences, 52 pass when the shim translates kernels with llvm-spirv instead of clang's SPIR-V backend (macOS has no llvm-spirv): all 33 failures do, and 19 of the 22 extra skips, which are device-side enqueue; the other 3 device-enqueue cases fail with a translator. `queue_priority` is listed only on macOS, where the Apple headers declare its extension, and passes. The CTS's fixed 4 KiB page size on Apple, wrong on Apple Silicon's 16 KiB pages, put its guard pages over valid buffers and caused the vload/vstore and image-streams SIGBUS crashes; the adapter now takes it from `getpagesize()`. The 33 failures are not arm64 ones: forcing clang's backend on x86_64 reproduces all 33, `spirv-val` rejects 5 of their modules, and most call imported OpenCL builtin declarations that clang's backend leaves unlowered; the others are backend mistranslations (a byte-offset in-bounds access chain over a `uint[4]`, a program-scope `uchar2[2]` flattened to `uchar[2]`, and `WorkDim` emitted as an imported constant rather than an input). The device-enqueue cases that fail with LLVM 23 translate `OpConvertPtrToU` of a non-pointer, which `spirv-val` rejects. Recommended on macOS: an `llvm-spirv` for the shim, which takes it from `GEMSTONE_OPENCL_LLVM_SPIRV_EXE`, else `llvm-spirv` on `PATH`, else the usual LLVM directories; a locally built SPIRV-LLVM-Translator 23.1.4 against Homebrew LLVM 23 makes 52 of the 55 differences go away and runs the device-side enqueue cases.
- Done (Vulkan): the Vulkan shim builds on the M4 (Mac mini M4, macOS 26.4.1, Apple clang 21) as `libvulkan.1.dylib`, and `native/build` and `native/test` run there from `build.sbt` on the host cmake and ninja without a container: 283 cases, 0 failed, 9 skipped (the OpenCL capability skips for the missing SPIR-V translator and device-side enqueue). The Vulkan server suites pass on the M4 (`VulkanGraphicsSuite`, `LaunchSuite` and `GraphicsSubmissionSuite`: 25 tests, 0 failed), and `HostPlatform` names Vulkan among the Darwin providers. The Vulkan shim is the loader itself, not an ICD: it exports the vk* loader interface and no vk_icd* entry points, so it needs no loader manifest and no MoltenVK (MoltenVK is a Vulkan implementation over Metal, useful here only as the macOS reference). Measured on the M4: a small compute program (a storage-buffer dispatch) run against a served server returns its results and the server journal records `PrepareShader`, `Launch`, `SubmitGraphics` and `QueryCompletion`; a program linked against the Homebrew Khronos loader 1.4.350.1 reaches the shim when `DYLD_LIBRARY_PATH` holds the shim directory, while `VK_DRIVER_FILES` with an ICD manifest naming the shim makes the loader accept it as an interface version 0 ICD and then crash, so a driver manifest is not a working route. Limits: SIP strips `DYLD_*` from protected binaries, as for OpenCL.
- Remaining: the other shims (CUDA, HIP, HSA, Level Zero, NVML and the SMI libraries), pyopencl, and the kernel translation path on macOS, where the only OpenCL C translator is clang's SPIR-V backend and its output is rejected by the emulator for the cases above.

### 6. Windows x86_64 (large)

- JVM first, then the DLL and process layer for the native shims, then the conformance driver.
- Effort: JVM about 1 week, native about 4 to 8 weeks.
- Blocked by: the POSIX process layer, `fork`, `/proc`, and the `.so` naming.
- Conformance routes that can exist: CUDA, HIP, SYCL, OpenCL, Vulkan, and Level Zero (all ship Windows toolchains), once the driver runs there.

### 7. ppc64le (medium)

- JVM and native build on the ac922, mainly to use its four V100s for sm_70 ground truth.
- Effort: about 2 to 4 weeks.
- Blocked by: JDK availability, no ROCm or oneAPI, and uncertain CUDA ppc64le support in the pinned release.
- Conformance routes that can exist: CUDA only.

## Checks

- JVM: `testFull` on each aarch64 host: every pure suite passes, `spirvVm/test` runs without the toolchain image, and the native-dependent suites report the missing shims.
- Native: `native/build` and `native/test` in the multi-arch toolchain image, plus `native/lint`.
- Conformance: `conformance/test` on x86_64, and `emulate --prebuilt` on aarch64 for the routes that exist.
- Failures stay red: a suite that cannot run on a host is reported as blocked, not skipped or expected-failed.

## Risks

- Vendor GPU support is the limit for conformance. ROCm and oneAPI have no aarch64 builds, so most AMD and Intel routes cannot be built on aarch64 at all.
- 64 KiB page aarch64 kernels break 4 KiB assumptions in the native guest window; the JVM mirror now takes the host page size.
- The shared NFS caches and the x86_64 podman images are easy to reuse on the wrong architecture; the image tag must include the platform.
- Windows and macOS need a process and dynamic-loader port, not just a compiler flag.
- Effort estimates are rough; the conformance item dominates.

## Non-goals

- Running `codegen` on non-x86_64 hosts. The generated sources are checked in, and the SASS extraction needs x86_64 nvdisasm.
- The full conformance matrix on aarch64, macOS, Windows, or ppc64le. Only the routes whose vendor stacks exist there are in scope.
- 32-bit hosts and architectures without a vendor GPU stack.
