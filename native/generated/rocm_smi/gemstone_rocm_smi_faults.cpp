/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#include <boundary_faults.hpp>
#include <rocm_smi/rocm_smi.h>

#ifndef GEMSTONE_FAULT_LABEL
  #error "GEMSTONE_FAULT_LABEL selects the symbol prefix the faulting functions take"
#endif

extern "C" {
rsmi_status_t gemstone_fault_rsmi_compute_process_gpus_get(uint32_t, uint32_t *,
                                                           uint32_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                  "rsmi_compute_process_gpus_get"));
rsmi_status_t gemstone_fault_rsmi_compute_process_gpus_get(uint32_t, uint32_t *, uint32_t *) { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_compute_process_info_by_device_get(uint32_t, uint32_t, rsmi_process_info_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "rsmi_compute_process_info_by_device_get"));
rsmi_status_t gemstone_fault_rsmi_compute_process_info_by_device_get(uint32_t, uint32_t, rsmi_process_info_t *) {
  gemstone::fault::raise();
}
rsmi_status_t gemstone_fault_rsmi_compute_process_info_by_pid_get(uint32_t, rsmi_process_info_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "rsmi_compute_process_info_by_pid_get"));
rsmi_status_t gemstone_fault_rsmi_compute_process_info_by_pid_get(uint32_t, rsmi_process_info_t *) { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_compute_process_info_get(rsmi_process_info_t *,
                                                           uint32_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                  "rsmi_compute_process_info_get"));
rsmi_status_t gemstone_fault_rsmi_compute_process_info_get(rsmi_process_info_t *, uint32_t *) { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_dev_brand_get(uint32_t, char *,
                                                uint32_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "rsmi_dev_brand_get"));
rsmi_status_t gemstone_fault_rsmi_dev_brand_get(uint32_t, char *, uint32_t) { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_dev_busy_percent_get(uint32_t, uint32_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                        "rsmi_dev_busy_percent_get"));
rsmi_status_t gemstone_fault_rsmi_dev_busy_percent_get(uint32_t, uint32_t *) { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_dev_drm_render_minor_get(uint32_t,
                                                           uint32_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                  "rsmi_dev_drm_render_minor_get"));
rsmi_status_t gemstone_fault_rsmi_dev_drm_render_minor_get(uint32_t, uint32_t *) { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_dev_fan_speed_get(uint32_t, uint32_t,
                                                    int64_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "rsmi_dev_fan_speed_get"));
rsmi_status_t gemstone_fault_rsmi_dev_fan_speed_get(uint32_t, uint32_t, int64_t *) { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_dev_gpu_clk_freq_get(uint32_t, rsmi_clk_type_t,
                                                       rsmi_frequencies_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                        "rsmi_dev_gpu_clk_freq_get"));
rsmi_status_t gemstone_fault_rsmi_dev_gpu_clk_freq_get(uint32_t, rsmi_clk_type_t, rsmi_frequencies_t *) { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_dev_guid_get(uint32_t, uint64_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "rsmi_dev_guid_get"));
rsmi_status_t gemstone_fault_rsmi_dev_guid_get(uint32_t, uint64_t *) { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_dev_id_get(uint32_t, uint16_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "rsmi_dev_id_get"));
rsmi_status_t gemstone_fault_rsmi_dev_id_get(uint32_t, uint16_t *) { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_dev_market_name_get(uint32_t, char *, uint32_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                             "rsmi_dev_market_name_get"));
rsmi_status_t gemstone_fault_rsmi_dev_market_name_get(uint32_t, char *, uint32_t) { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_dev_memory_busy_percent_get(uint32_t,
                                                              uint32_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                     "rsmi_dev_memory_busy_percent_get"));
rsmi_status_t gemstone_fault_rsmi_dev_memory_busy_percent_get(uint32_t, uint32_t *) { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_dev_memory_total_get(uint32_t, rsmi_memory_type_t,
                                                       uint64_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                              "rsmi_dev_memory_total_get"));
rsmi_status_t gemstone_fault_rsmi_dev_memory_total_get(uint32_t, rsmi_memory_type_t, uint64_t *) { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_dev_memory_usage_get(uint32_t, rsmi_memory_type_t,
                                                       uint64_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                              "rsmi_dev_memory_usage_get"));
rsmi_status_t gemstone_fault_rsmi_dev_memory_usage_get(uint32_t, rsmi_memory_type_t, uint64_t *) { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_dev_name_get(uint32_t, char *,
                                               size_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "rsmi_dev_name_get"));
rsmi_status_t gemstone_fault_rsmi_dev_name_get(uint32_t, char *, size_t) { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_dev_node_id_get(uint32_t,
                                                  uint32_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "rsmi_dev_node_id_get"));
rsmi_status_t gemstone_fault_rsmi_dev_node_id_get(uint32_t, uint32_t *) { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_dev_partition_id_get(uint32_t, uint32_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                        "rsmi_dev_partition_id_get"));
rsmi_status_t gemstone_fault_rsmi_dev_partition_id_get(uint32_t, uint32_t *) { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_dev_pci_bandwidth_get(uint32_t,
                                                        rsmi_pcie_bandwidth_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                            "rsmi_dev_pci_bandwidth_get"));
rsmi_status_t gemstone_fault_rsmi_dev_pci_bandwidth_get(uint32_t, rsmi_pcie_bandwidth_t *) { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_dev_pci_id_get(uint32_t,
                                                 uint64_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "rsmi_dev_pci_id_get"));
rsmi_status_t gemstone_fault_rsmi_dev_pci_id_get(uint32_t, uint64_t *) { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_dev_power_get(uint32_t, uint64_t *,
                                                RSMI_POWER_TYPE *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "rsmi_dev_power_get"));
rsmi_status_t gemstone_fault_rsmi_dev_power_get(uint32_t, uint64_t *, RSMI_POWER_TYPE *) { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_dev_revision_get(uint32_t,
                                                   uint16_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "rsmi_dev_revision_get"));
rsmi_status_t gemstone_fault_rsmi_dev_revision_get(uint32_t, uint16_t *) { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_dev_sku_get(uint32_t, uint16_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "rsmi_dev_sku_get"));
rsmi_status_t gemstone_fault_rsmi_dev_sku_get(uint32_t, uint16_t *) { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_dev_subsystem_id_get(uint32_t, uint16_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                        "rsmi_dev_subsystem_id_get"));
rsmi_status_t gemstone_fault_rsmi_dev_subsystem_id_get(uint32_t, uint16_t *) { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_dev_subsystem_name_get(uint32_t, char *,
                                                         size_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                            "rsmi_dev_subsystem_name_get"));
rsmi_status_t gemstone_fault_rsmi_dev_subsystem_name_get(uint32_t, char *, size_t) { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_dev_subsystem_vendor_id_get(uint32_t,
                                                              uint16_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                     "rsmi_dev_subsystem_vendor_id_get"));
rsmi_status_t gemstone_fault_rsmi_dev_subsystem_vendor_id_get(uint32_t, uint16_t *) { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_dev_target_graphics_version_get(uint32_t, uint64_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "rsmi_dev_target_graphics_version_get"));
rsmi_status_t gemstone_fault_rsmi_dev_target_graphics_version_get(uint32_t, uint64_t *) { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_dev_temp_metric_get(uint32_t, uint32_t, rsmi_temperature_metric_t,
                                                      int64_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                            "rsmi_dev_temp_metric_get"));
rsmi_status_t gemstone_fault_rsmi_dev_temp_metric_get(uint32_t, uint32_t, rsmi_temperature_metric_t, int64_t *) {
  gemstone::fault::raise();
}
rsmi_status_t gemstone_fault_rsmi_dev_unique_id_get(uint32_t,
                                                    uint64_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "rsmi_dev_unique_id_get"));
rsmi_status_t gemstone_fault_rsmi_dev_unique_id_get(uint32_t, uint64_t *) { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_dev_vendor_id_get(uint32_t,
                                                    uint16_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "rsmi_dev_vendor_id_get"));
rsmi_status_t gemstone_fault_rsmi_dev_vendor_id_get(uint32_t, uint16_t *) { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_dev_vendor_name_get(uint32_t, char *,
                                                      size_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "rsmi_dev_vendor_name_get"));
rsmi_status_t gemstone_fault_rsmi_dev_vendor_name_get(uint32_t, char *, size_t) { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_dev_volt_metric_get(uint32_t, rsmi_voltage_type_t, rsmi_voltage_metric_t,
                                                      int64_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                            "rsmi_dev_volt_metric_get"));
rsmi_status_t gemstone_fault_rsmi_dev_volt_metric_get(uint32_t, rsmi_voltage_type_t, rsmi_voltage_metric_t, int64_t *) {
  gemstone::fault::raise();
}
rsmi_status_t gemstone_fault_rsmi_dev_xgmi_error_status(uint32_t,
                                                        rsmi_xgmi_status_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                         "rsmi_dev_xgmi_error_status"));
rsmi_status_t gemstone_fault_rsmi_dev_xgmi_error_status(uint32_t, rsmi_xgmi_status_t *) { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_init(uint64_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "rsmi_init"));
rsmi_status_t gemstone_fault_rsmi_init(uint64_t) { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_num_monitor_devices(uint32_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                             "rsmi_num_monitor_devices"));
rsmi_status_t gemstone_fault_rsmi_num_monitor_devices(uint32_t *) { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_shut_down() __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "rsmi_shut_down"));
rsmi_status_t gemstone_fault_rsmi_shut_down() { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_status_string(rsmi_status_t,
                                                const char **) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "rsmi_status_string"));
rsmi_status_t gemstone_fault_rsmi_status_string(rsmi_status_t, const char **) { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_version_get(rsmi_version_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "rsmi_version_get"));
rsmi_status_t gemstone_fault_rsmi_version_get(rsmi_version_t *) { gemstone::fault::raise(); }
rsmi_status_t gemstone_fault_rsmi_version_str_get(rsmi_sw_component_t, char *,
                                                  uint32_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "rsmi_version_str_get"));
rsmi_status_t gemstone_fault_rsmi_version_str_get(rsmi_sw_component_t, char *, uint32_t) { gemstone::fault::raise(); }
}
