cmake_minimum_required(VERSION 3.25)

foreach(variable IN ITEMS BACKEND CONFORMANCE_OUTPUT CONFORMANCE_WORK_DIRECTORY)
  if(NOT DEFINED ${variable} OR "${${variable}}" STREQUAL "")
    message(FATAL_ERROR "${variable} is required")
  endif()
endforeach()

if(NOT DEFINED CONFORMANCE_COMPILER)
  set(CONFORMANCE_COMPILER vendor)
endif()
if(NOT DEFINED SYCL_CTS_SHARD)
  set(SYCL_CTS_SHARD "")
endif()
if(NOT DEFINED CONFORMANCE_CUDA_CODE)
  set(CONFORMANCE_CUDA_CODE fatbin)
endif()
set(artifact_code "")
if(BACKEND STREQUAL "cuda")
  set(artifact_code "${CONFORMANCE_CUDA_CODE}")
endif()
set(artifact_base "${BACKEND}")
if(artifact_code STREQUAL "ptx")
  string(APPEND artifact_base "-ptx")
endif()
if(NOT CONFORMANCE_COMPILER STREQUAL "vendor")
  string(APPEND artifact_base "/${CONFORMANCE_COMPILER}")
endif()
if(BACKEND STREQUAL "sycl" AND NOT SYCL_CTS_SHARD STREQUAL "")
  string(APPEND artifact_base "-shard-${SYCL_CTS_SHARD}")
endif()

foreach(variable IN ITEMS
    BUILD_UNIFIED BUILD_CTS BUILD_MINIAPPS HIP_ENABLE_ROCBLAS)
  if(NOT DEFINED ${variable})
    if(variable STREQUAL "BUILD_UNIFIED" AND BACKEND MATCHES "^vulkan$")
      set(${variable} OFF)
    else()
      set(${variable} ON)
    endif()
  endif()
endforeach()
if(NOT DEFINED BUILD_VENDOR)
  if(CONFORMANCE_OUTPUT STREQUAL "lint" AND BACKEND STREQUAL "hip")
    set(BUILD_VENDOR OFF)
  else()
    set(BUILD_VENDOR ON)
  endif()
endif()
if(NOT DEFINED MINIAPP_MODELS)
  set(MINIAPP_MODELS "")
endif()
if(NOT DEFINED BUILD_HECBENCH)
  if(BACKEND STREQUAL "cuda" AND CONFORMANCE_COMPILER STREQUAL "vendor"
      AND CONFORMANCE_CUDA_CODE STREQUAL "fatbin")
    set(BUILD_HECBENCH ON)
  else()
    set(BUILD_HECBENCH OFF)
  endif()
endif()
if(NOT DEFINED CONFORMANCE_SUPPORT_KEY)
  set(CONFORMANCE_SUPPORT_KEY support)
endif()
if(NOT CONFORMANCE_SUPPORT_KEY MATCHES "^[A-Za-z0-9][A-Za-z0-9._-]*$")
  message(FATAL_ERROR "Invalid conformance support key: ${CONFORMANCE_SUPPORT_KEY}")
endif()
if(NOT DEFINED CONFORMANCE_SUPPLEMENT_KEY)
  set(CONFORMANCE_SUPPLEMENT_KEY "")
endif()
if(NOT CONFORMANCE_SUPPLEMENT_KEY STREQUAL "" AND NOT CONFORMANCE_SUPPLEMENT_KEY MATCHES "^[A-Za-z0-9][A-Za-z0-9._-]*$")
  message(FATAL_ERROR "Invalid conformance supplement key: ${CONFORMANCE_SUPPLEMENT_KEY}")
endif()

# Include toolchain selection in the persistent work signature.
set(backend_cmake_arguments "-DCONFORMANCE_COMPILER=${CONFORMANCE_COMPILER}")
if(NOT "$ENV{CC}" STREQUAL "")
  list(APPEND backend_cmake_arguments "-DCMAKE_C_COMPILER=$ENV{CC}")
endif()
if(NOT "$ENV{CXX}" STREQUAL "")
  list(APPEND backend_cmake_arguments "-DCMAKE_CXX_COMPILER=$ENV{CXX}")
endif()
# Nested projects (CTS, GGML shader generator) inherit the launcher from the environment.
find_program(artifact_ccache ccache)
if(artifact_ccache AND NOT "$ENV{CCACHE_DIR}" STREQUAL "")
  foreach(language IN ITEMS C CXX CUDA HIP)
    set(ENV{CMAKE_${language}_COMPILER_LAUNCHER} "${artifact_ccache}")
    list(APPEND backend_cmake_arguments "-DCMAKE_${language}_COMPILER_LAUNCHER=${artifact_ccache}")
  endforeach()
endif()
set(sysroot_flags "")
set(sysroot_host_flags "")
set(nvcc_sysroot_flags "")
if(NOT "$ENV{CONFORMANCE_SYSROOT}" STREQUAL "")
  include("${CMAKE_CURRENT_LIST_DIR}/../cmake/Sysroot.cmake")
  conformance_sysroot_flags(sysroot_flags "$ENV{CONFORMANCE_SYSROOT}")
  conformance_sysroot_flags(sysroot_host_flags "$ENV{CONFORMANCE_SYSROOT}" GCC)
  conformance_sysroot_nvcc_flags(nvcc_sysroot_flags "$ENV{CONFORMANCE_SYSROOT}")
  if(BACKEND STREQUAL "cuda" AND CONFORMANCE_COMPILER STREQUAL "vendor")
    set(ENV{CFLAGS} "$ENV{CFLAGS} ${sysroot_host_flags}")
    set(ENV{CXXFLAGS} "$ENV{CXXFLAGS} ${sysroot_host_flags}")
  else()
    set(ENV{CFLAGS} "$ENV{CFLAGS} ${sysroot_flags}")
    set(ENV{CXXFLAGS} "$ENV{CXXFLAGS} ${sysroot_flags}")
  endif()
endif()
if(BACKEND STREQUAL "hip")
  list(APPEND backend_cmake_arguments -DCMAKE_HIP_PLATFORM=amd)
  if(sysroot_flags)
    list(APPEND backend_cmake_arguments "-DCMAKE_HIP_FLAGS=${sysroot_flags}")
    # glibc 2.28 keeps pthread out of libc
    list(APPEND backend_cmake_arguments "-DCMAKE_EXE_LINKER_FLAGS=-lpthread")
  endif()
elseif(BACKEND STREQUAL "cuda")
  list(APPEND backend_cmake_arguments "-DCONFORMANCE_CUDA_CODE=${CONFORMANCE_CUDA_CODE}")
  # nvcc 11.8 builds the CUDA sources as C++17, so the lint holds them to it
  if(CONFORMANCE_OUTPUT STREQUAL "lint")
    list(APPEND backend_cmake_arguments -DCMAKE_CUDA_STANDARD=17)
  endif()
  if(CONFORMANCE_COMPILER STREQUAL "clang")
    list(APPEND backend_cmake_arguments "-DCMAKE_CUDA_COMPILER=$ENV{CUDACXX}"
      "-DCMAKE_CUDA_FLAGS=${sysroot_flags} --cuda-path=$ENV{CUDAToolkit_ROOT} --cuda-gpu-arch=${CUDA_ARCHITECTURES} -Wno-unknown-cuda-version")
  elseif(CONFORMANCE_COMPILER STREQUAL "vendor")
    # The matrix deliberately keeps architectures nvcc deprecates. GCC 15's free-nonheap-object warns falsely on
    # aspartame's vector inlining in the CUDA host sources.
    list(APPEND backend_cmake_arguments "-DCMAKE_CUDA_HOST_COMPILER=$ENV{CUDAHOSTCXX}"
      "-DCMAKE_CUDA_FLAGS=-Wno-deprecated-gpu-targets -Xcompiler=-Wno-free-nonheap-object ${nvcc_sysroot_flags}"
      -DCMAKE_CUDA_STANDARD=17)
    # CMake's CUDA package search looks for cudart_static's librt on the host unless it knows the sysroot. The install's
    # runtime dependency scan cannot run the compiler's objdump and only reads ELF headers, so use the container's own.
    if(NOT "$ENV{CONFORMANCE_SYSROOT}" STREQUAL "")
      list(APPEND backend_cmake_arguments "-DCMAKE_SYSROOT=$ENV{CONFORMANCE_SYSROOT}"
        "-DCUDAToolkit_rt_LIBRARY=$ENV{CONFORMANCE_SYSROOT}/lib64/librt.so"
        "-DCMAKE_OBJDUMP=/usr/bin/objdump")
    endif()
  endif()
elseif(BACKEND STREQUAL "sycl")
  if(NOT SYCL_CTS_SHARD STREQUAL "")
    list(APPEND backend_cmake_arguments "-DSYCL_CTS_SHARD=${SYCL_CTS_SHARD}")
  endif()
endif()

if(BACKEND MATCHES "^(cuda|openacc)$")
  if(NOT DEFINED CUDA_ARCHITECTURES OR
      NOT CUDA_ARCHITECTURES MATCHES "^sm_[0-9]+[af]?$")
    message(FATAL_ERROR "Invalid CUDA architecture: ${CUDA_ARCHITECTURES}")
  endif()
  set(architecture "${CUDA_ARCHITECTURES}")
  string(REGEX REPLACE "^sm_" "" cuda_architecture "${architecture}")
  set(amd_architecture gfx908)
elseif(BACKEND MATCHES "^(hip|hsa)$")
  if(NOT DEFINED AMDGPU_ARCHITECTURES OR
      NOT AMDGPU_ARCHITECTURES MATCHES "^gfx[0-9a-f]+$")
    message(FATAL_ERROR "Invalid AMDGPU architecture: ${AMDGPU_ARCHITECTURES}")
  endif()
  set(architecture "${AMDGPU_ARCHITECTURES}")
  set(cuda_architecture 75)
  set(amd_architecture "${architecture}")
else()
  set(architecture "")
  set(cuda_architecture 75)
  set(amd_architecture gfx908)
endif()

if(NOT DEFINED CONFORMANCE_DEPENDENCY_CACHE)
  set(CONFORMANCE_DEPENDENCY_CACHE "")
endif()
if(NOT DEFINED CONFORMANCE_OFFLINE)
  set(CONFORMANCE_OFFLINE OFF)
endif()
if(NOT DEFINED CONFORMANCE_KEEP_WORK)
  set(CONFORMANCE_KEEP_WORK ON)
endif()
if(NOT DEFINED CONFORMANCE_INTERPRETER_DIRECTORY)
  set(CONFORMANCE_INTERPRETER_DIRECTORY "")
endif()
if(NOT DEFINED CONFORMANCE_INTERPRETER_PACKAGES)
  set(CONFORMANCE_INTERPRETER_PACKAGES "")
endif()
if(NOT DEFINED CONFORMANCE_INTERPRETER_IMAGE)
  set(CONFORMANCE_INTERPRETER_IMAGE "")
endif()
if(NOT DEFINED CONFORMANCE_HIP_BUNDLE_FAMILIES)
  set(CONFORMANCE_HIP_BUNDLE_FAMILIES "")
endif()

include("${CMAKE_CURRENT_LIST_DIR}/../cmake/ArtifactWork.cmake")
include("${CMAKE_CURRENT_LIST_DIR}/../cmake/ComponentNotices.cmake")
include("${CMAKE_CURRENT_LIST_DIR}/Floor.cmake")
include("${CMAKE_CURRENT_LIST_DIR}/../cmake/Hecbench.cmake")

hecbench_model_script_arguments(hecbench_model_arguments)
if(NOT hecbench_model_arguments STREQUAL "")
  list(APPEND backend_cmake_arguments "${hecbench_model_arguments}")
endif()

set(work "${CONFORMANCE_WORK_DIRECTORY}")
file(SHA256 "${CMAKE_CURRENT_LIST_DIR}/../dependencies.cmake" dependencies_digest)
file(SHA256 "${CMAKE_CURRENT_LIST_DIR}/../cmake/RocmLibraries.cmake" rocm_libraries_digest)
set(configuration_signature
  "${dependencies_digest}|${rocm_libraries_digest}|${BACKEND}|${CONFORMANCE_COMPILER}|${architecture}|${BUILD_UNIFIED}|${BUILD_CTS}|${BUILD_MINIAPPS}|${BUILD_HECBENCH}|${BUILD_VENDOR}|${HIP_ENABLE_ROCBLAS}|${MINIAPP_MODELS}|${cuda_architecture}|${amd_architecture}|${ROCM_VERSION}|${CONFORMANCE_SUPPORT_KEY}|${CONFORMANCE_HIP_BUNDLE_FAMILIES}|${CONFORMANCE_INTERPRETER_PACKAGES}|${sysroot_flags}|${backend_cmake_arguments}")
prepare_work_directory("${work}" "${configuration_signature}")
set(build "${work}/build")
set(ENV{HOME} "${work}/home")
file(MAKE_DIRECTORY "$ENV{HOME}")

find_program(artifact_ninja NAMES ninja REQUIRED)
set(rocm_argument)
if(BACKEND STREQUAL "hip")
  set(rocm_argument "-DROCM_VERSION=${ROCM_VERSION}")
endif()

set(CONFORMANCE_INTERPRETER_RELATIVE "")
if(NOT CONFORMANCE_INTERPRETER_DIRECTORY STREQUAL "")
  set(artifact_path "${artifact_base}")
  if(architecture)
    string(APPEND artifact_path "/${architecture}")
  endif()
  file(RELATIVE_PATH CONFORMANCE_INTERPRETER_RELATIVE "/artifacts/${artifact_path}" "/interpreters")
endif()

execute_process(
  COMMAND "${CMAKE_COMMAND}"
    -S /source/conformance
    -B "${build}"
    -G Ninja
    --log-level=WARNING
    "-DCMAKE_MAKE_PROGRAM=${artifact_ninja}"
    -DCMAKE_BUILD_TYPE=Release
    -DCONFORMANCE_BACKEND=${BACKEND}
    ${rocm_argument}
    -DCONFORMANCE_BUILD_UNIFIED=${BUILD_UNIFIED}
    -DCONFORMANCE_BUILD_CTS=${BUILD_CTS}
    -DCONFORMANCE_BUILD_MINIAPPS=${BUILD_MINIAPPS}
    -DCONFORMANCE_BUILD_HECBENCH=${BUILD_HECBENCH}
    -DCONFORMANCE_BUILD_VENDOR=${BUILD_VENDOR}
    -DCONFORMANCE_HIP_ENABLE_ROCBLAS=${HIP_ENABLE_ROCBLAS}
    "-DCONFORMANCE_MINIAPP_MODELS=${MINIAPP_MODELS}"
    -DCMAKE_CUDA_ARCHITECTURES=${cuda_architecture}
    -DCMAKE_HIP_ARCHITECTURES=${amd_architecture}
    "-DCONFORMANCE_DEPENDENCY_CACHE=${CONFORMANCE_DEPENDENCY_CACHE}"
    -DCONFORMANCE_OFFLINE=${CONFORMANCE_OFFLINE}
    "-DCONFORMANCE_INTERPRETER_DIRECTORY=${CONFORMANCE_INTERPRETER_DIRECTORY}"
    "-DCONFORMANCE_INTERPRETER_RELATIVE=${CONFORMANCE_INTERPRETER_RELATIVE}"
    "-DCONFORMANCE_INTERPRETER_PACKAGES=${CONFORMANCE_INTERPRETER_PACKAGES}"
    "-DCONFORMANCE_INTERPRETER_IMAGE=${CONFORMANCE_INTERPRETER_IMAGE}"
    "-DCONFORMANCE_HIP_BUNDLE_FAMILIES=${CONFORMANCE_HIP_BUNDLE_FAMILIES}"
    -DBUILD_TESTING=OFF
    -DCMAKE_EXPORT_COMPILE_COMMANDS=ON
    ${backend_cmake_arguments}
  COMMAND_ERROR_IS_FATAL ANY)

if(CONFORMANCE_OUTPUT STREQUAL "lint")
  find_program(run_clang_tidy NAMES run-clang-tidy-${CLANG_TIDY_VERSION} run-clang-tidy REQUIRED)
  find_program(clang_tidy NAMES clang-tidy-${CLANG_TIDY_VERSION} clang-tidy REQUIRED)
  # run-clang-tidy cannot forward clang-tidy flags; the wrapper enables the query-based checks in .clang-tidy.
  file(WRITE "${work}/clang-tidy" "#!/bin/sh\nexec \"${clang_tidy}\" --experimental-custom-checks \"$@\"\n")
  file(CHMOD "${work}/clang-tidy" PERMISSIONS OWNER_READ OWNER_WRITE OWNER_EXECUTE)
  execute_process(COMMAND "${artifact_ninja}" -C "${build}" -t targets all
    OUTPUT_VARIABLE targets COMMAND_ERROR_IS_FATAL ANY)
  string(REGEX MATCHALL "[^\n]+\\.hpp: CUSTOM_COMMAND" generated "${targets}")
  list(TRANSFORM generated REPLACE ": CUSTOM_COMMAND$" "")
  if(generated)
    execute_process(COMMAND "${CMAKE_COMMAND}" --build "${build}" --target ${generated}
      COMMAND_ERROR_IS_FATAL ANY)
  endif()
  # Template-heavy translation units take several GiB each, so memory bounds parallelism before cores do.
  cmake_host_system_information(RESULT cores QUERY NUMBER_OF_LOGICAL_CORES)
  cmake_host_system_information(RESULT memory QUERY AVAILABLE_PHYSICAL_MEMORY)
  math(EXPR tidy_jobs "${memory} / 4096")
  if(tidy_jobs GREATER cores)
    set(tidy_jobs ${cores})
  elseif(tidy_jobs LESS 1)
    set(tidy_jobs 1)
  endif()
  # Each side of an offload source sees different preprocessor branches, and CUDA and HIP default to opposite sides.
  set(errors)
  set(failed FALSE)
  foreach(pass IN ITEMS "-extra-arg=-w;^/source/conformance/(unified/.*|src/device_[a-z_]+)\\.(c|cc|cpp|cxx)$"
      "-extra-arg=-w;-extra-arg=--offload-device-only;^/source/conformance/unified/.*\\.(cu|hip)$"
      "-extra-arg=-w;-extra-arg=--offload-host-only;^/source/conformance/unified/.*\\.(cu|hip)$")
    list(GET pass -1 scope)
    message(STATUS "clang-tidy ${artifact_base} with ${tidy_jobs} jobs: ${scope}")
    execute_process(
      COMMAND "${run_clang_tidy}" -quiet -hide-progress -j ${tidy_jobs} "-clang-tidy-binary=${work}/clang-tidy" -p "${build}" ${pass}
      WORKING_DIRECTORY /source/conformance
      OUTPUT_VARIABLE output ERROR_VARIABLE output RESULT_VARIABLE status)
    if(NOT status EQUAL 0)
      set(failed TRUE)
      string(REGEX MATCHALL "[^\n]*: error: [^\n]*" pass_errors "${output}")
      if(NOT pass_errors)
        message("${output}")
      endif()
      list(APPEND errors ${pass_errors})
    endif()
  endforeach()
  list(REMOVE_DUPLICATES errors)
  list(SORT errors)
  list(TRANSFORM errors REPLACE "^/source/" "")
  list(JOIN errors "\n" errors)
  if(failed)
    message("${errors}")
    message(FATAL_ERROR "clang-tidy rejected the ${artifact_base} unified sources")
  endif()
  return()
endif()

execute_process(
  COMMAND "${CMAKE_COMMAND}" --build "${build}"
    --target conformance-artifact
  COMMAND_ERROR_IS_FATAL ANY)

function(write_metadata destination support glibc glibcxx)
  set(supplements "")
  if(NOT CONFORMANCE_SUPPLEMENT_KEY STREQUAL "")
    set(supplements "\"${CONFORMANCE_SUPPLEMENT_KEY}\"")
  endif()
  file(WRITE "${destination}/artifact.toml"
    "backend = \"${BACKEND}\"\n"
    "compiler = \"${CONFORMANCE_COMPILER}\"\n"
    "architecture = \"${architecture}\"\n"
    "code = \"${artifact_code}\"\n"
    "support = \"${support}\"\n"
    "supplements = [${supplements}]\n"
    "glibc = \"${glibc}\"\n"
    "glibcxx = \"${glibcxx}\"\n")
endfunction()

find_program(READELF readelf REQUIRED)
find_program(patchelf patchelf REQUIRED)
function(set_program_rpath root rpath)
  set(programs "${root}/conformance-device")
  if(EXISTS "${root}/test-programs.txt")
    file(STRINGS "${root}/test-programs.txt" entries)
    foreach(entry IN LISTS entries)
      string(REGEX REPLACE "\t.*$" "" program "${entry}")
      list(APPEND programs "${root}/${program}")
    endforeach()
  endif()
  foreach(program IN LISTS programs)
    file(READ "${program}" magic LIMIT 4 HEX)
    string(TOLOWER "${magic}" magic)
    if(NOT magic STREQUAL "7f454c46")
      continue()
    endif()
    execute_process(COMMAND "${patchelf}" --set-rpath "${rpath}" "${program}"
      COMMAND_ERROR_IS_FATAL ANY)
  endforeach()
  if(BACKEND STREQUAL "levelzero")
    file(GLOB helpers LIST_DIRECTORIES FALSE "${root}/device/*")
    foreach(helper IN LISTS helpers)
      execute_process(COMMAND "${patchelf}" --set-rpath "$ORIGIN/../lib" "${helper}"
        COMMAND_ERROR_IS_FATAL ANY)
    endforeach()
  endif()
endfunction()

if(architecture)
  if(NOT CONFORMANCE_OUTPUT MATCHES "^(both|overlay)$")
    message(FATAL_ERROR
      "Invalid architecture artifact output: ${CONFORMANCE_OUTPUT}")
  endif()
  set(overlay "/output/${artifact_base}/${architecture}")
  set(support "/output/${BACKEND}/${CONFORMANCE_SUPPORT_KEY}")
  file(REMOVE_RECURSE "${overlay}")
  execute_process(
    COMMAND "${CMAKE_COMMAND}" --install "${build}"
      --component architecture --prefix "${overlay}" --strip
    COMMAND_ERROR_IS_FATAL ANY)
  conformance_floor("${overlay}" "$ENV{CONFORMANCE_SYSROOT}" glibc glibcxx)
  write_metadata("${overlay}" "${CONFORMANCE_SUPPORT_KEY}" "${glibc}" "${glibcxx}")
  file(RELATIVE_PATH support_relative "${overlay}" "${support}")
  set(rpath "$ORIGIN/${support_relative}/lib")
  set(supplement "")
  if(NOT CONFORMANCE_SUPPLEMENT_KEY STREQUAL "")
    set(supplement "/output/${BACKEND}/${CONFORMANCE_SUPPLEMENT_KEY}")
    file(RELATIVE_PATH supplement_relative "${overlay}" "${supplement}")
    string(APPEND rpath ":$ORIGIN/${supplement_relative}/lib")
  endif()
  set_program_rpath("${overlay}" "${rpath}")
  if(CONFORMANCE_OUTPUT STREQUAL "both")
    file(REMOVE_RECURSE "${support}")
    execute_process(
      COMMAND "${CMAKE_COMMAND}" -E env "CONFORMANCE_RUNTIME_INPUT_DIR=${overlay}"
        "${CMAKE_COMMAND}" --install "${build}"
        --component support --prefix "${support}" --strip
      COMMAND_ERROR_IS_FATAL ANY)
    file(WRITE "${support}/support.stamp" "Runtime closure for ${BACKEND}\n")
  endif()
  if(CONFORMANCE_SUPPLEMENT_OUTPUT STREQUAL "both")
    file(REMOVE_RECURSE "${supplement}")
    execute_process(
      COMMAND "${CMAKE_COMMAND}" -E env "CONFORMANCE_RUNTIME_INPUT_DIR=${overlay}"
        "${CMAKE_COMMAND}" --install "${build}"
        --component supplement --prefix "${supplement}" --strip
      COMMAND_ERROR_IS_FATAL ANY)
    file(WRITE "${supplement}/support.stamp" "Runtime closure supplement for ${BACKEND}\n")
  endif()
  conformance_verify_component_notices("${support}")
  if(supplement)
    conformance_verify_component_notices("${supplement}")
  endif()
  execute_process(
    COMMAND "${CMAKE_COMMAND}" -DARTIFACT=${overlay} -DSUPPORT=${support} -DSUPPLEMENT=${supplement}
      -DINTERPRETERS=${CONFORMANCE_INTERPRETER_DIRECTORY}
      -P /source/conformance/artifacts/Verify.cmake
    COMMAND_ERROR_IS_FATAL ANY)
else()
  if(NOT CONFORMANCE_OUTPUT STREQUAL "artifact")
    message(FATAL_ERROR "Invalid generic artifact output: ${CONFORMANCE_OUTPUT}")
  endif()
  set(artifact "/output/${artifact_base}")
  file(REMOVE_RECURSE "${artifact}")
  execute_process(
    COMMAND "${CMAKE_COMMAND}" --install "${build}"
      --component architecture --prefix "${artifact}" --strip
    COMMAND_ERROR_IS_FATAL ANY)
  conformance_floor("${artifact}" "$ENV{CONFORMANCE_SYSROOT}" glibc glibcxx)
  execute_process(
    COMMAND "${CMAKE_COMMAND}" -E env "CONFORMANCE_RUNTIME_INPUT_DIR=${artifact}"
      "${CMAKE_COMMAND}" --install "${build}"
      --component support --prefix "${artifact}" --strip
    COMMAND_ERROR_IS_FATAL ANY)
  write_metadata("${artifact}" "" "${glibc}" "${glibcxx}")
  set_program_rpath("${artifact}" "$ORIGIN/lib")
  conformance_verify_component_notices("${artifact}")
  execute_process(
    COMMAND "${CMAKE_COMMAND}" -DARTIFACT=${artifact}
      -DINTERPRETERS=${CONFORMANCE_INTERPRETER_DIRECTORY}
      -P /source/conformance/artifacts/Verify.cmake
    COMMAND_ERROR_IS_FATAL ANY)
endif()

if(NOT CONFORMANCE_KEEP_WORK)
  file(REMOVE_RECURSE "${build}" "$ENV{HOME}")
endif()
