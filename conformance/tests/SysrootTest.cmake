cmake_minimum_required(VERSION 3.25)
include("${CMAKE_CURRENT_LIST_DIR}/../cmake/Sysroot.cmake")

execute_process(COMMAND mktemp -d /tmp/conformance-sysroot-test-XXXXXX
  OUTPUT_VARIABLE directory OUTPUT_STRIP_TRAILING_WHITESPACE COMMAND_ERROR_IS_FATAL ANY)

function(fail text)
  file(REMOVE_RECURSE "${directory}")
  message(FATAL_ERROR "${text}")
endfunction()

file(MAKE_DIRECTORY "${directory}/sysroot/opt/rh/gcc-toolset-15/root/usr")

conformance_sysroot_flags(flags "${directory}/sysroot")
set(expected "--sysroot=${directory}/sysroot --gcc-toolchain=${directory}/sysroot/opt/rh/gcc-toolset-15/root/usr")
if(NOT flags STREQUAL expected)
  fail("clang sysroot flags changed: expected [${expected}], got [${flags}]")
endif()

conformance_sysroot_flags(flags "${directory}/sysroot" GCC)
if(NOT flags STREQUAL "--sysroot=${directory}/sysroot")
  fail("gcc sysroot flags changed: got [${flags}]")
endif()

conformance_sysroot_nvcc_flags(flags "${directory}/sysroot")
if(NOT flags STREQUAL "-Xcompiler=--sysroot=${directory}/sysroot")
  fail("nvcc sysroot flags changed: got [${flags}]")
endif()

file(MAKE_DIRECTORY "${directory}/plain")
conformance_sysroot_flags(flags "${directory}/plain")
if(NOT flags STREQUAL "--sysroot=${directory}/plain")
  fail("a sysroot without a gcc toolset kept the toolchain flag: got [${flags}]")
endif()

file(REMOVE_RECURSE "${directory}")
