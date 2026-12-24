include("${CMAKE_CURRENT_LIST_DIR}/../cmake/Hecbench.cmake")

hecbench_route_model("${CONFORMANCE_BACKEND}" "${CONFORMANCE_COMPILER}" route_model)
set(CONFORMANCE_HECBENCH_MODEL "${route_model}" CACHE STRING
  "HeCBench model this artifact builds (cuda, hip, sycl or omp)")
set_property(CACHE CONFORMANCE_HECBENCH_MODEL PROPERTY STRINGS ${hecbench_models})
if(NOT CONFORMANCE_HECBENCH_MODEL IN_LIST hecbench_models)
  message(FATAL_ERROR
    "HeCBench has no model for this route (backend ${CONFORMANCE_BACKEND}, compiler ${CONFORMANCE_COMPILER});"
    " set CONFORMANCE_HECBENCH_MODEL to one of ${hecbench_models}")
endif()
set(hecbench_model "${CONFORMANCE_HECBENCH_MODEL}")
if(hecbench_model STREQUAL "cuda")
  set(hecbench_architecture "${conformance_cuda_architecture}")
elseif(hecbench_model STREQUAL "hip")
  list(GET CMAKE_HIP_ARCHITECTURES 0 hecbench_architecture)
else()
  set(hecbench_architecture "host")
endif()

# CMake only exposes the CUDA compiler's feature table in the directory that enabled CUDA.
if(hecbench_model STREQUAL "cuda")
  enable_language(CUDA)
endif()

FetchContent_MakeAvailable(hecbench)
set(source "${hecbench_SOURCE_DIR}")
set(staging "${CMAKE_CURRENT_BINARY_DIR}/source")
stage_source("${source}" "${staging}")

# Bounded workload: three compress iterations and a 2,000,001-element largest size keep a case within the 300 s
# bounded budget under two execution workers. The verification still samples the output at every size.
patch_exact("${staging}/src/bitpacking-cuda/kernels.cu"
  "for (int n = 0; n < 1000; n++)"
  "for (int n = 0; n < 3; n++)")
patch_exact("${staging}/src/bitpacking-cuda/main.cu"
  "100000001"
  "2000001")

# Bounded workload: NUM 256 at tolerance 1e-3 (82 iterations; 1e-4 needs 733 and took 364.7 s on emulated sm_60 beside
# other cases, over the 300 s budget; the default NUM 1024 at 1e-6 needs 27,250 iterations and its serial CPU reference
# exceeds 15 minutes).
patch_exact("${staging}/src/laplace-cuda/kernels.h"
  "#define NUM 1024"
  "#define NUM 256")
patch_exact("${staging}/src/laplace-cuda/main.cu"
  "Real tol = 1.e-6;"
  "Real tol = 1.e-3;")

# Bounded workload: the kernel repeat count is a compile-time constant; one launch of 1024 blocks takes about a minute.
patch_exact("${staging}/src/fsm-cuda/parameters.h"
  "#define REPEAT  10"
  "#define REPEAT  1")

hecbench_dvc_entries("${source}" dvc_entries)
hecbench_licence_classification("${source}" licence_rows)
file(WRITE "${CMAKE_CURRENT_BINARY_DIR}/hecbench-licences.csv" "benchmark,licence,class,files\n")
file(WRITE "${CMAKE_CURRENT_BINARY_DIR}/hecbench-excluded.txt" "benchmark,licence,class\n")
set(candidates)
foreach(row IN LISTS licence_rows)
  string(REPLACE "|" ";" fields "${row}")
  list(GET fields 0 name)
  list(GET fields 1 licence)
  list(GET fields 2 class)
  list(GET fields 3 files)
  file(APPEND "${CMAKE_CURRENT_BINARY_DIR}/hecbench-licences.csv" "${name},${licence},${class},${files}\n")
  if(NOT (class STREQUAL "permissive" OR class STREQUAL "copyleft"))
    file(APPEND "${CMAKE_CURRENT_BINARY_DIR}/hecbench-excluded.txt" "${name},${licence},${class}\n")
    continue()
  endif()
  if(EXISTS "${staging}/src/${name}-${hecbench_model}/CMakeLists.txt")
    list(APPEND candidates "${name}")
  endif()
endforeach()

find_program(CONFORMANCE_HECBENCH_FORTRAN NAMES gfortran flang nvfortran)
set(selected)
set(prerequisite_failures)
foreach(name IN LISTS candidates)
  file(READ "${staging}/src/${name}-${hecbench_model}/CMakeLists.txt" project)
  if(hecbench_model STREQUAL "cuda")
    hecbench_unsupported_cuda_features("${project}" unsupported_features)
    if(unsupported_features)
      list(JOIN unsupported_features ", " feature_list)
      list(APPEND prerequisite_failures
        "${name}|requires ${feature_list}, which CUDA ${CMAKE_CUDA_COMPILER_VERSION} does not provide")
      # HeCBench adds every *-cuda directory it finds, so hide it from the nested configure.
      file(REMOVE "${staging}/src/${name}-cuda/CMakeLists.txt")
      continue()
    endif()
  endif()
  if(project MATCHES "enable_language\\(Fortran\\)" AND NOT CONFORMANCE_HECBENCH_FORTRAN)
    list(APPEND prerequisite_failures "${name}|no Fortran compiler in the ${hecbench_model} toolchain")
  else()
    list(APPEND selected "${name}")
  endif()
endforeach()
set(CONFORMANCE_HECBENCH_PROGRAMS "" CACHE STRING "HeCBench programs to build for this model, ';' separated (empty for all)")
hecbench_filter_programs("${selected}" "${CONFORMANCE_HECBENCH_PROGRAMS}" selected)
if(NOT CONFORMANCE_HECBENCH_FORTRAN)
  # HeCBench adds every model's directory whatever is enabled, and a benchmark whose
  # archive is unpacked enables Fortran; without a compiler that fails the configure.
  file(GLOB fortran_projects "${staging}/src/*/CMakeLists.txt")
  foreach(fortran_project IN LISTS fortran_projects)
    file(READ "${fortran_project}" content)
    if(content MATCHES "enable_language\\(Fortran\\)")
      file(REMOVE "${fortran_project}")
    endif()
  endforeach()
endif()

# HeCBench keeps runtime data in DVC archives, and a benchmark often opens data owned by
# another model's directory (urng-cuda runs on ../urng-sycl/URNG_Input.bmp) or an archive no
# CMakeLists unpacks at all. Stage every archive and unpack them all, as a configure with
# every model enabled does, so the run targets' relative paths resolve.
foreach(entry IN LISTS dvc_entries)
  string(REPLACE "|" ";" fields "${entry}")
  list(GET fields 0 md5)
  list(GET fields 2 relative)
  get_filename_component(filename "${relative}" NAME)
  get_filename_component(parent "${relative}" DIRECTORY)
  file(MAKE_DIRECTORY "${staging}/${parent}")
  file(COPY_FILE "${DEPENDENCY_CACHE}/hecbench_dvc_${md5}/${filename}"
    "${staging}/${relative}" ONLY_IF_DIFFERENT)
endforeach()
include("${CMAKE_CURRENT_LIST_DIR}/datasets.cmake")
foreach(entry IN LISTS hecbench_datasets)
  string(REPLACE "|" ";" fields "${entry}")
  list(GET fields 0 name)
  list(GET fields 4 filename)
  list(GET fields 5 destinations)
  string(REPLACE "," ";" destinations "${destinations}")
  foreach(destination IN LISTS destinations)
    get_filename_component(parent "${destination}" DIRECTORY)
    file(MAKE_DIRECTORY "${staging}/${parent}")
    file(COPY_FILE "${DEPENDENCY_CACHE}/hecbench_data_${name}/${filename}"
      "${staging}/${destination}" ONLY_IF_DIFFERENT)
  endforeach()
endforeach()
hecbench_unpack_data("${staging}")

set(target_lines)
foreach(name IN LISTS selected)
  hecbench_program_name("${hecbench_model}" "${name}" program_name)
  list(APPEND target_lines "${name}|${name}-${hecbench_model}|${program_name}|${hecbench_model}")
endforeach()
list(JOIN target_lines "\n" target_text)
file(WRITE "${CMAKE_CURRENT_BINARY_DIR}/targets.txt" "${target_text}\n")
list(JOIN prerequisite_failures "\n" prerequisite_text)
file(WRITE "${CMAKE_CURRENT_BINARY_DIR}/prerequisites.txt" "${prerequisite_text}\n")

set(CONFORMANCE_HECBENCH_JOBS 8 CACHE STRING "Concurrent HeCBench compiler jobs")
hecbench_model_script_arguments(hecbench_script_arguments)
if(CMAKE_CXX_COMPILER_ID STREQUAL "GNU")
  set(hecbench_host_compiler_gcc ON)
else()
  set(hecbench_host_compiler_gcc OFF)
endif()
add_custom_target(conformance_hecbench_artifact
  COMMAND "${CMAKE_COMMAND}"
    "-DSOURCE=${staging}"
    "-DBUILD=${CMAKE_CURRENT_BINARY_DIR}/build"
    "-DDATA=${CMAKE_CURRENT_BINARY_DIR}/hecbench-data"
    "-DTARGETS=${CMAKE_CURRENT_BINARY_DIR}/targets.txt"
    "-DPREREQUISITES=${CMAKE_CURRENT_BINARY_DIR}/prerequisites.txt"
    "-DPROGRAMS=${CMAKE_CURRENT_BINARY_DIR}/hecbench-programs.txt"
    "-DBUILT=${CMAKE_CURRENT_BINARY_DIR}/built.txt"
    "-DFAILURES=${CMAKE_CURRENT_BINARY_DIR}/hecbench-build-failures.txt"
    "-DCXXOPTS=${DEPENDENCY_CACHE}/cxxopts"
    "-DFMT=${DEPENDENCY_CACHE}/hecbench_fmt"
    "-DMODEL=${hecbench_model}"
    "-DARCH=${hecbench_architecture}"
    "-DJOBS=${CONFORMANCE_HECBENCH_JOBS}"
    "-DTIMEOUT=${CONFORMANCE_TIMEOUT_HECBENCH}"
    "-DCONFORMANCE_HECBENCH_HOST_COMPILER_GCC=${hecbench_host_compiler_gcc}"
    ${hecbench_script_arguments}
    -P "${CMAKE_CURRENT_LIST_DIR}/Build.cmake"
  COMMENT "Building HeCBench ${hecbench_model} benchmarks"
  VERBATIM)

file(MAKE_DIRECTORY "${CMAKE_CURRENT_BINARY_DIR}/hecbench-data/tree")
install(DIRECTORY "${CMAKE_CURRENT_BINARY_DIR}/hecbench-data/tree/"
  DESTINATION data/hecbench/tree COMPONENT support)
install(FILES "${CMAKE_CURRENT_BINARY_DIR}/hecbench-data/hecbench-arguments.json"
  "${CMAKE_CURRENT_BINARY_DIR}/hecbench-data/hecbench-directories.json"
  "${CMAKE_CURRENT_BINARY_DIR}/hecbench-data/hecbench-program-suffix.txt"
  "${CMAKE_CURRENT_BINARY_DIR}/hecbench-data/hecbench-missing-data.txt"
  "${CMAKE_CURRENT_BINARY_DIR}/hecbench-data/hecbench-unparsed-runs.txt"
  "${CMAKE_CURRENT_BINARY_DIR}/hecbench-data/hecbench-environment.txt"
  DESTINATION data/hecbench COMPONENT support)
install(FILES "${CMAKE_CURRENT_BINARY_DIR}/hecbench-licences.csv"
  "${CMAKE_CURRENT_BINARY_DIR}/hecbench-excluded.txt"
  DESTINATION data/hecbench COMPONENT support)
install(FILES "${CMAKE_CURRENT_BINARY_DIR}/hecbench-build-failures.txt"
  DESTINATION data/hecbench COMPONENT architecture OPTIONAL)
install(CODE "
  set(prefix \"\${CMAKE_INSTALL_PREFIX}\")
  if(EXISTS \"${CMAKE_CURRENT_BINARY_DIR}/built.txt\")
    file(STRINGS \"${CMAKE_CURRENT_BINARY_DIR}/built.txt\" entries)
    foreach(entry IN LISTS entries)
      string(REPLACE \"|\" \";\" fields \"\${entry}\")
      list(GET fields 0 program)
      list(GET fields 1 binary)
      if(EXISTS \"\${binary}\")
        file(INSTALL FILES \"\${binary}\" DESTINATION \"\${prefix}\" RENAME \"\${program}\")
        file(CHMOD \"\${prefix}/\${program}\" PERMISSIONS
          OWNER_READ OWNER_WRITE OWNER_EXECUTE GROUP_READ GROUP_EXECUTE WORLD_READ WORLD_EXECUTE)
        file(APPEND \"\${prefix}/hecbench-test-programs.txt\" \"\${program}\t${CONFORMANCE_TIMEOUT_HECBENCH}\thecbench\n\")
      endif()
    endforeach()
  endif()
" COMPONENT architecture)
