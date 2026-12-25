cmake_minimum_required(VERSION 3.25)
include("${CMAKE_CURRENT_LIST_DIR}/../cmake/Hecbench.cmake")

execute_process(COMMAND mktemp -d /tmp/hecbench-test-XXXXXX
  OUTPUT_VARIABLE directory OUTPUT_STRIP_TRAILING_WHITESPACE COMMAND_ERROR_IS_FATAL ANY)

function(write path content)
  get_filename_component(parent "${path}" DIRECTORY)
  file(MAKE_DIRECTORY "${parent}")
  file(WRITE "${path}" "${content}")
endfunction()

write("${directory}/src/CMakeLists.txt" [=[
set(HECBENCH_POC_BENCHMARKS
    alpha
    beta
    gamma
    delta
    epsilon
    #commented
    zeta
    eta
    theta
)
]=])
write("${directory}/src/alpha-cuda/CMakeLists.txt" "")
write("${directory}/src/alpha-cuda/LICENSE" "MIT License\n\nPermission is hereby granted, free of charge, to any person obtaining a copy.\n")
write("${directory}/src/beta-cuda/CMakeLists.txt"
  [=[set(SRC_DIR "${CMAKE_CURRENT_LIST_DIR}/../aux-omp")
UNZIPFILE("${CMAKE_CURRENT_LIST_DIR}/data.tar.gz")
UNZIPFILE("${SRC_DIR}/refdata.tar.gz")]=])
write("${directory}/src/beta-hip/CMakeLists.txt"
  [=[set(SRC_DIR "${CMAKE_CURRENT_LIST_DIR}/../aux-omp")
UNZIPFILE("${SRC_DIR}/refdata.tar.gz")]=])
write("${directory}/src/beta-cuda/data.tar.gz.dvc" "outs:\n- md5: 00112233445566778899aabbccddeeff\n  size: 1234\n  hash: md5\n  path: data.tar.gz\n")
write("${directory}/src/aux-omp/refdata.tar.gz.dvc" "outs:\n- md5: 33333333333333333333333333333333\n  size: 77\n  hash: md5\n  path: refdata.tar.gz\n")
write("${directory}/src/gamma-cuda/CMakeLists.txt" "")
write("${directory}/src/gamma-cuda/LICENSE" "GNU GENERAL PUBLIC LICENSE\nVersion 3, 29 June 2007\n")
write("${directory}/src/delta-cuda/CMakeLists.txt"
  [=[UNZIPFILE("${CMAKE_CURRENT_LIST_DIR}/../data/shared/input.tar.bz")]=])
write("${directory}/src/delta-cuda/LICENSE" "Creative Commons license by-nc 3.0.\n")
write("${directory}/src/data/shared/input.tar.bz.dvc" "outs:\n- md5: ffeeddccbbaa99887766554433221100\n  size: 987\n  hash: md5\n  path: input.tar.bz\n")
write("${directory}/src/epsilon-cuda/CMakeLists.txt" "")
write("${directory}/src/epsilon-cuda/LICENSE" "A licence this build does not recognise.\n")
write("${directory}/src/zeta-cuda/CMakeLists.txt" "")
write("${directory}/src/zeta-cuda/include/LICENSE" "Apache License\nVersion 2.0, January 2004\n")
write("${directory}/src/eta-cuda/CMakeLists.txt" "")
write("${directory}/src/eta-cuda/LICENSE" "GNU GENERAL PUBLIC LICENSE\nVersion 2, June 1991\n")
write("${directory}/src/eta-cuda/COPYING" "MIT License\nPermission is hereby granted, free of charge.\n")
write("${directory}/src/theta-cuda/CMakeLists.txt" "")
write("${directory}/src/theta-hip/LICENSE" "GNU LESSER GENERAL PUBLIC LICENSE\nVersion 3, 29 June 2007\n")
write("${directory}/src/unused-cuda/skip.tar.gz.dvc" "outs:\n- md5: 11111111111111111111111111111111\n  size: 1\n  hash: md5\n  path: skip.tar.gz\n")
write("${directory}/src/orphan-omp/orphan.tar.gz.dvc" "outs:\n- md5: 22222222222222222222222222222222\n  size: 2\n  hash: md5\n  path: orphan.tar.gz\n")

hecbench_dvc_entries("${directory}" entries)
set(expected
  "00112233445566778899aabbccddeeff|1234|src/beta-cuda/data.tar.gz"
  "11111111111111111111111111111111|1|src/unused-cuda/skip.tar.gz"
  "22222222222222222222222222222222|2|src/orphan-omp/orphan.tar.gz"
  "33333333333333333333333333333333|77|src/aux-omp/refdata.tar.gz"
  "ffeeddccbbaa99887766554433221100|987|src/data/shared/input.tar.bz")
list(SORT expected)
if(NOT entries STREQUAL expected)
  message(FATAL_ERROR "DVC derivation changed: ${entries}")
endif()
hecbench_dvc_entries("${directory}" hip_entries hip)
if(hip_entries MATCHES "11111111111111111111111111111111")
  message(FATAL_ERROR "DVC derivation ignored the model filter: ${hip_entries}")
endif()
if(NOT hip_entries MATCHES "33333333333333333333333333333333")
  message(FATAL_ERROR "DVC derivation dropped an archive a run target references: ${hip_entries}")
endif()
hecbench_dvc_url("00112233445566778899aabbccddeeff" url)
hecbench_route_model(cuda vendor cuda_model)
hecbench_route_model(hip vendor hip_model)
hecbench_route_model(sycl vendor sycl_model)
hecbench_route_model(openacc vendor omp_model)
hecbench_route_model(cuda gcc gcc_model)
hecbench_route_model(vulkan vendor no_model)
if(NOT cuda_model STREQUAL "cuda" OR NOT hip_model STREQUAL "hip" OR NOT sycl_model STREQUAL "sycl"
    OR NOT omp_model STREQUAL "omp" OR NOT gcc_model STREQUAL "omp" OR NOT no_model STREQUAL "")
  message(FATAL_ERROR
    "route model mapping changed: ${cuda_model} ${hip_model} ${sycl_model} ${omp_model} ${gcc_model} [${no_model}]")
endif()
hecbench_program_name(cuda abacus cuda_program)
hecbench_program_name(hip abacus hip_program)
if(NOT cuda_program STREQUAL "hecbench_abacus" OR NOT hip_program STREQUAL "hecbench_abacus_hip")
  message(FATAL_ERROR "program naming changed: ${cuda_program} ${hip_program}")
endif()

set(CONFORMANCE_HECBENCH_SYCL_TARGET spir64)
set(CONFORMANCE_HECBENCH_OMP_TARGET -fopenmp)
set(CONFORMANCE_HECBENCH_OMP_TARGET_BACKEND "-fopenmp-targets=nvptx64-nvidia-cuda;--offload-arch=sm_89")
unset(CONFORMANCE_HECBENCH_SYCL_TARGET_BACKEND)
hecbench_model_script_arguments(model_arguments)
if(NOT "-DCONFORMANCE_HECBENCH_SYCL_TARGET=spir64" IN_LIST model_arguments)
  message(FATAL_ERROR "SYCL target not forwarded to the HeCBench build script: ${model_arguments}")
endif()
if(NOT "-DCONFORMANCE_HECBENCH_OMP_TARGET=-fopenmp" IN_LIST model_arguments)
  message(FATAL_ERROR "OpenMP target not forwarded to the HeCBench build script: ${model_arguments}")
endif()
set(backend_argument "")
foreach(argument IN LISTS model_arguments)
  if(argument MATCHES "^-DCONFORMANCE_HECBENCH_OMP_TARGET_BACKEND=")
    set(backend_argument "${argument}")
  endif()
endforeach()
if(NOT backend_argument STREQUAL "-DCONFORMANCE_HECBENCH_OMP_TARGET_BACKEND=${CONFORMANCE_HECBENCH_OMP_TARGET_BACKEND}")
  message(FATAL_ERROR "OpenMP target backend not forwarded as one argument: ${model_arguments}")
endif()
if(model_arguments MATCHES "SYCL_TARGET_BACKEND")
  message(FATAL_ERROR "empty model flag forwarded: ${model_arguments}")
endif()
unset(CONFORMANCE_HECBENCH_SYCL_TARGET)
unset(CONFORMANCE_HECBENCH_OMP_TARGET)
unset(CONFORMANCE_HECBENCH_OMP_TARGET_BACKEND)
hecbench_model_script_arguments(model_arguments)
if(NOT model_arguments STREQUAL "")
  message(FATAL_ERROR "model flags forwarded when unset: ${model_arguments}")
endif()

set(CONFORMANCE_HECBENCH_MODEL omp)
set(CONFORMANCE_HECBENCH_OMP_TARGET -fopenmp)
hecbench_model_script_arguments(model_arguments)
if(NOT "-DCONFORMANCE_HECBENCH_MODEL=omp" IN_LIST model_arguments)
  message(FATAL_ERROR "model not forwarded to the nested build: ${model_arguments}")
endif()
unset(CONFORMANCE_HECBENCH_MODEL)
unset(CONFORMANCE_HECBENCH_OMP_TARGET)

set(CONFORMANCE_HECBENCH_PROGRAMS "lsqt;xlqc")
hecbench_model_script_arguments(program_arguments)
set(program_argument "")
foreach(argument IN LISTS program_arguments)
  if(argument MATCHES "^-DCONFORMANCE_HECBENCH_PROGRAMS=")
    set(program_argument "${argument}")
  endif()
endforeach()
if(NOT program_argument STREQUAL "-DCONFORMANCE_HECBENCH_PROGRAMS=${CONFORMANCE_HECBENCH_PROGRAMS}")
  message(FATAL_ERROR "program selection not forwarded as one argument: ${program_arguments}")
endif()
unset(CONFORMANCE_HECBENCH_PROGRAMS)

set(filter_candidates lsqt xlqc diamond)
hecbench_filter_programs("${filter_candidates}" "" filtered)
if(NOT filtered STREQUAL "lsqt;xlqc;diamond")
  message(FATAL_ERROR "empty selection did not keep every candidate: ${filtered}")
endif()
hecbench_filter_programs("${filter_candidates}" "diamond;lsqt" filtered)
if(NOT filtered STREQUAL "lsqt;diamond")
  message(FATAL_ERROR "selection not kept in candidate order: ${filtered}")
endif()

write("${directory}/filter-unknown.cmake" [=[
include("${HECBENCH_CMAKE}")
hecbench_filter_programs("lsqt;xlqc" "lsqt;nope" filtered)
]=])
execute_process(COMMAND "${CMAKE_COMMAND}" "-DHECBENCH_CMAKE=${CMAKE_CURRENT_LIST_DIR}/../cmake/Hecbench.cmake"
  -P "${directory}/filter-unknown.cmake"
  RESULT_VARIABLE unknown_result ERROR_VARIABLE unknown_error OUTPUT_QUIET)
if(unknown_result EQUAL 0 OR NOT unknown_error MATCHES "nope")
  message(FATAL_ERROR "unknown program name not rejected: ${unknown_result} ${unknown_error}")
endif()

write("${directory}/arguments.cmake" [=[
foreach(index RANGE 0 ${CMAKE_ARGC})
  message("argument ${index}: [${CMAKE_ARGV${index}}]")
endforeach()
]=])
set(CONFORMANCE_HECBENCH_OMP_TARGET -fopenmp)
set(CONFORMANCE_HECBENCH_OMP_TARGET_BACKEND "-fopenmp-targets=nvptx64-nvidia-cuda;--offload-arch=sm_89")
hecbench_nested_configure_arguments("${directory}/source" "${directory}/build" omp host cxxopts fmt nested_arguments)
execute_process(COMMAND "${CMAKE_COMMAND}" ${nested_arguments} -P "${directory}/arguments.cmake"
  OUTPUT_VARIABLE nested_argv ERROR_VARIABLE nested_argv)
string(FIND "${nested_argv}" "[-DHECBENCH_OMP_TARGET_BACKEND=-fopenmp-targets=nvptx64-nvidia-cuda;--offload-arch=sm_89]" joined)
string(FIND "${nested_argv}" "[--offload-arch=sm_89]" split)
if(joined EQUAL -1 OR NOT split EQUAL -1)
  message(FATAL_ERROR "OpenMP target backend did not reach the nested configure as one argument:\n${nested_argv}")
endif()
unset(CONFORMANCE_HECBENCH_OMP_TARGET)
unset(CONFORMANCE_HECBENCH_OMP_TARGET_BACKEND)
if(NOT url STREQUAL "https://hecbench-geekdude.s3.amazonaws.com/files/md5/00/112233445566778899aabbccddeeff")
  message(FATAL_ERROR "DVC URL derivation changed: ${url}")
endif()

function(expect_feature feature expected)
  hecbench_cuda_feature_supported("${feature}" actual)
  if(NOT actual STREQUAL expected)
    message(FATAL_ERROR "CUDA feature support changed: ${feature} expected ${expected}, got ${actual}")
  endif()
endfunction()
set(CMAKE_CUDA17_STANDARD_COMPILE_OPTION "-std=c++17")
unset(CMAKE_CUDA20_STANDARD_COMPILE_OPTION)
expect_feature(cuda_std_17 TRUE)
expect_feature(cuda_std_20 FALSE)
expect_feature(cuda_std_bogus FALSE)

function(expect_unsupported content expected)
  hecbench_unsupported_cuda_features("${content}" actual)
  if(NOT actual STREQUAL expected)
    message(FATAL_ERROR "unsupported CUDA features changed: expected [${expected}], got [${actual}]")
  endif()
endfunction()
expect_unsupported("target_compile_features(ssm-cuda PRIVATE cuda_std_20)" "cuda_std_20")
expect_unsupported("set(CMAKE_CUDA_STANDARD 17)" "")
expect_unsupported("cuda_std_20 cuda_std_20" "cuda_std_20")
set(CMAKE_CUDA20_STANDARD_COMPILE_OPTION "-std=c++20")
expect_feature(cuda_std_20 TRUE)
expect_unsupported("target_compile_features(ssm-cuda PRIVATE cuda_std_20)" "")

function(expect_class text name class)
  hecbench_classify_licence_text("${text}" actual_name actual_class)
  if(NOT actual_name STREQUAL name OR NOT actual_class STREQUAL class)
    message(FATAL_ERROR "licence classification changed: expected ${name}/${class}, got ${actual_name}/${actual_class}")
  endif()
endfunction()
expect_class("Permission is hereby granted, free of charge, to any person" MIT permissive)
expect_class("Redistribution and use in source and binary forms, with or without modification.  Neither the name of the copyright holder"
  BSD-3-Clause permissive)
expect_class("Redistribution and use in source and binary forms, with or without modification." BSD-2-Clause permissive)
expect_class("GNU LESSER GENERAL PUBLIC LICENSE\nVersion 2.1, February 1999" LGPL-2.1 copyleft)
expect_class("GNU AFFERO GENERAL PUBLIC LICENSE\nVersion 3" unknown unknown)
expect_class("Copyright 1993-2012 NVIDIA Corporation.  All rights reserved.\nNOTICE TO LICENSEE:\nThese Licensed Deliverables are PROPRIETARY and CONFIDENTIAL to NVIDIA."
  "NVIDIA proprietary" proprietary)
expect_class("GNU LESSER GENERAL PUBLIC LICENSE\nVersion 2.1\nrestrictions of other proprietary libraries" LGPL-2.1 copyleft)
expect_class("Creative Commons license by-nc 3.0." CC-BY-NC-3.0 non-commercial)
expect_class("Dhara Modeling Software\nNon-Exclusive, Non-Commercial Use License" "Dhara non-commercial" non-commercial)
expect_class("Redistribution  and  use in  source and binary forms, with or without modification" BSD-2-Clause permissive)

set(diagnostic "/usr/local/cuda/targets/x86_64-linux/include/cuda_fp16.hpp(988): error: identifier \"__half\" is undefined")
hecbench_failure_line("gemm|${diagnostic}" "${directory}/source" "${directory}/build" line)
set(expected "gemm: /<cuda>/targets/x86_64-linux/include/cuda_fp16.hpp(988): error: identifier \"__half\" is undefined")
if(NOT line STREQUAL expected)
  message(FATAL_ERROR "failure report is not relocatable: ${line}")
endif()

hecbench_failure_line("gemm|/work/build/hecbench/source/src/gemm-cuda/main.cu(9): error: operand types are incompatible"
  "${directory}/source" "${directory}/build" line)
conformance_relocation_roots(roots)
foreach(root IN LISTS roots)
  if(line MATCHES "${root}")
    message(FATAL_ERROR "failure report retains ${root}: ${line}")
  endif()
endforeach()

hecbench_licence_classification("${directory}" rows)
set(expected
  "alpha|MIT|permissive|src/alpha-cuda/LICENSE"
  "beta|BSD-3-Clause|permissive|"
  "delta|CC-BY-NC-3.0|non-commercial|src/delta-cuda/LICENSE"
  "epsilon|unknown|unknown|src/epsilon-cuda/LICENSE"
  "eta|GPL-2.0+MIT|copyleft|src/eta-cuda/COPYING+src/eta-cuda/LICENSE"
  "gamma|GPL-3.0|copyleft|src/gamma-cuda/LICENSE"
  "theta|LGPL-3.0|copyleft|src/theta-hip/LICENSE"
  "zeta|Apache-2.0|permissive|src/zeta-cuda/include/LICENSE")
list(SORT expected)
if(NOT rows STREQUAL expected)
  message(FATAL_ERROR "licence classification changed: ${rows}")
endif()

hecbench_nested_configure_arguments("${directory}/source" "${directory}/build" cuda 89
  "${directory}/cxxopts" "${directory}/fmt" configure_arguments)
string(JOIN " " configure_text ${configure_arguments})
if(configure_text MATCHES "NDEBUG|CMAKE_BUILD_TYPE=(Release|RelWithDebInfo|MinSizeRel)")
  message(FATAL_ERROR "nested HeCBench configure defines NDEBUG: ${configure_text}")
endif()

file(MAKE_DIRECTORY "${directory}/sysroot/opt/rh/gcc-toolset-15/root/usr")
set(ENV{CONFORMANCE_SYSROOT} "${directory}/sysroot")
hecbench_nested_configure_arguments("${directory}/source" "${directory}/build" cuda 89
  "${directory}/cxxopts" "${directory}/fmt" configure_arguments)
string(JOIN " " configure_text ${configure_arguments})
if(NOT configure_text MATCHES "-DCMAKE_C_FLAGS=-O3 --sysroot=${directory}/sysroot")
  message(FATAL_ERROR "nested HeCBench C flags lost the sysroot: ${configure_text}")
endif()
if(NOT configure_text MATCHES "-DCMAKE_CXX_FLAGS=-O3 --sysroot=${directory}/sysroot")
  message(FATAL_ERROR "nested HeCBench C++ flags lost the sysroot: ${configure_text}")
endif()
if(NOT configure_text MATCHES "-DCMAKE_CUDA_FLAGS=-Wno-deprecated-gpu-targets -O3 -Xcompiler=--sysroot=${directory}/sysroot")
  message(FATAL_ERROR "nested HeCBench CUDA flags lost the sysroot: ${configure_text}")
endif()
if(NOT configure_text MATCHES "-DCMAKE_EXE_LINKER_FLAGS=-lpthread")
  message(FATAL_ERROR "nested HeCBench sysroot link flags lost pthread: ${configure_text}")
endif()
hecbench_nested_configure_arguments("${directory}/source" "${directory}/build" hip gfx1030
  "${directory}/cxxopts" "${directory}/fmt" configure_arguments)
string(JOIN " " configure_text ${configure_arguments})
if(NOT configure_text MATCHES "-DCMAKE_HIP_FLAGS=-O3 --sysroot=${directory}/sysroot --gcc-toolchain=${directory}/sysroot/opt/rh/gcc-toolset-15/root/usr")
  message(FATAL_ERROR "nested HeCBench HIP flags lost the sysroot: ${configure_text}")
endif()
set(CONFORMANCE_HECBENCH_HOST_COMPILER_GCC ON)
hecbench_nested_configure_arguments("${directory}/source" "${directory}/build" cuda 89
  "${directory}/cxxopts" "${directory}/fmt" configure_arguments)
string(JOIN " " configure_text ${configure_arguments})
if(configure_text MATCHES "--gcc-toolchain=")
  message(FATAL_ERROR "nested HeCBench GCC flags gained the clang toolchain option: ${configure_text}")
endif()
set(CONFORMANCE_HECBENCH_HOST_COMPILER_GCC OFF)
hecbench_nested_configure_arguments("${directory}/source" "${directory}/build" cuda 89
  "${directory}/cxxopts" "${directory}/fmt" configure_arguments)
string(JOIN " " configure_text ${configure_arguments})
if(NOT configure_text MATCHES "-DCMAKE_CXX_FLAGS=-O3 --sysroot=${directory}/sysroot --gcc-toolchain=${directory}/sysroot/opt/rh/gcc-toolset-15/root/usr")
  message(FATAL_ERROR "nested HeCBench clang flags lost the sysroot's gcc toolchain: ${configure_text}")
endif()
unset(CONFORMANCE_HECBENCH_HOST_COMPILER_GCC)
unset(ENV{CONFORMANCE_SYSROOT})

hecbench_nested_configure_arguments("${directory}/source" "${directory}/build" hip gfx1030
  "${directory}/cxxopts" "${directory}/fmt" hip_configure_arguments)
string(JOIN " " hip_configure_text ${hip_configure_arguments})
if(NOT hip_configure_text MATCHES "-DHECBENCH_ENABLE_HIP=ON")
  message(FATAL_ERROR "nested HeCBench HIP configure does not enable HIP: ${hip_configure_text}")
endif()
if(NOT hip_configure_text MATCHES "-DHECBENCH_ENABLE_CUDA=OFF"
    OR NOT hip_configure_text MATCHES "-DHECBENCH_ENABLE_SYCL=OFF"
    OR NOT hip_configure_text MATCHES "-DHECBENCH_ENABLE_OPENMP=OFF")
  message(FATAL_ERROR "nested HeCBench HIP configure enables another model: ${hip_configure_text}")
endif()
if(NOT hip_configure_text MATCHES "-DHECBENCH_HIP_ARCH=gfx1030")
  message(FATAL_ERROR "nested HeCBench HIP configure lost the architecture: ${hip_configure_text}")
endif()
if(hip_configure_text MATCHES "CMAKE_CUDA_FLAGS")
  message(FATAL_ERROR "nested HeCBench HIP configure sets CUDA flags: ${hip_configure_text}")
endif()

write("${directory}/benchmarks.yaml" [=[
accuracy:
  categories: [algorithms]
  test:
    regex: 'result'
    args: ["8192", "10000"]
ace:
  test:
    args: ["100"]
empty_test:
  test:
    args: []
no_test:
  categories: [ml]
slash/name:
  test:
    args: ["1", "2"]
]=])
hecbench_benchmark_arguments("${directory}/benchmarks.yaml" yaml_args)
set(expected_args
  "{\n  \"hecbench_accuracy\": [\"8192\", \"10000\"],\n  \"hecbench_ace\": [\"100\"],\n  \"hecbench_slash_name\": [\"1\", \"2\"]\n}")
if(NOT yaml_args STREQUAL expected_args)
  message(FATAL_ERROR "benchmark arguments changed: expected [${expected_args}], got [${yaml_args}]")
endif()

# The run target is the invocation upstream maintains; every program with a parseable one must get its arguments,
# independent of whether benchmarks.yaml has a test entry.
write("${directory}/runs/benchmarks.yaml" [=[
alpha:
  test:
    args: ["1", "2"]
gamma:
  test:
    args: []
eta:
  test:
    args: ["100"]
]=])
foreach(name IN ITEMS alpha beta gamma delta epsilon zeta eta)
  write("${directory}/runs/src/${name}-cuda/CMakeLists.txt" "")
endforeach()
write("${directory}/runs/src/beta-hip/CMakeLists.txt" "")
write("${directory}/runs/src/beta-hip/Makefile" "SIZE=32\nREPEAT=4\nrun:\n\t./main \$(SIZE) \$(REPEAT)\n")
write("${directory}/runs/src/alpha-cuda/Makefile" "run:\n\t./main 10 20\n")
write("${directory}/runs/src/beta-cuda/Makefile" "SIZE=32\nREPEAT=4\nrun:\n\t./main \$(SIZE) \$(REPEAT)\n")
write("${directory}/runs/src/gamma-cuda/Makefile" "run:\n\t./main\n")
write("${directory}/runs/src/delta-cuda/Makefile" "run:\n\t./main -i data/input.dat\n")
write("${directory}/runs/src/delta-cuda/data/input.dat" "payload\n")
write("${directory}/runs/src/epsilon-cuda/Makefile" "run:\n\t./main -i data/missing.dat\n")
write("${directory}/runs/src/zeta-cuda/Makefile" "run:\n\tfor x in a b; do ./main \$\$x; done\n")
write("${directory}/runs/src/eta-cuda/Makefile" "run:\n\t./main data/input.dat 100\n\t#./main other.dat 1\n")
set(target_lines)
set(built_lines)
foreach(name IN ITEMS alpha beta gamma delta epsilon zeta eta)
  list(APPEND target_lines "${name}|${name}-cuda|hecbench_${name}|cuda")
  list(APPEND built_lines "hecbench_${name}|/nonexistent/hecbench_${name}")
endforeach()
list(APPEND target_lines "beta|beta-hip|hecbench_beta_hip|hip")
list(APPEND built_lines "hecbench_beta_hip|/nonexistent/hecbench_beta_hip")
list(JOIN target_lines "\n" target_text)
list(JOIN built_lines "\n" built_text)
file(WRITE "${directory}/runs/targets.txt" "${target_text}\n")
file(WRITE "${directory}/runs/built.txt" "${built_text}\n")
file(MAKE_DIRECTORY "${directory}/runs/tree")
find_program(real_make make REQUIRED)
write("${directory}/bin/make"
  "#!/bin/sh\n[ -z \"\${MAKEFLAGS}\${MFLAGS}\${MAKELEVEL}\" ] || { echo 'jobserver flags reached make' >&2; exit 2; }\nexec ${real_make} \"$@\"\n")
file(CHMOD "${directory}/bin/make" PERMISSIONS OWNER_READ OWNER_WRITE OWNER_EXECUTE)
set(path_before "$ENV{PATH}")
set(ENV{PATH} "${directory}/bin:${path_before}")
set(ENV{MAKEFLAGS} " -j2 --jobserver-auth=fifo:/nonexistent")
set(ENV{MAKELEVEL} "1")
hecbench_generate_invocations(
  "${directory}/runs"
  "${directory}/runs/targets.txt"
  "${directory}/runs/built.txt"
  "${directory}/runs/tree"
  "${directory}/runs/arguments.json"
  "${directory}/runs/directories.json"
  "${directory}/runs/missing.txt"
  "${directory}/runs/unparsed.txt"
  "${directory}/runs/environment.txt")
set(ENV{PATH} "${path_before}")
unset(ENV{MAKEFLAGS})
unset(ENV{MAKELEVEL})
file(READ "${directory}/runs/arguments.json" runs)
if(NOT runs MATCHES "\"hecbench_alpha\": \\[\"1\", \"2\"\\]")
  message(FATAL_ERROR "yaml arguments did not override the run target: ${runs}")
endif()
if(NOT runs MATCHES "\"hecbench_beta\": \\[\"32\", \"4\"\\]")
  message(FATAL_ERROR "run target variables were not expanded: ${runs}")
endif()
if(NOT runs MATCHES "\"hecbench_beta_hip\": \\[\"32\", \"4\"\\]")
  message(FATAL_ERROR "the HIP model's run target was not expanded: ${runs}")
endif()
if(NOT runs MATCHES "\"hecbench_gamma\": \\[\\]")
  message(FATAL_ERROR "a run target without arguments gained some: ${runs}")
endif()
if(NOT runs MATCHES "\"hecbench_delta\": \\[\"-i\", \"data/input.dat\"\\]")
  message(FATAL_ERROR "run target arguments changed: ${runs}")
endif()
if(NOT EXISTS "${directory}/runs/tree/src/delta-cuda/data/input.dat")
  message(FATAL_ERROR "data referenced by a run target was not copied")
endif()
file(READ "${directory}/runs/missing.txt" missing)
if(NOT missing MATCHES "hecbench_epsilon\\|data/missing.dat")
  message(FATAL_ERROR "missing data was not reported: ${missing}")
endif()
file(READ "${directory}/runs/unparsed.txt" unparsed)
if(unparsed MATCHES "hecbench_zeta")
  message(FATAL_ERROR "an unrollable shell run target was reported as unparsed: ${unparsed}")
endif()
if(NOT runs MATCHES "\"hecbench_zeta\": \\[\"a\"\\]")
  message(FATAL_ERROR "the first iteration of a shell loop was not used: ${runs}")
endif()
if(NOT runs MATCHES "\"hecbench_eta\": \\[\"data/input.dat\", \"100\"\\]")
  message(FATAL_ERROR "a yaml suffix dropped the run target's input: ${runs}")
endif()

# A run target that changes directory, wraps the program in a function, or calls a script.
hecbench_run_arguments("cd dataset && ../main input.dat" mcmd directory_args directory_kind entered)
if(NOT entered STREQUAL "dataset" OR NOT directory_args STREQUAL "input.dat" OR NOT directory_kind STREQUAL "parsed")
  message(FATAL_ERROR "a run target's directory was not carried: ${entered} [${directory_args}] ${directory_kind}")
endif()
hecbench_run_arguments("case() { ./main \"$@\"; }; set -e; case 1 2" wrapped wrapped_args wrapped_kind wrapped_directory)
if(NOT wrapped_args STREQUAL "1;2" OR NOT wrapped_kind STREQUAL "parsed")
  message(FATAL_ERROR "a shell function wrapper was not resolved: [${wrapped_args}] ${wrapped_kind}")
endif()
write("${directory}/runs/src/gamma-cuda/probe.sh" "a=one\nfor f in \$a two\ndo\n./main \$f 7 1> log\n")
hecbench_script_command("${directory}/runs/src/gamma-cuda" "bash probe.sh" script_command)
if(NOT script_command STREQUAL "./main one 7")
  message(FATAL_ERROR "a script run target was not resolved: [${script_command}]")
endif()

write("${directory}/launcher/main" "")
write("${directory}/launcher/Makefile"
  "LAUNCHER ?= mpirun -n 4\nprogram = main\n\n\$(program):\n\nrun: \$(program)\n\t\$(LAUNCHER) ./\$(program) --num_vector 4000 --num_field 90000\n")
hecbench_run_command("${directory}/launcher" launched)
hecbench_run_arguments("${launched}" sparkler launched_args launched_kind launched_directory)
if(NOT launched_args STREQUAL "--num_vector;4000;--num_field;90000" OR NOT launched_kind STREQUAL "parsed")
  message(FATAL_ERROR "an MPI launcher was not removed: [${launched}] [${launched_args}] ${launched_kind}")
endif()
foreach(launched IN ITEMS
    "/usr/bin/mpirun -n 2 ./main 50"
    "/opt/nvidia/hpc_sdk/comm_libs/mpi/bin/mpirun --mca coll ^hcoll -n 2 ./main-nccl 50"
    "mpiexec -n 1   ./main 50")
  hecbench_run_arguments("${launched}" ccl launched_args launched_kind launched_directory)
  if(NOT launched_args STREQUAL "50" OR NOT launched_kind STREQUAL "parsed")
    message(FATAL_ERROR "an MPI launcher was not removed: [${launched}] [${launched_args}] ${launched_kind}")
  endif()
endforeach()

set(inputs "${directory}/inputs")
write("${inputs}/benchmarks.yaml" "")
function(benchmark name run source)
  write("${inputs}/src/${name}-cuda/CMakeLists.txt" "")
  write("${inputs}/src/${name}-cuda/Makefile" "run:\n\t${run}\n")
  write("${inputs}/src/${name}-cuda/main.cu" "${source}")
endfunction()
benchmark(search "./main" "const char *a = \"./data/\";\nconst char *b = \"../../data/\";\n")
benchmark(named "./main --input out_desc.bin -n 4" "")
benchmark(suffix "./main -i QCLOUD.bin.f32.errctrl.1e-3" "")
benchmark(count "./main -i 16 -i 1e-3" "")
benchmark(writer "./main" [=[
const char name[] = "./written.txt";
FILE *out = fopen(name, "w");
FILE *log = fopen("./direct.txt", "a");
std::ofstream stream("./stream.txt");
FILE *in = fopen("./read.txt", "r");
]=])
benchmark(reader "./main written.txt" "name = \"written.txt\";\nwriteFile(name, \"w\");\nfopen(\"written.txt\", \"w\");\n")
benchmark(deck "./main --deck ../deck-sycl/data/bm1" "#define DATA_DIR \"../data/bm1\"\n")
write("${inputs}/src/deck-sycl/data/bm1/deck.in" "deck\n")
benchmark(parts "./main set" "strcpy(file, \"DATA/\");\n")
write("${inputs}/src/parts-cuda/DATA/set.txt" "set\n")
write("${inputs}/src/nested-cuda/CMakeLists.txt" "")
write("${inputs}/src/nested-cuda/src/Makefile" "run:\n\t./main\n")
write("${inputs}/src/nested-cuda/src/main.cu" "in_img = \"../data/image.ra\";\n")
write("${inputs}/src/nested-cuda/data/image.ra" "image\n")
write("${inputs}/src/scripted-cuda/CMakeLists.txt" "")
write("${inputs}/src/scripted-cuda/bin/Makefile" "run:\n\t./main\n")
write("${inputs}/src/scripted-cuda/src/main.cu" "std::string path = \"../dataset\";\nchdir(\"../\");\nopen(\"./\");\n")
write("${inputs}/src/scripted-cuda/dataset/weights/layer.tsv" "1\n")
benchmark(prefixed "./main" "const char *sections = \"./data/si\";\n")
write("${inputs}/src/prefixed-cuda/data/si_pair.data" "pair\n")
benchmark(listing "./main examples/input.txt" "")
write("${inputs}/src/listing-cuda/examples/input.txt" "../listing-cuda/examples/lattice\n../\n")
write("${inputs}/src/listing-cuda/examples/lattice/para.in" "para\n")
benchmark(header "./main" [=[#include "../data/queries.h"
]=])
write("${inputs}/src/shared-cuda/TEM/input.dat" "payload\n")
write("${inputs}/src/shared-hip/CMakeLists.txt" "")
write("${inputs}/src/shared-hip/Makefile" "run:\n\t./main TEM/input.dat 7\n")
write("${inputs}/src/shared-hip/main.cpp" "")
write("${inputs}/src/delegated-cuda/CMakeLists.txt" "")
write("${inputs}/src/delegated-cuda/Makefile" "MAKE = ${real_make}\nrun:\n\t\$(MAKE) -C src run\n")
write("${inputs}/src/delegated-cuda/src/Makefile" "run:\n\t./main ../data/image.ra 3\n")
write("${inputs}/src/delegated-cuda/src/main.cu" "")
write("${inputs}/src/delegated-cuda/data/image.ra" "image\n")
write("${inputs}/src/delegatedscript-cuda/CMakeLists.txt" "")
write("${inputs}/src/delegatedscript-cuda/Makefile" "MAKE = ${real_make}\nrun:\n\t\$(MAKE) -C src run\n")
write("${inputs}/src/delegatedscript-cuda/src/Makefile" "run:\n\tsh ../run-script.sh\n")
write("${inputs}/src/delegatedscript-cuda/src/main.cu" "")
write("${inputs}/src/delegatedscript-cuda/run-script.sh"
  "name=\$(cat ../data/name.txt)\n./main ../data/image.ra \"\$name\" 5 1> log\n")
write("${inputs}/src/delegatedscript-cuda/data/image.ra" "image\n")
write("${inputs}/src/delegatedscript-cuda/data/name.txt" "7\n")
set(target_lines)
set(built_lines)
foreach(name IN ITEMS search named suffix count writer reader deck parts nested scripted prefixed listing header delegated delegatedscript)
  list(APPEND target_lines "${name}|${name}-cuda|hecbench_${name}|cuda")
  list(APPEND built_lines "hecbench_${name}|/nonexistent/hecbench_${name}")
endforeach()
list(APPEND target_lines "shared|shared-hip|hecbench_shared_hip|hip")
list(APPEND built_lines "hecbench_shared_hip|/nonexistent/hecbench_shared_hip")
list(JOIN target_lines "\n" target_text)
list(JOIN built_lines "\n" built_text)
file(WRITE "${inputs}/targets.txt" "${target_text}\n")
file(WRITE "${inputs}/built.txt" "${built_text}\n")
file(MAKE_DIRECTORY "${inputs}/tree")
hecbench_generate_invocations("${inputs}" "${inputs}/targets.txt" "${inputs}/built.txt" "${inputs}/tree"
  "${inputs}/arguments.json" "${inputs}/directories.json" "${inputs}/missing.txt" "${inputs}/unparsed.txt" "${inputs}/environment.txt")
file(STRINGS "${inputs}/missing.txt" missing)
if(missing MATCHES "hecbench_header")
  message(FATAL_ERROR "a source include directive was reported as missing data: ${missing}")
endif()
if(missing MATCHES "hecbench_shared_hip")
  message(FATAL_ERROR "a file staged for a sibling model was reported missing: ${missing}")
endif()
if(missing MATCHES "hecbench_delegated")
  message(FATAL_ERROR "a delegated run target's input was reported missing: ${missing}")
endif()
set(expected
  "hecbench_named|out_desc.bin"
  "hecbench_suffix|QCLOUD.bin.f32.errctrl.1e-3"
  "hecbench_writer|./read.txt"
  "hecbench_reader|written.txt")
if(NOT missing STREQUAL expected)
  message(FATAL_ERROR "missing inputs changed: expected [${expected}], got [${missing}]")
endif()
foreach(staged IN ITEMS parts-cuda/DATA/set.txt nested-cuda/data/image.ra deck-sycl/data/bm1/deck.in
    scripted-cuda/dataset/weights/layer.tsv prefixed-cuda/data/si_pair.data listing-cuda/examples/lattice/para.in
    shared-hip/TEM/input.dat delegated-cuda/data/image.ra)
  if(NOT EXISTS "${inputs}/tree/src/${staged}")
    message(FATAL_ERROR "an input in the source tree was not staged: ${staged}")
  endif()
endforeach()
file(READ "${inputs}/directories.json" run_directories)
if(NOT run_directories MATCHES "\"hecbench_nested\": \"data/hecbench/tree/src/nested-cuda/src\"")
  message(FATAL_ERROR "a run target in a subdirectory was not run from it: ${run_directories}")
endif()
if(NOT run_directories MATCHES "\"hecbench_scripted\": \"data/hecbench/tree/src/scripted-cuda/bin\"")
  message(FATAL_ERROR "a run target in a subdirectory was not run from it: ${run_directories}")
endif()
if(NOT run_directories MATCHES "\"hecbench_delegated\": \"data/hecbench/tree/src/delegated-cuda/src\"")
  message(FATAL_ERROR "a delegated run target was not run from its make subdirectory: ${run_directories}")
endif()
if(NOT run_directories MATCHES "\"hecbench_delegatedscript\": \"data/hecbench/tree/src/delegatedscript-cuda/src\"")
  message(FATAL_ERROR "a delegated script run target was not run from its make subdirectory: ${run_directories}")
endif()
file(READ "${inputs}/arguments.json" manifest_arguments)
if(NOT manifest_arguments MATCHES "\"hecbench_delegatedscript\": \\[\"../data/image.ra\", \"7\", \"5\"\\]")
  message(FATAL_ERROR "a delegated script did not expand in its make subdirectory: ${manifest_arguments}")
endif()

set(sibling "${directory}/sibling")
write("${sibling}/benchmarks.yaml" "")
write("${sibling}/src/lsqt-omp/CMakeLists.txt" "")
write("${sibling}/src/lsqt-omp/Makefile" "run:\n\t./main ../lsqt-cuda/examples/input.txt\n")
write("${sibling}/src/lsqt-omp/main.cpp" "")
write("${sibling}/src/lsqt-cuda/examples/input.txt" "../lsqt-cuda/examples/fan/lattice/diffusive\n")
write("${sibling}/src/lsqt-cuda/examples/fan/lattice/diffusive/para.in" "para\n")
file(WRITE "${sibling}/targets.txt" "lsqt|lsqt-omp|hecbench_lsqt|omp\n")
file(WRITE "${sibling}/built.txt" "hecbench_lsqt|/nonexistent/hecbench_lsqt\n")
file(MAKE_DIRECTORY "${sibling}/tree")
hecbench_generate_invocations("${sibling}" "${sibling}/targets.txt" "${sibling}/built.txt" "${sibling}/tree"
  "${sibling}/arguments.json" "${sibling}/directories.json" "${sibling}/missing.txt" "${sibling}/unparsed.txt" "${sibling}/environment.txt")
file(STRINGS "${sibling}/missing.txt" sibling_missing)
if(sibling_missing)
  message(FATAL_ERROR "a sibling model's input directory was reported missing: ${sibling_missing}")
endif()
if(NOT EXISTS "${sibling}/tree/src/lsqt-cuda/examples/fan/lattice/diffusive/para.in")
  message(FATAL_ERROR "a sibling model's input directory named by an argument file was not staged")
endif()

set(bare "${directory}/bare")
write("${bare}/benchmarks.yaml" "")
write("${bare}/src/diamond-sycl/CMakeLists.txt" "")
write("${bare}/src/diamond-sycl/Makefile" "run:\n\t./main blastx -q long.fastq.gz -d ARDB -o long_cur.m8\n")
write("${bare}/src/diamond-sycl/main.cpp" "")
write("${bare}/src/diamond-sycl/long.fastq.gz" "")
write("${bare}/src/diamond-sycl/ARDB.dmnd" "")
file(WRITE "${bare}/targets.txt" "diamond|diamond-sycl|hecbench_diamond|sycl\n")
file(WRITE "${bare}/built.txt" "hecbench_diamond|/nonexistent/hecbench_diamond\n")
file(MAKE_DIRECTORY "${bare}/tree")
hecbench_generate_invocations("${bare}" "${bare}/targets.txt" "${bare}/built.txt" "${bare}/tree"
  "${bare}/arguments.json" "${bare}/directories.json" "${bare}/missing.txt" "${bare}/unparsed.txt" "${bare}/environment.txt")
if(NOT EXISTS "${bare}/tree/src/diamond-sycl/ARDB.dmnd")
  message(FATAL_ERROR "a database named without its extension was not staged")
endif()

set(geometry "${directory}/geometry")
write("${geometry}/benchmarks.yaml" "")
write("${geometry}/src/xlqc-omp/CMakeLists.txt" "")
write("${geometry}/src/xlqc-omp/Makefile" "run:\n\t./xlqc-omp sp\n")
write("${geometry}/src/xlqc-omp/main.cpp" "")
write("${geometry}/src/xlqc-omp/example/geom.xyz" "")
write("${geometry}/src/xlqc-cuda/basis.cc" "FILE *f = fopen(\"example/geom.xyz\", \"r\");\n")
file(WRITE "${geometry}/targets.txt" "xlqc|xlqc-omp|hecbench_xlqc|omp\n")
file(WRITE "${geometry}/built.txt" "hecbench_xlqc|/nonexistent/hecbench_xlqc\n")
file(MAKE_DIRECTORY "${geometry}/tree")
hecbench_generate_invocations("${geometry}" "${geometry}/targets.txt" "${geometry}/built.txt" "${geometry}/tree"
  "${geometry}/arguments.json" "${geometry}/directories.json" "${geometry}/missing.txt" "${geometry}/unparsed.txt" "${geometry}/environment.txt")
if(NOT EXISTS "${geometry}/tree/src/xlqc-omp/example/geom.xyz")
  message(FATAL_ERROR "an input a sibling model's source opens from the run directory was not staged")
endif()

set(filelist "${directory}/filelist")
write("${filelist}/benchmarks.yaml" "")
write("${filelist}/src/extend2-omp/CMakeLists.txt" "")
write("${filelist}/src/extend2-omp/Makefile" "run:\n\t./extend2-omp 2000\n")
write("${filelist}/src/extend2-omp/main.cpp" "#include \"filelist.txt\"\n")
write("${filelist}/src/extend2-omp/filelist.txt" "\"../extend2-sycl/testdata/extend2-qlen102-tlen297-tsc387439.bin\",\n")
write("${filelist}/src/extend2-sycl/testdata/extend2-qlen102-tlen297-tsc387439.bin" "")
file(WRITE "${filelist}/targets.txt" "extend2|extend2-omp|hecbench_extend2|omp\n")
file(WRITE "${filelist}/built.txt" "hecbench_extend2|/nonexistent/hecbench_extend2\n")
file(MAKE_DIRECTORY "${filelist}/tree")
hecbench_generate_invocations("${filelist}" "${filelist}/targets.txt" "${filelist}/built.txt" "${filelist}/tree"
  "${filelist}/arguments.json" "${filelist}/directories.json" "${filelist}/missing.txt" "${filelist}/unparsed.txt" "${filelist}/environment.txt")
if(NOT EXISTS "${filelist}/tree/src/extend2-sycl/testdata/extend2-qlen102-tlen297-tsc387439.bin")
  message(FATAL_ERROR "a data file named by an included list was not staged")
endif()

set(snicit "${directory}/snicit")
write("${snicit}/benchmarks.yaml" "")
write("${snicit}/src/snicit-sycl/bin/Makefile" "run: $(program)\n\t$(LAUNCHER) ./run.sh\n")
write("${snicit}/src/snicit-sycl/bin/run.sh" [=[#!/bin/bash
log=tab4_fig11.txt
info=`./main -k A -p ../../snicit-cuda/dataset | grep -oP '(?<=SNICIT info:).*'`
echo == SNICIT on A ==, $info >> $log
cat $log
]=])
write("${snicit}/src/snicit-cuda/dataset/beyond/networks/tsv_weights/n128-l18-acc94.94/l1-dense.tsv" "")
file(WRITE "${snicit}/targets.txt" "snicit|snicit-sycl|hecbench_snicit_sycl|sycl\n")
file(WRITE "${snicit}/built.txt" "hecbench_snicit_sycl|/nonexistent/hecbench_snicit_sycl\n")
file(MAKE_DIRECTORY "${snicit}/tree")
hecbench_generate_invocations("${snicit}" "${snicit}/targets.txt" "${snicit}/built.txt" "${snicit}/tree"
  "${snicit}/arguments.json" "${snicit}/directories.json" "${snicit}/missing.txt" "${snicit}/unparsed.txt" "${snicit}/environment.txt")
if(NOT EXISTS "${snicit}/tree/src/snicit-cuda/dataset/beyond/networks/tsv_weights/n128-l18-acc94.94/l1-dense.tsv")
  message(FATAL_ERROR "a dataset named by an argument in a run script was not staged")
endif()

set(lr "${directory}/lr")
write("${lr}/benchmarks.yaml" "")
write("${lr}/src/lr-omp/Makefile" "run: $(program)\n\t$(LAUNCHER) ./$(program) 100000 0\n")
write("${lr}/src/lr-omp/linear.h" "#define TEMP_FILENAME \"../lr-sycl/assets/temperature.txt\"\n")
write("${lr}/src/lr-sycl/assets/temperature.txt" "")
file(WRITE "${lr}/targets.txt" "lr|lr-omp|hecbench_lr|omp\n")
file(WRITE "${lr}/built.txt" "hecbench_lr|/nonexistent/hecbench_lr\n")
file(MAKE_DIRECTORY "${lr}/tree")
hecbench_generate_invocations("${lr}" "${lr}/targets.txt" "${lr}/built.txt" "${lr}/tree"
  "${lr}/arguments.json" "${lr}/directories.json" "${lr}/missing.txt" "${lr}/unparsed.txt" "${lr}/environment.txt")
if(NOT EXISTS "${lr}/tree/src/lr-sycl/assets/temperature.txt")
  message(FATAL_ERROR "a sibling model's asset named by a header was not staged")
endif()

set(environment "${directory}/environment")
write("${environment}/benchmarks.yaml" "")
write("${environment}/src/frna-omp/Makefile" "run: $(program)\n\t$(LAUNCHER) ./$(program)\n")
write("${environment}/src/frna-omp/main.c" "  const char *path = getenv(\"DATAPATH\");\n")
write("${environment}/src/prna-omp/Makefile" "run: $(program)\n\t$(LAUNCHER) ./$(program)\n")
write("${environment}/src/prna-omp/main.c" "  const char *path = \"../prna-cuda/data_tables\"; //getenv(\"DATAPATH\");\n")
write("${environment}/src/omega-omp/Makefile" "run: $(program)\n\t$(LAUNCHER) ./$(program)\n")
write("${environment}/src/omega-omp/src/tables.cpp" "  char *tables = std::getenv (\"DATAPATH\");\n")
write("${environment}/src/lr-omp/Makefile" "run: $(program)\n\t$(LAUNCHER) ./$(program) 100000 0\n")
file(WRITE "${environment}/targets.txt"
  "frna|frna-omp|hecbench_frna|omp\nprna|prna-omp|hecbench_prna|omp\nomega|omega-omp|hecbench_omega|omp\nlr|lr-omp|hecbench_lr|omp\n")
file(WRITE "${environment}/built.txt"
  "hecbench_frna|/nonexistent/hecbench_frna\nhecbench_prna|/nonexistent/hecbench_prna\nhecbench_omega|/nonexistent/hecbench_omega\nhecbench_lr|/nonexistent/hecbench_lr\n")
file(MAKE_DIRECTORY "${environment}/tree")
hecbench_generate_invocations("${environment}" "${environment}/targets.txt" "${environment}/built.txt" "${environment}/tree"
  "${environment}/arguments.json" "${environment}/directories.json" "${environment}/missing.txt" "${environment}/unparsed.txt"
  "${environment}/environment.txt")
if(NOT EXISTS "${environment}/environment.txt")
  message(FATAL_ERROR "the program environment was not written")
endif()
file(READ "${environment}/environment.txt" environment_text)
if(NOT environment_text STREQUAL "hecbench_frna|DATAPATH|../prna-cuda/data_tables\nhecbench_omega|DATAPATH|../prna-cuda/data_tables\n")
  message(FATAL_ERROR "the programs that read DATAPATH need the prna-cuda tables, got: ${environment_text}")
endif()

file(REMOVE_RECURSE "${directory}")
