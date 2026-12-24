# Work Plan

Small and medium items, in priority order. Larger efforts have their own plans, listed as rows 9 and 10. The performance profile (`performance-profile.md`) is done through F4; F5 is partly done.

| # | Item | Why | Where | Size | Depends on | Status |
|---|---|---|---|---|---|---|
| 1 | Render-cycle refactor benchmark | The nvidia and spirv-vm acyclic refactor moved declarations and the sampling dispatch; confirm it is neutral | `tools/benchmarks` | S | | done |
| 2 | Copy geometry errors | Invalid copy geometry must return the API's invalid-value error, as the real runtimes do | `native/cuda/src/runtime.cpp` `copyVolume`, `native/hsa/src/runtime.cpp` `copyPitched`, `native/hip/src/runtime.cpp:324` `mapHsa` | S | | done |
| 3 | Launch connection reuse | Every NDRange launch opens a new RPC connection (thread start, ~92 KB Hello); 150k to 570k per conformance shard | `native/rpc/completion.hpp` `launchAndCollect` | S | | done |
| 4 | Image programs back in `short` | Copy, fill and read/write image programs were excluded from the short workload for per-row RPC cost, now gone | `conformance/workloads/short.toml` | XS | | done |
| 5 | PTX register-declaration typing | Tables 26 to 28 of the PTX ISA are in `operand-domains.json` but not applied to register operands | `isa/ptx-asm/.../ptx/Validation.scala` | M | | done |
| 6 | Parked SPIR-V and NV renders | Explorer renders for the SPIR-V image level and descriptor logic, device enqueue and event forms, work graph payload operations, and the NV tensor layouts and views | `isa/spirv-vm`, `isa/nvidia` render instances | M | VM semantics for the parked forms | partly done |
| 7 | nvidia barrier cohort queue | Waiters are already queued per barrier key; the remaining release and arrival scans cost about 2% of samples in a 1024-thread barrier loop (32 warps at most), so nothing is worth landing. The whole-build `bonsaiAnalyse` runs out of heap, so the two findings could not be re-checked | `isa/nvidia/.../VMInterpreter.scala` | M | | measured, no change |
| 8 | AMDGPU gfx1250 and gfx1251 | Matrix, arithmetic, control, transposing and block memory, async copy, cluster and monitor load forms run, from the ISA guide. The policy marks 183 AMDGPU forms NotImplemented over all targets; each gfx1250 row names what no public source gives, such as the 6-bit transpose lane map, the tensor data mover's descriptors, and the barrier arrive count width | `explorer/src/test/resources/coverage/policy.tsv` | L | public documents for the undescribed forms | partly done |
| 9 | Conformance coverage verification | Code items are closed, the `all` tier and the emulated release samples have run, and CI run 50418114513 on `6f9cb1451` (2026-12-19) built and relocation-verified all 157 complete-profile artifact targets, with the package at 5.86 GiB under the 10G limit | `conformance-coverage.md` | L | | done |
| 10 | SPIR-V validation | Done to V9: the rule coverage check and the operand rule transcription behind its reasons; the reasons left are for sentences that state no machine-checkable rule | `spirv-validation.md` | L | | done |
| 11 | Cooperative-groups syscalls beyond sm_89 and PTX mode | `CGS_sync` and `CGS_get_intrinsic_handle` are linked and run from the SASS path; the wrapper ABI was read from sm_80 and sm_89 only, and PTX mode rejects `cudaCG*` calls | `isa/sass-asm/.../Cubin.scala`, `isa/ptx-vm/.../VMInstructionCompiler.scala` | M | | done |
| 12 | OpenCL CTS time | Conversions are 83 percent of the bounded OpenCL run's case time and five image cases hit the per-case limit; profiling shows the emulated server, not the CTS host code, is the cost | `isa/spirv-vm` | M | | done |
| 13 | SPIR-V interpreter speed | The oneDNN HeCBench programs need 7 times the interpreter throughput on `mlp` (more at the shipped thread share), and the three structural options together are bounded by about 4.8 times. Built and measured on `heun`: B1 incremental mirror censuses is kept at 1.061 times wall (95% [1.034, 1.087] over 20 pairs); B2 optimistic mirror reads (1.012 [0.980, 1.045]) and A's first scalar load step (1.002 [0.961, 1.044]) measured even and were reverted. C's first step (fusing access-chain+load and compare+branch pairs) measured 0.987 times the base wall time on `heun` (95% [0.971, 1.003]) and was reverted. Decided 2026-12-24: the 600 s case limit stays and a SPIR-V to host machine code compiler is not planned; three of the eight oneDNN programs have smaller documented sizes that finish within it, and the other five accept none and stay at the limit. | `interpreter-speed.md` | L | | done |
| 14 | SASS NotImplemented forms | 17 SASS policy rows were NotImplemented with no recorded cause; each now runs or has its toolchain evidence recorded | `explorer/src/test/resources/coverage/policy.tsv`, `isa/sass-vm` | L | | done |

## 1. Render-cycle refactor benchmark

Done: neutral. The refactor landed in `d1d618fe`; the comparison is `d1d618fe^` against `d1d618fe`, since later commits change the same VM paths. JFR runs on a busy host (load 8 to 10), pinned to four cores, base and new alternating with the order flipped each round: 4 rounds of all eight cases (30 warmups, 40 samples), then 6 rounds of `ptx-integer-alu` and `spirv-image-sampling` (50 warmups, 150 samples).

- Allocation: median new/base 0.992 to 1.008 by JFR thread totals on every case; per-sample medians match except where both builds vary between rounds (`spirv-execution` 4.63 to 5.30 MB per sample in new, 4.85 to 5.06 in base).
- Time: median new/base 0.96 to 1.07 across cases, inside base-to-base spreads of up to 1.63 between rounds. `spirv-image-sampling`, the only changed path, is 0.99 over the 6 long rounds.
- `ptx-integer-alu` allocated 19.63 MB per sample in 2 of 10 new runs against 16.96 to 17.01 MB in every other run. JFR attributes the difference to the closure in the harness's `BenchmarkMemory.writeValue` not being scalar-replaced in those runs; the same site appears at about 0.15% in base runs, and the harness and `AddressSpace` did not change in the refactor.

## 2. Copy geometry errors

Done.

- CUDA: `copySide` rejects a 3D copy whose slice height (`srcHeight`, `dstHeight`) is below `y + Height` with `CUDA_ERROR_INVALID_VALUE`; the server used to reject the rectangle and the facade returned `CUDA_ERROR_UNKNOWN`.
- HSA: `copyPitched` (also behind `hsa_memory_copy`) returns `HSA_STATUS_ERROR_INVALID_ALLOCATION` only when neither base pointer is in an allocation or registration, and `HSA_STATUS_ERROR_INVALID_ARGUMENT` when a span leaves its GPU allocation. Before, a download whose span left the device allocation copied the bytes past it. The trailing granules every allocation keeps for vendor kernels that overrun it still count as inside.
- HIP: pitched copies report both as `hipErrorInvalidValue`, as ROCm 7.1.1 does (`validateMemoryObject` in clr `hipamd/src/hip_memory.cpp`).
- Tests: `memcpy-rectangle.cpp`, `hsa_runtime_test.cpp`, `hip_runtime_test.cpp`.

## 3. Launch connection reuse

Done. `launchClient` (`native/rpc/completion.cpp`) keeps one launch connection per thread, apart from the shared client, keyed on the process, endpoint and client ID, so a forked child never uses its parent's session. `launchAndCollect` and the HSA AQL dispatch (`AqlRuntime`, which kept its own per-thread map) use it, and drop it on any failed launch. Calls made after a thread's storage is torn down, as `~AqlRuntime` during process exit, get a connection that is never closed. `rpc/test/completion.cpp` checks reuse, replacement after a dropped connection, and a fork.

Before, each launch opened a connection (a fresh client exchanging the ~92 KB Hello schema), serialised under `kernelSubmissionMutex`. The reuse commit and its parent share a conformance driver that rejects the present artifact metadata (`glibc` is an unknown key), so a scratch patch that opens a connection per launch measured the cost instead: on `sora-ci-z16` (8 CPUs, one case at a time, 3 rounds per case, wimpy OpenCL CTS defaults, node load 3.62 to 31.02 at run starts), `image_streams/1D` opened 69,505 connections each round for 7.48 to 9.97 s total (108 to 143 us each), and `image_streams/1Darray` opened 486,529 connections each round for 59.96 to 71.14 s total (123 to 146 us each).

## 4. Image programs back in `short`

Done. CI run `48251395005` (`e7800eee`, `xlong`, with item 3 in place) reports these emulated per-case times in the `report-opencl-{0,1,2,3}` JUnit files:

- `opencl_cts_cl_copy_images`: 1D 4.333, 1Dbuffer 5.248, 1DbufferTo1D 4.499, 1DTo1Dbuffer 3.197, 1Darray 35.048, 2D 60.999, 2Darray 32.782, 2Darrayto2D 491.485, 2Darrayto3D 399.150, 2Dto2Darray 378.375, 2Dto3D 292.378, 3D 51.845, 3Dto2D 402.080, 3Dto2Darray 355.833 s. Worst 491.485 s.
- `opencl_cts_cl_fill_images`: 1D 1.377, 1Dbuffer 2.287, 1Darray 27.181, 2D 25.385, 2Darray 170.144, 3D 265.252 s.
- `opencl_cts_cl_read_write_images`: 1D 0.516, 1Dbuffer 0.686, 1Darray 3.092, 2D 2.442, 2Darray 31.361, 3D 48.059 s.
- `opencl_cts_image_streams`: 1D 41.416, 1Darray 321.377, 2D 368.425 s, plus sub-second info cases.

The 2Darray and 3D image streams stay excluded at case level in `short`, as `long` and `xlong` already do (they run about an hour each). The short budget is the emulated OpenCL CTS per-case deadline of 600 s, set by `CONFORMANCE_OPENCL_CTS_TIMEOUT_SECONDS` in `tools/conformance/src/main/scala/net/kurobako/gemstone/tools/conformance/CLI.scala:305` and documented in `conformance/README.md:212`; `scaledTimeout` raises it on hosts with fewer than 32 cores, so the four-core CI runner gave these cases 2400 s. Against the 600 s budget every image case `short` selects is now under it, worst 491.485 s (copy images, `2Darrayto2D`); the previous worst was `2Dto3D` at 609.954 s, which kept copy images out. Fill and read/write images were already back.

## 5. PTX register-declaration typing

Done. `Validation` collects the `.reg` declarations in scope for each entry, function and block, and the new `RegisterTypes` checks every register operand whose instruction type the matched syntax form or the operand type table fixes. Table 26 decides exact operands; packed and alternate instruction types accept the register declaration the type table gives them (`.f16x2` takes `.b32`, `.bf16` takes `.b16`). Tables 27 and 28 decide the data operands of `ld`, `st` and `cvt`, so a wider source is chopped and a wider destination is extended, while a narrower operand or a floating-point/integer mix the tables mark `inv` is rejected. `mul.wide` and `mad.wide` take a new `wide` row of the operand type table, which resolves the destination, and the `mad` accumulator, to twice the source width. Operands whose type the instruction prose fixes but the syntax does not name, such as the `vote` predicate or the `mbarrier` count, are left unchecked rather than guessed. `RegisterTypesSuite` covers the four rule kinds and block scoping; 15 ptxas 11.6 cases agree with its accepted and rejected examples. The execution path is unchanged because `PTXBackend` admits programs on availability only (`forms = false`).

## 6. Parked SPIR-V and NV renders

The core forms of the three areas already render: `SPIRVMachineRender.image`, `deviceEnqueue` and `tensorAddressing`,
fed by `MachineSemantics.imageForms`, `deviceForms` and `tensorForms`. The work graph forms execute and render too:
`OpTypeNodePayloadArrayAMDX` and the two string constants are read as the module loads, and
`OpAllocateNodePayloadsAMDX`, `OpEnqueueNodePayloadsAMDX`, `OpNodePayloadArrayLengthAMDX`,
`OpIsNodePayloadValidAMDX` and `OpFinishWritingNodePayloadAMDX` run on a work graph pipeline whose nodes are entry
points and whose scheduler drains enqueued payloads until none is left (`WorkGraphSemantics`, `workGraphForms`). The
bindless image and descriptor forms execute and render as well: the six NV handle conversions, the load-time
`OpSamplerImageAddressingModeNV`, the descriptor heap accesses, the sparse image forms and the QCOM box filter and
block match operations are covered by `BindlessTextureSuite`, `DescriptorHeapSuite`, `SparseImageSuite` and
`QCOMImageSuite`, and the task-sequence and blocking-pipe forms run too (`TaskSequenceSuite`, `PipeSuite`). What is
still parked in the coverage policy from that area is 16 forms in 8 rows, all graphics-stage or vendor video forms:
the colour, depth and stencil tile attachment reads, `OpImageSampleFootprintNV`, `OpImageGatherQCOM`,
`OpImageSampleWeightedQCOM`, four `OpImageBlockMatch*2QCOM` and the VME image forms. The NV tensor layout and view
forms are not parked; the only no-rendering stubs in `isa/nvidia` are `tensorText` and `valueText`, whose results
reach only fault details that the renderer does not emit. Rendering the remaining parked forms needs graphics stages
or vendor hardware semantics, and a data graph pipeline; the parked forms are listed in
`explorer/src/test/resources/coverage/policy.tsv`.

- Done: the host side of the execution graph dispatch, all three forms. `vkCreateExecutionGraphPipelinesAMDX`
  specializes each stage, links the stage modules into one VM work graph through the SPIR-V linker, and prepares every
  node; `vkGetExecutionGraphPipelineNodeIndexAMDX` and `vkGetExecutionGraphPipelineScratchSizeAMDX` answer from the
  pipeline; `vkCmdInitializeGraphScratchMemoryAMDX` accepts the scratch range and `vkCmdDispatchGraphAMDX` snapshots the
  host-side count and payload structures and dispatches each entry as a node launch with its payloads as node payload
  arguments. `vkCmdDispatchGraphIndirectAMDX` keeps the host count and stride but reads the dispatch info array and the
  payloads from device addresses when the command buffer executes, and `vkCmdDispatchGraphIndirectCountAMDX` reads the
  whole count info structure from a device address first and then does the same. The extension and its `shaderEnqueue`
  feature are advertised, and `vkGetBufferDeviceAddress` returns the host address of the bound buffer. The VM keeps one
  module per work graph: a prepared work graph stage retains every entry point, and a work graph entry takes the whole
  module's descriptor bindings so every node shares one descriptor state. `ExecutionGraphSuite` runs a linked two-node
  graph in the VM, and the Vulkan runtime test drives the host path against the execution peer that deliberately mocks
  kernel execution, so it checks the pipeline, node index, scratch size and payload launches rather than the shaders'
  own results. The scratch buffer is accepted and sized but the scheduler's payload storage is the VM's own.
- Not a goal: SPV_ARM_graph (`OpGraphARM` and six more forms, the `requires GraphARM` row of the coverage policy).
  These forms describe data graph pipelines of TOSA operators that run no shader invocations. Executing them needs a
  TOSA operator executor and VK_ARM_data_graph on the Vulkan host side, and no workload in the corpus uses them, so
  they stay NotModelled.

## 11. Cooperative-groups syscalls beyond sm_89 and PTX mode

The SASS path provides `__cuda_syscall_CGS_get_intrinsic_handle` and `__cuda_syscall_CGS_sync` (a grid-wide `GridBarrier` over the resident workgroups of a cooperative launch). Done.

- The `libcudadevrt` wrappers were rechecked on sm_80, sm_89, sm_90, sm_100 and sm_120 from the CUDA 11.8 and 13.3 conformance images. The register ABI is unchanged: the intrinsic-handle wrapper takes the scope in R4 and returns the handle in R4:R5, and the synchronise wrapper takes the handle in R4:R5 and the flags in R6 and returns the result in R4. No member loads a bank-4 pointer; each binds its syscall with a direct `CALL.ABS.NOINC` relocation, R_CUDA_ABS47_34 (0x3a) on sm_80 and sm_89 and R_CUDA_ABS55_16_34 (0x4b) on sm_90, sm_100 and sm_120. `GridSyncSuite` now runs a cooperative grid sync on sm_90 with the 0x4b relocation, so the newer binding is exercised.

PTX mode lowers `cudaCGGetIntrinsicHandle` to `Builtin.GridHandle` and `cudaCGSynchronize` to a load of its arguments, the 0 or 999 return, and the same `GridBarrier`; the `ptxVm` suite runs the conformance fixture's program on a cooperative launch and returns 999 for the zero handle. `CGS_get_size`, `CGS_get_rank` and the multi-grid scope stay unsupported, and a grid synchronisation with flag bit 0 (`cudaCGSynchronizeGrid`) faults.

## 12. OpenCL CTS time

Done. In one shard of the bounded OpenCL run the case times summed to 37646 s, of which the conversions program was 31227 s. Within conversions, 99.1 percent of the time is in cases whose source type is 4 or 8 bytes: the CTS sets `lastCase` to 2^32 elements for those and to 2^8 or 2^16 for 1- and 2-byte sources (`basic_test_conversions.cpp:696`), and with `--wimpy` a wide case still runs 33.5M elements through each of 7 call styles.

Profiling the emulator on a cluster node (server JFR plus 1 Hz `ps` sampling of the process tree) puts the CTS host code at 0.3 percent of the CPU: 24 CPU s for all four CTS client processes against 9192 CPU s in the server JVM over 1206 s. The cost is the SPIR-V interpreter running the kernels the CTS asks for.

Landed so far: a primitive direct-mapped descriptor cache in `VMMemory` (`179a7daad`) and a precomputed leaf-width table in `VMProgram` (`ac71098a2`). On one node the descriptor-memo share of server samples fell from 28.8 to 6.1 percent, `int_int` from 221.93 to 220.41 s and `char_char` from 6.84 to 5.67 s; the image cases still exceed the per-case limit.

The remaining hot spots in the conversion profile are the memory access path with its per-access `Either` and `Option` allocation (about 33 percent), invocation setup (`prepareInvocation`, `builtinValue`, about 13 percent), the RPC and storage path (about 15 percent, including a `ReentrantLock` per written stripe), and the interpreter loop itself. The image profile adds the per-texel derivation of the image level and `Operand.id`.

The per-access cost of the SPIR-V memory path was cut: descriptor arrays are allocated on first use, dense scalar leaves are walked from a per-type table, and the address index keeps two resolved runs. On sora-ci-z16, eight interleaved base/head pairs of the full conversions sweep (one case at a time, JFR on) gave `int_int` a base median of 13.42 s with an 8.5 percent spread over the eight base runs, against 10.36 s at the head: 22.8 percent faster, with every head run below every base run. `char_char` went from 1.40 to 1.36 s (2.9 percent), inside its base spread. The changes are lazy descriptor-cache arrays, scalar reads that allocate nothing on the untracked path, a per-type dense leaf table for `decode` and `writeLeaves`, and a two-entry address-run cache.

Each further change was measured on its own against that base: five interleaved pairs on sora-ci-3900x with the node to itself, JFR on, `int_int`. The storage stripe seqlock gave 17.19 s at the base (1.9 percent spread) against 16.46 s, 4.3 percent faster with every head run below every base run, and is kept; `SegmentedStorageSuite` hammers concurrent writers and readers of one stripe and checks no reader sees a half-written word. Writing builtin lanes in place gave 16.92 s against 16.68 s (1.4 percent) and hoisting the per-invocation group checks gave 18.19 s against 18.71 s (2.8 percent slower), both inside the base range, so both are dropped. The image level cache and the per-instruction sampling form are dropped too: a copy-images case is bound by socket IO and the RPC command queue (119 execution samples against 13058 native-method samples in 262 s), not by the interpreter, so an image gain cannot clear the base range.

The five image cases that hit the per-case limit no longer do: on the final head, on sora-ci-3900x with the node to itself and the default 600 s deadline, `cl_copy_images` 2Darrayto2D, 2Darrayto3D, 2Dto2Darray, 3Dto2D and 3Dto2Darray took 88 to 95 s and all passed. Their remaining time is socket IO and the RPC command queue (119 execution samples against 13058 native method samples over a 262 s image run), not the interpreter, so no further interpreter change is owed by this item.

## 13. SPIR-V interpreter speed

Closed as bounded. Three of the eight oneDNN HeCBench SYCL programs (`blas-gemmEx2`, `heun`, and `mlp`) have
smaller documented sizes that finish within 300 s. The other five still reach the 600 s case limit: `blas-fp8gemm`,
`blas-mxfp8gemm`, and `mlaDecode` accept only a repeat count, `qkv` accepts no size, and `twell` reaches the limit in
the validation of its smallest shape. With their shipped arguments the eight need about 7 times the
interpreter throughput on `mlp`, measured at 8 threads (the 300 warm-up forwards of the shipped case
take 3146 s, so its 400 forwards need about 4195 s), and more at the shipped run's one-thread-per-case
share; `heun` and the `blas-*` programs need far more. The three structural options - an allocation-free
memory access path, lock-free or optimistic mirror reads, and a different dispatch loop - are designed
in `interpreter-speed.md` with their invariants, bounds from the profile and first measurable steps. At
the profile's shares all three together are bounded by about 4.8 times, so none of them, alone or
combined, closes the gap to 600 s.

Three steps were built and measured on `heun`, interleaved base/head pairs on an exclusive node, each run
ending at the program's own device-lost failure rather than a fixed budget (details and raw intervals in
`interpreter-speed.md`): B1, maintaining each mirror census where its set changes instead of re-deriving five
of them on every unlock, is kept at 1.061 times wall time (95% [1.034, 1.087] over 20 pairs in two runs). B2, optimistic mirror reads behind a per-shard
seqlock and a published page directory, was 1.012 ([0.980, 1.045]) and reverted. A's first step, a direct
scalar load path in the SPIR-V machine, was 1.002 ([0.961, 1.044]) and reverted. The 600 s case limit stays;
the five programs without a smaller size stay red at it.


## 14. SASS NotImplemented forms

Done: every SASS row the coverage policy marks NotImplemented is either executable or carries the evidence for its cause in the policy (`explorer/src/test/resources/coverage/policy.tsv`).

Executable now:
- HMMA.884 on sm_72: ptxas 11.6 emits HMMA.884.F32.F32 for `mma.sync m8n8k4 f32.f16.f16.f32` on sm_72, and Volta Xavier shares the sm_70/sm_75 lane partitions. `TensorSuite` runs every A/B layout and both accumulator formats at sm_72.
- IMMA on sm_72: ptxas 11.6 emits IMMA.8816.S8.S8 for integer `wmma.mma.sync` on sm_72, so the VM runs it there. `TensorSuite` runs a full warp of all-ones fragments and expects 16 per element, the sm_75 result.
- R2UR.OR.FILL: FILL is the spill and restore hint, so OR.FILL updates the uniform register and ORs the predicate as R2UR.OR does. `UniformRegisterSuite` checks the same results as for R2UR.OR.

Reclassified as NotModelled from toolchain evidence:
- F2FP RS forms on sm_75 to sm_89 and the 8-bit/4-bit RS forms on sm_100/sm_103: `cvt.rs` is accepted only for `cvt.f16x2.f32` on sm_100a and sm_103a; sm_89 reports "Feature '.rs' not supported on .target 'sm_89'" and ptxas 11.6 does not know `.rs`.
- `__HIR0X150`: the disassembler has no public mnemonic for the opcode, and CUDA 13.3 lowers block-scaled `mma.sync kind::mxf8f6f4.block_scale` to QMMA, so the VM does not model this MXQMMA scale variant.

NotImplemented, with the cause recorded in the policy:
- F2FP 4-bit and 8-bit upconvert and f16/f32 to MX8 downconvert with a scale operand: no `cvt` spelling takes a scale operand, immediate or register, so the operand's meaning has no toolchain evidence.
- I2FP F16x2.U4x2 and S4x2: `cvt.rn.f16x2.u4x2` and `.u4` are unknown PTX modifiers.
- IADD.XOR and IMUL.XOR: ptxas does not fuse xor with add or multiply (it emits LOP3 with IADD3 or IMAD), and no sm_100 hardware runs in this cluster to measure the fused operand order.
- IMNMX and UIMNMX extended comparison, and UFMNMX.IS_A: the sm_120 forms write predicate outputs that ptxas leaves at their default, so their meaning is undocumented and unmeasured.
- QADD4, QFMA4 and QMUL4: their operands are packed FP8 quads selected by byte selectors, a domain the VM does not model, and ptxas exposes no PTX arithmetic on packed FP8 quads.
