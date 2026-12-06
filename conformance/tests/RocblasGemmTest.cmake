cmake_minimum_required(VERSION 3.25)
include("${CMAKE_CURRENT_LIST_DIR}/../cmake/LibraryManifest.cmake")

execute_process(COMMAND mktemp -d /tmp/conformance-rocblas-gemm-test-XXXXXX
  OUTPUT_VARIABLE directory OUTPUT_STRIP_TRAILING_WHITESPACE COMMAND_ERROR_IS_FATAL ANY)

set(manifest "${directory}/libraries.json")
gemstone_library_manifest_write(PATH "${manifest}" ARCHITECTURE gfx1013 ROCBLAS gfx1013 gfx90a)

function(expect_without_gemm architectures expected)
  gemstone_library_manifest_without_gemm("${manifest}" "${architectures}" missing)
  if(NOT missing STREQUAL expected)
    file(REMOVE_RECURSE "${directory}")
    message(FATAL_ERROR "${architectures} must lack rocBLAS GEMM only for '${expected}', got '${missing}'")
  endif()
endfunction()

expect_without_gemm(gfx1013 "")
expect_without_gemm("gfx90a:xnack-" "")
expect_without_gemm(gfx1011 gfx1011)
expect_without_gemm("gfx1013;gfx1151" gfx1151)

file(REMOVE_RECURSE "${directory}")
