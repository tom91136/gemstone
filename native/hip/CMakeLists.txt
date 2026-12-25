if(NOT HIP_INCLUDE_DIR OR NOT EXISTS "${HIP_INCLUDE_DIR}/hip/hip_runtime_api.h")
  message(FATAL_ERROR "HIP_INCLUDE_DIR must point at the pinned HIP headers containing hip/hip_runtime_api.h")
endif()
add_library(gemstone_hip_runtime SHARED
  src/runtime.cpp
  ../generated/hip/gemstone_hip_unsupported.cpp
)
set_target_properties(gemstone_hip_runtime PROPERTIES
  OUTPUT_NAME "amdhip64"
  SOVERSION 7
  BUILD_WITH_INSTALL_RPATH ON
  INSTALL_RPATH "$ORIGIN")
gemstone_shim_output_name(gemstone_hip_runtime hip)
target_include_directories(gemstone_hip_runtime SYSTEM PRIVATE ${HIP_INCLUDE_DIR} ${HSA_INCLUDE_DIR})
target_include_directories(gemstone_hip_runtime PRIVATE ../hsa/include ../generated/hip "${CMAKE_CURRENT_BINARY_DIR}/generated")
if(APPLE OR WIN32)
  target_include_directories(gemstone_hip_runtime PRIVATE ../hsa/include/host)
endif()
target_compile_definitions(gemstone_hip_runtime PRIVATE __HIP_PLATFORM_AMD__=1)

include("${CMAKE_CURRENT_LIST_DIR}/../cmake/HipBundleFamilies.cmake")
set(GEMSTONE_HIP_BUNDLE_FAMILY_ENTRIES "")
foreach(canonical IN LISTS gemstone_hip_bundle_families)
  string(SUBSTRING "${canonical}" 0 6 prefix)
  string(APPEND GEMSTONE_HIP_BUNDLE_FAMILY_ENTRIES "    {\"${prefix}\", \"${canonical}\"},\n")
endforeach()
list(LENGTH gemstone_hip_bundle_families GEMSTONE_HIP_BUNDLE_FAMILY_COUNT)
configure_file("${CMAKE_CURRENT_LIST_DIR}/src/bundle_families.hpp.in"
  "${CMAKE_CURRENT_BINARY_DIR}/generated/bundle_families.hpp" @ONLY)
gemstone_project_target(gemstone_hip_runtime)
target_link_libraries(gemstone_hip_runtime PRIVATE
  gemstone_zstd
  gemstone_hsa_runtime_embedded
  gemstone_hsa_core)
if(NOT APPLE AND NOT WIN32)
  target_link_options(gemstone_hip_runtime PRIVATE "-Wl,-Bsymbolic")
endif()
gemstone_require_abi_implementations(
  TARGET gemstone_hip_runtime
  PLATFORM hip
  EXPORT "hip*" "__hip*"
  COMPAT_EXPORT __hipRegisterManagedVar)
set(hip_exports "${CMAKE_CURRENT_LIST_DIR}/../generated/hip/gemstone_hip_exports.txt")
set_property(DIRECTORY APPEND PROPERTY CMAKE_CONFIGURE_DEPENDS "${hip_exports}")
file(STRINGS "${hip_exports}" hip_stubs REGEX "\tstub$")
list(TRANSFORM hip_stubs REPLACE "\t.*$" "")
list(JOIN hip_stubs "\n" hip_stubs)
file(GENERATE OUTPUT "$<TARGET_FILE:gemstone_hip_runtime>.stubs" CONTENT "${hip_stubs}\n")

if(BUILD_TESTING)
  gemstone_boundary_test(PLATFORM hip CASES hipCases INCLUDE_DIRECTORIES "${HIP_INCLUDE_DIR}" "${HSA_INCLUDE_DIR}")
  gemstone_memory_client(hip gemstone_hip_runtime)
  add_executable(gemstone_hip_fatbinary_exit_test test/fatbinary_exit.cpp)
  gemstone_project_target(gemstone_hip_fatbinary_exit_test)
  target_include_directories(gemstone_hip_fatbinary_exit_test SYSTEM PRIVATE ${HIP_INCLUDE_DIR})
  target_compile_definitions(gemstone_hip_fatbinary_exit_test PRIVATE __HIP_PLATFORM_AMD__=1)
  target_link_libraries(gemstone_hip_fatbinary_exit_test PRIVATE gemstone_hip_runtime)
  add_test(NAME hip/fatbinary-exit-lifetime COMMAND gemstone_hip_fatbinary_exit_test)
  gemstone_set_tests_properties(hip/fatbinary-exit-lifetime PROPERTIES TIMEOUT 10)
  add_executable(gemstone_hip_runtime_test test/hip_runtime_test.cpp)
  target_include_directories(gemstone_hip_runtime_test SYSTEM PRIVATE ${HIP_INCLUDE_DIR})
  target_include_directories(gemstone_hip_runtime_test PRIVATE ../hsa/include ../generated ../generated/amdgpu)
  target_compile_definitions(gemstone_hip_runtime_test PRIVATE __HIP_PLATFORM_AMD__=1)
  target_link_libraries(gemstone_hip_runtime_test PRIVATE gemstone_hip_runtime)
  gemstone_test_target(gemstone_hip_runtime_test)
  target_compile_options(gemstone_hip_runtime_test PRIVATE -Wno-deprecated-declarations)
  gemstone_discover_tests(gemstone_hip_runtime_test
    TEST_PREFIX "hip/"
    PROPERTIES TIMEOUT 60)
  add_executable(gemstone_hip_device_limits_test test/device-limits.cpp)
  target_include_directories(gemstone_hip_device_limits_test SYSTEM PRIVATE ${HIP_INCLUDE_DIR})
  target_compile_definitions(gemstone_hip_device_limits_test PRIVATE __HIP_PLATFORM_AMD__=1)
  target_link_libraries(gemstone_hip_device_limits_test PRIVATE gemstone_hip_runtime)
  gemstone_test_target(gemstone_hip_device_limits_test)
  gemstone_discover_tests(gemstone_hip_device_limits_test
    TEST_PREFIX "hip/"
    PROPERTIES TIMEOUT 60)
  add_executable(gemstone_hip_multi_device_test test/multi-device.cpp)
  target_include_directories(gemstone_hip_multi_device_test SYSTEM PRIVATE ${HIP_INCLUDE_DIR})
  target_include_directories(gemstone_hip_multi_device_test PRIVATE ../hsa/include ../generated ../generated/amdgpu)
  target_compile_definitions(gemstone_hip_multi_device_test PRIVATE __HIP_PLATFORM_AMD__=1)
  target_link_libraries(gemstone_hip_multi_device_test PRIVATE gemstone_hip_runtime)
  gemstone_test_target(gemstone_hip_multi_device_test)
  gemstone_discover_tests(gemstone_hip_multi_device_test
    TEST_PREFIX "hip/"
    PROPERTIES TIMEOUT 60)
  add_executable(gemstone_hip_graphs_test test/graphs.cpp)
  target_include_directories(gemstone_hip_graphs_test SYSTEM PRIVATE ${HIP_INCLUDE_DIR})
  target_compile_definitions(gemstone_hip_graphs_test PRIVATE __HIP_PLATFORM_AMD__=1)
  target_link_libraries(gemstone_hip_graphs_test PRIVATE gemstone_hip_runtime)
  gemstone_test_target(gemstone_hip_graphs_test)
  gemstone_discover_tests(gemstone_hip_graphs_test
    TEST_PREFIX "hip/"
    PROPERTIES TIMEOUT 60)
  add_executable(gemstone_hip_sharing_test test/sharing.cpp)
  target_include_directories(gemstone_hip_sharing_test SYSTEM PRIVATE ${HIP_INCLUDE_DIR})
  target_include_directories(gemstone_hip_sharing_test PRIVATE ../hsa/include ../generated ../generated/amdgpu)
  target_compile_definitions(gemstone_hip_sharing_test PRIVATE __HIP_PLATFORM_AMD__=1)
  target_link_libraries(gemstone_hip_sharing_test PRIVATE gemstone_hip_runtime)
  gemstone_test_target(gemstone_hip_sharing_test)
  gemstone_discover_tests(gemstone_hip_sharing_test
    TEST_PREFIX "hip/"
    PROPERTIES TIMEOUT 60)
  add_executable(gemstone_hip_entry_points_test test/entry-points.cpp)
  target_include_directories(gemstone_hip_entry_points_test SYSTEM PRIVATE ${HIP_INCLUDE_DIR})
  target_include_directories(gemstone_hip_entry_points_test PRIVATE ../hsa/include ../generated ../generated/amdgpu)
  target_compile_definitions(gemstone_hip_entry_points_test PRIVATE __HIP_PLATFORM_AMD__=1)
  target_link_libraries(gemstone_hip_entry_points_test PRIVATE gemstone_hip_runtime)
  gemstone_test_target(gemstone_hip_entry_points_test)
  gemstone_discover_tests(gemstone_hip_entry_points_test
    TEST_PREFIX "hip/"
    PROPERTIES TIMEOUT 60)
  if(GEMSTONE_ENABLE_VULKAN)
    add_executable(gemstone_hip_external_test test/external.cpp)
    target_include_directories(gemstone_hip_external_test SYSTEM PRIVATE ${HIP_INCLUDE_DIR} "${VULKAN_INCLUDE_DIR}")
    target_include_directories(gemstone_hip_external_test PRIVATE ../hsa/include ../generated ../generated/amdgpu)
    target_compile_definitions(gemstone_hip_external_test PRIVATE __HIP_PLATFORM_AMD__=1)
    target_link_libraries(gemstone_hip_external_test PRIVATE gemstone_hip_runtime gemstone_vulkan)
    gemstone_test_target(gemstone_hip_external_test)
    gemstone_discover_tests(gemstone_hip_external_test
      TEST_PREFIX "hip/"
      PROPERTIES TIMEOUT 60)
  endif()
endif()
