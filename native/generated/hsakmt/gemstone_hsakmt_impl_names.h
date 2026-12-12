/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#pragma once

#include <hsakmt/hsakmt.h>

extern "C" {
HSAKMT_STATUS
hsaKmtAcquireSystemProperties(HsaSystemProperties *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtAcquireSystemProperties"));
HSAKMT_STATUS hsaKmtAllocMemory(HSAuint32, HSAuint64, HsaMemFlags, void **) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtAllocMemory"));
HSAKMT_STATUS hsaKmtAllocMemoryAlign(HSAuint32, HSAuint64, HSAuint64, HsaMemFlags,
                                     void **) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtAllocMemoryAlign"));
HSAKMT_STATUS hsaKmtAvailableMemory(HSAuint32, HSAuint64 *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtAvailableMemory"));
HSAKMT_STATUS hsaKmtCloseKFD() __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtCloseKFD"));
HSAKMT_STATUS hsaKmtCreateEvent(HsaEventDescriptor *, bool, bool,
                                HsaEvent **) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtCreateEvent"));
HSAKMT_STATUS hsaKmtCreateQueue(HSAuint32, HSA_QUEUE_TYPE, HSAuint32, HSA_QUEUE_PRIORITY, void *, HSAuint64, HsaEvent *,
                                HsaQueueResource *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtCreateQueue"));
HSAKMT_STATUS hsaKmtCreateQueueExt(HSAuint32, HSA_QUEUE_TYPE, HSAuint32, HSA_QUEUE_PRIORITY, HSAuint32, void *, HSAuint64, HsaEvent *,
                                   HsaQueueResource *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtCreateQueueExt"));
HSAKMT_STATUS hsaKmtDeregisterMemory(void *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtDeregisterMemory"));
HSAKMT_STATUS hsaKmtDestroyEvent(HsaEvent *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtDestroyEvent"));
HSAKMT_STATUS hsaKmtDestroyQueue(HSA_QUEUEID) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtDestroyQueue"));
HSAKMT_STATUS hsaKmtFreeMemory(void *, HSAuint64) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtFreeMemory"));
HSAKMT_STATUS hsaKmtGetAMDGPUDeviceHandle(HSAuint32,
                                          HsaAMDGPUDeviceHandle *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtGetAMDGPUDeviceHandle"));
HSAKMT_STATUS hsaKmtGetClockCounters(HSAuint32, HsaClockCounters *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtGetClockCounters"));
HSAKMT_STATUS hsaKmtGetNodeCacheProperties(HSAuint32, HSAuint32, HSAuint32,
                                           HsaCacheProperties *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtGetNodeCacheProperties"));
HSAKMT_STATUS
hsaKmtGetNodeIoLinkProperties(HSAuint32, HSAuint32,
                              HsaIoLinkProperties *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtGetNodeIoLinkProperties"));
HSAKMT_STATUS
hsaKmtGetNodeMemoryProperties(HSAuint32, HSAuint32,
                              HsaMemoryProperties *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtGetNodeMemoryProperties"));
HSAKMT_STATUS hsaKmtGetNodeProperties(HSAuint32, HsaNodeProperties *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtGetNodeProperties"));
HSAKMT_STATUS hsaKmtGetQueueInfo(HSA_QUEUEID, HsaQueueInfo *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtGetQueueInfo"));
HSAKMT_STATUS hsaKmtGetRuntimeCapabilities(HSAuint32 *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtGetRuntimeCapabilities"));
HSAKMT_STATUS hsaKmtGetTileConfig(HSAuint32, HsaGpuTileConfig *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtGetTileConfig"));
HSAKMT_STATUS hsaKmtGetVersion(HsaVersionInfo *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtGetVersion"));
HSAKMT_STATUS hsaKmtGetXNACKMode(HSAint32 *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtGetXNACKMode"));
HSAKMT_STATUS hsaKmtMapMemoryToGPU(void *, HSAuint64, HSAuint64 *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtMapMemoryToGPU"));
HSAKMT_STATUS hsaKmtMapMemoryToGPUNodes(void *, HSAuint64, HSAuint64 *, HsaMemMapFlags, HSAuint64,
                                        HSAuint32 *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtMapMemoryToGPUNodes"));
HSAKMT_STATUS hsaKmtModelEnabled(bool *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtModelEnabled"));
HSAKMT_STATUS hsaKmtOpenKFD() __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtOpenKFD"));
HSAKMT_STATUS hsaKmtQueryEventState(HsaEvent *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtQueryEventState"));
HSAKMT_STATUS hsaKmtQueryPointerInfo(const void *, HsaPointerInfo *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtQueryPointerInfo"));
HSAKMT_STATUS hsaKmtRegisterMemory(void *, HSAuint64) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtRegisterMemory"));
HSAKMT_STATUS hsaKmtRegisterMemoryToNodes(void *, HSAuint64, HSAuint64,
                                          HSAuint32 *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtRegisterMemoryToNodes"));
HSAKMT_STATUS hsaKmtRegisterMemoryWithFlags(void *, HSAuint64,
                                            HsaMemFlags) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtRegisterMemoryWithFlags"));
HSAKMT_STATUS hsaKmtReleaseSystemProperties() __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtReleaseSystemProperties"));
HSAKMT_STATUS hsaKmtResetEvent(HsaEvent *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtResetEvent"));
HSAKMT_STATUS hsaKmtRuntimeDisable() __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtRuntimeDisable"));
HSAKMT_STATUS hsaKmtRuntimeEnable(void *, bool) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtRuntimeEnable"));
HSAKMT_STATUS hsaKmtSVMSetAttr(void *, HSAuint64, unsigned int,
                               HSA_SVM_ATTRIBUTE *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtSVMSetAttr"));
HSAKMT_STATUS hsaKmtSetEvent(HsaEvent *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtSetEvent"));
HSAKMT_STATUS hsaKmtSetMemoryPolicy(HSAuint32, HSAuint32, HSAuint32, void *,
                                    HSAuint64) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtSetMemoryPolicy"));
HSAKMT_STATUS hsaKmtSetMemoryUserData(const void *, void *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtSetMemoryUserData"));
HSAKMT_STATUS hsaKmtSetQueueCUMask(HSA_QUEUEID, HSAuint32, HSAuint32 *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtSetQueueCUMask"));
HSAKMT_STATUS hsaKmtSetTrapHandler(HSAuint32, void *, HSAuint64, void *,
                                   HSAuint64) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtSetTrapHandler"));
HSAKMT_STATUS hsaKmtSetXNACKMode(HSAint32) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtSetXNACKMode"));
HSAKMT_STATUS hsaKmtUnmapMemoryToGPU(void *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtUnmapMemoryToGPU"));
HSAKMT_STATUS hsaKmtUpdateQueue(HSA_QUEUEID, HSAuint32, HSA_QUEUE_PRIORITY, void *, HSAuint64,
                                HsaEvent *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtUpdateQueue"));
HSAKMT_STATUS hsaKmtWaitOnEvent(HsaEvent *, HSAuint32) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtWaitOnEvent"));
HSAKMT_STATUS hsaKmtWaitOnEvent_Ext(HsaEvent *, HSAuint32, uint64_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtWaitOnEvent_Ext"));
HSAKMT_STATUS hsaKmtWaitOnMultipleEvents(HsaEvent **, HSAuint32, bool,
                                         HSAuint32) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtWaitOnMultipleEvents"));
HSAKMT_STATUS hsaKmtWaitOnMultipleEvents_Ext(HsaEvent **, HSAuint32, bool, HSAuint32,
                                             uint64_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_hsaKmtWaitOnMultipleEvents_Ext"));
}
