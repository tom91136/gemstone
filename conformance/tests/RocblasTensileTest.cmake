cmake_minimum_required(VERSION 3.25)
get_filename_component(initial_cache "${CMAKE_CURRENT_LIST_DIR}/../cmake/RocblasTensileInitialCache.cmake" ABSOLUTE)

execute_process(COMMAND mktemp -d /tmp/conformance-rocblas-tensile-test-XXXXXX
  OUTPUT_VARIABLE directory OUTPUT_STRIP_TRAILING_WHITESPACE COMMAND_ERROR_IS_FATAL ANY)

file(WRITE "${directory}/tensile/Tensile/Source/cmake/TensileSupportedArchitectures.cmake" [=[
function(tensile_get_supported_architectures output)
  set(${output} gfx1010 gfx9999 PARENT_SCOPE)
endfunction()
]=])
file(WRITE "${directory}/project/CMakeLists.txt" [=[
cmake_minimum_required(VERSION 3.25)
project(probe NONE)
file(WRITE "${PROJECT_BINARY_DIR}/tensile.txt" "${BUILD_WITH_TENSILE}")
]=])

function(check_tensile name targets expected)
  execute_process(COMMAND "${CMAKE_COMMAND}" -S "${directory}/project" -B "${directory}/${name}"
      "-DCONFORMANCE_TENSILE_SOURCE=${directory}/tensile" "-DGPU_TARGETS=${targets}" -C "${initial_cache}"
    RESULT_VARIABLE result OUTPUT_VARIABLE output ERROR_VARIABLE error)
  if(result EQUAL 0)
    file(READ "${directory}/${name}/tensile.txt" actual)
  endif()
  if(NOT result EQUAL 0 OR NOT actual STREQUAL expected)
    file(REMOVE_RECURSE "${directory}")
    message(FATAL_ERROR "${targets} must configure with BUILD_WITH_TENSILE=${expected}:\n${actual}\n${error}")
  endif()
endfunction()

check_tensile(supported gfx9999 ON)
check_tensile(unsupported gfx1013 OFF)
check_tensile(mixed "gfx1010;gfx1013" OFF)

file(REMOVE_RECURSE "${directory}")
