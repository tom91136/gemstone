/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#pragma once

#include "gemstone_hsakmt_impl_names.h"
#include <gemstone/export.h>

extern "C" {
HSAKMT_STATUS gemstone_boundary_hsaKmtAcquireSystemProperties(HsaSystemProperties *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtAcquireSystemProperties")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtAllocMemory(HSAuint32, HSAuint64, HsaMemFlags, void **) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtAllocMemory")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtAllocMemoryAlign(HSAuint32, HSAuint64, HSAuint64, HsaMemFlags, void **) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtAllocMemoryAlign")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtAvailableMemory(HSAuint32, HSAuint64 *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtAvailableMemory")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtCloseKFD() noexcept __asm__(GEMSTONE_ASM_LABEL("hsaKmtCloseKFD")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtCreateEvent(HsaEventDescriptor *, bool, bool, HsaEvent **) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtCreateEvent")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtCreateQueue(HSAuint32, HSA_QUEUE_TYPE, HSAuint32, HSA_QUEUE_PRIORITY, void *, HSAuint64, HsaEvent *,
                                                  HsaQueueResource *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtCreateQueue")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtCreateQueueExt(HSAuint32, HSA_QUEUE_TYPE, HSAuint32, HSA_QUEUE_PRIORITY, HSAuint32, void *, HSAuint64,
                                                     HsaEvent *, HsaQueueResource *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtCreateQueueExt")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtDeregisterMemory(void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtDeregisterMemory")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtDestroyEvent(HsaEvent *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtDestroyEvent")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtDestroyQueue(HSA_QUEUEID) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtDestroyQueue")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtFreeMemory(void *, HSAuint64) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtFreeMemory")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtGetAMDGPUDeviceHandle(HSAuint32, HsaAMDGPUDeviceHandle *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtGetAMDGPUDeviceHandle")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtGetClockCounters(HSAuint32, HsaClockCounters *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtGetClockCounters")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtGetNodeCacheProperties(HSAuint32, HSAuint32, HSAuint32, HsaCacheProperties *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtGetNodeCacheProperties")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtGetNodeIoLinkProperties(HSAuint32, HSAuint32, HsaIoLinkProperties *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtGetNodeIoLinkProperties")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtGetNodeMemoryProperties(HSAuint32, HSAuint32, HsaMemoryProperties *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtGetNodeMemoryProperties")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtGetNodeProperties(HSAuint32, HsaNodeProperties *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtGetNodeProperties")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtGetQueueInfo(HSA_QUEUEID, HsaQueueInfo *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtGetQueueInfo")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtGetRuntimeCapabilities(HSAuint32 *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtGetRuntimeCapabilities")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtGetTileConfig(HSAuint32, HsaGpuTileConfig *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtGetTileConfig")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtGetVersion(HsaVersionInfo *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtGetVersion")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtGetXNACKMode(HSAint32 *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtGetXNACKMode")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtMapMemoryToGPU(void *, HSAuint64, HSAuint64 *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtMapMemoryToGPU")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtMapMemoryToGPUNodes(void *, HSAuint64, HSAuint64 *, HsaMemMapFlags, HSAuint64, HSAuint32 *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtMapMemoryToGPUNodes")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtModelEnabled(bool *) noexcept __asm__(GEMSTONE_ASM_LABEL("hsaKmtModelEnabled")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtOpenKFD() noexcept __asm__(GEMSTONE_ASM_LABEL("hsaKmtOpenKFD")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtQueryEventState(HsaEvent *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtQueryEventState")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtQueryPointerInfo(const void *, HsaPointerInfo *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtQueryPointerInfo")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtRegisterMemory(void *, HSAuint64) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtRegisterMemory")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtRegisterMemoryToNodes(void *, HSAuint64, HSAuint64, HSAuint32 *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtRegisterMemoryToNodes")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtRegisterMemoryWithFlags(void *, HSAuint64, HsaMemFlags) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtRegisterMemoryWithFlags")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtReleaseSystemProperties() noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtReleaseSystemProperties")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtResetEvent(HsaEvent *) noexcept __asm__(GEMSTONE_ASM_LABEL("hsaKmtResetEvent")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtRuntimeDisable() noexcept __asm__(GEMSTONE_ASM_LABEL("hsaKmtRuntimeDisable")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtRuntimeEnable(void *, bool) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtRuntimeEnable")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtSVMSetAttr(void *, HSAuint64, unsigned int, HSA_SVM_ATTRIBUTE *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtSVMSetAttr")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtSetEvent(HsaEvent *) noexcept __asm__(GEMSTONE_ASM_LABEL("hsaKmtSetEvent")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtSetMemoryPolicy(HSAuint32, HSAuint32, HSAuint32, void *, HSAuint64) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtSetMemoryPolicy")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtSetMemoryUserData(const void *, void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtSetMemoryUserData")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtSetQueueCUMask(HSA_QUEUEID, HSAuint32, HSAuint32 *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtSetQueueCUMask")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtSetTrapHandler(HSAuint32, void *, HSAuint64, void *, HSAuint64) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtSetTrapHandler")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtSetXNACKMode(HSAint32) noexcept __asm__(GEMSTONE_ASM_LABEL("hsaKmtSetXNACKMode")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtUnmapMemoryToGPU(void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtUnmapMemoryToGPU")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtUpdateQueue(HSA_QUEUEID, HSAuint32, HSA_QUEUE_PRIORITY, void *, HSAuint64, HsaEvent *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtUpdateQueue")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtWaitOnEvent(HsaEvent *, HSAuint32) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtWaitOnEvent")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtWaitOnEvent_Ext(HsaEvent *, HSAuint32, uint64_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtWaitOnEvent_Ext")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtWaitOnMultipleEvents(HsaEvent **, HSAuint32, bool, HSAuint32) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtWaitOnMultipleEvents")) GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtWaitOnMultipleEvents_Ext(HsaEvent **, HSAuint32, bool, HSAuint32, uint64_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsaKmtWaitOnMultipleEvents_Ext")) GEMSTONE_PUBLIC_API;
}
