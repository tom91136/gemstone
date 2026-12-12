/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#include <ze_ddi.h>
#include <zes_ddi.h>
#include <zet_ddi.h>

#include <boundary_faults.hpp>

#ifndef GEMSTONE_FAULT_LABEL
  #error "GEMSTONE_FAULT_LABEL selects the symbol prefix the faulting functions take"
#endif

extern "C" {
ze_result_t gemstone_fault_zeGetCommandListExpProcAddrTable(ze_api_version_t, ze_command_list_exp_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zeGetCommandListExpProcAddrTable"));
ze_result_t gemstone_fault_zeGetCommandListExpProcAddrTable(ze_api_version_t, ze_command_list_exp_dditable_t *) {
  gemstone::fault::raise();
}
ze_result_t gemstone_fault_zeGetCommandListProcAddrTable(ze_api_version_t, ze_command_list_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zeGetCommandListProcAddrTable"));
ze_result_t gemstone_fault_zeGetCommandListProcAddrTable(ze_api_version_t, ze_command_list_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zeGetCommandQueueProcAddrTable(ze_api_version_t, ze_command_queue_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zeGetCommandQueueProcAddrTable"));
ze_result_t gemstone_fault_zeGetCommandQueueProcAddrTable(ze_api_version_t, ze_command_queue_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zeGetContextProcAddrTable(ze_api_version_t,
                                                     ze_context_dditable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                         "zeGetContextProcAddrTable"));
ze_result_t gemstone_fault_zeGetContextProcAddrTable(ze_api_version_t, ze_context_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zeGetDeviceExpProcAddrTable(ze_api_version_t, ze_device_exp_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zeGetDeviceExpProcAddrTable"));
ze_result_t gemstone_fault_zeGetDeviceExpProcAddrTable(ze_api_version_t, ze_device_exp_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zeGetDeviceProcAddrTable(ze_api_version_t,
                                                    ze_device_dditable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                       "zeGetDeviceProcAddrTable"));
ze_result_t gemstone_fault_zeGetDeviceProcAddrTable(ze_api_version_t, ze_device_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zeGetDriverExpProcAddrTable(ze_api_version_t, ze_driver_exp_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zeGetDriverExpProcAddrTable"));
ze_result_t gemstone_fault_zeGetDriverExpProcAddrTable(ze_api_version_t, ze_driver_exp_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zeGetDriverProcAddrTable(ze_api_version_t,
                                                    ze_driver_dditable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                       "zeGetDriverProcAddrTable"));
ze_result_t gemstone_fault_zeGetDriverProcAddrTable(ze_api_version_t, ze_driver_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zeGetEventExpProcAddrTable(ze_api_version_t,
                                                      ze_event_exp_dditable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                            "zeGetEventExpProcAddrTable"));
ze_result_t gemstone_fault_zeGetEventExpProcAddrTable(ze_api_version_t, ze_event_exp_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zeGetEventPoolProcAddrTable(ze_api_version_t, ze_event_pool_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zeGetEventPoolProcAddrTable"));
ze_result_t gemstone_fault_zeGetEventPoolProcAddrTable(ze_api_version_t, ze_event_pool_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zeGetEventProcAddrTable(ze_api_version_t,
                                                   ze_event_dditable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                     "zeGetEventProcAddrTable"));
ze_result_t gemstone_fault_zeGetEventProcAddrTable(ze_api_version_t, ze_event_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zeGetExecutableGraphProcAddrTable(ze_api_version_t, ze_executable_graph_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zeGetExecutableGraphProcAddrTable"));
ze_result_t gemstone_fault_zeGetExecutableGraphProcAddrTable(ze_api_version_t, ze_executable_graph_dditable_t *) {
  gemstone::fault::raise();
}
ze_result_t gemstone_fault_zeGetFabricEdgeExpProcAddrTable(ze_api_version_t, ze_fabric_edge_exp_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zeGetFabricEdgeExpProcAddrTable"));
ze_result_t gemstone_fault_zeGetFabricEdgeExpProcAddrTable(ze_api_version_t, ze_fabric_edge_exp_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zeGetFabricVertexExpProcAddrTable(ze_api_version_t, ze_fabric_vertex_exp_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zeGetFabricVertexExpProcAddrTable"));
ze_result_t gemstone_fault_zeGetFabricVertexExpProcAddrTable(ze_api_version_t, ze_fabric_vertex_exp_dditable_t *) {
  gemstone::fault::raise();
}
ze_result_t gemstone_fault_zeGetFenceProcAddrTable(ze_api_version_t,
                                                   ze_fence_dditable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                     "zeGetFenceProcAddrTable"));
ze_result_t gemstone_fault_zeGetFenceProcAddrTable(ze_api_version_t, ze_fence_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zeGetGlobalProcAddrTable(ze_api_version_t,
                                                    ze_global_dditable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                       "zeGetGlobalProcAddrTable"));
ze_result_t gemstone_fault_zeGetGlobalProcAddrTable(ze_api_version_t, ze_global_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zeGetGraphProcAddrTable(ze_api_version_t,
                                                   ze_graph_dditable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                     "zeGetGraphProcAddrTable"));
ze_result_t gemstone_fault_zeGetGraphProcAddrTable(ze_api_version_t, ze_graph_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zeGetImageExpProcAddrTable(ze_api_version_t,
                                                      ze_image_exp_dditable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                            "zeGetImageExpProcAddrTable"));
ze_result_t gemstone_fault_zeGetImageExpProcAddrTable(ze_api_version_t, ze_image_exp_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zeGetImageProcAddrTable(ze_api_version_t,
                                                   ze_image_dditable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                     "zeGetImageProcAddrTable"));
ze_result_t gemstone_fault_zeGetImageProcAddrTable(ze_api_version_t, ze_image_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zeGetKernelExpProcAddrTable(ze_api_version_t, ze_kernel_exp_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zeGetKernelExpProcAddrTable"));
ze_result_t gemstone_fault_zeGetKernelExpProcAddrTable(ze_api_version_t, ze_kernel_exp_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zeGetKernelProcAddrTable(ze_api_version_t,
                                                    ze_kernel_dditable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                       "zeGetKernelProcAddrTable"));
ze_result_t gemstone_fault_zeGetKernelProcAddrTable(ze_api_version_t, ze_kernel_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zeGetMemExpProcAddrTable(ze_api_version_t,
                                                    ze_mem_exp_dditable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                        "zeGetMemExpProcAddrTable"));
ze_result_t gemstone_fault_zeGetMemExpProcAddrTable(ze_api_version_t, ze_mem_exp_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zeGetMemProcAddrTable(ze_api_version_t,
                                                 ze_mem_dditable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                 "zeGetMemProcAddrTable"));
ze_result_t gemstone_fault_zeGetMemProcAddrTable(ze_api_version_t, ze_mem_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zeGetModuleBuildLogProcAddrTable(ze_api_version_t, ze_module_build_log_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zeGetModuleBuildLogProcAddrTable"));
ze_result_t gemstone_fault_zeGetModuleBuildLogProcAddrTable(ze_api_version_t, ze_module_build_log_dditable_t *) {
  gemstone::fault::raise();
}
ze_result_t gemstone_fault_zeGetModuleProcAddrTable(ze_api_version_t,
                                                    ze_module_dditable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                       "zeGetModuleProcAddrTable"));
ze_result_t gemstone_fault_zeGetModuleProcAddrTable(ze_api_version_t, ze_module_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zeGetPhysicalMemProcAddrTable(ze_api_version_t, ze_physical_mem_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zeGetPhysicalMemProcAddrTable"));
ze_result_t gemstone_fault_zeGetPhysicalMemProcAddrTable(ze_api_version_t, ze_physical_mem_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zeGetRTASBuilderExpProcAddrTable(ze_api_version_t, ze_rtas_builder_exp_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zeGetRTASBuilderExpProcAddrTable"));
ze_result_t gemstone_fault_zeGetRTASBuilderExpProcAddrTable(ze_api_version_t, ze_rtas_builder_exp_dditable_t *) {
  gemstone::fault::raise();
}
ze_result_t gemstone_fault_zeGetRTASBuilderProcAddrTable(ze_api_version_t, ze_rtas_builder_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zeGetRTASBuilderProcAddrTable"));
ze_result_t gemstone_fault_zeGetRTASBuilderProcAddrTable(ze_api_version_t, ze_rtas_builder_dditable_t *) { gemstone::fault::raise(); }
ze_result_t
gemstone_fault_zeGetRTASParallelOperationExpProcAddrTable(ze_api_version_t, ze_rtas_parallel_operation_exp_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zeGetRTASParallelOperationExpProcAddrTable"));
ze_result_t gemstone_fault_zeGetRTASParallelOperationExpProcAddrTable(ze_api_version_t, ze_rtas_parallel_operation_exp_dditable_t *) {
  gemstone::fault::raise();
}
ze_result_t gemstone_fault_zeGetRTASParallelOperationProcAddrTable(ze_api_version_t, ze_rtas_parallel_operation_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zeGetRTASParallelOperationProcAddrTable"));
ze_result_t gemstone_fault_zeGetRTASParallelOperationProcAddrTable(ze_api_version_t, ze_rtas_parallel_operation_dditable_t *) {
  gemstone::fault::raise();
}
ze_result_t gemstone_fault_zeGetSamplerProcAddrTable(ze_api_version_t,
                                                     ze_sampler_dditable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                         "zeGetSamplerProcAddrTable"));
ze_result_t gemstone_fault_zeGetSamplerProcAddrTable(ze_api_version_t, ze_sampler_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zeGetVirtualMemProcAddrTable(ze_api_version_t, ze_virtual_mem_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zeGetVirtualMemProcAddrTable"));
ze_result_t gemstone_fault_zeGetVirtualMemProcAddrTable(ze_api_version_t, ze_virtual_mem_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zeKernelSetGlobalOffsetExp(ze_kernel_handle_t, uint32_t, uint32_t,
                                                      uint32_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                           "zeKernelSetGlobalOffsetExp"));
ze_result_t gemstone_fault_zeKernelSetGlobalOffsetExp(ze_kernel_handle_t, uint32_t, uint32_t, uint32_t) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zesGetDeviceExpProcAddrTable(ze_api_version_t, zes_device_exp_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zesGetDeviceExpProcAddrTable"));
ze_result_t gemstone_fault_zesGetDeviceExpProcAddrTable(ze_api_version_t, zes_device_exp_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zesGetDeviceProcAddrTable(ze_api_version_t,
                                                     zes_device_dditable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                         "zesGetDeviceProcAddrTable"));
ze_result_t gemstone_fault_zesGetDeviceProcAddrTable(ze_api_version_t, zes_device_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zesGetDiagnosticsProcAddrTable(ze_api_version_t, zes_diagnostics_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zesGetDiagnosticsProcAddrTable"));
ze_result_t gemstone_fault_zesGetDiagnosticsProcAddrTable(ze_api_version_t, zes_diagnostics_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zesGetDriverExpProcAddrTable(ze_api_version_t, zes_driver_exp_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zesGetDriverExpProcAddrTable"));
ze_result_t gemstone_fault_zesGetDriverExpProcAddrTable(ze_api_version_t, zes_driver_exp_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zesGetDriverProcAddrTable(ze_api_version_t,
                                                     zes_driver_dditable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                         "zesGetDriverProcAddrTable"));
ze_result_t gemstone_fault_zesGetDriverProcAddrTable(ze_api_version_t, zes_driver_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zesGetEngineProcAddrTable(ze_api_version_t,
                                                     zes_engine_dditable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                         "zesGetEngineProcAddrTable"));
ze_result_t gemstone_fault_zesGetEngineProcAddrTable(ze_api_version_t, zes_engine_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zesGetFabricPortProcAddrTable(ze_api_version_t, zes_fabric_port_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zesGetFabricPortProcAddrTable"));
ze_result_t gemstone_fault_zesGetFabricPortProcAddrTable(ze_api_version_t, zes_fabric_port_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zesGetFanProcAddrTable(ze_api_version_t,
                                                  zes_fan_dditable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                   "zesGetFanProcAddrTable"));
ze_result_t gemstone_fault_zesGetFanProcAddrTable(ze_api_version_t, zes_fan_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zesGetFirmwareExpProcAddrTable(ze_api_version_t, zes_firmware_exp_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zesGetFirmwareExpProcAddrTable"));
ze_result_t gemstone_fault_zesGetFirmwareExpProcAddrTable(ze_api_version_t, zes_firmware_exp_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zesGetFirmwareProcAddrTable(ze_api_version_t, zes_firmware_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zesGetFirmwareProcAddrTable"));
ze_result_t gemstone_fault_zesGetFirmwareProcAddrTable(ze_api_version_t, zes_firmware_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zesGetFrequencyProcAddrTable(ze_api_version_t, zes_frequency_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zesGetFrequencyProcAddrTable"));
ze_result_t gemstone_fault_zesGetFrequencyProcAddrTable(ze_api_version_t, zes_frequency_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zesGetGlobalProcAddrTable(ze_api_version_t,
                                                     zes_global_dditable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                         "zesGetGlobalProcAddrTable"));
ze_result_t gemstone_fault_zesGetGlobalProcAddrTable(ze_api_version_t, zes_global_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zesGetLedProcAddrTable(ze_api_version_t,
                                                  zes_led_dditable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                   "zesGetLedProcAddrTable"));
ze_result_t gemstone_fault_zesGetLedProcAddrTable(ze_api_version_t, zes_led_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zesGetMemoryProcAddrTable(ze_api_version_t,
                                                     zes_memory_dditable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                         "zesGetMemoryProcAddrTable"));
ze_result_t gemstone_fault_zesGetMemoryProcAddrTable(ze_api_version_t, zes_memory_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zesGetOverclockProcAddrTable(ze_api_version_t, zes_overclock_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zesGetOverclockProcAddrTable"));
ze_result_t gemstone_fault_zesGetOverclockProcAddrTable(ze_api_version_t, zes_overclock_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zesGetPerformanceFactorProcAddrTable(ze_api_version_t, zes_performance_factor_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zesGetPerformanceFactorProcAddrTable"));
ze_result_t gemstone_fault_zesGetPerformanceFactorProcAddrTable(ze_api_version_t, zes_performance_factor_dditable_t *) {
  gemstone::fault::raise();
}
ze_result_t gemstone_fault_zesGetPowerProcAddrTable(ze_api_version_t,
                                                    zes_power_dditable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                       "zesGetPowerProcAddrTable"));
ze_result_t gemstone_fault_zesGetPowerProcAddrTable(ze_api_version_t, zes_power_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zesGetPsuProcAddrTable(ze_api_version_t,
                                                  zes_psu_dditable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                   "zesGetPsuProcAddrTable"));
ze_result_t gemstone_fault_zesGetPsuProcAddrTable(ze_api_version_t, zes_psu_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zesGetRasExpProcAddrTable(ze_api_version_t,
                                                     zes_ras_exp_dditable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                          "zesGetRasExpProcAddrTable"));
ze_result_t gemstone_fault_zesGetRasExpProcAddrTable(ze_api_version_t, zes_ras_exp_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zesGetRasProcAddrTable(ze_api_version_t,
                                                  zes_ras_dditable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                   "zesGetRasProcAddrTable"));
ze_result_t gemstone_fault_zesGetRasProcAddrTable(ze_api_version_t, zes_ras_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zesGetSchedulerProcAddrTable(ze_api_version_t, zes_scheduler_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zesGetSchedulerProcAddrTable"));
ze_result_t gemstone_fault_zesGetSchedulerProcAddrTable(ze_api_version_t, zes_scheduler_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zesGetStandbyProcAddrTable(ze_api_version_t,
                                                      zes_standby_dditable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                           "zesGetStandbyProcAddrTable"));
ze_result_t gemstone_fault_zesGetStandbyProcAddrTable(ze_api_version_t, zes_standby_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zesGetTemperatureProcAddrTable(ze_api_version_t, zes_temperature_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zesGetTemperatureProcAddrTable"));
ze_result_t gemstone_fault_zesGetTemperatureProcAddrTable(ze_api_version_t, zes_temperature_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zesGetVFManagementExpProcAddrTable(ze_api_version_t, zes_vf_management_exp_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zesGetVFManagementExpProcAddrTable"));
ze_result_t gemstone_fault_zesGetVFManagementExpProcAddrTable(ze_api_version_t, zes_vf_management_exp_dditable_t *) {
  gemstone::fault::raise();
}
ze_result_t gemstone_fault_zetGetCommandListExpProcAddrTable(ze_api_version_t, zet_command_list_exp_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zetGetCommandListExpProcAddrTable"));
ze_result_t gemstone_fault_zetGetCommandListExpProcAddrTable(ze_api_version_t, zet_command_list_exp_dditable_t *) {
  gemstone::fault::raise();
}
ze_result_t gemstone_fault_zetGetCommandListProcAddrTable(ze_api_version_t, zet_command_list_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zetGetCommandListProcAddrTable"));
ze_result_t gemstone_fault_zetGetCommandListProcAddrTable(ze_api_version_t, zet_command_list_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zetGetContextProcAddrTable(ze_api_version_t,
                                                      zet_context_dditable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                           "zetGetContextProcAddrTable"));
ze_result_t gemstone_fault_zetGetContextProcAddrTable(ze_api_version_t, zet_context_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zetGetDebugProcAddrTable(ze_api_version_t,
                                                    zet_debug_dditable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                       "zetGetDebugProcAddrTable"));
ze_result_t gemstone_fault_zetGetDebugProcAddrTable(ze_api_version_t, zet_debug_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zetGetDeviceExpProcAddrTable(ze_api_version_t, zet_device_exp_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zetGetDeviceExpProcAddrTable"));
ze_result_t gemstone_fault_zetGetDeviceExpProcAddrTable(ze_api_version_t, zet_device_exp_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zetGetDeviceProcAddrTable(ze_api_version_t,
                                                     zet_device_dditable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                         "zetGetDeviceProcAddrTable"));
ze_result_t gemstone_fault_zetGetDeviceProcAddrTable(ze_api_version_t, zet_device_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zetGetKernelProcAddrTable(ze_api_version_t,
                                                     zet_kernel_dditable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                         "zetGetKernelProcAddrTable"));
ze_result_t gemstone_fault_zetGetKernelProcAddrTable(ze_api_version_t, zet_kernel_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zetGetMetricDecoderExpProcAddrTable(ze_api_version_t, zet_metric_decoder_exp_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zetGetMetricDecoderExpProcAddrTable"));
ze_result_t gemstone_fault_zetGetMetricDecoderExpProcAddrTable(ze_api_version_t, zet_metric_decoder_exp_dditable_t *) {
  gemstone::fault::raise();
}
ze_result_t gemstone_fault_zetGetMetricExpProcAddrTable(ze_api_version_t, zet_metric_exp_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zetGetMetricExpProcAddrTable"));
ze_result_t gemstone_fault_zetGetMetricExpProcAddrTable(ze_api_version_t, zet_metric_exp_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zetGetMetricGroupExpProcAddrTable(ze_api_version_t, zet_metric_group_exp_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zetGetMetricGroupExpProcAddrTable"));
ze_result_t gemstone_fault_zetGetMetricGroupExpProcAddrTable(ze_api_version_t, zet_metric_group_exp_dditable_t *) {
  gemstone::fault::raise();
}
ze_result_t gemstone_fault_zetGetMetricGroupProcAddrTable(ze_api_version_t, zet_metric_group_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zetGetMetricGroupProcAddrTable"));
ze_result_t gemstone_fault_zetGetMetricGroupProcAddrTable(ze_api_version_t, zet_metric_group_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zetGetMetricProcAddrTable(ze_api_version_t,
                                                     zet_metric_dditable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                         "zetGetMetricProcAddrTable"));
ze_result_t gemstone_fault_zetGetMetricProcAddrTable(ze_api_version_t, zet_metric_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zetGetMetricProgrammableExpProcAddrTable(ze_api_version_t, zet_metric_programmable_exp_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zetGetMetricProgrammableExpProcAddrTable"));
ze_result_t gemstone_fault_zetGetMetricProgrammableExpProcAddrTable(ze_api_version_t, zet_metric_programmable_exp_dditable_t *) {
  gemstone::fault::raise();
}
ze_result_t gemstone_fault_zetGetMetricQueryPoolProcAddrTable(ze_api_version_t, zet_metric_query_pool_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zetGetMetricQueryPoolProcAddrTable"));
ze_result_t gemstone_fault_zetGetMetricQueryPoolProcAddrTable(ze_api_version_t, zet_metric_query_pool_dditable_t *) {
  gemstone::fault::raise();
}
ze_result_t gemstone_fault_zetGetMetricQueryProcAddrTable(ze_api_version_t, zet_metric_query_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zetGetMetricQueryProcAddrTable"));
ze_result_t gemstone_fault_zetGetMetricQueryProcAddrTable(ze_api_version_t, zet_metric_query_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zetGetMetricStreamerProcAddrTable(ze_api_version_t, zet_metric_streamer_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zetGetMetricStreamerProcAddrTable"));
ze_result_t gemstone_fault_zetGetMetricStreamerProcAddrTable(ze_api_version_t, zet_metric_streamer_dditable_t *) {
  gemstone::fault::raise();
}
ze_result_t gemstone_fault_zetGetMetricTracerExpProcAddrTable(ze_api_version_t, zet_metric_tracer_exp_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zetGetMetricTracerExpProcAddrTable"));
ze_result_t gemstone_fault_zetGetMetricTracerExpProcAddrTable(ze_api_version_t, zet_metric_tracer_exp_dditable_t *) {
  gemstone::fault::raise();
}
ze_result_t gemstone_fault_zetGetModuleProcAddrTable(ze_api_version_t,
                                                     zet_module_dditable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                         "zetGetModuleProcAddrTable"));
ze_result_t gemstone_fault_zetGetModuleProcAddrTable(ze_api_version_t, zet_module_dditable_t *) { gemstone::fault::raise(); }
ze_result_t gemstone_fault_zetGetTracerExpProcAddrTable(ze_api_version_t, zet_tracer_exp_dditable_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "zetGetTracerExpProcAddrTable"));
ze_result_t gemstone_fault_zetGetTracerExpProcAddrTable(ze_api_version_t, zet_tracer_exp_dditable_t *) { gemstone::fault::raise(); }
}
