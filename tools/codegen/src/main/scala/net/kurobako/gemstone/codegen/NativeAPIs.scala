package net.kurobako.gemstone.codegen

import java.nio.file.Files
import java.nio.file.Path
import scala.jdk.CollectionConverters.*
import scala.util.Using

/** The native API surfaces: pinned headers to probe, and how each facade covers the declared functions. */
object NativeAPIs {

  /** `entryPointHeaders` declare a `PFN_<name>_v<version>` typedef for each revision of a versioned entry point. */
  class Surface(
      val name: String,
      val headers: Vector[String],
      val include: Path => Path,
      val accepts: String => Boolean,
      val defines: Vector[String] = Vector.empty,
      val dispatchTable: Option[String] = None,
      val entryPointHeaders: Vector[String] = Vector.empty,
      val dispatchTables: String => Boolean = _ => false,
      val foreign: Option[Foreign] = None
  )

  /** Headers the native build never compiles, so their functions are exported by name as status stubs, and only on
    * Windows when `windows` is set. `context` headers come first and their declarations are not part of the surface.
    * `standins` replace the platform headers that the vendor headers expect.
    */
  case class Foreign(context: Vector[String], standins: Vector[(String, String)], windows: Boolean = false)

  /** A not-supported result; unimplemented functions returning `cType` alias the internal `stub`. */
  case class Status(cType: String, value: String, stub: String)

  enum Coverage derives CanEqual {
    case Complete

    /** Functions outside `implemented` alias a status stub or get a default body. `legacy` maps exported names absent
      * from the pinned headers to their alias type. `erased` aliases take the status type instead of the declared one.
      */
    case Partial(
        statuses: Vector[Status],
        implemented: Set[String],
        legacy: Vector[(String, String)] = Vector.empty,
        erased: Boolean = false
    )

    /** Per-function policies in [[VulkanAdapter]]. */
    case Vulkan
  }

  /** Results of `cType` report a failure with `outOfMemory` for `std::bad_alloc` and `unknown` for anything else. */
  case class Failure(cType: String, outOfMemory: String, unknown: String)

  /** A hand-written export outside the manifest. A `libc` export replaces a C library function, so it reports failure
    * through `errno`, and its exported `symbol` differs from the identifier when the sources avoid the library header.
    */
  case class Extra(
      name: String,
      returnType: String,
      parameters: Vector[String],
      libc: Boolean = false,
      symbol: Option[String] = None
  )

  object Extra {

    /** Reads `return name(type, type)`, where parameters carry no names. */
    def libc(declaration: String, symbol: Option[String] = None): Extra =
      of(declaration).copy(libc = true, symbol = symbol)

    def of(declaration: String): Extra = {
      val open  = declaration.indexOf('(')
      val head  = declaration.substring(0, open).trim
      val split = head.lastIndexWhere(character => character == ' ' || character == '*')
      require(declaration.endsWith(")") && split > 0, s"malformed declaration $declaration")
      val inner      = declaration.substring(open + 1, declaration.length - 1)
      val parameters = inner.foldLeft((Vector.empty[String], new StringBuilder, 0)) {
        case ((done, current, depth), ',') if depth == 0 => (done :+ current.toString.trim, new StringBuilder, depth)
        case ((done, current, depth), character)         =>
          (done, current.append(character), depth + (if (character == '(') 1 else if (character == ')') -1 else 0))
      } match { case (done, last, _) => (done :+ last.toString.trim).filter(_.nonEmpty).filterNot(_ == "void") }
      Extra(head.substring(split + 1), head.substring(0, split + 1).trim, parameters)
    }
  }

  /** The generated exception boundary of a facade. `aliases` map exported names to the function sharing their
    * implementation, and `extras` declare the hand-written exports outside the manifest. `leading` precedes the headers
    * and `trailing` follows them wherever the hand-written sources see the vendor declarations. A `renamed` function is
    * already used by the vendor headers, which an asm label cannot follow, so it takes a macro instead. `handedOut`
    * names hand-written functions outside the manifest that the sources hand to callers by address, which no export
    * list or dispatch table of the headers reveals; each is reached through `guarded<&function>()`. `recorder` stores
    * the failing statuses of its `failure` type into the calling thread's error slot, once per call at the boundary.
    */
  case class Boundary(
      failures: Vector[Failure],
      aliases: Vector[(String, String)] = Vector.empty,
      extras: Vector[Extra] = Vector.empty,
      leading: Vector[String] = Vector.empty,
      trailing: Vector[String] = Vector.empty,
      renamed: Vector[String] = Vector.empty,
      tableStatus: Option[String] = None,
      handedOut: Vector[Extra] = Vector.empty,
      recorder: Option[Recorder] = None
  )

  /** A call whose `statuses` the card does not store. Empty `statuses` leaves every status of the call unstored. */
  case class Unrecorded(name: String, statuses: Vector[String] = Vector.empty)

  /** The store `function` keeps each failing `failure` status, except the statuses that `unrecorded` lists per call. */
  case class Recorder(failure: String, function: String, unrecorded: Vector[Unrecorded] = Vector.empty)

  case class Platform(name: String, surfaces: Vector[Surface], coverage: Coverage, boundary: Option[Boundary] = None) {
    def preamble: Vector[String] = {
      val compiled = surfaces.filter(_.foreign.isEmpty)
      compiled.flatMap(_.defines).distinct.map(define => s"#define ${define.replace('=', ' ')}") ++
        compiled.flatMap(_.headers).distinct.map(header => s"#include <$header>")
    }
  }

  private def names(text: String): Set[String] = text.trim.split("\\s+").toSet

  private def upperCamelAfter(prefix: String)(value: String): Boolean =
    value.startsWith(prefix) && value.drop(prefix.length).headOption.exists(_.isUpper) &&
      value.drop(prefix.length).forall(character => character.isLetterOrDigit || character == '_')

  private def lowerSnakeAfter(prefix: String)(value: String): Boolean =
    value.startsWith(prefix) && value.length > prefix.length &&
      value.drop(prefix.length).forall(character => character.isLower || character.isDigit || character == '_')

  private def findParent(root: Path, name: String): Path =
    Using.resource(Files.walk(root)) { stream =>
      stream.toList.asScala.view.find(path => Files.isRegularFile(path) && path.getFileName.toString == name)
        .map(_.getParent)
        .getOrElse(throw IllegalArgumentException(s"$name is absent below $root"))
    }

  private val cudaInclude: Path => Path    = root => findParent(root.resolve("nvidia/cuda"), "cuda.h")
  private val nvmlInclude: Path => Path    = root => findParent(root.resolve("nvidia/nvml"), "nvml.h")
  private val rocmSmiInclude: Path => Path = _.resolve("amd/rocm_smi/include")
  private val amdSmiInclude: Path => Path  = _.resolve("amd/amd_smi/include")

  private val GLStandin: (String, String) = "GL/gl.h" -> "typedef unsigned int GLuint;\ntypedef unsigned int GLenum;\n"

  private val Direct3DStandin: (String, String) = "d3d.h" ->
    (Vector(
      "IDXGIAdapter",
      "IDirect3DDevice9",
      "IDirect3DResource9",
      "IDirect3DVertexBuffer9",
      "ID3D10Device",
      "ID3D10Resource",
      "ID3D11Device",
      "ID3D11Resource"
    ).map(name => s"typedef struct $name $name;\n").mkString + "typedef unsigned int UINT;\n")

  val platforms: Vector[Platform] = Vector(
    Platform(
      "cuda",
      Vector(
        Surface(
          "cuda-driver",
          Vector("cuda.h"),
          cudaInclude,
          upperCamelAfter("cu"),
          entryPointHeaders = Vector("cudaTypedefs.h")
        ),
        Surface("cuda-runtime", Vector("cuda_runtime_api.h"), cudaInclude, upperCamelAfter("cuda")),
        Surface(
          "cuda-driver-interop",
          Vector("cudaGL.h", "cudaProfiler.h"),
          cudaInclude,
          upperCamelAfter("cu"),
          defines = Vector("__CUDA_API_VERSION_INTERNAL=1"),
          entryPointHeaders = Vector("cudaGLTypedefs.h", "cudaProfilerTypedefs.h"),
          foreign = Some(Foreign(Vector("cuda.h"), Vector(GLStandin)))
        ),
        Surface(
          "cuda-driver-windows",
          Vector("cudaD3D9.h", "cudaD3D10.h", "cudaD3D11.h", "cudaGL.h"),
          cudaInclude,
          upperCamelAfter("cu"),
          defines = Vector("__CUDA_API_VERSION_INTERNAL=1", "_WIN32=1"),
          entryPointHeaders = Vector("cudaD3D9Typedefs.h", "cudaD3D10Typedefs.h", "cudaD3D11Typedefs.h"),
          foreign = Some(Foreign(Vector("d3d.h", "cuda.h"), Vector(GLStandin, Direct3DStandin), windows = true))
        )
      ),
      Coverage.Partial(
        Vector(
          Status("CUresult", "CUDA_ERROR_NOT_SUPPORTED", "gemstone_cuda_unsupported_driver"),
          Status("cudaError_t", "cudaErrorNotSupported", "gemstone_cuda_unsupported_runtime")
        ),
        names("""
cuCtxDisablePeerAccess cuCtxEnablePeerAccess cuMemcpyPeer cuMemcpyPeerAsync
cuArray3DCreate_v2 cuArray3DGetDescriptor_v2 cuArrayCreate_v2 cuArrayDestroy cuArrayGetDescriptor_v2 cuCtxCreate_v4
cuCtxDestroy_v2 cuCtxDetach cuCtxGetApiVersion cuCtxGetCacheConfig cuCtxGetCurrent cuCtxGetDevice cuCtxGetDevice_v2
cuCtxGetFlags cuCtxGetId cuCtxGetLimit cuCtxGetSharedMemConfig cuCtxGetStreamPriorityRange cuCtxPopCurrent_v2
cuCtxPushCurrent_v2 cuCtxRecordEvent cuCtxResetPersistingL2Cache cuCtxSetCacheConfig cuCtxSetCurrent cuCtxSetLimit
cuCtxSetSharedMemConfig cuCtxSynchronize cuCtxSynchronize_v2 cuCtxWaitEvent cuDeviceCanAccessPeer cuDeviceComputeCapability
cuDeviceGet cuDeviceGetAttribute cuDeviceGetByPCIBusId cuDeviceGetCount cuDeviceGetDefaultMemPool cuDeviceGetGraphMemAttribute
cuDeviceGetHostAtomicCapabilities cuDeviceGetLuid cuDeviceGetMemPool cuDeviceGetName cuDeviceGetP2PAtomicCapabilities
cuDeviceGetP2PAttribute cuDeviceGetPCIBusId cuDeviceGetProperties cuDeviceGetTexture1DLinearMaxWidth
cuDeviceGetUuid_v2 cuDeviceGraphMemTrim cuDeviceSetGraphMemAttribute cuDevicePrimaryCtxGetState cuDevicePrimaryCtxRelease_v2 cuDevicePrimaryCtxReset_v2
cuDevicePrimaryCtxRetain cuDevicePrimaryCtxSetFlags_v2 cuDeviceSetMemPool cuDeviceTotalMem_v2 cuDriverGetVersion
cuEventCreate cuEventDestroy_v2 cuEventElapsedTime_v2 cuEventQuery cuEventRecord cuEventRecordWithFlags
cuEventSynchronize cuFlushGPUDirectRDMAWrites cuFuncGetAttribute cuFuncGetParamCount cuFuncGetParamInfo cuFuncSetAttribute cuFuncSetCacheConfig
cuFuncSetSharedMemConfig cuGetErrorName cuGetErrorString cuGetExportTable cuGetProcAddress_v2 cuInit cuIpcCloseMemHandle cuIpcGetMemHandle cuIpcOpenMemHandle_v2
cuKernelGetAttribute cuKernelGetFunction cuKernelSetAttribute cuKernelSetCacheConfig cuLaunchCooperativeKernel cuLaunchHostFunc cuLaunchHostFunc_v2 cuLaunchKernel
cuLaunchKernelEx
cuLibraryGetGlobal cuLibraryGetKernel cuLibraryGetManaged cuLibraryGetModule cuLibraryLoadData cuLibraryUnload
cuLinkAddData_v2 cuLinkAddFile_v2 cuLinkComplete cuLinkCreate_v2 cuLinkDestroy cuLogsCurrent cuLogsDumpToMemory cuLogsRegisterCallback cuLogsUnregisterCallback cuMemAdvise_v2 cuMemAllocAsync cuMemAllocFromPoolAsync
cuMemAllocHost_v2 cuMemAllocManaged cuMemAllocPitch_v2 cuMemAlloc_v2 cuMemFreeAsync cuMemFreeHost cuMemFree_v2
cuMemGetAddressRange_v2 cuMemGetAllocationGranularity cuMemAddressFree cuMemAddressReserve cuMemCreate cuMemExportToShareableHandle cuMemGetAccess
cuMemGetAllocationPropertiesFromHandle cuMemImportFromShareableHandle cuMemMap cuMemRelease cuMemRetainAllocationHandle cuMemSetAccess cuMemUnmap
cuMemGetDefaultMemPool cuMemGetInfo_v2 cuMemGetMemPool cuMemHostAlloc
cuMemHostGetDevicePointer_v2 cuMemHostGetFlags cuMemHostRegister_v2 cuMemHostUnregister cuMemPoolCreate cuMemPoolGetAccess cuMemPoolSetAccess
cuMemPoolExportPointer cuMemPoolExportToShareableHandle cuMemPoolImportFromShareableHandle cuMemPoolImportPointer
cuMemPoolDestroy cuMemPoolGetAttribute cuMemPoolSetAttribute cuMemPoolTrimTo cuMemPrefetchAsync_v2 cuMemSetMemPool cuMemcpy
cuMemcpy2DAsync_v2 cuMemcpy2DUnaligned_v2 cuMemcpy2D_v2 cuMemcpy3DAsync_v2 cuMemcpy3D_v2 cuMemcpyAsync
cuMemcpyAtoHAsync_v2 cuMemcpyAtoH_v2 cuMemcpyDtoDAsync_v2 cuMemcpyDtoD_v2 cuMemcpyDtoHAsync_v2 cuMemcpyDtoH_v2
cuMemcpyHtoAAsync_v2 cuMemcpyHtoA_v2 cuMemcpyHtoDAsync_v2 cuMemcpyHtoD_v2
cuMemsetD16Async cuMemsetD16_v2 cuMemsetD2D16Async cuMemsetD2D16_v2 cuMemsetD2D32Async cuMemsetD2D32_v2
cuMemsetD2D8Async cuMemsetD2D8_v2 cuMemsetD32Async cuMemsetD32_v2 cuMemsetD8Async cuMemsetD8_v2 cuMipmappedArrayCreate
cuMipmappedArrayDestroy cuMipmappedArrayGetLevel cuModuleGetFunction
cuModuleGetGlobal_v2 cuModuleGetLoadingMode cuModuleGetSurfRef
cuModuleGetTexRef cuModuleLoad cuModuleLoadData cuModuleLoadDataEx cuModuleLoadFatBinary cuModuleUnload
cuOccupancyAvailableDynamicSMemPerBlock cuOccupancyMaxActiveBlocksPerMultiprocessor
cuOccupancyMaxActiveBlocksPerMultiprocessorWithFlags cuOccupancyMaxActiveClusters cuOccupancyMaxPotentialBlockSize
cuOccupancyMaxPotentialBlockSizeWithFlags cuOccupancyMaxPotentialClusterSize cuPointerGetAttribute
cuPointerGetAttributes cuPointerSetAttribute cuStreamAddCallback cuStreamCreate cuStreamCreateWithPriority cuStreamDestroy_v2
cuStreamGetCaptureInfo_v3 cuStreamGetCtx cuStreamGetCtx_v2 cuStreamGetFlags cuStreamGetGreenCtx cuStreamGetId cuStreamGetPriority cuStreamIsCapturing cuStreamQuery cuStreamSynchronize
cuStreamSetAttribute cuStreamGetAttribute cuStreamCopyAttributes
cuStreamWaitEvent cuSurfObjectCreate cuSurfObjectDestroy cuSurfObjectGetResourceDesc cuTensorMapEncodeIm2col cuTensorMapEncodeIm2colWide cuTensorMapEncodeTiled cuTensorMapReplaceAddress cuTexObjectCreate cuTexObjectDestroy cuTexObjectGetResourceDesc
cuTexObjectGetResourceViewDesc cuTexObjectGetTextureDesc
cudaDeviceCanAccessPeer cudaDeviceDisablePeerAccess cudaDeviceEnablePeerAccess cudaMemcpyPeer cudaMemcpyPeerAsync
cudaCreateChannelDesc cudaCreateSurfaceObject cudaCreateTextureObject cudaDestroySurfaceObject
cudaDestroyTextureObject cudaGetChannelDesc cudaGetMipmappedArrayLevel cudaGetSurfaceObjectResourceDesc cudaGetTextureObjectResourceDesc
cudaGetTextureObjectTextureDesc cudaDeviceGetAttribute cudaDeviceGetDefaultMemPool cudaDeviceGetLimit cudaDeviceGetMemPool cudaDeviceGetStreamPriorityRange cudaDeviceReset cudaDeviceSetLimit cudaDeviceSetMemPool cudaDeviceSynchronize
cudaGetSymbolAddress cudaGetSymbolSize
cudaDriverGetVersion
cudaEventCreate cudaEventCreateWithFlags cudaEventDestroy cudaEventElapsedTime cudaEventQuery cudaEventRecord
cudaEventRecordWithFlags cudaEventSynchronize cudaFree cudaFreeArray cudaFreeAsync cudaFreeHost cudaFreeMipmappedArray cudaFuncGetAttributes cudaFuncSetAttribute cudaFuncSetCacheConfig cudaGetDevice
cudaGetDeviceCount cudaGetDeviceProperties cudaGetDriverEntryPoint cudaGetDriverEntryPointByVersion cudaGetErrorName cudaGetErrorString cudaGetLastError cudaHostAlloc
cudaHostGetDevicePointer cudaHostGetFlags cudaHostRegister cudaHostUnregister cudaIpcCloseMemHandle cudaIpcGetMemHandle cudaIpcOpenMemHandle cudaLaunchCooperativeKernel cudaLaunchKernel cudaLaunchKernelExC cudaLaunchHostFunc cudaMalloc
cudaMemGetInfo
cudaMalloc3DArray cudaMallocArray
cudaMallocAsync
cudaMallocHost
cudaMallocMipmappedArray cudaMallocPitch
cudaMallocManaged cudaMemAdvise cudaMemcpy cudaMemcpy2D cudaMemcpy2DArrayToArray cudaMemcpy2DAsync cudaMemcpy2DFromArray cudaMemcpy2DToArray cudaMemcpy2DToArrayAsync cudaMemcpy3D cudaMemcpy3DAsync cudaMemcpyAsync cudaMemcpyFromSymbol cudaMemcpyFromSymbolAsync cudaMemcpyToArray cudaMemcpyToSymbol cudaMemcpyToSymbolAsync cudaMemset cudaMemset2D cudaMemset2DAsync cudaMemsetAsync cudaMemPrefetchAsync
cudaMemPoolGetAttribute cudaMemPoolSetAttribute cudaMemPoolTrimTo cudaMemPoolGetAccess cudaMemPoolSetAccess
cudaMallocFromPoolAsync cudaMemPoolCreate cudaMemPoolDestroy cudaMemPoolExportToShareableHandle
cudaMemPoolImportFromShareableHandle cudaMemPoolExportPointer cudaMemPoolImportPointer
cuDestroyExternalMemory cuDestroyExternalSemaphore cuExternalMemoryGetMappedBuffer cuExternalMemoryGetMappedMipmappedArray cuImportExternalMemory
cuImportExternalSemaphore cuSignalExternalSemaphoresAsync cuWaitExternalSemaphoresAsync cudaDestroyExternalMemory cudaDestroyExternalSemaphore
cudaExternalMemoryGetMappedBuffer cudaImportExternalMemory cudaImportExternalSemaphore cudaSignalExternalSemaphoresAsync cudaWaitExternalSemaphoresAsync
cudaOccupancyAvailableDynamicSMemPerBlock cudaOccupancyMaxActiveBlocksPerMultiprocessor cudaOccupancyMaxActiveBlocksPerMultiprocessorWithFlags
cudaOccupancyMaxActiveClusters cudaOccupancyMaxPotentialClusterSize
cudaPeekAtLastError cudaPointerGetAttributes cudaRuntimeGetVersion cudaSetDevice cudaSetDeviceFlags cudaStreamAddCallback cudaStreamCreate
cudaGetDeviceFlags cudaInitDevice cudaSetValidDevices
cudaStreamCreateWithFlags cudaStreamCreateWithPriority cudaStreamDestroy cudaStreamGetCaptureInfo
cudaStreamGetFlags cudaStreamGetPriority cudaStreamIsCapturing cudaStreamQuery cudaStreamSynchronize cudaStreamWaitEvent cudaStreamGetAttribute cudaStreamSetAttribute cudaStreamCopyAttributes
cuGraphAddDependencies_v2 cuGraphAddEmptyNode cuGraphAddHostNode cuGraphAddKernelNode_v2 cuGraphAddMemAllocNode cuGraphAddMemFreeNode cuGraphAddMemcpyNode
cuGraphAddMemsetNode cuGraphClone cuGraphCreate cuGraphDebugDotPrint cuGraphDestroy cuGraphExecDestroy cuGraphExecKernelNodeSetParams_v2
cuGraphExecUpdate_v2 cuGraphGetNodes cuGraphGetRootNodes cuGraphInstantiateWithFlags cuGraphInstantiateWithParams cuGraphKernelNodeGetParams_v2 cuGraphLaunch cuGraphMemAllocNodeGetParams cuGraphMemFreeNodeGetParams cuGraphNodeGetDependencies_v2 cuGraphNodeGetType cuGraphUpload
cuGraphRetainUserObject cuUserObjectCreate cuUserObjectRelease cuGraphExecGetFlags
cuGraphAddNode_v2 cuGraphConditionalHandleCreate cuGraphNodeGetParams cuStreamUpdateCaptureDependencies_v2
cuStreamAttachMemAsync cuStreamBeginCaptureToGraph cuStreamBeginCapture_v2 cuStreamEndCapture cuThreadExchangeStreamCaptureMode
cudaGraphAddDependencies cudaGraphAddEmptyNode cudaGraphAddHostNode cudaGraphAddKernelNode cudaGraphAddMemAllocNode cudaGraphAddMemFreeNode cudaGraphAddMemcpyNode cudaGraphAddMemcpyNode1D
cudaGraphAddMemsetNode cudaGraphClone cudaGraphCreate cudaGraphDestroy cudaGraphExecDestroy cudaGraphExecKernelNodeSetParams
cudaGraphExecUpdate cudaGraphGetNodes cudaGraphGetRootNodes cudaGraphInstantiate cudaGraphInstantiateWithFlags cudaGraphLaunch
cudaGraphMemAllocNodeGetParams cudaGraphMemFreeNodeGetParams cudaDeviceGetGraphMemAttribute cudaDeviceSetGraphMemAttribute cudaDeviceGraphMemTrim
cudaGraphNodeGetDependencies cudaGraphRetainUserObject cudaUserObjectCreate cudaUserObjectRelease cudaThreadExchangeStreamCaptureMode
cudaDeviceGetPCIBusId cudaMalloc3D
cudaGraphAddNode cudaGraphConditionalHandleCreate cudaGraphConditionalHandleCreate_v2 cudaGraphNodeGetParams cudaGraphNodeGetType
cudaStreamBeginCaptureToGraph cudaStreamUpdateCaptureDependencies
cudaStreamAttachMemAsync cudaStreamBeginCapture cudaStreamEndCapture"""),
        // vendor libraries still request these older ABI names directly
        legacy = Vector(
          "cuGraphKernelNodeGetParams" -> "decltype(cuGraphKernelNodeGetParams_v2)",
          "cuStreamBatchMemOp"         -> "decltype(cuStreamBatchMemOp_v2)",
          "cuStreamWaitValue32"        -> "decltype(cuStreamWaitValue32_v2)"
        )
      ),
      Some(Boundary(
        Vector(
          Failure("CUresult", "CUDA_ERROR_OUT_OF_MEMORY", "CUDA_ERROR_UNKNOWN"),
          Failure("cudaError_t", "cudaErrorMemoryAllocation", "cudaErrorUnknown")
        ),
        aliases = Vector(
          "cuDeviceGetUuid"                -> "cuDeviceGetUuid_v2",
          "cuCtxCreate"                    -> "cuCtxCreate_v2",
          "cuCtxDetach"                    -> "cuCtxDestroy_v2",
          "cuCtxPushCurrent"               -> "cuCtxPushCurrent_v2",
          "cuCtxPopCurrent"                -> "cuCtxPopCurrent_v2",
          "cuDevicePrimaryCtxRelease"      -> "cuDevicePrimaryCtxRelease_v2",
          "cuDevicePrimaryCtxReset"        -> "cuDevicePrimaryCtxReset_v2",
          "cuDevicePrimaryCtxSetFlags"     -> "cuDevicePrimaryCtxSetFlags_v2",
          "cuMemHostRegister"              -> "cuMemHostRegister_v2",
          "cuMemGetMemPool"                -> "cuMemGetDefaultMemPool",
          "cuMemcpyHtoD_ptds"              -> "cuMemcpyHtoD_v2",
          "cuMemcpyHtoD_v2_ptds"           -> "cuMemcpyHtoD_v2",
          "cuMemcpyDtoH_ptds"              -> "cuMemcpyDtoH_v2",
          "cuMemcpyDtoH_v2_ptds"           -> "cuMemcpyDtoH_v2",
          "cuMemcpyDtoD_ptds"              -> "cuMemcpyDtoD_v2",
          "cuMemcpyDtoD_v2_ptds"           -> "cuMemcpyDtoD_v2",
          "cuMemsetD8_ptds"                -> "cuMemsetD8_v2",
          "cuMemsetD8_v2_ptds"             -> "cuMemsetD8_v2",
          "cuMemsetD16_ptds"               -> "cuMemsetD16_v2",
          "cuMemsetD16_v2_ptds"            -> "cuMemsetD16_v2",
          "cuMemsetD32_ptds"               -> "cuMemsetD32_v2",
          "cuMemsetD32_v2_ptds"            -> "cuMemsetD32_v2",
          "cuMemcpy_ptds"                  -> "cuMemcpy",
          "cuMemcpyAsync_ptsz"             -> "cuMemcpyAsync",
          "cuStreamBeginCapture_v2_ptsz"   -> "cuStreamBeginCapture_v2",
          "cuStreamGetCaptureInfo_v2_ptsz" -> "cuStreamGetCaptureInfo_v2",
          "cuStreamGetCaptureInfo_v3_ptsz" -> "cuStreamGetCaptureInfo_v3",
          "cuMemcpyHtoDAsync_ptsz"         -> "cuMemcpyHtoDAsync_v2",
          "cuMemcpyHtoDAsync_v2_ptsz"      -> "cuMemcpyHtoDAsync_v2",
          "cuMemcpyDtoHAsync_ptsz"         -> "cuMemcpyDtoHAsync_v2",
          "cuMemcpyDtoHAsync_v2_ptsz"      -> "cuMemcpyDtoHAsync_v2",
          "cuMemcpyDtoDAsync_ptsz"         -> "cuMemcpyDtoDAsync_v2",
          "cuMemcpyDtoDAsync_v2_ptsz"      -> "cuMemcpyDtoDAsync_v2",
          "cuMemsetD8Async_ptsz"           -> "cuMemsetD8Async",
          "cuMemsetD16Async_ptsz"          -> "cuMemsetD16Async",
          "cuMemsetD32Async_ptsz"          -> "cuMemsetD32Async",
          "cuMemcpy2DUnaligned_v2"         -> "cuMemcpy2D_v2",
          "cuMemcpy2DUnaligned"            -> "cuMemcpy2D",
          "cuLinkCreate"                   -> "cuLinkCreate_v2",
          "cuLinkAddData"                  -> "cuLinkAddData_v2",
          "cuLinkAddFile"                  -> "cuLinkAddFile_v2",
          "cuStreamDestroy"                -> "cuStreamDestroy_v2",
          "cuEventElapsedTime"             -> "cuEventElapsedTime_v2",
          "cuEventDestroy"                 -> "cuEventDestroy_v2",
          "cuStreamBeginCapture"           -> "cuStreamBeginCapture_v2"
        ),
        extras = Vector(
          Extra.of(
            "CUresult cuLaunchKernel_ptsz(CUfunction, unsigned int, unsigned int, unsigned int, unsigned int, unsigned int, unsigned int, unsigned int, CUstream, void **, void **)"
          ),
          Extra.of("CUresult cuArray3DCreate(CUarray *, const CUDA_ARRAY3D_DESCRIPTOR_v1 *)"),
          Extra.of("CUresult cuArray3DGetDescriptor(CUDA_ARRAY3D_DESCRIPTOR_v1 *, CUarray)"),
          Extra.of("CUresult cuArrayCreate(CUarray *, const CUDA_ARRAY_DESCRIPTOR_v1 *)"),
          Extra.of("CUresult cuArrayGetDescriptor(CUDA_ARRAY_DESCRIPTOR_v1 *, CUarray)"),
          Extra.of("CUresult cuCtxCreate_v2(CUcontext *, unsigned, CUdevice)"),
          Extra.of("CUresult cuCtxCreate_v3(CUcontext *, CUexecAffinityParam *, int, unsigned, CUdevice)"),
          Extra.of("cudaError_t __cudaGetKernel(cudaKernel_t *, const void *)"),
          Extra.of("cudaError_t __cudaLaunchKernel(cudaKernel_t, dim3, dim3, void **, size_t, cudaStream_t)"),
          Extra.of("cudaError_t __cudaPopCallConfiguration(dim3 *, dim3 *, size_t *, void *)"),
          Extra.of("unsigned __cudaPushCallConfiguration(dim3, dim3, size_t, CUstream_st *)"),
          Extra.of("void ** __cudaRegisterFatBinary(void *)"),
          Extra.of("void __cudaRegisterFatBinaryEnd(void **)"),
          Extra.of(
            "void __cudaRegisterFunction(void **, const char *, char *, const char *, int, uint3 *, uint3 *, dim3 *, dim3 *, int *)"
          ),
          Extra.of("void __cudaRegisterVar(void **, const char *, char *, const char *, int, size_t, int, int)"),
          Extra.of("void __cudaUnregisterFatBinary(void **)"),
          Extra.of("CUresult cuDeviceTotalMem(unsigned *, CUdevice)"),
          Extra.of("CUresult cuGetProcAddress(const char *, void **, int, cuuint64_t)"),
          Extra.of(
            "CUresult cuGraphAddKernelNode(CUgraphNode *, CUgraph, const CUgraphNode *, size_t, const CUDA_KERNEL_NODE_PARAMS_v1 *)"
          ),
          Extra.of(
            "CUresult cuGraphExecKernelNodeSetParams(CUgraphExec, CUgraphNode, const CUDA_KERNEL_NODE_PARAMS_v1 *)"
          ),
          Extra.of("CUresult cuGraphExecUpdate(CUgraphExec, CUgraph, CUgraphNode *, CUgraphExecUpdateResult *)"),
          Extra.of("CUresult cuGraphInstantiate(CUgraphExec *, CUgraph, CUgraphNode *, char *, size_t)"),
          Extra.of("CUresult cuGraphInstantiate_v2(CUgraphExec *, CUgraph, CUgraphNode *, char *, size_t)"),
          Extra.of("CUresult cuMemAdvise(CUdeviceptr, size_t, CUmem_advise, CUdevice)"),
          Extra.of("CUresult cuMemAllocHost(void **, unsigned)"),
          Extra.of("CUresult cuMemcpy2D(const CUDA_MEMCPY2D_v1 *)"),
          Extra.of("CUresult cuMemcpy2DAsync(const CUDA_MEMCPY2D_v1 *, CUstream)"),
          Extra.of("CUresult cuMemcpy3D(const CUDA_MEMCPY3D_v1 *)"),
          Extra.of("CUresult cuMemcpy3DAsync(const CUDA_MEMCPY3D_v1 *, CUstream)"),
          Extra.of("CUresult cuMemGetInfo(unsigned int *, unsigned int *)"),
          Extra.of("CUresult cuMemPrefetchAsync(CUdeviceptr, size_t, CUdevice, CUstream)"),
          Extra.of("CUresult cuModuleGetGlobal(CUdeviceptr_v1 *, unsigned *, CUmodule, const char *)"),
          Extra.of("CUresult cuProfilerStart()"),
          Extra.of("CUresult cuProfilerStop()"),
          Extra.of("CUresult cuStreamGetCaptureInfo(CUstream, CUstreamCaptureStatus *, cuuint64_t *)"),
          Extra.of(
            "CUresult cuStreamGetCaptureInfo_v2(CUstream, CUstreamCaptureStatus *, cuuint64_t *, CUgraph *, const CUgraphNode **, size_t *)"
          )
        ),
        handedOut = Vector(
          Extra.of("CUresult cudartGetModuleFromCubin(CUmodule *, const void *)"),
          Extra.of("CUresult cudartGetModuleFromCubinExt1(CUmodule *, const void *, void *, void *, unsigned)"),
          Extra.of("CUresult cudartGetModuleFromCubinExt2(const void *, CUmodule *, void *, void *, unsigned)")
        ),
        leading = Vector("#define __CUDA_API_VERSION_INTERNAL 1"),
        recorder = Some(Recorder(
          "cudaError_t",
          "gemstone_cuda_record_error",
          Vector(
            Unrecorded("cudaGetLastError"),
            Unrecorded("cudaPeekAtLastError"),
            Unrecorded("cudaStreamQuery", Vector("cudaErrorNotReady")),
            Unrecorded("cudaEventQuery", Vector("cudaErrorNotReady"))
          )
        ))
      ))
    ),
    Platform(
      "hip",
      Vector(Surface(
        "hip",
        Vector("hip/hip_runtime_api.h"),
        _.resolve("amd/hip/include"),
        upperCamelAfter("hip"),
        defines = Vector("__HIP_PLATFORM_AMD__=1")
      )),
      Coverage.Partial(
        Vector(Status("hipError_t", "hipErrorNotSupported", "gemstone_hip_unsupported")),
        names("""
hipArrayGetInfo hipCreateChannelDesc hipCreateSurfaceObject hipCreateTextureObject hipCtxCreate hipCtxGetCurrent
hipCtxDestroy hipCtxGetDevice hipCtxPopCurrent hipCtxPushCurrent hipCtxSetCurrent
hipDestroySurfaceObject hipDestroyTextureObject hipDeviceCanAccessPeer hipDeviceComputeCapability hipDeviceDisablePeerAccess
hipDeviceEnablePeerAccess hipDeviceGet hipDeviceGetAttribute hipDeviceGetByPCIBusId
hipDeviceGetDefaultMemPool hipDeviceGetLimit hipDeviceGetMemPool hipDeviceGetName hipDeviceGetP2PAttribute hipDeviceGetPCIBusId hipDeviceGetUuid
hipDeviceGetStreamPriorityRange
hipDevicePrimaryCtxGetState hipDevicePrimaryCtxRelease hipDevicePrimaryCtxReset hipDevicePrimaryCtxRetain hipDevicePrimaryCtxSetFlags
hipDeviceReset hipDeviceSetLimit hipDeviceSetMemPool
hipDeviceSynchronize hipDeviceTotalMem hipDriverGetVersion hipEventCreate hipEventCreateWithFlags hipEventDestroy
hipEventElapsedTime hipEventQuery hipEventRecord hipEventRecordWithFlags hipEventSynchronize hipExtGetLastError hipExtMallocWithFlags
hipFree hipFreeArray hipFreeAsync hipFreeHost hipFreeMipmappedArray hipFuncGetAttribute hipFuncGetAttributes hipFuncSetAttribute hipFuncSetCacheConfig hipFuncSetSharedMemConfig hipGetChannelDesc
hipGetDevice hipGetDeviceCount hipGetDevicePropertiesR0600 hipGetErrorName hipGetErrorString hipGetLastError
hipGetMipmappedArrayLevel hipGetProcAddress hipGetStreamDeviceId hipGetSymbolAddress hipGetSymbolSize
hipGraphDestroy hipGraphExecDestroy hipGraphInstantiate hipGraphLaunch
hipGraphAddDependencies hipGraphAddEmptyNode hipGraphAddHostNode hipGraphAddKernelNode hipGraphAddMemAllocNode hipGraphAddMemFreeNode hipGraphAddMemcpyNode
hipGraphAddMemcpyNode1D hipGraphAddMemsetNode hipGraphClone hipGraphCreate hipGraphExecKernelNodeSetParams
hipGraphExecUpdate hipGraphGetNodes hipGraphGetRootNodes hipGraphInstantiateWithFlags hipLaunchHostFunc
hipGraphMemAllocNodeGetParams hipGraphMemFreeNodeGetParams hipDeviceGetGraphMemAttribute hipDeviceSetGraphMemAttribute hipDeviceGraphMemTrim
hipMemPoolGetAccess hipMemPoolSetAccess
hipStreamSetAttribute hipStreamGetAttribute
hipStreamGetCaptureInfo hipStreamGetCaptureInfo_v2
hipHostAlloc hipHostFree hipHostGetDevicePointer hipHostGetFlags hipHostMalloc hipHostRegister hipHostUnregister hipInit hipIpcCloseMemHandle hipIpcGetMemHandle hipIpcOpenMemHandle
hipLaunchCooperativeKernel hipLaunchKernel hipMalloc hipMalloc3D hipMalloc3DArray hipMallocArray hipMallocAsync hipMallocFromPoolAsync hipMallocHost
hipMallocManaged hipMallocMipmappedArray hipMallocPitch hipMemAdvise hipMemAddressFree hipMemAddressReserve hipMemCreate hipMemExportToShareableHandle
hipMemGetAccess hipMemGetAllocationGranularity hipMemGetAllocationPropertiesFromHandle hipMemGetInfo hipMemImportFromShareableHandle hipMemMap hipMemPoolCreate hipMemPoolDestroy
hipMemPoolExportPointer hipMemPoolExportToShareableHandle hipMemPoolImportFromShareableHandle hipMemPoolImportPointer
hipDestroyExternalMemory hipDestroyExternalSemaphore hipExternalMemoryGetMappedBuffer hipExternalMemoryGetMappedMipmappedArray hipImportExternalMemory
hipImportExternalSemaphore hipSignalExternalSemaphoresAsync hipWaitExternalSemaphoresAsync
hipMemPoolGetAttribute hipMemPoolSetAttribute hipMemPoolTrimTo hipMemRelease hipMemRetainAllocationHandle hipMemSetAccess hipMemUnmap
hipMemcpy hipMemcpy2D
hipMemcpy2DAsync hipMemcpy2DFromArray hipMemcpy2DFromArrayAsync hipMemcpy2DToArray hipMemcpy2DToArrayAsync hipMemcpy3D
hipMemcpy3DAsync hipMemcpyAsync hipMemcpyAtoH hipMemcpyDtoD hipMemcpyDtoDAsync hipMemcpyDtoH hipMemcpyDtoHAsync
hipMemcpyFromArray hipMemcpyFromSymbol hipMemcpyFromSymbolAsync hipMemcpyHtoA hipMemcpyHtoD hipMemcpyHtoDAsync
hipMemcpyPeer hipMemcpyPeerAsync hipMemcpyToArray hipMemcpyToSymbol hipMemcpyToSymbolAsync hipMemcpyWithStream hipMemset hipMemsetAsync hipMemsetD32
hipMemsetD8 hipMemsetD8Async hipMemsetD16 hipMemsetD16Async hipMemsetD32Async hipModuleGetFunction hipModuleGetFunctionCount hipModuleGetGlobal hipModuleLaunchCooperativeKernel hipModuleLaunchKernel
hipModuleLoad hipModuleLoadData hipModuleLoadDataEx hipModuleLoadFatBinary hipModuleOccupancyMaxActiveBlocksPerMultiprocessor
hipModuleOccupancyMaxPotentialBlockSize hipModuleUnload hipOccupancyMaxActiveBlocksPerMultiprocessor hipOccupancyMaxActiveBlocksPerMultiprocessorWithFlags
hipOccupancyMaxPotentialBlockSize
hipPeekAtLastError hipPointerGetAttribute hipPointerGetAttributes hipRuntimeGetVersion hipSetDevice hipStreamAddCallback
hipStreamBeginCapture hipStreamCreate hipStreamCreateWithFlags hipStreamCreateWithPriority hipStreamDestroy
hipStreamEndCapture hipStreamGetDevice hipStreamGetFlags hipStreamGetPriority hipStreamIsCapturing hipStreamQuery hipStreamSynchronize hipStreamWaitEvent
hipThreadExchangeStreamCaptureMode
hipDeviceSetCacheConfig hipDrvGetErrorString hipDrvLaunchKernelEx hipExtLaunchKernel
hipExtStreamCreateWithCUMask hipExtStreamGetCUMask hipGraphAddEventRecordNode hipGraphDebugDotPrint
hipGraphNodeGetDependencies hipGraphReleaseUserObject hipGraphRetainUserObject hipIpcGetEventHandle
hipIpcOpenEventHandle hipKernelNameRef hipKernelNameRefByPtr hipMemGetAddressRange hipMemPtrGetInfo
hipStreamUpdateCaptureDependencies hipStreamWaitValue32 hipStreamWaitValue64 hipStreamWriteValue32
hipStreamWriteValue64 hipUserObjectCreate hipUserObjectRelease hipUserObjectRetain"""),
        legacy = Vector(
          "hipKernelGetLibrary",
          "hipKernelGetName",
          "hipLibraryEnumerateKernels",
          "hipOccupancyAvailableDynamicSMemPerBlock",
          "hipStreamCopyAttributes"
        ).map(_ -> "hipError_t()"),
        // the pinned headers overload some entry points, so aliases cannot take the declared type
        erased = true
      ),
      Some(Boundary(
        Vector(Failure("hipError_t", "hipErrorOutOfMemory", "hipErrorUnknown")),
        extras = Vector(
          Extra.of(
            "hipError_t hipExtModuleLaunchKernel(hipFunction_t, uint32_t, uint32_t, uint32_t, uint32_t, uint32_t, uint32_t, size_t, hipStream_t, void **, void **, hipEvent_t, hipEvent_t, uint32_t)"
          ),
          Extra.of("hipError_t hipGetDeviceProperties(void *, int)"),
          Extra.of("hipError_t __hipPopCallConfiguration(dim3 *, dim3 *, size_t *, hipStream_t *)"),
          Extra.of("hipError_t __hipPushCallConfiguration(dim3, dim3, size_t, hipStream_t)"),
          Extra.of("void ** __hipRegisterFatBinary(const void *)"),
          Extra.of(
            "void __hipRegisterFunction(void **, const void *, char *, const char *, unsigned int, uint3 *, uint3 *, dim3 *, dim3 *, int *)"
          ),
          Extra.of("void __hipRegisterVar(void **, void *, char *, char *, int, size_t, int, int)"),
          Extra.of("void __hipUnregisterFatBinary(void **)")
        ),
        trailing = Vector("#undef hipGetDeviceProperties"),
        renamed = Vector("hipCreateChannelDesc", "hipMallocFromPoolAsync")
      ))
    ),
    Platform(
      "hsa",
      Vector(Surface(
        "hsa",
        Vector("hsa.h", "hsa_ext_amd.h"),
        _.resolve("amd/hsa/runtime/hsa-runtime/inc"),
        lowerSnakeAfter("hsa_")
      )),
      Coverage.Partial(
        Vector(Status(
          "hsa_status_t",
          "static_cast<hsa_status_t>(HSA_STATUS_ERROR_NOT_SUPPORTED)",
          "gemstone_hsa_unsupported"
        )),
        names("""
hsa_agent_extension_supported hsa_agent_get_info hsa_agent_iterate_isas hsa_agent_iterate_regions
hsa_agent_major_extension_supported hsa_amd_agent_iterate_memory_pools hsa_amd_agent_memory_pool_get_info
hsa_amd_agents_allow_access hsa_amd_memory_async_copy hsa_amd_memory_async_copy_on_engine
hsa_amd_ipc_memory_attach hsa_amd_ipc_memory_create hsa_amd_ipc_memory_detach
hsa_amd_memory_copy_engine_status hsa_amd_memory_fill hsa_amd_memory_get_preferred_copy_engine hsa_amd_memory_lock
hsa_amd_memory_lock_to_pool hsa_amd_memory_pool_allocate hsa_amd_memory_pool_free hsa_amd_memory_pool_get_info
hsa_amd_memory_unlock hsa_amd_pointer_info hsa_amd_profiling_async_copy_enable hsa_amd_profiling_get_async_copy_time
hsa_amd_profiling_get_dispatch_time hsa_amd_profiling_set_profiler_enabled hsa_amd_register_system_event_handler
hsa_amd_signal_async_handler hsa_amd_signal_create hsa_amd_signal_value_pointer hsa_amd_signal_wait_all
hsa_amd_signal_wait_any hsa_amd_svm_attributes_set hsa_code_object_deserialize hsa_code_object_destroy
hsa_code_object_reader_create_from_file hsa_code_object_reader_create_from_memory hsa_code_object_reader_destroy
hsa_executable_create hsa_executable_create_alt hsa_executable_destroy hsa_executable_freeze
hsa_executable_get_symbol hsa_executable_get_symbol_by_name hsa_executable_load_agent_code_object
hsa_executable_load_code_object hsa_executable_load_program_code_object hsa_executable_symbol_get_info
hsa_executable_validate hsa_ext_image_clear hsa_ext_image_copy hsa_ext_image_create hsa_ext_image_create_with_layout
hsa_ext_image_data_get_info hsa_ext_image_data_get_info_with_layout hsa_ext_image_destroy hsa_ext_image_export
hsa_ext_image_get_capability hsa_ext_image_get_capability_with_layout hsa_ext_image_import hsa_init
hsa_isa_compatible hsa_isa_from_name hsa_isa_get_info hsa_isa_get_info_alt hsa_iterate_agents hsa_memory_allocate
hsa_memory_assign_agent hsa_memory_copy hsa_memory_deregister hsa_memory_free hsa_memory_register
hsa_queue_add_write_index_acq_rel hsa_queue_add_write_index_acquire hsa_queue_add_write_index_relaxed
hsa_queue_add_write_index_release hsa_queue_add_write_index_scacq_screl hsa_queue_add_write_index_scacquire
hsa_queue_add_write_index_screlease hsa_queue_cas_write_index_acq_rel hsa_queue_cas_write_index_acquire
hsa_queue_cas_write_index_relaxed hsa_queue_cas_write_index_release hsa_queue_cas_write_index_scacq_screl
hsa_queue_cas_write_index_scacquire hsa_queue_cas_write_index_screlease hsa_queue_create hsa_queue_destroy
hsa_queue_inactivate hsa_queue_load_read_index_acquire hsa_queue_load_read_index_relaxed
hsa_queue_load_read_index_scacquire hsa_queue_load_write_index_acquire hsa_queue_load_write_index_relaxed
hsa_queue_load_write_index_scacquire hsa_queue_store_read_index_relaxed hsa_queue_store_read_index_release
hsa_queue_store_read_index_screlease hsa_queue_store_write_index_relaxed hsa_queue_store_write_index_release
hsa_queue_store_write_index_screlease hsa_region_get_info hsa_shut_down hsa_signal_add_acq_rel
hsa_signal_add_acquire hsa_signal_add_relaxed hsa_signal_add_release hsa_signal_add_scacq_screl
hsa_signal_add_scacquire hsa_signal_add_screlease hsa_signal_and_acq_rel hsa_signal_and_acquire
hsa_signal_and_relaxed hsa_signal_and_release hsa_signal_and_scacq_screl hsa_signal_and_scacquire
hsa_signal_and_screlease hsa_signal_cas_acq_rel hsa_signal_cas_acquire hsa_signal_cas_relaxed hsa_signal_cas_release
hsa_signal_cas_scacq_screl hsa_signal_cas_scacquire hsa_signal_cas_screlease hsa_signal_create hsa_signal_destroy
hsa_signal_exchange_acq_rel hsa_signal_exchange_acquire hsa_signal_exchange_relaxed hsa_signal_exchange_release
hsa_signal_exchange_scacq_screl hsa_signal_exchange_scacquire hsa_signal_exchange_screlease hsa_signal_load_acquire
hsa_signal_load_relaxed hsa_signal_load_scacquire hsa_signal_or_acq_rel hsa_signal_or_acquire hsa_signal_or_relaxed
hsa_signal_or_release hsa_signal_or_scacq_screl hsa_signal_or_scacquire hsa_signal_or_screlease
hsa_signal_silent_store_relaxed hsa_signal_silent_store_screlease hsa_signal_store_relaxed hsa_signal_store_release
hsa_signal_store_screlease hsa_signal_subtract_acq_rel hsa_signal_subtract_acquire hsa_signal_subtract_relaxed
hsa_signal_subtract_release hsa_signal_subtract_scacq_screl hsa_signal_subtract_scacquire
hsa_signal_subtract_screlease hsa_signal_wait_acquire hsa_signal_wait_relaxed hsa_signal_wait_scacquire
hsa_signal_xor_acq_rel hsa_signal_xor_acquire hsa_signal_xor_relaxed hsa_signal_xor_release
hsa_signal_xor_scacq_screl hsa_signal_xor_scacquire hsa_signal_xor_screlease hsa_status_string
hsa_system_extension_supported hsa_system_get_info hsa_system_get_major_extension_table
hsa_system_major_extension_supported""")
      ),
      Some(Boundary(
        Vector(Failure("hsa_status_t", "HSA_STATUS_ERROR_OUT_OF_RESOURCES", "HSA_STATUS_ERROR")),
        extras = Vector(
          Extra.of(
            "hsa_status_t gemstone_hsa_executable_write_global(hsa_executable_t, const char *, const void *, size_t, size_t)"
          ),
          Extra.of(
            "hsa_status_t gemstone_hsa_memory_copy_pitched(void *, size_t, size_t, const void *, size_t, size_t, size_t, size_t, size_t)"
          ),
          Extra.of("hsa_status_t gemstone_hsa_revoke_allocation_access(void *, uint32_t)"),
          Extra.libc("int gemstone_access(const char *, int)", Some("access")),
          Extra.libc("int gemstone_faccessat(int, const char *, int, int)", Some("faccessat")),
          Extra.libc("int gemstone_fstatat(int, const char *, struct stat *, int)", Some("fstatat")),
          Extra.libc("int gemstone_fstatat64(int, const char *, struct stat64 *, int)", Some("fstatat64")),
          Extra.libc("int gemstone_lstat(const char *, struct stat *)", Some("lstat")),
          Extra.libc("int gemstone_lstat64(const char *, struct stat64 *)", Some("lstat64")),
          Extra.libc("int gemstone_stat(const char *, struct stat *)", Some("stat")),
          Extra.libc("int gemstone_stat64(const char *, struct stat64 *)", Some("stat64")),
          Extra.libc("int open(const char *, int, ...)"),
          Extra.libc("int open64(const char *, int, ...)"),
          Extra.libc("int openat(int, const char *, int, ...)"),
          Extra.libc("int openat64(int, const char *, int, ...)")
        )
      ))
    ),
    Platform(
      "hsakmt",
      Vector(Surface(
        "hsakmt",
        Vector("hsakmt/hsakmt.h"),
        _.resolve("amd/hsa/libhsakmt/include"),
        upperCamelAfter("hsaKmt")
      )),
      Coverage.Partial(
        Vector(Status("HSAKMT_STATUS", "HSAKMT_STATUS_NOT_SUPPORTED", "gemstone_hsakmt_unsupported")),
        names("""
hsaKmtAcquireSystemProperties hsaKmtAllocMemory hsaKmtAllocMemoryAlign hsaKmtAvailableMemory hsaKmtCloseKFD
hsaKmtCreateEvent hsaKmtCreateQueue hsaKmtCreateQueueExt hsaKmtDeregisterMemory hsaKmtDestroyEvent
hsaKmtDestroyQueue hsaKmtFreeMemory hsaKmtGetAMDGPUDeviceHandle hsaKmtGetClockCounters hsaKmtGetNodeCacheProperties
hsaKmtGetNodeIoLinkProperties hsaKmtGetNodeMemoryProperties hsaKmtGetNodeProperties hsaKmtGetQueueInfo
hsaKmtGetRuntimeCapabilities hsaKmtGetTileConfig hsaKmtGetVersion hsaKmtGetXNACKMode hsaKmtMapMemoryToGPU
hsaKmtMapMemoryToGPUNodes hsaKmtModelEnabled hsaKmtOpenKFD hsaKmtQueryEventState hsaKmtQueryPointerInfo
hsaKmtRegisterMemory hsaKmtRegisterMemoryToNodes hsaKmtRegisterMemoryWithFlags hsaKmtReleaseSystemProperties
hsaKmtResetEvent hsaKmtRuntimeDisable hsaKmtRuntimeEnable hsaKmtSVMSetAttr hsaKmtSetEvent hsaKmtSetMemoryPolicy
hsaKmtSetMemoryUserData hsaKmtSetQueueCUMask hsaKmtSetTrapHandler hsaKmtSetXNACKMode hsaKmtUnmapMemoryToGPU
hsaKmtUpdateQueue hsaKmtWaitOnEvent hsaKmtWaitOnEvent_Ext hsaKmtWaitOnMultipleEvents hsaKmtWaitOnMultipleEvents_Ext""")
      ),
      Some(Boundary(Vector(Failure("HSAKMT_STATUS", "HSAKMT_STATUS_NO_MEMORY", "HSAKMT_STATUS_ERROR"))))
    ),
    Platform(
      "levelzero",
      Vector(Surface(
        "level-zero-ddi",
        Vector("ze_ddi.h", "zes_ddi.h", "zet_ddi.h"),
        _.resolve("oneapi/level-zero/include"),
        name => name.endsWith("ProcAddrTable") && Vector("zeGet", "zesGet", "zetGet").exists(name.startsWith(_)),
        dispatchTables = name => name.matches("_zet?s?_.*_dditable_t")
      )),
      Coverage.Complete,
      Some(Boundary(
        Vector(Failure("ze_result_t", "ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY", "ZE_RESULT_ERROR_UNKNOWN")),
        extras = Vector(
          Extra.of("ze_result_t zeKernelSetGlobalOffsetExp(ze_kernel_handle_t, uint32_t, uint32_t, uint32_t)")
        ),
        tableStatus = Some("ze_result_t")
      ))
    ),
    Platform(
      "opencl",
      Vector(Surface(
        "opencl",
        Vector("CL/cl_icd.h", "CL/cl_ext.h", "CL/cl_gl.h"),
        _.resolve("khronos/opencl"),
        upperCamelAfter("cl"),
        defines = "CL_TARGET_OPENCL_VERSION=300" +:
          Vector("1_0", "1_1", "1_2", "2_0", "2_1", "2_2").map(version =>
            s"CL_USE_DEPRECATED_OPENCL_${version}_APIS=1"
          ),
        dispatchTable = Some("_cl_icd_dispatch")
      )),
      Coverage.Partial(
        Vector(Status("cl_int", "CL_INVALID_OPERATION", "gemstone_opencl_unsupported")),
        names("""
clBuildProgram clCloneKernel clCompileProgram clCreateBuffer clCreateBufferWithProperties clCreateCommandQueue
clCreateCommandQueueWithProperties clCreateCommandQueueWithPropertiesKHR clCreateContext clCreateContextFromType clCreateImage clCreateImage2D clCreateImage3D clCreateImageWithProperties clCreateSampler
clCreateSamplerWithProperties
clCreateKernel clCreateKernelsInProgram clCreatePipe clCreateProgramWithBinary clCreateProgramWithIL
clCreateProgramWithSource clCreateSubBuffer clCreateSubDevices clCreateUserEvent clDeviceMemAllocINTEL clEnqueueBarrierWithWaitList
clEnqueueCopyBuffer clEnqueueCopyBufferRect clEnqueueCopyBufferToImage clEnqueueCopyImage
clEnqueueCopyImageToBuffer clEnqueueFillImage clEnqueueMapImage clEnqueueFillBuffer clEnqueueMapBuffer clEnqueueMarkerWithWaitList
clEnqueueMemAdviseINTEL clEnqueueMemFillINTEL clEnqueueMemcpyINTEL clEnqueueMigrateMemObjects clEnqueueNDRangeKernel
clEnqueueReadBuffer clEnqueueReadBufferRect clEnqueueReadImage clEnqueueSVMFree clEnqueueSVMMap clEnqueueSVMMemFill clEnqueueSVMMemcpy
clEnqueueSVMMigrateMem clEnqueueSVMUnmap clEnqueueTask clEnqueueUnmapMemObject clEnqueueWriteBuffer
clEnqueueWriteBufferRect clEnqueueWriteImage clFinish clFlush clGetCommandQueueInfo clGetContextInfo clGetDeviceAndHostTimer
clGetDeviceIDs clGetDeviceInfo clGetEventInfo clGetEventProfilingInfo clGetExtensionFunctionAddress
clGetExtensionFunctionAddressForPlatform clGetHostTimer clGetImageInfo clGetImageRequirementsInfoEXT clGetKernelArgInfo clGetKernelInfo
clGetKernelSubGroupInfo clGetKernelSubGroupInfoKHR clGetKernelSuggestedLocalWorkSizeKHR clGetKernelWorkGroupInfo clGetMemAllocInfoINTEL
clGetMemObjectInfo clGetPipeInfo clGetPlatformIDs clGetPlatformInfo clGetProgramBuildInfo clGetProgramInfo clGetSamplerInfo
clGetSupportedImageFormats clHostMemAllocINTEL clIcdGetFunctionAddressForPlatformKHR clIcdGetPlatformIDsKHR
clIcdSetPlatformDispatchDataKHR clLinkProgram clMemBlockingFreeINTEL clMemFreeINTEL clReleaseCommandQueue
clReleaseContext clReleaseDevice clReleaseEvent clReleaseKernel clReleaseMemObject clReleaseProgram clReleaseSampler
clRetainCommandQueue clRetainContext clRetainDevice clRetainEvent clRetainKernel clRetainMemObject clRetainProgram clRetainSampler
clSVMAlloc clSVMFree clSetCommandQueueProperty clSetContextDestructorCallback clSetDefaultDeviceCommandQueue
clSetEventCallback clSetKernelArg clSetKernelArgMemPointerINTEL clSetKernelArgSVMPointer clSetKernelExecInfo
clSetMemObjectDestructorCallback clSetProgramReleaseCallback clSetProgramSpecializationConstant clSetUserEventStatus
clSharedMemAllocINTEL clUnloadCompiler clUnloadPlatformCompiler clWaitForEvents""")
      ),
      Some(Boundary(Vector(Failure("cl_int", "CL_OUT_OF_HOST_MEMORY", "CL_OUT_OF_RESOURCES"))))
    ),
    Platform(
      "nvml",
      Vector(Surface(
        "nvml",
        Vector("nvml.h"),
        nvmlInclude,
        upperCamelAfter("nvml"),
        defines = Vector("NVML_NO_UNVERSIONED_FUNC_DEFS=1")
      )),
      Coverage.Partial(
        Vector(Status("nvmlReturn_t", "NVML_ERROR_NOT_SUPPORTED", "gemstone_nvml_unsupported")),
        names("""
nvmlDeviceGetBoardPartNumber
nvmlDeviceGetBrand
nvmlDeviceGetClockInfo
nvmlDeviceGetComputeMode
nvmlDeviceGetComputeRunningProcesses
nvmlDeviceGetComputeRunningProcesses_v2
nvmlDeviceGetComputeRunningProcesses_v3
nvmlDeviceGetCount
nvmlDeviceGetCount_v2
nvmlDeviceGetCudaComputeCapability
nvmlDeviceGetDisplayMode
nvmlDeviceGetEnforcedPowerLimit
nvmlDeviceGetGraphicsRunningProcesses
nvmlDeviceGetGraphicsRunningProcesses_v2
nvmlDeviceGetGraphicsRunningProcesses_v3
nvmlDeviceGetHandleByIndex
nvmlDeviceGetHandleByIndex_v2
nvmlDeviceGetHandleByPciBusId
nvmlDeviceGetHandleByPciBusId_v2
nvmlDeviceGetHandleByUUID
nvmlDeviceGetIndex
nvmlDeviceGetInforomImageVersion
nvmlDeviceGetInforomVersion
nvmlDeviceGetMPSComputeRunningProcesses
nvmlDeviceGetMPSComputeRunningProcesses_v2
nvmlDeviceGetMPSComputeRunningProcesses_v3
nvmlDeviceGetMaxClockInfo
nvmlDeviceGetMaxMigDeviceCount
nvmlDeviceGetMemoryInfo
nvmlDeviceGetMemoryInfo_v2
nvmlDeviceGetName
nvmlDeviceGetNumGpuCores
nvmlDeviceGetPciInfo
nvmlDeviceGetPciInfoExt
nvmlDeviceGetPciInfo_v2
nvmlDeviceGetPciInfo_v3
nvmlDeviceGetPerformanceState
nvmlDeviceGetPersistenceMode
nvmlDeviceGetPowerManagementDefaultLimit
nvmlDeviceGetPowerManagementLimit
nvmlDeviceGetPowerManagementMode
nvmlDeviceGetPowerState
nvmlDeviceGetSerial
nvmlDeviceGetSupportedEventTypes
nvmlDeviceGetUUID
nvmlDeviceGetUtilizationRates
nvmlDeviceGetVbiosVersion
nvmlDeviceIsMigDeviceHandle
nvmlDeviceRegisterEvents
nvmlErrorString
nvmlEventSetCreate
nvmlEventSetFree
nvmlEventSetWait
nvmlEventSetWait_v2
nvmlInit
nvmlInitWithFlags
nvmlInit_v2
nvmlShutdown
nvmlSystemGetCudaDriverVersion
nvmlSystemGetCudaDriverVersion_v2
nvmlSystemGetDriverVersion
nvmlSystemGetNVMLVersion
nvmlSystemGetProcessName""")
      ),
      Some(Boundary(
        Vector(Failure("nvmlReturn_t", "NVML_ERROR_MEMORY", "NVML_ERROR_UNKNOWN")),
        extras = Vector(Extra.of("nvmlReturn_t nvmlInternalGetExportTable(const void **, const void *)"))
      ))
    ),
    Platform(
      "rocm_smi",
      Vector(Surface(
        "rocm_smi",
        Vector("rocm_smi/rocm_smi.h"),
        rocmSmiInclude,
        _.startsWith("rsmi_")
      )),
      Coverage.Partial(
        Vector(Status("rsmi_status_t", "RSMI_STATUS_NOT_SUPPORTED", "gemstone_rocm_smi_unsupported")),
        names("""
rsmi_compute_process_gpus_get
rsmi_compute_process_info_by_device_get
rsmi_compute_process_info_by_pid_get
rsmi_compute_process_info_get
rsmi_dev_brand_get
rsmi_dev_busy_percent_get
rsmi_dev_drm_render_minor_get
rsmi_dev_fan_speed_get
rsmi_dev_gpu_clk_freq_get
rsmi_dev_guid_get
rsmi_dev_id_get
rsmi_dev_market_name_get
rsmi_dev_memory_busy_percent_get
rsmi_dev_memory_total_get
rsmi_dev_memory_usage_get
rsmi_dev_name_get
rsmi_dev_node_id_get
rsmi_dev_partition_id_get
rsmi_dev_pci_bandwidth_get
rsmi_dev_pci_id_get
rsmi_dev_power_get
rsmi_dev_revision_get
rsmi_dev_sku_get
rsmi_dev_subsystem_id_get
rsmi_dev_subsystem_name_get
rsmi_dev_subsystem_vendor_id_get
rsmi_dev_target_graphics_version_get
rsmi_dev_temp_metric_get
rsmi_dev_unique_id_get
rsmi_dev_vbios_version_get
rsmi_dev_vendor_id_get
rsmi_dev_vendor_name_get
rsmi_dev_volt_metric_get
rsmi_dev_xgmi_error_status
rsmi_init
rsmi_num_monitor_devices
rsmi_shut_down
rsmi_status_string
rsmi_version_get
rsmi_version_str_get""")
      ),
      Some(Boundary(Vector(Failure("rsmi_status_t", "RSMI_STATUS_OUT_OF_RESOURCES", "RSMI_STATUS_UNKNOWN_ERROR"))))
    ),
    Platform(
      "amd_smi",
      Vector(Surface(
        "amd_smi",
        Vector("amd_smi/amdsmi.h"),
        amdSmiInclude,
        _.startsWith("amdsmi_"),
        defines = Vector("ENABLE_ESMI_LIB")
      )),
      Coverage.Partial(
        Vector(Status("amdsmi_status_t", "AMDSMI_STATUS_NOT_SUPPORTED", "gemstone_amd_smi_unsupported")),
        names("""
amdsmi_get_clock_info
amdsmi_get_gpu_asic_info
amdsmi_get_gpu_bdf_id
amdsmi_get_gpu_board_info
amdsmi_get_gpu_busy_percent
amdsmi_get_gpu_compute_process_info
amdsmi_get_gpu_device_bdf
amdsmi_get_gpu_device_uuid
amdsmi_get_gpu_driver_info
amdsmi_get_gpu_kfd_info
amdsmi_get_gpu_memory_total
amdsmi_get_gpu_memory_usage
amdsmi_get_gpu_pci_bandwidth
amdsmi_get_gpu_process_list
amdsmi_get_gpu_revision
amdsmi_get_gpu_subsystem_id
amdsmi_get_gpu_vbios_info
amdsmi_get_gpu_vram_info
amdsmi_get_gpu_vram_usage
amdsmi_get_lib_version
amdsmi_get_pcie_info
amdsmi_get_power_info
amdsmi_get_processor_handle_from_bdf
amdsmi_get_processor_handles
amdsmi_get_processor_type
amdsmi_get_socket_handles
amdsmi_get_socket_info
amdsmi_get_temp_metric
amdsmi_init
amdsmi_shut_down
amdsmi_status_code_to_string""")
      ),
      Some(Boundary(
        Vector(Failure("amdsmi_status_t", "AMDSMI_STATUS_OUT_OF_RESOURCES", "AMDSMI_STATUS_UNKNOWN_ERROR")),
        extras = Vector(Extra.of("void amdsmi_free_name_value_pairs(void *)"))
      ))
    ),
    Platform(
      "vulkan",
      Vector(Surface(
        "vulkan",
        Vector("vulkan/vulkan.h"),
        _.resolve("khronos/vulkan/include"),
        upperCamelAfter("vk"),
        defines = Vector("VK_ENABLE_BETA_EXTENSIONS=1")
      )),
      Coverage.Vulkan
    )
  )
}
