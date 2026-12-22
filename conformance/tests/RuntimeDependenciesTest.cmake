cmake_minimum_required(VERSION 3.25)
include("${CMAKE_CURRENT_LIST_DIR}/../cmake/RuntimeDependencies.cmake")

if(NOT DEFINED CONFORMANCE_TEST_CC OR CONFORMANCE_TEST_CC STREQUAL "")
  message(FATAL_ERROR "RuntimeDependenciesTest needs -DCONFORMANCE_TEST_CC=<C compiler>")
endif()

execute_process(COMMAND mktemp -d /tmp/conformance-runtime-dependencies-XXXXXX
  OUTPUT_VARIABLE directory OUTPUT_STRIP_TRAILING_WHITESPACE COMMAND_ERROR_IS_FATAL ANY)

file(MAKE_DIRECTORY "${directory}/lib")
file(WRITE "${directory}/needed.c" "int conformance_needed(void) { return 42; }\n")
execute_process(COMMAND "${CONFORMANCE_TEST_CC}" -shared -fPIC
  "-Wl,-soname,libconformance_needed.so.1"
  -o "${directory}/lib/libconformance_needed.so.1" "${directory}/needed.c"
  COMMAND_ERROR_IS_FATAL ANY)
file(WRITE "${directory}/unused.c" "int conformance_unused(void) { return 7; }\n")
execute_process(COMMAND "${CONFORMANCE_TEST_CC}" -shared -fPIC
  "-Wl,-soname,libconformance_unused.so.1"
  -o "${directory}/lib/libconformance_unused.so.1" "${directory}/unused.c"
  COMMAND_ERROR_IS_FATAL ANY)
file(WRITE "${directory}/main.c"
  "int conformance_needed(void); int main(void) { return conformance_needed() == 42 ? 0 : 1; }\n")
execute_process(COMMAND "${CONFORMANCE_TEST_CC}" -o "${directory}/program" "${directory}/main.c"
  "${directory}/lib/libconformance_needed.so.1" COMMAND_ERROR_IS_FATAL ANY)

# rocBLAS finds its kernels and Tensile data under lib/rocblas/library, so a library's data
# directory travels with the library, without a per-program install.
file(MAKE_DIRECTORY "${directory}/lib/conformance_needed/library")
file(WRITE "${directory}/lib/conformance_needed/library/data.txt" "kernels\n")
file(MAKE_DIRECTORY "${directory}/lib/conformance_unused/library")
file(WRITE "${directory}/lib/conformance_unused/library/data.txt" "unused\n")

set(runtime_input "${directory}")
file(MAKE_DIRECTORY "${directory}/bin")
file(WRITE "${directory}/bin/patchelf" "#!/bin/sh\nexit 0\n")
file(CHMOD "${directory}/bin/patchelf" FILE_PERMISSIONS OWNER_READ OWNER_WRITE OWNER_EXECUTE)
set(ENV{PATH} "${directory}/bin:$ENV{PATH}")
bundle_runtime_dependencies(
  DESTINATION "${directory}/support/lib"
  EXECUTABLE_PATTERNS "\${runtime_input}/program"
  LIBRARY_PATTERNS ""
  SEARCH_DIRECTORIES "${directory}/lib"
  RESOLVED_VARIABLE resolved)
if(NOT EXISTS "${directory}/support/lib/libconformance_needed.so.1")
  message(FATAL_ERROR "the support closure dropped a library the executable links: ${resolved}")
endif()
if(EXISTS "${directory}/support/lib/libconformance_unused.so.1")
  message(FATAL_ERROR "the support closure bundled a library no executable needs")
endif()
if(NOT EXISTS "${directory}/support/lib/conformance_needed/library/data.txt")
  message(FATAL_ERROR "the support closure dropped the data directory of a library it bundled: ${resolved}")
endif()
if(EXISTS "${directory}/support/lib/conformance_unused")
  message(FATAL_ERROR "the support closure bundled the data directory of a library no executable needs")
endif()

file(READ "${CMAKE_CURRENT_LIST_DIR}/../CMakeLists.txt" conformance_cmake)
if(conformance_cmake MATCHES "libhiprand")
  message(FATAL_ERROR "the HIP support closure names libhiprand by hand instead of deriving it from the programs")
endif()
file(READ "${CMAKE_CURRENT_LIST_DIR}/../unified/CMakeLists.txt" unified_cmake)
if(unified_cmake MATCHES "rocblas/library")
  message(FATAL_ERROR "the HIP support closure installs rocBLAS's library data by hand instead of deriving it from the library")
endif()

file(REMOVE_RECURSE "${directory}")
