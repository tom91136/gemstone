# The SPIRV-LLVM-Translator pin, shared by the Linux container stage (artifacts/Toolchains.cmake) and the
# macOS host build (CMakeLists.txt), so both routes translate with the same source and patch.
set(conformance_spirv_llvm_translator_release 23.1.4)
set(conformance_spirv_llvm_translator_sha256 8fdf6e9f1991b883af31e7592bb535f7191a1f24438ad8b833099a0989725e86)
set(conformance_spirv_headers_commit 5c6004e758e0c80185ef2cee93ae5c10fa342a5b)
set(conformance_spirv_headers_sha256 cc1bdb9d3ecee75c00eab4e60387909d27152ec5f13ac928ee984ae952b6f70c)
set(conformance_spirv_llvm_translator_url
  "https://github.com/KhronosGroup/SPIRV-LLVM-Translator/archive/refs/tags/v${conformance_spirv_llvm_translator_release}.tar.gz")
set(conformance_spirv_headers_url
  "https://github.com/KhronosGroup/SPIRV-Headers/archive/${conformance_spirv_headers_commit}.tar.gz")
string(REGEX MATCH "^[0-9]+" conformance_spirv_llvm_translator_llvm_major
  "${conformance_spirv_llvm_translator_release}")

# Builds the pinned translator against the host's Homebrew LLVM for the macOS OpenCL route, which has no
# container. The binary is cached in the build tree under a name keyed by the pin and the host LLVM.
function(conformance_opencl_host_translator output)
  if(NOT APPLE)
    set(${output} "" PARENT_SCOPE)
    return()
  endif()
  find_program(conformance_host_clang NAMES clang HINTS /opt/homebrew/opt/llvm/bin /usr/local/opt/llvm/bin)
  if(NOT conformance_host_clang)
    message(FATAL_ERROR "OpenCL C compilation on macOS needs a clang with the SPIR-V backend")
  endif()
  get_filename_component(conformance_host_llvm_bin "${conformance_host_clang}" DIRECTORY)
  find_program(conformance_host_llvm_config NAMES llvm-config HINTS "${conformance_host_llvm_bin}")
  if(NOT conformance_host_llvm_config)
    message(FATAL_ERROR "OpenCL C compilation on macOS needs llvm-config beside ${conformance_host_clang}")
  endif()
  execute_process(COMMAND "${conformance_host_llvm_config}" --version
    OUTPUT_VARIABLE conformance_host_llvm_version OUTPUT_STRIP_TRAILING_WHITESPACE COMMAND_ERROR_IS_FATAL ANY)
  string(REGEX MATCH "^[0-9]+" conformance_host_llvm_major "${conformance_host_llvm_version}")
  if(NOT conformance_host_llvm_major STREQUAL conformance_spirv_llvm_translator_llvm_major)
    message(FATAL_ERROR
      "SPIRV-LLVM-Translator ${conformance_spirv_llvm_translator_release} targets LLVM "
      "${conformance_spirv_llvm_translator_llvm_major}, but the host LLVM is ${conformance_host_llvm_version}")
  endif()
  execute_process(COMMAND "${conformance_host_llvm_config}" --cmakedir
    OUTPUT_VARIABLE conformance_host_llvm_cmake_dir OUTPUT_STRIP_TRAILING_WHITESPACE COMMAND_ERROR_IS_FATAL ANY)
  if(NOT spirv_llvm_translator_SOURCE_DIR OR NOT spirv_headers_translator_SOURCE_DIR)
    message(FATAL_ERROR "The pinned SPIRV-LLVM-Translator sources are not populated")
  endif()
  set(build
    "${CMAKE_BINARY_DIR}/opencl-toolchain/translator-${conformance_spirv_llvm_translator_release}-${conformance_spirv_headers_commit}-llvm${conformance_host_llvm_major}")
  set(binary "${build}/tools/llvm-spirv/llvm-spirv")
  set(source "${build}/source")
  set(stamp "${build}/.source")
  if(NOT EXISTS "${stamp}")
    file(REMOVE_RECURSE "${source}")
    execute_process(COMMAND "${CMAKE_COMMAND}" -E copy_directory
      "${spirv_llvm_translator_SOURCE_DIR}" "${source}" COMMAND_ERROR_IS_FATAL ANY)
    execute_process(COMMAND patch --batch --fuzz=0 -d "${source}" -p1
      INPUT_FILE "${CMAKE_CURRENT_FUNCTION_LIST_DIR}/../patches/spirv-llvm-translator-enqueue-local-sizes.patch"
      COMMAND_ERROR_IS_FATAL ANY)
    file(WRITE "${stamp}" "patched ${conformance_spirv_llvm_translator_sha256}\n")
  endif()
  if(NOT EXISTS "${binary}")
    execute_process(COMMAND "${CMAKE_COMMAND}" -S "${source}" -B "${build}" -G Ninja
      -DCMAKE_BUILD_TYPE=Release
      "-DLLVM_DIR=${conformance_host_llvm_cmake_dir}"
      "-DLLVM_EXTERNAL_SPIRV_HEADERS_SOURCE_DIR=${spirv_headers_translator_SOURCE_DIR}"
      -DLLVM_SPIRV_INCLUDE_TESTS=OFF
      COMMAND_ERROR_IS_FATAL ANY)
    set(jobs 4)
    if(DEFINED ENV{CMAKE_BUILD_PARALLEL_LEVEL})
      set(jobs "$ENV{CMAKE_BUILD_PARALLEL_LEVEL}")
    endif()
    execute_process(COMMAND "${CMAKE_COMMAND}" --build "${build}" --target llvm-spirv --parallel "${jobs}"
      COMMAND_ERROR_IS_FATAL ANY)
  endif()
  set(${output} "${binary}" PARENT_SCOPE)
endfunction()
