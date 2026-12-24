#include <array>

#include <catch2/catch_test_macros.hpp>
#include <cuda.h>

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

TEST_CASE("CUDA driver exports every symbol the libomptarget plugin resolves", "[cuda]") {
  auto *const library = gemstone::platform::openLibrary(GEMSTONE_CUDA_SHIM_LIBRARY);
  REQUIRE(library);
  for (const char *symbol : PluginSymbols) {
    INFO(symbol);
    CHECK(gemstone::platform::librarySymbol(library, symbol) != nullptr);
  }
  gemstone::platform::closeLibrary(library);
}
