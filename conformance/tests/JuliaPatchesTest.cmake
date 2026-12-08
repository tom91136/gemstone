cmake_minimum_required(VERSION 3.25)
get_filename_component(interpreters "${CMAKE_CURRENT_LIST_DIR}/../interpreters" ABSOLUTE)

execute_process(COMMAND mktemp -d /tmp/conformance-julia-patches-test-XXXXXX
  OUTPUT_VARIABLE directory OUTPUT_STRIP_TRAILING_WHITESPACE COMMAND_ERROR_IS_FATAL ANY)

function(fail text)
  file(REMOVE_RECURSE "${directory}")
  message(FATAL_ERROR "${text}")
endfunction()

file(MAKE_DIRECTORY "${directory}/project/babelstream" "${directory}/project/tests/patches")
foreach(name IN ITEMS babelstream tests)
  file(WRITE "${directory}/project/${name}/Project.toml" "")
  file(WRITE "${directory}/project/${name}/Manifest.toml" "")
endforeach()
file(WRITE "${directory}/project/tests/patches/CUDA.patch"
  "--- a/test/core/kernelabstractions.jl\n+++ b/test/core/kernelabstractions.jl\n@@ -1 +1 @@\n-before\n+after\n")

file(MAKE_DIRECTORY "${directory}/cache/julia-1.13.4/bin")
file(WRITE "${directory}/cache/julia-1.13.4/bin/julia" [=[#!/bin/sh
file="$JULIA_DEPOT_PATH/packages/CUDA/fixture/test/core/kernelabstractions.jl"
if [ ! -e "$file" ]; then
  mkdir -p "$(dirname "$file")"
  printf 'before\n' > "$file"
fi
exit 0
]=])
file(CHMOD "${directory}/cache/julia-1.13.4/bin/julia" PERMISSIONS OWNER_READ OWNER_WRITE OWNER_EXECUTE)
execute_process(
  COMMAND sh "${interpreters}/install-julia.sh" "${directory}/cache" julia-cuda 0123456789abcdef
    "${directory}/project" julia-1.13.4 0 "${interpreters}/julia/warmup-julia-cuda.jl"
  OUTPUT_QUIET ERROR_VARIABLE error RESULT_VARIABLE result)
if(NOT result EQUAL 0)
  fail("install-julia.sh failed: ${error}")
endif()

file(READ "${directory}/cache/julia-cuda-0123456789abcdef/packages/CUDA/fixture/test/core/kernelabstractions.jl" patched)
if(NOT patched STREQUAL "after\n")
  fail("install-julia.sh must apply the environment's package test patches: '${patched}'")
endif()

file(REMOVE_RECURSE "${directory}")
