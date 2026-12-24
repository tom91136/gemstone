/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#pragma once

#include <gemstone/export.h>

#include "gemstone_nvml_impl_names.h"

extern "C" {
nvmlReturn_t gemstone_boundary_nvmlDeviceGetBoardPartNumber(nvmlDevice_t, char *, unsigned int) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetBoardPartNumber") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetBrand(nvmlDevice_t, nvmlBrandType_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetBrand") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetClockInfo(nvmlDevice_t, nvmlClockType_t, unsigned int *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetClockInfo") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetComputeMode(nvmlDevice_t, nvmlComputeMode_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetComputeMode") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetComputeRunningProcesses(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v1_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetComputeRunningProcesses") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetComputeRunningProcesses_v2(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v2_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetComputeRunningProcesses_v2") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetComputeRunningProcesses_v3(nvmlDevice_t, unsigned int *, nvmlProcessInfo_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetComputeRunningProcesses_v3") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetCount(unsigned int *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetCount") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetCount_v2(unsigned int *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetCount_v2") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetCudaComputeCapability(nvmlDevice_t, int *, int *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetCudaComputeCapability") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetDisplayMode(nvmlDevice_t, nvmlEnableState_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetDisplayMode") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetEnforcedPowerLimit(nvmlDevice_t, unsigned int *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetEnforcedPowerLimit") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetGraphicsRunningProcesses(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v1_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetGraphicsRunningProcesses") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetGraphicsRunningProcesses_v2(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v2_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetGraphicsRunningProcesses_v2") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetGraphicsRunningProcesses_v3(nvmlDevice_t, unsigned int *, nvmlProcessInfo_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetGraphicsRunningProcesses_v3") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetHandleByIndex(unsigned int, nvmlDevice_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetHandleByIndex") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetHandleByIndex_v2(unsigned int, nvmlDevice_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetHandleByIndex_v2") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetHandleByPciBusId(const char *, nvmlDevice_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetHandleByPciBusId") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetHandleByPciBusId_v2(const char *, nvmlDevice_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetHandleByPciBusId_v2") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetHandleByUUID(const char *, nvmlDevice_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetHandleByUUID") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetIndex(nvmlDevice_t, unsigned int *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetIndex") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetInforomImageVersion(nvmlDevice_t, char *, unsigned int) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetInforomImageVersion") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetInforomVersion(nvmlDevice_t, nvmlInforomObject_t, char *, unsigned int) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetInforomVersion") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetMPSComputeRunningProcesses(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v1_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetMPSComputeRunningProcesses") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetMPSComputeRunningProcesses_v2(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v2_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetMPSComputeRunningProcesses_v2") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetMPSComputeRunningProcesses_v3(nvmlDevice_t, unsigned int *, nvmlProcessInfo_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetMPSComputeRunningProcesses_v3") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetMaxClockInfo(nvmlDevice_t, nvmlClockType_t, unsigned int *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetMaxClockInfo") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetMaxMigDeviceCount(nvmlDevice_t, unsigned int *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetMaxMigDeviceCount") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetMemoryInfo(nvmlDevice_t, nvmlMemory_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetMemoryInfo") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetMemoryInfo_v2(nvmlDevice_t, nvmlMemory_v2_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetMemoryInfo_v2") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetName(nvmlDevice_t, char *, unsigned int) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetName") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetNumGpuCores(nvmlDevice_t, unsigned int *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetNumGpuCores") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetPciInfo(nvmlDevice_t, nvmlPciInfo_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetPciInfo") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetPciInfoExt(nvmlDevice_t, nvmlPciInfoExt_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetPciInfoExt") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetPciInfo_v2(nvmlDevice_t, nvmlPciInfo_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetPciInfo_v2") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetPciInfo_v3(nvmlDevice_t, nvmlPciInfo_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetPciInfo_v3") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetPerformanceState(nvmlDevice_t, nvmlPstates_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetPerformanceState") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetPersistenceMode(nvmlDevice_t, nvmlEnableState_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetPersistenceMode") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetPowerManagementDefaultLimit(nvmlDevice_t, unsigned int *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetPowerManagementDefaultLimit") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetPowerManagementLimit(nvmlDevice_t, unsigned int *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetPowerManagementLimit") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetPowerManagementMode(nvmlDevice_t, nvmlEnableState_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetPowerManagementMode") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetPowerState(nvmlDevice_t, nvmlPstates_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetPowerState") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetSerial(nvmlDevice_t, char *, unsigned int) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetSerial") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetSupportedEventTypes(nvmlDevice_t, unsigned long long *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetSupportedEventTypes") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetUUID(nvmlDevice_t, char *, unsigned int) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetUUID") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetUtilizationRates(nvmlDevice_t, nvmlUtilization_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetUtilizationRates") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetVbiosVersion(nvmlDevice_t, char *, unsigned int) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceGetVbiosVersion") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceIsMigDeviceHandle(nvmlDevice_t, unsigned int *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceIsMigDeviceHandle") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceRegisterEvents(nvmlDevice_t, unsigned long long, nvmlEventSet_t) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlDeviceRegisterEvents") GEMSTONE_PUBLIC_API;
const char *gemstone_boundary_nvmlErrorString(nvmlReturn_t) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlErrorString") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlEventSetCreate(nvmlEventSet_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlEventSetCreate") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlEventSetFree(nvmlEventSet_t) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlEventSetFree") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlEventSetWait(nvmlEventSet_t, nvmlEventData_t *, unsigned int) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlEventSetWait") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlEventSetWait_v2(nvmlEventSet_t, nvmlEventData_t *, unsigned int) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlEventSetWait_v2") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlInit() noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlInit") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlInitWithFlags(unsigned int) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlInitWithFlags") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlInit_v2() noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlInit_v2") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlInternalGetExportTable(const void **, const void *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlInternalGetExportTable") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlShutdown() noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlShutdown") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlSystemGetCudaDriverVersion(int *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlSystemGetCudaDriverVersion") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlSystemGetCudaDriverVersion_v2(int *) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlSystemGetCudaDriverVersion_v2") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlSystemGetDriverVersion(char *, unsigned int) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlSystemGetDriverVersion") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlSystemGetNVMLVersion(char *, unsigned int) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlSystemGetNVMLVersion") GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlSystemGetProcessName(unsigned int, char *, unsigned int) noexcept __asm__(GEMSTONE_ASM_PREFIX "nvmlSystemGetProcessName") GEMSTONE_PUBLIC_API;
}
