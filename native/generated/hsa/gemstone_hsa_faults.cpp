/* Generated from the official API manifest format 6. Regenerate with: sbt codegen */
#include <hsa.h>
#include <hsa_ext_amd.h>

#include <boundary_faults.hpp>

#ifndef GEMSTONE_FAULT_LABEL
  #error "GEMSTONE_FAULT_LABEL selects the symbol prefix the faulting functions take"
#endif
#ifndef GEMSTONE_FAULT_LIBC_LABEL
  #error "GEMSTONE_FAULT_LIBC_LABEL selects the symbol prefix the faulting C library functions take"
#endif

extern "C" {
int gemstone_fault_access(const char *, int) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LIBC_LABEL "access"));
int gemstone_fault_access(const char *, int) { gemstone::fault::raise(); }
int gemstone_fault_faccessat(int, const char *, int, int) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LIBC_LABEL "faccessat"));
int gemstone_fault_faccessat(int, const char *, int, int) { gemstone::fault::raise(); }
int gemstone_fault_fstatat(int, const char *, struct stat *, int) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LIBC_LABEL "fstatat"));
int gemstone_fault_fstatat(int, const char *, struct stat *, int) { gemstone::fault::raise(); }
int gemstone_fault_fstatat64(int, const char *, struct stat64 *, int) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LIBC_LABEL "fstatat64"));
int gemstone_fault_fstatat64(int, const char *, struct stat64 *, int) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_gemstone_hsa_executable_write_global(hsa_executable_t, const char *, const void *, size_t, size_t) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "gemstone_hsa_executable_write_global"));
hsa_status_t gemstone_fault_gemstone_hsa_executable_write_global(hsa_executable_t, const char *, const void *, size_t, size_t) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_gemstone_hsa_memory_copy_pitched(void *, size_t, size_t, const void *, size_t, size_t, size_t, size_t,
                                                             size_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                "gemstone_hsa_memory_copy_pitched"));
hsa_status_t gemstone_fault_gemstone_hsa_memory_copy_pitched(void *, size_t, size_t, const void *, size_t, size_t, size_t, size_t, size_t) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_gemstone_hsa_revoke_allocation_access(void *, uint32_t) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "gemstone_hsa_revoke_allocation_access"));
hsa_status_t gemstone_fault_gemstone_hsa_revoke_allocation_access(void *, uint32_t) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_agent_extension_supported(uint16_t, hsa_agent_t, uint16_t, uint16_t,
                                                          bool *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                             "hsa_agent_extension_supported"));
hsa_status_t gemstone_fault_hsa_agent_extension_supported(uint16_t, hsa_agent_t, uint16_t, uint16_t, bool *) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_agent_get_info(hsa_agent_t, hsa_agent_info_t,
                                               void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_agent_get_info"));
hsa_status_t gemstone_fault_hsa_agent_get_info(hsa_agent_t, hsa_agent_info_t, void *) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_agent_iterate_isas(hsa_agent_t, hsa_status_t (*)(hsa_isa_t, void *),
                                                   void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_agent_iterate_isas"));
hsa_status_t gemstone_fault_hsa_agent_iterate_isas(hsa_agent_t, hsa_status_t (*)(hsa_isa_t, void *), void *) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_agent_iterate_regions(hsa_agent_t, hsa_status_t (*)(hsa_region_t, void *),
                                                      void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_agent_iterate_regions"));
hsa_status_t gemstone_fault_hsa_agent_iterate_regions(hsa_agent_t, hsa_status_t (*)(hsa_region_t, void *), void *) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_agent_major_extension_supported(uint16_t, hsa_agent_t, uint16_t, uint16_t *,
                                                                bool *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                   "hsa_agent_major_extension_supported"));
hsa_status_t gemstone_fault_hsa_agent_major_extension_supported(uint16_t, hsa_agent_t, uint16_t, uint16_t *, bool *) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_amd_agent_iterate_memory_pools(hsa_agent_t, hsa_status_t (*)(hsa_amd_memory_pool_t, void *),
                                                               void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                  "hsa_amd_agent_iterate_memory_pools"));
hsa_status_t gemstone_fault_hsa_amd_agent_iterate_memory_pools(hsa_agent_t, hsa_status_t (*)(hsa_amd_memory_pool_t, void *), void *) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_amd_agent_memory_pool_get_info(hsa_agent_t, hsa_amd_memory_pool_t, hsa_amd_agent_memory_pool_info_t,
                                                               void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                  "hsa_amd_agent_memory_pool_get_info"));
hsa_status_t gemstone_fault_hsa_amd_agent_memory_pool_get_info(hsa_agent_t, hsa_amd_memory_pool_t, hsa_amd_agent_memory_pool_info_t,
                                                               void *) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_amd_agents_allow_access(uint32_t, const hsa_agent_t *, const uint32_t *,
                                                        const void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                 "hsa_amd_agents_allow_access"));
hsa_status_t gemstone_fault_hsa_amd_agents_allow_access(uint32_t, const hsa_agent_t *, const uint32_t *, const void *) {
  gemstone::fault::raise();
}
hsa_status_t
gemstone_fault_hsa_amd_memory_async_copy(void *, hsa_agent_t, const void *, hsa_agent_t, size_t, uint32_t, const hsa_signal_t *,
                                         hsa_signal_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_amd_memory_async_copy"));
hsa_status_t gemstone_fault_hsa_amd_memory_async_copy(void *, hsa_agent_t, const void *, hsa_agent_t, size_t, uint32_t,
                                                      const hsa_signal_t *, hsa_signal_t) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_amd_memory_async_copy_on_engine(void *, hsa_agent_t, const void *, hsa_agent_t, size_t, uint32_t,
                                                                const hsa_signal_t *, hsa_signal_t, hsa_amd_sdma_engine_id_t,
                                                                bool) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                 "hsa_amd_memory_async_copy_on_engine"));
hsa_status_t gemstone_fault_hsa_amd_memory_async_copy_on_engine(void *, hsa_agent_t, const void *, hsa_agent_t, size_t, uint32_t,
                                                                const hsa_signal_t *, hsa_signal_t, hsa_amd_sdma_engine_id_t, bool) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_amd_memory_copy_engine_status(hsa_agent_t, hsa_agent_t,
                                                              uint32_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                     "hsa_amd_memory_copy_engine_status"));
hsa_status_t gemstone_fault_hsa_amd_memory_copy_engine_status(hsa_agent_t, hsa_agent_t, uint32_t *) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_amd_memory_fill(void *, uint32_t,
                                                size_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_amd_memory_fill"));
hsa_status_t gemstone_fault_hsa_amd_memory_fill(void *, uint32_t, size_t) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_amd_memory_get_preferred_copy_engine(hsa_agent_t, hsa_agent_t, uint32_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_amd_memory_get_preferred_copy_engine"));
hsa_status_t gemstone_fault_hsa_amd_memory_get_preferred_copy_engine(hsa_agent_t, hsa_agent_t, uint32_t *) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_amd_memory_lock(void *, size_t, hsa_agent_t *, int,
                                                void **) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_amd_memory_lock"));
hsa_status_t gemstone_fault_hsa_amd_memory_lock(void *, size_t, hsa_agent_t *, int, void **) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_amd_memory_lock_to_pool(void *, size_t, hsa_agent_t *, int, hsa_amd_memory_pool_t, uint32_t,
                                                        void **) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                            "hsa_amd_memory_lock_to_pool"));
hsa_status_t gemstone_fault_hsa_amd_memory_lock_to_pool(void *, size_t, hsa_agent_t *, int, hsa_amd_memory_pool_t, uint32_t, void **) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_amd_memory_pool_allocate(hsa_amd_memory_pool_t, size_t, uint32_t,
                                                         void **) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                             "hsa_amd_memory_pool_allocate"));
hsa_status_t gemstone_fault_hsa_amd_memory_pool_allocate(hsa_amd_memory_pool_t, size_t, uint32_t, void **) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_amd_memory_pool_free(void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_amd_memory_pool_free"));
hsa_status_t gemstone_fault_hsa_amd_memory_pool_free(void *) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_amd_memory_pool_get_info(hsa_amd_memory_pool_t, hsa_amd_memory_pool_info_t,
                                                         void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                            "hsa_amd_memory_pool_get_info"));
hsa_status_t gemstone_fault_hsa_amd_memory_pool_get_info(hsa_amd_memory_pool_t, hsa_amd_memory_pool_info_t, void *) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_amd_memory_unlock(void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_amd_memory_unlock"));
hsa_status_t gemstone_fault_hsa_amd_memory_unlock(void *) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_amd_pointer_info(const void *, hsa_amd_pointer_info_t *, void *(*)(size_t), uint32_t *,
                                                 hsa_agent_t **) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_amd_pointer_info"));
hsa_status_t gemstone_fault_hsa_amd_pointer_info(const void *, hsa_amd_pointer_info_t *, void *(*)(size_t), uint32_t *, hsa_agent_t **) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_amd_profiling_async_copy_enable(bool) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                 "hsa_amd_profiling_async_copy_enable"));
hsa_status_t gemstone_fault_hsa_amd_profiling_async_copy_enable(bool) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_amd_profiling_get_async_copy_time(hsa_signal_t, hsa_amd_profiling_async_copy_time_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_amd_profiling_get_async_copy_time"));
hsa_status_t gemstone_fault_hsa_amd_profiling_get_async_copy_time(hsa_signal_t, hsa_amd_profiling_async_copy_time_t *) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_amd_profiling_get_dispatch_time(hsa_agent_t, hsa_signal_t, hsa_amd_profiling_dispatch_time_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_amd_profiling_get_dispatch_time"));
hsa_status_t gemstone_fault_hsa_amd_profiling_get_dispatch_time(hsa_agent_t, hsa_signal_t, hsa_amd_profiling_dispatch_time_t *) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_amd_profiling_set_profiler_enabled(hsa_queue_t *, int) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_amd_profiling_set_profiler_enabled"));
hsa_status_t gemstone_fault_hsa_amd_profiling_set_profiler_enabled(hsa_queue_t *, int) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_amd_register_system_event_handler(hsa_amd_system_event_callback_t, void *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_amd_register_system_event_handler"));
hsa_status_t gemstone_fault_hsa_amd_register_system_event_handler(hsa_amd_system_event_callback_t, void *) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_amd_signal_async_handler(hsa_signal_t, hsa_signal_condition_t, hsa_signal_value_t, hsa_amd_signal_handler,
                                                         void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                            "hsa_amd_signal_async_handler"));
hsa_status_t gemstone_fault_hsa_amd_signal_async_handler(hsa_signal_t, hsa_signal_condition_t, hsa_signal_value_t, hsa_amd_signal_handler,
                                                         void *) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_amd_signal_create(hsa_signal_value_t, uint32_t, const hsa_agent_t *, uint64_t,
                                                  hsa_signal_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_amd_signal_create"));
hsa_status_t gemstone_fault_hsa_amd_signal_create(hsa_signal_value_t, uint32_t, const hsa_agent_t *, uint64_t, hsa_signal_t *) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_amd_signal_value_pointer(hsa_signal_t, volatile hsa_signal_value_t **) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_amd_signal_value_pointer"));
hsa_status_t gemstone_fault_hsa_amd_signal_value_pointer(hsa_signal_t, volatile hsa_signal_value_t **) { gemstone::fault::raise(); }
uint32_t
gemstone_fault_hsa_amd_signal_wait_all(uint32_t, hsa_signal_t *, hsa_signal_condition_t *, hsa_signal_value_t *, uint64_t, hsa_wait_state_t,
                                       hsa_signal_value_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_amd_signal_wait_all"));
uint32_t gemstone_fault_hsa_amd_signal_wait_all(uint32_t, hsa_signal_t *, hsa_signal_condition_t *, hsa_signal_value_t *, uint64_t,
                                                hsa_wait_state_t, hsa_signal_value_t *) {
  gemstone::fault::raise();
}
uint32_t
gemstone_fault_hsa_amd_signal_wait_any(uint32_t, hsa_signal_t *, hsa_signal_condition_t *, hsa_signal_value_t *, uint64_t, hsa_wait_state_t,
                                       hsa_signal_value_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_amd_signal_wait_any"));
uint32_t gemstone_fault_hsa_amd_signal_wait_any(uint32_t, hsa_signal_t *, hsa_signal_condition_t *, hsa_signal_value_t *, uint64_t,
                                                hsa_wait_state_t, hsa_signal_value_t *) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_amd_svm_attributes_set(void *, size_t, hsa_amd_svm_attribute_pair_t *,
                                                       size_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                          "hsa_amd_svm_attributes_set"));
hsa_status_t gemstone_fault_hsa_amd_svm_attributes_set(void *, size_t, hsa_amd_svm_attribute_pair_t *, size_t) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_code_object_deserialize(void *, size_t, const char *,
                                                        hsa_code_object_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                        "hsa_code_object_deserialize"));
hsa_status_t gemstone_fault_hsa_code_object_deserialize(void *, size_t, const char *, hsa_code_object_t *) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_code_object_destroy(hsa_code_object_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                  "hsa_code_object_destroy"));
hsa_status_t gemstone_fault_hsa_code_object_destroy(hsa_code_object_t) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_code_object_reader_create_from_file(hsa_file_t, hsa_code_object_reader_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_code_object_reader_create_from_file"));
hsa_status_t gemstone_fault_hsa_code_object_reader_create_from_file(hsa_file_t, hsa_code_object_reader_t *) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_code_object_reader_create_from_memory(const void *, size_t, hsa_code_object_reader_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_code_object_reader_create_from_memory"));
hsa_status_t gemstone_fault_hsa_code_object_reader_create_from_memory(const void *, size_t, hsa_code_object_reader_t *) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_code_object_reader_destroy(hsa_code_object_reader_t) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_code_object_reader_destroy"));
hsa_status_t gemstone_fault_hsa_code_object_reader_destroy(hsa_code_object_reader_t) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_executable_create(hsa_profile_t, hsa_executable_state_t, const char *,
                                                  hsa_executable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                 "hsa_executable_create"));
hsa_status_t gemstone_fault_hsa_executable_create(hsa_profile_t, hsa_executable_state_t, const char *, hsa_executable_t *) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_executable_create_alt(hsa_profile_t, hsa_default_float_rounding_mode_t, const char *,
                                                      hsa_executable_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                     "hsa_executable_create_alt"));
hsa_status_t gemstone_fault_hsa_executable_create_alt(hsa_profile_t, hsa_default_float_rounding_mode_t, const char *, hsa_executable_t *) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_executable_destroy(hsa_executable_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                "hsa_executable_destroy"));
hsa_status_t gemstone_fault_hsa_executable_destroy(hsa_executable_t) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_executable_freeze(hsa_executable_t,
                                                  const char *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_executable_freeze"));
hsa_status_t gemstone_fault_hsa_executable_freeze(hsa_executable_t, const char *) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_executable_get_symbol(hsa_executable_t, const char *, const char *, hsa_agent_t, int32_t,
                                                      hsa_executable_symbol_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                            "hsa_executable_get_symbol"));
hsa_status_t gemstone_fault_hsa_executable_get_symbol(hsa_executable_t, const char *, const char *, hsa_agent_t, int32_t,
                                                      hsa_executable_symbol_t *) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_executable_get_symbol_by_name(
    hsa_executable_t, const char *, const hsa_agent_t *,
    hsa_executable_symbol_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_executable_get_symbol_by_name"));
hsa_status_t gemstone_fault_hsa_executable_get_symbol_by_name(hsa_executable_t, const char *, const hsa_agent_t *,
                                                              hsa_executable_symbol_t *) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_executable_load_agent_code_object(
    hsa_executable_t, hsa_agent_t, hsa_code_object_reader_t, const char *,
    hsa_loaded_code_object_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_executable_load_agent_code_object"));
hsa_status_t gemstone_fault_hsa_executable_load_agent_code_object(hsa_executable_t, hsa_agent_t, hsa_code_object_reader_t, const char *,
                                                                  hsa_loaded_code_object_t *) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_executable_load_code_object(hsa_executable_t, hsa_agent_t, hsa_code_object_t,
                                                            const char *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                     "hsa_executable_load_code_object"));
hsa_status_t gemstone_fault_hsa_executable_load_code_object(hsa_executable_t, hsa_agent_t, hsa_code_object_t, const char *) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_executable_load_program_code_object(
    hsa_executable_t, hsa_code_object_reader_t, const char *,
    hsa_loaded_code_object_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_executable_load_program_code_object"));
hsa_status_t gemstone_fault_hsa_executable_load_program_code_object(hsa_executable_t, hsa_code_object_reader_t, const char *,
                                                                    hsa_loaded_code_object_t *) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_executable_symbol_get_info(hsa_executable_symbol_t, hsa_executable_symbol_info_t,
                                                           void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                              "hsa_executable_symbol_get_info"));
hsa_status_t gemstone_fault_hsa_executable_symbol_get_info(hsa_executable_symbol_t, hsa_executable_symbol_info_t, void *) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_executable_validate(hsa_executable_t,
                                                    uint32_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_executable_validate"));
hsa_status_t gemstone_fault_hsa_executable_validate(hsa_executable_t, uint32_t *) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_ext_image_clear(hsa_agent_t, hsa_ext_image_t, const void *,
                                                const hsa_ext_image_region_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                           "hsa_ext_image_clear"));
hsa_status_t gemstone_fault_hsa_ext_image_clear(hsa_agent_t, hsa_ext_image_t, const void *, const hsa_ext_image_region_t *) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_ext_image_copy(hsa_agent_t, hsa_ext_image_t, const hsa_dim3_t *, hsa_ext_image_t, const hsa_dim3_t *,
                                               const hsa_dim3_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_ext_image_copy"));
hsa_status_t gemstone_fault_hsa_ext_image_copy(hsa_agent_t, hsa_ext_image_t, const hsa_dim3_t *, hsa_ext_image_t, const hsa_dim3_t *,
                                               const hsa_dim3_t *) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_ext_image_create(hsa_agent_t, const hsa_ext_image_descriptor_t *, const void *, hsa_access_permission_t,
                                                 hsa_ext_image_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                               "hsa_ext_image_create"));
hsa_status_t gemstone_fault_hsa_ext_image_create(hsa_agent_t, const hsa_ext_image_descriptor_t *, const void *, hsa_access_permission_t,
                                                 hsa_ext_image_t *) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_ext_image_create_with_layout(
    hsa_agent_t, const hsa_ext_image_descriptor_t *, const void *, hsa_access_permission_t, hsa_ext_image_data_layout_t, size_t, size_t,
    hsa_ext_image_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_ext_image_create_with_layout"));
hsa_status_t gemstone_fault_hsa_ext_image_create_with_layout(hsa_agent_t, const hsa_ext_image_descriptor_t *, const void *,
                                                             hsa_access_permission_t, hsa_ext_image_data_layout_t, size_t, size_t,
                                                             hsa_ext_image_t *) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_ext_image_data_get_info(
    hsa_agent_t, const hsa_ext_image_descriptor_t *, hsa_access_permission_t,
    hsa_ext_image_data_info_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_ext_image_data_get_info"));
hsa_status_t gemstone_fault_hsa_ext_image_data_get_info(hsa_agent_t, const hsa_ext_image_descriptor_t *, hsa_access_permission_t,
                                                        hsa_ext_image_data_info_t *) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_ext_image_data_get_info_with_layout(
    hsa_agent_t, const hsa_ext_image_descriptor_t *, hsa_access_permission_t, hsa_ext_image_data_layout_t, size_t, size_t,
    hsa_ext_image_data_info_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_ext_image_data_get_info_with_layout"));
hsa_status_t gemstone_fault_hsa_ext_image_data_get_info_with_layout(hsa_agent_t, const hsa_ext_image_descriptor_t *,
                                                                    hsa_access_permission_t, hsa_ext_image_data_layout_t, size_t, size_t,
                                                                    hsa_ext_image_data_info_t *) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_ext_image_destroy(hsa_agent_t, hsa_ext_image_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                           "hsa_ext_image_destroy"));
hsa_status_t gemstone_fault_hsa_ext_image_destroy(hsa_agent_t, hsa_ext_image_t) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_ext_image_export(hsa_agent_t, hsa_ext_image_t, void *, size_t, size_t,
                                                 const hsa_ext_image_region_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                            "hsa_ext_image_export"));
hsa_status_t gemstone_fault_hsa_ext_image_export(hsa_agent_t, hsa_ext_image_t, void *, size_t, size_t, const hsa_ext_image_region_t *) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_ext_image_get_capability(hsa_agent_t, hsa_ext_image_geometry_t, const hsa_ext_image_format_t *,
                                                         uint32_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                "hsa_ext_image_get_capability"));
hsa_status_t gemstone_fault_hsa_ext_image_get_capability(hsa_agent_t, hsa_ext_image_geometry_t, const hsa_ext_image_format_t *,
                                                         uint32_t *) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_ext_image_get_capability_with_layout(
    hsa_agent_t, hsa_ext_image_geometry_t, const hsa_ext_image_format_t *, hsa_ext_image_data_layout_t,
    uint32_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_ext_image_get_capability_with_layout"));
hsa_status_t gemstone_fault_hsa_ext_image_get_capability_with_layout(hsa_agent_t, hsa_ext_image_geometry_t, const hsa_ext_image_format_t *,
                                                                     hsa_ext_image_data_layout_t, uint32_t *) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_ext_image_import(hsa_agent_t, const void *, size_t, size_t, hsa_ext_image_t,
                                                 const hsa_ext_image_region_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                            "hsa_ext_image_import"));
hsa_status_t gemstone_fault_hsa_ext_image_import(hsa_agent_t, const void *, size_t, size_t, hsa_ext_image_t,
                                                 const hsa_ext_image_region_t *) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_init() __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_init"));
hsa_status_t gemstone_fault_hsa_init() { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_isa_compatible(hsa_isa_t, hsa_isa_t,
                                               bool *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_isa_compatible"));
hsa_status_t gemstone_fault_hsa_isa_compatible(hsa_isa_t, hsa_isa_t, bool *) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_isa_from_name(const char *,
                                              hsa_isa_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_isa_from_name"));
hsa_status_t gemstone_fault_hsa_isa_from_name(const char *, hsa_isa_t *) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_isa_get_info(hsa_isa_t, hsa_isa_info_t, uint32_t,
                                             void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_isa_get_info"));
hsa_status_t gemstone_fault_hsa_isa_get_info(hsa_isa_t, hsa_isa_info_t, uint32_t, void *) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_isa_get_info_alt(hsa_isa_t, hsa_isa_info_t,
                                                 void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_isa_get_info_alt"));
hsa_status_t gemstone_fault_hsa_isa_get_info_alt(hsa_isa_t, hsa_isa_info_t, void *) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_iterate_agents(hsa_status_t (*)(hsa_agent_t, void *),
                                               void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_iterate_agents"));
hsa_status_t gemstone_fault_hsa_iterate_agents(hsa_status_t (*)(hsa_agent_t, void *), void *) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_memory_allocate(hsa_region_t, size_t,
                                                void **) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_memory_allocate"));
hsa_status_t gemstone_fault_hsa_memory_allocate(hsa_region_t, size_t, void **) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_memory_assign_agent(void *, hsa_agent_t,
                                                    hsa_access_permission_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                        "hsa_memory_assign_agent"));
hsa_status_t gemstone_fault_hsa_memory_assign_agent(void *, hsa_agent_t, hsa_access_permission_t) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_memory_copy(void *, const void *,
                                            size_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_memory_copy"));
hsa_status_t gemstone_fault_hsa_memory_copy(void *, const void *, size_t) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_memory_deregister(void *, size_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_memory_deregister"));
hsa_status_t gemstone_fault_hsa_memory_deregister(void *, size_t) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_memory_free(void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_memory_free"));
hsa_status_t gemstone_fault_hsa_memory_free(void *) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_memory_register(void *, size_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_memory_register"));
hsa_status_t gemstone_fault_hsa_memory_register(void *, size_t) { gemstone::fault::raise(); }
uint64_t gemstone_fault_hsa_queue_add_write_index_acq_rel(const hsa_queue_t *,
                                                          uint64_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                               "hsa_queue_add_write_index_acq_rel"));
uint64_t gemstone_fault_hsa_queue_add_write_index_acq_rel(const hsa_queue_t *, uint64_t) { gemstone::fault::raise(); }
uint64_t gemstone_fault_hsa_queue_add_write_index_acquire(const hsa_queue_t *,
                                                          uint64_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                               "hsa_queue_add_write_index_acquire"));
uint64_t gemstone_fault_hsa_queue_add_write_index_acquire(const hsa_queue_t *, uint64_t) { gemstone::fault::raise(); }
uint64_t gemstone_fault_hsa_queue_add_write_index_relaxed(const hsa_queue_t *,
                                                          uint64_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                               "hsa_queue_add_write_index_relaxed"));
uint64_t gemstone_fault_hsa_queue_add_write_index_relaxed(const hsa_queue_t *, uint64_t) { gemstone::fault::raise(); }
uint64_t gemstone_fault_hsa_queue_add_write_index_release(const hsa_queue_t *,
                                                          uint64_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                               "hsa_queue_add_write_index_release"));
uint64_t gemstone_fault_hsa_queue_add_write_index_release(const hsa_queue_t *, uint64_t) { gemstone::fault::raise(); }
uint64_t gemstone_fault_hsa_queue_add_write_index_scacq_screl(const hsa_queue_t *, uint64_t) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_queue_add_write_index_scacq_screl"));
uint64_t gemstone_fault_hsa_queue_add_write_index_scacq_screl(const hsa_queue_t *, uint64_t) { gemstone::fault::raise(); }
uint64_t gemstone_fault_hsa_queue_add_write_index_scacquire(const hsa_queue_t *,
                                                            uint64_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                 "hsa_queue_add_write_index_scacquire"));
uint64_t gemstone_fault_hsa_queue_add_write_index_scacquire(const hsa_queue_t *, uint64_t) { gemstone::fault::raise(); }
uint64_t gemstone_fault_hsa_queue_add_write_index_screlease(const hsa_queue_t *,
                                                            uint64_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                 "hsa_queue_add_write_index_screlease"));
uint64_t gemstone_fault_hsa_queue_add_write_index_screlease(const hsa_queue_t *, uint64_t) { gemstone::fault::raise(); }
uint64_t gemstone_fault_hsa_queue_cas_write_index_acq_rel(const hsa_queue_t *, uint64_t,
                                                          uint64_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                               "hsa_queue_cas_write_index_acq_rel"));
uint64_t gemstone_fault_hsa_queue_cas_write_index_acq_rel(const hsa_queue_t *, uint64_t, uint64_t) { gemstone::fault::raise(); }
uint64_t gemstone_fault_hsa_queue_cas_write_index_acquire(const hsa_queue_t *, uint64_t,
                                                          uint64_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                               "hsa_queue_cas_write_index_acquire"));
uint64_t gemstone_fault_hsa_queue_cas_write_index_acquire(const hsa_queue_t *, uint64_t, uint64_t) { gemstone::fault::raise(); }
uint64_t gemstone_fault_hsa_queue_cas_write_index_relaxed(const hsa_queue_t *, uint64_t,
                                                          uint64_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                               "hsa_queue_cas_write_index_relaxed"));
uint64_t gemstone_fault_hsa_queue_cas_write_index_relaxed(const hsa_queue_t *, uint64_t, uint64_t) { gemstone::fault::raise(); }
uint64_t gemstone_fault_hsa_queue_cas_write_index_release(const hsa_queue_t *, uint64_t,
                                                          uint64_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                               "hsa_queue_cas_write_index_release"));
uint64_t gemstone_fault_hsa_queue_cas_write_index_release(const hsa_queue_t *, uint64_t, uint64_t) { gemstone::fault::raise(); }
uint64_t gemstone_fault_hsa_queue_cas_write_index_scacq_screl(const hsa_queue_t *, uint64_t, uint64_t) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_queue_cas_write_index_scacq_screl"));
uint64_t gemstone_fault_hsa_queue_cas_write_index_scacq_screl(const hsa_queue_t *, uint64_t, uint64_t) { gemstone::fault::raise(); }
uint64_t gemstone_fault_hsa_queue_cas_write_index_scacquire(const hsa_queue_t *, uint64_t,
                                                            uint64_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                 "hsa_queue_cas_write_index_scacquire"));
uint64_t gemstone_fault_hsa_queue_cas_write_index_scacquire(const hsa_queue_t *, uint64_t, uint64_t) { gemstone::fault::raise(); }
uint64_t gemstone_fault_hsa_queue_cas_write_index_screlease(const hsa_queue_t *, uint64_t,
                                                            uint64_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                 "hsa_queue_cas_write_index_screlease"));
uint64_t gemstone_fault_hsa_queue_cas_write_index_screlease(const hsa_queue_t *, uint64_t, uint64_t) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_queue_create(hsa_agent_t, uint32_t, hsa_queue_type32_t, void (*)(hsa_status_t, hsa_queue_t *, void *),
                                             void *, uint32_t, uint32_t,
                                             hsa_queue_t **) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_queue_create"));
hsa_status_t gemstone_fault_hsa_queue_create(hsa_agent_t, uint32_t, hsa_queue_type32_t, void (*)(hsa_status_t, hsa_queue_t *, void *),
                                             void *, uint32_t, uint32_t, hsa_queue_t **) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_queue_destroy(hsa_queue_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_queue_destroy"));
hsa_status_t gemstone_fault_hsa_queue_destroy(hsa_queue_t *) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_queue_inactivate(hsa_queue_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_queue_inactivate"));
hsa_status_t gemstone_fault_hsa_queue_inactivate(hsa_queue_t *) { gemstone::fault::raise(); }
uint64_t gemstone_fault_hsa_queue_load_read_index_acquire(const hsa_queue_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_queue_load_read_index_acquire"));
uint64_t gemstone_fault_hsa_queue_load_read_index_acquire(const hsa_queue_t *) { gemstone::fault::raise(); }
uint64_t gemstone_fault_hsa_queue_load_read_index_relaxed(const hsa_queue_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_queue_load_read_index_relaxed"));
uint64_t gemstone_fault_hsa_queue_load_read_index_relaxed(const hsa_queue_t *) { gemstone::fault::raise(); }
uint64_t gemstone_fault_hsa_queue_load_read_index_scacquire(const hsa_queue_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_queue_load_read_index_scacquire"));
uint64_t gemstone_fault_hsa_queue_load_read_index_scacquire(const hsa_queue_t *) { gemstone::fault::raise(); }
uint64_t gemstone_fault_hsa_queue_load_write_index_acquire(const hsa_queue_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_queue_load_write_index_acquire"));
uint64_t gemstone_fault_hsa_queue_load_write_index_acquire(const hsa_queue_t *) { gemstone::fault::raise(); }
uint64_t gemstone_fault_hsa_queue_load_write_index_relaxed(const hsa_queue_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_queue_load_write_index_relaxed"));
uint64_t gemstone_fault_hsa_queue_load_write_index_relaxed(const hsa_queue_t *) { gemstone::fault::raise(); }
uint64_t gemstone_fault_hsa_queue_load_write_index_scacquire(const hsa_queue_t *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_queue_load_write_index_scacquire"));
uint64_t gemstone_fault_hsa_queue_load_write_index_scacquire(const hsa_queue_t *) { gemstone::fault::raise(); }
void gemstone_fault_hsa_queue_store_read_index_relaxed(const hsa_queue_t *,
                                                       uint64_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                            "hsa_queue_store_read_index_relaxed"));
void gemstone_fault_hsa_queue_store_read_index_relaxed(const hsa_queue_t *, uint64_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_queue_store_read_index_release(const hsa_queue_t *,
                                                       uint64_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                            "hsa_queue_store_read_index_release"));
void gemstone_fault_hsa_queue_store_read_index_release(const hsa_queue_t *, uint64_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_queue_store_read_index_screlease(const hsa_queue_t *,
                                                         uint64_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                              "hsa_queue_store_read_index_screlease"));
void gemstone_fault_hsa_queue_store_read_index_screlease(const hsa_queue_t *, uint64_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_queue_store_write_index_relaxed(const hsa_queue_t *,
                                                        uint64_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                             "hsa_queue_store_write_index_relaxed"));
void gemstone_fault_hsa_queue_store_write_index_relaxed(const hsa_queue_t *, uint64_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_queue_store_write_index_release(const hsa_queue_t *,
                                                        uint64_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                             "hsa_queue_store_write_index_release"));
void gemstone_fault_hsa_queue_store_write_index_release(const hsa_queue_t *, uint64_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_queue_store_write_index_screlease(const hsa_queue_t *,
                                                          uint64_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                               "hsa_queue_store_write_index_screlease"));
void gemstone_fault_hsa_queue_store_write_index_screlease(const hsa_queue_t *, uint64_t) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_region_get_info(hsa_region_t, hsa_region_info_t,
                                                void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_region_get_info"));
hsa_status_t gemstone_fault_hsa_region_get_info(hsa_region_t, hsa_region_info_t, void *) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_shut_down() __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_shut_down"));
hsa_status_t gemstone_fault_hsa_shut_down() { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_add_acq_rel(hsa_signal_t,
                                           hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_signal_add_acq_rel"));
void gemstone_fault_hsa_signal_add_acq_rel(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_add_acquire(hsa_signal_t,
                                           hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_signal_add_acquire"));
void gemstone_fault_hsa_signal_add_acquire(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_add_relaxed(hsa_signal_t,
                                           hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_signal_add_relaxed"));
void gemstone_fault_hsa_signal_add_relaxed(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_add_release(hsa_signal_t,
                                           hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_signal_add_release"));
void gemstone_fault_hsa_signal_add_release(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_add_scacq_screl(hsa_signal_t, hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                            "hsa_signal_add_scacq_screl"));
void gemstone_fault_hsa_signal_add_scacq_screl(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_add_scacquire(hsa_signal_t, hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                          "hsa_signal_add_scacquire"));
void gemstone_fault_hsa_signal_add_scacquire(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_add_screlease(hsa_signal_t, hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                          "hsa_signal_add_screlease"));
void gemstone_fault_hsa_signal_add_screlease(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_and_acq_rel(hsa_signal_t,
                                           hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_signal_and_acq_rel"));
void gemstone_fault_hsa_signal_and_acq_rel(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_and_acquire(hsa_signal_t,
                                           hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_signal_and_acquire"));
void gemstone_fault_hsa_signal_and_acquire(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_and_relaxed(hsa_signal_t,
                                           hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_signal_and_relaxed"));
void gemstone_fault_hsa_signal_and_relaxed(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_and_release(hsa_signal_t,
                                           hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_signal_and_release"));
void gemstone_fault_hsa_signal_and_release(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_and_scacq_screl(hsa_signal_t, hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                            "hsa_signal_and_scacq_screl"));
void gemstone_fault_hsa_signal_and_scacq_screl(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_and_scacquire(hsa_signal_t, hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                          "hsa_signal_and_scacquire"));
void gemstone_fault_hsa_signal_and_scacquire(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_and_screlease(hsa_signal_t, hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                          "hsa_signal_and_screlease"));
void gemstone_fault_hsa_signal_and_screlease(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
hsa_signal_value_t gemstone_fault_hsa_signal_cas_acq_rel(hsa_signal_t, hsa_signal_value_t,
                                                         hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                        "hsa_signal_cas_acq_rel"));
hsa_signal_value_t gemstone_fault_hsa_signal_cas_acq_rel(hsa_signal_t, hsa_signal_value_t, hsa_signal_value_t) { gemstone::fault::raise(); }
hsa_signal_value_t gemstone_fault_hsa_signal_cas_acquire(hsa_signal_t, hsa_signal_value_t,
                                                         hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                        "hsa_signal_cas_acquire"));
hsa_signal_value_t gemstone_fault_hsa_signal_cas_acquire(hsa_signal_t, hsa_signal_value_t, hsa_signal_value_t) { gemstone::fault::raise(); }
hsa_signal_value_t gemstone_fault_hsa_signal_cas_relaxed(hsa_signal_t, hsa_signal_value_t,
                                                         hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                        "hsa_signal_cas_relaxed"));
hsa_signal_value_t gemstone_fault_hsa_signal_cas_relaxed(hsa_signal_t, hsa_signal_value_t, hsa_signal_value_t) { gemstone::fault::raise(); }
hsa_signal_value_t gemstone_fault_hsa_signal_cas_release(hsa_signal_t, hsa_signal_value_t,
                                                         hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                        "hsa_signal_cas_release"));
hsa_signal_value_t gemstone_fault_hsa_signal_cas_release(hsa_signal_t, hsa_signal_value_t, hsa_signal_value_t) { gemstone::fault::raise(); }
hsa_signal_value_t gemstone_fault_hsa_signal_cas_scacq_screl(hsa_signal_t, hsa_signal_value_t,
                                                             hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                            "hsa_signal_cas_scacq_screl"));
hsa_signal_value_t gemstone_fault_hsa_signal_cas_scacq_screl(hsa_signal_t, hsa_signal_value_t, hsa_signal_value_t) {
  gemstone::fault::raise();
}
hsa_signal_value_t gemstone_fault_hsa_signal_cas_scacquire(hsa_signal_t, hsa_signal_value_t,
                                                           hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                          "hsa_signal_cas_scacquire"));
hsa_signal_value_t gemstone_fault_hsa_signal_cas_scacquire(hsa_signal_t, hsa_signal_value_t, hsa_signal_value_t) {
  gemstone::fault::raise();
}
hsa_signal_value_t gemstone_fault_hsa_signal_cas_screlease(hsa_signal_t, hsa_signal_value_t,
                                                           hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                          "hsa_signal_cas_screlease"));
hsa_signal_value_t gemstone_fault_hsa_signal_cas_screlease(hsa_signal_t, hsa_signal_value_t, hsa_signal_value_t) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_signal_create(hsa_signal_value_t, uint32_t, const hsa_agent_t *,
                                              hsa_signal_t *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_signal_create"));
hsa_status_t gemstone_fault_hsa_signal_create(hsa_signal_value_t, uint32_t, const hsa_agent_t *, hsa_signal_t *) {
  gemstone::fault::raise();
}
hsa_status_t gemstone_fault_hsa_signal_destroy(hsa_signal_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_signal_destroy"));
hsa_status_t gemstone_fault_hsa_signal_destroy(hsa_signal_t) { gemstone::fault::raise(); }
hsa_signal_value_t gemstone_fault_hsa_signal_exchange_acq_rel(hsa_signal_t, hsa_signal_value_t) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_signal_exchange_acq_rel"));
hsa_signal_value_t gemstone_fault_hsa_signal_exchange_acq_rel(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
hsa_signal_value_t gemstone_fault_hsa_signal_exchange_acquire(hsa_signal_t, hsa_signal_value_t) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_signal_exchange_acquire"));
hsa_signal_value_t gemstone_fault_hsa_signal_exchange_acquire(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
hsa_signal_value_t gemstone_fault_hsa_signal_exchange_relaxed(hsa_signal_t, hsa_signal_value_t) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_signal_exchange_relaxed"));
hsa_signal_value_t gemstone_fault_hsa_signal_exchange_relaxed(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
hsa_signal_value_t gemstone_fault_hsa_signal_exchange_release(hsa_signal_t, hsa_signal_value_t) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_signal_exchange_release"));
hsa_signal_value_t gemstone_fault_hsa_signal_exchange_release(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
hsa_signal_value_t gemstone_fault_hsa_signal_exchange_scacq_screl(hsa_signal_t, hsa_signal_value_t) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_signal_exchange_scacq_screl"));
hsa_signal_value_t gemstone_fault_hsa_signal_exchange_scacq_screl(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
hsa_signal_value_t gemstone_fault_hsa_signal_exchange_scacquire(hsa_signal_t, hsa_signal_value_t) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_signal_exchange_scacquire"));
hsa_signal_value_t gemstone_fault_hsa_signal_exchange_scacquire(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
hsa_signal_value_t gemstone_fault_hsa_signal_exchange_screlease(hsa_signal_t, hsa_signal_value_t) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_signal_exchange_screlease"));
hsa_signal_value_t gemstone_fault_hsa_signal_exchange_screlease(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
hsa_signal_value_t gemstone_fault_hsa_signal_load_acquire(hsa_signal_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                   "hsa_signal_load_acquire"));
hsa_signal_value_t gemstone_fault_hsa_signal_load_acquire(hsa_signal_t) { gemstone::fault::raise(); }
hsa_signal_value_t gemstone_fault_hsa_signal_load_relaxed(hsa_signal_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                   "hsa_signal_load_relaxed"));
hsa_signal_value_t gemstone_fault_hsa_signal_load_relaxed(hsa_signal_t) { gemstone::fault::raise(); }
hsa_signal_value_t gemstone_fault_hsa_signal_load_scacquire(hsa_signal_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                     "hsa_signal_load_scacquire"));
hsa_signal_value_t gemstone_fault_hsa_signal_load_scacquire(hsa_signal_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_or_acq_rel(hsa_signal_t,
                                          hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_signal_or_acq_rel"));
void gemstone_fault_hsa_signal_or_acq_rel(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_or_acquire(hsa_signal_t,
                                          hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_signal_or_acquire"));
void gemstone_fault_hsa_signal_or_acquire(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_or_relaxed(hsa_signal_t,
                                          hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_signal_or_relaxed"));
void gemstone_fault_hsa_signal_or_relaxed(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_or_release(hsa_signal_t,
                                          hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_signal_or_release"));
void gemstone_fault_hsa_signal_or_release(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_or_scacq_screl(hsa_signal_t, hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                           "hsa_signal_or_scacq_screl"));
void gemstone_fault_hsa_signal_or_scacq_screl(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_or_scacquire(hsa_signal_t,
                                            hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_signal_or_scacquire"));
void gemstone_fault_hsa_signal_or_scacquire(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_or_screlease(hsa_signal_t,
                                            hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_signal_or_screlease"));
void gemstone_fault_hsa_signal_or_screlease(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_silent_store_relaxed(hsa_signal_t,
                                                    hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                   "hsa_signal_silent_store_relaxed"));
void gemstone_fault_hsa_signal_silent_store_relaxed(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_silent_store_screlease(hsa_signal_t,
                                                      hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                     "hsa_signal_silent_store_screlease"));
void gemstone_fault_hsa_signal_silent_store_screlease(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_store_relaxed(hsa_signal_t, hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                          "hsa_signal_store_relaxed"));
void gemstone_fault_hsa_signal_store_relaxed(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_store_release(hsa_signal_t, hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                          "hsa_signal_store_release"));
void gemstone_fault_hsa_signal_store_release(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_store_screlease(hsa_signal_t, hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                            "hsa_signal_store_screlease"));
void gemstone_fault_hsa_signal_store_screlease(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_subtract_acq_rel(hsa_signal_t,
                                                hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                               "hsa_signal_subtract_acq_rel"));
void gemstone_fault_hsa_signal_subtract_acq_rel(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_subtract_acquire(hsa_signal_t,
                                                hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                               "hsa_signal_subtract_acquire"));
void gemstone_fault_hsa_signal_subtract_acquire(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_subtract_relaxed(hsa_signal_t,
                                                hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                               "hsa_signal_subtract_relaxed"));
void gemstone_fault_hsa_signal_subtract_relaxed(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_subtract_release(hsa_signal_t,
                                                hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                               "hsa_signal_subtract_release"));
void gemstone_fault_hsa_signal_subtract_release(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_subtract_scacq_screl(hsa_signal_t,
                                                    hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                   "hsa_signal_subtract_scacq_screl"));
void gemstone_fault_hsa_signal_subtract_scacq_screl(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_subtract_scacquire(hsa_signal_t,
                                                  hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                 "hsa_signal_subtract_scacquire"));
void gemstone_fault_hsa_signal_subtract_scacquire(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_subtract_screlease(hsa_signal_t,
                                                  hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                 "hsa_signal_subtract_screlease"));
void gemstone_fault_hsa_signal_subtract_screlease(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
hsa_signal_value_t gemstone_fault_hsa_signal_wait_acquire(hsa_signal_t, hsa_signal_condition_t, hsa_signal_value_t, uint64_t,
                                                          hsa_wait_state_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                       "hsa_signal_wait_acquire"));
hsa_signal_value_t gemstone_fault_hsa_signal_wait_acquire(hsa_signal_t, hsa_signal_condition_t, hsa_signal_value_t, uint64_t,
                                                          hsa_wait_state_t) {
  gemstone::fault::raise();
}
hsa_signal_value_t gemstone_fault_hsa_signal_wait_relaxed(hsa_signal_t, hsa_signal_condition_t, hsa_signal_value_t, uint64_t,
                                                          hsa_wait_state_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                       "hsa_signal_wait_relaxed"));
hsa_signal_value_t gemstone_fault_hsa_signal_wait_relaxed(hsa_signal_t, hsa_signal_condition_t, hsa_signal_value_t, uint64_t,
                                                          hsa_wait_state_t) {
  gemstone::fault::raise();
}
hsa_signal_value_t gemstone_fault_hsa_signal_wait_scacquire(hsa_signal_t, hsa_signal_condition_t, hsa_signal_value_t, uint64_t,
                                                            hsa_wait_state_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                         "hsa_signal_wait_scacquire"));
hsa_signal_value_t gemstone_fault_hsa_signal_wait_scacquire(hsa_signal_t, hsa_signal_condition_t, hsa_signal_value_t, uint64_t,
                                                            hsa_wait_state_t) {
  gemstone::fault::raise();
}
void gemstone_fault_hsa_signal_xor_acq_rel(hsa_signal_t,
                                           hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_signal_xor_acq_rel"));
void gemstone_fault_hsa_signal_xor_acq_rel(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_xor_acquire(hsa_signal_t,
                                           hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_signal_xor_acquire"));
void gemstone_fault_hsa_signal_xor_acquire(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_xor_relaxed(hsa_signal_t,
                                           hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_signal_xor_relaxed"));
void gemstone_fault_hsa_signal_xor_relaxed(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_xor_release(hsa_signal_t,
                                           hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_signal_xor_release"));
void gemstone_fault_hsa_signal_xor_release(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_xor_scacq_screl(hsa_signal_t, hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                            "hsa_signal_xor_scacq_screl"));
void gemstone_fault_hsa_signal_xor_scacq_screl(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_xor_scacquire(hsa_signal_t, hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                          "hsa_signal_xor_scacquire"));
void gemstone_fault_hsa_signal_xor_scacquire(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
void gemstone_fault_hsa_signal_xor_screlease(hsa_signal_t, hsa_signal_value_t) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                                          "hsa_signal_xor_screlease"));
void gemstone_fault_hsa_signal_xor_screlease(hsa_signal_t, hsa_signal_value_t) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_status_string(hsa_status_t,
                                              const char **) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_status_string"));
hsa_status_t gemstone_fault_hsa_status_string(hsa_status_t, const char **) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_system_extension_supported(uint16_t, uint16_t, uint16_t,
                                                           bool *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL
                                                                                              "hsa_system_extension_supported"));
hsa_status_t gemstone_fault_hsa_system_extension_supported(uint16_t, uint16_t, uint16_t, bool *) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_system_get_info(hsa_system_info_t,
                                                void *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_system_get_info"));
hsa_status_t gemstone_fault_hsa_system_get_info(hsa_system_info_t, void *) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_system_get_major_extension_table(uint16_t, uint16_t, size_t, void *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_system_get_major_extension_table"));
hsa_status_t gemstone_fault_hsa_system_get_major_extension_table(uint16_t, uint16_t, size_t, void *) { gemstone::fault::raise(); }
hsa_status_t gemstone_fault_hsa_system_major_extension_supported(uint16_t, uint16_t, uint16_t *, bool *) __asm__(
    GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LABEL "hsa_system_major_extension_supported"));
hsa_status_t gemstone_fault_hsa_system_major_extension_supported(uint16_t, uint16_t, uint16_t *, bool *) { gemstone::fault::raise(); }
int gemstone_fault_lstat(const char *, struct stat *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LIBC_LABEL "lstat"));
int gemstone_fault_lstat(const char *, struct stat *) { gemstone::fault::raise(); }
int gemstone_fault_lstat64(const char *, struct stat64 *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LIBC_LABEL "lstat64"));
int gemstone_fault_lstat64(const char *, struct stat64 *) { gemstone::fault::raise(); }
int gemstone_fault_open(const char *, int, ...) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LIBC_LABEL "open"));
int gemstone_fault_open(const char *, int, ...) { gemstone::fault::raise(); }
int gemstone_fault_open64(const char *, int, ...) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LIBC_LABEL "open64"));
int gemstone_fault_open64(const char *, int, ...) { gemstone::fault::raise(); }
int gemstone_fault_openat(int, const char *, int, ...) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LIBC_LABEL "openat"));
int gemstone_fault_openat(int, const char *, int, ...) { gemstone::fault::raise(); }
int gemstone_fault_openat64(int, const char *, int, ...) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LIBC_LABEL "openat64"));
int gemstone_fault_openat64(int, const char *, int, ...) { gemstone::fault::raise(); }
int gemstone_fault_stat(const char *, struct stat *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LIBC_LABEL "stat"));
int gemstone_fault_stat(const char *, struct stat *) { gemstone::fault::raise(); }
int gemstone_fault_stat64(const char *, struct stat64 *) __asm__(GEMSTONE_ASM_LABEL(GEMSTONE_FAULT_LIBC_LABEL "stat64"));
int gemstone_fault_stat64(const char *, struct stat64 *) { gemstone::fault::raise(); }
}
