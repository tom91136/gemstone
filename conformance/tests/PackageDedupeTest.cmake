cmake_minimum_required(VERSION 3.25)

get_filename_component(package "${CMAKE_CURRENT_LIST_DIR}/../artifacts/Package.cmake" ABSOLUTE)
set(work "${CMAKE_CURRENT_BINARY_DIR}/package-dedupe")
set(artifacts "${work}/target/conformance/artifacts")
file(REMOVE_RECURSE "${work}")
file(MAKE_DIRECTORY "${artifacts}/hip/support/lib" "${artifacts}/hip/route/lib")

function(fail text)
  message(FATAL_ERROR "${text}")
endfunction()

file(WRITE "${artifacts}/hip/support/lib/shared.bin" "the same bytes in two closures\n")
file(WRITE "${artifacts}/hip/route/lib/shared.bin" "the same bytes in two closures\n")
file(WRITE "${artifacts}/hip/support/lib/left.bin" "AAAA")
file(WRITE "${artifacts}/hip/route/lib/right.bin" "BBBB")
file(WRITE "${artifacts}/hip/route/lib/unique.bin" "unique")

execute_process(
  COMMAND "${CMAKE_COMMAND}" -DMODE=shard -DSHARD=test "-DEXCLUDED=" "-DOWNED=hip/support" -P "${package}"
  WORKING_DIRECTORY "${work}" COMMAND_ERROR_IS_FATAL ANY)
execute_process(
  COMMAND "${CMAKE_COMMAND}" -DMODE=full -P "${package}"
  WORKING_DIRECTORY "${work}" COMMAND_ERROR_IS_FATAL ANY)

set(archive "${work}/target/ci/conformance.tar.zst")
if(NOT EXISTS "${archive}")
  fail("the package left no ${archive}")
endif()
execute_process(
  COMMAND zstd -dc --long=31 "${archive}"
  COMMAND tar -tv
  OUTPUT_VARIABLE listing ERROR_VARIABLE error COMMAND_ERROR_IS_FATAL ANY)
string(REGEX MATCHALL "link to [^\n]*" links "${listing}")
set(linked)
foreach(link IN LISTS links)
  string(REGEX REPLACE "^link to .*/" "" name "${link}")
  list(APPEND linked "${name}")
endforeach()
if(NOT "shared.bin" IN_LIST linked)
  fail("identical files were packed twice instead of linked:\n${listing}")
endif()
if("left.bin" IN_LIST linked OR "right.bin" IN_LIST linked)
  fail("files of equal size but different content were linked:\n${listing}")
endif()

file(MAKE_DIRECTORY "${work}/unpacked")
execute_process(
  COMMAND zstd -dc --long=31 "${archive}"
  COMMAND tar -xf - -C "${work}/unpacked"
  COMMAND_ERROR_IS_FATAL ANY)
file(READ "${work}/unpacked/target/conformance/artifacts/hip/support/lib/shared.bin" support_shared)
file(READ "${work}/unpacked/target/conformance/artifacts/hip/route/lib/shared.bin" route_shared)
if(NOT support_shared STREQUAL "the same bytes in two closures\n" OR NOT route_shared STREQUAL support_shared)
  fail("a linked file did not unpack with its original content")
endif()
file(READ "${work}/unpacked/target/conformance/artifacts/hip/support/lib/left.bin" left)
file(READ "${work}/unpacked/target/conformance/artifacts/hip/route/lib/right.bin" right)
if(NOT left STREQUAL "AAAA" OR NOT right STREQUAL "BBBB")
  fail("an unlinked file did not keep its own content")
endif()

file(REMOVE_RECURSE "${work}")
