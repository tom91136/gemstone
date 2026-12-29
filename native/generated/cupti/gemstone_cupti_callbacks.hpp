/* Generated from the CUPTI callback headers. Regenerate with: sbt codegen */
#pragma once
#include <array>
#include <cstdint>

#if !defined(__cuda_cuda_h__) && !defined(__CUDA_API_VERSION_INTERNAL)
#define __CUDA_API_VERSION_INTERNAL 1
#endif
#include <cuda.h>

namespace gemstone::cuda::cupti {

enum class DriverCallback : uint32_t {
  Callback_INVALID = 0,
  Callback_cuInit = 1,
  Callback_cuDriverGetVersion = 2,
  Callback_cuDeviceGet = 3,
  Callback_cuDeviceGetCount = 4,
  Callback_cuDeviceGetName = 5,
  Callback_cuDeviceComputeCapability = 6,
  Callback_cuDeviceTotalMem = 7,
  Callback_cuDeviceGetProperties = 8,
  Callback_cuDeviceGetAttribute = 9,
  Callback_cuCtxCreate = 10,
  Callback_cuCtxDestroy = 11,
  Callback_cuCtxAttach = 12,
  Callback_cuCtxDetach = 13,
  Callback_cuCtxPushCurrent = 14,
  Callback_cuCtxPopCurrent = 15,
  Callback_cuCtxGetDevice = 16,
  Callback_cuCtxSynchronize = 17,
  Callback_cuModuleLoad = 18,
  Callback_cuModuleLoadData = 19,
  Callback_cuModuleLoadDataEx = 20,
  Callback_cuModuleLoadFatBinary = 21,
  Callback_cuModuleUnload = 22,
  Callback_cuModuleGetFunction = 23,
  Callback_cuModuleGetGlobal = 24,
  Callback_cu64ModuleGetGlobal = 25,
  Callback_cuModuleGetTexRef = 26,
  Callback_cuMemGetInfo = 27,
  Callback_cu64MemGetInfo = 28,
  Callback_cuMemAlloc = 29,
  Callback_cu64MemAlloc = 30,
  Callback_cuMemAllocPitch = 31,
  Callback_cu64MemAllocPitch = 32,
  Callback_cuMemFree = 33,
  Callback_cu64MemFree = 34,
  Callback_cuMemGetAddressRange = 35,
  Callback_cu64MemGetAddressRange = 36,
  Callback_cuMemAllocHost = 37,
  Callback_cuMemFreeHost = 38,
  Callback_cuMemHostAlloc = 39,
  Callback_cuMemHostGetDevicePointer = 40,
  Callback_cu64MemHostGetDevicePointer = 41,
  Callback_cuMemHostGetFlags = 42,
  Callback_cuMemcpyHtoD = 43,
  Callback_cu64MemcpyHtoD = 44,
  Callback_cuMemcpyDtoH = 45,
  Callback_cu64MemcpyDtoH = 46,
  Callback_cuMemcpyDtoD = 47,
  Callback_cu64MemcpyDtoD = 48,
  Callback_cuMemcpyDtoA = 49,
  Callback_cu64MemcpyDtoA = 50,
  Callback_cuMemcpyAtoD = 51,
  Callback_cu64MemcpyAtoD = 52,
  Callback_cuMemcpyHtoA = 53,
  Callback_cuMemcpyAtoH = 54,
  Callback_cuMemcpyAtoA = 55,
  Callback_cuMemcpy2D = 56,
  Callback_cuMemcpy2DUnaligned = 57,
  Callback_cuMemcpy3D = 58,
  Callback_cu64Memcpy3D = 59,
  Callback_cuMemcpyHtoDAsync = 60,
  Callback_cu64MemcpyHtoDAsync = 61,
  Callback_cuMemcpyDtoHAsync = 62,
  Callback_cu64MemcpyDtoHAsync = 63,
  Callback_cuMemcpyDtoDAsync = 64,
  Callback_cu64MemcpyDtoDAsync = 65,
  Callback_cuMemcpyHtoAAsync = 66,
  Callback_cuMemcpyAtoHAsync = 67,
  Callback_cuMemcpy2DAsync = 68,
  Callback_cuMemcpy3DAsync = 69,
  Callback_cu64Memcpy3DAsync = 70,
  Callback_cuMemsetD8 = 71,
  Callback_cu64MemsetD8 = 72,
  Callback_cuMemsetD16 = 73,
  Callback_cu64MemsetD16 = 74,
  Callback_cuMemsetD32 = 75,
  Callback_cu64MemsetD32 = 76,
  Callback_cuMemsetD2D8 = 77,
  Callback_cu64MemsetD2D8 = 78,
  Callback_cuMemsetD2D16 = 79,
  Callback_cu64MemsetD2D16 = 80,
  Callback_cuMemsetD2D32 = 81,
  Callback_cu64MemsetD2D32 = 82,
  Callback_cuFuncSetBlockShape = 83,
  Callback_cuFuncSetSharedSize = 84,
  Callback_cuFuncGetAttribute = 85,
  Callback_cuFuncSetCacheConfig = 86,
  Callback_cuArrayCreate = 87,
  Callback_cuArrayGetDescriptor = 88,
  Callback_cuArrayDestroy = 89,
  Callback_cuArray3DCreate = 90,
  Callback_cuArray3DGetDescriptor = 91,
  Callback_cuTexRefCreate = 92,
  Callback_cuTexRefDestroy = 93,
  Callback_cuTexRefSetArray = 94,
  Callback_cuTexRefSetAddress = 95,
  Callback_cu64TexRefSetAddress = 96,
  Callback_cuTexRefSetAddress2D = 97,
  Callback_cu64TexRefSetAddress2D = 98,
  Callback_cuTexRefSetFormat = 99,
  Callback_cuTexRefSetAddressMode = 100,
  Callback_cuTexRefSetFilterMode = 101,
  Callback_cuTexRefSetFlags = 102,
  Callback_cuTexRefGetAddress = 103,
  Callback_cu64TexRefGetAddress = 104,
  Callback_cuTexRefGetArray = 105,
  Callback_cuTexRefGetAddressMode = 106,
  Callback_cuTexRefGetFilterMode = 107,
  Callback_cuTexRefGetFormat = 108,
  Callback_cuTexRefGetFlags = 109,
  Callback_cuParamSetSize = 110,
  Callback_cuParamSeti = 111,
  Callback_cuParamSetf = 112,
  Callback_cuParamSetv = 113,
  Callback_cuParamSetTexRef = 114,
  Callback_cuLaunch = 115,
  Callback_cuLaunchGrid = 116,
  Callback_cuLaunchGridAsync = 117,
  Callback_cuEventCreate = 118,
  Callback_cuEventRecord = 119,
  Callback_cuEventQuery = 120,
  Callback_cuEventSynchronize = 121,
  Callback_cuEventDestroy = 122,
  Callback_cuEventElapsedTime = 123,
  Callback_cuStreamCreate = 124,
  Callback_cuStreamQuery = 125,
  Callback_cuStreamSynchronize = 126,
  Callback_cuStreamDestroy = 127,
  Callback_cuGraphicsUnregisterResource = 128,
  Callback_cuGraphicsSubResourceGetMappedArray = 129,
  Callback_cuGraphicsResourceGetMappedPointer = 130,
  Callback_cu64GraphicsResourceGetMappedPointer = 131,
  Callback_cuGraphicsResourceSetMapFlags = 132,
  Callback_cuGraphicsMapResources = 133,
  Callback_cuGraphicsUnmapResources = 134,
  Callback_cuGetExportTable = 135,
  Callback_cuCtxSetLimit = 136,
  Callback_cuCtxGetLimit = 137,
  Callback_cuD3D10GetDevice = 138,
  Callback_cuD3D10CtxCreate = 139,
  Callback_cuGraphicsD3D10RegisterResource = 140,
  Callback_cuD3D10RegisterResource = 141,
  Callback_cuD3D10UnregisterResource = 142,
  Callback_cuD3D10MapResources = 143,
  Callback_cuD3D10UnmapResources = 144,
  Callback_cuD3D10ResourceSetMapFlags = 145,
  Callback_cuD3D10ResourceGetMappedArray = 146,
  Callback_cuD3D10ResourceGetMappedPointer = 147,
  Callback_cuD3D10ResourceGetMappedSize = 148,
  Callback_cuD3D10ResourceGetMappedPitch = 149,
  Callback_cuD3D10ResourceGetSurfaceDimensions = 150,
  Callback_cuD3D11GetDevice = 151,
  Callback_cuD3D11CtxCreate = 152,
  Callback_cuGraphicsD3D11RegisterResource = 153,
  Callback_cuD3D9GetDevice = 154,
  Callback_cuD3D9CtxCreate = 155,
  Callback_cuGraphicsD3D9RegisterResource = 156,
  Callback_cuD3D9GetDirect3DDevice = 157,
  Callback_cuD3D9RegisterResource = 158,
  Callback_cuD3D9UnregisterResource = 159,
  Callback_cuD3D9MapResources = 160,
  Callback_cuD3D9UnmapResources = 161,
  Callback_cuD3D9ResourceSetMapFlags = 162,
  Callback_cuD3D9ResourceGetSurfaceDimensions = 163,
  Callback_cuD3D9ResourceGetMappedArray = 164,
  Callback_cuD3D9ResourceGetMappedPointer = 165,
  Callback_cuD3D9ResourceGetMappedSize = 166,
  Callback_cuD3D9ResourceGetMappedPitch = 167,
  Callback_cuD3D9Begin = 168,
  Callback_cuD3D9End = 169,
  Callback_cuD3D9RegisterVertexBuffer = 170,
  Callback_cuD3D9MapVertexBuffer = 171,
  Callback_cuD3D9UnmapVertexBuffer = 172,
  Callback_cuD3D9UnregisterVertexBuffer = 173,
  Callback_cuGLCtxCreate = 174,
  Callback_cuGraphicsGLRegisterBuffer = 175,
  Callback_cuGraphicsGLRegisterImage = 176,
  Callback_cuWGLGetDevice = 177,
  Callback_cuGLInit = 178,
  Callback_cuGLRegisterBufferObject = 179,
  Callback_cuGLMapBufferObject = 180,
  Callback_cuGLUnmapBufferObject = 181,
  Callback_cuGLUnregisterBufferObject = 182,
  Callback_cuGLSetBufferObjectMapFlags = 183,
  Callback_cuGLMapBufferObjectAsync = 184,
  Callback_cuGLUnmapBufferObjectAsync = 185,
  Callback_cuVDPAUGetDevice = 186,
  Callback_cuVDPAUCtxCreate = 187,
  Callback_cuGraphicsVDPAURegisterVideoSurface = 188,
  Callback_cuGraphicsVDPAURegisterOutputSurface = 189,
  Callback_cuModuleGetSurfRef = 190,
  Callback_cuSurfRefCreate = 191,
  Callback_cuSurfRefDestroy = 192,
  Callback_cuSurfRefSetFormat = 193,
  Callback_cuSurfRefSetArray = 194,
  Callback_cuSurfRefGetFormat = 195,
  Callback_cuSurfRefGetArray = 196,
  Callback_cu64DeviceTotalMem = 197,
  Callback_cu64D3D10ResourceGetMappedPointer = 198,
  Callback_cu64D3D10ResourceGetMappedSize = 199,
  Callback_cu64D3D10ResourceGetMappedPitch = 200,
  Callback_cu64D3D10ResourceGetSurfaceDimensions = 201,
  Callback_cu64D3D9ResourceGetSurfaceDimensions = 202,
  Callback_cu64D3D9ResourceGetMappedPointer = 203,
  Callback_cu64D3D9ResourceGetMappedSize = 204,
  Callback_cu64D3D9ResourceGetMappedPitch = 205,
  Callback_cu64D3D9MapVertexBuffer = 206,
  Callback_cu64GLMapBufferObject = 207,
  Callback_cu64GLMapBufferObjectAsync = 208,
  Callback_cuD3D11GetDevices = 209,
  Callback_cuD3D11CtxCreateOnDevice = 210,
  Callback_cuD3D10GetDevices = 211,
  Callback_cuD3D10CtxCreateOnDevice = 212,
  Callback_cuD3D9GetDevices = 213,
  Callback_cuD3D9CtxCreateOnDevice = 214,
  Callback_cu64MemHostAlloc = 215,
  Callback_cuMemsetD8Async = 216,
  Callback_cu64MemsetD8Async = 217,
  Callback_cuMemsetD16Async = 218,
  Callback_cu64MemsetD16Async = 219,
  Callback_cuMemsetD32Async = 220,
  Callback_cu64MemsetD32Async = 221,
  Callback_cuMemsetD2D8Async = 222,
  Callback_cu64MemsetD2D8Async = 223,
  Callback_cuMemsetD2D16Async = 224,
  Callback_cu64MemsetD2D16Async = 225,
  Callback_cuMemsetD2D32Async = 226,
  Callback_cu64MemsetD2D32Async = 227,
  Callback_cu64ArrayCreate = 228,
  Callback_cu64ArrayGetDescriptor = 229,
  Callback_cu64Array3DCreate = 230,
  Callback_cu64Array3DGetDescriptor = 231,
  Callback_cu64Memcpy2D = 232,
  Callback_cu64Memcpy2DUnaligned = 233,
  Callback_cu64Memcpy2DAsync = 234,
  Callback_cuCtxCreate_v2 = 235,
  Callback_cuD3D10CtxCreate_v2 = 236,
  Callback_cuD3D11CtxCreate_v2 = 237,
  Callback_cuD3D9CtxCreate_v2 = 238,
  Callback_cuGLCtxCreate_v2 = 239,
  Callback_cuVDPAUCtxCreate_v2 = 240,
  Callback_cuModuleGetGlobal_v2 = 241,
  Callback_cuMemGetInfo_v2 = 242,
  Callback_cuMemAlloc_v2 = 243,
  Callback_cuMemAllocPitch_v2 = 244,
  Callback_cuMemFree_v2 = 245,
  Callback_cuMemGetAddressRange_v2 = 246,
  Callback_cuMemHostGetDevicePointer_v2 = 247,
  Callback_cuMemcpy_v2 = 248,
  Callback_cuMemsetD8_v2 = 249,
  Callback_cuMemsetD16_v2 = 250,
  Callback_cuMemsetD32_v2 = 251,
  Callback_cuMemsetD2D8_v2 = 252,
  Callback_cuMemsetD2D16_v2 = 253,
  Callback_cuMemsetD2D32_v2 = 254,
  Callback_cuTexRefSetAddress_v2 = 255,
  Callback_cuTexRefSetAddress2D_v2 = 256,
  Callback_cuTexRefGetAddress_v2 = 257,
  Callback_cuGraphicsResourceGetMappedPointer_v2 = 258,
  Callback_cuDeviceTotalMem_v2 = 259,
  Callback_cuD3D10ResourceGetMappedPointer_v2 = 260,
  Callback_cuD3D10ResourceGetMappedSize_v2 = 261,
  Callback_cuD3D10ResourceGetMappedPitch_v2 = 262,
  Callback_cuD3D10ResourceGetSurfaceDimensions_v2 = 263,
  Callback_cuD3D9ResourceGetSurfaceDimensions_v2 = 264,
  Callback_cuD3D9ResourceGetMappedPointer_v2 = 265,
  Callback_cuD3D9ResourceGetMappedSize_v2 = 266,
  Callback_cuD3D9ResourceGetMappedPitch_v2 = 267,
  Callback_cuD3D9MapVertexBuffer_v2 = 268,
  Callback_cuGLMapBufferObject_v2 = 269,
  Callback_cuGLMapBufferObjectAsync_v2 = 270,
  Callback_cuMemHostAlloc_v2 = 271,
  Callback_cuArrayCreate_v2 = 272,
  Callback_cuArrayGetDescriptor_v2 = 273,
  Callback_cuArray3DCreate_v2 = 274,
  Callback_cuArray3DGetDescriptor_v2 = 275,
  Callback_cuMemcpyHtoD_v2 = 276,
  Callback_cuMemcpyHtoDAsync_v2 = 277,
  Callback_cuMemcpyDtoH_v2 = 278,
  Callback_cuMemcpyDtoHAsync_v2 = 279,
  Callback_cuMemcpyDtoD_v2 = 280,
  Callback_cuMemcpyDtoDAsync_v2 = 281,
  Callback_cuMemcpyAtoH_v2 = 282,
  Callback_cuMemcpyAtoHAsync_v2 = 283,
  Callback_cuMemcpyAtoD_v2 = 284,
  Callback_cuMemcpyDtoA_v2 = 285,
  Callback_cuMemcpyAtoA_v2 = 286,
  Callback_cuMemcpy2D_v2 = 287,
  Callback_cuMemcpy2DUnaligned_v2 = 288,
  Callback_cuMemcpy2DAsync_v2 = 289,
  Callback_cuMemcpy3D_v2 = 290,
  Callback_cuMemcpy3DAsync_v2 = 291,
  Callback_cuMemcpyHtoA_v2 = 292,
  Callback_cuMemcpyHtoAAsync_v2 = 293,
  Callback_cuMemAllocHost_v2 = 294,
  Callback_cuStreamWaitEvent = 295,
  Callback_cuCtxGetApiVersion = 296,
  Callback_cuD3D10GetDirect3DDevice = 297,
  Callback_cuD3D11GetDirect3DDevice = 298,
  Callback_cuCtxGetCacheConfig = 299,
  Callback_cuCtxSetCacheConfig = 300,
  Callback_cuMemHostRegister = 301,
  Callback_cuMemHostUnregister = 302,
  Callback_cuCtxSetCurrent = 303,
  Callback_cuCtxGetCurrent = 304,
  Callback_cuMemcpy = 305,
  Callback_cuMemcpyAsync = 306,
  Callback_cuLaunchKernel = 307,
  Callback_cuProfilerStart = 308,
  Callback_cuProfilerStop = 309,
  Callback_cuPointerGetAttribute = 310,
  Callback_cuProfilerInitialize = 311,
  Callback_cuDeviceCanAccessPeer = 312,
  Callback_cuCtxEnablePeerAccess = 313,
  Callback_cuCtxDisablePeerAccess = 314,
  Callback_cuMemPeerRegister = 315,
  Callback_cuMemPeerUnregister = 316,
  Callback_cuMemPeerGetDevicePointer = 317,
  Callback_cuMemcpyPeer = 318,
  Callback_cuMemcpyPeerAsync = 319,
  Callback_cuMemcpy3DPeer = 320,
  Callback_cuMemcpy3DPeerAsync = 321,
  Callback_cuCtxDestroy_v2 = 322,
  Callback_cuCtxPushCurrent_v2 = 323,
  Callback_cuCtxPopCurrent_v2 = 324,
  Callback_cuEventDestroy_v2 = 325,
  Callback_cuStreamDestroy_v2 = 326,
  Callback_cuTexRefSetAddress2D_v3 = 327,
  Callback_cuIpcGetMemHandle = 328,
  Callback_cuIpcOpenMemHandle = 329,
  Callback_cuIpcCloseMemHandle = 330,
  Callback_cuDeviceGetByPCIBusId = 331,
  Callback_cuDeviceGetPCIBusId = 332,
  Callback_cuGLGetDevices = 333,
  Callback_cuIpcGetEventHandle = 334,
  Callback_cuIpcOpenEventHandle = 335,
  Callback_cuCtxSetSharedMemConfig = 336,
  Callback_cuCtxGetSharedMemConfig = 337,
  Callback_cuFuncSetSharedMemConfig = 338,
  Callback_cuTexObjectCreate = 339,
  Callback_cuTexObjectDestroy = 340,
  Callback_cuTexObjectGetResourceDesc = 341,
  Callback_cuTexObjectGetTextureDesc = 342,
  Callback_cuSurfObjectCreate = 343,
  Callback_cuSurfObjectDestroy = 344,
  Callback_cuSurfObjectGetResourceDesc = 345,
  Callback_cuStreamAddCallback = 346,
  Callback_cuMipmappedArrayCreate = 347,
  Callback_cuMipmappedArrayGetLevel = 348,
  Callback_cuMipmappedArrayDestroy = 349,
  Callback_cuTexRefSetMipmappedArray = 350,
  Callback_cuTexRefSetMipmapFilterMode = 351,
  Callback_cuTexRefSetMipmapLevelBias = 352,
  Callback_cuTexRefSetMipmapLevelClamp = 353,
  Callback_cuTexRefSetMaxAnisotropy = 354,
  Callback_cuTexRefGetMipmappedArray = 355,
  Callback_cuTexRefGetMipmapFilterMode = 356,
  Callback_cuTexRefGetMipmapLevelBias = 357,
  Callback_cuTexRefGetMipmapLevelClamp = 358,
  Callback_cuTexRefGetMaxAnisotropy = 359,
  Callback_cuGraphicsResourceGetMappedMipmappedArray = 360,
  Callback_cuTexObjectGetResourceViewDesc = 361,
  Callback_cuLinkCreate = 362,
  Callback_cuLinkAddData = 363,
  Callback_cuLinkAddFile = 364,
  Callback_cuLinkComplete = 365,
  Callback_cuLinkDestroy = 366,
  Callback_cuStreamCreateWithPriority = 367,
  Callback_cuStreamGetPriority = 368,
  Callback_cuStreamGetFlags = 369,
  Callback_cuCtxGetStreamPriorityRange = 370,
  Callback_cuMemAllocManaged = 371,
  Callback_cuGetErrorString = 372,
  Callback_cuGetErrorName = 373,
  Callback_cuOccupancyMaxActiveBlocksPerMultiprocessor = 374,
  Callback_cuCompilePtx = 375,
  Callback_cuBinaryFree = 376,
  Callback_cuStreamAttachMemAsync = 377,
  Callback_cuPointerSetAttribute = 378,
  Callback_cuMemHostRegister_v2 = 379,
  Callback_cuGraphicsResourceSetMapFlags_v2 = 380,
  Callback_cuLinkCreate_v2 = 381,
  Callback_cuLinkAddData_v2 = 382,
  Callback_cuLinkAddFile_v2 = 383,
  Callback_cuOccupancyMaxPotentialBlockSize = 384,
  Callback_cuGLGetDevices_v2 = 385,
  Callback_cuDevicePrimaryCtxRetain = 386,
  Callback_cuDevicePrimaryCtxRelease = 387,
  Callback_cuDevicePrimaryCtxSetFlags = 388,
  Callback_cuDevicePrimaryCtxReset = 389,
  Callback_cuGraphicsEGLRegisterImage = 390,
  Callback_cuCtxGetFlags = 391,
  Callback_cuDevicePrimaryCtxGetState = 392,
  Callback_cuEGLStreamConsumerConnect = 393,
  Callback_cuEGLStreamConsumerDisconnect = 394,
  Callback_cuEGLStreamConsumerAcquireFrame = 395,
  Callback_cuEGLStreamConsumerReleaseFrame = 396,
  Callback_cuMemcpyHtoD_v2_ptds = 397,
  Callback_cuMemcpyDtoH_v2_ptds = 398,
  Callback_cuMemcpyDtoD_v2_ptds = 399,
  Callback_cuMemcpyDtoA_v2_ptds = 400,
  Callback_cuMemcpyAtoD_v2_ptds = 401,
  Callback_cuMemcpyHtoA_v2_ptds = 402,
  Callback_cuMemcpyAtoH_v2_ptds = 403,
  Callback_cuMemcpyAtoA_v2_ptds = 404,
  Callback_cuMemcpy2D_v2_ptds = 405,
  Callback_cuMemcpy2DUnaligned_v2_ptds = 406,
  Callback_cuMemcpy3D_v2_ptds = 407,
  Callback_cuMemcpy_ptds = 408,
  Callback_cuMemcpyPeer_ptds = 409,
  Callback_cuMemcpy3DPeer_ptds = 410,
  Callback_cuMemsetD8_v2_ptds = 411,
  Callback_cuMemsetD16_v2_ptds = 412,
  Callback_cuMemsetD32_v2_ptds = 413,
  Callback_cuMemsetD2D8_v2_ptds = 414,
  Callback_cuMemsetD2D16_v2_ptds = 415,
  Callback_cuMemsetD2D32_v2_ptds = 416,
  Callback_cuGLMapBufferObject_v2_ptds = 417,
  Callback_cuMemcpyAsync_ptsz = 418,
  Callback_cuMemcpyHtoAAsync_v2_ptsz = 419,
  Callback_cuMemcpyAtoHAsync_v2_ptsz = 420,
  Callback_cuMemcpyHtoDAsync_v2_ptsz = 421,
  Callback_cuMemcpyDtoHAsync_v2_ptsz = 422,
  Callback_cuMemcpyDtoDAsync_v2_ptsz = 423,
  Callback_cuMemcpy2DAsync_v2_ptsz = 424,
  Callback_cuMemcpy3DAsync_v2_ptsz = 425,
  Callback_cuMemcpyPeerAsync_ptsz = 426,
  Callback_cuMemcpy3DPeerAsync_ptsz = 427,
  Callback_cuMemsetD8Async_ptsz = 428,
  Callback_cuMemsetD16Async_ptsz = 429,
  Callback_cuMemsetD32Async_ptsz = 430,
  Callback_cuMemsetD2D8Async_ptsz = 431,
  Callback_cuMemsetD2D16Async_ptsz = 432,
  Callback_cuMemsetD2D32Async_ptsz = 433,
  Callback_cuStreamGetPriority_ptsz = 434,
  Callback_cuStreamGetFlags_ptsz = 435,
  Callback_cuStreamWaitEvent_ptsz = 436,
  Callback_cuStreamAddCallback_ptsz = 437,
  Callback_cuStreamAttachMemAsync_ptsz = 438,
  Callback_cuStreamQuery_ptsz = 439,
  Callback_cuStreamSynchronize_ptsz = 440,
  Callback_cuEventRecord_ptsz = 441,
  Callback_cuLaunchKernel_ptsz = 442,
  Callback_cuGraphicsMapResources_ptsz = 443,
  Callback_cuGraphicsUnmapResources_ptsz = 444,
  Callback_cuGLMapBufferObjectAsync_v2_ptsz = 445,
  Callback_cuEGLStreamProducerConnect = 446,
  Callback_cuEGLStreamProducerDisconnect = 447,
  Callback_cuEGLStreamProducerPresentFrame = 448,
  Callback_cuGraphicsResourceGetMappedEglFrame = 449,
  Callback_cuPointerGetAttributes = 450,
  Callback_cuOccupancyMaxActiveBlocksPerMultiprocessorWithFlags = 451,
  Callback_cuOccupancyMaxPotentialBlockSizeWithFlags = 452,
  Callback_cuEGLStreamProducerReturnFrame = 453,
  Callback_cuDeviceGetP2PAttribute = 454,
  Callback_cuTexRefSetBorderColor = 455,
  Callback_cuTexRefGetBorderColor = 456,
  Callback_cuMemAdvise = 457,
  Callback_cuStreamWaitValue32 = 458,
  Callback_cuStreamWaitValue32_ptsz = 459,
  Callback_cuStreamWriteValue32 = 460,
  Callback_cuStreamWriteValue32_ptsz = 461,
  Callback_cuStreamBatchMemOp = 462,
  Callback_cuStreamBatchMemOp_ptsz = 463,
  Callback_cuNVNbufferGetPointer = 464,
  Callback_cuNVNtextureGetArray = 465,
  Callback_cuNNSetAllocator = 466,
  Callback_cuMemPrefetchAsync = 467,
  Callback_cuMemPrefetchAsync_ptsz = 468,
  Callback_cuEventCreateFromNVNSync = 469,
  Callback_cuEGLStreamConsumerConnectWithFlags = 470,
  Callback_cuMemRangeGetAttribute = 471,
  Callback_cuMemRangeGetAttributes = 472,
  Callback_cuStreamWaitValue64 = 473,
  Callback_cuStreamWaitValue64_ptsz = 474,
  Callback_cuStreamWriteValue64 = 475,
  Callback_cuStreamWriteValue64_ptsz = 476,
  Callback_cuLaunchCooperativeKernel = 477,
  Callback_cuLaunchCooperativeKernel_ptsz = 478,
  Callback_cuEventCreateFromEGLSync = 479,
  Callback_cuLaunchCooperativeKernelMultiDevice = 480,
  Callback_cuFuncSetAttribute = 481,
  Callback_cuDeviceGetUuid = 482,
  Callback_cuStreamGetCtx = 483,
  Callback_cuStreamGetCtx_ptsz = 484,
  Callback_cuImportExternalMemory = 485,
  Callback_cuExternalMemoryGetMappedBuffer = 486,
  Callback_cuExternalMemoryGetMappedMipmappedArray = 487,
  Callback_cuDestroyExternalMemory = 488,
  Callback_cuImportExternalSemaphore = 489,
  Callback_cuSignalExternalSemaphoresAsync = 490,
  Callback_cuSignalExternalSemaphoresAsync_ptsz = 491,
  Callback_cuWaitExternalSemaphoresAsync = 492,
  Callback_cuWaitExternalSemaphoresAsync_ptsz = 493,
  Callback_cuDestroyExternalSemaphore = 494,
  Callback_cuStreamBeginCapture = 495,
  Callback_cuStreamBeginCapture_ptsz = 496,
  Callback_cuStreamEndCapture = 497,
  Callback_cuStreamEndCapture_ptsz = 498,
  Callback_cuStreamIsCapturing = 499,
  Callback_cuStreamIsCapturing_ptsz = 500,
  Callback_cuGraphCreate = 501,
  Callback_cuGraphAddKernelNode = 502,
  Callback_cuGraphKernelNodeGetParams = 503,
  Callback_cuGraphAddMemcpyNode = 504,
  Callback_cuGraphMemcpyNodeGetParams = 505,
  Callback_cuGraphAddMemsetNode = 506,
  Callback_cuGraphMemsetNodeGetParams = 507,
  Callback_cuGraphMemsetNodeSetParams = 508,
  Callback_cuGraphNodeGetType = 509,
  Callback_cuGraphGetRootNodes = 510,
  Callback_cuGraphNodeGetDependencies = 511,
  Callback_cuGraphNodeGetDependentNodes = 512,
  Callback_cuGraphInstantiate = 513,
  Callback_cuGraphLaunch = 514,
  Callback_cuGraphLaunch_ptsz = 515,
  Callback_cuGraphExecDestroy = 516,
  Callback_cuGraphDestroy = 517,
  Callback_cuGraphAddDependencies = 518,
  Callback_cuGraphRemoveDependencies = 519,
  Callback_cuGraphMemcpyNodeSetParams = 520,
  Callback_cuGraphKernelNodeSetParams = 521,
  Callback_cuGraphDestroyNode = 522,
  Callback_cuGraphClone = 523,
  Callback_cuGraphNodeFindInClone = 524,
  Callback_cuGraphAddChildGraphNode = 525,
  Callback_cuGraphAddEmptyNode = 526,
  Callback_cuLaunchHostFunc = 527,
  Callback_cuLaunchHostFunc_ptsz = 528,
  Callback_cuGraphChildGraphNodeGetGraph = 529,
  Callback_cuGraphAddHostNode = 530,
  Callback_cuGraphHostNodeGetParams = 531,
  Callback_cuDeviceGetLuid = 532,
  Callback_cuGraphHostNodeSetParams = 533,
  Callback_cuGraphGetNodes = 534,
  Callback_cuGraphGetEdges = 535,
  Callback_cuStreamGetCaptureInfo = 536,
  Callback_cuStreamGetCaptureInfo_ptsz = 537,
  Callback_cuGraphExecKernelNodeSetParams = 538,
  Callback_cuStreamBeginCapture_v2 = 539,
  Callback_cuStreamBeginCapture_v2_ptsz = 540,
  Callback_cuThreadExchangeStreamCaptureMode = 541,
  Callback_cuDeviceGetNvSciSyncAttributes = 542,
  Callback_cuOccupancyAvailableDynamicSMemPerBlock = 543,
  Callback_cuDevicePrimaryCtxRelease_v2 = 544,
  Callback_cuDevicePrimaryCtxReset_v2 = 545,
  Callback_cuDevicePrimaryCtxSetFlags_v2 = 546,
  Callback_cuMemAddressReserve = 547,
  Callback_cuMemAddressFree = 548,
  Callback_cuMemCreate = 549,
  Callback_cuMemRelease = 550,
  Callback_cuMemMap = 551,
  Callback_cuMemUnmap = 552,
  Callback_cuMemSetAccess = 553,
  Callback_cuMemExportToShareableHandle = 554,
  Callback_cuMemImportFromShareableHandle = 555,
  Callback_cuMemGetAllocationGranularity = 556,
  Callback_cuMemGetAllocationPropertiesFromHandle = 557,
  Callback_cuMemGetAccess = 558,
  Callback_cuStreamSetFlags = 559,
  Callback_cuStreamSetFlags_ptsz = 560,
  Callback_cuGraphExecUpdate = 561,
  Callback_cuGraphExecMemcpyNodeSetParams = 562,
  Callback_cuGraphExecMemsetNodeSetParams = 563,
  Callback_cuGraphExecHostNodeSetParams = 564,
  Callback_cuMemRetainAllocationHandle = 565,
  Callback_cuFuncGetModule = 566,
  Callback_cuIpcOpenMemHandle_v2 = 567,
  Callback_cuCtxResetPersistingL2Cache = 568,
  Callback_cuGraphKernelNodeCopyAttributes = 569,
  Callback_cuGraphKernelNodeGetAttribute = 570,
  Callback_cuGraphKernelNodeSetAttribute = 571,
  Callback_cuStreamCopyAttributes = 572,
  Callback_cuStreamCopyAttributes_ptsz = 573,
  Callback_cuStreamGetAttribute = 574,
  Callback_cuStreamGetAttribute_ptsz = 575,
  Callback_cuStreamSetAttribute = 576,
  Callback_cuStreamSetAttribute_ptsz = 577,
  Callback_cuGraphInstantiate_v2 = 578,
  Callback_cuDeviceGetTexture1DLinearMaxWidth = 579,
  Callback_cuGraphUpload = 580,
  Callback_cuGraphUpload_ptsz = 581,
  Callback_cuArrayGetSparseProperties = 582,
  Callback_cuMipmappedArrayGetSparseProperties = 583,
  Callback_cuMemMapArrayAsync = 584,
  Callback_cuMemMapArrayAsync_ptsz = 585,
  Callback_cuGraphExecChildGraphNodeSetParams = 586,
  Callback_cuEventRecordWithFlags = 587,
  Callback_cuEventRecordWithFlags_ptsz = 588,
  Callback_cuGraphAddEventRecordNode = 589,
  Callback_cuGraphAddEventWaitNode = 590,
  Callback_cuGraphEventRecordNodeGetEvent = 591,
  Callback_cuGraphEventWaitNodeGetEvent = 592,
  Callback_cuGraphEventRecordNodeSetEvent = 593,
  Callback_cuGraphEventWaitNodeSetEvent = 594,
  Callback_cuGraphExecEventRecordNodeSetEvent = 595,
  Callback_cuGraphExecEventWaitNodeSetEvent = 596,
  Callback_cuArrayGetPlane = 597,
  Callback_cuMemAllocAsync = 598,
  Callback_cuMemAllocAsync_ptsz = 599,
  Callback_cuMemFreeAsync = 600,
  Callback_cuMemFreeAsync_ptsz = 601,
  Callback_cuMemPoolTrimTo = 602,
  Callback_cuMemPoolSetAttribute = 603,
  Callback_cuMemPoolGetAttribute = 604,
  Callback_cuMemPoolSetAccess = 605,
  Callback_cuDeviceGetDefaultMemPool = 606,
  Callback_cuMemPoolCreate = 607,
  Callback_cuMemPoolDestroy = 608,
  Callback_cuDeviceSetMemPool = 609,
  Callback_cuDeviceGetMemPool = 610,
  Callback_cuMemAllocFromPoolAsync = 611,
  Callback_cuMemAllocFromPoolAsync_ptsz = 612,
  Callback_cuMemPoolExportToShareableHandle = 613,
  Callback_cuMemPoolImportFromShareableHandle = 614,
  Callback_cuMemPoolExportPointer = 615,
  Callback_cuMemPoolImportPointer = 616,
  Callback_cuMemPoolGetAccess = 617,
  Callback_cuGraphAddExternalSemaphoresSignalNode = 618,
  Callback_cuGraphExternalSemaphoresSignalNodeGetParams = 619,
  Callback_cuGraphExternalSemaphoresSignalNodeSetParams = 620,
  Callback_cuGraphAddExternalSemaphoresWaitNode = 621,
  Callback_cuGraphExternalSemaphoresWaitNodeGetParams = 622,
  Callback_cuGraphExternalSemaphoresWaitNodeSetParams = 623,
  Callback_cuGraphExecExternalSemaphoresSignalNodeSetParams = 624,
  Callback_cuGraphExecExternalSemaphoresWaitNodeSetParams = 625,
  Callback_cuGetProcAddress = 626,
  Callback_cuFlushGPUDirectRDMAWrites = 627,
  Callback_cuGraphDebugDotPrint = 628,
  Callback_cuStreamGetCaptureInfo_v2 = 629,
  Callback_cuStreamGetCaptureInfo_v2_ptsz = 630,
  Callback_cuStreamUpdateCaptureDependencies = 631,
  Callback_cuStreamUpdateCaptureDependencies_ptsz = 632,
  Callback_cuUserObjectCreate = 633,
  Callback_cuUserObjectRetain = 634,
  Callback_cuUserObjectRelease = 635,
  Callback_cuGraphRetainUserObject = 636,
  Callback_cuGraphReleaseUserObject = 637,
  Callback_cuGraphAddMemAllocNode = 638,
  Callback_cuGraphAddMemFreeNode = 639,
  Callback_cuDeviceGraphMemTrim = 640,
  Callback_cuDeviceGetGraphMemAttribute = 641,
  Callback_cuDeviceSetGraphMemAttribute = 642,
  Callback_cuGraphInstantiateWithFlags = 643,
  Callback_cuDeviceGetExecAffinitySupport = 644,
  Callback_cuCtxCreate_v3 = 645,
  Callback_cuCtxGetExecAffinity = 646,
  Callback_cuDeviceGetUuid_v2 = 647,
  Callback_cuGraphMemAllocNodeGetParams = 648,
  Callback_cuGraphMemFreeNodeGetParams = 649,
  Callback_cuGraphNodeSetEnabled = 650,
  Callback_cuGraphNodeGetEnabled = 651,
  Callback_cuLaunchKernelEx = 652,
  Callback_cuLaunchKernelEx_ptsz = 653,
  Callback_cuArrayGetMemoryRequirements = 654,
  Callback_cuMipmappedArrayGetMemoryRequirements = 655,
  Callback_cuGraphInstantiateWithParams = 656,
  Callback_cuGraphInstantiateWithParams_ptsz = 657,
  Callback_cuGraphExecGetFlags = 658,
  Callback_cuStreamWaitValue32_v2 = 659,
  Callback_cuStreamWaitValue32_v2_ptsz = 660,
  Callback_cuStreamWaitValue64_v2 = 661,
  Callback_cuStreamWaitValue64_v2_ptsz = 662,
  Callback_cuStreamWriteValue32_v2 = 663,
  Callback_cuStreamWriteValue32_v2_ptsz = 664,
  Callback_cuStreamWriteValue64_v2 = 665,
  Callback_cuStreamWriteValue64_v2_ptsz = 666,
  Callback_cuStreamBatchMemOp_v2 = 667,
  Callback_cuStreamBatchMemOp_v2_ptsz = 668,
  Callback_cuGraphAddBatchMemOpNode = 669,
  Callback_cuGraphBatchMemOpNodeGetParams = 670,
  Callback_cuGraphBatchMemOpNodeSetParams = 671,
  Callback_cuGraphExecBatchMemOpNodeSetParams = 672,
  Callback_cuModuleGetLoadingMode = 673,
  Callback_cuMemGetHandleForAddressRange = 674,
  Callback_cuOccupancyMaxPotentialClusterSize = 675,
  Callback_cuOccupancyMaxActiveClusters = 676,
  Callback_cuGetProcAddress_v2 = 677,
  Callback_cuLibraryLoadData = 678,
  Callback_cuLibraryLoadFromFile = 679,
  Callback_cuLibraryUnload = 680,
  Callback_cuLibraryGetKernel = 681,
  Callback_cuLibraryGetModule = 682,
  Callback_cuKernelGetFunction = 683,
  Callback_cuLibraryGetGlobal = 684,
  Callback_cuLibraryGetManaged = 685,
  Callback_cuKernelGetAttribute = 686,
  Callback_cuKernelSetAttribute = 687,
  Callback_cuKernelSetCacheConfig = 688,
  Callback_cuGraphAddKernelNode_v2 = 689,
  Callback_cuGraphKernelNodeGetParams_v2 = 690,
  Callback_cuGraphKernelNodeSetParams_v2 = 691,
  Callback_cuGraphExecKernelNodeSetParams_v2 = 692,
  Callback_cuStreamGetId = 693,
  Callback_cuStreamGetId_ptsz = 694,
  Callback_cuCtxGetId = 695,
  Callback_cuGraphExecUpdate_v2 = 696,
  Callback_cuTensorMapEncodeTiled = 697,
  Callback_cuTensorMapEncodeIm2col = 698,
  Callback_cuTensorMapReplaceAddress = 699,
  Callback_cuLibraryGetUnifiedFunction = 700,
  Callback_cuCoredumpGetAttribute = 701,
  Callback_cuCoredumpGetAttributeGlobal = 702,
  Callback_cuCoredumpSetAttribute = 703,
  Callback_cuCoredumpSetAttributeGlobal = 704,
  Callback_cuCtxSetFlags = 705,
  Callback_cuMulticastCreate = 706,
  Callback_cuMulticastAddDevice = 707,
  Callback_cuMulticastBindMem = 708,
  Callback_cuMulticastBindAddr = 709,
  Callback_cuMulticastUnbind = 710,
  Callback_cuMulticastGetGranularity = 711,
  Callback_cuGraphAddNode = 712,
  Callback_cuGraphNodeSetParams = 713,
  Callback_cuGraphExecNodeSetParams = 714,
  Callback_cuMemAdvise_v2 = 715,
  Callback_cuMemPrefetchAsync_v2 = 716,
  Callback_cuMemPrefetchAsync_v2_ptsz = 717,
  Callback_cuFuncGetName = 718,
  Callback_cuKernelGetName = 719,
  Callback_cuStreamBeginCaptureToGraph = 720,
  Callback_cuStreamBeginCaptureToGraph_ptsz = 721,
  Callback_cuGraphConditionalHandleCreate = 722,
  Callback_cuGraphAddNode_v2 = 723,
  Callback_cuGraphGetEdges_v2 = 724,
  Callback_cuGraphNodeGetDependencies_v2 = 725,
  Callback_cuGraphNodeGetDependentNodes_v2 = 726,
  Callback_cuGraphAddDependencies_v2 = 727,
  Callback_cuGraphRemoveDependencies_v2 = 728,
  Callback_cuStreamGetCaptureInfo_v3 = 729,
  Callback_cuStreamGetCaptureInfo_v3_ptsz = 730,
  Callback_cuStreamUpdateCaptureDependencies_v2 = 731,
  Callback_cuStreamUpdateCaptureDependencies_v2_ptsz = 732,
  Callback_cuFuncGetParamInfo = 733,
  Callback_cuKernelGetParamInfo = 734,
  Callback_cuDeviceRegisterAsyncNotification = 735,
  Callback_cuDeviceUnregisterAsyncNotification = 736,
  Callback_cuModuleGetFunctionCount = 737,
  Callback_cuModuleEnumerateFunctions = 738,
  Callback_cuLibraryGetKernelCount = 739,
  Callback_cuLibraryEnumerateKernels = 740,
  Callback_cuFuncIsLoaded = 741,
  Callback_cuFuncLoad = 742,
  Callback_cuGreenCtxCreate = 743,
  Callback_cuGreenCtxDestroy = 744,
  Callback_cuDeviceGetDevResource = 745,
  Callback_cuCtxGetDevResource = 746,
  Callback_cuGreenCtxGetDevResource = 747,
  Callback_cuDevResourceGenerateDesc = 748,
  Callback_cuGreenCtxRecordEvent = 749,
  Callback_cuGreenCtxWaitEvent = 750,
  Callback_cuDevSmResourceSplitByCount = 751,
  Callback_cuStreamGetGreenCtx = 752,
  Callback_cuCtxFromGreenCtx = 753,
  Callback_cuKernelGetLibrary = 754,
  Callback_cuCtxRecordEvent = 755,
  Callback_cuCtxWaitEvent = 756,
  Callback_cuCtxCreate_v4 = 757,
  Callback_cuGreenCtxStreamCreate = 758,
  Callback_cuStreamGetCtx_v2 = 759,
  Callback_cuStreamGetCtx_v2_ptsz = 760,
  Callback_cuMemBatchDecompressAsync = 761,
  Callback_cuMemBatchDecompressAsync_ptsz = 762,
  Callback_cuLogsRegisterCallback = 763,
  Callback_cuLogsUnregisterCallback = 764,
  Callback_cuLogsCurrent = 765,
  Callback_cuLogsDumpToFile = 766,
  Callback_cuLogsDumpToMemory = 767,
  Callback_cuCheckpointProcessGetRestoreThreadId = 768,
  Callback_cuCheckpointProcessGetState = 769,
  Callback_cuCheckpointProcessLock = 770,
  Callback_cuCheckpointProcessCheckpoint = 771,
  Callback_cuCheckpointProcessRestore = 772,
  Callback_cuCheckpointProcessUnlock = 773,
  Callback_cuStreamGetDevice = 774,
  Callback_cuStreamGetDevice_ptsz = 775,
  Callback_cuMemcpyBatchAsync = 776,
  Callback_cuMemcpyBatchAsync_ptsz = 777,
  Callback_cuMemcpy3DBatchAsync = 778,
  Callback_cuMemcpy3DBatchAsync_ptsz = 779,
  Callback_cuEventElapsedTime_v2 = 780,
  Callback_cuTensorMapEncodeIm2colWide = 781,
  Callback_cuGreenCtxGetId = 782,
  Callback_cuStreamBeginCaptureToCig = 783,
  Callback_cuMemPrefetchBatchAsync = 784,
  Callback_cuMemPrefetchBatchAsync_ptsz = 785,
  Callback_cuSemaphoreCreate = 786,
  Callback_cuSemaphoreExport = 787,
  Callback_cuSemaphoreDestroy = 788,
  Callback_cuMemDiscardBatchAsync = 789,
  Callback_cuMemDiscardBatchAsync_ptsz = 790,
  Callback_cuMemDiscardAndPrefetchBatchAsync = 791,
  Callback_cuMemDiscardAndPrefetchBatchAsync_ptsz = 792,
  Callback_cuMultiKernelCooperativeDomainCreate = 793,
  Callback_cuMultiKernelCooperativeDomainDestroy = 794,
  Callback_cuCtxGetDevice_v2 = 795,
  Callback_cuMemcpyBatchAsync_v2 = 796,
  Callback_cuMemcpyBatchAsync_v2_ptsz = 797,
  Callback_cuMemcpy3DBatchAsync_v2 = 798,
  Callback_cuMemcpy3DBatchAsync_v2_ptsz = 799,
  Callback_cuCtxSynchronize_v2 = 800,
  Callback_cuMemGetDefaultMemPool = 801,
  Callback_cuMemGetMemPool = 802,
  Callback_cuMemSetMemPool = 803,
  Callback_cuDeviceGetP2PAtomicCapabilities = 804,
  Callback_cuDeviceGetHostAtomicCapabilities = 805,
  Callback_cuDriverGetGpuCodeIsaVersion = 806,
  Callback_cuStreamGetDevResource = 807,
  Callback_cuStreamGetDevResource_ptsz = 808,
  Callback_cuGraphNodeGetContainingGraph = 809,
  Callback_cuGraphNodeGetLocalId = 810,
  Callback_cuGraphNodeGetToolsId = 811,
  Callback_cuGraphGetId = 812,
  Callback_cuGraphExecGetId = 813,
  Callback_cuStreamBeginCaptureToCig_ptsz = 814,
  Callback_cuStreamEndCaptureToCig = 815,
  Callback_cuStreamEndCaptureToCig_ptsz = 816,
  Callback_cuGraphCreateWithArguments = 817,
  Callback_cuGraphNodeAddRelocation = 818,
  Callback_cuGraphLaunchWithArguments = 819,
  Callback_cuMulticastBindMem_v2 = 820,
  Callback_cuMulticastBindAddr_v2 = 821,
  Callback_cuDevSmResourceSplit = 822,
  Callback_cuSubgridScheduleCreate = 823,
  Callback_cuSubgridWorkerGridCreate = 824,
  Callback_cuSubgridWorksetCreate = 825,
  Callback_cuSubgridCreate = 826,
  Callback_cuSubgridScheduleFinalize = 827,
  Callback_cuSubgridScheduleLaunch = 828,
  Callback_cuSubgridScheduleLaunch_ptsz = 829,
  Callback_cuSubgridScheduleDestroy = 830,
  Callback_cuLaunchHostFunc_v2 = 831,
  Callback_cuLaunchHostFunc_v2_ptsz = 832,
  Callback_cuFuncGetDeviceCodeInfo = 833,
  Callback_cuKernelGetDeviceCodeInfo = 834,
  Callback_cuFuncGetParamCount = 835,
  Callback_cuKernelGetParamCount = 836,
  Callback_cuMemcpyWithAttributesAsync = 837,
  Callback_cuMemcpyWithAttributesAsync_ptsz = 838,
  Callback_cuMemcpy3DWithAttributesAsync = 839,
  Callback_cuMemcpy3DWithAttributesAsync_ptsz = 840,
  Callback_cuGraphNodeGetParams = 841,
  Callback_cuCoredumpRegisterStartCallback = 842,
  Callback_cuCoredumpRegisterCompleteCallback = 843,
  Callback_cuCoredumpDeregisterStartCallback = 844,
  Callback_cuCoredumpDeregisterCompleteCallback = 845,
  Callback_cuStreamBeginRecaptureToGraph = 846,
  Callback_cuStreamBeginRecaptureToGraph_ptsz = 847,
};

inline constexpr uint32_t DriverCallbackCount = 848;

inline constexpr std::array<const char *, DriverCallbackCount> DriverCallbackNames{
  "INVALID",
  "cuInit",
  "cuDriverGetVersion",
  "cuDeviceGet",
  "cuDeviceGetCount",
  "cuDeviceGetName",
  "cuDeviceComputeCapability",
  "cuDeviceTotalMem",
  "cuDeviceGetProperties",
  "cuDeviceGetAttribute",
  "cuCtxCreate",
  "cuCtxDestroy",
  "cuCtxAttach",
  "cuCtxDetach",
  "cuCtxPushCurrent",
  "cuCtxPopCurrent",
  "cuCtxGetDevice",
  "cuCtxSynchronize",
  "cuModuleLoad",
  "cuModuleLoadData",
  "cuModuleLoadDataEx",
  "cuModuleLoadFatBinary",
  "cuModuleUnload",
  "cuModuleGetFunction",
  "cuModuleGetGlobal",
  "cu64ModuleGetGlobal",
  "cuModuleGetTexRef",
  "cuMemGetInfo",
  "cu64MemGetInfo",
  "cuMemAlloc",
  "cu64MemAlloc",
  "cuMemAllocPitch",
  "cu64MemAllocPitch",
  "cuMemFree",
  "cu64MemFree",
  "cuMemGetAddressRange",
  "cu64MemGetAddressRange",
  "cuMemAllocHost",
  "cuMemFreeHost",
  "cuMemHostAlloc",
  "cuMemHostGetDevicePointer",
  "cu64MemHostGetDevicePointer",
  "cuMemHostGetFlags",
  "cuMemcpyHtoD",
  "cu64MemcpyHtoD",
  "cuMemcpyDtoH",
  "cu64MemcpyDtoH",
  "cuMemcpyDtoD",
  "cu64MemcpyDtoD",
  "cuMemcpyDtoA",
  "cu64MemcpyDtoA",
  "cuMemcpyAtoD",
  "cu64MemcpyAtoD",
  "cuMemcpyHtoA",
  "cuMemcpyAtoH",
  "cuMemcpyAtoA",
  "cuMemcpy2D",
  "cuMemcpy2DUnaligned",
  "cuMemcpy3D",
  "cu64Memcpy3D",
  "cuMemcpyHtoDAsync",
  "cu64MemcpyHtoDAsync",
  "cuMemcpyDtoHAsync",
  "cu64MemcpyDtoHAsync",
  "cuMemcpyDtoDAsync",
  "cu64MemcpyDtoDAsync",
  "cuMemcpyHtoAAsync",
  "cuMemcpyAtoHAsync",
  "cuMemcpy2DAsync",
  "cuMemcpy3DAsync",
  "cu64Memcpy3DAsync",
  "cuMemsetD8",
  "cu64MemsetD8",
  "cuMemsetD16",
  "cu64MemsetD16",
  "cuMemsetD32",
  "cu64MemsetD32",
  "cuMemsetD2D8",
  "cu64MemsetD2D8",
  "cuMemsetD2D16",
  "cu64MemsetD2D16",
  "cuMemsetD2D32",
  "cu64MemsetD2D32",
  "cuFuncSetBlockShape",
  "cuFuncSetSharedSize",
  "cuFuncGetAttribute",
  "cuFuncSetCacheConfig",
  "cuArrayCreate",
  "cuArrayGetDescriptor",
  "cuArrayDestroy",
  "cuArray3DCreate",
  "cuArray3DGetDescriptor",
  "cuTexRefCreate",
  "cuTexRefDestroy",
  "cuTexRefSetArray",
  "cuTexRefSetAddress",
  "cu64TexRefSetAddress",
  "cuTexRefSetAddress2D",
  "cu64TexRefSetAddress2D",
  "cuTexRefSetFormat",
  "cuTexRefSetAddressMode",
  "cuTexRefSetFilterMode",
  "cuTexRefSetFlags",
  "cuTexRefGetAddress",
  "cu64TexRefGetAddress",
  "cuTexRefGetArray",
  "cuTexRefGetAddressMode",
  "cuTexRefGetFilterMode",
  "cuTexRefGetFormat",
  "cuTexRefGetFlags",
  "cuParamSetSize",
  "cuParamSeti",
  "cuParamSetf",
  "cuParamSetv",
  "cuParamSetTexRef",
  "cuLaunch",
  "cuLaunchGrid",
  "cuLaunchGridAsync",
  "cuEventCreate",
  "cuEventRecord",
  "cuEventQuery",
  "cuEventSynchronize",
  "cuEventDestroy",
  "cuEventElapsedTime",
  "cuStreamCreate",
  "cuStreamQuery",
  "cuStreamSynchronize",
  "cuStreamDestroy",
  "cuGraphicsUnregisterResource",
  "cuGraphicsSubResourceGetMappedArray",
  "cuGraphicsResourceGetMappedPointer",
  "cu64GraphicsResourceGetMappedPointer",
  "cuGraphicsResourceSetMapFlags",
  "cuGraphicsMapResources",
  "cuGraphicsUnmapResources",
  "cuGetExportTable",
  "cuCtxSetLimit",
  "cuCtxGetLimit",
  "cuD3D10GetDevice",
  "cuD3D10CtxCreate",
  "cuGraphicsD3D10RegisterResource",
  "cuD3D10RegisterResource",
  "cuD3D10UnregisterResource",
  "cuD3D10MapResources",
  "cuD3D10UnmapResources",
  "cuD3D10ResourceSetMapFlags",
  "cuD3D10ResourceGetMappedArray",
  "cuD3D10ResourceGetMappedPointer",
  "cuD3D10ResourceGetMappedSize",
  "cuD3D10ResourceGetMappedPitch",
  "cuD3D10ResourceGetSurfaceDimensions",
  "cuD3D11GetDevice",
  "cuD3D11CtxCreate",
  "cuGraphicsD3D11RegisterResource",
  "cuD3D9GetDevice",
  "cuD3D9CtxCreate",
  "cuGraphicsD3D9RegisterResource",
  "cuD3D9GetDirect3DDevice",
  "cuD3D9RegisterResource",
  "cuD3D9UnregisterResource",
  "cuD3D9MapResources",
  "cuD3D9UnmapResources",
  "cuD3D9ResourceSetMapFlags",
  "cuD3D9ResourceGetSurfaceDimensions",
  "cuD3D9ResourceGetMappedArray",
  "cuD3D9ResourceGetMappedPointer",
  "cuD3D9ResourceGetMappedSize",
  "cuD3D9ResourceGetMappedPitch",
  "cuD3D9Begin",
  "cuD3D9End",
  "cuD3D9RegisterVertexBuffer",
  "cuD3D9MapVertexBuffer",
  "cuD3D9UnmapVertexBuffer",
  "cuD3D9UnregisterVertexBuffer",
  "cuGLCtxCreate",
  "cuGraphicsGLRegisterBuffer",
  "cuGraphicsGLRegisterImage",
  "cuWGLGetDevice",
  "cuGLInit",
  "cuGLRegisterBufferObject",
  "cuGLMapBufferObject",
  "cuGLUnmapBufferObject",
  "cuGLUnregisterBufferObject",
  "cuGLSetBufferObjectMapFlags",
  "cuGLMapBufferObjectAsync",
  "cuGLUnmapBufferObjectAsync",
  "cuVDPAUGetDevice",
  "cuVDPAUCtxCreate",
  "cuGraphicsVDPAURegisterVideoSurface",
  "cuGraphicsVDPAURegisterOutputSurface",
  "cuModuleGetSurfRef",
  "cuSurfRefCreate",
  "cuSurfRefDestroy",
  "cuSurfRefSetFormat",
  "cuSurfRefSetArray",
  "cuSurfRefGetFormat",
  "cuSurfRefGetArray",
  "cu64DeviceTotalMem",
  "cu64D3D10ResourceGetMappedPointer",
  "cu64D3D10ResourceGetMappedSize",
  "cu64D3D10ResourceGetMappedPitch",
  "cu64D3D10ResourceGetSurfaceDimensions",
  "cu64D3D9ResourceGetSurfaceDimensions",
  "cu64D3D9ResourceGetMappedPointer",
  "cu64D3D9ResourceGetMappedSize",
  "cu64D3D9ResourceGetMappedPitch",
  "cu64D3D9MapVertexBuffer",
  "cu64GLMapBufferObject",
  "cu64GLMapBufferObjectAsync",
  "cuD3D11GetDevices",
  "cuD3D11CtxCreateOnDevice",
  "cuD3D10GetDevices",
  "cuD3D10CtxCreateOnDevice",
  "cuD3D9GetDevices",
  "cuD3D9CtxCreateOnDevice",
  "cu64MemHostAlloc",
  "cuMemsetD8Async",
  "cu64MemsetD8Async",
  "cuMemsetD16Async",
  "cu64MemsetD16Async",
  "cuMemsetD32Async",
  "cu64MemsetD32Async",
  "cuMemsetD2D8Async",
  "cu64MemsetD2D8Async",
  "cuMemsetD2D16Async",
  "cu64MemsetD2D16Async",
  "cuMemsetD2D32Async",
  "cu64MemsetD2D32Async",
  "cu64ArrayCreate",
  "cu64ArrayGetDescriptor",
  "cu64Array3DCreate",
  "cu64Array3DGetDescriptor",
  "cu64Memcpy2D",
  "cu64Memcpy2DUnaligned",
  "cu64Memcpy2DAsync",
  "cuCtxCreate_v2",
  "cuD3D10CtxCreate_v2",
  "cuD3D11CtxCreate_v2",
  "cuD3D9CtxCreate_v2",
  "cuGLCtxCreate_v2",
  "cuVDPAUCtxCreate_v2",
  "cuModuleGetGlobal_v2",
  "cuMemGetInfo_v2",
  "cuMemAlloc_v2",
  "cuMemAllocPitch_v2",
  "cuMemFree_v2",
  "cuMemGetAddressRange_v2",
  "cuMemHostGetDevicePointer_v2",
  "cuMemcpy_v2",
  "cuMemsetD8_v2",
  "cuMemsetD16_v2",
  "cuMemsetD32_v2",
  "cuMemsetD2D8_v2",
  "cuMemsetD2D16_v2",
  "cuMemsetD2D32_v2",
  "cuTexRefSetAddress_v2",
  "cuTexRefSetAddress2D_v2",
  "cuTexRefGetAddress_v2",
  "cuGraphicsResourceGetMappedPointer_v2",
  "cuDeviceTotalMem_v2",
  "cuD3D10ResourceGetMappedPointer_v2",
  "cuD3D10ResourceGetMappedSize_v2",
  "cuD3D10ResourceGetMappedPitch_v2",
  "cuD3D10ResourceGetSurfaceDimensions_v2",
  "cuD3D9ResourceGetSurfaceDimensions_v2",
  "cuD3D9ResourceGetMappedPointer_v2",
  "cuD3D9ResourceGetMappedSize_v2",
  "cuD3D9ResourceGetMappedPitch_v2",
  "cuD3D9MapVertexBuffer_v2",
  "cuGLMapBufferObject_v2",
  "cuGLMapBufferObjectAsync_v2",
  "cuMemHostAlloc_v2",
  "cuArrayCreate_v2",
  "cuArrayGetDescriptor_v2",
  "cuArray3DCreate_v2",
  "cuArray3DGetDescriptor_v2",
  "cuMemcpyHtoD_v2",
  "cuMemcpyHtoDAsync_v2",
  "cuMemcpyDtoH_v2",
  "cuMemcpyDtoHAsync_v2",
  "cuMemcpyDtoD_v2",
  "cuMemcpyDtoDAsync_v2",
  "cuMemcpyAtoH_v2",
  "cuMemcpyAtoHAsync_v2",
  "cuMemcpyAtoD_v2",
  "cuMemcpyDtoA_v2",
  "cuMemcpyAtoA_v2",
  "cuMemcpy2D_v2",
  "cuMemcpy2DUnaligned_v2",
  "cuMemcpy2DAsync_v2",
  "cuMemcpy3D_v2",
  "cuMemcpy3DAsync_v2",
  "cuMemcpyHtoA_v2",
  "cuMemcpyHtoAAsync_v2",
  "cuMemAllocHost_v2",
  "cuStreamWaitEvent",
  "cuCtxGetApiVersion",
  "cuD3D10GetDirect3DDevice",
  "cuD3D11GetDirect3DDevice",
  "cuCtxGetCacheConfig",
  "cuCtxSetCacheConfig",
  "cuMemHostRegister",
  "cuMemHostUnregister",
  "cuCtxSetCurrent",
  "cuCtxGetCurrent",
  "cuMemcpy",
  "cuMemcpyAsync",
  "cuLaunchKernel",
  "cuProfilerStart",
  "cuProfilerStop",
  "cuPointerGetAttribute",
  "cuProfilerInitialize",
  "cuDeviceCanAccessPeer",
  "cuCtxEnablePeerAccess",
  "cuCtxDisablePeerAccess",
  "cuMemPeerRegister",
  "cuMemPeerUnregister",
  "cuMemPeerGetDevicePointer",
  "cuMemcpyPeer",
  "cuMemcpyPeerAsync",
  "cuMemcpy3DPeer",
  "cuMemcpy3DPeerAsync",
  "cuCtxDestroy_v2",
  "cuCtxPushCurrent_v2",
  "cuCtxPopCurrent_v2",
  "cuEventDestroy_v2",
  "cuStreamDestroy_v2",
  "cuTexRefSetAddress2D_v3",
  "cuIpcGetMemHandle",
  "cuIpcOpenMemHandle",
  "cuIpcCloseMemHandle",
  "cuDeviceGetByPCIBusId",
  "cuDeviceGetPCIBusId",
  "cuGLGetDevices",
  "cuIpcGetEventHandle",
  "cuIpcOpenEventHandle",
  "cuCtxSetSharedMemConfig",
  "cuCtxGetSharedMemConfig",
  "cuFuncSetSharedMemConfig",
  "cuTexObjectCreate",
  "cuTexObjectDestroy",
  "cuTexObjectGetResourceDesc",
  "cuTexObjectGetTextureDesc",
  "cuSurfObjectCreate",
  "cuSurfObjectDestroy",
  "cuSurfObjectGetResourceDesc",
  "cuStreamAddCallback",
  "cuMipmappedArrayCreate",
  "cuMipmappedArrayGetLevel",
  "cuMipmappedArrayDestroy",
  "cuTexRefSetMipmappedArray",
  "cuTexRefSetMipmapFilterMode",
  "cuTexRefSetMipmapLevelBias",
  "cuTexRefSetMipmapLevelClamp",
  "cuTexRefSetMaxAnisotropy",
  "cuTexRefGetMipmappedArray",
  "cuTexRefGetMipmapFilterMode",
  "cuTexRefGetMipmapLevelBias",
  "cuTexRefGetMipmapLevelClamp",
  "cuTexRefGetMaxAnisotropy",
  "cuGraphicsResourceGetMappedMipmappedArray",
  "cuTexObjectGetResourceViewDesc",
  "cuLinkCreate",
  "cuLinkAddData",
  "cuLinkAddFile",
  "cuLinkComplete",
  "cuLinkDestroy",
  "cuStreamCreateWithPriority",
  "cuStreamGetPriority",
  "cuStreamGetFlags",
  "cuCtxGetStreamPriorityRange",
  "cuMemAllocManaged",
  "cuGetErrorString",
  "cuGetErrorName",
  "cuOccupancyMaxActiveBlocksPerMultiprocessor",
  "cuCompilePtx",
  "cuBinaryFree",
  "cuStreamAttachMemAsync",
  "cuPointerSetAttribute",
  "cuMemHostRegister_v2",
  "cuGraphicsResourceSetMapFlags_v2",
  "cuLinkCreate_v2",
  "cuLinkAddData_v2",
  "cuLinkAddFile_v2",
  "cuOccupancyMaxPotentialBlockSize",
  "cuGLGetDevices_v2",
  "cuDevicePrimaryCtxRetain",
  "cuDevicePrimaryCtxRelease",
  "cuDevicePrimaryCtxSetFlags",
  "cuDevicePrimaryCtxReset",
  "cuGraphicsEGLRegisterImage",
  "cuCtxGetFlags",
  "cuDevicePrimaryCtxGetState",
  "cuEGLStreamConsumerConnect",
  "cuEGLStreamConsumerDisconnect",
  "cuEGLStreamConsumerAcquireFrame",
  "cuEGLStreamConsumerReleaseFrame",
  "cuMemcpyHtoD_v2_ptds",
  "cuMemcpyDtoH_v2_ptds",
  "cuMemcpyDtoD_v2_ptds",
  "cuMemcpyDtoA_v2_ptds",
  "cuMemcpyAtoD_v2_ptds",
  "cuMemcpyHtoA_v2_ptds",
  "cuMemcpyAtoH_v2_ptds",
  "cuMemcpyAtoA_v2_ptds",
  "cuMemcpy2D_v2_ptds",
  "cuMemcpy2DUnaligned_v2_ptds",
  "cuMemcpy3D_v2_ptds",
  "cuMemcpy_ptds",
  "cuMemcpyPeer_ptds",
  "cuMemcpy3DPeer_ptds",
  "cuMemsetD8_v2_ptds",
  "cuMemsetD16_v2_ptds",
  "cuMemsetD32_v2_ptds",
  "cuMemsetD2D8_v2_ptds",
  "cuMemsetD2D16_v2_ptds",
  "cuMemsetD2D32_v2_ptds",
  "cuGLMapBufferObject_v2_ptds",
  "cuMemcpyAsync_ptsz",
  "cuMemcpyHtoAAsync_v2_ptsz",
  "cuMemcpyAtoHAsync_v2_ptsz",
  "cuMemcpyHtoDAsync_v2_ptsz",
  "cuMemcpyDtoHAsync_v2_ptsz",
  "cuMemcpyDtoDAsync_v2_ptsz",
  "cuMemcpy2DAsync_v2_ptsz",
  "cuMemcpy3DAsync_v2_ptsz",
  "cuMemcpyPeerAsync_ptsz",
  "cuMemcpy3DPeerAsync_ptsz",
  "cuMemsetD8Async_ptsz",
  "cuMemsetD16Async_ptsz",
  "cuMemsetD32Async_ptsz",
  "cuMemsetD2D8Async_ptsz",
  "cuMemsetD2D16Async_ptsz",
  "cuMemsetD2D32Async_ptsz",
  "cuStreamGetPriority_ptsz",
  "cuStreamGetFlags_ptsz",
  "cuStreamWaitEvent_ptsz",
  "cuStreamAddCallback_ptsz",
  "cuStreamAttachMemAsync_ptsz",
  "cuStreamQuery_ptsz",
  "cuStreamSynchronize_ptsz",
  "cuEventRecord_ptsz",
  "cuLaunchKernel_ptsz",
  "cuGraphicsMapResources_ptsz",
  "cuGraphicsUnmapResources_ptsz",
  "cuGLMapBufferObjectAsync_v2_ptsz",
  "cuEGLStreamProducerConnect",
  "cuEGLStreamProducerDisconnect",
  "cuEGLStreamProducerPresentFrame",
  "cuGraphicsResourceGetMappedEglFrame",
  "cuPointerGetAttributes",
  "cuOccupancyMaxActiveBlocksPerMultiprocessorWithFlags",
  "cuOccupancyMaxPotentialBlockSizeWithFlags",
  "cuEGLStreamProducerReturnFrame",
  "cuDeviceGetP2PAttribute",
  "cuTexRefSetBorderColor",
  "cuTexRefGetBorderColor",
  "cuMemAdvise",
  "cuStreamWaitValue32",
  "cuStreamWaitValue32_ptsz",
  "cuStreamWriteValue32",
  "cuStreamWriteValue32_ptsz",
  "cuStreamBatchMemOp",
  "cuStreamBatchMemOp_ptsz",
  "cuNVNbufferGetPointer",
  "cuNVNtextureGetArray",
  "cuNNSetAllocator",
  "cuMemPrefetchAsync",
  "cuMemPrefetchAsync_ptsz",
  "cuEventCreateFromNVNSync",
  "cuEGLStreamConsumerConnectWithFlags",
  "cuMemRangeGetAttribute",
  "cuMemRangeGetAttributes",
  "cuStreamWaitValue64",
  "cuStreamWaitValue64_ptsz",
  "cuStreamWriteValue64",
  "cuStreamWriteValue64_ptsz",
  "cuLaunchCooperativeKernel",
  "cuLaunchCooperativeKernel_ptsz",
  "cuEventCreateFromEGLSync",
  "cuLaunchCooperativeKernelMultiDevice",
  "cuFuncSetAttribute",
  "cuDeviceGetUuid",
  "cuStreamGetCtx",
  "cuStreamGetCtx_ptsz",
  "cuImportExternalMemory",
  "cuExternalMemoryGetMappedBuffer",
  "cuExternalMemoryGetMappedMipmappedArray",
  "cuDestroyExternalMemory",
  "cuImportExternalSemaphore",
  "cuSignalExternalSemaphoresAsync",
  "cuSignalExternalSemaphoresAsync_ptsz",
  "cuWaitExternalSemaphoresAsync",
  "cuWaitExternalSemaphoresAsync_ptsz",
  "cuDestroyExternalSemaphore",
  "cuStreamBeginCapture",
  "cuStreamBeginCapture_ptsz",
  "cuStreamEndCapture",
  "cuStreamEndCapture_ptsz",
  "cuStreamIsCapturing",
  "cuStreamIsCapturing_ptsz",
  "cuGraphCreate",
  "cuGraphAddKernelNode",
  "cuGraphKernelNodeGetParams",
  "cuGraphAddMemcpyNode",
  "cuGraphMemcpyNodeGetParams",
  "cuGraphAddMemsetNode",
  "cuGraphMemsetNodeGetParams",
  "cuGraphMemsetNodeSetParams",
  "cuGraphNodeGetType",
  "cuGraphGetRootNodes",
  "cuGraphNodeGetDependencies",
  "cuGraphNodeGetDependentNodes",
  "cuGraphInstantiate",
  "cuGraphLaunch",
  "cuGraphLaunch_ptsz",
  "cuGraphExecDestroy",
  "cuGraphDestroy",
  "cuGraphAddDependencies",
  "cuGraphRemoveDependencies",
  "cuGraphMemcpyNodeSetParams",
  "cuGraphKernelNodeSetParams",
  "cuGraphDestroyNode",
  "cuGraphClone",
  "cuGraphNodeFindInClone",
  "cuGraphAddChildGraphNode",
  "cuGraphAddEmptyNode",
  "cuLaunchHostFunc",
  "cuLaunchHostFunc_ptsz",
  "cuGraphChildGraphNodeGetGraph",
  "cuGraphAddHostNode",
  "cuGraphHostNodeGetParams",
  "cuDeviceGetLuid",
  "cuGraphHostNodeSetParams",
  "cuGraphGetNodes",
  "cuGraphGetEdges",
  "cuStreamGetCaptureInfo",
  "cuStreamGetCaptureInfo_ptsz",
  "cuGraphExecKernelNodeSetParams",
  "cuStreamBeginCapture_v2",
  "cuStreamBeginCapture_v2_ptsz",
  "cuThreadExchangeStreamCaptureMode",
  "cuDeviceGetNvSciSyncAttributes",
  "cuOccupancyAvailableDynamicSMemPerBlock",
  "cuDevicePrimaryCtxRelease_v2",
  "cuDevicePrimaryCtxReset_v2",
  "cuDevicePrimaryCtxSetFlags_v2",
  "cuMemAddressReserve",
  "cuMemAddressFree",
  "cuMemCreate",
  "cuMemRelease",
  "cuMemMap",
  "cuMemUnmap",
  "cuMemSetAccess",
  "cuMemExportToShareableHandle",
  "cuMemImportFromShareableHandle",
  "cuMemGetAllocationGranularity",
  "cuMemGetAllocationPropertiesFromHandle",
  "cuMemGetAccess",
  "cuStreamSetFlags",
  "cuStreamSetFlags_ptsz",
  "cuGraphExecUpdate",
  "cuGraphExecMemcpyNodeSetParams",
  "cuGraphExecMemsetNodeSetParams",
  "cuGraphExecHostNodeSetParams",
  "cuMemRetainAllocationHandle",
  "cuFuncGetModule",
  "cuIpcOpenMemHandle_v2",
  "cuCtxResetPersistingL2Cache",
  "cuGraphKernelNodeCopyAttributes",
  "cuGraphKernelNodeGetAttribute",
  "cuGraphKernelNodeSetAttribute",
  "cuStreamCopyAttributes",
  "cuStreamCopyAttributes_ptsz",
  "cuStreamGetAttribute",
  "cuStreamGetAttribute_ptsz",
  "cuStreamSetAttribute",
  "cuStreamSetAttribute_ptsz",
  "cuGraphInstantiate_v2",
  "cuDeviceGetTexture1DLinearMaxWidth",
  "cuGraphUpload",
  "cuGraphUpload_ptsz",
  "cuArrayGetSparseProperties",
  "cuMipmappedArrayGetSparseProperties",
  "cuMemMapArrayAsync",
  "cuMemMapArrayAsync_ptsz",
  "cuGraphExecChildGraphNodeSetParams",
  "cuEventRecordWithFlags",
  "cuEventRecordWithFlags_ptsz",
  "cuGraphAddEventRecordNode",
  "cuGraphAddEventWaitNode",
  "cuGraphEventRecordNodeGetEvent",
  "cuGraphEventWaitNodeGetEvent",
  "cuGraphEventRecordNodeSetEvent",
  "cuGraphEventWaitNodeSetEvent",
  "cuGraphExecEventRecordNodeSetEvent",
  "cuGraphExecEventWaitNodeSetEvent",
  "cuArrayGetPlane",
  "cuMemAllocAsync",
  "cuMemAllocAsync_ptsz",
  "cuMemFreeAsync",
  "cuMemFreeAsync_ptsz",
  "cuMemPoolTrimTo",
  "cuMemPoolSetAttribute",
  "cuMemPoolGetAttribute",
  "cuMemPoolSetAccess",
  "cuDeviceGetDefaultMemPool",
  "cuMemPoolCreate",
  "cuMemPoolDestroy",
  "cuDeviceSetMemPool",
  "cuDeviceGetMemPool",
  "cuMemAllocFromPoolAsync",
  "cuMemAllocFromPoolAsync_ptsz",
  "cuMemPoolExportToShareableHandle",
  "cuMemPoolImportFromShareableHandle",
  "cuMemPoolExportPointer",
  "cuMemPoolImportPointer",
  "cuMemPoolGetAccess",
  "cuGraphAddExternalSemaphoresSignalNode",
  "cuGraphExternalSemaphoresSignalNodeGetParams",
  "cuGraphExternalSemaphoresSignalNodeSetParams",
  "cuGraphAddExternalSemaphoresWaitNode",
  "cuGraphExternalSemaphoresWaitNodeGetParams",
  "cuGraphExternalSemaphoresWaitNodeSetParams",
  "cuGraphExecExternalSemaphoresSignalNodeSetParams",
  "cuGraphExecExternalSemaphoresWaitNodeSetParams",
  "cuGetProcAddress",
  "cuFlushGPUDirectRDMAWrites",
  "cuGraphDebugDotPrint",
  "cuStreamGetCaptureInfo_v2",
  "cuStreamGetCaptureInfo_v2_ptsz",
  "cuStreamUpdateCaptureDependencies",
  "cuStreamUpdateCaptureDependencies_ptsz",
  "cuUserObjectCreate",
  "cuUserObjectRetain",
  "cuUserObjectRelease",
  "cuGraphRetainUserObject",
  "cuGraphReleaseUserObject",
  "cuGraphAddMemAllocNode",
  "cuGraphAddMemFreeNode",
  "cuDeviceGraphMemTrim",
  "cuDeviceGetGraphMemAttribute",
  "cuDeviceSetGraphMemAttribute",
  "cuGraphInstantiateWithFlags",
  "cuDeviceGetExecAffinitySupport",
  "cuCtxCreate_v3",
  "cuCtxGetExecAffinity",
  "cuDeviceGetUuid_v2",
  "cuGraphMemAllocNodeGetParams",
  "cuGraphMemFreeNodeGetParams",
  "cuGraphNodeSetEnabled",
  "cuGraphNodeGetEnabled",
  "cuLaunchKernelEx",
  "cuLaunchKernelEx_ptsz",
  "cuArrayGetMemoryRequirements",
  "cuMipmappedArrayGetMemoryRequirements",
  "cuGraphInstantiateWithParams",
  "cuGraphInstantiateWithParams_ptsz",
  "cuGraphExecGetFlags",
  "cuStreamWaitValue32_v2",
  "cuStreamWaitValue32_v2_ptsz",
  "cuStreamWaitValue64_v2",
  "cuStreamWaitValue64_v2_ptsz",
  "cuStreamWriteValue32_v2",
  "cuStreamWriteValue32_v2_ptsz",
  "cuStreamWriteValue64_v2",
  "cuStreamWriteValue64_v2_ptsz",
  "cuStreamBatchMemOp_v2",
  "cuStreamBatchMemOp_v2_ptsz",
  "cuGraphAddBatchMemOpNode",
  "cuGraphBatchMemOpNodeGetParams",
  "cuGraphBatchMemOpNodeSetParams",
  "cuGraphExecBatchMemOpNodeSetParams",
  "cuModuleGetLoadingMode",
  "cuMemGetHandleForAddressRange",
  "cuOccupancyMaxPotentialClusterSize",
  "cuOccupancyMaxActiveClusters",
  "cuGetProcAddress_v2",
  "cuLibraryLoadData",
  "cuLibraryLoadFromFile",
  "cuLibraryUnload",
  "cuLibraryGetKernel",
  "cuLibraryGetModule",
  "cuKernelGetFunction",
  "cuLibraryGetGlobal",
  "cuLibraryGetManaged",
  "cuKernelGetAttribute",
  "cuKernelSetAttribute",
  "cuKernelSetCacheConfig",
  "cuGraphAddKernelNode_v2",
  "cuGraphKernelNodeGetParams_v2",
  "cuGraphKernelNodeSetParams_v2",
  "cuGraphExecKernelNodeSetParams_v2",
  "cuStreamGetId",
  "cuStreamGetId_ptsz",
  "cuCtxGetId",
  "cuGraphExecUpdate_v2",
  "cuTensorMapEncodeTiled",
  "cuTensorMapEncodeIm2col",
  "cuTensorMapReplaceAddress",
  "cuLibraryGetUnifiedFunction",
  "cuCoredumpGetAttribute",
  "cuCoredumpGetAttributeGlobal",
  "cuCoredumpSetAttribute",
  "cuCoredumpSetAttributeGlobal",
  "cuCtxSetFlags",
  "cuMulticastCreate",
  "cuMulticastAddDevice",
  "cuMulticastBindMem",
  "cuMulticastBindAddr",
  "cuMulticastUnbind",
  "cuMulticastGetGranularity",
  "cuGraphAddNode",
  "cuGraphNodeSetParams",
  "cuGraphExecNodeSetParams",
  "cuMemAdvise_v2",
  "cuMemPrefetchAsync_v2",
  "cuMemPrefetchAsync_v2_ptsz",
  "cuFuncGetName",
  "cuKernelGetName",
  "cuStreamBeginCaptureToGraph",
  "cuStreamBeginCaptureToGraph_ptsz",
  "cuGraphConditionalHandleCreate",
  "cuGraphAddNode_v2",
  "cuGraphGetEdges_v2",
  "cuGraphNodeGetDependencies_v2",
  "cuGraphNodeGetDependentNodes_v2",
  "cuGraphAddDependencies_v2",
  "cuGraphRemoveDependencies_v2",
  "cuStreamGetCaptureInfo_v3",
  "cuStreamGetCaptureInfo_v3_ptsz",
  "cuStreamUpdateCaptureDependencies_v2",
  "cuStreamUpdateCaptureDependencies_v2_ptsz",
  "cuFuncGetParamInfo",
  "cuKernelGetParamInfo",
  "cuDeviceRegisterAsyncNotification",
  "cuDeviceUnregisterAsyncNotification",
  "cuModuleGetFunctionCount",
  "cuModuleEnumerateFunctions",
  "cuLibraryGetKernelCount",
  "cuLibraryEnumerateKernels",
  "cuFuncIsLoaded",
  "cuFuncLoad",
  "cuGreenCtxCreate",
  "cuGreenCtxDestroy",
  "cuDeviceGetDevResource",
  "cuCtxGetDevResource",
  "cuGreenCtxGetDevResource",
  "cuDevResourceGenerateDesc",
  "cuGreenCtxRecordEvent",
  "cuGreenCtxWaitEvent",
  "cuDevSmResourceSplitByCount",
  "cuStreamGetGreenCtx",
  "cuCtxFromGreenCtx",
  "cuKernelGetLibrary",
  "cuCtxRecordEvent",
  "cuCtxWaitEvent",
  "cuCtxCreate_v4",
  "cuGreenCtxStreamCreate",
  "cuStreamGetCtx_v2",
  "cuStreamGetCtx_v2_ptsz",
  "cuMemBatchDecompressAsync",
  "cuMemBatchDecompressAsync_ptsz",
  "cuLogsRegisterCallback",
  "cuLogsUnregisterCallback",
  "cuLogsCurrent",
  "cuLogsDumpToFile",
  "cuLogsDumpToMemory",
  "cuCheckpointProcessGetRestoreThreadId",
  "cuCheckpointProcessGetState",
  "cuCheckpointProcessLock",
  "cuCheckpointProcessCheckpoint",
  "cuCheckpointProcessRestore",
  "cuCheckpointProcessUnlock",
  "cuStreamGetDevice",
  "cuStreamGetDevice_ptsz",
  "cuMemcpyBatchAsync",
  "cuMemcpyBatchAsync_ptsz",
  "cuMemcpy3DBatchAsync",
  "cuMemcpy3DBatchAsync_ptsz",
  "cuEventElapsedTime_v2",
  "cuTensorMapEncodeIm2colWide",
  "cuGreenCtxGetId",
  "cuStreamBeginCaptureToCig",
  "cuMemPrefetchBatchAsync",
  "cuMemPrefetchBatchAsync_ptsz",
  "cuSemaphoreCreate",
  "cuSemaphoreExport",
  "cuSemaphoreDestroy",
  "cuMemDiscardBatchAsync",
  "cuMemDiscardBatchAsync_ptsz",
  "cuMemDiscardAndPrefetchBatchAsync",
  "cuMemDiscardAndPrefetchBatchAsync_ptsz",
  "cuMultiKernelCooperativeDomainCreate",
  "cuMultiKernelCooperativeDomainDestroy",
  "cuCtxGetDevice_v2",
  "cuMemcpyBatchAsync_v2",
  "cuMemcpyBatchAsync_v2_ptsz",
  "cuMemcpy3DBatchAsync_v2",
  "cuMemcpy3DBatchAsync_v2_ptsz",
  "cuCtxSynchronize_v2",
  "cuMemGetDefaultMemPool",
  "cuMemGetMemPool",
  "cuMemSetMemPool",
  "cuDeviceGetP2PAtomicCapabilities",
  "cuDeviceGetHostAtomicCapabilities",
  "cuDriverGetGpuCodeIsaVersion",
  "cuStreamGetDevResource",
  "cuStreamGetDevResource_ptsz",
  "cuGraphNodeGetContainingGraph",
  "cuGraphNodeGetLocalId",
  "cuGraphNodeGetToolsId",
  "cuGraphGetId",
  "cuGraphExecGetId",
  "cuStreamBeginCaptureToCig_ptsz",
  "cuStreamEndCaptureToCig",
  "cuStreamEndCaptureToCig_ptsz",
  "cuGraphCreateWithArguments",
  "cuGraphNodeAddRelocation",
  "cuGraphLaunchWithArguments",
  "cuMulticastBindMem_v2",
  "cuMulticastBindAddr_v2",
  "cuDevSmResourceSplit",
  "cuSubgridScheduleCreate",
  "cuSubgridWorkerGridCreate",
  "cuSubgridWorksetCreate",
  "cuSubgridCreate",
  "cuSubgridScheduleFinalize",
  "cuSubgridScheduleLaunch",
  "cuSubgridScheduleLaunch_ptsz",
  "cuSubgridScheduleDestroy",
  "cuLaunchHostFunc_v2",
  "cuLaunchHostFunc_v2_ptsz",
  "cuFuncGetDeviceCodeInfo",
  "cuKernelGetDeviceCodeInfo",
  "cuFuncGetParamCount",
  "cuKernelGetParamCount",
  "cuMemcpyWithAttributesAsync",
  "cuMemcpyWithAttributesAsync_ptsz",
  "cuMemcpy3DWithAttributesAsync",
  "cuMemcpy3DWithAttributesAsync_ptsz",
  "cuGraphNodeGetParams",
  "cuCoredumpRegisterStartCallback",
  "cuCoredumpRegisterCompleteCallback",
  "cuCoredumpDeregisterStartCallback",
  "cuCoredumpDeregisterCompleteCallback",
  "cuStreamBeginRecaptureToGraph",
  "cuStreamBeginRecaptureToGraph_ptsz",
};

inline constexpr const char *driverCallbackName(uint32_t callback) {
  return callback < DriverCallbackCount ? DriverCallbackNames[callback] : "";
}

#if defined(__CUDA_API_VERSION_INTERNAL)
struct cuArray3DCreate_params {
  CUarray *pHandle;
  const CUDA_ARRAY3D_DESCRIPTOR_v1 *pAllocateArray;
};
#endif

struct cuArray3DCreate_v2_params {
  CUarray *pHandle;
  const CUDA_ARRAY3D_DESCRIPTOR *pAllocateArray;
};

#if defined(__CUDA_API_VERSION_INTERNAL)
struct cuArray3DGetDescriptor_params {
  CUDA_ARRAY3D_DESCRIPTOR_v1 *pArrayDescriptor;
  CUarray hArray;
};
#endif

struct cuArray3DGetDescriptor_v2_params {
  CUDA_ARRAY3D_DESCRIPTOR *pArrayDescriptor;
  CUarray hArray;
};

#if defined(__CUDA_API_VERSION_INTERNAL)
struct cuArrayCreate_params {
  CUarray *pHandle;
  const CUDA_ARRAY_DESCRIPTOR_v1 *pAllocateArray;
};
#endif

struct cuArrayCreate_v2_params {
  CUarray *pHandle;
  const CUDA_ARRAY_DESCRIPTOR *pAllocateArray;
};

struct cuArrayDestroy_params {
  CUarray hArray;
};

#if defined(__CUDA_API_VERSION_INTERNAL)
struct cuArrayGetDescriptor_params {
  CUDA_ARRAY_DESCRIPTOR_v1 *pArrayDescriptor;
  CUarray hArray;
};
#endif

struct cuArrayGetDescriptor_v2_params {
  CUDA_ARRAY_DESCRIPTOR *pArrayDescriptor;
  CUarray hArray;
};

struct cuCtxCreate_params {
  CUcontext *pctx;
  unsigned int flags;
  CUdevice dev;
};

struct cuCtxCreate_v2_params {
  CUcontext *pctx;
  unsigned int flags;
  CUdevice dev;
};

struct cuCtxCreate_v3_params {
  CUcontext *pctx;
  CUexecAffinityParam *paramsArray;
  int numParams;
  unsigned int flags;
  CUdevice dev;
};

struct cuCtxCreate_v4_params {
  CUcontext *pctx;
  CUctxCreateParams *ctxCreateParams;
  unsigned int flags;
  CUdevice dev;
};

struct cuCtxDestroy_v2_params {
  CUcontext ctx;
};

struct cuCtxDetach_params {
  CUcontext ctx;
};

struct cuCtxDisablePeerAccess_params {
  CUcontext peerContext;
};

struct cuCtxEnablePeerAccess_params {
  CUcontext peerContext;
  unsigned int Flags;
};

struct cuCtxGetApiVersion_params {
  CUcontext ctx;
  unsigned int *version;
};

struct cuCtxGetCacheConfig_params {
  CUfunc_cache *pconfig;
};

struct cuCtxGetCurrent_params {
  CUcontext *pctx;
};

struct cuCtxGetDevice_params {
  CUdevice *device;
};

struct cuCtxGetDevice_v2_params {
  CUdevice *device;
  CUcontext ctx;
};

struct cuCtxGetFlags_params {
  unsigned int *flags;
};

struct cuCtxGetId_params {
  CUcontext ctx;
  unsigned long long *ctxId;
};

struct cuCtxGetLimit_params {
  size_t *pvalue;
  CUlimit limit;
};

struct cuCtxGetSharedMemConfig_params {
  CUsharedconfig *pConfig;
};

struct cuCtxGetStreamPriorityRange_params {
  int *leastPriority;
  int *greatestPriority;
};

struct cuCtxPopCurrent_params {
  CUcontext *pctx;
};

struct cuCtxPopCurrent_v2_params {
  CUcontext *pctx;
};

struct cuCtxPushCurrent_params {
  CUcontext ctx;
};

struct cuCtxPushCurrent_v2_params {
  CUcontext ctx;
};

struct cuCtxRecordEvent_params {
  CUcontext hCtx;
  CUevent hEvent;
};

struct cuCtxSetCacheConfig_params {
  CUfunc_cache config;
};

struct cuCtxSetCurrent_params {
  CUcontext ctx;
};

struct cuCtxSetLimit_params {
  CUlimit limit;
  size_t value;
};

struct cuCtxSetSharedMemConfig_params {
  CUsharedconfig config;
};

struct cuCtxSynchronize_v2_params {
  CUcontext ctx;
};

struct cuCtxWaitEvent_params {
  CUcontext hCtx;
  CUevent hEvent;
};

struct cuDestroyExternalMemory_params {
  CUexternalMemory extMem;
};

struct cuDestroyExternalSemaphore_params {
  CUexternalSemaphore extSem;
};

struct cuDeviceCanAccessPeer_params {
  int *canAccessPeer;
  CUdevice dev;
  CUdevice peerDev;
};

struct cuDeviceComputeCapability_params {
  int *major;
  int *minor;
  CUdevice dev;
};

struct cuDeviceGetAttribute_params {
  int *pi;
  CUdevice_attribute attrib;
  CUdevice dev;
};

struct cuDeviceGetByPCIBusId_params {
  CUdevice *dev;
  const char *pciBusId;
};

struct cuDeviceGetCount_params {
  int *count;
};

struct cuDeviceGetDefaultMemPool_params {
  CUmemoryPool *pool_out;
  CUdevice dev;
};

struct cuDeviceGetGraphMemAttribute_params {
  CUdevice device;
  CUgraphMem_attribute attr;
  void *value;
};

struct cuDeviceGetHostAtomicCapabilities_params {
  unsigned int *capabilities;
  const CUatomicOperation *operations;
  unsigned int count;
  CUdevice dev;
};

struct cuDeviceGetLuid_params {
  char *luid;
  unsigned int *deviceNodeMask;
  CUdevice dev;
};

struct cuDeviceGetMemPool_params {
  CUmemoryPool *pool;
  CUdevice dev;
};

struct cuDeviceGetName_params {
  char *name;
  int len;
  CUdevice dev;
};

struct cuDeviceGetP2PAtomicCapabilities_params {
  unsigned int *capabilities;
  const CUatomicOperation *operations;
  unsigned int count;
  CUdevice srcDevice;
  CUdevice dstDevice;
};

struct cuDeviceGetP2PAttribute_params {
  int *value;
  CUdevice_P2PAttribute attrib;
  CUdevice srcDevice;
  CUdevice dstDevice;
};

struct cuDeviceGetPCIBusId_params {
  char *pciBusId;
  int len;
  CUdevice dev;
};

struct cuDeviceGetProperties_params {
  CUdevprop *prop;
  CUdevice dev;
};

struct cuDeviceGetTexture1DLinearMaxWidth_params {
  size_t *maxWidthInElements;
  CUarray_format format;
  unsigned numChannels;
  CUdevice dev;
};

struct cuDeviceGetUuid_params {
  CUuuid *uuid;
  CUdevice dev;
};

struct cuDeviceGetUuid_v2_params {
  CUuuid *uuid;
  CUdevice dev;
};

struct cuDeviceGet_params {
  CUdevice *device;
  int ordinal;
};

struct cuDeviceGraphMemTrim_params {
  CUdevice device;
};

struct cuDevicePrimaryCtxGetState_params {
  CUdevice dev;
  unsigned int *flags;
  int *active;
};

struct cuDevicePrimaryCtxRelease_params {
  CUdevice dev;
};

struct cuDevicePrimaryCtxRelease_v2_params {
  CUdevice dev;
};

struct cuDevicePrimaryCtxReset_params {
  CUdevice dev;
};

struct cuDevicePrimaryCtxReset_v2_params {
  CUdevice dev;
};

struct cuDevicePrimaryCtxRetain_params {
  CUcontext *pctx;
  CUdevice dev;
};

struct cuDevicePrimaryCtxSetFlags_params {
  CUdevice dev;
  unsigned int flags;
};

struct cuDevicePrimaryCtxSetFlags_v2_params {
  CUdevice dev;
  unsigned int flags;
};

struct cuDeviceSetGraphMemAttribute_params {
  CUdevice device;
  CUgraphMem_attribute attr;
  void *value;
};

struct cuDeviceSetMemPool_params {
  CUdevice dev;
  CUmemoryPool pool;
};

struct cuDeviceTotalMem_params {
  unsigned int *bytes;
  CUdevice dev;
};

struct cuDeviceTotalMem_v2_params {
  size_t *bytes;
  CUdevice dev;
};

struct cuDriverGetVersion_params {
  int *driverVersion;
};

struct cuEventCreate_params {
  CUevent *phEvent;
  unsigned int Flags;
};

struct cuEventDestroy_params {
  CUevent hEvent;
};

struct cuEventDestroy_v2_params {
  CUevent hEvent;
};

struct cuEventElapsedTime_params {
  float *pMilliseconds;
  CUevent hStart;
  CUevent hEnd;
};

struct cuEventElapsedTime_v2_params {
  float *pMilliseconds;
  CUevent hStart;
  CUevent hEnd;
};

struct cuEventQuery_params {
  CUevent hEvent;
};

struct cuEventRecordWithFlags_params {
  CUevent hEvent;
  CUstream hStream;
  unsigned int flags;
};

struct cuEventRecord_params {
  CUevent hEvent;
  CUstream hStream;
};

struct cuEventSynchronize_params {
  CUevent hEvent;
};

struct cuExternalMemoryGetMappedBuffer_params {
  CUdeviceptr *devPtr;
  CUexternalMemory extMem;
  const CUDA_EXTERNAL_MEMORY_BUFFER_DESC *bufferDesc;
};

struct cuExternalMemoryGetMappedMipmappedArray_params {
  CUmipmappedArray *mipmap;
  CUexternalMemory extMem;
  const CUDA_EXTERNAL_MEMORY_MIPMAPPED_ARRAY_DESC *mipmapDesc;
};

struct cuFlushGPUDirectRDMAWrites_params {
  CUflushGPUDirectRDMAWritesTarget target;
  CUflushGPUDirectRDMAWritesScope scope;
};

struct cuFuncGetAttribute_params {
  int *pi;
  CUfunction_attribute attrib;
  CUfunction hfunc;
};

struct cuFuncGetParamCount_params {
  CUfunction func;
  size_t *paramCount;
};

struct cuFuncGetParamInfo_params {
  CUfunction func;
  size_t paramIndex;
  size_t *paramOffset;
  size_t *paramSize;
};

struct cuFuncSetAttribute_params {
  CUfunction hfunc;
  CUfunction_attribute attrib;
  int value;
};

struct cuFuncSetCacheConfig_params {
  CUfunction hfunc;
  CUfunc_cache config;
};

struct cuFuncSetSharedMemConfig_params {
  CUfunction hfunc;
  CUsharedconfig config;
};

struct cuGetErrorName_params {
  CUresult error;
  const char **pStr;
};

struct cuGetErrorString_params {
  CUresult error;
  const char **pStr;
};

struct cuGetExportTable_params {
  const void **ppExportTable;
  const CUuuid *pExportTableId;
};

struct cuGetProcAddress_params {
  const char *symbol;
  void **pfn;
  int cudaVersion;
  cuuint64_t flags;
};

struct cuGetProcAddress_v2_params {
  const char *symbol;
  void **pfn;
  int cudaVersion;
  cuuint64_t flags;
  CUdriverProcAddressQueryResult *symbolStatus;
};

struct cuGraphAddDependencies_v2_params {
  CUgraph hGraph;
  const CUgraphNode *from;
  const CUgraphNode *to;
  const CUgraphEdgeData *edgeData;
  size_t numDependencies;
};

struct cuGraphAddEmptyNode_params {
  CUgraphNode *phGraphNode;
  CUgraph hGraph;
  const CUgraphNode *dependencies;
  size_t numDependencies;
};

struct cuGraphAddHostNode_params {
  CUgraphNode *phGraphNode;
  CUgraph hGraph;
  const CUgraphNode *dependencies;
  size_t numDependencies;
  const CUDA_HOST_NODE_PARAMS *nodeParams;
};

#if defined(__CUDA_API_VERSION_INTERNAL)
struct cuGraphAddKernelNode_params {
  CUgraphNode *phGraphNode;
  CUgraph hGraph;
  const CUgraphNode *dependencies;
  size_t numDependencies;
  const CUDA_KERNEL_NODE_PARAMS_v1 *nodeParams;
};
#endif

struct cuGraphAddKernelNode_v2_params {
  CUgraphNode *phGraphNode;
  CUgraph hGraph;
  const CUgraphNode *dependencies;
  size_t numDependencies;
  const CUDA_KERNEL_NODE_PARAMS *nodeParams;
};

struct cuGraphAddMemAllocNode_params {
  CUgraphNode *phGraphNode;
  CUgraph hGraph;
  const CUgraphNode *dependencies;
  size_t numDependencies;
  CUDA_MEM_ALLOC_NODE_PARAMS *nodeParams;
};

struct cuGraphAddMemFreeNode_params {
  CUgraphNode *phGraphNode;
  CUgraph hGraph;
  const CUgraphNode *dependencies;
  size_t numDependencies;
  CUdeviceptr dptr;
};

struct cuGraphAddMemcpyNode_params {
  CUgraphNode *phGraphNode;
  CUgraph hGraph;
  const CUgraphNode *dependencies;
  size_t numDependencies;
  const CUDA_MEMCPY3D *copyParams;
  CUcontext ctx;
};

struct cuGraphAddMemsetNode_params {
  CUgraphNode *phGraphNode;
  CUgraph hGraph;
  const CUgraphNode *dependencies;
  size_t numDependencies;
  const CUDA_MEMSET_NODE_PARAMS *memsetParams;
  CUcontext ctx;
};

struct cuGraphAddNode_v2_params {
  CUgraphNode *phGraphNode;
  CUgraph hGraph;
  const CUgraphNode *dependencies;
  const CUgraphEdgeData *dependencyData;
  size_t numDependencies;
  CUgraphNodeParams *nodeParams;
};

struct cuGraphClone_params {
  CUgraph *phGraphClone;
  CUgraph originalGraph;
};

struct cuGraphConditionalHandleCreate_params {
  CUgraphConditionalHandle *pHandle_out;
  CUgraph hGraph;
  CUcontext ctx;
  unsigned int defaultLaunchValue;
  unsigned int flags;
};

struct cuGraphCreate_params {
  CUgraph *phGraph;
  unsigned int flags;
};

struct cuGraphDebugDotPrint_params {
  CUgraph hGraph;
  const char *path;
  unsigned int flags;
};

struct cuGraphDestroy_params {
  CUgraph hGraph;
};

struct cuGraphExecDestroy_params {
  CUgraphExec hGraphExec;
};

struct cuGraphExecGetFlags_params {
  CUgraphExec hGraphExec;
  cuuint64_t *flags;
};

#if defined(__CUDA_API_VERSION_INTERNAL)
struct cuGraphExecKernelNodeSetParams_params {
  CUgraphExec hGraphExec;
  CUgraphNode hNode;
  const CUDA_KERNEL_NODE_PARAMS_v1 *nodeParams;
};
#endif

struct cuGraphExecKernelNodeSetParams_v2_params {
  CUgraphExec hGraphExec;
  CUgraphNode hNode;
  const CUDA_KERNEL_NODE_PARAMS *nodeParams;
};

struct cuGraphExecUpdate_params {
  CUgraphExec hGraphExec;
  CUgraph hGraph;
  CUgraphNode *hErrorNode_out;
  CUgraphExecUpdateResult *updateResult_out;
};

struct cuGraphExecUpdate_v2_params {
  CUgraphExec hGraphExec;
  CUgraph hGraph;
  CUgraphExecUpdateResultInfo *resultInfo;
};

struct cuGraphGetNodes_params {
  CUgraph hGraph;
  CUgraphNode *nodes;
  size_t *numNodes;
};

struct cuGraphGetRootNodes_params {
  CUgraph hGraph;
  CUgraphNode *rootNodes;
  size_t *numRootNodes;
};

struct cuGraphInstantiateWithFlags_params {
  CUgraphExec *phGraphExec;
  CUgraph hGraph;
  unsigned long long flags;
};

struct cuGraphInstantiateWithParams_params {
  CUgraphExec *phGraphExec;
  CUgraph hGraph;
  CUDA_GRAPH_INSTANTIATE_PARAMS *instantiateParams;
};

struct cuGraphInstantiate_params {
  CUgraphExec *phGraphExec;
  CUgraph hGraph;
  CUgraphNode *phErrorNode;
  char *logBuffer;
  size_t bufferSize;
};

struct cuGraphInstantiate_v2_params {
  CUgraphExec *phGraphExec;
  CUgraph hGraph;
  CUgraphNode *phErrorNode;
  char *logBuffer;
  size_t bufferSize;
};

struct cuGraphKernelNodeGetParams_v2_params {
  CUgraphNode hNode;
  CUDA_KERNEL_NODE_PARAMS *nodeParams;
};

struct cuGraphLaunch_params {
  CUgraphExec hGraph;
  CUstream hStream;
};

struct cuGraphMemAllocNodeGetParams_params {
  CUgraphNode hNode;
  CUDA_MEM_ALLOC_NODE_PARAMS *params_out;
};

struct cuGraphMemFreeNodeGetParams_params {
  CUgraphNode hNode;
  CUdeviceptr *dptr_out;
};

struct cuGraphNodeGetDependencies_v2_params {
  CUgraphNode hNode;
  CUgraphNode *dependencies;
  CUgraphEdgeData *edgeData;
  size_t *numDependencies;
};

struct cuGraphNodeGetParams_params {
  CUgraphNode hNode;
  CUgraphNodeParams *nodeParams;
};

struct cuGraphNodeGetType_params {
  CUgraphNode hNode;
  CUgraphNodeType *type;
};

struct cuGraphRetainUserObject_params {
  CUgraph graph;
  CUuserObject object;
  unsigned int count;
  unsigned int flags;
};

struct cuGraphUpload_params {
  CUgraphExec hGraph;
  CUstream hStream;
};

struct cuImportExternalMemory_params {
  CUexternalMemory *extMem_out;
  const CUDA_EXTERNAL_MEMORY_HANDLE_DESC *memHandleDesc;
};

struct cuImportExternalSemaphore_params {
  CUexternalSemaphore *extSem_out;
  const CUDA_EXTERNAL_SEMAPHORE_HANDLE_DESC *semHandleDesc;
};

struct cuInit_params {
  unsigned int Flags;
};

struct cuIpcCloseMemHandle_params {
  CUdeviceptr dptr;
};

struct cuIpcGetMemHandle_params {
  CUipcMemHandle *pHandle;
  CUdeviceptr dptr;
};

struct cuIpcOpenMemHandle_v2_params {
  CUdeviceptr *pdptr;
  CUipcMemHandle handle;
  unsigned int Flags;
};

struct cuKernelGetAttribute_params {
  int *pi;
  CUfunction_attribute attrib;
  CUkernel kernel;
  CUdevice dev;
};

struct cuKernelGetFunction_params {
  CUfunction *pFunc;
  CUkernel kernel;
};

struct cuKernelSetAttribute_params {
  CUfunction_attribute attrib;
  int val;
  CUkernel kernel;
  CUdevice dev;
};

struct cuKernelSetCacheConfig_params {
  CUkernel kernel;
  CUfunc_cache config;
  CUdevice dev;
};

struct cuLaunchCooperativeKernel_params {
  CUfunction f;
  unsigned int gridDimX;
  unsigned int gridDimY;
  unsigned int gridDimZ;
  unsigned int blockDimX;
  unsigned int blockDimY;
  unsigned int blockDimZ;
  unsigned int sharedMemBytes;
  CUstream hStream;
  void **kernelParams;
};

struct cuLaunchHostFunc_params {
  CUstream hStream;
  CUhostFn fn;
  void *userData;
};

struct cuLaunchHostFunc_v2_params {
  CUstream hStream;
  CUhostFn fn;
  void *userData;
  unsigned int syncMode;
};

struct cuLaunchKernelEx_params {
  const CUlaunchConfig *config;
  CUfunction f;
  void **kernelParams;
  void **extra;
};

struct cuLaunchKernel_params {
  CUfunction f;
  unsigned int gridDimX;
  unsigned int gridDimY;
  unsigned int gridDimZ;
  unsigned int blockDimX;
  unsigned int blockDimY;
  unsigned int blockDimZ;
  unsigned int sharedMemBytes;
  CUstream hStream;
  void **kernelParams;
  void **extra;
};

struct cuLaunchKernel_ptsz_params {
  CUfunction f;
  unsigned int gridDimX;
  unsigned int gridDimY;
  unsigned int gridDimZ;
  unsigned int blockDimX;
  unsigned int blockDimY;
  unsigned int blockDimZ;
  unsigned int sharedMemBytes;
  CUstream hStream;
  void **kernelParams;
  void **extra;
};

struct cuLibraryGetGlobal_params {
  CUdeviceptr *dptr;
  size_t *bytes;
  CUlibrary library;
  const char *name;
};

struct cuLibraryGetKernel_params {
  CUkernel *pKernel;
  CUlibrary library;
  const char *name;
};

struct cuLibraryGetManaged_params {
  CUdeviceptr *dptr;
  size_t *bytes;
  CUlibrary library;
  const char *name;
};

struct cuLibraryGetModule_params {
  CUmodule *pMod;
  CUlibrary library;
};

struct cuLibraryLoadData_params {
  CUlibrary *library;
  const void *code;
  CUjit_option *jitOptions;
  void **jitOptionsValues;
  unsigned int numJitOptions;
  CUlibraryOption *libraryOptions;
  void **libraryOptionValues;
  unsigned int numLibraryOptions;
};

struct cuLibraryUnload_params {
  CUlibrary library;
};

struct cuLinkAddData_params {
  CUlinkState state;
  CUjitInputType type;
  void *data;
  size_t size;
  const char *name;
  unsigned int numOptions;
  CUjit_option *options;
  void **optionValues;
};

struct cuLinkAddData_v2_params {
  CUlinkState state;
  CUjitInputType type;
  void *data;
  size_t size;
  const char *name;
  unsigned int numOptions;
  CUjit_option *options;
  void **optionValues;
};

struct cuLinkAddFile_params {
  CUlinkState state;
  CUjitInputType type;
  const char *path;
  unsigned int numOptions;
  CUjit_option *options;
  void **optionValues;
};

struct cuLinkAddFile_v2_params {
  CUlinkState state;
  CUjitInputType type;
  const char *path;
  unsigned int numOptions;
  CUjit_option *options;
  void **optionValues;
};

struct cuLinkComplete_params {
  CUlinkState state;
  void **cubinOut;
  size_t *sizeOut;
};

struct cuLinkCreate_params {
  unsigned int numOptions;
  CUjit_option *options;
  void **optionValues;
  CUlinkState *stateOut;
};

struct cuLinkCreate_v2_params {
  unsigned int numOptions;
  CUjit_option *options;
  void **optionValues;
  CUlinkState *stateOut;
};

struct cuLinkDestroy_params {
  CUlinkState state;
};

struct cuLogsCurrent_params {
  CUlogIterator *iterator_out;
  unsigned int flags;
};

struct cuLogsDumpToMemory_params {
  CUlogIterator *iterator;
  char *buffer;
  size_t *size;
  unsigned int flags;
};

struct cuLogsRegisterCallback_params {
  CUlogsCallback callbackFunc;
  void *userData;
  CUlogsCallbackHandle *callback_out;
};

struct cuLogsUnregisterCallback_params {
  CUlogsCallbackHandle callback;
};

struct cuMemAddressFree_params {
  CUdeviceptr ptr;
  size_t size;
};

struct cuMemAddressReserve_params {
  CUdeviceptr *ptr;
  size_t size;
  size_t alignment;
  CUdeviceptr addr;
  unsigned long long flags;
};

struct cuMemAdvise_params {
  CUdeviceptr devPtr;
  size_t count;
  CUmem_advise advice;
  CUdevice device;
};

struct cuMemAdvise_v2_params {
  CUdeviceptr devPtr;
  size_t count;
  CUmem_advise advice;
  CUmemLocation location;
};

struct cuMemAllocAsync_params {
  CUdeviceptr *dptr;
  size_t bytesize;
  CUstream hStream;
};

struct cuMemAllocFromPoolAsync_params {
  CUdeviceptr *dptr;
  size_t bytesize;
  CUmemoryPool pool;
  CUstream hStream;
};

struct cuMemAllocHost_params {
  void **pp;
  unsigned int bytesize;
};

struct cuMemAllocHost_v2_params {
  void **pp;
  size_t bytesize;
};

struct cuMemAllocManaged_params {
  CUdeviceptr *dptr;
  size_t bytesize;
  unsigned int flags;
};

struct cuMemAllocPitch_v2_params {
  CUdeviceptr *dptr;
  size_t *pPitch;
  size_t WidthInBytes;
  size_t Height;
  unsigned int ElementSizeBytes;
};

struct cuMemAlloc_v2_params {
  CUdeviceptr *dptr;
  size_t bytesize;
};

struct cuMemCreate_params {
  CUmemGenericAllocationHandle *handle;
  size_t size;
  const CUmemAllocationProp *prop;
  unsigned long long flags;
};

struct cuMemExportToShareableHandle_params {
  void *shareableHandle;
  CUmemGenericAllocationHandle handle;
  CUmemAllocationHandleType handleType;
  unsigned long long flags;
};

struct cuMemFreeAsync_params {
  CUdeviceptr dptr;
  CUstream hStream;
};

struct cuMemFreeHost_params {
  void *p;
};

struct cuMemFree_v2_params {
  CUdeviceptr dptr;
};

struct cuMemGetAccess_params {
  unsigned long long *flags;
  const CUmemLocation *location;
  CUdeviceptr ptr;
};

struct cuMemGetAddressRange_v2_params {
  CUdeviceptr *pbase;
  size_t *psize;
  CUdeviceptr dptr;
};

struct cuMemGetAllocationGranularity_params {
  size_t *granularity;
  const CUmemAllocationProp *prop;
  CUmemAllocationGranularity_flags option;
};

struct cuMemGetAllocationPropertiesFromHandle_params {
  CUmemAllocationProp *prop;
  CUmemGenericAllocationHandle handle;
};

struct cuMemGetDefaultMemPool_params {
  CUmemoryPool *pool_out;
  CUmemLocation *location;
  CUmemAllocationType type;
};

struct cuMemGetInfo_params {
  unsigned int *free;
  unsigned int *total;
};

struct cuMemGetInfo_v2_params {
  size_t *free;
  size_t *total;
};

struct cuMemGetMemPool_params {
  CUmemoryPool *pool;
  CUmemLocation *location;
  CUmemAllocationType type;
};

struct cuMemHostAlloc_params {
  void **pp;
  size_t bytesize;
  unsigned int Flags;
};

struct cuMemHostGetDevicePointer_v2_params {
  CUdeviceptr *pdptr;
  void *p;
  unsigned int Flags;
};

struct cuMemHostGetFlags_params {
  unsigned int *pFlags;
  void *p;
};

struct cuMemHostRegister_params {
  void *p;
  size_t bytesize;
  unsigned int Flags;
};

struct cuMemHostRegister_v2_params {
  void *p;
  size_t bytesize;
  unsigned int Flags;
};

struct cuMemHostUnregister_params {
  void *p;
};

struct cuMemImportFromShareableHandle_params {
  CUmemGenericAllocationHandle *handle;
  void *osHandle;
  CUmemAllocationHandleType shHandleType;
};

struct cuMemMap_params {
  CUdeviceptr ptr;
  size_t size;
  size_t offset;
  CUmemGenericAllocationHandle handle;
  unsigned long long flags;
};

struct cuMemPoolCreate_params {
  CUmemoryPool *pool;
  const CUmemPoolProps *poolProps;
};

struct cuMemPoolDestroy_params {
  CUmemoryPool pool;
};

struct cuMemPoolExportPointer_params {
  CUmemPoolPtrExportData *shareData_out;
  CUdeviceptr ptr;
};

struct cuMemPoolExportToShareableHandle_params {
  void *handle_out;
  CUmemoryPool pool;
  CUmemAllocationHandleType handleType;
  unsigned long long flags;
};

struct cuMemPoolGetAccess_params {
  CUmemAccess_flags *flags;
  CUmemoryPool memPool;
  CUmemLocation *location;
};

struct cuMemPoolGetAttribute_params {
  CUmemoryPool pool;
  CUmemPool_attribute attr;
  void *value;
};

struct cuMemPoolImportFromShareableHandle_params {
  CUmemoryPool *pool_out;
  void *handle;
  CUmemAllocationHandleType handleType;
  unsigned long long flags;
};

struct cuMemPoolImportPointer_params {
  CUdeviceptr *ptr_out;
  CUmemoryPool pool;
  CUmemPoolPtrExportData *shareData;
};

struct cuMemPoolSetAccess_params {
  CUmemoryPool pool;
  const CUmemAccessDesc *map;
  size_t count;
};

struct cuMemPoolSetAttribute_params {
  CUmemoryPool pool;
  CUmemPool_attribute attr;
  void *value;
};

struct cuMemPoolTrimTo_params {
  CUmemoryPool pool;
  size_t minBytesToKeep;
};

struct cuMemPrefetchAsync_params {
  CUdeviceptr devPtr;
  size_t count;
  CUdevice dstDevice;
  CUstream hStream;
};

struct cuMemPrefetchAsync_v2_params {
  CUdeviceptr devPtr;
  size_t count;
  CUmemLocation location;
  unsigned int flags;
  CUstream hStream;
};

struct cuMemRelease_params {
  CUmemGenericAllocationHandle handle;
};

struct cuMemRetainAllocationHandle_params {
  CUmemGenericAllocationHandle *handle;
  void *addr;
};

struct cuMemSetAccess_params {
  CUdeviceptr ptr;
  size_t size;
  const CUmemAccessDesc *desc;
  size_t count;
};

struct cuMemSetMemPool_params {
  CUmemLocation *location;
  CUmemAllocationType type;
  CUmemoryPool pool;
};

struct cuMemUnmap_params {
  CUdeviceptr ptr;
  size_t size;
};

#if defined(__CUDA_API_VERSION_INTERNAL)
struct cuMemcpy2DAsync_params {
  const CUDA_MEMCPY2D_v1 *pCopy;
  CUstream hStream;
};
#endif

struct cuMemcpy2DAsync_v2_params {
  const CUDA_MEMCPY2D *pCopy;
  CUstream hStream;
};

#if defined(__CUDA_API_VERSION_INTERNAL)
struct cuMemcpy2DUnaligned_params {
  const CUDA_MEMCPY2D_v1 *pCopy;
};
#endif

struct cuMemcpy2DUnaligned_v2_params {
  const CUDA_MEMCPY2D *pCopy;
};

#if defined(__CUDA_API_VERSION_INTERNAL)
struct cuMemcpy2D_params {
  const CUDA_MEMCPY2D_v1 *pCopy;
};
#endif

struct cuMemcpy2D_v2_params {
  const CUDA_MEMCPY2D *pCopy;
};

#if defined(__CUDA_API_VERSION_INTERNAL)
struct cuMemcpy3DAsync_params {
  const CUDA_MEMCPY3D_v1 *pCopy;
  CUstream hStream;
};
#endif

struct cuMemcpy3DAsync_v2_params {
  const CUDA_MEMCPY3D *pCopy;
  CUstream hStream;
};

#if defined(__CUDA_API_VERSION_INTERNAL)
struct cuMemcpy3D_params {
  const CUDA_MEMCPY3D_v1 *pCopy;
};
#endif

struct cuMemcpy3D_v2_params {
  const CUDA_MEMCPY3D *pCopy;
};

struct cuMemcpyAsync_params {
  CUdeviceptr dst;
  CUdeviceptr src;
  size_t ByteCount;
  CUstream hStream;
};

struct cuMemcpyAsync_ptsz_params {
  CUdeviceptr dst;
  CUdeviceptr src;
  size_t ByteCount;
  CUstream hStream;
};

struct cuMemcpyAtoHAsync_v2_params {
  void *dstHost;
  CUarray srcArray;
  size_t srcOffset;
  size_t ByteCount;
  CUstream hStream;
};

struct cuMemcpyAtoH_v2_params {
  void *dstHost;
  CUarray srcArray;
  size_t srcOffset;
  size_t ByteCount;
};

struct cuMemcpyDtoDAsync_v2_params {
  CUdeviceptr dstDevice;
  CUdeviceptr srcDevice;
  size_t ByteCount;
  CUstream hStream;
};

struct cuMemcpyDtoDAsync_v2_ptsz_params {
  CUdeviceptr dstDevice;
  CUdeviceptr srcDevice;
  size_t ByteCount;
  CUstream hStream;
};

struct cuMemcpyDtoD_v2_params {
  CUdeviceptr dstDevice;
  CUdeviceptr srcDevice;
  size_t ByteCount;
};

struct cuMemcpyDtoD_v2_ptds_params {
  CUdeviceptr dstDevice;
  CUdeviceptr srcDevice;
  size_t ByteCount;
};

struct cuMemcpyDtoHAsync_v2_params {
  void *dstHost;
  CUdeviceptr srcDevice;
  size_t ByteCount;
  CUstream hStream;
};

struct cuMemcpyDtoHAsync_v2_ptsz_params {
  void *dstHost;
  CUdeviceptr srcDevice;
  size_t ByteCount;
  CUstream hStream;
};

struct cuMemcpyDtoH_v2_params {
  void *dstHost;
  CUdeviceptr srcDevice;
  size_t ByteCount;
};

struct cuMemcpyDtoH_v2_ptds_params {
  void *dstHost;
  CUdeviceptr srcDevice;
  size_t ByteCount;
};

struct cuMemcpyHtoAAsync_v2_params {
  CUarray dstArray;
  size_t dstOffset;
  const void *srcHost;
  size_t ByteCount;
  CUstream hStream;
};

struct cuMemcpyHtoA_v2_params {
  CUarray dstArray;
  size_t dstOffset;
  const void *srcHost;
  size_t ByteCount;
};

struct cuMemcpyHtoDAsync_v2_params {
  CUdeviceptr dstDevice;
  const void *srcHost;
  size_t ByteCount;
  CUstream hStream;
};

struct cuMemcpyHtoDAsync_v2_ptsz_params {
  CUdeviceptr dstDevice;
  const void *srcHost;
  size_t ByteCount;
  CUstream hStream;
};

struct cuMemcpyHtoD_v2_params {
  CUdeviceptr dstDevice;
  const void *srcHost;
  size_t ByteCount;
};

struct cuMemcpyHtoD_v2_ptds_params {
  CUdeviceptr dstDevice;
  const void *srcHost;
  size_t ByteCount;
};

struct cuMemcpyPeerAsync_params {
  CUdeviceptr dstDevice;
  CUcontext dstContext;
  CUdeviceptr srcDevice;
  CUcontext srcContext;
  size_t ByteCount;
  CUstream hStream;
};

struct cuMemcpyPeer_params {
  CUdeviceptr dstDevice;
  CUcontext dstContext;
  CUdeviceptr srcDevice;
  CUcontext srcContext;
  size_t ByteCount;
};

struct cuMemcpy_params {
  CUdeviceptr dst;
  CUdeviceptr src;
  size_t ByteCount;
};

struct cuMemcpy_ptds_params {
  CUdeviceptr dst;
  CUdeviceptr src;
  size_t ByteCount;
};

struct cuMemsetD16Async_params {
  CUdeviceptr dstDevice;
  unsigned short us;
  size_t N;
  CUstream hStream;
};

struct cuMemsetD16Async_ptsz_params {
  CUdeviceptr dstDevice;
  unsigned short us;
  size_t N;
  CUstream hStream;
};

struct cuMemsetD16_v2_params {
  CUdeviceptr dstDevice;
  unsigned short us;
  size_t N;
};

struct cuMemsetD16_v2_ptds_params {
  CUdeviceptr dstDevice;
  unsigned short us;
  size_t N;
};

struct cuMemsetD2D16Async_params {
  CUdeviceptr dstDevice;
  size_t dstPitch;
  unsigned short us;
  size_t Width;
  size_t Height;
  CUstream hStream;
};

struct cuMemsetD2D16_v2_params {
  CUdeviceptr dstDevice;
  size_t dstPitch;
  unsigned short us;
  size_t Width;
  size_t Height;
};

struct cuMemsetD2D32Async_params {
  CUdeviceptr dstDevice;
  size_t dstPitch;
  unsigned int ui;
  size_t Width;
  size_t Height;
  CUstream hStream;
};

struct cuMemsetD2D32_v2_params {
  CUdeviceptr dstDevice;
  size_t dstPitch;
  unsigned int ui;
  size_t Width;
  size_t Height;
};

struct cuMemsetD2D8Async_params {
  CUdeviceptr dstDevice;
  size_t dstPitch;
  unsigned char uc;
  size_t Width;
  size_t Height;
  CUstream hStream;
};

struct cuMemsetD2D8_v2_params {
  CUdeviceptr dstDevice;
  size_t dstPitch;
  unsigned char uc;
  size_t Width;
  size_t Height;
};

struct cuMemsetD32Async_params {
  CUdeviceptr dstDevice;
  unsigned int ui;
  size_t N;
  CUstream hStream;
};

struct cuMemsetD32Async_ptsz_params {
  CUdeviceptr dstDevice;
  unsigned int ui;
  size_t N;
  CUstream hStream;
};

struct cuMemsetD32_v2_params {
  CUdeviceptr dstDevice;
  unsigned int ui;
  size_t N;
};

struct cuMemsetD32_v2_ptds_params {
  CUdeviceptr dstDevice;
  unsigned int ui;
  size_t N;
};

struct cuMemsetD8Async_params {
  CUdeviceptr dstDevice;
  unsigned char uc;
  size_t N;
  CUstream hStream;
};

struct cuMemsetD8Async_ptsz_params {
  CUdeviceptr dstDevice;
  unsigned char uc;
  size_t N;
  CUstream hStream;
};

struct cuMemsetD8_v2_params {
  CUdeviceptr dstDevice;
  unsigned char uc;
  size_t N;
};

struct cuMemsetD8_v2_ptds_params {
  CUdeviceptr dstDevice;
  unsigned char uc;
  size_t N;
};

struct cuMipmappedArrayCreate_params {
  CUmipmappedArray *pHandle;
  const CUDA_ARRAY3D_DESCRIPTOR *pMipmappedArrayDesc;
  unsigned int numMipmapLevels;
};

struct cuMipmappedArrayDestroy_params {
  CUmipmappedArray hMipmappedArray;
};

struct cuMipmappedArrayGetLevel_params {
  CUarray *pLevelArray;
  CUmipmappedArray hMipmappedArray;
  unsigned int level;
};

struct cuModuleGetFunction_params {
  CUfunction *hfunc;
  CUmodule hmod;
  const char *name;
};

#if defined(__CUDA_API_VERSION_INTERNAL)
struct cuModuleGetGlobal_params {
  CUdeviceptr_v1 *dptr;
  unsigned int *bytes;
  CUmodule hmod;
  const char *name;
};
#endif

struct cuModuleGetGlobal_v2_params {
  CUdeviceptr *dptr;
  size_t *bytes;
  CUmodule hmod;
  const char *name;
};

struct cuModuleGetLoadingMode_params {
  CUmoduleLoadingMode *mode;
};

struct cuModuleGetSurfRef_params {
  CUsurfref *pSurfRef;
  CUmodule hmod;
  const char *name;
};

struct cuModuleGetTexRef_params {
  CUtexref *pTexRef;
  CUmodule hmod;
  const char *name;
};

struct cuModuleLoadDataEx_params {
  CUmodule *module;
  const void *image;
  unsigned int numOptions;
  CUjit_option *options;
  void **optionValues;
};

struct cuModuleLoadData_params {
  CUmodule *module;
  const void *image;
};

struct cuModuleLoadFatBinary_params {
  CUmodule *module;
  const void *fatCubin;
};

struct cuModuleLoad_params {
  CUmodule *module;
  const char *fname;
};

struct cuModuleUnload_params {
  CUmodule hmod;
};

struct cuOccupancyAvailableDynamicSMemPerBlock_params {
  size_t *dynamicSmemSize;
  CUfunction func;
  int numBlocks;
  int blockSize;
};

struct cuOccupancyMaxActiveBlocksPerMultiprocessorWithFlags_params {
  int *numBlocks;
  CUfunction func;
  int blockSize;
  size_t dynamicSMemSize;
  unsigned int flags;
};

struct cuOccupancyMaxActiveBlocksPerMultiprocessor_params {
  int *numBlocks;
  CUfunction func;
  int blockSize;
  size_t dynamicSMemSize;
};

struct cuOccupancyMaxActiveClusters_params {
  int *numClusters;
  CUfunction func;
  const CUlaunchConfig *config;
};

struct cuOccupancyMaxPotentialBlockSizeWithFlags_params {
  int *minGridSize;
  int *blockSize;
  CUfunction func;
  CUoccupancyB2DSize blockSizeToDynamicSMemSize;
  size_t dynamicSMemSize;
  int blockSizeLimit;
  unsigned int flags;
};

struct cuOccupancyMaxPotentialBlockSize_params {
  int *minGridSize;
  int *blockSize;
  CUfunction func;
  CUoccupancyB2DSize blockSizeToDynamicSMemSize;
  size_t dynamicSMemSize;
  int blockSizeLimit;
};

struct cuOccupancyMaxPotentialClusterSize_params {
  int *clusterSize;
  CUfunction func;
  const CUlaunchConfig *config;
};

struct cuPointerGetAttribute_params {
  void *data;
  CUpointer_attribute attribute;
  CUdeviceptr ptr;
};

struct cuPointerGetAttributes_params {
  unsigned int numAttributes;
  CUpointer_attribute *attributes;
  void **data;
  CUdeviceptr ptr;
};

struct cuPointerSetAttribute_params {
  const void *value;
  CUpointer_attribute attribute;
  CUdeviceptr ptr;
};

struct cuSignalExternalSemaphoresAsync_params {
  const CUexternalSemaphore *extSemArray;
  const CUDA_EXTERNAL_SEMAPHORE_SIGNAL_PARAMS *paramsArray;
  unsigned int numExtSems;
  CUstream stream;
};

struct cuStreamAddCallback_params {
  CUstream hStream;
  CUstreamCallback callback;
  void *userData;
  unsigned int flags;
};

struct cuStreamAttachMemAsync_params {
  CUstream hStream;
  CUdeviceptr dptr;
  size_t length;
  unsigned int flags;
};

struct cuStreamBeginCaptureToGraph_params {
  CUstream hStream;
  CUgraph hGraph;
  const CUgraphNode *dependencies;
  const CUgraphEdgeData *dependencyData;
  size_t numDependencies;
  CUstreamCaptureMode mode;
};

struct cuStreamBeginCapture_params {
  CUstream hStream;
};

struct cuStreamBeginCapture_v2_params {
  CUstream hStream;
  CUstreamCaptureMode mode;
};

struct cuStreamBeginCapture_v2_ptsz_params {
  CUstream hStream;
  CUstreamCaptureMode mode;
};

struct cuStreamCopyAttributes_params {
  CUstream dstStream;
  CUstream srcStream;
};

struct cuStreamCreateWithPriority_params {
  CUstream *phStream;
  unsigned int flags;
  int priority;
};

struct cuStreamCreate_params {
  CUstream *phStream;
  unsigned int Flags;
};

struct cuStreamDestroy_params {
  CUstream hStream;
};

struct cuStreamDestroy_v2_params {
  CUstream hStream;
};

struct cuStreamEndCapture_params {
  CUstream hStream;
  CUgraph *phGraph;
};

struct cuStreamGetAttribute_params {
  CUstream hStream;
  CUstreamAttrID attr;
  CUstreamAttrValue *value;
};

struct cuStreamGetCaptureInfo_params {
  CUstream hStream;
  CUstreamCaptureStatus *captureStatus_out;
  cuuint64_t *id_out;
};

struct cuStreamGetCaptureInfo_v2_params {
  CUstream hStream;
  CUstreamCaptureStatus *captureStatus_out;
  cuuint64_t *id_out;
  CUgraph *graph_out;
  const CUgraphNode **dependencies_out;
  size_t *numDependencies_out;
};

struct cuStreamGetCaptureInfo_v2_ptsz_params {
  CUstream hStream;
  CUstreamCaptureStatus *captureStatus_out;
  cuuint64_t *id_out;
  CUgraph *graph_out;
  const CUgraphNode **dependencies_out;
  size_t *numDependencies_out;
};

struct cuStreamGetCaptureInfo_v3_params {
  CUstream hStream;
  CUstreamCaptureStatus *captureStatus_out;
  cuuint64_t *id_out;
  CUgraph *graph_out;
  const CUgraphNode **dependencies_out;
  const CUgraphEdgeData **edgeData_out;
  size_t *numDependencies_out;
};

struct cuStreamGetCaptureInfo_v3_ptsz_params {
  CUstream hStream;
  CUstreamCaptureStatus *captureStatus_out;
  cuuint64_t *id_out;
  CUgraph *graph_out;
  const CUgraphNode **dependencies_out;
  const CUgraphEdgeData **edgeData_out;
  size_t *numDependencies_out;
};

struct cuStreamGetCtx_params {
  CUstream hStream;
  CUcontext *pctx;
};

struct cuStreamGetCtx_v2_params {
  CUstream hStream;
  CUcontext *pCtx;
  CUgreenCtx *pGreenCtx;
};

struct cuStreamGetFlags_params {
  CUstream hStream;
  unsigned int *flags;
};

struct cuStreamGetGreenCtx_params {
  CUstream hStream;
  CUgreenCtx *phCtx;
};

struct cuStreamGetId_params {
  CUstream hStream;
  unsigned long long *streamId;
};

struct cuStreamGetPriority_params {
  CUstream hStream;
  int *priority;
};

struct cuStreamIsCapturing_params {
  CUstream hStream;
  CUstreamCaptureStatus *captureStatus;
};

struct cuStreamQuery_params {
  CUstream hStream;
};

struct cuStreamSetAttribute_params {
  CUstream hStream;
  CUstreamAttrID attr;
  const CUstreamAttrValue *param;
};

struct cuStreamSynchronize_params {
  CUstream hStream;
};

struct cuStreamUpdateCaptureDependencies_v2_params {
  CUstream hStream;
  CUgraphNode *dependencies;
  const CUgraphEdgeData *dependencyData;
  size_t numDependencies;
  unsigned int flags;
};

struct cuStreamWaitEvent_params {
  CUstream hStream;
  CUevent hEvent;
  unsigned int Flags;
};

struct cuSurfObjectCreate_params {
  CUsurfObject *pSurfObject;
  const CUDA_RESOURCE_DESC *pResDesc;
};

struct cuSurfObjectDestroy_params {
  CUsurfObject surfObject;
};

struct cuSurfObjectGetResourceDesc_params {
  CUDA_RESOURCE_DESC *pResDesc;
  CUsurfObject surfObject;
};

struct cuTensorMapEncodeIm2colWide_params {
  CUtensorMap *tensorMap;
  CUtensorMapDataType tensorDataType;
  cuuint32_t tensorRank;
  void *globalAddress;
  const cuuint64_t *globalDim;
  const cuuint64_t *globalStrides;
  int pixelBoxLowerCornerWidth;
  int pixelBoxUpperCornerWidth;
  cuuint32_t channelsPerPixel;
  cuuint32_t pixelsPerColumn;
  const cuuint32_t *elementStrides;
  CUtensorMapInterleave interleave;
  CUtensorMapIm2ColWideMode mode;
  CUtensorMapSwizzle swizzle;
  CUtensorMapL2promotion l2Promotion;
  CUtensorMapFloatOOBfill oobFill;
};

struct cuTensorMapEncodeIm2col_params {
  CUtensorMap *tensorMap;
  CUtensorMapDataType tensorDataType;
  cuuint32_t tensorRank;
  void *globalAddress;
  const cuuint64_t *globalDim;
  const cuuint64_t *globalStrides;
  const int *pixelBoxLowerCorner;
  const int *pixelBoxUpperCorner;
  cuuint32_t channelsPerPixel;
  cuuint32_t pixelsPerColumn;
  const cuuint32_t *elementStrides;
  CUtensorMapInterleave interleave;
  CUtensorMapSwizzle swizzle;
  CUtensorMapL2promotion l2Promotion;
  CUtensorMapFloatOOBfill oobFill;
};

struct cuTensorMapEncodeTiled_params {
  CUtensorMap *tensorMap;
  CUtensorMapDataType tensorDataType;
  cuuint32_t tensorRank;
  void *globalAddress;
  const cuuint64_t *globalDim;
  const cuuint64_t *globalStrides;
  const cuuint32_t *boxDim;
  const cuuint32_t *elementStrides;
  CUtensorMapInterleave interleave;
  CUtensorMapSwizzle swizzle;
  CUtensorMapL2promotion l2Promotion;
  CUtensorMapFloatOOBfill oobFill;
};

struct cuTensorMapReplaceAddress_params {
  CUtensorMap *tensorMap;
  void *globalAddress;
};

struct cuTexObjectCreate_params {
  CUtexObject *pTexObject;
  const CUDA_RESOURCE_DESC *pResDesc;
  const CUDA_TEXTURE_DESC *pTexDesc;
  const CUDA_RESOURCE_VIEW_DESC *pResViewDesc;
};

struct cuTexObjectDestroy_params {
  CUtexObject texObject;
};

struct cuTexObjectGetResourceDesc_params {
  CUDA_RESOURCE_DESC *pResDesc;
  CUtexObject texObject;
};

struct cuTexObjectGetResourceViewDesc_params {
  CUDA_RESOURCE_VIEW_DESC *pResViewDesc;
  CUtexObject texObject;
};

struct cuTexObjectGetTextureDesc_params {
  CUDA_TEXTURE_DESC *pTexDesc;
  CUtexObject texObject;
};

struct cuThreadExchangeStreamCaptureMode_params {
  CUstreamCaptureMode *mode;
};

struct cuUserObjectCreate_params {
  CUuserObject *object_out;
  void *ptr;
  CUhostFn destroy;
  unsigned int initialRefcount;
  unsigned int flags;
};

struct cuUserObjectRelease_params {
  CUuserObject object;
  unsigned int count;
};

struct cuWaitExternalSemaphoresAsync_params {
  const CUexternalSemaphore *extSemArray;
  const CUDA_EXTERNAL_SEMAPHORE_WAIT_PARAMS *paramsArray;
  unsigned int numExtSems;
  CUstream stream;
};

extern "C" void gemstone_cupti_driver_phase(uint32_t callback, uint32_t phase, const void *params, void *returnValue)
    __attribute__((weak));

class ToolsDriverCall {
public:
  explicit ToolsDriverCall(DriverCallback callback, const void *params = nullptr)
      : callback(static_cast<uint32_t>(callback)), params(params) {
    if (gemstone_cupti_driver_phase) gemstone_cupti_driver_phase(this->callback, 0, params, &result);
  }
  ToolsDriverCall(const ToolsDriverCall &) = delete;
  ToolsDriverCall &operator=(const ToolsDriverCall &) = delete;
  ~ToolsDriverCall() {
    if (gemstone_cupti_driver_phase) gemstone_cupti_driver_phase(callback, 1, params, &result);
  }
  void returned(CUresult status) { result = status; }

private:
  uint32_t callback;
  const void *params;
  CUresult result = CUDA_SUCCESS;
};

} // namespace gemstone::cuda::cupti
