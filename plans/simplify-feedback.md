# Feedback for review and simplify passes

Findings that a review pass raised and that were not applied, with the reason. A later pass should read this before raising the same point again.

## AMDGPU `Instruction.Wait` versus `Instruction.WaitCounts`

Raised in round 2 of the simplify pass on the profiling work (2026-11-02). The proposal was to delete `Instruction.Wait` and use `Instruction.WaitCounts(Vec.empty)` everywhere, since both arms end in `ScalarControl.fence` and `waited` does nothing on an empty vector.

Not applied: the two say different things.
- `WaitCounts` is a counter wait: `s_waitcnt`, its split forms and the GFX12 `s_wait_*` instructions. Its payload is what the profiler reports as `AsyncKind.WaitCounter`.
- `Wait` is where `VMCompiler.hint` sends every instruction whose effect the VM does not need to model: trace data, performance-level changes, wake-ups, instruction-cache invalidation, debugger branches, prefetches, cache write-backs and discards, `ds_nop`, `v_nop`, `v_pipeflush`, `s_sleep_var`, and the waits with no memory counter (`s_waitcnt_depctr`, `s_delay_alu`, `s_wait_alu`).

Folding them together would make the rendered semantics, the coverage policy and the VMIR dump call a prefetch or a trace marker a counter wait with no counters. The shared body is one `fence` call, so there is nothing to gain. If the name `Wait` misleads, the better change is to rename it for what it is, an instruction with no modelled effect beyond ordering (for example `Ordered` or `NoEffect`), not to merge it into `WaitCounts`.

Reconsidered on 2026-11-06 and kept separate: `Wait` has its own rendered semantics in `InstructionSemantics` ("nothing a lane observes"), which a merge would replace with a counter wait that names no counters, and the compiler uses it as the fallback when no WAITCNT encoding exists. A rename alone changes no behaviour.

Guidance: do not suggest merging an IR case into another because their interpreter arms coincide, when the cases mean different things to the renderer, the coverage tables or the observer.

## Global pass, round 1 (2026-12-18): native, isa/sass-vm, tools, conformance

These were raised in round 1 and not applied. Later rounds should not raise them again without new evidence.

Native shims:
- ABI entry points stay separate even when their bodies match: the `nvmlDeviceGet*RunningProcesses` v1/v2/v3 stubs, `hsaKmtGetNodeCacheProperties` and `hsaKmtGetNodeIoLinkProperties`, and the `open`/`open64`/`openat`/`openat64` interposers in `native/hsa/src/libc_interposers.cpp` (each needs its own `va_start`, and delegating would change which host symbol resolves).
- `cuMemAdvise` and `cuMemAdvise_v2` return different error codes for a bad device, and `AqlRuntime::dispatch` keeps its own error precedence instead of calling `collectCompletion`. Sharing either would change behaviour.
- The `tensor_map::Common` aggregate in the three `cuTensorMapEncode*` entry points, the sparse property and requirement loops in `native/vulkan/src/device.cpp`, the Level Zero extension chain walks, the read and write buffer-rect preambles, and `clBuildProgram`/`clCompileProgram`: each helper would take as many parameters or casts as the code it replaces.
- `readableExtent` in `native/rpc/completion.hpp` is the name the tests call. `findOnPath` reads `PATH` directly because `PATH` is not a Gemstone setting.

isa/sass-vm:
- `VMCompilationContext.registerBase` and `registerBaseOrZero` state two error contracts. `SpinPreamble.sameAddress` names the CAS-address intent at its only call site.
- Repeated cheap scans (`barrierId`, `floatToFloat`, the second `VMRegisters.Layout.of` in `VMCompiler.compile`) cost less than the plumbing that would remove them.

tools:
- `SPIRVRules.Document.title` and `path` stay two exhaustive matches; a table of pairs is longer after scalafmt and loses the compile-time check.
- Spelling `Predicate.Relates(TypeRef.Target, TypeRef.Result, TypeAspect.Type, true)` as `Predicate.SameAsResult` changes the generated `RuleTable` and the rendered semantics text.
- `GenerateDevicePresets.text` and `Emission.literal` escape control characters and non-ASCII differently. `GenerateAMDGPUISA.documentBuilder` is hardened against external entities, so reusing it elsewhere is a behaviour change.
- Test-local `sha256` copies compute expected digests independently of the code under test; keep them.

conformance:
- The pytest plugin and batch runner repeated across `conformance/interpreters/python/*_cases.py` are protected case sources, installed per interpreter package.
- The `fail` helper in each `conformance/tests/*.cmake` script stays local, since each script runs standalone through `cmake -P`.
- `applyCudaCode` in `conformance/src/profile.cpp` calls `code()` twice on purpose: the second call reads the value the GCC branch forced.
- Code the quick gate does not build (`conformance/unified/CMakeLists.txt` with `CONFORMANCE_BUILD_UNIFIED=OFF`, `device_runtime.cpp`, `process_windows.cpp`) needs an artifact or Windows build before a simplify change there can be shown safe.

Guidance: two functions with matching bodies are not duplicates when they are separate ABI entry points, return different errors, or feed protected output (generated tables, rendered semantics, case sources).

## Global pass, round 1 (2026-12-18): isa/amdgpu-vm, isa/amdgpu-asm, isa/ptx-*, explorer, server, samples

isa/amdgpu-vm:
- `constraint.alignUp` throws on overflow where the local `alignUp` helpers in `KernargLayout` and `PrivateSegment` wrap; reusing it changes behaviour near `Int.MaxValue`.
- The nested `sinks.section` calls and the staged dispatch chain are split to stay under HotSpot's huge-method limit.
- The two `condition` renderers render `SccZero` differently (`~scc` versus `scc ^ 1`).

isa/amdgpu-asm and isa/ptx-*:
- `Validation.modules` (ptx-asm) and `Linker.modules` (ptx-vm) split at `.version` differently when it is not the first statement.
- Scala 3 rejects variable bindings in pattern alternatives, so the identical branches of `CodeObjectError.message` and `Validation.result` cannot be merged.
- `Lowering.Scope.offsetValue`'s `displaced` and `VMSequenceCompiler.displaced` differ at displacement zero. The wgmma element table is a deliberate subset of the tensor one. Scalar `set` uses 32-bit truth values where the packed forms use 16-bit.
- A shared helper for the four `tcgen05.mma` cases was tried and measured longer (about 100 lines against 64).

explorer, server, samples:
- Test fixtures that repeat a production recipe's text stay independent of it. `SassTemplate.sm89Cubin` stays separate from the samples project, which the explorer must not depend on.

## Global pass, round 2 (2026-12-18): native, isa/sass-vm, tools, conformance

native:
- `cuLaunchKernel` and `cuLaunchKernel_ptsz` carry different default-stream semantics. `vkBindImageMemory2` accepts a null `infos` array where the buffer form rejects it.
- The HSA entry point preamble, the Vulkan destroy and allocate-rollback paths, `awaitCompletion`'s three range checks, and the opencl test `Session` structs (different teardown order) each need as many parameters or callbacks as they would save.
- Code only the macOS or Windows build compiles (`readableProtection`, the FNV socket-path hash, `nativeFamily`, the Windows and macOS `nativeProtection`) needs that build before a simplify change there can be shown safe.
- Sharing `hexAddress` (native/rpc/text.hpp) with the `0x%llx` printing in cuda, hip and hsa needs a header under native/include; it is open for a pass that owns both.

isa/sass-vm:
- `VMTensorMemoryCompiler.fromShared` must find the first of GDESC and TMEM: products that decode both let the first decide A's source, and `named("GDESC")` failed three TensorMemorySuite cases on sm_100a.
- The barrier bound lives in the refinement type `Int in 0 ~ 15`. `0 to 7` includes PT where `Vec.range[0, 7]` excludes it. `KeplerSizes` rejects U64 and S64 for SULDGA where `SurfaceAccess` accepts them. `VMHalfCompiler.saved` keeps constant predicates. `setMaskFlags` and `writeSignAndZero` emit flags in opposite orders, which the rendered semantics shows. The floatToInteger rounding chain encodes TRUNC over FLOOR over CEIL over RNI.

tools:
- The `Counted` regex is lazy in `PTXOperandDomains` and greedy in `PTXReferenceTables`. Each rule file's `rule` helper calls its own `cite`, which names a different document.

conformance and semantics-check:
- `AMDGPUGenerator.anywhere` descends into fewer term children than `Rejection.terms`, which decides which definitions count as faulting. `Equivalence.typed` refuses memory live-outs that `RewriteSearch.distance` must accept.
- `SeededMemory.load` records the loaded byte where `peek` does not. `SASSBlockCost.encode`'s fold short-circuits where `Traversal.each` would not.
- `conformance/src/upstream_test.cpp` is copied into the miniapp staging tree and cannot include `process_support.hpp`.
