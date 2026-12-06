cmake_minimum_required(VERSION 3.25)

include("${CMAKE_CURRENT_LIST_DIR}/LibraryManifest.cmake")

find_program(objcopy llvm-objcopy HINTS "${ROCM_ROOT}/llvm/bin" REQUIRED)
find_program(bundler clang-offload-bundler HINTS "${ROCM_ROOT}/llvm/bin" REQUIRED)

get_filename_component(directory "${OUTPUT}" DIRECTORY)
file(MAKE_DIRECTORY "${directory}")
gemstone_library_manifest_collect(ROCM_ROOT "${ROCM_ROOT}" ARCHITECTURE "${ARCHITECTURE}"
  OBJCOPY "${objcopy}" BUNDLER "${bundler}" SCRATCH "${SCRATCH}" PATH "${OUTPUT}")
