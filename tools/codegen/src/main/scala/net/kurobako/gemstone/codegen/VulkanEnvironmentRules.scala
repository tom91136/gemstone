package net.kurobako.gemstone.codegen

object VulkanEnvironmentRules {
  import VulkanRules.Predicate
  import VulkanRules.Rule

  private val vulkan = Vector("VulkanCompute", "VulkanGraphics")

  private def rule(vuid: String, predicate: Predicate, quote: String): Rule =
    Rule(vuid, predicate, vulkan, SPIRVRules.Citation.quoted(SPIRVRules.Document.Vulkan, "", vuid, quote))

  private val workgroupModels = Vector("TaskEXT", "MeshEXT", "TessellationControl", "GLCompute")

  val builtIns: Vector[String] = Vector(
    "BaryCoordKHR",
    "BaryCoordNoPerspAMD",
    "BaryCoordNoPerspCentroidAMD",
    "BaryCoordNoPerspKHR",
    "BaryCoordNoPerspSampleAMD",
    "BaryCoordPullModelAMD",
    "BaryCoordSmoothAMD",
    "BaryCoordSmoothCentroidAMD",
    "BaryCoordSmoothSampleAMD",
    "BaseInstance",
    "BaseVertex",
    "ClipDistance",
    "ClipDistancePerViewNV",
    "ClusterIDNV",
    "CoreCountARM",
    "CoreIDARM",
    "CoreMaxIDARM",
    "CullDistance",
    "CullDistancePerViewNV",
    "CullMaskKHR",
    "CullPrimitiveEXT",
    "CurrentRayTimeNV",
    "DeviceIndex",
    "DrawIndex",
    "FragCoord",
    "FragDepth",
    "FragInvocationCountEXT",
    "FragSizeEXT",
    "FragStencilRefEXT",
    "FrontFacing",
    "FullyCoveredEXT",
    "GlobalInvocationId",
    "HelperInvocation",
    "HitIsLSSNV",
    "HitIsSphereNV",
    "HitKindKHR",
    "HitLSSPositionsNV",
    "HitLSSRadiiNV",
    "HitSpherePositionNV",
    "HitSphereRadiusNV",
    "HitTNV",
    "HitTriangleVertexPositionsKHR",
    "IncomingRayFlagsKHR",
    "InstanceCustomIndexKHR",
    "InstanceId",
    "InstanceIndex",
    "InvocationId",
    "LaunchIdKHR",
    "LaunchSizeKHR",
    "Layer",
    "LayerPerViewNV",
    "LocalInvocationId",
    "LocalInvocationIndex",
    "MeshViewCountNV",
    "MeshViewIndicesNV",
    "NumSubgroups",
    "NumWorkgroups",
    "ObjectRayDirectionKHR",
    "ObjectRayOriginKHR",
    "ObjectToWorldKHR",
    "PatchVertices",
    "PointCoord",
    "PointSize",
    "Position",
    "PositionPerViewNV",
    "PrimitiveCountNV",
    "PrimitiveId",
    "PrimitiveIndicesNV",
    "PrimitiveLineIndicesEXT",
    "PrimitivePointIndicesEXT",
    "PrimitiveShadingRateKHR",
    "PrimitiveTriangleIndicesEXT",
    "RayGeometryIndexKHR",
    "RayTmaxKHR",
    "RayTminKHR",
    "SampleId",
    "SampleMask",
    "SamplePosition",
    "ShaderIndexAMDX",
    "ShadingRateKHR",
    "SMCountNV",
    "SMIDNV",
    "SubgroupEqMask",
    "SubgroupGeMask",
    "SubgroupGtMask",
    "SubgroupId",
    "SubgroupLeMask",
    "SubgroupLocalInvocationId",
    "SubgroupLtMask",
    "SubgroupSize",
    "TaskCountNV",
    "TessCoord",
    "TessLevelInner",
    "TessLevelOuter",
    "TileApronSizeQCOM",
    "TileDimensionQCOM",
    "TileOffsetQCOM",
    "VertexIndex",
    "ViewIndex",
    "ViewportIndex",
    "ViewportMaskNV",
    "ViewportMaskPerViewNV",
    "WarpIDARM",
    "WarpIDNV",
    "WarpMaxIDARM",
    "WarpsPerSMNV",
    "WorkgroupId",
    "WorkgroupSize",
    "WorldRayDirectionKHR",
    "WorldRayOriginKHR",
    "WorldToObjectKHR"
  )

  private val barrierModels = Vector(
    "RayGenerationKHR",
    "IntersectionKHR",
    "AnyHitKHR",
    "ClosestHitKHR",
    "MissKHR",
    "Fragment",
    "Vertex",
    "TessellationEvaluation",
    "Geometry"
  )

  val rules: Vector[Rule] = Vector(
    rule(
      "VUID-StandaloneSpirv-None-04634",
      Predicate.EntryPointCallGraphAcyclic,
      "The static function-call graph for an entry point must not contain cycles; that is, static recursion is not allowed"
    ),
    rule(
      "VUID-StandaloneSpirv-None-04635",
      Predicate.AddressingModelAllowed(Vector("Logical", "PhysicalStorageBuffer64")),
      "The Logical or PhysicalStorageBuffer64 addressing model must be selected"
    ),
    rule(
      "VUID-StandaloneSpirv-None-04636",
      Predicate.ScopeLimited("Execution", Vector("Workgroup", "Subgroup")),
      "Scope for execution must be limited to Workgroup or Subgroup"
    ),
    rule(
      "VUID-StandaloneSpirv-None-04637",
      Predicate.ScopeWorkgroupModels("Execution", workgroupModels),
      "If the Scope for execution is Workgroup, then it must only be used in the task, mesh, tessellation control, or compute Execution Model"
    ),
    rule(
      "VUID-StandaloneSpirv-None-04638",
      Predicate.ScopeLimited(
        "Memory",
        Vector("Device", "QueueFamily", "Workgroup", "ShaderCallKHR", "Subgroup", "Invocation")
      ),
      "Scope for memory must be limited to Device, QueueFamily, Workgroup, ShaderCallKHR, Subgroup, or Invocation"
    ),
    rule(
      "VUID-StandaloneSpirv-None-07321",
      Predicate.ScopeWorkgroupModels("Memory", workgroupModels),
      "If the Scope for memory is Workgroup, then it must only be used in the task, mesh, tessellation control, or compute Execution Model"
    ),
    rule(
      "VUID-StandaloneSpirv-None-04641",
      Predicate.MemoryScopeInvocationRelaxed,
      "If the Scope for memory is Invocation, then MemorySemantics must use Relaxed memory order"
    ),
    rule(
      "VUID-StandaloneSpirv-None-04642",
      Predicate.ScopeLimited("Group", Vector("Subgroup")),
      "Scope for group operations must be limited to Subgroup"
    ),
    rule(
      "VUID-StandaloneSpirv-SubgroupVoteKHR-07951",
      Predicate.SubgroupVoteMemoryScope,
      "If none of the SubgroupVoteKHR, GroupNonUniform, or SubgroupBallotKHR capabilities are declared, Scope for memory must not be Subgroup"
    ),
    rule(
      "VUID-StandaloneSpirv-OpControlBarrier-04682",
      Predicate.BarrierExecutionScopeSubgroup(barrierModels),
      "If OpControlBarrier is used in ray generation, intersection, any-hit, closest hit, miss, fragment, vertex, tessellation evaluation, or geometry shaders, the execution Scope must be Subgroup"
    ),
    rule(
      "VUID-StandaloneSpirv-None-10685",
      Predicate.ComputeLocalSizeRequired,
      "Either a TileShadingRateQCOM, LocalSize, or LocalSizeId Execution Mode, or an object decorated with the WorkgroupSize decoration must be specified for each entry point with a task, mesh, or compute Execution Model"
    ),
    rule(
      "VUID-StandaloneSpirv-OpEntryPoint-06674",
      Predicate.StaticPushConstantUnique,
      "Each OpEntryPoint must not statically use more than one variable in the PushConstant Storage Class"
    ),
    rule(
      "VUID-StandaloneSpirv-MemorySemantics-10865",
      Predicate.MemoryOrderAtMostOne,
      "MemorySemantics must have at most one non-relaxed memory order bit set (Acquire, Release, or AcquireRelease)"
    ),
    rule(
      "VUID-StandaloneSpirv-MemorySemantics-10866",
      Predicate.NoSequentiallyConsistent,
      "MemorySemantics with SequentiallyConsistent memory order must not be used in the Vulkan API"
    ),
    rule(
      "VUID-StandaloneSpirv-MemorySemantics-10867",
      Predicate.AtomicStoreNoAcquire,
      "MemorySemantics must not use Acquire or AcquireRelease memory order with OpAtomicStore"
    ),
    rule(
      "VUID-StandaloneSpirv-MemorySemantics-10868",
      Predicate.AtomicLoadNoRelease,
      "MemorySemantics must not use Release or AcquireRelease memory order with OpAtomicLoad"
    ),
    rule(
      "VUID-StandaloneSpirv-MemorySemantics-10869",
      Predicate.MemoryBarrierNotRelaxed,
      "MemorySemantics must not use Relaxed memory order with OpMemoryBarrier"
    ),
    rule(
      "VUID-StandaloneSpirv-MemorySemantics-10870",
      Predicate.OrderRequiresStorageBits,
      "MemorySemantics with a non-relaxed memory order (Acquire, Release, or AcquireRelease) must have at least one Vulkan-supported storage class semantics bit set (UniformMemory, WorkgroupMemory, ImageMemory, or OutputMemory)"
    ),
    rule(
      "VUID-StandaloneSpirv-MemorySemantics-10871",
      Predicate.StorageBitsRequireOrder,
      "MemorySemantics with at least one Vulkan-supported storage class semantics bit set (UniformMemory, WorkgroupMemory, ImageMemory, or OutputMemory) must use a non-relaxed memory order (Acquire, Release, or AcquireRelease)"
    ),
    rule(
      "VUID-StandaloneSpirv-MemorySemantics-10872",
      Predicate.MakeAvailableRelease,
      "MemorySemantics with MakeAvailable bit set must use Release or AcquireRelease memory order"
    ),
    rule(
      "VUID-StandaloneSpirv-MemorySemantics-10873",
      Predicate.MakeVisibleAcquire,
      "MemorySemantics with MakeVisible bit set must use Acquire or AcquireRelease memory order"
    ),
    rule(
      "VUID-StandaloneSpirv-MemorySemantics-10874",
      Predicate.BarrierNoVolatile,
      "MemorySemantics with Volatile bit set must not be used with barrier instructions (OpControlBarrier or OpMemoryBarrier)"
    ),
    rule(
      "VUID-StandaloneSpirv-UnequalMemorySemantics-10875",
      Predicate.CompareExchangeUnequalNoRelease,
      "UnequalMemorySemantics of OpAtomicCompareExchange must not use Release or AcquireRelease memory order"
    ),
    rule(
      "VUID-StandaloneSpirv-UnequalMemorySemantics-10876",
      Predicate.CompareExchangeUnequalStronger,
      "UnequalMemorySemantics of OpAtomicCompareExchange must not use a stronger memory order than the corresponding EqualMemorySemantics"
    ),
    rule(
      "VUID-StandaloneSpirv-UnequalMemorySemantics-10877",
      Predicate.CompareExchangeUnequalStorage,
      "UnequalMemorySemantics of OpAtomicCompareExchange must not have any Vulkan-supported storage class semantics bit set (UniformMemory, WorkgroupMemory, ImageMemory, or OutputMemory) unless this bit is also set in the corresponding EqualMemorySemantics"
    ),
    rule(
      "VUID-StandaloneSpirv-UnequalMemorySemantics-10878",
      Predicate.CompareExchangeUnequalMakeVisible,
      "UnequalMemorySemantics of OpAtomicCompareExchange must not have MakeVisible bit set unless this bit is also set in the corresponding EqualMemorySemantics"
    ),
    rule(
      "VUID-StandaloneSpirv-UnequalMemorySemantics-10879",
      Predicate.CompareExchangeUnequalVolatile,
      "UnequalMemorySemantics of OpAtomicCompareExchange must have Volatile bit set if and only if this bit is also set in the corresponding EqualMemorySemantics"
    ),
    rule(
      "VUID-StandaloneSpirv-PushConstant-06675",
      Predicate.StorageBlockStruct(Vector("PushConstant", "StorageBuffer"), Vector("Block")),
      "Any variable in the PushConstant or StorageBuffer storage class must be decorated as Block"
    ),
    rule(
      "VUID-StandaloneSpirv-Uniform-06676",
      Predicate.StorageBlockStruct(Vector("Uniform"), Vector("Block", "BufferBlock")),
      "Any variable in the Uniform Storage Class must be decorated as Block or BufferBlock"
    ),
    rule(
      "VUID-StandaloneSpirv-UniformConstant-06677",
      Predicate.DescriptorDecorated(Vector("UniformConstant", "StorageBuffer", "Uniform")),
      "Any variable in the UniformConstant, StorageBuffer, or Uniform Storage Class must be decorated with DescriptorSet, Binding, or BuiltIn with SamplerHeapEXT or ResourceHeapEXT"
    ),
    rule(
      "VUID-StandaloneSpirv-InputAttachmentIndex-06678",
      Predicate.InputAttachmentStorageClass,
      "Variables decorated with InputAttachmentIndex must be in the UniformConstant Storage Class"
    ),
    rule(
      "VUID-StandaloneSpirv-DescriptorSet-06491",
      Predicate.DescriptorStorageCorrespondence,
      "If a variable is decorated by DescriptorSet or Binding, the Storage Class must correspond to an entry in Shader Resource and Storage Class Correspondence"
    ),
    rule(
      "VUID-StandaloneSpirv-Input-07290",
      Predicate.BoolInterfaceBuiltIn,
      "Variables with a Storage Class of Input or Output and a type of OpTypeBool must be decorated with the BuiltIn decoration"
    ),
    rule(
      "VUID-StandaloneSpirv-OpUntypedVariableKHR-11167",
      Predicate.UntypedVariableDataType,
      "Any OpUntypedVariableKHR with a Storage Class other than UniformConstant must have a Data Type operand specified"
    ),
    rule(
      "VUID-StandaloneSpirv-OpUntypedVariableKHR-11347",
      Predicate.UntypedUniformConstantHeap,
      "Any OpUntypedVariableKHR in the UniformConstant storage class without a Data Type must be decorated with SamplerHeapEXT or ResourceHeapEXT"
    ),
    rule(
      "VUID-StandaloneSpirv-OpTypeFloat-10370",
      Predicate.FloatEncodingInterface(Vector("BFloat16KHR")),
      "Variables with a type of OpTypeFloat and an encoding of BFloat16KHR must not be declared with a Storage Class of Input or Output"
    ),
    rule(
      "VUID-StandaloneSpirv-OpTypeFloat-10823",
      Predicate.FloatEncodingInterface(Vector("Float8E4M3EXT", "Float8E5M2EXT")),
      "Variables with a type of OpTypeFloat and an encoding of Float8E4M3EXT or Float8E5M2EXT must not be declared with a Storage Class of Input or Output"
    ),
    rule(
      "VUID-StandaloneSpirv-Result-11336",
      Predicate.LoadDescriptorDecorated("Sampler"),
      "If the Result Type operand of OpLoad is OpTypeSampler, Pointer must be derived from a variable decorated with Binding and DescriptorSet, or decorated with BuiltIn and SamplerHeapEXT"
    ),
    rule(
      "VUID-StandaloneSpirv-Result-11337",
      Predicate.LoadDescriptorDecorated("Image"),
      "If the Result Type operand of OpLoad is OpTypeImage, Pointer must be derived from a variable decorated with Binding and DescriptorSet, or decorated with BuiltIn and ResourceHeapEXT"
    ),
    rule(
      "VUID-StandaloneSpirv-Result-11339",
      Predicate.LoadDescriptorDecorated("AccelerationStructure"),
      "If the Result Type operand of OpLoad is OpTypeAccelerationStructureKHR, and Pointer is not in the Private or Function Storage Class, Pointer must be derived from a variable decorated with Binding and DescriptorSet, or decorated with BuiltIn and ResourceHeapEXT"
    ),
    rule(
      "VUID-StandaloneSpirv-OpTypeUntypedPointerKHR-11417",
      Predicate.UntypedPointerStorage(
        Vector(
          "Image",
          "UniformConstant",
          "Workgroup",
          "StorageBuffer",
          "Uniform",
          "PushConstant",
          "PhysicalStorageBuffer"
        )
      ),
      "The Storage Class of OpTypeUntypedPointerKHR must be Image, UniformConstant,Workgroup, StorageBuffer, Uniform, PushConstant, or PhysicalStorageBuffer"
    ),
    rule(
      "VUID-StandaloneSpirv-OpTypeImage-06924",
      Predicate.StoreOpaqueObject,
      "Objects of types OpTypeImage, OpTypeSampler, OpTypeSampledImage, OpTypeAccelerationStructureKHR, OpTypeTensorARM, and arrays of these types must not be stored to or modified"
    ),
    rule(
      "VUID-StandaloneSpirv-Uniform-06925",
      Predicate.StoreUniformBlock,
      "Any variable in the Uniform Storage Class decorated as Block must not be stored to or modified"
    ),
    rule(
      "VUID-StandaloneSpirv-OpTypeRuntimeArray-04680",
      Predicate.RuntimeArrayInstantiation,
      "OpTypeRuntimeArray must only be instantiated by a variable as"
    ),
    rule(
      "VUID-StandaloneSpirv-OpArrayLength-11805",
      Predicate.ArrayLengthUniformBlock,
      "OpArrayLength and OpUntypedArrayLengthKHR must not be used with an OpTypeRuntimeArray that is the last member of a Block-decorated OpTypeStruct in the Uniform storage Storage Class"
    ),
    rule(
      "VUID-StandaloneSpirv-None-04667",
      Predicate.StructOpaque,
      "If the DescriptorHeapEXT capability is not declared, structure types must not contain opaque types"
    ),
    rule(
      "VUID-StandaloneSpirv-None-04686",
      Predicate.AtomicPointerStorage(
        Vector("Uniform", "Workgroup", "Image", "StorageBuffer", "PhysicalStorageBuffer", "TaskPayloadWorkgroupEXT")
      ),
      "The Pointer operand of all atomic instructions must have a Storage Class limited to Uniform, Workgroup, Image, StorageBuffer, PhysicalStorageBuffer, or TaskPayloadWorkgroupEXT"
    ),
    rule(
      "VUID-StandaloneSpirv-Base-07650",
      Predicate.PtrAccessChainStorage(Vector("Workgroup", "StorageBuffer", "PhysicalStorageBuffer")),
      "The Base operand of OpPtrAccessChain or OpUntypedPtrAccessChainKHR must have a storage class of Workgroup, StorageBuffer, or PhysicalStorageBuffer"
    ),
    rule(
      "VUID-StandaloneSpirv-Base-07651",
      Predicate.PtrAccessChainCapability("Workgroup", Vector("VariablePointers")),
      "If the Base operand of OpPtrAccessChain or OpUntypedPtrAccessChainKHR has a Workgroup Storage Class, then the VariablePointers capability must be declared"
    ),
    rule(
      "VUID-StandaloneSpirv-Base-07652",
      Predicate.PtrAccessChainCapability("StorageBuffer", Vector("VariablePointers", "VariablePointersStorageBuffer")),
      "If the Base operand of OpPtrAccessChain or OpUntypedPtrAccessChainKHR has a StorageBuffer Storage Class, then the VariablePointers or VariablePointersStorageBuffer capability must be declared"
    ),
    rule(
      "VUID-StandaloneSpirv-OpTypeImage-04656",
      Predicate.ImageSampledType,
      "must declare a scalar 32-bit float, 64-bit integer, or 32-bit integer type for the"
    ),
    rule(
      "VUID-StandaloneSpirv-OpTypeSampledImage-06671",
      Predicate.SampledImageSampled,
      "OpTypeSampledImage must have a OpTypeImage with a \u201cSampled\u201d operand of 1 (sampled image)"
    ),
    rule(
      "VUID-StandaloneSpirv-Image-04965",
      Predicate.ImageFormatMatch,
      "The SPIR-V Type of the Image Format operand of an OpTypeImage must match the Sampled Type, as defined in Image Format and Type Matching"
    ),
    rule(
      "VUID-StandaloneSpirv-OpImageTexelPointer-04658",
      Predicate.TexelPointerAtomicFormat(untyped = false),
      "If an OpImageTexelPointer is used in an atomic operation, the image type of the image parameter to OpImageTexelPointer must have an image format of R64i, R64ui, R32f, R32i, or R32ui"
    ),
    rule(
      "VUID-StandaloneSpirv-OpUntypedImageTexelPointerEXT-11416",
      Predicate.TexelPointerAtomicFormat(untyped = true),
      "If an OpUntypedImageTexelPointerEXT instruction is used in an atomic operation, the image type operand must have an image format of R64i, R64ui, R32f, R32i, or R32ui"
    ),
    rule(
      "VUID-StandaloneSpirv-OpImageQuerySizeLod-04659",
      Predicate.ImageQuerySampled,
      "OpImageQuerySizeLod, OpImageQueryLod, and OpImageQueryLevels must only consume an \u201cImage\u201d operand whose type has its \u201cSampled\u201d operand set to 1"
    ),
    rule(
      "VUID-StandaloneSpirv-OpTypeImage-06214",
      Predicate.SubpassDataShape,
      "An OpTypeImage with a \u201cDim\u201d operand of SubpassData must have an \u201cArrayed\u201d operand of 0 (non-arrayed) and a \u201cSampled\u201d operand of 2 (storage image)"
    ),
    rule(
      "VUID-StandaloneSpirv-SubpassData-04660",
      Predicate.SubpassDataCoordinates,
      "coordinates used for a SubpassData must be the"
    ),
    rule(
      "VUID-StandaloneSpirv-Offset-04865",
      Predicate.ImageOffsetSampled,
      "Any image instruction which uses an Offset, ConstOffset, or ConstOffsets image operand, must only consume a \u201cSampled Image\u201d operand whose type has its \u201cSampled\u201d operand set to 1"
    ),
    rule(
      "VUID-StandaloneSpirv-OpImageGather-04664",
      Predicate.ImageGatherComponentConstant,
      "The \u201cComponent\u201d operand of OpImageGather, and OpImageSparseGather must be the"
    ),
    rule(
      "VUID-StandaloneSpirv-OpImage-04777",
      Predicate.ImageDrefNot3D,
      "OpImage*Dref* instructions must not consume an image whose Dim is 3D"
    ),
    rule(
      "VUID-StandaloneSpirv-Result-04780",
      Predicate.ImageReadResultVector,
      "The Result Type operand of any OpImageRead or OpImageSparseRead instruction must be a vector of four components"
    ),
    rule(
      "VUID-StandaloneSpirv-Location-06672",
      Predicate.DecorationStorageClass(
        Vector("Location", "Component"),
        Vector(
          "Input",
          "Output",
          "RayPayloadKHR",
          "IncomingRayPayloadKHR",
          "HitAttributeKHR",
          "HitObjectAttributeNV",
          "CallableDataKHR",
          "IncomingCallableDataKHR",
          "ShaderRecordBufferKHR"
        )
      ),
      "The Location or Component decorations must only be used with the Input, Output, RayPayloadKHR, IncomingRayPayloadKHR, HitAttributeKHR, HitObjectAttributeNV, CallableDataKHR, IncomingCallableDataKHR, or ShaderRecordBufferKHR storage classes"
    ),
    rule(
      "VUID-StandaloneSpirv-Location-04916",
      Predicate.LocationRequiredNonStruct,
      "The Location decorations must be used on user-defined variables"
    ),
    rule(
      "VUID-StandaloneSpirv-Location-04917",
      Predicate.LocationRequiredStruct,
      "If a user-defined variable is not a pointer to a Block decorated OpTypeStruct, then the variable must have a Location decoration"
    ),
    rule(
      "VUID-StandaloneSpirv-Location-04918",
      Predicate.MemberLocationForbidden,
      "If a user-defined variable has a Location decoration, and the variable is a pointer to a OpTypeStruct, then the members of that structure must not have Location decorations"
    ),
    rule(
      "VUID-StandaloneSpirv-Location-04919",
      Predicate.MemberLocationRequired,
      "If a user-defined variable does not have a Location decoration, and the variable is a pointer to a Block decorated OpTypeStruct, then each member of the struct must have a Location decoration"
    ),
    rule(
      "VUID-StandaloneSpirv-PerVertexKHR-06777",
      Predicate.PerVertexInput,
      "The PerVertexKHR decoration must only be used on variables with the Input Storage Class in a fragment shader"
    ),
    rule(
      "VUID-StandaloneSpirv-Input-06778",
      Predicate.PerVertexFragmentArray,
      "Variables with a Storage Class of Input in a fragment shader stage that are decorated with PerVertexKHR must be declared as arrays"
    ),
    rule(
      "VUID-StandaloneSpirv-Component-10583",
      Predicate.ComponentTypeAllowed,
      "The Component decorations must not be used with any type that is not a scalar, vector, array of scalars or vectors, or an array of arrays of scalars or vectors"
    ),
    rule(
      "VUID-StandaloneSpirv-Component-04921",
      Predicate.ComponentFits(doubled = false),
      "If the Component decoration is used on a variable that has a vector type with a Component Type with a Width that is less than or equal to 32, the sum of its Component Count and the Component decoration value must be less than or equal to 4"
    ),
    rule(
      "VUID-StandaloneSpirv-Component-04922",
      Predicate.ComponentFits(doubled = true),
      "If the Component decoration is used on a variable that has a vector type with a Component Type with a Width that is equal to 64, the sum of two times its Component Count and the Component decoration value must be less than or equal to 4"
    ),
    rule(
      "VUID-StandaloneSpirv-Component-04923",
      Predicate.ComponentValue64,
      "The Component decorations value must not be 1 or 3 for scalar or two-component 64-bit data types"
    ),
    rule(
      "VUID-StandaloneSpirv-Component-07703",
      Predicate.ComponentVector64,
      "The Component decorations must not be used for a 64-bit vector type with more than two components"
    ),
    rule(
      "VUID-StandaloneSpirv-Execution-10584",
      Predicate.ComponentArrayOfArrays("Input"),
      "If the Execution Model of an entry point is not TessellationControl or Geometry, its interface definition must not include any variables in the Input storage class decorated with Component that are arrays of arrays of scalars or vectors"
    ),
    rule(
      "VUID-StandaloneSpirv-Execution-10585",
      Predicate.ComponentArrayOfArrays("Output"),
      "If the Execution Model of an entry point is not MeshNV, its interface definition must not include any variables in the Output storage class decorated with Component that are arrays of arrays of scalars or vectors"
    ),
    rule(
      "VUID-StandaloneSpirv-Output-10586",
      Predicate.InterfaceSlotOverlap(
        "Output",
        Vector("Vertex", "TessellationControl", "TessellationEvaluation", "Geometry"),
        sameIndex = false
      ),
      "Variables in the Output storage class in the Vertex, TessellationControl, TessellationEvaluation, or Geometry execution model must not have overlapping Component and Location decorations as defined by Location and Component Assignment"
    ),
    rule(
      "VUID-StandaloneSpirv-Output-10587",
      Predicate.InterfaceSlotOverlap("Output", Vector("Fragment"), sameIndex = true),
      "Variables in the Output storage class in the Fragment execution model must not have both identical Index decorations and overlapping Component and Location decorations as defined by Location and Component Assignment"
    ),
    rule(
      "VUID-StandaloneSpirv-Input-10588",
      Predicate.InterfaceSlotOverlap(
        "Input",
        Vector("TessellationControl", "TessellationEvaluation", "Geometry", "Fragment"),
        sameIndex = false
      ),
      "Variables in the Input storage class in the TessellationControl, TessellationEvaluation, Geometry, or Fragment execution model must not have overlapping Component and Location decorations as defined by Location and Component Assignment"
    ),
    rule(
      "VUID-StandaloneSpirv-Input-10604",
      Predicate.InputInterpolationConflict,
      "Any variable in the Input storage class in the Fragment execution model must not have an assigned Location shared with another variable with different decorations for PerVertexKHR, Flat, NoPerspective, Sample, or Centroid"
    ),
    rule(
      "VUID-StandaloneSpirv-OpEntryPoint-08721",
      Predicate.InterfaceSlotOverlap("Input", Vector.empty, sameIndex = false),
      "Each OpEntryPoint must not have more than one Input variable assigned the same Component word inside a Location slot, either explicitly or implicitly"
    ),
    rule(
      "VUID-StandaloneSpirv-UniformBufferArrayDynamicIndexing-10127",
      Predicate.DynamicIndexing("UniformBuffer", "UniformBufferArrayDynamicIndexing"),
      "If the UniformBufferArrayDynamicIndexing capability is not declared, and an instruction accesses memory through a uniform buffer, the uniform buffer through which that memory is accessed must be determined by constant integral expressions"
    ),
    rule(
      "VUID-StandaloneSpirv-SampledImageArrayDynamicIndexing-10128",
      Predicate.DynamicIndexing("SampledImage", "SampledImageArrayDynamicIndexing"),
      "If the SampledImageArrayDynamicIndexing capability is not declared, and an instruction accesses memory through a sampled image or sampler, the sampled image or sampler through which that memory is accessed must be determined by constant integral expressions"
    ),
    rule(
      "VUID-StandaloneSpirv-StorageBufferArrayDynamicIndexing-10129",
      Predicate.DynamicIndexing("StorageBuffer", "StorageBufferArrayDynamicIndexing"),
      "If the StorageBufferArrayDynamicIndexing capability is not declared, and an instruction accesses memory through a storage buffer, the storage buffer through which that memory is accessed must be determined by constant integral expressions"
    ),
    rule(
      "VUID-StandaloneSpirv-StorageImageArrayDynamicIndexing-10130",
      Predicate.DynamicIndexing("StorageImage", "StorageImageArrayDynamicIndexing"),
      "If the StorageImageArrayDynamicIndexing capability is not declared, and an instruction accesses memory through a storage image, the storage image through which that memory is accessed must be determined by constant integral expressions"
    ),
    rule(
      "VUID-StandaloneSpirv-InputAttachmentArrayDynamicIndexing-10131",
      Predicate.DynamicIndexing("InputAttachment", "InputAttachmentArrayDynamicIndexing"),
      "If the InputAttachmentArrayDynamicIndexing capability is not declared, and an instruction accesses memory through an input attachment, the input attachment through which that memory is accessed must be determined by constant integral expressions"
    ),
    rule(
      "VUID-StandaloneSpirv-UniformTexelBufferArrayDynamicIndexing-10132",
      Predicate.DynamicIndexing("UniformTexelBuffer", "UniformTexelBufferArrayDynamicIndexing"),
      "If the UniformTexelBufferArrayDynamicIndexing capability is not declared, and an instruction accesses memory through a uniform texel buffer, the uniform texel buffer through which that memory is accessed must be determined by constant integral expressions"
    ),
    rule(
      "VUID-StandaloneSpirv-StorageTexelBufferArrayDynamicIndexing-10133",
      Predicate.DynamicIndexing("StorageTexelBuffer", "StorageTexelBufferArrayDynamicIndexing"),
      "If the StorageTexelBufferArrayDynamicIndexing capability is not declared, and an instruction accesses memory through a storage texel buffer, the storage texel buffer through which that memory is accessed must be determined by constant integral expressions"
    ),
    rule(
      "VUID-StandaloneSpirv-Offset-04687",
      Predicate.OffsetAligned(64L),
      "Output variables or block members decorated with Offset that have a 64-bit type, or a composite type containing a 64-bit type, must specify an Offset value aligned to a 8 byte boundary"
    ),
    rule(
      "VUID-StandaloneSpirv-Offset-04689",
      Predicate.OffsetBlockSize,
      "The size of any output block containing any member decorated with Offset that is a 64-bit type must be a multiple of 8"
    ),
    rule(
      "VUID-StandaloneSpirv-Offset-04690",
      Predicate.OffsetFirstMember,
      "The first member of an output block specifying a Offset decoration must specify a Offset value that is aligned to an 8 byte boundary if that block contains any member decorated with Offset and is a 64-bit type"
    ),
    rule(
      "VUID-StandaloneSpirv-Offset-04691",
      Predicate.OffsetAligned(32L),
      "Output variables or block members decorated with Offset that have a 32-bit type, or a composite type contains a 32-bit type, must specify an Offset value aligned to a 4 byte boundary"
    ),
    rule(
      "VUID-StandaloneSpirv-Offset-04692",
      Predicate.OffsetBaseTypes,
      "Output variables, blocks or block members decorated with Offset must only contain base types that have components that are either 32-bit or 64-bit in size"
    ),
    rule(
      "VUID-StandaloneSpirv-Offset-04716",
      Predicate.XfbCapture,
      "Only variables or block members in the output interface decorated with Offset can be captured for transform feedback, and those variables or block members must also be decorated with XfbBuffer and XfbStride, or inherit XfbBuffer and XfbStride decorations from a block containing them"
    ),
    rule(
      "VUID-StandaloneSpirv-XfbBuffer-04693",
      Predicate.XfbBufferStride,
      "All variables or block members in the output interface of the entry point being compiled decorated with a specific XfbBuffer value must all be decorated with identical XfbStride values"
    ),
    rule(
      "VUID-StandaloneSpirv-Stream-04694",
      Predicate.XfbBufferStream,
      "If any variables or block members in the output interface of the entry point being compiled are decorated with Stream, then all variables belonging to the same XfbBuffer must specify the same Stream value"
    ),
    rule(
      "VUID-StandaloneSpirv-XfbBuffer-04696",
      Predicate.XfbBufferOverlap,
      "For any two variables or block members in the output interface of the entry point being compiled with the same XfbBuffer value, the ranges determined by the Offset decoration and the size of the type must not overlap"
    ),
    rule(
      "VUID-StandaloneSpirv-XfbBuffer-04697",
      Predicate.XfbBufferMemberConsistent,
      "All block members in the output interface of the entry point being compiled that are in the same block and have a declared or inherited XfbBuffer decoration must specify the same XfbBuffer value"
    ),
    rule(
      "VUID-StandaloneSpirv-BuiltIn-04668",
      Predicate.BuiltInAllowed(builtIns),
      "Any BuiltIn decoration not listed in Built-In Variables must not be used"
    ),
    rule(
      "VUID-StandaloneSpirv-None-10684",
      Predicate.ExplicitLayout,
      "All variables must have valid explicit layout decorations as described in Shader Interfaces"
    ),
    rule(
      "VUID-StandaloneSpirv-FPRoundingMode-04675",
      Predicate.FPRoundingModeAllowed(Vector("RTE", "RTZ")),
      "Rounding modes other than round-to-nearest-even and round-towards-zero must not be used for the FPRoundingMode decoration"
    ),
    rule(
      "VUID-StandaloneSpirv-Invariant-04677",
      Predicate.InvariantStorage,
      "Variables decorated with Invariant and variables with structure types that have any members decorated with Invariant must be in the Output or Input Storage Class"
    ),
    rule(
      "VUID-StandaloneSpirv-OpGroupNonUniformBallotBitCount-04685",
      Predicate.GroupBallotBitCountOperation,
      "If OpGroupNonUniformBallotBitCount is used, the group operation must be limited to Reduce, InclusiveScan, or ExclusiveScan"
    ),
    rule(
      "VUID-StandaloneSpirv-Function-04681",
      Predicate.SpecializationConstantVariable("Array"),
      "A type T that is an array sized with a specialization constant must neither be, nor be contained in, the type T2 of a variable V, unless either"
    ),
    rule(
      "VUID-StandaloneSpirv-Function-12294",
      Predicate.SpecializationConstantVariable("Vector"),
      "A type T that is a vector sized with a specialization constant must neither be, nor be contained in, the type T2 of a variable V, unless either"
    ),
    rule(
      "VUID-StandaloneSpirv-OpEntryPoint-08722",
      Predicate.InterfaceSlotOverlap("Output", Vector.empty, sameIndex = true),
      "Each OpEntryPoint must not have more than one Output variable assigned the same Component word inside a Location slot, either explicitly or implicitly"
    ),
    rule(
      "VUID-RuntimeSpirv-x-06429",
      Predicate.ComputeWorkGroupDimensionLimit(0, "maxComputeWorkGroupSize[0]"),
      "In compute shaders using the GLCompute Execution Model the x size in LocalSize or LocalSizeId must be less than or equal to VkPhysicalDeviceLimits::maxComputeWorkGroupSize[0]"
    ),
    rule(
      "VUID-RuntimeSpirv-y-06430",
      Predicate.ComputeWorkGroupDimensionLimit(1, "maxComputeWorkGroupSize[1]"),
      "In compute shaders using the GLCompute Execution Model the y size in LocalSize or LocalSizeId must be less than or equal to VkPhysicalDeviceLimits::maxComputeWorkGroupSize[1]"
    ),
    rule(
      "VUID-RuntimeSpirv-z-06431",
      Predicate.ComputeWorkGroupDimensionLimit(2, "maxComputeWorkGroupSize[2]"),
      "In compute shaders using the GLCompute Execution Model the z size in LocalSize or LocalSizeId must be less than or equal to VkPhysicalDeviceLimits::maxComputeWorkGroupSize[2]"
    ),
    rule(
      "VUID-RuntimeSpirv-x-06432",
      Predicate.ComputeWorkGroupInvocationsLimit,
      "In compute shaders using the GLCompute Execution Model the product of x size, y size, and z size in LocalSize or LocalSizeId must be less than or equal to VkPhysicalDeviceLimits::maxComputeWorkGroupInvocations"
    ),
    rule(
      "VUID-RuntimeSpirv-LocalSizeId-06434",
      Predicate.LocalSizeIdMaintenance4,
      "If Execution Mode LocalSizeId is used, maintenance4 must be enabled"
    ),
    rule(
      "VUID-RuntimeSpirv-Workgroup-06530",
      Predicate.ComputeSharedMemoryLimit,
      "The sum of size in bytes for variables and padding in the Workgroup Storage Class in the GLCompute Execution Model must be less than or equal to maxComputeSharedMemorySize"
    ),
    rule(
      "VUID-RuntimeSpirv-storageBuffer16BitAccess-11161",
      Predicate.StorageWidth(
        Vector("StorageBuffer", "ShaderRecordBufferKHR", "PhysicalStorageBuffer"),
        width = 16L,
        feature = "storageBuffer16BitAccess",
        exception = "storageBuffer8BitAccess",
        untypedEscape = true
      ),
      "If storageBuffer16BitAccess is VK_FALSE, then objects containing 16-bit integer or 16-bit floating-point elements must not have Storage Class of StorageBuffer, ShaderRecordBufferKHR, or PhysicalStorageBuffer"
    ),
    rule(
      "VUID-RuntimeSpirv-uniformAndStorageBuffer16BitAccess-06332",
      Predicate.StorageWidth(
        Vector("Uniform"),
        width = 16L,
        feature = "uniformAndStorageBuffer16BitAccess",
        exception = "uniformAndStorageBuffer8BitAccess",
        untypedEscape = true,
        block = true
      ),
      "If uniformAndStorageBuffer16BitAccess is VK_FALSE, then objects in the Uniform Storage Class with the Block decoration must not have 16-bit integer or 16-bit floating-point members"
    ),
    rule(
      "VUID-RuntimeSpirv-storagePushConstant16-06333",
      Predicate.StorageWidth(
        Vector("PushConstant"),
        width = 16L,
        feature = "storagePushConstant16",
        exception = "storagePushConstant8",
        untypedEscape = true
      ),
      "If storagePushConstant16 is VK_FALSE, then objects containing 16-bit integer or 16-bit floating-point elements must not have Storage Class of PushConstant"
    ),
    rule(
      "VUID-RuntimeSpirv-storageInputOutput16-11162",
      Predicate.StorageWidth(
        Vector("Input", "Output"),
        width = 16L,
        feature = "storageInputOutput16",
        exception = "",
        untypedEscape = false
      ),
      "If storageInputOutput16 is VK_FALSE, then objects containing 16-bit integer or 16-bit floating-point elements must not have storage class of Input or Output"
    ),
    rule(
      "VUID-RuntimeSpirv-storageBuffer8BitAccess-06328",
      Predicate.StorageWidth(
        Vector("StorageBuffer", "ShaderRecordBufferKHR", "PhysicalStorageBuffer"),
        width = 8L,
        feature = "storageBuffer8BitAccess",
        exception = "",
        untypedEscape = true
      ),
      "If storageBuffer8BitAccess is VK_FALSE, then objects containing an 8-bit integer element must not have Storage Class of StorageBuffer, ShaderRecordBufferKHR, or PhysicalStorageBuffer"
    ),
    rule(
      "VUID-RuntimeSpirv-uniformAndStorageBuffer8BitAccess-06329",
      Predicate.StorageWidth(
        Vector("Uniform"),
        width = 8L,
        feature = "uniformAndStorageBuffer8BitAccess",
        exception = "",
        untypedEscape = true,
        block = true
      ),
      "If uniformAndStorageBuffer8BitAccess is VK_FALSE, then objects in the Uniform Storage Class with the Block decoration must not have an 8-bit integer member"
    ),
    rule(
      "VUID-RuntimeSpirv-storagePushConstant8-06330",
      Predicate.StorageWidth(
        Vector("PushConstant"),
        width = 8L,
        feature = "storagePushConstant8",
        exception = "",
        untypedEscape = true
      ),
      "If storagePushConstant8 is VK_FALSE, then objects containing an 8-bit integer element must not have Storage Class of PushConstant"
    ),
    rule(
      "VUID-RuntimeSpirv-None-06275",
      Predicate.GroupSubgroupExtendedTypes,
      "shaderSubgroupExtendedTypes must be enabled for group operations to use 8-bit integer, 16-bit integer, 64-bit integer, 16-bit floating-point, and vectors of these types"
    ),
    rule(
      "VUID-RuntimeSpirv-None-06278",
      Predicate.AtomicWidth(Vector("StorageBuffer", "Uniform"), "shaderBufferInt64Atomics"),
      "shaderBufferInt64Atomics must be enabled for 64-bit integer atomic operations to be supported on a Pointer with a Storage Class of StorageBuffer or Uniform"
    ),
    rule(
      "VUID-RuntimeSpirv-None-06279",
      Predicate.AtomicWidth(Vector("Workgroup"), "shaderSharedInt64Atomics"),
      "shaderSharedInt64Atomics must be enabled for 64-bit integer atomic operations to be supported on a Pointer with a Storage Class of Workgroup"
    ),
    rule(
      "VUID-RuntimeSpirv-vulkanMemoryModel-06265",
      Predicate.MemoryScopeFeature("Device", "vulkanMemoryModel", "vulkanMemoryModelDeviceScope"),
      "If the vulkanMemoryModel feature is enabled and the vulkanMemoryModelDeviceScope feature is not enabled, Device memory scope must not be used"
    ),
    rule(
      "VUID-RuntimeSpirv-vulkanMemoryModel-06266",
      Predicate.MemoryScopeFeature("QueueFamily", "", "vulkanMemoryModel"),
      "If the vulkanMemoryModel feature is not enabled, QueueFamily memory scope must not be used"
    ),
    rule(
      "VUID-RuntimeSpirv-shaderSubgroupClock-06267",
      Predicate.ReadClockScopeFeature("Subgroup", "shaderSubgroupClock"),
      "If the shaderSubgroupClock feature is not enabled, the Subgroup scope must not be used for OpReadClockKHR"
    ),
    rule(
      "VUID-RuntimeSpirv-shaderDeviceClock-06268",
      Predicate.ReadClockScopeFeature("Device", "shaderDeviceClock"),
      "If the shaderDeviceClock feature is not enabled, the Device scope must not be used for OpReadClockKHR"
    ),
    rule(
      "VUID-RuntimeSpirv-apiVersion-07954",
      Predicate.StorageImageFormatDecorated(write = true),
      "If VkPhysicalDeviceProperties::apiVersion is less than Vulkan 1.3, the VK_KHR_format_feature_flags2 extension is not supported, and the shaderStorageImageWriteWithoutFormat feature is not enabled, any variable created with a \u201cType\u201d of OpTypeImage that has a \u201cSampled\u201d operand of 2 and an \u201cImage Format\u201d operand of Unknown must be decorated with NonWritable"
    ),
    rule(
      "VUID-RuntimeSpirv-apiVersion-07955",
      Predicate.StorageImageFormatDecorated(write = false),
      "If VkPhysicalDeviceProperties::apiVersion is less than Vulkan 1.3, the VK_KHR_format_feature_flags2 extension is not supported, and the shaderStorageImageReadWithoutFormat feature is not enabled, any variable created with a \u201cType\u201d of OpTypeImage that has a \u201cSampled\u201d operand of 2 and an \u201cImage Format\u201d operand of Unknown must be decorated with NonReadable"
    ),
    rule(
      "VUID-RuntimeSpirv-None-09558",
      Predicate.SubpassDataInputAttachmentIndex,
      "If the dynamicRenderingLocalRead feature is not enabled, any variable created with a \u201cType\u201d of OpTypeImage that has a \u201cDim\u201d operand of SubpassData must be decorated with InputAttachmentIndex"
    ),
    rule(
      "VUID-RuntimeSpirv-None-06343",
      Predicate.SubgroupSupportedStage,
      "Group operations with subgroup scope must not be used if the shader stage is not in subgroupSupportedStages"
    ),
    rule(
      "VUID-StandaloneSpirv-DerivativeGroupQuadsKHR-10151",
      Predicate.LocalSizeMultiple("DerivativeGroupQuadsKHR", Vector(0L, 1L), 2L),
      "For compute, mesh, or task shaders using the DerivativeGroupQuadsKHR execution mode, the first two dimensions of the local workgroup size must be a multiple of two"
    ),
    rule(
      "VUID-StandaloneSpirv-DerivativeGroupLinearKHR-10152",
      Predicate.LocalSizeMultiple("DerivativeGroupLinearKHR", Vector.empty, 4L),
      "For compute, mesh, or task shaders using the DerivativeGroupLinearKHR execution mode, the product of the dimensions of the local workgroup size must be a multiple of four"
    ),
    rule(
      "VUID-StandaloneSpirv-Scope-12243",
      Predicate.InstructionScopeLimited("OpTypeCooperativeMatrixKHR", Vector("Workgroup", "Subgroup")),
      "The Scope operand of OpTypeCooperativeMatrixKHR must be limited to Workgroup or Subgroup"
    ),
    rule(
      "VUID-StandaloneSpirv-OpReadClockKHR-04652",
      Predicate.ScopeLimited("Clock", Vector("Subgroup", "Device")),
      "Scope for OpReadClockKHR must be limited to Subgroup or Device"
    ),
    rule(
      "VUID-StandaloneSpirv-Pointer-08973",
      Predicate.CooperativeMatrixPointerStorage(Vector("Workgroup", "StorageBuffer", "PhysicalStorageBuffer")),
      "The Storage Class of the Pointer operand to OpCooperativeMatrixLoadKHR or OpCooperativeMatrixStoreKHR must be limited to Workgroup, StorageBuffer, or PhysicalStorageBuffer"
    ),
    rule(
      "VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06767",
      Predicate.ExecutionModeRequiresFeature(Vector("EarlyAndLateFragmentTestsAMD"), "shaderEarlyAndLateFragmentTests"),
      "If the shaderEarlyAndLateFragmentTests feature is not enabled, the EarlyAndLateFragmentTestsEXT Execution Mode must not be used"
    ),
    rule(
      "VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06768",
      Predicate.ExecutionModeRequiresFeature(Vector("StencilRefUnchangedFrontAMD"), "shaderEarlyAndLateFragmentTests"),
      "If the shaderEarlyAndLateFragmentTests feature is not enabled, the StencilRefUnchangedFrontEXT Execution Mode must not be used"
    ),
    rule(
      "VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06769",
      Predicate.ExecutionModeRequiresFeature(Vector("StencilRefUnchangedBackAMD"), "shaderEarlyAndLateFragmentTests"),
      "If the shaderEarlyAndLateFragmentTests feature is not enabled, the StencilRefUnchangedBackEXT Execution Mode must not be used"
    ),
    rule(
      "VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06770",
      Predicate.ExecutionModeRequiresFeature(Vector("StencilRefGreaterFrontAMD"), "shaderEarlyAndLateFragmentTests"),
      "If the shaderEarlyAndLateFragmentTests feature is not enabled, the StencilRefGreaterFrontEXT Execution Mode must not be used"
    ),
    rule(
      "VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06771",
      Predicate.ExecutionModeRequiresFeature(Vector("StencilRefGreaterBackAMD"), "shaderEarlyAndLateFragmentTests"),
      "If the shaderEarlyAndLateFragmentTests feature is not enabled, the StencilRefGreaterBackEXT Execution Mode must not be used"
    ),
    rule(
      "VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06772",
      Predicate.ExecutionModeRequiresFeature(Vector("StencilRefLessFrontAMD"), "shaderEarlyAndLateFragmentTests"),
      "If the shaderEarlyAndLateFragmentTests feature is not enabled, the StencilRefLessFrontEXT Execution Mode must not be used"
    ),
    rule(
      "VUID-RuntimeSpirv-shaderEarlyAndLateFragmentTests-06773",
      Predicate.ExecutionModeRequiresFeature(Vector("StencilRefLessBackAMD"), "shaderEarlyAndLateFragmentTests"),
      "If the shaderEarlyAndLateFragmentTests feature is not enabled, the StencilRefLessBackEXT Execution Mode must not be used"
    ),
    rule(
      "VUID-RuntimeSpirv-shaderSubgroupRotateClustered-09566",
      Predicate.RotateClusterSize("shaderSubgroupRotateClustered"),
      "If shaderSubgroupRotateClustered is VK_FALSE, then the ClusterSize operand to OpGroupNonUniformRotateKHR must not be used"
    ),
    rule(
      "VUID-RuntimeSpirv-shaderZeroInitializeWorkgroupMemory-06372",
      Predicate.InitializerRequiresFeature("Workgroup", "shaderZeroInitializeWorkgroupMemory"),
      "If the shaderZeroInitializeWorkgroupMemory feature is not enabled, any variable with Workgroup as its Storage Class must not have an Initializer operand"
    ),
    rule(
      "VUID-RuntimeSpirv-Offset-10213",
      Predicate.ImageOffsetOperand("maintenance8"),
      "If the maintenance8 feature is not enabled, image operand Offset must only be used with OpImage*Gather instructions"
    ),
    rule(
      "VUID-RuntimeSpirv-None-10980",
      Predicate.StorageWidthForbidden(Vector("Input", "Output"), Vector(8L)),
      "Objects containing 8-bit integer or 8-bit floating-point elements must not have storage class of Input or Output"
    ),
    rule(
      "VUID-RuntimeSpirv-None-12295",
      Predicate.VectorComponentCount("longVector", 4L),
      "If the longVector feature is not enabled, the Component Count of any vector type must be less than or equal to 4 and greater than 1"
    ),
    rule(
      "VUID-RuntimeSpirv-shaderUniformBufferUnsizedArray-11806",
      Predicate.UniformRuntimeArrayLastMember("shaderUniformBufferUnsizedArray"),
      "If the shaderUniformBufferUnsizedArray feature is not enabled, OpTypeRuntimeArray must not be used for the last member of a Block-decorated OpTypeStruct in the Uniform storage Storage Class"
    ),
    rule(
      "VUID-RuntimeSpirv-None-10824",
      Predicate.BitOperationBaseWidth("maintenance9"),
      "If the maintenance9 feature is not enabled, the Base operand of any OpBitCount, OpBitReverse, OpBitFieldInsert, OpBitFieldSExtract, or OpBitFieldUExtract instruction must be a 32-bit integer scalar or a vector of 32-bit integers"
    ),
    rule(
      "VUID-StandaloneSpirv-None-08720",
      Predicate.StorageClassOnlyIn(Vector("Fragment"), Vector("TileImageEXT")),
      "If the Storage Class is TileImageEXT, then it must only be used in the fragment execution model"
    ),
    rule(
      "VUID-StandaloneSpirv-None-08724",
      Predicate.StorageClassImageDim("TileImageEXT", "TileImageDataEXT"),
      "The TileImageEXT Storage Class must only be used for declaring tile image variables"
    ),
    rule(
      "VUID-StandaloneSpirv-TileShadingQCOM-10686",
      Predicate.CapabilityStageOnly("TileShadingQCOM", Vector("GLCompute", "Fragment")),
      "TileShadingQCOM capability must not be enabled in any stage other than compute or fragment"
    ),
    rule(
      "VUID-StandaloneSpirv-Execution-10687",
      Predicate.ExecutionModeStageOnly("NonCoherentTileAttachmentReadQCOM", Vector("Fragment")),
      "Execution Mode NonCoherentTileAttachmentReadQCOM must not be used in any stage other than fragment"
    ),
    rule(
      "VUID-StandaloneSpirv-Execution-10688",
      Predicate.ExecutionModeStageOnly("TileShadingRateQCOM", Vector("GLCompute")),
      "Execution Mode TileShadingRateQCOM must not be used in any stage other than compute"
    ),
    rule(
      "VUID-StandaloneSpirv-TileAttachmentQCOM-10689",
      Predicate.StorageClassRequiresCapability("TileAttachmentQCOM", "TileShadingQCOM"),
      "If the TileAttachmentQCOM Storage Class is used, the TileShadingQCOM capability must be enabled"
    ),
    rule(
      "VUID-StandaloneSpirv-NonCoherentTileAttachmentReadQCOM-10690",
      Predicate.ExecutionModeRequiresCapability("NonCoherentTileAttachmentReadQCOM", "TileShadingQCOM"),
      "If the NonCoherentTileAttachmentReadQCOM Execution Mode is used, the TileShadingQCOM capability must be enabled"
    ),
    rule(
      "VUID-StandaloneSpirv-TileShadingRateQCOM-10691",
      Predicate.ExecutionModeRequiresCapability("TileShadingRateQCOM", "TileShadingQCOM"),
      "If the TileShadingRateQCOM Execution Mode is used, the TileShadingQCOM capability must be enabled"
    ),
    rule(
      "VUID-StandaloneSpirv-TileShadingRateQCOM-10692",
      Predicate.ExecutionModeExcludesModes("TileShadingRateQCOM", Vector("LocalSize", "LocalSizeId")),
      "If the TileShadingRateQCOM Execution Mode is used, LocalSize and LocalSizeId Execution Mode must not be specified"
    ),
    rule(
      "VUID-StandaloneSpirv-OpTypeImage-10693",
      Predicate.StorageClassImageDim("TileAttachmentQCOM", "Value2D"),
      "OpTypeImage variables in the TileAttachmentQCOM Storage Class must have Dim equal to 2D"
    ),
    rule(
      "VUID-StandaloneSpirv-OpTypeImage-10694",
      Predicate.StorageClassImageSampled("TileAttachmentQCOM", Vector(1L, 2L)),
      "OpTypeImage variables in the TileAttachmentQCOM Storage Class must Sampled equal to 1 or 2"
    ),
    rule(
      "VUID-StandaloneSpirv-TileAttachmentQCOM-10695",
      Predicate.StorageClassDecorations(
        "TileAttachmentQCOM",
        Vector("DescriptorSet", "Binding"),
        Vector.empty
      ),
      "Any variable in the TileAttachmentQCOM Storage Class must be decorated with DescriptorSet and Binding"
    ),
    rule(
      "VUID-StandaloneSpirv-TileAttachmentQCOM-10696",
      Predicate.StorageClassDecorations("TileAttachmentQCOM", Vector.empty, Vector("Component")),
      "Any variable in the TileAttachmentQCOM Storage Class must not be decorated with Component decoration"
    ),
    rule(
      "VUID-StandaloneSpirv-TileAttachmentQCOM-10697",
      Predicate.ImageQueryNotConsumed("TileAttachmentQCOM"),
      "An OpTypeImage variables in the TileAttachmentQCOM Storage Class must not be consumed by an OpImageQuery* instruction"
    ),
    rule(
      "VUID-StandaloneSpirv-ViewportRelativeNV-04672",
      Predicate.ViewportRelativeDecoration(Vector("Vertex", "TessellationEvaluation", "Geometry")),
      "The ViewportRelativeNV decoration must only be used on a variable decorated with Layer in the vertex, tessellation evaluation, or geometry shader stages"
    ),
    rule(
      "VUID-StandaloneSpirv-ViewportRelativeNV-04673",
      Predicate.ViewportRelativeCompanion(Vector("ViewportIndex", "ViewportMaskNV")),
      "The ViewportRelativeNV decoration must not be used unless a variable decorated with one of ViewportIndex or ViewportMaskNV is also statically used by the same OpEntryPoint"
    ),
    rule(
      "VUID-StandaloneSpirv-Input-09557",
      Predicate.InterfaceNoPointerStorage(Vector("Input", "Output"), Vector("PhysicalStorageBuffer")),
      "The pointers of any Input or Output Interface user-defined variables must not contain any PhysicalStorageBuffer Storage Class pointers"
    ),
    rule(
      "VUID-StandaloneSpirv-OpTypeForwardPointer-04711",
      Predicate.ForwardPointerStorage(Vector("PhysicalStorageBuffer")),
      "OpTypeForwardPointer must have a Storage Class of PhysicalStorageBuffer"
    ),
    rule(
      "VUID-StandaloneSpirv-PhysicalStorageBuffer64-04710",
      Predicate.PointerConversionWidth(64L),
      "If the PhysicalStorageBuffer64 addressing model is enabled, OpConvertUToPtr and OpConvertPtrToU must use an integer type whose Width is 64"
    )
  )
}
