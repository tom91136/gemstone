add_library(gemstone_launcher_imports STATIC pe_imports.cpp)
gemstone_project_target(gemstone_launcher_imports)

if(BUILD_TESTING)
  add_executable(gemstone_launcher_imports_test test/pe_imports.cpp)
  target_link_libraries(gemstone_launcher_imports_test PRIVATE gemstone_launcher_imports)
  gemstone_test_target(gemstone_launcher_imports_test)
  gemstone_discover_tests(gemstone_launcher_imports_test TEST_PREFIX "launcher/")
endif()

if(NOT WIN32)
  return()
endif()

add_executable(gemstone_launch main.cpp)
target_link_libraries(gemstone_launch PRIVATE gemstone_launcher_imports)
target_include_directories(gemstone_launch PRIVATE "${GEMSTONE_NATIVE_INCLUDE_DIRECTORY}")
gemstone_project_target(gemstone_launch)
install(TARGETS gemstone_launch RUNTIME DESTINATION lib)

if(NOT BUILD_TESTING)
  return()
endif()

set(gemstone_launch_app "${CMAKE_BINARY_DIR}/launch/app")

foreach(copy IN ITEMS "gemstone;shim" "application;app")
  list(GET copy 0 origin)
  list(GET copy 1 directory)
  set(library "gemstone_launch_vendor_${directory}")
  add_library("${library}" SHARED test/vendor.cpp)
  gemstone_project_target("${library}")
  target_compile_definitions("${library}" PRIVATE GEMSTONE_VENDOR_ORIGIN="${origin}")
  set_target_properties("${library}" PROPERTIES
    OUTPUT_NAME gemstone_vendor
    PREFIX ""
    RUNTIME_OUTPUT_DIRECTORY "${CMAKE_BINARY_DIR}/launch/${directory}"
    ARCHIVE_OUTPUT_DIRECTORY "${CMAKE_BINARY_DIR}/launch/${directory}")
endforeach()

foreach(probe IN ITEMS probe delayed)
  add_executable("gemstone_launch_${probe}" test/probe.cpp)
  gemstone_project_target("gemstone_launch_${probe}")
  target_include_directories("gemstone_launch_${probe}" PRIVATE "${GEMSTONE_NATIVE_INCLUDE_DIRECTORY}")
  target_link_libraries("gemstone_launch_${probe}" PRIVATE gemstone_launch_vendor_app)
  target_link_options("gemstone_launch_${probe}" PRIVATE -municode)
  set_target_properties("gemstone_launch_${probe}" PROPERTIES RUNTIME_OUTPUT_DIRECTORY "${gemstone_launch_app}")
endforeach()
target_link_options(gemstone_launch_delayed PRIVATE "LINKER:--delayload=gemstone_vendor.dll")
target_link_libraries(gemstone_launch_delayed PRIVATE delayimp)

add_executable(gemstone_launch_test test/launch.cpp)
gemstone_test_target(gemstone_launch_test)
add_dependencies(gemstone_launch_test
  gemstone_launch gemstone_launch_probe gemstone_launch_delayed gemstone_launch_vendor_shim)
gemstone_discover_tests(gemstone_launch_test TEST_PREFIX "launch/" PROPERTIES TIMEOUT 120)
