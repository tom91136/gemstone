cmake_minimum_required(VERSION 3.25)
get_filename_component(interpreters "${CMAKE_CURRENT_LIST_DIR}/../interpreters" ABSOLUTE)
get_filename_component(library_manifest "${CMAKE_CURRENT_LIST_DIR}/../cmake/LibraryManifest.cmake" ABSOLUTE)
include("${library_manifest}")
if(NOT DEFINED CONFORMANCE_HIP_BUNDLE_FAMILIES OR CONFORMANCE_HIP_BUNDLE_FAMILIES STREQUAL "")
  set(CONFORMANCE_HIP_BUNDLE_FAMILIES gfx1030,gfx1100)
endif()
string(REPLACE "," ";" families "${CONFORMANCE_HIP_BUNDLE_FAMILIES}")
string(REPLACE ";" " " HIP_BUNDLE_FAMILIES "${families}")

execute_process(COMMAND mktemp -d /tmp/conformance-interpreter-shim-test-XXXXXX
  OUTPUT_VARIABLE directory OUTPUT_STRIP_TRAILING_WHITESPACE COMMAND_ERROR_IS_FATAL ANY)
get_filename_component(directory "${directory}" REALPATH)

function(fail text)
  file(REMOVE_RECURSE "${directory}")
  message(FATAL_ERROR "${text}")
endfunction()

set(PACKAGE julia-amdgpu)
set(KEY 0123456789abcdef)
set(SCRIPT julia/babelstream.jl)
set(ARGUMENTS amdgpu)
set(PROJECT babelstream)
set(JULIA 1.13.4)
file(MAKE_DIRECTORY "${directory}/base/julia-1.13.4/bin" "${directory}/native" "${directory}/other" "${directory}/vendor"
  "${directory}/manifests")
file(WRITE "${directory}/base/julia-1.13.4/bin/julia"
  "#!/bin/sh\necho \"LD_LIBRARY_PATH=\${LD_LIBRARY_PATH-}\"\nif [ -n \"\${ROCM_PATH-}\" ]; then echo \"ROCM_PATH=\$ROCM_PATH\"; for entry in \"\$ROCM_PATH\"/*; do echo \"ROCM_ENTRY=\$(basename \"\$entry\")->\$(readlink \"\$entry\")\"; done; fi\nprintf '%s\\n' \"$@\"\n")
file(CHMOD "${directory}/base/julia-1.13.4/bin/julia" PERMISSIONS OWNER_READ OWNER_WRITE OWNER_EXECUTE)

function(configure_shim manifest)
  gemstone_library_manifest_read("${manifest}")
  string(JOIN " " HIP_ROCSPARSE_CODE_OBJECTS ${gemstone_manifest_rocsparse})
  string(JOIN " " HIP_ROCBLAS_CODE_OBJECTS ${gemstone_manifest_rocblas})
  set(CONFORMANCE_INTERPRETER_RELATIVE "${directory}/base")
  configure_file("${interpreters}/shim-julia.sh.in" "${directory}/shim" @ONLY)
  file(CHMOD "${directory}/shim" PERMISSIONS OWNER_READ OWNER_WRITE OWNER_EXECUTE)
endfunction()

function(write_manifest path rocsparse rocblas)
  gemstone_library_manifest_write(PATH "${path}" ARCHITECTURE gfx1151
    ROCBLAS ${rocblas} ROCFFT gfx1151 ROCRAND gfx1151 ROCSOLVER gfx1151
    ROCSPARSE ${rocsparse})
endfunction()

function(shim_arguments preload output)
  set(library_path "")
  if(ARGC GREATER 2)
    set(library_path "${ARGV2}")
  endif()
  set(extra)
  if(ARGC GREATER 3)
    list(APPEND extra "CONFORMANCE_TARGET_ARCH=${ARGV3}")
  endif()
  execute_process(
    COMMAND "${CMAKE_COMMAND}" -E env
      "CONFORMANCE_INTERPRETER_DIRECTORY=${directory}/base"
      "LD_PRELOAD=${preload}"
      "LD_LIBRARY_PATH=${library_path}"
      ${extra}
      "${directory}/shim"
    OUTPUT_VARIABLE text RESULT_VARIABLE result ERROR_VARIABLE error)
  if(NOT result EQUAL 0)
    fail("shim failed: ${error}")
  endif()
  string(REPLACE "\n" ";" lines "${text}")
  set(${output} "${lines}" PARENT_SCOPE)
endfunction()

file(WRITE "${directory}/native/libamdhip64.so.7" "")
file(WRITE "${directory}/native/libhsa-runtime64.so.1" "")
file(WRITE "${directory}/vendor/libamdhip64.so.7" "")
file(WRITE "${directory}/vendor/librocblas.so.5" "")
file(WRITE "${directory}/vendor/librocsparse.so.1" "")

function(require_entries arguments context)
  foreach(entry IN ITEMS "libamdhip64.so.7->${directory}/native/libamdhip64.so.7" "libhsa-runtime64.so.1->${directory}/native/libhsa-runtime64.so.1"
      "librocblas.so.5->${directory}/vendor/librocblas.so.5")
    if(NOT "ROCM_ENTRY=${entry}" IN_LIST arguments)
      fail("${context} must expose ${entry} through ROCM_PATH:\n${arguments}")
    endif()
  endforeach()
  foreach(argument IN LISTS arguments)
    if(argument MATCHES "^ROCM_PATH=(.*)$" AND EXISTS "${CMAKE_MATCH_1}")
      fail("${context} must remove its ROCM_PATH directory ${CMAKE_MATCH_1}")
    endif()
  endforeach()
endfunction()

function(expect_shim manifest architecture entry expected)
  configure_shim("${manifest}")
  shim_arguments("${directory}/native/libamdhip64.so.7:${directory}/native/libhsa-runtime64.so.1"
    arguments "${directory}/vendor" "${architecture}")
  set(present OFF)
  if("${entry}" IN_LIST arguments)
    set(present ON)
  endif()
  if(NOT present STREQUAL expected)
    fail("${architecture} with ${manifest} must make ${entry} ${expected}:\n${arguments}")
  endif()
endfunction()

set(hip_entry "ROCM_ENTRY=libamdhip64.so.7->${directory}/native/libamdhip64.so.7")
set(rocblas_entry "ROCM_ENTRY=librocblas.so.5->${directory}/vendor/librocblas.so.5")
set(rocsparse_entry "ROCM_ENTRY=librocsparse.so.1->${directory}/vendor/librocsparse.so.1")

write_manifest("${directory}/manifests/with-architecture.json" "gfx1030;gfx1151" "gfx908;gfx1151")
configure_shim("${directory}/manifests/with-architecture.json")

shim_arguments("${directory}/native/libamdhip64.so.7:${directory}/native/libhsa-runtime64.so.1" arguments "${directory}/vendor")
require_entries("${arguments}" "a HIP preload")

shim_arguments("${directory}/other/libcuda.so.1:${directory}/native/libhsa-runtime64.so.1" arguments "${directory}/native:${directory}/vendor")
require_entries("${arguments}" "a HIP library on the library path")

set(julia_libraries "${directory}/base/julia-1.13.4/lib/julia")
shim_arguments("${directory}/other/libcuda.so.1" arguments "${directory}/other")
if(NOT "LD_LIBRARY_PATH=${julia_libraries}:${directory}/other" IN_LIST arguments)
  fail("the interpreter libraries must precede the library path:\n${arguments}")
endif()

shim_arguments("${directory}/other/libcuda.so.1" arguments)
if(NOT "LD_LIBRARY_PATH=${julia_libraries}" IN_LIST arguments)
  fail("an empty library path must not gain an empty entry:\n${arguments}")
endif()

shim_arguments("${directory}/other/libcuda.so.1" arguments "${directory}/other")
foreach(argument IN LISTS arguments)
  if(argument MATCHES "^ROCM_PATH=")
    fail("ROCM_PATH must stay unset without a HIP library: ${argument}")
  endif()
endforeach()

shim_arguments("${directory}/other/libcuda.so.1" arguments)
foreach(argument IN LISTS arguments)
  if(argument MATCHES "^ROCM_PATH=")
    fail("ROCM_PATH must stay unset without a HIP preload: ${argument}")
  endif()
endforeach()

expect_shim("${directory}/manifests/with-architecture.json" gfx1151 "${rocsparse_entry}" ON)
expect_shim("${directory}/manifests/with-architecture.json" gfx1151 "${rocblas_entry}" ON)
expect_shim("${directory}/manifests/with-architecture.json" gfx908 "${rocblas_entry}" ON)
expect_shim("${directory}/manifests/with-architecture.json" gfx803 "${rocblas_entry}" OFF)
expect_shim("${directory}/manifests/with-architecture.json" gfx803 "${hip_entry}" ON)

write_manifest("${directory}/manifests/without-architecture.json" "gfx1030" "gfx908")
expect_shim("${directory}/manifests/without-architecture.json" gfx1151 "${rocsparse_entry}" OFF)
expect_shim("${directory}/manifests/without-architecture.json" gfx1151 "${rocblas_entry}" OFF)
expect_shim("${directory}/manifests/without-architecture.json" gfx1151 "${hip_entry}" ON)

set(malformed "${directory}/manifests/malformed.json")
file(WRITE "${malformed}" "{\"schema\": 1, \"architecture\": \"gfx1151\", \"code_objects\": {")
set(driver "${directory}/manifests/malformed.cmake")
file(WRITE "${driver}" "include(\"${library_manifest}\")\ngemstone_library_manifest_read(\"${malformed}\")\n")
execute_process(COMMAND "${CMAKE_COMMAND}" -P "${driver}"
  RESULT_VARIABLE result OUTPUT_VARIABLE output ERROR_VARIABLE error)
if(result EQUAL 0)
  fail("a malformed manifest must stop the shim configuration:\n${output}")
endif()
if(NOT error MATCHES "malformed")
  fail("a malformed manifest must be reported as malformed:\n${error}")
endif()

write_manifest("${directory}/manifests/gfx1010.json" "gfx1010" "gfx1151")
expect_shim("${directory}/manifests/gfx1010.json" gfx1011 "${rocsparse_entry}" OFF)

write_manifest("${directory}/manifests/gfx1101.json" "gfx1101" "gfx1151")
expect_shim("${directory}/manifests/gfx1101.json" gfx1102 "${rocsparse_entry}" OFF)

write_manifest("${directory}/manifests/gfx1030.json" "gfx1030" "gfx1151")
expect_shim("${directory}/manifests/gfx1030.json" gfx1011 "${rocsparse_entry}" OFF)
expect_shim("${directory}/manifests/gfx1030.json" gfx1030 "${rocsparse_entry}" ON)
expect_shim("${directory}/manifests/gfx1030.json" gfx1036 "${rocsparse_entry}" ON)

write_manifest("${directory}/manifests/multi-bundle.json" "gfx950;gfx1030" "gfx1151")
expect_shim("${directory}/manifests/multi-bundle.json" gfx1036 "${rocsparse_entry}" ON)

write_manifest("${directory}/manifests/rocblas-bundle.json" "gfx1151" "gfx1010;gfx1013;gfx1030")
expect_shim("${directory}/manifests/rocblas-bundle.json" gfx1013 "${rocblas_entry}" ON)
expect_shim("${directory}/manifests/rocblas-bundle.json" gfx1036 "${rocblas_entry}" ON)
expect_shim("${directory}/manifests/rocblas-bundle.json" gfx1011 "${rocblas_entry}" OFF)

file(REMOVE_RECURSE "${directory}")
