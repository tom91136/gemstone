cmake_minimum_required(VERSION 3.25)
get_filename_component(conformance "${CMAKE_CURRENT_LIST_DIR}/.." ABSOLUTE)
set(derive "${conformance}/artifacts/DeriveShardMemory.cmake")

execute_process(COMMAND mktemp -d /tmp/conformance-shard-memory-test-XXXXXX
  OUTPUT_VARIABLE directory OUTPUT_STRIP_TRAILING_WHITESPACE COMMAND_ERROR_IS_FATAL ANY)

function(fail text)
  file(REMOVE_RECURSE "${directory}")
  message(FATAL_ERROR "${text}")
endfunction()

function(expect_fragment haystack fragment)
  string(FIND "${haystack}" "${fragment}" found)
  if(found LESS 0)
    fail("missing '${fragment}' in:\n${haystack}")
  endif()
endfunction()

function(derive reports costs result)
  execute_process(COMMAND "${CMAKE_COMMAND}" "-DDERIVE_REPORTS=${reports}" "-DDERIVE_SHARD_COSTS=${costs}"
    -P "${derive}" RESULT_VARIABLE status OUTPUT_VARIABLE output ERROR_VARIABLE error)
  set(${result} "${status}" PARENT_SCOPE)
endfunction()

set(table "${directory}/ShardCosts.cmake")
file(WRITE "${table}" [=[
# What a route costs a CI run shard, in case seconds.
set(conformance_shard_jobs 2)
set(conformance_shard_wall_seconds 14400)

set(conformance_cost_programs python_numba julia_tests_cuda)
set(conformance_cost_python_numba 10824)
set(conformance_cost_julia_tests_cuda 30841)

set(conformance_memory_python_numba 2048)
set(conformance_memory_julia_tests_cuda 4800)

set(conformance_cost_base_cuda 1766)
]=])

set(reports "${directory}/reports")
file(MAKE_DIRECTORY "${reports}/direct/run-1" "${reports}/direct/run-2" "${reports}/seeded/run-3")
file(WRITE "${reports}/direct/run-1/junit.xml" [=[
<?xml version="1.0" encoding="UTF-8"?>
<testsuite name="conformance" tests="6" failures="0" skipped="0" time="100.000">
  <testcase name="cuda-17/julia_tests_cuda/core/sorting" classname="cuda-17" time="6935.000">
    <properties><property name="peak-memory-megabytes" value="3600"/></properties>
  </testcase>
  <testcase name="cuda-17/python_numba/cudapy/test_x.py::test_a" classname="cuda-17" time="10.000">
    <properties><property name="peak-memory-megabytes" value="2600"/></properties>
  </testcase>
  <testcase name="cuda-17/python_numba/cudapy/test_y.py::test_b" classname="cuda-17" time="1.000">
    <properties><property name="peak-memory-megabytes" value="1200"/></properties>
  </testcase>
  <testcase name="cuda-17/python_cupy/cupy_tests/test_x.py::test_d" classname="cuda-17" time="1.000">
    <properties><property name="peak-memory-megabytes" value="700"/></properties>
  </testcase>
  <testcase name="cuda-17/unified/algorithms/foo" classname="cuda-17" time="1.000"/>
  <testcase name="cuda-17/unified/algorithms/bar" classname="cuda-17" time="1.000">
    <skipped message="not run"/>
  </testcase>
  <testcase name="cuda-17/python_triton/test.py::test_e" classname="cuda-17" time="1.000">
    <properties><property name="peak-memory-megabytes" value="1500"/></properties>
  </testcase>
</testsuite>
]=])
file(WRITE "${reports}/direct/run-2/junit.xml" [=[
<?xml version="1.0" encoding="UTF-8"?>
<testsuite name="conformance" tests="1" failures="0" skipped="0" time="1.000">
  <testcase name="cuda-17/python_numba/cudapy/test_z.py::test_c" classname="cuda-17" time="1.000">
    <properties><property name="peak-memory-megabytes" value="900"/></properties>
  </testcase>
</testsuite>
]=])
file(WRITE "${reports}/seeded/run-3/junit.xml" [=[
<?xml version="1.0" encoding="UTF-8"?>
<testsuite name="conformance" tests="2" failures="0" skipped="0" time="1.000">
  <testcase name="cuda-17/julia_tests_cuda/core/sorting" classname="cuda-17" time="1.000">
    <properties><property name="peak-memory-megabytes" value="9000"/></properties>
  </testcase>
  <testcase name="cuda-17/python_torch/test_x.py::test_d" classname="cuda-17" time="1.000">
    <properties><property name="peak-memory-megabytes" value="5000"/></properties>
  </testcase>
</testsuite>
]=])

derive("${reports}" "${table}" status)
if(NOT status EQUAL 0)
  fail("DeriveShardMemory failed with ${status}")
endif()
file(READ "${table}" derived)
expect_fragment("${derived}" "set(conformance_memory_julia_tests_cuda 3600)")
expect_fragment("${derived}" "set(conformance_memory_python_numba 2600)")
expect_fragment("${derived}" "set(conformance_memory_python_cupy 700)")
expect_fragment("${derived}" "set(conformance_memory_python_triton 1500)")
expect_fragment("${derived}" "set(conformance_shard_jobs 2)")
expect_fragment("${derived}" "set(conformance_shard_wall_seconds 14400)")
expect_fragment("${derived}" "set(conformance_cost_python_numba 10824)")
expect_fragment("${derived}" "set(conformance_cost_base_cuda 1766)")
if(derived MATCHES "python_torch")
  fail("a seeded run was folded in:\n${derived}")
endif()
if(derived MATCHES "conformance_memory_unified")
  fail("a case without a memory record became an entry:\n${derived}")
endif()

set(before "${derived}")
file(MAKE_DIRECTORY "${directory}/empty")
derive("${directory}/empty" "${table}" status)
if(NOT status EQUAL 0)
  fail("DeriveShardMemory failed on an empty tree with ${status}")
endif()
file(READ "${table}" after)
if(NOT after STREQUAL before)
  fail("an empty reports tree changed the table:\n${after}")
endif()

file(REMOVE_RECURSE "${directory}")
message(STATUS "DeriveShardMemory tests passed")
