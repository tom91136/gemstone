/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#include <gemstone/boundary.hpp>

#include "gemstone_levelzero_boundaries.h"

extern "C" {
ze_result_t gemstone_boundary_zeGetCommandListExpProcAddrTable(ze_api_version_t p0, ze_command_list_exp_dditable_t * p1) noexcept {
  try { return zeGetCommandListExpProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zeGetCommandListProcAddrTable(ze_api_version_t p0, ze_command_list_dditable_t * p1) noexcept {
  try { return zeGetCommandListProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zeGetCommandQueueProcAddrTable(ze_api_version_t p0, ze_command_queue_dditable_t * p1) noexcept {
  try { return zeGetCommandQueueProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zeGetContextProcAddrTable(ze_api_version_t p0, ze_context_dditable_t * p1) noexcept {
  try { return zeGetContextProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zeGetDeviceExpProcAddrTable(ze_api_version_t p0, ze_device_exp_dditable_t * p1) noexcept {
  try { return zeGetDeviceExpProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zeGetDeviceProcAddrTable(ze_api_version_t p0, ze_device_dditable_t * p1) noexcept {
  try { return zeGetDeviceProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zeGetDriverExpProcAddrTable(ze_api_version_t p0, ze_driver_exp_dditable_t * p1) noexcept {
  try { return zeGetDriverExpProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zeGetDriverProcAddrTable(ze_api_version_t p0, ze_driver_dditable_t * p1) noexcept {
  try { return zeGetDriverProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zeGetEventExpProcAddrTable(ze_api_version_t p0, ze_event_exp_dditable_t * p1) noexcept {
  try { return zeGetEventExpProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zeGetEventPoolProcAddrTable(ze_api_version_t p0, ze_event_pool_dditable_t * p1) noexcept {
  try { return zeGetEventPoolProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zeGetEventProcAddrTable(ze_api_version_t p0, ze_event_dditable_t * p1) noexcept {
  try { return zeGetEventProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zeGetExecutableGraphProcAddrTable(ze_api_version_t p0, ze_executable_graph_dditable_t * p1) noexcept {
  try { return zeGetExecutableGraphProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zeGetFabricEdgeExpProcAddrTable(ze_api_version_t p0, ze_fabric_edge_exp_dditable_t * p1) noexcept {
  try { return zeGetFabricEdgeExpProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zeGetFabricVertexExpProcAddrTable(ze_api_version_t p0, ze_fabric_vertex_exp_dditable_t * p1) noexcept {
  try { return zeGetFabricVertexExpProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zeGetFenceProcAddrTable(ze_api_version_t p0, ze_fence_dditable_t * p1) noexcept {
  try { return zeGetFenceProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zeGetGlobalProcAddrTable(ze_api_version_t p0, ze_global_dditable_t * p1) noexcept {
  try { return zeGetGlobalProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zeGetGraphProcAddrTable(ze_api_version_t p0, ze_graph_dditable_t * p1) noexcept {
  try { return zeGetGraphProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zeGetImageExpProcAddrTable(ze_api_version_t p0, ze_image_exp_dditable_t * p1) noexcept {
  try { return zeGetImageExpProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zeGetImageProcAddrTable(ze_api_version_t p0, ze_image_dditable_t * p1) noexcept {
  try { return zeGetImageProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zeGetKernelExpProcAddrTable(ze_api_version_t p0, ze_kernel_exp_dditable_t * p1) noexcept {
  try { return zeGetKernelExpProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zeGetKernelProcAddrTable(ze_api_version_t p0, ze_kernel_dditable_t * p1) noexcept {
  try { return zeGetKernelProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zeGetMemExpProcAddrTable(ze_api_version_t p0, ze_mem_exp_dditable_t * p1) noexcept {
  try { return zeGetMemExpProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zeGetMemProcAddrTable(ze_api_version_t p0, ze_mem_dditable_t * p1) noexcept {
  try { return zeGetMemProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zeGetModuleBuildLogProcAddrTable(ze_api_version_t p0, ze_module_build_log_dditable_t * p1) noexcept {
  try { return zeGetModuleBuildLogProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zeGetModuleProcAddrTable(ze_api_version_t p0, ze_module_dditable_t * p1) noexcept {
  try { return zeGetModuleProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zeGetPhysicalMemProcAddrTable(ze_api_version_t p0, ze_physical_mem_dditable_t * p1) noexcept {
  try { return zeGetPhysicalMemProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zeGetRTASBuilderExpProcAddrTable(ze_api_version_t p0, ze_rtas_builder_exp_dditable_t * p1) noexcept {
  try { return zeGetRTASBuilderExpProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zeGetRTASBuilderProcAddrTable(ze_api_version_t p0, ze_rtas_builder_dditable_t * p1) noexcept {
  try { return zeGetRTASBuilderProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zeGetRTASParallelOperationExpProcAddrTable(ze_api_version_t p0, ze_rtas_parallel_operation_exp_dditable_t * p1) noexcept {
  try { return zeGetRTASParallelOperationExpProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zeGetRTASParallelOperationProcAddrTable(ze_api_version_t p0, ze_rtas_parallel_operation_dditable_t * p1) noexcept {
  try { return zeGetRTASParallelOperationProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zeGetSamplerProcAddrTable(ze_api_version_t p0, ze_sampler_dditable_t * p1) noexcept {
  try { return zeGetSamplerProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zeGetVirtualMemProcAddrTable(ze_api_version_t p0, ze_virtual_mem_dditable_t * p1) noexcept {
  try { return zeGetVirtualMemProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zeKernelSetGlobalOffsetExp(ze_kernel_handle_t p0, uint32_t p1, uint32_t p2, uint32_t p3) noexcept {
  try { return zeKernelSetGlobalOffsetExp(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zesGetDeviceExpProcAddrTable(ze_api_version_t p0, zes_device_exp_dditable_t * p1) noexcept {
  try { return zesGetDeviceExpProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zesGetDeviceProcAddrTable(ze_api_version_t p0, zes_device_dditable_t * p1) noexcept {
  try { return zesGetDeviceProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zesGetDiagnosticsProcAddrTable(ze_api_version_t p0, zes_diagnostics_dditable_t * p1) noexcept {
  try { return zesGetDiagnosticsProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zesGetDriverExpProcAddrTable(ze_api_version_t p0, zes_driver_exp_dditable_t * p1) noexcept {
  try { return zesGetDriverExpProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zesGetDriverProcAddrTable(ze_api_version_t p0, zes_driver_dditable_t * p1) noexcept {
  try { return zesGetDriverProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zesGetEngineProcAddrTable(ze_api_version_t p0, zes_engine_dditable_t * p1) noexcept {
  try { return zesGetEngineProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zesGetFabricPortProcAddrTable(ze_api_version_t p0, zes_fabric_port_dditable_t * p1) noexcept {
  try { return zesGetFabricPortProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zesGetFanProcAddrTable(ze_api_version_t p0, zes_fan_dditable_t * p1) noexcept {
  try { return zesGetFanProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zesGetFirmwareExpProcAddrTable(ze_api_version_t p0, zes_firmware_exp_dditable_t * p1) noexcept {
  try { return zesGetFirmwareExpProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zesGetFirmwareProcAddrTable(ze_api_version_t p0, zes_firmware_dditable_t * p1) noexcept {
  try { return zesGetFirmwareProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zesGetFrequencyProcAddrTable(ze_api_version_t p0, zes_frequency_dditable_t * p1) noexcept {
  try { return zesGetFrequencyProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zesGetGlobalProcAddrTable(ze_api_version_t p0, zes_global_dditable_t * p1) noexcept {
  try { return zesGetGlobalProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zesGetLedProcAddrTable(ze_api_version_t p0, zes_led_dditable_t * p1) noexcept {
  try { return zesGetLedProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zesGetMemoryProcAddrTable(ze_api_version_t p0, zes_memory_dditable_t * p1) noexcept {
  try { return zesGetMemoryProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zesGetOverclockProcAddrTable(ze_api_version_t p0, zes_overclock_dditable_t * p1) noexcept {
  try { return zesGetOverclockProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zesGetPerformanceFactorProcAddrTable(ze_api_version_t p0, zes_performance_factor_dditable_t * p1) noexcept {
  try { return zesGetPerformanceFactorProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zesGetPowerProcAddrTable(ze_api_version_t p0, zes_power_dditable_t * p1) noexcept {
  try { return zesGetPowerProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zesGetPsuProcAddrTable(ze_api_version_t p0, zes_psu_dditable_t * p1) noexcept {
  try { return zesGetPsuProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zesGetRasExpProcAddrTable(ze_api_version_t p0, zes_ras_exp_dditable_t * p1) noexcept {
  try { return zesGetRasExpProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zesGetRasProcAddrTable(ze_api_version_t p0, zes_ras_dditable_t * p1) noexcept {
  try { return zesGetRasProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zesGetSchedulerProcAddrTable(ze_api_version_t p0, zes_scheduler_dditable_t * p1) noexcept {
  try { return zesGetSchedulerProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zesGetStandbyProcAddrTable(ze_api_version_t p0, zes_standby_dditable_t * p1) noexcept {
  try { return zesGetStandbyProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zesGetTemperatureProcAddrTable(ze_api_version_t p0, zes_temperature_dditable_t * p1) noexcept {
  try { return zesGetTemperatureProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zesGetVFManagementExpProcAddrTable(ze_api_version_t p0, zes_vf_management_exp_dditable_t * p1) noexcept {
  try { return zesGetVFManagementExpProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zetGetCommandListExpProcAddrTable(ze_api_version_t p0, zet_command_list_exp_dditable_t * p1) noexcept {
  try { return zetGetCommandListExpProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zetGetCommandListProcAddrTable(ze_api_version_t p0, zet_command_list_dditable_t * p1) noexcept {
  try { return zetGetCommandListProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zetGetContextProcAddrTable(ze_api_version_t p0, zet_context_dditable_t * p1) noexcept {
  try { return zetGetContextProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zetGetDebugProcAddrTable(ze_api_version_t p0, zet_debug_dditable_t * p1) noexcept {
  try { return zetGetDebugProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zetGetDeviceExpProcAddrTable(ze_api_version_t p0, zet_device_exp_dditable_t * p1) noexcept {
  try { return zetGetDeviceExpProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zetGetDeviceProcAddrTable(ze_api_version_t p0, zet_device_dditable_t * p1) noexcept {
  try { return zetGetDeviceProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zetGetKernelProcAddrTable(ze_api_version_t p0, zet_kernel_dditable_t * p1) noexcept {
  try { return zetGetKernelProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zetGetMetricDecoderExpProcAddrTable(ze_api_version_t p0, zet_metric_decoder_exp_dditable_t * p1) noexcept {
  try { return zetGetMetricDecoderExpProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zetGetMetricExpProcAddrTable(ze_api_version_t p0, zet_metric_exp_dditable_t * p1) noexcept {
  try { return zetGetMetricExpProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zetGetMetricGroupExpProcAddrTable(ze_api_version_t p0, zet_metric_group_exp_dditable_t * p1) noexcept {
  try { return zetGetMetricGroupExpProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zetGetMetricGroupProcAddrTable(ze_api_version_t p0, zet_metric_group_dditable_t * p1) noexcept {
  try { return zetGetMetricGroupProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zetGetMetricProcAddrTable(ze_api_version_t p0, zet_metric_dditable_t * p1) noexcept {
  try { return zetGetMetricProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zetGetMetricProgrammableExpProcAddrTable(ze_api_version_t p0, zet_metric_programmable_exp_dditable_t * p1) noexcept {
  try { return zetGetMetricProgrammableExpProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zetGetMetricQueryPoolProcAddrTable(ze_api_version_t p0, zet_metric_query_pool_dditable_t * p1) noexcept {
  try { return zetGetMetricQueryPoolProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zetGetMetricQueryProcAddrTable(ze_api_version_t p0, zet_metric_query_dditable_t * p1) noexcept {
  try { return zetGetMetricQueryProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zetGetMetricStreamerProcAddrTable(ze_api_version_t p0, zet_metric_streamer_dditable_t * p1) noexcept {
  try { return zetGetMetricStreamerProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zetGetMetricTracerExpProcAddrTable(ze_api_version_t p0, zet_metric_tracer_exp_dditable_t * p1) noexcept {
  try { return zetGetMetricTracerExpProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zetGetModuleProcAddrTable(ze_api_version_t p0, zet_module_dditable_t * p1) noexcept {
  try { return zetGetModuleProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}

ze_result_t gemstone_boundary_zetGetTracerExpProcAddrTable(ze_api_version_t p0, zet_tracer_exp_dditable_t * p1) noexcept {
  try { return zetGetTracerExpProcAddrTable(p0, p1); } catch (...) { return gemstone::boundary::failure<ze_result_t>(ZE_RESULT_ERROR_OUT_OF_HOST_MEMORY, ZE_RESULT_ERROR_UNKNOWN); }
}




}
