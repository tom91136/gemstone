if(NOT ROCM_SMI_INCLUDE_DIR OR NOT EXISTS "${ROCM_SMI_INCLUDE_DIR}/rocm_smi/rocm_smi.h")
  message(FATAL_ERROR "ROCM_SMI_INCLUDE_DIR must point at the pinned ROCm SMI headers containing rocm_smi/rocm_smi.h")
endif()

add_library(gemstone_rocm_smi SHARED
  src/runtime.cpp
  ../generated/rocm_smi/gemstone_rocm_smi_unsupported.cpp)
set_target_properties(gemstone_rocm_smi PROPERTIES
  OUTPUT_NAME rocm_smi64
  SOVERSION 1
  C_VISIBILITY_PRESET default
  CXX_VISIBILITY_PRESET default)
gemstone_shim_output_name(gemstone_rocm_smi rocm_smi)
set(gemstone_rocm_smi_include_directories)
if(NOT CMAKE_SYSTEM_NAME STREQUAL "Linux")
  list(APPEND gemstone_rocm_smi_include_directories "${CMAKE_CURRENT_SOURCE_DIR}/compat")
endif()
list(APPEND gemstone_rocm_smi_include_directories "${ROCM_SMI_INCLUDE_DIR}")
target_include_directories(gemstone_rocm_smi SYSTEM PRIVATE ${gemstone_rocm_smi_include_directories})
target_include_directories(gemstone_rocm_smi PRIVATE ../generated/amdgpu)
gemstone_project_target(gemstone_rocm_smi)
gemstone_require_abi_implementations(
  TARGET gemstone_rocm_smi
  PLATFORM rocm_smi
  EXPORT "rsmi_*")

if(BUILD_TESTING)
  gemstone_boundary_test(PLATFORM rocm_smi CASES rocm_smiCases INCLUDE_DIRECTORIES ${gemstone_rocm_smi_include_directories})
endif()
