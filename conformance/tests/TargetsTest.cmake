cmake_minimum_required(VERSION 3.25)
get_filename_component(artifacts "${CMAKE_CURRENT_LIST_DIR}/../artifacts" ABSOLUTE)
include("${artifacts}/Toolchains.cmake")
execute_process(COMMAND mktemp -d /tmp/conformance-targets-test-XXXXXX
  OUTPUT_VARIABLE directory OUTPUT_STRIP_TRAILING_WHITESPACE COMMAND_ERROR_IS_FATAL ANY)

set(host_architecture x86_64)
file(GLOB profile_files "${CMAKE_CURRENT_LIST_DIR}/../profiles/*.toml")
set(build_profiles complete)
foreach(file IN LISTS profile_files)
  get_filename_component(name "${file}" NAME_WLE)
  list(APPEND build_profiles "${name}")
endforeach()
foreach(target_set IN LISTS build_profiles)
  execute_process(COMMAND "${CMAKE_COMMAND}" "-DCONFORMANCE_HOST_ARCHITECTURE=${host_architecture}"
      "-DCONFORMANCE_BUILD_PROFILE=${target_set}" -P "${artifacts}/Targets.cmake"
    OUTPUT_VARIABLE routes OUTPUT_STRIP_TRAILING_WHITESPACE COMMAND_ERROR_IS_FATAL ANY)
  string(REPLACE "\n" ";" routes "${routes}")
  set(unique_routes ${routes})
  list(REMOVE_DUPLICATES unique_routes)
  if(NOT unique_routes STREQUAL routes)
    message(FATAL_ERROR "Duplicate routes in ${target_set}")
  endif()

  # Configuration only: no container builds, downloads or GPU required.
  set(build "${directory}/${target_set}")
  execute_process(COMMAND "${CMAKE_COMMAND}" -S "${artifacts}" -B "${build}" -G Ninja
    "-DCONFORMANCE_HOST_ARCHITECTURE=${host_architecture}"
    "-DCONFORMANCE_BUILD_PROFILE=${target_set}" -DROCM_VERSION=7.1.1
    OUTPUT_VARIABLE output ERROR_VARIABLE error RESULT_VARIABLE status)
  if(NOT status STREQUAL "0")
    message(FATAL_ERROR "Matrix configuration failed: ${output}\n${error}")
  endif()
  file(READ "${build}/build.ninja" graph)
  string(REGEX MATCHALL "-DHIP_ENABLE_ROCBLAS(:[A-Za-z]+)?=[^ ]*" rocblas_arguments "${graph}")
  foreach(argument IN LISTS rocblas_arguments)
    string(REGEX REPLACE "^[^=]*=" "" value "${argument}")
    if(NOT value)
      string(REGEX MATCH "[^\n]*${argument}[^\n]*" line "${graph}")
      string(REGEX MATCH "-DAMDGPU_ARCHITECTURES=[^ ]+" architecture "${line}")
      message(FATAL_ERROR "A HIP route builds its support closure without rocBLAS (${architecture}): ${argument}")
    endif()
  endforeach()
  foreach(route IN LISTS routes)
    # SASS execution loads the fatbin artifact; PTX execution has its own PTX-only artifact.
    string(REGEX REPLACE "^cuda-sass/" "cuda/" artifact_route "${route}")
    # Compiler variants have independent artifact and runtime directories.
    string(REGEX REPLACE "^([^/]+)/([^/]+)/(clang|gcc)$" "\\1/\\3/\\2" artifact_route "${artifact_route}")
    string(FIND "${graph}" "build output/${artifact_route}/artifact.toml " rule)
    if(rule EQUAL -1)
      message(FATAL_ERROR "Exported route ${route} has no matching artifact output")
    endif()
  endforeach()
  if(target_set STREQUAL "sora-framework16")
    foreach(route IN ITEMS cuda-ptx/sm_120 cuda-sass/sm_120/clang hip/gfx1150 openacc/sm_120 opencl vulkan)
      if(NOT route IN_LIST routes)
        message(FATAL_ERROR "Machine profile ${target_set} is missing ${route}")
      endif()
    endforeach()
    foreach(route IN LISTS routes)
      if(route MATCHES "sm_(35|80|89)" OR route MATCHES "gfx(803|1030)")
        message(FATAL_ERROR "Machine profile ${target_set} exports an architecture it has no target for: ${route}")
      endif()
    endforeach()
  endif()
  if(target_set STREQUAL "complete")
    foreach(route IN ITEMS cuda-ptx/sm_35 cuda-sass/sm_35 cuda-ptx/sm_120 cuda-sass/sm_120
        cuda-ptx/sm_90a cuda-sass/sm_90a cuda-sass/sm_100a cuda-sass/sm_100f cuda-sass/sm_103a cuda-sass/sm_103f
        cuda-sass/sm_120a cuda-ptx/sm_120f cuda-sass/sm_100a/clang hip/gfx90c hip/gfx1201 hsa/gfx803 hsa/gfx1201 vulkan
        openacc/sm_50 openacc/sm_70 openacc/sm_75 openacc/sm_120)
      if(NOT route IN_LIST routes)
        message(FATAL_ERROR "Complete matrix is missing ${route}")
      endif()
    endforeach()
    foreach(route IN ITEMS cuda-ptx/sm_35/clang cuda-sass/sm_120/clang cuda-ptx/sm_80/gcc hsa/gfx906/gcc hsa/gfx908/gcc hsa/gfx1103/gcc)
      if(NOT route IN_LIST routes)
        message(FATAL_ERROR "Complete matrix is missing compiler route ${route}")
      endif()
    endforeach()
    foreach(route IN ITEMS cuda-sass/sm_80/gcc cuda-ptx/sm_120/gcc cuda-ptx/sm_100f/clang cuda-sass/sm_90a/gcc
        hsa/gfx803/gcc hsa/gfx1201/gcc openacc/sm_35 openacc/sm_90a openacc/sm_120f)
      if(route IN_LIST routes)
        message(FATAL_ERROR "Unsupported compiler route exported: ${route}")
      endif()
    endforeach()
    foreach(version IN ITEMS 11.8 13.3)
      string(FIND "${graph}" "output/cuda/support-${version}/support.stamp" support)
      if(support EQUAL -1)
        message(FATAL_ERROR "Missing CUDA ${version} support bundle")
      endif()
    endforeach()
    foreach(version IN ITEMS 25.7 26.5)
      string(FIND "${graph}" "output/openacc/support-${version}/support.stamp" support)
      if(support EQUAL -1)
        message(FATAL_ERROR "Missing NVHPC ${version} support bundle")
      endif()
    endforeach()
    foreach(architecture IN ITEMS gfx906 gfx1036 gfx1201)
      if(NOT "hip/${architecture}" IN_LIST routes)
        message(FATAL_ERROR "Target ${architecture} is not a declared HIP route")
      endif()
      string(FIND "${graph}" "output/hip/support-${architecture}/support.stamp" hip_support)
      if(hip_support EQUAL -1)
        message(FATAL_ERROR "Missing HIP support bundle for ${architecture}")
      endif()
    endforeach()
    string(FIND "${graph}" "conformance-hip-gfx906" library_image)
    if(library_image EQUAL -1)
      message(FATAL_ERROR "Missing per-architecture HIP library image for gfx906")
    endif()
    string(FIND "${graph}" "output/hip/support/support.stamp" hip_shared_support)
    if(NOT hip_shared_support EQUAL -1)
      message(FATAL_ERROR "HIP libraries are built per architecture, so no shared HIP support bundle may exist")
    endif()
  endif()
endforeach()

execute_process(COMMAND "${CMAKE_COMMAND}" "-DCONFORMANCE_HOST_ARCHITECTURE=${host_architecture}"
  -DCONFORMANCE_BUILD_PROFILE=complete -DCONFORMANCE_BACKENDS=cuda,hsa
  -DCUDA_ARCHITECTURES=sm_80 -DAMDGPU_ARCHITECTURES=gfx906
  -DCONFORMANCE_COMPILERS=clang,gcc -P "${artifacts}/Targets.cmake"
  OUTPUT_VARIABLE compiler_routes COMMAND_ERROR_IS_FATAL ANY)
if(NOT compiler_routes MATCHES "cuda-ptx/sm_80/clang" OR NOT compiler_routes MATCHES "hsa/gfx906/gcc"
    OR compiler_routes MATCHES "cuda-ptx/sm_80\\n")
  message(FATAL_ERROR "Comma-separated compiler selection was not preserved: ${compiler_routes}")
endif()
execute_process(COMMAND "${CMAKE_COMMAND}" "-DCONFORMANCE_HOST_ARCHITECTURE=${host_architecture}"
  -DCONFORMANCE_BUILD_PROFILE=complete
  -DCONFORMANCE_BACKENDS=vulkan -DCONFORMANCE_COMPILERS=gcc -P "${artifacts}/Targets.cmake"
  OUTPUT_QUIET ERROR_QUIET RESULT_VARIABLE status)
if(status STREQUAL "0")
  message(FATAL_ERROR "Empty compiler/backend matrix was accepted")
endif()

foreach(backend IN ITEMS cuda hsa)
  execute_process(COMMAND "${CMAKE_COMMAND}" "-DCONFORMANCE_HOST_ARCHITECTURE=${host_architecture}"
    -DCONFORMANCE_BUILD_PROFILE=complete
    "-DCONFORMANCE_BACKENDS=${backend}" -DCONFORMANCE_COMPILERS=gcc
    -DCUDA_ARCHITECTURES=sm_89 -DAMDGPU_ARCHITECTURES=gfx1150 -P "${artifacts}/Targets.cmake"
    OUTPUT_QUIET ERROR_VARIABLE error RESULT_VARIABLE status)
  if(status STREQUAL "0" OR NOT error MATCHES "No supported backend/architecture/compiler combinations")
    message(FATAL_ERROR "Unsupported GCC ${backend} architecture was not rejected: ${error}")
  endif()
endforeach()
execute_process(COMMAND "${CMAKE_COMMAND}" "-DCONFORMANCE_HOST_ARCHITECTURE=${host_architecture}"
  -DCONFORMANCE_BUILD_PROFILE=complete
  -DCONFORMANCE_BACKENDS=cuda -DCONFORMANCE_COMPILERS=gcc -DCUDA_ARCHITECTURES=sm_80,sm_89
  -P "${artifacts}/Targets.cmake" OUTPUT_VARIABLE mixed_routes OUTPUT_STRIP_TRAILING_WHITESPACE
  COMMAND_ERROR_IS_FATAL ANY)
if(NOT mixed_routes STREQUAL "cuda-ptx/sm_80/gcc")
  message(FATAL_ERROR "GCC architecture intersection or PTX-only selection is incorrect: ${mixed_routes}")
endif()

execute_process(COMMAND "${CMAKE_COMMAND}" "-DCONFORMANCE_HOST_ARCHITECTURE=${host_architecture}"
  -DCONFORMANCE_BUILD_PROFILE=missing -P "${artifacts}/Targets.cmake"
  OUTPUT_QUIET ERROR_QUIET RESULT_VARIABLE status)
if(status STREQUAL "0")
  message(FATAL_ERROR "Unknown build profile was accepted")
endif()
foreach(architecture IN ITEMS sm_90b sm_90af sm_a)
  execute_process(COMMAND "${CMAKE_COMMAND}" "-DCONFORMANCE_HOST_ARCHITECTURE=${host_architecture}"
    -DCONFORMANCE_BUILD_PROFILE=complete -DCONFORMANCE_BACKENDS=cuda
    "-DCUDA_ARCHITECTURES=${architecture}"
    -P "${artifacts}/Targets.cmake" OUTPUT_QUIET ERROR_QUIET RESULT_VARIABLE status)
  if(status STREQUAL "0")
    message(FATAL_ERROR "Invalid CUDA architecture ${architecture} was accepted")
  endif()
endforeach()
file(REMOVE_RECURSE "${directory}")
