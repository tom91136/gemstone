/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#include <boundary_faults.hpp>

#define NVML_NO_UNVERSIONED_FUNC_DEFS 1
#include <nvml.h>

#ifndef GEMSTONE_FAULT_LABEL
  #error "GEMSTONE_FAULT_LABEL selects the symbol prefix the faulting functions take"
#endif

extern "C" {
nvmlReturn_t gemstone_fault_nvmlDeviceGetBoardPartNumber(nvmlDevice_t, char *,
                                                         unsigned int) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                  "nvmlDeviceGetBoardPartNumber"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetBoardPartNumber(nvmlDevice_t, char *, unsigned int) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetBrand(nvmlDevice_t,
                                               nvmlBrandType_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "nvmlDeviceGetBrand"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetBrand(nvmlDevice_t, nvmlBrandType_t *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetClockInfo(nvmlDevice_t, nvmlClockType_t,
                                                   unsigned int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                              "nvmlDeviceGetClockInfo"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetClockInfo(nvmlDevice_t, nvmlClockType_t, unsigned int *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetComputeMode(nvmlDevice_t,
                                                     nvmlComputeMode_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                     "nvmlDeviceGetComputeMode"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetComputeMode(nvmlDevice_t, nvmlComputeMode_t *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetComputeRunningProcesses(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v1_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "nvmlDeviceGetComputeRunningProcesses"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetComputeRunningProcesses(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v1_t *) {
  gemstone::fault::raise();
}
nvmlReturn_t gemstone_fault_nvmlDeviceGetComputeRunningProcesses_v2(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v2_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "nvmlDeviceGetComputeRunningProcesses_v2"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetComputeRunningProcesses_v2(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v2_t *) {
  gemstone::fault::raise();
}
nvmlReturn_t gemstone_fault_nvmlDeviceGetComputeRunningProcesses_v3(nvmlDevice_t, unsigned int *, nvmlProcessInfo_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "nvmlDeviceGetComputeRunningProcesses_v3"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetComputeRunningProcesses_v3(nvmlDevice_t, unsigned int *, nvmlProcessInfo_t *) {
  gemstone::fault::raise();
}
nvmlReturn_t gemstone_fault_nvmlDeviceGetCount(unsigned int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "nvmlDeviceGetCount"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetCount(unsigned int *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetCount_v2(unsigned int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "nvmlDeviceGetCount_v2"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetCount_v2(unsigned int *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetCudaComputeCapability(nvmlDevice_t, int *,
                                                               int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                 "nvmlDeviceGetCudaComputeCapability"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetCudaComputeCapability(nvmlDevice_t, int *, int *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetDisplayMode(nvmlDevice_t,
                                                     nvmlEnableState_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                     "nvmlDeviceGetDisplayMode"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetDisplayMode(nvmlDevice_t, nvmlEnableState_t *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetEnforcedPowerLimit(nvmlDevice_t,
                                                            unsigned int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                       "nvmlDeviceGetEnforcedPowerLimit"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetEnforcedPowerLimit(nvmlDevice_t, unsigned int *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetGraphicsRunningProcesses(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v1_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "nvmlDeviceGetGraphicsRunningProcesses"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetGraphicsRunningProcesses(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v1_t *) {
  gemstone::fault::raise();
}
nvmlReturn_t gemstone_fault_nvmlDeviceGetGraphicsRunningProcesses_v2(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v2_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "nvmlDeviceGetGraphicsRunningProcesses_v2"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetGraphicsRunningProcesses_v2(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v2_t *) {
  gemstone::fault::raise();
}
nvmlReturn_t gemstone_fault_nvmlDeviceGetGraphicsRunningProcesses_v3(nvmlDevice_t, unsigned int *, nvmlProcessInfo_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "nvmlDeviceGetGraphicsRunningProcesses_v3"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetGraphicsRunningProcesses_v3(nvmlDevice_t, unsigned int *, nvmlProcessInfo_t *) {
  gemstone::fault::raise();
}
nvmlReturn_t gemstone_fault_nvmlDeviceGetHandleByIndex(unsigned int,
                                                       nvmlDevice_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                  "nvmlDeviceGetHandleByIndex"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetHandleByIndex(unsigned int, nvmlDevice_t *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetHandleByIndex_v2(unsigned int,
                                                          nvmlDevice_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                     "nvmlDeviceGetHandleByIndex_v2"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetHandleByIndex_v2(unsigned int, nvmlDevice_t *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetHandleByPciBusId(const char *,
                                                          nvmlDevice_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                     "nvmlDeviceGetHandleByPciBusId"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetHandleByPciBusId(const char *, nvmlDevice_t *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetHandleByPciBusId_v2(const char *, nvmlDevice_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "nvmlDeviceGetHandleByPciBusId_v2"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetHandleByPciBusId_v2(const char *, nvmlDevice_t *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetHandleByUUID(const char *,
                                                      nvmlDevice_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                 "nvmlDeviceGetHandleByUUID"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetHandleByUUID(const char *, nvmlDevice_t *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetIndex(nvmlDevice_t,
                                               unsigned int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "nvmlDeviceGetIndex"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetIndex(nvmlDevice_t, unsigned int *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetInforomImageVersion(nvmlDevice_t, char *,
                                                             unsigned int) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                      "nvmlDeviceGetInforomImageVersion"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetInforomImageVersion(nvmlDevice_t, char *, unsigned int) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetInforomVersion(nvmlDevice_t, nvmlInforomObject_t, char *,
                                                        unsigned int) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                 "nvmlDeviceGetInforomVersion"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetInforomVersion(nvmlDevice_t, nvmlInforomObject_t, char *, unsigned int) {
  gemstone::fault::raise();
}
nvmlReturn_t gemstone_fault_nvmlDeviceGetMPSComputeRunningProcesses(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v1_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "nvmlDeviceGetMPSComputeRunningProcesses"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetMPSComputeRunningProcesses(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v1_t *) {
  gemstone::fault::raise();
}
nvmlReturn_t gemstone_fault_nvmlDeviceGetMPSComputeRunningProcesses_v2(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v2_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "nvmlDeviceGetMPSComputeRunningProcesses_v2"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetMPSComputeRunningProcesses_v2(nvmlDevice_t, unsigned int *, nvmlProcessInfo_v2_t *) {
  gemstone::fault::raise();
}
nvmlReturn_t gemstone_fault_nvmlDeviceGetMPSComputeRunningProcesses_v3(nvmlDevice_t, unsigned int *, nvmlProcessInfo_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "nvmlDeviceGetMPSComputeRunningProcesses_v3"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetMPSComputeRunningProcesses_v3(nvmlDevice_t, unsigned int *, nvmlProcessInfo_t *) {
  gemstone::fault::raise();
}
nvmlReturn_t gemstone_fault_nvmlDeviceGetMaxClockInfo(nvmlDevice_t, nvmlClockType_t,
                                                      unsigned int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                 "nvmlDeviceGetMaxClockInfo"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetMaxClockInfo(nvmlDevice_t, nvmlClockType_t, unsigned int *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetMaxMigDeviceCount(nvmlDevice_t,
                                                           unsigned int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                      "nvmlDeviceGetMaxMigDeviceCount"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetMaxMigDeviceCount(nvmlDevice_t, unsigned int *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetMemoryInfo(nvmlDevice_t, nvmlMemory_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                             "nvmlDeviceGetMemoryInfo"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetMemoryInfo(nvmlDevice_t, nvmlMemory_t *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetMemoryInfo_v2(nvmlDevice_t,
                                                       nvmlMemory_v2_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                     "nvmlDeviceGetMemoryInfo_v2"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetMemoryInfo_v2(nvmlDevice_t, nvmlMemory_v2_t *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetName(nvmlDevice_t, char *,
                                              unsigned int) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "nvmlDeviceGetName"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetName(nvmlDevice_t, char *, unsigned int) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetNumGpuCores(nvmlDevice_t, unsigned int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                              "nvmlDeviceGetNumGpuCores"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetNumGpuCores(nvmlDevice_t, unsigned int *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetPciInfo(nvmlDevice_t,
                                                 nvmlPciInfo_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "nvmlDeviceGetPciInfo"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetPciInfo(nvmlDevice_t, nvmlPciInfo_t *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetPciInfoExt(nvmlDevice_t,
                                                    nvmlPciInfoExt_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                   "nvmlDeviceGetPciInfoExt"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetPciInfoExt(nvmlDevice_t, nvmlPciInfoExt_t *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetPciInfo_v2(nvmlDevice_t, nvmlPciInfo_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                              "nvmlDeviceGetPciInfo_v2"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetPciInfo_v2(nvmlDevice_t, nvmlPciInfo_t *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetPciInfo_v3(nvmlDevice_t, nvmlPciInfo_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                              "nvmlDeviceGetPciInfo_v3"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetPciInfo_v3(nvmlDevice_t, nvmlPciInfo_t *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetPerformanceState(nvmlDevice_t,
                                                          nvmlPstates_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                      "nvmlDeviceGetPerformanceState"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetPerformanceState(nvmlDevice_t, nvmlPstates_t *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetPersistenceMode(nvmlDevice_t,
                                                         nvmlEnableState_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                         "nvmlDeviceGetPersistenceMode"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetPersistenceMode(nvmlDevice_t, nvmlEnableState_t *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetPowerManagementDefaultLimit(nvmlDevice_t, unsigned int *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "nvmlDeviceGetPowerManagementDefaultLimit"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetPowerManagementDefaultLimit(nvmlDevice_t, unsigned int *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetPowerManagementLimit(nvmlDevice_t, unsigned int *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "nvmlDeviceGetPowerManagementLimit"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetPowerManagementLimit(nvmlDevice_t, unsigned int *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetPowerManagementMode(nvmlDevice_t, nvmlEnableState_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "nvmlDeviceGetPowerManagementMode"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetPowerManagementMode(nvmlDevice_t, nvmlEnableState_t *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetPowerState(nvmlDevice_t, nvmlPstates_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                              "nvmlDeviceGetPowerState"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetPowerState(nvmlDevice_t, nvmlPstates_t *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetSerial(nvmlDevice_t, char *,
                                                unsigned int) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "nvmlDeviceGetSerial"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetSerial(nvmlDevice_t, char *, unsigned int) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetSupportedEventTypes(nvmlDevice_t, unsigned long long *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "nvmlDeviceGetSupportedEventTypes"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetSupportedEventTypes(nvmlDevice_t, unsigned long long *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetUUID(nvmlDevice_t, char *,
                                              unsigned int) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "nvmlDeviceGetUUID"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetUUID(nvmlDevice_t, char *, unsigned int) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetUtilizationRates(nvmlDevice_t,
                                                          nvmlUtilization_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                          "nvmlDeviceGetUtilizationRates"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetUtilizationRates(nvmlDevice_t, nvmlUtilization_t *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceGetVbiosVersion(nvmlDevice_t, char *,
                                                      unsigned int) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                               "nvmlDeviceGetVbiosVersion"));
nvmlReturn_t gemstone_fault_nvmlDeviceGetVbiosVersion(nvmlDevice_t, char *, unsigned int) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlDeviceRegisterEvents(nvmlDevice_t, unsigned long long,
                                                     nvmlEventSet_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                "nvmlDeviceRegisterEvents"));
nvmlReturn_t gemstone_fault_nvmlDeviceRegisterEvents(nvmlDevice_t, unsigned long long, nvmlEventSet_t) { gemstone::fault::raise(); }
const char *gemstone_fault_nvmlErrorString(nvmlReturn_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "nvmlErrorString"));
const char *gemstone_fault_nvmlErrorString(nvmlReturn_t) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlEventSetCreate(nvmlEventSet_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "nvmlEventSetCreate"));
nvmlReturn_t gemstone_fault_nvmlEventSetCreate(nvmlEventSet_t *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlEventSetFree(nvmlEventSet_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "nvmlEventSetFree"));
nvmlReturn_t gemstone_fault_nvmlEventSetFree(nvmlEventSet_t) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlEventSetWait(nvmlEventSet_t, nvmlEventData_t *,
                                             unsigned int) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "nvmlEventSetWait"));
nvmlReturn_t gemstone_fault_nvmlEventSetWait(nvmlEventSet_t, nvmlEventData_t *, unsigned int) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlEventSetWait_v2(nvmlEventSet_t, nvmlEventData_t *,
                                                unsigned int) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "nvmlEventSetWait_v2"));
nvmlReturn_t gemstone_fault_nvmlEventSetWait_v2(nvmlEventSet_t, nvmlEventData_t *, unsigned int) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlInit() __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "nvmlInit"));
nvmlReturn_t gemstone_fault_nvmlInit() { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlInitWithFlags(unsigned int) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "nvmlInitWithFlags"));
nvmlReturn_t gemstone_fault_nvmlInitWithFlags(unsigned int) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlInit_v2() __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "nvmlInit_v2"));
nvmlReturn_t gemstone_fault_nvmlInit_v2() { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlInternalGetExportTable(const void **,
                                                       const void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                "nvmlInternalGetExportTable"));
nvmlReturn_t gemstone_fault_nvmlInternalGetExportTable(const void **, const void *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlShutdown() __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "nvmlShutdown"));
nvmlReturn_t gemstone_fault_nvmlShutdown() { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlSystemGetCudaDriverVersion(int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                             "nvmlSystemGetCudaDriverVersion"));
nvmlReturn_t gemstone_fault_nvmlSystemGetCudaDriverVersion(int *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlSystemGetCudaDriverVersion_v2(int *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                "nvmlSystemGetCudaDriverVersion_v2"));
nvmlReturn_t gemstone_fault_nvmlSystemGetCudaDriverVersion_v2(int *) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlSystemGetDriverVersion(char *, unsigned int) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                        "nvmlSystemGetDriverVersion"));
nvmlReturn_t gemstone_fault_nvmlSystemGetDriverVersion(char *, unsigned int) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlSystemGetNVMLVersion(char *, unsigned int) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                      "nvmlSystemGetNVMLVersion"));
nvmlReturn_t gemstone_fault_nvmlSystemGetNVMLVersion(char *, unsigned int) { gemstone::fault::raise(); }
nvmlReturn_t gemstone_fault_nvmlSystemGetProcessName(unsigned int, char *,
                                                     unsigned int) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                              "nvmlSystemGetProcessName"));
nvmlReturn_t gemstone_fault_nvmlSystemGetProcessName(unsigned int, char *, unsigned int) { gemstone::fault::raise(); }
}
