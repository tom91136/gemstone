/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#pragma once

#include "gemstone_levelzero_guards.hpp"
#include "gemstone_levelzero_impl_names.h"
#include <gemstone/export.h>

extern "C" {
ze_result_t gemstone_boundary_zeGetCommandListExpProcAddrTable(ze_api_version_t, ze_command_list_exp_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zeGetCommandListExpProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zeGetCommandListProcAddrTable(ze_api_version_t, ze_command_list_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zeGetCommandListProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zeGetCommandQueueProcAddrTable(ze_api_version_t, ze_command_queue_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zeGetCommandQueueProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zeGetContextProcAddrTable(ze_api_version_t, ze_context_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zeGetContextProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zeGetDeviceExpProcAddrTable(ze_api_version_t, ze_device_exp_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zeGetDeviceExpProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zeGetDeviceProcAddrTable(ze_api_version_t, ze_device_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zeGetDeviceProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zeGetDriverExpProcAddrTable(ze_api_version_t, ze_driver_exp_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zeGetDriverExpProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zeGetDriverProcAddrTable(ze_api_version_t, ze_driver_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zeGetDriverProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zeGetEventExpProcAddrTable(ze_api_version_t, ze_event_exp_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zeGetEventExpProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zeGetEventPoolProcAddrTable(ze_api_version_t, ze_event_pool_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zeGetEventPoolProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zeGetEventProcAddrTable(ze_api_version_t, ze_event_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zeGetEventProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zeGetExecutableGraphProcAddrTable(ze_api_version_t, ze_executable_graph_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zeGetExecutableGraphProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zeGetFabricEdgeExpProcAddrTable(ze_api_version_t, ze_fabric_edge_exp_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zeGetFabricEdgeExpProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zeGetFabricVertexExpProcAddrTable(ze_api_version_t, ze_fabric_vertex_exp_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zeGetFabricVertexExpProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zeGetFenceProcAddrTable(ze_api_version_t, ze_fence_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zeGetFenceProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zeGetGlobalProcAddrTable(ze_api_version_t, ze_global_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zeGetGlobalProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zeGetGraphProcAddrTable(ze_api_version_t, ze_graph_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zeGetGraphProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zeGetImageExpProcAddrTable(ze_api_version_t, ze_image_exp_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zeGetImageExpProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zeGetImageProcAddrTable(ze_api_version_t, ze_image_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zeGetImageProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zeGetKernelExpProcAddrTable(ze_api_version_t, ze_kernel_exp_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zeGetKernelExpProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zeGetKernelProcAddrTable(ze_api_version_t, ze_kernel_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zeGetKernelProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zeGetMemExpProcAddrTable(ze_api_version_t, ze_mem_exp_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zeGetMemExpProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zeGetMemProcAddrTable(ze_api_version_t, ze_mem_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zeGetMemProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zeGetModuleBuildLogProcAddrTable(ze_api_version_t, ze_module_build_log_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zeGetModuleBuildLogProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zeGetModuleProcAddrTable(ze_api_version_t, ze_module_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zeGetModuleProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zeGetPhysicalMemProcAddrTable(ze_api_version_t, ze_physical_mem_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zeGetPhysicalMemProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zeGetRTASBuilderExpProcAddrTable(ze_api_version_t, ze_rtas_builder_exp_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zeGetRTASBuilderExpProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zeGetRTASBuilderProcAddrTable(ze_api_version_t, ze_rtas_builder_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zeGetRTASBuilderProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zeGetRTASParallelOperationExpProcAddrTable(ze_api_version_t,
                                                                         ze_rtas_parallel_operation_exp_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zeGetRTASParallelOperationExpProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zeGetRTASParallelOperationProcAddrTable(ze_api_version_t, ze_rtas_parallel_operation_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zeGetRTASParallelOperationProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zeGetSamplerProcAddrTable(ze_api_version_t, ze_sampler_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zeGetSamplerProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zeGetVirtualMemProcAddrTable(ze_api_version_t, ze_virtual_mem_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zeGetVirtualMemProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zeKernelSetGlobalOffsetExp(ze_kernel_handle_t, uint32_t, uint32_t, uint32_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zeKernelSetGlobalOffsetExp")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zesGetDeviceExpProcAddrTable(ze_api_version_t, zes_device_exp_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zesGetDeviceExpProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zesGetDeviceProcAddrTable(ze_api_version_t, zes_device_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zesGetDeviceProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zesGetDiagnosticsProcAddrTable(ze_api_version_t, zes_diagnostics_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zesGetDiagnosticsProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zesGetDriverExpProcAddrTable(ze_api_version_t, zes_driver_exp_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zesGetDriverExpProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zesGetDriverProcAddrTable(ze_api_version_t, zes_driver_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zesGetDriverProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zesGetEngineProcAddrTable(ze_api_version_t, zes_engine_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zesGetEngineProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zesGetFabricPortProcAddrTable(ze_api_version_t, zes_fabric_port_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zesGetFabricPortProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zesGetFanProcAddrTable(ze_api_version_t, zes_fan_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zesGetFanProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zesGetFirmwareExpProcAddrTable(ze_api_version_t, zes_firmware_exp_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zesGetFirmwareExpProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zesGetFirmwareProcAddrTable(ze_api_version_t, zes_firmware_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zesGetFirmwareProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zesGetFrequencyProcAddrTable(ze_api_version_t, zes_frequency_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zesGetFrequencyProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zesGetGlobalProcAddrTable(ze_api_version_t, zes_global_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zesGetGlobalProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zesGetLedProcAddrTable(ze_api_version_t, zes_led_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zesGetLedProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zesGetMemoryProcAddrTable(ze_api_version_t, zes_memory_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zesGetMemoryProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zesGetOverclockProcAddrTable(ze_api_version_t, zes_overclock_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zesGetOverclockProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zesGetPerformanceFactorProcAddrTable(ze_api_version_t, zes_performance_factor_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zesGetPerformanceFactorProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zesGetPowerProcAddrTable(ze_api_version_t, zes_power_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zesGetPowerProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zesGetPsuProcAddrTable(ze_api_version_t, zes_psu_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zesGetPsuProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zesGetRasExpProcAddrTable(ze_api_version_t, zes_ras_exp_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zesGetRasExpProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zesGetRasProcAddrTable(ze_api_version_t, zes_ras_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zesGetRasProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zesGetSchedulerProcAddrTable(ze_api_version_t, zes_scheduler_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zesGetSchedulerProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zesGetStandbyProcAddrTable(ze_api_version_t, zes_standby_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zesGetStandbyProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zesGetTemperatureProcAddrTable(ze_api_version_t, zes_temperature_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zesGetTemperatureProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zesGetVFManagementExpProcAddrTable(ze_api_version_t, zes_vf_management_exp_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zesGetVFManagementExpProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zetGetCommandListExpProcAddrTable(ze_api_version_t, zet_command_list_exp_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zetGetCommandListExpProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zetGetCommandListProcAddrTable(ze_api_version_t, zet_command_list_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zetGetCommandListProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zetGetContextProcAddrTable(ze_api_version_t, zet_context_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zetGetContextProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zetGetDebugProcAddrTable(ze_api_version_t, zet_debug_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zetGetDebugProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zetGetDeviceExpProcAddrTable(ze_api_version_t, zet_device_exp_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zetGetDeviceExpProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zetGetDeviceProcAddrTable(ze_api_version_t, zet_device_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zetGetDeviceProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zetGetKernelProcAddrTable(ze_api_version_t, zet_kernel_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zetGetKernelProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zetGetMetricDecoderExpProcAddrTable(ze_api_version_t, zet_metric_decoder_exp_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zetGetMetricDecoderExpProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zetGetMetricExpProcAddrTable(ze_api_version_t, zet_metric_exp_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zetGetMetricExpProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zetGetMetricGroupExpProcAddrTable(ze_api_version_t, zet_metric_group_exp_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zetGetMetricGroupExpProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zetGetMetricGroupProcAddrTable(ze_api_version_t, zet_metric_group_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zetGetMetricGroupProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zetGetMetricProcAddrTable(ze_api_version_t, zet_metric_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zetGetMetricProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zetGetMetricProgrammableExpProcAddrTable(ze_api_version_t, zet_metric_programmable_exp_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zetGetMetricProgrammableExpProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zetGetMetricQueryPoolProcAddrTable(ze_api_version_t, zet_metric_query_pool_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zetGetMetricQueryPoolProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zetGetMetricQueryProcAddrTable(ze_api_version_t, zet_metric_query_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zetGetMetricQueryProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zetGetMetricStreamerProcAddrTable(ze_api_version_t, zet_metric_streamer_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zetGetMetricStreamerProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zetGetMetricTracerExpProcAddrTable(ze_api_version_t, zet_metric_tracer_exp_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zetGetMetricTracerExpProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zetGetModuleProcAddrTable(ze_api_version_t, zet_module_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zetGetModuleProcAddrTable")) GEMSTONE_PUBLIC_API;
ze_result_t gemstone_boundary_zetGetTracerExpProcAddrTable(ze_api_version_t, zet_tracer_exp_dditable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("zetGetTracerExpProcAddrTable")) GEMSTONE_PUBLIC_API;
}
