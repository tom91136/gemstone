/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#pragma once

#include "gemstone_nvml_impl_names.h"
#include <gemstone/export.h>

extern "C" {
nvmlReturn_t gemstone_boundary_nvmlDeviceGetBoardPartNumber(nvmlDevice_t, char *, unsigned int) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetBoardPartNumber")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetBrand(nvmlDevice_t, nvmlBrandType_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetBrand")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetClockInfo(nvmlDevice_t, nvmlClockType_t, unsigned int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetClockInfo")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetComputeMode(nvmlDevice_t, nvmlComputeMode_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetComputeMode")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetComputeRunningProcesses(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v1_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetComputeRunningProcesses")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetComputeRunningProcesses_v2(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v2_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetComputeRunningProcesses_v2")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetComputeRunningProcesses_v3(nvmlDevice_t, unsigned int *, nvmlProcessInfo_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetComputeRunningProcesses_v3")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetCount(unsigned int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetCount")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetCount_v2(unsigned int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetCount_v2")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetCudaComputeCapability(nvmlDevice_t, int *, int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetCudaComputeCapability")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetDisplayMode(nvmlDevice_t, nvmlEnableState_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetDisplayMode")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetEnforcedPowerLimit(nvmlDevice_t, unsigned int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetEnforcedPowerLimit")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetGraphicsRunningProcesses(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v1_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetGraphicsRunningProcesses")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetGraphicsRunningProcesses_v2(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v2_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetGraphicsRunningProcesses_v2")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetGraphicsRunningProcesses_v3(nvmlDevice_t, unsigned int *, nvmlProcessInfo_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetGraphicsRunningProcesses_v3")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetHandleByIndex(unsigned int, nvmlDevice_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetHandleByIndex")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetHandleByIndex_v2(unsigned int, nvmlDevice_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetHandleByIndex_v2")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetHandleByPciBusId(const char *, nvmlDevice_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetHandleByPciBusId")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetHandleByPciBusId_v2(const char *, nvmlDevice_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetHandleByPciBusId_v2")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetHandleByUUID(const char *, nvmlDevice_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetHandleByUUID")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetIndex(nvmlDevice_t, unsigned int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetIndex")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetInforomImageVersion(nvmlDevice_t, char *, unsigned int) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetInforomImageVersion")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetInforomVersion(nvmlDevice_t, nvmlInforomObject_t, char *, unsigned int) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetInforomVersion")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetMPSComputeRunningProcesses(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v1_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetMPSComputeRunningProcesses")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetMPSComputeRunningProcesses_v2(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v2_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetMPSComputeRunningProcesses_v2")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetMPSComputeRunningProcesses_v3(nvmlDevice_t, unsigned int *, nvmlProcessInfo_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetMPSComputeRunningProcesses_v3")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetMaxClockInfo(nvmlDevice_t, nvmlClockType_t, unsigned int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetMaxClockInfo")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetMaxMigDeviceCount(nvmlDevice_t, unsigned int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetMaxMigDeviceCount")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetMemoryInfo(nvmlDevice_t, nvmlMemory_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetMemoryInfo")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetMemoryInfo_v2(nvmlDevice_t, nvmlMemory_v2_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetMemoryInfo_v2")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetName(nvmlDevice_t, char *, unsigned int) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetName")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetNumGpuCores(nvmlDevice_t, unsigned int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetNumGpuCores")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetPciInfo(nvmlDevice_t, nvmlPciInfo_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetPciInfo")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetPciInfoExt(nvmlDevice_t, nvmlPciInfoExt_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetPciInfoExt")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetPciInfo_v2(nvmlDevice_t, nvmlPciInfo_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetPciInfo_v2")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetPciInfo_v3(nvmlDevice_t, nvmlPciInfo_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetPciInfo_v3")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetPerformanceState(nvmlDevice_t, nvmlPstates_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetPerformanceState")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetPersistenceMode(nvmlDevice_t, nvmlEnableState_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetPersistenceMode")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetPowerManagementDefaultLimit(nvmlDevice_t, unsigned int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetPowerManagementDefaultLimit")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetPowerManagementLimit(nvmlDevice_t, unsigned int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetPowerManagementLimit")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetPowerManagementMode(nvmlDevice_t, nvmlEnableState_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetPowerManagementMode")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetPowerState(nvmlDevice_t, nvmlPstates_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetPowerState")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetSerial(nvmlDevice_t, char *, unsigned int) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetSerial")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetSupportedEventTypes(nvmlDevice_t, unsigned long long *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetSupportedEventTypes")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetUUID(nvmlDevice_t, char *, unsigned int) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetUUID")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetUtilizationRates(nvmlDevice_t, nvmlUtilization_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetUtilizationRates")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceGetVbiosVersion(nvmlDevice_t, char *, unsigned int) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceGetVbiosVersion")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlDeviceRegisterEvents(nvmlDevice_t, unsigned long long, nvmlEventSet_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlDeviceRegisterEvents")) GEMSTONE_PUBLIC_API;
const char *gemstone_boundary_nvmlErrorString(nvmlReturn_t) noexcept __asm__(GEMSTONE_ASM_LABEL("nvmlErrorString")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlEventSetCreate(nvmlEventSet_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlEventSetCreate")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlEventSetFree(nvmlEventSet_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlEventSetFree")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlEventSetWait(nvmlEventSet_t, nvmlEventData_t *, unsigned int) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlEventSetWait")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlEventSetWait_v2(nvmlEventSet_t, nvmlEventData_t *, unsigned int) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlEventSetWait_v2")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlInit() noexcept __asm__(GEMSTONE_ASM_LABEL("nvmlInit")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlInitWithFlags(unsigned int) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlInitWithFlags")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlInit_v2() noexcept __asm__(GEMSTONE_ASM_LABEL("nvmlInit_v2")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlInternalGetExportTable(const void **, const void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlInternalGetExportTable")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlShutdown() noexcept __asm__(GEMSTONE_ASM_LABEL("nvmlShutdown")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlSystemGetCudaDriverVersion(int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlSystemGetCudaDriverVersion")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlSystemGetCudaDriverVersion_v2(int *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlSystemGetCudaDriverVersion_v2")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlSystemGetDriverVersion(char *, unsigned int) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlSystemGetDriverVersion")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlSystemGetNVMLVersion(char *, unsigned int) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlSystemGetNVMLVersion")) GEMSTONE_PUBLIC_API;
nvmlReturn_t gemstone_boundary_nvmlSystemGetProcessName(unsigned int, char *, unsigned int) noexcept
    __asm__(GEMSTONE_ASM_LABEL("nvmlSystemGetProcessName")) GEMSTONE_PUBLIC_API;
}
