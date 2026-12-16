cmake_minimum_required(VERSION 3.25)
get_filename_component(conformance "${CMAKE_CURRENT_LIST_DIR}/.." ABSOLUTE)
set(verify_script "${conformance}/artifacts/Verify.cmake")

execute_process(COMMAND mktemp -d /tmp/conformance-verify-relocation-test-XXXXXX
  OUTPUT_VARIABLE directory OUTPUT_STRIP_TRAILING_WHITESPACE COMMAND_ERROR_IS_FATAL ANY)

function(fail text)
  file(REMOVE_RECURSE "${directory}")
  message(FATAL_ERROR "${text}")
endfunction()

set(artifact "${directory}/artifact")
file(MAKE_DIRECTORY "${artifact}")
file(WRITE "${artifact}/test-programs.txt" "python_numba\t900\tcases\t2048\n")
file(WRITE "${artifact}/python_numba" "#!/bin/sh\nbase=/build/machine/interpreters\n")
file(CHMOD "${artifact}/python_numba" FILE_PERMISSIONS OWNER_READ OWNER_WRITE OWNER_EXECUTE)

execute_process(COMMAND "${CMAKE_COMMAND}" "-DARTIFACT=${artifact}" "-DINTERPRETERS=/build/machine/interpreters"
    -P "${verify_script}"
  OUTPUT_VARIABLE output ERROR_VARIABLE error RESULT_VARIABLE status OUTPUT_STRIP_TRAILING_WHITESPACE)
if(status EQUAL 0)
  fail("relocation verify accepted an interpreter shim that names the build machine's cache: ${output}${error}")
endif()

file(WRITE "${artifact}/python_numba" "#!/bin/sh\nexit 1\n")
execute_process(COMMAND "${CMAKE_COMMAND}" "-DARTIFACT=${artifact}" -P "${verify_script}"
  OUTPUT_VARIABLE output ERROR_VARIABLE error RESULT_VARIABLE status OUTPUT_STRIP_TRAILING_WHITESPACE)
if(NOT status EQUAL 0)
  fail("relocation verify rejected an interpreter case with a memory column: ${output}${error}")
endif()
if(NOT "${output}${error}" MATCHES "Relocation verified")
  fail("relocation verify exited without verifying the artifact: ${output}${error}")
endif()

if(NOT DEFINED CONFORMANCE_TEST_CC OR CONFORMANCE_TEST_CC STREQUAL "")
  message(FATAL_ERROR "VerifyRelocationTest needs -DCONFORMANCE_TEST_CC=<C compiler>")
endif()
set(support "${directory}/support")
file(MAKE_DIRECTORY "${support}/lib")
file(WRITE "${directory}/needed.c" "int conformance_needed(void) { return 42; }\n")
execute_process(COMMAND "${CONFORMANCE_TEST_CC}" -shared -fPIC "-Wl,-soname,libconformance_needed.so.1"
  -o "${directory}/libconformance_needed.so.1" "${directory}/needed.c" COMMAND_ERROR_IS_FATAL ANY)
file(WRITE "${directory}/hecbench.c"
  "int conformance_needed(void); int main(void) { return conformance_needed() == 42 ? 0 : 1; }\n")
execute_process(COMMAND "${CONFORMANCE_TEST_CC}" -o "${artifact}/hecbench_demo" "${directory}/hecbench.c"
  "${directory}/libconformance_needed.so.1" COMMAND_ERROR_IS_FATAL ANY)
file(APPEND "${artifact}/test-programs.txt" "hecbench_demo\t600\thecbench\n")
execute_process(COMMAND "${CMAKE_COMMAND}" "-DARTIFACT=${artifact}" "-DSUPPORT=${support}" -P "${verify_script}"
  OUTPUT_VARIABLE output ERROR_VARIABLE error RESULT_VARIABLE status OUTPUT_STRIP_TRAILING_WHITESPACE)
if(status EQUAL 0)
  fail("relocation verify accepted a HeCBench program whose support closure lacks libconformance_needed.so.1: ${output}${error}")
endif()
file(COPY "${directory}/libconformance_needed.so.1" DESTINATION "${support}/lib")
execute_process(COMMAND "${CMAKE_COMMAND}" "-DARTIFACT=${artifact}" "-DSUPPORT=${support}" -P "${verify_script}"
  OUTPUT_VARIABLE output ERROR_VARIABLE error RESULT_VARIABLE status OUTPUT_STRIP_TRAILING_WHITESPACE)
if(NOT status EQUAL 0)
  fail("relocation verify rejected a HeCBench program whose support closure has every library: ${output}${error}")
endif()

file(REMOVE_RECURSE "${directory}")
