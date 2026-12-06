cmake_minimum_required(VERSION 3.25)
get_filename_component(library_manifest "${CMAKE_CURRENT_LIST_DIR}/../cmake/LibraryManifest.cmake" ABSOLUTE)
include("${library_manifest}")

execute_process(COMMAND mktemp -d /tmp/conformance-library-manifest-test-XXXXXX
  OUTPUT_VARIABLE directory OUTPUT_STRIP_TRAILING_WHITESPACE COMMAND_ERROR_IS_FATAL ANY)

function(fail text)
  file(REMOVE_RECURSE "${directory}")
  message(FATAL_ERROR "${text}")
endfunction()

set(listing "host-x86_64-unknown-linux-gnu--\nhipv4-amdgcn-amd-amdhsa--gfx1030\nhipv4-amdgcn-amd-amdhsa--gfx90a:sramecc+:xnack-\nhipv4-amdgcn-amd-amdhsa--gfx1030\n")
gemstone_library_manifest_listing_targets("${listing}" targets)
if(NOT targets STREQUAL "gfx1030;gfx90a")
  fail("bundle listing must yield the sorted unique code object targets:\n${targets}")
endif()

find_program(bundler clang-offload-bundler REQUIRED)
find_program(objcopy llvm-objcopy REQUIRED)
find_program(host_binary true REQUIRED)

set(targets_option "-targets=host-x86_64-unknown-linux-gnu,hipv4-amdgcn-amd-amdhsa--gfx950,hipv4-amdgcn-amd-amdhsa--gfx1030")
foreach(member host gfx950 gfx1030)
  file(WRITE "${directory}/${member}.code" "${member}")
endforeach()
set(members -input=host.code -input=gfx950.code -input=gfx1030.code)
execute_process(COMMAND "${bundler}" -type=o -compress "${targets_option}" ${members} -output=packed.bundle
  WORKING_DIRECTORY "${directory}" COMMAND_ERROR_IS_FATAL ANY)
execute_process(COMMAND "${bundler}" -type=o "${targets_option}" ${members} -output=plain.bundle
  WORKING_DIRECTORY "${directory}" COMMAND_ERROR_IS_FATAL ANY)
execute_process(COMMAND sh -c "cat packed.bundle; head -c 16 /dev/zero"
  WORKING_DIRECTORY "${directory}" OUTPUT_FILE padded.bundle COMMAND_ERROR_IS_FATAL ANY)

function(fatbin_targets_of bundle output)
  get_filename_component(name "${bundle}" NAME_WE)
  set(elf "${directory}/elf-${name}")
  execute_process(COMMAND "${CMAKE_COMMAND}" -E copy "${host_binary}" "${elf}" COMMAND_ERROR_IS_FATAL ANY)
  execute_process(COMMAND "${objcopy}" "--add-section=.hip_fatbin=${bundle}" "${elf}" COMMAND_ERROR_IS_FATAL ANY)
  gemstone_library_manifest_fatbin_targets("${elf}" "${directory}" "${objcopy}" "${bundler}" targets)
  set(${output} "${targets}" PARENT_SCOPE)
endfunction()

foreach(bundle packed padded plain)
  fatbin_targets_of("${directory}/${bundle}.bundle" targets)
  if(NOT targets STREQUAL "gfx1030;gfx950")
    fail("the ${bundle} bundle must list its code objects, not the route architecture:\n${targets}")
  endif()
endforeach()

set(path "${directory}/libraries.json")
gemstone_library_manifest_write(PATH "${path}" ARCHITECTURE gfx1151
  ROCBLAS gfx1151 ROCFFT gfx1151 ROCRAND gfx1151 ROCSOLVER gfx1151 ROCSPARSE gfx1030 gfx1151 TENSILE gfx1151)
gemstone_library_manifest_read("${path}")
if(NOT gemstone_manifest_architecture STREQUAL "gfx1151" OR NOT gemstone_manifest_rocsparse STREQUAL "gfx1030;gfx1151"
    OR NOT gemstone_manifest_tensile STREQUAL "gfx1151" OR NOT gemstone_manifest_rocblas STREQUAL "gfx1151")
  fail("a written manifest must read back unchanged:\n${gemstone_manifest_architecture} ${gemstone_manifest_rocsparse}")
endif()
gemstone_library_manifest_check("${path}" gfx1151)

function(check_driver name manifest architecture)
  set(driver "${directory}/${name}.cmake")
  file(WRITE "${driver}"
    "include(\"${library_manifest}\")\ngemstone_library_manifest_check(\"${manifest}\" ${architecture})\n")
  execute_process(COMMAND "${CMAKE_COMMAND}" -P "${driver}"
    RESULT_VARIABLE result OUTPUT_VARIABLE output ERROR_VARIABLE error)
  if(result EQUAL 0)
    fail("${name} must fail the build:\n${output}")
  endif()
  set(check_error "${error}" PARENT_SCOPE)
endfunction()

set(absent "${directory}/absent.json")
gemstone_library_manifest_write(PATH "${absent}" ARCHITECTURE gfx1151
  ROCBLAS gfx1151 ROCFFT gfx1151 ROCRAND gfx1151 ROCSOLVER gfx1151 ROCSPARSE gfx1030 TENSILE gfx1151)
check_driver(without_architecture "${absent}" gfx1151)
if(NOT check_error MATCHES "rocsparse")
  fail("the build error must name the library without the architecture:\n${check_error}")
endif()

set(malformed "${directory}/malformed.json")
file(WRITE "${malformed}" "{\"schema\": 1, \"architecture\": \"gfx1151\", \"code_objects\": {")
check_driver(malformed "${malformed}" gfx1151)
if(NOT check_error MATCHES "malformed")
  fail("a malformed manifest must be reported as malformed:\n${check_error}")
endif()

set(wrong_schema "${directory}/wrong-schema.json")
file(WRITE "${wrong_schema}" "{\"schema\": 2, \"architecture\": \"gfx1151\", \"code_objects\": {}, \"tensile\": []}")
check_driver(wrong_schema "${wrong_schema}" gfx1151)

gemstone_library_manifest_location(/opt/rocm location)
if(NOT location STREQUAL "/opt/rocm/share/gemstone/libraries.json")
  fail("the manifest must live under share/gemstone of the ROCm root:\n${location}")
endif()

set(collect_root "${directory}/collect-root")
file(MAKE_DIRECTORY "${collect_root}/lib")
execute_process(COMMAND "${CMAKE_COMMAND}" -E copy "${host_binary}" "${collect_root}/lib/librocblas.so"
  COMMAND_ERROR_IS_FATAL ANY)
execute_process(COMMAND "${objcopy}" "--add-section=.hip_fatbin=${directory}/plain.bundle"
  "${collect_root}/lib/librocblas.so" COMMAND_ERROR_IS_FATAL ANY)
set(collected "${directory}/collected.json")
gemstone_library_manifest_collect(ROCM_ROOT "${collect_root}" ARCHITECTURE gfx1030
  OBJCOPY "${objcopy}" BUNDLER "${bundler}" SCRATCH "${directory}/collect-scratch" PATH "${collected}")
gemstone_library_manifest_read("${collected}")
if(NOT gemstone_manifest_architecture STREQUAL "gfx1030" OR NOT gemstone_manifest_rocfft STREQUAL ""
    OR NOT gemstone_manifest_rocsparse STREQUAL "" OR NOT gemstone_manifest_tensile STREQUAL "")
  fail("a library absent from the image must record no code objects:\n${gemstone_manifest_architecture}")
endif()
if(NOT gemstone_manifest_rocblas STREQUAL "gfx1030;gfx950")
  fail("rocBLAS built without Tensile must record its fatbin code objects:\n${gemstone_manifest_rocblas}")
endif()

file(WRITE "${collect_root}/lib/rocblas/library/gfx950/TensileLibrary_gfx950.co" "")
file(WRITE "${collect_root}/lib/rocblas/library/gfx950/TensileLibrary_lazy_gfx950.dat" "")
gemstone_library_manifest_collect(ROCM_ROOT "${collect_root}" ARCHITECTURE gfx1030
  OBJCOPY "${objcopy}" BUNDLER "${bundler}" SCRATCH "${directory}/collect-scratch" PATH "${collected}")
gemstone_library_manifest_read("${collected}")
if(NOT gemstone_manifest_rocblas STREQUAL "gfx950" OR NOT gemstone_manifest_tensile STREQUAL "gfx950")
  fail("rocBLAS built with Tensile must record only the architectures with kernels:\n${gemstone_manifest_rocblas}")
endif()

file(REMOVE_RECURSE "${directory}")
