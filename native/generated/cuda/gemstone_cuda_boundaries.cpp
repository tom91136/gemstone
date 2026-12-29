/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#include <gemstone/boundary.hpp>

#include "gemstone_cuda_boundaries.h"

extern "C" {
cudaError_t gemstone_boundary___cudaGetKernel(cudaKernel_t * p0, const void * p1) noexcept {
  try { return gemstone_cuda_record_error(__cudaGetKernel(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary___cudaLaunchKernel(cudaKernel_t p0, dim3 p1, dim3 p2, void ** p3, size_t p4, cudaStream_t p5) noexcept {
  try { return gemstone_cuda_record_error(__cudaLaunchKernel(p0, p1, p2, p3, p4, p5)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary___cudaPopCallConfiguration(dim3 * p0, dim3 * p1, size_t * p2, void * p3) noexcept {
  try { return gemstone_cuda_record_error(__cudaPopCallConfiguration(p0, p1, p2, p3)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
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
  gemstone::cuda::cupti::cuArray3DCreate_params params{.pHandle = p0, .pAllocateArray = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuArray3DCreate, &params};
  try {
    const CUresult status = cuArray3DCreate(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuArray3DCreate_v2(CUarray * p0, const CUDA_ARRAY3D_DESCRIPTOR * p1) noexcept {
  gemstone::cuda::cupti::cuArray3DCreate_v2_params params{.pHandle = p0, .pAllocateArray = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuArray3DCreate_v2, &params};
  try {
    const CUresult status = cuArray3DCreate_v2(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuArray3DGetDescriptor(CUDA_ARRAY3D_DESCRIPTOR_v1 * p0, CUarray p1) noexcept {
  gemstone::cuda::cupti::cuArray3DGetDescriptor_params params{.pArrayDescriptor = p0, .hArray = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuArray3DGetDescriptor, &params};
  try {
    const CUresult status = cuArray3DGetDescriptor(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuArray3DGetDescriptor_v2(CUDA_ARRAY3D_DESCRIPTOR * p0, CUarray p1) noexcept {
  gemstone::cuda::cupti::cuArray3DGetDescriptor_v2_params params{.pArrayDescriptor = p0, .hArray = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuArray3DGetDescriptor_v2, &params};
  try {
    const CUresult status = cuArray3DGetDescriptor_v2(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuArrayCreate(CUarray * p0, const CUDA_ARRAY_DESCRIPTOR_v1 * p1) noexcept {
  gemstone::cuda::cupti::cuArrayCreate_params params{.pHandle = p0, .pAllocateArray = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuArrayCreate, &params};
  try {
    const CUresult status = cuArrayCreate(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuArrayCreate_v2(CUarray * p0, const CUDA_ARRAY_DESCRIPTOR * p1) noexcept {
  gemstone::cuda::cupti::cuArrayCreate_v2_params params{.pHandle = p0, .pAllocateArray = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuArrayCreate_v2, &params};
  try {
    const CUresult status = cuArrayCreate_v2(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuArrayDestroy(CUarray p0) noexcept {
  gemstone::cuda::cupti::cuArrayDestroy_params params{.hArray = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuArrayDestroy, &params};
  try {
    const CUresult status = cuArrayDestroy(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuArrayGetDescriptor(CUDA_ARRAY_DESCRIPTOR_v1 * p0, CUarray p1) noexcept {
  gemstone::cuda::cupti::cuArrayGetDescriptor_params params{.pArrayDescriptor = p0, .hArray = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuArrayGetDescriptor, &params};
  try {
    const CUresult status = cuArrayGetDescriptor(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuArrayGetDescriptor_v2(CUDA_ARRAY_DESCRIPTOR * p0, CUarray p1) noexcept {
  gemstone::cuda::cupti::cuArrayGetDescriptor_v2_params params{.pArrayDescriptor = p0, .hArray = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuArrayGetDescriptor_v2, &params};
  try {
    const CUresult status = cuArrayGetDescriptor_v2(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuCtxCreate_v2(CUcontext * p0, unsigned p1, CUdevice p2) noexcept {
  gemstone::cuda::cupti::cuCtxCreate_v2_params params{.pctx = p0, .flags = p1, .dev = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuCtxCreate_v2, &params};
  try {
    const CUresult status = cuCtxCreate_v2(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuCtxCreate_v3(CUcontext * p0, CUexecAffinityParam * p1, int p2, unsigned p3, CUdevice p4) noexcept {
  gemstone::cuda::cupti::cuCtxCreate_v3_params params{.pctx = p0, .paramsArray = p1, .numParams = p2, .flags = p3, .dev = p4};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuCtxCreate_v3, &params};
  try {
    const CUresult status = cuCtxCreate_v3(p0, p1, p2, p3, p4);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuCtxCreate_v4(CUcontext * p0, CUctxCreateParams * p1, unsigned int p2, CUdevice p3) noexcept {
  gemstone::cuda::cupti::cuCtxCreate_v4_params params{.pctx = p0, .ctxCreateParams = p1, .flags = p2, .dev = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuCtxCreate_v4, &params};
  try {
    const CUresult status = cuCtxCreate_v4(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuCtxDestroy_v2(CUcontext p0) noexcept {
  gemstone::cuda::cupti::cuCtxDestroy_v2_params params{.ctx = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuCtxDestroy_v2, &params};
  try {
    const CUresult status = cuCtxDestroy_v2(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuCtxDisablePeerAccess(CUcontext p0) noexcept {
  gemstone::cuda::cupti::cuCtxDisablePeerAccess_params params{.peerContext = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuCtxDisablePeerAccess, &params};
  try {
    const CUresult status = cuCtxDisablePeerAccess(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuCtxEnablePeerAccess(CUcontext p0, unsigned int p1) noexcept {
  gemstone::cuda::cupti::cuCtxEnablePeerAccess_params params{.peerContext = p0, .Flags = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuCtxEnablePeerAccess, &params};
  try {
    const CUresult status = cuCtxEnablePeerAccess(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuCtxGetApiVersion(CUcontext p0, unsigned int * p1) noexcept {
  gemstone::cuda::cupti::cuCtxGetApiVersion_params params{.ctx = p0, .version = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuCtxGetApiVersion, &params};
  try {
    const CUresult status = cuCtxGetApiVersion(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuCtxGetCacheConfig(CUfunc_cache * p0) noexcept {
  gemstone::cuda::cupti::cuCtxGetCacheConfig_params params{.pconfig = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuCtxGetCacheConfig, &params};
  try {
    const CUresult status = cuCtxGetCacheConfig(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuCtxGetCurrent(CUcontext * p0) noexcept {
  gemstone::cuda::cupti::cuCtxGetCurrent_params params{.pctx = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuCtxGetCurrent, &params};
  try {
    const CUresult status = cuCtxGetCurrent(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuCtxGetDevice(CUdevice * p0) noexcept {
  gemstone::cuda::cupti::cuCtxGetDevice_params params{.device = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuCtxGetDevice, &params};
  try {
    const CUresult status = cuCtxGetDevice(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuCtxGetDevice_v2(CUdevice * p0, CUcontext p1) noexcept {
  gemstone::cuda::cupti::cuCtxGetDevice_v2_params params{.device = p0, .ctx = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuCtxGetDevice_v2, &params};
  try {
    const CUresult status = cuCtxGetDevice_v2(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuCtxGetFlags(unsigned int * p0) noexcept {
  gemstone::cuda::cupti::cuCtxGetFlags_params params{.flags = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuCtxGetFlags, &params};
  try {
    const CUresult status = cuCtxGetFlags(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuCtxGetId(CUcontext p0, unsigned long long * p1) noexcept {
  gemstone::cuda::cupti::cuCtxGetId_params params{.ctx = p0, .ctxId = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuCtxGetId, &params};
  try {
    const CUresult status = cuCtxGetId(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuCtxGetLimit(size_t * p0, CUlimit p1) noexcept {
  gemstone::cuda::cupti::cuCtxGetLimit_params params{.pvalue = p0, .limit = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuCtxGetLimit, &params};
  try {
    const CUresult status = cuCtxGetLimit(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuCtxGetSharedMemConfig(CUsharedconfig * p0) noexcept {
  gemstone::cuda::cupti::cuCtxGetSharedMemConfig_params params{.pConfig = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuCtxGetSharedMemConfig, &params};
  try {
    const CUresult status = cuCtxGetSharedMemConfig(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuCtxGetStreamPriorityRange(int * p0, int * p1) noexcept {
  gemstone::cuda::cupti::cuCtxGetStreamPriorityRange_params params{.leastPriority = p0, .greatestPriority = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuCtxGetStreamPriorityRange, &params};
  try {
    const CUresult status = cuCtxGetStreamPriorityRange(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuCtxPopCurrent_v2(CUcontext * p0) noexcept {
  gemstone::cuda::cupti::cuCtxPopCurrent_v2_params params{.pctx = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuCtxPopCurrent_v2, &params};
  try {
    const CUresult status = cuCtxPopCurrent_v2(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuCtxPushCurrent_v2(CUcontext p0) noexcept {
  gemstone::cuda::cupti::cuCtxPushCurrent_v2_params params{.ctx = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuCtxPushCurrent_v2, &params};
  try {
    const CUresult status = cuCtxPushCurrent_v2(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuCtxRecordEvent(CUcontext p0, CUevent p1) noexcept {
  gemstone::cuda::cupti::cuCtxRecordEvent_params params{.hCtx = p0, .hEvent = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuCtxRecordEvent, &params};
  try {
    const CUresult status = cuCtxRecordEvent(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuCtxResetPersistingL2Cache() noexcept {
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuCtxResetPersistingL2Cache, nullptr};
  try {
    const CUresult status = cuCtxResetPersistingL2Cache();
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuCtxSetCacheConfig(CUfunc_cache p0) noexcept {
  gemstone::cuda::cupti::cuCtxSetCacheConfig_params params{.config = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuCtxSetCacheConfig, &params};
  try {
    const CUresult status = cuCtxSetCacheConfig(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuCtxSetCurrent(CUcontext p0) noexcept {
  gemstone::cuda::cupti::cuCtxSetCurrent_params params{.ctx = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuCtxSetCurrent, &params};
  try {
    const CUresult status = cuCtxSetCurrent(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuCtxSetLimit(CUlimit p0, size_t p1) noexcept {
  gemstone::cuda::cupti::cuCtxSetLimit_params params{.limit = p0, .value = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuCtxSetLimit, &params};
  try {
    const CUresult status = cuCtxSetLimit(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuCtxSetSharedMemConfig(CUsharedconfig p0) noexcept {
  gemstone::cuda::cupti::cuCtxSetSharedMemConfig_params params{.config = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuCtxSetSharedMemConfig, &params};
  try {
    const CUresult status = cuCtxSetSharedMemConfig(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuCtxSynchronize() noexcept {
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuCtxSynchronize, nullptr};
  try {
    const CUresult status = cuCtxSynchronize();
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuCtxSynchronize_v2(CUcontext p0) noexcept {
  gemstone::cuda::cupti::cuCtxSynchronize_v2_params params{.ctx = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuCtxSynchronize_v2, &params};
  try {
    const CUresult status = cuCtxSynchronize_v2(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuCtxWaitEvent(CUcontext p0, CUevent p1) noexcept {
  gemstone::cuda::cupti::cuCtxWaitEvent_params params{.hCtx = p0, .hEvent = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuCtxWaitEvent, &params};
  try {
    const CUresult status = cuCtxWaitEvent(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuDestroyExternalMemory(CUexternalMemory p0) noexcept {
  gemstone::cuda::cupti::cuDestroyExternalMemory_params params{.extMem = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDestroyExternalMemory, &params};
  try {
    const CUresult status = cuDestroyExternalMemory(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuDestroyExternalSemaphore(CUexternalSemaphore p0) noexcept {
  gemstone::cuda::cupti::cuDestroyExternalSemaphore_params params{.extSem = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDestroyExternalSemaphore, &params};
  try {
    const CUresult status = cuDestroyExternalSemaphore(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuDeviceCanAccessPeer(int * p0, CUdevice p1, CUdevice p2) noexcept {
  gemstone::cuda::cupti::cuDeviceCanAccessPeer_params params{.canAccessPeer = p0, .dev = p1, .peerDev = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDeviceCanAccessPeer, &params};
  try {
    const CUresult status = cuDeviceCanAccessPeer(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuDeviceComputeCapability(int * p0, int * p1, CUdevice p2) noexcept {
  gemstone::cuda::cupti::cuDeviceComputeCapability_params params{.major = p0, .minor = p1, .dev = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDeviceComputeCapability, &params};
  try {
    const CUresult status = cuDeviceComputeCapability(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuDeviceGet(CUdevice * p0, int p1) noexcept {
  gemstone::cuda::cupti::cuDeviceGet_params params{.device = p0, .ordinal = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDeviceGet, &params};
  try {
    const CUresult status = cuDeviceGet(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuDeviceGetAttribute(int * p0, CUdevice_attribute p1, CUdevice p2) noexcept {
  gemstone::cuda::cupti::cuDeviceGetAttribute_params params{.pi = p0, .attrib = p1, .dev = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDeviceGetAttribute, &params};
  try {
    const CUresult status = cuDeviceGetAttribute(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuDeviceGetByPCIBusId(CUdevice * p0, const char * p1) noexcept {
  gemstone::cuda::cupti::cuDeviceGetByPCIBusId_params params{.dev = p0, .pciBusId = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDeviceGetByPCIBusId, &params};
  try {
    const CUresult status = cuDeviceGetByPCIBusId(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuDeviceGetCount(int * p0) noexcept {
  gemstone::cuda::cupti::cuDeviceGetCount_params params{.count = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDeviceGetCount, &params};
  try {
    const CUresult status = cuDeviceGetCount(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuDeviceGetDefaultMemPool(CUmemoryPool * p0, CUdevice p1) noexcept {
  gemstone::cuda::cupti::cuDeviceGetDefaultMemPool_params params{.pool_out = p0, .dev = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDeviceGetDefaultMemPool, &params};
  try {
    const CUresult status = cuDeviceGetDefaultMemPool(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuDeviceGetGraphMemAttribute(CUdevice p0, CUgraphMem_attribute p1, void * p2) noexcept {
  gemstone::cuda::cupti::cuDeviceGetGraphMemAttribute_params params{.device = p0, .attr = p1, .value = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDeviceGetGraphMemAttribute, &params};
  try {
    const CUresult status = cuDeviceGetGraphMemAttribute(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuDeviceGetHostAtomicCapabilities(unsigned int * p0, const CUatomicOperation * p1, unsigned int p2, CUdevice p3) noexcept {
  gemstone::cuda::cupti::cuDeviceGetHostAtomicCapabilities_params params{.capabilities = p0, .operations = p1, .count = p2, .dev = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDeviceGetHostAtomicCapabilities, &params};
  try {
    const CUresult status = cuDeviceGetHostAtomicCapabilities(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuDeviceGetLuid(char * p0, unsigned int * p1, CUdevice p2) noexcept {
  gemstone::cuda::cupti::cuDeviceGetLuid_params params{.luid = p0, .deviceNodeMask = p1, .dev = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDeviceGetLuid, &params};
  try {
    const CUresult status = cuDeviceGetLuid(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuDeviceGetMemPool(CUmemoryPool * p0, CUdevice p1) noexcept {
  gemstone::cuda::cupti::cuDeviceGetMemPool_params params{.pool = p0, .dev = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDeviceGetMemPool, &params};
  try {
    const CUresult status = cuDeviceGetMemPool(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuDeviceGetName(char * p0, int p1, CUdevice p2) noexcept {
  gemstone::cuda::cupti::cuDeviceGetName_params params{.name = p0, .len = p1, .dev = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDeviceGetName, &params};
  try {
    const CUresult status = cuDeviceGetName(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuDeviceGetP2PAtomicCapabilities(unsigned int * p0, const CUatomicOperation * p1, unsigned int p2, CUdevice p3, CUdevice p4) noexcept {
  gemstone::cuda::cupti::cuDeviceGetP2PAtomicCapabilities_params params{.capabilities = p0, .operations = p1, .count = p2, .srcDevice = p3, .dstDevice = p4};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDeviceGetP2PAtomicCapabilities, &params};
  try {
    const CUresult status = cuDeviceGetP2PAtomicCapabilities(p0, p1, p2, p3, p4);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuDeviceGetP2PAttribute(int * p0, CUdevice_P2PAttribute p1, CUdevice p2, CUdevice p3) noexcept {
  gemstone::cuda::cupti::cuDeviceGetP2PAttribute_params params{.value = p0, .attrib = p1, .srcDevice = p2, .dstDevice = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDeviceGetP2PAttribute, &params};
  try {
    const CUresult status = cuDeviceGetP2PAttribute(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuDeviceGetPCIBusId(char * p0, int p1, CUdevice p2) noexcept {
  gemstone::cuda::cupti::cuDeviceGetPCIBusId_params params{.pciBusId = p0, .len = p1, .dev = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDeviceGetPCIBusId, &params};
  try {
    const CUresult status = cuDeviceGetPCIBusId(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuDeviceGetProperties(CUdevprop * p0, CUdevice p1) noexcept {
  gemstone::cuda::cupti::cuDeviceGetProperties_params params{.prop = p0, .dev = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDeviceGetProperties, &params};
  try {
    const CUresult status = cuDeviceGetProperties(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuDeviceGetTexture1DLinearMaxWidth(size_t * p0, CUarray_format p1, unsigned int p2, CUdevice p3) noexcept {
  gemstone::cuda::cupti::cuDeviceGetTexture1DLinearMaxWidth_params params{.maxWidthInElements = p0, .format = p1, .numChannels = p2, .dev = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDeviceGetTexture1DLinearMaxWidth, &params};
  try {
    const CUresult status = cuDeviceGetTexture1DLinearMaxWidth(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuDeviceGetUuid_v2(CUuuid * p0, CUdevice p1) noexcept {
  gemstone::cuda::cupti::cuDeviceGetUuid_v2_params params{.uuid = p0, .dev = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDeviceGetUuid_v2, &params};
  try {
    const CUresult status = cuDeviceGetUuid_v2(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuDeviceGraphMemTrim(CUdevice p0) noexcept {
  gemstone::cuda::cupti::cuDeviceGraphMemTrim_params params{.device = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDeviceGraphMemTrim, &params};
  try {
    const CUresult status = cuDeviceGraphMemTrim(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuDevicePrimaryCtxGetState(CUdevice p0, unsigned int * p1, int * p2) noexcept {
  gemstone::cuda::cupti::cuDevicePrimaryCtxGetState_params params{.dev = p0, .flags = p1, .active = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDevicePrimaryCtxGetState, &params};
  try {
    const CUresult status = cuDevicePrimaryCtxGetState(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuDevicePrimaryCtxRelease_v2(CUdevice p0) noexcept {
  gemstone::cuda::cupti::cuDevicePrimaryCtxRelease_v2_params params{.dev = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDevicePrimaryCtxRelease_v2, &params};
  try {
    const CUresult status = cuDevicePrimaryCtxRelease_v2(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuDevicePrimaryCtxReset_v2(CUdevice p0) noexcept {
  gemstone::cuda::cupti::cuDevicePrimaryCtxReset_v2_params params{.dev = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDevicePrimaryCtxReset_v2, &params};
  try {
    const CUresult status = cuDevicePrimaryCtxReset_v2(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuDevicePrimaryCtxRetain(CUcontext * p0, CUdevice p1) noexcept {
  gemstone::cuda::cupti::cuDevicePrimaryCtxRetain_params params{.pctx = p0, .dev = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDevicePrimaryCtxRetain, &params};
  try {
    const CUresult status = cuDevicePrimaryCtxRetain(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuDevicePrimaryCtxSetFlags_v2(CUdevice p0, unsigned int p1) noexcept {
  gemstone::cuda::cupti::cuDevicePrimaryCtxSetFlags_v2_params params{.dev = p0, .flags = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDevicePrimaryCtxSetFlags_v2, &params};
  try {
    const CUresult status = cuDevicePrimaryCtxSetFlags_v2(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuDeviceSetGraphMemAttribute(CUdevice p0, CUgraphMem_attribute p1, void * p2) noexcept {
  gemstone::cuda::cupti::cuDeviceSetGraphMemAttribute_params params{.device = p0, .attr = p1, .value = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDeviceSetGraphMemAttribute, &params};
  try {
    const CUresult status = cuDeviceSetGraphMemAttribute(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuDeviceSetMemPool(CUdevice p0, CUmemoryPool p1) noexcept {
  gemstone::cuda::cupti::cuDeviceSetMemPool_params params{.dev = p0, .pool = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDeviceSetMemPool, &params};
  try {
    const CUresult status = cuDeviceSetMemPool(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuDeviceTotalMem(unsigned * p0, CUdevice p1) noexcept {
  gemstone::cuda::cupti::cuDeviceTotalMem_params params{.bytes = p0, .dev = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDeviceTotalMem, &params};
  try {
    const CUresult status = cuDeviceTotalMem(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuDeviceTotalMem_v2(size_t * p0, CUdevice p1) noexcept {
  gemstone::cuda::cupti::cuDeviceTotalMem_v2_params params{.bytes = p0, .dev = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDeviceTotalMem_v2, &params};
  try {
    const CUresult status = cuDeviceTotalMem_v2(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuDriverGetVersion(int * p0) noexcept {
  gemstone::cuda::cupti::cuDriverGetVersion_params params{.driverVersion = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDriverGetVersion, &params};
  try {
    const CUresult status = cuDriverGetVersion(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuEventCreate(CUevent * p0, unsigned int p1) noexcept {
  gemstone::cuda::cupti::cuEventCreate_params params{.phEvent = p0, .Flags = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuEventCreate, &params};
  try {
    const CUresult status = cuEventCreate(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuEventDestroy_v2(CUevent p0) noexcept {
  gemstone::cuda::cupti::cuEventDestroy_v2_params params{.hEvent = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuEventDestroy_v2, &params};
  try {
    const CUresult status = cuEventDestroy_v2(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuEventElapsedTime_v2(float * p0, CUevent p1, CUevent p2) noexcept {
  gemstone::cuda::cupti::cuEventElapsedTime_v2_params params{.pMilliseconds = p0, .hStart = p1, .hEnd = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuEventElapsedTime_v2, &params};
  try {
    const CUresult status = cuEventElapsedTime_v2(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuEventQuery(CUevent p0) noexcept {
  gemstone::cuda::cupti::cuEventQuery_params params{.hEvent = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuEventQuery, &params};
  try {
    const CUresult status = cuEventQuery(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuEventRecord(CUevent p0, CUstream p1) noexcept {
  gemstone::cuda::cupti::cuEventRecord_params params{.hEvent = p0, .hStream = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuEventRecord, &params};
  try {
    const CUresult status = cuEventRecord(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuEventRecordWithFlags(CUevent p0, CUstream p1, unsigned int p2) noexcept {
  gemstone::cuda::cupti::cuEventRecordWithFlags_params params{.hEvent = p0, .hStream = p1, .flags = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuEventRecordWithFlags, &params};
  try {
    const CUresult status = cuEventRecordWithFlags(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuEventSynchronize(CUevent p0) noexcept {
  gemstone::cuda::cupti::cuEventSynchronize_params params{.hEvent = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuEventSynchronize, &params};
  try {
    const CUresult status = cuEventSynchronize(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuExternalMemoryGetMappedBuffer(CUdeviceptr * p0, CUexternalMemory p1, const CUDA_EXTERNAL_MEMORY_BUFFER_DESC * p2) noexcept {
  gemstone::cuda::cupti::cuExternalMemoryGetMappedBuffer_params params{.devPtr = p0, .extMem = p1, .bufferDesc = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuExternalMemoryGetMappedBuffer, &params};
  try {
    const CUresult status = cuExternalMemoryGetMappedBuffer(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuExternalMemoryGetMappedMipmappedArray(CUmipmappedArray * p0, CUexternalMemory p1, const CUDA_EXTERNAL_MEMORY_MIPMAPPED_ARRAY_DESC * p2) noexcept {
  gemstone::cuda::cupti::cuExternalMemoryGetMappedMipmappedArray_params params{.mipmap = p0, .extMem = p1, .mipmapDesc = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuExternalMemoryGetMappedMipmappedArray, &params};
  try {
    const CUresult status = cuExternalMemoryGetMappedMipmappedArray(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuFlushGPUDirectRDMAWrites(CUflushGPUDirectRDMAWritesTarget p0, CUflushGPUDirectRDMAWritesScope p1) noexcept {
  gemstone::cuda::cupti::cuFlushGPUDirectRDMAWrites_params params{.target = p0, .scope = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuFlushGPUDirectRDMAWrites, &params};
  try {
    const CUresult status = cuFlushGPUDirectRDMAWrites(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuFuncGetAttribute(int * p0, CUfunction_attribute p1, CUfunction p2) noexcept {
  gemstone::cuda::cupti::cuFuncGetAttribute_params params{.pi = p0, .attrib = p1, .hfunc = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuFuncGetAttribute, &params};
  try {
    const CUresult status = cuFuncGetAttribute(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuFuncGetParamCount(CUfunction p0, size_t * p1) noexcept {
  gemstone::cuda::cupti::cuFuncGetParamCount_params params{.func = p0, .paramCount = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuFuncGetParamCount, &params};
  try {
    const CUresult status = cuFuncGetParamCount(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuFuncGetParamInfo(CUfunction p0, size_t p1, size_t * p2, size_t * p3) noexcept {
  gemstone::cuda::cupti::cuFuncGetParamInfo_params params{.func = p0, .paramIndex = p1, .paramOffset = p2, .paramSize = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuFuncGetParamInfo, &params};
  try {
    const CUresult status = cuFuncGetParamInfo(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuFuncSetAttribute(CUfunction p0, CUfunction_attribute p1, int p2) noexcept {
  gemstone::cuda::cupti::cuFuncSetAttribute_params params{.hfunc = p0, .attrib = p1, .value = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuFuncSetAttribute, &params};
  try {
    const CUresult status = cuFuncSetAttribute(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuFuncSetCacheConfig(CUfunction p0, CUfunc_cache p1) noexcept {
  gemstone::cuda::cupti::cuFuncSetCacheConfig_params params{.hfunc = p0, .config = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuFuncSetCacheConfig, &params};
  try {
    const CUresult status = cuFuncSetCacheConfig(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuFuncSetSharedMemConfig(CUfunction p0, CUsharedconfig p1) noexcept {
  gemstone::cuda::cupti::cuFuncSetSharedMemConfig_params params{.hfunc = p0, .config = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuFuncSetSharedMemConfig, &params};
  try {
    const CUresult status = cuFuncSetSharedMemConfig(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGetErrorName(CUresult p0, const char ** p1) noexcept {
  gemstone::cuda::cupti::cuGetErrorName_params params{.error = p0, .pStr = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGetErrorName, &params};
  try {
    const CUresult status = cuGetErrorName(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGetErrorString(CUresult p0, const char ** p1) noexcept {
  gemstone::cuda::cupti::cuGetErrorString_params params{.error = p0, .pStr = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGetErrorString, &params};
  try {
    const CUresult status = cuGetErrorString(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGetExportTable(const void ** p0, const CUuuid * p1) noexcept {
  gemstone::cuda::cupti::cuGetExportTable_params params{.ppExportTable = p0, .pExportTableId = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGetExportTable, &params};
  try {
    const CUresult status = cuGetExportTable(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGetProcAddress(const char * p0, void ** p1, int p2, cuuint64_t p3) noexcept {
  gemstone::cuda::cupti::cuGetProcAddress_params params{.symbol = p0, .pfn = p1, .cudaVersion = p2, .flags = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGetProcAddress, &params};
  try {
    const CUresult status = cuGetProcAddress(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGetProcAddress_v2(const char * p0, void ** p1, int p2, cuuint64_t p3, CUdriverProcAddressQueryResult * p4) noexcept {
  gemstone::cuda::cupti::cuGetProcAddress_v2_params params{.symbol = p0, .pfn = p1, .cudaVersion = p2, .flags = p3, .symbolStatus = p4};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGetProcAddress_v2, &params};
  try {
    const CUresult status = cuGetProcAddress_v2(p0, p1, p2, p3, p4);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphAddDependencies_v2(CUgraph p0, const CUgraphNode * p1, const CUgraphNode * p2, const CUgraphEdgeData * p3, size_t p4) noexcept {
  gemstone::cuda::cupti::cuGraphAddDependencies_v2_params params{.hGraph = p0, .from = p1, .to = p2, .edgeData = p3, .numDependencies = p4};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphAddDependencies_v2, &params};
  try {
    const CUresult status = cuGraphAddDependencies_v2(p0, p1, p2, p3, p4);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphAddEmptyNode(CUgraphNode * p0, CUgraph p1, const CUgraphNode * p2, size_t p3) noexcept {
  gemstone::cuda::cupti::cuGraphAddEmptyNode_params params{.phGraphNode = p0, .hGraph = p1, .dependencies = p2, .numDependencies = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphAddEmptyNode, &params};
  try {
    const CUresult status = cuGraphAddEmptyNode(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphAddHostNode(CUgraphNode * p0, CUgraph p1, const CUgraphNode * p2, size_t p3, const CUDA_HOST_NODE_PARAMS * p4) noexcept {
  gemstone::cuda::cupti::cuGraphAddHostNode_params params{.phGraphNode = p0, .hGraph = p1, .dependencies = p2, .numDependencies = p3, .nodeParams = p4};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphAddHostNode, &params};
  try {
    const CUresult status = cuGraphAddHostNode(p0, p1, p2, p3, p4);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphAddKernelNode(CUgraphNode * p0, CUgraph p1, const CUgraphNode * p2, size_t p3, const CUDA_KERNEL_NODE_PARAMS_v1 * p4) noexcept {
  gemstone::cuda::cupti::cuGraphAddKernelNode_params params{.phGraphNode = p0, .hGraph = p1, .dependencies = p2, .numDependencies = p3, .nodeParams = p4};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphAddKernelNode, &params};
  try {
    const CUresult status = cuGraphAddKernelNode(p0, p1, p2, p3, p4);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphAddKernelNode_v2(CUgraphNode * p0, CUgraph p1, const CUgraphNode * p2, size_t p3, const CUDA_KERNEL_NODE_PARAMS * p4) noexcept {
  gemstone::cuda::cupti::cuGraphAddKernelNode_v2_params params{.phGraphNode = p0, .hGraph = p1, .dependencies = p2, .numDependencies = p3, .nodeParams = p4};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphAddKernelNode_v2, &params};
  try {
    const CUresult status = cuGraphAddKernelNode_v2(p0, p1, p2, p3, p4);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphAddMemAllocNode(CUgraphNode * p0, CUgraph p1, const CUgraphNode * p2, size_t p3, CUDA_MEM_ALLOC_NODE_PARAMS * p4) noexcept {
  gemstone::cuda::cupti::cuGraphAddMemAllocNode_params params{.phGraphNode = p0, .hGraph = p1, .dependencies = p2, .numDependencies = p3, .nodeParams = p4};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphAddMemAllocNode, &params};
  try {
    const CUresult status = cuGraphAddMemAllocNode(p0, p1, p2, p3, p4);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphAddMemFreeNode(CUgraphNode * p0, CUgraph p1, const CUgraphNode * p2, size_t p3, CUdeviceptr p4) noexcept {
  gemstone::cuda::cupti::cuGraphAddMemFreeNode_params params{.phGraphNode = p0, .hGraph = p1, .dependencies = p2, .numDependencies = p3, .dptr = p4};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphAddMemFreeNode, &params};
  try {
    const CUresult status = cuGraphAddMemFreeNode(p0, p1, p2, p3, p4);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphAddMemcpyNode(CUgraphNode * p0, CUgraph p1, const CUgraphNode * p2, size_t p3, const CUDA_MEMCPY3D * p4, CUcontext p5) noexcept {
  gemstone::cuda::cupti::cuGraphAddMemcpyNode_params params{.phGraphNode = p0, .hGraph = p1, .dependencies = p2, .numDependencies = p3, .copyParams = p4, .ctx = p5};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphAddMemcpyNode, &params};
  try {
    const CUresult status = cuGraphAddMemcpyNode(p0, p1, p2, p3, p4, p5);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphAddMemsetNode(CUgraphNode * p0, CUgraph p1, const CUgraphNode * p2, size_t p3, const CUDA_MEMSET_NODE_PARAMS * p4, CUcontext p5) noexcept {
  gemstone::cuda::cupti::cuGraphAddMemsetNode_params params{.phGraphNode = p0, .hGraph = p1, .dependencies = p2, .numDependencies = p3, .memsetParams = p4, .ctx = p5};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphAddMemsetNode, &params};
  try {
    const CUresult status = cuGraphAddMemsetNode(p0, p1, p2, p3, p4, p5);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphAddNode_v2(CUgraphNode * p0, CUgraph p1, const CUgraphNode * p2, const CUgraphEdgeData * p3, size_t p4, CUgraphNodeParams * p5) noexcept {
  gemstone::cuda::cupti::cuGraphAddNode_v2_params params{.phGraphNode = p0, .hGraph = p1, .dependencies = p2, .dependencyData = p3, .numDependencies = p4, .nodeParams = p5};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphAddNode_v2, &params};
  try {
    const CUresult status = cuGraphAddNode_v2(p0, p1, p2, p3, p4, p5);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphClone(CUgraph * p0, CUgraph p1) noexcept {
  gemstone::cuda::cupti::cuGraphClone_params params{.phGraphClone = p0, .originalGraph = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphClone, &params};
  try {
    const CUresult status = cuGraphClone(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphConditionalHandleCreate(CUgraphConditionalHandle * p0, CUgraph p1, CUcontext p2, unsigned int p3, unsigned int p4) noexcept {
  gemstone::cuda::cupti::cuGraphConditionalHandleCreate_params params{.pHandle_out = p0, .hGraph = p1, .ctx = p2, .defaultLaunchValue = p3, .flags = p4};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphConditionalHandleCreate, &params};
  try {
    const CUresult status = cuGraphConditionalHandleCreate(p0, p1, p2, p3, p4);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphCreate(CUgraph * p0, unsigned int p1) noexcept {
  gemstone::cuda::cupti::cuGraphCreate_params params{.phGraph = p0, .flags = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphCreate, &params};
  try {
    const CUresult status = cuGraphCreate(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphDebugDotPrint(CUgraph p0, const char * p1, unsigned int p2) noexcept {
  gemstone::cuda::cupti::cuGraphDebugDotPrint_params params{.hGraph = p0, .path = p1, .flags = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphDebugDotPrint, &params};
  try {
    const CUresult status = cuGraphDebugDotPrint(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphDestroy(CUgraph p0) noexcept {
  gemstone::cuda::cupti::cuGraphDestroy_params params{.hGraph = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphDestroy, &params};
  try {
    const CUresult status = cuGraphDestroy(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphExecDestroy(CUgraphExec p0) noexcept {
  gemstone::cuda::cupti::cuGraphExecDestroy_params params{.hGraphExec = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphExecDestroy, &params};
  try {
    const CUresult status = cuGraphExecDestroy(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphExecGetFlags(CUgraphExec p0, cuuint64_t * p1) noexcept {
  gemstone::cuda::cupti::cuGraphExecGetFlags_params params{.hGraphExec = p0, .flags = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphExecGetFlags, &params};
  try {
    const CUresult status = cuGraphExecGetFlags(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphExecKernelNodeSetParams(CUgraphExec p0, CUgraphNode p1, const CUDA_KERNEL_NODE_PARAMS_v1 * p2) noexcept {
  gemstone::cuda::cupti::cuGraphExecKernelNodeSetParams_params params{.hGraphExec = p0, .hNode = p1, .nodeParams = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphExecKernelNodeSetParams, &params};
  try {
    const CUresult status = cuGraphExecKernelNodeSetParams(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphExecKernelNodeSetParams_v2(CUgraphExec p0, CUgraphNode p1, const CUDA_KERNEL_NODE_PARAMS * p2) noexcept {
  gemstone::cuda::cupti::cuGraphExecKernelNodeSetParams_v2_params params{.hGraphExec = p0, .hNode = p1, .nodeParams = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphExecKernelNodeSetParams_v2, &params};
  try {
    const CUresult status = cuGraphExecKernelNodeSetParams_v2(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphExecUpdate(CUgraphExec p0, CUgraph p1, CUgraphNode * p2, CUgraphExecUpdateResult * p3) noexcept {
  gemstone::cuda::cupti::cuGraphExecUpdate_params params{.hGraphExec = p0, .hGraph = p1, .hErrorNode_out = p2, .updateResult_out = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphExecUpdate, &params};
  try {
    const CUresult status = cuGraphExecUpdate(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphExecUpdate_v2(CUgraphExec p0, CUgraph p1, CUgraphExecUpdateResultInfo * p2) noexcept {
  gemstone::cuda::cupti::cuGraphExecUpdate_v2_params params{.hGraphExec = p0, .hGraph = p1, .resultInfo = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphExecUpdate_v2, &params};
  try {
    const CUresult status = cuGraphExecUpdate_v2(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphGetNodes(CUgraph p0, CUgraphNode * p1, size_t * p2) noexcept {
  gemstone::cuda::cupti::cuGraphGetNodes_params params{.hGraph = p0, .nodes = p1, .numNodes = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphGetNodes, &params};
  try {
    const CUresult status = cuGraphGetNodes(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphGetRootNodes(CUgraph p0, CUgraphNode * p1, size_t * p2) noexcept {
  gemstone::cuda::cupti::cuGraphGetRootNodes_params params{.hGraph = p0, .rootNodes = p1, .numRootNodes = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphGetRootNodes, &params};
  try {
    const CUresult status = cuGraphGetRootNodes(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphInstantiate(CUgraphExec * p0, CUgraph p1, CUgraphNode * p2, char * p3, size_t p4) noexcept {
  gemstone::cuda::cupti::cuGraphInstantiate_params params{.phGraphExec = p0, .hGraph = p1, .phErrorNode = p2, .logBuffer = p3, .bufferSize = p4};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphInstantiate, &params};
  try {
    const CUresult status = cuGraphInstantiate(p0, p1, p2, p3, p4);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphInstantiateWithFlags(CUgraphExec * p0, CUgraph p1, unsigned long long p2) noexcept {
  gemstone::cuda::cupti::cuGraphInstantiateWithFlags_params params{.phGraphExec = p0, .hGraph = p1, .flags = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphInstantiateWithFlags, &params};
  try {
    const CUresult status = cuGraphInstantiateWithFlags(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphInstantiateWithParams(CUgraphExec * p0, CUgraph p1, CUDA_GRAPH_INSTANTIATE_PARAMS * p2) noexcept {
  gemstone::cuda::cupti::cuGraphInstantiateWithParams_params params{.phGraphExec = p0, .hGraph = p1, .instantiateParams = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphInstantiateWithParams, &params};
  try {
    const CUresult status = cuGraphInstantiateWithParams(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphInstantiate_v2(CUgraphExec * p0, CUgraph p1, CUgraphNode * p2, char * p3, size_t p4) noexcept {
  gemstone::cuda::cupti::cuGraphInstantiate_v2_params params{.phGraphExec = p0, .hGraph = p1, .phErrorNode = p2, .logBuffer = p3, .bufferSize = p4};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphInstantiate_v2, &params};
  try {
    const CUresult status = cuGraphInstantiate_v2(p0, p1, p2, p3, p4);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphKernelNodeGetParams_v2(CUgraphNode p0, CUDA_KERNEL_NODE_PARAMS * p1) noexcept {
  gemstone::cuda::cupti::cuGraphKernelNodeGetParams_v2_params params{.hNode = p0, .nodeParams = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphKernelNodeGetParams_v2, &params};
  try {
    const CUresult status = cuGraphKernelNodeGetParams_v2(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphLaunch(CUgraphExec p0, CUstream p1) noexcept {
  gemstone::cuda::cupti::cuGraphLaunch_params params{.hGraph = p0, .hStream = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphLaunch, &params};
  try {
    const CUresult status = cuGraphLaunch(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphMemAllocNodeGetParams(CUgraphNode p0, CUDA_MEM_ALLOC_NODE_PARAMS * p1) noexcept {
  gemstone::cuda::cupti::cuGraphMemAllocNodeGetParams_params params{.hNode = p0, .params_out = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphMemAllocNodeGetParams, &params};
  try {
    const CUresult status = cuGraphMemAllocNodeGetParams(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphMemFreeNodeGetParams(CUgraphNode p0, CUdeviceptr * p1) noexcept {
  gemstone::cuda::cupti::cuGraphMemFreeNodeGetParams_params params{.hNode = p0, .dptr_out = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphMemFreeNodeGetParams, &params};
  try {
    const CUresult status = cuGraphMemFreeNodeGetParams(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphNodeGetDependencies_v2(CUgraphNode p0, CUgraphNode * p1, CUgraphEdgeData * p2, size_t * p3) noexcept {
  gemstone::cuda::cupti::cuGraphNodeGetDependencies_v2_params params{.hNode = p0, .dependencies = p1, .edgeData = p2, .numDependencies = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphNodeGetDependencies_v2, &params};
  try {
    const CUresult status = cuGraphNodeGetDependencies_v2(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphNodeGetParams(CUgraphNode p0, CUgraphNodeParams * p1) noexcept {
  gemstone::cuda::cupti::cuGraphNodeGetParams_params params{.hNode = p0, .nodeParams = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphNodeGetParams, &params};
  try {
    const CUresult status = cuGraphNodeGetParams(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphNodeGetType(CUgraphNode p0, CUgraphNodeType * p1) noexcept {
  gemstone::cuda::cupti::cuGraphNodeGetType_params params{.hNode = p0, .type = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphNodeGetType, &params};
  try {
    const CUresult status = cuGraphNodeGetType(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphRetainUserObject(CUgraph p0, CUuserObject p1, unsigned int p2, unsigned int p3) noexcept {
  gemstone::cuda::cupti::cuGraphRetainUserObject_params params{.graph = p0, .object = p1, .count = p2, .flags = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphRetainUserObject, &params};
  try {
    const CUresult status = cuGraphRetainUserObject(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuGraphUpload(CUgraphExec p0, CUstream p1) noexcept {
  gemstone::cuda::cupti::cuGraphUpload_params params{.hGraph = p0, .hStream = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuGraphUpload, &params};
  try {
    const CUresult status = cuGraphUpload(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuImportExternalMemory(CUexternalMemory * p0, const CUDA_EXTERNAL_MEMORY_HANDLE_DESC * p1) noexcept {
  gemstone::cuda::cupti::cuImportExternalMemory_params params{.extMem_out = p0, .memHandleDesc = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuImportExternalMemory, &params};
  try {
    const CUresult status = cuImportExternalMemory(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuImportExternalSemaphore(CUexternalSemaphore * p0, const CUDA_EXTERNAL_SEMAPHORE_HANDLE_DESC * p1) noexcept {
  gemstone::cuda::cupti::cuImportExternalSemaphore_params params{.extSem_out = p0, .semHandleDesc = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuImportExternalSemaphore, &params};
  try {
    const CUresult status = cuImportExternalSemaphore(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuInit(unsigned int p0) noexcept {
  gemstone::cuda::cupti::cuInit_params params{.Flags = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuInit, &params};
  try {
    const CUresult status = cuInit(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuIpcCloseMemHandle(CUdeviceptr p0) noexcept {
  gemstone::cuda::cupti::cuIpcCloseMemHandle_params params{.dptr = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuIpcCloseMemHandle, &params};
  try {
    const CUresult status = cuIpcCloseMemHandle(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuIpcGetMemHandle(CUipcMemHandle * p0, CUdeviceptr p1) noexcept {
  gemstone::cuda::cupti::cuIpcGetMemHandle_params params{.pHandle = p0, .dptr = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuIpcGetMemHandle, &params};
  try {
    const CUresult status = cuIpcGetMemHandle(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuIpcOpenMemHandle_v2(CUdeviceptr * p0, CUipcMemHandle p1, unsigned int p2) noexcept {
  gemstone::cuda::cupti::cuIpcOpenMemHandle_v2_params params{.pdptr = p0, .handle = p1, .Flags = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuIpcOpenMemHandle_v2, &params};
  try {
    const CUresult status = cuIpcOpenMemHandle_v2(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuKernelGetAttribute(int * p0, CUfunction_attribute p1, CUkernel p2, CUdevice p3) noexcept {
  gemstone::cuda::cupti::cuKernelGetAttribute_params params{.pi = p0, .attrib = p1, .kernel = p2, .dev = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuKernelGetAttribute, &params};
  try {
    const CUresult status = cuKernelGetAttribute(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuKernelGetFunction(CUfunction * p0, CUkernel p1) noexcept {
  gemstone::cuda::cupti::cuKernelGetFunction_params params{.pFunc = p0, .kernel = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuKernelGetFunction, &params};
  try {
    const CUresult status = cuKernelGetFunction(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuKernelSetAttribute(CUfunction_attribute p0, int p1, CUkernel p2, CUdevice p3) noexcept {
  gemstone::cuda::cupti::cuKernelSetAttribute_params params{.attrib = p0, .val = p1, .kernel = p2, .dev = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuKernelSetAttribute, &params};
  try {
    const CUresult status = cuKernelSetAttribute(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuKernelSetCacheConfig(CUkernel p0, CUfunc_cache p1, CUdevice p2) noexcept {
  gemstone::cuda::cupti::cuKernelSetCacheConfig_params params{.kernel = p0, .config = p1, .dev = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuKernelSetCacheConfig, &params};
  try {
    const CUresult status = cuKernelSetCacheConfig(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuLaunchCooperativeKernel(CUfunction p0, unsigned int p1, unsigned int p2, unsigned int p3, unsigned int p4, unsigned int p5, unsigned int p6, unsigned int p7, CUstream p8, void ** p9) noexcept {
  gemstone::cuda::cupti::cuLaunchCooperativeKernel_params params{.f = p0, .gridDimX = p1, .gridDimY = p2, .gridDimZ = p3, .blockDimX = p4, .blockDimY = p5, .blockDimZ = p6, .sharedMemBytes = p7, .hStream = p8, .kernelParams = p9};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuLaunchCooperativeKernel, &params};
  try {
    const CUresult status = cuLaunchCooperativeKernel(p0, p1, p2, p3, p4, p5, p6, p7, p8, p9);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuLaunchHostFunc(CUstream p0, CUhostFn p1, void * p2) noexcept {
  gemstone::cuda::cupti::cuLaunchHostFunc_params params{.hStream = p0, .fn = p1, .userData = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuLaunchHostFunc, &params};
  try {
    const CUresult status = cuLaunchHostFunc(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuLaunchHostFunc_v2(CUstream p0, CUhostFn p1, void * p2, unsigned int p3) noexcept {
  gemstone::cuda::cupti::cuLaunchHostFunc_v2_params params{.hStream = p0, .fn = p1, .userData = p2, .syncMode = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuLaunchHostFunc_v2, &params};
  try {
    const CUresult status = cuLaunchHostFunc_v2(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuLaunchKernel(CUfunction p0, unsigned int p1, unsigned int p2, unsigned int p3, unsigned int p4, unsigned int p5, unsigned int p6, unsigned int p7, CUstream p8, void ** p9, void ** p10) noexcept {
  gemstone::cuda::cupti::cuLaunchKernel_params params{.f = p0, .gridDimX = p1, .gridDimY = p2, .gridDimZ = p3, .blockDimX = p4, .blockDimY = p5, .blockDimZ = p6, .sharedMemBytes = p7, .hStream = p8, .kernelParams = p9, .extra = p10};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuLaunchKernel, &params};
  try {
    const CUresult status = cuLaunchKernel(p0, p1, p2, p3, p4, p5, p6, p7, p8, p9, p10);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuLaunchKernelEx(const CUlaunchConfig * p0, CUfunction p1, void ** p2, void ** p3) noexcept {
  gemstone::cuda::cupti::cuLaunchKernelEx_params params{.config = p0, .f = p1, .kernelParams = p2, .extra = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuLaunchKernelEx, &params};
  try {
    const CUresult status = cuLaunchKernelEx(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuLaunchKernel_ptsz(CUfunction p0, unsigned int p1, unsigned int p2, unsigned int p3, unsigned int p4, unsigned int p5, unsigned int p6, unsigned int p7, CUstream p8, void ** p9, void ** p10) noexcept {
  gemstone::cuda::cupti::cuLaunchKernel_ptsz_params params{.f = p0, .gridDimX = p1, .gridDimY = p2, .gridDimZ = p3, .blockDimX = p4, .blockDimY = p5, .blockDimZ = p6, .sharedMemBytes = p7, .hStream = p8, .kernelParams = p9, .extra = p10};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuLaunchKernel_ptsz, &params};
  try {
    const CUresult status = cuLaunchKernel_ptsz(p0, p1, p2, p3, p4, p5, p6, p7, p8, p9, p10);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuLibraryGetGlobal(CUdeviceptr * p0, size_t * p1, CUlibrary p2, const char * p3) noexcept {
  gemstone::cuda::cupti::cuLibraryGetGlobal_params params{.dptr = p0, .bytes = p1, .library = p2, .name = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuLibraryGetGlobal, &params};
  try {
    const CUresult status = cuLibraryGetGlobal(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuLibraryGetKernel(CUkernel * p0, CUlibrary p1, const char * p2) noexcept {
  gemstone::cuda::cupti::cuLibraryGetKernel_params params{.pKernel = p0, .library = p1, .name = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuLibraryGetKernel, &params};
  try {
    const CUresult status = cuLibraryGetKernel(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuLibraryGetManaged(CUdeviceptr * p0, size_t * p1, CUlibrary p2, const char * p3) noexcept {
  gemstone::cuda::cupti::cuLibraryGetManaged_params params{.dptr = p0, .bytes = p1, .library = p2, .name = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuLibraryGetManaged, &params};
  try {
    const CUresult status = cuLibraryGetManaged(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuLibraryGetModule(CUmodule * p0, CUlibrary p1) noexcept {
  gemstone::cuda::cupti::cuLibraryGetModule_params params{.pMod = p0, .library = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuLibraryGetModule, &params};
  try {
    const CUresult status = cuLibraryGetModule(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuLibraryLoadData(CUlibrary * p0, const void * p1, CUjit_option * p2, void ** p3, unsigned int p4, CUlibraryOption * p5, void ** p6, unsigned int p7) noexcept {
  gemstone::cuda::cupti::cuLibraryLoadData_params params{.library = p0, .code = p1, .jitOptions = p2, .jitOptionsValues = p3, .numJitOptions = p4, .libraryOptions = p5, .libraryOptionValues = p6, .numLibraryOptions = p7};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuLibraryLoadData, &params};
  try {
    const CUresult status = cuLibraryLoadData(p0, p1, p2, p3, p4, p5, p6, p7);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuLibraryUnload(CUlibrary p0) noexcept {
  gemstone::cuda::cupti::cuLibraryUnload_params params{.library = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuLibraryUnload, &params};
  try {
    const CUresult status = cuLibraryUnload(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuLinkAddData_v2(CUlinkState p0, CUjitInputType p1, void * p2, size_t p3, const char * p4, unsigned int p5, CUjit_option * p6, void ** p7) noexcept {
  gemstone::cuda::cupti::cuLinkAddData_v2_params params{.state = p0, .type = p1, .data = p2, .size = p3, .name = p4, .numOptions = p5, .options = p6, .optionValues = p7};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuLinkAddData_v2, &params};
  try {
    const CUresult status = cuLinkAddData_v2(p0, p1, p2, p3, p4, p5, p6, p7);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuLinkAddFile_v2(CUlinkState p0, CUjitInputType p1, const char * p2, unsigned int p3, CUjit_option * p4, void ** p5) noexcept {
  gemstone::cuda::cupti::cuLinkAddFile_v2_params params{.state = p0, .type = p1, .path = p2, .numOptions = p3, .options = p4, .optionValues = p5};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuLinkAddFile_v2, &params};
  try {
    const CUresult status = cuLinkAddFile_v2(p0, p1, p2, p3, p4, p5);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuLinkComplete(CUlinkState p0, void ** p1, size_t * p2) noexcept {
  gemstone::cuda::cupti::cuLinkComplete_params params{.state = p0, .cubinOut = p1, .sizeOut = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuLinkComplete, &params};
  try {
    const CUresult status = cuLinkComplete(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuLinkCreate_v2(unsigned int p0, CUjit_option * p1, void ** p2, CUlinkState * p3) noexcept {
  gemstone::cuda::cupti::cuLinkCreate_v2_params params{.numOptions = p0, .options = p1, .optionValues = p2, .stateOut = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuLinkCreate_v2, &params};
  try {
    const CUresult status = cuLinkCreate_v2(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuLinkDestroy(CUlinkState p0) noexcept {
  gemstone::cuda::cupti::cuLinkDestroy_params params{.state = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuLinkDestroy, &params};
  try {
    const CUresult status = cuLinkDestroy(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuLogsCurrent(CUlogIterator * p0, unsigned int p1) noexcept {
  gemstone::cuda::cupti::cuLogsCurrent_params params{.iterator_out = p0, .flags = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuLogsCurrent, &params};
  try {
    const CUresult status = cuLogsCurrent(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuLogsDumpToMemory(CUlogIterator * p0, char * p1, size_t * p2, unsigned int p3) noexcept {
  gemstone::cuda::cupti::cuLogsDumpToMemory_params params{.iterator = p0, .buffer = p1, .size = p2, .flags = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuLogsDumpToMemory, &params};
  try {
    const CUresult status = cuLogsDumpToMemory(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuLogsRegisterCallback(CUlogsCallback p0, void * p1, CUlogsCallbackHandle * p2) noexcept {
  gemstone::cuda::cupti::cuLogsRegisterCallback_params params{.callbackFunc = p0, .userData = p1, .callback_out = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuLogsRegisterCallback, &params};
  try {
    const CUresult status = cuLogsRegisterCallback(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuLogsUnregisterCallback(CUlogsCallbackHandle p0) noexcept {
  gemstone::cuda::cupti::cuLogsUnregisterCallback_params params{.callback = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuLogsUnregisterCallback, &params};
  try {
    const CUresult status = cuLogsUnregisterCallback(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemAddressFree(CUdeviceptr p0, size_t p1) noexcept {
  gemstone::cuda::cupti::cuMemAddressFree_params params{.ptr = p0, .size = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemAddressFree, &params};
  try {
    const CUresult status = cuMemAddressFree(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemAddressReserve(CUdeviceptr * p0, size_t p1, size_t p2, CUdeviceptr p3, unsigned long long p4) noexcept {
  gemstone::cuda::cupti::cuMemAddressReserve_params params{.ptr = p0, .size = p1, .alignment = p2, .addr = p3, .flags = p4};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemAddressReserve, &params};
  try {
    const CUresult status = cuMemAddressReserve(p0, p1, p2, p3, p4);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemAdvise(CUdeviceptr p0, size_t p1, CUmem_advise p2, CUdevice p3) noexcept {
  gemstone::cuda::cupti::cuMemAdvise_params params{.devPtr = p0, .count = p1, .advice = p2, .device = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemAdvise, &params};
  try {
    const CUresult status = cuMemAdvise(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemAdvise_v2(CUdeviceptr p0, size_t p1, CUmem_advise p2, CUmemLocation p3) noexcept {
  gemstone::cuda::cupti::cuMemAdvise_v2_params params{.devPtr = p0, .count = p1, .advice = p2, .location = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemAdvise_v2, &params};
  try {
    const CUresult status = cuMemAdvise_v2(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemAllocAsync(CUdeviceptr * p0, size_t p1, CUstream p2) noexcept {
  gemstone::cuda::cupti::cuMemAllocAsync_params params{.dptr = p0, .bytesize = p1, .hStream = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemAllocAsync, &params};
  try {
    const CUresult status = cuMemAllocAsync(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemAllocFromPoolAsync(CUdeviceptr * p0, size_t p1, CUmemoryPool p2, CUstream p3) noexcept {
  gemstone::cuda::cupti::cuMemAllocFromPoolAsync_params params{.dptr = p0, .bytesize = p1, .pool = p2, .hStream = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemAllocFromPoolAsync, &params};
  try {
    const CUresult status = cuMemAllocFromPoolAsync(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemAllocHost(void ** p0, unsigned p1) noexcept {
  gemstone::cuda::cupti::cuMemAllocHost_params params{.pp = p0, .bytesize = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemAllocHost, &params};
  try {
    const CUresult status = cuMemAllocHost(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemAllocHost_v2(void ** p0, size_t p1) noexcept {
  gemstone::cuda::cupti::cuMemAllocHost_v2_params params{.pp = p0, .bytesize = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemAllocHost_v2, &params};
  try {
    const CUresult status = cuMemAllocHost_v2(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemAllocManaged(CUdeviceptr * p0, size_t p1, unsigned int p2) noexcept {
  gemstone::cuda::cupti::cuMemAllocManaged_params params{.dptr = p0, .bytesize = p1, .flags = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemAllocManaged, &params};
  try {
    const CUresult status = cuMemAllocManaged(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemAllocPitch_v2(CUdeviceptr * p0, size_t * p1, size_t p2, size_t p3, unsigned int p4) noexcept {
  gemstone::cuda::cupti::cuMemAllocPitch_v2_params params{.dptr = p0, .pPitch = p1, .WidthInBytes = p2, .Height = p3, .ElementSizeBytes = p4};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemAllocPitch_v2, &params};
  try {
    const CUresult status = cuMemAllocPitch_v2(p0, p1, p2, p3, p4);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemAlloc_v2(CUdeviceptr * p0, size_t p1) noexcept {
  gemstone::cuda::cupti::cuMemAlloc_v2_params params{.dptr = p0, .bytesize = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemAlloc_v2, &params};
  try {
    const CUresult status = cuMemAlloc_v2(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemCreate(CUmemGenericAllocationHandle * p0, size_t p1, const CUmemAllocationProp * p2, unsigned long long p3) noexcept {
  gemstone::cuda::cupti::cuMemCreate_params params{.handle = p0, .size = p1, .prop = p2, .flags = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemCreate, &params};
  try {
    const CUresult status = cuMemCreate(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemExportToShareableHandle(void * p0, CUmemGenericAllocationHandle p1, CUmemAllocationHandleType p2, unsigned long long p3) noexcept {
  gemstone::cuda::cupti::cuMemExportToShareableHandle_params params{.shareableHandle = p0, .handle = p1, .handleType = p2, .flags = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemExportToShareableHandle, &params};
  try {
    const CUresult status = cuMemExportToShareableHandle(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemFreeAsync(CUdeviceptr p0, CUstream p1) noexcept {
  gemstone::cuda::cupti::cuMemFreeAsync_params params{.dptr = p0, .hStream = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemFreeAsync, &params};
  try {
    const CUresult status = cuMemFreeAsync(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemFreeHost(void * p0) noexcept {
  gemstone::cuda::cupti::cuMemFreeHost_params params{.p = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemFreeHost, &params};
  try {
    const CUresult status = cuMemFreeHost(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemFree_v2(CUdeviceptr p0) noexcept {
  gemstone::cuda::cupti::cuMemFree_v2_params params{.dptr = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemFree_v2, &params};
  try {
    const CUresult status = cuMemFree_v2(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemGetAccess(unsigned long long * p0, const CUmemLocation * p1, CUdeviceptr p2) noexcept {
  gemstone::cuda::cupti::cuMemGetAccess_params params{.flags = p0, .location = p1, .ptr = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemGetAccess, &params};
  try {
    const CUresult status = cuMemGetAccess(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemGetAddressRange_v2(CUdeviceptr * p0, size_t * p1, CUdeviceptr p2) noexcept {
  gemstone::cuda::cupti::cuMemGetAddressRange_v2_params params{.pbase = p0, .psize = p1, .dptr = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemGetAddressRange_v2, &params};
  try {
    const CUresult status = cuMemGetAddressRange_v2(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemGetAllocationGranularity(size_t * p0, const CUmemAllocationProp * p1, CUmemAllocationGranularity_flags p2) noexcept {
  gemstone::cuda::cupti::cuMemGetAllocationGranularity_params params{.granularity = p0, .prop = p1, .option = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemGetAllocationGranularity, &params};
  try {
    const CUresult status = cuMemGetAllocationGranularity(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemGetAllocationPropertiesFromHandle(CUmemAllocationProp * p0, CUmemGenericAllocationHandle p1) noexcept {
  gemstone::cuda::cupti::cuMemGetAllocationPropertiesFromHandle_params params{.prop = p0, .handle = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemGetAllocationPropertiesFromHandle, &params};
  try {
    const CUresult status = cuMemGetAllocationPropertiesFromHandle(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemGetDefaultMemPool(CUmemoryPool * p0, CUmemLocation * p1, CUmemAllocationType p2) noexcept {
  gemstone::cuda::cupti::cuMemGetDefaultMemPool_params params{.pool_out = p0, .location = p1, .type = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemGetDefaultMemPool, &params};
  try {
    const CUresult status = cuMemGetDefaultMemPool(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemGetInfo(unsigned int * p0, unsigned int * p1) noexcept {
  gemstone::cuda::cupti::cuMemGetInfo_params params{.free = p0, .total = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemGetInfo, &params};
  try {
    const CUresult status = cuMemGetInfo(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemGetInfo_v2(size_t * p0, size_t * p1) noexcept {
  gemstone::cuda::cupti::cuMemGetInfo_v2_params params{.free = p0, .total = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemGetInfo_v2, &params};
  try {
    const CUresult status = cuMemGetInfo_v2(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemHostAlloc(void ** p0, size_t p1, unsigned int p2) noexcept {
  gemstone::cuda::cupti::cuMemHostAlloc_params params{.pp = p0, .bytesize = p1, .Flags = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemHostAlloc, &params};
  try {
    const CUresult status = cuMemHostAlloc(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemHostGetDevicePointer_v2(CUdeviceptr * p0, void * p1, unsigned int p2) noexcept {
  gemstone::cuda::cupti::cuMemHostGetDevicePointer_v2_params params{.pdptr = p0, .p = p1, .Flags = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemHostGetDevicePointer_v2, &params};
  try {
    const CUresult status = cuMemHostGetDevicePointer_v2(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemHostGetFlags(unsigned int * p0, void * p1) noexcept {
  gemstone::cuda::cupti::cuMemHostGetFlags_params params{.pFlags = p0, .p = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemHostGetFlags, &params};
  try {
    const CUresult status = cuMemHostGetFlags(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemHostRegister_v2(void * p0, size_t p1, unsigned int p2) noexcept {
  gemstone::cuda::cupti::cuMemHostRegister_v2_params params{.p = p0, .bytesize = p1, .Flags = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemHostRegister_v2, &params};
  try {
    const CUresult status = cuMemHostRegister_v2(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemHostUnregister(void * p0) noexcept {
  gemstone::cuda::cupti::cuMemHostUnregister_params params{.p = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemHostUnregister, &params};
  try {
    const CUresult status = cuMemHostUnregister(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemImportFromShareableHandle(CUmemGenericAllocationHandle * p0, void * p1, CUmemAllocationHandleType p2) noexcept {
  gemstone::cuda::cupti::cuMemImportFromShareableHandle_params params{.handle = p0, .osHandle = p1, .shHandleType = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemImportFromShareableHandle, &params};
  try {
    const CUresult status = cuMemImportFromShareableHandle(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemMap(CUdeviceptr p0, size_t p1, size_t p2, CUmemGenericAllocationHandle p3, unsigned long long p4) noexcept {
  gemstone::cuda::cupti::cuMemMap_params params{.ptr = p0, .size = p1, .offset = p2, .handle = p3, .flags = p4};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemMap, &params};
  try {
    const CUresult status = cuMemMap(p0, p1, p2, p3, p4);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemPoolCreate(CUmemoryPool * p0, const CUmemPoolProps * p1) noexcept {
  gemstone::cuda::cupti::cuMemPoolCreate_params params{.pool = p0, .poolProps = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemPoolCreate, &params};
  try {
    const CUresult status = cuMemPoolCreate(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemPoolDestroy(CUmemoryPool p0) noexcept {
  gemstone::cuda::cupti::cuMemPoolDestroy_params params{.pool = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemPoolDestroy, &params};
  try {
    const CUresult status = cuMemPoolDestroy(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemPoolExportPointer(CUmemPoolPtrExportData * p0, CUdeviceptr p1) noexcept {
  gemstone::cuda::cupti::cuMemPoolExportPointer_params params{.shareData_out = p0, .ptr = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemPoolExportPointer, &params};
  try {
    const CUresult status = cuMemPoolExportPointer(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemPoolExportToShareableHandle(void * p0, CUmemoryPool p1, CUmemAllocationHandleType p2, unsigned long long p3) noexcept {
  gemstone::cuda::cupti::cuMemPoolExportToShareableHandle_params params{.handle_out = p0, .pool = p1, .handleType = p2, .flags = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemPoolExportToShareableHandle, &params};
  try {
    const CUresult status = cuMemPoolExportToShareableHandle(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemPoolGetAccess(CUmemAccess_flags * p0, CUmemoryPool p1, CUmemLocation * p2) noexcept {
  gemstone::cuda::cupti::cuMemPoolGetAccess_params params{.flags = p0, .memPool = p1, .location = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemPoolGetAccess, &params};
  try {
    const CUresult status = cuMemPoolGetAccess(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemPoolGetAttribute(CUmemoryPool p0, CUmemPool_attribute p1, void * p2) noexcept {
  gemstone::cuda::cupti::cuMemPoolGetAttribute_params params{.pool = p0, .attr = p1, .value = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemPoolGetAttribute, &params};
  try {
    const CUresult status = cuMemPoolGetAttribute(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemPoolImportFromShareableHandle(CUmemoryPool * p0, void * p1, CUmemAllocationHandleType p2, unsigned long long p3) noexcept {
  gemstone::cuda::cupti::cuMemPoolImportFromShareableHandle_params params{.pool_out = p0, .handle = p1, .handleType = p2, .flags = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemPoolImportFromShareableHandle, &params};
  try {
    const CUresult status = cuMemPoolImportFromShareableHandle(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemPoolImportPointer(CUdeviceptr * p0, CUmemoryPool p1, CUmemPoolPtrExportData * p2) noexcept {
  gemstone::cuda::cupti::cuMemPoolImportPointer_params params{.ptr_out = p0, .pool = p1, .shareData = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemPoolImportPointer, &params};
  try {
    const CUresult status = cuMemPoolImportPointer(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemPoolSetAccess(CUmemoryPool p0, const CUmemAccessDesc * p1, size_t p2) noexcept {
  gemstone::cuda::cupti::cuMemPoolSetAccess_params params{.pool = p0, .map = p1, .count = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemPoolSetAccess, &params};
  try {
    const CUresult status = cuMemPoolSetAccess(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemPoolSetAttribute(CUmemoryPool p0, CUmemPool_attribute p1, void * p2) noexcept {
  gemstone::cuda::cupti::cuMemPoolSetAttribute_params params{.pool = p0, .attr = p1, .value = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemPoolSetAttribute, &params};
  try {
    const CUresult status = cuMemPoolSetAttribute(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemPoolTrimTo(CUmemoryPool p0, size_t p1) noexcept {
  gemstone::cuda::cupti::cuMemPoolTrimTo_params params{.pool = p0, .minBytesToKeep = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemPoolTrimTo, &params};
  try {
    const CUresult status = cuMemPoolTrimTo(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemPrefetchAsync(CUdeviceptr p0, size_t p1, CUdevice p2, CUstream p3) noexcept {
  gemstone::cuda::cupti::cuMemPrefetchAsync_params params{.devPtr = p0, .count = p1, .dstDevice = p2, .hStream = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemPrefetchAsync, &params};
  try {
    const CUresult status = cuMemPrefetchAsync(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemPrefetchAsync_v2(CUdeviceptr p0, size_t p1, CUmemLocation p2, unsigned int p3, CUstream p4) noexcept {
  gemstone::cuda::cupti::cuMemPrefetchAsync_v2_params params{.devPtr = p0, .count = p1, .location = p2, .flags = p3, .hStream = p4};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemPrefetchAsync_v2, &params};
  try {
    const CUresult status = cuMemPrefetchAsync_v2(p0, p1, p2, p3, p4);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemRelease(CUmemGenericAllocationHandle p0) noexcept {
  gemstone::cuda::cupti::cuMemRelease_params params{.handle = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemRelease, &params};
  try {
    const CUresult status = cuMemRelease(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemRetainAllocationHandle(CUmemGenericAllocationHandle * p0, void * p1) noexcept {
  gemstone::cuda::cupti::cuMemRetainAllocationHandle_params params{.handle = p0, .addr = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemRetainAllocationHandle, &params};
  try {
    const CUresult status = cuMemRetainAllocationHandle(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemSetAccess(CUdeviceptr p0, size_t p1, const CUmemAccessDesc * p2, size_t p3) noexcept {
  gemstone::cuda::cupti::cuMemSetAccess_params params{.ptr = p0, .size = p1, .desc = p2, .count = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemSetAccess, &params};
  try {
    const CUresult status = cuMemSetAccess(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemSetMemPool(CUmemLocation * p0, CUmemAllocationType p1, CUmemoryPool p2) noexcept {
  gemstone::cuda::cupti::cuMemSetMemPool_params params{.location = p0, .type = p1, .pool = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemSetMemPool, &params};
  try {
    const CUresult status = cuMemSetMemPool(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemUnmap(CUdeviceptr p0, size_t p1) noexcept {
  gemstone::cuda::cupti::cuMemUnmap_params params{.ptr = p0, .size = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemUnmap, &params};
  try {
    const CUresult status = cuMemUnmap(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemcpy(CUdeviceptr p0, CUdeviceptr p1, size_t p2) noexcept {
  gemstone::cuda::cupti::cuMemcpy_params params{.dst = p0, .src = p1, .ByteCount = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemcpy, &params};
  try {
    const CUresult status = cuMemcpy(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemcpy2D(const CUDA_MEMCPY2D_v1 * p0) noexcept {
  gemstone::cuda::cupti::cuMemcpy2D_params params{.pCopy = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemcpy2D, &params};
  try {
    const CUresult status = cuMemcpy2D(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemcpy2DAsync(const CUDA_MEMCPY2D_v1 * p0, CUstream p1) noexcept {
  gemstone::cuda::cupti::cuMemcpy2DAsync_params params{.pCopy = p0, .hStream = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemcpy2DAsync, &params};
  try {
    const CUresult status = cuMemcpy2DAsync(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemcpy2DAsync_v2(const CUDA_MEMCPY2D * p0, CUstream p1) noexcept {
  gemstone::cuda::cupti::cuMemcpy2DAsync_v2_params params{.pCopy = p0, .hStream = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemcpy2DAsync_v2, &params};
  try {
    const CUresult status = cuMemcpy2DAsync_v2(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemcpy2D_v2(const CUDA_MEMCPY2D * p0) noexcept {
  gemstone::cuda::cupti::cuMemcpy2D_v2_params params{.pCopy = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemcpy2D_v2, &params};
  try {
    const CUresult status = cuMemcpy2D_v2(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemcpy3D(const CUDA_MEMCPY3D_v1 * p0) noexcept {
  gemstone::cuda::cupti::cuMemcpy3D_params params{.pCopy = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemcpy3D, &params};
  try {
    const CUresult status = cuMemcpy3D(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemcpy3DAsync(const CUDA_MEMCPY3D_v1 * p0, CUstream p1) noexcept {
  gemstone::cuda::cupti::cuMemcpy3DAsync_params params{.pCopy = p0, .hStream = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemcpy3DAsync, &params};
  try {
    const CUresult status = cuMemcpy3DAsync(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemcpy3DAsync_v2(const CUDA_MEMCPY3D * p0, CUstream p1) noexcept {
  gemstone::cuda::cupti::cuMemcpy3DAsync_v2_params params{.pCopy = p0, .hStream = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemcpy3DAsync_v2, &params};
  try {
    const CUresult status = cuMemcpy3DAsync_v2(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemcpy3D_v2(const CUDA_MEMCPY3D * p0) noexcept {
  gemstone::cuda::cupti::cuMemcpy3D_v2_params params{.pCopy = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemcpy3D_v2, &params};
  try {
    const CUresult status = cuMemcpy3D_v2(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemcpyAsync(CUdeviceptr p0, CUdeviceptr p1, size_t p2, CUstream p3) noexcept {
  gemstone::cuda::cupti::cuMemcpyAsync_params params{.dst = p0, .src = p1, .ByteCount = p2, .hStream = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemcpyAsync, &params};
  try {
    const CUresult status = cuMemcpyAsync(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemcpyAtoHAsync_v2(void * p0, CUarray p1, size_t p2, size_t p3, CUstream p4) noexcept {
  gemstone::cuda::cupti::cuMemcpyAtoHAsync_v2_params params{.dstHost = p0, .srcArray = p1, .srcOffset = p2, .ByteCount = p3, .hStream = p4};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemcpyAtoHAsync_v2, &params};
  try {
    const CUresult status = cuMemcpyAtoHAsync_v2(p0, p1, p2, p3, p4);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemcpyAtoH_v2(void * p0, CUarray p1, size_t p2, size_t p3) noexcept {
  gemstone::cuda::cupti::cuMemcpyAtoH_v2_params params{.dstHost = p0, .srcArray = p1, .srcOffset = p2, .ByteCount = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemcpyAtoH_v2, &params};
  try {
    const CUresult status = cuMemcpyAtoH_v2(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemcpyDtoDAsync_v2(CUdeviceptr p0, CUdeviceptr p1, size_t p2, CUstream p3) noexcept {
  gemstone::cuda::cupti::cuMemcpyDtoDAsync_v2_params params{.dstDevice = p0, .srcDevice = p1, .ByteCount = p2, .hStream = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemcpyDtoDAsync_v2, &params};
  try {
    const CUresult status = cuMemcpyDtoDAsync_v2(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemcpyDtoD_v2(CUdeviceptr p0, CUdeviceptr p1, size_t p2) noexcept {
  gemstone::cuda::cupti::cuMemcpyDtoD_v2_params params{.dstDevice = p0, .srcDevice = p1, .ByteCount = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemcpyDtoD_v2, &params};
  try {
    const CUresult status = cuMemcpyDtoD_v2(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemcpyDtoHAsync_v2(void * p0, CUdeviceptr p1, size_t p2, CUstream p3) noexcept {
  gemstone::cuda::cupti::cuMemcpyDtoHAsync_v2_params params{.dstHost = p0, .srcDevice = p1, .ByteCount = p2, .hStream = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemcpyDtoHAsync_v2, &params};
  try {
    const CUresult status = cuMemcpyDtoHAsync_v2(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemcpyDtoH_v2(void * p0, CUdeviceptr p1, size_t p2) noexcept {
  gemstone::cuda::cupti::cuMemcpyDtoH_v2_params params{.dstHost = p0, .srcDevice = p1, .ByteCount = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemcpyDtoH_v2, &params};
  try {
    const CUresult status = cuMemcpyDtoH_v2(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemcpyHtoAAsync_v2(CUarray p0, size_t p1, const void * p2, size_t p3, CUstream p4) noexcept {
  gemstone::cuda::cupti::cuMemcpyHtoAAsync_v2_params params{.dstArray = p0, .dstOffset = p1, .srcHost = p2, .ByteCount = p3, .hStream = p4};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemcpyHtoAAsync_v2, &params};
  try {
    const CUresult status = cuMemcpyHtoAAsync_v2(p0, p1, p2, p3, p4);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemcpyHtoA_v2(CUarray p0, size_t p1, const void * p2, size_t p3) noexcept {
  gemstone::cuda::cupti::cuMemcpyHtoA_v2_params params{.dstArray = p0, .dstOffset = p1, .srcHost = p2, .ByteCount = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemcpyHtoA_v2, &params};
  try {
    const CUresult status = cuMemcpyHtoA_v2(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemcpyHtoDAsync_v2(CUdeviceptr p0, const void * p1, size_t p2, CUstream p3) noexcept {
  gemstone::cuda::cupti::cuMemcpyHtoDAsync_v2_params params{.dstDevice = p0, .srcHost = p1, .ByteCount = p2, .hStream = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemcpyHtoDAsync_v2, &params};
  try {
    const CUresult status = cuMemcpyHtoDAsync_v2(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemcpyHtoD_v2(CUdeviceptr p0, const void * p1, size_t p2) noexcept {
  gemstone::cuda::cupti::cuMemcpyHtoD_v2_params params{.dstDevice = p0, .srcHost = p1, .ByteCount = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemcpyHtoD_v2, &params};
  try {
    const CUresult status = cuMemcpyHtoD_v2(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemcpyPeer(CUdeviceptr p0, CUcontext p1, CUdeviceptr p2, CUcontext p3, size_t p4) noexcept {
  gemstone::cuda::cupti::cuMemcpyPeer_params params{.dstDevice = p0, .dstContext = p1, .srcDevice = p2, .srcContext = p3, .ByteCount = p4};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemcpyPeer, &params};
  try {
    const CUresult status = cuMemcpyPeer(p0, p1, p2, p3, p4);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemcpyPeerAsync(CUdeviceptr p0, CUcontext p1, CUdeviceptr p2, CUcontext p3, size_t p4, CUstream p5) noexcept {
  gemstone::cuda::cupti::cuMemcpyPeerAsync_params params{.dstDevice = p0, .dstContext = p1, .srcDevice = p2, .srcContext = p3, .ByteCount = p4, .hStream = p5};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemcpyPeerAsync, &params};
  try {
    const CUresult status = cuMemcpyPeerAsync(p0, p1, p2, p3, p4, p5);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemsetD16Async(CUdeviceptr p0, unsigned short p1, size_t p2, CUstream p3) noexcept {
  gemstone::cuda::cupti::cuMemsetD16Async_params params{.dstDevice = p0, .us = p1, .N = p2, .hStream = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemsetD16Async, &params};
  try {
    const CUresult status = cuMemsetD16Async(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemsetD16_v2(CUdeviceptr p0, unsigned short p1, size_t p2) noexcept {
  gemstone::cuda::cupti::cuMemsetD16_v2_params params{.dstDevice = p0, .us = p1, .N = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemsetD16_v2, &params};
  try {
    const CUresult status = cuMemsetD16_v2(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemsetD2D16Async(CUdeviceptr p0, size_t p1, unsigned short p2, size_t p3, size_t p4, CUstream p5) noexcept {
  gemstone::cuda::cupti::cuMemsetD2D16Async_params params{.dstDevice = p0, .dstPitch = p1, .us = p2, .Width = p3, .Height = p4, .hStream = p5};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemsetD2D16Async, &params};
  try {
    const CUresult status = cuMemsetD2D16Async(p0, p1, p2, p3, p4, p5);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemsetD2D16_v2(CUdeviceptr p0, size_t p1, unsigned short p2, size_t p3, size_t p4) noexcept {
  gemstone::cuda::cupti::cuMemsetD2D16_v2_params params{.dstDevice = p0, .dstPitch = p1, .us = p2, .Width = p3, .Height = p4};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemsetD2D16_v2, &params};
  try {
    const CUresult status = cuMemsetD2D16_v2(p0, p1, p2, p3, p4);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemsetD2D32Async(CUdeviceptr p0, size_t p1, unsigned int p2, size_t p3, size_t p4, CUstream p5) noexcept {
  gemstone::cuda::cupti::cuMemsetD2D32Async_params params{.dstDevice = p0, .dstPitch = p1, .ui = p2, .Width = p3, .Height = p4, .hStream = p5};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemsetD2D32Async, &params};
  try {
    const CUresult status = cuMemsetD2D32Async(p0, p1, p2, p3, p4, p5);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemsetD2D32_v2(CUdeviceptr p0, size_t p1, unsigned int p2, size_t p3, size_t p4) noexcept {
  gemstone::cuda::cupti::cuMemsetD2D32_v2_params params{.dstDevice = p0, .dstPitch = p1, .ui = p2, .Width = p3, .Height = p4};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemsetD2D32_v2, &params};
  try {
    const CUresult status = cuMemsetD2D32_v2(p0, p1, p2, p3, p4);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemsetD2D8Async(CUdeviceptr p0, size_t p1, unsigned char p2, size_t p3, size_t p4, CUstream p5) noexcept {
  gemstone::cuda::cupti::cuMemsetD2D8Async_params params{.dstDevice = p0, .dstPitch = p1, .uc = p2, .Width = p3, .Height = p4, .hStream = p5};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemsetD2D8Async, &params};
  try {
    const CUresult status = cuMemsetD2D8Async(p0, p1, p2, p3, p4, p5);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemsetD2D8_v2(CUdeviceptr p0, size_t p1, unsigned char p2, size_t p3, size_t p4) noexcept {
  gemstone::cuda::cupti::cuMemsetD2D8_v2_params params{.dstDevice = p0, .dstPitch = p1, .uc = p2, .Width = p3, .Height = p4};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemsetD2D8_v2, &params};
  try {
    const CUresult status = cuMemsetD2D8_v2(p0, p1, p2, p3, p4);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemsetD32Async(CUdeviceptr p0, unsigned int p1, size_t p2, CUstream p3) noexcept {
  gemstone::cuda::cupti::cuMemsetD32Async_params params{.dstDevice = p0, .ui = p1, .N = p2, .hStream = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemsetD32Async, &params};
  try {
    const CUresult status = cuMemsetD32Async(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemsetD32_v2(CUdeviceptr p0, unsigned int p1, size_t p2) noexcept {
  gemstone::cuda::cupti::cuMemsetD32_v2_params params{.dstDevice = p0, .ui = p1, .N = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemsetD32_v2, &params};
  try {
    const CUresult status = cuMemsetD32_v2(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemsetD8Async(CUdeviceptr p0, unsigned char p1, size_t p2, CUstream p3) noexcept {
  gemstone::cuda::cupti::cuMemsetD8Async_params params{.dstDevice = p0, .uc = p1, .N = p2, .hStream = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemsetD8Async, &params};
  try {
    const CUresult status = cuMemsetD8Async(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemsetD8_v2(CUdeviceptr p0, unsigned char p1, size_t p2) noexcept {
  gemstone::cuda::cupti::cuMemsetD8_v2_params params{.dstDevice = p0, .uc = p1, .N = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemsetD8_v2, &params};
  try {
    const CUresult status = cuMemsetD8_v2(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMipmappedArrayCreate(CUmipmappedArray * p0, const CUDA_ARRAY3D_DESCRIPTOR * p1, unsigned int p2) noexcept {
  gemstone::cuda::cupti::cuMipmappedArrayCreate_params params{.pHandle = p0, .pMipmappedArrayDesc = p1, .numMipmapLevels = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMipmappedArrayCreate, &params};
  try {
    const CUresult status = cuMipmappedArrayCreate(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMipmappedArrayDestroy(CUmipmappedArray p0) noexcept {
  gemstone::cuda::cupti::cuMipmappedArrayDestroy_params params{.hMipmappedArray = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMipmappedArrayDestroy, &params};
  try {
    const CUresult status = cuMipmappedArrayDestroy(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMipmappedArrayGetLevel(CUarray * p0, CUmipmappedArray p1, unsigned int p2) noexcept {
  gemstone::cuda::cupti::cuMipmappedArrayGetLevel_params params{.pLevelArray = p0, .hMipmappedArray = p1, .level = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMipmappedArrayGetLevel, &params};
  try {
    const CUresult status = cuMipmappedArrayGetLevel(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuModuleGetFunction(CUfunction * p0, CUmodule p1, const char * p2) noexcept {
  gemstone::cuda::cupti::cuModuleGetFunction_params params{.hfunc = p0, .hmod = p1, .name = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuModuleGetFunction, &params};
  try {
    const CUresult status = cuModuleGetFunction(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuModuleGetGlobal(CUdeviceptr_v1 * p0, unsigned * p1, CUmodule p2, const char * p3) noexcept {
  gemstone::cuda::cupti::cuModuleGetGlobal_params params{.dptr = p0, .bytes = p1, .hmod = p2, .name = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuModuleGetGlobal, &params};
  try {
    const CUresult status = cuModuleGetGlobal(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuModuleGetGlobal_v2(CUdeviceptr * p0, size_t * p1, CUmodule p2, const char * p3) noexcept {
  gemstone::cuda::cupti::cuModuleGetGlobal_v2_params params{.dptr = p0, .bytes = p1, .hmod = p2, .name = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuModuleGetGlobal_v2, &params};
  try {
    const CUresult status = cuModuleGetGlobal_v2(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuModuleGetLoadingMode(CUmoduleLoadingMode * p0) noexcept {
  gemstone::cuda::cupti::cuModuleGetLoadingMode_params params{.mode = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuModuleGetLoadingMode, &params};
  try {
    const CUresult status = cuModuleGetLoadingMode(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuModuleGetSurfRef(CUsurfref * p0, CUmodule p1, const char * p2) noexcept {
  gemstone::cuda::cupti::cuModuleGetSurfRef_params params{.pSurfRef = p0, .hmod = p1, .name = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuModuleGetSurfRef, &params};
  try {
    const CUresult status = cuModuleGetSurfRef(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuModuleGetTexRef(CUtexref * p0, CUmodule p1, const char * p2) noexcept {
  gemstone::cuda::cupti::cuModuleGetTexRef_params params{.pTexRef = p0, .hmod = p1, .name = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuModuleGetTexRef, &params};
  try {
    const CUresult status = cuModuleGetTexRef(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuModuleLoad(CUmodule * p0, const char * p1) noexcept {
  gemstone::cuda::cupti::cuModuleLoad_params params{.module = p0, .fname = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuModuleLoad, &params};
  try {
    const CUresult status = cuModuleLoad(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuModuleLoadData(CUmodule * p0, const void * p1) noexcept {
  gemstone::cuda::cupti::cuModuleLoadData_params params{.module = p0, .image = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuModuleLoadData, &params};
  try {
    const CUresult status = cuModuleLoadData(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuModuleLoadDataEx(CUmodule * p0, const void * p1, unsigned int p2, CUjit_option * p3, void ** p4) noexcept {
  gemstone::cuda::cupti::cuModuleLoadDataEx_params params{.module = p0, .image = p1, .numOptions = p2, .options = p3, .optionValues = p4};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuModuleLoadDataEx, &params};
  try {
    const CUresult status = cuModuleLoadDataEx(p0, p1, p2, p3, p4);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuModuleLoadFatBinary(CUmodule * p0, const void * p1) noexcept {
  gemstone::cuda::cupti::cuModuleLoadFatBinary_params params{.module = p0, .fatCubin = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuModuleLoadFatBinary, &params};
  try {
    const CUresult status = cuModuleLoadFatBinary(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuModuleUnload(CUmodule p0) noexcept {
  gemstone::cuda::cupti::cuModuleUnload_params params{.hmod = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuModuleUnload, &params};
  try {
    const CUresult status = cuModuleUnload(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuOccupancyAvailableDynamicSMemPerBlock(size_t * p0, CUfunction p1, int p2, int p3) noexcept {
  gemstone::cuda::cupti::cuOccupancyAvailableDynamicSMemPerBlock_params params{.dynamicSmemSize = p0, .func = p1, .numBlocks = p2, .blockSize = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuOccupancyAvailableDynamicSMemPerBlock, &params};
  try {
    const CUresult status = cuOccupancyAvailableDynamicSMemPerBlock(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuOccupancyMaxActiveBlocksPerMultiprocessor(int * p0, CUfunction p1, int p2, size_t p3) noexcept {
  gemstone::cuda::cupti::cuOccupancyMaxActiveBlocksPerMultiprocessor_params params{.numBlocks = p0, .func = p1, .blockSize = p2, .dynamicSMemSize = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuOccupancyMaxActiveBlocksPerMultiprocessor, &params};
  try {
    const CUresult status = cuOccupancyMaxActiveBlocksPerMultiprocessor(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuOccupancyMaxActiveBlocksPerMultiprocessorWithFlags(int * p0, CUfunction p1, int p2, size_t p3, unsigned int p4) noexcept {
  gemstone::cuda::cupti::cuOccupancyMaxActiveBlocksPerMultiprocessorWithFlags_params params{.numBlocks = p0, .func = p1, .blockSize = p2, .dynamicSMemSize = p3, .flags = p4};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuOccupancyMaxActiveBlocksPerMultiprocessorWithFlags, &params};
  try {
    const CUresult status = cuOccupancyMaxActiveBlocksPerMultiprocessorWithFlags(p0, p1, p2, p3, p4);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuOccupancyMaxActiveClusters(int * p0, CUfunction p1, const CUlaunchConfig * p2) noexcept {
  gemstone::cuda::cupti::cuOccupancyMaxActiveClusters_params params{.numClusters = p0, .func = p1, .config = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuOccupancyMaxActiveClusters, &params};
  try {
    const CUresult status = cuOccupancyMaxActiveClusters(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuOccupancyMaxPotentialBlockSize(int * p0, int * p1, CUfunction p2, CUoccupancyB2DSize p3, size_t p4, int p5) noexcept {
  gemstone::cuda::cupti::cuOccupancyMaxPotentialBlockSize_params params{.minGridSize = p0, .blockSize = p1, .func = p2, .blockSizeToDynamicSMemSize = p3, .dynamicSMemSize = p4, .blockSizeLimit = p5};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuOccupancyMaxPotentialBlockSize, &params};
  try {
    const CUresult status = cuOccupancyMaxPotentialBlockSize(p0, p1, p2, p3, p4, p5);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuOccupancyMaxPotentialBlockSizeWithFlags(int * p0, int * p1, CUfunction p2, CUoccupancyB2DSize p3, size_t p4, int p5, unsigned int p6) noexcept {
  gemstone::cuda::cupti::cuOccupancyMaxPotentialBlockSizeWithFlags_params params{.minGridSize = p0, .blockSize = p1, .func = p2, .blockSizeToDynamicSMemSize = p3, .dynamicSMemSize = p4, .blockSizeLimit = p5, .flags = p6};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuOccupancyMaxPotentialBlockSizeWithFlags, &params};
  try {
    const CUresult status = cuOccupancyMaxPotentialBlockSizeWithFlags(p0, p1, p2, p3, p4, p5, p6);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuOccupancyMaxPotentialClusterSize(int * p0, CUfunction p1, const CUlaunchConfig * p2) noexcept {
  gemstone::cuda::cupti::cuOccupancyMaxPotentialClusterSize_params params{.clusterSize = p0, .func = p1, .config = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuOccupancyMaxPotentialClusterSize, &params};
  try {
    const CUresult status = cuOccupancyMaxPotentialClusterSize(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuPointerGetAttribute(void * p0, CUpointer_attribute p1, CUdeviceptr p2) noexcept {
  gemstone::cuda::cupti::cuPointerGetAttribute_params params{.data = p0, .attribute = p1, .ptr = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuPointerGetAttribute, &params};
  try {
    const CUresult status = cuPointerGetAttribute(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuPointerGetAttributes(unsigned int p0, CUpointer_attribute * p1, void ** p2, CUdeviceptr p3) noexcept {
  gemstone::cuda::cupti::cuPointerGetAttributes_params params{.numAttributes = p0, .attributes = p1, .data = p2, .ptr = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuPointerGetAttributes, &params};
  try {
    const CUresult status = cuPointerGetAttributes(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuPointerSetAttribute(const void * p0, CUpointer_attribute p1, CUdeviceptr p2) noexcept {
  gemstone::cuda::cupti::cuPointerSetAttribute_params params{.value = p0, .attribute = p1, .ptr = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuPointerSetAttribute, &params};
  try {
    const CUresult status = cuPointerSetAttribute(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuProfilerStart() noexcept {
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuProfilerStart, nullptr};
  try {
    const CUresult status = cuProfilerStart();
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuProfilerStop() noexcept {
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuProfilerStop, nullptr};
  try {
    const CUresult status = cuProfilerStop();
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuSignalExternalSemaphoresAsync(const CUexternalSemaphore * p0, const CUDA_EXTERNAL_SEMAPHORE_SIGNAL_PARAMS * p1, unsigned int p2, CUstream p3) noexcept {
  gemstone::cuda::cupti::cuSignalExternalSemaphoresAsync_params params{.extSemArray = p0, .paramsArray = p1, .numExtSems = p2, .stream = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuSignalExternalSemaphoresAsync, &params};
  try {
    const CUresult status = cuSignalExternalSemaphoresAsync(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuStreamAddCallback(CUstream p0, CUstreamCallback p1, void * p2, unsigned int p3) noexcept {
  gemstone::cuda::cupti::cuStreamAddCallback_params params{.hStream = p0, .callback = p1, .userData = p2, .flags = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuStreamAddCallback, &params};
  try {
    const CUresult status = cuStreamAddCallback(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuStreamAttachMemAsync(CUstream p0, CUdeviceptr p1, size_t p2, unsigned int p3) noexcept {
  gemstone::cuda::cupti::cuStreamAttachMemAsync_params params{.hStream = p0, .dptr = p1, .length = p2, .flags = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuStreamAttachMemAsync, &params};
  try {
    const CUresult status = cuStreamAttachMemAsync(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuStreamBeginCaptureToGraph(CUstream p0, CUgraph p1, const CUgraphNode * p2, const CUgraphEdgeData * p3, size_t p4, CUstreamCaptureMode p5) noexcept {
  gemstone::cuda::cupti::cuStreamBeginCaptureToGraph_params params{.hStream = p0, .hGraph = p1, .dependencies = p2, .dependencyData = p3, .numDependencies = p4, .mode = p5};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuStreamBeginCaptureToGraph, &params};
  try {
    const CUresult status = cuStreamBeginCaptureToGraph(p0, p1, p2, p3, p4, p5);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuStreamBeginCapture_v2(CUstream p0, CUstreamCaptureMode p1) noexcept {
  gemstone::cuda::cupti::cuStreamBeginCapture_v2_params params{.hStream = p0, .mode = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuStreamBeginCapture_v2, &params};
  try {
    const CUresult status = cuStreamBeginCapture_v2(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuStreamCopyAttributes(CUstream p0, CUstream p1) noexcept {
  gemstone::cuda::cupti::cuStreamCopyAttributes_params params{.dstStream = p0, .srcStream = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuStreamCopyAttributes, &params};
  try {
    const CUresult status = cuStreamCopyAttributes(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuStreamCreate(CUstream * p0, unsigned int p1) noexcept {
  gemstone::cuda::cupti::cuStreamCreate_params params{.phStream = p0, .Flags = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuStreamCreate, &params};
  try {
    const CUresult status = cuStreamCreate(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuStreamCreateWithPriority(CUstream * p0, unsigned int p1, int p2) noexcept {
  gemstone::cuda::cupti::cuStreamCreateWithPriority_params params{.phStream = p0, .flags = p1, .priority = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuStreamCreateWithPriority, &params};
  try {
    const CUresult status = cuStreamCreateWithPriority(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuStreamDestroy_v2(CUstream p0) noexcept {
  gemstone::cuda::cupti::cuStreamDestroy_v2_params params{.hStream = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuStreamDestroy_v2, &params};
  try {
    const CUresult status = cuStreamDestroy_v2(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuStreamEndCapture(CUstream p0, CUgraph * p1) noexcept {
  gemstone::cuda::cupti::cuStreamEndCapture_params params{.hStream = p0, .phGraph = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuStreamEndCapture, &params};
  try {
    const CUresult status = cuStreamEndCapture(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuStreamGetAttribute(CUstream p0, CUstreamAttrID p1, CUstreamAttrValue * p2) noexcept {
  gemstone::cuda::cupti::cuStreamGetAttribute_params params{.hStream = p0, .attr = p1, .value = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuStreamGetAttribute, &params};
  try {
    const CUresult status = cuStreamGetAttribute(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuStreamGetCaptureInfo(CUstream p0, CUstreamCaptureStatus * p1, cuuint64_t * p2) noexcept {
  gemstone::cuda::cupti::cuStreamGetCaptureInfo_params params{.hStream = p0, .captureStatus_out = p1, .id_out = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuStreamGetCaptureInfo, &params};
  try {
    const CUresult status = cuStreamGetCaptureInfo(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuStreamGetCaptureInfo_v2(CUstream p0, CUstreamCaptureStatus * p1, cuuint64_t * p2, CUgraph * p3, const CUgraphNode ** p4, size_t * p5) noexcept {
  gemstone::cuda::cupti::cuStreamGetCaptureInfo_v2_params params{.hStream = p0, .captureStatus_out = p1, .id_out = p2, .graph_out = p3, .dependencies_out = p4, .numDependencies_out = p5};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuStreamGetCaptureInfo_v2, &params};
  try {
    const CUresult status = cuStreamGetCaptureInfo_v2(p0, p1, p2, p3, p4, p5);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuStreamGetCaptureInfo_v3(CUstream p0, CUstreamCaptureStatus * p1, cuuint64_t * p2, CUgraph * p3, const CUgraphNode ** p4, const CUgraphEdgeData ** p5, size_t * p6) noexcept {
  gemstone::cuda::cupti::cuStreamGetCaptureInfo_v3_params params{.hStream = p0, .captureStatus_out = p1, .id_out = p2, .graph_out = p3, .dependencies_out = p4, .edgeData_out = p5, .numDependencies_out = p6};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuStreamGetCaptureInfo_v3, &params};
  try {
    const CUresult status = cuStreamGetCaptureInfo_v3(p0, p1, p2, p3, p4, p5, p6);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuStreamGetCtx(CUstream p0, CUcontext * p1) noexcept {
  gemstone::cuda::cupti::cuStreamGetCtx_params params{.hStream = p0, .pctx = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuStreamGetCtx, &params};
  try {
    const CUresult status = cuStreamGetCtx(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuStreamGetCtx_v2(CUstream p0, CUcontext * p1, CUgreenCtx * p2) noexcept {
  gemstone::cuda::cupti::cuStreamGetCtx_v2_params params{.hStream = p0, .pCtx = p1, .pGreenCtx = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuStreamGetCtx_v2, &params};
  try {
    const CUresult status = cuStreamGetCtx_v2(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuStreamGetFlags(CUstream p0, unsigned int * p1) noexcept {
  gemstone::cuda::cupti::cuStreamGetFlags_params params{.hStream = p0, .flags = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuStreamGetFlags, &params};
  try {
    const CUresult status = cuStreamGetFlags(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuStreamGetGreenCtx(CUstream p0, CUgreenCtx * p1) noexcept {
  gemstone::cuda::cupti::cuStreamGetGreenCtx_params params{.hStream = p0, .phCtx = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuStreamGetGreenCtx, &params};
  try {
    const CUresult status = cuStreamGetGreenCtx(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuStreamGetId(CUstream p0, unsigned long long * p1) noexcept {
  gemstone::cuda::cupti::cuStreamGetId_params params{.hStream = p0, .streamId = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuStreamGetId, &params};
  try {
    const CUresult status = cuStreamGetId(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuStreamGetPriority(CUstream p0, int * p1) noexcept {
  gemstone::cuda::cupti::cuStreamGetPriority_params params{.hStream = p0, .priority = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuStreamGetPriority, &params};
  try {
    const CUresult status = cuStreamGetPriority(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuStreamIsCapturing(CUstream p0, CUstreamCaptureStatus * p1) noexcept {
  gemstone::cuda::cupti::cuStreamIsCapturing_params params{.hStream = p0, .captureStatus = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuStreamIsCapturing, &params};
  try {
    const CUresult status = cuStreamIsCapturing(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuStreamQuery(CUstream p0) noexcept {
  gemstone::cuda::cupti::cuStreamQuery_params params{.hStream = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuStreamQuery, &params};
  try {
    const CUresult status = cuStreamQuery(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuStreamSetAttribute(CUstream p0, CUstreamAttrID p1, const CUstreamAttrValue * p2) noexcept {
  gemstone::cuda::cupti::cuStreamSetAttribute_params params{.hStream = p0, .attr = p1, .param = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuStreamSetAttribute, &params};
  try {
    const CUresult status = cuStreamSetAttribute(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuStreamSynchronize(CUstream p0) noexcept {
  gemstone::cuda::cupti::cuStreamSynchronize_params params{.hStream = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuStreamSynchronize, &params};
  try {
    const CUresult status = cuStreamSynchronize(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuStreamUpdateCaptureDependencies_v2(CUstream p0, CUgraphNode * p1, const CUgraphEdgeData * p2, size_t p3, unsigned int p4) noexcept {
  gemstone::cuda::cupti::cuStreamUpdateCaptureDependencies_v2_params params{.hStream = p0, .dependencies = p1, .dependencyData = p2, .numDependencies = p3, .flags = p4};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuStreamUpdateCaptureDependencies_v2, &params};
  try {
    const CUresult status = cuStreamUpdateCaptureDependencies_v2(p0, p1, p2, p3, p4);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuStreamWaitEvent(CUstream p0, CUevent p1, unsigned int p2) noexcept {
  gemstone::cuda::cupti::cuStreamWaitEvent_params params{.hStream = p0, .hEvent = p1, .Flags = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuStreamWaitEvent, &params};
  try {
    const CUresult status = cuStreamWaitEvent(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuSurfObjectCreate(CUsurfObject * p0, const CUDA_RESOURCE_DESC * p1) noexcept {
  gemstone::cuda::cupti::cuSurfObjectCreate_params params{.pSurfObject = p0, .pResDesc = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuSurfObjectCreate, &params};
  try {
    const CUresult status = cuSurfObjectCreate(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuSurfObjectDestroy(CUsurfObject p0) noexcept {
  gemstone::cuda::cupti::cuSurfObjectDestroy_params params{.surfObject = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuSurfObjectDestroy, &params};
  try {
    const CUresult status = cuSurfObjectDestroy(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuSurfObjectGetResourceDesc(CUDA_RESOURCE_DESC * p0, CUsurfObject p1) noexcept {
  gemstone::cuda::cupti::cuSurfObjectGetResourceDesc_params params{.pResDesc = p0, .surfObject = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuSurfObjectGetResourceDesc, &params};
  try {
    const CUresult status = cuSurfObjectGetResourceDesc(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuTensorMapEncodeIm2col(CUtensorMap * p0, CUtensorMapDataType p1, cuuint32_t p2, void * p3, const cuuint64_t * p4, const cuuint64_t * p5, const int * p6, const int * p7, cuuint32_t p8, cuuint32_t p9, const cuuint32_t * p10, CUtensorMapInterleave p11, CUtensorMapSwizzle p12, CUtensorMapL2promotion p13, CUtensorMapFloatOOBfill p14) noexcept {
  gemstone::cuda::cupti::cuTensorMapEncodeIm2col_params params{.tensorMap = p0, .tensorDataType = p1, .tensorRank = p2, .globalAddress = p3, .globalDim = p4, .globalStrides = p5, .pixelBoxLowerCorner = p6, .pixelBoxUpperCorner = p7, .channelsPerPixel = p8, .pixelsPerColumn = p9, .elementStrides = p10, .interleave = p11, .swizzle = p12, .l2Promotion = p13, .oobFill = p14};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuTensorMapEncodeIm2col, &params};
  try {
    const CUresult status = cuTensorMapEncodeIm2col(p0, p1, p2, p3, p4, p5, p6, p7, p8, p9, p10, p11, p12, p13, p14);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuTensorMapEncodeIm2colWide(CUtensorMap * p0, CUtensorMapDataType p1, cuuint32_t p2, void * p3, const cuuint64_t * p4, const cuuint64_t * p5, int p6, int p7, cuuint32_t p8, cuuint32_t p9, const cuuint32_t * p10, CUtensorMapInterleave p11, CUtensorMapIm2ColWideMode p12, CUtensorMapSwizzle p13, CUtensorMapL2promotion p14, CUtensorMapFloatOOBfill p15) noexcept {
  gemstone::cuda::cupti::cuTensorMapEncodeIm2colWide_params params{.tensorMap = p0, .tensorDataType = p1, .tensorRank = p2, .globalAddress = p3, .globalDim = p4, .globalStrides = p5, .pixelBoxLowerCornerWidth = p6, .pixelBoxUpperCornerWidth = p7, .channelsPerPixel = p8, .pixelsPerColumn = p9, .elementStrides = p10, .interleave = p11, .mode = p12, .swizzle = p13, .l2Promotion = p14, .oobFill = p15};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuTensorMapEncodeIm2colWide, &params};
  try {
    const CUresult status = cuTensorMapEncodeIm2colWide(p0, p1, p2, p3, p4, p5, p6, p7, p8, p9, p10, p11, p12, p13, p14, p15);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuTensorMapEncodeTiled(CUtensorMap * p0, CUtensorMapDataType p1, cuuint32_t p2, void * p3, const cuuint64_t * p4, const cuuint64_t * p5, const cuuint32_t * p6, const cuuint32_t * p7, CUtensorMapInterleave p8, CUtensorMapSwizzle p9, CUtensorMapL2promotion p10, CUtensorMapFloatOOBfill p11) noexcept {
  gemstone::cuda::cupti::cuTensorMapEncodeTiled_params params{.tensorMap = p0, .tensorDataType = p1, .tensorRank = p2, .globalAddress = p3, .globalDim = p4, .globalStrides = p5, .boxDim = p6, .elementStrides = p7, .interleave = p8, .swizzle = p9, .l2Promotion = p10, .oobFill = p11};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuTensorMapEncodeTiled, &params};
  try {
    const CUresult status = cuTensorMapEncodeTiled(p0, p1, p2, p3, p4, p5, p6, p7, p8, p9, p10, p11);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuTensorMapReplaceAddress(CUtensorMap * p0, void * p1) noexcept {
  gemstone::cuda::cupti::cuTensorMapReplaceAddress_params params{.tensorMap = p0, .globalAddress = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuTensorMapReplaceAddress, &params};
  try {
    const CUresult status = cuTensorMapReplaceAddress(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuTexObjectCreate(CUtexObject * p0, const CUDA_RESOURCE_DESC * p1, const CUDA_TEXTURE_DESC * p2, const CUDA_RESOURCE_VIEW_DESC * p3) noexcept {
  gemstone::cuda::cupti::cuTexObjectCreate_params params{.pTexObject = p0, .pResDesc = p1, .pTexDesc = p2, .pResViewDesc = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuTexObjectCreate, &params};
  try {
    const CUresult status = cuTexObjectCreate(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuTexObjectDestroy(CUtexObject p0) noexcept {
  gemstone::cuda::cupti::cuTexObjectDestroy_params params{.texObject = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuTexObjectDestroy, &params};
  try {
    const CUresult status = cuTexObjectDestroy(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuTexObjectGetResourceDesc(CUDA_RESOURCE_DESC * p0, CUtexObject p1) noexcept {
  gemstone::cuda::cupti::cuTexObjectGetResourceDesc_params params{.pResDesc = p0, .texObject = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuTexObjectGetResourceDesc, &params};
  try {
    const CUresult status = cuTexObjectGetResourceDesc(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuTexObjectGetResourceViewDesc(CUDA_RESOURCE_VIEW_DESC * p0, CUtexObject p1) noexcept {
  gemstone::cuda::cupti::cuTexObjectGetResourceViewDesc_params params{.pResViewDesc = p0, .texObject = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuTexObjectGetResourceViewDesc, &params};
  try {
    const CUresult status = cuTexObjectGetResourceViewDesc(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuTexObjectGetTextureDesc(CUDA_TEXTURE_DESC * p0, CUtexObject p1) noexcept {
  gemstone::cuda::cupti::cuTexObjectGetTextureDesc_params params{.pTexDesc = p0, .texObject = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuTexObjectGetTextureDesc, &params};
  try {
    const CUresult status = cuTexObjectGetTextureDesc(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuThreadExchangeStreamCaptureMode(CUstreamCaptureMode * p0) noexcept {
  gemstone::cuda::cupti::cuThreadExchangeStreamCaptureMode_params params{.mode = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuThreadExchangeStreamCaptureMode, &params};
  try {
    const CUresult status = cuThreadExchangeStreamCaptureMode(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuUserObjectCreate(CUuserObject * p0, void * p1, CUhostFn p2, unsigned int p3, unsigned int p4) noexcept {
  gemstone::cuda::cupti::cuUserObjectCreate_params params{.object_out = p0, .ptr = p1, .destroy = p2, .initialRefcount = p3, .flags = p4};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuUserObjectCreate, &params};
  try {
    const CUresult status = cuUserObjectCreate(p0, p1, p2, p3, p4);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuUserObjectRelease(CUuserObject p0, unsigned int p1) noexcept {
  gemstone::cuda::cupti::cuUserObjectRelease_params params{.object = p0, .count = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuUserObjectRelease, &params};
  try {
    const CUresult status = cuUserObjectRelease(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuWaitExternalSemaphoresAsync(const CUexternalSemaphore * p0, const CUDA_EXTERNAL_SEMAPHORE_WAIT_PARAMS * p1, unsigned int p2, CUstream p3) noexcept {
  gemstone::cuda::cupti::cuWaitExternalSemaphoresAsync_params params{.extSemArray = p0, .paramsArray = p1, .numExtSems = p2, .stream = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuWaitExternalSemaphoresAsync, &params};
  try {
    const CUresult status = cuWaitExternalSemaphoresAsync(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

struct cudaChannelFormatDesc gemstone_boundary_cudaCreateChannelDesc(int p0, int p1, int p2, int p3, enum cudaChannelFormatKind p4) noexcept {
  try { return cudaCreateChannelDesc(p0, p1, p2, p3, p4); } catch (...) { gemstone::boundary::unreportable(); }
}

cudaError_t gemstone_boundary_cudaCreateSurfaceObject(cudaSurfaceObject_t * p0, const struct cudaResourceDesc * p1) noexcept {
  try { return gemstone_cuda_record_error(cudaCreateSurfaceObject(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaCreateTextureObject(cudaTextureObject_t * p0, const struct cudaResourceDesc * p1, const struct cudaTextureDesc * p2, const struct cudaResourceViewDesc * p3) noexcept {
  try { return gemstone_cuda_record_error(cudaCreateTextureObject(p0, p1, p2, p3)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaDestroyExternalMemory(cudaExternalMemory_t p0) noexcept {
  try { return gemstone_cuda_record_error(cudaDestroyExternalMemory(p0)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaDestroyExternalSemaphore(cudaExternalSemaphore_t p0) noexcept {
  try { return gemstone_cuda_record_error(cudaDestroyExternalSemaphore(p0)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaDestroySurfaceObject(cudaSurfaceObject_t p0) noexcept {
  try { return gemstone_cuda_record_error(cudaDestroySurfaceObject(p0)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaDestroyTextureObject(cudaTextureObject_t p0) noexcept {
  try { return gemstone_cuda_record_error(cudaDestroyTextureObject(p0)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaDeviceCanAccessPeer(int * p0, int p1, int p2) noexcept {
  try { return gemstone_cuda_record_error(cudaDeviceCanAccessPeer(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaDeviceDisablePeerAccess(int p0) noexcept {
  try { return gemstone_cuda_record_error(cudaDeviceDisablePeerAccess(p0)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaDeviceEnablePeerAccess(int p0, unsigned int p1) noexcept {
  try { return gemstone_cuda_record_error(cudaDeviceEnablePeerAccess(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaDeviceGetAttribute(int * p0, enum cudaDeviceAttr p1, int p2) noexcept {
  try { return gemstone_cuda_record_error(cudaDeviceGetAttribute(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaDeviceGetDefaultMemPool(cudaMemPool_t * p0, int p1) noexcept {
  try { return gemstone_cuda_record_error(cudaDeviceGetDefaultMemPool(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaDeviceGetGraphMemAttribute(int p0, enum cudaGraphMemAttributeType p1, void * p2) noexcept {
  try { return gemstone_cuda_record_error(cudaDeviceGetGraphMemAttribute(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaDeviceGetLimit(size_t * p0, enum cudaLimit p1) noexcept {
  try { return gemstone_cuda_record_error(cudaDeviceGetLimit(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaDeviceGetMemPool(cudaMemPool_t * p0, int p1) noexcept {
  try { return gemstone_cuda_record_error(cudaDeviceGetMemPool(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaDeviceGetPCIBusId(char * p0, int p1, int p2) noexcept {
  try { return gemstone_cuda_record_error(cudaDeviceGetPCIBusId(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaDeviceGetStreamPriorityRange(int * p0, int * p1) noexcept {
  try { return gemstone_cuda_record_error(cudaDeviceGetStreamPriorityRange(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaDeviceGraphMemTrim(int p0) noexcept {
  try { return gemstone_cuda_record_error(cudaDeviceGraphMemTrim(p0)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaDeviceReset() noexcept {
  try { return gemstone_cuda_record_error(cudaDeviceReset()); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaDeviceSetGraphMemAttribute(int p0, enum cudaGraphMemAttributeType p1, void * p2) noexcept {
  try { return gemstone_cuda_record_error(cudaDeviceSetGraphMemAttribute(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaDeviceSetLimit(enum cudaLimit p0, size_t p1) noexcept {
  try { return gemstone_cuda_record_error(cudaDeviceSetLimit(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaDeviceSetMemPool(int p0, cudaMemPool_t p1) noexcept {
  try { return gemstone_cuda_record_error(cudaDeviceSetMemPool(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaDeviceSynchronize() noexcept {
  try { return gemstone_cuda_record_error(cudaDeviceSynchronize()); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaDriverGetVersion(int * p0) noexcept {
  try { return gemstone_cuda_record_error(cudaDriverGetVersion(p0)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaEventCreate(cudaEvent_t * p0) noexcept {
  try { return gemstone_cuda_record_error(cudaEventCreate(p0)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaEventCreateWithFlags(cudaEvent_t * p0, unsigned int p1) noexcept {
  try { return gemstone_cuda_record_error(cudaEventCreateWithFlags(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaEventDestroy(cudaEvent_t p0) noexcept {
  try { return gemstone_cuda_record_error(cudaEventDestroy(p0)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaEventElapsedTime(float * p0, cudaEvent_t p1, cudaEvent_t p2) noexcept {
  try { return gemstone_cuda_record_error(cudaEventElapsedTime(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaEventQuery(cudaEvent_t p0) noexcept {
  try {
    const auto status = cudaEventQuery(p0);
    if (status != cudaErrorNotReady) gemstone_cuda_record_error(status);
    return status;
  } catch (...) {
    const auto status = gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown);
    if (status != cudaErrorNotReady) gemstone_cuda_record_error(status);
    return status;
  }
}

cudaError_t gemstone_boundary_cudaEventRecord(cudaEvent_t p0, cudaStream_t p1) noexcept {
  try { return gemstone_cuda_record_error(cudaEventRecord(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaEventRecordWithFlags(cudaEvent_t p0, cudaStream_t p1, unsigned int p2) noexcept {
  try { return gemstone_cuda_record_error(cudaEventRecordWithFlags(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaEventSynchronize(cudaEvent_t p0) noexcept {
  try { return gemstone_cuda_record_error(cudaEventSynchronize(p0)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaExternalMemoryGetMappedBuffer(void ** p0, cudaExternalMemory_t p1, const struct cudaExternalMemoryBufferDesc * p2) noexcept {
  try { return gemstone_cuda_record_error(cudaExternalMemoryGetMappedBuffer(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaFree(void * p0) noexcept {
  try { return gemstone_cuda_record_error(cudaFree(p0)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaFreeArray(cudaArray_t p0) noexcept {
  try { return gemstone_cuda_record_error(cudaFreeArray(p0)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaFreeAsync(void * p0, cudaStream_t p1) noexcept {
  try { return gemstone_cuda_record_error(cudaFreeAsync(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaFreeHost(void * p0) noexcept {
  try { return gemstone_cuda_record_error(cudaFreeHost(p0)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaFreeMipmappedArray(cudaMipmappedArray_t p0) noexcept {
  try { return gemstone_cuda_record_error(cudaFreeMipmappedArray(p0)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaFuncGetAttributes(struct cudaFuncAttributes * p0, const void * p1) noexcept {
  try { return gemstone_cuda_record_error(cudaFuncGetAttributes(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaFuncSetAttribute(const void * p0, enum cudaFuncAttribute p1, int p2) noexcept {
  try { return gemstone_cuda_record_error(cudaFuncSetAttribute(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaFuncSetCacheConfig(const void * p0, enum cudaFuncCache p1) noexcept {
  try { return gemstone_cuda_record_error(cudaFuncSetCacheConfig(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGetChannelDesc(struct cudaChannelFormatDesc * p0, cudaArray_const_t p1) noexcept {
  try { return gemstone_cuda_record_error(cudaGetChannelDesc(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGetDevice(int * p0) noexcept {
  try { return gemstone_cuda_record_error(cudaGetDevice(p0)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGetDeviceCount(int * p0) noexcept {
  try { return gemstone_cuda_record_error(cudaGetDeviceCount(p0)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGetDeviceFlags(unsigned int * p0) noexcept {
  try { return gemstone_cuda_record_error(cudaGetDeviceFlags(p0)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGetDeviceProperties(struct cudaDeviceProp * p0, int p1) noexcept {
  try { return gemstone_cuda_record_error(cudaGetDeviceProperties(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGetDriverEntryPoint(const char * p0, void ** p1, unsigned long long p2, enum cudaDriverEntryPointQueryResult * p3) noexcept {
  try { return gemstone_cuda_record_error(cudaGetDriverEntryPoint(p0, p1, p2, p3)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGetDriverEntryPointByVersion(const char * p0, void ** p1, unsigned int p2, unsigned long long p3, enum cudaDriverEntryPointQueryResult * p4) noexcept {
  try { return gemstone_cuda_record_error(cudaGetDriverEntryPointByVersion(p0, p1, p2, p3, p4)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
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

cudaError_t gemstone_boundary_cudaGetMipmappedArrayLevel(cudaArray_t * p0, cudaMipmappedArray_const_t p1, unsigned int p2) noexcept {
  try { return gemstone_cuda_record_error(cudaGetMipmappedArrayLevel(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGetSurfaceObjectResourceDesc(struct cudaResourceDesc * p0, cudaSurfaceObject_t p1) noexcept {
  try { return gemstone_cuda_record_error(cudaGetSurfaceObjectResourceDesc(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGetSymbolAddress(void ** p0, const void * p1) noexcept {
  try { return gemstone_cuda_record_error(cudaGetSymbolAddress(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGetSymbolSize(size_t * p0, const void * p1) noexcept {
  try { return gemstone_cuda_record_error(cudaGetSymbolSize(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGetTextureObjectResourceDesc(struct cudaResourceDesc * p0, cudaTextureObject_t p1) noexcept {
  try { return gemstone_cuda_record_error(cudaGetTextureObjectResourceDesc(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGetTextureObjectTextureDesc(struct cudaTextureDesc * p0, cudaTextureObject_t p1) noexcept {
  try { return gemstone_cuda_record_error(cudaGetTextureObjectTextureDesc(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGraphAddDependencies(cudaGraph_t p0, const cudaGraphNode_t * p1, const cudaGraphNode_t * p2, const cudaGraphEdgeData * p3, size_t p4) noexcept {
  try { return gemstone_cuda_record_error(cudaGraphAddDependencies(p0, p1, p2, p3, p4)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGraphAddEmptyNode(cudaGraphNode_t * p0, cudaGraph_t p1, const cudaGraphNode_t * p2, size_t p3) noexcept {
  try { return gemstone_cuda_record_error(cudaGraphAddEmptyNode(p0, p1, p2, p3)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGraphAddHostNode(cudaGraphNode_t * p0, cudaGraph_t p1, const cudaGraphNode_t * p2, size_t p3, const struct cudaHostNodeParams * p4) noexcept {
  try { return gemstone_cuda_record_error(cudaGraphAddHostNode(p0, p1, p2, p3, p4)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGraphAddKernelNode(cudaGraphNode_t * p0, cudaGraph_t p1, const cudaGraphNode_t * p2, size_t p3, const struct cudaKernelNodeParams * p4) noexcept {
  try { return gemstone_cuda_record_error(cudaGraphAddKernelNode(p0, p1, p2, p3, p4)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGraphAddMemAllocNode(cudaGraphNode_t * p0, cudaGraph_t p1, const cudaGraphNode_t * p2, size_t p3, struct cudaMemAllocNodeParams * p4) noexcept {
  try { return gemstone_cuda_record_error(cudaGraphAddMemAllocNode(p0, p1, p2, p3, p4)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGraphAddMemFreeNode(cudaGraphNode_t * p0, cudaGraph_t p1, const cudaGraphNode_t * p2, size_t p3, void * p4) noexcept {
  try { return gemstone_cuda_record_error(cudaGraphAddMemFreeNode(p0, p1, p2, p3, p4)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGraphAddMemcpyNode(cudaGraphNode_t * p0, cudaGraph_t p1, const cudaGraphNode_t * p2, size_t p3, const struct cudaMemcpy3DParms * p4) noexcept {
  try { return gemstone_cuda_record_error(cudaGraphAddMemcpyNode(p0, p1, p2, p3, p4)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGraphAddMemcpyNode1D(cudaGraphNode_t * p0, cudaGraph_t p1, const cudaGraphNode_t * p2, size_t p3, void * p4, const void * p5, size_t p6, enum cudaMemcpyKind p7) noexcept {
  try { return gemstone_cuda_record_error(cudaGraphAddMemcpyNode1D(p0, p1, p2, p3, p4, p5, p6, p7)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGraphAddMemsetNode(cudaGraphNode_t * p0, cudaGraph_t p1, const cudaGraphNode_t * p2, size_t p3, const struct cudaMemsetParams * p4) noexcept {
  try { return gemstone_cuda_record_error(cudaGraphAddMemsetNode(p0, p1, p2, p3, p4)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGraphAddNode(cudaGraphNode_t * p0, cudaGraph_t p1, const cudaGraphNode_t * p2, const cudaGraphEdgeData * p3, size_t p4, struct cudaGraphNodeParams * p5) noexcept {
  try { return gemstone_cuda_record_error(cudaGraphAddNode(p0, p1, p2, p3, p4, p5)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGraphClone(cudaGraph_t * p0, cudaGraph_t p1) noexcept {
  try { return gemstone_cuda_record_error(cudaGraphClone(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGraphConditionalHandleCreate(cudaGraphConditionalHandle * p0, cudaGraph_t p1, unsigned int p2, unsigned int p3) noexcept {
  try { return gemstone_cuda_record_error(cudaGraphConditionalHandleCreate(p0, p1, p2, p3)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGraphConditionalHandleCreate_v2(cudaGraphConditionalHandle * p0, cudaGraph_t p1, cudaExecutionContext_t p2, unsigned int p3, unsigned int p4) noexcept {
  try { return gemstone_cuda_record_error(cudaGraphConditionalHandleCreate_v2(p0, p1, p2, p3, p4)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGraphCreate(cudaGraph_t * p0, unsigned int p1) noexcept {
  try { return gemstone_cuda_record_error(cudaGraphCreate(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGraphDestroy(cudaGraph_t p0) noexcept {
  try { return gemstone_cuda_record_error(cudaGraphDestroy(p0)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGraphExecDestroy(cudaGraphExec_t p0) noexcept {
  try { return gemstone_cuda_record_error(cudaGraphExecDestroy(p0)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGraphExecKernelNodeSetParams(cudaGraphExec_t p0, cudaGraphNode_t p1, const struct cudaKernelNodeParams * p2) noexcept {
  try { return gemstone_cuda_record_error(cudaGraphExecKernelNodeSetParams(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGraphExecUpdate(cudaGraphExec_t p0, cudaGraph_t p1, cudaGraphExecUpdateResultInfo * p2) noexcept {
  try { return gemstone_cuda_record_error(cudaGraphExecUpdate(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGraphGetNodes(cudaGraph_t p0, cudaGraphNode_t * p1, size_t * p2) noexcept {
  try { return gemstone_cuda_record_error(cudaGraphGetNodes(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGraphGetRootNodes(cudaGraph_t p0, cudaGraphNode_t * p1, size_t * p2) noexcept {
  try { return gemstone_cuda_record_error(cudaGraphGetRootNodes(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGraphInstantiate(cudaGraphExec_t * p0, cudaGraph_t p1, unsigned long long p2) noexcept {
  try { return gemstone_cuda_record_error(cudaGraphInstantiate(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGraphInstantiateWithFlags(cudaGraphExec_t * p0, cudaGraph_t p1, unsigned long long p2) noexcept {
  try { return gemstone_cuda_record_error(cudaGraphInstantiateWithFlags(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGraphLaunch(cudaGraphExec_t p0, cudaStream_t p1) noexcept {
  try { return gemstone_cuda_record_error(cudaGraphLaunch(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGraphMemAllocNodeGetParams(cudaGraphNode_t p0, struct cudaMemAllocNodeParams * p1) noexcept {
  try { return gemstone_cuda_record_error(cudaGraphMemAllocNodeGetParams(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGraphMemFreeNodeGetParams(cudaGraphNode_t p0, void * p1) noexcept {
  try { return gemstone_cuda_record_error(cudaGraphMemFreeNodeGetParams(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGraphNodeGetDependencies(cudaGraphNode_t p0, cudaGraphNode_t * p1, cudaGraphEdgeData * p2, size_t * p3) noexcept {
  try { return gemstone_cuda_record_error(cudaGraphNodeGetDependencies(p0, p1, p2, p3)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGraphNodeGetParams(cudaGraphNode_t p0, struct cudaGraphNodeParams * p1) noexcept {
  try { return gemstone_cuda_record_error(cudaGraphNodeGetParams(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGraphNodeGetType(cudaGraphNode_t p0, enum cudaGraphNodeType * p1) noexcept {
  try { return gemstone_cuda_record_error(cudaGraphNodeGetType(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaGraphRetainUserObject(cudaGraph_t p0, cudaUserObject_t p1, unsigned int p2, unsigned int p3) noexcept {
  try { return gemstone_cuda_record_error(cudaGraphRetainUserObject(p0, p1, p2, p3)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaHostAlloc(void ** p0, size_t p1, unsigned int p2) noexcept {
  try { return gemstone_cuda_record_error(cudaHostAlloc(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaHostGetDevicePointer(void ** p0, void * p1, unsigned int p2) noexcept {
  try { return gemstone_cuda_record_error(cudaHostGetDevicePointer(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaHostGetFlags(unsigned int * p0, void * p1) noexcept {
  try { return gemstone_cuda_record_error(cudaHostGetFlags(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaHostRegister(void * p0, size_t p1, unsigned int p2) noexcept {
  try { return gemstone_cuda_record_error(cudaHostRegister(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaHostUnregister(void * p0) noexcept {
  try { return gemstone_cuda_record_error(cudaHostUnregister(p0)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaImportExternalMemory(cudaExternalMemory_t * p0, const struct cudaExternalMemoryHandleDesc * p1) noexcept {
  try { return gemstone_cuda_record_error(cudaImportExternalMemory(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaImportExternalSemaphore(cudaExternalSemaphore_t * p0, const struct cudaExternalSemaphoreHandleDesc * p1) noexcept {
  try { return gemstone_cuda_record_error(cudaImportExternalSemaphore(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaInitDevice(int p0, unsigned int p1, unsigned int p2) noexcept {
  try { return gemstone_cuda_record_error(cudaInitDevice(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaIpcCloseMemHandle(void * p0) noexcept {
  try { return gemstone_cuda_record_error(cudaIpcCloseMemHandle(p0)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaIpcGetMemHandle(cudaIpcMemHandle_t * p0, void * p1) noexcept {
  try { return gemstone_cuda_record_error(cudaIpcGetMemHandle(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaIpcOpenMemHandle(void ** p0, cudaIpcMemHandle_t p1, unsigned int p2) noexcept {
  try { return gemstone_cuda_record_error(cudaIpcOpenMemHandle(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaLaunchCooperativeKernel(const void * p0, dim3 p1, dim3 p2, void ** p3, size_t p4, cudaStream_t p5) noexcept {
  try { return gemstone_cuda_record_error(cudaLaunchCooperativeKernel(p0, p1, p2, p3, p4, p5)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaLaunchHostFunc(cudaStream_t p0, cudaHostFn_t p1, void * p2) noexcept {
  try { return gemstone_cuda_record_error(cudaLaunchHostFunc(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaLaunchKernel(const void * p0, dim3 p1, dim3 p2, void ** p3, size_t p4, cudaStream_t p5) noexcept {
  try { return gemstone_cuda_record_error(cudaLaunchKernel(p0, p1, p2, p3, p4, p5)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaLaunchKernelExC(const cudaLaunchConfig_t * p0, const void * p1, void ** p2) noexcept {
  try { return gemstone_cuda_record_error(cudaLaunchKernelExC(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMalloc(void ** p0, size_t p1) noexcept {
  try { return gemstone_cuda_record_error(cudaMalloc(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMalloc3D(struct cudaPitchedPtr * p0, struct cudaExtent p1) noexcept {
  try { return gemstone_cuda_record_error(cudaMalloc3D(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMalloc3DArray(cudaArray_t * p0, const struct cudaChannelFormatDesc * p1, struct cudaExtent p2, unsigned int p3) noexcept {
  try { return gemstone_cuda_record_error(cudaMalloc3DArray(p0, p1, p2, p3)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMallocArray(cudaArray_t * p0, const struct cudaChannelFormatDesc * p1, size_t p2, size_t p3, unsigned int p4) noexcept {
  try { return gemstone_cuda_record_error(cudaMallocArray(p0, p1, p2, p3, p4)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMallocAsync(void ** p0, size_t p1, cudaStream_t p2) noexcept {
  try { return gemstone_cuda_record_error(cudaMallocAsync(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMallocFromPoolAsync(void ** p0, size_t p1, cudaMemPool_t p2, cudaStream_t p3) noexcept {
  try { return gemstone_cuda_record_error(cudaMallocFromPoolAsync(p0, p1, p2, p3)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMallocHost(void ** p0, size_t p1) noexcept {
  try { return gemstone_cuda_record_error(cudaMallocHost(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMallocManaged(void ** p0, size_t p1, unsigned int p2) noexcept {
  try { return gemstone_cuda_record_error(cudaMallocManaged(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMallocMipmappedArray(cudaMipmappedArray_t * p0, const struct cudaChannelFormatDesc * p1, struct cudaExtent p2, unsigned int p3, unsigned int p4) noexcept {
  try { return gemstone_cuda_record_error(cudaMallocMipmappedArray(p0, p1, p2, p3, p4)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMallocPitch(void ** p0, size_t * p1, size_t p2, size_t p3) noexcept {
  try { return gemstone_cuda_record_error(cudaMallocPitch(p0, p1, p2, p3)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemAdvise(const void * p0, size_t p1, enum cudaMemoryAdvise p2, struct cudaMemLocation p3) noexcept {
  try { return gemstone_cuda_record_error(cudaMemAdvise(p0, p1, p2, p3)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemGetInfo(size_t * p0, size_t * p1) noexcept {
  try { return gemstone_cuda_record_error(cudaMemGetInfo(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemPoolCreate(cudaMemPool_t * p0, const struct cudaMemPoolProps * p1) noexcept {
  try { return gemstone_cuda_record_error(cudaMemPoolCreate(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemPoolDestroy(cudaMemPool_t p0) noexcept {
  try { return gemstone_cuda_record_error(cudaMemPoolDestroy(p0)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemPoolExportPointer(struct cudaMemPoolPtrExportData * p0, void * p1) noexcept {
  try { return gemstone_cuda_record_error(cudaMemPoolExportPointer(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemPoolExportToShareableHandle(void * p0, cudaMemPool_t p1, enum cudaMemAllocationHandleType p2, unsigned int p3) noexcept {
  try { return gemstone_cuda_record_error(cudaMemPoolExportToShareableHandle(p0, p1, p2, p3)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemPoolGetAccess(enum cudaMemAccessFlags * p0, cudaMemPool_t p1, struct cudaMemLocation * p2) noexcept {
  try { return gemstone_cuda_record_error(cudaMemPoolGetAccess(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemPoolGetAttribute(cudaMemPool_t p0, enum cudaMemPoolAttr p1, void * p2) noexcept {
  try { return gemstone_cuda_record_error(cudaMemPoolGetAttribute(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemPoolImportFromShareableHandle(cudaMemPool_t * p0, void * p1, enum cudaMemAllocationHandleType p2, unsigned int p3) noexcept {
  try { return gemstone_cuda_record_error(cudaMemPoolImportFromShareableHandle(p0, p1, p2, p3)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemPoolImportPointer(void ** p0, cudaMemPool_t p1, struct cudaMemPoolPtrExportData * p2) noexcept {
  try { return gemstone_cuda_record_error(cudaMemPoolImportPointer(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemPoolSetAccess(cudaMemPool_t p0, const struct cudaMemAccessDesc * p1, size_t p2) noexcept {
  try { return gemstone_cuda_record_error(cudaMemPoolSetAccess(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemPoolSetAttribute(cudaMemPool_t p0, enum cudaMemPoolAttr p1, void * p2) noexcept {
  try { return gemstone_cuda_record_error(cudaMemPoolSetAttribute(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemPoolTrimTo(cudaMemPool_t p0, size_t p1) noexcept {
  try { return gemstone_cuda_record_error(cudaMemPoolTrimTo(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemPrefetchAsync(const void * p0, size_t p1, struct cudaMemLocation p2, unsigned int p3, cudaStream_t p4) noexcept {
  try { return gemstone_cuda_record_error(cudaMemPrefetchAsync(p0, p1, p2, p3, p4)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemcpy(void * p0, const void * p1, size_t p2, enum cudaMemcpyKind p3) noexcept {
  try { return gemstone_cuda_record_error(cudaMemcpy(p0, p1, p2, p3)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemcpy2D(void * p0, size_t p1, const void * p2, size_t p3, size_t p4, size_t p5, enum cudaMemcpyKind p6) noexcept {
  try { return gemstone_cuda_record_error(cudaMemcpy2D(p0, p1, p2, p3, p4, p5, p6)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemcpy2DArrayToArray(cudaArray_t p0, size_t p1, size_t p2, cudaArray_const_t p3, size_t p4, size_t p5, size_t p6, size_t p7, enum cudaMemcpyKind p8) noexcept {
  try { return gemstone_cuda_record_error(cudaMemcpy2DArrayToArray(p0, p1, p2, p3, p4, p5, p6, p7, p8)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemcpy2DAsync(void * p0, size_t p1, const void * p2, size_t p3, size_t p4, size_t p5, enum cudaMemcpyKind p6, cudaStream_t p7) noexcept {
  try { return gemstone_cuda_record_error(cudaMemcpy2DAsync(p0, p1, p2, p3, p4, p5, p6, p7)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemcpy2DFromArray(void * p0, size_t p1, cudaArray_const_t p2, size_t p3, size_t p4, size_t p5, size_t p6, enum cudaMemcpyKind p7) noexcept {
  try { return gemstone_cuda_record_error(cudaMemcpy2DFromArray(p0, p1, p2, p3, p4, p5, p6, p7)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemcpy2DToArray(cudaArray_t p0, size_t p1, size_t p2, const void * p3, size_t p4, size_t p5, size_t p6, enum cudaMemcpyKind p7) noexcept {
  try { return gemstone_cuda_record_error(cudaMemcpy2DToArray(p0, p1, p2, p3, p4, p5, p6, p7)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemcpy2DToArrayAsync(cudaArray_t p0, size_t p1, size_t p2, const void * p3, size_t p4, size_t p5, size_t p6, enum cudaMemcpyKind p7, cudaStream_t p8) noexcept {
  try { return gemstone_cuda_record_error(cudaMemcpy2DToArrayAsync(p0, p1, p2, p3, p4, p5, p6, p7, p8)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemcpy3D(const struct cudaMemcpy3DParms * p0) noexcept {
  try { return gemstone_cuda_record_error(cudaMemcpy3D(p0)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemcpy3DAsync(const struct cudaMemcpy3DParms * p0, cudaStream_t p1) noexcept {
  try { return gemstone_cuda_record_error(cudaMemcpy3DAsync(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemcpyAsync(void * p0, const void * p1, size_t p2, enum cudaMemcpyKind p3, cudaStream_t p4) noexcept {
  try { return gemstone_cuda_record_error(cudaMemcpyAsync(p0, p1, p2, p3, p4)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemcpyFromSymbol(void * p0, const void * p1, size_t p2, size_t p3, enum cudaMemcpyKind p4) noexcept {
  try { return gemstone_cuda_record_error(cudaMemcpyFromSymbol(p0, p1, p2, p3, p4)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemcpyFromSymbolAsync(void * p0, const void * p1, size_t p2, size_t p3, enum cudaMemcpyKind p4, cudaStream_t p5) noexcept {
  try { return gemstone_cuda_record_error(cudaMemcpyFromSymbolAsync(p0, p1, p2, p3, p4, p5)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemcpyPeer(void * p0, int p1, const void * p2, int p3, size_t p4) noexcept {
  try { return gemstone_cuda_record_error(cudaMemcpyPeer(p0, p1, p2, p3, p4)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemcpyPeerAsync(void * p0, int p1, const void * p2, int p3, size_t p4, cudaStream_t p5) noexcept {
  try { return gemstone_cuda_record_error(cudaMemcpyPeerAsync(p0, p1, p2, p3, p4, p5)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemcpyToArray(cudaArray_t p0, size_t p1, size_t p2, const void * p3, size_t p4, enum cudaMemcpyKind p5) noexcept {
  try { return gemstone_cuda_record_error(cudaMemcpyToArray(p0, p1, p2, p3, p4, p5)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemcpyToSymbol(const void * p0, const void * p1, size_t p2, size_t p3, enum cudaMemcpyKind p4) noexcept {
  try { return gemstone_cuda_record_error(cudaMemcpyToSymbol(p0, p1, p2, p3, p4)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemcpyToSymbolAsync(const void * p0, const void * p1, size_t p2, size_t p3, enum cudaMemcpyKind p4, cudaStream_t p5) noexcept {
  try { return gemstone_cuda_record_error(cudaMemcpyToSymbolAsync(p0, p1, p2, p3, p4, p5)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemset(void * p0, int p1, size_t p2) noexcept {
  try { return gemstone_cuda_record_error(cudaMemset(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemset2D(void * p0, size_t p1, int p2, size_t p3, size_t p4) noexcept {
  try { return gemstone_cuda_record_error(cudaMemset2D(p0, p1, p2, p3, p4)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemset2DAsync(void * p0, size_t p1, int p2, size_t p3, size_t p4, cudaStream_t p5) noexcept {
  try { return gemstone_cuda_record_error(cudaMemset2DAsync(p0, p1, p2, p3, p4, p5)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaMemsetAsync(void * p0, int p1, size_t p2, cudaStream_t p3) noexcept {
  try { return gemstone_cuda_record_error(cudaMemsetAsync(p0, p1, p2, p3)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaOccupancyAvailableDynamicSMemPerBlock(size_t * p0, const void * p1, int p2, int p3) noexcept {
  try { return gemstone_cuda_record_error(cudaOccupancyAvailableDynamicSMemPerBlock(p0, p1, p2, p3)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaOccupancyMaxActiveBlocksPerMultiprocessor(int * p0, const void * p1, int p2, size_t p3) noexcept {
  try { return gemstone_cuda_record_error(cudaOccupancyMaxActiveBlocksPerMultiprocessor(p0, p1, p2, p3)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaOccupancyMaxActiveBlocksPerMultiprocessorWithFlags(int * p0, const void * p1, int p2, size_t p3, unsigned int p4) noexcept {
  try { return gemstone_cuda_record_error(cudaOccupancyMaxActiveBlocksPerMultiprocessorWithFlags(p0, p1, p2, p3, p4)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaOccupancyMaxActiveClusters(int * p0, const void * p1, const cudaLaunchConfig_t * p2) noexcept {
  try { return gemstone_cuda_record_error(cudaOccupancyMaxActiveClusters(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaOccupancyMaxPotentialClusterSize(int * p0, const void * p1, const cudaLaunchConfig_t * p2) noexcept {
  try { return gemstone_cuda_record_error(cudaOccupancyMaxPotentialClusterSize(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaPeekAtLastError() noexcept {
  try { return cudaPeekAtLastError(); } catch (...) { return gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown); }
}

cudaError_t gemstone_boundary_cudaPointerGetAttributes(struct cudaPointerAttributes * p0, const void * p1) noexcept {
  try { return gemstone_cuda_record_error(cudaPointerGetAttributes(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaRuntimeGetVersion(int * p0) noexcept {
  try { return gemstone_cuda_record_error(cudaRuntimeGetVersion(p0)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaSetDevice(int p0) noexcept {
  try { return gemstone_cuda_record_error(cudaSetDevice(p0)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaSetDeviceFlags(unsigned int p0) noexcept {
  try { return gemstone_cuda_record_error(cudaSetDeviceFlags(p0)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaSetValidDevices(int * p0, int p1) noexcept {
  try { return gemstone_cuda_record_error(cudaSetValidDevices(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaSignalExternalSemaphoresAsync(const cudaExternalSemaphore_t * p0, const struct cudaExternalSemaphoreSignalParams * p1, unsigned int p2, cudaStream_t p3) noexcept {
  try { return gemstone_cuda_record_error(cudaSignalExternalSemaphoresAsync(p0, p1, p2, p3)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaStreamAddCallback(cudaStream_t p0, cudaStreamCallback_t p1, void * p2, unsigned int p3) noexcept {
  try { return gemstone_cuda_record_error(cudaStreamAddCallback(p0, p1, p2, p3)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaStreamAttachMemAsync(cudaStream_t p0, void * p1, size_t p2, unsigned int p3) noexcept {
  try { return gemstone_cuda_record_error(cudaStreamAttachMemAsync(p0, p1, p2, p3)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaStreamBeginCapture(cudaStream_t p0, enum cudaStreamCaptureMode p1) noexcept {
  try { return gemstone_cuda_record_error(cudaStreamBeginCapture(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaStreamBeginCaptureToGraph(cudaStream_t p0, cudaGraph_t p1, const cudaGraphNode_t * p2, const cudaGraphEdgeData * p3, size_t p4, enum cudaStreamCaptureMode p5) noexcept {
  try { return gemstone_cuda_record_error(cudaStreamBeginCaptureToGraph(p0, p1, p2, p3, p4, p5)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaStreamCopyAttributes(cudaStream_t p0, cudaStream_t p1) noexcept {
  try { return gemstone_cuda_record_error(cudaStreamCopyAttributes(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaStreamCreate(cudaStream_t * p0) noexcept {
  try { return gemstone_cuda_record_error(cudaStreamCreate(p0)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaStreamCreateWithFlags(cudaStream_t * p0, unsigned int p1) noexcept {
  try { return gemstone_cuda_record_error(cudaStreamCreateWithFlags(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaStreamCreateWithPriority(cudaStream_t * p0, unsigned int p1, int p2) noexcept {
  try { return gemstone_cuda_record_error(cudaStreamCreateWithPriority(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaStreamDestroy(cudaStream_t p0) noexcept {
  try { return gemstone_cuda_record_error(cudaStreamDestroy(p0)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaStreamEndCapture(cudaStream_t p0, cudaGraph_t * p1) noexcept {
  try { return gemstone_cuda_record_error(cudaStreamEndCapture(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaStreamGetAttribute(cudaStream_t p0, cudaLaunchAttributeID p1, cudaLaunchAttributeValue * p2) noexcept {
  try { return gemstone_cuda_record_error(cudaStreamGetAttribute(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaStreamGetCaptureInfo(cudaStream_t p0, enum cudaStreamCaptureStatus * p1, unsigned long long * p2, cudaGraph_t * p3, const cudaGraphNode_t ** p4, const cudaGraphEdgeData ** p5, size_t * p6) noexcept {
  try { return gemstone_cuda_record_error(cudaStreamGetCaptureInfo(p0, p1, p2, p3, p4, p5, p6)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaStreamGetFlags(cudaStream_t p0, unsigned int * p1) noexcept {
  try { return gemstone_cuda_record_error(cudaStreamGetFlags(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaStreamGetPriority(cudaStream_t p0, int * p1) noexcept {
  try { return gemstone_cuda_record_error(cudaStreamGetPriority(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaStreamIsCapturing(cudaStream_t p0, enum cudaStreamCaptureStatus * p1) noexcept {
  try { return gemstone_cuda_record_error(cudaStreamIsCapturing(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaStreamQuery(cudaStream_t p0) noexcept {
  try {
    const auto status = cudaStreamQuery(p0);
    if (status != cudaErrorNotReady) gemstone_cuda_record_error(status);
    return status;
  } catch (...) {
    const auto status = gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown);
    if (status != cudaErrorNotReady) gemstone_cuda_record_error(status);
    return status;
  }
}

cudaError_t gemstone_boundary_cudaStreamSetAttribute(cudaStream_t p0, cudaLaunchAttributeID p1, const cudaLaunchAttributeValue * p2) noexcept {
  try { return gemstone_cuda_record_error(cudaStreamSetAttribute(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaStreamSynchronize(cudaStream_t p0) noexcept {
  try { return gemstone_cuda_record_error(cudaStreamSynchronize(p0)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaStreamUpdateCaptureDependencies(cudaStream_t p0, cudaGraphNode_t * p1, const cudaGraphEdgeData * p2, size_t p3, unsigned int p4) noexcept {
  try { return gemstone_cuda_record_error(cudaStreamUpdateCaptureDependencies(p0, p1, p2, p3, p4)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaStreamWaitEvent(cudaStream_t p0, cudaEvent_t p1, unsigned int p2) noexcept {
  try { return gemstone_cuda_record_error(cudaStreamWaitEvent(p0, p1, p2)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaThreadExchangeStreamCaptureMode(enum cudaStreamCaptureMode * p0) noexcept {
  try { return gemstone_cuda_record_error(cudaThreadExchangeStreamCaptureMode(p0)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaUserObjectCreate(cudaUserObject_t * p0, void * p1, cudaHostFn_t p2, unsigned int p3, unsigned int p4) noexcept {
  try { return gemstone_cuda_record_error(cudaUserObjectCreate(p0, p1, p2, p3, p4)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaUserObjectRelease(cudaUserObject_t p0, unsigned int p1) noexcept {
  try { return gemstone_cuda_record_error(cudaUserObjectRelease(p0, p1)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

cudaError_t gemstone_boundary_cudaWaitExternalSemaphoresAsync(const cudaExternalSemaphore_t * p0, const struct cudaExternalSemaphoreWaitParams * p1, unsigned int p2, cudaStream_t p3) noexcept {
  try { return gemstone_cuda_record_error(cudaWaitExternalSemaphoresAsync(p0, p1, p2, p3)); } catch (...) { return gemstone_cuda_record_error(gemstone::boundary::failure<cudaError_t>(cudaErrorMemoryAllocation, cudaErrorUnknown)); }
}

CUresult gemstone_boundary_cuDeviceGetUuid(CUuuid * p0, CUdevice p1) noexcept {
  gemstone::cuda::cupti::cuDeviceGetUuid_params params{.uuid = p0, .dev = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDeviceGetUuid, &params};
  try {
    const CUresult status = cuDeviceGetUuid_v2(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuCtxCreate(CUcontext * p0, unsigned p1, CUdevice p2) noexcept {
  gemstone::cuda::cupti::cuCtxCreate_params params{.pctx = p0, .flags = p1, .dev = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuCtxCreate, &params};
  try {
    const CUresult status = cuCtxCreate_v2(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuCtxDetach(CUcontext p0) noexcept {
  gemstone::cuda::cupti::cuCtxDetach_params params{.ctx = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuCtxDetach, &params};
  try {
    const CUresult status = cuCtxDestroy_v2(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuCtxPushCurrent(CUcontext p0) noexcept {
  gemstone::cuda::cupti::cuCtxPushCurrent_params params{.ctx = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuCtxPushCurrent, &params};
  try {
    const CUresult status = cuCtxPushCurrent_v2(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuCtxPopCurrent(CUcontext * p0) noexcept {
  gemstone::cuda::cupti::cuCtxPopCurrent_params params{.pctx = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuCtxPopCurrent, &params};
  try {
    const CUresult status = cuCtxPopCurrent_v2(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuDevicePrimaryCtxRelease(CUdevice p0) noexcept {
  gemstone::cuda::cupti::cuDevicePrimaryCtxRelease_params params{.dev = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDevicePrimaryCtxRelease, &params};
  try {
    const CUresult status = cuDevicePrimaryCtxRelease_v2(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuDevicePrimaryCtxReset(CUdevice p0) noexcept {
  gemstone::cuda::cupti::cuDevicePrimaryCtxReset_params params{.dev = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDevicePrimaryCtxReset, &params};
  try {
    const CUresult status = cuDevicePrimaryCtxReset_v2(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuDevicePrimaryCtxSetFlags(CUdevice p0, unsigned int p1) noexcept {
  gemstone::cuda::cupti::cuDevicePrimaryCtxSetFlags_params params{.dev = p0, .flags = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuDevicePrimaryCtxSetFlags, &params};
  try {
    const CUresult status = cuDevicePrimaryCtxSetFlags_v2(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemHostRegister(void * p0, size_t p1, unsigned int p2) noexcept {
  gemstone::cuda::cupti::cuMemHostRegister_params params{.p = p0, .bytesize = p1, .Flags = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemHostRegister, &params};
  try {
    const CUresult status = cuMemHostRegister_v2(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemGetMemPool(CUmemoryPool * p0, CUmemLocation * p1, CUmemAllocationType p2) noexcept {
  gemstone::cuda::cupti::cuMemGetMemPool_params params{.pool = p0, .location = p1, .type = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemGetMemPool, &params};
  try {
    const CUresult status = cuMemGetDefaultMemPool(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemcpyHtoD_v2_ptds(CUdeviceptr p0, const void * p1, size_t p2) noexcept {
  gemstone::cuda::cupti::cuMemcpyHtoD_v2_ptds_params params{.dstDevice = p0, .srcHost = p1, .ByteCount = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemcpyHtoD_v2_ptds, &params};
  try {
    const CUresult status = cuMemcpyHtoD_v2(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemcpyDtoH_v2_ptds(void * p0, CUdeviceptr p1, size_t p2) noexcept {
  gemstone::cuda::cupti::cuMemcpyDtoH_v2_ptds_params params{.dstHost = p0, .srcDevice = p1, .ByteCount = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemcpyDtoH_v2_ptds, &params};
  try {
    const CUresult status = cuMemcpyDtoH_v2(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemcpyDtoD_v2_ptds(CUdeviceptr p0, CUdeviceptr p1, size_t p2) noexcept {
  gemstone::cuda::cupti::cuMemcpyDtoD_v2_ptds_params params{.dstDevice = p0, .srcDevice = p1, .ByteCount = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemcpyDtoD_v2_ptds, &params};
  try {
    const CUresult status = cuMemcpyDtoD_v2(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemsetD8_v2_ptds(CUdeviceptr p0, unsigned char p1, size_t p2) noexcept {
  gemstone::cuda::cupti::cuMemsetD8_v2_ptds_params params{.dstDevice = p0, .uc = p1, .N = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemsetD8_v2_ptds, &params};
  try {
    const CUresult status = cuMemsetD8_v2(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemsetD16_v2_ptds(CUdeviceptr p0, unsigned short p1, size_t p2) noexcept {
  gemstone::cuda::cupti::cuMemsetD16_v2_ptds_params params{.dstDevice = p0, .us = p1, .N = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemsetD16_v2_ptds, &params};
  try {
    const CUresult status = cuMemsetD16_v2(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemsetD32_v2_ptds(CUdeviceptr p0, unsigned int p1, size_t p2) noexcept {
  gemstone::cuda::cupti::cuMemsetD32_v2_ptds_params params{.dstDevice = p0, .ui = p1, .N = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemsetD32_v2_ptds, &params};
  try {
    const CUresult status = cuMemsetD32_v2(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemcpy_ptds(CUdeviceptr p0, CUdeviceptr p1, size_t p2) noexcept {
  gemstone::cuda::cupti::cuMemcpy_ptds_params params{.dst = p0, .src = p1, .ByteCount = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemcpy_ptds, &params};
  try {
    const CUresult status = cuMemcpy(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemcpyAsync_ptsz(CUdeviceptr p0, CUdeviceptr p1, size_t p2, CUstream p3) noexcept {
  gemstone::cuda::cupti::cuMemcpyAsync_ptsz_params params{.dst = p0, .src = p1, .ByteCount = p2, .hStream = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemcpyAsync_ptsz, &params};
  try {
    const CUresult status = cuMemcpyAsync(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuStreamBeginCapture_v2_ptsz(CUstream p0, CUstreamCaptureMode p1) noexcept {
  gemstone::cuda::cupti::cuStreamBeginCapture_v2_ptsz_params params{.hStream = p0, .mode = p1};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuStreamBeginCapture_v2_ptsz, &params};
  try {
    const CUresult status = cuStreamBeginCapture_v2(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuStreamGetCaptureInfo_v2_ptsz(CUstream p0, CUstreamCaptureStatus * p1, cuuint64_t * p2, CUgraph * p3, const CUgraphNode ** p4, size_t * p5) noexcept {
  gemstone::cuda::cupti::cuStreamGetCaptureInfo_v2_ptsz_params params{.hStream = p0, .captureStatus_out = p1, .id_out = p2, .graph_out = p3, .dependencies_out = p4, .numDependencies_out = p5};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuStreamGetCaptureInfo_v2_ptsz, &params};
  try {
    const CUresult status = cuStreamGetCaptureInfo_v2(p0, p1, p2, p3, p4, p5);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuStreamGetCaptureInfo_v3_ptsz(CUstream p0, CUstreamCaptureStatus * p1, cuuint64_t * p2, CUgraph * p3, const CUgraphNode ** p4, const CUgraphEdgeData ** p5, size_t * p6) noexcept {
  gemstone::cuda::cupti::cuStreamGetCaptureInfo_v3_ptsz_params params{.hStream = p0, .captureStatus_out = p1, .id_out = p2, .graph_out = p3, .dependencies_out = p4, .edgeData_out = p5, .numDependencies_out = p6};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuStreamGetCaptureInfo_v3_ptsz, &params};
  try {
    const CUresult status = cuStreamGetCaptureInfo_v3(p0, p1, p2, p3, p4, p5, p6);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemcpyHtoDAsync_v2_ptsz(CUdeviceptr p0, const void * p1, size_t p2, CUstream p3) noexcept {
  gemstone::cuda::cupti::cuMemcpyHtoDAsync_v2_ptsz_params params{.dstDevice = p0, .srcHost = p1, .ByteCount = p2, .hStream = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemcpyHtoDAsync_v2_ptsz, &params};
  try {
    const CUresult status = cuMemcpyHtoDAsync_v2(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemcpyDtoHAsync_v2_ptsz(void * p0, CUdeviceptr p1, size_t p2, CUstream p3) noexcept {
  gemstone::cuda::cupti::cuMemcpyDtoHAsync_v2_ptsz_params params{.dstHost = p0, .srcDevice = p1, .ByteCount = p2, .hStream = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemcpyDtoHAsync_v2_ptsz, &params};
  try {
    const CUresult status = cuMemcpyDtoHAsync_v2(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemcpyDtoDAsync_v2_ptsz(CUdeviceptr p0, CUdeviceptr p1, size_t p2, CUstream p3) noexcept {
  gemstone::cuda::cupti::cuMemcpyDtoDAsync_v2_ptsz_params params{.dstDevice = p0, .srcDevice = p1, .ByteCount = p2, .hStream = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemcpyDtoDAsync_v2_ptsz, &params};
  try {
    const CUresult status = cuMemcpyDtoDAsync_v2(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemsetD8Async_ptsz(CUdeviceptr p0, unsigned char p1, size_t p2, CUstream p3) noexcept {
  gemstone::cuda::cupti::cuMemsetD8Async_ptsz_params params{.dstDevice = p0, .uc = p1, .N = p2, .hStream = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemsetD8Async_ptsz, &params};
  try {
    const CUresult status = cuMemsetD8Async(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemsetD16Async_ptsz(CUdeviceptr p0, unsigned short p1, size_t p2, CUstream p3) noexcept {
  gemstone::cuda::cupti::cuMemsetD16Async_ptsz_params params{.dstDevice = p0, .us = p1, .N = p2, .hStream = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemsetD16Async_ptsz, &params};
  try {
    const CUresult status = cuMemsetD16Async(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemsetD32Async_ptsz(CUdeviceptr p0, unsigned int p1, size_t p2, CUstream p3) noexcept {
  gemstone::cuda::cupti::cuMemsetD32Async_ptsz_params params{.dstDevice = p0, .ui = p1, .N = p2, .hStream = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemsetD32Async_ptsz, &params};
  try {
    const CUresult status = cuMemsetD32Async(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemcpy2DUnaligned_v2(const CUDA_MEMCPY2D * p0) noexcept {
  gemstone::cuda::cupti::cuMemcpy2DUnaligned_v2_params params{.pCopy = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemcpy2DUnaligned_v2, &params};
  try {
    const CUresult status = cuMemcpy2D_v2(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuMemcpy2DUnaligned(const CUDA_MEMCPY2D_v1 * p0) noexcept {
  gemstone::cuda::cupti::cuMemcpy2DUnaligned_params params{.pCopy = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuMemcpy2DUnaligned, &params};
  try {
    const CUresult status = cuMemcpy2D(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuLinkCreate(unsigned int p0, CUjit_option * p1, void ** p2, CUlinkState * p3) noexcept {
  gemstone::cuda::cupti::cuLinkCreate_params params{.numOptions = p0, .options = p1, .optionValues = p2, .stateOut = p3};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuLinkCreate, &params};
  try {
    const CUresult status = cuLinkCreate_v2(p0, p1, p2, p3);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuLinkAddData(CUlinkState p0, CUjitInputType p1, void * p2, size_t p3, const char * p4, unsigned int p5, CUjit_option * p6, void ** p7) noexcept {
  gemstone::cuda::cupti::cuLinkAddData_params params{.state = p0, .type = p1, .data = p2, .size = p3, .name = p4, .numOptions = p5, .options = p6, .optionValues = p7};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuLinkAddData, &params};
  try {
    const CUresult status = cuLinkAddData_v2(p0, p1, p2, p3, p4, p5, p6, p7);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuLinkAddFile(CUlinkState p0, CUjitInputType p1, const char * p2, unsigned int p3, CUjit_option * p4, void ** p5) noexcept {
  gemstone::cuda::cupti::cuLinkAddFile_params params{.state = p0, .type = p1, .path = p2, .numOptions = p3, .options = p4, .optionValues = p5};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuLinkAddFile, &params};
  try {
    const CUresult status = cuLinkAddFile_v2(p0, p1, p2, p3, p4, p5);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuStreamDestroy(CUstream p0) noexcept {
  gemstone::cuda::cupti::cuStreamDestroy_params params{.hStream = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuStreamDestroy, &params};
  try {
    const CUresult status = cuStreamDestroy_v2(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuEventElapsedTime(float * p0, CUevent p1, CUevent p2) noexcept {
  gemstone::cuda::cupti::cuEventElapsedTime_params params{.pMilliseconds = p0, .hStart = p1, .hEnd = p2};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuEventElapsedTime, &params};
  try {
    const CUresult status = cuEventElapsedTime_v2(p0, p1, p2);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuEventDestroy(CUevent p0) noexcept {
  gemstone::cuda::cupti::cuEventDestroy_params params{.hEvent = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuEventDestroy, &params};
  try {
    const CUresult status = cuEventDestroy_v2(p0);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

CUresult gemstone_boundary_cuStreamBeginCapture(CUstream p0, CUstreamCaptureMode p1) noexcept {
  gemstone::cuda::cupti::cuStreamBeginCapture_params params{.hStream = p0};
  gemstone::cuda::cupti::ToolsDriverCall call{gemstone::cuda::cupti::DriverCallback::Callback_cuStreamBeginCapture, &params};
  try {
    const CUresult status = cuStreamBeginCapture_v2(p0, p1);
    call.returned(status);
    return status;
  } catch (...) {
    const CUresult error = gemstone::boundary::failure<CUresult>(CUDA_ERROR_OUT_OF_MEMORY, CUDA_ERROR_UNKNOWN);
    call.returned(error);
    return error;
  }
}

GEMSTONE_BOUNDARY_ALIAS(gemstone_boundary_cuMemcpyHtoD_v2, gemstone_boundary_cuMemcpyHtoD_ptds, cuMemcpyHtoD_ptds, cuMemcpyHtoD_v2);
GEMSTONE_BOUNDARY_ALIAS(gemstone_boundary_cuMemcpyDtoH_v2, gemstone_boundary_cuMemcpyDtoH_ptds, cuMemcpyDtoH_ptds, cuMemcpyDtoH_v2);
GEMSTONE_BOUNDARY_ALIAS(gemstone_boundary_cuMemcpyDtoD_v2, gemstone_boundary_cuMemcpyDtoD_ptds, cuMemcpyDtoD_ptds, cuMemcpyDtoD_v2);
GEMSTONE_BOUNDARY_ALIAS(gemstone_boundary_cuMemsetD8_v2, gemstone_boundary_cuMemsetD8_ptds, cuMemsetD8_ptds, cuMemsetD8_v2);
GEMSTONE_BOUNDARY_ALIAS(gemstone_boundary_cuMemsetD16_v2, gemstone_boundary_cuMemsetD16_ptds, cuMemsetD16_ptds, cuMemsetD16_v2);
GEMSTONE_BOUNDARY_ALIAS(gemstone_boundary_cuMemsetD32_v2, gemstone_boundary_cuMemsetD32_ptds, cuMemsetD32_ptds, cuMemsetD32_v2);
GEMSTONE_BOUNDARY_ALIAS(gemstone_boundary_cuMemcpyHtoDAsync_v2, gemstone_boundary_cuMemcpyHtoDAsync_ptsz, cuMemcpyHtoDAsync_ptsz, cuMemcpyHtoDAsync_v2);
GEMSTONE_BOUNDARY_ALIAS(gemstone_boundary_cuMemcpyDtoHAsync_v2, gemstone_boundary_cuMemcpyDtoHAsync_ptsz, cuMemcpyDtoHAsync_ptsz, cuMemcpyDtoHAsync_v2);
GEMSTONE_BOUNDARY_ALIAS(gemstone_boundary_cuMemcpyDtoDAsync_v2, gemstone_boundary_cuMemcpyDtoDAsync_ptsz, cuMemcpyDtoDAsync_ptsz, cuMemcpyDtoDAsync_v2);
}
