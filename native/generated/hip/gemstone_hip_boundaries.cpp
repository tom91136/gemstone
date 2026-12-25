/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#include <gemstone/boundary.hpp>

#include "gemstone_hip_boundaries.h"

extern "C" {
hipError_t gemstone_boundary___hipPopCallConfiguration(dim3 * p0, dim3 * p1, size_t * p2, hipStream_t * p3) noexcept {
  try { return __hipPopCallConfiguration(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary___hipPushCallConfiguration(dim3 p0, dim3 p1, size_t p2, hipStream_t p3) noexcept {
  try { return __hipPushCallConfiguration(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

void **gemstone_boundary___hipRegisterFatBinary(const void * p0) noexcept {
  try { return __hipRegisterFatBinary(p0); } catch (...) { return {}; }
}

void gemstone_boundary___hipRegisterFunction(void ** p0, const void * p1, char * p2, const char * p3, unsigned int p4, uint3 * p5, uint3 * p6, dim3 * p7, dim3 * p8, int * p9) noexcept {
  try { __hipRegisterFunction(p0, p1, p2, p3, p4, p5, p6, p7, p8, p9); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary___hipRegisterVar(void ** p0, void * p1, char * p2, char * p3, int p4, size_t p5, int p6, int p7) noexcept {
  try { __hipRegisterVar(p0, p1, p2, p3, p4, p5, p6, p7); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary___hipUnregisterFatBinary(void ** p0) noexcept {
  try { __hipUnregisterFatBinary(p0); } catch (...) { gemstone::boundary::unreportable(); }
}

hipError_t gemstone_boundary_hipArrayGetInfo(hipChannelFormatDesc * p0, hipExtent * p1, unsigned int * p2, hipArray_t p3) noexcept {
  try { return hipArrayGetInfo(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

struct hipChannelFormatDesc gemstone_boundary_hipCreateChannelDesc(int p0, int p1, int p2, int p3, enum hipChannelFormatKind p4) noexcept {
  try { return hipCreateChannelDesc(p0, p1, p2, p3, p4); } catch (...) { gemstone::boundary::unreportable(); }
}

hipError_t gemstone_boundary_hipCreateSurfaceObject(hipSurfaceObject_t * p0, const hipResourceDesc * p1) noexcept {
  try { return hipCreateSurfaceObject(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipCreateTextureObject(hipTextureObject_t * p0, const hipResourceDesc * p1, const hipTextureDesc * p2, const struct hipResourceViewDesc * p3) noexcept {
  try { return hipCreateTextureObject(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipCtxCreate(hipCtx_t * p0, unsigned int p1, hipDevice_t p2) noexcept {
  try { return hipCtxCreate(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipCtxDestroy(hipCtx_t p0) noexcept {
  try { return hipCtxDestroy(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipCtxGetCurrent(hipCtx_t * p0) noexcept {
  try { return hipCtxGetCurrent(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipCtxGetDevice(hipDevice_t * p0) noexcept {
  try { return hipCtxGetDevice(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipCtxPopCurrent(hipCtx_t * p0) noexcept {
  try { return hipCtxPopCurrent(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipCtxPushCurrent(hipCtx_t p0) noexcept {
  try { return hipCtxPushCurrent(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipCtxSetCurrent(hipCtx_t p0) noexcept {
  try { return hipCtxSetCurrent(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDestroyExternalMemory(hipExternalMemory_t p0) noexcept {
  try { return hipDestroyExternalMemory(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDestroyExternalSemaphore(hipExternalSemaphore_t p0) noexcept {
  try { return hipDestroyExternalSemaphore(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDestroySurfaceObject(hipSurfaceObject_t p0) noexcept {
  try { return hipDestroySurfaceObject(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDestroyTextureObject(hipTextureObject_t p0) noexcept {
  try { return hipDestroyTextureObject(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDeviceCanAccessPeer(int * p0, int p1, int p2) noexcept {
  try { return hipDeviceCanAccessPeer(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDeviceComputeCapability(int * p0, int * p1, hipDevice_t p2) noexcept {
  try { return hipDeviceComputeCapability(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDeviceDisablePeerAccess(int p0) noexcept {
  try { return hipDeviceDisablePeerAccess(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDeviceEnablePeerAccess(int p0, unsigned int p1) noexcept {
  try { return hipDeviceEnablePeerAccess(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDeviceGet(hipDevice_t * p0, int p1) noexcept {
  try { return hipDeviceGet(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDeviceGetAttribute(int * p0, hipDeviceAttribute_t p1, int p2) noexcept {
  try { return hipDeviceGetAttribute(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDeviceGetByPCIBusId(int * p0, const char * p1) noexcept {
  try { return hipDeviceGetByPCIBusId(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDeviceGetDefaultMemPool(hipMemPool_t * p0, int p1) noexcept {
  try { return hipDeviceGetDefaultMemPool(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDeviceGetGraphMemAttribute(int p0, hipGraphMemAttributeType p1, void * p2) noexcept {
  try { return hipDeviceGetGraphMemAttribute(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDeviceGetLimit(size_t * p0, enum hipLimit_t p1) noexcept {
  try { return hipDeviceGetLimit(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDeviceGetMemPool(hipMemPool_t * p0, int p1) noexcept {
  try { return hipDeviceGetMemPool(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDeviceGetName(char * p0, int p1, hipDevice_t p2) noexcept {
  try { return hipDeviceGetName(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDeviceGetP2PAttribute(int * p0, hipDeviceP2PAttr p1, int p2, int p3) noexcept {
  try { return hipDeviceGetP2PAttribute(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDeviceGetPCIBusId(char * p0, int p1, int p2) noexcept {
  try { return hipDeviceGetPCIBusId(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDeviceGetStreamPriorityRange(int * p0, int * p1) noexcept {
  try { return hipDeviceGetStreamPriorityRange(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDeviceGetUuid(hipUUID * p0, hipDevice_t p1) noexcept {
  try { return hipDeviceGetUuid(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDeviceGraphMemTrim(int p0) noexcept {
  try { return hipDeviceGraphMemTrim(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDevicePrimaryCtxGetState(hipDevice_t p0, unsigned int * p1, int * p2) noexcept {
  try { return hipDevicePrimaryCtxGetState(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDevicePrimaryCtxRelease(hipDevice_t p0) noexcept {
  try { return hipDevicePrimaryCtxRelease(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDevicePrimaryCtxReset(hipDevice_t p0) noexcept {
  try { return hipDevicePrimaryCtxReset(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDevicePrimaryCtxRetain(hipCtx_t * p0, hipDevice_t p1) noexcept {
  try { return hipDevicePrimaryCtxRetain(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDevicePrimaryCtxSetFlags(hipDevice_t p0, unsigned int p1) noexcept {
  try { return hipDevicePrimaryCtxSetFlags(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDeviceReset() noexcept {
  try { return hipDeviceReset(); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDeviceSetCacheConfig(hipFuncCache_t p0) noexcept {
  try { return hipDeviceSetCacheConfig(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDeviceSetGraphMemAttribute(int p0, hipGraphMemAttributeType p1, void * p2) noexcept {
  try { return hipDeviceSetGraphMemAttribute(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDeviceSetLimit(enum hipLimit_t p0, size_t p1) noexcept {
  try { return hipDeviceSetLimit(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDeviceSetMemPool(int p0, hipMemPool_t p1) noexcept {
  try { return hipDeviceSetMemPool(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDeviceSynchronize() noexcept {
  try { return hipDeviceSynchronize(); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDeviceTotalMem(size_t * p0, hipDevice_t p1) noexcept {
  try { return hipDeviceTotalMem(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDriverGetVersion(int * p0) noexcept {
  try { return hipDriverGetVersion(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDrvGetErrorString(hipError_t p0, const char ** p1) noexcept {
  try { return hipDrvGetErrorString(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipDrvLaunchKernelEx(const HIP_LAUNCH_CONFIG * p0, hipFunction_t p1, void ** p2, void ** p3) noexcept {
  try { return hipDrvLaunchKernelEx(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipEventCreate(hipEvent_t * p0) noexcept {
  try { return hipEventCreate(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipEventCreateWithFlags(hipEvent_t * p0, unsigned int p1) noexcept {
  try { return hipEventCreateWithFlags(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipEventDestroy(hipEvent_t p0) noexcept {
  try { return hipEventDestroy(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipEventElapsedTime(float * p0, hipEvent_t p1, hipEvent_t p2) noexcept {
  try { return hipEventElapsedTime(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipEventQuery(hipEvent_t p0) noexcept {
  try { return hipEventQuery(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipEventRecord(hipEvent_t p0, hipStream_t p1) noexcept {
  try { return hipEventRecord(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipEventRecordWithFlags(hipEvent_t p0, hipStream_t p1, unsigned int p2) noexcept {
  try { return hipEventRecordWithFlags(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipEventSynchronize(hipEvent_t p0) noexcept {
  try { return hipEventSynchronize(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipExtGetLastError() noexcept {
  try { return hipExtGetLastError(); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipExtLaunchKernel(const void * p0, dim3 p1, dim3 p2, void ** p3, size_t p4, hipStream_t p5, hipEvent_t p6, hipEvent_t p7, int p8) noexcept {
  try { return hipExtLaunchKernel(p0, p1, p2, p3, p4, p5, p6, p7, p8); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipExtMallocWithFlags(void ** p0, size_t p1, unsigned int p2) noexcept {
  try { return hipExtMallocWithFlags(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipExtModuleLaunchKernel(hipFunction_t p0, uint32_t p1, uint32_t p2, uint32_t p3, uint32_t p4, uint32_t p5, uint32_t p6, size_t p7, hipStream_t p8, void ** p9, void ** p10, hipEvent_t p11, hipEvent_t p12, uint32_t p13) noexcept {
  try { return hipExtModuleLaunchKernel(p0, p1, p2, p3, p4, p5, p6, p7, p8, p9, p10, p11, p12, p13); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipExtStreamCreateWithCUMask(hipStream_t * p0, uint32_t p1, const uint32_t * p2) noexcept {
  try { return hipExtStreamCreateWithCUMask(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipExtStreamGetCUMask(hipStream_t p0, uint32_t p1, uint32_t * p2) noexcept {
  try { return hipExtStreamGetCUMask(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipExternalMemoryGetMappedBuffer(void ** p0, hipExternalMemory_t p1, const hipExternalMemoryBufferDesc * p2) noexcept {
  try { return hipExternalMemoryGetMappedBuffer(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipExternalMemoryGetMappedMipmappedArray(hipMipmappedArray_t * p0, hipExternalMemory_t p1, const hipExternalMemoryMipmappedArrayDesc * p2) noexcept {
  try { return hipExternalMemoryGetMappedMipmappedArray(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipFree(void * p0) noexcept {
  try { return hipFree(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipFreeArray(hipArray_t p0) noexcept {
  try { return hipFreeArray(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipFreeAsync(void * p0, hipStream_t p1) noexcept {
  try { return hipFreeAsync(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipFreeHost(void * p0) noexcept {
  try { return hipFreeHost(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipFreeMipmappedArray(hipMipmappedArray_t p0) noexcept {
  try { return hipFreeMipmappedArray(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipFuncGetAttribute(int * p0, hipFunction_attribute p1, hipFunction_t p2) noexcept {
  try { return hipFuncGetAttribute(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipFuncGetAttributes(struct hipFuncAttributes * p0, const void * p1) noexcept {
  try { return hipFuncGetAttributes(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipFuncSetAttribute(const void * p0, hipFuncAttribute p1, int p2) noexcept {
  try { return hipFuncSetAttribute(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipFuncSetCacheConfig(const void * p0, hipFuncCache_t p1) noexcept {
  try { return hipFuncSetCacheConfig(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipFuncSetSharedMemConfig(const void * p0, hipSharedMemConfig p1) noexcept {
  try { return hipFuncSetSharedMemConfig(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGetChannelDesc(hipChannelFormatDesc * p0, hipArray_const_t p1) noexcept {
  try { return hipGetChannelDesc(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGetDevice(int * p0) noexcept {
  try { return hipGetDevice(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGetDeviceCount(int * p0) noexcept {
  try { return hipGetDeviceCount(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGetDeviceProperties(void * p0, int p1) noexcept {
  try { return hipGetDeviceProperties(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGetDevicePropertiesR0600(hipDeviceProp_tR0600 * p0, int p1) noexcept {
  try { return hipGetDevicePropertiesR0600(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

const char *gemstone_boundary_hipGetErrorName(hipError_t p0) noexcept {
  try { return hipGetErrorName(p0); } catch (...) { return gemstone::boundary::UnknownFailureText; }
}

const char *gemstone_boundary_hipGetErrorString(hipError_t p0) noexcept {
  try { return hipGetErrorString(p0); } catch (...) { return gemstone::boundary::UnknownFailureText; }
}

hipError_t gemstone_boundary_hipGetLastError() noexcept {
  try { return hipGetLastError(); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGetMipmappedArrayLevel(hipArray_t * p0, hipMipmappedArray_const_t p1, unsigned int p2) noexcept {
  try { return hipGetMipmappedArrayLevel(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGetProcAddress(const char * p0, void ** p1, int p2, uint64_t p3, hipDriverProcAddressQueryResult * p4) noexcept {
  try { return hipGetProcAddress(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

int gemstone_boundary_hipGetStreamDeviceId(hipStream_t p0) noexcept {
  try { return hipGetStreamDeviceId(p0); } catch (...) { gemstone::boundary::unreportable(); }
}

hipError_t gemstone_boundary_hipGetSymbolAddress(void ** p0, const void * p1) noexcept {
  try { return hipGetSymbolAddress(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGetSymbolSize(size_t * p0, const void * p1) noexcept {
  try { return hipGetSymbolSize(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGraphAddDependencies(hipGraph_t p0, const hipGraphNode_t * p1, const hipGraphNode_t * p2, size_t p3) noexcept {
  try { return hipGraphAddDependencies(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGraphAddEmptyNode(hipGraphNode_t * p0, hipGraph_t p1, const hipGraphNode_t * p2, size_t p3) noexcept {
  try { return hipGraphAddEmptyNode(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGraphAddEventRecordNode(hipGraphNode_t * p0, hipGraph_t p1, const hipGraphNode_t * p2, size_t p3, hipEvent_t p4) noexcept {
  try { return hipGraphAddEventRecordNode(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGraphAddHostNode(hipGraphNode_t * p0, hipGraph_t p1, const hipGraphNode_t * p2, size_t p3, const hipHostNodeParams * p4) noexcept {
  try { return hipGraphAddHostNode(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGraphAddKernelNode(hipGraphNode_t * p0, hipGraph_t p1, const hipGraphNode_t * p2, size_t p3, const hipKernelNodeParams * p4) noexcept {
  try { return hipGraphAddKernelNode(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGraphAddMemAllocNode(hipGraphNode_t * p0, hipGraph_t p1, const hipGraphNode_t * p2, size_t p3, hipMemAllocNodeParams * p4) noexcept {
  try { return hipGraphAddMemAllocNode(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGraphAddMemFreeNode(hipGraphNode_t * p0, hipGraph_t p1, const hipGraphNode_t * p2, size_t p3, void * p4) noexcept {
  try { return hipGraphAddMemFreeNode(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGraphAddMemcpyNode(hipGraphNode_t * p0, hipGraph_t p1, const hipGraphNode_t * p2, size_t p3, const hipMemcpy3DParms * p4) noexcept {
  try { return hipGraphAddMemcpyNode(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGraphAddMemcpyNode1D(hipGraphNode_t * p0, hipGraph_t p1, const hipGraphNode_t * p2, size_t p3, void * p4, const void * p5, size_t p6, hipMemcpyKind p7) noexcept {
  try { return hipGraphAddMemcpyNode1D(p0, p1, p2, p3, p4, p5, p6, p7); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGraphAddMemsetNode(hipGraphNode_t * p0, hipGraph_t p1, const hipGraphNode_t * p2, size_t p3, const hipMemsetParams * p4) noexcept {
  try { return hipGraphAddMemsetNode(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGraphClone(hipGraph_t * p0, hipGraph_t p1) noexcept {
  try { return hipGraphClone(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGraphCreate(hipGraph_t * p0, unsigned int p1) noexcept {
  try { return hipGraphCreate(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGraphDebugDotPrint(hipGraph_t p0, const char * p1, unsigned int p2) noexcept {
  try { return hipGraphDebugDotPrint(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGraphDestroy(hipGraph_t p0) noexcept {
  try { return hipGraphDestroy(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGraphExecDestroy(hipGraphExec_t p0) noexcept {
  try { return hipGraphExecDestroy(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGraphExecKernelNodeSetParams(hipGraphExec_t p0, hipGraphNode_t p1, const hipKernelNodeParams * p2) noexcept {
  try { return hipGraphExecKernelNodeSetParams(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGraphExecUpdate(hipGraphExec_t p0, hipGraph_t p1, hipGraphNode_t * p2, hipGraphExecUpdateResult * p3) noexcept {
  try { return hipGraphExecUpdate(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGraphGetNodes(hipGraph_t p0, hipGraphNode_t * p1, size_t * p2) noexcept {
  try { return hipGraphGetNodes(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGraphGetRootNodes(hipGraph_t p0, hipGraphNode_t * p1, size_t * p2) noexcept {
  try { return hipGraphGetRootNodes(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGraphInstantiate(hipGraphExec_t * p0, hipGraph_t p1, hipGraphNode_t * p2, char * p3, size_t p4) noexcept {
  try { return hipGraphInstantiate(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGraphInstantiateWithFlags(hipGraphExec_t * p0, hipGraph_t p1, unsigned long long p2) noexcept {
  try { return hipGraphInstantiateWithFlags(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGraphLaunch(hipGraphExec_t p0, hipStream_t p1) noexcept {
  try { return hipGraphLaunch(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGraphMemAllocNodeGetParams(hipGraphNode_t p0, hipMemAllocNodeParams * p1) noexcept {
  try { return hipGraphMemAllocNodeGetParams(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGraphMemFreeNodeGetParams(hipGraphNode_t p0, void * p1) noexcept {
  try { return hipGraphMemFreeNodeGetParams(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGraphNodeGetDependencies(hipGraphNode_t p0, hipGraphNode_t * p1, size_t * p2) noexcept {
  try { return hipGraphNodeGetDependencies(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGraphReleaseUserObject(hipGraph_t p0, hipUserObject_t p1, unsigned int p2) noexcept {
  try { return hipGraphReleaseUserObject(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipGraphRetainUserObject(hipGraph_t p0, hipUserObject_t p1, unsigned int p2, unsigned int p3) noexcept {
  try { return hipGraphRetainUserObject(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipHostAlloc(void ** p0, size_t p1, unsigned int p2) noexcept {
  try { return hipHostAlloc(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipHostFree(void * p0) noexcept {
  try { return hipHostFree(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipHostGetDevicePointer(void ** p0, void * p1, unsigned int p2) noexcept {
  try { return hipHostGetDevicePointer(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipHostGetFlags(unsigned int * p0, void * p1) noexcept {
  try { return hipHostGetFlags(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipHostMalloc(void ** p0, size_t p1, unsigned int p2) noexcept {
  try { return hipHostMalloc(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipHostRegister(void * p0, size_t p1, unsigned int p2) noexcept {
  try { return hipHostRegister(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipHostUnregister(void * p0) noexcept {
  try { return hipHostUnregister(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipImportExternalMemory(hipExternalMemory_t * p0, const hipExternalMemoryHandleDesc * p1) noexcept {
  try { return hipImportExternalMemory(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipImportExternalSemaphore(hipExternalSemaphore_t * p0, const hipExternalSemaphoreHandleDesc * p1) noexcept {
  try { return hipImportExternalSemaphore(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipInit(unsigned int p0) noexcept {
  try { return hipInit(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipIpcCloseMemHandle(void * p0) noexcept {
  try { return hipIpcCloseMemHandle(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipIpcGetEventHandle(hipIpcEventHandle_t * p0, hipEvent_t p1) noexcept {
  try { return hipIpcGetEventHandle(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipIpcGetMemHandle(hipIpcMemHandle_t * p0, void * p1) noexcept {
  try { return hipIpcGetMemHandle(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipIpcOpenEventHandle(hipEvent_t * p0, hipIpcEventHandle_t p1) noexcept {
  try { return hipIpcOpenEventHandle(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipIpcOpenMemHandle(void ** p0, hipIpcMemHandle_t p1, unsigned int p2) noexcept {
  try { return hipIpcOpenMemHandle(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

const char *gemstone_boundary_hipKernelNameRef(const hipFunction_t p0) noexcept {
  try { return hipKernelNameRef(p0); } catch (...) { return gemstone::boundary::UnknownFailureText; }
}

const char *gemstone_boundary_hipKernelNameRefByPtr(const void * p0, hipStream_t p1) noexcept {
  try { return hipKernelNameRefByPtr(p0, p1); } catch (...) { return gemstone::boundary::UnknownFailureText; }
}

hipError_t gemstone_boundary_hipLaunchCooperativeKernel(const void * p0, dim3 p1, dim3 p2, void ** p3, unsigned int p4, hipStream_t p5) noexcept {
  try { return hipLaunchCooperativeKernel(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipLaunchHostFunc(hipStream_t p0, hipHostFn_t p1, void * p2) noexcept {
  try { return hipLaunchHostFunc(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipLaunchKernel(const void * p0, dim3 p1, dim3 p2, void ** p3, size_t p4, hipStream_t p5) noexcept {
  try { return hipLaunchKernel(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMalloc(void ** p0, size_t p1) noexcept {
  try { return hipMalloc(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMalloc3D(hipPitchedPtr * p0, hipExtent p1) noexcept {
  try { return hipMalloc3D(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMalloc3DArray(hipArray_t * p0, const struct hipChannelFormatDesc * p1, struct hipExtent p2, unsigned int p3) noexcept {
  try { return hipMalloc3DArray(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMallocArray(hipArray_t * p0, const hipChannelFormatDesc * p1, size_t p2, size_t p3, unsigned int p4) noexcept {
  try { return hipMallocArray(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMallocAsync(void ** p0, size_t p1, hipStream_t p2) noexcept {
  try { return hipMallocAsync(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMallocFromPoolAsync(void ** p0, size_t p1, hipMemPool_t p2, hipStream_t p3) noexcept {
  try { return hipMallocFromPoolAsync(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMallocHost(void ** p0, size_t p1) noexcept {
  try { return hipMallocHost(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMallocManaged(void ** p0, size_t p1, unsigned int p2) noexcept {
  try { return hipMallocManaged(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMallocMipmappedArray(hipMipmappedArray_t * p0, const struct hipChannelFormatDesc * p1, struct hipExtent p2, unsigned int p3, unsigned int p4) noexcept {
  try { return hipMallocMipmappedArray(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMallocPitch(void ** p0, size_t * p1, size_t p2, size_t p3) noexcept {
  try { return hipMallocPitch(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemAddressFree(void * p0, size_t p1) noexcept {
  try { return hipMemAddressFree(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemAddressReserve(void ** p0, size_t p1, size_t p2, void * p3, unsigned long long p4) noexcept {
  try { return hipMemAddressReserve(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemAdvise(const void * p0, size_t p1, hipMemoryAdvise p2, int p3) noexcept {
  try { return hipMemAdvise(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemCreate(hipMemGenericAllocationHandle_t * p0, size_t p1, const hipMemAllocationProp * p2, unsigned long long p3) noexcept {
  try { return hipMemCreate(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemExportToShareableHandle(void * p0, hipMemGenericAllocationHandle_t p1, hipMemAllocationHandleType p2, unsigned long long p3) noexcept {
  try { return hipMemExportToShareableHandle(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemGetAccess(unsigned long long * p0, const hipMemLocation * p1, void * p2) noexcept {
  try { return hipMemGetAccess(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemGetAddressRange(hipDeviceptr_t * p0, size_t * p1, hipDeviceptr_t p2) noexcept {
  try { return hipMemGetAddressRange(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemGetAllocationGranularity(size_t * p0, const hipMemAllocationProp * p1, hipMemAllocationGranularity_flags p2) noexcept {
  try { return hipMemGetAllocationGranularity(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemGetAllocationPropertiesFromHandle(hipMemAllocationProp * p0, hipMemGenericAllocationHandle_t p1) noexcept {
  try { return hipMemGetAllocationPropertiesFromHandle(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemGetInfo(size_t * p0, size_t * p1) noexcept {
  try { return hipMemGetInfo(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemImportFromShareableHandle(hipMemGenericAllocationHandle_t * p0, void * p1, hipMemAllocationHandleType p2) noexcept {
  try { return hipMemImportFromShareableHandle(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemMap(void * p0, size_t p1, size_t p2, hipMemGenericAllocationHandle_t p3, unsigned long long p4) noexcept {
  try { return hipMemMap(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemPoolCreate(hipMemPool_t * p0, const hipMemPoolProps * p1) noexcept {
  try { return hipMemPoolCreate(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemPoolDestroy(hipMemPool_t p0) noexcept {
  try { return hipMemPoolDestroy(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemPoolExportPointer(hipMemPoolPtrExportData * p0, void * p1) noexcept {
  try { return hipMemPoolExportPointer(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemPoolExportToShareableHandle(void * p0, hipMemPool_t p1, hipMemAllocationHandleType p2, unsigned int p3) noexcept {
  try { return hipMemPoolExportToShareableHandle(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemPoolGetAccess(hipMemAccessFlags * p0, hipMemPool_t p1, hipMemLocation * p2) noexcept {
  try { return hipMemPoolGetAccess(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemPoolGetAttribute(hipMemPool_t p0, hipMemPoolAttr p1, void * p2) noexcept {
  try { return hipMemPoolGetAttribute(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemPoolImportFromShareableHandle(hipMemPool_t * p0, void * p1, hipMemAllocationHandleType p2, unsigned int p3) noexcept {
  try { return hipMemPoolImportFromShareableHandle(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemPoolImportPointer(void ** p0, hipMemPool_t p1, hipMemPoolPtrExportData * p2) noexcept {
  try { return hipMemPoolImportPointer(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemPoolSetAccess(hipMemPool_t p0, const hipMemAccessDesc * p1, size_t p2) noexcept {
  try { return hipMemPoolSetAccess(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemPoolSetAttribute(hipMemPool_t p0, hipMemPoolAttr p1, void * p2) noexcept {
  try { return hipMemPoolSetAttribute(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemPoolTrimTo(hipMemPool_t p0, size_t p1) noexcept {
  try { return hipMemPoolTrimTo(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemPtrGetInfo(void * p0, size_t * p1) noexcept {
  try { return hipMemPtrGetInfo(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemRelease(hipMemGenericAllocationHandle_t p0) noexcept {
  try { return hipMemRelease(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemRetainAllocationHandle(hipMemGenericAllocationHandle_t * p0, void * p1) noexcept {
  try { return hipMemRetainAllocationHandle(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemSetAccess(void * p0, size_t p1, const hipMemAccessDesc * p2, size_t p3) noexcept {
  try { return hipMemSetAccess(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemUnmap(void * p0, size_t p1) noexcept {
  try { return hipMemUnmap(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemcpy(void * p0, const void * p1, size_t p2, hipMemcpyKind p3) noexcept {
  try { return hipMemcpy(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemcpy2D(void * p0, size_t p1, const void * p2, size_t p3, size_t p4, size_t p5, hipMemcpyKind p6) noexcept {
  try { return hipMemcpy2D(p0, p1, p2, p3, p4, p5, p6); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemcpy2DAsync(void * p0, size_t p1, const void * p2, size_t p3, size_t p4, size_t p5, hipMemcpyKind p6, hipStream_t p7) noexcept {
  try { return hipMemcpy2DAsync(p0, p1, p2, p3, p4, p5, p6, p7); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemcpy2DFromArray(void * p0, size_t p1, hipArray_const_t p2, size_t p3, size_t p4, size_t p5, size_t p6, hipMemcpyKind p7) noexcept {
  try { return hipMemcpy2DFromArray(p0, p1, p2, p3, p4, p5, p6, p7); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemcpy2DFromArrayAsync(void * p0, size_t p1, hipArray_const_t p2, size_t p3, size_t p4, size_t p5, size_t p6, hipMemcpyKind p7, hipStream_t p8) noexcept {
  try { return hipMemcpy2DFromArrayAsync(p0, p1, p2, p3, p4, p5, p6, p7, p8); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemcpy2DToArray(hipArray_t p0, size_t p1, size_t p2, const void * p3, size_t p4, size_t p5, size_t p6, hipMemcpyKind p7) noexcept {
  try { return hipMemcpy2DToArray(p0, p1, p2, p3, p4, p5, p6, p7); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemcpy2DToArrayAsync(hipArray_t p0, size_t p1, size_t p2, const void * p3, size_t p4, size_t p5, size_t p6, hipMemcpyKind p7, hipStream_t p8) noexcept {
  try { return hipMemcpy2DToArrayAsync(p0, p1, p2, p3, p4, p5, p6, p7, p8); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemcpy3D(const struct hipMemcpy3DParms * p0) noexcept {
  try { return hipMemcpy3D(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemcpy3DAsync(const struct hipMemcpy3DParms * p0, hipStream_t p1) noexcept {
  try { return hipMemcpy3DAsync(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemcpyAsync(void * p0, const void * p1, size_t p2, hipMemcpyKind p3, hipStream_t p4) noexcept {
  try { return hipMemcpyAsync(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemcpyAtoH(void * p0, hipArray_t p1, size_t p2, size_t p3) noexcept {
  try { return hipMemcpyAtoH(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemcpyDtoD(hipDeviceptr_t p0, hipDeviceptr_t p1, size_t p2) noexcept {
  try { return hipMemcpyDtoD(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemcpyDtoDAsync(hipDeviceptr_t p0, hipDeviceptr_t p1, size_t p2, hipStream_t p3) noexcept {
  try { return hipMemcpyDtoDAsync(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemcpyDtoH(void * p0, hipDeviceptr_t p1, size_t p2) noexcept {
  try { return hipMemcpyDtoH(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemcpyDtoHAsync(void * p0, hipDeviceptr_t p1, size_t p2, hipStream_t p3) noexcept {
  try { return hipMemcpyDtoHAsync(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemcpyFromArray(void * p0, hipArray_const_t p1, size_t p2, size_t p3, size_t p4, hipMemcpyKind p5) noexcept {
  try { return hipMemcpyFromArray(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemcpyFromSymbol(void * p0, const void * p1, size_t p2, size_t p3, hipMemcpyKind p4) noexcept {
  try { return hipMemcpyFromSymbol(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemcpyFromSymbolAsync(void * p0, const void * p1, size_t p2, size_t p3, hipMemcpyKind p4, hipStream_t p5) noexcept {
  try { return hipMemcpyFromSymbolAsync(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemcpyHtoA(hipArray_t p0, size_t p1, const void * p2, size_t p3) noexcept {
  try { return hipMemcpyHtoA(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemcpyHtoD(hipDeviceptr_t p0, const void * p1, size_t p2) noexcept {
  try { return hipMemcpyHtoD(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemcpyHtoDAsync(hipDeviceptr_t p0, const void * p1, size_t p2, hipStream_t p3) noexcept {
  try { return hipMemcpyHtoDAsync(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemcpyPeer(void * p0, int p1, const void * p2, int p3, size_t p4) noexcept {
  try { return hipMemcpyPeer(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemcpyPeerAsync(void * p0, int p1, const void * p2, int p3, size_t p4, hipStream_t p5) noexcept {
  try { return hipMemcpyPeerAsync(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemcpyToArray(hipArray_t p0, size_t p1, size_t p2, const void * p3, size_t p4, hipMemcpyKind p5) noexcept {
  try { return hipMemcpyToArray(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemcpyToSymbol(const void * p0, const void * p1, size_t p2, size_t p3, hipMemcpyKind p4) noexcept {
  try { return hipMemcpyToSymbol(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemcpyToSymbolAsync(const void * p0, const void * p1, size_t p2, size_t p3, hipMemcpyKind p4, hipStream_t p5) noexcept {
  try { return hipMemcpyToSymbolAsync(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemcpyWithStream(void * p0, const void * p1, size_t p2, hipMemcpyKind p3, hipStream_t p4) noexcept {
  try { return hipMemcpyWithStream(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemset(void * p0, int p1, size_t p2) noexcept {
  try { return hipMemset(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemsetAsync(void * p0, int p1, size_t p2, hipStream_t p3) noexcept {
  try { return hipMemsetAsync(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemsetD16(hipDeviceptr_t p0, unsigned short p1, size_t p2) noexcept {
  try { return hipMemsetD16(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemsetD16Async(hipDeviceptr_t p0, unsigned short p1, size_t p2, hipStream_t p3) noexcept {
  try { return hipMemsetD16Async(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemsetD32(hipDeviceptr_t p0, int p1, size_t p2) noexcept {
  try { return hipMemsetD32(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemsetD32Async(hipDeviceptr_t p0, int p1, size_t p2, hipStream_t p3) noexcept {
  try { return hipMemsetD32Async(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemsetD8(hipDeviceptr_t p0, unsigned char p1, size_t p2) noexcept {
  try { return hipMemsetD8(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipMemsetD8Async(hipDeviceptr_t p0, unsigned char p1, size_t p2, hipStream_t p3) noexcept {
  try { return hipMemsetD8Async(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipModuleGetFunction(hipFunction_t * p0, hipModule_t p1, const char * p2) noexcept {
  try { return hipModuleGetFunction(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipModuleGetFunctionCount(unsigned int * p0, hipModule_t p1) noexcept {
  try { return hipModuleGetFunctionCount(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipModuleGetGlobal(hipDeviceptr_t * p0, size_t * p1, hipModule_t p2, const char * p3) noexcept {
  try { return hipModuleGetGlobal(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipModuleLaunchCooperativeKernel(hipFunction_t p0, unsigned int p1, unsigned int p2, unsigned int p3, unsigned int p4, unsigned int p5, unsigned int p6, unsigned int p7, hipStream_t p8, void ** p9) noexcept {
  try { return hipModuleLaunchCooperativeKernel(p0, p1, p2, p3, p4, p5, p6, p7, p8, p9); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipModuleLaunchKernel(hipFunction_t p0, unsigned int p1, unsigned int p2, unsigned int p3, unsigned int p4, unsigned int p5, unsigned int p6, unsigned int p7, hipStream_t p8, void ** p9, void ** p10) noexcept {
  try { return hipModuleLaunchKernel(p0, p1, p2, p3, p4, p5, p6, p7, p8, p9, p10); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipModuleLoad(hipModule_t * p0, const char * p1) noexcept {
  try { return hipModuleLoad(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipModuleLoadData(hipModule_t * p0, const void * p1) noexcept {
  try { return hipModuleLoadData(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipModuleLoadDataEx(hipModule_t * p0, const void * p1, unsigned int p2, hipJitOption * p3, void ** p4) noexcept {
  try { return hipModuleLoadDataEx(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipModuleLoadFatBinary(hipModule_t * p0, const void * p1) noexcept {
  try { return hipModuleLoadFatBinary(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipModuleOccupancyMaxActiveBlocksPerMultiprocessor(int * p0, hipFunction_t p1, int p2, size_t p3) noexcept {
  try { return hipModuleOccupancyMaxActiveBlocksPerMultiprocessor(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipModuleOccupancyMaxPotentialBlockSize(int * p0, int * p1, hipFunction_t p2, size_t p3, int p4) noexcept {
  try { return hipModuleOccupancyMaxPotentialBlockSize(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipModuleUnload(hipModule_t p0) noexcept {
  try { return hipModuleUnload(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipOccupancyMaxActiveBlocksPerMultiprocessor(int * p0, const void * p1, int p2, size_t p3) noexcept {
  try { return hipOccupancyMaxActiveBlocksPerMultiprocessor(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipOccupancyMaxActiveBlocksPerMultiprocessorWithFlags(int * p0, const void * p1, int p2, size_t p3, unsigned int p4) noexcept {
  try { return hipOccupancyMaxActiveBlocksPerMultiprocessorWithFlags(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipOccupancyMaxPotentialBlockSize(int * p0, int * p1, const void * p2, size_t p3, int p4) noexcept {
  try { return hipOccupancyMaxPotentialBlockSize(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipPeekAtLastError() noexcept {
  try { return hipPeekAtLastError(); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipPointerGetAttribute(void * p0, hipPointer_attribute p1, hipDeviceptr_t p2) noexcept {
  try { return hipPointerGetAttribute(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipPointerGetAttributes(hipPointerAttribute_t * p0, const void * p1) noexcept {
  try { return hipPointerGetAttributes(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipRuntimeGetVersion(int * p0) noexcept {
  try { return hipRuntimeGetVersion(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipSetDevice(int p0) noexcept {
  try { return hipSetDevice(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipSignalExternalSemaphoresAsync(const hipExternalSemaphore_t * p0, const hipExternalSemaphoreSignalParams * p1, unsigned int p2, hipStream_t p3) noexcept {
  try { return hipSignalExternalSemaphoresAsync(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipStreamAddCallback(hipStream_t p0, hipStreamCallback_t p1, void * p2, unsigned int p3) noexcept {
  try { return hipStreamAddCallback(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipStreamBeginCapture(hipStream_t p0, hipStreamCaptureMode p1) noexcept {
  try { return hipStreamBeginCapture(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipStreamCreate(hipStream_t * p0) noexcept {
  try { return hipStreamCreate(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipStreamCreateWithFlags(hipStream_t * p0, unsigned int p1) noexcept {
  try { return hipStreamCreateWithFlags(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipStreamCreateWithPriority(hipStream_t * p0, unsigned int p1, int p2) noexcept {
  try { return hipStreamCreateWithPriority(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipStreamDestroy(hipStream_t p0) noexcept {
  try { return hipStreamDestroy(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipStreamEndCapture(hipStream_t p0, hipGraph_t * p1) noexcept {
  try { return hipStreamEndCapture(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipStreamGetAttribute(hipStream_t p0, hipLaunchAttributeID p1, hipLaunchAttributeValue * p2) noexcept {
  try { return hipStreamGetAttribute(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipStreamGetCaptureInfo(hipStream_t p0, hipStreamCaptureStatus * p1, unsigned long long * p2) noexcept {
  try { return hipStreamGetCaptureInfo(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipStreamGetCaptureInfo_v2(hipStream_t p0, hipStreamCaptureStatus * p1, unsigned long long * p2, hipGraph_t * p3, const hipGraphNode_t ** p4, size_t * p5) noexcept {
  try { return hipStreamGetCaptureInfo_v2(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipStreamGetDevice(hipStream_t p0, hipDevice_t * p1) noexcept {
  try { return hipStreamGetDevice(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipStreamGetFlags(hipStream_t p0, unsigned int * p1) noexcept {
  try { return hipStreamGetFlags(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipStreamGetPriority(hipStream_t p0, int * p1) noexcept {
  try { return hipStreamGetPriority(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipStreamIsCapturing(hipStream_t p0, hipStreamCaptureStatus * p1) noexcept {
  try { return hipStreamIsCapturing(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipStreamQuery(hipStream_t p0) noexcept {
  try { return hipStreamQuery(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipStreamSetAttribute(hipStream_t p0, hipLaunchAttributeID p1, const hipLaunchAttributeValue * p2) noexcept {
  try { return hipStreamSetAttribute(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipStreamSynchronize(hipStream_t p0) noexcept {
  try { return hipStreamSynchronize(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipStreamUpdateCaptureDependencies(hipStream_t p0, hipGraphNode_t * p1, size_t p2, unsigned int p3) noexcept {
  try { return hipStreamUpdateCaptureDependencies(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipStreamWaitEvent(hipStream_t p0, hipEvent_t p1, unsigned int p2) noexcept {
  try { return hipStreamWaitEvent(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipStreamWaitValue32(hipStream_t p0, void * p1, uint32_t p2, unsigned int p3, uint32_t p4) noexcept {
  try { return hipStreamWaitValue32(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipStreamWaitValue64(hipStream_t p0, void * p1, uint64_t p2, unsigned int p3, uint64_t p4) noexcept {
  try { return hipStreamWaitValue64(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipStreamWriteValue32(hipStream_t p0, void * p1, uint32_t p2, unsigned int p3) noexcept {
  try { return hipStreamWriteValue32(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipStreamWriteValue64(hipStream_t p0, void * p1, uint64_t p2, unsigned int p3) noexcept {
  try { return hipStreamWriteValue64(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipThreadExchangeStreamCaptureMode(hipStreamCaptureMode * p0) noexcept {
  try { return hipThreadExchangeStreamCaptureMode(p0); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipUserObjectCreate(hipUserObject_t * p0, void * p1, hipHostFn_t p2, unsigned int p3, unsigned int p4) noexcept {
  try { return hipUserObjectCreate(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipUserObjectRelease(hipUserObject_t p0, unsigned int p1) noexcept {
  try { return hipUserObjectRelease(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipUserObjectRetain(hipUserObject_t p0, unsigned int p1) noexcept {
  try { return hipUserObjectRetain(p0, p1); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}

hipError_t gemstone_boundary_hipWaitExternalSemaphoresAsync(const hipExternalSemaphore_t * p0, const hipExternalSemaphoreWaitParams * p1, unsigned int p2, hipStream_t p3) noexcept {
  try { return hipWaitExternalSemaphoresAsync(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hipError_t>(hipErrorOutOfMemory, hipErrorUnknown); }
}




}
