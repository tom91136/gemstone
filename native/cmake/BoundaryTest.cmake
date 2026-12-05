# Links the generated exception boundary of one API to implementations that all throw, and calls every entry point.
# The control build exports the throwing functions directly, as the facades did before the boundary, and must fail.
function(gemstone_boundary_test)
  cmake_parse_arguments(ARG "" "PLATFORM;CASES" "INCLUDE_DIRECTORIES;DEFINITIONS" ${ARGN})
  set(generated "${CMAKE_CURRENT_FUNCTION_LIST_DIR}/../generated/${ARG_PLATFORM}")
  set(prefix "gemstone_${ARG_PLATFORM}")
  set(source_directory "${CMAKE_CURRENT_FUNCTION_LIST_DIR}/../test")

  add_library(${prefix}_fault_boundary STATIC "${generated}/${prefix}_boundaries.cpp" "${generated}/${prefix}_faults.cpp")
  add_library(${prefix}_fault_control STATIC "${generated}/${prefix}_faults.cpp")
  set_source_files_properties("${generated}/${prefix}_faults.cpp" PROPERTIES COMPILE_OPTIONS "-Wno-deprecated-declarations")
  foreach(variant IN ITEMS boundary control)
    set(library ${prefix}_fault_${variant})
    gemstone_project_target(${library})
    target_include_directories(${library} SYSTEM PRIVATE ${ARG_INCLUDE_DIRECTORIES})
    target_include_directories(${library} PRIVATE "${GEMSTONE_NATIVE_INCLUDE_DIRECTORY}" "${generated}" "${source_directory}")
    target_compile_definitions(${library} PRIVATE ${ARG_DEFINITIONS} "GEMSTONE_LIBC_PREFIX=\"gemstone_test_\"")
    target_compile_options(${library} PRIVATE -Wno-deprecated-declarations)
  endforeach()
  target_compile_definitions(${prefix}_fault_boundary PRIVATE
    "GEMSTONE_FAULT_LABEL=\"gemstone_impl_\"" "GEMSTONE_FAULT_LIBC_LABEL=\"gemstone_impl_\"")
  target_compile_definitions(${prefix}_fault_control PRIVATE
    "GEMSTONE_FAULT_LABEL=\"\"" "GEMSTONE_FAULT_LIBC_LABEL=\"gemstone_test_\"")

  foreach(variant IN ITEMS boundary control)
    set(executable ${prefix}_fault_${variant}_test)
    add_executable(${executable} "${source_directory}/boundary.cpp")
    gemstone_test_target(${executable})
    target_include_directories(${executable} SYSTEM PRIVATE ${ARG_INCLUDE_DIRECTORIES})
    target_include_directories(${executable} PRIVATE "${generated}")
    target_compile_definitions(${executable} PRIVATE ${ARG_DEFINITIONS} "GEMSTONE_LIBC_PREFIX=\"gemstone_test_\""
      "GEMSTONE_FAULT_CASES_HEADER=\"${prefix}_fault_cases.hpp\"" GEMSTONE_FAULT_CASES=gemstone::fault::${ARG_CASES})
    target_compile_options(${executable} PRIVATE -Wno-deprecated-declarations)
    target_link_libraries(${executable} PRIVATE ${prefix}_fault_${variant})
    if(variant STREQUAL "control")
      target_compile_definitions(${executable} PRIVATE GEMSTONE_FAULT_UNGUARDED)
    endif()
  endforeach()
  gemstone_discover_tests(${prefix}_fault_boundary_test TEST_PREFIX "boundary/${ARG_PLATFORM}/" DISCOVERY_MODE PRE_TEST
    PROPERTIES TIMEOUT 120)
  add_test(NAME "boundary/${ARG_PLATFORM}-control" COMMAND ${prefix}_fault_control_test "every boundary reports std::bad_alloc as the out of memory code")
  gemstone_set_tests_properties("boundary/${ARG_PLATFORM}-control" PROPERTIES TIMEOUT 120 WILL_FAIL TRUE)
endfunction()
