/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#include <gemstone/boundary.hpp>

#include "gemstone_cuda_boundaries.h"

extern "C" {
cudaError_t gemstone_boundary___cudaGetKernel(cudaKernel_t * p0, const void * p1) noexcept {
  try { return __cudaGetKernel(p0, p1); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary___cudaLaunchKernel(cudaKernel_t p0, dim3 p1, dim3 p2, void ** p3, size_t p4, cudaStream_t p5) noexcept {
  try { return __cudaLaunchKernel(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary___cudaPopCallConfiguration(dim3 * p0, dim3 * p1, size_t * p2, void * p3) noexcept {
  try { return __cudaPopCallConfiguration(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

unsigned gemstone_boundary___cudaPushCallConfiguration(dim3 p0, dim3 p1, size_t p2, CUstream_st * p3) noexcept {
  try { return __cudaPushCallConfiguration(p0, p1, p2, p3); } catch (...) { gemstone::boundary::unreportable(); }
}

void **gemstone_boundary___cudaRegisterFatBinary(void * p0) noexcept {
  try { return __cudaRegisterFatBinary(p0); } catch (...) { return {}; }
}

void gemstone_boundary___cudaRegisterFatBinaryEnd(void ** p0) noexcept {
  try { __cudaRegisterFatBinaryEnd(p0); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary___cudaRegisterFunction(void ** p0, const char * p1, char * p2, const char * p3, int p4, uint3 * p5, uint3 * p6, dim3 * p7, dim3 * p8, int * p9) noexcept {
  try { __cudaRegisterFunction(p0, p1, p2, p3, p4, p5, p6, p7, p8, p9); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary___cudaRegisterVar(void ** p0, const char * p1, char * p2, const char * p3, int p4, size_t p5, int p6, int p7) noexcept {
  try { __cudaRegisterVar(p0, p1, p2, p3, p4, p5, p6, p7); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary___cudaUnregisterFatBinary(void ** p0) noexcept {
  try { __cudaUnregisterFatBinary(p0); } catch (...) { gemstone::boundary::unreportable(); }
}

CUresult gemstone_boundary_cuArray3DCreate(CUarray * p0, const CUDA_ARRAY3D_DESCRIPTOR_v1 * p1) noexcept {
  try { return cuArray3DCreate(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuArray3DCreate_v2(CUarray * p0, const CUDA_ARRAY3D_DESCRIPTOR * p1) noexcept {
  try { return cuArray3DCreate_v2(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuArray3DGetDescriptor(CUDA_ARRAY3D_DESCRIPTOR_v1 * p0, CUarray p1) noexcept {
  try { return cuArray3DGetDescriptor(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuArray3DGetDescriptor_v2(CUDA_ARRAY3D_DESCRIPTOR * p0, CUarray p1) noexcept {
  try { return cuArray3DGetDescriptor_v2(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuArrayCreate(CUarray * p0, const CUDA_ARRAY_DESCRIPTOR_v1 * p1) noexcept {
  try { return cuArrayCreate(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuArrayCreate_v2(CUarray * p0, const CUDA_ARRAY_DESCRIPTOR * p1) noexcept {
  try { return cuArrayCreate_v2(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuArrayDestroy(CUarray p0) noexcept {
  try { return cuArrayDestroy(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuArrayGetDescriptor(CUDA_ARRAY_DESCRIPTOR_v1 * p0, CUarray p1) noexcept {
  try { return cuArrayGetDescriptor(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuArrayGetDescriptor_v2(CUDA_ARRAY_DESCRIPTOR * p0, CUarray p1) noexcept {
  try { return cuArrayGetDescriptor_v2(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuCtxCreate_v2(CUcontext * p0, unsigned p1, CUdevice p2) noexcept {
  try { return cuCtxCreate_v2(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuCtxCreate_v3(CUcontext * p0, CUexecAffinityParam * p1, int p2, unsigned p3, CUdevice p4) noexcept {
  try { return cuCtxCreate_v3(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuCtxCreate_v4(CUcontext * p0, CUctxCreateParams * p1, unsigned int p2, CUdevice p3) noexcept {
  try { return cuCtxCreate_v4(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuCtxDestroy_v2(CUcontext p0) noexcept {
  try { return cuCtxDestroy_v2(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuCtxDisablePeerAccess(CUcontext p0) noexcept {
  try { return cuCtxDisablePeerAccess(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuCtxEnablePeerAccess(CUcontext p0, unsigned int p1) noexcept {
  try { return cuCtxEnablePeerAccess(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuCtxGetApiVersion(CUcontext p0, unsigned int * p1) noexcept {
  try { return cuCtxGetApiVersion(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuCtxGetCacheConfig(CUfunc_cache * p0) noexcept {
  try { return cuCtxGetCacheConfig(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuCtxGetCurrent(CUcontext * p0) noexcept {
  try { return cuCtxGetCurrent(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuCtxGetDevice(CUdevice * p0) noexcept {
  try { return cuCtxGetDevice(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuCtxGetDevice_v2(CUdevice * p0, CUcontext p1) noexcept {
  try { return cuCtxGetDevice_v2(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuCtxGetFlags(unsigned int * p0) noexcept {
  try { return cuCtxGetFlags(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuCtxGetId(CUcontext p0, unsigned long long * p1) noexcept {
  try { return cuCtxGetId(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuCtxGetLimit(size_t * p0, CUlimit p1) noexcept {
  try { return cuCtxGetLimit(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuCtxGetSharedMemConfig(CUsharedconfig * p0) noexcept {
  try { return cuCtxGetSharedMemConfig(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuCtxGetStreamPriorityRange(int * p0, int * p1) noexcept {
  try { return cuCtxGetStreamPriorityRange(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuCtxPopCurrent_v2(CUcontext * p0) noexcept {
  try { return cuCtxPopCurrent_v2(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuCtxPushCurrent_v2(CUcontext p0) noexcept {
  try { return cuCtxPushCurrent_v2(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuCtxRecordEvent(CUcontext p0, CUevent p1) noexcept {
  try { return cuCtxRecordEvent(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuCtxResetPersistingL2Cache() noexcept {
  try { return cuCtxResetPersistingL2Cache(); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuCtxSetCacheConfig(CUfunc_cache p0) noexcept {
  try { return cuCtxSetCacheConfig(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuCtxSetCurrent(CUcontext p0) noexcept {
  try { return cuCtxSetCurrent(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuCtxSetLimit(CUlimit p0, size_t p1) noexcept {
  try { return cuCtxSetLimit(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuCtxSetSharedMemConfig(CUsharedconfig p0) noexcept {
  try { return cuCtxSetSharedMemConfig(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuCtxSynchronize() noexcept {
  try { return cuCtxSynchronize(); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuCtxSynchronize_v2(CUcontext p0) noexcept {
  try { return cuCtxSynchronize_v2(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuCtxWaitEvent(CUcontext p0, CUevent p1) noexcept {
  try { return cuCtxWaitEvent(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuDeviceCanAccessPeer(int * p0, CUdevice p1, CUdevice p2) noexcept {
  try { return cuDeviceCanAccessPeer(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuDeviceComputeCapability(int * p0, int * p1, CUdevice p2) noexcept {
  try { return cuDeviceComputeCapability(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuDeviceGet(CUdevice * p0, int p1) noexcept {
  try { return cuDeviceGet(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuDeviceGetAttribute(int * p0, CUdevice_attribute p1, CUdevice p2) noexcept {
  try { return cuDeviceGetAttribute(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuDeviceGetByPCIBusId(CUdevice * p0, const char * p1) noexcept {
  try { return cuDeviceGetByPCIBusId(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuDeviceGetCount(int * p0) noexcept {
  try { return cuDeviceGetCount(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuDeviceGetDefaultMemPool(CUmemoryPool * p0, CUdevice p1) noexcept {
  try { return cuDeviceGetDefaultMemPool(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuDeviceGetGraphMemAttribute(CUdevice p0, CUgraphMem_attribute p1, void * p2) noexcept {
  try { return cuDeviceGetGraphMemAttribute(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuDeviceGetHostAtomicCapabilities(unsigned int * p0, const CUatomicOperation * p1, unsigned int p2, CUdevice p3) noexcept {
  try { return cuDeviceGetHostAtomicCapabilities(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuDeviceGetMemPool(CUmemoryPool * p0, CUdevice p1) noexcept {
  try { return cuDeviceGetMemPool(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuDeviceGetName(char * p0, int p1, CUdevice p2) noexcept {
  try { return cuDeviceGetName(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuDeviceGetP2PAtomicCapabilities(unsigned int * p0, const CUatomicOperation * p1, unsigned int p2, CUdevice p3, CUdevice p4) noexcept {
  try { return cuDeviceGetP2PAtomicCapabilities(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuDeviceGetP2PAttribute(int * p0, CUdevice_P2PAttribute p1, CUdevice p2, CUdevice p3) noexcept {
  try { return cuDeviceGetP2PAttribute(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuDeviceGetPCIBusId(char * p0, int p1, CUdevice p2) noexcept {
  try { return cuDeviceGetPCIBusId(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuDeviceGetProperties(CUdevprop * p0, CUdevice p1) noexcept {
  try { return cuDeviceGetProperties(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuDeviceGetTexture1DLinearMaxWidth(size_t * p0, CUarray_format p1, unsigned int p2, CUdevice p3) noexcept {
  try { return cuDeviceGetTexture1DLinearMaxWidth(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuDeviceGetUuid_v2(CUuuid * p0, CUdevice p1) noexcept {
  try { return cuDeviceGetUuid_v2(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuDeviceGraphMemTrim(CUdevice p0) noexcept {
  try { return cuDeviceGraphMemTrim(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuDevicePrimaryCtxGetState(CUdevice p0, unsigned int * p1, int * p2) noexcept {
  try { return cuDevicePrimaryCtxGetState(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuDevicePrimaryCtxRelease_v2(CUdevice p0) noexcept {
  try { return cuDevicePrimaryCtxRelease_v2(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuDevicePrimaryCtxReset_v2(CUdevice p0) noexcept {
  try { return cuDevicePrimaryCtxReset_v2(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuDevicePrimaryCtxRetain(CUcontext * p0, CUdevice p1) noexcept {
  try { return cuDevicePrimaryCtxRetain(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuDevicePrimaryCtxSetFlags_v2(CUdevice p0, unsigned int p1) noexcept {
  try { return cuDevicePrimaryCtxSetFlags_v2(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuDeviceSetMemPool(CUdevice p0, CUmemoryPool p1) noexcept {
  try { return cuDeviceSetMemPool(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuDeviceTotalMem(unsigned * p0, CUdevice p1) noexcept {
  try { return cuDeviceTotalMem(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuDeviceTotalMem_v2(size_t * p0, CUdevice p1) noexcept {
  try { return cuDeviceTotalMem_v2(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuDriverGetVersion(int * p0) noexcept {
  try { return cuDriverGetVersion(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuEventCreate(CUevent * p0, unsigned int p1) noexcept {
  try { return cuEventCreate(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuEventDestroy_v2(CUevent p0) noexcept {
  try { return cuEventDestroy_v2(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuEventElapsedTime_v2(float * p0, CUevent p1, CUevent p2) noexcept {
  try { return cuEventElapsedTime_v2(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuEventQuery(CUevent p0) noexcept {
  try { return cuEventQuery(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuEventRecord(CUevent p0, CUstream p1) noexcept {
  try { return cuEventRecord(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuEventRecordWithFlags(CUevent p0, CUstream p1, unsigned int p2) noexcept {
  try { return cuEventRecordWithFlags(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuEventSynchronize(CUevent p0) noexcept {
  try { return cuEventSynchronize(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuFlushGPUDirectRDMAWrites(CUflushGPUDirectRDMAWritesTarget p0, CUflushGPUDirectRDMAWritesScope p1) noexcept {
  try { return cuFlushGPUDirectRDMAWrites(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuFuncGetAttribute(int * p0, CUfunction_attribute p1, CUfunction p2) noexcept {
  try { return cuFuncGetAttribute(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuFuncGetParamCount(CUfunction p0, size_t * p1) noexcept {
  try { return cuFuncGetParamCount(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuFuncGetParamInfo(CUfunction p0, size_t p1, size_t * p2, size_t * p3) noexcept {
  try { return cuFuncGetParamInfo(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuFuncSetAttribute(CUfunction p0, CUfunction_attribute p1, int p2) noexcept {
  try { return cuFuncSetAttribute(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuFuncSetCacheConfig(CUfunction p0, CUfunc_cache p1) noexcept {
  try { return cuFuncSetCacheConfig(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuFuncSetSharedMemConfig(CUfunction p0, CUsharedconfig p1) noexcept {
  try { return cuFuncSetSharedMemConfig(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuGetErrorName(CUresult p0, const char ** p1) noexcept {
  try { return cuGetErrorName(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuGetErrorString(CUresult p0, const char ** p1) noexcept {
  try { return cuGetErrorString(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuGetExportTable(const void ** p0, const CUuuid * p1) noexcept {
  try { return cuGetExportTable(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuGetProcAddress(const char * p0, void ** p1, int p2, cuuint64_t p3) noexcept {
  try { return cuGetProcAddress(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuGetProcAddress_v2(const char * p0, void ** p1, int p2, cuuint64_t p3, CUdriverProcAddressQueryResult * p4) noexcept {
  try { return cuGetProcAddress_v2(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuGraphAddDependencies_v2(CUgraph p0, const CUgraphNode * p1, const CUgraphNode * p2, const CUgraphEdgeData * p3, size_t p4) noexcept {
  try { return cuGraphAddDependencies_v2(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuGraphAddEmptyNode(CUgraphNode * p0, CUgraph p1, const CUgraphNode * p2, size_t p3) noexcept {
  try { return cuGraphAddEmptyNode(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuGraphAddHostNode(CUgraphNode * p0, CUgraph p1, const CUgraphNode * p2, size_t p3, const CUDA_HOST_NODE_PARAMS * p4) noexcept {
  try { return cuGraphAddHostNode(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuGraphAddKernelNode(CUgraphNode * p0, CUgraph p1, const CUgraphNode * p2, size_t p3, const CUDA_KERNEL_NODE_PARAMS_v1 * p4) noexcept {
  try { return cuGraphAddKernelNode(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuGraphAddKernelNode_v2(CUgraphNode * p0, CUgraph p1, const CUgraphNode * p2, size_t p3, const CUDA_KERNEL_NODE_PARAMS * p4) noexcept {
  try { return cuGraphAddKernelNode_v2(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuGraphAddMemcpyNode(CUgraphNode * p0, CUgraph p1, const CUgraphNode * p2, size_t p3, const CUDA_MEMCPY3D * p4, CUcontext p5) noexcept {
  try { return cuGraphAddMemcpyNode(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuGraphAddMemsetNode(CUgraphNode * p0, CUgraph p1, const CUgraphNode * p2, size_t p3, const CUDA_MEMSET_NODE_PARAMS * p4, CUcontext p5) noexcept {
  try { return cuGraphAddMemsetNode(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuGraphClone(CUgraph * p0, CUgraph p1) noexcept {
  try { return cuGraphClone(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuGraphCreate(CUgraph * p0, unsigned int p1) noexcept {
  try { return cuGraphCreate(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuGraphDebugDotPrint(CUgraph p0, const char * p1, unsigned int p2) noexcept {
  try { return cuGraphDebugDotPrint(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuGraphDestroy(CUgraph p0) noexcept {
  try { return cuGraphDestroy(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuGraphExecDestroy(CUgraphExec p0) noexcept {
  try { return cuGraphExecDestroy(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuGraphExecKernelNodeSetParams(CUgraphExec p0, CUgraphNode p1, const CUDA_KERNEL_NODE_PARAMS_v1 * p2) noexcept {
  try { return cuGraphExecKernelNodeSetParams(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuGraphExecKernelNodeSetParams_v2(CUgraphExec p0, CUgraphNode p1, const CUDA_KERNEL_NODE_PARAMS * p2) noexcept {
  try { return cuGraphExecKernelNodeSetParams_v2(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuGraphExecUpdate(CUgraphExec p0, CUgraph p1, CUgraphNode * p2, CUgraphExecUpdateResult * p3) noexcept {
  try { return cuGraphExecUpdate(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuGraphExecUpdate_v2(CUgraphExec p0, CUgraph p1, CUgraphExecUpdateResultInfo * p2) noexcept {
  try { return cuGraphExecUpdate_v2(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuGraphGetNodes(CUgraph p0, CUgraphNode * p1, size_t * p2) noexcept {
  try { return cuGraphGetNodes(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuGraphGetRootNodes(CUgraph p0, CUgraphNode * p1, size_t * p2) noexcept {
  try { return cuGraphGetRootNodes(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuGraphInstantiate(CUgraphExec * p0, CUgraph p1, CUgraphNode * p2, char * p3, size_t p4) noexcept {
  try { return cuGraphInstantiate(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuGraphInstantiateWithFlags(CUgraphExec * p0, CUgraph p1, unsigned long long p2) noexcept {
  try { return cuGraphInstantiateWithFlags(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuGraphInstantiateWithParams(CUgraphExec * p0, CUgraph p1, CUDA_GRAPH_INSTANTIATE_PARAMS * p2) noexcept {
  try { return cuGraphInstantiateWithParams(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuGraphInstantiate_v2(CUgraphExec * p0, CUgraph p1, CUgraphNode * p2, char * p3, size_t p4) noexcept {
  try { return cuGraphInstantiate_v2(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuGraphKernelNodeGetParams_v2(CUgraphNode p0, CUDA_KERNEL_NODE_PARAMS * p1) noexcept {
  try { return cuGraphKernelNodeGetParams_v2(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuGraphLaunch(CUgraphExec p0, CUstream p1) noexcept {
  try { return cuGraphLaunch(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuGraphMemAllocNodeGetParams(CUgraphNode p0, CUDA_MEM_ALLOC_NODE_PARAMS * p1) noexcept {
  try { return cuGraphMemAllocNodeGetParams(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuGraphNodeGetType(CUgraphNode p0, CUgraphNodeType * p1) noexcept {
  try { return cuGraphNodeGetType(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuGraphUpload(CUgraphExec p0, CUstream p1) noexcept {
  try { return cuGraphUpload(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuInit(unsigned int p0) noexcept {
  try { return cuInit(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuIpcCloseMemHandle(CUdeviceptr p0) noexcept {
  try { return cuIpcCloseMemHandle(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuIpcGetMemHandle(CUipcMemHandle * p0, CUdeviceptr p1) noexcept {
  try { return cuIpcGetMemHandle(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuIpcOpenMemHandle_v2(CUdeviceptr * p0, CUipcMemHandle p1, unsigned int p2) noexcept {
  try { return cuIpcOpenMemHandle_v2(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuKernelGetAttribute(int * p0, CUfunction_attribute p1, CUkernel p2, CUdevice p3) noexcept {
  try { return cuKernelGetAttribute(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuKernelGetFunction(CUfunction * p0, CUkernel p1) noexcept {
  try { return cuKernelGetFunction(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuKernelSetAttribute(CUfunction_attribute p0, int p1, CUkernel p2, CUdevice p3) noexcept {
  try { return cuKernelSetAttribute(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuKernelSetCacheConfig(CUkernel p0, CUfunc_cache p1, CUdevice p2) noexcept {
  try { return cuKernelSetCacheConfig(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuLaunchCooperativeKernel(CUfunction p0, unsigned int p1, unsigned int p2, unsigned int p3, unsigned int p4, unsigned int p5, unsigned int p6, unsigned int p7, CUstream p8, void ** p9) noexcept {
  try { return cuLaunchCooperativeKernel(p0, p1, p2, p3, p4, p5, p6, p7, p8, p9); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuLaunchHostFunc(CUstream p0, CUhostFn p1, void * p2) noexcept {
  try { return cuLaunchHostFunc(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuLaunchHostFunc_v2(CUstream p0, CUhostFn p1, void * p2, unsigned int p3) noexcept {
  try { return cuLaunchHostFunc_v2(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuLaunchKernel(CUfunction p0, unsigned int p1, unsigned int p2, unsigned int p3, unsigned int p4, unsigned int p5, unsigned int p6, unsigned int p7, CUstream p8, void ** p9, void ** p10) noexcept {
  try { return cuLaunchKernel(p0, p1, p2, p3, p4, p5, p6, p7, p8, p9, p10); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuLaunchKernelEx(const CUlaunchConfig * p0, CUfunction p1, void ** p2, void ** p3) noexcept {
  try { return cuLaunchKernelEx(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuLaunchKernel_ptsz(CUfunction p0, unsigned int p1, unsigned int p2, unsigned int p3, unsigned int p4, unsigned int p5, unsigned int p6, unsigned int p7, CUstream p8, void ** p9, void ** p10) noexcept {
  try { return cuLaunchKernel_ptsz(p0, p1, p2, p3, p4, p5, p6, p7, p8, p9, p10); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuLibraryGetGlobal(CUdeviceptr * p0, size_t * p1, CUlibrary p2, const char * p3) noexcept {
  try { return cuLibraryGetGlobal(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuLibraryGetKernel(CUkernel * p0, CUlibrary p1, const char * p2) noexcept {
  try { return cuLibraryGetKernel(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuLibraryGetManaged(CUdeviceptr * p0, size_t * p1, CUlibrary p2, const char * p3) noexcept {
  try { return cuLibraryGetManaged(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuLibraryGetModule(CUmodule * p0, CUlibrary p1) noexcept {
  try { return cuLibraryGetModule(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuLibraryLoadData(CUlibrary * p0, const void * p1, CUjit_option * p2, void ** p3, unsigned int p4, CUlibraryOption * p5, void ** p6, unsigned int p7) noexcept {
  try { return cuLibraryLoadData(p0, p1, p2, p3, p4, p5, p6, p7); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuLibraryUnload(CUlibrary p0) noexcept {
  try { return cuLibraryUnload(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuLinkAddData_v2(CUlinkState p0, CUjitInputType p1, void * p2, size_t p3, const char * p4, unsigned int p5, CUjit_option * p6, void ** p7) noexcept {
  try { return cuLinkAddData_v2(p0, p1, p2, p3, p4, p5, p6, p7); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuLinkAddFile_v2(CUlinkState p0, CUjitInputType p1, const char * p2, unsigned int p3, CUjit_option * p4, void ** p5) noexcept {
  try { return cuLinkAddFile_v2(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuLinkComplete(CUlinkState p0, void ** p1, size_t * p2) noexcept {
  try { return cuLinkComplete(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuLinkCreate_v2(unsigned int p0, CUjit_option * p1, void ** p2, CUlinkState * p3) noexcept {
  try { return cuLinkCreate_v2(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuLinkDestroy(CUlinkState p0) noexcept {
  try { return cuLinkDestroy(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuLogsCurrent(CUlogIterator * p0, unsigned int p1) noexcept {
  try { return cuLogsCurrent(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuLogsDumpToMemory(CUlogIterator * p0, char * p1, size_t * p2, unsigned int p3) noexcept {
  try { return cuLogsDumpToMemory(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuLogsRegisterCallback(CUlogsCallback p0, void * p1, CUlogsCallbackHandle * p2) noexcept {
  try { return cuLogsRegisterCallback(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuLogsUnregisterCallback(CUlogsCallbackHandle p0) noexcept {
  try { return cuLogsUnregisterCallback(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemAdvise(CUdeviceptr p0, size_t p1, CUmem_advise p2, CUdevice p3) noexcept {
  try { return cuMemAdvise(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemAllocAsync(CUdeviceptr * p0, size_t p1, CUstream p2) noexcept {
  try { return cuMemAllocAsync(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemAllocFromPoolAsync(CUdeviceptr * p0, size_t p1, CUmemoryPool p2, CUstream p3) noexcept {
  try { return cuMemAllocFromPoolAsync(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemAllocHost(void ** p0, unsigned p1) noexcept {
  try { return cuMemAllocHost(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemAllocHost_v2(void ** p0, size_t p1) noexcept {
  try { return cuMemAllocHost_v2(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemAllocManaged(CUdeviceptr * p0, size_t p1, unsigned int p2) noexcept {
  try { return cuMemAllocManaged(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemAllocPitch_v2(CUdeviceptr * p0, size_t * p1, size_t p2, size_t p3, unsigned int p4) noexcept {
  try { return cuMemAllocPitch_v2(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemAlloc_v2(CUdeviceptr * p0, size_t p1) noexcept {
  try { return cuMemAlloc_v2(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemFreeAsync(CUdeviceptr p0, CUstream p1) noexcept {
  try { return cuMemFreeAsync(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemFreeHost(void * p0) noexcept {
  try { return cuMemFreeHost(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemFree_v2(CUdeviceptr p0) noexcept {
  try { return cuMemFree_v2(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemGetAddressRange_v2(CUdeviceptr * p0, size_t * p1, CUdeviceptr p2) noexcept {
  try { return cuMemGetAddressRange_v2(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemGetAllocationGranularity(size_t * p0, const CUmemAllocationProp * p1, CUmemAllocationGranularity_flags p2) noexcept {
  try { return cuMemGetAllocationGranularity(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemGetDefaultMemPool(CUmemoryPool * p0, CUmemLocation * p1, CUmemAllocationType p2) noexcept {
  try { return cuMemGetDefaultMemPool(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemGetInfo(unsigned int * p0, unsigned int * p1) noexcept {
  try { return cuMemGetInfo(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemGetInfo_v2(size_t * p0, size_t * p1) noexcept {
  try { return cuMemGetInfo_v2(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemHostAlloc(void ** p0, size_t p1, unsigned int p2) noexcept {
  try { return cuMemHostAlloc(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemHostGetDevicePointer_v2(CUdeviceptr * p0, void * p1, unsigned int p2) noexcept {
  try { return cuMemHostGetDevicePointer_v2(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemHostGetFlags(unsigned int * p0, void * p1) noexcept {
  try { return cuMemHostGetFlags(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemHostRegister_v2(void * p0, size_t p1, unsigned int p2) noexcept {
  try { return cuMemHostRegister_v2(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemHostUnregister(void * p0) noexcept {
  try { return cuMemHostUnregister(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemPoolCreate(CUmemoryPool * p0, const CUmemPoolProps * p1) noexcept {
  try { return cuMemPoolCreate(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemPoolDestroy(CUmemoryPool p0) noexcept {
  try { return cuMemPoolDestroy(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemPoolGetAttribute(CUmemoryPool p0, CUmemPool_attribute p1, void * p2) noexcept {
  try { return cuMemPoolGetAttribute(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemPoolSetAttribute(CUmemoryPool p0, CUmemPool_attribute p1, void * p2) noexcept {
  try { return cuMemPoolSetAttribute(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemPoolTrimTo(CUmemoryPool p0, size_t p1) noexcept {
  try { return cuMemPoolTrimTo(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemPrefetchAsync(CUdeviceptr p0, size_t p1, CUdevice p2, CUstream p3) noexcept {
  try { return cuMemPrefetchAsync(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemSetMemPool(CUmemLocation * p0, CUmemAllocationType p1, CUmemoryPool p2) noexcept {
  try { return cuMemSetMemPool(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemcpy(CUdeviceptr p0, CUdeviceptr p1, size_t p2) noexcept {
  try { return cuMemcpy(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemcpy2D(const CUDA_MEMCPY2D_v1 * p0) noexcept {
  try { return cuMemcpy2D(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemcpy2DAsync(const CUDA_MEMCPY2D_v1 * p0, CUstream p1) noexcept {
  try { return cuMemcpy2DAsync(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemcpy2DAsync_v2(const CUDA_MEMCPY2D * p0, CUstream p1) noexcept {
  try { return cuMemcpy2DAsync_v2(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemcpy2D_v2(const CUDA_MEMCPY2D * p0) noexcept {
  try { return cuMemcpy2D_v2(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemcpy3D(const CUDA_MEMCPY3D_v1 * p0) noexcept {
  try { return cuMemcpy3D(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemcpy3DAsync(const CUDA_MEMCPY3D_v1 * p0, CUstream p1) noexcept {
  try { return cuMemcpy3DAsync(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemcpy3DAsync_v2(const CUDA_MEMCPY3D * p0, CUstream p1) noexcept {
  try { return cuMemcpy3DAsync_v2(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemcpy3D_v2(const CUDA_MEMCPY3D * p0) noexcept {
  try { return cuMemcpy3D_v2(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemcpyAsync(CUdeviceptr p0, CUdeviceptr p1, size_t p2, CUstream p3) noexcept {
  try { return cuMemcpyAsync(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemcpyAtoHAsync_v2(void * p0, CUarray p1, size_t p2, size_t p3, CUstream p4) noexcept {
  try { return cuMemcpyAtoHAsync_v2(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemcpyAtoH_v2(void * p0, CUarray p1, size_t p2, size_t p3) noexcept {
  try { return cuMemcpyAtoH_v2(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemcpyDtoDAsync_v2(CUdeviceptr p0, CUdeviceptr p1, size_t p2, CUstream p3) noexcept {
  try { return cuMemcpyDtoDAsync_v2(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemcpyDtoD_v2(CUdeviceptr p0, CUdeviceptr p1, size_t p2) noexcept {
  try { return cuMemcpyDtoD_v2(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemcpyDtoHAsync_v2(void * p0, CUdeviceptr p1, size_t p2, CUstream p3) noexcept {
  try { return cuMemcpyDtoHAsync_v2(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemcpyDtoH_v2(void * p0, CUdeviceptr p1, size_t p2) noexcept {
  try { return cuMemcpyDtoH_v2(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemcpyHtoAAsync_v2(CUarray p0, size_t p1, const void * p2, size_t p3, CUstream p4) noexcept {
  try { return cuMemcpyHtoAAsync_v2(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemcpyHtoA_v2(CUarray p0, size_t p1, const void * p2, size_t p3) noexcept {
  try { return cuMemcpyHtoA_v2(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemcpyHtoDAsync_v2(CUdeviceptr p0, const void * p1, size_t p2, CUstream p3) noexcept {
  try { return cuMemcpyHtoDAsync_v2(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemcpyHtoD_v2(CUdeviceptr p0, const void * p1, size_t p2) noexcept {
  try { return cuMemcpyHtoD_v2(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemcpyPeer(CUdeviceptr p0, CUcontext p1, CUdeviceptr p2, CUcontext p3, size_t p4) noexcept {
  try { return cuMemcpyPeer(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemcpyPeerAsync(CUdeviceptr p0, CUcontext p1, CUdeviceptr p2, CUcontext p3, size_t p4, CUstream p5) noexcept {
  try { return cuMemcpyPeerAsync(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemsetD16Async(CUdeviceptr p0, unsigned short p1, size_t p2, CUstream p3) noexcept {
  try { return cuMemsetD16Async(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemsetD16_v2(CUdeviceptr p0, unsigned short p1, size_t p2) noexcept {
  try { return cuMemsetD16_v2(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemsetD2D16Async(CUdeviceptr p0, size_t p1, unsigned short p2, size_t p3, size_t p4, CUstream p5) noexcept {
  try { return cuMemsetD2D16Async(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemsetD2D16_v2(CUdeviceptr p0, size_t p1, unsigned short p2, size_t p3, size_t p4) noexcept {
  try { return cuMemsetD2D16_v2(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemsetD2D32Async(CUdeviceptr p0, size_t p1, unsigned int p2, size_t p3, size_t p4, CUstream p5) noexcept {
  try { return cuMemsetD2D32Async(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemsetD2D32_v2(CUdeviceptr p0, size_t p1, unsigned int p2, size_t p3, size_t p4) noexcept {
  try { return cuMemsetD2D32_v2(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemsetD2D8Async(CUdeviceptr p0, size_t p1, unsigned char p2, size_t p3, size_t p4, CUstream p5) noexcept {
  try { return cuMemsetD2D8Async(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemsetD2D8_v2(CUdeviceptr p0, size_t p1, unsigned char p2, size_t p3, size_t p4) noexcept {
  try { return cuMemsetD2D8_v2(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemsetD32Async(CUdeviceptr p0, unsigned int p1, size_t p2, CUstream p3) noexcept {
  try { return cuMemsetD32Async(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemsetD32_v2(CUdeviceptr p0, unsigned int p1, size_t p2) noexcept {
  try { return cuMemsetD32_v2(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemsetD8Async(CUdeviceptr p0, unsigned char p1, size_t p2, CUstream p3) noexcept {
  try { return cuMemsetD8Async(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMemsetD8_v2(CUdeviceptr p0, unsigned char p1, size_t p2) noexcept {
  try { return cuMemsetD8_v2(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMipmappedArrayCreate(CUmipmappedArray * p0, const CUDA_ARRAY3D_DESCRIPTOR * p1, unsigned int p2) noexcept {
  try { return cuMipmappedArrayCreate(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMipmappedArrayDestroy(CUmipmappedArray p0) noexcept {
  try { return cuMipmappedArrayDestroy(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuMipmappedArrayGetLevel(CUarray * p0, CUmipmappedArray p1, unsigned int p2) noexcept {
  try { return cuMipmappedArrayGetLevel(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuModuleGetFunction(CUfunction * p0, CUmodule p1, const char * p2) noexcept {
  try { return cuModuleGetFunction(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuModuleGetGlobal(CUdeviceptr_v1 * p0, unsigned * p1, CUmodule p2, const char * p3) noexcept {
  try { return cuModuleGetGlobal(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuModuleGetGlobal_v2(CUdeviceptr * p0, size_t * p1, CUmodule p2, const char * p3) noexcept {
  try { return cuModuleGetGlobal_v2(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuModuleGetLoadingMode(CUmoduleLoadingMode * p0) noexcept {
  try { return cuModuleGetLoadingMode(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuModuleGetSurfRef(CUsurfref * p0, CUmodule p1, const char * p2) noexcept {
  try { return cuModuleGetSurfRef(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuModuleGetTexRef(CUtexref * p0, CUmodule p1, const char * p2) noexcept {
  try { return cuModuleGetTexRef(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuModuleLoadData(CUmodule * p0, const void * p1) noexcept {
  try { return cuModuleLoadData(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuModuleLoadDataEx(CUmodule * p0, const void * p1, unsigned int p2, CUjit_option * p3, void ** p4) noexcept {
  try { return cuModuleLoadDataEx(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuModuleLoadFatBinary(CUmodule * p0, const void * p1) noexcept {
  try { return cuModuleLoadFatBinary(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuModuleUnload(CUmodule p0) noexcept {
  try { return cuModuleUnload(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuOccupancyAvailableDynamicSMemPerBlock(size_t * p0, CUfunction p1, int p2, int p3) noexcept {
  try { return cuOccupancyAvailableDynamicSMemPerBlock(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuOccupancyMaxActiveBlocksPerMultiprocessor(int * p0, CUfunction p1, int p2, size_t p3) noexcept {
  try { return cuOccupancyMaxActiveBlocksPerMultiprocessor(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuOccupancyMaxActiveBlocksPerMultiprocessorWithFlags(int * p0, CUfunction p1, int p2, size_t p3, unsigned int p4) noexcept {
  try { return cuOccupancyMaxActiveBlocksPerMultiprocessorWithFlags(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuOccupancyMaxActiveClusters(int * p0, CUfunction p1, const CUlaunchConfig * p2) noexcept {
  try { return cuOccupancyMaxActiveClusters(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuOccupancyMaxPotentialBlockSize(int * p0, int * p1, CUfunction p2, CUoccupancyB2DSize p3, size_t p4, int p5) noexcept {
  try { return cuOccupancyMaxPotentialBlockSize(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuOccupancyMaxPotentialBlockSizeWithFlags(int * p0, int * p1, CUfunction p2, CUoccupancyB2DSize p3, size_t p4, int p5, unsigned int p6) noexcept {
  try { return cuOccupancyMaxPotentialBlockSizeWithFlags(p0, p1, p2, p3, p4, p5, p6); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuOccupancyMaxPotentialClusterSize(int * p0, CUfunction p1, const CUlaunchConfig * p2) noexcept {
  try { return cuOccupancyMaxPotentialClusterSize(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuPointerGetAttribute(void * p0, CUpointer_attribute p1, CUdeviceptr p2) noexcept {
  try { return cuPointerGetAttribute(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuPointerGetAttributes(unsigned int p0, CUpointer_attribute * p1, void ** p2, CUdeviceptr p3) noexcept {
  try { return cuPointerGetAttributes(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuPointerSetAttribute(const void * p0, CUpointer_attribute p1, CUdeviceptr p2) noexcept {
  try { return cuPointerSetAttribute(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuProfilerStart() noexcept {
  try { return cuProfilerStart(); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuProfilerStop() noexcept {
  try { return cuProfilerStop(); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuStreamAddCallback(CUstream p0, CUstreamCallback p1, void * p2, unsigned int p3) noexcept {
  try { return cuStreamAddCallback(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuStreamAttachMemAsync(CUstream p0, CUdeviceptr p1, size_t p2, unsigned int p3) noexcept {
  try { return cuStreamAttachMemAsync(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuStreamBeginCaptureToGraph(CUstream p0, CUgraph p1, const CUgraphNode * p2, const CUgraphEdgeData * p3, size_t p4, CUstreamCaptureMode p5) noexcept {
  try { return cuStreamBeginCaptureToGraph(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuStreamBeginCapture_v2(CUstream p0, CUstreamCaptureMode p1) noexcept {
  try { return cuStreamBeginCapture_v2(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuStreamCreate(CUstream * p0, unsigned int p1) noexcept {
  try { return cuStreamCreate(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuStreamCreateWithPriority(CUstream * p0, unsigned int p1, int p2) noexcept {
  try { return cuStreamCreateWithPriority(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuStreamDestroy_v2(CUstream p0) noexcept {
  try { return cuStreamDestroy_v2(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuStreamEndCapture(CUstream p0, CUgraph * p1) noexcept {
  try { return cuStreamEndCapture(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuStreamGetCaptureInfo(CUstream p0, CUstreamCaptureStatus * p1, cuuint64_t * p2) noexcept {
  try { return cuStreamGetCaptureInfo(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuStreamGetCaptureInfo_v2(CUstream p0, CUstreamCaptureStatus * p1, cuuint64_t * p2, CUgraph * p3, const CUgraphNode ** p4, size_t * p5) noexcept {
  try { return cuStreamGetCaptureInfo_v2(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuStreamGetCaptureInfo_v3(CUstream p0, CUstreamCaptureStatus * p1, cuuint64_t * p2, CUgraph * p3, const CUgraphNode ** p4, const CUgraphEdgeData ** p5, size_t * p6) noexcept {
  try { return cuStreamGetCaptureInfo_v3(p0, p1, p2, p3, p4, p5, p6); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuStreamGetCtx(CUstream p0, CUcontext * p1) noexcept {
  try { return cuStreamGetCtx(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuStreamGetCtx_v2(CUstream p0, CUcontext * p1, CUgreenCtx * p2) noexcept {
  try { return cuStreamGetCtx_v2(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuStreamGetFlags(CUstream p0, unsigned int * p1) noexcept {
  try { return cuStreamGetFlags(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuStreamGetGreenCtx(CUstream p0, CUgreenCtx * p1) noexcept {
  try { return cuStreamGetGreenCtx(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuStreamGetId(CUstream p0, unsigned long long * p1) noexcept {
  try { return cuStreamGetId(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuStreamGetPriority(CUstream p0, int * p1) noexcept {
  try { return cuStreamGetPriority(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuStreamIsCapturing(CUstream p0, CUstreamCaptureStatus * p1) noexcept {
  try { return cuStreamIsCapturing(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuStreamQuery(CUstream p0) noexcept {
  try { return cuStreamQuery(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuStreamSynchronize(CUstream p0) noexcept {
  try { return cuStreamSynchronize(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuStreamWaitEvent(CUstream p0, CUevent p1, unsigned int p2) noexcept {
  try { return cuStreamWaitEvent(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuSurfObjectCreate(CUsurfObject * p0, const CUDA_RESOURCE_DESC * p1) noexcept {
  try { return cuSurfObjectCreate(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuSurfObjectDestroy(CUsurfObject p0) noexcept {
  try { return cuSurfObjectDestroy(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuSurfObjectGetResourceDesc(CUDA_RESOURCE_DESC * p0, CUsurfObject p1) noexcept {
  try { return cuSurfObjectGetResourceDesc(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuTensorMapEncodeIm2col(CUtensorMap * p0, CUtensorMapDataType p1, cuuint32_t p2, void * p3, const cuuint64_t * p4, const cuuint64_t * p5, const int * p6, const int * p7, cuuint32_t p8, cuuint32_t p9, const cuuint32_t * p10, CUtensorMapInterleave p11, CUtensorMapSwizzle p12, CUtensorMapL2promotion p13, CUtensorMapFloatOOBfill p14) noexcept {
  try { return cuTensorMapEncodeIm2col(p0, p1, p2, p3, p4, p5, p6, p7, p8, p9, p10, p11, p12, p13, p14); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuTensorMapEncodeIm2colWide(CUtensorMap * p0, CUtensorMapDataType p1, cuuint32_t p2, void * p3, const cuuint64_t * p4, const cuuint64_t * p5, int p6, int p7, cuuint32_t p8, cuuint32_t p9, const cuuint32_t * p10, CUtensorMapInterleave p11, CUtensorMapIm2ColWideMode p12, CUtensorMapSwizzle p13, CUtensorMapL2promotion p14, CUtensorMapFloatOOBfill p15) noexcept {
  try { return cuTensorMapEncodeIm2colWide(p0, p1, p2, p3, p4, p5, p6, p7, p8, p9, p10, p11, p12, p13, p14, p15); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuTensorMapEncodeTiled(CUtensorMap * p0, CUtensorMapDataType p1, cuuint32_t p2, void * p3, const cuuint64_t * p4, const cuuint64_t * p5, const cuuint32_t * p6, const cuuint32_t * p7, CUtensorMapInterleave p8, CUtensorMapSwizzle p9, CUtensorMapL2promotion p10, CUtensorMapFloatOOBfill p11) noexcept {
  try { return cuTensorMapEncodeTiled(p0, p1, p2, p3, p4, p5, p6, p7, p8, p9, p10, p11); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuTensorMapReplaceAddress(CUtensorMap * p0, void * p1) noexcept {
  try { return cuTensorMapReplaceAddress(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuTexObjectCreate(CUtexObject * p0, const CUDA_RESOURCE_DESC * p1, const CUDA_TEXTURE_DESC * p2, const CUDA_RESOURCE_VIEW_DESC * p3) noexcept {
  try { return cuTexObjectCreate(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuTexObjectDestroy(CUtexObject p0) noexcept {
  try { return cuTexObjectDestroy(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuTexObjectGetResourceDesc(CUDA_RESOURCE_DESC * p0, CUtexObject p1) noexcept {
  try { return cuTexObjectGetResourceDesc(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuTexObjectGetResourceViewDesc(CUDA_RESOURCE_VIEW_DESC * p0, CUtexObject p1) noexcept {
  try { return cuTexObjectGetResourceViewDesc(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuTexObjectGetTextureDesc(CUDA_TEXTURE_DESC * p0, CUtexObject p1) noexcept {
  try { return cuTexObjectGetTextureDesc(p0, p1); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

CUresult gemstone_boundary_cuThreadExchangeStreamCaptureMode(CUstreamCaptureMode * p0) noexcept {
  try { return cuThreadExchangeStreamCaptureMode(p0); } catch (...) { return gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN); }
}

struct cudaChannelFormatDesc gemstone_boundary_cudaCreateChannelDesc(int p0, int p1, int p2, int p3, enum cudaChannelFormatKind p4) noexcept {
  try { return cudaCreateChannelDesc(p0, p1, p2, p3, p4); } catch (...) { gemstone::boundary::unreportable(); }
}

cudaError_t gemstone_boundary_cudaCreateSurfaceObject(cudaSurfaceObject_t * p0, const struct cudaResourceDesc * p1) noexcept {
  try { return cudaCreateSurfaceObject(p0, p1); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaCreateTextureObject(cudaTextureObject_t * p0, const struct cudaResourceDesc * p1, const struct cudaTextureDesc * p2, const struct cudaResourceViewDesc * p3) noexcept {
  try { return cudaCreateTextureObject(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaDestroySurfaceObject(cudaSurfaceObject_t p0) noexcept {
  try { return cudaDestroySurfaceObject(p0); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaDestroyTextureObject(cudaTextureObject_t p0) noexcept {
  try { return cudaDestroyTextureObject(p0); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaDeviceCanAccessPeer(int * p0, int p1, int p2) noexcept {
  try { return cudaDeviceCanAccessPeer(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaDeviceDisablePeerAccess(int p0) noexcept {
  try { return cudaDeviceDisablePeerAccess(p0); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaDeviceEnablePeerAccess(int p0, unsigned int p1) noexcept {
  try { return cudaDeviceEnablePeerAccess(p0, p1); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaDeviceGetAttribute(int * p0, enum cudaDeviceAttr p1, int p2) noexcept {
  try { return cudaDeviceGetAttribute(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaDeviceGetLimit(size_t * p0, enum cudaLimit p1) noexcept {
  try { return cudaDeviceGetLimit(p0, p1); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaDeviceSetLimit(enum cudaLimit p0, size_t p1) noexcept {
  try { return cudaDeviceSetLimit(p0, p1); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaDeviceSynchronize() noexcept {
  try { return cudaDeviceSynchronize(); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaDriverGetVersion(int * p0) noexcept {
  try { return cudaDriverGetVersion(p0); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaEventCreate(cudaEvent_t * p0) noexcept {
  try { return cudaEventCreate(p0); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaEventCreateWithFlags(cudaEvent_t * p0, unsigned int p1) noexcept {
  try { return cudaEventCreateWithFlags(p0, p1); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaEventDestroy(cudaEvent_t p0) noexcept {
  try { return cudaEventDestroy(p0); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaEventElapsedTime(float * p0, cudaEvent_t p1, cudaEvent_t p2) noexcept {
  try { return cudaEventElapsedTime(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaEventQuery(cudaEvent_t p0) noexcept {
  try { return cudaEventQuery(p0); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaEventRecord(cudaEvent_t p0, cudaStream_t p1) noexcept {
  try { return cudaEventRecord(p0, p1); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaEventRecordWithFlags(cudaEvent_t p0, cudaStream_t p1, unsigned int p2) noexcept {
  try { return cudaEventRecordWithFlags(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaEventSynchronize(cudaEvent_t p0) noexcept {
  try { return cudaEventSynchronize(p0); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaFree(void * p0) noexcept {
  try { return cudaFree(p0); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaFreeHost(void * p0) noexcept {
  try { return cudaFreeHost(p0); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaFuncGetAttributes(struct cudaFuncAttributes * p0, const void * p1) noexcept {
  try { return cudaFuncGetAttributes(p0, p1); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaGetChannelDesc(struct cudaChannelFormatDesc * p0, cudaArray_const_t p1) noexcept {
  try { return cudaGetChannelDesc(p0, p1); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaGetDevice(int * p0) noexcept {
  try { return cudaGetDevice(p0); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaGetDeviceCount(int * p0) noexcept {
  try { return cudaGetDeviceCount(p0); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaGetDeviceProperties(struct cudaDeviceProp * p0, int p1) noexcept {
  try { return cudaGetDeviceProperties(p0, p1); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

const char *gemstone_boundary_cudaGetErrorName(cudaError_t p0) noexcept {
  try { return cudaGetErrorName(p0); } catch (...) { return gemstone::boundary::UnknownFailureText; }
}

const char *gemstone_boundary_cudaGetErrorString(cudaError_t p0) noexcept {
  try { return cudaGetErrorString(p0); } catch (...) { return gemstone::boundary::UnknownFailureText; }
}

cudaError_t gemstone_boundary_cudaGetLastError() noexcept {
  try { return cudaGetLastError(); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaGetSurfaceObjectResourceDesc(struct cudaResourceDesc * p0, cudaSurfaceObject_t p1) noexcept {
  try { return cudaGetSurfaceObjectResourceDesc(p0, p1); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaGetTextureObjectResourceDesc(struct cudaResourceDesc * p0, cudaTextureObject_t p1) noexcept {
  try { return cudaGetTextureObjectResourceDesc(p0, p1); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaGetTextureObjectTextureDesc(struct cudaTextureDesc * p0, cudaTextureObject_t p1) noexcept {
  try { return cudaGetTextureObjectTextureDesc(p0, p1); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaGraphAddDependencies(cudaGraph_t p0, const cudaGraphNode_t * p1, const cudaGraphNode_t * p2, const cudaGraphEdgeData * p3, size_t p4) noexcept {
  try { return cudaGraphAddDependencies(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaGraphAddEmptyNode(cudaGraphNode_t * p0, cudaGraph_t p1, const cudaGraphNode_t * p2, size_t p3) noexcept {
  try { return cudaGraphAddEmptyNode(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaGraphAddHostNode(cudaGraphNode_t * p0, cudaGraph_t p1, const cudaGraphNode_t * p2, size_t p3, const struct cudaHostNodeParams * p4) noexcept {
  try { return cudaGraphAddHostNode(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaGraphAddKernelNode(cudaGraphNode_t * p0, cudaGraph_t p1, const cudaGraphNode_t * p2, size_t p3, const struct cudaKernelNodeParams * p4) noexcept {
  try { return cudaGraphAddKernelNode(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaGraphAddMemcpyNode1D(cudaGraphNode_t * p0, cudaGraph_t p1, const cudaGraphNode_t * p2, size_t p3, void * p4, const void * p5, size_t p6, enum cudaMemcpyKind p7) noexcept {
  try { return cudaGraphAddMemcpyNode1D(p0, p1, p2, p3, p4, p5, p6, p7); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaGraphAddMemsetNode(cudaGraphNode_t * p0, cudaGraph_t p1, const cudaGraphNode_t * p2, size_t p3, const struct cudaMemsetParams * p4) noexcept {
  try { return cudaGraphAddMemsetNode(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaGraphClone(cudaGraph_t * p0, cudaGraph_t p1) noexcept {
  try { return cudaGraphClone(p0, p1); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaGraphCreate(cudaGraph_t * p0, unsigned int p1) noexcept {
  try { return cudaGraphCreate(p0, p1); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaGraphDestroy(cudaGraph_t p0) noexcept {
  try { return cudaGraphDestroy(p0); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaGraphExecDestroy(cudaGraphExec_t p0) noexcept {
  try { return cudaGraphExecDestroy(p0); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaGraphExecKernelNodeSetParams(cudaGraphExec_t p0, cudaGraphNode_t p1, const struct cudaKernelNodeParams * p2) noexcept {
  try { return cudaGraphExecKernelNodeSetParams(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaGraphExecUpdate(cudaGraphExec_t p0, cudaGraph_t p1, cudaGraphExecUpdateResultInfo * p2) noexcept {
  try { return cudaGraphExecUpdate(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaGraphGetNodes(cudaGraph_t p0, cudaGraphNode_t * p1, size_t * p2) noexcept {
  try { return cudaGraphGetNodes(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaGraphGetRootNodes(cudaGraph_t p0, cudaGraphNode_t * p1, size_t * p2) noexcept {
  try { return cudaGraphGetRootNodes(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaGraphInstantiateWithFlags(cudaGraphExec_t * p0, cudaGraph_t p1, unsigned long long p2) noexcept {
  try { return cudaGraphInstantiateWithFlags(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaGraphLaunch(cudaGraphExec_t p0, cudaStream_t p1) noexcept {
  try { return cudaGraphLaunch(p0, p1); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaHostAlloc(void ** p0, size_t p1, unsigned int p2) noexcept {
  try { return cudaHostAlloc(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaHostGetDevicePointer(void ** p0, void * p1, unsigned int p2) noexcept {
  try { return cudaHostGetDevicePointer(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaHostGetFlags(unsigned int * p0, void * p1) noexcept {
  try { return cudaHostGetFlags(p0, p1); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaHostRegister(void * p0, size_t p1, unsigned int p2) noexcept {
  try { return cudaHostRegister(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaHostUnregister(void * p0) noexcept {
  try { return cudaHostUnregister(p0); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaLaunchCooperativeKernel(const void * p0, dim3 p1, dim3 p2, void ** p3, size_t p4, cudaStream_t p5) noexcept {
  try { return cudaLaunchCooperativeKernel(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaLaunchKernel(const void * p0, dim3 p1, dim3 p2, void ** p3, size_t p4, cudaStream_t p5) noexcept {
  try { return cudaLaunchKernel(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaLaunchKernelExC(const cudaLaunchConfig_t * p0, const void * p1, void ** p2) noexcept {
  try { return cudaLaunchKernelExC(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaMalloc(void ** p0, size_t p1) noexcept {
  try { return cudaMalloc(p0, p1); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaMallocHost(void ** p0, size_t p1) noexcept {
  try { return cudaMallocHost(p0, p1); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaMallocManaged(void ** p0, size_t p1, unsigned int p2) noexcept {
  try { return cudaMallocManaged(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaMemcpy(void * p0, const void * p1, size_t p2, enum cudaMemcpyKind p3) noexcept {
  try { return cudaMemcpy(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaMemcpyAsync(void * p0, const void * p1, size_t p2, enum cudaMemcpyKind p3, cudaStream_t p4) noexcept {
  try { return cudaMemcpyAsync(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaMemcpyPeer(void * p0, int p1, const void * p2, int p3, size_t p4) noexcept {
  try { return cudaMemcpyPeer(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaMemcpyPeerAsync(void * p0, int p1, const void * p2, int p3, size_t p4, cudaStream_t p5) noexcept {
  try { return cudaMemcpyPeerAsync(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaMemset(void * p0, int p1, size_t p2) noexcept {
  try { return cudaMemset(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaMemset2D(void * p0, size_t p1, int p2, size_t p3, size_t p4) noexcept {
  try { return cudaMemset2D(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaMemset2DAsync(void * p0, size_t p1, int p2, size_t p3, size_t p4, cudaStream_t p5) noexcept {
  try { return cudaMemset2DAsync(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaMemsetAsync(void * p0, int p1, size_t p2, cudaStream_t p3) noexcept {
  try { return cudaMemsetAsync(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaOccupancyAvailableDynamicSMemPerBlock(size_t * p0, const void * p1, int p2, int p3) noexcept {
  try { return cudaOccupancyAvailableDynamicSMemPerBlock(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaOccupancyMaxActiveBlocksPerMultiprocessor(int * p0, const void * p1, int p2, size_t p3) noexcept {
  try { return cudaOccupancyMaxActiveBlocksPerMultiprocessor(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaOccupancyMaxActiveBlocksPerMultiprocessorWithFlags(int * p0, const void * p1, int p2, size_t p3, unsigned int p4) noexcept {
  try { return cudaOccupancyMaxActiveBlocksPerMultiprocessorWithFlags(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaOccupancyMaxActiveClusters(int * p0, const void * p1, const cudaLaunchConfig_t * p2) noexcept {
  try { return cudaOccupancyMaxActiveClusters(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaOccupancyMaxPotentialClusterSize(int * p0, const void * p1, const cudaLaunchConfig_t * p2) noexcept {
  try { return cudaOccupancyMaxPotentialClusterSize(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaPeekAtLastError() noexcept {
  try { return cudaPeekAtLastError(); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaPointerGetAttributes(struct cudaPointerAttributes * p0, const void * p1) noexcept {
  try { return cudaPointerGetAttributes(p0, p1); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaRuntimeGetVersion(int * p0) noexcept {
  try { return cudaRuntimeGetVersion(p0); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaSetDevice(int p0) noexcept {
  try { return cudaSetDevice(p0); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaStreamAttachMemAsync(cudaStream_t p0, void * p1, size_t p2, unsigned int p3) noexcept {
  try { return cudaStreamAttachMemAsync(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaStreamBeginCapture(cudaStream_t p0, enum cudaStreamCaptureMode p1) noexcept {
  try { return cudaStreamBeginCapture(p0, p1); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaStreamCreate(cudaStream_t * p0) noexcept {
  try { return cudaStreamCreate(p0); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaStreamCreateWithFlags(cudaStream_t * p0, unsigned int p1) noexcept {
  try { return cudaStreamCreateWithFlags(p0, p1); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaStreamCreateWithPriority(cudaStream_t * p0, unsigned int p1, int p2) noexcept {
  try { return cudaStreamCreateWithPriority(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaStreamDestroy(cudaStream_t p0) noexcept {
  try { return cudaStreamDestroy(p0); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaStreamEndCapture(cudaStream_t p0, cudaGraph_t * p1) noexcept {
  try { return cudaStreamEndCapture(p0, p1); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaStreamGetCaptureInfo(cudaStream_t p0, enum cudaStreamCaptureStatus * p1, unsigned long long * p2, cudaGraph_t * p3, const cudaGraphNode_t ** p4, const cudaGraphEdgeData ** p5, size_t * p6) noexcept {
  try { return cudaStreamGetCaptureInfo(p0, p1, p2, p3, p4, p5, p6); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaStreamGetPriority(cudaStream_t p0, int * p1) noexcept {
  try { return cudaStreamGetPriority(p0, p1); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaStreamIsCapturing(cudaStream_t p0, enum cudaStreamCaptureStatus * p1) noexcept {
  try { return cudaStreamIsCapturing(p0, p1); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaStreamQuery(cudaStream_t p0) noexcept {
  try { return cudaStreamQuery(p0); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaStreamSynchronize(cudaStream_t p0) noexcept {
  try { return cudaStreamSynchronize(p0); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaStreamWaitEvent(cudaStream_t p0, cudaEvent_t p1, unsigned int p2) noexcept {
  try { return cudaStreamWaitEvent(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

decltype(gemstone_boundary_cuDeviceGetUuid_v2) gemstone_boundary_cuDeviceGetUuid __attribute__((alias("cuDeviceGetUuid_v2")));
decltype(gemstone_boundary_cuCtxCreate_v2) gemstone_boundary_cuCtxCreate __attribute__((alias("cuCtxCreate_v2")));
decltype(gemstone_boundary_cuCtxDestroy_v2) gemstone_boundary_cuCtxDetach __attribute__((alias("cuCtxDestroy_v2")));
decltype(gemstone_boundary_cuCtxPushCurrent_v2) gemstone_boundary_cuCtxPushCurrent __attribute__((alias("cuCtxPushCurrent_v2")));
decltype(gemstone_boundary_cuCtxPopCurrent_v2) gemstone_boundary_cuCtxPopCurrent __attribute__((alias("cuCtxPopCurrent_v2")));
decltype(gemstone_boundary_cuDevicePrimaryCtxRelease_v2) gemstone_boundary_cuDevicePrimaryCtxRelease __attribute__((alias("cuDevicePrimaryCtxRelease_v2")));
decltype(gemstone_boundary_cuDevicePrimaryCtxReset_v2) gemstone_boundary_cuDevicePrimaryCtxReset __attribute__((alias("cuDevicePrimaryCtxReset_v2")));
decltype(gemstone_boundary_cuDevicePrimaryCtxSetFlags_v2) gemstone_boundary_cuDevicePrimaryCtxSetFlags __attribute__((alias("cuDevicePrimaryCtxSetFlags_v2")));
decltype(gemstone_boundary_cuMemHostRegister_v2) gemstone_boundary_cuMemHostRegister __attribute__((alias("cuMemHostRegister_v2")));
decltype(gemstone_boundary_cuMemGetDefaultMemPool) gemstone_boundary_cuMemGetMemPool __attribute__((alias("cuMemGetDefaultMemPool")));
decltype(gemstone_boundary_cuMemcpyHtoD_v2) gemstone_boundary_cuMemcpyHtoD_ptds __attribute__((alias("cuMemcpyHtoD_v2")));
decltype(gemstone_boundary_cuMemcpyHtoD_v2) gemstone_boundary_cuMemcpyHtoD_v2_ptds __attribute__((alias("cuMemcpyHtoD_v2")));
decltype(gemstone_boundary_cuMemcpyDtoH_v2) gemstone_boundary_cuMemcpyDtoH_ptds __attribute__((alias("cuMemcpyDtoH_v2")));
decltype(gemstone_boundary_cuMemcpyDtoH_v2) gemstone_boundary_cuMemcpyDtoH_v2_ptds __attribute__((alias("cuMemcpyDtoH_v2")));
decltype(gemstone_boundary_cuMemcpyDtoD_v2) gemstone_boundary_cuMemcpyDtoD_ptds __attribute__((alias("cuMemcpyDtoD_v2")));
decltype(gemstone_boundary_cuMemcpyDtoD_v2) gemstone_boundary_cuMemcpyDtoD_v2_ptds __attribute__((alias("cuMemcpyDtoD_v2")));
decltype(gemstone_boundary_cuMemsetD8_v2) gemstone_boundary_cuMemsetD8_ptds __attribute__((alias("cuMemsetD8_v2")));
decltype(gemstone_boundary_cuMemsetD8_v2) gemstone_boundary_cuMemsetD8_v2_ptds __attribute__((alias("cuMemsetD8_v2")));
decltype(gemstone_boundary_cuMemsetD16_v2) gemstone_boundary_cuMemsetD16_ptds __attribute__((alias("cuMemsetD16_v2")));
decltype(gemstone_boundary_cuMemsetD16_v2) gemstone_boundary_cuMemsetD16_v2_ptds __attribute__((alias("cuMemsetD16_v2")));
decltype(gemstone_boundary_cuMemsetD32_v2) gemstone_boundary_cuMemsetD32_ptds __attribute__((alias("cuMemsetD32_v2")));
decltype(gemstone_boundary_cuMemsetD32_v2) gemstone_boundary_cuMemsetD32_v2_ptds __attribute__((alias("cuMemsetD32_v2")));
decltype(gemstone_boundary_cuMemcpy) gemstone_boundary_cuMemcpy_ptds __attribute__((alias("cuMemcpy")));
decltype(gemstone_boundary_cuMemcpyAsync) gemstone_boundary_cuMemcpyAsync_ptsz __attribute__((alias("cuMemcpyAsync")));
decltype(gemstone_boundary_cuStreamBeginCapture_v2) gemstone_boundary_cuStreamBeginCapture_v2_ptsz __attribute__((alias("cuStreamBeginCapture_v2")));
decltype(gemstone_boundary_cuStreamGetCaptureInfo_v2) gemstone_boundary_cuStreamGetCaptureInfo_v2_ptsz __attribute__((alias("cuStreamGetCaptureInfo_v2")));
decltype(gemstone_boundary_cuStreamGetCaptureInfo_v3) gemstone_boundary_cuStreamGetCaptureInfo_v3_ptsz __attribute__((alias("cuStreamGetCaptureInfo_v3")));
decltype(gemstone_boundary_cuMemcpyHtoDAsync_v2) gemstone_boundary_cuMemcpyHtoDAsync_ptsz __attribute__((alias("cuMemcpyHtoDAsync_v2")));
decltype(gemstone_boundary_cuMemcpyHtoDAsync_v2) gemstone_boundary_cuMemcpyHtoDAsync_v2_ptsz __attribute__((alias("cuMemcpyHtoDAsync_v2")));
decltype(gemstone_boundary_cuMemcpyDtoHAsync_v2) gemstone_boundary_cuMemcpyDtoHAsync_ptsz __attribute__((alias("cuMemcpyDtoHAsync_v2")));
decltype(gemstone_boundary_cuMemcpyDtoHAsync_v2) gemstone_boundary_cuMemcpyDtoHAsync_v2_ptsz __attribute__((alias("cuMemcpyDtoHAsync_v2")));
decltype(gemstone_boundary_cuMemcpyDtoDAsync_v2) gemstone_boundary_cuMemcpyDtoDAsync_ptsz __attribute__((alias("cuMemcpyDtoDAsync_v2")));
decltype(gemstone_boundary_cuMemcpyDtoDAsync_v2) gemstone_boundary_cuMemcpyDtoDAsync_v2_ptsz __attribute__((alias("cuMemcpyDtoDAsync_v2")));
decltype(gemstone_boundary_cuMemsetD8Async) gemstone_boundary_cuMemsetD8Async_ptsz __attribute__((alias("cuMemsetD8Async")));
decltype(gemstone_boundary_cuMemsetD16Async) gemstone_boundary_cuMemsetD16Async_ptsz __attribute__((alias("cuMemsetD16Async")));
decltype(gemstone_boundary_cuMemsetD32Async) gemstone_boundary_cuMemsetD32Async_ptsz __attribute__((alias("cuMemsetD32Async")));
decltype(gemstone_boundary_cuMemcpy2D_v2) gemstone_boundary_cuMemcpy2DUnaligned_v2 __attribute__((alias("cuMemcpy2D_v2")));
decltype(gemstone_boundary_cuMemcpy2D) gemstone_boundary_cuMemcpy2DUnaligned __attribute__((alias("cuMemcpy2D")));
decltype(gemstone_boundary_cuLinkCreate_v2) gemstone_boundary_cuLinkCreate __attribute__((alias("cuLinkCreate_v2")));
decltype(gemstone_boundary_cuLinkAddData_v2) gemstone_boundary_cuLinkAddData __attribute__((alias("cuLinkAddData_v2")));
decltype(gemstone_boundary_cuLinkAddFile_v2) gemstone_boundary_cuLinkAddFile __attribute__((alias("cuLinkAddFile_v2")));
decltype(gemstone_boundary_cuStreamDestroy_v2) gemstone_boundary_cuStreamDestroy __attribute__((alias("cuStreamDestroy_v2")));
decltype(gemstone_boundary_cuEventElapsedTime_v2) gemstone_boundary_cuEventElapsedTime __attribute__((alias("cuEventElapsedTime_v2")));
decltype(gemstone_boundary_cuEventDestroy_v2) gemstone_boundary_cuEventDestroy __attribute__((alias("cuEventDestroy_v2")));
decltype(gemstone_boundary_cuStreamBeginCapture_v2) gemstone_boundary_cuStreamBeginCapture __attribute__((alias("cuStreamBeginCapture_v2")));
}
