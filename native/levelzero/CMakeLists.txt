if(NOT EXISTS "${LEVEL_ZERO_INCLUDE_DIR}/ze_ddi.h")
  message(FATAL_ERROR "LEVEL_ZERO_INCLUDE_DIR must point at the pinned Level Zero headers")
endif()

add_library(gemstone_levelzero SHARED src/driver.cpp)
target_include_directories(gemstone_levelzero SYSTEM PRIVATE "${LEVEL_ZERO_INCLUDE_DIR}")
target_include_directories(gemstone_levelzero PRIVATE ../generated/levelzero ../generated/spirv)
gemstone_project_target(gemstone_levelzero)
target_link_libraries(gemstone_levelzero PRIVATE gemstone_execution_client)
gemstone_require_abi_implementations(
  TARGET gemstone_levelzero
  PLATFORM levelzero
  FORCE_INCLUDE
  EXPORT "ze*")
set_target_properties(gemstone_levelzero PROPERTIES
  OUTPUT_NAME ze_gemstone
  VERSION 1
  SOVERSION 1
  CXX_VISIBILITY_PRESET hidden
  VISIBILITY_INLINES_HIDDEN YES
)
gemstone_shim_output_name(gemstone_levelzero levelzero)
if(WIN32)
  target_compile_definitions(gemstone_levelzero PRIVATE ZE_DLLEXPORT= ZE_APIEXPORT=)
endif()

if(APPLE)
  set(gemstone_test_rpath "@loader_path")
else()
  set(gemstone_test_rpath "$ORIGIN")
endif()

if(BUILD_TESTING)
  gemstone_boundary_test(PLATFORM levelzero CASES levelzeroCases INCLUDE_DIRECTORIES "${LEVEL_ZERO_INCLUDE_DIR}")
  add_executable(gemstone_levelzero_spirv_resources test/spirv_resources_test.cpp)
  gemstone_test_target(gemstone_levelzero_spirv_resources)
  gemstone_discover_tests(gemstone_levelzero_spirv_resources TEST_PREFIX "level-zero/" DISCOVERY_MODE PRE_TEST)

  include("${CMAKE_CURRENT_LIST_DIR}/../cmake/LevelZeroLoader.cmake")
  gemstone_add_level_zero_loader()

  gemstone_memory_client(levelzero gemstone_levelzero)
  if(TARGET gemstone_memory_levelzero)
    set_target_properties(gemstone_memory_levelzero PROPERTIES BUILD_RPATH "${gemstone_test_rpath}")
  endif()

  add_executable(gemstone_levelzero_smoke test/levelzero_smoke.cpp)
  target_include_directories(gemstone_levelzero_smoke SYSTEM PRIVATE "${LEVEL_ZERO_INCLUDE_DIR}")
  target_link_libraries(gemstone_levelzero_smoke PRIVATE ze_loader)
  add_dependencies(gemstone_levelzero_smoke level_zero_loader)
  set_target_properties(gemstone_levelzero_smoke PROPERTIES BUILD_RPATH "${gemstone_test_rpath}")
  gemstone_test_target(gemstone_levelzero_smoke)
  gemstone_discover_tests(gemstone_levelzero_smoke TEST_PREFIX "level-zero/" DISCOVERY_MODE PRE_TEST
    PROPERTIES ENVIRONMENT "ZE_ENABLE_ALT_DRIVERS=$<TARGET_FILE:gemstone_levelzero>")

  set(_co_loaded_drivers "")
  foreach(_driver IN ITEMS gemstone_cuda gemstone_opencl)
    if(TARGET ${_driver})
      list(APPEND _co_loaded_drivers "$<TARGET_FILE:${_driver}>")
    endif()
  endforeach()
  if(_co_loaded_drivers)
    list(JOIN _co_loaded_drivers ":" _co_loaded_drivers_preload)
    set(_co_loaded_preload "")
    if(GEMSTONE_SANITIZER_PRELOAD)
      string(APPEND _co_loaded_preload "${GEMSTONE_SANITIZER_PRELOAD}:")
    endif()
    string(APPEND _co_loaded_preload "${_co_loaded_drivers_preload}")
    add_test(NAME level-zero/pipeline-with-co-loaded-drivers
      COMMAND gemstone_levelzero_smoke "Level Zero compute and copy engines pipeline through events")
    gemstone_set_tests_properties(level-zero/pipeline-with-co-loaded-drivers PROPERTIES TIMEOUT 60
      ENVIRONMENT "ZE_ENABLE_ALT_DRIVERS=$<TARGET_FILE:gemstone_levelzero>"
      ENVIRONMENT_MODIFICATION "LD_PRELOAD=set:${_co_loaded_preload}")
  endif()

  add_executable(gemstone_levelzero_rpc_test test/execution_rpc_test.cpp)
  target_include_directories(gemstone_levelzero_rpc_test SYSTEM PRIVATE "${LEVEL_ZERO_INCLUDE_DIR}")
  target_link_libraries(gemstone_levelzero_rpc_test PRIVATE ze_loader pthread)
  add_dependencies(gemstone_levelzero_rpc_test level_zero_loader)
  set_target_properties(gemstone_levelzero_rpc_test PROPERTIES BUILD_RPATH "${gemstone_test_rpath}")
  gemstone_test_target(gemstone_levelzero_rpc_test)
  gemstone_discover_tests(gemstone_levelzero_rpc_test TEST_PREFIX "level-zero/" DISCOVERY_MODE PRE_TEST
    PROPERTIES TIMEOUT 30
    ENVIRONMENT "ZE_ENABLE_ALT_DRIVERS=$<TARGET_FILE:gemstone_levelzero>")

  add_executable(gemstone_levelzero_multi_device_test test/multi_device.cpp)
  target_include_directories(gemstone_levelzero_multi_device_test SYSTEM PRIVATE "${LEVEL_ZERO_INCLUDE_DIR}")
  target_link_libraries(gemstone_levelzero_multi_device_test PRIVATE ze_loader pthread)
  add_dependencies(gemstone_levelzero_multi_device_test level_zero_loader)
  set_target_properties(gemstone_levelzero_multi_device_test PROPERTIES BUILD_RPATH "${gemstone_test_rpath}")
  gemstone_test_target(gemstone_levelzero_multi_device_test)
  gemstone_discover_tests(gemstone_levelzero_multi_device_test TEST_PREFIX "level-zero/" DISCOVERY_MODE PRE_TEST
    PROPERTIES TIMEOUT 30
    ENVIRONMENT "ZE_ENABLE_ALT_DRIVERS=$<TARGET_FILE:gemstone_levelzero>")

  add_executable(gemstone_levelzero_process_exit test/process_exit.cpp)
  gemstone_project_target(gemstone_levelzero_process_exit)
  gemstone_prefer_adjacent_libraries(gemstone_levelzero_process_exit)
  target_include_directories(gemstone_levelzero_process_exit SYSTEM PRIVATE "${LEVEL_ZERO_INCLUDE_DIR}")
  target_include_directories(gemstone_levelzero_process_exit PRIVATE "${GEMSTONE_NATIVE_INCLUDE_DIRECTORY}")
  target_compile_definitions(gemstone_levelzero_process_exit PRIVATE GEMSTONE_LEVEL_ZERO_DRIVER="$<TARGET_FILE:gemstone_levelzero>")
  target_link_libraries(gemstone_levelzero_process_exit PRIVATE ze_loader gemstone_execution_client ${CMAKE_DL_LIBS})
  add_dependencies(gemstone_levelzero_process_exit level_zero_loader gemstone_levelzero)
  set_target_properties(gemstone_levelzero_process_exit PROPERTIES BUILD_RPATH "${gemstone_test_rpath}")
  add_test(NAME level-zero/process-exit COMMAND gemstone_levelzero_process_exit)
  gemstone_set_tests_properties(level-zero/process-exit PROPERTIES TIMEOUT 10
    ENVIRONMENT "ZE_ENABLE_ALT_DRIVERS=$<TARGET_FILE:gemstone_levelzero>")
endif()
