/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#pragma once

#include <gemstone/export.h>

#include "gemstone_hsakmt_impl_names.h"

extern "C" {
HSAKMT_STATUS gemstone_boundary_hsaKmtAcquireSystemProperties(HsaSystemProperties *) noexcept __asm__("hsaKmtAcquireSystemProperties") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtAllocMemory(HSAuint32, HSAuint64, HsaMemFlags, void **) noexcept __asm__("hsaKmtAllocMemory") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtAllocMemoryAlign(HSAuint32, HSAuint64, HSAuint64, HsaMemFlags, void **) noexcept __asm__("hsaKmtAllocMemoryAlign") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtAvailableMemory(HSAuint32, HSAuint64 *) noexcept __asm__("hsaKmtAvailableMemory") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtCloseKFD() noexcept __asm__("hsaKmtCloseKFD") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtCreateEvent(HsaEventDescriptor *, bool, bool, HsaEvent **) noexcept __asm__("hsaKmtCreateEvent") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtCreateQueue(HSAuint32, HSA_QUEUE_TYPE, HSAuint32, HSA_QUEUE_PRIORITY, void *, HSAuint64, HsaEvent *, HsaQueueResource *) noexcept __asm__("hsaKmtCreateQueue") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtCreateQueueExt(HSAuint32, HSA_QUEUE_TYPE, HSAuint32, HSA_QUEUE_PRIORITY, HSAuint32, void *, HSAuint64, HsaEvent *, HsaQueueResource *) noexcept __asm__("hsaKmtCreateQueueExt") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtDeregisterMemory(void *) noexcept __asm__("hsaKmtDeregisterMemory") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtDestroyEvent(HsaEvent *) noexcept __asm__("hsaKmtDestroyEvent") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtDestroyQueue(HSA_QUEUEID) noexcept __asm__("hsaKmtDestroyQueue") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtFreeMemory(void *, HSAuint64) noexcept __asm__("hsaKmtFreeMemory") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtGetAMDGPUDeviceHandle(HSAuint32, HsaAMDGPUDeviceHandle *) noexcept __asm__("hsaKmtGetAMDGPUDeviceHandle") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtGetClockCounters(HSAuint32, HsaClockCounters *) noexcept __asm__("hsaKmtGetClockCounters") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtGetNodeCacheProperties(HSAuint32, HSAuint32, HSAuint32, HsaCacheProperties *) noexcept __asm__("hsaKmtGetNodeCacheProperties") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtGetNodeIoLinkProperties(HSAuint32, HSAuint32, HsaIoLinkProperties *) noexcept __asm__("hsaKmtGetNodeIoLinkProperties") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtGetNodeMemoryProperties(HSAuint32, HSAuint32, HsaMemoryProperties *) noexcept __asm__("hsaKmtGetNodeMemoryProperties") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtGetNodeProperties(HSAuint32, HsaNodeProperties *) noexcept __asm__("hsaKmtGetNodeProperties") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtGetQueueInfo(HSA_QUEUEID, HsaQueueInfo *) noexcept __asm__("hsaKmtGetQueueInfo") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtGetRuntimeCapabilities(HSAuint32 *) noexcept __asm__("hsaKmtGetRuntimeCapabilities") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtGetTileConfig(HSAuint32, HsaGpuTileConfig *) noexcept __asm__("hsaKmtGetTileConfig") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtGetVersion(HsaVersionInfo *) noexcept __asm__("hsaKmtGetVersion") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtGetXNACKMode(HSAint32 *) noexcept __asm__("hsaKmtGetXNACKMode") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtMapMemoryToGPU(void *, HSAuint64, HSAuint64 *) noexcept __asm__("hsaKmtMapMemoryToGPU") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtMapMemoryToGPUNodes(void *, HSAuint64, HSAuint64 *, HsaMemMapFlags, HSAuint64, HSAuint32 *) noexcept __asm__("hsaKmtMapMemoryToGPUNodes") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtModelEnabled(bool *) noexcept __asm__("hsaKmtModelEnabled") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtOpenKFD() noexcept __asm__("hsaKmtOpenKFD") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtQueryEventState(HsaEvent *) noexcept __asm__("hsaKmtQueryEventState") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtQueryPointerInfo(const void *, HsaPointerInfo *) noexcept __asm__("hsaKmtQueryPointerInfo") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtRegisterMemory(void *, HSAuint64) noexcept __asm__("hsaKmtRegisterMemory") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtRegisterMemoryToNodes(void *, HSAuint64, HSAuint64, HSAuint32 *) noexcept __asm__("hsaKmtRegisterMemoryToNodes") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtRegisterMemoryWithFlags(void *, HSAuint64, HsaMemFlags) noexcept __asm__("hsaKmtRegisterMemoryWithFlags") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtReleaseSystemProperties() noexcept __asm__("hsaKmtReleaseSystemProperties") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtResetEvent(HsaEvent *) noexcept __asm__("hsaKmtResetEvent") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtRuntimeDisable() noexcept __asm__("hsaKmtRuntimeDisable") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtRuntimeEnable(void *, bool) noexcept __asm__("hsaKmtRuntimeEnable") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtSVMSetAttr(void *, HSAuint64, unsigned int, HSA_SVM_ATTRIBUTE *) noexcept __asm__("hsaKmtSVMSetAttr") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtSetEvent(HsaEvent *) noexcept __asm__("hsaKmtSetEvent") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtSetMemoryPolicy(HSAuint32, HSAuint32, HSAuint32, void *, HSAuint64) noexcept __asm__("hsaKmtSetMemoryPolicy") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtSetMemoryUserData(const void *, void *) noexcept __asm__("hsaKmtSetMemoryUserData") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtSetQueueCUMask(HSA_QUEUEID, HSAuint32, HSAuint32 *) noexcept __asm__("hsaKmtSetQueueCUMask") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtSetTrapHandler(HSAuint32, void *, HSAuint64, void *, HSAuint64) noexcept __asm__("hsaKmtSetTrapHandler") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtSetXNACKMode(HSAint32) noexcept __asm__("hsaKmtSetXNACKMode") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtUnmapMemoryToGPU(void *) noexcept __asm__("hsaKmtUnmapMemoryToGPU") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtUpdateQueue(HSA_QUEUEID, HSAuint32, HSA_QUEUE_PRIORITY, void *, HSAuint64, HsaEvent *) noexcept __asm__("hsaKmtUpdateQueue") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtWaitOnEvent(HsaEvent *, HSAuint32) noexcept __asm__("hsaKmtWaitOnEvent") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtWaitOnEvent_Ext(HsaEvent *, HSAuint32, uint64_t *) noexcept __asm__("hsaKmtWaitOnEvent_Ext") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtWaitOnMultipleEvents(HsaEvent **, HSAuint32, bool, HSAuint32) noexcept __asm__("hsaKmtWaitOnMultipleEvents") GEMSTONE_PUBLIC_API;
HSAKMT_STATUS gemstone_boundary_hsaKmtWaitOnMultipleEvents_Ext(HsaEvent **, HSAuint32, bool, HSAuint32, uint64_t *) noexcept __asm__("hsaKmtWaitOnMultipleEvents_Ext") GEMSTONE_PUBLIC_API;
}
