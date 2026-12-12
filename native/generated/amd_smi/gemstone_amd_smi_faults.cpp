/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#include <boundary_faults.hpp>

#define ENABLE_ESMI_LIB
#include <amd_smi/amdsmi.h>

#ifndef GEMSTONE_FAULT_LABEL
  #error "GEMSTONE_FAULT_LABEL selects the symbol prefix the faulting functions take"
#endif

extern "C" {
void gemstone_fault_amdsmi_free_name_value_pairs(void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "amdsmi_free_name_value_pairs"));
void gemstone_fault_amdsmi_free_name_value_pairs(void *) { gemstone::fault::raise(); }
amdsmi_status_t gemstone_fault_amdsmi_get_clock_info(amdsmi_processor_handle, amdsmi_clk_type_t,
                                                     amdsmi_clk_info_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                     "amdsmi_get_clock_info"));
amdsmi_status_t gemstone_fault_amdsmi_get_clock_info(amdsmi_processor_handle, amdsmi_clk_type_t, amdsmi_clk_info_t *) {
  gemstone::fault::raise();
}
amdsmi_status_t gemstone_fault_amdsmi_get_gpu_asic_info(amdsmi_processor_handle,
                                                        amdsmi_asic_info_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                         "amdsmi_get_gpu_asic_info"));
amdsmi_status_t gemstone_fault_amdsmi_get_gpu_asic_info(amdsmi_processor_handle, amdsmi_asic_info_t *) { gemstone::fault::raise(); }
amdsmi_status_t gemstone_fault_amdsmi_get_gpu_bdf_id(amdsmi_processor_handle,
                                                     uint64_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "amdsmi_get_gpu_bdf_id"));
amdsmi_status_t gemstone_fault_amdsmi_get_gpu_bdf_id(amdsmi_processor_handle, uint64_t *) { gemstone::fault::raise(); }
amdsmi_status_t gemstone_fault_amdsmi_get_gpu_board_info(amdsmi_processor_handle,
                                                         amdsmi_board_info_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                           "amdsmi_get_gpu_board_info"));
amdsmi_status_t gemstone_fault_amdsmi_get_gpu_board_info(amdsmi_processor_handle, amdsmi_board_info_t *) { gemstone::fault::raise(); }
amdsmi_status_t gemstone_fault_amdsmi_get_gpu_busy_percent(amdsmi_processor_handle,
                                                           uint32_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                  "amdsmi_get_gpu_busy_percent"));
amdsmi_status_t gemstone_fault_amdsmi_get_gpu_busy_percent(amdsmi_processor_handle, uint32_t *) { gemstone::fault::raise(); }
amdsmi_status_t gemstone_fault_amdsmi_get_gpu_compute_process_info(amdsmi_process_info_t *, uint32_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "amdsmi_get_gpu_compute_process_info"));
amdsmi_status_t gemstone_fault_amdsmi_get_gpu_compute_process_info(amdsmi_process_info_t *, uint32_t *) { gemstone::fault::raise(); }
amdsmi_status_t gemstone_fault_amdsmi_get_gpu_device_bdf(amdsmi_processor_handle,
                                                         amdsmi_bdf_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                    "amdsmi_get_gpu_device_bdf"));
amdsmi_status_t gemstone_fault_amdsmi_get_gpu_device_bdf(amdsmi_processor_handle, amdsmi_bdf_t *) { gemstone::fault::raise(); }
amdsmi_status_t gemstone_fault_amdsmi_get_gpu_device_uuid(amdsmi_processor_handle, unsigned int *,
                                                          char *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                             "amdsmi_get_gpu_device_uuid"));
amdsmi_status_t gemstone_fault_amdsmi_get_gpu_device_uuid(amdsmi_processor_handle, unsigned int *, char *) { gemstone::fault::raise(); }
amdsmi_status_t gemstone_fault_amdsmi_get_gpu_driver_info(amdsmi_processor_handle,
                                                          amdsmi_driver_info_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                             "amdsmi_get_gpu_driver_info"));
amdsmi_status_t gemstone_fault_amdsmi_get_gpu_driver_info(amdsmi_processor_handle, amdsmi_driver_info_t *) { gemstone::fault::raise(); }
amdsmi_status_t gemstone_fault_amdsmi_get_gpu_kfd_info(amdsmi_processor_handle,
                                                       amdsmi_kfd_info_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                       "amdsmi_get_gpu_kfd_info"));
amdsmi_status_t gemstone_fault_amdsmi_get_gpu_kfd_info(amdsmi_processor_handle, amdsmi_kfd_info_t *) { gemstone::fault::raise(); }
amdsmi_status_t gemstone_fault_amdsmi_get_gpu_memory_total(amdsmi_processor_handle, amdsmi_memory_type_t,
                                                           uint64_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                  "amdsmi_get_gpu_memory_total"));
amdsmi_status_t gemstone_fault_amdsmi_get_gpu_memory_total(amdsmi_processor_handle, amdsmi_memory_type_t, uint64_t *) {
  gemstone::fault::raise();
}
amdsmi_status_t gemstone_fault_amdsmi_get_gpu_memory_usage(amdsmi_processor_handle, amdsmi_memory_type_t,
                                                           uint64_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                  "amdsmi_get_gpu_memory_usage"));
amdsmi_status_t gemstone_fault_amdsmi_get_gpu_memory_usage(amdsmi_processor_handle, amdsmi_memory_type_t, uint64_t *) {
  gemstone::fault::raise();
}
amdsmi_status_t gemstone_fault_amdsmi_get_gpu_process_list(amdsmi_processor_handle, uint32_t *,
                                                           amdsmi_proc_info_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                            "amdsmi_get_gpu_process_list"));
amdsmi_status_t gemstone_fault_amdsmi_get_gpu_process_list(amdsmi_processor_handle, uint32_t *, amdsmi_proc_info_t *) {
  gemstone::fault::raise();
}
amdsmi_status_t gemstone_fault_amdsmi_get_gpu_vbios_info(amdsmi_processor_handle,
                                                         amdsmi_vbios_info_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                           "amdsmi_get_gpu_vbios_info"));
amdsmi_status_t gemstone_fault_amdsmi_get_gpu_vbios_info(amdsmi_processor_handle, amdsmi_vbios_info_t *) { gemstone::fault::raise(); }
amdsmi_status_t gemstone_fault_amdsmi_get_gpu_vram_info(amdsmi_processor_handle,
                                                        amdsmi_vram_info_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                         "amdsmi_get_gpu_vram_info"));
amdsmi_status_t gemstone_fault_amdsmi_get_gpu_vram_info(amdsmi_processor_handle, amdsmi_vram_info_t *) { gemstone::fault::raise(); }
amdsmi_status_t gemstone_fault_amdsmi_get_gpu_vram_usage(amdsmi_processor_handle,
                                                         amdsmi_vram_usage_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                           "amdsmi_get_gpu_vram_usage"));
amdsmi_status_t gemstone_fault_amdsmi_get_gpu_vram_usage(amdsmi_processor_handle, amdsmi_vram_usage_t *) { gemstone::fault::raise(); }
amdsmi_status_t gemstone_fault_amdsmi_get_lib_version(amdsmi_version_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                     "amdsmi_get_lib_version"));
amdsmi_status_t gemstone_fault_amdsmi_get_lib_version(amdsmi_version_t *) { gemstone::fault::raise(); }
amdsmi_status_t gemstone_fault_amdsmi_get_power_info(amdsmi_processor_handle,
                                                     amdsmi_power_info_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                       "amdsmi_get_power_info"));
amdsmi_status_t gemstone_fault_amdsmi_get_power_info(amdsmi_processor_handle, amdsmi_power_info_t *) { gemstone::fault::raise(); }
amdsmi_status_t gemstone_fault_amdsmi_get_processor_handle_from_bdf(amdsmi_bdf_t, amdsmi_processor_handle *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "amdsmi_get_processor_handle_from_bdf"));
amdsmi_status_t gemstone_fault_amdsmi_get_processor_handle_from_bdf(amdsmi_bdf_t, amdsmi_processor_handle *) { gemstone::fault::raise(); }
amdsmi_status_t gemstone_fault_amdsmi_get_processor_handles(amdsmi_socket_handle, uint32_t *, amdsmi_processor_handle *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "amdsmi_get_processor_handles"));
amdsmi_status_t gemstone_fault_amdsmi_get_processor_handles(amdsmi_socket_handle, uint32_t *, amdsmi_processor_handle *) {
  gemstone::fault::raise();
}
amdsmi_status_t gemstone_fault_amdsmi_get_processor_type(amdsmi_processor_handle,
                                                         processor_type_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                        "amdsmi_get_processor_type"));
amdsmi_status_t gemstone_fault_amdsmi_get_processor_type(amdsmi_processor_handle, processor_type_t *) { gemstone::fault::raise(); }
amdsmi_status_t gemstone_fault_amdsmi_get_socket_handles(uint32_t *,
                                                         amdsmi_socket_handle *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                            "amdsmi_get_socket_handles"));
amdsmi_status_t gemstone_fault_amdsmi_get_socket_handles(uint32_t *, amdsmi_socket_handle *) { gemstone::fault::raise(); }
amdsmi_status_t gemstone_fault_amdsmi_get_socket_info(amdsmi_socket_handle, size_t,
                                                      char *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "amdsmi_get_socket_info"));
amdsmi_status_t gemstone_fault_amdsmi_get_socket_info(amdsmi_socket_handle, size_t, char *) { gemstone::fault::raise(); }
amdsmi_status_t gemstone_fault_amdsmi_get_temp_metric(amdsmi_processor_handle, amdsmi_temperature_type_t, amdsmi_temperature_metric_t,
                                                      int64_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "amdsmi_get_temp_metric"));
amdsmi_status_t gemstone_fault_amdsmi_get_temp_metric(amdsmi_processor_handle, amdsmi_temperature_type_t, amdsmi_temperature_metric_t,
                                                      int64_t *) {
  gemstone::fault::raise();
}
amdsmi_status_t gemstone_fault_amdsmi_init(uint64_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "amdsmi_init"));
amdsmi_status_t gemstone_fault_amdsmi_init(uint64_t) { gemstone::fault::raise(); }
amdsmi_status_t gemstone_fault_amdsmi_shut_down() __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "amdsmi_shut_down"));
amdsmi_status_t gemstone_fault_amdsmi_shut_down() { gemstone::fault::raise(); }
amdsmi_status_t gemstone_fault_amdsmi_status_code_to_string(amdsmi_status_t,
                                                            const char **) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                      "amdsmi_status_code_to_string"));
amdsmi_status_t gemstone_fault_amdsmi_status_code_to_string(amdsmi_status_t, const char **) { gemstone::fault::raise(); }
}
