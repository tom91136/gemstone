include_guard(GLOBAL)
cmake_policy(VERSION 3.25)
include("${CMAKE_CURRENT_LIST_DIR}/../cmake/ContainerBuild.cmake")

include("${CMAKE_CURRENT_LIST_DIR}/../cmake/RocmLibraries.cmake")
include("${CMAKE_CURRENT_LIST_DIR}/../cmake/OpenCLToolchain.cmake")

# Every file .dockerignore lets into the build context can reach an image, so each one keys every image tag.
function(conformance_context_inputs output)
  get_filename_component(context "${CMAKE_CURRENT_FUNCTION_LIST_DIR}/.." ABSOLUTE)
  set(inputs "${context}/.dockerignore")
  file(STRINGS "${context}/.dockerignore" patterns REGEX "^![^/]+(/[^/]+)*$")
  foreach(pattern IN LISTS patterns)
    string(SUBSTRING "${pattern}" 1 -1 pattern)
    file(GLOB matched "${context}/${pattern}")
    list(APPEND inputs ${matched})
  endforeach()
  set(${output} ${inputs} PARENT_SCOPE)
endfunction()
conformance_context_inputs(conformance_context_inputs)

set(conformance_cuda_11_8_architectures sm_35 sm_50 sm_60 sm_70)
set(conformance_cuda_13_3_architectures sm_75 sm_80 sm_86 sm_87 sm_89 sm_90 sm_100 sm_103 sm_120
  sm_90a sm_100a sm_100f sm_103a sm_103f sm_120a sm_120f)
set(conformance_cuda_11_8_image
  "docker.io/nvidia/cuda@sha256:94fd755736cb58979173d491504f0b573247b1745250249415b07fefc738e41f")
set(conformance_cuda_11_8_image_ppc64le
  "docker.io/nvidia/cuda@sha256:292b797971ae7677000abdd0304a57f0b55285a963f94cea614baa0618bd34c2")
set(conformance_cuda_13_3_image_x86_64
  "docker.io/nvidia/cuda@sha256:a535b42e387b5ea69f3be73e14e79eb979913b622bc61b21c8000830b4965ea4")
set(conformance_cuda_13_3_image_aarch64
  "docker.io/nvidia/cuda@sha256:3ab2f220a8e737a5278ae133088ec0cd3216699008967af89b43cc8fee73409a")

function(conformance_cuda_image version output)
  if(version STREQUAL "11.8")
    set(image "${conformance_cuda_11_8_image}")
    if(conformance_cuda_11_8_image_${conformance_native_architecture})
      set(image "${conformance_cuda_11_8_image_${conformance_native_architecture}}")
    endif()
  elseif(version STREQUAL "13.3")
    set(image "${conformance_cuda_13_3_image_${conformance_native_architecture}}")
  else()
    message(FATAL_ERROR "No CUDA image for version ${version}")
  endif()
  set(${output} "${image}" PARENT_SCOPE)
endfunction()

function(conformance_cuda_toolchain architecture image_output package_output support_output)
  if(architecture IN_LIST conformance_cuda_11_8_architectures)
    conformance_cuda_image(11.8 image)
    set(package "11-8")
    set(support "support-11.8")
  elseif(architecture IN_LIST conformance_cuda_13_3_architectures)
    conformance_cuda_image(13.3 image)
    set(package "13-3")
    set(support "support-13.3")
  else()
    message(FATAL_ERROR "No CUDA toolchain supports architecture ${architecture}")
  endif()
  set(${image_output} "${image}" PARENT_SCOPE)
  set(${package_output} "${package}" PARENT_SCOPE)
  set(${support_output} "${support}" PARENT_SCOPE)
endfunction()

# Compiler variants retain the runtime API backend and have independent artifacts.
set(conformance_clang_release 23.1.5)
set(conformance_clang_tools_release 23.1.5)
set(conformance_clang_tools_release_sha256_x86_64 f72edb0b36580ece7f52e23858f00c18fad4e87395ea7ad05d7e55c39f8fc78a)
set(conformance_clang_tools_release_sha256_aarch64 44f1e4b7a125b2763d56386a199928dd57ec32e151cc6042dce2f7b0da7bb651)
set(conformance_clang_tools_source_sha256 fb50b1eac93ddeb3aa8dab4cfe324dff74f4a9c2bdee6160c9e36188f8d06a6e)
set(conformance_clang_source_sha256 fb50b1eac93ddeb3aa8dab4cfe324dff74f4a9c2bdee6160c9e36188f8d06a6e)
string(REGEX MATCH "^[0-9]+" conformance_clang_version "${conformance_clang_release}")

set(conformance_host_architecture "${CMAKE_HOST_SYSTEM_PROCESSOR}")
if(NOT conformance_host_architecture)
  execute_process(COMMAND uname -m OUTPUT_VARIABLE conformance_host_architecture OUTPUT_STRIP_TRAILING_WHITESPACE)
endif()
if(DEFINED CONFORMANCE_HOST_ARCHITECTURE AND NOT CONFORMANCE_HOST_ARCHITECTURE STREQUAL "")
  set(conformance_host_architecture "${CONFORMANCE_HOST_ARCHITECTURE}")
endif()
string(TOLOWER "${conformance_host_architecture}" conformance_native_processor)
if(conformance_native_processor MATCHES "^(x86_64|amd64)$")
  set(conformance_native_architecture x86_64)
elseif(conformance_native_processor MATCHES "^(aarch64|arm64)$")
  set(conformance_native_architecture aarch64)
elseif(conformance_native_processor MATCHES "^(ppc64le|powerpc64le)$")
  set(conformance_native_architecture ppc64le)
else()
  message(FATAL_ERROR "The native toolchain has no support for host architecture '${conformance_host_architecture}'")
endif()
if(conformance_native_architecture STREQUAL "aarch64")
  set(conformance_native_sysroot_rhel_triple aarch64-redhat-linux)
  set(conformance_native_sysroot_gnu_triple aarch64-linux-gnu)
  set(conformance_native_llvm_archive Linux-ARM64)
  set(conformance_native_llvm_target_triple aarch64-unknown-linux-gnu)
  set(conformance_native_llvm_host_target AArch64)
  set(conformance_native_cuda_target_triple sbsa-linux)
  set(conformance_native_cuda_repository_arch sbsa)
  set(conformance_native_ubuntu_image
    "docker.io/library/ubuntu@sha256:0441d7a15b4d567b3e581c598cea45bd2f38cb2834c3b706550c8bebf075064f")
elseif(conformance_native_architecture STREQUAL "ppc64le")
  set(conformance_native_sysroot_rhel_triple ppc64le-redhat-linux)
  set(conformance_native_sysroot_gnu_triple powerpc64le-linux-gnu)
  set(conformance_native_llvm_archive "")
  set(conformance_native_llvm_target_triple powerpc64le-unknown-linux-gnu)
  set(conformance_native_llvm_host_target PowerPC)
  set(conformance_native_cuda_target_triple ppc64le-linux)
  set(conformance_native_cuda_repository_arch ppc64le)
  set(conformance_native_ubuntu_image
    "docker.io/library/ubuntu@sha256:3d66301c2762bbc7241f5cb77c66bcc1f7095dbe1cacb9b6864118c1d2d7d28f")
else()
  set(conformance_native_sysroot_rhel_triple x86_64-redhat-linux)
  set(conformance_native_sysroot_gnu_triple x86_64-linux-gnu)
  set(conformance_native_llvm_archive Linux-X64)
  set(conformance_native_llvm_target_triple x86_64-unknown-linux-gnu)
  set(conformance_native_llvm_host_target X86)
  set(conformance_native_cuda_target_triple x86_64-linux)
  set(conformance_native_cuda_repository_arch x86_64)
  set(conformance_native_ubuntu_image "")
endif()
if(conformance_native_architecture STREQUAL "ppc64le")
  set(conformance_ppc64le_toolchain_arguments
    --build-arg "TRANSLATOR_LLVM_STAGE=llvm-ppc64le"
    --build-arg "NATIVE_TOOLCHAIN_SYSROOT=--sysroot=/opt/sysroot --gcc-toolchain=/opt/sysroot/opt/rh/gcc-toolset-15/root/usr"
    --build-arg "NATIVE_TOOLCHAIN_LINKER_FLAGS=--sysroot=/opt/sysroot -static-libstdc++ -static-libgcc")
else()
  set(conformance_ppc64le_toolchain_arguments)
endif()
set(conformance_clang_build_arguments
  --build-arg "LLVM_VERSION=${conformance_clang_version}"
  --build-arg "LLVM_RELEASE=${conformance_clang_release}"
  --build-arg "LLVM_RELEASE_SHA256=${conformance_clang_tools_release_sha256_${conformance_native_architecture}}"
  --build-arg "LLVM_SOURCE_SHA256=${conformance_clang_source_sha256}")
set(conformance_native_toolchain_build_arguments
  --build-arg "TARGET_ARCH=${conformance_native_architecture}"
  --build-arg "RHEL_TRIPLE=${conformance_native_sysroot_rhel_triple}"
  --build-arg "GNU_TRIPLE=${conformance_native_sysroot_gnu_triple}"
  --build-arg "LLVM_ARCHIVE=${conformance_native_llvm_archive}"
  --build-arg "LLVM_TARGET_TRIPLE=${conformance_native_llvm_target_triple}"
  --build-arg "LLVM_TOOLS_RELEASE=${conformance_clang_tools_release}"
  --build-arg "LLVM_TOOLS_RELEASE_SHA256=${conformance_clang_tools_release_sha256_${conformance_native_architecture}}"
  --build-arg "LLVM_TOOLS_SOURCE_SHA256=${conformance_clang_tools_source_sha256}")
if(conformance_native_ubuntu_image)
  list(APPEND conformance_native_toolchain_build_arguments --build-arg "UBUNTU_IMAGE=${conformance_native_ubuntu_image}")
endif()

set(conformance_platform_build_arguments)
if(NOT conformance_native_architecture STREQUAL "x86_64")
  list(APPEND conformance_platform_build_arguments
    --build-arg "UBUNTU_IMAGE=${conformance_native_ubuntu_image}"
    --build-arg "TARGET_ARCH=${conformance_native_architecture}"
    --build-arg "RHEL_TRIPLE=${conformance_native_sysroot_rhel_triple}"
    --build-arg "GNU_TRIPLE=${conformance_native_sysroot_gnu_triple}"
    --build-arg "LLVM_HOST_TARGET=${conformance_native_llvm_host_target}"
    --build-arg "CUDA_TARGET_TRIPLE=${conformance_native_cuda_target_triple}"
    --build-arg "CUDA_REPOSITORY_ARCH=${conformance_native_cuda_repository_arch}")
  if(conformance_native_llvm_archive)
    list(APPEND conformance_platform_build_arguments --build-arg "LLVM_ARCHIVE=${conformance_native_llvm_archive}")
  endif()
endif()

set(conformance_vendor_platforms_cuda x86_64 aarch64 ppc64le)
set(conformance_vendor_platforms_rocm x86_64)
set(conformance_vendor_platforms_oneapi x86_64)
set(conformance_vendor_platforms_nvhpc x86_64)
set(conformance_vendor_platforms_vulkan x86_64 aarch64)
set(conformance_vendor_platforms_opencl x86_64 aarch64 ppc64le)

function(conformance_backend_vendor backend output)
  if(backend STREQUAL "cuda")
    set(vendor cuda)
  elseif(backend MATCHES "^(hip|hsa)$")
    set(vendor rocm)
  elseif(backend MATCHES "^(sycl|levelzero)$")
    set(vendor oneapi)
  elseif(backend STREQUAL "opencl")
    set(vendor opencl)
  elseif(backend STREQUAL "openacc")
    set(vendor nvhpc)
  elseif(backend STREQUAL "vulkan")
    set(vendor vulkan)
  else()
    message(FATAL_ERROR "Unknown conformance backend: ${backend}")
  endif()
  set(${output} "${vendor}" PARENT_SCOPE)
endfunction()

function(conformance_backend_available backend output)
  conformance_backend_vendor("${backend}" vendor)
  if(conformance_native_architecture IN_LIST conformance_vendor_platforms_${vendor})
    set(available TRUE)
  else()
    set(available FALSE)
  endif()
  set(${output} "${available}" PARENT_SCOPE)
endfunction()

function(conformance_backend_unavailable_reason backend output)
  conformance_backend_vendor("${backend}" vendor)
  set(${output}
    "the ${vendor} toolchain is not published for ${conformance_native_architecture}"
    PARENT_SCOPE)
endfunction()

set(conformance_bitwuzla_release 0.9.1)
set(conformance_bitwuzla_release_sha256_x86_64 057f1546ae2068df57beb178f3eeab1678f0e5f0c378787a05b7bb294617c9c6)
set(conformance_bitwuzla_release_sha256_arm64 f2e9f77b5f5c5d6a7bbb2c0fbea096952f61f9fd5d387f0a06fd235f2ec0d3a1)
set(conformance_bitwuzla_release_sha256_macos_arm64 86a6fb1af2b7cdaf3f7807662ab679088113bbf3e55d243597f98d826bcb7511)
if(conformance_native_architecture MATCHES "^(aarch64|ppc64le)$")
  set(conformance_native_toolchain_stage "native-toolchain-${conformance_native_architecture}-opencl")
  list(APPEND conformance_native_toolchain_build_arguments
    ${conformance_clang_build_arguments}
    --build-arg "SPIRV_LLVM_TRANSLATOR_RELEASE=${conformance_spirv_llvm_translator_release}"
    --build-arg "SPIRV_LLVM_TRANSLATOR_SHA256=${conformance_spirv_llvm_translator_sha256}"
    --build-arg "SPIRV_HEADERS_COMMIT=${conformance_spirv_headers_commit}"
    --build-arg "SPIRV_HEADERS_SHA256=${conformance_spirv_headers_sha256}")
  list(APPEND conformance_native_toolchain_build_arguments ${conformance_ppc64le_toolchain_arguments})
else()
  set(conformance_native_toolchain_stage "native-toolchain-${conformance_native_architecture}")
endif()
set(conformance_native_toolchain_image
  REPOSITORY localhost/conformance-native-toolchain
  FILE "${CONFORMANCE_SOURCE_DIRECTORY}/Containerfile"
  STAGE "${conformance_native_toolchain_stage}"
  BUILD_ARGUMENTS ${conformance_native_toolchain_build_arguments}
  INPUTS ${conformance_context_inputs})
set(conformance_gcc_version 14)
set(conformance_gcc_runtime_version 14.2.0)
set(conformance_gcc_runtime_sha256 a7b39bc69cbf9e25826c5a60ab26477001f7c08d85cec04bc0e29cabed6f3cc9)
set(conformance_gcc_cuda_architectures sm_35 sm_70 sm_75 sm_80)
set(conformance_gcc_hsa_architectures gfx900 gfx906 gfx908 gfx90a gfx90c gfx1030 gfx1036 gfx1100 gfx1103)
# NVHPC takes no architecture- or family-specific targets; the CUDA 13 that 26.5 bundles starts at sm_75
set(conformance_nvhpc_25_7_architectures sm_50 sm_60 sm_70)
set(conformance_nvhpc_26_5_architectures sm_75 sm_80 sm_86 sm_87 sm_89 sm_90 sm_100 sm_103 sm_120)
set(conformance_nvhpc_25_7_image
  "nvcr.io/nvidia/nvhpc@sha256:777412a2977d4feeb054d1076d6cfb74dd4afbb44c2b0225c70554bc298b9dbc")
set(conformance_nvhpc_26_5_image
  "nvcr.io/nvidia/nvhpc@sha256:25621a24ed39fe0dce3e9458e56e3f11194c122ac0206a44532246a58972a854")
set(conformance_openacc_architectures ${conformance_nvhpc_25_7_architectures} ${conformance_nvhpc_26_5_architectures})

function(conformance_openacc_toolchain architecture image_output version_output)
  foreach(version IN ITEMS 25.7 26.5)
    string(REPLACE "." "_" name "${version}")
    if(architecture IN_LIST conformance_nvhpc_${name}_architectures)
      set(${image_output} "${conformance_nvhpc_${name}_image}" PARENT_SCOPE)
      set(${version_output} "${version}" PARENT_SCOPE)
      return()
    endif()
  endforeach()
  message(FATAL_ERROR "No NVHPC toolchain supports architecture ${architecture}")
endfunction()

function(conformance_compiler_supported backend architecture compiler output)
  set(supported FALSE)
  if(compiler STREQUAL "vendor")
    if(NOT backend STREQUAL "openacc" OR architecture IN_LIST conformance_openacc_architectures)
      set(supported TRUE)
    endif()
  elseif(compiler STREQUAL "clang" AND backend STREQUAL "cuda" AND NOT architecture MATCHES "f$")
    # Clang accepts architecture-specific (a) targets but not family-specific (f) ones.
    set(supported TRUE)
  elseif(compiler STREQUAL "gcc" AND architecture IN_LIST conformance_gcc_${backend}_architectures)
    set(supported TRUE)
  endif()
  set(${output} "${supported}" PARENT_SCOPE)
endfunction()

# Routes of one key share the runtime closure under <backend>/<key> of the artifact tree.
function(conformance_support_key backend architecture compiler output)
  set(support "support")
  if(compiler STREQUAL "gcc")
    set(support "support-gcc")
  elseif(backend STREQUAL "hip")
    set(support "support-${architecture}")
  elseif(backend STREQUAL "cuda")
    conformance_cuda_toolchain("${architecture}" unused_image unused_package support)
  elseif(backend STREQUAL "openacc")
    conformance_openacc_toolchain("${architecture}" unused_image version)
    set(support "support-${version}")
  endif()
  set(${output} "${support}" PARENT_SCOPE)
endfunction()

# The OpenMP offload runtime ships only with the Clang image, so its closure is a key of its own that Clang routes load
# beside their primary one.
function(conformance_support_supplement backend architecture compiler output)
  set(supplement "")
  if(compiler STREQUAL "clang")
    set(supplement "support-offload")
  endif()
  set(${output} "${supplement}" PARENT_SCOPE)
endfunction()

function(conformance_offload_key output)
  container_stage_digest(stage "${CONFORMANCE_SOURCE_DIRECTORY}/Containerfile" llvm-offload)
  set(definition "${conformance_clang_release};${conformance_clang_source_sha256};${stage}")
  if(NOT conformance_native_architecture STREQUAL "x86_64")
    string(APPEND definition ";${conformance_native_architecture}")
  endif()
  string(SHA256 digest "${definition}")
  string(SUBSTRING "${digest}" 0 16 digest)
  set(${output} "${conformance_clang_release}-${digest}" PARENT_SCOPE)
endfunction()

function(conformance_offload_archive output)
  conformance_offload_key(key)
  set(archive "${CONFORMANCE_OFFLOAD_DIRECTORY}/${key}/llvm-offload.tar.zst")
  if(NOT EXISTS "${archive}")
    container_image(tag stamp
      EXECUTABLE "${CONTAINER_EXECUTABLE}"
      REPOSITORY "localhost/conformance-llvm-offload"
      FILE "${CONFORMANCE_SOURCE_DIRECTORY}/Containerfile"
      CONTEXT "${CONFORMANCE_SOURCE_DIRECTORY}"
      STAGE llvm-offload
      BUILD_ARGUMENTS ${conformance_clang_build_arguments} ${conformance_platform_build_arguments}
      INPUTS ${conformance_context_inputs}
      JOB_POOL container_build)
    get_property(archives GLOBAL PROPERTY CONFORMANCE_OFFLOAD_ARCHIVES)
    if(NOT archive IN_LIST archives)
      add_custom_command(
        OUTPUT "${archive}"
        COMMAND "${CMAKE_COMMAND}" -DMODE=export "-DCONTAINER_EXECUTABLE=${CONTAINER_EXECUTABLE}" "-DIMAGE=${tag}"
          "-DOUTPUT=${archive}" -P "${CONFORMANCE_SOURCE_DIRECTORY}/artifacts/Offload.cmake"
        DEPENDS "${stamp}"
        COMMENT "Exporting ${archive}"
        VERBATIM)
      set_property(GLOBAL APPEND PROPERTY CONFORMANCE_OFFLOAD_ARCHIVES "${archive}")
    endif()
  endif()
  set(${output} "${archive}" PARENT_SCOPE)
endfunction()

function(conformance_toolchain_definition backend architecture compiler lint
    stage_output key_output arguments_output support_output)
  conformance_backend_available("${backend}" available)
  if(NOT available)
    conformance_backend_unavailable_reason("${backend}" reason)
    message(FATAL_ERROR "The ${backend} backend has no route on this host: ${reason}")
  endif()
  conformance_compiler_supported("${backend}" "${architecture}" "${compiler}" supported)
  if(NOT supported)
    message(FATAL_ERROR "Unsupported compiler route: ${backend}/${architecture}/${compiler}")
  endif()
  set(stage "toolchain-${backend}")
  if(NOT compiler STREQUAL "vendor")
    set(stage "toolchain-${compiler}-${backend}")
  elseif(backend STREQUAL "cuda" AND NOT architecture IN_LIST conformance_cuda_11_8_architectures)
    # CUDA 11.8's nvcc rejects GCC later than 11 and the sysroot's GCC 8.5 is too old for the suite's dependencies.
    set(stage "toolchain-cuda-sysroot")
  elseif(backend STREQUAL "cuda" AND architecture IN_LIST conformance_cuda_11_8_architectures
      AND conformance_native_architecture STREQUAL "aarch64")
    set(stage "toolchain-cuda-11.8-aarch64")
  endif()
  if(NOT lint AND backend STREQUAL "opencl" AND NOT conformance_native_architecture STREQUAL "x86_64")
    set(stage "toolchain-opencl-${conformance_native_architecture}")
  endif()
  set(build_arguments)
  if(lint)
    string(REGEX REPLACE "^toolchain-" "lint-" stage "${stage}")
    if(NOT compiler STREQUAL "clang")
      list(APPEND build_arguments ${conformance_clang_build_arguments})
    endif()
  endif()
  conformance_support_key("${backend}" "${architecture}" "${compiler}" support)
  if(backend STREQUAL "cuda")
    if(compiler STREQUAL "gcc")
      # GNU generates PTX itself; this SDK supplies only the driver headers/probe.
      conformance_cuda_toolchain(sm_70 cuda_image cuda_package unused_support)
    else()
      conformance_cuda_toolchain("${architecture}" cuda_image cuda_package unused_support)
    endif()
    set(key "cuda-${cuda_package}")
    list(APPEND build_arguments
      --build-arg "CUDA_IMAGE=${cuda_image}"
      --build-arg "CUDA_PACKAGE_VERSION=${cuda_package}")
  elseif(backend STREQUAL "openacc")
    conformance_openacc_toolchain("${architecture}" nvhpc_image nvhpc_version)
    set(key "openacc-${nvhpc_version}")
    list(APPEND build_arguments --build-arg "NVHPC_IMAGE=${nvhpc_image}" --build-arg "NVHPC_VERSION=${nvhpc_version}")
  else()
    set(key "${backend}")
    if(backend STREQUAL "hip" OR backend STREQUAL "hsa")
      list(APPEND build_arguments --build-arg "ROCM_VERSION=${ROCM_VERSION}")
    endif()
    if(backend STREQUAL "opencl" AND NOT lint AND NOT conformance_native_architecture STREQUAL "x86_64")
      list(APPEND build_arguments ${conformance_clang_build_arguments}
        ${conformance_ppc64le_toolchain_arguments}
        --build-arg "SPIRV_LLVM_TRANSLATOR_RELEASE=${conformance_spirv_llvm_translator_release}"
        --build-arg "SPIRV_LLVM_TRANSLATOR_SHA256=${conformance_spirv_llvm_translator_sha256}"
        --build-arg "SPIRV_HEADERS_COMMIT=${conformance_spirv_headers_commit}"
        --build-arg "SPIRV_HEADERS_SHA256=${conformance_spirv_headers_sha256}")
    endif()
    if(backend STREQUAL "hip")
      string(APPEND key "-${architecture}")
      list(APPEND build_arguments
        --build-arg "ROCM_LIBRARIES_URL=${conformance_rocm_libraries_url}"
        --build-arg "ROCM_LIBRARIES_SHA256=${conformance_rocm_libraries_sha256}"
        --build-arg "ROCM_LIBRARIES_ARCHITECTURES=${architecture}")
    endif()
  endif()
  if(compiler STREQUAL "clang")
    if(cuda_package STREQUAL "11-8")
      set(cccl_version 2.8.2)
      set(cccl_sha256 141801ddddf5b911f64f97be66a7c75f98374bebca60f275bedec75b8eeab345)
    else()
      set(cccl_version 3.4.3)
      set(cccl_sha256 2b3eee7b044f528408b45ab85535ce6c7430b063d5bc939599a4e038da7cf6fb)
    endif()
    list(APPEND build_arguments ${conformance_clang_build_arguments}
      --build-arg "CCCL_VERSION=${cccl_version}" --build-arg "CCCL_SHA256=${cccl_sha256}")
  elseif(compiler STREQUAL "gcc")
    list(APPEND build_arguments --build-arg "GCC_VERSION=${conformance_gcc_version}"
      --build-arg "GCC_RUNTIME_VERSION=${conformance_gcc_runtime_version}"
      --build-arg "GCC_RUNTIME_SHA256=${conformance_gcc_runtime_sha256}")
  endif()
  if(NOT compiler STREQUAL "vendor")
    string(APPEND key "-${compiler}")
  endif()
  if(lint)
    string(APPEND key "-lint")
  endif()
  list(APPEND build_arguments ${conformance_platform_build_arguments})
  set(${stage_output} "${stage}" PARENT_SCOPE)
  set(${key_output} "${key}" PARENT_SCOPE)
  set(${arguments_output} "${build_arguments}" PARENT_SCOPE)
  set(${support_output} "${support}" PARENT_SCOPE)
endfunction()

function(conformance_toolchain backend architecture image_output dependency_output support_output)
  set(compiler vendor)
  if(ARGC GREATER 5)
    set(compiler "${ARGV5}")
  endif()
  set(lint FALSE)
  if(ARGC GREATER 6 AND ARGV6 STREQUAL "LINT")
    set(lint TRUE)
  endif()
  conformance_toolchain_definition("${backend}" "${architecture}" "${compiler}" "${lint}"
    stage key build_arguments support)
  set(prebuilt)
  if(compiler STREQUAL "clang" AND backend STREQUAL "cuda" AND NOT lint)
    conformance_offload_archive(archive)
    get_filename_component(archive_directory "${archive}" DIRECTORY)
    set(prebuilt BUILD_CONTEXTS "llvm-offload-archive=${archive_directory}" DEPENDS "${archive}")
  endif()
  container_image(tag stamp
    EXECUTABLE "${CONTAINER_EXECUTABLE}"
    REPOSITORY "localhost/conformance-${key}"
    FILE "${CONFORMANCE_SOURCE_DIRECTORY}/Containerfile"
    CONTEXT "${CONFORMANCE_SOURCE_DIRECTORY}"
    STAGE "${stage}"
    BUILD_ARGUMENTS ${build_arguments}
    INPUTS ${conformance_context_inputs}
    ${prebuilt}
    JOB_POOL container_build)
  set(${image_output} "${tag}" PARENT_SCOPE)
  set(${dependency_output} "${stamp}" PARENT_SCOPE)
  set(${support_output} "${support}" PARENT_SCOPE)
endfunction()

# SPIR-V translation uses <output>.bc as an intermediate; declare it as a byproduct. TRANSLATE names the variable
# receiving the translation command, which only SPIR-V output has.
function(conformance_opencl_commands backend architecture source output compile_output)
  cmake_parse_arguments(PARSE_ARGV 5 opencl "" TRANSLATE "")
  if(APPLE)
    find_program(conformance_opencl_host_clang NAMES clang
      HINTS /opt/homebrew/opt/llvm/bin /usr/local/opt/llvm/bin)
    if(NOT conformance_opencl_host_clang)
      message(FATAL_ERROR "OpenCL C compilation on macOS needs a clang with the SPIR-V backend")
    endif()
    if(CONFORMANCE_HOST_LLVM_SPIRV_EXE AND opencl_TRANSLATE)
      set(compile "${conformance_opencl_host_clang}" -cc1 -triple spir64 -cl-std=CL2.0
        -finclude-default-header -emit-llvm-bc ${opencl_UNPARSED_ARGUMENTS} "${source}" -o "${output}.bc")
      set(translate "${CONFORMANCE_HOST_LLVM_SPIRV_EXE}" "${output}.bc" -o "${output}")
      set(${opencl_TRANSLATE} "${translate}" PARENT_SCOPE)
    else()
      set(compile "${conformance_opencl_host_clang}" -target spirv64 -x cl -cl-std=CL3.0
        ${opencl_UNPARSED_ARGUMENTS} "${source}" -o "${output}")
    endif()
    set(${compile_output} "${compile}" PARENT_SCOPE)
    return()
  endif()
  if(backend STREQUAL "hsa")
    if(NOT architecture)
      message(FATAL_ERROR "An AMDGPU architecture is required for OpenCL C compilation")
    endif()
    set(compile /opt/rocm/llvm/bin/clang -x cl -target amdgcn-amd-amdhsa
      "-mcpu=${architecture}" -cl-std=CL2.0 -mcode-object-version=4
      -ffile-prefix-map=/source=. -Xclang -finclude-default-header
      ${opencl_UNPARSED_ARGUMENTS} "${source}" -o "${output}")
    set(translate)
  elseif(backend STREQUAL "opencl")
    if(conformance_native_architecture STREQUAL "x86_64")
      set(compiler /opt/intel/oneapi/compiler/latest/bin/compiler)
      set(translator "${compiler}/llvm-spirv")
    else()
      set(compiler /opt/llvm/bin)
      set(translator /opt/spirv-llvm-translator/bin/llvm-spirv)
    endif()
    set(compile "${compiler}/clang" -cc1 -triple spir64 -cl-std=CL2.0
      -finclude-default-header -emit-llvm-bc ${opencl_UNPARSED_ARGUMENTS} "${source}" -o "${output}.bc")
    set(translate "${translator}" "${output}.bc" -o "${output}")
  else()
    message(FATAL_ERROR "Unsupported OpenCL C toolchain: ${backend}")
  endif()
  set(${compile_output} "${compile}" PARENT_SCOPE)
  if(opencl_TRANSLATE)
    set(${opencl_TRANSLATE} "${translate}" PARENT_SCOPE)
  elseif(translate)
    message(FATAL_ERROR "OpenCL C compilation for ${backend} needs a TRANSLATE output")
  endif()
endfunction()
