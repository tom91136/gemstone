cmake_minimum_required(VERSION 3.25)

get_filename_component(conformance "${CMAKE_CURRENT_LIST_DIR}/.." ABSOLUTE)
set(prepare_script "${conformance}/interpreters/Prepare.cmake")

if(NOT EXISTS "${prepare_script}")
  message(FATAL_ERROR "Missing interpreter preparation script: ${prepare_script}")
endif()

function(fail text)
  message(FATAL_ERROR "${text}")
endfunction()

function(check_mapping programs expected)
  execute_process(
    COMMAND "${CMAKE_COMMAND}"
      "-DCONFORMANCE=${conformance}"
      "-DMODE=query"
      "-DPROGRAMS=${programs}"
      -P "${prepare_script}"
    OUTPUT_VARIABLE output
    ERROR_VARIABLE error
    RESULT_VARIABLE status
    OUTPUT_STRIP_TRAILING_WHITESPACE
  )
  if(NOT status EQUAL 0)
    fail("Query failed for programs '${programs}': ${error}")
  endif()
  set(actual "${output}")
  if(NOT actual STREQUAL expected)
    fail("Mapping mismatch for programs '${programs}': expected '${expected}', got '${actual}'")
  endif()
endfunction()

check_mapping("python_numba" "numba")
check_mapping("python_nvml" "nvml")
check_mapping("python_cupy" "cupy")
check_mapping("python_amdsmi" "amdsmi")
check_mapping("julia_babelstream_cuda" "julia-cuda")
check_mapping("julia_tests_cuda" "julia-cuda")
check_mapping("python_numba;julia_babelstream_cuda" "numba;julia-cuda")
check_mapping("julia_babelstream_amdgpu;julia_tests_amdgpu" "julia-amdgpu")
check_mapping("julia_babelstream_oneapi;julia_tests_oneapi" "julia-oneapi")
check_mapping("julia_babelstream_ka" "julia-ka")
check_mapping("other_program;native_test" "")
check_mapping("python_numba;other_program" "numba")
check_mapping("python_numba;julia_babelstream_cuda;julia_babelstream_amdgpu;julia_babelstream_oneapi" "numba;julia-cuda;julia-amdgpu;julia-oneapi")
check_mapping("python_numba;python_cupy;julia_babelstream_cuda;julia_babelstream_amdgpu;julia_babelstream_oneapi" "numba;cupy;julia-cuda;julia-amdgpu;julia-oneapi")
check_mapping("" "")

set(patch_script "${conformance}/interpreters/julia/apply-patches.sh")
execute_process(COMMAND mktemp -d /tmp/conformance-interpreter-patches-test-XXXXXX
  OUTPUT_VARIABLE directory OUTPUT_STRIP_TRAILING_WHITESPACE COMMAND_ERROR_IS_FATAL ANY)
set(depot "${directory}/depot")
set(upstream "${depot}/packages/CUDA/abcdef/test/core/kernelabstractions.jl")
file(MAKE_DIRECTORY "${depot}/packages/CUDA/abcdef/test/core" "${directory}/patches" "${directory}/empty")
file(WRITE "${upstream}" "before\n")
file(WRITE "${directory}/patches/CUDA.patch"
  "--- a/test/core/kernelabstractions.jl\n+++ b/test/core/kernelabstractions.jl\n@@ -1 +1 @@\n-before\n+after\n")

function(apply_patches depot expected context)
  execute_process(COMMAND sh "${patch_script}" "${depot}" "${directory}/patches"
    RESULT_VARIABLE result OUTPUT_VARIABLE output ERROR_VARIABLE error)
  if(expected STREQUAL "success" AND NOT result EQUAL 0)
    file(REMOVE_RECURSE "${directory}")
    fail("${context}: patching failed:\n${output}${error}")
  elseif(expected STREQUAL "failure" AND result EQUAL 0)
    file(REMOVE_RECURSE "${directory}")
    fail("${context}: patching must fail")
  endif()
endfunction()

apply_patches("${depot}" success "the first application")
file(READ "${upstream}" content)
if(NOT content STREQUAL "after\n")
  file(REMOVE_RECURSE "${directory}")
  fail("the patch was not applied: '${content}'")
endif()
apply_patches("${depot}" failure "a repeated application")
file(WRITE "${upstream}" "changed\n")
apply_patches("${depot}" failure "an upstream file that changed")
apply_patches("${directory}/empty" failure "a package that is not installed")
file(REMOVE_RECURSE "${directory}")
