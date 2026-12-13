# SPIR-V Validation

Status: V0, V1, V2, V3a, V3b, V3c, V4, V5, V6b, V7 and V8 are done. The differential harness and its triage file are committed; L0 and L1 are generated from the grammar and enforced by `Validation`, and the SPIR-V test corpus is valid against them; V2 added the type algebra and rule engine that enforce the operand rules; V3a added the L2 type rules for the arithmetic and conversion instruction classes; V3b added the L2 rules for the composite, memory and pointer instructions; V3c added the L2 rules for the group and image classes and part of GLSL.std.450, each row with a valid and a one-violation module test; V4 added the control-flow facts and the L3 rules; V5 added the L4 decoration and layout rules; V6b added the L5 OpenCL environment rules; V7 added the L6 memory model rules for memory models, scopes, memory semantics, memory operands and atomic storage classes; V8 added the rule coverage check, which walks every instruction form and operand kind of the pinned grammar and fails when one has neither a rule nor a recorded reason, and the explorer now shows the rules of extended instruction forms; most of the reasons the check records say that the operand rules are not transcribed yet, which is the work V9 tracks. A validation policy now separates the two modes: the compatible default reports broken rules as warnings and loads the module, and strict mode rejects them. Every quoted rule citation is checked at codegen against pinned copies of the SPIR-V specification, the SPV_KHR_untyped_pointers, SPV_KHR_vulkan_memory_model and SPV_KHR_subgroup_rotate extensions, GLSL.std.450 and the OpenCL SPIR-V Environment Specification. V6a covers the StandaloneSpirv VUIDs a module decides (see its row). Everything this work needs to know about the repository is in this file.

## Goal

Gemstone rejects every SPIR-V module the specification makes invalid, for the environments it runs: OpenCL compute (`Kernel`) and Vulkan (`Shader`, with `GLCompute`, `Vertex` and `Fragment` entry points). Each rejection names the rule, cites its source and points at the instruction.

spirv-val (from SPIRV-Tools) is the reference, not the oracle. It is incomplete and accepts some modules that are invalid by construction. Where Gemstone and spirv-val disagree, the specification decides, and the disagreement is recorded.

## Non-goals

- Optimisation or legalisation passes (spirv-opt).
- Pipeline state outside the module, such as descriptor set layouts against pipeline layouts, or vertex input formats.
- Extensions Gemstone does not execute. An unmodelled extension is rejected as unsupported, not validated.
- Beating spirv-val on speed. Validation runs once at load and must stay linear.

## Sources

| Source | Where | Use |
|---|---|---|
| SPIR-V grammar JSON (core, `GLSL.std.450`, `OpenCL.std`) | KhronosGroup/SPIRV-Headers; per-version copies in `.cache/conformance/opencl_spirv_headers/include/spirv/<version>/` | operand shapes, capability, extension and version requirements |
| SPIR-V specification (unified) | KhronosGroup/SPIRV-Docs at a pinned commit (the rendered unified specification); the `SPV_KHR_untyped_pointers`, `SPV_KHR_vulkan_memory_model` and `SPV_KHR_subgroup_rotate` extensions from KhronosGroup/SPIRV-Registry at a pinned commit | prose rules: types, layout, control flow, memory model |
| Vulkan "SPIR-V environment" appendix and Valid Usage IDs (VUIDs) | the Vulkan specification (KhronosGroup/Vulkan-Docs); the VUID list is published as `validusage.json` with specification builds and in the Vulkan SDK | Vulkan rules |
| OpenCL SPIR-V environment specification | registry.khronos.org/OpenCL (the `OpenCL_Env` document) | OpenCL rules |
| SPIRV-Tools validator | KhronosGroup/SPIRV-Tools, `source/val/validate_*.cpp` and its tests | cross-check for rule coverage and test cases; spirv-val, spirv-as, spirv-dis and spirv-reduce are pinned to v2026.2 and built locally |

SPIRV-Tools is pinned to v2026.2 in `References.scala`: the SHA-256 of its source archive, and of the SPIRV-Headers revision it builds against, is verified before the four tools are built into `.cache/references/spirv-tools`, and the SPIR-V tests refuse a `spirv-val` whose reported version differs from the pin. Updating means changing the version and hashes there, removing the stale `.cache/references/spirv-tools`, and re-running the differential suite so the triage file is recorded against the new validator.

## Principles

- **Generate what the grammar knows.** Operand counts, kinds and quantifiers, and the capabilities, extensions and versions every instruction, operand kind and enumerant requires, come from the grammar JSON at codegen time. They are not hand-written.
- **Prose rules are tables with provenance.** Each rule the grammar cannot express is one row in a codegen table, with the specification section it comes from and a short verbatim quote. Codegen fails if the quote is not found in the cited section. The documents are pinned by commit and SHA-256 in `References.scala`, each citation names its document, section and instruction as data, and a quote is checked against the pinned text of its own document. The PTX operand rules already work this way (`tools/codegen/src/main/scala/net/kurobako/gemstone/codegen/PTXOperandRules.scala`, checked by `GeneratePTXDomains`). A Vulkan rule also carries its VUID.
- **One engine, rules as data.** A rule is a predicate over a small set of module facts: types, decorations, definitions and uses, the dominator tree and constructs. Rules do not walk the module themselves.
- **Environment as data.** OpenCL and Vulkan differ by rule sets and parameters selected by `Validation.Environment`, never by branches through the checker.
- **No cost on execution.** Validation runs in `LoadedProgram.load` (`isa/spirv-vm/src/main/scala/net/kurobako/gemstone/isa/spirv/LoadedProgram.scala`), before the program executes. `loadUnchecked` in the same file skips it and stays as it is. Facts are built once per module. The check allocates nothing per operand unless a rule breaks: precompute rule tables in object-level `val`s, iterate with index loops, and build messages only on a violation. A first version of the operand constraint check that used nested `flatMap`/`collect` over every operand allocated about 120 MiB per OpenCL CTS benchmark run; the loop form allocates nothing.
- **Every rule is tested both ways.** Each rule has a valid module and a case whose expected set is exactly the rules a change breaks. A type relation shared by two rules makes an exact one-rule case impossible for one of them; the pair is then recorded together in one case (the dot product and matrix rules do this).

## What already exists

- `isa/spirv-asm/src/main/scala/net/kurobako/gemstone/isa/spirv/Validation.scala`: header, version and environment checks. `Validation.Issue` lists the rejections (invalid header, invalid operand, missing `Kernel` or `Shader` capability, missing entry point, missing memory model, unsupported version). `Validation.Environment` selects OpenCL compute, OpenCL library, Vulkan graphics or Vulkan compute.
- `RuleCheck.scala` (same package) with `Rule.scala`, `TypeAlgebra.scala` and `ModuleFacts.scala`: the rule engine V2 introduced. A `Rule` row carries an id, a target (an instruction operand position or an operand kind), a `Predicate` over the module facts, the environments it holds in and a citation. `ModuleFacts` builds the definition index, the resolved type of each id and the declared capabilities once per module; `TypeAlgebra` names type shapes (`Bool`, `Integer`, `Vector`, `Pointer`, ...) so predicates do not test opcode strings. The generated `RuleTable.scala` holds the 46 instruction rows and 3 operand-kind rules the earlier operand check had, cited to the SPIRV-Tools 1.4.357.0 validator functions they mirror. Some rows were relaxed to what the VM loads: integer widths of any whole number of bytes, float widths of 6, 8, 16, 32 and 64 bits, pointer vector components under `MaskedGatherScatterINTEL`.
- `tools/codegen/src/main/scala/net/kurobako/gemstone/codegen/GenerateSPIRVISA.scala` reads the core grammar and the `GLSL.std.450` and `OpenCL.std` extended instruction grammars and writes the instruction model; `SPIRVRules.scala` next to it holds the rule rows. `SPIRVSpecification.scala` reads the pinned specification documents and checks every quoted citation against the section and instruction it names, and generation fails with the rule id, the document, the section and the nearest text when one does not match.
- Coverage: `explorer/src/test/scalajvmnative/net/kurobako/gemstone/explorer/CoverageSuite.scala` walks every instruction form of every target and classifies it; exceptions are listed in `explorer/src/test/resources/coverage/policy.tsv` with a reason each. Every SPIR-V form has an executable semantic (no Mechanics or NotImplemented forms remain), so every instruction validation accepts can run.
- Corpora: the OpenCL CTS and Vulkan conformance modules under `conformance/`, the explorer examples, and the SPIR-V test fixtures in `isa/spirv-asm/src/test` and `isa/spirv-vm/src/test`.

## Architecture

The checker runs in layers. Each layer consumes the facts of the layers below it.

| Layer | Checks | Source |
|---|---|---|
| L0 structure | operand count, kind and quantifier; logical layout order (capabilities, extensions, imports, memory model, entry points, execution modes, debug, annotations, types, functions); ids defined once, forward references only where allowed | grammar JSON, specification 2.4 |
| L1 requirements | capabilities, extensions and version required by every instruction, operand kind and enumerant, with implicit declarations (capability `depends`) followed transitively | grammar JSON |
| L2 types | result and operand type rules: scalar, vector, matrix, pointer and storage class, width, signedness, component count, and relations such as "same type as Result Type" or "same component count as Operand 1" | specification prose, transcribed per instruction |
| L3 functions and control flow | block and terminator rules, dominance (definitions dominate uses, `OpPhi` parents), structured control flow (selection, loop and continue constructs, merge and back-edge rules) | specification 2.11 to 2.16 |
| L4 decorations and layout | `Block` and `BufferBlock`, `Offset`, `ArrayStride` and `MatrixStride` against std140, std430 and scalar layout, `BuiltIn` types and storage classes, interface `Location` and `Component` matching | specification, Vulkan environment appendix |
| L5 environment | Vulkan rules (allowed capabilities, storage classes, execution models and modes, VUIDs) and OpenCL rules (addressing models, `Kernel` restrictions, `OpenCL.std` use) | Vulkan environment appendix and VUIDs; OpenCL SPIR-V environment specification |
| L6 memory model | scope and memory semantics operands per instruction and environment, atomics, `Volatile`, the Vulkan memory model | specification 3.25, 3.26 and the memory model appendix |

The facts are built once per module: a type table, decoration sets per id, definition and use indexes, per-function CFG, dominator trees (O(n log n)) and the construct tree. A rule row names the instruction or operand kind it applies to, the predicate over facts, the environments it holds in, its citation and its message. A predicate the facts cannot decide (an undefined id, a non-constant value, an unmodelled type) is neither true nor false: it never breaks a rule, and it never satisfies the condition of an implication. `Issue` gains a rule id and a citation, and the explorer shows both. Type resolution follows the type graph with a budget of the module's id bound, so a malformed cyclic type graph terminates; the structural layer rejects the cycle.

Under the compatible policy a broken rule is a warning and the module loads. A forward reference the policy tolerated is still marked in the lowered program: a read of an id whose definition has not executed in the invocation faults with the id and the instruction instead of returning a zero-initialised register, and every other instruction keeps its lowered cost.

## Phases

Task classes: **H** is transcription from a written source into tables and tests, suited to a cheaper model with every diff reviewed; **S** is engine design, which needs a stronger model.

| Task | Class | Work |
|---|---|---|
| V2 (done) | S | Type algebra and the rule engine; move the existing operand constraint rows onto it. `SPIRVType` resolves each declared id, `ModuleFacts` indexes definitions, types and capabilities once per module, and `RuleCheck` interprets `RuleTable` rows (id, target, predicate, environments, citation); the 46 operand rows and 3 kind rows are migrated, each with a valid module and a one-violation module test. |
| V3a (done), V3b (done), V3c (done) | H | L2 type rules transcribed with quotes, one task per instruction class (arithmetic and conversion; composite, memory and pointer; group, image and extended instruction sets). V3a adds rows for every core arithmetic and conversion instruction in `SPIRVRulesL2Arithmetic.scala`: result and operand type shapes, component count and width relations, signedness, struct members and pointer storage classes, each citing SPIR-V 1.6 revision 8 with a verbatim quote. V3c adds rows for the group and image instructions and part of GLSL.std.450 in `SPIRVRulesL2GroupsImages.scala`, each cited to SPIR-V 1.6 or GLSL.std.450 with a verbatim quote; the rules it leaves are listed under Open questions. |
| V3b (done) | H | L2 type rules for the composite, memory and pointer instructions: `OpCompositeConstruct`, `OpCompositeExtract`, `OpCompositeInsert`, `OpVectorShuffle`, `OpLoad`, `OpStore`, `OpCopyMemory`, `OpCopyMemorySized`, `OpVariable`, the `OpAccessChain` and `OpPtrAccessChain` family, and the untyped pointer forms Gemstone decodes, in `SPIRVRulesL2CompositeMemory.scala`, each quoted from SPIR-V 1.6 or `SPV_KHR_untyped_pointers` revision 4. `Predicate` gained type relations (same type, pointee, shared pointee, vector component, storage class) and type-hierarchy walks over `SPIRVType`. |
| V4 (done) | S | L3 control flow: `ControlFlowFacts` builds each function's blocks, branch and structured successor graphs, dominator, post-dominator and structured dominator trees and back edges once per module, and `ControlFlowCheck` enforces block termination and order, SSA dominance, `OpPhi` pairs, parents, types and parent dominance, merge and continue declarations, structured exits and entries, switch header dominance and target order, structured selections for shaders, and the SPIR-V 1.6 rule that OpBranchConditional's two labels differ. Every rule cites SPIR-V 1.6 and has a valid module and a one-violation module test. The `OpSwitch` case-construct rules (fall-through order, single entry and exit) are not implemented. |
| V5 (done) | H | L4 decorations and layout: decoration applicability and mutual exclusivity from 3.2.19, the explicit layout of interface types from 2.2.2 (Offset, ArrayStride, MatrixStride, RowMajor and ColMajor, overlap, positive strides, distinct offsets, pointer-to-block strides), block nesting, and the storage classes that require explicit layout. The Vulkan std140/std430/scalar rules are V6a's. |
| V6a (partial) | S | L5 Vulkan: rule set from the environment appendix and the SPIR-V VUIDs, per Vulkan version. No row is version-dependent yet: the VU text of these rows carries no API version condition, so `VulkanRuleTable` has no version field. A version-dependent row first needs the client's Vulkan API version passed into `Validation.check`, because the module's SPIR-V version only bounds the API version from below, and neither the server nor spirv-vm has one today. `VulkanFacts` indexes entry points, execution modes, decorations (decoration groups expanded), variables and functions once per module, and `VulkanCheck` evaluates the rows in the Vulkan environments, so a broken row warns under the compatible policy and rejects under strict. The rows are data in `VulkanRules.scala` under `tools/codegen`, cited through the Citation API with the Vulkan document read from the pinned Vulkan-Headers 1.4.341 `registry/validusage.json` by VUID; the generator renders `VulkanRuleTable.scala` into the generated sources and fails when a row's quote is not in that VU text (a short quote is allowed when it is a true part of the text, and a row whose meaning depends on the whole sentence quotes all of it). The first 23 rows are the StandaloneSpirv VUIDs that apply to compute, vertex and fragment from Vulkan 1.4.341: entry point signature (04633), storage class limits and stage restrictions (04643 to 04645), forbidden execution modes (04653, 04654), variable typing and initializers (04651, 04734, 04655, 06807, 06808), image types (04657, 09638), decorations (04669, 04670, 06201, 06202, 04744, 04915, 04920) and interface variables (06673, 09658, 09659). The 142 further module-checkable VUIDs are covered in the second slice: 106 more rows are implemented and the other 36 are recorded reasons, grouped as ray tracing stages not run (04678, 04679), tile shading not exposed by the driver (08720, 08723, 08724, 10686 to 10697), physical storage buffer addressing not exposed because bufferDeviceAddress is not advertised (09557, 04708 to 04711, 06314), SPV_NV_viewport_array2 not exposed (04672 to 04674), the compute shader derivative group extensions not exposed (04684, 04778, 10151, 10152), cooperative matrix not exposed (12243, 08973), VK_KHR_shader_clock not exposed (04652), descriptor heap not exposed (11482, 11346), and 04745, which needs a dynamically uniform analysis the engine does not have. The capability and extension tables need the Vulkan registry as a codegen source, and the RuntimeSpirv rows that depend on device features, limits and pipeline state cannot be decided from the module alone. Calls through OpFunctionPointerCallINTEL are not followed when attributing storage class uses to entry points. |
| V6b (done) | H | L5 OpenCL: rule set from the OpenCL SPIR-V environment specification. `SPIRVRulesL5OpenCL.scala` adds 86 rows that apply only to the OpenCL environments: `OpEntryPoint` Execution Model and call-graph acyclicity, `OpTypeInt` Width and Signedness, `OpTypeFloat` Width, `OpTypeImage` Sampled Type, MS, Sampled and Image Format, and for every atomic instruction the Pointer storage classes and the integer Result Type and Value (32 bits, or 64 with `Int64Atomics`). Each row cites the OpenCL SPIR-V Environment Specification v3.1.2 with a verbatim quote.
| V7 (done) | S | L6 memory model rules, in `SPIRVRulesL6Memory.scala`: the declared memory model against the `VulkanMemoryModel` capability; `Scope` and `Memory Semantics` operands as 32-bit integer constants (constant under `Shader`, at most one memory order bit, no `SequentiallyConsistent` under the Vulkan model, `Device` and `QueueFamily` capabilities); the `MemoryAccess` mask bits against `NonPrivatePointer`; atomic pointer storage classes; `Coherent` and `Volatile` decorations under the Vulkan model; and the execution scope of `OpGroupNonUniform` instructions (`Subgroup`, or `Subgroup` or `Workgroup` for `OpGroupNonUniformRotateKHR`, whose rule comes from `SPV_KHR_subgroup_rotate`). `ModuleFacts` records the memory model and resolves 32-bit integer constants. |
| V8 (done) | H | Coverage check in the default test run, in the style of `CoverageSuite`: every instruction and operand kind has its rules, or a reason why none apply. The explorer shows the rules for each form. `RuleFormCoverageSuite` walks every operand of every instruction definition and every operand kind of the pinned grammar, and a reason names a class (capability, extension, grammar class, extended instruction set or operand kind category) in `rule-coverage/reasons.tsv`; a reason that excuses nothing fails too. `SPIRVRuleViewSuite` checks that each explorer form shows the rules that target it, with their citations. The check is done; the transcription is not: most reasons say the operand rules are not transcribed yet, and V9 is that remaining work. |
| V9 | H | The operand rules behind V8's not-transcribed-yet reasons, class by class, starting with the instruction classes the VMs execute. The table below sizes the classes from the coverage check. The Relational and Logical class is transcribed in `SPIRVRulesL2Relational.scala` (OpSelect, OpIsFinite, OpIsNormal, OpSignBitSet, OpLessOrGreater, OpOrdered, OpUnordered), the Bit class in `SPIRVRulesL2Bit.scala`, the Atomic class in `SPIRVRulesL2Atomic.scala`, the Composite class in `SPIRVRulesL2Composite.scala` (OpCompositeConstruct's constituent types, component total, count and minimum; OpCompositeExtract and OpCompositeInsert's Composite; OpCopyObject; OpCopyLogical's logical match; OpVectorExtractDynamic and OpVectorInsertDynamic) and the Memory class in `SPIRVRulesL2MemoryOperands.scala` (OpStore's Object, OpVariable's Initializer class, OpCopyMemory and OpCopyMemorySized's memory-operand masks and version, OpCopyMemorySized's pointer operands, OpUntypedVariableKHR's Data Type and Initializer, OpUntypedPrefetchKHR's optional operands, OpPtrEqual and OpPtrNotEqual) and the Constant-Creation class in `SPIRVRulesL2Constant.scala` (OpConstantComposite and OpSpecConstantComposite's constituent types, counts and id classes), each row with a valid and a one-violation module. The Control-Flow class is transcribed in `SPIRVRulesL2ControlFlow.scala` (OpLoopMerge's Loop Control exclusions, OpPhi's variable type, OpReturnValue's value, OpSwitch's target labels); OpSelectionMerge's Selection Control has an `opcode:` reason because the specification states no exclusion between its bits. The Function class is transcribed in `SPIRVRulesL2Function.scala` (OpFunctionCall's argument types against the callee's OpTypeFunction); OpFunction's Function Control has an `opcode:` reason for the same reason. OpBitwiseFunctionINTEL and the floating-point atomics are reserved by the specification and keep capability reasons. GLSL.std.450 is transcribed in `SPIRVRulesExtInstGlsl.scala` from the scalar-or-vector shape and type relation each entry states, with its cases in `ExtInstRuleCoverageSuite.scala`; the only operands left are IMix's, and the specification removed that instruction (Appendix A, Bug 15452), so it states no rules for them. OpenCL.std is transcribed in `SPIRVRulesExtInstOpenCL.scala` the same way (the maths, half, native, integer, i32 and pointer families share one sentence each), with its cases in the same suite; the operands left are the vector load/store, shuffle, upsample, printf argument and size_t ones, whose rules relate a literal, a mask or the addressing model to the result and so cannot be expressed as predicates over one operand.  `SPIRVRulesL2Image.scala` transcribes the image class: the image query instructions (OpImageQueryFormat, OpImageQueryOrder, OpImageQuerySize, OpImageQueryLod, OpImageQueryLevels, OpImageQuerySamples), the sampled instructions (implicit and explicit Lod, Dref and projected forms) with their result, sampled-image, coordinate type and coordinate dimension rules, fetch, gather, dref gather, read and write, the Image Operands parameters (Bias, Lod, Grad, ConstOffset, Offset, ConstOffsets, Sample, MinLod and the two texel memory scopes, located by the bits before them), and the sparse forms. `Predicate.TypeCheck` checks the type of a mask parameter or of a member of the result structure, `Predicate.MaskParameter` targets a parameter of a mask operand and `Predicate.ResultMember` targets a member of the result structure. The remaining positions the Image class reason excuses are the extended image instructions, which the extended instruction set lane covers. The core classes are transcribed in `SPIRVRulesCoreTypes.scala` (OpTypeArray Length, OpTypeFunction parameter types, OpTypeForwardPointer's pointer and storage class), `SPIRVRulesCoreAnnotations.scala` (decoration group and member decoration targets), `SPIRVRulesCoreModeSetting.scala` (entry point function and interface variables, execution mode entry points, through a new `IsEntryPoint` predicate), `SPIRVRulesCoreSmall.scala` (the derivative P operands, the geometry stream operands, OpNamedBarrierInitialize's Subgroup Count, OpConstantSampler's Param and OpTranspose's Matrix), `SPIRVRulesCoreCapabilities.scala` (the Kernel pointer relations), `SPIRVRulesCoreAddresses.scala` (OpPtrDiff's pointer operands and OpSizeOf's Pointer), `SPIRVRulesCorePipes.scala` (the pipe read, write and packet operands and OpCreatePipeFromPipeStorage's Pipe Storage), `SPIRVRulesCoreDeviceEnqueue.scala` (the enqueue and kernel query operands), `SPIRVRulesCoreSubgroupDispatch.scala` and `SPIRVRulesCoreShader.scala` (OpArrayLength, OpDPdx, OpDPdy and OpFwidth), each with a valid and a one-violation module in `CoreRuleCoverageSuite`; the remaining core operands are opaque types (pipes, reserve ids, queues, device events), function parameters, a value's producer or a structure's last member, which the type algebra does not model. |

About 14 tasks. V0 runs first, and its triage file guides every later task.

V9 sizes the remaining transcription from `RuleFormCoverageSuite`: each row is the number of uncovered operand positions a reason still excuses. A position can be behind more than one reason, so the rows do not sum to the number of uncovered positions, and the per-extension detail stays in `rule-coverage/reasons.tsv`.

| Reason class | Operand positions |
|---|---|
| capability `Kernel` | 25 |
| capability `Shader` (done) | 0 |
| capability `GroupNonUniform*` (done) | 0 |
| class Atomic (done) | 0 |
| class Memory (done) | 0 |
| class Image (done) | 0 |
| class Bit (done) | 0 |
| class Constant-Creation (done) | 0 |
| OpenCL.std operands | 46 |
| GLSL.std.450 operands | 3 |
| class Annotation | 67 |
| capability `Pipes` | 21 |
| capability `SparseResidency` | 23 |
| capability `DeviceEnqueue` | 22 |
| class Type-Declaration | 33 |
| class Mode-Setting | 17 |
| class Composite (done) | 0 |
| class Relational_and_Logical (done) | 0 |
| class Control-Flow (done) | 0 |
| capability `Addresses` | 11 |
| capability `SubgroupDispatch` | 2 |
| capability `DerivativeControl` | 6 |
| class Debug | 5 |
| class Function (done) | 0 |
| class Extension | 5 |
| capability `ImageQuery` (done) | 0 |
| capability `GeometryStreams` | 2 |
| capability `LiteralSampler` | 2 |
| capability `NamedBarrier` | 2 |
| capability `Matrix` | 1 |
| capability `PipeStorage` (done) | 0 |
| extension-only instruction classes | 1497 |

The V3a rows are transcribed from the SPIR-V 1.6 revision 8 unified specification. Some rules it states are not rows, listed here rather than guessed:

- OpBitcast: the pointer and integer pairing before and after SPIR-V 1.5, the shared storage class of two pointer types, and the bit mapping when the component counts differ. The row checks the type classes, equal total bit width and that the operand type differs from Result Type; a comparison that involves an untyped pointer is not judged, because the extension defines it by storage class only and the VM casts an untyped pointer to the same untyped pointer type.
- OpConvertPtrToU and OpConvertUToPtr: "physical pointer type" depends on the module's addressing model, which ModuleFacts does not record. The vector forms are accepted only when the module declares `MaskedGatherScatterINTEL`, the capability that enables them.
- A type the algebra does not model, such as a cooperative matrix or vector, is not judged: a rule holds for it, as it does for an undefined id, so validation never rejects what the VM executes.
- OpSDot, OpUDot, OpSUDot and their AccSat forms: the 32-bit condition on scalar inputs, the vector-only signedness conditions, and Packed Vector Format being present when the inputs are scalar.
- Where the specification says "Component Type" of a matrix Result Type, it means the scalar element for OpMatrixTimesScalar and the column type for OpOuterProduct; each row follows the sentence it quotes.

The V6b rows are transcribed from the OpenCL SPIR-V Environment Specification v3.1.2 (section 4 Validation Rules and section 2.5.1 Basic Scalar and Vector Types). Some rules it states are not rows, listed here rather than guessed:

- OpMemoryModel Addressing Model must be Physical32 or Physical64: `Validation`'s OpenCL environment requirements already reject any other addressing model in both policies.
- OpMemoryModel Memory Model must be OpenCL: the same environment requirements already check the memory model, and they deliberately accept the Vulkan memory model that OpenCL drivers emit, so a duplicate row is not added.
- OpTypeVector: supported Component Counts are 2, 3, 4, 8 or 16, exactly the set of the existing generic OpTypeVector.ComponentCount row, so no OpenCL row is added.
- OpTypeImage: Arrayed may only be 1 when Dim is 1D or 2D, and the image types of Table 1 (supported Dim, Depth and Arrayed combinations). The engine compares one operand with a fixed set or two types with each other, not two literal operands of an instruction.
- OpTypeImage: the optional Access Qualifier must be present. A rule runs on operands that are present, so it cannot require an absent optional operand.
- Image read and write instructions: an Image Operand must not include ConstOffset. Image Operands is a bitmask, and the engine has no mask-containment predicate.
- Execution Scope and Memory Scope for group, barrier and atomic instructions, and the memory-order constraints in Memory Semantics: the engine checks that a Scope or Memory Semantics operand names known enumerants, not that it is one of a required subset.
- Kernel return type (OpTypeVoid) and kernel argument types: both need the link from OpEntryPoint to its OpFunction, its parameters and their types, which the facts do not record.
- Built-in variables must be in the Input storage class: ModuleFacts records no decorations.
- The OpControlBarrier sub-group rule is about dynamic behaviour, and irreducible control flow is implementation-defined, so neither is a module rule.

The 32-bit integer rule is transcribed for the integer atomic instructions of SPIR-V 1.6. It is not applied to `OpAtomicFlagTestAndSet`, whose Result Type is boolean, or to `OpAtomicFlagClear`, which has no Result Type or Value. `OpAtomicLoad`, `OpAtomicStore` and `OpAtomicExchange` on floating-point operands are also left out: the pinned specification has no sentence about floating-point atomics (section 5 has no float atomic extension), but Clang emits them for `atomic_float` and `sycl::atomic_ref<float>` and spirv-val 2026.2 accepts them in an OpenCL 2.2 module, so the rows judge integer operands only and the difference is recorded here. `Int64Atomics` widens the integer rule to 64 bits, as section 5.2.8 says.

Sections 5.2 and 5.3 were checked for sentences that widen a section 4 rule. 5.2.8 (`cl_khr_int64_base_atomics` and `cl_khr_int64_extended_atomics`) widens the atomic width to 64 with `Int64Atomics` and is a row. 5.2.4 (`cl_khr_fp16`), 5.2.5 (`cl_khr_fp64`) and 5.3.1 (`cles_khr_int64`) add `Float16`, `Float64` and `Int64`; the width rows already accept 16, 32 and 64-bit floats and 64-bit integers. 5.2.7 (`cl_khr_gl_msaa_sharing`) says a 2D multi-sampled image may have MS equal to 1, but names no SPIR-V capability that selects it, so the MS row cannot widen on a declaration and stays at 0. 5.2.1, 5.2.2, 5.2.3, 5.2.6, 5.2.9 to 5.2.29 and the remaining extension sections say nothing that widens a V6b row: they add image operands, channel orders, kernel argument types, subgroup instruction types and capabilities, none of which a V6b row judges.

V3b covers the rules that one operand and the module's type declarations decide. These rules of the same instructions need facts the engine does not have yet and are not transcribed: `OpCompositeConstruct`'s constituent types, vector component totals and constituent counts; `OpVariable`'s initializer id class; `OpCopyMemorySized`'s pointer operands; `OpUntypedVariableKHR`'s Data Type and Initializer rules, because the engine cannot target an optional operand that shifts the positions after it; `OpUntypedArrayLengthKHR`'s Block structure; and `OpUntypedPrefetchKHR`'s optional operand constants and all-or-none rule. Access chain index sign rules are universal rules, and memory operand rules are L6.

One rule is ambiguous in SPIR-V 1.6 and is left to triage rather than guessed. The `OpAccessChain` sentence "Each index in Indexes must have a scalar integer type is treated as signed if indexing into a structure, must be an OpConstant whose value is in bounds for selecting a member if indexing into a vector, array, or matrix, with the result type being a logical pointer type, behavior is undefined if not in bounds" is ungrammatical, and it does not say which composite kind requires a constant index. V3b checks only that no index remains after a non-composite type; the constant-in-bounds part is unenforced.

The same kind of ambiguity surrounds "the same type": the specification does not say whether two identical type declarations with different ids are one type. V3b accepts both the same id and the same resolved `SPIRVType`, so a module that declares an identical type twice is accepted where SPIRV-Tools rejects it.
The V7 rows come from the same specification and from SPV_KHR_vulkan_memory_model (revision 4). Some rules they state are not rows, listed here rather than guessed:

- OpCopyMemory and OpCopyMemorySized carry two Memory Operands masks with the same operand name, which the rule generator cannot address; their scope operands and the MakePointerAvailable/MakePointerVisible split between Target and Source are not rows.
- The Uniform storage class is accepted for atomic pointers without checking the BufferBlock decoration the specification requires with it, because ModuleFacts does not index decorations.
- Scope and Memory Semantics ids embedded in a MemoryAccess mask (the scope of MakePointerAvailable and MakePointerVisible) are words of the mask operand rather than separate operands, so the scope rows do not see them.
- The Aligned memory operand's alignment is a parameter of the mask operand, so its power-of-two requirement is not a row.
- The aliasing rules of section 2.18 (Restrict against Aliased, RestrictPointer against AliasedPointer) are decoration rules and belong to V5.
- AtomicCounterMemory: the Memory Semantics table names AtomicStorage as its enabling capability, but glslang emits the bit (memoryBarrier() has semantics 3400) in Shader modules without it and spirv-val accepts them, so the capability is not required. The question of enforcing it is with the user.
- OpConstantNull is rejected for Scope and Memory Semantics under Shader although spirv-val treats it as a constant: section 2.16.2 says the id must be an OpConstant.

## Checks for every task

- Build with sbt 2 through the running server (`sbt --client`). The modules are `spirvAsm` (`isa/spirv-asm`), `spirvVm` (`isa/spirv-vm`), `explorer` and `codegen` (`tools/codegen`). Regenerate checked-in sources with `sbt --client codegen`.
- Run tests with `testOnly *` (for example `sbt --client "spirvAsm/testOnly *"`). Plain `test` runs only tests whose inputs changed.
- `Test/compile` for the whole build, `scalafmtCheckAll`, and `<module>/scalafix --check` on the modules touched (generated code under `src/generated` has known findings; only hand-written files must be clean).
- `MethodSizeSuite` (in `isa/spirv-vm` tests) keeps hot methods under the JIT inlining size limit; split large methods per form if it fails.
- Never change an existing test's expectation without a triage row that shows the old expectation was wrong.

## Validation of the validator

- Per rule: a valid module and a one-violation module, both committed as tests.
- Differential: every disagreement with spirv-val is triaged before a task is accepted. Disagreements where spirv-val misses a rule become committed tests with the citation.
- Corpora: every module the conformance runner executes must still load unless a triage row shows it is invalid.
- Performance: the SPIR-V benchmark cases (`tools/benchmarks`; `BenchmarkRunner run spirv-execution`, `opencl-cts-async-copy`, `spirv-cooperative-matrix`, `spirv-image-sampling`) record JFR by default. Compare total allocated bytes (`jdk.ThreadAllocationStatistics`) and CPU execution samples against the build before the change, in alternating base and new runs; neither may grow. The execute path does not change.

## Foreign corpus check

The differential covers only instructions that occur in our corpus, so a rule for an instruction outside it was tested with a module written to fit the rule. This check validates the rules against modules that other projects' own tests expect to be valid.

Sources, all pinned: SPIRV-Tools 2026.2 `test/val/*.cpp` (the module text of every test that expects `SPV_SUCCESS`), SPIRV-LLVM-Translator v23.1.0 (`.spvasm` tests whose RUN lines assemble with `spirv-as` and then run `spirv-val`), and LLVM 23.1.0 `llvm/test/CodeGen/SPIRV` (every RUN line that pipes `llc` output to `spirv-val`).

To repeat it:

1. Unpack each source into its own scratch directory and read it as data with `python3 -I`.
2. For each positive test, evaluate the module text the test passes to `CompileSuccessfully` (SPIRV-Tools), or run the test's own `spirv-as` or `llc` command with the pinned tool (translator, LLVM).
3. Assemble with the pinned `spirv-as` for the environment the test names, and keep only the modules the pinned `spirv-val` accepts for the validation environment the test names.
4. Decode each kept module, infer the environment with `Validation.environment`, and run `Validation.check(module, environment, Validation.Policy.Strict)`. Every rejection is a finding; group findings by rule id and keep the smallest module of each group.
5. For each group, decide from the cited specification text whether the rule or spirv-val is wrong: correct the rule and add the smallest module as a valid case to its suite when the rule is wrong, or add a triage row when spirv-val is lax. Modules that need an extension Gemstone does not model are counted apart.

The 2026-12-13 run used 1941 modules (753 SPIRV-Tools, 70 translator, 1118 LLVM), none committed. It found nine groups of rules that rejected valid modules, which are fixed; with the fixes 1285 modules load and 643 are rejected, 309 of which spirv-val accepts for the same environment. The remaining groups are in the triage file.

## Risks

- **Strictness against practice.** Drivers and spirv-val accept some invalid modules, and some CTS or application modules may depend on that. A strict default could reject modules that run elsewhere. Mitigation: each rule row records whether spirv-val enforces it, and the triage file shows what would be rejected before a rule ships.
- **Specification ambiguity.** Some prose is unclear or changes between versions. Rows cite the version, and ambiguous rules are listed rather than guessed.
- **Transcription errors.** The quote check at codegen catches misquotes, not misreadings. The one-violation tests and the differential harness catch most misreadings.
- **Size of the Vulkan rule set.** The VUID list is large. V6a starts from the VUIDs that apply to compute and the vertex and fragment stages Gemstone runs. The first cut implements 23 of the 535 StandaloneSpirv and RuntimeSpirv rows of Vulkan 1.4.341; the corpus differential showed no new rejection and 12 fewer disagreements with spirv-val, so later cuts add rows without changing the engine.

## Open questions

- When the specification and spirv-val disagree and the module runs on drivers: reject (strict), or report as a warning (compatible)? Decided on 2026-12-11: under the compatible default every rule violation is a warning and the module loads, and strict checking (`GEMSTONE_CHECKS=strict`, `--checks strict`) rejects every violation. `Validation.check` takes the policy; the header, version and capability/memory-model checks stay errors in both modes, and a kernel module's missing entry point is a warning under the compatible policy (a module declaring `Linkage` needs none) and an error under strict. The default is not derived from the rule rows' spirv-val field, which stays triage information: of the ten corpus modules drivers run that V1 rejected, spirv-val 2026.2 rejects eight (one forward reference, four `ArbitraryPrecisionIntegersALTERA` capability modules, three `NoSignedWrap` decorations) and accepts the two simpleVulkan `vert.spv` modules (`ClipDistance`/`CullDistance` member decorations). A corpus module that both reject is triaged as `invalid`, and the compatible campaign accepts all 233.
- Which SPIR-V versions (1.0 to 1.6) and Vulkan versions (1.0 to 1.4) are in scope, and which extensions beyond those Gemstone executes?
- Should validation also run as a standalone tool (a CLI next to the explorer) for modules Gemstone cannot execute?
- V3c remaining rules, listed rather than guessed because the engine cannot express them yet:
  - the image-operand mask parameters (Lod, Grad, Bias and the rest) type rules live in the Image Operands section, not per instruction, and the engine cannot target the parameters of a parametric operand kind;
  - version-dependent clauses: `OpSampledImage` and `OpTypeSampledImage` forbid Dim Buffer only from SPIR-V 1.6, and a rule has no version condition yet;
  - environment-dependent clauses: `OpImageSampleExplicitLod` and `OpImageRead` require a floating-point Coordinate unless Kernel is declared;
  - relations between a result's component count and an image's Dim (`OpImageQuerySize`, `OpImageQuerySizeLod`), and Dim sets that depend on the result shape;
  - the two-member struct result types of the sparse image instructions;
  - pointer-field rules for the InterpolateAt* instructions (pointer to Input of 32-bit float);
  - spirv-val requires 32-bit image coordinates, which `OpImageTexelPointer`'s text does not state, so the width is recorded as a spirv-val-only rule rather than enforced;
  - Image Format against declared capabilities (StorageImageReadWithoutFormat, StorageImageWriteWithoutFormat, Kernel);
  - `OpSampledImage` compares the Image Type of Result Type with the type of an operand, including the Depth exception when the client API ignores Depth;
  - GLSL.std.450 matrix rules (square matrix, component type of the columns), Length and Distance result types, Modf and Frexp pointer parameters, and the ModfStruct and FrexpStruct result structs;
  - GLSL.std.450 Cross's three-component rule: GLSLStd450Suite executes Cross on four-component vectors, which the specification forbids, so the rule needs a decision on that test first;
  - OpenCL.std operand rules (pointer-to-type and vector(2,3,4,8,16) shapes) are not transcribed yet;
  - `OpSubgroup*KHR` instructions are "Reserved." in the unified specification, so it states no type rules for them, and their extension specifications were not consulted.
