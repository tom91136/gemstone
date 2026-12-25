find_package(Threads REQUIRED)

if(APPLE)
  set(gemstone_platform_sources platform_darwin.cpp platform_posix.cpp)
elseif(WIN32)
  set(gemstone_platform_sources platform_windows.cpp)
else()
  set(gemstone_platform_sources platform_linux.cpp platform_posix.cpp)
endif()

add_library(gemstone_execution_client STATIC
  ../generated/rpc/gemstone_execution_rpc.cpp
  completion.cpp
  connection.cpp
  guest_window.cpp
  ${gemstone_platform_sources})
set_target_properties(gemstone_execution_client PROPERTIES
  POSITION_INDEPENDENT_CODE ON
  CXX_VISIBILITY_PRESET hidden
  VISIBILITY_INLINES_HIDDEN YES)
target_include_directories(gemstone_execution_client PUBLIC
  "${CMAKE_CURRENT_SOURCE_DIR}"
  "${GEMSTONE_NATIVE_INCLUDE_DIRECTORY}"
  "${CMAKE_CURRENT_SOURCE_DIR}/../generated/rpc"
  "${CMAKE_CURRENT_SOURCE_DIR}/../generated")
target_link_libraries(gemstone_execution_client PUBLIC Threads::Threads glaze::glaze ${CMAKE_DL_LIBS} $<$<PLATFORM_ID:Linux>:rt>)
if(WIN32)
  target_link_libraries(gemstone_execution_client PUBLIC ws2_32 psapi)
endif()
gemstone_project_target(gemstone_execution_client)

if(BUILD_TESTING)
  add_executable(gemstone_rpc_child test/platform_child.cpp)
  target_link_libraries(gemstone_rpc_child PRIVATE gemstone_execution_client)
  gemstone_project_target(gemstone_rpc_child)
  foreach(test_name IN ITEMS execution_rpc_smoke execution_rpc_session_loss guest_window heartbeat hello request_bounds process_identity memory_ranges command_queue client_manager transfer environment completion platform_library platform_memory socket_path)
    if(test_name MATCHES "^execution_rpc_")
      set(test_target "gemstone_${test_name}_client")
    else()
      set(test_target "gemstone_${test_name}_test")
    endif()
    add_executable("${test_target}" "test/${test_name}.cpp")
    gemstone_test_target("${test_target}")
    if(NOT test_name MATCHES "^execution_rpc_")
      gemstone_discover_tests("${test_target}" TEST_PREFIX "rpc/")
    endif()
  endforeach()

  add_library(gemstone_platform_test_library SHARED test/platform_test_library.cpp)
  gemstone_project_target(gemstone_platform_test_library)
  add_dependencies(gemstone_platform_library_test gemstone_platform_test_library)
  target_compile_definitions(gemstone_platform_library_test PRIVATE
    GEMSTONE_PLATFORM_TEST_LIBRARY_NAME="$<TARGET_FILE_NAME:gemstone_platform_test_library>")
endif()
