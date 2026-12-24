cmake_minimum_required(VERSION 3.25)

project(gpu_conformance VERSION 0.1.0 LANGUAGES C CXX)

if((CMAKE_CXX_COMPILER_ID STREQUAL "GNU" AND CMAKE_CXX_COMPILER_VERSION VERSION_LESS 13)
    OR (CMAKE_CXX_COMPILER_ID STREQUAL "Clang" AND CMAKE_CXX_COMPILER_VERSION VERSION_LESS 19))
  message(FATAL_ERROR "C++23 and glaze need GCC 13 or clang 19 or newer, found ${CMAKE_CXX_COMPILER_ID} ${CMAKE_CXX_COMPILER_VERSION}")
endif()

include(CTest)

if(WIN32)
  add_compile_options("$<$<COMPILE_LANGUAGE:CXX>:SHELL:-include cstdlib>")
endif()

include(cmake/DependencyCache.cmake)
include(cmake/SourceStaging.cmake)
include(cmake/SystemIncludes.cmake)

set(CONFORMANCE_DEPENDENCY_CACHE "${CONFORMANCE_DEPENDENCY_CACHE}" CACHE PATH
    "Shared source cache for conformance dependencies")
option(CONFORMANCE_OFFLINE "Use only cached dependencies; forbid network fetches" OFF)
set(DEPENDENCY_CACHE "${CONFORMANCE_DEPENDENCY_CACHE}")
set(DEPENDENCY_OFFLINE "${CONFORMANCE_OFFLINE}")
set(glaze_INSTALL OFF CACHE BOOL "" FORCE)
set(MAGIC_ENUM_OPT_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
set(MAGIC_ENUM_OPT_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(MAGIC_ENUM_OPT_INSTALL OFF CACHE BOOL "" FORCE)
set(FMT_TEST OFF CACHE BOOL "" FORCE)
set(FMT_DOC OFF CACHE BOOL "" FORCE)
set(FMT_INSTALL OFF CACHE BOOL "" FORCE)
set(CATCH_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
set(CATCH_BUILD_EXTRA_TESTS OFF CACHE BOOL "" FORCE)
set(CATCH_ENABLE_REPRODUCIBLE_BUILD ON CACHE BOOL "" FORCE)
set(CATCH_INSTALL_DOCS OFF CACHE BOOL "" FORCE)
set(CATCH_INSTALL_EXTRAS OFF CACHE BOOL "" FORCE)
set(ASPARTAME_ENABLE_TEST OFF CACHE BOOL "" FORCE)
set(ASPARTAME_ENABLE_BENCHMARK OFF CACHE BOOL "" FORCE)

# Test program timeouts in seconds. The emulator is far slower than hardware, so
# cubic GEMM, the step-heavy miniapps, and a few OpenCL CTS categories get longer
# budgets. The isolated launcher also applies the OpenCL CTS override per case.
set(CONFORMANCE_TIMEOUT_UNIFIED 600)
set(CONFORMANCE_TIMEOUT_MINIAPP 900)
set(CONFORMANCE_TIMEOUT_HECBENCH 600)
set(CONFORMANCE_TIMEOUT_CTS 240)
# Full SYCL type matrices can put hundreds of variants in one Catch case.
set(CONFORMANCE_TIMEOUT_SYCL_FULL 600)
set(CONFORMANCE_TIMEOUT_SYCL_FULL_HANDLER 3600)
set(CONFORMANCE_TIMEOUT_OPENCL_DEFAULT ${CONFORMANCE_TIMEOUT_CTS})
set(CONFORMANCE_TIMEOUT_OPENCL_MULTIPLES 600)
set(CONFORMANCE_TIMEOUT_OPENCL_THREAD_DIMENSIONS 1800)
set(CONFORMANCE_TIMEOUT_OPENCL_ISOLATED 900)
# The handler copy matrix passes alone in ~42s but exceeds 120s when sharing
# emulator workers with the other short workloads.
set(CONFORMANCE_TIMEOUT_SYCL_HANDLER_ISOLATED 300)

# Keep compiler output independent of the checkout and build directory, including
# project-owned adapters compiled inside staged CTS and miniapp source trees.
foreach(_conformance_language IN ITEMS C CXX HIP CUDA)
  add_compile_options(
    "$<$<COMPILE_LANG_AND_ID:${_conformance_language},GNU,Clang,AppleClang,IntelLLVM>:-ffile-prefix-map=${CMAKE_SOURCE_DIR}=.>"
    "$<$<COMPILE_LANG_AND_ID:${_conformance_language},GNU,Clang,AppleClang,IntelLLVM>:-ffile-prefix-map=${CMAKE_BINARY_DIR}=.build>")
endforeach()

# Per target rather than directory-wide, so staged upstream targets keep their own standard and warnings
function(conformance_project_target target)
  set_target_properties("${target}" PROPERTIES CXX_STANDARD 23 CXX_STANDARD_REQUIRED ON CXX_EXTENSIONS OFF)
  set(warnings -Wall -Wextra -Wpedantic -Werror)
  target_compile_options("${target}" PRIVATE
    "$<$<COMPILE_LANG_AND_ID:CXX,GNU,Clang,AppleClang,IntelLLVM,NVHPC>:${warnings}>"
    "$<$<COMPILE_LANG_AND_ID:HIP,Clang>:${warnings}>"
    "$<$<COMPILE_LANG_AND_ID:CUDA,Clang>:${warnings}>"
    "$<$<COMPILE_LANG_AND_ID:CUDA,Clang>:-Wno-pass-failed>"
    "$<$<COMPILE_LANG_AND_ID:CUDA,NVIDIA>:-Werror=all-warnings;-Xcompiler=-Wall,-Wextra,-Werror>")
  get_property(languages GLOBAL PROPERTY ENABLED_LANGUAGES)
  foreach(language IN ITEMS CUDA HIP)
    if(NOT language IN_LIST languages)
      continue()
    endif()
    string(TOLOWER "${language}" prefix)
    foreach(standard IN ITEMS 23 20 17)
      if(DEFINED CMAKE_${language}_STANDARD AND standard GREATER CMAKE_${language}_STANDARD)
        continue()
      endif()
      if("${prefix}_std_${standard}" IN_LIST CMAKE_${language}_COMPILE_FEATURES)
        set_target_properties("${target}" PROPERTIES
          ${language}_STANDARD ${standard} ${language}_STANDARD_REQUIRED ON ${language}_EXTENSIONS OFF)
        break()
      endif()
    endforeach()
  endforeach()
endfunction()
add_compile_options(
  "$<$<COMPILE_LANG_AND_ID:CUDA,NVIDIA>:-Xcompiler=-ffile-prefix-map=${CMAKE_SOURCE_DIR}=.>"
  "$<$<COMPILE_LANG_AND_ID:CUDA,NVIDIA>:-Xcompiler=-ffile-prefix-map=${CMAKE_BINARY_DIR}=.build>")
# NVHPC targets the build machine's CPU by default, which the machine running the artifacts may lack
add_compile_options("$<$<COMPILE_LANG_AND_ID:C,NVHPC>:-tp=x86-64-v3>" "$<$<COMPILE_LANG_AND_ID:CXX,NVHPC>:-tp=x86-64-v3>")
add_link_options("$<$<LINK_LANG_AND_ID:C,NVHPC>:-tp=x86-64-v3>" "$<$<LINK_LANG_AND_ID:CXX,NVHPC>:-tp=x86-64-v3>")
if(UNIX AND NOT APPLE)
  foreach(_conformance_language IN ITEMS C CXX CUDA HIP)
    set(CMAKE_${_conformance_language}_ARCHIVE_CREATE
      "<CMAKE_AR> qcD <TARGET> <LINK_FLAGS> <OBJECTS>")
    set(CMAKE_${_conformance_language}_ARCHIVE_APPEND
      "<CMAKE_AR> qD <TARGET> <LINK_FLAGS> <OBJECTS>")
    set(CMAKE_${_conformance_language}_ARCHIVE_FINISH "<CMAKE_RANLIB> -D <TARGET>")
  endforeach()
endif()

set(CONFORMANCE_BACKEND "" CACHE STRING
    "Backend artifact to build (cuda, hip, hsa, opencl, sycl, levelzero, vulkan, or openacc)")
set_property(CACHE CONFORMANCE_BACKEND PROPERTY STRINGS cuda hip hsa opencl sycl levelzero vulkan openacc)
if(CONFORMANCE_BACKEND AND NOT CONFORMANCE_BACKEND MATCHES "^(cuda|hip|hsa|opencl|sycl|levelzero|vulkan|openacc)$")
  message(FATAL_ERROR "Unsupported CONFORMANCE_BACKEND: ${CONFORMANCE_BACKEND}")
endif()

set(CONFORMANCE_COMPILER vendor CACHE STRING "Compiler variant: vendor, clang, or gcc")
set_property(CACHE CONFORMANCE_COMPILER PROPERTY STRINGS vendor clang gcc)
if(NOT CONFORMANCE_COMPILER MATCHES "^(vendor|clang|gcc)$")
  message(FATAL_ERROR "Unknown conformance compiler: ${CONFORMANCE_COMPILER}")
endif()
if(CONFORMANCE_COMPILER STREQUAL "clang" AND NOT CONFORMANCE_BACKEND STREQUAL "cuda")
  message(FATAL_ERROR "The clang variant requires the CUDA backend")
endif()
if(CONFORMANCE_COMPILER STREQUAL "gcc" AND NOT CONFORMANCE_BACKEND MATCHES "^(cuda|hsa)$")
  message(FATAL_ERROR "The gcc OpenMP variant requires the CUDA or HSA backend")
endif()

if(CONFORMANCE_BACKEND MATCHES "^vulkan$" OR CONFORMANCE_COMPILER STREQUAL "gcc")
  set(conformance_unified_default OFF)
else()
  set(conformance_unified_default ON)
endif()
option(CONFORMANCE_BUILD_UNIFIED "Build the project-owned unified suite" ${conformance_unified_default})
option(CONFORMANCE_BUILD_CTS "Build the CTS appropriate for the selected backend" ON)
option(CONFORMANCE_BUILD_MINIAPPS "Build the selected miniapp matrix" ON)
option(CONFORMANCE_BUILD_VENDOR "Build the vendor library tests and samples for the selected backend" ON)
option(CONFORMANCE_HIP_ENABLE_ROCBLAS "Build rocBLAS-backed HIP cases" ON)
if((CONFORMANCE_BUILD_UNIFIED OR CONFORMANCE_BUILD_CTS OR CONFORMANCE_BUILD_MINIAPPS)
    AND NOT CONFORMANCE_BACKEND)
  message(FATAL_ERROR
    "CONFORMANCE_BACKEND is required when building conformance suites")
endif()
if(CONFORMANCE_COMPILER STREQUAL "gcc" AND CONFORMANCE_BUILD_UNIFIED)
  message(FATAL_ERROR "GCC OpenMP currently provides miniapps; there is no unified OpenMP backend")
endif()
set(CMAKE_CUDA_ARCHITECTURES "75" CACHE STRING "CUDA architectures for unified and miniapps")
set(CONFORMANCE_CUDA_CODE "fatbin" CACHE STRING "CUDA device code: fatbin (SASS and PTX) or ptx (PTX only)")
set_property(CACHE CONFORMANCE_CUDA_CODE PROPERTY STRINGS fatbin ptx)
if(NOT CONFORMANCE_CUDA_CODE MATCHES "^(fatbin|ptx)$")
  message(FATAL_ERROR "CONFORMANCE_CUDA_CODE must be fatbin or ptx, got '${CONFORMANCE_CUDA_CODE}'")
endif()
set(conformance_cuda_architecture "${CMAKE_CUDA_ARCHITECTURES}")
# Architecture-specific (a) and family-specific (f) targets compare by their compute capability.
string(REGEX REPLACE "[af]$" "" conformance_cuda_capability "${conformance_cuda_architecture}")
if(CONFORMANCE_CUDA_CODE STREQUAL "ptx" AND CONFORMANCE_BACKEND STREQUAL "cuda")
  if(NOT CMAKE_CUDA_ARCHITECTURES MATCHES "^[0-9]+[af]?$")
    message(FATAL_ERROR "PTX-only CUDA builds require one numeric CUDA architecture")
  endif()
  if(CONFORMANCE_COMPILER STREQUAL "clang")
    include(cmake/ClangCudaPtx.cmake)
  else()
    set(CMAKE_CUDA_ARCHITECTURES "${CMAKE_CUDA_ARCHITECTURES}-virtual")
  endif()
endif()
set(CMAKE_HIP_ARCHITECTURES "gfx908" CACHE STRING "AMDGPU architectures for unified, HSA, and miniapps")
set(CONFORMANCE_MINIAPP_MODELS "" CACHE STRING
    "Optional semicolon-separated app:model miniapp selection")
if(CONFORMANCE_BACKEND STREQUAL "cuda" AND CONFORMANCE_COMPILER STREQUAL "vendor"
    AND CONFORMANCE_CUDA_CODE STREQUAL "fatbin")
  set(conformance_hecbench_default ON)
else()
  set(conformance_hecbench_default OFF)
endif()
option(CONFORMANCE_BUILD_HECBENCH "Build the HeCBench corpus for this route's model" ${conformance_hecbench_default})
# Interpreter programs are shims over an environment cache built by the artifact matrix; the cache path relative to
# the artifact root is embedded as their default, and CONFORMANCE_INTERPRETER_DIRECTORY overrides it at run time.
set(CONFORMANCE_INTERPRETER_DIRECTORY "" CACHE PATH "Interpreter environment cache the shims resolve by default")
set(CONFORMANCE_INTERPRETER_RELATIVE "" CACHE STRING
  "Interpreter environment cache relative to the artifact root, resolved at run time")
set(CONFORMANCE_INTERPRETER_PACKAGES "" CACHE STRING "Interpreter packages whose shims this artifact installs")
string(REPLACE "," ";" CONFORMANCE_INTERPRETER_PACKAGES "${CONFORMANCE_INTERPRETER_PACKAGES}")
set(CONFORMANCE_HIP_BUNDLE_FAMILIES "" CACHE STRING
    "HIP ISA families whose first image serves later ASICs, supplied by the host build")
include(cmake/LibraryManifest.cmake)
gemstone_library_manifest_location(/opt/rocm conformance_library_manifest_default)
set(CONFORMANCE_LIBRARY_MANIFEST "${conformance_library_manifest_default}" CACHE FILEPATH
    "Per-architecture manifest of the ROCm libraries the HIP interpreter shims read")
set(CONFORMANCE_TIMEOUT_INTERPRETER 900)
include(dependencies.cmake)
if(APPLE AND CONFORMANCE_BACKEND MATCHES "^(opencl|sycl|levelzero)$")
  FetchContent_MakeAvailable(spirv_llvm_translator spirv_headers_translator)
  conformance_opencl_host_translator(conformance_opencl_llvm_spirv)
  set(CONFORMANCE_HOST_LLVM_SPIRV_EXE "${conformance_opencl_llvm_spirv}" CACHE INTERNAL
      "llvm-spirv built for the macOS host OpenCL route")
endif()
if(CONFORMANCE_BACKEND MATCHES "^(cuda|openacc)$")
  list(LENGTH CMAKE_CUDA_ARCHITECTURES conformance_architecture_count)
elseif(CONFORMANCE_BACKEND MATCHES "^(hip|hsa)$")
  list(LENGTH CMAKE_HIP_ARCHITECTURES conformance_architecture_count)
else()
  set(conformance_architecture_count 1)
endif()
if(NOT conformance_architecture_count EQUAL 1)
  message(FATAL_ERROR "Each conformance build must target exactly one architecture")
endif()

# Subtrees declare only runtime libraries that dependency scanning cannot find.
# The root install step owns the generic closure and relocation mechanism.
function(conformance_runtime_search_directory directory)
  set_property(GLOBAL APPEND PROPERTY CONFORMANCE_RUNTIME_SEARCH_DIRECTORIES "${directory}")
endfunction()

function(conformance_runtime_plugins)
  foreach(pattern IN LISTS ARGN)
    file(GLOB matches "${pattern}")
    list(FILTER matches INCLUDE REGEX "\\.so(\\.[0-9]+)*$")
    set_property(GLOBAL APPEND PROPERTY CONFORMANCE_RUNTIME_PLUGINS ${matches})
  endforeach()
endfunction()

function(conformance_runtime_prefer filename path_regex)
  set_property(GLOBAL APPEND PROPERTY CONFORMANCE_RUNTIME_PREFERENCES
    "${filename}|${path_regex}")
endfunction()

set(conformance_artifact_targets)

FetchContent_MakeAvailable(glaze)
mark_system_includes(glaze::glaze)

FetchContent_MakeAvailable(magic_enum)
mark_system_includes(magic_enum)
mark_system_includes(magic_enum::magic_enum)
install(FILES "${magic_enum_SOURCE_DIR}/LICENSE"
  DESTINATION licences RENAME magic_enum.txt COMPONENT support)

FetchContent_MakeAvailable(fmt)
mark_system_includes(fmt)
mark_system_includes(fmt::fmt)
mark_system_includes(fmt::fmt-header-only)
install(FILES "${fmt_SOURCE_DIR}/LICENSE"
  DESTINATION licences RENAME fmt.txt COMPONENT support)

FetchContent_MakeAvailable(aspartame)
mark_system_includes(aspartame)
mark_system_includes(Aspartame::Aspartame)
install(FILES "${aspartame_SOURCE_DIR}/LICENSE"
  DESTINATION licences RENAME Aspartame.txt COMPONENT support)

if(NOT CONFORMANCE_BACKEND OR BUILD_TESTING)
  FetchContent_MakeAvailable(fire)
  add_library(conformance_driver STATIC src/driver.cpp src/profile.cpp src/environment.cpp src/process.cpp)
  if(WIN32)
    target_sources(conformance_driver PRIVATE src/process_windows.cpp)
  else()
    target_sources(conformance_driver PRIVATE src/process_posix.cpp)
  endif()
  conformance_project_target(conformance_driver)
  target_include_directories(conformance_driver PUBLIC "${CMAKE_CURRENT_SOURCE_DIR}/include" PRIVATE src)
  target_link_libraries(conformance_driver PUBLIC glaze::glaze magic_enum::magic_enum Aspartame::Aspartame fmt::fmt-header-only)
  target_compile_definitions(conformance_driver PUBLIC
    CONFORMANCE_OPENCL_ISOLATED_TIMEOUT_SECONDS="${CONFORMANCE_TIMEOUT_OPENCL_ISOLATED}"
    CONFORMANCE_SYCL_HANDLER_TIMEOUT_SECONDS=${CONFORMANCE_TIMEOUT_SYCL_HANDLER_ISOLATED})
  add_executable(conformance src/main.cpp)
  target_include_directories(conformance SYSTEM PRIVATE "${fire_SOURCE_DIR}")
  target_include_directories(conformance PRIVATE "${CMAKE_CURRENT_SOURCE_DIR}/src")
  target_link_libraries(conformance PRIVATE conformance_driver)
  conformance_project_target(conformance)
  set_target_properties(conformance PROPERTIES RUNTIME_OUTPUT_DIRECTORY "${CMAKE_BINARY_DIR}/bin")
endif()

if(BUILD_TESTING OR CONFORMANCE_BUILD_UNIFIED OR CONFORMANCE_BUILD_CTS OR
    CONFORMANCE_BUILD_MINIAPPS OR CONFORMANCE_BUILD_VENDOR)
  FetchContent_MakeAvailable(Catch2)
  add_subdirectory("${catch2_SOURCE_DIR}" "${catch2_BINARY_DIR}" EXCLUDE_FROM_ALL)
  target_compile_features(Catch2 PUBLIC cxx_std_17)
  mark_system_includes(Catch2)
  mark_system_includes(Catch2WithMain)

  install(FILES "${catch2_SOURCE_DIR}/LICENSE.txt"
    DESTINATION licences RENAME Catch2.txt COMPONENT support)

endif()

if(BUILD_TESTING)
  if(UNIX)
    add_test(NAME conformance_dependency_cache
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/DependencyCacheTest.cmake")
    add_test(NAME conformance_targets
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/TargetsTest.cmake")
    add_test(NAME conformance_host_architecture
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/HostArchitectureTest.cmake")
    add_test(NAME conformance_runtime_dependencies
      COMMAND "${CMAKE_COMMAND}" "-DCONFORMANCE_TEST_CC=${CMAKE_C_COMPILER}"
        -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/RuntimeDependenciesTest.cmake")
    add_test(NAME conformance_shards
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/ShardsTest.cmake")
    add_test(NAME conformance_shard_costs
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/ShardCostsTest.cmake")
    add_test(NAME conformance_triton_cases
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/TritonCasesTest.cmake")
    add_test(NAME conformance_torch_cases
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/TorchCasesTest.cmake")
    add_test(NAME conformance_shard_memory
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/ShardMemoryTest.cmake")
    add_test(NAME conformance_interpreter_packages
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/InterpreterPackagesTest.cmake")
    add_test(NAME conformance_miniapp_closure
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/MiniappClosureTest.cmake")
    add_test(NAME conformance_hecbench
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/HecbenchTest.cmake")
    add_test(NAME conformance_jobserver
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/JobserverTest.cmake")
    add_test(NAME conformance_floor
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/FloorTest.cmake")
    add_test(NAME conformance_component_notices
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/ComponentNoticesTest.cmake")
    add_test(NAME conformance_container_image_tag
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/ContainerImageTagTest.cmake")
    add_test(NAME conformance_offload_key
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/OffloadKeyTest.cmake")
    add_test(NAME conformance_rocblas_gemm
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/RocblasGemmTest.cmake")
    add_test(NAME conformance_rocblas_tensile
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/RocblasTensileTest.cmake")
    add_test(NAME conformance_sysroot
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/SysrootTest.cmake")
    add_test(NAME conformance_interpreter_shim
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/InterpreterShimTest.cmake")
    add_test(NAME conformance_interpreter_shim_boundary
      COMMAND "${CMAKE_COMMAND}" "-DCONFORMANCE_HIP_BUNDLE_FAMILIES=gfx1030,gfx1100"
        -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/InterpreterShimBoundaryTest.cmake")
    add_test(NAME conformance_interpreter_python_shim
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/InterpreterPythonShimTest.cmake")
    add_test(NAME conformance_interpreter_relocation
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/InterpreterRelocationTest.cmake")
    add_test(NAME conformance_interpreter_cache
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/InterpreterCacheTest.cmake")
    add_test(NAME conformance_interpreter_prepare
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/InterpreterPrepareTest.cmake")
    add_test(NAME conformance_interpreter_prebuilt
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/InterpreterPrebuiltTest.cmake")
    add_test(NAME conformance_verify_relocation
      COMMAND "${CMAKE_COMMAND}" "-DCONFORMANCE_TEST_CC=${CMAKE_C_COMPILER}"
        -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/VerifyRelocationTest.cmake")
    add_test(NAME conformance_verify_cudadevrt
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/VerifyCudadevrtTest.cmake")
    add_test(NAME conformance_numba_cases
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/NumbaCasesTest.cmake")
    add_test(NAME conformance_management_cases
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/ManagementCasesTest.cmake")
    add_test(NAME conformance_cupy_cases
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/CupyCasesTest.cmake")
    add_test(NAME conformance_amdsmi_cases
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/AmdsmiCasesTest.cmake")
    add_test(NAME conformance_package_tests
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/PackageTestsTest.cmake")
    add_test(NAME conformance_package_dedupe
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/PackageDedupeTest.cmake")
    add_test(NAME conformance_cuda_runtime_pin
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/CudaRuntimePinTest.cmake")
    add_test(NAME conformance_julia_patches
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/JuliaPatchesTest.cmake")
    add_test(NAME conformance_amdgpu_tests_environment
      COMMAND "${CMAKE_COMMAND}" -P "${CMAKE_CURRENT_SOURCE_DIR}/tests/AmdgpuTestsEnvironmentTest.cmake")
    if(APPLE)
      set(conformance_linux_pipeline_tests
        conformance_targets conformance_shards conformance_floor conformance_jobserver
        conformance_verify_relocation conformance_verify_cudadevrt conformance_management_cases
        conformance_amdsmi_cases conformance_package_tests)
      foreach(test IN LISTS conformance_linux_pipeline_tests)
        set_tests_properties("${test}" PROPERTIES DISABLED TRUE)
      endforeach()
      message(STATUS "Disabled on macOS, the Linux artifact pipeline's tests: ${conformance_linux_pipeline_tests}")
    endif()
  endif()

  add_executable(conformance_fixture tests/fixture.cpp)
  conformance_project_target(conformance_fixture)
  target_link_libraries(conformance_fixture PRIVATE Catch2::Catch2 Aspartame::Aspartame)
  target_include_directories(conformance_fixture PRIVATE "${CMAKE_CURRENT_SOURCE_DIR}/include")
  add_executable(conformance_unit_tests
    tests/cuda_image_test.cpp
    tests/opencl_arguments_test.cpp
    tests/process_test.cpp
    tests/profile_test.cpp
    tests/reference_test.cpp)
  if(NOT WIN32)
    target_sources(conformance_unit_tests PRIVATE tests/driver_test.cpp)
  endif()
  conformance_project_target(conformance_unit_tests)
  target_include_directories(conformance_unit_tests PRIVATE
    "${CMAKE_CURRENT_SOURCE_DIR}/include" "${CMAKE_CURRENT_SOURCE_DIR}/src")
  # Exercise the production image selector without a CUDA SDK or compiled kernels.
  set(cuda_test_images "${CMAKE_CURRENT_BINARY_DIR}/cuda-test-images")
  set(cuda_test_image_id 1)
  foreach(image IN ITEMS memory atomic atomic_sass contended contended_sass exchange exchange_sass
      fence fence_sass kernel_sass mma884_ptx mma884_sass)
    file(GENERATE OUTPUT "${cuda_test_images}/${image}_image.hpp"
      CONTENT "#pragma once\n#include <array>\ninline constexpr std::array<unsigned char, 2> ${image}_image{${cuda_test_image_id}, 255};\n")
    math(EXPR cuda_test_image_id "${cuda_test_image_id} + 1")
  endforeach()
  target_include_directories(conformance_unit_tests PRIVATE "${cuda_test_images}")
  target_link_libraries(conformance_unit_tests PRIVATE
    Catch2::Catch2WithMain conformance_driver)
  target_compile_definitions(conformance_unit_tests PRIVATE
    CONFORMANCE_PROFILE_DIRECTORY="${CMAKE_CURRENT_SOURCE_DIR}/profiles"
    CONFORMANCE_FIXTURE="$<TARGET_FILE:conformance_fixture>"
    CONFORMANCE_DRIVER="$<TARGET_FILE:conformance>")
  add_dependencies(conformance_unit_tests conformance conformance_fixture)
endif()

# Every configure produces one coherent artifact. GPU compiler drivers and SDKs
# are never mixed in one build tree, so each test program and its device probe
# share the artifact's single SDK ABI.
if(CONFORMANCE_BACKEND)
  add_library(conformance_device STATIC src/device_runtime.cpp)
  set_target_properties(conformance_device PROPERTIES POSITION_INDEPENDENT_CODE ON)
  conformance_project_target(conformance_device)
  target_include_directories(conformance_device PUBLIC "${CMAKE_CURRENT_SOURCE_DIR}/include" PRIVATE "${CMAKE_CURRENT_SOURCE_DIR}/src")
  target_link_libraries(conformance_device PUBLIC magic_enum::magic_enum Aspartame::Aspartame PRIVATE fmt::fmt-header-only)
endif()
if(CONFORMANCE_BACKEND MATCHES "^(cuda|openacc)$")
  string(REPLACE ";" "," conformance_device_targets "${conformance_cuda_architecture}")
  target_compile_definitions(conformance_device PRIVATE
    CONFORMANCE_DEVICE_CUDA=1 CONFORMANCE_DEVICE_TARGETS="${conformance_device_targets}")
  if(CONFORMANCE_BACKEND STREQUAL "cuda")
    find_package(CUDAToolkit REQUIRED)
    if(CONFORMANCE_COMPILER STREQUAL "gcc")
      target_compile_definitions(conformance_device PRIVATE CONFORMANCE_DEVICE_CUDA_PTX_ONLY=1)
    else()
      get_target_property(conformance_cublas_library CUDA::cublas IMPORTED_LOCATION)
      get_filename_component(conformance_cuda_runtime_directory
        "${conformance_cublas_library}" DIRECTORY)
    endif()
    target_compile_definitions(conformance_device PRIVATE CONFORMANCE_DEVICE_CUDA_DRIVER=1)
    target_link_libraries(conformance_device PUBLIC CUDA::cuda_driver)
  else()
    file(GLOB nvhpc_cuda_roots LIST_DIRECTORIES TRUE "$ENV{NVHPC_ROOT}/cuda/[0-9]*")
    list(SORT nvhpc_cuda_roots COMPARE NATURAL ORDER DESCENDING)
    list(GET nvhpc_cuda_roots 0 nvhpc_cuda_root)
    find_path(CONFORMANCE_CUDA_INCLUDE cuda_runtime_api.h
      HINTS "${nvhpc_cuda_root}/include" NO_DEFAULT_PATH REQUIRED)
    find_library(CONFORMANCE_CUDART cudart
      HINTS "${nvhpc_cuda_root}/lib64" NO_DEFAULT_PATH REQUIRED)
    target_include_directories(conformance_device SYSTEM PRIVATE "${CONFORMANCE_CUDA_INCLUDE}")
    target_link_libraries(conformance_device PUBLIC "${CONFORMANCE_CUDART}")
  endif()
elseif(CONFORMANCE_BACKEND MATCHES "^(hip|hsa)$")
  string(REPLACE ";" "," conformance_device_targets "${CMAKE_HIP_ARCHITECTURES}")
  find_path(CONFORMANCE_HSA_INCLUDE hsa/hsa.h PATHS /opt/rocm/include REQUIRED)
  find_library(CONFORMANCE_HSA_RUNTIME hsa-runtime64 PATHS /opt/rocm/lib /opt/rocm/lib64 REQUIRED)
  string(TOUPPER "${CONFORMANCE_BACKEND}" device_backend)
  target_compile_definitions(conformance_device PRIVATE
    CONFORMANCE_DEVICE_${device_backend}=1 CONFORMANCE_DEVICE_TARGETS="${conformance_device_targets}")
  target_include_directories(conformance_device SYSTEM PRIVATE "${CONFORMANCE_HSA_INCLUDE}")
  target_link_libraries(conformance_device PUBLIC "${CONFORMANCE_HSA_RUNTIME}")
  if(CONFORMANCE_BACKEND STREQUAL "hip")
    if(NOT ROCM_VERSION MATCHES "^([0-9]+)\\.([0-9]+)\\.([0-9]+)$")
      message(FATAL_ERROR "ROCM_VERSION must be major.minor.patch")
    endif()
    set(rocm_major "${CMAKE_MATCH_1}")
    set(rocm_minor "${CMAKE_MATCH_2}")
    find_path(CONFORMANCE_HIP_INCLUDE hip/hip_runtime_api.h PATHS /opt/rocm/include REQUIRED)
    find_library(CONFORMANCE_HIP_RUNTIME amdhip64 PATHS /opt/rocm/lib /opt/rocm/lib64 REQUIRED)
    target_compile_definitions(conformance_device PRIVATE __HIP_PLATFORM_AMD__=1
      CONFORMANCE_ROCM_VERSION="${ROCM_VERSION}" CONFORMANCE_ROCM_MAJOR=${rocm_major} CONFORMANCE_ROCM_MINOR=${rocm_minor})
    target_include_directories(conformance_device SYSTEM PRIVATE "${CONFORMANCE_HIP_INCLUDE}")
    target_link_libraries(conformance_device PUBLIC "${CONFORMANCE_HIP_RUNTIME}")
  endif()
elseif(CONFORMANCE_BACKEND STREQUAL "vulkan")
  find_package(Vulkan REQUIRED)
  target_compile_definitions(conformance_device PRIVATE CONFORMANCE_DEVICE_VULKAN=1)
  target_link_libraries(conformance_device PUBLIC Vulkan::Vulkan)
elseif(CONFORMANCE_BACKEND STREQUAL "opencl")
  FetchContent_MakeAvailable(opencl_headers)
  if(APPLE)
    if(NOT OpenCL_INCLUDE_DIR)
      set(OpenCL_INCLUDE_DIR "${opencl_headers_SOURCE_DIR}")
    endif()
    if(OpenCL_LIBRARY AND NOT CMAKE_BUILD_RPATH)
      get_filename_component(CMAKE_BUILD_RPATH "${OpenCL_LIBRARY}" DIRECTORY)
    endif()
    if(NOT CMAKE_INSTALL_RPATH)
      set(CMAKE_INSTALL_RPATH "@loader_path/lib")
    endif()
  endif()
  find_package(OpenCL REQUIRED)
  target_compile_definitions(conformance_device PRIVATE CONFORMANCE_DEVICE_OPENCL=1)
  target_include_directories(conformance_device SYSTEM PRIVATE "${opencl_headers_SOURCE_DIR}")
  target_link_libraries(conformance_device PUBLIC OpenCL::OpenCL)
elseif(CONFORMANCE_BACKEND STREQUAL "sycl")
  target_compile_definitions(conformance_device PRIVATE CONFORMANCE_DEVICE_SYCL=1)
  target_compile_options(conformance_device PRIVATE -fsycl)
  target_link_options(conformance_device PUBLIC -fsycl)
elseif(CONFORMANCE_BACKEND STREQUAL "levelzero")
  FetchContent_MakeAvailable(levelzero_headers)
  set(conformance_levelzero_include "${CMAKE_BINARY_DIR}/levelzero-sdk/include")
  file(MAKE_DIRECTORY "${conformance_levelzero_include}/level_zero")
  file(COPY "${levelzero_headers_SOURCE_DIR}/include/"
    DESTINATION "${conformance_levelzero_include}/level_zero")
  find_library(CONFORMANCE_LEVELZERO_LOADER ze_loader REQUIRED)
  add_library(conformance_levelzero INTERFACE)
  target_include_directories(conformance_levelzero SYSTEM INTERFACE "${conformance_levelzero_include}")
  target_link_libraries(conformance_levelzero INTERFACE "${CONFORMANCE_LEVELZERO_LOADER}")
  target_compile_definitions(conformance_device PRIVATE CONFORMANCE_DEVICE_LEVELZERO=1)
  target_link_libraries(conformance_device PUBLIC conformance_levelzero)
endif()

if(CONFORMANCE_BACKEND)
  add_executable(conformance-device src/device_main.cpp)
  conformance_project_target(conformance-device)
  target_link_libraries(conformance-device PRIVATE conformance_device Aspartame::Aspartame fmt::fmt-header-only)
  install(TARGETS conformance-device RUNTIME DESTINATION . COMPONENT architecture)
  list(APPEND conformance_artifact_targets conformance-device)
endif()

# Runtime closure is a property of the backend artifact, not of an individual
# suite, so every suite combination produces the same relocatable runtime.
if(CONFORMANCE_BACKEND STREQUAL "cuda" AND NOT CONFORMANCE_COMPILER STREQUAL "gcc")
  conformance_runtime_search_directory("${conformance_cuda_runtime_directory}")
  conformance_runtime_plugins(
    "${conformance_cuda_runtime_directory}/libcublas.so*"
    "${conformance_cuda_runtime_directory}/libcublasLt.so*"
    "${conformance_cuda_runtime_directory}/libcudart.so*")
elseif(CONFORMANCE_BACKEND MATCHES "^(hip|hsa)$")
  conformance_runtime_search_directory(/opt/rocm/lib)
  conformance_runtime_search_directory(/opt/rocm/lib64)
  conformance_runtime_search_directory(/opt/rocm/llvm/lib)
  conformance_runtime_search_directory(/usr/lib/x86_64-linux-gnu)
  conformance_runtime_prefer(libhsa-runtime64.so.1 "^/opt/rocm")
  conformance_runtime_plugins("${CONFORMANCE_HIP_RUNTIME}" "${CONFORMANCE_HSA_RUNTIME}")
  conformance_runtime_plugins(
    /opt/rocm/llvm/lib/libomptarget.so*
    /opt/rocm/lib/libhsa-amd-aqlprofile64.so*
    /opt/rocm/lib/libamd_comgr.so*
    /opt/rocm/lib/librocprofiler*.so*
    /opt/rocm/lib/libroctx*.so*)
  install(FILES /usr/share/libdrm/amdgpu.ids
    DESTINATION "data/libdrm" COMPONENT support OPTIONAL)
elseif(CONFORMANCE_BACKEND STREQUAL "vulkan")
  get_filename_component(conformance_vulkan_runtime_directory "${Vulkan_LIBRARY}" DIRECTORY)
  conformance_runtime_search_directory("${conformance_vulkan_runtime_directory}")
  conformance_runtime_plugins("${conformance_vulkan_runtime_directory}/libvulkan.so*")
elseif(CONFORMANCE_BACKEND STREQUAL "opencl")
  get_filename_component(conformance_opencl_runtime_directory "${OpenCL_LIBRARY}" DIRECTORY)
  conformance_runtime_search_directory("${conformance_opencl_runtime_directory}")
  conformance_runtime_plugins("${conformance_opencl_runtime_directory}/libOpenCL.so*")
elseif(CONFORMANCE_BACKEND STREQUAL "levelzero")
  get_filename_component(conformance_levelzero_runtime_directory "${CONFORMANCE_LEVELZERO_LOADER}" DIRECTORY)
  conformance_runtime_search_directory("${conformance_levelzero_runtime_directory}")
  conformance_runtime_plugins("${conformance_levelzero_runtime_directory}/libze_loader.so*")
elseif(CONFORMANCE_BACKEND STREQUAL "sycl")
  file(GLOB conformance_oneapi_runtime_directories
    /opt/intel/oneapi/compiler/*/lib /opt/intel/oneapi/dnnl/*/lib /opt/intel/oneapi/mkl/*/lib
    /opt/intel/oneapi/tbb/*/lib /opt/intel/oneapi/umf/*/lib /opt/intel/oneapi/mpi/*/lib)
  foreach(directory IN LISTS conformance_oneapi_runtime_directories)
    conformance_runtime_search_directory("${directory}")
  endforeach()
  conformance_runtime_plugins(
    /opt/intel/oneapi/compiler/*/lib/libsycl.so*
    /opt/intel/oneapi/compiler/*/lib/libur_adapter*.so*
    /opt/intel/oneapi/compiler/*/lib/libOpenCL.so*
    /opt/intel/oneapi/compiler/*/lib/libintelocl.so*
    /opt/intel/oneapi/compiler/*/lib/libsycl-jit.so*
    /opt/intel/oneapi/compiler/*/lib/libsycl-preview.so*
    /opt/intel/oneapi/compiler/*/lib/libomptarget*.so*
    /opt/intel/oneapi/mkl/*/lib/libmkl_core.so*
    /opt/intel/oneapi/mkl/*/lib/libmkl_intel_lp64.so*
    /opt/intel/oneapi/mkl/*/lib/libmkl_intel_thread.so*
    /opt/intel/oneapi/mkl/*/lib/libmkl_sycl_*.so*
    /opt/intel/oneapi/mkl/*/lib/libmkl_def.so*
    /opt/intel/oneapi/mkl/*/lib/libmkl_avx*.so*
    /opt/intel/oneapi/mkl/*/lib/libmkl_mc3.so*
    /opt/intel/oneapi/mkl/*/lib/libmkl_vml_*.so*
    /opt/intel/oneapi/tbb/*/lib/libtbb.so*
    /opt/intel/oneapi/umf/*/lib/libumf.so*)
  conformance_runtime_prefer(libOpenCL.so.1 "^/opt/intel/oneapi/compiler/")
elseif(CONFORMANCE_BACKEND STREQUAL "openacc")
  get_filename_component(conformance_nvhpc_cuda_directory "${CONFORMANCE_CUDART}" DIRECTORY)
  conformance_runtime_search_directory("${conformance_nvhpc_cuda_directory}")
  set(conformance_nvhpc_runtime_directory "$ENV{NVHPC_ROOT}/compilers/lib")
  conformance_runtime_search_directory("${conformance_nvhpc_runtime_directory}")
  conformance_runtime_plugins("${conformance_nvhpc_runtime_directory}/libacc*.so*"
    "${conformance_nvhpc_runtime_directory}/libcudanvhpc.so*"
    "${conformance_nvhpc_runtime_directory}/libnv*.so*" "${conformance_nvhpc_runtime_directory}/libpg*.so*")
endif()

if(CONFORMANCE_BACKEND MATCHES "^(opencl|sycl|levelzero)$")
  # The runtime compiles OpenCL C to SPIR-V at execution time. Bundle the
  # compiler subset so the artifact does not depend on a host toolchain.
  set(conformance_opencl_toolchain "/opt/intel/oneapi/compiler/latest")
  # The plain clang driver: icpx's Intel compatibility mode parses the generic
  # address-space keyword as _Generic and defaults to fast floating point.
  if(APPLE)
    if(conformance_opencl_llvm_spirv)
      install(PROGRAMS "${conformance_opencl_llvm_spirv}"
        DESTINATION "opencl-toolchain/bin/compiler" COMPONENT support)
    endif()
  elseif(EXISTS "${conformance_opencl_toolchain}/bin/compiler/clang")
    install(PROGRAMS
      "${conformance_opencl_toolchain}/bin/compiler/clang"
      "${conformance_opencl_toolchain}/bin/compiler/llvm-spirv"
      "${conformance_opencl_toolchain}/bin/compiler/llvm-link"
      DESTINATION "opencl-toolchain/bin/compiler" COMPONENT support)
    install(DIRECTORY "${conformance_opencl_toolchain}/lib/clang"
      DESTINATION "opencl-toolchain/lib" COMPONENT support)
  elseif(EXISTS "/opt/llvm/bin/clang")
    install(PROGRAMS /opt/llvm/bin/clang /opt/llvm/bin/llvm-link /opt/spirv-llvm-translator/bin/llvm-spirv
      DESTINATION "opencl-toolchain/bin/compiler" COMPONENT support)
    install(DIRECTORY /opt/llvm/lib/clang
      DESTINATION "opencl-toolchain/bin/lib" COMPONENT support)
  endif()
endif()

function(conformance_register_test_program target timeout)
  set(format "catch2")
  if(ARGC GREATER 2)
    set(format "${ARGV2}")
  endif()
  if(NOT TARGET "${target}")
    message(FATAL_ERROR "Unknown conformance test program: ${target}")
  endif()
  if(NOT "${timeout}" MATCHES "^[1-9][0-9]*$")
    message(FATAL_ERROR "Invalid timeout for conformance test program ${target}: ${timeout}")
  endif()
  get_target_property(output_name "${target}" OUTPUT_NAME)
  if(NOT output_name)
    set(output_name "${target}")
  endif()
  get_property(registered_names GLOBAL PROPERTY CONFORMANCE_TEST_PROGRAM_NAMES)
  if(output_name IN_LIST registered_names)
    message(FATAL_ERROR "Duplicate conformance test program name: ${output_name}")
  endif()
  set_target_properties("${target}" PROPERTIES
    RUNTIME_OUTPUT_DIRECTORY "${CMAKE_BINARY_DIR}/programs/${CONFORMANCE_BACKEND}")
  get_target_property(imported "${target}" IMPORTED)
  if(NOT imported)
    install(TARGETS "${target}" RUNTIME DESTINATION . COMPONENT architecture)
  endif()
  set_property(GLOBAL APPEND PROPERTY CONFORMANCE_TEST_PROGRAM_NAMES "${output_name}")
  set_property(GLOBAL APPEND PROPERTY CONFORMANCE_TEST_PROGRAMS
    "${output_name}\t${timeout}\t${format}")
endfunction()
if(CONFORMANCE_BUILD_UNIFIED OR TARGET conformance_unit_tests)
  add_subdirectory(unified)
  if(TARGET unified)
    list(APPEND conformance_artifact_targets unified)
  endif()
endif()

if(CONFORMANCE_BUILD_CTS AND CONFORMANCE_BACKEND MATCHES "^(opencl|sycl|levelzero|vulkan)$")
  add_subdirectory("cts/${CONFORMANCE_BACKEND}")
  list(APPEND conformance_artifact_targets conformance_cts_artifact)
endif()
if(CONFORMANCE_BUILD_MINIAPPS AND
    (CONFORMANCE_BACKEND MATCHES "^(cuda|hip|opencl|sycl|vulkan|openacc)$" OR CONFORMANCE_COMPILER STREQUAL "gcc"))
  add_subdirectory(miniapps)
  list(APPEND conformance_artifact_targets conformance_miniapps_artifact)
endif()
if(CONFORMANCE_BUILD_HECBENCH)
  add_subdirectory(hecbench)
  list(APPEND conformance_artifact_targets conformance_hecbench_artifact)
endif()
if(CONFORMANCE_INTERPRETER_PACKAGES)
  add_subdirectory(interpreters)
endif()
if(CONFORMANCE_BUILD_VENDOR AND CONFORMANCE_COMPILER STREQUAL "vendor"
    AND EXISTS "${CMAKE_CURRENT_SOURCE_DIR}/vendor/${CONFORMANCE_BACKEND}.cmake")
  add_subdirectory(vendor)
  list(APPEND conformance_artifact_targets conformance_vendor_artifact)
endif()

get_property(conformance_test_programs GLOBAL PROPERTY CONFORMANCE_TEST_PROGRAMS)
if(conformance_test_programs)
  list(JOIN conformance_test_programs "\n" conformance_test_program_manifest)
  file(GENERATE OUTPUT "${CMAKE_CURRENT_BINARY_DIR}/test-programs.txt"
    CONTENT "${conformance_test_program_manifest}\n")
endif()
# HeCBench and interpreter programs contribute only what their builds produced, so their fragments are merged at
# install time.
install(CODE "
  set(manifest \"\")
  if(EXISTS \"${CMAKE_CURRENT_BINARY_DIR}/test-programs.txt\")
    file(READ \"${CMAKE_CURRENT_BINARY_DIR}/test-programs.txt\" manifest)
  endif()
  foreach(fragment IN ITEMS hecbench interpreter)
    if(EXISTS \"\${CMAKE_INSTALL_PREFIX}/\${fragment}-test-programs.txt\")
      file(READ \"\${CMAKE_INSTALL_PREFIX}/\${fragment}-test-programs.txt\" extra)
      string(APPEND manifest \"\${extra}\")
      file(REMOVE \"\${CMAKE_INSTALL_PREFIX}/\${fragment}-test-programs.txt\")
    endif()
  endforeach()
  if(NOT manifest STREQUAL \"\")
    file(WRITE \"\${CMAKE_INSTALL_PREFIX}/test-programs.txt\" \"\${manifest}\")
  endif()
" COMPONENT architecture)

if(TARGET conformance_unit_tests)
  include("${catch2_SOURCE_DIR}/extras/Catch.cmake")
  if(NOT CMAKE_CROSSCOMPILING)
    catch_discover_tests(conformance_unit_tests
      TEST_PREFIX "unit/"
      PROPERTIES LABELS unit)
    add_custom_target(conformance-unit-tests
      COMMAND "${CMAKE_CTEST_COMMAND}" --test-dir "${CMAKE_BINARY_DIR}"
        --output-on-failure --label-regex unit
      DEPENDS conformance_unit_tests
      USES_TERMINAL VERBATIM)
  elseif(CMAKE_CROSSCOMPILING_EMULATOR)
    add_custom_target(conformance-unit-tests
      COMMAND "${CMAKE_CROSSCOMPILING_EMULATOR}" $<TARGET_FILE:conformance_unit_tests>
      DEPENDS conformance_unit_tests
      USES_TERMINAL VERBATIM)
  else()
    add_custom_target(conformance-unit-tests
      COMMAND "${CMAKE_COMMAND}" -E echo
        "conformance_unit_tests is cross-compiled for ${CMAKE_SYSTEM_NAME} and cannot run on this host; set CMAKE_CROSSCOMPILING_EMULATOR to run it under an emulator"
      COMMAND "${CMAKE_COMMAND}" -E chdir "${CMAKE_BINARY_DIR}" "$<TARGET_FILE:conformance_unit_tests>"
      DEPENDS conformance_unit_tests
      USES_TERMINAL VERBATIM)
  endif()
endif()

if(CONFORMANCE_COMPILER STREQUAL "gcc")
  execute_process(COMMAND "${CMAKE_CXX_COMPILER}" -print-file-name=libgomp.so
    OUTPUT_VARIABLE libgomp OUTPUT_STRIP_TRAILING_WHITESPACE COMMAND_ERROR_IS_FATAL ANY)
  get_filename_component(libgomp "${libgomp}" REALPATH)
  get_filename_component(libgomp_directory "${libgomp}" DIRECTORY)
  conformance_runtime_search_directory("${libgomp_directory}")
  if(CONFORMANCE_BACKEND STREQUAL "cuda")
    conformance_runtime_plugins("${libgomp_directory}/libgomp-plugin-nvptx.so*")
  else()
    conformance_runtime_plugins("${libgomp_directory}/libgomp-plugin-gcn.so*")
  endif()
endif()

set(conformance_offload_libraries)
set(conformance_offload_excludes)
if(CONFORMANCE_COMPILER STREQUAL "clang" AND (CONFORMANCE_BUILD_MINIAPPS OR CONFORMANCE_BUILD_HECBENCH))
  execute_process(COMMAND "${CMAKE_CXX_COMPILER}" -print-file-name=libomp.so
    OUTPUT_VARIABLE libomp OUTPUT_STRIP_TRAILING_WHITESPACE COMMAND_ERROR_IS_FATAL ANY)
  get_filename_component(libomp "${libomp}" REALPATH)
  get_filename_component(libomp_directory "${libomp}" DIRECTORY)
  file(GLOB conformance_offload_libraries
    "${libomp_directory}/libomp.so*" "${libomp_directory}/libomptarget*.so*" "${libomp_directory}/libLLVMOffload.so*")
  list(FILTER conformance_offload_libraries INCLUDE REGEX "\\.so(\\.[0-9]+)*$")
  foreach(library IN LISTS conformance_offload_libraries)
    get_filename_component(library "${library}" NAME)
    string(REGEX REPLACE "\\.so.*$" "" library "${library}")
    list(APPEND conformance_offload_excludes "^${library}\\.so.*")
  endforeach()
  list(REMOVE_DUPLICATES conformance_offload_excludes)
endif()

get_property(conformance_runtime_search_directories GLOBAL
  PROPERTY CONFORMANCE_RUNTIME_SEARCH_DIRECTORIES)
list(REMOVE_DUPLICATES conformance_runtime_search_directories)
get_property(conformance_runtime_plugins GLOBAL PROPERTY CONFORMANCE_RUNTIME_PLUGINS)
get_property(conformance_runtime_preferences GLOBAL PROPERTY CONFORMANCE_RUNTIME_PREFERENCES)
list(REMOVE_DUPLICATES conformance_runtime_plugins)
list(REMOVE_DUPLICATES conformance_runtime_preferences)
set(conformance_runtime_excludes "libcuda\\.so.*" "libnvidia-.*" "libze_intel_gpu\\.so.*" ${conformance_offload_excludes})

function(conformance_install_arguments variable output)
  set(arguments)
  foreach(value IN LISTS ${variable})
    string(APPEND arguments " [==[${value}]==]")
  endforeach()
  set(${output} "${arguments}" PARENT_SCOPE)
endfunction()
conformance_install_arguments(conformance_runtime_search_directories runtime_search_arguments)
conformance_install_arguments(conformance_runtime_plugins runtime_plugin_arguments)
conformance_install_arguments(conformance_runtime_preferences runtime_preference_arguments)
conformance_install_arguments(conformance_runtime_excludes runtime_exclude_arguments)
set(conformance_runtime_executable_patterns "\${runtime_input}/conformance-device${CMAKE_EXECUTABLE_SUFFIX}")
if(CONFORMANCE_BACKEND STREQUAL "levelzero")
  list(APPEND conformance_runtime_executable_patterns "\${runtime_input}/device/*")
endif()
foreach(entry IN LISTS conformance_test_programs)
  string(REGEX REPLACE "\t.*$" "" program "${entry}")
  list(APPEND conformance_runtime_executable_patterns "\${runtime_input}/${program}${CMAKE_EXECUTABLE_SUFFIX}")
endforeach()
if(CONFORMANCE_BUILD_HECBENCH)
  list(APPEND conformance_runtime_executable_patterns "\${runtime_input}/hecbench_*")
endif()
conformance_install_arguments(conformance_runtime_executable_patterns runtime_executable_arguments)
configure_file(cmake/RuntimeDependencies.cmake
  "${CMAKE_CURRENT_BINARY_DIR}/RuntimeDependencies.cmake" COPYONLY)
string(CONCAT runtime_install_code
  "include([==[${CMAKE_CURRENT_BINARY_DIR}/RuntimeDependencies.cmake]==])\n"
  "include([==[${CMAKE_CURRENT_SOURCE_DIR}/cmake/ComponentNotices.cmake]==])\n"
  "set(runtime_root \"\$ENV{DESTDIR}\${CMAKE_INSTALL_PREFIX}\")\n"
  "if(DEFINED ENV{CONFORMANCE_RUNTIME_INPUT_DIR} AND NOT \"\$ENV{CONFORMANCE_RUNTIME_INPUT_DIR}\" STREQUAL \"\")\n"
  "  set(runtime_input \"\$ENV{CONFORMANCE_RUNTIME_INPUT_DIR}\")\n"
  "else()\n"
  "  set(runtime_input \"\${runtime_root}\")\n"
  "endif()\n"
  "bundle_runtime_dependencies(\n"
  "  DESTINATION \"\${runtime_root}/lib\"\n"
  "  EXECUTABLE_PATTERNS${runtime_executable_arguments}\n"
  "  LIBRARY_PATTERNS \"\${runtime_input}/*.so*\"\n"
  "  SEARCH_DIRECTORIES${runtime_search_arguments}\n"
  "  PLUGINS${runtime_plugin_arguments}\n"
  "  PREFERENCES${runtime_preference_arguments}\n"
  "  EXCLUDE_REGEXES${runtime_exclude_arguments}\n"
  "  RESOLVED_VARIABLE bundled_runtime_libraries)\n"
  "conformance_install_component_notices(\n"
  "  LIBRARIES \${bundled_runtime_libraries}\n"
  "  DESTINATION \"\${runtime_root}/licences/runtime\"\n"
  "  MANIFEST \"\${runtime_root}/licences/runtime-libraries.tsv\")\n")
# The runtime bundler is ELF-only (patchelf, .so names); Mach-O programs carry @loader_path/lib and need only the
# OpenCL shim beside them.
if(APPLE)
  if(OpenCL_LIBRARY AND EXISTS "${OpenCL_LIBRARY}" AND NOT IS_DIRECTORY "${OpenCL_LIBRARY}")
    install(PROGRAMS "${OpenCL_LIBRARY}" DESTINATION lib COMPONENT support)
  endif()
else()
  install(CODE "${runtime_install_code}" COMPONENT support)
endif()

if(conformance_offload_libraries)
  conformance_install_arguments(conformance_offload_libraries offload_library_arguments)
  conformance_install_arguments(libomp_directory offload_search_arguments)
  string(CONCAT offload_install_code
    "include([==[${CMAKE_CURRENT_BINARY_DIR}/RuntimeDependencies.cmake]==])\n"
    "include([==[${CMAKE_CURRENT_SOURCE_DIR}/cmake/ComponentNotices.cmake]==])\n"
    "set(runtime_root \"\$ENV{DESTDIR}\${CMAKE_INSTALL_PREFIX}\")\n"
    "bundle_runtime_dependencies(\n"
    "  DESTINATION \"\${runtime_root}/lib\"\n"
    "  SEARCH_DIRECTORIES${offload_search_arguments}\n"
    "  PLUGINS${offload_library_arguments}\n"
    "  EXCLUDE_REGEXES${runtime_exclude_arguments}\n"
    "  RESOLVED_VARIABLE bundled_runtime_libraries)\n"
    "conformance_install_component_notices(\n"
    "  LIBRARIES \${bundled_runtime_libraries}\n"
    "  DESTINATION \"\${runtime_root}/licences/runtime\"\n"
    "  MANIFEST \"\${runtime_root}/licences/runtime-libraries.tsv\")\n")
  install(CODE "${offload_install_code}" COMPONENT supplement)
endif()

add_custom_target(conformance-artifact ALL)
if(conformance_artifact_targets)
  add_dependencies(conformance-artifact ${conformance_artifact_targets})
endif()
