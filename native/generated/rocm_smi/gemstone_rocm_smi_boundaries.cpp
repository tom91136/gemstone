/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#include <gemstone/boundary.hpp>

#include "gemstone_rocm_smi_boundaries.h"

extern "C" {
rsmi_status_t gemstone_boundary_rsmi_compute_process_gpus_get(uint32_t p0, uint32_t * p1, uint32_t * p2) noexcept {
  try { return rsmi_compute_process_gpus_get(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_compute_process_info_by_device_get(uint32_t p0, uint32_t p1, rsmi_process_info_t * p2) noexcept {
  try { return rsmi_compute_process_info_by_device_get(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_compute_process_info_by_pid_get(uint32_t p0, rsmi_process_info_t * p1) noexcept {
  try { return rsmi_compute_process_info_by_pid_get(p0, p1); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_compute_process_info_get(rsmi_process_info_t * p0, uint32_t * p1) noexcept {
  try { return rsmi_compute_process_info_get(p0, p1); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_dev_brand_get(uint32_t p0, char * p1, uint32_t p2) noexcept {
  try { return rsmi_dev_brand_get(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_dev_busy_percent_get(uint32_t p0, uint32_t * p1) noexcept {
  try { return rsmi_dev_busy_percent_get(p0, p1); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_dev_drm_render_minor_get(uint32_t p0, uint32_t * p1) noexcept {
  try { return rsmi_dev_drm_render_minor_get(p0, p1); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_dev_fan_speed_get(uint32_t p0, uint32_t p1, int64_t * p2) noexcept {
  try { return rsmi_dev_fan_speed_get(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_dev_gpu_clk_freq_get(uint32_t p0, rsmi_clk_type_t p1, rsmi_frequencies_t * p2) noexcept {
  try { return rsmi_dev_gpu_clk_freq_get(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_dev_guid_get(uint32_t p0, uint64_t * p1) noexcept {
  try { return rsmi_dev_guid_get(p0, p1); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_dev_id_get(uint32_t p0, uint16_t * p1) noexcept {
  try { return rsmi_dev_id_get(p0, p1); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_dev_market_name_get(uint32_t p0, char * p1, uint32_t p2) noexcept {
  try { return rsmi_dev_market_name_get(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_dev_memory_busy_percent_get(uint32_t p0, uint32_t * p1) noexcept {
  try { return rsmi_dev_memory_busy_percent_get(p0, p1); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_dev_memory_total_get(uint32_t p0, rsmi_memory_type_t p1, uint64_t * p2) noexcept {
  try { return rsmi_dev_memory_total_get(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_dev_memory_usage_get(uint32_t p0, rsmi_memory_type_t p1, uint64_t * p2) noexcept {
  try { return rsmi_dev_memory_usage_get(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_dev_name_get(uint32_t p0, char * p1, size_t p2) noexcept {
  try { return rsmi_dev_name_get(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_dev_node_id_get(uint32_t p0, uint32_t * p1) noexcept {
  try { return rsmi_dev_node_id_get(p0, p1); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_dev_partition_id_get(uint32_t p0, uint32_t * p1) noexcept {
  try { return rsmi_dev_partition_id_get(p0, p1); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_dev_pci_bandwidth_get(uint32_t p0, rsmi_pcie_bandwidth_t * p1) noexcept {
  try { return rsmi_dev_pci_bandwidth_get(p0, p1); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_dev_pci_id_get(uint32_t p0, uint64_t * p1) noexcept {
  try { return rsmi_dev_pci_id_get(p0, p1); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_dev_power_get(uint32_t p0, uint64_t * p1, RSMI_POWER_TYPE * p2) noexcept {
  try { return rsmi_dev_power_get(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_dev_revision_get(uint32_t p0, uint16_t * p1) noexcept {
  try { return rsmi_dev_revision_get(p0, p1); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_dev_sku_get(uint32_t p0, uint16_t * p1) noexcept {
  try { return rsmi_dev_sku_get(p0, p1); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_dev_subsystem_id_get(uint32_t p0, uint16_t * p1) noexcept {
  try { return rsmi_dev_subsystem_id_get(p0, p1); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_dev_subsystem_name_get(uint32_t p0, char * p1, size_t p2) noexcept {
  try { return rsmi_dev_subsystem_name_get(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_dev_subsystem_vendor_id_get(uint32_t p0, uint16_t * p1) noexcept {
  try { return rsmi_dev_subsystem_vendor_id_get(p0, p1); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_dev_target_graphics_version_get(uint32_t p0, uint64_t * p1) noexcept {
  try { return rsmi_dev_target_graphics_version_get(p0, p1); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_dev_temp_metric_get(uint32_t p0, uint32_t p1, rsmi_temperature_metric_t p2, int64_t * p3) noexcept {
  try { return rsmi_dev_temp_metric_get(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_dev_unique_id_get(uint32_t p0, uint64_t * p1) noexcept {
  try { return rsmi_dev_unique_id_get(p0, p1); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_dev_vbios_version_get(uint32_t p0, char * p1, uint32_t p2) noexcept {
  try { return rsmi_dev_vbios_version_get(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_dev_vendor_id_get(uint32_t p0, uint16_t * p1) noexcept {
  try { return rsmi_dev_vendor_id_get(p0, p1); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_dev_vendor_name_get(uint32_t p0, char * p1, size_t p2) noexcept {
  try { return rsmi_dev_vendor_name_get(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_dev_volt_metric_get(uint32_t p0, rsmi_voltage_type_t p1, rsmi_voltage_metric_t p2, int64_t * p3) noexcept {
  try { return rsmi_dev_volt_metric_get(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_dev_xgmi_error_status(uint32_t p0, rsmi_xgmi_status_t * p1) noexcept {
  try { return rsmi_dev_xgmi_error_status(p0, p1); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_init(uint64_t p0) noexcept {
  try { return rsmi_init(p0); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_num_monitor_devices(uint32_t * p0) noexcept {
  try { return rsmi_num_monitor_devices(p0); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_shut_down() noexcept {
  try { return rsmi_shut_down(); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_status_string(rsmi_status_t p0, const char ** p1) noexcept {
  try { return rsmi_status_string(p0, p1); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_version_get(rsmi_version_t * p0) noexcept {
  try { return rsmi_version_get(p0); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}

rsmi_status_t gemstone_boundary_rsmi_version_str_get(rsmi_sw_component_t p0, char * p1, uint32_t p2) noexcept {
  try { return rsmi_version_str_get(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<rsmi_status_t>(RSMI_STATUS_OUT_OF_RESOURCES, RSMI_STATUS_UNKNOWN_ERROR); }
}




}
