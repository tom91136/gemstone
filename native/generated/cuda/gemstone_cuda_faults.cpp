/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#include <boundary_faults.hpp>

#define __CUDA_API_VERSION_INTERNAL 1
#include <cuda.h>
#include <cuda_runtime_api.h>

#ifndef GEMSTONE_FAULT_LABEL
#error "GEMSTONE_FAULT_LABEL selects the symbol prefix the faulting functions take"
#endif

extern "C" {
cudaError_t gemstone_cuda_record_error(cudaError_t status) noexcept { return status; }
cudaError_t gemstone_fault___cudaGetKernel(cudaKernel_t *, const void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "__cudaGetKernel");
cudaError_t gemstone_fault___cudaGetKernel(cudaKernel_t *, const void *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault___cudaLaunchKernel(cudaKernel_t, dim3, dim3, void **, size_t, cudaStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "__cudaLaunchKernel");
cudaError_t gemstone_fault___cudaLaunchKernel(cudaKernel_t, dim3, dim3, void **, size_t, cudaStream_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault___cudaPopCallConfiguration(dim3 *, dim3 *, size_t *, void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "__cudaPopCallConfiguration");
cudaError_t gemstone_fault___cudaPopCallConfiguration(dim3 *, dim3 *, size_t *, void *) { gemstone::fault::raise(); }
unsigned gemstone_fault___cudaPushCallConfiguration(dim3, dim3, size_t, CUstream_st *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "__cudaPushCallConfiguration");
unsigned gemstone_fault___cudaPushCallConfiguration(dim3, dim3, size_t, CUstream_st *) { gemstone::fault::raise(); }
void **gemstone_fault___cudaRegisterFatBinary(void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "__cudaRegisterFatBinary");
void **gemstone_fault___cudaRegisterFatBinary(void *) { gemstone::fault::raise(); }
void gemstone_fault___cudaRegisterFatBinaryEnd(void **) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "__cudaRegisterFatBinaryEnd");
void gemstone_fault___cudaRegisterFatBinaryEnd(void **) { gemstone::fault::raise(); }
void gemstone_fault___cudaRegisterFunction(void **, const char *, char *, const char *, int, uint3 *, uint3 *, dim3 *, dim3 *, int *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "__cudaRegisterFunction");
void gemstone_fault___cudaRegisterFunction(void **, const char *, char *, const char *, int, uint3 *, uint3 *, dim3 *, dim3 *, int *) { gemstone::fault::raise(); }
void gemstone_fault___cudaRegisterVar(void **, const char *, char *, const char *, int, size_t, int, int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "__cudaRegisterVar");
void gemstone_fault___cudaRegisterVar(void **, const char *, char *, const char *, int, size_t, int, int) { gemstone::fault::raise(); }
void gemstone_fault___cudaUnregisterFatBinary(void **) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "__cudaUnregisterFatBinary");
void gemstone_fault___cudaUnregisterFatBinary(void **) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuArray3DCreate(CUarray *, const CUDA_ARRAY3D_DESCRIPTOR_v1 *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuArray3DCreate");
CUresult gemstone_fault_cuArray3DCreate(CUarray *, const CUDA_ARRAY3D_DESCRIPTOR_v1 *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuArray3DCreate_v2(CUarray *, const CUDA_ARRAY3D_DESCRIPTOR *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuArray3DCreate_v2");
CUresult gemstone_fault_cuArray3DCreate_v2(CUarray *, const CUDA_ARRAY3D_DESCRIPTOR *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuArray3DGetDescriptor(CUDA_ARRAY3D_DESCRIPTOR_v1 *, CUarray) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuArray3DGetDescriptor");
CUresult gemstone_fault_cuArray3DGetDescriptor(CUDA_ARRAY3D_DESCRIPTOR_v1 *, CUarray) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuArray3DGetDescriptor_v2(CUDA_ARRAY3D_DESCRIPTOR *, CUarray) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuArray3DGetDescriptor_v2");
CUresult gemstone_fault_cuArray3DGetDescriptor_v2(CUDA_ARRAY3D_DESCRIPTOR *, CUarray) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuArrayCreate(CUarray *, const CUDA_ARRAY_DESCRIPTOR_v1 *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuArrayCreate");
CUresult gemstone_fault_cuArrayCreate(CUarray *, const CUDA_ARRAY_DESCRIPTOR_v1 *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuArrayCreate_v2(CUarray *, const CUDA_ARRAY_DESCRIPTOR *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuArrayCreate_v2");
CUresult gemstone_fault_cuArrayCreate_v2(CUarray *, const CUDA_ARRAY_DESCRIPTOR *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuArrayDestroy(CUarray) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuArrayDestroy");
CUresult gemstone_fault_cuArrayDestroy(CUarray) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuArrayGetDescriptor(CUDA_ARRAY_DESCRIPTOR_v1 *, CUarray) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuArrayGetDescriptor");
CUresult gemstone_fault_cuArrayGetDescriptor(CUDA_ARRAY_DESCRIPTOR_v1 *, CUarray) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuArrayGetDescriptor_v2(CUDA_ARRAY_DESCRIPTOR *, CUarray) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuArrayGetDescriptor_v2");
CUresult gemstone_fault_cuArrayGetDescriptor_v2(CUDA_ARRAY_DESCRIPTOR *, CUarray) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuCtxCreate_v2(CUcontext *, unsigned, CUdevice) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuCtxCreate_v2");
CUresult gemstone_fault_cuCtxCreate_v2(CUcontext *, unsigned, CUdevice) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuCtxCreate_v3(CUcontext *, CUexecAffinityParam *, int, unsigned, CUdevice) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuCtxCreate_v3");
CUresult gemstone_fault_cuCtxCreate_v3(CUcontext *, CUexecAffinityParam *, int, unsigned, CUdevice) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuCtxCreate_v4(CUcontext *, CUctxCreateParams *, unsigned int, CUdevice) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuCtxCreate_v4");
CUresult gemstone_fault_cuCtxCreate_v4(CUcontext *, CUctxCreateParams *, unsigned int, CUdevice) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuCtxDestroy_v2(CUcontext) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuCtxDestroy_v2");
CUresult gemstone_fault_cuCtxDestroy_v2(CUcontext) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuCtxDisablePeerAccess(CUcontext) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuCtxDisablePeerAccess");
CUresult gemstone_fault_cuCtxDisablePeerAccess(CUcontext) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuCtxEnablePeerAccess(CUcontext, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuCtxEnablePeerAccess");
CUresult gemstone_fault_cuCtxEnablePeerAccess(CUcontext, unsigned int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuCtxGetApiVersion(CUcontext, unsigned int *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuCtxGetApiVersion");
CUresult gemstone_fault_cuCtxGetApiVersion(CUcontext, unsigned int *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuCtxGetCacheConfig(CUfunc_cache *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuCtxGetCacheConfig");
CUresult gemstone_fault_cuCtxGetCacheConfig(CUfunc_cache *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuCtxGetCurrent(CUcontext *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuCtxGetCurrent");
CUresult gemstone_fault_cuCtxGetCurrent(CUcontext *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuCtxGetDevice(CUdevice *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuCtxGetDevice");
CUresult gemstone_fault_cuCtxGetDevice(CUdevice *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuCtxGetDevice_v2(CUdevice *, CUcontext) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuCtxGetDevice_v2");
CUresult gemstone_fault_cuCtxGetDevice_v2(CUdevice *, CUcontext) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuCtxGetFlags(unsigned int *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuCtxGetFlags");
CUresult gemstone_fault_cuCtxGetFlags(unsigned int *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuCtxGetId(CUcontext, unsigned long long *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuCtxGetId");
CUresult gemstone_fault_cuCtxGetId(CUcontext, unsigned long long *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuCtxGetLimit(size_t *, CUlimit) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuCtxGetLimit");
CUresult gemstone_fault_cuCtxGetLimit(size_t *, CUlimit) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuCtxGetSharedMemConfig(CUsharedconfig *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuCtxGetSharedMemConfig");
CUresult gemstone_fault_cuCtxGetSharedMemConfig(CUsharedconfig *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuCtxGetStreamPriorityRange(int *, int *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuCtxGetStreamPriorityRange");
CUresult gemstone_fault_cuCtxGetStreamPriorityRange(int *, int *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuCtxPopCurrent_v2(CUcontext *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuCtxPopCurrent_v2");
CUresult gemstone_fault_cuCtxPopCurrent_v2(CUcontext *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuCtxPushCurrent_v2(CUcontext) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuCtxPushCurrent_v2");
CUresult gemstone_fault_cuCtxPushCurrent_v2(CUcontext) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuCtxRecordEvent(CUcontext, CUevent) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuCtxRecordEvent");
CUresult gemstone_fault_cuCtxRecordEvent(CUcontext, CUevent) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuCtxResetPersistingL2Cache() __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuCtxResetPersistingL2Cache");
CUresult gemstone_fault_cuCtxResetPersistingL2Cache() { gemstone::fault::raise(); }
CUresult gemstone_fault_cuCtxSetCacheConfig(CUfunc_cache) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuCtxSetCacheConfig");
CUresult gemstone_fault_cuCtxSetCacheConfig(CUfunc_cache) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuCtxSetCurrent(CUcontext) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuCtxSetCurrent");
CUresult gemstone_fault_cuCtxSetCurrent(CUcontext) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuCtxSetLimit(CUlimit, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuCtxSetLimit");
CUresult gemstone_fault_cuCtxSetLimit(CUlimit, size_t) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuCtxSetSharedMemConfig(CUsharedconfig) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuCtxSetSharedMemConfig");
CUresult gemstone_fault_cuCtxSetSharedMemConfig(CUsharedconfig) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuCtxSynchronize() __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuCtxSynchronize");
CUresult gemstone_fault_cuCtxSynchronize() { gemstone::fault::raise(); }
CUresult gemstone_fault_cuCtxSynchronize_v2(CUcontext) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuCtxSynchronize_v2");
CUresult gemstone_fault_cuCtxSynchronize_v2(CUcontext) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuCtxWaitEvent(CUcontext, CUevent) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuCtxWaitEvent");
CUresult gemstone_fault_cuCtxWaitEvent(CUcontext, CUevent) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuDestroyExternalMemory(CUexternalMemory) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuDestroyExternalMemory");
CUresult gemstone_fault_cuDestroyExternalMemory(CUexternalMemory) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuDestroyExternalSemaphore(CUexternalSemaphore) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuDestroyExternalSemaphore");
CUresult gemstone_fault_cuDestroyExternalSemaphore(CUexternalSemaphore) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuDeviceCanAccessPeer(int *, CUdevice, CUdevice) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuDeviceCanAccessPeer");
CUresult gemstone_fault_cuDeviceCanAccessPeer(int *, CUdevice, CUdevice) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuDeviceComputeCapability(int *, int *, CUdevice) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuDeviceComputeCapability");
CUresult gemstone_fault_cuDeviceComputeCapability(int *, int *, CUdevice) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuDeviceGet(CUdevice *, int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuDeviceGet");
CUresult gemstone_fault_cuDeviceGet(CUdevice *, int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuDeviceGetAttribute(int *, CUdevice_attribute, CUdevice) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuDeviceGetAttribute");
CUresult gemstone_fault_cuDeviceGetAttribute(int *, CUdevice_attribute, CUdevice) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuDeviceGetByPCIBusId(CUdevice *, const char *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuDeviceGetByPCIBusId");
CUresult gemstone_fault_cuDeviceGetByPCIBusId(CUdevice *, const char *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuDeviceGetCount(int *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuDeviceGetCount");
CUresult gemstone_fault_cuDeviceGetCount(int *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuDeviceGetDefaultMemPool(CUmemoryPool *, CUdevice) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuDeviceGetDefaultMemPool");
CUresult gemstone_fault_cuDeviceGetDefaultMemPool(CUmemoryPool *, CUdevice) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuDeviceGetGraphMemAttribute(CUdevice, CUgraphMem_attribute, void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuDeviceGetGraphMemAttribute");
CUresult gemstone_fault_cuDeviceGetGraphMemAttribute(CUdevice, CUgraphMem_attribute, void *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuDeviceGetHostAtomicCapabilities(unsigned int *, const CUatomicOperation *, unsigned int, CUdevice) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuDeviceGetHostAtomicCapabilities");
CUresult gemstone_fault_cuDeviceGetHostAtomicCapabilities(unsigned int *, const CUatomicOperation *, unsigned int, CUdevice) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuDeviceGetLuid(char *, unsigned int *, CUdevice) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuDeviceGetLuid");
CUresult gemstone_fault_cuDeviceGetLuid(char *, unsigned int *, CUdevice) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuDeviceGetMemPool(CUmemoryPool *, CUdevice) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuDeviceGetMemPool");
CUresult gemstone_fault_cuDeviceGetMemPool(CUmemoryPool *, CUdevice) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuDeviceGetName(char *, int, CUdevice) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuDeviceGetName");
CUresult gemstone_fault_cuDeviceGetName(char *, int, CUdevice) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuDeviceGetP2PAtomicCapabilities(unsigned int *, const CUatomicOperation *, unsigned int, CUdevice, CUdevice) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuDeviceGetP2PAtomicCapabilities");
CUresult gemstone_fault_cuDeviceGetP2PAtomicCapabilities(unsigned int *, const CUatomicOperation *, unsigned int, CUdevice, CUdevice) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuDeviceGetP2PAttribute(int *, CUdevice_P2PAttribute, CUdevice, CUdevice) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuDeviceGetP2PAttribute");
CUresult gemstone_fault_cuDeviceGetP2PAttribute(int *, CUdevice_P2PAttribute, CUdevice, CUdevice) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuDeviceGetPCIBusId(char *, int, CUdevice) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuDeviceGetPCIBusId");
CUresult gemstone_fault_cuDeviceGetPCIBusId(char *, int, CUdevice) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuDeviceGetProperties(CUdevprop *, CUdevice) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuDeviceGetProperties");
CUresult gemstone_fault_cuDeviceGetProperties(CUdevprop *, CUdevice) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuDeviceGetTexture1DLinearMaxWidth(size_t *, CUarray_format, unsigned int, CUdevice) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuDeviceGetTexture1DLinearMaxWidth");
CUresult gemstone_fault_cuDeviceGetTexture1DLinearMaxWidth(size_t *, CUarray_format, unsigned int, CUdevice) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuDeviceGetUuid_v2(CUuuid *, CUdevice) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuDeviceGetUuid_v2");
CUresult gemstone_fault_cuDeviceGetUuid_v2(CUuuid *, CUdevice) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuDeviceGraphMemTrim(CUdevice) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuDeviceGraphMemTrim");
CUresult gemstone_fault_cuDeviceGraphMemTrim(CUdevice) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuDevicePrimaryCtxGetState(CUdevice, unsigned int *, int *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuDevicePrimaryCtxGetState");
CUresult gemstone_fault_cuDevicePrimaryCtxGetState(CUdevice, unsigned int *, int *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuDevicePrimaryCtxRelease_v2(CUdevice) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuDevicePrimaryCtxRelease_v2");
CUresult gemstone_fault_cuDevicePrimaryCtxRelease_v2(CUdevice) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuDevicePrimaryCtxReset_v2(CUdevice) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuDevicePrimaryCtxReset_v2");
CUresult gemstone_fault_cuDevicePrimaryCtxReset_v2(CUdevice) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuDevicePrimaryCtxRetain(CUcontext *, CUdevice) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuDevicePrimaryCtxRetain");
CUresult gemstone_fault_cuDevicePrimaryCtxRetain(CUcontext *, CUdevice) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuDevicePrimaryCtxSetFlags_v2(CUdevice, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuDevicePrimaryCtxSetFlags_v2");
CUresult gemstone_fault_cuDevicePrimaryCtxSetFlags_v2(CUdevice, unsigned int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuDeviceSetGraphMemAttribute(CUdevice, CUgraphMem_attribute, void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuDeviceSetGraphMemAttribute");
CUresult gemstone_fault_cuDeviceSetGraphMemAttribute(CUdevice, CUgraphMem_attribute, void *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuDeviceSetMemPool(CUdevice, CUmemoryPool) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuDeviceSetMemPool");
CUresult gemstone_fault_cuDeviceSetMemPool(CUdevice, CUmemoryPool) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuDeviceTotalMem(unsigned *, CUdevice) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuDeviceTotalMem");
CUresult gemstone_fault_cuDeviceTotalMem(unsigned *, CUdevice) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuDeviceTotalMem_v2(size_t *, CUdevice) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuDeviceTotalMem_v2");
CUresult gemstone_fault_cuDeviceTotalMem_v2(size_t *, CUdevice) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuDriverGetVersion(int *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuDriverGetVersion");
CUresult gemstone_fault_cuDriverGetVersion(int *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuEventCreate(CUevent *, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuEventCreate");
CUresult gemstone_fault_cuEventCreate(CUevent *, unsigned int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuEventDestroy_v2(CUevent) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuEventDestroy_v2");
CUresult gemstone_fault_cuEventDestroy_v2(CUevent) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuEventElapsedTime_v2(float *, CUevent, CUevent) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuEventElapsedTime_v2");
CUresult gemstone_fault_cuEventElapsedTime_v2(float *, CUevent, CUevent) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuEventQuery(CUevent) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuEventQuery");
CUresult gemstone_fault_cuEventQuery(CUevent) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuEventRecord(CUevent, CUstream) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuEventRecord");
CUresult gemstone_fault_cuEventRecord(CUevent, CUstream) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuEventRecordWithFlags(CUevent, CUstream, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuEventRecordWithFlags");
CUresult gemstone_fault_cuEventRecordWithFlags(CUevent, CUstream, unsigned int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuEventSynchronize(CUevent) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuEventSynchronize");
CUresult gemstone_fault_cuEventSynchronize(CUevent) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuExternalMemoryGetMappedBuffer(CUdeviceptr *, CUexternalMemory, const CUDA_EXTERNAL_MEMORY_BUFFER_DESC *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuExternalMemoryGetMappedBuffer");
CUresult gemstone_fault_cuExternalMemoryGetMappedBuffer(CUdeviceptr *, CUexternalMemory, const CUDA_EXTERNAL_MEMORY_BUFFER_DESC *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuExternalMemoryGetMappedMipmappedArray(CUmipmappedArray *, CUexternalMemory, const CUDA_EXTERNAL_MEMORY_MIPMAPPED_ARRAY_DESC *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuExternalMemoryGetMappedMipmappedArray");
CUresult gemstone_fault_cuExternalMemoryGetMappedMipmappedArray(CUmipmappedArray *, CUexternalMemory, const CUDA_EXTERNAL_MEMORY_MIPMAPPED_ARRAY_DESC *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuFlushGPUDirectRDMAWrites(CUflushGPUDirectRDMAWritesTarget, CUflushGPUDirectRDMAWritesScope) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuFlushGPUDirectRDMAWrites");
CUresult gemstone_fault_cuFlushGPUDirectRDMAWrites(CUflushGPUDirectRDMAWritesTarget, CUflushGPUDirectRDMAWritesScope) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuFuncGetAttribute(int *, CUfunction_attribute, CUfunction) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuFuncGetAttribute");
CUresult gemstone_fault_cuFuncGetAttribute(int *, CUfunction_attribute, CUfunction) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuFuncGetParamCount(CUfunction, size_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuFuncGetParamCount");
CUresult gemstone_fault_cuFuncGetParamCount(CUfunction, size_t *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuFuncGetParamInfo(CUfunction, size_t, size_t *, size_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuFuncGetParamInfo");
CUresult gemstone_fault_cuFuncGetParamInfo(CUfunction, size_t, size_t *, size_t *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuFuncSetAttribute(CUfunction, CUfunction_attribute, int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuFuncSetAttribute");
CUresult gemstone_fault_cuFuncSetAttribute(CUfunction, CUfunction_attribute, int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuFuncSetCacheConfig(CUfunction, CUfunc_cache) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuFuncSetCacheConfig");
CUresult gemstone_fault_cuFuncSetCacheConfig(CUfunction, CUfunc_cache) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuFuncSetSharedMemConfig(CUfunction, CUsharedconfig) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuFuncSetSharedMemConfig");
CUresult gemstone_fault_cuFuncSetSharedMemConfig(CUfunction, CUsharedconfig) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGetErrorName(CUresult, const char **) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGetErrorName");
CUresult gemstone_fault_cuGetErrorName(CUresult, const char **) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGetErrorString(CUresult, const char **) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGetErrorString");
CUresult gemstone_fault_cuGetErrorString(CUresult, const char **) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGetExportTable(const void **, const CUuuid *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGetExportTable");
CUresult gemstone_fault_cuGetExportTable(const void **, const CUuuid *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGetProcAddress(const char *, void **, int, cuuint64_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGetProcAddress");
CUresult gemstone_fault_cuGetProcAddress(const char *, void **, int, cuuint64_t) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGetProcAddress_v2(const char *, void **, int, cuuint64_t, CUdriverProcAddressQueryResult *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGetProcAddress_v2");
CUresult gemstone_fault_cuGetProcAddress_v2(const char *, void **, int, cuuint64_t, CUdriverProcAddressQueryResult *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphAddDependencies_v2(CUgraph, const CUgraphNode *, const CUgraphNode *, const CUgraphEdgeData *, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphAddDependencies_v2");
CUresult gemstone_fault_cuGraphAddDependencies_v2(CUgraph, const CUgraphNode *, const CUgraphNode *, const CUgraphEdgeData *, size_t) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphAddEmptyNode(CUgraphNode *, CUgraph, const CUgraphNode *, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphAddEmptyNode");
CUresult gemstone_fault_cuGraphAddEmptyNode(CUgraphNode *, CUgraph, const CUgraphNode *, size_t) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphAddHostNode(CUgraphNode *, CUgraph, const CUgraphNode *, size_t, const CUDA_HOST_NODE_PARAMS *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphAddHostNode");
CUresult gemstone_fault_cuGraphAddHostNode(CUgraphNode *, CUgraph, const CUgraphNode *, size_t, const CUDA_HOST_NODE_PARAMS *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphAddKernelNode(CUgraphNode *, CUgraph, const CUgraphNode *, size_t, const CUDA_KERNEL_NODE_PARAMS_v1 *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphAddKernelNode");
CUresult gemstone_fault_cuGraphAddKernelNode(CUgraphNode *, CUgraph, const CUgraphNode *, size_t, const CUDA_KERNEL_NODE_PARAMS_v1 *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphAddKernelNode_v2(CUgraphNode *, CUgraph, const CUgraphNode *, size_t, const CUDA_KERNEL_NODE_PARAMS *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphAddKernelNode_v2");
CUresult gemstone_fault_cuGraphAddKernelNode_v2(CUgraphNode *, CUgraph, const CUgraphNode *, size_t, const CUDA_KERNEL_NODE_PARAMS *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphAddMemAllocNode(CUgraphNode *, CUgraph, const CUgraphNode *, size_t, CUDA_MEM_ALLOC_NODE_PARAMS *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphAddMemAllocNode");
CUresult gemstone_fault_cuGraphAddMemAllocNode(CUgraphNode *, CUgraph, const CUgraphNode *, size_t, CUDA_MEM_ALLOC_NODE_PARAMS *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphAddMemFreeNode(CUgraphNode *, CUgraph, const CUgraphNode *, size_t, CUdeviceptr) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphAddMemFreeNode");
CUresult gemstone_fault_cuGraphAddMemFreeNode(CUgraphNode *, CUgraph, const CUgraphNode *, size_t, CUdeviceptr) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphAddMemcpyNode(CUgraphNode *, CUgraph, const CUgraphNode *, size_t, const CUDA_MEMCPY3D *, CUcontext) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphAddMemcpyNode");
CUresult gemstone_fault_cuGraphAddMemcpyNode(CUgraphNode *, CUgraph, const CUgraphNode *, size_t, const CUDA_MEMCPY3D *, CUcontext) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphAddMemsetNode(CUgraphNode *, CUgraph, const CUgraphNode *, size_t, const CUDA_MEMSET_NODE_PARAMS *, CUcontext) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphAddMemsetNode");
CUresult gemstone_fault_cuGraphAddMemsetNode(CUgraphNode *, CUgraph, const CUgraphNode *, size_t, const CUDA_MEMSET_NODE_PARAMS *, CUcontext) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphAddNode_v2(CUgraphNode *, CUgraph, const CUgraphNode *, const CUgraphEdgeData *, size_t, CUgraphNodeParams *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphAddNode_v2");
CUresult gemstone_fault_cuGraphAddNode_v2(CUgraphNode *, CUgraph, const CUgraphNode *, const CUgraphEdgeData *, size_t, CUgraphNodeParams *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphClone(CUgraph *, CUgraph) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphClone");
CUresult gemstone_fault_cuGraphClone(CUgraph *, CUgraph) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphConditionalHandleCreate(CUgraphConditionalHandle *, CUgraph, CUcontext, unsigned int, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphConditionalHandleCreate");
CUresult gemstone_fault_cuGraphConditionalHandleCreate(CUgraphConditionalHandle *, CUgraph, CUcontext, unsigned int, unsigned int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphCreate(CUgraph *, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphCreate");
CUresult gemstone_fault_cuGraphCreate(CUgraph *, unsigned int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphDebugDotPrint(CUgraph, const char *, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphDebugDotPrint");
CUresult gemstone_fault_cuGraphDebugDotPrint(CUgraph, const char *, unsigned int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphDestroy(CUgraph) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphDestroy");
CUresult gemstone_fault_cuGraphDestroy(CUgraph) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphExecDestroy(CUgraphExec) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphExecDestroy");
CUresult gemstone_fault_cuGraphExecDestroy(CUgraphExec) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphExecGetFlags(CUgraphExec, cuuint64_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphExecGetFlags");
CUresult gemstone_fault_cuGraphExecGetFlags(CUgraphExec, cuuint64_t *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphExecKernelNodeSetParams(CUgraphExec, CUgraphNode, const CUDA_KERNEL_NODE_PARAMS_v1 *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphExecKernelNodeSetParams");
CUresult gemstone_fault_cuGraphExecKernelNodeSetParams(CUgraphExec, CUgraphNode, const CUDA_KERNEL_NODE_PARAMS_v1 *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphExecKernelNodeSetParams_v2(CUgraphExec, CUgraphNode, const CUDA_KERNEL_NODE_PARAMS *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphExecKernelNodeSetParams_v2");
CUresult gemstone_fault_cuGraphExecKernelNodeSetParams_v2(CUgraphExec, CUgraphNode, const CUDA_KERNEL_NODE_PARAMS *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphExecUpdate(CUgraphExec, CUgraph, CUgraphNode *, CUgraphExecUpdateResult *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphExecUpdate");
CUresult gemstone_fault_cuGraphExecUpdate(CUgraphExec, CUgraph, CUgraphNode *, CUgraphExecUpdateResult *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphExecUpdate_v2(CUgraphExec, CUgraph, CUgraphExecUpdateResultInfo *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphExecUpdate_v2");
CUresult gemstone_fault_cuGraphExecUpdate_v2(CUgraphExec, CUgraph, CUgraphExecUpdateResultInfo *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphGetNodes(CUgraph, CUgraphNode *, size_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphGetNodes");
CUresult gemstone_fault_cuGraphGetNodes(CUgraph, CUgraphNode *, size_t *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphGetRootNodes(CUgraph, CUgraphNode *, size_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphGetRootNodes");
CUresult gemstone_fault_cuGraphGetRootNodes(CUgraph, CUgraphNode *, size_t *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphInstantiate(CUgraphExec *, CUgraph, CUgraphNode *, char *, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphInstantiate");
CUresult gemstone_fault_cuGraphInstantiate(CUgraphExec *, CUgraph, CUgraphNode *, char *, size_t) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphInstantiateWithFlags(CUgraphExec *, CUgraph, unsigned long long) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphInstantiateWithFlags");
CUresult gemstone_fault_cuGraphInstantiateWithFlags(CUgraphExec *, CUgraph, unsigned long long) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphInstantiateWithParams(CUgraphExec *, CUgraph, CUDA_GRAPH_INSTANTIATE_PARAMS *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphInstantiateWithParams");
CUresult gemstone_fault_cuGraphInstantiateWithParams(CUgraphExec *, CUgraph, CUDA_GRAPH_INSTANTIATE_PARAMS *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphInstantiate_v2(CUgraphExec *, CUgraph, CUgraphNode *, char *, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphInstantiate_v2");
CUresult gemstone_fault_cuGraphInstantiate_v2(CUgraphExec *, CUgraph, CUgraphNode *, char *, size_t) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphKernelNodeGetParams_v2(CUgraphNode, CUDA_KERNEL_NODE_PARAMS *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphKernelNodeGetParams_v2");
CUresult gemstone_fault_cuGraphKernelNodeGetParams_v2(CUgraphNode, CUDA_KERNEL_NODE_PARAMS *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphLaunch(CUgraphExec, CUstream) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphLaunch");
CUresult gemstone_fault_cuGraphLaunch(CUgraphExec, CUstream) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphMemAllocNodeGetParams(CUgraphNode, CUDA_MEM_ALLOC_NODE_PARAMS *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphMemAllocNodeGetParams");
CUresult gemstone_fault_cuGraphMemAllocNodeGetParams(CUgraphNode, CUDA_MEM_ALLOC_NODE_PARAMS *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphMemFreeNodeGetParams(CUgraphNode, CUdeviceptr *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphMemFreeNodeGetParams");
CUresult gemstone_fault_cuGraphMemFreeNodeGetParams(CUgraphNode, CUdeviceptr *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphNodeGetDependencies_v2(CUgraphNode, CUgraphNode *, CUgraphEdgeData *, size_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphNodeGetDependencies_v2");
CUresult gemstone_fault_cuGraphNodeGetDependencies_v2(CUgraphNode, CUgraphNode *, CUgraphEdgeData *, size_t *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphNodeGetParams(CUgraphNode, CUgraphNodeParams *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphNodeGetParams");
CUresult gemstone_fault_cuGraphNodeGetParams(CUgraphNode, CUgraphNodeParams *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphNodeGetType(CUgraphNode, CUgraphNodeType *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphNodeGetType");
CUresult gemstone_fault_cuGraphNodeGetType(CUgraphNode, CUgraphNodeType *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphRetainUserObject(CUgraph, CUuserObject, unsigned int, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphRetainUserObject");
CUresult gemstone_fault_cuGraphRetainUserObject(CUgraph, CUuserObject, unsigned int, unsigned int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuGraphUpload(CUgraphExec, CUstream) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuGraphUpload");
CUresult gemstone_fault_cuGraphUpload(CUgraphExec, CUstream) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuImportExternalMemory(CUexternalMemory *, const CUDA_EXTERNAL_MEMORY_HANDLE_DESC *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuImportExternalMemory");
CUresult gemstone_fault_cuImportExternalMemory(CUexternalMemory *, const CUDA_EXTERNAL_MEMORY_HANDLE_DESC *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuImportExternalSemaphore(CUexternalSemaphore *, const CUDA_EXTERNAL_SEMAPHORE_HANDLE_DESC *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuImportExternalSemaphore");
CUresult gemstone_fault_cuImportExternalSemaphore(CUexternalSemaphore *, const CUDA_EXTERNAL_SEMAPHORE_HANDLE_DESC *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuInit(unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuInit");
CUresult gemstone_fault_cuInit(unsigned int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuIpcCloseMemHandle(CUdeviceptr) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuIpcCloseMemHandle");
CUresult gemstone_fault_cuIpcCloseMemHandle(CUdeviceptr) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuIpcGetMemHandle(CUipcMemHandle *, CUdeviceptr) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuIpcGetMemHandle");
CUresult gemstone_fault_cuIpcGetMemHandle(CUipcMemHandle *, CUdeviceptr) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuIpcOpenMemHandle_v2(CUdeviceptr *, CUipcMemHandle, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuIpcOpenMemHandle_v2");
CUresult gemstone_fault_cuIpcOpenMemHandle_v2(CUdeviceptr *, CUipcMemHandle, unsigned int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuKernelGetAttribute(int *, CUfunction_attribute, CUkernel, CUdevice) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuKernelGetAttribute");
CUresult gemstone_fault_cuKernelGetAttribute(int *, CUfunction_attribute, CUkernel, CUdevice) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuKernelGetFunction(CUfunction *, CUkernel) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuKernelGetFunction");
CUresult gemstone_fault_cuKernelGetFunction(CUfunction *, CUkernel) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuKernelSetAttribute(CUfunction_attribute, int, CUkernel, CUdevice) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuKernelSetAttribute");
CUresult gemstone_fault_cuKernelSetAttribute(CUfunction_attribute, int, CUkernel, CUdevice) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuKernelSetCacheConfig(CUkernel, CUfunc_cache, CUdevice) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuKernelSetCacheConfig");
CUresult gemstone_fault_cuKernelSetCacheConfig(CUkernel, CUfunc_cache, CUdevice) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuLaunchCooperativeKernel(CUfunction, unsigned int, unsigned int, unsigned int, unsigned int, unsigned int, unsigned int, unsigned int, CUstream, void **) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuLaunchCooperativeKernel");
CUresult gemstone_fault_cuLaunchCooperativeKernel(CUfunction, unsigned int, unsigned int, unsigned int, unsigned int, unsigned int, unsigned int, unsigned int, CUstream, void **) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuLaunchHostFunc(CUstream, CUhostFn, void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuLaunchHostFunc");
CUresult gemstone_fault_cuLaunchHostFunc(CUstream, CUhostFn, void *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuLaunchHostFunc_v2(CUstream, CUhostFn, void *, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuLaunchHostFunc_v2");
CUresult gemstone_fault_cuLaunchHostFunc_v2(CUstream, CUhostFn, void *, unsigned int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuLaunchKernel(CUfunction, unsigned int, unsigned int, unsigned int, unsigned int, unsigned int, unsigned int, unsigned int, CUstream, void **, void **) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuLaunchKernel");
CUresult gemstone_fault_cuLaunchKernel(CUfunction, unsigned int, unsigned int, unsigned int, unsigned int, unsigned int, unsigned int, unsigned int, CUstream, void **, void **) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuLaunchKernelEx(const CUlaunchConfig *, CUfunction, void **, void **) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuLaunchKernelEx");
CUresult gemstone_fault_cuLaunchKernelEx(const CUlaunchConfig *, CUfunction, void **, void **) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuLaunchKernel_ptsz(CUfunction, unsigned int, unsigned int, unsigned int, unsigned int, unsigned int, unsigned int, unsigned int, CUstream, void **, void **) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuLaunchKernel_ptsz");
CUresult gemstone_fault_cuLaunchKernel_ptsz(CUfunction, unsigned int, unsigned int, unsigned int, unsigned int, unsigned int, unsigned int, unsigned int, CUstream, void **, void **) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuLibraryGetGlobal(CUdeviceptr *, size_t *, CUlibrary, const char *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuLibraryGetGlobal");
CUresult gemstone_fault_cuLibraryGetGlobal(CUdeviceptr *, size_t *, CUlibrary, const char *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuLibraryGetKernel(CUkernel *, CUlibrary, const char *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuLibraryGetKernel");
CUresult gemstone_fault_cuLibraryGetKernel(CUkernel *, CUlibrary, const char *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuLibraryGetManaged(CUdeviceptr *, size_t *, CUlibrary, const char *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuLibraryGetManaged");
CUresult gemstone_fault_cuLibraryGetManaged(CUdeviceptr *, size_t *, CUlibrary, const char *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuLibraryGetModule(CUmodule *, CUlibrary) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuLibraryGetModule");
CUresult gemstone_fault_cuLibraryGetModule(CUmodule *, CUlibrary) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuLibraryLoadData(CUlibrary *, const void *, CUjit_option *, void **, unsigned int, CUlibraryOption *, void **, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuLibraryLoadData");
CUresult gemstone_fault_cuLibraryLoadData(CUlibrary *, const void *, CUjit_option *, void **, unsigned int, CUlibraryOption *, void **, unsigned int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuLibraryUnload(CUlibrary) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuLibraryUnload");
CUresult gemstone_fault_cuLibraryUnload(CUlibrary) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuLinkAddData_v2(CUlinkState, CUjitInputType, void *, size_t, const char *, unsigned int, CUjit_option *, void **) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuLinkAddData_v2");
CUresult gemstone_fault_cuLinkAddData_v2(CUlinkState, CUjitInputType, void *, size_t, const char *, unsigned int, CUjit_option *, void **) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuLinkAddFile_v2(CUlinkState, CUjitInputType, const char *, unsigned int, CUjit_option *, void **) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuLinkAddFile_v2");
CUresult gemstone_fault_cuLinkAddFile_v2(CUlinkState, CUjitInputType, const char *, unsigned int, CUjit_option *, void **) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuLinkComplete(CUlinkState, void **, size_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuLinkComplete");
CUresult gemstone_fault_cuLinkComplete(CUlinkState, void **, size_t *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuLinkCreate_v2(unsigned int, CUjit_option *, void **, CUlinkState *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuLinkCreate_v2");
CUresult gemstone_fault_cuLinkCreate_v2(unsigned int, CUjit_option *, void **, CUlinkState *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuLinkDestroy(CUlinkState) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuLinkDestroy");
CUresult gemstone_fault_cuLinkDestroy(CUlinkState) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuLogsCurrent(CUlogIterator *, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuLogsCurrent");
CUresult gemstone_fault_cuLogsCurrent(CUlogIterator *, unsigned int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuLogsDumpToMemory(CUlogIterator *, char *, size_t *, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuLogsDumpToMemory");
CUresult gemstone_fault_cuLogsDumpToMemory(CUlogIterator *, char *, size_t *, unsigned int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuLogsRegisterCallback(CUlogsCallback, void *, CUlogsCallbackHandle *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuLogsRegisterCallback");
CUresult gemstone_fault_cuLogsRegisterCallback(CUlogsCallback, void *, CUlogsCallbackHandle *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuLogsUnregisterCallback(CUlogsCallbackHandle) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuLogsUnregisterCallback");
CUresult gemstone_fault_cuLogsUnregisterCallback(CUlogsCallbackHandle) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemAddressFree(CUdeviceptr, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemAddressFree");
CUresult gemstone_fault_cuMemAddressFree(CUdeviceptr, size_t) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemAddressReserve(CUdeviceptr *, size_t, size_t, CUdeviceptr, unsigned long long) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemAddressReserve");
CUresult gemstone_fault_cuMemAddressReserve(CUdeviceptr *, size_t, size_t, CUdeviceptr, unsigned long long) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemAdvise(CUdeviceptr, size_t, CUmem_advise, CUdevice) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemAdvise");
CUresult gemstone_fault_cuMemAdvise(CUdeviceptr, size_t, CUmem_advise, CUdevice) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemAdvise_v2(CUdeviceptr, size_t, CUmem_advise, CUmemLocation) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemAdvise_v2");
CUresult gemstone_fault_cuMemAdvise_v2(CUdeviceptr, size_t, CUmem_advise, CUmemLocation) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemAllocAsync(CUdeviceptr *, size_t, CUstream) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemAllocAsync");
CUresult gemstone_fault_cuMemAllocAsync(CUdeviceptr *, size_t, CUstream) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemAllocFromPoolAsync(CUdeviceptr *, size_t, CUmemoryPool, CUstream) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemAllocFromPoolAsync");
CUresult gemstone_fault_cuMemAllocFromPoolAsync(CUdeviceptr *, size_t, CUmemoryPool, CUstream) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemAllocHost(void **, unsigned) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemAllocHost");
CUresult gemstone_fault_cuMemAllocHost(void **, unsigned) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemAllocHost_v2(void **, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemAllocHost_v2");
CUresult gemstone_fault_cuMemAllocHost_v2(void **, size_t) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemAllocManaged(CUdeviceptr *, size_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemAllocManaged");
CUresult gemstone_fault_cuMemAllocManaged(CUdeviceptr *, size_t, unsigned int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemAllocPitch_v2(CUdeviceptr *, size_t *, size_t, size_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemAllocPitch_v2");
CUresult gemstone_fault_cuMemAllocPitch_v2(CUdeviceptr *, size_t *, size_t, size_t, unsigned int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemAlloc_v2(CUdeviceptr *, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemAlloc_v2");
CUresult gemstone_fault_cuMemAlloc_v2(CUdeviceptr *, size_t) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemCreate(CUmemGenericAllocationHandle *, size_t, const CUmemAllocationProp *, unsigned long long) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemCreate");
CUresult gemstone_fault_cuMemCreate(CUmemGenericAllocationHandle *, size_t, const CUmemAllocationProp *, unsigned long long) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemExportToShareableHandle(void *, CUmemGenericAllocationHandle, CUmemAllocationHandleType, unsigned long long) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemExportToShareableHandle");
CUresult gemstone_fault_cuMemExportToShareableHandle(void *, CUmemGenericAllocationHandle, CUmemAllocationHandleType, unsigned long long) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemFreeAsync(CUdeviceptr, CUstream) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemFreeAsync");
CUresult gemstone_fault_cuMemFreeAsync(CUdeviceptr, CUstream) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemFreeHost(void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemFreeHost");
CUresult gemstone_fault_cuMemFreeHost(void *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemFree_v2(CUdeviceptr) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemFree_v2");
CUresult gemstone_fault_cuMemFree_v2(CUdeviceptr) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemGetAccess(unsigned long long *, const CUmemLocation *, CUdeviceptr) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemGetAccess");
CUresult gemstone_fault_cuMemGetAccess(unsigned long long *, const CUmemLocation *, CUdeviceptr) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemGetAddressRange_v2(CUdeviceptr *, size_t *, CUdeviceptr) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemGetAddressRange_v2");
CUresult gemstone_fault_cuMemGetAddressRange_v2(CUdeviceptr *, size_t *, CUdeviceptr) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemGetAllocationGranularity(size_t *, const CUmemAllocationProp *, CUmemAllocationGranularity_flags) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemGetAllocationGranularity");
CUresult gemstone_fault_cuMemGetAllocationGranularity(size_t *, const CUmemAllocationProp *, CUmemAllocationGranularity_flags) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemGetAllocationPropertiesFromHandle(CUmemAllocationProp *, CUmemGenericAllocationHandle) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemGetAllocationPropertiesFromHandle");
CUresult gemstone_fault_cuMemGetAllocationPropertiesFromHandle(CUmemAllocationProp *, CUmemGenericAllocationHandle) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemGetDefaultMemPool(CUmemoryPool *, CUmemLocation *, CUmemAllocationType) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemGetDefaultMemPool");
CUresult gemstone_fault_cuMemGetDefaultMemPool(CUmemoryPool *, CUmemLocation *, CUmemAllocationType) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemGetInfo(unsigned int *, unsigned int *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemGetInfo");
CUresult gemstone_fault_cuMemGetInfo(unsigned int *, unsigned int *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemGetInfo_v2(size_t *, size_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemGetInfo_v2");
CUresult gemstone_fault_cuMemGetInfo_v2(size_t *, size_t *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemHostAlloc(void **, size_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemHostAlloc");
CUresult gemstone_fault_cuMemHostAlloc(void **, size_t, unsigned int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemHostGetDevicePointer_v2(CUdeviceptr *, void *, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemHostGetDevicePointer_v2");
CUresult gemstone_fault_cuMemHostGetDevicePointer_v2(CUdeviceptr *, void *, unsigned int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemHostGetFlags(unsigned int *, void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemHostGetFlags");
CUresult gemstone_fault_cuMemHostGetFlags(unsigned int *, void *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemHostRegister_v2(void *, size_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemHostRegister_v2");
CUresult gemstone_fault_cuMemHostRegister_v2(void *, size_t, unsigned int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemHostUnregister(void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemHostUnregister");
CUresult gemstone_fault_cuMemHostUnregister(void *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemImportFromShareableHandle(CUmemGenericAllocationHandle *, void *, CUmemAllocationHandleType) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemImportFromShareableHandle");
CUresult gemstone_fault_cuMemImportFromShareableHandle(CUmemGenericAllocationHandle *, void *, CUmemAllocationHandleType) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemMap(CUdeviceptr, size_t, size_t, CUmemGenericAllocationHandle, unsigned long long) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemMap");
CUresult gemstone_fault_cuMemMap(CUdeviceptr, size_t, size_t, CUmemGenericAllocationHandle, unsigned long long) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemPoolCreate(CUmemoryPool *, const CUmemPoolProps *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemPoolCreate");
CUresult gemstone_fault_cuMemPoolCreate(CUmemoryPool *, const CUmemPoolProps *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemPoolDestroy(CUmemoryPool) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemPoolDestroy");
CUresult gemstone_fault_cuMemPoolDestroy(CUmemoryPool) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemPoolExportPointer(CUmemPoolPtrExportData *, CUdeviceptr) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemPoolExportPointer");
CUresult gemstone_fault_cuMemPoolExportPointer(CUmemPoolPtrExportData *, CUdeviceptr) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemPoolExportToShareableHandle(void *, CUmemoryPool, CUmemAllocationHandleType, unsigned long long) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemPoolExportToShareableHandle");
CUresult gemstone_fault_cuMemPoolExportToShareableHandle(void *, CUmemoryPool, CUmemAllocationHandleType, unsigned long long) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemPoolGetAccess(CUmemAccess_flags *, CUmemoryPool, CUmemLocation *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemPoolGetAccess");
CUresult gemstone_fault_cuMemPoolGetAccess(CUmemAccess_flags *, CUmemoryPool, CUmemLocation *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemPoolGetAttribute(CUmemoryPool, CUmemPool_attribute, void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemPoolGetAttribute");
CUresult gemstone_fault_cuMemPoolGetAttribute(CUmemoryPool, CUmemPool_attribute, void *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemPoolImportFromShareableHandle(CUmemoryPool *, void *, CUmemAllocationHandleType, unsigned long long) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemPoolImportFromShareableHandle");
CUresult gemstone_fault_cuMemPoolImportFromShareableHandle(CUmemoryPool *, void *, CUmemAllocationHandleType, unsigned long long) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemPoolImportPointer(CUdeviceptr *, CUmemoryPool, CUmemPoolPtrExportData *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemPoolImportPointer");
CUresult gemstone_fault_cuMemPoolImportPointer(CUdeviceptr *, CUmemoryPool, CUmemPoolPtrExportData *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemPoolSetAccess(CUmemoryPool, const CUmemAccessDesc *, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemPoolSetAccess");
CUresult gemstone_fault_cuMemPoolSetAccess(CUmemoryPool, const CUmemAccessDesc *, size_t) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemPoolSetAttribute(CUmemoryPool, CUmemPool_attribute, void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemPoolSetAttribute");
CUresult gemstone_fault_cuMemPoolSetAttribute(CUmemoryPool, CUmemPool_attribute, void *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemPoolTrimTo(CUmemoryPool, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemPoolTrimTo");
CUresult gemstone_fault_cuMemPoolTrimTo(CUmemoryPool, size_t) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemPrefetchAsync(CUdeviceptr, size_t, CUdevice, CUstream) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemPrefetchAsync");
CUresult gemstone_fault_cuMemPrefetchAsync(CUdeviceptr, size_t, CUdevice, CUstream) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemPrefetchAsync_v2(CUdeviceptr, size_t, CUmemLocation, unsigned int, CUstream) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemPrefetchAsync_v2");
CUresult gemstone_fault_cuMemPrefetchAsync_v2(CUdeviceptr, size_t, CUmemLocation, unsigned int, CUstream) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemRelease(CUmemGenericAllocationHandle) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemRelease");
CUresult gemstone_fault_cuMemRelease(CUmemGenericAllocationHandle) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemRetainAllocationHandle(CUmemGenericAllocationHandle *, void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemRetainAllocationHandle");
CUresult gemstone_fault_cuMemRetainAllocationHandle(CUmemGenericAllocationHandle *, void *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemSetAccess(CUdeviceptr, size_t, const CUmemAccessDesc *, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemSetAccess");
CUresult gemstone_fault_cuMemSetAccess(CUdeviceptr, size_t, const CUmemAccessDesc *, size_t) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemSetMemPool(CUmemLocation *, CUmemAllocationType, CUmemoryPool) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemSetMemPool");
CUresult gemstone_fault_cuMemSetMemPool(CUmemLocation *, CUmemAllocationType, CUmemoryPool) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemUnmap(CUdeviceptr, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemUnmap");
CUresult gemstone_fault_cuMemUnmap(CUdeviceptr, size_t) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemcpy(CUdeviceptr, CUdeviceptr, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemcpy");
CUresult gemstone_fault_cuMemcpy(CUdeviceptr, CUdeviceptr, size_t) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemcpy2D(const CUDA_MEMCPY2D_v1 *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemcpy2D");
CUresult gemstone_fault_cuMemcpy2D(const CUDA_MEMCPY2D_v1 *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemcpy2DAsync(const CUDA_MEMCPY2D_v1 *, CUstream) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemcpy2DAsync");
CUresult gemstone_fault_cuMemcpy2DAsync(const CUDA_MEMCPY2D_v1 *, CUstream) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemcpy2DAsync_v2(const CUDA_MEMCPY2D *, CUstream) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemcpy2DAsync_v2");
CUresult gemstone_fault_cuMemcpy2DAsync_v2(const CUDA_MEMCPY2D *, CUstream) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemcpy2D_v2(const CUDA_MEMCPY2D *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemcpy2D_v2");
CUresult gemstone_fault_cuMemcpy2D_v2(const CUDA_MEMCPY2D *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemcpy3D(const CUDA_MEMCPY3D_v1 *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemcpy3D");
CUresult gemstone_fault_cuMemcpy3D(const CUDA_MEMCPY3D_v1 *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemcpy3DAsync(const CUDA_MEMCPY3D_v1 *, CUstream) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemcpy3DAsync");
CUresult gemstone_fault_cuMemcpy3DAsync(const CUDA_MEMCPY3D_v1 *, CUstream) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemcpy3DAsync_v2(const CUDA_MEMCPY3D *, CUstream) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemcpy3DAsync_v2");
CUresult gemstone_fault_cuMemcpy3DAsync_v2(const CUDA_MEMCPY3D *, CUstream) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemcpy3D_v2(const CUDA_MEMCPY3D *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemcpy3D_v2");
CUresult gemstone_fault_cuMemcpy3D_v2(const CUDA_MEMCPY3D *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemcpyAsync(CUdeviceptr, CUdeviceptr, size_t, CUstream) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemcpyAsync");
CUresult gemstone_fault_cuMemcpyAsync(CUdeviceptr, CUdeviceptr, size_t, CUstream) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemcpyAtoHAsync_v2(void *, CUarray, size_t, size_t, CUstream) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemcpyAtoHAsync_v2");
CUresult gemstone_fault_cuMemcpyAtoHAsync_v2(void *, CUarray, size_t, size_t, CUstream) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemcpyAtoH_v2(void *, CUarray, size_t, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemcpyAtoH_v2");
CUresult gemstone_fault_cuMemcpyAtoH_v2(void *, CUarray, size_t, size_t) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemcpyDtoDAsync_v2(CUdeviceptr, CUdeviceptr, size_t, CUstream) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemcpyDtoDAsync_v2");
CUresult gemstone_fault_cuMemcpyDtoDAsync_v2(CUdeviceptr, CUdeviceptr, size_t, CUstream) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemcpyDtoD_v2(CUdeviceptr, CUdeviceptr, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemcpyDtoD_v2");
CUresult gemstone_fault_cuMemcpyDtoD_v2(CUdeviceptr, CUdeviceptr, size_t) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemcpyDtoHAsync_v2(void *, CUdeviceptr, size_t, CUstream) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemcpyDtoHAsync_v2");
CUresult gemstone_fault_cuMemcpyDtoHAsync_v2(void *, CUdeviceptr, size_t, CUstream) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemcpyDtoH_v2(void *, CUdeviceptr, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemcpyDtoH_v2");
CUresult gemstone_fault_cuMemcpyDtoH_v2(void *, CUdeviceptr, size_t) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemcpyHtoAAsync_v2(CUarray, size_t, const void *, size_t, CUstream) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemcpyHtoAAsync_v2");
CUresult gemstone_fault_cuMemcpyHtoAAsync_v2(CUarray, size_t, const void *, size_t, CUstream) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemcpyHtoA_v2(CUarray, size_t, const void *, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemcpyHtoA_v2");
CUresult gemstone_fault_cuMemcpyHtoA_v2(CUarray, size_t, const void *, size_t) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemcpyHtoDAsync_v2(CUdeviceptr, const void *, size_t, CUstream) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemcpyHtoDAsync_v2");
CUresult gemstone_fault_cuMemcpyHtoDAsync_v2(CUdeviceptr, const void *, size_t, CUstream) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemcpyHtoD_v2(CUdeviceptr, const void *, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemcpyHtoD_v2");
CUresult gemstone_fault_cuMemcpyHtoD_v2(CUdeviceptr, const void *, size_t) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemcpyPeer(CUdeviceptr, CUcontext, CUdeviceptr, CUcontext, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemcpyPeer");
CUresult gemstone_fault_cuMemcpyPeer(CUdeviceptr, CUcontext, CUdeviceptr, CUcontext, size_t) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemcpyPeerAsync(CUdeviceptr, CUcontext, CUdeviceptr, CUcontext, size_t, CUstream) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemcpyPeerAsync");
CUresult gemstone_fault_cuMemcpyPeerAsync(CUdeviceptr, CUcontext, CUdeviceptr, CUcontext, size_t, CUstream) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemsetD16Async(CUdeviceptr, unsigned short, size_t, CUstream) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemsetD16Async");
CUresult gemstone_fault_cuMemsetD16Async(CUdeviceptr, unsigned short, size_t, CUstream) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemsetD16_v2(CUdeviceptr, unsigned short, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemsetD16_v2");
CUresult gemstone_fault_cuMemsetD16_v2(CUdeviceptr, unsigned short, size_t) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemsetD2D16Async(CUdeviceptr, size_t, unsigned short, size_t, size_t, CUstream) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemsetD2D16Async");
CUresult gemstone_fault_cuMemsetD2D16Async(CUdeviceptr, size_t, unsigned short, size_t, size_t, CUstream) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemsetD2D16_v2(CUdeviceptr, size_t, unsigned short, size_t, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemsetD2D16_v2");
CUresult gemstone_fault_cuMemsetD2D16_v2(CUdeviceptr, size_t, unsigned short, size_t, size_t) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemsetD2D32Async(CUdeviceptr, size_t, unsigned int, size_t, size_t, CUstream) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemsetD2D32Async");
CUresult gemstone_fault_cuMemsetD2D32Async(CUdeviceptr, size_t, unsigned int, size_t, size_t, CUstream) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemsetD2D32_v2(CUdeviceptr, size_t, unsigned int, size_t, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemsetD2D32_v2");
CUresult gemstone_fault_cuMemsetD2D32_v2(CUdeviceptr, size_t, unsigned int, size_t, size_t) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemsetD2D8Async(CUdeviceptr, size_t, unsigned char, size_t, size_t, CUstream) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemsetD2D8Async");
CUresult gemstone_fault_cuMemsetD2D8Async(CUdeviceptr, size_t, unsigned char, size_t, size_t, CUstream) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemsetD2D8_v2(CUdeviceptr, size_t, unsigned char, size_t, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemsetD2D8_v2");
CUresult gemstone_fault_cuMemsetD2D8_v2(CUdeviceptr, size_t, unsigned char, size_t, size_t) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemsetD32Async(CUdeviceptr, unsigned int, size_t, CUstream) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemsetD32Async");
CUresult gemstone_fault_cuMemsetD32Async(CUdeviceptr, unsigned int, size_t, CUstream) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemsetD32_v2(CUdeviceptr, unsigned int, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemsetD32_v2");
CUresult gemstone_fault_cuMemsetD32_v2(CUdeviceptr, unsigned int, size_t) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemsetD8Async(CUdeviceptr, unsigned char, size_t, CUstream) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemsetD8Async");
CUresult gemstone_fault_cuMemsetD8Async(CUdeviceptr, unsigned char, size_t, CUstream) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMemsetD8_v2(CUdeviceptr, unsigned char, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMemsetD8_v2");
CUresult gemstone_fault_cuMemsetD8_v2(CUdeviceptr, unsigned char, size_t) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMipmappedArrayCreate(CUmipmappedArray *, const CUDA_ARRAY3D_DESCRIPTOR *, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMipmappedArrayCreate");
CUresult gemstone_fault_cuMipmappedArrayCreate(CUmipmappedArray *, const CUDA_ARRAY3D_DESCRIPTOR *, unsigned int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMipmappedArrayDestroy(CUmipmappedArray) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMipmappedArrayDestroy");
CUresult gemstone_fault_cuMipmappedArrayDestroy(CUmipmappedArray) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuMipmappedArrayGetLevel(CUarray *, CUmipmappedArray, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuMipmappedArrayGetLevel");
CUresult gemstone_fault_cuMipmappedArrayGetLevel(CUarray *, CUmipmappedArray, unsigned int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuModuleGetFunction(CUfunction *, CUmodule, const char *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuModuleGetFunction");
CUresult gemstone_fault_cuModuleGetFunction(CUfunction *, CUmodule, const char *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuModuleGetGlobal(CUdeviceptr_v1 *, unsigned *, CUmodule, const char *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuModuleGetGlobal");
CUresult gemstone_fault_cuModuleGetGlobal(CUdeviceptr_v1 *, unsigned *, CUmodule, const char *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuModuleGetGlobal_v2(CUdeviceptr *, size_t *, CUmodule, const char *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuModuleGetGlobal_v2");
CUresult gemstone_fault_cuModuleGetGlobal_v2(CUdeviceptr *, size_t *, CUmodule, const char *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuModuleGetLoadingMode(CUmoduleLoadingMode *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuModuleGetLoadingMode");
CUresult gemstone_fault_cuModuleGetLoadingMode(CUmoduleLoadingMode *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuModuleGetSurfRef(CUsurfref *, CUmodule, const char *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuModuleGetSurfRef");
CUresult gemstone_fault_cuModuleGetSurfRef(CUsurfref *, CUmodule, const char *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuModuleGetTexRef(CUtexref *, CUmodule, const char *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuModuleGetTexRef");
CUresult gemstone_fault_cuModuleGetTexRef(CUtexref *, CUmodule, const char *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuModuleLoad(CUmodule *, const char *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuModuleLoad");
CUresult gemstone_fault_cuModuleLoad(CUmodule *, const char *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuModuleLoadData(CUmodule *, const void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuModuleLoadData");
CUresult gemstone_fault_cuModuleLoadData(CUmodule *, const void *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuModuleLoadDataEx(CUmodule *, const void *, unsigned int, CUjit_option *, void **) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuModuleLoadDataEx");
CUresult gemstone_fault_cuModuleLoadDataEx(CUmodule *, const void *, unsigned int, CUjit_option *, void **) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuModuleLoadFatBinary(CUmodule *, const void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuModuleLoadFatBinary");
CUresult gemstone_fault_cuModuleLoadFatBinary(CUmodule *, const void *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuModuleUnload(CUmodule) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuModuleUnload");
CUresult gemstone_fault_cuModuleUnload(CUmodule) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuOccupancyAvailableDynamicSMemPerBlock(size_t *, CUfunction, int, int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuOccupancyAvailableDynamicSMemPerBlock");
CUresult gemstone_fault_cuOccupancyAvailableDynamicSMemPerBlock(size_t *, CUfunction, int, int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuOccupancyMaxActiveBlocksPerMultiprocessor(int *, CUfunction, int, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuOccupancyMaxActiveBlocksPerMultiprocessor");
CUresult gemstone_fault_cuOccupancyMaxActiveBlocksPerMultiprocessor(int *, CUfunction, int, size_t) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuOccupancyMaxActiveBlocksPerMultiprocessorWithFlags(int *, CUfunction, int, size_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuOccupancyMaxActiveBlocksPerMultiprocessorWithFlags");
CUresult gemstone_fault_cuOccupancyMaxActiveBlocksPerMultiprocessorWithFlags(int *, CUfunction, int, size_t, unsigned int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuOccupancyMaxActiveClusters(int *, CUfunction, const CUlaunchConfig *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuOccupancyMaxActiveClusters");
CUresult gemstone_fault_cuOccupancyMaxActiveClusters(int *, CUfunction, const CUlaunchConfig *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuOccupancyMaxPotentialBlockSize(int *, int *, CUfunction, CUoccupancyB2DSize, size_t, int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuOccupancyMaxPotentialBlockSize");
CUresult gemstone_fault_cuOccupancyMaxPotentialBlockSize(int *, int *, CUfunction, CUoccupancyB2DSize, size_t, int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuOccupancyMaxPotentialBlockSizeWithFlags(int *, int *, CUfunction, CUoccupancyB2DSize, size_t, int, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuOccupancyMaxPotentialBlockSizeWithFlags");
CUresult gemstone_fault_cuOccupancyMaxPotentialBlockSizeWithFlags(int *, int *, CUfunction, CUoccupancyB2DSize, size_t, int, unsigned int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuOccupancyMaxPotentialClusterSize(int *, CUfunction, const CUlaunchConfig *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuOccupancyMaxPotentialClusterSize");
CUresult gemstone_fault_cuOccupancyMaxPotentialClusterSize(int *, CUfunction, const CUlaunchConfig *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuPointerGetAttribute(void *, CUpointer_attribute, CUdeviceptr) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuPointerGetAttribute");
CUresult gemstone_fault_cuPointerGetAttribute(void *, CUpointer_attribute, CUdeviceptr) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuPointerGetAttributes(unsigned int, CUpointer_attribute *, void **, CUdeviceptr) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuPointerGetAttributes");
CUresult gemstone_fault_cuPointerGetAttributes(unsigned int, CUpointer_attribute *, void **, CUdeviceptr) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuPointerSetAttribute(const void *, CUpointer_attribute, CUdeviceptr) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuPointerSetAttribute");
CUresult gemstone_fault_cuPointerSetAttribute(const void *, CUpointer_attribute, CUdeviceptr) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuProfilerStart() __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuProfilerStart");
CUresult gemstone_fault_cuProfilerStart() { gemstone::fault::raise(); }
CUresult gemstone_fault_cuProfilerStop() __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuProfilerStop");
CUresult gemstone_fault_cuProfilerStop() { gemstone::fault::raise(); }
CUresult gemstone_fault_cuSignalExternalSemaphoresAsync(const CUexternalSemaphore *, const CUDA_EXTERNAL_SEMAPHORE_SIGNAL_PARAMS *, unsigned int, CUstream) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuSignalExternalSemaphoresAsync");
CUresult gemstone_fault_cuSignalExternalSemaphoresAsync(const CUexternalSemaphore *, const CUDA_EXTERNAL_SEMAPHORE_SIGNAL_PARAMS *, unsigned int, CUstream) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuStreamAddCallback(CUstream, CUstreamCallback, void *, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuStreamAddCallback");
CUresult gemstone_fault_cuStreamAddCallback(CUstream, CUstreamCallback, void *, unsigned int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuStreamAttachMemAsync(CUstream, CUdeviceptr, size_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuStreamAttachMemAsync");
CUresult gemstone_fault_cuStreamAttachMemAsync(CUstream, CUdeviceptr, size_t, unsigned int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuStreamBeginCaptureToGraph(CUstream, CUgraph, const CUgraphNode *, const CUgraphEdgeData *, size_t, CUstreamCaptureMode) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuStreamBeginCaptureToGraph");
CUresult gemstone_fault_cuStreamBeginCaptureToGraph(CUstream, CUgraph, const CUgraphNode *, const CUgraphEdgeData *, size_t, CUstreamCaptureMode) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuStreamBeginCapture_v2(CUstream, CUstreamCaptureMode) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuStreamBeginCapture_v2");
CUresult gemstone_fault_cuStreamBeginCapture_v2(CUstream, CUstreamCaptureMode) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuStreamCopyAttributes(CUstream, CUstream) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuStreamCopyAttributes");
CUresult gemstone_fault_cuStreamCopyAttributes(CUstream, CUstream) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuStreamCreate(CUstream *, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuStreamCreate");
CUresult gemstone_fault_cuStreamCreate(CUstream *, unsigned int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuStreamCreateWithPriority(CUstream *, unsigned int, int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuStreamCreateWithPriority");
CUresult gemstone_fault_cuStreamCreateWithPriority(CUstream *, unsigned int, int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuStreamDestroy_v2(CUstream) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuStreamDestroy_v2");
CUresult gemstone_fault_cuStreamDestroy_v2(CUstream) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuStreamEndCapture(CUstream, CUgraph *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuStreamEndCapture");
CUresult gemstone_fault_cuStreamEndCapture(CUstream, CUgraph *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuStreamGetAttribute(CUstream, CUstreamAttrID, CUstreamAttrValue *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuStreamGetAttribute");
CUresult gemstone_fault_cuStreamGetAttribute(CUstream, CUstreamAttrID, CUstreamAttrValue *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuStreamGetCaptureInfo(CUstream, CUstreamCaptureStatus *, cuuint64_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuStreamGetCaptureInfo");
CUresult gemstone_fault_cuStreamGetCaptureInfo(CUstream, CUstreamCaptureStatus *, cuuint64_t *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuStreamGetCaptureInfo_v2(CUstream, CUstreamCaptureStatus *, cuuint64_t *, CUgraph *, const CUgraphNode **, size_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuStreamGetCaptureInfo_v2");
CUresult gemstone_fault_cuStreamGetCaptureInfo_v2(CUstream, CUstreamCaptureStatus *, cuuint64_t *, CUgraph *, const CUgraphNode **, size_t *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuStreamGetCaptureInfo_v3(CUstream, CUstreamCaptureStatus *, cuuint64_t *, CUgraph *, const CUgraphNode **, const CUgraphEdgeData **, size_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuStreamGetCaptureInfo_v3");
CUresult gemstone_fault_cuStreamGetCaptureInfo_v3(CUstream, CUstreamCaptureStatus *, cuuint64_t *, CUgraph *, const CUgraphNode **, const CUgraphEdgeData **, size_t *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuStreamGetCtx(CUstream, CUcontext *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuStreamGetCtx");
CUresult gemstone_fault_cuStreamGetCtx(CUstream, CUcontext *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuStreamGetCtx_v2(CUstream, CUcontext *, CUgreenCtx *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuStreamGetCtx_v2");
CUresult gemstone_fault_cuStreamGetCtx_v2(CUstream, CUcontext *, CUgreenCtx *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuStreamGetFlags(CUstream, unsigned int *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuStreamGetFlags");
CUresult gemstone_fault_cuStreamGetFlags(CUstream, unsigned int *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuStreamGetGreenCtx(CUstream, CUgreenCtx *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuStreamGetGreenCtx");
CUresult gemstone_fault_cuStreamGetGreenCtx(CUstream, CUgreenCtx *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuStreamGetId(CUstream, unsigned long long *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuStreamGetId");
CUresult gemstone_fault_cuStreamGetId(CUstream, unsigned long long *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuStreamGetPriority(CUstream, int *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuStreamGetPriority");
CUresult gemstone_fault_cuStreamGetPriority(CUstream, int *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuStreamIsCapturing(CUstream, CUstreamCaptureStatus *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuStreamIsCapturing");
CUresult gemstone_fault_cuStreamIsCapturing(CUstream, CUstreamCaptureStatus *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuStreamQuery(CUstream) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuStreamQuery");
CUresult gemstone_fault_cuStreamQuery(CUstream) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuStreamSetAttribute(CUstream, CUstreamAttrID, const CUstreamAttrValue *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuStreamSetAttribute");
CUresult gemstone_fault_cuStreamSetAttribute(CUstream, CUstreamAttrID, const CUstreamAttrValue *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuStreamSynchronize(CUstream) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuStreamSynchronize");
CUresult gemstone_fault_cuStreamSynchronize(CUstream) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuStreamUpdateCaptureDependencies_v2(CUstream, CUgraphNode *, const CUgraphEdgeData *, size_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuStreamUpdateCaptureDependencies_v2");
CUresult gemstone_fault_cuStreamUpdateCaptureDependencies_v2(CUstream, CUgraphNode *, const CUgraphEdgeData *, size_t, unsigned int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuStreamWaitEvent(CUstream, CUevent, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuStreamWaitEvent");
CUresult gemstone_fault_cuStreamWaitEvent(CUstream, CUevent, unsigned int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuSurfObjectCreate(CUsurfObject *, const CUDA_RESOURCE_DESC *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuSurfObjectCreate");
CUresult gemstone_fault_cuSurfObjectCreate(CUsurfObject *, const CUDA_RESOURCE_DESC *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuSurfObjectDestroy(CUsurfObject) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuSurfObjectDestroy");
CUresult gemstone_fault_cuSurfObjectDestroy(CUsurfObject) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuSurfObjectGetResourceDesc(CUDA_RESOURCE_DESC *, CUsurfObject) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuSurfObjectGetResourceDesc");
CUresult gemstone_fault_cuSurfObjectGetResourceDesc(CUDA_RESOURCE_DESC *, CUsurfObject) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuTensorMapEncodeIm2col(CUtensorMap *, CUtensorMapDataType, cuuint32_t, void *, const cuuint64_t *, const cuuint64_t *, const int *, const int *, cuuint32_t, cuuint32_t, const cuuint32_t *, CUtensorMapInterleave, CUtensorMapSwizzle, CUtensorMapL2promotion, CUtensorMapFloatOOBfill) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuTensorMapEncodeIm2col");
CUresult gemstone_fault_cuTensorMapEncodeIm2col(CUtensorMap *, CUtensorMapDataType, cuuint32_t, void *, const cuuint64_t *, const cuuint64_t *, const int *, const int *, cuuint32_t, cuuint32_t, const cuuint32_t *, CUtensorMapInterleave, CUtensorMapSwizzle, CUtensorMapL2promotion, CUtensorMapFloatOOBfill) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuTensorMapEncodeIm2colWide(CUtensorMap *, CUtensorMapDataType, cuuint32_t, void *, const cuuint64_t *, const cuuint64_t *, int, int, cuuint32_t, cuuint32_t, const cuuint32_t *, CUtensorMapInterleave, CUtensorMapIm2ColWideMode, CUtensorMapSwizzle, CUtensorMapL2promotion, CUtensorMapFloatOOBfill) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuTensorMapEncodeIm2colWide");
CUresult gemstone_fault_cuTensorMapEncodeIm2colWide(CUtensorMap *, CUtensorMapDataType, cuuint32_t, void *, const cuuint64_t *, const cuuint64_t *, int, int, cuuint32_t, cuuint32_t, const cuuint32_t *, CUtensorMapInterleave, CUtensorMapIm2ColWideMode, CUtensorMapSwizzle, CUtensorMapL2promotion, CUtensorMapFloatOOBfill) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuTensorMapEncodeTiled(CUtensorMap *, CUtensorMapDataType, cuuint32_t, void *, const cuuint64_t *, const cuuint64_t *, const cuuint32_t *, const cuuint32_t *, CUtensorMapInterleave, CUtensorMapSwizzle, CUtensorMapL2promotion, CUtensorMapFloatOOBfill) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuTensorMapEncodeTiled");
CUresult gemstone_fault_cuTensorMapEncodeTiled(CUtensorMap *, CUtensorMapDataType, cuuint32_t, void *, const cuuint64_t *, const cuuint64_t *, const cuuint32_t *, const cuuint32_t *, CUtensorMapInterleave, CUtensorMapSwizzle, CUtensorMapL2promotion, CUtensorMapFloatOOBfill) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuTensorMapReplaceAddress(CUtensorMap *, void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuTensorMapReplaceAddress");
CUresult gemstone_fault_cuTensorMapReplaceAddress(CUtensorMap *, void *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuTexObjectCreate(CUtexObject *, const CUDA_RESOURCE_DESC *, const CUDA_TEXTURE_DESC *, const CUDA_RESOURCE_VIEW_DESC *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuTexObjectCreate");
CUresult gemstone_fault_cuTexObjectCreate(CUtexObject *, const CUDA_RESOURCE_DESC *, const CUDA_TEXTURE_DESC *, const CUDA_RESOURCE_VIEW_DESC *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuTexObjectDestroy(CUtexObject) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuTexObjectDestroy");
CUresult gemstone_fault_cuTexObjectDestroy(CUtexObject) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuTexObjectGetResourceDesc(CUDA_RESOURCE_DESC *, CUtexObject) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuTexObjectGetResourceDesc");
CUresult gemstone_fault_cuTexObjectGetResourceDesc(CUDA_RESOURCE_DESC *, CUtexObject) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuTexObjectGetResourceViewDesc(CUDA_RESOURCE_VIEW_DESC *, CUtexObject) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuTexObjectGetResourceViewDesc");
CUresult gemstone_fault_cuTexObjectGetResourceViewDesc(CUDA_RESOURCE_VIEW_DESC *, CUtexObject) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuTexObjectGetTextureDesc(CUDA_TEXTURE_DESC *, CUtexObject) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuTexObjectGetTextureDesc");
CUresult gemstone_fault_cuTexObjectGetTextureDesc(CUDA_TEXTURE_DESC *, CUtexObject) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuThreadExchangeStreamCaptureMode(CUstreamCaptureMode *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuThreadExchangeStreamCaptureMode");
CUresult gemstone_fault_cuThreadExchangeStreamCaptureMode(CUstreamCaptureMode *) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuUserObjectCreate(CUuserObject *, void *, CUhostFn, unsigned int, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuUserObjectCreate");
CUresult gemstone_fault_cuUserObjectCreate(CUuserObject *, void *, CUhostFn, unsigned int, unsigned int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuUserObjectRelease(CUuserObject, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuUserObjectRelease");
CUresult gemstone_fault_cuUserObjectRelease(CUuserObject, unsigned int) { gemstone::fault::raise(); }
CUresult gemstone_fault_cuWaitExternalSemaphoresAsync(const CUexternalSemaphore *, const CUDA_EXTERNAL_SEMAPHORE_WAIT_PARAMS *, unsigned int, CUstream) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cuWaitExternalSemaphoresAsync");
CUresult gemstone_fault_cuWaitExternalSemaphoresAsync(const CUexternalSemaphore *, const CUDA_EXTERNAL_SEMAPHORE_WAIT_PARAMS *, unsigned int, CUstream) { gemstone::fault::raise(); }
struct cudaChannelFormatDesc gemstone_fault_cudaCreateChannelDesc(int, int, int, int, enum cudaChannelFormatKind) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaCreateChannelDesc");
struct cudaChannelFormatDesc gemstone_fault_cudaCreateChannelDesc(int, int, int, int, enum cudaChannelFormatKind) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaCreateSurfaceObject(cudaSurfaceObject_t *, const struct cudaResourceDesc *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaCreateSurfaceObject");
cudaError_t gemstone_fault_cudaCreateSurfaceObject(cudaSurfaceObject_t *, const struct cudaResourceDesc *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaCreateTextureObject(cudaTextureObject_t *, const struct cudaResourceDesc *, const struct cudaTextureDesc *, const struct cudaResourceViewDesc *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaCreateTextureObject");
cudaError_t gemstone_fault_cudaCreateTextureObject(cudaTextureObject_t *, const struct cudaResourceDesc *, const struct cudaTextureDesc *, const struct cudaResourceViewDesc *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaDestroyExternalMemory(cudaExternalMemory_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaDestroyExternalMemory");
cudaError_t gemstone_fault_cudaDestroyExternalMemory(cudaExternalMemory_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaDestroyExternalSemaphore(cudaExternalSemaphore_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaDestroyExternalSemaphore");
cudaError_t gemstone_fault_cudaDestroyExternalSemaphore(cudaExternalSemaphore_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaDestroySurfaceObject(cudaSurfaceObject_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaDestroySurfaceObject");
cudaError_t gemstone_fault_cudaDestroySurfaceObject(cudaSurfaceObject_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaDestroyTextureObject(cudaTextureObject_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaDestroyTextureObject");
cudaError_t gemstone_fault_cudaDestroyTextureObject(cudaTextureObject_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaDeviceCanAccessPeer(int *, int, int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaDeviceCanAccessPeer");
cudaError_t gemstone_fault_cudaDeviceCanAccessPeer(int *, int, int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaDeviceDisablePeerAccess(int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaDeviceDisablePeerAccess");
cudaError_t gemstone_fault_cudaDeviceDisablePeerAccess(int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaDeviceEnablePeerAccess(int, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaDeviceEnablePeerAccess");
cudaError_t gemstone_fault_cudaDeviceEnablePeerAccess(int, unsigned int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaDeviceGetAttribute(int *, enum cudaDeviceAttr, int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaDeviceGetAttribute");
cudaError_t gemstone_fault_cudaDeviceGetAttribute(int *, enum cudaDeviceAttr, int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaDeviceGetDefaultMemPool(cudaMemPool_t *, int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaDeviceGetDefaultMemPool");
cudaError_t gemstone_fault_cudaDeviceGetDefaultMemPool(cudaMemPool_t *, int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaDeviceGetGraphMemAttribute(int, enum cudaGraphMemAttributeType, void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaDeviceGetGraphMemAttribute");
cudaError_t gemstone_fault_cudaDeviceGetGraphMemAttribute(int, enum cudaGraphMemAttributeType, void *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaDeviceGetLimit(size_t *, enum cudaLimit) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaDeviceGetLimit");
cudaError_t gemstone_fault_cudaDeviceGetLimit(size_t *, enum cudaLimit) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaDeviceGetMemPool(cudaMemPool_t *, int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaDeviceGetMemPool");
cudaError_t gemstone_fault_cudaDeviceGetMemPool(cudaMemPool_t *, int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaDeviceGetPCIBusId(char *, int, int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaDeviceGetPCIBusId");
cudaError_t gemstone_fault_cudaDeviceGetPCIBusId(char *, int, int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaDeviceGetStreamPriorityRange(int *, int *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaDeviceGetStreamPriorityRange");
cudaError_t gemstone_fault_cudaDeviceGetStreamPriorityRange(int *, int *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaDeviceGraphMemTrim(int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaDeviceGraphMemTrim");
cudaError_t gemstone_fault_cudaDeviceGraphMemTrim(int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaDeviceReset() __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaDeviceReset");
cudaError_t gemstone_fault_cudaDeviceReset() { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaDeviceSetGraphMemAttribute(int, enum cudaGraphMemAttributeType, void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaDeviceSetGraphMemAttribute");
cudaError_t gemstone_fault_cudaDeviceSetGraphMemAttribute(int, enum cudaGraphMemAttributeType, void *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaDeviceSetLimit(enum cudaLimit, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaDeviceSetLimit");
cudaError_t gemstone_fault_cudaDeviceSetLimit(enum cudaLimit, size_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaDeviceSetMemPool(int, cudaMemPool_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaDeviceSetMemPool");
cudaError_t gemstone_fault_cudaDeviceSetMemPool(int, cudaMemPool_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaDeviceSynchronize() __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaDeviceSynchronize");
cudaError_t gemstone_fault_cudaDeviceSynchronize() { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaDriverGetVersion(int *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaDriverGetVersion");
cudaError_t gemstone_fault_cudaDriverGetVersion(int *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaEventCreate(cudaEvent_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaEventCreate");
cudaError_t gemstone_fault_cudaEventCreate(cudaEvent_t *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaEventCreateWithFlags(cudaEvent_t *, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaEventCreateWithFlags");
cudaError_t gemstone_fault_cudaEventCreateWithFlags(cudaEvent_t *, unsigned int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaEventDestroy(cudaEvent_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaEventDestroy");
cudaError_t gemstone_fault_cudaEventDestroy(cudaEvent_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaEventElapsedTime(float *, cudaEvent_t, cudaEvent_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaEventElapsedTime");
cudaError_t gemstone_fault_cudaEventElapsedTime(float *, cudaEvent_t, cudaEvent_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaEventQuery(cudaEvent_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaEventQuery");
cudaError_t gemstone_fault_cudaEventQuery(cudaEvent_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaEventRecord(cudaEvent_t, cudaStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaEventRecord");
cudaError_t gemstone_fault_cudaEventRecord(cudaEvent_t, cudaStream_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaEventRecordWithFlags(cudaEvent_t, cudaStream_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaEventRecordWithFlags");
cudaError_t gemstone_fault_cudaEventRecordWithFlags(cudaEvent_t, cudaStream_t, unsigned int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaEventSynchronize(cudaEvent_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaEventSynchronize");
cudaError_t gemstone_fault_cudaEventSynchronize(cudaEvent_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaExternalMemoryGetMappedBuffer(void **, cudaExternalMemory_t, const struct cudaExternalMemoryBufferDesc *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaExternalMemoryGetMappedBuffer");
cudaError_t gemstone_fault_cudaExternalMemoryGetMappedBuffer(void **, cudaExternalMemory_t, const struct cudaExternalMemoryBufferDesc *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaFree(void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaFree");
cudaError_t gemstone_fault_cudaFree(void *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaFreeArray(cudaArray_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaFreeArray");
cudaError_t gemstone_fault_cudaFreeArray(cudaArray_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaFreeAsync(void *, cudaStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaFreeAsync");
cudaError_t gemstone_fault_cudaFreeAsync(void *, cudaStream_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaFreeHost(void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaFreeHost");
cudaError_t gemstone_fault_cudaFreeHost(void *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaFreeMipmappedArray(cudaMipmappedArray_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaFreeMipmappedArray");
cudaError_t gemstone_fault_cudaFreeMipmappedArray(cudaMipmappedArray_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaFuncGetAttributes(struct cudaFuncAttributes *, const void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaFuncGetAttributes");
cudaError_t gemstone_fault_cudaFuncGetAttributes(struct cudaFuncAttributes *, const void *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaFuncSetAttribute(const void *, enum cudaFuncAttribute, int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaFuncSetAttribute");
cudaError_t gemstone_fault_cudaFuncSetAttribute(const void *, enum cudaFuncAttribute, int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaFuncSetCacheConfig(const void *, enum cudaFuncCache) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaFuncSetCacheConfig");
cudaError_t gemstone_fault_cudaFuncSetCacheConfig(const void *, enum cudaFuncCache) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGetChannelDesc(struct cudaChannelFormatDesc *, cudaArray_const_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGetChannelDesc");
cudaError_t gemstone_fault_cudaGetChannelDesc(struct cudaChannelFormatDesc *, cudaArray_const_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGetDevice(int *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGetDevice");
cudaError_t gemstone_fault_cudaGetDevice(int *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGetDeviceCount(int *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGetDeviceCount");
cudaError_t gemstone_fault_cudaGetDeviceCount(int *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGetDeviceFlags(unsigned int *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGetDeviceFlags");
cudaError_t gemstone_fault_cudaGetDeviceFlags(unsigned int *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGetDeviceProperties(struct cudaDeviceProp *, int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGetDeviceProperties");
cudaError_t gemstone_fault_cudaGetDeviceProperties(struct cudaDeviceProp *, int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGetDriverEntryPoint(const char *, void **, unsigned long long, enum cudaDriverEntryPointQueryResult *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGetDriverEntryPoint");
cudaError_t gemstone_fault_cudaGetDriverEntryPoint(const char *, void **, unsigned long long, enum cudaDriverEntryPointQueryResult *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGetDriverEntryPointByVersion(const char *, void **, unsigned int, unsigned long long, enum cudaDriverEntryPointQueryResult *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGetDriverEntryPointByVersion");
cudaError_t gemstone_fault_cudaGetDriverEntryPointByVersion(const char *, void **, unsigned int, unsigned long long, enum cudaDriverEntryPointQueryResult *) { gemstone::fault::raise(); }
const char *gemstone_fault_cudaGetErrorName(cudaError_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGetErrorName");
const char *gemstone_fault_cudaGetErrorName(cudaError_t) { gemstone::fault::raise(); }
const char *gemstone_fault_cudaGetErrorString(cudaError_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGetErrorString");
const char *gemstone_fault_cudaGetErrorString(cudaError_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGetLastError() __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGetLastError");
cudaError_t gemstone_fault_cudaGetLastError() { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGetMipmappedArrayLevel(cudaArray_t *, cudaMipmappedArray_const_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGetMipmappedArrayLevel");
cudaError_t gemstone_fault_cudaGetMipmappedArrayLevel(cudaArray_t *, cudaMipmappedArray_const_t, unsigned int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGetSurfaceObjectResourceDesc(struct cudaResourceDesc *, cudaSurfaceObject_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGetSurfaceObjectResourceDesc");
cudaError_t gemstone_fault_cudaGetSurfaceObjectResourceDesc(struct cudaResourceDesc *, cudaSurfaceObject_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGetSymbolAddress(void **, const void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGetSymbolAddress");
cudaError_t gemstone_fault_cudaGetSymbolAddress(void **, const void *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGetSymbolSize(size_t *, const void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGetSymbolSize");
cudaError_t gemstone_fault_cudaGetSymbolSize(size_t *, const void *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGetTextureObjectResourceDesc(struct cudaResourceDesc *, cudaTextureObject_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGetTextureObjectResourceDesc");
cudaError_t gemstone_fault_cudaGetTextureObjectResourceDesc(struct cudaResourceDesc *, cudaTextureObject_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGetTextureObjectTextureDesc(struct cudaTextureDesc *, cudaTextureObject_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGetTextureObjectTextureDesc");
cudaError_t gemstone_fault_cudaGetTextureObjectTextureDesc(struct cudaTextureDesc *, cudaTextureObject_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGraphAddDependencies(cudaGraph_t, const cudaGraphNode_t *, const cudaGraphNode_t *, const cudaGraphEdgeData *, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGraphAddDependencies");
cudaError_t gemstone_fault_cudaGraphAddDependencies(cudaGraph_t, const cudaGraphNode_t *, const cudaGraphNode_t *, const cudaGraphEdgeData *, size_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGraphAddEmptyNode(cudaGraphNode_t *, cudaGraph_t, const cudaGraphNode_t *, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGraphAddEmptyNode");
cudaError_t gemstone_fault_cudaGraphAddEmptyNode(cudaGraphNode_t *, cudaGraph_t, const cudaGraphNode_t *, size_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGraphAddHostNode(cudaGraphNode_t *, cudaGraph_t, const cudaGraphNode_t *, size_t, const struct cudaHostNodeParams *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGraphAddHostNode");
cudaError_t gemstone_fault_cudaGraphAddHostNode(cudaGraphNode_t *, cudaGraph_t, const cudaGraphNode_t *, size_t, const struct cudaHostNodeParams *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGraphAddKernelNode(cudaGraphNode_t *, cudaGraph_t, const cudaGraphNode_t *, size_t, const struct cudaKernelNodeParams *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGraphAddKernelNode");
cudaError_t gemstone_fault_cudaGraphAddKernelNode(cudaGraphNode_t *, cudaGraph_t, const cudaGraphNode_t *, size_t, const struct cudaKernelNodeParams *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGraphAddMemAllocNode(cudaGraphNode_t *, cudaGraph_t, const cudaGraphNode_t *, size_t, struct cudaMemAllocNodeParams *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGraphAddMemAllocNode");
cudaError_t gemstone_fault_cudaGraphAddMemAllocNode(cudaGraphNode_t *, cudaGraph_t, const cudaGraphNode_t *, size_t, struct cudaMemAllocNodeParams *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGraphAddMemFreeNode(cudaGraphNode_t *, cudaGraph_t, const cudaGraphNode_t *, size_t, void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGraphAddMemFreeNode");
cudaError_t gemstone_fault_cudaGraphAddMemFreeNode(cudaGraphNode_t *, cudaGraph_t, const cudaGraphNode_t *, size_t, void *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGraphAddMemcpyNode(cudaGraphNode_t *, cudaGraph_t, const cudaGraphNode_t *, size_t, const struct cudaMemcpy3DParms *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGraphAddMemcpyNode");
cudaError_t gemstone_fault_cudaGraphAddMemcpyNode(cudaGraphNode_t *, cudaGraph_t, const cudaGraphNode_t *, size_t, const struct cudaMemcpy3DParms *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGraphAddMemcpyNode1D(cudaGraphNode_t *, cudaGraph_t, const cudaGraphNode_t *, size_t, void *, const void *, size_t, enum cudaMemcpyKind) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGraphAddMemcpyNode1D");
cudaError_t gemstone_fault_cudaGraphAddMemcpyNode1D(cudaGraphNode_t *, cudaGraph_t, const cudaGraphNode_t *, size_t, void *, const void *, size_t, enum cudaMemcpyKind) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGraphAddMemsetNode(cudaGraphNode_t *, cudaGraph_t, const cudaGraphNode_t *, size_t, const struct cudaMemsetParams *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGraphAddMemsetNode");
cudaError_t gemstone_fault_cudaGraphAddMemsetNode(cudaGraphNode_t *, cudaGraph_t, const cudaGraphNode_t *, size_t, const struct cudaMemsetParams *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGraphAddNode(cudaGraphNode_t *, cudaGraph_t, const cudaGraphNode_t *, const cudaGraphEdgeData *, size_t, struct cudaGraphNodeParams *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGraphAddNode");
cudaError_t gemstone_fault_cudaGraphAddNode(cudaGraphNode_t *, cudaGraph_t, const cudaGraphNode_t *, const cudaGraphEdgeData *, size_t, struct cudaGraphNodeParams *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGraphClone(cudaGraph_t *, cudaGraph_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGraphClone");
cudaError_t gemstone_fault_cudaGraphClone(cudaGraph_t *, cudaGraph_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGraphConditionalHandleCreate(cudaGraphConditionalHandle *, cudaGraph_t, unsigned int, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGraphConditionalHandleCreate");
cudaError_t gemstone_fault_cudaGraphConditionalHandleCreate(cudaGraphConditionalHandle *, cudaGraph_t, unsigned int, unsigned int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGraphConditionalHandleCreate_v2(cudaGraphConditionalHandle *, cudaGraph_t, cudaExecutionContext_t, unsigned int, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGraphConditionalHandleCreate_v2");
cudaError_t gemstone_fault_cudaGraphConditionalHandleCreate_v2(cudaGraphConditionalHandle *, cudaGraph_t, cudaExecutionContext_t, unsigned int, unsigned int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGraphCreate(cudaGraph_t *, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGraphCreate");
cudaError_t gemstone_fault_cudaGraphCreate(cudaGraph_t *, unsigned int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGraphDestroy(cudaGraph_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGraphDestroy");
cudaError_t gemstone_fault_cudaGraphDestroy(cudaGraph_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGraphExecDestroy(cudaGraphExec_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGraphExecDestroy");
cudaError_t gemstone_fault_cudaGraphExecDestroy(cudaGraphExec_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGraphExecKernelNodeSetParams(cudaGraphExec_t, cudaGraphNode_t, const struct cudaKernelNodeParams *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGraphExecKernelNodeSetParams");
cudaError_t gemstone_fault_cudaGraphExecKernelNodeSetParams(cudaGraphExec_t, cudaGraphNode_t, const struct cudaKernelNodeParams *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGraphExecUpdate(cudaGraphExec_t, cudaGraph_t, cudaGraphExecUpdateResultInfo *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGraphExecUpdate");
cudaError_t gemstone_fault_cudaGraphExecUpdate(cudaGraphExec_t, cudaGraph_t, cudaGraphExecUpdateResultInfo *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGraphGetNodes(cudaGraph_t, cudaGraphNode_t *, size_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGraphGetNodes");
cudaError_t gemstone_fault_cudaGraphGetNodes(cudaGraph_t, cudaGraphNode_t *, size_t *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGraphGetRootNodes(cudaGraph_t, cudaGraphNode_t *, size_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGraphGetRootNodes");
cudaError_t gemstone_fault_cudaGraphGetRootNodes(cudaGraph_t, cudaGraphNode_t *, size_t *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGraphInstantiate(cudaGraphExec_t *, cudaGraph_t, unsigned long long) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGraphInstantiate");
cudaError_t gemstone_fault_cudaGraphInstantiate(cudaGraphExec_t *, cudaGraph_t, unsigned long long) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGraphInstantiateWithFlags(cudaGraphExec_t *, cudaGraph_t, unsigned long long) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGraphInstantiateWithFlags");
cudaError_t gemstone_fault_cudaGraphInstantiateWithFlags(cudaGraphExec_t *, cudaGraph_t, unsigned long long) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGraphLaunch(cudaGraphExec_t, cudaStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGraphLaunch");
cudaError_t gemstone_fault_cudaGraphLaunch(cudaGraphExec_t, cudaStream_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGraphMemAllocNodeGetParams(cudaGraphNode_t, struct cudaMemAllocNodeParams *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGraphMemAllocNodeGetParams");
cudaError_t gemstone_fault_cudaGraphMemAllocNodeGetParams(cudaGraphNode_t, struct cudaMemAllocNodeParams *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGraphMemFreeNodeGetParams(cudaGraphNode_t, void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGraphMemFreeNodeGetParams");
cudaError_t gemstone_fault_cudaGraphMemFreeNodeGetParams(cudaGraphNode_t, void *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGraphNodeGetDependencies(cudaGraphNode_t, cudaGraphNode_t *, cudaGraphEdgeData *, size_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGraphNodeGetDependencies");
cudaError_t gemstone_fault_cudaGraphNodeGetDependencies(cudaGraphNode_t, cudaGraphNode_t *, cudaGraphEdgeData *, size_t *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGraphNodeGetParams(cudaGraphNode_t, struct cudaGraphNodeParams *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGraphNodeGetParams");
cudaError_t gemstone_fault_cudaGraphNodeGetParams(cudaGraphNode_t, struct cudaGraphNodeParams *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGraphNodeGetType(cudaGraphNode_t, enum cudaGraphNodeType *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGraphNodeGetType");
cudaError_t gemstone_fault_cudaGraphNodeGetType(cudaGraphNode_t, enum cudaGraphNodeType *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaGraphRetainUserObject(cudaGraph_t, cudaUserObject_t, unsigned int, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaGraphRetainUserObject");
cudaError_t gemstone_fault_cudaGraphRetainUserObject(cudaGraph_t, cudaUserObject_t, unsigned int, unsigned int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaHostAlloc(void **, size_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaHostAlloc");
cudaError_t gemstone_fault_cudaHostAlloc(void **, size_t, unsigned int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaHostGetDevicePointer(void **, void *, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaHostGetDevicePointer");
cudaError_t gemstone_fault_cudaHostGetDevicePointer(void **, void *, unsigned int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaHostGetFlags(unsigned int *, void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaHostGetFlags");
cudaError_t gemstone_fault_cudaHostGetFlags(unsigned int *, void *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaHostRegister(void *, size_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaHostRegister");
cudaError_t gemstone_fault_cudaHostRegister(void *, size_t, unsigned int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaHostUnregister(void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaHostUnregister");
cudaError_t gemstone_fault_cudaHostUnregister(void *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaImportExternalMemory(cudaExternalMemory_t *, const struct cudaExternalMemoryHandleDesc *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaImportExternalMemory");
cudaError_t gemstone_fault_cudaImportExternalMemory(cudaExternalMemory_t *, const struct cudaExternalMemoryHandleDesc *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaImportExternalSemaphore(cudaExternalSemaphore_t *, const struct cudaExternalSemaphoreHandleDesc *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaImportExternalSemaphore");
cudaError_t gemstone_fault_cudaImportExternalSemaphore(cudaExternalSemaphore_t *, const struct cudaExternalSemaphoreHandleDesc *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaInitDevice(int, unsigned int, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaInitDevice");
cudaError_t gemstone_fault_cudaInitDevice(int, unsigned int, unsigned int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaIpcCloseMemHandle(void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaIpcCloseMemHandle");
cudaError_t gemstone_fault_cudaIpcCloseMemHandle(void *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaIpcGetMemHandle(cudaIpcMemHandle_t *, void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaIpcGetMemHandle");
cudaError_t gemstone_fault_cudaIpcGetMemHandle(cudaIpcMemHandle_t *, void *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaIpcOpenMemHandle(void **, cudaIpcMemHandle_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaIpcOpenMemHandle");
cudaError_t gemstone_fault_cudaIpcOpenMemHandle(void **, cudaIpcMemHandle_t, unsigned int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaLaunchCooperativeKernel(const void *, dim3, dim3, void **, size_t, cudaStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaLaunchCooperativeKernel");
cudaError_t gemstone_fault_cudaLaunchCooperativeKernel(const void *, dim3, dim3, void **, size_t, cudaStream_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaLaunchHostFunc(cudaStream_t, cudaHostFn_t, void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaLaunchHostFunc");
cudaError_t gemstone_fault_cudaLaunchHostFunc(cudaStream_t, cudaHostFn_t, void *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaLaunchKernel(const void *, dim3, dim3, void **, size_t, cudaStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaLaunchKernel");
cudaError_t gemstone_fault_cudaLaunchKernel(const void *, dim3, dim3, void **, size_t, cudaStream_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaLaunchKernelExC(const cudaLaunchConfig_t *, const void *, void **) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaLaunchKernelExC");
cudaError_t gemstone_fault_cudaLaunchKernelExC(const cudaLaunchConfig_t *, const void *, void **) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMalloc(void **, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMalloc");
cudaError_t gemstone_fault_cudaMalloc(void **, size_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMalloc3D(struct cudaPitchedPtr *, struct cudaExtent) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMalloc3D");
cudaError_t gemstone_fault_cudaMalloc3D(struct cudaPitchedPtr *, struct cudaExtent) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMalloc3DArray(cudaArray_t *, const struct cudaChannelFormatDesc *, struct cudaExtent, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMalloc3DArray");
cudaError_t gemstone_fault_cudaMalloc3DArray(cudaArray_t *, const struct cudaChannelFormatDesc *, struct cudaExtent, unsigned int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMallocArray(cudaArray_t *, const struct cudaChannelFormatDesc *, size_t, size_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMallocArray");
cudaError_t gemstone_fault_cudaMallocArray(cudaArray_t *, const struct cudaChannelFormatDesc *, size_t, size_t, unsigned int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMallocAsync(void **, size_t, cudaStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMallocAsync");
cudaError_t gemstone_fault_cudaMallocAsync(void **, size_t, cudaStream_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMallocFromPoolAsync(void **, size_t, cudaMemPool_t, cudaStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMallocFromPoolAsync");
cudaError_t gemstone_fault_cudaMallocFromPoolAsync(void **, size_t, cudaMemPool_t, cudaStream_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMallocHost(void **, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMallocHost");
cudaError_t gemstone_fault_cudaMallocHost(void **, size_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMallocManaged(void **, size_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMallocManaged");
cudaError_t gemstone_fault_cudaMallocManaged(void **, size_t, unsigned int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMallocMipmappedArray(cudaMipmappedArray_t *, const struct cudaChannelFormatDesc *, struct cudaExtent, unsigned int, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMallocMipmappedArray");
cudaError_t gemstone_fault_cudaMallocMipmappedArray(cudaMipmappedArray_t *, const struct cudaChannelFormatDesc *, struct cudaExtent, unsigned int, unsigned int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMallocPitch(void **, size_t *, size_t, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMallocPitch");
cudaError_t gemstone_fault_cudaMallocPitch(void **, size_t *, size_t, size_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemAdvise(const void *, size_t, enum cudaMemoryAdvise, struct cudaMemLocation) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemAdvise");
cudaError_t gemstone_fault_cudaMemAdvise(const void *, size_t, enum cudaMemoryAdvise, struct cudaMemLocation) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemGetInfo(size_t *, size_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemGetInfo");
cudaError_t gemstone_fault_cudaMemGetInfo(size_t *, size_t *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemPoolCreate(cudaMemPool_t *, const struct cudaMemPoolProps *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemPoolCreate");
cudaError_t gemstone_fault_cudaMemPoolCreate(cudaMemPool_t *, const struct cudaMemPoolProps *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemPoolDestroy(cudaMemPool_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemPoolDestroy");
cudaError_t gemstone_fault_cudaMemPoolDestroy(cudaMemPool_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemPoolExportPointer(struct cudaMemPoolPtrExportData *, void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemPoolExportPointer");
cudaError_t gemstone_fault_cudaMemPoolExportPointer(struct cudaMemPoolPtrExportData *, void *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemPoolExportToShareableHandle(void *, cudaMemPool_t, enum cudaMemAllocationHandleType, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemPoolExportToShareableHandle");
cudaError_t gemstone_fault_cudaMemPoolExportToShareableHandle(void *, cudaMemPool_t, enum cudaMemAllocationHandleType, unsigned int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemPoolGetAccess(enum cudaMemAccessFlags *, cudaMemPool_t, struct cudaMemLocation *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemPoolGetAccess");
cudaError_t gemstone_fault_cudaMemPoolGetAccess(enum cudaMemAccessFlags *, cudaMemPool_t, struct cudaMemLocation *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemPoolGetAttribute(cudaMemPool_t, enum cudaMemPoolAttr, void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemPoolGetAttribute");
cudaError_t gemstone_fault_cudaMemPoolGetAttribute(cudaMemPool_t, enum cudaMemPoolAttr, void *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemPoolImportFromShareableHandle(cudaMemPool_t *, void *, enum cudaMemAllocationHandleType, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemPoolImportFromShareableHandle");
cudaError_t gemstone_fault_cudaMemPoolImportFromShareableHandle(cudaMemPool_t *, void *, enum cudaMemAllocationHandleType, unsigned int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemPoolImportPointer(void **, cudaMemPool_t, struct cudaMemPoolPtrExportData *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemPoolImportPointer");
cudaError_t gemstone_fault_cudaMemPoolImportPointer(void **, cudaMemPool_t, struct cudaMemPoolPtrExportData *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemPoolSetAccess(cudaMemPool_t, const struct cudaMemAccessDesc *, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemPoolSetAccess");
cudaError_t gemstone_fault_cudaMemPoolSetAccess(cudaMemPool_t, const struct cudaMemAccessDesc *, size_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemPoolSetAttribute(cudaMemPool_t, enum cudaMemPoolAttr, void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemPoolSetAttribute");
cudaError_t gemstone_fault_cudaMemPoolSetAttribute(cudaMemPool_t, enum cudaMemPoolAttr, void *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemPoolTrimTo(cudaMemPool_t, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemPoolTrimTo");
cudaError_t gemstone_fault_cudaMemPoolTrimTo(cudaMemPool_t, size_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemPrefetchAsync(const void *, size_t, struct cudaMemLocation, unsigned int, cudaStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemPrefetchAsync");
cudaError_t gemstone_fault_cudaMemPrefetchAsync(const void *, size_t, struct cudaMemLocation, unsigned int, cudaStream_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemcpy(void *, const void *, size_t, enum cudaMemcpyKind) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemcpy");
cudaError_t gemstone_fault_cudaMemcpy(void *, const void *, size_t, enum cudaMemcpyKind) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemcpy2D(void *, size_t, const void *, size_t, size_t, size_t, enum cudaMemcpyKind) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemcpy2D");
cudaError_t gemstone_fault_cudaMemcpy2D(void *, size_t, const void *, size_t, size_t, size_t, enum cudaMemcpyKind) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemcpy2DArrayToArray(cudaArray_t, size_t, size_t, cudaArray_const_t, size_t, size_t, size_t, size_t, enum cudaMemcpyKind) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemcpy2DArrayToArray");
cudaError_t gemstone_fault_cudaMemcpy2DArrayToArray(cudaArray_t, size_t, size_t, cudaArray_const_t, size_t, size_t, size_t, size_t, enum cudaMemcpyKind) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemcpy2DAsync(void *, size_t, const void *, size_t, size_t, size_t, enum cudaMemcpyKind, cudaStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemcpy2DAsync");
cudaError_t gemstone_fault_cudaMemcpy2DAsync(void *, size_t, const void *, size_t, size_t, size_t, enum cudaMemcpyKind, cudaStream_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemcpy2DFromArray(void *, size_t, cudaArray_const_t, size_t, size_t, size_t, size_t, enum cudaMemcpyKind) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemcpy2DFromArray");
cudaError_t gemstone_fault_cudaMemcpy2DFromArray(void *, size_t, cudaArray_const_t, size_t, size_t, size_t, size_t, enum cudaMemcpyKind) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemcpy2DToArray(cudaArray_t, size_t, size_t, const void *, size_t, size_t, size_t, enum cudaMemcpyKind) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemcpy2DToArray");
cudaError_t gemstone_fault_cudaMemcpy2DToArray(cudaArray_t, size_t, size_t, const void *, size_t, size_t, size_t, enum cudaMemcpyKind) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemcpy2DToArrayAsync(cudaArray_t, size_t, size_t, const void *, size_t, size_t, size_t, enum cudaMemcpyKind, cudaStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemcpy2DToArrayAsync");
cudaError_t gemstone_fault_cudaMemcpy2DToArrayAsync(cudaArray_t, size_t, size_t, const void *, size_t, size_t, size_t, enum cudaMemcpyKind, cudaStream_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemcpy3D(const struct cudaMemcpy3DParms *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemcpy3D");
cudaError_t gemstone_fault_cudaMemcpy3D(const struct cudaMemcpy3DParms *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemcpy3DAsync(const struct cudaMemcpy3DParms *, cudaStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemcpy3DAsync");
cudaError_t gemstone_fault_cudaMemcpy3DAsync(const struct cudaMemcpy3DParms *, cudaStream_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemcpyAsync(void *, const void *, size_t, enum cudaMemcpyKind, cudaStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemcpyAsync");
cudaError_t gemstone_fault_cudaMemcpyAsync(void *, const void *, size_t, enum cudaMemcpyKind, cudaStream_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemcpyFromSymbol(void *, const void *, size_t, size_t, enum cudaMemcpyKind) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemcpyFromSymbol");
cudaError_t gemstone_fault_cudaMemcpyFromSymbol(void *, const void *, size_t, size_t, enum cudaMemcpyKind) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemcpyFromSymbolAsync(void *, const void *, size_t, size_t, enum cudaMemcpyKind, cudaStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemcpyFromSymbolAsync");
cudaError_t gemstone_fault_cudaMemcpyFromSymbolAsync(void *, const void *, size_t, size_t, enum cudaMemcpyKind, cudaStream_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemcpyPeer(void *, int, const void *, int, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemcpyPeer");
cudaError_t gemstone_fault_cudaMemcpyPeer(void *, int, const void *, int, size_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemcpyPeerAsync(void *, int, const void *, int, size_t, cudaStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemcpyPeerAsync");
cudaError_t gemstone_fault_cudaMemcpyPeerAsync(void *, int, const void *, int, size_t, cudaStream_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemcpyToArray(cudaArray_t, size_t, size_t, const void *, size_t, enum cudaMemcpyKind) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemcpyToArray");
cudaError_t gemstone_fault_cudaMemcpyToArray(cudaArray_t, size_t, size_t, const void *, size_t, enum cudaMemcpyKind) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemcpyToSymbol(const void *, const void *, size_t, size_t, enum cudaMemcpyKind) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemcpyToSymbol");
cudaError_t gemstone_fault_cudaMemcpyToSymbol(const void *, const void *, size_t, size_t, enum cudaMemcpyKind) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemcpyToSymbolAsync(const void *, const void *, size_t, size_t, enum cudaMemcpyKind, cudaStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemcpyToSymbolAsync");
cudaError_t gemstone_fault_cudaMemcpyToSymbolAsync(const void *, const void *, size_t, size_t, enum cudaMemcpyKind, cudaStream_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemset(void *, int, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemset");
cudaError_t gemstone_fault_cudaMemset(void *, int, size_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemset2D(void *, size_t, int, size_t, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemset2D");
cudaError_t gemstone_fault_cudaMemset2D(void *, size_t, int, size_t, size_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemset2DAsync(void *, size_t, int, size_t, size_t, cudaStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemset2DAsync");
cudaError_t gemstone_fault_cudaMemset2DAsync(void *, size_t, int, size_t, size_t, cudaStream_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaMemsetAsync(void *, int, size_t, cudaStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaMemsetAsync");
cudaError_t gemstone_fault_cudaMemsetAsync(void *, int, size_t, cudaStream_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaOccupancyAvailableDynamicSMemPerBlock(size_t *, const void *, int, int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaOccupancyAvailableDynamicSMemPerBlock");
cudaError_t gemstone_fault_cudaOccupancyAvailableDynamicSMemPerBlock(size_t *, const void *, int, int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaOccupancyMaxActiveBlocksPerMultiprocessor(int *, const void *, int, size_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaOccupancyMaxActiveBlocksPerMultiprocessor");
cudaError_t gemstone_fault_cudaOccupancyMaxActiveBlocksPerMultiprocessor(int *, const void *, int, size_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaOccupancyMaxActiveBlocksPerMultiprocessorWithFlags(int *, const void *, int, size_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaOccupancyMaxActiveBlocksPerMultiprocessorWithFlags");
cudaError_t gemstone_fault_cudaOccupancyMaxActiveBlocksPerMultiprocessorWithFlags(int *, const void *, int, size_t, unsigned int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaOccupancyMaxActiveClusters(int *, const void *, const cudaLaunchConfig_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaOccupancyMaxActiveClusters");
cudaError_t gemstone_fault_cudaOccupancyMaxActiveClusters(int *, const void *, const cudaLaunchConfig_t *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaOccupancyMaxPotentialClusterSize(int *, const void *, const cudaLaunchConfig_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaOccupancyMaxPotentialClusterSize");
cudaError_t gemstone_fault_cudaOccupancyMaxPotentialClusterSize(int *, const void *, const cudaLaunchConfig_t *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaPeekAtLastError() __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaPeekAtLastError");
cudaError_t gemstone_fault_cudaPeekAtLastError() { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaPointerGetAttributes(struct cudaPointerAttributes *, const void *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaPointerGetAttributes");
cudaError_t gemstone_fault_cudaPointerGetAttributes(struct cudaPointerAttributes *, const void *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaRuntimeGetVersion(int *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaRuntimeGetVersion");
cudaError_t gemstone_fault_cudaRuntimeGetVersion(int *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaSetDevice(int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaSetDevice");
cudaError_t gemstone_fault_cudaSetDevice(int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaSetDeviceFlags(unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaSetDeviceFlags");
cudaError_t gemstone_fault_cudaSetDeviceFlags(unsigned int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaSetValidDevices(int *, int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaSetValidDevices");
cudaError_t gemstone_fault_cudaSetValidDevices(int *, int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaSignalExternalSemaphoresAsync(const cudaExternalSemaphore_t *, const struct cudaExternalSemaphoreSignalParams *, unsigned int, cudaStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaSignalExternalSemaphoresAsync");
cudaError_t gemstone_fault_cudaSignalExternalSemaphoresAsync(const cudaExternalSemaphore_t *, const struct cudaExternalSemaphoreSignalParams *, unsigned int, cudaStream_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaStreamAddCallback(cudaStream_t, cudaStreamCallback_t, void *, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaStreamAddCallback");
cudaError_t gemstone_fault_cudaStreamAddCallback(cudaStream_t, cudaStreamCallback_t, void *, unsigned int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaStreamAttachMemAsync(cudaStream_t, void *, size_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaStreamAttachMemAsync");
cudaError_t gemstone_fault_cudaStreamAttachMemAsync(cudaStream_t, void *, size_t, unsigned int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaStreamBeginCapture(cudaStream_t, enum cudaStreamCaptureMode) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaStreamBeginCapture");
cudaError_t gemstone_fault_cudaStreamBeginCapture(cudaStream_t, enum cudaStreamCaptureMode) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaStreamBeginCaptureToGraph(cudaStream_t, cudaGraph_t, const cudaGraphNode_t *, const cudaGraphEdgeData *, size_t, enum cudaStreamCaptureMode) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaStreamBeginCaptureToGraph");
cudaError_t gemstone_fault_cudaStreamBeginCaptureToGraph(cudaStream_t, cudaGraph_t, const cudaGraphNode_t *, const cudaGraphEdgeData *, size_t, enum cudaStreamCaptureMode) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaStreamCopyAttributes(cudaStream_t, cudaStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaStreamCopyAttributes");
cudaError_t gemstone_fault_cudaStreamCopyAttributes(cudaStream_t, cudaStream_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaStreamCreate(cudaStream_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaStreamCreate");
cudaError_t gemstone_fault_cudaStreamCreate(cudaStream_t *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaStreamCreateWithFlags(cudaStream_t *, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaStreamCreateWithFlags");
cudaError_t gemstone_fault_cudaStreamCreateWithFlags(cudaStream_t *, unsigned int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaStreamCreateWithPriority(cudaStream_t *, unsigned int, int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaStreamCreateWithPriority");
cudaError_t gemstone_fault_cudaStreamCreateWithPriority(cudaStream_t *, unsigned int, int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaStreamDestroy(cudaStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaStreamDestroy");
cudaError_t gemstone_fault_cudaStreamDestroy(cudaStream_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaStreamEndCapture(cudaStream_t, cudaGraph_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaStreamEndCapture");
cudaError_t gemstone_fault_cudaStreamEndCapture(cudaStream_t, cudaGraph_t *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaStreamGetAttribute(cudaStream_t, cudaLaunchAttributeID, cudaLaunchAttributeValue *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaStreamGetAttribute");
cudaError_t gemstone_fault_cudaStreamGetAttribute(cudaStream_t, cudaLaunchAttributeID, cudaLaunchAttributeValue *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaStreamGetCaptureInfo(cudaStream_t, enum cudaStreamCaptureStatus *, unsigned long long *, cudaGraph_t *, const cudaGraphNode_t **, const cudaGraphEdgeData **, size_t *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaStreamGetCaptureInfo");
cudaError_t gemstone_fault_cudaStreamGetCaptureInfo(cudaStream_t, enum cudaStreamCaptureStatus *, unsigned long long *, cudaGraph_t *, const cudaGraphNode_t **, const cudaGraphEdgeData **, size_t *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaStreamGetFlags(cudaStream_t, unsigned int *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaStreamGetFlags");
cudaError_t gemstone_fault_cudaStreamGetFlags(cudaStream_t, unsigned int *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaStreamGetPriority(cudaStream_t, int *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaStreamGetPriority");
cudaError_t gemstone_fault_cudaStreamGetPriority(cudaStream_t, int *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaStreamIsCapturing(cudaStream_t, enum cudaStreamCaptureStatus *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaStreamIsCapturing");
cudaError_t gemstone_fault_cudaStreamIsCapturing(cudaStream_t, enum cudaStreamCaptureStatus *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaStreamQuery(cudaStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaStreamQuery");
cudaError_t gemstone_fault_cudaStreamQuery(cudaStream_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaStreamSetAttribute(cudaStream_t, cudaLaunchAttributeID, const cudaLaunchAttributeValue *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaStreamSetAttribute");
cudaError_t gemstone_fault_cudaStreamSetAttribute(cudaStream_t, cudaLaunchAttributeID, const cudaLaunchAttributeValue *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaStreamSynchronize(cudaStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaStreamSynchronize");
cudaError_t gemstone_fault_cudaStreamSynchronize(cudaStream_t) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaStreamUpdateCaptureDependencies(cudaStream_t, cudaGraphNode_t *, const cudaGraphEdgeData *, size_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaStreamUpdateCaptureDependencies");
cudaError_t gemstone_fault_cudaStreamUpdateCaptureDependencies(cudaStream_t, cudaGraphNode_t *, const cudaGraphEdgeData *, size_t, unsigned int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaStreamWaitEvent(cudaStream_t, cudaEvent_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaStreamWaitEvent");
cudaError_t gemstone_fault_cudaStreamWaitEvent(cudaStream_t, cudaEvent_t, unsigned int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaThreadExchangeStreamCaptureMode(enum cudaStreamCaptureMode *) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaThreadExchangeStreamCaptureMode");
cudaError_t gemstone_fault_cudaThreadExchangeStreamCaptureMode(enum cudaStreamCaptureMode *) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaUserObjectCreate(cudaUserObject_t *, void *, cudaHostFn_t, unsigned int, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaUserObjectCreate");
cudaError_t gemstone_fault_cudaUserObjectCreate(cudaUserObject_t *, void *, cudaHostFn_t, unsigned int, unsigned int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaUserObjectRelease(cudaUserObject_t, unsigned int) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaUserObjectRelease");
cudaError_t gemstone_fault_cudaUserObjectRelease(cudaUserObject_t, unsigned int) { gemstone::fault::raise(); }
cudaError_t gemstone_fault_cudaWaitExternalSemaphoresAsync(const cudaExternalSemaphore_t *, const struct cudaExternalSemaphoreWaitParams *, unsigned int, cudaStream_t) __asm__(GEMSTONE_ASM_PREFIX GEMSTONE_FAULT_LABEL "cudaWaitExternalSemaphoresAsync");
cudaError_t gemstone_fault_cudaWaitExternalSemaphoresAsync(const cudaExternalSemaphore_t *, const struct cudaExternalSemaphoreWaitParams *, unsigned int, cudaStream_t) { gemstone::fault::raise(); }
}
