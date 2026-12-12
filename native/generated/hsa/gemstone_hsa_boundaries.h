/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#pragma once

#include "gemstone_hsa_impl_names.h"
#include <gemstone/export.h>

#ifndef GEMSTONE_LIBC_PREFIX
  #define GEMSTONE_LIBC_PREFIX ""
#endif

extern "C" {
int gemstone_boundary_access(const char *, int) noexcept __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_LIBC_PREFIX "access")) GEMSTONE_PUBLIC_API;
int gemstone_boundary_faccessat(int, const char *, int, int) noexcept
    __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_LIBC_PREFIX "faccessat")) GEMSTONE_PUBLIC_API;
int gemstone_boundary_fstatat(int, const char *, struct stat *, int) noexcept
    __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_LIBC_PREFIX "fstatat")) GEMSTONE_PUBLIC_API;
int gemstone_boundary_fstatat64(int, const char *, struct stat64 *, int) noexcept
    __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_LIBC_PREFIX "fstatat64")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_gemstone_hsa_executable_write_global(hsa_executable_t, const char *, const void *, size_t, size_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("gemstone_hsa_executable_write_global")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_gemstone_hsa_memory_copy_pitched(void *, size_t, size_t, const void *, size_t, size_t, size_t, size_t,
                                                                size_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("gemstone_hsa_memory_copy_pitched")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_gemstone_hsa_revoke_allocation_access(void *, uint32_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("gemstone_hsa_revoke_allocation_access")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_agent_extension_supported(uint16_t, hsa_agent_t, uint16_t, uint16_t, bool *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_agent_extension_supported")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_agent_get_info(hsa_agent_t, hsa_agent_info_t, void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_agent_get_info")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_agent_iterate_isas(hsa_agent_t, hsa_status_t (*)(hsa_isa_t, void *), void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_agent_iterate_isas")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_agent_iterate_regions(hsa_agent_t, hsa_status_t (*)(hsa_region_t, void *), void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_agent_iterate_regions")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_agent_major_extension_supported(uint16_t, hsa_agent_t, uint16_t, uint16_t *, bool *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_agent_major_extension_supported")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_amd_agent_iterate_memory_pools(hsa_agent_t, hsa_status_t (*)(hsa_amd_memory_pool_t, void *),
                                                                  void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_amd_agent_iterate_memory_pools")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_amd_agent_memory_pool_get_info(hsa_agent_t, hsa_amd_memory_pool_t, hsa_amd_agent_memory_pool_info_t,
                                                                  void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_amd_agent_memory_pool_get_info")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_amd_agents_allow_access(uint32_t, const hsa_agent_t *, const uint32_t *, const void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_amd_agents_allow_access")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_amd_memory_async_copy(void *, hsa_agent_t, const void *, hsa_agent_t, size_t, uint32_t,
                                                         const hsa_signal_t *, hsa_signal_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_amd_memory_async_copy")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_amd_memory_async_copy_on_engine(void *, hsa_agent_t, const void *, hsa_agent_t, size_t, uint32_t,
                                                                   const hsa_signal_t *, hsa_signal_t, hsa_amd_sdma_engine_id_t,
                                                                   bool) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_amd_memory_async_copy_on_engine")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_amd_memory_copy_engine_status(hsa_agent_t, hsa_agent_t, uint32_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_amd_memory_copy_engine_status")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_amd_memory_fill(void *, uint32_t, size_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_amd_memory_fill")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_amd_memory_get_preferred_copy_engine(hsa_agent_t, hsa_agent_t, uint32_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_amd_memory_get_preferred_copy_engine")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_amd_memory_lock(void *, size_t, hsa_agent_t *, int, void **) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_amd_memory_lock")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_amd_memory_lock_to_pool(void *, size_t, hsa_agent_t *, int, hsa_amd_memory_pool_t, uint32_t,
                                                           void **) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_amd_memory_lock_to_pool")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_amd_memory_pool_allocate(hsa_amd_memory_pool_t, size_t, uint32_t, void **) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_amd_memory_pool_allocate")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_amd_memory_pool_free(void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_amd_memory_pool_free")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_amd_memory_pool_get_info(hsa_amd_memory_pool_t, hsa_amd_memory_pool_info_t, void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_amd_memory_pool_get_info")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_amd_memory_unlock(void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_amd_memory_unlock")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_amd_pointer_info(const void *, hsa_amd_pointer_info_t *, void *(*)(size_t), uint32_t *,
                                                    hsa_agent_t **) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_amd_pointer_info")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_amd_profiling_async_copy_enable(bool) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_amd_profiling_async_copy_enable")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_amd_profiling_get_async_copy_time(hsa_signal_t, hsa_amd_profiling_async_copy_time_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_amd_profiling_get_async_copy_time")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_amd_profiling_get_dispatch_time(hsa_agent_t, hsa_signal_t, hsa_amd_profiling_dispatch_time_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_amd_profiling_get_dispatch_time")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_amd_profiling_set_profiler_enabled(hsa_queue_t *, int) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_amd_profiling_set_profiler_enabled")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_amd_register_system_event_handler(hsa_amd_system_event_callback_t, void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_amd_register_system_event_handler")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_amd_signal_async_handler(hsa_signal_t, hsa_signal_condition_t, hsa_signal_value_t,
                                                            hsa_amd_signal_handler, void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_amd_signal_async_handler")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_amd_signal_create(hsa_signal_value_t, uint32_t, const hsa_agent_t *, uint64_t, hsa_signal_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_amd_signal_create")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_amd_signal_value_pointer(hsa_signal_t, volatile hsa_signal_value_t **) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_amd_signal_value_pointer")) GEMSTONE_PUBLIC_API;
uint32_t gemstone_boundary_hsa_amd_signal_wait_all(uint32_t, hsa_signal_t *, hsa_signal_condition_t *, hsa_signal_value_t *, uint64_t,
                                                   hsa_wait_state_t, hsa_signal_value_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_amd_signal_wait_all")) GEMSTONE_PUBLIC_API;
uint32_t gemstone_boundary_hsa_amd_signal_wait_any(uint32_t, hsa_signal_t *, hsa_signal_condition_t *, hsa_signal_value_t *, uint64_t,
                                                   hsa_wait_state_t, hsa_signal_value_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_amd_signal_wait_any")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_amd_svm_attributes_set(void *, size_t, hsa_amd_svm_attribute_pair_t *, size_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_amd_svm_attributes_set")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_code_object_deserialize(void *, size_t, const char *, hsa_code_object_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_code_object_deserialize")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_code_object_destroy(hsa_code_object_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_code_object_destroy")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_code_object_reader_create_from_file(hsa_file_t, hsa_code_object_reader_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_code_object_reader_create_from_file")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_code_object_reader_create_from_memory(const void *, size_t, hsa_code_object_reader_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_code_object_reader_create_from_memory")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_code_object_reader_destroy(hsa_code_object_reader_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_code_object_reader_destroy")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_executable_create(hsa_profile_t, hsa_executable_state_t, const char *, hsa_executable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_executable_create")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_executable_create_alt(hsa_profile_t, hsa_default_float_rounding_mode_t, const char *,
                                                         hsa_executable_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_executable_create_alt")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_executable_destroy(hsa_executable_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_executable_destroy")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_executable_freeze(hsa_executable_t, const char *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_executable_freeze")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_executable_get_symbol(hsa_executable_t, const char *, const char *, hsa_agent_t, int32_t,
                                                         hsa_executable_symbol_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_executable_get_symbol")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_executable_get_symbol_by_name(hsa_executable_t, const char *, const hsa_agent_t *,
                                                                 hsa_executable_symbol_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_executable_get_symbol_by_name")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_executable_load_agent_code_object(hsa_executable_t, hsa_agent_t, hsa_code_object_reader_t, const char *,
                                                                     hsa_loaded_code_object_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_executable_load_agent_code_object")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_executable_load_code_object(hsa_executable_t, hsa_agent_t, hsa_code_object_t, const char *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_executable_load_code_object")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_executable_load_program_code_object(hsa_executable_t, hsa_code_object_reader_t, const char *,
                                                                       hsa_loaded_code_object_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_executable_load_program_code_object")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_executable_symbol_get_info(hsa_executable_symbol_t, hsa_executable_symbol_info_t, void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_executable_symbol_get_info")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_executable_validate(hsa_executable_t, uint32_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_executable_validate")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_ext_image_clear(hsa_agent_t, hsa_ext_image_t, const void *, const hsa_ext_image_region_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_ext_image_clear")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_ext_image_copy(hsa_agent_t, hsa_ext_image_t, const hsa_dim3_t *, hsa_ext_image_t, const hsa_dim3_t *,
                                                  const hsa_dim3_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_ext_image_copy")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_ext_image_create(hsa_agent_t, const hsa_ext_image_descriptor_t *, const void *, hsa_access_permission_t,
                                                    hsa_ext_image_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_ext_image_create")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_ext_image_create_with_layout(hsa_agent_t, const hsa_ext_image_descriptor_t *, const void *,
                                                                hsa_access_permission_t, hsa_ext_image_data_layout_t, size_t, size_t,
                                                                hsa_ext_image_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_ext_image_create_with_layout")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_ext_image_data_get_info(hsa_agent_t, const hsa_ext_image_descriptor_t *, hsa_access_permission_t,
                                                           hsa_ext_image_data_info_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_ext_image_data_get_info")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_ext_image_data_get_info_with_layout(hsa_agent_t, const hsa_ext_image_descriptor_t *,
                                                                       hsa_access_permission_t, hsa_ext_image_data_layout_t, size_t, size_t,
                                                                       hsa_ext_image_data_info_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_ext_image_data_get_info_with_layout")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_ext_image_destroy(hsa_agent_t, hsa_ext_image_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_ext_image_destroy")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_ext_image_export(hsa_agent_t, hsa_ext_image_t, void *, size_t, size_t,
                                                    const hsa_ext_image_region_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_ext_image_export")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_ext_image_get_capability(hsa_agent_t, hsa_ext_image_geometry_t, const hsa_ext_image_format_t *,
                                                            uint32_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_ext_image_get_capability")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_ext_image_get_capability_with_layout(hsa_agent_t, hsa_ext_image_geometry_t,
                                                                        const hsa_ext_image_format_t *, hsa_ext_image_data_layout_t,
                                                                        uint32_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_ext_image_get_capability_with_layout")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_ext_image_import(hsa_agent_t, const void *, size_t, size_t, hsa_ext_image_t,
                                                    const hsa_ext_image_region_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_ext_image_import")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_init() noexcept __asm__(GEMSTONE_ASM_LABEL("hsa_init")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_isa_compatible(hsa_isa_t, hsa_isa_t, bool *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_isa_compatible")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_isa_from_name(const char *, hsa_isa_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_isa_from_name")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_isa_get_info(hsa_isa_t, hsa_isa_info_t, uint32_t, void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_isa_get_info")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_isa_get_info_alt(hsa_isa_t, hsa_isa_info_t, void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_isa_get_info_alt")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_iterate_agents(hsa_status_t (*)(hsa_agent_t, void *), void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_iterate_agents")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_memory_allocate(hsa_region_t, size_t, void **) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_memory_allocate")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_memory_assign_agent(void *, hsa_agent_t, hsa_access_permission_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_memory_assign_agent")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_memory_copy(void *, const void *, size_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_memory_copy")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_memory_deregister(void *, size_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_memory_deregister")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_memory_free(void *) noexcept __asm__(GEMSTONE_ASM_LABEL("hsa_memory_free")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_memory_register(void *, size_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_memory_register")) GEMSTONE_PUBLIC_API;
uint64_t gemstone_boundary_hsa_queue_add_write_index_acq_rel(const hsa_queue_t *, uint64_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_queue_add_write_index_acq_rel")) GEMSTONE_PUBLIC_API;
uint64_t gemstone_boundary_hsa_queue_add_write_index_acquire(const hsa_queue_t *, uint64_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_queue_add_write_index_acquire")) GEMSTONE_PUBLIC_API;
uint64_t gemstone_boundary_hsa_queue_add_write_index_relaxed(const hsa_queue_t *, uint64_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_queue_add_write_index_relaxed")) GEMSTONE_PUBLIC_API;
uint64_t gemstone_boundary_hsa_queue_add_write_index_release(const hsa_queue_t *, uint64_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_queue_add_write_index_release")) GEMSTONE_PUBLIC_API;
uint64_t gemstone_boundary_hsa_queue_add_write_index_scacq_screl(const hsa_queue_t *, uint64_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_queue_add_write_index_scacq_screl")) GEMSTONE_PUBLIC_API;
uint64_t gemstone_boundary_hsa_queue_add_write_index_scacquire(const hsa_queue_t *, uint64_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_queue_add_write_index_scacquire")) GEMSTONE_PUBLIC_API;
uint64_t gemstone_boundary_hsa_queue_add_write_index_screlease(const hsa_queue_t *, uint64_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_queue_add_write_index_screlease")) GEMSTONE_PUBLIC_API;
uint64_t gemstone_boundary_hsa_queue_cas_write_index_acq_rel(const hsa_queue_t *, uint64_t, uint64_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_queue_cas_write_index_acq_rel")) GEMSTONE_PUBLIC_API;
uint64_t gemstone_boundary_hsa_queue_cas_write_index_acquire(const hsa_queue_t *, uint64_t, uint64_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_queue_cas_write_index_acquire")) GEMSTONE_PUBLIC_API;
uint64_t gemstone_boundary_hsa_queue_cas_write_index_relaxed(const hsa_queue_t *, uint64_t, uint64_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_queue_cas_write_index_relaxed")) GEMSTONE_PUBLIC_API;
uint64_t gemstone_boundary_hsa_queue_cas_write_index_release(const hsa_queue_t *, uint64_t, uint64_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_queue_cas_write_index_release")) GEMSTONE_PUBLIC_API;
uint64_t gemstone_boundary_hsa_queue_cas_write_index_scacq_screl(const hsa_queue_t *, uint64_t, uint64_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_queue_cas_write_index_scacq_screl")) GEMSTONE_PUBLIC_API;
uint64_t gemstone_boundary_hsa_queue_cas_write_index_scacquire(const hsa_queue_t *, uint64_t, uint64_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_queue_cas_write_index_scacquire")) GEMSTONE_PUBLIC_API;
uint64_t gemstone_boundary_hsa_queue_cas_write_index_screlease(const hsa_queue_t *, uint64_t, uint64_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_queue_cas_write_index_screlease")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_queue_create(hsa_agent_t, uint32_t, hsa_queue_type32_t, void (*)(hsa_status_t, hsa_queue_t *, void *),
                                                void *, uint32_t, uint32_t, hsa_queue_t **) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_queue_create")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_queue_destroy(hsa_queue_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_queue_destroy")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_queue_inactivate(hsa_queue_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_queue_inactivate")) GEMSTONE_PUBLIC_API;
uint64_t gemstone_boundary_hsa_queue_load_read_index_acquire(const hsa_queue_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_queue_load_read_index_acquire")) GEMSTONE_PUBLIC_API;
uint64_t gemstone_boundary_hsa_queue_load_read_index_relaxed(const hsa_queue_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_queue_load_read_index_relaxed")) GEMSTONE_PUBLIC_API;
uint64_t gemstone_boundary_hsa_queue_load_read_index_scacquire(const hsa_queue_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_queue_load_read_index_scacquire")) GEMSTONE_PUBLIC_API;
uint64_t gemstone_boundary_hsa_queue_load_write_index_acquire(const hsa_queue_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_queue_load_write_index_acquire")) GEMSTONE_PUBLIC_API;
uint64_t gemstone_boundary_hsa_queue_load_write_index_relaxed(const hsa_queue_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_queue_load_write_index_relaxed")) GEMSTONE_PUBLIC_API;
uint64_t gemstone_boundary_hsa_queue_load_write_index_scacquire(const hsa_queue_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_queue_load_write_index_scacquire")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_queue_store_read_index_relaxed(const hsa_queue_t *, uint64_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_queue_store_read_index_relaxed")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_queue_store_read_index_release(const hsa_queue_t *, uint64_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_queue_store_read_index_release")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_queue_store_read_index_screlease(const hsa_queue_t *, uint64_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_queue_store_read_index_screlease")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_queue_store_write_index_relaxed(const hsa_queue_t *, uint64_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_queue_store_write_index_relaxed")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_queue_store_write_index_release(const hsa_queue_t *, uint64_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_queue_store_write_index_release")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_queue_store_write_index_screlease(const hsa_queue_t *, uint64_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_queue_store_write_index_screlease")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_region_get_info(hsa_region_t, hsa_region_info_t, void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_region_get_info")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_shut_down() noexcept __asm__(GEMSTONE_ASM_LABEL("hsa_shut_down")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_add_acq_rel(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_add_acq_rel")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_add_acquire(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_add_acquire")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_add_relaxed(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_add_relaxed")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_add_release(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_add_release")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_add_scacq_screl(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_add_scacq_screl")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_add_scacquire(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_add_scacquire")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_add_screlease(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_add_screlease")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_and_acq_rel(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_and_acq_rel")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_and_acquire(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_and_acquire")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_and_relaxed(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_and_relaxed")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_and_release(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_and_release")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_and_scacq_screl(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_and_scacq_screl")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_and_scacquire(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_and_scacquire")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_and_screlease(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_and_screlease")) GEMSTONE_PUBLIC_API;
hsa_signal_value_t gemstone_boundary_hsa_signal_cas_acq_rel(hsa_signal_t, hsa_signal_value_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_cas_acq_rel")) GEMSTONE_PUBLIC_API;
hsa_signal_value_t gemstone_boundary_hsa_signal_cas_acquire(hsa_signal_t, hsa_signal_value_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_cas_acquire")) GEMSTONE_PUBLIC_API;
hsa_signal_value_t gemstone_boundary_hsa_signal_cas_relaxed(hsa_signal_t, hsa_signal_value_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_cas_relaxed")) GEMSTONE_PUBLIC_API;
hsa_signal_value_t gemstone_boundary_hsa_signal_cas_release(hsa_signal_t, hsa_signal_value_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_cas_release")) GEMSTONE_PUBLIC_API;
hsa_signal_value_t gemstone_boundary_hsa_signal_cas_scacq_screl(hsa_signal_t, hsa_signal_value_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_cas_scacq_screl")) GEMSTONE_PUBLIC_API;
hsa_signal_value_t gemstone_boundary_hsa_signal_cas_scacquire(hsa_signal_t, hsa_signal_value_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_cas_scacquire")) GEMSTONE_PUBLIC_API;
hsa_signal_value_t gemstone_boundary_hsa_signal_cas_screlease(hsa_signal_t, hsa_signal_value_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_cas_screlease")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_signal_create(hsa_signal_value_t, uint32_t, const hsa_agent_t *, hsa_signal_t *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_create")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_signal_destroy(hsa_signal_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_destroy")) GEMSTONE_PUBLIC_API;
hsa_signal_value_t gemstone_boundary_hsa_signal_exchange_acq_rel(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_exchange_acq_rel")) GEMSTONE_PUBLIC_API;
hsa_signal_value_t gemstone_boundary_hsa_signal_exchange_acquire(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_exchange_acquire")) GEMSTONE_PUBLIC_API;
hsa_signal_value_t gemstone_boundary_hsa_signal_exchange_relaxed(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_exchange_relaxed")) GEMSTONE_PUBLIC_API;
hsa_signal_value_t gemstone_boundary_hsa_signal_exchange_release(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_exchange_release")) GEMSTONE_PUBLIC_API;
hsa_signal_value_t gemstone_boundary_hsa_signal_exchange_scacq_screl(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_exchange_scacq_screl")) GEMSTONE_PUBLIC_API;
hsa_signal_value_t gemstone_boundary_hsa_signal_exchange_scacquire(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_exchange_scacquire")) GEMSTONE_PUBLIC_API;
hsa_signal_value_t gemstone_boundary_hsa_signal_exchange_screlease(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_exchange_screlease")) GEMSTONE_PUBLIC_API;
hsa_signal_value_t gemstone_boundary_hsa_signal_load_acquire(hsa_signal_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_load_acquire")) GEMSTONE_PUBLIC_API;
hsa_signal_value_t gemstone_boundary_hsa_signal_load_relaxed(hsa_signal_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_load_relaxed")) GEMSTONE_PUBLIC_API;
hsa_signal_value_t gemstone_boundary_hsa_signal_load_scacquire(hsa_signal_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_load_scacquire")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_or_acq_rel(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_or_acq_rel")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_or_acquire(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_or_acquire")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_or_relaxed(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_or_relaxed")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_or_release(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_or_release")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_or_scacq_screl(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_or_scacq_screl")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_or_scacquire(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_or_scacquire")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_or_screlease(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_or_screlease")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_silent_store_relaxed(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_silent_store_relaxed")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_silent_store_screlease(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_silent_store_screlease")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_store_relaxed(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_store_relaxed")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_store_release(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_store_release")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_store_screlease(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_store_screlease")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_subtract_acq_rel(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_subtract_acq_rel")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_subtract_acquire(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_subtract_acquire")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_subtract_relaxed(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_subtract_relaxed")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_subtract_release(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_subtract_release")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_subtract_scacq_screl(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_subtract_scacq_screl")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_subtract_scacquire(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_subtract_scacquire")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_subtract_screlease(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_subtract_screlease")) GEMSTONE_PUBLIC_API;
hsa_signal_value_t gemstone_boundary_hsa_signal_wait_acquire(hsa_signal_t, hsa_signal_condition_t, hsa_signal_value_t, uint64_t,
                                                             hsa_wait_state_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_wait_acquire")) GEMSTONE_PUBLIC_API;
hsa_signal_value_t gemstone_boundary_hsa_signal_wait_relaxed(hsa_signal_t, hsa_signal_condition_t, hsa_signal_value_t, uint64_t,
                                                             hsa_wait_state_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_wait_relaxed")) GEMSTONE_PUBLIC_API;
hsa_signal_value_t gemstone_boundary_hsa_signal_wait_scacquire(hsa_signal_t, hsa_signal_condition_t, hsa_signal_value_t, uint64_t,
                                                               hsa_wait_state_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_wait_scacquire")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_xor_acq_rel(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_xor_acq_rel")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_xor_acquire(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_xor_acquire")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_xor_relaxed(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_xor_relaxed")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_xor_release(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_xor_release")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_xor_scacq_screl(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_xor_scacq_screl")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_xor_scacquire(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_xor_scacquire")) GEMSTONE_PUBLIC_API;
void gemstone_boundary_hsa_signal_xor_screlease(hsa_signal_t, hsa_signal_value_t) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_signal_xor_screlease")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_status_string(hsa_status_t, const char **) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_status_string")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_system_extension_supported(uint16_t, uint16_t, uint16_t, bool *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_system_extension_supported")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_system_get_info(hsa_system_info_t, void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_system_get_info")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_system_get_major_extension_table(uint16_t, uint16_t, size_t, void *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_system_get_major_extension_table")) GEMSTONE_PUBLIC_API;
hsa_status_t gemstone_boundary_hsa_system_major_extension_supported(uint16_t, uint16_t, uint16_t *, bool *) noexcept
    __asm__(GEMSTONE_ASM_LABEL("hsa_system_major_extension_supported")) GEMSTONE_PUBLIC_API;
int gemstone_boundary_lstat(const char *, struct stat *) noexcept
    __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_LIBC_PREFIX "lstat")) GEMSTONE_PUBLIC_API;
int gemstone_boundary_lstat64(const char *, struct stat64 *) noexcept
    __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_LIBC_PREFIX "lstat64")) GEMSTONE_PUBLIC_API;
int gemstone_boundary_open(const char *, int, ...) noexcept __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_LIBC_PREFIX "open")) GEMSTONE_PUBLIC_API;
int gemstone_boundary_open64(const char *, int, ...) noexcept
    __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_LIBC_PREFIX "open64")) GEMSTONE_PUBLIC_API;
int gemstone_boundary_openat(int, const char *, int, ...) noexcept
    __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_LIBC_PREFIX "openat")) GEMSTONE_PUBLIC_API;
int gemstone_boundary_openat64(int, const char *, int, ...) noexcept
    __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_LIBC_PREFIX "openat64")) GEMSTONE_PUBLIC_API;
int gemstone_boundary_stat(const char *, struct stat *) noexcept
    __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_LIBC_PREFIX "stat")) GEMSTONE_PUBLIC_API;
int gemstone_boundary_stat64(const char *, struct stat64 *) noexcept
    __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_LIBC_PREFIX "stat64")) GEMSTONE_PUBLIC_API;
}
