/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#pragma once

#include <ze_ddi.h>
#include <zes_ddi.h>
#include <zet_ddi.h>

extern "C" {
ze_result_t zeGetCommandListExpProcAddrTable(ze_api_version_t, ze_command_list_exp_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL("gemstone_impl_zeGetCommandListExpProcAddrTable"));
ze_result_t
zeGetCommandListProcAddrTable(ze_api_version_t,
                              ze_command_list_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zeGetCommandListProcAddrTable"));
ze_result_t
zeGetCommandQueueProcAddrTable(ze_api_version_t,
                               ze_command_queue_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zeGetCommandQueueProcAddrTable"));
ze_result_t zeGetContextProcAddrTable(ze_api_version_t,
                                      ze_context_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zeGetContextProcAddrTable"));
ze_result_t
zeGetDeviceExpProcAddrTable(ze_api_version_t,
                            ze_device_exp_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zeGetDeviceExpProcAddrTable"));
ze_result_t zeGetDeviceProcAddrTable(ze_api_version_t,
                                     ze_device_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zeGetDeviceProcAddrTable"));
ze_result_t
zeGetDriverExpProcAddrTable(ze_api_version_t,
                            ze_driver_exp_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zeGetDriverExpProcAddrTable"));
ze_result_t zeGetDriverProcAddrTable(ze_api_version_t,
                                     ze_driver_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zeGetDriverProcAddrTable"));
ze_result_t zeGetEventExpProcAddrTable(ze_api_version_t,
                                       ze_event_exp_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zeGetEventExpProcAddrTable"));
ze_result_t
zeGetEventPoolProcAddrTable(ze_api_version_t,
                            ze_event_pool_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zeGetEventPoolProcAddrTable"));
ze_result_t zeGetEventProcAddrTable(ze_api_version_t,
                                    ze_event_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zeGetEventProcAddrTable"));
ze_result_t zeGetExecutableGraphProcAddrTable(ze_api_version_t, ze_executable_graph_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL("gemstone_impl_zeGetExecutableGraphProcAddrTable"));
ze_result_t zeGetFabricEdgeExpProcAddrTable(ze_api_version_t, ze_fabric_edge_exp_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL("gemstone_impl_zeGetFabricEdgeExpProcAddrTable"));
ze_result_t zeGetFabricVertexExpProcAddrTable(ze_api_version_t, ze_fabric_vertex_exp_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL("gemstone_impl_zeGetFabricVertexExpProcAddrTable"));
ze_result_t zeGetFenceProcAddrTable(ze_api_version_t,
                                    ze_fence_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zeGetFenceProcAddrTable"));
ze_result_t zeGetGlobalProcAddrTable(ze_api_version_t,
                                     ze_global_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zeGetGlobalProcAddrTable"));
ze_result_t zeGetGraphProcAddrTable(ze_api_version_t,
                                    ze_graph_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zeGetGraphProcAddrTable"));
ze_result_t zeGetImageExpProcAddrTable(ze_api_version_t,
                                       ze_image_exp_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zeGetImageExpProcAddrTable"));
ze_result_t zeGetImageProcAddrTable(ze_api_version_t,
                                    ze_image_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zeGetImageProcAddrTable"));
ze_result_t
zeGetKernelExpProcAddrTable(ze_api_version_t,
                            ze_kernel_exp_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zeGetKernelExpProcAddrTable"));
ze_result_t zeGetKernelProcAddrTable(ze_api_version_t,
                                     ze_kernel_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zeGetKernelProcAddrTable"));
ze_result_t zeGetMemExpProcAddrTable(ze_api_version_t,
                                     ze_mem_exp_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zeGetMemExpProcAddrTable"));
ze_result_t zeGetMemProcAddrTable(ze_api_version_t, ze_mem_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zeGetMemProcAddrTable"));
ze_result_t zeGetModuleBuildLogProcAddrTable(ze_api_version_t, ze_module_build_log_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL("gemstone_impl_zeGetModuleBuildLogProcAddrTable"));
ze_result_t zeGetModuleProcAddrTable(ze_api_version_t,
                                     ze_module_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zeGetModuleProcAddrTable"));
ze_result_t
zeGetPhysicalMemProcAddrTable(ze_api_version_t,
                              ze_physical_mem_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zeGetPhysicalMemProcAddrTable"));
ze_result_t zeGetRTASBuilderExpProcAddrTable(ze_api_version_t, ze_rtas_builder_exp_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL("gemstone_impl_zeGetRTASBuilderExpProcAddrTable"));
ze_result_t
zeGetRTASBuilderProcAddrTable(ze_api_version_t,
                              ze_rtas_builder_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zeGetRTASBuilderProcAddrTable"));
ze_result_t zeGetRTASParallelOperationExpProcAddrTable(ze_api_version_t, ze_rtas_parallel_operation_exp_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL("gemstone_impl_zeGetRTASParallelOperationExpProcAddrTable"));
ze_result_t zeGetRTASParallelOperationProcAddrTable(ze_api_version_t, ze_rtas_parallel_operation_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL("gemstone_impl_zeGetRTASParallelOperationProcAddrTable"));
ze_result_t zeGetSamplerProcAddrTable(ze_api_version_t,
                                      ze_sampler_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zeGetSamplerProcAddrTable"));
ze_result_t
zeGetVirtualMemProcAddrTable(ze_api_version_t,
                             ze_virtual_mem_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zeGetVirtualMemProcAddrTable"));
ze_result_t zeKernelSetGlobalOffsetExp(ze_kernel_handle_t, uint32_t, uint32_t,
                                       uint32_t) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zeKernelSetGlobalOffsetExp"));
ze_result_t
zesGetDeviceExpProcAddrTable(ze_api_version_t,
                             zes_device_exp_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zesGetDeviceExpProcAddrTable"));
ze_result_t zesGetDeviceProcAddrTable(ze_api_version_t,
                                      zes_device_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zesGetDeviceProcAddrTable"));
ze_result_t
zesGetDiagnosticsProcAddrTable(ze_api_version_t,
                               zes_diagnostics_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zesGetDiagnosticsProcAddrTable"));
ze_result_t
zesGetDriverExpProcAddrTable(ze_api_version_t,
                             zes_driver_exp_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zesGetDriverExpProcAddrTable"));
ze_result_t zesGetDriverProcAddrTable(ze_api_version_t,
                                      zes_driver_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zesGetDriverProcAddrTable"));
ze_result_t zesGetEngineProcAddrTable(ze_api_version_t,
                                      zes_engine_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zesGetEngineProcAddrTable"));
ze_result_t
zesGetFabricPortProcAddrTable(ze_api_version_t,
                              zes_fabric_port_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zesGetFabricPortProcAddrTable"));
ze_result_t zesGetFanProcAddrTable(ze_api_version_t,
                                   zes_fan_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zesGetFanProcAddrTable"));
ze_result_t
zesGetFirmwareExpProcAddrTable(ze_api_version_t,
                               zes_firmware_exp_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zesGetFirmwareExpProcAddrTable"));
ze_result_t zesGetFirmwareProcAddrTable(ze_api_version_t,
                                        zes_firmware_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zesGetFirmwareProcAddrTable"));
ze_result_t
zesGetFrequencyProcAddrTable(ze_api_version_t,
                             zes_frequency_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zesGetFrequencyProcAddrTable"));
ze_result_t zesGetGlobalProcAddrTable(ze_api_version_t,
                                      zes_global_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zesGetGlobalProcAddrTable"));
ze_result_t zesGetLedProcAddrTable(ze_api_version_t,
                                   zes_led_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zesGetLedProcAddrTable"));
ze_result_t zesGetMemoryProcAddrTable(ze_api_version_t,
                                      zes_memory_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zesGetMemoryProcAddrTable"));
ze_result_t
zesGetOverclockProcAddrTable(ze_api_version_t,
                             zes_overclock_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zesGetOverclockProcAddrTable"));
ze_result_t zesGetPerformanceFactorProcAddrTable(ze_api_version_t, zes_performance_factor_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL("gemstone_impl_zesGetPerformanceFactorProcAddrTable"));
ze_result_t zesGetPowerProcAddrTable(ze_api_version_t,
                                     zes_power_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zesGetPowerProcAddrTable"));
ze_result_t zesGetPsuProcAddrTable(ze_api_version_t,
                                   zes_psu_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zesGetPsuProcAddrTable"));
ze_result_t zesGetRasExpProcAddrTable(ze_api_version_t,
                                      zes_ras_exp_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zesGetRasExpProcAddrTable"));
ze_result_t zesGetRasProcAddrTable(ze_api_version_t,
                                   zes_ras_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zesGetRasProcAddrTable"));
ze_result_t
zesGetSchedulerProcAddrTable(ze_api_version_t,
                             zes_scheduler_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zesGetSchedulerProcAddrTable"));
ze_result_t zesGetStandbyProcAddrTable(ze_api_version_t,
                                       zes_standby_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zesGetStandbyProcAddrTable"));
ze_result_t
zesGetTemperatureProcAddrTable(ze_api_version_t,
                               zes_temperature_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zesGetTemperatureProcAddrTable"));
ze_result_t zesGetVFManagementExpProcAddrTable(ze_api_version_t, zes_vf_management_exp_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL("gemstone_impl_zesGetVFManagementExpProcAddrTable"));
ze_result_t zetGetCommandListExpProcAddrTable(ze_api_version_t, zet_command_list_exp_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL("gemstone_impl_zetGetCommandListExpProcAddrTable"));
ze_result_t
zetGetCommandListProcAddrTable(ze_api_version_t,
                               zet_command_list_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zetGetCommandListProcAddrTable"));
ze_result_t zetGetContextProcAddrTable(ze_api_version_t,
                                       zet_context_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zetGetContextProcAddrTable"));
ze_result_t zetGetDebugProcAddrTable(ze_api_version_t,
                                     zet_debug_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zetGetDebugProcAddrTable"));
ze_result_t
zetGetDeviceExpProcAddrTable(ze_api_version_t,
                             zet_device_exp_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zetGetDeviceExpProcAddrTable"));
ze_result_t zetGetDeviceProcAddrTable(ze_api_version_t,
                                      zet_device_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zetGetDeviceProcAddrTable"));
ze_result_t zetGetKernelProcAddrTable(ze_api_version_t,
                                      zet_kernel_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zetGetKernelProcAddrTable"));
ze_result_t zetGetMetricDecoderExpProcAddrTable(ze_api_version_t, zet_metric_decoder_exp_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL("gemstone_impl_zetGetMetricDecoderExpProcAddrTable"));
ze_result_t
zetGetMetricExpProcAddrTable(ze_api_version_t,
                             zet_metric_exp_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zetGetMetricExpProcAddrTable"));
ze_result_t zetGetMetricGroupExpProcAddrTable(ze_api_version_t, zet_metric_group_exp_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL("gemstone_impl_zetGetMetricGroupExpProcAddrTable"));
ze_result_t
zetGetMetricGroupProcAddrTable(ze_api_version_t,
                               zet_metric_group_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zetGetMetricGroupProcAddrTable"));
ze_result_t zetGetMetricProcAddrTable(ze_api_version_t,
                                      zet_metric_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zetGetMetricProcAddrTable"));
ze_result_t zetGetMetricProgrammableExpProcAddrTable(ze_api_version_t, zet_metric_programmable_exp_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL("gemstone_impl_zetGetMetricProgrammableExpProcAddrTable"));
ze_result_t zetGetMetricQueryPoolProcAddrTable(ze_api_version_t, zet_metric_query_pool_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL("gemstone_impl_zetGetMetricQueryPoolProcAddrTable"));
ze_result_t
zetGetMetricQueryProcAddrTable(ze_api_version_t,
                               zet_metric_query_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zetGetMetricQueryProcAddrTable"));
ze_result_t zetGetMetricStreamerProcAddrTable(ze_api_version_t, zet_metric_streamer_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL("gemstone_impl_zetGetMetricStreamerProcAddrTable"));
ze_result_t zetGetMetricTracerExpProcAddrTable(ze_api_version_t, zet_metric_tracer_exp_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL("gemstone_impl_zetGetMetricTracerExpProcAddrTable"));
ze_result_t zetGetModuleProcAddrTable(ze_api_version_t,
                                      zet_module_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zetGetModuleProcAddrTable"));
ze_result_t
zetGetTracerExpProcAddrTable(ze_api_version_t,
                             zet_tracer_exp_dditable_t *) __asm__(GEMSTONE_ASM_LABEL("gemstone_impl_zetGetTracerExpProcAddrTable"));
}
