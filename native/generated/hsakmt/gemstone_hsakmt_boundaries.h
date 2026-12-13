/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#pragma once

#include <gemstone/export.h>

#include "gemstone_hsakmt_impl_names.h"

extern "C" {
HSAKMT_STATUS gemstone_boundary_hsaKmtAcquireSystemProperties(HsaSystemProperties *) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtAcquireSystemProperties") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtAllocMemory(HSAuint32, HSAuint64, HsaMemFlags, void **) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtAllocMemory") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtAllocMemoryAlign(HSAuint32, HSAuint64, HSAuint64, HsaMemFlags, void **) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtAllocMemoryAlign") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtAvailableMemory(HSAuint32, HSAuint64 *) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtAvailableMemory") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtCloseKFD() noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtCloseKFD") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtCreateEvent(HsaEventDescriptor *, bool, bool, HsaEvent **) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtCreateEvent") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtCreateQueue(HSAuint32, HSA_QUEUE_TYPE, HSAuint32, HSA_QUEUE_PRIORITY, void *, HSAuint64, HsaEvent *, HsaQueueResource *) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtCreateQueue") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtCreateQueueExt(HSAuint32, HSA_QUEUE_TYPE, HSAuint32, HSA_QUEUE_PRIORITY, HSAuint32, void *, HSAuint64, HsaEvent *, HsaQueueResource *) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtCreateQueueExt") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtDeregisterMemory(void *) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtDeregisterMemory") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtDestroyEvent(HsaEvent *) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtDestroyEvent") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtDestroyQueue(HSA_QUEUEID) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtDestroyQueue") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtFreeMemory(void *, HSAuint64) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtFreeMemory") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtGetAMDGPUDeviceHandle(HSAuint32, HsaAMDGPUDeviceHandle *) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtGetAMDGPUDeviceHandle") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtGetClockCounters(HSAuint32, HsaClockCounters *) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtGetClockCounters") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtGetNodeCacheProperties(HSAuint32, HSAuint32, HSAuint32, HsaCacheProperties *) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtGetNodeCacheProperties") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtGetNodeIoLinkProperties(HSAuint32, HSAuint32, HsaIoLinkProperties *) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtGetNodeIoLinkProperties") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtGetNodeMemoryProperties(HSAuint32, HSAuint32, HsaMemoryProperties *) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtGetNodeMemoryProperties") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtGetNodeProperties(HSAuint32, HsaNodeProperties *) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtGetNodeProperties") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtGetQueueInfo(HSA_QUEUEID, HsaQueueInfo *) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtGetQueueInfo") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtGetRuntimeCapabilities(HSAuint32 *) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtGetRuntimeCapabilities") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtGetTileConfig(HSAuint32, HsaGpuTileConfig *) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtGetTileConfig") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtGetVersion(HsaVersionInfo *) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtGetVersion") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtGetXNACKMode(HSAint32 *) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtGetXNACKMode") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtMapMemoryToGPU(void *, HSAuint64, HSAuint64 *) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtMapMemoryToGPU") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtMapMemoryToGPUNodes(void *, HSAuint64, HSAuint64 *, HsaMemMapFlags, HSAuint64, HSAuint32 *) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtMapMemoryToGPUNodes") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtModelEnabled(bool *) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtModelEnabled") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtOpenKFD() noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtOpenKFD") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtQueryEventState(HsaEvent *) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtQueryEventState") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtQueryPointerInfo(const void *, HsaPointerInfo *) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtQueryPointerInfo") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtRegisterMemory(void *, HSAuint64) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtRegisterMemory") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtRegisterMemoryToNodes(void *, HSAuint64, HSAuint64, HSAuint32 *) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtRegisterMemoryToNodes") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtRegisterMemoryWithFlags(void *, HSAuint64, HsaMemFlags) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtRegisterMemoryWithFlags") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtReleaseSystemProperties() noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtReleaseSystemProperties") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtResetEvent(HsaEvent *) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtResetEvent") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtRuntimeDisable() noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtRuntimeDisable") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtRuntimeEnable(void *, bool) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtRuntimeEnable") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtSVMSetAttr(void *, HSAuint64, unsigned int, HSA_SVM_ATTRIBUTE *) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtSVMSetAttr") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtSetEvent(HsaEvent *) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtSetEvent") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtSetMemoryPolicy(HSAuint32, HSAuint32, HSAuint32, void *, HSAuint64) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtSetMemoryPolicy") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtSetMemoryUserData(const void *, void *) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtSetMemoryUserData") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtSetQueueCUMask(HSA_QUEUEID, HSAuint32, HSAuint32 *) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtSetQueueCUMask") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtSetTrapHandler(HSAuint32, void *, HSAuint64, void *, HSAuint64) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtSetTrapHandler") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtSetXNACKMode(HSAint32) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtSetXNACKMode") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtUnmapMemoryToGPU(void *) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtUnmapMemoryToGPU") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtUpdateQueue(HSA_QUEUEID, HSAuint32, HSA_QUEUE_PRIORITY, void *, HSAuint64, HsaEvent *) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtUpdateQueue") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtWaitOnEvent(HsaEvent *, HSAuint32) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtWaitOnEvent") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtWaitOnEvent_Ext(HsaEvent *, HSAuint32, uint64_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtWaitOnEvent_Ext") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtWaitOnMultipleEvents(HsaEvent **, HSAuint32, bool, HSAuint32) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtWaitOnMultipleEvents") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtWaitOnMultipleEvents_Ext(HsaEvent **, HSAuint32, bool, HSAuint32, uint64_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "hsaKmtWaitOnMultipleEvents_Ext") GEMSTONE_PUBLIC_API;
}
