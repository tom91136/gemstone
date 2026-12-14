/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#include <gemstone/boundary.hpp>

#include "gemstone_amd_smi_boundaries.h"

extern "C" {
void gemstone_boundary_amdsmi_free_name_value_pairs(void * p0) noexcept {
  try { amdsmi_free_name_value_pairs(p0); } catch (...) { gemstone::boundary::unreportable(); }
}

amdsmi_status_t gemstone_boundary_amdsmi_get_clock_info(amdsmi_processor_handle p0, amdsmi_clk_type_t p1, amdsmi_clk_info_t * p2) noexcept {
  try { return amdsmi_get_clock_info(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<amdsmi_status_t>(AMDSMI_STATUS_OUT_OF_RESOURCES, AMDSMI_STATUS_UNKNOWN_ERROR); }
}

amdsmi_status_t gemstone_boundary_amdsmi_get_gpu_asic_info(amdsmi_processor_handle p0, amdsmi_asic_info_t * p1) noexcept {
  try { return amdsmi_get_gpu_asic_info(p0, p1); } catch (...) { return gemstone::boundary::failure<amdsmi_status_t>(AMDSMI_STATUS_OUT_OF_RESOURCES, AMDSMI_STATUS_UNKNOWN_ERROR); }
}

amdsmi_status_t gemstone_boundary_amdsmi_get_gpu_bdf_id(amdsmi_processor_handle p0, uint64_t * p1) noexcept {
  try { return amdsmi_get_gpu_bdf_id(p0, p1); } catch (...) { return gemstone::boundary::failure<amdsmi_status_t>(AMDSMI_STATUS_OUT_OF_RESOURCES, AMDSMI_STATUS_UNKNOWN_ERROR); }
}

amdsmi_status_t gemstone_boundary_amdsmi_get_gpu_board_info(amdsmi_processor_handle p0, amdsmi_board_info_t * p1) noexcept {
  try { return amdsmi_get_gpu_board_info(p0, p1); } catch (...) { return gemstone::boundary::failure<amdsmi_status_t>(AMDSMI_STATUS_OUT_OF_RESOURCES, AMDSMI_STATUS_UNKNOWN_ERROR); }
}

amdsmi_status_t gemstone_boundary_amdsmi_get_gpu_busy_percent(amdsmi_processor_handle p0, uint32_t * p1) noexcept {
  try { return amdsmi_get_gpu_busy_percent(p0, p1); } catch (...) { return gemstone::boundary::failure<amdsmi_status_t>(AMDSMI_STATUS_OUT_OF_RESOURCES, AMDSMI_STATUS_UNKNOWN_ERROR); }
}

amdsmi_status_t gemstone_boundary_amdsmi_get_gpu_compute_process_info(amdsmi_process_info_t * p0, uint32_t * p1) noexcept {
  try { return amdsmi_get_gpu_compute_process_info(p0, p1); } catch (...) { return gemstone::boundary::failure<amdsmi_status_t>(AMDSMI_STATUS_OUT_OF_RESOURCES, AMDSMI_STATUS_UNKNOWN_ERROR); }
}

amdsmi_status_t gemstone_boundary_amdsmi_get_gpu_device_bdf(amdsmi_processor_handle p0, amdsmi_bdf_t * p1) noexcept {
  try { return amdsmi_get_gpu_device_bdf(p0, p1); } catch (...) { return gemstone::boundary::failure<amdsmi_status_t>(AMDSMI_STATUS_OUT_OF_RESOURCES, AMDSMI_STATUS_UNKNOWN_ERROR); }
}

amdsmi_status_t gemstone_boundary_amdsmi_get_gpu_device_uuid(amdsmi_processor_handle p0, unsigned int * p1, char * p2) noexcept {
  try { return amdsmi_get_gpu_device_uuid(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<amdsmi_status_t>(AMDSMI_STATUS_OUT_OF_RESOURCES, AMDSMI_STATUS_UNKNOWN_ERROR); }
}

amdsmi_status_t gemstone_boundary_amdsmi_get_gpu_driver_info(amdsmi_processor_handle p0, amdsmi_driver_info_t * p1) noexcept {
  try { return amdsmi_get_gpu_driver_info(p0, p1); } catch (...) { return gemstone::boundary::failure<amdsmi_status_t>(AMDSMI_STATUS_OUT_OF_RESOURCES, AMDSMI_STATUS_UNKNOWN_ERROR); }
}

amdsmi_status_t gemstone_boundary_amdsmi_get_gpu_kfd_info(amdsmi_processor_handle p0, amdsmi_kfd_info_t * p1) noexcept {
  try { return amdsmi_get_gpu_kfd_info(p0, p1); } catch (...) { return gemstone::boundary::failure<amdsmi_status_t>(AMDSMI_STATUS_OUT_OF_RESOURCES, AMDSMI_STATUS_UNKNOWN_ERROR); }
}

amdsmi_status_t gemstone_boundary_amdsmi_get_gpu_memory_total(amdsmi_processor_handle p0, amdsmi_memory_type_t p1, uint64_t * p2) noexcept {
  try { return amdsmi_get_gpu_memory_total(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<amdsmi_status_t>(AMDSMI_STATUS_OUT_OF_RESOURCES, AMDSMI_STATUS_UNKNOWN_ERROR); }
}

amdsmi_status_t gemstone_boundary_amdsmi_get_gpu_memory_usage(amdsmi_processor_handle p0, amdsmi_memory_type_t p1, uint64_t * p2) noexcept {
  try { return amdsmi_get_gpu_memory_usage(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<amdsmi_status_t>(AMDSMI_STATUS_OUT_OF_RESOURCES, AMDSMI_STATUS_UNKNOWN_ERROR); }
}

amdsmi_status_t gemstone_boundary_amdsmi_get_gpu_pci_bandwidth(amdsmi_processor_handle p0, amdsmi_pcie_bandwidth_t * p1) noexcept {
  try { return amdsmi_get_gpu_pci_bandwidth(p0, p1); } catch (...) { return gemstone::boundary::failure<amdsmi_status_t>(AMDSMI_STATUS_OUT_OF_RESOURCES, AMDSMI_STATUS_UNKNOWN_ERROR); }
}

amdsmi_status_t gemstone_boundary_amdsmi_get_gpu_process_list(amdsmi_processor_handle p0, uint32_t * p1, amdsmi_proc_info_t * p2) noexcept {
  try { return amdsmi_get_gpu_process_list(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<amdsmi_status_t>(AMDSMI_STATUS_OUT_OF_RESOURCES, AMDSMI_STATUS_UNKNOWN_ERROR); }
}

amdsmi_status_t gemstone_boundary_amdsmi_get_gpu_revision(amdsmi_processor_handle p0, uint16_t * p1) noexcept {
  try { return amdsmi_get_gpu_revision(p0, p1); } catch (...) { return gemstone::boundary::failure<amdsmi_status_t>(AMDSMI_STATUS_OUT_OF_RESOURCES, AMDSMI_STATUS_UNKNOWN_ERROR); }
}

amdsmi_status_t gemstone_boundary_amdsmi_get_gpu_subsystem_id(amdsmi_processor_handle p0, uint16_t * p1) noexcept {
  try { return amdsmi_get_gpu_subsystem_id(p0, p1); } catch (...) { return gemstone::boundary::failure<amdsmi_status_t>(AMDSMI_STATUS_OUT_OF_RESOURCES, AMDSMI_STATUS_UNKNOWN_ERROR); }
}

amdsmi_status_t gemstone_boundary_amdsmi_get_gpu_vbios_info(amdsmi_processor_handle p0, amdsmi_vbios_info_t * p1) noexcept {
  try { return amdsmi_get_gpu_vbios_info(p0, p1); } catch (...) { return gemstone::boundary::failure<amdsmi_status_t>(AMDSMI_STATUS_OUT_OF_RESOURCES, AMDSMI_STATUS_UNKNOWN_ERROR); }
}

amdsmi_status_t gemstone_boundary_amdsmi_get_gpu_vram_info(amdsmi_processor_handle p0, amdsmi_vram_info_t * p1) noexcept {
  try { return amdsmi_get_gpu_vram_info(p0, p1); } catch (...) { return gemstone::boundary::failure<amdsmi_status_t>(AMDSMI_STATUS_OUT_OF_RESOURCES, AMDSMI_STATUS_UNKNOWN_ERROR); }
}

amdsmi_status_t gemstone_boundary_amdsmi_get_gpu_vram_usage(amdsmi_processor_handle p0, amdsmi_vram_usage_t * p1) noexcept {
  try { return amdsmi_get_gpu_vram_usage(p0, p1); } catch (...) { return gemstone::boundary::failure<amdsmi_status_t>(AMDSMI_STATUS_OUT_OF_RESOURCES, AMDSMI_STATUS_UNKNOWN_ERROR); }
}

amdsmi_status_t gemstone_boundary_amdsmi_get_lib_version(amdsmi_version_t * p0) noexcept {
  try { return amdsmi_get_lib_version(p0); } catch (...) { return gemstone::boundary::failure<amdsmi_status_t>(AMDSMI_STATUS_OUT_OF_RESOURCES, AMDSMI_STATUS_UNKNOWN_ERROR); }
}

amdsmi_status_t gemstone_boundary_amdsmi_get_pcie_info(amdsmi_processor_handle p0, amdsmi_pcie_info_t * p1) noexcept {
  try { return amdsmi_get_pcie_info(p0, p1); } catch (...) { return gemstone::boundary::failure<amdsmi_status_t>(AMDSMI_STATUS_OUT_OF_RESOURCES, AMDSMI_STATUS_UNKNOWN_ERROR); }
}

amdsmi_status_t gemstone_boundary_amdsmi_get_power_info(amdsmi_processor_handle p0, amdsmi_power_info_t * p1) noexcept {
  try { return amdsmi_get_power_info(p0, p1); } catch (...) { return gemstone::boundary::failure<amdsmi_status_t>(AMDSMI_STATUS_OUT_OF_RESOURCES, AMDSMI_STATUS_UNKNOWN_ERROR); }
}

amdsmi_status_t gemstone_boundary_amdsmi_get_processor_handle_from_bdf(amdsmi_bdf_t p0, amdsmi_processor_handle * p1) noexcept {
  try { return amdsmi_get_processor_handle_from_bdf(p0, p1); } catch (...) { return gemstone::boundary::failure<amdsmi_status_t>(AMDSMI_STATUS_OUT_OF_RESOURCES, AMDSMI_STATUS_UNKNOWN_ERROR); }
}

amdsmi_status_t gemstone_boundary_amdsmi_get_processor_handles(amdsmi_socket_handle p0, uint32_t * p1, amdsmi_processor_handle * p2) noexcept {
  try { return amdsmi_get_processor_handles(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<amdsmi_status_t>(AMDSMI_STATUS_OUT_OF_RESOURCES, AMDSMI_STATUS_UNKNOWN_ERROR); }
}

amdsmi_status_t gemstone_boundary_amdsmi_get_processor_type(amdsmi_processor_handle p0, processor_type_t * p1) noexcept {
  try { return amdsmi_get_processor_type(p0, p1); } catch (...) { return gemstone::boundary::failure<amdsmi_status_t>(AMDSMI_STATUS_OUT_OF_RESOURCES, AMDSMI_STATUS_UNKNOWN_ERROR); }
}

amdsmi_status_t gemstone_boundary_amdsmi_get_socket_handles(uint32_t * p0, amdsmi_socket_handle * p1) noexcept {
  try { return amdsmi_get_socket_handles(p0, p1); } catch (...) { return gemstone::boundary::failure<amdsmi_status_t>(AMDSMI_STATUS_OUT_OF_RESOURCES, AMDSMI_STATUS_UNKNOWN_ERROR); }
}

amdsmi_status_t gemstone_boundary_amdsmi_get_socket_info(amdsmi_socket_handle p0, size_t p1, char * p2) noexcept {
  try { return amdsmi_get_socket_info(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<amdsmi_status_t>(AMDSMI_STATUS_OUT_OF_RESOURCES, AMDSMI_STATUS_UNKNOWN_ERROR); }
}

amdsmi_status_t gemstone_boundary_amdsmi_get_temp_metric(amdsmi_processor_handle p0, amdsmi_temperature_type_t p1, amdsmi_temperature_metric_t p2, int64_t * p3) noexcept {
  try { return amdsmi_get_temp_metric(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<amdsmi_status_t>(AMDSMI_STATUS_OUT_OF_RESOURCES, AMDSMI_STATUS_UNKNOWN_ERROR); }
}

amdsmi_status_t gemstone_boundary_amdsmi_init(uint64_t p0) noexcept {
  try { return amdsmi_init(p0); } catch (...) { return gemstone::boundary::failure<amdsmi_status_t>(AMDSMI_STATUS_OUT_OF_RESOURCES, AMDSMI_STATUS_UNKNOWN_ERROR); }
}

amdsmi_status_t gemstone_boundary_amdsmi_shut_down() noexcept {
  try { return amdsmi_shut_down(); } catch (...) { return gemstone::boundary::failure<amdsmi_status_t>(AMDSMI_STATUS_OUT_OF_RESOURCES, AMDSMI_STATUS_UNKNOWN_ERROR); }
}

amdsmi_status_t gemstone_boundary_amdsmi_status_code_to_string(amdsmi_status_t p0, const char ** p1) noexcept {
  try { return amdsmi_status_code_to_string(p0, p1); } catch (...) { return gemstone::boundary::failure<amdsmi_status_t>(AMDSMI_STATUS_OUT_OF_RESOURCES, AMDSMI_STATUS_UNKNOWN_ERROR); }
}




}
