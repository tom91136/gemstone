/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#include <hsakmt/hsakmt.h>

#include <boundary_faults.hpp>

#ifndef GEMSTONE_FAULT_LABEL
  #error "GEMSTONE_FAULT_LABEL selects the symbol prefix the faulting functions take"
#endif

extern "C" {
HSAKMT_STATUS gemstone_fault_hsaKmtAcquireSystemProperties(HsaSystemProperties *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtAcquireSystemProperties"));
HSAKMT_STATUS gemstone_fault_hsaKmtAcquireSystemProperties(HsaSystemProperties *) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtAllocMemory(HSAuint32, HSAuint64, HsaMemFlags,
                                               void **) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtAllocMemory"));
HSAKMT_STATUS gemstone_fault_hsaKmtAllocMemory(HSAuint32, HSAuint64, HsaMemFlags, void **) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtAllocMemoryAlign(HSAuint32, HSAuint64, HSAuint64, HsaMemFlags,
                                                    void **) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtAllocMemoryAlign"));
HSAKMT_STATUS gemstone_fault_hsaKmtAllocMemoryAlign(HSAuint32, HSAuint64, HSAuint64, HsaMemFlags, void **) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtAvailableMemory(HSAuint32,
                                                   HSAuint64 *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtAvailableMemory"));
HSAKMT_STATUS gemstone_fault_hsaKmtAvailableMemory(HSAuint32, HSAuint64 *) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtCloseKFD() __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtCloseKFD"));
HSAKMT_STATUS gemstone_fault_hsaKmtCloseKFD() { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtCreateEvent(HsaEventDescriptor *, bool, bool,
                                               HsaEvent **) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtCreateEvent"));
HSAKMT_STATUS gemstone_fault_hsaKmtCreateEvent(HsaEventDescriptor *, bool, bool, HsaEvent **) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtCreateQueue(HSAuint32, HSA_QUEUE_TYPE, HSAuint32, HSA_QUEUE_PRIORITY, void *, HSAuint64, HsaEvent *,
                                               HsaQueueResource *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtCreateQueue"));
HSAKMT_STATUS gemstone_fault_hsaKmtCreateQueue(HSAuint32, HSA_QUEUE_TYPE, HSAuint32, HSA_QUEUE_PRIORITY, void *, HSAuint64, HsaEvent *,
                                               HsaQueueResource *) {
  gemstone::fault::raise();
}
HSAKMT_STATUS gemstone_fault_hsaKmtCreateQueueExt(HSAuint32, HSA_QUEUE_TYPE, HSAuint32, HSA_QUEUE_PRIORITY, HSAuint32, void *, HSAuint64,
                                                  HsaEvent *, HsaQueueResource *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                             "hsaKmtCreateQueueExt"));
HSAKMT_STATUS gemstone_fault_hsaKmtCreateQueueExt(HSAuint32, HSA_QUEUE_TYPE, HSAuint32, HSA_QUEUE_PRIORITY, HSAuint32, void *, HSAuint64,
                                                  HsaEvent *, HsaQueueResource *) {
  gemstone::fault::raise();
}
HSAKMT_STATUS gemstone_fault_hsaKmtDeregisterMemory(void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtDeregisterMemory"));
HSAKMT_STATUS gemstone_fault_hsaKmtDeregisterMemory(void *) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtDestroyEvent(HsaEvent *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtDestroyEvent"));
HSAKMT_STATUS gemstone_fault_hsaKmtDestroyEvent(HsaEvent *) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtDestroyQueue(HSA_QUEUEID) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtDestroyQueue"));
HSAKMT_STATUS gemstone_fault_hsaKmtDestroyQueue(HSA_QUEUEID) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtFreeMemory(void *, HSAuint64) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtFreeMemory"));
HSAKMT_STATUS gemstone_fault_hsaKmtFreeMemory(void *, HSAuint64) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtGetAMDGPUDeviceHandle(HSAuint32, HsaAMDGPUDeviceHandle *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtGetAMDGPUDeviceHandle"));
HSAKMT_STATUS gemstone_fault_hsaKmtGetAMDGPUDeviceHandle(HSAuint32, HsaAMDGPUDeviceHandle *) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtGetClockCounters(HSAuint32, HsaClockCounters *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                              "hsaKmtGetClockCounters"));
HSAKMT_STATUS gemstone_fault_hsaKmtGetClockCounters(HSAuint32, HsaClockCounters *) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtGetNodeCacheProperties(HSAuint32, HSAuint32, HSAuint32,
                                                          HsaCacheProperties *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                           "hsaKmtGetNodeCacheProperties"));
HSAKMT_STATUS gemstone_fault_hsaKmtGetNodeCacheProperties(HSAuint32, HSAuint32, HSAuint32, HsaCacheProperties *) {
  gemstone::fault::raise();
}
HSAKMT_STATUS gemstone_fault_hsaKmtGetNodeIoLinkProperties(HSAuint32, HSAuint32, HsaIoLinkProperties *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtGetNodeIoLinkProperties"));
HSAKMT_STATUS gemstone_fault_hsaKmtGetNodeIoLinkProperties(HSAuint32, HSAuint32, HsaIoLinkProperties *) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtGetNodeMemoryProperties(HSAuint32, HSAuint32, HsaMemoryProperties *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtGetNodeMemoryProperties"));
HSAKMT_STATUS gemstone_fault_hsaKmtGetNodeMemoryProperties(HSAuint32, HSAuint32, HsaMemoryProperties *) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtGetNodeProperties(HSAuint32, HsaNodeProperties *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                                "hsaKmtGetNodeProperties"));
HSAKMT_STATUS gemstone_fault_hsaKmtGetNodeProperties(HSAuint32, HsaNodeProperties *) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtGetQueueInfo(HSA_QUEUEID,
                                                HsaQueueInfo *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtGetQueueInfo"));
HSAKMT_STATUS gemstone_fault_hsaKmtGetQueueInfo(HSA_QUEUEID, HsaQueueInfo *) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtGetRuntimeCapabilities(HSAuint32 *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                  "hsaKmtGetRuntimeCapabilities"));
HSAKMT_STATUS gemstone_fault_hsaKmtGetRuntimeCapabilities(HSAuint32 *) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtGetTileConfig(HSAuint32, HsaGpuTileConfig *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                           "hsaKmtGetTileConfig"));
HSAKMT_STATUS gemstone_fault_hsaKmtGetTileConfig(HSAuint32, HsaGpuTileConfig *) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtGetVersion(HsaVersionInfo *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtGetVersion"));
HSAKMT_STATUS gemstone_fault_hsaKmtGetVersion(HsaVersionInfo *) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtGetXNACKMode(HSAint32 *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtGetXNACKMode"));
HSAKMT_STATUS gemstone_fault_hsaKmtGetXNACKMode(HSAint32 *) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtMapMemoryToGPU(void *, HSAuint64,
                                                  HSAuint64 *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtMapMemoryToGPU"));
HSAKMT_STATUS gemstone_fault_hsaKmtMapMemoryToGPU(void *, HSAuint64, HSAuint64 *) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtMapMemoryToGPUNodes(void *, HSAuint64, HSAuint64 *, HsaMemMapFlags, HSAuint64,
                                                       HSAuint32 *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                               "hsaKmtMapMemoryToGPUNodes"));
HSAKMT_STATUS gemstone_fault_hsaKmtMapMemoryToGPUNodes(void *, HSAuint64, HSAuint64 *, HsaMemMapFlags, HSAuint64, HSAuint32 *) {
  gemstone::fault::raise();
}
HSAKMT_STATUS gemstone_fault_hsaKmtModelEnabled(bool *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtModelEnabled"));
HSAKMT_STATUS gemstone_fault_hsaKmtModelEnabled(bool *) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtOpenKFD() __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtOpenKFD"));
HSAKMT_STATUS gemstone_fault_hsaKmtOpenKFD() { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtQueryEventState(HsaEvent *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtQueryEventState"));
HSAKMT_STATUS gemstone_fault_hsaKmtQueryEventState(HsaEvent *) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtQueryPointerInfo(const void *, HsaPointerInfo *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                               "hsaKmtQueryPointerInfo"));
HSAKMT_STATUS gemstone_fault_hsaKmtQueryPointerInfo(const void *, HsaPointerInfo *) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtRegisterMemory(void *,
                                                  HSAuint64) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtRegisterMemory"));
HSAKMT_STATUS gemstone_fault_hsaKmtRegisterMemory(void *, HSAuint64) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtRegisterMemoryToNodes(void *, HSAuint64, HSAuint64,
                                                         HSAuint32 *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                 "hsaKmtRegisterMemoryToNodes"));
HSAKMT_STATUS gemstone_fault_hsaKmtRegisterMemoryToNodes(void *, HSAuint64, HSAuint64, HSAuint32 *) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtRegisterMemoryWithFlags(void *, HSAuint64,
                                                           HsaMemFlags) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                   "hsaKmtRegisterMemoryWithFlags"));
HSAKMT_STATUS gemstone_fault_hsaKmtRegisterMemoryWithFlags(void *, HSAuint64, HsaMemFlags) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtReleaseSystemProperties() __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                        "hsaKmtReleaseSystemProperties"));
HSAKMT_STATUS gemstone_fault_hsaKmtReleaseSystemProperties() { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtResetEvent(HsaEvent *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtResetEvent"));
HSAKMT_STATUS gemstone_fault_hsaKmtResetEvent(HsaEvent *) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtRuntimeDisable() __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtRuntimeDisable"));
HSAKMT_STATUS gemstone_fault_hsaKmtRuntimeDisable() { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtRuntimeEnable(void *, bool) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtRuntimeEnable"));
HSAKMT_STATUS gemstone_fault_hsaKmtRuntimeEnable(void *, bool) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtSVMSetAttr(void *, HSAuint64, unsigned int,
                                              HSA_SVM_ATTRIBUTE *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtSVMSetAttr"));
HSAKMT_STATUS gemstone_fault_hsaKmtSVMSetAttr(void *, HSAuint64, unsigned int, HSA_SVM_ATTRIBUTE *) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtSetEvent(HsaEvent *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtSetEvent"));
HSAKMT_STATUS gemstone_fault_hsaKmtSetEvent(HsaEvent *) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtSetMemoryPolicy(HSAuint32, HSAuint32, HSAuint32, void *,
                                                   HSAuint64) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtSetMemoryPolicy"));
HSAKMT_STATUS gemstone_fault_hsaKmtSetMemoryPolicy(HSAuint32, HSAuint32, HSAuint32, void *, HSAuint64) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtSetMemoryUserData(const void *,
                                                     void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtSetMemoryUserData"));
HSAKMT_STATUS gemstone_fault_hsaKmtSetMemoryUserData(const void *, void *) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtSetQueueCUMask(HSA_QUEUEID, HSAuint32,
                                                  HSAuint32 *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtSetQueueCUMask"));
HSAKMT_STATUS gemstone_fault_hsaKmtSetQueueCUMask(HSA_QUEUEID, HSAuint32, HSAuint32 *) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtSetTrapHandler(HSAuint32, void *, HSAuint64, void *,
                                                  HSAuint64) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtSetTrapHandler"));
HSAKMT_STATUS gemstone_fault_hsaKmtSetTrapHandler(HSAuint32, void *, HSAuint64, void *, HSAuint64) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtSetXNACKMode(HSAint32) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtSetXNACKMode"));
HSAKMT_STATUS gemstone_fault_hsaKmtSetXNACKMode(HSAint32) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtUnmapMemoryToGPU(void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtUnmapMemoryToGPU"));
HSAKMT_STATUS gemstone_fault_hsaKmtUnmapMemoryToGPU(void *) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtUpdateQueue(HSA_QUEUEID, HSAuint32, HSA_QUEUE_PRIORITY, void *, HSAuint64,
                                               HsaEvent *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtUpdateQueue"));
HSAKMT_STATUS gemstone_fault_hsaKmtUpdateQueue(HSA_QUEUEID, HSAuint32, HSA_QUEUE_PRIORITY, void *, HSAuint64, HsaEvent *) {
  gemstone::fault::raise();
}
HSAKMT_STATUS gemstone_fault_hsaKmtWaitOnEvent(HsaEvent *, HSAuint32) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtWaitOnEvent"));
HSAKMT_STATUS gemstone_fault_hsaKmtWaitOnEvent(HsaEvent *, HSAuint32) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtWaitOnEvent_Ext(HsaEvent *, HSAuint32,
                                                   uint64_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsaKmtWaitOnEvent_Ext"));
HSAKMT_STATUS gemstone_fault_hsaKmtWaitOnEvent_Ext(HsaEvent *, HSAuint32, uint64_t *) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtWaitOnMultipleEvents(HsaEvent **, HSAuint32, bool,
                                                        HSAuint32) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                              "hsaKmtWaitOnMultipleEvents"));
HSAKMT_STATUS gemstone_fault_hsaKmtWaitOnMultipleEvents(HsaEvent **, HSAuint32, bool, HSAuint32) { gemstone::fault::raise(); }
HSAKMT_STATUS gemstone_fault_hsaKmtWaitOnMultipleEvents_Ext(HsaEvent **, HSAuint32, bool, HSAuint32,
                                                            uint64_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                   "hsaKmtWaitOnMultipleEvents_Ext"));
HSAKMT_STATUS gemstone_fault_hsaKmtWaitOnMultipleEvents_Ext(HsaEvent **, HSAuint32, bool, HSAuint32, uint64_t *) {
  gemstone::fault::raise();
}
}
