include("${CMAKE_CURRENT_LIST_DIR}/Environment.cmake")
include("${CMAKE_CURRENT_LIST_DIR}/../artifacts/ShardCosts.cmake")
include("${CMAKE_CURRENT_LIST_DIR}/../cmake/LibraryManifest.cmake")
if(CONFORMANCE_HIP_BUNDLE_FAMILIES STREQUAL "")
  message(FATAL_ERROR "CONFORMANCE_HIP_BUNDLE_FAMILIES must be supplied by the host build")
endif()
string(REPLACE "," ";" families "${CONFORMANCE_HIP_BUNDLE_FAMILIES}")
string(REPLACE ";" " " HIP_BUNDLE_FAMILIES "${families}")

if(CONFORMANCE_INTERPRETER_DIRECTORY STREQUAL "")
  message(FATAL_ERROR "CONFORMANCE_INTERPRETER_PACKAGES requires CONFORMANCE_INTERPRETER_DIRECTORY")
endif()
if(CONFORMANCE_INTERPRETER_RELATIVE STREQUAL "")
  set(CONFORMANCE_INTERPRETER_RELATIVE "${CONFORMANCE_INTERPRETER_DIRECTORY}")
endif()
foreach(package IN LISTS CONFORMANCE_INTERPRETER_PACKAGES)
  if(NOT package IN_LIST conformance_interpreter_packages)
    message(FATAL_ERROR "Unknown interpreter package: ${package}")
  endif()
endforeach()

set(hip_packages)
foreach(package IN LISTS CONFORMANCE_INTERPRETER_PACKAGES)
  if(conformance_interpreter_package_${package}_backend STREQUAL "hip")
    list(APPEND hip_packages "${package}")
  endif()
endforeach()

set(interpreter_data_directories)
function(record_interpreter_data destination)
  get_filename_component(name "${destination}" NAME)
  list(APPEND interpreter_data_directories "${name}")
  set(interpreter_data_directories "${interpreter_data_directories}" PARENT_SCOPE)
endfunction()

set(HIP_ROCSPARSE_CODE_OBJECTS "")
set(HIP_ROCBLAS_CODE_OBJECTS "")
if(hip_packages)
  if(CONFORMANCE_LIBRARY_MANIFEST STREQUAL "")
    message(FATAL_ERROR "CONFORMANCE_LIBRARY_MANIFEST must be supplied for the HIP interpreters: ${hip_packages}")
  endif()
  gemstone_library_manifest_read("${CONFORMANCE_LIBRARY_MANIFEST}")
  string(JOIN " " HIP_ROCSPARSE_CODE_OBJECTS ${gemstone_manifest_rocsparse})
  string(JOIN " " HIP_ROCBLAS_CODE_OBJECTS ${gemstone_manifest_rocblas})
endif()

set(fragment "${CMAKE_CURRENT_BINARY_DIR}/interpreter-test-programs.txt")
file(WRITE "${fragment}" "")
set(keys "${CMAKE_CURRENT_BINARY_DIR}/interpreter-keys.txt")
file(WRITE "${keys}" "")
set(languages)
foreach(package IN LISTS CONFORMANCE_INTERPRETER_PACKAGES)
  set(language "${conformance_interpreter_package_${package}_language}")
  list(APPEND languages "${language}")
  conformance_interpreter_environment_key("${package}" key)
  file(APPEND "${keys}" "${package}\t${key}\n")
  foreach(program IN LISTS conformance_interpreter_package_${package}_programs)
    set(script "${conformance_interpreter_program_${program}_script}")
    set(arguments "${conformance_interpreter_program_${program}_arguments}")
    set(timeout "${conformance_interpreter_program_${program}_timeout}")
    if(language STREQUAL "python")
      set(template shim-python.sh.in)
    else()
      set(template shim-julia.sh.in)
    endif()
    set(PACKAGE "${package}")
    set(KEY "${key}")
    set(SCRIPT "${script}")
    set(ARGUMENTS "${arguments}")
    set(PROJECT "${conformance_interpreter_program_${program}_project}")
    set(JULIA "${conformance_julia_release}")
    configure_file("${CMAKE_CURRENT_LIST_DIR}/${template}" "${CMAKE_CURRENT_BINARY_DIR}/${program}" @ONLY)
    install(PROGRAMS "${CMAKE_CURRENT_BINARY_DIR}/${program}" DESTINATION . COMPONENT architecture)
    set(memory)
    if(DEFINED conformance_memory_${program})
      set(memory "\t${conformance_memory_${program}}")
    endif()
    file(APPEND "${fragment}" "${program}\t${timeout}\tcases${memory}\n")
  endforeach()
endforeach()
list(REMOVE_DUPLICATES languages)

install(FILES "${fragment}" "${keys}" DESTINATION . COMPONENT architecture)

if("python" IN_LIST languages)
  install(FILES
    "${CMAKE_CURRENT_LIST_DIR}/python/amdsmi_cases.py"
    "${CMAKE_CURRENT_LIST_DIR}/python/hip_runtime.py"
    "${CMAKE_CURRENT_LIST_DIR}/python/management_cases.py"
    "${CMAKE_CURRENT_LIST_DIR}/python/numba_cases.py"
    "${CMAKE_CURRENT_LIST_DIR}/python/numba_cases_pytest.py"
    "${CMAKE_CURRENT_LIST_DIR}/python/pytest.ini"
    "${CMAKE_CURRENT_LIST_DIR}/python/triton_cases.py"
    "${CMAKE_CURRENT_LIST_DIR}/python/triton_target.py"
    "${CMAKE_CURRENT_LIST_DIR}/python/pytest-triton.ini"
    "${CMAKE_CURRENT_LIST_DIR}/python/torch_cases.py"
    DESTINATION data/interpreters/python COMPONENT architecture)
  if("cupy" IN_LIST CONFORMANCE_INTERPRETER_PACKAGES)
    install(FILES
      "${CMAKE_CURRENT_LIST_DIR}/python/cupy_cases.py"
      "${CMAKE_CURRENT_LIST_DIR}/python/cupy_cases_pytest.py"
      "${CMAKE_CURRENT_LIST_DIR}/python/cupy.ini"
      DESTINATION data/interpreters/python COMPONENT architecture)
    record_interpreter_data(data/interpreters/python/cupy-tests)
    install(FILES "${DEPENDENCY_CACHE}/cupy_tests/tests/conftest.py"
      DESTINATION data/interpreters/python/cupy-tests COMPONENT architecture)
    install(DIRECTORY
      "${DEPENDENCY_CACHE}/cupy_tests/tests/cupy_tests"
      "${DEPENDENCY_CACHE}/cupy_tests/tests/cupyx_tests"
      DESTINATION data/interpreters/python/cupy-tests COMPONENT architecture)
  endif()
endif()
set(triton_packages)
foreach(package triton triton-amd)
  if(package IN_LIST CONFORMANCE_INTERPRETER_PACKAGES)
    list(APPEND triton_packages "${package}")
  endif()
endforeach()
if(triton_packages)
  set(triton "${DEPENDENCY_CACHE}/triton")
  if(NOT EXISTS "${triton}/python/test/unit")
    message(FATAL_ERROR "The Triton source is missing from ${triton}")
  endif()
  record_interpreter_data(data/interpreters/python/triton-tests)
  install(FILES "${triton}/python/conftest.py"
    DESTINATION data/interpreters/python/triton-tests COMPONENT architecture)
  install(FILES "${triton}/python/test/conftest.py"
    DESTINATION data/interpreters/python/triton-tests/unit COMPONENT architecture)
  set(triton_tests)
  foreach(package IN LISTS triton_packages)
    list(APPEND triton_tests ${conformance_interpreter_package_${package}_tests})
  endforeach()
  list(REMOVE_DUPLICATES triton_tests)
  foreach(test IN LISTS triton_tests)
    get_filename_component(directory "${test}" DIRECTORY)
    install(FILES "${triton}/python/test/unit/${test}"
      DESTINATION "data/interpreters/python/triton-tests/unit/${directory}" COMPONENT architecture)
  endforeach()
  install(FILES "${triton}/LICENSE"
    DESTINATION licences RENAME Triton.txt COMPONENT support)
endif()
function(install_torch_test_module destination dependency)
  set(source "${DEPENDENCY_CACHE}/${dependency}")
  if(NOT EXISTS "${source}/test_cuda.py")
    message(FATAL_ERROR "The PyTorch CUDA test source is missing from ${source}")
  endif()
  install(FILES "${source}/test_cuda.py"
    DESTINATION "data/interpreters/python/${destination}" COMPONENT architecture)
endfunction()
foreach(package IN LISTS CONFORMANCE_INTERPRETER_PACKAGES)
  foreach(program IN LISTS conformance_interpreter_package_${package}_programs)
    if(program STREQUAL "python_torch")
      record_interpreter_data(data/interpreters/python/torch-tests)
      install_torch_test_module(torch-tests torch_test_cuda)
    elseif(program STREQUAL "python_torch_amd")
      record_interpreter_data(data/interpreters/python/torch-amd-tests)
      install_torch_test_module(torch-amd-tests torch_test_cuda_amd)
    endif()
  endforeach()
endforeach()
if("julia" IN_LIST languages)
  install(FILES
    "${CMAKE_CURRENT_LIST_DIR}/julia/babelstream.jl"
    "${CMAKE_CURRENT_LIST_DIR}/julia/package_tests.jl"
    "${CMAKE_CURRENT_LIST_DIR}/julia/listing.jl"
    DESTINATION data/interpreters/julia COMPONENT architecture)
  set(babelstream "${DEPENDENCY_CACHE}/babelstream")
  if(NOT EXISTS "${babelstream}/src/julia/JuliaStream.jl/src")
    message(FATAL_ERROR "The BabelStream Julia source is missing from ${babelstream}")
  endif()
  install(DIRECTORY "${babelstream}/src/julia/JuliaStream.jl/src/"
    DESTINATION data/interpreters/julia/babelstream/src COMPONENT architecture)
  install(FILES "${babelstream}/LICENSE"
    DESTINATION licences RENAME BabelStream-julia.txt COMPONENT support)
endif()

execute_process(COMMAND "${CMAKE_COMMAND}" "-DDIRECTORY=${CMAKE_CURRENT_LIST_DIR}/python"
    "-DDIRECTORIES=${interpreter_data_directories}"
    -P "${CMAKE_CURRENT_LIST_DIR}/python/CheckDataNames.cmake" COMMAND_ERROR_IS_FATAL ANY)
