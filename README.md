# Gemstone

Gemstone runs GPU programs on a checked CPU emulator. It implements subsets of PTX, SASS, AMDGPU, and SPIR-V behind
native CUDA Driver, HIP, HSA, OpenCL, Vulkan, and Level Zero facades, on the JVM and Scala Native, for Linux hosts.
Unsupported instructions, shapes, and relocations fail explicitly with the kernel and instruction offset. PTX loading
checks every instruction's availability against the module's `.version` and `.target`.

## Layout

| Path | Contents |
| --- | --- |
| `core` | Refinement types, numerics, ELF and source text scanning, execution RPC and session, backend interface, the machine algebra that machine semantics are written in, VM scheduling |
| `isa/{ptx,sass,amdgpu,spirv}-asm` | Instruction model, decoding, encoding, assembly text, containers, and validation |
| `isa/{ptx,sass,amdgpu,spirv}-vm` | Semantic compilation, machine semantics, execution, and each ISA's backend |
| `isa/nvidia` | Shared NVIDIA execution IR and machine operations for PTX and SASS |
| `server` | Backend registry, client lifecycle, transport, recording and replay, launching |
| `native` | CMake-built API facades and RPC client |
| `tools/codegen` | Generators for checked-in sources under `src/generated` and `native/generated` |
| `tools/conformance` | Conformance run and emulation orchestration |
| `tools/benchmarks` | Benchmarks |
| `test-support` | Shared test utilities |
| `explorer` | Instruction explorer: search, encodings, register files, assembly, lane and machine semantics, and an instruction sandbox; loads a compiled program, runs it on the VM, and steps through its issue timeline and register pressure. Models build for the JVM and Scala.js (`sbt explorerJS/explorerSite` writes `target/explorer/`, `sbt explorerJS/explorerServe` serves it on port 8080) |
| `isa/semantics-check` | Every definition the explorer shows, generated, compiled, and checked against the VM on random operands |
| `samples` | Library API samples: assemble, run, disassemble and edit a kernel for each ISA (`sbt samples/run`) |
| `codestyle/publicapi` | Compiler plugin that limits the server to the public API of core and the ISAs; sbt-bonsai provides the Scalafix rules and cycle checks |
| `conformance` | Independent CMake conformance project, see [its README](conformance/README.md) |

`build.sbt` holds project wiring, `project/` generic build utilities, and `tools/codegen` the pinned references
(`sbt codegen` prepares them under `target/references/`). Generic test fixtures live in `test-support`; fixtures
built on core types (memories, workgroups, ELF images) live in core's test sources, which dependent modules share.

## Requirements

JDK 25, sbt 2, CMake 3.25+, Ninja, Clang, `clang-format`, `clang-tidy`, a C++23 compiler, Python 3, and Podman (or
Docker with `GEMSTONE_CONTAINER_EXE=docker`) for conformance and fixture builds. The `native/` tasks compile, test, and
lint in the native toolchain image (`conformance/Containerfile`, stages `native-toolchain-base` with
`native-toolchain-x86_64` or `native-toolchain-aarch64`), which `sbt native/build`
builds on first use. Downloads are cached in `.cache/`; `GEMSTONE_OFFLINE_ON=1` forbids them.

## Build and test

```console
sbt compile | test | testFull | lint | codegen
sbt '<project>/testOnly <suite-glob>'
sbt semanticsCheckAll
sbt scalafmtAll scalafmtSbt | '<project>/scalafixAll'
sbt native/build | native/test | native/format | native/lint
sbt conformance/test | conformance/format | conformance/lint
sbt serverNative/nativeLink
sbt coverageJvm | 'coverageOnly <project> <suite-glob>'
sbt core/stryker | amdgpuAsm/stryker | spirvAsm/stryker
```

`test` includes native and conformance CTest and runs the Scala suites on the JVM, Scala Native, and Scala.js; suites
under `src/test/scalajvmnative` need threads, files, child processes, or class-path resources, so Scala.js skips them.
`testFull` forces every Scala test on JVM and Native. The differential checks of every rendered definition against the
VM sit outside `test`: `semanticsCheckAll` runs them one ISA project at a time and fails at the end, naming every
failing project; CI runs each ISA project as its own job. A project regenerates its definitions only when the
classes they render from change. `codegen` regenerates checked-in outputs and CI fails if it
changes the tree. `bonsaiAnalyse` rejects binary files: embed binary data as text at its use site, with the commands that produce
it in a comment. `native/lint` and `conformance/lint` check `clang-format`, project conventions, and `.clang-tidy`
identifier naming against each build's compile database. Coverage writes `target/coverage/`; mutation writes each
module's `target/stryker4s-report/`.

`codegen` recovers the SASS encoding tables from pinned NVIDIA `nvdisasm` releases, which needs Linux x86_64 and
`gcc`; decoding and assembly use the checked-in tables and need no NVIDIA tools. PTX and SASS test fixtures record
the recipe that produced them; `GEMSTONE_FIXTURE_VERIFY_ON=1` reproduces each recipe with the pinned tools and compares
the result.

Test timeouts suit a 32-thread host. With fewer threads they stretch up to fourfold, and `GEMSTONE_TIMEOUT_SCALE`
(default 1, up to three decimals such as `1.5`) multiplies the result. `GEMSTONE_THREAD_COUNT` overrides the thread
count, which defaults to the CPUs available to the process and also sizes execution workers, conformance jobs, and
build parallelism. Scala.js tests read both from Node and default to `navigator.hardwareConcurrency`, or to one thread
where Node lacks it. The native build fixes CTest timeouts when it configures. Integer settings take positive whole
numbers and `_ON` settings take `1 true on y yes` or `0 false off n no` in any case; an empty value counts as unset,
and any other value fails at startup.

## Running

```console
sbt 'gemstoneRun [--apis cuda,hip,hsa,opencl,vulkan,levelzero] [--server <endpoint>] -- <command> [<argument> ...]'
sbt 'server/run serve [--listen tcp://<host>:<port>|unix:///<path>] [--endpoint-file <file>] [--record <journal>]'
sbt 'server/run shutdown --server <endpoint>'
sbt 'server/run inspect|replay <journal>'
```

`--apis` defaults to `hsa,cuda,opencl,vulkan,levelzero`, and `all` adds HIP; without `--server` the launcher owns a server. Clients read
`GEMSTONE_RPC_ENDPOINT` and `GEMSTONE_RPC_CLIENT_ID`.

| Variable | Effect |
| --- | --- |
| `GEMSTONE_TRACE_LIST=cuda` | CUDA load and execution diagnostics |
| `GEMSTONE_CUDA_CODE_MODE=ptx\|sass` | Strict CUDA code selection |
| `GEMSTONE_CUDA_NVJITLINK_LIBRARY_FILE` | `libnvJitLink` that compiles run-time PTX in the `sass` code mode |
| `GEMSTONE_EXECUTION_MAX_INSTRUCTION_COUNT` | Per-task instruction budget |
| `GEMSTONE_EXECUTION_THREAD_COUNT` | Execution workers (default: two below the thread count, at most 62) |
| `GEMSTONE_VULKAN_API_VERSION=1.0\|1.2` | Vulkan version (default 1.2); not certified |

## Library

Each ISA is two artifacts on `gemstone-core`: `gemstone-isa-<isa>-asm` (instruction model, codecs, assembly text,
containers, validation) and `gemstone-isa-<isa>-vm` (lowering, execution, backend), for `ptx`, `sass`, `amdgpu` and
`spirv`. PTX and SASS execution also bring `gemstone-isa-nvidia`. Nothing is on Maven Central yet; `sbt publishLocal`
installs the snapshot.

```scala
libraryDependencies += "net.kurobako" %% "gemstone-isa-ptx-vm" % "0.1.0-SNAPSHOT"
```

A `Device` loads programs through a `BackendRegistry` and runs them against one `AddressSpace`, such as the reference
`ArrayMemory`:

```scala
import net.kurobako.gemstone.collection.*
import net.kurobako.gemstone.isa.ptx.*
import net.kurobako.gemstone.isa.ptx.asm.Printer
import net.kurobako.gemstone.vm.*
import net.kurobako.gemstone.vm.LaunchGeometry.*

val memory = ArrayMemory()
val output = memory.allocate(4L)
val device = Device(BackendRegistry(Vec(PTXBackend(text = instruction => Some(Printer.render(instruction))))), memory)
for {
  program <- device.load(ProgramFormat.PTXText, image)
  task    <- KernelTask.validated("answer", Dimensions.One, Dimensions.One, Vec(KernelTask.Argument.Memory(output, 0L)))
               .left.map(detail => Fault.InvalidRequest(detail))
  events  <- device.launch(program, task)
} yield memory.getInt(output, 0)
```

- `Device.launch` takes an optional `LaunchObserver`, which sees every instruction with the ISA's view of its state
  (`InvocationView`, `CohortView`, `WaveView`), the registers it read and wrote (NVIDIA reports them per issue), and
  every device memory access; blocking it single-steps the launch.
- Faults carry a `Fault.Location`: kernel, function, instruction address, workgroup and lane.
- `ReplayDevice` resumes a launch from any observed instruction by deterministic replay.
- `Cubin.patchKernel`/`replaceKernel` and `CodeObject.patchKernel`/`replaceKernel` write edited kernels back into
  their containers, relinking when the code changes size.

`samples/` assembles, runs, disassembles and edits a kernel for every ISA (`sbt samples/run`), from a package outside
Gemstone's so only public API compiles. Versions follow early semantic versioning, and `lint` checks binary
compatibility against `Publishing.previousRelease` with MiMa once a release exists. Nothing is released yet.

The server uses only the public API of core and the ISAs; the `codestyle/publicapi` compiler plugin rejects any
reference that reaches a private declaration through package nesting. Each ISA keeps its own model rather than a
shared shape, and splits into an `asm` and a `vm` module, no finer. `NoPackagePrivate` admits `private[gemstone]` and
`private[isa]` for internals that span modules.

| | SPIR-V | PTX | SASS | AMDGPU |
| --- | --- | --- | --- | --- |
| Decode | `ISA.decode` to `Module`; `asm.Printer` | `Parser` to `Program`; `asm.Printer` | `asm.Disassembler(target)`; `InstructionDecoder` | `asm.Disassembler(target, wave)`; `Binary.decodeStatementAt` |
| Encode | `asm.Parser`, `ISA.encode` | text only | `asm.Assembler(target)` | `asm.Assembler.encode` |
| Round trip | byte-exact; ids numeric, names lost | canonical text, equal AST | byte-exact sections | byte-exact |
| Rewriting | case-class `copy`, `Module.freshIds` | immutable AST, `Program.mapInstructions`, `mapBodies` | `DecodedInstruction.rewrite`, `Assembler.relaid` | rebuild through `Instruction.decode` |
| Container | n/a | n/a | `Cubin`: `patchKernel`, `replaceKernel` | `CodeObject` (relocations applied): `patchKernel`, `replaceKernel` |
| Execution | `SPIRVBackend` | `PTXBackend` | `CubinBackend` | `AMDGPUBackend` |
| State view | `InvocationView` | `CohortView` | `CohortView` | `WaveView` |

- `vm.Backend.load` returns a `Backend.Program` that `execute` runs in-process without the server. Backends name their
  image format with the open `ProgramFormat`; `BackendRegistry` holds one backend per format. Over RPC only the six
  Gemstone formats are reachable, through `ExecutionSession` in `core/rpc`.
- `AddressSpace` is an open trait; atomics, deferred reads and host fences are optional. `ArrayMemory` keeps one byte
  array per allocation behind one lock.
- `TaskControl` provides cancellation and an instruction budget, charged per block (NVIDIA), per batch (SPIR-V) or per
  instruction (AMDGPU). Unobserved launches cost at most one null check per instruction or cohort step.
- Refinement types (`Int > 0`, `UInt[5] in (0 ~ 17) | (24 ~ 31)`, `NonEmpty`) and the `refine`/`unsafe` macros appear
  in most signatures. Refined values convert implicitly to their carrier; only constructing one validates. They suit
  Scala 3 callers and exclude Java, Kotlin and C.
- Lowering, interpreters and register files are private in every ISA, and no ISA exposes serialisable execution state.
  NVIDIA state views name the lowered register slots after the PTX registers they came from, and SASS views name the
  general and uniform banks the kernel spells.

### Semantics

Instruction semantics are written once against `semantics.Algebra`, whose operations are all inline. Each ISA's
dispatcher (`NvidiaStaged.staged` for PTX and SASS, `AMDGPUStaged.staged`, `SPIRVStaged.core`, `glsl` and `openCL`)
matches an instruction once and hands its kernel to a family of sinks:

- Execution passes lane or op-class sinks (`LaneLoop`, `WaveRun`, `OpBuilder`, `ConstantFolder`), and `Execute` expands
  the kernel into specialised lane code with no dispatch or boxing.
- Rendering passes render sinks (`StepRenderer`, `LaneRenderer`, `IdRenderer`) that name each operand from the ISA's
  lowering provenance. `ScalaBackend` writes the result as an executable Scala definition over `semantics.prelude`, for
  example `def VIADD(Ra: UInt[32], Rb: UInt[32]): (Rd: UInt[32]) = (Rd = Ra + Rb)`.
- Numerics the algebra does not decompose are primitives: static methods typed over the prelude's `Float16`, `Float32`
  and `Float64`, which execution inlines and rendering calls by name.
- `InstructionSemantics.describe` returns the definition or an `Unrendered` reason. The explorer shows them, and
  `semanticsCheck` compiles every definition and checks it against the VM. Data movement, whole-vector algorithms and
  machine mechanics stay hand-written.

## Conformance

```console
sbt 'conformance/build [--profile <complete|machine>] [<backend>[/<arch>[/clang|gcc]] ...]'
sbt 'conformance/run [--machine <profile>] [--workload <workload>] [<backend>[/<arch>[/clang|gcc]] ...]'
sbt 'conformance/emulate [--profile <complete|machine>] [--workload <tier>] [--prebuilt] [--dry-run] [all|<backend>|<backend>/<arch>|cuda-ptx|cuda-sass[/<arch>] ...]'
```

- In the sbt shell, `Tab` completes build profiles, workloads, machine profiles and routes, and an unknown name is rejected
  before anything builds. `build` with routes builds just those artifacts; `cuda/sm_89` covers both of its compilers.
- Two axes are independent. The build profile (`--profile`) picks the architectures to build and emulate: `complete`
  (every CUDA and GFX architecture) or a machine profile, which builds every program for the architectures its targets
  name. The run tier (`--workload`) picks what runs: `short` (fast iteration), `long` (pre-push), `xlong` (CI) or `all`
  (release); each extends the previous. See [the conformance README](conformance/README.md) for suites and artifacts.
- Machine profiles are `conformance/profiles/<profile>.toml`; `--machine` and the default build profile are the local
  short hostname.
- `build` and `emulate` default to `conformanceBuildProfile` (`CONFORMANCE_BUILD_PROFILE`, else the local machine
  profile); `emulate` builds its profile first, unless given `--prebuilt`, which reads `target/conformance/artifacts`
  as it is and fails if a backend is missing. `--dry-run` lists the selected cases per route without running them.
  `cuda` and `cuda/sm_89` select both code variants; `cuda-ptx` and `cuda-sass` select one.
- Artifacts go to `target/conformance/artifacts`; reports to `target/conformance/{direct,emulated}`.
- `emulate` runs one Gemstone server on a per-run Unix socket with an isolated client per test, and records JFR in
  `target/conformance/jfr/`, keeping the five newest recordings. Disable recording with
  `set conformance / conformanceJfr := false`.

| Variable | Effect |
| --- | --- |
| `CONFORMANCE_JOB_COUNT` | Concurrent emulated tests (default: half the thread count, at most 16) |
| `CONFORMANCE_MEMORY_BUDGET_MEGABYTES` | Memory the running emulated tests may add up to; set by `emulate` from the host memory (default: unlimited). A test also waits until the memory that is free, in the machine and its cgroup, covers its program's largest measured peak, or its declared need before one is measured and when two routes start a case no run has measured; two different unmeasured cases of one program are charged the measured peak, which can be below what they take |
| `CMAKE_BUILD_PARALLEL_LEVEL` | Job budget shared across artifact containers |
| `CONFORMANCE_SYCL_SHARD_INDEX` | Build only this zero-based shard of the SYCL CTS, as `artifacts/sycl-shard-<n>` (CI only) |

## Benchmarks

```console
sbt 'benchmarks/run list'
sbt 'benchmarks/run run <case> [--warmup <n>] [--samples <n>] [--no-jfr] [-- <case argument> ...]'
sbt 'benchmarks/generateBenchmarkFixtures [cuda|hip|hsa|opencl]'
```

Cases: `amdgpu-{alu,atomic,dispatch-memory,dwordx4-copy,program-lifecycle,vector-copy}`,
`{cuda,hip}-cloverleaf-flux`, `journal-inspection`, `nvidia-control-flow`, `opencl-cts-async-copy`,
`ptx-{cache,calls,program-lifecycle,vector-add}`, `rpc-roundtrip`, `session-memory`, `spirv-execution`.
`--iterations` sets the measured operations per sample and `--workers` the host worker count. `amdgpu-vector-copy`
runs embedded gfx900 (wave64) instructions; `--image` loads `vector_copy` from a code object instead, such as the
gfx1030 (wave32) `hsa-vector-copy.hsaco` fixture. Use `benchmarksNative` for Scala Native. JVM runs record JFR in
`target/benchmarks/jfr/`. Fixtures go to `tools/benchmarks/target/generated-fixtures/`; the benchmarks read
them from the generated `benchmarkFixtures.scala`. Samples emit `gemstone-benchmark-v2` JSON; pin CPUs
(`taskset -c 0-7 sbt ...`) when comparing.

## ISA tools

```console
sbt 'server/run disassemble --isa spirv|ptx|amdgpu|sass [--target gfx<n>|sm_<n>] [--wave-size 32|64] [--section <name>] [--output <file>] <input>'
sbt 'server/run assemble --isa spirv|ptx|amdgpu|sass [--target gfx<n>|sm_<n>] [--wave-size 32|64] --output <file> <input>'
sbt 'server/run validate [--checks compatible|strict] [--target universal|opencl|opencl-library|vulkan|vulkan-graphics] <module.spv>...'
```

`--target` is required for AMDGPU and SASS; `--wave-size` applies to AMDGPU only; `--section` disassembles an ELF or
cubin section for AMDGPU and SASS. SASS round-trips exact bytes; PTX assembly emits canonical text.

`validate` checks SPIR-V modules with Gemstone's own rules and prints each finding with the instruction and the
specification sentence it breaks, followed by one summary per input (accepted, accepted with warnings, incomplete, or
rejected). It reads files or standard input for `-`, exits 0 when every module is accepted, 1 when one is rejected or
cannot be judged completely, and 2 when one cannot be read or decoded; the compatible policy is the default and
reports rule violations as warnings, `--checks strict` rejects them, and `--target` overrides the environment inferred
from the entry points.
