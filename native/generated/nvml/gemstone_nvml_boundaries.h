/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#pragma once

#include <gemstone/export.h>

#include "gemstone_nvml_impl_names.h"

extern "C" {
nvmlReturn_t gemstone_boundary_nvmlDeviceGetBoardPartNumber(nvmlDevice_t, char *, unsigned int) noexcept __asm__("nvmlDeviceGetBoardPartNumber") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetBrand(nvmlDevice_t, nvmlBrandType_t *) noexcept __asm__("nvmlDeviceGetBrand") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetClockInfo(nvmlDevice_t, nvmlClockType_t, unsigned int *) noexcept __asm__("nvmlDeviceGetClockInfo") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetComputeMode(nvmlDevice_t, nvmlComputeMode_t *) noexcept __asm__("nvmlDeviceGetComputeMode") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetComputeRunningProcesses(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v1_t *) noexcept __asm__("nvmlDeviceGetComputeRunningProcesses") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetComputeRunningProcesses_v2(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v2_t *) noexcept __asm__("nvmlDeviceGetComputeRunningProcesses_v2") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetComputeRunningProcesses_v3(nvmlDevice_t, unsigned int *, nvmlProcessInfo_t *) noexcept __asm__("nvmlDeviceGetComputeRunningProcesses_v3") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetCount(unsigned int *) noexcept __asm__("nvmlDeviceGetCount") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetCount_v2(unsigned int *) noexcept __asm__("nvmlDeviceGetCount_v2") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetCudaComputeCapability(nvmlDevice_t, int *, int *) noexcept __asm__("nvmlDeviceGetCudaComputeCapability") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetDisplayMode(nvmlDevice_t, nvmlEnableState_t *) noexcept __asm__("nvmlDeviceGetDisplayMode") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetEnforcedPowerLimit(nvmlDevice_t, unsigned int *) noexcept __asm__("nvmlDeviceGetEnforcedPowerLimit") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetGraphicsRunningProcesses(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v1_t *) noexcept __asm__("nvmlDeviceGetGraphicsRunningProcesses") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetGraphicsRunningProcesses_v2(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v2_t *) noexcept __asm__("nvmlDeviceGetGraphicsRunningProcesses_v2") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetGraphicsRunningProcesses_v3(nvmlDevice_t, unsigned int *, nvmlProcessInfo_t *) noexcept __asm__("nvmlDeviceGetGraphicsRunningProcesses_v3") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetHandleByIndex(unsigned int, nvmlDevice_t *) noexcept __asm__("nvmlDeviceGetHandleByIndex") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetHandleByIndex_v2(unsigned int, nvmlDevice_t *) noexcept __asm__("nvmlDeviceGetHandleByIndex_v2") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetHandleByPciBusId(const char *, nvmlDevice_t *) noexcept __asm__("nvmlDeviceGetHandleByPciBusId") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetHandleByPciBusId_v2(const char *, nvmlDevice_t *) noexcept __asm__("nvmlDeviceGetHandleByPciBusId_v2") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetHandleByUUID(const char *, nvmlDevice_t *) noexcept __asm__("nvmlDeviceGetHandleByUUID") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetIndex(nvmlDevice_t, unsigned int *) noexcept __asm__("nvmlDeviceGetIndex") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetInforomImageVersion(nvmlDevice_t, char *, unsigned int) noexcept __asm__("nvmlDeviceGetInforomImageVersion") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetInforomVersion(nvmlDevice_t, nvmlInforomObject_t, char *, unsigned int) noexcept __asm__("nvmlDeviceGetInforomVersion") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetMPSComputeRunningProcesses(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v1_t *) noexcept __asm__("nvmlDeviceGetMPSComputeRunningProcesses") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetMPSComputeRunningProcesses_v2(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v2_t *) noexcept __asm__("nvmlDeviceGetMPSComputeRunningProcesses_v2") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetMPSComputeRunningProcesses_v3(nvmlDevice_t, unsigned int *, nvmlProcessInfo_t *) noexcept __asm__("nvmlDeviceGetMPSComputeRunningProcesses_v3") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetMaxClockInfo(nvmlDevice_t, nvmlClockType_t, unsigned int *) noexcept __asm__("nvmlDeviceGetMaxClockInfo") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetMaxMigDeviceCount(nvmlDevice_t, unsigned int *) noexcept __asm__("nvmlDeviceGetMaxMigDeviceCount") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetMemoryInfo(nvmlDevice_t, nvmlMemory_t *) noexcept __asm__("nvmlDeviceGetMemoryInfo") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetMemoryInfo_v2(nvmlDevice_t, nvmlMemory_v2_t *) noexcept __asm__("nvmlDeviceGetMemoryInfo_v2") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetName(nvmlDevice_t, char *, unsigned int) noexcept __asm__("nvmlDeviceGetName") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetNumGpuCores(nvmlDevice_t, unsigned int *) noexcept __asm__("nvmlDeviceGetNumGpuCores") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetPciInfo(nvmlDevice_t, nvmlPciInfo_t *) noexcept __asm__("nvmlDeviceGetPciInfo") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetPciInfoExt(nvmlDevice_t, nvmlPciInfoExt_t *) noexcept __asm__("nvmlDeviceGetPciInfoExt") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetPciInfo_v2(nvmlDevice_t, nvmlPciInfo_t *) noexcept __asm__("nvmlDeviceGetPciInfo_v2") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetPciInfo_v3(nvmlDevice_t, nvmlPciInfo_t *) noexcept __asm__("nvmlDeviceGetPciInfo_v3") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetPerformanceState(nvmlDevice_t, nvmlPstates_t *) noexcept __asm__("nvmlDeviceGetPerformanceState") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetPersistenceMode(nvmlDevice_t, nvmlEnableState_t *) noexcept __asm__("nvmlDeviceGetPersistenceMode") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetPowerManagementDefaultLimit(nvmlDevice_t, unsigned int *) noexcept __asm__("nvmlDeviceGetPowerManagementDefaultLimit") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetPowerManagementLimit(nvmlDevice_t, unsigned int *) noexcept __asm__("nvmlDeviceGetPowerManagementLimit") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetPowerManagementMode(nvmlDevice_t, nvmlEnableState_t *) noexcept __asm__("nvmlDeviceGetPowerManagementMode") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetPowerState(nvmlDevice_t, nvmlPstates_t *) noexcept __asm__("nvmlDeviceGetPowerState") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetSerial(nvmlDevice_t, char *, unsigned int) noexcept __asm__("nvmlDeviceGetSerial") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetSupportedEventTypes(nvmlDevice_t, unsigned long long *) noexcept __asm__("nvmlDeviceGetSupportedEventTypes") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetUUID(nvmlDevice_t, char *, unsigned int) noexcept __asm__("nvmlDeviceGetUUID") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetUtilizationRates(nvmlDevice_t, nvmlUtilization_t *) noexcept __asm__("nvmlDeviceGetUtilizationRates") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetVbiosVersion(nvmlDevice_t, char *, unsigned int) noexcept __asm__("nvmlDeviceGetVbiosVersion") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceRegisterEvents(nvmlDevice_t, unsigned long long, nvmlEventSet_t) noexcept __asm__("nvmlDeviceRegisterEvents") GEMSTONE_PUBLIC_API;
const char *gemstone_boundary_nvmlErrorString(nvmlReturn_t) noexcept __asm__("nvmlErrorString") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlEventSetCreate(nvmlEventSet_t *) noexcept __asm__("nvmlEventSetCreate") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlEventSetFree(nvmlEventSet_t) noexcept __asm__("nvmlEventSetFree") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlEventSetWait(nvmlEventSet_t, nvmlEventData_t *, unsigned int) noexcept __asm__("nvmlEventSetWait") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlEventSetWait_v2(nvmlEventSet_t, nvmlEventData_t *, unsigned int) noexcept __asm__("nvmlEventSetWait_v2") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlInit() noexcept __asm__("nvmlInit") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlInitWithFlags(unsigned int) noexcept __asm__("nvmlInitWithFlags") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlInit_v2() noexcept __asm__("nvmlInit_v2") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlInternalGetExportTable(const void **, const void *) noexcept __asm__("nvmlInternalGetExportTable") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlShutdown() noexcept __asm__("nvmlShutdown") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlSystemGetCudaDriverVersion(int *) noexcept __asm__("nvmlSystemGetCudaDriverVersion") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlSystemGetCudaDriverVersion_v2(int *) noexcept __asm__("nvmlSystemGetCudaDriverVersion_v2") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlSystemGetDriverVersion(char *, unsigned int) noexcept __asm__("nvmlSystemGetDriverVersion") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlSystemGetNVMLVersion(char *, unsigned int) noexcept __asm__("nvmlSystemGetNVMLVersion") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlSystemGetProcessName(unsigned int, char *, unsigned int) noexcept __asm__("nvmlSystemGetProcessName") GEMSTONE_PUBLIC_API;
}
