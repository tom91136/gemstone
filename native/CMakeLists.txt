cmake_minimum_required(VERSION 3.25)
project(gemstone-native LANGUAGES C CXX)
enable_language(ASM)

if((CMAKE_CXX_COMPILER_ID STREQUAL "GNU" AND CMAKE_CXX_COMPILER_VERSION VERSION_LESS 13)
    OR (CMAKE_CXX_COMPILER_ID STREQUAL "Clang" AND CMAKE_CXX_COMPILER_VERSION VERSION_LESS 19))
  message(FATAL_ERROR "C++23 and glaze need GCC 13 or clang 19 or newer, found ${CMAKE_CXX_COMPILER_ID} ${CMAKE_CXX_COMPILER_VERSION}")
endif()

# Per target rather than directory-wide, so fetched dependencies keep their own standard and warnings
function(gemstone_project_target target)
  set_target_properties("${target}" PROPERTIES CXX_STANDARD 23 CXX_STANDARD_REQUIRED ON CXX_EXTENSIONS OFF)
  target_compile_options("${target}" PRIVATE
    "$<$<COMPILE_LANG_AND_ID:CXX,GNU,Clang>:-Wall;-Wextra;-Wpedantic;-Werror>"
    "$<$<COMPILE_LANG_AND_ID:CXX,Clang>:-Wno-overlength-strings;-Wshift-sign-overflow>")
endfunction()

function(gemstone_prefer_adjacent_libraries target)
  if(NOT WIN32)
    return()
  endif()
  add_custom_command(TARGET "${target}" POST_BUILD
    COMMAND "${CMAKE_COMMAND}" -E touch "$<TARGET_FILE:${target}>.local")
endfunction()

function(gemstone_copy_test_data target)
  add_custom_command(TARGET "${target}" POST_BUILD
    COMMAND "${CMAKE_COMMAND}" -E copy_if_different ${ARGN} "$<TARGET_FILE_DIR:${target}>")
endfunction()

include_directories("${CMAKE_CURRENT_SOURCE_DIR}/generated")
if(NOT CMAKE_SYSTEM_NAME STREQUAL "Linux")
  include_directories("${CMAKE_CURRENT_SOURCE_DIR}/compat")
endif()

include(CTest)
include(FetchContent)

if(WIN32)
  find_program(GEMSTONE_READOBJ NAMES llvm-readobj llvm-readobj.exe HINTS "${GEMSTONE_LLVM_MINGW_ROOT}/bin")
  if(NOT GEMSTONE_READOBJ)
    message(FATAL_ERROR "llvm-readobj is needed to check the DLL export tables")
  endif()
endif()

option(GEMSTONE_ENABLE_CUDA "Build the CUDA facade" ON)
option(GEMSTONE_ENABLE_HSA "Build the HSA and KMT facades" ON)
option(GEMSTONE_ENABLE_HIP "Build the HIP facade" ON)
option(GEMSTONE_ENABLE_OPENCL "Build the OpenCL facade" ON)
option(GEMSTONE_ENABLE_VULKAN "Build the Vulkan compute facade" ON)
option(GEMSTONE_ENABLE_LEVEL_ZERO "Build the Level Zero facade" ON)
option(GEMSTONE_ENABLE_NVML "Build the NVML facade" ON)
option(GEMSTONE_ENABLE_ROCM_SMI "Build the ROCm SMI facade" ON)
option(GEMSTONE_ENABLE_AMD_SMI "Build the AMD SMI facade" ON)
set(GEMSTONE_TOOLCHAIN_IMAGE "" CACHE STRING "Toolchain image this build tree was configured against")

include(cmake/Aspartame.cmake)
include(cmake/Fmt.cmake)
include(cmake/Glaze.cmake)
include(cmake/ShimNames.cmake)
include(cmake/Tools.cmake)
include_directories(SYSTEM "${aspartame_SOURCE_DIR}/src" "${glaze_SOURCE_DIR}/include")

if(GEMSTONE_ENABLE_CUDA OR GEMSTONE_ENABLE_HIP)
  set(ZSTD_BUILD_STATIC ON CACHE BOOL "" FORCE)
  set(ZSTD_BUILD_SHARED OFF CACHE BOOL "" FORCE)
  set(ZSTD_BUILD_COMPRESSION OFF CACHE BOOL "" FORCE)
  set(ZSTD_BUILD_DECOMPRESSION ON CACHE BOOL "" FORCE)
  set(ZSTD_BUILD_DICTBUILDER OFF CACHE BOOL "" FORCE)
  set(ZSTD_BUILD_DEPRECATED OFF CACHE BOOL "" FORCE)
  set(ZSTD_BUILD_PROGRAMS OFF CACHE BOOL "" FORCE)
  set(ZSTD_BUILD_TESTS OFF CACHE BOOL "" FORCE)
  set(ZSTD_BUILD_CONTRIB OFF CACHE BOOL "" FORCE)
  set(ZSTD_LEGACY_SUPPORT OFF CACHE BOOL "" FORCE)
  set(ZSTD_MULTITHREAD_SUPPORT OFF CACHE BOOL "" FORCE)
  set(ZSTDLIB_VISIBLE hidden CACHE STRING "" FORCE)
  set(ZSTDERRORLIB_VISIBLE hidden CACHE STRING "" FORCE)
  set(ZSTDLIB_STATIC_API hidden CACHE STRING "" FORCE)
  FetchContent_Declare(zstd
    URL https://github.com/facebook/zstd/releases/download/v1.5.7/zstd-1.5.7.tar.gz
    URL_HASH SHA256=eb33e51f49a15e023950cd7825ca74a4a2b43db8354825ac24fc1b7ee09e6fa3
    INACTIVITY_TIMEOUT 60
    DOWNLOAD_EXTRACT_TIMESTAMP TRUE
    SOURCE_SUBDIR build/cmake)
  FetchContent_MakeAvailable(zstd)
  set_target_properties(libzstd_static PROPERTIES
    C_VISIBILITY_PRESET hidden
    POSITION_INDEPENDENT_CODE ON)
  add_library(gemstone_zstd INTERFACE)
  target_link_libraries(gemstone_zstd INTERFACE libzstd_static)
endif()

if(GEMSTONE_ENABLE_CUDA)
  set(LZ4_BUNDLED_MODE ON CACHE BOOL "" FORCE)
  set(LZ4_BUILD_CLI OFF CACHE BOOL "" FORCE)
  set(LZ4_POSITION_INDEPENDENT_LIB ON CACHE BOOL "" FORCE)
  FetchContent_Declare(lz4
    URL https://github.com/lz4/lz4/archive/refs/tags/v1.10.0.tar.gz
    URL_HASH SHA256=537512904744b35e232912055ccf8ec66d768639ff3abe5788d90d792ec5f48b
    INACTIVITY_TIMEOUT 60
    DOWNLOAD_EXTRACT_TIMESTAMP TRUE
    SOURCE_SUBDIR build/cmake)
  FetchContent_MakeAvailable(lz4)
  set_target_properties(lz4_static PROPERTIES
    C_VISIBILITY_PRESET hidden
    POSITION_INDEPENDENT_CODE ON)
  add_library(gemstone_lz4 INTERFACE)
  target_link_libraries(gemstone_lz4 INTERFACE lz4_static)
endif()

if(GEMSTONE_ENABLE_HIP AND NOT GEMSTONE_ENABLE_HSA)
  message(FATAL_ERROR "GEMSTONE_ENABLE_HIP requires GEMSTONE_ENABLE_HSA")
endif()

foreach(_gemstone_language IN ITEMS CXX HIP)
  add_compile_options(
    "$<$<COMPILE_LANG_AND_ID:${_gemstone_language},GNU,Clang,IntelLLVM>:-ffile-prefix-map=${CMAKE_SOURCE_DIR}=.>"
    "$<$<COMPILE_LANG_AND_ID:${_gemstone_language},GNU,Clang,IntelLLVM>:-ffile-prefix-map=${CMAKE_BINARY_DIR}=.build>")
endforeach()
add_compile_options(
  "$<$<COMPILE_LANG_AND_ID:CUDA,NVIDIA>:-Xcompiler=-ffile-prefix-map=${CMAKE_SOURCE_DIR}=.>"
  "$<$<COMPILE_LANG_AND_ID:CUDA,NVIDIA>:-Xcompiler=-ffile-prefix-map=${CMAKE_BINARY_DIR}=.build>")
foreach(_gemstone_language IN ITEMS CXX CUDA HIP)
  if(APPLE)
    set(CMAKE_${_gemstone_language}_ARCHIVE_CREATE
      "<CMAKE_AR> qc <TARGET> <LINK_FLAGS> <OBJECTS>")
    set(CMAKE_${_gemstone_language}_ARCHIVE_APPEND
      "<CMAKE_AR> q <TARGET> <LINK_FLAGS> <OBJECTS>")
    set(CMAKE_${_gemstone_language}_ARCHIVE_FINISH "<CMAKE_RANLIB> <TARGET>")
  else()
    set(CMAKE_${_gemstone_language}_ARCHIVE_CREATE
      "<CMAKE_AR> qcD <TARGET> <LINK_FLAGS> <OBJECTS>")
    set(CMAKE_${_gemstone_language}_ARCHIVE_APPEND
      "<CMAKE_AR> qD <TARGET> <LINK_FLAGS> <OBJECTS>")
    set(CMAKE_${_gemstone_language}_ARCHIVE_FINISH "<CMAKE_RANLIB> -D <TARGET>")
  endif()
endforeach()

set(CMAKE_ARCHIVE_OUTPUT_DIRECTORY "${CMAKE_BINARY_DIR}")
set(CMAKE_LIBRARY_OUTPUT_DIRECTORY "${CMAKE_BINARY_DIR}")
set(CMAKE_RUNTIME_OUTPUT_DIRECTORY "${CMAKE_BINARY_DIR}")
set(GEMSTONE_NATIVE_INCLUDE_DIRECTORY "${CMAKE_CURRENT_SOURCE_DIR}/include")

if(BUILD_TESTING)
  set(CATCH_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
  set(CATCH_BUILD_EXTRA_TESTS OFF CACHE BOOL "" FORCE)
  set(CATCH_ENABLE_REPRODUCIBLE_BUILD ON CACHE BOOL "" FORCE)
  set(CATCH_INSTALL_DOCS OFF CACHE BOOL "" FORCE)
  set(CATCH_INSTALL_EXTRAS OFF CACHE BOOL "" FORCE)
  FetchContent_Declare(Catch2
    URL https://github.com/catchorg/Catch2/archive/refs/tags/v3.15.3.tar.gz
    URL_HASH SHA256=b0299ae552918220a7a6e21e7de5b714777f4e8c883fb70c4bb23fe01df8c6e3
    INACTIVITY_TIMEOUT 60
    DOWNLOAD_EXTRACT_TIMESTAMP TRUE)
  FetchContent_MakeAvailable(Catch2)
  list(APPEND CMAKE_MODULE_PATH "${catch2_SOURCE_DIR}/extras")
  include(Catch)

  function(gemstone_test_target target)
    target_link_libraries("${target}" PRIVATE Catch2::Catch2WithMain gemstone_execution_client)
    target_include_directories("${target}" PRIVATE
      "${GEMSTONE_NATIVE_INCLUDE_DIRECTORY}"
      "${CMAKE_CURRENT_FUNCTION_LIST_DIR}/generated"
      "${CMAKE_CURRENT_FUNCTION_LIST_DIR}/test")
    gemstone_project_target("${target}")
    gemstone_prefer_adjacent_libraries("${target}")
  endfunction()

  # Matches gemstone_test::timeoutFactor, fixed when the build configures.
  if(NOT "$ENV{GEMSTONE_THREAD_COUNT}" STREQUAL "" AND NOT "$ENV{GEMSTONE_THREAD_COUNT}" MATCHES "^0*[1-9][0-9]*$")
    message(FATAL_ERROR "GEMSTONE_THREAD_COUNT must be a positive integer, not '$ENV{GEMSTONE_THREAD_COUNT}'")
  endif()
  set(gemstone_timeout_scale "$ENV{GEMSTONE_TIMEOUT_SCALE}")
  if(gemstone_timeout_scale STREQUAL "")
    set(gemstone_timeout_scale 1)
  endif()
  if(gemstone_timeout_scale MATCHES "^([0-9]+)(\\.([0-9]+))?$")
    set(gemstone_scale_whole "${CMAKE_MATCH_1}")
    set(gemstone_scale_fraction "${CMAKE_MATCH_3}")
    string(LENGTH "${gemstone_scale_whole}" gemstone_scale_whole_digits)
    string(LENGTH "${gemstone_scale_fraction}" gemstone_scale_fraction_digits)
  endif()
  if(NOT DEFINED gemstone_scale_whole OR gemstone_scale_whole_digits GREATER 9 OR gemstone_scale_fraction_digits GREATER 3)
    set(gemstone_timeout_thousandths 0)
  else()
    string(SUBSTRING "${gemstone_scale_fraction}000" 0 3 gemstone_scale_fraction)
    math(EXPR gemstone_timeout_thousandths "${gemstone_scale_whole} * 1000 + ${gemstone_scale_fraction}")
  endif()
  if(gemstone_timeout_thousandths EQUAL 0)
    message(FATAL_ERROR "GEMSTONE_TIMEOUT_SCALE must be a positive number with at most three decimals, not '${gemstone_timeout_scale}'")
  endif()
  set(gemstone_thread_count "$ENV{GEMSTONE_THREAD_COUNT}")
  if(gemstone_thread_count STREQUAL "")
    find_program(GEMSTONE_NPROC nproc)
    if(GEMSTONE_NPROC)
      # nproc counts the affinity mask, as the tests do, but also obeys these
      execute_process(COMMAND "${CMAKE_COMMAND}" -E env --unset=OMP_NUM_THREADS --unset=OMP_THREAD_LIMIT "${GEMSTONE_NPROC}"
                      OUTPUT_VARIABLE gemstone_thread_count OUTPUT_STRIP_TRAILING_WHITESPACE)
    else()
      cmake_host_system_information(RESULT gemstone_thread_count QUERY NUMBER_OF_LOGICAL_CORES)
    endif()
  endif()
  math(EXPR gemstone_timeout_permille "32000 / ${gemstone_thread_count}")
  if(gemstone_timeout_permille LESS 1000)
    set(gemstone_timeout_permille 1000)
  elseif(gemstone_timeout_permille GREATER 4000)
    set(gemstone_timeout_permille 4000)
  endif()
  math(EXPR GEMSTONE_TIMEOUT_PERMILLE "(${gemstone_timeout_permille} * ${gemstone_timeout_thousandths} + 999) / 1000")

  function(gemstone_scale_timeouts result)
    set(arguments "")
    set(timeout FALSE)
    foreach(argument IN LISTS ARGN)
      if(timeout)
        math(EXPR argument "(${argument} * ${GEMSTONE_TIMEOUT_PERMILLE} + 999) / 1000")
      endif()
      string(COMPARE EQUAL "${argument}" TIMEOUT timeout)
      list(APPEND arguments "${argument}")
    endforeach()
    set("${result}" "${arguments}" PARENT_SCOPE)
  endfunction()

  function(gemstone_discover_tests target)
    gemstone_scale_timeouts(arguments ${ARGN})
    if(CMAKE_CROSSCOMPILING)
      catch_discover_tests("${target}" ${arguments} DISCOVERY_MODE PRE_TEST)
    else()
      catch_discover_tests("${target}" ${arguments})
    endif()
  endfunction()

  function(gemstone_set_tests_properties)
    gemstone_scale_timeouts(arguments ${ARGN})
    set_tests_properties(${arguments})
  endfunction()
endif()

function(gemstone_require_abi_implementations)
  cmake_parse_arguments(ARG "FORCE_INCLUDE" "TARGET;PLATFORM" "EXPORT;COMPAT_EXPORT" ${ARGN})
  if(NOT ARG_TARGET OR NOT ARG_PLATFORM OR NOT ARG_EXPORT OR ARG_UNPARSED_ARGUMENTS)
    message(FATAL_ERROR
      "gemstone_require_abi_implementations requires TARGET, PLATFORM, and EXPORT")
  endif()
  if(ARG_COMPAT_EXPORT)
    string(JOIN "," compat_exports ${ARG_COMPAT_EXPORT})
    set_property(TARGET "${ARG_TARGET}" PROPERTY GEMSTONE_COMPAT_EXPORTS "${compat_exports}")
  endif()

  set(generated_directory "${CMAKE_CURRENT_FUNCTION_LIST_DIR}/generated/${ARG_PLATFORM}")
  set(implementation_check "${generated_directory}/gemstone_${ARG_PLATFORM}_impl.cpp")
  target_sources("${ARG_TARGET}" PRIVATE "${implementation_check}")
  target_include_directories("${ARG_TARGET}" PRIVATE
    "${GEMSTONE_NATIVE_INCLUDE_DIRECTORY}"
    "${generated_directory}")
  set_target_properties("${ARG_TARGET}" PROPERTIES
    C_VISIBILITY_PRESET hidden
    CXX_VISIBILITY_PRESET hidden
    VISIBILITY_INLINES_HIDDEN YES)
  if(CMAKE_CXX_COMPILER_ID MATCHES "Clang|GNU")
    set_source_files_properties("${implementation_check}" PROPERTIES
      COMPILE_OPTIONS "-Wno-deprecated-declarations")
  endif()
  set(boundary_header "${generated_directory}/gemstone_${ARG_PLATFORM}_boundaries.h")
  if(EXISTS "${boundary_header}")
    set(boundary_source "${generated_directory}/gemstone_${ARG_PLATFORM}_boundaries.cpp")
    target_sources("${ARG_TARGET}" PRIVATE "${boundary_source}")
    if(CMAKE_CXX_COMPILER_ID MATCHES "Clang|GNU")
      set_source_files_properties("${boundary_source}" PROPERTIES COMPILE_OPTIONS "-Wno-deprecated-declarations")
    endif()
    target_compile_options("${ARG_TARGET}" PRIVATE
      "$<$<COMPILE_LANG_AND_ID:CXX,Clang,AppleClang,GNU>:SHELL:-include ${boundary_header}>")
  endif()
  set(exports_file "${generated_directory}/gemstone_${ARG_PLATFORM}_exports.txt")
  if(NOT EXISTS "${exports_file}")
    message(FATAL_ERROR "${exports_file} is missing; regenerate the native bindings")
  endif()
  set_target_properties("${ARG_TARGET}" PROPERTIES GEMSTONE_EXPORTS "${exports_file}")
  if(ARG_FORCE_INCLUDE)
    set(public_header "${generated_directory}/gemstone_${ARG_PLATFORM}_api.h")
    target_compile_options("${ARG_TARGET}" PRIVATE
      "$<$<COMPILE_LANG_AND_ID:CXX,Clang,AppleClang,GNU>:SHELL:-include ${public_header}>")
  endif()
  if(APPLE)
    set(unsupported_aliases)
    set(unsupported_source "${generated_directory}/gemstone_${ARG_PLATFORM}_unsupported.cpp")
    if(EXISTS "${unsupported_source}")
      file(STRINGS "${unsupported_source}" unsupported_entries REGEX "^GEMSTONE_UNSUPPORTED(_AS)?\\(")
    else()
      set(unsupported_entries)
    endif()
    foreach(entry IN LISTS unsupported_entries)
      string(REGEX REPLACE "\\)$" "" body "${entry}")
      string(REGEX REPLACE "^[^(]*\\(" "" body "${body}")
      string(REPLACE "," ";" fields "${body}")
      list(GET fields -1 target)
      list(GET fields -2 symbol)
      string(STRIP "${target}" target)
      string(STRIP "${symbol}" symbol)
      list(APPEND unsupported_aliases "LINKER:-alias,_${target},_${symbol}")
    endforeach()
    file(STRINGS "${exports_file}" exported_entries REGEX "^[^#]")
    set(exported_names)
    foreach(entry IN LISTS exported_entries)
      if(entry MATCHES "\twindows$")
        continue()
      endif()
      string(REGEX REPLACE "\t.*$" "" name "${entry}")
      list(APPEND exported_names "_${name}")
    endforeach()
    foreach(name IN LISTS ARG_COMPAT_EXPORT)
      list(APPEND exported_names "_${name}")
    endforeach()
    string(JOIN "\n" exported_content ${exported_names})
    set(export_list "${CMAKE_CURRENT_BINARY_DIR}/${ARG_TARGET}.exports")
    file(GENERATE OUTPUT "${export_list}" CONTENT "${exported_content}\n")
    set_property(TARGET "${ARG_TARGET}" APPEND PROPERTY LINK_DEPENDS "${export_list}")
    target_link_options("${ARG_TARGET}" PRIVATE ${unsupported_aliases}
      "LINKER:-exported_symbols_list,${export_list}")
  elseif(WIN32)
    set(unsupported_names)
    set(unsupported_aliases)
    set(unsupported_source "${generated_directory}/gemstone_${ARG_PLATFORM}_unsupported.cpp")
    if(EXISTS "${unsupported_source}")
      file(STRINGS "${unsupported_source}" unsupported_entries REGEX "^GEMSTONE_UNSUPPORTED")
    else()
      set(unsupported_entries)
    endif()
    set(unsupported_aliases)
    foreach(entry IN LISTS unsupported_entries)
      string(REGEX REPLACE "\\)$" "" body "${entry}")
      string(REGEX REPLACE "^[^(]*\\(" "" body "${body}")
      string(REPLACE "," ";" fields "${body}")
      list(GET fields -1 target)
      list(GET fields -2 symbol)
      string(STRIP "${target}" target)
      string(STRIP "${symbol}" symbol)
      list(APPEND unsupported_names "${symbol}")
      list(APPEND unsupported_aliases "${symbol} = ${target}")
    endforeach()
    file(STRINGS "${exports_file}" exported_entries REGEX "^[^#]")
    set(exported_names)
    foreach(entry IN LISTS exported_entries)
      if(WIN32 AND entry MATCHES "\tlibc$")
        continue()
      endif()
      string(REGEX REPLACE "\t.*$" "" name "${entry}")
      if(NOT name IN_LIST unsupported_names)
        list(APPEND exported_names "${name}")
      endif()
    endforeach()
    list(APPEND exported_names ${ARG_COMPAT_EXPORT} ${unsupported_aliases})
    list(REMOVE_DUPLICATES exported_names)
    string(JOIN "\n  " exported_content ${exported_names})
    set(definition_file "${CMAKE_CURRENT_BINARY_DIR}/${ARG_TARGET}.def")
    file(GENERATE OUTPUT "${definition_file}" CONTENT "EXPORTS\n  ${exported_content}\n")
    set_property(TARGET "${ARG_TARGET}" APPEND PROPERTY LINK_DEPENDS "${definition_file}")
    target_link_options("${ARG_TARGET}" PRIVATE "${definition_file}")
  else()
    set(exported_symbols ${ARG_EXPORT} ${ARG_COMPAT_EXPORT})
    list(JOIN exported_symbols ";\n    " exported)
    set(version_script "${CMAKE_CURRENT_BINARY_DIR}/${ARG_TARGET}.map")
    file(GENERATE OUTPUT "${version_script}" CONTENT "{\n  global:\n    ${exported};\n  local:\n    *;\n};\n")
    set_property(TARGET "${ARG_TARGET}" APPEND PROPERTY LINK_DEPENDS "${version_script}")
    target_link_options("${ARG_TARGET}" PRIVATE "LINKER:-z,defs" "LINKER:--exclude-libs,ALL"
      "LINKER:--version-script=${version_script}")
  endif()
endfunction()

if(BUILD_TESTING)
  include("${CMAKE_CURRENT_SOURCE_DIR}/cmake/MemoryFixtures.cmake")
  include("${CMAKE_CURRENT_SOURCE_DIR}/cmake/BoundaryTest.cmake")

  function(gemstone_memory_client api provider)
    if(APPLE AND NOT GEMSTONE_PREBUILT_MEMORY_FIXTURES)
      message(STATUS "Not building the ${api} memory test: GEMSTONE_PREBUILT_MEMORY_FIXTURES is not set on macOS")
      return()
    endif()
    add_executable(gemstone_memory_${api} test/memory.cpp)
    gemstone_project_target(gemstone_memory_${api})
    gemstone_prefer_adjacent_libraries(gemstone_memory_${api})
    target_include_directories(gemstone_memory_${api} SYSTEM PRIVATE "$<TARGET_PROPERTY:${provider},INCLUDE_DIRECTORIES>")
    target_include_directories(gemstone_memory_${api} PRIVATE "${CMAKE_CURRENT_FUNCTION_LIST_DIR}/test")
    target_compile_definitions(gemstone_memory_${api} PRIVATE GEMSTONE_MEMORY_IMAGE_DIRECTORY="${GEMSTONE_MEMORY_FIXTURE_DIRECTORY}")
    if(api STREQUAL "levelzero")
      target_link_libraries(gemstone_memory_${api} PRIVATE ze_loader)
      add_dependencies(gemstone_memory_${api} level_zero_loader)
    else()
      target_link_libraries(gemstone_memory_${api} PRIVATE ${provider} ${CMAKE_DL_LIBS})
    endif()
    target_link_libraries(gemstone_memory_${api} PRIVATE gemstone_execution_client)
    gemstone_memory_image_for("${api}" image)
    add_dependencies(gemstone_memory_${api} "${image}")
    if(api STREQUAL "hip")
      target_compile_definitions(gemstone_memory_${api} PRIVATE __HIP_PLATFORM_AMD__=1)
    elseif(api STREQUAL "opencl")
      target_compile_definitions(gemstone_memory_${api} PRIVATE CL_TARGET_OPENCL_VERSION=300)
    endif()
  endfunction()
endif()

add_subdirectory(rpc)
add_subdirectory(launcher)

set(_gemstone_install_targets)
set(_gemstone_shipped_targets)
if(GEMSTONE_ENABLE_CUDA)
  add_subdirectory(cuda)
  list(APPEND _gemstone_install_targets gemstone_cuda)
endif()
if(GEMSTONE_ENABLE_HSA)
  add_subdirectory(hsa)
  list(APPEND _gemstone_install_targets gemstone_hsa_runtime gemstone_hsakmt)
endif()
if(GEMSTONE_ENABLE_HIP)
  add_subdirectory(hip)
  list(APPEND _gemstone_install_targets gemstone_hip_runtime)
endif()
if(GEMSTONE_ENABLE_OPENCL)
  add_subdirectory(opencl)
  list(APPEND _gemstone_install_targets gemstone_opencl)
endif()
if(GEMSTONE_ENABLE_VULKAN)
  add_subdirectory(vulkan)
  list(APPEND _gemstone_shipped_targets gemstone_vulkan)
  install(TARGETS gemstone_vulkan
    LIBRARY DESTINATION lib/vulkan
    RUNTIME DESTINATION lib/vulkan)
endif()
if(GEMSTONE_ENABLE_LEVEL_ZERO)
  add_subdirectory(levelzero)
  list(APPEND _gemstone_install_targets gemstone_levelzero)
endif()
if(GEMSTONE_ENABLE_NVML)
  add_subdirectory(nvml)
  list(APPEND _gemstone_install_targets gemstone_nvml)
endif()
if(GEMSTONE_ENABLE_ROCM_SMI)
  add_subdirectory(rocm_smi)
  list(APPEND _gemstone_install_targets gemstone_rocm_smi)
endif()
if(GEMSTONE_ENABLE_AMD_SMI)
  add_subdirectory(amd_smi)
  list(APPEND _gemstone_install_targets gemstone_amd_smi)
endif()

if(_gemstone_install_targets)
  install(TARGETS ${_gemstone_install_targets}
    LIBRARY DESTINATION lib
    RUNTIME DESTINATION lib)
endif()

list(APPEND _gemstone_shipped_targets ${_gemstone_install_targets})
if(BUILD_TESTING)
  foreach(target IN LISTS _gemstone_shipped_targets)
    if(NOT APPLE AND NOT WIN32)
      add_test(NAME "dso/${target}-runpath"
        COMMAND "${CMAKE_COMMAND}" "-DREADELF=${CMAKE_READELF}" "-DLIBRARY=$<TARGET_FILE:${target}>"
          -P "${CMAKE_CURRENT_SOURCE_DIR}/cmake/CheckRunpath.cmake")
    endif()
    get_target_property(expected_exports "${target}" GEMSTONE_EXPORTS)
    if(NOT expected_exports)
      set(expected_exports "")
    endif()
    add_test(NAME "dso/${target}-exports"
      COMMAND "${CMAKE_COMMAND}" "-DNM=${CMAKE_NM}" "-DREADOBJ=${GEMSTONE_READOBJ}" "-DAPPLE=${APPLE}" "-DWIN32=${WIN32}"
        "-DLIBRARY=$<TARGET_FILE:${target}>"
        "-DEXPECTED=${expected_exports}"
        "-DEXPECTED_EXTRA=$<TARGET_PROPERTY:${target},GEMSTONE_COMPAT_EXPORTS>"
        -P "${CMAKE_CURRENT_SOURCE_DIR}/cmake/CheckExports.cmake")
    if(GEMSTONE_SYSROOT)
      add_test(NAME "dso/${target}-package"
        COMMAND "${CMAKE_COMMAND}" "-DREADELF=${CMAKE_READELF}" "-DLIBRARY=$<TARGET_FILE:${target}>"
          "-DSYSROOT=${GEMSTONE_SYSROOT}" "-DSANITIZER_RUNTIME=${GEMSTONE_SANITIZER_PRELOAD}"
          -P "${CMAKE_CURRENT_SOURCE_DIR}/cmake/CheckPackage.cmake")
    endif()
  endforeach()
  if(GEMSTONE_SYSROOT AND TARGET ze_loader)
    add_test(NAME "dso/ze_loader-package"
      COMMAND "${CMAKE_COMMAND}" "-DREADELF=${CMAKE_READELF}" "-DLIBRARY=$<TARGET_FILE:ze_loader>"
        "-DSYSROOT=${GEMSTONE_SYSROOT}" "-DSANITIZER_RUNTIME=${GEMSTONE_SANITIZER_PRELOAD}"
        -P "${CMAKE_CURRENT_SOURCE_DIR}/cmake/CheckPackage.cmake")
  endif()
  set(gemstone_all_apis FALSE)
  if(GEMSTONE_ENABLE_CUDA AND GEMSTONE_ENABLE_HSA AND GEMSTONE_ENABLE_HIP
      AND GEMSTONE_ENABLE_OPENCL AND GEMSTONE_ENABLE_VULKAN AND GEMSTONE_ENABLE_LEVEL_ZERO
      AND GEMSTONE_ENABLE_NVML AND GEMSTONE_ENABLE_ROCM_SMI AND GEMSTONE_ENABLE_AMD_SMI)
    set(gemstone_all_apis TRUE)
  endif()
  if(gemstone_all_apis AND CMAKE_SYSTEM_NAME STREQUAL "Linux")
    add_executable(gemstone_session_memory_test test/session_memory.cpp)
    target_include_directories(gemstone_session_memory_test SYSTEM PRIVATE
      "${CUDA_INCLUDE_DIR}"
      "${HIP_INCLUDE_DIR}"
      "${HSA_INCLUDE_DIR}"
      "${LEVEL_ZERO_INCLUDE_DIR}"
      "${NVML_INCLUDE_DIR}"
      "${OPENCL_INCLUDE_DIR}"
      "${ROCM_SMI_INCLUDE_DIR}"
      "${AMD_SMI_INCLUDE_DIR}"
      "${VULKAN_INCLUDE_DIR}")
    target_compile_definitions(gemstone_session_memory_test PRIVATE __HIP_PLATFORM_AMD__=1 CL_TARGET_OPENCL_VERSION=300)
    target_link_libraries(gemstone_session_memory_test PRIVATE
      gemstone_cuda
      gemstone_hip_runtime
      gemstone_opencl
      gemstone_vulkan
      ze_loader
      gemstone_nvml
      gemstone_rocm_smi
      gemstone_amd_smi)
    add_dependencies(gemstone_session_memory_test level_zero_loader gemstone_levelzero)
    set_target_properties(gemstone_session_memory_test PROPERTIES BUILD_RPATH "$ORIGIN")
    gemstone_test_target(gemstone_session_memory_test)
    gemstone_discover_tests(gemstone_session_memory_test
      TEST_PREFIX "session-memory/"
      DISCOVERY_MODE PRE_TEST
      PROPERTIES TIMEOUT 60
      ENVIRONMENT "ZE_ENABLE_ALT_DRIVERS=$<TARGET_FILE:gemstone_levelzero>")
  endif()

  if(gemstone_all_apis)
    add_executable(gemstone_tools_test test/tools.cpp)
    gemstone_test_target(gemstone_tools_test)
    target_link_libraries(gemstone_tools_test PRIVATE gemstone_execution_client)
    target_compile_definitions(gemstone_tools_test PRIVATE
      GEMSTONE_TOOL_ROCMINFO="${GEMSTONE_TOOL_ROCMINFO}"
      GEMSTONE_TOOL_CLINFO="${GEMSTONE_TOOL_CLINFO}"
      GEMSTONE_TOOL_VULKANINFO="${GEMSTONE_TOOL_VULKANINFO}"
      GEMSTONE_TOOL_SYCL_LS="${GEMSTONE_TOOL_SYCL_LS}"
      GEMSTONE_TOOL_NVIDIA_SMI="${GEMSTONE_TOOL_NVIDIA_SMI}"
      GEMSTONE_TOOL_NVTOP="${GEMSTONE_TOOL_NVTOP}"
      GEMSTONE_TOOL_ROCM_SMI="${GEMSTONE_TOOL_ROCM_SMI}"
      GEMSTONE_TOOL_AMD_SMI="${GEMSTONE_TOOL_AMD_SMI}"
      GEMSTONE_TOOL_XPU_SMI="${GEMSTONE_TOOL_XPU_SMI}"
      GEMSTONE_TOOL_ROCM_SMI_LIB="${CMAKE_BINARY_DIR}/librocm_smi64.so.1"
      GEMSTONE_TOOL_LIBRARY_PATH="${GEMSTONE_TOOL_LIBRARY_PATH}"
      GEMSTONE_VENDOR_TOOLS_SUPPORTED=${GEMSTONE_VENDOR_TOOLS_SUPPORTED}
      GEMSTONE_HSA_LIBRARY="$<TARGET_FILE:gemstone_hsa_runtime>"
      GEMSTONE_OPENCL_LIBRARY="${GEMSTONE_OPENCL_LIBRARY}"
      GEMSTONE_LEVEL_ZERO_LIBRARY="${GEMSTONE_LEVEL_ZERO_LIBRARY}"
      GEMSTONE_SANITIZER_PRELOAD="${GEMSTONE_SANITIZER_PRELOAD}")
    add_dependencies(gemstone_tools_test gemstone_cuda gemstone_hsa_runtime gemstone_hip_runtime gemstone_opencl gemstone_vulkan
      gemstone_levelzero level_zero_loader gemstone_nvml gemstone_rocm_smi gemstone_amd_smi)
    if(TARGET gemstone_session_memory_test)
      target_compile_definitions(gemstone_tools_test PRIVATE
        GEMSTONE_SESSION_HOLDER="$<TARGET_FILE:gemstone_session_memory_test>")
      add_dependencies(gemstone_tools_test gemstone_session_memory_test)
    endif()
    gemstone_discover_tests(gemstone_tools_test TEST_PREFIX "tools/" TEST_SPEC "~[nvidia-smi]" DISCOVERY_MODE PRE_TEST
      PROPERTIES TIMEOUT 120 LABELS vendor-tool)
    gemstone_discover_tests(gemstone_tools_test TEST_PREFIX "tools/" TEST_SPEC "[nvidia-smi]" DISCOVERY_MODE PRE_TEST
      PROPERTIES TIMEOUT 120)
  endif()

  if(gemstone_all_apis)
    add_executable(gemstone_preset_identity_test test/preset_identity.cpp)
    target_include_directories(gemstone_preset_identity_test SYSTEM PRIVATE
      "${CUDA_INCLUDE_DIR}"
      "${HIP_INCLUDE_DIR}"
      "${HSA_INCLUDE_DIR}"
      "${HSAKMT_INCLUDE_DIR}"
      "${OPENCL_INCLUDE_DIR}"
      "${LEVEL_ZERO_INCLUDE_DIR}"
      "${VULKAN_INCLUDE_DIR}"
      "${NVML_INCLUDE_DIR}"
      "${ROCM_SMI_INCLUDE_DIR}"
      "${AMD_SMI_INCLUDE_DIR}")
    target_compile_definitions(gemstone_preset_identity_test PRIVATE
      __HIP_PLATFORM_AMD__=1
      CL_TARGET_OPENCL_VERSION=300)
    target_link_libraries(gemstone_preset_identity_test PRIVATE
      gemstone_cuda
      gemstone_hip_runtime
      gemstone_hsa_runtime
      gemstone_hsakmt
      gemstone_opencl
      gemstone_vulkan
      ze_loader
      gemstone_nvml
      gemstone_rocm_smi
      gemstone_amd_smi)
    add_dependencies(gemstone_preset_identity_test level_zero_loader gemstone_levelzero)
    set_target_properties(gemstone_preset_identity_test PROPERTIES BUILD_RPATH "$ORIGIN;$ORIGIN/vulkan")
    gemstone_test_target(gemstone_preset_identity_test)
    gemstone_discover_tests(gemstone_preset_identity_test
      TEST_PREFIX "preset/"
      DISCOVERY_MODE PRE_TEST
      PROPERTIES TIMEOUT 30
      ENVIRONMENT "ZE_ENABLE_ALT_DRIVERS=$<TARGET_FILE:gemstone_levelzero>")
  endif()
endif()
