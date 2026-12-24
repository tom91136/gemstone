/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#include <gemstone/boundary.hpp>

#include "gemstone_nvml_boundaries.h"

extern "C" {
nvmlReturn_t gemstone_boundary_nvmlDeviceGetBoardPartNumber(nvmlDevice_t p0, char * p1, unsigned int p2) noexcept {
  try { return nvmlDeviceGetBoardPartNumber(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetBrand(nvmlDevice_t p0, nvmlBrandType_t * p1) noexcept {
  try { return nvmlDeviceGetBrand(p0, p1); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetClockInfo(nvmlDevice_t p0, nvmlClockType_t p1, unsigned int * p2) noexcept {
  try { return nvmlDeviceGetClockInfo(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetComputeMode(nvmlDevice_t p0, nvmlComputeMode_t * p1) noexcept {
  try { return nvmlDeviceGetComputeMode(p0, p1); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetComputeRunningProcesses(nvmlDevice_t p0, unsigned int * p1, nvmlProcessInfo_v1_t * p2) noexcept {
  try { return nvmlDeviceGetComputeRunningProcesses(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetComputeRunningProcesses_v2(nvmlDevice_t p0, unsigned int * p1, nvmlProcessInfo_v2_t * p2) noexcept {
  try { return nvmlDeviceGetComputeRunningProcesses_v2(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetComputeRunningProcesses_v3(nvmlDevice_t p0, unsigned int * p1, nvmlProcessInfo_t * p2) noexcept {
  try { return nvmlDeviceGetComputeRunningProcesses_v3(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetCount(unsigned int * p0) noexcept {
  try { return nvmlDeviceGetCount(p0); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetCount_v2(unsigned int * p0) noexcept {
  try { return nvmlDeviceGetCount_v2(p0); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetCudaComputeCapability(nvmlDevice_t p0, int * p1, int * p2) noexcept {
  try { return nvmlDeviceGetCudaComputeCapability(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetDisplayMode(nvmlDevice_t p0, nvmlEnableState_t * p1) noexcept {
  try { return nvmlDeviceGetDisplayMode(p0, p1); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetEnforcedPowerLimit(nvmlDevice_t p0, unsigned int * p1) noexcept {
  try { return nvmlDeviceGetEnforcedPowerLimit(p0, p1); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetGraphicsRunningProcesses(nvmlDevice_t p0, unsigned int * p1, nvmlProcessInfo_v1_t * p2) noexcept {
  try { return nvmlDeviceGetGraphicsRunningProcesses(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetGraphicsRunningProcesses_v2(nvmlDevice_t p0, unsigned int * p1, nvmlProcessInfo_v2_t * p2) noexcept {
  try { return nvmlDeviceGetGraphicsRunningProcesses_v2(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetGraphicsRunningProcesses_v3(nvmlDevice_t p0, unsigned int * p1, nvmlProcessInfo_t * p2) noexcept {
  try { return nvmlDeviceGetGraphicsRunningProcesses_v3(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetHandleByIndex(unsigned int p0, nvmlDevice_t * p1) noexcept {
  try { return nvmlDeviceGetHandleByIndex(p0, p1); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetHandleByIndex_v2(unsigned int p0, nvmlDevice_t * p1) noexcept {
  try { return nvmlDeviceGetHandleByIndex_v2(p0, p1); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetHandleByPciBusId(const char * p0, nvmlDevice_t * p1) noexcept {
  try { return nvmlDeviceGetHandleByPciBusId(p0, p1); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetHandleByPciBusId_v2(const char * p0, nvmlDevice_t * p1) noexcept {
  try { return nvmlDeviceGetHandleByPciBusId_v2(p0, p1); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetHandleByUUID(const char * p0, nvmlDevice_t * p1) noexcept {
  try { return nvmlDeviceGetHandleByUUID(p0, p1); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetIndex(nvmlDevice_t p0, unsigned int * p1) noexcept {
  try { return nvmlDeviceGetIndex(p0, p1); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetInforomImageVersion(nvmlDevice_t p0, char * p1, unsigned int p2) noexcept {
  try { return nvmlDeviceGetInforomImageVersion(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetInforomVersion(nvmlDevice_t p0, nvmlInforomObject_t p1, char * p2, unsigned int p3) noexcept {
  try { return nvmlDeviceGetInforomVersion(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetMPSComputeRunningProcesses(nvmlDevice_t p0, unsigned int * p1, nvmlProcessInfo_v1_t * p2) noexcept {
  try { return nvmlDeviceGetMPSComputeRunningProcesses(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetMPSComputeRunningProcesses_v2(nvmlDevice_t p0, unsigned int * p1, nvmlProcessInfo_v2_t * p2) noexcept {
  try { return nvmlDeviceGetMPSComputeRunningProcesses_v2(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetMPSComputeRunningProcesses_v3(nvmlDevice_t p0, unsigned int * p1, nvmlProcessInfo_t * p2) noexcept {
  try { return nvmlDeviceGetMPSComputeRunningProcesses_v3(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetMaxClockInfo(nvmlDevice_t p0, nvmlClockType_t p1, unsigned int * p2) noexcept {
  try { return nvmlDeviceGetMaxClockInfo(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetMaxMigDeviceCount(nvmlDevice_t p0, unsigned int * p1) noexcept {
  try { return nvmlDeviceGetMaxMigDeviceCount(p0, p1); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetMemoryInfo(nvmlDevice_t p0, nvmlMemory_t * p1) noexcept {
  try { return nvmlDeviceGetMemoryInfo(p0, p1); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetMemoryInfo_v2(nvmlDevice_t p0, nvmlMemory_v2_t * p1) noexcept {
  try { return nvmlDeviceGetMemoryInfo_v2(p0, p1); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetName(nvmlDevice_t p0, char * p1, unsigned int p2) noexcept {
  try { return nvmlDeviceGetName(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetNumGpuCores(nvmlDevice_t p0, unsigned int * p1) noexcept {
  try { return nvmlDeviceGetNumGpuCores(p0, p1); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetPciInfo(nvmlDevice_t p0, nvmlPciInfo_t * p1) noexcept {
  try { return nvmlDeviceGetPciInfo(p0, p1); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetPciInfoExt(nvmlDevice_t p0, nvmlPciInfoExt_t * p1) noexcept {
  try { return nvmlDeviceGetPciInfoExt(p0, p1); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetPciInfo_v2(nvmlDevice_t p0, nvmlPciInfo_t * p1) noexcept {
  try { return nvmlDeviceGetPciInfo_v2(p0, p1); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetPciInfo_v3(nvmlDevice_t p0, nvmlPciInfo_t * p1) noexcept {
  try { return nvmlDeviceGetPciInfo_v3(p0, p1); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetPerformanceState(nvmlDevice_t p0, nvmlPstates_t * p1) noexcept {
  try { return nvmlDeviceGetPerformanceState(p0, p1); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetPersistenceMode(nvmlDevice_t p0, nvmlEnableState_t * p1) noexcept {
  try { return nvmlDeviceGetPersistenceMode(p0, p1); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetPowerManagementDefaultLimit(nvmlDevice_t p0, unsigned int * p1) noexcept {
  try { return nvmlDeviceGetPowerManagementDefaultLimit(p0, p1); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetPowerManagementLimit(nvmlDevice_t p0, unsigned int * p1) noexcept {
  try { return nvmlDeviceGetPowerManagementLimit(p0, p1); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetPowerManagementMode(nvmlDevice_t p0, nvmlEnableState_t * p1) noexcept {
  try { return nvmlDeviceGetPowerManagementMode(p0, p1); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetPowerState(nvmlDevice_t p0, nvmlPstates_t * p1) noexcept {
  try { return nvmlDeviceGetPowerState(p0, p1); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetSerial(nvmlDevice_t p0, char * p1, unsigned int p2) noexcept {
  try { return nvmlDeviceGetSerial(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetSupportedEventTypes(nvmlDevice_t p0, unsigned long long * p1) noexcept {
  try { return nvmlDeviceGetSupportedEventTypes(p0, p1); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetUUID(nvmlDevice_t p0, char * p1, unsigned int p2) noexcept {
  try { return nvmlDeviceGetUUID(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetUtilizationRates(nvmlDevice_t p0, nvmlUtilization_t * p1) noexcept {
  try { return nvmlDeviceGetUtilizationRates(p0, p1); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceGetVbiosVersion(nvmlDevice_t p0, char * p1, unsigned int p2) noexcept {
  try { return nvmlDeviceGetVbiosVersion(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceIsMigDeviceHandle(nvmlDevice_t p0, unsigned int * p1) noexcept {
  try { return nvmlDeviceIsMigDeviceHandle(p0, p1); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlDeviceRegisterEvents(nvmlDevice_t p0, unsigned long long p1, nvmlEventSet_t p2) noexcept {
  try { return nvmlDeviceRegisterEvents(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

const char *gemstone_boundary_nvmlErrorString(nvmlReturn_t p0) noexcept {
  try { return nvmlErrorString(p0); } catch (...) { return gemstone::boundary::UnknownFailureText; }
}

nvmlReturn_t gemstone_boundary_nvmlEventSetCreate(nvmlEventSet_t * p0) noexcept {
  try { return nvmlEventSetCreate(p0); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlEventSetFree(nvmlEventSet_t p0) noexcept {
  try { return nvmlEventSetFree(p0); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlEventSetWait(nvmlEventSet_t p0, nvmlEventData_t * p1, unsigned int p2) noexcept {
  try { return nvmlEventSetWait(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlEventSetWait_v2(nvmlEventSet_t p0, nvmlEventData_t * p1, unsigned int p2) noexcept {
  try { return nvmlEventSetWait_v2(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlInit() noexcept {
  try { return nvmlInit(); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlInitWithFlags(unsigned int p0) noexcept {
  try { return nvmlInitWithFlags(p0); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlInit_v2() noexcept {
  try { return nvmlInit_v2(); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlInternalGetExportTable(const void ** p0, const void * p1) noexcept {
  try { return nvmlInternalGetExportTable(p0, p1); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlShutdown() noexcept {
  try { return nvmlShutdown(); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlSystemGetCudaDriverVersion(int * p0) noexcept {
  try { return nvmlSystemGetCudaDriverVersion(p0); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlSystemGetCudaDriverVersion_v2(int * p0) noexcept {
  try { return nvmlSystemGetCudaDriverVersion_v2(p0); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlSystemGetDriverVersion(char * p0, unsigned int p1) noexcept {
  try { return nvmlSystemGetDriverVersion(p0, p1); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlSystemGetNVMLVersion(char * p0, unsigned int p1) noexcept {
  try { return nvmlSystemGetNVMLVersion(p0, p1); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}

nvmlReturn_t gemstone_boundary_nvmlSystemGetProcessName(unsigned int p0, char * p1, unsigned int p2) noexcept {
  try { return nvmlSystemGetProcessName(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<nvmlReturn_t>(NVML_ERROR_MEMORY, NVML_ERROR_UNKNOWN); }
}




}
