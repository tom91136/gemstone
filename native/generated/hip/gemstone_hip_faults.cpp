/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#include <boundary_faults.hpp>

#define hipCreateChannelDesc gemstone_impl_hipCreateChannelDesc
#define hipMallocFromPoolAsync gemstone_impl_hipMallocFromPoolAsync
#define __HIP_PLATFORM_AMD__ 1
#include <hip/hip_runtime_api.h>
#undef hipGetDeviceProperties

#ifndef GEMSTONE_FAULT_LABEL
#error "GEMSTONE_FAULT_LABEL selects the symbol prefix the faulting functions take"
#endif

extern "C" {
hipError_t gemstone_fault___hipPopCallConfiguration(dim3 *, dim3 *, size_t *, hipStream_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "__hipPopCallConfiguration");
hipError_t gemstone_fault___hipPopCallConfiguration(dim3 *, dim3 *, size_t *, hipStream_t *) { gemstone::fault::raise(); }
hipError_t gemstone_fault___hipPushCallConfiguration(dim3, dim3, size_t, hipStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "__hipPushCallConfiguration");
hipError_t gemstone_fault___hipPushCallConfiguration(dim3, dim3, size_t, hipStream_t) { gemstone::fault::raise(); }
void **gemstone_fault___hipRegisterFatBinary(const void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "__hipRegisterFatBinary");
void **gemstone_fault___hipRegisterFatBinary(const void *) { gemstone::fault::raise(); }
void gemstone_fault___hipRegisterFunction(void **, const void *, char *, const char *, unsigned int, uint3 *, uint3 *, dim3 *, dim3 *, int *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "__hipRegisterFunction");
void gemstone_fault___hipRegisterFunction(void **, const void *, char *, const char *, unsigned int, uint3 *, uint3 *, dim3 *, dim3 *, int *) { gemstone::fault::raise(); }
void gemstone_fault___hipRegisterVar(void **, void *, char *, char *, int, size_t, int, int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "__hipRegisterVar");
void gemstone_fault___hipRegisterVar(void **, void *, char *, char *, int, size_t, int, int) { gemstone::fault::raise(); }
void gemstone_fault___hipUnregisterFatBinary(void **) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "__hipUnregisterFatBinary");
void gemstone_fault___hipUnregisterFatBinary(void **) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipArrayGetInfo(hipChannelFormatDesc *, hipExtent *, unsigned int *, hipArray_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipArrayGetInfo");
hipError_t gemstone_fault_hipArrayGetInfo(hipChannelFormatDesc *, hipExtent *, unsigned int *, hipArray_t) { gemstone::fault::raise(); }
struct hipChannelFormatDesc gemstone_fault_hipCreateChannelDesc(int, int, int, int, enum hipChannelFormatKind) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipCreateChannelDesc");
struct hipChannelFormatDesc gemstone_fault_hipCreateChannelDesc(int, int, int, int, enum hipChannelFormatKind) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipCreateSurfaceObject(hipSurfaceObject_t *, const hipResourceDesc *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipCreateSurfaceObject");
hipError_t gemstone_fault_hipCreateSurfaceObject(hipSurfaceObject_t *, const hipResourceDesc *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipCreateTextureObject(hipTextureObject_t *, const hipResourceDesc *, const hipTextureDesc *, const struct hipResourceViewDesc *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipCreateTextureObject");
hipError_t gemstone_fault_hipCreateTextureObject(hipTextureObject_t *, const hipResourceDesc *, const hipTextureDesc *, const struct hipResourceViewDesc *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipCtxCreate(hipCtx_t *, unsigned int, hipDevice_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipCtxCreate");
hipError_t gemstone_fault_hipCtxCreate(hipCtx_t *, unsigned int, hipDevice_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipCtxDestroy(hipCtx_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipCtxDestroy");
hipError_t gemstone_fault_hipCtxDestroy(hipCtx_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipCtxGetCurrent(hipCtx_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipCtxGetCurrent");
hipError_t gemstone_fault_hipCtxGetCurrent(hipCtx_t *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipCtxGetDevice(hipDevice_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipCtxGetDevice");
hipError_t gemstone_fault_hipCtxGetDevice(hipDevice_t *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipCtxPopCurrent(hipCtx_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipCtxPopCurrent");
hipError_t gemstone_fault_hipCtxPopCurrent(hipCtx_t *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipCtxPushCurrent(hipCtx_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipCtxPushCurrent");
hipError_t gemstone_fault_hipCtxPushCurrent(hipCtx_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipCtxSetCurrent(hipCtx_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipCtxSetCurrent");
hipError_t gemstone_fault_hipCtxSetCurrent(hipCtx_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDestroyExternalMemory(hipExternalMemory_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDestroyExternalMemory");
hipError_t gemstone_fault_hipDestroyExternalMemory(hipExternalMemory_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDestroyExternalSemaphore(hipExternalSemaphore_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDestroyExternalSemaphore");
hipError_t gemstone_fault_hipDestroyExternalSemaphore(hipExternalSemaphore_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDestroySurfaceObject(hipSurfaceObject_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDestroySurfaceObject");
hipError_t gemstone_fault_hipDestroySurfaceObject(hipSurfaceObject_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDestroyTextureObject(hipTextureObject_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDestroyTextureObject");
hipError_t gemstone_fault_hipDestroyTextureObject(hipTextureObject_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDeviceCanAccessPeer(int *, int, int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDeviceCanAccessPeer");
hipError_t gemstone_fault_hipDeviceCanAccessPeer(int *, int, int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDeviceComputeCapability(int *, int *, hipDevice_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDeviceComputeCapability");
hipError_t gemstone_fault_hipDeviceComputeCapability(int *, int *, hipDevice_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDeviceDisablePeerAccess(int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDeviceDisablePeerAccess");
hipError_t gemstone_fault_hipDeviceDisablePeerAccess(int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDeviceEnablePeerAccess(int, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDeviceEnablePeerAccess");
hipError_t gemstone_fault_hipDeviceEnablePeerAccess(int, unsigned int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDeviceGet(hipDevice_t *, int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDeviceGet");
hipError_t gemstone_fault_hipDeviceGet(hipDevice_t *, int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDeviceGetAttribute(int *, hipDeviceAttribute_t, int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDeviceGetAttribute");
hipError_t gemstone_fault_hipDeviceGetAttribute(int *, hipDeviceAttribute_t, int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDeviceGetByPCIBusId(int *, const char *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDeviceGetByPCIBusId");
hipError_t gemstone_fault_hipDeviceGetByPCIBusId(int *, const char *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDeviceGetDefaultMemPool(hipMemPool_t *, int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDeviceGetDefaultMemPool");
hipError_t gemstone_fault_hipDeviceGetDefaultMemPool(hipMemPool_t *, int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDeviceGetGraphMemAttribute(int, hipGraphMemAttributeType, void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDeviceGetGraphMemAttribute");
hipError_t gemstone_fault_hipDeviceGetGraphMemAttribute(int, hipGraphMemAttributeType, void *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDeviceGetLimit(size_t *, enum hipLimit_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDeviceGetLimit");
hipError_t gemstone_fault_hipDeviceGetLimit(size_t *, enum hipLimit_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDeviceGetMemPool(hipMemPool_t *, int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDeviceGetMemPool");
hipError_t gemstone_fault_hipDeviceGetMemPool(hipMemPool_t *, int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDeviceGetName(char *, int, hipDevice_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDeviceGetName");
hipError_t gemstone_fault_hipDeviceGetName(char *, int, hipDevice_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDeviceGetP2PAttribute(int *, hipDeviceP2PAttr, int, int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDeviceGetP2PAttribute");
hipError_t gemstone_fault_hipDeviceGetP2PAttribute(int *, hipDeviceP2PAttr, int, int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDeviceGetPCIBusId(char *, int, int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDeviceGetPCIBusId");
hipError_t gemstone_fault_hipDeviceGetPCIBusId(char *, int, int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDeviceGetStreamPriorityRange(int *, int *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDeviceGetStreamPriorityRange");
hipError_t gemstone_fault_hipDeviceGetStreamPriorityRange(int *, int *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDeviceGetUuid(hipUUID *, hipDevice_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDeviceGetUuid");
hipError_t gemstone_fault_hipDeviceGetUuid(hipUUID *, hipDevice_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDeviceGraphMemTrim(int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDeviceGraphMemTrim");
hipError_t gemstone_fault_hipDeviceGraphMemTrim(int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDevicePrimaryCtxGetState(hipDevice_t, unsigned int *, int *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDevicePrimaryCtxGetState");
hipError_t gemstone_fault_hipDevicePrimaryCtxGetState(hipDevice_t, unsigned int *, int *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDevicePrimaryCtxRelease(hipDevice_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDevicePrimaryCtxRelease");
hipError_t gemstone_fault_hipDevicePrimaryCtxRelease(hipDevice_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDevicePrimaryCtxReset(hipDevice_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDevicePrimaryCtxReset");
hipError_t gemstone_fault_hipDevicePrimaryCtxReset(hipDevice_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDevicePrimaryCtxRetain(hipCtx_t *, hipDevice_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDevicePrimaryCtxRetain");
hipError_t gemstone_fault_hipDevicePrimaryCtxRetain(hipCtx_t *, hipDevice_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDevicePrimaryCtxSetFlags(hipDevice_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDevicePrimaryCtxSetFlags");
hipError_t gemstone_fault_hipDevicePrimaryCtxSetFlags(hipDevice_t, unsigned int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDeviceReset() __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDeviceReset");
hipError_t gemstone_fault_hipDeviceReset() { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDeviceSetCacheConfig(hipFuncCache_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDeviceSetCacheConfig");
hipError_t gemstone_fault_hipDeviceSetCacheConfig(hipFuncCache_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDeviceSetGraphMemAttribute(int, hipGraphMemAttributeType, void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDeviceSetGraphMemAttribute");
hipError_t gemstone_fault_hipDeviceSetGraphMemAttribute(int, hipGraphMemAttributeType, void *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDeviceSetLimit(enum hipLimit_t, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDeviceSetLimit");
hipError_t gemstone_fault_hipDeviceSetLimit(enum hipLimit_t, size_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDeviceSetMemPool(int, hipMemPool_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDeviceSetMemPool");
hipError_t gemstone_fault_hipDeviceSetMemPool(int, hipMemPool_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDeviceSynchronize() __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDeviceSynchronize");
hipError_t gemstone_fault_hipDeviceSynchronize() { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDeviceTotalMem(size_t *, hipDevice_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDeviceTotalMem");
hipError_t gemstone_fault_hipDeviceTotalMem(size_t *, hipDevice_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDriverGetVersion(int *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDriverGetVersion");
hipError_t gemstone_fault_hipDriverGetVersion(int *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDrvGetErrorString(hipError_t, const char **) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDrvGetErrorString");
hipError_t gemstone_fault_hipDrvGetErrorString(hipError_t, const char **) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipDrvLaunchKernelEx(const HIP_LAUNCH_CONFIG *, hipFunction_t, void **, void **) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipDrvLaunchKernelEx");
hipError_t gemstone_fault_hipDrvLaunchKernelEx(const HIP_LAUNCH_CONFIG *, hipFunction_t, void **, void **) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipEventCreate(hipEvent_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipEventCreate");
hipError_t gemstone_fault_hipEventCreate(hipEvent_t *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipEventCreateWithFlags(hipEvent_t *, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipEventCreateWithFlags");
hipError_t gemstone_fault_hipEventCreateWithFlags(hipEvent_t *, unsigned int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipEventDestroy(hipEvent_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipEventDestroy");
hipError_t gemstone_fault_hipEventDestroy(hipEvent_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipEventElapsedTime(float *, hipEvent_t, hipEvent_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipEventElapsedTime");
hipError_t gemstone_fault_hipEventElapsedTime(float *, hipEvent_t, hipEvent_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipEventQuery(hipEvent_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipEventQuery");
hipError_t gemstone_fault_hipEventQuery(hipEvent_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipEventRecord(hipEvent_t, hipStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipEventRecord");
hipError_t gemstone_fault_hipEventRecord(hipEvent_t, hipStream_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipEventRecordWithFlags(hipEvent_t, hipStream_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipEventRecordWithFlags");
hipError_t gemstone_fault_hipEventRecordWithFlags(hipEvent_t, hipStream_t, unsigned int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipEventSynchronize(hipEvent_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipEventSynchronize");
hipError_t gemstone_fault_hipEventSynchronize(hipEvent_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipExtGetLastError() __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipExtGetLastError");
hipError_t gemstone_fault_hipExtGetLastError() { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipExtLaunchKernel(const void *, dim3, dim3, void **, size_t, hipStream_t, hipEvent_t, hipEvent_t, int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipExtLaunchKernel");
hipError_t gemstone_fault_hipExtLaunchKernel(const void *, dim3, dim3, void **, size_t, hipStream_t, hipEvent_t, hipEvent_t, int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipExtMallocWithFlags(void **, size_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipExtMallocWithFlags");
hipError_t gemstone_fault_hipExtMallocWithFlags(void **, size_t, unsigned int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipExtModuleLaunchKernel(hipFunction_t, uint32_t, uint32_t, uint32_t, uint32_t, uint32_t, uint32_t, size_t, hipStream_t, void **, void **, hipEvent_t, hipEvent_t, uint32_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipExtModuleLaunchKernel");
hipError_t gemstone_fault_hipExtModuleLaunchKernel(hipFunction_t, uint32_t, uint32_t, uint32_t, uint32_t, uint32_t, uint32_t, size_t, hipStream_t, void **, void **, hipEvent_t, hipEvent_t, uint32_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipExtStreamCreateWithCUMask(hipStream_t *, uint32_t, const uint32_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipExtStreamCreateWithCUMask");
hipError_t gemstone_fault_hipExtStreamCreateWithCUMask(hipStream_t *, uint32_t, const uint32_t *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipExtStreamGetCUMask(hipStream_t, uint32_t, uint32_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipExtStreamGetCUMask");
hipError_t gemstone_fault_hipExtStreamGetCUMask(hipStream_t, uint32_t, uint32_t *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipExternalMemoryGetMappedBuffer(void **, hipExternalMemory_t, const hipExternalMemoryBufferDesc *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipExternalMemoryGetMappedBuffer");
hipError_t gemstone_fault_hipExternalMemoryGetMappedBuffer(void **, hipExternalMemory_t, const hipExternalMemoryBufferDesc *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipExternalMemoryGetMappedMipmappedArray(hipMipmappedArray_t *, hipExternalMemory_t, const hipExternalMemoryMipmappedArrayDesc *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipExternalMemoryGetMappedMipmappedArray");
hipError_t gemstone_fault_hipExternalMemoryGetMappedMipmappedArray(hipMipmappedArray_t *, hipExternalMemory_t, const hipExternalMemoryMipmappedArrayDesc *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipFree(void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipFree");
hipError_t gemstone_fault_hipFree(void *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipFreeArray(hipArray_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipFreeArray");
hipError_t gemstone_fault_hipFreeArray(hipArray_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipFreeAsync(void *, hipStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipFreeAsync");
hipError_t gemstone_fault_hipFreeAsync(void *, hipStream_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipFreeHost(void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipFreeHost");
hipError_t gemstone_fault_hipFreeHost(void *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipFreeMipmappedArray(hipMipmappedArray_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipFreeMipmappedArray");
hipError_t gemstone_fault_hipFreeMipmappedArray(hipMipmappedArray_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipFuncGetAttribute(int *, hipFunction_attribute, hipFunction_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipFuncGetAttribute");
hipError_t gemstone_fault_hipFuncGetAttribute(int *, hipFunction_attribute, hipFunction_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipFuncGetAttributes(struct hipFuncAttributes *, const void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipFuncGetAttributes");
hipError_t gemstone_fault_hipFuncGetAttributes(struct hipFuncAttributes *, const void *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipFuncSetAttribute(const void *, hipFuncAttribute, int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipFuncSetAttribute");
hipError_t gemstone_fault_hipFuncSetAttribute(const void *, hipFuncAttribute, int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipFuncSetCacheConfig(const void *, hipFuncCache_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipFuncSetCacheConfig");
hipError_t gemstone_fault_hipFuncSetCacheConfig(const void *, hipFuncCache_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipFuncSetSharedMemConfig(const void *, hipSharedMemConfig) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipFuncSetSharedMemConfig");
hipError_t gemstone_fault_hipFuncSetSharedMemConfig(const void *, hipSharedMemConfig) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGetChannelDesc(hipChannelFormatDesc *, hipArray_const_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGetChannelDesc");
hipError_t gemstone_fault_hipGetChannelDesc(hipChannelFormatDesc *, hipArray_const_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGetDevice(int *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGetDevice");
hipError_t gemstone_fault_hipGetDevice(int *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGetDeviceCount(int *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGetDeviceCount");
hipError_t gemstone_fault_hipGetDeviceCount(int *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGetDeviceProperties(void *, int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGetDeviceProperties");
hipError_t gemstone_fault_hipGetDeviceProperties(void *, int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGetDevicePropertiesR0600(hipDeviceProp_tR0600 *, int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGetDevicePropertiesR0600");
hipError_t gemstone_fault_hipGetDevicePropertiesR0600(hipDeviceProp_tR0600 *, int) { gemstone::fault::raise(); }
const char *gemstone_fault_hipGetErrorName(hipError_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGetErrorName");
const char *gemstone_fault_hipGetErrorName(hipError_t) { gemstone::fault::raise(); }
const char *gemstone_fault_hipGetErrorString(hipError_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGetErrorString");
const char *gemstone_fault_hipGetErrorString(hipError_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGetLastError() __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGetLastError");
hipError_t gemstone_fault_hipGetLastError() { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGetMipmappedArrayLevel(hipArray_t *, hipMipmappedArray_const_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGetMipmappedArrayLevel");
hipError_t gemstone_fault_hipGetMipmappedArrayLevel(hipArray_t *, hipMipmappedArray_const_t, unsigned int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGetProcAddress(const char *, void **, int, uint64_t, hipDriverProcAddressQueryResult *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGetProcAddress");
hipError_t gemstone_fault_hipGetProcAddress(const char *, void **, int, uint64_t, hipDriverProcAddressQueryResult *) { gemstone::fault::raise(); }
int gemstone_fault_hipGetStreamDeviceId(hipStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGetStreamDeviceId");
int gemstone_fault_hipGetStreamDeviceId(hipStream_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGetSymbolAddress(void **, const void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGetSymbolAddress");
hipError_t gemstone_fault_hipGetSymbolAddress(void **, const void *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGetSymbolSize(size_t *, const void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGetSymbolSize");
hipError_t gemstone_fault_hipGetSymbolSize(size_t *, const void *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGraphAddDependencies(hipGraph_t, const hipGraphNode_t *, const hipGraphNode_t *, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGraphAddDependencies");
hipError_t gemstone_fault_hipGraphAddDependencies(hipGraph_t, const hipGraphNode_t *, const hipGraphNode_t *, size_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGraphAddEmptyNode(hipGraphNode_t *, hipGraph_t, const hipGraphNode_t *, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGraphAddEmptyNode");
hipError_t gemstone_fault_hipGraphAddEmptyNode(hipGraphNode_t *, hipGraph_t, const hipGraphNode_t *, size_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGraphAddEventRecordNode(hipGraphNode_t *, hipGraph_t, const hipGraphNode_t *, size_t, hipEvent_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGraphAddEventRecordNode");
hipError_t gemstone_fault_hipGraphAddEventRecordNode(hipGraphNode_t *, hipGraph_t, const hipGraphNode_t *, size_t, hipEvent_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGraphAddHostNode(hipGraphNode_t *, hipGraph_t, const hipGraphNode_t *, size_t, const hipHostNodeParams *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGraphAddHostNode");
hipError_t gemstone_fault_hipGraphAddHostNode(hipGraphNode_t *, hipGraph_t, const hipGraphNode_t *, size_t, const hipHostNodeParams *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGraphAddKernelNode(hipGraphNode_t *, hipGraph_t, const hipGraphNode_t *, size_t, const hipKernelNodeParams *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGraphAddKernelNode");
hipError_t gemstone_fault_hipGraphAddKernelNode(hipGraphNode_t *, hipGraph_t, const hipGraphNode_t *, size_t, const hipKernelNodeParams *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGraphAddMemAllocNode(hipGraphNode_t *, hipGraph_t, const hipGraphNode_t *, size_t, hipMemAllocNodeParams *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGraphAddMemAllocNode");
hipError_t gemstone_fault_hipGraphAddMemAllocNode(hipGraphNode_t *, hipGraph_t, const hipGraphNode_t *, size_t, hipMemAllocNodeParams *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGraphAddMemFreeNode(hipGraphNode_t *, hipGraph_t, const hipGraphNode_t *, size_t, void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGraphAddMemFreeNode");
hipError_t gemstone_fault_hipGraphAddMemFreeNode(hipGraphNode_t *, hipGraph_t, const hipGraphNode_t *, size_t, void *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGraphAddMemcpyNode(hipGraphNode_t *, hipGraph_t, const hipGraphNode_t *, size_t, const hipMemcpy3DParms *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGraphAddMemcpyNode");
hipError_t gemstone_fault_hipGraphAddMemcpyNode(hipGraphNode_t *, hipGraph_t, const hipGraphNode_t *, size_t, const hipMemcpy3DParms *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGraphAddMemcpyNode1D(hipGraphNode_t *, hipGraph_t, const hipGraphNode_t *, size_t, void *, const void *, size_t, hipMemcpyKind) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGraphAddMemcpyNode1D");
hipError_t gemstone_fault_hipGraphAddMemcpyNode1D(hipGraphNode_t *, hipGraph_t, const hipGraphNode_t *, size_t, void *, const void *, size_t, hipMemcpyKind) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGraphAddMemsetNode(hipGraphNode_t *, hipGraph_t, const hipGraphNode_t *, size_t, const hipMemsetParams *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGraphAddMemsetNode");
hipError_t gemstone_fault_hipGraphAddMemsetNode(hipGraphNode_t *, hipGraph_t, const hipGraphNode_t *, size_t, const hipMemsetParams *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGraphClone(hipGraph_t *, hipGraph_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGraphClone");
hipError_t gemstone_fault_hipGraphClone(hipGraph_t *, hipGraph_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGraphCreate(hipGraph_t *, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGraphCreate");
hipError_t gemstone_fault_hipGraphCreate(hipGraph_t *, unsigned int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGraphDebugDotPrint(hipGraph_t, const char *, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGraphDebugDotPrint");
hipError_t gemstone_fault_hipGraphDebugDotPrint(hipGraph_t, const char *, unsigned int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGraphDestroy(hipGraph_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGraphDestroy");
hipError_t gemstone_fault_hipGraphDestroy(hipGraph_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGraphExecDestroy(hipGraphExec_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGraphExecDestroy");
hipError_t gemstone_fault_hipGraphExecDestroy(hipGraphExec_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGraphExecKernelNodeSetParams(hipGraphExec_t, hipGraphNode_t, const hipKernelNodeParams *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGraphExecKernelNodeSetParams");
hipError_t gemstone_fault_hipGraphExecKernelNodeSetParams(hipGraphExec_t, hipGraphNode_t, const hipKernelNodeParams *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGraphExecUpdate(hipGraphExec_t, hipGraph_t, hipGraphNode_t *, hipGraphExecUpdateResult *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGraphExecUpdate");
hipError_t gemstone_fault_hipGraphExecUpdate(hipGraphExec_t, hipGraph_t, hipGraphNode_t *, hipGraphExecUpdateResult *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGraphGetNodes(hipGraph_t, hipGraphNode_t *, size_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGraphGetNodes");
hipError_t gemstone_fault_hipGraphGetNodes(hipGraph_t, hipGraphNode_t *, size_t *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGraphGetRootNodes(hipGraph_t, hipGraphNode_t *, size_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGraphGetRootNodes");
hipError_t gemstone_fault_hipGraphGetRootNodes(hipGraph_t, hipGraphNode_t *, size_t *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGraphInstantiate(hipGraphExec_t *, hipGraph_t, hipGraphNode_t *, char *, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGraphInstantiate");
hipError_t gemstone_fault_hipGraphInstantiate(hipGraphExec_t *, hipGraph_t, hipGraphNode_t *, char *, size_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGraphInstantiateWithFlags(hipGraphExec_t *, hipGraph_t, unsigned long long) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGraphInstantiateWithFlags");
hipError_t gemstone_fault_hipGraphInstantiateWithFlags(hipGraphExec_t *, hipGraph_t, unsigned long long) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGraphLaunch(hipGraphExec_t, hipStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGraphLaunch");
hipError_t gemstone_fault_hipGraphLaunch(hipGraphExec_t, hipStream_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGraphMemAllocNodeGetParams(hipGraphNode_t, hipMemAllocNodeParams *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGraphMemAllocNodeGetParams");
hipError_t gemstone_fault_hipGraphMemAllocNodeGetParams(hipGraphNode_t, hipMemAllocNodeParams *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGraphMemFreeNodeGetParams(hipGraphNode_t, void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGraphMemFreeNodeGetParams");
hipError_t gemstone_fault_hipGraphMemFreeNodeGetParams(hipGraphNode_t, void *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGraphNodeGetDependencies(hipGraphNode_t, hipGraphNode_t *, size_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGraphNodeGetDependencies");
hipError_t gemstone_fault_hipGraphNodeGetDependencies(hipGraphNode_t, hipGraphNode_t *, size_t *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGraphReleaseUserObject(hipGraph_t, hipUserObject_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGraphReleaseUserObject");
hipError_t gemstone_fault_hipGraphReleaseUserObject(hipGraph_t, hipUserObject_t, unsigned int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipGraphRetainUserObject(hipGraph_t, hipUserObject_t, unsigned int, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipGraphRetainUserObject");
hipError_t gemstone_fault_hipGraphRetainUserObject(hipGraph_t, hipUserObject_t, unsigned int, unsigned int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipHostAlloc(void **, size_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipHostAlloc");
hipError_t gemstone_fault_hipHostAlloc(void **, size_t, unsigned int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipHostFree(void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipHostFree");
hipError_t gemstone_fault_hipHostFree(void *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipHostGetDevicePointer(void **, void *, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipHostGetDevicePointer");
hipError_t gemstone_fault_hipHostGetDevicePointer(void **, void *, unsigned int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipHostGetFlags(unsigned int *, void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipHostGetFlags");
hipError_t gemstone_fault_hipHostGetFlags(unsigned int *, void *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipHostMalloc(void **, size_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipHostMalloc");
hipError_t gemstone_fault_hipHostMalloc(void **, size_t, unsigned int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipHostRegister(void *, size_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipHostRegister");
hipError_t gemstone_fault_hipHostRegister(void *, size_t, unsigned int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipHostUnregister(void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipHostUnregister");
hipError_t gemstone_fault_hipHostUnregister(void *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipImportExternalMemory(hipExternalMemory_t *, const hipExternalMemoryHandleDesc *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipImportExternalMemory");
hipError_t gemstone_fault_hipImportExternalMemory(hipExternalMemory_t *, const hipExternalMemoryHandleDesc *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipImportExternalSemaphore(hipExternalSemaphore_t *, const hipExternalSemaphoreHandleDesc *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipImportExternalSemaphore");
hipError_t gemstone_fault_hipImportExternalSemaphore(hipExternalSemaphore_t *, const hipExternalSemaphoreHandleDesc *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipInit(unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipInit");
hipError_t gemstone_fault_hipInit(unsigned int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipIpcCloseMemHandle(void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipIpcCloseMemHandle");
hipError_t gemstone_fault_hipIpcCloseMemHandle(void *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipIpcGetEventHandle(hipIpcEventHandle_t *, hipEvent_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipIpcGetEventHandle");
hipError_t gemstone_fault_hipIpcGetEventHandle(hipIpcEventHandle_t *, hipEvent_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipIpcGetMemHandle(hipIpcMemHandle_t *, void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipIpcGetMemHandle");
hipError_t gemstone_fault_hipIpcGetMemHandle(hipIpcMemHandle_t *, void *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipIpcOpenEventHandle(hipEvent_t *, hipIpcEventHandle_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipIpcOpenEventHandle");
hipError_t gemstone_fault_hipIpcOpenEventHandle(hipEvent_t *, hipIpcEventHandle_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipIpcOpenMemHandle(void **, hipIpcMemHandle_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipIpcOpenMemHandle");
hipError_t gemstone_fault_hipIpcOpenMemHandle(void **, hipIpcMemHandle_t, unsigned int) { gemstone::fault::raise(); }
const char *gemstone_fault_hipKernelNameRef(const hipFunction_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipKernelNameRef");
const char *gemstone_fault_hipKernelNameRef(const hipFunction_t) { gemstone::fault::raise(); }
const char *gemstone_fault_hipKernelNameRefByPtr(const void *, hipStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipKernelNameRefByPtr");
const char *gemstone_fault_hipKernelNameRefByPtr(const void *, hipStream_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipLaunchCooperativeKernel(const void *, dim3, dim3, void **, unsigned int, hipStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipLaunchCooperativeKernel");
hipError_t gemstone_fault_hipLaunchCooperativeKernel(const void *, dim3, dim3, void **, unsigned int, hipStream_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipLaunchHostFunc(hipStream_t, hipHostFn_t, void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipLaunchHostFunc");
hipError_t gemstone_fault_hipLaunchHostFunc(hipStream_t, hipHostFn_t, void *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipLaunchKernel(const void *, dim3, dim3, void **, size_t, hipStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipLaunchKernel");
hipError_t gemstone_fault_hipLaunchKernel(const void *, dim3, dim3, void **, size_t, hipStream_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMalloc(void **, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMalloc");
hipError_t gemstone_fault_hipMalloc(void **, size_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMalloc3D(hipPitchedPtr *, hipExtent) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMalloc3D");
hipError_t gemstone_fault_hipMalloc3D(hipPitchedPtr *, hipExtent) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMalloc3DArray(hipArray_t *, const struct hipChannelFormatDesc *, struct hipExtent, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMalloc3DArray");
hipError_t gemstone_fault_hipMalloc3DArray(hipArray_t *, const struct hipChannelFormatDesc *, struct hipExtent, unsigned int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMallocArray(hipArray_t *, const hipChannelFormatDesc *, size_t, size_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMallocArray");
hipError_t gemstone_fault_hipMallocArray(hipArray_t *, const hipChannelFormatDesc *, size_t, size_t, unsigned int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMallocAsync(void **, size_t, hipStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMallocAsync");
hipError_t gemstone_fault_hipMallocAsync(void **, size_t, hipStream_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMallocFromPoolAsync(void **, size_t, hipMemPool_t, hipStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMallocFromPoolAsync");
hipError_t gemstone_fault_hipMallocFromPoolAsync(void **, size_t, hipMemPool_t, hipStream_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMallocHost(void **, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMallocHost");
hipError_t gemstone_fault_hipMallocHost(void **, size_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMallocManaged(void **, size_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMallocManaged");
hipError_t gemstone_fault_hipMallocManaged(void **, size_t, unsigned int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMallocMipmappedArray(hipMipmappedArray_t *, const struct hipChannelFormatDesc *, struct hipExtent, unsigned int, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMallocMipmappedArray");
hipError_t gemstone_fault_hipMallocMipmappedArray(hipMipmappedArray_t *, const struct hipChannelFormatDesc *, struct hipExtent, unsigned int, unsigned int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMallocPitch(void **, size_t *, size_t, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMallocPitch");
hipError_t gemstone_fault_hipMallocPitch(void **, size_t *, size_t, size_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemAddressFree(void *, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemAddressFree");
hipError_t gemstone_fault_hipMemAddressFree(void *, size_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemAddressReserve(void **, size_t, size_t, void *, unsigned long long) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemAddressReserve");
hipError_t gemstone_fault_hipMemAddressReserve(void **, size_t, size_t, void *, unsigned long long) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemAdvise(const void *, size_t, hipMemoryAdvise, int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemAdvise");
hipError_t gemstone_fault_hipMemAdvise(const void *, size_t, hipMemoryAdvise, int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemCreate(hipMemGenericAllocationHandle_t *, size_t, const hipMemAllocationProp *, unsigned long long) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemCreate");
hipError_t gemstone_fault_hipMemCreate(hipMemGenericAllocationHandle_t *, size_t, const hipMemAllocationProp *, unsigned long long) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemExportToShareableHandle(void *, hipMemGenericAllocationHandle_t, hipMemAllocationHandleType, unsigned long long) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemExportToShareableHandle");
hipError_t gemstone_fault_hipMemExportToShareableHandle(void *, hipMemGenericAllocationHandle_t, hipMemAllocationHandleType, unsigned long long) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemGetAccess(unsigned long long *, const hipMemLocation *, void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemGetAccess");
hipError_t gemstone_fault_hipMemGetAccess(unsigned long long *, const hipMemLocation *, void *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemGetAddressRange(hipDeviceptr_t *, size_t *, hipDeviceptr_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemGetAddressRange");
hipError_t gemstone_fault_hipMemGetAddressRange(hipDeviceptr_t *, size_t *, hipDeviceptr_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemGetAllocationGranularity(size_t *, const hipMemAllocationProp *, hipMemAllocationGranularity_flags) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemGetAllocationGranularity");
hipError_t gemstone_fault_hipMemGetAllocationGranularity(size_t *, const hipMemAllocationProp *, hipMemAllocationGranularity_flags) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemGetAllocationPropertiesFromHandle(hipMemAllocationProp *, hipMemGenericAllocationHandle_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemGetAllocationPropertiesFromHandle");
hipError_t gemstone_fault_hipMemGetAllocationPropertiesFromHandle(hipMemAllocationProp *, hipMemGenericAllocationHandle_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemGetInfo(size_t *, size_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemGetInfo");
hipError_t gemstone_fault_hipMemGetInfo(size_t *, size_t *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemImportFromShareableHandle(hipMemGenericAllocationHandle_t *, void *, hipMemAllocationHandleType) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemImportFromShareableHandle");
hipError_t gemstone_fault_hipMemImportFromShareableHandle(hipMemGenericAllocationHandle_t *, void *, hipMemAllocationHandleType) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemMap(void *, size_t, size_t, hipMemGenericAllocationHandle_t, unsigned long long) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemMap");
hipError_t gemstone_fault_hipMemMap(void *, size_t, size_t, hipMemGenericAllocationHandle_t, unsigned long long) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemPoolCreate(hipMemPool_t *, const hipMemPoolProps *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemPoolCreate");
hipError_t gemstone_fault_hipMemPoolCreate(hipMemPool_t *, const hipMemPoolProps *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemPoolDestroy(hipMemPool_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemPoolDestroy");
hipError_t gemstone_fault_hipMemPoolDestroy(hipMemPool_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemPoolExportPointer(hipMemPoolPtrExportData *, void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemPoolExportPointer");
hipError_t gemstone_fault_hipMemPoolExportPointer(hipMemPoolPtrExportData *, void *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemPoolExportToShareableHandle(void *, hipMemPool_t, hipMemAllocationHandleType, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemPoolExportToShareableHandle");
hipError_t gemstone_fault_hipMemPoolExportToShareableHandle(void *, hipMemPool_t, hipMemAllocationHandleType, unsigned int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemPoolGetAccess(hipMemAccessFlags *, hipMemPool_t, hipMemLocation *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemPoolGetAccess");
hipError_t gemstone_fault_hipMemPoolGetAccess(hipMemAccessFlags *, hipMemPool_t, hipMemLocation *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemPoolGetAttribute(hipMemPool_t, hipMemPoolAttr, void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemPoolGetAttribute");
hipError_t gemstone_fault_hipMemPoolGetAttribute(hipMemPool_t, hipMemPoolAttr, void *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemPoolImportFromShareableHandle(hipMemPool_t *, void *, hipMemAllocationHandleType, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemPoolImportFromShareableHandle");
hipError_t gemstone_fault_hipMemPoolImportFromShareableHandle(hipMemPool_t *, void *, hipMemAllocationHandleType, unsigned int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemPoolImportPointer(void **, hipMemPool_t, hipMemPoolPtrExportData *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemPoolImportPointer");
hipError_t gemstone_fault_hipMemPoolImportPointer(void **, hipMemPool_t, hipMemPoolPtrExportData *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemPoolSetAccess(hipMemPool_t, const hipMemAccessDesc *, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemPoolSetAccess");
hipError_t gemstone_fault_hipMemPoolSetAccess(hipMemPool_t, const hipMemAccessDesc *, size_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemPoolSetAttribute(hipMemPool_t, hipMemPoolAttr, void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemPoolSetAttribute");
hipError_t gemstone_fault_hipMemPoolSetAttribute(hipMemPool_t, hipMemPoolAttr, void *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemPoolTrimTo(hipMemPool_t, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemPoolTrimTo");
hipError_t gemstone_fault_hipMemPoolTrimTo(hipMemPool_t, size_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemPtrGetInfo(void *, size_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemPtrGetInfo");
hipError_t gemstone_fault_hipMemPtrGetInfo(void *, size_t *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemRelease(hipMemGenericAllocationHandle_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemRelease");
hipError_t gemstone_fault_hipMemRelease(hipMemGenericAllocationHandle_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemRetainAllocationHandle(hipMemGenericAllocationHandle_t *, void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemRetainAllocationHandle");
hipError_t gemstone_fault_hipMemRetainAllocationHandle(hipMemGenericAllocationHandle_t *, void *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemSetAccess(void *, size_t, const hipMemAccessDesc *, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemSetAccess");
hipError_t gemstone_fault_hipMemSetAccess(void *, size_t, const hipMemAccessDesc *, size_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemUnmap(void *, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemUnmap");
hipError_t gemstone_fault_hipMemUnmap(void *, size_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemcpy(void *, const void *, size_t, hipMemcpyKind) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemcpy");
hipError_t gemstone_fault_hipMemcpy(void *, const void *, size_t, hipMemcpyKind) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemcpy2D(void *, size_t, const void *, size_t, size_t, size_t, hipMemcpyKind) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemcpy2D");
hipError_t gemstone_fault_hipMemcpy2D(void *, size_t, const void *, size_t, size_t, size_t, hipMemcpyKind) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemcpy2DAsync(void *, size_t, const void *, size_t, size_t, size_t, hipMemcpyKind, hipStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemcpy2DAsync");
hipError_t gemstone_fault_hipMemcpy2DAsync(void *, size_t, const void *, size_t, size_t, size_t, hipMemcpyKind, hipStream_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemcpy2DFromArray(void *, size_t, hipArray_const_t, size_t, size_t, size_t, size_t, hipMemcpyKind) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemcpy2DFromArray");
hipError_t gemstone_fault_hipMemcpy2DFromArray(void *, size_t, hipArray_const_t, size_t, size_t, size_t, size_t, hipMemcpyKind) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemcpy2DFromArrayAsync(void *, size_t, hipArray_const_t, size_t, size_t, size_t, size_t, hipMemcpyKind, hipStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemcpy2DFromArrayAsync");
hipError_t gemstone_fault_hipMemcpy2DFromArrayAsync(void *, size_t, hipArray_const_t, size_t, size_t, size_t, size_t, hipMemcpyKind, hipStream_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemcpy2DToArray(hipArray_t, size_t, size_t, const void *, size_t, size_t, size_t, hipMemcpyKind) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemcpy2DToArray");
hipError_t gemstone_fault_hipMemcpy2DToArray(hipArray_t, size_t, size_t, const void *, size_t, size_t, size_t, hipMemcpyKind) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemcpy2DToArrayAsync(hipArray_t, size_t, size_t, const void *, size_t, size_t, size_t, hipMemcpyKind, hipStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemcpy2DToArrayAsync");
hipError_t gemstone_fault_hipMemcpy2DToArrayAsync(hipArray_t, size_t, size_t, const void *, size_t, size_t, size_t, hipMemcpyKind, hipStream_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemcpy3D(const struct hipMemcpy3DParms *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemcpy3D");
hipError_t gemstone_fault_hipMemcpy3D(const struct hipMemcpy3DParms *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemcpy3DAsync(const struct hipMemcpy3DParms *, hipStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemcpy3DAsync");
hipError_t gemstone_fault_hipMemcpy3DAsync(const struct hipMemcpy3DParms *, hipStream_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemcpyAsync(void *, const void *, size_t, hipMemcpyKind, hipStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemcpyAsync");
hipError_t gemstone_fault_hipMemcpyAsync(void *, const void *, size_t, hipMemcpyKind, hipStream_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemcpyAtoH(void *, hipArray_t, size_t, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemcpyAtoH");
hipError_t gemstone_fault_hipMemcpyAtoH(void *, hipArray_t, size_t, size_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemcpyDtoD(hipDeviceptr_t, hipDeviceptr_t, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemcpyDtoD");
hipError_t gemstone_fault_hipMemcpyDtoD(hipDeviceptr_t, hipDeviceptr_t, size_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemcpyDtoDAsync(hipDeviceptr_t, hipDeviceptr_t, size_t, hipStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemcpyDtoDAsync");
hipError_t gemstone_fault_hipMemcpyDtoDAsync(hipDeviceptr_t, hipDeviceptr_t, size_t, hipStream_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemcpyDtoH(void *, hipDeviceptr_t, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemcpyDtoH");
hipError_t gemstone_fault_hipMemcpyDtoH(void *, hipDeviceptr_t, size_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemcpyDtoHAsync(void *, hipDeviceptr_t, size_t, hipStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemcpyDtoHAsync");
hipError_t gemstone_fault_hipMemcpyDtoHAsync(void *, hipDeviceptr_t, size_t, hipStream_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemcpyFromArray(void *, hipArray_const_t, size_t, size_t, size_t, hipMemcpyKind) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemcpyFromArray");
hipError_t gemstone_fault_hipMemcpyFromArray(void *, hipArray_const_t, size_t, size_t, size_t, hipMemcpyKind) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemcpyFromSymbol(void *, const void *, size_t, size_t, hipMemcpyKind) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemcpyFromSymbol");
hipError_t gemstone_fault_hipMemcpyFromSymbol(void *, const void *, size_t, size_t, hipMemcpyKind) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemcpyFromSymbolAsync(void *, const void *, size_t, size_t, hipMemcpyKind, hipStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemcpyFromSymbolAsync");
hipError_t gemstone_fault_hipMemcpyFromSymbolAsync(void *, const void *, size_t, size_t, hipMemcpyKind, hipStream_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemcpyHtoA(hipArray_t, size_t, const void *, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemcpyHtoA");
hipError_t gemstone_fault_hipMemcpyHtoA(hipArray_t, size_t, const void *, size_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemcpyHtoD(hipDeviceptr_t, const void *, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemcpyHtoD");
hipError_t gemstone_fault_hipMemcpyHtoD(hipDeviceptr_t, const void *, size_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemcpyHtoDAsync(hipDeviceptr_t, const void *, size_t, hipStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemcpyHtoDAsync");
hipError_t gemstone_fault_hipMemcpyHtoDAsync(hipDeviceptr_t, const void *, size_t, hipStream_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemcpyPeer(void *, int, const void *, int, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemcpyPeer");
hipError_t gemstone_fault_hipMemcpyPeer(void *, int, const void *, int, size_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemcpyPeerAsync(void *, int, const void *, int, size_t, hipStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemcpyPeerAsync");
hipError_t gemstone_fault_hipMemcpyPeerAsync(void *, int, const void *, int, size_t, hipStream_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemcpyToArray(hipArray_t, size_t, size_t, const void *, size_t, hipMemcpyKind) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemcpyToArray");
hipError_t gemstone_fault_hipMemcpyToArray(hipArray_t, size_t, size_t, const void *, size_t, hipMemcpyKind) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemcpyToSymbol(const void *, const void *, size_t, size_t, hipMemcpyKind) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemcpyToSymbol");
hipError_t gemstone_fault_hipMemcpyToSymbol(const void *, const void *, size_t, size_t, hipMemcpyKind) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemcpyToSymbolAsync(const void *, const void *, size_t, size_t, hipMemcpyKind, hipStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemcpyToSymbolAsync");
hipError_t gemstone_fault_hipMemcpyToSymbolAsync(const void *, const void *, size_t, size_t, hipMemcpyKind, hipStream_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemcpyWithStream(void *, const void *, size_t, hipMemcpyKind, hipStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemcpyWithStream");
hipError_t gemstone_fault_hipMemcpyWithStream(void *, const void *, size_t, hipMemcpyKind, hipStream_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemset(void *, int, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemset");
hipError_t gemstone_fault_hipMemset(void *, int, size_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemsetAsync(void *, int, size_t, hipStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemsetAsync");
hipError_t gemstone_fault_hipMemsetAsync(void *, int, size_t, hipStream_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemsetD16(hipDeviceptr_t, unsigned short, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemsetD16");
hipError_t gemstone_fault_hipMemsetD16(hipDeviceptr_t, unsigned short, size_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemsetD16Async(hipDeviceptr_t, unsigned short, size_t, hipStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemsetD16Async");
hipError_t gemstone_fault_hipMemsetD16Async(hipDeviceptr_t, unsigned short, size_t, hipStream_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemsetD32(hipDeviceptr_t, int, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemsetD32");
hipError_t gemstone_fault_hipMemsetD32(hipDeviceptr_t, int, size_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemsetD32Async(hipDeviceptr_t, int, size_t, hipStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemsetD32Async");
hipError_t gemstone_fault_hipMemsetD32Async(hipDeviceptr_t, int, size_t, hipStream_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemsetD8(hipDeviceptr_t, unsigned char, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemsetD8");
hipError_t gemstone_fault_hipMemsetD8(hipDeviceptr_t, unsigned char, size_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipMemsetD8Async(hipDeviceptr_t, unsigned char, size_t, hipStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipMemsetD8Async");
hipError_t gemstone_fault_hipMemsetD8Async(hipDeviceptr_t, unsigned char, size_t, hipStream_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipModuleGetFunction(hipFunction_t *, hipModule_t, const char *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipModuleGetFunction");
hipError_t gemstone_fault_hipModuleGetFunction(hipFunction_t *, hipModule_t, const char *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipModuleGetFunctionCount(unsigned int *, hipModule_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipModuleGetFunctionCount");
hipError_t gemstone_fault_hipModuleGetFunctionCount(unsigned int *, hipModule_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipModuleGetGlobal(hipDeviceptr_t *, size_t *, hipModule_t, const char *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipModuleGetGlobal");
hipError_t gemstone_fault_hipModuleGetGlobal(hipDeviceptr_t *, size_t *, hipModule_t, const char *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipModuleLaunchCooperativeKernel(hipFunction_t, unsigned int, unsigned int, unsigned int, unsigned int, unsigned int, unsigned int, unsigned int, hipStream_t, void **) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipModuleLaunchCooperativeKernel");
hipError_t gemstone_fault_hipModuleLaunchCooperativeKernel(hipFunction_t, unsigned int, unsigned int, unsigned int, unsigned int, unsigned int, unsigned int, unsigned int, hipStream_t, void **) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipModuleLaunchKernel(hipFunction_t, unsigned int, unsigned int, unsigned int, unsigned int, unsigned int, unsigned int, unsigned int, hipStream_t, void **, void **) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipModuleLaunchKernel");
hipError_t gemstone_fault_hipModuleLaunchKernel(hipFunction_t, unsigned int, unsigned int, unsigned int, unsigned int, unsigned int, unsigned int, unsigned int, hipStream_t, void **, void **) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipModuleLoad(hipModule_t *, const char *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipModuleLoad");
hipError_t gemstone_fault_hipModuleLoad(hipModule_t *, const char *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipModuleLoadData(hipModule_t *, const void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipModuleLoadData");
hipError_t gemstone_fault_hipModuleLoadData(hipModule_t *, const void *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipModuleLoadDataEx(hipModule_t *, const void *, unsigned int, hipJitOption *, void **) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipModuleLoadDataEx");
hipError_t gemstone_fault_hipModuleLoadDataEx(hipModule_t *, const void *, unsigned int, hipJitOption *, void **) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipModuleLoadFatBinary(hipModule_t *, const void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipModuleLoadFatBinary");
hipError_t gemstone_fault_hipModuleLoadFatBinary(hipModule_t *, const void *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipModuleOccupancyMaxActiveBlocksPerMultiprocessor(int *, hipFunction_t, int, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipModuleOccupancyMaxActiveBlocksPerMultiprocessor");
hipError_t gemstone_fault_hipModuleOccupancyMaxActiveBlocksPerMultiprocessor(int *, hipFunction_t, int, size_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipModuleOccupancyMaxPotentialBlockSize(int *, int *, hipFunction_t, size_t, int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipModuleOccupancyMaxPotentialBlockSize");
hipError_t gemstone_fault_hipModuleOccupancyMaxPotentialBlockSize(int *, int *, hipFunction_t, size_t, int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipModuleUnload(hipModule_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipModuleUnload");
hipError_t gemstone_fault_hipModuleUnload(hipModule_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipOccupancyMaxActiveBlocksPerMultiprocessor(int *, const void *, int, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipOccupancyMaxActiveBlocksPerMultiprocessor");
hipError_t gemstone_fault_hipOccupancyMaxActiveBlocksPerMultiprocessor(int *, const void *, int, size_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipOccupancyMaxActiveBlocksPerMultiprocessorWithFlags(int *, const void *, int, size_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipOccupancyMaxActiveBlocksPerMultiprocessorWithFlags");
hipError_t gemstone_fault_hipOccupancyMaxActiveBlocksPerMultiprocessorWithFlags(int *, const void *, int, size_t, unsigned int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipOccupancyMaxPotentialBlockSize(int *, int *, const void *, size_t, int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipOccupancyMaxPotentialBlockSize");
hipError_t gemstone_fault_hipOccupancyMaxPotentialBlockSize(int *, int *, const void *, size_t, int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipPeekAtLastError() __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipPeekAtLastError");
hipError_t gemstone_fault_hipPeekAtLastError() { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipPointerGetAttribute(void *, hipPointer_attribute, hipDeviceptr_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipPointerGetAttribute");
hipError_t gemstone_fault_hipPointerGetAttribute(void *, hipPointer_attribute, hipDeviceptr_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipPointerGetAttributes(hipPointerAttribute_t *, const void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipPointerGetAttributes");
hipError_t gemstone_fault_hipPointerGetAttributes(hipPointerAttribute_t *, const void *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipRuntimeGetVersion(int *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipRuntimeGetVersion");
hipError_t gemstone_fault_hipRuntimeGetVersion(int *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipSetDevice(int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipSetDevice");
hipError_t gemstone_fault_hipSetDevice(int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipSignalExternalSemaphoresAsync(const hipExternalSemaphore_t *, const hipExternalSemaphoreSignalParams *, unsigned int, hipStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipSignalExternalSemaphoresAsync");
hipError_t gemstone_fault_hipSignalExternalSemaphoresAsync(const hipExternalSemaphore_t *, const hipExternalSemaphoreSignalParams *, unsigned int, hipStream_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipStreamAddCallback(hipStream_t, hipStreamCallback_t, void *, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipStreamAddCallback");
hipError_t gemstone_fault_hipStreamAddCallback(hipStream_t, hipStreamCallback_t, void *, unsigned int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipStreamBeginCapture(hipStream_t, hipStreamCaptureMode) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipStreamBeginCapture");
hipError_t gemstone_fault_hipStreamBeginCapture(hipStream_t, hipStreamCaptureMode) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipStreamCreate(hipStream_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipStreamCreate");
hipError_t gemstone_fault_hipStreamCreate(hipStream_t *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipStreamCreateWithFlags(hipStream_t *, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipStreamCreateWithFlags");
hipError_t gemstone_fault_hipStreamCreateWithFlags(hipStream_t *, unsigned int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipStreamCreateWithPriority(hipStream_t *, unsigned int, int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipStreamCreateWithPriority");
hipError_t gemstone_fault_hipStreamCreateWithPriority(hipStream_t *, unsigned int, int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipStreamDestroy(hipStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipStreamDestroy");
hipError_t gemstone_fault_hipStreamDestroy(hipStream_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipStreamEndCapture(hipStream_t, hipGraph_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipStreamEndCapture");
hipError_t gemstone_fault_hipStreamEndCapture(hipStream_t, hipGraph_t *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipStreamGetAttribute(hipStream_t, hipLaunchAttributeID, hipLaunchAttributeValue *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipStreamGetAttribute");
hipError_t gemstone_fault_hipStreamGetAttribute(hipStream_t, hipLaunchAttributeID, hipLaunchAttributeValue *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipStreamGetCaptureInfo(hipStream_t, hipStreamCaptureStatus *, unsigned long long *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipStreamGetCaptureInfo");
hipError_t gemstone_fault_hipStreamGetCaptureInfo(hipStream_t, hipStreamCaptureStatus *, unsigned long long *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipStreamGetCaptureInfo_v2(hipStream_t, hipStreamCaptureStatus *, unsigned long long *, hipGraph_t *, const hipGraphNode_t **, size_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipStreamGetCaptureInfo_v2");
hipError_t gemstone_fault_hipStreamGetCaptureInfo_v2(hipStream_t, hipStreamCaptureStatus *, unsigned long long *, hipGraph_t *, const hipGraphNode_t **, size_t *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipStreamGetDevice(hipStream_t, hipDevice_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipStreamGetDevice");
hipError_t gemstone_fault_hipStreamGetDevice(hipStream_t, hipDevice_t *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipStreamGetFlags(hipStream_t, unsigned int *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipStreamGetFlags");
hipError_t gemstone_fault_hipStreamGetFlags(hipStream_t, unsigned int *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipStreamGetPriority(hipStream_t, int *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipStreamGetPriority");
hipError_t gemstone_fault_hipStreamGetPriority(hipStream_t, int *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipStreamIsCapturing(hipStream_t, hipStreamCaptureStatus *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipStreamIsCapturing");
hipError_t gemstone_fault_hipStreamIsCapturing(hipStream_t, hipStreamCaptureStatus *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipStreamQuery(hipStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipStreamQuery");
hipError_t gemstone_fault_hipStreamQuery(hipStream_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipStreamSetAttribute(hipStream_t, hipLaunchAttributeID, const hipLaunchAttributeValue *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipStreamSetAttribute");
hipError_t gemstone_fault_hipStreamSetAttribute(hipStream_t, hipLaunchAttributeID, const hipLaunchAttributeValue *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipStreamSynchronize(hipStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipStreamSynchronize");
hipError_t gemstone_fault_hipStreamSynchronize(hipStream_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipStreamUpdateCaptureDependencies(hipStream_t, hipGraphNode_t *, size_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipStreamUpdateCaptureDependencies");
hipError_t gemstone_fault_hipStreamUpdateCaptureDependencies(hipStream_t, hipGraphNode_t *, size_t, unsigned int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipStreamWaitEvent(hipStream_t, hipEvent_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipStreamWaitEvent");
hipError_t gemstone_fault_hipStreamWaitEvent(hipStream_t, hipEvent_t, unsigned int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipStreamWaitValue32(hipStream_t, void *, uint32_t, unsigned int, uint32_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipStreamWaitValue32");
hipError_t gemstone_fault_hipStreamWaitValue32(hipStream_t, void *, uint32_t, unsigned int, uint32_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipStreamWaitValue64(hipStream_t, void *, uint64_t, unsigned int, uint64_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipStreamWaitValue64");
hipError_t gemstone_fault_hipStreamWaitValue64(hipStream_t, void *, uint64_t, unsigned int, uint64_t) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipStreamWriteValue32(hipStream_t, void *, uint32_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipStreamWriteValue32");
hipError_t gemstone_fault_hipStreamWriteValue32(hipStream_t, void *, uint32_t, unsigned int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipStreamWriteValue64(hipStream_t, void *, uint64_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipStreamWriteValue64");
hipError_t gemstone_fault_hipStreamWriteValue64(hipStream_t, void *, uint64_t, unsigned int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipThreadExchangeStreamCaptureMode(hipStreamCaptureMode *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipThreadExchangeStreamCaptureMode");
hipError_t gemstone_fault_hipThreadExchangeStreamCaptureMode(hipStreamCaptureMode *) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipUserObjectCreate(hipUserObject_t *, void *, hipHostFn_t, unsigned int, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipUserObjectCreate");
hipError_t gemstone_fault_hipUserObjectCreate(hipUserObject_t *, void *, hipHostFn_t, unsigned int, unsigned int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipUserObjectRelease(hipUserObject_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipUserObjectRelease");
hipError_t gemstone_fault_hipUserObjectRelease(hipUserObject_t, unsigned int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipUserObjectRetain(hipUserObject_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipUserObjectRetain");
hipError_t gemstone_fault_hipUserObjectRetain(hipUserObject_t, unsigned int) { gemstone::fault::raise(); }
hipError_t gemstone_fault_hipWaitExternalSemaphoresAsync(const hipExternalSemaphore_t *, const hipExternalSemaphoreWaitParams *, unsigned int, hipStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "hipWaitExternalSemaphoresAsync");
hipError_t gemstone_fault_hipWaitExternalSemaphoresAsync(const hipExternalSemaphore_t *, const hipExternalSemaphoreWaitParams *, unsigned int, hipStream_t) { gemstone::fault::raise(); }
}
