#include <array>
#include <cstdint>
#include <cstring>
#include <span>

#include <catch2/catch_test_macros.hpp>
#include <cuda.h>

#include <gemstone/cudart_handshake.hpp>
#include <gemstone/platform.hpp>

namespace {

// Resolved by libomptarget's CUDA plugin (LLVM 22.1.8, dynamic_cuda/cuda.cpp). The plugin treats every entry as
// mandatory, so one missing symbol makes cuInit fail and the device count zero.
constexpr std::array PluginSymbols{
    "cuInit",
    "cuCtxGetDevice",
    "cuDeviceGet",
    "cuDeviceGetAttribute",
    "cuDeviceGetCount",
    "cuFuncGetAttribute",
    "cuFuncSetAttribute",
    "cuDeviceGetName",
    "cuDeviceGetUuid",
    "cuDeviceTotalMem_v2",
    "cuDriverGetVersion",
    "cuGetErrorString",
    "cuLaunchKernel",
    "cuLaunchHostFunc",
    "cuMemAlloc_v2",
    "cuMemAllocHost",
    "cuMemAllocManaged",
    "cuMemAllocAsync",
    "cuMemcpyDtoDAsync_v2",
    "cuMemcpyDtoH_v2",
    "cuMemcpyDtoHAsync_v2",
    "cuMemcpyHtoD_v2",
    "cuMemcpyHtoDAsync_v2",
    "cuMemsetD8Async",
    "cuMemsetD16Async",
    "cuMemsetD32Async",
    "cuMemsetD2D8Async",
    "cuMemsetD2D16Async",
    "cuMemsetD2D32Async",
    "cuMemFree_v2",
    "cuMemFreeHost",
    "cuMemFreeAsync",
    "cuModuleGetFunction",
    "cuModuleGetGlobal_v2",
    "cuModuleUnload",
    "cuStreamCreate",
    "cuStreamDestroy_v2",
    "cuStreamSynchronize",
    "cuStreamQuery",
    "cuStreamAddCallback",
    "cuCtxSetCurrent",
    "cuDevicePrimaryCtxRelease_v2",
    "cuDevicePrimaryCtxGetState",
    "cuDevicePrimaryCtxSetFlags_v2",
    "cuDevicePrimaryCtxRetain",
    "cuModuleLoadDataEx",
    "cuOccupancyMaxPotentialBlockSize",
    "cuFuncGetParamInfo",
    "cuDeviceCanAccessPeer",
    "cuCtxEnablePeerAccess",
    "cuMemcpyPeerAsync",
    "cuCtxGetLimit",
    "cuCtxSetLimit",
    "cuEventCreate",
    "cuEventRecord",
    "cuEventQuery",
    "cuStreamWaitEvent",
    "cuEventSynchronize",
    "cuEventDestroy",
    "cuMemUnmap",
    "cuMemRelease",
    "cuMemAddressFree",
    "cuMemGetInfo",
    "cuMemAddressReserve",
    "cuMemMap",
    "cuMemCreate",
    "cuMemSetAccess",
    "cuMemGetAllocationGranularity",
};

struct Requested {
  const char *symbol;
  int version;
};

constexpr std::array InteropRequests{
    Requested{.symbol = "cuGLCtxCreate", .version = 3020},
    Requested{.symbol = "cuGLInit", .version = 2000},
    Requested{.symbol = "cuGLGetDevices", .version = 4010},
    Requested{.symbol = "cuGLRegisterBufferObject", .version = 2000},
    Requested{.symbol = "cuGLMapBufferObject", .version = 3020},
    Requested{.symbol = "cuGLMapBufferObject", .version = 7000},
    Requested{.symbol = "cuGLMapBufferObjectAsync", .version = 3020},
    Requested{.symbol = "cuGLMapBufferObjectAsync", .version = 7000},
    Requested{.symbol = "cuGLUnmapBufferObject", .version = 2000},
    Requested{.symbol = "cuGLUnmapBufferObjectAsync", .version = 2030},
    Requested{.symbol = "cuGLUnregisterBufferObject", .version = 2000},
    Requested{.symbol = "cuGLSetBufferObjectMapFlags", .version = 2030},
    Requested{.symbol = "cuGraphicsGLRegisterImage", .version = 3000},
    Requested{.symbol = "cuGraphicsGLRegisterBuffer", .version = 3000},
    Requested{.symbol = "cuProfilerInitialize", .version = 4000},
};

constexpr std::array WindowsInteropRequests{
    Requested{.symbol = "cuWGLGetDevice", .version = 2020},
    Requested{.symbol = "cuD3D11GetDevice", .version = 3000},
    Requested{.symbol = "cuD3D11GetDevices", .version = 3020},
    Requested{.symbol = "cuD3D11CtxCreateOnDevice", .version = 3020},
    Requested{.symbol = "cuGraphicsD3D11RegisterResource", .version = 3000},
    Requested{.symbol = "cuD3D11GetDirect3DDevice", .version = 3020},
    Requested{.symbol = "cuD3D10GetDevice", .version = 2010},
    Requested{.symbol = "cuD3D10GetDevices", .version = 3020},
    Requested{.symbol = "cuD3D10CtxCreateOnDevice", .version = 3020},
    Requested{.symbol = "cuD3D10GetDirect3DDevice", .version = 3020},
    Requested{.symbol = "cuGraphicsD3D10RegisterResource", .version = 3000},
    Requested{.symbol = "cuD3D10RegisterResource", .version = 2010},
    Requested{.symbol = "cuD3D10UnregisterResource", .version = 2010},
    Requested{.symbol = "cuD3D10MapResources", .version = 2010},
    Requested{.symbol = "cuD3D10UnmapResources", .version = 2010},
    Requested{.symbol = "cuD3D10ResourceSetMapFlags", .version = 2010},
    Requested{.symbol = "cuD3D10ResourceGetSurfaceDimensions", .version = 3020},
    Requested{.symbol = "cuD3D10ResourceGetMappedArray", .version = 2010},
    Requested{.symbol = "cuD3D10ResourceGetMappedPointer", .version = 3020},
    Requested{.symbol = "cuD3D10ResourceGetMappedSize", .version = 3020},
    Requested{.symbol = "cuD3D10ResourceGetMappedPitch", .version = 3020},
    Requested{.symbol = "cuD3D9GetDevice", .version = 2000},
    Requested{.symbol = "cuD3D9GetDevices", .version = 3020},
    Requested{.symbol = "cuD3D9CtxCreateOnDevice", .version = 3020},
    Requested{.symbol = "cuD3D9GetDirect3DDevice", .version = 2000},
    Requested{.symbol = "cuGraphicsD3D9RegisterResource", .version = 3000},
    Requested{.symbol = "cuD3D9RegisterResource", .version = 2000},
    Requested{.symbol = "cuD3D9UnregisterResource", .version = 2000},
    Requested{.symbol = "cuD3D9MapResources", .version = 2000},
    Requested{.symbol = "cuD3D9UnmapResources", .version = 2000},
    Requested{.symbol = "cuD3D9ResourceSetMapFlags", .version = 2000},
    Requested{.symbol = "cuD3D9ResourceGetSurfaceDimensions", .version = 3020},
    Requested{.symbol = "cuD3D9ResourceGetMappedArray", .version = 2010},
    Requested{.symbol = "cuD3D9ResourceGetMappedPointer", .version = 3020},
    Requested{.symbol = "cuD3D9ResourceGetMappedSize", .version = 3020},
    Requested{.symbol = "cuD3D9ResourceGetMappedPitch", .version = 3020},
    Requested{.symbol = "cuD3D9Begin", .version = 2000},
    Requested{.symbol = "cuD3D9RegisterVertexBuffer", .version = 2000},
    Requested{.symbol = "cuD3D9UnregisterVertexBuffer", .version = 2000},
    Requested{.symbol = "cuD3D9MapVertexBuffer", .version = 3020},
    Requested{.symbol = "cuD3D9UnmapVertexBuffer", .version = 2000},
    Requested{.symbol = "cuD3D9End", .version = 2000},
};

#ifdef _WIN32
constexpr bool HasWindowsInterop = true;
#else
constexpr bool HasWindowsInterop = false;
#endif

void checkLookup(const Requested &request, bool present) {
  INFO(request.symbol << " " << request.version);
  void *function = nullptr;
  CUdriverProcAddressQueryResult status{};
  REQUIRE(cuGetProcAddress(request.symbol, &function, request.version, 0, &status) == CUDA_SUCCESS);
  if (!present) {
    CHECK(status == CU_GET_PROC_ADDRESS_SYMBOL_NOT_FOUND);
    CHECK(function == nullptr);
    return;
  }
  CHECK(status == CU_GET_PROC_ADDRESS_SUCCESS);
  CHECK(function != nullptr);
  if (function) CHECK(reinterpret_cast<CUresult (*)()>(function)() == CUDA_ERROR_NOT_SUPPORTED);
}

} // namespace

TEST_CASE("CUDA driver lookup gives a refusing function for each interop entry point", "[cuda]") {
  for (const auto &request : InteropRequests)
    checkLookup(request, true);
  for (const auto &request : WindowsInteropRequests)
    checkLookup(request, HasWindowsInterop);
}

TEST_CASE("CUDA driver identifies a device by LUID on Windows alone", "[cuda]") {
  static_cast<void>(cuInit(0));
  std::array<char, 8> luid{};
  unsigned int mask = 0;
#ifdef _WIN32
  REQUIRE(cuDeviceGetLuid(luid.data(), &mask, 0) == CUDA_SUCCESS);
  CHECK(luid != std::array<char, 8>{});
  CHECK(mask == 1);
  CHECK(cuDeviceGetLuid(nullptr, &mask, 0) == CUDA_ERROR_INVALID_VALUE);
#else
  CHECK(cuDeviceGetLuid(luid.data(), &mask, 0) == CUDA_ERROR_NOT_SUPPORTED);
#endif
}

TEST_CASE("CUDA driver answers the runtime's integrity check for the calling thread", "[cuda]") {
  constexpr std::array<unsigned char, 16> handshakeId{0xd4, 0x08, 0x20, 0x55, 0xbd, 0xe6, 0x70, 0x4b,
                                                      0x8d, 0x34, 0xba, 0x12, 0x3c, 0x66, 0xe1, 0xf2};
  constexpr std::array<unsigned char, 16> runtimeId{0x6b, 0xd5, 0xfb, 0x6c, 0x5b, 0xf4, 0xe7, 0x4a,
                                                    0x89, 0x87, 0xd9, 0x39, 0x12, 0xfd, 0x9d, 0xf9};
  constexpr uint32_t computedRevision = 12092;
  constexpr uint64_t seconds = 1798000000;
  static_cast<void>(cuInit(0));
  const void *handshake = nullptr;
  const void *runtime = nullptr;
  REQUIRE(cuGetExportTable(&handshake, reinterpret_cast<const CUuuid *>(handshakeId.data())) == CUDA_SUCCESS);
  REQUIRE(cuGetExportTable(&runtime, reinterpret_cast<const CUuuid *>(runtimeId.data())) == CUDA_SUCCESS);
  using Check = CUresult (*)(uint32_t, uint64_t, uint64_t *);
  const auto check = static_cast<const Check *>(handshake)[1];

  int version = 0;
  CUdevice device = 0;
  CUuuid uuid{};
  gemstone::cuda::CudartHandshakeDevice identity{};
  REQUIRE(cuDriverGetVersion(&version) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGet(&device, 0) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGetUuid(&uuid, device) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGetAttribute(&identity.pciDomain, CU_DEVICE_ATTRIBUTE_PCI_DOMAIN_ID, device) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGetAttribute(&identity.pciBus, CU_DEVICE_ATTRIBUTE_PCI_BUS_ID, device) == CUDA_SUCCESS);
  REQUIRE(cuDeviceGetAttribute(&identity.pciDevice, CU_DEVICE_ATTRIBUTE_PCI_DEVICE_ID, device) == CUDA_SUCCESS);
  std::memcpy(identity.uuid, uuid.bytes, sizeof(identity.uuid));

  std::array<uint64_t, 2> answered{};
  REQUIRE(check(computedRevision, seconds, answered.data()) == CUDA_SUCCESS);
  std::array<uint64_t, 2> expected{};
  gemstone::cuda::cudartHandshakeTransform({.driverVersion = static_cast<uint32_t>(version),
                                            .version = computedRevision,
                                            .currentProcess = gemstone::platform::processId(),
                                            .currentThread = gemstone::platform::currentThreadId(),
                                            .cudartTable = runtime,
                                            .handshakeTable = handshake,
                                            .handshakeFunction = reinterpret_cast<const void *>(check),
                                            .unixSeconds = seconds},
                                           std::span{&identity, 1}, reinterpret_cast<uint8_t *>(expected.data()));
  CHECK(answered == expected);
}

TEST_CASE("CUDA driver exports every symbol the libomptarget plugin resolves", "[cuda]") {
  auto *const library = gemstone::platform::openLibrary(GEMSTONE_CUDA_SHIM_LIBRARY);
  REQUIRE(library);
  for (const char *symbol : PluginSymbols) {
    INFO(symbol);
    CHECK(gemstone::platform::librarySymbol(library, symbol) != nullptr);
  }
  gemstone::platform::closeLibrary(library);
}
