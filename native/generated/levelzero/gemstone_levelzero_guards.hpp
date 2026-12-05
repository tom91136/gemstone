/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#pragma once

#include <type_traits>

#include <gemstone/boundary.hpp>

#include "gemstone_levelzero_impl_names.h"

namespace gemstone::boundary {

template <auto Function> constexpr auto guarded() noexcept {
  return guardedFunction<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, Function>();
}

inline void guard(ze_command_list_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnCreate>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnCreateImmediate>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnDestroy>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnClose>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnReset>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnAppendWriteGlobalTimestamp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnAppendBarrier>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnAppendMemoryRangesBarrier>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnAppendMemoryCopy>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnAppendMemoryFill>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnAppendMemoryCopyRegion>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnAppendMemoryCopyFromContext>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnAppendImageCopy>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnAppendImageCopyRegion>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnAppendImageCopyToMemory>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnAppendImageCopyFromMemory>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnAppendMemoryPrefetch>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnAppendMemAdvise>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnAppendSignalEvent>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnAppendWaitOnEvents>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnAppendEventReset>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnAppendQueryKernelTimestamps>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnAppendLaunchKernel>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnAppendLaunchCooperativeKernel>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnAppendLaunchKernelIndirect>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnAppendLaunchMultipleKernelsIndirect>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnAppendImageCopyToMemoryExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnAppendImageCopyFromMemoryExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnHostSynchronize>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnGetDeviceHandle>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnGetContextHandle>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnGetOrdinal>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnImmediateGetIndex>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnIsImmediate>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnAppendSignalExternalSemaphoreExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnAppendWaitExternalSemaphoreExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnAppendLaunchKernelWithParameters>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnAppendLaunchKernelWithArguments>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnAppendMemoryCopyWithParameters>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnAppendMemoryFillWithParameters>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnImmediateAppendCommandListsWithParameters>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnGetFlags>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnImmediateGetFlags>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnImmediateGetMode>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnImmediateGetPriority>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnBeginGraphCaptureExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnBeginCaptureIntoGraphExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnIsGraphCaptureEnabledExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnEndGraphCaptureExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnGetGraphExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnAppendGraphExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnAppendHostFunction>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnAppendSignalEventWithParameters>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_dditable_t::pfnAppendWaitOnEventsWithParameters>(table);
}

inline void guard(ze_command_list_exp_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_exp_dditable_t::pfnCreateCloneExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_exp_dditable_t::pfnImmediateAppendCommandListsExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_exp_dditable_t::pfnGetNextCommandIdExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_exp_dditable_t::pfnUpdateMutableCommandsExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_exp_dditable_t::pfnUpdateMutableCommandSignalEventExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_exp_dditable_t::pfnUpdateMutableCommandWaitEventsExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_exp_dditable_t::pfnGetNextCommandIdWithKernelsExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_exp_dditable_t::pfnUpdateMutableCommandKernelsExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_list_exp_dditable_t::pfnIsMutableExp>(table);
}

inline void guard(ze_command_queue_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_queue_dditable_t::pfnCreate>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_queue_dditable_t::pfnDestroy>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_queue_dditable_t::pfnExecuteCommandLists>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_queue_dditable_t::pfnSynchronize>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_queue_dditable_t::pfnGetOrdinal>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_queue_dditable_t::pfnGetIndex>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_queue_dditable_t::pfnGetFlags>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_queue_dditable_t::pfnGetMode>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_queue_dditable_t::pfnGetPriority>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_command_queue_dditable_t::pfnSetPriorityExt>(table);
}

inline void guard(ze_context_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_context_dditable_t::pfnCreate>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_context_dditable_t::pfnDestroy>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_context_dditable_t::pfnGetStatus>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_context_dditable_t::pfnSystemBarrier>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_context_dditable_t::pfnMakeMemoryResident>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_context_dditable_t::pfnEvictMemory>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_context_dditable_t::pfnMakeImageResident>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_context_dditable_t::pfnEvictImage>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_context_dditable_t::pfnCreateEx>(table);
}

inline void guard(ze_device_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_device_dditable_t::pfnGet>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_device_dditable_t::pfnGetSubDevices>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_device_dditable_t::pfnGetProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_device_dditable_t::pfnGetComputeProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_device_dditable_t::pfnGetModuleProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_device_dditable_t::pfnGetCommandQueueGroupProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_device_dditable_t::pfnGetMemoryProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_device_dditable_t::pfnGetMemoryAccessProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_device_dditable_t::pfnGetCacheProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_device_dditable_t::pfnGetImageProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_device_dditable_t::pfnGetExternalMemoryProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_device_dditable_t::pfnGetP2PProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_device_dditable_t::pfnCanAccessPeer>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_device_dditable_t::pfnGetStatus>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_device_dditable_t::pfnGetGlobalTimestamps>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_device_dditable_t::pfnReserveCacheExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_device_dditable_t::pfnSetCacheAdviceExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_device_dditable_t::pfnPciGetPropertiesExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_device_dditable_t::pfnGetRootDevice>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_device_dditable_t::pfnImportExternalSemaphoreExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_device_dditable_t::pfnReleaseExternalSemaphoreExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_device_dditable_t::pfnGetVectorWidthPropertiesExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_device_dditable_t::pfnSynchronize>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_device_dditable_t::pfnGetAggregatedCopyOffloadIncrementValue>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_device_dditable_t::pfnGetRuntimeRequirements>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_device_dditable_t::pfnGetRuntimeRequirementsKey>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_device_dditable_t::pfnValidateRuntimeRequirements>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_device_dditable_t::pfnGetCounterBasedEventMaxValue>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_device_dditable_t::pfnGetCompilerInfo>(table);
}

inline void guard(ze_device_exp_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_device_exp_dditable_t::pfnGetFabricVertexExp>(table);
}

inline void guard(ze_driver_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_driver_dditable_t::pfnGet>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_driver_dditable_t::pfnGetApiVersion>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_driver_dditable_t::pfnGetProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_driver_dditable_t::pfnGetIpcProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_driver_dditable_t::pfnGetExtensionProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_driver_dditable_t::pfnGetExtensionFunctionAddress>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_driver_dditable_t::pfnGetLastErrorDescription>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_driver_dditable_t::pfnRTASFormatCompatibilityCheckExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_driver_dditable_t::pfnGetDefaultContext>(table);
}

inline void guard(ze_driver_exp_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_driver_exp_dditable_t::pfnRTASFormatCompatibilityCheckExp>(table);
}

inline void guard(ze_event_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_event_dditable_t::pfnCreate>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_event_dditable_t::pfnDestroy>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_event_dditable_t::pfnHostSignal>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_event_dditable_t::pfnHostSynchronize>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_event_dditable_t::pfnQueryStatus>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_event_dditable_t::pfnHostReset>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_event_dditable_t::pfnQueryKernelTimestamp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_event_dditable_t::pfnQueryKernelTimestampsExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_event_dditable_t::pfnGetEventPool>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_event_dditable_t::pfnGetSignalScope>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_event_dditable_t::pfnGetWaitScope>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_event_dditable_t::pfnCounterBasedCreate>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_event_dditable_t::pfnCounterBasedGetIpcHandle>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_event_dditable_t::pfnCounterBasedOpenIpcHandle>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_event_dditable_t::pfnCounterBasedCloseIpcHandle>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_event_dditable_t::pfnCounterBasedGetDeviceAddress>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_event_dditable_t::pfnGetCounterBasedFlags>(table);
}

inline void guard(ze_event_exp_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_event_exp_dditable_t::pfnQueryTimestampsExp>(table);
}

inline void guard(ze_event_pool_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_event_pool_dditable_t::pfnCreate>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_event_pool_dditable_t::pfnDestroy>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_event_pool_dditable_t::pfnGetIpcHandle>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_event_pool_dditable_t::pfnOpenIpcHandle>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_event_pool_dditable_t::pfnCloseIpcHandle>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_event_pool_dditable_t::pfnPutIpcHandle>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_event_pool_dditable_t::pfnGetContextHandle>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_event_pool_dditable_t::pfnGetFlags>(table);
}

inline void guard(ze_executable_graph_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_executable_graph_dditable_t::pfnGetSourceGraphExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_executable_graph_dditable_t::pfnDestroyExt>(table);
}

inline void guard(ze_fabric_edge_exp_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_fabric_edge_exp_dditable_t::pfnGetExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_fabric_edge_exp_dditable_t::pfnGetVerticesExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_fabric_edge_exp_dditable_t::pfnGetPropertiesExp>(table);
}

inline void guard(ze_fabric_vertex_exp_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_fabric_vertex_exp_dditable_t::pfnGetExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_fabric_vertex_exp_dditable_t::pfnGetSubVerticesExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_fabric_vertex_exp_dditable_t::pfnGetPropertiesExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_fabric_vertex_exp_dditable_t::pfnGetDeviceExp>(table);
}

inline void guard(ze_fence_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_fence_dditable_t::pfnCreate>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_fence_dditable_t::pfnDestroy>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_fence_dditable_t::pfnHostSynchronize>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_fence_dditable_t::pfnQueryStatus>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_fence_dditable_t::pfnReset>(table);
}

inline void guard(ze_global_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_global_dditable_t::pfnInit>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_global_dditable_t::pfnInitDrivers>(table);
}

inline void guard(ze_graph_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_graph_dditable_t::pfnCreateExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_graph_dditable_t::pfnGetPrimaryCommandListExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_graph_dditable_t::pfnSetDestructionCallbackExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_graph_dditable_t::pfnInstantiateExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_graph_dditable_t::pfnIsEmptyExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_graph_dditable_t::pfnDumpContentsExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_graph_dditable_t::pfnDestroyExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_graph_dditable_t::pfnPauseCaptureExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_graph_dditable_t::pfnResumeCaptureExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_graph_dditable_t::pfnGetIdExt>(table);
}

inline void guard(ze_image_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_image_dditable_t::pfnGetProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_image_dditable_t::pfnCreate>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_image_dditable_t::pfnDestroy>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_image_dditable_t::pfnGetAllocPropertiesExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_image_dditable_t::pfnViewCreateExt>(table);
}

inline void guard(ze_image_exp_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_image_exp_dditable_t::pfnGetMemoryPropertiesExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_image_exp_dditable_t::pfnViewCreateExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_image_exp_dditable_t::pfnGetDeviceOffsetExp>(table);
}

inline void guard(ze_kernel_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_kernel_dditable_t::pfnCreate>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_kernel_dditable_t::pfnDestroy>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_kernel_dditable_t::pfnSetCacheConfig>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_kernel_dditable_t::pfnSetGroupSize>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_kernel_dditable_t::pfnSuggestGroupSize>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_kernel_dditable_t::pfnSuggestMaxCooperativeGroupCount>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_kernel_dditable_t::pfnSetArgumentValue>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_kernel_dditable_t::pfnSetIndirectAccess>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_kernel_dditable_t::pfnGetIndirectAccess>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_kernel_dditable_t::pfnGetSourceAttributes>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_kernel_dditable_t::pfnGetProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_kernel_dditable_t::pfnGetName>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_kernel_dditable_t::pfnGetModuleHandle>(table);
}

inline void guard(ze_kernel_exp_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_kernel_exp_dditable_t::pfnSetGlobalOffsetExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_kernel_exp_dditable_t::pfnSchedulingHintExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_kernel_exp_dditable_t::pfnGetBinaryExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_kernel_exp_dditable_t::pfnGetAllocationPropertiesExp>(table);
}

inline void guard(ze_mem_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_mem_dditable_t::pfnAllocShared>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_mem_dditable_t::pfnAllocDevice>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_mem_dditable_t::pfnAllocHost>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_mem_dditable_t::pfnFree>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_mem_dditable_t::pfnGetAllocProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_mem_dditable_t::pfnGetAddressRange>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_mem_dditable_t::pfnGetIpcHandle>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_mem_dditable_t::pfnOpenIpcHandle>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_mem_dditable_t::pfnCloseIpcHandle>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_mem_dditable_t::pfnFreeExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_mem_dditable_t::pfnPutIpcHandle>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_mem_dditable_t::pfnGetPitchFor2dImage>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_mem_dditable_t::pfnGetIpcHandleWithProperties>(table);
}

inline void guard(ze_mem_exp_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_mem_exp_dditable_t::pfnGetIpcHandleFromFileDescriptorExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_mem_exp_dditable_t::pfnGetFileDescriptorFromIpcHandleExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_mem_exp_dditable_t::pfnSetAtomicAccessAttributeExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_mem_exp_dditable_t::pfnGetAtomicAccessAttributeExp>(table);
}

inline void guard(ze_module_build_log_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_module_build_log_dditable_t::pfnDestroy>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_module_build_log_dditable_t::pfnGetString>(table);
}

inline void guard(ze_module_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_module_dditable_t::pfnCreate>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_module_dditable_t::pfnDestroy>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_module_dditable_t::pfnDynamicLink>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_module_dditable_t::pfnGetNativeBinary>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_module_dditable_t::pfnGetGlobalPointer>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_module_dditable_t::pfnGetKernelNames>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_module_dditable_t::pfnGetProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_module_dditable_t::pfnGetFunctionPointer>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_module_dditable_t::pfnInspectLinkageExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_module_dditable_t::pfnGetDeviceHandle>(table);
}

inline void guard(ze_physical_mem_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_physical_mem_dditable_t::pfnCreate>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_physical_mem_dditable_t::pfnDestroy>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_physical_mem_dditable_t::pfnGetProperties>(table);
}

inline void guard(ze_rtas_builder_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_rtas_builder_dditable_t::pfnCreateExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_rtas_builder_dditable_t::pfnGetBuildPropertiesExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_rtas_builder_dditable_t::pfnBuildExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_rtas_builder_dditable_t::pfnCommandListAppendCopyExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_rtas_builder_dditable_t::pfnDestroyExt>(table);
}

inline void guard(ze_rtas_builder_exp_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_rtas_builder_exp_dditable_t::pfnCreateExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_rtas_builder_exp_dditable_t::pfnGetBuildPropertiesExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_rtas_builder_exp_dditable_t::pfnBuildExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_rtas_builder_exp_dditable_t::pfnDestroyExp>(table);
}

inline void guard(ze_rtas_parallel_operation_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_rtas_parallel_operation_dditable_t::pfnCreateExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_rtas_parallel_operation_dditable_t::pfnGetPropertiesExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_rtas_parallel_operation_dditable_t::pfnJoinExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_rtas_parallel_operation_dditable_t::pfnDestroyExt>(table);
}

inline void guard(ze_rtas_parallel_operation_exp_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_rtas_parallel_operation_exp_dditable_t::pfnCreateExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_rtas_parallel_operation_exp_dditable_t::pfnGetPropertiesExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_rtas_parallel_operation_exp_dditable_t::pfnJoinExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_rtas_parallel_operation_exp_dditable_t::pfnDestroyExp>(table);
}

inline void guard(ze_sampler_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_sampler_dditable_t::pfnCreate>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_sampler_dditable_t::pfnDestroy>(table);
}

inline void guard(ze_virtual_mem_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_virtual_mem_dditable_t::pfnReserve>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_virtual_mem_dditable_t::pfnFree>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_virtual_mem_dditable_t::pfnQueryPageSize>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_virtual_mem_dditable_t::pfnMap>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_virtual_mem_dditable_t::pfnUnmap>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_virtual_mem_dditable_t::pfnSetAccessAttribute>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &ze_virtual_mem_dditable_t::pfnGetAccessAttribute>(table);
}

inline void guard(zes_device_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnGetProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnGetState>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnReset>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnProcessesGetState>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnPciGetProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnPciGetState>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnPciGetBars>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnPciGetStats>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnEnumDiagnosticTestSuites>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnEnumEngineGroups>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnEventRegister>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnEnumFabricPorts>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnEnumFans>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnEnumFirmwares>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnEnumFrequencyDomains>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnEnumLeds>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnEnumMemoryModules>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnEnumPerformanceFactorDomains>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnEnumPowerDomains>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnGetCardPowerDomain>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnEnumPsus>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnEnumRasErrorSets>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnEnumSchedulers>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnEnumStandbyDomains>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnEnumTemperatureSensors>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnEccAvailable>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnEccConfigurable>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnGetEccState>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnSetEccState>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnGet>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnSetOverclockWaiver>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnGetOverclockDomains>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnGetOverclockControls>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnResetOverclockSettings>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnReadOverclockState>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnEnumOverclockDomains>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnResetExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnPciLinkSpeedUpdateExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnGetHealthStatusExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_dditable_t::pfnSetHealthStatusExt>(table);
}

inline void guard(zes_device_exp_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_exp_dditable_t::pfnGetSubDevicePropertiesExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_exp_dditable_t::pfnEnumActiveVFExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_device_exp_dditable_t::pfnEnumEnabledVFExp>(table);
}

inline void guard(zes_diagnostics_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_diagnostics_dditable_t::pfnGetProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_diagnostics_dditable_t::pfnGetTests>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_diagnostics_dditable_t::pfnRunTests>(table);
}

inline void guard(zes_driver_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_driver_dditable_t::pfnEventListen>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_driver_dditable_t::pfnEventListenEx>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_driver_dditable_t::pfnGet>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_driver_dditable_t::pfnGetExtensionProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_driver_dditable_t::pfnGetExtensionFunctionAddress>(table);
}

inline void guard(zes_driver_exp_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_driver_exp_dditable_t::pfnGetDeviceByUuidExp>(table);
}

inline void guard(zes_engine_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_engine_dditable_t::pfnGetProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_engine_dditable_t::pfnGetActivity>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_engine_dditable_t::pfnGetActivityExt>(table);
}

inline void guard(zes_fabric_port_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_fabric_port_dditable_t::pfnGetProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_fabric_port_dditable_t::pfnGetLinkType>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_fabric_port_dditable_t::pfnGetConfig>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_fabric_port_dditable_t::pfnSetConfig>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_fabric_port_dditable_t::pfnGetState>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_fabric_port_dditable_t::pfnGetThroughput>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_fabric_port_dditable_t::pfnGetFabricErrorCounters>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_fabric_port_dditable_t::pfnGetMultiPortThroughput>(table);
}

inline void guard(zes_fan_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_fan_dditable_t::pfnGetProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_fan_dditable_t::pfnGetConfig>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_fan_dditable_t::pfnSetDefaultMode>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_fan_dditable_t::pfnSetFixedSpeedMode>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_fan_dditable_t::pfnSetSpeedTableMode>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_fan_dditable_t::pfnGetState>(table);
}

inline void guard(zes_firmware_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_firmware_dditable_t::pfnGetProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_firmware_dditable_t::pfnFlash>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_firmware_dditable_t::pfnGetFlashProgress>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_firmware_dditable_t::pfnGetConsoleLogs>(table);
}

inline void guard(zes_firmware_exp_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_firmware_exp_dditable_t::pfnGetSecurityVersionExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_firmware_exp_dditable_t::pfnSetSecurityVersionExp>(table);
}

inline void guard(zes_frequency_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_frequency_dditable_t::pfnGetProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_frequency_dditable_t::pfnGetAvailableClocks>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_frequency_dditable_t::pfnGetRange>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_frequency_dditable_t::pfnSetRange>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_frequency_dditable_t::pfnGetState>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_frequency_dditable_t::pfnGetThrottleTime>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_frequency_dditable_t::pfnOcGetCapabilities>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_frequency_dditable_t::pfnOcGetFrequencyTarget>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_frequency_dditable_t::pfnOcSetFrequencyTarget>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_frequency_dditable_t::pfnOcGetVoltageTarget>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_frequency_dditable_t::pfnOcSetVoltageTarget>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_frequency_dditable_t::pfnOcSetMode>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_frequency_dditable_t::pfnOcGetMode>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_frequency_dditable_t::pfnOcGetIccMax>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_frequency_dditable_t::pfnOcSetIccMax>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_frequency_dditable_t::pfnOcGetTjMax>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_frequency_dditable_t::pfnOcSetTjMax>(table);
}

inline void guard(zes_global_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_global_dditable_t::pfnInit>(table);
}

inline void guard(zes_led_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_led_dditable_t::pfnGetProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_led_dditable_t::pfnGetState>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_led_dditable_t::pfnSetState>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_led_dditable_t::pfnSetColor>(table);
}

inline void guard(zes_memory_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_memory_dditable_t::pfnGetProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_memory_dditable_t::pfnGetState>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_memory_dditable_t::pfnGetBandwidth>(table);
}

inline void guard(zes_overclock_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_overclock_dditable_t::pfnGetDomainProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_overclock_dditable_t::pfnGetDomainVFProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_overclock_dditable_t::pfnGetDomainControlProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_overclock_dditable_t::pfnGetControlCurrentValue>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_overclock_dditable_t::pfnGetControlPendingValue>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_overclock_dditable_t::pfnSetControlUserValue>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_overclock_dditable_t::pfnGetControlState>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_overclock_dditable_t::pfnGetVFPointValues>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_overclock_dditable_t::pfnSetVFPointValues>(table);
}

inline void guard(zes_performance_factor_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_performance_factor_dditable_t::pfnGetProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_performance_factor_dditable_t::pfnGetConfig>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_performance_factor_dditable_t::pfnSetConfig>(table);
}

inline void guard(zes_power_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_power_dditable_t::pfnGetProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_power_dditable_t::pfnGetEnergyCounter>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_power_dditable_t::pfnGetLimits>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_power_dditable_t::pfnSetLimits>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_power_dditable_t::pfnGetEnergyThreshold>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_power_dditable_t::pfnSetEnergyThreshold>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_power_dditable_t::pfnGetLimitsExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_power_dditable_t::pfnSetLimitsExt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_power_dditable_t::pfnGetUsage>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_power_dditable_t::pfnGetLimitsExt2>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_power_dditable_t::pfnSetLimitsExt2>(table);
}

inline void guard(zes_psu_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_psu_dditable_t::pfnGetProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_psu_dditable_t::pfnGetState>(table);
}

inline void guard(zes_ras_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_ras_dditable_t::pfnGetProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_ras_dditable_t::pfnGetConfig>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_ras_dditable_t::pfnSetConfig>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_ras_dditable_t::pfnGetState>(table);
}

inline void guard(zes_ras_exp_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_ras_exp_dditable_t::pfnGetStateExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_ras_exp_dditable_t::pfnClearStateExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_ras_exp_dditable_t::pfnGetSupportedCategoriesExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_ras_exp_dditable_t::pfnGetStateExp2>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_ras_exp_dditable_t::pfnGetConfigExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_ras_exp_dditable_t::pfnSetConfigExp>(table);
}

inline void guard(zes_scheduler_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_scheduler_dditable_t::pfnGetProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_scheduler_dditable_t::pfnGetCurrentMode>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_scheduler_dditable_t::pfnGetTimeoutModeProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_scheduler_dditable_t::pfnGetTimesliceModeProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_scheduler_dditable_t::pfnSetTimeoutMode>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_scheduler_dditable_t::pfnSetTimesliceMode>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_scheduler_dditable_t::pfnSetExclusiveMode>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_scheduler_dditable_t::pfnSetComputeUnitDebugMode>(table);
}

inline void guard(zes_standby_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_standby_dditable_t::pfnGetProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_standby_dditable_t::pfnGetMode>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_standby_dditable_t::pfnSetMode>(table);
}

inline void guard(zes_temperature_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_temperature_dditable_t::pfnGetProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_temperature_dditable_t::pfnGetConfig>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_temperature_dditable_t::pfnSetConfig>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_temperature_dditable_t::pfnGetState>(table);
}

inline void guard(zes_vf_management_exp_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_vf_management_exp_dditable_t::pfnGetVFPropertiesExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_vf_management_exp_dditable_t::pfnGetVFMemoryUtilizationExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_vf_management_exp_dditable_t::pfnGetVFEngineUtilizationExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_vf_management_exp_dditable_t::pfnSetVFTelemetryModeExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_vf_management_exp_dditable_t::pfnSetVFTelemetrySamplingIntervalExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_vf_management_exp_dditable_t::pfnGetVFCapabilitiesExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_vf_management_exp_dditable_t::pfnGetVFMemoryUtilizationExp2>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_vf_management_exp_dditable_t::pfnGetVFEngineUtilizationExp2>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zes_vf_management_exp_dditable_t::pfnGetVFCapabilitiesExp2>(table);
}

inline void guard(zet_command_list_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_command_list_dditable_t::pfnAppendMetricStreamerMarker>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_command_list_dditable_t::pfnAppendMetricQueryBegin>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_command_list_dditable_t::pfnAppendMetricQueryEnd>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_command_list_dditable_t::pfnAppendMetricMemoryBarrier>(table);
}

inline void guard(zet_command_list_exp_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_command_list_exp_dditable_t::pfnAppendMarkerExp>(table);
}

inline void guard(zet_context_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_context_dditable_t::pfnActivateMetricGroups>(table);
}

inline void guard(zet_debug_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_debug_dditable_t::pfnAttach>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_debug_dditable_t::pfnDetach>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_debug_dditable_t::pfnReadEvent>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_debug_dditable_t::pfnAcknowledgeEvent>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_debug_dditable_t::pfnInterrupt>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_debug_dditable_t::pfnResume>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_debug_dditable_t::pfnReadMemory>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_debug_dditable_t::pfnWriteMemory>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_debug_dditable_t::pfnGetRegisterSetProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_debug_dditable_t::pfnReadRegisters>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_debug_dditable_t::pfnWriteRegisters>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_debug_dditable_t::pfnGetThreadRegisterSetProperties>(table);
}

inline void guard(zet_device_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_device_dditable_t::pfnGetDebugProperties>(table);
}

inline void guard(zet_device_exp_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_device_exp_dditable_t::pfnGetConcurrentMetricGroupsExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_device_exp_dditable_t::pfnCreateMetricGroupsFromMetricsExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_device_exp_dditable_t::pfnEnableMetricsExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_device_exp_dditable_t::pfnDisableMetricsExp>(table);
}

inline void guard(zet_kernel_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_kernel_dditable_t::pfnGetProfileInfo>(table);
}

inline void guard(zet_metric_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_dditable_t::pfnGet>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_dditable_t::pfnGetProperties>(table);
}

inline void guard(zet_metric_decoder_exp_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_decoder_exp_dditable_t::pfnCreateExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_decoder_exp_dditable_t::pfnDestroyExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_decoder_exp_dditable_t::pfnGetDecodableMetricsExp>(table);
}

inline void guard(zet_metric_exp_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_exp_dditable_t::pfnCreateFromProgrammableExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_exp_dditable_t::pfnDestroyExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_exp_dditable_t::pfnCreateFromProgrammableExp2>(table);
}

inline void guard(zet_metric_group_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_group_dditable_t::pfnGet>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_group_dditable_t::pfnGetProperties>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_group_dditable_t::pfnCalculateMetricValues>(table);
}

inline void guard(zet_metric_group_exp_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_group_exp_dditable_t::pfnCalculateMultipleMetricValuesExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_group_exp_dditable_t::pfnGetGlobalTimestampsExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_group_exp_dditable_t::pfnGetExportDataExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_group_exp_dditable_t::pfnCalculateMetricExportDataExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_group_exp_dditable_t::pfnCreateExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_group_exp_dditable_t::pfnAddMetricExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_group_exp_dditable_t::pfnRemoveMetricExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_group_exp_dditable_t::pfnCloseExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_group_exp_dditable_t::pfnDestroyExp>(table);
}

inline void guard(zet_metric_programmable_exp_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_programmable_exp_dditable_t::pfnGetExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_programmable_exp_dditable_t::pfnGetPropertiesExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_programmable_exp_dditable_t::pfnGetParamInfoExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_programmable_exp_dditable_t::pfnGetParamValueInfoExp>(table);
}

inline void guard(zet_metric_query_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_query_dditable_t::pfnCreate>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_query_dditable_t::pfnDestroy>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_query_dditable_t::pfnReset>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_query_dditable_t::pfnGetData>(table);
}

inline void guard(zet_metric_query_pool_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_query_pool_dditable_t::pfnCreate>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_query_pool_dditable_t::pfnDestroy>(table);
}

inline void guard(zet_metric_streamer_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_streamer_dditable_t::pfnOpen>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_streamer_dditable_t::pfnClose>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_streamer_dditable_t::pfnReadData>(table);
}

inline void guard(zet_metric_tracer_exp_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_tracer_exp_dditable_t::pfnCreateExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_tracer_exp_dditable_t::pfnDestroyExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_tracer_exp_dditable_t::pfnEnableExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_tracer_exp_dditable_t::pfnDisableExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_tracer_exp_dditable_t::pfnReadDataExp>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_metric_tracer_exp_dditable_t::pfnDecodeExp>(table);
}

inline void guard(zet_module_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_module_dditable_t::pfnGetDebugInfo>(table);
}

inline void guard(zet_tracer_exp_dditable_t *table) noexcept {
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_tracer_exp_dditable_t::pfnCreate>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_tracer_exp_dditable_t::pfnDestroy>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_tracer_exp_dditable_t::pfnSetPrologues>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_tracer_exp_dditable_t::pfnSetEpilogues>(table);
  guardField<ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN, &zet_tracer_exp_dditable_t::pfnSetEnabled>(table);
}

} // namespace gemstone::boundary
