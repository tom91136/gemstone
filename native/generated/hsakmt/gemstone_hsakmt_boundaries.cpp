/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#include <gemstone/boundary.hpp>

#include "gemstone_hsakmt_boundaries.h"

extern "C" {
HSAKMT_STATUS gemstone_boundary_hsaKmtAcquireSystemProperties(HsaSystemProperties * p0) noexcept {
  try { return hsaKmtAcquireSystemProperties(p0); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtAllocMemory(HSAuint32 p0, HSAuint64 p1, HsaMemFlags p2, void ** p3) noexcept {
  try { return hsaKmtAllocMemory(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtAllocMemoryAlign(HSAuint32 p0, HSAuint64 p1, HSAuint64 p2, HsaMemFlags p3, void ** p4) noexcept {
  try { return hsaKmtAllocMemoryAlign(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtAvailableMemory(HSAuint32 p0, HSAuint64 * p1) noexcept {
  try { return hsaKmtAvailableMemory(p0, p1); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtCloseKFD() noexcept {
  try { return hsaKmtCloseKFD(); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtCreateEvent(HsaEventDescriptor * p0, bool p1, bool p2, HsaEvent ** p3) noexcept {
  try { return hsaKmtCreateEvent(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtCreateQueue(HSAuint32 p0, HSA_QUEUE_TYPE p1, HSAuint32 p2, HSA_QUEUE_PRIORITY p3, void * p4, HSAuint64 p5, HsaEvent * p6, HsaQueueResource * p7) noexcept {
  try { return hsaKmtCreateQueue(p0, p1, p2, p3, p4, p5, p6, p7); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtCreateQueueExt(HSAuint32 p0, HSA_QUEUE_TYPE p1, HSAuint32 p2, HSA_QUEUE_PRIORITY p3, HSAuint32 p4, void * p5, HSAuint64 p6, HsaEvent * p7, HsaQueueResource * p8) noexcept {
  try { return hsaKmtCreateQueueExt(p0, p1, p2, p3, p4, p5, p6, p7, p8); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtDeregisterMemory(void * p0) noexcept {
  try { return hsaKmtDeregisterMemory(p0); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtDestroyEvent(HsaEvent * p0) noexcept {
  try { return hsaKmtDestroyEvent(p0); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtDestroyQueue(HSA_QUEUEID p0) noexcept {
  try { return hsaKmtDestroyQueue(p0); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtFreeMemory(void * p0, HSAuint64 p1) noexcept {
  try { return hsaKmtFreeMemory(p0, p1); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtGetAMDGPUDeviceHandle(HSAuint32 p0, HsaAMDGPUDeviceHandle * p1) noexcept {
  try { return hsaKmtGetAMDGPUDeviceHandle(p0, p1); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtGetClockCounters(HSAuint32 p0, HsaClockCounters * p1) noexcept {
  try { return hsaKmtGetClockCounters(p0, p1); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtGetNodeCacheProperties(HSAuint32 p0, HSAuint32 p1, HSAuint32 p2, HsaCacheProperties * p3) noexcept {
  try { return hsaKmtGetNodeCacheProperties(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtGetNodeIoLinkProperties(HSAuint32 p0, HSAuint32 p1, HsaIoLinkProperties * p2) noexcept {
  try { return hsaKmtGetNodeIoLinkProperties(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtGetNodeMemoryProperties(HSAuint32 p0, HSAuint32 p1, HsaMemoryProperties * p2) noexcept {
  try { return hsaKmtGetNodeMemoryProperties(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtGetNodeProperties(HSAuint32 p0, HsaNodeProperties * p1) noexcept {
  try { return hsaKmtGetNodeProperties(p0, p1); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtGetQueueInfo(HSA_QUEUEID p0, HsaQueueInfo * p1) noexcept {
  try { return hsaKmtGetQueueInfo(p0, p1); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtGetRuntimeCapabilities(HSAuint32 * p0) noexcept {
  try { return hsaKmtGetRuntimeCapabilities(p0); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtGetTileConfig(HSAuint32 p0, HsaGpuTileConfig * p1) noexcept {
  try { return hsaKmtGetTileConfig(p0, p1); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtGetVersion(HsaVersionInfo * p0) noexcept {
  try { return hsaKmtGetVersion(p0); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtGetXNACKMode(HSAint32 * p0) noexcept {
  try { return hsaKmtGetXNACKMode(p0); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtMapMemoryToGPU(void * p0, HSAuint64 p1, HSAuint64 * p2) noexcept {
  try { return hsaKmtMapMemoryToGPU(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtMapMemoryToGPUNodes(void * p0, HSAuint64 p1, HSAuint64 * p2, HsaMemMapFlags p3, HSAuint64 p4, HSAuint32 * p5) noexcept {
  try { return hsaKmtMapMemoryToGPUNodes(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtModelEnabled(bool * p0) noexcept {
  try { return hsaKmtModelEnabled(p0); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtOpenKFD() noexcept {
  try { return hsaKmtOpenKFD(); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtQueryEventState(HsaEvent * p0) noexcept {
  try { return hsaKmtQueryEventState(p0); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtQueryPointerInfo(const void * p0, HsaPointerInfo * p1) noexcept {
  try { return hsaKmtQueryPointerInfo(p0, p1); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtRegisterMemory(void * p0, HSAuint64 p1) noexcept {
  try { return hsaKmtRegisterMemory(p0, p1); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtRegisterMemoryToNodes(void * p0, HSAuint64 p1, HSAuint64 p2, HSAuint32 * p3) noexcept {
  try { return hsaKmtRegisterMemoryToNodes(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtRegisterMemoryWithFlags(void * p0, HSAuint64 p1, HsaMemFlags p2) noexcept {
  try { return hsaKmtRegisterMemoryWithFlags(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtReleaseSystemProperties() noexcept {
  try { return hsaKmtReleaseSystemProperties(); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtResetEvent(HsaEvent * p0) noexcept {
  try { return hsaKmtResetEvent(p0); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtRuntimeDisable() noexcept {
  try { return hsaKmtRuntimeDisable(); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtRuntimeEnable(void * p0, bool p1) noexcept {
  try { return hsaKmtRuntimeEnable(p0, p1); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtSVMSetAttr(void * p0, HSAuint64 p1, unsigned int p2, HSA_SVM_ATTRIBUTE * p3) noexcept {
  try { return hsaKmtSVMSetAttr(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtSetEvent(HsaEvent * p0) noexcept {
  try { return hsaKmtSetEvent(p0); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtSetMemoryPolicy(HSAuint32 p0, HSAuint32 p1, HSAuint32 p2, void * p3, HSAuint64 p4) noexcept {
  try { return hsaKmtSetMemoryPolicy(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtSetMemoryUserData(const void * p0, void * p1) noexcept {
  try { return hsaKmtSetMemoryUserData(p0, p1); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtSetQueueCUMask(HSA_QUEUEID p0, HSAuint32 p1, HSAuint32 * p2) noexcept {
  try { return hsaKmtSetQueueCUMask(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtSetTrapHandler(HSAuint32 p0, void * p1, HSAuint64 p2, void * p3, HSAuint64 p4) noexcept {
  try { return hsaKmtSetTrapHandler(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtSetXNACKMode(HSAint32 p0) noexcept {
  try { return hsaKmtSetXNACKMode(p0); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtUnmapMemoryToGPU(void * p0) noexcept {
  try { return hsaKmtUnmapMemoryToGPU(p0); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtUpdateQueue(HSA_QUEUEID p0, HSAuint32 p1, HSA_QUEUE_PRIORITY p2, void * p3, HSAuint64 p4, HsaEvent * p5) noexcept {
  try { return hsaKmtUpdateQueue(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtWaitOnEvent(HsaEvent * p0, HSAuint32 p1) noexcept {
  try { return hsaKmtWaitOnEvent(p0, p1); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtWaitOnEvent_Ext(HsaEvent * p0, HSAuint32 p1, uint64_t * p2) noexcept {
  try { return hsaKmtWaitOnEvent_Ext(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtWaitOnMultipleEvents(HsaEvent ** p0, HSAuint32 p1, bool p2, HSAuint32 p3) noexcept {
  try { return hsaKmtWaitOnMultipleEvents(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}

HSAKMT_STATUS gemstone_boundary_hsaKmtWaitOnMultipleEvents_Ext(HsaEvent ** p0, HSAuint32 p1, bool p2, HSAuint32 p3, uint64_t * p4) noexcept {
  try { return hsaKmtWaitOnMultipleEvents_Ext(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<HSAKMT_STATUS>(HSAKMT_STATUS_NO_MEMORY, HSAKMT_STATUS_ERROR); }
}




}
