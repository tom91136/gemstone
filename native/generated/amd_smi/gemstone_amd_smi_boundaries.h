/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#pragma once

#include "gemstone_amd_smi_impl_names.h"
#include <gemstone/export.h>

extern "C" {
void gemstone_boundary_amdsmi_free_name_value_pairs(void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("amdsmi_free_name_value_pairs")) GEMSTONE_PUBLIC_API;
amdsmi_status_t gemstone_boundary_amdsmi_get_clock_info(amdsmi_processor_handle, amdsmi_clk_type_t, amdsmi_clk_info_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("amdsmi_get_clock_info")) GEMSTONE_PUBLIC_API;
amdsmi_status_t gemstone_boundary_amdsmi_get_gpu_asic_info(amdsmi_processor_handle, amdsmi_asic_info_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("amdsmi_get_gpu_asic_info")) GEMSTONE_PUBLIC_API;
amdsmi_status_t gemstone_boundary_amdsmi_get_gpu_bdf_id(amdsmi_processor_handle, uint64_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("amdsmi_get_gpu_bdf_id")) GEMSTONE_PUBLIC_API;
amdsmi_status_t gemstone_boundary_amdsmi_get_gpu_board_info(amdsmi_processor_handle, amdsmi_board_info_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("amdsmi_get_gpu_board_info")) GEMSTONE_PUBLIC_API;
amdsmi_status_t gemstone_boundary_amdsmi_get_gpu_busy_percent(amdsmi_processor_handle, uint32_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("amdsmi_get_gpu_busy_percent")) GEMSTONE_PUBLIC_API;
amdsmi_status_t gemstone_boundary_amdsmi_get_gpu_compute_process_info(amdsmi_process_info_t *, uint32_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("amdsmi_get_gpu_compute_process_info")) GEMSTONE_PUBLIC_API;
amdsmi_status_t gemstone_boundary_amdsmi_get_gpu_device_bdf(amdsmi_processor_handle, amdsmi_bdf_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("amdsmi_get_gpu_device_bdf")) GEMSTONE_PUBLIC_API;
amdsmi_status_t gemstone_boundary_amdsmi_get_gpu_device_uuid(amdsmi_processor_handle, unsigned int *, char *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("amdsmi_get_gpu_device_uuid")) GEMSTONE_PUBLIC_API;
amdsmi_status_t gemstone_boundary_amdsmi_get_gpu_driver_info(amdsmi_processor_handle, amdsmi_driver_info_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("amdsmi_get_gpu_driver_info")) GEMSTONE_PUBLIC_API;
amdsmi_status_t gemstone_boundary_amdsmi_get_gpu_kfd_info(amdsmi_processor_handle, amdsmi_kfd_info_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("amdsmi_get_gpu_kfd_info")) GEMSTONE_PUBLIC_API;
amdsmi_status_t gemstone_boundary_amdsmi_get_gpu_memory_total(amdsmi_processor_handle, amdsmi_memory_type_t, uint64_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("amdsmi_get_gpu_memory_total")) GEMSTONE_PUBLIC_API;
amdsmi_status_t gemstone_boundary_amdsmi_get_gpu_memory_usage(amdsmi_processor_handle, amdsmi_memory_type_t, uint64_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("amdsmi_get_gpu_memory_usage")) GEMSTONE_PUBLIC_API;
amdsmi_status_t gemstone_boundary_amdsmi_get_gpu_process_list(amdsmi_processor_handle, uint32_t *, amdsmi_proc_info_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("amdsmi_get_gpu_process_list")) GEMSTONE_PUBLIC_API;
amdsmi_status_t gemstone_boundary_amdsmi_get_gpu_vbios_info(amdsmi_processor_handle, amdsmi_vbios_info_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("amdsmi_get_gpu_vbios_info")) GEMSTONE_PUBLIC_API;
amdsmi_status_t gemstone_boundary_amdsmi_get_gpu_vram_info(amdsmi_processor_handle, amdsmi_vram_info_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("amdsmi_get_gpu_vram_info")) GEMSTONE_PUBLIC_API;
amdsmi_status_t gemstone_boundary_amdsmi_get_gpu_vram_usage(amdsmi_processor_handle, amdsmi_vram_usage_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("amdsmi_get_gpu_vram_usage")) GEMSTONE_PUBLIC_API;
amdsmi_status_t gemstone_boundary_amdsmi_get_lib_version(amdsmi_version_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("amdsmi_get_lib_version")) GEMSTONE_PUBLIC_API;
amdsmi_status_t gemstone_boundary_amdsmi_get_power_info(amdsmi_processor_handle, amdsmi_power_info_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("amdsmi_get_power_info")) GEMSTONE_PUBLIC_API;
amdsmi_status_t gemstone_boundary_amdsmi_get_processor_handle_from_bdf(amdsmi_bdf_t, amdsmi_processor_handle *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("amdsmi_get_processor_handle_from_bdf")) GEMSTONE_PUBLIC_API;
amdsmi_status_t gemstone_boundary_amdsmi_get_processor_handles(amdsmi_socket_handle, uint32_t *, amdsmi_processor_handle *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("amdsmi_get_processor_handles")) GEMSTONE_PUBLIC_API;
amdsmi_status_t gemstone_boundary_amdsmi_get_processor_type(amdsmi_processor_handle, processor_type_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("amdsmi_get_processor_type")) GEMSTONE_PUBLIC_API;
amdsmi_status_t gemstone_boundary_amdsmi_get_socket_handles(uint32_t *, amdsmi_socket_handle *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("amdsmi_get_socket_handles")) GEMSTONE_PUBLIC_API;
amdsmi_status_t gemstone_boundary_amdsmi_get_socket_info(amdsmi_socket_handle, size_t, char *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("amdsmi_get_socket_info")) GEMSTONE_PUBLIC_API;
amdsmi_status_t gemstone_boundary_amdsmi_get_temp_metric(amdsmi_processor_handle, amdsmi_temperature_type_t, amdsmi_temperature_metric_t,
                                                         int64_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("amdsmi_get_temp_metric")) GEMSTONE_PUBLIC_API;
amdsmi_status_t gemstone_boundary_amdsmi_init(uint64_t) noexcept __asm__(GEMSTONE_ASM_LABEL("amdsmi_init")) GEMSTONE_PUBLIC_API;
amdsmi_status_t gemstone_boundary_amdsmi_shut_down() noexcept __asm__(GEMSTONE_ASM_LABEL("amdsmi_shut_down")) GEMSTONE_PUBLIC_API;
amdsmi_status_t gemstone_boundary_amdsmi_status_code_to_string(amdsmi_status_t, const char **) noexcept
    __asm__(GEMSTONE_ASM_LABEL("amdsmi_status_code_to_string")) GEMSTONE_PUBLIC_API;
}
