/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#include <cerrno>
#include <cstdarg>

#include <fcntl.h>

#include <gemstone/boundary.hpp>

#include "gemstone_hsa_boundaries.h"

extern "C" {
#if !defined(_WIN32)
int gemstone_boundary_access(const char * p0, int p1) noexcept {
  try { return gemstone_access(p0, p1); } catch (const std::bad_alloc &) { errno = ENOMEM; return -1; } catch (...) { errno = EIO; return -1; }
}

int gemstone_boundary_faccessat(int p0, const char * p1, int p2, int p3) noexcept {
  try { return gemstone_faccessat(p0, p1, p2, p3); } catch (const std::bad_alloc &) { errno = ENOMEM; return -1; } catch (...) { errno = EIO; return -1; }
}

int gemstone_boundary_fstatat(int p0, const char * p1, struct stat * p2, int p3) noexcept {
  try { return gemstone_fstatat(p0, p1, p2, p3); } catch (const std::bad_alloc &) { errno = ENOMEM; return -1; } catch (...) { errno = EIO; return -1; }
}

int gemstone_boundary_fstatat64(int p0, const char * p1, struct stat64 * p2, int p3) noexcept {
  try { return gemstone_fstatat64(p0, p1, p2, p3); } catch (const std::bad_alloc &) { errno = ENOMEM; return -1; } catch (...) { errno = EIO; return -1; }
}
#endif

hsa_status_t gemstone_boundary_gemstone_hsa_executable_write_global(hsa_executable_t p0, const char * p1, const void * p2, size_t p3, size_t p4) noexcept {
  try { return gemstone_hsa_executable_write_global(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_gemstone_hsa_memory_copy_pitched(void * p0, size_t p1, size_t p2, const void * p3, size_t p4, size_t p5, size_t p6, size_t p7, size_t p8) noexcept {
  try { return gemstone_hsa_memory_copy_pitched(p0, p1, p2, p3, p4, p5, p6, p7, p8); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_gemstone_hsa_revoke_allocation_access(void * p0, uint32_t p1) noexcept {
  try { return gemstone_hsa_revoke_allocation_access(p0, p1); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_agent_extension_supported(uint16_t p0, hsa_agent_t p1, uint16_t p2, uint16_t p3, bool * p4) noexcept {
  try { return hsa_agent_extension_supported(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_agent_get_info(hsa_agent_t p0, hsa_agent_info_t p1, void * p2) noexcept {
  try { return hsa_agent_get_info(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_agent_iterate_isas(hsa_agent_t p0, hsa_status_t (*p1)(hsa_isa_t, void *), void * p2) noexcept {
  try { return hsa_agent_iterate_isas(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_agent_iterate_regions(hsa_agent_t p0, hsa_status_t (*p1)(hsa_region_t, void *), void * p2) noexcept {
  try { return hsa_agent_iterate_regions(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_agent_major_extension_supported(uint16_t p0, hsa_agent_t p1, uint16_t p2, uint16_t * p3, bool * p4) noexcept {
  try { return hsa_agent_major_extension_supported(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_amd_agent_iterate_memory_pools(hsa_agent_t p0, hsa_status_t (*p1)(hsa_amd_memory_pool_t, void *), void * p2) noexcept {
  try { return hsa_amd_agent_iterate_memory_pools(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_amd_agent_memory_pool_get_info(hsa_agent_t p0, hsa_amd_memory_pool_t p1, hsa_amd_agent_memory_pool_info_t p2, void * p3) noexcept {
  try { return hsa_amd_agent_memory_pool_get_info(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_amd_agents_allow_access(uint32_t p0, const hsa_agent_t * p1, const uint32_t * p2, const void * p3) noexcept {
  try { return hsa_amd_agents_allow_access(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_amd_ipc_memory_attach(const hsa_amd_ipc_memory_t * p0, size_t p1, uint32_t p2, const hsa_agent_t * p3, void ** p4) noexcept {
  try { return hsa_amd_ipc_memory_attach(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_amd_ipc_memory_create(void * p0, size_t p1, hsa_amd_ipc_memory_t * p2) noexcept {
  try { return hsa_amd_ipc_memory_create(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_amd_ipc_memory_detach(void * p0) noexcept {
  try { return hsa_amd_ipc_memory_detach(p0); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_amd_memory_async_copy(void * p0, hsa_agent_t p1, const void * p2, hsa_agent_t p3, size_t p4, uint32_t p5, const hsa_signal_t * p6, hsa_signal_t p7) noexcept {
  try { return hsa_amd_memory_async_copy(p0, p1, p2, p3, p4, p5, p6, p7); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_amd_memory_async_copy_on_engine(void * p0, hsa_agent_t p1, const void * p2, hsa_agent_t p3, size_t p4, uint32_t p5, const hsa_signal_t * p6, hsa_signal_t p7, hsa_amd_sdma_engine_id_t p8, bool p9) noexcept {
  try { return hsa_amd_memory_async_copy_on_engine(p0, p1, p2, p3, p4, p5, p6, p7, p8, p9); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_amd_memory_copy_engine_status(hsa_agent_t p0, hsa_agent_t p1, uint32_t * p2) noexcept {
  try { return hsa_amd_memory_copy_engine_status(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_amd_memory_fill(void * p0, uint32_t p1, size_t p2) noexcept {
  try { return hsa_amd_memory_fill(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_amd_memory_get_preferred_copy_engine(hsa_agent_t p0, hsa_agent_t p1, uint32_t * p2) noexcept {
  try { return hsa_amd_memory_get_preferred_copy_engine(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_amd_memory_lock(void * p0, size_t p1, hsa_agent_t * p2, int p3, void ** p4) noexcept {
  try { return hsa_amd_memory_lock(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_amd_memory_lock_to_pool(void * p0, size_t p1, hsa_agent_t * p2, int p3, hsa_amd_memory_pool_t p4, uint32_t p5, void ** p6) noexcept {
  try { return hsa_amd_memory_lock_to_pool(p0, p1, p2, p3, p4, p5, p6); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_amd_memory_pool_allocate(hsa_amd_memory_pool_t p0, size_t p1, uint32_t p2, void ** p3) noexcept {
  try { return hsa_amd_memory_pool_allocate(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_amd_memory_pool_free(void * p0) noexcept {
  try { return hsa_amd_memory_pool_free(p0); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_amd_memory_pool_get_info(hsa_amd_memory_pool_t p0, hsa_amd_memory_pool_info_t p1, void * p2) noexcept {
  try { return hsa_amd_memory_pool_get_info(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_amd_memory_unlock(void * p0) noexcept {
  try { return hsa_amd_memory_unlock(p0); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_amd_pointer_info(const void * p0, hsa_amd_pointer_info_t * p1, void *(*p2)(size_t), uint32_t * p3, hsa_agent_t ** p4) noexcept {
  try { return hsa_amd_pointer_info(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_amd_profiling_async_copy_enable(bool p0) noexcept {
  try { return hsa_amd_profiling_async_copy_enable(p0); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_amd_profiling_get_async_copy_time(hsa_signal_t p0, hsa_amd_profiling_async_copy_time_t * p1) noexcept {
  try { return hsa_amd_profiling_get_async_copy_time(p0, p1); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_amd_profiling_get_dispatch_time(hsa_agent_t p0, hsa_signal_t p1, hsa_amd_profiling_dispatch_time_t * p2) noexcept {
  try { return hsa_amd_profiling_get_dispatch_time(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_amd_profiling_set_profiler_enabled(hsa_queue_t * p0, int p1) noexcept {
  try { return hsa_amd_profiling_set_profiler_enabled(p0, p1); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_amd_register_system_event_handler(hsa_amd_system_event_callback_t p0, void * p1) noexcept {
  try { return hsa_amd_register_system_event_handler(p0, p1); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_amd_signal_async_handler(hsa_signal_t p0, hsa_signal_condition_t p1, hsa_signal_value_t p2, hsa_amd_signal_handler p3, void * p4) noexcept {
  try { return hsa_amd_signal_async_handler(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_amd_signal_create(hsa_signal_value_t p0, uint32_t p1, const hsa_agent_t * p2, uint64_t p3, hsa_signal_t * p4) noexcept {
  try { return hsa_amd_signal_create(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_amd_signal_value_pointer(hsa_signal_t p0, volatile hsa_signal_value_t ** p1) noexcept {
  try { return hsa_amd_signal_value_pointer(p0, p1); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

uint32_t gemstone_boundary_hsa_amd_signal_wait_all(uint32_t p0, hsa_signal_t * p1, hsa_signal_condition_t * p2, hsa_signal_value_t * p3, uint64_t p4, hsa_wait_state_t p5, hsa_signal_value_t * p6) noexcept {
  try { return hsa_amd_signal_wait_all(p0, p1, p2, p3, p4, p5, p6); } catch (...) { gemstone::boundary::unreportable(); }
}

uint32_t gemstone_boundary_hsa_amd_signal_wait_any(uint32_t p0, hsa_signal_t * p1, hsa_signal_condition_t * p2, hsa_signal_value_t * p3, uint64_t p4, hsa_wait_state_t p5, hsa_signal_value_t * p6) noexcept {
  try { return hsa_amd_signal_wait_any(p0, p1, p2, p3, p4, p5, p6); } catch (...) { gemstone::boundary::unreportable(); }
}

hsa_status_t gemstone_boundary_hsa_amd_svm_attributes_set(void * p0, size_t p1, hsa_amd_svm_attribute_pair_t * p2, size_t p3) noexcept {
  try { return hsa_amd_svm_attributes_set(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_code_object_deserialize(void * p0, size_t p1, const char * p2, hsa_code_object_t * p3) noexcept {
  try { return hsa_code_object_deserialize(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_code_object_destroy(hsa_code_object_t p0) noexcept {
  try { return hsa_code_object_destroy(p0); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_code_object_reader_create_from_file(hsa_file_t p0, hsa_code_object_reader_t * p1) noexcept {
  try { return hsa_code_object_reader_create_from_file(p0, p1); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_code_object_reader_create_from_memory(const void * p0, size_t p1, hsa_code_object_reader_t * p2) noexcept {
  try { return hsa_code_object_reader_create_from_memory(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_code_object_reader_destroy(hsa_code_object_reader_t p0) noexcept {
  try { return hsa_code_object_reader_destroy(p0); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_executable_create(hsa_profile_t p0, hsa_executable_state_t p1, const char * p2, hsa_executable_t * p3) noexcept {
  try { return hsa_executable_create(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_executable_create_alt(hsa_profile_t p0, hsa_default_float_rounding_mode_t p1, const char * p2, hsa_executable_t * p3) noexcept {
  try { return hsa_executable_create_alt(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_executable_destroy(hsa_executable_t p0) noexcept {
  try { return hsa_executable_destroy(p0); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_executable_freeze(hsa_executable_t p0, const char * p1) noexcept {
  try { return hsa_executable_freeze(p0, p1); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_executable_get_symbol(hsa_executable_t p0, const char * p1, const char * p2, hsa_agent_t p3, int32_t p4, hsa_executable_symbol_t * p5) noexcept {
  try { return hsa_executable_get_symbol(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_executable_get_symbol_by_name(hsa_executable_t p0, const char * p1, const hsa_agent_t * p2, hsa_executable_symbol_t * p3) noexcept {
  try { return hsa_executable_get_symbol_by_name(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_executable_load_agent_code_object(hsa_executable_t p0, hsa_agent_t p1, hsa_code_object_reader_t p2, const char * p3, hsa_loaded_code_object_t * p4) noexcept {
  try { return hsa_executable_load_agent_code_object(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_executable_load_code_object(hsa_executable_t p0, hsa_agent_t p1, hsa_code_object_t p2, const char * p3) noexcept {
  try { return hsa_executable_load_code_object(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_executable_load_program_code_object(hsa_executable_t p0, hsa_code_object_reader_t p1, const char * p2, hsa_loaded_code_object_t * p3) noexcept {
  try { return hsa_executable_load_program_code_object(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_executable_symbol_get_info(hsa_executable_symbol_t p0, hsa_executable_symbol_info_t p1, void * p2) noexcept {
  try { return hsa_executable_symbol_get_info(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_executable_validate(hsa_executable_t p0, uint32_t * p1) noexcept {
  try { return hsa_executable_validate(p0, p1); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_ext_image_clear(hsa_agent_t p0, hsa_ext_image_t p1, const void * p2, const hsa_ext_image_region_t * p3) noexcept {
  try { return hsa_ext_image_clear(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_ext_image_copy(hsa_agent_t p0, hsa_ext_image_t p1, const hsa_dim3_t * p2, hsa_ext_image_t p3, const hsa_dim3_t * p4, const hsa_dim3_t * p5) noexcept {
  try { return hsa_ext_image_copy(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_ext_image_create(hsa_agent_t p0, const hsa_ext_image_descriptor_t * p1, const void * p2, hsa_access_permission_t p3, hsa_ext_image_t * p4) noexcept {
  try { return hsa_ext_image_create(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_ext_image_create_with_layout(hsa_agent_t p0, const hsa_ext_image_descriptor_t * p1, const void * p2, hsa_access_permission_t p3, hsa_ext_image_data_layout_t p4, size_t p5, size_t p6, hsa_ext_image_t * p7) noexcept {
  try { return hsa_ext_image_create_with_layout(p0, p1, p2, p3, p4, p5, p6, p7); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_ext_image_data_get_info(hsa_agent_t p0, const hsa_ext_image_descriptor_t * p1, hsa_access_permission_t p2, hsa_ext_image_data_info_t * p3) noexcept {
  try { return hsa_ext_image_data_get_info(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_ext_image_data_get_info_with_layout(hsa_agent_t p0, const hsa_ext_image_descriptor_t * p1, hsa_access_permission_t p2, hsa_ext_image_data_layout_t p3, size_t p4, size_t p5, hsa_ext_image_data_info_t * p6) noexcept {
  try { return hsa_ext_image_data_get_info_with_layout(p0, p1, p2, p3, p4, p5, p6); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_ext_image_destroy(hsa_agent_t p0, hsa_ext_image_t p1) noexcept {
  try { return hsa_ext_image_destroy(p0, p1); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_ext_image_export(hsa_agent_t p0, hsa_ext_image_t p1, void * p2, size_t p3, size_t p4, const hsa_ext_image_region_t * p5) noexcept {
  try { return hsa_ext_image_export(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_ext_image_get_capability(hsa_agent_t p0, hsa_ext_image_geometry_t p1, const hsa_ext_image_format_t * p2, uint32_t * p3) noexcept {
  try { return hsa_ext_image_get_capability(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_ext_image_get_capability_with_layout(hsa_agent_t p0, hsa_ext_image_geometry_t p1, const hsa_ext_image_format_t * p2, hsa_ext_image_data_layout_t p3, uint32_t * p4) noexcept {
  try { return hsa_ext_image_get_capability_with_layout(p0, p1, p2, p3, p4); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_ext_image_import(hsa_agent_t p0, const void * p1, size_t p2, size_t p3, hsa_ext_image_t p4, const hsa_ext_image_region_t * p5) noexcept {
  try { return hsa_ext_image_import(p0, p1, p2, p3, p4, p5); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_init() noexcept {
  try { return hsa_init(); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_isa_compatible(hsa_isa_t p0, hsa_isa_t p1, bool * p2) noexcept {
  try { return hsa_isa_compatible(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_isa_from_name(const char * p0, hsa_isa_t * p1) noexcept {
  try { return hsa_isa_from_name(p0, p1); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_isa_get_info(hsa_isa_t p0, hsa_isa_info_t p1, uint32_t p2, void * p3) noexcept {
  try { return hsa_isa_get_info(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_isa_get_info_alt(hsa_isa_t p0, hsa_isa_info_t p1, void * p2) noexcept {
  try { return hsa_isa_get_info_alt(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_iterate_agents(hsa_status_t (*p0)(hsa_agent_t, void *), void * p1) noexcept {
  try { return hsa_iterate_agents(p0, p1); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_memory_allocate(hsa_region_t p0, size_t p1, void ** p2) noexcept {
  try { return hsa_memory_allocate(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_memory_assign_agent(void * p0, hsa_agent_t p1, hsa_access_permission_t p2) noexcept {
  try { return hsa_memory_assign_agent(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_memory_copy(void * p0, const void * p1, size_t p2) noexcept {
  try { return hsa_memory_copy(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_memory_deregister(void * p0, size_t p1) noexcept {
  try { return hsa_memory_deregister(p0, p1); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_memory_free(void * p0) noexcept {
  try { return hsa_memory_free(p0); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_memory_register(void * p0, size_t p1) noexcept {
  try { return hsa_memory_register(p0, p1); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

uint64_t gemstone_boundary_hsa_queue_add_write_index_acq_rel(const hsa_queue_t * p0, uint64_t p1) noexcept {
  try { return hsa_queue_add_write_index_acq_rel(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

uint64_t gemstone_boundary_hsa_queue_add_write_index_acquire(const hsa_queue_t * p0, uint64_t p1) noexcept {
  try { return hsa_queue_add_write_index_acquire(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

uint64_t gemstone_boundary_hsa_queue_add_write_index_relaxed(const hsa_queue_t * p0, uint64_t p1) noexcept {
  try { return hsa_queue_add_write_index_relaxed(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

uint64_t gemstone_boundary_hsa_queue_add_write_index_release(const hsa_queue_t * p0, uint64_t p1) noexcept {
  try { return hsa_queue_add_write_index_release(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

uint64_t gemstone_boundary_hsa_queue_add_write_index_scacq_screl(const hsa_queue_t * p0, uint64_t p1) noexcept {
  try { return hsa_queue_add_write_index_scacq_screl(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

uint64_t gemstone_boundary_hsa_queue_add_write_index_scacquire(const hsa_queue_t * p0, uint64_t p1) noexcept {
  try { return hsa_queue_add_write_index_scacquire(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

uint64_t gemstone_boundary_hsa_queue_add_write_index_screlease(const hsa_queue_t * p0, uint64_t p1) noexcept {
  try { return hsa_queue_add_write_index_screlease(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

uint64_t gemstone_boundary_hsa_queue_cas_write_index_acq_rel(const hsa_queue_t * p0, uint64_t p1, uint64_t p2) noexcept {
  try { return hsa_queue_cas_write_index_acq_rel(p0, p1, p2); } catch (...) { gemstone::boundary::unreportable(); }
}

uint64_t gemstone_boundary_hsa_queue_cas_write_index_acquire(const hsa_queue_t * p0, uint64_t p1, uint64_t p2) noexcept {
  try { return hsa_queue_cas_write_index_acquire(p0, p1, p2); } catch (...) { gemstone::boundary::unreportable(); }
}

uint64_t gemstone_boundary_hsa_queue_cas_write_index_relaxed(const hsa_queue_t * p0, uint64_t p1, uint64_t p2) noexcept {
  try { return hsa_queue_cas_write_index_relaxed(p0, p1, p2); } catch (...) { gemstone::boundary::unreportable(); }
}

uint64_t gemstone_boundary_hsa_queue_cas_write_index_release(const hsa_queue_t * p0, uint64_t p1, uint64_t p2) noexcept {
  try { return hsa_queue_cas_write_index_release(p0, p1, p2); } catch (...) { gemstone::boundary::unreportable(); }
}

uint64_t gemstone_boundary_hsa_queue_cas_write_index_scacq_screl(const hsa_queue_t * p0, uint64_t p1, uint64_t p2) noexcept {
  try { return hsa_queue_cas_write_index_scacq_screl(p0, p1, p2); } catch (...) { gemstone::boundary::unreportable(); }
}

uint64_t gemstone_boundary_hsa_queue_cas_write_index_scacquire(const hsa_queue_t * p0, uint64_t p1, uint64_t p2) noexcept {
  try { return hsa_queue_cas_write_index_scacquire(p0, p1, p2); } catch (...) { gemstone::boundary::unreportable(); }
}

uint64_t gemstone_boundary_hsa_queue_cas_write_index_screlease(const hsa_queue_t * p0, uint64_t p1, uint64_t p2) noexcept {
  try { return hsa_queue_cas_write_index_screlease(p0, p1, p2); } catch (...) { gemstone::boundary::unreportable(); }
}

hsa_status_t gemstone_boundary_hsa_queue_create(hsa_agent_t p0, uint32_t p1, hsa_queue_type32_t p2, void (*p3)(hsa_status_t, hsa_queue_t *, void *), void * p4, uint32_t p5, uint32_t p6, hsa_queue_t ** p7) noexcept {
  try { return hsa_queue_create(p0, p1, p2, p3, p4, p5, p6, p7); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_queue_destroy(hsa_queue_t * p0) noexcept {
  try { return hsa_queue_destroy(p0); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_queue_inactivate(hsa_queue_t * p0) noexcept {
  try { return hsa_queue_inactivate(p0); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

uint64_t gemstone_boundary_hsa_queue_load_read_index_acquire(const hsa_queue_t * p0) noexcept {
  try { return hsa_queue_load_read_index_acquire(p0); } catch (...) { gemstone::boundary::unreportable(); }
}

uint64_t gemstone_boundary_hsa_queue_load_read_index_relaxed(const hsa_queue_t * p0) noexcept {
  try { return hsa_queue_load_read_index_relaxed(p0); } catch (...) { gemstone::boundary::unreportable(); }
}

uint64_t gemstone_boundary_hsa_queue_load_read_index_scacquire(const hsa_queue_t * p0) noexcept {
  try { return hsa_queue_load_read_index_scacquire(p0); } catch (...) { gemstone::boundary::unreportable(); }
}

uint64_t gemstone_boundary_hsa_queue_load_write_index_acquire(const hsa_queue_t * p0) noexcept {
  try { return hsa_queue_load_write_index_acquire(p0); } catch (...) { gemstone::boundary::unreportable(); }
}

uint64_t gemstone_boundary_hsa_queue_load_write_index_relaxed(const hsa_queue_t * p0) noexcept {
  try { return hsa_queue_load_write_index_relaxed(p0); } catch (...) { gemstone::boundary::unreportable(); }
}

uint64_t gemstone_boundary_hsa_queue_load_write_index_scacquire(const hsa_queue_t * p0) noexcept {
  try { return hsa_queue_load_write_index_scacquire(p0); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_queue_store_read_index_relaxed(const hsa_queue_t * p0, uint64_t p1) noexcept {
  try { hsa_queue_store_read_index_relaxed(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_queue_store_read_index_release(const hsa_queue_t * p0, uint64_t p1) noexcept {
  try { hsa_queue_store_read_index_release(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_queue_store_read_index_screlease(const hsa_queue_t * p0, uint64_t p1) noexcept {
  try { hsa_queue_store_read_index_screlease(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_queue_store_write_index_relaxed(const hsa_queue_t * p0, uint64_t p1) noexcept {
  try { hsa_queue_store_write_index_relaxed(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_queue_store_write_index_release(const hsa_queue_t * p0, uint64_t p1) noexcept {
  try { hsa_queue_store_write_index_release(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_queue_store_write_index_screlease(const hsa_queue_t * p0, uint64_t p1) noexcept {
  try { hsa_queue_store_write_index_screlease(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

hsa_status_t gemstone_boundary_hsa_region_get_info(hsa_region_t p0, hsa_region_info_t p1, void * p2) noexcept {
  try { return hsa_region_get_info(p0, p1, p2); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_shut_down() noexcept {
  try { return hsa_shut_down(); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

void gemstone_boundary_hsa_signal_add_acq_rel(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_add_acq_rel(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_add_acquire(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_add_acquire(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_add_relaxed(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_add_relaxed(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_add_release(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_add_release(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_add_scacq_screl(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_add_scacq_screl(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_add_scacquire(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_add_scacquire(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_add_screlease(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_add_screlease(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_and_acq_rel(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_and_acq_rel(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_and_acquire(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_and_acquire(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_and_relaxed(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_and_relaxed(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_and_release(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_and_release(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_and_scacq_screl(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_and_scacq_screl(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_and_scacquire(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_and_scacquire(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_and_screlease(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_and_screlease(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

hsa_signal_value_t gemstone_boundary_hsa_signal_cas_acq_rel(hsa_signal_t p0, hsa_signal_value_t p1, hsa_signal_value_t p2) noexcept {
  try { return hsa_signal_cas_acq_rel(p0, p1, p2); } catch (...) { gemstone::boundary::unreportable(); }
}

hsa_signal_value_t gemstone_boundary_hsa_signal_cas_acquire(hsa_signal_t p0, hsa_signal_value_t p1, hsa_signal_value_t p2) noexcept {
  try { return hsa_signal_cas_acquire(p0, p1, p2); } catch (...) { gemstone::boundary::unreportable(); }
}

hsa_signal_value_t gemstone_boundary_hsa_signal_cas_relaxed(hsa_signal_t p0, hsa_signal_value_t p1, hsa_signal_value_t p2) noexcept {
  try { return hsa_signal_cas_relaxed(p0, p1, p2); } catch (...) { gemstone::boundary::unreportable(); }
}

hsa_signal_value_t gemstone_boundary_hsa_signal_cas_release(hsa_signal_t p0, hsa_signal_value_t p1, hsa_signal_value_t p2) noexcept {
  try { return hsa_signal_cas_release(p0, p1, p2); } catch (...) { gemstone::boundary::unreportable(); }
}

hsa_signal_value_t gemstone_boundary_hsa_signal_cas_scacq_screl(hsa_signal_t p0, hsa_signal_value_t p1, hsa_signal_value_t p2) noexcept {
  try { return hsa_signal_cas_scacq_screl(p0, p1, p2); } catch (...) { gemstone::boundary::unreportable(); }
}

hsa_signal_value_t gemstone_boundary_hsa_signal_cas_scacquire(hsa_signal_t p0, hsa_signal_value_t p1, hsa_signal_value_t p2) noexcept {
  try { return hsa_signal_cas_scacquire(p0, p1, p2); } catch (...) { gemstone::boundary::unreportable(); }
}

hsa_signal_value_t gemstone_boundary_hsa_signal_cas_screlease(hsa_signal_t p0, hsa_signal_value_t p1, hsa_signal_value_t p2) noexcept {
  try { return hsa_signal_cas_screlease(p0, p1, p2); } catch (...) { gemstone::boundary::unreportable(); }
}

hsa_status_t gemstone_boundary_hsa_signal_create(hsa_signal_value_t p0, uint32_t p1, const hsa_agent_t * p2, hsa_signal_t * p3) noexcept {
  try { return hsa_signal_create(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_signal_destroy(hsa_signal_t p0) noexcept {
  try { return hsa_signal_destroy(p0); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_signal_value_t gemstone_boundary_hsa_signal_exchange_acq_rel(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { return hsa_signal_exchange_acq_rel(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

hsa_signal_value_t gemstone_boundary_hsa_signal_exchange_acquire(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { return hsa_signal_exchange_acquire(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

hsa_signal_value_t gemstone_boundary_hsa_signal_exchange_relaxed(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { return hsa_signal_exchange_relaxed(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

hsa_signal_value_t gemstone_boundary_hsa_signal_exchange_release(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { return hsa_signal_exchange_release(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

hsa_signal_value_t gemstone_boundary_hsa_signal_exchange_scacq_screl(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { return hsa_signal_exchange_scacq_screl(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

hsa_signal_value_t gemstone_boundary_hsa_signal_exchange_scacquire(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { return hsa_signal_exchange_scacquire(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

hsa_signal_value_t gemstone_boundary_hsa_signal_exchange_screlease(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { return hsa_signal_exchange_screlease(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

hsa_signal_value_t gemstone_boundary_hsa_signal_load_acquire(hsa_signal_t p0) noexcept {
  try { return hsa_signal_load_acquire(p0); } catch (...) { gemstone::boundary::unreportable(); }
}

hsa_signal_value_t gemstone_boundary_hsa_signal_load_relaxed(hsa_signal_t p0) noexcept {
  try { return hsa_signal_load_relaxed(p0); } catch (...) { gemstone::boundary::unreportable(); }
}

hsa_signal_value_t gemstone_boundary_hsa_signal_load_scacquire(hsa_signal_t p0) noexcept {
  try { return hsa_signal_load_scacquire(p0); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_or_acq_rel(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_or_acq_rel(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_or_acquire(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_or_acquire(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_or_relaxed(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_or_relaxed(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_or_release(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_or_release(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_or_scacq_screl(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_or_scacq_screl(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_or_scacquire(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_or_scacquire(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_or_screlease(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_or_screlease(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_silent_store_relaxed(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_silent_store_relaxed(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_silent_store_screlease(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_silent_store_screlease(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_store_relaxed(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_store_relaxed(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_store_release(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_store_release(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_store_screlease(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_store_screlease(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_subtract_acq_rel(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_subtract_acq_rel(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_subtract_acquire(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_subtract_acquire(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_subtract_relaxed(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_subtract_relaxed(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_subtract_release(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_subtract_release(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_subtract_scacq_screl(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_subtract_scacq_screl(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_subtract_scacquire(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_subtract_scacquire(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_subtract_screlease(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_subtract_screlease(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

hsa_signal_value_t gemstone_boundary_hsa_signal_wait_acquire(hsa_signal_t p0, hsa_signal_condition_t p1, hsa_signal_value_t p2, uint64_t p3, hsa_wait_state_t p4) noexcept {
  try { return hsa_signal_wait_acquire(p0, p1, p2, p3, p4); } catch (...) { gemstone::boundary::unreportable(); }
}

hsa_signal_value_t gemstone_boundary_hsa_signal_wait_relaxed(hsa_signal_t p0, hsa_signal_condition_t p1, hsa_signal_value_t p2, uint64_t p3, hsa_wait_state_t p4) noexcept {
  try { return hsa_signal_wait_relaxed(p0, p1, p2, p3, p4); } catch (...) { gemstone::boundary::unreportable(); }
}

hsa_signal_value_t gemstone_boundary_hsa_signal_wait_scacquire(hsa_signal_t p0, hsa_signal_condition_t p1, hsa_signal_value_t p2, uint64_t p3, hsa_wait_state_t p4) noexcept {
  try { return hsa_signal_wait_scacquire(p0, p1, p2, p3, p4); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_xor_acq_rel(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_xor_acq_rel(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_xor_acquire(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_xor_acquire(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_xor_relaxed(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_xor_relaxed(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_xor_release(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_xor_release(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_xor_scacq_screl(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_xor_scacq_screl(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_xor_scacquire(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_xor_scacquire(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

void gemstone_boundary_hsa_signal_xor_screlease(hsa_signal_t p0, hsa_signal_value_t p1) noexcept {
  try { hsa_signal_xor_screlease(p0, p1); } catch (...) { gemstone::boundary::unreportable(); }
}

hsa_status_t gemstone_boundary_hsa_status_string(hsa_status_t p0, const char ** p1) noexcept {
  try { return hsa_status_string(p0, p1); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_system_extension_supported(uint16_t p0, uint16_t p1, uint16_t p2, bool * p3) noexcept {
  try { return hsa_system_extension_supported(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_system_get_info(hsa_system_info_t p0, void * p1) noexcept {
  try { return hsa_system_get_info(p0, p1); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_system_get_major_extension_table(uint16_t p0, uint16_t p1, size_t p2, void * p3) noexcept {
  try { return hsa_system_get_major_extension_table(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

hsa_status_t gemstone_boundary_hsa_system_major_extension_supported(uint16_t p0, uint16_t p1, uint16_t * p2, bool * p3) noexcept {
  try { return hsa_system_major_extension_supported(p0, p1, p2, p3); } catch (...) { return gemstone::boundary::failure<hsa_status_t>(HSA_STATUS_ERROR_OUT_OF_RESOURCES, HSA_STATUS_ERROR); }
}

#if !defined(_WIN32)
int gemstone_boundary_lstat(const char * p0, struct stat * p1) noexcept {
  try { return gemstone_lstat(p0, p1); } catch (const std::bad_alloc &) { errno = ENOMEM; return -1; } catch (...) { errno = EIO; return -1; }
}

int gemstone_boundary_lstat64(const char * p0, struct stat64 * p1) noexcept {
  try { return gemstone_lstat64(p0, p1); } catch (const std::bad_alloc &) { errno = ENOMEM; return -1; } catch (...) { errno = EIO; return -1; }
}

int gemstone_boundary_open(const char * p0, int p1, ...) noexcept {
  mode_t p2 = 0;
  bool wantsMode = (p1 & O_CREAT) != 0;
#ifdef O_TMPFILE
  wantsMode = wantsMode || (p1 & O_TMPFILE) == O_TMPFILE;
#endif
  if (wantsMode) {
    va_list arguments;
    va_start(arguments, p1);
    p2 = static_cast<mode_t>(va_arg(arguments, int));
    va_end(arguments);
  }
  try { return open(p0, p1, p2); } catch (const std::bad_alloc &) { errno = ENOMEM; return -1; } catch (...) { errno = EIO; return -1; }
}

int gemstone_boundary_open64(const char * p0, int p1, ...) noexcept {
  mode_t p2 = 0;
  bool wantsMode = (p1 & O_CREAT) != 0;
#ifdef O_TMPFILE
  wantsMode = wantsMode || (p1 & O_TMPFILE) == O_TMPFILE;
#endif
  if (wantsMode) {
    va_list arguments;
    va_start(arguments, p1);
    p2 = static_cast<mode_t>(va_arg(arguments, int));
    va_end(arguments);
  }
  try { return open64(p0, p1, p2); } catch (const std::bad_alloc &) { errno = ENOMEM; return -1; } catch (...) { errno = EIO; return -1; }
}

int gemstone_boundary_openat(int p0, const char * p1, int p2, ...) noexcept {
  mode_t p3 = 0;
  bool wantsMode = (p2 & O_CREAT) != 0;
#ifdef O_TMPFILE
  wantsMode = wantsMode || (p2 & O_TMPFILE) == O_TMPFILE;
#endif
  if (wantsMode) {
    va_list arguments;
    va_start(arguments, p2);
    p3 = static_cast<mode_t>(va_arg(arguments, int));
    va_end(arguments);
  }
  try { return openat(p0, p1, p2, p3); } catch (const std::bad_alloc &) { errno = ENOMEM; return -1; } catch (...) { errno = EIO; return -1; }
}

int gemstone_boundary_openat64(int p0, const char * p1, int p2, ...) noexcept {
  mode_t p3 = 0;
  bool wantsMode = (p2 & O_CREAT) != 0;
#ifdef O_TMPFILE
  wantsMode = wantsMode || (p2 & O_TMPFILE) == O_TMPFILE;
#endif
  if (wantsMode) {
    va_list arguments;
    va_start(arguments, p2);
    p3 = static_cast<mode_t>(va_arg(arguments, int));
    va_end(arguments);
  }
  try { return openat64(p0, p1, p2, p3); } catch (const std::bad_alloc &) { errno = ENOMEM; return -1; } catch (...) { errno = EIO; return -1; }
}

int gemstone_boundary_stat(const char * p0, struct stat * p1) noexcept {
  try { return gemstone_stat(p0, p1); } catch (const std::bad_alloc &) { errno = ENOMEM; return -1; } catch (...) { errno = EIO; return -1; }
}

int gemstone_boundary_stat64(const char * p0, struct stat64 * p1) noexcept {
  try { return gemstone_stat64(p0, p1); } catch (const std::bad_alloc &) { errno = ENOMEM; return -1; } catch (...) { errno = EIO; return -1; }
}
#endif




}
