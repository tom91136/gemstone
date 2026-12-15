cmake_minimum_required(VERSION 3.25)
get_filename_component(artifacts "${CMAKE_CURRENT_LIST_DIR}/../artifacts" ABSOLUTE)

execute_process(COMMAND mktemp -d /tmp/conformance-shard-costs-test-XXXXXX
  OUTPUT_VARIABLE directory OUTPUT_STRIP_TRAILING_WHITESPACE COMMAND_ERROR_IS_FATAL ANY)

function(fail text)
  file(REMOVE_RECURSE "${directory}")
  message(FATAL_ERROR "${text}")
endfunction()

file(WRITE "${directory}/ShardCosts.cmake"
  "set(conformance_shard_jobs 2)\n"
  "set(conformance_shard_wall_seconds 12000)\n"
  "set(conformance_cost_programs python_triton_amd hecbench_fsm)\n"
  "set(conformance_cost_python_triton_amd 1)\n"
  "set(conformance_cost_hecbench_fsm 1)\n"
  "set(conformance_memory_python_triton_amd 3072)\n"
  "set(conformance_cost_base_hip 1)\n")

file(MAKE_DIRECTORY "${directory}/reports/report-amd-2/direct/run-1")
file(WRITE "${directory}/reports/report-amd-2/direct/run-1/junit.xml"
  "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
  "<testsuite name=\"conformance\" tests=\"5\" failures=\"0\" skipped=\"0\" time=\"150.000\">\n"
  "  <testcase name=\"hip-gfx90a/python_triton_amd/inventory\" classname=\"hip-gfx90a\" time=\"10.000\"/>\n"
  "  <testcase name=\"hip-gfx90a/python_triton_amd/tutorial/vector_add\" classname=\"hip-gfx90a\" time=\"20.000\"/>\n"
  "  <testcase name=\"hip-gfx90a/unified/algorithms/copy\" classname=\"hip-gfx90a\" time=\"30.000\"/>\n"
  "  <testcase name=\"hip-gfx90a/vendor_hip_examples/x\" classname=\"hip-gfx90a\" time=\"40.000\"/>\n"
  "  <testcase name=\"hip-gfx90a/hecbench_fsm/hecbench_fsm\" classname=\"hip-gfx90a\" time=\"50.000\"/>\n"
  "</testsuite>\n")
file(MAKE_DIRECTORY "${directory}/reports/report-amd-9/direct/run-2")
file(WRITE "${directory}/reports/report-amd-9/direct/run-2/junit.xml"
  "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
  "<testsuite name=\"conformance\" tests=\"4\" failures=\"0\" skipped=\"0\" time=\"100.000\">\n"
  "  <testcase name=\"hip-gfx1100/python_triton_amd/inventory\" classname=\"hip-gfx1100\" time=\"5.000\"/>\n"
  "  <testcase name=\"hip-gfx1100/python_triton_amd/tutorial/vector_add\" classname=\"hip-gfx1100\" time=\"25.000\"/>\n"
  "  <testcase name=\"hip-gfx1100/unified/algorithms/copy\" classname=\"hip-gfx1100\" time=\"35.000\"/>\n"
  "  <testcase name=\"hip-gfx1100/python_triton_amd/unit/language/test_compile_only.py::test_topk[0-topk: k must be greater than 0]\" classname=\"hip-gfx1100\" time=\"35.000\"/>\n"
  "</testsuite>\n")
file(MAKE_DIRECTORY "${directory}/reports/report-amd-3/seeded/fixed/direct/run-3")
file(WRITE "${directory}/reports/report-amd-3/seeded/fixed/direct/run-3/junit.xml"
  "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
  "<testsuite name=\"conformance\" tests=\"1\" failures=\"0\" skipped=\"0\" time=\"900.000\">\n"
  "  <testcase name=\"hip-gfx908/python_triton_amd/inventory\" classname=\"hip-gfx908\" time=\"900.000\"/>\n"
  "</testsuite>\n")

execute_process(COMMAND "${CMAKE_COMMAND}" "-DREPORTS=${directory}/reports" "-DCOSTS=${directory}/ShardCosts.cmake"
  "-DOUTPUT=${directory}/derived.cmake" -P "${artifacts}/DeriveShardCosts.cmake"
  RESULT_VARIABLE result OUTPUT_VARIABLE output ERROR_VARIABLE error)
if(NOT result EQUAL 0)
  fail("DeriveShardCosts.cmake failed: ${output}${error}")
endif()
file(READ "${directory}/derived.cmake" derived)

if(NOT derived MATCHES "set\\(conformance_cost_python_triton_amd 130\\)")
  fail("python_triton_amd is not the worst route at two jobs:\n${derived}")
endif()
if(NOT derived MATCHES "set\\(conformance_cost_hecbench_fsm 100\\)")
  fail("hecbench_fsm is not the worst route at two jobs:\n${derived}")
endif()
if(NOT derived MATCHES "set\\(conformance_cost_base_hip 140\\)")
  fail("the hip base is not the worst route's non-program cases at two jobs:\n${derived}")
endif()

if(derived MATCHES "1800")
  fail("a seeded run entered the cost table:\n${derived}")
endif()

if(NOT derived MATCHES "set\\(conformance_memory_python_triton_amd 3072\\)" OR
    NOT derived MATCHES "set\\(conformance_shard_wall_seconds 12000\\)")
  fail("the derivation dropped the entries it does not derive:\n${derived}")
endif()

file(READ "${directory}/ShardCosts.cmake" original)
string(REGEX REPLACE "set\\(conformance_cost_python_triton_amd [0-9]+\\)" "set(conformance_cost_python_triton_amd 999)" doubled "${original}")
file(WRITE "${directory}/doubled.cmake" "${doubled}")
execute_process(COMMAND "${CMAKE_COMMAND}" "-DREPORTS=${directory}/reports" "-DCOSTS=${directory}/doubled.cmake"
  "-DOUTPUT=${directory}/derived-doubled.cmake" -P "${artifacts}/DeriveShardCosts.cmake"
  RESULT_VARIABLE result OUTPUT_VARIABLE output ERROR_VARIABLE error)
if(NOT result EQUAL 0)
  fail("DeriveShardCosts.cmake failed on a higher table: ${output}${error}")
endif()
file(READ "${directory}/derived-doubled.cmake" derived_doubled)
if(NOT derived_doubled MATCHES "set\\(conformance_cost_python_triton_amd 999\\)")
  fail("a recorded worst sample was lowered:\n${derived_doubled}")
endif()

execute_process(COMMAND "${CMAKE_COMMAND}" "-DREPORTS=${directory}/empty" "-DCOSTS=${directory}/ShardCosts.cmake"
  "-DOUTPUT=${directory}/missing.cmake" -P "${artifacts}/DeriveShardCosts.cmake"
  RESULT_VARIABLE result OUTPUT_VARIABLE output ERROR_VARIABLE error)
if(result EQUAL 0)
  fail("a report directory without junit.xml was accepted")
endif()
if(NOT error MATCHES "no junit.xml")
  fail("a missing report directory does not say what is missing: ${error}")
endif()

file(REMOVE_RECURSE "${directory}")
