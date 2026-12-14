/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#pragma once

#include <gemstone/export.h>

#include "gemstone_rocm_smi_impl_names.h"

extern "C" {
rsmi_status_t gemstone_boundary_rsmi_compute_process_gpus_get(uint32_t, uint32_t *, uint32_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_compute_process_gpus_get") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_compute_process_info_by_device_get(uint32_t, uint32_t, rsmi_process_info_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_compute_process_info_by_device_get") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_compute_process_info_by_pid_get(uint32_t, rsmi_process_info_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_compute_process_info_by_pid_get") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_compute_process_info_get(rsmi_process_info_t *, uint32_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_compute_process_info_get") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_dev_brand_get(uint32_t, char *, uint32_t) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_dev_brand_get") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_dev_busy_percent_get(uint32_t, uint32_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_dev_busy_percent_get") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_dev_drm_render_minor_get(uint32_t, uint32_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_dev_drm_render_minor_get") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_dev_fan_speed_get(uint32_t, uint32_t, int64_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_dev_fan_speed_get") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_dev_gpu_clk_freq_get(uint32_t, rsmi_clk_type_t, rsmi_frequencies_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_dev_gpu_clk_freq_get") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_dev_guid_get(uint32_t, uint64_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_dev_guid_get") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_dev_id_get(uint32_t, uint16_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_dev_id_get") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_dev_market_name_get(uint32_t, char *, uint32_t) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_dev_market_name_get") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_dev_memory_busy_percent_get(uint32_t, uint32_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_dev_memory_busy_percent_get") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_dev_memory_total_get(uint32_t, rsmi_memory_type_t, uint64_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_dev_memory_total_get") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_dev_memory_usage_get(uint32_t, rsmi_memory_type_t, uint64_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_dev_memory_usage_get") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_dev_name_get(uint32_t, char *, size_t) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_dev_name_get") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_dev_node_id_get(uint32_t, uint32_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_dev_node_id_get") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_dev_partition_id_get(uint32_t, uint32_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_dev_partition_id_get") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_dev_pci_bandwidth_get(uint32_t, rsmi_pcie_bandwidth_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_dev_pci_bandwidth_get") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_dev_pci_id_get(uint32_t, uint64_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_dev_pci_id_get") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_dev_power_get(uint32_t, uint64_t *, RSMI_POWER_TYPE *) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_dev_power_get") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_dev_revision_get(uint32_t, uint16_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_dev_revision_get") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_dev_sku_get(uint32_t, uint16_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_dev_sku_get") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_dev_subsystem_id_get(uint32_t, uint16_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_dev_subsystem_id_get") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_dev_subsystem_name_get(uint32_t, char *, size_t) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_dev_subsystem_name_get") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_dev_subsystem_vendor_id_get(uint32_t, uint16_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_dev_subsystem_vendor_id_get") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_dev_target_graphics_version_get(uint32_t, uint64_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_dev_target_graphics_version_get") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_dev_temp_metric_get(uint32_t, uint32_t, rsmi_temperature_metric_t, int64_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_dev_temp_metric_get") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_dev_unique_id_get(uint32_t, uint64_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_dev_unique_id_get") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_dev_vbios_version_get(uint32_t, char *, uint32_t) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_dev_vbios_version_get") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_dev_vendor_id_get(uint32_t, uint16_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_dev_vendor_id_get") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_dev_vendor_name_get(uint32_t, char *, size_t) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_dev_vendor_name_get") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_dev_volt_metric_get(uint32_t, rsmi_voltage_type_t, rsmi_voltage_metric_t, int64_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_dev_volt_metric_get") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_dev_xgmi_error_status(uint32_t, rsmi_xgmi_status_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_dev_xgmi_error_status") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_init(uint64_t) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_init") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_num_monitor_devices(uint32_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_num_monitor_devices") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_shut_down() noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_shut_down") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_status_string(rsmi_status_t, const char **) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_status_string") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_version_get(rsmi_version_t *) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_version_get") GEMSTONE_PUBLIC_API;
rsmi_status_t gemstone_boundary_rsmi_version_str_get(rsmi_sw_component_t, char *, uint32_t) noexcept __asm__(GEMSTONE_ASM_PREFIX "rsmi_version_str_get") GEMSTONE_PUBLIC_API;
}
