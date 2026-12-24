if(NOT EXISTS "${HSAKMT_INCLUDE_DIR}/hsakmt/hsakmt.h" OR NOT EXISTS "${HSA_INCLUDE_DIR}/hsa.h")
  message(FATAL_ERROR "HSAKMT_INCLUDE_DIR and HSA_INCLUDE_DIR must point at the pinned ROCR headers")
endif()

add_library(gemstone_hsa_core STATIC
  src/aql.cpp
  src/aql_execution.cpp
  src/doorbell_monitor.cpp
  src/hostcall.cpp
  src/images.cpp
)
set_target_properties(gemstone_hsa_core PROPERTIES
  POSITION_INDEPENDENT_CODE ON
  CXX_VISIBILITY_PRESET hidden
  VISIBILITY_INLINES_HIDDEN YES)
target_include_directories(gemstone_hsa_core PUBLIC include ../generated/amdgpu PRIVATE ${GEMSTONE_NATIVE_INCLUDE_DIRECTORY})
gemstone_project_target(gemstone_hsa_core)
target_link_libraries(gemstone_hsa_core PUBLIC gemstone_execution_client)

# HIP's private HSA provider: a shared dependency would bind to a vendor libhsa-runtime64 with the same SONAME.
add_library(gemstone_hsa_runtime_embedded OBJECT src/runtime.cpp)
if(WIN32)
  target_sources(gemstone_hsa_runtime_embedded PRIVATE src/host_path_windows.cpp)
endif()
set_target_properties(gemstone_hsa_runtime_embedded PROPERTIES
  POSITION_INDEPENDENT_CODE ON
  CXX_VISIBILITY_PRESET hidden
  VISIBILITY_INLINES_HIDDEN YES)
target_include_directories(gemstone_hsa_runtime_embedded SYSTEM PRIVATE ${HSA_INCLUDE_DIR})
target_include_directories(gemstone_hsa_runtime_embedded PRIVATE include ${GEMSTONE_NATIVE_INCLUDE_DIRECTORY})
gemstone_project_target(gemstone_hsa_runtime_embedded)
target_link_libraries(gemstone_hsa_runtime_embedded PRIVATE gemstone_hsa_core gemstone_execution_client)

add_library(gemstone_hsakmt SHARED
  src/hsakmt.cpp
  ../generated/hsakmt/gemstone_hsakmt_unsupported.cpp
)
target_include_directories(gemstone_hsakmt SYSTEM PUBLIC ${HSAKMT_INCLUDE_DIR})
target_include_directories(gemstone_hsakmt PUBLIC include)
gemstone_project_target(gemstone_hsakmt)
target_link_libraries(gemstone_hsakmt PRIVATE gemstone_hsa_core gemstone_execution_client)
if(APPLE)
  target_compile_options(gemstone_hsakmt PRIVATE "SHELL:-include ${CMAKE_CURRENT_SOURCE_DIR}/include/host/hsakmt_types.hpp")
elseif(WIN32)
  target_compile_options(gemstone_hsakmt PRIVATE -fms-extensions
    "SHELL:-include ${CMAKE_CURRENT_SOURCE_DIR}/include/host/hsakmt_windows.hpp")
endif()
gemstone_require_abi_implementations(
  TARGET gemstone_hsakmt
  PLATFORM hsakmt
  FORCE_INCLUDE
  EXPORT "hsaKmt*")
gemstone_shim_output_name(gemstone_hsakmt hsakmt)

add_library(gemstone_hsa_runtime SHARED
  src/runtime.cpp
  ../generated/hsa/gemstone_hsa_unsupported.cpp
)
if(NOT APPLE AND NOT WIN32)
  target_sources(gemstone_hsa_runtime PRIVATE src/amdgpu_state.cpp)
endif()
if(WIN32)
  target_sources(gemstone_hsa_runtime PRIVATE src/host_path_windows.cpp)
endif()
if(APPLE)
  target_sources(gemstone_hsa_runtime PRIVATE src/libc_interposers.cpp)
  target_compile_options(gemstone_hsa_runtime PRIVATE
    "SHELL:-include ${CMAKE_CURRENT_SOURCE_DIR}/include/host/darwin_libc.hpp")
endif()
set_target_properties(gemstone_hsa_runtime PROPERTIES OUTPUT_NAME "hsa-runtime64" SOVERSION 1)
gemstone_shim_output_name(gemstone_hsa_runtime hsa)
target_include_directories(gemstone_hsa_runtime SYSTEM PUBLIC ${HSA_INCLUDE_DIR})
target_include_directories(gemstone_hsa_runtime PUBLIC include)
target_compile_definitions(gemstone_hsa_runtime PRIVATE GEMSTONE_HSA_RUNTIME_LIBRARY=1)
gemstone_project_target(gemstone_hsa_runtime)
target_link_libraries(gemstone_hsa_runtime PRIVATE gemstone_hsa_core gemstone_execution_client ${CMAKE_DL_LIBS})
gemstone_require_abi_implementations(
  TARGET gemstone_hsa_runtime
  PLATFORM hsa
  FORCE_INCLUDE
  EXPORT "hsa_*" "gemstone_hsa_*" "open" "open64" "openat" "openat64" "stat" "stat64" "lstat" "lstat64" "fstatat"
    "fstatat64" "access" "faccessat")

if(BUILD_TESTING)
  gemstone_boundary_test(PLATFORM hsa CASES hsaCases INCLUDE_DIRECTORIES "${HSA_INCLUDE_DIR}")
  gemstone_boundary_test(PLATFORM hsakmt CASES hsakmtCases INCLUDE_DIRECTORIES "${HSAKMT_INCLUDE_DIR}")
  if(APPLE)
    foreach(target gemstone_hsakmt_fault_boundary gemstone_hsakmt_fault_control
        gemstone_hsakmt_fault_boundary_test gemstone_hsakmt_fault_control_test)
      target_compile_options(${target} PRIVATE "SHELL:-include ${CMAKE_CURRENT_SOURCE_DIR}/include/host/hsakmt_types.hpp")
    endforeach()
    foreach(target gemstone_hsa_fault_boundary gemstone_hsa_fault_control
        gemstone_hsa_fault_boundary_test gemstone_hsa_fault_control_test)
      target_compile_options(${target} PRIVATE "SHELL:-include ${CMAKE_CURRENT_SOURCE_DIR}/include/host/darwin_libc.hpp")
    endforeach()
  elseif(WIN32)
    foreach(target gemstone_hsakmt_fault_boundary gemstone_hsakmt_fault_control
        gemstone_hsakmt_fault_boundary_test gemstone_hsakmt_fault_control_test)
      target_compile_options(${target} PRIVATE -fms-extensions
        "SHELL:-include ${CMAKE_CURRENT_SOURCE_DIR}/include/host/hsakmt_windows.hpp")
    endforeach()
  endif()
  gemstone_memory_client(hsa gemstone_hsa_runtime)
  add_executable(gemstone_hsa_doorbell_test test/doorbell_monitor_test.cpp)
  target_link_libraries(gemstone_hsa_doorbell_test PRIVATE gemstone_hsa_core)
  gemstone_test_target(gemstone_hsa_doorbell_test)
  add_executable(gemstone_hsa_aql_execution_test test/aql_execution_test.cpp)
  target_link_libraries(gemstone_hsa_aql_execution_test PRIVATE gemstone_hsa_core)
  gemstone_test_target(gemstone_hsa_aql_execution_test)
  add_executable(gemstone_hsa_runtime_test test/hsa_runtime_test.cpp)
  target_include_directories(gemstone_hsa_runtime_test PRIVATE ../generated/amdgpu)
  target_compile_definitions(gemstone_hsa_runtime_test PRIVATE GEMSTONE_HSA_RUNTIME_NAME="$<TARGET_FILE_NAME:gemstone_hsa_runtime>")
  target_link_libraries(gemstone_hsa_runtime_test PRIVATE gemstone_hsa_runtime)
  gemstone_test_target(gemstone_hsa_runtime_test)
  add_executable(gemstone_hsa_multi_device_test test/multi-device.cpp)
  target_link_libraries(gemstone_hsa_multi_device_test PRIVATE gemstone_hsa_runtime)
  gemstone_test_target(gemstone_hsa_multi_device_test)
  add_executable(gemstone_hsa_images_test test/images_test.cpp)
  target_link_libraries(gemstone_hsa_images_test PRIVATE gemstone_hsa_core)
  gemstone_test_target(gemstone_hsa_images_test)
  add_executable(gemstone_hsa_hostcall_test test/hostcall_test.cpp)
  target_link_libraries(gemstone_hsa_hostcall_test PRIVATE gemstone_hsa_core)
  gemstone_test_target(gemstone_hsa_hostcall_test)
  if(NOT APPLE AND NOT WIN32)
    add_executable(gemstone_hsa_amdgpu_state_test test/amdgpu_state_test.cpp)
    target_link_libraries(gemstone_hsa_amdgpu_state_test PRIVATE gemstone_hsa_runtime ${CMAKE_DL_LIBS})
    gemstone_test_target(gemstone_hsa_amdgpu_state_test)
  endif()
  add_executable(gemstone_hsa_target_test test/target_test.cpp)
  target_include_directories(gemstone_hsa_target_test PRIVATE include ../generated/amdgpu ${GEMSTONE_NATIVE_INCLUDE_DIRECTORY})
  gemstone_test_target(gemstone_hsa_target_test)
  add_executable(gemstone_hsakmt_test
    test/hsakmt_test.cpp
    src/hsakmt.cpp
    ../generated/hsakmt/gemstone_hsakmt_unsupported.cpp)
  target_include_directories(gemstone_hsakmt_test SYSTEM PRIVATE ${HSAKMT_INCLUDE_DIR})
  target_include_directories(gemstone_hsakmt_test PRIVATE include ${GEMSTONE_NATIVE_INCLUDE_DIRECTORY} src)
  target_compile_definitions(gemstone_hsakmt_test PRIVATE GEMSTONE_HSAKMT_TEST_SUPPORT=1)
  target_link_libraries(gemstone_hsakmt_test PRIVATE gemstone_hsa_core gemstone_execution_client)
  if(APPLE)
    target_compile_options(gemstone_hsakmt_test PRIVATE "SHELL:-include ${CMAKE_CURRENT_SOURCE_DIR}/include/host/hsakmt_types.hpp")
  elseif(WIN32)
    target_compile_options(gemstone_hsakmt_test PRIVATE -fms-extensions
      "SHELL:-include ${CMAKE_CURRENT_SOURCE_DIR}/include/host/hsakmt_windows.hpp")
  endif()
  gemstone_test_target(gemstone_hsakmt_test)
  if(APPLE OR WIN32)
    target_include_directories(gemstone_hsa_runtime_test PRIVATE include/host)
    target_include_directories(gemstone_hsa_multi_device_test PRIVATE include/host)
    target_include_directories(gemstone_hsakmt_test PRIVATE include/host)
  endif()
  gemstone_discover_tests(gemstone_hsa_doorbell_test TEST_PREFIX "hsa/")
  gemstone_discover_tests(gemstone_hsa_aql_execution_test TEST_PREFIX "hsa/")
  gemstone_discover_tests(gemstone_hsa_runtime_test TEST_PREFIX "hsa/")
  gemstone_discover_tests(gemstone_hsa_multi_device_test TEST_PREFIX "hsa/")
  if(NOT APPLE AND NOT WIN32)
    gemstone_discover_tests(gemstone_hsa_amdgpu_state_test TEST_PREFIX "hsa/")
  endif()
  gemstone_discover_tests(gemstone_hsa_target_test TEST_PREFIX "hsa/")
  gemstone_discover_tests(gemstone_hsa_images_test TEST_PREFIX "hsa/")
  gemstone_discover_tests(gemstone_hsa_hostcall_test TEST_PREFIX "hsa/")
  gemstone_discover_tests(gemstone_hsakmt_test TEST_PREFIX "hsa/")
endif()
