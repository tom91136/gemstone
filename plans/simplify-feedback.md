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
- Sharing `hexAddress` is done: the helper lives in `native/include/gemstone/text.hpp` and hsa prints through it (`d5d065de9`).

isa/sass-vm:
- `VMTensorMemoryCompiler.fromShared` must find the first of GDESC and TMEM: products that decode both let the first decide A's source, and `named("GDESC")` failed three TensorMemorySuite cases on sm_100a.
- The barrier bound lives in the refinement type `Int in 0 ~ 15`. `0 to 7` includes PT where `Vec.range[0, 7]` excludes it. `KeplerSizes` rejects U64 and S64 for SULDGA where `SurfaceAccess` accepts them. `VMHalfCompiler.saved` keeps constant predicates. `setMaskFlags` and `writeSignAndZero` emit flags in opposite orders, which the rendered semantics shows. The floatToInteger rounding chain encodes TRUNC over FLOOR over CEIL over RNI.

tools:
- The `Counted` regex is lazy in `PTXOperandDomains` and greedy in `PTXReferenceTables`. Each rule file's `rule` helper calls its own `cite`, which names a different document.

conformance and semantics-check:
- `AMDGPUGenerator.anywhere` descends into fewer term children than `Rejection.terms`, which decides which definitions count as faulting. `Equivalence.typed` refuses memory live-outs that `RewriteSearch.distance` must accept.
- `SeededMemory.load` records the loaded byte where `peek` does not. `SASSBlockCost.encode`'s fold short-circuits where `Traversal.each` would not.
- `conformance/src/upstream_test.cpp` is copied into the miniapp staging tree and cannot include `process_support.hpp`.

## Global pass, round 2 (2026-12-18): isa/amdgpu-vm, isa/amdgpu-asm, isa/ptx-*, isa/sass-asm, isa/nvidia, explorer, server, samples

isa/amdgpu-vm:
- Sharing the matrix operand helpers between `LaneRenderer` and `VMInterpreter`, or `exchanged` between `LaneRenderer` and `ResourceRender`, was not applied: one renderer is symbolic over `Term` and the other concrete over `Long` arrays and register files, and only a two-line skeleton is common to the `exchanged` pair.
- Merging the two atomic mnemonic maps (`VMCompiler.ScalarAtomics`, `VMResourceDecoder.Atomics`) would give the scalar map the image aliases (`_uint`, `min_int`, `_flt` forms) and decode scalar opcodes that are unsupported today.
- `Dots.roundBits` and `TranscendentalUnit.rne` both round to nearest even, but one takes an unsigned magnitude at a drop count and the other a signed value at a shift, and neither unit owns the concept for the other.

isa/amdgpu-asm and isa/ptx-*:
- `VMSequenceCompiler.halves` returns `Value`s for 16-bit halves where the local `halves` in `pairFma` returns `Register`s for 32-bit ones; unifying the type needs `Value.Register` wrappers at about ten call sites, which is longer than the five-line copy it removes.
- `hardwareGolden.check` against `checkCore`, and `ELF.Index.materialise` against `Index.library`, would each need a helper with as many parameters as the code they replace: the shared replay takes ten parameters, and the two kernel builders differ in about eight fields.
- The one-line operand predicates (`isAddress`, `isParenthesized`, `isVectorLiteral`, `isWithPredicate`) and the `"no handwritten semantic family"` error repeated in six fallback branches stay: a generic helper is not shorter, loses the names at the call sites, or hides which branch fell through.
- `VMTextureCompiler.handleOf` against `target(_, 0)`: `target` accepts multi-component address vectors that `handleOf` rejects, so they are not the same function.
- `VMCompiler.operandSymbols` against `expressionSymbols`: the expression traversal deliberately stops at memory operands and call argument lists, so sharing the wider traversal would change which symbols are counted.
- `InstructionSemantics.lowering`'s function and prototype emission both parse a `name(r,p)` signature but emit different text, and a shared collector is the same size as the two collects.

isa/sass-asm:
- The six comparison arms of `IntegerArithmetic.simd` and `IntegerArithmetic.video` stay separate: any shared helper would need a fallback arm that loses the exhaustive check for a new `VideoOperation`.
- The Mufu reciprocal, reciprocal-square-root and square-root prologues share only the subnormal scaling; the table, bias, shifts, exponent and sign handling differ per function, so a helper would take most of each body as parameters.
- Rewriting `Conversions.floatingFrom`, `bfloat16From`, `signedFrom` and `unsignedFrom` as one dispatcher would need a function over every source format at every width, a bigger parameter list than the four explicit matches. `FloatSemantics.add` and `multiply` cannot share either: `algebra.floating` needs the same operation at three numeric types and there is no polymorphic function value to pass.

isa/nvidia:
- A private `Execution` factory for the five launch paths of `VMInterpreter` would take ten parameters, since each path differs in cluster shape, scheduler pace and grid sync. `LaneLoop.ballot` and `vote` differ in destination type (`Register` versus `Predicate`) and in the staging call, so only two lines would move. A typed helper for the two null-clearing matches in `VMLane.clear` would be as long as the blocks.
- `MachineSemantics.unconverged` stays private to its layer: widening it for one fault string in `VMTensor` is more coupling than the copy costs.

explorer:
- Splitting the staged/unstaged computation out of `NvidiaReasons.of`, or the repeated `NvidiaReasons.outside` checks in `SASSReasons.unavailable`, would need extra parameters or variants of `of`/`excluded`, and the split feeds precedence decisions between the two reasons.
- `SPIRVRuleViewSuite.nestedKinds` repeats `SPIRVModel.nestedKinds` as a test-local independent oracle. `SPIRVModel.disassemble` and `PTXModel.disassemble` have the same one-line body but call each ISA's own `ISA` and `Printer`, so a shared helper would need type plumbing and would name no new concept.
- Caching the encoding that `AMDGPUModel.outcomes` and `machineSemantics` look up again through `instances` would change the public `instances` signature or add a private twin for a few cold UI calls. `AMDGPUSample.run()` assembles its source twice, but the sample runs once and the overload is needed for the edited program.

server:
- `Journal.Order.accept`'s `case Kind.ClientClose => previous` is unreachable but keeps the inner match exhaustive; no narrower type is available without restructuring.

## Global pass, round 3 (2026-12-18): native, isa/sass-vm, tools, conformance, isa/amdgpu-asm, isa/ptx-*

native:
- `cudaMemcpy2DToArray` and its Async form differ only in the final driver call, so a helper would take the whole eight-parameter signature plus a completion lambda to save six lines. `cudaMemcpyToSymbol`/`FromSymbol` and their Async forms differ in the direction switch, `waitCommands` and the async tail, though all four already share `symbolRange`; the three occupancy entry points report `cudaErrorInvalidDeviceFunction` where `functionAttributeTarget` reports `CUDA_ERROR_INVALID_HANDLE`; and `cudaGetDeviceProperties11` and `V2` copy different prefix lengths of the same legacy struct.
- In `hipGraphLaunch` the second `Kind::MemAlloc` loop runs only for autoFree and releases what the first marked pending, taking the lock per step, so folding them changes ordering. `copySymbol` and `deviceVariable` share their lookups, but a helper would return three values and each caller keeps its own error path.
- The cuda tools test helpers `cubinOf` and the shared export-table id/slot definitions now live in `native/cuda/test/tools-helpers.hpp`, with the simple `Subscriber` template used by `tools-launch-domain.cpp` and `tools-driver-api.cpp`. `Delivery` differs in `tools-launch-domain.cpp`, `tools-modules.cpp` and `tools-driver-api.cpp`, and the `Subscriber` in `tools-modules.cpp` (adds `enableDomain` and `enableAll`) and `tools-launch-driver.cpp` (no captured deliveries, custom callback and argument, enable has no off switch) differs, so those stay beside their tests.
- Test expectations stay independent of the helpers they check: `native/rpc/test/completion.cpp` keeps its own `0x%llx`, and `native/test/tools.cpp` keeps `reversedUuidText` beside `deviceUuidText`.
- `gemstone_levelzero_smoke` does not go through `gemstone_levelzero_test`, whose helper adds a `pthread` link and `TIMEOUT 30`. `copyString` and `validOrdinal` stay repeated across nvml, rocm_smi and amd_smi because each returns its own vendor status type, and `sysmanDevicePciGetStats` and `sysmanMemoryGetBandwidth` memset the whole output struct where `clearPropertiesKeepHeader` preserves `stype` and `pNext`, so switching would change behaviour.
- The `GEMSTONE_UNSUPPORTED` parsing repeated between the APPLE and WIN32 branches of `gemstone_require_abi_implementations`, and the repeated `set(unsupported_aliases)`, are only compiled by the macOS and Windows builds, which the gate cannot exercise.

isa/sass-vm:
- The additive form list in `carryConsumer` and `finish`, and the lane forms in `VMVideoCompiler.acceptsElementSelectors` and `lower`, overlap today but answer different questions (carry consumption against integer-flag writes; a refined lane count and the `sm < 50` guard only the lowering has), so deriving one from the other would couple unrelated changes.
- The local `negated` helpers in `VMIntegerCompiler.packedSaturatingAdd` and `VMVideoCompiler.lanes` differ in that the integer one strips the reuse selector first. `VMHalfCompiler.halfConstant(operand, bfloat16)` against `halfConstant(operand)` shares the operand match but differs in encodings, NaN canonicalisation and recursion target.
- `InstructionSemantics.describe` and `machine` share their parameter list but have different result shapes, so a shared case class would change both public signatures. The `field` helpers in `VMTensorCompiler.narrowMatrix` and `VMAsyncCompiler.tensor` take different arguments, one passing the packed value.
- `VMIntegerCompiler.comparisons` (six ordered relations) against `ModifierLowering.comparisons` (12 float relations) are different concepts with no ordered-only subset; the local set shadows the import deliberately.
- `VMRegisters` spells `PhysicalPredicateCount * 2 + TemporaryCount` at three sites: naming it would add an indirection for a layout constant whose uses already derive from the same expression, and no external value varies.

tools:
- Moving the remaining per-file predicate constants (`integer32Scalar` in 14 files, `integerScalar` in 8, `boolValue`, `pointer`, `integerValue`, `floating32`) into `SPIRVPredicates` was not applied: each rule file names them after its own operand vocabulary, and sharing would add an import to every rule file and make a rule's meaning depend on a definition far from the rule. The helper functions that compose them are shared already.

conformance and semantics-check:
- `LaunchArgument.Number.plus`'s four arms compute one expression, but folding them to two needs a Number-to-double extractor as long as the arms it removes. `SASSConstantBank`'s four `if (bound) super else` branches would need a helper taking the address, the size and two by-name bodies at every call.
- `RewriteSearchRunner`'s three `if (sass(target))` splits name different types (`SASSWindows`/`AMDGPUWindows`, `SASSBlockCost`/`AMDGPUBlockCost`), and a shared record would be a union of two cost models.
- The two generated install-code snippets in `conformance/CMakeLists.txt` (`runtime_install_code` and `offload_install_code`) differ in executable, library and preference arguments and in install component, and the install path is not exercised by the quick gate.

isa/amdgpu-asm and isa/ptx-*:
- `VMTextureCompiler.vector` against the coordinate half of `target` differs only in the error noun ("components" against "coordinates"), so a shared helper would take the noun as a parameter, the same reasoning that kept `handleOf` against `target(_, 0)`.
- `DppControl.GcnOnly` overlaps `LaneModifiers`' wave and broadcast tables in six constants, but `DppControl` sits below `LaneModifiers`, which validates against it, so deriving would move the tables and change nothing observable. `EncodingCatalogue.dppControls` hand-spells examples of the controls `LaneModifiers` parses, and sharing needs a visibility change since `LaneModifiers` is private to the asm package.
- `VMTensorMemoryCompiler`'s `.16x32bx2` split-offset check keeps `Either.cond(..., 0L, ...)` rather than the shared `check`, which would need a `.map(_ => 0L)` for the `Long` result. `InstructionSemantics.lowering`'s `special` set stays a named set of operand kinds rather than a bare comparison, since after the `.branchtargets` partition it only ever tests `param`.

## Global pass, round 3 (2026-12-18): explorer, server, samples, isa/sass-asm, isa/nvidia, isa/amdgpu-vm

explorer:
- `SemanticsParts.Part` mirrors `Semantics` on purpose: the split keeps the rendering out of Laminar so `MachineViewSuite` can test it on the JVM, and folding it into `MachineSemanticsPanel` would move logic into the DOM layer and rewrite those tests.
- `PTXModel.semanticsOf` and `SASSModel.semanticsOf` stay separate one-liners: a shared helper would need each model's own `OrderingOnly` table and a by-name machine result, longer at each site than the line it replaces.
- `Heat.Metric.value` stays a match rather than becoming a constructor field per case: it is one match over one enum, and a table of function values reads worse.
- `Liveness.liveAt` keeps rewalking the trace from its end on every call: no measurement shows it is hot, and an alternative from the spans would change what it reports.
- `ProgramRun.codeObjectTarget` keeps scanning the raw bytes for the ISA triple: decoding the code object is heavier and would change behaviour for malformed images, which the scan still reads.

server:
- `Assembly.codeObjectSection` and `cubinSection` stay separate: a shared helper would take the sections, two accessors and an error constructor, as many parameters as the code it replaces.
- `Connection` keeps validating a release control request as 8 bytes while `Control.writeRequest` derives the size from the client it writes: they are opposite ends of the wire, and the reader has no client value to share.
- `Server.accept` keeps its OOM cleanup in two catches: merging them would restructure the error handling, which a simplify pass should not do.

test-support:
- `bytes.toHex`, `shorts`, `longs`, `doubles` and `either.leftValue` are unused by the modules of this pass but are test API other modules use, so they are not dead code.

isa/sass-asm:
- `Scheduling.decode` and `ControlWords.encode` stay two explicit directions: they are inverses over six positions that round-trip tests already guard, and one bit table would be more machinery than the constants.

isa/nvidia:
- The local `lanes` wrappers in `LaneLoop` and `LaneFaults.Atomic.apply` stay: removing the one in `LaneFaults.Atomic.apply` inlined the atomic path into `VMSemantics$.memory$6`, which grew to 32,106 bytes of bytecode against the `MethodSizeSuite` limit of 7,000. They mark inline-size boundaries.
- `ProductArithmetic.scaleHalf` and `scaleSingle`, and `FloatArithmetic.fusedMultiplyAdd16` and `fusedMultiplyAdd32`, stay separate: each pair exists so `algebra.primitive` dispatches on a concrete type, and a generic helper would have to carry the width as a type member anyway.
- `TensorMap.update` is not derived from `TensorMap.layout`: they are the write and read directions with different transforms (bias, 16-byte units, flag bits), and a shared table would be longer than the two matches.
- `VMWarpgroup.Operands.selection` keeps its local 32/other match instead of calling `MatrixOperands.sparseSelection`: it is equivalent for every element wgmma supports (none is 4-bit), so the copy is invisible today, and the reuse needs its own evidence that the 4-bit arm is unreachable.

isa/amdgpu-vm:
- The texel-format wrappers (`widened`, `packed`, `component`) stay duplicated between `BufferResource` and `ImageResource`: each is a two-line wrapper that differs in which descriptor word names the format and which selects it reads, so a shared helper would take as many parameters as it saves.
- `TranscendentalUnit` keeps its named NaN and infinity constants, and `Dots` its `0xffc00000L`, instead of `RawBits.defaultNaN` and `IEEE754.infinity`: they are named hardware constants of a measured datapath model that has no imports, and the helper would remove no knowledge, only add a dependency.
- `(bytes + 3) / 4` stays local rather than shared with `VMResourceDecoder.statusRegister`: no object owns the concept, and round 1 had already rejected sharing `words(bytes)` between `RegisterUses` and `VMRegisterBounds`.
- `VMInterpreter.vectorUnary` keeps its own source dispatch rather than hoisting it onto `Operand.bind`: the per-lane fast path avoids the bind's per-lane null checks in the hot loop.

## Global pass, rounds 1 to 3 (2026-12-18): core, isa/spirv-vm (A to L)

core:
- The shared and global shadows keep their tables and locking apart: `SharedRaceShadow` runs on one thread while `GlobalRaceShadow` synchronises its table, and `InitShadow.write` marks a dense array where `GlobalInitShadow.mark` holds shared marker pages under a monitor. `GlobalInitShadow` and `SparseInitShadow` also keep their own `PageBits`/`PageWords`, since each owns its page layout.
- `RaceMonitor` and `StrictMonitor` keep their own bounded, deduplicated report loops: the shared part is an eight-line if-nest, and a collector would take the key, description, handler and exhausted message as parameters while each monitor keeps its state and verdict text. `WrittenExtent` keeps its own interval chunking for `WrittenGranules` and `WrittenRanges`: a helper takes four parameters to save six lines, and the granule form clips to the allocation extent on the way.
- `Architecture.Card` stays the source and `DevicePreset` derives from it: the card figures feed rendered source details, and the four cards that disagreed (GTX 980, GTX 1080, GV100 and RX 9070 XT) were reconciled as the data change this entry asked for, in T717. The preset's memory data rate is now the card's published bandwidth over its bus width, and both tables are checked against a documented source table.
- `Term.Steps.lifted` keeps its local method: it keeps the inline expansion under the method-size limit.
- The scalajvmnative rpc suites keep their own `FakeProgram`/`FakeBackend` fixtures and host-memory pump loop, so each suite stays independent of production code.
- Wire formats stay flat: the rectangle RPC operations keep flat case-class fields because `Wire` derives their codec from them, so nesting `ExecutionSession.Rectangle` would change the schema the native client decodes. `ProfileStream` keeps its record packing (`ProfileRecorder.Buffer`) and unpacking (`ProfileStream.visit`) apart, since each record type packs a different shape into one `Long`, the reader also indexes the event and instruction tables, and a shared codec would return tuples or allocate per record; the versioned format is guarded by its round-trip suite.
- The flat case vocabularies and their explicit inverses stay: `ExecutionFailure`'s 13 cases with a bounded detail, and `Fault`'s twelve subclasses, are matched by name across modules, and `at`/`describe` are already shared through the base class. `BinaryOperator.from`, `UnaryOperator.from`, `BuiltinCall.from` and `FloatEncoding.known` stay one line per case, because the merge relies on `values` listing exactly the singleton cases, which no test pins.
- `PipelineSimulator` keeps its hand-written `WarpState`/`Machine`/`restoreMachine` field lists: deriving them needs product reflection or lenses, and the explicit restore is the clearest form for a state this large.
- `Widths.toScalarByteWidth` and `Bits.byteCount`, the splitmix avalanche in `ConcurrencySchedule` and `IpcExports.mix`, and the five texture `fromCode` lookups stay separate: the carriers differ (a refined `Int` width against an inline `Int` including 0), no object owns the mixing, and a shared texture form needs a type class or a structural type.
- `Algebra.floating` stays at its 117 call sites rather than moving to the dispatched form used at six: `floating` takes a compile-time literal and would need an `.unsafe` conversion to reach the refined runtime form, for three small methods.
- `IEEE754.Format` stays its own type with its `perWidth` tables: one floating-format type across `Architecture.Source`, `SmtBackend.FpFormat`, `IEEE754.Format` and `FloatFormat` would conflate provenance, SMT sort names, execution bit layout and general encodings over different fields (a significand with the hidden bit against fraction bits), and deriving the tables would construct a format with five computed fields at every per-lane use.
- `Shard.valueAt` keeps its little-endian loop: `LittleEndian.decode` would need `length.unsafe[Int in 0 ~ 8]`, a runtime check, because `peek` accepts any size.
- `MemoryScope.System` stays an enum case: system counts as device, the widest scope, so no reverse mapping could name it, and the case is still needed for the forward direction.

isa/spirv-vm:
- `ExtendedOps` keeps its helpers: `Determinant`/`Inverse`'s `ofTwo`/`ofThree`/`ofFour` each hold one full inline `MatrixSemantics` expansion, and folding them into `run` would put three in one method, against the JIT size limit. Its nine `count(...)(lowered(sameFloating(...).map(_ => staged(set))))` sites each pass their own two fault messages, naming different operand kinds and sometimes a different function, so a helper taking the set, name, arity and both messages would make each call as long as the block it replaces.
- `ArithmeticOps.negate` and `floatingNegate` stay separate: a shared helper needs the shape function, two fault messages and a `CanEqual` context, as long as the two bodies it replaces. `ComparisonOps.pair` against `ArithmeticOps.data` stays too: sharing needs `data` moved into a common file and saves only the six-line `pair`.
- `ImageOps` keeps its `ImageFormats.X(format).isDefined`/`.get` chains, since each branch has a different result type and body, and its `sampling`/`imaging` wrappers, since collapsing them is a wide cosmetic diff and the two differ in whether a pending quad request advances the pc. Its three texel folds (`readNormalisedTexel`, `readNarrowTexel`, `readIntegerTexel`) stay separate too, as a helper takes components, offset, size, decode and valid and would still not cover the integer one without a type class, and it keeps its own `0x3f800000L` rather than `Sampling.SingleOne`, since the image module should not depend on the sampling module for a float constant.
- `InvocationMachine` keeps its separate `loadMatrixStorage`/`storeMatrixStorage` leaf loops (a helper needs a three-argument callback plus the leaves array, and the read and write effects and error paths differ), and its pointer helpers do not reuse `pointerAt`, which indexes the objects array without the bounds check `address` makes.
- `ConversionOps` keeps its four shape validators (`integerToInteger`, `integerToFloating`, `floatingToIntegerShapes`, `floatingToFloating`): they share one match skeleton but pair four shape queries with four success values and error texts, so a helper would take both shape functions, both kind strings and a combine function.
- The `opcodes` sets in `DeviceEnqueueSemantics` and `ImageSemantics`, and `CooperativeSemantics.matrixAccesses`, stay hand-synced with their execution matches: the match is the implementation and the set is the static dispatch table that lowering and rendering use, so deriving one from the other needs reflection or a restructure of the lowering.
- `GroupResolver.gathered` and `matched` keep their two lane loops: a shared predicate helper saves about eight lines in a warm path, and the two tests read differently (non-zero against equality under IEEE).
- Style-only rewrites stay out: `Array.tabulate` for the `CollectiveOps` column loops (the loops are not one shape, since the reduce unit branches per column on the vote case), and renamed private `GroupSemantics` methods (`votes`/`scans`/`shuffles`/`ballots` drifted from their contents, but the names are private and change nothing observable).
- The compressed block extent 4 in `GraphicsValidation` and `ImageOperations`, and `InvocationMachine`'s memory masks `0x1e` and `0xa`, stay literals: they are hardware constants with no generated source of truth, and composing `MemorySemantics` constants would be longer than the hex.

## Global pass, rounds 1 to 3 (2026-12-18): isa/spirv-asm, isa/spirv-vm (M to Z)

isa/spirv-asm:
- `VulkanCheck.resultTypeOf` stays separate from `Operand.resultType`: the local one answers -1 for an id with no IdResultType operand where the shared one answers 0, so folding them would change what a malformed instruction reports. `VulkanCheck.deviceOnly` also stays a hand-written classification of predicates that need a device, since the generated rule table carries no such flag and moving it into the predicate cases would spread it over every rule arm.
- The 16/32 arms in `OpenCLSemantics` and `GLSLSemantics` that call the same helper with a literal width stay: `widened` and `rounded` take an inline width, so the literal is what makes the kernel type-check.
- `CooperativeMatrixSemantics.mulAdd` keeps its saturating and wrapping integer arms apart: they share their step and initial but differ in finish, and merging would pass a runtime function value in inline code to save eight lines.
- `RuleCheck` keeps its enumerant lookup in `enumerantParameters` and `enumerantParameterKinds`, since a helper would return `Option[OperandEnumerant]` only to be matched again, and keeps `dimensionComponents` and `queryComponents` apart: they map `Dim` to different counts (`Cube` 3 against 2, `SubpassData` 2 against -1), so a shared table would need per-use overrides.
- `ControlFlowCheck` keeps its six block-walking signatures and the repeated merge-target report: a context object would rewrite six private signatures and the whole file for two cheap lookups, and hoisting the report needs a second match over the merge instruction to recover the operand.
- `VulkanFacts.variable(id)` keeps scanning its variable vector: a map would have to keep the first of duplicate result ids to match `find`.
- `Validation.checkEnvironment` keeps its three `exists` scans and `StructureCheck.layout` its second OpMemoryModel pass: folding them needs a three-way accumulator, and the layout merge would put a memory-model check in every branch.
- `VulkanEnvironment.typeSize` and `locationSpan` keep their two Struct folds: they share the skeleton but accumulate differently (a plain sum against a bounded span), so a helper would take both steps as parameters to save five lines.
- `AtomicSemantics` keeps its per-arm atomic sink calls: the wrapping, signed extremum and unsigned extremum arms would each need a separate helper, as much machinery as the arms they replace.
- `Operand.singleWord` is unused in the repository but is public API of the published isa/spirv-asm module, so removing it is an API break rather than an internal cleanup.
- `DecorationIndex.exists` and `parameterOf` keep their own scans: `parameterOf` requires a non-empty parameter list, so a shared find would change which entry it reports.

isa/spirv-vm:
- `OpBuilder.unsignedConversion` and `signedConversion` stay two explicit bodies: folding them into one inline helper was tried and reverted because the inlined `StagedOps.IntegerConversion` expansion became a 7093-byte method, past MethodSizeSuite's 7000-byte limit.
- `VMLowering.families` stays rebuilt for every instruction while a program is lowered: restructuring needs the site-dependent failures carried differently (`site.pc` reaches `StagedOps.FieldRange`, `StagedOps.IntegerConversion` and the `OpPhi` scan in `ControlOps`) and a benchmark showing load time matters.
- `SparseResidency.blocks`' local `count` stays separate from the local `blocks` in `VMMemory.ImageLevel.resident`: the formula is one division, and sharing it would make `VMMemory` depend on a semantics object for that line.
- `SubgroupMatrixMultiply` keeps `Dimensions.of` and `selector` as an encode/decode pair that round-trips, since deriving one from the other loses the typed fields the product reads, and keeps its `Double` and `Long` `sum` overloads, since a generic `Numeric` version would box every element in the hot multiply loop.
- `SPIRVMachineRender.queried` keeps its destructure of `leaves(source)` into four names: the destructure is an unchecked size assertion, and dropping it would change the fault detail for malformed modules.
- `SPIRVRegisterValue` is unused in the repository but is a public type of the published spirv-vm module, and the build checks MiMa against the previous release when one is configured, so it stays until a release notes the deprecation.
- `VMInterpreter.runRound` and `runWorkgroup` keep their repeated resume-and-charge block and settle tail: a shared helper would need the seeded pipe-wait exception and the progress flag passed through, and touching the scheduler is not safe in a no-behaviour-change pass.
- `OpenCLBuiltins.dimensioned` keeps a label beside each key: two labels name a shorter operation (`get_local_id`, `get_global_id`), so collapsing the column would change fault text.
- `Op.step` stays a direct match rather than `advancing(execution)(body(execution, memory))`: `advancing` takes its outcome by name, which allocates a thunk per instruction execution in the interpreter's hot path.
- `InvocationMachine` keeps its `case Left(x) => Left(x)` continuation shape at its many sites: a shared inline `continued(result)(next)` helper would save two lines per wrapper but hide the fault arm at each call site and rename the error variable.
- The `Vec.from` round trips that remain convert a `Map`, `Set`, `Array` or `Iterator`, so they are not the same-collection case the pass removed.
