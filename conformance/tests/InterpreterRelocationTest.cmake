cmake_minimum_required(VERSION 3.25)
get_filename_component(interpreters "${CMAKE_CURRENT_LIST_DIR}/../interpreters" ABSOLUTE)

execute_process(COMMAND mktemp -d /tmp/conformance-interpreter-relocation-XXXXXX
  OUTPUT_VARIABLE directory OUTPUT_STRIP_TRAILING_WHITESPACE COMMAND_ERROR_IS_FATAL ANY)

function(fail text)
  file(REMOVE_RECURSE "${directory}")
  message(FATAL_ERROR "${text}")
endfunction()

set(PACKAGE numba)
set(KEY 0123456789abcdef)
set(SCRIPT python/numba_cases.py)
set(build_cache "${directory}/build/target/conformance/interpreters")
set(relative "../../../interpreters")
set(package "${directory}/package/target/conformance/artifacts/cuda-ptx/sm_89")

file(MAKE_DIRECTORY "${build_cache}/${PACKAGE}-${KEY}/bin")
file(WRITE "${build_cache}/${PACKAGE}-${KEY}/bin/python"
  "#!/bin/sh\nprintf 'python %s\\n' \"$*\"\n")
file(CHMOD "${build_cache}/${PACKAGE}-${KEY}/bin/python" PERMISSIONS OWNER_READ OWNER_WRITE OWNER_EXECUTE)

set(CONFORMANCE_INTERPRETER_DIRECTORY "${build_cache}")
set(CONFORMANCE_INTERPRETER_RELATIVE "${relative}")
configure_file("${interpreters}/shim-python.sh.in" "${directory}/shim" @ONLY)
file(CHMOD "${directory}/shim" PERMISSIONS OWNER_READ OWNER_WRITE OWNER_EXECUTE)

file(MAKE_DIRECTORY "${package}/data/interpreters/python" "${directory}/package/target/conformance/interpreters")
file(COPY "${directory}/shim" DESTINATION "${package}")
file(COPY "${build_cache}/" DESTINATION "${directory}/package/target/conformance/interpreters")
file(REMOVE_RECURSE "${directory}/build")

function(run_shim expected)
  execute_process(
    COMMAND "${CMAKE_COMMAND}" -E env --unset=CONFORMANCE_INTERPRETER_DIRECTORY
      "${package}/shim" --list
    OUTPUT_VARIABLE text RESULT_VARIABLE result ERROR_VARIABLE error)
  if(NOT result EQUAL 0)
    fail("a moved interpreter package cannot run its program: ${error}")
  endif()
  if(NOT text MATCHES "python ${expected}/data/interpreters/${SCRIPT}")
    fail("the moved shim ran the wrong program: ${text}")
  endif()
endfunction()

run_shim("${package}")

execute_process(
  COMMAND "${CMAKE_COMMAND}" -E env
    "CONFORMANCE_INTERPRETER_DIRECTORY=${directory}/package/target/conformance/interpreters"
    "${package}/shim" --list
  OUTPUT_VARIABLE text RESULT_VARIABLE result ERROR_VARIABLE error)
if(NOT result EQUAL 0)
  fail("an explicit interpreter directory was not honoured: ${error}")
endif()

file(REMOVE_RECURSE "${directory}")
