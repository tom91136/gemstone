if(NOT EXISTS "${OPENCL_INCLUDE_DIR}/CL/cl.h" OR NOT EXISTS "${OPENCL_INCLUDE_DIR}/CL/cl_icd.h")
  message(FATAL_ERROR "OPENCL_INCLUDE_DIR must point at the pinned OpenCL headers")
endif()

add_library(gemstone_opencl SHARED
  src/compiler.cpp
  src/icd.cpp
  ../generated/opencl/gemstone_opencl_unsupported.cpp)
target_include_directories(gemstone_opencl SYSTEM PRIVATE "${OPENCL_INCLUDE_DIR}")
target_include_directories(gemstone_opencl PRIVATE
  "${CMAKE_CURRENT_SOURCE_DIR}/../generated/opencl"
  "${CMAKE_CURRENT_SOURCE_DIR}/../generated/spirv"
)
target_compile_definitions(gemstone_opencl PRIVATE CL_TARGET_OPENCL_VERSION=300)
gemstone_project_target(gemstone_opencl)
target_link_libraries(gemstone_opencl PRIVATE gemstone_execution_client)
if(UNIX AND NOT APPLE)
  target_link_options(gemstone_opencl PRIVATE -Wl,-Bsymbolic)
endif()
gemstone_require_abi_implementations(
  TARGET gemstone_opencl
  PLATFORM opencl
  FORCE_INCLUDE
  EXPORT "cl[A-Z]*")
set_target_properties(gemstone_opencl PROPERTIES
  OUTPUT_NAME OpenCL_gemstone
  VERSION 1
  SOVERSION 1
)
gemstone_shim_output_name(gemstone_opencl opencl)
if(APPLE)
  set(gemstone_opencl_framework "${CMAKE_BINARY_DIR}/OpenCL.framework")
  add_custom_target(gemstone_opencl_framework ALL
    COMMAND "${CMAKE_COMMAND}" -E make_directory "${gemstone_opencl_framework}/Versions/A"
    COMMAND "${CMAKE_COMMAND}" -E rm -f
      "${gemstone_opencl_framework}/Versions/A/OpenCL" "${gemstone_opencl_framework}/Versions/Current" "${gemstone_opencl_framework}/OpenCL"
    COMMAND "${CMAKE_COMMAND}" -E create_symlink "$<TARGET_FILE:gemstone_opencl>" "${gemstone_opencl_framework}/Versions/A/OpenCL"
    COMMAND "${CMAKE_COMMAND}" -E create_symlink "A" "${gemstone_opencl_framework}/Versions/Current"
    COMMAND "${CMAKE_COMMAND}" -E create_symlink "Versions/Current/OpenCL" "${gemstone_opencl_framework}/OpenCL"
    DEPENDS gemstone_opencl VERBATIM)
endif()

set(gemstone_opencl_vendors "${CMAKE_BINARY_DIR}/opencl/vendors")
file(MAKE_DIRECTORY "${gemstone_opencl_vendors}")
if(WIN32)
  file(GENERATE OUTPUT "${gemstone_opencl_vendors}/gemstone.icd" CONTENT "$<TARGET_FILE_NAME:gemstone_opencl>\n")
else()
  file(GENERATE OUTPUT "${gemstone_opencl_vendors}/gemstone.icd" CONTENT "$<TARGET_SONAME_FILE_NAME:gemstone_opencl>\n")
endif()

if(BUILD_TESTING)
  gemstone_boundary_test(PLATFORM opencl CASES openclCases INCLUDE_DIRECTORIES "${OPENCL_INCLUDE_DIR}"
    DEFINITIONS CL_TARGET_OPENCL_VERSION=300)
  set(GEMSTONE_OPENCL_COMPILER_DIRECTORY "" CACHE PATH
    "Directory of the clang, llvm-spirv, and llvm-link the OpenCL tests run, prepended to PATH; the host's when empty")
  set(gemstone_opencl_test_environment)
  if(GEMSTONE_OPENCL_COMPILER_DIRECTORY)
    set(gemstone_opencl_test_environment ENVIRONMENT_MODIFICATION "PATH=path_list_prepend:${GEMSTONE_OPENCL_COMPILER_DIRECTORY}")
  endif()

  gemstone_memory_client(opencl gemstone_opencl)
  function(gemstone_opencl_test target source)
    add_executable("${target}" "${source}")
    target_include_directories("${target}" SYSTEM PRIVATE "${OPENCL_INCLUDE_DIR}")
    target_compile_definitions("${target}" PRIVATE CL_TARGET_OPENCL_VERSION=300)
    gemstone_test_target("${target}")
    target_link_libraries("${target}" PRIVATE gemstone_opencl ${ARGN})
  endfunction()

  gemstone_opencl_test(gemstone_opencl_smoke test/opencl_smoke.cpp)
  target_compile_definitions(gemstone_opencl_smoke PRIVATE GEMSTONE_OPENCL_TEST_SOURCE_DIR="${CMAKE_CURRENT_SOURCE_DIR}/test")
  gemstone_copy_test_data(gemstone_opencl_smoke
    "${CMAKE_CURRENT_SOURCE_DIR}/test/subgroup_bool_compare.cl" "${CMAKE_CURRENT_SOURCE_DIR}/test/control_break_in_cond.cl")
  gemstone_discover_tests(gemstone_opencl_smoke TEST_PREFIX "opencl/" PROPERTIES TIMEOUT 30 LABELS opencl-compiler ${gemstone_opencl_test_environment})

  gemstone_opencl_test(gemstone_opencl_capabilities test/capabilities.cpp)
  gemstone_discover_tests(gemstone_opencl_capabilities TEST_PREFIX "opencl/" PROPERTIES TIMEOUT 60 LABELS opencl-compiler ${gemstone_opencl_test_environment})

  gemstone_opencl_test(gemstone_opencl_build_cache test/build_cache.cpp)
  gemstone_discover_tests(gemstone_opencl_build_cache TEST_PREFIX "opencl/" PROPERTIES TIMEOUT 60 LABELS opencl-compiler ${gemstone_opencl_test_environment})

  gemstone_opencl_test(gemstone_opencl_images test/images.cpp)
  target_include_directories(gemstone_opencl_images PRIVATE "${CMAKE_CURRENT_SOURCE_DIR}/../generated/spirv")
  gemstone_discover_tests(gemstone_opencl_images TEST_PREFIX "opencl/" PROPERTIES TIMEOUT 60 LABELS opencl-compiler ${gemstone_opencl_test_environment})

  gemstone_opencl_test(gemstone_opencl_device_enqueue test/device_enqueue.cpp)
  gemstone_discover_tests(gemstone_opencl_device_enqueue TEST_PREFIX "opencl/" PROPERTIES TIMEOUT 60 LABELS opencl-compiler ${gemstone_opencl_test_environment})
  gemstone_opencl_test(gemstone_opencl_immutable test/immutable.cpp)
  gemstone_discover_tests(gemstone_opencl_immutable TEST_PREFIX "opencl/" PROPERTIES TIMEOUT 60 LABELS opencl-compiler ${gemstone_opencl_test_environment})
  gemstone_opencl_test(gemstone_opencl_system_svm test/system_svm.cpp)
  gemstone_discover_tests(gemstone_opencl_system_svm TEST_PREFIX "opencl/" PROPERTIES TIMEOUT 60 LABELS opencl-compiler ${gemstone_opencl_test_environment})
  gemstone_opencl_test(gemstone_opencl_pipes test/pipes.cpp)
  target_include_directories(gemstone_opencl_pipes PRIVATE "${CMAKE_CURRENT_SOURCE_DIR}/../generated/spirv")
  gemstone_discover_tests(gemstone_opencl_pipes TEST_PREFIX "opencl/" PROPERTIES TIMEOUT 60 LABELS opencl-compiler ${gemstone_opencl_test_environment})

  gemstone_opencl_test(gemstone_opencl_bounded_scheduler test/bounded_scheduler.cpp)
  gemstone_discover_tests(gemstone_opencl_bounded_scheduler TEST_PREFIX "opencl/" PROPERTIES TIMEOUT 10 ${gemstone_opencl_test_environment})

  gemstone_opencl_test(gemstone_opencl_deferred test/deferred.cpp)
  gemstone_discover_tests(gemstone_opencl_deferred TEST_PREFIX "opencl/" PROPERTIES TIMEOUT 8 LABELS opencl-compiler ${gemstone_opencl_test_environment})

  gemstone_opencl_test(gemstone_opencl_multi_device test/multi_device.cpp)
  gemstone_discover_tests(gemstone_opencl_multi_device TEST_PREFIX "opencl/" PROPERTIES TIMEOUT 60 LABELS opencl-compiler ${gemstone_opencl_test_environment})

  gemstone_opencl_test(gemstone_opencl_partition test/partition.cpp)
  gemstone_discover_tests(gemstone_opencl_partition TEST_PREFIX "opencl/" PROPERTIES TIMEOUT 60 ${gemstone_opencl_test_environment})

  gemstone_opencl_test(gemstone_opencl_icd_vendors test/icd_vendors.cpp ${CMAKE_DL_LIBS})
  target_compile_definitions(gemstone_opencl_icd_vendors PRIVATE GEMSTONE_OPENCL_VENDORS_DIRECTORY="${gemstone_opencl_vendors}")
  gemstone_copy_test_data(gemstone_opencl_icd_vendors "${gemstone_opencl_vendors}/gemstone.icd")
  gemstone_discover_tests(gemstone_opencl_icd_vendors TEST_PREFIX "opencl/" PROPERTIES TIMEOUT 30)

  add_executable(gemstone_opencl_concurrent_atomics test/concurrent_atomics.cpp)
  target_include_directories(gemstone_opencl_concurrent_atomics SYSTEM PRIVATE "${OPENCL_INCLUDE_DIR}")
  target_compile_definitions(gemstone_opencl_concurrent_atomics PRIVATE CL_TARGET_OPENCL_VERSION=300)
  gemstone_test_target(gemstone_opencl_concurrent_atomics)
  target_link_libraries(gemstone_opencl_concurrent_atomics PRIVATE gemstone_opencl)

  add_executable(gemstone_opencl_process_exit test/process_exit.cpp)
  gemstone_project_target(gemstone_opencl_process_exit)
  gemstone_prefer_adjacent_libraries(gemstone_opencl_process_exit)
  target_include_directories(gemstone_opencl_process_exit SYSTEM PRIVATE "${OPENCL_INCLUDE_DIR}")
  target_include_directories(gemstone_opencl_process_exit PRIVATE "${GEMSTONE_NATIVE_INCLUDE_DIRECTORY}")
  target_compile_definitions(gemstone_opencl_process_exit PRIVATE CL_TARGET_OPENCL_VERSION=300)
  target_link_libraries(gemstone_opencl_process_exit PRIVATE gemstone_opencl gemstone_execution_client)
  add_test(NAME opencl/process-exit COMMAND gemstone_opencl_process_exit)
  gemstone_set_tests_properties(opencl/process-exit PROPERTIES TIMEOUT 10)
endif()
