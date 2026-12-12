/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#pragma once

#define NVML_NO_UNVERSIONED_FUNC_DEFS 1
#include <nvml.h>

extern "C" {
nvmlReturn_t nvmlDeviceGetBoardPartNumber(nvmlDevice_t, char *,
                                          unsigned int) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetBoardPartNumber"));
nvmlReturn_t nvmlDeviceGetBrand(nvmlDevice_t, nvmlBrandType_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetBrand"));
nvmlReturn_t nvmlDeviceGetClockInfo(nvmlDevice_t, nvmlClockType_t,
                                    unsigned int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetClockInfo"));
nvmlReturn_t nvmlDeviceGetComputeMode(nvmlDevice_t,
                                      nvmlComputeMode_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetComputeMode"));
nvmlReturn_t nvmlDeviceGetComputeRunningProcesses(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v1_t *) __asm__(
    GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetComputeRunningProcesses"));
nvmlReturn_t nvmlDeviceGetComputeRunningProcesses_v2(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v2_t *) __asm__(
    GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetComputeRunningProcesses_v2"));
nvmlReturn_t nvmlDeviceGetComputeRunningProcesses_v3(nvmlDevice_t, unsigned int *, nvmlProcessInfo_t *) __asm__(
    GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetComputeRunningProcesses_v3"));
nvmlReturn_t nvmlDeviceGetCount(unsigned int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetCount"));
nvmlReturn_t nvmlDeviceGetCount_v2(unsigned int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetCount_v2"));
nvmlReturn_t nvmlDeviceGetCudaComputeCapability(nvmlDevice_t, int *,
                                                int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetCudaComputeCapability"));
nvmlReturn_t nvmlDeviceGetDisplayMode(nvmlDevice_t,
                                      nvmlEnableState_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetDisplayMode"));
nvmlReturn_t nvmlDeviceGetEnforcedPowerLimit(nvmlDevice_t,
                                             unsigned int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetEnforcedPowerLimit"));
nvmlReturn_t nvmlDeviceGetGraphicsRunningProcesses(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v1_t *) __asm__(
    GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetGraphicsRunningProcesses"));
nvmlReturn_t nvmlDeviceGetGraphicsRunningProcesses_v2(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v2_t *) __asm__(
    GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetGraphicsRunningProcesses_v2"));
nvmlReturn_t nvmlDeviceGetGraphicsRunningProcesses_v3(nvmlDevice_t, unsigned int *, nvmlProcessInfo_t *) __asm__(
    GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetGraphicsRunningProcesses_v3"));
nvmlReturn_t nvmlDeviceGetHandleByIndex(unsigned int,
                                        nvmlDevice_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetHandleByIndex"));
nvmlReturn_t nvmlDeviceGetHandleByIndex_v2(unsigned int,
                                           nvmlDevice_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetHandleByIndex_v2"));
nvmlReturn_t nvmlDeviceGetHandleByPciBusId(const char *,
                                           nvmlDevice_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetHandleByPciBusId"));
nvmlReturn_t nvmlDeviceGetHandleByPciBusId_v2(const char *,
                                              nvmlDevice_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetHandleByPciBusId_v2"));
nvmlReturn_t nvmlDeviceGetHandleByUUID(const char *, nvmlDevice_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetHandleByUUID"));
nvmlReturn_t nvmlDeviceGetIndex(nvmlDevice_t, unsigned int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetIndex"));
nvmlReturn_t nvmlDeviceGetInforomImageVersion(nvmlDevice_t, char *,
                                              unsigned int) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetInforomImageVersion"));
nvmlReturn_t nvmlDeviceGetInforomVersion(nvmlDevice_t, nvmlInforomObject_t, char *,
                                         unsigned int) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetInforomVersion"));
nvmlReturn_t nvmlDeviceGetMPSComputeRunningProcesses(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v1_t *) __asm__(
    GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetMPSComputeRunningProcesses"));
nvmlReturn_t nvmlDeviceGetMPSComputeRunningProcesses_v2(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v2_t *) __asm__(
    GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetMPSComputeRunningProcesses_v2"));
nvmlReturn_t nvmlDeviceGetMPSComputeRunningProcesses_v3(nvmlDevice_t, unsigned int *, nvmlProcessInfo_t *) __asm__(
    GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetMPSComputeRunningProcesses_v3"));
nvmlReturn_t nvmlDeviceGetMaxClockInfo(nvmlDevice_t, nvmlClockType_t,
                                       unsigned int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetMaxClockInfo"));
nvmlReturn_t nvmlDeviceGetMaxMigDeviceCount(nvmlDevice_t,
                                            unsigned int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetMaxMigDeviceCount"));
nvmlReturn_t nvmlDeviceGetMemoryInfo(nvmlDevice_t, nvmlMemory_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetMemoryInfo"));
nvmlReturn_t nvmlDeviceGetMemoryInfo_v2(nvmlDevice_t,
                                        nvmlMemory_v2_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetMemoryInfo_v2"));
nvmlReturn_t nvmlDeviceGetName(nvmlDevice_t, char *, unsigned int) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetName"));
nvmlReturn_t nvmlDeviceGetNumGpuCores(nvmlDevice_t, unsigned int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetNumGpuCores"));
nvmlReturn_t nvmlDeviceGetPciInfo(nvmlDevice_t, nvmlPciInfo_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetPciInfo"));
nvmlReturn_t nvmlDeviceGetPciInfoExt(nvmlDevice_t, nvmlPciInfoExt_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetPciInfoExt"));
nvmlReturn_t nvmlDeviceGetPciInfo_v2(nvmlDevice_t, nvmlPciInfo_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetPciInfo_v2"));
nvmlReturn_t nvmlDeviceGetPciInfo_v3(nvmlDevice_t, nvmlPciInfo_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetPciInfo_v3"));
nvmlReturn_t nvmlDeviceGetPerformanceState(nvmlDevice_t,
                                           nvmlPstates_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetPerformanceState"));
nvmlReturn_t nvmlDeviceGetPersistenceMode(nvmlDevice_t,
                                          nvmlEnableState_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetPersistenceMode"));
nvmlReturn_t nvmlDeviceGetPowerManagementDefaultLimit(nvmlDevice_t, unsigned int *) __asm__(
    GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetPowerManagementDefaultLimit"));
nvmlReturn_t
nvmlDeviceGetPowerManagementLimit(nvmlDevice_t,
                                  unsigned int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetPowerManagementLimit"));
nvmlReturn_t
nvmlDeviceGetPowerManagementMode(nvmlDevice_t,
                                 nvmlEnableState_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetPowerManagementMode"));
nvmlReturn_t nvmlDeviceGetPowerState(nvmlDevice_t, nvmlPstates_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetPowerState"));
nvmlReturn_t nvmlDeviceGetSerial(nvmlDevice_t, char *, unsigned int) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetSerial"));
nvmlReturn_t
nvmlDeviceGetSupportedEventTypes(nvmlDevice_t,
                                 unsigned long long *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetSupportedEventTypes"));
nvmlReturn_t nvmlDeviceGetUUID(nvmlDevice_t, char *, unsigned int) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetUUID"));
nvmlReturn_t nvmlDeviceGetUtilizationRates(nvmlDevice_t,
                                           nvmlUtilization_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetUtilizationRates"));
nvmlReturn_t nvmlDeviceGetVbiosVersion(nvmlDevice_t, char *,
                                       unsigned int) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceGetVbiosVersion"));
nvmlReturn_t nvmlDeviceRegisterEvents(nvmlDevice_t, unsigned long long,
                                      nvmlEventSet_t) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlDeviceRegisterEvents"));
const char *nvmlErrorString(nvmlReturn_t) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlErrorString"));
nvmlReturn_t nvmlEventSetCreate(nvmlEventSet_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlEventSetCreate"));
nvmlReturn_t nvmlEventSetFree(nvmlEventSet_t) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlEventSetFree"));
nvmlReturn_t nvmlEventSetWait(nvmlEventSet_t, nvmlEventData_t *,
                              unsigned int) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlEventSetWait"));
nvmlReturn_t nvmlEventSetWait_v2(nvmlEventSet_t, nvmlEventData_t *,
                                 unsigned int) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlEventSetWait_v2"));
nvmlReturn_t nvmlInit() __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlInit"));
nvmlReturn_t nvmlInitWithFlags(unsigned int) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlInitWithFlags"));
nvmlReturn_t nvmlInit_v2() __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlInit_v2"));
nvmlReturn_t nvmlInternalGetExportTable(const void **,
                                        const void *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlInternalGetExportTable"));
nvmlReturn_t nvmlShutdown() __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlShutdown"));
nvmlReturn_t nvmlSystemGetCudaDriverVersion(int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlSystemGetCudaDriverVersion"));
nvmlReturn_t nvmlSystemGetCudaDriverVersion_v2(int *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlSystemGetCudaDriverVersion_v2"));
nvmlReturn_t nvmlSystemGetDriverVersion(char *, unsigned int) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlSystemGetDriverVersion"));
nvmlReturn_t nvmlSystemGetNVMLVersion(char *, unsigned int) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlSystemGetNVMLVersion"));
nvmlReturn_t nvmlSystemGetProcessName(unsigned int, char *,
                                      unsigned int) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_nvmlSystemGetProcessName"));
}
